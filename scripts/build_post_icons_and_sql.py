#!/usr/bin/env python3
"""Build original x4 item icons + PHP icon map + icon-enriched post SQL files.

1. Parses authoritative `item_template` from `sql/nro_dev_latest.sql` and newer
   overlay patches in `scripts/*.sql` (including UPDATE and INSERT statements).
2. Copies unmodified original PNGs from `New/data/icon/x4/<icon_id>.png`
   (fallback: `New/data/icon/x2/` -> `New/data/icon/x1/` -> `IconNew/`) into
   `web/images/icons_x4/<icon_id>.png`, verifying PNG integrity with Pillow.
3. Generates `web/includes/item_icons_map.php` with `id => ['icon', 'name']`.
4. Idempotently enriches all 9 post SQL files with `[item:ID]` tags for named
   items that do not already carry `#ID` on the same line (preserving line count
   and exact SQL escaping/formatting, UTF-8 no BOM, pure LF).
5. Generates the single canonical bundle `scripts/posts_all_with_x4_icons.sql`
   covering posts #101-#140 with `SET NAMES utf8mb4;` and `ON DUPLICATE KEY UPDATE`.
"""

from __future__ import annotations

import pathlib
import re
import shutil
import subprocess
import sys
from typing import Dict, List, Optional, Sequence, Tuple

try:
    from PIL import Image
except ImportError:
    print("ERROR: Pillow is required to verify PNG icon integrity.", file=sys.stderr)
    sys.exit(1)

ROOT = pathlib.Path(__file__).resolve().parent.parent

BASE_DUMP = ROOT / "sql" / "nro_dev_latest.sql"
OVERLAY_SQLS: Sequence[str] = (
    "scripts/sprint4a_costumes_iconnew.sql",
    "scripts/sprint4a1_da_cap_10.sql",
    "scripts/chichi_shop_and_ice_bag.sql",
    "scripts/fix_chichi_shop_combined.sql",
    "scripts/sprint5_expansion_all.sql",
    "scripts/sprint6_tower_battlepass.sql",
    "scripts/sprint7b_event_engine_v2.sql",
    "scripts/sprint8_rebirth_pet2.sql",
    "scripts/sprint9_perf_newbie_monetize.sql",
    "scripts/add_skh_full_star_c5_c12_boxes.sql",
    "scripts/enable_all_features_and_giap6_icon.sql",
    "scripts/sprint10_bt5_and_bt4_upgrade.sql",
)

ICON_SOURCES: Sequence[Tuple[str, pathlib.Path]] = (
    ("x4", ROOT / "New" / "data" / "icon" / "x4"),
    ("x2", ROOT / "New" / "data" / "icon" / "x2"),
    ("x1", ROOT / "New" / "data" / "icon" / "x1"),
)
ICONNEW_ROOT = ROOT / "IconNew"
_ICONNEW_INDEX: Optional[Dict[int, pathlib.Path]] = None


def get_iconnew_index() -> Dict[int, pathlib.Path]:
    global _ICONNEW_INDEX
    if _ICONNEW_INDEX is None:
        _ICONNEW_INDEX = {}
        if ICONNEW_ROOT.is_dir():
            for p in ICONNEW_ROOT.rglob("*.png"):
                if p.stem.isdigit():
                    iid = int(p.stem)
                    # Prefer shallower or x4-named subfolder if duplicated
                    if iid not in _ICONNEW_INDEX or "x4" in str(p).lower():
                        _ICONNEW_INDEX[iid] = p
    return _ICONNEW_INDEX

OUT_ICON_DIR = ROOT / "web" / "images" / "icons_x4"
OUT_PHP_MAP = ROOT / "web" / "includes" / "item_icons_map.php"
OUT_MASTER_SQL = ROOT / "scripts" / "posts_all_with_x4_icons.sql"

# Order matters for canonical deduplication of duplicate post IDs (109, 111, 116, 123).
POST_SQL_FILES: Sequence[str] = (
    "scripts/forum_seed_posts.sql",
    "scripts/event_npc_and_guides_patch.sql",
    "scripts/post_123_maps_bosses_guide.sql",
    "scripts/post_131_big_update_features_guide.sql",
    "scripts/post_132_giap_tap_luyen_cap_6.sql",
    "scripts/post_133_thap_vo_tan_boss_the_gioi_bang_chien.sql",
    "scripts/post_134_chuyen_sinh_detu2_codex.sql",
    "scripts/post_135_mega_audit_aura3_update.sql",
    "scripts/posts_136_140_complete_guides_illustrated.sql",
    "scripts/post_141_co_che_do_thien_su.sql",
)

