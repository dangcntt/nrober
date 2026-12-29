#!/usr/bin/env python3
"""Sync FE's redesigned Endless Tower maps (167, 169-173) to New/data/map/ and
rebuild Clan War (186-188) + Expansion maps (193, 195, 196, 197, 200) from clean,
full-width (is_map_double=0) official NRO (tile_map_data, item_bg_map_data) pairs.

Generates idempotent SQL patch: scripts/fix_maps_186_188_193_200.sql
(UTF-8 without BOM, LF endings, SET NAMES utf8mb4;, zero USE statements).
"""

from __future__ import annotations

import json
import shutil
import struct
from pathlib import Path
from typing import Dict, List, Set, Tuple

ROOT = Path(__file__).resolve().parent.parent
DATA_MAP = ROOT / "data" / "map"
NEW_MAP = ROOT / "New" / "data" / "map"
SQL_OUT = ROOT / "scripts" / "fix_maps_186_188_193_200.sql"

TOWER_IDS = [167, 169, 170, 171, 172, 173]

# Official full-width (is_map_double=0) source map specs matching H2/H3 handoff:
MAP_SPECS: Dict[int, dict] = {
    186: {
        "name": "Lãnh Địa Trái Đất",
        "src": 6,  # Đông Karin (52x20 = 1248x480, flat floorY=336)
        "zones": 1, "max_player": 50, "type": 0,
        "planet_id": 0, "bg_type": 0, "tile_id": 4, "bg_id": 3,
        "mobs": [
            (82, 1, 25000000, 220),
            (83, 1, 25000000, 380),
            (84, 1, 25000000, 540),
            (82, 1, 25000000, 700),
            (83, 1, 25000000, 860),
            (84, 1, 25000000, 1020),
        ],
        "wps": [("Về Đảo Kamê", "left", 5, 600, 384)],
    },
    187: {
        "name": "Lãnh Địa Namếc",
        "src": 10,  # Thung lũng Namếc (52x20 = 1248x480, flat floorY=288)
        "zones": 1, "max_player": 50, "type": 0,
        "planet_id": 1, "bg_type": 0, "tile_id": 6, "bg_id": 5,
        "mobs": [
            (78, 1, 25000000, 220),
            (80, 1, 25000000, 380),
            (81, 1, 25000000, 540),
            (78, 1, 25000000, 700),
            (80, 1, 25000000, 860),
            (81, 1, 25000000, 1020),
        ],
        "wps": [("Về Đảo Kamê", "left", 5, 600, 384)],
    },
    188: {
        "name": "Lãnh Địa Xayda",
        "src": 19,  # Thành phố Vegeta (52x21 = 1248x504, flat floorY=360)
        "zones": 1, "max_player": 50, "type": 0,
        "planet_id": 2, "bg_type": 0, "tile_id": 11, "bg_id": 10,
        "mobs": [
            (79, 1, 25000000, 220),
            (86, 1, 25000000, 380),
            (87, 1, 25000000, 540),
            (79, 1, 25000000, 700),
            (86, 1, 25000000, 860),
            (87, 1, 25000000, 1020),
        ],
        "wps": [("Về Đảo Kamê", "left", 5, 600, 384)],
    },
    193: {
        "name": "Lõi Hủy Diệt U6",
        "src": 151,  # Hành tinh bóng tối (70x21 = 1680x504, ib=506B)
        "zones": 8, "max_player": 15, "type": 0,
        "planet_id": 2, "bg_type": 0, "tile_id": 12, "bg_id": 11,
        "mobs": [
            (92, 1, 32000000, 260),
            (99, 1, 18000000, 440),
            (104, 1, 38000000, 620),
            (92, 1, 32000000, 800),
            (99, 1, 18000000, 980),
            (104, 1, 38000000, 1160),
            (104, 1, 38000000, 1340),
            (99, 1, 18000000, 1480),
            (92, 1, 32000000, 720),
        ],
        "wps": [
            ("Hành tinh Bill", "left", 154, 600, 312),
            ("Vực Băng Ma Giới", "right", 197, 80, None),
        ],
    },
    195: {
        "name": "Địa Ngục Dung Nham",
        "src": 79,  # Núi khỉ đỏ (70x23 = 1680x552, ib=254B)
        "zones": 8, "max_player": 15, "type": 0,
        "planet_id": 2, "bg_type": 0, "tile_id": 19, "bg_id": 11,
        "mobs": [
            (94, 1, 40000000, 260),
            (96, 1, 42000000, 460),
            (105, 1, 38000000, 660),
            (106, 1, 36000000, 860),
            (94, 1, 40000000, 1060),
            (96, 1, 42000000, 1260),
            (105, 1, 38000000, 1420),
            (106, 1, 36000000, 560),
        ],
        "wps": [
            ("Hành tinh Bill", "left", 154, 600, 312),
            ("Lâu Đài Ma Vương", "right", 196, 80, None),
        ],
    },
    196: {
        "name": "Lâu Đài Ma Vương",
        "src": 98,  # Ngọn núi phía bắc (70x22 = 1680x528, ib=320B)
        "zones": 8, "max_player": 15, "type": 0,
        "planet_id": 2, "bg_type": 100, "tile_id": 23, "bg_id": 8,
        "mobs": [
            (102, 1, 44000000, 260),
            (97, 1, 46000000, 440),
            (98, 1, 46000000, 620),
            (102, 1, 44000000, 800),
            (97, 1, 46000000, 980),
            (98, 1, 46000000, 1160),
            (97, 1, 46000000, 1340),
            (98, 1, 46000000, 1480),
            (102, 1, 44000000, 720),
        ],
        "wps": [
            ("Địa Ngục Dung Nham", "left", 195, 1600, None),
        ],
    },
    197: {
        "name": "Vực Băng & Biển Sâu Ma Giới",
        "src": 158,  # Bắc thánh địa (70x30 = 1680x720, ib=56B — cliffs <=384 + basin >384!)
        "zones": 8, "max_player": 15, "type": 0,
        "planet_id": 2, "bg_type": 5, "tile_id": 25, "bg_id": 8,
        "mobs": [
            (107, 1, 36000000, 260),
            (108, 1, 34000000, 440),
            (101, 1, 20000000, 620),
            (107, 1, 36000000, 800),
            (108, 1, 34000000, 980),
            (101, 1, 20000000, 1160),
            (108, 1, 34000000, 1340),
            (101, 1, 20000000, 1480),
            (107, 1, 36000000, 1580),
        ],
        "wps": [
            ("Lõi Hủy Diệt U6", "left", 193, 1600, None),
            ("Cung Điện Tối Thượng", "right", 200, 80, None),
        ],
    },
    200: {
        "name": "Cung Điện Tối Thượng",
        "src": 145,  # Võ Đài Siêu Cấp (70x35 = 1680x840, ib=272B, main floor y=504)
        "zones": 6, "max_player": 15, "type": 0,
        "planet_id": 2, "bg_type": 0, "tile_id": 13, "bg_id": 10,
        "mobs": [
            (88, 1, 45000000, 260),
            (89, 1, 45000000, 440),
            (100, 1, 25000000, 620),
            (88, 1, 45000000, 800),
            (89, 1, 45000000, 980),
            (100, 1, 25000000, 1160),
            (89, 1, 45000000, 1340),
            (100, 1, 25000000, 1480),
            (88, 1, 45000000, 1560),
        ],
        "wps": [
            ("Vực Băng Ma Giới", "left", 197, 1600, None),
        ],
    },
}


