-- ============================================================================
-- Redesign Endless Tower Maps (167, 169-173) with 6 full-width themed arenas
-- Paired with updated data/map/tile_map_data/* and data/map/item_bg_map_data/*
-- Source pairs (non-mirrored full-width maps safe on widescreen & mobile):
--   167 <- 50  (Thánh Địa Kaio,       30x20, tile=10, bg=11, bg_type=1)
--   169 <- 139 (Hành Tinh Potaufeu,   52x24, tile=9,  bg=8,  bg_type=0)
--   170 <- 154 (Hành Tinh Bill,       40x20, tile=29, bg=16, bg_type=0)
--   171 <- 97  (Thành Phố Phía Bắc,   70x22, tile=23, bg=8,  bg_type=100)
--   172 <- 105 (Cánh Đồng Tuyết Cold, 70x24, tile=24, bg=8,  bg_type=4)
--   173 <- 82  (Đỉnh Núi Khỉ Đen,     70x22, tile=20, bg=8,  bg_type=0)
-- Note for BE: bump DataGame.vsMap (7 -> 8) so clients auto-refresh map cache.
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF, zero USE statements.
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `map_template` (`id`,`NAME`,`zones`,`max_player`,`data`,`type`,`planet_id`,`bg_type`,`tile_id`,`bg_id`,`waypoints`,`mobs`,`npcs`,`is_map_double`) VALUES
  (167,'Tháp Vô Tận — Sảnh Chờ',10,15,'[0,0,1,10,11]',0,0,1,10,11,'[]','[]','[]',0),
  (169,'Tháp Vô Tận — Tầng Khởi Nguồn',20,4,'[0,2,0,9,8]',0,2,0,9,8,'[]','[[78,1,20000000,220,408],[79,1,20000000,380,408],[80,1,20000000,540,408],[81,1,20000000,700,408],[86,1,20000000,860,408],[78,1,20000000,1020,408]]','[]',0),
  (170,'Tháp Vô Tận — Tầng Cuồng Phong',20,4,'[0,0,0,29,16]',0,0,0,29,16,'[]','[[87,1,25000000,180,336],[92,1,32000000,330,336],[94,1,40000000,480,336],[99,1,18000000,630,336],[104,1,38000000,780,336]]','[]',0),
  (171,'Tháp Vô Tận — Tầng Hắc Ám',20,4,'[0,2,100,23,8]',0,2,100,23,8,'[]','[[96,1,42000000,240,384],[97,1,46000000,480,384],[98,1,46000000,720,384],[102,1,44000000,960,384],[104,1,38000000,1200,384],[96,1,42000000,1440,384]]','[]',0),
  (172,'Tháp Vô Tận — Tầng Thử Thách',20,4,'[0,2,4,24,8]',0,2,4,24,8,'[]','[[101,1,20000000,240,408],[105,1,38000000,480,408],[106,1,36000000,720,408],[107,1,36000000,960,408],[108,1,34000000,1200,408],[107,1,36000000,1440,408]]','[]',0),
  (173,'Tháp Vô Tận — Đài Boss',20,4,'[0,2,0,20,8]',0,2,0,20,8,'[]','[]','[]',0)
ON DUPLICATE KEY UPDATE
  `data` = VALUES(`data`),
  `planet_id` = VALUES(`planet_id`),
  `bg_type` = VALUES(`bg_type`),
  `tile_id` = VALUES(`tile_id`),
  `bg_id` = VALUES(`bg_id`),
  `mobs` = VALUES(`mobs`);
