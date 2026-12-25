-- ============================================================================
-- DRAFT MIGRATION — SPRINT 7B: EVENT ENGINE 2.0 (8 TABLES) & DOC 05_*
--                              DISJOINT CODEX / PITY / WORLD BOSS ASSETS
-- ============================================================================
-- STATUS:        DRAFT ONLY (DO NOT APPLY TO PRODUCTION WITHOUT REVIEW)
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.3+ | UTF-8 (no BOM) | Idempotent
-- PREREQUISITES:
--   1. `draft_sprint6_tower_battlepass.sql` & `draft_sprint7_clanwar_codex.sql`
--      reviewed & applied (`player_reward_inbox`, `feature_flag_schedule`,
--      `web_event_state`).
--   2. Phase 0 hotfixes complete (esp. Mob.java float drop math, rate-cap
--      validator in Java EventConfigValidator, single-active-seasonal guard).
-- ID ALLOCATION (100% DISJOINT FROM LIVE DB, SPRINT 5, S6, S7 & S8):
--   - item_template: 1964-1979 (empty type=75 placeholders in dump; doc 05_!)
--   - icons used:    15652-15659 (1964-1971) & 14449-14456 (1972-1979)
--                    All 16 verified in New/data/icon/x1 & x4, 0 DB/draft collisions!
--                    (S6 uses 15623-15642; S8 uses 15643-15651.)
--   - data_badges:   30-34 (EXPLICIT PK; AUTO_INCREMENT=223!)
--   - effects used:  246, 248, 249, 252, 254 (verified DataEffect_* + x1 + x4, unused)
--   - posts:         129 (trangthai=1 HIDDEN DRAFT per events_live.php:687-692!)
-- SEMANTIC NOTE FOR IMPLEMENTERS:
--   - `1909` (S6 `Mảnh Set Hủy Diệt`) and `1964` (`05_` `Mảnh Bảo Hiểm SKH`),
--     plus `1913` (S6 `Vé Đổi Nội Tại Miễn Phí`) and `1979` (`05_` `Vé Đổi Nội Tại`)
--     are intentionally kept in disjoint slots as draft placeholders; unify to
--     one canonical item ID per mechanic before live launch.
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: `web_event_state` — 3 EVENT ENGINE 2.0 FLAGS (DEFAULT FALSE)
-- Uses JSON_MERGE_PATCH so live admin toggles are NEVER overwritten.
-- ============================================================================
UPDATE `web_event_state`
SET
  `events_json` = JSON_MERGE_PATCH(
    JSON_OBJECT(
      'FEATURE_EVENT_ENGINE_V2', false,
      'FEATURE_WEEKLY_MINI_EVENTS', false,
      'FEATURE_EVENT_AUTO_POSTS', false
    ),
    `events_json`
  ),
  `source` = 'draft_sprint7b_backfill',
  `updated_at` = NOW()
WHERE `id` = 1;

