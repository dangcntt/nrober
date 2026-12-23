# Lộ Trình Triển Khai Server vs Client (Đối Chiếu 20 Bài `nrobang.xyz`)

> **Quy tắc bất biến:** Trong toàn bộ Sprint 1 và Patch 1.1, **KHÔNG chạm vào `Client/` hoặc `web/`**. Tất cả thay đổi bên dưới là 100% Server-side Java + SQL patch idempotent.

---

## Phần 1 — ĐÃ XONG (Sprint 1 + Patch 1.1 — 100% Server-side)

### 1.1. Đệ tử mới & Map / NPC
- [x] Fix `MapService.isMapCadic(mapId)` từ `>= 165` → `== 165` (`src/map/service/MapService.java`) — chặn farm Kilis tràn sang map `166, 183–185`.
- [x] Fix giờ mở `Tapion` thành `15h` và `22h` (`src/npc_list/Tapion.java`).
- [x] Fix NPE & gọi nhầm `createKidBeerPet` trong `changeJirenPet`, nâng stat Uub / Kid Beer / Kid Jiren lên `800k HP/KI, 30k SĐ` (`src/services/PetService.java`).
- [x] Thêm **`typePet = 5` (Đệ Black Goku)**: `500k HP/KI, 22k SĐ`, 9 ô đồ, 5 skill ở 40 tỷ, outfit `{550, 551, 552}` / Rose `{553, 551, 552}` (`PetService.java`, `Pet.java`).
- [x] **Patch 1.1:** Đồng bộ `typePet == 5` khi load/lưu DB & lệnh pet:
  - [x] `src/database/beardev.java` (`requiredSize = 9`, `maxSkillCount = 5` cho `typePet` 2/3/4/5).
  - [x] `src/services/Service.java` (mở khóa mô tả kỹ năng ô 5 cho `typePet == 5`).
  - [x] `src/server/Command.java` (cho phép `sach tuyet ky` cho `typePet == 5`).
- [x] Menu **"Tiến hóa Đệ Black"** tại `BaHatMit.java` (Mabư ≥ 70 tỷ + tháo hết đồ đệ + 5 món Thần Linh + 10 Thỏi vàng `457` → Đệ Black 50 tỷ chọn hành tinh).
- [x] Fix `UseItem.java`: thêm `case 1774` (Đệ Black Goku), sửa `case 1795` (Bình hút năng lượng: bắt tháo hết đồ đệ, nhận Mabư ≥ 40 tỷ / Đệ Black / Đệ thường ≥ 40 tỷ + Trứng Mabư đã nở).

### 1.2. Giới hạn Sức Mạnh 120 Tỷ, Hợp thể & Set `+10`
- [x] `NPoint.MAX_LIMIT = 12`: **100 tỷ** (`600k/26.5k/1800/15`), **110 tỷ** (`650k/27k/1850/16`), **120 tỷ** (`700k/28k/1900/17`) (`src/player/NPoint.java`).
- [x] Xóa cộng trùng dame hợp thể `typePet == 3`; Uub/Kid Beer/Jiren **`+35% HP/KI, +25% SĐ`**; Đệ Black **`+25% HP/KI, +20% SĐ`**.
- [x] Set **`+10`** (`SetClothes.isFullPlus10` + `NPoint`): 5 món chính Option `72 >= 10` → **`+5% HP/KI/SĐ`** cho cả sư phụ & đệ tử.
- [x] Nâng cấp vật phẩm `+9 → +10` (`CombineService.MAX_LEVEL_ITEM = 10`, `CombineSystem.java`, `NangCapVatPham.java`: `+8→+9` cần 1 Đá bảo vệ `987`, `+9→+10` cần 2 Đá bảo vệ `987`).
- [x] Bỏ chờ 24h ở `OpenPowerService.openPowerBasic`, cập nhật thoại `QuocVuong.java`, mở `ToSuKaio.java` tới 100 tỷ (limit 10).
- [x] Triển khai `DaiThienSu.java` (map `145`) + submenu `Whis.java` (map `154`): mở 110 tỷ (Whis ≥ 20), 120 tỷ (Whis ≥ 30) cho sư phụ và 100–120 tỷ cho đệ tử (không yêu cầu Whis).
- [x] **Patch 1.1:** Thêm menu map `0` (Làng Aru) → map `145` (Võ Đài Siêu Cấp) trong `src/npc_list/GokuSSJ.java`.
- [x] Chặn 3 điều ước sức mạnh trong `SummonDragon.java` khi `power >= 100 tỷ`.

