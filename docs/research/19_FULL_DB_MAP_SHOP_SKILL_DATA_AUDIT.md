# 19. Kiểm Toán Toàn Diện Dữ Liệu DB, Map, Shop, Skill & Kho Tài Nguyên `New/`

> **Nguồn kiểm toán:** `sql/nro_dev_latest.sql` (43 bảng, `1.095.972` B), `data/map/` (`367` file; `tile_map_data/` có `182` file), `New/src/` (`574` file), `New/data/` (`72.714+` file), đối chiếu trực tiếp `src/` (`610` file) và `IconNew/` (`257` PNG số hóa).  
> **Phương pháp:** Parser Python đối chiếu **đúng logic loader Java** (`Manager.java`, `Map.java`, `ShopService.java`, `SkillService.java`, `DataGame.java`) để loại bỏ triệt để báo động giả (false positives).

---

## 0. Tóm Tắt Điều Hành (Critical Snapshot)

| Mức độ | Hạng mục | Số lượng / Mã lỗi | Tác động thực tế |
|---|---|---|---|
| **P0 — CRITICAL** | **Lỗi cú pháp dump SQL (`sql/nro_dev_latest.sql`)** | **2 lỗi** (`item_shop_option` dòng `607`: **11 dòng** chỉ có 3 cột; `posts` dòng chứa post `109`: chuỗi cắt cụt trước post `124`) | Không thể import sạch dump vào MySQL (`ERROR 1136` / `ERROR 1064`). |
| **P0 — CRITICAL** | **Arbitrage vàng vô hạn ĐANG LIVE** | `item_shop.id=515` (`BUNMA_FUTURE`, item `379`) | Mua `5.000.000` vàng → bán lại `25.000.000` vàng (**`+20.000.000`/click, ROI +400%**). |
| **P0 — CRITICAL** | **Lỗi trừ tiền `ShopService.java`** | Dòng `519` (`player.inventory.gem < ruby`), dòng `980` (`case 77` không trừ `gem`), dòng `486` (`SANTA_HEAD` không check item thuộc shop) | Bypass kiểm tra hồng ngọc, mua bằng ngọc miễn phí ở `subIemByItemShop`, đổi `player.head` tùy ý bằng packet giả mạo. |
| **P1 — HIGH** | **Arbitrage vàng TIỀM ẨN (orphan `tab_id=26`)** | **5 dòng** (`is_id=570, 571, 573, 574` + `537` ở `tab_id=24`) | Đang ngủ đông (không thuộc `tab_shop`), nhưng hễ nối lại tab sẽ mở lỗ hổng **`+42,5M` → `+125M` vàng/click**. |
| **P1 — HIGH** | **Thiếu 6 thư mục tài nguyên gốc trong `data/`** | `effect`, `icon`, `img_by_name`, `item_bg_temp`, `mob`, `res` (**72.714 file / ~587,2 MB** chỉ có ở `New/data/`) | `DataGame.java` đọc thẳng từ `data/<dir>/x<zoom>/`; workspace gốc đang thiếu toàn bộ. |
| **P1 — HIGH** | **Map thiếu file `tile_map_data/`** | **8 map** (`78, 95, 101, 116, 121, 125, 130, 134`) | `Map.readTileMap()` nuốt `IOException` → map `tileMap=null` / vô hình. |
| **P1 — HIGH** | **Skill `max_point=9` nhưng JSON có 10 cấp** | **3 skill** (`24, 25, 26`) + **2 `mana_use_type` bất thường** + trùng sub-skill ID `121..127` | Nguy cơ lệch UI/server ở cấp 10; `Khiên năng lượng (19)` lặp 3 lần cùng sub-skill ID. |
| **P2 — MEDIUM** | **Kho tài nguyên & code dư trong `New/`** | **144** file `img_by_name/x4` chưa đăng ký DB (124 `aura_*`, 19 `Skills_*`, 1 `hat_*`), **16** `item_bg_temp/x4` dư, **1** feature-flag guard trong `New/src` | Sẵn sàng tái sử dụng ngay không cần vẽ mới. |

### Thống kê tổng quan các bảng cốt lõi (`nro_dev_latest.sql`)

- `map_template`: **175** | `mob_template`: **119** (`0..118`) | `npc_template`: **93** | `tile_set_info`: **42** tileset (`tile_id` hợp lệ 100%).
- `shop`: **32** (`type_shop`: `{0: 21, 1: 1, 3: 10}`) | `tab_shop`: **58** | `item_shop`: **838** (`type_sell`: `{0: 263, 1: 575}`) | `item_shop_option`: **1.431** | `item_template`: **2.000** | `item_option_template`: **256**.
- `skill_template`: **27** (Trái Đất `9`, Namek `9`, Xayda `9`). Toàn bộ 25 hằng số trong `src/skill/Skill.java` đều có mặt trong DB và được tham chiếu trong `src/`.

---

## 1. Kiểm Toán Toàn Bộ 175 Map (`map_template` + `data/map/tile_map_data/`)

> **Lưu ý chống báo động giả:** Khi đối chiếu theo đúng chuẩn parse của `Manager.java` (dòng `840–890`), kết quả cho thấy **0 lỗi JSON**, **0 `mob`/`npc`/`waypoint` ngoài biên (`OOB`)**, **0 `wp_bounds_inverted`**, **0 `wp_self`**, **0 `wp_missing_target`**, **0 `wp_dest_oob`**, **0 `wp_dest_not_on_top` (rơi xuống vực không có sàn)**, **0 `wp_dest_inside_solid`**, **0 `zones`/`max_player` ≤ 0**, **0 `mob_hp ≤ 0`**, **0 `invalid_mob_temp`/`invalid_npc_temp`**, **0 `corrupt_tile_file`**.

