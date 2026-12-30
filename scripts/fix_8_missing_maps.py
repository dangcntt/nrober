#!/usr/bin/env python3
"""Fix the 8 maps currently skipped at server startup for missing tile_map_data:
  [78, 95, 101, 116, 121, 125, 130, 134]

Clones clean, full-width (is_map_double=0) official NRO (tile_map_data, item_bg_map_data)
pairs into BOTH data/map/ and New/data/map/ (byte-identical), computes exact solid
T_TOP ground coordinates from tile_set_info for every waypoint and mob, and generates
an idempotent SQL patch: scripts/fix_8_missing_maps.sql (UTF-8 no BOM, LF, no USE, no DELETE).
"""

from __future__ import annotations

import json
import shutil
import struct
from pathlib import Path
from typing import Dict, List, Optional, Set, Tuple

ROOT = Path(__file__).resolve().parent.parent
DATA_MAP = ROOT / "data" / "map"
NEW_MAP = ROOT / "New" / "data" / "map"
SQL_OUT = ROOT / "scripts" / "fix_8_missing_maps.sql"

TILE_SIZE = 24
T_TOP = 2  # ConstMap.TILE_TOP

# 8 target maps: preserving meaningful names/NPCs on 78 & 116; filling placeholders
# with distinct Vietnamese names, matching neighbor biomes, safe return portals, and
# real ground mobs placed strictly on verified T_TOP surface tiles.
MAP_SPECS: Dict[int, dict] = {
    78: {
        "name": "Lãnh địa Fize",
        "src": 0,  # Làng Aru (52x24 = 1248x576, flat y=432; matches existing NPCs!)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 0,
        "bg_type": 0,
        "tile_id": 1,
        "bg_id": 0,
        "is_map_double": 0,
        "npcs": [[7, 228, 432], [6, 492, 432], [64, 542, 432], [49, 605, 432], [19, 439, 432], [20, 495, 432]],
        # Mobs strictly right of max NPC x=605 so NPCs and left return portal remain clear
        "mobs": [
            (51, 10, 150000, 720),
            (52, 11, 160000, 820),
            (53, 12, 170000, 920),
            (51, 10, 150000, 1020),
            (52, 11, 160000, 1120),
        ],
        "wps": [
            ("Làng Aru", "left", 0, 600, None),
        ],
    },
    95: {
        "name": "Cao Nguyên Tương Lai",
        "src": 94,  # Đảo Balê (70x22 = 1680x528, tile=22, bg=8; Future biome, Bot.java spawns 95..99)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 2,
        "bg_type": 0,
        "tile_id": 22,
        "bg_id": 8,
        "is_map_double": 0,
        "npcs": [],
        "mobs": [
            (60, 13, 300000, 260),
            (61, 14, 350000, 500),
            (60, 13, 300000, 740),
            (61, 14, 350000, 980),
            (60, 13, 300000, 1220),
            (61, 14, 350000, 1460),
        ],
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
            ("Cao nguyên", "right", 96, 60, None),
        ],
    },
    101: {
        "name": "Ngoại Ô Ginder",
        "src": 99,  # Thung lũng phía bắc (70x22 = 1680x528, tile=23, bg=8, bg_type=100; Future biome)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 2,
        "bg_type": 100,
        "tile_id": 23,
        "bg_id": 8,
        "is_map_double": 0,
        "npcs": [],
        "mobs": [
            (64, 17, 500000, 260),
            (65, 18, 550000, 500),
            (64, 17, 500000, 740),
            (65, 18, 550000, 980),
            (64, 17, 500000, 1220),
            (65, 18, 550000, 1460),
        ],
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
            ("Thị trấn Ginder", "right", 100, 60, None),
        ],
    },
    116: {
        "name": "Thánh địa Kaio",
        "src": 50,  # Thánh địa Kaio (30x20 = 720x480, flat y=336; matches existing NPCs!)
        "zones": 10,
        "max_player": 15,
        "type": 1,
        "planet_id": 0,
        "bg_type": 1,
        "tile_id": 10,
        "bg_id": 11,
        "is_map_double": 0,
        "npcs": [[44, 268, 330], [45, 238, 336], [43, 400, 336]],
        # Placed right of max NPC x=400 and clear of both portals (0..48, 672..720)
        "mobs": [
            (44, 9, 90000, 480),
            (45, 10, 100000, 560),
            (46, 11, 110000, 630),
        ],
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
            ("Thánh địa Kaio", "right", 50, 360, None),
        ],
    },
    121: {
        "name": "Phòng Thí Nghiệm Hắc Ám",
        "src": 38,  # Bờ vực đen (55x25 = 1320x600, tile=12, bg=11; stepped cliff terrain)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 2,
        "bg_type": 0,
        "tile_id": 12,
        "bg_id": 11,
        "is_map_double": 0,
        "npcs": [],
        "mobs": [
            (66, 14, 350000, 220),
            (67, 15, 400000, 420),
            (68, 16, 450000, 620),
            (66, 14, 350000, 820),
            (67, 15, 400000, 1020),
            (68, 16, 450000, 1180),
        ],
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
        ],
    },
    125: {
        "name": "Thung Lũng Santa",
        "src": 19,  # Thành phố Vegeta (52x21 = 1248x504, tile=11, bg=10; flat y=360)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 2,
        "bg_type": 0,
        "tile_id": 11,
        "bg_id": 10,
        "is_map_double": 0,
        "npcs": [],
        "mobs": [
            (54, 13, 300000, 260),
            (55, 14, 350000, 460),
            (56, 15, 400000, 660),
            (54, 13, 300000, 860),
            (55, 14, 350000, 1060),
        ],
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
        ],
    },
    130: {
        "name": "Thánh Địa Yardart",
        "src": 131,  # Hành Tinh Yardart (60x25 = 1440x600, tile=27, bg=8, bg_type=4)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 2,
        "bg_type": 4,
        "tile_id": 27,
        "bg_id": 8,
        "is_map_double": 0,
        "npcs": [],
        "mobs": [
            (51, 12, 150000, 240),
            (52, 13, 160000, 440),
            (53, 14, 170000, 640),
            (51, 12, 150000, 860),
            (52, 13, 160000, 1060),
            (53, 14, 170000, 1240),
        ],
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
            ("Hành Tinh Yardart", "right", 131, 60, None),
        ],
    },
    134: {
        "name": "Đảo Hải Tặc",
        "src": 138,  # Cảng hải tặc (30x20 = 720x480, tile=28, bg=0; flat y=336)
        "zones": 10,
        "max_player": 15,
        "type": 0,
        "planet_id": 0,
        "bg_type": 0,
        "tile_id": 28,
        "bg_id": 0,
        "is_map_double": 0,
        "npcs": [],
        "mobs": [
            (34, 8, 30000, 180),
            (73, 9, 50000, 320),
            (74, 10, 55000, 460),
            (34, 8, 30000, 580),
        ],
        # Do NOT portal directly to 135 (Động hải tặc is instanced BDKB dungeon)
        "wps": [
            ("Về Đảo Kamê", "left", 5, 600, 384),
        ],
    },
}

