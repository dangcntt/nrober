# 03 — Danh Mục Tài Nguyên Ẩn, Bảng Dải ID Trống & Bản Thiết Kế Tính Năng Zero-Rebuild

> **Mục đích:** Tổng hợp kết quả kiểm kê thực tế (**read-only**) toàn bộ tài nguyên đang bỏ trống/ẩn (`map`, `mob`, `effect`, `icon`, `part`), đánh giá các hệ thống đã có nhưng khai thác dở dang (`minigame`, `radar`, `intrinsic`, `player_badges`, `Bot`, `daily_Giftcode`), chốt **bảng dải ID trống đã khử xung đột** (đồng bộ 100% với kiểm toán chéo `ver-architect` `#124`), và đề xuất **6 tính năng Zero-Rebuild** chạy ngay trên **Client Unity (`e4b0f75c3`)** & **J2ME (`6a6a2bf6b`)** mà **không cần vẽ hay build thêm PNG mới**.
>
> **Nguồn kiểm chứng:** `sql/nro_dev_latest.sql`, `scripts/sprint5_expansion_all.sql`, `data/`, `New/data/`, `src/`.
>
> **Lưu ý cấu trúc thư mục ảnh:** Thư mục gốc `data/` chỉ chứa `effdata/`, `map/`, `update_data/`. Toàn bộ kho PNG runtime nằm tại `New/data/` (`New/data/icon/x1..x4`, `New/data/mob/x1`, `New/data/effect/x1..x4`).

---

## 0. Điều Kiện Tiên Quyết Trước Khi Triển Khai (Bắt Buộc — Drift `sql/nro_dev_latest.sql` vs `scripts/sprint5_expansion_all.sql`)

Khi đối chiếu chéo `sql/nro_dev_latest.sql` với `scripts/sprint5_expansion_all.sql` và mã nguồn Java, phát hiện **lệch đồng bộ một phần (partial sync)** cần xử lý trước mọi migration Wave 3:

| Hạng mục | Trạng thái trong `sql/nro_dev_latest.sql` | Thực tế trong `scripts/sprint5_expansion_all.sql` & Java | Hành động bắt buộc |
|---|---|---|---|
| `item_template` **`1896–1898`** | Tên rỗng (`type=75, icon=0`) | **ĐÃ SỬ DỤNG:** `1896` *CT Future Gohan SSJ2* (`part 2166–2168`), `1897` *CT Vegeta Giáp Đen* (`part 2169–2171`), `1898` *Bình Oxy Ma Giới* (`UseItem.java:862`, Shop Chi Chi `tab_id=58`) | Re-apply Section 3 & 4 của `scripts/sprint5_expansion_all.sql` |
| `item_template` **`1930–1932`** | Tên rỗng (`type=75, icon=0`) | **ĐÃ SỬ DỤNG (BT4):** `1930` *Bông tai Porata cấp 4*, `1931` *Mảnh vỡ BT4*, `1932` *Khóa Chỉ Số BT4* (`NangCapBongTai4.java:23–24`, `NangChiSoBongTai4.java:21,24`) | Re-apply Section 3 của `scripts/sprint5_expansion_all.sql` |
| `item_template` **`1940–1959`** | Tên rỗng (`type=75, icon=0`) | **ĐÃ SỬ DỤNG (Đại Thiên Sứ):** `1940–1954` (15 món Áo/Quần/Găng/Giầy/Nhẫn ĐTS × 3 hành tinh), `1955–1959` (5 mảnh ĐTS) (`CheTaoTrangBiDaiThienSu.java:13–14,24,31`) | Re-apply Section 3 của `scripts/sprint5_expansion_all.sql` |
| `part` **`2166–2171`** & `head_avatar` **`2166, 2169`** | Có dữ liệu trong DB nhưng chưa gắn với `item_template` nào | **ĐÃ SỬ DỤNG** cho `1896` (`2166–2168`, avatar `31862`) và `1897` (`2169–2171`, avatar `18972`) | **TUYỆT ĐỐI KHÔNG** tái sử dụng `part 2166–2171` hay gán lại `item 1961–1962` |
| `mob_template` **`105–106`** | Đang mang tên `Frostbite` / `Snowy Tangerine` | Section 5 của `sprint5_expansion_all.sql` định nghĩa `105` *Quái Vật Băng Giá*, `106` *Yêu Tinh Tuyết* (dùng trên Map `195`) | Kiểm tra & đồng bộ Section 5 nếu muốn thống nhất tên quái Map `195` |
| `data/map/tile_map_data/` **`{193, 195, 196}`** | Có ở thư mục gốc `data/map/tile_map_data/` | **THIẾU** trong `New/data/map/tile_map_data/` (root: 182 file vs `New/`: 179 file) | Copy `193, 195, 196` sang `New/data/map/tile_map_data/` để 2 bản gương đồng nhất |
| `src/npc_list/Whis.java:35` | `data_badges #19` trong DB **đã đúng** `idEffect = 230` | Hằng số dự phòng `FALLBACK_EFFECT_KE_PHA_NGUC_TU = 217` bị cũ (`217` không có trong `data_badges`) | Cập nhật `Whis.java:35` từ `217` → **`230`** |
| `posts` **`#124` & `#125`** | Cả hai đã tồn tại (`AUTO_INCREMENT=126`) | `#124` = Cẩm nang Sprint 5; `#125` = Set Thần Hủy Diệt & sửa 5 lỗi SKH | Bài viết mới kế tiếp bắt đầu từ **`#126+`** |

