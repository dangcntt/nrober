-- ============================================================================
-- PHASE 0: CRITICAL DB REPAIR & PRE-SPRINT 6 HYGIENE
-- ============================================================================
-- STATUS:        PROMOTED TO scripts/ (REVIEW BACKUP BEFORE APPLYING TO LIVE DB)
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.3+ | UTF-8 (no BOM) | Idempotent
-- APPLY ORDER:   FIRST step of docs/research/sql_drafts/ (BEFORE Sprint 6–9)
-- SAFETY:        Non-destructive! ZERO TRUNCATE, ZERO unconditional DROP TABLE,
--                ZERO DELETE on live economy/player tables (only guarded
--                intrinsic 8x dedup with backup `intrinsic_backup_20261225`),
--                ZERO active `item_option_template` > 255 (wire-safe!).
-- PREREQUISITES:
--   1. Full backup BEFORE running:
--      `mysqldump --single-transaction --routines --triggers nro > backup_pre_phase0.sql`
--   2. Repair `sql/nro_dev_latest.sql` dump corruption FIRST if importing from
--      scratch (see Section 5 Manual Dump-Repair Checklist below).
--   3. Re-apply `scripts/sprint5_expansion_all.sql` (Sections 3–5) to restore
--      26 blank Sprint 5 `item_template` rows (1990, 1991, 1993, 1930–1932, 1940–1959).
-- SOURCES (Disk-Verified):
--   - docs/research/19_FULL_DB_MAP_SHOP_SKILL_DATA_AUDIT.md
--   - docs/research/12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md
--   - docs/research/15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md
--   - ver-architect #191 + sql/nro_dev_latest.sql direct inspection
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: ECONOMY ARBITRAGE FIXES (`item_shop`)
-- Verified against sql/nro_dev_latest.sql & src/shop/ShopService.java:1094-1102
-- Sell-back formula for non-457 items: `Math.max(1, item_template.gold / 4) * qty`
--
-- [1A] LIVE ARBITRAGE (P0): `item_shop.id = 515` (`BUNMA_FUTURE`, `tab_id = 20`)
--      Item 379 ('Máy dò Capsule kì bí'):
--        - Currently: type_sell = 0 (gold), cost = 5,000,000
--        - item_template.gold = 100,000,000 -> sells back for 25,000,000!
--        - Exploit: +20,000,000 gold per click (+400% ROI infinite gold loop).
--      Fix: Raise `cost` to 25,000,000 (break-even floor, matches doc 19 §5).
--        - Guarded with `cost < 25000000` so re-running is idempotent and never
--          lowers a higher admin-configured price (e.g., 30M or 50M).
--        - Alternative (if gold purchase should be disabled entirely because
--          `BULMA_TL` tab_id=33 id=650 already sells item 379 for 100 gems):
--          UPDATE `item_shop` SET `is_sell` = 0 WHERE `id` = 515 AND `temp_id` = 379;
-- ============================================================================
UPDATE `item_shop`
SET `cost` = 25000000
WHERE `id` = 515
  AND `tab_id` = 20
  AND `temp_id` = 379
  AND `type_sell` = 0
  AND `cost` < 25000000;