# Curated core item IDs to guarantee icon availability even when referenced by name.
CURATED_ITEM_IDS: Sequence[int] = (
    # Dragon Balls 1s-7s, Ice Dragon Balls 1s-7s & currency/essentials
    14, 15, 16, 17, 18, 19, 20,
    925, 926, 927, 928, 929, 930, 931,
    60, 61, 62, 63, 64, 65,
    77, 190, 193, 194, 457, 568, 590, 595, 718, 861, 1229,
    # Porata BT1-BT5 & materials
    454, 921, 933, 934, 935, 1819, 1820, 1930, 1931, 1932, 1933, 1934, 1935,
    # Training Armor 1-6
    529, 530, 531, 534, 535, 536, 1716, 1869, 1904,
    # Food (Thức ăn) & Thiên Sứ shards
    663, 664, 665, 666, 667,
    1066, 1067, 1068, 1069, 1070,
    # Stones, Sao Pha Lê, Protection, Upgrade/Luck, Formulas, +10 stone
    220, 221, 222, 223, 224,
    441, 442, 443, 444, 445, 446, 447,
    674, 987, 1071, 1072, 1073, 1074, 1075, 1076, 1077, 1078,
    1079, 1080, 1081, 1082, 1083, 1084, 1085, 1086, 1960,
    # Thần Linh / Hủy Diệt / Thiên Sứ / Đại Thiên Sứ
    *range(555, 568),
    *range(650, 663),
    *range(1048, 1063),
    *range(1940, 1955),
    *range(1955, 1960),
    # SKH, Books, VIP/Event Boxes & QoL
    380, 462, 465, 466, 467, 468, 579, 585,
    648, 649, 737, 753, 886, 887, 888, 889, 890, 891,
    899, 901, 1044, 1099, 1100, 1173, 1214, 1283, 1285, 1304,
    1312, 1313, 1444, 1445, 1446, 1447, 1448, 1449,
    1459, 1460, 1461, 1462, 1463, 1537, 1542,
    1608, 1614, 1615, 1616, 1628, 1629,
    1634, 1635, 1655, 1656, 1701, 1747, 1749, 1751,
    1791, 1794, 1795, 1840,
    *range(1895, 1904),
    *range(1961, 1964),
    1988,
    *range(1990, 2006),
)

