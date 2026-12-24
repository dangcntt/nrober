# Kế Hoạch Mở Rộng Nội Dung: Map, Quái, Boss, Cải Trang & Trang Bị Mới

> **Ngày lập:** 24/12/2026  
> **Trạng thái:** `DESIGN / CHỜ DUYỆT TRIỂN KHAI` *(chỉ là tài liệu kiến trúc — chưa sửa Java, SQL hay Client)*  
> **Đối chiếu trực tiếp:** Live MySQL `nro` (`127.0.0.1:3306`), `data/map/tile_map_data/`, `data/icon/x4/`, `data/effdata/`, `src/boss/BossID.java`, `src/data/DataGame.java`, `docs/ROADMAP_SERVER_VS_CLIENT.md`, `docs/FE_CLIENT_UNITY_PLAN.md`, `docs/PLAN_EVENT_TIME_RIFT.md`.  
> **Cam kết tránh xung đột:** Toàn bộ dải ID dưới đây **tránh hoàn toàn** tài nguyên đã đặt chỗ cho sự kiện **Time Rift** (`item 1901–1910`, `icon 22001–22010`, `NPC 111`, `Boss -950, -951`) và các Sprint 1–3 (`map 165, 166, 183–185`, `badge 19`, `Boss -924..-949`).

---

## 0. Pre-Flight Blocker & Checklist Dọn Dẹp (BẮT BUỘC Trước Sprint 4B/5)

### 🚨 Pre-Flight Blocker: Giới hạn `mob_template > 127` trên Wire Protocol (`CMD -28 sub 6`)
Hiện DB có `119` quái (`0..118`). Khi thêm 15 quái mới (`119–133`), tổng số đạt **`134 > 127`** — nếu Client đọc **signed `readByte()`**, giá trị `134` sẽ bị tràn thành **`-122`** và gây lỗi `NegativeArraySizeException` / `OverflowException` ngay khi vào game!

- **Java Server — `d:\MinhDangDev\nrober\src\data\DataGame.java:129`** *(giữ nguyên `writeByte` cho `0..255` nếu không muốn phá giao thức cũ, hoặc nâng đồng bộ lên `writeShort` khi vượt `255`)*:
```java
// Hiện tại (dòng 129): gửi 1 byte (an toàn 0..255 nếu Client dùng readUnsignedByte())
msg.writer().writeByte(Manager.MOB_TEMPLATES.size());
// Phương án mở rộng >255 (khi nâng đồng bộ cả 3 repo + tăng vsMap):
// msg.writer().writeShort(Manager.MOB_TEMPLATES.size());
```

- **Unity Client — `d:\MinhDangDev\nrober-pk9r\GameProject\DragonBoy\Assets\Scripts\Assembly-CSharp\Controller.cs:4144-4150`**:
```csharp
// Trước (bị tràn signed sbyte ở >127):
// Mob.arrMobTemplate = new MobTemplate[d.readByte()];
// for (sbyte b2 = 0; b2 < Mob.arrMobTemplate.Length; b2++)

// Đã nâng cấp Wave 3 (hỗ trợ 0..255, tương thích ngược 100%):
Mob.arrMobTemplate = new MobTemplate[d.readUnsignedByte()];
for (int b2 = 0; b2 < Mob.arrMobTemplate.Length; b2++)
{
    Mob.arrMobTemplate[b2] = new MobTemplate();
    Mob.arrMobTemplate[b2].mobTemplateId = (sbyte)b2; // Lưu ý: nên đổi field sang short/int nếu dùng >127
```

- **J2ME Client — `d:\MinhDangDev\nrober-j2me\src\nro\Controller.java:4031`** *(CHƯA vá — BẮT BUỘC sửa trước khi thêm quái `>= 128`)*:
```java
// Hiện tại (dòng 4031 — signed byte, tràn âm khi >= 128):
Mob.arrMobTemplate = new MobTemplate[stream.readByte()];

// Sửa thành (an toàn 0..255, tương thích ngược 100%):
Mob.arrMobTemplate = new MobTemplate[stream.readUnsignedByte()];
```

> **Ghi chú thêm:** Tương tự, `MAP_TEMPLATES.length` (`169 → 184`) tại `DataGame.java:117` cũng đi qua `writeByte(...)` — phải đảm bảo cả Unity & J2ME dùng `readUnsignedByte()` cho số lượng map.

### ✅ Pre-Flight Cleanup Checklist
- [ ] **Vá `J2ME Controller.java:4031`** (`readByte()` → `readUnsignedByte()`) và xác nhận `MobTemplate.mobTemplateId` trên Unity (`Controller.cs:4149`) không gây lỗi âm khi `id >= 128`.
- [ ] **Bổ sung dòng DB `map_template` cho `map 168`**: hiện **12 `BossData` ĐHVT** (`O_DO`, `XINBATO`, `CHA_PA`, `PON_PUT`, `CHAN_XU`, `TAU_PAY_PAY`, `YAMCHA`, `POCOLO`, `JACKY_CHUN`, `THIEN_XIN_HANG`, `THIEN_XIN_HANG_CLONE`, `LIU_LIU`) đang trỏ `mapJoin = {168}`; file `data/map/tile_map_data/168` (`1,250 B`) đã có sẵn nhưng thiếu dòng trong DB `nro.map_template`.
- [ ] **Bổ sung icon `20097.png` (`x1..x4`)** cho item **`1851` (*Broly Nes*)** hoặc đổi `icon_id` về icon hợp lệ (hiện `20097.png` không tồn tại trong `data/icon/x4/`).
- [ ] **Tối ưu GC `DataGame.sendRes` (`DataGame.java:465-493`)**: thay `ByteBuffer.allocate(1024 * 1024)` + `ByteArrayOutputStream` trong vòng lặp từng file bằng `Files.readAllBytes(fileEntry.toPath())` — giảm rác heap mỗi lượt tải mới `x4` từ **~1.45 GiB → ~100 MB** (**giảm ~14× GC churn**).

---

## 1. Bảng Cấp Phát ID An Toàn (Đối Chiếu Thực Tế MySQL `nro` & Disk)

