-- ============================================================================
-- Sprint 3 (S2-4) Database Patch (Idempotent - MySQL 8 / MariaDB 10 compatible)
-- Place NPC 76 (Granola) on map 152 (Vung dat bang gia) and map 108 (Dong song bang)
-- ============================================================================

UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(76, 360, 336))
WHERE id = 152
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[76,%';

UPDATE map_template
SET npcs = JSON_ARRAY_APPEND(npcs, '$', JSON_ARRAY(76, 300, 336))
WHERE id = 108
  AND JSON_VALID(npcs) = 1
  AND npcs NOT LIKE '%[76,%';
