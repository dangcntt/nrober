-- ============================================================================
-- Fix mount sprite sheet n_frame mismatches in img_by_name
-- Root cause: mount_14_1 (#1172 Xe heo tuan loc) has 8 vertical frames (1024x7040)
--   but DB had n_frame=4, causing 2 stacked frames (x2) far above/below the player.
--   Also fixes mount_3_1 (#735 Long den ca chep: 4 frames) and mount_11_1 (#1092 Gay Quy Lao: 3 frames).
-- Idempotent, UTF-8 no BOM, LF endings, zero USE.
-- After import: RESTART Java server so Manager.IMAGES_BY_NAME reloads new n_frame values.
-- ============================================================================

SET NAMES utf8mb4;

UPDATE `img_by_name` SET `n_frame` = 8 WHERE `name` = 'mount_14_1';
UPDATE `img_by_name` SET `n_frame` = 4 WHERE `name` = 'mount_3_1';
UPDATE `img_by_name` SET `n_frame` = 3 WHERE `name` = 'mount_11_1';

SELECT `id`, `name`, `n_frame`
  FROM `img_by_name`
 WHERE `name` IN ('mount_14_1', 'mount_3_1', 'mount_11_1')
 ORDER BY `name`;