### 1.3. Boss Baby, Cumber 3 dạng & Vá lỗi Sự kiện
- [x] Baby 3 dạng (`BossesData.java`, `Baby.java`): về `map 166`, `REST_10_M`, tên `Baby / Baby Vegeta / Super Baby`, sửa dame `BABY_3` `30000 → 300000`, drop CT theo dạng (`1785/1786/1788`) + Thỏi vàng `457`.
- [x] `DrMyuu.java`: dịch chuyển `map 20 ↔ 166`.
- [x] Cumber 3 dạng trên `map 155` (`BossesData.java`, `Cumber.java`): sửa thoại Black Goku copy nhầm, thêm dạng giữa `CUMBER_OOZARU` (outfit `{1721, 1722, 1723}`).
- [x] Trung Thu (`NguyetThan.java`, `NhatThan.java`): fix crash drop `2123/2124 → 1276/1277`, bắt buộc Kiếm Gỗ (`1304`) mới gây dame thật và trừ 1 kiếm khi hạ.
- [x] **Patch 1.1:** `src/event/NoiBanh.java` — sửa thiếu check số lượng + ô trống hành trang cho Bánh Dầy/Bánh Chưng, thêm nhánh nấu **Bánh Trung Thu Gà Quay (`890` + 20% `891`)** và **Bánh Trung Thu Hạt Sen (`1313`)** khi `EventManager.TRUNG_THU` bật.
- [x] **Patch 1.1:** `src/mob/Mob.java` — hook drop vật phẩm sự kiện theo cờ `EventManager`:
  - `TRUNG_THU` (4%): `{886, 887, 888, 889, 1312, 1311}`
  - `CHRISTMAS` (5% map tuyết `105–107`, 2% map thường): `{1459, 1460, 1461, 1462, 1463}`
  - `HALLOWEEN` (4%): `{585, 899, 901, 1357}`
  - `INTERNATIONAL_WOMANS_DAY` (4%): `{1093, 1094, 1095, 1096, 1097}`
- [x] Halloween (`EffectSkill.java`): bỏ comment `removeHalloween` (hết hóa ma vĩnh viễn).
- [x] Noel (`BossesData.java`, `UseItem.java`, `ItemService.java`): xóa thoại phản cảm Ông già Noel, dọn dead code `NoelItemBox`, đăng ký `1869` (Giáp tập luyện cấp 5 — 50%), fix `OpenHopQuaGokuDayVip` (10% vĩnh viễn bỏ option `93`).
- [x] `EventDAO.java`: chặn crash/spam log khi thiếu bảng `nro.event`.
- [x] Giải Ngọc Rồng Sao Đen (`BlackBallWarService.java`, `BlackBallWar.java`): fix `xDame()` gọi nhầm `setHp/setMp`; thêm thưởng bang thắng ở `map 85, zone 0` (chống nhận trùng).

### 1.4. SQL Patch (Chưa tự chạy vào DB)
- [x] `scripts/sprint1_db_patch.sql`: idempotent, tương thích MySQL 8 / MariaDB 10:
  - Map `20` (Vách núi đen): thêm NPC `83` (`Dr. Myuu`) tại `[83,1080,360]`.
  - Map `166` (Phòng thí nghiệm Myuu): thêm NPC `83` (`Dr. Myuu`) tại `[83,240,360]`.
  - Map `0` (Làng Aru): thêm NPC `60` (`GokuSSJ`) tại `[60,720,432]` dẫn sang `map 145` (Võ Đài Siêu Cấp).

