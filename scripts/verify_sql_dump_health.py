#!/usr/bin/env python3
"""Read-only SQL dump, scripts, and draft SQL health validator for NRO SRCGAME.

Windows PowerShell 5.1 safe. Pure Python 3.12 stdlib. Never modifies any file.
Exit codes:
  0 = PASS (0 errors in validated scope)
  1 = FAIL (1 or more errors found — expected on unpatched baseline dump)
  2 = Usage / invalid root path error
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter, defaultdict
from dataclasses import dataclass, asdict
from pathlib import Path
from typing import Any

SPRINT5_DRIFT_IDS = (
    [1990, 1991, 1993]
    + list(range(1930, 1933))
    + list(range(1940, 1960))
)


@dataclass
class CheckResult:
    name: str
    status: str  # PASS | WARN | FAIL | SKIP
    summary: str
    errors: list[dict[str, Any]]
    warnings: list[dict[str, Any]]
    counts: dict[str, int]


def strip_sql_comments(sql_text: str) -> str:
    """Strip --, #, and /* ... */ SQL comments preserving strings and newlines."""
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


def parse_values_tuples(values_blob: str) -> tuple[list[list[str]], list[str]]:
    """Parse MySQL VALUES (...),(...); blob into list of raw field lists.

    Returns (tuples, syntax_issues). Handles single-quoted strings with \\ and '' escapes.
    """
    tuples: list[list[str]] = []
    issues: list[str] = []
    i = 0
    n = len(values_blob)
    while i < n:
        while i < n and values_blob[i] in " \t\r\n,":
            i += 1
        if i >= n or values_blob[i] == ";":
            break
        if values_blob[i] != "(":
            issues.append(f"Unexpected char {values_blob[i]!r} at offset {i}: {values_blob[max(0,i-20):i+40]!r}")
            break
        i += 1
        fields: list[str] = []
        buf: list[str] = []
        in_sq = False
        closed = False
        while i < n:
            ch = values_blob[i]
            if in_sq:
                if ch == "\\" and i + 1 < n:
                    buf.append(ch)
                    buf.append(values_blob[i + 1])
                    i += 2
                    continue
                if ch == "'":
                    if i + 1 < n and values_blob[i + 1] == "'":
                        buf.append("''")
                        i += 2
                        continue
                    in_sq = False
                    buf.append(ch)
                    i += 1
                    continue
                buf.append(ch)
                i += 1
                continue
            if ch == "'":
                in_sq = True
                buf.append(ch)
                i += 1
            elif ch == ",":
                fields.append("".join(buf).strip())
                buf = []
                i += 1
            elif ch == ")":
                fields.append("".join(buf).strip())
                tuples.append(fields)
                closed = True
                i += 1
                break
            else:
                buf.append(ch)
                i += 1
        if in_sq:
            issues.append(f"Unterminated single-quoted string inside tuple #{len(tuples)+1}")
            break
        if not closed:
            issues.append(f"Unclosed tuple #{len(tuples)+1}")
            break
    return tuples, issues


def unquote_sql_str(val: str) -> str:
    if len(val) >= 2 and val[0] == "'" and val[-1] == "'":
        inner = val[1:-1]
        inner = inner.replace("''", "'").replace("\\'", "'").replace('\\"', '"').replace("\\n", "\n")
        return inner
    return val


def to_int(val: str, default: int = 0) -> int:
    try:
        return int(val)
    except ValueError:
        return default


def find_insert_lines(lines: list[str], table: str) -> list[tuple[int, str]]:
    pat = re.compile(rf"^INSERT\s+INTO\s+`?{re.escape(table)}`?\s+VALUES\s*", re.IGNORECASE)
    hits: list[tuple[int, str]] = []
    for idx, line in enumerate(lines, 1):
        if pat.match(line):
            hits.append((idx, line[pat.match(line).end():]))
    return hits


