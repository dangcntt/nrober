# Kế Hoạch Thiết Kế Siêu Sự Kiện: "Đại Chiến Thời Không — Ký Ức Tuổi Thơ" (`TIME_RIFT_EVENT`)

> **Trạng thái:** `BACKLOG / CHỜ DUYỆT TRIỂN KHAI` *(chưa code, chưa tạo icon, chưa chạy SQL — lưu sẵn trên Git để tính sau).*
> **Ngày lập:** 23/12/2026
> **Phạm vi ảnh hưởng:** DB MySQL + Java Backend + Bộ 10 Icon PNG (`x1..x4`) + Web Portal (`events_live.php` / `admin/api.php`).
> **Yêu cầu Client:** **0 thay đổi / 0 build lại Client** (PC / Android / iOS / J2ME) — tự tải item & icon mới qua `CMD -67` khi tăng `vsItem` & `vsData`. **Không cần `ALTER TABLE player`**.

---

## 1. Mục Tiêu & Luồng Kỹ Thuật Tổng Thể

```text
[10 Icon Pixel-Art x1..x4 (22001..22010)]
        │  (Client tự tải qua CMD -67 khi vsItem = 10 & vsData = 10)
        ▼
[MySQL DB: item_template 1901..1910 + npc_template 111 + SHOP_TIME_RIFT + forum_posts]
        │
        ▼
[Java BE: EventManager.TIME_RIFT_EVENT (cờ thứ 23)]
  ├── Mob.java ───────────► Rơi 3 Mảnh Ký Ức theo 3 tầng Map (+50% rơi khi Giờ Vàng)
  ├── NPoint.java ────────► Buff Bình Ký Ức (+25% HP/KI/SĐ, +20% TNSM) + Giờ Vàng (x2 TNSM)
  ├── SuGiaThoiKhong.java ► Ghép Hộp, Góp Cổng Thời Không (Coop 1.000đ), Mở Shop Xu Thời Không
  ├── UseItem.java ───────► Mở Hộp thường / Mở có Chìa (Pity 20/20 nổ Rương Hoàng Kim), dùng Bình Ký Ức
  ├── TimeRiftBosses ─────► Boss Hắc Thần Thời Không (3 Phase + Damage Cap) + Mini-Boss Kẻ Cắp Ký Ức
  └── NpcManager & Sync ──► Bật/tắt live tự hiện/ẩn NPC 111 & spawn/thu hồi Boss ngay lập tức
        │
        ▼
[Control Panel Swing + WebAdminServer + Web Portal (trathutuoitho.online)]
  ├── BadgesEventsView + web/admin/api.php ──► Nút bật/tắt live TIME_RIFT_EVENT
  └── web/includes/events_live.php + noel/ ──► Tự đồng bộ thẻ Sự Kiện, Đua Top 1–10 & Bài viết Diễn Đàn
```

### Điểm kỹ thuật an toàn đã kiểm chứng trên Source
1. **Không sửa schema bảng `player`:** Tận dụng 2 biến **chưa dùng nhưng đã lưu/nạp sẵn trong `player.data_event`** (`src/database/beardev.java:1174-1175` & `src/database/PlayerDAO.java:964-965`):
   - `player.event.eventPoint` → Điểm Đua Top sự kiện (tự lên BXH `dua-top.php`).
   - `player.eventPointType5` → Bộ đếm **Pity Bảo Hiểm Nhân Phẩm (`0 → 20`)** khi mở Hộp Ký Ức Có Chìa.
   - `player.eventPointType6` → Tổng điểm **Góp Cổng Thời Không** cá nhân.
2. **An toàn giới hạn byte Client:** `npc_template` hiện có **93** dòng (`max_id = 110 < 127`) → thêm NPC `111` (**Sứ Giả Thời Không**) nằm gọn trong giới hạn `writeByte` của `src/data/DataGame.java:121`. Tăng `vsData` (`9 → 10`) và `vsItem` (`9 → 10`) để Client tự đồng bộ.
3. **Đồng bộ Icon lên VPS bất chấp sparse-checkout:** Lưu 40 file PNG (`22001..22010` × `x1/x2/x3/x4`) tại `scripts/time_rift_icons/x1..x4/` (tracked trên Git) + copy vào `data/icon/x1..x4/` để khi pull trên VPS chạy 1 lệnh là tự copy đủ 40 icon. *(Dải `22001..22019` đã kiểm tra trống hoàn toàn trên `x1..x4`, dưới `maxSmallVersion = 32767`.)*

---

## 2. Thông Số Gameplay & Kinh Tế Chi Tiết