### 1.1. Thiếu & thừa file `data/map/tile_map_data/`

- **8 map có trong `map_template` nhưng THIẾU file `tile_map_data/`:**

| Map ID | Tên | `type` | `planet_id` | `tile_id` | `zones` | Ghi chú |
|---:|---|---:|---:|---:|---:|---|
| `78` | Lãnh địa Fize | 0 | 0 | 1 | 10 | Có 3 waypoint đi ra (`1`, `21`, `42`) bất đối xứng; `DuongTangEventNpc.java:16` có nhắc map `78`. |
| `116` | Thánh địa Kaio | 1 | 0 | 10 | 10 | Trùng tên với map `50` (map `50` có tile file). |
| `95, 101, 121, 125, 130, 134` | Tên placeholder (`95`, `101`, …) | 1 | 1 | 1 | 10 | Rỗng (0 mob, 0 NPC, 0 waypoint). `Bot.java:70` có `95 + random.nextInt(5)` → **Bot có thể dính map `95` vô tile!** |

- **15 file thừa trong `data/map/tile_map_data/` KHÔNG có dòng tương ứng trong `map_template`:**  
  `[167, 169, 170, 171, 172, 173, 174, 175, 176, 177, 178, 179, 180, 181, 182]`  
  *(Xác minh `Zone.java:787` còn kiểm tra `mapId == 170` — tàn dư map cũ đã xóa khỏi DB hoặc chưa khai báo lại.)*

### 1.2. Tên map trùng lặp (`10` nhóm tên / `23` map)

| Tên map | Danh sách Map ID (`type`, `planet`) |
|---|---|
| `Đại hội võ thuật` | `52(0,2)`, `113(0,2)`, `129(0,2)`, `168(0,2)` |
| `Con đường rắn độc` | `141(6,0)`, `142(6,0)`, `143(6,0)` |
| `Ngũ Hành Sơn` | `122(1,2)`, `123(0,2)`, `124(0,2)` |
| `Trạm tàu vũ trụ` | `24(0,0)`, `25(0,1)`, `26(0,2)` |
| `Cổng phi thuyền` | `114(0,2)`, `127(9,2)` |
| `Rừng đá` | `36(0,2)`, `77(0,2)` |
| `Thành phố Santa` | `126(0,2)`, `149(7,2)` |
| `Thánh địa Kaio` | `50(1,0)`, `116(1,0)` |
| `Vách núi Aru` | `39(1,0)`, `42(0,0)` |
| `Vách núi Moori` | `40(1,1)`, `43(0,1)` |

### 1.3. Map rỗng & Map cô lập (không có waypoint vào/ra)

- **19 map rỗng (0 mob, 0 NPC):**
  - *Map sự kiện/phó bản/nhà/võ đài bình thường:* `39, 40, 41` (vách núi đầu game), `49` (Phòng tập thời gian), `51` (Đấu trường), `54` (Tầng 3), `103` (Võ đài Xên), `104` (Sân sau siêu thị), `111` (Đông Nam Karin), `128` (Bụng Mabư), `132` (Yardart 2), `144` (Hoang mạc), `168` (Đại hội võ thuật).
  - *Map rác placeholder (kèm thiếu file tile):* `95, 101, 121, 125, 130, 134`.
- **33 map có NPC nhưng 0 mob** (làng/tháp/đại hội/căn cứ).
- **37 map không có waypoint vào hoặc ra** (đa số đi bằng NPC/tàu/chức năng: `48, 50, 85–91` Ngọc Rồng Sao Đen, `112–115, 117–120` Mabư 12h, `126–129, 145, 146, 153, 155, 164–166, 168`, và 7 map thiếu tile `95, 101, 116, 121, 125, 130, 134`).

### 1.4. Lỗi Waypoint bất đối xứng (`15` cạnh) & Độ chính xác `goX`/`goY`

- **15 waypoint một chiều (có `src → dst`, không có `dst → src`):**

| Nguồn → Đích | Waypoint | `goX, goY` | Đánh giá |
|---|---|---|---|
| `39 → 21`, `40 → 22`, `41 → 23` | Nhà Gôhan/Moori/Broly | `(60, 336)` | Đường rời map tân thủ (có chủ đích). |
| `46 → 45`, `47 → 46`, `49 → 45` | Thần điện / Tháp Karin | `(308,550)`, `(396,550)`, `(276,408)` | Về bằng NPC / khinh công — **nhưng `46→45` và `47→46` rơi vào `stacked_top` (`-22px` so với mặt trên tile)**. |
| `53 → 27` | Rừng Bamboo | `(1500, 336)` | Cổng rời Doanh trại (có chủ đích). |
| `78 → 1`, `78 → 21`, `78 → 42` | Đồi hoa cúc / Nhà Gôhan / Vách núi Aru | `(60,384)`, `(489,336)`, `(1380,432)` | Map `78` thiếu file tile; cần quyết định giữ hay gỡ. |
| **`144 → 143`** | Con đường rắn độc | **`(1139, 0)`** | **`goY = 0` — cách mặt đất `T_TOP` tới `336px`!** |
| `183 → 184`, `184 → 185` | Thành cổ 2 / Đấu trường thành cổ | `(95,624)`, `(921,672)` | Một chiều trong phó bản Giải cứu Mị Nương (có chủ đích). |
| `193 → 154`, `195 → 154` | Hành tinh Bill | `(600, 312)` | Cổng thoát map endgame về Bill (có chủ đích). |

