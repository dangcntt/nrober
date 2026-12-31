# -*- coding: utf-8 -*-
"""Copy approved Thiên Sứ (31900..31965) & Thần Hủy Diệt (32000..32065) x1..x4 icons
into New/data/icon/x{1..4}/ (NEVER overwriting classic 3784.png) and generate
idempotent MySQL 8 migration: scripts/migration_divine_ascension_120b.sql.

Verified non-colliding IDs against sql/nro_dev_latest.sql:
  - part IDs:        2172..2181 (2166..2171 already exist!)
  - intrinsic IDs:   26..31 (gender=4 Thiên Sứ), 32..37 (gender=5 Thần Hủy Diệt)
  - skill_template:  nclass_id=3 (Thiên Sứ 27..35, slot7=19), nclass_id=4 (Hakaishin 36..44, slot7=19)
  - skill JSON IDs:  186..311 (18 * 7 = 126 skills, max existing is 185)
  - SKH encoding:    opt 172 param 201..206 (avoids AscensionService 1..5)
"""
from __future__ import annotations

import json
import pathlib
import shutil
from typing import Dict, List, Tuple

ROOT = pathlib.Path(r"d:\Game\SRCGAME")
ICON_ROOT = ROOT / "New" / "data" / "icon"
TS_MOCK = ROOT / "scratch" / "thien_su_char_mock"
HD_MOCK = ROOT / "scratch" / "than_huy_diet_mock"
SQL_OUT = ROOT / "scripts" / "migration_divine_ascension_120b.sql"


def copy_icons() -> Tuple[int, int]:
    copied_ts = 0
    copied_hd = 0
    for src_dir, id_lo, id_hi in ((TS_MOCK, 31900, 31965), (HD_MOCK, 32000, 32065)):
        for z in (1, 2, 3, 4):
            d_src = src_dir / f"x{z}"
            d_dst = ICON_ROOT / f"x{z}"
            d_dst.mkdir(parents=True, exist_ok=True)
            if not d_src.exists():
                continue
            for fp in sorted(d_src.glob("*.png")):
                stem = fp.stem
                if not stem.isdigit():
                    continue
                iid = int(stem)
                if iid == 3784 or not (id_lo <= iid <= id_hi):
                    continue
                shutil.copy2(fp, d_dst / fp.name)
                if id_lo == 31900:
                    copied_ts += 1
                else:
                    copied_hd += 1
    return copied_ts, copied_hd


def esc_sql(s: str) -> str:
    return s.replace("\\", "\\\\").replace("'", "\\'")


def build_part_entries() -> List[Tuple[int, int, str]]:
    ts = json.loads((TS_MOCK / "part_thien_su_manifest.json").read_text(encoding="utf-8"))
    hd = json.loads((HD_MOCK / "part_than_huy_diet_manifest.json").read_text(encoding="utf-8"))

    def pack(pi_list: List[Dict]) -> str:
        arr = [[int(p["id"]), int(p["dx"]), int(p["dy"])] for p in pi_list]
        return json.dumps(arr, separators=(",", ":"))

    return [
        # Thiên Sứ: 2172..2176
        (2172, 0, pack(ts["heads"]["merus"]["pi"])),
        (2173, 0, pack(ts["heads"]["whis"]["pi"])),
        (2174, 0, pack(ts["heads"]["vados"]["pi"])),
        (2175, 1, pack(ts["body"]["pi"])),
        (2176, 2, pack(ts["leg"]["pi"])),
        # Thần Hủy Diệt: 2177..2181
        (2177, 0, pack(hd["heads"]["beerus"]["pi"])),
        (2178, 0, pack(hd["heads"]["toppo"]["pi"])),
        (2179, 0, pack(hd["heads"]["ego"]["pi"])),
        (2180, 1, pack(hd["body"]["pi"])),
        (2181, 2, pack(hd["leg"]["pi"])),
    ]


