-- ============================================================================
-- Redesign scenic Map UI props for 14 new maps:
--   Thap Vo Tan (6): 167, 169, 170, 171, 172, 173
--   Bang Chien  (3): 186, 187, 188
--   Vu Tru 6 & Ma Gioi (3): 193, 197, 200
--   Dia Nguc & Ma Vuong (2): 195, 196
-- Adds 32 bg_item_template rows: id=597..628, image_id=500..531.
-- Paired with data/item_bg_temp/x{1..4}/*.png and data/map/item_bg_map_data/*.
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF, ZERO USE statements.
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `bg_item_template` (`id`, `image_id`, `layer`, `dx`, `dy`) VALUES
  (597, 500, 1, -6, 14), -- tw_pillar (Trụ Cổ Tháp Vô Tận, 36x88)
  (598, 501, 1, -24, 2), -- tw_arch (Cổng Đá Khởi Nguồn, 72x76)
  (599, 502, 1, -2, 4), -- tw_banner (Cờ Hiệu Vô Tận, 28x72)
  (600, 503, 2, -4, 4), -- tw_brazier (Lò Lửa Linh Khí, 32x48)
  (601, 504, 2, -5, 20), -- tw_rune (Bia Cổ Phù Văn, 34x56)
  (602, 505, 1, -8, 20), -- tw_wind_spire (Tháp Cuồng Phong, 40x82)
  (603, 506, 1, -5, 8), -- tw_dark_totem (Cột Hắc Ám, 34x70)
  (604, 507, 1, -28, 16), -- tw_boss_throne (Ngai Boss Tối Cao, 80x86)
  (605, 508, 1, -5, 22), -- cw_td_banner (Cờ Bang Trái Đất, 34x78)
  (606, 509, 1, -12, 2), -- cw_td_statue (Tượng Chiến Binh TĐ, 48x76)
  (607, 510, 1, -21, 12), -- cw_td_fort (Lũy Thành Trái Đất, 66x42)
  (608, 511, 1, -5, 22), -- cw_nm_banner (Cờ Bang Namếc, 34x78)
  (609, 512, 1, -10, 18), -- cw_nm_totem (Trụ Rồng Namếc, 44x84)
  (610, 513, 1, -17, 0), -- cw_nm_shrine (Đài Đá Namek, 58x54)
  (611, 514, 1, -5, 22), -- cw_xd_banner (Cờ Bang Xayda, 34x78)
  (612, 515, 1, -15, 18), -- cw_xd_pillar (Pháo Đài Xayda, 54x84)
  (613, 516, 2, -8, 10), -- u6_crystal (Tinh Thể Hủy Diệt, 40x68)
  (614, 517, 1, -7, 12), -- u6_pylon (Cột Lõi Vũ Trụ 6, 38x90)
  (615, 518, 1, -20, 22), -- u6_ring_altar (Đài Lõi Hakai, 64x56)
  (616, 519, 1, -9, 20), -- fr_ice_spire (Mũi Băng Vực Sâu, 42x84)
  (617, 520, 2, -14, 10), -- fr_ice_vent (Miệng Phun Khí Băng, 52x44)
  (618, 521, 1, -26, 0), -- fr_abyss_arch (Cổng Băng Ma Giới, 76x78)
  (619, 522, 1, -8, 6), -- sp_gold_pillar (Trụ Cung Điện, 40x96)
  (620, 523, 2, -11, 14), -- sp_relic_orb (Thánh Tích Tối Thượng, 46x62)
  (621, 524, 2, -10, 0), -- hl_lava_geyser (Cột Dung Nham, 44x78)
  (622, 525, 1, -27, 2), -- hl_obsidian_arch (Vòm Đá Hắc Diện, 78x76)
  (623, 526, 2, -5, 0), -- hl_skull_brazier (Lò Hồn Địa Ngục, 34x52)
  (624, 527, 1, -11, 6), -- hl_spike_rock (Đá Núi Lửa Sắc, 46x48)
  (625, 528, 1, -29, 10), -- dm_gate (Cổng Thành Ma Vương, 82x92)
  (626, 529, 2, -2, 8), -- dm_lantern (Đèn Lồng Linh Hồn, 28x68)
  (627, 530, 1, -7, 8), -- dm_spire (Tháp Nhọn Ma Vương, 38x94)
  (628, 531, 2, -8, 18) -- dm_sword_stone (Ma Kiếm Cắm Đá, 40x60)
ON DUPLICATE KEY UPDATE
  `image_id` = VALUES(`image_id`),
  `layer` = VALUES(`layer`),
  `dx` = VALUES(`dx`),
  `dy` = VALUES(`dy`);