> **Nguyên nhân gốc rễ:** Khi dump `sql/nro_dev_latest.sql`, phần map (`195–196`), `opt 255`, `part 2166–2171`, `post #124` đã vào dump, nhưng **26 dòng `item_template` (`1896–1898, 1930–1932, 1940–1959`)** vẫn còn trạng thái placeholder rỗng (`type=75, icon=0, name=''`). Chạy lại `scripts/sprint5_expansion_all.sql` (đã viết idempotent `ON DUPLICATE KEY UPDATE`) sẽ khép kín drift mà không mất dữ liệu.

---

## 1. Kiểm Kê Chi Tiết Tài Nguyên Ẩn / Bỏ Trống

### 1.1. Bản đồ (`map_template` vs File đĩa)

- **`map_template`:** `175` dòng (`id` từ `0` đến `200`).
- **`data/map/tile_map_data/`:** `182` file | **`New/data/map/tile_map_data/`:** `179` file (thiếu `193, 195, 196`).
- **`data/map/item_bg_map_data/`:** `181` file.
- **`data/map/eff_map/`:** `2` file (`126` [2B rỗng], `eff_map.rar`).

| Nhóm bất thường | Số lượng | Danh sách ID chi tiết | Kích thước / Ghi chú |
|---|---:|---|---|
| **File `tile_map_data` mồ côi** (chưa có trong `map_template`, **có kèm `item_bg_map_data` thật**) | **6** | **`167, 169, 170, 171, 172, 173`** | `tile`: 802B–1.352B; `item_bg`: 68B–290B. **Sẵn sàng dùng ngay cho Võ Đài Vô Tận (Endless Tower)!** |
| **File `tile_map_data` mồ côi** (`item_bg_map_data` rỗng 2B) | **9** | `174–182` | `tile`: 640B–2.277B; `item_bg`: 2B. Phù hợp làm bản đồ phụ bản/sự kiện phụ |
| **Chỉ có `item_bg_map_data` mồ côi** (không `tile`, không DB) | **1** | `150` | `item_bg`: 2B |
| **Có `map_template` nhưng thiếu `tile_map_data`** | **8** | `78, 95, 101, 116, 121, 125, 130, 134` | `153, 183` cũng thiếu `item_bg_map_data` |
| **Bản đồ stub / trùng tên / gần như không tham chiếu** | **8** | `95` ('95'), `101` ('101'), `121` ('121', 0 jref), `125` ('125'), `130` ('130'), `134` ('134'), `116` (trùng 'Thánh địa Kaio', 1 jref), `168` (trùng 'Đại hội võ thuật', 2 jrefs) | Tổng cộng 44 map không có waypoint đi vào (37 map không có cả in/out WP — đa số là map dịch chuyển/phó bản đang hoạt động như Kaio `48/50`, Cold/BlackBall `85–91`, Majin `112–120/127–129`, `145–146`, `153`, `155`, `164–166`, `183`) |