| Bảng / Tài nguyên | Thực trạng hiện tại (24/12/2026) | Đã đặt chỗ (Sprint 1–3 & Time Rift) | **Dải ID cấp phát mới (AN TOÀN)** | Ghi chú kỹ thuật & Rủi ro cần lưu ý |
|---|---|---|---|---|
| **`map_template`** | `169` dòng (`id 0..185`). Thiếu khe `[150, 167–182]`. `tile_map_data/` có `179` file (`max = 200`, đã có sẵn `167–182, 197, 200`) | Sprint 1+2: `145, 153–155, 165, 166, 183–185` | **`186–200`** *(15 map mới; tổng `184` dòng)* | `DataGame.java:117` dùng `writeByte(MAP_TEMPLATES.length)`. `184 <= 255` (an toàn nếu Client đọc `readUnsignedByte()`), **bắt buộc xác minh Client Unity/J2ME không đọc signed `readByte()` (>127)**. |
| **`mob_template`** | `119` dòng (`id 0..118`, **0 khe trống**) | — | **`119–133`** *(15 quái mới; tổng `134` dòng)* | **Cảnh báo:** `134 > 127`! `DataGame.java:129` dùng `writeByte(MOB_TEMPLATES.size())`. Phải kiểm chứng Client đọc `readUnsignedByte()` (Unity & J2ME) trước khi vượt mốc `127` quái. |
| **`npc_template`** | `93` dòng (`id 0..110`, trống `[85..102]`) | Time Rift: **`111`** (`Sứ Giả Thời Không`) | **`112–118`** *(7 NPC mới; tổng `101` dòng)* | `101 < 127` — hoàn toàn an toàn trong phạm vi signed byte tại `DataGame.java:121`. |
| **`item_template`** | `2,000` dòng (`id 0..1999`). Khe `TYPE=75` rỗng: `1871–1899` và `1901–1999` (`1900` = *Ghost Rider*) | Time Rift: **`1901–1910`** | **`1911–1975`** *(65 slot sẵn có, không đổi kích thước bảng)*; dự phòng **`1976–1999`** (24 slot) & **`1871–1899`** (29 slot) | Tận dụng dòng `TYPE=75` rỗng hiện có bằng `UPDATE` idempotent, giữ nguyên `2,000` item giúp `vsItem` tải ổn định trên mọi bản Client. |
| **`item_option_template`** | `251` dòng (`id 0..250`, **0 khe trống**) | — | **`251–258`** *(8 option mới)* | Không giới hạn 127 (`writeShort` / `readUnsignedByte` — kiểm chứng giới hạn hiển thị khi >255). |
| **`BossID`** (`src/boss/BossID.java`) | Dải cao nhất hiện tại: Sprint 3 kết thúc ở **`-949`** (`DARK_KING_FU`) | Sprint 2: `-930..-936`<br>Sprint 3: `-940..-949`<br>Time Rift: **`-950, -951`** | **`-960..-969`** *(10 boss ID chính)*; dự phòng **`-970..-989`** | Tránh tuyệt đối `-924..-951`. Không trùng các ID mini-boss cũ (`-77..-97`, `-203..-613`). |
| **`data_badges`** | `16` dòng (`1..9, 12..18`; trống `10, 11`) | Sprint 2 SQL: **`19`** (`idEffect=217`, `idItem=1288`) | **`20–26`** *(7 danh hiệu mới)* | Đảm bảo tạo kèm file `effdata/DataEffect_<id>` + `effect/x1..x4/ImgEffect_<id>.png` khi triển khai. |
| **`icon` (`data/icon/x1..x4`)** | `x4` có `16,510` file (`max = 31862`). Khoảng **`20000..22010` trống 100%** (chỉ có 33 file `>= 22000`: `25000, 31831..31862`) | Time Rift: **`22001–22010`** | **`22011–22120`** *(110 slot PNG mới, `< maxSmallVersion = 32767`)* | Luôn xuất đủ 4 độ phân giải `x1 (16px), x2 (32px), x3 (48px), x4 (64px)` định dạng RGBA PNG trong suốt. |
| **`part`** | `2,099` dòng (`id 0..2098`; khe lẻ `1919`) | — | **`2099–2165`** *(67 part = ~22 bộ head/body/leg)* | Mỗi cải trang/hình thái boss/hợp thể cần 3 dòng liên tiếp `(head, body, leg)` với `TYPE = 0, 1, 2`. |
| **`effdata`** | `151` file (`max = 1028`). Trống: **`257–279`** (23 slot), **`285–500`** (216 slot), **`502–999`** (498 slot) | Sprint 2 SQL: **`217`** *(chưa có file trên đĩa)* | **`260–279`** *(20 effect mới cho danh hiệu/aura/UI Sign)* | Không đè `201..256`, `280..284`, `501`, `1000..1028`. |

> **Phát hiện kiểm toán bonus (cần vá ở Sprint dọn lỗi riêng, không gộp vào bản mở rộng):**
> 1. Có **12 `BossData`** trong `src/boss/BossesData.java` (`O_DO`, `XINBATO`, `CHA_PA`, `PON_PUT`, `CHAN_XU`, `TAU_PAY_PAY`, `YAMCHA`, `POCOLO`, `JACKY_CHUN`, `THIEN_XIN_HANG`, `THIEN_XIN_HANG_CLONE`, `LIU_LIU`) đang trỏ `mapJoin = {168}`, trong khi `map 168` **có file `tile_map_data/168` (1,250 B) nhưng thiếu dòng trong DB `map_template`**.
> 2. Item **`1851` (*Broly Nes*)** trỏ tới `icon_id = 20097` nhưng file `20097.png` hiện không tồn tại trong `data/icon/x4/`.
> 3. `data/map/tile_map_data/197` (2,658 B) và `200` (3,502 B) **đã tồn tại sẵn** trên đĩa — có thể tái sử dụng hoặc thay thế chủ đích cho Cụm 3 (Ma Giới).

