-- ============================================================================
-- Post #131: Player-Facing New Features & Step-by-Step Gameplay Guide
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, zero USE statements.
-- URL after import: /bai-viet.php?id=131
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
131,
'[CẬP NHẬT LỚN] Khám Phá Loạt Tính Năng Mới Siêu Hấp Dẫn & Hướng Dẫn Chi Tiết Từng Bước',
'Chào các chiến binh **Trả Thù Tuổi Thơ**! Hàng loạt hoạt động, phó bản, trang bị và hệ thống đua Top mới đang lần lượt đổ bộ vào thế giới Ngọc Rồng để anh em cày cuốc đã tay, săn quà mỗi ngày và tranh tài đỉnh cao!

> [!NOTE] Để giữ nhịp chơi cân bằng và sôi động lâu dài, các tính năng mới sẽ được **mở dần theo từng giai đoạn**. Khi từng tính năng chính thức mở cửa, menu trong game và trên trang chủ sẽ tự động hiển thị kèm thông báo sự kiện.

> [!TIP] Muốn tra cứu sâu từng hệ thống kèm hình minh họa? Ghé ngay bộ **Cẩm Nang #1–#5 (/bai-viet.php?id=136 đến #140)** và dùng **Công Cụ Tính Toán (/cong-cu.php)** để mô phỏng tỉ lệ đập đồ, Porata & Giáp Cấp 6 trực tiếp trên web!

---

## Tổng Quan Các Giai Đoạn Ra Mắt

| Giai đoạn | Tính năng nổi bật | Trạng thái |
|---|---|---|
| **Đang mở ngay** | **Set Kích Hoạt Thần Hủy Diệt (3 hành tinh)**, **Nâng Giáp Tập Luyện Cấp 6**, **Shop Sự Kiện Chi Chi** | Đang mở |
| **Giai đoạn 1** | **Tháp Vô Tận 100 Tầng**, **Hộ Chiếu Chiến Binh 30 Ngày**, **Điểm Danh · NV Ngày · Vòng Quay · Mời Bạn**, **Bảo Hiểm Rơi SKH**, **Radar Boss & Trang Bang Hội** | Sắp mở |
| **Giai đoạn 2** | **Siêu Hạng Mùa Giải**, **Boss Bang Hội 7 Tầng**, **Bang Chiến 3 Lãnh Địa**, **Bách Khoa Toàn Thư (Codex)**, **Boss Thế Giới Toàn Server**, **Quà Trở Lại**, **Đố Vui · Câu Cá · Săn Kho Báu** | Sắp mở |
| **Giai đoạn 3** | **Chợ Đen Cuối Tuần**, **Chuyển Sinh Vũ Trụ (CS1–CS5)**, **Đệ Tử Tiến Hóa 2.0 & Bông Tai Cấp 4**, **Quà Tân Thủ 7 Ngày · Sư Đồ · Nhiệm Vụ Mới**, **Rèn Đồ Nhanh & Mốc Danh Hiệu** | Sắp mở |

---

## Đang Mở Trong Game

![Bí Kíp Đập Đồ: Pha Lê, Lỗ Sao 8-9, Pity +10, SKH & Giáp Cấp 6](images/guides/guide_combine_equipment.png)

### 1. Set Kích Hoạt Thần Hủy Diệt (Dùng Chung 3 Hành Tinh)
1. **Bước 1 — Săn trang bị:** Mở **Rương SKH**, **Vé Tặng Ngọc**, hoặc train quái tại các bản đồ rơi đồ kích hoạt để săn món thuộc **Set Thần Hủy Diệt** *(dùng chung cho Trái Đất · Namek · Xayda)*.
2. **Bước 2 — Kích hoạt đủ mốc:**
   - **2 món:** +5% chí mạng, +15% sát thương chí mạng.
   - **4 món:** +25% sát thương chí mạng, **bỏ qua né đòn của mọi Boss** *(kể cả né Bản Năng Vô Cực)*.
   - **5 món:** **+35% sát thương lên Boss**, **xuyên 50% giảm sát thương của khiên Boss** và **mỗi đòn phá 2 lần khiên**.

