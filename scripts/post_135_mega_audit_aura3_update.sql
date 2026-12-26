-- ============================================================================
-- Post #135 (DRAFT / HIDDEN): Mega Update - 3-Layer Auras, Santa Wardrobe,
-- Boss Phase Aura, Stage 2 Fixes, /hao-quang.php & Illustrated Guides #136-#140
-- IMPORTANT: trangthai = 1 (HIDDEN DRAFT) for admin review before publishing.
-- To publish: UPDATE `posts` SET `trangthai` = 0, `ghimbai` = 1 WHERE `id` = 135;
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF endings, zero USE.
-- URL after publishing: /bai-viet.php?id=135
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
135,
'[CẬP NHẬT LỚN] Hào Quang 3 Lớp, Tủ Santa, Nâng Cấp BT4, Sửa Lỗi Giai Đoạn 2 & Bộ 5 Cẩm Nang Minh Họa',
'Chào các chiến binh **Trả Thù Tuổi Thơ**! Phiên bản cập nhật lớn lần này mang đến màn lột xác hoành tráng cho hệ thống **Hào Quang 3 Lớp**, **Tủ Hào Quang tại NPC Santa**, **Boss Tiến Hóa theo giai đoạn**, trang web tra cứu mới **/hao-quang.php**, loạt sửa lỗi **Giai đoạn 2** cực kỳ quan trọng (kích hoạt chuẩn **Hợp Thể & Chỉ Số BT4**, sửa lỗi **Bà Hạt Mít**, **Phó bản**, **Nhiệm vụ**) cùng **Bộ 5 Cẩm Nang Bách Khoa có hình minh họa (#136–#140)**!

> [!IMPORTANT] Để hiển thị trọn vẹn hiệu ứng **Hào Quang 3 Lớp**, các **Vòng Trận Pháp** mới nhất và diện mạo **Giáp Tập Luyện Cấp 6**, anh em vui lòng **thoát game rồi đăng nhập lại** sau khi bảo trì hoàn tất.

---

## 1. Trọn Bộ 10 Hào Quang 3 Lớp & Thiết Kế Lại Không Cánh Cực Ngầu

![Trọn Bộ 10 Hào Quang 3 Lớp Không Cánh](images/guides/guide_aura_3_layers.png)