### Giá trị `tile_id`, `bg_id`, `bg_type` sẵn có trong DB (tái sử dụng an toàn nếu chưa vẽ tileset mới)
- **`tile_id`:** `1–31, 41, 42` *(gợi ý: `29` Hành tinh Bill, `30` Ngục tù, `31` Rừng nguyên thủy, `25` Băng tuyết, `12` Sa mạc/tối, `13` Võ đài, `41/42` Thành cổ)*.
- **`bg_id`:** `-1, 0–3, 5–13, 15–18` *(gợi ý: `16` Bill, `17` Ngục tù, `18` Rừng nguyên thủy, `10` Võ đài, `11` Bóng tối/Sa mạc, `8` Băng/Phòng TN)*.
- **`bg_type`:** `0, 1, 2, 3, 4, 5, 100` *(`0` thường, `1` sương mù, `2` tối, `5` tuyết rơi, `100` phòng thí nghiệm)*.

---

## 2. Thiết Kế Map Mới (3 Cụm — Tổng 15 Map: `186–200`)

### Tổng quan cấu trúc 3 cụm
```text
Map 154 (Hành tinh Bill) ◄──► [186] Cánh Rừng Bill ◄──► [187] Đỉnh Thần Giới (◄──► Map 145 Võ Đài Siêu Cấp)
                                     │
                                     ▼ (NPC 112: Fuwa)
                      ┌─────────────────────────────────────────┐
                      │         CỤM 2: VŨ TRỤ 6 (188–193)       │
                      │  188 Hành tinh Sadala ◄► 189 Thảo nguyên│
                      │  190 Núi Pha Lê       ◄► 191 Đấu trường │
                      │  192 Thành phố Cổ U6  ◄► 193 Lõi Hủy Diệt│
                      └─────────────────────────────────────────┘
                                     │
                                     ▼ (NPC 114: Marba / Cổng Ma Giới)
                      ┌─────────────────────────────────────────┐
                      │      CỤM 3: MA GIỚI (194–200)           │
                      │  [Thế giới 3 & 2 — bodyScale = 0.72]    │
                      │  194 Bến Cảng Ma Giới ◄► 195 Hang Dung Nham
                      │  196 Vùng Đất Đá Đỏ   ◄► 197 Biển Sâu Ma Giới (Oxy HUD)
                      │  198 Đền Tamagami     ◄► 199 Đảo Khoai Ma Giới
                      │  200 Cung Điện Gomah  (Boss 3 dạng)     │
                      └─────────────────────────────────────────┘
```

### Bảng chi tiết 15 Map mới

| Map ID | Cụm | Tên Map | `tile_id` | `bg_id` | `bg_type` | Kích thước (px / ô 24px) | `zones` / `max_p` | Waypoint (2 chiều) | NPC đặt tại map | Cơ chế gameplay đặc thù |
|---|---|---|---|---|---|---|---|---|---|---|
| **`186`** | C1 | **Cánh Rừng Bill** | `29` | `16` | `0` | `1920×720` (`80×30`) | `10 / 15` | `154 ↔ 186 ↔ 187` | `112` (*Fuwa — dẫn sang U6*) | Rơi **Mảnh Goku UI / Jiren**; spawn **Goku UI Sign (`-960`)**. |
| **`187`** | C1 | **Đỉnh Thần Giới** | `13` | `10` | `0` | `1440×600` (`60×25`) | `8 / 15` | `186 ↔ 187 ↔ 145` | `113` (*Thiên Sứ Hướng Dẫn*) | Đấu trường không rơi khỏi sàn; spawn **Jiren Limit Breaker (`-961`)**. |
| **`188`** | C2 | **Hành Tinh Sadala (U6)** | `31` | `18` | `0` | `1920×720` (`80×30`) | `10 / 15` | `186 (NPC) ↔ 188 ↔ 189` | `112` (*Fuwa*) | Cửa ngõ **NV 43**; mở nhóm Xmap **Vũ Trụ 6**. |
| **`189`** | C2 | **Thảo Nguyên Xayda U6** | `31` | `18` | `0` | `2160×720` (`90×30`) | `10 / 15` | `188 ↔ 189 ↔ 190` | — | Quái farm TNSM cao + rơi **Mảnh BT4** (`0.8%`). |
| **`190`** | C2 | **Núi Pha Lê U6** | `25` | `8` | `5` | `1920×768` (`80×32`) | `10 / 15` | `189 ↔ 190 ↔ 191` | — | Gió lạnh giảm nhẹ tốc chạy 10% (trừ khi mặc CT Tuyết/Noel). |
| **`191`** | C2 | **Đấu Trường Vũ Trụ 6** | `13` | `10` | `0` | `1680×624` (`70×26`) | `8 / 15` | `190 ↔ 191 ↔ 192` | `112` (*Fuwa*) | Spawn **Kefla SSJ2 (`-962`)** — hoàn thành **NV 44–45**. |
| **`192`** | C2 | **Thành Phố Cổ U6** | `41` | `1` | `0` | `1920×720` (`80×30`) | `8 / 15` | `191 ↔ 192 ↔ 193` | — | Mini-quest thu thập **Tinh Thể Hủy Diệt** cho **NV 45**. |
| **`193`** | C2 | **Lõi Hủy Diệt U6** | `30` | `17` | `2` | `1680×672` (`70×28`) | `8 / 15` | `192 ↔ 193` | — | **NV 46**; spawn **Hearts (`-963`)**, rơi **Khóa Chỉ Số BT4**. |
| **`194`** | C3 | **Bến Cảng Ma Giới** | `41` | `1` | `0` | `1920×720` (`80×30`) | `10 / 15` | `165 (NPC 114) ↔ 194 ↔ 195` | `114` (*Marba*), `115` (*Chủ Quán Khoai*) | **`bodyScale = 0.72`** (thu nhỏ char & đệ); **Minigame Bưng Khoai**. |
| **`195`** | C3 | **Hang Dung Nham Ma Giới** | `12` | `11` | `2` | `2160×768` (`90×32`) | `10 / 15` | `194 ↔ 195 ↔ 196` | — | **`bodyScale = 0.72`**; **Vùng dung nham** trừ `2% HP/s` nếu đứng sát đáy không có Buff/Thú cưng kháng nhiệt. |
| **`196`** | C3 | **Vùng Đất Đá Đỏ** | `42` | `11` | `2` | `1920×720` (`80×30`) | `10 / 15` | `195 ↔ 196 ↔ 197` | `116` (*Lão Đoán Cốc*) | **`bodyScale = 0.72`**; **Minigame Đoán Cốc** & rơi nguyên liệu Ma Giới. |
| **`197`** | C3 | **Biển Sâu Ma Giới** | `25` *(hoặc mới)* | `8` | `1` | `2160×840` (`90×35`) | `8 / 15` | `196 ↔ 197 ↔ 198` | `117` (*Thợ Câu Ma Giới*) | **`bodyScale = 0.72`**; **Thanh Oxy `P2ExpansionHooks`** (mất `5%/s`, hồi `15%/s` khi ngoi mặt nước / chạm bong bóng khí; cạn `0%` trừ `5% HP/s`); **Minigame Câu Cá**. |
| **`198`** | C3 | **Đền Tamagami** | `42` | `1` | `0` | `1680×720` (`70×30`) | `8 / 15` | `197 ↔ 198 ↔ 199` | `118` (*Người Gác Phù Điêu*) | **`bodyScale = 0.72`**; **Minigame Ghép Phù Điêu**; spawn **3 Tamagami (`-964, -965, -966`)** theo lượt. |
| **`199`** | C3 | **Đảo Khoai Ma Giới** | `31` | `18` | `0` | `1920×720` (`80×30`) | `10 / 15` | `198 ↔ 199 ↔ 200` | — | **`bodyScale = 0.72`**; farm nguyên liệu chế tạo **3 ô trang bị mới** (Mắt Thứ 3 / Danh Hiệu / Pet Đệ). |
| **`200`** | C3 | **Cung Điện Gomah** | `42` *(hoặc mới)* | `17` | `2` | `1920×768` (`80×32`) | `6 / 15` | `199 ↔ 200` | — | **NV 57**; đấu trường Boss cuối **Ma Vương Gomah 3 dạng (`-967..-969`)**, kích hoạt cơ chế **3 ô trang bị mới** (`+15% kháng hiệu ứng Ma Nhãn`). |

