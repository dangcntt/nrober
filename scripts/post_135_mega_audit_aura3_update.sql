-- ============================================================================
-- Post #135 (DRAFT / HIDDEN): Mega Update - 3-Layer Auras, Santa Wardrobe,
-- Boss Phase Aura, /hao-quang.php, QoL Commands & Stability Improvements
-- IMPORTANT: trangthai = 1 (HIDDEN DRAFT) for admin review before publishing.
-- To publish: UPDATE `posts` SET `trangthai` = 0, `ghimbai` = 1 WHERE `id` = 135;
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF endings, zero USE/emoji.
-- URL after publishing: /bai-viet.php?id=135
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
135,
'[CẬP NHẬT LỚN] Hào Quang 3 Lớp, Tủ Santa, Boss Tiến Hóa, Trang /hao-quang.php & Tối Ưu Toàn Diện',
'Chào các chiến binh **Trả Thù Tuổi Thơ**! Phiên bản cập nhật lớn lần này mang đến màn lột xác hoành tráng cho hệ thống **Hào Quang 3 Lớp**, **Tủ Hào Quang tại NPC Santa**, **Boss Tiến Hóa theo giai đoạn**, trang web tra cứu mới **`/hao-quang.php`**, bộ lệnh tiện ích cực nhanh và hàng loạt tinh chỉnh giúp máy chủ mượt mà, công bằng hơn bao giờ hết!

> **Lưu ý:** Để hiển thị trọn vẹn hiệu ứng **Hào Quang 3 Lớp** và các **Vòng Trận Pháp** mới nhất, anh em vui lòng **thoát game rồi đăng nhập lại** sau khi bảo trì hoàn tất.

---

## 1. Trọn Bộ 10 Hào Quang 3 Lớp & Thiết Kế Lại Không Cánh Cực Ngầu

Hệ thống hào quang mới được nâng cấp đồng bộ lên chuẩn **3 lớp hiệu ứng xếp tầng mượt mà**:
- **Lớp 1 — Vòng Trận Pháp dưới chân (`#305–#314`):** 10 vòng trận pháp xoay **16 khung hình** riêng biệt theo từng chủ đề.
- **Lớp 2 — Hào Quang Lửa sau lưng (`#285–#294`):** viền ảnh được xử lý sạch sẽ ở mọi mức zoom (`x1–x4`), không lem viền.
- **Lớp 3 — Tia Sét / Năng Lượng phía trước (`#295–#304`):** tạo chiều sâu bùng nổ khi đứng chờ, bay và tung chiêu.

### Điểm nhấn nghệ thuật mới nhất
- **Phượng Hoàng Lửa (`#289`)** và **Thiên Sứ Thánh Quang (`#292`)** đã được **thiết kế lại hoàn toàn theo phong cách vòm lửa nhọn KHÔNG CÁNH** — gọn gàng hơn, lực chiến hơn và nổi bật nhân vật hơn giữa đám đông giao tranh!

| ID Sau / Trước / Vòng | Tên Bộ Hào Quang | Kích hoạt tự động tiêu biểu |
|---|---|---|
| `#285 / #295 / #305` | **Bản Năng Vô Cực** | Cải trang Gogeta UI, Set Kaio, Top 2 Siêu Hạng |
| `#286 / #296 / #306` | **Bản Năng Hủy Diệt** | Cải trang Ultra Ego, Full Set Thần Hủy Diệt |
| `#287 / #297 / #307` | **Siêu Xayda Thần Long** | Cải trang SSJ1/SSJ3, Set SKH Trái Đất, Top 3 Siêu Hạng |
| `#288 / #298 / #308` | **Thần Kiếm Băng Giá** | Cải trang Blue, Set SKH Cadic / CadicM |
| `#289 / #299 / #309` | **Phượng Hoàng Lửa** *(Mới — không cánh)* | Cải trang Vegito God, Full Set Thần Linh |
| `#290 / #300 / #310` | **Lôi Thần Hắc Ám** | Cải trang Base VIP, Full Set Hủy Diệt |
| `#291 / #301 / #311` | **Long Hồn Ngọc Lục Bảo** | Cải trang Broly Super, Set SKH Namếc |
| `#292 / #302 / #312` | **Thiên Sứ Thánh Quang** *(Mới — không cánh)* | Cải trang Ultimate Hearts / Future Gohan SSJ2, Full Set Thiên Sứ |
| `#293 / #303 / #313` | **Huyết Ma Chiến Thần** | Set SKH Kakarot / Nappa, **Huyết Chiến `<30% HP`** |
| `#294 / #304 / #314` | **Tinh Tú Vũ Trụ** | Cải trang UI-Ego, Full Set `+10`, Top 1 Siêu Hạng |

