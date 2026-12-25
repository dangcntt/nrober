-- ============================================================================
-- SPRINT 4B: 3 Ban Do Moi (193, 197, 200), 9 Quai Endgame & Forum Post #123
-- Idempotent migration (UTF-8 without BOM)
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Upsert 3 map_template rows (exact schema from sql/nro_dev_latest.sql)
INSERT INTO `map_template` (`id`, `NAME`, `zones`, `max_player`, `data`, `type`, `planet_id`, `bg_type`, `tile_id`, `bg_id`, `waypoints`, `mobs`, `npcs`, `is_map_double`) VALUES
  (193,'Lõi Hủy Diệt U6',8,15,'[0,2,0,22,29]',0,2,0,29,22,'[["Hành tinh Bill",0,504,24,528,0,0,154,600,312],["Vực Băng Ma Giới",1656,504,1680,528,0,0,197,80,528]]','[[92,1,32000000,260,528],[99,1,18000000,480,528],[104,1,38000000,720,528],[92,1,32000000,960,528],[99,1,18000000,1200,528],[104,1,38000000,1420,528],[104,1,38000000,384,384],[99,1,18000000,1272,384],[92,1,32000000,828,288]]','[]',0)
ON DUPLICATE KEY UPDATE
  `NAME` = VALUES(`NAME`),
  `zones` = VALUES(`zones`),
  `max_player` = VALUES(`max_player`),
  `data` = VALUES(`data`),
  `type` = VALUES(`type`),
  `planet_id` = VALUES(`planet_id`),
  `bg_type` = VALUES(`bg_type`),
  `tile_id` = VALUES(`tile_id`),
  `bg_id` = VALUES(`bg_id`),
  `waypoints` = VALUES(`waypoints`),
  `mobs` = VALUES(`mobs`),
  `npcs` = VALUES(`npcs`),
  `is_map_double` = VALUES(`is_map_double`);

INSERT INTO `map_template` (`id`, `NAME`, `zones`, `max_player`, `data`, `type`, `planet_id`, `bg_type`, `tile_id`, `bg_id`, `waypoints`, `mobs`, `npcs`, `is_map_double`) VALUES
  (197,'Vực Băng & Biển Sâu Ma Giới',8,15,'[0,2,5,25,25]',0,2,5,25,25,'[["Lõi Hủy Diệt U6",0,504,24,528,0,0,193,1580,528],["Cung Điện Tối Thượng",1968,504,1992,528,0,0,200,80,528]]','[[107,1,36000000,280,528],[108,1,34000000,560,528],[101,1,20000000,840,528],[107,1,36000000,1120,528],[108,1,34000000,1400,528],[101,1,20000000,1680,528],[108,1,34000000,444,384],[101,1,20000000,1524,384],[107,1,36000000,984,288]]','[]',0)
ON DUPLICATE KEY UPDATE
  `NAME` = VALUES(`NAME`),
  `zones` = VALUES(`zones`),
  `max_player` = VALUES(`max_player`),
  `data` = VALUES(`data`),
  `type` = VALUES(`type`),
  `planet_id` = VALUES(`planet_id`),
  `bg_type` = VALUES(`bg_type`),
  `tile_id` = VALUES(`tile_id`),
  `bg_id` = VALUES(`bg_id`),
  `waypoints` = VALUES(`waypoints`),
  `mobs` = VALUES(`mobs`),
  `npcs` = VALUES(`npcs`),
  `is_map_double` = VALUES(`is_map_double`);

INSERT INTO `map_template` (`id`, `NAME`, `zones`, `max_player`, `data`, `type`, `planet_id`, `bg_type`, `tile_id`, `bg_id`, `waypoints`, `mobs`, `npcs`, `is_map_double`) VALUES
  (200,'Cung Điện Tối Thượng',6,15,'[0,0,0,33,42]',0,0,0,42,33,'[["Vực Băng Ma Giới",0,504,24,528,0,0,197,1900,528]]','[[88,1,45000000,300,528],[89,1,45000000,620,528],[100,1,25000000,940,528],[88,1,45000000,1260,528],[89,1,45000000,1580,528],[100,1,25000000,1900,528],[89,1,45000000,480,384],[100,1,25000000,1656,384],[88,1,45000000,1068,288]]','[]',0)
ON DUPLICATE KEY UPDATE
  `NAME` = VALUES(`NAME`),
  `zones` = VALUES(`zones`),
  `max_player` = VALUES(`max_player`),
  `data` = VALUES(`data`),
  `type` = VALUES(`type`),
  `planet_id` = VALUES(`planet_id`),
  `bg_type` = VALUES(`bg_type`),
  `tile_id` = VALUES(`tile_id`),
  `bg_id` = VALUES(`bg_id`),
  `waypoints` = VALUES(`waypoints`),
  `mobs` = VALUES(`mobs`),
  `npcs` = VALUES(`npcs`),
  `is_map_double` = VALUES(`is_map_double`);