> **Lưu ý build:** Máy local chỉ có JDK 11 nên **chưa chạy compile JDK 17** trực tiếp. Khi push lên `main`, build trên VPS bằng JDK 17 (`Clean & Build` trong NetBeans hoặc `javac --release 17` + `jar uf dist/vutrunrobear.jar`).

---

## Phần 2 — TRẠNG THÁI SPRINT 2 (100% Server-side, 0 Chạm Client)

> Tài liệu đối chiếu FE/Client Unity chi tiết: [`docs/FE_CLIENT_UNITY_PLAN.md`](./FE_CLIENT_UNITY_PLAN.md).

| Mã | Hạng mục | Asset / Map sẵn có | Phạm vi công việc chính |
|---|---|---|---|
| `[x] [S2-1]` | **Phó bản Giải cứu Mị Nương** | Đủ 100%: map `153, 183–185`, NPC `47` `GiuMaDauBo`, CT `860/1761`, Sơn Tinh/Thủy Tinh `1763/1764` | Tạo `GiaiCuuMiNuong` + `GiaiCuuMiNuongService`, 3 chặng (`183→184→185`), mở T7/CN tốn 50 Capsule Bang (≥5 thành viên), dâng nước 30s trên võ đài, đồng minh Sơn Tinh/Thủy Tinh |
| `[x] [S2-2]` | **Hoàn thiện sâu các Sự kiện** | Đủ 100% icon: Noel (72/72), Trung Thu (59/59), Black Friday (53/53), Halloween (44/44), 20/10 (26/26), 20/11 (37/37) | - **Noel:** NPC `78/79`, trừ Tất `649` khi nhặt `648`, Rồng Băng 5 điều ước + cooldown 10p, Boss Goku Santa/Chi Chi (map `105–107`)<br>- **Trung Thu:** NPC `41/69`, Boss Thỏ Đại Ca, `UseItem` hộp `1701`/`737`<br>- **Black Friday:** `UseItem` `1747`<br>- **20/10:** `UseItem` `1099`/`1100` |
| `[x] [S2-3]` | **Boss & Danh hiệu trên Map có sẵn** | Map `154` (Bill), `155` (Ngục Tù), `84` (Siêu Thị), mảnh Oozaru `1791–1793`, `data_badges` | - Boss **`SSJBroly`** (part `1705/1710`, map `154`, 2 dạng) rơi mảnh Oozaru `1791–1793` + Thỏi vàng `457`<br>- Boss **`FuNgucTu`** (map `155`, khiên giảm 70% sát thương ở <50% HP) + Danh hiệu **`Kẻ phá Ngục Tù`** (`id=19`, `idEffect=217`) tại `Whis.java`<br>- **`ToriBot.java`**: mở shop `THIEN_SU` / `OSIN` tại Siêu Thị (map `84`), dùng được cả ngoài mùa VIP<br>- **`scripts/sprint2_db_patch.sql`**: waypoints `183→184→185`, NPC `74/78/41/79/69`, danh hiệu `19` |
| `[x] [S2-4]` | **Adapt Chuỗi Boss/Cơ chế lên Map sẵn có** | Map băng `108–110/152`, map `160–163/165/166/151`, `npc_template 76/70/10` | - **Cereal:** Quân đoàn Heeters 4 boss đánh lượt (`HeeterOil → HeeterMaki → HeeterGas → HeeterElec`) + `GranolaNpc` (`76`, map `152/108`) triệu hồi Rồng Cereal 2 sao (`+50% HP/KI/SĐ 60p`)<br>- **Red Ribbon:** `Gamma1`/`Gamma2` (`166`), `CellMax` (`151/165`), `BlackFide` (`151/165`), `DrDrief` đổi CT Xên nhí `1600` / Fide vàng `629` mạnh dần theo `point_sukien1` (tối đa `+20%`)<br>- **Cây Vũ Trụ:** `BossJanemba` (giờ vàng Khe nứt `0/6/12/18h`), `DarkKingFu` (Khiên 3 Hành Tinh ở `75/50/25% HP`, phá x2 dame 10s, thưởng theo sát thương), `Bardock` (`160`) Cây Đậu Vàng (`15p/hạt` max `25`, ăn `+50% HP/KI +5% SĐ 10s`)<br>- **Hướng B (Dọn nợ BE):** `.gitignore` chặn `build/`, `Service.java:1613` (`writeByte(sizeSkill)`), `ServerManager.java:301` (fallback `trathutuoitho.online`), **`scripts/sprint3_db_patch.sql`** (NPC `76` map `152/108`) |

