-- =============================================================================
-- Sprint 4C: Fix Map 166 (Phòng thí nghiệm Myuu) fall-through, remove broken
-- Map 143 waypoint (-1), and relocate entrance-blocking / floating NPCs
-- Date: 2026-12-25 | Idempotent | UTF-8 without BOM
-- =============================================================================
SET NAMES utf8mb4;

UPDATE `map_template` SET `npcs` = '[[7, 228, 432], [67, 590, 432], [74, 426, 432], [84, 950, 432], [60, 720, 432], [79, 510, 432], [69, 820, 432], [66, 880, 432], [49, 1090, 432], [75, 1030, 432]]' WHERE `id` = 0;
UPDATE `map_template` SET `npcs` = '[[39, 984, 408], [13, 1068, 408], [21, 1205, 408], [81, 240, 288], [78, 1285, 408], [41, 1530, 408], [66, 660, 456], [52, 520, 384], [49, 1290, 408], [75, 550, 384]]' WHERE `id` = 5;
UPDATE `map_template` SET `npcs` = '[[6, 564, 432], [8, 300, 432], [74, 607, 432], [84, 853, 432], [79, 210, 432], [69, 750, 432], [66, 940, 432], [75, 690, 432]]' WHERE `id` = 7;
UPDATE `map_template` SET `npcs` = '[[9, 396, 408], [6, 252, 408], [74, 286, 408], [84, 953, 408], [79, 155, 408], [69, 780, 408], [66, 850, 408], [75, 710, 408]]' WHERE `id` = 14;
UPDATE `map_template` SET `npcs` = '[[76, 300, 552]]' WHERE `id` = 108;
UPDATE `map_template` SET `waypoints` = '["[\\"Con đường rắn độc\\",0,312,24,336,0,0,142,1140,336]"]' WHERE `id` = 143;
UPDATE `map_template` SET `npcs` = '[[76, 360, 432]]' WHERE `id` = 152;
UPDATE `map_template` SET `npcs` = '[[83, 240, 480]]' WHERE `id` = 166;
