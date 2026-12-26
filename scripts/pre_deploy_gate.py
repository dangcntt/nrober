#!/usr/bin/env python3
"""Read-only pre-deploy static QA gate for NRO SRCGAME.

Windows PowerShell 5.1 safe. Pure Python 3.12 stdlib. Never modifies repo files.
Exit codes:
  0 = PASS (0 FAILs; WARN/INFO/SKIP may be present)
  1 = FAIL (1 or more blocking checks failed)
  2 = Usage / invalid root path error
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
from dataclasses import dataclass, asdict
from pathlib import Path
from typing import Any

BINARY_EXTS = {
    ".png", ".jpg", ".jpeg", ".gif", ".webp", ".ico", ".bmp", ".svgz",
    ".jar", ".class", ".zip", ".rar", ".7z", ".gz", ".tar",
    ".exe", ".dll", ".so", ".dylib", ".bin", ".dat", ".bytes",
    ".ttf", ".otf", ".woff", ".woff2", ".eot",
    ".mp3", ".ogg", ".wav", ".mp4", ".webm", ".avi",
    ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".db", ".sqlite",
}

SKIP_DIRS = {".git", "__pycache__", "node_modules", ".idea", "build", "dist", "vendor"}

TEXT_EXTS = {
    ".java", ".php", ".js", ".mjs", ".cjs", ".css", ".html", ".htm",
    ".sql", ".ps1", ".bat", ".cmd", ".sh", ".py", ".md", ".txt",
    ".json", ".xml", ".properties", ".yml", ".yaml", ".ini", ".cnf", ".htaccess",
}

# Patterns for hardcoded secrets (matched values are ALWAYS redacted in reports)
SECRET_PATTERNS = [
    ("JAVA_BRIDGE_SECRET_LITERAL", re.compile(
        r"""(?:define\s*\(\s*['"]JAVA_BRIDGE_SECRET['"]\s*,\s*|['"]JAVA_BRIDGE_SECRET['"]\s*=>\s*)['"]([^'"]{4,})['"]"""
    )),
    ("JAVA_BRIDGE_SECRET_FIELD", re.compile(
        r"""\bbridgeSecret\s*=\s*"([^"]{4,})" """.strip()
    )),
    ("CLI_DB_PASSWORD_FLAG", re.compile(
        r"""-p\$(?:DbPassword|Password|pwd)\b|-p['"]?[^\s'"$;]{4,}""", re.IGNORECASE
    )),
    ("HARDCODED_PASSWORD_LITERAL", re.compile(
        r"""\b(?:db_?pass(?:word)?|mysql_?pass(?:word)?|admin_?password)\s*(?:=>|=|:)\s*['"]([^'"]{6,})['"]""", re.IGNORECASE
    )),
    ("PROPERTIES_SECRET_LITERAL", re.compile(
        r"""^\s*(?:database\.pass(?:word)?|webadmin\.bridge\.secret)\s*=\s*(\S.{3,})$""", re.IGNORECASE
    )),
    ("PHP_DEFINE_SECRET_FALLBACK", re.compile(
        r"""define\s*\(\s*['"](?:DB_PASS(?:WORD)?|JAVA_BRIDGE_SECRET|TOPUP_WEBHOOK_SECRET)['"]\s*,.*?(?:\?:|:\s*)['"]([^'"]{4,})['"]""", re.IGNORECASE
    )),
    ("COMPOSE_SECRET_DEFAULT", re.compile(
        r"""\b(?:MARIADB_ROOT_PASSWORD|MYSQL_ROOT_PASSWORD|DB_PASS(?:WORD)?)\s*:\s*(?:\$\{[^}:]+:-([^}\s'"]{4,})\}|['"]?([^$\s'"]{4,})['"]?)""", re.IGNORECASE
    )),
]

PLACEHOLDER_SECRETS = {
    "replace_with_strong_password", "thay_bang_chuoi_bi_mat_rieng",
    "changeme", "your_password_here", "example_secret", "xxxxxx",
}


@dataclass
class CheckResult:
    name: str
    status: str  # PASS | WARN | FAIL | SKIP | INFO
    summary: str
    findings: list[dict[str, Any]]
    counts: dict[str, int]


def redact(text: str) -> str:
    return f"<REDACTED len={len(text)}>"


def strip_sql_comments(sql_text: str) -> str:
    """Remove --, #, and /* ... */ SQL comments while preserving strings and newlines."""
    out: list[str] = []
    i = 0
    n = len(sql_text)
    in_sq = False
    in_dq = False
    while i < n:
        ch = sql_text[i]
        nxt = sql_text[i + 1] if i + 1 < n else ""
        if in_sq:
            out.append(ch)
            if ch == "\\" and i + 1 < n:
                out.append(nxt)
                i += 2
                continue
            if ch == "'":
                if nxt == "'":
                    out.append(nxt)
                    i += 2
                    continue
                in_sq = False
            i += 1
            continue
        if in_dq:
            out.append(ch)
            if ch == "\\" and i + 1 < n:
                out.append(nxt)
                i += 2
                continue
            if ch == '"':
                in_dq = False
            i += 1
            continue
        if ch == "-" and nxt == "-":
            while i < n and sql_text[i] != "\n":
                i += 1
            continue
        if ch == "#":
            while i < n and sql_text[i] != "\n":
                i += 1
            continue
        if ch == "/" and nxt == "*":
            end = sql_text.find("*/", i + 2)
            if end == -1:
                out.append("/*")
                break
            out.extend("\n" for _ in range(sql_text[i:end + 2].count("\n")))
            i = end + 2
            continue
        if ch == "'":
            in_sq = True
        elif ch == '"':
            in_dq = True
        out.append(ch)
        i += 1
    return "".join(out)