---

### 1.2. Quái vật (`mob_template` vs `map_template.mobs` & `New/data/mob/x1`)

- **`mob_template`:** `119` dòng (liên tục `0–118`).
- **`New/data/mob/x1/`:** `108` file (không có file rác nào ngoài `mob_template`).
- **Đang đặt trong `map_template.mobs`:** `95` mob | **Chưa đặt trên map nào:** **`24` mob**.

**A. 13 mob chưa đặt trên map NHƯNG ĐÃ CÓ sprite `New/data/mob/x1` (dùng được ngay 0-PNG):**

| Mob ID | Tên trong `mob_template` | Có `x1` | Trong `radar` | Gợi ý tái sử dụng |
|---:|---|:---:|:---:|---|
| `28` | Thằn lằn bay 2 | Có | Chưa | Quái bay Wave đầu Võ Đài Vô Tận |
| `29` | Phi long 2 | Có | Chưa | Quái bay Wave trung Võ Đài Vô Tận |
| `30` | Quỷ bay 2 | Có | Chưa | Quái bay Wave cao / Địa Ngục phụ |
| `71` | Vua Bạch Tuộc | Có | Chưa | Mini-boss tầng mốc / thẻ Radar |
| `77` | Gấu tướng cướp | Có | Chưa | Mini-boss sự kiện / thẻ Radar |
| `82` | Voi Chín Ngà | Có | Chưa | Bộ Tam Hùng Vương / Wave thử thách |
| `83` | Gà Chín Cựa | Có | Chưa | Bộ Tam Hùng Vương / Wave thử thách |
| `84` | Ngựa Chín Lmao | Có | Chưa | Bộ Tam Hùng Vương / Wave thử thách |
| `85` | Piano | Có | Chưa | Quái đặc biệt / thẻ Radar hiếm |
| `86` | Ếch mặt đỏ | Có | Chưa | Quái phụ bản / sự kiện |
| `87` | Jinai | Có | Chưa | Quái cao cấp / thẻ Radar hiếm |
| `93` | *(tên rỗng `''`)* | Có | Chưa | Cần đặt tên trước khi spawn |
| `103` | Bù nhìn ma quái | Có | Chưa | Quái Halloween / Bia tập luyện |

**B. 11 mob chưa đặt trên map VÀ THIẾU sprite `New/data/mob/x1` (không dùng cho Zero-Rebuild):**
`90` (Quỷ xanh lá), `91` (Quỷ vàng), `109` (Blizzard bird), `110` (Snowman), `111` (Yeti), `112` (Grim Reaper), `113` (Demon 3), `114` (Golem), `115` (Dazing Stone), `116` (Demon 2), `118` (Cadic M).

---

### 1.3. Hiệu ứng (`data/effdata/` vs `New/data/effect/x1 & x4`)

- **`data/effdata/`:** `152` file = **`151` file `DataEffect_*`** + 1 file rác tên `'5'`.
- **Tổng dải `DataEffect_*`:** `0–28, 31–33, 35–37, 39, 41, 47–77, 201–202, 204–210, 212–214, 218–226, 228, 230–254, 256, 280–284, 501, 1000–1028`.
- **Đã dùng trong `data_badges`:** `17` (`218–226, 228, 230, 240, 242–243, 247, 253, 256`).
- **Đã khớp gọi hiệu ứng trong Java:** `4` (`37, 55, 284, 1027`).