-- [1B] DORMANT ORPHAN ARBITRAGE (P1): 5 rows in missing `tab_id` 24 & 26
--      Verified: `tab_shop` (58 rows) contains NEITHER tab_id=24 NOR tab_id=26.
--      All 5 rows currently have `is_sell = 1` and `type_sell = 0` (gold):
--        - id=537 (tab 24, temp 559 'Áo Thần Xayda'):   cost=555 -> sell 50,000,000
--        - id=570 (tab 26, temp 555 'Áo Thần Linh'):    cost=100 -> sell 50,000,000
--        - id=571 (tab 26, temp 556 'Quần Thần Linh'):  cost=100 -> sell 62,500,000
--        - id=573 (tab 26, temp 563 'Giầy Thần Linh'):  cost=100 -> sell 42,500,000
--        - id=574 (tab 26, temp 561 'Nhẫn Thần Linh'):  cost=100 -> sell 125,000,000
--      Fix: Safely disable (`is_sell = 0`) without deleting rows, preserving
--      audit history and preventing accidental reactivation if tabs 24/26 return.
--      Note: Remaining 21 orphan rows in tab_id 24/26 (incl. id=572 'Găng Hủy Diệt'
--      whose item_template.gold = 0) are non-arbitrage; review separately before cleanup.
-- ============================================================================
UPDATE `item_shop`
SET `is_sell` = 0
WHERE `type_sell` = 0
  AND `is_sell` = 1
  AND (
    (`id` = 537 AND `tab_id` = 24 AND `temp_id` = 559) OR
    (`id` = 570 AND `tab_id` = 26 AND `temp_id` = 555) OR
    (`id` = 571 AND `tab_id` = 26 AND `temp_id` = 556) OR
    (`id` = 573 AND `tab_id` = 26 AND `temp_id` = 563) OR
    (`id` = 574 AND `tab_id` = 26 AND `temp_id` = 561)
  );

-- ============================================================================
-- SECTION 2: GUARDED `intrinsic` 8x DEDUPLICATION + PRIMARY KEY (`15_` BAL-02)
-- Verified against sql/nro_dev_latest.sql:
--   - Current state: 208 rows = 26 IDENTICAL rows (id 0..25) x 8, NO PRIMARY KEY.
--   - Impact: `IntrinsicService.java:102,119` leaves 7 copies of id=0 in the roll
--     pool (8.05% wasted roll = 'Chưa kích hoạt nội tại').
-- Safety:
--   - Creates one-time backup `intrinsic_backup_20261225` BEFORE any modification.
--   - Uses TEMPORARY table `_tmp_intrinsic_dedup` + `GROUP BY id` -> 26 rows.
--   - Adds `PRIMARY KEY (id)` only if missing via `INFORMATION_SCHEMA.STATISTICS`.
--   - 100% idempotent with `draft_sprint9_perf_newbie_monetize.sql` §3: if Phase 0
--     already deduped `intrinsic` (26 rows, PK present), Sprint 9 §3 safely skips!
-- ============================================================================
DELIMITER $$
DROP PROCEDURE IF EXISTS `_nro_phase0_dedup_intrinsic`$$
CREATE PROCEDURE `_nro_phase0_dedup_intrinsic`()
BEGIN
    DECLARE v_table_exists INT DEFAULT 0;
    DECLARE v_backup_exists INT DEFAULT 0;
    DECLARE v_total INT DEFAULT 0;
    DECLARE v_distinct INT DEFAULT 0;
    DECLARE v_pk_exists INT DEFAULT 0;

    SELECT COUNT(*) INTO v_table_exists
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'intrinsic';

    IF v_table_exists > 0 THEN
        SELECT COUNT(*), COUNT(DISTINCT `id`) INTO v_total, v_distinct
        FROM `intrinsic`;

        IF v_total > v_distinct THEN
            SELECT COUNT(*) INTO v_backup_exists
            FROM information_schema.TABLES
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'intrinsic_backup_20261225';

            IF v_backup_exists = 0 THEN
                CREATE TABLE `intrinsic_backup_20261225` LIKE `intrinsic`;
                INSERT INTO `intrinsic_backup_20261225` SELECT * FROM `intrinsic`;
            END IF;

            CREATE TEMPORARY TABLE `_tmp_intrinsic_dedup` LIKE `intrinsic`;
            INSERT INTO `_tmp_intrinsic_dedup`
                (`id`, `NAME`, `param_from_1`, `param_to_1`, `param_from_2`, `param_to_2`, `icon`, `gender`)
            SELECT
                `id`,
                MIN(`NAME`),
                MIN(`param_from_1`),
                MAX(`param_to_1`),
                MIN(`param_from_2`),
                MAX(`param_to_2`),
                MIN(`icon`),
                MIN(`gender`)
            FROM `intrinsic`
            GROUP BY `id`
            ORDER BY `id`;

            SET @old_safe_updates = @@SQL_SAFE_UPDATES;
            SET SQL_SAFE_UPDATES = 0;
            DELETE FROM `intrinsic`;
            INSERT INTO `intrinsic`
                (`id`, `NAME`, `param_from_1`, `param_to_1`, `param_from_2`, `param_to_2`, `icon`, `gender`)
            SELECT
                `id`, `NAME`, `param_from_1`, `param_to_1`, `param_from_2`, `param_to_2`, `icon`, `gender`
            FROM `_tmp_intrinsic_dedup`
            ORDER BY `id`;
            SET SQL_SAFE_UPDATES = @old_safe_updates;

            DROP TEMPORARY TABLE IF EXISTS `_tmp_intrinsic_dedup`;
        END IF;

        SELECT COUNT(*) INTO v_pk_exists
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'intrinsic'
          AND INDEX_NAME = 'PRIMARY';

        IF v_pk_exists = 0 THEN
            ALTER TABLE `intrinsic` ADD PRIMARY KEY (`id`);
        END IF;
    END IF;
