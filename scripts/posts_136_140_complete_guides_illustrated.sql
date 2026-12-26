-- ============================================================================
-- Posts #136-#140: Illustrated Encyclopedia Guides for Tra Thu Tuoi Tho
-- #136: Newbie Roadmap (Tasks 0-35, Bo Mong, Dr. Drief, Achievements, 7-Day/Mentor)
-- #137: Boss Atlas (Story, BigBoss, 4 Super Bosses 193/197/200, Tower, Guild, World)
-- #138: Equipment Upgrade & Crafting Bible (Pha Le, +10 Pity, SKH, TS/DTS, Giap 6)
-- #139: Porata Earrings BT1 -> BT4 Complete Guide (Verified Costs, Rates, Fusion, #1932)
-- #140: Pets 2.0, Dragon Balls, 5 Guild Dungeons, PvP, CS1-CS5 & 10 3-Layer Auras
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, pure LF, zero USE statements.
-- ============================================================================

SET NAMES utf8mb4;

-- ============================================================================
-- POST #136: CAM NANG TAN THU TOAN TAP (GHIM BAI = 1)
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
136,
'[CẨM NANG #1] Tân Thủ Toàn Tập: Từ 0 Sức Mạnh Đến Phá Đảo Chuỗi 35 Nhiệm Vụ',
'Vừa đặt chân xuống **Trái Đất**, **Namếc** hay **Xayda** và tự hỏi *"Nên bắt đầu từ đâu để leo lực chiến nhanh nhất mà không tốn công đi đường vòng?"* Đừng lo! Cuốn **Cẩm Nang Tân Thủ Toàn Tập** này sẽ cầm tay chỉ việc cho anh em từ những cú đấm Mộc Nhân đầu tiên cho đến khoảnh khắc hạ gục **Dark King Fu** ở nhiệm vụ **#35**, kèm trọn bộ mẹo ăn quà **Bò Mộng**, **Dr. Drief**, **Thành Tích**, **Tân Thủ 7 Ngày** và **Sư Phụ – Đệ Tử**!

