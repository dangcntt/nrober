-- ============================================================================
-- MOCK REFERENCE SQL (CHUA CHAY LEN DB) — 3 MAP MOI TU ASSET THAT TREN DIA
-- Dua tren: bg 22/25/33, tile 29/25/42, mob 88/89/92/99/100/101/104/107/108,
-- va Boss lap tu 24 bo cai trang IconNew (part 2099..2165, item 1871..1894)
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Map templates (ID an toan theo CONTENT_EXPANSION_PLAN: 193, 197, 200)
-- Luu y: data/map/tile_map_data/197 (83x32) & 200 (100x35) DA CO SAN TREN DIA!
INSERT INTO `map_template` (`id`, `NAME`, `zones`, `max_player`, `DATA`, `type`, `planet_id`, `bg_type`, `tile_id`, `bg_id`, `waypoints`, `mobs`, `npcs`, `is_map_double`) VALUES
  (193, 'Lõi Hủy Diệt U6', 8, 15, '[0,2,0,22,0]', 0, 2, 0, 29, 22,
   '["["Thành phố cổ U6",0,504,24,528,0,0,192,1840,528]","["Vực Băng Ma Giới",1656,504,1680,528,0,0,197,60,528]"]',
   '["[92,1,32000000,320,528]","[99,1,18000000,640,528]","[104,1,38000000,980,528]","[92,1,32000000,1320,528]"]',
   '[]', 0),
  (197, 'Vực Băng & Biển Sâu Ma Giới', 8, 15, '[0,2,5,25,25]', 0, 2, 5, 25, 25,
   '["["Lõi Hủy Diệt U6",0,504,24,528,0,0,193,1620,528]","["Cung Điện Tối Thượng",1968,504,1992,528,0,0,200,60,528]"]',
   '["[107,1,36000000,360,528]","[108,1,34000000,760,528]","[101,1,20000000,1180,528]","[107,1,36000000,1580,528]"]',
   '[]', 0),
  (200, 'Cung Điện Tối Thượng', 6, 15, '[0,0,0,33,42]', 0, 0, 0, 42, 33,
   '["["Vực Băng Ma Giới",0,504,24,528,0,0,197,1920,528]"]',
   '["[88,1,45000000,360,528]","[89,1,45000000,780,528]","[100,1,25000000,1200,528]","[88,1,45000000,1620,528]"]',
   '[]', 0);

-- 2. Cap nhat chi so quai chua dung (mob 88,89,92,99,100,101,104,107,108)
UPDATE `mob_template` SET `hp` = 32000000 WHERE `id` = 92;  -- Godzila Hủy Diệt
UPDATE `mob_template` SET `hp` = 38000000 WHERE `id` = 104; -- Phù Thủy Hắc Ám
UPDATE `mob_template` SET `hp` = 18000000 WHERE `id` = 99;  -- Lõi Đỏ
UPDATE `mob_template` SET `hp` = 36000000 WHERE `id` = 107; -- Khủng Long Băng (Deinonychus)
UPDATE `mob_template` SET `hp` = 34000000 WHERE `id` = 108; -- Rắn Độc Ma Giới (Snake)
UPDATE `mob_template` SET `hp` = 20000000 WHERE `id` = 101; -- Lõi Băng Xanh
UPDATE `mob_template` SET `hp` = 45000000 WHERE `id` IN (88, 89); -- Hộ Vệ Quỷ Đỏ/Xanh
UPDATE `mob_template` SET `hp` = 25000000 WHERE `id` = 100; -- Thánh Thạch Vàng

-- 3. Tham chieu BossData Java (su dung lai 100% part 2099..2165 da lap trong DB):
--   BossID -963 | Ultimate Hearts        | map 193 | outfit {2144, 2145, 2146} | HP 1.8B
--   BossID -960 | Broly Super (3 pha)    | map 197 | outfit {2099/2102/2105, 2108, 2109} | HP 0.9B -> 1.4B -> 2.1B
--   BossID -961 | Gogeta Super UI-Ego    | map 200 | outfit {2122, 2125, 2126} | HP 2.6B
--   BossID -962 | Vegito CC Ultra Ego    | map 200 | outfit {2161, 2164, 2165} | HP 2.8B

-- 4. Goi y Xmap Client (Resources/TextData/AutoLinkMapsWaypoint.bytes):
--   193 197 200
--   GroupMapsXmap.bytes:  Map Mới (Mock)|New Expansion Maps -> 193 197 200