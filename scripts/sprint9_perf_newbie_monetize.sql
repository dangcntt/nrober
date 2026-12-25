-- ============================================================================
-- SPRINT 9 MIGRATION — PERF INDEXES (24), INTRINSIC DEDUP, NEWBIE 7D,
--                             MENTOR SYSTEM, MAIN TASK 36-45, & MONETIZE (16_)
-- ============================================================================
-- STATUS:        PROMOTED (REVIEWED; BACKUP DB BEFORE APPLYING; ALL FLAGS FALSE)
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.3+ | UTF-8 (no BOM) | Idempotent
-- PREREQUISITES:
--   1. Full mysqldump backup BEFORE applying on staging or production.
--   2. `scripts/sprint5_expansion_all.sql` (items 1990, 1991, 1993, 1930-1932, 1940-1959)
--      and `draft_sprint6_tower_battlepass.sql` (`web_event_state`, `player_reward_inbox`,
--      items 1905-1920, 1994-1997) applied first.
--   3. `draft_sprint7b_event_engine_v2.sql` recommended before turning on
--      `FEATURE_NEWBIE_7DAY` / `FEATURE_MENTOR_SYSTEM` (rewards reference item 1977).
--   4. Phase 0 hotfixes complete (GiftCodeService.java:71-73, PlayerDAO.java:40,
--      OngGohan.java:58-102, TaskService.java:321,904,1264,1545-1597, NPoint.java:1665,
--      Service.java:1531 MP refill, and SEC-04 `subvnd` atomic guard).
--   5. EventManager.java:358,398 clamp MUST stay at `35` until Task 36-45 Java hooks
--      (`checkDoneTaskGoToMap`, `hookTowerFloor`, `hookEquipTHDSetCount`) are merged!
-- SOURCES:
--   - `11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md` (24 guarded indexes + W2 notes)
--   - `12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md` (Newbie 7D, Mentor, Task 36-45)
--   - `15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md` (intrinsic 8x dedup + PK)
--   - `16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md` (VIP, GiftCode, Wallet Ledger)
-- ID ALLOCATION (ZERO COLLISION VS BASELINE + S5 + SPRINTS 6/7/7B/8):
--   - item_template:        1980-1989 (empty type=75 placeholders in dump)
--                           icons 14457-14466 verified in New/data/icon/x1 & x4!
--   - data_badges:          35-40 (EXPLICIT PK! AUTO_INCREMENT=223; utf8mb3-safe)
--   - data_badges.idEffect: 250-251 (12_), 201/202/204/205 (16_) — DataEffect+x1+x4
--   - task_main_template:   36 (replaces sentinel) + 37..45 + 46 (new sentinel)
--   - task_sub_template:    ducvupro 166..218 (53 contiguous rows; 164 hotfix map=163)
--   - posts:                130 (trangthai=1 HIDDEN DRAFT per events_live.php:687-692;
--                           consolidates doc 16_ post #141 into #130 to avoid gaps)
--   - new tables (20):      newbie_7day_rewards, newbie_7day_progress,
--                           mentor_relations, mentor_weekly_log,
--                           wallet_ledger, payment_webhook_events, chargeback_cases,
--                           vip_milestone_config, vip_milestone_claims,
--                           giftcode_campaigns, giftcode_redemptions,
--                           economy_daily_snapshot, player_retention_daily,
--                           cohort_retention_summary, boss_activity_hourly,
--                           feature_usage_daily, bi_alert_rules, bi_alert_history,
--                           crafting_pity_state, crafting_receipt_log
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: `web_event_state` DRAFT FLAGS (NON-DESTRUCTIVE JSON_MERGE_PATCH)
-- All new Sprint 9 feature flags default to FALSE for safe staged rollout.
-- ============================================================================
UPDATE `web_event_state`
SET
  `events_json` = JSON_MERGE_PATCH(
    JSON_OBJECT(
      'FEATURE_NEWBIE_7DAY', false,
      'FEATURE_MENTOR_SYSTEM', false,
      'FEATURE_VIP_MILESTONES', false,
      'FEATURE_GIFTCODE_CAMPAIGN', false,
      'FEATURE_CRAFTING_2_0', false,
      'FEATURE_TELEMETRY_BI', false
    ),
    `events_json`
  ),
  `source` = 'sprint9_backfill',
  `updated_at` = NOW()
WHERE `id` = 1;

-- ============================================================================
-- SECTION 2: 24 PERFORMANCE INDEXES (`INFORMATION_SCHEMA`-GUARDED, ZERO DUPES)
-- Source: `11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md` Section 3.4
-- Compatible with BOTH MySQL 8.0+ AND MariaDB 10.3+ (no MariaDB-only IF NOT EXISTS).
-- ============================================================================
DELIMITER $$
DROP PROCEDURE IF EXISTS `_nro_add_index_if_missing`$$
CREATE PROCEDURE `_nro_add_index_if_missing`(
    IN p_table VARCHAR(64),
    IN p_index VARCHAR(64),
    IN p_cols  VARCHAR(512)
)
BEGIN
    DECLARE v_table_exists INT DEFAULT 0;
    DECLARE v_index_exists INT DEFAULT 0;

    SELECT COUNT(*) INTO v_table_exists
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table;

    IF v_table_exists > 0 THEN
        SELECT COUNT(*) INTO v_index_exists
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = p_table AND INDEX_NAME = p_index;

        IF v_index_exists = 0 THEN
            SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD INDEX `', p_index, '` (', p_cols, ')');
            PREPARE stmt FROM @ddl;
            EXECUTE stmt;
            DEALLOCATE PREPARE stmt;
        END IF;
    END IF;
END$$
DELIMITER ;

-- [1..8] player (hot table — ranking & lookup)
CALL `_nro_add_index_if_missing`('player', 'idx_player_name',         '`name`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_clan',         '`clan_id`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_gender_id',    '`gender`, `id`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_maydam',   '`point_maydam`, `total_damage_maydam`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_sukien',   '`point_sukien`, `point_sukien1`, `point_sukien2`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_sukien1',  '`point_sukien1`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_sukien2',  '`point_sukien2`');
CALL `_nro_add_index_if_missing`('player', 'idx_player_top_whis',     '`thachdauwhis`');

-- [9..10] super_rank (check duplicates before promoting player_id to UNIQUE!)
-- SELECT player_id, COUNT(*) c FROM super_rank GROUP BY player_id HAVING c > 1;
CALL `_nro_add_index_if_missing`('super_rank', 'idx_super_rank_player',   '`player_id`');
CALL `_nro_add_index_if_missing`('super_rank', 'idx_super_rank_rank_win', '`rank`, `win`');

-- [11..13] account
CALL `_nro_add_index_if_missing`('account', 'idx_account_top_nap',    '`ban`, `tongnap`, `vnd`, `thoi_vang`');
CALL `_nro_add_index_if_missing`('account', 'idx_account_active_ban', '`active`, `ban`');
CALL `_nro_add_index_if_missing`('account', 'idx_account_ip',         '`ip_address`');

-- [14] clan
CALL `_nro_add_index_if_missing`('clan', 'idx_clan_ranking', '`power_point`, `LEVEL`, `clan_point`');

-- [15] history_transaction
CALL `_nro_add_index_if_missing`('history_transaction', 'idx_hist_tran_time', '`time_tran`');

-- [16] shop_ky_gui
CALL `_nro_add_index_if_missing`('shop_ky_gui', 'idx_kygui_buy_tab_id', '`isBuy`, `tab`, `id`');

-- [17..19] forum (posts + comments)
CALL `_nro_add_index_if_missing`('posts',    'idx_posts_list',         '`trangthai`, `ghimbai`, `id`');
CALL `_nro_add_index_if_missing`('posts',    'idx_posts_cat_status',   '`trangthai`, `theloai`, `ghimbai`, `id`');
CALL `_nro_add_index_if_missing`('comments', 'idx_comments_post_time', '`post_id`, `created_at`, `id`');

-- [20..21] napthe
CALL `_nro_add_index_if_missing`('napthe', 'idx_napthe_status_id', '`status`, `id`');
CALL `_nro_add_index_if_missing`('napthe', 'idx_napthe_user_id',   '`user_nap`, `id`');

-- [22] boss_endgame_logs (rare_drop VARCHAR(160) utf8mb4 = max 640B < 3072B limit)
CALL `_nro_add_index_if_missing`('boss_endgame_logs', 'idx_boss_rare_id', '`rare_drop`, `id`');

-- [23] item_shop
CALL `_nro_add_index_if_missing`('item_shop', 'idx_item_shop_tab_sell_time', '`tab_id`, `is_sell`, `create_time`');

-- [24] phongchat
CALL `_nro_add_index_if_missing`('phongchat', 'idx_phongchat_time', '`ngaytao`, `id`');

DROP PROCEDURE IF EXISTS `_nro_add_index_if_missing`;

-- OPTIONAL WAVE W2 FOLLOW-UPS (test on staging first — kept commented intentionally):
-- 1) `player.power_cached` / `tiem_nang_cached` to fix OOM in web/includes/rankings.php:66-109
-- 2) CONVERT TO utf8mb4 for: shop_ky_gui, data_badges, giftcode, notify, task_badges_template
--    and player.{notify, baovetaikhoan}
-- 3) Add PRIMARY KEY on `part`, `radar` (verify zero duplicate ids first!), `adminpanel`, `settings`.

