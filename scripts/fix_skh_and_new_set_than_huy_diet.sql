-- ====================================================================
-- FIX 5 LOI SET KICH HOAT (SKH) + THEM SET MOI: SET THAN HUY DIET
-- Option IDs: 251 (Ten Set), 252 [2], 253 [4], 254 [5]
-- Forum Post #125 (ghim) - Tong hop 14 Set Kich Hoat & Ti le roi
-- ====================================================================
SET NAMES utf8mb4;

-- 1. Them 4 item_option_template cho Set Than Huy Diet (dung chung 3 hanh tinh)
INSERT INTO `item_option_template` (`id`, `NAME`) VALUES
(251, 'Set Thần Hủy Diệt'),
(252, '$[2] +5% chí mạng, +15% sát thương chí mạng'),
(253, '$[4] +25% sát thương chí mạng, bỏ qua né đòn Boss'),
(254, '$[5] Xuyên 50% khiên Boss, phá khiên x2, +35% ST lên Boss')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`);

-- 2. Forum Post #125 (Cam nang 14 Set Kich Hoat + Fix SKH + Set Than Huy Diet)
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
125,
'[CẬP NHẬT SKH] Ra Mắt Set Thần Hủy Diệt (3 Hành Tinh) & Sửa 5 Lỗi Set Kích Hoạt',
'## 1. Set Kích Hoạt Mới: **Set Thần Hủy Diệt** (`251–254` — Dùng chung 3 Hành Tinh)
Set **Endgame Săn Boss** đầu tiên dùng được cho cả **Trái Đất · Namek · Xayda**, chuyên **chí mạng, xuyên giáp/khiên và khắc chế Boss né đòn**:

| Mốc Kích Hoạt | Hiệu Ứng Thực Tế |
|---|---|
| **[2 món]** (`252`) | **+5% chí mạng**, **+15% sát thương chí mạng** |
| **[4 món]** (`253`) | **+25% sát thương chí mạng**, **bỏ qua né đòn của mọi Boss** *(kể cả **25% né Bản Năng Vô Cực** của Gogeta UI-Ego)* |
| **[5 món]** (`254`) | **+35% sát thương lên mọi Boss**, **xuyên 50% giảm sát thương của khiên Boss** *(Dark King Fu, Ultimate Hearts, Vegito Ultra Ego)* và **mỗi đòn phá 2 lần khiên**! |

- **Tỉ lệ sở hữu:**
  - Mở **Rương SKH / Vé Tặng Ngọc** (`OpenSKH` / `OpenVeTangNgoc`): **12%** ra `Set Thần Hủy Diệt` *(88% còn lại chia đều 5 Set hành tinh — 17,6%/Set)*.
  - **Random SKH** (`randomSKHId` & farm quái map Up SKH / Map riêng tư): **10%** ra `Set Thần Hủy Diệt`.
- **Hỗ trợ đầy đủ:** Phân rã SKH tại **Bà Hạt Mít** và giữ nguyên khi **Chuyển hóa trang bị** (Vàng / Ngọc).

> [!TIP] Đeo **5 món Thần Hủy Diệt** đi săn **Dark King Fu (20%→60% qua khiên)**, **Ultimate Hearts (25%→62,5% qua khiên)** và **Vegito Ultra Ego (30%→65% qua khiên)** sẽ rút ngắn một nửa thời gian phá khiên!

---

## 2. Sửa Triệt Để 5 Lỗi Set Kích Hoạt Cũ
1. **Set Picolo (`130/142`):** Sửa lỗi chia nguyên `3 / 2 = 1` (+0%!) → nay **+100% sát thương Makankosappo (x2)**.
2. **Set Thần Vũ Trụ Kaio (`245–248`):** Sửa lỗi `10 / 100 = 0` và sai mốc `>= 1` → nay đúng mốc **[2 món]: +15% chí mạng**.
3. **Set Gohan (`233/234`):** Trước đây chưa được đếm trong `SetClothes` → nay đã kích hoạt đầy đủ mốc **[5 món]: hệ số 150% (+50%) tỉ lệ rơi đồ SKH khi farm quái** *(+30% chỉ số vàng `tlGold`)*.
4. **Set Cađic M (`241–244`):** Sửa lỗi `== 2` làm mất **+200px phạm vi Tự Sát** khi lên 4–5 món → nay **`>= 2` giữ trọn +200px** ở mọi mốc.
5. **Set Thên Xin Hăng (`127`) & Set Kirin (`128`):** Sửa lỗi đảo dòng option phụ `139` / `140` trong `getOptionIdsBySKH` → **127 đúng 139 (x2 thời gian chói mắt)**, **128 đúng 140 (QCKK +100%)**.

---

## 3. Bảng Tổng Hợp Toàn Bộ 14 Set Kích Hoạt Hiện Có

| Hành Tinh | ID | Tên Set | Hiệu Ứng Chính (Sau Fix) |
|---|---|---|---|
| **3 Hành Tinh** | `251` | **Set Thần Hủy Diệt** | `[2]` +5% CM, +15% ST CM · `[4]` +25% ST CM, bỏ né Boss · `[5]` +35% ST Boss, xuyên 50% khiên & phá khiên x2 |
| **3 Hành Tinh** | `233` | **Set Gohan** | `[5]` x1.5 (+50%) tỉ lệ rơi SKH (+30% `tlGold`) |
| **Trái Đất** | `127` | **Set Thên Xin Hăng** | `[5]` x2 thời gian chói mắt (Thái Dương Hạ San) |
| **Trái Đất** | `128` | **Set Kirin** | `[5]` +100% sát thương Quả Cầu Kênh Khi |
| **Trái Đất** | `129` | **Set Songoku** | `[5]` +100% sát thương Kamejoko |
| **Trái Đất** | `245` | **Set Thần Vũ Trụ Kaio** | `[2]` +15% chí mạng · `[4]` giảm hao HP/KI Kaioken · `[5]` +30% ST & giảm mạnh hao Kaioken |
| **Namek** | `130` | **Set Picolo** | `[5]` x2 sát thương Makankosappo / Masenkosappo (+100%) |
| **Namek** | `131` | **Set Ốc Tiêu** | `[5]` +100% sát thương Liên Hoàn |
| **Namek** | `132` | **Set Pikkoro Daimao** | `[5]` +100% sát thương & bất tử đệ từ Đẻ Trứng |
| **Namek** | `237` | **Set Nail** | `[2]` +10% ST chí mạng · `[4]` giảm hồi chiêu Masenko · `[5]` tăng mạnh ST & giảm mạnh CD Masenko |
| **Xayda** | `133` | **Set Kakarot** | `[5]` +100% sát thương đấm Galick |
| **Xayda** | `134` | **Set Cađic** | `[5]` x5 thời gian hóa khỉ |
| **Xayda** | `135` | **Set Nappa** | `[5]` +80% HP |
| **Xayda** | `241` | **Set Cađic M** | `[2+]` +HP & +200px phạm vi Tự Sát · `[4]` +20% HPmax ST Tự Sát · `[5]` +50% HPmax ST Tự Sát |

*Lưu ý: Phiên bản item đã nâng lên `DataGame.vsItem = 17` — vui lòng thoát game vào lại sau bảo trì để đồng bộ dòng option mới!*',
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
