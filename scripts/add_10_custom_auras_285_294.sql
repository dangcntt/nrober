-- ============================================================================
-- 10 Bộ Hào Quang (Aura) mới hoàn toàn: DataEffect #285..#294
-- data_badges IDs #41..#50 (idempotent, UTF-8 without BOM)
-- Tương thích 100% client hiện tại qua CMD -66 & CMD -128 (không cần rebuild FE)
-- ============================================================================

INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
  (41, 285, -1, 'Hào Quang Bản Năng Vô Cực',      '[{"param":10,"id":50},{"param":10,"id":77},{"param":10,"id":103},{"param":5,"id":14}]'),
  (42, 286, -1, 'Hào Quang Bản Năng Hủy Diệt',    '[{"param":12,"id":50},{"param":8,"id":77},{"param":8,"id":103},{"param":6,"id":14}]'),
  (43, 287, -1, 'Hào Quang Siêu Xayda Thần Long', '[{"param":11,"id":50},{"param":9,"id":77},{"param":9,"id":103},{"param":5,"id":5}]'),
  (44, 288, -1, 'Hào Quang Thần Kiếm Băng Giá',   '[{"param":8,"id":50},{"param":12,"id":77},{"param":10,"id":103},{"param":5,"id":94}]'),
  (45, 289, -1, 'Hào Quang Phượng Hoàng Lửa',     '[{"param":12,"id":50},{"param":8,"id":77},{"param":8,"id":103},{"param":5,"id":5}]'),
  (46, 290, -1, 'Hào Quang Lôi Thần Hắc Ám',      '[{"param":11,"id":50},{"param":8,"id":77},{"param":11,"id":103},{"param":5,"id":14}]'),
  (47, 291, -1, 'Hào Quang Long Hồn Ngọc Lục Bảo','[{"param":9,"id":50},{"param":11,"id":77},{"param":11,"id":103},{"param":5,"id":95}]'),
  (48, 292, -1, 'Hào Quang Thiên Sứ Thánh Quang', '[{"param":8,"id":50},{"param":12,"id":77},{"param":12,"id":103},{"param":6,"id":94}]'),
  (49, 293, -1, 'Hào Quang Huyết Ma Chiến Thần',  '[{"param":13,"id":50},{"param":7,"id":77},{"param":7,"id":103},{"param":7,"id":5}]'),
  (50, 294, -1, 'Hào Quang Tinh Tú Vũ Trụ',       '[{"param":10,"id":50},{"param":10,"id":77},{"param":10,"id":103},{"param":6,"id":5}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`),
  `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`),
  `Options` = VALUES(`Options`);