# Verified phrase -> exact item_template.id mapping from sql/nro_dev_latest.sql + overlays.
# Longest phrases match first; never inserted if `#ID` for that item is already on the line.
CURATED_PHRASE_MAP: Sequence[Tuple[str, int]] = (
    ("Giáp Tập Luyện Cấp 6", 1904),
    ("Giáp tập luyện cấp 6", 1904),
    ("Giáp Luyện Tập Cấp 6", 1904),
    ("Giáp Tập Luyện Cấp 5", 1869),
    ("Giáp tập luyện cấp 5", 1869),
    ("Giáp Luyện Tập Cấp 5", 1869),
    ("Giáp LT Cấp 5", 1869),
    ("Giáp Tập Luyện Cấp 4", 1716),
    ("Giáp tập luyện cấp 4", 1716),
    ("Giáp Luyện Tập Cấp 4", 1716),
    ("Túi Ngọc Rồng Băng", 1895),
    ("Hộp Gogeta Super Day VIP", 1896),
    ("Hộp Gogeta Xeno Day VIP", 1897),
    ("Hộp Vegito CC Day VIP", 1898),
    ("Hộp Quà Goku Day VIP", 1840),
    ("Hộp quà Goku Day VIP", 1840),
    ("Hộp quà Black Friday", 1747),
    ("Hộp Quà Thiên Sứ", 1902),
    ("Hộp quà Thiên Sứ", 1902),
    ("Hộp thần linh", 1537),
    ("Hộp SKH Trái Đất Full Sao", 1961),
    ("Hộp SKH Namek Full Sao", 1962),
    ("Hộp SKH Xayda Full Sao", 1963),
    ("Thỏi Vàng NRJ", 1903),
    ("Bông tai Porata cấp 4", 1930),
    ("Bông tai cấp 4", 1930),
    ("Porata Cấp 4", 1930),
    ("Porata cấp 4", 1930),
    ("Bông tai Porata cấp 3", 1819),
    ("Bông tai cấp 3", 1819),
    ("Porata Cấp 3", 1819),
    ("Porata cấp 3", 1819),
    ("Bông tai Porata cấp 2", 921),
    ("Bông tai cấp 2", 921),
    ("Porata Cấp 2", 921),
    ("Porata cấp 2", 921),
    ("Bông tai Porata cấp 1", 454),
    ("Bông tai cấp 1", 454),
    ("Porata Cấp 1", 454),
    ("Porata cấp 1", 454),
    ("Mảnh vỡ bông tai cấp 4", 1931),
    ("Mảnh vỡ BT4", 1931),
    ("Mảnh vỡ bông tai cấp 3", 1820),
    ("Mảnh vỡ BT3", 1820),
    ("Mảnh vỡ bông tai", 933),
    ("Mảnh hồn bông tai", 934),
    ("Khóa Chỉ Số BT4", 1932),
    ("Khóa chỉ số BT4", 1932),
    ("Đá xanh lam", 935),
    ("Đá nâng cấp +10", 1960),
    ("Đá bảo vệ", 987),
    ("Đá ngũ sắc", 674),
    ("Đá nâng cấp", 1078),
    ("Đá may mắn", 1083),
    ("Công thức VIP", 1084),
    ("Hộp quà Giáng Sinh", 648),
    ("Hộp quà giáng sinh", 648),
    ("Tất, vớ giáng sinh", 649),
    ("Tất, vớ Giáng Sinh", 649),
    ("Tất (vớ) Giáng Sinh", 649),
    ("Tất vớ", 649),
    ("Ngọc rồng băng 1 sao", 925),
    ("Ngọc rồng băng 2 sao", 926),
    ("Ngọc rồng băng 3 sao", 927),
    ("Ngọc rồng băng 4 sao", 928),
    ("Ngọc rồng băng 5 sao", 929),
    ("Ngọc rồng băng 6 sao", 930),
    ("Ngọc rồng băng 7 sao", 931),
    ("Ngọc Rồng 1 sao", 14),
    ("Ngọc Rồng 2 sao", 15),
    ("Ngọc Rồng 3 sao", 16),
    ("Ngọc Rồng 4 sao", 17),
    ("Ngọc Rồng 5 sao", 18),
    ("Ngọc Rồng 6 sao", 19),
    ("Ngọc Rồng 7 sao", 20),
    ("Thỏi vàng", 457),
    ("Thỏi Vàng", 457),
    ("Hồng ngọc", 861),
    ("Trứng Mabư", 568),
    ("Trứng Mabu", 568),
    ("Mảnh Thiên Sứ", 1066),
    ("Bánh Pudding", 663),
    ("Xúc xích", 664),
    ("Kem dâu", 665),
    ("Mì ly", 666),
    ("Sushi", 667),
    ("Viên Capsule kì bí", 380),
    ("Capsule Đặc Biệt", 194),
    ("Capsule VIP", 194),
    ("Capsule Vỡ", 1634),
    ("Capsule Kích Hoạt", 1655),
    ("Khoáng tái chế", 1656),
    ("Bình hút năng lượng", 1795),
    ("Mảnh Khỉ Oozaru", 1791),
    ("Bí kíp tuyệt kỹ", 1229),
    ("Sách Tuyệt Kỹ 1", 1044),
    ("Sách Tuyệt Kỹ", 1044),
    ("Kìm bấm giấy", 1285),
    ("Cuốn sách cũ", 1283),
    ("Con dấu", 1794),
    ("Cỏ 4 lá", 1635),
    ("Cỏ bốn lá", 1635),
    ("Kiếm Gỗ", 1304),
    ("Người tuyết băng giá", 1449),
    ("Người tuyết", 1448),
    ("Mũi cà rốt", 1444),
    ("Tảng tuyết", 1445),
    ("Tay gỗ", 1446),
    ("Khăn choàng", 1447),
    ("Dây kim tuyến", 1462),
    ("Móc treo Noel", 1463),
    ("Hộp bánh Trung Thu đặc biệt", 1701),
    ("Capsule Trung Thu", 737),
    ("Bánh TT Gà Quay", 890),
    ("Bánh Gà Quay", 890),
    ("Bánh Thập Cẩm", 891),
    ("Bánh TT Hạt Sen", 1313),
    ("Bánh Hạt Sen", 1313),
    ("Trứng vịt muối", 886),
    ("Gà quay nguyên con", 887),
    ("Bột mì", 888),
    ("Đậu xanh", 889),
    ("Hạt sen", 1312),
    ("Củ cà rốt", 462),
    ("Đuôi khỉ", 579),
    ("Lồng đèn", 467),
    ("Chậu Hoa Hồng Xanh", 1099),
    ("Chậu hoa hồng xanh", 1099),
    ("Chậu Hoa Ăn Thịt", 1100),
    ("Chậu hoa ăn thịt", 1100),
    ("Kẹo một mắt", 899),
    ("Kẹo bàn tay", 901),
    ("Bánh Chưng", 753),
    ("Bánh Dầy", 1542),
    ("Cơm nếp", 1214),
    ("Bí ngô", 585),
    ("Sao Pha Lê", 441),
)