def iter_files(base: Path, allowed_exts: set[str] | None = None):
    if not base.exists():
        return
    for dirpath, dirnames, filenames in os.walk(base):
        dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS]
        for fname in sorted(filenames):
            p = Path(dirpath) / fname
            ext = p.suffix.lower()
            if ext in BINARY_EXTS:
                continue
            if allowed_exts is not None and ext not in allowed_exts:
                continue
            yield p


def rel_str(root: Path, p: Path) -> str:
    try:
        return str(p.relative_to(root)).replace("\\", "/")
    except ValueError:
        return str(p).replace("\\", "/")


def check_utf8_no_bom(root: Path) -> CheckResult:
    targets = ["src", "web", "scripts", "docs/research"]
    bom_files: list[dict[str, Any]] = []
    invalid_utf8: list[dict[str, Any]] = []
    unreadable: list[dict[str, Any]] = []
    scanned = 0

    for rel in targets:
        base = root / rel
        if not base.exists():
            continue
        for p in iter_files(base, TEXT_EXTS):
            try:
                raw = p.read_bytes()
            except OSError as exc:
                unreadable.append({"file": rel_str(root, p), "error": type(exc).__name__})
                continue
            scanned += 1
            if raw.startswith(b"\xef\xbb\xbf"):
                bom_files.append({"file": rel_str(root, p), "issue": "UTF8_BOM"})
                raw_check = raw[3:]
            else:
                raw_check = raw
            try:
                raw_check.decode("utf-8")
            except UnicodeDecodeError as exc:
                invalid_utf8.append({
                    "file": rel_str(root, p),
                    "issue": "INVALID_UTF8",
                    "byte_pos": exc.start,
                    "reason": exc.reason,
                })

    findings = bom_files + invalid_utf8 + unreadable
    if invalid_utf8 or bom_files:
        status = "FAIL"
    elif unreadable:
        status = "WARN"
    else:
        status = "PASS"
    return CheckResult(
        name="utf8_no_bom",
        status=status,
        summary=(
            f"Scanned {scanned} text files across {targets}: "
            f"{len(bom_files)} BOM, {len(invalid_utf8)} invalid UTF-8, {len(unreadable)} unreadable"
        ),
        findings=findings[:50],
        counts={
            "scanned": scanned,
            "bom": len(bom_files),
            "invalid_utf8": len(invalid_utf8),
            "unreadable": len(unreadable),
        },
    )


def scan_java_delimiters(text: str) -> list[str]:
    errors: list[str] = []
    stack: list[tuple[str, int]] = []
    pairs = {")": "(", "}": "{", "]": "["}
    i = 0
    n = len(text)
    line = 1
    while i < n:
        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if ch == "\n":
            line += 1
            i += 1
            continue
        # Line comment
        if ch == "/" and nxt == "/":
            i += 2
            while i < n and text[i] != "\n":
                i += 1
            continue
        # Block comment
        if ch == "/" and nxt == "*":
            start_line = line
            i += 2
            closed = False
            while i < n:
                if text[i] == "\n":
                    line += 1
                if text[i] == "*" and i + 1 < n and text[i + 1] == "/":
                    i += 2
                    closed = True
                    break
                i += 1
            if not closed:
                errors.append(f"Unclosed block comment starting at line {start_line}")
            continue
        # Text block """..."""
        if text[i:i + 3] == '"""':
            start_line = line
            i += 3
            closed = False
            while i < n:
                if text[i] == "\\" and i + 1 < n:
                    if text[i + 1] == "\n":
                        line += 1
                    i += 2
                    continue
                if text[i] == "\n":
                    line += 1
                if text[i:i + 3] == '"""':
                    i += 3
                    closed = True
                    break
                i += 1
            if not closed:
                errors.append(f"Unclosed text block starting at line {start_line}")
            continue
        # String literal
        if ch == '"':
            start_line = line
            i += 1
            closed = False
            while i < n:
                if text[i] == "\\" and i + 1 < n:
                    if text[i + 1] == "\n":
                        line += 1
                    i += 2
                    continue
                if text[i] == '"':
                    i += 1
                    closed = True
                    break
                if text[i] == "\n":
                    break
                i += 1
            if not closed:
                errors.append(f"Unclosed string literal at line {start_line}")
            continue
        # Char literal
        if ch == "'":
            start_line = line
            i += 1
            closed = False
            while i < n:
                if text[i] == "\\" and i + 1 < n:
                    i += 2
                    continue
                if text[i] == "'":
                    i += 1
                    closed = True
                    break
                if text[i] == "\n":
                    break
                i += 1
            if not closed:
                errors.append(f"Unclosed char literal at line {start_line}")
            continue
        if ch in "({[":
            stack.append((ch, line))
        elif ch in ")}]":
            if not stack:
                errors.append(f"Unmatched closing '{ch}' at line {line}")
            else:
                top, top_line = stack.pop()
                if top != pairs[ch]:
                    errors.append(
                        f"Mismatched delimiter '{top}' (line {top_line}) closed by '{ch}' (line {line})"
                    )
        i += 1
    for top, top_line in stack[-5:]:
        errors.append(f"Unclosed '{top}' opened at line {top_line}")
    return errors