### 2. Nâng Giáp Tập Luyện Cấp 6
1. **Bước 1 — Chuẩn bị:** Mua **3 Giáp tập luyện cấp 5** *(bán tại **Shop Chi Chi** — Đảo Kame)* và chuẩn bị **10.000 Ngọc Xanh**.
2. **Bước 2 — Gặp Bulma Tương Lai:** Đến **Map 102**, nói chuyện với **Bulma Tương Lai** và chọn **"Nâng cấp Giáp cấp 6"**.
3. **Bước 3 — Đặt giáp & Xác nhận:** Chọn 1 Giáp cấp 5 đại diện, chừa ít nhất **1 ô trống hành trang**, bấm xác nhận. Tỉ lệ thành công **50%**:
   - *Thành công:* nhận **Giáp tập luyện cấp 6**, giữ nguyên toàn bộ chỉ số của giáp được chọn.
   - *Thất bại:* mất 3 Giáp cấp 5 và 10.000 Ngọc Xanh.

### 3. Shop Sự Kiện Chi Chi (Đảo Kame)
- Ghé **NPC Chi Chi** tại **Đảo Kame** để mua trọn bộ vật phẩm mùa lễ hội: **Túi Ngọc Rồng Băng**, **Hộp quà & Tất Giáng Sinh**, **Ngôi sao tinh tú**, **Pet Capybara**, **Thú cưỡi Cây thông**, **Diều rồng băng**, các **Cải trang đặc biệt**, **Hộp quà VIP Day**, **Giáp tập luyện cấp 5** và **Thỏi Vàng NRJ**.
- Đừng quên tham gia đua **Top Ngôi sao tinh tú** & **Top Hộp Diêm thống nhất** ngay tại NPC Chi Chi!

> [!TIP] Trong game, anh em có thể gõ nhanh `checkset` để xem mốc SKH đang mặc, `dapdo` để đọc tóm tắt đập đồ, hoặc ghé **Cẩm Nang #3 (/bai-viet.php?id=138)** xem trọn bộ công thức Pha Lê, Lỗ Sao 8–9 và bảo hiểm +10!

---

## Giai Đoạn 1 — Chinh Phục & Quà Mỗi Ngày

### 1. Tháp Vô Tận 100 Tầng
1. **Bước 1 — Vào Sảnh Chờ:** Gặp NPC dẫn đường để tiến vào **Sảnh Chờ Tháp Vô Tận**.
2. **Bước 2 — Chọn đội hình:** Mỗi ngày có **3 lượt miễn phí** *(dùng thêm Vé Tháp tối đa +2 lượt/ngày)*. Đi **một mình** hoặc lập **tổ đội tối đa 4 người**.
3. **Bước 3 — Vượt tầng & Săn Boss mốc:**
   - Tầng quái thường giới hạn **180 giây**.
   - Tầng Boss *(mỗi mốc 10 tầng)* giới hạn **240 giây**.
   - Mỗi tuần xoay vòng **1 biến số thử thách** riêng *(tăng độ kịch tính & chiến thuật)*.
4. **Bước 4 — Nhận thưởng & Đua Top:** Quà vượt mốc và thưởng BXH tuần gửi thẳng vào **Hộp Thư Thưởng** — đầy túi cũng không sợ mất quà!

### 2. Hộ Chiếu Chiến Binh 30 Ngày
1. **Bước 1 — Hoàn thành hoạt động hằng ngày:** Đánh quái, làm nhiệm vụ ngày và săn Boss để tích XP nâng cấp Hộ Chiếu *(tối đa 300 XP quái/nhiệm vụ + 500 XP Boss mỗi ngày)*.
2. **Bước 2 — Tăng tốc bằng Thẻ XP:** Có thể dùng **Thẻ XP Hộ Chiếu** để bứt tốc lên cấp nhanh hơn.
3. **Bước 3 — Mở nhánh VIP (tùy chọn):** Sử dụng **Vé VIP Hộ Chiếu** để mở thêm toàn bộ hàng thưởng VIP gồm **Rương Hộ Chiếu I / II / VIP** và **Danh hiệu độc quyền**.
4. **Bước 4 — Nhận quà trên Web:** Vào trang **Hộ Chiếu** trên website, chấm đỏ sẽ báo ngay số mốc đã sẵn sàng nhận!