END$$
DELIMITER ;

CALL `_nro_phase0_dedup_intrinsic`();
DROP PROCEDURE IF EXISTS `_nro_phase0_dedup_intrinsic`;

-- ============================================================================
-- SECTION 3: `task_sub_template` HOTFIXES (`12_` §1.3)
-- Exact column names verified in sql/nro_dev_latest.sql:1391-1401:
--   (`task_main_id`, `NAME`, `max_count`, `notify`, `npc_id`, `map`, `ducvupro` PK)
--
-- [3A] NV 35 (`ducvupro = 164`, `task_main_id = 35`, 'Tiêu diệt Dark King Fu'):
--      DB currently has `map = 162` (Rừng nguyên thủy), but `BossesData.java:3063`
--      spawns `DARK_KING_FU` at `map = 163` (Làng Plant nguyên thủy).
--      Note: Also idempotent with `draft_sprint9_perf_newbie_monetize.sql`.
-- [3B] NV 27 (`ducvupro = 111`, `task_main_id = 27`, 'Nâng sức đánh gốc lên 10K'):
--      `NAME` and `TaskService.java:440` (`dameg < 10000`) use 10K, but `notify`
--      still says 'Nâng sức đánh gốc lên 35K'.
-- ============================================================================
UPDATE `task_sub_template`
SET `map` = 163
WHERE `ducvupro` = 164
  AND `task_main_id` = 35
  AND `map` = 162;

UPDATE `task_sub_template`
SET `notify` = 'Nâng sức đánh gốc lên 10K'
WHERE `ducvupro` = 111
  AND `task_main_id` = 27
  AND `notify` = 'Nâng sức đánh gốc lên 35K';