def check_java_delimiters(root: Path) -> CheckResult:
    src = root / "src"
    if not src.exists():
        return CheckResult("java_delimiters", "SKIP", "src/ not found", [], {"scanned": 0})
    scanned = 0
    findings: list[dict[str, Any]] = []
    for p in iter_files(src, {".java"}):
        scanned += 1
        try:
            text = p.read_text(encoding="utf-8", errors="replace")
        except OSError as exc:
            findings.append({"file": rel_str(root, p), "errors": [type(exc).__name__]})
            continue
        errs = scan_java_delimiters(text)
        if errs:
            findings.append({"file": rel_str(root, p), "errors": errs[:5]})
    status = "FAIL" if findings else "PASS"
    return CheckResult(
        name="java_delimiters",
        status=status,
        summary=f"Scanned {scanned} Java files: {len(findings)} files with delimiter/literal errors",
        findings=findings[:50],
        counts={"scanned": scanned, "files_with_errors": len(findings)},
    )


def check_event_manager_shadowing(root: Path) -> CheckResult:
    src = root / "src"
    if not src.exists():
        return CheckResult("event_shadowing", "SKIP", "src/ not found", [], {})

    class_re = re.compile(r"\bclass\s+(\w+)(?:\s+extends\s+(\w+))?")
    field_re = re.compile(r"\bPlayerEvent\s+event\b")
    ref_re = re.compile(r"\bevent\.EventManager\.")

    extends_map: dict[str, str] = {}
    has_event_field: set[str] = set()
    file_class_info: dict[str, tuple[str, str]] = {}
    all_refs: list[dict[str, Any]] = []

    java_files = list(iter_files(src, {".java"}))
    for p in java_files:
        try:
            text = p.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        r = rel_str(root, p)
        m = class_re.search(text)
        cls_name = m.group(1) if m else p.stem
        super_name = m.group(2) if (m and m.group(2)) else ""
        if super_name:
            extends_map[cls_name] = super_name
        file_class_info[r] = (cls_name, super_name)
        if field_re.search(text):
            has_event_field.add(cls_name)
        for idx, line in enumerate(text.splitlines(), 1):
            stripped = line.strip()
            if stripped.startswith("//") or stripped.startswith("*"):
                continue
            if ref_re.search(line):
                all_refs.append({"file": r, "line": idx, "class": cls_name, "snippet": stripped[:120]})

    def inherits_event_field(cls: str) -> str | None:
        seen: set[str] = set()
        cur = cls
        while cur and cur not in seen:
            seen.add(cur)
            if cur in has_event_field:
                return cur
            cur = extends_map.get(cur, "")
        return None

    shadowed: list[dict[str, Any]] = []
    for ref in all_refs:
        owner = inherits_event_field(ref["class"])
        if owner:
            entry = dict(ref)
            entry["shadowed_by_field_in"] = owner
            shadowed.append(entry)

    if shadowed:
        status = "FAIL"
        summary = (
            f"Found {len(shadowed)} SHADOWED event.EventManager. call(s) "
            f"(field owners: {sorted(has_event_field)}); total event.EventManager. refs={len(all_refs)}"
        )
    elif all_refs:
        status = "INFO"
        summary = (
            f"0 shadowed refs (PlayerEvent event field in {sorted(has_event_field)}); "
            f"{len(all_refs)} qualified event.EventManager. refs in non-subclass files "
            f"(recommend importing event.EventManager to avoid future shadowing)"
        )
    else:
        status = "PASS"
        summary = f"0 event.EventManager. refs; PlayerEvent event field owners={sorted(has_event_field)}"

    return CheckResult(
        name="event_shadowing",
        status=status,
        summary=summary,
        findings=(shadowed if shadowed else all_refs[:15]),
        counts={
            "field_owners": len(has_event_field),
            "shadowed_refs": len(shadowed),
            "total_qualified_refs": len(all_refs),
        },
    )


def find_option_template_row_ids(sql_text: str) -> list[int]:
    cleaned = strip_sql_comments(sql_text)
    option_rows: list[int] = []
    ins_re = re.compile(
        r"\bINSERT\s+(?:IGNORE\s+)?INTO\s+`?item_option_template`?\b[^;]*?\bVALUES\s*(.+?);",
        re.IGNORECASE | re.DOTALL,
    )
    for m in ins_re.finditer(cleaned):
        values_blob = m.group(1)
        for tm in re.finditer(r"\(\s*(\d+)\s*,", values_blob):
            option_rows.append(int(tm.group(1)))
    return option_rows


