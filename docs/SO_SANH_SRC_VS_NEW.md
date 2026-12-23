# Bảng So Sánh Chi Tiết: `SRCGAME` (Hiện Tại) vs `SRCGAME/New`

> **Kết luận ngắn:** `New/` là nhánh **cũ hơn** `SRCGAME/src` hiện tại ở hầu hết tính năng game (thiếu toàn bộ Sprint 1–4, Anti-DDoS, HTTP Bridge, Boss/Phó bản mới). Tuy nhiên `New/` có **gói nâng cấp Live Toggle 22 cờ sự kiện + thu hồi Boss/NPC nóng + giao diện Desktop Panel 2 nhóm + 4 bản vá bug nhỏ + đầy đủ `data/` đồ họa (560 MB)** rất đáng **nhặt chọn lọc** (tuyệt đối **không chép đè**).

---

## 1. So Sánh Tổng Quan Theo Hạng Mục

| Hạng mục | `SRCGAME` (hiện tại) | `SRCGAME/New` | Đánh giá |
| :--- | :--- | :--- | :--- |
| **Boss / Sự kiện / Phó bản mới** | Có thêm **18 file mới** (Sprint 2–3: Heeters, Red Ribbon, Janemba, Dark King Fu, SSJ Broly, Fu Ngục Tù, Goku Santa, ChiChi Tuần Lộc, Thỏ Đại Ca, Giải Cứu Mị Nương…) | **0 file mới** (giống hệt `ievent/`, `mob_bigboss/`, `minigame/`, `boss_con_duong_ran_doc/`) | **`SRCGAME` vượt trội** |
| **Quản lý bật/tắt Sự Kiện** | **7 cờ** (`event_config.properties`), `ensureActiveEventsInitialized()` chỉ init 1 lần | **22 cờ** (`12 SEASONAL` + `10 ACTIVITY`), `EventManager.syncRuntime()` bật là spawn, **tắt là thu hồi & xóa Boss nóng** | **`New/` hơn — NÊN nhặt** |
| **Ẩn/chặn NPC & Drop theo cờ SK** | Rơi đồ ăn vặt `1798–1802` & `1612` quanh năm không cờ; NPC sự kiện không tự ẩn khi tắt cờ | `NpcManager` ẩn động NPC; `Bill`, `ChiChi`, `LyTieuNuong`, `QuyLaoKame`, `Tapion`, `Shenron_Service`, `Service`, `UseItem`, `Mob` đều kiểm tra cờ | **`New/` hơn — NÊN nhặt** |
| **Desktop Admin Panel** | `BadgesEventsView` phẳng 1 danh sách 7 sự kiện | Tách **2 nhóm `SEASONAL` / `ACTIVITY`**, `JScrollPane`, bộ đếm `X / Y`, nút **Bật tất cả** & **Tắt lễ hội** | **`New/` hơn — NÊN nhặt** |
| **NPC / Combine / Shop / Skill / Item / Bot** | Đầy đủ bản mới (Đệ Black Goku, 120 Tỷ, Set +10, bỏ chờ 24h, WHIS/Granola/Myuu…) | **0 file mới** (`shop/`, `shop_ky_gui/`, `task/`, `player_badges/`, `item/`, `skill/`, `Bot/`, `daily_Giftcode/`, `radar/` giống hệt 100%) | **`SRCGAME` vượt trội** |
| **Bảo mật & Web Admin Bridge** | Có **`AntiDdosGuard.java`** (824L), HTTP Bridge port `18080`, API `ddos_*`, `account_notify_topup`, CMD `120` link web động & list Boss live | **Thiếu toàn bộ** (`0` Anti-DDoS, `0` HTTP Bridge, `0` CMD 120) | **`SRCGAME` vượt trội** |
| **Nhiệm vụ chính tuyến & Bò Mộng** | Vá NV `21`, `25–28`, chốt chặn & sẵn hook **NV 29–35** (10k–20k quái), vá nhận lặp `AchievementService` | Bản cũ (chỉ tới NV 28, thiếu thưởng & còn bug thoại `null`) | **`SRCGAME` vượt trội** |
| **Ổn định / Thread-safe / Bug nhỏ** | `BossManager.bosses` là `ArrayList`; `UseItem` NPE item `1505` & typo `1789`; `NgocRongNamecService` xóa xuôi | `CopyOnWriteArrayList`, `Math.max(10L, sleep)`, fix NPE `1505`, sửa `1798`, `Event.createNpc` chống trùng, `NgocRongNamecService.syncEventState` | **`New/` hơn — NÊN nhặt** |
| **Database / SQL (`database team2026.sql`)** | **42 bảng** (có thêm `web_event_state` + dữ liệu diễn đàn `posts` mới hơn) | **41 bảng** — trùng **100% nội dung** `sql/database team2026.sql` (chỉ khác CRLF/LF, `0` bảng/template mới) | **Ngang nhau** |
| **Tài nguyên đồ họa (`data/`)** | **519 file (0.52 MB)** — chỉ có `effdata`, `map`, `update_data` | **73.233 file (560.54 MB)** — có thêm **+72.714 file** (`icon`, `res`, `item_bg_temp`, `img_by_name`, `effect`, `mob`) | **`New/` đầy đủ hơn** *(dùng local, không push Git)* |

