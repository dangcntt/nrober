-- ============================================================================
-- DRAFT MIGRATION — SPRINT 8: BLACK MARKET, ASCENSION CS1-CS5 (S2b),
--                             PET 2.0 (S2b), OPTIONS <=255 (39,172) & BADGE #28
-- ============================================================================
-- STATUS:        DRAFT ONLY (DO NOT APPLY TO PRODUCTION WITHOUT REVIEW)
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.3+ | UTF-8 (no BOM) | Idempotent
-- PREREQUISITES:
--   1. Phase 0 economy fixes COMPLETE (ConsignShopService currency dupe,
--      ShopService 37M vs 500M arbitrage, ruby dupe, tlGold hook).
--      WARNING: Enabling Black Market / Ascension before Phase 0 causes severe
--      economy distortion (sim S3: 302.7T liquidity in 90 days!).
--   2. `draft_sprint6_tower_battlepass.sql` & `scripts/sprint5_expansion_all.sql`
--      applied (so BT4 1930-1932, DTS 1940-1959, +10 stone 1960 exist).
--   3. Java patch: add `ConstPlayer.HOP_THE_PORATA4 = 11` (NOT 10 — Gogeta!).
-- CALIBRATION SOURCE: `sim-economy` #125 scenario `S2b Calibrated Target`
--   - D90/D15 ratios: Gold 1.41x | TV 1.87x | Gem 1.34x | Liq37M 1.54x
--   - Ascension CS1-CS3 raw gold costs: 5B / 12B / 25B (CS4-CS5: 45B / 75B)
--   - Pet 2.0 Evolution costs: 40 / 100 / 200 TV (457)
-- ID ALLOCATION (ZERO COLLISION):
--   - item_template:        1921-1929 (empty type=75 placeholders in dump)
--                           icons 15643-15651 verified in New/data/icon/x1 & x4!
--   - item_option_template: <=255 WIRE-SAFE ONLY (writeByte 0-255 ceiling!)
--                           Reuses verified dead placeholders: 39, 172 (0 DB/Java refs)
--                           opt 66 EXCLUDED (30 live item_shop_option rows id 435-464!)
--                           188-190 kept AS-IS (reactivate-safe Pet 2.0 per doc 18_)
--                           256-259 BLOCKED/COMMENTED until writeShort FE rebuild!
--   - data_badges:          28 (Ascension CS5; #25-27 & #29 belong to Sprint 7!)
--   - effects used:         245 (verified DataEffect_245 + x1 + x4, unused)
--   - posts:                128 (trangthai=1 HIDDEN DRAFT per events_live.php:687-692; NEVER touches #124-#127)
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: `web_event_state` DRAFT FLAGS (NON-DESTRUCTIVE JSON_MERGE_PATCH)
-- ============================================================================
UPDATE `web_event_state`
SET
  `events_json` = JSON_MERGE_PATCH(
    JSON_OBJECT(
      'FEATURE_BLACK_MARKET', false,
      'FEATURE_ASCENSION', false,
      'FEATURE_PET_2_0', false
    ),
    `events_json`
  ),
  `source` = 'draft_sprint8_backfill',
  `updated_at` = NOW()
WHERE `id` = 1;

-- ============================================================================
-- SECTION 2: RESERVED `item_template` 1921-1929 (BLACK MARKET & PET 2.0)
-- Existing dump rows 1921-1929 are empty placeholders (TYPE=75, NAME='', icon_id=0).
-- Icons 15643-15651 verified present in BOTH New/data/icon/x1 and x4 (0 DB refs).
-- Note: description column is varchar(75).
-- ============================================================================
INSERT INTO `item_template` (`id`,`TYPE`,`gender`,`NAME`,`description`,`level`,`icon_id`,`part`,`is_up_to_up`,`power_require`,`gold`,`gem`,`head`,`body`,`leg`) VALUES
  (1921,27,3,'Hộp Mảnh ĐTS Cuối Tuần','Mở chọn 1 mảnh Đại Thiên Sứ tại Chợ Đen (khóa)',0,15643,-1,1,0,0,0,-1,-1,-1),
  (1922,27,3,'Hộp Bí Kíp Chợ Đen','Mở ngẫu nhiên Đá +10, Mảnh BT4, Hồn BT (công khai)',0,15644,-1,1,0,0,0,-1,-1,-1),
  (1923,27,3,'Rương Tiếp Tế Đệ Tử','Mở nhận nguyên liệu tiến hóa Đệ Tử 2.0 (khóa)',0,15645,-1,1,0,0,0,-1,-1,-1),
  (1924,27,3,'Vòng Cổ Chiến Binh (Sơ)','Trang bị ô 7 Đệ Tử: tăng nhẹ HP/KI/SĐ',0,15646,-1,0,40000000,0,0,-1,-1,-1),
  (1925,27,3,'Vòng Cổ Thần Long (Trung)','Trang bị ô 7 Đệ Tử: tăng khá HP/KI/SĐ (khóa)',0,15647,-1,0,80000000,0,0,-1,-1,-1),
  (1926,27,3,'Vòng Cổ Hủy Diệt (Cao)','Trang bị ô 7 Đệ Tử: tối đa +15% HP/KI/SĐ (khóa)',0,15648,-1,0,120000000,0,0,-1,-1,-1),
  (1927,27,3,'Cổ Vật Linh Hồn (Sơ)','Trang bị ô 8 Đệ Tử: tăng nhẹ chí mạng/duyên phận',0,15649,-1,0,40000000,0,0,-1,-1,-1),
  (1928,27,3,'Cổ Vật Thiên Sứ (Trung)','Trang bị ô 8 Đệ Tử: +3% chí mạng, giảm thể lực',0,15650,-1,0,80000000,0,0,-1,-1,-1),
  (1929,27,3,'Cổ Vật Tối Thượng (Cao)','Trang bị ô 8 Đệ Tử: tối đa +5% chí mạng (khóa)',0,15651,-1,0,120000000,0,0,-1,-1,-1)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `gender` = VALUES(`gender`),
  `NAME` = VALUES(`NAME`),
  `description` = VALUES(`description`),
  `level` = VALUES(`level`),
  `icon_id` = VALUES(`icon_id`),
  `part` = VALUES(`part`),
  `is_up_to_up` = VALUES(`is_up_to_up`),
  `power_require` = VALUES(`power_require`),
  `gold` = VALUES(`gold`),
  `gem` = VALUES(`gem`),
  `head` = VALUES(`head`),
  `body` = VALUES(`body`),
  `leg` = VALUES(`leg`);

-- ============================================================================
-- SECTION 3: `item_option_template` — WIRE-SAFE `<=255` FIX (writeByte CEILING!)
-- ----------------------------------------------------------------------------
-- CRITICAL PROTOCOL LIMIT (verified by `res-craft-gear` #182 & `ver-architect` #191):
--   The game server writes `optionTemplate.id` via `writeByte(...)` at 18 wire
--   call sites (InventoryService.java:594,637,677; Service.java:866,886,906,1592;
--   Trade.java:340,357; ShopService.java:199,254,308,346,389,438;
--   ConsignShopService.java:225,498,529). Any ID >= 256 SILENTLY WRAPS to 0-3!
--
-- VERIFIED CLEAN `<=255` PLACEHOLDERS (cross-checked vs sql/nro_dev_latest.sql & src/):
--   - ID  39 (orig: '<Cập nhật bản mới để xem>') -> SAFE (0 DB / 0 Java opt refs)
--   - ID 172 (orig: '#')                         -> SAFE (0 DB / 0 Java opt refs)
--   - ID  66 (orig: 'Chưa có')                   -> EXCLUDED! 30 live rows in
--       `item_shop_option` (id 435-464, item_shop_id 380-409, tab 14 'Bùa 1 giờ',
--       param=0). Do NOT rename 66 without cleaning those 30 shop option rows!
--   - IDs 188-190 ('Đệ tử chưởng kamejoko/antomic/masenko +#% sát thương') &
--     IDs 201-203 / 215 / 232 / 235 -> 0 DB / 0 Java opt refs, kept UNMODIFIED
--     so Pet 2.0 / endgame can reactivate them AS-IS (per doc 18_ §1.5B, 0 rename!).
--
-- Mapping from former DRAFT 256-259 -> wire-safe <=255:
--   - Former 256 -> ID  39: '[DRAFT] Duyên phận đệ tử +#%'
--   - Former 257 -> REACTIVATE 188-190 AS-IS (no rename needed) for Pet 2.0 skills
--   - Former 258 -> ID 172: '[DRAFT] Cảnh giới chuyển sinh cấp #'
--   - Former 259 -> DEFERRED (FE Ma Giới expansion awaits writeShort FE rebuild)
--
-- NOTE: Requires `DataGame.vsItem` bump (17 -> 18) when applied + Java wired.
-- ============================================================================
UPDATE `item_option_template`
SET `NAME` = '[DRAFT] Duyên phận đệ tử +#%'
WHERE `id` = 39 AND `NAME` IN ('<Cập nhật bản mới để xem>', '[DRAFT] Duyên phận đệ tử +#%');

UPDATE `item_option_template`
SET `NAME` = '[DRAFT] Cảnh giới chuyển sinh cấp #'
WHERE `id` = 172 AND `NAME` IN ('#', '[DRAFT] Cảnh giới chuyển sinh cấp #');

-- [BLOCKED UNTIL writeShort FE REBUILD]
-- DO NOT UNCOMMENT while any of the 18 wire call sites still uses writeByte().
-- IDs 256-259 silently wrap modulo 256 to IDs 0-3 on the client wire protocol!
-- INSERT INTO `item_option_template` (`id`, `NAME`) VALUES
--   (256, '[DRAFT] Duyên phận đệ tử +#%'),
--   (257, '[DRAFT] Tăng #% sát thương chiêu 5 đệ tử'),
--   (258, '[DRAFT] Cảnh giới chuyển sinh cấp #'),
--   (259, '[DRAFT] Dự phòng mở rộng FE Ma Giới #')
-- ON DUPLICATE KEY UPDATE
--   `NAME` = VALUES(`NAME`);

-- ============================================================================
-- SECTION 4: WEEKEND BLACK MARKET TABLES (FEATURE_BLACK_MARKET)
-- Opens Fri 18:00 -> Sun 23:59 (UTC+7) via `feature_flag_schedule`.
-- Atomic stock deduction: UPDATE ... SET remaining = remaining - 1 WHERE remaining > 0
-- Creates the game's first Ruby (price_type=3) currency sink!
-- ============================================================================
CREATE TABLE IF NOT EXISTS `black_market_stock` (
  `cycle_id` INT NOT NULL,
  `slot_id` TINYINT NOT NULL,
  `item_id` INT NOT NULL,
  `item_qty` INT NOT NULL DEFAULT 1,
  `price_type` TINYINT NOT NULL COMMENT '0=GOLD, 1=GEM, 2=TV_457, 3=RUBY',
  `price_amount` BIGINT NOT NULL,
  `remaining` INT NOT NULL,
  `limit_per_account` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`cycle_id`, `slot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `black_market_purchases` (
  `cycle_id` INT NOT NULL,
  `slot_id` TINYINT NOT NULL,
  `account_id` INT NOT NULL,
  `qty_bought` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`cycle_id`, `slot_id`, `account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed DRAFT Cycle 1 (S2b calibrated limited server stock; all high-tier items get opt 30!)
INSERT INTO `black_market_stock` (`cycle_id`,`slot_id`,`item_id`,`item_qty`,`price_type`,`price_amount`,`remaining`,`limit_per_account`) VALUES
  (1, 1, 1921, 5, 0, 2000000000, 100, 2),  -- 2B raw Gold sink -> 5x Hop Manh DTS (opt 30)
  (1, 2, 1922, 1, 2, 10,          50, 2),  -- 10 TV (457) sink -> Hop Bi Kip Cho Den
  (1, 3, 1923, 1, 1, 500,         80, 2),  -- 500 Gem sink -> Ruong Tiep Te De Tu
  (1, 4, 1960, 1, 3, 200,         30, 1),  -- 200 Ruby sink (first ruby shop!) -> Da +10
  (1, 5, 1909, 5, 0, 1500000000,  80, 2)   -- 1.5B raw Gold sink -> 5x Manh Set Huy Diet
ON DUPLICATE KEY UPDATE
  `item_id` = VALUES(`item_id`),
  `item_qty` = VALUES(`item_qty`),
  `price_type` = VALUES(`price_type`),
  `price_amount` = VALUES(`price_amount`),
  `remaining` = VALUES(`remaining`),
  `limit_per_account` = VALUES(`limit_per_account`);

-- ============================================================================
-- SECTION 5: ASCENSION / REBIRTH CS1-CS5 (`S2b` CALIBRATED — FEATURE_ASCENSION)
-- Prerequisite: limitPower >= MAX_LIMIT (12) AND power >= 120,000,000,000
-- S2b CALIBRATED COST SCHEDULE (DO NOT use uncalibrated draft #120 520B costs!):
--   CS1 Phá Kén:    5B raw gold +  500 gem                       -> +2% base, +2 pts
--   CS2 Thức Tỉnh: 12B raw gold + 1000 gem +  20 boss mats       -> +4% base, +3 pts (5)
--   CS3 Thần Cảnh: 25B raw gold + 2000 gem +  50 boss mats       -> +6% base, +4 pts (9), +1% crit
--   CS4 Hủy Diệt:  45B raw gold + 4000 gem +  80 boss mats       -> +8% base, +5 pts (14), +2% crit
--   CS5 Siêu Việt: 75B raw gold + 6000 gem + 120 boss mats       -> +10% base, +6 pts (20), +3% crit, Badge #28
-- All stat calculations MUST use `long` clamped to <= 2,000,000,000 before `int` cast.
-- Main task progress MUST be preserved (prevents TaskService reward replay!).
-- ============================================================================
CREATE TABLE IF NOT EXISTS `player_ascension` (
  `player_id` BIGINT NOT NULL,
  `rebirth_level` TINYINT NOT NULL DEFAULT 0 COMMENT '0..5 (CS1..CS5)',
  `talent_points` INT NOT NULL DEFAULT 0 COMMENT 'Unspent points (max 20 total at CS5)',
  `talent_json` VARCHAR(500) NOT NULL DEFAULT '{}',
  `last_rebirth_at` BIGINT NOT NULL DEFAULT 0,
  `last_respec_at` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 6: PET 2.0 (`S2b` CALIBRATED — FEATURE_PET_2_0)
-- Requires Java patch: ConstPlayer.HOP_THE_PORATA4 = 11 (NOT 10 — Gogeta!)
-- S2b CALIBRATED EVOLUTION COSTS (DO NOT use uncalibrated draft #120 850 TV!):
--   Tier 1 (40B pet SM):  40 TV + 1000 gem +  50 Hon BT (934) -> +8% HP/KI/SD, unlock slots 7-8
--   Tier 2 (80B pet SM): 100 TV + 2500 gem + 120 Hon BT (934) -> +16% HP/KI/SD, -15% stamina drain
--   Tier 3 (120B pet SM):200 TV + 5000 gem + 250 Hon BT (934) -> +25% HP/KI/SD, Skill 5 awake Lv5
-- Daily bond EXP cap: 500/day (anti-macro).
-- ============================================================================
CREATE TABLE IF NOT EXISTS `pet_evolution` (
  `player_id` BIGINT NOT NULL,
  `evo_tier` TINYINT NOT NULL DEFAULT 0 COMMENT '0..3 (S2b: 40/100/200 TV)',
  `bond_exp` INT NOT NULL DEFAULT 0,
  `bond_level` TINYINT NOT NULL DEFAULT 1 COMMENT '1..10',
  `awake_skill_idx` TINYINT NOT NULL DEFAULT 4,
  `awake_level` TINYINT NOT NULL DEFAULT 0 COMMENT '0..5 (fail never deletes skill)',
  `daily_bond_exp` INT NOT NULL DEFAULT 0,
  `daily_reset_ymd` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 7: `data_badges` ID 28 — ASCENSION CS5 (EXPLICIT PK! AUTO_INCREMENT=223)
-- Effect 245 verified present in data/effdata + New/data/effect/x1 & x4 (unused).
-- idItem = 0 placeholder (DRAFT: assign item ID >= 1964 only if bag item needed).
-- ============================================================================
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (28, 245, 0, 'Siêu Việt CS5', '[{"param":15,"id":50},{"param":15,"id":77},{"param":15,"id":103},{"param":6,"id":5},{"param":30,"id":93}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- ============================================================================
-- SECTION 8: DRAFT FORUM POST #128 (trangthai=1 HIDDEN per events_live.php:687-692!)
-- Note: In this codebase, posts.trangthai = 0 is VISIBLE, 1 is HIDDEN/DRAFT!
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES
  (
    128,
    '[DRAFT SPRINT 8] Chợ Đen Cuối Tuần, Chuyển Sinh CS1–CS5 & Đệ Tử 2.0 (Cân Bằng S2b)',
    '## 1. Chợ Đen Cuối Tuần (`FEATURE_BLACK_MARKET`)\n- Mở định kỳ **Thứ 6 (18:00) → Chủ Nhật (23:59)**.\n- Tồn kho giới hạn toàn server, hỗ trợ **Vàng thô, Thỏi vàng (`457`), Ngọc xanh & Hồng ngọc (Ruby)**.\n- Vật phẩm cao cấp mặc định gắn **opt `30` (không giao dịch)** để triệt tiêu đầu cơ và ổn định lạm phát.\n\n---\n\n## 2. Chuyển Sinh CS1–CS5 & Bảng Thiên Phú (`S2b Calibrated`)\n- Yêu cầu **120 Tỷ SM** + giới hạn tối đa.\n- **Chi phí chuẩn `S2b`:** CS1 `5B` · CS2 `12B` · CS3 `25B` · CS4 `45B` · CS5 `75B` vàng thô (kèm ngọc & nguyên liệu Boss).\n- Giữ nguyên **100% trang bị, kỹ năng, đệ tử & tiến độ nhiệm vụ chính**. Đạt **CS5** nhận huy hiệu **`#28` (Siêu Việt CS5)** và tổng **20 điểm Thiên Phú**.\n\n---\n\n## 3. Đệ Tử 2.0 (`S2b Calibrated` & Porata Cấp 4)\n- **Tiến hóa 3 bậc:** `40 / 100 / 200` Thỏi vàng (`457`) kèm Ngọc xanh & Hồn Bông Tai (`934`).\n- Mở khóa **ô trang bị `7–8`** (vật phẩm `1924–1929`), **Duyên phận Lv1–10** (cap `500 exp/ngày`), và thức tỉnh kỹ năng thứ 5 (thất bại **không mất kỹ năng**).\n- *Lưu ý kỹ thuật:* Hợp thể Porata cấp 4 dùng hằng **`ConstPlayer.HOP_THE_PORATA4 = 11`** (tránh xung đột `HOP_THE_GOGETA = 10`).',
    'admin',
    1,
    0,
    1,
    0
  )
ON DUPLICATE KEY UPDATE
  `tieude` = VALUES(`tieude`),
  `noidung` = VALUES(`noidung`),
  `username` = VALUES(`username`),
  `theloai` = VALUES(`theloai`),
  `ghimbai` = VALUES(`ghimbai`),
  `trangthai` = VALUES(`trangthai`);