# Context words immediately before `#ID` that indicate NON-item IDs (skip auto-icon in SQL & PHP).
NON_ITEM_PREFIX_RE = re.compile(
    r"(?:bài|post|map|bản\s+đồ|npc|boss|tầng|kênh|top|hạng|mốc|nv|nhiệm\s+vụ|"
    r"set|option|opt|dòng|chỉ\s+số|số|sprint|wave|suite|đợt|cấp|lv\.?|slot|ô|"
    r"tab|khu|zone|giai\s+đoạn|gói|phần|bước|mục|chương|tập|aura|eff|effect|"
    r"danh\s+hiệu|badge|kỹ\s+năng|skill|id|câu|phút|giây|giờ|ngày|tuần|tháng|"
    r"season|mùa|bậc|phòng|chặng|lượt|hệ|mã)\s*$",
    re.IGNORECASE,
)


def parse_sql_string(s: str, i: int) -> Tuple[str, int]:
    """Parse a MySQL single-quoted string starting at s[i] == "'"."""
    assert s[i] == "'"
    i += 1
    out: List[str] = []
    n = len(s)
    while i < n:
        ch = s[i]
        if ch == "\\":
            if i + 1 < n:
                nxt = s[i + 1]
                esc_map = {
                    "n": "\n",
                    "r": "\r",
                    "t": "\t",
                    "0": "\x00",
                    "b": "\b",
                    "Z": "\x1a",
                    "'": "'",
                    '"': '"',
                    "\\": "\\",
                }
                out.append(esc_map.get(nxt, nxt))
                i += 2
                continue
        elif ch == "'":
            if i + 1 < n and s[i + 1] == "'":
                out.append("'")
                i += 2
                continue
            return "".join(out), i + 1
        out.append(ch)
        i += 1
    raise ValueError("Unterminated SQL string literal")


def escape_sql_string(val: str) -> str:
    """Escape a Python string for MySQL single-quoted literal matching existing SQL style."""
    return (
        val.replace("\\", "\\\\")
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .replace("\n", "\\n")
        .replace("\t", "\\t")
        .replace("'", "\\'")
    )


def parse_sql_value(s: str, i: int) -> Tuple[object, int]:
    n = len(s)
    while i < n and s[i].isspace():
        i += 1
    if i >= n:
        raise ValueError("Unexpected EOF parsing SQL value")
    if s[i] == "'":
        return parse_sql_string(s, i)
    start = i
    while i < n and s[i] not in ",)":
        i += 1
    tok = s[start:i].strip()
    if tok.upper() == "NULL":
        return None, i
    if re.fullmatch(r"-?\d+", tok):
        return int(tok), i
    if re.fullmatch(r"-?\d+\.\d+", tok):
        return float(tok), i
    return tok, i


def parse_sql_tuple(s: str, i: int) -> Tuple[List[object], int]:
    """Parse '(' val, val, ... ')' starting at s[i] == '('."""
    assert s[i] == "("
    i += 1
    vals: List[object] = []
    n = len(s)
    while i < n:
        while i < n and s[i].isspace():
            i += 1
        if i < n and s[i] == ")":
            return vals, i + 1
        v, i = parse_sql_value(s, i)
        vals.append(v)
        while i < n and s[i].isspace():
            i += 1
        if i < n and s[i] == ",":
            i += 1
        elif i < n and s[i] == ")":
            return vals, i + 1
        else:
            raise ValueError(f"Expected ',' or ')' at pos {i}: {s[max(0, i-20):i+20]!r}")
    raise ValueError("Unterminated SQL tuple")


DEFAULT_ITEM_TEMPLATE_COLS = [
    "id", "type", "gender", "name", "description", "level",
    "icon_id", "part", "is_up_to_up", "power_require",
    "gold", "gem", "head", "body", "leg",
]


def iter_insert_rows(sql_text: str, table_name: str) -> List[Tuple[List[str], List[object]]]:
    """Extract (columns, row_values) for every INSERT [IGNORE] INTO `table_name`.

    Supports both explicit column lists and mysqldump positional `VALUES (...)`.
    """
    results: List[Tuple[List[str], List[object]]] = []
    pat = re.compile(
        rf"INSERT\s+(?:IGNORE\s+)?INTO\s+`?{re.escape(table_name)}`?\s*"
        r"(?:\(([^)]+)\)\s*)?VALUES\s*",
        re.IGNORECASE,
    )
    n = len(sql_text)
    for m in pat.finditer(sql_text):
        col_group = m.group(1)
        if col_group:
            cols = [c.strip().strip("`").lower() for c in col_group.split(",")]
        elif table_name.lower() == "item_template":
            cols = DEFAULT_ITEM_TEMPLATE_COLS
        else:
            continue
        i = m.end()
        while i < n:
            while i < n and sql_text[i].isspace():
                i += 1
            if i >= n or sql_text[i] != "(":
                break
            row, i = parse_sql_tuple(sql_text, i)
            if len(row) == len(cols):
                results.append((cols, row))
            while i < n and sql_text[i].isspace():
                i += 1
            if i < n and sql_text[i] == ",":
                i += 1
                continue
            break
    return results