def check_item_shop_option(lines: list[str]) -> CheckResult:
    inserts = find_insert_lines(lines, "item_shop_option")
    if not inserts:
        return CheckResult("item_shop_option_cols", "SKIP", "No INSERT INTO item_shop_option found", [], [], {})
    errors: list[dict[str, Any]] = []
    total = 0
    for ln, blob in inserts:
        tuples, issues = parse_values_tuples(blob)
        for iss in issues:
            errors.append({"line": ln, "issue": iss})
        for idx, t in enumerate(tuples, 1):
            total += 1
            if len(t) != 4:
                errors.append({
                    "line": ln,
                    "tuple_index": idx,
                    "cols": len(t),
                    "expected": 4,
                    "sample": "(" + ",".join(t) + ")",
                })
    status = "FAIL" if errors else "PASS"
    return CheckResult(
        name="item_shop_option_cols",
        status=status,
        summary=f"Parsed {total} tuples in item_shop_option (expected 4 cols): {len(errors)} mismatch/syntax error(s)",
        errors=errors[:25],
        warnings=[],
        counts={"total_tuples": total, "mismatches": len(errors)},
    )


def check_posts_splicing(lines: list[str]) -> CheckResult:
    inserts = find_insert_lines(lines, "posts")
    if not inserts:
        return CheckResult("posts_splicing_quotes", "SKIP", "No INSERT INTO posts found", [], [], {})
    errors: list[dict[str, Any]] = []
    warnings: list[dict[str, Any]] = []
    for ln, blob in inserts:
        # Direct splicing detector: unescaped post id immediately embedded inside a string or missing close quote
        if re.search(r"chiêu 3,\s*\(124,", blob):
            errors.append({
                "line": ln,
                "issue": "POST_109_124_SPLICED",
                "detail": "Post #109 `noidung` is truncated and splices directly into `(124,` without closing quote/tuple",
            })
        tuples, issues = parse_values_tuples(blob)
        for iss in issues:
            errors.append({"line": ln, "issue": "PARSE_ERROR", "detail": iss})
        for idx, t in enumerate(tuples, 1):
            if len(t) != 11:
                errors.append({
                    "line": ln,
                    "issue": "COL_COUNT_MISMATCH",
                    "tuple_index": idx,
                    "post_id": t[0] if t else "?",
                    "cols": len(t),
                    "expected": 11,
                })
            # Check if a post string contains another post marker like ",(124,'"
            if len(t) >= 3 and re.search(r",\s*\(\d{2,4}\s*,\s*'\[", t[2]):
                errors.append({
                    "line": ln,
                    "issue": "EMBEDDED_TUPLE_IN_NOIDUNG",
                    "post_id": t[0],
                    "detail": "Found `,(<id>,'[` sequence inside `noidung` text (broken quote escaping/splicing)",
                })
            if len(t) >= 9:
                pid = t[0]
                if pid in ("109", "124"):
                    warnings.append({"line": ln, "post_id": pid, "trangthai": t[8]})
    status = "FAIL" if errors else "PASS"
    return CheckResult(
        name="posts_splicing_quotes",
        status=status,
        summary=f"Checked `posts` INSERT: {len(errors)} splicing/quote/column error(s)",
        errors=errors[:25],
        warnings=warnings,
        counts={"errors": len(errors)},
    )


def check_intrinsic_dupes(lines: list[str]) -> CheckResult:
    inserts = find_insert_lines(lines, "intrinsic")
    if not inserts:
        return CheckResult("intrinsic_duplicates", "SKIP", "No INSERT INTO intrinsic found", [], [], {})
    ids: list[str] = []
    errors: list[dict[str, Any]] = []
    for ln, blob in inserts:
        tuples, issues = parse_values_tuples(blob)
        for iss in issues:
            errors.append({"line": ln, "issue": iss})
        for t in tuples:
            if t:
                ids.append(t[0])
    cnt = Counter(ids)
    dupes = {k: v for k, v in cnt.items() if v > 1}
    if dupes:
        ratio = round(len(ids) / max(1, len(cnt)), 2)
        errors.append({
            "issue": "INTRINSIC_DUPLICATE_ROWS",
            "total_rows": len(ids),
            "unique_ids": len(cnt),
            "duplication_factor": ratio,
            "sample_counts": dict(list(dupes.items())[:5]),
        })
    status = "FAIL" if errors else "PASS"
    return CheckResult(
        name="intrinsic_duplicates",
        status=status,
        summary=f"intrinsic rows={len(ids)}, unique_ids={len(cnt)}, duplicated_ids={len(dupes)}",
        errors=errors,
        warnings=[],
        counts={"total_rows": len(ids), "unique_ids": len(cnt), "duplicated_ids": len(dupes)},
    )


