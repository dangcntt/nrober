# Thiết Kế Event Engine 2.0 (Config-Driven) & Lịch Vận Hành LiveOps 6 Tháng (26 Tuần, 01–06/2027)

> **Trạng thái:** Bản thiết kế sẵn sàng triển khai (Wave 5 — LiveOps Architecture & Calendar).  
> **Phạm vi kiểm toán:** Chỉ-đọc (read-only) trên `src/event/`, `src/event_list/`, `src/ievent/`, `src/mob/Mob.java`, `src/npc_list/`, `src/boss/`, `src/map/service/NpcManager.java`, `src/services_func/UseItem.java`, `src/server/webadmin/WebAdminCodec.java`, `src/server/webadmin/WebAdminApiHandler.java`, `web/admin/api.php`, `web/includes/events_live.php`, `web/noel/index.php`, `event_config.properties`, `sql/nro_dev_latest.sql`.  
> **Liên kết chéo:** [`00_MASTER_FEATURE_ROADMAP_2026.md`](00_MASTER_FEATURE_ROADMAP_2026.md) · [`01_ENDGAME_CLAN_TOWER_PVP_SPEC.md`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [`02_ECONOMY_REBIRTH_PET2_SPEC.md`](02_ECONOMY_REBIRTH_PET2_SPEC.md) · [`03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md`](03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md) · [`04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) · [`05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md`](05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md) · [`06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md`](06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) · [`sql_drafts/README.md`](sql_drafts/README.md).  
> **Ràng buộc an toàn:** Zero-Rebuild `100%` (không bắt build lại Unity `e4b0f75c3` / J2ME `6a6a2bf6b`), giữ cứng quy tắc **tối đa 1 sự kiện lễ hội chính tại 1 thời điểm**, tuyệt đối **không đụng `posts #124–#128`**, hiệu chỉnh kinh tế theo chuẩn **`S2b` (`#125`)**.

---

## 1. Kiểm Toán Hiện Trạng Hệ Thống Sự Kiện Hardcoded

### 1.1 Bản đồ phân tán `EventManager.` trên toàn mã nguồn
Quét đệ quy toàn bộ `src/**/*.java` phát hiện **`226` tham chiếu `EventManager.`** rải rác trên **`53` tệp Java** (không kể `web/` và `event_config.properties`). Mọi thao tác thêm sự kiện mới, chỉnh tỷ lệ rơi nguyên liệu hay sửa công thức đổi quà hiện đều phải **sửa code Java, biên dịch lại JAR và khởi động lại server**.

| Nhóm tệp | Số tham chiếu | Tệp tiêu biểu & dòng thực tế | Hành vi đang bị hardcode |
|---|---:|---|---|
| **Cầu nối WebAdmin** | **`81`** | `WebAdminCodec.java` (`69`), `WebAdminApiHandler.java` (`7`), `WebAdminGameOps.java` (`5`) | Khai báo tĩnh `eventDefinitions()` (`:659-782`), copy-paste 28 cờ boolean trong `readEventConfig()` (`:784-832`) & `applyAndSaveEventConfig()` (`:834-919`), hardcode kiểm tra hiển thị NPC tại `isEventNpcVisible()` (`WebAdminApiHandler.java:3216-3224`). |
| **Quái & Rơi đồ (`Mob`)** | **`14`** | `src/mob/Mob.java:686-768, 825-834` | 11 khối `if (EventManager.X && Util.isTrue(...))` nối tiếp nhau trong `mobReward()`, hardcode thẳng Item ID (`886–889, 1311–1312, 1459–1463, 1444–1447, 585, 899, 901, 1357, 1093–1097, 399, 752–753, 1575, 1544–1549, 1220–1222, 1558, 1505, 1507–1508, 1612, 1798–1802, 1778`) và tỷ lệ rơi (`2%/4%/5%`). |
| **Lõi `EventManager` & `ServerManager`** | **`17`** | `src/event/EventManager.java` (`10`), `src/server/ServerManager.java` (`7`, `:139-159`) | 22 cờ sự kiện + 6 cờ `FEATURE_*` + `MAX_ACTIVE_MAIN_TASK` tĩnh; 5 thread Boss riêng (`LunarNewYearEventManager`, `TrungThuEventManager`, `HalloweenEventManager`, `ChristmasEventManager`, `HungVuongEventManager`); `enforceSingleMainSeasonalEvent()` (`:114-127`) chỉ khóa 9 cờ lễ hội cứng. |
| **NPC & Công thức đổi quà** | **`49`** | `NpcManager.java` (`9`), `NoiBanh.java` (`6`), `SuKienTongHopNpc.java` (`6`), `Whis.java` (`6`), `Bill.java` (`4`), `GokuSSJ.java` (`4`), `CayThongNoelNpc.java` (`2`), `DuongTangEventNpc.java` (`2`), `QuyLaoKame.java` (`2`), `ThoDaiCaNpc.java` (`2`), `TrungThuNpc.java` (`2`), `LyTieuNuong.java` (`2`), `VuaHung.java` (`2`), `XeNuocMia.java` (`2`), `OngGiaNoelNpc.java` (`2`), `BaHatMit.java` (`2`), `Tapion.java` (`1`), `ChiChi.java` (`1`) | Tọa độ NPC, menu text, công thức đổi đồ và điểm cộng Đua Top (`player.point_sukien += ...`) bị đóng cứng trong từng class Java. Ví dụ: `NoiBanh.java` (`198` dòng) tách cứng nhánh `HUNG_VUONG`/`TRUNG_THU`; `SuKienTongHopNpc.java` (`288` dòng) gộp cứng `HALLOWEEN`/`8-3`/`VALENTINE`. |
| **Boss & Thả Rơi** | **`22`** | `src/boss/Boss.java:176-184` (`5`), `BossManager.java:188-189` (`2`), `VegitoUltraEgoBoss.java` (`3`), `GogetaUIEgoBoss.java` (`3`), `DarkKingFu.java`, `Cumber.java`, `FuNgucTu.java`, `BrolySuperBoss.java`, `UltimateHearts.java`, `ChuaTeThanhCo.java`, `HeeterGas.java`, `BlackFide.java`, `CellMax.java`, `OngGiaNoel.java`, `LanCon.java` (`1` mỗi tệp) | Phân bổ `Boss` vào `5` EventManager con dựa theo class; tỷ lệ rơi Đá `+10` / BT4 / ĐTS (`15%–40%`) gắn trực tiếp vào từng class Boss. |
| **UseItem / Khác** | **`25`** | `UseItem.java:722,743,1562,1911` (`4`), `TimeUtil.java` (`4`), `NgocRongNamecService.java` (`3`), `combine/*.java` (`12`), `Shenron_Service.java` (`2`), `ShenronEvent.java` (`1`), `ItemMapService.java` (`1`), `TaskService.java` (`2`), `NpcFactory.java` (`2`), `Service.java` (`1`), `Player.java` (`1`) | Mở/gói hộp quà Valentine (`1505–1511`), đổi thức ăn Vu Lan (`1798–1805`), check `isNoelBox` ở `ItemMapService.java:28`, khóa cứng danh sách `event_config.properties` (`31` dòng). |

### 1.2 Kiểm toán `src/event_list/*.java` & lớp nền `Event.java` / `IEvent.java`
- `src/ievent/IEvent.java` (`19` dòng) và `src/event/Event.java` (`76` dòng) đã có 2 hàm rỗng chưa từng được dùng: **`itemMap()`** và **`itemBoss()`** — chứng tỏ kiến trúc ban đầu có ý định tách rơi đồ nhưng bị bỏ ngỏ, dồn hết vào `Mob.java`!
- `src/event_list/` chỉ có **`8` class cực mỏng** (`11–27` dòng/class), thực chất chỉ gọi `createNpc(mapId, npcId, x, y)` và `createBoss(bossId, total)`:
  - `Christmas.java` (`23` dòng): 4 NPC + `ONG_GIA_NOEL` (`30`), `GOKU_SANTA` (`3`), `CHI_CHI_TUAN_LOC` (`3`).
  - `Halloween.java` (`23` dòng): 4 NPC `EVENT` (`75`) + `BIMA` (`10`), `MATROI` (`10`), `DOI` (`10`).
  - `HungVuong.java` (`22` dòng): 5 NPC (`HUNG_VUONG`, `NOI_BANH`) + `THUY_TINH` (`10`).
  - `TrungThu.java` (`27` dòng): 8 NPC (`NOI_BANH`, `TRUNG_THU`, `THO_DAI_CA`) + `KHIDOT` (`10`), `NGUYETTHAN` (`10`), `THO_DAI_CA_BOSS` (`5`).
  - `LunarNewYear.java` (`19` dòng): 2 NPC `DUONG_TANG` + `LAN_CON` (`10`).
  - `InternationalWomensDay.java` (`15` dòng): 4 NPC `EVENT` (`75`).
  - `Default.java` (`14` dòng): `BROLY` (`30`).
  - `TopUp.java` (`11` dòng): class rỗng.
  - **Thiếu hẳn class cho `SUMMER_EVENT`, `VU_LAN_FOOD_EVENT`, `VALENTINE_EVENT`** (đang rải rạc trong `EventManager.syncRuntime():204-216`, `Bill.java`, `XeNuocMia.java`, `ChiChi.java`, `SuKienTongHopNpc.java`).

### 1.3 Kiểm toán lớp Web Portal & DB hiện tại (`events_live.php`, `web/noel/index.php`, `nro_dev_latest.sql`)
- **`event_config.properties` (`31` dòng):** File flat-key không có ngày bắt đầu/kết thúc, không có version, không có phân quyền đổi từng thông số (rơi đồ/công thức/mốc thưởng). Đang bật `CHRISTMAS=true`, `FREE_GEM_DAILY_EVENT=true`, `FEATURE_NEW_MAPS_193_200=true`, `FEATURE_MAP_197_OXY=true`, `FEATURE_MAPS_195_196=true`.
- **`sql/nro_dev_latest.sql` (`42` bảng):**
  - `web_event_state` (`L1421-1436`): chỉ lưu 1 dòng (`id=1`) JSON boolean phẳng (`source='sql_seed'`), đang **thiếu 5 cờ Sprint 4B/5** (đã nêu ở `00_` / `04_` và đã có backfill trong `sql_drafts/draft_sprint6_tower_battlepass.sql:33-94`).
  - `posts` (`L1075`, `33` bài, `AUTO_INCREMENT=126`): `#109` (Noel), `#111` (Trung Thu), `#112` (bài gộp cũ luôn ẩn), `#116` (Tết), `#117` (Halloween), `#118` (8/3), `#119` (Hùng Vương), `#120` (Hè), `#121` (Vu Lan), `#122` (Valentine), `#123` (S4B Maps `193/197/200`), `#125` (Set Thần Hủy Diệt SKH). **Lưu ý:** `#124` (S5) không có trong dump gốc nhưng đã được dự phòng độc quyền bởi `00_`/`03_`/`04_`; `#126–#128` đã được giữ chỗ bởi `sql_drafts/` (**`trangthai=1`** = ẩn/draft; `0 = visible, 1 = hidden/draft` theo `web/includes/events_live.php:687-692`).
- **`web/includes/events_live.php` (`983` dòng):**
  - Hardcode hơn `650` dòng catalog metadata (`web_events_catalog()`), công thức đổi quà, quà Top 1–10, điểm Đua Top và nhiệm vụ. Mọi thay đổi ở Java phải sửa tay lại cả mảng PHP.
  - Điểm sáng cần **giữ và mở rộng**: cơ chế fallback 3 tầng (`live_bridge` → `database web_event_state` → `event_config.properties`) và `web_events_sync_forum_visibility()` (`L670-699`) tự bật đúng 1 bài hướng dẫn tương ứng sự kiện chính đang mở.
- **`web/noel/index.php` (`584` dòng):**
  - Hardcode `$targetSnow = 200000;` (`L32`) và mảng `$milestones` 4 mốc (`10%/25%/50%/100%`, `L57-93`) chỉ dành riêng cho `CHRISTMAS`. Khi chuyển sang Tết / Hè / Trung Thu, không có khung tiến độ mốc server động tương đương.
  - Banner ảnh (`../images/bannerNoelQ.png` ở `L118`) cũng đang hardcode cho Noel thay vì đọc từ cấu hình sự kiện.
- **`WebAdminCodec.java:834` (`applyAndSaveEventConfig`) & `web/admin/api.php:1845` (`events_save`):**
  - Chỉ bật/tắt cờ boolean; chưa có kiểm tra chồng lấp lịch, chưa có chế độ Draft/Dry-run, chưa có rollback phiên bản, chưa có cảnh báo webhook trực tiếp khi đổi cờ, và **thiếu hoàn toàn cơ chế khóa trần tỷ lệ rơi (`rate-cap guard`)** cho các vật phẩm kinh tế nhạy cảm như Thỏi vàng `457`.

---

## 2. Kiến Trúc Event Engine 2.0 (Config-Driven Dynamic Event Framework)

### 2.1 Sơ đồ tích hợp tổng thể (Tái sử dụng `feature_flag_schedule` & `OpsAlertNotifier`)

```mermaid
flowchart LR
    subgraph Admin["Web Admin — Live Event Builder"]
        UI["UI Draft / Preview / Diff"]
        VAL["PHP Pre-Validate + CSRF"]
    end
    subgraph JavaCore["Java Game Server (Port 18080 Bridge)"]
        BR["WebAdminApiHandler<br/>event_v2_*"]
        GUARD["EventConfigValidator<br/>Rate-Cap + Single-Main Guard"]
        ENG["EventEngine 2.0<br/>In-Memory Immutable Snapshot"]
        SCH["FeatureFlagScheduler<br/>+ EventMiniScheduler"]
        OBS["OpsAlertNotifier<br/>Discord / Telegram"]
    end
    subgraph Storage["MySQL 8.0+ / MariaDB 10.3+"]
        DB["event_definitions<br/>event_drop_rules<br/>event_npc_overrides<br/>event_shop_offers<br/>event_reward_milestones<br/>event_milestone_claims<br/>event_mini_schedule<br/>event_audit_logs"]
        FFS["feature_flag_schedule<br/>(từ 04_)"]
        WES["web_event_state<br/>+ posts #129+"]
    end
    subgraph Runtime["Điểm móc Game Runtime"]
        MOB["Mob.mobReward()"]
        NPC["NpcManager / EventNpcRouter"]
        BOSS["Boss.dropItem()"]
        WEB["events_live.php / noel/index.php"]
    end

    UI --> VAL --> BR --> GUARD
    GUARD -->|"Reject nếu vượt trần"| UI
    GUARD -->|"Atomic TX + Version bump"| DB
    DB --> ENG
    FFS --> SCH --> ENG
    ENG --> OBS
    ENG --> WES --> WEB
    ENG --> MOB
    ENG --> NPC
    ENG --> BOSS
```

**Nguyên tắc bất biến của Event Engine 2.0:**
1. **Immutable Snapshot & Zero-Lock Read:** `EventEngine` nạp toàn bộ cấu hình đang hiệu lực thành 1 đối tượng `volatile EventRuntimeSnapshot` bất biến trong RAM (lookup `O(1)` theo `eventKey` / `mapId` / `npcTempId`). Luồng đánh quái/boss không bao giờ query MySQL hay bị `synchronized` chặn.
2. **Single-Active-Seasonal-Event Guard (Cấp DB + Java + Web):** Chỉ cho phép **tối đa 1** sự kiện có `event_type = 'SEASONAL_MAIN'` ở trạng thái `ACTIVE` cùng lúc. Mọi yêu cầu `publish` / `schedule` vi phạm đều bị từ chối bằng mã lỗi `ERR_CONFLICT_MAIN_EVENT` hoặc chuyển nguyên tử (tắt sự kiện cũ → thu hồi boss/NPC → bật sự kiện mới → đồng bộ `web_event_state` + ẩn/hiện bài forum).
3. **Tái sử dụng trọn vẹn hạ tầng `04_`:**
   - **Lập lịch:** `feature_flag_schedule` (`draft_sprint6`) giữ vai trò công tắc cấp cao (`FEATURE_*` & cờ lễ hội chính), `event_mini_schedule` bổ sung khung giờ lặp lại theo ngày/tuần cho mini-event.
   - **Cảnh báo:** Mọi hành động `PUBLISH`, `ROLLBACK`, `AUTO_SWITCH`, `RATE_CAP_REJECTED` và `MILESTONE_UNLOCKED` đều gọi `OpsAlertNotifier` (có cooldown `60s` chống spam Discord `429`).
   - **Trả quà an toàn:** Toàn bộ thưởng mốc sự kiện (`event_milestone_claims`) và đua top ghi qua **`player_reward_inbox`** (atomic claim khi vào game / gặp NPC — không tái dùng `player_buff_item` đang có race condition!).
4. **Không cắt phần nguyên tỷ lệ rơi:** Mọi xác suất trong Event Engine 2.0 dùng **basis points nguyên `1..10000` (`0.01% – 100.00%`)**, loại bỏ hoàn toàn lỗi `(int)(1 * 1.15) == 1` của `Mob.java:817,930` (đã xác minh ở `#125` & `TD-26` trong `06_`).

### 2.2 Lược đồ Cơ sở dữ liệu (8 Bảng Mới — Idempotent, MySQL 8.0+ / MariaDB 10.3+)

```sql
SET NAMES utf8mb4;

-- 1. Định nghĩa sự kiện tổng (nguồn chân lý duy nhất thay cho web_events_catalog() + event_config)
CREATE TABLE IF NOT EXISTS `event_definitions` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_key` VARCHAR(64) NOT NULL COMMENT 'VD: LUNNAR_NEW_YEAR, MINI_X2_TNSM_WKND',
  `legacy_flag_key` VARCHAR(64) NULL COMMENT 'Map 1-1 về EventManager.* trong giai đoạn Strangler-Fig',
  `event_type` ENUM('SEASONAL_MAIN','SEASONAL_PARALLEL','MINI_WEEKLY','ACTIVITY_TIMED') NOT NULL,
  `title` VARCHAR(120) NOT NULL,
  `short_label` VARCHAR(40) NOT NULL DEFAULT '',
  `subtitle` VARCHAR(255) NOT NULL DEFAULT '',
  `badge_label` VARCHAR(32) NOT NULL DEFAULT '',
  `banner_path` VARCHAR(255) NOT NULL DEFAULT 'images/banner_default.png',
  `forum_post_id` INT NULL COMMENT 'ID bài viết hướng dẫn (giữ nguyên #109..#122 hoặc mới #129+)',
  `status` ENUM('DRAFT','SCHEDULED','ACTIVE','PAUSED','ENDED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
  `priority` SMALLINT NOT NULL DEFAULT 100,
  `start_at` DATETIME NULL,
  `end_at` DATETIME NULL,
  `server_target_points` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = không dùng thanh tiến độ toàn server',
  `config_version` INT UNSIGNED NOT NULL DEFAULT 1,
  `ui_meta_json` JSON NULL COMMENT 'steps[], point_rules[], notes[], wishes[], top_rewards[], quests[]',
  `boss_spawn_json` JSON NULL COMMENT '[{boss_id:-988, qty:1, respawn_sec:3600, maps:[105,106,107]}]',
  `rollback_snapshot_json` JSON NULL COMMENT 'Snapshot phiên bản trước khi publish để 1-click rollback',
  `updated_by` VARCHAR(50) NOT NULL DEFAULT 'system',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evdef_key` (`event_key`),
  KEY `idx_evdef_type_status` (`event_type`, `status`, `start_at`, `end_at`),
  KEY `idx_evdef_legacy` (`legacy_flag_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Luật rơi đồ động cho quái / boss / phó bản (Basis points 1..10000)
CREATE TABLE IF NOT EXISTS `event_drop_rules` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `source_type` ENUM('MOB','BOSS','DUNGEON','BOX') NOT NULL DEFAULT 'MOB',
  `source_filter_json` JSON NULL COMMENT '{"map_ids":[105,106,107],"boss_ids":[],"exclude_maps":[0,7,14],"min_power":0}',
  `drop_pool_json` JSON NOT NULL COMMENT '[{"item_id":1459,"qty_min":1,"qty_max":1,"weight":100,"options":[]}]',
  `rate_bp` SMALLINT UNSIGNED NOT NULL COMMENT 'Tỷ lệ kích hoạt rule: 1 = 0.01%, 500 = 5.00%',
  `apply_clover_bonus` TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Tính Cỏ 4 lá theo double, cấm truncate int',
  `daily_player_cap` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = không giới hạn/ngày',
  `priority` SMALLINT NOT NULL DEFAULT 100,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `note` VARCHAR(160) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_evdrop_event_src` (`event_id`, `enabled`, `source_type`),
  CONSTRAINT `fk_evdrop_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Ghi đè NPC, vị trí & menu/công thức đổi quà động (thay NoiBanh/SuKienTongHopNpc hardcoded)
CREATE TABLE IF NOT EXISTS `event_npc_overrides` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `npc_temp_id` SMALLINT NOT NULL COMMENT 'Tái dùng NPC sẵn có < 85 (Zero-Rebuild)',
  `map_id` SMALLINT NOT NULL,
  `pos_x` SMALLINT NOT NULL,
  `pos_y` SMALLINT NOT NULL,
  `override_mode` ENUM('SPAWN','MOVE','HIDE','MENU_ATTACH') NOT NULL DEFAULT 'SPAWN',
  `menu_title` VARCHAR(200) NOT NULL DEFAULT '',
  `menu_options_json` JSON NULL COMMENT 'Danh sách tab/menu & recipe_id liên kết tới event_shop_offers',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evnpc_slot` (`event_id`, `npc_temp_id`, `map_id`),
  KEY `idx_evnpc_map` (`map_id`, `enabled`),
  CONSTRAINT `fk_evnpc_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Cửa hàng & Công thức ghép/đổi quà sự kiện (Server-validated, S2b safe)
CREATE TABLE IF NOT EXISTS `event_shop_offers` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `offer_code` VARCHAR(48) NOT NULL,
  `npc_temp_id` SMALLINT NOT NULL DEFAULT 75,
  `offer_type` ENUM('EXCHANGE','CRAFT','SHOP_GOLD','SHOP_GEM','SHOP_RUBY') NOT NULL,
  `cost_gold` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `cost_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `cost_ruby` INT UNSIGNED NOT NULL DEFAULT 0,
  `cost_items_json` JSON NULL COMMENT '[{"item_id":1459,"qty":10}]',
  `reward_items_json` JSON NOT NULL COMMENT '[{"item_id":1449,"qty_min":1,"qty_max":1,"weight":100,"expire_days":0,"bind_opt30":1,"options":[]}]',
  `min_empty_bag_slots` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `event_points` INT UNSIGNED NOT NULL DEFAULT 0,
  `limit_per_player` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = không giới hạn cá nhân',
  `limit_per_day` INT UNSIGNED NOT NULL DEFAULT 0,
  `limit_server_stock` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = không giới hạn kho server',
  `sold_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evshop_code` (`event_id`, `offer_code`),
  KEY `idx_evshop_npc` (`event_id`, `npc_temp_id`, `enabled`),
  CONSTRAINT `fk_evshop_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Mốc thưởng cá nhân & toàn máy chủ (thay thế $milestones hardcoded trong web/noel/index.php)
CREATE TABLE IF NOT EXISTS `event_reward_milestones` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `scope` ENUM('SERVER','PLAYER','CLAN','TOP_RANK') NOT NULL DEFAULT 'SERVER',
  `milestone_code` VARCHAR(40) NOT NULL,
  `threshold_value` INT UNSIGNED NOT NULL COMMENT 'Điểm / % mốc (VD: 20000, 50000) hoặc hạng max (VD: 1, 3, 10)',
  `title` VARCHAR(120) NOT NULL,
  `display_pct` TINYINT UNSIGNED NULL COMMENT 'Dùng render thanh tiến độ Web (10, 25, 50, 100)',
  `giftcode_hint` VARCHAR(40) NULL,
  `reward_items_json` JSON NOT NULL COMMENT '[{"item_id":457,"qty":1,"bind_opt30":1,"img":"assets/...","label":"..."}]',
  `reward_gold` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `reward_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `reward_ruby` INT UNSIGNED NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evms_code` (`event_id`, `milestone_code`),
  KEY `idx_evms_scope` (`event_id`, `scope`, `threshold_value`),
  CONSTRAINT `fk_evms_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Sổ chống nhận trùng mốc thưởng (giao qua player_reward_inbox)
CREATE TABLE IF NOT EXISTS `event_milestone_claims` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `milestone_id` INT UNSIGNED NOT NULL,
  `event_id` INT UNSIGNED NOT NULL,
  `player_id` INT NOT NULL,
  `account_id` INT NOT NULL,
  `inbox_ref_key` VARCHAR(96) NOT NULL COMMENT 'Khớp player_reward_inbox.ref_key',
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_evclaim_once` (`milestone_id`, `player_id`),
  KEY `idx_evclaim_event_player` (`event_id`, `player_id`),
  CONSTRAINT `fk_evclaim_ms` FOREIGN KEY (`milestone_id`) REFERENCES `event_reward_milestones` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Lịch xoay vòng Mini-Event hàng tuần / cuối tuần (bổ sung cho feature_flag_schedule ở 04_)
CREATE TABLE IF NOT EXISTS `event_mini_schedule` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_id` INT UNSIGNED NOT NULL,
  `schedule_name` VARCHAR(100) NOT NULL,
  `day_of_week_mask` TINYINT UNSIGNED NOT NULL COMMENT 'Bitmask: CN=1, T2=2, T3=4, T4=8, T5=16, T6=32, T7=64 (T7+CN=65)',
  `start_time` TIME NOT NULL,
  `end_time` TIME NOT NULL,
  `multiplier_json` JSON NULL COMMENT '{"tnsm":2.0,"event_drop_bp_mult":1.2,"gold_cap_mult":1.0}',
  `auto_post_id` INT NULL,
  `valid_from` DATE NULL,
  `valid_to` DATE NULL,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `last_triggered_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  KEY `idx_evmini_active` (`enabled`, `valid_from`, `valid_to`),
  CONSTRAINT `fk_evmini_event` FOREIGN KEY (`event_id`) REFERENCES `event_definitions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Nhật ký kiểm toán bất biến mọi thao tác Builder & Validator
CREATE TABLE IF NOT EXISTS `event_audit_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `event_key` VARCHAR(64) NOT NULL,
  `action` ENUM('DRAFT_SAVE','VALIDATE_FAIL','PUBLISH','ROLLBACK','PAUSE','AUTO_START','AUTO_END','MINI_TRIGGER') NOT NULL,
  `actor` VARCHAR(50) NOT NULL,
  `config_version` INT UNSIGNED NOT NULL DEFAULT 0,
  `diff_json` JSON NULL,
  `error_code` VARCHAR(64) NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_evaudit_key_time` (`event_key`, `created_at`),
  KEY `idx_evaudit_action_time` (`action`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 2.3 Cấu trúc JSON định nghĩa mẫu (`CHRISTMAS` chuyển đổi sang Event Engine 2.0)

```json
{
  "event_key": "CHRISTMAS",
  "legacy_flag_key": "CHRISTMAS",
  "event_type": "SEASONAL_MAIN",
  "title": "Sự Kiện Giáng Sinh — Đại Hội Bông Tuyết",
  "short_label": "Giáng Sinh",
  "badge_label": "Noel",
  "banner_path": "images/bannerNoelQ.png",
  "forum_post_id": 109,
  "server_target_points": 200000,
  "boss_spawn_json": [
    { "boss_id": -75, "name": "ONG_GIA_NOEL", "qty": 30, "respawn_sec": 300, "maps": [] },
    { "boss_id": "GOKU_SANTA", "qty": 3, "respawn_sec": 1800, "maps": [105, 106, 107] },
    { "boss_id": "CHI_CHI_TUAN_LOC", "qty": 3, "respawn_sec": 1800, "maps": [105, 106, 107] }
  ],
  "drop_rules": [
    {
      "source_type": "MOB",
      "source_filter_json": { "map_ids": [105, 106, 107] },
      "rate_bp": 500,
      "apply_clover_bonus": true,
      "drop_pool_json": [
        { "item_id": 1459, "qty_min": 1, "qty_max": 1, "weight": 20 },
        { "item_id": 1460, "qty_min": 1, "qty_max": 1, "weight": 20 },
        { "item_id": 1461, "qty_min": 1, "qty_max": 1, "weight": 20 },
        { "item_id": 1462, "qty_min": 1, "qty_max": 1, "weight": 20 },
        { "item_id": 1463, "qty_min": 1, "qty_max": 1, "weight": 20 }
      ]
    }
  ],
  "milestones": [
    { "scope": "SERVER", "milestone_code": "NOEL_M1", "threshold_value": 20000, "display_pct": 10, "title": "Mốc 1: Khởi Tạo Khung Tuyết" },
    { "scope": "SERVER", "milestone_code": "NOEL_M2", "threshold_value": 50000, "display_pct": 25, "title": "Mốc 2: Choàng Khăn Đỏ & Mũ Noel" },
    { "scope": "SERVER", "milestone_code": "NOEL_M3", "threshold_value": 100000, "display_pct": 50, "title": "Mốc 3: Quyền Trượng Ngọc Rồng Băng" },
    { "scope": "SERVER", "milestone_code": "NOEL_M4", "threshold_value": 200000, "display_pct": 100, "title": "Mốc 4: Người Tuyết Thần Long (Full Màu)" }
  ]
}
```

### 2.4 Cổng kết nối `feature_flag_schedule` (`04_`) & `OpsAlertNotifier`
- **`FeatureFlagScheduler` mở rộng (không tạo thread trùng):**
  - Dùng chung `ScheduledExecutorService` (tần suất `30s/tick`) của `FeatureFlagScheduler` (`04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md` Mục 5.4).
  - Mỗi tick xử lý 3 việc theo đúng thứ tự:
    1. Kiểm tra `feature_flag_schedule` (bật/tắt `FEATURE_*` hoặc lễ hội chính).
    2. Kiểm tra `event_definitions` có `status IN ('SCHEDULED','ACTIVE')` đến giờ `start_at` / `end_at` → thực thi `publish()` / `end()` tự động.
    3. Kiểm tra `event_mini_schedule` khớp `day_of_week_mask` & `start_time..end_time` (múi giờ `Asia/Ho_Chi_Minh`) → bật/tắt modifier `x2 TNSM`, Boss/Drop multiplier mà **không chạm** sự kiện lễ hội chính.
- **`OpsAlertNotifier` webhook triggers:**
  - `EVENT_PUBLISHED` (kèm `event_key`, `version`, `actor`, tóm tắt diff).
  - `EVENT_AUTO_SWITCHED` (từ Scheduler, kèm trạng thái trước/sau và bài forum đã mở).
  - `EVENT_ROLLED_BACK` (mức `WARN`).
  - `EVENT_VALIDATION_BLOCKED` (mức `HIGH` — khi có ai gửi tỷ lệ vượt trần như `457` drop `100%`!).
  - `EVENT_SERVER_MILESTONE` (mốc `10%/25%/50%/100%` toàn máy chủ vừa mở khóa).

---

## 3. Lộ Trình Di Trú Strangler-Fig (Không Làm Gián Đoạn Sự Kiện Live)

Mục tiêu: thay dần `226` tham chiếu `EventManager.*` trong `src/` mà **không phải viết lại 1 lượt**, luôn có thể lùi ngay về code cũ chỉ bằng cách tắt cờ **`FEATURE_EVENT_ENGINE_V2=false`**.

| Pha | Thời lượng | Phạm vi mã nguồn | Cơ chế song song (Fallback) | Điều kiện qua pha (Exit Gate) |
|:---:|:---:|---|---|---|
| **M0 — Shadow Loader** | 2 ngày | Thêm `src/event/engine/EventEngine.java`, `EventRuntimeSnapshot.java`, `EventConfigValidator.java`, `EventDao.java`. Giữ nguyên toàn bộ `EventManager.*`. | `FEATURE_EVENT_ENGINE_V2=false`: nạp 8 bảng DB vào RAM lúc boot nhưng **chỉ log so sánh** (shadow diff) với `EventManager.*`. | `0` lỗi parse; shadow diff khớp `100%` với sự kiện Noel đang bật & `web_event_state`. |
| **M1 — Unified Gate (`isActive`)** | 3 ngày | Thay dần các điều kiện `if (EventManager.X)` sang **`EventEngine.isActive("X")`** (ưu tiên `NpcManager.java`, `WebAdminApiHandler.isEventNpcVisible`, `UseItem.java`, `Bill.java`). | `EventEngine.isActive(key)` kiểm tra: nếu `!FEATURE_EVENT_ENGINE_V2` → đọc boolean `EventManager` cũ; ngược lại → đọc snapshot RAM V2. | Đổi sự kiện nóng từ Web Admin làm NPC/menu cập nhật `< 2s`, `0` NPE. |
| **M2 — Unified Drop Pipeline (`rollDrops`)** | 4 ngày | Thay 11 khối `if` trong `Mob.java:686-768` & rơi đồ Boss bằng **`EventEngine.rollDrops(ctx, outList)`**. Gắn **`EventEngine.getTnsmMultiplier(mapId)`** cho mini-event `x2 TNSM`. | Bật thử trước cho 1 sự kiện (`SUMMER_EVENT` trên staging), đối chiếu tỷ lệ Monte-Carlo `100,000` kills. | Độ lệch tỷ lệ `< ±0.05%`; xóa hoàn toàn `(int)` truncation trên Cỏ 4 lá (`1634`). |
| **M3 — Data-Driven NPC & Shop** | 5 ngày | Đưa `NoiBanh.java` & `SuKienTongHopNpc.java` đọc công thức từ `event_shop_offers` qua `EventNpcRouter`. Các sự kiện mới (hoặc sự kiện nhỏ như Vu Lan/Valentine) chạy 100% bằng JSON/DB. | Giữ lại các NPC cơ chế đặc biệt (`LanCon` đi theo, `VuaHung` trồng dưa hấu phiên giờ, `Rồng Băng` 5 điều ước) dưới dạng handler plugin đăng ký theo `handler_key`. | Tạo mới 1 sự kiện đổi quà hoàn chỉnh trên staging mà **0 dòng Java mới, 0 restart server**. |
| **M4 — Web Portal Convergence** | 3 ngày | Nâng cấp `web/includes/events_live.php` đọc API `event_v2_public_snapshot` (fallback `event_definitions` DB → `web_events_catalog()` cũ). Nâng cấp `web/noel/index.php` thành **`web/su-kien/index.php` động** (giữ redirect `301` hoặc include từ `web/noel/index.php` để không gãy link cũ!). | Nếu Bridge/bảng V2 rỗng → tự động fallback về mảng catalog cũ + `event_config.properties`. | `web/noel/` tự đổi banner, mốc thưởng, công thức khi đổi giữa Noel / Tết / 8-3 / Hè. |

### Hợp đồng API Facade tối thiểu trong Java (`src/event/engine/EventEngine.java`)

```java
// 1. Thay thế dần `if (EventManager.CHRISTMAS)`
public static boolean isActive(String eventKey) {
    if (!EventManager.FEATURE_EVENT_ENGINE_V2) {
        return legacyFlagLookup(eventKey); // Strangler-fig fallback an toàn
    }
    return snapshot.isActiveNow(eventKey, System.currentTimeMillis());
}

// 2. Thay thế dần 11 khối `if` trong Mob.java:686-768
public static void rollDrops(DropContext ctx, List<ItemMap> outDrops) {
    if (!EventManager.FEATURE_EVENT_ENGINE_V2) {
        legacyMobDrops(ctx, outDrops);
        return;
    }
    // Duyệt danh sách rule đã pre-index theo mapId/sourceType (O(rules_on_map))
    // Dùng ThreadLocalRandom.current().nextInt(10_000) < effectiveRateBp
    // Áp dụng trần daily_player_cap & hard ban item 457 ở tầng MOB
}

// 3. Hệ số TNSM cho mini-event hàng tuần (x2 TNSM cuối tuần...)
public static double getTnsmMultiplier(int mapId, long playerPower) { ... }

// 4. Đọc công thức & trừ nguyên liệu nguyên tử (validate đủ ô trống TRƯỚC khi trừ!)
public static OfferResult executeOffer(Player pl, String eventKey, String offerCode, int qty) { ... }
```

---

## 4. Web Admin Live Event Builder UI & API Contract (Chống Lỗi Gõ Nhầm Kinh Tế)

### 4.1 Luồng làm việc an toàn (4 bước bắt buộc)
1. **Draft (`DRAFT`):** Admin chỉnh sửa sự kiện, bảng drop, NPC, shop, mốc thưởng trên giao diện chia 2 cột (trái: form/JSON editor; phải: **Live Preview + Bảng tính Kinh tế ước lượng vàng/TV/giờ**).
2. **Dry-Run Validate (`POST event_v2_validate`):** Server Java chạy `EventConfigValidator`, trả về danh sách lỗi cứng (`BLOCKER`), cảnh báo (`WARNING`), diff so với bản hiện tại và **mô phỏng nhanh `10,000` kills** (`expected_gold_per_hour`, `expected_tv_per_hour`, `max_server_faucet`).
3. **Publish (`POST event_v2_publish`):** Yêu cầu `admin_require_api()`, CSRF token, **confirm phrase** nếu có cảnh báo, `expected_version` (optimistic lock). Ghi DB trong 1 transaction, lưu `rollback_snapshot_json`, hot-swap `volatile snapshot`, đồng bộ `web_event_state` + `posts.trangthai`, bắn `OpsAlertNotifier`.
4. **1-Click Rollback (`POST event_v2_rollback`):** Hoàn nguyên tức thì về `rollback_snapshot_json` của phiên bản liền trước (`< 1s`, 0 downtime).

### 4.2 Bộ chốt chặn Rate-Cap phía Server (`EventConfigValidator` — KHÔNG tin Client!)

> **Quy tắc cứng:** Mọi guard dưới đây thực thi ở **Java Server** (PHP chỉ kiểm tra trước cho tiện UX). Tuyệt đối chặn đứng lỗi gõ nhầm kiểu `rate_bp: 10000` rơi `Thỏi vàng (457)`.

| Quy tắc Guard | Ngưỡng cứng (`BLOCKER` — Chặn Publish) | Ngưỡng cảnh báo (`WARNING` — Bắt xác nhận) | Lý do & tham chiếu `#125` |
|---|---|---|---|
| **Cấm rơi `457` (Thỏi vàng) trực tiếp từ quái** | `source_type='MOB'` chứa `item_id == 457` → **TỪ CHỐI TUYỆT ĐỐI** | — | Chống lạm phát `S3` (`302.7T`/90 ngày); `457` chỉ được nằm trong Hộp/Mốc có cap. |
| **Trần xác suất rơi nguyên liệu quái (`rate_bp`)** | Mỗi rule `MOB`: `1 <= rate_bp <= 500` (`5.00%`); **tổng cộng dồn** tất cả rule active trên cùng 1 map `<= 1500` (`15.00%`) | `rate_bp > 400` (`4.00%`) trên map quái đông (`0..14, 105..107`) | Giữ nhịp farm tương đương hiện tại (`2%–5%`), tránh ngập rác hành trang. |
| **Trần tỷ lệ rơi vật phẩm Endgame / Đá `+10` / BT4 / ĐTS** | `MOB`: `<= 50` (`0.50%`) · `BOSS`: `<= 4500` (`45.00%`) | `BOSS > 3500` (`35.00%`) | Ngang bằng mốc hiện có (`15 bp` mob, `15%–40%` boss endgame). |
| **Trần `457` trong Hộp quà / Shop / Mốc** | `qty_max` mỗi lần mở `BOX` `<= 5`; tổng `457` trong 1 mốc `TOP_RANK` `<= 25`; `SHOP_GOLD` bán `457` bắt buộc `cost_gold >= 37_000_000` (hoặc `>= sell_price_457` hiện hành!) | `qty_max >= 3` hoặc `cost_gold < 1.2 * sell_price_457` | Ngăn chênh lệch giá arbitrage `37M ↔ 500M` (Hotfix P0 #3) & bảo vệ ngân sách `S2b`. |
| **Khóa giao dịch vật phẩm giá trị cao** | Hộp/Cải trang VIP/Vé sự kiện/Vật phẩm `> 10 TV` bắt buộc `bind_opt30 = 1` nếu `offer_type` là `MILESTONE` hoặc `SHOP_FREE` | `expire_days = 0` (vĩnh viễn) với tỷ lệ mở `> 15%` | Chặn farm clone gom quà chuyển sang nick chính. |
| **Giới hạn JSON & số lượng** | Payload `<= 256 KB`; `weight` trong pool `1..10000`; `qty_min >= 1 && qty_max >= qty_min && qty_max <= 999`; `item_id` phải tồn tại trong `item_template` và `NAME != ''` | `cost_items_json` trống với `offer_type='EXCHANGE'` → **BLOCK** | Chống cấp phát item ma / placeholder rỗng (như `1901–1929` trước khi seed). |
| **Single-Active-Seasonal-Event** | Nếu `event_type='SEASONAL_MAIN'` và tồn tại event `SEASONAL_MAIN` khác có khoảng `start_at..end_at` chồng lấp (`status IN ('SCHEDULED','ACTIVE')`) → **BLOCK** (trừ khi gửi `force_replace_active=true`!) | `force_replace_active=true` luôn gửi alert `WARN` qua `OpsAlertNotifier` | Bảo đảm quy tắc tối đa 1 lễ hội chính ở cả runtime lẫn `posts`. |
| **Hệ số Mini-Event (`event_mini_schedule`)** | `tnsm` `<= 3.0`; `event_drop_bp_mult` `<= 1.5`; `gold_cap_mult` `<= 1.5` | `tnsm > 2.0` hoặc thời lượng `> 72h` liên tục | Tránh vỡ tiến độ sức mạnh & đường cong `S2b`. |

### 4.3 Hợp đồng API Web Admin (`web/admin/api.php` ↔ `WebAdminApiHandler.java`)

Tất cả endpoint đi qua `POST /api` kèm header `X-Bridge-Secret` (từ `config.secret.php`, **không hardcode** theo Hotfix P0 #7), action chuẩn hóa 1-1:

| Action | Quyền | Input Payload chính | Output / Mã lỗi |
|---|---|---|---|
| `event_v2_list` | `admin` | `{status?, event_type?}` | `{items: [...], active_main_key, engine_v2_enabled}` |
| `event_v2_get` | `admin` | `{event_key}` | `{definition, drop_rules, npc_overrides, shop_offers, milestones, mini_schedules, version}` |
| `event_v2_draft_save` | `admin` | `{event_key, expected_version, definition, drop_rules, ...}` | `{ok, version, status:'DRAFT'}` hoặc `ERR_VERSION_CONFLICT` |
| `event_v2_validate` | `admin` | `{event_key}` hoặc `{draft_payload}` | `{ok, blockers:[], warnings:[], econ_sim:{gold_hr, tv_hr, drop_sum_bp_by_map}, diff}` |
| `event_v2_publish` | `super_admin` | `{event_key, expected_version, ack_warnings:bool, force_replace_active:bool}` | `{ok, new_version, synced_web_state, forum_post_toggled, alert_sent}` hoặc `ERR_RATE_CAP_VIOLATION` / `ERR_CONFLICT_MAIN_EVENT` |
| `event_v2_rollback` | `super_admin` | `{event_key, target_version?}` | `{ok, restored_version, active_snapshot_ts}` |
| `event_v2_mini_save` | `admin` | `{event_id, schedule_name, day_of_week_mask, start_time, end_time, multiplier_json, valid_from, valid_to}` | `{ok, schedule_id}` (chạy cùng validator trần hệ số) |
| `event_v2_public_snapshot` | `public` *(cache `15s`)* | `{}` *(chỉ trả dữ liệu an toàn cho Web Portal)* | `{active_main, active_minis[], milestones[], server_progress, recipes[], point_rules[], source}` |

---

## 5. Lịch Vận Hành LiveOps 6 Tháng (26 Tuần: 04/01/2027 – 04/07/2027)

### 5.1 Mốc lịch Dương/Âm thực tế năm 2027 đã xác minh
- **Giao thừa Tết Đinh Mùi:** Thứ Sáu **`05/02/2027`** (29 tháng Chạp năm Bính Ngọ — tháng thiếu).
- **Mùng 1 Tết Đinh Mùi:** Thứ Bảy **`06/02/2027`** *(nằm trong **W05**)*.
- **Valentine `14/02`:** Chủ Nhật **`14/02/2027`** *(cuối **W06** — vì trùng mùa Tết nên xử lý quà/mã **song song nhẹ**, hoặc chạy mini-tuần sau Tết mà **không bật chồng** 2 cờ lễ hội chính!)*.
- **Quốc tế Phụ nữ `8/3`:** Thứ Hai **`08/03/2027`** *(mở đầu **W10**)*.
- **Giỗ Tổ Hùng Vương (`10/3 ÂL`):** Thứ Sáu **`16/04/2027`** *(nằm trong **W15**)*.
- **Lễ `30/4 – 1/5`:** Thứ Sáu **`30/04`** – Thứ Bảy **`01/05/2027`** *(nằm trong **W17**)*.
- **Quốc tế Thiếu nhi `1/6` / Mở mùa Hè:** Thứ Ba **`01/06/2027`** *(nằm trong **W22**)*.
- **Lưu ý Vu Lan (`15/7 ÂL`):** Trong lịch thực năm 2027, Rằm tháng 7 ÂL rơi vào **tháng 8/2027 (Q3)**. Để bảo đảm đúng chu kỳ 6 tháng đầu năm mà vẫn kiểm thử mượt `VU_LAN_FOOD_EVENT` trên Event Engine 2.0, **W26 (`28/06–04/07/2027`)** triển khai tuần lễ **"Tiền Trạm Vu Lan — Lễ Hội Ẩm Thực Thần Bill (Preview)"** (đổi `VU_LAN_FOOD_EVENT` sau khi đóng `SUMMER_EVENT` ở cuối W25), làm bàn đạp nối thẳng sang mùa chính Q3/2027.

### 5.2 Nhịp Xoay Vòng Mini-Event Hàng Tuần (Chu kỳ 7 loại không gây nhàm chán)
Mỗi tuần luôn có **1 mini-event chủ đạo** (thường cao điểm Thứ 6 `18:00` → Chủ Nhật `23:59` UTC+7), điều khiển hoàn toàn bằng `event_mini_schedule`:
1. **`x2 TNSM Cuối Tuần` (`MINI_X2_TNSM_WKND`):** Nhân đôi TNSM (`tnsm=2.0`, trần chuẩn), kéo tân thủ & giờ chơi cuối tuần.
2. **`Đua Top Tháp Vô Tận` (`MINI_TOWER_RACE`):** Đua tầng & thời gian clear nhanh F1–F100 (timer Boss **`240s`**, theo `#125`), thưởng Xu Vinh Dự & badge tuần.
3. **`Bang Chiến Liên Kênh` (`MINI_CLAN_WAR`):** Giao tranh 3 lãnh địa (`map 186–188`), Boss Bang hội cộng điểm bang.
4. **`Chợ Đen Cuối Tuần` (`MINI_BLACK_MARKET`):** Xả vàng & Hồng ngọc (Ruby) có hạn mức tồn kho server theo chuẩn **`S2b`**, khóa `opt 30`.
5. **`Đại Chiến World Boss` (`MINI_WORLD_BOSS`):** Boss liên khu (`BossID -988..-992`, `05_`), chia thưởng theo đóng góp Rương `1968–1971`.
6. **`Đố Vui Vũ Trụ` (`MINI_TRIVIA`):** Câu hỏi nhanh trong game (map 5 / kênh bang), thưởng **Vé Học Giả `1975`** (`05_`) — 0 lạm phát vàng.
7. **`Săn Kho Báu Co-Op` (`MINI_COOP_TREASURE`):** Tổ đội 2–5 người dùng **Bản Đồ Kho Báu `1976`** (`05_`) rà map săn mảnh nâng cấp & điểm Codex.

### 5.3 Bảng Lịch LiveOps Chi Tiết 26 Tuần (T1 – T6/2027)

> **Quy ước `posts`:** `#124–#128` **GIỮ NGUYÊN (RESERVED)**. Tự động hóa bài viết thông báo mới dùng **`#129–#140`** (mục 6). Các sự kiện lễ hội cũ (`Tết`, `8/3`, `Hùng Vương`, `Hè`, `Vu Lan`) tái dùng hoặc liên kết chéo với bài cẩm nang `#116–#122` đang có sẵn!

| Tuần | Ngày (T2 – CN) | Sự Kiện Chính (`SEASONAL_MAIN`) | Mini-Event Tuần (`event_mini_schedule`) | Mở Khóa `FEATURE_*` (`00_`) | Cân Bằng Kinh Tế (`S2b`) | Post Hook |
|:---:|:---:|---|---|---|---|---|
| **W01** | `04/01–10/01` | *(Chờ mùa — hậu Noel)* | Nghiệm thu Hotfix P0 + Mini `x2 TNSM` tân niên | **Phase 0 Hotfix** + `sprint5_expansion_all.sql` | Bịt exploit `S3` (`302.7T`), đồng bộ giá `457` | **`#129`** *(Thông báo lộ trình H1 & EE 2.0)* |
| **W02** | `11/01–17/01` | *(Chuẩn bị Tết)* | **Đại Chiến World Boss** *(shadow test)* | `FEATURE_CMD120_EXT` + `FEATURE_EVENT_ENGINE_V2` *(M0/M1)* + Web Guild Hub | Trung tính (`0` thêm faucet) | — |
| **W03** | `18/01–24/01` | *(Chuẩn bị Tết)* | **Chợ Đen Cuối Tuần** *(mở thử 48h)* | `FEATURE_BLACK_MARKET` *(T7–CN)* + `FEATURE_FLAG_SCHEDULER` | **SINK** vàng dư & Ruby đầu tiên (stock server giới hạn) | — |
| **W04** | `25/01–31/01` | **`LUNNAR_NEW_YEAR`** *(Mở sớm 29/01 — Tiền Tết)* | **x2 TNSM Cuối Tuần** | `FEATURE_DAILY_CHECKIN` + Nhiệm Vụ Ngày/Tuần + Referral | Faucet nguyên liệu `4%`, kiểm soát Hộp `397/398` (max `2/5` TV) | **`#130`** *(+ bật `#116`)* |
| **W05** | `01/02–07/02` | **`LUNNAR_NEW_YEAR`** *(Mùng 1 Tết: 06/02)* | **Đại Chiến Lân Con & Lì Xì Giờ Vàng** | Fix skew SKH `20%` + `Mob.java:817,930` + **SKH Pity 15 / 25:1** | Cân bằng pháo bông (sink `10M` lên VIP `398`) | `#116` *(ghim)* |
| **W06** | `08/02–14/02` | **`LUNNAR_NEW_YEAR`** *(Tuần kết thúc Tết + Giftcode 14/02)* | **Chợ Đen Cuối Tuần** *(phiên Xuân)* | `FEATURE_WEEKLY_MINI_EVENTS` *(M2/M3 EE 2.0)* | **SINK** hậu Tết, thu hồi TV dư phát trong dịp lễ | **`#131`** *(Chốt Top Tết + Code 14/02)* |
| **W07** | `15/02–21/02` | *(Nghỉ lễ — Hậu Tết)* | **Đố Vui Vũ Trụ** *(chủ đề Tình Bạn/Valentine)* | `FEATURE_BATTLE_PASS` *(Mùa 1 — 30 ngày, `item 1835`)* | Bắt đầu vòng lặp doanh thu/sink BP (`S2b` safe) | `#126` *(nếu team mở)* |
| **W08** | `22/02–28/02` | *(Chuẩn bị 8/3)* | **Săn Kho Báu Co-Op** | `FEATURE_LUCKY_WHEEL` *(công bố tỷ lệ, cap `100`/ngày)* | Sink lượt quay + vật phẩm khóa `opt 30` | — |
| **W09** | `01/03–07/03` | **`INTERNATIONAL_WOMANS_DAY`** *(Mở sớm 05/03)* | **x2 TNSM Cuối Tuần** | `FEATURE_EVENT_AUTO_POSTS` *(M4 Web động)* | Nguyên liệu hoa `4%` (5 loại), `457` trong chậu cap chặt | **`#132`** *(+ bật `#118`)* |
| **W10** | `08/03–14/03` | **`INTERNATIONAL_WOMANS_DAY`** *(Lễ chính 08/03)* | **Đố Vui Vũ Trụ** *(phụ nữ Dragon Ball)* | `FEATURE_SEASONAL_PVP` *(Siêu Hạng 2.0 ELO, cap SKH 50%)* | Kiểm soát lượng TV đổi từ `1102`, cân bằng sink | `#118` *(ghim)* |
| **W11** | `15/03–21/03` | *(Tổng kết 8/3)* | **Chợ Đen Cuối Tuần** | `FEATURE_GUILD_BOSS` *(Boss Bang 7 ngày)* | **SINK** vàng + mở thưởng bang hội không tràn `457` | — |
| **W12** | `22/03–28/03` | *(Chờ Giỗ Tổ)* | **Đại Chiến World Boss** *(Liên Khu)* | `FEATURE_ENDLESS_TOWER` *(100 tầng, timer `240s`)* | Kiểm soát thưởng tuần Tháp (`<= 1.06B` Gold/clear full) | — |
| **W13** | `29/03–04/04` | *(Mùa Tháp — Hết Quý 1)* | **Đua Top Tháp Vô Tận** *(Tuần 1)* | `FEATURE_ASCENSION` *(CS1–CS5 chuẩn **`S2b`**: `5B/12B/25B`)* | **SINK LỚN Q1:** rút vàng thô khổng lồ từ người chơi cũ | **`#133`** *(Tổng kết Q1 & Mở Tháp/CS)* |
| **W14** | `05/04–11/04` | *(Chuẩn bị Giỗ Tổ)* | **Săn Kho Báu Co-Op** | `FEATURE_PET_2_0` *(BT4 `=11`, Evo `40/100/200` TV)* | **SINK TV** đúng cỡ `S2b` (mọi cohort vẫn dương!) | — |
| **W15** | `12/04–18/04` | **`HUNG_VUONG`** *(Giỗ Tổ 10/3 ÂL: 16/04)* | **x2 TNSM Cuối Tuần** | `FEATURE_CODEX` *(Sổ Sưu Tập + tái chế thẻ Radar)* | Nguyên liệu `5%`, trồng Dưa Hấu đổi Ngọc (cap `10` suất/h) | **`#134`** *(+ bật `#119`)* |
| **W16** | `19/04–25/04` | **`HUNG_VUONG`** *(Tuần kết thúc)* | **Đua Top Tháp Vô Tận** *(Tuần 2)* | `FEATURE_COMEBACK_BOOST` *(kéo người nghỉ `>=7d`)* | Sink `1M` vàng/Hộp Thường `1776`, giảm tốc faucet Gem | — |
| **W17** | `26/04–02/05` | **`TOP_UP`** *(song song — Đua Top Đại Lễ 30/4–1/5)* | **Đại Chiến World Boss + x2 TNSM (4 ngày lễ)** | `FEATURE_CLAN_WAR` *(nếu `map 186–188` đã đủ tile!)* | Mở rộng `SINK` Chợ Đen đặc biệt 30/4 để hấp thụ vàng lễ | **`#135`** *(Đại Lễ 30/4–1/5)* |
| **W18** | `03/05–09/05` | *(Hậu Đại Lễ)* | **Chợ Đen Cuối Tuần** | `FEATURE_PITY_EXCHANGE` *(Tái chế ĐTS/BT4/+10)* | Cân bằng lạm phát sau 4 ngày x2 TNSM | — |
| **W19** | `10/05–16/05` | *(Mùa Bang Hội)* | **Bang Chiến Liên Kênh** *(Vòng loại)* | `FEATURE_WORLD_BOSS_COOP` *(chính thức)* | Thưởng rương `1968–1971` khóa `opt 30` | — |
| **W20** | `17/05–23/05` | *(Mùa Bang Hội)* | **Đố Vui Vũ Trụ** | `FEATURE_TRIVIA_EVENT` + `FEATURE_STATUE_FLEX` | Thưởng Vé Học Giả `1975` (`0` vàng lạm phát) | **`#136`** *(Sôi động tháng 5)* |
| **W21** | `24/05–30/05` | *(Chuẩn bị Mùa Hè)* | **Săn Kho Báu Co-Op** | `FEATURE_UPGRADE_PLUS_10` *(cân nhắc bật thử có kiểm soát)* | **SINK** cực mạnh cho whale/endgame (`+9→+10`) | — |
| **W22** | `31/05–06/06` | **`SUMMER_EVENT`** *(Khai mạc Hè & 1/6)* | **x2 TNSM Cuối Tuần** | `FEATURE_BT4` *(hoặc mở cùng Hè nếu sẵn sàng)* | Sink `5M–50M` vàng/lượt ép Nước mía tại Xe Nước Mía | **`#137`** *(+ bật `#120`)* |
| **W23** | `07/06–13/06` | **`SUMMER_EVENT`** *(Giữa mùa)* | **Đua Top Tháp Vô Tận** *(Tuần 3)* | `FEATURE_DAI_THIEN_SU` *(tùy tiến độ balance)* | Theo dõi chênh giá `457` & tỷ lệ tiêu vàng `1608/1609` | — |
| **W24** | `14/06–20/06` | **`SUMMER_EVENT`** *(Giữa mùa)* | **Bang Chiến Liên Kênh** *(Chung kết Mùa 1)* | Battle Pass Mùa 3 + `FEATURE_SEASON_PRESTIGE` | Kiểm toán giữa năm (`Day 180` kinh tế so với `S2b`) | **`#138`** *(Chung kết Bang Chiến M1)* |
| **W25** | `21/06–27/06` | **`SUMMER_EVENT`** *(Kết thúc mùa Hè)* | **Chợ Đen Cuối Tuần** *(Xả Kho Hè)* | — *(Đóng băng tính năng mới 1 tuần để ổn định)* | **SINK** mạnh cuối mùa Hè (`stock` giới hạn) | **`#139`** *(Chốt Top Hè)* |
| **W26** | `28/06–04/07` | **`VU_LAN_FOOD_EVENT`** *(Preview / Tiền trạm)* | **Đại Chiến World Boss** | Chốt kiểm toán 6 tháng + lên lịch H2/2027 (Vu Lan chính, Trung Thu, Halloween, Noel) | 5 món thức ăn `0.77%–5%` đổi Phiếu `1805` — **0 thả TV trực tiếp từ quái** | **`#140`** *(+ bật `#121`)* |

> **Ghi chú linh hoạt (`FEATURE_BT4`, `FEATURE_DAI_THIEN_SU`, `FEATURE_UPGRADE_PLUS_10`):** Các cờ sức mạnh endgame chỉ bật ở **W21–W23** nếu chỉ số lạm phát `D90/D15` giữ trong ngưỡng mục tiêu `S2b` (`<= 1.6x` vàng, `<= 2.0x` TV) và `Phase 0` đã hoàn tất 100%.

### 5.4 KPI Mục Tiêu, Giữ Chân & Ngân Sách Kinh Tế (H1/2027)

| Nhóm chỉ số | Mốc Baseline (Trước EE 2.0) | Mục tiêu cuối Q1 (W13) | Mục tiêu cuối Q2 (W26) | Nguồn đo lường |
|---|---:|---:|---:|---|
| **Retention `D1 / D7 / D30`** | `~32% / ~14% / ~5%` *(ước lượng ngành NRO)* | **`>= 42% / >= 22% / >= 10%`** | **`>= 48% / >= 26% / >= 13%`** | `daily_checkin_log` + `player` login log |
| **Tỷ lệ tham gia sự kiện tuần** | `< 20%` (chỉ có Noel cứng) | **`>= 45%`** DAU | **`>= 55%`** DAU | `event_milestone_claims` + `point_sukien > 0` |
| **Hoạt động Bang hội** | Thấp (không có war/boss bang) | **`>= 30%`** DAU thuộc bang active | **`>= 45%`** DAU thuộc bang active | `clan_boss_contrib` + `clan_war_log` |
| **Thời gian triển khai 1 sự kiện mới** | `~2–4 giờ` code + rebuild + restart | **`<= 15 phút`** (EE 2.0 Draft→Publish) | **`<= 10 phút`** (từ template + schedule) | `event_audit_logs` |
| **Sức khỏe kinh tế (`D90/D15`, chuẩn `S2b`)** | `3.21x` Gold / `3.94x` TV (`S1`) | **`<= 1.60x` Gold / `<= 2.00x` TV / `<= 1.50x` Gem** | **`1.41x / 1.87x / 1.34x`** (`Liq37M ~1.54x`) | Báo cáo cron SQL mỗi thứ 2 (`OpsAlertNotifier`) |
| **Cân bằng theo cohort (Ngày 90 `S2b`)** | S2 thô làm cạn TV/Gem (`0.32x/0.15x`) | Mọi cohort `> 0` | F2P `4.58B / 50 TV / 1,180 Gem` · Dolphin `6.79B / 96 TV / 3,280 Gem` · Whale `6.40B / 356 TV / 20,500 Gem` | Cohort SQL snapshot |
| **Số lỗi gõ nhầm tỷ lệ drop lọt lên live** | Không có chốt chặn | **`0`** | **`0`** (`100%` qua `EventConfigValidator`) | `event_audit_logs` (`VALIDATE_FAIL`) |

---

## 6. Tự Động Hóa Bài Viết Web/Forum (`posts #129+`, Giữ Nguyên `#124–#128`)

### 6.1 Mở rộng `web_events_sync_forum_visibility()` trong `web/includes/events_live.php`
- **Không chạm:** `#109..#122` (giữ nguyên map cẩm nang chi tiết), `#123` (S4B), **`#124` (S5 — reserved)**, `#125` (SKH), **`#126` (`draft_sprint6` — reserved)**, **`#127` (`draft_sprint7` — reserved)**, **`#128` (`draft_sprint8` — reserved)**.
- **Quy tắc đồng bộ mới:** Khi `FEATURE_EVENT_AUTO_POSTS=true`, đọc `forum_post_id` trực tiếp từ bảng `event_definitions` (không còn hardcode mảng 9 phần tử ở `web_events_forum_post_map()`):
  - `status = 'ACTIVE'` → `UPDATE posts SET trangthai = 0, ghimbai = (event_type = 'SEASONAL_MAIN') WHERE id = :pid` *(đã xác nhận theo `web/includes/events_live.php:691,696`: **`trangthai = 0` = HIỂN THỊ**, **`trangthai = 1` = ẨN / DRAFT** — `sql-drafter` đang đồng bộ lại `sql_drafts/` theo `#154`!)*.
  - `status IN ('ENDED','ARCHIVED','PAUSED')` → gỡ ghim `ghimbai = 0` (giữ lại bài lưu trữ thông báo mùa hoặc ẩn tùy cờ `auto_hide_on_end`).
- **Tương thích `web/noel/index.php`:** Giữ URL `/noel/` không chết bằng cách chuyển logic đọc động từ `event_v2_public_snapshot`: tiêu đề, banner (`banner_path`), thanh tiến độ (`server_target_points`), mảng mốc thưởng (`event_reward_milestones`), công thức (`event_shop_offers`), điểm Đua Top (`ui_meta_json.point_rules`) đều tự đổi theo sự kiện đang mở.

### 6.2 Danh mục bài viết cấp phát **`posts #129–#140`** (12 bài — `0` xung đột)

| Post ID | Tuần | Tiêu đề dự kiến (`<= 160` ký tự) | Trạng thái mặc định | Móc sự kiện |
|---:|:---:|---|---|---|
| **`#129`** | W01 | `[CÔNG BỐ 2027] Lộ Trình LiveOps 6 Tháng & Event Engine 2.0` | Tạo khi deploy | Cẩm nang chung H1/2027 |
| **`#130`** | W04 | `[TẾT ĐINH MÙI 2027] Khai Hội Mùa Xuân — Lân Con, Đường Tăng & Đua Top` | Tự bật W04–W06 | `LUNNAR_NEW_YEAR` (link `#116`) |
| **`#131`** | W06 | `[TỔNG KẾT TẾT] Bảng Vàng Đua Top & Giftcode Ngọt Ngào 14/02` | Tự bật cuối W06 | `EVENT_ENDED` + Giftcode DB |
| **`#132`** | W09 | `[LỄ 8/3 2027] Chậu Hoa Hồng Xanh & Đua Top Mùa Xuân` | Tự bật W09–W10 | `INTERNATIONAL_WOMANS_DAY` (link `#118`) |
| **`#133`** | W13 | `[TỔNG KẾT Q1] Khai Mở Tháp Vô Tận 100 Tầng & Chuyển Sinh S2b` | Tự bật W13 | `FEATURE_ENDLESS_TOWER` + `FEATURE_ASCENSION` |
| **`#134`** | W15 | `[GIỖ TỔ HÙNG VƯƠNG 2027] Nấu Bánh, Trồng Dưa Hấu & Sơn Tinh Thủy Tinh` | Tự bật W15–W16 | `HUNG_VUONG` (link `#119`) |
| **`#135`** | W17 | `[ĐẠI LỄ 30/4–1/5] x2 TNSM 4 Ngày, World Boss Liên Khu & Chợ Đen` | Tự bật W17 | `TOP_UP` + `MINI_WORLD_BOSS` |
| **`#136`** | W20 | `[SỰ KIỆN THÁNG 5] Giải Bang Chiến M1, Đố Vui Vũ Trụ & Tượng Vinh Danh` | Tự bật W20 | `MINI_TRIVIA` + `FEATURE_STATUE_FLEX` |
| **`#137`** | W22 | `[KHAI MẠC HÈ 2027] 20 Boss Mặt Trời, Xe Nước Mía & Quà Thiếu Nhi 1/6` | Tự bật W22–W25 | `SUMMER_EVENT` (link `#120`) |
| **`#138`** | W24 | `[CHUNG KẾT BANG CHIẾN] Vinh Danh Bá Chủ 3 Lãnh Địa & Kiểm Toán H1` | Tự bật W24 | `FEATURE_CLAN_WAR` |
| **`#139`** | W25 | `[TỔNG KẾT HÈ 2027] Trao Giải Đua Top Hè & Xả Kho Chợ Đen` | Tự bật W25 | `SUMMER_EVENT` ended |
| **`#140`** | W26 | `[TIỀN TRẠM VU LAN 2027] Tuần Lễ Ẩm Thực Thần Bill & Lộ Trình H2/2027` | Tự bật W26 | `VU_LAN_FOOD_EVENT` (link `#121`) |

> **Đã xác nhận quy ước `posts.trangthai` (`#152` → `#154`):** Trong `web/includes/events_live.php:691,696`, **`trangthai = 0` là HIỂN THỊ** và **`trangthai = 1` là ẨN / DRAFT**. Toàn bộ bài nháp `#126–#128` (và `#129` nếu seed sẵn) trong `sql_drafts/` đang được `sql-drafter` chỉnh về **`trangthai = 1`** để không vô tình hiển thị sớm khi deploy.

---

## 7. Kiểm Chứng Chống Xung Đột ID (Zero-Collision Verification)

Đã quét trực tiếp toàn bộ `sql/nro_dev_latest.sql` (`42` bảng), `docs/research/sql_drafts/*.sql` (`28` bảng mới), `event_config.properties` (`28` cờ + `MAX_ACTIVE_MAIN_TASK`), và toàn bộ `docs/research/00_..06_*.md`:

| Hạng mục | Đã tồn tại / Đã giữ chỗ (`00_..06_` & `sql_drafts/`) | Đề xuất mới của tài liệu `07_` | Kết quả kiểm chứng |
|---|---|---|---|
| **Bảng DB (SQL)** | `42` bảng gốc (gồm `web_event_state`, `posts`) + `28` bảng draft (`player_reward_inbox`, `feature_flag_schedule`, `security_audit_logs`, `player_suspicion_scores`, `bp_*`, `daily_*`, `wheel_spin_log`, `referral_log`, `skh_pity_tracker`, `tower_*`, `clan_*`, `pvp_*`, `codex_*`, `player_codex_progress`, `black_market_*`, `player_ascension`, `pet_evolution`) | **`event_definitions`**, **`event_drop_rules`**, **`event_npc_overrides`**, **`event_shop_offers`**, **`event_reward_milestones`**, **`event_milestone_claims`**, **`event_mini_schedule`**, **`event_audit_logs`** (`8` bảng) | **`0` trùng tên** (`[]` collision) |
| **Cờ `FEATURE_*`** | `29` cờ hiện có/đã quy hoạch (`FEATURE_UPGRADE_PLUS_10`, `FEATURE_NEW_MAPS_193_200`, `FEATURE_MAP_197_OXY`, `FEATURE_MAPS_195_196`, `FEATURE_BT4`, `FEATURE_DAI_THIEN_SU`, `FEATURE_ASCENSION`, `FEATURE_BATTLE_PASS`, `FEATURE_BLACK_MARKET`, `FEATURE_BOSS_RADAR`, `FEATURE_CLAN_WAR`, `FEATURE_CMD120_EXT`, `FEATURE_CODEX`, `FEATURE_COMEBACK_BOOST`, `FEATURE_DAILY_CHECKIN`, `FEATURE_ENDLESS_TOWER`, `FEATURE_FLAG_SCHEDULER`, `FEATURE_GUILD_BOSS`, `FEATURE_LUCKY_WHEEL`, `FEATURE_OPS_WEBHOOK`, `FEATURE_PET_2_0`, `FEATURE_PITY_EXCHANGE`, `FEATURE_RETENTION_HUB`, `FEATURE_ROADMAP_2026`, `FEATURE_SEASONAL_PVP`, `FEATURE_SEASON_PRESTIGE`, `FEATURE_STATUE_FLEX`, `FEATURE_TRIVIA_EVENT`, `FEATURE_WORLD_BOSS_COOP`) | **`FEATURE_EVENT_ENGINE_V2`**, **`FEATURE_WEEKLY_MINI_EVENTS`**, **`FEATURE_EVENT_AUTO_POSTS`** (`3` cờ mới, mặc định **`false`**) | **`0` trùng tên** |
| **Forum `posts` ID** | `#5–#122` (live, gồm `#109,#111,#116–#122`), `#123` (S4B), `#124` (S5 reserved), `#125` (SKH), `#126` (`draft_sprint6`), `#127` (`draft_sprint7`), `#128` (`draft_sprint8`) | **`#129–#140`** (`12` bài thông báo LiveOps H1/2027) | **`0` trùng ID** (`#124–#128` nguyên vẹn) |
| **`item_template` / `BossID` / `data_badges` / `map_template`** | Không cấp phát ID mới — tái sử dụng 100% ID hiện có và các ID đã quy hoạch ở `00_–05_` (`1835`, `1968–1971`, `1975–1976`, `BossID -988..-992`, `map 167,169–173,186–188`). | **`0` ID mới** | **`0` trùng ID** |

> **Cập nhật đồng bộ liên tài liệu (`#149` — ĐÃ XỬ LÝ XUNG ĐỘT):**  
> Trùng lặp icon `15643–15651` (và `DataEffect 238,239,241,244,245`) trước đó giữa `draft_sprint8_rebirth_pet2.sql` / `draft_sprint7_clanwar_codex.sql` và `05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md` **đã được `res-market-codex` khắc phục triệt để trong `#149`**: `05_` đã chuyển sang dải tách rời hoàn toàn **`icon_id 15652–15659` (`1964–1971`) + `14449–14456` (`1972–1979`)** và **`DataEffect 246, 248, 249, 252, 254` (`data_badges 30–34`)**, 0 va chạm. `sql-drafter` đang đồng bộ `sql_drafts/` kèm bản draft `draft_sprint7b_event_engine_v2.sql` (`#154`).

---

## 8. Checklist Nghiệm Thu Trước Khi Triển Khai Event Engine 2.0

- [ ] Hoàn tất toàn bộ **Phase 0 Hotfix** trong `00_MASTER_FEATURE_ROADMAP_2026.md` (đặc biệt #1–#3, #6–#7, #9).
- [ ] Kiểm tra lại toàn bộ bài nháp `posts #126–#129` sau khi `sql-drafter` cập nhật đều mang **`trangthai = 1`** (ẩn/draft đúng chuẩn `web/includes/events_live.php:691,696`).
- [ ] Chạy DDL 8 bảng mới trên DB **staging**, seed thử `CHRISTMAS` & `LUNNAR_NEW_YEAR`, chạy shadow mode (`FEATURE_EVENT_ENGINE_V2=false`) xác nhận `0` diff.
- [ ] Viết unit test JUnit cho `EventConfigValidator`: gửi payload `item_id=457, rate_bp=10000` ở `MOB`, payload `rate_bp=600`, payload `2 SEASONAL_MAIN` chồng ngày, payload `SHOP_GOLD 457` giá `< 37M` → bắt buộc cả 4 đều bị từ chối với đúng `error_code` và bắn alert `EVENT_VALIDATION_BLOCKED`.
- [ ] Test **1-Click Rollback** và **Atomic Milestone Claim** qua `player_reward_inbox` (2 request đồng thời chỉ nhận đúng 1 lần).
- [ ] Sau khi bật live ở **W02**, theo dõi log `event_audit_logs` + dashboard kinh tế mỗi thứ 2 đối chiếu đường chuẩn **`S2b`** (`#125`).