---

## Phần 3 — DANH SÁCH CẦN SỬA BÊN CLIENT (Gửi Sang Máy Build Client)

> Toàn bộ mục dưới đây **KHÔNG làm ở Sprint 1** để tránh conflict với máy build Client.

| # | Nhóm tính năng | Cần bổ sung / sửa bên Client |
|---|---|---|
| 1 | **Giới hạn 120 tỷ & Đồ `+10`** | Map **Cung điện Toàn năng** (`map_template` + `tile_map_data`), item/icon **Đá cấp 10**, hiệu ứng viền ô đồ **`+10`** |
| 2 | **Bông tai cấp 4 (`BT4`)** | Item/icon **BT4**, **Mảnh vỡ BT4**, **Khóa chỉ số**, 3 bộ `part` diện mạo hợp thể cấp 4 (Trái Đất/Namếc/Xayda) |
| 3 | **Võ Đài Siêu Cấp & Đồ Đại Thiên Sứ** | 15 món **Trang bị Đại Thiên Sứ** + 5 **Mảnh ĐTS** (icon + part), **Mảnh Jiren**, 2 bộ `part` Jiren trưởng thành (`Suppressed` / `Limit Breaker`) |
| 4 | **SSJ Broly, Goku UI & Bóng mờ** | Map **Cánh rừng Bill**, `part` **Goku UI Sign** & **Perfected UI**, icon/radar **Thẻ & Mảnh Goku/Jiren**, hiệu ứng aura đổi màu theo cấp thẻ, hệ thống **Bóng mờ (Afterimage)** (Sao đen / Whis / Bí ngô Halloween / Bông tuyết Noel) |
| 5 | **Sự kiện (hạng mục phụ)** | 4 map **Làng Giáng Sinh** mới, **Giáp tập luyện cấp 6**, que diêm/hộp diêm/búa NRO Băng, một số cải trang custom mới (Goku/Chi Chi Áo Dài, Gohan Zombie, Android 18 Noel, Krillin Tuần Lộc) |
| 6 | **Vũ Trụ 6 (NV 43–46)** | 6 map **Vũ Trụ 6**, Xmap nhóm Hủy Diệt, mũi tên chỉ đường nhấp nháy, sprite `Kefla / Caulifla / Kale / Cabba / Fuwa / Oren / Kamin / Kamioren / Hearts`, vòng danh hiệu đổi màu cấp `0 → 5` |
| 7 | **Ma Giới (NV 51–57)** | 7 map **Ma Giới** (dung nham, biển + thanh hơi thở), render **thu nhỏ char & đệ tử**, **3 ô hành trang mới** (Con mắt thứ 3, Danh hiệu Hộ Vệ VT, Thú cưng đệ tử), sprite `Gomah 3 dạng`, `3 Tamagami`, NPC/minigame (câu cá, ghép phù điêu, đoán cốc, bưng khoai) |