def apply_update_item_template(sql_text: str, items: Dict[int, Dict[str, object]]) -> int:
    """Apply UPDATE `item_template` SET ... WHERE `id` = N statements."""
    count = 0
    pat = re.compile(
        r"UPDATE\s+`?item_template`?\s+SET\s+(.*?)\s+WHERE\s+`?id`?\s*=\s*(\d+)\s*;",
        re.IGNORECASE | re.DOTALL,
    )
    for m in pat.finditer(sql_text):
        set_clause = m.group(1)
        item_id = int(m.group(2))
        entry = items.setdefault(item_id, {"id": item_id, "name": "", "icon_id": -1, "type": -1})
        # Parse key = value pairs respecting quoted strings
        pos = 0
        sn = len(set_clause)
        while pos < sn:
            while pos < sn and (set_clause[pos].isspace() or set_clause[pos] == ","):
                pos += 1
            if pos >= sn:
                break
            km = re.match(r"`?([a-zA-Z0-9_]+)`?\s*=\s*", set_clause[pos:])
            if not km:
                break
            key = km.group(1).lower()
            pos += km.end()
            if pos < sn and set_clause[pos] == "'":
                val, pos = parse_sql_string(set_clause, pos)
            else:
                vm = re.match(r"([^,]+)", set_clause[pos:])
                if not vm:
                    break
                raw_v = vm.group(1).strip()
                pos += vm.end()
                if raw_v.upper() == "NULL":
                    val = None
                elif re.fullmatch(r"-?\d+", raw_v):
                    val = int(raw_v)
                else:
                    val = raw_v
            if key in ("name", "icon_id", "type", "description"):
                entry[key] = val
        count += 1
    return count


def load_item_templates() -> Dict[int, Dict[str, object]]:
    items: Dict[int, Dict[str, object]] = {}

    def ingest_insert(path: pathlib.Path) -> int:
        text = path.read_text("utf-8", errors="replace")
        rows = iter_insert_rows(text, "item_template")
        for cols, vals in rows:
            col_map = dict(zip(cols, vals))
            raw_id = col_map.get("id")
            if not isinstance(raw_id, int):
                continue
            name = str(col_map.get("name") or "").strip()
            icon_id = col_map.get("icon_id")
            if not isinstance(icon_id, int):
                icon_id = -1
            item_type = col_map.get("type")
            if not isinstance(item_type, int):
                item_type = -1
            items[raw_id] = {
                "id": raw_id,
                "name": name,
                "icon_id": icon_id,
                "type": item_type,
                "description": str(col_map.get("description") or "").strip(),
            }
        upd = apply_update_item_template(text, items)
        return len(rows) + upd

    base_n = ingest_insert(BASE_DUMP)
    print(f"Loaded base item_template from {BASE_DUMP.name}: {base_n} ops ({len(items)} items)")

    for rel in OVERLAY_SQLS:
        p = ROOT / rel
        if p.is_file():
            n = ingest_insert(p)
            print(f"  Overlay {rel}: {n} ops")
    return items


# Known custom icons archived in git history (fallback only if absent from disk).
GIT_FALLBACK_ICONS: Dict[int, str] = {
    29320: "bc8f1fc34:data/icon/x4/29320.png",
}


def find_icon_source(icon_id: int) -> Optional[Tuple[str, pathlib.Path]]:
    if icon_id <= 0:
        return None
    fname = f"{icon_id}.png"
    for label, folder in ICON_SOURCES:
        candidate = folder / fname
        if candidate.is_file():
            return label, candidate
    idx = get_iconnew_index()
    if icon_id in idx:
        return "iconnew", idx[icon_id]
    return None


def try_extract_git_icon(icon_id: int, dst_path: pathlib.Path) -> bool:
    ref = GIT_FALLBACK_ICONS.get(icon_id)
    if not ref:
        return False
    try:
        proc = subprocess.run(
            ["git", "show", ref],
            cwd=str(ROOT),
            capture_output=True,
            check=True,
        )
        if not proc.stdout:
            return False
        dst_path.write_bytes(proc.stdout)
        if verify_png(dst_path):
            return True
        dst_path.unlink(missing_ok=True)
    except Exception:
        dst_path.unlink(missing_ok=True)
    return False


def verify_png(path: pathlib.Path) -> bool:
    try:
        with Image.open(path) as img:
            img.verify()
        return path.stat().st_size > 0
    except Exception:
        return False


