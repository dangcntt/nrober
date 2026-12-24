-- ============================================================================
-- Sprint 4A Pre-Flight Database Patch (Idempotent - MySQL 8 / MariaDB 10)
-- Va 3 loi DB ton dong do kiem toan FE phat hien:
--   1. Bo sung map_template id = 168 (khop 12 Boss DHVT trong BossesData.java)
--   2. Sua icon_id bi thieu (20097 -> 12272) cho item 1851 (Broly Nes)
--   3. Sua idEffect bi thieu (217 -> 230) cho danh hieu 19 (Ke pha Nguc Tu)
-- ============================================================================

-- 1. Bo sung map_template id = 168 (copy cau hinh chuan tu map 129 - Dai hoi vo thuat)
INSERT IGNORE INTO map_template (
    id, NAME, zones, max_player, data, type, planet_id, bg_type,
    tile_id, bg_id, waypoints, mobs, npcs, is_map_double
) VALUES (
    168, 'Đại hội võ thuật', 10, 15, '[0,2,0,23,8]', 0, 2, 0,
    23, 8, '[]', '[]', '[]', 0
);

-- 2. Sua icon_id cho item 1851 (Broly Nes): 20097 (khong ton tai) -> 12272 (Broly Base x1..x4)
UPDATE item_template
SET icon_id = 12272
WHERE id = 1851
  AND icon_id = 20097;

-- 3. Sua idEffect cho danh hieu 19 (Ke pha Nguc Tu): 217 (thieu file) -> 230 (co du DataEffect_230 & ImgEffect_230 x1..x4)
UPDATE data_badges
SET idEffect = 230
WHERE id = 19
  AND idEffect = 217;
