-- ============================================================================
-- SPRINT AUDIT DB HYGIENE PATCH (2026-12-26)
-- ============================================================================
-- PURPOSE:       Safe, 100% idempotent hygiene patch for live & fresh DBs:
--                  1. Create `player_aura_prefs` matching PlayerAuraPrefsDAO
--                  2. Add missing hot-query indexes (guarded against duplicates
--                     vs dump keys AND sprint9_perf_newbie_monetize.sql)
--                  3. Opt-in (COMMENTED) utf8mb4 conversion for 5 legacy tables
--                  4. Opt-in (COMMENTED) backup + cleanup for 26 orphan item_shop rows
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.6+ | UTF-8 (no BOM) | LF line endings
-- SAFETY:        Non-destructive when run as-is. ZERO DELETE, ZERO TRUNCATE,
--                ZERO DROP TABLE on live data. Always backup before maintenance!
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: `player_aura_prefs` & `post_likes` TABLES
-- `player_aura_prefs`: exact match to PlayerAuraPrefsDAO.java (override IDs 285-294 / 295-304 / 305-314).
-- `post_likes`: exact match to web/includes/forum_service.php (atomic per-user forum like toggle).
-- ============================================================================
CREATE TABLE IF NOT EXISTS `player_aura_prefs` (
  `player_id` BIGINT PRIMARY KEY,
  `override_aura_id` INT NOT NULL DEFAULT -1,
  `override_ring_id` INT NOT NULL DEFAULT -1,
  `override_front_id` INT NOT NULL DEFAULT -1,
  `hide_aura` TINYINT(1) NOT NULL DEFAULT 0,
  `dynamic_combat` TINYINT(1) NOT NULL DEFAULT 0,
  `pet_aura_sync` TINYINT(1) NOT NULL DEFAULT 0,
  `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `post_likes` (
  `post_id` INT NOT NULL,
  `user_id` INT NOT NULL,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`post_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 2: GUARDED HOT-QUERY INDEXES (MYSQL 8.0+ & MARIADB 10.6+ SAFE)
-- Checks BOTH index name AND leading column (SEQ_IN_INDEX = 1) in
-- INFORMATION_SCHEMA.STATISTICS so no duplicate/redundant index is created:
--   - Skips if table or leading column is missing
--   - Skips if index name already exists
--   - Skips if ANY index (PRIMARY, UNIQUE, or KEY) already leads on `p_lead_col`
-- Reuses `sprint9_perf_newbie_monetize.sql` index names where overlapping so
-- running this script before OR after Sprint 9 produces zero duplicates.
-- ============================================================================
DELIMITER $$
DROP PROCEDURE IF EXISTS `_nro_hygiene_add_index`$$
CREATE PROCEDURE `_nro_hygiene_add_index`(
    IN p_table    VARCHAR(64),
    IN p_index    VARCHAR(64),
    IN p_lead_col VARCHAR(64),
    IN p_cols     VARCHAR(512)
)
BEGIN
    DECLARE v_table_exists INT DEFAULT 0;
    DECLARE v_col_exists   INT DEFAULT 0;
    DECLARE v_name_exists  INT DEFAULT 0;
    DECLARE v_lead_exists  INT DEFAULT 0;

    SELECT COUNT(*) INTO v_table_exists
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table;

    IF v_table_exists > 0 THEN
        SELECT COUNT(*) INTO v_col_exists
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = p_table
          AND COLUMN_NAME = p_lead_col;

        IF v_col_exists > 0 THEN
            SELECT COUNT(*) INTO v_name_exists
            FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = p_table
              AND INDEX_NAME = p_index;

            SELECT COUNT(*) INTO v_lead_exists
            FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = p_table
              AND SEQ_IN_INDEX = 1
              AND COLUMN_NAME = p_lead_col;

            IF v_name_exists = 0 AND v_lead_exists = 0 THEN
                SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD INDEX `', p_index, '` (', p_cols, ')');
                PREPARE stmt FROM @ddl;
                EXECUTE stmt;
                DEALLOCATE PREPARE stmt;
            END IF;
        END IF;
    END IF;
END$$
DELIMITER ;

-- Already covered by dump keys on baseline (kept here for minimal/custom schemas):
CALL `_nro_hygiene_add_index`('player', 'idx_player_account_id', 'account_id', '`account_id`');
CALL `_nro_hygiene_add_index`('posts',  'idx_posts_id',          'id',         '`id`');

-- Covered by sprint9_perf_newbie_monetize.sql (exact same names & column lists):
CALL `_nro_hygiene_add_index`('player',              'idx_player_name',         'name',      '`name`');
CALL `_nro_hygiene_add_index`('posts',               'idx_posts_list',          'trangthai', '`trangthai`, `ghimbai`, `id`');
CALL `_nro_hygiene_add_index`('history_transaction', 'idx_hist_tran_time',      'time_tran', '`time_tran`');
CALL `_nro_hygiene_add_index`('super_rank',          'idx_super_rank_rank_win', 'rank',      '`rank`, `win`');

-- Missing from BOTH baseline dump AND sprint9_perf_newbie_monetize.sql:
CALL `_nro_hygiene_add_index`('shop_ky_gui', 'idx_kygui_player_id',  'player_id', '`player_id`');
CALL `_nro_hygiene_add_index`('shop_ky_gui', 'idx_kygui_tab',        'tab',       '`tab`');
CALL `_nro_hygiene_add_index`('account',     'idx_account_is_admin', 'is_admin',  '`is_admin`');

DROP PROCEDURE IF EXISTS `_nro_hygiene_add_index`;

-- ============================================================================
-- SECTION 3: OPT-IN MAINTENANCE — CONVERT 5 LEGACY-CHARSET TABLES TO utf8mb4
-- ============================================================================
-- WARNING: `CONVERT TO CHARACTER SET` rebuilds each table and briefly takes
--          metadata/write locks. Run ONLY during a scheduled maintenance window
--          AFTER taking a full mysqldump backup!
-- Affected tables in baseline `sql/nro_dev_latest.sql`:
--   - `data_badges`          (table latin1, NAME 3-byte UTF-8 — Vietnamese aura text)
--   - `giftcode`             (table latin1)
--   - `notify`               (table latin1, name/text 3-byte UTF-8)
--   - `task_badges_template` (table latin1, NAME 3-byte UTF-8)
--   - `shop_ky_gui`          (table 3-byte UTF-8)
--
-- Backup first (PowerShell/cmd):
--   cmd /c "mysqldump --single-transaction --routines --triggers -u root -p nro data_badges giftcode notify task_badges_template shop_ky_gui > backup_5_charset_tables.sql"
--
-- Inspect current charsets before running:
--   SELECT TABLE_NAME, TABLE_COLLATION
--   FROM information_schema.TABLES
--   WHERE TABLE_SCHEMA = DATABASE()
--     AND TABLE_NAME IN ('data_badges','giftcode','notify','task_badges_template','shop_ky_gui');
--
-- UNCOMMENT ONLY DURING MAINTENANCE WINDOW:
-- ALTER TABLE `data_badges`          CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- ALTER TABLE `giftcode`             CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- ALTER TABLE `notify`               CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- ALTER TABLE `task_badges_template` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- ALTER TABLE `shop_ky_gui`          CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--
-- Verify Vietnamese rows after conversion:
--   SELECT id, NAME FROM `data_badges` WHERE id >= 35 ORDER BY id;
--   SELECT id, name FROM `notify` ORDER BY id;
--   SELECT id, NAME FROM `task_badges_template` ORDER BY id;
-- ============================================================================

-- ============================================================================
-- SECTION 4: OPT-IN CLEANUP — 26 ORPHAN `item_shop` ROWS (tab_id IN (24, 26))
-- ============================================================================
-- Baseline audit (#329) found 26 `item_shop` rows whose `tab_id` (24 or 26)
-- does NOT exist in `tab_shop` (58 rows, max id = 63):
--   - `tab_id = 24` (21 rows): id 537..545, 555..566 (incl. id=537 Áo Thần Xayda)
--   - `tab_id = 26` (5 rows):  id 570..574 (incl. id=572 Găng Hủy Diệt cost=100 anomaly)
-- Note: `scripts/phase0_db_repair.sql` disables `is_sell = 0` on the 5 arbitrage
--       rows (537, 570, 571, 573, 574) without deleting history. Only uncomment
--       the DELETE below if you explicitly want those 26 orphan rows purged.
--
-- Step 1 — EXACT BACKUP SELECT (inspect before deleting):
--   SELECT s.*, t.`NAME` AS template_name, t.`gold` AS template_gold
--   FROM `item_shop` s
--   LEFT JOIN `item_template` t ON t.`id` = s.`temp_id`
--   WHERE s.`tab_id` IN (24, 26)
--     AND s.`tab_id` NOT IN (SELECT `id` FROM `tab_shop`)
--   ORDER BY s.`tab_id`, s.`id`;
--
-- Step 2 — Save snapshot table (recommended before DELETE):
--   CREATE TABLE IF NOT EXISTS `item_shop_orphan_backup_20261226` AS
--   SELECT *
--   FROM `item_shop`
--   WHERE `tab_id` IN (24, 26)
--     AND `tab_id` NOT IN (SELECT `id` FROM `tab_shop`);
--
-- Step 3 — UNCOMMENT ONLY AFTER BACKUP & REVIEW:
--   DELETE FROM `item_shop`
--   WHERE `tab_id` IN (24, 26)
--     AND `tab_id` NOT IN (SELECT `id` FROM `tab_shop`);
--
-- Step 4 — Verify 0 orphans remain:
--   SELECT `tab_id`, COUNT(*) AS orphan_rows
--   FROM `item_shop`
--   WHERE `tab_id` NOT IN (SELECT `id` FROM `tab_shop`)
--   GROUP BY `tab_id`;
-- ============================================================================
