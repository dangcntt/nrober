-- ============================================================================
-- Fix SHOP_CHI_CHI (tab_id = 58): KEEP all 12 VPS items (fixed) + RESTORE
-- our 9 missing Noel/event items. 100% idempotent, UTF-8 no BOM, no USE stmt.
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Fix item_template 1903 (Thỏi Vàng NRJ): TYPE 25 (Rada) -> 27 (Consumable/Gold bar)
--    Keeps VPS name, icon, description intact.
UPDATE `item_template`
SET `TYPE` = 27
WHERE `id` = 1903 AND `TYPE` = 25;

-- 2. Fix VPS item 1869 (Giáp tập luyện cấp 5) options inside SHOP_CHI_CHI (tab_id = 58):
--    - option 47 (Giáp+#): 50000 overflows signed short (32767) -> 20000
--    - option 9 (Hiệu lực # phút): 0 -> 60
UPDATE `item_shop_option` iso
INNER JOIN `item_shop` s ON s.`id` = iso.`item_shop_id`
SET iso.`param` = 20000
WHERE s.`tab_id` = 58 AND s.`temp_id` = 1869 AND iso.`option_id` = 47 AND iso.`param` > 32767;

UPDATE `item_shop_option` iso
INNER JOIN `item_shop` s ON s.`id` = iso.`item_shop_id`
SET iso.`param` = 60
WHERE s.`tab_id` = 58 AND s.`temp_id` = 1869 AND iso.`option_id` = 9 AND iso.`param` = 0;

-- 3. Fix inverted costume prices & 0%-fee gold bar in SHOP_CHI_CHI (tab_id = 58)
--    710 Quy Lão (x3, +35% TNSM) < 711 Jacky Chun (x4, +50% TNSM) < 1710 Android 21 TS (x5, +60% TNSM)
UPDATE `item_shop`
SET `cost` = 2000
WHERE `tab_id` = 58 AND `temp_id` = 710 AND `type_sell` = 1;

UPDATE `item_shop`
SET `cost` = 3000
WHERE `tab_id` = 58 AND `temp_id` = 711 AND `type_sell` = 1;

-- 1903 Thỏi Vàng NRJ: buy 200M vs sell 195M (2.5% sink, closes 0%-fee loop)
UPDATE `item_shop`
SET `cost` = 200000000
WHERE `tab_id` = 58 AND `temp_id` = 1903 AND `type_sell` = 0;

-- 4. Idempotently restore ONLY our 9 missing Noel/event items into SHOP_CHI_CHI (tab_id = 58)
--    Leaves all 12 VPS items (1895, 648, 649, 1899, 710, 711, 1710, 1896, 1897, 1898, 1903, 1869) untouched!
DELETE iso FROM `item_shop_option` iso
INNER JOIN `item_shop` s ON s.`id` = iso.`item_shop_id`
WHERE s.`tab_id` = 58 AND s.`temp_id` IN (1608, 1614, 1615, 1616, 1628, 1635, 1629, 1749, 1751);

DELETE FROM `item_shop`
WHERE `tab_id` = 58 AND `temp_id` IN (1608, 1614, 1615, 1616, 1628, 1635, 1629, 1749, 1751);

INSERT INTO `item_shop` (`tab_id`, `temp_id`, `is_new`, `is_sell`, `type_sell`, `cost`, `icon_spec`) VALUES
  (58, 1608, 1, 1, 1, 30, 0),
  (58, 1614, 1, 1, 1, 10, 0),
  (58, 1615, 1, 1, 1, 15, 0),
  (58, 1616, 1, 1, 1, 15, 0),
  (58, 1628, 1, 1, 1, 50, 0),
  (58, 1635, 1, 1, 1, 80, 0),
  (58, 1629, 1, 1, 1, 300, 0),
  (58, 1749, 1, 1, 1, 500, 0),
  (58, 1751, 1, 1, 1, 400, 0);

-- 5. Attach options for Pet Capybara (1629), Thú cưỡi Cây thông (1749), Diều rồng băng (1751)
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

-- 6. Verification preview
SELECT s.`id`, s.`temp_id`, t.`NAME`, s.`type_sell`, s.`cost`,
       GROUP_CONCAT(CONCAT(o.`option_id`, ':', o.`param`) ORDER BY o.`option_id`) AS opts
FROM `item_shop` s
INNER JOIN `item_template` t ON t.`id` = s.`temp_id`
LEFT JOIN `item_shop_option` o ON o.`item_shop_id` = s.`id`
WHERE s.`tab_id` = 58
GROUP BY s.`id`
ORDER BY s.`id`;