- **Waypoint có `goY` lơ lửng > 72px trên mặt `T_TOP` (3 lỗi thật):**
  1. `69 (Vực cấm) → 70 (Núi Appule)`: `go=(60, 596)` — cách `T_TOP` bên dưới **`100px`**.
  2. `144 (Hoang mạc) → 143 (Con đường rắn độc)`: `go=(1139, 0)` — cách `T_TOP` **`336px`**.
  3. `149 (Thành phố Santa) → 147 (Sa mạc)`: `go=(84, 400)` — cách `T_TOP` **`392px`**.
- **2 waypoint rơi vào giữa 2 tile `T_TOP` chồng nhau (`stacked_top`):** `46 → 45 (308,550)` và `47 → 46 (396,550)` (`-22px`).
- *(Ghi chú chống báo động giả: `33` trường hợp `lands_in_wp_box` như `0↔21`, `2↔24`, `5↔29`... là cơ chế cửa thường của NRO — người chơi chỉ bị kích hoạt chuyển map khi bấm di chuyển/nhấn vào cổng, không phải bug tự lặp vô hạn.)*

### 1.5. NPC không đứng trên mặt `T_TOP` (`3` vị trí)

| Map ID | Tên map | NPC ID | Tên NPC | Tọa độ `(x, y)` | `tile_here` / `tile_below` |
|---:|---|---:|---|---|---|
| `1` | Đồi hoa cúc | `6` | Khu vực | `(468, 312)` | `0 / 0` (lơ lửng) |
| `122` | Ngũ Hành Sơn | `6` | Khu vực | `(517, 233)` | `0 / 0` (lơ lửng) |
| `123` | Ngũ Hành Sơn | `6` | Khu vực | `(468, 312)` | `0 / 0` (lơ lửng) |

### 1.6. Mật độ quái, chênh lệch HP & tiến trình cấp độ

- **Mật độ quái thấp nhất:** `42, 43, 44` (3 vách núi mộc nhân: `1` quái / `1440px` = `0.69/1000px`, HP `2.000.000.000` lv `1`), `89` (Hành tinh Rudeeze: `2` quái, `1.19/1000px`), `5` (Đảo Kamê: `3` quái, `1.74/1000px`), `13` (Đảo Guru: `3` quái, `1.74/1000px`), `20` (Vách núi đen: `3` quái, `1.79/1000px`).
- **Mật độ quái cao nhất:** `152` (Vùng đất băng giá: `30` quái, **`18.38/1000px`**), `62` (Trại độc nhãn 3: `24` quái, `14.29/1000px`), `63` (Trại lính Fide: `16` quái, `13.33/1000px`), `160` (Khu hang động: `18` quái, `12.50/1000px`), `108` (Dòng sông băng: `9` quái / `720px`, `12.50/1000px`).
- **79 bản ghi HP quái trong `map_template.mobs` lệch >20x hoặc <0.2x so với `mob_template.hp`:**

| Map ID | Tên map | Mob ID (Tên) | `lv` | HP trong map | `mob_template.hp` | Tỉ lệ |
|---:|---|---|---:|---:|---:|---:|
| `195` | Địa Ngục Dung Nham | `105` (Frostbite) | 1 | `38.000.000` | `500` | **76.000x** |
| `195` | Địa Ngục Dung Nham | `106` (Snowy Tangerine) | 1 | `36.000.000` | `550` | **65.455x** |
| `146` | Tây Karin | `6` (Quỷ đất mẹ) | 3 | `600.730` | `500` | **1.201x** |
| `147, 151, 152` | Sa mạc / Bóng tối / Băng giá | `76` (Cỗ máy hủy diệt) | 10 | `84.800–95.281` | `80.000.000` | **0.001x** |
| `156` | Tây thánh địa | `39` (Nappa) | 20 | `7.250.000` | `40.000` | **181x** |
| `183` | Thành cổ 1 | `15` (Heo Xayda mẹ) | 21 | `400.000–500.000` | `3.000` | **133–167x** |
| `157` | Đông thánh Địa | `40` (Soldier) / `43` (Thằn lằn xanh) | 21 | `7.000.000` / `10.150.000` | `50.000` / `80.000` | **127–140x** |
| `143` | Con đường rắn độc | `49` (Dơi da xanh) / `50` (Quỷ chim) | 11–12 | `1.000` | `140.000` / `180.000` | **0.006x** |

- **Bất thường tiến trình `lv` / `avgHP`:**
  - `6` (Đông Karin), `10` (Thung lũng Namếc), `19` (TP Vegeta) đặt ngay gần đầu game nhưng quái **`lv=8`, HP `14.000`**, trong khi map kề `27–28, 31–32, 35–36` chỉ `lv=5–6`, HP `1.300`.
  - `106` (Rừng tuyết) có `avgHP = 650.000`, bị **hụt một nửa** so với map đứng trước `105` (Cánh đồng tuyết: `1.350.000`) và map đứng sau `107` (Núi tuyết: `1.400.000`).
  - `155` (Hành tinh ngục tù, `avgHP 2,42M`), `193` (`29,3M`), `195` (`39,0M`), `196` (`45,3M`), `197` (`30,0M`), `200` (`38,3M`) đều để **`lv = 1`** — khiến hiển thị/công thức dựa trên `mob.level` bị lệch.
  - `126` (Thành phố Santa) chứa dải `lv=[0..12]` (`avgHP 5,87M`) — có quái `lv=0`.
  - `164` (`Map riêng tư`) sao chép nguyên bản quái map `3` (Rừng nấm: `8` quái, `lv 2..4`, `avgHP 438`).

---

## 2. Kiểm Toán `shop`, `tab_shop`, `item_shop`, `item_shop_option` & `item_template`

### 2.1. Lỗi cú pháp & toàn vẹn tham chiếu SQL (P0!)