| Phân loại an toàn sprite | Số lượng | Danh sách ID chính xác | Khuyến nghị sử dụng |
|---|---:|---|---|
| **AN TOÀN ĐỦ `x1 + x4`** (tổng) | **117** | `0–28, 31–33, 35–37, 39, 41, 47–77, 201–202, 204–210, 212–214, 218–225, 228, 230–254, 1000–1002` | Hoạt động mượt trên cả J2ME `x1` lẫn Unity `x4` |
| **AN TOÀN `x1 + x4` & CHƯA DÙNG** | **100** | `0–28, 31–33, 35–36, 39, 41, 47–54, 56–77, 201–202, 204–210, 212–214, 231–239, 241, 244–246, 248–252, 254, 1000–1002` | **Kho hiệu ứng vàng cho Danh hiệu mới (`201–214`, `231–239`, `248–252`, `254`) & Aura Radar!** |
| **Chỉ có `x4`, THIẾU `x1`** *(cảnh báo J2ME zoom thấp!)* | **8** | `226` *(badge KOL!)*, `256` *(badge Mẹ Rồng!)*, `280, 281, 282, 283, 284, 1027` | 2 badge đang live (`226, 256`) cần bổ sung PNG `x1` nếu hỗ trợ J2ME zoom thấp |
| **HỎNG — THIẾU CẢ `x1` LẪN `x4`** | **26** | **`501`, `1003–1026`, `1028`** | **TUYỆT ĐỐI KHÔNG GẮN** vào badge/aura mới (sẽ lỗi trắng/vô hình) |
| **`ImgEffect_x1` mồ côi** (không có `DataEffect_*`) | **17** | `34, 38, 42–46, 100–109` | Thiếu metadata khung hình, không dùng trực tiếp |

---

### 1.4. Kho Icon (`New/data/icon/x1..x4`) & Bộ Trang Phục (`part`)

- **Số lượng PNG số hóa theo zoom:**
  - `x1`: **15.153** (`0–31862`) | `x2`: **16.390** | `x3`: **16.390** | `x4`: **16.510**.
  - `x4` có **1.393** icon thiếu ở `x1`; `x1` có **36** icon thiếu ở `x4`.
- **Đối chiếu DB** (`item_template`, `head_avatar`, `npc_template`, `radar`, `intrinsic`, `flag_bag` [749 icon], `part`, `skill_template`):
  - **Chưa dùng ở `x1`:** **889 / 15.153 (5,9%)**.
  - **Chưa dùng ở `x4`:** **1.381 / 16.510 (8,4%)** (gồm **563** icon `≥15000`, tập trung tại `15905–16995`).
  - **Chưa dùng VÀ CÓ ĐỦ CẢ `x1 + x4` (KHO AN TOÀN NHẤT):** **`856` icon**.
  - Icon được DB tham chiếu nhưng thiếu file: `x1` thiếu `1.760`, `x4` thiếu `895`.

**Phân bổ 889 icon chưa dùng trong `x1` theo dải 1.000:**

| Dải Icon ID | Số chưa dùng (`x1`) | Dải Icon ID | Số chưa dùng (`x1`) |
|---|---:|---|---:|
| `0–999` | 369 | `8000–8999` | 33 |
| `1000–1999` | 45 | `9000–9999` | 68 |
| `2000–2999` | 84 | `10000–10999` | 33 |
| `3000–3999` | 10 | `11000–11999` | 24 |
| `4000–4999` | 21 | `12000–12999` | 15 |
| `5000–5999` | 32 | `13000–13999` | 10 |
| `6000–6999` | 14 | `14000–14999` | 74 |
| `7000–7999` | 18 | `15000–15999` | 39 |

