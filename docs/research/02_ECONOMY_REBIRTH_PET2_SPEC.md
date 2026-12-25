# ĐẶC TẢ KIẾN TRÚC KINH TẾ, CHỢ ĐEN CUỐI TUẦN, CHUYỂN SINH & ĐỆ TỬ 2.0

> **Trạng thái:** Blueprint sẵn sàng triển khai (Wave 3 — Synthesis từ Audit `#120`, Kiểm chứng chéo `#124`, và Mô phỏng định lượng `#125`).
> **Phạm vi tài liệu:** Tài liệu thiết kế duy nhất cho track Kinh tế, Chợ đen, Chuyển sinh/Cảnh giới và Đệ tử 2.0. Không chỉnh sửa mã nguồn trong Wave 3.
> **Liên kết liên quan:** [00_MASTER_FEATURE_ROADMAP_2026.md](00_MASTER_FEATURE_ROADMAP_2026.md) · [01_ENDGAME_CLAN_TOWER_PVP_SPEC.md](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md](03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md) · [04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md)

---

## 1. Bối cảnh, Tiền đề DB & Căn chỉnh Sprint 5 Drift

### 1.1 Phát hiện Drift giữa `sql/nro_dev_latest.sql` và `scripts/sprint5_expansion_all.sql`
Qua kiểm chứng chéo (`#124`), `sql/nro_dev_latest.sql` hiện mới áp dụng **một phần** Sprint 5:
- Đã có: map `195–196`, mob mới, `item_option_template 255` (`Dư ảnh cấp #`), `part 2166–2171`, bài đăng `posts #124`.
- **Bị trống / thiếu tên (`type=75, NAME=''`):** **26 dòng `item_template`** gồm `1896–1898`, **`1930–1932` (Bông tai Porata cấp 4 & Khóa Chỉ Số BT4)**, và **`1940–1959` (15 món Trang bị Đại Thiên Sứ + 5 loại Mảnh ĐTS)** dù Java đã nối dây tại `UseItem.java:862` (`1898`), `NangCapBongTai4.java:23-24`, `NangChiSoBongTai4.java:21,24`, và `CheTaoTrangBiDaiThienSu.java:13-14,24,31`.
- **Thiếu file map ở `New/`:** `data/map/tile_map_data/{193,195,196}` chưa đồng bộ sang `New/data/map/tile_map_data/`.

> **Tiền đề bắt buộc trước Phase 1:** Chạy lại **mục 3 của `scripts/sprint5_expansion_all.sql`** để khôi phục 26 dòng `item_template` (`1896–1898, 1930–1932, 1940–1959`), đồng thời đồng bộ `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/`. Không cấp phát chồng lên dải `1930–1960`.

### 1.2 Bảng Cấp phát ID dành riêng cho Track Kinh tế / Chuyển sinh / Đệ tử 2.0 (Khớp `#124`)

