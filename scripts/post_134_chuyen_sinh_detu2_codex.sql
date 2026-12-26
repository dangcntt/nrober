-- ============================================================================
-- Post #134: Player-Facing Guide for Ascension (12 Talents), Pet 2.0, Codex & Trivia
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, zero USE statements.
-- URL after import: /bai-viet.php?id=134
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
134,
'[CẨM NANG] Chuyển Sinh Vũ Trụ (12 Thiên Phú), Đệ Tử 2.0, Bách Khoa Toàn Thư & Đố Vui',
'Chào các chiến binh **Trả Thù Tuổi Thơ**! Dưới đây là hướng dẫn chi tiết cách mở khóa trọn vẹn sức mạnh đường dài qua **Chuyển Sinh Vũ Trụ**, **Đệ Tử Tiến Hóa 2.0**, **Bách Khoa Toàn Thư**, cùng lịch hoạt động cộng đồng **Đố Vui · Câu Cá · Săn Kho Báu**!

> [!NOTE] Toàn bộ chức năng nằm gọn trong **NPC Santa → Hoạt động & Quà mới**. Riêng **Câu cá nhóm** và **Săn kho báu tổ đội** anh em có thể ghé thẳng **NPC Quy Lão Kame (Đảo Kame) → Câu cá & Hoạt động**.

---

## 1. Chuyển Sinh Vũ Trụ (CS1 → CS5) & Trọn Bộ 12 Thiên Phú

- **Cách mở:** **Santa → Hoạt động & Quà mới → Chuyển Sinh, Đệ 2.0 & Codex → Chuyển Sinh Vũ Trụ**.
- **Điều kiện & chi phí:** Đạt mốc **120 tỷ Sức mạnh** tối đa để lần lượt đột phá **5 bậc (CS1 → CS5)** *(chi phí vàng tăng dần: 5 tỷ · 12 tỷ · 25 tỷ · 45 tỷ · 75 tỷ kèm Ngọc và Mảnh Hồn Bông Tai)*.

> [!IMPORTANT] **An toàn 100% tài sản:** Khi chuyển sinh, **toàn bộ trang bị, kỹ năng, đệ tử, nhiệm vụ và Bang hội đều được giữ nguyên hoàn toàn**! Riêng **CS5** giữ luôn mốc **120 tỷ Sức mạnh**.

- **Bảng 3 Nhánh × 4 Tầng Thiên Phú (tối đa 20 điểm):**

| Nhánh | 4 nút nâng cấp trực tiếp tại NPC |
|---|---|
| **Chiến Tranh** | **ST Boss** · **Xuyên Giáp** · **ST Chí Mạng** · **Kết Liễu (Tầng 4)** |
| **Phòng Thủ** | **HP%** · **Giảm ST%** · **Hồi HP%** · **Bất Tử (Tầng 4)** |
| **Kinh Tế** | **Vàng%** · **TNSM%** · **Tiết Oxy** · **Tiết Đậu (Tầng 4)** |

- **Tẩy điểm linh hoạt:** Có thể chọn **Tẩy Điểm Thiên Phú** để phân bổ lại theo hướng săn Boss, đi Tháp hoặc PK Bang chiến bất cứ lúc nào.

---

## 2. Đệ Tử Tiến Hóa 2.0 & Gắn Kết Chủ – Đệ

![Tổng quan Đệ Tử 2.0, 4 Bộ Ngọc Rồng, 5 Phó Bản Bang Hội & PvP Endgame](images/guides/guide_dungeons_pvp_pet.png)

- **Cách mở:** **Santa → Hoạt động & Quà mới → Chuyển Sinh, Đệ 2.0 & Codex → Đệ Tử Tiến Hóa 2.0**.
- **Tiến hóa 3 bậc:** Tích lũy đủ **Thỏi Vàng (40 / 100 / 200)** cùng nguyên liệu để nâng **+8% / +16% / +25%** chỉ số vĩnh viễn cho Đệ tử *(tự cộng thẳng khi chiến đấu và hợp thể)*.
- **Tích điểm Gắn Kết tự động:** Chỉ cần mang Đệ tử đi luyện chung khu vực:
  - Chủ hạ quái khi Đệ tử đứng cùng khu: **+3 EXP Gắn Kết**.
  - Đệ tử tự tay hạ quái: **+5 EXP Gắn Kết**.
  - Mỗi cấp Gắn Kết (**Lv 1–10**) đều tăng thêm phần trăm **HP · KI · Sức Đánh** cho Đệ tử!
- **Thức tỉnh Chiêu 5:** Nâng cấp sức mạnh kỹ năng tối thượng cho Đệ tử *(nếu nâng trượt **không bao giờ** mất hay đổi skill hiện có)*.

---

## 3. Bách Khoa Toàn Thư (Codex)

- **Cách mở:** **Santa → Hoạt động & Quà mới → Chuyển Sinh, Đệ 2.0 & Codex → Bách Khoa Toàn Thư**.
- **Tự động ghi nhận hành trình:** Hệ thống tự cập nhật tiến độ mỗi khi anh em **hạ quái**, **diệt Boss**, **khám phá bản đồ mới** hoặc **sở hữu cải trang / thẻ radar**.
- **Nhận thưởng mốc vĩnh viễn:** Chạm các mốc **50 / 100 / 150 / 250 / 400 điểm** để nhận **Danh hiệu**, **Xu Sưu Tập** và chỉ số cộng vĩnh viễn cho nhân vật!

---

## 4. Đố Vui Tự Động · Câu Cá Nhóm · Săn Kho Báu Tổ Đội

- **Lịch Đố Vui tự động mỗi tuần:**
  - **Đố Vui Cá Nhân:** **Thứ 2 · Thứ 4 · Thứ 6** lúc **19:30**.
  - **Đố Vui Bang Hội:** **Thứ 7** lúc **20:00**.
  - Đến giờ mở, vào **Santa → Đấu Trường & Giải Trí → Đố Vui & Vé Học Giả** để chọn đáp án **A / B / C / D** và đổi **Vé Học Giả** lấy quà quý!
- **Câu Cá Nhóm tại Đảo Kame:** Gặp **Quy Lão Kame → Câu cá & Hoạt động** để **Thả cần** & **Giật cần** *(đứng câu cùng bạn bè giúp tăng tốc độ câu lên đến **+50%**)*.
- **Săn Kho Báu Tổ Đội (2–5 người):** Tập hợp đủ đội hình cùng khu rồi chọn **Mở Kho Báu Tổ Đội** ngay tại Quy Lão Kame hoặc Santa để chia nhau chiến lợi phẩm!

> [!TIP] Gõ `bongtai` để tra cứu nhanh **Bông Tai Porata BT1–BT4**, `aura pet on` để đồng bộ hào quang 3 lớp sang đệ tử, hoặc `huongdan` để xem lộ trình sức mạnh. Đọc sâu hơn tại **Cẩm Nang #4 (/bai-viet.php?id=139)**, **Cẩm Nang #5 (/bai-viet.php?id=140)**, xem **10 Hào Quang 3 Lớp (/hao-quang.php)** và tính toán nâng cấp tại **Công Cụ (/cong-cu.php)**!

---

*Chúc anh em cày **Thiên Phú**, nuôi **Đệ Tử 2.0** cực phẩm và săn thật nhiều quà mỗi tối cùng **Trả Thù Tuổi Thơ**!*',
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
