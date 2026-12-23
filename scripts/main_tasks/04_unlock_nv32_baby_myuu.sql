-- Mo NV 32: Phong Thi Nghiem Myuu (va khoa moc ket thuc tai id 33)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 34;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(32, 'Phòng Thí Nghiệm Myuu', 'Đến Phòng thí nghiệm Myuu\nĐạt 60 tỷ sức mạnh\nTiêu diệt 15.000 quái Sa mạc hoang vu\nTiêu diệt Baby (3 dạng: Baby, Baby Vegeta, Super Baby)\nBáo cáo với Dr. Myuu\n- Thưởng: 300Tr SM/TN, 500Tr vàng, 500 ngọc, 5 Thỏi vàng'),
(33, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 32;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(32, 140, 'Đến Phòng thí nghiệm Myuu', 1, 'Gặp Dr. Myuu để vào Phòng thí nghiệm Myuu', -1, 166),
(32, 141, 'Đạt 60 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 60 tỷ sức mạnh', -1, -1),
(32, 142, 'Tiêu diệt 15.000 quái Sa mạc hoang vu', 15000, 'Đánh 15.000 quái tại Sa mạc hoang vu (165)', -1, 165),
(32, 143, 'Tiêu diệt Baby', 1, 'Hạ gục Boss Baby (dạng 1)', -1, 166),
(32, 144, 'Tiêu diệt Baby Vegeta', 1, 'Hạ gục Boss Baby Vegeta (dạng 2)', -1, 166),
(32, 145, 'Tiêu diệt Super Baby', 1, 'Hạ gục Boss Super Baby (dạng 3)', -1, 166),
(32, 146, 'Báo cáo với Dr. Myuu', 1, 'Gặp Dr. Myuu báo cáo chiến thắng', 83, 166),
(33, 147, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