---

## 2. Tủ Hào Quang Miễn Phí Tại NPC Santa (Phối Lớp & Tự Lưu)

Anh em chỉ cần gặp **NPC Santa** và chọn mục **Tủ Hào Quang** để tùy biến hoàn toàn **miễn phí**:
- **Chọn Bộ 1–5 / Bộ 6–10:** chuyển nhanh giữa 10 bộ hào quang 3 lớp hoàn chỉnh.
- **Phối Lớp (Mix & Match):** tự do ghép riêng **Vòng Trận Pháp (`305–314`)**, **Lửa Sau Lưng (`285–294`)** và **Tia Sét Trước Mặt (`295–304`)** để tạo phong cách độc nhất.
- **Tự động theo trang bị / Ẩn hào quang:** bật lại chế độ tự động nhận diện cải trang, full set hoặc tạm ẩn khi cần nhẹ máy.
- **Tự động lưu vĩnh viễn:** mọi lựa chọn được lưu thẳng vào tài khoản, **giữ nguyên khi đổi bản đồ hoặc đăng nhập lại**.

---

## 3. Huyết Chiến `<30% HP`, Aura Đệ Tử & Aura Top 1–3 Siêu Hạng

- **Huyết Chiến `<30% HP`:** khi bật trong Tủ Santa, hễ lượng máu nhân vật tụt xuống **dưới `30%`**, hệ thống tự động bùng nổ hào quang **Huyết Ma Chiến Thần (`#293`)** cực gắt! Khi hồi máu từ **`35%`** trở lên, hào quang sẽ tự chuyển lại bộ đang dùng.
- **Aura Đệ Tử:** bật/tắt đồng bộ hào quang 3 lớp sang **Đệ tử** ngay trong Tủ Santa để chủ – tớ cùng tỏa sáng.
- **Aura Hoàng Gia Top 1–3 Siêu Hạng:** chiến binh giữ thứ hạng **Top 1 / 2 / 3 Siêu Hạng** *(khi chưa chọn ghi đè và chưa có cải trang/set ưu tiên cao hơn)* sẽ tự động nhận hào quang độc quyền:
  - **Top 1:** Tinh Tú Vũ Trụ (`#294`)
  - **Top 2:** Bản Năng Vô Cực (`#285`)
  - **Top 3:** Siêu Xayda Thần Long (`#287`)

---

## 4. Boss Tiến Hóa Hào Quang 3 Lớp & BXH Top 3 Sát Thương Boss

Các trận săn Boss giờ đây kịch tính và dễ theo dõi hơn hẳn:
- **9 Đại Boss Tiến Hóa Aura:** **Siêu Bọ Hung**, **Cooler**, **Golden Frieza**, **Cumber**, **Cell Max**, **Broly Super**, **Gogeta UI/Ego**, **Vegito Ultra Ego** và **Ultimate Hearts** sẽ **tự biến đổi hào quang 3 lớp** khi chuyển dạng hoặc xuống ngưỡng máu thấp — báo hiệu rõ thời điểm Boss nổi giận để anh em canh chiêu, né đòn!
- **BXH Top 3 Sát Thương Boss:** mỗi khi đại Boss bị hạ gục, hệ thống tự động tổng kết và vinh danh **Top 3 chiến binh gây sát thương cao nhất** ngay trong khu vực giao chiến.

---

## 5. Trang Web Mới `/hao-quang.php`, Lối Tắt Trang Chủ & Bộ Lệnh Tiện Ích Nhanh

