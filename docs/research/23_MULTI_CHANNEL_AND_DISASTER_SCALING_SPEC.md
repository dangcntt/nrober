# ĐẶC TẢ KIẾN TRÚC ĐA MÁY CHỦ (MULTI-SERVER), REDIS PUB/SUB BRIDGE & RUNBOOK GỘP SERVER (S2 → S1)

> **Trạng thái:** Blueprint Kiến trúc & Vận hành sẵn sàng triển khai (Wave 6 — Audit độc lập `res-cross-server-audit`).
> **Phạm vi tài liệu:** Tài liệu thiết kế duy nhất cho mở rộng ngang (`S1 + S2` + Shared Login/Web/Redis), Sự kiện & BXH Liên Server, và Runbook gộp máy chủ (`S2 → S1` sau 6 tháng). **Không chỉnh sửa mã nguồn trong vòng audit này.**
> **Liên kết liên quan:** [00_MASTER_FEATURE_ROADMAP_2026.md](00_MASTER_FEATURE_ROADMAP_2026.md) · [01_ENDGAME_CLAN_TOWER_PVP_SPEC.md](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [02_ECONOMY_REBIRTH_PET2_SPEC.md](02_ECONOMY_REBIRTH_PET2_SPEC.md) · [04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) · [11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md](11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md) · [14_QA_AUTOMATION_AND_VPS_DEVOPS_BLUEPRINT.md](14_QA_AUTOMATION_AND_VPS_DEVOPS_BLUEPRINT.md)

---

## Mục lục

1. [Kiểm toán Ghép nối Đơn-JVM Hiện tại (Single-JVM Coupling Audit)](#1-kiểm-toán-ghép-nối-đơn-jvm-hiện-tại-single-jvm-coupling-audit)
2. [Kiến trúc Multi-Server (`S1 + S2` + Shared Login / Web / Redis)](#2-kiến-trúc-multi-server-s1--s2--shared-login--web--redis)
3. [Sự kiện & Bảng xếp hạng Liên Server (Cross-Server Events & Leaderboards)](#3-sự-kiện--bảng-xếp-hạng-liên-server-cross-server-events--leaderboards)
4. [Runbook Gộp Server (`S2 → S1` sau 6 tháng)](#4-runbook-gộp-server-s2--s1-sau-6-tháng)
5. [Lộ trình Triển khai theo Giai đoạn & Ma trận Rủi ro](#5-lộ-trình-triển-khai-theo-giai-đoạn--ma-trận-rủi-ro)

---

## 1. Kiểm toán Ghép nối Đơn-JVM Hiện tại (Single-JVM Coupling Audit)

Hệ thống hiện tại chạy theo mô hình **Monolithic Single-JVM** (`docker-compose.yml:27-44` chỉ khai báo 1 container `nro-server` cổng `14445`, 1 `nro-db` MariaDB 10.6, 1 `nro-web` Apache/PHP). Mọi trạng thái người chơi, bản đồ, bang hội, đấu trường, boss, ký gửi và sự kiện đều nằm trực tiếp trong heap RAM qua các `static` singleton — hoàn toàn không có lớp cache/event bus phân tán.

### 1.1 Ma trận Singleton / Static Mutable State chặn scale ngang

| # | Thành phần & Vị trí (`file:line`) | State trong JVM / DB Coupling | Mức độ | Hệ quả khi chạy `S1 + S2` song song |
|---|---|---|---|---|
| 1 | **`Client`** (`src/server/Client.java:33-41`) | `players_id` (`HashMap<Long,Player>`), `players_userId` (`HashMap<Integer,Player>`), `players_name` (`HashMap<String,Player>`), `players` (`ArrayList<Player>`). Không thread-safe (`HashMap`/`ArrayList` trần). | **P0 — Blocker** | `beardev.login()` (`src/database/beardev.java:95-115`) chỉ tìm và kick phiên trùng trong `Client.gI()` cục bộ. 1 tài khoản có thể login đồng thời vào S1 & S2 → **dupe vật phẩm/vàng qua Web/Inbox**. |
| 2 | **`ServerManager`** (`src/server/ServerManager.java:70-80, 128, 280-301`) | `CLIENTS` (`ConcurrentHashMap` theo IP), `IP`, `PORT`, `NAME`, `LINK_WEB`, `EVENT_SEVER`, `isRunning`. `close()` gọi `Runtime.getRuntime().exec("cmd /c start restart_server.bat")` (`:296`). | **P0 — Blocker** | `CLIENTS` đếm giới hạn IP cục bộ; `restart_server.bat` gãy trong container Linux Docker; thiếu hook rút phiên/drain Redis trước khi tắt JVM. |
| 3 | **`LocalManager` & `DBConnecter`** (`src/data/LocalManager.java:18-37, 73`, `src/server/DBConnecter.java:12-14`) | Duy nhất **1 `HikariDataSource ds` tĩnh**, đọc cứng `"Config.properties"`. `DBConnecter.getConnectionServer()` chỉ bọc `LocalManager.getConnection()`. | **P0 — Blocker** | Không thể tách kết nối `account` (chung) với DB `player`/game (riêng từng server) hoặc đọc bảng global cross-server. |
| 4 | **`Zone` & `Manager.MAPS`** (`src/server/Manager.java:81`, `src/map/Zone.java:36-78`) | `Manager.MAPS` giữ toàn bộ `Map` → `Zone` (`players`, `bosses`, `pets`, `mobs`, `items`, `bots` bằng `ArrayList`), cờ trạng thái `finishBlackBallWar`, `finishMapMaBu`, `isCompeting`, `rankName1/2`. | **P1 — High** | Mỗi server tự giữ bản đồ độc lập (chấp nhận được cho gameplay thường), nhưng các mode **Liên Server (ĐHVT, World Boss Co-Op)** không thể chia sẻ `Zone` mà không có node trận đấu tách riêng + snapshot player. |
| 5 | **`BossManager` + 14 Sub-Managers** (`src/boss/Boss_Manager/BossManager.java:133-155`, `src/server/ServerManager.java:141-159`) | `BossManager.bosses` (`CopyOnWriteArrayList`), `public static byte ratioReward = 10` (`:134`). 15 thread update Boss độc lập trên từng JVM (`Broly`, `FinalBoss`, `Yardart`, `OtherBoss`, `Christmas`, `Halloween`, `HungVuong`, `LunarNewYear`, `TrungThu`, ...). `ServerManager.sendActiveBosses()` (`:324-370`) chỉ quét RAM cục bộ. | **P1 — High** | Không có World Boss Co-Op chung máu, không cảnh báo Boss liên server, không đồng bộ `cmd 120 sub 3` xuyên cụm. |
| 6 | **`ConsignShopManager`** (`src/shop_ky_gui/ConsignShopManager.java:18-46`, `src/server/Manager.java:740-762`) | `listItem` (`ArrayList<ConsignItem>`) nằm trong RAM. Hàm `save()` thực thi **`TRUNCATE shop_ky_gui`** rồi `INSERT` bằng `String.format` (`:36-41`, không parameterized, có rủi ro SQL injection và race condition). | **P0 — Blocker** | Nếu S1 và S2 cùng trỏ 1 DB: node lưu sau sẽ **`TRUNCATE` xóa sạch toàn bộ đồ ký gửi của node kia**! Bắt buộc tách `server_id` (hoặc DB riêng) và chuyển sang upsert/transaction chuẩn. |
| 7 | **`Clan` & `ClanService`** (`src/clan/Clan.java:30, 52-82, 496-503`, `src/server/Manager.java:103, 425-434`, `src/services/ClanService.java:986-1015`) | `Manager.CLANS` (`ArrayList<Clan>`). `public static int NEXT_ID = 0` (`Clan.java:30`) tính bằng `SELECT id ORDER BY id DESC LIMIT 1` lúc boot rồi `NEXT_ID++` trong RAM (`Manager.java:431`, `Clan.java:85`). Bảng `clan` (`sql/nro_dev_latest.sql:239-255`) **KHÔNG có `AUTO_INCREMENT`**. | **P0 — Blocker** | 2 JVM cùng tạo bang → **trùng `clan.id` (PK collision)** và ghi đè nhau. `ClanService.close()` chỉ cập nhật `Manager.CLANS` cục bộ. Ngoài ra phát hiện bug tại `Clan.java:498`: `updateThongTinLeader()` ghi nhầm vào cột `thanhTichBDKB` thay vì `thongTinLeader`! |
| 8 | **`EventManager`** (`src/event/EventManager.java:49-90`) | **28 biến `public static` toàn cục** (12 mùa vụ, 10 khung giờ, 6 feature rollout + `MAX_ACTIVE_MAIN_TASK`), đọc/ghi file cục bộ `"event_config.properties"`. | **P1 — High** | Admin bật sự kiện hoặc feature flag ở S1 qua `WebAdminServer` (`127.0.0.1:18080`) sẽ **không tự đồng bộ sang S2** (split-brain config). |
| 9 | **`SuperRankManager` & `SuperRank`** (`src/managers/SuperRankManager.java:16-33`, `src/matches/dai_hoi_vo_thuat/SuperRank.java:34`, `src/database/SuperRankDAO.java:25, 224-289`) | `waitList`, `list` cục bộ; `SuperRank.threadPool = Executors.newFixedThreadPool(1)` (`:34` — chỉ xử lý tuần tự 1 trận/thời điểm!). Bảng `super_rank` (`sql/nro_dev_latest.sql:1280-1293`) không có `server_id`. | **P1 — High** | Nghẽn cổ chai single-thread ở Super Rank; không phân biệt hạng S1/S2 nếu dùng chung DB; dữ liệu dump hiện có còn bị **trùng `rank=2`** (`player_id=4` và `player_id=6`). |
| 10 | **`WorldMartialArtsTournamentManager`** (`src/matches/giai_dau/WorldMartialArtsTournamentManager.java:23-56`) | `listReg`, `listWait`, `listChamp`, `listTournaments`, `chatText` đều giữ trong `ArrayList` nội bộ; `WorldMartialArtsTournament.init()` (`src/matches/dai_hoi_vo_thuat/WorldMartialArtsTournament.java:43`) spawn `new Thread(this).start()` không pool cho mỗi trận. | **P1 — High** | Không ghép được thí sinh S1 đấu S2; nguy cơ cạn thread khi lượng đăng ký tăng đột biến. |
| 11 | **`NgocRongNamecService`** (`src/services_dungeon/NgocRongNamecService.java:30, 57-65`) | Mảng tĩnh `mapNrNamec[7]`, `idpNrNamec[7]`, `pNrNamec[7]`, `timeNrNamec`, `tOpenNrNamec`. `Client.remove()` (`Client.java:93-98`) ghi trực tiếp vào mảng này khi mất kết nối. | **P2 — Medium** | Mỗi server có 1 bộ Ngọc Rồng Namek riêng (chấp nhận được), nhưng không được phép dùng chung state khi làm liên server. |
| 12 | **`ChatGlobalService` & `Service` Broadcast** (`src/services/ChatGlobalService.java:24-45`, `src/services/Service.java:491, 1223, 1263, 1387`) | `listChatting`, `waitingChat` cục bộ; `sendMessAllPlayer`, `sendThongBaoAllPlayer`, `sendFlagBag`, `changeFlag` chỉ gửi cho session thuộc JVM hiện tại. | **P1 — High** | Chat kênh thế giới, thông báo rơi đồ/đập đồ VIP và đổi cờ Bang không sang được server còn lại. |
| 13 | **`ServerNotify` & `Maintenance`** (`src/server/ServerNotify.java:28-30`, `src/server/Maintenance.java:14-41`) | `notifies` trong RAM; `Maintenance.isRunning` tĩnh. **Phát hiện bug:** `Maintenance.start(int min)` (`:35-41`) gán `this.time = min;` nhưng `run()` (`:62`) chỉ đếm `timeInSeconds` (vẫn = `0`), dẫn tới bảo trì **tắt ngay lập tức không đếm ngược**! | **P1 — High** | Lệnh bảo trì không broadcast liên server và bị bug bỏ qua đếm ngược khi gọi `start(min)`. |
| 14 | **`Manager.Top*` & `BossEndgameLogDAO`** (`src/server/Manager.java:111-120`, `src/server/ServerManager.java:173-220`, `src/database/BossEndgameLogDAO.java:17-46`) | 5 list `Topmaydam`, `Topsukien`, `Topsukien1`, `Topsukien2`, `Topwhis` query trực tiếp bảng `player` không filter `server_id`. `BossEndgameLogDAO` insert async nhưng thiếu cột `server_id`. | **P1 — High** | BXH local bị trộn nếu shared DB; thiếu định danh server nguồn khi truy vết Boss Liên Server / gộp server. |
| 15 | **`WebAdminServer` Live Bridge** (`src/server/webadmin/WebAdminServer.java:42-46`, `config.docker.php:30-31`) | HTTP Bridge cứng 1 URL (`http://server:18080`) và 1 secret tĩnh dùng chung `NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4` (nằm thẳng trong `Config.properties:33` và `Config.docker.properties:32`). | **P1 — High** | Web Admin chỉ đẩy lệnh live được vào 1 JVM; cần registry danh sách bridge theo `server_id` hoặc chuyển hẳn sang Redis Pub/Sub! |
| 16 | **`SessionManager` & `AntiDdosGuard`** (`src/network/SessionManager.java:12`, `src/network/AntiDdosGuard.java:40`) | `sessions` (`CopyOnWriteArrayList`) cục bộ; ban IP lưu file local `"ddos_config.properties"`. | **P2 — Medium** | Cần chia sẻ danh sách ban IP qua Redis Set (`nro:v1:ddos:banned_ips`) để 1 đợt tấn công bị chặn đồng thời cả S1 và S2. |

### 1.2 Phát hiện Ràng buộc Schema & Config chặn Multi-Server trực tiếp

Kiểm tra `sql/nro_dev_latest.sql` và `Config.properties`:
1. **`player.account_id` có `UNIQUE KEY` (`sql/nro_dev_latest.sql:1029`):** Chỉ cho phép **tối đa 1 row `player` cho mỗi `account_id`**. Nếu gộp chung 1 bảng `player` cho S1 & S2 mà không gỡ constraint này (đổi thành `UNIQUE KEY (account_id, server_id)`), người chơi **không thể tạo nhân vật ở cả S1 và S2 bằng cùng 1 tài khoản**.
2. **`player.name` không có `UNIQUE KEY` (`sql/nro_dev_latest.sql:963`):** Kiểu `varchar(20) COLLATE utf8mb4_general_ci`. Trong khi đó `super_rank.name` (`:1283`) lại là `text COLLATE utf8mb4_unicode_ci` → **mismatch collation** gây lỗi index/join khi so sánh tên nhân vật lúc gộp server.
3. **`clan.id` không `AUTO_INCREMENT` (`sql/nro_dev_latest.sql:240`):** `clan.NAME_2` chỉ dài **`varchar(4)`** (`:242`) → rất dễ tràn/đụng khi thêm tiền tố lúc gộp bang hội.
4. **Bug ghép chuỗi server trong `Manager.loadProperties()` (`src/server/Manager.java:1076-1086`):**
   - `Config.properties:9` khai báo: `server.sv1=Ngocrong:163.227.231.243:14445:0,0,0`
   - Code tại `Manager.java:1083` lại nối thêm `":0,"` → tạo ra chuỗi sai định dạng `...:0,0,0:0` rồi `DataGame.sendLinkIP()` (`src/data/DataGame.java:622`) lại nối thêm `",0,0"`!
5. **Hardcoded credential & IP drift:** `Config.properties:7` ghi `163.227.231.243` nhưng `ServerManager.java:76` mặc định `36.50.135.149` và `DataGame.java:156` mặc định `36.50.134.190`.

```mermaid
flowchart TD
    C["Unity / J2ME Client"] -->|"TCP 14445"| JVM["Single JVM: nro-server<br/>Client, Zone, BossManager, Clan,<br/>ConsignShop, EventManager, SuperRank"]
    WEB["nro-web (PHP 8)"] -->|"HTTP 18080 (1 node)"| JVM
    WEB -->|"PDO MySQL"| DB[("MariaDB 10.6: nro<br/>account + player + clan + shop_ky_gui")]
    JVM -->|"Single HikariCP (max=10)"| DB
    JVM -.->|"Local files"| F["Config.properties<br/>event_config.properties<br/>ddos_config.properties"]
```

---

## 2. Kiến trúc Multi-Server (`S1 + S2` + Shared Login / Web / Redis)

### 2.1 Sơ đồ Topology Mục tiêu (`S1 + S2 + Redis + Shared Auth/Web`)

```mermaid
flowchart LR
    CL["Unity / J2ME / PC Client"] -->|"1. HTTPS GET /mod/server_extra.php"| NGX["Nginx / Cloudflare"]
    NGX --> WEB["nro-web (PHP 8)<br/>Auth, Topup, Forum, LiveOps"]
    CL -->|"2. TCP 14445 (S1)"| S1["nro-s1 (JVM 17)<br/>server.id=1 · port=14445"]
    CL -->|"2. TCP 14446 (S2)"| S2["nro-s2 (JVM 17)<br/>server.id=2 · port=14446"]
    CL -.->|"3. TCP 14450 (Events Only)"| ARENA["nro-match (JVM 17)<br/>Cross-Server ĐHVT / WB Co-Op"]

    S1 <-->|"Pub/Sub + Hash + ZSET + Lua CAS"| REDIS[("Redis 7 (AOF)<br/>Event Bus & Session Registry")]
    S2 <--> REDIS
    ARENA <--> REDIS
    WEB <-->|"Predis / phpredis"| REDIS

    S1 -->|"Pool: auth"| DBAUTH[("MariaDB: nro_auth<br/>account, payments, wallet_ledger,<br/>bp_progress, vip_milestones")]
    S2 -->|"Pool: auth"| DBAUTH
    WEB --> DBAUTH

    S1 -->|"Pool: game"| DBS1[("MariaDB: nro_s1<br/>player, clan, shop_ky_gui,<br/>super_rank, tower, pvp")]
    S2 -->|"Pool: game"| DBS2[("MariaDB: nro_s2<br/>player, clan, shop_ky_gui,<br/>super_rank, tower, pvp")]
    ARENA -.->|"Read snapshot / Write reward"| DBGLOB[("MariaDB: nro_global<br/>templates, cross_rank,<br/>boss_endgame_logs, inbox")]
    S1 --> DBGLOB
    S2 --> DBGLOB
    WEB --> DBGLOB
```

### 2.2 So sánh Chiến lược Database: Partition `server_id` vs Tách DB Riêng

| Tiêu chí | Phương án A: Shared `account` + Single DB (thêm `server_id`) | Phương án B (**Khuyến nghị**): Shared `account` (`nro_auth`) + Per-Server DB (`nro_s1`, `nro_s2`) + `nro_global` |
|---|---|---|
| **Cô lập sự cố (Blast Radius)** | Thấp — 1 query nặng hoặc bug `TRUNCATE shop_ky_gui` ở S2 làm sập/mất dữ liệu cả S1. | **Rất cao** — S1 và S2 tách biệt schema; lỗi/khóa bảng/rollback ở S2 không ảnh hưởng S1. |
| **Mức độ sửa code Java hiện có** | Rất lớn — phải thêm `WHERE server_id = ?` vào **hàng trăm câu SQL** trong `beardev.java`, `PlayerDAO.java`, `Clan.java`, `SuperRankDAO.java`, `Manager.java`. Sót 1 chỗ là lộ/đè data chéo server. | **Rất nhỏ** — chỉ cần trỏ `DbPools.game()` tới `nro_s1` hoặc `nro_s2` qua `Config.properties`; giữ nguyên 95% SQL hiện tại của `player`, `clan`, `shop_ky_gui`, `super_rank`. |
| **Backup / Restore / Rollback** | Khó — phải export có điều kiện `WHERE server_id=2` cực chậm & dễ sót bảng con. | **Rất dễ** — `mysqldump nro_s2` độc lập trong vài giây, khôi phục riêng S2 không cần tắt S1. |
| **Ràng buộc `UNIQUE KEY`** | Phải gỡ & tạo lại `UNIQUE (account_id, server_id)` và `UNIQUE (name, server_id)` trên `player`, `clan`, `super_rank`, `tower_*`. | Giữ nguyên `UNIQUE (account_id)` trong mỗi DB `nro_s{N}`, dễ hiểu & tương thích `PlayerDAO`. |
| **Hiệu năng I/O & Lock** | Buffer pool & row-lock tranh chấp chung. | Phân tách bảng rõ ràng; dễ chuyển `nro_s2` sang VPS DB thứ 2 khi vượt 5.000 CCU. |
| **Chi phí Gộp server (`S2 → S1`)** | Dễ hơn 1 bước ở truy vấn nhưng vẫn phải remap `player_id`/`clan_id` và giải quyết trùng tên/kinh tế. | Chỉ cần script ETL copy từ `nro_s2` sang `nro_s1` (cùng cấu trúc bảng), giữ nguyên `nro_s2` làm bản lưu trữ chỉ-đọc sau merge! |
| **Phân loại bảng** | Chung toàn bộ 1 DB `nro`. | • **`nro_auth`:** `account`, `payments`, `napthe`, `bank_transfers`, `wallet_ledger`, `payment_webhook_events`, `chargeback_cases`, `vip_milestone_claims`, `bp_progress`, `bp_claim_ledger`, `posts`, `comments`, `settings`, `notify`, `phongchat`, `adminpanel`.<br>• **`nro_s{N}`:** `player`, `clan`, `shop_ky_gui`, `super_rank`, `history_transaction`, `tower_progress`, `tower_weekly_rank`, `pvp_season_stats`, `pvp_match_log`, `clan_territory`, `clan_war_log`, `clan_boss_state`, `clan_boss_contrib`, `player_codex_progress`, `player_ascension`, `pet_evolution`, `skh_pity_tracker`, `daily_checkin_log`, `daily_quest_progress`, `black_market_stock`, `black_market_purchases`, `newbie_7day_progress`, `mentor_relations`, `mentor_weekly_log`.<br>• **`nro_global`:** Tất cả bảng `*_template`, `part`, `head_avatar`, `flag_bag`, `radar`, `data_badges`, `intrinsic`, `shop`, `tab_shop`, `item_shop`, `item_shop_option`, `giftcode_campaigns`, `giftcode_redemptions`, `event_definitions`, `feature_flag_schedule`, `player_reward_inbox` (có thêm cột `server_id` cho thưởng khóa server hoặc `0` = nhận tại server đầu tiên claim!), `boss_endgame_logs` (thêm `server_id`), `global_leaderboard_snapshot`, `security_audit_logs`. |

> **Khuyến nghị dứt khoát:** Chọn **Phương án B** (`nro_auth` + `nro_s1` / `nro_s2` + `nro_global`) trên cùng 1 instance MariaDB 10.6 ở giai đoạn 1–3 để tối thiểu hóa sửa SQL lỗi, cô lập hoàn toàn `ConsignShopManager`/`Clan`/`SuperRank`, và sẵn sàng tách máy chủ DB vật lý khi tải lớn.

### 2.3 Tách Pool HikariCP (`LocalManager` → `DbPools`) & `Config.properties` Chuẩn Hóa

Thay vì 1 `HikariDataSource` duy nhất (`src/data/LocalManager.java:30-36`), refactor thành 3 pool dùng chung (giữ wrapper `LocalManager.getConnection()` trỏ về `DbPools.game()` để tương thích ngược, và `AuthDB` cho bảng `account`):

```properties
# === SERVER IDENTITY (Config.s1.properties / Config.s2.properties) ===
server.id=1
server.role=GAME            # GAME | MATCH
server.name=Trả Thù Tuổi Thơ S1
server.ip=163.227.231.243
server.port=14445
server.maxplayer=1000
server.maxperip=3
server.expserver=1
server.waitlogin=5
server.linkweb=https://trathutuoitho.online

# === MULTI-POOL DATABASE ===
db.auth.url=jdbc:mysql://db:3306/nro_auth?useUnicode=yes&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh
db.auth.user=nro_app
db.auth.pass=${DB_APP_PASS}
db.auth.min=2
db.auth.max=10

db.game.url=jdbc:mysql://db:3306/nro_s1?useUnicode=yes&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh
db.game.min=4
db.game.max=24

db.global.url=jdbc:mysql://db:3306/nro_global?useUnicode=yes&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh
db.global.min=2
db.global.max=12

# === REDIS EVENT BUS ===
redis.enable=true
redis.host=redis
redis.port=6379
redis.pass=${REDIS_PASSWORD}
redis.prefix=nro:v1
```

*Ghi chú pool size:* Với `S1 (24) + S2 (24) + Auth (20) + Global (24) + Web (~20) = ~112`, cần nâng `max_connections=300` trong MariaDB (`docker-compose.yml` command `--max-connections=300`). Đồng thời nâng driver JDBC từ `com.mysql.jdbc.Driver` cũ (`Config.properties:16`) lên `com.mysql.cj.jdbc.Driver` / `org.mariadb.jdbc.Driver` (đồng bộ Audit #11).

### 2.4 Redis Hash & Pub/Sub Event Bus

Mọi kênh Redis dùng prefix `nro:v1:` và envelope JSON thống nhất có **`event_id` (UUID để chống xử lý trùng)**, **`origin_server` (`int`)** và **`ts` (epoch ms)**:

| Kênh / Key Redis | Loại | TTL / Persist | Người phát → Người nhận | Payload / Chức năng chính |
|---|---|---|---|---|
| `nro:v1:ch:global_chat` | Pub/Sub | Không lưu (buffer 50 tin gần nhất tại `LIST nro:v1:chat:recent`) | `ChatGlobalService` → Tất cả `GAME` node (`origin_server != self`) | `{event_id, origin_server, player_id, name, head, body, leg, gender, vip, text, type:"CHAT|DROP|UPGRADE|VIP"}`. Tự lọc profanity & rate-limit 30s tại Redis (`SET NX EX 30`) trước khi publish. |
| `nro:v1:ch:boss_alert` | Pub/Sub | `HASH nro:v1:boss:active:{svId}` (TTL 300s) | `Boss` spawn/die → Tất cả `GAME` node + `nro-web` | `{event_id, origin_server, action:"SPAWN|KILL|WORLD_BOSS_PHASE", boss_id, boss_name, map_id, map_name, zone_id, killer_name, rare_drop}`. `ServerManager.sendActiveBosses()` (`cmd 120 sub 3`) đọc từ hash này để trả đủ boss liên cụm (vẫn ẩn `zoneId = -1` với non-admin!). |
| `nro:v1:ch:flag_sync` | Pub/Sub | `HASH nro:v1:config:events` (persist AOF) | `WebAdmin` / `nro-web` → Tất cả `GAME` node | Đồng bộ 2 nhóm cờ: (1) **Sự kiện & Feature Flags** của `EventManager` (thay thế ghi file local `event_config.properties`), (2) **Player Flag / Clan Flag** trong trận Liên Server (`{scope:"EVENT_FLAG|PLAYER_FLAG", key, value, version}`). Bắt buộc kiểm tra `version > localVersion` chống rollback do out-of-order. |
| `nro:v1:ch:kick_duplicate_login` | Pub/Sub | `HASH nro:v1:session:acct:{accountId}` (TTL 180s, gia hạn heartbeat 30s) | Node đăng nhập mới → Node đang giữ phiên cũ | **Chống dupe tài khoản xuyên server!** Chi tiết Lua CAS bên dưới. Payload: `{event_id, account_id, old_server, new_server, session_nonce, reason:"DUPLICATE_LOGIN|BAN|ADMIN_KICK"}`. |
| `nro:v1:ch:maintenance_broadcast` | Pub/Sub | `STRING nro:v1:maint:state` (TTL 3600s) | CLI / `nro-web` → Từng node (`target_server: 0=ALL, 1=S1, 2=S2`) | `{event_id, target_server, action:"START|CANCEL|FORCE", seconds, reason}`. Khắc phục bug `Maintenance.start(int min)` (`Maintenance.java:35-41`). Khi đếm về `0`, node tự gọi `saveClan()`, `saveConsign()`, `Client.close()`, **xóa khóa session Redis**, rồi exit sạch mã `0` (Docker `restart` lo phần còn lại). |
| `nro:v1:rank:{metric}:{scope}` | ZSET | AOF + Rebuild mỗi đêm từ DB | `GAME` nodes → `nro-web` / NPC BXH | `metric ∈ {power, pvp_elo, tower_floor, wb_dmg, boss_kills}`, `scope ∈ {s1, s2, global}`. Member format: `"{svId}:{playerId}"`, Score mã hóa tie-break (Mục 3.1). Kèm `HASH nro:v1:player:card:{svId}:{playerId}` (name, head, body, leg, gender, clan_name, TTL 3600s). |
| `nro:v1:servers:heartbeat` | HASH | Field mỗi server (kèm `updated_at`, TTL check 15s) | Mọi JVM mỗi 5s → `web/mod/server_extra.php` & Admin BI | Field `"1"` → `{"id":1,"name":"Trả Thù Tuổi Thơ S1","ip":"...","port":14445,"online":412,"max":1000,"status":"ONLINE","tps":58.4,"updated_at":...}`. |
| `nro:v1:ddos:banned_ips` | SET | Persist AOF + per-IP expire key | `AntiDdosGuard` → S1, S2 | Đồng bộ IP bị khóa toàn cụm. |

#### Luồng Atomic Chống Duplicate Login Xuyên Server (Lua CAS + Save-Ack Barrier)

Rủi ro lớn nhất của Multi-Server là người chơi đăng nhập S2 **trước khi** S1 kịp lưu `account`/`player` (`last_time_logout`, `vnd`, `bp_progress`, `player_reward_inbox`) → **nhân đôi tiền tệ / nhận 2 lần thư thưởng**. Bắt buộc dùng **2 pha có khóa xác nhận `SAVED`**:

```lua
-- KEYS[1] = nro:v1:session:acct:{accountId}
-- ARGV[1] = newServerId, ARGV[2] = newNonce, ARGV[3] = nowMs, ARGV[4] = ttlSec
local curServer = redis.call('HGET', KEYS[1], 'server_id')
local curState  = redis.call('HGET', KEYS[1], 'state')
local curNonce  = redis.call('HGET', KEYS[1], 'nonce')
if not curServer or curState == 'SAVED' then
    redis.call('HSET', KEYS[1],
        'server_id', ARGV[1], 'nonce', ARGV[2],
        'state', 'ACTIVE', 'ts', ARGV[3])
    redis.call('EXPIRE', KEYS[1], ARGV[4])
    return {'OK', curServer or '0', curNonce or ''}
end
-- Phiên cũ đang ACTIVE ở server khác → đánh dấu KICKING, chờ ack tối đa 5s
redis.call('HSET', KEYS[1], 'state', 'KICKING', 'pending_server', ARGV[1], 'pending_nonce', ARGV[2])
redis.call('EXPIRE', KEYS[1], 30)
return {'NEED_KICK', curServer, curNonce}
```

1. S2 gọi Lua CAS. Nếu nhận `['NEED_KICK', oldServer, oldNonce]`, S2 trả thông báo chờ (`Service.sendWaitToLogin(session, 5)`) và publish lên `nro:v1:ch:kick_duplicate_login`.
2. JVM `oldServer` nhận message → kiểm tra khớp `oldNonce` → gọi `Client.gI().kickSession(...)` → lưu `PlayerDAO.updatePlayer(player)` → **chỉ sau khi commit DB thành công**, `oldServer` cập nhật Redis `state='SAVED'` và publish `nro:v1:ch:kick_ack:{accountId}`.
3. Khi S2 thấy `state='SAVED'` (hoặc quá timeout 10s + xác minh `account.last_time_logout` trong `nro_auth`), S2 mới cấp session `ACTIVE` và nạp nhân vật.

### 2.5 Cấu trúc Java `RedisBridgeService` (Tham chiếu triển khai)

```java
package server.cluster;

// Dependency đề xuất: redis.clients:jedis:5.2.0 (Pooled JedisPool) + com.google.gson
public final class RedisBridgeService {
    private static final int SELF_ID = ServerClusterConfig.SERVER_ID;
    private static final String PREFIX = ServerClusterConfig.REDIS_PREFIX; // "nro:v1"

    public void publishGlobalChat(Player p, String text, String type) {
        JsonObject ev = baseEnvelope();
        ev.addProperty("player_id", p.id);
        ev.addProperty("name", p.name);
        ev.addProperty("text", text.length() > 100 ? text.substring(0, 100) : text);
        ev.addProperty("type", type);
        try (Jedis j = pool.getResource()) {
            j.publish(PREFIX + ":ch:global_chat", ev.toString());
        }
    }

    private void onMessage(String channel, String raw) {
        JsonObject ev = JsonParser.parseString(raw).getAsJsonObject();
        if (ev.get("origin_server").getAsInt() == SELF_ID) return; // chống echo lặp
        if (!dedupEventId(ev.get("event_id").getAsString(), 60)) return;
        switch (channel) {
            case "nro:v1:ch:global_chat" -> ChatGlobalService.gI().enqueueRemote(ev);
            case "nro:v1:ch:boss_alert"  -> BossAlertBridge.onRemoteAlert(ev);
            case "nro:v1:ch:flag_sync"   -> EventManager.gI().applyRemoteFlag(ev);
            case "nro:v1:ch:kick_duplicate_login" -> SessionRegistry.onRemoteKick(ev);
            case "nro:v1:ch:maintenance_broadcast" -> Maintenance.gI().applyRemoteCommand(ev);
        }
    }
}
```

### 2.6 Tích hợp Server-Selector chính xác với `web/mod/server_extra.php` & `ServerEndpointConfig`

Theo kiểm chứng mã nguồn & tài liệu Client (`docs/FE_CLIENT_UNITY_PLAN.md:27, 118-120`):
- **Phía Client Unity (`Mod/ServerEndpointConfig.cs:8-25`):** Gọi HTTP GET tới `https://trathutuoitho.online/mod/server_extra.php` để nạp danh sách server theo format của `ServerListScreen.smartPhoneVN`.
- **Phía Web hiện tại (`web/mod/server_extra.php:1-10`):** Đang **hardcode 1 server duy nhất**:
  ```php
  echo 'Trả Thù Tuổi Thơ:' . SERVER_PUBLIC_IP . ':' . SERVER_GAME_PORT . ':0:0:0,0,0';
  ```
- **Phía Web Config (`config.docker.php:20-23`):** Đã có sẵn mảng `SERVER_LIST`, cần nâng thành cấu trúc mảng gồm `id`, `name`, `ip`, `port`, `role`, `status_badge`, `is_new`.
- **Format chuỗi chuẩn `ServerListScreen.smartPhoneVN`:**
  `{TenSv1}:{IP1}:{Port1}:{Lang1},{TenSv2}:{IP2}:{Port2}:{Lang2},{TenSv3}:{IP3}:{Port3}:{Lang3},0,0`
  *(Trong đó `Lang = 0` là VN; phần đuôi `0,0` là phiên bản ngôn ngữ/link phụ — phải khớp parser C# trong `ServerListScreen` và Java `DataGame.sendLinkIP`).*

#### Bản vá đề xuất cho `web/mod/server_extra.php` (đọc trạng thái Live từ Redis, fallback tĩnh an toàn)

```php
<?php
define('APP_INIT', true);
require_once dirname(__DIR__) . '/config/config.php';

header('Content-Type: text/plain; charset=UTF-8');
header('X-Robots-Tag: noindex, nofollow');
header('Cache-Control: public, max-age=5'); // Cache 5s giảm tải khi mở server mới

$servers = defined('SERVER_ENDPOINTS') ? SERVER_ENDPOINTS : [
    ['id' => 1, 'name' => 'Vũ Trụ 1 (S1)', 'ip' => SERVER_PUBLIC_IP, 'port' => 14445, 'lang' => 0, 'visible' => true],
    ['id' => 2, 'name' => 'Vũ Trụ 2 (S2)', 'ip' => SERVER_PUBLIC_IP, 'port' => 14446, 'lang' => 0, 'visible' => false],
];

$heartbeats = [];
if (class_exists('Redis')) {
    try {
        $r = new Redis();
        $r->connect(getenv('REDIS_HOST') ?: 'redis', (int)(getenv('REDIS_PORT') ?: 6379), 0.3);
        if (getenv('REDIS_PASSWORD')) $r->auth(getenv('REDIS_PASSWORD'));
        $raw = $r->hGetAll('nro:v1:servers:heartbeat');
        foreach ($raw as $k => $v) {
            $d = json_decode($v, true);
            if (is_array($d)) $heartbeats[(int)$k] = $d;
        }
    } catch (Throwable $e) {
        // Fallback sang danh sách tĩnh nếu Redis tạm gián đoạn
    }
}

$nowMs = (int)(microtime(true) * 1000);
$entries = [];
foreach ($servers as $sv) {
    if (empty($sv['visible'])) continue;
    $hb = $heartbeats[(int)$sv['id']] ?? null;
    $label = $sv['name'];
    if ($hb !== null) {
        $stale = ($nowMs - (int)($hb['updated_at'] ?? 0)) > 15000;
        if ($stale || ($hb['status'] ?? '') === 'MAINTENANCE') {
            $label .= ' [Bảo trì]';
        } elseif ((int)($hb['online'] ?? 0) >= (int)($hb['max'] ?? 1000)) {
            $label .= ' [Đầy]';
        }
    }
    $entries[] = sprintf('%s:%s:%d:%d', $label, $sv['ip'], (int)$sv['port'], (int)$sv['lang']);
}

// Khớp format ServerListScreen.smartPhoneVN & ServerEndpointConfig.cs
echo implode(',', $entries) . ',0,0';
```

> **Lưu ý vá lỗi kèm theo ở `src/server/Manager.java:1076-1086`:** Sửa vòng lặp đọc `server.sv1..server.sv10` để **không tự nối thêm `":0,"`** khi chuỗi cấu hình đã có đủ 4 trường `Name:IP:Port:Lang` (tránh `DataGame.java:622` xuất ra `...:0,0,0:0,0,0`), đồng thời cập nhật `ServerEndpointConfig.cs` xử lý gracefully hậu tố `[Bảo trì]` / `[Đầy]` (hoặc lọc bỏ trước khi match tên server).

### 2.7 Bổ sung Dịch vụ vào `docker-compose.yml` (Khung tham chiếu)

```yaml
services:
  redis:
    image: redis:7-alpine
    container_name: nro-redis
    restart: unless-stopped
    command: ["redis-server", "--appendonly", "yes", "--requirepass", "${REDIS_PASSWORD}", "--maxmemory", "256mb", "--maxmemory-policy", "noeviction"]
    volumes:
      - nro_redis_data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "-a", "${REDIS_PASSWORD}", "ping"]
      interval: 10s
      timeout: 3s
      retries: 5

  server-s1:
    build: .
    container_name: nro-server-s1
    depends_on: { db: { condition: service_healthy }, redis: { condition: service_healthy } }
    ports: ["14445:14445"]
    volumes: ["./Config.s1.properties:/app/Config.properties:ro", "./data:/app/data"]

  server-s2:
    build: .
    container_name: nro-server-s2
    depends_on: { db: { condition: service_healthy }, redis: { condition: service_healthy } }
    ports: ["14446:14446"]
    volumes: ["./Config.s2.properties:/app/Config.properties:ro", "./data:/app/data"]
```

*(Lưu ý: dùng `maxmemory-policy noeviction` để Redis tuyệt đối không tự đẩy mất key `session:acct:*` hay `wb:*:hp` khi RAM cao!)*

---

## 3. Sự kiện & Bảng xếp hạng Liên Server (Cross-Server Events & Leaderboards)

### 3.1 Global Leaderboards (Top Power / PvP ELO / Endless Tower)

Sử dụng **Redis Sorted Set (`ZSET`)** làm tầng đọc siêu nhanh (< 1ms) cho cả NPC in-game và `web/api/rankings.php?scope=global&metric=power`:

| Bảng xếp hạng | Redis Key | Member Key | Công thức Score (chống hòa hạng) | Chu kỳ đồng bộ |
|---|---|---|---|---|
| **Global Sức Mạnh** | `nro:v1:rank:power:global` | `{sv}:{playerId}` | `power` (lưu `double`; lưu ý `double` giữ chính xác 53-bit ≈ `9e15`, nếu `power > 9e15` phải lưu `rank_bucket` hoặc tách tie-break ở `nro_global.global_leaderboard_snapshot`) | Batch mỗi 60s khi power đổi ≥ 1% |
| **Global PvP ELO** | `nro:v1:rank:pvp_elo:{seasonKey}:global` | `{sv}:{playerId}` | `elo + (1 - achieved_at_sec / 1e10)` (đạt sớm xếp trên) | Ngay khi trận Ranked kết thúc |
| **Global Tháp Vô Tận** | `nro:v1:rank:tower:{weekKey}:global` | `{sv}:{playerId}` | `floor * 1e6 + (86400 - clear_seconds)` | Ngay khi qua tầng mới |
| **Global Săn Boss Endgame** | `nro:v1:rank:boss_kills:{monthKey}:global` | `{sv}:{playerId}` | `kill_count + (1 - last_kill_ts / 1e13)` | Khi `BossEndgameLogDAO.logKill()` ghi thành công |

- **Snapshot DB lưu lịch sử (`nro_global.global_leaderboard_snapshot`):** Cuối tuần/cuối mùa chạy cron chụp Top 100 từng metric để trao danh hiệu (`data_badges`) và hiển thị sảnh vinh danh vĩnh viễn trên web.
- **Anti-spam:** Web PHP cache response JSON trong **30 giây**, bắt buộc `LIMIT <= 100`, tuyệt đối không chạy `UNION ALL` trực tiếp lên `nro_s1.player` + `nro_s2.player` mỗi lượt request.

### 3.2 Liên Server Đại Hội Võ Thuật (Cross-Server ĐHVT Qualifier)

Nâng cấp từ `WorldMartialArtsTournamentManager` (`src/matches/giai_dau/WorldMartialArtsTournamentManager.java`) và `SuperRankManager` (`src/managers/SuperRankManager.java`) theo mô hình **2 Pha + Match Node Cô Lập (Chống Dupe 100%)**:

```mermaid
stateDiagram-v2
    [*] --> LocalQualifier: T2–T6 (tại S1 & S2)
    LocalQualifier --> SnapshotFreeze: T7 19:00 (Top 32 mỗi SV)
    SnapshotFreeze --> BracketDraw: T7 19:30 (Redis Lua shuffle)
    BracketDraw --> RoundOf64: CN 19:00 (Match Node :14450)
    RoundOf64 --> QuarterSemiFinal: CN 19:30–20:15
    QuarterSemiFinal --> GrandFinal: CN 20:30 (BO3)
    GrandFinal --> RewardDispatch: CN 21:00 (Inbox idempotent)
    RewardDispatch --> [*]
```

1. **Vòng loại tại server gốc (S1 / S2):** Dùng `WorldMartialArtsTournament` & `SuperRank` hiện tại để chọn **Top 32 mỗi server** (nếu > 2 server thì chọn Top `64 / N`).
2. **Chốt Snapshot (`player_snapshot_json`):** Đúng `19:00` thứ Bảy, mỗi server export thông số chiến đấu (`nPoint`, `skills`, `items_body` đã khóa thay đổi, `intrinsic`, `pet`, `badges`, `head/body/leg`, `clan_name`) vào bảng `nro_global.cross_dhvt_roster` kèm `HMAC-SHA256` signature.
3. **Thi đấu trên `nro-match` (`port 14450`, `server.role=MATCH`):**
   - Thí sinh bấm nút *"Vào Đấu Trường Liên Server"* tại NPC Đại Hội Võ Thuật → Client nhận packet chuyển tạm sang `14450` mang **One-Time Join Token (Redis TTL 30s)** do server gốc cấp.
   - **Quy tắc an toàn tuyệt đối (Read-Only Inventory):** Trên `nro-match`, **CẤM** mở túi đồ, giao dịch, ký gửi, vứt đồ, cộng/trừ vàng-ngọc-vật phẩm, gọi `PlayerDAO.updatePlayer()`. Mọi trận đấu dùng `ScheduledExecutorService` cố định (VD: `8` worker thread) — **khắc phục lỗi `SuperRank` chỉ có 1 thread và `WMAT` đẻ `new Thread` vô tội vạ**.
   - **Xử lý mất kết nối / hòa:** Rớt mạng > 20s xử thua; hết 180s so `totalDamageTaken` (như `WorldMartialArtsTournament.java:118`), vẫn bằng thì so tỷ lệ `% HP còn lại`, cuối cùng so `power` thấp hơn thắng (chống lợi thế pay-to-win tuyệt đối).
4. **Phát thưởng an toàn:** `nro-match` không cộng đồ trực tiếp — chỉ ghi `INSERT IGNORE INTO nro_global.player_reward_inbox` với `ref_key = "XDHVT:{season}:{sv}:{playerId}:RANK{rank}"`, sau đó bắn `boss_alert`/thông báo chúc mừng toàn cụm.

### 3.3 Cross-Server World Boss Co-Op HP Aggregator

Cho phép người chơi cả S1 lẫn S2 cùng đánh 1 Siêu Boss (ví dụ **Dark King Fu Liên Vũ Trụ / Vegito Ultra Ego** — đồng bộ đặc tả `01_ENDGAME_CLAN_TOWER_PVP_SPEC.md` & `17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md`) dù đứng ở hai JVM khác nhau:

- **Kiến trúc Aggregator (không gọi Redis từng hit đánh!):**
  1. Mỗi JVM giữ một bộ đệm cục bộ **`AtomicLong pendingLocalDamage`** và **`ConcurrentHashMap<Long, Long> pendingPlayerDamage`**.
  2. Cứ mỗi **200ms** (tối đa 5 RPS/server → cực nhẹ cho Redis), mỗi JVM gom sát thương vừa gây ra và gọi **1 Lua script atomic** duy nhất lên Redis:
     ```lua
     -- KEYS[1] = nro:v1:wb:{bossInstId}:hp
     -- KEYS[2] = nro:v1:wb:{bossInstId}:state   ("ALIVE" | "DEAD")
     -- KEYS[3] = nro:v1:wb:{bossInstId}:dmg     (ZSET "{sv}:{playerId}")
     -- ARGV[1] = totalBatchDmg, ARGV[2] = serverId, ARGV[3] = jsonPlayerDmgMap
     if redis.call('GET', KEYS[2]) ~= 'ALIVE' then
         return {'ALREADY_DEAD', 0}
     end
     local remain = redis.call('DECRBY', KEYS[1], tonumber(ARGV[1]))
     local entries = cjson.decode(ARGV[3])
     for pid, dmg in pairs(entries) do
         redis.call('ZINCRBY', KEYS[3], tonumber(dmg), ARGV[2] .. ':' .. pid)
     end
     if remain <= 0 then
         redis.call('SET', KEYS[1], 0)
         redis.call('SET', KEYS[2], 'DEAD')
         return {'KILLED_BY_THIS_BATCH', 0}
     end
     return {'ALIVE', remain}
     ```
  3. **Chống Double-Kill & Double-Reward:** Duy nhất **1 node** nhận `'KILLED_BY_THIS_BATCH'` → chịu trách nhiệm broadcast `WORLD_BOSS_DEAD`, ghi `nro_global.boss_endgame_logs`, đọc Top damage `ZREVRANGE`, và phát thưởng **Top 1 / Top 10 / Tham gia (≥ 0.5% MaxHP)** vào `player_reward_inbox` bằng `ref_key = "XWB:{bossInstId}:{sv}:{playerId}"` (`UNIQUE KEY uq_inbox_ref`).
  4. **Chống Hack Damage:** Mỗi server phải validate damage cap theo chỉ số thật của nhân vật trước khi cộng vào `pendingLocalDamage`; bất kỳ player nào gây sát thương đơn tick vượt trần bất thường sẽ bị drop batch + ghi `security_audit_logs`.
  5. **Đồng bộ thanh HP trực quan:** Server nhận `remain` từ Lua response và đẩy packet cập nhật thanh HP Boss (`Zone` hoặc thông báo mốc `75% / 50% / 25% / 10%` toàn cụm qua `ch:boss_alert`).

---

## 4. Runbook Gộp Server (`S2 → S1` sau 6 tháng)

### 4.1 Nguyên tắc An toàn & Cửa sổ Bảo trì

- **Thời điểm đề xuất:** Sau 6 tháng vận hành hoặc khi CCU giờ cao điểm S2 giảm dưới 30% S1 trong 21 ngày liên tiếp.
- **Thông báo trước:** Tối thiểu **7 ngày** trên web/Zalo/Discord + popup in-game (`maintenance_broadcast`).
- **Ngừng trước 24 giờ:** Đóng tạo bang hội mới, đóng nạp riêng khuyến mãi S2, **tự động hủy toàn bộ tin treo `shop_ky_gui` trên S1 & S2 và hoàn trả 100% vật phẩm/tiền về `player_reward_inbox`** (tránh xung đột định giá khi gộp chợ ký gửi).
- **Cửa sổ bảo trì mục tiêu:** `45 – 90 phút` (Rollback RTO `< 15 phút`).
- **Bắt buộc Dry-Run:** Chạy toàn bộ script trên bản clone `nro_merge_dryrun` trước ngày gộp thật tối thiểu **48 giờ** và hoàn thành Checklist Mục 4.6.

```mermaid
flowchart LR
    T0["T-24h: Đóng tạo bang &<br/>hủy shop_ky_gui về Inbox"] --> T1["T+0m: Bảo trì S1+S2<br/>Drain Redis + Flush Clan/Player"]
    T1 --> T2["T+10m: Backup kép<br/>nro_s1, nro_s2, nro_auth, nro_global"]
    T2 --> T3["T+20m: Chạy ETL Merge<br/>Map ID → Tên → Kinh tế → FK"]
    T3 --> T4["T+45m: Dry-Run Verify SQL<br/>(12+ assert = PASS)"]
    T4 -->|"PASS"| T5["T+55m: Reconcile Redis<br/>& Sửa server_extra.php"]
    T4 -->|"FAIL"| RB["ROLLBACK &lt;15m<br/>Restore S1/S2"]
    T5 --> T6["T+65m: Smoke Test 5 acc<br/>Mở S1 (merged) + Tắt S2"]
```

### 4.2 Xử lý Xung đột Tài khoản (`account_id`), Tên Nhân vật & Tên Bang hội

#### A. Xử lý 1 `account_id` có nhân vật ở CẢ S1 lẫn S2 (Ràng buộc `UNIQUE KEY account_id`)
Vì `player.account_id` đang có `UNIQUE KEY` (`sql/nro_dev_latest.sql:1029`), khi 1 người chơi sở hữu cả nhân vật `P1` (S1) lẫn `P2` (S2) dưới cùng 1 tài khoản `A`:
- **Giai đoạn chuẩn bị trước merge (14 ngày):** Cho phép người chơi chọn trước *"Nhân vật chính"* (`keep_slot`) qua Web Portal; nếu không chọn, tự động giữ nhân vật có **`power` cao hơn** (tie-break: `tongnap` → `last_login` mới hơn).
- **Nhân vật còn lại (phụ):** **Không xóa!** Di chuyển vào bảng `nro_s1.player_merge_vault` kèm toàn bộ `items_bag`/`items_box`/`data_inventory` để: (1) nhân vật phụ tự động gộp bù vàng/ngọc không bị trần theo Mục 4.3, hoặc (2) người chơi dùng **chức năng "Tách sang tài khoản trống khác" trên Web** trong 30 ngày (tự động đổi `account_id` mới miễn phí).

#### B. Xử lý Va chạm Tên Nhân vật (`player.name` — giới hạn `varchar(20)`)
- **Ưu tiên:** Giữ nguyên tên gốc cho **S1** (server mở trước).
- **Nếu tên S2 trùng S1 (so sánh không phân biệt hoa/thường `LOWER(TRIM(name))`):**
  - Đổi thành tiền tố `[S2]` và cắt an toàn để **không vượt 20 ký tự**:
    `CONCAT('[S2]', LEFT(p2.name, 16))`
  - Nếu sau khi cắt 16 ký tự vẫn trùng nhau (ví dụ 2 người tên giống hệt 16 ký tự đầu): gắn hậu tố ngắn theo `new_player_id` base36 → `CONCAT('[S2]', LEFT(p2.name, 11), '_', RIGHT(CONV(new_id,10,36), 4))` (đảm bảo `<= 20` ký tự!).
  - **Đền bù trải nghiệm:** Tặng **1x Thẻ Đổi Tên miễn phí** (gửi qua `player_reward_inbox` với `ref_key = 'MERGE_S2_S1:RENAME:{new_player_id}'`, kèm cờ miễn phí 1 lần trong `player_rename_credits` — tuyệt đối không phụ thuộc người chơi có đủ slot túi hay không!).
  - **Đồng bộ bắt buộc các nơi lưu `name` phi chuẩn hóa:** `clan.members` (JSON), `clan.thongTinLeader`, `super_rank.name`, `boss_endgame_logs.player_name`.

#### C. Khử trùng Tên Bang hội (`clan.NAME`, `clan.NAME_2` `varchar(4)`)
- **Ưu tiên giữ tên gốc:** Bang nào có **`power_point` cao hơn** giữ nguyên tên (hòa thì `LEVEL` cao hơn → `create_time` sớm hơn).
- **Bang thua cuộc:**
  - `NAME` → `CONCAT('[S2]', LEFT(NAME, 250))` (hoặc `[S1]` nếu S1 thua).
  - `NAME_2` (`varchar(4)` tại `sql/nro_dev_latest.sql:242`) → sinh mã ngắn duy nhất `CONCAT('S', RIGHT(CONV(new_clan_id, 10, 36), 3))` (đúng 4 ký tự, 0 va chạm!).
  - Tặng **1x Thẻ Đổi Tên Bang miễn phí** cho Bang chủ (`role = 0`).
  - **Offset `clan.id`:** `new_clan_id = old_clan_id + @CLAN_OFFSET` (trong đó `@CLAN_OFFSET = (SELECT COALESCE(MAX(id), 0) FROM nro_s1.clan) + 1000`). Sau khi merge xong cập nhật lại `Clan.NEXT_ID` (và khuyến nghị bổ sung `AUTO_INCREMENT` cho `clan.id`!).

### 4.3 Chuẩn hóa Kinh tế khi Gộp (`S2b` Calibrated Ratios)

Đối chiếu chính thức với mục tiêu **`S2b Calibrated`** trong [02_ECONOMY_REBIRTH_PET2_SPEC.md](02_ECONOMY_REBIRTH_PET2_SPEC.md#L71-L77) (**`1.41× Gold / 1.87× TV (item 457) / 1.34× Gem / 1.54× Liq37M`** trong chu kỳ 90 ngày; tổng cung 90 ngày S1 ≈ **`0.805T`**):

1. **Nguyên tắc công bằng:** **KHÔNG nhân hệ số làm mất tài sản người nạp S2** trừ trường hợp S2 từng chạy sự kiện X2/X3 quá tay. Thay vào đó, chuẩn hóa bằng **chỉ số thanh khoản thực tế (`median` & `p90`) đo 7 ngày trước merge**:

| Tài nguyên | Đo trước merge | Quy tắc chuẩn hóa `S2 → S1` | Xử lý trần & chống lạm phát |
|---|---|---|---|
| **Vàng thô (`data_inventory[0]`)** | `R_gold = S1_p90 / S2_p90` | Nếu `0.85 <= R_gold <= 1.25`: giữ **1:1**. Nếu S2 bị lạm phát (`S2_p90 > 1.25 × S1_p90`): nhân `S1_p90 / S2_p90` (hoặc thu hồi phần dư do exploit trước đó). Nếu S2 còn mới hơn S1 (`S2_p90 < 0.85 × S1_p90`): **bù quà Catch-up qua Inbox** (mảnh nâng cấp, vé tháp, KHÔNG bơm thẳng vàng vượt trần `S2b` `1.41×`). | Clamp cứng trong `long` `<= 2.000.000.000` (tránh tràn `int` nếu client cũ đọc `int`); phần vượt chuyển thành Thỏi vàng `457` (37M/thỏi — đồng bộ quy tắc `ConsignShop`/Shop, khóa giao dịch `opt 30` nếu vượt ngưỡng nghi vấn). |
| **Thỏi vàng (`item 457`)** | `R_tv = S1_p90_tv / S2_p90_tv` | Giữ **1:1** cho TV đã mua/nạp hợp lệ (`source=TOPUP`). Nếu chênh lệch tỷ lệ `S2b` quá `1.87×`, áp **bảng tỷ giá quy đổi có báo trước 7 ngày** cho phần TV cày chay phát sinh từ sự kiện độc quyền S2. | Audit riêng top 50 tài khoản tích trữ `457` trước khi merge. |
| **Ngọc xanh (`gem`, `[1]`) & Hồng ngọc (`ruby`, `[2]`)** | `R_gem`, `R_ruby` | Giữ **1:1** (là tiền tệ thực gắn liền nạp tiền, giữ uy tín tuyệt đối; không hạ thấp trừ trường hợp đã xác minh exploit). | Cộng gộp vào nhân vật chính nếu cùng `account_id`, ghi log `wallet_ledger` (`reason='MERGE_S2_S1'`). |
| **Tài khoản `account.vnd` / `tongnap` / `vip` / `luotquay`** | Nằm chung `nro_auth` | **Không nhân đôi, không cần cộng lại** (đã là Single Source of Truth toàn cụm!). | Khóa giao dịch nạp trong 60p bảo trì để tránh webhook lọt giữa chừng. |
| **Chợ Ký Gửi (`shop_ky_gui`)** | Đang treo bán | **Tự động hủy 100% lúc `T-24h`**, hoàn vật phẩm về `player_reward_inbox`. | Tuyệt đối không merge trực tiếp row `shop_ky_gui`. |
| **Mốc `player_ascension` / `pet_evolution`** | Chuẩn `S2b` (`5B/12B/25B/45B/75B`, `40/100/200 TV`) | Giữ **1:1** bậc Chuyển sinh & Tiến hóa Đệ tử; nếu S2 từng giảm chi phí so với S1, bù đúng **chênh lệch TV/vàng** cho S1 hoặc khóa cân bằng trước đó. | Đảm bảo sau merge tổng cung thanh khoản `Liq37M` cụm S1 không vượt **`1.65×` mốc S2b** (an toàn sát mục tiêu `1.54×`). |

### 4.4 Ánh xạ `player_id` & Khóa ngoại An toàn (Safe Foreign Key Remapping)

Định nghĩa Offset an toàn:
- `@PLAYER_OFFSET = (SELECT COALESCE(MAX(id), 0) FROM nro_s1.player) + 10000`
- `@CLAN_OFFSET   = (SELECT COALESCE(MAX(id), 0) FROM nro_s1.clan) + 1000`

| Bảng đích | Khóa / Cột tham chiếu | Quy tắc Remap `S2 → S1` | Xử lý Xung đột / Edge Case |
|---|---|---|---|
| **`player`** | `id`, `account_id`, `clan_id`, `name`, `friends`, `enemies` | `new_id = old_id + @PLAYER_OFFSET`; `clan_id` remap qua `merge_id_map_clan` (giữ `-1` nếu không bang). | **Bắt buộc remap cả JSON mảng `friends` & `enemies`** có chứa `player_id` cũ! Nếu trùng `account_id` → đẩy nhân vật phụ sang `player_merge_vault`. |
| **`clan`** | `id`, `members` (JSON), `thongTinLeader` | `new_clan_id = old_clan_id + @CLAN_OFFSET`. | Parse & thay `"id"` và `"name"` trong từng phần tử chuỗi JSON của `clan.members` (lưu ý: `Clan.java:328` lưu **mảng JSON string hóa 2 lớp** `["{\"id\":...}"]`!). |
| **`bp_progress`** *(trong `nro_auth` hoặc gộp)* | `PRIMARY KEY (season_id, account_id)`, cột `player_id` | Nếu khác `account_id`: cập nhật `player_id` qua map. Nếu **cùng `account_id`**: `xp = GREATEST(s1.xp, s2.xp)`, `level = GREATEST(s1.level, s2.level)`, `is_vip = GREATEST(s1.is_vip, s2.is_vip)`, `player_id = s1.player_id`. | Tuyệt đối không dùng `INSERT` trần vì sẽ đụng `PK (season_id, account_id)`! |
| **`super_rank`** | `player_id`, `name`, `rank`, `history` | Remap `player_id` & `name`. **Không giữ trực tiếp số `rank` S2** (vì chắc chắn trùng `rank 1..N` với S1!). | Xếp xen kẽ (`interleave`) hoặc gắn S2 sau S1 theo `win_rate` + `dame`/`hp`, rồi **đánh lại `rank` liên tục `1..M`** bằng `ROW_NUMBER()` (dọn luôn bug trùng `rank=2` hiện có trong DB!). |
| **`pvp_season_stats`** | `PRIMARY KEY (season_key, player_id)` | Remap `player_id`; khuyến nghị **chốt merge vào đầu tháng mới** (đúng ngày reset `season_key = YYYY-MM`). Nếu giữa mùa: chuẩn hóa soft-reset `elo = 1000 + ROUND((elo - 1000) * 0.75)`. | Remap cả `player1_id`, `player2_id`, `winner_id` trong `pvp_match_log`. |
| **`boss_endgame_logs`** | `player_id`, `player_name` | Remap `player_id` & `player_name` (đồng thời gắn `origin_server_id = 2` nếu đã thêm cột). | Bảng append-only — kiểm tra `COUNT(*)` sau merge = `COUNT(S1) + COUNT(S2)`. |
| **`player_reward_inbox`** | `player_id`, `account_id`, `ref_key` (`UNIQUE`) | Remap `player_id` (với row `status='PENDING'` thuộc S2). Prefix `ref_key = CONCAT('S2:', ref_key)` để **chống đụng `uq_inbox_ref`** với thư S1! | Chỉ giữ nguyên `ref_key` cho các nguồn global (`BATTLE_PASS`, `VIP`) đã claim 1 lần theo `account_id`. |
| **Các bảng vệ tinh khác** | `player_id` / `clan_id` | Remap qua `merge_id_map_player` / `merge_id_map_clan`: `tower_progress`, `tower_weekly_rank`, `bp_claim_ledger`, `bp_xp_log`, `daily_checkin_log`, `daily_quest_progress`, `wheel_spin_log`, `referral_log`, `skh_pity_tracker`, `clan_territory`, `clan_war_log`, `clan_boss_state`, `clan_boss_contrib`, `player_codex_progress`, `player_ascension`, `pet_evolution`, `newbie_7day_progress`, `mentor_relations` (cả `mentor_id` & `mentee_id`), `mentor_weekly_log`, `black_market_purchases`, `history_transaction`. | Với `clan_territory`: **reset bản đồ lãnh địa sang trạng thái tranh chấp mới** sau merge (tặng thưởng bù cho các bang giữ thành S1 & S2 trước giờ gộp!). |

### 4.5 Khung SQL ETL Mẫu (Chạy trên `nro_merge_dryrun` / MariaDB 10.6)

```sql
-- =============================================================================
-- MERGE RUNBOOK: nro_s2 -> nro_s1 (CHẠY DRY-RUN TRÊN BẢN CLONE TRƯỚC!)
-- Yêu cầu: S1 & S2 đã dừng, shop_ky_gui đã hoàn về player_reward_inbox
-- =============================================================================
SET @MERGE_TAG = 'S2';
SET @PLAYER_OFFSET = (SELECT COALESCE(MAX(id), 0) FROM nro_s1.player) + 10000;
SET @CLAN_OFFSET   = (SELECT COALESCE(MAX(id), 0) FROM nro_s1.clan) + 1000;

-- 1. Tạo bảng ánh xạ ID & đánh dấu va chạm
DROP TABLE IF EXISTS nro_s1.merge_id_map_player;
CREATE TABLE nro_s1.merge_id_map_player (
  old_id INT NOT NULL PRIMARY KEY,
  new_id INT NOT NULL UNIQUE,
  account_id INT NOT NULL,
  old_name VARCHAR(20) NOT NULL,
  new_name VARCHAR(20) NOT NULL,
  name_collided TINYINT(1) NOT NULL DEFAULT 0,
  acct_collided TINYINT(1) NOT NULL DEFAULT 0,
  moved_to_vault TINYINT(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO nro_s1.merge_id_map_player (old_id, new_id, account_id, old_name, new_name, name_collided, acct_collided)
SELECT
  p2.id,
  p2.id + @PLAYER_OFFSET,
  p2.account_id,
  p2.name,
  CASE
    WHEN EXISTS (SELECT 1 FROM nro_s1.player p1 WHERE LOWER(TRIM(p1.name)) = LOWER(TRIM(p2.name)))
      THEN CONCAT('[S2]', LEFT(p2.name, 16))
    ELSE p2.name
  END AS new_name,
  EXISTS (SELECT 1 FROM nro_s1.player p1 WHERE LOWER(TRIM(p1.name)) = LOWER(TRIM(p2.name))) AS name_collided,
  EXISTS (SELECT 1 FROM nro_s1.player p1 WHERE p1.account_id = p2.account_id) AS acct_collided
FROM nro_s2.player p2;

-- Xử lý va chạm cấp 2 (sau khi cắt 16 ký tự vẫn trùng nhau nội bộ S2 hoặc trùng S1)
UPDATE nro_s1.merge_id_map_player m
JOIN (
  SELECT old_id, ROW_NUMBER() OVER (PARTITION BY LOWER(new_name) ORDER BY old_id) AS rn
  FROM nro_s1.merge_id_map_player
) dup ON dup.old_id = m.old_id AND dup.rn > 1
SET m.new_name = CONCAT('[S2]', LEFT(m.old_name, 11), '_', RIGHT(CONV(m.new_id, 10, 36), 4)),
    m.name_collided = 1;

-- Đánh dấu nhân vật cùng account_id (chuyển tạm vào player_merge_vault nếu không được chọn giữ)
UPDATE nro_s1.merge_id_map_player SET moved_to_vault = acct_collided;

-- 2. Ánh xạ Clan ID & Khử trùng tên (ưu tiên power_point cao hơn)
DROP TABLE IF EXISTS nro_s1.merge_id_map_clan;
CREATE TABLE nro_s1.merge_id_map_clan (
  old_id INT NOT NULL PRIMARY KEY,
  new_id INT NOT NULL UNIQUE,
  old_name VARCHAR(255) NOT NULL,
  new_name VARCHAR(255) NOT NULL,
  new_name2 VARCHAR(4) NOT NULL,
  name_collided TINYINT(1) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

INSERT INTO nro_s1.merge_id_map_clan (old_id, new_id, old_name, new_name, new_name2, name_collided)
SELECT
  c2.id,
  c2.id + @CLAN_OFFSET,
  c2.NAME,
  CASE
    WHEN EXISTS (SELECT 1 FROM nro_s1.clan c1 WHERE LOWER(TRIM(c1.NAME)) = LOWER(TRIM(c2.NAME)) AND c1.power_point >= c2.power_point)
      THEN CONCAT('[S2]', LEFT(c2.NAME, 250))
    ELSE c2.NAME
  END,
  CASE
    WHEN EXISTS (SELECT 1 FROM nro_s1.clan c1 WHERE LOWER(TRIM(c1.NAME_2)) = LOWER(TRIM(c2.NAME_2)))
      THEN CONCAT('S', LPAD(RIGHT(CONV(c2.id + @CLAN_OFFSET, 10, 36), 3), 3, '0'))
    ELSE c2.NAME_2
  END,
  EXISTS (SELECT 1 FROM nro_s1.clan c1 WHERE LOWER(TRIM(c1.NAME)) = LOWER(TRIM(c2.NAME)))
FROM nro_s2.clan c2;

-- 3. Merge bảng player (không trùng account_id -> player; trùng -> player_merge_vault)
--    Lưu ý: liệt kê đầy đủ cột tường minh trong script vận hành thật, chạy trong TRANSACTION!
--    UPDATE nro_s1.player p JOIN nro_s1.merge_id_map_clan mc ...
--    Tạm chú thích: JSON clan.members & friends/enemies PHẢI remap qua tool Python/Java
--    (vì Clan.java:328 mã hóa JSON 2 lớp trong TEXT).

-- 4. Merge super_rank & tái đánh số rank liên tục 1..M (tránh trùng rank)
INSERT INTO nro_s1.super_rank (player_id, name, rank, last_pk_time, last_reward_time, ticket, win, lose, history, info)
SELECT mp.new_id, mp.new_name, sr.rank + 1000000, sr.last_pk_time, sr.last_reward_time,
       sr.ticket, sr.win, sr.lose, sr.history, sr.info
FROM nro_s2.super_rank sr
JOIN nro_s1.merge_id_map_player mp ON mp.old_id = sr.player_id AND mp.moved_to_vault = 0;

UPDATE nro_s1.super_rank sr
JOIN (
  SELECT id, ROW_NUMBER() OVER (ORDER BY rank ASC, win DESC, id ASC) AS new_rank
  FROM nro_s1.super_rank
) r ON r.id = sr.id
SET sr.rank = r.new_rank;

-- 5. Merge bp_progress (an toàn với PK (season_id, account_id))
--    Nếu dùng riêng ở từng DB trước đây; nếu đã đặt ở nro_auth thì chỉ cập nhật player_id!
INSERT INTO nro_auth.bp_progress (season_id, account_id, player_id, xp, level, is_vip, vip_unlocked_at, vip_unlock_source)
SELECT bp2.season_id, bp2.account_id, mp.new_id, bp2.xp, bp2.level, bp2.is_vip, bp2.vip_unlocked_at, bp2.vip_unlock_source
FROM nro_s2.bp_progress bp2
JOIN nro_s1.merge_id_map_player mp ON mp.old_id = bp2.player_id
ON DUPLICATE KEY UPDATE
  xp     = GREATEST(nro_auth.bp_progress.xp, VALUES(xp)),
  level  = GREATEST(nro_auth.bp_progress.level, VALUES(level)),
  is_vip = GREATEST(nro_auth.bp_progress.is_vip, VALUES(is_vip));

-- 6. Merge pvp_season_stats (soft-reset ELO nếu gộp giữa mùa)
INSERT INTO nro_s1.pvp_season_stats
  (season_key, player_id, elo, peak_elo, wins, losses, streak, matches_today, last_match_date, last_ranked_at, claimed_weekly_key, claimed_season)
SELECT
  ps2.season_key, mp.new_id,
  1000 + ROUND((ps2.elo - 1000) * 0.75),
  ps2.peak_elo, ps2.wins, ps2.losses, 0, ps2.matches_today, ps2.last_match_date,
  ps2.last_ranked_at, ps2.claimed_weekly_key, ps2.claimed_season
FROM nro_s2.pvp_season_stats ps2
JOIN nro_s1.merge_id_map_player mp ON mp.old_id = ps2.player_id AND mp.moved_to_vault = 0;

-- 7. Merge boss_endgame_logs (append-only, giữ lịch sử)
INSERT INTO nro_global.boss_endgame_logs (player_id, player_name, boss_id, boss_name, map_id, rare_drop, killed_at)
SELECT mp.new_id, mp.new_name, b2.boss_id, b2.boss_name, b2.map_id, b2.rare_drop, b2.killed_at
FROM nro_s2.boss_endgame_logs b2
JOIN nro_s1.merge_id_map_player mp ON mp.old_id = b2.player_id;

-- 8. Merge player_reward_inbox (chống đụng ref_key bằng tiền tố S2:)
INSERT INTO nro_global.player_reward_inbox
  (account_id, player_id, source, ref_key, title, item_id, qty, options_json,
   reward_gold, reward_gem, reward_ruby, reward_spin, status, created_at, expires_at)
SELECT
  i2.account_id, mp.new_id, i2.source, CONCAT('S2:', i2.ref_key), i2.title,
  i2.item_id, i2.qty, i2.options_json, i2.reward_gold, i2.reward_gem,
  i2.reward_ruby, i2.reward_spin, i2.status, i2.created_at, i2.expires_at
FROM nro_s2.player_reward_inbox i2
JOIN nro_s1.merge_id_map_player mp ON mp.old_id = i2.player_id
WHERE i2.status = 'PENDING';

-- 9. Tặng Thẻ Đổi Tên miễn phí (qua Inbox idempotent) cho nhân vật S2 bị đổi tên
INSERT IGNORE INTO nro_global.player_reward_inbox
  (account_id, player_id, source, ref_key, title, item_id, qty, status)
SELECT
  mp.account_id, mp.new_id, 'ADMIN',
  CONCAT('MERGE_S2_S1:RENAME:', mp.new_id),
  'Thẻ đổi tên miễn phí (Hỗ trợ gộp server S2 -> S1)',
  /* TODO: thay ID thẻ đổi tên đã xác minh trong item_template */, 1, 'PENDING'
FROM nro_s1.merge_id_map_player mp
WHERE mp.name_collided = 1 AND mp.moved_to_vault = 0;
```

> **Cảnh báo:** Cần kiểm tra chính xác `item_id` của **Thẻ đổi tên** và **Thẻ đổi tên bang** trong `item_template` trước khi bỏ comment ở bước 9; với `clan.members` (chuỗi JSON lồng 2 lớp) bắt buộc viết script Java/Python parse bằng JSON parser thật thay vì `REPLACE()` SQL thuần.

### 4.6 Dry-Run Verification SQL Checklist (12 Assert Bắt buộc = PASS)

Chạy toàn bộ truy vấn sau trên `nro_merge_dryrun`; **1 assert sai = DỪNG MERGE**:

```sql
-- [01] Không có trùng account_id trong player đích (kỳ vọng = 0)
SELECT COUNT(*) AS dup_acct FROM (SELECT account_id FROM nro_s1.player GROUP BY account_id HAVING COUNT(*) > 1) t;

-- [02] Không có trùng tên nhân vật (case-insensitive, kỳ vọng = 0)
SELECT COUNT(*) AS dup_name FROM (SELECT LOWER(TRIM(name)) FROM nro_s1.player GROUP BY LOWER(TRIM(name)) HAVING COUNT(*) > 1) t;

-- [03] Không có tên vượt giới hạn varchar(20) (kỳ vọng = 0)
SELECT COUNT(*) AS name_too_long FROM nro_s1.player WHERE CHAR_LENGTH(name) > 20;

-- [04] Không có trùng tên clan hoặc trùng NAME_2 (kỳ vọng = 0)
SELECT COUNT(*) AS dup_clan FROM (SELECT LOWER(TRIM(NAME)) FROM nro_s1.clan GROUP BY LOWER(TRIM(NAME)) HAVING COUNT(*) > 1) t;
SELECT COUNT(*) AS dup_clan2 FROM (SELECT LOWER(TRIM(NAME_2)) FROM nro_s1.clan GROUP BY LOWER(TRIM(NAME_2)) HAVING COUNT(*) > 1) t;

-- [05] Không có player mồ côi clan_id (kỳ vọng = 0)
SELECT COUNT(*) AS orphan_clan FROM nro_s1.player p WHERE p.clan_id >= 0 AND NOT EXISTS (SELECT 1 FROM nro_s1.clan c WHERE c.id = p.clan_id);

-- [06] Không có super_rank trùng rank hoặc mồ côi player_id (kỳ vọng = 0)
SELECT COUNT(*) AS dup_rank FROM (SELECT rank FROM nro_s1.super_rank GROUP BY rank HAVING COUNT(*) > 1) t;
SELECT COUNT(*) AS orphan_sr FROM nro_s1.super_rank s WHERE NOT EXISTS (SELECT 1 FROM nro_s1.player p WHERE p.id = s.player_id);

-- [07] Rank super_rank liên tục 1..COUNT(*) (kỳ vọng: min=1, max=cnt)
SELECT MIN(rank) AS min_r, MAX(rank) AS max_r, COUNT(*) AS cnt FROM nro_s1.super_rank;

-- [08] JSON clan.members hợp lệ 100% (kỳ vọng = 0)
SELECT COUNT(*) AS bad_clan_json FROM nro_s1.clan WHERE JSON_VALID(members) = 0;

-- [09] Bảo toàn số lượng nhân vật: S1_pre + S2_total == S1_post + vault
SELECT (SELECT COUNT(*) FROM nro_s1_bak.player) + (SELECT COUNT(*) FROM nro_s2.player) AS expected_total,
       (SELECT COUNT(*) FROM nro_s1.player) + (SELECT COUNT(*) FROM nro_s1.player_merge_vault) AS actual_total;

-- [10] Bảo toàn tổng PENDING inbox (Gold / Gem / Ruby)
SELECT SUM(reward_gold) AS g, SUM(reward_gem) AS gem, SUM(reward_ruby) AS ruby
FROM nro_global.player_reward_inbox WHERE status = 'PENDING';

-- [11] Không còn shop_ky_gui treo trước merge (kỳ vọng = 0)
SELECT (SELECT COUNT(*) FROM nro_s1.shop_ky_gui) + (SELECT COUNT(*) FROM nro_s2.shop_ky_gui) AS left_consign;

-- [12] Bảo toàn AUTO_INCREMENT > MAX(id)
SELECT TABLE_NAME, AUTO_INCREMENT FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'nro_s1' AND TABLE_NAME IN ('player', 'super_rank');
```

### 4.7 Quy trình Rollback (RTO < 15 phút) & Smoke Test sau Merge

**Kích hoạt Rollback ngay lập tức nếu:** bất kỳ assert nào ở Mục 4.6 FAIL, tỷ lệ lỗi đăng nhập > 1% trong 10 phút đầu mở server, phát hiện dupe tiền tệ/mất đồ của tài khoản test, hoặc mất > 15 phút xử lý quá cửa sổ bảo trì.

1. **Dừng container game & web:** `docker compose stop server-s1 server-s2 web`.
2. **Đổi tên DB lỗi để giữ bằng chứng điều tra (KHÔNG `DROP` ngay!):**
   - `RENAME TABLE ...` hoặc đổi config trỏ ngược sang bản dump pre-merge `nro_s1_bak`, `nro_s2_bak`, `nro_auth_bak`, `nro_global_bak` (tốc độ khôi phục < 5 phút từ snapshot volume/dump SSD).
3. **Flush Redis trạng thái merge:** `redis-cli -a $REDIS_PASSWORD DEL nro:v1:servers:heartbeat nro:v1:rank:*` và xóa session lock treo `nro:v1:session:acct:*`.
4. **Khôi phục `server_extra.php`** về cấu hình S1 + S2 cũ.
5. **Bật lại `server-s1`, `server-s2`, `web`** và xác minh 2 tài khoản mẫu S1 & S2 login đúng dữ liệu trước bảo trì.

**Smoke Test bắt buộc sau khi Merge thành công (mở nội bộ IP Admin 10 phút trước khi mở công khai):**
- [ ] Acc gốc S1 đăng nhập thấy đúng trang bị, vàng, ngọc, bang hội, `super_rank`.
- [ ] Acc S2 bị đổi tên hiển thị đúng `[S2]Name`, nhận được thư **Thẻ Đổi Tên** trong `player_reward_inbox`.
- [ ] Acc có nhân vật ở cả S1 & S2 đăng nhập thấy nhân vật chính nguyên vẹn + web hiển thị nhân vật phụ trong `player_merge_vault`.
- [ ] 1 Bang S2 đổi tên tạo được chat bang, mở được Doanh Trại / BDKB, `Clan.NEXT_ID` > `MAX(clan.id)`.
- [ ] `web/mod/server_extra.php` chỉ trả duy nhất `S1 (Đã gộp S2)` online, không trỏ vào S2 đã tắt.
- [ ] BXH Web (`bang-xep-hang.php`) và Boss (`cmd 120 sub 3`) hiển thị chính xác.

---

## 5. Lộ trình Triển khai theo Giai đoạn & Ma trận Rủi ro

| Giai đoạn | Phạm vi công việc chính | Phụ thuộc / Điều kiện mở | Ước lượng Effort |
|---|---|---|---|
| **Phase 0 — Pre-Scale Hardening** | Vá `Maintenance.start(int min)`, `Clan.updateThongTinLeader()`, `ConsignShopManager.save()` (bỏ `TRUNCATE` + parameterized SQL), `Manager.java:1076-1086` (lỗi nối `:0,`), thêm `AUTO_INCREMENT` cho `clan.id`, chuẩn hóa collation `super_rank.name`, dọn trùng `rank=2`. | Không cần Redis; áp dụng trực tiếp ngay trên S1 hiện tại. | `S` (1–2 ngày) |
| **Phase 1 — Multi-Server S2 Ready** | Tách `DbPools` (3 HikariCP pools: `auth`, `game`, `global`), dựng `redis:7-alpine`, triển khai `RedisBridgeService` (`global_chat`, `boss_alert`, `flag_sync`, `kick_duplicate_login` Lua CAS, `maintenance_broadcast`), nâng cấp `web/mod/server_extra.php` đọc Redis heartbeat, cập nhật `docker-compose.yml` cho `server-s2`. | Phase 0 PASS + load test login/logout chéo S1↔S2 không dupe. | `L` (7–10 ngày) |
| **Phase 2 — Cross-Server Gameplay** | Global `ZSET` Leaderboards + API web, `nro-match` (`:14450`) Read-Only cho Liên Server ĐHVT (BO3 Final), Cross-Server World Boss Co-Op HP Aggregator (`DECRBY` Lua batch 200ms). | Phase 1 ổn định ≥ 14 ngày trên Production. | `XL` (10–14 ngày) |
| **Phase 3 — Merge Runbook (`S2 → S1`)** | Viết script Python/Java parse JSON 2 lớp của `clan.members` & `friends`/`enemies`, chạy Dry-Run trên clone, kiểm 12 SQL assert + rollback test, thực thi bảo trì merge. | Vận hành S2 ~6 tháng hoặc khi kích hoạt ngưỡng CCU. | `M` (3–5 ngày chuẩn bị + 90p thực thi) |

### Ma trận Rủi ro Trọng yếu

| Rủi ro | Khả năng | Tác động | Biện pháp giảm thiểu bắt buộc |
|---|---|---|---|
| **Dupe vàng/vật phẩm do chuyển server S1 ↔ S2 tức thời** | Cao nếu thiếu lock | Cực lớn | Lua CAS `session:acct:*` + Save-Ack barrier (chờ `oldServer` commit DB & set `SAVED` mới cho login). |
| **Sập/xóa sạch đồ ký gửi khi 2 server dùng chung `shop_ky_gui`** | Rất cao | Cực lớn | Tách DB `nro_s1`/`nro_s2` + bỏ `TRUNCATE` trong `ConsignShopManager.save()` + hủy chợ về Inbox 24h trước merge. |
| **Trùng `clan.id` / lỗi JSON 2 lớp `clan.members` lúc merge** | Cao | Lớn | Thêm `AUTO_INCREMENT` ở Phase 0; offset ID rõ ràng; bắt buộc JSON parser thực (không `REPLACE` SQL) + assert `JSON_VALID = 1`. |
| **Phá hủy kinh tế khi gộp server lệch tuổi** | Trung bình | Lớn | Áp dụng đo `p90` 7 ngày theo mốc `S2b Calibrated`, khóa hoàn chợ, bù catch-up bằng nguyên liệu thay vì bơm vàng trực tiếp. |
| **Redis SPOF làm treo toàn cụm** | Thấp | Cao | Bật `AOF everysec` + `noeviction`; circuit breaker fallback cho `global_chat`/`boss_alert`/`server_extra.php`; riêng `kick_duplicate_login` **fail-closed** (tạm từ chối login chéo khi Redis mất kết nối để tuyệt đối không dupe!). |
| **Secret Live Bridge / Redis lộ trong repo** | Cao (đã có secret tĩnh tại `Config.properties:33`) | Cao | Chuyển toàn bộ mật khẩu DB, `REDIS_PASSWORD`, `JAVA_BRIDGE_SECRET` sang `.env` ngoài git khi triển khai Phase 1. |