### 3. Điểm Danh · Nhiệm Vụ Ngày · Vòng Quay May Mắn · Mời Bạn
1. **Điểm danh 30 ngày:** Đăng nhập web điểm danh giữ chuỗi liên tục để mở quà đặc biệt tại các mốc **Ngày 7 · 14 · 21 · 30** *(kèm thưởng XP Hộ Chiếu)*.
2. **Nhiệm vụ Ngày / Tuần:** Hệ thống tự ghi nhận tiến độ khi chơi game — xong chỉ cần bấm nhận thưởng trên web.
3. **Vòng quay May Mắn:** Tỉ lệ trúng thưởng công khai **100% minh bạch**, kèm **bảo hiểm 50 lượt** chắc chắn nổ thưởng lớn.
4. **Mời bạn đồng hành:** Chia sẻ link mời bạn — khi bạn mới đạt **100 triệu Sức mạnh** và **điểm danh đủ 3 ngày**, cả hai cùng nhận quà!

### 4. Bảo Hiểm Rơi Set Kích Hoạt Thần Hủy Diệt
1. **Bước 1 — Mở rương bình thường:** Tỉ lệ gốc **12%** rơi đồ Set Thần Hủy Diệt.
2. **Bước 2 — Tăng dần tỉ lệ:** Nếu trượt liên tiếp, từ lần thứ **11** mỗi lần mở sau được **cộng thêm +10% tỉ lệ**.
3. **Bước 3 — Bảo hiểm tuyệt đối:** Đến lần mở thứ **15**, chắc chắn nhận đồ Set Thần Hủy Diệt!
4. **Bước 4 — Đổi mảnh:** Tích đủ **25 Mảnh SKH** đổi ngay **1 Rương chọn SKH**.

### 5. Radar Boss Trực Tuyến & Trung Tâm Bang Hội
- **Radar Boss:** Xem ngay danh sách Boss đang xuất hiện, bản đồ và lịch sử 20 lần hạ Boss gần nhất ngay trên web *(hoặc gõ `bosstime` trong game)*.
- **Trang Bang Hội:** Vinh danh Top 3 Bang Hội mạnh nhất server, tra cứu thành viên và thành tích Bang.

---

## Giai Đoạn 2 — Đấu Trường, Bang Hội & Cộng Đồng

### 6. Siêu Hạng Mùa Giải 30 Ngày
1. **Bước 1 — Bắt đầu mùa giải:** Mỗi mùa kéo dài **30 ngày**, khởi điểm **1.000 ELO**, hệ thống tự ghép đối thủ ngang sức **±200 ELO**.
2. **Bước 2 — Giao đấu công bằng:** Áp dụng luật cân bằng riêng cho PvP *(giới hạn sát thương mỗi đòn, hồi chiêu Đậu thần 10 giây / tối đa 3 viên/trận, giảm chí mạng quá cao)*.
3. **Bước 3 — Leo 7 bậc hạng:** Nhận **Điểm Vinh Dự**, Ngọc, **Mảnh SKH** và **Danh hiệu Mùa Giải** độc quyền qua Hộp Thư Thưởng.

### 7. Boss Bang Hội 7 Tầng
1. **Bước 1 — Gia nhập Bang:** Thành viên ở trong Bang đủ **2 ngày** trở lên có thể tham chiến.
2. **Bước 2 — Đánh Boss mỗi ngày:** Mỗi người có **2 lượt/ngày (120 giây/lượt)**, phối hợp cùng anh em phá khiên 7 tầng Boss.
3. **Bước 3 — Nhận quà cuối tuần:** Đạt tối thiểu **1% tổng sát thương Bang** *(hoặc 50 triệu sát thương)* để nhận trọn bộ phần thưởng Bang Hội cuối tuần.

### 8. Bang Chiến 3 Lãnh Địa
1. **Bước 1 — Khung giờ giao tranh:** Diễn ra vào **Thứ 3 · Thứ 5 · Chủ Nhật (21:15 – 22:00)** *(không trùng giờ Ngọc Rồng Sao Đen)*.
2. **Bước 2 — Ghi điểm chiến thuật:** Chiếm giữ **tế đàn** (+10 điểm / 5 giây), hạ **Hộ Vệ Lãnh Địa** (+60 top sát thương / +40 đòn kết liễu) và đối đầu thành viên Bang khác (+5 điểm).
3. **Bước 3 — Đặc quyền thống trị:** Bang chiếm lãnh địa nhận **buff +5% EXP & Vàng**, quỹ vàng Bang và **Danh hiệu riêng cho Bang chủ**.

