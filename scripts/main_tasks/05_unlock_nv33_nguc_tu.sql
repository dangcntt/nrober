-- Mo NV 33: Pha Vo Hanh Tinh Nguc Tu (va khoa moc ket thuc tai id 34)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 35;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(33, 'Phá Vỡ Hành Tinh Ngục Tù', 'Đến Hành tinh ngục tù\nĐạt 75 tỷ sức mạnh\nTiêu diệt 16.000 quái Hành tinh ngục tù\nTiêu diệt Boss Cumber\nTiêu diệt Boss Fu Ngục Tù\nBáo cáo với Whis\n- Thưởng: 500Tr SM/TN, 1 Tỷ vàng, 1.000 ngọc, 5 Thỏi vàng'),
(34, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 33;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(33, 147, 'Đến Hành tinh ngục tù', 1, 'Di chuyển tới Hành tinh ngục tù', -1, 155),
(33, 148, 'Đạt 75 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 75 tỷ sức mạnh', -1, -1),
(33, 149, 'Tiêu diệt 16.000 quái Hành tinh ngục tù', 16000, 'Đánh 16.000 quái tại Hành tinh ngục tù (155)', -1, 155),
(33, 150, 'Tiêu diệt Boss Cumber', 1, 'Hạ gục Boss Cumber tại Hành tinh ngục tù', -1, 155),
(33, 151, 'Tiêu diệt Boss Fu Ngục Tù', 1, 'Hạ gục Boss Fu tại Hành tinh ngục tù', -1, 155),
(33, 152, 'Báo cáo với Whis', 1, 'Quay về báo cáo với Whis', 56, 154),
(34, 153, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
