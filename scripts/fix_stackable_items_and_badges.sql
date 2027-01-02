-- =============================================================================
-- FIX STACKABLE ITEMS (is_up_to_up = 1) & ENSURE CUSTOM BADGES #1998 / #1999
-- Idempotent, safe to re-run on MariaDB 10.4 & MySQL 8.0, UTF-8 without BOM.
-- Does NOT touch equips, costumes, wings, mounts, badges, or training armors.
-- =============================================================================

SET NAMES utf8mb4;

-- 1) Stackable consumable charms, boxes, recipes, tickets & locked protection stone
UPDATE `item_template`
SET `is_up_to_up` = 1
WHERE `id` IN (
  -- Charms (Bùa Đệ Tử & Bùa tiêu hao)
  1522, -- Bùa Trí tuệ Đệ Tử
  1628, -- Bùa x2 tn,sm đệ tử
  1261, -- Bùa hồi sinh
  1691, -- Bùa bình an
  1692, -- Bùa may mắn
  -- Godly gear boxes
  1775, -- Hộp thần linh
  1537, -- Hộp thần linh
  -- Crafting recipes
  1072, -- Công thức
  1073, -- Công thức
  1085, -- Công thức VIP (Namek)
  1086, -- Công thức VIP (Xayda)
  -- Protection stone, chests, capsules, tickets & gift boxes
  1143, -- Đá bảo vệ (Khóa)
  1173, -- Rương Mảnh Thiên Sứ
  1440, -- Rương sao pha lê
  1453, -- Rương sao pha lê VIP
  1560, -- Rương ngọc rồng
  1730, -- Vé ước miễn phí
  1135, -- Capsule World Cup
  1136, -- Capsule World Cup VIP
  1141, -- Phiếu giảm giá Black Friday
  1194, -- Phiếu bé ngoan
  1690, -- Phiếu đổi Cápsule
  1227, -- Hộp quà thường
  1228, -- Hộp quà cao cấp
  1538  -- Hộp quà Set kích hoạt 5 sao
);

-- 2) Ensure custom animated badges #1998 & #1999 (type=36, part=324/325)
INSERT INTO `item_template` (
  `id`, `TYPE`, `gender`, `NAME`, `description`, `level`,
  `icon_id`, `part`, `is_up_to_up`, `power_require`,
  `gold`, `gem`, `head`, `body`, `leg`
) VALUES
  (1998, 36, 3, 'Danh hiệu Trả thù tuổi thơ',
   'Tao đã trả thù thành công',
   0, 31863, 324, 0, 0, 0, 0, -1, -1, -1),
  (1999, 36, 3, 'Danh hiệu Siêu cấp trả thù tuổi thơ',
   'Tao đã trả thù thành công',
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