# Target map tile_id lookup for external destination landing_y calculation
DEST_TILE_IDS: Dict[int, int] = {
    0: 1,
    5: 3,
    50: 10,
    96: 22,
    100: 23,
    131: 27,
}


def read_tile_tops() -> Dict[int, Set[int]]:
    """Parse data/map/tile_set_info using the exact bitmask check (tileType & T_TOP) != 0."""
    raw = (DATA_MAP / "tile_set_info").read_bytes()
    pos = 0
    num_sets = raw[pos]
    pos += 1
    tops: Dict[int, Set[int]] = {}
    for s in range(num_sets):
        num_types = raw[pos]
        pos += 1
        top_set: Set[int] = set()
        for _ in range(num_types):
            tflag = struct.unpack(">i", raw[pos : pos + 4])[0]
            pos += 4
            cnt = raw[pos]
            pos += 1
            tids = list(raw[pos : pos + cnt])
            pos += cnt
            if (tflag & T_TOP) != 0:
                top_set.update(tids)
        tops[s + 1] = top_set
    return tops


def read_tile_grid(path: Path) -> Tuple[int, int, bytes]:
    raw = path.read_bytes()
    if len(raw) < 2:
        raise ValueError(f"Invalid tile_map_data {path}: len={len(raw)}")
    w, h = raw[0], raw[1]
    expected = 2 + w * h
    if len(raw) != expected:
        raise ValueError(f"tile_map_data size mismatch {path}: len={len(raw)} != expected {expected}")
    return w, h, raw[2:]


def verify_item_bg(path: Path) -> int:
    raw = path.read_bytes()
    if len(raw) < 2:
        raise ValueError(f"Invalid item_bg_map_data {path}: len={len(raw)}")
    count = struct.unpack(">H", raw[:2])[0]
    expected = 2 + 6 * count
    if len(raw) != expected:
        raise ValueError(f"item_bg_map_data size mismatch {path}: len={len(raw)} != expected {expected} (count={count})")
    return count