**Các khối icon chưa dùng ĐỦ CẢ `x1 + x4` (đề xuất dùng cho item `1901–1929`):**
- **`≥ 14000`:** `14187, 14195, 14240, 14250, 14262–14264, 14345–14346, 14390, 14393, 14449–14461` *(13 icon liền mạch)*, `14508, 14512–14513, 14515, 14518, 14522, 14528–14535` *(8 icon liền mạch)*, `14633–14634, 14989, 15035, 15413, 15623–15659` *(37 icon liền mạch!)*.
- **`12000–13999`:** `12226–12230, 12238–12239, 12340, 12399, 12656, 12659, 12825–12826, 12955–12956, 13016–13017, 13054, 13431, 13440, 13499, 13868, 13876, 13993–13994`.
- **`10000–11999`:** `10160, 10162, 10164, 10170–10174, 10180–10184, 10190–10194, 10309–10310, 10474–10475, 10596, 10665, 10675–10677, 10690, 10713, 10858, 10861, 10864, 10867, 11003, 11005, 11116–11120, 11164–11165, 11241, 11273, 11276, 11378, 11417, 11421, 11470, 11486, 11489, 11605, 11756–11758, 11811, 11845`.

**Lưu ý về `part` (`2.172` dòng, `0–2171`):**
- `1.331` part được tham chiếu trực tiếp bởi `item_template`, `npc_template`, `radar`.
- **`part 2166–2171` KHÔNG trống** — đã thuộc về 2 cải trang Sprint 5 `1896` (*CT Future Gohan SSJ2*) và `1897` (*CT Vegeta Giáp Đen*). Mọi skin/cải trang mới bắt buộc dùng **`part 2172+`** và **`head_avatar 2172+`**.

---

## 2. Đánh Giá 6 Hệ Thống Đang Khai Thác Dưới Mức (Underused / Stubbed)

| Hệ thống (Gói mã nguồn) | Trạng thái hiện tại | Kết nối đang chạy | Lỗi / Phần chết / Điểm nghẽn cần xử lý |
|---|---|---|---|
| **`src/minigame/`** (`ChonAiDay_Gem`, `ChonAiDay_Gold`, `ConSoMayManGem`, `ConSoMayManGold`, `ConSoMayManData`) | **Đang chạy (4 thread)** | `ServerManager.java:162–165`; nối với `LyTieuNuong.java` & `Input.java:356–365` (qua `MiniGame.gI()`) | Không lưu DB khi restart; `ChonAiDay_Gold` **thiếu hoàn trả 90%** khi chỉ có 1 người chơi (khác `Gem`); `ChonAiDay_Gem.java:78,105` ghi *"hồng ngọc"* trong khi `LyTieuNuong` ghi *"ngọc xanh"* (nhưng đều cộng vào `inventory.gem`). |
| **`src/radar/`** (`Card`, `OptionCard`, `RadarCard`) + `RadarService` | **Đã xây hoàn chỉnh, dữ liệu quá ít** | `Controller.java:143,161` (`cmd 127`), `Manager.java:930`, `UseItem.java:3085`, `Player.java:787` | DB chỉ có **21** thẻ Radar (`id 828–1793`); **0/24** mob chưa đặt có thẻ; `RadarService.sendAura()` (`cmd 127 sub 4`) và vòng nâng cấp thẻ chưa được tận dụng. |
| **`src/intrinsic/`** (`Intrinsic`, `IntrinsicPlayer`) + `IntrinsicService` | **Đang chạy đầy đủ** | `Controller.java:213`, `NpcFactory.java:463–479`, `beardev.java:536`; DB có **208** dòng (ID `0–25`) | Chỉ dùng **7** icon khác nhau cho toàn bộ 208 dòng; khóa sau ngưỡng **10 tỷ SM**; chưa có vé đổi nội tại miễn phí cho Battle Pass / sự kiện. |
| **`src/player_badges/`** (`Badges`, `BadgesData`, `BadgesService`, `BagesTemplate`) + `task/BadgesTaskService` | **Hoạt động một phần, có lỗi lệch ID** | `Manager.java:814` (`data_badges`: 17 dòng), `NPoint.java:244,906,1028,1206`, `Whis.java:210`, `ShopService.java:958` | 1. Thiếu ID `10–11`. 2. `task_badges_template` (18 dòng) có `idbadgesReward` lệch (`1286, 1287, 1300` không khớp `data_badges.idEffect`). 3. `Whis.java:35` stale fallback `217` (DB `#19` đã là `230`). 4. `BadgesData` effect `226, 256` thiếu PNG `x1`. |
| **`src/Bot/`** (`Bot`, `BotAttackplayer`, `BotGiaoDich`, `BotManager`, `BotPemQuai`, `BotSanBoss`, `NewBot`) | **Thread chạy (150ms), stub một phần** | `ServerManager.java:161`; `Input.java:120,138,156` spawn type `0/1/2` (giao dịch / đánh quái / săn boss) | `BotManager.reload()` là **stub rỗng**; `NewBot.runBot(3, ...)` (`BotAttackplayer`) chưa từng được gọi (`Input.java:162–180` bị comment); `BotPemQuai.java:33–37` còn hardcode `"beardev"`/`"vutrunrobear"`; `NewBot.FIRST_NAMES` cấp phát sẵn 50.000 chuỗi. |
| **`src/daily_Giftcode/`** (`DailyGiftData`, `DailyGiftService`) | **Rất nhỏ, mới dùng 1/2** | `beardev.java:1280,1292` & `PlayerService.java:333` reset; `BaHatMit.java:126,336,353,358` check slot `1` | `addAndReset()` chỉ tạo đúng **2 slot** (`0` = `NHAN_NGOC_MIEN_PHI`, `1` = `NHAN_BUA_MIEN_PHI`). Nền cực gọn để mở rộng đánh dấu nhận quà ngày / nhiệm vụ ngày zero-rebuild. |

