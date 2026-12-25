-- ============================================================================
-- SPRINT 7 MIGRATION — CLAN TERRITORY WAR, WEEKLY GUILD BOSS,
--                      SEASONAL PVP ELO, COLLECTION CODEX & BADGES
-- ============================================================================
-- STATUS:        PROMOTED (REVIEWED; BACKUP DB BEFORE APPLYING; ALL FLAGS FALSE)
-- COMPATIBILITY: MySQL 8.0+ / MariaDB 10.3+ | UTF-8 (no BOM) | Idempotent
-- PREREQUISITES:
--   1. `scripts/sprint6_tower_battlepass.sql` reviewed & applied
--      (player_reward_inbox, web_event_state, security_audit_logs).
--   2. Clan & PvP Phase 0 Java fixes applied (Clan.java:408-420,494-496,
--      ClanService.java:173-206, SuperRank*.java, ThachDau.java).
--   3. **IMPORTANT MAP PREREQ:** `data/map/tile_map_data/{186,187,188}` and
--      `item_bg_map_data/{186,187,188}` DO NOT EXIST on disk yet!
--      Do NOT enable `FEATURE_CLAN_WAR` until tile/bg map files are authored
--      or cloned from an approved arena map (e.g., map 185).
-- ID ALLOCATION (ZERO COLLISION):
--   - map_template: 186, 187, 188 (DRAFT awaiting tile_map_data; reuses tile_id=42, bg_id=1)
--   - BossID (Java): -980..-986 Guild Boss 7 stages, -987 War Guardian
--   - data_badges:   25, 26, 27 (PvP) and 29 (Clan) — #28 RESERVED for Sprint 8 CS5!
--                    EXPLICIT PK required because AUTO_INCREMENT=223.
--   - effects used:  238, 239, 241, 244 (verified DataEffect_* + x1 + x4, unused)
--   - posts:         127 (trangthai=1 HIDDEN DRAFT per events_live.php:687-692; NEVER touches #123-#126)
-- NOTE ON CODEX:
--   Codex DDL below is modular and self-contained; starter entries ship with enabled=0.
-- ============================================================================
SET NAMES utf8mb4;

-- ============================================================================
-- SECTION 1: `web_event_state` SPRINT 7 FLAGS (NON-DESTRUCTIVE JSON_MERGE_PATCH)
-- ============================================================================
UPDATE `web_event_state`
SET
  `events_json` = JSON_MERGE_PATCH(
    JSON_OBJECT(
      'FEATURE_CLAN_WAR', false,
      'FEATURE_GUILD_BOSS', false,
      'FEATURE_SEASONAL_PVP', false,
      'FEATURE_CODEX', false,
      'FEATURE_WORLD_BOSS_COOP', false,
      'FEATURE_COMEBACK_BOOST', false,
      'FEATURE_TRIVIA_EVENT', false
    ),
    `events_json`
  ),
  `source` = 'sprint7_backfill',
  `updated_at` = NOW()
WHERE `id` = 1;

-- ============================================================================
-- SECTION 2: IDEMPOTENT `clan` TABLE EXTENSIONS (MySQL 8 & MariaDB safe)
-- Adds: war_points, treasury_gold, last_war_territory
-- ============================================================================
SET @db_name := DATABASE();

SET @sql_add_wp := (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE `clan` ADD COLUMN `war_points` INT NOT NULL DEFAULT 0',
    'SELECT 1'
  )
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = @db_name AND `TABLE_NAME` = 'clan' AND `COLUMN_NAME` = 'war_points'
);
PREPARE stmt_wp FROM @sql_add_wp;
EXECUTE stmt_wp;
DEALLOCATE PREPARE stmt_wp;

SET @sql_add_tg := (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE `clan` ADD COLUMN `treasury_gold` BIGINT NOT NULL DEFAULT 0',
    'SELECT 1'
  )
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = @db_name AND `TABLE_NAME` = 'clan' AND `COLUMN_NAME` = 'treasury_gold'
);
PREPARE stmt_tg FROM @sql_add_tg;
EXECUTE stmt_tg;
DEALLOCATE PREPARE stmt_tg;