1. **`item_shop_option` (`sql/nro_dev_latest.sql`, dòng `607`) — 11 dòng thiếu cột `id`:**  
   Ngay sau tuple `(1741,997,93,30)` là 11 tuple **chỉ có 3 cột `(item_shop_id, option_id, param)`**:
   - `item_shop_id=1008`: opt `50(10), 77(10), 103(10)`
   - `item_shop_id=1009`: opt `50(12), 77(12), 103(12), 94(4)`
   - `item_shop_id=1010`: opt `50(10), 77(10), 103(10), 108(5)`
   - **Fix:** Gán ID tuần tự `1742..1752` (hoặc liệt kê tên cột).
2. **`posts` (`sql/nro_dev_latest.sql`, post `109`) — chuỗi `noidung` cắt cụt:**  
   Kết thúc bằng `*(yêu cầu đệ đã có chiêu 3,(124,'[CẬP NHẬT SPRINT 5]...` — thiếu dấu nháy đóng và các cột cuối của post `109`.
3. **26 dòng `item_shop` mồ côi (`tab_id` không tồn tại trong `tab_shop`):**
   - `tab_id=24`: **21 dòng** (`id=537..545, 555..566` — Áo Thần Xayda, CT Tanjiro/Zenitsu/Nezuko/Inosuke/Chaien, Nến, vật phẩm sự kiện `icon_spec=9`).
   - `tab_id=26`: **5 dòng** (`id=570..574` — Áo/Quần/Giầy/Nhẫn Thần Linh giá `100` vàng, Găng Hủy Diệt).
4. **1 shop rỗng hoàn toàn & 11 tab rỗng (`0` item):**
   - Shop rỗng: **`id=19` (`CHUBEDAN`, `npc_id=103`, `type_shop=3`)** — không có tab nào.
   - 11 tab rỗng:
     - `tab_id=29` (`SANTA_RUONG` / `Cửa <> Hàng`)
     - `tab_id=31` (`BUNMA_LINHTHU` / `Cửa hàng`)
     - `tab_id=32` (`KARIN` / `Cửa hàng`)
     - `tab_id=35, 36` (`SANTA_HSD` / `Ngọc`, `Vàng`)
     - `tab_id=38, 40` (`BULMA_EVENT` / `Điểm<>Sự Kiện`, `Vật Phẩm<>Đeo Lưng`)
     - `tab_id=39` (`OSIN` / `Cửa<>hàng`)
     - `tab_id=41, 42, 43` (`QUY_LAO` / `Sách<>Võ`, `Sách<>Chưởng`, `Sách<>Đặc biệt`)
   - *Không có shop nào trỏ sai `npc_id` (`bad_shop_npc = 0`), không có `temp_id` thiếu trong `item_template`, không có `option_id` thiếu trong `item_option_template`, không có `item_shop_option` mồ côi.*

### 2.2. Định giá, Arbitrage Vàng Vô Hạn & Bug Code `ShopService.java`

Công thức bán lại thực tế tại `src/shop/ShopService.java` dòng `1094–1102`:
- `temp_id == 457` (Thỏi vàng): `cost = item_template.gold` (`500.000.000`, `quantity = 1`).
- Item khác: `cost = Math.max(1, item_template.gold / 4) * quantity`.

| Trạng thái | `item_shop.id` | Shop / Tab | Item | Giá mua (`type_sell=0`) | `tpl.gold` | Giá bán lại | Lãi / click (ROI) |
|---|---:|---|---|---:|---:|---:|---|
| **LIVE** | **`515`** | `BUNMA_FUTURE` / `Cửa<>Hàng` (tab `20`) | `379` — Máy dò Capsule kì bí | **`5.000.000`** | `100.000.000` | **`25.000.000`** | **`+20.000.000` (+400%)** |
| **ORPHAN (ngủ đông)** | `574` | `tab_id=26` (không tồn tại) | `561` — Nhẫn Thần Linh | `100` | `500.000.000` | `125.000.000` | `+124.999.900` |
| **ORPHAN (ngủ đông)** | `571` | `tab_id=26` | `556` — Quần Thần Linh | `100` | `250.000.000` | `62.500.000` | `+62.499.900` |
| **ORPHAN (ngủ đông)** | `570` | `tab_id=26` | `555` — Áo Thần Linh | `100` | `200.000.000` | `50.000.000` | `+49.999.900` |
| **ORPHAN (ngủ đông)** | `537` | `tab_id=24` | `559` — Áo Thần Xayda | `555` | `200.000.000` | `50.000.000` | `+49.999.445` |
| **ORPHAN (ngủ đông)** | `573` | `tab_id=26` | `563` — Giầy Thần Linh | `100` | `170.000.000` | `42.500.000` | `+42.499.900` |

- **Xác minh chống báo động giả — `SANTA_HEAD` (`tab_id=13`, `is_id=371..379`, items `412..420` `Avatar`, `cost=0`):**  
  `ShopService.java:486–492` **KHÔNG thêm item vào hành trang** mà gán thẳng `player.head = (short) itS.template.head` → **KHÔNG gây arbitrage vàng**. Tuy nhiên có **2 rủi ro**: (a) toàn bộ 9 item `cost=0` là miễn phí; (b) nhánh `SANTA_HEAD` **không kiểm tra `tempId` có thuộc shop mở hay không**, cho phép packet giả mạo đổi `player.head` sang bất kỳ item nào có `head`.