### Cấu hình Xmap dự kiến (`Resources/TextData/`)
```text
# --- LinkMapsXmap.bytes ---
# Cụm 1: Cánh Rừng Bill & Đỉnh Thần Giới
	154 186 1 112 0
	186 154 1 112 1
	145 187 1 113 0
# Cụm 2: Vũ Trụ 6
	186 188 1 112 2
	188 186 1 112 0
# Cụm 3: Ma Giới
	165 194 1 114 0
	194 165 1 114 0

# --- AutoLinkMapsWaypoint.bytes ---
	186 187
	188 189 190 191 192 193
	194 195 196 197 198 199 200

# --- GroupMapsXmap.bytes ---
Vũ Trụ 6|Universe 6
	186 187 188 189 190 191 192 193
Ma Giới|Demon Realm
	194 195 196 197 198 199 200
```

### Tương thích `P2ExpansionHooks` (đã sẵn khung trên Client Unity)
- **`bodyScale = 0.72`:** Máy chủ gửi cờ/sub-command (hoặc Client bật theo `TileMap.mapID >= 194 && TileMap.mapID <= 200`) để thu nhỏ render nhân vật & đệ tử mà **không thay đổi hitbox**.
- **Thanh Oxy (`map 197`):** Chỉ hiện trên map biển sâu `197`, tự ẩn khi rời map. Không chặn di chuyển nếu thiếu Oxy — chỉ gây DoT khi `Oxy == 0` để tránh kẹt map.
- **3 ô trang bị mới:** *(1) Con mắt thứ 3*, *(2) Danh hiệu Hộ Vệ Vũ Trụ*, *(3) Thú cưng đệ tử* — đồng bộ dữ liệu động sau mảng `itemsBody` hiện hữu khi kích hoạt trên cả BE + Client.

---

## 3. Thiết Kế Quái Mới (15 `mob_template`: ID `119–133`)

> **Lưu ý:** Sau khi thêm `119–133`, `MOB_TEMPLATES.size() = 134` (**vượt `127`**). Phải kiểm chứng `Controller.cs` (Unity) & `Controller.java` (J2ME) đọc `readUnsignedByte()` ở `CMD -28 sub 6` trước khi deploy!