### A. Bộ 10 Vật Phẩm & 10 Icon Pixel-Art Độc Quyền (`item_template 1901–1910`)

| Item ID | Icon ID | Tên vật phẩm | Type | Giao dịch | Mô tả icon & Nguồn kiếm / Công dụng |
|---|---|---|---|---|---|
| `1901` | `22001` | **Bi Ve Huyền Thoại** | `27` | Có | Viên bi thủy tinh 7 màu có lõi xoáy phát sáng. Rơi **4%** từ quái 3 hành tinh cơ bản (Trái Đất, Namek, Xayda) |
| `1902` | `22002` | **Băng Game 4 Nút Cổ** | `27` | Có | Băng NES vàng cổ điển kèm tia sét năng lượng. Rơi **4%** từ quái Nappa, Tương Lai, Cold |
| `1903` | `22003` | **Mảnh Đồng Hồ Thời Không** | `27` | Có | Mảnh bánh răng vàng phát hào quang tím. Rơi **4%** từ quái map cao (`145, 154, 155, 165, 166, 183–185`, Thực vật) + thưởng hoàn thành Phó Bản |
| `1904` | `22004` | **Hộp Ký Ức Tuổi Thơ** | `27` | Không | Rương gỗ viền vàng bọc aura xanh ngọc. Ghép tại NPC `111`: `10 Bi Ve + 10 Băng Game + 5 Mảnh Đồng Hồ` |
| `1905` | `22005` | **Chìa Khóa Thời Không** | `27` | Có | Chìa tinh thể lam-vàng. Rơi từ Mini-Boss **Kẻ Cắp Ký Ức**, Boss **Hắc Thần**, hoặc mua bằng Xu Thời Không |
| `1906` | `22006` | **Rương Ký Ức Hoàng Kim** | `27` | Không | Rương vàng rực đính ngọc đỏ. Nổ chắc chắn **100%** ở mốc Pity `20/20` hoặc thưởng Boss Thế Giới — mở ra **đồ VIP Vĩnh Viễn** |
| `1907` | `22007` | **Xu Thời Không** | `27` | Không | Đồng xu khắc biểu tượng đồng hồ cát. Rơi khi mở Hộp / Boss / Góp Cổng — dùng đổi quà trong **Shop Thời Không** (`SHOP_TIME_RIFT`) |
| `1908` | `22008` | **Bình Ký Ức (Buff 30p)** | `27` | Có | Lọ thuốc tinh thể lam. Dùng bật buff **30 phút**: `+25% HP, +25% KI, +25% SĐ, +20% TNSM` (hiện icon đếm ngược `22008` qua `ItemTime`) |
| `1909` | `22009` | **Vương Miện Thời Không** | `27` | Không | Vương miện vàng tím lấp lánh. Quà **Last-hit Boss Hắc Thần** / đổi mốc VIP — đổi thẳng **1 Rương Hoàng Kim** hoặc **+25 Điểm Đua Top** |
| `1910` | `22010` | **Huy Hiệu Trả Thù Tuổi Thơ** | `27` | Không | Khiên rồng đỏ-vàng độc quyền server. Quà mốc Đua Top / Góp Cổng Top 1 đợt — đổi gói tài nguyên lớn tại NPC `111` |

### B. Cơ Chế Gacha Bảo Hiểm Nhân Phẩm (Pity `20/20`)
- **Mở Hộp Ký Ức thường (`UseItem`):** `+1 Điểm Đua Top`, `1–3 Xu Thời Không`, ngẫu nhiên Bình Ký Ức / Thỏi vàng / Đá bảo vệ / Mảnh Thiên Sứ / Cải trang & Linh thú HSD (`5%` Vĩnh Viễn).
- **Mở Hộp Ký Ức Có Chìa (`1904 + 1905` tại NPC `111`):**
  - `+3 Điểm Đua Top`, `3–6 Xu Thời Không`, tỷ lệ Vĩnh Viễn **x2 (`10%`)**, cộng `+1` vào `player.eventPointType5` (Pity).
  - Nếu nổ Vĩnh Viễn sớm → reset `Pity = 0`.
  - Nếu chạm **`Pity == 20`** → **100% tặng ngay `1 Rương Ký Ức Hoàng Kim (1906)`**, reset `Pity = 0`, bắn thông báo toàn server!