def make_skill_levels(next_id: List[int], base_dmg: int, dmg_step: int, base_mana: int, mana_step: int,
                      base_cd: int, cd_step: int, dx: int, dy: int, max_fight: int, info: str) -> str:
    # Match exact Manager.java double-encoded JSON array format: ["{\"id\":...,...}", ...]
    items = []
    pow_reqs = [
        120_000_000_000,
        125_000_000_000,
        130_000_000_000,
        140_000_000_000,
        150_000_000_000,
        165_000_000_000,
        180_000_000_000,
    ]
    for lv in range(1, 8):
        sid = next_id[0]
        next_id[0] += 1
        obj = {
            "power_require": pow_reqs[lv - 1],
            "damage": base_dmg + dmg_step * (lv - 1),
            "dx": dx + (lv - 1) * 4,
            "dy": dy,
            "price": 0 if lv == 1 else lv * 50,
            "max_fight": max_fight,
            "mana_use": max(1, base_mana + mana_step * (lv - 1)),
            "cool_down": max(300, base_cd - cd_step * (lv - 1)),
            "id": sid,
            "point": lv,
            "info": info,
        }
        items.append(json.dumps(obj, ensure_ascii=False, separators=(",", ":")))
    return json.dumps(items, ensure_ascii=False, separators=(",", ":"))


