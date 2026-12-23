-- Sprint 1 DB Patch: Add NPC Dr. Myuu (id=83) to map 20 & map 166
-- Compatible with MySQL 8.x and MariaDB 10.x (idempotent, safe to re-run).
-- Reference snapshot inspected read-only from local DB `nro` (127.0.0.1:3307):
--   npc_template id=83: Dr. Myuu (head=258, body=259, leg=260, avatar=12097)
--   map_template id=20 (Vach nui den): npcs = '[[39,916,360],[6,180,288],[15,996,360]]'
--   map_template id=166 (Phong thi nghiem Myuu): npcs = '[]', waypoints = '[]'
-- Note: `map_template.npcs` is TEXT parsed by Manager.java as a JSON array of [npcId, x, y].
--       Adjust (x, y) below if needed after verifying NPC ground alignment in-game.

-- 1. Map 20 - Vach nui den: append [83,1080,360] if NPC 83 is not already present
UPDATE `map_template`
SET `npcs` = CASE
    WHEN TRIM(`npcs`) = '' OR TRIM(`npcs`) = '[]' THEN '[[83,1080,360]]'
    ELSE CONCAT(LEFT(TRIM(`npcs`), CHAR_LENGTH(TRIM(`npcs`)) - 1), ',[83,1080,360]]')
END
WHERE `id` = 20
  AND `npcs` NOT LIKE '%[83,%';

-- 2. Map 166 - Phong thi nghiem Myuu: set/append [83,240,360] if NPC 83 is not already present
UPDATE `map_template`
SET `npcs` = CASE
    WHEN TRIM(`npcs`) = '' OR TRIM(`npcs`) = '[]' THEN '[[83,240,360]]'
    ELSE CONCAT(LEFT(TRIM(`npcs`), CHAR_LENGTH(TRIM(`npcs`)) - 1), ',[83,240,360]]')
END
WHERE `id` = 166
  AND `npcs` NOT LIKE '%[83,%';

-- 3. Map 0 - Lang Aru: append NPC GokuSSJ [60,720,432] (teleports to Map 145 Vo Dai Sieu Cap) if not already present
-- Reference snapshot: npcs = '[[7,228,432],[67,590,432],[74,426,432],[84,950,432]]'
UPDATE `map_template`
SET `npcs` = CASE
    WHEN TRIM(`npcs`) = '' OR TRIM(`npcs`) = '[]' THEN '[[60,720,432]]'
    ELSE CONCAT(LEFT(TRIM(`npcs`), CHAR_LENGTH(TRIM(`npcs`)) - 1), ',[60,720,432]]')
END
WHERE `id` = 0
  AND `npcs` NOT LIKE '%[60,%';

-- Optional verification query:
-- SELECT `id`, `NAME`, `npcs` FROM `map_template` WHERE `id` IN (0, 20, 166);