def find_active_opt_gt_255(sql_text: str) -> list[dict[str, Any]]:
    cleaned = strip_sql_comments(sql_text)
    hits: list[dict[str, Any]] = []
    # Match INSERT INTO item_option_template ... VALUES (...), (...);
    ins_re = re.compile(
        r"\bINSERT\s+(?:IGNORE\s+)?INTO\s+`?item_option_template`?\b[^;]*?\bVALUES\s*(.+?);",
        re.IGNORECASE | re.DOTALL,
    )
    for m in ins_re.finditer(cleaned):
        values_blob = m.group(1)
        for tm in re.finditer(r"\(\s*(\d+)\s*,", values_blob):
            opt_id = int(tm.group(1))
            if opt_id > 255:
                hits.append({"statement": "INSERT", "option_id": opt_id})
    upd_re = re.compile(
        r"\bUPDATE\s+`?item_option_template`?\b[^;]*?\bWHERE\b[^;]*?\bid\s*=\s*(\d+)",
        re.IGNORECASE | re.DOTALL,
    )
    for m in upd_re.finditer(cleaned):
        opt_id = int(m.group(1))
        if opt_id > 255:
            hits.append({"statement": "UPDATE", "option_id": opt_id})
    return hits


def check_writebyte_option_ceiling(root: Path, extra_sql: list[Path]) -> CheckResult:
    src = root / "src"
    sites: list[dict[str, Any]] = []
    if src.exists():
        for p in iter_files(src, {".java"}):
            try:
                text = p.read_text(encoding="utf-8", errors="replace")
            except OSError:
                continue
            for idx, line in enumerate(text.splitlines(), 1):
                if "writeByte" in line and "optionTemplate.id" in line:
                    sites.append({"file": rel_str(root, p), "line": idx, "code": line.strip()[:120]})

    sql_files: list[Path] = []
    draft_dir = root / "docs" / "research" / "sql_drafts"
    if draft_dir.exists():
        sql_files.extend(sorted(draft_dir.glob("*.sql")))
    sql_files.extend(extra_sql)

    over_255: list[dict[str, Any]] = []
    count_warns: list[dict[str, Any]] = []
    for sp in sql_files:
        if not sp.exists():
            continue
        txt = sp.read_text(encoding="utf-8", errors="replace")
        for hit in find_active_opt_gt_255(txt):
            over_255.append({"file": rel_str(root, sp), **hit})
        option_rows = find_option_template_row_ids(txt)
        if len(option_rows) > 255:
            count_warns.append({
                "file": rel_str(root, sp),
                "statement": "INSERT_COUNT",
                "severity": "WARN",
                "row_count": len(option_rows),
                "note": "item_option_template has > 255 rows; IDs >= 255 are omitted by writeByte until FE widens to writeShort",
            })

    if over_255:
        status = "FAIL"
    elif sites or count_warns:
        status = "WARN"
    else:
        status = "PASS"

    return CheckResult(
        name="writebyte_option_ceiling",
        status=status,
        summary=(
            f"{len(sites)} active writeByte(optionTemplate.id) wire sites (0-255 ceiling); "
            f"{len(over_255)} active item_option_template > 255 and "
            f"{len(count_warns)} file(s) with > 255 option rows in {len(sql_files)} SQL file(s)"
        ),
        findings=(over_255 + count_warns + sites)[:50],
        counts={
            "writebyte_sites": len(sites),
            "sql_files_checked": len(sql_files),
            "active_options_gt_255": len(over_255),
            "option_row_count_warns": len(count_warns),
        },
    )


def check_node_syntax(root: Path) -> CheckResult:
    web = root / "web"
    if not web.exists():
        return CheckResult("node_syntax", "SKIP", "web/ not found", [], {})
    node_exe = shutil.which("node")
    if not node_exe:
        return CheckResult("node_syntax", "SKIP", "node executable not found on PATH", [], {})

    js_files = list(iter_files(web, {".js", ".mjs", ".cjs"}))
    failed: list[dict[str, Any]] = []
    unreadable: list[dict[str, Any]] = []
    checked = 0
    for p in js_files:
        try:
            with p.open("rb") as fh:
                fh.read(1)
        except OSError as exc:
            unreadable.append({"file": rel_str(root, p), "error": type(exc).__name__})
            continue
        checked += 1
        proc = subprocess.run(
            [node_exe, "--check", str(p)],
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=15,
        )
        if proc.returncode != 0:
            err = (proc.stderr or proc.stdout).strip().splitlines()
            failed.append({"file": rel_str(root, p), "error": " | ".join(err[:3])[:240]})

    if failed:
        status = "FAIL"
    elif unreadable:
        status = "WARN"
    else:
        status = "PASS"
    return CheckResult(
        name="node_syntax",
        status=status,
        summary=f"node --check passed {checked - len(failed)}/{checked} JS files ({len(failed)} failed, {len(unreadable)} unreadable)",
        findings=(failed + unreadable)[:50],
        counts={"checked": checked, "failed": len(failed), "unreadable": len(unreadable)},
    )


