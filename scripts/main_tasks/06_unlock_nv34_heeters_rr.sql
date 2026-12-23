-- Mo NV 34: Heeters & Can Cu Red Ribbon (va khoa moc ket thuc tai id 35)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 36;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(34, 'Heeters & Căn Cứ Red Ribbon', 'Đạt 95 tỷ sức mạnh\nTiêu diệt 18.000 quái Rừng băng giá / Sa mạc hoang vu\nTiêu diệt thủ lĩnh Heeter Elec\nTiêu diệt Gamma 1 hoặc Gamma 2\nTiêu diệt Cell Max & Black Fide\nBáo cáo với Granola\n- Thưởng: 1 Tỷ SM/TN, 1 Tỷ vàng, 1.500 ngọc, 8 Thỏi vàng'),
(35, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 34;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(34, 153, 'Đạt 95 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 95 tỷ sức mạnh', -1, -1),
(34, 154, 'Tiêu diệt 18.000 quái Rừng băng giá hoặc Sa mạc hoang vu', 18000, 'Đánh quái tại Rừng băng giá (108–110) hoặc Sa mạc hoang vu (165)', -1, 108),
(34, 155, 'Tiêu diệt thủ lĩnh Heeter Elec', 1, 'Hạ lần lượt Oil -> Maki -> Gas -> Elec tại vùng băng giá', -1, 108),
(34, 156, 'Tiêu diệt Gamma 1 hoặc Gamma 2', 1, 'Hạ Gamma 1 hoặc Gamma 2 tại Phòng thí nghiệm Myuu', -1, 166),
(34, 157, 'Tiêu diệt Cell Max', 1, 'Hạ gục Cell Max tại Sa mạc hoang vu', -1, 165),
(34, 158, 'Tiêu diệt Black Fide', 1, 'Hạ gục Black Fide tại Sa mạc hoang vu', -1, 165),
(34, 159, 'Báo cáo với Granola', 1, 'Báo cáo cho Granola tại vùng băng giá', 76, 108),
(35, 160, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