def parse_post_inserts(sql_text: str) -> List[Tuple[int, int, str, int, int]]:
    """Return list of (post_id, row_start, full_stmt_text, content_lit_start, content_lit_end)
    where content_lit_start..end covers the inside of the SQL string literal for `noidung`
    (NOT including the surrounding single quotes).
    """
    pat = re.compile(
        r"INSERT\s+(?:IGNORE\s+)?INTO\s+`?posts`?\s*\(([^)]+)\)\s*VALUES\s*",
        re.IGNORECASE,
    )
    results: List[Tuple[int, int, str, int, int]] = []
    n = len(sql_text)
    for m in pat.finditer(sql_text):
        cols = [c.strip().strip("`").lower() for c in m.group(1).split(",")]
        if "id" not in cols or "noidung" not in cols:
            continue
        id_idx = cols.index("id")
        nd_idx = cols.index("noidung")
        i = m.end()
        while i < n:
            while i < n and sql_text[i].isspace():
                i += 1
            if i >= n or sql_text[i] != "(":
                break
            row_start = i
            i += 1
            col_i = 0
            post_id: Optional[int] = None
            nd_span: Optional[Tuple[int, int]] = None
            while i < n:
                while i < n and sql_text[i].isspace():
                    i += 1
                if i < n and sql_text[i] == ")":
                    i += 1
                    break
                val_start = i
                if sql_text[i] == "'":
                    val, i = parse_sql_string(sql_text, i)
                    val_end = i
                    if col_i == nd_idx:
                        nd_span = (val_start + 1, val_end - 1)
                else:
                    val, i = parse_sql_value(sql_text, i)
                    if col_i == id_idx and isinstance(val, int):
                        post_id = val
                col_i += 1
                while i < n and sql_text[i].isspace():
                    i += 1
                if i < n and sql_text[i] == ",":
                    i += 1
                elif i < n and sql_text[i] == ")":
                    i += 1
                    break
                else:
                    break
            if post_id is not None and nd_span is not None:
                # Find statement end ';' if single-row INSERT
                stmt_end = i
                while stmt_end < n and sql_text[stmt_end].isspace():
                    stmt_end += 1
                if stmt_end < n and sql_text[stmt_end] == ",":
                    # Multi-row insert
                    results.append((post_id, m.start(), "", nd_span[0], nd_span[1]))
                    i = stmt_end + 1
                    continue
                semi = sql_text.find(";", i)
                full_stmt = sql_text[m.start():semi + 1] if semi != -1 else ""
                results.append((post_id, m.start(), full_stmt, nd_span[0], nd_span[1]))
            break
    return results


def decode_sql_literal(lit: str) -> str:
    val, _ = parse_sql_string("'" + lit + "'", 0)
    return val


def extract_hash_ids_from_posts(items: Dict[int, Dict[str, object]]) -> List[int]:
    found: set[int] = set()
    for rel in POST_SQL_FILES:
        text = (ROOT / rel).read_text("utf-8")
        for _, _, _, s, e in parse_post_inserts(text):
            content = decode_sql_literal(text[s:e])
            for m in re.finditer(r"(?<![A-Za-z0-9_&/])#(\d{1,4})\b", content):
                item_id = int(m.group(1))
                prefix = content[max(0, m.start() - 28):m.start()]
                if NON_ITEM_PREFIX_RE.search(prefix):
                    continue
                if item_id in items and str(items[item_id]["name"]).strip() != "":
                    found.add(item_id)
    return sorted(found)


def php_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "\\'")


def copy_icons_and_write_php_map(
    items: Dict[int, Dict[str, object]],
    needed_ids: Sequence[int],
) -> Tuple[Dict[int, Dict[str, object]], Dict[str, int]]:
    OUT_ICON_DIR.mkdir(parents=True, exist_ok=True)
    # Remove any old stale PNGs first for deterministic output
    for old_png in OUT_ICON_DIR.glob("*.png"):
        old_png.unlink()

    stats = {"x4": 0, "x2": 0, "x1": 0, "iconnew": 0, "missing": 0, "corrupt": 0}
    copied_icons: Dict[int, str] = {}
    mapped: Dict[int, Dict[str, object]] = {}
    missing_examples: List[str] = []

    for item_id in sorted(set(needed_ids)):
        info = items.get(item_id)
        if not info:
            continue
        name = str(info.get("name") or "").strip()
        icon_id = int(info.get("icon_id") or -1)
        if not name or icon_id <= 0:
            continue
        if icon_id not in copied_icons:
            dst_path = OUT_ICON_DIR / f"{icon_id}.png"
            found = find_icon_source(icon_id)
            if not found:
                if try_extract_git_icon(icon_id, dst_path):
                    copied_icons[icon_id] = "x4"
                    stats["x4"] += 1
                else:
                    stats["missing"] += 1
                    if len(missing_examples) < 15:
                        missing_examples.append(f"#{item_id} {name} (icon={icon_id})")
                    continue
            else:
                src_label, src_path = found
                if not verify_png(src_path):
                    stats["corrupt"] += 1
                    print(f"  WARN: corrupt PNG skipped: {src_path}")
                    continue
                shutil.copy2(src_path, dst_path)
                copied_icons[icon_id] = src_label
                stats[src_label] += 1
        mapped[item_id] = {
            "icon": icon_id,
            "name": name,
            "src": copied_icons[icon_id],
        }

    # Write web/includes/item_icons_map.php
    lines = [
        "<?php",
        "// Auto-generated by scripts/build_post_icons_and_sql.py — do not edit manually.",
        "// Maps item_template.id -> original x4 icon_id in web/images/icons_x4/<icon>.png.",
        "return [",
    ]
    for item_id in sorted(mapped):
        meta = mapped[item_id]
        lines.append(
            f"    {item_id} => ['icon' => {meta['icon']}, 'name' => '{php_escape(str(meta['name']))}'],"
        )
    lines.append("];")
    lines.append("")
    OUT_PHP_MAP.write_text("\n".join(lines), encoding="utf-8", newline="\n")

    print(
        f"Icons copied: {len(copied_icons)} unique PNGs "
        f"(x4={stats['x4']}, x2={stats['x2']}, x1={stats['x1']}, iconnew={stats['iconnew']}, "
        f"missing={stats['missing']}, corrupt={stats['corrupt']})"
    )
    print(f"PHP map entries: {len(mapped)} -> {OUT_PHP_MAP.relative_to(ROOT)}")
    if missing_examples:
        print("Missing icon examples (skipped safely):")
        for ex in missing_examples:
            print(f"  - {ex}")
    return mapped, stats