| Mob ID | Cụm / Map spawn | Tên quái | `type` | HP cơ bản | `percent_dame` | TNSM / đòn (gốc) | Cơ chế đặc biệt | Drop table chính |
|---|---|---|---|---:|---:|---:|---|---|
| **`119`** | C1 (`186`) | **Thú Rừng Thần** | `1` (đất) | `12,000,000` | `8%` | `48,000` | Đòn đánh có 10% choáng 1s | Vàng, `1956` Mảnh Goku UI (`1.5%`), `1957` Mảnh Jiren (`1.2%`) |
| **`120`** | C1 (`186`) | **Chim Năng Lượng Bill** | `4` (bay) | `14,000,000` | `9%` | `54,000` | Bay tầm cao, né đòn cận chiến khi máu >80% | Vàng, `1956` Mảnh Goku UI (`1.8%`), `1954` Mảnh Rađa ĐTS (`0.4%`) |
| **`121`** | C1 (`187`) | **Cận Vệ Thiên Sứ** | `1` | `20,000,000` | `10%` | `65,000` | Phản 5% sát thương cận chiến trong 3s mỗi 15s | `1950–1954` Mảnh ĐTS (`0.5%`), `1960` Đá cấp 10 (`0.15%`) |
| **`122`** | C2 (`188`) | **Chiến Binh Sadala** | `1` | `16,000,000` | `8%` | `56,000` | Đánh nhanh khi HP < 30% | `1931` Mảnh vỡ BT4 (`0.8%`), Đồ Thần Linh hiếm |
| **`123`** | C2 (`189`) | **Khỉ Sắt U6** | `1` | `18,000,000` | `9%` | `60,000` | Giáp dày (giảm 15% sát thương đòn thường) | `1931` Mảnh vỡ BT4 (`1.0%`), `457` Thỏi vàng (`0.2%`) |
| **`124`** | C2 (`190`) | **Golem Pha Lê U6** | `1` | `22,000,000` | `10%` | `68,000` | Đóng băng nhẹ (`-10%` tốc chạy 2s) | `1960` Đá cấp 10 (`0.2%`), `1950–1951` Mảnh Áo/Quần ĐTS (`0.6%`) |
| **`125`** | C2 (`191`) | **Chiến Sĩ Vũ Trụ 6** | `4` (bay) | `24,000,000` | `10%` | `72,000` | Hồi `5% HP` nếu không nhận sát thương trong 5s | `1952–1953` Mảnh Găng/Giày ĐTS (`0.6%`), Thẻ Radar U6 |
| **`126`** | C2 (`192`) | **Lính Máy Magetta** | `1` | `26,000,000` | `11%` | `76,000` | Khi chết phát nổ `3% HP` diện hẹp quanh nó | `1931` Mảnh vỡ BT4 (`1.2%`), Tinh Thể Hủy Diệt (NV 45) |
| **`127`** | C2 (`193`) | **Bóng Tối Hủy Diệt** | `4` (bay) | `30,000,000` | `12%` | `85,000` | Hút `5% KI` mỗi đòn trúng | `1932` Khóa Chỉ Số BT4 (`0.3%`), `1960` Đá cấp 10 (`0.25%`) |
| **`128`** | C3 (`194`) | **Lính Tuần Ma Giới** | `1` | `28,000,000` | `10%` | `80,000` | Kích thước thu nhỏ tương ứng `bodyScale 0.72` | Vàng, `1965` Mảnh Ma Nhãn (`0.8%`), Khoai Ma Giới |
| **`129`** | C3 (`195`) | **Tiểu Quỷ Dung Nham** | `1` | `32,000,000` | `11%` | `90,000` | Gây cháy nhẹ (`1% HP/s` trong 3s) | `1965` Mảnh Ma Nhãn (`1.0%`), `1960` Đá cấp 10 (`0.25%`) |
| **`130`** | C3 (`196`) | **Bọ Cạp Đá Đỏ** | `1` | `35,000,000` | `12%` | `95,000` | Kháng choáng 50%, giáp phản độc nhẹ | `1966` Đá Kháng Nhiệt (`1.5%`), Mảnh ĐTS (`0.6%`) |
| **`131`** | C3 (`197`) | **Cá Săn Mồi Biển Sâu** | `4` (bơi) | `36,000,000` | `12%` | `98,000` | Húc làm giảm thêm `8%` thanh Oxy | `1967` Ngọc Biển Ma Giới (`1.5%`), Cá hiếm câu cá |
| **`132`** | C3 (`198`) | **Hộ Vệ Đền Cổ** | `1` | `40,000,000` | `13%` | `108,000` | Bật khiên giảm `30%` sát thương trong 4s mỗi 20s | `1968` Mảnh Phù Điêu (`1.5%`), `1932` Khóa BT4 (`0.35%`) |
| **`133`** | C3 (`199–200`) | **Hiến Binh Gomah** | `1` | `45,000,000` | `14%` | `120,000` | Đòn chí mạng xuyên 15% giáp | `1965` Mảnh Ma Nhãn (`1.5%`), `1950–1954` Mảnh ĐTS (`0.8%`), `1960` Đá +10 (`0.3%`) |

---

## 4. Thiết Kế Boss Mới (8 Boss — 10 `BossID`: `-960..-969`)

