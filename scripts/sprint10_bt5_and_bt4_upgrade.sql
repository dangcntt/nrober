-- ============================================================================
-- Sprint 10: BT4 Tím Vũ Trụ (Icons 29322/29323) & BT5 Mẫu C Bạch Kim Thánh Quang
-- (#1933, #1934, #1935 with Icons 29324/29325/29326) + FEATURE_BT5 + Grant BT5 to acc '1'
-- Idempotent, MariaDB 10.4 & MySQL 8.0 compatible, UTF-8 no BOM, LF, zero USE.
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Upsert BT4 & BT5 Item Templates with unique icons x1..x4
INSERT INTO `item_template` (
  `id`, `TYPE`, `gender`, `NAME`, `description`, `level`,
  `icon_id`, `part`, `is_up_to_up`, `power_require`,
  `gold`, `gem`, `head`, `body`, `leg`
) VALUES
  (1930, 27, 3, 'Bông tai Porata cấp 4',
   'Bông tai Porata cấp 4 (Tinh Tú Vũ Trụ): Hợp thể mở dáng Vegito/Gogeta Ego, Hào quang Bản Năng Hủy Diệt & khóa 1 dòng VIP',
   0, 29322, -1, 0, 0, 0, 0, -1, -1, -1),
  (1931, 27, 3, 'Mảnh vỡ BT4',
   'Dùng nâng cấp Bông tai Porata cấp 3 lên cấp 4 tại Bà Hạt Mít (30.000 mảnh)',
   0, 29323, -1, 1, 0, 0, 0, -1, -1, -1),
  (1933, 27, 3, 'Bông tai Porata cấp 5',
   'Bông tai Porata cấp 5 (Bạch Kim Thánh Quang): Hợp thể +15% chỉ số vượt BT4, Hào quang Thiên Sứ 3 lớp & khóa 2 dòng VIP',
   0, 29324, -1, 0, 0, 0, 0, -1, -1, -1),
  (1934, 27, 3, 'Mảnh vỡ BT5',
   'Dùng nâng cấp Bông tai Porata cấp 4 lên cấp 5 tại Bà Hạt Mít (40.000 mảnh)',
   0, 29325, -1, 1, 0, 0, 0, -1, -1, -1),
  (1935, 27, 3, 'Khóa 2 Dòng BT5',
   'Đặt kèm khi mở chỉ số BT5 tại Bà Hạt Mít để giữ lại 2 dòng VIP cao nhất (chỉ tiêu khi thành công)',
   0, 29326, -1, 1, 0, 0, 0, -1, -1, -1)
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
  `head` = VALUES(`head`),
  `body` = VALUES(`body`),
  `leg` = VALUES(`leg`);

-- 2. Enable FEATURE_BT4 & FEATURE_BT5 flags in web_event_state (MariaDB 10.4 + MySQL 8.0 safe)
INSERT INTO `web_event_state` (`id`, `events_json`)
VALUES (1, '{}')
ON DUPLICATE KEY UPDATE `id` = `id`;

UPDATE `web_event_state`
SET `events_json` = JSON_MERGE_PATCH(
  COALESCE(`events_json`, '{}'),
  '{"FEATURE_BT4":true,"FEATURE_BT5":true}'
)
WHERE `id` = 1;

-- 3. Grant BT5 (#1933) directly into the first empty bag slot of account username='1' (if not already present)
UPDATE `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
SET p.`items_bag` = CONCAT(
  LEFT(p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) - 1),
  '"[1933,1,\\"[\\\\\\"[72,5]\\\\\\",\\\\\\"[50,25]\\\\\\",\\\\\\"[77,25]\\\\\\",\\\\\\"[103,25]\\\\\\",\\\\\\"[30,0]\\\\\\"]\\",1798520000000]"',
  SUBSTRING(
    p.`items_bag`,
    LOCATE(']"', p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) + 14) + 2
  )
)
WHERE a.`username` = '1'
  AND LOCATE('[1933,', p.`items_bag`) = 0
  AND LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) > 0;

-- 4. Also enqueue BT5 (#1933) + Khóa 2 Dòng BT5 (#1935 x10) + Mảnh vỡ BT5 (#1934 x40000) in player_reward_inbox for acc '1'
INSERT IGNORE INTO `player_reward_inbox`
  (`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`,
   `reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`, `expires_at`)
SELECT
  a.`id`, p.`id`, 'ADMIN_GRANT', CONCAT('GRANT_BT5_1933_ACC1_', p.`id`),
  'Bông tai Porata cấp 5 (Bạch Kim Thánh Quang)', 1933, 1,
  '[[72,5],[50,25],[77,25],[103,25],[30,0]]',
  0, 0, 0, 0, 'PENDING', DATE_ADD(NOW(), INTERVAL 365 DAY)
FROM `account` a
INNER JOIN `player` p ON p.`account_id` = a.`id`
WHERE a.`username` = '1';

INSERT IGNORE INTO `player_reward_inbox`
  (`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`,
   `reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`, `expires_at`)
SELECT
  a.`id`, p.`id`, 'ADMIN_GRANT', CONCAT('GRANT_BT5_LOCK1935_ACC1_', p.`id`),
  'Khóa 2 Dòng BT5 (x10)', 1935, 10,
  '[[30,0]]',
  0, 0, 0, 0, 'PENDING', DATE_ADD(NOW(), INTERVAL 365 DAY)
FROM `account` a
INNER JOIN `player` p ON p.`account_id` = a.`id`
WHERE a.`username` = '1';

INSERT IGNORE INTO `player_reward_inbox`
  (`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`,
   `reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`, `expires_at`)
SELECT
  a.`id`, p.`id`, 'ADMIN_GRANT', CONCAT('GRANT_BT5_SHARD1934_ACC1_', p.`id`),
  'Mảnh vỡ BT5 (40.000 mảnh)', 1934, 1,
  '[[31,40000]]',
  0, 0, 0, 0, 'PENDING', DATE_ADD(NOW(), INTERVAL 365 DAY)
FROM `account` a
INNER JOIN `player` p ON p.`account_id` = a.`id`
WHERE a.`username` = '1';