SET @sql_add_lt := (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE `clan` ADD COLUMN `last_war_territory` TINYINT NOT NULL DEFAULT -1',
    'SELECT 1'
  )
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = @db_name AND `TABLE_NAME` = 'clan' AND `COLUMN_NAME` = 'last_war_territory'
);
PREPARE stmt_lt FROM @sql_add_lt;
EXECUTE stmt_lt;
DEALLOCATE PREPARE stmt_lt;

-- ============================================================================
-- SECTION 3: CLAN TERRITORY WAR & WEEKLY GUILD BOSS TABLES
-- ============================================================================
CREATE TABLE IF NOT EXISTS `clan_territory` (
  `territory_id` TINYINT NOT NULL COMMENT '0=TraiDat(186), 1=Namec(187), 2=Xayda(188)',
  `owner_clan_id` INT NOT NULL DEFAULT -1,
  `captured_at` BIGINT NOT NULL DEFAULT 0,
  `season_key` VARCHAR(10) NOT NULL DEFAULT '',
  PRIMARY KEY (`territory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `clan_war_log` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `season_key` VARCHAR(10) NOT NULL,
  `territory_id` TINYINT NOT NULL,
  `clan_id` INT NOT NULL,
  `score` INT NOT NULL DEFAULT 0,
  `kills` INT NOT NULL DEFAULT 0,
  `updated_at` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_war` (`season_key`, `territory_id`, `clan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `clan_boss_state` (
  `clan_id` INT NOT NULL,
  `week_key` VARCHAR(10) NOT NULL COMMENT 'YYYY-Www',
  `stage` TINYINT NOT NULL DEFAULT 1 COMMENT '1..7 -> BossID -980..-986',
  `phases_left` INT NOT NULL DEFAULT 9,
  `current_bar_hp` INT NOT NULL DEFAULT 2000000000 COMMENT 'int-safe <= 2.05B per bar',
  `total_dmg_dealt` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`clan_id`, `week_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `clan_boss_contrib` (
  `clan_id` INT NOT NULL,
  `week_key` VARCHAR(10) NOT NULL,
  `player_id` INT NOT NULL,
  `damage_dealt` BIGINT NOT NULL DEFAULT 0,
  `hits` INT NOT NULL DEFAULT 0,
  `daily_runs` TINYINT NOT NULL DEFAULT 0,
  `last_run_date` DATE NULL,
  `claimed_weekly` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`clan_id`, `week_key`, `player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed 3 unowned territories
INSERT INTO `clan_territory` (`territory_id`, `owner_clan_id`, `captured_at`, `season_key`) VALUES
  (0, -1, 0, '2027-S1'),
  (1, -1, 0, '2027-S1'),
  (2, -1, 0, '2027-S1')
ON DUPLICATE KEY UPDATE
  `season_key` = VALUES(`season_key`);

-- DRAFT `map_template` 186-188:
-- WARNING: `tile_map_data/{186,187,188}` & `item_bg_map_data/{186,187,188}`
-- are MISSING on disk! These rows reuse tile_id=42, bg_id=1 from map 185
-- ('Đấu trường thành cổ') as DRAFT placeholders. Copy/author real tile files
-- before flipping FEATURE_CLAN_WAR=true!
INSERT INTO `map_template` (`id`,`NAME`,`zones`,`max_player`,`data`,`type`,`planet_id`,`bg_type`,`tile_id`,`bg_id`,`waypoints`,`mobs`,`npcs`,`is_map_double`) VALUES
  (186,'[DRAFT] Lãnh Địa Trái Đất',1,50,'[0,0,0,42,0]',0,0,0,42,1,'[]','[]','[]',0),
  (187,'[DRAFT] Lãnh Địa Namếc',1,50,'[0,1,0,42,0]',0,1,0,42,1,'[]','[]','[]',0),
  (188,'[DRAFT] Lãnh Địa Xayda',1,50,'[0,2,0,42,0]',0,2,0,42,1,'[]','[]','[]',0)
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
-- SECTION 4: SEASONAL PVP ELO (SIÊU HẠNG 2.0 — reuses map 113 & Rival.java)
-- ============================================================================
CREATE TABLE IF NOT EXISTS `pvp_season_stats` (
  `season_key` VARCHAR(7) NOT NULL COMMENT 'YYYY-MM',
  `player_id` INT NOT NULL,
  `elo` INT NOT NULL DEFAULT 1000,
  `peak_elo` INT NOT NULL DEFAULT 1000,
  `wins` INT NOT NULL DEFAULT 0,
  `losses` INT NOT NULL DEFAULT 0,
  `streak` INT NOT NULL DEFAULT 0,
  `matches_today` TINYINT NOT NULL DEFAULT 0,
  `last_match_date` DATE NULL,
  `last_ranked_at` BIGINT NOT NULL DEFAULT 0,
  `claimed_weekly_key` VARCHAR(10) NOT NULL DEFAULT '',
  `claimed_season` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`season_key`, `player_id`),
  KEY `idx_elo` (`season_key`, `elo` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `pvp_match_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `season_key` VARCHAR(7) NOT NULL,
  `winner_id` INT NOT NULL,
  `loser_id` INT NOT NULL,
  `winner_elo_delta` INT NOT NULL,
  `loser_elo_delta` INT NOT NULL,
  `duration_ms` INT NOT NULL,
  `winner_ip` VARCHAR(45) NOT NULL DEFAULT '',
  `loser_ip` VARCHAR(45) NOT NULL DEFAULT '',
  `flagged` TINYINT NOT NULL DEFAULT 0,
  `created_at` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_pair_time` (`winner_id`, `loser_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- SECTION 5: COLLECTION CODEX TABLES (MODULAR; starter rows enabled=0)
-- Decoupled from `radar` & `item_template` via string keys/JSON.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `codex_entry_template` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `entry_code` VARCHAR(48) NOT NULL COMMENT 'Ex: MOB_71, BOSS_970, COSTUME_1990, RADAR_828',
  `category` ENUM('MOB','BOSS','COSTUME','RADAR','MAP','ACHIEVEMENT') NOT NULL,
  `target_ref_id` INT NOT NULL DEFAULT -1 COMMENT 'mob/boss/item/map ID for auto-tracking',
  `title` VARCHAR(120) NOT NULL,
  `description` VARCHAR(255) NOT NULL DEFAULT '',
  `target_count` INT UNSIGNED NOT NULL DEFAULT 1,
  `points` SMALLINT UNSIGNED NOT NULL DEFAULT 10,
  `bonus_opt_json` VARCHAR(255) NULL COMMENT 'Optional milestone bonus [[opt_id,param],...]',
  `rarity` ENUM('COMMON','RARE','EPIC','LEGENDARY') NOT NULL DEFAULT 'COMMON',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_codex_code` (`entry_code`),
  KEY `idx_codex_cat_ref` (`category`, `target_ref_id`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_codex_progress` (
  `player_id` INT NOT NULL,
  `entry_id` INT UNSIGNED NOT NULL,
  `progress` INT UNSIGNED NOT NULL DEFAULT 0,
  `unlocked_at` DATETIME NULL,
  `reward_claimed_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`player_id`, `entry_id`),
  KEY `idx_codex_unlocked` (`player_id`, `unlocked_at`),
  CONSTRAINT `fk_codex_entry` FOREIGN KEY (`entry_id`) REFERENCES `codex_entry_template` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Modular starter Codex entries (reusing verified unused x1 mobs & Sprint 4B/5 bosses)
INSERT INTO `codex_entry_template` (`entry_code`,`category`,`target_ref_id`,`title`,`description`,`target_count`,`points`,`bonus_opt_json`,`rarity`,`enabled`) VALUES
  ('MOB_71_OCTOPUS','MOB',71,'Vua Bạch Tuộc','Hạ Vua Bạch Tuộc (Tháp Vô Tận / Sự kiện)',10,15,'[[77,1]]','RARE',0),
  ('MOB_77_BEAR','MOB',77,'Gấu Tướng Cướp','Hạ Gấu Tướng Cướp',10,15,'[[103,1]]','RARE',0),
  ('BOSS_TOWER_100','BOSS',-979,'Chinh Phục Tầng 100','Hạ Boss tầng 100 Tháp Vô Tận',1,100,'[[50,2]]','LEGENDARY',0),
  ('COSTUME_1990_GOHAN','COSTUME',1990,'CT Future Gohan SSJ2','Sở hữu cải trang Future Gohan SSJ2 (1990)',1,50,'[[50,1]]','EPIC',0),
  ('COSTUME_1991_VEGETA','COSTUME',1991,'CT Vegeta Giáp Đen','Sở hữu cải trang Vegeta Giáp Đen (1991)',1,50,'[[77,1]]','EPIC',0)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `description` = VALUES(`description`),
  `target_count` = VALUES(`target_count`),
  `points` = VALUES(`points`),
  `bonus_opt_json` = VALUES(`bonus_opt_json`),
  `rarity` = VALUES(`rarity`);

-- ============================================================================
-- SECTION 6: `data_badges` IDs 25-27 (PvP) & 29 (Clan)
-- NOTE: Badge #28 is RESERVED exclusively for Sprint 8 Ascension CS5!
-- Effects 238, 239, 241, 244 verified present in data/effdata + x1 + x4 (unused).
-- idItem = 0 placeholder (assign item IDs >= 1964 only if bag item needed).
-- ============================================================================
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (25, 238, 0, 'Chiến Binh Kim Cương', '[{"param":10,"id":50},{"param":10,"id":77},{"param":10,"id":103},{"param":30,"id":93}]'),
  (26, 239, 0, 'Cao Thủ Mùa Giải', '[{"param":13,"id":50},{"param":13,"id":77},{"param":13,"id":103},{"param":5,"id":5},{"param":30,"id":93}]'),
  (27, 241, 0, 'Độc Cô Cầu Bại', '[{"param":18,"id":50},{"param":18,"id":77},{"param":18,"id":103},{"param":8,"id":5},{"param":30,"id":93}]'),
  (29, 244, 0, 'Quán Quân Bang Hội', '[{"param":15,"id":50},{"param":15,"id":77},{"param":15,"id":103},{"param":5,"id":101},{"param":30,"id":93}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- ============================================================================
-- SECTION 7: HIDDEN DRAFT FORUM POST #127 (trangthai=1 per events_live.php:687-692!)
-- Note: In this codebase, posts.trangthai = 0 is VISIBLE, 1 is HIDDEN/DRAFT!
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES
  (
    127,
    '[DRAFT SPRINT 7] Bang Chiến Liên Kênh, Boss Bang 7 Ngày, Siêu Hạng 2.0 ELO & Sổ Tay Sưu Tầm',
    '## 1. Bang Chiến Liên Kênh (Maps 186–188)\n- Ba lãnh địa tranh đoạt: **Trái Đất (`186`)**, **Namếc (`187`)**, **Xayda (`188`)**.\n- Lịch thi đấu dự kiến: **Thứ 3 / Thứ 5 / Chủ Nhật (21:15–22:00)**, tránh trùng giờ Ngọc Rồng Sao Đen.\n- *Lưu ý kỹ thuật:* Cần bổ sung file `tile_map_data` & `item_bg_map_data` cho `186–188` trước khi bật `FEATURE_CLAN_WAR`.\n\n---\n\n## 2. Boss Bang Hội 7 Ngày\n- Máu nhiều thanh (`<= 2.0B/thanh`, tổng `BIGINT` lên tới `20B`), 7 giai đoạn `BossID -980..-986`.\n- Thành viên cần đóng góp tối thiểu `>= 1%` tổng sát thương bang hoặc `>= 50M` dmg để nhận rương tuần.\n\n---\n\n## 3. Siêu Hạng 2.0 (ELO Mùa Giải) & Cân Bằng PvP\n- 7 bậc hạng từ **Đồng → Vô Địch** (huy hiệu `#25–#27`).\n- Cân bằng PvP riêng: giảm `50%` crit bonus của Set Thần Hủy Diệt trong map `113`/`186–188`, giới hạn `25% hpMax/đòn`, hồi chiêu đậu `10s` (tối đa `3` đậu/trận).\n\n---\n\n## 4. Sổ Tay Sưu Tầm (Codex — Draft)\n- Cấu trúc bảng mở (`codex_entry_template`, `player_codex_progress`) sẵn sàng đồng bộ cùng tài liệu thiết kế `05_*`.',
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
-- SECTION 8: WORLD BOSS CO-OP, COMEBACK BOOST & TRIVIA EVENT TABLES
-- Matches exact columns/types used in WorldBossCoopService.java,
-- ComebackBoostService.java, and TriviaEventService.java.
-- ============================================================================
CREATE TABLE IF NOT EXISTS `world_boss_runs` (
  `run_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `boss_id` INT NOT NULL,
  `boss_name` VARCHAR(100) NOT NULL,
  `map_id` SMALLINT NOT NULL,
  `online_players` INT UNSIGNED NOT NULL DEFAULT 0,
  `total_bars` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `bar_hp` INT NOT NULL DEFAULT 2000000000,
  `total_hp_target` BIGINT NOT NULL,
  `remaining_hp` BIGINT NOT NULL,
  `status` ENUM('ACTIVE','DEFEATED','TIMEOUT') NOT NULL DEFAULT 'ACTIVE',
  `last_hit_player_id` BIGINT NULL,
  `started_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ended_at` DATETIME NULL,
  PRIMARY KEY (`run_id`),
  KEY `idx_wb_runs_status` (`status`, `started_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `world_boss_contributions` (
  `run_id` BIGINT UNSIGNED NOT NULL,
  `player_id` BIGINT NOT NULL,
  `player_name` VARCHAR(64) NOT NULL,
  `total_damage` BIGINT NOT NULL DEFAULT 0,
  `valid_hits` INT UNSIGNED NOT NULL DEFAULT 0,
  `active_seconds` INT UNSIGNED NOT NULL DEFAULT 0,
  `tier` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `reward_sent` TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`run_id`, `player_id`),
  KEY `idx_wb_contrib_player` (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_comeback_state` (
  `account_id` INT NOT NULL,
  `last_triggered_at` DATETIME NOT NULL,
  `offline_days` INT UNSIGNED NOT NULL DEFAULT 0,
  `buff_tier` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `buff_expires_at` DATETIME NOT NULL,
  `mission_mask` INT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`account_id`),
  KEY `idx_comeback_exp` (`buff_expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `trivia_questions` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category` ENUM('LORE','GAME_MECH','GUILD') NOT NULL DEFAULT 'LORE',
  `question` VARCHAR(255) NOT NULL,
  `opt_a` VARCHAR(120) NOT NULL,
  `opt_b` VARCHAR(120) NOT NULL,
  `opt_c` VARCHAR(120) NOT NULL,
  `opt_d` VARCHAR(120) NOT NULL,
  `correct_opt` TINYINT UNSIGNED NOT NULL,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_trivia_cat_enabled` (`category`, `enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `trivia_session_results` (
  `session_id` BIGINT UNSIGNED NOT NULL,
  `mode` ENUM('SOLO','GUILD') NOT NULL,
  `participant_id` BIGINT NOT NULL,
  `correct_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `score` INT UNSIGNED NOT NULL DEFAULT 0,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`session_id`, `mode`, `participant_id`),
  KEY `idx_trivia_res_participant` (`mode`, `participant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
