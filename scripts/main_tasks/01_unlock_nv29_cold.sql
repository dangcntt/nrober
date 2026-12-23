-- Mo NV 29: Chinh Phuc Vung Dat Lanh (va khoa moc ket thuc tai id 30)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 31;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(29, 'Chinh Phục Vùng Đất Lạnh', 'Đến Cánh đồng tuyết (map Cold)\nĐạt 20 tỷ sức mạnh\nTiêu diệt 10.000 quái vùng đất lạnh\nTiêu diệt Boss Cooler\nBáo cáo với %10\n- Thưởng: 50Tr SM/TN, 100Tr vàng, 200 ngọc, 2 Thỏi vàng'),
(30, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 29;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(29, 125, 'Đến Cánh đồng tuyết', 1, 'Tới khu vực Cold (Cánh đồng tuyết, Rừng tuyết, Hang băng...)', -1, 105),
(29, 126, 'Đạt 20 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 20 tỷ sức mạnh', -1, -1),
(29, 127, 'Tiêu diệt 10.000 quái vùng đất lạnh', 10000, 'Đánh quái tại các bản đồ vùng đất lạnh (Cold)', -1, 105),
(29, 128, 'Tiêu diệt Boss Cooler', 1, 'Săn và hạ gục Boss Cooler tại vùng đất lạnh', -1, 105),
(29, 129, 'Báo cáo với %10', 1, 'Quay về báo cáo với %10', -5, -9),
(30, 130, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