### C. Boss Sự Kiện (`TimeRiftEventManager` — 2 loại Boss)
1. **Hắc Thần Thời Không** (`BossID.HAC_THAN_THOI_KHONG = -950`, xuất hiện tại Đảo Kamê / bản đồ sự kiện, HP `300.000.000`, **Damage Cap `1.500.000` HP/đòn**):
   - **Phase 1 (`100% → 60% HP`):** Cứ mỗi 20s rải 5–8 **Bi Ve / Xu Thời Không** xuống mặt đất quanh Boss.
   - **Phase 2 (`60% → 25% HP` — *Khiên Thời Không*):** Boss bật trạng thái giảm 50% sát thương trong 25s (hoặc phá vỡ khi nhận đủ 30 đòn) — người đánh vỡ khiên nhận nóng **`+10 Điểm Đua Top + 1 Chìa Khóa Thời Không`** + thông báo khu.
   - **Phase 3 (`<25% HP` — *Cuồng Nộ Hồi Ức*):** Khi bị hạ, nổ **20 vật phẩm** khắp khu (`Chìa Khóa`, `Bình Ký Ức`, `Xu Thời Không`, `Hộp Ký Ức`), mọi người chơi gây ≥ `5.000.000` tổng sát thương nhận trực tiếp **Quà Tham Gia** (`1 Chìa Khóa + 5 Xu + 5 Điểm Top`), và người **Last-hit** nhận **`1 Vương Miện Thời Không (1909)` + `15 Điểm Top`** + thông báo toàn server!
2. **Mini-Boss "Kẻ Cắp Ký Ức"** (`BossID.KE_CAP_KY_UC = -951`, 6 con rải rác 3 hành tinh, HP `5.000.000`, Damage Cap `300.000`/đòn): cho tân thủ săn rơi **Chìa Khóa Thời Không (`1905`)**, **Bình Ký Ức (`1908`)** và **3 Mảnh Ký Ức**.

### D. Coop Toàn Server — Cổng Thời Không & Giờ Vàng 30 Phút (`TimeRiftService`)
- Tại NPC **Sứ Giả Thời Không (`111`)**, người chơi góp mảnh (`10 Bi Ve` / `10 Băng Game` / `5 Mảnh Đồng Hồ` = `+5` điểm thanh Cổng + `+2 Điểm Đua Top` + `+2 Xu Thời Không`).
- Khi thanh năng lượng toàn server chạm **`1.000 / 1.000`**:
  - Reset thanh về `0`, bật **`GOLDEN_HOUR` 30 phút toàn server**: **x2 TNSM** (hook trong `NPoint.calSucManhTiemNang`) + **+50% tỷ lệ rơi mảnh sự kiện & đồ sao** (hook trong `Mob.java`).
  - Triệu hồi ngay **1 Boss Hắc Thần Thời Không** + vinh danh tên **Top 1 người góp nhiều nhất đợt** (tặng `1 Huy Hiệu Trả Thù Tuổi Thơ 1910` + `20 Điểm Đua Top`).

---

## 3. Bảng Phân Vùng File Độc Quyền (Zero Conflict, Zero Client Edit)

### Giai đoạn A — Vẽ Bộ 10 Icon Pixel-Art (Duyệt Preview trước khi code)
| Thao tác | Đường dẫn | Mô tả |
|---|---|---|
| `NEW` | `scripts/generate_time_rift_icons.py` | Script Python Pillow sinh 10 icon pixel-art chuẩn NRO (`16x16` x1 → `32x32` x2 → `48x48` x3 → `64x64` x4, nearest-neighbor sắc nét, nền trong suốt) + ghép 1 ảnh bảng preview `preview_sheet.png` |
| `NEW` | `scripts/time_rift_icons/x1..x4/22001..22010.png` | 40 file PNG icon gốc tracked trên Git (đồng thời copy vào `data/icon/x1..x4/`) |

### Giai đoạn B — Database SQL & Diễn Đàn
| Thao tác | Đường dẫn | Mô tả |
|---|---|---|
| `NEW` | `scripts/sprint5_time_rift_event.sql` | Script idempotent (`UTF8MB4`): cập nhật `item_template` `1901–1910`, thêm `npc_template` `111` (`Sứ Giả Thời Không`), thêm `shop` + `tab_shop` + `item_shop` (`SHOP_TIME_RIFT`), thêm bài viết hướng dẫn sự kiện vào `forum_posts` |