- **8 dòng `cost=0` bị tắt bán (`is_sell=0`):** `is_id=584..591` (`SANTA_HEAD`, items `682..687, 689, 690`). Tổng cộng **`17` dòng `cost <= 0`** (không có giá âm) và **`17` dòng `is_sell=0`** (`9` ở `URON` tab `19`, `8` ở `SANTA_HEAD` tab `13`).
- **3 bug code nghiêm trọng phát hiện cùng lúc trong `src/shop/ShopService.java`:**
  1. Dòng `519` (`subMoneyByItemShop`): `else if (player.inventory.gem < ruby)` — kiểm tra **nhầm `gem` thay vì `ruby`**.
  2. Dòng `980–986` (`subIemByItemShop`, `case 77` Ngọc): kiểm tra `pl.inventory.gem >= buySpec` rồi trả `isBuy = true` nhưng **QUÊN `pl.inventory.gem -= buySpec;`**.
  3. Dòng `1094–1102` (`sellItem`): `int cost` có thể tràn số nếu `cost * quantity > Integer.MAX_VALUE` với item stack được có `gold` lớn.

### 2.3. Trùng lặp item trong cùng tab, lệch `gold`/`gem`, thiếu option & `icon_spec`

- **5 item trùng lặp trong cùng `tab_id=19` (`URON` / `Phụ kiện`):**  
  Mỗi cặp gồm 1 bản cũ `is_sell=0` (`0` option) + 1 bản mới `is_sell=1` (`1` option). **Đặc biệt `Chiến thuyền Tennis (453)` lệch giá gấp 10 lần** giữa 2 dòng (`500` vs `50` ngọc)!

| Item ID (Tên) | Bản cũ (`is_sell=0`, `0` opt) | Bản mới (`is_sell=1`, `1` opt) |
|---|---|---|
| `347` (Phi Long) | `is_id=508`, `50` ngọc | `is_id=733`, `50` ngọc |
| `532` (Quỷ Chim) | `is_id=509`, `1.000` ngọc | `is_id=737`, `1.000` ngọc |
| `350` (Phi Long VIP) | `is_id=511`, `500` ngọc | `is_id=736`, `500` ngọc |
| `453` (Chiến thuyền Tennis) | `is_id=513`, **`500`** ngọc | `is_id=748`, **`50`** ngọc |
| `454` (Bông tai Porata) | `is_id=514`, `1.000` ngọc | `is_id=749`, `1.000` ngọc |

- **4 lệch đơn vị `gold` vs `gem` giữa `item_shop` và `item_template`:**
  - `is_id=635, 636, 637` (`BUNMA`, `DENDE`, `APPULE`): item `361` (`Gói 10 Rađa dò ngọc`) — shop bán **`5.000.000` vàng** (`type_sell=0`), nhưng `item_template` ghi `gold=0, gem=5`.
  - `is_id=650` (`BULMA_TL`): item `379` (`Máy dò Capsule kì bí`) — shop bán **`100` ngọc** (`type_sell=1`), trong khi `item_template` ghi `gold=100.000.000, gem=0` và `BUNMA_FUTURE` bán `5.000.000` vàng!
- **52 trang bị trong shop không có `item_shop_option`:** `SANTA_HEAD` (17, `type=5`), `URON` (7, `type=23/24` — các bản cũ `is_sell=0`), `QDDN` (10, `type=5/11/23`), orphan `tab_id=24/26` (18, `type=0/5/11`).
- **210 dòng `item_shop_option` có `param=0`:** đa số là option cờ không cần số (`30`: Không giao dịch `39`, `66`: Chưa có `30`, `154`: Không bán lại `24`, `106`: Không lạnh `8`, `38`: Hợp thể `8`, `73`: tên rỗng `8`…); **nhưng cần rà lại `opt 9` (`Hiệu lực trong # phút`: `26` dòng có `param=0`) và `opt 220` (`Hoàn thành #%`: `11` dòng).**
- **104 bất thường `icon_spec` trên shop đặc biệt (`type_shop=3` hoặc `icon_spec > 0`):**
  - `icon_spec=0` trong `type_shop=3`: `BULMA_EVENT` (**9** dòng), `QDDN` (**6** dòng).
  - `icon_spec` không khớp `icon_id` của bất kỳ `item_template` nào: `URON` (**50** dòng), orphan (**17** dòng, `icon_spec=9`), `QDDN` (**12** dòng), `SHOP_DOI_DIEM` (**10** dòng).

### 2.4. Bất thường trong `item_template` (`2.000` dòng)

- **`457` (`Thỏi vàng`) & bản trùng `1535`:**
  - `457`: `TYPE=27`, `is_up_to_up=1`, `gold=500.000.000`, `gem=0`.
  - **`1535`**: cũng tên **`Thỏi vàng`**, `TYPE=27`, **`is_up_to_up=0`**, **`gold=0`**, `gem=0`, dùng chung `icon_id=4028`! (Cần xác nhận có phải item sự kiện riêng không; nếu không nên đổi tên/loại bỏ để tránh nhầm.)
- **9 vật phẩm có `item_template.gold >= 500.000.000`:** `612, 613, 614` (`Cải trang Arale/Gatchan/Obotchaman`: **`2.000.000.000`** mỗi cái → bán lại `500.000.000`), `536` (`Giáp tập luyện cấp 3`: **`1.000.000.000`**), `457` (`500M`), `561, 562, 564, 566` (`Nhẫn/Găng Thần Linh`: `500M`).
- **Bất thường cờ xếp chồng (`is_up_to_up`) — 334 dòng:**
  - **7 trang bị bị bật `is_up_to_up=1` (lỗi nghiêm trọng nếu vào túi!):** `1741–1746` (`CT Cađíc`, `SSJ`, `SSJ2`, `SSJ2 M`, `SSJ3`, `SSJ Blue`, `type=5`) và `1749` (`Thú cưỡi Cây thông`, `type=23`).
  - **327 vật phẩm tiêu hao/nguyên liệu để `is_up_to_up=0`:** `type=27` (`285` dòng — gồm cả pet & cá/sự kiện), `type=29` (`38` dòng), `type=31` (`3` dòng), `type=6` (`1` dòng). *(Lưu ý: NRO dùng `type=27` cho cả Pet, Hộp quà, Thỏi vàng nên phần Pet để `0` là đúng; riêng các nguyên liệu stackable cần rà riêng.)*