---

## 2. Chi Tiết Những Gì CHỈ CÓ Ở `New/` (Đáng Nhặt Chọn Lọc)

### A. 15 cờ sự kiện mới (`New/src/event/EventManager.java` & `New/src/server/webadmin/WebAdminCodec.java`)
- **Nhóm Lễ hội / Mùa (`SEASONAL` — thêm 5 cờ, tổng 12):**
  - `SUMMER_EVENT` — Sự kiện Hè & Thiếu Nhi (`XeNuocMia`, `ChiChi`, 20 Boss `MAT_TROI`, drop Khúc mía `1612`)
  - `VU_LAN_FOOD_EVENT` — Lễ Vu Lan / Thức ăn cho Thần (`Bill` đổi phiếu ăn, `UseItem.ThucAnChoThan`, drop đồ ăn vặt `1798–1802`)
  - `VALENTINE_EVENT` — Sự kiện Valentine (chặn/mở gói quà item `1505`, `1507`, `1508`, `1509`)
  - `KOL_QUEST_EVENT` — Nhiệm vụ & quà KOL (`QuyLaoKame`, drop Doanh Trại)
  - `FREE_GEM_DAILY_EVENT` — Đánh quái nhận ngọc miễn phí mỗi ngày (`Service.sendDanhQuaiNhanNgoc`, `Mob.java`)
- **Nhóm Hoạt động khung giờ (`ACTIVITY` — thêm 10 cờ):**
  - `BLACK_BALL_WAR` · `MABU_12H_EVENT` · `MABU_14H_EVENT` · `GOLDEN_FRIEZA_21H` · `HIRUDEGARN_EVENT` (`Tapion`) · `NGOC_RONG_NAMEC` · `SHENRON_EVENT` (`Shenron_Service`) · `MARTIAL_ARTS_TOURNAMENT` · `MINIGAME_LUCKY` (`LyTieuNuong`) · `MINI_BOSS_EVENT` (`AN_TROM` x5, `O_DO1` x5, `SOI_HEC_QUYN1` x2)

### B. Cơ chế Live Runtime & Vá lỗi kỹ thuật
| File nguồn trong `New/` | Nội dung đáng nhặt |
| :--- | :--- |
| `New/src/event/EventManager.java` | `syncRuntime()` + `dismissManagerBosses()`, `dismissMatchingBosses()`, `dismissSingleBoss()`, `exitAndRemoveBoss()` |
| `New/src/event/Event.java` | `createNpc()` kiểm tra null & chống thêm trùng NPC khi sync lại |
| `New/src/event/VuaHung.java`, `NoiBanh.java`, `XeNuocMia.java` | Guard cờ sự kiện tắt *(chỉ nhặt guard, không đè phần nấu Bánh Trung Thu ở `src/NoiBanh.java`)* |
| `New/src/boss/Boss_Manager/BossManager.java` | `CopyOnWriteArrayList<>` cho `bosses` + `Thread.sleep(Math.max(10L, sleep))` |
| `New/src/services_dungeon/NgocRongNamecService.java` | `syncEventState(boolean)` + bounds-check + duyệt ngược khi xóa `zone.items` |
| `New/src/map/service/NpcManager.java` | Ẩn động NPC sự kiện khi cờ đang tắt (`HUNG_VUONG`, `NOI_BANH`, `XE_NUOC_MIA`, `CHI_CHI`, `DUONG_TANG`) |
| `New/src/server/panel/BadgesEventsView.java` | UI Desktop Panel 2 nhóm `SEASONAL` / `ACTIVITY`, `JScrollPane`, bộ đếm `X / Y`, nút **Bật tất cả** & **Tắt lễ hội** |
| `New/src/services_func/UseItem.java` | Fix NPE `(gm != null ? gm.quantity : 0)` ở item `1505`; sửa typo ID `1789` → **`1798`** trong `ThucAnChoThan` |

### C. Kho tài nguyên đồ họa (`New/data/` vs `data/`)
Toàn bộ **519 file chung** (`effdata`: 152, `map`: 361, `update_data`: 6) trùng SHA-256 100%. Riêng `New/data/` có thêm **72.714 file (560.02 MB)**:

