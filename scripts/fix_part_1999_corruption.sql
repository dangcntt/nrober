-- ============================================================================
-- Fix corrupted `part` rows causing NR_part misalignment at index 2000+
-- (Làng Aru / Mori / Kakarot NPC 79 Cây thông Noel missing sprite & HUD crash)
-- Idempotent - MySQL 8 / MariaDB 10 compatible (UTF-8mb4)
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Fix part 1999 (type=0 requires 3 elements, had only 2 -> shifted 4 bytes!)
UPDATE `part`
SET `data` = '[[15288,0,10],[2955,0,0],[2955,0,0]]'
WHERE `id` = 1999 AND `type` = 0 AND `data` = '[[15288,0,10],[2955,0,0]]';

-- 2. Fix duplicate id=1949 at row 1919 (icon 21326) back to id=1919
UPDATE `part`
SET `id` = 1919
WHERE `id` = 1949 AND `type` = 2 AND `data` LIKE '[[21326,%'
LIMIT 1;

-- 3. Verification queries
SELECT id, type, JSON_LENGTH(REPLACE(REPLACE(data, '\r', ''), '\n', '')) AS elem_count, data
FROM `part`
WHERE `id` IN (1919, 1949, 1999, 2000, 2003, 2004, 2005)
ORDER BY `id`;

SELECT `id`, COUNT(*) AS cnt
FROM `part`
GROUP BY `id`
HAVING COUNT(*) > 1;
