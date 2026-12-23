-- Sprint 4: Mo rong 7 nhiem vu chinh tuyen moi (NV 29 -> NV 35) & doi moc ket thuc sang NV 36
-- Moi NV 29 -> 35 deu co subtask danh 10.000 -> 20.000 quai (an toan short <= 32.767)
-- Chay an toan, idempotent, ho tro UTF-8 (luon chay voi --default-character-set=utf8mb4)
SET NAMES utf8mb4;

-- Cap nhat / them task_main_template (NV 29 -> NV 36)
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(29, 'Chinh Phục Vùng Đất Lạnh', 'Đến Cánh đồng tuyết (map Cold)\nĐạt 20 tỷ sức mạnh\nTiêu diệt 10.000 quái vùng đất lạnh\nTiêu diệt Boss Cooler\nBáo cáo với %10\n- Thưởng: 50Tr SM/TN, 100Tr vàng, 200 ngọc, 2 Thỏi vàng'),
(30, 'Thánh Địa & Black Goku', 'Đến Thánh Địa (Tây/Đông/Bắc/Nam)\nĐạt 30 tỷ sức mạnh\nTiêu diệt 12.000 quái Thánh Địa\nTiêu diệt Boss Black Goku\nBáo với Bunma tương lai\n- Thưởng: 100Tr SM/TN, 200Tr vàng, 300 ngọc, 3 Thỏi vàng'),
(31, 'Hành Tinh Bill & SSJ Broly', 'Đến Hành tinh Bill\nĐạt 45 tỷ sức mạnh\nTiêu diệt 14.000 quái Map Riêng Tư / Cold\nTiêu diệt Siêu Boss SSJ Broly\nBáo cáo với Whis\n- Thưởng: 200Tr SM/TN, 300Tr vàng, 500 ngọc, 3 Thỏi vàng'),
(32, 'Phòng Thí Nghiệm Myuu', 'Đến Phòng thí nghiệm Myuu\nĐạt 60 tỷ sức mạnh\nTiêu diệt 15.000 quái Sa mạc hoang vu\nTiêu diệt Baby (3 dạng: Baby, Baby Vegeta, Super Baby)\nBáo cáo với Dr. Myuu\n- Thưởng: 300Tr SM/TN, 500Tr vàng, 500 ngọc, 5 Thỏi vàng'),
(33, 'Phá Vỡ Hành Tinh Ngục Tù', 'Đến Hành tinh ngục tù\nĐạt 75 tỷ sức mạnh\nTiêu diệt 16.000 quái Hành tinh ngục tù\nTiêu diệt Boss Cumber\nTiêu diệt Boss Fu Ngục Tù\nBáo cáo với Whis\n- Thưởng: 500Tr SM/TN, 1 Tỷ vàng, 1.000 ngọc, 5 Thỏi vàng'),
(34, 'Heeters & Căn Cứ Red Ribbon', 'Đạt 95 tỷ sức mạnh\nTiêu diệt 18.000 quái Rừng băng giá / Sa mạc hoang vu\nTiêu diệt thủ lĩnh Heeter Elec\nTiêu diệt Gamma 1 hoặc Gamma 2\nTiêu diệt Cell Max & Black Fide\nBáo cáo với Granola\n- Thưởng: 1 Tỷ SM/TN, 1 Tỷ vàng, 1.500 ngọc, 8 Thỏi vàng'),
(35, 'Đỉnh Cao Cây Vũ Trụ', 'Đến Khu hang động\nĐạt 110 tỷ sức mạnh\nTiêu diệt 20.000 quái Rừng nguyên thủy\nTiêu diệt Super Janemba\nTiêu diệt Dark King Fu\nBáo cáo với Bardock\n- Thưởng: 2 Tỷ SM/TN, 2 Tỷ vàng, 2.000 ngọc, 10 Thỏi vàng'),
(36, '..', '...')
ON DUPLICATE KEY UPDATE
  `NAME` = VALUES(`NAME`),
  `detail` = VALUES(`detail`);