| Boss ID | Tên Boss | Map spawn | Hồi sinh | HP / Dạng | Damage Cap | Cơ chế Phase / Khiên đặc trưng | Phần thưởng chính (Drop / Last-hit) | Danh hiệu `data_badges` & `idEffect` |
|---|---|---|---|---:|---:|---|---|---|
| **`-960`** | **Goku UI Sign** *(2 pha: Sign → PUI)* | `186` *(Cánh Rừng Bill)* | `30p` | `800M` → `1.2B` | `3,000,000` | **Tự né 25%** đòn cận chiến ở Sign; chuyển PUI ở 0 HP bật **Afterimage Whis (`styleId=1`)**, tăng tốc đánh +20%. | `1956` Mảnh Goku UI (x3–5), CT Goku UI Sign/PUI HSD (`1915/1916`, 5% VV), `1960` Đá +10, Thỏi vàng `457`. | **`id=20`** — *Bản Năng Vô Cực* (`idEffect=260`, `idItem=1915`, +10% SĐ/Né) |
| **`-961`** | **Jiren Limit Breaker** | `187` *(Đỉnh Thần Giới)* | `45p` | `1.5B` | `3,500,000` | 2 ngưỡng `<60%` và `<25% HP`: bùng phát **Khiên Đỏ** đẩy lùi xung quanh, giảm `60%` sát thương trong 15s (vỡ sau 35 đòn). | `1957` Mảnh Jiren (x3–5), CT Jiren LB (`1918`, 5% VV), `1950–1954` Mảnh ĐTS (x2), `1960` Đá +10. | **`id=21`** — *Vượt Giới Hạn* (`idEffect=261`, `idItem=1918`, +12% HP/SĐ) |
| **`-962`** | **Kefla SSJ2** *(Caulifla+Kale hợp thể)* | `191` *(Đấu Trường U6)* | `30p` | `900M` | `2,800,000` | Dưới `50% HP` tung chùm tia laze vòng tròn (AoE 300px) mỗi 18s — né ra ngoài tránh choáng 2s. | `1931` Mảnh vỡ BT4 (x4–6), `1950–1954` Mảnh ĐTS, Đồ Thần Linh, Thỏi vàng `457`. | **`id=22`** — *Chiến Thần U6* (`idEffect=262`, `idItem=1931`, +8% CM/SĐ) |
| **`-963`** | **Hearts** *(Chủ mưu Lõi Hủy Diệt)* | `193` *(Lõi Hủy Diệt U6)* | `60p` | `1.8B` | `4,000,000` | **Trọng lực U6:** mỗi 25s kéo người chơi về tâm và giảm 30% tốc chạy trong 6s; `<30% HP` gọi khiên Lập Phương (vỡ khi đánh 40 đòn). | `1932` Khóa Chỉ Số BT4, `1930` Bông tai BT4 (tỷ lệ thấp `2%`), Mảnh ĐTS (x3), `1960` Đá +10. | **`id=23`** — *Kẻ Phá Lõi Hủy Diệt* (`idEffect=263`, `idItem=1930`, +12% HP/KI/SĐ) |
| **`-964`** | **Tamagami Số 3** *(Búa Chiến)* | `198` *(Đền Tamagami)* | `40p` | `1.0B` | `3,000,000` | Chuỗi đánh lượt `3 → 2 → 1`: nện búa gây choáng diện hẹp; bắt buộc thắng câu đố/phù điêu trước khi vào khu Boss. | `1968` Mảnh Phù Điêu (x4), `1965` Mảnh Ma Nhãn (x2), Ngọc Rồng Ma Giới 3 sao. | — *(chung chuỗi danh hiệu Tamagami)* |
| **`-965`** | **Tamagami Số 2** *(Đinh Ba Biển)* | `198` *(Đền Tamagami)* | Sau `-964` | `1.3B` | `3,200,000` | Tạo vùng nước xoáy giảm `15% KI` và `10% tốc đánh` mỗi 20s; giảm sát thương từ đòn xa khi cầm khiên nước. | `1967` Ngọc Biển Ma Giới (x4), `1965` Mảnh Ma Nhãn (x3), Ngọc Rồng Ma Giới 2 sao. | — |
| **`-966`** | **Tamagami Số 1** *(Kiếm Ánh Sáng)* | `198` *(Đền Tamagami)* | Sau `-965` | `1.6B` | `3,500,000` | Lướt chém liên hoàn 3 hit; `<40% HP` mở **Kiếm Trận** phản 20% sát thương trong 8s. | `1965` Mảnh Ma Nhãn (x4), `1932` Khóa BT4, Ngọc Rồng Ma Giới 1 sao. | **`id=24`** — *Chinh Phục Tamagami* (`idEffect=264`, `idItem=1965`, +14% HP/KI/SĐ) |
| **`-967..-969`** | **Ma Vương Gomah (3 dạng)**<br>`-967` Base → `-968` Mắt Thứ 3 → `-969` Giant Gomah | `200` *(Cung Điện Gomah)* | `90p` *(Boss Thế Giới)* | `1.0B` → `1.8B` → `2.8B` | `4,500,000` | **Dạng 1:** Triệu hồi 2 lính `133` mỗi 30s.<br>**Dạng 2 (Mắt Thứ 3):** Bật khiên Ma Nhãn giảm `65%` sát thương ở `70%/35% HP` (ai mang **Con mắt thứ 3** giảm hiệu quả khiên còn `30%`).<br>**Dạng 3 (Giant):** AoE chấn động toàn khu mỗi 25s; **thưởng theo BXH sát thương** + Last-hit rơi `1919` CT Gomah. | **Top 1 sát thương / Last-hit:** CT **Ma Vương Gomah** (`1919`, 10% VV), **Con mắt thứ 3** (`1961`), `1960` Đá +10 (x2), `1932` Khóa BT4, `457` Thỏi vàng (x20). | **`id=25`** — *Hộ Vệ Vũ Trụ* (`idEffect=265`, `idItem=1961`, +18% HP/KI/SĐ, vòng cấp 5) |

---

## 5. Thiết Kế Cải Trang, Trang Bị & Vật Phẩm Mới

> Toàn bộ item ID sử dụng dải `TYPE=75` rỗng sẵn có **`1911–1971`** (tránh Time Rift `1901–1910`). `Afterimage styleId` khớp trực tiếp với `Char.cs` hiện hữu (`0 = Sao đen/mặc định`, `1 = Whis`, `2 = Halloween`, `3 = Noel`).

### A. Bộ Cải Trang Mới (Gắn `Afterimage styleId` & `part`)

| Item ID | Tên Cải Trang | Icon ID | `part` (`head/body/leg`) | `Afterimage styleId` | Option chính (tham khảo VV) | Nguồn kiếm |
|---|---|---:|---|---|---|
| **`1911`** | **Goku Áo Dài Tết** | `22011` | `2099 / 2100 / 2101` | `0` *(Sao đen)* | `+28% SĐ, +28% HP/KI, +20% TNSM` | Sự kiện Tết / Shop |
| **`1912`** | **Chi Chi Áo Dài Tết** | `22012` | `2102 / 2103 / 2104` | `0` *(Sao đen)* | `+25% SĐ, +30% HP/KI, +15% May mắn` | Sự kiện Tết / Shop |
| **`1913`** | **Gohan Zombie** | `22013` | `2105 / 2106 / 2107` | **`2` *(Halloween)*** | `+26% SĐ, +26% HP/KI, Hút 5% HP` | Sự kiện Halloween |
| **`1914`** | **Android 18 Noel** | `22014` | `2108 / 2109 / 2110` | **`3` *(Noel)*** | `+26% SĐ, +30% KI, +10% CM` | Sự kiện Noel |
| **`1915`** | **Goku UI Sign** | `22015` | `2111 / 2112 / 2113` | **`1` *(Whis)*** | `+32% SĐ, +30% HP/KI, +8% Né` | Boss `-960` / Ghép Thẻ |
| **`1916`** | **Goku Perfected UI (PUI)** | `22016` | `2114 / 2115 / 2116` | **`1` *(Whis)*** | `+38% SĐ, +35% HP/KI, +12% Né, +10% CM` | Tiến hóa `1915` + Mảnh |
| **`1917`** | **Jiren Suppressed** | `22017` | `2117 / 2118 / 2119` | `0` *(Sao đen)* | `+30% SĐ, +34% HP/KI, Giáp +10%` | Đổi Mảnh Jiren (`1957`) |
| **`1918`** | **Jiren Limit Breaker** | `22018` | `2120 / 2121 / 2122` | `0` *(Sao đen)* | `+38% SĐ, +38% HP/KI, +12% CM, Xuyên giáp 10%` | Boss `-961` / Tiến hóa |
| **`1919`** | **Ma Vương Gomah (Thường)** | `22019` | `2123 / 2124 / 2125` | `0` *(Sao đen)* | `+32% SĐ, +35% HP/KI, Kháng hiệu ứng 10%` | Boss `-967..-969` |
| **`1920`** | **Gomah Mắt Thứ 3** | `22020` | `2126 / 2127 / 2128` | **`1` *(Whis / Aura đỏ)*** | `+38% SĐ, +38% HP/KI, +15% CM` | Tiến hóa `1919` |
| **`1921`** | **Giant Gomah** | `22021` | `2129 / 2130 / 2131` | **`2` *(Bóng tối/lửa)*** | `+42% SĐ, +42% HP/KI, +15% HP xung quanh` | Top 1 Boss Gomah / Đổi mốc |
| **`1922`** | **Krillin Tuần Lộc** | `22022` | `2132 / 2133 / 2134` | **`3` *(Noel)*** | `+24% SĐ, +28% HP/KI, +10% TNSM` | Sự kiện Noel |

