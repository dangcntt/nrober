-- ============================================================================
-- Cleanup out-of-range #2000 / #2001 items (caused admin login crash!)
-- & migrate 2 custom 8-frame animated titles onto safe in-range slots:
--   1. "Tra thu tuoi tho"          (idEffect=324, data_badges=51, item=1998, icon=31863)
--   2. "Sieu cap tra thu tuoi tho" (idEffect=325, data_badges=52, item=1999, icon=31864)
-- Does NOT auto-inject into admin's bag so admin logs in cleanly immediately.
-- Idempotent, MariaDB 10.4 & MySQL 8.0 compatible, UTF-8 no BOM, LF, zero USE.
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Remove any broken [2000,...] and [2001,...] slots from player bags/boxes/body
UPDATE `player`
SET `items_bag` = CONCAT(
  LEFT(`items_bag`, LOCATE('"[2000,', `items_bag`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(`items_bag`, LOCATE(']"', `items_bag`, LOCATE('"[2000,', `items_bag`) + 6) + 2)
)
WHERE LOCATE('"[2000,', `items_bag`) > 0;

UPDATE `player`
SET `items_bag` = CONCAT(
  LEFT(`items_bag`, LOCATE('"[2001,', `items_bag`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(`items_bag`, LOCATE(']"', `items_bag`, LOCATE('"[2001,', `items_bag`) + 6) + 2)
)
WHERE LOCATE('"[2001,', `items_bag`) > 0;

UPDATE `player`
SET `items_box` = CONCAT(
  LEFT(`items_box`, LOCATE('"[2000,', `items_box`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(`items_box`, LOCATE(']"', `items_box`, LOCATE('"[2000,', `items_box`) + 6) + 2)
)
WHERE LOCATE('"[2000,', `items_box`) > 0;

UPDATE `player`
SET `items_box` = CONCAT(
  LEFT(`items_box`, LOCATE('"[2001,', `items_box`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(`items_box`, LOCATE(']"', `items_box`, LOCATE('"[2001,', `items_box`) + 6) + 2)
)
WHERE LOCATE('"[2001,', `items_box`) > 0;

UPDATE `player`
SET `items_body` = CONCAT(
  LEFT(`items_body`, LOCATE('"[2000,', `items_body`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(`items_body`, LOCATE(']"', `items_body`, LOCATE('"[2000,', `items_body`) + 6) + 2)
)
WHERE LOCATE('"[2000,', `items_body`) > 0;

UPDATE `player`
SET `items_body` = CONCAT(
  LEFT(`items_body`, LOCATE('"[2001,', `items_body`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(`items_body`, LOCATE(']"', `items_body`, LOCATE('"[2001,', `items_body`) + 6) + 2)
)
WHERE LOCATE('"[2001,', `items_body`) > 0;

DELETE FROM `item_shop` WHERE `temp_id` IN (2000, 2001);
DELETE FROM `item_template` WHERE `id` IN (2000, 2001);

-- 2. Upsert safe in-range Item Templates #1998 & #1999 (type=36 Danh Hieu, desc <= 75 chars)
INSERT INTO `item_template` (
  `id`, `TYPE`, `gender`, `NAME`, `description`, `level`,
  `icon_id`, `part`, `is_up_to_up`, `power_require`,
  `gold`, `gem`, `head`, `body`, `leg`
) VALUES
  (1998, 36, 3, 'Danh hiệu Trả thù tuổi thơ',
   'Kích hoạt danh hiệu Trả thù tuổi thơ (+15% SĐ/HP/KI, +8% SĐCM, +3% CM)',
   0, 31863, 324, 0, 0, 0, 0, -1, -1, -1),
  (1999, 36, 3, 'Danh hiệu Siêu cấp trả thù tuổi thơ',
   'Danh hiệu tối thượng (+25% SĐ/HP/KI, +15% SĐCM, +5% CM, +5% Né)',
   0, 31864, 325, 0, 0, 0, 0, -1, -1, -1)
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

-- 3. Upsert data_badges (#51 & #52 -> idEffect 324/325, idItem 1998/1999)
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (51, 324, 1998, 'Trả thù tuổi thơ',
   '[{"param":15,"id":50},{"param":15,"id":77},{"param":15,"id":103},{"param":8,"id":5},{"param":3,"id":14}]'),
  (52, 325, 1999, 'Siêu cấp trả thù tuổi thơ',
   '[{"param":25,"id":50},{"param":25,"id":77},{"param":25,"id":103},{"param":15,"id":5},{"param":5,"id":14},{"param":5,"id":108}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- 4. Upsert Santa Shop Danh Hieu (tab 44 = Danh Hieu, tab 45 = So Huu)
INSERT INTO `item_shop` (`id`, `tab_id`, `temp_id`, `is_new`, `is_sell`, `type_sell`, `cost`, `icon_spec`, `create_time`) VALUES
  (1021, 44, 1998, 1, 1, 1, 0, 0, NOW()),
  (1022, 44, 1999, 1, 1, 1, 0, 0, NOW()),
  (1023, 45, 1998, 1, 1, 1, 0, 0, NOW()),
  (1024, 45, 1999, 1, 1, 1, 0, 0, NOW())
ON DUPLICATE KEY UPDATE
  `tab_id` = VALUES(`tab_id`),
  `temp_id` = VALUES(`temp_id`),
  `is_new` = VALUES(`is_new`),
  `is_sell` = VALUES(`is_sell`),
  `type_sell` = VALUES(`type_sell`),
  `cost` = VALUES(`cost`),
  `icon_spec` = VALUES(`icon_spec`);

-- 4b. Attach visible blue stat options in item_shop_option (used by Santa Shop & Web Admin Push defaults)
DELETE FROM `item_shop_option` WHERE `item_shop_id` IN (1021, 1022, 1023, 1024);
INSERT INTO `item_shop_option` (`item_shop_id`, `option_id`, `param`) VALUES
  (1021, 50, 15), (1021, 77, 15), (1021, 103, 15), (1021, 5, 8),  (1021, 14, 3), (1021, 30, 0),
  (1023, 50, 15), (1023, 77, 15), (1023, 103, 15), (1023, 5, 8),  (1023, 14, 3), (1023, 30, 0),
  (1022, 50, 25), (1022, 77, 25), (1022, 103, 25), (1022, 5, 15), (1022, 14, 5), (1022, 108, 5), (1022, 30, 0),
  (1024, 50, 25), (1024, 77, 25), (1024, 103, 25), (1024, 5, 15), (1024, 14, 5), (1024, 108, 5), (1024, 30, 0);

-- 4c. Upgrade any existing empty-option #1998 / #1999 items already inside player bags
UPDATE `player`
SET `items_bag` = REPLACE(
  `items_bag`,
  '"[1998,1,\\"[]\\",',
  '"[1998,1,\\"[\\\\\\"[50,15]\\\\\\",\\\\\\"[77,15]\\\\\\",\\\\\\"[103,15]\\\\\\",\\\\\\"[5,8]\\\\\\",\\\\\\"[14,3]\\\\\\",\\\\\\"[30,0]\\\\\\"]\\",'
)
WHERE LOCATE('"[1998,1,\\"[]\\",', `items_bag`) > 0;

UPDATE `player`
SET `items_bag` = REPLACE(
  `items_bag`,
  '"[1999,1,\\"[]\\",',
  '"[1999,1,\\"[\\\\\\"[50,25]\\\\\\",\\\\\\"[77,25]\\\\\\",\\\\\\"[103,25]\\\\\\",\\\\\\"[5,15]\\\\\\",\\\\\\"[14,5]\\\\\\",\\\\\\"[108,5]\\\\\\",\\\\\\"[30,0]\\\\\\"]\\",'
)
WHERE LOCATE('"[1999,1,\\"[]\\",', `items_bag`) > 0;

-- 5. Confirm cleanup on admin (#1367 / username='1')
SELECT p.`id`, p.`name`, a.`username`,
       LOCATE('"[2000,', p.`items_bag`) = 0 AND LOCATE('"[2001,', p.`items_bag`) = 0 AS bag_cleaned_2000_2001,
       (SELECT COUNT(*) FROM `item_template` WHERE `id` IN (1998, 1999)) AS safe_templates_ready,
       (SELECT COUNT(*) FROM `item_template` WHERE `id` >= 2000) AS out_of_range_templates
FROM `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
WHERE p.`id` = 1367 OR a.`username` = '1';