-- Lam sach subtask tu 29 tro len roi chen lai de dam bao thu tu va ducvupro chuan
DELETE FROM `task_sub_template` WHERE `task_main_id` >= 29;

INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
-- NV 29: Chinh Phuc Vung Dat Lanh (5 subtasks: 0..4)
(29, 125, 'Đến Cánh đồng tuyết', 1, 'Tới khu vực Cold (Cánh đồng tuyết, Rừng tuyết, Hang băng...)', -1, 105),
(29, 126, 'Đạt 20 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 20 tỷ sức mạnh', -1, -1),
(29, 127, 'Tiêu diệt 10.000 quái vùng đất lạnh', 10000, 'Đánh quái tại các bản đồ vùng đất lạnh (Cold)', -1, 105),
(29, 128, 'Tiêu diệt Boss Cooler', 1, 'Săn và hạ gục Boss Cooler tại vùng đất lạnh', -1, 105),
(29, 129, 'Báo cáo với %10', 1, 'Quay về báo cáo với %10', -5, -9),

-- NV 30: Thanh Dia & Black Goku (5 subtasks: 0..4)
(30, 130, 'Đến Thánh Địa', 1, 'Tới Tây, Đông, Bắc hoặc Nam Thánh Địa', -1, 156),
(30, 131, 'Đạt 30 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 30 tỷ sức mạnh', -1, -1),
(30, 132, 'Tiêu diệt 12.000 quái Thánh Địa', 12000, 'Hạ 12.000 quái tại 4 bản đồ Thánh Địa', -1, 156),
(30, 133, 'Tiêu diệt Boss Black Goku', 1, 'Săn và hạ gục Boss Black Goku ở tương lai', -1, 102),
(30, 134, 'Báo với Bunma tương lai', 1, 'Báo cáo kết quả cho Bunma tương lai', 37, 102),

-- NV 31: Hanh Tinh Bill & SSJ Broly (5 subtasks: 0..4)
(31, 135, 'Đến Hành tinh Bill', 1, 'Di chuyển tới Hành tinh Bill', -1, 154),
(31, 136, 'Đạt 45 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 45 tỷ sức mạnh', -1, -1),
(31, 137, 'Tiêu diệt 14.000 quái Map Riêng Tư hoặc Vùng Đất Lạnh', 14000, 'Đánh quái tại Map riêng tư (164) hoặc cụm Cold (105–110)', -1, 164),
(31, 138, 'Tiêu diệt Siêu Boss SSJ Broly', 1, 'Hạ gục Siêu Boss SSJ Broly trên Hành tinh Bill', -1, 154),
(31, 139, 'Báo cáo với Whis', 1, 'Gặp Whis tại Hành tinh Bill', 56, 154),

-- NV 32: Phong Thi Nghiem Myuu (7 subtasks: 0..6)
(32, 140, 'Đến Phòng thí nghiệm Myuu', 1, 'Gặp Dr. Myuu để vào Phòng thí nghiệm Myuu', -1, 166),
(32, 141, 'Đạt 60 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 60 tỷ sức mạnh', -1, -1),
(32, 142, 'Tiêu diệt 15.000 quái Sa mạc hoang vu', 15000, 'Đánh 15.000 quái tại Sa mạc hoang vu (165)', -1, 165),
(32, 143, 'Tiêu diệt Baby', 1, 'Hạ gục Boss Baby (dạng 1)', -1, 166),
(32, 144, 'Tiêu diệt Baby Vegeta', 1, 'Hạ gục Boss Baby Vegeta (dạng 2)', -1, 166),
(32, 145, 'Tiêu diệt Super Baby', 1, 'Hạ gục Boss Super Baby (dạng 3)', -1, 166),
(32, 146, 'Báo cáo với Dr. Myuu', 1, 'Gặp Dr. Myuu báo cáo chiến thắng', 83, 166),