| Tài nguyên | Đã dùng (Cấm đụng) | Dành riêng cho Track này |
|---|---|---|
| `item_template` | `1835` (VIP pass), `1871–1895`, `1896–1898` (S5), `1900` (Ghost Rider), **`1930–1932`** (BT4), **`1940–1959`** (ĐTS), **`1960`** (Đá +10) | **`1921–1929`** (Hộp Chợ Đen / Trang bị & Nguyên liệu Đệ tử 2.0; `1901–1920` dành cho BP/Retention, `1961–1963` dành cho FE Demon Realm) |
| `item_option_template` | `251–254` (Set Thần Hủy Diệt), `255` (Dư ảnh cấp #) | **`256–259`** *(Chặn bởi trần `writeByte` `0–255` (18 call site, `#191`); bản nháp `draft_sprint8` dùng `39, 172` + `188–190`)* |
| `data_badges` | `1–9, 12–19` (`#19` = `idEffect 230`) | **`28`** = Danh hiệu Chuyển Sinh **CS5 — Siêu Việt** *(tách biệt với **`29`** dành cho Bang hội và **`25–27`** dành cho PvP mùa giải)* |
| `ConstPlayer` fusion | `4` (LLNT), `6` (BT1), `8` (BT2), `9` (BT3), **`10` (`HOP_THE_GOGETA`)** | **`HOP_THE_PORATA4 = 11`** *(tuyệt đối không dùng `10` vì đụng `ConstPlayer.java:23`!)* |
| `posts` | `120–125` (`#124` S5, `#125` Set Thần Hủy Diệt) | **`126+`** (`AUTO_INCREMENT=126`) |
| `EventManager` flags | `FEATURE_UPGRADE_PLUS_10`, `FEATURE_BT4`, `FEATURE_DAI_THIEN_SU`, `FEATURE_NEW_MAPS_193_200`, `FEATURE_MAP_197_OXY`, `FEATURE_MAPS_195_196` | **`FEATURE_BLACK_MARKET`**, **`FEATURE_ASCENSION`**, **`FEATURE_PET_2_0`** (mặc định `false`) |

---

## 2. Phase 0 — Vá Lỗi Kinh Tế, Bảo Mật & Rơi Đồ Nghiêm Trọng (Bắt buộc trước mọi tính năng mới)

### 2.1 Kiểm kê Faucet vs Sink hiện tại (`sql/nro_dev_latest.sql`, `Mob.java`, `src/combine/`)
- **Shop DB:** `32` shop / `58` tab / `838` dòng `item_shop`: `type_sell=0` (vàng) = `263` dòng (max `2,000,000,000`), `type_sell=1` (ngọc xanh) = `575` dòng (max `10,000`), **`type_sell=3` (hồng ngọc/ruby) = `0`**, **`type_sell=4` (coupon) = `0`**. Thỏi vàng `457` không bán trong shop NPC nào.
- **Nguồn sinh tiền (Faucets):**
  - `Mob.java`: 3 hành tinh `1/20` (`500–3,000`), Nappa `1/100` (`2,000–6,000`), **Cold `30/100` (`150,000–250,000`)**, Tương Lai `15/100` (`80,000–150,000`), Phó bản `1/100` (`80,000–200,000`, `×1.15` Cỏ 4 lá).
  - **19 file boss** rơi trực tiếp `457` (`1–8` thỏi/boss: Gogeta/Vegito `5–8`, BrolySuper `4–6`, FuNgucTu/UltimateHearts `3–5`, Baby/DarkKingFu `2–3`...).
  - `TaskService.java:1312-1368`: thưởng mốc nhiệm vụ lên tới `2B` vàng + `2,000` ngọc + `10`×`457` (fallback `50` ngọc/thỏi).
- **Nguồn tiêu tiền (Sinks hiện có):**
  - `PhanRaTrangBiKichHoat.java:21`, `TaiTaoCapsuleKichHoat.java:19`, `ChuyenHoaTrangBi_Vang/Ngoc.java:25,101`: `2B` vàng/lần.
  - `NangCapVatPham.java` + `CombineSystem.java:290-311`: `10K` → `1B` vàng (`+10` khóa bởi `FEATURE_UPGRADE_PLUS_10`).
  - `PhaLeHoaTrangBi.java` + `CombineSystem.java:137-225`: `5M` → `300M` vàng / `1` → `9` ngọc (sao 0–8); sao 9–12 đang đặt `0` vàng / `280–2,240` ngọc (`MAX_STAR_ITEM = 9`).
  - `CheTaoTrangBiThienSu.java:145`: `500M` vàng. `CuongHoaLoSaoPhaLe.java:18`: `500M`. `NangCapBongTai/BT3`: `200M` + `1K` ngọc. `NangCapBongTai4.java:19-20`: `500M` + `2K` ngọc (`FEATURE_BT4=false`). `NangChiSoBongTai4.java:18`: `2K` ngọc. `CheTaoTrangBiDaiThienSu.java:19-20`: `999` mảnh + `10`×`457` (`FEATURE_DAI_THIEN_SU=false`).

### 2.2 Danh sách Hotfix P0 (Thứ tự ưu tiên từ cao xuống thấp)

| # | Mức độ | File & Dòng chính xác | Lỗi / Exploit | Cách vá chuẩn |
|---|---|---|---|---|
| **P0-1** | **CRITICAL** | `src/shop_ky_gui/ConsignShopService.java:137-139, 321-323, 425` | **In tiền vô hạn Vàng → Thỏi vàng (`457`):** Người mua trả `it.goldSell` **vàng thô**, người bán rút `90%` của `it.goldSell` thành **Thỏi vàng (`457`)**. Mua `100,000` vàng → rút `90,000` TV (= `3.33T` @37M / `45T` @500M)! | Thêm cột `price_type` (`0=GOLD, 1=GEM, 2=THOI_VANG`). Bên mua và bên bán dùng **cùng 1 loại tiền tệ**, khóa nguyên tử dưới `synchronized (ConsignShopManager.gI())`. |
| **P0-2** | **CRITICAL** | `src/shop_ky_gui/ConsignShopService.java:196, 249/254, 395, 400, 461-463, 495` | `:395` trừ phí `1` TV **trước** khi kiểm tra opt `30`/số lượng/giá; `:400` không check bounds `itemsBag.get(id)`; `:249` báo "5 Ngọc Xanh" nhưng `:254` trừ `2` TV; `:196,495` ép kiểu `(byte)(page * 20)` tràn ở `page >= 7`; `:461-463` dùng index túi đồ làm fake ID gây đụng ID thật & vòng lặp `O(N²)`. | Chuyển toàn bộ validate lên **trước** khi trừ phí; đồng bộ thông báo & chi phí Up-top; dùng `int` cho phân trang; dùng synthetic ID âm `-(bagIdx + 1)`; cache list `getItemCanKiGui(pl)` 1 lần. |
| **P0-3** | **CRITICAL** | `src/shop_ky_gui/ConsignShopManager.java:36-40` | `TRUNCATE shop_ky_gui` gây **implicit commit** (sập server giữa vòng lặp = xóa sạch chợ!) + ghép chuỗi `String.format` gây **SQL Injection** qua JSON options. | Thay bằng transaction (`con.setAutoCommit(false)`), `DELETE` + batch `PreparedStatement` `INSERT/UPSERT`, `rollback()` khi lỗi. |
| **P0-4** | **CRITICAL** | `src/shop/ShopService.java:1032-1099` & `src/services_func/Input.java:595-617` | **Arbitrage `13.5×` bán `457`:** `showConfirmSellItem` đẩy sang `BANSLL` (`37,000,000`/TV), nhưng gọi thẳng packet `sellItem()` lại lấy `item_template.gold = 500,000,000`/TV! Thêm lỗi **tràn `int`** `cost *= quantity` tại `:1044, 1099` vượt mặt check `LIMIT_GOLD`. | Khai báo duy nhất `ConstItem.THOI_VANG_SELL_GOLD = 37_000_000L` (cùng cập nhật SQL `item_template.gold = 37000000` nếu muốn); tính bằng `long cost = Math.multiplyExact((long) unitPrice, (long) qty);` ở cả `ShopService` và `Input.BANSLL`. |
| **P0-5** | **CRITICAL** | `src/shop/ShopService.java:519, 528` & `src/services_func/Input.java:623-630` | `ShopService:519` check `gem < ruby` rồi trừ `ruby -= ruby` (âm ruby!). `Input.java:623-630` (`TANG_NGOC_HONG`) check `ruby >= numruby` nhưng gọi **`subGem(numruby)`** rồi cộng `pl.inventory.ruby += numruby` (**dupe hồng ngọc từ ngọc xanh / đẩy `gem` âm**), thiếu null check item `2002`. | Sửa `ShopService:519` → `player.inventory.ruby < ruby`. Sửa `Input.java`: kiểm tra `numruby > 0 && item != null`, gọi `player.inventory.subRuby(numruby)` (thêm hàm guard `>= 0`), không vượt `Integer.MAX_VALUE` cho người nhận. |
| **P0-6** | **HIGH** | `src/player/Inventory.java:20, 70-81`, `src/services/InventoryService.java:753-759`, `src/services/GiftCodeService.java:53`, `src/services_func/Trade.java:29` | Split-brain trần vàng (`LIMIT_GOLD = 200B` vs `GiftCodeService:53` & `Trade:29` = `2B`). `addGold(int)`/`subGold(int)` thu hẹp từ `long` và không chặn âm. Chibi (`typeChibi == 0`) cộng vàng **2 lần** mà không check `gold + 2*qty <= LIMIT_GOLD`. Item `457` cộng dồn `99,999`/ô (`InventoryService.java:848-864`). | Đổi `addGold(long)`/`subGold(long)` có `Math.max(0, ...)` và `Math.min(LIMIT_GOLD, ...)`. Check `int mult = (isChibi && typeChibi == 0) ? 2 : 1; long next = player.inventory.gold + (long) item.quantity * mult;`. Đồng bộ cap GiftCode theo `Inventory.LIMIT_GOLD`. Cân nhắc giới hạn stack `457` (hoặc giữ `99,999` khi đã có kiểm soát giao dịch/thuế). |
| **P0-7** | **HIGH** | `src/player/NPoint.java:145,360,399,586,628,1146,1341`, `:1227-1230`, `:961` | `tlGold` **100% write-only** (không nơi nào đọc!). Option `156` lệch nghĩa giữa SQL (`"Cộng dồn 1% sức đánh..."`) và code (`tlGold`). `setClothes.gohan == 5` cộng `tlGold` nằm nhầm trong `setDame()` (`:1146`). `tlSexyDame` cộng **2 lần** (`:1227-1230`). `setMpMax()` (`:961`) nhân `this.mpMax` cũ thay vì biến local `mpMax`. | Xóa dòng trùng `tlSexyDame`; sửa `this.mpMax` → `mpMax` tại `:961`; tách `case 156` khỏi `tlGold`; chuyển `gohan == 5` sang `setPoint()`/`calPoint()`; nối `tlGold` vào `Mob.getItemMobReward()` (xem Mục 5.3). |
| **P0-8** | **MEDIUM** | `src/combine/CheTaoTrangBiThienSu.java:154, 163` | Kiểm tra `itemManh.quantity >= 5` nhưng trừ **`99`**. | Đồng bộ kiểm tra `itemManh.quantity >= 99` (hoặc hằng `REQUIRED_MANH_TS = 99`). |
| **P0-9** | **HIGH** | `src/services/ItemService.java:721-737` | **Lệch tỉ lệ SKH `4.11×`:** `randTempItemKichHoat()` dùng chuỗi `if/else if Util.isTrue(23,100)` khiến trọng số thực tế là **Rada `10.00%`, Áo `12.27%`, Quần `15.94%`, Găng `20.70%`, Giày `41.09%`** (thay vì đều `20%`). | Thay bằng 1 lần roll `int r = Util.nextInt(100);` ánh xạ đều 5 loại `20%` mỗi món (0–19, 20–39, 40–59, 60–79, 80–99) — giảm mạnh số rương/giờ farm trung bình. |
| **P0-10** | **HIGH** | `src/mob/Mob.java:817, 841, 879, 930` | **Cắt phần nguyên `(int)` làm mất buff:** `:817` `(int)(1 * 1.15) == 1` → **Cỏ 4 lá = `0%` hiệu quả** cho `1634` (`Capsule Vỡ`) tại `isMapUpSKH` (và `:841` tương tự ở `isMapRiengTu`). `:879, 930` `(int) tileDrop` cắt `4.5 → 4` (**`-11.11%`** khi có Cỏ 4 lá + Gohan 5p) và `5.4 → 5` (**`-7.41%`** ở max opt `236`). | Đổi sang xác suất số thực hoặc nhân mẫu số lên `100×`: `Util.isTrue((int) Math.round(tileDrop * 100.0), 999_900)` (và `(int) Math.round(baseTileDrop * 115)` trên `999_900` cho `1634`). |

---

## 3. Kết Quả Mô Phỏng Kinh Tế 90 Ngày (`sim-economy` `#125`)

Giả định quần thể **100 người chơi** (`70 F2P / 25 Dolphin / 5 Whale`), seeded RNG `20261225`, quy đổi thanh khoản tổng `Liq37M = Gold + TV * 37,000,000`.

| Kịch bản | Ngày 15 `Liq37M` | Ngày 90 Gold | Ngày 90 TV (`457`) | Ngày 90 Gem | Ngày 90 `Liq37M` | Tỉ lệ `D90 / D15` (Gold / TV / Gem / `Liq37M`) |
|---|---:|---:|---:|---:|---:|---:|
| **S1 — Đã vá P0 (Baseline)** | `0.655T` | `1,355.5B` | `24,830` | `743,500` | `2.274T` | `3.21x / 3.94x / 2.90x / 3.47x` |
| **S2 — Draft `#120` chưa cân chỉnh** | `0.477T` | `1,109.1B` | `780` | `24,500` | `1.138T` | `2.88x / 0.32x / 0.15x / 2.38x` |
| **S2b — Cân chỉnh (`Calibrated Target`)** | `0.523T` | `522.4B` | `7,645` | `267,100` | `0.805T` | **`1.41x / 1.87x / 1.34x / 1.54x`** |
| **S3 — Không vá P0 (Exploit)** | `50.720T` | `1,355.5B` | `8,124,830` | `743,500` | **`302.667T`** | `3.21x / 5.99x / 2.90x / 5.97x` |

### Phân tích quyết định cân bằng
1. **Rủi ro sống còn nếu chưa vá P0 (`S3`):** Chỉ cần `5%` TV bán qua bug `500M` + **1 vòng lặp exploit ký gửi `100K → 90K TV`/ngày toàn server**, tổng cung thanh khoản đạt **`302.7T`** @`37M` (gấp **>133×** Baseline; nếu tính @`500M` đạt **`4.05 triệu tỷ`**!).
2. **Lỗi Over-Sink ở Draft `#120` (`S2`):** Chi phí Chuyển sinh thô (`520B` vàng) + Đệ tử 2.0 (`850 TV`) + Chợ Đen rút cạn Dolphin và Whale về `0` TV/Gem (`0.32x / 0.15x` — giảm phát cực đoan), trong khi vàng thô vẫn phình `2.88x`.
3. **Mục tiêu CHÍNH THỨC (`S2b Calibrated`):** Chuyển `CS1–CS3` sang rút **vàng thô (`5B / 12B / 25B`)**, giảm chi phí Tiến hóa Đệ tử xuống **`40 / 100 / 200 TV`**, điều chỉnh tồn kho Chợ Đen cuối tuần → đạt tăng trưởng lành mạnh **`1.41x` Gold / `1.87x` TV / `1.34x` Gem / `1.54x` Liq37M** với **cả 3 nhóm đều dư tài nguyên ở Ngày 90**:
   - **F2P:** `4.58B` vàng / `50` TV / `1,180` Gem
   - **Dolphin:** `6.79B` vàng / `96` TV / `3,280` Gem
   - **Whale:** `6.40B` vàng / `356` TV / `20,500` Gem

---

## 4. Thiết kế Pity & Đổi Mảnh cho SKH / `Set Thần Hủy Diệt (251–254)`

### 4.1 Bảng Monte-Carlo (`N = 20,000` người chơi mô phỏng, `#125`)
Số rương SKH cần mở để hoàn thành đủ **5 món `Set Thần Hủy Diệt` (`opt 251`)**:

| Kịch bản | Trung bình (`Mean`) | `P50` | `P90` | `P99` | Kiểm chứng giải tích |
|---|---:|---:|---:|---:|---:|
| (a) Ngẫu nhiên đều `20%`, tỉ lệ set `12%`, không pity | `95.05` | `85` | `160` | `254` | `95.14` |
| (a') Ngẫu nhiên lệch (`randTemp` lỗi cũ), `12%`, không pity | `132.61` | `114` | `236` | `411` | — |
| (a'') Ngẫu nhiên lệch (`randTemp` lỗi cũ), `10%` (`randomSKHId`) | `160.13` | `137` | `286` | `501` | — |
| (b) **Chọn món (`OpenSKH`), `12%`, không pity** | **`41.85`** | **`39`** | **`65`** | **`93`** | `41.67` |
| (c) **Chọn món + Pity `25`** | **`39.81`** | **`38`** | **`60`** | **`79`** | — |
| (d0) Chọn món + Pity `15` (không đổi mảnh) | `35.62` | `35` | `50` | `62` | — |
| (d1) Chọn món + Pity `15` + Đổi mảnh **`10:1`** (mọi món non-251) | `23.66` | `23` | `32` | `32` | Trần cứng `32` |
| (d2) **Chọn món + Pity `15` + Đổi mảnh `25:1` (mọi món non-251)** | **`30.94`** | **`29`** | **`41`** | **`52`** | — |
| (d3) Ngẫu nhiên đều + Pity `15` + Đổi mảnh trùng `10:1` | `73.71` | `72` | `109` | `137` | — |

**Thời gian cày quái `isMapUpSKH` (`2,000 kills/giờ`, `10%` THD):**
- Không buff (`2/9999`): `2.50h`/món → **`400.3h`** đủ 5 món (lỗi lệch hiện tại) vs `285.4h` (sau khi sửa đều `20%`).
- Cỏ 4 lá **hoặc** Gohan 5p (`3/9999`): `1.67h`/món → **`266.9h`** lệch / `190.3h` đều.
- Cỏ 4 lá **+** Gohan 5p (`4/9999`, mất `-11.11%` do cắt `int`): `1.25h`/món → **`200.1h`** lệch / `142.7h` đều.
- Đủ bộ + max opt `236` (`5/9999`, mất `-7.41%` do cắt `int`): `1.00h`/món → **`160.1h`** lệch / `114.2h` đều.

### 4.2 Khuyến nghị Triển khai Chính thức
- **Chọn Option `(c) Pity 25`** (bảo toàn giá trị lâu dài, cắt đuôi đen `P99` từ `93 → 79` rương) **HOẶC Option `(d2) Pity 15 + Đổi Mảnh 25:1`** (`Mean 30.94`, `P99 = 52`, thân thiện F2P/Dolphin hơn mà không sập giá như `10:1` trần cứng `32` rương).
- **Schema DB (`InnoDB`):**
```sql
CREATE TABLE IF NOT EXISTS `skh_pity_tracker` (
  `player_id` BIGINT NOT NULL,
  `set_group` VARCHAR(16) NOT NULL DEFAULT 'THD_251',
  `miss_count` INT NOT NULL DEFAULT 0,
  `shard_count` INT NOT NULL DEFAULT 0,
  `total_opened` INT NOT NULL DEFAULT 0,
  `updated_at` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`, `set_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```
- **Luật Atomic:** Khi mở rương `OpenSKH`, nếu ra món thuộc `opt 251` → reset `miss_count = 0`; ngược lại `miss_count++`, cộng `+1 shard_count`. Nếu `miss_count >= PITY_THRESHOLD` (`25` hoặc `15`) → ép ra `opt 251` đúng slot người chơi chọn và reset `miss_count = 0`. Đổi mảnh `25:1` thu phí phụ `2B` vàng (tạo thêm sink vàng thô!). Mọi vật phẩm từ rương giữ `opt 30` hoặc chịu thuế ký gửi động nếu cho phép giao dịch.

---

## 5. Chợ Đen Cuối Tuần + Phí Ký Gửi Động + Hook `tlGold`

### 5.1 Chợ Đen Cuối Tuần (`FEATURE_BLACK_MARKET`)
- **Lịch mở:** Thứ 6 `18:00` → Chủ Nhật `23:59` (UTC+7), bật/tắt tự động qua `feature_flag_schedule` (xem `04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md`) và cờ `EventManager.FEATURE_BLACK_MARKET`.
- **Tiền tệ:** Hỗ trợ **Vàng thô**, **Thỏi vàng (`457`)**, **Ngọc xanh**, và **Hồng ngọc/Ruby** *(tạo sink hồng ngọc đầu tiên vì DB hiện có `0` shop ruby!)*.
- **Vật phẩm dùng dải ID mới `1921–1929`** (tránh tuyệt đối `1930–1960` đã cấp cho Sprint 5):
  - `1921`: Hộp Mảnh ĐTS Cuối Tuần (tự chọn 1× mảnh, **opt `30`**)
  - `1922`: Hộp Bí Kíp Chợ Đen (tỉ lệ công khai: Đá nâng cấp +10 `1960`, Mảnh BT4 `1931`, Hồn BT `934`, Đá xanh lam `935`)
  - `1923`: Rương Tiếp Tế Đệ Tử (nguyên liệu Đệ tử 2.0, **opt `30`**)
- **Tồn kho toàn server (`S2b Tuned Stock`) & Chống đầu cơ:**
  - Mọi món cấp cao từ Chợ Đen **bắt buộc gắn `opt 30` (không giao dịch)** để tiền tệ bị tiêu hủy vĩnh viễn thay vì quay vòng sang người chơi khác.
  - Bảng DB chống race-condition:
```sql
CREATE TABLE IF NOT EXISTS `black_market_stock` (
  `cycle_id` INT NOT NULL,
  `slot_id` TINYINT NOT NULL,
  `item_id` INT NOT NULL,
  `item_qty` INT NOT NULL DEFAULT 1,
  `price_type` TINYINT NOT NULL COMMENT '0=GOLD,1=GEM,2=TV_457,3=RUBY',
  `price_amount` BIGINT NOT NULL,
  `remaining` INT NOT NULL,
  `limit_per_account` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`cycle_id`, `slot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `black_market_purchases` (
  `cycle_id` INT NOT NULL,
  `slot_id` TINYINT NOT NULL,
  `account_id` INT NOT NULL,
  `qty_bought` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`cycle_id`, `slot_id`, `account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```
  - Trừ tồn kho nguyên tử trong **1 transaction**:
    `UPDATE black_market_stock SET remaining = remaining - 1 WHERE cycle_id=? AND slot_id=? AND remaining > 0;`
    Chỉ khi `affectedRows == 1` mới trừ tiền (dùng `long` guard) và giao vật phẩm. Nếu hết slot túi đồ → rollback transaction.

### 5.2 Phí Ký Gửi Động & Thuế Lũy Tiến (Anti-Flip)
Thay thế mức thuế phẳng `10%` ở `ConsignShopService.java:323,327`:
- **Phí đăng bán (thu *sau* khi mọi validation đều hợp lệ; không hoàn nếu tự hủy):**
  - `THOI_VANG`: `max(1, (price_tv + 49) / 50)` (2% làm tròn lên)
  - `GOLD`: `max(1_000_000L, (goldSell * 2L + 99L) / 100L)`
  - `GEM`: `max(10, (gemSell * 2 + 99) / 100)`
- **Thuế bán thành công lũy tiến (trừ từ tiền thực nhận của người bán):**
  - Bậc 1 (`baseTax = 8%`): `0–50 TV` / `0–2B` vàng / `0–1,000` ngọc
  - Bậc 2 (`midTax = 12%`): `51–500 TV` / `2–20B` vàng / `1,001–10,000` ngọc
  - Bậc 3 (`whaleTax = 16%`): `>500 TV` / `>20B` vàng / `>10,000` ngọc
  - Phụ thu đầu cơ: `+2%` cho mỗi món đang treo vượt quá món thứ `5` của cùng tài khoản (**tối đa `22%`**).
- **Công thức tính `long` chống lách thuế chia nhỏ:**
  ```java
  long tax = (gross * taxPct + 99L) / 100L; // ceiling: chia 1 đơn vị vẫn chịu tối thiểu 1 đơn vị thuế
  long net = Math.max(0L, gross - tax);
  ```
- **Giới hạn tốc độ:** Tối đa `10` tin đăng/tài khoản, cooldown hủy tin `30s`, mutex theo `player.id` + `ConsignShopManager`.

### 5.3 Nối `NPoint.tlGold` An Toàn (Zero-Rebuild)
1. Xóa `this.tlGold += 30;` khỏi `NPoint.setDame()` (`NPoint.java:1146`), chuyển sang `setPoint()`/`calPoint()` (trước `setBasePoint()`).
2. Tách `case 156` (`NPoint.java:377, 603`) khỏi `tlGold` (giữ đúng ngữ nghĩa option `156` trong SQL).
3. Chỉ áp dụng tại **`Mob.getItemMobReward()`** (`Mob.java:659, 671, 772, 784, 796`) cho 4 vật phẩm vàng rơi từ quái (`76, 188, 189, 190`):
   ```java
   int effectiveTlGold = Math.min(150, Math.max(0, player.nPoint.tlGold)); // trần cứng +150%
   long boosted = (long) vang * (100L + effectiveTlGold) / 100L;
   int finalVang = (int) Math.min(boosted, 1_000_000L); // trần cứng 1M / lần rơi
   ```
4. **Không** nhân `tlGold` thêm lần nữa ở `Zone.pickItem()` (tránh nhân đôi và exploit vứt vàng ra đất nhặt lại).

---

## 6. Chuyển Sinh / Đột Phá Cảnh Giới (`FEATURE_ASCENSION`)

- **Điều kiện mở:** `player.nPoint.limitPower >= NPoint.MAX_LIMIT` (`12`) VÀ `player.nPoint.power >= 120_000_000_000L` (`NPoint.java:39, 1799`).
- **Cờ live:** `EventManager.FEATURE_ASCENSION = false` (tắt/bật live qua `event_config.properties`).
- **Schema DB (không chạm các cột JSON cũ của bảng `player`):**
```sql
CREATE TABLE IF NOT EXISTS `player_ascension` (
  `player_id` BIGINT NOT NULL,
  `rebirth_level` TINYINT NOT NULL DEFAULT 0,
  `talent_points` INT NOT NULL DEFAULT 0,
  `talent_json` VARCHAR(500) NOT NULL DEFAULT '{}',
  `last_rebirth_at` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 6.1 Các mốc Chuyển Sinh (Chuẩn hóa theo `S2b Calibrated` — không dùng chi phí Over-Sink của `#120`!)

> **Ghi chú cân bằng (`#125`):** Draft `#120` cũ đòi `520B` vàng thô làm `S2` sụp giảm phát TV/Gem (`0.32x/0.15x`). Bảng dưới **chính thức áp dụng định cỡ `S2b`** (`CS1–CS3` rút vàng thô `5B / 12B / 25B` để ghìm lạm phát Gold về `1.41x`, chỉ `CS4–CS5` mở rộng về cuối mùa khi thanh khoản cao).

| Mốc | Yêu cầu SM | Chi phí Sink (`S2b Calibrated`) | Thưởng vĩnh viễn | Điểm Thiên Phú | Xử lý SM sau đột phá |
|---|---:|---|---|---:|---|
| **CS1 — Phá Kén** | `120 Tỷ` | **`5B` vàng thô** + `500` gem | `+2%` trần HP/KI/SĐ gốc | `+2` | Reset về `1.5B` |
| **CS2 — Thức Tỉnh** | `120 Tỷ` | **`12B` vàng thô** + `1,000` gem + `20` nguyên liệu Boss | `+4%` tổng | `+3` (tổng `5`) | Reset về `1.5B` |
| **CS3 — Thần Cảnh** | `120 Tỷ` | **`25B` vàng thô** + `2,000` gem + `50` nguyên liệu Boss | `+6%` tổng, `+1%` crit | `+4` (tổng `9`) | Reset về `1.5B` |
| **CS4 — Hủy Diệt** | `120 Tỷ` | `45B` vàng thô + `4,000` gem + `80` nguyên liệu Boss | `+8%` tổng, `+2%` crit | `+5` (tổng `14`) | Reset về `1.5B` |
| **CS5 — Siêu Việt** | `120 Tỷ` | `75B` vàng thô + `6,000` gem + `120` nguyên liệu Boss | `+10%` tổng, `+3%` crit, **Badge ID `28`** | `+6` (tổng `20`) | Giữ nguyên `120B` |

### 6.2 Quy tắc Bảo toàn, An toàn `int` & Chống Exploit
- **Reset:** `power`, `tiemNang` (trừ CS5), đưa `hpg/mpg/dameg/defg/critg` về mốc khởi đầu cộng thưởng Chuyển sinh.
- **Giữ nguyên 100%:** Toàn bộ trang bị (`itemsBody/Bag/Box`), SKH/ĐTS/BT, kỹ năng & cấp kỹ năng, **tiến độ nhiệm vụ chính** *(chặn farm lặp thưởng `TaskService`!)*, đệ tử, bang hội, danh hiệu.
- **Trần `int`-safe:** Mọi hệ số nhân từ Chuyển sinh/Thiên phú tính bằng **`long`** trong `NPoint.java`, clamp **`Math.min(val, 2_000_000_000L)`** trước khi ép `int` (giữ `147M` khoảng đệm an toàn dưới `2,147,483,647`).

### 6.3 Bảng Thiên Phú Nội Tại (3 Nhánh × 4 Tầng, tối đa `20` điểm)
- **Nhánh Chiến Thần (Công):** `+2%` ST lên Boss/điểm (max `+10%`), `+1%` Xuyên giáp/điểm (max `+5%`), `+2%` ST chí mạng/điểm (max `+10%`), Mở khóa nội tại tầng 4 (ST chuẩn `+3%` khi HP mục tiêu `<30%`).
- **Nhánh Kim Cang (Thủ):** `+2%` HP tối đa/điểm (max `+10%`), `+1%` Giảm ST nhận/điểm (max `+5%`), `+3%` Hồi phục HP/KI mỗi 30s/điểm (max `+15%`), Tầng 4 (miễn chết 1 lần/180s trong PvE, hồi `15%` HP).
- **Nhánh Tài Phú (Kinh tế & Tiện ích):** `+10%` `tlGold`/điểm (max `+50%`), `+5%` TNSM/điểm (max `+25%`), `+2%` Tiết kiệm Oxy Map `197`/điểm (max `+10%`), Tầng 4 (`-15%` phí tiêu hao đậu thần).
- **Tẩy điểm (Respec Sink):** `500` ngọc + `5`×`457`/lần (cooldown `24h`).

---

## 7. Đệ Tử 2.0 (`FEATURE_PET_2_0` & Hoàn thiện BT4)

### 7.1 Kiến trúc có sẵn trong Codebase (Zero-Rebuild Ready)
- `PetService.java:477`: `typePet`: `0=Thường, 1=Mabư, 2=Uub, 3=Kid Beer, 4=Kid Jiren, 5=Đệ Black Goku`.
- `PetService.java:487-493`: `itemsBody` đã có **`7` slot** (`typePet 0/1`) và **`9` slot** (`typePet 2/3/4/5`) — slot **`7–8`** đã được lưu/nạp tại `PlayerDAO.java:744-767`.
- `PetService.java:495-498`: `pet.playerSkill.skills` đã cấp phát **`7` slot** (`1` chiêu + `6` trống), nhưng `Pet.updatePower()` (`Pet.java:994-1018`) chỉ mở slot `0..4` (**5 kỹ năng**). Slot **`5–6`** hoàn toàn rảnh và đã được persist tại `PlayerDAO.java:770-782`.

### 7.2 Bắt buộc sửa nối dây Bông tai Porata cấp 4 (`HOP_THE_PORATA4 = 11`)
> **Sửa lỗi va chạm từ `#120` → `#124`:** `src/consts/ConstPlayer.java:23` **đã định nghĩa `HOP_THE_GOGETA = 10`**. Do đó **`HOP_THE_PORATA4` bắt buộc là `11`**.

Danh sách file cần chạm khi bật `FEATURE_BT4` / `FEATURE_PET_2_0`:
1. `src/consts/ConstPlayer.java:23+`: thêm `public static final byte HOP_THE_PORATA4 = 11;`
2. `src/services_func/UseItem.java:1910-1916`: thay `usePorata3(pl)` trong `usePorata4(pl)` bằng `pl.pet.fusion4(true)`.
3. `src/player/Pet.java`: thêm `fusion4(boolean porata)` theo mẫu `fusion3` (`:226-246`).
4. `src/player/NPoint.java`:
   - `:420-446`: đọc `item 1930` khi `typeFusion == ConstPlayer.HOP_THE_PORATA4` (fix lỗi hiện tại không kích hoạt option đã mở của BT4!).
   - `:826-840, 974-990, 1105-1120`: bổ sung `HOP_THE_PORATA4` vào điều kiện thưởng hợp thể pet `typePet 1..5`.
5. `src/player/Player.java:874, 902-915, 928, 959-972, 988, 1019-1032`: thêm nhánh hiển thị/hợp thể cho `HOP_THE_PORATA4`.

### 7.3 Schema DB `pet_evolution`
```sql
CREATE TABLE IF NOT EXISTS `pet_evolution` (
  `player_id` BIGINT NOT NULL,
  `evo_tier` TINYINT NOT NULL DEFAULT 0,
  `bond_exp` INT NOT NULL DEFAULT 0,
  `bond_level` TINYINT NOT NULL DEFAULT 1,
  `awake_skill_idx` TINYINT NOT NULL DEFAULT 4,
  `awake_level` TINYINT NOT NULL DEFAULT 0,
  `daily_bond_exp` INT NOT NULL DEFAULT 0,
  `daily_reset_ymd` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 7.4 Ba Trụ Cột Đệ Tử 2.0 (Định cỡ `S2b Calibrated`)
1. **Tiến Hóa Đệ Tử (`evo_tier` `0 → 3`, giữ nguyên skin `typePet`):**
   | Bậc | Yêu cầu SM Đệ | Chi phí (`S2b Calibrated`) | Thưởng chỉ số (`int`-safe, cap `2B`) | Mở khóa |
   |---|---:|---|---|---|
   | **Tier 1** | `40B` | **`40` TV** + `1,000` gem + `50` Hồn BT (`934`) | `+8%` HP/KI/SĐ (đánh & hợp thể) | Mở slot `7–8` cho cả pet cũ `typePet 0/1`! |
   | **Tier 2** | `80B` | **`100` TV** + `2,500` gem + `120` Hồn BT (`934`) | `+16%` HP/KI/SĐ | Giảm `15%` tiêu hao thể lực |
   | **Tier 3** | `120B` | **`200` TV** + `5,000` gem + `250` Hồn BT (`934`) | `+25%` HP/KI/SĐ | Mở trần thức tỉnh chiêu 5 lên Lv5 |
2. **Duyên Phận / Bond (`bond_level` `1 → 10`):**
   - Tăng `bond_exp` khi cùng đánh quái/boss, xin đậu thần (`Pet.askPea()`, `Pet.java:589`), hoàn thành nhiệm vụ ngày (**giới hạn `500 exp/ngày`** chống auto/macro).
   - Mốc thưởng: **Lv3** `-10%` tụt stamina; **Lv5** `+5%` bonus hợp thể; **Lv8** chia sẻ `50%` `tlGold` của sư phụ khi tách hợp thể; **Lv10** `+10%` bonus hợp thể + tự hồi sinh 1 lần/`5` phút trong PvE.
3. **Trang Bị Slot `7–8` & Thức Tỉnh Kỹ Năng (Slot `0–4` + Slot `5` dự trữ):**
   - **Slot `7–8` (`item_template 1924–1929`):** Vòng cổ / Cổ vật Đệ tử (giới hạn opt tối đa `+15%` HP/KI/SĐ, `+5%` crit; mặc định `opt 30` hoặc chịu thuế ký gửi động).
   - **Thức tỉnh chiêu 5 (`awake_level` `1 → 5`):** Cường hóa `SUPER_KAME / MA_PHONG_BA / LIEN_HOAN_CHUONG` (`Pet.java:1101-1120`): `-6%` cooldown/cấp và `+5%` ST/cấp. **Không xóa/roll lại kỹ năng khi nâng cấp thất bại.**
   - **Aura thụ động (Slot index `5`):** Tận dụng slot thứ 6 đã cấp phát sẵn (`PetService.java:496`) để chạy aura kích hoạt phía server — **không cần icon kỹ năng mới trên Client (Zero-Rebuild)**.

---

## 8. Lộ trình Triển khai & Checklist Kiểm thử

### 8.1 Thứ tự Rollout (Tôn trọng mở khóa từng đợt)
1. **Sprint 6 — Phase 0 (Bắt buộc trước):** Áp dụng P0-1..P0-10 + chạy lại mục 3 `scripts/sprint5_expansion_all.sql` + đồng bộ `tile_map_data/{193,195,196}` sang `New/`.
2. **Sprint 6–7 — Chợ Đen & `tlGold`:** Bật `FEATURE_BLACK_MARKET` (chỉ cuối tuần qua `feature_flag_schedule`) + thuế ký gửi động + `skh_pity_tracker` (`Pity 25` hoặc `Pity 15 + 25:1`).
3. **Sprint 7–8 — Đệ tử 2.0 & BT4:** Thêm `HOP_THE_PORATA4 = 11`, bật `FEATURE_BT4` trước, sau đó mở `FEATURE_PET_2_0` (cỡ `S2b`).
4. **Sprint 8–9 — Chuyển sinh / Cảnh giới:** Bật `FEATURE_ASCENSION` (CS1–CS3 mở trước ở Sprint 8, CS4–CS5 mở sau khi đo lại chỉ số D30).

### 8.2 Checklist Nghiệm thu (Smoke Test / Build Gate)
- [ ] **Exploit regression:** Thử mua đồ ký gửi `100K` vàng → kiểm tra người bán nhận đúng **vàng** (không phải TV); thử gửi packet `cmd 7` bán `457` → chỉ nhận `37M`/thỏi; thử bán `x100` `457` → không tràn `int`, bị chặn khi vượt `200B`.
- [ ] **Ruby dupe check:** `ShopService` từ chối mua khi `ruby < price` kể cả khi `gem` lớn; `TANG_NGOC_HONG` trừ đúng `ruby`.
- [ ] **SQL safety:** Tắt đột ngột JVM giữa `ConsignShopManager.save()` → không mất dữ liệu bảng `shop_ky_gui`; JSON option chứa dấu nháy `'` không lỗi cú pháp.
- [ ] **SKH fairness:** Chạy unit test `100,000` mẫu `randTempItemKichHoat()` → cả 5 loại nằm trong `19.3% – 20.7%`; kiểm tra Cỏ 4 lá tăng thực tế drop `1634` và SKH.
- [ ] **BT4 & Đệ tử 2.0:** Hợp thể `item 1930` set đúng `typeFusion = 11`, cộng đúng option BT4 và không xung đột Gogeta (`10`).
- [ ] **Ascension safety:** Chuyển sinh CS1–CS5 không reset nhiệm vụ chính, `hpMax/mpMax/dame` luôn `<= 2_000_000_000`, tắt `FEATURE_ASCENSION` đóng menu ngay mà không cần restart.
- [ ] **Build gate:** `javac` sạch `0 Error(s)`, verify encoding UTF-8 (no BOM) trên mọi file SQL/Java/MD.