### Trang trưng bày trực tuyến `/hao-quang.php`
- Truy cập **`/hao-quang.php`** ngay trên cổng thông tin *(hoặc bấm nhanh từ mục giới thiệu Hào Quang 3 Lớp mới trên **Trang chủ** & **Hướng dẫn**)* để **xem trước trực quan toàn bộ 10 bộ Hào Quang 3 Lớp không cánh (`#289`/`#292` mới)**, bảng đối chiếu điều kiện kích hoạt, mẹo phối lớp Mix & Match và hướng dẫn sử dụng nhanh.

### Bộ lệnh chat tiện ích trong game
Chỉ cần gõ trực tiếp vào khung chat thường:
- **`checkset`** *(hoặc `set`, `skh`)*: kiểm tra nhanh tiến độ các bộ Set / SKH `5/5`, cải trang và hào quang đang kích hoạt.
- **`bosstime`** *(hoặc `bosslist`, `sanboss`)*: xem danh sách Boss thế giới / mở rộng đang còn sống để săn nhanh.
- **`unstuck`** *(hoặc `ketmap`, `gohome`)*: thoát kẹt bản đồ về làng an toàn (có thời gian chờ chống lạm dụng).
- **`helpme`** *(hoặc `lenh`)*: hiển thị đầy đủ danh sách lệnh tiện ích dành cho người chơi.

---

## 6. Nâng Cấp Ổn Định, Mượt Mà & Công Bằng Toàn Diện (Mega Audit Đợt 1–17)

Song song với nội dung mới, đội ngũ kỹ thuật đã hoàn tất trọn vẹn **17 đợt rà soát và tinh chỉnh quy mô lớn** trên cả **máy chủ game** lẫn **hệ thống web**:
- **Giao dịch, Cửa hàng & Ký gửi an toàn tuyệt đối:** khóa chuẩn luồng **`Giao dịch` (`Trade`)**, **`Cửa hàng` (`Shop`)**, **`Ký gửi` (`Consign`)**, **`GiftCode`**, **`Hộp thư`**, **`Hộ Chiếu`**, **`Điểm Danh`** và **`Thích bài viết`** — không còn lỗi kẹt giao diện, nhân bản vật phẩm hay lệch số dư.
- **Minigame & Đấu trường minh bạch:** chuẩn hóa trả thưởng và chống xung đột cho **`Chọn Ai Đây` (`ChonAiDay`)**, **`Con Số May Mắn` (`ConSoMayMan`)**, **`Vòng Quay May Mắn`**, **`Ngọc Rồng Sao Đen` (`BlackBallWar`)**, **`Lịch sử Siêu Hạng` (`SuperRank`)**, **`Đại Hội Võ Thuật`**, **`Võ Đài Sinh Tử`** và **`Thách Đấu`**.
- **Nâng cấp trang bị & Phó bản ổn định hơn:** đồng bộ cơ chế ép đồ tại Bà Hạt Mít, **Bông Tai Cấp 4 (BT4)**, **Trang Bị Thiên Sứ**, **Pha Lê Hóa**, **Rồng Thần**, **Tháp Vô Tận**, **Boss Thế Giới**, **Boss Bang Hội**, **Giải Cứu Mị Nương**, **Bang Chiến**, **Doanh Trại**, **Khí Gas**, **Kho Báu**, **Con Đường Rắn Độc** và **Ngọc Rồng Namếc**.
- **Tối ưu hiệu năng & bảo mật:** tăng tốc tải bảng xếp hạng/trạng thái sự kiện trên web, chuẩn hóa múi giờ Việt Nam, gia cố bảo vệ máy chủ/tường lửa và kiểm chứng tự động hàng nghìn kịch bản để mọi sân chơi luôn mượt mà, minh bạch, an toàn.

---

*Cảm ơn anh em đã đồng hành cùng **Trả Thù Tuổi Thơ**! Chúc các chiến binh phối được bộ **Hào Quang 3 Lớp** thật chất, đứng Top săn Boss mỏi tay và bùng nổ hết mình trong mùa cập nhật mới!*',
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
