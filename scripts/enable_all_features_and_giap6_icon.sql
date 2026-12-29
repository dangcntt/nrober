-- ============================================================================
-- Enable ALL Sprint 6-9 Feature Flags, Update Giap Cap 6 Icon (29321),
-- Activate Season 1 BattlePass / Codex / TESTVIP2026 GiftCode Campaign.
-- Idempotent, UTF-8 no BOM, zero USE statements.
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Upsert Giap tap luyen cap 6 (#1904) with all required fields and icon 29321 (x1..x4)
INSERT INTO `item_template` (
  `id`, `TYPE`, `gender`, `NAME`, `description`, `level`,
  `icon_id`, `part`, `is_up_to_up`, `power_require`,
  `gold`, `gem`, `head`, `body`, `leg`
) VALUES (
  1904, 32, 3, 'Giáp tập luyện cấp 6',
  'Mặc giảm 60% sức đánh, tháo ra tăng 60% sức đánh', 0,
  29321, -1, 0, 1500000,
  0, 0, -1, -1, -1
)
ON DUPLICATE KEY UPDATE
  `TYPE` = 32,
  `gender` = 3,
  `NAME` = 'Giáp tập luyện cấp 6',
  `description` = 'Mặc giảm 60% sức đánh, tháo ra tăng 60% sức đánh',
  `level` = 0,
  `icon_id` = 29321,
  `part` = -1,
  `is_up_to_up` = 0,
  `power_require` = 1500000,
  `head` = -1,
  `body` = -1,
  `leg` = -1;

-- 2. Turn ON all 34 FEATURE_* flags + MAX_ACTIVE_MAIN_TASK = 45 in web_event_state
INSERT INTO `web_event_state` (`id`, `events_json`)
VALUES (1, '{}')
ON DUPLICATE KEY UPDATE `id` = `id`;

UPDATE `web_event_state`
SET `events_json` = JSON_MERGE_PATCH(
  COALESCE(`events_json`, '{}'),
  '{"FEATURE_UPGRADE_PLUS_10":true,"FEATURE_NEW_MAPS_193_200":true,"FEATURE_MAP_197_OXY":true,"FEATURE_MAPS_195_196":true,"FEATURE_BT4":true,"FEATURE_DAI_THIEN_SU":true,"FEATURE_BATTLE_PASS":true,"FEATURE_BOSS_RADAR":true,"FEATURE_CMD120_EXT":true,"FEATURE_DAILY_CHECKIN":true,"FEATURE_ENDLESS_TOWER":true,"FEATURE_FLAG_SCHEDULER":true,"FEATURE_LUCKY_WHEEL":true,"FEATURE_OPS_WEBHOOK":true,"FEATURE_RETENTION_HUB":true,"FEATURE_CLAN_WAR":true,"FEATURE_CODEX":true,"FEATURE_GUILD_BOSS":true,"FEATURE_SEASONAL_PVP":true,"FEATURE_WORLD_BOSS_COOP":true,"FEATURE_COMEBACK_BOOST":true,"FEATURE_TRIVIA_EVENT":true,"FEATURE_EVENT_ENGINE_V2":true,"FEATURE_WEEKLY_MINI_EVENTS":true,"FEATURE_EVENT_AUTO_POSTS":true,"FEATURE_BLACK_MARKET":true,"FEATURE_ASCENSION":true,"FEATURE_PET_2_0":true,"FEATURE_NEWBIE_7DAY":true,"FEATURE_MENTOR_SYSTEM":true,"FEATURE_VIP_MILESTONES":true,"FEATURE_GIFTCODE_CAMPAIGN":true,"FEATURE_CRAFTING_2_0":true,"FEATURE_TELEMETRY_BI":true,"MAX_ACTIVE_MAIN_TASK":45}'
)
WHERE `id` = 1;

-- 3. Activate Battle Pass season 1 (extend window to 2027-02-01 for testing)
UPDATE `bp_season`
SET `is_active` = 1,
    `start_at` = LEAST(`start_at`, NOW() - INTERVAL 1 DAY),
    `end_at` = GREATEST(`end_at`, NOW() + INTERVAL 30 DAY)
WHERE `id` = 1;

-- 4. Enable all Codex templates
UPDATE `codex_entry_template`
SET `enabled` = 1;

-- 5. Seed active test GiftCode campaign (safe non-TV reward)
INSERT IGNORE INTO `giftcode_campaigns` (
  `campaign_code`, `title`, `cohort_type`, `partner_tag`,
  `start_at`, `end_at`, `max_total_uses`, `max_per_account`, `max_per_ip`,
  `min_power`, `min_account_age_days`, `require_active`,
  `rewards_json`, `s2b_audit_flag`, `status`, `created_by`
) VALUES (
  'TESTVIP2026',
  'Ma GiftCode Test Tinh Nang Moi 2026',
  'ALL',
  'TEST',
  NOW() - INTERVAL 1 DAY,
  NOW() + INTERVAL 60 DAY,
  0, 1, 20,
  0, 0, 0,
  '[{"id":-2,"qty":200,"opts":[]},{"id":1909,"qty":5,"opts":[[30,0]]}]',
  'OK',
  'ACTIVE',
  'Admin'
);
