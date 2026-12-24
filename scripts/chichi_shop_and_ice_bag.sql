-- ============================================================================
-- Add Ice Dragon Ball Bag (1895) & expand ChiChi event shop (tab_id = 58)
-- to 15 full items (3 existing + 12 new). Idempotent - MySQL 8 / MariaDB 10
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Create item 1895: Túi Ngọc Rồng Băng (uses existing icon 8579)
UPDATE `item_template`
SET `TYPE` = 27,
    `gender` = 3,
    `NAME` = 'Túi Ngọc Rồng Băng',
    `description` = 'Mở nhận trọn bộ 7 viên Ngọc Rồng Băng (1s-7s)',
    `level` = 0,
    `icon_id` = 10853,
    `part` = -1,
    `is_up_to_up` = 1,
    `power_require` = 0,
    `gold` = 0,
    `gem` = 0,
    `head` = -1,
    `body` = -1,
    `leg` = -1
WHERE `id` = 1895;

-- 2. Remove existing rows for these 12 items in SHOP_CHI_CHI (tab_id = 58) for idempotency
DELETE iso FROM `item_shop_option` iso
INNER JOIN `item_shop` s ON s.`id` = iso.`item_shop_id`
WHERE s.`tab_id` = 58 AND s.`temp_id` IN (1895,648,649,1608,1614,1615,1616,1628,1635,1629,1749,1751);

DELETE FROM `item_shop`
WHERE `tab_id` = 58 AND `temp_id` IN (1895,648,649,1608,1614,1615,1616,1628,1635,1629,1749,1751);

-- 3. Insert 12 event items into SHOP_CHI_CHI (tab_id = 58; type_sell: 0=Gold, 1=Gem)
INSERT INTO `item_shop` (`tab_id`, `temp_id`, `is_new`, `is_sell`, `type_sell`, `cost`, `icon_spec`) VALUES
(58, 1895, 1, 1, 1, 200, 0),
(58, 648,  1, 1, 1, 30, 0),
(58, 649,  1, 1, 0, 10000000, 0),
(58, 1608, 1, 1, 1, 30, 0),
(58, 1614, 1, 1, 1, 10, 0),
(58, 1615, 1, 1, 1, 15, 0),
(58, 1616, 1, 1, 1, 15, 0),
(58, 1628, 1, 1, 1, 50, 0),
(58, 1635, 1, 1, 1, 80, 0),
(58, 1629, 1, 1, 1, 300, 0),
(58, 1749, 1, 1, 1, 500, 0),
(58, 1751, 1, 1, 1, 400, 0);

-- 4. Attach options to Pet Capybara (1629), Thú cưỡi Cây thông (1749), Diều rồng băng (1751)
INSERT INTO `item_shop_option` (`item_shop_id`, `option_id`, `param`)
SELECT `id`, 50, 10 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1629
UNION ALL SELECT `id`, 77, 10 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1629
UNION ALL SELECT `id`, 103, 10 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1629
UNION ALL SELECT `id`, 50, 12 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1749
UNION ALL SELECT `id`, 77, 12 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1749
UNION ALL SELECT `id`, 103, 12 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1749
UNION ALL SELECT `id`, 94, 4 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1749
UNION ALL SELECT `id`, 50, 10 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1751
UNION ALL SELECT `id`, 77, 10 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1751
UNION ALL SELECT `id`, 103, 10 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1751
UNION ALL SELECT `id`, 108, 5 FROM `item_shop` WHERE `tab_id` = 58 AND `temp_id` = 1751;

-- 5. Verify all items in SHOP_CHI_CHI (should be 15 rows)
SELECT s.`id`, s.`temp_id`, t.`NAME`, s.`type_sell`, s.`cost`
FROM `item_shop` s
INNER JOIN `item_template` t ON t.`id` = s.`temp_id`
WHERE s.`tab_id` = 58
ORDER BY s.`id`;
