-- ============================================================================
-- SPRINT 6 MIGRATION — PHASE 0 SYNC, BATTLE PASS 30D, RETENTION,
--                             ENDLESS TOWER 100F & BADGES (#10-11, #20-24)
-- ============================================================================
-- STATUS:        PROMOTED (REVIEWED; BACKUP DB BEFORE APPLYING; ALL 9 FLAGS FALSE)
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.3+ | UTF-8 (no BOM) | Idempotent
-- PREREQUISITES:
--   1. Backup live DB (full mysqldump).
--   2. Re-apply `scripts/sprint5_expansion_all.sql` (section 3) FIRST so
--      Sprint 5 items 1990, 1991, 1993, 1930-1932 (BT4), 1940-1959 (DTS) are intact.
--   3. Complete Phase 0 Java/PHP hotfixes (see docs/research/00_* section 1).
--   4. Copy `data/map/tile_map_data/{193,195,196}` to `New/data/map/tile_map_data/`.
-- ID ALLOCATION (ZERO COLLISION):
--   - item_template: 1905-1920, 1994-1997 (currently empty type=75 placeholders in dump)
--                    Reuses existing item 1835 (Ve nhiem vu thang Vip) for BP VIP.
--                    NEVER touches 1896-1904 (live VPS items), 1930-1932, 1940-1959, 1960.
--   - icons used:    15623-15642 (verified present in New/data/icon/x1 & x4, 0 DB refs)
--   - map_template:  167, 169-173 (tile_map_data & item_bg_map_data verified on disk)
--   - data_badges:   10, 11, 20, 21, 22, 23, 24 (EXPLICIT PK; AUTO_INCREMENT=223!)
--   - effects used:  231-237 (verified DataEffect_* + x1 + x4, unused)
--   - posts:         126 (trangthai=1 HIDDEN DRAFT per events_live.php:687-692; NEVER touches #124 or #125)
-- NOTE ON TABLE NAMES:
--   `tower_progress` / `tower_weekly_rank` correspond to the Endless Tower
--   spec (`endless_tower_progress` / `endless_tower_leaderboard` in doc 01).
--   `daily_quest_progress` / `wheel_spin_log` correspond to doc 04 Retention.
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: PHASE 0 `web_event_state` BACKFILL (5 missing flags from #117)
-- Uses JSON_MERGE_PATCH(defaults, existing) so live admin toggles are NOT overwritten.
-- ============================================================================
INSERT INTO `web_event_state` (`id`, `events_json`, `source`, `updated_at`)
VALUES (
  1,
  JSON_OBJECT(
    'LUNNAR_NEW_YEAR', false,
    'INTERNATIONAL_WOMANS_DAY', false,
    'CHRISTMAS', true,
    'HALLOWEEN', false,
    'HUNG_VUONG', false,
    'TRUNG_THU', false,
    'SUMMER_EVENT', false,
    'VU_LAN_FOOD_EVENT', false,
    'VALENTINE_EVENT', false,
    'KOL_QUEST_EVENT', false,
    'FREE_GEM_DAILY_EVENT', true,
    'TOP_UP', false,
    'BLACK_BALL_WAR', true,
    'MABU_12H_EVENT', true,
    'MABU_14H_EVENT', true,
    'GOLDEN_FRIEZA_21H', true,
    'HIRUDEGARN_EVENT', true,
    'NGOC_RONG_NAMEC', true,
    'SHENRON_EVENT', true,
    'MARTIAL_ARTS_TOURNAMENT', true,
    'MINIGAME_LUCKY', true,
    'MINI_BOSS_EVENT', true,
    'FEATURE_UPGRADE_PLUS_10', false,
    'FEATURE_NEW_MAPS_193_200', true,
    'FEATURE_MAP_197_OXY', true,
    'FEATURE_MAPS_195_196', true,
    'FEATURE_BT4', false,
    'FEATURE_DAI_THIEN_SU', false,
    'FEATURE_BATTLE_PASS', false,
    'FEATURE_RETENTION_HUB', false,
    'FEATURE_DAILY_CHECKIN', false,
    'FEATURE_LUCKY_WHEEL', false,
    'FEATURE_BOSS_RADAR', false,
    'FEATURE_OPS_WEBHOOK', false,
    'FEATURE_FLAG_SCHEDULER', false,
    'FEATURE_ENDLESS_TOWER', false,
    'FEATURE_CMD120_EXT', false
  ),
  'sprint6_seed',
  NOW()
)
ON DUPLICATE KEY UPDATE
  `events_json` = JSON_MERGE_PATCH(
    JSON_OBJECT(
      'FEATURE_NEW_MAPS_193_200', true,
      'FEATURE_MAP_197_OXY', true,
      'FEATURE_MAPS_195_196', true,
      'FEATURE_BT4', false,
      'FEATURE_DAI_THIEN_SU', false,
      'FEATURE_BATTLE_PASS', false,
      'FEATURE_RETENTION_HUB', false,
      'FEATURE_DAILY_CHECKIN', false,
      'FEATURE_LUCKY_WHEEL', false,
      'FEATURE_BOSS_RADAR', false,
      'FEATURE_OPS_WEBHOOK', false,
      'FEATURE_FLAG_SCHEDULER', false,
      'FEATURE_ENDLESS_TOWER', false,
      'FEATURE_CMD120_EXT', false
    ),
    `events_json`
  ),
  `source` = 'sprint6_backfill',
  `updated_at` = NOW();

-- ============================================================================
-- SECTION 2: CORE INFRASTRUCTURE TABLES
--   player_reward_inbox, feature_flag_schedule,
--   security_audit_logs, player_suspicion_scores
-- ============================================================================
CREATE TABLE IF NOT EXISTS `player_reward_inbox` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `source` ENUM('BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','TOWER','EVENT','ADMIN') NOT NULL,
  `ref_key` VARCHAR(96) NOT NULL COMMENT 'Global idempotency key across Web & Game',
  `title` VARCHAR(120) NOT NULL,
  `item_id` INT NOT NULL DEFAULT -1,
  `qty` INT NOT NULL DEFAULT 0,
  `options_json` TEXT NULL COMMENT 'JSON [[opt_id,param],...]',
  `reward_gold` BIGINT NOT NULL DEFAULT 0,
  `reward_gem` INT NOT NULL DEFAULT 0,
  `reward_ruby` INT NOT NULL DEFAULT 0,
  `reward_spin` INT NOT NULL DEFAULT 0,
  `status` ENUM('PENDING','PROCESSING','CLAIMED','EXPIRED') NOT NULL DEFAULT 'PENDING',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` DATETIME NULL,
  `claimed_at` DATETIME NULL,
  `error_msg` VARCHAR(255) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_inbox_ref` (`ref_key`),
  KEY `idx_inbox_player_status` (`player_id`, `status`),
  KEY `idx_inbox_acc_status` (`account_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `feature_flag_schedule` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `flag_key` VARCHAR(64) NOT NULL,
  `target_value` TINYINT(1) NOT NULL,
  `run_at` DATETIME NOT NULL,
  `repeat_rule` ENUM('NONE','DAILY','WEEKLY') NOT NULL DEFAULT 'NONE',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `last_run_at` DATETIME NULL,
  `created_by` VARCHAR(32) NOT NULL DEFAULT 'Admin',
  `note` VARCHAR(255) NOT NULL DEFAULT '',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ffs_due` (`enabled`, `run_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `security_audit_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NULL,
  `player_id` INT NULL,
  `ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `category` VARCHAR(32) NOT NULL COMMENT 'RATE_LIMIT,SPEEDHACK,TRADE,CONSIGN,HEARTBEAT,DOUBLE_CLAIM,REFERRAL',
  `severity` ENUM('INFO','WARN','HIGH','CRITICAL') NOT NULL DEFAULT 'INFO',
  `cmd_id` SMALLINT NULL,
  `detail_json` TEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sec_severity_time` (`severity`, `created_at`),
  KEY `idx_sec_player_time` (`player_id`, `created_at`),
  KEY `idx_sec_cat_time` (`category`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_suspicion_scores` (
  `player_id` INT NOT NULL,
  `account_id` INT NOT NULL,
  `risk_score` INT UNSIGNED NOT NULL DEFAULT 0,
  `speed_strikes` INT UNSIGNED NOT NULL DEFAULT 0,
  `packet_strikes` INT UNSIGNED NOT NULL DEFAULT 0,
  `econ_strikes` INT UNSIGNED NOT NULL DEFAULT 0,
  `heartbeat_misses` INT UNSIGNED NOT NULL DEFAULT 0,
  `last_flag_reason` VARCHAR(120) NOT NULL DEFAULT '',
  `last_flagged_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`player_id`),
  KEY `idx_sus_score` (`risk_score` DESC),
  KEY `idx_sus_account` (`account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 3: RESERVED `item_template` 1905-1920, 1994-1997 (BP / RETENTION / TOWER / BADGES)
-- Existing dump rows 1905-1929 and 1994-1997 are empty placeholders (TYPE=75, NAME='', icon_id=0).
-- Live VPS items 1896-1904 are NEVER touched by this script.
-- Icons 15623-15642 verified present in BOTH New/data/icon/x1 and x4 (0 DB refs).
-- Note: description column is varchar(75).
-- ============================================================================
INSERT INTO `item_template` (`id`,`TYPE`,`gender`,`NAME`,`description`,`level`,`icon_id`,`part`,`is_up_to_up`,`power_require`,`gold`,`gem`,`head`,`body`,`leg`) VALUES
  (1994,27,3,'Rương Hộ Chiếu I','Mở nhận nguyên liệu Battle Pass cơ bản (khóa)',0,15623,-1,1,0,0,0,-1,-1,-1),
  (1995,27,3,'Rương Hộ Chiếu II','Mở nhận mảnh nâng cấp Battle Pass hiếm (khóa)',0,15624,-1,1,0,0,0,-1,-1,-1),
  (1996,27,3,'Rương Hộ Chiếu VIP','Rương mốc đặc biệt nhánh VIP mùa 1 (khóa)',0,15625,-1,1,0,0,0,-1,-1,-1),
  (1997,27,3,'Thẻ +250 XP Hộ Chiếu','Dùng cộng 250 XP Battle Pass mùa hiện tại',0,15626,-1,1,0,0,0,-1,-1,-1),
  (1905,27,3,'Thẻ +1000 XP Hộ Chiếu','Dùng cộng 1000 XP Battle Pass mùa hiện tại',0,15627,-1,1,0,0,0,-1,-1,-1),
  (1906,27,3,'Vé Vòng Quay Minh Bạch','Dùng quy đổi +1 lượt quay trên Web Portal',0,15628,-1,1,0,0,0,-1,-1,-1),
  (1907,27,3,'Rương Điểm Danh 7 Ngày','Thưởng tích lũy điểm danh tuần (khóa)',0,15629,-1,1,0,0,0,-1,-1,-1),
  (1908,27,3,'Rương Điểm Danh 30 Ngày','Thưởng tích lũy điểm danh tháng (khóa)',0,15630,-1,1,0,0,0,-1,-1,-1),
  (1909,27,3,'Mảnh Set Hủy Diệt','Tích 25 mảnh đổi 1 món SKH Thần Hủy Diệt',0,15631,-1,1,0,0,0,-1,-1,-1),
  (1910,27,3,'Rương Chọn SKH Hủy Diệt','Mở chọn 1 món Set Thần Hủy Diệt theo hành tinh',0,15632,-1,1,0,0,0,-1,-1,-1),
  (1911,27,3,'Xu Danh Dự Tháp','Tiền thưởng Tháp Vô Tận dùng đổi shop danh dự',0,15633,-1,1,0,0,0,-1,-1,-1),
  (1912,27,3,'Vé Vào Tháp Vô Tận','Cộng thêm 1 lượt vượt Tháp Vô Tận trong ngày',0,15634,-1,1,0,0,0,-1,-1,-1),
  (1913,27,3,'Vé Đổi Nội Tại Miễn Phí','Dùng mở lại nội tại tại Whis/Quy Lão 1 lần',0,15635,-1,1,0,0,0,-1,-1,-1),
  (1914,27,3,'Huy Hiệu Chiến Binh Bền Bỉ','Kích hoạt danh hiệu #10 (7/30 ngày)',0,15636,-1,0,0,0,0,-1,-1,-1),
  (1915,27,3,'Huy Hiệu Tri Kỷ','Kích hoạt danh hiệu #11 (sự kiện mời bạn)',0,15637,-1,0,0,0,0,-1,-1,-1),
  (1916,27,3,'Huy Hiệu Thợ Săn Tháp','Kích hoạt danh hiệu #20 (vượt tầng 50 Tháp)',0,15638,-1,0,0,0,0,-1,-1,-1),
  (1917,27,3,'Huy Hiệu Bá Chủ Tháp','Kích hoạt danh hiệu #21 (vượt tầng 100 Tháp)',0,15639,-1,0,0,0,0,-1,-1,-1),
  (1918,27,3,'Huy Hiệu Sưu Tầm Thẻ','Kích hoạt danh hiệu #22 (thẻ Radar)',0,15640,-1,0,0,0,0,-1,-1,-1),
  (1919,27,3,'Huy Hiệu Hộ Chiếu S1','Kích hoạt danh hiệu #23 (đạt Lv30 Hộ Chiếu S1)',0,15641,-1,0,0,0,0,-1,-1,-1),
  (1920,27,3,'Huy Hiệu Tiên Phong','Kích hoạt danh hiệu #24 (chiến binh mùa đầu)',0,15642,-1,0,0,0,0,-1,-1,-1)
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
-- SECTION 4: BATTLE PASS 30 DAYS (Hộ Chiếu Chiến Binh)
-- Uses existing item 1835 ('Vé nhiệm vụ tháng Vip') as VIP unlock ticket.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `bp_season` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(32) NOT NULL COMMENT 'Ex: BP-2027-01',
  `name` VARCHAR(100) NOT NULL,
  `start_at` DATETIME NOT NULL,
  `end_at` DATETIME NOT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 0,
  `vip_price_vnd` INT UNSIGNED NOT NULL DEFAULT 100000,
  `vip_ticket_item_id` INT NOT NULL DEFAULT 1835,
  `max_level` SMALLINT UNSIGNED NOT NULL DEFAULT 30,
  `xp_per_level` INT UNSIGNED NOT NULL DEFAULT 1000,
  `daily_mob_xp_cap` INT UNSIGNED NOT NULL DEFAULT 400,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_bp_code` (`code`),
  KEY `idx_bp_active` (`is_active`, `start_at`, `end_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_reward_config` (
  `season_id` INT UNSIGNED NOT NULL,
  `level` SMALLINT UNSIGNED NOT NULL,
  `track` ENUM('FREE','VIP') NOT NULL,
  `label` VARCHAR(100) NOT NULL,
  `item_id` INT NOT NULL DEFAULT -1,
  `qty` INT NOT NULL DEFAULT 0,
  `options_json` TEXT NULL,
  `reward_gold` BIGINT NOT NULL DEFAULT 0,
  `reward_gem` INT NOT NULL DEFAULT 0,
  `reward_ruby` INT NOT NULL DEFAULT 0,
  `reward_spin` INT NOT NULL DEFAULT 0,
  `icon_id` INT NOT NULL DEFAULT -1,
  PRIMARY KEY (`season_id`, `level`, `track`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_progress` (
  `season_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `xp` INT UNSIGNED NOT NULL DEFAULT 0,
  `level` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `is_vip` TINYINT(1) NOT NULL DEFAULT 0,
  `vip_unlocked_at` DATETIME NULL,
  `vip_unlock_source` ENUM('VND','ITEM_1835','ADMIN') NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`season_id`, `account_id`),
  KEY `idx_bp_prog_level` (`season_id`, `level`, `xp`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_claim_ledger` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `season_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `level` SMALLINT UNSIGNED NOT NULL,
  `track` ENUM('FREE','VIP') NOT NULL,
  `source` ENUM('WEB','GAME') NOT NULL,
  `status` ENUM('PENDING_MAIL','DELIVERED','FAILED') NOT NULL DEFAULT 'PENDING_MAIL',
  `idempotency_key` VARCHAR(96) NOT NULL,
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `delivered_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_bp_claim` (`season_id`, `account_id`, `level`, `track`),
  UNIQUE KEY `uq_bp_idem` (`idempotency_key`),
  KEY `idx_bp_claim_acc` (`account_id`, `season_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_xp_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `season_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `source` ENUM('CHECKIN','MOB_DAILY','QUEST_DAILY','QUEST_WEEKLY','BOSS_ENDGAME','KOL','ITEM_XP','ADMIN') NOT NULL,
  `xp_delta` INT NOT NULL,
  `ref_date` DATE NOT NULL,
  `ref_key` VARCHAR(96) NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_bp_xp_ref` (`ref_key`),
  KEY `idx_bp_xp_daily` (`season_id`, `account_id`, `source`, `ref_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed Season 1 (is_active=0 by default until FEATURE_BATTLE_PASS is flipped on)
INSERT INTO `bp_season` (`id`, `code`, `name`, `start_at`, `end_at`, `is_active`, `vip_price_vnd`, `vip_ticket_item_id`, `max_level`, `xp_per_level`, `daily_mob_xp_cap`)
VALUES (1, 'BP-2027-S1', 'Hộ Chiếu Chiến Binh — Mùa 1', '2027-01-01 00:00:00', '2027-01-31 23:59:59', 0, 100000, 1835, 30, 1000, 400)
ON DUPLICATE KEY UPDATE
  `name` = VALUES(`name`),
  `vip_ticket_item_id` = VALUES(`vip_ticket_item_id`),
  `max_level` = VALUES(`max_level`),
  `xp_per_level` = VALUES(`xp_per_level`),
  `daily_mob_xp_cap` = VALUES(`daily_mob_xp_cap`);

-- Seed Season 1 FREE & VIP 30-level track (S2b calibrated — non-tradable opt 30 where applicable)
INSERT INTO `bp_reward_config` (`season_id`,`level`,`track`,`label`,`item_id`,`qty`,`options_json`,`reward_gold`,`reward_gem`,`reward_ruby`,`reward_spin`,`icon_id`) VALUES
  (1, 1,'FREE','50M Vàng',-1,0,NULL,50000000,0,0,0,-1),
  (1, 1,'VIP','Rương Hộ Chiếu I x1',1994,1,'[[30,1]]',0,0,0,0,15623),
  (1, 2,'FREE','10 Ngọc xanh',-1,0,NULL,0,10,0,0,-1),
  (1, 2,'VIP','Mảnh Set Hủy Diệt x2',1909,2,'[[30,1]]',0,0,0,0,15631),
  (1, 3,'FREE','60M Vàng',-1,0,NULL,60000000,0,0,0,-1),
  (1, 3,'VIP','1 Vé Vòng Quay',1906,1,'[[30,1]]',0,0,0,1,15628),
  (1, 4,'FREE','15 Ngọc xanh',-1,0,NULL,0,15,0,0,-1),
  (1, 4,'VIP','Mảnh Set Hủy Diệt x2',1909,2,'[[30,1]]',0,0,0,0,15631),
  (1, 5,'FREE','20 Ngọc + 1 Lượt quay',-1,0,NULL,0,20,0,1,-1),
  (1, 5,'VIP','Rương Hộ Chiếu II x1 + 2 Lượt quay',1995,1,'[[30,1]]',0,0,0,2,15624),
  (1, 6,'FREE','70M Vàng',-1,0,NULL,70000000,0,0,0,-1),
  (1, 6,'VIP','Mảnh Set Hủy Diệt x2',1909,2,'[[30,1]]',0,0,0,0,15631),
  (1, 7,'FREE','15 Ngọc xanh',-1,0,NULL,0,15,0,0,-1),
  (1, 7,'VIP','Vé Đổi Nội Tại x1',1913,1,'[[30,1]]',0,0,0,0,15635),
  (1, 8,'FREE','80M Vàng',-1,0,NULL,80000000,0,0,0,-1),
  (1, 8,'VIP','Mảnh Set Hủy Diệt x3',1909,3,'[[30,1]]',0,0,0,0,15631),
  (1, 9,'FREE','20 Ngọc xanh',-1,0,NULL,0,20,0,0,-1),
  (1, 9,'VIP','Rương Hộ Chiếu I x2',1994,2,'[[30,1]]',0,0,0,0,15623),
  (1,10,'FREE','30 Ngọc + 1 Lượt quay',-1,0,NULL,0,30,0,1,-1),
  (1,10,'VIP','Thỏi vàng khóa x1 + 2 Lượt quay',457,1,'[[30,1]]',0,0,0,2,-1),
  (1,11,'FREE','90M Vàng',-1,0,NULL,90000000,0,0,0,-1),
  (1,11,'VIP','Mảnh Set Hủy Diệt x3',1909,3,'[[30,1]]',0,0,0,0,15631),
  (1,12,'FREE','20 Ngọc xanh',-1,0,NULL,0,20,0,0,-1),
  (1,12,'VIP','Vé Vào Tháp Vô Tận x2',1912,2,'[[30,1]]',0,0,0,0,15634),
  (1,13,'FREE','100M Vàng',-1,0,NULL,100000000,0,0,0,-1),
  (1,13,'VIP','Mảnh Set Hủy Diệt x3',1909,3,'[[30,1]]',0,0,0,0,15631),
  (1,14,'FREE','25 Ngọc xanh',-1,0,NULL,0,25,0,0,-1),
  (1,14,'VIP','Rương Hộ Chiếu II x1',1995,1,'[[30,1]]',0,0,0,0,15624),
  (1,15,'FREE','50 Ngọc + 1 Lượt quay',-1,0,NULL,0,50,0,1,-1),
  (1,15,'VIP','Rương Hộ Chiếu VIP x1 + 3 Lượt quay',1996,1,'[[30,1]]',0,0,0,3,15625),
  (1,16,'FREE','110M Vàng',-1,0,NULL,110000000,0,0,0,-1),
  (1,16,'VIP','Mảnh Set Hủy Diệt x3',1909,3,'[[30,1]]',0,0,0,0,15631),
  (1,17,'FREE','25 Ngọc xanh',-1,0,NULL,0,25,0,0,-1),
  (1,17,'VIP','Vé Đổi Nội Tại x1',1913,1,'[[30,1]]',0,0,0,0,15635),
  (1,18,'FREE','120M Vàng',-1,0,NULL,120000000,0,0,0,-1),
  (1,18,'VIP','Mảnh Set Hủy Diệt x4',1909,4,'[[30,1]]',0,0,0,0,15631),
  (1,19,'FREE','30 Ngọc xanh',-1,0,NULL,0,30,0,0,-1),
  (1,19,'VIP','Rương Hộ Chiếu II x1',1995,1,'[[30,1]]',0,0,0,0,15624),
  (1,20,'FREE','Rương Hộ Chiếu I x1 + 1 Lượt quay',1994,1,'[[30,1]]',0,0,0,1,15623),
  (1,20,'VIP','Rương Hộ Chiếu VIP x1 + 3 Lượt quay',1996,1,'[[30,1]]',0,0,0,3,15625),
  (1,21,'FREE','130M Vàng',-1,0,NULL,130000000,0,0,0,-1),
  (1,21,'VIP','Mảnh Set Hủy Diệt x4',1909,4,'[[30,1]]',0,0,0,0,15631),
  (1,22,'FREE','35 Ngọc xanh',-1,0,NULL,0,35,0,0,-1),
  (1,22,'VIP','Vé Vào Tháp Vô Tận x3',1912,3,'[[30,1]]',0,0,0,0,15634),
  (1,23,'FREE','140M Vàng',-1,0,NULL,140000000,0,0,0,-1),
  (1,23,'VIP','Mảnh Set Hủy Diệt x4',1909,4,'[[30,1]]',0,0,0,0,15631),
  (1,24,'FREE','40 Ngọc xanh',-1,0,NULL,0,40,0,0,-1),
  (1,24,'VIP','Rương Hộ Chiếu II x2',1995,2,'[[30,1]]',0,0,0,0,15624),
  (1,25,'FREE','Mảnh Set Hủy Diệt x5 + 100 Ngọc',1909,5,'[[30,1]]',0,100,0,0,15631),
  (1,25,'VIP','Mảnh Set Hủy Diệt x10 + Đá +10 x1',1960,1,'[[30,1]]',0,0,0,2,10195),
  (1,26,'FREE','150M Vàng',-1,0,NULL,150000000,0,0,0,-1),
  (1,26,'VIP','Mảnh Set Hủy Diệt x5',1909,5,'[[30,1]]',0,0,0,0,15631),
  (1,27,'FREE','45 Ngọc xanh',-1,0,NULL,0,45,0,0,-1),
  (1,27,'VIP','Vé Đổi Nội Tại x2',1913,2,'[[30,1]]',0,0,0,0,15635),
  (1,28,'FREE','150M Vàng',-1,0,NULL,150000000,0,0,0,-1),
  (1,28,'VIP','Thỏi vàng khóa x2',457,2,'[[30,1]]',0,0,0,0,-1),
  (1,29,'FREE','50 Ngọc xanh',-1,0,NULL,0,50,0,0,-1),
  (1,29,'VIP','Rương Hộ Chiếu VIP x1',1996,1,'[[30,1]]',0,0,0,0,15625),
  (1,30,'FREE','Huy Hiệu Hộ Chiếu S1 + 150 Ngọc + 3 Quay',1919,1,'[[30,1],[93,30]]',0,150,0,3,15641),
  (1,30,'VIP','Rương Chọn SKH Hủy Diệt x1 + 5 Quay',1910,1,'[[30,1]]',0,200,0,5,15632)
ON DUPLICATE KEY UPDATE
  `label` = VALUES(`label`),
  `item_id` = VALUES(`item_id`),
  `qty` = VALUES(`qty`),
  `options_json` = VALUES(`options_json`),
  `reward_gold` = VALUES(`reward_gold`),
  `reward_gem` = VALUES(`reward_gem`),
  `reward_ruby` = VALUES(`reward_ruby`),
  `reward_spin` = VALUES(`reward_spin`),
  `icon_id` = VALUES(`icon_id`);

-- ============================================================================
-- SECTION 5: RETENTION SUITE
--   daily_checkin_log, daily_quest_progress, wheel_spin_log,
--   referral_log, skh_pity_tracker
-- Reuses existing columns: account.luotquay, account.gioithieu, account.xacnhan_gioitheu
-- ============================================================================
CREATE TABLE IF NOT EXISTS `daily_checkin_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `month_key` CHAR(7) NOT NULL COMMENT 'YYYY-MM',
  `day_num` TINYINT UNSIGNED NOT NULL,
  `streak` SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  `ip_hash` CHAR(64) NOT NULL,
  `ua_hash` CHAR(64) NOT NULL DEFAULT '',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_checkin_day` (`account_id`, `month_key`, `day_num`),
  KEY `idx_checkin_ip_day` (`ip_hash`, `month_key`, `day_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `daily_quest_progress` (
  `account_id` INT NOT NULL,
  `quest_code` VARCHAR(40) NOT NULL COMMENT 'Ex: D_MOB_500, D_CHECKIN, W_BOSS_1, W_PVP_5',
  `scope` ENUM('DAILY','WEEKLY') NOT NULL DEFAULT 'DAILY',
  `period_key` VARCHAR(10) NOT NULL COMMENT 'YYYY-MM-DD or YYYY-Www',
  `progress` INT UNSIGNED NOT NULL DEFAULT 0,
  `target` INT UNSIGNED NOT NULL DEFAULT 1,
  `claimed_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`account_id`, `quest_code`, `period_key`),
  KEY `idx_dqp_period` (`period_key`, `scope`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `wheel_spin_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `pool_code` VARCHAR(24) NOT NULL DEFAULT 'MAIN',
  `slot_order` TINYINT UNSIGNED NOT NULL,
  `reward_label` VARCHAR(100) NOT NULL,
  `pity_counter_after` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `pity_triggered` TINYINT(1) NOT NULL DEFAULT 0,
  `rng_roll` INT UNSIGNED NOT NULL,
  `weight_sum` INT UNSIGNED NOT NULL DEFAULT 10000,
  `ip_hash` CHAR(64) NOT NULL,
  `idempotency_key` VARCHAR(96) NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_wheel_idem` (`idempotency_key`),
  KEY `idx_wheel_acc_time` (`account_id`, `created_at`),
  KEY `idx_wheel_slot_time` (`pool_code`, `slot_order`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `referral_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `referrer_account_id` INT NOT NULL,
  `referee_account_id` INT NOT NULL,
  `referrer_ip_hash` CHAR(64) NOT NULL,
  `referee_ip_hash` CHAR(64) NOT NULL,
  `status` ENUM('PENDING','QUALIFIED','REJECTED_ABUSE') NOT NULL DEFAULT 'PENDING',
  `qualified_at` DATETIME NULL,
  `reward_claimed_at` DATETIME NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_referee` (`referee_account_id`),
  KEY `idx_referrer_status` (`referrer_account_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `skh_pity_tracker` (
  `player_id` BIGINT NOT NULL,
  `set_group` VARCHAR(16) NOT NULL DEFAULT 'THD_251',
  `miss_count` INT NOT NULL DEFAULT 0,
  `shard_count` INT NOT NULL DEFAULT 0,
  `total_opened` INT NOT NULL DEFAULT 0,
  `updated_at` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`, `set_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 6: ENDLESS TOWER 100F (BossID -970..-979, Boss timer = 240s per sim #125)
-- Tables: tower_progress, tower_weekly_rank
-- Maps:   167 (Lobby), 169-172 (Wave rotations), 173 (Boss arena F10..F100)
-- All 6 maps have verified tile_map_data + item_bg_map_data in root & New/.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `tower_progress` (
  `player_id` INT NOT NULL,
  `week_key` VARCHAR(10) NOT NULL COMMENT 'YYYY-Www',
  `solo_max_floor` SMALLINT NOT NULL DEFAULT 0,
  `solo_best_ms` INT NOT NULL DEFAULT 0,
  `party_max_floor` SMALLINT NOT NULL DEFAULT 0,
  `party_best_ms` INT NOT NULL DEFAULT 0,
  `daily_runs` TINYINT NOT NULL DEFAULT 0,
  `last_run_date` DATE NULL,
  `claimed_milestones` VARCHAR(128) NOT NULL DEFAULT '',
  PRIMARY KEY (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `tower_weekly_rank` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `week_key` VARCHAR(10) NOT NULL,
  `mode` TINYINT NOT NULL COMMENT '0=Solo, 1=Party',
  `player_id` INT NOT NULL,
  `clan_id` INT NOT NULL DEFAULT -1,
  `floor` SMALLINT NOT NULL,
  `clear_ms` INT NOT NULL,
  `updated_at` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_tower_week_mode_pl` (`week_key`, `mode`, `player_id`),
  KEY `idx_tower_rank` (`week_key`, `mode`, `floor` DESC, `clear_ms` ASC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- DRAFT map_template rows for 167, 169-173 (exact 14 columns matching nro_dev_latest.sql).
-- Note: tile_id=23, bg_id=8 reused from map 168; mobs/npcs/waypoints are EMPTY
-- placeholders because wave mobs & NPC portals are spawned server-side in EndlessTowerInstance.
-- Verify safe spawn coords against tile dimensions (167/172: 45x30, 169/170: 52x20, 171: 40x26, 173: 40x20).
INSERT INTO `map_template` (`id`,`NAME`,`zones`,`max_player`,`data`,`type`,`planet_id`,`bg_type`,`tile_id`,`bg_id`,`waypoints`,`mobs`,`npcs`,`is_map_double`) VALUES
  (167,'Tháp Vô Tận — Sảnh Chờ',10,15,'[0,2,0,23,8]',0,2,0,23,8,'[]','[]','[]',0),
  (169,'Tháp Vô Tận — Tầng Khởi Nguồn',20,4,'[0,2,0,23,8]',0,2,0,23,8,'[]','[]','[]',0),
  (170,'Tháp Vô Tận — Tầng Cuồng Phong',20,4,'[0,2,0,23,8]',0,2,0,23,8,'[]','[]','[]',0),
  (171,'Tháp Vô Tận — Tầng Hắc Ám',20,4,'[0,2,0,23,8]',0,2,0,23,8,'[]','[]','[]',0),
  (172,'Tháp Vô Tận — Tầng Thử Thách',20,4,'[0,2,0,23,8]',0,2,0,23,8,'[]','[]','[]',0),
  (173,'Tháp Vô Tận — Đài Boss',20,4,'[0,2,0,23,8]',0,2,0,23,8,'[]','[]','[]',0)
ON DUPLICATE KEY UPDATE
  `NAME` = VALUES(`NAME`),
  `zones` = VALUES(`zones`),
  `max_player` = VALUES(`max_player`),
  `data` = VALUES(`data`),
  `type` = VALUES(`type`),
  `planet_id` = VALUES(`planet_id`),
  `bg_type` = VALUES(`bg_type`),
  `tile_id` = VALUES(`tile_id`),
  `bg_id` = VALUES(`bg_id`),
  `waypoints` = VALUES(`waypoints`),
  `mobs` = VALUES(`mobs`),
  `npcs` = VALUES(`npcs`),
  `is_map_double` = VALUES(`is_map_double`);

-- ============================================================================
-- SECTION 7: `data_badges` IDs 10-11, 20-24 (EXPLICIT PK! AUTO_INCREMENT=223)
-- Note: data_badges table uses charset latin1 with NAME utf8mb3 (NO 4-byte emoji!).
-- Effects 231-237 verified present in data/effdata + New/data/effect/x1 & x4 (unused).
-- idItem links to newly seeded items 1914-1920.
-- ============================================================================
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (10, 231, 1914, 'Chiến Binh Bền Bỉ', '[{"param":5,"id":50},{"param":5,"id":77},{"param":5,"id":103},{"param":30,"id":93}]'),
  (11, 232, 1915, 'Tri Kỷ', '[{"param":4,"id":50},{"param":6,"id":77},{"param":6,"id":103},{"param":30,"id":93}]'),
  (20, 233, 1916, 'Thợ Săn Tháp', '[{"param":8,"id":50},{"param":8,"id":77},{"param":8,"id":103},{"param":30,"id":93}]'),
  (21, 234, 1917, 'Bá Chủ Tháp', '[{"param":14,"id":50},{"param":14,"id":77},{"param":14,"id":103},{"param":5,"id":5},{"param":30,"id":93}]'),
  (22, 235, 1918, 'Nhà Sưu Tầm Thẻ', '[{"param":6,"id":50},{"param":6,"id":77},{"param":6,"id":103},{"param":30,"id":93}]'),
  (23, 236, 1919, 'Hộ Chiếu Mùa 1', '[{"param":10,"id":50},{"param":10,"id":77},{"param":10,"id":103},{"param":30,"id":93}]'),
  (24, 237, 1920, 'Tiên Phong', '[{"param":7,"id":50},{"param":7,"id":77},{"param":7,"id":103},{"param":30,"id":93}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- ============================================================================
-- SECTION 8: DRAFT FORUM POST #126 (trangthai=1 HIDDEN per events_live.php:687-692!)
-- Note: In this codebase, posts.trangthai = 0 is VISIBLE, 1 is HIDDEN/DRAFT!
-- NEVER overwrites #124 (Sprint 5) or #125 (SKH).
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES
  (
    126,
    '[DRAFT SPRINT 6] Hộ Chiếu Chiến Binh 30 Ngày, Điểm Danh, Vòng Quay & Tháp Vô Tận 100 Tầng',
    '## 1. Hộ Chiếu Chiến Binh (Battle Pass 30 Ngày)\n- Kéo dài **30 ngày / mùa** (30 mốc, `1.000 XP/mốc`).\n- Mở nhánh **VIP** bằng **Vé nhiệm vụ tháng Vip (`1835`)** hoặc đổi trên cổng Web.\n- Nguồn XP: Điểm danh ngày, hạ quái đầu ngày, nhiệm vụ ngày/tuần, và hạ 4 Siêu Boss Endgame.\n- **Chống nhận trùng tuyệt đối:** Mọi phần thưởng gửi qua **Hộp Thư Hợp Nhất (`player_reward_inbox`)**, kiểm tra chỗ trống hành trang trước khi trao.\n\n---\n\n## 2. Điểm Danh 30 Ngày, Nhiệm Vụ, Mời Bạn & Vòng Quay Minh Bạch\n- **Điểm danh & Nhiệm vụ ngày/tuần** đồng bộ giữa Web Portal và game.\n- **Vòng quay may mắn** công bố rõ tỷ lệ `100.00%`, sử dụng CSPRNG server-side và **bảo hiểm (Pity) lượt 50** cho Rương Chọn SKH Hủy Diệt.\n- **SKH Pity:** Theo dõi số rương mở trượt tại `skh_pity_tracker` (đề xuất Pity `15` + đổi `25` mảnh `1909` lấy `1` món).\n\n---\n\n## 3. Tháp Vô Tận 100 Tầng (Solo & Party)\n- **Bản đồ:** Sảnh chờ `167`, tầng thường `169–172`, đài Boss `173`.\n- **Cân bằng:** Timer tầng thường `180s`, **tầng Boss `240s`** (HP Boss tối đa `2.05B`, an toàn kiểu `int`).\n- **Danh hiệu mới:** `#10–#11`, `#20–#24` sử dụng hiệu ứng đã xác minh đủ `x1 + x4`.',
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
