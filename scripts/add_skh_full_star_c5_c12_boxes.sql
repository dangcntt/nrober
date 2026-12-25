-- ============================================================================
-- 3 Planet Full-Star SKH Boxes (C5-C12 random tier, +/-20% shop stats, 9★)
-- Item IDs: 1961 (Trái Đất), 1962 (Namek), 1963 (Xayda) — free placeholders
-- Icons: 7852, 7853, 7854 (verified present in x1/x2/x3/x4)
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, zero USE statements.
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `item_template` (`id`,`TYPE`,`gender`,`NAME`,`description`,`level`,`icon_id`,`part`,`is_up_to_up`,`power_require`,`gold`,`gem`,`head`,`body`,`leg`) VALUES
  (1961,27,3,'Hộp SKH Trái Đất Full Sao','Mở chọn 1/3 Set SKH Trái Đất (C5-C12, full sao, ±20%)',0,7852,-1,1,0,0,0,-1,-1,-1),
  (1962,27,3,'Hộp SKH Namek Full Sao','Mở chọn 1/3 Set SKH Namek (C5-C12, full sao, ±20%)',0,7853,-1,1,0,0,0,-1,-1,-1),
  (1963,27,3,'Hộp SKH Xayda Full Sao','Mở chọn 1/3 Set SKH Xayda (C5-C12, full sao, ±20%)',0,7854,-1,1,0,0,0,-1,-1,-1)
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