### 9. Bách Khoa Toàn Thư (Codex)
1. **Bước 1 — Sưu tầm:** Thu thập 6 nhóm: *Quái · Boss · Cải trang · Thẻ Radar · Bản đồ · Thành tựu*.
2. **Bước 2 — Cộng chỉ số vĩnh viễn:** Mở khóa càng nhiều mục, nhân vật càng mạnh vĩnh viễn.
3. **Bước 3 — Tái chế thẻ dư & Nhận mốc:** Đạt các mốc **50 / 100 / 150 / 250 / 400 điểm** nhận ngay **Danh hiệu** và vật phẩm quý hiếm.

### 10. Boss Thế Giới Toàn Server
1. **Bước 1 — Tập hợp toàn server:** Xuất hiện lúc **20:30 – 21:00** các ngày **Thứ 3 · Thứ 5 · Chủ Nhật**.
2. **Bước 2 — Phá 9 lớp khiên:** Boss tự điều chỉnh độ trâu theo số người online, bật **9 lớp khiên** ở các mốc máu 90% → 10% — cả server cùng hợp lực phá khiên!
3. **Bước 3 — Hào Quang Tân Thủ:** Người chơi dưới **15 tỷ Sức mạnh** được bảo hộ sát thương và nhân đôi HP để tự tin góp sức săn quà.
4. **Bước 4 — Chia quà 4 bậc:** Chỉ cần tham chiến đều đặn tối thiểu 10 đòn sẽ nhận quà xếp hạng qua Hộp Thư Thưởng.

### 11. Quà Trở Lại & Hoạt Động Giải Trí Cộng Đồng
- **Hỗ trợ chiến binh trở lại:** Nghỉ **7–13 ngày** nhận gói tăng tốc **+150% TNSM**; nghỉ **từ 14 ngày trở lên** nhận **+250% TNSM** kèm chuỗi nhiệm vụ 7 ngày. *(Người chơi mới dưới 15 tỷ SM cũng được nhân x2–x3 EXP để đuổi kịp anh em!)*
- **Đố vui Cá nhân (19:30 Thứ 2/4/6)** & **Đố vui Bang hội (20:00 Thứ 7)**.
- **Câu cá nhóm tại Đảo Kame** *(đứng gần bạn bè tăng tối đa +50% tốc độ)* & **Săn Kho Báu tổ đội 2–5 người**.
- **Chuỗi sự kiện xoay vòng hằng tuần:** Tự động đổi chủ đề, luôn có hoạt động mới và bài hướng dẫn kèm theo trên web.

---

## Giai Đoạn 3 — Đỉnh Cao Sức Mạnh & Tiện Ích

### 12. Chợ Đen Cuối Tuần
1. **Bước 1 — Canh giờ mở bán:** Chỉ mở từ **Thứ 6 (18:00)** đến hết **Chủ Nhật (23:59)**.
2. **Bước 2 — Săn hàng giới hạn:** Mỗi đợt mở số lượng có hạn các vật phẩm quý như **Đá nâng cấp +10**, **Mảnh SKH** và nhiều rương nguyên liệu hiếm.

### 13. Chuyển Sinh Vũ Trụ (CS1 → CS5)
1. **Bước 1 — Điều kiện:** Đạt mốc **120 tỷ Sức mạnh** tối đa.
2. **Bước 2 — Thực hiện chuyển sinh:** Đột phá lần lượt **5 bậc (CS1 → CS5)** *(chi phí tăng dần theo bậc: 5 tỷ · 12 tỷ · 25 tỷ · 45 tỷ · 75 tỷ vàng kèm Ngọc & Mảnh Hồn Bông Tai)*.
3. **Bước 3 — Giữ nguyên tài sản:** Toàn bộ **trang bị, kỹ năng, đệ tử, nhiệm vụ và Bang hội được giữ nguyên 100%** *(riêng CS5 giữ luôn mốc 120 tỷ SM)*.
4. **Bước 4 — Cây Thiên Phú & Danh hiệu:** Mở khóa **3 nhánh × 4 tầng Thiên Phú (tối đa 20 điểm)**, có thể tẩy điểm nâng lại; đạt **CS5** nhận **Danh hiệu Tối Thượng**.

### 14. Đệ Tử Tiến Hóa 2.0 & Bông Tai Cấp 4

