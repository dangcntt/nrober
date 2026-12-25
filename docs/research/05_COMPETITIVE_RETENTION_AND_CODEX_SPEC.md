# 05 — Đặc Tả Cơ Chế Giữ Chân Cạnh Tranh, Sổ Sưu Tập Codex, Pity/Exchange, World Boss Liên Khu, Mùa Giải & Minigame Xã Hội

> **Cập nhật:** 25/12/2026 · **Phạm vi:** 5 tính năng **Zero-Rebuild-first** nâng mạnh chỉ số **D7 / D30 / D60+**, đối chiếu trực tiếp với mã nguồn `d:\Game\SRCGAME`, chuẩn ID chống xung đột từ kiểm toán `ver-architect` (`#124`), và mô phỏng Monte-Carlo / kinh tế 90 ngày từ `sim-economy` (`#125`).
> **Liên kết chéo:** [`00_MASTER_FEATURE_ROADMAP_2026.md`](00_MASTER_FEATURE_ROADMAP_2026.md) · [`01_ENDGAME_CLAN_TOWER_PVP_SPEC.md`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [`02_ECONOMY_REBIRTH_PET2_SPEC.md`](02_ECONOMY_REBIRTH_PET2_SPEC.md) · [`03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md`](03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md) · [`04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md).
> **Cam kết kỹ thuật:** `0` PNG mới bắt buộc, chạy mượt trên cả **Unity `e4b0f75c3`** & **J2ME `6a6a2bf6b`** (`vsData=13, vsMap=5, vsSkill=1, vsItem=17, vsRes=1`), mọi thanh HP/chỉ số **nghiêm ngặt `int`-safe (`<= 2,050,000,000`)**, mọi cờ `FEATURE_*` mới mặc định **`false`** để mở khóa dần an toàn.

---

## 0. Mục Tiêu Định Lượng & Cấp Phát ID Chống Xung Đột

### 0.1 Chuẩn Benchmark Ngành (Mobile RPG / MMORPG)
Theo dữ liệu tổng hợp từ **GameAnalytics**, **AppsFlyer**, **AppAgent / Sensor Tower** và **Mistplay** (xem mục 8):

| Mốc giữ chân | Trung bình RPG/MMO | Top Quartile (LiveOps tốt) | Mục tiêu server sau Sprint 6–9 | Đòn bẩy chính trong tài liệu này |
|:---:|:---:|:---:|:---:|---|
| **D1** | `30%–35%` | `40%–45%+` | **`>= 42%`** | Rookie Boost `15B SM`, Quiz/Câu cá ngày 1 |
| **D7** | `10%–14%` | `18%–22%+` *(Returnee: `18%–28%`)* | **`>= 22%`** | Codex milestone đầu, Pity SKH/BT4 rõ ràng, World Boss Liên Khu |
| **D30** | `3%–6%` | `8%–12%+` *(Returnee: `8%–14%`)* | **`>= 11%`** | Sổ Sưu Tập 60+ thẻ, Pity + Exchange Shop, Tượng Vinh Danh Đảo Kamê |
| **D60+** | Sụt mạnh nếu hết nội dung | Ổn định theo mùa | **Duy trì `>= 6%` active** | Seasonal Prestige Ladder + Comeback Buff `7+/14+` ngày |

> **Điều kiện tiên quyết (từ `#124` & `00_` Phase 0):** Không bật bất kỳ tính năng phát thưởng/đổi mảnh nào trong tài liệu này trước khi: (1) Vá exploit Ký gửi Gold→`457`, Shop `37M/500M`, `ban = 0`, `player_buff_item`; (2) Chạy lại mục 3 `scripts/sprint5_expansion_all.sql` khôi phục 26 dòng `item_template` (`1896–1898, 1930–1932, 1940–1959`); (3) Sync `data/map/tile_map_data/{193,195,196}` sang `New/`; (4) Sửa `src/npc_list/Whis.java:35` (`217 → 230`).

### 0.2 Bảng Cấp Phát ID Độc Quyền Của Spec `05` (Không Đụng `01_–04_` & `#124`)

| Tài nguyên | Đã chiếm bởi `01_–04_` / DB / S5 (KHÔNG ĐỤNG) | Dải ID cấp phát mới của Spec `05` | Ghi chú kỹ thuật |
|---|---|---|---|
| **`item_template`** | `1835, 1871–1898, 1900, 1901–1920` (`04_`), `1921–1929` (`02_`), `1930–1960` (S5), `1961–1963` (`00_/04_`) | **`1964–1979`** *(16 slot sạch)* | Dùng icon trống đủ `x1+x4` **không trùng `sql_drafts/`**: **`15652–15659` + `14449–14456`** (đã kiểm chứng trên đĩa; `15623–15642` thuộc S6, `15643–15651` thuộc S8); để dành `1980–1999`, `1899`. |
| **`item_option_template`** | `0–255`, `256–259` dự phòng (`00_/02_`; *Chặn bởi trần `writeByte` `0–255` (18 call site, `#191`); bản nháp `draft_sprint8` dùng `39, 172` + `188–190`*) | **`0` option mới** | Tái dùng option có sẵn (`0, 5, 6, 7, 14, 47, 50, 77, 103, 108`). |
| **`data_badges`** | `1–9, 12–19`, `10–11, 20–24` (`03_` / S6: `231–237`), `25–27` (`01_` / S7: `238,239,241`), `28` (`02_` / S8: `245`), `29` (`01_` / S7: `244`) | **`30–34`** *(truyền `id` tường minh!)* | `AUTO_INCREMENT=223`; gắn `DataEffect_*` đủ `x1+x4` **không trùng live/draft**: **`246, 248, 249, 252, 254`** *(tránh `247, 253` đang live; `250–251` dự phòng)*. |
| **`BossID` (`BossID.java`)** | `-960..-963` (S4B), `-970..-979` (`01_`), `-980..-986` (`01_`), `-987` (`01_`); cấm `-77,-78,-79,-613` | **`-988..-992`** *(5 World Boss Liên Khu)* | Xoay vòng theo tuần; để dành `-993..-999`, `-964..-969`, `-950..-959`. |
| **`map_template`** | `167, 169–173` (`01_`), `186–188` (`01_`), `193, 195–197, 200` | **Tái dùng map mở có sẵn (`105–110, 155, 5`)** | Không cần bump `vsMap`! Dự phòng `189` nếu mở đấu trường riêng sau. |
| **`ConstNpc`** | Tới `1014` (`KOL_QUEST_TYPE_MONSTER_KILL_COUNT`) | **`1020–1035`** | Menu Codex, Pity Exchange, World Boss, Comeback, Trivia, Câu cá, Tượng Vinh Danh. |
| **`npc_template`** | `0–84, 103–110` (trống `85–102`) | **`85–87`** *(3 bệ Tượng Vinh Danh Đảo Kamê)* | Ưu tiên render dạng **Player Clone (`isCopy`)** hoặc NPC tĩnh map `5`. |
| **`posts`** | `...124` (S5), `125` (SKH) | **`126+`** | `AUTO_INCREMENT=126`. |
| **`EventManager` flags** | 28 cờ hiện có + cờ của `01_/02_/04_` | **`FEATURE_CODEX`**, **`FEATURE_WORLD_BOSS_COOP`**, **`FEATURE_COMEBACK_BOOST`**, **`FEATURE_TRIVIA_EVENT`** *(kèm cờ phụ: `FEATURE_PITY_EXCHANGE`, `FEATURE_SEASON_PRESTIGE`, `FEATURE_STATUE_FLEX`)* | Mặc định **`false`** toàn bộ; sync nóng `event_config.properties` ↔ `web_event_state`. |

**Chi tiết phân bổ `item_template 1964–1979` (16 vật phẩm mới — Zero-Rebuild, icon `15652–15659` + `14449–14456` hoàn toàn tách biệt với S6 `15623–15642` & S8 `15643–15651`):**

| Item ID | Tên vật phẩm | Icon `x1+x4` trống (Đã verify) | Công dụng |
|---:|---|---:|---|
| `1964` | Mảnh Bảo Hiểm SKH | `15652` | Đổi/tái chế `25:1` rương SKH chọn món (cấu hình `d2` từ `#125`) |
| `1965` | Mảnh Bảo Hiểm BT4 | `15653` | Nhận khi nâng BT4 `1930` thất bại (tích đủ `10` = bảo hiểm chắc chắn) |
| `1966` | Mảnh Tinh Luyện +10 | `15654` | Nhận khi đập `+7..+10` xịt; đổi Đá `+10` (`1960`) / Đá bảo vệ (`987`) |
| `1967` | Mảnh Thiên Sứ Tái Chế | `15655` | Tái chế mảnh ĐTS thừa (`1955–1959`) đổi chéo loại `3:1` |
| `1968` | Rương Đại Chiến (Đồng) | `15656` | Thưởng Tier 1 World Boss Liên Khu |
| `1969` | Rương Đại Chiến (Bạc) | `15657` | Thưởng Tier 2 World Boss Liên Khu |
| `1970` | Rương Đại Chiến (Vàng) | `15658` | Thưởng Tier 3 World Boss Liên Khu |
| `1971` | Rương Đại Chiến (Huyền Thoại) | `15659` | Thưởng Tier 4 / Top 10 sát thương World Boss |
| `1972` | Hộp Trở Về Chiến Binh | `14449` | Quà Comeback offline `>= 7` ngày (khóa giao dịch, opt `30`) |
| `1973` | Hộp Huyền Thoại Tái Xuất | `14450` | Quà Comeback offline `>= 14` ngày (khóa giao dịch, opt `30`) |
| `1974` | Mồi Câu Vũ Trụ | `14451` | Dùng cho Minigame Câu Cá Nhóm (`FREE` qua nhiệm vụ/giờ sự kiện) |
| `1975` | Vé Học Giả Vũ Trụ | `14452` | Đổi thưởng từ Đố Vui Vũ Trụ / Guild Trivia |
| `1976` | Bản Đồ Kho Báu Co-Op | `14453` | Kích hoạt sự kiện Săn Kho Báu Nhóm 2–5 người |
| `1977` | Xu Sưu Tập Codex | `14454` | Tiền tệ tích lũy từ mốc Sổ Sưu Tập & phân tách thẻ Radar dư |
| `1978` | Lệnh Bài Tiền Bối (Prestige) | `14455` | Chứng nhận điểm mùa giải, dùng ở Shop Mùa Giải |
| `1979` | Vé Đổi Nội Tại Miễn Phí | `14456` | Tích hợp `src/intrinsic/` (gợi ý ở `03_`), thưởng Codex/Trivia |

**Chi tiết phân bổ `data_badges 30–34` (tất cả `DataEffect_*` đủ `x1+x4`, tách biệt 100% với live DB `218–226,228,230,240,242,243,247,253,256` & `sql_drafts` `231–239,241,244,245`):**

| Badge ID | `idEffect` | Tên danh hiệu | Điều kiện mở khóa | Option hiển thị |
|---:|---:|---|---|---|
| `30` | `246` | Nhà Sưu Tầm Vũ Trụ | Đạt `>= 150` điểm Sổ Sưu Tập Codex | `+8%` HP/KI/Dame (cap 30 ngày / vĩnh viễn theo mốc) |
| `31` | `248` | Chiến Thần Liên Khu | Đạt Tier 4 ở `>= 5` kỳ Đại Chiến Liên Khu | `+10%` Dame boss/PvE |
| `32` | `249` | Huyền Thoại Mùa Giải | Đạt Bậc Kim Cương+ khi kết thúc Mùa Giải | `+10%` HP/KI, `+5%` SĐCM |
| `33` | `252` | Học Giả Vũ Trụ | Thắng `>= 10` kỳ Đố Vui / Guild Trivia | `+5%` TNSM, `+5%` Né đòn |
| `34` | `254` | Vua Câu Cá & Kho Báu | Hoàn thành `>= 30` phiên Câu Cá / Kho Báu Co-Op | `+10%` HP/KI, `+5%` May mắn drop |

---

## 1. Tính Năng 1 — Sổ Sưu Tập / Collection Codex (`FEATURE_CODEX`)

### 1.1 Cơ sở lý thuyết & Gap hiện tại trong codebase
Mô hình **MapleStory Legion** và **Lost Ark Roster Collectibles** chứng minh cơ chế chuyển hóa sưu tập ngang (*horizontal progression*) thành chỉ số nền tảng vĩnh viễn (*vertical floor*) giúp giảm kiệt sức cày cuốc, nâng giữ chân dài hạn vì *"mọi giờ chơi đều không bao giờ lãng phí"* (nguồn [1], [2]).

**Hiện trạng codebase đã kiểm chứng:**
- **`src/player/NPoint.java:252`:** Hiện **chỉ đọc đúng 1 thẻ Radar đang trang bị** (`player.Cards.stream().filter(r -> r != null && r.Used == 1).findFirst()`). Toàn bộ 20+ thẻ còn lại **không cho bất kỳ chỉ số bị động nào**!
- **`sql/nro_dev_latest.sql:1086-1111` (`radar`):** Mới có **21 thẻ** (`id 828–1793`); `0/24` mob chưa đặt có thẻ; `RadarService.sendAura()` (`cmd 127 sub 4`, `src/services/RadarService.java:108-120`) chưa khai thác.
- **Cải trang (`item_template 1871–1897`):** Đã xác minh có đủ **27 dòng cải trang** trong SQL (`1871–1895` + S5 `1896–1897` sau khi re-apply `sprint5_expansion_all.sql`).
- **Danh hiệu (`data_badges`):** Đã có **17 dòng** (`1–9, 12–19`, `sql/nro_dev_latest.sql:354`), `player.dataBadges` (`src/player/Player.java:363`) chỉ cộng chỉ số của danh hiệu đang bật.
- **Nhật ký Siêu Boss (`boss_endgame_logs`):** DDL ở `scripts/sprint5_expansion_all.sql:67-77`, ghi bất đồng bộ bởi `src/database/BossEndgameLogDAO.java:26-48` từ 4 boss (`BrolySuperBoss.java:92`, `GogetaUIEgoBoss.java:106`, `UltimateHearts.java:116`, `VegitoUltraEgoBoss.java:114`).

### 1.2 Thiết kế 4 Ngăn Sổ Sưu Tập (Zero-Rebuild 100%)
Tất cả tính năng hoạt động qua **NPC `QuyLaoKame` (`src/npc_list/QuyLaoKame.java`) / `BoMong` (`src/npc_list/BoMong.java`)** + trang Web **`web/codex.php`** (không cần sửa Unity/J2ME).

| Ngăn Codex | Nguồn dữ liệu thực tế | Mục tiêu số lượng | Điểm Codex / mục |
|---|---|---:|---|
| **A. Thẻ Radar (`radar`)** | `player.Cards` (`beardev.java:940-943`) | **21 → 60+ thẻ** (gắn thêm `13` mob có `x1`: `28–30, 71, 77, 82–87, 93, 103`, mob Map `195–196`, và các boss kinh điển/Endgame) | `1` pt mở khóa · `+1` pt khi đạt `Level 2` · `+2` pt khi đạt `Level 3` |
| **B. Cải Trang (`costumes`)** | Hook khi nhận/mặc `item 1871–1897` + cải trang sự kiện cũ (`isItemType5`) | **27** cải trang Endgame `1871–1897` + catalog cải trang kinh điển | `3` pt/bộ hiếm · `1` pt/bộ thường (chỉ ghi nhận 1 lần, **không cần giữ chiếm rương!**) |
| **C. Danh Hiệu (`badges`)** | `player.dataBadges` (`BadgesData.java`) | `17` hiện có + `7` (`03_`) + `5` (`01_/02_`) + `5` (`05_`) = **34+** | `4` pt/danh hiệu sở hữu |
| **D. Săn Siêu Boss (`boss_kills`)** | `boss_endgame_logs` (mở rộng thêm World Boss & Boss Bang nếu muốn) | `4` Siêu Boss S5 + `5` World Boss Liên Khu (`-988..-992`) + Boss cổ điển | `2` pt lần đầu hạ · `+2` pt mốc `10` lần · `+4` pt mốc `50` lần |

### 1.3 Công Thức Suy Giảm (Diminishing Returns) & Trần Cứng `int`-Safe
Để **F2P cày cuốc thu hẹp khoảng cách** mà **không phá vỡ cân bằng PvP / lạm phát chỉ số (`<= 2.1B`)**, chỉ số Codex cộng bị động dùng đường cong tiệm cận **Michaelis–Menten** (không cộng tuyến tính vô hạn!):

```text
bonus(points) = floor( HARD_CAP * points / (points + HALF_POINT) )
```

| Chỉ số áp dụng (`NPoint.java`) | `HARD_CAP` (PvE) | `HARD_CAP` (PvP — **50%!**) | `HALF_POINT` (`K`) | Tại `50 pt` | Tại `150 pt` | Tại `300 pt` | Tại `600 pt` |
|---|---:|---:|---:|---:|---:|---:|---:|
| **HP / KI cộng thêm (`hpAdd/mpAdd`)** | **`+150,000`** | `+75,000` | `120` | `+44,117` | `+83,333` | `+107,142` | `+125,000` |
| **Sức đánh gốc (`dameAdd`)** | **`+6,000`** | `+3,000` | `120` | `+1,764` | `+3,333` | `+4,285` | `+5,000` |
| **HP / KI / SĐ phần trăm (`tlHp/tlMp/tlDame`)** | **`+12%`** | **`+6%`** | `150` | `+3%` | `+6%` | `+8%` | `+9%` |
| **Sức đánh chí mạng (`tlSDCM`)** | **`+10%`** | **`+5%`** | `180` | `+2%` | `+4%` | `+6%` | `+7%` |
| **Chí mạng (`critAdd`)** | **`+5%`** | **`+2%`** | `200` | `+1%` | `+2%` | `+3%` | `+3%` |
| **Né đòn (`tlNeDon`)** | **`+5%`** | **`+2%`** | `200` | `+1%` | `+2%` | `+3%` | `+3%` |

> **An toàn `int`-safe:** Cộng tối đa `+150K` HP gốc & `+12%` multi trên nền nhân vật hiện tại hoàn toàn không gây tràn `int` (`2.14B`), và do `K=120..200`, người mới chỉ cần **50–100 điểm** đã đạt **~35%–45%** sức mạnh tối đa của Codex (đóng góp cực mạnh cho F2P), trong khi Whale muốn vắt thêm `+1%` cuối phải sưu tầm hàng trăm mục.

### 1.4 Mốc Sưu Tập (Milestones) & Tái Chế Thẻ Radar Dư
- **50 pt:** `100` Ngọc + `20` Xu Codex (`1977`) + `2` Vé Đổi Nội Tại (`1979`).
- **100 pt:** `200` Ngọc + `1` Mảnh Bảo Hiểm SKH ×5 (`1964`) + Mở khóa Aura Radar `201` *(đủ `x1+x4`!)*.
- **150 pt:** Danh hiệu **`#30` Nhà Sưu Tầm Vũ Trụ** (`idEffect=246`) + `50` Xu Codex (`1977`).
- **250 pt:** `500` Ngọc + Aura Radar `204` + `1` Mảnh Bảo Hiểm BT4 ×3 (`1965`).
- **400 pt:** `1,000` Ngọc + Aura Radar `210` + `1` Hộp Đá `+10` (`1960`).

**Tái chế thẻ Radar trùng/vượt `MaxAmount`:** Khi nhặt thẻ đã đạt `Level == 3` và `Amount >= MaxAmount`, tự quy đổi thành `1–3` **Xu Codex (`1977`)** (dùng `ShopService` / menu NPC đổi thẻ chưa có).

### 1.5 Điểm Móc Code & Lược Đồ DB (`codex_*`)
- **Hook Java:**
  - `src/player/NPoint.java:252` (trong `setPoint` / `setHpMax` / `setMpMax` / `setDame`): gọi `CodexService.gI().applyPassiveBonus(player, this)`. Cache `int[6]` tính sẵn trên `player` để **0 truy vấn DB trong combat loop**!
  - `src/database/BossEndgameLogDAO.java:26`: gọi `CodexService.gI().onBossKill(killer, bossId)` (bất đồng bộ).
  - `src/services/InventoryService.java` (khi `addItemBag` item `type == 5`) & `src/player_badges/BadgesData.java:30`: gọi `CodexService.gI().unlockEntry(...)`.
  - `src/services/RadarService.java`: thêm helper `sendAura(pl, auraId, 0)` cho người đạt mốc 100/250/400 pt.

```sql
CREATE TABLE IF NOT EXISTS `codex_entry_template` (
  `entry_id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category` ENUM('RADAR','COSTUME','BADGE','BOSS') NOT NULL,
  `ref_id` INT NOT NULL COMMENT 'radar.id / item_template.id / data_badges.id / BossID',
  `name` VARCHAR(100) NOT NULL,
  `points` SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  `rarity` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1=Common, 2=Rare, 3=Epic, 4=Mythic',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`entry_id`),
  UNIQUE KEY `uq_codex_cat_ref` (`category`, `ref_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_codex_entries` (
  `player_id` BIGINT NOT NULL,
  `category` ENUM('RADAR','COSTUME','BADGE','BOSS') NOT NULL,
  `ref_id` INT NOT NULL,
  `progress_count` INT UNSIGNED NOT NULL DEFAULT 1,
  `tier_reached` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `unlocked_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`player_id`, `category`, `ref_id`),
  KEY `idx_codex_player` (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_codex_milestones` (
  `player_id` BIGINT NOT NULL,
  `milestone_pts` SMALLINT UNSIGNED NOT NULL,
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`player_id`, `milestone_pts`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## 2. Tính Năng 2 — Hệ Thống Bảo Hiểm & Tái Chế Pity / Exchange Shop (`FEATURE_PITY_EXCHANGE`)

### 2.1 Cơ sở lý thuyết (Gacha Economics)
Nghiên cứu kinh tế gacha hiện đại (**Genshin Impact / Honkai: Star Rail / Granblue Fantasy**, nguồn [3], [4]) chỉ ra RNG thuần không trần rủi ro tạo ra **đuôi xác suất cực đoan (P99 gấp 2.5×–4× trung bình)** khiến người chơi quay xe nghỉ game. Kết hợp **Soft Pity + Hard Pity + Spark/Exchange Shop (tái chế đồ xịt thành tiền tệ)** biến rủi ro vô hạn thành *ngân sách dự đoán được* và tạo **chi phí chìm tích cực** giữ người chơi ở lại hoàn tất mốc.

### 2.2 Ma Trận Bảo Hiểm Toàn Diện Cho Cả 5 RNG Sink (Mở Rộng `#125`)

| RNG Sink | Hook Code thực tế (Đã xác minh) | Tỷ lệ gốc | Lỗi hiện tại cần vá trước | Soft Pity | Hard Pity (100%) | Tái chế đồ xịt (Exchange Shop) |
|---|---|---:|---|---|---|---|
| **1. Rương SKH (`OpenSKH`) & Quái SKH** | `ItemService.java:130-185, 721-737` · `Mob.java:817,930` | `12%` *(chọn món)* / `10%` *(random)* | **`randTempItemKichHoat` lệch `4.11×`** (Rada `10%` vs Giày `41.09%`); **`Mob.java` truncate Cỏ 4 lá = `0%`**; mảng Xayda Quần `:169` lặp `174,174` | Từ lượt **`11`**: `+10%`/lượt | **`15` lượt** *(cấu hình `d2` từ `#125`: TB `30.94` rương, `P99=52` thay vì `93`!)* | Mỗi lần không ra opt `251` tặng **`1` Mảnh BH SKH (`1964`)**; **`25` mảnh = 1 Rương SKH chọn món `251`!** |
| **2. Bông tai Porata cấp 4 (`BT4`)** | `NangCapBongTai4.java:20,97` *(40%)* · `NangChiSoBongTai4.java:18,27-28` *(35%)* | Nâng `40%` · Tẩy chỉ số `35%` | Không bảo hiểm; xịt trừ `300` Mảnh `1931` + `500M` Gold + `2,000` Gem | Nâng: từ lần xịt **`3`**: `+15%`/lần | **Nâng: `6` lần** *(P(xịt 5 lần liên tiếp) = `0.6^5 = 7.78%` → cứu nhóm đen nhất!)* · **Tẩy: `5` lần** | Mỗi lần nâng xịt tặng **`1` Mảnh BH BT4 (`1965`)**; `10` mảnh = `1` **Khóa Chỉ Số BT4 (`1932`)** hoặc hoàn `3,000` Mảnh `1931` |
| **3. Đập đồ `+7 → +10`** | `CombineSystem.java:316-344` · `NangCapVatPham.java:244-295` | `+6→7: 1%`, `+7→8: 0.3%`, `+8→9: 0.2%`, `+9→10: 0.1%` | Với `0.1%`, `P50 = 693` lần, **`P99 = 4,603` lần** (mỗi lần `1B` vàng + `5` Đá `+10` + `2` ĐBV!) | `+6→7`: từ lần `120` (+`0.5%`/lần) · `+7→8`: từ `350` · `+8→9`: từ `500` · **`+9→10`: từ `800`** | **`+6→7: 180`** · **`+7→8: 550`** · **`+8→9: 800`** · **`+9→10: 1,200`** *(trần cứng tránh phá sản!)* | Mỗi lần xịt `+7..+10` tặng **`1–3` Mảnh Tinh Luyện (`1966`)**; `15` mảnh → `1` ĐBV (`987`), `40` mảnh → `1` Đá `+10` (`1960`) |
| **4. Vòng Quay May Mắn (`Lucky Wheel`)** | Thiết kế sẵn ở `04_` (`lucky_wheel_pool`, `lucky_wheel_pity`, `lucky_wheel_log`) | Theo `weight` DB công bố `100%` | *(Không trùng thiết kế `04_` — chỉ bổ sung liên kết Exchange!)* | Tùy chọn `04_` | **`50` lượt** *(đồng bộ `04_`)* | Tái sử dụng cột `spins_since_grand`; mỗi lượt trượt Grand Prize tặng thêm **`1` Xu Codex (`1977`)** đổi thưởng an toàn |
| **5. Chế tạo Thiên Sứ & Đại Thiên Sứ (`ĐTS`)** | `CheTaoTrangBiThienSu.java:154,163` · `CheTaoTrangBiDaiThienSu.java:18-19` | `ĐTS` **100%** (tốn `999` mảnh `1955–1959` + `10` TV) | **Bug P0:** `CheTaoTrangBiThienSu.java:154` check `>= 5` nhưng `:163` trừ `99`! *(Vá trước!)* | N/A | N/A (`100%`) | Tách mảnh ĐTS dư (`1955–1959`) → **`1` Mảnh ĐTS Tái Chế (`1967`)**; **`3:1` đổi chéo sang loại mảnh đang thiếu!** (giảm ức chế lệch slot) |

> **Minh bạch xác suất (Bắt buộc):** Trong menu NPC `BaHatMit` / `Whis` và trang Web `web/pity.php`, **luôn hiển thị rõ**: (a) Tỷ lệ gốc `%`, (b) Bộ đếm hiện tại **`x / Hard Pity`**, (c) Số mảnh bảo hiểm đang có. Tương thích 100% với **luật công bố tỷ lệ RNG & chuẩn chống dark pattern**.

### 2.3 Lược Đồ DB (`player_pity_counters`) — Không Trùng `lucky_wheel_pity` Của `04_`
*(Dùng chung 1 bảng `player_pity_counters` gọn nhẹ, `item_slot_key` cho phép lưu pity theo đúng món đồ hoặc loại combine!)*

```sql
CREATE TABLE IF NOT EXISTS `player_pity_counters` (
  `player_id` BIGINT NOT NULL,
  `sink_code` VARCHAR(32) NOT NULL COMMENT 'SKH_CHEST, BT4_UPGRADE, BT4_OPTION, UPG_7, UPG_8, UPG_9, UPG_10',
  `fail_streak` INT UNSIGNED NOT NULL DEFAULT 0,
  `total_attempts` INT UNSIGNED NOT NULL DEFAULT 0,
  `total_pity_hits` INT UNSIGNED NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`player_id`, `sink_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `pity_exchange_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `player_id` BIGINT NOT NULL,
  `recipe_code` VARCHAR(32) NOT NULL,
  `cost_item_id` INT NOT NULL,
  `cost_qty` INT NOT NULL,
  `reward_item_id` INT NOT NULL,
  `reward_qty` INT NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_pity_ex_player` (`player_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

- **Quy tắc chống lạm dụng & giữ cân bằng `S2b` (`#125`):**
  - Mảnh bảo hiểm **`1964–1967` gắn `Option 30` (Không thể giao dịch)** để chống cày clone gom mảnh.
  - `SKH_CHEST`: **áp đúng phương án `(d2)`** (`Pity 15 + 25:1`) — không dùng `10:1` vì `#125` cảnh báo `10:1` khóa trần ở `32` rương (quá nhanh).
  - Bộ đếm `fail_streak` nạp cùng lúc đăng nhập trong `beardev.java`, ghi **atomic upsert** ngay khi combine xong.

---

## 3. Tính Năng 3 — Cross-Zone World Boss Event: "Đại Chiến Liên Khu" (`FEATURE_WORLD_BOSS_COOP`)

### 3.1 Cơ chế giải quyết 2 nỗi đau lớn nhất của Boss NRO cũ
1. **Last-hit steal & AFK leech:** Ở `Boss.java:632-650`, phần thưởng & `BossEndgameLogDAO.logKill` hiện **chỉ ghi cho duy nhất `plKill` (người đánh cú cuối)**. Người đóng góp 40% HP vẫn trắng tay!
2. **Tràn `int` `2.14B`:** Theo chốt tại `00_` mục 6C, **KHÔNG nâng wire `long` ở Sprints 6–8**. Vì vậy Boss Liên Khu dùng **mẫu Multi-Bar (nhiều thanh máu nối tiếp, mỗi thanh `<= 2,000,000,000`)** đồng bộ cho tất cả khu vực (Zone)!

### 3.2 Quy tắc Vận Hành & Scaling HP Động (Strict `int`-safe)
- **Lịch mở:** Thứ 3, Thứ 5, Chủ Nhật **`20:30–21:00` (UTC+7)** — **không đè `GOLDEN_FRIEZA_21H` (`21:00`)** và `MABU_12H/14H`!
- **Boss xoay vòng (`BossID -988..-992`):** 5 Đại Boss sử dụng `part`/model có sẵn trong DB (ví dụ: *Hắc Thần Broly*, *Quỷ Vương Janemba Liên Khu*, *Zamasu Hợp Thể*, *Omega Shenron*, *Cell Max Liên Khu*) trên **map mở có sẵn** (ví dụ: `105–110` hoặc `155` tùy lịch, chia đều tối đa `15–20` zone song song để giảm lag!).
- **Công thức tổng HP mục tiêu theo số người online (`N_online` đo 5 phút trước giờ mở):**
  - `effectivePlayers = clamp(N_online, 10, 300)`
  - `expectedDpsPerPlayer = 1_500_000` *(~1.5M/s sau giảm trừ phòng thủ)*
  - `targetDurationSec = 900` *(15 phút lý tưởng)*
  - `totalPoolHp (long) = clamp(effectivePlayers * 180_000_000L, 4_000_000_000L, 60_000_000_000L)`
  - > **Hiệu chuẩn cân bằng (`#215` — `sim_guild_world_boss.py`):** Công thức gốc trên bị lỗi đánh máy: `1.5M/s × 900s = 1.35B/player`, không phải `180M/player` (dẫn tới boss tan trong `1.20–1.69 phút`). Mức hiệu chuẩn khuyến nghị là **`2.0B/online player` (không kẹp `300`) + 9 khiên phase ở `90%..10%` HP** → đạt mục tiêu **`16.5–18.8 phút`** (`16.53m` @ `N=50`, `18.77m` @ `N=150`, `18.30m` @ `N=500`).
  - **Cơ chế Multi-Bar `<= 2.0B`:**
    - `BAR_HP = 2_000_000_000` (gửi Client luôn `<= 2.0B`, **0 nguy cơ tràn `int`**!)
    - `totalBars = (int) Math.ceil(totalPoolHp / (double) BAR_HP)` *(từ `2` đến `30` thanh máu!)*.
    - Mỗi Zone nhận sát thương từ người chơi, trừ vào **`AtomicLong remainingGlobalHp`** trên `WorldBossCoopManager`; mỗi `1.000ms` (1 giây) đồng bộ lại HP của thanh hiện tại (`(int) (remainingGlobalHp % BAR_HP)`) cho Boss ở tất cả zone & bắn thông báo toàn server mỗi khi vỡ 1 thanh (vd: *"[ĐẠI CHIẾN LIÊN KHU] Toàn server đã phá vỡ Thanh 12/20 — còn 40% HP!"*).

### 3.3 Bảng Bậc Đóng Góp & Chống AFK / Chống Cướp Last-Hit

| Tier | Ngưỡng sát thương đóng góp (`%` của mức chuẩn cá nhân hoặc tổng HP) | Điều kiện Anti-AFK (BẮT BUỘC) | Phần thưởng (Gửi qua **`player_reward_inbox`**!) |
|:---:|---|---|---|
| **Tier 1 (Đồng)** | `>= 5,000,000` *(hoặc `>= 0.2%` tổng HP — hỗ trợ tân thủ!)* | `>= 10` hit hợp lệ trong `3` phút gần nhất & đang không chết treo > `120s` | `1` Rương Đồng (`1968`) + `50` Xu Codex (`1977`) + `20M` Vàng |
| **Tier 2 (Bạc)** | `>= 30,000,000` *(hoặc `>= 1.0%`)* | Như trên + hoạt động ít nhất `3` phút | `1` Rương Bạc (`1969`) + `1` Mảnh BH SKH (`1964`) + `50M` Vàng |
| **Tier 3 (Vàng)** | `>= 100,000,000` *(hoặc `>= 2.5%`)* | Như trên + ít nhất `2` phase còn sống | `1` Rương Vàng (`1970`) + `2` Mảnh BH SKH (`1964`) + `100` Ngọc |
| **Tier 4 (Huyền Thoại / Top 10)** | Top `10` damage toàn server **hoặc** `>= 5%` tổng HP | Không vi phạm `CommandRateLimiter` / Anti-Cheat (`04_`) | `1` Rương Huyền Thoại (`1971`) + `1` Mảnh BH BT4 (`1965`) + `250` Ngọc + tích `1` điểm badge **`#31`** |
| **Bonus Last-Hit (Nhỏ)** | Đòn kết liễu cuối cùng *(chỉ `+15%`, không độc chiếm!)* | Đã đạt tối thiểu **Tier 1** | `+20` Ngọc + thông báo vinh danh `ServerNotify` |

> **Chống 1-hit / Buff công bằng cho Tân Thủ & Returnee:** Bật *Heroic Scaling Aura* trong map sự kiện cho người có **`power < 15B`** hoặc đang có **Comeback Buff**: tăng **+100% HP tối đa** (chống 1-hit) và sàn sát thương tối thiểu **`10,000`/hit** lên Boss Liên Khu, giúp người mới tham gia vui vẻ mà không bị "tàng hình" trước Whale (nguồn [5]).
> **Trần vàng & Kinh tế `S2b`:** Thưởng vàng tối đa `50M`/người/kỳ (tối đa `3` kỳ/tuần = `150M`/tuần — không gây lạm phát!).

### 3.4 Hook Code & Lược Đồ DB (`world_boss_*`)
- **Hook Java:**
  - `src/event/EventManager.java`: thêm `public static boolean FEATURE_WORLD_BOSS_COOP = false;` và hàm lịch chạy trong scheduler (dùng mẫu `feature_flag_schedule` của `04_` hoặc `ScheduledExecutorService` ở `ServerManager.java`).
  - `src/boss/Boss.java:710` (`injured`): nếu `this instanceof WorldBossCoop`, chặn trừ HP cục bộ trực tiếp và gọi `WorldBossCoopManager.gI().recordDamage(plAtt, cappedDamage)` (dùng `ConcurrentHashMap<Long, DamageEntry>` theo `player.id` + `AtomicLong`).
  - Kết thúc (khi `remainingGlobalHp <= 0` hoặc hết `30` phút): snapshot bảng damage, flush bất đồng bộ vào DB, đẩy thưởng qua **`player_reward_inbox`** (tái sử dụng bảng atomic của `04_` — **không dùng `player_buff_item`!**).
  - Bổ sung vào Web **`web/boss-radar.php`** (`04_`): thanh tiến độ máu toàn server trực tiếp (cache `2–5s`).

```sql
CREATE TABLE IF NOT EXISTS `world_boss_runs` (
  `run_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `boss_id` INT NOT NULL COMMENT '-988..-992',
  `boss_name` VARCHAR(80) NOT NULL,
  `map_id` INT NOT NULL,
  `online_players` INT UNSIGNED NOT NULL DEFAULT 0,
  `total_bars` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `bar_hp` INT UNSIGNED NOT NULL DEFAULT 2000000000,
  `total_hp_target` BIGINT UNSIGNED NOT NULL,
  `remaining_hp` BIGINT UNSIGNED NOT NULL,
  `status` ENUM('SCHEDULED','ACTIVE','DEFEATED','TIMEOUT') NOT NULL DEFAULT 'ACTIVE',
  `last_hit_player_id` BIGINT NULL,
  `started_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ended_at` DATETIME NULL,
  PRIMARY KEY (`run_id`),
  KEY `idx_wb_status` (`status`, `started_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `world_boss_contributions` (
  `run_id` BIGINT UNSIGNED NOT NULL,
  `player_id` BIGINT NOT NULL,
  `player_name` VARCHAR(64) NOT NULL,
  `total_damage` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `valid_hits` INT UNSIGNED NOT NULL DEFAULT 0,
  `active_seconds` INT UNSIGNED NOT NULL DEFAULT 0,
  `tier` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `reward_sent` TINYINT(1) NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`run_id`, `player_id`),
  KEY `idx_wb_dmg` (`run_id`, `total_damage` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## 4. Tính Năng 4 — Hệ Thống Mùa Giải, Prestige & Cơ Chế Bắt Kịp (`FEATURE_COMEBACK_BOOST` & `FEATURE_SEASON_PRESTIGE`)

### 4.1 Chống "Chết Server Sau Ngày 60" (Staleness Prevention)
Sau `D60`, server NRO truyền thống thường rơi vào trạng thái **bão hòa** (người cũ kịch `120B SM` chán nản, người mới/người quay lại thấy khoảng cách vô vọng rồi nghỉ). Giải pháp gồm 3 trụ cột độc lập nhưng hỗ trợ nhau:

1. **Prestige Ladder theo Mùa 60 Ngày (`FEATURE_SEASON_PRESTIGE`):**
   - **KHÔNG xóa** SM gốc, trang bị, cải trang, Codex hay đệ tử của người chơi (tránh phản ứng dữ dội).
   - Chỉ reset mềm **Điểm Vinh Quang Mùa Giải (`season_points`)** kiếm từ: Tháp Vô Tận (`01_`), Siêu Hạng ELO (`01_`), Boss Bang 7 ngày (`01_`), Đại Chiến Liên Khu (`Mục 3`), và Nhiệm vụ ngày/Battle Pass (`04_`).
   - Cuối mỗi mùa 60 ngày: quy đổi `season_points` → **Lệnh Bài Tiền Bối (`1978`)** + danh hiệu **`#32` Huyền Thoại Mùa Giải** (`idEffect=249`) + **ghi danh Tượng Vinh Danh Đảo Kamê (`Mục 5.4`)**. Người chơi cũ luôn có lý do đua top lại từ vạch xuất phát mới!

2. **Comeback Boost cho Người Quay Lại (`FEATURE_COMEBACK_BOOST`):**
   - **Nguồn phát hiện sẵn có:** `account.last_time_logout` (đọc tại `src/database/beardev.java:81`, ghi tại `src/server/Client.java:77`).
   - **Chống lạm dụng tạo nick phụ / cố tình offline:** Chỉ kích hoạt khi nhân vật có `power >= 1,500,000,000` (1.5B SM) **và** cooldown tối thiểu `30` ngày mới nhận lại được 1 lần!

| Thời gian offline | Quà mở 1 lần (qua `player_reward_inbox`) | Buff *"Khí Phách Tái Xuất"* (`7` ngày) | Nhiệm vụ trở về (D1–D7) |
|---|---|---|---|
| **`7–13` ngày** | `1` **Hộp Trở Về (`1972`)**: `50` Ngọc, `20` Mảnh BH giả lập/Xu Codex (`1977`), `1` Bùa Trí Tuệ 24h (khóa GD) | **`+150%` TNSM** *(khi `power < 80B`)* · **`+20%` tốc độ cày vàng mob** *(có trần ngày)* · Heroic Aura ở World Boss | D1: Đăng nhập · D3: Đánh 1 World Boss · D7: Vượt 5 tầng Tháp → thưởng **`1` Mảnh BH SKH (`1964`) + `100` Ngọc** |
| **`>= 14` ngày** | `1` **Hộp Huyền Thoại Tái Xuất (`1973`)**: `150` Ngọc, `50` Xu Codex (`1977`), `2` Vé Đổi Nội Tại (`1979`), `1` Bình Oxy (`1898`), `3` ngày bùa (khóa GD) | **`+250%` TNSM** *(khi `power < 80B`)* · **`+30%` tốc độ cày vàng mob** · `+1` lượt miễn phí Câu Cá/Trivia · Heroic Aura | Như trên + D7 thưởng thêm **`1` Rương Bạc (`1969`) + `1` Mảnh BH BT4 (`1965`)** |

3. **Rookie Catch-Up Boost Lên `15 Tỷ SM` (Không Phá Kinh Tế):**
   - **Mục tiêu:** Rút ngắn chặng đường tân thủ lên **`15B SM`** (cổng mở Map `195/196` Địa Ngục & Lâu Đài Ma Vương!) từ nhiều tuần xuống còn **`3–5` ngày** để tân thủ sớm chơi chung với cộng đồng.
   - **Cơ chế (`src/player/NPoint.java:1647` — `calSucManhTiemNang`):**
     - `power < 1.5B`: **`×3.0` TNSM**
     - `1.5B <= power < 15B`: **`×2.0` TNSM**
     - `15B <= power < 60B`: **`×1.0`** *(tắt dần tự nhiên)*
     - **`>= 60B`**: giữ nguyên nerf `-80%` hiện tại (`NPoint.java:1689`).
   - **Phá khóa kinh tế (Anti-Inflation Guard):** Rookie Boost **chỉ tăng TNSM (EXP)**, **KHÔNG nhân tỷ lệ rơi Thỏi vàng (`457`), SKH, hay mở khóa giao dịch tự do** (tân thủ `< 1.5B` vẫn chịu giới hạn giao dịch vàng/vật phẩm chống bot clone!).
   - **Bug bonus đã phát hiện khi kiểm chứng hook:** Tại `src/player/NPoint.java:1662-1667`, dòng `if (this.player.charms.tdTriTue4 > System.currentTimeMillis()) { tiemNang += tn * 4; }` bị **lặp 2 lần** (gây cộng `×9` thay vì `×5`!) — **bắt buộc xóa 1 nhánh trùng** khi chèn hook Rookie/Comeback để tránh nhân bội mất kiểm soát!

### 4.2 Lược Đồ DB (`season_*`, `player_comeback_state`)
```sql
CREATE TABLE IF NOT EXISTS `season_ladder_config` (
  `season_id` INT UNSIGNED NOT NULL,
  `name` VARCHAR(80) NOT NULL,
  `starts_at` DATETIME NOT NULL,
  `ends_at` DATETIME NOT NULL,
  `status` ENUM('UPCOMING','ACTIVE','SETTLING','CLOSED') NOT NULL DEFAULT 'UPCOMING',
  PRIMARY KEY (`season_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `season_ladder_scores` (
  `season_id` INT UNSIGNED NOT NULL,
  `player_id` BIGINT NOT NULL,
  `player_name` VARCHAR(64) NOT NULL,
  `points_pve` INT UNSIGNED NOT NULL DEFAULT 0,
  `points_pvp` INT UNSIGNED NOT NULL DEFAULT 0,
  `points_social` INT UNSIGNED NOT NULL DEFAULT 0,
  `total_points` INT UNSIGNED GENERATED ALWAYS AS (`points_pve` + `points_pvp` + `points_social`) STORED,
  `reward_claimed` TINYINT(1) NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`season_id`, `player_id`),
  KEY `idx_season_rank` (`season_id`, `total_points` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_comeback_state` (
  `account_id` INT NOT NULL,
  `last_triggered_at` DATETIME NOT NULL,
  `offline_days` SMALLINT UNSIGNED NOT NULL,
  `buff_tier` TINYINT UNSIGNED NOT NULL COMMENT '1=7d+, 2=14d+',
  `buff_expires_at` DATETIME NOT NULL,
  `mission_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`account_id`),
  KEY `idx_comeback_exp` (`buff_expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## 5. Tính Năng 5 — Minigame Xã Hội & Giải Trí Phi Cờ Bạc (`FEATURE_TRIVIA_EVENT` & `FEATURE_STATUE_FLEX`)

### 5.1 Đánh Giá An Toàn Trên `src/minigame/` Hiện Tại
Hiện toàn bộ 4 luồng minigame tại **`LyTieuNuong` (`src/npc_list/LyTieuNuong.java`)** (`Kéo Búa Bao`, `Con số may mắn Vàng/Ngọc`, `ChonAiDay_Gold/Gem`) đều mang tính **cá cược RNG ăn thua bằng tiền thật trong game**, kèm **3 lỗi cần vá ngay**:
1. `src/minigame/ChonAiDay_Gold.java:60-90`: thiếu hoàn trả `90%` khi chỉ có `1` người chơi; không lưu DB khi restart (`03_`).
2. `src/minigame/ChonAiDay_Gem.java:78,105`: nhãn *"hồng ngọc"* lệch với `LyTieuNuong` (*"ngọc xanh"*).
3. `src/npc_list/LyTieuNuong.java:105-110`: thắng `Kéo Búa Bao` cộng thẳng `pl.inventory.gold += reward` **thiếu kiểm tra tràn `LIMIT_GOLD`**!

Vì vậy, bổ sung **4 hoạt động xã hội KHÔNG đặt cược, KHÔNG mất tài sản**, tạo không khí cộng đồng mỗi tối & tăng D7/D30 lành mạnh:

### 5.2 Thiết Kế 4 Minigame Xã Hội (Zero-Rebuild 100%)

| # | Hoạt động | Vị trí / NPC Hook | Lịch & Cơ chế chơi (0 cờ bạc) | Phần thưởng lành mạnh |
|---:|---|---|---|---|
| **1** | **Đố Vui Vũ Trụ (`Dragon Ball Quiz`)** | `QuyLaoKame` (`map 5`) + Web/Chat Global | `19:30` T2/T4/T6 (`10` câu trắc nghiệm A/B/C/D, `20s`/câu về cốt truyện Dragon Ball & cơ chế server như Oxy Map `197`, Set THD). Trả lời qua menu NPC `ConstNpc` (`1025–1028`) hoặc chat số `1–4` | Đúng mỗi câu: `+1` **Vé Học Giả (`1975`)**; Top 5 nhanh nhất: `+3` Vé + tích điểm **`#33` Học Giả Vũ Trụ**; đổi Vé → `Vé Đổi Nội Tại (1979)`, `Xu Codex (1977)`, Ngọc khóa |
| **2** | **Guild Trivia (Đấu Trí Bang Hội)** | Kênh Bang (`Clan.java` chat) — Thứ 7 `20:00` | `10` câu hỏi nhanh giữa các bang hội; điểm cộng dồn theo thành viên bang trả lời đúng (cap `5` thành viên cao nhất/bang tránh bang đông áp đảo!) | Top 3 Bang nhận **EXP Bang**, `Rương Đồng/Bạc`, **+Điểm Mùa Giải `social`**, vinh danh Web Guild Hub (`04_`) |
| **3** | **Câu Cá Nhóm & Săn Kho Báu Co-Op** | Bờ biển **Đảo Kamê (`map 5`)** (`18:00–19:00` hằng ngày) & Bản đồ ngẫu nhiên | **Câu Cá:** Dùng `Mồi Câu Vũ Trụ (1974)` (miễn phí `5`/ngày từ điểm danh `04_`) tại bờ biển map `5`; buff **`+10%` tỷ lệ hiếm cho mỗi người đứng gần** (tối đa `+50%` = 6 người!). **Săn Kho Báu Co-Op:** Dùng `Bản Đồ (1976)` lập đội `2–5` người tìm tọa độ NPC/điểm ẩn ở `3` map; cùng mở rương chung (tất cả đều nhận phần!) | Cá hiếm đổi **Xu Codex (`1977`)**, Bùa, Ngọc khóa, tích điểm **`#34` Vua Câu Cá & Kho Báu**. Chống AFK: bắt nhấn xác nhận `1` trong `10s` khi cá cắn câu |
| **4** | **Tượng Vinh Danh Top Server (`FEATURE_STATUE_FLEX`)** | **Đảo Kamê (`map 5`)** — 3 bệ đá cạnh `QuyLaoKame` | **Flex xã hội không P2W:** Tự động sao chép ngoại hình (`head, body, leg, flagBag, aura`) + tên + danh hiệu + câu slogan `<= 40` ký tự (đã lọc từ cấm!) của **Top 1 Sức Mạnh / Top 1 Tháp Vô Tận (`01_`) / Top 1 Mùa Giải (`Mục 4`)**. **Zero-Rebuild:** dùng thực thể Player Clone (`plInfo.isCopy` tại `src/map/Zone.java:543`) hoặc `npc_template 85–87` (3 slot trống đã kiểm chứng ở `#121`/`#124`!) | Người chơi chạm/nói chuyện với Tượng để xem profile & nhận **`1` lần/ngày "Bái Phục / Thả Tim"** (`+5` Ngọc + buff **`+10%` TNSM 30 phút** cho cả người nhấn lẫn chủ tượng nhận `1` điểm nổi tiếng!) |

### 5.3 Lược Đồ DB (`trivia_*`, `social_activity_log`, `server_honor_statues`)
```sql
CREATE TABLE IF NOT EXISTS `trivia_questions` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `category` ENUM('LORE','GAME_MECH','GUILD') NOT NULL DEFAULT 'LORE',
  `question` VARCHAR(255) NOT NULL,
  `opt_a` VARCHAR(100) NOT NULL,
  `opt_b` VARCHAR(100) NOT NULL,
  `opt_c` VARCHAR(100) NOT NULL,
  `opt_d` VARCHAR(100) NOT NULL,
  `correct_opt` TINYINT UNSIGNED NOT NULL COMMENT '0=A, 1=B, 2=C, 3=D',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `trivia_session_results` (
  `session_id` BIGINT UNSIGNED NOT NULL,
  `mode` ENUM('SOLO','GUILD') NOT NULL DEFAULT 'SOLO',
  `participant_id` BIGINT NOT NULL COMMENT 'player_id hoặc clan_id',
  `correct_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `score` INT UNSIGNED NOT NULL DEFAULT 0,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`session_id`, `mode`, `participant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `server_honor_statues` (
  `slot_id` TINYINT UNSIGNED NOT NULL COMMENT '1=TopPower, 2=TopTower, 3=TopSeason',
  `player_id` BIGINT NOT NULL,
  `player_name` VARCHAR(64) NOT NULL,
  `head` SMALLINT NOT NULL,
  `body` SMALLINT NOT NULL,
  `leg` SMALLINT NOT NULL,
  `bag` SMALLINT NOT NULL DEFAULT -1,
  `slogan` VARCHAR(60) NOT NULL DEFAULT '',
  `likes_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`slot_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `statue_daily_likes` (
  `player_id` BIGINT NOT NULL,
  `slot_id` TINYINT UNSIGNED NOT NULL,
  `like_date` DATE NOT NULL,
  PRIMARY KEY (`player_id`, `slot_id`, `like_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## 6. Đồng Bộ Cờ `FEATURE_*` & `event_config.properties` / `web_event_state`

Bổ sung vào `src/event/EventManager.java` (sau dòng `89`), `event_config.properties`, `web/includes/events_live.php`, và `web_event_state` (mặc định **`false`** toàn bộ):

```properties
# --- Spec 05: Competitive Retention & Codex (Default OFF — Gradual Rollout) ---
FEATURE_CODEX=false
FEATURE_PITY_EXCHANGE=false
FEATURE_WORLD_BOSS_COOP=false
FEATURE_COMEBACK_BOOST=false
FEATURE_SEASON_PRESTIGE=false
FEATURE_TRIVIA_EVENT=false
FEATURE_STATUE_FLEX=false
```

```sql
-- web_event_state lưu 1 dòng JSON (id=1, events_json TEXT) tại sql/nro_dev_latest.sql:1421-1427
UPDATE `web_event_state`
SET `events_json` = JSON_SET(
      `events_json`,
      '$.FEATURE_CODEX', false,
      '$.FEATURE_PITY_EXCHANGE', false,
      '$.FEATURE_WORLD_BOSS_COOP', false,
      '$.FEATURE_COMEBACK_BOOST', false,
      '$.FEATURE_SEASON_PRESTIGE', false,
      '$.FEATURE_TRIVIA_EVENT', false,
      '$.FEATURE_STATUE_FLEX', false
    ),
    `source` = 'spec05_seed',
    `updated_at` = NOW()
WHERE `id` = 1;
```

*(Tương thích 100% với cấu trúc thực tế `web_event_state(id, events_json, source, updated_at)` — không ghi đè các cờ Sprint 4B/5 và `01_/02_/04_` đang có trong `events_json`!)*

---

## 7. Thứ Tự Triển Khai & Tích Hợp Vào Lộ Trình 12 Tuần (`00_`)

| Ưu tiên | Đợt (`00_`) | Cờ / Hạng mục | Effort | Lý do xếp hạng | Kiểm chứng trước khi bật Live |
|---:|:---:|---|:---:|---|---|
| **1** | **W1–W2** | Hotfix `Mob.java:817,930`, `ItemService.java:169,721-737`, `NPoint.java:1665` *(xóa dup `tdTriTue4`)*, `ChonAiDay_Gold` 90% refund, `LyTieuNuong` `LIMIT_GOLD` | **`S`** | Zero-risk bugfix làm sạch nền toán học trước khi bật Pity / Boost | Unit test xác suất SKH `20% ± 0.5%`, Cỏ 4 lá `+15%`, không âm/tràn vàng |
| **2** | **W4–W5** | **`FEATURE_PITY_EXCHANGE`** (`player_pity_counters`, `item 1964–1967`, `d2` SKH Pity `15 + 25:1`, BT4 `6/5`, `+10`, ĐTS `3:1`) | **`M`** | Đòn bẩy trực tiếp giảm churn P99 ngay trước Battle Pass W6 | Monte-Carlo check `N=20k`, test rollback khi túi đầy / disconnect |
| **3** | **W5–W6** | **`FEATURE_CODEX`** (`21 → 60+` Radar, `1871–1897` costumes, badges, `boss_endgame_logs`, badge `#30`) | **`M`** | Mục tiêu cày dài hạn F2P cực mạnh, 0 ảnh hưởng kinh tế vàng | Xác nhận trần PvE/PvP 50%, `0` query DB trong combat loop |
| **4** | **W6–W7** | **`FEATURE_COMEBACK_BOOST`** (offline `7+/14+`, cooldown `30d`, Rookie `15B SM` chỉ EXP) | **`S`** | Kéo user ngủ đông quay lại đúng lúc Battle Pass Mùa 1 đang nóng | Test acc giả lập offline `6/7/14` ngày, kiểm tra chặn `< 1.5B` |
| **5** | **W7–W8** | **`FEATURE_TRIVIA_EVENT`** + **`FEATURE_STATUE_FLEX`** (`map 5`, `1974–1976`, badges `#33–#34`) | **`S–M`** | Tạo không khí xã hội an toàn (phi cờ bạc) & flex cộng đồng | Test lọc từ cấm slogan Tượng, anti-AFK Câu Cá, cap `5` người/bang Trivia |
| **6** | **W9–W10** | **`FEATURE_WORLD_BOSS_COOP`** (`-988..-992`, Multi-Bar `2.0B`, Heroic Scaling, `1968–1971`, badge `#31`) | **`M–L`** | Đỉnh cao Co-Op server-wide, gom mọi tier người chơi cùng 1 mục tiêu | Load test `150` bot hit đồng thời trên `10` zone, verify `int`-safe HP & inbox claim |
| **7** | **W11–W12** | **`FEATURE_SEASON_PRESTIGE`** (`60d` ladder, `1978`, badge `#32`, reset mềm) | **`M`** | Khóa chặt giữ chân **`D60+`**, chống bão hòa sau khi Tháp/PvP/CS ổn định | Dry-run settlement cuối mùa, đảm bảo không đụng SM/trang bị gốc |

---

## 8. Nguồn Tham Khảo (Web Research)

1. **MapleStory Legion (Union) — Account-Wide Horizontal Progression & Grid Cap:** [MapleStory Wiki — Legion System](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQESO2NsimgCjqholH7D05F12N0AZTz5_oUWM6ZgBwMbDmvF56AH207L9KsfbAc7TMuq49nusliFA1nmYvzNTK2G1YF-E1GrWocT8BKposmvFV0D47BVcQyXnKB98NBFN26lGBf9sIg=)
2. **Lost Ark — Roster Level, Cards & Permanent Collectibles:** [Lost Ark Roster & Horizontal Collectibles Discussion](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQFFBMxleM5c1mlZ7D1m1hMK2iyhABwzX6cOeOT7OJMDO7UeH4x4WMr73lihgUvKP4hfPZFyoB26_XhdlV04O1Ohas1B4-AJDnEYsNf95kF00BCiiS4MVDqG6pfIuLdA26rotdbL6DSojTTH2891R0zQ_JhFWqTJfSAXZCJWwOF053ZUNYAvO1NVriSf_9gp_UNEc94fove9V3izsg==)
3. **Gacha Soft Pity, Hard Pity & Retention Economics (Genshin Impact / HSR):** [World Game Community — Pity System & Retention](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQF0DTq-xiRw2TzjW3XMo7W5QeWW6bANuOoKS6zjxeKuXh2CjXD-5sl1jPvNdjBIxitvDet4q9zHvD4u_GEhr57VypHJwxDF3FH4TOXH8b4zqLeQPGHxF1aAoZ1e_O_uXyB4pOUesUqGq-vzqdMr1stsKAS-EaP8HPLcYTUecF1aAoZ1eTrTrzciMhLsg==)
4. **Duplicate Recycling / Exchange Shop Economics (Embers & Starlight):** [Prydwen — Starlight & Embers Exchange Design](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHFxzIneEQrXF3nnLE0Je0fR4v50uu4riUzU3B2mr-PMzKjt91ikXHufPSzGNlVVFPR4ftKdOr_tUq0nWLc9fcqJvxdycDchTWwW7VSQTL3_YeLqjsgIwmcm3aTLLNSuFfXV2VoiaAh3E0r)
5. **Mobile RPG / MMORPG D1 / D7 / D30 Retention Benchmarks:**
   - [AppAgent — Mid-Core & RPG Retention Benchmarks](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQE1ljDx7wP6C4O0SEnPOcguGnQ_-21QkdhnDPkBxM-hjhf6FnpRDGok5mAFM1kbMbsG32ARAlU_Q_ph8OUy_uXZ6z0W3rIrUj7_8bGMwDUJ1h-kIHuvqm-NRWAVTexkzq8HW-jq1Y9cpasBbtUhCnFZMQ==)
   - [Mistplay — Mobile Game Retention Benchmarks by Genre](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQF7Ii06Hx4V139tDK8-63_OgnfOOze-wLh08RE2Gn7uM3-zlaIHgtBrMUGuvanzZktO9M1zAenLkYxnqwhjILdptQw6Rt-nUXJ4I18YDbdcwU8vcIOYTHIufGGWzlgXcBJZPCZFD_qNUBxZ6lf67cmOF9tRyYtTEhOxzEiGIr4=)
   - [AppsFlyer — RPG Cohort Retention Trends](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQF0HjOT9BePDfQZLS-0LySSKW61wSHJu2BJY9Cfub6KIDaQ9R0hRZGJKel6D-8fWJdYSu6zaMcdoDLgsM7I5txXF5Sdef0KFWxX9FQAqpBp0MlZVrluTczV2B74AU6rUd-oKKJYzTWZO8X07ND1IqflJ59rt4eQ93bDiQhkgL9SK0LRT7akz0NENqQt)
   - [Galaxy4Games — GameAnalytics Cross-Genre Benchmarks](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQEHvgZw8EGU3fbdzwLuMAZgBnWWuC8KRBlIjuAIDoms5_Eb1bBbl5idF5aoAoSJusEqYPX4Y0QHUnMlSZnhbd-36tpEVO31Ap2lvk1Vw57Kh7Z2GtjVzcnodMqg1mZt962SygYgNChE3cn5rQjgAvQ3iTZdTlkI8XIlSdkFFSB97rgLahcTm3Baee4Bl89KHPKm0yCNqBejFdpL1ltVisBU15Ig6d2l6Zs=)
   - [AsoHot — iOS vs Android RPG Retention Multipliers](https://vertexaisearch.cloud.google.com/grounding-api-redirect/AUZIYQHDwU5RFWDvQk8kAdt8U8T_9jP6Z9Y2cQVKs5pAcGJ6imJ-9gnVDOR151nY5kLt3yPU5Ii6I8CUEpO9jFPI6QCqB0exs6lSt3JPCohiG3LHqc0-1BlpI7MRy7-3yoxt9OpnkFYpV0iQR5bhiAx3Vjsuv2p-ZnkL-5A=)