### Giai đoạn C — Java Backend (`src/`)
| Thao tác | Đường dẫn | Mô tả |
|---|---|---|
| `NEW` | `src/services/TimeRiftService.java` | Quản lý trạng thái Coop Cổng Thời Không (`0..1000`), hẹn giờ Giờ Vàng 30p (`isGoldenHourActive()`), top người góp đợt, xử lý ghép Hộp, mở Hộp Có Chìa + Pity `20/20`, dùng Vương Miện / Huy Hiệu |
| `NEW` | `src/event_list/TimeRiftEvent.java` | Kế thừa `Event`: đặt NPC `111` tại Đảo Kamê (`5`) & 3 Làng (`0, 7, 14`), spawn Boss sự kiện |
| `NEW` | `src/npc_list/SuGiaThoiKhong.java` | NPC `111` — Menu đầy đủ: Xem thanh Cổng & Giờ Vàng, Ghép Hộp, Mở Hộp Có Chìa (hiện Pity `X/20`), Góp Cổng Thời Không, Đổi Vương Miện/Huy Hiệu, Mở Shop Xu Thời Không |
| `NEW` | `src/boss/Boss_Manager/TimeRiftEventManager.java` | Manager riêng quản lý vòng đời Boss Thời Không (bật/tắt live gọn gàng) |
| `NEW` | `src/boss/event_timerift/HacThanThoiKhong.java` | Boss Thế Giới 3 Phase + Damage Cap `1.5M` + tracking bảng sát thương phát Quà Tham Gia + thưởng Last-hit |
| `NEW` | `src/boss/event_timerift/KeCapKyUc.java` | Mini-Boss tân thủ rơi Chìa Khóa, Bình Ký Ức, 3 Mảnh Ký Ức |
| `EDIT` | `src/consts/ConstNpc.java`, `src/npc/NpcFactory.java`, `src/map/service/NpcManager.java` | Đăng ký `SU_GIA_THOI_KHONG = 111`, khởi tạo & ẩn động NPC khi `TIME_RIFT_EVENT == false` |
| `EDIT` | `src/boss/BossID.java`, `src/boss/BossesData.java`, `src/server/ServerManager.java` | Đăng ký `-950`, `-951` và thread `TimeRiftEventManager` |
| `EDIT` | `src/event/EventManager.java` | Thêm cờ thứ 23 `TIME_RIFT_EVENT` (load/save `event_config.properties` + `syncRuntime()` spawn/thu hồi Boss & NPC) |
| `EDIT` | `src/item/ItemTime.java`, `src/services/ItemTimeService.java`, `src/player/NPoint.java` | Thêm buff `isUseBinhKyUc` (`30 phút`, icon `22008`, `+25% HP/KI/SĐ, +20% TNSM`) + hook `TimeRiftService.isGoldenHourActive()` (`x2 TNSM`) |
| `EDIT` | `src/mob/Mob.java`, `src/services_func/UseItem.java`, `src/data/DataGame.java` | Hook rơi 3 mảnh theo 3 tầng map (+50% khi Giờ Vàng); xử lý dùng `1904, 1906, 1908, 1909, 1910`; tăng `vsData = 10`, `vsItem = 10` |
| `EDIT` | `src/server/panel/BadgesEventsView.java`, `src/server/webadmin/WebAdminServer.java` | Thêm `TIME_RIFT_EVENT` vào nút gạt Swing Control Panel & WebAdmin Bridge API |

### Giai đoạn D — Web Portal Live Sync (`web/`)
| Thao tác | Đường dẫn | Mô tả |
|---|---|---|
| `EDIT` | `web/includes/events_live.php` | Khai báo `TIME_RIFT_EVENT` kèm mô tả 4 vòng lặp, bảng thưởng Đua Top 1–10 & link bài viết Diễn Đàn |
| `EDIT` | `web/admin/api.php` | Thêm `TIME_RIFT_EVENT` vào nhóm sự kiện chính trong `admin_event_definitions()` (bật/tắt 1 click từ Web Admin) |

---

## 4. Kế Hoạch Kiểm Chứng (`Verification`)
1. **Duyệt Icon:** Xem trực tiếp ảnh ghép preview 10 icon (`x4` phóng to + kích thước thật `x1..x4`), kiểm tra nền trong suốt RGBA & đủ 40 file.
2. **Import SQL Local (`127.0.0.1:3307`):** Chạy `scripts/sprint5_time_rift_event.sql`, kiểm tra `item_template 1901–1910`, `npc_template 111`, `SHOP_TIME_RIFT`, `forum_posts`.
3. **Compile sạch 100% JDK 17:** Biên dịch toàn bộ `src\**\*.java` với `-cp "lib\*"` đạt `0 Error(s)`.
4. **Kiểm thử Web PHP (`http://127.0.0.1:8080`):** `php -l` sạch lỗi trên mọi file sửa, test HTTP `200` tại `/noel/index.php?event=TIME_RIFT_EVENT`, `/noel/dua-top.php?event=TIME_RIFT_EVENT` và Web Admin API.
