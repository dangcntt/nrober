-- ============================================================================
-- Post #133: Player-Facing Guide for Endless Tower, World Boss, Guild Boss & Clan War
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, zero USE statements.
-- URL after import: /bai-viet.php?id=133
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
133,
'[CẨM NANG] Chinh Phục Tháp Vô Tận 100 Tầng, Boss Thế Giới, Boss Bang & Bang Chiến 3 Lãnh Địa',
'Chào các chiến binh **Trả Thù Tuổi Thơ**! Loạt chiến trường phó bản và liên minh quy mô lớn đã chính thức mở cửa chiến đấu thực tế — anh em có thể rủ bạn bè, đồng đội cùng Bang lập team săn thưởng cực khủng ngay hôm nay!

> [!NOTE] Toàn bộ lối vào đều nằm sẵn tại **NPC Santa → Hoạt động & Quà mới → Phó Bản & Boss Mới** *(hoặc ghé nhanh **NPC Quy Lão Kame → Câu cá & Hoạt động**)*. Phần thưởng tổng kết sẽ tự động gửi vào **Hộp Thư Thưởng** nên đầy túi vẫn nhận đủ 100%!

---

## 1. Tháp Vô Tận 100 Tầng

- **Cách vào:** **Santa → Hoạt động & Quà mới → Phó Bản & Boss Mới → Tháp Vô Tận 100 Tầng**.
- **Cơ chế leo tầng:**
  - Tầng thường (1–9, 11–19...): tiêu diệt trọn đợt **5 quái hộ vệ** trong vòng **180 giây**.
  - Tầng Boss *(mỗi mốc 10 tầng: 10, 20... 100)*: đối đầu trực tiếp **Boss Hộ Vệ Tháp** trong vòng **240 giây** *(có khiên bảo hộ, giáp và né đòn tăng dần theo độ cao)*.
  - Mỗi tuần xoay vòng **biến số thử thách riêng** (*Bão Từ, Hút Máu, Vỏ Giáp Kim Cương, Hắc Hóa, Chạy Đua*) giúp mỗi mùa leo tháp luôn mới mẻ.
- **Lượt đi & Điểm dừng:** Mỗi ngày có **3 lượt miễn phí** *(dùng thêm Vé Tháp để tăng tối đa +2 lượt/ngày)*. Leo đạt mốc cao sẽ tự lưu điểm xuất phát cho tuần sau.

> [!TIP] Mặc đủ **Set Thần Hủy Diệt (4–5 món)** giúp **bỏ qua né đòn**, **xuyên 50% khiên** và **phá 2 lần khiên mỗi đòn** ở các tầng Boss cao! Gõ `checkset` trong game để kiểm tra nhanh số món SKH đang mặc, hoặc gõ `bosstime` để canh lịch Boss.

---

## 2. Boss Thế Giới Toàn Server (Đại Chiến Liên Khu)

![Bách Khoa Săn Boss 4 Tầng & 4 Siêu Boss Thần Giới](images/guides/guide_boss_atlas.png)

- **Lịch xuất hiện:** **Thứ 3 · Thứ 5 · Chủ Nhật** từ **20:30 – 21:00**.
- **Cách tham gia:** Đến khung giờ mở, hệ thống sẽ tự động thông báo toàn server. Anh em chọn **Santa → Phó Bản & Boss Mới → Boss Thế Giới** để bay thẳng tới chiến trường *(Map 105–110)*.
- **Cơ chế hợp lực toàn server:**
  - Boss tự cân bằng lượng máu theo số người chơi đang online và bật **9 lớp khiên năng lượng** ở các mốc **90% → 10%** máu.
  - **Hào Quang Tân Thủ:** Chiến binh dưới **15 tỷ Sức mạnh** *(hoặc đang có gói hỗ trợ trở lại)* được **nhân đôi HP tối đa** và bảo hộ sàn sát thương tối thiểu để tự tin góp sức cùng các cao thủ.

> [!REWARD] **Chia thưởng 4 bậc:** Đánh tối thiểu **10 đòn hợp lệ** và giữ hoạt động trong những phút cuối sẽ nhận **Rương Đại Chiến (Đồng / Bạc / Vàng / Huyền Thoại)**, **Vàng**, **Ngọc**, **Xu Sưu Tập** và **Mảnh Bảo Hiểm SKH / BT4** qua Hộp Thư. Người ra đòn kết liễu nhận thêm **+20 Ngọc**!

---

## 3. Boss Bang Hội 7 Tầng

- **Điều kiện tham gia:** Đã gia nhập Bang Hội và sinh hoạt tối thiểu **2 ngày**.
- **Cách vào:** **Santa → Phó Bản & Boss Mới → Boss Bang Hội 7 Tầng → Vào Đánh Boss Bang**.
- **Luật chơi:**
  - Mỗi thành viên có **2 lượt đánh mỗi ngày (120 giây/lượt)**.
  - Cả Bang chung sức đánh hạ dần **7 tầng Boss** trong tuần — máu Boss và lớp khiên được lưu chung cho cả Bang.
- **Nhận thưởng tuần:** Đạt tối thiểu **1% tổng sát thương Bang** *(hoặc 50 triệu sát thương)* sẽ mở khóa nút **Nhận Quà Tuần** ngay tại menu Boss Bang!

---

## 4. Bang Chiến 3 Lãnh Địa

![Tổng quan Đệ Tử 2.0, 4 Bộ Ngọc Rồng, 5 Phó Bản Bang Hội & PvP Endgame](images/guides/guide_dungeons_pvp_pet.png)

- **Lịch giao tranh:** **Thứ 3 · Thứ 5 · Chủ Nhật** từ **21:15 – 22:00** *(ngay sau Boss Thế Giới, không trùng giờ Ngọc Rồng Sao Đen)*.
- **Cách vào:** **Santa → Phó Bản & Boss Mới → Bang Chiến 3 Lãnh Địa** → chọn **Lãnh Địa 1 (Map 186)**, **Lãnh Địa 2 (Map 187)** hoặc **Lãnh Địa 3 (Map 188)**.
- **Cách ghi điểm chiếm đóng:**
  - **Giữ Tế Đàn:** cộng điểm liên tục cho Bang mỗi **5 giây**.
  - **Hạ Hộ Vệ Lãnh Địa:** Bang gây nhiều sát thương nhất nhận **+60 điểm**, Bang kết liễu nhận **+40 điểm**.
  - **Hạ gục thành viên Bang đối địch:** nhận thêm **+5 điểm** mỗi mạng hạ gục hợp lệ.
- **Đặc quyền Bang thống trị:** Thành viên Bang đang giữ lãnh địa được cộng **+5% EXP & Vàng** khi luyện tập cùng quỹ thưởng Bang và Danh hiệu riêng!

> [!TIP] Xem thêm **Cẩm Nang 3 Bản Đồ Mới & 4 Siêu Boss (/bai-viet.php?id=123)**, **Cẩm Nang #2 — Bách Khoa Săn Boss (/bai-viet.php?id=137)**, **Cẩm Nang #5 — 5 Phó Bản Bang Hội & PvP Endgame (/bai-viet.php?id=140)** và mô phỏng nâng đồ chuẩn tại **/cong-cu.php**!

---

*Chúc anh em cùng đồng đội bứt phá đỉnh **Tháp Vô Tận**, chung tay phá tan **9 lớp khiên Boss Thế Giới** và khẳng định bản lĩnh trên **3 Lãnh Địa Bang Chiến**!*',
'admin',
1,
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