-- 2. Upsert 9 mob_template rows (exact schema from sql/nro_dev_latest.sql)
INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (92,1,'Godzila Hủy Diệt',32000000,33,2,43,8,20)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (99,1,'Lõi Đỏ',18000000,33,1,47,6,15)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (104,4,'Phù Thủy Hắc Ám',38000000,33,1,47,9,25)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (107,1,'Khủng Long Băng',36000000,33,2,30,8,22)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (108,1,'Rắn Độc Ma Giới',34000000,33,2,66,8,22)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (101,1,'Lõi Băng Xanh',20000000,33,1,47,6,15)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (88,1,'Hộ Vệ Quỷ Đỏ',45000000,33,2,66,10,28)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (89,1,'Hộ Vệ Quỷ Xanh',45000000,33,2,62,10,28)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

INSERT INTO `mob_template` (`id`, `TYPE`, `NAME`, `hp`, `range_move`, `speed`, `dart_Type`, `percent_dame`, `percent_tiem_nang`) VALUES
  (100,1,'Thánh Thạch Vàng',25000000,33,1,47,7,18)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`),
  `NAME` = VALUES(`NAME`),
  `hp` = VALUES(`hp`),
  `range_move` = VALUES(`range_move`),
  `speed` = VALUES(`speed`),
  `dart_Type` = VALUES(`dart_Type`),
  `percent_dame` = VALUES(`percent_dame`),
  `percent_tiem_nang` = VALUES(`percent_tiem_nang`);

-- 3. Upsert Forum Post #123 (Guide for Maps 193/197/200 & 4 Super Bosses)
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES
  (123,'[CẬP NHẬT LỚN] 3 Bản Đồ Mới (193 · 197 · 200), 9 Quái Endgame & 4 Siêu Boss Thần Giới','[BANNER:maps_expansion]\n\n## 1. Cổng Vào & Lộ Trình Khám Phá\nBa bản đồ endgame hoàn toàn mới đã chính thức mở cửa, nối tiếp từ **Hành tinh Bill** sang **Vũ Trụ 6**, **Vực Băng Ma Giới** và **Cung Điện Tối Thượng**.\n\n> [!TIP] Để vào chuỗi bản đồ mới, hãy gặp **NPC Goku SSJ** (`Làng Aru`, Map 0) hoặc **NPC Whis** (`Hành tinh Bill`, Map 154). Yêu cầu sức mạnh tối thiểu **>= 15 Tỷ sức mạnh** (tài khoản Admin được bỏ qua điều kiện này).\n\n| Map ID | Tên Bản Đồ | Kích Thước | Số Khu | Max Người/Khu | Kết Nối Hai Chiều | Cơ Chế Đặc Biệt |\n|---|---|---|---|---|---|---|\n| **193** | Lõi Hủy Diệt U6 | `70×28` (`1680×672 px`) | 8 | 15 | `154 ↔ 193 ↔ 197` | Nền lõi năng lượng, 3 bệ nổi trên cao |\n| **197** | Vực Băng & Biển Sâu Ma Giới | `83×28` (`1992×672 px`) | 8 | 15 | `193 ↔ 197 ↔ 200` | Hiệu ứng tuyết rơi & **thanh Oxy** |\n| **200** | Cung Điện Tối Thượng | `90×28` (`2160×672 px`) | 6 | 15 | `197 ↔ 200` | Chiến trường cuối của 2 Siêu Boss Hợp Thể |\n\n> [!WARN] Tại **Map 197 (Vực Băng & Biển Sâu Ma Giới)** có cơ chế **tuyết rơi & thanh Oxy**. Hãy chuẩn bị kỹ trang bị kháng lạnh / hồi phục HP-KI trước khi đi sâu săn Boss!\n\n---\n\n## 2. Danh Sách 9 Quái Endgame Mới\nMỗi bản đồ bố trí **9 bãi quái** (3 quái mỗi loại), trải đều trên mặt đất chính và các bệ đá trên cao để tiện luyện sức mạnh và farm đồ:\n\n| Map ID | Mob ID | Tên Quái | HP | Dame (%) | TNSM (%) |\n|---|---|---|---|---|---|\n| **193** | `92` | Godzila Hủy Diệt | `32.000.000` | 8% | 20% |\n| **193** | `99` | Lõi Đỏ | `18.000.000` | 6% | 15% |\n| **193** | `104` | Phù Thủy Hắc Ám | `38.000.000` | 9% | 25% |\n| **197** | `107` | Khủng Long Băng | `36.000.000` | 8% | 22% |\n| **197** | `108` | Rắn Độc Ma Giới | `34.000.000` | 8% | 22% |\n| **197** | `101` | Lõi Băng Xanh | `20.000.000` | 6% | 15% |\n| **200** | `88` | Hộ Vệ Quỷ Đỏ | `45.000.000` | 10% | 28% |\n| **200** | `89` | Hộ Vệ Quỷ Xanh | `45.000.000` | 10% | 28% |\n| **200** | `100` | Thánh Thạch Vàng | `25.000.000` | 7% | 18% |\n\n---\n\n## 3. Bảng 4 Siêu Boss & Cơ Chế Chiến Đấu\n\n| Boss | Boss ID | Bản Đồ | HP | Cap Dame / Hit | Cơ Chế Đặc Biệt |\n|---|---|---|---|---|---|\n| **Ultimate Hearts** | `-963` | Map `193` | `1.800.000.000` | `4.000.000` | `<30% HP` bật **Khiên Lập Phương 40 đòn** (chỉ nhận **25%** dame; vỡ khiên bị **choáng 10s & nhận x1.5 dame**) |\n| **Broly Super 3 Pha** | `-960` | Map `197` | Base `900.000.000` → SSJ1 `1.400.000.000` → SSJ3 `1.900.000.000` | `3.500.000` | `<40% HP` mỗi pha bùng **bão tuyết** diện rộng |\n| **Gogeta Super UI-Ego** | `-961` | Map `200` | `2.000.000.000` | `4.500.000` | Luân phiên mỗi **20s** giữa **thế UI (né 25%)** và **thế Ego** |\n| **Vegito CC Ultra Ego** | `-962` | Map `200` | `2.100.000.000` | `4.500.000` | `<35% HP` bật **Khiên Tím 35 đòn** (chỉ nhận **30%** dame) |\n\n---\n\n## 4. Phần Thưởng Rơi Từ 4 Siêu Boss\n\n> [!REWARD] Tất cả cải trang Siêu Boss rơi trực tiếp theo tỷ lệ công khai (**Vĩnh Viễn** hoặc **HSD 7 ngày**). Ngoài ra, **Đá nâng cấp +10** sẽ tự động mở rơi khi máy chủ bật tính năng tương ứng!\n\n- **Ultimate Hearts (`-963`, Map 193):** 3–5 **Thỏi vàng** (`457`), **35%** **Túi NR Băng** (`1895`), **CT Ultimate Hearts** (`1888`: **5% VV / 15% HSD 7 ngày**), **50%** **Ngọc Rồng 2–5★** (`15–18`), **30%** Đá nâng cấp +10 *(khi bật tính năng)*.\n- **Broly Super 3 Pha (`-960`, Map 197 — rơi ở pha 3):** 4–6 **Thỏi vàng** (`457`), **50%** **Túi NR Băng** (`1895`), ngẫu nhiên **CT Broly Super Base / SSJ1 / SSJ3** (`1871–1873`: **6% VV / 18% HSD 7 ngày**), **35%** Đá nâng cấp +10 *(khi bật tính năng)*.\n- **Gogeta Super UI-Ego (`-961`, Map 200):** 5–8 **Thỏi vàng** (`457`), **50%** **Túi NR Băng** (`1895`), ngẫu nhiên **CT Gogeta Ego / UI-Ego** (`1879–1880`: **5% VV / 15% HSD 7 ngày**), **40%** Đá nâng cấp +10 *(khi bật tính năng)*.\n- **Vegito CC Ultra Ego (`-962`, Map 200):** 5–8 **Thỏi vàng** (`457`), **50%** **Túi NR Băng** (`1895`), ngẫu nhiên **CT Vegito CC Blue / Ultra Ego** (`1893–1894`: **5% VV / 15% HSD 7 ngày**), **40%** Đá nâng cấp +10 *(khi bật tính năng)*.\n\n> [!TIP] Mẹo săn nhanh: Nên lập tổ đội từ 3–5 người có **sát thương liên tục** để phá nhanh **Khiên Lập Phương** của Ultimate Hearts (40 đòn) và **Khiên Tím** của Vegito CC Ultra Ego (35 đòn). Chúc toàn thể cư dân săn được cải trang vĩnh viễn!','admin',2,1,0,0)
ON DUPLICATE KEY UPDATE
  `tieude` = VALUES(`tieude`),
  `noidung` = VALUES(`noidung`),
  `username` = VALUES(`username`),
  `theloai` = VALUES(`theloai`),
  `ghimbai` = VALUES(`ghimbai`),
  `trangthai` = VALUES(`trangthai`);
