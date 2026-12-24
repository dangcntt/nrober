-- ============================================================================
-- Sprint 2 Database Patch (Idempotent - MySQL 8 / MariaDB 10 compatible)
-- Khong tu dong chay vao DB; chay thu cong khi cap nhat server Sprint 2.
-- ============================================================================

-- 1. Waypoints Pho ban Giai cuu Mi Nuong (183 -> 184 -> 185)
--    Dinh dang JSON mang-trong-mang hop le (JSON_VALID = 1) va tuong thich 100%
--    voi bo parse trong server.Manager.java:816-820.
UPDATE map_template
SET waypoints = '[["Thành cổ 2",960,456,984,480,0,0,184,95,624]]'
WHERE id = 183
  AND (waypoints IS NULL OR waypoints = '[]' OR waypoints NOT LIKE '%184%');

UPDATE map_template
SET waypoints = '[["Đấu trường thành cổ",960,600,984,624,0,0,185,921,672]]'
WHERE id = 184
  AND (waypoints IS NULL OR waypoints = '[]' OR waypoints NOT LIKE '%185%');

-- 2. NPC 74 (Tori-Bot) tai map 84 (Sieu Thi) de mo Shop Thien Su / Osin
UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(74, 840, 336))
WHERE id = 84
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[74,%';

-- 3. NPC 78 (Ong gia Noel) & NPC 41 (Trung Thu) tai map 5 (Dao Kame)
UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(78, 880, 408))
WHERE id = 5
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[78,%';

UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(41, 780, 408))
WHERE id = 5
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[41,%';

-- 4. NPC 79 (Cay thong Noel) & NPC 69 (Tho Dai Ca) tai cac lang 0, 7, 14
--    Map 0: Lang Aru
UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(79, 320, 432))
WHERE id = 0
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[79,%';

UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(69, 800, 432))
WHERE id = 0
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[69,%';

--    Map 7: Lang Mori
UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(79, 430, 432))
WHERE id = 7
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[79,%';

UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(69, 730, 432))
WHERE id = 7
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[69,%';

--    Map 14: Lang Kakarot
UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(79, 520, 408))
WHERE id = 14
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[79,%';

UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(69, 760, 408))
WHERE id = 14
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[69,%';

-- 5. Danh hieu "Ke pha Nguc Tu" (id = 19, su dung idEffect = 230 co du DataEffect_230/ImgEffect_230 & idItem = 1288)
INSERT IGNORE INTO data_badges (id, idEffect, idItem, NAME, Options)
VALUES (
    19,
    230,
    1288,
    'Kẻ phá Ngục Tù',
    '[{"param":15,"id":50},{"param":15,"id":77},{"param":15,"id":103},{"param":30,"id":93}]'
);
