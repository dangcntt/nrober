-- ============================================================================
-- Custom Animated Titles (Danh Hieu):
--   1. "Tra thu tuoi tho"          (idEffect=324, data_badges=51, item=2000, icon=31863)
--   2. "Sieu cap tra thu tuoi tho" (idEffect=325, data_badges=52, item=2001, icon=31864)
-- Also adds both to Santa Shop Danh Hieu (tab 44/45) & grants items #2000/#2001
-- into the bag of admin (#1367 / username='1') so admin can activate immediately.
-- Idempotent, MariaDB 10.4 & MySQL 8.0 compatible, UTF-8 no BOM, LF, zero USE.
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Upsert Item Templates (type=36 Danh Hieu, description <= 75 chars)
INSERT INTO `item_template` (
  `id`, `TYPE`, `gender`, `NAME`, `description`, `level`,
  `icon_id`, `part`, `is_up_to_up`, `power_require`,
  `gold`, `gem`, `head`, `body`, `leg`
) VALUES
  (2000, 36, 3, 'Danh hiệu Trả thù tuổi thơ',
   'Kích hoạt danh hiệu Trả thù tuổi thơ (+15% SĐ/HP/KI, +8% SĐCM, +3% CM)',
   0, 31863, 324, 0, 0, 0, 0, -1, -1, -1),
  (2001, 36, 3, 'Danh hiệu Siêu cấp trả thù tuổi thơ',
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

-- 2. Upsert data_badges (#51 & #52 -> idEffect 324 & 325)
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (51, 324, 2000, 'Trả thù tuổi thơ',
   '[{"param":15,"id":50},{"param":15,"id":77},{"param":15,"id":103},{"param":8,"id":5},{"param":3,"id":14}]'),
  (52, 325, 2001, 'Siêu cấp trả thù tuổi thơ',
   '[{"param":25,"id":50},{"param":25,"id":77},{"param":25,"id":103},{"param":15,"id":5},{"param":5,"id":14},{"param":5,"id":108}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);

-- 3. Upsert into Santa Shop Danh Hieu (tab 44 = Danh Hieu, tab 45 = So Huu)
INSERT INTO `item_shop` (`id`, `tab_id`, `temp_id`, `is_new`, `is_sell`, `type_sell`, `cost`, `icon_spec`, `create_time`) VALUES
  (1021, 44, 2000, 1, 1, 1, 0, 0, NOW()),
  (1022, 44, 2001, 1, 1, 1, 0, 0, NOW()),
  (1023, 45, 2000, 1, 1, 1, 0, 0, NOW()),
  (1024, 45, 2001, 1, 1, 1, 0, 0, NOW())
ON DUPLICATE KEY UPDATE
  `tab_id` = VALUES(`tab_id`),
  `temp_id` = VALUES(`temp_id`),
  `is_new` = VALUES(`is_new`),
  `is_sell` = VALUES(`is_sell`),
  `type_sell` = VALUES(`type_sell`),
  `cost` = VALUES(`cost`),
  `icon_spec` = VALUES(`icon_spec`);

-- 4. Grant #2000 (Tra thu tuoi tho) & #2001 (Sieu cap tra thu tuoi tho) to admin (#1367 / username='1')
UPDATE `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
SET p.`items_bag` = CONCAT(
  LEFT(p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) - 1),
  '"[2000,1,\\"[\\\\\\"[50,15]\\\\\\",\\\\\\"[77,15]\\\\\\",\\\\\\"[103,15]\\\\\\",\\\\\\"[5,8]\\\\\\",\\\\\\"[14,3]\\\\\\",\\\\\\"[30,0]\\\\\\"]\\",1798536000000]"',
  SUBSTRING(
    p.`items_bag`,
    LOCATE(']"', p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) + 14) + 2
  )
)
WHERE (p.`id` = 1367 OR a.`username` = '1')
  AND LOCATE('"[2000,1,', p.`items_bag`) = 0
  AND LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) > 0;

UPDATE `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
SET p.`items_bag` = CONCAT(
  LEFT(p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) - 1),
  '"[2001,1,\\"[\\\\\\"[50,25]\\\\\\",\\\\\\"[77,25]\\\\\\",\\\\\\"[103,25]\\\\\\",\\\\\\"[5,15]\\\\\\",\\\\\\"[14,5]\\\\\\",\\\\\\"[108,5]\\\\\\",\\\\\\"[30,0]\\\\\\"]\\",1798536000001]"',
  SUBSTRING(
    p.`items_bag`,
    LOCATE(']"', p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) + 14) + 2
  )
)
WHERE (p.`id` = 1367 OR a.`username` = '1')
  AND LOCATE('"[2001,1,', p.`items_bag`) = 0
  AND LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) > 0;

-- 5. Quick verify output
SELECT p.`id`, p.`name`, a.`username`,
       LOCATE('"[2000,1,', p.`items_bag`) > 0 AS has_dh_tttt,
       LOCATE('"[2001,1,', p.`items_bag`) > 0 AS has_dh_sc_tttt
FROM `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
WHERE p.`id` = 1367 OR a.`username` = '1';
