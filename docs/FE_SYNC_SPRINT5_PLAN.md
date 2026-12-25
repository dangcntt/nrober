# Kế Hoạch Đồng Bộ FE (Client Unity & J2ME) — Sprint 5

> **Cập nhật:** 25/12/2026 | **Đối chiếu:** BE `main` (Sprint 5) · Unity `origin/client-unity @ e4b0f75c3` · J2ME `origin/client-j2me @ 6a6a2bf6b`
> **Mục tiêu:** Đánh dấu rõ phần nào **chạy ngay không cần build lại Client**, phần nào đã vá theo báo cáo FE, và danh sách đầu việc ngắn gọn cho máy build FE ở Sprint kế tiếp.

---

## 1. Xác nhận vá lỗi FE báo cáo tại commit `f0ba5a8a4`
- **Bug Map `143` (`Con đường rắn độc`) `waypoints` double-escape gây `NullPointerException` tại `Manager.java:845`:** **ĐÃ VÁ** trong cả [scripts/fix_maps_166_and_npc_positions.sql](../scripts/fix_maps_166_and_npc_positions.sql) và [sql/nro_dev_latest.sql](../sql/nro_dev_latest.sql) — đổi về JSON sạch:
  ```json
  [["Con đường rắn độc",0,312,24,336,0,0,142,1140,336]]
  ```
- **Map `166` (`Phòng thí nghiệm Myuu` — Dr. Myuu cạnh Vua Vegeta ở Map `20`):** đã sinh lại mặt sàn `T_TOP` liên tục (`row=20 / y=480`, 0 cột rơi vực).

---

## 2. Những gì chạy NGAY trên Client hiện tại (`0` rebuild bắt buộc)
Server đã tăng phiên bản gói tin: **`vsData = 13` · `vsMap = 5` · `vsItem = 16`** — Client tự tải động toàn bộ dữ liệu mới qua `CMD -28 / -67`:

| Hạng mục Sprint 5 | ID / Cờ Live | Cách FE hiển thị sẵn |
|---|---|---|
| **Dư ảnh Afterimage (`Option 255`)** | `item_option_template 255` (`0=Sao đen`, `1=Whis`, `3=Băng/Noel`) | `Char.cs` trên Unity `8a28795f0+` **đã đọc sẵn** `opt.id == 255` → tự vẽ bóng mờ cho toàn bộ cải trang rơi từ 4 Siêu Boss (193/197/200)! |
| **Oxy thật tại Map `197` + Bình Oxy (`1898`)** | `FEATURE_MAP_197_OXY = true` | Server trừ Oxy mỗi 3s dưới vực, hồi trên bệ `y<=384`, thông báo cảnh báo & hỗ trợ bình `1898` miễn nhiễm 5 phút (bán tại Shop Chi Chi `tab 58`). |
| **2 Map mở rộng (`195`, `196`)** | `FEATURE_MAPS_195_196 = true` | Tải động `tile_map_data/195` (`tile=30, bg=21`), `196` (`tile=32, bg=26`), 7 quái `94,96,105,106,102,97,98`. Vào từ Goku SSJ (Map `0`) hoặc Whis (Map `154`). |
| **2 Cải trang ẩn (`1896`, `1897`)** | `part 2166..2171` (`head_avatar 2166/2169`) | Tự tải qua `NR_part` & `SmallImage` (`CT Future Gohan SSJ2` rơi từ Ultimate Hearts; `CT Vegeta Giáp Đen` rơi từ Broly Super SSJ3). |
| **Bông Tai Porata Cấp 4 (`1930–1932`)** | `FEATURE_BT4 = false` *(chờ Admin bật)* | Dùng lại giao diện hợp thể BT3 an toàn trên Client hiện tại, giữ chỉ số cao nhất khi kèm `Khóa Chỉ Số BT4 (1932)`. |
| **15 Trang bị Đại Thiên Sứ (`1940–1954`) + 5 Mảnh (`1955–1959`)** | `FEATURE_DAI_THIEN_SU = false` *(chờ Admin bật)* | Tái sử dụng icon/part Thiên Sứ (`+15%` chỉ số), chế tạo tại Whis. |
| **Cổng mở dần Nhiệm vụ (`MAX_ACTIVE_MAIN_TASK`)** | `28..35` *(mặc định `35`)* | Chỉnh nóng trên Web Admin / Panel, `0` tác động Client. |

---

## 3. Đầu việc khuyến nghị cho Dev FE ở Sprint kế tiếp (`client-unity` & `client-j2me`)

### P0 — Xmap cho 2 Map mở rộng `195 ↔ 196`
Cập nhật 3 file dưới `GameProject/DragonBoy/Assets/Resources/TextData/`:
```text
# LinkMapsXmap.bytes
# Chú ý: menu index động tùy cờ FEATURE_NEW_MAPS_193_200!
# Khi CẢ HAI cờ 193_200 & 195_196 đều BẬT:
	0 195 1 60 2
	154 195 1 56 7
	195 154 0 0

# AutoLinkMapsWaypoint.bytes
	195 196

# GroupMapsXmap.bytes (thêm vào nhóm Vũ Trụ 6 & Ma Giới)
	193 197 200 195 196
```
- **Lưu ý quan trọng:** Nếu Admin tắt `FEATURE_NEW_MAPS_193_200` mà vẫn bật `FEATURE_MAPS_195_196`, chỉ số menu `Địa Ngục (Map 195)` sẽ dịch lên `GokuSSJ = 1`, `Whis = 6`.

### P1 — Đồng bộ UI Thanh Oxy trực tiếp từ Server (tùy chọn)
- Hiện tại `P2ExpansionHooks` trên Unity tự vẽ thanh Oxy local tại Map `197`.
- Đề xuất nhẹ: bổ sung gói tin nhỏ (ví dụ `CMD 120 sub 4`) hoặc parse % Oxy từ thông báo server để **thanh Oxy trên HUD Unity khớp 100%** khi người chơi đứng trên bệ `y <= 384` hoặc bật **Bình Oxy Ma Giới (`1898`, buff 5 phút)**.

### P2 — Art & Hiệu ứng riêng (nếu vẽ PNG mới về sau)
- Vẽ icon/part riêng cho **Bông tai Porata Cấp 4 (`1930`)** + 3 bộ `part` hợp thể cấp 4.
- Vẽ icon/aura riêng cho **15 món Đại Thiên Sứ (`1940–1954`)** và tinh chỉnh `dx/dy` khung ảnh cho `part 2166..2171` (*Future Gohan SSJ2* & *Vegeta Giáp Đen*) nếu cần căn pixel hoàn hảo hơn.
- J2ME: kiểm tra tải mượt `tile_map_data/195`, `196` và mob `94–106` (đã có `readUnsignedByte()` ở `6a6a2bf6b`).