def build_phrase_patterns(mapped: Dict[int, Dict[str, object]]) -> List[Tuple[re.Pattern[str], int, str]]:
    seen_phrases: set[str] = set()
    entries: List[Tuple[str, int]] = []
    for phrase, item_id in CURATED_PHRASE_MAP:
        if item_id not in mapped:
            continue
        low = phrase.lower()
        if low in seen_phrases:
            continue
        seen_phrases.add(low)
        entries.append((phrase, item_id))
    # Sort longest first so e.g. "Bông tai Porata cấp 2" beats "Bông tai cấp 2"
    entries.sort(key=lambda pair: (-len(pair[0]), pair[1]))
    patterns: List[Tuple[re.Pattern[str], int, str]] = []
    for phrase, item_id in entries:
        pat = re.compile(
            rf"(?<![A-Za-zÀ-ỹ0-9_]){re.escape(phrase)}(?![A-Za-zÀ-ỹ0-9_])",
            re.UNICODE,
        )
        patterns.append((pat, item_id, phrase))
    return patterns


# Protect inline code spans, markdown images, markdown links, and [GIF:...]/[BANNER:...] tokens.
PROTECTED_SPAN_RE = re.compile(
    r"(`[^`\n]+`|!\[[^\]\n]*\]\([^)\s]+\)|\[[^\]\n]+\]\([^)\s]+\)|\[(?:GIF|BANNER):[a-zA-Z0-9_]+\])",
    re.IGNORECASE,
)


def enrich_line(
    line: str,
    patterns: Sequence[Tuple[re.Pattern[str], int, str]],
) -> Tuple[str, int]:
    """Idempotently add `[item:ID]` before named items on a single line.

    Rules:
    - Never duplicate when the same item ID already has `#ID` or `[item:ID]` on this line.
    - Never touch code spans, URLs, markdown links, images, or `[GIF:...]`/`[BANNER:...]`.
    - Insert at most once per item ID per line.
    - Skip table separator lines (`|---|---|`).
    """
    stripped = line.strip()
    if (
        not stripped
        or stripped in ("---", "***")
        or re.fullmatch(r"\|?[\s:\-|]+\|?", stripped) and "-" in stripped
        or re.fullmatch(r"\[(?:GIF|BANNER):[a-zA-Z0-9_]+\]", stripped, re.IGNORECASE)
        or re.fullmatch(r"!\[[^\]\n]*\]\([^)\s]+\)", stripped)
    ):
        return line, 0

    # Track item IDs already explicitly present via `#ID` (avoid double icon)
    already_ids: set[int] = set()
    for hm in re.finditer(r"(?<![A-Za-z0-9_&/])#(\d{1,4})\b", line):
        already_ids.add(int(hm.group(1)))

    # Mask protected spans with NUL placeholders
    stashed: List[str] = []

    def stash(m: re.Match[str]) -> str:
        idx = len(stashed)
        stashed.append(m.group(0))
        return f"\x00P{idx}\x00"

    masked = PROTECTED_SPAN_RE.sub(stash, line)
    added = 0

    # Find non-overlapping matches longest-first
    matches: List[Tuple[int, int, int]] = []  # (start, end, item_id)
    occupied: List[Tuple[int, int]] = []

    def overlaps(a: int, b: int) -> bool:
        for oa, ob in occupied:
            if not (b <= oa or a >= ob):
                return True
        return False

    for pat, item_id, _phrase in patterns:
        if item_id in already_ids:
            continue
        m = pat.search(masked)
        if not m:
            continue
        a, b = m.start(), m.end()
        if overlaps(a, b):
            continue
        # Skip if immediately followed by `(#something)` — avoid clutter next to explicit ID ref
        tail = masked[b:b + 10]
        if re.match(r"^\s*\(#\d+", tail):
            continue
        occupied.append((a, b))
        matches.append((a, b, item_id))
        already_ids.add(item_id)

    if matches:
        matches.sort(key=lambda t: t[0], reverse=True)
        for a, _b, item_id in matches:
            masked = masked[:a] + f"[item:{item_id}] " + masked[a:]
            added += 1

    # Restore protected spans
    for idx, orig in enumerate(stashed):
        masked = masked.replace(f"\x00P{idx}\x00", orig)

    return masked, added