Hệ thống hào quang mới được nâng cấp đồng bộ lên chuẩn **3 lớp hiệu ứng xếp tầng mượt mà**:
- **Lớp 1 — Vòng Trận Pháp dưới chân (#305–#314):** 10 vòng trận pháp xoay **16 khung hình** riêng biệt theo từng chủ đề.
- **Lớp 2 — Hào Quang Lửa sau lưng (#285–#294):** viền ảnh được xử lý sạch sẽ ở mọi mức zoom (x1 đến x4), không lem viền.
- **Lớp 3 — Tia Sét / Năng Lượng phía trước (#295–#304):** tạo chiều sâu bùng nổ khi đứng chờ, bay và tung chiêu.

### Điểm nhấn nghệ thuật mới nhất
- **Phượng Hoàng Lửa (#289)** và **Thiên Sứ Thánh Quang (#292)** đã được **thiết kế lại hoàn toàn theo phong cách vòm lửa nhọn KHÔNG CÁNH** — gọn gàng hơn, lực chiến hơn và nổi bật nhân vật hơn giữa đám đông giao tranh!

| ID Sau / Trước / Vòng | Tên Bộ Hào Quang | Kích hoạt tự động tiêu biểu |
|---|---|---|
| **#285 / #295 / #305** | **Bản Năng Vô Cực** | Cải trang Gogeta UI, Set Kaio, Top 2 Siêu Hạng |
| **#286 / #296 / #306** | **Bản Năng Hủy Diệt** | Cải trang Ultra Ego, Full Set Thần Hủy Diệt |
| **#287 / #297 / #307** | **Siêu Xayda Thần Long** | Cải trang SSJ1/SSJ3, Set SKH Trái Đất, Top 3 Siêu Hạng |
| **#288 / #298 / #308** | **Thần Kiếm Băng Giá** | Cải trang Blue, Set SKH Cadic / CadicM |
| **#289 / #299 / #309** | **Phượng Hoàng Lửa** *(Mới — không cánh)* | Cải trang Vegito God, Full Set Thần Linh |
| **#290 / #300 / #310** | **Lôi Thần Hắc Ám** | Cải trang Base VIP, Full Set Hủy Diệt |
| **#291 / #301 / #311** | **Long Hồn Ngọc Lục Bảo** | Cải trang Broly Super, Set SKH Namếc |
| **#292 / #302 / #312** | **Thiên Sứ Thánh Quang** *(Mới — không cánh)* | Cải trang Ultimate Hearts / Future Gohan SSJ2, Full Set Thiên Sứ |
| **#293 / #303 / #313** | **Huyết Ma Chiến Thần** | Set SKH Kakarot / Nappa, **Huyết Chiến dưới 30% HP** |
| **#294 / #304 / #314** | **Tinh Tú Vũ Trụ** | Cải trang UI-Ego, Full Set +10, Top 1 Siêu Hạng |

---

## 2. Tủ Hào Quang Miễn Phí Tại NPC Santa (Phối Lớp & Tự Lưu)

Anh em chỉ cần gặp **NPC Santa** và chọn mục **Tủ Hào Quang** để tùy biến hoàn toàn **miễn phí**:
- **Chọn Bộ 1–5 / Bộ 6–10:** chuyển nhanh giữa 10 bộ hào quang 3 lớp hoàn chỉnh.
- **Phối Lớp (Mix & Match):** tự do ghép riêng **Vòng Trận Pháp (305–314)**, **Lửa Sau Lưng (285–294)** và **Tia Sét Trước Mặt (295–304)** để tạo phong cách độc nhất.
- **Tự động theo trang bị / Ẩn hào quang:** bật lại chế độ tự động nhận diện cải trang, full set hoặc tạm ẩn khi cần nhẹ máy.
- **Tự động lưu vĩnh viễn:** mọi lựa chọn được lưu thẳng vào tài khoản, **giữ nguyên khi đổi bản đồ hoặc đăng nhập lại**.

---

## 3. Huyết Chiến Dưới 30% HP, Aura Đệ Tử & Aura Top 1–3 Siêu Hạng

- **Huyết Chiến dưới 30% HP:** khi bật trong Tủ Santa, hễ lượng máu nhân vật tụt xuống **dưới 30%**, hệ thống tự động bùng nổ hào quang **Huyết Ma Chiến Thần (#293)** cực gắt! Khi hồi máu từ **35%** trở lên, hào quang sẽ tự chuyển lại bộ đang dùng.
- **Aura Đệ Tử:** bật/tắt đồng bộ hào quang 3 lớp sang **Đệ tử** ngay trong Tủ Santa (hoặc dùng lệnh `aura pet on` / `aura pet off`) để chủ – tớ cùng tỏa sáng.
- **Aura Hoàng Gia Top 1–3 Siêu Hạng:** chiến binh giữ thứ hạng **Top 1 / 2 / 3 Siêu Hạng** *(khi chưa chọn ghi đè và chưa có cải trang/set ưu tiên cao hơn)* sẽ tự động nhận hào quang độc quyền:
  - **Top 1:** Tinh Tú Vũ Trụ (#294)
  - **Top 2:** Bản Năng Vô Cực (#285)
  - **Top 3:** Siêu Xayda Thần Long (#287)

---

## 4. Boss Tiến Hóa Hào Quang 3 Lớp & BXH Top 3 Sát Thương Boss

Các trận săn Boss giờ đây kịch tính và dễ theo dõi hơn hẳn:
- **9 Đại Boss Tiến Hóa Aura:** **Siêu Bọ Hung**, **Cooler**, **Golden Frieza**, **Cumber**, **Cell Max**, **Broly Super**, **Gogeta UI/Ego**, **Vegito Ultra Ego** và **Ultimate Hearts** sẽ **tự biến đổi hào quang 3 lớp** khi chuyển dạng hoặc xuống ngưỡng máu thấp — báo hiệu rõ thời điểm Boss nổi giận để anh em canh chiêu, né đòn!
- **BXH Top 3 Sát Thương Boss:** mỗi khi đại Boss bị hạ gục, hệ thống tự động tổng kết và vinh danh **Top 3 chiến binh gây sát thương cao nhất** ngay trong khu vực giao chiến.

---

## 5. Điểm Mới Giai Đoạn 2: Hoàn Thiện BT4, Đập Đồ, Phó Bản & Nhiệm Vụ

Đội ngũ kỹ thuật vừa hoàn tất gói nâng cấp **Giai đoạn 2** cực lớn nhằm bảo vệ quyền lợi người chơi và chuẩn hóa toàn bộ cơ chế:
- **Bông Tai Porata Cấp 4 (#1930) hoạt động chuẩn 100%:** đã kết nối đầy đủ trạng thái hợp thể riêng cho **BT4**, cộng trọn vẹn toàn bộ dòng chỉ số của BT4 vào chủ nhân, kích hoạt đúng bonus đệ tử khi hợp thể, chặn nâng cấp trùng, giữ nguyên khóa giao dịch (opt 30) trên cả BT1 đến BT4 và nâng cấp thuật toán **Khóa Chỉ Số BT4 (#1932)** không trùng dòng, không tụt từ 3 dòng xuống 2 dòng! *(Lộ trình mở cổng BT4, Đá +10 và Đại Thiên Sứ sẽ được bật theo đợt sự kiện máy chủ.)*
- **An toàn tuyệt đối tại Bà Hạt Mít:** khắc phục triệt để lỗi bấm **"Từ chối"** khi nâng cấp trang bị vẫn bị đập đồ; chuẩn hóa tỉ lệ thật **50%** cho cả lỗ sao thứ 8 và thứ 9; đấu nối hoàn chỉnh công thức **Làm Phép Nhập Đá**; giữ lại **SKH** và **lỗ cường hóa 8–9** khi **Chuyển Hóa Trang Bị** (bổ sung cả Rada #281).
- **Chuẩn hóa Chuỗi Nhiệm Vụ, Bò Mộng & Tân Thủ:** sửa hỗ trợ nhiệm vụ tại **Ông Gôhan** (chuyển đúng sang **NV 19**, không còn nhảy cóc mất thưởng, mở thành viên đúng mốc **Fide cấp 3**); khóa chuẩn điều kiện vào Bang ở **NV 13**, đủ sức đánh ở **NV 27** và đủ sức mạnh ở **NV 8 / NV 11**; mở đủ độ khó **Rất khó** và **Địa ngục** tại **Bò Mộng** (phần thưởng Địa ngục nâng lên **500.000 vàng**); mở nút nhận đủ mốc **Milestone Tân Thủ 7 Ngày** và trao đúng danh hiệu **#35 / #36**.
- **Sửa sạch lỗi Phó Bản, Ngọc Rồng & Đấu Trường:** tách riêng mã Boss Hộ Vệ **Bang Chiến (-995 đến -997)** không còn đụng độ World Boss; sửa đếm lượt **Bản Đồ Kho Báu** đúng **3 lượt/ngày**, chuẩn hóa **Khí Gas Hủy Diệt** yêu cầu **5 thành viên**, sửa hệ số Boss **Con Đường Rắn Độc** chuẩn **1x / 5x / 10x** (hết lỗi x50!); sửa tràn máu quái **Doanh Trại**, chuyển pha chuẩn **Boss Bang 7 Tầng**, cân bằng vé/ngọc **Siêu Hạng** và chi phí **Võ Đài Bà Hạt Mít**; sửa an toàn triệu hồi **Rồng Namek Porunga** (thay vật phẩm thưởng lỗi bằng **Bột mì** hợp lệ).
- **Đồng bộ Giáp Tập Luyện Cấp 6 (#1904):** cập nhật đầy đủ thuộc tính trang bị chuẩn giáp tập luyện **+60% Sức Đánh** và hình ảnh mới sắc nét.

---

## 6. Ra Mắt Bộ 5 Cẩm Nang Bách Khoa Có Hình Minh Họa (#136–#140)

> [!REWARD] Ngay trên chuyên mục **Hướng dẫn**, đội ngũ đã biên soạn trọn bộ **5 bài Bách Khoa Toàn Thư** kèm sơ đồ minh họa trực quan, bám sát **100%** số liệu thật của máy chủ:
> - **Bài #136:** Cẩm Nang Tân Thủ Toàn Tập — Từ 0 Sức Mạnh đến phá đảo chuỗi 35 nhiệm vụ, Bò Mộng, Dr. Drief, Thành Tích & Tân Thủ 7 Ngày.
> - **Bài #137:** Bách Khoa Săn Boss — Từ Fide, Xên, Mabư đến 4 Siêu Boss Thần Giới (193/197/200) & Boss Thế Giới Liên Khu.
> - **Bài #138:** Bí Kíp Đập Đồ Chuẩn Cao Thủ — Pha Lê Hóa, Ép Sao, Lỗ 8–9, Pity +0 lên +10, SKH 5/5, Thiên Sứ & Giáp Cấp 6.
> - **Bài #139:** Toàn Tập Bông Tai Porata Cấp 1 đến 4 — Nguyên liệu thật, tỉ lệ, chỉ số hợp thể & Khóa #1932.
> - **Bài #140:** Cẩm Nang Đệ Tử, Ngọc Rồng, 5 Phó Bản Bang Hội, Võ Đài, Chuyển Sinh CS1–CS5 & 10 Hào Quang 3 Lớp.

---

## 7. Trang Web Mới /hao-quang.php & Bộ Lệnh Tiện Ích Nhanh

### Trang trưng bày trực tuyến /hao-quang.php
- Truy cập **/hao-quang.php** ngay trên cổng thông tin *(hoặc bấm nhanh từ mục giới thiệu Hào Quang 3 Lớp trên **Trang chủ** & **Hướng dẫn**)* để xem trước trực quan toàn bộ **10 bộ Hào Quang 3 Lớp không cánh (#289 / #292 mới)**, bảng đối chiếu điều kiện kích hoạt, mẹo phối lớp Mix & Match và hướng dẫn sử dụng nhanh.

### Bộ lệnh chat tiện ích trong game
Chỉ cần gõ trực tiếp vào khung chat thường:
- `checkset` *(hoặc `set`, `skh`)*: kiểm tra nhanh tiến độ các bộ Set / SKH 5/5, cải trang và hào quang đang kích hoạt.
- `bosstime` *(hoặc `bosslist`, `sanboss`)*: xem danh sách Boss thế giới / mở rộng đang còn sống để săn nhanh.
- `unstuck` *(hoặc `ketmap`, `gohome`)*: thoát kẹt bản đồ về làng an toàn (có thời gian chờ chống lạm dụng).
- `aura pet on` / `aura pet off`: bật hoặc tắt đồng bộ hào quang 3 lớp sang Đệ tử.
- `helpme` *(hoặc `lenh`)*: hiển thị đầy đủ danh sách lệnh tiện ích dành cho người chơi.

---

*Cảm ơn anh em đã đồng hành cùng **Trả Thù Tuổi Thơ**! Chúc các chiến binh phối được bộ **Hào Quang 3 Lớp** thật chất, nắm trọn bí kíp từ bộ cẩm nang **#136–#140**, đứng Top săn Boss mỏi tay và bùng nổ hết mình trong mùa cập nhật mới!*',
'admin',
1,
0,
1,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);