![Sơ đồ nâng cấp Bông Tai Porata Cấp 1 đến Cấp 4 & Khóa Chỉ Số #1932](images/guides/guide_porata_bt1_bt4.png)

1. **Bước 1 — Tiến hóa 3 bậc:** Đầu tư **40 / 100 / 200 Thỏi Vàng** kèm nguyên liệu để nâng **+8% / +16% / +25%** chỉ số Đệ tử.
2. **Bước 2 — Mở 2 ô trang bị mới:** Ngay từ Bậc 1 mở thêm **2 ô trang bị riêng** *(áp dụng cho cả Đệ tử cũ)*.
3. **Bước 3 — Gắn Kết & Thức Tỉnh Chiêu 5:** Luyện cấp Gắn Kết **Lv 1–10**; thức tỉnh **Chiêu 5** *(nếu thất bại **không bao giờ** mất hay đổi skill đang có)*.
4. **Bước 4 — Bông Tai Cấp 4:** Hợp thể nâng cấp sức mạnh vượt trội, hỗ trợ **đá khóa dòng chỉ số (#1932)** khi quay. Gõ `bongtai` trong game hoặc mở **Cẩm Nang #4 (/bai-viet.php?id=139)** để xem chi tiết từng bậc BT1 → BT4!

### 15. Quà Tân Thủ 7 Ngày · Sư Đồ · Hành Trình Nhiệm Vụ Mới
- **Tân thủ 7 ngày:** Đăng nhập trong 14 ngày đầu tạo tài khoản nhận trọn bộ quà hỗ trợ khởi đầu và **Danh hiệu Tân Thủ**.
- **Hệ thống Sư Đồ:** Cao thủ từ **15 tỷ Sức mạnh** trở lên có thể nhận tối đa **3 Đệ tử** *(dưới 1.5 tỷ SM)*; cùng luyện chung khu vực được **+25% EXP** và nhận **Danh hiệu Ân Sư**.
- **Hành trình nhiệm vụ mới:** Tiếp nối cốt truyện chinh phục **Tháp Vô Tận → Lõi Hủy Diệt Vũ Trụ 6 → Địa Ngục Dung Nham → Lâu Đài Ma Vương → Vực Băng → Cung Điện Tối Thượng** *(mở dần giới hạn nhiệm vụ lên tối đa mốc 45)*.

### 16. Rèn Đồ Nhanh · Mốc Danh Hiệu & GiftCode Sự Kiện
- **Rèn Đồ Nhanh:** Pha Lê Hóa liên tục tối đa **100 lần/1 lần bấm**, tích hợp **bảo hiểm cường hóa +7 / +8 / +9 / +10** (45 / 65 / 90 / 120 lần trượt) và **khóa dòng Bông Tai Cấp 4** *(chỉ trừ đá khóa khi thành công)*.
- **Mốc Danh Hiệu Tích Lũy:** Mở các tiện ích tự động nhặt đồ, mở rộng túi đồ lên 120 ô và sưu tầm trọn bộ **Danh hiệu Hào Quang** sang trọng tại **/hao-quang.php**.
- **GiftCode Sự Kiện:** Nhận mã quà tặng dành riêng cho Tân thủ, Chiến binh trở lại, Sự kiện lễ hội & Livestream trực tiếp trong game.

> [!REWARD] **Đọc tiếp bộ Cẩm Nang Bách Khoa & Công Cụ Miễn Phí:**
> - **#136** — Cẩm Nang Tân Thủ Toàn Tập (NV 0–35): **/bai-viet.php?id=136** (gõ `huongdan` trong game)
> - **#137** — Bách Khoa Săn Boss & 4 Siêu Boss: **/bai-viet.php?id=137** (gõ `bosstime` trong game)
> - **#138** — Bí Kíp Đập Đồ, SKH & Giáp Cấp 6: **/bai-viet.php?id=138** (gõ `dapdo` trong game)
> - **#139** — Toàn Tập Bông Tai Porata BT1 → BT4: **/bai-viet.php?id=139** (gõ `bongtai` trong game)
> - **#140** — Đệ Tử 2.0, Phó Bản, PvP, CS1–CS5 & 10 Hào Quang: **/bai-viet.php?id=140** (xem thêm `helpme`)
> - **Công Cụ Tính Toán Đập Đồ / Porata / Giáp 6:** **/cong-cu.php**

---

*Chúc anh em có những giây phút giải trí thật cháy cùng **Trả Thù Tuổi Thơ**! Theo dõi mục **Diễn Đàn** để không bỏ lỡ lịch mở từng giai đoạn và sự kiện đua Top hấp dẫn!*',
'admin',
1,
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
