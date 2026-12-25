# ĐẶC TẢ KỸ THUẬT: WEB + LIVEOPS, BATTLE PASS 30 NGÀY & GIAO THỨC `cmd 120` (NRO)

> **Trạng thái:** Bản thiết kế sẵn sàng triển khai (Wave 3 — Synthesis từ `#117`, `#119`, `#124`, `#125`).  
> **Phạm vi kiểm chứng:** 100% đối chiếu trực tiếp với `web/`, `src/`, `event_config.properties`, `sql/nro_dev_latest.sql`, và `scripts/sprint5_expansion_all.sql`.  
> **Nguyên tắc an toàn:** Mọi thay đổi DB/Java/PHP tách pha rõ ràng, sau cờ `FEATURE_*`, tương thích ngược Client cũ (`Unity e4b0f75c3` / `J2ME 6a6a2bf6b`), không mở cổng Bridge ra Internet.

---

## MỤC LỤC
1. [Bức tranh tổng thể & Bảng cấp phát ID chuẩn (Chốt Wave 3)](#1-bức-tranh-tổng-thể--bảng-cấp-phát-id-chuẩn-chốt-wave-3)
2. [Phase 0 — Vá lỗi nghiêm trọng Web / Bridge / DB trước khi mở tính năng](#2-phase-0--vá-lỗi-nghiêm-trọng-web--bridge--db-trước-khi-mở-tính-năng)
3. [Battle Pass 30 Ngày (Hộ Chiếu Chiến Binh)](#3-battle-pass-30-ngày-hộ-chiếu-chiến-binh)
4. [Hệ sinh thái Giữ chân: Điểm Danh 30 Ngày, Nhiệm Vụ Ngày/Tuần, Mời Bạn Bè & Vòng Quay May Mắn Minh Bạch](#4-hệ-sinh-thái-giữ-chân-điểm-danh-30-ngày-nhiệm-vụ-ngàytuần-mời-bạn-bè--vòng-quay-may-mắn-minh-bạch)
5. [Web Guild Hub, Live Boss Radar, Ops Alert Webhook & Live Feature-Flag Scheduler](#5-web-guild-hub-live-boss-radar-ops-alert-webhook--live-feature-flag-scheduler)
6. [Đặc tả Giao thức Client & Mở rộng `cmd 120` (`sub 4–7`)](#6-đặc-tả-giao-thức-client--mở-rộng-cmd-120-sub-47)
7. [Tóm tắt Di trú `long` Stat & Kiến trúc Anti-Cheat / Rate-Limit](#7-tóm-tắt-di-trú-long-stat--kiến-trúc-anti-cheat--rate-limit)
8. [Lộ trình Triển khai & Checklist Kiểm thử](#8-lộ-trình-triển-khai--checklist-kiểm-thử)

---

## 1. Bức tranh tổng thể & Bảng cấp phát ID chuẩn (Chốt Wave 3)

### 1.1 Kiến trúc luồng tích hợp Web ↔ Java Live Bridge ↔ MySQL

```mermaid
flowchart LR
    U[Người chơi / Trình duyệt] -->|HTTPS + CSRF + L7 Guard| W[PHP Portal<br/>ho-chieu.php / nhiem-vu.php<br/>bang-hoi.php / radar-boss.php]
    A[Admin is_admin=1] -->|HTTPS + CSRF| AP[web/admin/api.php]
    W -->|PDO TXN / Idempotency| DB[(MySQL nro)]
    W -->|Read cache 10-15s| C[web_boss_radar_cache]
    AP -->|X-Bridge-Secret<br/>127.0.0.1:18080| BR[Java WebAdminServer<br/>Live Bridge]
    W -->|Server-side only:<br/>retention_flush_inbox| BR
    BR --> H[WebAdminApiHandler<br/>EventManager / FeatureFlagScheduler]
    H --> DB
    H --> G[Game Loop / Player Sync Lock<br/>player_reward_inbox]
    G --> CL[Client Unity / J2ME<br/>cmd 120 sub 4-7]
    G --> WH[OpsAlertNotifier<br/>Discord / Telegram]
```

### 1.2 Bảng cấp phát ID sạch (Đã hiệu đính theo `ver-architect` `#124`)

| Tài nguyên | Đã chiếm dụng (KHÔNG ĐỤNG) | Cấp phát riêng cho tài liệu này |
|---|---|---|
| `item_template` | `1835` (*Vé nhiệm vụ tháng Vip*), `1871–1895`, **`1896–1898`** (Sprint 5), `1900` (*Ghost Rider*), **`1930–1932`** (BT4), **`1940–1959`** (Đại Thiên Sứ), **`1960`** (*Đá nâng cấp +10*) | **Tái sử dụng `1835`** (Vé VIP Battle Pass); **`1901–1920`** (Battle Pass / Điểm danh / Nhiệm vụ / Vòng quay); **`1961–1963`** (FE-Enhanced 3 slot Ma Giới — *chỉ dùng khi FE rebuild*); `1964–1999` dự phòng |
| `item_option_template` | `251–254` (*Set Thần Hủy Diệt*), `255` (*Dư ảnh cấp #*) | `256–259` dành cho mở rộng FE/Pet/Ascension tương lai *(Chặn bởi trần `writeByte` `0–255` (18 call site, `#191`); bản nháp `draft_sprint8` dùng `39, 172` + `188–190`)* |
| `part` / `head_avatar` | `part 0–2171` (gồm `2166–2171` cho `1896–1897`), `head_avatar 2166, 2169` | `part 2172+`, `head_avatar 2172+` |
| `data_badges` | `1–9`, `12–19` (`#19` đã là `idEffect=230` trong SQL — chỉ cần sửa fallback cũ `217` tại `Whis.java:35`) | `10–11, 20–24` Thành tựu/Fix; `25–27` PvP; `28–29` Chuyển sinh/Bang; `30+` dự phòng *(luôn chỉ định `id` tường minh vì `AUTO_INCREMENT=223`)* |
| `posts` | `...120–125` (`#123` S4B, **`#124` S5**, `#125` SKH) | **`126+`** (`AUTO_INCREMENT=126`) |
| `cmd 120` sub | `1` (link web), `2` (sửa link admin), `3` (boss tracker) | **`4`** Oxy HUD · **`5`** BP/Quest Toast & Badge · **`6`** Endless Tower HUD · **`7`** Anti-Cheat Heartbeat |
| `FEATURE_*` flags | Các cờ hiện có trong `event_config.properties:1-31` | **`FEATURE_BATTLE_PASS`**, **`FEATURE_RETENTION_HUB`**, **`FEATURE_BOSS_RADAR`**, **`FEATURE_OPS_WEBHOOK`**, **`FEATURE_FLAG_SCHEDULER`**, **`FEATURE_CMD120_EXT`** |

> [!IMPORTANT]
> **Điều kiện tiên quyết DB trước khi chạy code mới:** Chạy lại section 3 của `scripts/sprint5_expansion_all.sql` để đồng bộ đủ 26 dòng `item_template` (`1896–1898`, `1930–1932`, `1940–1959`) đang bị thiếu trong bản dump `sql/nro_dev_latest.sql`, đồng thời đồng bộ `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/`.

---

## 2. Phase 0 — Vá lỗi nghiêm trọng Web / Bridge / DB trước khi mở tính năng

Các lỗi sau đã được xác minh trực tiếp trên mã nguồn (`#117` và `ver-architect` `#124`):

### 2.1 Sửa lỗi lệch giao thức `live_op` (`web/admin/api.php:1631-1656` ↔ `WebAdminApiHandler.java:517-576`)
- **Hiện trạng lỗi:** `web/admin/api.php:1635` gọi `admin_bridge_call($op, $payload, 'POST', $currentUser)` với action là tên lệnh con (`broadcast_notify`, `reload_shop`, `reload_giftcode`, `reload_npc`, `gc_ram`, `start_maintenance`) và trường nội dung là `message`. Trong khi đó `src/server/webadmin/WebAdminApiHandler.java:517-576` lại bắt `action = "server_runtime_action"`, đọc `cmd`, và với `broadcast_notify` đọc trường `text`. Hệ quả: các nút Live Ops nhanh trên Web Admin gọi thẳng không khớp handler.
- **Bản vá chuẩn:**
  - Trong `web/admin/api.php:1631-1656`, đổi sang:
    ```php
    $payload = ['cmd' => $op];
    if ($op === 'broadcast_notify') {
        $text = trim((string)($in['text'] ?? $in['message'] ?? ''));
        if ($text === '') {
            admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập nội dung thông báo.'], 422);
        }
        $payload['text'] = $text;
    }
    if ($op === 'start_maintenance') {
        $payload['seconds'] = max(10, min(3600, (int)($in['seconds'] ?? 60)));
    }
    $br = admin_bridge_call('server_runtime_action', $payload, 'POST', $currentUser);
    ```
  - Bên Java (`WebAdminApiHandler.java:553`), giữ nguyên `text` làm chuẩn (có thể fallback đọc `message` nếu `text` rỗng để tương thích ngược).

### 2.2 Chặn race-condition & nhân đôi vật phẩm tại `player_buff_item` (`WebAdminApiHandler.java:1399-1424`)
- **Hiện trạng lỗi:**
  1. `WebAdminServer.java:114-120` chạy HTTP Bridge trên `Executors.newCachedThreadPool` (`WebAdmin-Bridge`). Handler `player_buff_item` (`WebAdminApiHandler.java:1399-1424`) gọi trực tiếp `InventoryService.gI().addItemBag/addItemBox(onlinePl, liveItem)` **không có lock đồng bộ** với game loop.
  2. Nếu có exception xảy ra *sau* khi `addItemBag` đã thành công (ví dụ lúc `sendItemBags` hoặc `PlayerDAO.updatePlayer`), khối `catch (Exception liveEx)` **nuốt lỗi và rơi xuống fallback ghi đè DB** (`UPDATE player SET items_bag = ?`) → vừa sai dữ liệu túi đồ vừa nguy cơ dupe đồ khi logout/save.
- **Bản vá bắt buộc:**
  - **Không bao giờ** dùng `player_buff_item` thô cho luồng người chơi tự nhận thưởng (Battle Pass, Điểm danh, Nhiệm vụ, Vòng quay).
  - Bọc mọi thao tác mutation trên `onlinePl` trong `synchronized (onlinePl)` (hoặc đẩy Runnable vào hàng đợi trên player tick ở `Player.update()`) và trả lỗi ngay nếu exception xảy ra sau khi `added == true` (tuyệt đối không fallback ghi đè DB).
  - Chuẩn hóa toàn bộ trao thưởng Web/Game qua **hàng đợi hộp thư hợp nhất `player_reward_inbox`** (xem mục 2.5).

### 2.3 Xoay vòng & tách bí mật `JAVA_BRIDGE_SECRET`
- **Hiện trạng lỗi:** `web/config/config.php:63,75` và `src/server/webadmin/WebAdminServer.java:43` đều hardcode chuỗi mặc định `NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4`.
- **Khắc phục:**
  - Sinh secret ngẫu nhiên ≥ 32 bytes (64 hex chars), đặt trong `web/config/config.secret.php` (gitignore) và `Config.properties` (`webadmin.bridge.secret=...`).
  - Xóa/vô hiệu hóa chuỗi mặc định cứng trong production (`WebAdminServer.java:108-111` từ chối khởi động Bridge nếu `bridgeSecret` rỗng hoặc trùng placeholder mặc định).
  - Đảm bảo `webadmin.bridge.host=127.0.0.1` và firewall chặn port `18080` từ bên ngoài.

### 2.4 Bù 5 cờ tính năng bị thiếu trong seed `web_event_state` (`sql/nro_dev_latest.sql:1436`)
- Bản dump `sql/nro_dev_latest.sql:1436` chỉ seed tới `FEATURE_UPGRADE_PLUS_10`, thiếu 5 cờ đã có trong `event_config.properties:26-30`, `src/event/EventManager.java:85-89`, và `web/includes/events_live.php:648-653`:
  - `FEATURE_NEW_MAPS_193_200` (`true`)
  - `FEATURE_MAP_197_OXY` (`true`)
  - `FEATURE_MAPS_195_196` (`true`)
  - `FEATURE_BT4` (`false`)
  - `FEATURE_DAI_THIEN_SU` (`false`)
- Migration SQL bù ngay khi deploy + bổ sung các cờ Retention mới (`FEATURE_BATTLE_PASS`, `FEATURE_RETENTION_HUB`, `FEATURE_BOSS_RADAR`, `FEATURE_OPS_WEBHOOK`, `FEATURE_FLAG_SCHEDULER`, `FEATURE_CMD120_EXT`).

### 2.5 Hàng đợi trao thưởng hợp nhất `player_reward_inbox` (Zero Race, Zero Loss)
Mọi tính năng thưởng lai Web ↔ Game (Battle Pass, Điểm danh, Nhiệm vụ, Mời bạn, Vòng quay) **không ghi thẳng `player.items_bag` từ PHP**. Thay vào đó ghi 1 dòng bất biến vào `player_reward_inbox`:

```sql
CREATE TABLE IF NOT EXISTS `player_reward_inbox` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `source` ENUM('BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','EVENT','ADMIN') NOT NULL,
  `ref_key` VARCHAR(96) NOT NULL COMMENT 'Chống trùng tuyệt đối giữa Web & Game',
  `title` VARCHAR(120) NOT NULL,
  `item_id` INT NOT NULL DEFAULT -1,
  `qty` INT NOT NULL DEFAULT 0,
  `options_json` TEXT NULL COMMENT 'JSON [[opt_id,param],...]',
  `reward_gold` BIGINT NOT NULL DEFAULT 0,
  `reward_gem` INT NOT NULL DEFAULT 0,
  `reward_ruby` INT NOT NULL DEFAULT 0,
  `reward_spin` INT NOT NULL DEFAULT 0,
  `status` ENUM('PENDING','PROCESSING','CLAIMED','EXPIRED') NOT NULL DEFAULT 'PENDING',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` DATETIME NULL,
  `claimed_at` DATETIME NULL,
  `error_msg` VARCHAR(255) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_inbox_ref` (`ref_key`),
  KEY `idx_inbox_player_status` (`player_id`, `status`),
  KEY `idx_inbox_acc_status` (`account_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

**Cơ chế nhận thưởng an toàn tuyệt đối (3 bước):**
1. Khi người chơi nhận trên Web (`web/api/retention.php`), PHP gọi Bridge `retention_flush_inbox` (tuỳ chọn best-effort) để báo game server nếu nhân vật đang online.
2. Khi Java xử lý (trên `synchronized (pl)` khi player bấm NPC **Thư / Hộp Quà** hoặc auto-flush lúc đăng nhập/trong `Player.update()`):
   - Khóa bản ghi DB bằng `UPDATE player_reward_inbox SET status='PROCESSING' WHERE id=? AND status='PENDING'` (kiểm tra `affectedRows == 1`).
   - Kiểm tra `InventoryService.gI().getCountEmptyBag(pl) >= requiredSlots` (nếu `item_id >= 0`). Nếu túi đầy → **trả lại `status='PENDING'`**, giữ nguyên quà, gửi thông báo *"Hành trang đầy, vui lòng chừa chỗ rồi mở lại Hộp Quà"*.
   - Nếu đủ chỗ → cộng tiền (clamp `gold <= Inventory.LIMIT_GOLD`) / item (deep copy `ItemOption`) / `luotquay` → cập nhật `status='CLAIMED', claimed_at=NOW()` + `PlayerDAO.updatePlayer(pl)` + `sendItemBags` + `sendMoney`.
3. **Không dùng `noel/index.php` kiểu cũ:** `web/noel/index.php:27-35,170-175` đang tính tiến độ Người Tuyết theo tổng Top 10 `point_sukien` kèm nút demo client `smDemoAdd`. Mọi hệ thống thưởng mới bắt buộc 100% **server-authoritative**.

### 2.6 Mở rộng Allowlist & Bảo mật chung
- `web/includes/security.php:40`: Giữ nguyên CSP `connect-src 'self'` (mọi request Bridge/Webhook đi từ backend PHP/Java).
- `web/includes/security.php:583-594`: Bổ sung vào `safe_redirect_target()`: `'ho-chieu.php'`, `'nhiem-vu.php'`, `'bang-hoi.php'`, `'radar-boss.php'`.
- Tận dụng sẵn `web_ddos_guard()`, `csrf_field()`/`verify_csrf()`, `rate_limit_check()` trong `web/includes/bootstrap.php` và `security.php`.

---

## 3. Battle Pass 30 Ngày (Hộ Chiếu Chiến Binh)

### 3.1 Cờ bật/tắt & Tái sử dụng tài nguyên sẵn có
- **Live flag:** `FEATURE_BATTLE_PASS=false` (và tùy chọn `BATTLE_PASS_SEASON_ID=1`) bổ sung vào:
  - `event_config.properties`
  - `src/event/EventManager.java:85-90,348-395`
  - `src/server/webadmin/WebAdminCodec.java:780-810,899-915`
  - `web/includes/events_live.php:633-654`
  - `web/admin/api.php:510-555` (`admin_event_definitions()`)
- **Tái sử dụng vật phẩm sẵn có:**
  - **`item 1835` (`Vé nhiệm vụ tháng Vip`)** — đã tồn tại trong DB (`#121`/`#124`), dùng làm vật phẩm kích hoạt nhánh VIP trong game (hoặc đổi bằng `vnd` trên web).
  - **`item 1901–1920`** — vùng cấp phát sạch cho Rương Hộ Chiếu, Thẻ XP Battle Pass, Vé Vòng Quay, Mảnh SKH/ĐTS khóa giao dịch.
- **Kinh tế (đồng bộ `S2b` từ `#125`):** Không nhả tràn lan Thỏi vàng `457` hay Gem tự do. Ưu tiên vật phẩm tiêu hao hữu ích, mảnh nâng cấp, cải trang HSD/VV khóa giao dịch (`opt 30`), vé vòng quay (`luotquay`), danh hiệu (`data_badges`).

### 3.2 DDL Cơ sở dữ liệu (InnoDB, utf8mb4)

```sql
CREATE TABLE IF NOT EXISTS `bp_season` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(32) NOT NULL COMMENT 'VD: BP-2027-01',
  `name` VARCHAR(100) NOT NULL,
  `start_at` DATETIME NOT NULL,
  `end_at` DATETIME NOT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 0,
  `vip_price_vnd` INT UNSIGNED NOT NULL DEFAULT 100000,
  `vip_ticket_item_id` INT NOT NULL DEFAULT 1835,
  `max_level` SMALLINT UNSIGNED NOT NULL DEFAULT 30,
  `xp_per_level` INT UNSIGNED NOT NULL DEFAULT 1000,
  `daily_mob_xp_cap` INT UNSIGNED NOT NULL DEFAULT 400,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_bp_code` (`code`),
  KEY `idx_bp_active` (`is_active`, `start_at`, `end_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_reward_config` (
  `season_id` INT UNSIGNED NOT NULL,
  `level` SMALLINT UNSIGNED NOT NULL,
  `track` ENUM('FREE','VIP') NOT NULL,
  `label` VARCHAR(100) NOT NULL,
  `item_id` INT NOT NULL DEFAULT -1,
  `qty` INT NOT NULL DEFAULT 0,
  `options_json` TEXT NULL,
  `reward_gold` BIGINT NOT NULL DEFAULT 0,
  `reward_gem` INT NOT NULL DEFAULT 0,
  `reward_ruby` INT NOT NULL DEFAULT 0,
  `reward_spin` INT NOT NULL DEFAULT 0,
  `icon_id` INT NOT NULL DEFAULT -1,
  PRIMARY KEY (`season_id`, `level`, `track`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_progress` (
  `season_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `xp` INT UNSIGNED NOT NULL DEFAULT 0,
  `level` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `is_vip` TINYINT(1) NOT NULL DEFAULT 0,
  `vip_unlocked_at` DATETIME NULL,
  `vip_unlock_source` ENUM('VND','ITEM_1835','ADMIN') NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`season_id`, `account_id`),
  KEY `idx_bp_prog_level` (`season_id`, `level`, `xp`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_claim_ledger` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `season_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `level` SMALLINT UNSIGNED NOT NULL,
  `track` ENUM('FREE','VIP') NOT NULL,
  `source` ENUM('WEB','GAME') NOT NULL,
  `status` ENUM('PENDING_MAIL','DELIVERED','FAILED') NOT NULL DEFAULT 'PENDING_MAIL',
  `idempotency_key` VARCHAR(96) NOT NULL,
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `delivered_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_bp_claim` (`season_id`, `account_id`, `level`, `track`),
  UNIQUE KEY `uq_bp_idem` (`idempotency_key`),
  KEY `idx_bp_claim_acc` (`account_id`, `season_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bp_xp_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `season_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `source` ENUM('CHECKIN','MOB_DAILY','QUEST_DAILY','QUEST_WEEKLY','BOSS_ENDGAME','KOL','ITEM_XP','ADMIN') NOT NULL,
  `xp_delta` INT NOT NULL,
  `ref_date` DATE NOT NULL,
  `ref_key` VARCHAR(96) NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_bp_xp_ref` (`ref_key`),
  KEY `idx_bp_xp_daily` (`season_id`, `account_id`, `source`, `ref_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 3.3 Nguồn XP (30 ngày = `30.000 XP`, dễ đạt Lv30 cho người chơi chăm)

| Nguồn XP | XP nhận | Giới hạn chống farm | Điểm hook Java / PHP |
|---|---:|---|---|
| Điểm danh ngày (`CHECKIN`) | `+150 XP` | 1 lần/ngày (`ref_key=CHK:S1:acc:date`) | `web/api/retention.php` |
| Hạ quái đầu ngày (`MOB_DAILY`) | `+150 XP` | 1 lần/ngày (cạnh `FREE_GEM_DAILY_EVENT`) | `src/mob/Mob.java:686` |
| Nhiệm vụ ngày (`QUEST_DAILY`) | `+100 XP` × 3 | Tối đa `300 XP/ngày` | `RetentionQuestService` + `QuyLaoKame.java:158` |
| Nhiệm vụ tuần (`QUEST_WEEKLY`) | `+500 XP` × 3 | Tối đa `1.500 XP/tuần` | `RetentionQuestService` |
| Hạ 4 Siêu Boss Endgame (`BOSS_ENDGAME`) | `+250 XP` | Tối đa `500 XP/ngày` (ghi async) | `UltimateHearts.java:116`, `BrolySuperBoss.java:92`, `GogetaUIEgoBoss.java:106`, `VegitoUltraEgoBoss.java:114` |
| Quét `MOB` cày chăm (`daily_mob_xp_cap`) | `+2 XP / 10 quái` | Cap `400 XP/ngày` | `Mob.java:683` (`monsterKillCountAutoTrain`) |

> Tổng F2P chăm chỉ: `~1.000–1.200 XP/ngày` → đạt **Lv30 trong 25–28 ngày** (có đệm 2–5 ngày lỡ hẹn). Người dùng `item 1835` mở nhánh VIP + nhận bù toàn bộ mốc VIP đã qua.

### 3.4 Tóm tắt Đường thưởng Free vs VIP (30 Mốc)

| Mốc Level | Nhánh FREE (tất cả người chơi) | Nhánh VIP (kích hoạt bằng `item 1835` hoặc `vip_price_vnd`) |
|---|---|---|
| Lv 1–9 (lẻ) | Vàng (`50M–150M`) hoặc Đá nâng cấp cơ bản | `2–4` Mảnh SKH/ĐTS + `1` Vé quay (`luotquay`) |
| Lv 5, 10, 15 | `1` Vé quay (`luotquay`) + Ngọc xanh (`20–50`) | `2–3` Vé quay + Đá bảo vệ / Thỏi vàng `457` (khóa `opt 30`) |
| Lv 20 | Rương phụ kiện / Cải trang `7 ngày` (khóa) | Cải trang mùa `30 ngày` + `3` Vé quay + Mảnh ĐTS |
| Lv 25 | `5` Mảnh chọn SKH (`1901–1920`) + `100` Ngọc | `10` Mảnh SKH + `1` Hộp Bông Tai / Đá +10 (`1960`, nếu bật `FEATURE_UPGRADE_PLUS_10`) |
| **Lv 30** | **1 Danh hiệu Hộ Chiếu + 3 Vé quay + 150 Ngọc** | **Cải trang/Danh hiệu Độc quyền mùa (VV, khóa `opt 30`) + 5 Vé quay + 1 Hộp SKH chọn dòng** |

### 3.5 Transaction chống nhận trùng Web ↔ In-Game (Anti-Double-Claim)
Cả `web/ho-chieu.php` → `web/api/retention.php` (`action=bp_claim`) lẫn NPC Hộ Chiếu trong game đều chạy **cùng 1 trình tự MySQL ACID**:

```sql
START TRANSACTION;

-- 1. Khóa dòng tiến độ của tài khoản trong mùa
SELECT level, is_vip, player_id
FROM bp_progress
WHERE season_id = :sid AND account_id = :aid
FOR UPDATE;

-- Kiểm tra: level >= :target_level VÀ (:track = 'FREE' OR is_vip = 1)
-- Nếu không đủ điều kiện -> ROLLBACK & trả 422

-- 2. Chốt sổ chống double-claim (UNIQUE KEY uq_bp_claim)
INSERT INTO bp_claim_ledger
  (season_id, account_id, player_id, level, track, source, status, idempotency_key)
VALUES
  (:sid, :aid, :pid, :lvl, :track, :src, 'PENDING_MAIL', :idem);
-- Nếu bị Duplicate Key (ER_DUP_ENTRY 1062) -> ROLLBACK & trả 409 "Mốc này đã nhận rồi"

-- 3. Đưa phần thưởng vào hộp thư hợp nhất (UNIQUE KEY uq_inbox_ref)
INSERT INTO player_reward_inbox
  (account_id, player_id, source, ref_key, title, item_id, qty, options_json,
   reward_gold, reward_gem, reward_ruby, reward_spin, status)
VALUES
  (:aid, :pid, 'BATTLE_PASS', CONCAT('BP:', LAST_INSERT_ID()), :title,
   :item_id, :qty, :opts, :gold, :gem, :ruby, :spin, 'PENDING');

COMMIT;
```
- **Chứng minh an toàn:** Dù người chơi bấm đồng thời cả trên điện thoại (Web) và trong game (NPC) cùng 1 mili-giây, InnoDB row lock + `UNIQUE KEY (season_id, account_id, level, track)` đảm bảo **chỉ duy nhất 1 request commit thành công**.
- Mở khóa VIP bằng `vnd` trên web dùng cập nhật nguyên tử:  
  `UPDATE account SET vnd = vnd - :price WHERE id = :aid AND vnd >= :price` → kiểm tra `rowCount() === 1` trước khi set `bp_progress.is_vip = 1`.
- Gửi tín hiệu `cmd 120 sub 5` (`eventType=2`, `badgeUpdate`) nếu người chơi online và có `capBits bit1`.

---

## 4. Hệ sinh thái Giữ chân: Điểm Danh 30 Ngày, Nhiệm Vụ Ngày/Tuần, Mời Bạn Bè & Vòng Quay May Mắn Minh Bạch

### 4.1 DDL Tổng hợp

```sql
CREATE TABLE IF NOT EXISTS `daily_checkin` (
  `account_id` INT NOT NULL,
  `month_key` CHAR(7) NOT NULL COMMENT 'YYYY-MM',
  `day_mask` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Bitmask 30/31 ngày',
  `streak` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `total_days` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `last_checkin_date` DATE NULL,
  PRIMARY KEY (`account_id`, `month_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `daily_checkin_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `month_key` CHAR(7) NOT NULL,
  `day_num` TINYINT UNSIGNED NOT NULL,
  `ip_hash` CHAR(64) NOT NULL,
  `ua_hash` CHAR(64) NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_checkin_day` (`account_id`, `month_key`, `day_num`),
  KEY `idx_checkin_ip_day` (`ip_hash`, `month_key`, `day_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `retention_quest_template` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `scope` ENUM('DAILY','WEEKLY') NOT NULL,
  `code` VARCHAR(40) NOT NULL,
  `title` VARCHAR(120) NOT NULL,
  `target_count` INT UNSIGNED NOT NULL,
  `bp_xp` INT UNSIGNED NOT NULL DEFAULT 0,
  `reward_item_id` INT NOT NULL DEFAULT -1,
  `reward_qty` INT NOT NULL DEFAULT 0,
  `reward_options_json` TEXT NULL,
  `reward_gem` INT NOT NULL DEFAULT 0,
  `reward_spin` INT NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_rq_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `retention_quest_progress` (
  `account_id` INT NOT NULL,
  `quest_id` INT UNSIGNED NOT NULL,
  `period_key` VARCHAR(10) NOT NULL COMMENT 'YYYY-MM-DD hoặc YYYY-Www',
  `progress` INT UNSIGNED NOT NULL DEFAULT 0,
  `claimed_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`account_id`, `quest_id`, `period_key`),
  KEY `idx_rqp_period` (`period_key`, `quest_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `referral_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `referrer_account_id` INT NOT NULL,
  `referee_account_id` INT NOT NULL,
  `referee_ip_hash` CHAR(64) NOT NULL,
  `referrer_ip_hash` CHAR(64) NOT NULL,
  `status` ENUM('PENDING','QUALIFIED','REJECTED_ABUSE') NOT NULL DEFAULT 'PENDING',
  `qualified_at` DATETIME NULL,
  `reward_claimed_at` DATETIME NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_referee` (`referee_account_id`),
  KEY `idx_referrer_status` (`referrer_account_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `lucky_wheel_pool` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `pool_code` VARCHAR(24) NOT NULL DEFAULT 'MAIN',
  `slot_order` TINYINT UNSIGNED NOT NULL,
  `label` VARCHAR(100) NOT NULL,
  `item_id` INT NOT NULL DEFAULT -1,
  `qty` INT NOT NULL DEFAULT 1,
  `options_json` TEXT NULL,
  `reward_gold` BIGINT NOT NULL DEFAULT 0,
  `reward_gem` INT NOT NULL DEFAULT 0,
  `weight` INT UNSIGNED NOT NULL,
  `is_grand_prize` TINYINT(1) NOT NULL DEFAULT 0,
  `max_daily_stock` INT NOT NULL DEFAULT -1 COMMENT '-1 = không giới hạn',
  `icon_id` INT NOT NULL DEFAULT -1,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_wheel_pool` (`pool_code`, `enabled`, `slot_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `lucky_wheel_pity` (
  `account_id` INT NOT NULL,
  `pool_code` VARCHAR(24) NOT NULL DEFAULT 'MAIN',
  `spins_since_grand` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `total_spins` INT UNSIGNED NOT NULL DEFAULT 0,
  `last_spin_at` DATETIME NULL,
  PRIMARY KEY (`account_id`, `pool_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `lucky_wheel_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `pool_code` VARCHAR(24) NOT NULL DEFAULT 'MAIN',
  `pool_item_id` INT UNSIGNED NOT NULL,
  `label` VARCHAR(100) NOT NULL,
  `pity_triggered` TINYINT(1) NOT NULL DEFAULT 0,
  `rng_roll` INT UNSIGNED NOT NULL,
  `weight_sum` INT UNSIGNED NOT NULL,
  `ip_hash` CHAR(64) NOT NULL,
  `idempotency_key` VARCHAR(96) NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_wheel_idem` (`idempotency_key`),
  KEY `idx_wheel_stock` (`pool_item_id`, `created_at`),
  KEY `idx_wheel_acc` (`account_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 4.2 Điểm danh 30 ngày & Nhiệm vụ Ngày/Tuần
- **Điểm danh (`web/nhiem-vu.php` + `web/api/retention.php?action=checkin`):**
  - Mốc thường: ngày lẻ Vàng/Ngọc nhỏ, ngày chẵn Đá nâng cấp/Item sự kiện; **mốc tích lũy 7 / 14 / 21 / 30 ngày** thưởng thêm Vé quay (`luotquay`) + Mảnh SKH + `+150 XP BP/ngày`.
  - Transaction khóa `daily_checkin FOR UPDATE` + `INSERT INTO daily_checkin_log` (`uq_checkin_day`) → đẩy quà vào `player_reward_inbox`.
- **Nhiệm vụ Ngày (3) & Tuần (3):**
  - *Ngày:* Đăng nhập & điểm danh · Hạ `500` quái hợp lệ · Hoàn thành 1 phó bản/NV hàng ngày (`data_side_task`).
  - *Tuần:* Hạ `1` Siêu Boss Endgame (đọc trực tiếp từ `boss_endgame_logs`) · Thắng `5` trận Siêu Hạng · Tham gia `3` ngày Điểm danh trong tuần.
  - Ghi tiến độ từ Java qua async executor (cùng pattern `BossEndgameLogDAO.java:17-48`).

### 4.3 Mời Bạn Bè (Referral) — Tái sử dụng cột có sẵn `account.gioithieu` & `account.xacnhan_gioitheu`
> **Lưu ý chính tả DB:** Cột xác nhận trong `sql/nro_dev_latest.sql:61` viết là **`xacnhan_gioitheu`** (thiếu chữ `i`). Cột người giới thiệu là **`gioithieu`** (`sql/nro_dev_latest.sql:60`). Không tự tạo cột mới gây trùng.

1. **Khi đăng ký (`web/dang-ky.php:27-35` + `register_account()` tại `web/includes/auth.php:108-162`):**
   - Hỗ trợ link `dang-ky.php?ref=<username_hoac_id>`.
   - Lưu `account.gioithieu = referrer_id` **chỉ khi**:
     - Tài khoản giới thiệu tồn tại và `ban = 0`.
     - `referrer_id != new_account_id`.
     - IP đăng ký (`get_client_ip()`) khác IP gần nhất của người giới thiệu (nếu trùng IP vẫn cho tạo tài khoản nhưng đánh dấu `referral_log.status = 'REJECTED_ABUSE'`).
   - Giữ nguyên `account.xacnhan_gioitheu = 0`.
2. **Điều kiện duyệt (`QUALIFIED`):**
   - Tài khoản được mời có nhân vật đạt **Sức mạnh ≥ 100 Tr** (hoặc ≥ mốc cấu hình) **VÀ** đã Điểm danh ≥ 3 ngày khác nhau.
   - Khi đủ điều kiện, cron/API nguyên tử cập nhật `account.xacnhan_gioitheu = 1`, `referral_log.status = 'QUALIFIED'`, rồi đẩy quà cho **cả 2 bên** vào `player_reward_inbox` (mỗi bên nhận `1–2` Vé quay + vật phẩm khóa giao dịch).

### 4.4 Vòng Quay May Mắn Minh Bạch (`account.luotquay` + Công khai tỷ lệ + Pity đồng bộ `#125`)
Tận dụng sẵn cột **`account.luotquay`** (`sql/nro_dev_latest.sql:53`, đã load tại `src/database/beardev.java:72` & `web/includes/auth.php:30`).

#### Bảng tỷ lệ công khai (hiển thị trực tiếp trên `web/nhiem-vu.php`, `weight_sum = 10000`)

| Ô | Phần thưởng | Weight | Tỷ lệ công bố | Giới hạn/ngày | Đánh dấu |
|---:|---|---:|---:|---:|---|
| 1 | `10M` Vàng (khóa theo trần `LIMIT_GOLD`) | `2800` | **28.00%** | Không giới hạn | Thường |
| 2 | `15` Ngọc xanh | `2400` | **24.00%** | Không giới hạn | Thường |
| 3 | `1` Vé buff / Bùa ngắn hạn | `1800` | **18.00%** | Không giới hạn | Thường |
| 4 | `3` Đá nâng cấp cơ bản | `1200` | **12.00%** | Không giới hạn | Khá |
| 5 | `1` Đá bảo vệ (khóa) | `800` | **8.00%** | `200`/ngày | Hiếm |
| 6 | **`1` Mảnh Set Thần Hủy Diệt (đồng bộ `#125`!)** | `650` | **6.50%** | `150`/ngày | Hiếm |
| 7 | `1` Thỏi vàng `457` (khóa `opt 30`) | `250` | **2.50%** | `50`/ngày | Rất hiếm |
| 8 | **Giải Đặc Biệt: Rương Chọn SKH THD (100% chọn món `OpenSKH`)** | `100` | **1.00%** | `10`/ngày | **GRAND PRIZE (Pity)** |
| **Tổng** | | **`10000`** | **100.00%** | | |

> **Liên kết cân bằng `#125` (SKH Pity):** Kết quả Monte-Carlo `N = 20,000` (`#125`) cho thấy chọn món (`OpenSKH`) + **Pity 25** (hoặc **Pity 15 + Đổi 25 Mảnh → 1 Món**) cho thời gian hoàn thiện bộ 5 món ổn định (~30.9–39.8 rương, thay vì 132.6–160.1 rương do bug lệch 4.11× của `randTempItemKichHoat()`). Vòng quay này **không** làm gãy cân bằng S2b vì: (1) Mảnh/Thỏi vàng đều khóa hoặc có trần kho ngày, (2) **Hard Pity giải đặc biệt đặt ở lượt `50`** (`spins_since_grand >= 49` đảm bảo ô #8 và reset về `0`), và (3) nếu ô #8 hết `max_daily_stock`, chuyển sang ô #6 + hoàn trả `50%` tiến độ pity.

#### Luồng quay nguyên tử (PHP `web/api/retention.php?action=wheel_spin`)
1. `verify_csrf()` + `rate_limit_check('wheel_spin', account_id)` (1 lượt / 2s).
2. `START TRANSACTION`:
   - `UPDATE account SET luotquay = luotquay - 1 WHERE id = ? AND luotquay > 0` → bắt buộc `rowCount() === 1` (nếu `0` → rollback, hết lượt).
   - `SELECT spins_since_grand FROM lucky_wheel_pity WHERE account_id=? AND pool_code='MAIN' FOR UPDATE`.
   - Tính `weight_sum` từ các ô `enabled=1` còn `max_daily_stock`.
   - Nếu `spins_since_grand >= 49` và ô Grand còn tồn → `pity_triggered = 1`, chọn ô Grand; ngược lại quay bằng CSPRNG **`random_int(1, $weightSum)`**.
   - Ghi `lucky_wheel_log` (`uq_wheel_idem`, `rng_roll`, `weight_sum`, `ip_hash`), cập nhật `lucky_wheel_pity`.
   - Ghi phần thưởng vào `player_reward_inbox`.
3. `COMMIT`. Trang GET hiển thị 20 lượt trúng gần nhất (ẩn bớt username giữa, vd: `son***99`) để chứng minh minh bạch.

### 4.5 Kiểm soát chống Clone / Lạm dụng IP (Không ban oan quán net)

| Tính năng | Rate-limit theo Account | Giới hạn theo IP / Ngày | Cờ rà soát bất thường (Audit, KHÔNG auto-ban) |
|---|---|---|---|
| Điểm danh 30d | 1 lần / ngày | Tối đa `3` tài khoản / IP / ngày | Ghi `admin_audit_log` khi `>= 4` tài khoản cùng IP/ngày |
| Nhiệm vụ Ngày/Tuần | 1 lần claim / quest / kỳ | 10 req / phút / IP | Trùng `ip_hash` + `ua_hash` hoàn thành cùng timestamp |
| Mời bạn bè | Chặn tự giới thiệu (`self`) | Tối đa `5` ref `QUALIFIED` / IP / tháng | Block thưởng nếu `referrer_ip_hash == referee_ip_hash`; subnet `/24` burst đẩy vào hàng chờ duyệt Admin |
| Vòng quay | `1` lượt / `2s`, tối đa `100` lượt / ngày | `40` req / phút / IP | Burst đa tài khoản cùng phút |

Tái sử dụng trực tiếp hàm `rate_limit_check()`, `rate_limit_hit()` (`web/includes/security.php:487-535`) — bổ sung key theo `(action, account_id)` song song với key theo IP sẵn có.

---

## 5. Web Guild Hub, Live Boss Radar, Ops Alert Webhook & Live Feature-Flag Scheduler

### 5.1 Web Guild Hub (`web/bang-hoi.php` — Read-Only Public Portal)
Tái sử dụng 100% cấu trúc dữ liệu sẵn có:
- Danh sách bang: `get_top_clan()` (`web/includes/rankings.php:236-265`).
- Giải mã thành viên `clan.members`: tái sử dụng `admin_ops_parse_clan_members()` (`web/admin/api_ops.php:95-136`) — tách thành helper dùng chung trong `web/includes/clan_helper.php` để không include `_guard.php`.
- Nguồn SQL: `clan` (`id, NAME, NAME_2, slogan, img_id, power_point, max_member, clan_point, LEVEL, members, thanhTichBDKB, thongTinLeader`, `sql/nro_dev_latest.sql:239-256`) + `flag_bag` (`id, NAME, icon_id`) + `player.clan_id` (`sql/nro_dev_latest.sql:967`).
- **Dữ liệu hiển thị công khai:** Hồ sơ bang, biểu tượng cờ (từ icon public đã cache, không lộ endpoint admin), danh sách thành viên (vai trò Bang chủ / Phó bang / Thành viên, sức mạnh), kỷ lục BDKB / Khí Gas / CDRD, tổng sức mạnh. **Tuyệt đối ẩn** `account_id`, `ip_address`, `email`, JSON raw.
- *Lưu ý dependency:* Vá bug `Clan.java:408-420` (`tops="cc"`) & `Clan.java:494-496` (`updateThongTinLeader` ghi nhầm `thanhTichBDKB`) ở track Clan (`#118`/`#124`).

### 5.2 Live Boss Radar (`web/radar-boss.php` + `web/api/boss_radar.php`)
- **Nguyên tắc vàng:** Trình duyệt người chơi **KHÔNG BAO GIỜ** gọi trực tiếp Java Bridge (`127.0.0.1:18080`).
- **Cơ chế cache server-side 10–15s:**
  - `web/api/boss_radar.php` kiểm tra file cache (hoặc bảng `web_boss_radar_cache`) có TTL `12s` với `LOCK_EX` (tránh thundering herd khi đông người mở trang).
  - Nếu hết hạn, backend PHP dùng helper gọi `bosses_list` qua Bridge (`WebAdminGameOps.java:258-347`), **lọc bỏ toàn bộ trường nhạy cảm**:
    - **GIỮ:** `boss_id`, `name`, `group`, `is_on_map`, `hp_pct` (làm tròn nguyên `%`), `map_id`, `map_name`, `rest_left_sec` *(với Boss Endgame `193/197/200` ẩn `zone_id` hoặc đặt `-1` để giữ tính cạnh tranh săn Boss)*.
    - **XÓA BỎ:** `uid`, tọa độ `x/y`, `target_name`, danh sách `online_players`, mọi nút `pull_player`/`teleport`.
  - Kết hợp hiển thị **20 lần hạ & rơi đồ hiếm gần nhất** từ `boss_endgame_logs` (đã có truy vấn chuẩn tại `web/bang-xep-hang.php:25-36`; 4 Boss đã gọi `BossEndgameLogDAO.logKill` tại `BrolySuperBoss.java:92`, `GogetaUIEgoBoss.java:106`, `UltimateHearts.java:116`, `VegitoUltraEgoBoss.java:114`).

### 5.3 Discord / Telegram Ops Alert Webhook (`src/server/OpsAlertNotifier.java`)
- **Cấu hình mật:** Đặt trong `Config.properties` (Java) và `web/config/config.secret.php` (PHP):
  ```properties
  ops.alert.enable=false
  ops.alert.discord.webhook=
  ops.alert.telegram.bot_token=
  ops.alert.telegram.chat_id=
  ```
  Không lưu webhook URL trong bảng DB công khai hoặc JS.
- **Kiến trúc gửi không chặn game loop:**
  - Dùng `Executors.newSingleThreadExecutor` daemon (đúng pattern `src/database/BossEndgameLogDAO.java:17-21`), HTTP connect/read timeout `3000ms`, retry tối đa `1` lần khi `5xx`.
  - Cooldown per-event-key bằng `ConcurrentHashMap<String, Long>` (mặc định `60s` / loại cảnh báo) để tránh spam rate-limit Discord (`429`).
- **Danh sách sự kiện phát cảnh báo:**
  1. 4 Siêu Boss Endgame spawn / bị hạ kèm đồ hiếm rơi (`UltimateHearts`, `BrolySuperBoss`, `GogetaUIEgoBoss`, `VegitoUltraEgoBoss`).
  2. Bắt đầu / kết thúc bảo trì (`PanelQuanLy.java:752`).
  3. Thay đổi cờ `FEATURE_*` thủ công hoặc qua Scheduler (`WebAdminCodec.java:899`).
  4. Bùng phát chặn Web DDoS L7 (`web/includes/security.php:457`) — gom nhóm 1 cảnh báo / 5 phút.
  5. Cảnh báo nghi ngờ tốc độ / dupe / admin thu hồi vật phẩm giá trị lớn (`security_audit_logs` mức `HIGH`/`CRITICAL`).
- Nút **Test Webhook** trong `web/admin/api.php` (đòi hỏi `admin_require_api()` + CSRF).

### 5.4 Live Feature-Flag Scheduler (`feature_flag_schedule` + Java `ScheduledExecutorService`)
Kế thừa trực tiếp pattern `PanelQuanLy.MAINTENANCE_SCHEDULER` (`src/server/PanelQuanLy.java:101,736-768`).

```sql
CREATE TABLE IF NOT EXISTS `feature_flag_schedule` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `flag_key` VARCHAR(64) NOT NULL,
  `target_value` TINYINT(1) NOT NULL,
  `run_at` DATETIME NOT NULL,
  `repeat_rule` ENUM('NONE','DAILY','WEEKLY') NOT NULL DEFAULT 'NONE',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `last_run_at` DATETIME NULL,
  `created_by` VARCHAR(32) NOT NULL DEFAULT 'Admin',
  `note` VARCHAR(255) NOT NULL DEFAULT '',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ffs_due` (`enabled`, `run_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

- **Luồng thực thi `FeatureFlagScheduler.java`:**
  - Chạy định kỳ mỗi `30s` (single-thread `ScheduledExecutorService`), kiểm tra các dòng `enabled=1 AND run_at <= NOW()`.
  - Xây dựng `JsonObject patch` chỉ chứa `{flag_key: target_value}` rồi gọi thẳng **`WebAdminCodec.applyAndSaveEventConfig(patch)`** (`WebAdminCodec.java:841-915`) — hàm này **đã tự động**:
    1. Giữ ràng buộc duy nhất 1 sự kiện lễ hội chính.
    2. Ghi `event_config.properties`.
    3. Gọi `EventManager.syncRuntime()` để spawn/thu hồi Boss & NPC ngay lập tức.
  - Cập nhật `last_run_at = NOW()`. Nếu `repeat_rule='NONE'` thì `enabled=0`; nếu `DAILY`/`WEEKLY` thì cộng `run_at + 1 ngày / 7 ngày`.
  - Đồng bộ lại `web_event_state` + `web_events_sync_forum_visibility()` (`web/includes/events_live.php:670-699`) và ghi `WebAdminCodec.appendLog()` (`WebAdminCodec.java:995`) + bắn cảnh báo `OpsAlertNotifier`.
- **API Bridge mới trong `WebAdminApiHandler.java`:** `flag_schedule_list`, `flag_schedule_save`, `flag_schedule_delete`, `flag_schedule_toggle`.

---

## 6. Đặc tả Giao thức Client & Mở rộng `cmd 120` (`sub 4–7`)

> Đồng bộ từ `res-fe-protocol` (`#119`) và hiệu đính theo `ver-architect` (`#124`).

### 6.1 Ranh giới Zero-Rebuild vs TextData vs FE-Enhanced

| Tầng | Hạng mục tiêu biểu | Cơ chế / Ràng buộc cứng |
|---|---|---|
| **Zero-Rebuild** (`0` build FE) | Vật phẩm mới (`1901–1929`), options `251–255` *(dải `256–259` chặn bởi trần `writeByte` `0–255` (18 call site, `#191`); bản nháp `draft_sprint8` dùng `39, 172` + `188–190`)*, `part 2172+`, `data_badges` (`msg 24 sub 2`), Map `195/196`, Map `197` Oxy DoT + item `1898`, Battle Pass / Nhiệm vụ / Điểm danh qua NPC + Web, `FEATURE_*` flags | `DataGame.java:31-35` hiện tại: `vsData=13, vsMap=5, vsSkill=1, vsItem=17, vsRes=1`. **Trần `writeByte` tại `DataGame.java:220-234` (`CMD -28 sub 6`):** `MAP_TEMPLATES`, `NPC_TEMPLATES`, `MOB_TEMPLATES` ≤ `255`. *(Ghi chú `#124`: `item 1930–1960` đã bị Sprint 5/Đá +10 chiếm dụng, KHÔNG coi là slot trống!)* |
| **TextData-Only** | Đường đi Xmap cho Map `195↔196`, `167/169–173`, `186–188` | Đóng gói lại `Resources/TextData/{LinkMapsXmap,AutoLinkMapsWaypoint,GroupMapsXmap}.bytes` (lưu ý chỉ số menu `GokuSSJ`/`Whis` dịch chuyển khi tắt `FEATURE_NEW_MAPS_193_200`). |
| **FE-Enhanced** (cần build Unity / J2ME) | HUD Oxy (`sub 4`), Toast & Badge BP/Quest (`sub 5`), HUD Tháp Vô Tận (`sub 6`), Anti-Cheat Heartbeat (`sub 7`), `long` HP/MP/Dame (`>2.14B`), 3 slot trang bị Ma Giới **`1961–1963`**, >255 map/mob | Cần `capBits` opt-in trên `cmd 120 sub 1` để tuyệt đối không ảnh hưởng Client cũ. |

### 6.2 Định dạng Wire chính xác của `cmd 120`

`Message(120)` dùng **header độ dài 2-byte** (`MessageSendCollect.java:78-85`), big-endian `DataOutputStream`, tối đa `16,384 B`.

**Sub-command cũ (GIỮ NGUYÊN 100%, `Controller.java:695-715`, `ServerManager.java:303-379`):**
- `sub 1` C→S: `[byte sub=1]` + *(tùy chọn mới)* **`[int capBits]`** (kiểm tra `available() >= 4`, mặc định `0` cho client cũ)  
  S→C: `[byte sub=1][UTF linkWeb][bool isAdmin]`
- `sub 2` C→S: `[byte sub=2][UTF newUrl]` *(admin-only)*
- `sub 3` C→S: `[byte sub=3]`  
  S→C: `[byte sub=3][short count<=100] × { [UTF bossName][UTF mapName][short mapId][byte zoneId (-1 if !isAdmin)] }`

**Sub-command mới (luôn mở đầu bằng `[byte sub][byte schemaVer=1]`):**

| Sub | Chiều | Payload chính xác (sau `byte sub`, `byte ver=1`) | Nhịp gửi / Kích hoạt | Bit `capBits` |
|---|---|---|---|---|
| **`sub 4`** Live Oxy HUD | S→C | `[bool active][byte oxyPct 0..100][int buffTtlSec][byte flags]` (`bit0=safeY<=384`, `bit1=ngạt`, `bit2=buff1898`) | Vào/ra map `197`, dùng `1898` (`UseItem.java:1918-1927`), mỗi `3s` khi đổi | `bit0` (`1 << 0`) |
| **`sub 5`** BP / Quest Toast & Badge | S→C | `[byte eventType (0=snapshot,1=toast,2=badge)][short claimableTotal][short bpUnclaimed][short dailyUnclaimed][short bpLevel][int bpXp][int bpXpNext][bool vipActive][UTF title][UTF body][short iconId]` | Login (`Controller.sendInfo`), hoàn thành/nhận thưởng BP/Quest, đổi cờ `FEATURE_BATTLE_PASS` | `bit1` (`1 << 1`) |
| **`sub 6`** Endless Tower HUD | S→C | `[bool active][short floor 1..100][short timerRemainSec][short bossHpPct (-1 nếu không boss)][byte modCount] × { [byte modId][short modParam] }[byte flags]` (`bit0=party,bit1=pause,bit2=boss,bit3=clear`) | Bắt đầu/qua tầng, mỗi `1s` (hoặc delta `5s`), rời tháp | `bit2` (`1 << 2`) |
| **`sub 7`** Anti-Cheat Heartbeat | S→C / C→S | **S→C:** `[int seq][long serverTsMs][int nonce][byte reqFlags]`<br/>**C→S:** `[int seq][long clientTsMs][int clientVersion][byte platform][UTF clientHashShort<=64B][int activeModFlags][byte[16] hmacTag]` | S→C mỗi `30s ± 5s` sau login; C→S trong `10s`; `HMAC-SHA256(perSessionSecret, seq\|nonce\|userId\|clientHashShort)` cắt 16B | `bit3` (`1 << 3`) |

> **Tương thích ngược bắt buộc:**
> 1. `MessageSendCollect.readMessage` (`L29-46`) cô lập từng frame theo `size` byte → sub lạ không làm lệch stream.
> 2. Server **CHỈ** gửi `sub 4/5/6/7` khi client khai báo đúng bit trong `capBits`.
> 3. Client mới phải kiểm tra `if (ver > 1)` để bỏ qua byte đuôi chưa biết và bọc `try/catch` từng `sub`.
> 4. Vá `Controller.java:695-715`: thêm `if (_msg.reader().available() < 1) break;` + cooldown (`sub 1: 2s`, `sub 2: 3s`, `sub 3: 3s` kèm cache boss `2s`).

---

## 7. Tóm tắt Di trú `long` Stat & Kiến trúc Anti-Cheat / Rate-Limit

> Tổng hợp ngắn gọn từ `#119` kèm đường dẫn đã hiệu đính của `ver-architect` (`#124`).

### 7.1 Di trú `long` cho HP / MP / Dame (`96` điểm ghi wire)
- **Hiện trạng:** `NPoint.java:70-72` & `MobPoint.java:9-11` dùng `int` (clamp `2_147_483_647` tại `NPoint.java:936-940,1059-1063,1269-1273,1376,1397,1405,1507-1514`), trong khi `power`/`tiemNang` đã là `long`. Tiền lệ `writeLong` có sẵn cho `gold` tại `PlayerService.java:130-134` (`session.version >= 214`).
- **Nhóm lệnh chính bị ảnh hưởng:** `CMD -42` (`Service.java:776-788`), `CMD -107` (`Service.java:1598-1602`), `CMD -30 sub 4/5/6/7/9/14/15` (`PlayerService.java:83,95,139-140`, `Service.java:595-644,1120-1121,2561-2562,2876-2877`), `CMD -5` (`Zone.java:555-556`, `Service.java:2780-2781`), `CMD -24/-13/-9..-12` (quái), `CMD -60/51/56/-95/101/102`, `CMD -28 sub 6` (`DataGame.java:237`), và `CMD -3` TNSM truncation (`PlayerService.java:53`).
- **Chiến lược khuyến nghị:**
  - **1–2 Sprint tới (Option A — Int-Safe):** Giữ mọi HP/MP/Dame `<= 2,100,000,000`; tăng độ khó qua khiên/phá giáp/multi-phase/modifier (khớp mô phỏng Tháp 100 tầng `#125`).
  - **Dài hạn (Option B — Dual-Mode):** Mở rộng nội bộ sang `long` → gate `writeLong` bằng **`capBits bit4`** (hoặc `session.version >= 230`), tuyệt đối không trộn `int` và `long` trong cùng 1 phiên.

### 7.2 Các lỗ hổng Anti-Cheat / Giao dịch cần vá ngay (đã hiệu đính `#124`)
1. **`src/services/PlayerService.java:254` (HIGH):** `banPlayer()` chạy `UPDATE account SET ban = 0` (**mở khóa thay vì khóa!**). Đổi thành **`ban = 1`**.
2. **`src/services_func/Trade.java:456` (MED — sửa đúng đường dẫn):** kiểm tra `!player2.isBot` thay vì **`!player1.isBot`** khi cộng `itemsTrade2` vào `itemsBag1`.
3. **`src/database/HistoryTransactionDAO.java:88-89,95` (LOW — hiệu đính số dòng):** ghép chuỗi SQL trực tiếp trong `DELETE` (`:88-89`) và gọi `ps.close()` thiếu null-check ở `finally` (`:95`). Đổi sang `PreparedStatement` + `try-with-resources`.
4. **Rate-limit theo từng lệnh (`CommandRateLimiter`):** `CMD -7` (`20/s`, burst `30`), `CMD 54/-60/-45` (`12/s`, burst `20`), `CMD -20` (`10/s`), `CMD -86/-100/-81/6/7/-43` (`4/s`), `CMD 44` (`2/s`), `CMD -71` (`1/5s`), `CMD 120 sub 1-3` (`1/2s`). Theo dõi theo `session.id` (tránh phạt nhầm quán net).
5. **Chống speedhack (`PlayerService.playerMove`):** Kiểm tra `maxPx = baseSpeed * clamp(dtSec,0.05,1.5) * 1.45 + 96` (miễn khi teleport/admin/grace `2s` đổi map), vi phạm → snapback `resetPoint` + ghi log.
6. **Ghi log bất đồng bộ:** Thêm 2 bảng `security_audit_logs` & `player_suspicion_scores` (chi tiết DDL trong `#119`), retention `INFO/WARN` 14 ngày và `HIGH/CRITICAL` 90 ngày, cảnh báo `HIGH/CRITICAL` đẩy thẳng vào `OpsAlertNotifier`.

---

## 8. Lộ trình Triển khai & Checklist Kiểm thử

### 8.1 Thứ tự triển khai khuyến nghị

| Pha | Hạng mục | Rủi ro | Build FE? |
|---|---|---|---|
| **Phase 0 (Điều kiện tiên quyết)** | Chạy lại `scripts/sprint5_expansion_all.sql` section 3 · Vá `api.php:1631-1656` (`live_op`→`server_runtime_action`) · Vá `WebAdminApiHandler.java:1399-1424` (lock `onlinePl`, bỏ fallback overwrite) · Xoay `JAVA_BRIDGE_SECRET` · Bù 5 cờ `web_event_state` · Vá `PlayerService.java:254`, `Trade.java:456`, `HistoryTransactionDAO.java:88-89,95` · Tạo `player_reward_inbox` | Thấp (Sửa bug) | Không |
| **Phase 1 (Read-Only + Ops)** | `web/bang-hoi.php` (Guild Hub) · `web/radar-boss.php` + cache `12s` · `OpsAlertNotifier.java` (Discord/Telegram) · Hardening `cmd 120` `available()` + cooldown + cache `sub 3` | Rất thấp | Không |
| **Phase 2 (Retention Core)** | `FeatureFlagScheduler` (`feature_flag_schedule`) · `web/nhiem-vu.php` (Điểm danh 30d + Nhiệm vụ Ngày/Tuần + Mời bạn `gioithieu`/`xacnhan_gioitheu`) | Trung bình | Không |
| **Phase 3 (Engagement & Monetization)** | Vòng quay may mắn minh bạch (`account.luotquay`, Pity 50) · Battle Pass 30 ngày (`FEATURE_BATTLE_PASS`, `item 1835`, `1901–1920`) · `CommandRateLimiter` & Speedhack check | Trung bình | Không |
| **Phase 4 (FE-Enhanced, tùy chọn)** | Triển khai `cmd 120 sub 4–7` kèm `capBits` trên Unity/J2ME · Đánh giá `capBits bit4` (`long` HP/MP/Dame) nếu vượt trần `2.14B` | Cao | **Có** |

### 8.2 Checklist kiểm thử bắt buộc trước khi bật Live
- [ ] **Double-claim stress test:** Bắn 10 request song song (`bp_claim`, `checkin`, `wheel_spin`) giữa PHP và NPC Java → chỉ **duy nhất 1** dòng vào `bp_claim_ledger` / `lucky_wheel_log` / `player_reward_inbox`.
- [ ] **Túi đồ đầy:** Nhân vật 0 ô trống nhận quà từ `player_reward_inbox` → `status` quay về `PENDING`, không mất quà, không rollback âm tiền.
- [ ] **Lệnh `live_op` trên Web Admin:** `broadcast_notify`, `reload_shop`, `reload_giftcode`, `gc_ram` trả `200 OK` qua Bridge mới.
- [ ] **Kiểm tra rò rỉ Boss Radar:** Gọi `web/api/boss_radar.php` ẩn danh → không có `uid`, `x`, `y`, `target_name`, `online_players`, không có route gọi thẳng `18080`.
- [ ] **Anti-clone:** 4 tài khoản cùng IP điểm danh trong ngày → tài khoản thứ 4 bị chặn `429` và ghi log audit; 2 tài khoản trùng IP đăng ký qua `?ref=` không được nhận thưởng referral.
- [ ] **Tương thích Client cũ:** Client `capBits=0` đăng nhập map `197`, mở BP/Quest, đi Tháp, chạy đủ `60s` → không nhận bất kỳ gói `cmd 120 sub 4–7` nào.
- [ ] **Scheduler:** Đặt lịch bật/tắt `FEATURE_UPGRADE_PLUS_10` sau `1 phút` → `event_config.properties`, `EventManager`, `web_event_state` và forum visibility đồng bộ tự động kèm cảnh báo Discord/Telegram.