def generate_sql() -> None:
    parts = build_part_entries()
    next_id = [186]

    # (nclass_id, id, name, max_point, mana_use_type, type, icon_id, dam_info, slot, base_dmg, dmg_step, base_mana, mana_step, base_cd, cd_step, dx, dy, max_fight, info)
    skill_specs = [
        # === nclass_id = 3: THIÊN SỨ ===
        (3, 27, "Quyền Trượng Trảm",       7, 0, 1, 31950, "Tăng sức đánh: #%",          0, 180, 15,  20,  2,   450,  15, 110, 40, 1, "Lướt tốc độ cao tung 4 đòn liên hoàn."),
        (3, 28, "Thánh Quang Chưởng",      7, 0, 1, 31951, "Tăng sức đánh: #%",          1, 320, 25,  65,  5,  1300,  40, 320, 45, 1, "Phóng mũi giáo tinh tú xoắn kép vàng-lam."),
        (3, 29, "Ngưng Đọng Thời Gian",    7, 0, 3, 31952, "Khóa cứng #s",               2,   0,  0, 150, 10, 16000, 600, 380, 120, 10, "Đóng băng thời gian khóa cứng Boss/địch."),
        (3, 30, "Đảo Ngược Thời Gian",     7, 0, 3, 31953, "Hồi #% HP & KI",             3,  55,  4, 140,  8, 18000, 600,  60,  40, 1, "Quay ngược thời gian hồi HP/KI & giải khống."),
        (3, 31, "Bản Năng Tự Vệ",          7, 0, 3, 31954, "Tăng né & tích 12 Tinh Cầu", 4,   0,  0,  20,  0, 28000, 800,  60,  40, 1, "Vô Cực: +25% Né, +25% SĐ & tích tầng 12 Tinh Cầu."),
        (3, 32, "Vòng Hào Quang Phong Ấn", 7, 0, 1, 31955, "Phong ấn -25% giáp: #%",     5, 140, 12, 130,  8, 15000, 500, 300, 60, 1, "Trói Boss bằng ấn vàng, -25% Giáp & -20% SĐ 8s."),
        (3, 19, "Khiên năng lượng",        7, 0, 3,  3784, "Chặn 100% sát thương",       6,   0,  0, 160, 10, 25000, 800,  60,  40, 1, "Khiên bảo vệ dùng chung 5 hệ."),
        (3, 34, "Thập Nhị Vũ Trụ Trận",    7, 0, 1, 31957, "Nhân ST theo Bản Năng: #%",  7, 600, 45, 220, 15, 40000,1000, 380, 90, 5, "Dội 12 tinh cầu, nhân ST theo giây bật Bản Năng."),
        (3, 35, "Thiên Phạt Đại Thiên Sứ", 7, 0, 1, 31958, "Xuyên 30% giáp: #%",         8, 820, 60, 280, 20, 30000, 900, 400, 100, 5, "Cột ánh sáng phán quyết khổng lồ."),
        # === nclass_id = 4: THẦN HỦY DIỆT ===
        (4, 36, "Loạn Vũ Ma Trảo",          7, 0, 1, 32050, "Tăng sức đánh: #%",          0, 210, 18,  25,  2,   550,  15, 120, 45, 1, "Dịch chuyển 5 góc chém X-trảo liên hoàn."),
        (4, 37, "Liên Hoàn Đạn Hakai",      7, 0, 1, 32051, "Tăng sức đánh: #%",          1, 340, 28,  70,  5,  1400,  40, 340, 50, 1, "Phóng 6 cầu Hakai rẽ vòng cung đuổi mục tiêu."),
        (4, 38, "Bạo Nộ Thần Hủy Diệt",     7, 0, 3, 32052, "+40% SĐ, +25% CM, hút HP",   2,   0,  0,  40,  3, 28000, 800,  60,  40, 1, "Giải phóng uy áp Hakaishin trong 30 giây."),
        (4, 39, "Hố Đen Trọng Lực",         7, 0, 1, 32053, "Kéo Boss & -35% giáp: #%",   3, 290, 22, 140,  8, 16000, 500, 350, 80, 5, "Hố Đen kéo Boss về tâm, giảm 35% giáp 7s."),
        (4, 40, "Mưa Thiên Thạch Diệt Thế", 7, 0, 3, 32054, "Xé không gian AoE: #%",      4, 420, 35, 160, 10, 18000, 600, 420, 120, 8, "Xé không gian gọi 10 thiên thạch dội xuống."),
        (4, 41, "Búng Tay Xóa Sổ",          7, 0, 1, 32055, "ST Chuẩn & choáng 2.5s: #%", 5, 360, 30, 130,  8, 14000, 400, 280, 50, 1, "Hiến tế 10% HP gây ST Chuẩn xuyên giáp + choáng."),
        (4, 19, "Khiên năng lượng",         7, 0, 3,  3784, "Chặn 100% sát thương",       6,   0,  0, 160, 10, 25000, 800,  60,  40, 1, "Khiên bảo vệ dùng chung 5 hệ."),
        (4, 43, "Thiên Hà Hủy Diệt Cầu",    7, 0, 1, 32057, "Máu mất càng đau x2.5: #%",  7, 680, 50, 230, 15, 38000,1000, 400, 100, 5, "Nén Mặt Trời Đen-Tím, Boss thấp HP càng đau."),
        (4, 44, "Hakai Tuyệt Diệt",         7, 0, 1, 32058, "Execute <20% HP +60%: #%",   8, 860, 65, 280, 20, 30000, 900, 400, 100, 5, "Nhấc bổng Boss hô HAKAI! xóa sổ mục tiêu."),
    ]

    intrinsics = [
        # Thiên Sứ: gender = 4 (id 26..31)
        (26, "Quyền Trượng Trảm +p0% đến p1% sát thương",       15, 35, 0, 0, 31960, 4),
        (27, "Thánh Quang Chưởng +p0% đến p1% sát thương",      15, 35, 0, 0, 31961, 4),
        (28, "Bản Năng Tự Vệ +p0% đến p1% né đòn",               5, 15, 0, 0, 31962, 4),
        (29, "Ngưng Đọng kéo dài +p0 đến p1 giây",               1,  2, 0, 0, 31963, 4),
        (30, "Đảo Ngược hồi thêm +p0% đến p1% HP & KI",         10, 25, 0, 0, 31964, 4),
        (31, "Thiên Phạt Đại Thiên Sứ +p0% đến p1% sát thương", 20, 45, 0, 0, 31965, 4),
        # Thần Hủy Diệt: gender = 5 (id 32..37)
        (32, "Loạn Vũ Ma Trảo +p0% đến p1% sát thương",         15, 35, 0, 0, 32060, 5),
        (33, "Liên Hoàn Đạn Hakai +p0% đến p1% sát thương",     15, 35, 0, 0, 32061, 5),
        (34, "Bạo Nộ Thần Hủy Diệt hút thêm +p0% đến p1% HP",    5, 15, 0, 0, 32062, 5),
        (35, "Hố Đen tăng ST nghiền & giảm giáp +p0% đến p1%",  10, 25, 0, 0, 32063, 5),
        (36, "Mưa Thiên Thạch Diệt Thế +p0% đến p1% ST",        15, 35, 0, 0, 32064, 5),
        (37, "Hakai Tuyệt Diệt +p0% đến p1% sát thương",        20, 45, 0, 0, 32065, 5),
    ]

    lines = [
        "-- =============================================================================",
        "-- MIGRATION: CHUYEN SINH THAN CANH 120 TY (THIEN SU & THAN HUY DIET)",
        "-- Idempotent MySQL 8.x script — safe to re-run multiple times.",
        "-- Part IDs: 2172..2181 | Intrinsic IDs: 26..37 (gender 4=TS, 5=HD)",
        "-- Skill Classes: nclass_id=3 (Thien Su), nclass_id=4 (Than Huy Diet)",
        "-- SKH Encoding: item option 172 params 201..206 (avoids Ascension tier 1..5)",
        "-- =============================================================================",
        "",
        "DROP PROCEDURE IF EXISTS sp_add_divine_columns;",
        "DELIMITER $$",
        "CREATE PROCEDURE sp_add_divine_columns()",
        "BEGIN",
        "  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'player_ascension' AND COLUMN_NAME = 'divine_path') THEN",
        "    ALTER TABLE `player_ascension` ADD COLUMN `divine_path` TINYINT NOT NULL DEFAULT 0;",
        "  END IF;",
        "  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'player_ascension' AND COLUMN_NAME = 'divine_form') THEN",
        "    ALTER TABLE `player_ascension` ADD COLUMN `divine_form` TINYINT NOT NULL DEFAULT 0;",
        "  END IF;",
        "  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'player_ascension' AND COLUMN_NAME = 'divine_active') THEN",
        "    ALTER TABLE `player_ascension` ADD COLUMN `divine_active` TINYINT NOT NULL DEFAULT 1;",
        "  END IF;",
        "  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'player_ascension' AND COLUMN_NAME = 'divine_skills_json') THEN",
        "    ALTER TABLE `player_ascension` ADD COLUMN `divine_skills_json` TEXT NULL;",
        "  END IF;",
        "  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'player_ascension' AND COLUMN_NAME = 'divine_intrinsic_json') THEN",
        "    ALTER TABLE `player_ascension` ADD COLUMN `divine_intrinsic_json` TEXT NULL;",
        "  END IF;",
        "  IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'player_ascension' AND COLUMN_NAME = 'divine_switch_cd') THEN",
        "    ALTER TABLE `player_ascension` ADD COLUMN `divine_switch_cd` BIGINT NOT NULL DEFAULT 0;",
        "  END IF;",
        "END$$",
        "DELIMITER ;",
        "CALL sp_add_divine_columns();",
        "DROP PROCEDURE IF EXISTS sp_add_divine_columns;",
        "",
        "-- 1) 10 New Parts (2172..2176 Thien Su, 2177..2181 Than Huy Diet)",
        "DELETE FROM `part` WHERE `id` BETWEEN 2172 AND 2181;",
        "INSERT INTO `part` (`id`, `TYPE`, `DATA`) VALUES",
    ]
    part_rows = [f"  ({pid}, {ptype}, '{esc_sql(pdata)}')" for pid, ptype, pdata in parts]
    lines.append(",\n".join(part_rows) + ";")
    lines.append("")

    lines.append("-- 2) 18 Skill Templates (nclass_id 3 & 4, slot 7 shares Khiên 19 / icon 3784)")
    for sp in skill_specs:
        nc, sid, name, mp, mut, stype, icon_id, dam_info, slot, bd, ds, bm, ms, bcd, cds, dx, dy, mf, info = sp
        skills_json = make_skill_levels(next_id, bd, ds, bm, ms, bcd, cds, dx, dy, mf, info)
        lines.append(
            f"INSERT INTO `skill_template` (`nclass_id`,`id`,`NAME`,`max_point`,`mana_use_type`,`TYPE`,`icon_id`,`dam_info`,`slot`,`skills`) "
            f"VALUES ({nc},{sid},'{esc_sql(name)}',{mp},{mut},{stype},{icon_id},'{esc_sql(dam_info)}',{slot},'{esc_sql(skills_json)}') "
            f"ON DUPLICATE KEY UPDATE `NAME`=VALUES(`NAME`),`max_point`=VALUES(`max_point`),`mana_use_type`=VALUES(`mana_use_type`),"
            f"`TYPE`=VALUES(`TYPE`),`icon_id`=VALUES(`icon_id`),`dam_info`=VALUES(`dam_info`),`slot`=VALUES(`slot`),`skills`=VALUES(`skills`);"
        )
    lines.append("")

    lines.append("-- 3) 12 Intrinsics (gender=4 Thien Su 26..31, gender=5 Than Huy Diet 32..37)")
    for iid, name, p1f, p1t, p2f, p2t, icon, gender in intrinsics:
        lines.append(
            f"INSERT INTO `intrinsic` (`id`,`NAME`,`param_from_1`,`param_to_1`,`param_from_2`,`param_to_2`,`icon`,`gender`) "
            f"VALUES ({iid},'{esc_sql(name)}',{p1f},{p1t},{p2f},{p2t},{icon},{gender}) "
            f"ON DUPLICATE KEY UPDATE `NAME`=VALUES(`NAME`),`param_from_1`=VALUES(`param_from_1`),`param_to_1`=VALUES(`param_to_1`),"
            f"`param_from_2`=VALUES(`param_from_2`),`param_to_2`=VALUES(`param_to_2`),`icon`=VALUES(`icon`),`gender`=VALUES(`gender`);"
        )
    lines.append("")
    lines.append(f"-- Total skill JSON IDs allocated: 186..{next_id[0] - 1}")
    lines.append("")
    lines.append("-- 4) 3 New DBS Storyline Ascension Items (2000..2002, icons 32070..32072)")
    lines.append(
        "INSERT INTO `item_template` (`id`, `TYPE`, `gender`, `NAME`, `description`, `level`, `icon_id`, `part`, `is_up_to_up`, `power_require`, `gold`, `gem`, `head`, `body`, `leg`) VALUES"
    )
    lines.append(
        "  (2000, 27, 3, 'Thần Khí Đại Thiên Sứ', 'Tinh thể Thần Khí tinh khiết do Đại Thiên Sứ kết tinh tại Cung Điện Zeno. Dùng để Chuyển Sinh Thần Cảnh 120 tỷ, đổi nhánh và khắc ấn SKH Thần.', 0, 32070, -1, 1, 0, 0, 0, -1, -1, -1),"
    )
    lines.append(
        "  (2001, 27, 3, 'Mảnh Quyền Trượng Thiên Sứ', 'Mảnh ngọc thời gian từ Quyền Trượng của Whis & Vados. Tín vật bắt buộc để bước vào nhánh Thiên Sứ.', 0, 32071, -1, 1, 0, 0, 0, -1, -1, -1),"
    )
    lines.append(
        "  (2002, 27, 3, 'Hỏa Hồn Hủy Diệt', 'Ngọn lửa tím Hakai trích xuất từ Ấn Hakaishin của Beerus & Toppo. Tín vật bắt buộc để bước vào nhánh Thần Hủy Diệt.', 0, 32072, -1, 1, 0, 0, 0, -1, -1, -1)"
    )
    lines.append("ON DUPLICATE KEY UPDATE")
    lines.append(
        "  `TYPE`=VALUES(`TYPE`), `gender`=VALUES(`gender`), `NAME`=VALUES(`NAME`),"
    )
    lines.append(
        "  `description`=VALUES(`description`), `level`=VALUES(`level`), `icon_id`=VALUES(`icon_id`),"
    )
    lines.append(
        "  `part`=VALUES(`part`), `is_up_to_up`=VALUES(`is_up_to_up`), `power_require`=VALUES(`power_require`),"
    )
    lines.append(
        "  `gold`=VALUES(`gold`), `gem`=VALUES(`gem`), `head`=VALUES(`head`), `body`=VALUES(`body`), `leg`=VALUES(`leg`);"
    )
    SQL_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Generated {SQL_OUT} ({len(lines)} lines, skill JSON IDs 186..{next_id[0]-1})")


if __name__ == "__main__":
    c_ts, c_hd = copy_icons()
    print(f"Copied icons -> TS: {c_ts} files, HD: {c_hd} files (3784 untouched!)")
    generate_sql()