def check_item_shop_arbitrage(lines: list[str]) -> CheckResult:
    tab_inserts = find_insert_lines(lines, "tab_shop")
    shop_inserts = find_insert_lines(lines, "item_shop")
    tpl_inserts = find_insert_lines(lines, "item_template")
    if not (tab_inserts and shop_inserts and tpl_inserts):
        return CheckResult("item_shop_arbitrage", "SKIP", "Missing tab_shop/item_shop/item_template INSERTs", [], [], {})

    valid_tabs: set[int] = set()
    for _, blob in tab_inserts:
        tuples, _ = parse_values_tuples(blob)
        for t in tuples:
            if t:
                valid_tabs.add(to_int(t[0], -1))

    tpl_gold: dict[int, tuple[str, int]] = {}
    for _, blob in tpl_inserts:
        tuples, _ = parse_values_tuples(blob)
        for t in tuples:
            # (id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, ...)
            if len(t) >= 12:
                tpl_gold[to_int(t[0], -1)] = (unquote_sql_str(t[3]), to_int(t[10], 0))

    live_arb: list[dict[str, Any]] = []
    orphan_arb: list[dict[str, Any]] = []
    orphan_tabs: Counter[int] = Counter()
    total_rows = 0

    for ln, blob in shop_inserts:
        tuples, _ = parse_values_tuples(blob)
        for t in tuples:
            # (id, tab_id, temp_id, is_new, is_sell, type_sell, cost, icon_spec, create_time)
            if len(t) < 8:
                continue
            total_rows += 1
            is_id = to_int(t[0], -1)
            tab_id = to_int(t[1], -1)
            temp_id = to_int(t[2], -1)
            is_sell = to_int(t[4], 0)
            type_sell = to_int(t[5], -1)
            cost = to_int(t[6], 0)
            is_orphan = tab_id not in valid_tabs
            if is_orphan:
                orphan_tabs[tab_id] += 1
            name, gold_val = tpl_gold.get(temp_id, ("?", 0))
            if type_sell == 0 and is_sell == 1 and cost > 0 and gold_val > 0:
                resale = gold_val if temp_id == 457 else max(1, gold_val // 4)
                if resale > cost:
                    entry = {
                        "line": ln,
                        "item_shop_id": is_id,
                        "tab_id": tab_id,
                        "temp_id": temp_id,
                        "name": name,
                        "buy_gold": cost,
                        "resale_gold": resale,
                        "profit": resale - cost,
                        "status": "ORPHAN_DORMANT" if is_orphan else "LIVE",
                    }
                    if is_orphan:
                        orphan_arb.append(entry)
                    else:
                        live_arb.append(entry)

    warnings = orphan_arb + [
        {"issue": "ORPHAN_TAB_ROWS", "tab_id": tid, "row_count": cnt}
        for tid, cnt in sorted(orphan_tabs.items())
    ]
    status = "FAIL" if live_arb else ("WARN" if (orphan_arb or orphan_tabs) else "PASS")
    return CheckResult(
        name="item_shop_arbitrage",
        status=status,
        summary=(
            f"Scanned {total_rows} item_shop rows: {len(live_arb)} LIVE arbitrage, "
            f"{len(orphan_arb)} orphan-tab arbitrage, orphan tabs={dict(sorted(orphan_tabs.items()))}"
        ),
        errors=live_arb,
        warnings=warnings[:30],
        counts={
            "total_rows": total_rows,
            "live_arbitrage": len(live_arb),
            "orphan_arbitrage": len(orphan_arb),
            "orphan_tab_rows": sum(orphan_tabs.values()),
        },
    )


def check_item_template_sprint5_drift(lines: list[str]) -> CheckResult:
    tpl_inserts = find_insert_lines(lines, "item_template")
    if not tpl_inserts:
        return CheckResult("item_template_sprint5_drift", "SKIP", "No INSERT INTO item_template found", [], [], {})
    by_id: dict[int, tuple[str, int]] = {}
    for _, blob in tpl_inserts:
        tuples, _ = parse_values_tuples(blob)
        for t in tuples:
            if len(t) >= 8:
                by_id[to_int(t[0], -1)] = (unquote_sql_str(t[3]).strip(), to_int(t[6], 0))

    blanks: list[int] = []
    missing: list[int] = []
    for iid in SPRINT5_DRIFT_IDS:
        if iid not in by_id:
            missing.append(iid)
        else:
            name, icon_id = by_id[iid]
            if not name or icon_id == 0:
                blanks.append(iid)

    errors: list[dict[str, Any]] = []
    if blanks:
        errors.append({"issue": "BLANK_SPRINT5_ITEM_TEMPLATES", "count": len(blanks), "ids": blanks})
    if missing:
        errors.append({"issue": "MISSING_SPRINT5_ITEM_TEMPLATES", "count": len(missing), "ids": missing})
    status = "FAIL" if errors else "PASS"
    return CheckResult(
        name="item_template_sprint5_drift",
        status=status,
        summary=(
            f"Checked {len(SPRINT5_DRIFT_IDS)} Sprint 5 item IDs (1990,1991,1993,1930-1932,1940-1959): "
            f"{len(blanks)} blank (name='' or icon_id=0), {len(missing)} missing"
        ),
        errors=errors,
        warnings=[],
        counts={"checked": len(SPRINT5_DRIFT_IDS), "blank": len(blanks), "missing": len(missing)},
    )


def find_utf8mb3_and_emoji(path_label: str, text: str) -> tuple[list[dict[str, Any]], list[dict[str, Any]]]:
    mb3: list[dict[str, Any]] = []
    emoji: list[dict[str, Any]] = []
    for idx, line in enumerate(text.splitlines(), 1):
        if "utf8mb3" in line.lower():
            mb3.append({"file": path_label, "line": idx, "snippet": line.strip()[:120]})
        four_byte = [ch for ch in line if ord(ch) > 0xFFFF]
        if four_byte:
            emoji.append({
                "file": path_label,
                "line": idx,
                "count": len(four_byte),
                "sample_codepoints": [f"U+{ord(c):X}" for c in four_byte[:4]],
            })
    return mb3, emoji


def check_utf8mb3_and_emoji_dump(root: Path, dump_text: str, script_files: list[Path]) -> CheckResult:
    mb3, emoji = find_utf8mb3_and_emoji("sql/nro_dev_latest.sql", dump_text)
    for sp in script_files:
        txt = sp.read_text(encoding="utf-8", errors="replace")
        m, e = find_utf8mb3_and_emoji(str(sp.relative_to(root)).replace("\\", "/"), txt)
        mb3.extend(m)
        emoji.extend(e)
    warnings = mb3[:20] + emoji[:20]
    status = "WARN" if (mb3 or emoji) else "PASS"
    return CheckResult(
        name="utf8mb3_and_emoji_traps",
        status=status,
        summary=(
            f"Found {len(mb3)} `utf8mb3` declaration line(s) and "
            f"{len(emoji)} line(s) containing 4-byte UTF-8 (>U+FFFF / emoji)"
        ),
        errors=[],
        warnings=warnings,
        counts={"utf8mb3_lines": len(mb3), "four_byte_lines": len(emoji)},
    )


def validate_sql_file_structure(root: Path, path: Path, is_draft: bool) -> tuple[list[dict[str, Any]], list[dict[str, Any]]]:
    errors: list[dict[str, Any]] = []
    warnings: list[dict[str, Any]] = []
    rel = str(path.relative_to(root)).replace("\\", "/")
    raw = path.read_bytes()
    if raw.startswith(b"\xef\xbb\xbf"):
        errors.append({"file": rel, "issue": "UTF8_BOM"})
        raw = raw[3:]
    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError as exc:
        errors.append({"file": rel, "issue": "INVALID_UTF8", "pos": exc.start})
        return errors, warnings

    cleaned = strip_sql_comments(text)

    # Balanced single quotes and parens outside strings
    in_sq = False
    paren_depth = 0
    i = 0
    n = len(cleaned)
    while i < n:
        ch = cleaned[i]
        if in_sq:
            if ch == "\\" and i + 1 < n:
                i += 2
                continue
            if ch == "'":
                if i + 1 < n and cleaned[i + 1] == "'":
                    i += 2
                    continue
                in_sq = False
            i += 1
            continue
        if ch == "'":
            in_sq = True
        elif ch == "(":
            paren_depth += 1
        elif ch == ")":
            paren_depth -= 1
            if paren_depth < 0:
                errors.append({"file": rel, "issue": "UNMATCHED_CLOSE_PAREN"})
                break
        i += 1
    if in_sq:
        errors.append({"file": rel, "issue": "UNCLOSED_SINGLE_QUOTE"})
    if paren_depth > 0:
        errors.append({"file": rel, "issue": f"UNCLOSED_PARENS({paren_depth})"})

    # Active item_option_template > 255 check
    option_rows: list[int] = []
    ins_re = re.compile(
        r"\bINSERT\s+(?:IGNORE\s+)?INTO\s+`?item_option_template`?\b[^;]*?\bVALUES\s*(.+?);",
        re.IGNORECASE | re.DOTALL,
    )
    for m in ins_re.finditer(cleaned):
        for tm in re.finditer(r"\(\s*(\d+)\s*,", m.group(1)):
            opt_id = int(tm.group(1))
            option_rows.append(opt_id)
            if opt_id > 255:
                errors.append({"file": rel, "issue": "ACTIVE_OPTION_GT_255", "option_id": opt_id})
    if len(option_rows) > 255:
        warnings.append({
            "file": rel,
            "issue": "OPTION_TEMPLATE_COUNT_GT_255",
            "row_count": len(option_rows),
            "note": "item_option_template has > 255 rows; IDs >= 255 are omitted by writeByte until FE widens to writeShort",
        })
    upd_re = re.compile(
        r"\bUPDATE\s+`?item_option_template`?\b[^;]*?\bWHERE\b[^;]*?\bid\s*=\s*(\d+)",
        re.IGNORECASE | re.DOTALL,
    )
    for m in upd_re.finditer(cleaned):
        opt_id = int(m.group(1))
        if opt_id > 255:
            errors.append({"file": rel, "issue": "ACTIVE_OPTION_UPDATE_GT_255", "option_id": opt_id})

    if is_draft:
        if "SET NAMES UTF8MB4" not in text.upper() and "SET NAMES `UTF8MB4`" not in text.upper():
            # Case-insensitive check
            if not re.search(r"SET\s+NAMES\s+utf8mb4", cleaned, re.IGNORECASE):
                warnings.append({"file": rel, "issue": "MISSING_SET_NAMES_UTF8MB4"})
        if re.search(r"\bTRUNCATE\s+TABLE\b", cleaned, re.IGNORECASE):
            errors.append({"file": rel, "issue": "FORBIDDEN_TRUNCATE_IN_DRAFT"})
        if re.search(r"\bDROP\s+TABLE\b(?!\s+IF\s+EXISTS)", cleaned, re.IGNORECASE):
            errors.append({"file": rel, "issue": "UNCONDITIONAL_DROP_TABLE_IN_DRAFT"})
        if re.search(r"\butf8mb3\b", cleaned, re.IGNORECASE):
            errors.append({"file": rel, "issue": "UTF8MB3_IN_DRAFT"})
    return errors, warnings


def check_sql_collection(root: Path, name: str, files: list[Path], is_draft: bool) -> CheckResult:
    if not files:
        return CheckResult(name, "SKIP", f"No SQL files found for {name}", [], [], {})
    all_errors: list[dict[str, Any]] = []
    all_warnings: list[dict[str, Any]] = []
    for f in files:
        errs, warns = validate_sql_file_structure(root, f, is_draft=is_draft)
        all_errors.extend(errs)
        all_warnings.extend(warns)
    status = "FAIL" if all_errors else ("WARN" if all_warnings else "PASS")
    return CheckResult(
        name=name,
        status=status,
        summary=(
            f"Validated {len(files)} file(s): {len(all_errors)} error(s), {len(all_warnings)} warning(s)"
        ),
        errors=all_errors[:50],
        warnings=all_warnings[:30],
        counts={"files": len(files), "errors": len(all_errors), "warnings": len(all_warnings)},
    )


def run_validator(root: Path, strict_drafts: bool = False) -> dict[str, Any]:
    dump_path = root / "sql" / "nro_dev_latest.sql"
    script_files = sorted((root / "scripts").glob("*.sql")) if (root / "scripts").exists() else []
    draft_files = sorted((root / "docs" / "research" / "sql_drafts").glob("*.sql")) if (
        (root / "docs" / "research" / "sql_drafts").exists()
    ) else []

    results: list[CheckResult] = []
    if dump_path.exists():
        dump_text = dump_path.read_text(encoding="utf-8", errors="replace")
        dump_lines = dump_text.splitlines()
        results.extend([
            check_item_shop_option(dump_lines),
            check_posts_splicing(dump_lines),
            check_intrinsic_dupes(dump_lines),
            check_item_shop_arbitrage(dump_lines),
            check_item_template_sprint5_drift(dump_lines),
            check_utf8mb3_and_emoji_dump(root, dump_text, script_files),
        ])
    else:
        results.append(CheckResult("dump_missing", "FAIL", f"{dump_path} not found", [], [], {}))

    results.append(check_sql_collection(root, "scripts_sql_health", script_files, is_draft=False))
    draft_res = check_sql_collection(root, "draft_sql_health", draft_files, is_draft=True)
    results.append(draft_res)

    if strict_drafts:
        fail_count = 1 if draft_res.status == "FAIL" else 0
    else:
        fail_count = sum(1 for r in results if r.status == "FAIL")
    warn_count = sum(1 for r in results if r.status == "WARN")
    exit_code = 1 if fail_count > 0 else 0
    return {
        "root": str(root),
        "strict_drafts_only": strict_drafts,
        "overall": "FAIL" if fail_count > 0 else ("WARN" if warn_count > 0 else "PASS"),
        "exit_code": exit_code,
        "fail_count": fail_count,
        "warn_count": warn_count,
        "draft_files": [f.name for f in draft_files],
        "checks": [asdict(r) for r in results],
    }


def print_human(report: dict[str, Any]) -> None:
    mode = "strict-drafts" if report["strict_drafts_only"] else "full"
    print(f"=== SQL DUMP HEALTH VALIDATOR (read-only, mode={mode}) | root={report['root']} ===")
    for c in report["checks"]:
        print(f"[{c['status']:4s}] {c['name']}: {c['summary']}")
        for e in c["errors"][:5]:
            print(f"       ERR : {e}")
        if len(c["errors"]) > 5:
            print(f"       ERR : ... (+{len(c['errors']) - 5} more)")
        for w in c["warnings"][:3]:
            print(f"       WARN: {w}")
        if len(c["warnings"]) > 3:
            print(f"       WARN: ... (+{len(c['warnings']) - 3} more)")
    print(
        f"=== OVERALL: {report['overall']} | "
        f"FAIL={report['fail_count']} WARN={report['warn_count']} | EXIT={report['exit_code']} ==="
    )


def main() -> int:
    default_root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description="Read-only SQL dump & draft health validator for NRO SRCGAME.")
    parser.add_argument("--root", type=Path, default=default_root, help="Repository root directory")
    parser.add_argument("--json", action="store_true", help="Emit JSON report to stdout")
    parser.add_argument("--strict-drafts", action="store_true", help="Exit code depends only on docs/research/sql_drafts/*.sql")
    args = parser.parse_args()

    root = args.root.resolve()
    if not root.exists() or not root.is_dir():
        print(f"ERROR: invalid --root path: {root}", file=sys.stderr)
        return 2

    report = run_validator(root, strict_drafts=args.strict_drafts)
    if args.json:
        print(json.dumps(report, ensure_ascii=False, indent=2))
    else:
        print_human(report)
    return int(report["exit_code"])


if __name__ == "__main__":
    raise SystemExit(main())