def check_datagame_versions(root: Path) -> CheckResult:
    dg = root / "src" / "data" / "DataGame.java"
    if not dg.exists():
        return CheckResult("datagame_versions", "SKIP", "src/data/DataGame.java not found", [], {})
    text = dg.read_text(encoding="utf-8", errors="replace")
    wanted = ["vsData", "vsMap", "vsItem", "vsSkill", "vsRes"]
    found: dict[str, int | str] = {}
    findings: list[dict[str, Any]] = []
    for name in wanted:
        m = re.search(rf"public\s+static\s+(?:byte|short|int)\s+{name}\s*=\s*(-?\d+)\s*;", text)
        if m:
            val = int(m.group(1))
            found[name] = val
            ln = text[:m.start()].count("\n") + 1
            findings.append({"constant": name, "value": val, "line": ln})
        else:
            findings.append({"constant": name, "value": "MISSING", "line": -1})

    missing = [k for k in wanted if k not in found]
    status = "FAIL" if missing else "PASS"
    kv = ", ".join(f"{k}={found.get(k, '?')}" for k in wanted)
    return CheckResult(
        name="datagame_versions",
        status=status,
        summary=f"DataGame versions: {kv}" + (f" (missing: {missing})" if missing else ""),
        findings=findings,
        counts={k: int(v) for k, v in found.items() if isinstance(v, int)},
    )


def check_ps1_and_posts_polarity(root: Path) -> CheckResult:
    ps1_bans: list[dict[str, Any]] = []
    ps1_scanned = 0
    pipe_re = re.compile(r"\bGet-Content\b.*\|\s*(?:&\s*)?.*mysql(?:\.exe)?\b", re.IGNORECASE)
    for p in iter_files(root, {".ps1"}):
        # Do not scan docs/research reports/prototypes
        rp = rel_str(root, p)
        if rp.startswith("docs/"):
            continue
        ps1_scanned += 1
        try:
            text = p.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        for idx, line in enumerate(text.splitlines(), 1):
            if line.strip().startswith("#"):
                continue
            if pipe_re.search(line):
                ps1_bans.append({"file": rp, "line": idx, "issue": "BANNED_GET_CONTENT_PIPE_MYSQL"})

    posts_hits: list[dict[str, Any]] = []
    for rel in ["scripts", "docs/research/sql_drafts"]:
        base = root / rel
        if not base.exists():
            continue
        for p in sorted(base.glob("*.sql")):
            txt = strip_sql_comments(p.read_text(encoding="utf-8", errors="replace"))
            if re.search(r"\b(?:INSERT|UPDATE)\b[^;]*`?posts`?", txt, re.IGNORECASE):
                posts_hits.append({
                    "file": rel_str(root, p),
                    "reminder": "posts.trangthai: 0=VISIBLE, 1=HIDDEN/DRAFT (web/includes/events_live.php:687-692)",
                })

    if ps1_bans:
        status = "FAIL"
    elif posts_hits:
        status = "INFO"
    else:
        status = "PASS"
    return CheckResult(
        name="ps1_mysql_and_posts_polarity",
        status=status,
        summary=(
            f"Scanned {ps1_scanned} .ps1 file(s): {len(ps1_bans)} banned Get-Content|mysql pipe(s); "
            f"{len(posts_hits)} SQL file(s) touch `posts` (verify trangthai: 0=VISIBLE, 1=HIDDEN)"
        ),
        findings=(ps1_bans + posts_hits)[:40],
        counts={"ps1_scanned": ps1_scanned, "ps1_banned_pipes": len(ps1_bans), "sql_posts_files": len(posts_hits)},
    )


def check_tile_map_parity(root: Path) -> CheckResult:
    d_main = root / "data" / "map" / "tile_map_data"
    d_new = root / "New" / "data" / "map" / "tile_map_data"
    if not d_main.exists() or not d_new.exists():
        return CheckResult(
            "tile_map_parity",
            "SKIP",
            f"Missing dir (data={d_main.exists()}, New={d_new.exists()})",
            [],
            {},
        )
    s_main = {p.name for p in d_main.iterdir() if p.is_file()}
    s_new = {p.name for p in d_new.iterdir() if p.is_file()}
    only_main = sorted(s_main - s_new, key=lambda x: (not x.isdigit(), int(x) if x.isdigit() else 0, x))
    only_new = sorted(s_new - s_main, key=lambda x: (not x.isdigit(), int(x) if x.isdigit() else 0, x))
    findings = (
        [{"file": f, "location": "ONLY_IN_data"} for f in only_main]
        + [{"file": f, "location": "ONLY_IN_New"} for f in only_new]
    )
    status = "WARN" if (only_main or only_new) else "PASS"
    return CheckResult(
        name="tile_map_parity",
        status=status,
        summary=(
            f"data={len(s_main)} vs New={len(s_new)} | "
            f"only_in_data={only_main} | only_in_New={only_new}"
        ),
        findings=findings,
        counts={
            "data_count": len(s_main),
            "new_count": len(s_new),
            "only_in_data": len(only_main),
            "only_in_new": len(only_new),
        },
    )