| Thư mục chỉ có ở `New/data/` | Số file | Dung lượng |
| :--- | :---: | :---: |
| `icon/` (`x1`–`x4`) | `64.443` | `265.35 MB` |
| `res/` (`x1`–`x4`) | `4.308` | `54.13 MB` |
| `item_bg_temp/` (`x1`–`x4`) | `1.816` | `32.61 MB` |
| `img_by_name/` (`x1`–`x4`) | `1.154` | `140.19 MB` |
| `effect/` (`x1`–`x4`) | `557` | `28.65 MB` |
| `mob/` (`x1`–`x4` + `mob.rar`) | `436` | `39.08 MB` |

---

## 3. Chi Tiết Những Gì CHỈ CÓ Ở `SRCGAME` Hiện Tại (TUYỆT ĐỐI KHÔNG GHI ĐÈ)

- **Boss & Phó bản Sprint 2–3 (18 file Java chỉ có ở `src/`):** `SSJBroly`, `FuNgucTu`, `BossJanemba`, `DarkKingFu`, `GokuSanta`, `ChiChiTuanLoc`, `ThoDaiCa`, `TuongGiuThanh`, `ChuaTeThanhCo`, cụm `heeters/*`, cụm `red_ribbon/*`, `GiaiCuuMiNuong` (`map/phoban/GiaiCuuMiNuong.java`).
- **Nội dung Gameplay mới hơn:**
  - `Cumber` 3 dạng (có `CUMBER_OOZARU`), `Baby` 3 dạng map `166` rơi Thỏi vàng `457`, `NguyetThan`/`NhatThan` yêu cầu Kiếm Gỗ `1304` & rơi `1276`/`1277`.
  - Đệ Black Goku (`typePet == 5`), giới hạn 120 Tỷ, Full Set +10, bỏ chờ 24h, `DaiThienSu`/`Whis`, `ToriBot`, `GranolaNpc` (`76`), `ONG_GIA_NOEL` (`78`), `CAY_THONG_NOEL` (`79`).
  - `NoiBanh.java` nấu Bánh Trung Thu + check đủ nguyên liệu/ô trống túi; `ItemMapService.java` check Tất Giáng Sinh `649` khi nhặt Hộp quà `648`; `BlackBallWarService.java` fix đúng `xDame` (bản `New/` còn lỗi copy-paste từ `xHPKI`).
  - `TaskService.java` vá NV `21`, `25–28`, chốt chặn & sẵn hook **NV 29–35**; `AchievementService.java` vá nhận lặp `canReward`.
- **Hạ tầng, Bảo mật & Web Admin:**
  - `AntiDdosGuard.java` (824L) và toàn bộ hook ở `Collector`, `MessageSendCollect`, `Network`, `Session`.
  - `WebAdminServer.startLocalBridge()` (HTTP port `18080`), 6 API `ddos_*`, `account_notify_topup`, CMD `120` dynamic web link & list Boss live, `Map.java` null/bounds guard `tileMap`.
  - `EventDAO.java` guard thiếu bảng `event`, `beardev.java` guard `taskMain.index`.

---

## 4. Khuyến Nghị Hành Động

| Nhóm | Khuyến nghị | Lý do |
| :--- | :--- | :--- |
| **Gói 15 cờ sự kiện mới + `syncRuntime()` + ẩn NPC/drop** | **NÊN port chọn lọc** | Tắt/bật nóng mọi sự kiện, thu hồi Boss ngay, chặn luôn lỗi 4 món ăn vặt `1798–1802`/`1612` rơi quanh năm |
| **4 bản vá bug (`BossManager`, `Event`, `UseItem`, `NgocRongNamecService`)** | **NÊN port ngay** | Tránh crash `ConcurrentModificationException`, NPE item `1505`, crash sleep âm, sửa typo `1789 → 1798` |
| **Desktop Panel `BadgesEventsView`** | **NÊN port kèm gói 22 cờ** | Quản lý 2 nhóm `SEASONAL` / `ACTIVITY` rõ ràng hơn |
| **`MapService.isMapCadic` (`>= 165`)** | **KHÔNG port** | Dễ bắt nhầm map `>= 166` (Phòng thí nghiệm Myuu…) |
| **`Tapion` điều kiện giờ `1h–23h` & `NoiBanh` cũ & `BlackBallWarService` cũ** | **KHÔNG port** | Là bản regression làm hỏng bản fix hiện tại của `src/` |
| **`New/data/` (560 MB)** | **Chỉ copy dùng local nếu cần icon** | Tuyệt đối không commit/push lên Git |
| **Chép đè `New/src/` lên `src/`** | **TUYỆT ĐỐI KHÔNG** | Mất toàn bộ Sprint 1–4, Anti-DDoS và HTTP Bridge |