-- ============================================================================
-- SECTION 3: IDEMPOTENT `intrinsic` 8x DUPLICATE CLEANUP + PRIMARY KEY (`15_`)
-- Verified against sql/nro_dev_latest.sql: 208 rows = 26 EXACT rows (id 0..25) x 8.
-- Safe backup created once (`intrinsic_backup_20261225`); NO TRUNCATE/persistent DROP!
-- ============================================================================
DELIMITER $$
DROP PROCEDURE IF EXISTS `_nro_dedup_intrinsic_and_add_pk`$$
CREATE PROCEDURE `_nro_dedup_intrinsic_and_add_pk`()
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
            INSERT INTO `_tmp_intrinsic_dedup` (`id`, `NAME`, `param_from_1`, `param_to_1`, `param_from_2`, `param_to_2`, `icon`, `gender`)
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
            INSERT INTO `intrinsic` (`id`, `NAME`, `param_from_1`, `param_to_1`, `param_from_2`, `param_to_2`, `icon`, `gender`)
            SELECT `id`, `NAME`, `param_from_1`, `param_to_1`, `param_from_2`, `param_to_2`, `icon`, `gender`
            FROM `_tmp_intrinsic_dedup`
            ORDER BY `id`;
            SET SQL_SAFE_UPDATES = @old_safe_updates;

            DROP TEMPORARY TABLE IF EXISTS `_tmp_intrinsic_dedup`;
        END IF;

        SELECT COUNT(*) INTO v_pk_exists
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'intrinsic' AND INDEX_NAME = 'PRIMARY';

        IF v_pk_exists = 0 THEN
            ALTER TABLE `intrinsic` ADD PRIMARY KEY (`id`);
        END IF;
    END IF;
END$$
DELIMITER ;

CALL `_nro_dedup_intrinsic_and_add_pk`();
DROP PROCEDURE IF EXISTS `_nro_dedup_intrinsic_and_add_pk`;

-- ============================================================================
-- SECTION 4: RESERVED `item_template` 1980-1983 & `data_badges` #35-#36 (`12_`)
-- Existing dump rows 1980-1983 are empty placeholders (TYPE=75, NAME='', icon_id=0).
-- Icons 14457-14460 verified in BOTH New/data/icon/x1 and x4 (0 DB/draft refs).
-- Note: item_template.description is varchar(75); data_badges.NAME is utf8mb3.
-- Effects 250-251 verified in data/effdata + New/data/effdata + effect/x1 & x4.
-- ============================================================================
INSERT INTO `item_template` (`id`,`TYPE`,`gender`,`NAME`,`description`,`level`,`icon_id`,`part`,`is_up_to_up`,`power_require`,`gold`,`gem`,`head`,`body`,`leg`) VALUES
  (1980,27,3,'Rương Tân Thủ Ngày 1','Mở nhận quà khởi đầu ngày 1 (Ngọc, Bùa, Đậu cấp 5 - khóa)',0,14457,-1,1,0,0,0,-1,-1,-1),
  (1981,27,3,'Rương Tốt Nghiệp 15B','Mở nhận Mảnh Hủy Diệt, Vé Tháp, Bùa Đệ Tử (khóa)',0,14458,-1,1,0,0,0,-1,-1,-1),
  (1982,27,3,'Lệnh Bài Ân Sư','Kỷ vật tốt nghiệp đệ tử: quy đổi 100 Điểm Ân Sư (khóa)',0,14459,-1,1,0,0,0,-1,-1,-1),
  (1983,27,3,'Rương Đệ Tử Xuất Sư','Quà tốt nghiệp 15 tỷ SM: Ngọc, Mảnh Hủy Diệt, Bình Oxy',0,14460,-1,1,0,0,0,-1,-1,-1)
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

INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (35, 250, 1981, 'Tân Thủ Kiến Tạo', '[{"param":5,"id":50},{"param":5,"id":77},{"param":5,"id":103},{"param":30,"id":93}]'),
  (36, 251, 1982, 'Ân Sư Vũ Trụ',     '[{"param":8,"id":50},{"param":8,"id":77},{"param":8,"id":103},{"param":30,"id":93}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- ============================================================================
-- SECTION 5: `FEATURE_NEWBIE_7DAY` TABLES & 14 SEED ROWS (`12_` Section 2.4)
-- S2b-aligned: 0 Thoi Vang (457), 7.6M raw gold total, 1,230 gems, 100% opt 30.
-- Anti-alt: max 3 new accounts per ip_hash per 30 days + active-play timer check.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `newbie_7day_rewards` (
  `day_no` TINYINT UNSIGNED NOT NULL COMMENT '1..7',
  `claim_type` ENUM('LOGIN','MILESTONE') NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `min_online_sec` INT UNSIGNED NOT NULL DEFAULT 0,
  `req_task_id` SMALLINT NOT NULL DEFAULT -1 COMMENT '-1 = khong yeu cau',
  `req_power` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `req_extra_key` VARCHAR(40) NOT NULL DEFAULT '' COMMENT 'VD: JOIN_CLAN, SIDE_TASK_1, BOSS_1, REACH_15B',
  `reward_gold` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'S2b cap: khong phat hang chuc trieu vang',
  `reward_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `items_json` TEXT NOT NULL COMMENT 'JSON [{"id":1980,"qty":1,"opts":[[30,0]]},...]',
  `badge_id` INT NOT NULL DEFAULT -1 COMMENT 'VD: 35 (Tan Thu Kien Tao) o D7 MILESTONE',
  `badge_days` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`day_no`, `claim_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `newbie_7day_progress` (
  `account_id` INT NOT NULL,
  `player_id` INT NOT NULL,
  `started_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` DATETIME NOT NULL COMMENT 'started_at + 14 ngay',
  `unlocked_day` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1..7 theo ngay lich co active',
  `active_sec_today` INT UNSIGNED NOT NULL DEFAULT 0,
  `last_active_date` DATE NULL,
  `login_claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..6 = D1..D7 LOGIN',
  `milestone_claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..6 = D1..D7 MILESTONE',
  `ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `reward_blocked` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1 = vuot tran 3 acc/IP/30d',
  `block_reason` VARCHAR(80) NOT NULL DEFAULT '',
  `completed_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`account_id`),
  UNIQUE KEY `uq_n7d_player` (`player_id`),
  KEY `idx_n7d_ip_time` (`ip_hash`, `started_at`),
  KEY `idx_n7d_expires` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `newbie_7day_rewards`
  (`day_no`,`claim_type`,`title`,`min_online_sec`,`req_task_id`,`req_power`,`req_extra_key`,`reward_gold`,`reward_gem`,`items_json`,`badge_id`,`badge_days`)
VALUES
  (1,'LOGIN','Điểm danh Ngày 1',900,3,0,'',0,50,'[{"id":1980,"qty":1,"opts":[[30,0]]},{"id":213,"qty":1,"opts":[[30,0],[93,1]]},{"id":521,"qty":1,"opts":[[30,0],[93,1]]},{"id":63,"qty":10,"opts":[[30,0]]}]',-1,0),
  (1,'MILESTONE','Chạm mốc 40K SM',0,8,40000,'',100000,0,'[{"id":346,"qty":1,"opts":[[30,0],[93,7]]}]',-1,0),
  (2,'LOGIN','Điểm danh Ngày 2',1200,10,0,'',0,80,'[{"id":214,"qty":1,"opts":[[30,0],[93,1]]},{"id":381,"qty":2,"opts":[[30,0]]},{"id":382,"qty":2,"opts":[[30,0]]},{"id":383,"qty":2,"opts":[[30,0]]},{"id":384,"qty":2,"opts":[[30,0]]}]',-1,0),
  (2,'MILESTONE','Gia nhập Bang & 600K SM',0,11,600000,'JOIN_CLAN',500000,0,'[{"id":671,"qty":1,"opts":[[30,0],[93,1]]}]',-1,0),
  (3,'LOGIN','Điểm danh Ngày 3',1500,-1,0,'SIDE_TASK_1',0,100,'[{"id":215,"qty":1,"opts":[[30,0],[93,1]]},{"id":193,"qty":5,"opts":[[30,0]]}]',-1,0),
  (3,'MILESTONE','Trải nghiệm Porata (10M SM)',0,-1,10000000,'',0,0,'[{"id":454,"qty":1,"opts":[[30,0],[93,7]]},{"id":522,"qty":1,"opts":[[30,0],[93,1]]}]',-1,0),
  (4,'LOGIN','Điểm danh Ngày 4',1800,-1,0,'BOSS_1',0,120,'[{"id":299,"qty":1,"opts":[[30,0]]}]',-1,0),
  (4,'MILESTONE','Chiến binh 200M SM (NV 19)',0,19,200000000,'',2000000,0,'[{"id":671,"qty":1,"opts":[[30,0],[93,1]]},{"id":1977,"qty":10,"opts":[[30,0]]}]',-1,0),
  (5,'LOGIN','Điểm danh Ngày 5',1800,21,0,'',0,150,'[{"id":1994,"qty":1,"opts":[[30,0]]}]',-1,0),
  (5,'MILESTONE','Mở cửa Tương Lai (2B SM)',0,-1,2000000000,'',0,0,'[{"id":194,"qty":1,"opts":[[30,0],[93,7]]},{"id":1913,"qty":1,"opts":[[30,0]]}]',-1,0),
  (6,'LOGIN','Điểm danh Ngày 6',1800,-1,0,'SIDE_TASK_3',0,180,'[{"id":1993,"qty":1,"opts":[[30,0]]}]',-1,0),
  (6,'MILESTONE','Chạy nước rút 8B SM',0,-1,8000000000,'',5000000,0,'[{"id":672,"qty":1,"opts":[[30,0],[93,1]]}]',-1,0),
  (7,'LOGIN','Điểm danh Ngày 7',1800,-1,0,'MS_COUNT_5',0,250,'[{"id":1981,"qty":1,"opts":[[30,0]]}]',-1,0),
  (7,'MILESTONE','Tốt nghiệp 15 Tỷ SM',0,-1,15000000000,'REACH_15B',0,300,'[{"id":1906,"qty":1,"opts":[[30,0]]}]',35,30)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `min_online_sec` = VALUES(`min_online_sec`),
  `req_task_id` = VALUES(`req_task_id`),
  `req_power` = VALUES(`req_power`),
  `req_extra_key` = VALUES(`req_extra_key`),
  `reward_gold` = VALUES(`reward_gold`),
  `reward_gem` = VALUES(`reward_gem`),
  `items_json` = VALUES(`items_json`),
  `badge_id` = VALUES(`badge_id`),
  `badge_days` = VALUES(`badge_days`);

-- ============================================================================
-- SECTION 6: `FEATURE_MENTOR_SYSTEM` TABLES (`12_` Section 3.4)
-- Mentors >= 15B SM (max 3 active, 6 grads/mo); Apprentices < 1.5B SM.
-- Anti-self-mentoring: account_id, ip_hash (7d history), device_hash, >=48h & >=2 Q.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `mentor_relations` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `mentor_account_id` INT NOT NULL,
  `mentor_player_id` INT NOT NULL,
  `apprentice_account_id` INT NOT NULL,
  `apprentice_player_id` INT NOT NULL,
  `status` ENUM('PENDING','ACTIVE','GRADUATED','BROKEN','SUSPENDED') NOT NULL DEFAULT 'PENDING',
  `mentor_ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `apprentice_ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `mentor_device_hash` CHAR(64) NOT NULL DEFAULT '' COMMENT 'Rong neu client Zero-Rebuild',
  `apprentice_device_hash` CHAR(64) NOT NULL DEFAULT '',
  `apprentice_start_power` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `mentor_points_earned` INT UNSIGNED NOT NULL DEFAULT 0,
  `weekly_quests_done_total` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `requested_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `accepted_at` DATETIME NULL,
  `ended_at` DATETIME NULL,
  `end_reason` VARCHAR(100) NOT NULL DEFAULT '',
  `grad_reward_sent` TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_mr_mentor_status` (`mentor_player_id`, `status`),
  KEY `idx_mr_apprentice_status` (`apprentice_player_id`, `status`),
  KEY `idx_mr_ip_pair` (`mentor_ip_hash`, `apprentice_ip_hash`),
  KEY `idx_mr_grad_month` (`mentor_player_id`, `status`, `ended_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `mentor_weekly_log` (
  `relation_id` BIGINT UNSIGNED NOT NULL,
  `week_key` CHAR(8) NOT NULL COMMENT 'ISO year-week, VD: 2027-W01',
  `q_mob_kill` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 500 quai cung map',
  `q_boss_kill` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 2 Boss tap su',
  `q_side_task` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 5 Side Task',
  `q_tower_floor` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 10 tang Thap',
  `claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..3 = Q1..Q4',
  `mentor_claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`relation_id`, `week_key`),
  KEY `idx_mwl_week` (`week_key`),
  CONSTRAINT `fk_mwl_relation` FOREIGN KEY (`relation_id`) REFERENCES `mentor_relations` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 7: SAFE IDEMPOTENT `player_reward_inbox.source` ENUM EXTENSION
-- Extends Sprint 6 ENUM with 'NEWBIE_7DAY','MENTOR' ONLY if missing.
-- Safe no-op if `player_reward_inbox` hasn't been created yet or already extended.
-- ============================================================================
DELIMITER $$
DROP PROCEDURE IF EXISTS `_nro_extend_inbox_enum_s9`$$
CREATE PROCEDURE `_nro_extend_inbox_enum_s9`()
BEGIN
    DECLARE v_col_type TEXT DEFAULT NULL;

    SELECT COLUMN_TYPE INTO v_col_type
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'player_reward_inbox'
      AND COLUMN_NAME = 'source'
    LIMIT 1;

    IF v_col_type IS NOT NULL AND (
        v_col_type NOT LIKE '%NEWBIE_7DAY%'
        OR v_col_type NOT LIKE '%MENTOR%'
        OR v_col_type NOT LIKE '%VIP_MILESTONE%'
        OR v_col_type NOT LIKE '%GIFTCODE%'
    ) THEN
        ALTER TABLE `player_reward_inbox`
          MODIFY COLUMN `source` ENUM(
            'BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','TOWER','EVENT','ADMIN',
            'NEWBIE_7DAY','MENTOR','VIP_MILESTONE','GIFTCODE'
          ) NOT NULL;
    END IF;
END$$
DELIMITER ;

CALL `_nro_extend_inbox_enum_s9`();
DROP PROCEDURE IF EXISTS `_nro_extend_inbox_enum_s9`;

-- ============================================================================
-- SECTION 8: NV 35 HOTFIX + MAIN TASK STORYLINE 36..45 + SENTINEL 46 (`12_`)
-- - Hotfix `ducvupro=164`: Dark King Fu spawns at map 163 (BossesData.java:3063),
--   NOT map 162!
-- - `task_main_template`: overwrites sentinel 36, inserts 37..45, new sentinel 46.
-- - `task_sub_template`:  overwrites sentinel 166, inserts 167..218 (53 contiguous rows).
-- - Safe while EventManager.java:358,398 clamp remains 35 (progressive rollout!).
-- ============================================================================
UPDATE `task_sub_template`
SET `map` = 163
WHERE `ducvupro` = 164 AND `task_main_id` = 35 AND `map` = 162;

INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
  (36, 'Khởi Đầu Tháp Vô Tận',         'Gặp Quy Lão tìm hiểu Tháp Vô Tận\nTiến vào Tháp Vô Tận (map 167)\nVượt Tầng 1 và Tầng 10\nBáo cáo với Quy Lão Kame\n- Thưởng: 200 Ngọc, 150 Xu Tháp, 1 Vé Tháp (opt 30)'),
  (37, 'Bậc Thềm 115 Tỷ',              'Đạt 115 tỷ sức mạnh\nHạ 1.000 quái Cây Vũ Trụ\nVượt Tầng 25 Tháp Vô Tận\nTích lũy 100 Xu Danh Dự Tháp\nBáo cáo với Whis\n- Thưởng: 300 Ngọc, 200 Xu Tháp, 1 Mảnh Hủy Diệt (opt 30)'),
  (38, 'Lõi Hủy Diệt Vũ Trụ 6',        'Đến Lõi Hủy Diệt U6 (map 193)\nHạ 1.000 Godzila Hủy Diệt, 1.000 Lõi Đỏ, 500 Phù Thủy Hắc Ám\nBáo cáo với Whis\n- Thưởng: 350 Ngọc, 2 Mảnh Hủy Diệt, 50 Xu Codex (opt 30)'),
  (39, 'Khối Lập Phương Trọng Lực',    'Quay lại Lõi Hủy Diệt U6 (map 193)\nPhá khiên và hạ Ultimate Hearts (-963)\nThu thập 1 Mảnh Set Hủy Diệt\nHạ thêm 1 lần Ultimate Hearts (Tổ đội)\nBáo cáo với Whis\n- Thưởng: 500 Ngọc, 3 Mảnh Hủy Diệt, 1 Bình Oxy (opt 30)'),
  (40, 'Địa Ngục Dung Nham',           'Đến Địa Ngục Dung Nham (map 195)\nHạ 1.000 Toppo/Janemba, 1.000 Frostbite, 1.000 Snowy Tangerine\nBáo cáo với Goku SSJ\n- Thưởng: 400 Ngọc, 2 Mảnh Hủy Diệt, 200 Xu Tháp (opt 30)'),
  (41, 'Lâu Đài Ma Vương & Hủy Diệt',  'Tiến vào Lâu Đài Ma Vương (map 196)\nHạ 1.500 Thây ma Ma Giới, 1.500 MEZ/GOZ\nKích hoạt 2 món Set Thần Hủy Diệt (opt 251-252)\nBáo cáo với Whis\n- Thưởng: 500 Ngọc, 4 Mảnh Hủy Diệt, 1 Vé Đổi Nội Tại (opt 30)'),
  (42, 'Vực Băng & Biển Sâu Ma Giới',  'Tiến vào Vực Băng (map 197, dùng Bình Oxy 1993)\nHạ 1.500 Khủng Long Băng/Rắn Độc, 1.500 Lõi Băng Xanh\nHạ Broly Super Base/SSJ1 và SSJ3 (-960)\nBáo cáo với Whis\n- Thưởng: 600 Ngọc, 5 Mảnh Hủy Diệt, 2 Bình Oxy (opt 30)'),
  (43, 'Cung Điện Tối Thượng — Vô Cực','Tiến vào Cung Điện Tối Thượng (map 200)\nĐạt 118 tỷ sức mạnh\nHạ 2.000 Hộ Vệ Quỷ Đỏ/Xanh\nHạ Gogeta UI-Ego (-961)\nBáo cáo với Whis\n- Thưởng: 700 Ngọc, 5 Mảnh Hủy Diệt, 300 Xu Tháp (opt 30)'),
  (44, 'Bản Ngã Tối Thượng',           'Đạt 120 tỷ sức mạnh\nKích hoạt 4 món Set Thần Hủy Diệt (opt 253)\nVượt Tầng 50 Tháp Vô Tận\nTiêu diệt Vegito Ultra Ego (-962)\nBáo cáo với Whis\n- Thưởng: 800 Ngọc, 6 Mảnh Hủy Diệt, 1 Hộp Đá +10 khi bật cờ'),
  (45, 'Hồi Kết Kỷ Nguyên Vũ Trụ',     'Kích hoạt 5 món Set Thần Hủy Diệt (opt 254)\nVượt Tầng 100 Tháp Vô Tận\nTái chiến Dark King Fu (map 163)\nHạ lại Ultimate Hearts hoặc Vegito\nGhi danh Bảng Vinh Danh / Chuyển Sinh & báo Whis\n- Thưởng: 1.500 Ngọc, 1 Rương Chọn SKH Hủy Diệt (1910), 500 Xu Tháp'),
  (46, '..',                           '...')
ON DUPLICATE KEY UPDATE
  `NAME` = VALUES(`NAME`),
  `detail` = VALUES(`detail`);

INSERT INTO `task_sub_template` (`task_main_id`, `NAME`, `max_count`, `notify`, `npc_id`, `map`, `ducvupro`) VALUES
  (36, 'Gặp Quy Lão tìm hiểu Tháp Vô Tận',                    1,    'Nói chuyện Quy Lão Kame tại map 5',                        13,  5,   166),
  (36, 'Tiến vào Tháp Vô Tận',                                1,    'Vào sảnh chờ Tháp Vô Tận (map 167)',                      -1,  167, 167),
  (36, 'Vượt qua Tầng 1 Tháp Vô Tận',                         1,    'Hoàn thành Tầng 1 trong Tháp Vô Tận',                     -1,  169, 168),
  (36, 'Vượt qua Tầng 10 Tháp Vô Tận',                        1,    'Đánh bại Boss Tầng 10 Tháp Vô Tận',                       -1,  170, 169),
  (36, 'Báo cáo với Quy Lão Kame',                            1,    'Quay về gặp Quy Lão Kame báo cáo kết quả',                13,  5,   170),
  (37, 'Đạt 115 tỷ sức mạnh',                                 1,    'Rèn luyện đạt mốc 115 tỷ SM (hoặc CS1+)',                 -1,  -1,  171),
  (37, 'Tiêu diệt 1.000 quái Cây Vũ Trụ',                     1000, 'Đánh 1.000 quái tại cụm map 160-163',                     -1,  161, 172),
  (37, 'Vượt qua Tầng 25 Tháp Vô Tận',                        1,    'Hoàn thành Tầng 25 Tháp Vô Tận',                          -1,  171, 173),
  (37, 'Tích lũy 100 Xu Danh Dự Tháp',                        100,  'Thu thập Xu Danh Dự Tháp (item 1911)',                    -1,  -1,  174),
  (37, 'Báo cáo với Whis',                                    1,    'Gặp Whis tại map 154 để mở manh mối U6',                  56,  154, 175),
  (38, 'Đến Lõi Hủy Diệt U6 (Map 193)',                       1,    'Qua Goku SSJ (0) hoặc Whis (154), yêu cầu 15B SM',        -1,  193, 176),
  (38, 'Hạ 1.000 Godzila Hủy Diệt',                           1000, 'Tiêu diệt mob 92 tại Lõi Hủy Diệt U6 (193)',              -1,  193, 177),
  (38, 'Hạ 1.000 Lõi Đỏ',                                     1000, 'Tiêu diệt mob 99 tại Lõi Hủy Diệt U6 (193)',              -1,  193, 178),
  (38, 'Hạ 500 Phù Thủy Hắc Ám',                              500,  'Tiêu diệt mob 104 tại Lõi Hủy Diệt U6 (193)',             -1,  193, 179),
  (38, 'Báo cáo với Whis',                                    1,    'Quay về báo cáo với Whis tại map 154',                    56,  154, 180),
  (39, 'Quay lại Lõi Hủy Diệt U6',                            1,    'Di chuyển vào map 193',                                   -1,  193, 181),
  (39, 'Phá khiên và hạ Ultimate Hearts',                     1,    'Hạ Boss Ultimate Hearts (-963, 1.8B HP)',                 -1,  193, 182),
  (39, 'Thu thập 1 Mảnh Set Hủy Diệt',                        1,    'Nhặt hoặc đổi 1 Mảnh Set Hủy Diệt (1909)',                -1,  -1,  183),
  (39, 'Hạ thêm 1 lần Ultimate Hearts (Tổ đội)',              1,    'Đóng góp >= 5% HP hạ Ultimate Hearts (-963)',             -1,  193, 184),
  (39, 'Báo cáo với Whis',                                    1,    'Mở dẫn truyện Địa Ngục Dung Nham',                        56,  154, 185),
  (40, 'Đến Địa Ngục Dung Nham (Map 195)',                    1,    'Qua Goku SSJ (0) hoặc Whis (154)',                        -1,  195, 186),
  (40, 'Hạ 1.000 Toppo hoặc Janemba',                         1000, 'Tiêu diệt mob 94 hoặc 96 tại map 195',                    -1,  195, 187),
  (40, 'Hạ 1.000 Frostbite',                                  1000, 'Tiêu diệt mob 105 tại map 195',                           -1,  195, 188),
  (40, 'Hạ 1.000 Snowy Tangerine',                            1000, 'Tiêu diệt mob 106 tại map 195',                           -1,  195, 189),
  (40, 'Báo cáo với Goku SSJ',                                1,    'Gặp Goku SSJ tại map 0 nhận chỉ dẫn sang 196',            60,  0,   190),
  (41, 'Tiến vào Lâu Đài Ma Vương (Map 196)',                 1,    'Đi qua cổng phía đông map 195',                           -1,  196, 191),
  (41, 'Hạ 1.500 Thây ma Ma Giới',                            1500, 'Tiêu diệt mob 102 tại map 196',                           -1,  196, 192),
  (41, 'Hạ 1.500 MEZ hoặc GOZ',                               1500, 'Tiêu diệt mob 97 hoặc 98 tại map 196',                    -1,  196, 193),
  (41, 'Kích hoạt hiệu ứng 2 món Set Thần Hủy Diệt',          1,    'Mặc tối thiểu 2 món Set THD mang opt 251 (kích 252)',       -1,  -1,  194),
  (41, 'Báo cáo với Whis',                                    1,    'Nhận gợi ý dùng Bình Oxy (1993) vào map 197',             56,  154, 195),
  (42, 'Tiến vào Vực Băng & Biển Sâu (Map 197)',              1,    'Đi từ cổng đông map 193 (mang Bình Oxy 1993)',            -1,  197, 196),
  (42, 'Hạ 1.500 Khủng Long Băng / Rắn Độc Ma Giới',          1500, 'Tiêu diệt mob 107 hoặc 108 tại map 197',                  -1,  197, 197),
  (42, 'Hạ 1.500 Lõi Băng Xanh',                              1500, 'Tiêu diệt mob 101 tại map 197',                           -1,  197, 198),
  (42, 'Hạ Broly Super (Dạng Base & SSJ1)',                   1,    'Đánh bại Boss Broly Super (-960, pha 1)',                 -1,  197, 199),
  (42, 'Hạ Broly Super SSJ3',                                 1,    'Đánh bại Boss Broly Super SSJ3 (-960, pha 3)',            -1,  197, 200),
  (42, 'Báo cáo với Whis',                                    1,    'Mở cổng sang Cung Điện Tối Thượng (200)',                 56,  154, 201),
  (43, 'Tiến vào Cung Điện Tối Thượng (Map 200)',             1,    'Đi từ cổng đông map 197',                                 -1,  200, 202),
  (43, 'Đạt 118 tỷ sức mạnh',                                 1,    'Rèn luyện đạt mốc 118 tỷ sức mạnh',                       -1,  -1,  203),
  (43, 'Hạ 2.000 Hộ Vệ Quỷ Đỏ / Quỷ Xanh',                    2000, 'Tiêu diệt mob 88 hoặc 89 tại map 200',                    -1,  200, 204),
  (43, 'Hạ 1.500 Thánh Thạch Vàng & Gogeta UI-Ego',           1,    'Hạ Boss Gogeta UI-Ego (-961, 2.0B HP) tại map 200',       -1,  200, 205),
  (43, 'Báo cáo với Whis',                                    1,    'Gợi ý kích hoạt 4 món Set THD trước Vegito',              56,  154, 206),
  (44, 'Đạt 120 tỷ sức mạnh (Giới hạn tối đa)',               1,    'Đạt mốc 120 tỷ SM (limitPower = 12)',                     -1,  -1,  207),
  (44, 'Kích hoạt 4 món Set Thần Hủy Diệt',                   1,    'Mặc 4 món Set THD kích hoạt opt 253 (bỏ né Boss)',        -1,  -1,  208),
  (44, 'Vượt qua Tầng 50 Tháp Vô Tận',                        1,    'Hoàn thành Tầng 50 Tháp Vô Tận',                          -1,  172, 209),
  (44, 'Tiêu diệt Vegito Ultra Ego',                          1,    'Hạ Boss Vegito Ultra Ego (-962, 2.1B HP)',                -1,  200, 210),
  (44, 'Báo cáo với Whis',                                    1,    'Nhắc trận quyết chiến cuối cùng',                         56,  154, 211),
  (45, 'Kích hoạt 5 món Set Thần Hủy Diệt',                   1,    'Mặc 5 món Set THD kích hoạt opt 254',                     -1,  -1,  212),
  (45, 'Vượt qua Tầng 100 Tháp Vô Tận',                       1,    'Đánh bại Boss Tầng 100 Tháp Vô Tận (timer 240s)',         -1,  173, 213),
  (45, 'Tái chiến Dark King Fu (Làng Plant NT)',              1,    'Hạ Dark King Fu (-949) tại map 163',                      -1,  163, 214),
  (45, 'Hạ lại Ultimate Hearts hoặc Vegito (Solo/Party)',     1,    'Đóng góp >= 5% HP hạ -963 hoặc -962',                      -1,  200, 215),
  (45, 'Hoàn tất ghi danh Bảng Vinh Danh / Chuyển Sinh',      1,    'Gặp Whis ghi danh (khuyến khích CS1-CS5)',                56,  154, 216),
  (45, 'Báo cáo chiến thắng cuối cùng với Whis',              1,    'Nhận Rương Chọn SKH Hủy Diệt (1910, opt 30)',             56,  154, 217),
  (46, 'Bạn đã chinh phục đỉnh cao kỷ nguyên mới!',           -1,   '',                                                        -1,  -1,  218)
ON DUPLICATE KEY UPDATE
  `task_main_id` = VALUES(`task_main_id`),
  `NAME` = VALUES(`NAME`),
  `max_count` = VALUES(`max_count`),
  `notify` = VALUES(`notify`),
  `npc_id` = VALUES(`npc_id`),
  `map` = VALUES(`map`);

-- ============================================================================
-- SECTION 9: ETHICAL MONETIZATION, VIP MILESTONES & GIFTCODE CAMPAIGNS (`16_`)
-- Source: `docs/research/16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md`
-- 7 new tables + items 1984-1989 (icons 14461-14466) + badges #37-#40
-- (idEffect 201, 202, 204, 205; utf8mb3-safe) + 6 VIP tiers (0 TV 457, opt 30)
-- + 2 sample giftcode campaigns (status='DRAFT').
-- ============================================================================
CREATE TABLE IF NOT EXISTS `wallet_ledger` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `idempotency_key` VARCHAR(128) NOT NULL COMMENT 'VD: BANK:VCB:TX123, CARD:TSR:REQ9, PURCHASE:P1:N1',
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `direction` ENUM('CREDIT','DEBIT') NOT NULL,
  `source_type` ENUM(
    'OPENING_BALANCE','TOPUP_CARD','TOPUP_BANK','PROMO_BONUS',
    'PURCHASE_GAME','PURCHASE_WEB','MEMBERSHIP_ACTIVE',
    'ADMIN_ADJUST','REFUND_CLAWBACK','CHARGEBACK_FREEZE','EVENT_REWARD'
  ) NOT NULL,
  `vnd_before` BIGINT NOT NULL,
  `vnd_delta` BIGINT NOT NULL COMMENT 'Duong = cong, am = tru (bao gom bonus)',
  `vnd_after` BIGINT NOT NULL,
  `tongnap_before` BIGINT NOT NULL,
  `tongnap_delta` BIGINT NOT NULL COMMENT 'Chi cong tien nap goc, KHONG cong bonus khuyen mai',
  `tongnap_after` BIGINT NOT NULL,
  `ref_table` VARCHAR(48) NOT NULL DEFAULT '' COMMENT 'napthe, bank_transfers, payments, chargeback_cases...',
  `ref_id` BIGINT NULL,
  `actor` VARCHAR(64) NOT NULL DEFAULT 'system' COMMENT 'system, webhook:<provider>, admin:<username>, player:<id>',
  `reason` VARCHAR(255) NOT NULL DEFAULT '',
  `metadata_json` JSON NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_wl_idem` (`idempotency_key`),
  KEY `idx_wl_acc_time` (`account_id`, `created_at`),
  KEY `idx_wl_source_time` (`source_type`, `created_at`),
  KEY `idx_wl_ref` (`ref_table`, `ref_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `payment_webhook_events` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `provider` VARCHAR(32) NOT NULL COMMENT 'VIETQR, SEPAY, CASSO, THESIEURE...',
  `event_id` VARCHAR(128) NOT NULL COMMENT 'Ma su kien duy nhat tu cong thanh toan',
  `event_type` VARCHAR(48) NOT NULL DEFAULT 'PAYMENT_PAID' COMMENT 'PAYMENT_PAID, REFUND, CHARGEBACK',
  `event_timestamp` BIGINT NOT NULL DEFAULT 0 COMMENT 'Unix sec tu header X-Webhook-Timestamp',
  `signature_header` VARCHAR(128) NOT NULL DEFAULT '',
  `signature_valid` TINYINT(1) NOT NULL DEFAULT 0,
  `payload_sha256` CHAR(64) NOT NULL,
  `payload_json` JSON NULL COMMENT 'Da loai bo/mask card_pin truoc khi luu',
  `process_status` ENUM('RECEIVED','PROCESSED','IGNORED_DUP','REJECTED_SIG','FAILED') NOT NULL DEFAULT 'RECEIVED',
  `error_msg` VARCHAR(255) NULL,
  `ip_address` VARCHAR(45) NOT NULL DEFAULT '',
  `received_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `processed_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_pwe_provider_event` (`provider`, `event_id`),
  KEY `idx_pwe_status_time` (`process_status`, `received_at`),
  KEY `idx_pwe_type_time` (`event_type`, `received_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `chargeback_cases` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `case_code` VARCHAR(32) NOT NULL COMMENT 'VD: CB-20261225-0001',
  `account_id` INT NOT NULL,
  `ref_table` VARCHAR(48) NOT NULL COMMENT 'napthe, bank_transfers, payments',
  `ref_id` BIGINT NOT NULL,
  `provider` VARCHAR(32) NOT NULL DEFAULT '',
  `provider_tx_id` VARCHAR(128) NOT NULL DEFAULT '',
  `disputed_amount_vnd` BIGINT NOT NULL,
  `clawback_vnd` BIGINT NOT NULL DEFAULT 0,
  `clawback_tongnap` BIGINT NOT NULL DEFAULT 0,
  `status` ENUM('OPEN','FROZEN','RESOLVED_RESTORE','RESOLVED_REVOKE') NOT NULL DEFAULT 'OPEN',
  `freeze_trade_consign` TINYINT(1) NOT NULL DEFAULT 1,
  `freeze_account_ban` TINYINT(1) NOT NULL DEFAULT 0,
  `clawback_status` ENUM('NONE','PENDING','COMPLETED','NEGATIVE_BALANCE','ITEMS_CONSUMED') NOT NULL DEFAULT 'NONE',
  `wallet_ledger_id` BIGINT UNSIGNED NULL,
  `opened_by` VARCHAR(64) NOT NULL DEFAULT 'system',
  `resolved_by` VARCHAR(64) NULL,
  `note` VARCHAR(500) NOT NULL DEFAULT '',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `resolved_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_cb_code` (`case_code`),
  UNIQUE KEY `uq_cb_ref` (`ref_table`, `ref_id`),
  KEY `idx_cb_acc_status` (`account_id`, `status`),
  KEY `idx_cb_status_time` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `vip_milestone_config` (
  `milestone_id` TINYINT UNSIGNED NOT NULL,
  `tier_code` VARCHAR(24) NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `threshold_vnd` BIGINT UNSIGNED NOT NULL COMMENT 'Nguong account.tongnap thuc te (khong tinh bonus)',
  `reward_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `badge_id` INT NOT NULL DEFAULT -1 COMMENT 'data_badges #37-#40 (cosmetic, 0 stat combat)',
  `auto_pickup_days` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'So ngay QoL tu dong nhat',
  `bag_expand_slots` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Cong don cham tran Inventory.MAX_ITEMS_BAG=120',
  `items_json` JSON NOT NULL COMMENT '[{"id":1984,"qty":1,"opts":[[30,0]]},...] - BAT BUOC opt 30',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `sort_order` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`milestone_id`),
  UNIQUE KEY `uq_vmc_code` (`tier_code`),
  UNIQUE KEY `uq_vmc_threshold` (`threshold_vnd`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `vip_milestone_claims` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `player_id` INT NOT NULL,
  `milestone_id` TINYINT UNSIGNED NOT NULL,
  `tongnap_snapshot` BIGINT UNSIGNED NOT NULL,
  `inbox_ref_key` VARCHAR(96) NOT NULL COMMENT 'VIPM:{account_id}:T{milestone_id}',
  `status` ENUM('CLAIMED','REVOKED') NOT NULL DEFAULT 'CLAIMED',
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `revoked_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_vmcl_acc_milestone` (`account_id`, `milestone_id`),
  UNIQUE KEY `uq_vmcl_inbox_ref` (`inbox_ref_key`),
  KEY `idx_vmcl_status` (`status`, `claimed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `giftcode_campaigns` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `campaign_code` VARCHAR(32) NOT NULL COMMENT 'Luon luu IN HOA (UPPER TRIM)',
  `title` VARCHAR(120) NOT NULL,
  `cohort_type` ENUM('ALL','NEWBIE','COMEBACK','EVENT','STREAMER','COMPENSATION') NOT NULL DEFAULT 'ALL',
  `partner_tag` VARCHAR(48) NOT NULL DEFAULT '' COMMENT 'Ma KOL/Streamer de do luong retention',
  `start_at` DATETIME NOT NULL,
  `end_at` DATETIME NOT NULL,
  `max_total_uses` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = khong gioi han tong',
  `used_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `max_per_account` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `max_per_ip` SMALLINT UNSIGNED NOT NULL DEFAULT 3,
  `min_power` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `min_account_age_days` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `comeback_inactive_days` SMALLINT UNSIGNED NOT NULL DEFAULT 14 COMMENT 'Chi ap dung khi cohort_type=COMEBACK',
  `require_active` TINYINT(1) NOT NULL DEFAULT 0,
  `target_account_ids_json` JSON NULL COMMENT 'Allowlist account_id (dung cho COMPENSATION)',
  `rewards_json` JSON NOT NULL COMMENT '[{"id":-2,"qty":100,"opts":[]},{"id":1989,"qty":1,"opts":[[30,0]]}]',
  `s2b_audit_flag` ENUM('OK','WARN_HIGH_VALUE','OVERRIDE_APPROVED') NOT NULL DEFAULT 'OK',
  `s2b_override_reason` VARCHAR(255) NOT NULL DEFAULT '',
  `status` ENUM('DRAFT','ACTIVE','PAUSED','ENDED') NOT NULL DEFAULT 'DRAFT',
  `created_by` VARCHAR(64) NOT NULL DEFAULT 'Admin',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_gcc_code` (`campaign_code`),
  KEY `idx_gcc_status_window` (`status`, `start_at`, `end_at`),
  KEY `idx_gcc_cohort_partner` (`cohort_type`, `partner_tag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `giftcode_redemptions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `campaign_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `seq_no` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1..max_per_account',
  `ip_hash` CHAR(64) NOT NULL DEFAULT '' COMMENT 'SHA256(salt + trusted_client_ip)',
  `channel` ENUM('GAME','WEB') NOT NULL DEFAULT 'GAME',
  `inbox_ref_key` VARCHAR(96) NOT NULL COMMENT 'GC:{campaign_id}:{account_id}:{seq_no}',
  `status` ENUM('PENDING_INBOX','DELIVERED','REVOKED') NOT NULL DEFAULT 'PENDING_INBOX',
  `redeemed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_gcr_acc_seq` (`campaign_id`, `account_id`, `seq_no`),
  UNIQUE KEY `uq_gcr_inbox_ref` (`inbox_ref_key`),
  KEY `idx_gcr_campaign_ip` (`campaign_id`, `ip_hash`),
  KEY `idx_gcr_acc_time` (`account_id`, `redeemed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9.1 item_template 1984-1989 (empty type=75 placeholders; icons 14461-14466 x1+x4)
INSERT INTO `item_template` (`id`,`TYPE`,`gender`,`NAME`,`description`,`level`,`icon_id`,`part`,`is_up_to_up`,`power_require`,`gold`,`gem`,`head`,`body`,`leg`) VALUES
  (1984,27,3,'Rương Hào Quang VIP I',       'Quà ngoại trang mốc 100K (không giao dịch)',0,14461,-1,0,0,0,0,-1,-1,-1),
  (1985,27,3,'Rương Hào Quang VIP II',      'Quà ngoại trang mốc 500K (không giao dịch)',0,14462,-1,0,0,0,0,-1,-1,-1),
  (1986,27,3,'Rương Hào Quang VIP III',     'Quà ngoại trang mốc 2M (không giao dịch)',  0,14463,-1,0,0,0,0,-1,-1,-1),
  (1987,27,3,'Thẻ Mở Rộng Túi (+10 ô)',     'Mở rộng túi đồ tối đa 120 ô (QoL)',         0,14464,-1,1,0,0,0,-1,-1,-1),
  (1988,27,3,'Thẻ Tự Động Nhặt (30 ngày)',  'Tự nhặt vật phẩm rơi hợp lệ trong khu',     0,14465,-1,1,0,0,0,-1,-1,-1),
  (1989,27,3,'Hộp GiftCode Chiến Dịch',     'Hộp quà chiến dịch (không giao dịch)',      0,14466,-1,0,0,0,0,-1,-1,-1)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`), `gender` = VALUES(`gender`), `NAME` = VALUES(`NAME`),
  `description` = VALUES(`description`), `icon_id` = VALUES(`icon_id`),
  `part` = VALUES(`part`), `is_up_to_up` = VALUES(`is_up_to_up`);

-- 9.2 data_badges #37-#40 (EXPLICIT PK, idEffect 201,202,204,205; utf8mb3-safe)
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (37, 201, 1984, 'Nhà Tài Trợ Đồng', '[{"id":30,"param":0}]'),
  (38, 202, 1985, 'Nhà Tài Trợ Bạc',  '[{"id":30,"param":0}]'),
  (39, 204, 1986, 'Nhà Tài Trợ Vàng', '[{"id":30,"param":0}]'),
  (40, 205, 1986, 'Hào Quang Vũ Trụ', '[{"id":30,"param":0}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`), `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`), `Options` = VALUES(`Options`);

-- 9.3 vip_milestone_config (6 lifetime tiers: 100K->5M VND, 0 TV 457, 100% opt 30)
INSERT INTO `vip_milestone_config` (`milestone_id`,`tier_code`,`title`,`threshold_vnd`,`reward_gem`,`badge_id`,`auto_pickup_days`,`bag_expand_slots`,`items_json`,`enabled`,`sort_order`) VALUES
  (1,'VIP_100K','Khởi Hành Hào Quang',100000, 100, 37,0, 10,'[{"id":1984,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":1,"opts":[[30,0]]},{"id":987,"qty":5,"opts":[[30,0]]},{"id":213,"qty":1,"opts":[[30,0],[93,1]]},{"id":1906,"qty":1,"opts":[[30,0]]}]',1,1),
  (2,'VIP_200K','Tiếp Sức Hành Trang',200000, 200, -1,30,10,'[{"id":1988,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":1,"opts":[[30,0]]},{"id":987,"qty":10,"opts":[[30,0]]},{"id":1912,"qty":2,"opts":[[30,0]]},{"id":1913,"qty":1,"opts":[[30,0]]}]',1,2),
  (3,'VIP_500K','Dấu Ấn Ngân Hà',     500000, 350, 38,0, 10,'[{"id":1985,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":1,"opts":[[30,0]]},{"id":987,"qty":15,"opts":[[30,0]]},{"id":1977,"qty":20,"opts":[[30,0]]},{"id":1906,"qty":2,"opts":[[30,0]]}]',1,3),
  (4,'VIP_1M',  'Tri Ân Chiến Binh',  1000000,500, 39,60,0, '[{"id":1988,"qty":2,"opts":[[30,0]]},{"id":987,"qty":25,"opts":[[30,0]]},{"id":1909,"qty":2,"opts":[[30,0]]},{"id":1906,"qty":3,"opts":[[30,0]]}]',1,4),
  (5,'VIP_2M',  'Vệ Thần Vũ Trụ',     2000000,800, -1,0, 20,'[{"id":1986,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":2,"opts":[[30,0]]},{"id":987,"qty":35,"opts":[[30,0]]},{"id":1909,"qty":3,"opts":[[30,0]]},{"id":1977,"qty":30,"opts":[[30,0]]},{"id":1913,"qty":2,"opts":[[30,0]]}]',1,5),
  (6,'VIP_5M',  'Hào Quang Vĩnh Cửu', 5000000,1500,40,90,0, '[{"id":1988,"qty":3,"opts":[[30,0]]},{"id":987,"qty":50,"opts":[[30,0]]},{"id":1909,"qty":5,"opts":[[30,0]]},{"id":1977,"qty":50,"opts":[[30,0]]},{"id":1906,"qty":5,"opts":[[30,0]]}]',1,6)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`), `threshold_vnd` = VALUES(`threshold_vnd`),
  `reward_gem` = VALUES(`reward_gem`), `badge_id` = VALUES(`badge_id`),
  `auto_pickup_days` = VALUES(`auto_pickup_days`), `bag_expand_slots` = VALUES(`bag_expand_slots`),
  `items_json` = VALUES(`items_json`), `enabled` = VALUES(`enabled`), `sort_order` = VALUES(`sort_order`);

-- 9.4 Sample GiftCode campaigns (status='DRAFT' until QA approved!)
INSERT INTO `giftcode_campaigns` (`campaign_code`,`title`,`cohort_type`,`partner_tag`,`start_at`,`end_at`,`max_total_uses`,`max_per_account`,`max_per_ip`,`min_power`,`min_account_age_days`,`require_active`,`rewards_json`,`s2b_audit_flag`,`status`,`created_by`) VALUES
  ('TANTHU2027_DRAFT','Quà Tân Thủ Khởi Hành (Mẫu)','NEWBIE',  '','2027-01-01 00:00:00','2027-12-31 23:59:59',5000,1,2,0,      0, 0,'[{"id":-2,"qty":100,"opts":[]},{"id":1989,"qty":1,"opts":[[30,0]]},{"id":63,"qty":10,"opts":[[30,0]]}]','OK','DRAFT','system'),
  ('COMEBACK14_DRAFT','Chào Mừng Trở Lại (Mẫu)',    'COMEBACK','','2027-01-01 00:00:00','2027-12-31 23:59:59',2000,1,2,1000000,30,0,'[{"id":-2,"qty":150,"opts":[]},{"id":1906,"qty":1,"opts":[[30,0]]},{"id":521,"qty":1,"opts":[[30,0],[93,1]]}]','OK','DRAFT','system')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`), `rewards_json` = VALUES(`rewards_json`), `status` = VALUES(`status`);

-- OPTIONAL POST-DEDUP FOLLOW-UPS (`16_` Section 5.2 #8 — test on staging first!):
-- 1) ALTER TABLE `napthe` ADD UNIQUE KEY `uq_napthe_card` (`telco`,`serial`,`code`),
--    ADD UNIQUE KEY `uq_napthe_req` (`request_id`);  (dedup legacy rows first!)
-- 2) Mask/migrate plaintext `payments.card_pin` to SHA-256 hash.

-- ============================================================================
-- SECTION 10: DRAFT FORUM POST #130 (trangthai=1 HIDDEN per events_live.php:687-692!)
-- Note: In this codebase, posts.trangthai = 0 is VISIBLE, 1 is HIDDEN/DRAFT!
-- NEVER overwrites #124-#129.
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES
  (
    130,
    '[DRAFT SPRINT 9] Tối Ưu MySQL, Tân Thủ 7 Ngày, Sư Đồ, NV 36-45 & VIP Phi-P2W',
    '## 1. Tối Ưu Hiệu Năng & Sửa Nhân Bản Nội Tại\n- Bổ sung **24 chỉ mục (index)** an toàn cho `player`, `super_rank`, `account`, `clan`, `shop_ky_gui`, `posts`, `comments`, `napthe`, `boss_endgame_logs`, `item_shop`, `phongchat`.\n- **Dọn trùng 8x bảng `intrinsic`** (`208 -> 26` dòng duy nhất, có bản sao lưu `intrinsic_backup_20261225`) và bổ sung `PRIMARY KEY (id)`.\n\n---\n\n## 2. Hành Trình Tân Thủ 7 Ngày & Hệ Thống Sư Đồ\n- **Tân Thủ 7 Ngày (`FEATURE_NEWBIE_7DAY`):** Điểm danh & mốc sức mạnh từ D1 đến 15 Tỷ SM (`0` Thỏi vàng `457`, toàn bộ vật phẩm khóa `opt 30`, giới hạn `3` acc/IP/30 ngày).\n- **Hệ Thống Sư Đồ (`FEATURE_MENTOR_SYSTEM`):** Sư phụ `>= 15B SM` dẫn dắt đệ tử `< 1.5B SM`, nhiệm vụ tuần + thưởng tốt nghiệp (`item 1980-1983`, huy hiệu `#35-#36`).\n\n---\n\n## 3. Mở Rộng Chính Tuyến NV 36–45\n- Kết nối Tháp Vô Tận (`167, 169-173`), các map mới `193/195-197/200`, `Set Thần Hủy Diệt (opt 251-254)` và sửa lỗi bản đồ `Dark King Fu` (`162 -> 163`).\n\n---\n\n## 4. Mốc VIP Hào Quang Phi-P2W & GiftCode Chiến Dịch\n- Ra mắt **6 mốc tích lũy `100K → 5M VND`** tập trung ngoại trang, tiện ích mở rộng hành trang (`<= 120` ô) & tự động nhặt (`item 1984-1989`, huy hiệu `#37-#40`); cam kết **0 xả Thỏi vàng (`457`)** và toàn bộ khóa `opt 30`.\n- Bổ sung sổ cái bất biến `wallet_ledger`, xác minh webhook HMAC-SHA256 & hồ sơ chống chargeback.',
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

-- ============================================================================
-- SECTION 11: TELEMETRY & ADMIN BI ROLLUP TABLES (7 TABLES — FEATURE_TELEMETRY_BI)
-- Source: docs/research/20_PLAYER_TELEMETRY_AND_ADMIN_BI_SPEC.md (verbatim DDL)
-- ============================================================================

CREATE TABLE IF NOT EXISTS `player_retention_daily` (
  `activity_date` DATE NOT NULL,
  `account_id` INT NOT NULL,
  `cohort_date` DATE NOT NULL COMMENT 'Ngày tạo tài khoản (DATE(account.create_time))',
  `days_since_signup` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `payer_tier` ENUM('F2P','DOLPHIN','WHALE') NOT NULL DEFAULT 'F2P',
  `active_minutes` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `session_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `max_power_snap` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `max_task_id` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `in_clan` TINYINT(1) NOT NULL DEFAULT 0,
  `reached_15b` TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Cổng Endgame Map 193/195/196',
  `skh_thd_pieces` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0..5 món Set Thần Hủy Diệt (opt 251)',
  `newbie_day_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..6 từ newbie_7day_progress',
  `ip_hash` CHAR(64) NOT NULL DEFAULT '' COMMENT 'SHA-256 salted (không lưu IP trần)',
  PRIMARY KEY (`activity_date`, `account_id`),
  KEY `idx_ret_cohort_day` (`cohort_date`, `days_since_signup`),
  KEY `idx_ret_acc_date` (`account_id`, `activity_date`),
  KEY `idx_ret_tier_date` (`payer_tier`, `activity_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `economy_daily_snapshot` (
  `snap_date` DATE NOT NULL COMMENT 'Ngày chốt sổ (UTC+7)',
  `cohort` ENUM('ALL','F2P','DOLPHIN','WHALE') NOT NULL DEFAULT 'ALL',
  `active_accounts` INT UNSIGNED NOT NULL DEFAULT 0,

  -- Tổng cung lưu thông cuối ngày
  `gold_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_457_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `gem_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `ruby_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `liq_37m_gold_eq` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'gold + tv_457 * 37,000,000',

  -- Faucets (Nguồn bơm vào trong ngày)
  `gold_faucet_mob` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `gold_faucet_quest` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `gold_faucet_other` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_faucet_boss` INT UNSIGNED NOT NULL DEFAULT 0,
  `tv_faucet_event` INT UNSIGNED NOT NULL DEFAULT 0,
  `tv_faucet_suspicious` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Cảnh báo P0-1/P0-4 exploit loop',
  `gem_faucet_total` INT UNSIGNED NOT NULL DEFAULT 0,

  -- Sinks (Nguồn rút khỏi lưu thông trong ngày)
  `gold_sink_combine` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Đập đồ, pha lê hóa, nâng cấp',
  `gold_sink_ascension` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Chuyển sinh CS1-CS5 (S2b)',
  `gold_sink_consign_tax` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Thuế ký gửi động 8-22%',
  `gold_sink_black_market` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_sink_pet2` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Đệ tử 2.0 (S2b: 40/100/200 TV)',
  `tv_sink_black_market` INT UNSIGNED NOT NULL DEFAULT 0,
  `tv_sink_consign_tax` INT UNSIGNED NOT NULL DEFAULT 0,
  `gem_sink_total` INT UNSIGNED NOT NULL DEFAULT 0,
  `ruby_sink_bm` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Sink hồng ngọc tại Chợ Đen',

  -- Phân phối tài sản (tính trên cohort != ALL hoặc toàn server)
  `p50_liq_37m` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `p90_liq_37m` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `p99_liq_37m` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `avg_gold_per_cap` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `avg_tv_per_cap` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `avg_gem_per_cap` DECIMAL(12,2) NOT NULL DEFAULT 0.00,

  -- Chỉ số sức khỏe lạm phát (trượt so với mốc D15 của mùa hoặc ngày N-75)
  `ratio_vs_d15_gold` DECIMAL(8,3) NULL,
  `ratio_vs_d15_tv` DECIMAL(8,3) NULL,
  `ratio_vs_d15_gem` DECIMAL(8,3) NULL,
  `ratio_vs_d15_liq37m` DECIMAL(8,3) NULL,
  `health_status` ENUM('GREEN','AMBER','RED') NOT NULL DEFAULT 'GREEN',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`snap_date`, `cohort`),
  KEY `idx_econ_health_date` (`health_status`, `snap_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `boss_activity_hourly` (
  `bucket_hour` DATETIME NOT NULL COMMENT 'Làm tròn xuống đầu giờ (YYYY-MM-DD HH:00:00)',
  `boss_id` INT NOT NULL,
  `boss_name` VARCHAR(80) NOT NULL,
  `map_id` INT NOT NULL DEFAULT -1,
  `spawns` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `avg_ttk_sec` DECIMAL(7,1) NOT NULL DEFAULT 0.0,
  `p50_ttk_sec` DECIMAL(7,1) NOT NULL DEFAULT 0.0,
  `kills_classic_a` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills_midlate_b` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills_thd_4p` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills_thd_5p` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Đo độ độc quyền set 5 món',
  `rare_drops_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_457_dropped` INT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`bucket_hour`, `boss_id`),
  KEY `idx_boss_hr_boss_time` (`boss_id`, `bucket_hour`),
  KEY `idx_boss_hr_time` (`bucket_hour`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `feature_usage_daily` (
  `stat_date` DATE NOT NULL,
  `feature_key` VARCHAR(64) NOT NULL COMMENT 'VD: FEATURE_BATTLE_PASS, FEATURE_BLACK_MARKET, ...',
  `is_enabled` TINYINT(1) NOT NULL DEFAULT 0,
  `dau_eligible` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Số DAU đủ điều kiện dùng tính năng',
  `dau_users` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Số DAU thực tế tương tác >= 1 lần',
  `adoption_pct` DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  `tx_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `gold_sunk` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_sunk` INT UNSIGNED NOT NULL DEFAULT 0,
  `gem_sunk` INT UNSIGNED NOT NULL DEFAULT 0,
  `avg_session_delta_min` DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT 'So với nhóm DAU không dùng',
  `d7_retention_lift_pp` DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT 'Điểm phần trăm (+/- pp)',
  PRIMARY KEY (`stat_date`, `feature_key`),
  KEY `idx_feat_key_date` (`feature_key`, `stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `cohort_retention_summary` (
  `cohort_date` DATE NOT NULL,
  `payer_tier` ENUM('ALL','F2P','DOLPHIN','WHALE') NOT NULL DEFAULT 'ALL',
  `cohort_size` INT UNSIGNED NOT NULL DEFAULT 0,
  `d1_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d3_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d7_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d14_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d30_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `reached_15b_d7` INT UNSIGNED NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`cohort_date`, `payer_tier`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bi_alert_rules` (
  `metric_key` VARCHAR(64) NOT NULL,
  `label_vi` VARCHAR(120) NOT NULL,
  `comparator` ENUM('GT','LT','OUTSIDE_RANGE') NOT NULL DEFAULT 'GT',
  `amber_min` DECIMAL(14,3) NULL,
  `amber_max` DECIMAL(14,3) NULL,
  `red_min` DECIMAL(14,3) NULL,
  `red_max` DECIMAL(14,3) NULL,
  `cooldown_sec` INT UNSIGNED NOT NULL DEFAULT 900,
  `channel` ENUM('NONE','DISCORD','TELEGRAM','BOTH') NOT NULL DEFAULT 'BOTH',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `updated_by` VARCHAR(32) NOT NULL DEFAULT 'system',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`metric_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bi_alert_history` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `metric_key` VARCHAR(64) NOT NULL,
  `severity` ENUM('INFO','AMBER','RED') NOT NULL,
  `observed_value` DECIMAL(14,3) NOT NULL,
  `threshold_desc` VARCHAR(120) NOT NULL,
  `summary_vi` VARCHAR(255) NOT NULL,
  `suggested_action` VARCHAR(255) NOT NULL DEFAULT '',
  `dispatched_to` VARCHAR(24) NOT NULL DEFAULT 'NONE',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_bi_alert_time` (`created_at`),
  KEY `idx_bi_alert_sev_time` (`severity`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 12: CRAFTING 2.0 PITY & RECEIPT TABLES (2 TABLES — FEATURE_CRAFTING_2_0)
-- Source: docs/research/18_ENDGAME_GEAR_CRAFTING_AND_OPTIONS_SPEC.md §4.3
-- Parity verified with src/services/CraftingBatchService.java (L424, L438, L467)
-- ============================================================================

CREATE TABLE IF NOT EXISTS `crafting_pity_state` (
  `player_id` BIGINT NOT NULL,
  `system_key` VARCHAR(32) NOT NULL COMMENT 'UPG_7|UPG_8|UPG_9|UPG_10|SPL_7|SPL_8|BT4',
  `miss_count` INT NOT NULL DEFAULT 0,
  `total_attempts` INT NOT NULL DEFAULT 0,
  `updated_at` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`, `system_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `crafting_receipt_log` (
  `receipt_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `idempotency_key` VARCHAR(64) NOT NULL COMMENT 'playerId:combineType:seqMs',
  `player_id` BIGINT NOT NULL,
  `combine_type` INT NOT NULL,
  `batch_count` SMALLINT NOT NULL DEFAULT 1,
  `gold_spent` BIGINT NOT NULL DEFAULT 0,
  `gem_spent` INT NOT NULL DEFAULT 0,
  `tv_spent` INT NOT NULL DEFAULT 0,
  `input_snapshot` JSON NOT NULL,
  `output_snapshot` JSON NULL,
  `result_status` ENUM('SUCCESS','FAIL','ROLLBACK') NOT NULL,
  `created_at` BIGINT NOT NULL,
  PRIMARY KEY (`receipt_id`),
  UNIQUE KEY `uq_idemp` (`idempotency_key`),
  KEY `idx_player_time` (`player_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
