# Hướng Dẫn Test Toàn Bộ Tính Năng Mới (Phase 0 -> Sprint 6–9)

> Toàn bộ **34 cờ `FEATURE_*`** đã được bật **`true`**, **`MAX_ACTIVE_MAIN_TASK = 45`**, **`DataGame` nâng lên `vsData=14, vsMap=7, vsItem=21`**, và **icon Giáp Tập Luyện Cấp 6 (`#1904`)** đã đổi sang mẫu mới **`29321`** (đủ `x1..x4`).

---

## 0. Kiểm Tra Sau Khi Chạy Lệnh Deploy VPS
1. Thoát hẳn game và mở lại để Client tự tải **`vsMap = 7`** và **`vsItem = 21`**.
2. Kiểm tra trên tài khoản Admin gõ lệnh chat:
   ```text
   helpnew
   ```
   → Phải hiện hộp thoại danh sách đầy đủ lệnh test tính năng mới.

---

## 1. Test Giáp Tập Luyện Cấp 6 Mới (`#1904`, icon `29321`) & Shop Chi Chi
| Bước | Cách test | Kết quả mong đợi |
|---|---|---|
| 1 | Admin gõ `i 1904 1` | Nhận **Giáp tập luyện cấp 6** mang **icon mới màu tím-đen viền vàng, lõi kim cương xanh** (`29321`). |
| 2 | Mở **NPC Chi Chi** (Map `5` Đảo Kame) → `Cửa hàng` | Đủ **21 món** (12 món VPS + 9 món Noel cũ); `#1869` Giáp cấp 5 hiện **`Giáp +20.000`** & **`60 phút`**; `#1710` Android 21 hiện icon sạch; `#710 = 2.000`, `#711 = 3.000`, `#1710 = 5.000`. |
| 3 | Mua 3 Giáp cấp 5 (`#1869`), qua **Map `102`** gặp **Bulma Tương Lai** → `Nâng cấp Giáp cấp 6` | Tỉ lệ `50%`, tốn `10.000` ngọc, thành công nhận `#1904` giữ nguyên dòng chỉ số. |

---

## 2. Test Nhóm Web Portal & Admin BI
Mở lần lượt trên trình duyệt (đã đăng nhập Web):
1. **`/ho-chieu.php`** — Hộ Chiếu Chiến Binh 30 ngày (nhìn thấy thanh menu trên header, thấy danh sách 30 cấp Free/VIP).
2. **`/retention.php`** — 4 tab: *Điểm danh 30 ngày · Nhiệm vụ · Vòng quay may mắn (Pity 50) · Mời bạn*.
3. **`/bang-hoi.php`** — Top 3 Bang Hội, tìm kiếm Bang & xem thành viên.
4. **`/radar-boss.php`** — Boss đang sống (đã ẩn khu/tọa độ người chơi) + 20 lần hạ Boss gần nhất.
5. **`/admin/index.php` → tab `BI & Telemetry`** — KPI DAU/WAU/MAU, biểu đồ SVG Faucet/Sink, cảnh báo.
6. **`/bai-viet.php?id=131`** — Bài viết hướng dẫn tính năng mới cho người chơi.

---

## 3. Test Nhóm Tính Năng Sprint 6 (Trong Game)
| Tính năng | Lệnh chat test | Kết quả mong đợi |
|---|---|---|
| **Hộp Thư Thưởng** | `hopthu` | Hiển thị số quà đang chờ & tự nhận vào túi/ví. |
| **Tháp Vô Tận 100 Tầng** | `thap` | Dịch chuyển vào **Sảnh Tháp Vô Tận (Map `167`)** (có thể thử `m 169`..`m 173`). |
| **Hộ Chiếu 30 Ngày** | `hochieu` → *(Admin)* `hochieu xp` → `hochieu nhan 1 free` | Thấy mùa đang chạy, cộng `+500 XP`, nhận mốc cấp 1 vào Hộp Thư (lấy vé VIP bằng `i 1835 1` rồi gõ `hochieu vip`). |
| **Điểm Danh Ngày** | `diemdanh` | Cộng streak điểm danh + XP Hộ Chiếu. |
| **Vòng Quay May Mắn** | `vongquay` | Quay trừ lượt (`account.luotquay`), tăng `Pity /50`. |
| **Bảo Hiểm SKH** | `skhpity` → *(Admin)* `skhpity test` → `i 1909 25` → `skhpity doi` | Hiện % hiện tại (`12%` gốc, soft pity từ 11, hard pity 15); đủ 25 mảnh đổi Rương `#1910`. |