### B. Bông Tai Porata Cấp 4 (`BT4`) & 3 Bộ `part` Hợp Thể Cấp 4

| Item ID | Tên vật phẩm | Icon ID | Công dụng / Cách ghép |
|---|---|---:|---|
| **`1930`** | **Bông tai Porata cấp 4** | `22030` | Hợp thể mở rộng **4 dòng chỉ số phụ** (mỗi dòng tối đa `+15%`); đổi ngoại hình theo 3 bộ `part` hành tinh bên dưới. |
| **`1931`** | **Mảnh vỡ Bông tai cấp 4** | `22031` | Nguyên liệu nâng `BT3 (1819) → BT4 (1930)` (`999 mảnh + 500M vàng + 20 Thỏi vàng`). |
| **`1932`** | **Khóa Chỉ Số BT4** | `22032` | Khóa 1 dòng chỉ số khi roll lại option phụ BT4. |
| **`part 2135–2137`** | **Hợp thể BT4 — Trái Đất** | — | `head=2135, body=2136, leg=2137` |
| **`part 2138–2140`** | **Hợp thể BT4 — Namếc** | — | `head=2138, body=2139, leg=2140` |
| **`part 2141–2143`** | **Hợp thể BT4 — Xayda** | — | `head=2141, body=2142, leg=2143` |

### C. 15 Món Trang Bị Đại Thiên Sứ (ĐTS) + 5 Mảnh ĐTS

| Nhóm | Item ID | Icon ID | `part` (áo/quần) | Hành tinh / Slot |
|---|---|---|---|---|
| **Áo ĐTS** (3 hành tinh) | **`1935, 1936, 1937`** | `22035–22037` | `2144–2149` (body) | TD / NM / XD — Type `0` |
| **Quần ĐTS** (3 hành tinh) | **`1938, 1939, 1940`** | `22038–22040` | `2150–2155` (leg) | TD / NM / XD — Type `1` |
| **Găng ĐTS** (3 hành tinh) | **`1941, 1942, 1943`** | `22041–22043` | — | TD / NM / XD — Type `2` |
| **Giày ĐTS** (3 hành tinh) | **`1944, 1945, 1946`** | `22044–22046` | — | TD / NM / XD — Type `3` |
| **Rađa ĐTS** (3 hành tinh) | **`1947, 1948, 1949`** | `22047–22049` | — | TD / NM / XD — Type `4` |
| **5 Mảnh ĐTS** | **`1950–1954`** | `22050–22054` | — | Mảnh Áo / Quần / Găng / Giày / Rađa (ghép tại **Đại Thiên Sứ — map `145`**, 99 mảnh + 1 món Thiên Sứ tương ứng + 10 Thỏi vàng) |

> **Set Đại Thiên Sứ (5 món):** `+10% HP/KI/SĐ` cơ bản + `+8%` xuyên giáp Boss Thần Giới / Vũ Trụ 6.

### D. Đá +10, Mảnh Thẻ, & 3 Ô Trang Bị Ma Giới