def enrich_post_content(
    content: str,
    patterns: Sequence[Tuple[re.Pattern[str], int, str]],
) -> Tuple[str, int]:
    # First strip any existing `[item:ID] ` tokens so script is 100% idempotent
    cleaned = re.sub(r"\[item:\d+\]\s*", "", content)
    out_lines: List[str] = []
    total_added = 0
    for line in cleaned.split("\n"):
        new_line, cnt = enrich_line(line, patterns)
        out_lines.append(new_line)
        total_added += cnt
    return "\n".join(out_lines), total_added


def enrich_all_posts(mapped: Dict[int, Dict[str, object]]) -> int:
    patterns = build_phrase_patterns(mapped)
    print(f"Phrase patterns active: {len(patterns)}")

    # Track canonical statements by post_id (later files override earlier ones for 109/111/116/123)
    canonical_posts: Dict[int, str] = {}
    total_tags = 0

    for rel in POST_SQL_FILES:
        path = ROOT / rel
        raw = path.read_text("utf-8")
        entries = parse_post_inserts(raw)
        if not entries:
            print(f"  WARN: no posts found in {rel}")
            continue

        # Replace literals from end to start so offsets stay valid
        updated = raw
        file_tags = 0
        for post_id, _, _, s, e in reversed(entries):
            content = decode_sql_literal(updated[s:e])
            new_content, cnt = enrich_post_content(content, patterns)
            new_lit = escape_sql_string(new_content)
            updated = updated[:s] + new_lit + updated[e:]
            file_tags += cnt

        path.write_text(updated, encoding="utf-8", newline="\n")
        total_tags += file_tags

        # Re-parse enriched file to capture exact canonical INSERT statements
        new_entries = parse_post_inserts(updated)
        post_ids = [pid for pid, *_ in new_entries]
        for post_id, _, full_stmt, _, _ in new_entries:
            if full_stmt:
                canonical_posts[post_id] = full_stmt
        print(f"  Enriched {rel}: posts={post_ids}, added [item:ID]={file_tags}")

    # Emit single canonical bundle scripts/posts_all_with_x4_icons.sql
    bundle_lines = [
        "-- ============================================================================",
        "-- Master Bundle: ALL Canonical Forum Posts (#101-#141) with Original x4 Icons",
        "-- Auto-generated by scripts/build_post_icons_and_sql.py — do not edit manually.",
        "-- Deduplicated: 109/111/116 from event_npc_and_guides_patch.sql; 123 from post_123.",
        "-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, zero USE statements.",
        "-- ============================================================================",
        "",
        "SET NAMES utf8mb4;",
        "",
        "ALTER TABLE `posts`",
        "  MODIFY COLUMN `tieude` VARCHAR(160) COLLATE utf8mb4_general_ci NOT NULL,",
        "  MODIFY COLUMN `noidung` MEDIUMTEXT COLLATE utf8mb4_general_ci NOT NULL;",
        "",
    ]
    for post_id in sorted(canonical_posts):
        stmt = canonical_posts[post_id].strip()
        bundle_lines.append(stmt)
    bundle_lines.append("")
    OUT_MASTER_SQL.write_text("\n".join(bundle_lines), encoding="utf-8", newline="\n")
    print(
        f"Master bundle written: {OUT_MASTER_SQL.relative_to(ROOT)} "
        f"({len(canonical_posts)} canonical posts: {sorted(canonical_posts)})"
    )
    print(f"Total [item:ID] tags inserted across all {len(POST_SQL_FILES)} files: {total_tags}")
    return len(canonical_posts)


def main() -> int:
    items = load_item_templates()
    hash_ids = extract_hash_ids_from_posts(items)
    print(f"Valid item #ID refs extracted from posts: {len(hash_ids)}")

    needed_ids = set(hash_ids) | set(CURATED_ITEM_IDS)
    for _, pid in CURATED_PHRASE_MAP:
        needed_ids.add(pid)

    mapped, _stats = copy_icons_and_write_php_map(items, sorted(needed_ids))
    enrich_all_posts(mapped)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
