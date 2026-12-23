-- Mo NV 35: Dinh Cao Cay Vu Tru (va khoa moc ket thuc tai id 36)
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 37;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(35, 'Đỉnh Cao Cây Vũ Trụ', 'Đến Khu hang động\nĐạt 110 tỷ sức mạnh\nTiêu diệt 20.000 quái Rừng nguyên thủy\nTiêu diệt Super Janemba\nTiêu diệt Dark King Fu\nBáo cáo với Bardock\n- Thưởng: 2 Tỷ SM/TN, 2 Tỷ vàng, 2.000 ngọc, 10 Thỏi vàng'),
(36, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 35;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(35, 160, 'Đến Khu hang động', 1, 'Tới Khu hang động gặp Bardock', -1, 160),
(35, 161, 'Đạt 110 tỷ sức mạnh', 1, 'Vượt Whis Lv 20 và đạt mốc 110 tỷ sức mạnh', -1, -1),
(35, 162, 'Tiêu diệt 20.000 quái Rừng nguyên thủy', 20000, 'Đánh 20.000 quái tại cụm Rừng nguyên thủy (160–163)', -1, 161),
(35, 163, 'Tiêu diệt Super Janemba', 1, 'Hạ gục Super Janemba tại Rừng nguyên thủy', -1, 161),
(35, 164, 'Tiêu diệt Dark King Fu', 1, 'Phá khiên và hạ gục Dark King Fu', -1, 162),
(35, 165, 'Báo cáo với Bardock', 1, 'Quay về báo cáo cho Bardock tại Khu hang động', 70, 160),
(36, 166, 'Bạn đã hoàn thành toàn bộ nhiệm vụ chính tuyến!', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