| Item ID | Tên vật phẩm | Icon ID | Công dụng |
|---|---|---:|---|
| **`1956`** | **Mảnh Goku UI** | `22056` | Gom 99 mảnh ghép thẻ/CT Goku UI Sign (`1915`). |
| **`1957`** | **Mảnh Jiren** | `22057` | Gom 99 mảnh ghép CT Jiren Suppressed (`1917`). |
| **`1960`** | **Đá nâng cấp +10** | `22060` | Bắt buộc dùng (cùng 2 Đá bảo vệ `987`) khi ép `+9 → +10` (mở rộng `NangCapVatPham.java`), gắn với Option `72 == 10` và hiệu ứng 4 tia viền vàng/lục bảo đã xong trên Client. |
| **`1961`** | **Con mắt thứ 3 (Ô mới #1)** | `22061` | Ô trang bị mới Ma Giới — giảm khiên Ma Nhãn Gomah từ `65% → 30%`, `+10% HP/KI/SĐ`. |
| **`1962`** | **Danh hiệu Hộ Vệ Vũ Trụ (Ô mới #2)** | `22062` | Ô trang bị mới Ma Giới — hiển thị vòng danh hiệu cấp `0 → 5` trên đầu nhân vật. |
| **`1963`** | **Thú cưng đệ tử — Mini Gomah (Ô mới #3)** | `22063` | Ô trang bị mới Ma Giới — pet bay theo đệ tử (tận dụng khung `PetFollow` sẵn có trên Client), cộng `+8% SĐ` cho đệ. |
| **`1965–1968`** | **Nguyên liệu Ma Giới** | `22065–22068` | `1965` Mảnh Ma Nhãn, `1966` Đá Kháng Nhiệt, `1967` Ngọc Biển Ma Giới, `1968` Mảnh Phù Điêu. |
| **`1969–1971`** | **Giáp tập luyện cấp 6 & Đạo cụ Noel** | `22069–22071` | `1969` GLT cấp 6 (`+60%` tiềm năng/giảm sức), `1970` Hộp diêm NRO Băng, `1971` Búa NRO Băng. |

### E. `item_option_template` mới (`251–258`)
- `251`: `Set Đại Thiên Sứ (5 món +10% HP/KI/SĐ, +8% Xuyên giáp)`
- `252`: `Kháng nhiệt dung nham +#%`
- `253`: `Tăng +#% dung tích Oxy biển sâu`
- `254`: `Giảm #% hiệu quả Khiên Ma Nhãn`
- `255`: `Hiệu ứng Bóng mờ: #` *(0=Sao đen, 1=Whis, 2=Halloween, 3=Noel)*
- `256`: `+#% Né đòn PvE/Boss`
- `257`: `+#% Xuyên giáp Boss`
- `258`: `Khóa dòng chỉ số BT4`

---

## 6. Kế Hoạch Triển Khai Theo Sprint & Phân Loại Yêu Cầu Client

| Sprint | Nội dung triển khai | Yêu cầu phía Client | Ghi chú phụ thuộc |
|---|---|---|---|
| **Sprint 4A** *(Độ ưu tiên 1)* | **Kiểm toán byte limit + Asset nền + Dọn lỗi tồn đọng:**<br>- Xác minh `readUnsignedByte()` cho `MAP_TEMPLATES` (`184`) & `MOB_TEMPLATES` (`134`).<br>- Vá 12 Boss ĐHVT thiếu map `168` trong DB & icon `20097` của `1851` Broly Nes.<br>- Chạy SQL & icon cho **Đá +10 (`1960`)**, **Cải trang Tết/Halloween/Noel (`1911–1914, 1922`)**, **BT4 (`1930–1932`)**, **15 món + 5 mảnh ĐTS (`1935–1954`)**. | **0 cần build lại code Client** *(tự tải động qua `vsData`/`vsItem`, `NR_part`, `CMD -67`)* | Chỉ cần bộ file PNG `x1..x4` + dòng SQL `part` / `item_template`. |
| **Sprint 4B** | **Cụm 1 (Map `186–187`) + Goku UI (`-960`) + Jiren LB (`-961`) + Nối `Afterimage styleId 1/2/3`:**<br>- Thêm 2 map `186–187`, 3 quái `119–121`, 2 boss `-960/-961`, 2 danh hiệu `20–21`.<br>- Nối packet / trigger truyền `Afterimage styleId` (`1/2/3`) theo cải trang `1913–1922`. | **Chỉ cập nhật `TextData` Xmap** *(nếu chưa làm trigger `styleId`)* — hoặc **1 bản build nhỏ** nếu thêm `Afterimage` trigger + `data_badges` renderer. | Phụ thuộc bộ `tile_map_data` cho `186–187` (có thể clone từ `154`/`145` giai đoạn thử nghiệm). |
| **Sprint 5** | **Cụm 2 — Vũ Trụ 6 (Map `188–193`, NV 43–46):**<br>- 6 map `188–193`, 6 quái `122–127`, 2 boss `Kefla (-962)` & `Hearts (-963)`, 2 danh hiệu `22–23`. | **Chỉ cập nhật `TextData` Xmap** (`LinkMapsXmap`, `AutoLinkMapsWaypoint`, `GroupMapsXmap`) + asset PNG/part; **cần build Client** cho *mũi tên chỉ đường nhấp nháy* & *vòng danh hiệu cấp 0–5*. | Nên đồng bộ cùng bộ UI `data_badges` từ Sprint 4B. |
| **Sprint 6** | **Cụm 3 — Ma Giới (Map `194–200`, NV 51–57):**<br>- 7 map `194–200`, 6 quái `128–133`, 3 `Tamagami (-964..-966)`, `Gomah 3 dạng (-967..-969)`, danh hiệu `24–25`.<br>- 4 minigame: Câu cá (`197`), Ghép phù điêu (`198`), Đoán cốc (`196`), Bưng khoai (`194`). | **Cần build lại Client (Unity & J2ME):** render thu nhỏ `bodyScale = 0.72`, HUD **thanh Oxy** (`map 197`), mở rộng **3 ô trang bị mới** (`1961–1963`), UI 4 minigame + `TextData` Xmap Ma Giới. | Dùng lại khung `P2ExpansionHooks` và `PetFollow` đã chuẩn bị trên `client-unity`. |

### Phân loại nhanh mức độ tác động Client
- **0 cần build lại Client (100% Server + DB + Asset tải động):**
  - Thêm item/icon/part mới qua `vsItem` + `vsData` + `CMD -67` (`Đá +10`, `BT4`, `15 món + 5 mảnh ĐTS`, `CT Tết/Noel/Halloween`, `Goku UI / Jiren / Gomah part`, `GLT cấp 6`).
  - Thêm map mới dùng `tile_id`/`bg_id` có sẵn (nạp động qua `CMD -28 sub 10`).
  - Toàn bộ logic Boss phase/khiên/drop/damage cap/BXH sát thương.
- **Chỉ cần cập nhật `TextData` (không sửa code C#/Java, vẫn cần build lại gói để nhúng `Resources/TextData/*.bytes`):**
  - Bổ sung lộ trình `LinkMapsXmap.bytes`, `AutoLinkMapsWaypoint.bytes`, `GroupMapsXmap.bytes` cho `186–200`.
- **Bắt buộc cập nhật code & build lại Client:**
  - Nếu `MOB_TEMPLATES` (`134`) hoặc `MAP_TEMPLATES` (`184`) gặp lỗi signed `readByte()` trên bất kỳ nền tảng nào.
  - Trigger `Afterimage styleId 1/2/3` theo cải trang/buff & Aura đổi màu theo cấp thẻ Radar.
  - Hệ thống `data_badges` (hiển thị vòng danh hiệu cấp `0 → 5` trên đầu nhân vật).
  - Cụm 3 Ma Giới: `bodyScale = 0.72`, HUD thanh Oxy (`map 197`), 3 ô hành trang mới (`1961–1963`), mũi tên chỉ đường nhấp nháy, UI 4 minigame.