-- NV 33: Pha Vo Hanh Tinh Nguc Tu (6 subtasks: 0..5)
(33, 147, 'Đến Hành tinh ngục tù', 1, 'Di chuyển tới Hành tinh ngục tù', -1, 155),
(33, 148, 'Đạt 75 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 75 tỷ sức mạnh', -1, -1),
(33, 149, 'Tiêu diệt 16.000 quái Hành tinh ngục tù', 16000, 'Đánh 16.000 quái tại Hành tinh ngục tù (155)', -1, 155),
(33, 150, 'Tiêu diệt Boss Cumber', 1, 'Hạ gục Boss Cumber tại Hành tinh ngục tù', -1, 155),
(33, 151, 'Tiêu diệt Boss Fu Ngục Tù', 1, 'Hạ gục Boss Fu tại Hành tinh ngục tù', -1, 155),
(33, 152, 'Báo cáo với Whis', 1, 'Quay về báo cáo với Whis', 56, 154),

-- NV 34: Heeters & Can Cu Red Ribbon (7 subtasks: 0..6)
(34, 153, 'Đạt 95 tỷ sức mạnh', 1, 'Rèn luyện đạt mốc 95 tỷ sức mạnh', -1, -1),
(34, 154, 'Tiêu diệt 18.000 quái Rừng băng giá hoặc Sa mạc hoang vu', 18000, 'Đánh quái tại Rừng băng giá (108–110) hoặc Sa mạc hoang vu (165)', -1, 108),
(34, 155, 'Tiêu diệt thủ lĩnh Heeter Elec', 1, 'Hạ lần lượt Oil -> Maki -> Gas -> Elec tại vùng băng giá', -1, 108),
(34, 156, 'Tiêu diệt Gamma 1 hoặc Gamma 2', 1, 'Hạ Gamma 1 hoặc Gamma 2 tại Phòng thí nghiệm Myuu', -1, 166),
(34, 157, 'Tiêu diệt Cell Max', 1, 'Hạ gục Cell Max tại Sa mạc hoang vu', -1, 165),
(34, 158, 'Tiêu diệt Black Fide', 1, 'Hạ gục Black Fide tại Sa mạc hoang vu', -1, 165),
(34, 159, 'Báo cáo với Granola', 1, 'Báo cáo cho Granola tại vùng băng giá', 76, 108),

-- NV 35: Dinh Cao Cay Vu Tru (6 subtasks: 0..5)
(35, 160, 'Đến Khu hang động', 1, 'Tới Khu hang động gặp Bardock', -1, 160),
(35, 161, 'Đạt 110 tỷ sức mạnh', 1, 'Vượt Whis Lv 20 và đạt mốc 110 tỷ sức mạnh', -1, -1),
(35, 162, 'Tiêu diệt 20.000 quái Rừng nguyên thủy', 20000, 'Đánh 20.000 quái tại cụm Rừng nguyên thủy (160–163)', -1, 161),
(35, 163, 'Tiêu diệt Super Janemba', 1, 'Hạ gục Super Janemba tại Rừng nguyên thủy', -1, 161),
(35, 164, 'Tiêu diệt Dark King Fu', 1, 'Phá khiên và hạ gục Dark King Fu', -1, 162),
(35, 165, 'Báo cáo với Bardock', 1, 'Quay về báo cáo cho Bardock tại Khu hang động', 70, 160),

-- NV 36: Moc ket thuc moi
(36, 166, 'Bạn đã hoàn thành toàn bộ nhiệm vụ chính tuyến!', -1, '', -1, -1);

-- Kiem tra ket qua
SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
SELECT COUNT(*) AS total_main_tasks FROM `task_main_template`;
SELECT COUNT(*) AS total_new_sub_tasks FROM `task_sub_template` WHERE `task_main_id` >= 29;
SELECT MAX(max_count) AS max_sub_count FROM `task_sub_template` WHERE `task_main_id` >= 29;
