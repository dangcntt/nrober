# Kế Hoạch Lắp Ráp 24 Bộ Cải Trang Mới Từ `IconNew/` (BE + FE Client)

> **Ngày lập:** 24/12/2026  
> **Trạng thái:** `ĐÃ LẮP RÁP XONG (BE + SQL + PART)` — xem [sprint4a_costumes_iconnew.sql](file:///d:/Game/SRCGAME/scripts/sprint4a_costumes_iconnew.sql) & [give_24_costumes_acc1.sql](file:///d:/Game/SRCGAME/scripts/give_24_costumes_acc1.sql).  
> **Cập nhật 24/12/2026:** Tách riêng part đầu cho **Gogeta Super (`2110–2126`)** và **Gogeta Xeno (`2127–2143`)** (tổng **67 part `2099–2165`**, **19 đầu động `52–70`**, **24 `head_avatar`**, **24 cải trang `1871–1894`**), sửa trộn màu UI (trắng `29228–29231`) / Ego (tím `29233–29238`), vá `27509→27507`, bỏ ảnh 256×256 `28185` ở slot 14 chân Ultimate Hearts (`2146`), nâng `MAX_ITEMS_BAG = 120`, tăng `vsData = 11`, `vsItem = 11`.
> **Cam kết phạm vi:** **0 cần build lại code Client** (Unity `7ed0d75fb` & J2ME `c15f651d3`), **tránh 100%** dải ID của Time Rift (`1901–1910`) & Content Expansion (`1911–1975`).

---

## 1. Tổng Quan Tài Nguyên Đã Chuyển Vào `data/icon/x1..x4/`

- **Nguồn gốc:** `d:\Game\SRCGAME\IconNew\` *(giữ nguyên làm bản sao lưu gốc)* gồm 4 bộ:
  1. `broly super 1 và 3` — `53` PNG
  2. `gogeta` — `101` PNG
  3. `Ultimate Hearts` — `32` PNG
  4. `Vegito CC/output` — `71` PNG
- **Tổng số:** **`257` PNG gốc × 4 độ phân giải (`x1/x2/x3/x4`) = `1.028` file PNG** đã tạo bằng Lanczos RGBA (`x4 = 100%`, `x3 = 75%`, `x2 = 50%`, `x1 = 25%`).
- **Kiểm tra an toàn:**
  - `0` trùng ID với icon cũ trong `data/icon/x4/`.
  - `0` trùng chéo giữa 4 thư mục con trong `IconNew/`.
  - Toàn bộ ID nằm trong **`14787 – 29318 < maxSmallVersion (32767)`**.
- **Lưu ý 1 file thiếu trong gói gốc (`gogeta/27509.png`):**
  - Frame 3 của đầu **Gogeta SSJ3** đang thiếu `27509.png` → **xử lý khi lắp ráp:** tái sử dụng frame 1 **`27507`** ở slot thứ 3 để đầu động 3-frame lặp mượt không bị trống hình.

---

## 2. Bảng Phân Bổ ID An Toàn

### A. Dải `item_template` (`TYPE = 5` — 24 slot rỗng `1871–1894`, chừa dư `1895–1899`)
> Lưu ý giới hạn DB `item_template.description` là **`varchar(75)`**. Toàn bộ dùng khe `TYPE = 75` rỗng sẵn có bằng `UPDATE` idempotent để giữ nguyên bảng `2.000` item.

| Item ID | Nhóm | Tên Cải Trang | Loại đầu | `icon_id` | `avatar_id` | Thân / Chân dùng chung |
|---:|---|---|---|---|---|---|
| **`1871`** | Broly Super | **CT Broly Super Base** | Động 3-frame | `14794` | `14787` | `28194..28209` / `28210..28222` |
| **`1872`** | Broly Super | **CT Broly Super SSJ1** | Động 3-frame | `25947` | `25948` | `28194..28209` / `28210..28222` |
| **`1873`** | Broly Super | **CT Broly Super SSJ3** | Động 3-frame | `28192` | `28193` | `28194..28209` / `28210..28222` |
| **`1874`** | Gogeta Super | **CT Gogeta Super Base** | Tĩnh 1-frame | *Ghép trực quan 14 ảnh `256x256`* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1875`** | Gogeta Super | **CT Gogeta Super SSJ1** | Tĩnh 1-frame | *Ghép trực quan 14 ảnh `256x256`* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1876`** | Gogeta Super | **CT Gogeta Super SSJ3** | Động 3-frame *(vá `27509→27507`)* | *Ghép trực quan* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1877`** | Gogeta Super | **CT Gogeta Super Blue** | Động 2-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1878`** | Gogeta Super | **CT Gogeta Super UI** | Động 2-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1879`** | Gogeta Super | **CT Gogeta Super Ego** | Động 3-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1880`** | Gogeta Super | **CT Gogeta Ultra Ego 1** | Động 3-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Super (`29288..29316`) |
| **`1881`** | Gogeta Xeno | **CT Gogeta Xeno Base** | Tĩnh 1-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1882`** | Gogeta Xeno | **CT Gogeta Xeno SSJ1** | Tĩnh 1-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1883`** | Gogeta Xeno | **CT Gogeta Xeno SSJ3** | Động 3-frame *(vá `27509→27507`)* | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1884`** | Gogeta Xeno | **CT Gogeta Xeno Blue** | Động 2-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1885`** | Gogeta Xeno | **CT Gogeta Xeno UI** | Động 2-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1886`** | Gogeta Xeno | **CT Gogeta Xeno Ego** | Động 3-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1887`** | Gogeta Xeno | **CT Gogeta Xeno Ultra Ego 1** | Động 3-frame | *Ghép trực quan* | *Theo `icon_id`* | Thân Xeno (`25685..25713`) |
| **`1888`** | Ultimate Hearts | **CT Ultimate Hearts** | Tĩnh 1-frame | `28154` | `28154` | `28156..28171` / `28172..28185` *(dùng lại được cho Boss Hearts `-963` ở Sprint 5!)* |
| **`1889`** | Vegito CC | **CT Vegito CC Base** | Động 2-frame | `26152` *(xác nhận bằng thumbnail)* | `26160` | `26262..26273` / `26274..26286` |
| **`1890`** | Vegito CC | **CT Vegito CC SSJ** | Động 3-frame | `26153` *(xác nhận)* | `26168` | `26262..26273` / `26274..26286` |
| **`1891`** | Vegito CC | **CT Vegito CC SSJ3** | Động 3-frame | `26287` *(xác nhận)* | `26176` | `26262..26273` / `26274..26286` |
| **`1892`** | Vegito CC | **CT Vegito CC God** | Động 3-frame | `26288` *(xác nhận)* | `26200` | `26262..26273` / `26274..26286` |
| **`1893`** | Vegito CC | **CT Vegito CC Blue** | Động 3-frame | `26289` *(xác nhận)* | `26192` | `26262..26273` / `26274..26286` |
| **`1894`** | Vegito CC | **CT Vegito CC Ultra Ego** | Động 3-frame | `26290` *(xác nhận)* | `26224` | `26262..26273` / `26274..26286` |

*(Ghi chú: Trước khi viết SQL cuối, sẽ xuất bảng thumbnail cho 14 ảnh `256×256` của `gogeta/` và 6 ảnh `256×256` của `Vegito CC/` để ghép đúng từng dạng Super/Xeno/Vegito, không bị lệch hình.)*

### B. Dải `part` (`2099–2151` = `53` dòng)
- **Broly Super (`11` dòng):** `9` head (`3` bộ × 3 frame) + `1` body + `1` leg (`2099–2109`).
- **Gogeta (`20` dòng):** `16` head (`Base(1) + SSJ1(1) + SSJ3(3) + Blue(2) + UI(2) + Ego(3) + UltraEgo1(3)` — *lưu ý 16 hay 15 dòng kiểm lại chính xác theo file `New Text Document.txt` lúc sinh SQL*) + `2` body/leg Super + `2` body/leg Xeno (`2110–2129`).
- **Ultimate Hearts (`3` dòng):** `1` head + `1` body + `1` leg (`2130–2132`).
- **Vegito CC (`19` dòng):** `17` head (`Base(2) + SSJ(3) + SSJ3(3) + God(3) + Blue(3) + UltraEgo(3)`) + `1` body + `1` leg (`2133–2151`).
- *Cập nhật tham chiếu:* Dải `part` dự kiến trong `CONTENT_EXPANSION_PLAN_MAPS_MOBS_BOSSES_SKINS.md` sẽ lùi sang **`2152+`** để tránh đụng.

### C. `head_avatar` & `array_head_2_frames`
- **`head_avatar`:** Thêm ánh xạ `head_id -> avatar_id` cho toàn bộ đầu cải trang mới (tổng hiện có `495` dòng).
- **`array_head_2_frames` (`id 52..65` = `14` dòng, tiếp sau `max=51`):**
  - `3` đầu động Broly Super (`Base, SSJ1, SSJ3` — 3 frame)
  - `5` đầu động Gogeta (`SSJ3, Blue, UI, Ego, Ultra Ego 1` — 2–3 frame)
  - `6` đầu động Vegito CC (`Base` 2-frame; `SSJ, SSJ3, God, Blue, Ultra Ego` 3-frame)

---

## 3. Kế Hoạch Triển Khai Backend (Khi Bạn Duyệt)

1. **Tạo SQL patch idempotent** `scripts/sprint4a_costumes_iconnew.sql`:
   - `INSERT/ON DUPLICATE KEY UPDATE` cho `part` (`2099–2151`), `head_avatar`, `array_head_2_frames` (`52–65`).
   - `UPDATE item_template` cho `1871–1894` (`TYPE = 5`, `description <= 75` ký tự, gắn `head/body/leg` hoặc `part`).
   - *(Tùy chọn theo chỉ đạo của bạn)*: thêm vào **Shop VIP (`SHOP_VIP`)**, **Hộp quà sự kiện**, hoặc **chỉ tạo sẵn để Admin test**.
2. **Tăng version tải động trong `src/data/DataGame.java`:**
   - `vsData`: `9 → 10` *(ép mọi Client tải lại `NR_part` & `array_head_2_frames`)*
   - `vsItem`: `10 → 11` *(ép mọi Client tải lại `item_template`)*
3. **Rebuild & round-trip verify** `sql/nro_dev_latest.sql` trên MySQL `3307`, kiểm tra Java, commit & push `origin/main` (lưu ý `data/icon/x1..x4/` tổng `1.028` PNG đẩy theo 1 commit gọn hoặc chia đợt nếu GitHub cảnh báo dung lượng).

---

## 4. Kế Hoạch Phối Hợp FE Client (Unity `7ed0d75fb` & J2ME `c15f651d3`)

### Đánh giá tác động code
- **0 CẦN BUILD LẠI CODE CLIENT:** Cả Unity và J2ME đều tải động `NR_part`, `HEAD_AVATARS`, `ARR_HEAD_2_FRAMES`, `item_template` và ảnh `CMD -67` (`x1..x4`). Toàn bộ ID ảnh `<= 29318 < 32767`.

### Checklist kiểm thử FE sau khi BE triển khai
- [ ] **1. Tải động cache mới:** Đăng nhập Unity (PC/Android/iOS) & J2ME sau khi tăng `vsData`/`vsItem` → xác nhận tự cập nhật `NR_part` + `NRitem`, không lỗi `SmallImage` ở ID `29318`.
- [ ] **2. Kiểm tra hiển thị 4 bộ đại diện:** Mặc thử `Ultimate Hearts (1888)` (1-frame), `Vegito CC Base (1889)` (2-frame), `Broly SSJ3 (1873)` (3-frame), `Gogeta Ultra Ego 1 (1880)` (3-frame) → kiểm tra lệch tọa độ `dx, dy` khi đứng, chạy, bay, đánh và tốc độ nhấp nháy đầu động.
- [ ] **3. Kiểm tra avatar & icon hành trang:** Xác nhận ảnh `256×256` (`x4`) / `64×64` (`x1`) hiển thị gọn trong ô túi & khung avatar góc trái trên mobile (`x2/x3`) và J2ME (`x1`).
- [ ] **4. Tùy chọn nâng cấp visual sau (không bắt buộc đợt này):** Nối thêm hiệu ứng **Bóng mờ (Afterimage `styleId=1` Whis)** hoặc **Aura đổi màu** trong `P2ExpansionHooks` trên `client-unity` cho nhóm `Gogeta UI/Ego`, `Vegito Blue/Ultra Ego`, `Ultimate Hearts`.
