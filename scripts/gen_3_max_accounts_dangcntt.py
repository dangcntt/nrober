#!/usr/bin/env python3
"""
Generate idempotent SQL script to upsert 3 Hộp SKH Thần Linh Max (+20%, 9 Sao)
item templates (#1936, #1937, #1938) and create/update 3 fully maxed accounts:
  - dangcntt1 (Trái Đất, mk='1', Dịch chuyển tức thời +150%)
  - dangcntt2 (Namek,    mk='1', Liên hoàn +25%)
  - dangcntt3 (Xayda,    mk='1', Đấm Galick +25%)

Outputs: scripts/create_3_max_accounts_dangcntt.sql (UTF-8 no BOM, LF, zero USE).
"""
import json
from pathlib import Path

NOW_MS = 1798540000000
PERM_TS = 4102444800000  # 2100-01-01T00:00:00Z
OUT_PATH = Path(__file__).resolve().parent / "create_3_max_accounts_dangcntt.sql"

MAX_GOLD = 200_000_000_000
MAX_GEM = 1_000_000_000
MAX_RUBY = 1_000_000_000
GOLD_BAR_QTY = 10_000
MAX_POWER = 120_000_000_000

# SKH set ID -> sub option IDs (matching ItemService.getOptionIdsBySKH)
SKH_SUB_OPTS = {
    127: [139],
    128: [140],
    129: [141],
    130: [142],
    131: [143],
    132: [144],
    133: [136],
    134: [137],
    135: [138],
    233: [234],
    237: [238, 239, 240],
    241: [242, 243, 244],
    245: [246, 247, 248],
    251: [252, 253, 254],
}

# Than Linh IDs per planet: [Ao, Quan, Gang, Giay, Nhan]
TL_IDS = {
    0: [555, 556, 562, 563, 561],
    1: [557, 558, 564, 565, 561],
    2: [559, 560, 566, 567, 561],
}

# Huy Diet IDs per planet: [Ao, Quan, Gang, Giay, Nhan]
HD_IDS = {
    0: [650, 651, 657, 658, 656],
    1: [652, 653, 659, 660, 656],
    2: [654, 655, 661, 662, 656],
}

# +20% MAX base stats for Huy Diet before +10 scaling
HD_AO_DEF_MAX = {0: 1320, 1: 1200, 2: 1560}
HD_QUAN_HP_MAX = {0: 120, 1: 108, 2: 96}
HD_GANG_SD_MAX = {0: 8400, 1: 7800, 2: 9000}
HD_GIAY_KI_MAX = {0: 96, 1: 108, 2: 102}

QUAN_HP_MAX = {0: 78, 1: 66, 2: 72}
GANG_SD_MAX = {0: 4440, 1: 4200, 2: 4560}
GIAY_KI_MAX = {0: 58, 1: 72, 2: 60}

# All verified stackable combat/stat/farm buff consumables (x100 each)
BUFF_ITEMS_X100 = [
    # Sieu Cap 2 (CN2, BK2, BH2, GX2, AD2)
    1150, 1151, 1152, 1153, 1154,
    # Thuc an Cold (+10% SD SP & De)
    663, 664, 665, 666, 667,
    # Thuc an 2 / Hai san Whis (+5% SD, +5% SDCM, +5% HP)
    880, 881, 882,
    # Nuoc Mia (+10% HP, +10% CM, +10% SD/SDCM/Giap)
    1614, 1615, 1616,
    # Ho tro chien dau / Ta ac / Farm
    638, 1635, 579, 764, 379, 1993,
]