def check_hardcoded_secrets(root: Path) -> CheckResult:
    findings: list[dict[str, Any]] = []
    scanned = 0
    exts = {".java", ".php", ".js", ".ps1", ".properties", ".env", ".cnf"}
    files_to_scan: list[Path] = []
    for rel in ["src", "web", "scripts"]:
        base = root / rel
        if not base.exists():
            continue
        files_to_scan.extend(iter_files(base, exts))
    for root_cfg in ["Config.docker.properties", "Config.properties", "config.docker.php", "docker-compose.yml"]:
        p = root / root_cfg
        if p.is_file():
            files_to_scan.append(p)
    for p in files_to_scan:
        rp = rel_str(root, p)
        if ".example." in p.name.lower():
            continue
        try:
            text = p.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        scanned += 1
        for idx, line in enumerate(text.splitlines(), 1):
            stripped = line.strip()
            if stripped.startswith("//") or stripped.startswith("#") or stripped.startswith("*"):
                continue
            for label, pat in SECRET_PATTERNS:
                m = pat.search(line)
                if not m:
                    continue
                captured = next((g for g in m.groups() if g is not None), m.group(0))
                if captured.lower() in PLACEHOLDER_SECRETS:
                    continue
                # Ignore CLI -p flags that are just prose/path like "-path" or "-param"
                if label == "CLI_DB_PASSWORD_FLAG" and not re.search(r"mysql|mysqldump", line, re.I):
                    if not re.search(r"\$DbPassword|\$Password|\$pwd", line, re.I):
                        continue
                findings.append({
                    "file": rp,
                    "line": idx,
                    "pattern": label,
                    "value": redact(captured),
                })
    status = "WARN" if findings else "PASS"
    return CheckResult(
        name="hardcoded_secrets",
        status=status,
        summary=f"Scanned {scanned} code/config files: {len(findings)} secret/CLI-password pattern hit(s) (redacted)",
        findings=findings[:50],
        counts={"scanned": scanned, "hits": len(findings)},
    )


def check_aura_effects_integrity(root: Path) -> CheckResult:
    d_main = root / "data" / "effdata"
    d_new = root / "New" / "data" / "effdata"
    img_main_base = root / "data" / "effect"
    img_new_base = root / "New" / "data" / "effect"
    if not d_main.exists():
        return CheckResult("aura_effects_integrity", "SKIP", "data/effdata not found", [], {})

    expected_ids = list(range(285, 315))  # 30 files: back(285..294), front(295..304), ring(305..314)
    expected_png_dims = {
        "x1": (248, 252),
        "x2": (496, 504),
        "x3": (744, 756),
        "x4": (992, 1008),
    }
    missing: list[dict[str, Any]] = []
    bad_size: list[dict[str, Any]] = []
    bad_header: list[dict[str, Any]] = []
    bad_img: list[dict[str, Any]] = []
    parity_mismatch: list[dict[str, Any]] = []
    check_new = (root / "New" / "data").exists()
    checked = 0
    checked_png = 0

    for eid in expected_ids:
        fname = f"DataEffect_{eid}"
        p_main = d_main / fname
        if not p_main.is_file():
            missing.append({"file": fname, "issue": "MISSING_IN_data"})
        else:
            raw = p_main.read_bytes()
            checked += 1
            if len(raw) != 215:
                bad_size.append({"file": fname, "issue": "BAD_LENGTH", "bytes": len(raw), "expected": 215})
            else:
                off = 0
                n_img = raw[off]
                off += 1
                if n_img != 16:
                    bad_header.append({"file": fname, "issue": "BAD_N_IMG", "n_img": n_img})
                else:
                    for idx in range(n_img):
                        img_id = raw[off]
                        x0 = raw[off + 1]
                        y0 = raw[off + 2]
                        w = raw[off + 3]
                        h = raw[off + 4]
                        off += 5
                        if img_id != idx or x0 > 255 or y0 > 255 or w > 255 or h > 255 or (x0 + w) > 248 or (y0 + h) > 252:
                            bad_header.append({
                                "file": fname,
                                "issue": "BAD_IMG_RECT",
                                "index": idx,
                                "img_id": img_id,
                                "rect": [x0, y0, w, h],
                            })
                            break
                    else:
                        n_frames = int.from_bytes(raw[off:off + 2], "big")
                        off += 2
                        if n_frames != 16:
                            bad_header.append({"file": fname, "issue": "BAD_N_FRAMES", "n_frames": n_frames})
                        else:
                            for fr in range(n_frames):
                                n_parts = raw[off]
                                dx = int.from_bytes(raw[off + 1:off + 3], "big", signed=True)
                                dy = int.from_bytes(raw[off + 3:off + 5], "big", signed=True)
                                iid = raw[off + 5]
                                off += 6
                                if n_parts != 1 or dx != -31 or dy != -58 or iid != fr:
                                    bad_header.append({
                                        "file": fname,
                                        "issue": "BAD_FRAME",
                                        "frame": fr,
                                        "n_parts": n_parts,
                                        "dx": dx,
                                        "dy": dy,
                                        "iid": iid,
                                    })
                                    break
                            else:
                                arr_len = int.from_bytes(raw[off:off + 2], "big")
                                off += 2
                                if arr_len != 16:
                                    bad_header.append({"file": fname, "issue": "BAD_ARR_LEN", "arr_len": arr_len})
                                else:
                                    for k in range(arr_len):
                                        entry = int.from_bytes(raw[off:off + 2], "big")
                                        off += 2
                                        if entry != k:
                                            bad_header.append({
                                                "file": fname,
                                                "issue": "BAD_ARR_ENTRY",
                                                "index": k,
                                                "value": entry,
                                            })
                                            break
                                    else:
                                        if off != 213 or raw[213:215] != b"\x00\x00":
                                            bad_header.append({"file": fname, "issue": "BAD_TAIL", "offset": off})

            if check_new:
                p_new = d_new / fname
                if not p_new.is_file():
                    parity_mismatch.append({"file": fname, "issue": "MISSING_IN_New"})
                else:
                    h_main = hashlib.sha256(raw).hexdigest()
                    h_new = hashlib.sha256(p_new.read_bytes()).hexdigest()
                    if h_main != h_new:
                        parity_mismatch.append({"file": fname, "issue": "SHA256_MISMATCH"})

        for zoom, exp_dims in expected_png_dims.items():
            png_name = f"ImgEffect_{eid}.png"
            png_rel = f"effect/{zoom}/{png_name}"
            p_png_main = img_main_base / zoom / png_name
            if not p_png_main.is_file():
                bad_img.append({"file": png_rel, "issue": "MISSING_IN_data"})
                continue
            png_bytes = p_png_main.read_bytes()
            checked_png += 1
            if len(png_bytes) < 24 or png_bytes[:8] != b"\x89PNG\r\n\x1a\n" or png_bytes[12:16] != b"IHDR":
                bad_img.append({"file": png_rel, "issue": "INVALID_PNG_HEADER"})
            else:
                w = int.from_bytes(png_bytes[16:20], "big")
                h = int.from_bytes(png_bytes[20:24], "big")
                if (w, h) != exp_dims:
                    bad_img.append({"file": png_rel, "issue": "BAD_PNG_DIMS", "actual": [w, h], "expected": list(exp_dims)})
            if check_new:
                p_png_new = img_new_base / zoom / png_name
                if not p_png_new.is_file():
                    parity_mismatch.append({"file": png_rel, "issue": "MISSING_IN_New"})
                else:
                    h_main = hashlib.sha256(png_bytes).hexdigest()
                    h_new = hashlib.sha256(p_png_new.read_bytes()).hexdigest()
                    if h_main != h_new:
                        parity_mismatch.append({"file": png_rel, "issue": "SHA256_MISMATCH"})

    findings = missing + bad_size + bad_header + bad_img + parity_mismatch
    status = "FAIL" if findings else "PASS"
    parity_note = (
        f"New/ parity={'OK' if not parity_mismatch else f'{len(parity_mismatch)} mismatch(es)'}"
        if check_new
        else "New/ skipped (not present)"
    )
    expected_png_total = len(expected_ids) * len(expected_png_dims)
    return CheckResult(
        name="aura_effects_integrity",
        status=status,
        summary=(
            f"Checked {checked}/{len(expected_ids)} DataEffect_285..314 & {checked_png}/{expected_png_total} ImgEffect PNGs (x1..x4): "
            f"{len(missing)} missing, {len(bad_size)} bad size, {len(bad_header)} bad struct, "
            f"{len(bad_img)} bad png; {parity_note}"
        ),
        findings=findings[:50],
        counts={
            "expected": len(expected_ids),
            "checked": checked,
            "expected_png": expected_png_total,
            "checked_png": checked_png,
            "missing": len(missing),
            "bad_size": len(bad_size),
            "bad_header": len(bad_header),
            "bad_img": len(bad_img),
            "parity_mismatch": len(parity_mismatch),
        },
    )


