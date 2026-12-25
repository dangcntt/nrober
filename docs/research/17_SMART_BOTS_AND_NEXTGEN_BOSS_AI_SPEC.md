# 17 — Đặc Tả Smart Bots ("Thế Giới Sống" & Party-Fill) và Kiến Trúc Boss AI Thế Hệ Mới (Zero-Rebuild)

> **Trạng thái:** Wave 4 — Bản thiết kế kiến trúc sẵn sàng triển khai (chưa sửa code sản phẩm)
> **Cơ sở kiểm chứng:** Audit trực tiếp 100% file trong `src/Bot/` (7 file), `src/boss/Boss.java`, `src/boss/BossID.java`, `src/boss/BossesData.java`, `src/boss/cay_vu_tru/DarkKingFu.java`, 4 boss `src/boss/expansion/*.java`, `src/services_func/Trade.java`, `src/services_func/TransactionService.java`, `src/shop_ky_gui/ConsignShopService.java`, `src/database/BossEndgameLogDAO.java`, `src/services/ClanService.java`, `src/map/Zone.java`, `src/mob/Mob.java`, `src/event/EventManager.java`, `web/includes/rankings.php` · Đồng bộ chặt chẽ với [01_ENDGAME_CLAN_TOWER_PVP_SPEC.md](file:///d:/Game/SRCGAME/docs/research/01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) và [03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md](file:///d:/Game/SRCGAME/docs/research/03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md).
> **Nguyên tắc vàng:** **0 PNG mới · 0 build lại Client** (chạy ngay trên Unity `e4b0f75c3` & J2ME `6a6a2bf6b`) · **Cờ live `FEATURE_SMART_BOTS = false` mặc định** · **Cách ly tuyệt đối `isBot = true`** · **100% Boss HP/bar `<= 2,050,000,000` (`int`-safe)** · **Thưởng an toàn kinh tế `S2b`**.

---

## Mục Lục
1. [Bức Tranh Tổng Thể & Kiểm Tra Xung Đột `BossID` / `BossType` / Cờ Live](#1-bức-tranh-tổng-thể--kiểm-tra-xung-đột-bossid--bosstype--cờ-live)
2. [Audit Toàn Diện `src/Bot/` & Các Điểm Rò Rỉ Kinh Tế / BXH](#2-audit-toàn-diện-srcbot--các-điểm-rò-rỉ-kinh-tế--bxh)
3. [Thiết Kế Hệ Thống Smart Bots (`FEATURE_SMART_BOTS`, Default `false`)](#3-thiết-kế-hệ-thống-smart-bots-feature_smart_bots-default-false)
4. [Audit 5 Boss Endgame Hiện Hữu & Rút Kinh Nghiệm Thiết Kế](#4-audit-5-boss-endgame-hiện-hữu--rút-kinh-nghiệm-thiết-kế)
5. [Framework Cơ Chế Boss AI Thế Hệ Mới (Zero-Rebuild)](#5-framework-cơ-chế-boss-ai-thế-hệ-mới-zero-rebuild)
6. [10 Boss Tháp Vô Tận (`-970..-979`, Tầng F10–F100)](#6-10-boss-tháp-vô-tận--970-979-tầng-f10f100)
7. [7 Boss Bang Hội Hàng Tuần (`-980..-986`, Multi-Bar `AtomicLong`)](#7-7-boss-bang-hội-hàng-tuần--980-986-multi-bar-atomiclong)
8. [Kiến Trúc Lớp Java, Cấu Hình `event_config.properties` & Lộ Trình Rollout](#8-kiến-trúc-lớp-java-cấu-hình-event_configproperties--lộ-trình-rollout)

---

## 1. Bức Tranh Tổng Thể & Kiểm Tra Xung Đột `BossID` / `BossType` / Cờ Live

### 1.1 Đối chiếu `src/boss/BossID.java` (226 dòng, đã kiểm toán)
- **Xung đột lịch sử sẵn có trong `BossID.java` — TUYỆT ĐỐI KHÔNG sao chép hay tái sử dụng:**
  | ID trùng | Hằng số thứ nhất | Hằng số thứ hai | Rủi ro |
  |---:|---|---|---|
  | `-77` | `SOI_HEC_QUYN1` (`:69`) | `SOI_HEC_QUYN` (`:125`) | Nhầm lẫn mini-boss và ĐHVT 23 |
  | `-78` | `O_DO1` (`:70`) | `O_DO` (`:126`) | Nhầm lẫn mini-boss và ĐHVT 23 |
  | `-79` | `Virut` (`:71`) | `XINBATO` (`:127`) | Trùng ID đăng ký boss |
  | `-613` | `DEATH_BEAM_5` (`:159`) | `HAKAI` (`:161`) | Trùng ID boss sự kiện 21H |

- **Dải ID cấp phát độc quyền (SẠCH 100%, không chạm `-960..-963` của Sprint 4B):**
  | Nhóm | Dải `BossID` | `BossType` (`src/consts/BossType.java`) | Ghi chú |
  |---|---|---|---|
  | **10 Boss Tháp Vô Tận (F10–F100)** | **`-970` .. `-979`** | `TOWER_ENDLESS` | Spawn trong instance riêng `EndlessTowerInstance` (map `173`) |
  | **7 Boss Bang Hội hàng tuần (Stage 1–7)** | **`-980` .. `-986`** | `GUILD_BOSS` | Spawn trong instance riêng từng bang (`GuildBossService`) |
  | **Boss Hộ Vệ Lãnh Địa Bang Chiến** | **`-987`** | `CLAN_WAR_GUARDIAN` | Dự phòng theo Spec 01 §1 (maps `186–188`) |

- **Cờ cấu hình `EventManager` (`src/event/EventManager.java`):**
  - `FEATURE_SMART_BOTS = false` *(mặc định TẮT khi merge — chỉ bật sau khi vá hết lỗi §2.2 và §2.3)*
  - `FEATURE_BOT_PARTY_FILL = false` *(tách riêng cờ bù tổ đội Tháp/Phó bản)*
  - `FEATURE_BOSS_AI_V2 = false` *(tắt/bật toàn cục cơ chế Boss AI thế hệ mới; khi `false` fallback về đánh thường an toàn)*
  - Đồng bộ với 4 cờ Spec 01: `FEATURE_ENDLESS_TOWER`, `FEATURE_GUILD_BOSS`, `FEATURE_CLAN_WAR`, `FEATURE_SEASONAL_PVP`.

### 1.2 Ghi chú `Bot` ID Namespace (Chống đụng `player.id` thật)
Hiện `Bot.java:46` gán `this.id = new Random().nextInt(2000000000);` — **có thể trùng trực tiếp ID nhân vật thật trong MySQL**. Thiết kế mới **bắt buộc** dùng dải ID âm tách biệt riêng cho Bot (không trùng `BossID` `-1..-1_000_000`):
```java
// Dải ID an toàn cho Smart Bot: [-1_900_000_000 .. -1_800_000_001] (100 triệu slot, luôn < 0)
private static final AtomicInteger NEXT_BOT_ID = new AtomicInteger(-1_800_000_001);
```
> **Lưu ý kiểm chứng giao thức:** Client Unity & J2ME truyền `player.id` dạng `int` (`writeInt`). Việc dùng số âm `< -1_800_000_000` tránh hoàn toàn xung đột với `player.id` dương của MySQL, `BossID` âm nhỏ (`-4..-386998`), và `mob.id` (`byte` dương). Cần rà soát đảm bảo không có nơi nào kiểm tra `if (pl.id > 0)` khi gửi gói move/appear cho bot.

---

## 2. Audit Toàn Diện `src/Bot/` & Các Điểm Rò Rỉ Kinh Tế / BXH

### 2.1 Bảng Kiểm Toán Chi Tiết Từng File Trong `src/Bot/` (7/7 file)

| File | Mức độ | Dòng lỗi | Mô tả bug / nợ kỹ thuật thực tế |
|---|---|---|---|
| **`Bot.java`** | **CRITICAL** | `:46` | `this.id = new Random().nextInt(2000000000)` trùng dải ID người chơi thật; khởi tạo `new Random()` mỗi lần gọi. |
| **`Bot.java`** | **HIGH** | `:56, :64, :66` | **3 nhánh `if/else if` giống hệt nhau** (`power < 100000000`) → dòng `:64–74` hoàn toàn **unreachable dead code**. |
| **`Bot.java`** | **HIGH** | `:86` | `this.mo1.lastTimeChanM = ...` không null-check `this.mo1` và `this.zone`. |
| **`Bot.java`** | **HIGH** | `:99, :113` | `Util.nextInt(0, map.zones.size() - 1)` ném lỗi nếu `zones` rỗng; `BotManager.gI().bot.remove(this)` sửa `ArrayList` **không thread-safe**. |
| **`Bot.java`** | **HIGH** | `:162–171` | `update()` thiếu null-check `this.mo1`, `this.shop`, `this.boss`; không có nhánh `case 3` dự phòng. |
| **`Bot.java`** | **CRITICAL** | `:237` | `useSkill()` spawn **`new Thread(...)` không giới hạn** mỗi lần dùng `BIEN_KHI` / `QUA_CAU_KENH_KHI` / `MAKANKOSAPPO` → bùng nổ thread! |
| **`Bot.java`** | **MEDIUM** | `:209–220` | `increasePoint()` cộng thẳng `hpMax += point` & gọi `Service.gI().point(this)` (nội bộ gọi `Send_Info_NV` phát packet broadcast cho cả map mỗi `150ms`!). |
| **`Bot.java`** | **BRANDING** | `:268–270` | **Hardcode quảng cáo server cũ:** `"\|1\|Chào mừng đến với vutrunrobear"`, `"\|2\|Server phát triển bởi beardev"`, `"\|3\|Chúc anh em chơi game vui vẻ tại vutrunrobear"`. |
| **`BotAttackplayer.java`** | **CRITICAL** | `:147–175` | Tấn công người chơi thật **bất kể `typePk` / safe zone**, bắn thẳng packet `-60` bằng **mọi skill** (gồm `TRI_THUONG`, `TU_SAT`, `SOCOLA`, `KHIEN_NANG_LUONG`)! |
| **`BotAttackplayer.java`** | **HIGH** | `:68, :94` | Gọi `PlayerService.playerMove` trong **constructor** khi `zone == null`; `findTarget()` gọi `this.zone.map.mapId` không null-check `this.zone` → **NPE tức thì**. |
| **`BotAttackplayer.java`** | **HIGH** | `:195–199` | `getMapCanJoin(refPlayer, mapId, mapId)` truyền nhầm `mapId` làm `zoneId`; gọi `newZone.addBot(this)` (list riêng `Zone.bots`) lệch pha với `Zone.players`. |
| **`BotAttackplayer.java`** | **LOW** | `:20–21, :31, :218` | Trùng import `List`/`Random`; field rác `Object bot` & che khuất `player`; hàm `phanSatThuong()` dead code, log sai class `SkillService.class`. |
| **`BotGiaoDich.java`** | **CRITICAL** | `:85–87` | `Math.round((double) sl / this.slot)` **lỗi làm tròn gian lận** (ví dụ `slot=2`, đưa `1` vẫn ra `Math.round(0.5)=1`); gọi `ItemService.createNewItem` **in vật phẩm vô hạn từ hư không**! |
| **`BotGiaoDich.java`** | **HIGH** | `:46–47, :53–60` | Cấp phát 2 `Item` mới mỗi `5–10s` chỉ để đọc `template.name`; **spam `ChatGlobalService.chat1`** (kênh thế giới!) mỗi `100–200s`. |
| **`BotGiaoDich.java`** | **HIGH** | `:64` | 2 người chơi mời giao dịch cùng lúc sẽ ghi đè `this.trade`, làm **treo giao dịch** của người thứ nhất. |
| **`BotGiaoDich.java`** | **MEDIUM** | `:94` | Hardcode map `84` (Siêu Thị), thiếu null-check `this.bot.zone`. |
| **`BotManager.java`** | **HIGH** | `:11` | `public List<Bot> bot = new ArrayList<>()` — **không thread-safe** khi `Input` thread thêm bot và `BotManager` loop/xóa bot đồng thời. |
| **`BotManager.java`** | **HIGH** | `:20–22` | `reload()` là **stub rỗng** (không đọc config, không scale down, không despawn khi tắt cờ). |
| **`BotManager.java`** | **MEDIUM** | `:26–44` | Vòng lặp `150ms` chạy vô điều kiện suốt vòng đời server kể cả khi không có bot. |
| **`BotPemQuai.java`** | **CRITICAL** | `:178` | **`new Timer().schedule(...)` tạo OS Thread mới mỗi 500ms** khi nhặt đồ, KHÔNG BAO GIỜ gọi `timer.cancel()` → **rò rỉ thread dẫn tới OOM/crash server!** |
| **`BotPemQuai.java`** | **CRITICAL** | `:147–176` | **Cướp đồ rơi của người chơi thật** trong bán kính `500px` nhờ bùa `tdThuHut` 30 ngày (`NewBot.java:104`). |
| **`BotPemQuai.java`** | **HIGH** | `:40–53` | **Spam chat mỗi `3s` (`chatInterval = 3000`)** trên mỗi bot (50 bot = ~16 bóng chat/giây!). |
| **`BotPemQuai.java`** | **HIGH** | `:123, :130` | `SkillService.useSkillAttack(bot, bot, mAttack)` — truyền **chính bot làm `plTarget`!** |
| **`BotPemQuai.java`** | **HIGH** | `:72, :104` | Thiếu null-check `this.bot.zone`; `sendPlayerPrepareSkill(bot, 300000)` khóa animation 5 phút. |
| **`BotPemQuai.java`** | **BRANDING** | `:3, :33–37` | Import rác `com.mysql.jdbc.Messages`; **hardcode quảng cáo `"vutrunrobear"` & `"beardev"`**. |
| **`BotSanBoss.java`** | **CRITICAL** | `:34–63` | Chỉ chặn Doanh Trại/BlackBall/BDKB/MaBu (lặp `isMapMaBu` 2 lần!), **không chặn** Tháp (`167,169–173`), Bang Chiến (`186–188`), Guild Boss, Siêu Hạng (`113`), Map Expansion (`193–200`). Kết hợp `Boss.java:638` → **nếu Bot last-hit Boss, `reward()` bị bỏ qua nên NGƯỜI CHƠI MẤT TRẮNG PHẦN THƯỞNG!** |
| **`BotSanBoss.java`** | **HIGH** | `:43, :71–74` | Không check `getBosses().isEmpty()` hay `skills.size() >= 2` → `IllegalArgumentException` / `IndexOutOfBoundsException`. |
| **`BotSanBoss.java`** | **HIGH** | `:88` | `lastTimeSkill1 = now - nextInt(150000)` **trừ ngược về quá khứ** → spam chiêu đặc biệt liên tục thay vì chờ hồi chiêu! |
| **`NewBot.java`** | **CRITICAL** | `:17–19` | **Cấp phát sẵn `50,000` chuỗi `"beardev1".."beardev50000"`** ngay lúc khởi tạo (tốn RAM + lộ rõ tên bot giả). |
| **`NewBot.java`** | **HIGH** | `:51–58` | Đệ quy vô hạn **`StackOverflowError`** nếu `MAXPART == 0` hoặc thiếu cải trang cho `gender` tương ứng. |
| **`NewBot.java`** | **HIGH** | `:94–97, :104–114` | **Chỉ số lỗi:** `hpMax = 10_000` nhưng `hp = 600_000` (`hp > hpMax`), `mpMax = 2_000_000_000`; gắn `tdThuHut` **30 ngày**; tạo **500 ô hành trang rỗng/bot** (50 bot = 25,000 `Item`); gọi `b.joinMap()` **TRƯỚC** khi khởi tạo `itemsBag` và `shopBotCopy.bot`. |

> **Chuỗi thương hiệu cũ cần gỡ sạch khi refactor `src/Bot/`:**
> - `src/Bot/Bot.java:268–270` (`"vutrunrobear"`, `"beardev"`)
> - `src/Bot/BotPemQuai.java:34–36` (`"vutrunrobear"`, `"beardev"`)
> - `src/Bot/NewBot.java:18` (`"beardev" + i`)
> *(Ghi chú: các dòng `@author By beardev` ở header comment trong `src/` là credit nguồn cũ không hiển thị ra người chơi; ưu tiên xóa sạch toàn bộ chuỗi runtime hiển thị ra game).*

### 2.2 Kiểm Toán Rò Rỉ Kinh Tế, Zone, Boss & BXH (`isBot` Guards)

| Hệ thống / File | Trạng thái `isBot` hiện tại | Mức độ rủi ro | Vá bắt buộc trước khi bật `FEATURE_SMART_BOTS` |
|---|---|---|---|
| **`src/services_func/Trade.java:369, 390, 447–478`** | **CÓ LỖI NGHIÊM TRỌNG** | **CRITICAL** | Hiện `if (!player2.isBot)` ở `:447` và `:458` **chặn luôn cả việc giao `itemsTrade2` cho `player1`**, trong khi `itemsTrade1` của người chơi đã bị trừ khi lock và vàng vẫn chuyển sang bot (`:466–469`), đồng thời `HistoryTransactionDAO.insert()` (`:478`) ghi rác vào DB! **Sửa:** Chặn hoàn toàn giao dịch với bot ở `TransactionService.sendInviteTrade` (`:181`) khi `!isShopBotAuthorized`, hoặc nếu giữ bot đổi đồ (kiểu NPC đổi sự kiện) phải đi qua service nguyên tử riêng có kiểm tra tồn kho + không chạm `Trade`. |
| **`src/shop_ky_gui/ConsignShopService.java`** | **KHÔNG có guard** | **HIGH** | Hiện 0 kiểm tra `pl.isBot` trong `buyItem`, `KiGui`, `upItemToTop`, `claimOrDel`. **Sửa:** Thêm `if (pl == null || pl.isBot) return;` ở đầu mọi method public. |
| **`src/map/Zone.java:84, 205, 222, 435`** | **KHÔNG tách biệt** | **CRITICAL** | `Zone.addPlayer()` nhét bot vào `this.players` & `this.notBosses` → `getNumOfPlayers()` và `isFullPlayer()` đếm cả bot (có thể **chặn người thật vào khu** và làm `Boss.autoLeaveMap()` tưởng khu còn người!). `getRandomPlayerInMap()` (`:435`) trả về cả bot → Boss thế giới đánh nhầm bot! **Sửa:** Thêm helper `getNumOfRealPlayers()` và loại `pl.isBot` khỏi `isFullPlayer()`, `autoLeaveMap()`, `getRandomPlayerInMap()`. |
| **`src/mob/Mob.java:573–579`** | **CHO PHÉP NHẶT ĐỒ** | **CRITICAL** | Đang có nhánh `else if (player.isBot)` gọi `ItemMapService.gI().pickItem()` hút đồ rơi! **Sửa:** Xóa nhánh `:573–579` và trong `ItemMapService.pickItem` (`:26`) trả về ngay nếu `player.isBot`. |
| **`src/boss/Boss.java:638–645`** | **GÂY MẤT DROP** | **HIGH** | Khi bot đánh chết boss, `if (!plKill.isBot) reward(plKill);` bỏ qua rơi đồ → **người chơi mất trắng công săn**. **Sửa:** Cấm Smart Bot tham gia săn Boss thế giới mở; với Party-Fill bot trong Tháp/Phó bản, `die()` phải quy đổi `plKill` về chủ tổ đội là người chơi thật (`resolveRealOwner(plKill)`). |
| **`src/services/ClanService.java:173, 219, 259, 279`** | **KHÔNG có guard** | **HIGH** | `sendInviteClan` (`:279`), `acceptAskJoinClan` (`:353`), `clanDonate` (`:173`) chỉ check `Client.gI().getPlayer(playerId)` / `getPlayerOnline()`. **Sửa:** Guard `if (pl == null || !pl.isPl() || pl.isBot)` tại mọi entrypoint bang hội, đảm bảo bot **không thể vào bang / nhận đậu / cày điểm Bang Chiến / đánh Guild Boss**. |
| **`src/database/BossEndgameLogDAO.java:27`** | **An toàn gián tiếp** | **LOW** | Đang kiểm tra `if (killer == null \|\| !killer.isPl()) return;` (mà `Player.isPl()` `:463` yêu cầu `isPlayer && !isBot`). **Khuyến nghị phòng thủ chiều sâu:** Đổi thành `!killer.isPl() \|\| killer.isBot` và ghi chú `partyFilledByBot` nếu sau này thêm log Tháp. |
| **`web/includes/rankings.php`** | **Không có cột `is_bot`** | **MEDIUM** | Do Smart Bot **chỉ sống trong RAM (không bao giờ INSERT vào bảng `account`/`player`/`super_rank`/`clan`)**, BXH web tự nhiên sạch. **Phòng thủ chiều sâu:** Khi triển khai Spec 01 (`endless_tower_leaderboard`, `pvp_season_stats`, `clan_boss_contrib`), Java DAO tuyệt đối chặn `if (player == null \|\| player.isBot) return;` và lọc `player_id > 0` trong `rankings.php` (vì bot luôn có `id < -1_800_000_000`). |

---

## 3. Thiết Kế Hệ Thống Smart Bots (`FEATURE_SMART_BOTS`, Default `false`)

### 3.1 Hai Vai Trò An Toàn (Loại Bỏ `BotGiaoDich` In Đồ & `BotAttackplayer` Griefing)

```mermaid
flowchart LR
    CCU["Real CCU<br/>(Client.getPlayers().size())"] --> SCALER["BotPopulationController<br/>(mỗi 30s)"]
    CFG["event_config.properties<br/>FEATURE_SMART_BOTS<br/>BOT_MAX_CAP / BOT_TARGET_CCU"] --> SCALER
    SCALER -->|mode = AMBIENT| AMB["Living World Bot<br/>(Làng, Rừng, Thành Phố)<br/>• Không nhặt đồ, không săn boss mở<br/>• Không spam Global Chat"]
    SCALER -->|mode = PARTY_FILL| PF["Tower / Dungeon Companion Bot<br/>(Chỉ spawn trong instance riêng)<br/>• Bù slot trống khi giờ thấp điểm<br/>• DPS cap = 60% chuẩn build B"]
    AMB --> Q["isBot = true Quarantine<br/>ID < -1_800_000_000 · RAM only<br/>0 Trade · 0 Consign · 0 Clan · 0 BXH"]
    PF --> Q
```

#### A. Living World Bots (Giữ nhịp sống bản đồ giờ thấp điểm)
- **Mục tiêu:** Tạo cảm giác máy chủ đông vui ở các map tân thủ & tụ điểm (`0–20, 42–44, 84` — **cấm tuyệt đối** map PvP `113, 186–188`, phó bản, Boss Endgame `193–200`, Tháp `167, 169–173`).
- **Hành vi tự nhiên:**
  - Di chuyển nhẹ giữa các điểm ground hợp lệ (`yPhysicInTop`), thỉnh thoảng bay/gồng ki, đổi cải trang ngẫu nhiên từ pool `PARTBOT` **đã lọc an toàn (không dùng cải trang sự kiện đặc quyền/Top VIP)**.
  - Đánh quái **chế độ mô phỏng (visual-only hoặc dame tối thiểu `<= 5%` hp quái ở map thấp)** để **không ks nhiệm vụ / up đệ tử của tân thủ**. Không bao giờ nhặt `ItemMap`.
  - **Không bao giờ** dùng `ChatGlobalService` (kênh thế giới). Chỉ phát bóng chat nội khu với chu kỳ dài (**`45–120s` / bot**, giới hạn tối đa **`1` bóng chat / zone / `15s`**).
- **Kho tên tiếng Việt tự nhiên (thay `50,000` chuỗi `"beardevN"`):**
  - Tổ hợp động `prefix × root × suffix` (~300 từ trong mảng tĩnh nhỏ, tốn `< 20KB` RAM thay vì vài MB!): ví dụ `TieuLong98`, `GokuMienTay`, `PicoloXanh`, `Vegeta_SG`, `BoHungCon`, `KameNo1`, `ThienXin`, `ZenoBaby`, `Cadic2k4`, `BrolyVang`... kèm lọc không trùng tên người chơi thật đang online.
- **Kho chat tiếng Việt tự nhiên (100% không branding rác):**
  - *Chào hỏi / đời thường:* `"Ai đang up đệ bên này không?"`, `"Lâu rồi mới quay lại làng cũ chơi."`, `"Mạng nay mượt ghê anh em."`, `"Đánh quái thư giãn tí rồi đi ngủ."`, `"Chúc anh em tối nay săn đồ hên nhé!"`
  - *Hỏi đáp gameplay hữu ích (kiêm nhắc tính năng):* `"Nghe bảo Tháp Vô Tận tầng 50 bắt đầu có khiên rồi."`, `"Đi phó bản bang nhớ canh giờ 21h15 nha."`, `"Mặc đủ set Thần Hủy Diệt phá khiên Boss nhanh hẳn."`, `"Ai rảnh lập team leo tháp tầng thấp không?"`
  - *Phản ứng hành động:* `"Hụt rồi, lag nhẹ quá."`, `"Đậu thần gần hết rồi, về nhà thu hoạch thôi."`, `"Hôm nay farm đủ chỉ tiêu rồi."`

#### B. Party-Fill Companion Bots (Bù Tổ Đội Tháp Vô Tận & Phó Bản)
- **Khi nào kích hoạt:** Chỉ khi `FEATURE_SMART_BOTS && FEATURE_BOT_PARTY_FILL == true`, người chơi chọn **"Ghép Đồng Đội AI"** tại NPC `Whis` (hoặc đợi ghép party quá `30s` khi giờ thấp điểm).
- **Quy tắc cân bằng & chống lạm dụng (Anti-Carry):**
  - Bot chỉ sống bên trong `EndlessTowerInstance` (tối đa `2` bot / tổ đội `4` người, tức ít nhất `1`–`2` người thật), tự despawn ngay khi rời instance hoặc finish.
  - Chỉ số bot **tự co giãn theo `player.nPoint` của chủ party (`<= 65%` sức mạnh chủ phòng)** → đóng vai trò **phụ công + phá nhịp khiên + tank nhẹ**, **không bao giờ gánh vượt tầng thay người chơi yếu**.
  - **Không nhận vật phẩm, không lấy last-hit:** Trong `EndlessTowerInstance`, sát thương kết liễu từ bot quy về `instance.leader` (để người chơi vẫn clear tầng & nhận thưởng).
  - **Chế tài chống farm BXH:** Run có Party-Fill Bot **KHÔNG ghi vào `endless_tower_leaderboard` (`mode=1` Party)** và thưởng mảnh/Honor **`-15%`** so với đi Party người thật (tuy nhiên vẫn giữ nguyên rương qua mốc tuần để giữ chân người chơi giờ vắng!).
  - **3 vai trò AI gọn nhẹ (tái dùng kỹ năng gốc):**
    1. *Hỗ Trợ Namếc*: Ưu tiên `TRI_THUONG` khi chủ phòng `< 50% HP` (cd `20s`), đánh `MASENKO` giữ aggro.
    2. *Tanker Xayda*: Dùng `KHIEN_NANG_LUONG` khi Boss gồng telegraph, dùng `GALICK` / `BIEN_KHI` đều đặn.
    3. *Cấu Rỉa Trái Đất*: Giữ khoảng cách, tung `KAMEJOKO` / `THAI_DUONG_HA_SAN` ngắt quãng đòn thường.

### 3.2 Thuật Toán Tự Động Giảm Tải Theo CCU Thật (Auto-Scale Down)
```java
// Gọi mỗi 30 giây trên 1 ScheduledExecutorService duy nhất (thay raw Thread & Timer!)
public int computeDesiredAmbientBots(int realCcu) {
    if (!EventManager.FEATURE_SMART_BOTS) return 0;
    int maxCap   = SmartBotConfig.MAX_AMBIENT_BOTS;      // mặc định: 24
    int rampDown = SmartBotConfig.CCU_SCALE_START;       // mặc định: 20
    int zeroAt   = SmartBotConfig.CCU_SCALE_ZERO;        // mặc định: 80
    if (realCcu >= zeroAt) return 0;
    if (realCcu <= rampDown) return maxCap;
    double ratio = (double) (zeroAt - realCcu) / (double) (zeroAt - rampDown);
    return Math.max(0, (int) Math.floor(maxCap * ratio));
}
```
| CCU thật (`realCcu`) | Số Ambient Bot mục tiêu (`maxCap=24`, `20→80`) | Hành vi |
|---:|---:|---|
| `0 – 20` | **`24`** | Giờ vắng / đêm khuya — giữ nhịp sống map đầu & Siêu Thị |
| `35` | **`18`** | Tự thu hồi 6 bot (despawn ưu tiên ở zone đông người thật nhất) |
| `50` | **`12`** | Giảm còn một nửa, nhường tài nguyên CPU/bandwidth cho người thật |
| `65` | **`6`** | Chỉ giữ rải rác map tân thủ |
| `80+` | **`0`** | Máy chủ đủ đông — **100% người chơi thật**, `0` chi phí tick bot! |

> **An toàn hiệu năng:** Thay toàn bộ `new Thread(...)` (`Bot.java:237`) và `new Timer()` (`BotPemQuai.java:178`) bằng **1 `ScheduledExecutorService(1)`** dùng chung + `CopyOnWriteArrayList<Bot>` (hoặc `ConcurrentHashMap<Integer, Bot>`). Khi `realCcu >= zeroAt` hoặc `FEATURE_SMART_BOTS == false`, scheduler chỉ sleep và chiếm `< 0.1%` CPU.

---

## 4. Audit 5 Boss Endgame Hiện Hữu & Rút Kinh Nghiệm Thiết Kế

| Boss (File) | `BossID` | HP (`int`-safe) | `MAX_RAW_DAMAGE` | Cơ chế hiện tại | Đánh giá & bài học cho AI V2 |
|---|---:|---:|---:|---|---|
| **`DarkKingFu`** (`cay_vu_tru/DarkKingFu.java`) | `-949` | `2.0B` | Không | 3 tầng khiên ở `75%/50%/25%` HP (`30` hit/tầng, `20%` dmg xuyên khiên); vỡ khiên → **`x2` dmg `10s`**; hỗ trợ `THD 5p` (`applyThanHuyDietShieldBreak` + trừ `2` hit). | **Tốt nhất hiện tại** về nhịp phase! Thiếu telegraph AoE & add. |
| **`UltimateHearts`** (`expansion/UltimateHearts.java`) | `-963` | `1.8B` | `4.0M` | 1 lần khiên ở `30%` HP (`40` hit, `25%` dmg); vỡ → **`x1.5` dmg `10s`**; hỗ trợ `THD 5p`; drop `1888`/`1896`. | Nên thêm cảnh báo trước lúc bật khiên + hiệu ứng `Message 113`. |
| **`VegitoUltraEgoBoss`** (`expansion/VegitoUltraEgoBoss.java`) | `-962` | `2.1B` | `4.5M` | 1 lần khiên ở `35%` HP (`35` hit, `30%` dmg); hỗ trợ `THD 5p`; drop `1893–1894`/`1931–1932`/`1955–1959`. | **Gần trần `INT_MAX` (`2.1B`)** — AI V2 kẹp chặt **`<= 2.05B`**. Thiếu cửa sổ vuln sau khi vỡ khiên. |
| **`GogetaUIEgoBoss`** (`expansion/GogetaUIEgoBoss.java`) | `-961` | `2.0B` | `4.5M` | Đổi thế UI/Ego mỗi `20s`: UI có `25%` né (`THD 4p` bỏ qua). | Ý tưởng stance switch hay, nhưng **chưa hiển thị aura/flagbag** để người chơi nhìn bằng mắt biết Boss đang ở thế nào! |
| **`BrolySuperBoss`** (`expansion/BrolySuperBoss.java`) | `-960` | `0.9B → 1.4B → 1.9B` | `3.5M` | 3 form (`BASE → SSJ1 → SSJ3`), chỉ chat khi `HP <= 40%`. | Có cấu trúc multi-form đẹp nhưng **thiếu cơ chế thật** (không khiên, không AoE, không enrage). |

> **3 lỗ hổng chung cần khắc phục trong Framework AI V2:**
> 1. **Chưa có `try-safe` cảnh báo người chơi (`plAtt == null`):** `DarkKingFu.java:49` truyền thẳng `plAtt` vào `sendThongBaoFromAdmin(plAtt, ...)` (nếu đòn kết liễu khiên từ dot/pet có `plAtt == null` dễ lỗi). Nên broadcast cho **toàn bộ `zone.getPlayers()` là người thật**.
> 2. **Thiếu tín hiệu thị giác (Visual Telegraph):** Đổi thế, gồng chiêu, vỡ khiên chỉ dùng chat chữ. AI V2 tái dùng `Message 113` (`EffectMapService`), `Message 65` (`ItemTimeService.sendTextTime`), `Message -64` (`sendFlagBag`), `Message -45 sub 7` (`setBom` charge). *(Lưu ý sửa bug `EffectMapService.java:32-34`: hàm `sendEffectMapToPlayer` đang ghi nhầm `id` thay cho `loop` ở byte 0!)*
> 3. **`THD 5p` luôn phá trần `MAX_RAW_DAMAGE`:** Nhắc lại phát hiện từ Spec 01 §2 — `Boss.injured()` nhân `135/100` **sau** khi subclass cap `MAX_RAW_DAMAGE`. Điều này **chủ đích giữ nguyên** cho Tower F70+ & Guild Boss để tạo giá trị rõ rệt cho bộ 5 món Set Thần Hủy Diệt (`251–254`).

---

## 5. Framework Cơ Chế Boss AI Thế Hệ Mới (Zero-Rebuild)

Mọi cơ chế dưới đây chỉ tái sử dụng gói tin gốc (`Message 113`, `65`, `-45 sub 7`, `-64`, `-13`) + kho `DataEffect_*` **đã xác minh đủ cả `x1 + x4`** trong Spec 03 §1.3 (`201–202, 204–210, 212–214, 231–239, 241, 244–246, 248–252, 254`) và **13 mob chưa đặt có `x1`** (`28–30, 71, 77, 82–87, 93, 103`). **TUYỆT ĐỐI tránh** effect hỏng `501, 1003–1026, 1028`.

### 5.1 6 Module Cơ Chế Có Thể Lắp Ghép (`NextGenBossBase extends Boss`)

| Module | Giao thức Zero-Rebuild sử dụng | Cơ chế Server-side & Quy tắc an toàn |
|---|---|---|
| **1. Phase Transition (Chuyển pha theo % HP)** | `chat()` + `sendThongBao` zone + `EffectMapService` (`Message 113`) | Theo dõi mảng `phaseThresholds` (VD `{70, 35}`). Chặn skip phase trong 1 tick bằng cờ `phaseTriggered[i]`. Reset sạch khi `resetBase()`. |
| **2. Enrage Timer (Cuồng Nộ)** | `ItemTimeService.sendTextTime` (`Message 65`) + `sendFlagBag` | Đếm ngược `enrageSec` (VD `240s` Boss Tháp, `120s` lượt Guild Boss). Khi hết giờ: `+50%` sát thương & tốc độ đánh (hoặc `die`/kick kết thúc lượt với Tháp & Guild Boss). |
| **3. Telegraphed AoE Safe-Zone (Báo vùng nổ)** | `Message 113` (effect `201/202/204` ở **tọa độ đích**) + `chat()` callout hướng (`TRÁI` / `PHẢI` / `GIỮA` / `TẢN RA`) + `Message -45 sub 7` (charge 2s) | Chọn 1–2 dải X (`±140px`) → phát effect cảnh báo `2.5s` trước khi nổ → sau `2.5s` chỉ gây `25–45% hpMax` dmg cho người **đứng trong vùng nguy hiểm** (`Math.abs(pl.location.x - zoneX) < radius`). **Người chạy sang vùng an toàn = `0` dmg!** |
| **4. Reflect / Stance Toggle (Đổi thế / Phản đòn)** | `sendFlagBag` (`Message -64` đổi màu cờ lưng!) + `EffectMapService` (`205–208`) + `chat()` báo thế | 3 thế chuẩn: **Công** (bình thường), **Né/UI** (`15–25%` né — `THD 4p` bỏ qua!), **Phản/Ego** (phản **`15%`** dmg, **kẹp trần `<= 15% hpMax` người đánh để không tự sát 1-shot!**). Chuyển thế mỗi `15–20s`. |
| **5. Add-Summoning (Triệu hồi đệ từ 13 mob `x1`)** | `Mob.hoiSinhMobPhoBan()` (`Message -13`) / zone mob pool | Triệu hồi `2–4` mob có sprite `x1` (gồm `28–30, 71, 77, 82–87, 103`; **chú ý đặt tên mob `93` trước khi dùng!**). Khi add còn sống, Boss giảm `20–30%` dmg nhận vào (thúc đẩy xử lý add trước). **Không rơi đồ rác / không cộng farm vàng từ add.** |
| **6. Shield-Break Window (`THD 5p` Synergy)** | `Boss.applyThanHuyDietShieldBreak` + `Boss.hasFullThanHuyDiet` + `Message 113` (`210/212`) + broadcast `sendThongBao` toàn zone | Kích hoạt khiên `N` hit (chỉ giảm `70–80%` dmg nhận). Người mặc **đủ 5 món `Set Thần Hủy Diệt (251–254)`** xuyên **`50%` phần khiên chặn** và trừ **`2` hit/đòn**. Khi vỡ khiên → mở cửa sổ **Suy Yếu `8–10s` (`x1.5–x2.0` dmg)**! |

### 5.2 Thứ Tự Xử Lý `injured()` Chuẩn Hóa (Tránh Bug Overflow & Race Condition)
```text
1. if (this.isDie() || this.zone == null) return 0;
2. if (plAtt != null && (plAtt.idNRNM != -1)) return 1;
3. Check Reflect/Stance:
   - UI Stance (dodge): if (!piercing && !hasTHD4(plAtt) && roll(dodgePct)) return 0;
   - Ego/Reflect Stance: reflect capped at min(dmg*15/100, plAtt.hpMax*15/100) [non-lethal: leaves >= 1 HP].
4. Apply Add-Alive Damage Reduction (nếu boss có add còn sống: * 70 / 100).
5. Apply MAX_RAW_DAMAGE cap (nếu configured, VD 6_000_000L ở F70+).
6. Apply Shield:
   - if (shieldHitsLeft > 0) -> Boss.applyThanHuyDietShieldBreak(plAtt, adjusted, adjusted * shieldPassPct / 100)
     decrement shieldHitsLeft by hasFullThanHuyDiet(plAtt) ? 2 : 1;
     on break -> brokenUntil = now + vulnWindowMs; broadcast effect + chat!
   - else if (now < brokenUntil) -> adjusted = Math.min(2_147_483_647L, adjusted * vulnMultNum / vulnMultDen);
7. Call super.injured(plAtt, adjusted, piercing, isMobAttack)
   -> tự động áp dụng THD 4p ignoreDodge & THD 5p (+35% sau cap, kẹp int-safe!)
8. Track damageByPlayer (cho Guild Boss / reward contribution) & Multi-Bar HP shift (nếu Guild Boss).
9. Evaluate Phase Thresholds (75%/50%/25% hoặc 70%/35%).
```

---

## 6. 10 Boss Tháp Vô Tận (`-970..-979`, Tầng F10–F100)

- **Map đấu trường:** `173` (đã có `tile_map_data` & `item_bg_map_data` thật — Spec 01 & Spec 03).
- **Timer chuẩn:** **`240s` / tầng Boss** (đã hiệu chỉnh từ `sim-economy #125`: solo `THD 5p` F100 mất `204.5s`).
- **Tất cả HP strictly `<= 2,050,000,000` (`int`-safe)** · Toàn bộ `{head, body, leg}` lấy trực tiếp từ `src/boss/BossesData.java` (0 PNG mới!).
- **Thưởng `S2b`-safe (khớp trần tuần Spec 01 §4.5: tổng F1–100 = `11,500` Honor, `1,120` Gems, `284` Shards, `1.06B` Gold):**

| Tầng | `BossID` | Tên Boss | Visual `{H,B,L}` (Verified) | HP (`int`-safe) | Def% / Né% | Khiên & RawCap | Kịch bản AI V2 (Phase / AoE / Add / Stance) | `THD 5p` Tương tác | Thưởng Mốc Tuần (`S2b`-safe) |
|---:|---:|---|---|---:|:---:|:---:|---|---|---|
| **F10** | `-970` | **Thủ Vệ Sói Hoang** | `{394,395,396}` (`SOI_HEC_QUYN`) | `25,000,000` | `9% / 0%` | `0` / Không | Hướng dẫn né: ở `50%` HP báo AoE 1 vùng (`201`, 2.5s, `20% hpMax`). | +35% dmg thuần | `200` Honor · `20` Gem · `4` Shard · `10M` Gold |
| **F20** | `-971` | **Độc Nhân Hộ Điện** | `{400,401,402}` (`O_DO`) | `60,000,000` | `13% / 0%` | `0` / Không | Ở `60%` HP triệu hồi `2×` mob `86` (*Ếch mặt đỏ*); còn add giảm `20%` dmg nhận. | +35% dmg dọn nhanh | `300` Honor · `30` Gem · `6` Shard · `15M` Gold |
| **F30** | `-972` | **Thỏ Tướng Bóng Đêm** | `{403,404,405}` (`THO_DAI_CA_BOSS`) | `120,000,000` | `17% / 0%` | `0` / Không | Đổi vị trí mỗi `18s` + báo vùng `TRÁI/PHẢI` (effect `202`, `25% hpMax`). | +35% dmg | `450` Honor · `45` Gem · `10` Shard · `20M` Gold |
| **F40** | `-973` | **Bui Bui Thiết Giáp** | `{451,452,453}` (`BUI_BUI`) | `220,000,000` | `21% / 0%` | `0` / Không | Thế Phản đòn nhẹ (`10%`, cap `10% hpMax`) mỗi `20s` trong `6s` (báo bằng cờ lưng `-64`). | +35% dmg | `600` Honor · `60` Gem · `14` Shard · `25M` Gold |
| **F50** | `-974` | **Bạch Hổ Săn Mồi** | `{326,327,328}` (`SUPER_BOJACK`) | `380,000,000` | `25% / 15%` | `15` hit / Không | **Mốc kiểm tra SKH đầu tiên!** `50%` HP bật khiên `15` hit (`25%` xuyên) + `2×` mob `28` (*Thằn lằn bay 2*). Vỡ khiên: `x1.5` dmg `8s`. | `4p` bỏ qua `15%` né; `5p` xuyên 50% khiên + trừ `2` hit | `800` Honor · `80` Gem · `18` Shard · `30M` Gold |
| **F60** | `-975` | **Hàn Đế Tầng Sáu** | `{320,321,322}` (`COOLER_2`) | `600,000,000` | `29% / 15%` | `20` hit / Không | `65%` HP gọi `2×` mob `29` (*Phi long 2*) + bật AoE Bão Băng 2 vùng (`204`, `30% hpMax`). `40%` HP bật khiên `20` hit. | Xuyên khiên + dọn phase `x1.5` `8s` | `1,000` Honor · `100` Gem · `22` Shard · `30M` Gold |
| **F70** | `-976` | **Ma Thần Quỷ Giới** | `{418,419,420}` (`DRABURA_3`) | `900,000,000` | `33% / 15%` | `25` hit / **`6.0M`** | Bật `MAX_RAW_DAMAGE = 6M`. `55%` HP gọi `2×` mob `30` (*Quỷ bay 2*) + khiên `25` hit (`20%` xuyên). Vỡ khiên: **`x1.75` dmg `9s`**. | Vượt cap `6M` (`+35%` sau cap) + phá khiên `x2` tốc độ | `1,250` Honor · `125` Gem · `28` Shard · `30M` Gold |
| **F80** | `-977` | **Tà Thần Hỗn Nguyên** | `{234,235,236}` (`SIEU_BO_HUNG_2`) | `1,250,000,000` | `37% / 25%` | **`2×25`** hit / **`6.0M`** | **2 phase khiên** ở `70%` & `35%` HP (`25` hit/lần). Đổi thế UI/Phản mỗi `20s`. Vỡ khiên: `x1.75` dmg `10s`. | `4p` xóa `25%` né; `5p` rút đôi thời gian 2 khiên | `1,600` Honor · `160` Gem · `36` Shard · `30M` Gold |
| **F90** | `-978` | **Vua Bóng Tối Thời Không** | `{903,904,905}` (`DARK_KING_FU`) | `1,650,000,000` | `41% / 25%` | **`2×30`** hit / **`6.0M`** | `70%` HP: khiên `30` hit + gọi `2×` mob `87` (*Jinai*). `35%` HP: khiên `30` hit + AoE kép `GIỮA` (`205`, `40% hpMax`). Vỡ khiên: **`x2.0` dmg `10s`**. | Phát huy tối đa `5p` (tăng tốc ~2× so với `4p`) | `2,100` Honor · `210` Gem · `56` Shard · `30M` Gold |
| **F100** | `-979` | **Đế Vương Vô Cực** | `{2122,2125,2126}` (`GOGETA_UI_EGO`) | **`2,050,000,000`** | `45% / 25%` | **`2×35`** hit / **`6.0M`** | **Apex Boss!** Đổi thế UI/Ego mỗi `15s` (báo cờ lưng). `70%` HP: khiên `35` + `2×` mob `103` (*Bù nhìn ma quái* — hồi máu nếu không hạ trong `15s`). `35%` HP: khiên `35` + AoE "Thiên Phạt" 2.5s (`45% hpMax`). Vỡ khiên: **`x2.0` dmg `10s`**. | `THD 5p` solo clear ~`204.5s / 240s` | `3,200` Honor · `290` Gem · `90` Shard · `30M` Gold + cơ hội mảnh `1931`/`1955–1959` (khóa GD `opt 30`, gated flag) |

> **Kiểm toán thưởng vàng F10–F100:** Tổng 10 mốc Boss = **`250M` Gold**, cộng phần tầng thường F1–99 giữ tổng tuần **đúng chuẩn `<= 1.06B` Gold** (khớp Spec 01 §4.5, chống lạm phát `S2b`). Nếu đi có **Party-Fill Bot**, Honor & Shard giảm `15%` và **không ghi BXH Party**.

---

## 7. 7 Boss Bang Hội Hàng Tuần (`-980..-986`, Multi-Bar `AtomicLong`)

- **Kiến trúc Multi-Bar `int`-Safe (khớp Spec 01 §5.2):**
  - Tổng HP thực lưu trong `AtomicLong totalHpRemaining` (đồng bộ MySQL `clan_boss_state` mỗi `15s` và khi kết thúc lượt/đổi bar).
  - Entity Boss sống **chỉ giữ `currentBarHp <= 2,000,000,000` (`int`)**! Khi `currentBarHp <= 0` và `phasesLeft > 0` → trừ `phasesLeft`, nạp lại bar kế tiếp (`<= 2.0B`), phát `triggerPhaseShift()` (khiên `25` hit + broadcast cả zone!).
- **Giới hạn lượt:** `2` lượt / thành viên / ngày (`120s`/lượt). Điều kiện nhận rương tuần: đóng góp **`>= 1%` tổng dmg bang HOẶC `>= 50M` dmg** và `joinTime >= 2` ngày.
- **Lịch tuần (`stage 1..7`, tăng dần độ khó khi bang phá xong stage trước):**

| Stage | `BossID` | Tên Boss Bang Hội | Visual `{H,B,L}` (Verified) | Multi-Bar HP (`AtomicLong`) | Tổng HP | RawCap / Khiên | Kịch bản AI V2 (Co-op Bang Hội) | Thưởng Bang (`S2b`-safe, `opt 30` khi cần) |
|---:|---:|---|---|---:|---:|:---:|---|---|
| **1** | `-980` | **Vua Bạch Tuộc Biển Sâu** | `{1686,1687,1688}` (`THUY_TINH`) | `1 × 1.0B` | `1.0B` | Không / `1×15` hit | Triệu hồi `3×` mob `71` (*Vua Bạch Tuộc*) ở `50%` bar; báo AoE sóng thần `206` (`20% hpMax`). | `500` Clan EXP · `100` Honor/mem · Rương mảnh cơ bản |
| **2** | `-981` | **Sơn Vương Thần Thú** | `{1683,1684,1685}` (`SON_TINH`) | `2 × 1.0B` | `2.0B` | Không / `2×15` hit | Đổi bar triệu hồi bộ **Tam Hùng Vương**: `82` (*Voi Chín Ngà*), `83` (*Gà Chín Cựa*), `84` (*Ngựa Chín Lmao*). | `750` Clan EXP · `150` Honor/mem |
| **3** | `-982` | **Gấu Tướng Thiết Pháo** | `{712,713,714}` (`TUONG_GIU_THANH`) | `2 × 1.5B` | `3.0B` | `6.0M` / `2×20` hit | Gọi `2×` mob `77` (*Gấu tướng cướp*); thế Phản `10%` (cap `10% hpMax`) mỗi `20s`. | `1,000` Clan EXP · `200` Honor/mem · `15` Gem |
| **4** | `-983` | **Thánh Thành Cổ Hắc Ám** | `{1659,1660,1661}` (`CHUA_TE_THANH_CO`) | `3 × 1.5B` | `4.5B` | `6.0M` / `3×20` hit | Mỗi lần chuyển bar bật khiên `20` hit + AoE chém ngang `207` (`30% hpMax`). Vỡ khiên: `x1.75` `9s`. | `1,400` Clan EXP · `280` Honor/mem · `25` Gem |
| **5** | `-984` | **Bạo Chúa Hoàng Kim** | `{502,503,504}` (`GOLDEN_FRIEZA`) | `4 × 1.5B` | `6.0B` | `6.0M` / `4×25` hit | Chuyển bar gọi `2×` mob `85` (*Piano*) tăng tốc hồi nộ + AoE "Tia Tử Thần" 2 vùng (`208`, `35% hpMax`). | `1,900` Clan EXP · `360` Honor/mem · `40` Gem · Mảnh `1931` (`FEATURE_BT4`) |
| **6** | `-985` | **Hợp Thể Bóng Đêm** | `{1898,1899,1900}` (`CELL_MAX`) | `6 × 1.75B` | `10.5B` | `6.0M` / `6×25` hit | Stance switch UI (`20%` né) ↔ Ego (`15%` phản capped). Khiên `25` hit mỗi bar; vỡ khiên: **`x2.0` `10s`**. | `2,500` Clan EXP · `500` Honor/mem · `60` Gem · Mảnh ĐTS `1955–1959` (`FEATURE_DAI_THIEN_SU`) |
| **7** | `-986` | **Đại Ma Đế Hủy Diệt** | `{2161,2164,2165}` (`VEGITO_ULTRA_EGO`) | **`10 × 2.0B`** | **`20.0B`** | `6.0M` / `10×25` hit | **Raid Boss Tối Thượng!** Khớp đúng Spec 01 §5.2 (`phases_left=9, current_bar_hp=2_000_000_000`). Bar 1–5: gọi mob `87`/`103` + AoE kép. Bar 6–10: `25%` né (`THD 4p` xuyên) + AoE `40% hpMax` + khiên `25` hit (`THD 5p` trừ `2`/hit). | `3,500` Clan EXP · `800` Honor/mem · `100` Gem · **`data_badges #29`** cho Top Bang tuần · Quỹ bang `treasury_gold` kiểm soát (chống lạm phát) |

> **Cơ chế chống lạm phát & ăn bám (S2b):** Không phát trực tiếp thỏi vàng (`457`) số lượng lớn từ Boss Bang Hội; thưởng chủ yếu là **Honor Coins, Clan EXP, Gem giới hạn, Mảnh `1931` / `1955–1959` (bọc `opt 30` khóa GD khi cần), và `data_badges #29`**. Tổng sát thương cộng dồn bằng `UPDATE clan_boss_state SET total_dmg_dealt = total_dmg_dealt + ?` nguyên tử để không mất điểm khi restart server.

---

## 8. Kiến Trúc Lớp Java, Cấu Hình `event_config.properties` & Lộ Trình Rollout

### 8.1 Cây File Dự Kiến (Chưa tạo file — đúng chuẩn `src/` hiện có)

| File | Hành động | Trách nhiệm chính |
|---|---|---|
| `src/Bot/SmartBotConfig.java` | `NEW` | Đọc `MAX_AMBIENT_BOTS`, `CCU_SCALE_START`, `CCU_SCALE_ZERO`, `CHAT_MIN_SEC`, `BOT_PARTY_FILL_DPS_CAP` |
| `src/Bot/BotNamePool.java` | `NEW` | Sinh tên tiếng Việt tự nhiên (thay `50,000` chuỗi `"beardev"`) + pool chat tiếng Việt sạch |
| `src/Bot/BotPopulationController.java` | `NEW` | 1 `ScheduledExecutorService(1)` auto-scale bot theo `realCcu` mỗi `30s` |
| `src/Bot/BotManager.java` | `EDIT` | Chuyển sang `CopyOnWriteArrayList` / `ConcurrentHashMap`; implement `reload()` thật gắn `EventManager` |
| `src/Bot/Bot.java` | `EDIT` | ID âm `-1_800_000_001--`, sửa dead `MapToPow()`, bỏ raw `new Thread`, xóa `"vutrunrobear"`/`"beardev"`, thêm null-check |
| `src/Bot/BotPemQuai.java` | `EDIT` | Xóa `new Timer()`, xóa cướp `ItemMap`, xóa `"vutrunrobear"`/`"beardev"`, giãn chat `45–120s`, sửa `plTarget` |
| `src/Bot/BotSanBoss.java`, `BotGiaoDich.java`, `BotAttackplayer.java`, `NewBot.java` | `EDIT` | Khóa an toàn: cấm `BotAttackplayer` đánh người thật, cấm `BotGiaoDich` in đồ / spam global, sửa `hp > hpMax` & 500 bag slots |
| `src/map/Zone.java`, `src/mob/Mob.java`, `src/map/service/ItemMapService.java` | `EDIT` | Tách `getNumOfRealPlayers()`, loại `isBot` khỏi `isFullPlayer()` / `getRandomPlayerInMap()`, chặn bot nhặt đồ |
| `src/services_func/Trade.java`, `TransactionService.java`, `ConsignShopService.java`, `ClanService.java`, `BossEndgameLogDAO.java` | `EDIT` | Khóa chặt `isBot` quarantine ở mọi luồng giao dịch, ký gửi, bang hội, log endgame |
| `src/services_func/EffectMapService.java` | `EDIT` | Sửa bug `:32–34` (`sendEffectMapToPlayer` ghi `id` thay vì `loop`) |
| `src/boss/ai/NextGenBossBase.java` | `NEW` | Base class trừu tượng chứa 6 module AI V2 (Phase, Enrage, Telegraph AoE, Reflect/Stance, Add-Summon, Shield-Break `THD 5p`) |
| `src/boss/ai/MultiBarGuildBoss.java` | `NEW` | Kế thừa `NextGenBossBase`, quản lý `AtomicLong totalHpRemaining` & shift bar `<= 2.0B` |
| `src/boss/tower/TowerBoss.java` | `NEW` | Factory / config cho 10 Boss Tháp `-970..-979` |
| `src/boss/guild/GuildBoss.java` | `NEW` | Factory / config cho 7 Boss Bang Hội `-980..-986` |
| `src/boss/BossID.java` & `src/consts/BossType.java` | `EDIT` | Bổ sung `-970..-987` và `TOWER_ENDLESS`, `GUILD_BOSS`, `CLAN_WAR_GUARDIAN` |
| `src/event/EventManager.java` | `EDIT` | Thêm `FEATURE_SMART_BOTS = false`, `FEATURE_BOT_PARTY_FILL = false`, `FEATURE_BOSS_AI_V2 = false` |

### 8.2 Khóa Cấu Hình Gợi Ý (`event_config.properties`)
```properties
# --- Smart Bots (Mac dinh TAT cho den khi hoan tat audit guard) ---
FEATURE_SMART_BOTS=false
FEATURE_BOT_PARTY_FILL=false
BOT_MAX_AMBIENT=24
BOT_CCU_SCALE_START=20
BOT_CCU_SCALE_ZERO=80
BOT_CHAT_MIN_SEC=45
BOT_CHAT_MAX_SEC=120
BOT_PARTY_FILL_MAX_SLOTS=2
BOT_PARTY_FILL_POWER_RATIO=0.65
BOT_PARTY_FILL_REWARD_PENALTY_PCT=15

# --- Next-Gen Boss AI V2 (Zero-Rebuild) ---
FEATURE_BOSS_AI_V2=false
BOSS_AI_AOE_TELEGRAPH_MS=2500
BOSS_AI_REFLECT_CAP_PCT=15
BOSS_AI_GUILD_SAVE_INTERVAL_SEC=15
```

### 8.3 Thứ Tự Triển Khai An Toàn (4 Đợt Nhỏ, Zero-Rebuild)
1. **Đợt 1 (An toàn & vá lỗi trước):** Vá toàn bộ lỗ hổng `isBot` (`Trade`, `ConsignShop`, `ClanService`, `Zone`, `Mob`, `ItemMapService`, `BossEndgameLogDAO`), sửa bug `EffectMapService.java:32–34`, xóa chuỗi `"vutrunrobear"`/`"beardev"` và thread/timer leak trong `src/Bot/`. *(Giữ `FEATURE_SMART_BOTS=false`.)*
2. **Đợt 2 (Boss AI V2 core):** Xây `NextGenBossBase` + `MultiBarGuildBoss`, đăng ký `BossID -970..-986` & `BossType`, bật thử nghiệm `FEATURE_BOSS_AI_V2=true` cho Boss Bang Hội trước (đo TPS, GC, tần suất packet `Message 113`).
3. **Đợt 3 (Tháp Vô Tận 10 Boss):** Nối 10 Boss `-970..-979` vào `EndlessTowerInstance` (map `173`, timer `240s`, kiểm tra solo `THD 5p` F100 đạt `< 215s`).
4. **Đợt 4 (Bật thử Smart Bots giờ thấp điểm):** Bật `FEATURE_SMART_BOTS=true` trên staging với `BOT_MAX_AMBIENT=10`, xác nhận auto-scale về `0` khi tăng CCU giả lập, kiểm tra 0 rò rỉ `Trade`/`Consign`/`Clan`/`BXH`, sau đó mở `FEATURE_BOT_PARTY_FILL=true`.
