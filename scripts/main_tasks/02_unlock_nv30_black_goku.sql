-- Mo NV 30: Thanh Dia & Black Goku (va khoa moc ket thuc tai id 31)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 32;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(30, 'Thánh Địa & Black Goku', 'Đến Thánh Địa (Tây/Đông/Bắc/Nam)\nĐạt 30 tỷ sức mạnh\nTiêu diệt 12.000 quái Thánh Địa\nTiêu diệt Boss Black Goku\nBáo với Bunma tương lai\n- Thưởng: 100Tr SM/TN, 200Tr vàng, 300 ngọc, 3 Thỏi vàng'),
(31, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 30;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(30, 130, 'Đến Thánh Địa', 1, 'Tới Tây, Đông, Bắc hoặc Nam Thánh Địa', -1, 156),
(30, 131, 'Đạt 30 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 30 tỷ sức mạnh', -1, -1),
(30, 132, 'Tiêu diệt 12.000 quái Thánh Địa', 12000, 'Hạ 12.000 quái tại 4 bản đồ Thánh Địa', -1, 156),
(30, 133, 'Tiêu diệt Boss Black Goku', 1, 'Săn và hạ gục Boss Black Goku ở tương lai', -1, 102),
(30, 134, 'Báo với Bunma tương lai', 1, 'Báo cáo kết quả cho Bunma tương lai', 37, 102),
(31, 135, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