---

## 3. Bảng Dải ID Trống Chính Xác (Single Source of Truth — Đồng Bộ `#124`)

| Bảng / Hằng số | Số dòng hiện có | Đã chiếm (KHÔNG ĐỤNG) | Khoảng trống / Cấp phát chính thức Wave 3 | ID append kế tiếp | `AUTO_INCREMENT` | Lưu ý sống còn |
|---|---:|---|---|---|---|---|
| `map_template` | 175 | `0–149, 151–166, 168, 183–185, 193, 195–197, 200` | **`167, 169–173`** → **Endless Tower** · **`186–188`** → **Clan War (3 lãnh thổ)** · `150, 174–182, 189–192, 194, 198–199` → dự phòng | **`201+`** | *(chưa đặt)* | `167, 169–173` có sẵn cả `tile_map_data` lẫn `item_bg_map_data` thật |
| `mob_template` | 119 | `0–118` | Ưu tiên tái sử dụng **13 mob có `x1`** (`28–30, 71, 77, 82–87, 93, 103`) trước khi thêm mới | **`119+`** | *(chưa đặt)* | Trần cứng **`255`** nếu không rebuild FE |
| `item_template` | 2.000 | `0–1825`, **`1835`** (*Vé nhiệm vụ tháng Vip*), `1871–1895`, **`1896–1898`** *(S5)*, **`1900`** (*Ghost Rider*), **`1930–1932`** *(BT4)*, **`1940–1959`** *(ĐTS)*, **`1960`** (*Đá +10*) | **`1901–1920`** → **Battle Pass / Retention** · **`1921–1929`** → **Chợ Đen / Pet 2.0** · **`1961–1963`** → **FE Demon Realm** · `1899, 1964–1999` → dự phòng | **`2000+`** | *(chưa đặt)* | **Bắt buộc** re-apply `sprint5_expansion_all.sql` mục 3 để khôi phục tên/icon 26 item S5 |
| `item_option_template` | 256 | `0–255` (`251–254` = Set Thần Hủy Diệt, `255` = *Dư ảnh cấp #*) | **`256–259`** → FE / Pet / Chuyển Sinh *(Chặn bởi trần `writeByte` `0–255` (18 call site, `#191`); bản nháp `draft_sprint8` dùng `39, 172` + `188–190`)* | **`260+`** | *(chưa đặt)* | Liên tục, không có gap nội bộ |
| `part` | 2.172 | **`0–2171`** *(gồm `2166–2171` của `1896–1897`!)* | Không còn gap an toàn | **`2172+`** | *(chưa đặt)* | Chỉ thêm khi có bộ PNG mới |
| `head_avatar` | 521 | `0–2169` *(gồm `2166→31862`, `2169→18972`)* | Chỉ cấp theo `part.id` (type 0) mới | **`2172+`** | *(chưa đặt)* | 1.649 gap nội bộ nhưng phải khớp `part` đầu |
| `data_badges` | 17 | `1–9, 12–19` (`#19` = `idEffect 230`) | **`10–11, 20–24`** → Achievement / Sửa lỗi · **`25–27`** → PvP mùa · **`28–29`** → Chuyển Sinh CS5 / Bang | **`30+`** | **`223`** | **LUÔN truyền `id` tường minh**, không dựa `AUTO_INCREMENT=223` |
| `posts` | 32 | `5–125` (`#123` S4B, **`#124` S5**, `#125` SKH) | Không dùng lại `#124` hay `#125` | **`126+`** | **`126`** | Dùng cho thông báo phát hành các đợt tính năng |
| `npc_template` | 93 | `0–84, 103–110` | `85–102` (18 slot trống) | **`111+`** | *(chưa đặt)* | Bổ sung kiểm kê |
| `radar` | 21 | 21 mã trong `828–1793` | Bất kỳ `item_template.id` hợp lệ chưa có trong `radar` | theo item ID | *(chưa đặt)* | Khóa chính khớp `item_template.id` |
| `BossID` (`BossID.java`) | 171 hằng *(167 unique)* | `-4..-386998` (S4B: `-960..-963`) | **`-970..-979`** → Endless Tower · **`-980..-986`** → Boss Bang hàng tuần · **`-987`** → Hộ vệ Bang Chiến · `-964..-969, -988..-999, -950..-959` → dự phòng | **`-970..-999`** | N/A | **4 xung đột trùng ID sẵn có:** `-77` (`SOI_HEC_QUYN1`/`SOI_HEC_QUYN`), `-78` (`O_DO1`/`O_DO`), `-79` (`Virut`/`XINBATO`), `-613` (`DEATH_BEAM_5`/`HAKAI`) — **không sao chép!** (`BossesData.java` có `153` định nghĩa `BossData`) |

---

## 4. 6 Tính Năng Zero-Rebuild Sẵn Sàng Triển Khai (0 PNG Mới — Unity `e4b0f75c3` & J2ME `6a6a2bf6b`)

Tất cả tính năng dưới đây **chỉ dùng asset đã xác minh tồn tại đủ trên đĩa**, đồng bộ xuống cả hai client chỉ bằng cách tăng `vsData` / `vsMap` / `vsItem` (`DataGame.java:31–35`):

| # | Tính năng | Tài nguyên tái sử dụng (XÁC MINH ĐỦ `x1 + x4`) | Bump version | Effort |
|---:|---|---|:---:|:---:|
| **1** | **Battle Pass 30 Ngày (Hộ Chiếu Chiến Binh)** | Kích hoạt trực tiếp **`item 1835`** (*Vé nhiệm vụ tháng Vip*, icon `15293` có sẵn!) + tạo rương/mảnh/vé BP ở **`item 1901–1920`** dùng dải icon trống đủ `x1+x4`: **`15623–15642`** (20 icon liền mạch!) + bật cờ `FEATURE_BATTLE_PASS` | `vsItem` | S–M |
| **2** | **Võ Đài Vô Tận (Endless Tower)** | Mở khóa 6 map mồ côi **`167, 169–173`** (đã có cả `tile_map_data` & `item_bg_map_data` thật trên đĩa) + spawn wave từ **13 mob chưa đặt có `x1`** (`28–30, 71, 77, 82–87, 103` — lưu ý đặt tên mob `93` nếu dùng) + boss **`BossID -970..-979`** + bật cờ `FEATURE_ENDLESS_TOWER` | `vsMap` | M |
| **3** | **Mở Rộng Sưu Tập Thẻ Radar (21 → 60+ thẻ)** | Khai thác giao thức `cmd 127` đã hoàn chỉnh trên Unity & J2ME; gắn drop cho mob chưa dùng (`71, 77, 82–87, 103`) & boss Endgame; thưởng aura từ danh sách `DataEffect_*` an toàn đủ `x1+x4`: **`201–202, 204–210, 212–214`** (12 aura) | `vsData` | S |
| **4** | **Sửa Lỗi & Thêm 7 Danh Hiệu Thành Tựu (`data_badges`)** | Sửa `Whis.java:35` (`217 → 230`), sửa lệch `task_badges_template` (`1286, 1287, 1300`), thêm **`data_badges` ID `10–11, 20–24`** gắn hiệu ứng **AN TOÀN ĐỦ `x1+x4`**: **`231, 232, 233, 234, 235, 236, 237`** (còn dư `238–239, 241, 244–246, 248–252, 254` cho PvP `25–27` & CS5/Bang `28–29`!). Tuyệt đối tránh `501, 1003–1026, 1028`. | `vsData` *(+ SQL)* | S |
| **5** | **Nâng Cấp Điểm Danh 30 Ngày & Nhiệm Vụ Ngày/Tuần trên nền `DailyGiftService`** | Mở rộng `src/daily_Giftcode/DailyGiftService.java` từ 2 slot (`0, 1`) lên cơ chế lưu ngày/tuần kết hợp bảng web `bp_claim_ledger` / `player_reward_inbox`; thưởng bằng vật phẩm/icon `14449–14461` (13 icon liền mạch đủ `x1+x4`) & vé đổi nội tại (`intrinsic`) | `vsItem` *(nếu thêm item)* | S–M |
| **6** | **Làm Sạch `Minigame` & Sự Kiện `Bot` Giờ Thấp Điểm** | Thêm hoàn trả 90% cho 1 người chơi ở `ChonAiDay_Gold`, đồng bộ nhãn tiền tệ `ChonAiDay_Gem` (*ngọc xanh* vs *hồng ngọc*), thay chuỗi `"beardev"`/`"vutrunrobear"` trong `BotPemQuai.java`, cài đặt `BotManager.reload()` gắn cờ Admin live | Không cần bump | S |

### Checklist kiểm tra nhanh trước khi lên bản dựng dữ liệu
1. Chạy lại `scripts/sprint5_expansion_all.sql` (mục 3, 4, 5) để lấp kín 26 dòng `item_template` (`1896–1898, 1930–1932, 1940–1959`).
2. Copy `data/map/tile_map_data/{193, 195, 196}` sang `New/data/map/tile_map_data/`.
3. Sửa `src/npc_list/Whis.java:35`: `FALLBACK_EFFECT_KE_PHA_NGUC_TU = 230`.
4. Kiểm tra và bổ sung PNG `x1` cho `ImgEffect_226.png` & `ImgEffect_256.png` (2 danh hiệu live KOL & Mẹ Rồng).
5. Xóa file rác `data/effdata/5` (nếu dọn kho) và kiểm tra không chạm vào 4 `BossID` trùng (`-77, -78, -79, -613`).