def find_surface_y(grid: bytes, w: int, h: int, top_set: Set[int], px: int) -> int:
    """Find the first genuine playable T_TOP surface row (1 <= r <= h-2) at column px//24.

    Skips row 0 (ceiling border) and row h-1 (bottom border). Allows decorative non-zero
    background/grass overlay tiles immediately above the ground tile (as used in Làng Aru,
    Thánh địa Kaio, Thành phố Vegeta, Yardart, Cảng hải tặc).
    """
    col = max(1, min(w - 2, px // TILE_SIZE))
    for r in range(1, h - 1):
        if grid[r * w + col] in top_set:
            return r * TILE_SIZE
    for delta in (1, -1, 2, -2):
        nc = col + delta
        if 1 <= nc <= w - 2:
            for r in range(1, h - 1):
                if grid[r * w + nc] in top_set:
                    return r * TILE_SIZE
    raise RuntimeError(f"No playable T_TOP tile found near px={px} (col={col}, map={w}x{h})")


def is_solid_top(grid: bytes, w: int, h: int, top_set: Set[int], px: int, py: int) -> bool:
    """Mirror Map.tileTypeAt(px, py, ConstMap.TILE_TOP)."""
    if px < 0 or py < 0:
        return False
    col = px // TILE_SIZE
    row = py // TILE_SIZE
    if col < 0 or col >= w or row < 0 or row >= h:
        return False
    return grid[row * w + col] in top_set


def sql_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "\\'")


def landing_y_for_dest(tops: Dict[int, Set[int]], dest_map_id: int, go_x: int, override_y: Optional[int]) -> int:
    if override_y is not None:
        w, h, grid = read_tile_grid(DATA_MAP / "tile_map_data" / str(dest_map_id))
        tset = tops[DEST_TILE_IDS[dest_map_id]]
        if not is_solid_top(grid, w, h, tset, go_x, override_y):
            raise RuntimeError(f"Override landing ({go_x}, {override_y}) on map {dest_map_id} is NOT on T_TOP!")
        return override_y
    w, h, grid = read_tile_grid(DATA_MAP / "tile_map_data" / str(dest_map_id))
    return find_surface_y(grid, w, h, tops[DEST_TILE_IDS[dest_map_id]], go_x)


def main() -> int:
    tops = read_tile_tops()
    target_ids = sorted(MAP_SPECS.keys())

    # Step 1: Clone verified binary pairs into both data/map/ and New/data/map/
    grids: Dict[int, Tuple[int, int, bytes]] = {}
    for mid in target_ids:
        spec = MAP_SPECS[mid]
        src_id = spec["src"]
        for sub in ("tile_map_data", "item_bg_map_data"):
            src_file = DATA_MAP / sub / str(src_id)
            if not src_file.is_file():
                raise FileNotFoundError(f"Missing source file: {src_file}")
            dst_file = DATA_MAP / sub / str(mid)
            new_file = NEW_MAP / sub / str(mid)
            dst_file.parent.mkdir(parents=True, exist_ok=True)
            new_file.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src_file, dst_file)
            shutil.copy2(src_file, new_file)
            # Immediate byte-parity assertion
            if dst_file.read_bytes() != new_file.read_bytes():
                raise RuntimeError(f"Parity mismatch after copy: {sub}/{mid}")

        w, h, grid = read_tile_grid(DATA_MAP / "tile_map_data" / str(mid))
        bg_count = verify_item_bg(DATA_MAP / "item_bg_map_data" / str(mid))
        verify_item_bg(NEW_MAP / "item_bg_map_data" / str(mid))
        grids[mid] = (w, h, grid)
        print(
            f"Map {mid:3d} ({spec['name']:24s}) <- src {src_id:3d} | "
            f"{w:2d}x{h:2d} ({w*24:4d}x{h*24:<3d}px) | tile={spec['tile_id']:2d} bg={spec['bg_id']:2d} bgt={spec['bg_type']:3d} | "
            f"item_bg={bg_count:2d}"
        )

    # Step 2: Generate idempotent UTF-8 LF SQL patch with zero USE / DELETE statements
    sql_lines: List[str] = [
        "-- ============================================================================",
        "-- Fix 8 maps skipped at server startup for missing tile_map_data:",
        "--   [78, 95, 101, 116, 121, 125, 130, 134]",
        "-- Paired with binary data/map/ and New/data/map/ (byte-identical):",
        "--   tile_map_data/{78,95,101,116,121,125,130,134}",
        "--   item_bg_map_data/{78,95,101,116,121,125,130,134}",
        "-- Source pairs (non-mirrored is_map_double=0, exact T_TOP verified):",
        "--    78 <-   0 (Làng Aru,            52x24, tile=1,  bg=0,  bg_type=0,   planet=0)",
        "--    95 <-  94 (Đảo Balê,            70x22, tile=22, bg=8,  bg_type=0,   planet=2)",
        "--   101 <-  99 (Thung lũng phía bắc, 70x22, tile=23, bg=8,  bg_type=100, planet=2)",
        "--   116 <-  50 (Thánh địa Kaio,      30x20, tile=10, bg=11, bg_type=1,   planet=0)",
        "--   121 <-  38 (Bờ vực đen,          55x25, tile=12, bg=11, bg_type=0,   planet=2)",
        "--   125 <-  19 (Thành phố Vegeta,    52x21, tile=11, bg=10, bg_type=0,   planet=2)",
        "--   130 <- 131 (Hành Tinh Yardart,   60x25, tile=27, bg=8,  bg_type=4,   planet=2)",
        "--   134 <- 138 (Cảng hải tặc,        30x20, tile=28, bg=0,  bg_type=0,   planet=0)",
        "-- Note: Bump DataGame.vsMap (10 -> 11) so clients refresh renamed map names.",
        "-- Idempotent (INSERT ... ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF, no USE, no DELETE.",
        "-- ============================================================================",
        "",
        "SET NAMES utf8mb4;",
        "",
        "INSERT INTO `map_template` (`id`,`NAME`,`zones`,`max_player`,`data`,`type`,`planet_id`,`bg_type`,`tile_id`,`bg_id`,`waypoints`,`mobs`,`npcs`,`is_map_double`) VALUES",
    ]

    rows: List[str] = []
    for mid in target_ids:
        spec = MAP_SPECS[mid]
        w, h, grid = grids[mid]
        w_px = w * TILE_SIZE
        tset = tops[spec["tile_id"]]

        # Waypoints
        wp_arr = []
        for wp_name, side, go_map, go_x, go_y in spec["wps"]:
            if side == "left":
                min_x, max_x = 0, 48
                sample_x = 24
            else:
                min_x, max_x = w_px - 48, w_px
                sample_x = w_px - 48
            fy = find_surface_y(grid, w, h, tset, sample_x)
            assert is_solid_top(grid, w, h, tset, sample_x, fy), f"WP not on T_TOP: map={mid} ({sample_x},{fy})"
            resolved_go_y = landing_y_for_dest(tops, go_map, go_x, go_y)
            wp_arr.append([wp_name, min_x, max(0, fy - 48), max_x, fy, 0, 0, go_map, go_x, resolved_go_y])

        # Mobs
        mob_arr = []
        for mob_temp, mob_lvl, mob_hp, mx in spec["mobs"]:
            clamped_x = max(72, min(w_px - 72, mx))
            my = find_surface_y(grid, w, h, tset, clamped_x)
            assert is_solid_top(grid, w, h, tset, clamped_x, my), f"Mob not on T_TOP: map={mid} ({clamped_x},{my})"
            mob_arr.append([mob_temp, mob_lvl, mob_hp, clamped_x, my])

        # NPCs sanity check (for preserved NPCs on 78 & 116)
        npc_arr = spec["npcs"]
        for nid, nx, ny in npc_arr:
            if not is_solid_top(grid, w, h, tset, nx, ny):
                print(f"  NOTE: preserved NPC {nid} on map {mid} at ({nx},{ny}) (y%24={ny%24})")

        data_field = f"[{spec['type']},{spec['planet_id']},{spec['bg_type']},{spec['tile_id']},{spec['bg_id']}]"
        wp_json = json.dumps(wp_arr, ensure_ascii=False, separators=(",", ":"))
        mob_json = json.dumps(mob_arr, ensure_ascii=False, separators=(",", ":"))
        npc_json = json.dumps(npc_arr, ensure_ascii=False, separators=(",", ":"))

        print(f"  -> map {mid:3d} wps={wp_json}")
        print(f"             mobs={mob_json}")

        rows.append(
            f"  ({mid},'{sql_escape(spec['name'])}',{spec['zones']},{spec['max_player']},"
            f"'{sql_escape(data_field)}',{spec['type']},{spec['planet_id']},{spec['bg_type']},"
            f"{spec['tile_id']},{spec['bg_id']},'{sql_escape(wp_json)}','{sql_escape(mob_json)}',"
            f"'{sql_escape(npc_json)}',{spec['is_map_double']})"
        )

    sql_lines.append(",\n".join(rows))
    sql_lines.extend([
        "ON DUPLICATE KEY UPDATE",
        "  `NAME` = VALUES(`NAME`),",
        "  `zones` = VALUES(`zones`),",
        "  `max_player` = VALUES(`max_player`),",
        "  `data` = VALUES(`data`),",
        "  `type` = VALUES(`type`),",
        "  `planet_id` = VALUES(`planet_id`),",
        "  `bg_type` = VALUES(`bg_type`),",
        "  `tile_id` = VALUES(`tile_id`),",
        "  `bg_id` = VALUES(`bg_id`),",
        "  `waypoints` = VALUES(`waypoints`),",
        "  `mobs` = VALUES(`mobs`),",
        "  `npcs` = VALUES(`npcs`),",
        "  `is_map_double` = VALUES(`is_map_double`);",
        "",
    ])

    SQL_OUT.write_bytes("\n".join(sql_lines).encode("utf-8"))
    print(f"\nWrote {SQL_OUT} ({SQL_OUT.stat().st_size} bytes, UTF-8 no BOM, LF)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