def scan_php_delimiters(text: str) -> list[str]:
    """Lightweight PHP tokenizer checking balanced (), {}, [] and closed strings/heredocs/comments."""
    errors: list[str] = []
    stack: list[tuple[str, int]] = []
    pairs = {")": "(", "}": "{", "]": "["}
    i = 0
    n = len(text)
    line = 1
    in_php = False

    def count_newlines(s: str) -> int:
        return s.count("\n")

    while i < n:
        if not in_php:
            idx = text.find("<?", i)
            if idx == -1:
                break
            line += count_newlines(text[i:idx])
            # Ignore <?xml declarations
            if text[idx:idx + 5].lower() == "<?xml" and (idx + 5 >= n or text[idx + 5] in " \t\r\n?"):
                i = idx + 5
                continue
            # Match <?php, <?=, or short <?
            if text[idx:idx + 5].lower() == "<?php" and (idx + 5 >= n or text[idx + 5] in " \t\r\n("):
                i = idx + 5
                in_php = True
                continue
            if text[idx:idx + 3] == "<?=":
                i = idx + 3
                in_php = True
                continue
            i = idx + 2
            in_php = True
            continue

        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if ch == "\n":
            line += 1
            i += 1
            continue
        if ch == "?" and nxt == ">":
            in_php = False
            i += 2
            continue
        # Line comment // or # (PHP 8 attributes #[...] are skipped as brackets)
        if (ch == "/" and nxt == "/") or (ch == "#" and nxt != "["):
            i += 2 if ch == "/" else 1
            while i < n and text[i] != "\n":
                if text[i] == "?" and i + 1 < n and text[i + 1] == ">":
                    in_php = False
                    i += 2
                    break
                i += 1
            continue
        # Block comment /* ... */
        if ch == "/" and nxt == "*":
            start_line = line
            end = text.find("*/", i + 2)
            if end == -1:
                errors.append(f"Unclosed block comment at line {start_line}")
                break
            line += count_newlines(text[i:end + 2])
            i = end + 2
            continue
        # Heredoc / Nowdoc <<<IDENT / <<<'IDENT' / <<<"IDENT"
        if text[i:i + 3] == "<<<":
            m = re.match(r"<<<[ \t]*(?:'([A-Za-z_][A-Za-z0-9_]*)'|\"([A-Za-z_][A-Za-z0-9_]*)\"|([A-Za-z_][A-Za-z0-9_]*))[ \t]*\r?\n", text[i:])
            if m:
                start_line = line
                label = m.group(1) or m.group(2) or m.group(3)
                line += 1
                pos = i + m.end()
                end_re = re.compile(rf"^[ \t]*{re.escape(label)};?[ \t]*\r?$", re.MULTILINE)
                em = end_re.search(text, pos)
                if not em:
                    errors.append(f"Unclosed heredoc/nowdoc '{label}' at line {start_line}")
                    break
                line += count_newlines(text[pos:em.end()])
                i = em.end()
                continue
        # Single-quoted, double-quoted, or backtick string
        if ch in ("'", '"', "`"):
            quote = ch
            start_line = line
            i += 1
            closed = False
            while i < n:
                c = text[i]
                if c == "\n":
                    line += 1
                if c == "\\" and i + 1 < n:
                    if text[i + 1] == "\n":
                        line += 1
                    i += 2
                    continue
                if c == quote:
                    i += 1
                    closed = True
                    break
                i += 1
            if not closed:
                errors.append(f"Unclosed {quote}...{quote} string starting at line {start_line}")
                break
            continue
        if ch in "({[":
            stack.append((ch, line))
        elif ch in ")}]":
            if not stack:
                errors.append(f"Unmatched closing '{ch}' at line {line}")
            else:
                top, top_line = stack.pop()
                if top != pairs[ch]:
                    errors.append(
                        f"Mismatched delimiter '{top}' (line {top_line}) closed by '{ch}' (line {line})"
                    )
        i += 1

    for top, top_line in stack[-5:]:
        errors.append(f"Unclosed '{top}' opened at line {top_line}")
    return errors