- **115 slot `item_template` rỗng tên + `icon_id=0`:** nằm trong dải `1826..1999` (`type=75`), song song với `59` item đã định nghĩa trong cùng dải (`1826..1999` có `115` trống + `59` có tên).
- **17 item có `icon_id > 0` nhưng thiếu ảnh PNG ở CẢ `New/data/icon/x4/` lẫn `IconNew/`:**  
  `673 (abcd, 15313)`, `1752–1754 (Đai lưng, 14523–14525)`, `1841–1850 (Cải trang Gốc, 20444–21524)`, `1876 & 1883 (CT Gogeta Super/Xeno SSJ3, 29319)`, `1895 (Túi Ngọc Rồng Băng, 29320)`.

---

## 3. Kiểm Toán `skill_template` (3 Hành Tinh, 27 Chiêu)

> **Cấu trúc DB:** Không có bảng `nclass` riêng; 3 hành tinh nằm trực tiếp trong `skill_template.nclass_id` (`0`=Trái Đất, `1`=Namek, `2`=Xayda, mỗi hệ **9 slot `0..8`**). **0** hằng số chết trong `src/skill/Skill.java` (mọi chiêu `0..14, 17..26` đều có mặt trong DB và được gọi trong `src/`).

### 3.1. Ma trận so sánh toàn bộ 27 chiêu (Cấp 1 → Cấp cuối)

