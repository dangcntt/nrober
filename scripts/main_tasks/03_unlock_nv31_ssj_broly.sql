-- Mo NV 31: Hanh Tinh Bill & SSJ Broly (va khoa moc ket thuc tai id 32)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 33;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(31, 'Hành Tinh Bill & SSJ Broly', 'Đến Hành tinh Bill\nĐạt 45 tỷ sức mạnh\nTiêu diệt 14.000 quái Map Riêng Tư / Cold\nTiêu diệt Siêu Boss SSJ Broly\nBáo cáo với Whis\n- Thưởng: 200Tr SM/TN, 300Tr vàng, 500 ngọc, 3 Thỏi vàng'),
(32, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 31;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(31, 135, 'Đến Hành tinh Bill', 1, 'Di chuyển tới Hành tinh Bill', -1, 154),
(31, 136, 'Đạt 45 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 45 tỷ sức mạnh', -1, -1),
(31, 137, 'Tiêu diệt 14.000 quái Map Riêng Tư hoặc Vùng Đất Lạnh', 14000, 'Đánh quái tại Map riêng tư (164) hoặc cụm Cold (105–110)', -1, 164),
(31, 138, 'Tiêu diệt Siêu Boss SSJ Broly', 1, 'Hạ gục Siêu Boss SSJ Broly trên Hành tinh Bill', -1, 154),
(31, 139, 'Báo cáo với Whis', 1, 'Gặp Whis tại Hành tinh Bill', 56, 154),
(32, 140, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