def check_php_static_brackets(root: Path) -> CheckResult:
    web = root / "web"
    if not web.exists():
        return CheckResult("php_static_brackets", "SKIP", "web/ not found", [], {"scanned": 0})
    scanned = 0
    findings: list[dict[str, Any]] = []
    for p in iter_files(web, {".php"}):
        scanned += 1
        try:
            text = p.read_text(encoding="utf-8", errors="replace")
        except OSError as exc:
            findings.append({"file": rel_str(root, p), "errors": [type(exc).__name__]})
            continue
        errs = scan_php_delimiters(text)
        if errs:
            findings.append({"file": rel_str(root, p), "errors": errs[:5]})
    status = "FAIL" if findings else "PASS"
    return CheckResult(
        name="php_static_brackets",
        status=status,
        summary=f"Scanned {scanned} PHP files: {len(findings)} files with bracket/string errors",
        findings=findings[:50],
        counts={"scanned": scanned, "files_with_errors": len(findings)},
    )


def run_gate(root: Path, extra_sql: list[Path]) -> dict[str, Any]:
    results = [
        check_utf8_no_bom(root),
        check_java_delimiters(root),
        check_event_manager_shadowing(root),
        check_writebyte_option_ceiling(root, extra_sql),
        check_node_syntax(root),
        check_php_static_brackets(root),
        check_aura_effects_integrity(root),
        check_datagame_versions(root),
        check_ps1_and_posts_polarity(root),
        check_tile_map_parity(root),
        check_hardcoded_secrets(root),
    ]
    fail_count = sum(1 for r in results if r.status == "FAIL")
    warn_count = sum(1 for r in results if r.status == "WARN")
    exit_code = 1 if fail_count > 0 else 0
    return {
        "root": str(root),
        "overall": "FAIL" if fail_count > 0 else ("WARN" if warn_count > 0 else "PASS"),
        "exit_code": exit_code,
        "fail_count": fail_count,
        "warn_count": warn_count,
        "checks": [asdict(r) for r in results],
    }


def print_human(report: dict[str, Any]) -> None:
    print(f"=== PRE-DEPLOY GATE (read-only) | root={report['root']} ===")
    for c in report["checks"]:
        tag = f"[{c['status']:4s}]"
        print(f"{tag} {c['name']}: {c['summary']}")
        if c["status"] in ("FAIL", "WARN") and c["findings"]:
            for f in c["findings"][:5]:
                print(f"       -> {f}")
            if len(c["findings"]) > 5:
                print(f"       -> ... (+{len(c['findings']) - 5} more)")
    print(
        f"=== OVERALL: {report['overall']} | "
        f"FAIL={report['fail_count']} WARN={report['warn_count']} | EXIT={report['exit_code']} ==="
    )


def main() -> int:
    default_root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description="Read-only pre-deploy QA gate for NRO SRCGAME.")
    parser.add_argument("--root", type=Path, default=default_root, help="Repository root directory")
    parser.add_argument("--json", action="store_true", help="Emit JSON report to stdout")
    parser.add_argument("--sql", nargs="*", default=[], help="Extra SQL files to check for >255 options")
    args = parser.parse_args()

    root = args.root.resolve()
    if not root.exists() or not root.is_dir():
        print(f"ERROR: invalid --root path: {root}", file=sys.stderr)
        return 2

    extra_sql = [Path(s).resolve() for s in args.sql]
    report = run_gate(root, extra_sql)
    if args.json:
        print(json.dumps(report, ensure_ascii=False, indent=2))
    else:
        print_human(report)
    return int(report["exit_code"])


if __name__ == "__main__":
    raise SystemExit(main())