| Slot | Trái Đất (`nclass_id=0`) | Namek (`nclass_id=1`) | Xayda (`nclass_id=2`) |
|---:|---|---|---|
| **0** | `0` Đấm Dragon — CD `500ms`, MP `1→70`, DMG `100→160`, `dx 32→44` | `2` Đấm Demon — CD **`400ms`**, MP `1→70`, DMG **`95→155`**, `dx 24→36` | `4` Đấm Galick — CD `500ms`, MP `1→70`, DMG **`110→170`**, `dx 36→42` |
| **1** | `1` Kamejoko — CD **`2000→5000ms`**, MP `30→1280`, DMG **`150→450`** | `3` Masenko — CD **`800→700ms`**, MP `8→512`, DMG **`100→160`** | `5` Antomic — CD **`1000→2200ms`**, MP `18→1026`, DMG **`110→290`** |
| **2** | `6` TDHS (`%MP`) — CD `60→30s`, MP `45→15%`, DMG `3000→9000` | `7` Trị thương (`%MP`) — CD **`30→44s`**, MP `40→10%`, DMG `50→80` | `8` TTNL (`%MP`) — CD `55→25s`, MP `0%`, DMG `4→10` |
| **3** | `9` Kaioken (abs) — CD `500ms`, MP `9k→27k`, DMG `160→220` | `11` Makankosappo (`type=2` full KI) — CD `360→300s`, `dx=20000`, DMG `70→130` | `13` Biến hình (`%MP`) — CD **`300→360s`**, MP `10%`, DMG `100` |
| **4** | `10` QCKK (`%MP`) — CD `360→300s`, MP `50→80%`, DMG `500→1100` | `12` Đẻ trứng (`%MP`) — CD **`360→540s`**, MP `20→80%`, DMG `50→80` | `14` Tự phát nổ (`%MP`) — CD `120s`, MP `50%`, DMG `100→130`, `dx 200→900` |
| **5** | `20` DCTT (abs) — CD `20→14s`, MP `5k→30k`, DMG `1000→4000`, `dx=5000` | `17` Liên hoàn (abs) — CD **`350→330ms`**, MP `100→700`, DMG `160→190` | `21` Huýt sáo (**`mpType=0`!**) — CD `210→180s`, MP **`50→20`**, DMG `40→100` |
| **6** | `22` Thôi miên (abs) — CD **`30→42s`**, MP `10k`, DMG `5→11` | `18` Biến Sôcôla (`%MP`) — CD `30→24s`, MP `22→10%`, DMG `15→27` | `23` Trói (abs) — CD **`15→45s`**, MP `5k→32k`, DMG `5→35` |
| **7** | `19` Khiên NL (`%MP`) — CD **`75→105s`**, MP `51→33%`, DMG `15→45` | `19` Khiên NL *(bản trùng #2)* | `19` Khiên NL *(bản trùng #3)* |
| **8** | `24` Super Kame (`%MP`) — **`max=9` (10 lv)**, CD `170→80s`, MP `80→35%`, DMG `550→1000`, `dx 190→350`, **`dy 25→70`** | `26` Ma phong ba (`%MP`) — **`max=9` (10 lv)**, CD `170→80s`, MP `80→35%`, DMG `550→1000`, `dx=dy 83→188` | `25` Cađíc LHC (`%MP`) — **`max=9` (10 lv)**, CD `170→80s`, MP `80→35%`, DMG `550→1000`, `dx=dy 120→210` |

### 3.2. Danh sách bất thường kỹ năng đã xác minh

1. **Lệch `max_point` so với số cấp thực tế trong JSON (`3` chiêu cuối):**  
   `Super Kamejoko (24)`, `Cađíc liên hoàn chưởng (25)`, `Ma phong ba (26)` đều khai báo **`max_point = 9`** nhưng JSON `skills` chứa đủ **10 cấp `[1..10]`** — cần chốt `max_point = 10` hoặc cắt cấp 10.
2. **Chiêu `15, 16` bị nhảy cóc ID** (không tồn tại trong `skill_template` lẫn `Skill.java`).
3. **Chiêu `19` (`Khiên năng lượng`) trùng ID template ở cả 3 hệ** và dùng chung đúng **7 sub-skill ID `121..127`** (tổng cộng 21 dòng sub-skill trùng ID).
4. **Chiêu `21` (`Huýt sáo`, Xayda) đặt `mana_use_type = 0` (tuyệt đối) thay vì `1` (`% MP`):**  
   `mana_use` **giảm từ `50 → 20`**, giống hệt kiểu `% MP` của `Thái Dương Hạ San (45→15%)`, `Khiên (51→33%)`, `Biến Sôcôla (22→10%)`! Ở `mana_use_type=0`, Xayda thực tế gần như **tốn 20–50 MP (0,01% cây KI)** để buff HP toàn đội! *(Cần xác nhận chủ đích hay bug nhập liệu `mana_use_type`.)*
5. **Điểm gãy cooldown ở `Liên hoàn (17)` Namek:** `lv5 = 330ms` → **`lv6 = 335ms`** (tăng ngược `+5ms`, khả năng typo khi nhập liệu).
6. **Cân bằng DPS / CD bất đối xứng giữa 3 hành tinh:**
   - **Slot 1:** `Masenko (Namek)` hồi cực nhanh (`0.8→0.7s`, dmg `100→160`, MP `512`) so với `Kamejoko (Trái Đất)` (`2→5s`, dmg `150→450`, MP `1280`) và `Antomic (Xayda)` (`1→2.2s`, dmg `110→290`, MP `1026`).
   - **Slot 8 (Tuyệt kỹ):** cả 3 đều yêu cầu `60 tỷ SM` cố định từ cấp 1 đến cấp 10, nhưng hitbox **`dy` của `Super Kamejoko (25→70)` hẹp hơn hẳn** `Ma phong ba (83→188)` và `Cađíc LHC (120→210)` dù `dx` dài hơn (`190→350`).
   - **Cooldow tăng theo cấp** ở `Kamejoko`, `Antomic`, `Khiên NL`, `Thôi miên`, `Trị thương`, `Đẻ trứng`, `Biến hình`, `Trói` (các chiêu buff/khống chế tăng CD để bù thời lượng hiệu lực; riêng `Kamejoko`/`Antomic` là trade-off sát thương/CD cổ điển của NRO).
   - **Ghi chú `Huýt sáo` (`SkillService.java:683–688`):** đồng minh hệ Namek cùng cờ lại bị **trừ 10% `hpMax`** khi Xayda húyt sáo (cơ chế lore đặc thù, cần lưu ý trong tài liệu cân bằng).

---

## 4. Diff `New/` vs Root `src/` & `data/` (Kho Báu Chưa Port)

### 4.1. `New/src/` (`574` file) vs Root `src/` (`610` file)

- **File Java chỉ có ở `New/src/`:** **`0` file**. Root `src/` mới hơn và đã mở rộng **+36 file mới** (`21` boss: `SSJBroly`, `BossJanemba`, `DarkKingFu`, `FuNgucTu`, `ChiChiTuanLoc`, `GokuSanta`, `ThoDaiCa`, `BrolySuperBoss`, `GogetaUIEgoBoss`, `UltimateHearts`, `VegitoUltraEgoBoss`, `ChuaTeThanhCo`, `TuongGiuThanh`, 4 `Heeter*`, `BlackFide`, `CellMax`, `Gamma1/2`; `3` combine `DaiThienSu`/`BongTai4`; `GiaiCuuMiNuong` + `Service`; `BossEndgameLogDAO`; `AntiDdosGuard`; `NpcCoordOverrideManager`; `7` NPC sự kiện).
- **Chỉ có `2` file trong `New/src/` lớn hơn root `src/` và `2` file khác hash cùng kích thước:**

| File | Diff thực tế (`root` vs `New`) | Khuyến nghị |
|---|---|---|
| `matches/dai_hoi_vo_thuat/WorldMartialArtsTournamentService.java` (`+67 B` ở `New`) | **`New/` CÓ guard** `if (!event.EventManager.MARTIAL_ARTS_TOURNAMENT)` trong `getTournament()` và `sayText()`; **`root/` THIẾU guard này**. | **Đáng port** nếu muốn tắt/mở ĐHVT qua `EventManager`. |
| `models/ShenronEvent.java` (`+12 B` ở `New`) | `New/` ép kiểu `(int) player.nPoint.hpMax/mpMax`; `root/` bỏ ép kiểu (tốt hơn, tránh tràn `int`). | **Giữ `root/`**. |
| `combine/ChuyenHoaTrangBi_Ngoc.java` & `_Vang.java` (khác hash, bằng size) | `New/` lặp điều kiện `(id >= 136 && id <= 144)` 2 lần; `root/` đã sửa thành `(id >= 251 && id <= 254)`. | **Giữ `root/`**. |

### 4.2. `New/data/` vs Root `data/` — **6 Thư Mục Tài Nguyên (~587,2 MB) Chưa Có Ở Root!**

`DataGame.java` (dòng `49, 87, 148, 343, 387, 424, 474, 535, 569`) **đọc trực tiếp từ `data/<folder>/x<zoom>/`**, nhưng root `d:\Game\SRCGAME\data\` hiện chỉ có `effdata`, `map`, `update_data`:

| Thư mục trong `New/data/` | Số file | Dung lượng | Chênh lệch so với DB hiện hành |
|---|---:|---:|---|
| `icon/` (`x1: 15.153`, `x2: 16.390`, `x3: 16.390`, `x4: 16.510`, max ID `31862`) | `64.443` | `278,2 MB` | Phủ gần hết `item_template`/`part`; **`2.274` icon** không được `item_template`/`part` tham chiếu (một phần là skill/avatar/flag, phần dư là kho icon sẵn dùng). Thiếu `32` icon `item_template` (nhưng `IconNew/` bù được `15`, còn **`17` icon** thiếu hoàn toàn). |
| `img_by_name/` (`x1..x4`, `x4` có `287` file) | `1.154` | `147,0 MB` | DB chỉ đăng ký `146` tên → **`144` tài nguyên CHƯA ĐĂNG KÝ DB**: **`124` file `aura_*` (`64` bộ aura ID `1..94`)**, **`19` file `Skills_*` (`Skills_24/25/26_*`)**, **`1` file `hat_truoc_ngang_0`**. Ngược lại, **3 tên DB bị thiếu file ở `x4`**: `aura_999_999`, `mount_42_0`, `mount_42_1`. |
| `res/` (`x1..x4`, `x4` có `1.354` file) | `4.308` | `56,8 MB` | Bộ ảnh nền/UI/map resource đầy đủ cho client. |
| `mob/` (`x1: 108`, `x2..x4: 109` + `mob.rar`, ID `0..118`) | `436` | `41,0 MB` | Phủ `109/119` `mob_template`; **THIẾU `10` sprite mob**: `90` (Quỷ xanh lá), `91` (Quỷ vàng), `109` (Blizzard bird), `110` (Snowman), `111` (Yeti), `112` (Grim Reaper), `113` (Demon 3), `114` (Golem), `115` (Dazing Stone), `116` (Demon 2). |
| `item_bg_temp/` (`x1..x4`, `x4` có `353` file) | `1.816` | `34,2 MB` | **`16` ảnh nền map dư** chưa đăng ký `bg_item_template`: `[45, 46, 58, 62, 112, 136, 197, 239, 260, 261, 262, 263, 264, 265, 280, 317]`. |
| `effect/` (`x1..x4`, `x4` có `144` file) | `557` | `30,0 MB` | Lưu ý có tên file có dấu cách (`ImgEffect 3`, `ImgEffect 5`) song song `ImgEffect_0..`. |
| `data/effdata` (có ở cả 2) | `152` | — | **Giống hệt 100%** (0 khác biệt). |
| `data/map` (root `367` vs New `361`) | `367` | — | Root **mới hơn**: thêm map `193, 195, 196` và đã sửa `166, 197, 200`. |
| `data/update_data` (cả 2 `6` file) | `6` | — | Chỉ khác file `part` (root đã cập nhật). |

### 4.3. So sánh file SQL giữa `root/sql/` và `New/sql/`

- `root/sql/nro_dev_latest.sql`: `1.095.972` B (`md5=4e917a34...`) — bản mới nhất.
- `root/sql/database team2026.sql`: `1.084.673` B (`md5=0a11c24e...`).
- `New/sql/database team2026.sql`: `1.072.770` B (`md5=53045976...`) — bản cũ hơn.

---

## 5. Khuyến Nghị Sửa Lỗi Theo Thứ Tự Ưu Tiên

| Ưu tiên | Hạng mục | Hành động cụ thể |
|---|---|---|
| **P0** | Vá `sql/nro_dev_latest.sql` | (1) Thêm cột `id` (`1742..1752`) cho 11 dòng cuối bảng `item_shop_option` (dòng `607`). (2) Khôi phục/đóng chuỗi hợp lệ cho `posts` `id=109`. |
| **P0** | Vá arbitrage vàng LIVE | Đổi `item_shop.id=515` (`BUNMA_FUTURE`, item `379`) lên `>= 25.000.000` vàng (hoặc hạ `item_template.gold` của `379` xuống `<= 20.000.000`). Dọn/khóa `tab_id=24, 26` (`26` dòng orphan). |
| **P0** | Vá `ShopService.java` | Sửa dòng `519` (`ruby < ruby`), trừ `gem` trong `case 77` (dòng `980`), kiểm tra whitelist `tempId` ở `SANTA_HEAD` (dòng `486`), ép `(long)` chống tràn `cost * quantity` trong `sellItem()`. |
| **P1** | Cân bằng & vá `skill_template` | Đồng bộ `max_point = 10` (hoặc cắt lv10) cho `24, 25, 26`; kiểm tra `Huýt sáo (21)` có nên đổi `mana_use_type = 1`; sửa `Liên hoàn (17)` `lv6` `335ms → 325/330ms`; rà `dy` của `Super Kamejoko (24)`. |
| **P1** | Xử lý map thiếu tile & waypoint lơ lửng | Chặn `Bot.java:70` khỏi map `95` thiếu tile; kiểm tra `goY` của `69→70` (`596`), `144→143` (`0`), `149→147` (`400`); xác nhận giữ/xóa map `78, 95, 101, 116, 121, 125, 130, 134` và `15` tile file `167, 169..182`. |
| **P2** | Đồng bộ tài nguyên `New/data/` & `IconNew/` | Copy/mount 6 thư mục `icon`, `img_by_name`, `res`, `mob`, `item_bg_temp`, `effect` (nếu môi trường chạy chưa mount ngoài); bổ sung `17` icon thiếu hoàn toàn và `10` sprite mob thiếu (`90, 91, 109..116`); khai thác **64 bộ `aura_*` + 16 `item_bg_temp`** chưa đăng ký DB. |
| **P2** | Dọn `item_shop` & `item_template` | Xóa `5` dòng cũ `is_sell=0` trùng trong `tab_id=19` (`URON`, chốt giá `Chiến thuyền Tennis 453`: `50` vs `500` ngọc); tắt `is_up_to_up=1` trên `1741–1746, 1749`; làm rõ `1535` (`Thỏi vàng` trùng `457`); đặt tên/gỡ `item_shop` rỗng `CHUBEDAN` & `11` tab rỗng; sửa `361` (`gold/gem` mismatch); port guard `MARTIAL_ARTS_TOURNAMENT` từ `New/src/.../WorldMartialArtsTournamentService.java`. |