-- ============================================================================
-- SECTION 4: NON-DESTRUCTIVE `web_event_state` 5-FLAG BACKFILL (#117)
-- Verified: sql/nro_dev_latest.sql:1436 row id=1 lacks all 5 Sprint 5 flags.
-- Uses `JSON_MERGE_PATCH(defaults, existing)` so existing live admin toggles
-- are NEVER overwritten! Values match `draft_sprint6_tower_battlepass.sql` §1:
--   - FEATURE_NEW_MAPS_193_200 = true
--   - FEATURE_MAP_197_OXY      = true
--   - FEATURE_MAPS_195_196     = true
--   - FEATURE_BT4              = false (enable after S5 items + HOP_THE_PORATA4=11)
--   - FEATURE_DAI_THIEN_SU     = false (enable after S5 items + code audit)
-- ============================================================================
INSERT INTO `web_event_state` (`id`, `events_json`, `source`, `updated_at`)
VALUES (
  1,
  JSON_OBJECT(
    'FEATURE_NEW_MAPS_193_200', true,
    'FEATURE_MAP_197_OXY', true,
    'FEATURE_MAPS_195_196', true,
    'FEATURE_BT4', false,
    'FEATURE_DAI_THIEN_SU', false
  ),
  'draft_phase0_seed',
  NOW()
)
ON DUPLICATE KEY UPDATE
  `events_json` = JSON_MERGE_PATCH(
    JSON_OBJECT(
      'FEATURE_NEW_MAPS_193_200', true,
      'FEATURE_MAP_197_OXY', true,
      'FEATURE_MAPS_195_196', true,
      'FEATURE_BT4', false,
      'FEATURE_DAI_THIEN_SU', false
    ),
    `events_json`
  ),
  `source` = 'draft_phase0_backfill',
  `updated_at` = NOW();

-- ============================================================================
-- SECTION 5: MANUAL DUMP-REPAIR CHECKLIST (DO NOT RUN BLINDLY — SOURCE FIXES)
-- These items require editing `sql/nro_dev_latest.sql` (versioned dump) or
-- executing an existing script BEFORE applying Sprints 6–9.
-- ============================================================================
-- [ ] CHECKLIST 1 — `sql/nro_dev_latest.sql` LINE 607 (`item_shop_option` P0)
--     Problem : Line 607 has 1,431 tuples; the last 11 tuples omit column `id`
--               (3 columns instead of 4), causing `ERROR 1136: Column count
--               doesn't match value count` on re-import!
--     Verified: Previous valid tuple is `(1741,997,93,30)` and `item_shop`
--               ids `1008, 1009, 1010` all EXIST (max item_shop.id = 1010).
--               Table `AUTO_INCREMENT = 1801`, so IDs 1742..1752 are free.
--     Manual fix on line 607 — replace the trailing 11 3-col tuples:
--       BEFORE: (1008,50,10),(1008,77,10),(1008,103,10),
--               (1009,50,12),(1009,77,12),(1009,103,12),(1009,94,4),
--               (1010,50,10),(1010,77,10),(1010,103,10),(1010,108,5);
--       AFTER : (1742,1008,50,10),(1743,1008,77,10),(1744,1008,103,10),
--               (1745,1009,50,12),(1746,1009,77,12),(1747,1009,103,12),(1748,1009,94,4),
--               (1749,1010,50,10),(1750,1010,77,10),(1751,1010,103,10),(1752,1010,108,5);
--
-- [ ] CHECKLIST 2 — `sql/nro_dev_latest.sql` LINE 1075 (`posts` #109 / #124 P0)
--     Problem : Row `posts #124` (`[CẬP NHẬT SPRINT 5]...`) was spliced directly
--               INSIDE the unterminated `noidung` string of `posts #109`
--               (`[SỰ KIỆN NOEL]...`), right after:
--                 `*(yêu cầu đệ đã có chiêu 3,(124,'[CẬP NHẬT SPRINT 5]...`
--               This creates 16 unescaped single quotes (expected 8) -> `ERROR 1064`.
--     Manual fix on line 1075:
--       1. Extract tuple `(124,'[CẬP NHẬT SPRINT 5]...',...,0,0,0)` immediately
--          before `(125,'[CẬP NHẬT SKH]...')` — verify against canonical text
--          in `scripts/sprint5_expansion_all.sql` line 81 (Section 7).
--       2. Close `posts #109` cleanly with its missing closing tail (restore
--          from `sql/database team2026.sql` or backup dump) including closing `'`,
--          `username`, `created_at`, `theloai`, `ghimbai`, `image`, `trangthai`,
--          `tinhtrang`, `like` fields, followed by `),` before `(124,...)`.
--       3. Re-import into a scratch DB (or run a Python SQL quote/tuple parser)
--          to confirm exact column count (11 cols) for posts #109, #124, #125.
--
-- [ ] CHECKLIST 3 — `scripts/sprint5_expansion_all.sql` §3–§5 RE-APPLY
--     Problem : All 26 Sprint 5 `item_template` rows are currently BLANK
--               (`TYPE=75, NAME='', icon_id=0`) in `sql/nro_dev_latest.sql`:
--                 - 1990, 1991, 1993 (3 rows: S5 CT/Bình Oxy Ma Giới; live VPS 1896–1904 untouched)
--                 - 1930–1932 (3 rows: Bông Tai Porata cấp 4 / BT4)
--                 - 1940–1959 (20 rows: Set Đại Thiên Sứ / ĐTS)
--     Manual action:
--       1. Execute `scripts/sprint5_expansion_all.sql` Sections 3–5 (lines 22–65)
--          to restore the 26 items, Chi Chi shop entry (`tab_id=58`), and maps 195/196.
--          (Skip re-inserting #124 if already restored in Checklist 2.)
--       2. Copy `data/map/tile_map_data/{193,195,196}` into `New/data/map/tile_map_data/`.
--       3. Confirm `item_template` 1990, 1991, 1993, 1930–1932, 1940–1959 now have non-empty `NAME`.
--
-- [ ] CHECKLIST 4 — COMPANION NON-SQL P0 HOTFIXES (REQUIRED BEFORE GO-LIVE)
--     - `ShopService.java`: line 519 (`ruby < ruby`), line 987 (`case 77` deduct gem),
--       line 486 (`SANTA_HEAD` whitelist), `sellItem()` `(long)` overflow cast.
--     - `Service.java:1531`: remove free 100% MP refill in `releaseCooldownSkill`.
--     - `NPoint.java:1480-1486,1587`: fix `MASENKO` double-dip `percentXDame`.
--     - `TaskService.java:1264`: remove hardcoded IP `36.50.135.149` `System.exit(1)`.
--     - `Maintenance.java:32-37`: fix `time` vs `timeInSeconds` instant shutdown bug.
--     - `Mob.java:190` / `Player.java:477`: remove sync DB write & executor leak.
--     - `Bot.java:64-73`: fix unreachable branch & missing map 95 target.
--     - `web/includes/rankings.php:66-109`: add SQL `LIMIT` to stop full-table OOM.
--     - Wire ceiling (`#182/#191`): DO NOT create `item_option_template > 255`
--       until all 18 `writeByte(optionTemplate.id)` call sites migrate to `writeShort`.
--
-- ============================================================================
-- POST-APPLY VERIFICATION QUERIES (READ-ONLY)
--   SELECT id, tab_id, temp_id, is_sell, type_sell, cost FROM item_shop
--     WHERE id IN (515, 537, 570, 571, 573, 574) ORDER BY id;
--   SELECT COUNT(*) AS total_rows, COUNT(DISTINCT id) AS distinct_ids FROM intrinsic;
--     -- Expected: 26, 26 (and `intrinsic_backup_20261225` = 208 rows)
--   SHOW KEYS FROM intrinsic WHERE Key_name = 'PRIMARY';
--   SELECT ducvupro, task_main_id, NAME, notify, map FROM task_sub_template
--     WHERE ducvupro IN (111, 164) ORDER BY ducvupro;
--     -- Expected: 111 notify='...10K', 164 map=163
--   SELECT id, JSON_EXTRACT(events_json,
--     '$.FEATURE_NEW_MAPS_193_200', '$.FEATURE_MAP_197_OXY',
--     '$.FEATURE_MAPS_195_196', '$.FEATURE_BT4', '$.FEATURE_DAI_THIEN_SU')
--     FROM web_event_state WHERE id = 1;
--
-- ROLLBACK NOTES (EMERGENCY ONLY):
--   - item_shop 515: revert `cost = 5000000` (NOT recommended — reopens arbitrage!).
--   - orphan tabs  : revert `is_sell = 1` (NOT recommended — dormant arbitrage!).
--   - intrinsic    : restore from `intrinsic_backup_20261225` if ever required.
--   - task_sub     : `ducvupro=164 map=162`, `ducvupro=111 notify='Nâng sức đánh gốc lên 35K'`.
--   - web_event_state: remove keys via `JSON_REMOVE(events_json, '$.FEATURE_...')` if needed.
-- ============================================================================