> [!TIP] Muốn nhập **GiftCode**, nhờ **hỗ trợ NV 18 sang NV 19** hoặc **mở thành viên**, anh em Trái Đất ghé thẳng **Ông Gôhan (Nhà Gôhan — Map 21)**. Ngay khi mới tạo nhân vật, anh em đã được tặng sẵn **10.000 Ngọc Xanh**, **2.000 Vàng**, **10 Đậu thần cấp 5 (#63)** trong túi và **Rada cấp 1 (#12)** trong rương!

![Lộ trình Tân Thủ từ Khởi Tạo 3 Hành Tinh đến Phá Đảo Chuỗi 35 Nhiệm Vụ](images/guides/guide_newbie_roadmap.png)

---

## 1. Khởi Tạo Nhân Vật: Chọn Đúng Hành Tinh, Nhận Đúng Lợi Thế

Mỗi hành tinh mang một bản sắc chiến đấu riêng biệt — chọn đúng ngay từ đầu giúp hành trình cày cuốc nhẹ nhàng hơn gấp bội:

| Hành tinh | Bản đồ sinh ra | Nhà / Làng | Chỉ số gốc (HP / KI / SĐ) | Chiêu khởi đầu | Điểm mạnh nổi bật |
|---|---|---|---|---|---|
| **Trái Đất (0)** | Vách núi Aru (39) | Nhà Gôhan (21) / Làng Aru (0) | **200 / 100 / 10** | Dragon | Máu trâu, có **Quả Cầu Kênh Khi** kết liễu Boss **Kid Bư 14h** |
| **Namếc (1)** | Vách núi Moori (40) | Nhà Moori (22) / Làng Mori (7) | **100 / 200 / 10** | Demon | KI dồi dào, có **Hồi Sinh / Trị Thương** và **Hợp Thể Vĩnh Viễn** |
| **Xayda (2)** | Vực Plant (41) | Nhà Broly (23) / Làng Kakarot (14) | **100 / 100 / 15** | Galick | Sức đánh gốc cao nhất, bùng nổ **Biến Khỉ** & **Tự Sát** săn Boss |

Tài nguyên khởi đầu giống nhau cho cả 3 hành tinh: **2.000 Sức Mạnh & Tiềm Năng**, **1.000 Thể Lực**, **Đậu thần cấp 1** (sẵn **5 hạt** thu hoạch được ngay), **Áo + Quần vải** cơ bản và **10 lượt nhiệm vụ hằng ngày** tại Bò Mộng.

---

## 2. Chặng 1 (NV 0–12): Bước Chân Đầu Đời Lên 600K Sức Mạnh

Đây là giai đoạn "làm nóng tay" nhanh nhất, chỉ cần đi theo đúng mũi tên là qua vèo vèo:

| NV | Tên nhiệm vụ | Mục tiêu chính | Thưởng thực tế nhận ngay |
|---|---|---|---|
| **0** | Nhiệm vụ đầu tiên | Đi tới tọa độ x >= 635 ở Vách núi -> Về nhà -> Gặp Ông nhà -> Mở rương -> Thu hoạch đậu -> Báo cáo | **500 SM / 500 TN** |
| **1** | Nhiệm vụ tập luyện | Đánh **5 Mộc Nhân** -> Báo cáo Ông nhà | **2.000 SM / 2.000 TN**, **200.000 vàng** |
| **2** | Nhiệm vụ tìm thức ăn | Nhặt **10 Đùi gà (#73)** ở Đồi hoa cúc (1) / Đồi nấm tím (8) / Đồi hoang (15) | **2.700 SM / 2.700 TN**, **300.000 vàng**, 1 Đùi gà nướng |
| **3** | Nhiệm vụ sao băng | Cộng tiềm năng -> Nhặt **Đứa bé (#78)** tại Vách núi (39/40/41) | **5.000 SM / 5.000 TN**, **400.000 vàng** |
| **4 / 5 / 6** | Nhiệm vụ thử thách | Tiêu diệt **3 Khủng long mẹ**, **3 Lợn lòi mẹ**, **3 Quỷ đất mẹ** *(mỗi hành tinh theo thứ tự riêng)* | **500.000 vàng** + **9.500 / 23.000 / 23.500 SM & TN** |
| **7** | Nhiệm vụ giải cứu | Đạt **16.000 SM** -> Diệt **20 quái bay** (map 3/11/17) -> Nói chuyện Shop làng nhận **75 Capsule (#193)** | **4.000 SM/TN**, **500.000 vàng**, **75 Capsule bay** |
| **8** | Nhiệm vụ tìm ngọc | Đạt **40.000 SM** *(bắt buộc đủ SM mới tính!)* -> Tìm **Ngọc Rồng 7 sao** tại map đồi đầu | **4.500 SM/TN**, **500.000 vàng** |
| **9** | Nhiệm vụ bái sư | Tới **Đảo Kamê (5) / Đảo Guru (13) / Vách núi đen (20)** bái sư | **5.000 SM/TN**, **500.000 vàng** |
| **10** | Nhiệm vụ thử sức | Đạt **200.000 SM** -> Diệt **10 Ốc mượn hồn / Ốc sên / Heo Xayda mẹ** -> Nhận **Sách kỹ năng** (#94/#101/#108) | **5.500 SM/TN**, **500.000 vàng**, **1 Sách chiêu thức** |
| **11** | Gia tăng sức mạnh | Cán mốc **500.000 -> 550.000 -> 600.000 SM** *(chỉ tính từ đủ 500K!)* -> Về báo Ông nhà | **6.000 SM/TN**, **500.000 vàng** |
| **12** | Nhiệm vụ xin phép | Về nhà xin phép Ông nhà -> Báo cáo sư phụ | **6.500 SM/TN**, **500.000 vàng** |

> [!TIP] Ngay khi xong **NV 7**, hãy cất sẵn **75 viên Capsule (#193)** để di chuyển qua lại giữa các hành tinh chỉ trong một cú chạm — tiết kiệm cực nhiều thời gian chạy bộ!

---

## 3. Chặng 2 (NV 13–20): Gia Nhập Bang Hội & Đụng Độ Đội Fide

Từ đây, sức mạnh bang hội bắt đầu phát huy tối đa:

| NV | Tên nhiệm vụ | Mục tiêu chính | Thưởng |
|---|---|---|---|
| **13** | Gia nhập bang hội | **Phải vào hoặc lập Bang hội trước** rồi mới báo cáo sư phụ! | **7.000 SM/TN**, **500.000 vàng** |
| **14** | Bang hội đầu tiên | Diệt **30 Heo rừng (27)**, **30 Heo da xanh (31)**, **30 Heo Xayda (35)** *(2 người cùng bang trong khu được tính x2 tiến độ!)* | **7.500 SM/TN**, **500.000 vàng** |
| **15** | Bang hội thứ 2 | Diệt **30 Bulon (30)**, **30 Ukulele (34)**, **30 Quỷ mập (38)** *(cùng bang tính x2!)* | **8.000 SM/TN**, **500.000 vàng** |
| **16** | Tiêu diệt quái vật | Hạ **Tambourine (6)**, **Drum (10)**, **Akkuman (19)** | **8.500 SM/TN**, **500.000 vàng** |
| **17** | Giúp đỡ Cui | Tới map **19** nói chuyện với **Cui** | **9.000 SM/TN**, **500.000 vàng** |
| **18** | Nhiệm vụ bất khả thi | Diệt **500 Nappa, 400 Soldier, 300 Appule, 200 Raspberry, 100 Thằn lằn xanh** | **9.500 SM/TN**, **500.000 vàng** |
| **19** | Tìm diệt đệ tử | Hạ **Kuku (68–72)**, **Mập Đầu Đinh (63–67)**, **Rambo (74–77)** | **10.000 SM/TN**, **500.000 vàng** |
| **20** | Tiểu đội sát thủ | Đạt **600 triệu SM** -> Diệt đủ 5 thành viên **Số 4, Số 3, Số 2, Số 1, Tiểu Đội Trưởng** (map 79, 81–83) | **10.500 SM/TN**, **500.000 vàng** |

> [!IMPORTANT] Đang kẹt ở **NV 18** quá dài? Gặp **Ông Gôhan** chọn **"Hỗ trợ nhiệm vụ"** để được chuyển thẳng sang **NV 19 — Tìm diệt đệ tử Fide** *(không còn nhảy cóc mất NV 19 như trước!)*. Và nhớ rằng **NV 13 bắt buộc gia nhập bang** mới qua được để không bị kẹt ở NV 14–15 nhé!

---

## 4. Chặng 3 (NV 21–28): Tương Lai, Xên Bọ Hung & Địa Ngục Mabư

Đây là bước ngoặt mở khóa **Mở Thành Viên** miễn phí và loạt phần thưởng **Thỏi vàng** đầu tiên:

| NV | Tên nhiệm vụ | Mục tiêu chính | Thưởng |
|---|---|---|---|
| **21** | Chạm trán Fide đại ca | Đạt **2 tỷ SM** -> Hạ **Fide cấp 1, 2, 3** tại map **80** *(xong mốc này đủ điều kiện **Mở Thành Viên** tại Ông Gôhan!)* | **11.000 SM/TN**, **500.000 vàng** |
| **22** | Chú bé đến từ tương lai | Nói chuyện **Ca Lích** -> **Quy Lão (5)** -> **Bunma TL (102)** -> Diệt **1.000 Xên con cấp 1** | **11.500 SM/TN**, **500.000 vàng** |
| **23** | Robot sát thủ lần 1 | Tới map **93** -> Hạ **Android 19 & Dr. Kôrê** (spawn 93, 94, 96) -> Diệt **900 Xên con cấp 3** | **12.000 SM/TN**, **500.000 vàng** |
| **24** | Robot sát thủ lần 2 | Tới map **104** -> Hạ **Android 15, 14, 13** | **12.500 SM/TN**, **500.000 vàng** |
| **25** | Robot sát thủ lần 3 | Tới map **97** -> Hạ **Póc, Píc, King Kong** (97–99) -> Diệt **800 Xên con cấp 5** | **5 triệu SM/TN**, **10 triệu vàng**, **50 ngọc** |
| **26** | Chạm trán Xên bọ hung | Tới map **100** -> Hạ **Xên 3 cấp** -> Diệt **700 Xên con cấp 8** | **10 triệu SM/TN**, **20 triệu vàng**, **100 ngọc** |
| **27** | Cuộc dạo chơi của Xên | Đạt **10.000 Sức Đánh gốc** -> Nhặt **50 Capsule kì bí (#380)** -> Map **103**: hạ **7 Xên con** & **Siêu Bọ Hung** | **20 triệu SM/TN**, **30 triệu vàng**, **150 ngọc** |
| **28** | Cuộc đối đầu không cân sức | Gặp **Ôsin** -> Hạ **10 con mỗi loại**: Drabura, Pui Pui, Pui Pui 2, Yacôn, Drabura 2, Mabư | **30 triệu SM/TN**, **50 triệu vàng**, **200 ngọc**, **1 Thỏi vàng (#457)** |

---

## 5. Chặng 4 (NV 29–35): Hành Trình Đỉnh Cao Đến Cây Vũ Trụ

| NV | Tên nhiệm vụ | Mốc SM | Mục tiêu chính | Phần thưởng cực khủng |
|---|---|---|---|---|
| **29** | Chinh Phục Vùng Đất Lạnh | **20 tỷ** | **10.000 quái Cold (105–110)** + **Cooler** *(xuất hiện ở **map 110 — Hang băng**!)* | **50M SM/TN**, **100M vàng**, **200 ngọc**, **2 TV** |
| **30** | Thánh Địa & Black Goku | **30 tỷ** | **12.000 quái map Porata (156–159)** + **Black Goku** (92–94, 96–100, 102) | **100M SM/TN**, **200M vàng**, **300 ngọc**, **3 TV** |
| **31** | Hành Tinh Bill & SSJ Broly | **45 tỷ** | **14.000 quái (164 hoặc 105–110)** + **SSJ Broly (154)** -> Báo **Whis (154)** | **200M SM/TN**, **300M vàng**, **500 ngọc**, **3 TV** |
| **32** | Phòng Thí Nghiệm Myuu | **60 tỷ** | **15.000 quái map 165** + **Baby 3 pha (166)** -> Báo **Dr. Myuu (166)** | **300M SM/TN**, **500M vàng**, **500 ngọc**, **5 TV** |
| **33** | Phá Vỡ Hành Tinh Ngục Tù | **75 tỷ** | **16.000 quái map 155** + **Cumber & Fu Ngục Tù (155)** -> Báo **Whis** | **500M SM/TN**, **1 tỷ vàng**, **1.000 ngọc**, **5 TV** |
| **34** | Heeters & Căn Cứ Red Ribbon | **95 tỷ** | **18.000 quái (108–110/165)** + **Heeter Elec**, **Gamma 1 hoặc 2**, **Cell Max**, **Black Fide** -> Báo **Granola (108)** | **1 tỷ SM/TN**, **1 tỷ vàng**, **1.500 ngọc**, **8 TV** |
| **35** | Đỉnh Cao Cây Vũ Trụ | **110 tỷ** | **20.000 quái (160–163)** + **Super Janemba (161–163)** + **Dark King Fu (163)** -> Báo **Bardock (160)** | **2 tỷ SM/TN**, **2 tỷ vàng**, **2.000 ngọc**, **10 TV** |

> [!NOTE] Máy chủ hiện mở chính tuyến hoạt động đến hết **NV 35**. Sau khi cán mốc **NV 35**, hãy chuyển sang chinh phục **4 Siêu Boss map 193/197/200**, **Tháp Vô Tận 100 Tầng**, **Set Thần Hủy Diệt** và **Chuyển Sinh CS1–CS5** nhé!

> [!NOTE] **Cổng trang bị mở giới hạn sức mạnh (GHSM):** từ nay cả **Sư phụ & Đệ tử** (mở thường lẫn mở nhanh bằng vàng tại Quốc Vương, Tổ Sư Kaio, Whis, Đại Thiên Sứ) cần mặc đủ **5/5 Thần Linh** (#555–#567) để mở **40 → 80 tỷ**, **5/5 Hủy Diệt** (#650–#662) để mở **80 → 100 tỷ**, và **5/5 Thiên Sứ** (#1048–#1062) để mở **100 → 120 tỷ** *(Đại Thiên Sứ #1940–#1954 vẫn hợp lệ)*. Xem thêm tại **cong-cu.php#can-bang**.

---

## 6. Săn Quà Mỗi Ngày: Bò Mộng, Dr. Drief, Thành Tích, 7 Ngày & Sư Đồ

### 6.1. Nhiệm vụ hằng ngày — Bò Mộng (Map 47 & 84)
- Tối đa **10 nhiệm vụ / ngày** (làm mới lúc 0h). Nhớ chừa ít nhất **2 ô trống** trước khi trả nhiệm vụ.
- Đã mở trọn vẹn **5 bậc độ khó**: **Dễ (5.000 vàng + Bí ngô 7s)** · **Bình thường (20.000 vàng + Bí ngô 6s)** · **Khó (50.000 vàng + Bí ngô 5s)** · **Rất khó (200.000 vàng + Bí ngô 4s)** · **Địa ngục (500.000 vàng + Bí ngô 3s hoặc Cây thông #822 — mỗi nhân vật nhận 1 lần!)**.

### 6.2. Nhiệm vụ Bang hội — Dr. Drief (Map 153)
- Tối đa **5 lượt / ngày**, độ khó ngẫu nhiên 5 bậc, thưởng **10 / 20 / 30 / 40 / 50 Capsule Bang** (cộng trực tiếp vào điểm bang & quỹ Capsule Bang). *(Người chưa có bang giờ đây vẫn bấm về Đảo Kame bình thường!)*

### 6.3. Thành Tích (20 mốc — nhận Ngọc Xanh khủng)
- Cả **20 thành tích** đều đang theo dõi tự động từ Sức Mạnh, Cấp đậu thần, Online chăm chỉ đến Đập đồ, Săn Boss... Tổng thưởng cực lớn, riêng mốc **Tuyệt Kỹ Thành Thạo (#18)** trao trọn **50.000 Ngọc Xanh**! *(Hãy chừa ít nhất 1 ô trống trong hành trang khi bấm nhận.)*

### 6.4. Chuỗi Quà Tân Thủ 7 Ngày (Trong vòng 14 ngày đầu)
> [!REWARD] Tổng phần thưởng lên tới **7.600.000 vàng + 1.230 Ngọc Xanh** cùng hàng loạt vật phẩm khóa cực hời (**Dùng thử Bông Tai Porata #454 7 ngày**, **Capsule #194 7 ngày**, **Tự động luyện tập #521**, **Bùa**, **Xu Codex #1977**, **Vé Vòng Quay #1906** và **Huy hiệu #35 trong 30 ngày**!). Đừng quên bấm cả nút nhận **Điểm Danh (LOGIN)** lẫn **Mốc Sức Mạnh (MILESTONE)** trong bảng Hoạt Động nhé!

| Ngày | Điểm danh (LOGIN) | Mốc sức mạnh (MILESTONE) |
|---|---|---|
| **Ngày 1** | Online 15p + xong NV 3: **50 ngọc**, Rương Ngày 1 (#1980), 10 Đậu c5, Bùa/TDLT 1d | **40K SM** & xong NV 8: **100K vàng**, Bùa Trí Tuệ 7d |
| **Ngày 2** | Online 20p + xong NV 10: **80 ngọc**, Bùa 1d, combo buff c1 | **600K SM** + vào Bang + xong NV 11: **500K vàng** |
| **Ngày 3** | Online 25p + 1 NV Bò Mộng: **100 ngọc**, 5 Capsule bay | **10M SM**: **Bông Tai Porata 7d** + Bùa Đệ Tử 1d |
| **Ngày 4** | Online 30p + hạ 1 Boss: **120 ngọc**, vật phẩm hỗ trợ | **200M SM** + xong NV 19: **2M vàng**, **10 Xu Codex** |
| **Ngày 5** | Online 30p + xong NV 21: **150 ngọc**, **Rương Hộ Chiếu I (#1994)** | **2B SM**: **Capsule đặc biệt 7d** + **Vé đổi nội tại (#1913)** |
| **Ngày 6** | Online 30p + 3 NV Bò Mộng: **180 ngọc**, **Bình Oxy (#1993)** | **8B SM**: **5M vàng**, Bùa 1d |
| **Ngày 7** | Online 30p + đủ 5 Milestone: **250 ngọc**, **Rương Tốt Nghiệp 15B (#1981)** | **15B SM**: **300 ngọc**, **Vé Vòng Quay (#1906)** + **Danh hiệu #35 (30d)** |

### 6.5. Hệ Thống Sư Phụ – Đệ Tử (Mentor)
- **Điều kiện làm Sư Phụ:** từ **15 tỷ SM**, đã mở thành viên, tuổi tài khoản >= 7 ngày, nhận tối đa **3 học trò** cùng lúc và **6 học trò tốt nghiệp / tháng**.
- **Điều kiện làm Học Trò:** dưới **1,5 tỷ SM**, khác tài khoản / IP / thiết bị với sư phụ.
- **Tốt nghiệp (đạt 15 tỷ SM, gắn bó >= 48 giờ, hoàn thành >= 2 nhiệm vụ tuần):** Học trò nhận **Rương Đệ Tử Xuất Sư (#1983)**; Sư phụ nhận **Lệnh Bài Ân Sư (#1982)** + **150 Ngọc** + **Vé Vòng Quay (#1906)** + **100 điểm danh vọng** *(đủ 3 học trò tốt nghiệp mở khóa danh hiệu **Ân Sư Vũ Trụ #36 trong 365 ngày**!)*.

---

*Gõ ngay `helpme` trong game để mở bộ lệnh tiện ích, chuẩn bị hành trang và bắt đầu hành trình trở thành huyền thoại! Đọc tiếp **Bài #137 — Bách Khoa Săn Boss** để không bỏ lỡ bất kỳ kèo Thỏi vàng nào nhé!*',
'admin',
2,
1,
0,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);

-- ============================================================================
-- POST #137: BACH KHOA SAN BOSS TOAN TAP
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
137,
'[CẨM NANG #2] Bách Khoa Săn Boss: Từ Fide, Xên, Mabư Đến 4 Siêu Boss Thần Giới & Boss Thế Giới',
'Tiếng thông báo **Boss vừa xuất hiện** vang lên giữa đêm luôn là khoảnh khắc khiến mọi chiến binh **Trả Thù Tuổi Thơ** rạo rực nhất! Nhưng giữa hàng chục Boss cốt truyện, BigBoss, Tháp Vô Tận, Boss Bang 7 Tầng, World Boss Liên Khu và **4 Siêu Boss Thần Giới**, Boss nào rơi **Thỏi Vàng** ngon nhất? Boss nào có **Khiên**, **Né** và **Aura 3 Lớp đổi pha**? Cuốn **Bách Khoa Săn Boss** này đã kiểm chứng từng con số từ mã nguồn thực tế — mở ra là đi săn trúng phóc!

> [!TIP] Trước khi lao ra bãi, hãy gõ ngay `bosstime` *(hoặc `bosslist`, `sanboss`)* vào khung chat để xem danh sách Boss thế giới / mở rộng đang còn sống, khỏi mất công chạy tìm từng map!

![Bách Khoa Săn Boss 4 Tầng & 4 Siêu Boss Thần Giới](images/guides/guide_boss_atlas.png)

---

## 1. Bí Quyết Vàng Khi Săn Boss: Set Hủy Diệt & Top 3 Sát Thương

- **Bảng xếp hạng Top 3 Sát Thương:** khi đại Boss gục ngã, hệ thống tự tổng kết sát thương (gồm cả đòn từ **Đệ tử** dồn về chủ nhân) và vinh danh **Top 3** ngay tại khu vực.
- **Sức mạnh của Set Thần Hủy Diệt (opt 251–254):**
  - **Đủ 4 món:** **xuyên toàn bộ né đòn** của Boss thường, Siêu Boss, Boss Tháp và Boss Bang.
  - **Đủ 5 món:** **+35% sát thương lên Boss**, **xuyên 50% phần khiên chặn** và **trừ gấp đôi (2 hit) lớp khiên mỗi đòn**!
- **Cấm kỵ khi săn Boss:** đang cầm **Ngọc Rồng Namek** thì đòn đánh vào Boss bị ép còn **1 sát thương** — hãy cất/bỏ ngọc trước khi combat!

---

## 2. Nhóm Boss Cốt Truyện & Săn Thỏi Vàng (Mid → Late Game)

| Boss | Số lượng / Map | Hồi sinh | Máu (HP) theo pha | Cơ chế cần nhớ | Rơi đồ thực tế nổi bật |
|---|---|---|---|---|---|
| **Kuku / Mập Đầu Đinh / Rambo** | 5 con mỗi loại (68–72 / 63–67 / 74–77) | **10p** | 500K / 1M / 1,5M | Làm NV 19 | **100%** vàng 20–30K, **80%** NR 5–7s |
| **Tiểu Đội Sát Thủ** | 1 đội (79, 81–83) | **5p** | 25M / 30M / 30,5M / 40M / 50M | Xuất hiện cùng lúc | Vàng, **80%** NR 5–7s |
| **TĐST Namek / Bojack** | 1 đội (7–13, 25, 33, 34, 43 / 3–6, 27–30) | **5p / 15–30p** | 2,5M–5M / 20M–500M | Cả đội cùng ra | Nhiều **Ngọc Xanh (#77)**, CT ngẫu nhiên, NR 6–7s |
| **Fide Đại Ca** | 1 (80) | **10p** | **10M -> 20M -> 30M** | 3 pha (mốc NV 21) | Vàng, **80%** NR 5–7s |
| **Xên Bọ Hung** | 1 (100) | **30p** | **50M -> 100M -> 150M** | Hút người chơi tăng HP tối đa | Vàng, **80%** NR 5–7s |
| **Siêu Bọ Hung** | 1 + 7 Xên Con (103) | **30p** | **150M -> 200M** | Gọi 7 Xên Con, Tự Sát khi chết, Aura 50% HP, giảm còn 1/3 ST | **5%** Đồ TL, **30%** đồ 1–6 sao, **80%** NR 2–7s (1–3v) |
| **Cooler** | 1 (110 — Hang băng) | **30p** | **200M -> 500M** | Mốc NV 29 | **5%** Đồ TL, **5%** đồ sao, **80%** NR 2–7s (1–3v) |
| **Black Goku** | 2 (92–94, 96–100, 102) | **5p** | **500M -> 2 tỷ** | Pha 2 chia đôi ST | **5%** Đồ TL, **5%** đồ sao, **10%** NR 2–7s / Nhẫn #992 |
| **Baby** | 2 (166) | **10p** | **2 tỷ x 3 pha** | Giảm ST nhận vào (~35%) | **10%** Đồ TL, **1%** CT Baby (2–5d), **1–3 Thỏi vàng** |
| **SSJ Broly** | 1 (154) | **10p** | **1 tỷ -> 2 tỷ** | Pha 2 giảm còn 70% ST | Mảnh khỉ Oozaru (#1791–1793), **1–2 TV** (p1) / **3–5 TV** (p2) |
| **Cumber / Fu Ngục Tù** | 1 mỗi con (155) | **5p / 15p** | Cumber 500M->1,2B->2B / Fu 1,5B | Fu bật **khiên dưới 50% HP** | Cumber: **5%** Đồ TL; Fu: **3–5 TV** *(Đá +10 khi bật cờ)* |
| **Heeters** | 1 đội (108–110, 152) | **15p** | 600M / 750M / 1,2B / 1,5B | Gas dưới 50% HP hồi **30% HP & +30% ST** | Oil/Maki: 1 TV; Gas: 1 TV + NR1–2s; Elec: **2 TV** + NR1–2s |
| **Gamma 1 & 2** | 1 cặp (166) | **15p** | 1 tỷ / 1 tỷ | Xuất hiện song hành | 1 TV, buff c2, **5%** CT Android 21 kid (#1602) |
| **Cell Max / Black Fide** | 1 mỗi con (151, 165) | **15p** | **2 tỷ** | Cell Max đổi Aura ở 50% HP | **2 TV**, buff c2, **8%** CT Xên nhí / Fide vàng / Fide nhí |
| **Super Janemba / Dark King Fu** | 1 (161–163 / 163) | **15p / 20p** | 1,2 tỷ / **2 tỷ** | Dark King Fu thưởng điểm theo % HP gây ra | **1–3 TV**, buff c2 *(Đá +10 khi bật cờ)* |

---

## 3. Boss Khung Giờ Vàng & BigBoss Đặc Biệt

- **Golden Frieza (21h — Map 6, hồi sinh 5p):** HP **1 tỷ**, trần **giảm dần theo % máu hiện tại**, đi kèm **5 tia Death Beam**. **Đặc sản siêu hot:** cả Golden Frieza và mỗi tia Death Beam đều rơi **100% Cải trang Fide Vàng (#629, +20% SĐ/HP/KI, HSD 20 ngày)** — tối đa **6 CT mỗi lượt hạ!**
- **Mabư 12h (Map 114, 115, 117–120):** từ Drabura (20M) tới Mabư (100M, **20% né**, trần **50M**), rơi đồ TL/sao/NR + điểm sự kiện.
- **Mabư 14h (Map 127, 128):** 5 dạng 50M -> 150M, trần **giảm dần theo % máu hiện tại**. **Lưu ý sống còn:** **Kid Bư bắt buộc phải kết liễu bằng Quả Cầu Kênh Khi** (nếu không đòn cuối sẽ bị ép về **0** sát thương!).
- **Hirudegarn (BigBoss):** luôn nhận đúng **1% HP hiện tại/đòn**, 3 pha liên tiếp (chuyển pha 5s, hồi sinh 10p). Mỗi lần chuyển/chết pha rơi **30 x 32.000 vàng**, **20%** Quả Trứng (#568), **20%** Bình hút năng lượng (#1795), **2,5%** Áo Thần Linh!
- **Gấu Tướng Cướp (BigBoss):** giảm **95% ST nhận vào**, quật mỗi 0,3s cực đau — chia **50 Capsule Bang** theo % sát thương.
- **Broly / Super Broly (Map thường):** trần **1% HP tối đa/đòn**; hạ **Super Broly** khi chưa có đệ sẽ nhận ngay **Đệ tử thường**!

> [!NOTE] **Cân bằng mới — 5 Boss trần % máu hiện tại & tỉ lệ rơi đồ theo HP:**
> - **5 Boss không thuộc nhiệm vụ áp trần giảm dần theo % máu hiện tại:** **Mabư 14h**, **Super Bư**, **Siêu Bojack**, **Fide Vàng (Golden Frieza)** và **Heeter Gas**. Trần sát thương giảm mượt theo thanh máu còn lại: **100% HP → 5,0%**, **80% HP → 4,3%**, **50% HP → 3,2%**, **40% HP → 2,9%**, và giữ **sàn kết liễu ~0,33% maxHp** (tối thiểu 1).
> - **Tỉ lệ Boss rơi đồ co giãn theo HP (20% → 15%):** Boss ≤ 20M HP rơi **20,0%**, giảm dần về sàn **15,0%** từ 1,92 tỷ HP (VD: 400M → **19,0%**, 1,2B → **16,9%**, 2B → **15,0%**), cộng bonus **May Mắn tối đa +1,5%**. Áp dụng cho **Baby, Black Goku, Siêu Bọ Hung, Cooler, Cumber** và **9 Boss Mabư 12h**; **vật phẩm sự kiện (VPSK) giữ nguyên tỉ lệ gốc**. Tra nhanh tại **cong-cu.php#can-bang**!

---

## 4. Đỉnh Cao Thần Giới: 4 Siêu Boss Cụm Map Mở Rộng (193 / 197 / 200)

![Banner Cụm Map Mở Rộng 193, 197, 200 — 4 Siêu Boss Thần Giới](images/banner_maps_193_197_200.png)

Cả **4 Siêu Boss** đều **hiển thị Hào Quang 3 Lớp biến hình theo pha**, tự rời map nếu **15 phút** không có người đánh và hỗ trợ trọn vẹn hiệu ứng **Set Thần Hủy Diệt**!

| Siêu Boss | Map | Máu (HP) / ST | Hồi sinh | Trần 1 đòn (Gốc / THD 5p) | Khiên / Né / Đổi Aura | Phần thưởng cực phẩm |
|---|---|---|---|---|---|---|
| **Ultimate Hearts** (#-963) | **193** | **1,8 tỷ** / 150K | **30p** | **4,0M / 5,4M** | Dưới **30% HP**: **Khiên 40 hits** (lọt 25%, vỡ -> x1,5 ST trong 10s, tối đa **8,1M**!). Aura **#290 -> #292** | **2–3 TV**, **35%** Túi NR Băng (#1895), **5% VV / 15% 7d** CT Ultimate Hearts (#1888), **50%** NR 2–5s, **8%** CT Future Gohan SSJ2 (#1990) |
| **Broly Super** (#-960) | **197** | **3 pha: 900M -> 1,4 tỷ -> 1,9 tỷ** | **30p** | **3,5M / 4,725M** | Mỗi pha dưới 40% HP đổi Aura (**#291 -> #287 -> #291 -> #286**). Chỉ rơi đồ khi hạ xong **pha 3**! | **2–4 TV**, **50%** Túi NR Băng, **6% VV / 18% 7d** CT Broly (#1871–1873), **8%** CT Vegeta Giáp Đen (#1991) |
| **Gogeta UI-Ego** (#-961) | **200** | **2,0 tỷ** / 200K | **45p** | **4,5M / 6,075M** | Luân phiên mỗi **20s**: thế UI có **25% né** *(THD 4p xuyên né!)*. Aura **#285 -> #294** | **3–5 TV**, **50%** Túi NR Băng, **5% VV / 15% 7d** CT Gogeta (#1879/#1880) *(+ BT4 / Mảnh ĐTS khi mở đợt)* |
| **Vegito Ultra Ego** (#-962) | **200** | **2,1 tỷ** / 210K | **45p** | **4,5M / 6,075M** | Dưới **35% HP**: **Khiên Tím 35 hits** (lọt 30%). Aura **#288 -> #286** | **3–5 TV**, **50%** Túi NR Băng, **5% VV / 15% 7d** CT Vegito (#1893/#1894) *(+ BT4 / Mảnh ĐTS khi mở đợt)* |

> [!NOTE] Các nguyên liệu **Mảnh vỡ BT4 (#1931)**, **Khóa Chỉ Số BT4 (#1932)**, **Mảnh ĐTS (#1955–#1959)** và **Đá nâng cấp +10 (#1960)** sẽ tự động mở rơi khi máy chủ kích hoạt đợt sự kiện tương ứng!

---

## 5. Ba Đấu Trường Boss Đỉnh Cao: Tháp 100T, Boss Bang 7T & World Boss

### 5.1. Tháp Vô Tận 100 Tầng (Sảnh 167 · Tầng 169–172 · Đài Boss 173)
- Đi solo hoặc tổ đội tối đa **4 người**; **3 lượt miễn phí/ngày** + tối đa **2 vé (#1912)**.
- **10 Đại Boss tầng 10, 20... 100:** HP tăng từ **25 triệu (F10)** lên **2,05 tỷ (F100)**; giáp 9% đến 45%; né 15%–25% từ F50; **khiên 15 đến 70 hits** từ F50; trần đòn **6 triệu** từ F70+ (THD 5p +35%).
- Săn **Mảnh Set Hủy Diệt (#1909)**, **Xu Danh Dự Tháp (#1911)** và **Huy hiệu F50 / F100 (#1916 / #1917)**!

### 5.2. Boss Bang Hội 7 Tầng (Map 153 — Tổng 47 tỷ HP!)
- **2 lượt / ngày / thành viên** (ở bang tối thiểu **2 ngày**), **120 giây/lượt**. Nhận thưởng tuần khi gây tối thiểu **1% tổng ST bang hoặc 50 triệu ST**.
- Từ **Stage 1 (Vua Bạch Tuộc — 1B HP)** đến **Stage 7 (Đại Ma Đế Hủy Diệt — 10 thanh x 2B = 20B HP)**! Khiên chặn 75% sát thương, vỡ khiên mở cửa sổ dễ thương tổn **9 giây (x1,5 đến x2,0 ST)**! *(Hệ thống tự chuyển sang Boss tầng tiếp theo mượt mà ngay trong lượt đánh!)*

### 5.3. World Boss Liên Khu (T3 / T5 / CN · 20:30 – 21:00)
> [!REWARD] Xoay vòng 5 Siêu Boss tại map **105–110**, máu co giãn theo lượng người online (**20 tỷ đến 1,5 nghìn tỷ HP**), **9 lớp khiên** mỗi mốc 10% HP! Tân thủ dưới **15 tỷ SM** nhận **Hào Quang Anh Hùng (+100% HP, sàn ST 10.000)**. Nhớ đánh tối thiểu **10 hit** và không AFK quá **3 phút** cuối để nhận Rương thẳng về Hộp Thư:
> - **Tier 1 (>= 5M hoặc 0,2%):** Rương Đồng (#1968), 20M vàng, 50 Xu Codex.
> - **Tier 2 (>= 30M hoặc 1%):** Rương Bạc (#1969), 50M vàng, 50 Xu Codex, **1 Mảnh BH SKH (#1964)**.
> - **Tier 3 (>= 100M hoặc 2,5%):** Rương Vàng (#1970), 50M vàng, **100 ngọc**, 50 Xu Codex, **2 Mảnh #1964**.
> - **Tier 4 (Top 10 hoặc >= 5%):** Rương Huyền Thoại (#1971), 50M vàng, **250 ngọc**, 50 Xu Codex, **2 Mảnh #1964**, **1 Mảnh BH BT4 (#1965)**. Last-hit nhận thêm **+20 ngọc**!

---

*Lập tổ đội, bật **Set Hủy Diệt**, kiểm tra `bosstime` và xuống map ngay thôi! Tiếp theo, mở **Bài #138 — Bí Kíp Đập Đồ Chuẩn Cao Thủ** để trang bị cho mình bộ đồ lực chiến hàng đầu máy chủ!*',
'admin',
2,
0,
0,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);

-- ============================================================================
-- POST #138: BI KIP DAP DO CHUAN CAO THU
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
138,
'[CẨM NANG #3] Bí Kíp Đập Đồ Chuẩn Cao Thủ: Pha Lê, Ép Sao, Set Kích Hoạt, Thiên Sứ & Giáp Cấp 6',
'Tại sao cùng mặc một bộ đồ mà người khác chém Boss vài triệu máu, còn mình mãi lẹt đẹt? Câu trả lời nằm trọn trong lò rèn của **Bà Hạt Mít**, **Whis** và **Bulma Tương Lai**! Từ **Pha Lê Hóa 9 sao**, **cường hóa lỗ 8–9**, **bảo hiểm Pity +0 lên +10**, **săn SKH 5/5** cho đến **Thiên Sứ / Đại Thiên Sứ** và **Giáp Tập Luyện Cấp 6** — tất cả tỉ lệ thật và mẹo tiết kiệm vàng ngọc đều được phơi bày rõ ràng ngay dưới đây!

> [!IMPORTANT] Tin vui cho anh em hay đập đồ: lỗi bấm nhầm **"Từ chối"** tại Bà Hạt Mít vẫn bị nâng cấp đã được **khắc phục hoàn toàn**! Giờ anh em yên tâm xem kỹ tỉ lệ, bấm "Từ chối" là thoát an toàn **100%** không tốn một xu.

![Bí Kíp Đập Đồ: Pha Lê, Lỗ Sao 8-9, Pity +10, SKH & Giáp Cấp 6](images/guides/guide_combine_equipment.png)

---

## 1. Pha Lê Hóa, Ép Sao, Cường Hóa Lỗ 8–9 & Đánh Bóng Đá

Mọi thao tác pha lê thực hiện tại **Bà Hạt Mít — Đảo Kame (Map 5)** trên trang bị thường hoặc giáp tập luyện (tối đa **9 sao**):

### 1.1. Tỉ lệ & chi phí Pha Lê Hóa (Sao 0 -> 8)
| Từ -> Lên sao | Chi phí Vàng | Chi phí Ngọc | Tỉ lệ tab thường | Tỉ lệ **PLH Nhanh** (tối đa 7 sao) |
|---|---|---|---|---|
| **0 -> 1 sao** | 5 triệu | 1 | **50%** | **50%** |
| **1 -> 2 sao** | 10 triệu | 2 | **20%** | **20%** |
| **2 -> 3 sao** | 20 triệu | 3 | **10%** | **10%** |
| **3 -> 4 sao** | 40 triệu | 4 | **5%** | **5%** |
| **4 -> 5 sao** | 60 triệu | 5 | **1%** | **2%** *(cao gấp đôi!)* |
| **5 -> 6 sao** | 90 triệu | 6 | **0,7%** | **1%** |
| **6 -> 7 sao** | 120 triệu | 7 | **0,5%** | **1,5%** *(cao gấp 3!)* |
| **7 -> 8 sao** | 200 triệu | 8 | **0,1%** | — *(dùng tab thường)* |
| **8 -> 9 sao** | 300 triệu | 9 | **0,1%** | — *(dùng tab thường)* |

> [!TIP] Khi đập từ **4 sao lên 7 sao**, hãy dùng mục **"Rèn nhanh & SKH -> PLH Nhanh"** tại Bà Hạt Mít để tận dụng tỉ lệ thành công cao hơn hẳn (hỗ trợ x10 / x50 / x100 cực tiện!). Sau khi lên **7 sao**, quay lại tab **Pha Lê Hóa** thường để chinh phục **8–9 sao**.

### 1.2. Ép Sao, Cường Hóa Lỗ 8–9 & Nâng Cấp Sao Pha Lê
- **Ép Sao Pha Lê (100%):** phí **10 ngọc** mọi cấp (0 -> 8). Lỗ 1–7 cộng dồn chung dòng; lỗ 8–9 tách dòng riêng cực đẹp.
- **Đá ép sao thường:** #20 (+5% HP), #19 (+5% KI), #18 (+5% HP/30s), #17 (+5% KI/30s), #16 (+3% SĐ), #15 (+2% Giảm ST), #14 (+2% Né đòn).
- **Sao Pha Lê C1 (#441–#447):** +5% hút HP / +5% hút KI / +5% phản ST / +3% xuyên giáp chưởng / +3% xuyên giáp cận chiến / +5% vàng / +5% TNSM.
- **Cường Hóa Lỗ 8 & Lỗ 9 (đúng 50% mỗi lỗ!):** cần trang bị 8–9 sao + **1 Đá Hematite (#1423)** + **1 Dùi đục (#1438)** + **500 triệu vàng**.
- **Tạo Đá Hematite (#1423):** 5 SPL C1 + **50 triệu vàng** (**100%**).
- **Nâng cấp SPL C1 -> C2 (#1416–#1422):** 1 SPL C1 + 1 Hematite + **200 triệu vàng** + **10 ngọc** (**50%**; xịt vẫn giữ SPL C1!).
- **Đánh Bóng SPL C2 -> Lấp Lánh (#1426–#1432):** 2 SPL C2 + 1 Đá mài (#1439) + **100 triệu vàng** (**100%**, cộng thêm **+1** chỉ số mọi dòng!).

---

## 2. Nâng Cấp Trang Bị +0 -> +10 & Bảng Bảo Hiểm Pity Thật

Nguyên liệu theo ô đồ: **Áo** (Titan #223) · **Quần** (Ruby #222) · **Găng** (Thạch anh tím #224) · **Giày** (Saphia #221) · **Rada** (Lục bảo #220). Riêng mốc **+9 -> +10** dùng **5 Đá nâng cấp +10 (#1960)** *(mở theo đợt sự kiện)*.

| Mốc đập | Số Đá | Vàng | Đá Bảo Vệ (#987) | Tỉ lệ gốc | **Bảo hiểm Pity** | Rớt cấp khi xịt (không ĐBV) |
|---|---|---|---|---|---|---|
| **+0 -> +1** | 3 | 10K | Tùy chọn (1) | **80%** | — | Không |
| **+1 -> +2** | 7 | 70K | Tùy chọn (1) | **50%** | — | Không |
| **+2 -> +3** | 11 | 300K | Tùy chọn (1) | **20%** | — | **Có (-1 cấp, -11% chỉ số)** |
| **+3 -> +4** | 17 | 1,5M | Tùy chọn (1) | **10%** | — | Không |
| **+4 -> +5** | 23 | 7M | Tùy chọn (1) | **7%** | — | **Có (-1 cấp, -11% chỉ số)** |
| **+5 -> +6** | 35 | 23M | Tùy chọn (1) | **5%** | — | Không |
| **+6 -> +7** | 50 | 100M | Tùy chọn (1) | **3%** | **45 lượt** | **Có (-1 cấp, -11% chỉ số)** |
| **+7 -> +8** | 70 | 200M | Tùy chọn (1) | **2%** | **65 lượt** | Không *(mở danh hiệu **Thánh Đập Đồ 7**!)* |
| **+8 -> +9** | 100 | 350M | **BẮT BUỘC 1** | **1,5%** | **90 lượt** | Không |
| **+9 -> +10** | **5 Đá +10** | 500M | **BẮT BUỘC 2** | **1%** | **120 lượt** | Không *(thông báo toàn server!)* |

> [!WARN] Mỗi lần lên cấp cộng **+10%** chỉ số chính, nhưng mỗi lần rớt cấp bị trừ **-11%** (tính ra mỗi vòng lên-rớt bị lỗ ròng **-2,1%** chỉ số gốc!). Do đó tại các mốc **+2->+3, +4->+5, +6->+7**, hãy luôn cân nhắc mang theo **Đá Bảo Vệ (#987)** cho các món đồ quý!

---

## 3. Set Kích Hoạt (SKH), Chuyển Hóa & Rương Chọn SKH Hủy Diệt

- **Làm Phép Nhập Đá** *(đã hoạt động chuẩn!)*: ghép **10 Mảnh đá vụn (#225)** + **1 Bình nước phép (#226)** + **10 triệu vàng** tại Bà Hạt Mít làng (**80%** ra 1 đá nâng cấp ngẫu nhiên #220–#224; đặt thứ tự nào hệ thống cũng tự nhận đúng!).
- **Nhập Ngọc Rồng (100%):** **7 viên cùng sao (#15–#20)** -> **1 viên cấp cao hơn**.
- **Phân Rã Đồ Kích Hoạt (100%):** 1 món SKH + **2 tỷ vàng** -> **1 Khoáng tái chế (#1656)**.
- **Tái Tạo Capsule Kích Hoạt (100%):** **3 Khoáng tái chế (#1656)** + **1 Capsule vỡ (#1634)** + **2 tỷ vàng** -> **1 Capsule Kích Hoạt tự chọn (#1655)**!
- **Đổi 25 Mảnh -> Rương Chọn SKH Hủy Diệt (#1910):** tích lũy qua **Tháp Vô Tận** & **Bà Hạt Mít -> Rèn nhanh & SKH** (tỉ lệ gốc **12%**, mềm từ lượt 11 tăng **+10%/lượt**, bảo hiểm cứng lượt **15 chắc chắn 100%**!).
- **Chuyển Hóa Trang Bị Vàng (2 tỷ) / Ngọc (5.000 ngọc) — 100%:** chuyển cấp + và chỉ số phụ từ đồ **Lưỡng Long / Jean / Zelot** *(riêng Chuyển Hóa Vàng nhận cả **Thần Linh**)* bậc **+4 trở lên** sang đồ **Thần Linh** mới tinh cùng loại & hành tinh. **Đã giữ nguyên trọn vẹn dòng SKH và lỗ cường hóa 8–9**, đồng thời hỗ trợ cả **Rada (#281)**!

> [!TIP] Gõ lệnh `checkset` (hoặc `set`, `skh`) bất cứ lúc nào để xem nhanh mình đang mặc mấy món SKH / Set Hủy Diệt / Thiên Sứ và hào quang nào đang kích hoạt!

> [!TIP] **Cân bằng rơi đồ 1 ngày / 15 ngày & May Mắn (chuẩn 10.000 quái active/ngày):** Thức ăn #663–#667 (**4,2%** → ~1 ngày x99) · Mảnh Thiên Sứ #1066–#1070 (**3,1%** → ~15 ngày x999) · SKH 3 map đầu (**0,012%** → ~15 ngày full 1 set 5/5) · SKH Map riêng tư 164 (**0,018%**, 1,5×) · Đồ Thần Linh Cold (**0,008%** → ~15 ngày) · Bí kíp tuyệt kỹ #1229 (**6,7%** → ~15 ngày đủ 9.999). Chỉ số **May Mắn (opt 236)** cộng cùng **Cỏ 4 lá (+15%)** và **Set Gohan 5/5 (+25%)** giúp rút ngắn tối đa **75%** số ngày cày (15 ngày xuống thấp nhất **3,75 ngày**). Tính chi tiết tại **cong-cu.php#can-bang**!

---

## 4. Trang Bị Thiên Sứ, Đại Thiên Sứ & Sách Tuyệt Kỹ

### 4.1. Chế tạo Thiên Sứ & Đại Thiên Sứ (NPC Whis — Hành Tinh Bill, Map 154)
- **Thiên Sứ (#1048–#1062):** **1 Công Thức Vip** + **999 Mảnh Thiên Sứ** + **1 Đá Nâng Cấp** + **1 Đá May Mắn** + **10 triệu vàng**. Tỉ lệ thành công từ **90% đến 100%** tùy cấp Đá NC; khi trúng roll may mắn sẽ cộng thêm **1 đến 3 dòng chỉ số hiếm** (+1% đến +3%)! Lưu ý: xịt sẽ mất toàn bộ nguyên liệu.
- **Đại Thiên Sứ (#1940–#1954 — mở theo đợt sự kiện):** **1 Đồ Thiên Sứ** + **999 Mảnh ĐTS cùng loại (#1955–#1959)** + **10 Thỏi vàng (#457)** -> **100%** thành công, tăng thêm **+15% chỉ số gốc** (khóa giao dịch).

### 4.2. Sách Tuyệt Kỹ & Tuyệt Kỹ Nhân Vật
- **Chế tạo Cuốn Sách Cũ (#1283):** 9.999 Trang sách (#1281) + 1 Bìa sách (#1282) -> **20%**.
- **Đổi Sách Tuyệt Kỹ 1 (#1044/#1211/#1212):** 10 Cuốn sách cũ + 1 Kìm bấm giấy (#1285) -> **20%** *(kèm Con dấu #1794: **100%** thành công + **20%** ra thêm dòng!)*.
- **Giám Định / Tẩy / Hồi Phục / Phân Rã:** **100%** thành công tại Bà Hạt Mít; **Nâng lên Sách Tuyệt Kỹ 2 (#1278–#1280)** tốn 10 Kìm bấm giấy (**10%**).
- **Học Tuyệt Kỹ tại Whis (Super Kame / Ma Phong Ba / Liên Hoàn Chưởng):** Cấp 1 tốn **9.999 Bí kíp (#1229)** + **99 ngọc** + **10M vàng**; Cấp 2–7 tốn **999 Bí kíp** + **10M vàng** (**100%**).

---

## 5. Giáp Tập Luyện Cấp 5 -> Cấp 6 (#1904 — +60% Sức Đánh!)

- Mua **3 Giáp Tập Luyện Cấp 5 (#1869)** tại **Chi Chi (Đảo Kame — Map 5)** với giá **15.000 Ngọc Xanh/chiếc** (sẵn **+20.000 Giáp, +15% HP/KI, -5% ST, 60 phút**).
- Tới **Bulma Tương Lai (Map 102)** -> đặt **chiếc Cấp 5 đẹp nhất và nhiều phút nhất** làm nền -> xác nhận **10.000 Ngọc Xanh** (**50%** thành công!).
- Thành công nhận ngay **Giáp Tập Luyện Cấp 6 (#1904)** diện mạo **Tím Vũ Trụ – Đen Obsidian** mới tinh, kế thừa **100%** chỉ số gốc!
- **Mẹo dùng cực bá:** mặc khi train để tích tới **1.000 phút hiệu lực**; lúc săn Boss / PK chỉ cần **tháo cất vào túi** là bật ngay **+60% Sức Đánh**! *(Xem bài chi tiết riêng tại **#132**.)*

---

*Đồ ngon đã sẵn sàng, giờ là lúc nâng cấp đôi **Bông Tai Porata** để bùng nổ sức mạnh hợp thể! Chuyển ngay sang **Bài #139 — Toàn Tập Bông Tai Porata Cấp 1 -> 4** nhé!*',
'admin',
2,
0,
0,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);

-- ============================================================================
-- POST #139: TOAN TAP BONG TAI PORATA CAP 1 -> 4
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
139,
'[CẨM NANG #4] Toàn Tập Bông Tai Porata Cấp 1 → 4: Săn Mảnh Vỡ, Hợp Thể & Mở Chỉ Số Cực Phẩm',
'Trong thế giới **Trả Thù Tuổi Thơ**, không món phụ kiện nào làm thay đổi sức mạnh nhân vật rõ rệt như đôi **Bông Tai Porata**. Chỉ cần một cú hợp thể đúng bài với **Đệ tử Uub / Kid Beer / Kid Jiren** hay **Đệ Black Goku**, cả HP, KI lẫn Sức Đánh đều vọt lên một đẳng cấp hoàn toàn khác! Cẩm nang này tổng hợp **chính xác 100%** nguyên liệu, tỉ lệ, lượng Hồn bông tai thực tế, cơ chế **Hợp Thể BT4** vừa hoàn thiện và bí kíp dùng **Khóa Chỉ Số #1932** sao cho không bao giờ hớ!

> [!IMPORTANT] **Cập nhật quan trọng Giai đoạn 2:** **Bông Tai Porata Cấp 4 (#1930)** đã được kết nối trọn vẹn trạng thái **Hợp Thể riêng (cấp 4)**, **cộng đủ 100% các dòng chỉ số** vào chủ nhân, giữ nguyên **tùy chọn khóa giao dịch (opt 30)** xuyên suốt từ **BT1 -> BT4**, chặn nâng cấp trùng trong túi và áp dụng thuật toán **Khóa Chỉ Số Thông Minh** (không trùng dòng, không bao giờ tụt từ 3 dòng xuống 2 dòng)!

![Sơ đồ nâng cấp Bông Tai Porata Cấp 1 đến Cấp 4 & Khóa Chỉ Số #1932](images/guides/guide_porata_bt1_bt4.png)

---

## 1. Bảng Công Thức Nâng Cấp & Mở Chỉ Số Chuẩn Xác (BT1 -> BT4)

Tất cả thao tác nâng cấp và mở/tẩy chỉ số đều thực hiện tại **Bà Hạt Mít — Đảo Kame (Map 5)**:

| Quy trình | Nguyên liệu & Phí thực tế (100% theo server) | Tỉ lệ thành công | Tổn thất khi thất bại |
|---|---|---|---|
| **BT1 (#454) -> BT2 (#921)** | 1 BT1 + **9.999 Mảnh vỡ (#933)** + **200 triệu vàng** + **1.000 ngọc** | **50%** | Mất 200M vàng, 1.000 ngọc, **99 Mảnh #933** |
| **Mở chỉ số BT2 (#921)** | 1 BT2 + **200 Hồn bông tai (#934)** + **1 Đá xanh lam (#935)** + **1.000 ngọc** | **45%** | Mất 200 Hồn #934, 1 Đá #935, 1.000 ngọc |
| **BT2 (#921) -> BT3 (#1819)** | 1 BT2 + **20.000 Mảnh vỡ BT3 (#1820)** + **200 triệu vàng** + **1.000 ngọc** | **50%** | Mất 200M vàng, 1.000 ngọc, **200 Mảnh #1820** |
| **Mở chỉ số BT3 (#1819)** | 1 BT3 + **99 Hồn bông tai (#934)** + **1 Đá xanh lam (#935)** + **1.000 ngọc** | **30%** | Mất 99 Hồn #934, 1 Đá #935, 1.000 ngọc |
| **BT3 (#1819) -> BT4 (#1930)** *(khi mở đợt BT4)* | 1 BT3 + **30.000 Mảnh vỡ BT4 (#1931)** + **500 triệu vàng** + **2.000 ngọc** | **40%** | Mất 500M vàng, 2.000 ngọc, **300 Mảnh #1931** |
| **Mở chỉ số BT4 (#1930)** *(khi mở đợt BT4)* | 1 BT4 + **99 Hồn bông tai (#934)** + **2 Đá xanh lam (#935)** + **2.000 ngọc** *(tùy chọn 1 Khóa #1932)* | **35%** | Mất 99 Hồn #934, 2 Đá #935, 2.000 ngọc (**KHÔNG mất Khóa #1932!**) |

> [!WARN] **Nhớ kỹ để chuẩn bị đủ nguyên liệu trước khi bấm!** Thực tế máy chủ thu **200 Hồn bông tai** cho **Mở chỉ số BT2**, **20.000 Mảnh BT3** khi lên BT3 và **99 Hồn bông tai** cho **Mở chỉ số BT3** *(nhanh tay hơn cả BT2!)*. Nếu dùng thêm **Khóa Chỉ Số BT4 (#1932)** thì chỉ bị tiêu hao khi mở thành công!

---

## 2. So Sánh Sức Mạnh & Nhóm Chỉ Số Của Từng Cấp Porata

| Cấp Bông Tai | Số dòng chỉ số | Khoảng giá trị mỗi dòng | Nhóm chỉ số có thể ra | Điểm đặc biệt |
|---|---|---|---|---|
| **BT1 (#454)** | 0 | — | Chỉ kích hoạt hợp thể | Mở đường lên BT2 *(tân thủ được dùng thử 7 ngày ở Ngày 3!)* |
| **BT2 (#921)** | **1 dòng** | **5% – 15%** | HP%, HP%/30s, KI%/30s, KI%, SĐ%, Giáp%, SĐCM% | Tốt để vượt giai đoạn mid-game |
| **BT3 (#1819)** | **2 dòng** *(có thể trùng!)* | **5% – 15%** | HP%, HP%/30s, KI%/30s, KI%, SĐ%, Giáp%, SĐCM% | Có cơ hội cộng dồn 2 dòng **+SĐ%** hoặc **+SĐCM%** cực gắt! |
| **BT4 (#1930)** | **30% ra 3 dòng / 70% ra 2 dòng** *(không trùng!)* | **8% – 18%** | Như trên **+ thêm Chí mạng % (opt 14)!** | Đỉnh cao late-game, hỗ trợ **Khóa #1932** bảo toàn dòng đẹp! |

---

## 3. Bí Kíp Dùng Khóa Chỉ Số BT4 (#1932) Chuẩn Cao Thủ

Đây là tính năng cực kỳ đáng tiền khi anh em đã lên **BT4**:
- **Không bao giờ mất oan khi xịt:** nếu lượt mở chỉ số (35%) thất bại, toàn bộ dòng cũ trên BT4 vẫn **giữ nguyên** và **Khóa #1932 không bị trừ**.
- **Bảo toàn số lượng dòng:** khi BT4 đang sở hữu **3 dòng** và anh em kèm **Khóa #1932**, hệ thống **chắc chắn giữ đủ 3 dòng** — không bao giờ bị rớt xuống 2 dòng!
- **Giữ lại dòng ưu tiên cao nhất:** hệ thống tự nhận diện và khóa lại dòng chỉ số giá trị cao nhất *(như **Chí mạng %**, **Sức Đánh %**, **SĐCM %**, **HP %**...)* trước khi roll lại các dòng còn trống mà không bị trùng loại.
- **Giữ nguyên khóa giao dịch (opt 30):** cả khi nâng cấp lẫn tẩy chỉ số từ BT1 -> BT2 -> BT3 -> BT4, trạng thái khóa giao dịch đều được bảo toàn đúng quy định.

> [!TIP] Mẹo farm tiết kiệm: muốn có **BT3** sớm, hãy ưu tiên gom đủ **20.000 Mảnh vỡ BT3 (#1820)** tại **Thánh Địa Kaio (156–159)** và làm **NV 30** song song — vừa lên sức mạnh nhanh, vừa đầy túi mảnh. Đừng cố tẩy hàng chục lần ở **BT2** khi bạn sắp đủ mảnh lên **BT3**!

---

## 4. Hiệu Ứng Bonus Khi Hợp Thể Với Từng Loại Đệ Tử

Đặt đôi Bông Tai đẹp nhất vào túi, bấm dùng để hợp thể — sức mạnh cộng thêm theo đúng từng loại đệ tử như sau *(áp dụng đồng bộ cho cả **BT1, BT2, BT3 và BT4**)*:

| Loại Đệ Tử | Bonus HP | Bonus KI | Bonus Sức Đánh | Ghi chú |
|---|---|---|---|---|
| **Đệ Thường / Mabư** | **+0%** | **+0%** | **+0%** | Chỉ cộng gộp chỉ số + options của Bông Tai |
| **Đệ Black Goku** | **+25%** | **+25%** | **+20%** | Cực mạnh giai đoạn giữa & cuối game |
| **Uub / Kid Beer / Kid Jiren** | **+35%** | **+35%** | **+25%** | **Combo hợp thể mạnh nhất máy chủ!** |

> [!NOTE] Lưu ý nhỏ về trạng thái mở cổng: trong lúc máy chủ chưa bật đợt sự kiện **BT4**, hai nguyên liệu **Mảnh vỡ BT4 (#1931)** và **Khóa Chỉ Số BT4 (#1932)** từ **Gogeta UI-Ego / Vegito Ultra Ego (Map 200)** sẽ tạm khóa — anh em cứ hoàn thiện **BT3** hai dòng cực phẩm trước để sẵn sàng bứt tốc ngay khi đợt **BT4** khai mở!

---

*Còn một mảnh ghép cuối cùng để trở thành chiến binh toàn diện: **Đệ Tử Tiến Hóa 2.0**, **4 Bộ Ngọc Rồng**, **5 Phó Bản Bang Hội**, **Võ Đài**, **Chuyển Sinh CS1–CS5** và **10 Hào Quang 3 Lớp**! Mở ngay **Bài #140** để chốt trọn bộ bách khoa!*',
'admin',
2,
0,
0,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);

-- ============================================================================
-- POST #140: DE TU, NGOC RONG, 5 PHO BAN BANG HOI, PVP & 10 HAO QUANG 3 LOP
-- ============================================================================
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
140,
'[CẨM NANG #5] Đệ Tử 2.0, Ngọc Rồng, 5 Phó Bản Bang Hội, Võ Đài, Chuyển Sinh & 10 Hào Quang 3 Lớp',
'Chơi **Trả Thù Tuổi Thơ** mà chỉ biết cắm đầu train quái thì thật phí mất 90% độ cuốn! Từ nuôi **6 dòng Đệ Tử & Tiến Hóa 2.0**, **săn 4 bộ Ngọc Rồng** rực lửa mỗi tối, rủ anh em bang hội **chinh phục 5 Phó Bản**, lao vào **Đại Hội Võ Thuật / Bang Chiến / Chuyển Sinh CS1–CS5** cho đến màn **phối 10 bộ Hào Quang 3 Lớp không cánh** đẹp nức lòng — tất cả tinh hoa endgame đều gói gọn trong cuốn cẩm nang số 5 này!

![Tổng quan Đệ Tử 2.0, 4 Bộ Ngọc Rồng, 5 Phó Bản Bang Hội & PvP Endgame](images/guides/guide_dungeons_pvp_pet.png)

---

## 1. Hệ Thống Đệ Tử: 6 Dòng Thực Chiến & Tiến Hóa 2.0

Máy chủ hiện có đúng **6 loại Đệ tử** chuẩn xác *(không có Đệ Broly)*:

| Loại Đệ | SM khởi điểm | Ô trang bị | Chiêu đặc biệt & Điểm mạnh | Cách sở hữu |
|---|---|---|---|---|
| **Đệ Thường (0)** | 2.000 | 7 *(9 khi Evo 1)* | Cơ bản, dễ nuôi | Hạ **Super Broly** khi chưa có đệ |
| **Mabư (1)** | 1,5 triệu | 7 *(9 khi Evo 1)* | Có biến hình riêng | Nở **Trứng Mabư (#568)** |
| **Uub (2)** | **40 tỷ** | **9 ô** | **Hakai 5%** khi địch dưới 20% HP, **+35% HP/KI & +25% SĐ** khi hợp thể | Dùng **Bình hút năng lượng (#1795, >= 3.000 Kilis)** |
| **Kid Beer (3)** | **40 tỷ** | **9 ô** | **+35% HP/KI & +25% SĐ** khi hợp thể | Ngẫu nhiên từ **#1795 (>= 3.000 Kilis)** |
| **Kid Jiren (4)** | **40 tỷ** | **9 ô** | **Hakai 5%** khi địch dưới 20% HP, **+35% HP/KI & +25% SĐ** khi hợp thể | Ngẫu nhiên từ **#1795 (>= 3.000 Kilis)** |
| **Đệ Black Goku (5)** | 1,5 triệu | **9 ô** | Biến hình **SSJ Rose**, **Hakai 5%**, **+25% HP/KI & +20% SĐ** khi hợp thể | Vật phẩm mở **Đệ Black Goku** |

- **Mở kỹ năng tự động:** Chiêu 2 (**150M SM**), Chiêu 3 (**1,5B SM**), Chiêu 4 (**20B SM**), Chiêu 5 (**40B SM** — chỉ Uub / Kid Beer / Kid Jiren / Black Goku). Dùng item **#402 / #403 / #404 / #759** để nâng chiêu 1–4 lên tối đa **Lv7**; đổi tên bằng **#400** tại Santa.
- **Đệ Tử 2.0 — Tiến Hóa 3 Bậc (Yêu cầu 40B / 80B / 120B SM):**
  - **Bậc 1 (40B):** 40 TV + 1.000 ngọc + 50 Hồn BT -> **+8% HP/KI/SĐ**, mở slot 7–8 (**Vòng cổ #1924–#1926**, **Cổ vật #1927–#1929**), tối đa Thức tỉnh chiêu 5 **Lv2**.
  - **Bậc 2 (80B):** 100 TV + 2.500 ngọc + 120 Hồn BT -> **+16% HP/KI/SĐ**, **-15% hao thể lực**, tối đa **Lv4**.
  - **Bậc 3 (120B):** 200 TV + 5.000 ngọc + 250 Hồn BT -> **+25% HP/KI/SĐ**, **-15% hao thể lực**, mở **Lv5** + tặng **Hộp quà #1923** về hộp thư!
- **Duyên Phận (Lv1–10, tối đa 500 EXP/ngày):** Lv3 giảm 10% hao thể lực, Lv5 **+5%** hợp thể, Lv8 chia sẻ vàng TL, Lv10 **+10%** hợp thể & **tự hồi sinh PvE** (hồi chiêu 5 phút).
- **Thức Tỉnh Chiêu 5 (Lv1–5):** mỗi cấp **-6% hồi chiêu & +5% sát thương** (Lv5: **-30% CD, +25% ST**). Xịt không bao giờ mất kỹ năng!

---

## 2. Bốn Bộ Ngọc Rồng Quyền Năng

| Bộ Ngọc Rồng | Nơi gọi / Lịch mở | Điều ước / Phần thưởng thực tế đáng giá nhất |
|---|---|---|
| **Rồng Thần 1–7 sao** | Làng **0 / 7 / 14** (CD 10p, chờ 5p) | **3 sao:** +200 ngọc / +2M SMTN / +20M vàng · **2 sao:** +2K ngọc / +20M SMTN / +200M vàng · **1 sao:** **+2 tỷ vàng**, **+10K ngọc**, **+200M SMTN**, **Găng / Quần chủ & đệ +1 cấp (max +7)**, **+2% Chí mạng gốc**, **Thay chiêu 2–3 đệ**, **Avatar VIP**! |
| **Ngọc Rồng Băng (#1895)** | Mở túi cần **7 ô trống** (rơi từ 4 Siêu Boss) | 5 điều ước: đổi chiêu 3–4 đệ, đổi nội tại (>= 10B SM), **CT Siêu Thần 90 ngày**, **CT Black Gohan Rose 90 ngày**, hoặc **+10% HP/KI/SĐ trong 30 phút**! |
| **Ngọc Rồng Namek (Porunga)** | Cả **7 viên** cùng Bang tại **Map 7, cùng khu** (spawn 13 map) | Thưởng **cả bang** (cả online lẫn offline có ô trống!): **1–20 viên NR 3 sao**, hoặc **Hổ mặp vàng (#942)**, hoặc **99 Bột mì (#888)**! |
| **Ngọc Rồng Sao Đen** | **20:00 – 21:00 hằng ngày** (nhặt từ **20:30**, giữ **5 phút** thắng!) | Buff **22 giờ** cực bá: **1s +21% SĐ · 2s +35% HP · 3s +35% hút HP · 4s +35% phản ST · 5s +35% STCM · 6s +40% KI · 7s +14% né đòn!** Kèm **+1 Thỏi vàng** (hoặc **50 Hồng ngọc**) cho thành viên bang thắng tại Map 85 Khu 0! |

> [!TIP] Tại chiến trường **Ngọc Rồng Sao Đen**, anh em có thể mua nhanh buff ngay trong map: **x3 (10 triệu vàng)**, **x5 (30 triệu vàng)** hoặc **x7 HP/KI/SĐ (50 triệu vàng)** để giữ ngọc vững như bàn thạch!

---

## 3. Năm Phó Bản Bang Hội: Phối Hợp Chuẩn, Húp Quà Đều

| Phó bản | Bản đồ | Điều kiện & Giới hạn | Boss & Điểm lưu ý thực chiến |
|---|---|---|---|
| **Doanh Trại Độc Nhãn** | 53–62 | Có bang (>= 1 ngày), **1 lần/ngày/bang**, 30p | Đứng vùng x 1285–1645 để được kéo vào cùng bang; **Trung Úy Xanh Lơ** rơi **100% BĐKB (#611)**; hạ xong gặp **Độc Nhãn (57)** nhặt NR 14–20 *(máu quái đã tính chuẩn, không còn tràn âm!)* |
| **Bản Đồ Kho Báu** | 135–137 | Cấp 1–110, tốn **1 BĐKB (#611)**, **đúng 3 lượt/ngày/người**, 30p | Coi chừng bẫy map 135; hạ Boss **Trung Úy Xanh Lơ** (map 137) để lưu kỷ lục bang |
| **Khí Gas Hủy Diệt** | 147–152 | **Bang chủ**, cấp 1–110, >= 2 ngày trong bang, **tối thiểu 5 thành viên**, **3 lần/ngày/bang** | Hạ **Dr. Lychee (148)** (HP tới 2 tỷ); hoàn thành cấp >= 70 để tích mốc kỷ lục bang |
| **Con Đường Rắn Độc** | 143–144 | Cấp 1–110, >= 2 ngày trong bang, hồi chiêu **7 ngày/người**, 30p | **6 Saibamen (1x)** -> **Nadic (5x)** -> **Cadich (10x)** *(đã sửa chuẩn hệ số 10x, không còn bị x50 như trước!)* |
| **Giải Cứu Mị Nương** | 183–185 | **Thứ 7 & CN**, **Bang chủ**, >= 5 thành viên cùng khu, **50 Capsule Bang**, 1 lần/ngày | **2 Tướng Giữ Thành (184)** -> **Chúa Tể Thành Cổ (185)**; nước dâng mỗi 30s rút **60% HP** nếu đứng dưới võ đài! |

---

## 4. Đấu Trường PvP, Bang Chiến & Chuyển Sinh CS1 -> CS5

- **Võ Đài Bà Hạt Mít (Map 112):** 5 vòng (Dracula -> Người Vô Hình -> Bông Băng -> Sa Tăng -> Thỏ Đầu Bạc); phí tính đúng bằng **Vàng** theo lượt, thắng nhận **Vệ tinh ngẫu nhiên (#342–#345) HSD 30 ngày**!
- **Đại Hội Võ Thuật Lần 23 (Map 129):** **12 vòng** cao thủ liên hoàn, hồi chiêu ở vòng 4/6/8/10.
- **Đại Hội Võ Thuật Thế Giới (Map 51):** mở mỗi giờ từ **8h đến 23h** (Nhi đồng / Siêu cấp 1–3 / Ngoại hạng); vô địch nhận trọn **50 Ngọc Xanh (#77) + 5 Đá nâng cấp (#220–#224)**!
- **Siêu Hạng (Map 113):** vé/ngọc đồng bộ chuẩn cả khi thắng lẫn thua (**3 ngọc/lượt** nếu hết vé), chống ghi đè hạng cũ; thưởng hằng ngày **Top 1: +100 ngọc · Top 2–10: +20 · Top 11–100: +5 · Top 101–1000: +1**.
- **Bang Chiến 3 Lãnh Địa (T3 / T5 / CN · 21:15 – 22:00):** tranh **3 map 186 / 187 / 188** (giữ tế đàn +10đ/5s, PK +5đ, **Boss Hộ Vệ riêng #−995..−997** +100đ). Thắng lãnh địa nhận **+50M quỹ bang**, **300/120 Xu Danh Dự**, **Badge #29** và **+5% EXP/Vàng trong 7 ngày**!
- **Ký Gửi (từ 17 tỷ SM):** phí đăng **1 Thỏi vàng**, thuế bán **10%**, Up Top **5 Ngọc Xanh**. **Hộ Chiếu 30 Ngày:** làm nhiệm vụ / săn Boss tích XP nhận quà qua Hộp Thư chống nhận trùng.

### Bảng Chuyển Sinh Đỉnh Cao CS1 -> CS5 (Yêu cầu Max Limit & >= 120 tỷ SM)
| Cấp | Tên hiệu | Chi phí (Vàng / Ngọc / Hồn BT) | Trần chỉ số | Chí mạng | Điểm Thiên Phú | Giữ 120B SM? |
|---|---|---|---|---|---|---|
| **CS1** | Phá Kén | **5B / 500 / 0** | **+2%** | +0% | +2 | Không (về 1,5B) |
| **CS2** | Thức Tỉnh | **12B / 1.000 / 20** | **+4%** | +0% | +3 | Không |
| **CS3** | Thần Cảnh | **25B / 2.000 / 50** | **+6%** | **+1%** | +4 | Không |
| **CS4** | Hủy Diệt | **45B / 4.000 / 80** | **+8%** | **+2%** | +5 | Không |
| **CS5** | Siêu Việt | **75B / 6.000 / 120** | **+10%** | **+3%** | +6 *(tổng 20)* | **CÓ + Badge #28 + Hộp #1922!** |

*(Bảo toàn **100%** trang bị, kỹ năng, đệ tử, bang hội và nhiệm vụ chính! Phân phối 20 điểm vào 3 nhánh **WAR / DEF / ECO** tùy phong cách chơi.)*

---

## 5. Trọn Bộ 10 Hào Quang 3 Lớp Không Cánh & Tủ Santa Miễn Phí

![Trọn Bộ 10 Hào Quang 3 Lớp Không Cánh & Tủ Santa](images/guides/guide_aura_3_layers.png)

Mỗi bộ gồm **Vòng Trận Pháp dưới chân (#305–#314)** + **Hào Quang Lửa sau lưng (#285–#294)** + **Tia Sét phía trước (#295–#304)**. Trong đó **#289 Phượng Hoàng Lửa** và **#292 Thiên Sứ Thánh Quang** vừa được vẽ lại chuẩn **KHÔNG CÁNH** cực gọn và lực chiến!

| ID Bộ | Tên Hào Quang | Mở / Kích hoạt tự động tiêu biểu |
|---|---|---|
| **#285** | **Bản Năng Vô Cực** | CT Gogeta UI, Set Kaio, Top 2 Siêu Hạng |
| **#286** | **Bản Năng Hủy Diệt** | CT Ultra Ego, Full Set Thần Hủy Diệt |
| **#287** | **Siêu Xayda Thần Long** | CT SSJ1/SSJ3, Set SKH Trái Đất, Top 3 Siêu Hạng |
| **#288** | **Thần Kiếm Băng Giá** | CT Blue, Set SKH Cadic / CadicM |
| **#289** | **Phượng Hoàng Lửa** *(Không cánh)* | CT Vegito God, Full Set Thần Linh |
| **#290** | **Lôi Thần Hắc Ám** | CT Base VIP, Full Set Hủy Diệt |
| **#291** | **Long Hồn Ngọc Lục Bảo** | CT Broly Super, Set SKH Namếc |
| **#292** | **Thiên Sứ Thánh Quang** *(Không cánh)* | CT Ultimate Hearts / Future Gohan SSJ2, Full Set Thiên Sứ |
| **#293** | **Huyết Ma Chiến Thần** | Set SKH Kakarot / Nappa, **Huyết Chiến dưới 30% HP** |
| **#294** | **Tinh Tú Vũ Trụ** | CT UI-Ego, Full Set +10, Top 1 Siêu Hạng |

> [!REWARD] Ghé **NPC Santa -> Tủ Hào Quang** để chọn bộ **miễn phí**, tự do **Phối Lớp (Mix & Match)** 3 tầng, bật **Huyết Chiến dưới 30% HP** và đồng bộ sang đệ tử bằng lệnh `aura pet on` / `aura pet off`! Xem bản xem trước trực quan tại trang **/hao-quang.php** ngay trên website!

---

*Vậy là anh em đã nắm trọn **Bộ 5 Cẩm Nang Bách Khoa Trả Thù Tuổi Thơ (#136–#140)**! Chúc các chiến binh cày cuốc thật mượt, nuôi đệ cực khỏe, giữ vững lãnh địa Bang Chiến và tỏa sáng rực rỡ nhất vũ trụ Dragon Ball!*',
'admin',
2,
0,
0,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);