-- ============================================================================
-- SECTION 2: EVENT ENGINE 2.0 DDL (8 TABLES — from doc 07_ section 2.2)
-- Basis points (1..10000 = 0.01%..100.00%) eliminate (int) truncation bugs.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `event_definitions` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_key` VARCHAR(64) NOT NULL COMMENT 'Ex: LUNNAR_NEW_YEAR, NOEL_2027_DRAFT',
  `legacy_flag_key` VARCHAR(64) NULL COMMENT '1-1 map to EventManager.* during Strangler-Fig',
  `event_type` ENUM('SEASONAL_MAIN','SEASONAL_PARALLEL','MINI_WEEKLY','ACTIVITY_TIMED') NOT NULL,
  `title` VARCHAR(120) NOT NULL,
  `short_label` VARCHAR(40) NOT NULL DEFAULT '',
  `subtitle` VARCHAR(255) NOT NULL DEFAULT '',
  `badge_label` VARCHAR(32) NOT NULL DEFAULT '',
  `banner_path` VARCHAR(255) NOT NULL DEFAULT 'images/banner_default.png',
  `forum_post_id` INT NULL COMMENT 'Guide post ID (legacy #109..#122 or new #129+)',
  `status` ENUM('DRAFT','SCHEDULED','ACTIVE','PAUSED','ENDED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
  `priority` SMALLINT NOT NULL DEFAULT 100,
  `start_at` DATETIME NULL,
  `end_at` DATETIME NULL,
  `server_target_points` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = no server progress bar',
  `config_version` INT UNSIGNED NOT NULL DEFAULT 1,
  `ui_meta_json` JSON NULL COMMENT 'steps[], point_rules[], notes[], top_rewards[], quests[]',
  `boss_spawn_json` JSON NULL COMMENT '[{boss_id:-988, qty:1, respawn_sec:3600, maps:[105]}]',
  `rollback_snapshot_json` JSON NULL COMMENT 'Prior published snapshot for 1-click rollback',
  `updated_by` VARCHAR(50) NOT NULL DEFAULT 'system',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evdef_key` (`event_key`),
  KEY `idx_evdef_type_status` (`event_type`, `status`, `start_at`, `end_at`),
  KEY `idx_evdef_legacy` (`legacy_flag_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_drop_rules` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `source_type` ENUM('MOB','BOSS','DUNGEON','BOX') NOT NULL DEFAULT 'MOB',
  `source_filter_json` JSON NULL COMMENT '{"map_ids":[105,106,107],"boss_ids":[],"exclude_maps":[0,7,14]}',
  `drop_pool_json` JSON NOT NULL COMMENT '[{"item_id":1459,"qty_min":1,"qty_max":1,"weight":100,"options":[]}]',
  `rate_bp` SMALLINT UNSIGNED NOT NULL COMMENT '1 = 0.01%, 500 = 5.00% (validator caps MOB <= 500)',
  `apply_clover_bonus` TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Double-precision clover check, no int truncate',
  `daily_player_cap` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = unlimited/day',
  `priority` SMALLINT NOT NULL DEFAULT 100,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `note` VARCHAR(160) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_evdrop_event_src` (`event_id`, `enabled`, `source_type`),
  CONSTRAINT `fk_evdrop_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_npc_overrides` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `npc_temp_id` SMALLINT NOT NULL COMMENT 'Reuse existing NPC < 85 (Zero-Rebuild)',
  `map_id` SMALLINT NOT NULL,
  `pos_x` SMALLINT NOT NULL,
  `pos_y` SMALLINT NOT NULL,
  `override_mode` ENUM('SPAWN','MOVE','HIDE','MENU_ATTACH') NOT NULL DEFAULT 'SPAWN',
  `menu_title` VARCHAR(200) NOT NULL DEFAULT '',
  `menu_options_json` JSON NULL COMMENT 'Tabs/menu options linked to event_shop_offers',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evnpc_slot` (`event_id`, `npc_temp_id`, `map_id`),
  KEY `idx_evnpc_map` (`map_id`, `enabled`),
  CONSTRAINT `fk_evnpc_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_shop_offers` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `offer_code` VARCHAR(48) NOT NULL,
  `npc_temp_id` SMALLINT NOT NULL DEFAULT 75,
  `offer_type` ENUM('EXCHANGE','CRAFT','SHOP_GOLD','SHOP_GEM','SHOP_RUBY') NOT NULL,
  `cost_gold` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `cost_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `cost_ruby` INT UNSIGNED NOT NULL DEFAULT 0,
  `cost_items_json` JSON NULL COMMENT '[{"item_id":1459,"qty":10}]',
  `reward_items_json` JSON NOT NULL COMMENT '[{"item_id":1449,"qty_min":1,"qty_max":1,"weight":100,"bind_opt30":1}]',
  `min_empty_bag_slots` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `event_points` INT UNSIGNED NOT NULL DEFAULT 0,
  `limit_per_player` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = unlimited',
  `limit_per_day` INT UNSIGNED NOT NULL DEFAULT 0,
  `limit_server_stock` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = unlimited',
  `sold_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evshop_code` (`event_id`, `offer_code`),
  KEY `idx_evshop_npc` (`event_id`, `npc_temp_id`, `enabled`),
  CONSTRAINT `fk_evshop_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_reward_milestones` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `scope` ENUM('SERVER','PLAYER','CLAN','TOP_RANK') NOT NULL DEFAULT 'SERVER',
  `milestone_code` VARCHAR(40) NOT NULL,
  `threshold_value` INT UNSIGNED NOT NULL COMMENT 'Points threshold or max rank (1, 3, 10)',
  `title` VARCHAR(120) NOT NULL,
  `display_pct` TINYINT UNSIGNED NULL COMMENT 'Web progress bar marker (10, 25, 50, 100)',
  `giftcode_hint` VARCHAR(40) NULL,
  `reward_items_json` JSON NOT NULL COMMENT '[{"item_id":457,"qty":1,"bind_opt30":1}]',
  `reward_gold` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `reward_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `reward_ruby` INT UNSIGNED NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evms_code` (`event_id`, `milestone_code`),
  KEY `idx_evms_scope` (`event_id`, `scope`, `threshold_value`),
  CONSTRAINT `fk_evms_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_milestone_claims` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `milestone_id` INT UNSIGNED NOT NULL,
  `event_id` INT UNSIGNED NOT NULL,
  `player_id` INT NOT NULL,
  `account_id` INT NOT NULL,
  `inbox_ref_key` VARCHAR(96) NOT NULL COMMENT 'Matches player_reward_inbox.ref_key',
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evclaim_once` (`milestone_id`, `player_id`),
  KEY `idx_evclaim_event_player` (`event_id`, `player_id`),
  CONSTRAINT `fk_evclaim_ms` FOREIGN KEY (`milestone_id`) REFERENCES `event_reward_milestones` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_mini_schedule` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `schedule_name` VARCHAR(100) NOT NULL,
  `day_of_week_mask` TINYINT UNSIGNED NOT NULL COMMENT 'Bitmask: Sun=1, Mon=2..Sat=64 (Sat+Sun=65)',
  `start_time` TIME NOT NULL,
  `end_time` TIME NOT NULL,
  `multiplier_json` JSON NULL COMMENT '{"tnsm":2.0,"event_drop_bp_mult":1.2,"gold_cap_mult":1.0}',
  `auto_post_id` INT NULL,
  `valid_from` DATE NULL,
  `valid_to` DATE NULL,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `last_triggered_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  KEY `idx_evmini_active` (`enabled`, `valid_from`, `valid_to`),
  CONSTRAINT `fk_evmini_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `event_audit_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_key` VARCHAR(64) NOT NULL,
  `action` ENUM('DRAFT_SAVE','VALIDATE_FAIL','PUBLISH','ROLLBACK','PAUSE','AUTO_START','AUTO_END','MINI_TRIGGER') NOT NULL,
  `actor` VARCHAR(50) NOT NULL,
  `config_version` INT UNSIGNED NOT NULL DEFAULT 0,
  `diff_json` JSON NULL,
  `error_code` VARCHAR(64) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_evaudit_key_time` (`event_key`, `created_at`),
  KEY `idx_evaudit_action_time` (`action`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Safe sample row: NOEL_2027_DRAFT (status='DRAFT', NOT ACTIVE until admin publish!)
INSERT INTO `event_definitions`
  (`event_key`, `legacy_flag_key`, `event_type`, `title`, `short_label`, `subtitle`, `badge_label`, `banner_path`, `forum_post_id`, `status`, `priority`, `start_at`, `end_at`, `server_target_points`, `config_version`, `ui_meta_json`, `boss_spawn_json`, `updated_by`)
VALUES (
  'NOEL_2027_DRAFT',
  'CHRISTMAS',
  'SEASONAL_MAIN',
  '[DRAFT] Giáng Sinh 2027 — Đại Hội Bông Tuyết',
  'Giáng Sinh',
  'Cấu hình mẫu Event Engine 2.0 (chưa kích hoạt)',
  'Noel',
  'images/bannerNoelQ.png',
  109,
  'DRAFT',
  100,
  '2027-12-01 00:00:00',
  '2027-12-31 23:59:59',
  200000,
  1,
  '{"notes":["Mau DRAFT - status=DRAFT, khong anh huong server live"]}',
  '[{"boss_id":-75,"qty":30,"respawn_sec":300,"maps":[]}]',
  'draft_sprint7b'
)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `subtitle` = VALUES(`subtitle`),
  `status` = 'DRAFT',
  `ui_meta_json` = VALUES(`ui_meta_json`),
  `boss_spawn_json` = VALUES(`boss_spawn_json`);

-- ============================================================================
-- SECTION 3: RECONCILED DISJOINT `item_template` 1964-1979 (FROM DOC 05_!)
-- Existing dump rows 1964-1979 are empty placeholders (TYPE=75, NAME='', icon_id=0).
-- Icons: 15652-15659 (1964-1971) & 14449-14456 (1972-1979) — verified x1+x4, 0 collisions!
-- Note: description column is varchar(75).
-- ============================================================================
INSERT INTO `item_template` (`id`,`TYPE`,`gender`,`NAME`,`description`,`level`,`icon_id`,`part`,`is_up_to_up`,`power_require`,`gold`,`gem`,`head`,`body`,`leg`) VALUES
  (1964,27,3,'Mảnh Bảo Hiểm SKH','[DRAFT 05_] Đổi 25:1 rương SKH chọn món (opt 30)',0,15652,-1,1,0,0,0,-1,-1,-1),
  (1965,27,3,'Mảnh Bảo Hiểm BT4','Nhận khi nâng BT4 xịt; tích 10 mảnh bảo hiểm BT4',0,15653,-1,1,0,0,0,-1,-1,-1),
  (1966,27,3,'Mảnh Tinh Luyện +10','Nhận khi đập +7..+10 xịt; đổi Đá +10/Đá bảo vệ',0,15654,-1,1,0,0,0,-1,-1,-1),
  (1967,27,3,'Mảnh Thiên Sứ Tái Chế','Tái chế mảnh ĐTS thừa (1955-1959) đổi chéo 3:1',0,15655,-1,1,0,0,0,-1,-1,-1),
  (1968,27,3,'Rương Đại Chiến (Đồng)','Thưởng Tier 1 World Boss Liên Khu (khóa)',0,15656,-1,1,0,0,0,-1,-1,-1),
  (1969,27,3,'Rương Đại Chiến (Bạc)','Thưởng Tier 2 World Boss Liên Khu (khóa)',0,15657,-1,1,0,0,0,-1,-1,-1),
  (1970,27,3,'Rương Đại Chiến (Vàng)','Thưởng Tier 3 World Boss Liên Khu (khóa)',0,15658,-1,1,0,0,0,-1,-1,-1),
  (1971,27,3,'Rương Đại Chiến (Huyền Thoại)','Thưởng Tier 4 / Top 10 World Boss (khóa)',0,15659,-1,1,0,0,0,-1,-1,-1),
  (1972,27,3,'Hộp Trở Về Chiến Binh','Quà Comeback offline 7-13 ngày (khóa GD, opt 30)',0,14449,-1,1,0,0,0,-1,-1,-1),
  (1973,27,3,'Hộp Huyền Thoại Tái Xuất','Quà Comeback offline >=14 ngày (khóa GD, opt 30)',0,14450,-1,1,0,0,0,-1,-1,-1),
  (1974,27,3,'Mồi Câu Vũ Trụ','Dùng cho Minigame Câu Cá Nhóm phi cờ bạc',0,14451,-1,1,0,0,0,-1,-1,-1),
  (1975,27,3,'Vé Học Giả Vũ Trụ','Đổi thưởng từ Đố Vui Vũ Trụ / Guild Trivia',0,14452,-1,1,0,0,0,-1,-1,-1),
  (1976,27,3,'Bản Đồ Kho Báu Co-Op','Kích hoạt Săn Kho Báu Nhóm 2-5 người',0,14453,-1,1,0,0,0,-1,-1,-1),
  (1977,27,3,'Xu Sưu Tập Codex','Tiền tệ mốc Sổ Sưu Tập Codex & tách thẻ Radar',0,14454,-1,1,0,0,0,-1,-1,-1),
  (1978,27,3,'Lệnh Bài Tiền Bối (Prestige)','Chứng nhận điểm mùa giải dùng tại Shop Mùa',0,14455,-1,1,0,0,0,-1,-1,-1),
  (1979,27,3,'Vé Đổi Nội Tại (Dự phòng 05_)','[DRAFT 05_] Dùng mở lại nội tại; đồng bộ với 1913',0,14456,-1,1,0,0,0,-1,-1,-1)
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
-- SECTION 4: `data_badges` IDs 30-34 (DOC 05_ — EXPLICIT PK! AUTO_INCREMENT=223)
-- Disjoint verified DataEffect_* + x1 + x4: 246, 248, 249, 252, 254.
-- Note: data_badges.NAME is utf8mb3 (NO 4-byte emoji!).
-- ============================================================================
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (30, 246, 0, 'Nhà Sưu Tầm Vũ Trụ', '[{"param":8,"id":50},{"param":8,"id":77},{"param":8,"id":103},{"param":30,"id":93}]'),
  (31, 248, 0, 'Chiến Thần Liên Khu', '[{"param":10,"id":50},{"param":30,"id":93}]'),
  (32, 249, 0, 'Huyền Thoại Mùa Giải', '[{"param":10,"id":77},{"param":10,"id":103},{"param":5,"id":5},{"param":30,"id":93}]'),
  (33, 252, 0, 'Học Giả Vũ Trụ', '[{"param":5,"id":101},{"param":5,"id":108},{"param":30,"id":93}]'),
  (34, 254, 0, 'Vua Câu Cá & Kho Báu', '[{"param":10,"id":77},{"param":10,"id":103},{"param":30,"id":93}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- ============================================================================
-- SECTION 5: DRAFT FORUM POST #129 (trangthai=1 HIDDEN per events_live.php:687-692!)
-- NEVER touches #124-#128.
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES
  (
    129,
    '[DRAFT SPRINT 7B] Event Engine 2.0, Lịch LiveOps 6 Tháng (2027) & Sổ Sưu Tập Codex',
    '## 1. Event Engine 2.0 (Sự Kiện Động Cấu Hình Qua DB)\n- Chuyển đổi dần các nhánh cứng trong `EventManager` sang **8 bảng động** (`event_definitions`, `event_drop_rules`, `event_npc_overrides`, `event_shop_offers`, `event_reward_milestones`, `event_milestone_claims`, `event_mini_schedule`, `event_audit_logs`).\n- Tỷ lệ rơi dùng **basis points nguyên `1..10000`** (`0.01%–100.00%`), loại bỏ lỗi cắt phần nguyên `(int)`.\n- Bộ kiểm tra phía server chặn cứng: cấm `457` rơi từ quái thường, trần `rate_bp <= 500`/rule (`<= 1500`/map), giá bán `457 >= 37M`, tự động khóa `opt 30` cho thưởng sự kiện.\n\n---\n\n## 2. Lịch LiveOps 6 Tháng (01–06/2027, 26 Tuần)\n- Kết hợp các lễ hội lớn (**Tết Đinh Mùi 06/02**, **Valentine 14/02**, **8/3**, **Giỗ Tổ 16/04**, **30/4–1/5**, **Mùa Hè 01/06**) với **7 Mini-Event xoay vòng hàng tuần**.\n\n---\n\n## 3. Tài Nguyên `05_` Độc Quyền (Zero Collision)\n- Vật phẩm **`1964–1979`** (icon **`15652–15659`** & **`14449–14456`** đủ `x1+x4`).\n- Danh hiệu **`#30–#34`** (hiệu ứng **`246, 248, 249, 252, 254`** đủ `x1+x4`).',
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