def read_tile_tops() -> Dict[int, Set[int]]:
    b = (DATA_MAP / "tile_set_info").read_bytes()
    pos = 0
    num_sets = b[pos]
    pos += 1
    tops: Dict[int, Set[int]] = {}
    for s in range(num_sets):
        num_types = b[pos]
        pos += 1
        top_set: Set[int] = set()
        for _ in range(num_types):
            tflag = struct.unpack(">i", b[pos:pos + 4])[0]
            pos += 4
            cnt = b[pos]
            pos += 1
            tids = list(b[pos:pos + cnt])
            pos += cnt
            if tflag == 2:  # T_TOP
                top_set.update(tids)
        tops[s + 1] = top_set
    return tops


def read_grid(map_id: int) -> Tuple[int, int, bytes]:
    b = (DATA_MAP / "tile_map_data" / str(map_id)).read_bytes()
    if len(b) < 2:
        raise ValueError(f"Invalid tile_map_data for map {map_id}: len={len(b)}")
    w, h = b[0], b[1]
    grid = b[2:2 + w * h]
    if len(grid) != w * h:
        raise ValueError(f"Truncated tile_map_data for map {map_id}: {len(grid)} != {w*h}")
    return w, h, grid


def find_walkable_y(grid: bytes, w: int, h: int, top_set: Set[int], px: int, start_y: int = 0) -> int:
    """Scan downward from start_y for a real open-air-above-T_TOP walkable surface."""
    cx = max(0, min(w - 1, px // 24))
    start_row = max(1, min(h - 2, start_y // 24))
    # First pass: require empty tile immediately above T_TOP (skips solid border walls & stacked rock)
    for r in range(start_row, h - 1):
        if grid[(r - 1) * w + cx] == 0 and grid[r * w + cx] in top_set:
            return r * 24
    # Fallback: check neighboring columns for open-air-above-T_TOP
    for delta in (1, -1, 2, -2, 3, -3, 4, -4):
        nx = cx + delta
        if 0 <= nx < w:
            for r in range(start_row, h - 1):
                if grid[(r - 1) * w + nx] == 0 and grid[r * w + nx] in top_set:
                    return r * 24
    # Last resort: any T_TOP below start_row
    for r in range(start_row, h - 1):
        if grid[r * w + cx] in top_set:
            return r * 24
    raise RuntimeError(f"No T_TOP walkable tile found near px={px} (col={cx}, map={w}x{h})")


def sql_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "\\'")


def sync_tower_to_new() -> None:
    if not NEW_MAP.exists():
        print("New/data/map missing; skip tower parity sync.")
        return
    for mid in TOWER_IDS:
        for sub in ("tile_map_data", "item_bg_map_data"):
            src = DATA_MAP / sub / str(mid)
            dst = NEW_MAP / sub / str(mid)
            if not src.is_file():
                raise FileNotFoundError(f"Missing FE tower file: {src}")
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, dst)
    print(f"Synced Endless Tower {TOWER_IDS} -> New/data/map/ (tile_map_data & item_bg_map_data).")


def main() -> int:
    sync_tower_to_new()
    tops = read_tile_tops()

    # Step 1: Clone official full-width (tile_map_data, item_bg_map_data) pairs into data/ & New/
    dims: Dict[int, Tuple[int, int, bytes]] = {}
    for mid, spec in sorted(MAP_SPECS.items()):
        src_id = spec["src"]
        for sub in ("tile_map_data", "item_bg_map_data"):
            src_file = DATA_MAP / sub / str(src_id)
            if not src_file.is_file():
                raise FileNotFoundError(f"Missing source {src_file}")
            dst_file = DATA_MAP / sub / str(mid)
            shutil.copy2(src_file, dst_file)
            if NEW_MAP.exists():
                new_dst = NEW_MAP / sub / str(mid)
                new_dst.parent.mkdir(parents=True, exist_ok=True)
                shutil.copy2(src_file, new_dst)
        w, h, grid = read_grid(mid)
        dims[mid] = (w, h, grid)
        ib_size = (DATA_MAP / "item_bg_map_data" / str(mid)).stat().st_size
        if ib_size <= 40:
            raise RuntimeError(f"Map {mid} item_bg_map_data too small ({ib_size}B)")
        print(f"Cloned map {mid:3d} <- {src_id:3d} ({w}x{h}={w*24}x{h*24}, tile={spec['tile_id']:2d}, bg={spec['bg_id']:2d}, bgt={spec['bg_type']:3d}, ib={ib_size}B)")

    # Helper to compute landing floorY inside any redesigned map
    def landing_y(target_map_id: int, px: int) -> int:
        w, h, grid = dims[target_map_id]
        tset = tops[MAP_SPECS[target_map_id]["tile_id"]]
        start_y = 240 if target_map_id == 200 else 0  # Skip high side awning if any on 145
        return find_walkable_y(grid, w, h, tset, px, start_y)

    # Step 2: Generate idempotent SQL with exact walkable waypoint & mob coordinates
    sql_lines: List[str] = [
        "-- ============================================================================",
        "-- Redesign Clan War (186-188) & Expansion Maps (193, 195, 196, 197, 200)",
        "-- per FE visual audit handoff (docs/FE_CLIENT_UNITY_PLAN.md Section H2 & H3).",
        "-- Paired with cloned full-width data/map/tile_map_data/* & item_bg_map_data/*.",
        "-- Source pairs (non-mirrored is_map_double=0, safe on widescreen & mobile):",
        "--   186 <- 6   (Đông Karin,          52x20, tile=4,  bg=3,  bg_type=0,   planet=0)",
        "--   187 <- 10  (Thung lũng Namếc,    52x20, tile=6,  bg=5,  bg_type=0,   planet=1)",
        "--   188 <- 19  (Thành phố Vegeta,    52x21, tile=11, bg=10, bg_type=0,   planet=2)",
        "--   193 <- 151 (Hành tinh bóng tối,  70x21, tile=12, bg=11, bg_type=0,   planet=2)",
        "--   195 <- 79  (Núi khỉ đỏ,          70x23, tile=19, bg=11, bg_type=0,   planet=2)",
        "--   196 <- 98  (Ngọn núi phía bắc,   70x22, tile=23, bg=8,  bg_type=100, planet=2)",
        "--   197 <- 158 (Bắc thánh địa,       70x30, tile=25, bg=8,  bg_type=5,   planet=2)",
        "--   200 <- 145 (Võ Đài Siêu Cấp,     70x35, tile=13, bg=10, bg_type=0,   planet=2)",
        "-- Note: DataGame.vsMap bumped 7 -> 8 so clients auto-refresh map cache.",
        "-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF, zero USE statements.",
        "-- ============================================================================",
        "",
        "SET NAMES utf8mb4;",
        "",
        "INSERT INTO `map_template` (`id`,`NAME`,`zones`,`max_player`,`data`,`type`,`planet_id`,`bg_type`,`tile_id`,`bg_id`,`waypoints`,`mobs`,`npcs`,`is_map_double`) VALUES",
    ]

    value_rows: List[str] = []
    for mid, spec in sorted(MAP_SPECS.items()):
        w, h, grid = dims[mid]
        w_px = w * 24
        tset = tops[spec["tile_id"]]
        start_y = 240 if mid == 200 else 0

        # Waypoints (sample near playable edge skipping outer 1-tile wall column; extend box slightly if map 200 has 2-tile wall)
        wp_arr = []
        for wp_name, side, go_map, go_x, go_y in spec["wps"]:
            if side == "left":
                min_x, max_x = 0, (72 if mid == 200 else 48)
                sample_x = 48 if mid == 200 else 24
            else:
                min_x, max_x = w_px - 48, w_px
                sample_x = w_px - 48
            fy = find_walkable_y(grid, w, h, tset, sample_x, start_y)
            max_y = fy
            min_y = max(0, fy - 48)
            resolved_go_y = go_y if go_y is not None else landing_y(go_map, go_x)
            wp_arr.append([wp_name, min_x, min_y, max_x, max_y, 0, 0, go_map, go_x, resolved_go_y])

        # Mobs
        mob_arr = []
        for mob_temp, mob_lvl, mob_hp, mx in spec["mobs"]:
            clamped_x = max(72, min(w_px - 72, mx))
            my = find_walkable_y(grid, w, h, tset, clamped_x, start_y)
            mob_arr.append([mob_temp, mob_lvl, mob_hp, clamped_x, my])

        data_field = f"[{spec['type']},{spec['planet_id']},{spec['bg_type']},{spec['tile_id']},{spec['bg_id']}]"
        wp_json = json.dumps(wp_arr, ensure_ascii=False, separators=(",", ":"))
        mob_json = json.dumps(mob_arr, ensure_ascii=False, separators=(",", ":"))

        print(f"  map {mid:3d} wps={wp_json}")
        if mob_arr:
            ys = sorted({m[4] for m in mob_arr})
            print(f"          mobs={len(mob_arr)} y_levels={ys}")

        row = (
            f"  ({mid},'{sql_escape(spec['name'])}',{spec['zones']},{spec['max_player']},"
            f"'{sql_escape(data_field)}',{spec['type']},{spec['planet_id']},{spec['bg_type']},"
            f"{spec['tile_id']},{spec['bg_id']},'{sql_escape(wp_json)}','{sql_escape(mob_json)}','[]',0)"
        )
        value_rows.append(row)

    sql_lines.append(",\n".join(value_rows))
    sql_lines.extend([
        "ON DUPLICATE KEY UPDATE",
        "  `NAME` = VALUES(`NAME`),",
        "  `data` = VALUES(`data`),",
        "  `planet_id` = VALUES(`planet_id`),",
        "  `bg_type` = VALUES(`bg_type`),",
        "  `tile_id` = VALUES(`tile_id`),",
        "  `bg_id` = VALUES(`bg_id`),",
        "  `waypoints` = VALUES(`waypoints`),",
        "  `mobs` = VALUES(`mobs`),",
        "  `npcs` = VALUES(`npcs`),",
        "  `is_map_double` = VALUES(`is_map_double`);",
        "",
        "-- Ensure all 16 endgame mob_template entries (verified x1..x4 sprites) exist with canonical stats",
        "INSERT INTO `mob_template` (`id`,`TYPE`,`NAME`,`hp`,`range_move`,`speed`,`dart_Type`,`percent_dame`,`percent_tiem_nang`) VALUES",
        "  (88,1,'Hộ Vệ Quỷ Đỏ',45000000,33,2,66,10,28),",
        "  (89,1,'Hộ Vệ Quỷ Xanh',45000000,33,2,62,10,28),",
        "  (92,1,'Godzila Hủy Diệt',32000000,33,2,43,8,20),",
        "  (94,1,'Chiến Binh Toppo',40000000,33,2,43,9,24),",
        "  (96,1,'Ác Quỷ Janemba',42000000,33,2,66,9,25),",
        "  (97,1,'Hộ Vệ MEZ',46000000,33,2,66,10,28),",
        "  (98,1,'Hộ Vệ GOZ',46000000,33,2,43,10,28),",
        "  (99,1,'Lõi Đỏ',18000000,33,1,47,6,15),",
        "  (100,1,'Thánh Thạch Vàng',25000000,33,1,47,7,18),",
        "  (101,1,'Lõi Băng Xanh',20000000,33,1,47,6,15),",
        "  (102,1,'Thây Ma Cổ Đại',44000000,33,2,62,10,26),",
        "  (104,4,'Phù Thủy Hắc Ám',38000000,33,1,47,9,25),",
        "  (105,1,'Quái Vật Băng Giá',38000000,33,2,30,8,22),",
        "  (106,1,'Yêu Tinh Tuyết',36000000,33,2,47,8,22),",
        "  (107,1,'Khủng Long Băng',36000000,33,2,30,8,22),",
        "  (108,1,'Rắn Độc Ma Giới',34000000,33,2,66,8,22)",
        "ON DUPLICATE KEY UPDATE",
        "  `TYPE` = VALUES(`TYPE`),",
        "  `NAME` = VALUES(`NAME`),",
        "  `hp` = VALUES(`hp`),",
        "  `range_move` = VALUES(`range_move`),",
        "  `speed` = VALUES(`speed`),",
        "  `dart_Type` = VALUES(`dart_Type`),",
        "  `percent_dame` = VALUES(`percent_dame`),",
        "  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);",
        "",
    ])

    SQL_OUT.write_text("\n".join(sql_lines), encoding="utf-8", newline="\n")
    print(f"Wrote {SQL_OUT} ({SQL_OUT.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