---

## 4. Test Nhóm Tính Năng Sprint 7 (Trong Game)
| Tính năng | Lệnh chat test | Kết quả mong đợi |
|---|---|---|
| **Siêu Hạng Mùa Giải** | `sieuhang` | Hiện mùa `YYYY-MM`, bậc hạng, ELO (`1000`), Thắng/Thua. |
| **Boss Bang Hội 7 Tầng** | `bossbang` · `bossbang xem` · `bossbang qua` | Vào đánh Boss Bang (cần có Bang & đủ điều kiện), xem phase & tổng ST. |
| **Bang Chiến 3 Lãnh Địa** | `bangchien 0` (`1` hoặc `2`) | Map `186–188` đã đủ tile (`185` copy), kiểm tra trạng thái mở giờ (T3/5/CN `21:15–22:00`). |
| **Bách Khoa Toàn Thư** | `codex` | Nạp cache Codex và hiển thị tổng điểm. |
| **Boss Thế Giới Co-Op** | *(Admin)* `bosstg start` → `bosstg` | Gọi Boss Thế Giới (`2 tỷ HP/người online` + 9 khiên pha), xem số thanh máu còn lại. |
| **Hỗ Trợ Trở Lại** | `comeback` | Kiểm tra & hiển thị bậc buff Comeback hiện tại. |
| **Đố Vui & Mini-Event** | *(Admin)* `dovui start` → `dovui` | Mở phiên Đố Vui SOLO 10 câu. |

---

## 5. Test Nhóm Tính Năng Sprint 8 & 9 (Trong Game)
| Tính năng | Lệnh chat test | Kết quả mong đợi |
|---|---|---|
| **Chợ Đen Cuối Tuần** | `choden` → `choden mua 1` | Liệt kê tồn kho Cycle 1; Admin có thể mua test ngoài giờ T6–CN. |
| **Chuyển Sinh (`CS1–CS5`)** | `chuyensinh` → `chuyensinh len` | Xem bậc `CS` & điểm Thiên Phú; đủ `120 tỷ SM` + vàng thì đột phá. |
| **Đệ Tử Tiến Hóa 2.0** | `detu2` → `detu2 tienhoa` · `detu2 thuctinh` | Xem bậc tiến hóa, Gắn Kết, Chiêu 5, trạng thái Porata 4 (`typeFusion == 11`). |
| **Tân Thủ 7 Ngày** | `tanthu` → `tanthu nhan 1` | Xem tiến độ 7 ngày & nhận quà ngày 1 vào Hộp Thư. |
| **Mốc VIP Minh Bạch** | `vip` → `vip nhan 1` | Xem các mốc tích lũy & nhận mốc (0 Thỏi Vàng P2W). |
| **Chiến Dịch GiftCode** | `code TESTVIP2026` | Nhận `200` Ngọc + `5` Mảnh SKH (`#1909`) qua Hộp Thư (`hopthu`). |
| **Pha Lê Hóa Nhanh** | `plhnhanh 10` | Quay nhanh 10 lượt trên trang bị đầu tiên trong túi (bảo hiểm `+7..+10`). |
| **Admin BI Telemetry** | *(Admin)* `bi` | Flush dữ liệu ngay và in thống kê sức khỏe `LongAdder`/snapshot. |
| **Đá +10 / BT4 / ĐTS** | `i 1960 5` · `i 1930 1` · `i 1932 5` | Kiểm tra icon, hợp thể BT4 (`11`), nâng cấp `+10`. |

---

## 6. Mẹo Khi Muốn Tắt Lại Từng Tính Năng
Vào **Admin Web → tab Sự kiện / Feature Flags** (hoặc chỉnh `event_config.properties`) để bật/tắt nóng từng cờ `FEATURE_*` riêng lẻ bất cứ lúc nào!