def upgrade_param_10(base: int) -> int:
    """Match NangCapVatPham.calcUpgradedParam applied 10 times (capped at wire-safe 32767)."""
    p = base
    for _ in range(10):
        delta = max(1, (p * 10) // 100)
        p = min(32767, p + delta)
    return p


def jdump(obj) -> str:
    return json.dumps(obj, ensure_ascii=False, separators=(",", ":"))


def make_item(temp_id: int, qty: int, opts: list[tuple[int, int]] | None = None, create_time: int = NOW_MS) -> str:
    if temp_id == -1:
        return '[-1,0,"[]",0]'
    effective_opts = list(opts) if opts else [(73, 0)]
    opt_strs = [jdump([oid, param]) for oid, param in effective_opts]
    return jdump([temp_id, qty, jdump(opt_strs), create_time])


def make_null_item() -> str:
    return make_item(-1, 0)


def make_hd_skh_set(gender: int, skh_opt_id: int, is_hp_star: bool = False) -> list[str]:
    """Return 5 Huy Diet (#650-#662) +20% MAX pieces upgraded to +10 with 9 sao pha le + SKH."""
    star_opt = (77, 45) if is_hp_star else (50, 27)
    base_list = [
        [(47, upgrade_param_10(HD_AO_DEF_MAX[gender])), (21, 15)],
        [(22, upgrade_param_10(HD_QUAN_HP_MAX[gender])), (27, 32767), (21, 15)],
        [(0, upgrade_param_10(HD_GANG_SD_MAX[gender])), (21, 17)],
        [(23, upgrade_param_10(HD_GIAY_KI_MAX[gender])), (28, 32767), (21, 14)],
        [(14, upgrade_param_10(22)), (21, 18)],
    ]
    pieces = []
    for slot in range(5):
        opts = list(base_list[slot])
        opts.append((72, 10))
        opts.append(star_opt)
        opts.extend([(102, 9), (107, 9), (228, 9)])
        opts.append((skh_opt_id, 1))
        for sub_id in SKH_SUB_OPTS[skh_opt_id]:
            opts.append((sub_id, 1))
        opts.append((30, 0))
        pieces.append(make_item(HD_IDS[gender][slot], 1, opts))
    return pieces


def make_tl_skh_set(gender: int, skh_opt_id: int, is_hp_star: bool = False) -> list[str]:
    """Return 5 pieces upgraded to +10 with 9 sao pha le (Full SD or Full HP) + SKH.
    Automatically uses real Huy Diet (#650-#662) base gear for Set Than Huy Diet (251)."""
    if skh_opt_id == 251:
        return make_hd_skh_set(gender, skh_opt_id, is_hp_star=is_hp_star)
    star_opt = (77, 45) if is_hp_star else (50, 27)
    base_list = [
        [(47, upgrade_param_10(960)), (21, 15)],
        [(22, upgrade_param_10(QUAN_HP_MAX[gender])), (27, upgrade_param_10(12000)), (21, 15)],
        [(0, upgrade_param_10(GANG_SD_MAX[gender])), (21, 17)],
        [(23, upgrade_param_10(GIAY_KI_MAX[gender])), (28, upgrade_param_10(12000)), (21, 14)],
        [(14, upgrade_param_10(19)), (21, 18)],
    ]
    pieces = []
    for slot in range(5):
        opts = list(base_list[slot])
        opts.append((72, 10))
        opts.append(star_opt)
        opts.extend([(102, 9), (107, 9), (228, 9)])
        opts.append((skh_opt_id, 1))
        for sub_id in SKH_SUB_OPTS[skh_opt_id]:
            opts.append((sub_id, 1))
        opts.append((30, 0))
        pieces.append(make_item(TL_IDS[gender][slot], 1, opts))
    return pieces


def make_giap6(is_hp_star: bool = False) -> str:
    star_opt = (77, 45) if is_hp_star else (50, 27)
    return make_item(1904, 1, [star_opt, (102, 9), (107, 9), (228, 9), (30, 0)])


def make_ct_black_rose() -> str:
    return make_item(1731, 1, [(50, 33), (77, 30), (103, 30), (5, 30), (14, 15), (106, 1), (30, 0)])


def make_ct_backup() -> str:
    return make_item(1875, 1, [(50, 35), (77, 35), (103, 35), (5, 20), (30, 0)])


def make_pet_hai_ly() -> str:
    return make_item(1682, 1, [(50, 15), (77, 15), (103, 18), (236, 15), (30, 0)])


def make_kem_que() -> str:
    return make_item(1806, 1, [(50, 15), (77, 18), (103, 15), (5, 9), (28, 5), (30, 0)])


def make_khung_long_tm() -> str:
    return make_item(1713, 1, [(50, 18), (77, 15), (103, 15), (226, 3), (236, 15), (30, 0)])


def make_thu_cuoi_cay_thong() -> str:
    return make_item(1749, 1, [(50, 12), (77, 12), (103, 12), (94, 4), (30, 0)])


def make_sach_tk2(gender: int) -> str:
    book_id = {0: 1278, 1: 1279, 2: 1280}[gender]
    return make_item(book_id, 1, [(50, 10), (5, 10), (14, 10), (21, 40), (219, 5), (212, 1000), (30, 0)])


def make_bt5_max() -> str:
    return make_item(1933, 1, [(72, 5), (50, 25), (77, 25), (103, 25), (14, 20), (30, 0)])


def make_badge_sieu_cap() -> str:
    return make_item(1999, 1, [(50, 25), (77, 25), (103, 25), (5, 15), (14, 5), (108, 5), (30, 0)])


def make_skills(skill_ids: list[int]) -> str:
    return jdump([jdump([sid, 7, 0, 0]) for sid in skill_ids])


def make_pet_json(gender: int, pet_body: list[str], pet_skill_ids: list[int]) -> str:
    assert len(pet_body) == 10, f"petBody must be 10 slots, got {len(pet_body)}"
    assert len(pet_skill_ids) == 6, f"petSkills must be 6 slots, got {len(pet_skill_ids)}"
    pet_info = jdump([4, gender, "$Kid Jiren", 0, 0, 0])  # typePet=4, status=FOLLOW
    pet_point = jdump([12, MAX_POWER, MAX_POWER, 10000, 10000, 1_000_000, 1_000_000, 40_000, 2_200, 17, 1_000_000, 1_000_000])
    pet_body_str = jdump(pet_body)
    pet_skill_str = make_skills(pet_skill_ids)
    return jdump([pet_info, pet_point, pet_body_str, pet_skill_str])


def sql_str(s: str) -> str:
    escaped = s.replace("\\", "\\\\").replace("'", "\\'")
    return f"'{escaped}'"


def build_account_spec(cfg: dict) -> dict:
    gender = cfg["gender"]
    # Master body (11 slots matching InventoryService.java)
    master_body = make_tl_skh_set(gender, cfg["master_main_skh"], is_hp_star=False) + [
        make_ct_black_rose(),       # slot 5: CT
        make_giap6(False),          # slot 6: Giap TL c6 (9 sao Full SD)
        make_pet_hai_ly(),          # slot 7: Pet di theo (type 27)
        make_kem_que(),             # slot 8: Deo lung (type 11)
        make_thu_cuoi_cay_thong(),  # slot 9: Thu cuoi (type 23)
        make_sach_tk2(gender),      # slot 10: Sach tuyet ky 2 (type 25)
    ]
    assert len(master_body) == 11

    # Pet body (10 slots matching InventoryService.java)
    pet_is_hp = cfg["pet_is_hp"]
    pet_body = make_tl_skh_set(gender, cfg["pet_main_skh"], is_hp_star=pet_is_hp) + [
        make_ct_black_rose(),       # slot 5: CT
        make_giap6(pet_is_hp),      # slot 6: Giap TL c6
        make_kem_que(),             # slot 7: Deo lung (type 11)
        make_sach_tk2(gender),      # slot 8: Sach tuyet ky 2 (type 25)
        make_thu_cuoi_cay_thong(),  # slot 9: Thu cuoi (type 23)
    ]
    pet_json = make_pet_json(gender, pet_body, cfg["pet_skills"])

    # Bag (120 slots)
    bag: list[str] = []
    # 1. 10,000 Thoi Vang (#457, NO [30,0] so usable/tradable)
    bag.append(make_item(457, GOLD_BAR_QTY, []))
    # 2. Full Ngoc Rong 1-7 sao (#14..#20, x99 each, NO [30,0])
    for db_id in range(14, 21):
        bag.append(make_item(db_id, 99, []))
    # 3. Bong tai Porata cap 5 (#1933) max 4 dong VIP
    bag.append(make_bt5_max())
    # 4. Hop SKH Than Linh Max (+20%, 9 Sao) x10
    bag.append(make_item(cfg["skh_box_id"], 10, []))
    # 5. Danh hieu Sieu cap tra thu tuoi tho (#1999)
    bag.append(make_badge_sieu_cap())
    # 6. Backup CT max vinh vien (#1875) & deo lung SD (#1713)
    bag.append(make_ct_backup())
    bag.append(make_khung_long_tm())
    # 7. Remaining SKH Than Linh +20% MAX 9 sao sets
    for skh_id, is_hp in cfg["bag_skh_sets"]:
        bag.extend(make_tl_skh_set(gender, skh_id, is_hp_star=is_hp))
    # 8. Optional extra Giap c6 for swapping (e.g., XD Pet HP <-> SD)
    if cfg.get("extra_giap6_sd"):
        bag.append(make_giap6(False))
    # 9. All 22 combat / stat / food / farm buff consumables (x100 each)
    for buff_id in BUFF_ITEMS_X100:
        bag.append(make_item(buff_id, 100))

    assert len(bag) <= 120, f"Bag overflow for {cfg['username']}: {len(bag)}"
    while len(bag) < 120:
        bag.append(make_null_item())

    box = [make_null_item() for _ in range(100)]
    lucky = [make_null_item() for _ in range(110)]
    daban = [make_null_item() for _ in range(110)]

    master_skills = cfg["master_skills"]
    shortcut = master_skills[:5] + [-1] * (10 - min(5, len(master_skills)))
    kol_json = jdump({
        "kolQuestStage": 0,
        "kolVIPQuestStage": 0,
        "destronGas70CompletionCount": 0,
        "martialArtsTournamentWins": 0,
        "dailySuperHardQuestCompletionCount": 0,
        "bossBabyDefeatParticipationCount": 0,
        "monsterKillCountAutoTrain": 0,
    })

    return {
        "username": cfg["username"],
        "name": cfg["name"],
        "head": cfg["head"],
        "gender": gender,
        "data_inventory": jdump([MAX_GOLD, MAX_GEM, MAX_RUBY, 0, 0]),
        "data_location": jdump([21 + gender, 300, 336]),
        "data_point": jdump([12, MAX_POWER, MAX_POWER, 10000, 10000, 700000, 700000, 28000, 1900, 17, 0, 0, 700000, 700000]),
        "data_magic_tree": jdump([10, 10, 0, NOW_MS, NOW_MS]),
        "items_body": jdump(master_body),
        "items_bag": jdump(bag),
        "items_box": jdump(box),
        "items_box_lucky_round": jdump(lucky),
        "items_daban": jdump(daban),
        "data_intrinsic": jdump(cfg["intrinsic"]),
        "data_item_time": jdump([0] * 32),
        "data_task": jdump([28, 0, 0]),
        "data_charm": jdump([PERM_TS] * 10),
        "skills": make_skills(master_skills),
        "skills_shortcut": jdump(shortcut),
        "pet": pet_json,
        "data_black_ball": jdump(["[0,0,0]"] * 7),
        "data_side_task": jdump([-1, 0, 0, 0, 20, 0]),
        "BoughtSkill": jdump(master_skills),
        "dataBadges": jdump([{"idBadGes": 325, "timeofUseBadges": PERM_TS, "isUse": True}]),
        "nhiem_vu_kol": kol_json,
    }


ACCOUNTS = [
    {
        "username": "dangcntt1",
        "name": "dangcntt1",
        "name": "trumtd",
        "head": 64,
        "gender": 0,  # Trai Dat
        "intrinsic": [6, 150, 0, 1, 0, 0, 0, 0],  # Dich chuyen tuc thoi +150% max
        "master_skills": [0, 1, 6, 9, 10, 20, 22, 19, 24],
        "pet_skills": [0, 1, 6, 19, 24, 26],
        "skh_box_id": 1936,
        "master_main_skh": 129,  # Songoku (Full SD)
        "pet_main_skh": 251,     # Than Huy Diet (Full SD)
        "pet_is_hp": False,
        "bag_skh_sets": [
            (128, False),  # Kirin (Full SD)
            (127, False),  # Then Xin Hang (Full SD)
            (245, False),  # Than Vu Tru Kaio (Full SD)
        ],
    },
    {
        "username": "dangcntt2",
        "name": "dangcntt2",
        "name": "trumnm",
        "head": 9,
        "gender": 1,  # Namek
        "intrinsic": [13, 25, 0, 1, 0, 0, 0, 0],  # Lien hoan +25% max
        "master_skills": [2, 3, 7, 11, 12, 17, 18, 19, 26],
        "pet_skills": [2, 3, 8, 19, 26, 24],
        "skh_box_id": 1937,
        "master_main_skh": 131,  # Oc Tieu (Full SD)
        "pet_main_skh": 251,     # Than Huy Diet (Full SD)
        "pet_is_hp": False,
        "bag_skh_sets": [
            (130, False),  # Picolo (Full SD)
            (132, False),  # Pikkoro Daimao (Full SD)
            (237, False),  # Nail (Full SD)
        ],
    },
    {
        "username": "dangcntt3",
        "name": "dangcntt3",
        "name": "trumxd",
        "head": 30,
        "gender": 2,  # Xayda
        "intrinsic": [16, 25, 0, 1, 0, 0, 0, 0],  # Dam Galick +25% max
        "master_skills": [4, 5, 8, 13, 14, 21, 23, 19, 25],
        "pet_skills": [4, 5, 8, 13, 25, 24],
        "skh_box_id": 1938,
        "master_main_skh": 133,  # Kakarot / Dam Galick (Full SD)
        "pet_main_skh": 135,     # Nappa #2 (Full HP) equipped on Pet
        "pet_is_hp": True,
        "bag_skh_sets": [
            (134, False),  # Ca Dic (Full SD)
            (241, False),  # Cadic M (Full SD)
            (251, False),  # Than Huy Diet #1 (Full SD - SP)
            (135, True),   # Nappa #1 (Full HP)
            (251, False),  # Than Huy Diet #2 (Full SD - Pet swap)
        ],
        "extra_giap6_sd": True,
    },
]


def main() -> None:
    lines = [
        "-- ============================================================================",
        "-- 3 Max Accounts (dangcntt1-3, mk='1', Trai Dat / Namek / Xayda)",
        "-- + 3 Hop SKH Than Linh Max (+20%, 9 Sao) item templates (#1936, #1937, #1938)",
        "-- Generated by scripts/gen_3_max_accounts_dangcntt.py (UTF-8 no BOM, LF)",
        "-- Idempotent: safe to re-run on MySQL 8.0 / MariaDB 10.4. Zero USE statements.",
        "-- IMPORTANT: Logout dangcntt1-3 (or stop game server) before running!",
        "-- ============================================================================",
        "",
        "SET NAMES utf8mb4;",
        "",
        "-- 0. Ensure item_option_template rows 251-255 exist (Set Than Huy Diet & Du anh)",
        "INSERT INTO `item_option_template` (`id`, `NAME`) VALUES",
        "  (251, 'Set Thần Hủy Diệt'),",
        "  (252, '$[2] +5% chí mạng, +15% sát thương chí mạng'),",
        "  (253, '$[4] +25% sát thương chí mạng, bỏ qua né đòn Boss'),",
        "  (254, '$[5] Xuyên 50% khiên Boss, phá khiên x2, +35% ST lên Boss'),",
        "  (255, 'Dư ảnh cấp #')",
        "ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`);",
        "",
        "-- 0b. Apply brand-new 3-planet Huy Diet (#650-#662) icon IDs (31870..31882)",
        "UPDATE `item_template` SET `icon_id` = 31870 WHERE `id` = 650;",
        "UPDATE `item_template` SET `icon_id` = 31871 WHERE `id` = 651;",
        "UPDATE `item_template` SET `icon_id` = 31872 WHERE `id` = 657;",
        "UPDATE `item_template` SET `icon_id` = 31873 WHERE `id` = 658;",
        "UPDATE `item_template` SET `icon_id` = 31874 WHERE `id` = 652;",
        "UPDATE `item_template` SET `icon_id` = 31875 WHERE `id` = 653;",
        "UPDATE `item_template` SET `icon_id` = 31876 WHERE `id` = 659;",
        "UPDATE `item_template` SET `icon_id` = 31877 WHERE `id` = 660;",
        "UPDATE `item_template` SET `icon_id` = 31878 WHERE `id` = 654;",
        "UPDATE `item_template` SET `icon_id` = 31879 WHERE `id` = 655;",
        "UPDATE `item_template` SET `icon_id` = 31880 WHERE `id` = 661;",
        "UPDATE `item_template` SET `icon_id` = 31881 WHERE `id` = 662;",
        "UPDATE `item_template` SET `icon_id` = 31882 WHERE `id` = 656;",
        "",
        "-- 1. Upsert 3 Hop SKH Than Linh Max (+20%, 9 Sao) item templates",
        "INSERT INTO `item_template` (",
        "  `id`, `TYPE`, `gender`, `NAME`, `description`, `level`,",
        "  `icon_id`, `part`, `is_up_to_up`, `power_require`,",
        "  `gold`, `gem`, `head`, `body`, `leg`",
        ") VALUES",
        "  (1936, 27, 3, 'Hộp SKH Thần Linh Max TĐ', 'Mở chọn 1/5 Set SKH Thần Linh TĐ (+20% MAX, 9 Sao SĐ)', 0, 7852, -1, 1, 0, 0, 0, -1, -1, -1),",
        "  (1937, 27, 3, 'Hộp SKH Thần Linh Max NM', 'Mở chọn 1/5 Set SKH Thần Linh NM (+20% MAX, 9 Sao SĐ)', 0, 7853, -1, 1, 0, 0, 0, -1, -1, -1),",
        "  (1938, 27, 3, 'Hộp SKH Thần Linh Max XD', 'Mở chọn 1/5 Set SKH Thần Linh XD (+20% MAX, 9 Sao SĐ/HP)', 0, 7854, -1, 1, 0, 0, 0, -1, -1, -1)",
        "ON DUPLICATE KEY UPDATE",
        "  `TYPE` = VALUES(`TYPE`),",
        "  `gender` = VALUES(`gender`),",
        "  `NAME` = VALUES(`NAME`),",
        "  `description` = VALUES(`description`),",
        "  `level` = VALUES(`level`),",
        "  `icon_id` = VALUES(`icon_id`),",
        "  `part` = VALUES(`part`),",
        "  `is_up_to_up` = VALUES(`is_up_to_up`),",
        "  `power_require` = VALUES(`power_require`),",
        "  `gold` = VALUES(`gold`),",
        "  `gem` = VALUES(`gem`),",
        "  `head` = VALUES(`head`),",
        "  `body` = VALUES(`body`),",
        "  `leg` = VALUES(`leg`);",
        "",
    ]

    for idx, cfg in enumerate(ACCOUNTS, 1):
        acc = build_account_spec(cfg)
        lines.extend([
            f"-- {idx + 1}. Account & Player: {acc['username']} (gender={acc['gender']})",
            "INSERT INTO `account` (",
            "  `username`, `password`, `email`, `ban`, `is_admin`,",
            "  `last_time_login`, `last_time_logout`, `active`, `thoi_vang`,",
            "  `token`, `xsrf_token`, `newpass`, `vang`, `vip`",
            ") VALUES (",
            f"  {sql_str(acc['username'])}, '1', '', 0, 0,",
            "  '2002-07-30 17:00:00', '2002-07-30 17:00:00', 1, 10000,",
            f"  '', '', '', {MAX_GOLD}, 10",
            ") ON DUPLICATE KEY UPDATE",
            "  `password` = '1',",
            "  `ban` = 0,",
            "  `active` = 1,",
            "  `thoi_vang` = 10000,",
            f"  `vang` = {MAX_GOLD},",
            "  `vip` = 10,",
            "  `last_time_login` = '2002-07-30 17:00:00',",
            "  `last_time_logout` = '2002-07-30 17:00:00';",
            "",
            f"SET @acc_id := (SELECT `id` FROM `account` WHERE `username` = {sql_str(acc['username'])} LIMIT 1);",
            "",
            "INSERT INTO `player` (",
            "  `account_id`, `name`, `head`, `gender`, `have_tennis_space_ship`, `clan_id`,",
            "  `data_inventory`, `data_location`, `data_point`, `data_magic_tree`,",
            "  `items_body`, `items_bag`, `items_box`, `items_box_lucky_round`, `items_daban`,",
            "  `friends`, `enemies`, `data_intrinsic`, `data_item_time`, `data_task`,",
            "  `data_mabu_egg`, `data_charm`, `skills`, `skills_shortcut`, `pet`,",
            "  `data_black_ball`, `data_side_task`, `masterDoesNotAttack`, `data_luyentap`,",
            "  `data_achievement`, `giftcode`, `dailyGift`, `total_damage_maydam`,",
            "  `data_duahau_egg`, `nhiem_vu_kol`, `BoughtSkill`, `dataBadges`, `dataTaskBadges`, `data_event`, `LearnSkill`",
            ") VALUES (",
            f"  @acc_id, {sql_str(acc['name'])}, {acc['head']}, {acc['gender']}, 1, -1,",
            f"  {sql_str(acc['data_inventory'])}, {sql_str(acc['data_location'])}, {sql_str(acc['data_point'])}, {sql_str(acc['data_magic_tree'])},",
            f"  {sql_str(acc['items_body'])}, {sql_str(acc['items_bag'])}, {sql_str(acc['items_box'])}, {sql_str(acc['items_box_lucky_round'])}, {sql_str(acc['items_daban'])},",
            f"  '[]', '[]', {sql_str(acc['data_intrinsic'])}, {sql_str(acc['data_item_time'])}, {sql_str(acc['data_task'])},",
            f"  '[]', {sql_str(acc['data_charm'])}, {sql_str(acc['skills'])}, {sql_str(acc['skills_shortcut'])}, {sql_str(acc['pet'])},",
            f"  {sql_str(acc['data_black_ball'])}, {sql_str(acc['data_side_task'])}, '0', '[]',",
            f"  '[]', '', '[]', 0,",
            f"  '[]', {sql_str(acc['nhiem_vu_kol'])}, {sql_str(acc['BoughtSkill'])}, {sql_str(acc['dataBadges'])}, '[]', '[0,0,0,0,0,0,false,false,false,false]', '[0,-1,0]'",
            ") ON DUPLICATE KEY UPDATE",
            "  `name` = VALUES(`name`),",
            "  `head` = VALUES(`head`),",
            "  `gender` = VALUES(`gender`),",
            "  `have_tennis_space_ship` = VALUES(`have_tennis_space_ship`),",
            "  `data_inventory` = VALUES(`data_inventory`),",
            "  `data_location` = VALUES(`data_location`),",
            "  `data_point` = VALUES(`data_point`),",
            "  `data_magic_tree` = VALUES(`data_magic_tree`),",
            "  `items_body` = VALUES(`items_body`),",
            "  `items_bag` = VALUES(`items_bag`),",
            "  `items_box` = VALUES(`items_box`),",
            "  `items_box_lucky_round` = VALUES(`items_box_lucky_round`),",
            "  `items_daban` = VALUES(`items_daban`),",
            "  `data_intrinsic` = VALUES(`data_intrinsic`),",
            "  `data_item_time` = VALUES(`data_item_time`),",
            "  `data_task` = VALUES(`data_task`),",
            "  `data_charm` = VALUES(`data_charm`),",
            "  `skills` = VALUES(`skills`),",
            "  `skills_shortcut` = VALUES(`skills_shortcut`),",
            "  `pet` = VALUES(`pet`),",
            "  `BoughtSkill` = VALUES(`BoughtSkill`),",
            "  `dataBadges` = VALUES(`dataBadges`),",
            "  `data_event` = VALUES(`data_event`),",
            "  `LearnSkill` = VALUES(`LearnSkill`);",
            "",
        ])

    lines.extend([
        "-- 5. Verify created accounts & players",
        "SELECT a.`id` AS acc_id, a.`username`, a.`active`, a.`thoi_vang`,",
        "       p.`id` AS player_id, p.`name`, p.`gender`,",
        "       JSON_LENGTH(p.`items_body`) AS body_slots,",
        "       JSON_LENGTH(p.`items_bag`) AS bag_slots,",
        "       p.`data_intrinsic`",
        "FROM `account` a",
        "INNER JOIN `player` p ON p.`account_id` = a.`id`",
        "WHERE a.`username` IN ('dangcntt1', 'dangcntt2', 'dangcntt3')",
        "ORDER BY a.`username`;",
        "",
    ])

    sql_text = "\n".join(lines)
    OUT_PATH.write_bytes(sql_text.encode("utf-8"))
    print(f"Wrote {OUT_PATH} ({len(sql_text)} chars, {len(sql_text.encode('utf-8'))} bytes)")


if __name__ == "__main__":
    main()
