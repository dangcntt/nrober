# 01 — Đặc Tả Kỹ Thuật Endgame: Tháp Vô Tận, Bang Chiến & Boss Bang Hội, Đấu Trường Rank Mùa Giải (Siêu Hạng 2.0)

> **Trạng thái:** Wave 3 — Bản thiết kế kiến trúc sẵn sàng triển khai (chưa sửa code sản phẩm)
> **Cơ sở kiểm chứng:** Audit mã nguồn thực tế (`src/clan/`, `src/matches/`, `src/services_dungeon/`, `src/boss/`, `sql/nro_dev_latest.sql`) · Đối chiếu chéo `ver-architect` (`#124`) · Mô phỏng định lượng `sim-economy` (`#125`) · Đặc tả `cmd 120` từ `res-fe-protocol` (`#119`)
> **Mục tiêu:** Nâng giữ chân người chơi endgame (D7/D30/D90) bằng 3 trụ cột độc lập có thể bật/tắt live qua `EventManager.FEATURE_*`, tuyệt đối an toàn `int` HP (`<= 2,100,000,000`), không xung đột ID, tối ưu `Set Thần Hủy Diệt (option 251–254)`.

---

## Mục Lục
1. [Bức Tranh Tổng Thể & Bảng Cấp Phát ID Chuẩn (Zero Collision)](#1-bức-tranh-tổng-thể--bảng-cấp-phát-id-chuẩn-zero-collision)
2. [Kiểm Chứng Hook SKH `Set Thần Hủy Diệt` (Option `251–254`)](#2-kiểm-chứng-hook-skh-set-thần-hủy-diệt-option-251254)
3. [Phase 0 — Danh Sách Bug Nền Tảng Bắt Buộc Sửa Trước Khi Triển Khai](#3-phase-0--danh-sách-bug-nền-tảng-bắt-buộc-sửa-trước-khi-triển-khai)
4. [Hệ Thống 1: Tháp Vô Tận 100 Tầng (Endless Tower)](#4-hệ-thống-1-tháp-vô-tận-100-tầng-endless-tower)
5. [Hệ Thống 2: Bang Chiến Liên Kênh & Boss Bang Hội 7 Ngày](#5-hệ-thống-2-bang-chiến-liên-kênh--boss-bang-hội-7-ngày)
6. [Hệ Thống 3: Đấu Trường Rank Mùa Giải (Siêu Hạng 2.0)](#6-hệ-thống-3-đấu-trường-rank-mùa-giải-siêu-hạng-20)
7. [Lộ Trình Rollout Theo Giai Đoạn & Cờ Live `FEATURE_*`](#7-lộ-trình-rollout-theo-giai-đoạn--cờ-live-feature_)
8. [Checklist Triển Khai Java & SQL Chi Tiết](#8-checklist-triển-khai-java--sql-chi-tiết)

---

## 1. Bức Tranh Tổng Thể & Bảng Cấp Phát ID Chuẩn (Zero Collision)

Toàn bộ ID dưới đây đã được `ver-architect` (`#124`) đối chiếu với `sql/nro_dev_latest.sql`, `scripts/*.sql`, và `src/boss/BossID.java` (loại bỏ hoàn toàn xung đột với Sprint 4B/5 và các nhánh Economy/Web/FE):

| Tài nguyên | Đã sử dụng (KHÔNG chạm) | Cấp phát độc quyền cho Spec 01 | Ghi chú kỹ thuật |
|---|---|---|---|
| `map_template` | `168` (ĐHVT), `183–185` (Mị Nương), `193, 195–197, 200` | **`167, 169–173`** → Tháp Vô Tận<br>**`186–188`** → Bang Chiến 3 Lãnh Địa | `167, 169–173` đã có sẵn cả `tile_map_data` lẫn `item_bg_map_data` trên đĩa; `198–199` giữ dự phòng (không dùng cho Tháp!). |
| `BossID` (`src/boss/BossID.java`) | `-960..-963` (Sprint 4B); trùng lịch sử `-77, -78, -79, -613` | **`-970..-979`** → 10 Boss Tháp (F10..F100)<br>**`-980..-986`** → 7 Boss Bang Hội 7 ngày<br>**`-987`** → Boss Hộ Vệ Lãnh Địa Bang Chiến | Siêu Hạng 2.0 tái sử dụng `boss/sieu_hang/Rival.java` (không cần `BossID` mới). Tuyệt đối không sao chép các ID trùng `-77/-78/-79/-613`. |
| `BossType` (`src/consts/BossType.java`) | 18 enum hiện có (`PHOBAN*`, `FINAL`, ...) | Thêm `TOWER_ENDLESS`, `GUILD_BOSS`, `CLAN_WAR_GUARDIAN` | Tách biệt hoàn toàn khỏi spawn pool của `BossManager`. |
| `data_badges` | `1–9, 12–19` (`#19` đã là `idEffect=230`; chỉ `Whis.java:35` cũ) | **`25–27`** → Đấu Trường Rank Mùa Giải<br>**`29`** → Quán Quân Bang Chiến / Guild Boss | **`#28` thuộc Ascension CS5 (Spec 02)**. `AUTO_INCREMENT=223`, nên **luôn chỉ định `id` tường minh** trong `INSERT`. |
| `item_option_template` | `251–254` (Set Thần Hủy Diệt), `255` (Dư ảnh cấp #) | Chưa bắt buộc thêm option mới (`256–259` dự phòng toàn cục — *Chặn bởi trần `writeByte` `0–255` (18 call site, `#191`); bản nháp `draft_sprint8` dùng `39, 172` + `188–190`*) | Tái dùng option `50/77/103/5/14/93/30` cho thưởng trang bị/danh hiệu. |
| `cmd 120` sub | `sub 1, 2, 3` (đang hoạt động) | **`sub 6`** → HUD Tháp Vô Tận (client nâng cấp) | Zero-rebuild dùng `ItemTimeService.sendTextTime`; client cũ bỏ qua an toàn `sub 6` nhờ frame isolation. |
| `EventManager` flags | `FEATURE_UPGRADE_PLUS_10`, `FEATURE_NEW_MAPS_193_200`, `FEATURE_MAP_197_OXY`, `FEATURE_MAPS_195_196`, `FEATURE_BT4`, `FEATURE_DAI_THIEN_SU` | **`FEATURE_ENDLESS_TOWER`**<br>**`FEATURE_CLAN_WAR`**<br>**`FEATURE_GUILD_BOSS`**<br>**`FEATURE_SEASONAL_PVP`** | Mặc định `false` khi merge; bật dần từng tuần qua `event_config.properties` / Web Admin. |

> [!NOTE]
> **Điều kiện tiên quyết đồng bộ DB/Asset (từ `#124`):** Trước khi bật bất kỳ tính năng endgame nào liên quan đến phần thưởng BT4/ĐTS/Mảnh SKH, cần chạy lại `scripts/sprint5_expansion_all.sql` (section 3) để khôi phục 26 dòng `item_template` (`1896–1898`, `1930–1932`, `1940–1959`) đang trống trong `sql/nro_dev_latest.sql`, và đồng bộ `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/`. Đồng thời sửa hằng số cũ `FALLBACK_EFFECT_KE_PHA_NGUC_TU = 217` tại `src/npc_list/Whis.java:35` cho khớp `idEffect = 230` trong DB.

---

## 2. Kiểm Chứng Hook SKH `Set Thần Hủy Diệt` (Option `251–254`)

| Vị trí code | Cơ chế hiện hành | Tác động đến thiết kế Spec 01 |
|---|---|---|
| `src/player/SetClothes.java:38,164-170,218` | Đếm số món có option `251, 252, 253, 254` vào `byte thanHuyDiet` (reset `0` tại `:218`). | Chuẩn nguồn sự thật duy nhất để phân nhánh PvE (Tháp/Guild Boss) và PvP (Siêu Hạng 2.0/Bang Chiến). |
| `src/player/NPoint.java:1138-1144,1308-1310` | `>= 2` món: `+5% crit`, `+15% tlDameCrit`, `+15 tlSDCM`.<br>`>= 4` món: `+25% tlDameCrit`, `+25 tlSDCM` (thay thế bậc 2 món phần sát thương chí mạng). | Trong PvP cần **giảm 50% hiệu quả bonus chí mạng từ `thanHuyDiet`** (xem §6.4) để tránh one-shot burst. |
| `src/boss/Boss.java:697-699` | `hasFullThanHuyDiet(plAtt)` trả về `true` khi `thanHuyDiet >= 5`. | Dùng lại trực tiếp cho toàn bộ Boss Tháp (`-970..-979`) và Boss Bang Hội (`-980..-986`). |
| `src/boss/Boss.java:701-707` | `applyThanHuyDietShieldBreak(plAtt, rawDamage, shieldedDamage)`: xuyên **50%** phần sát thương bị khiên chặn, kẹp trong `[1, 2_147_483_647]`. | Phá khiên dựa trên số đòn ở Boss F50+ và Guild Boss — khuyến khích farm đủ 5 món SKH. |
| `src/boss/Boss.java:712,721-723` | `>= 4` món: bỏ qua né đòn Boss (`tlNeDon`).<br>`>= 5` món: `+35%` sát thương lên Boss (`damage * 135L / 100L`, kẹp `int`-safe). | **Chú ý quan trọng (từ `#125`):** Nhân `135/100` chạy *bên trong* `Boss.injured()` tức là **SAU** khi các Boss tự giới hạn `MAX_RAW_DAMAGE` → Build 5 món vượt qua trần cap! |
| `DarkKingFu.java:44-45`, `VegitoUltraEgoBoss.java:49-50`, `UltimateHearts.java:52-53` | 3 Boss endgame duy nhất hiện gọi `applyThanHuyDietShieldBreak` và trừ `shieldHitsLeft` gấp **2 lần** khi mặc đủ 5 món. | Boss Tháp & Boss Bang Hội sẽ kế thừa chính pattern này. |
| **Khoảng trống hiện hữu** | `DrLychee.java`, `Hatchiyack.java`, `TrungUyThep.java`, và `boss/sieu_hang/SuperRank.java` **chưa** gọi `Boss.applyThanHuyDietShieldBreak` và tự override `injured()` nên mất luôn bonus `+35%` của 5 món. | Không tự ý gắn `+35%` lên `boss/sieu_hang/SuperRank.java` (đây là clone PvP!); cân nhắc chuẩn hóa cho `DrLychee`/`Hatchiyack` ở đợt bảo trì phó bản. |

---

## 3. Phase 0 — Danh Sách Bug Nền Tảng Bắt Buộc Sửa Trước Khi Triển Khai

> [!WARNING]
> **Ghi chú đính chính từ `ver-architect` (`#124`):** Báo cáo Wave 1 từng nghi ngờ `RedRibbonHQ.java:346-349` ép kiểu `long -> int` không kẹp trần. Kết quả kiểm chứng xác nhận **CẢ 4 nhánh map** (`RedRibbonHQ.java:348,360,372,384`) **ĐÃ** kẹp `Math.min(bossMaxHealth, 2000000000L)`. Đã loại mục này khỏi danh sách bug Phase 0.

| # | Mức độ | File & Dòng (Đã xác minh) | Lỗi hiện hành | Cách sửa chuẩn xác |
|---|---|---|---|---|
| P0-1 | **CRITICAL** | `src/matches/ThachDau.java:25-26,48,61-65` | **Trừ vàng 2 lần & âm quỹ**: `start()` trừ `goldThachDau` của cả 2 người chơi; `sendResult()` trừ `goldThachDau` của người thua **thêm lần nữa**; `reward()` chỉ trả `goldThachDau / 100 * 80` → người thắng lỗ `-0.2x`, người thua lỗ `-2x`. Không kiểm tra trần `LIMIT_GOLD`. | Chỉ trừ tiền cược **1 lần** ở `start()`; hoàn/thưởng trong `reward()` = `(long) goldThachDau * 180L / 100L` (thuế sàn 10% trên tổng pot `2x`), kẹp theo `inventory.LIMIT_GOLD` (hoặc quy đổi sang hộp/thỏi/ngọc nếu chạm trần). Xóa 2 dòng trừ tiền tại `:61-65`. |
| P0-2 | **CRITICAL** | `src/matches/dai_hoi_vo_thuat/SuperRank.java:34` | `Executors.newFixedThreadPool(1)` ép **mọi** trận Siêu Hạng chạy nối tiếp trên 1 thread duy nhất (trong `run()` có vòng lặp `while` + `sleep`). Trận thứ 2 bị treo hoàn toàn cho đến khi trận 1 kết thúc! | Chuyển sang **1 scheduler loop** duyệt toàn bộ `SuperRankManager.list` mỗi `250ms` (giống mô hình `WorldMartialArtsTournamentManager`) hoặc pool giới hạn `newFixedThreadPool(8)` kèm `try/finally` giải phóng zone. |
| P0-3 | **CRITICAL** | `src/matches/dai_hoi_vo_thuat/SuperRank.java:174-196` | `updateResults()` gọi `SuperRankService.loadPlayer()` (bọc `beardev.loadById()`) tạo bản sao offline thay vì cập nhật người chơi đang online → **mất đồng bộ RAM/DB**. Kiểm tra `getGem() > 0` trước khi `subGem(3)` (`:184`) và `subGem(2)` (`:187`) khiến **ngọc âm** khi người chơi chỉ có `1–2` ngọc! Đồng thời thiếu `sendMoney(winner)` ở `:187`. | Nếu `Client.gI().getPlayer(id) != null`, mutate trực tiếp object online (trong lock). Kiểm tra đúng ngưỡng phí (`>= 3` hoặc thống nhất `2` ngọc khi hết vé); gọi `Service.gI().sendMoney()` cho cả 2 phía nếu thay đổi tiền tệ; commit rank swap trong **1 transaction MySQL**. |
| P0-4 | **HIGH** | `src/matches/dai_hoi_vo_thuat/SuperRankService.java:63-67` | Kiểm tra `player.superRank.ticket <= 0 && getGem() < 1` **TRƯỚC** khi gọi `SuperRankDAO.loadData(player)` (`:67`). Lệch ngưỡng phí (`1` ngọc vào trận vs `3` ngọc trừ lúc thua). | Gọi `SuperRankDAO.loadData(player)` **trước** block validation; đồng bộ ngưỡng phí kiểm tra và khấu trừ qua 1 hằng số chung (`ConstSuperRank.FEE_GEM_NO_TICKET = 2`). |
| P0-5 | **HIGH** | `src/player/SuperRank.java:35-41,44-56` | Hàm `history()` comment dòng `removeFirst()` → danh sách lịch sử phình vô hạn gây phình RAM và cột `history` TEXT trong DB. Hàm `reward()` (`:44-56`) cộng `gem` trực tiếp mà không gọi `Service.gI().sendMoney(player)` và chạy ở `Player.java:644-646` nhưng không lưu `lastRewardTime` xuống DB ngay (nguy cơ nhận lặp nếu crash/rollback). | Giới hạn lịch sử tối đa `10` bản ghi gần nhất (`while (size() > 10) remove(0)`). Trong `reward()`: gọi `sendMoney(player)` + `SuperRankDAO.updateRewardTime(player.id, lastRewardTime)` nguyên tử (`UPDATE super_rank SET last_reward_time=? WHERE player_id=? AND DATE(FROM_UNIXTIME(last_reward_time/1000)) < CURDATE()`). |
| P0-6 | **HIGH** | `src/boss/sieu_hang/SuperRank.java:114-126` | **Reference aliasing**: gán trực tiếp `this.effectSkill = player.effectSkill`, `this.nPoint = player.nPoint`, `this.setClothes = player.setClothes`, `this.fusion = player.fusion` → clone Boss ghi đè trực tiếp trạng thái snapshot của `rivalPlayer`. | Clone/copy chỉ số thuần sang `NPoint`/`EffectSkill` mới cho Boss `Rival`, không chia sẻ tham chiếu object mutable. |
| P0-7 | **HIGH** | `src/clan/Clan.java:408-420,494-496` & `src/server/Manager.java:419-423` | `updateThongTinLeader()` (`:496`) ghi nhầm vào cột **`thanhTichBDKB`** thay vì `thongTinLeader`! `Clan.update()` (`:408-420`) hardcode `tops = "cc"` ghi đè dữ liệu mỗi lần lưu. `Manager.java:419-423` không load `thongTinLeader`, `thanhTichKhiGas`, `thanhTichCDRD` khi khởi động server. | Sửa SQL `:496` thành `UPDATE clan SET thongTinLeader = ? WHERE id = ? LIMIT 1`; bỏ hardcode `"cc"` ở `tops` (truyền JSON hợp lệ hoặc không đè cột trong `update()` thường); bổ sung load `thongTinLeader` vào `Manager.java`. |
| P0-8 | **HIGH** | `src/services/ClanService.java:173-206` | `clanDonate()` gán `peaCopy.itemOptions = pea.itemOptions` (`:191`, shared list ref — sửa 1 bên ảnh hưởng bên kia) và load `plReceive` offline qua `beardev.loadById()` ghi đè DB mà không khóa tránh người nhận vừa đăng nhập. | Deep-copy từng `ItemOption(io.optionTemplate.id, io.param)`. Nếu người nhận đang offline, ghi đậu vào bảng `player_reward_inbox` (thống nhất với Spec 04) thay vì `UPDATE` đè toàn bộ object `player`. |
| P0-9 | **MEDIUM** | `src/map/phoban/DestronGas.java:84` | `long bossMaxHealth = (15000000 * level);` thực hiện phép nhân kiểu **`int`** trước khi nới lên `long` (hiện an toàn ở `level <= 110` = `1.65B`, nhưng tràn `int` nếu mở cap lên `level >= 144`). | Đổi thành `15_000_000L * (long) level` và giữ `Math.min(..., 2_000_000_000L)`. |
| P0-10 | **MEDIUM** | `src/services_dungeon/DestronGasService.java:56-68`, `RedRibbonHQService.java:46-55`, `GiaiCuuMiNuongService.java:41-44` | Khóa lượt ngày của các phó bản bang chủ yếu giữ trên RAM (`ConcurrentHashMap` hoặc field `Clan` không persist đủ) → reset khi restart server giữa ngày. | Khi xây dựng `endless_tower_progress` và `clan_boss_contrib`, lưu **toàn bộ** `daily_runs`, `last_run_date`, `week_key` dưới MySQL. |

---

## 4. Hệ Thống 1: Tháp Vô Tận 100 Tầng (Endless Tower)

### 4.1 Kiến Trúc Tái Sử Dụng & Map Cấp Phát
- **Maps độc quyền:** `167, 169–173` (đã có `tile_map_data` & `item_bg_map_data` trên đĩa, không xung đột `198–199`):
  - `167`: Sảnh chờ / Cổng Tháp (hoặc vào thẳng từ NPC `Whis` / `GhiDanh`, gated bởi `EventManager.FEATURE_ENDLESS_TOWER`).
  - `169–172`: 4 biến thể tầng thường/modifier (xoay vòng theo `(floor - 1) / 10 % 4`).
  - `173`: Đấu trường Boss tầng `10, 20, ..., 100`.
- **Quản lý instance động:** Tái sử dụng pattern `ConcurrentHashMap<Integer, EndlessTowerInstance>` từ `src/services_dungeon/GiaiCuuMiNuongService.java:41-44` thay vì nhân bản tĩnh `AVAILABLE = 50` như `DestronGas`/`BanDoKhoBau`. Mỗi run cấp phát `Zone` riêng từ pool map template tương ứng.
- **BossIDs:** `-970` (`TOWER_BOSS_10`) đến `-979` (`TOWER_BOSS_100`), `BossType.TOWER_ENDLESS`. Kế thừa `Boss.java:697-725` để tự động hưởng cơ chế `Set Thần Hủy Diệt (251–254)`.
- **NPC vào Tháp:** Mở rộng `src/npc_list/Whis.java` (vốn đã tích hợp sẵn gating `FEATURE_NEW_MAPS_193_200` và `FEATURE_DAI_THIEN_SU`).

### 4.2 Chế Độ Chơi, Chu Kỳ Reset & Checkpoint
- **Solo (1 người)** & **Party (tối đa 4 người, ưu tiên cùng bang hoặc tổ đội cố định khi vào)**. Bảng xếp hạng tách biệt hoàn toàn: `mode = 0` (Solo) và `mode = 1` (Party).
- **Lượt chơi/ngày:** `3` lượt miễn phí/ngày (`daily_runs`), mua thêm tối đa `2` lượt/ngày (sink vàng/ngọc vừa phải). Không hoàn vé sau khi wave 1 đã spawn.
- **Reset tuần:** Thứ Hai `00:00` GMT+7 (`week_key = YYYY-Www`, ví dụ `2026-W52`).
  - Reset toàn bộ thưởng qua mốc tầng (`claimed_milestones`).
  - Hỗ trợ **Checkpoint Skip**: người chơi tuần trước đạt tầng `M` được phép nhảy thẳng đến `max(1, ((M / 10) - 1) * 10)` và nhận thưởng tầng bỏ qua (trừ phần đua top `clear_ms`).

### 4.3 Công Thức Scaling `int`-Safe (`<= 2,100,000,000`) & Hiệu Chỉnh Timer `240s`
Mọi phép tính **bắt buộc dùng `long`**, sau đó kẹp trần an toàn trước khi ép sang `int`:

```java
// Tầng thường / Wave (F = 1..100, F % 10 != 0)
double partyMult = 1.0 + 0.35 * (partySize - 1); // 1p=1.00, 2p=1.35, 3p=1.70, 4p=2.05
long mobHp   = Math.min((long) (250_000L * F * (1 + (F / 20)) * partyMult), 400_000_000L);
long mobDame = Math.min(15_000L * F * (1 + (F / 25)), 25_000_000L);

// Tầng Boss (F = 10, 20, ..., 100) — tuyệt đối <= 2_050_000_000 (an toàn dưới INT_MAX = 2_147_483_647)
long bossHp = Math.min(BOSS_HP_TABLE[F / 10 - 1], 2_100_000_000L); // tối đa 2.05B ở F100
long bossRawHitCap = (F >= 70) ? 6_000_000L : 0L; // chặn one-shot skip phase ở F70+
```

> [!IMPORTANT]
> **Điều chỉnh cân bằng từ mô phỏng `sim-economy` (`#125`):**
> Với timer `180s` bản nháp ban đầu, ngay cả **Build D (`Set Thần Hủy Diệt 5p`)** solo F100 mất **`204.5s`** — **vượt timer `24.5s`!** Do đó Spec 01 chốt **tăng timer Tầng Boss (`F % 10 == 0`) lên `240s`** (tầng thường giữ `180s`). Tùy chọn tinh chỉnh mềm nếu muốn thời lượng nhanh hơn: hạ `boss_def_pct` F80–F100 từ `45% → 35%` **hoặc** nâng `bossRawHitCap` F70+ từ `6M → 7.5M`.

#### Bảng Scaling & TTK Mô Phỏng Tháp Vô Tận (`hits/s = 2.0`, Seed `20261225`, nguồn `#125`)

| Tầng | Boss HP | Def% | Né% | Khiên (Hits) | Build A (Classic) | Build B (Kaio/Nail/CadicM) | Build C (THD 4p) | Build D (THD 5p) | Ghi chú cân bằng |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| **10** | `25M` | 9% | 0% | 0 | 13.0s | 4.0s | 2.5s | 2.0s | Nhập môn |
| **20** | `60M` | 13% | 0% | 0 | 32.5s | 9.5s | 5.5s | 4.0s | |
| **30** | `120M` | 17% | 0% | 0 | 67.5s | 19.5s | 11.0s | 8.0s | |
| **40** | `220M` | 21% | 0% | 0 | 129.5s | 37.0s | 21.0s | 15.5s | |
| **50** | `380M` | 25% | 15% | 15 | 282.5s | 84.5s | 43.0s | 29.5s | Mở khóa Khiên + Né (`4p` vượt trội) |
| **60** | `600M` | 29% | 15% | 20 | 469.5s | 139.0s | 70.0s | 48.5s | Ngưỡng check Party / SKH |
| **70** | `900M` | 33% | 15% | 25 | 744.0s | 218.5s | 109.0s | 76.5s | Bật `MAX_RAW_DAMAGE = 6M` |
| **80** | `1.25B` | 37% | 25% | 50 (2×25) | 1,240.5s | 361.5s | 158.0s | 106.5s | 2 phase khiên (70% & 35% HP) |
| **90** | `1.65B` | 41% | 25% | 60 (2×30) | 1,747.5s | 508.5s | 222.0s | 152.0s | Khuyến nghị Party 2–4 với Build B/C |
| **100** | `2.05B` | 45% | 25% | 70 (2×35) | 2,328.0s | 676.5s | 294.5s | **204.5s** | **Vừa khít timer `240s` cho Solo Build D** |

#### Tham chiếu Apples-to-Apples 4 Boss Endgame Hiện Hữu (`base hit = 2.2M`, `crit 40%`, nguồn `#125`)

| Boss | HP | `MAX_RAW` Cap | Build A | Build B | Build C (4p) | Build D (5p) | D vs C | D vs B |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `DarkKingFu` | `2.0B` | Không | 367.0s | 191.0s | 221.0s | 138.5s | **-37.3%** | -27.5% |
| `UltimateHearts` | `1.8B` | `4.0M` | 334.0s | 235.5s | 235.5s | 166.0s | **-29.5%** | -29.5% |
| `VegitoUltraEgoBoss` | `2.1B` | `4.5M` | 390.0s | 246.0s | 246.0s | 176.0s | **-28.5%** | -28.5% |
| `GogetaUIEgoBoss` | `2.0B` | `4.5M` | 412.5s | 256.5s | 222.5s | 165.0s | **-25.8%** | -35.7% |

> **Insight thiết kế:** Trên `UltimateHearts` & `VegitoUltraEgoBoss`, Build B hòa Build C (4p) do Boss không có né và `MAX_RAW_DAMAGE` kẹp luôn `+25% tlSDCM` của 4p. Riêng trên Tháp F50–F100, việc giữ **né `15%–25%`** giúp cả mốc **4p (`ignoreDodge`)** lẫn **5p (`+35%` sau cap, phá khiên x2, xuyên 50% khiên)** đều có giá trị tăng tiến rõ rệt — đúng ý đồ progression SKH mà không khóa cứng Build B/C khi đi Party.

### 4.4 Biến Số Tầng Xoay Vòng Theo Tuần (Weekly Floor Modifiers)
Mỗi cụm 10 tầng nhận 1 modifier xác định theo `hash(week_key, bracket)`:

| `modId` | Tên Modifier | Hiệu ứng Server-side | Tương tác meta / Khắc chế |
|---:|---|---|---|
| `1` | **Bão Từ** | Mỗi 8s giật sét vùng 120px ngẫu nhiên gây `15% hpMax` dmg | Di chuyển né vùng nổ |
| `2` | **Hút Máu** | Boss hồi `2% hpMax` nếu mục tiêu đứng yên `> 3s` | Chống đứng AFK auto-click |
| `3` | **Vỏ Giáp Kim Cương** | Giảm `30%` sát thương đòn không chí mạng | Tôn vinh set crit (`Kaio`, `THD 2/4p`) |
| `4` | **Hắc Hóa** | Toàn bộ quái/boss thêm `+15%` né đòn | `THD 4p` bỏ qua né tỏa sáng |
| `5` | **Chạy Đua** | Giảm timer `25%` (`135s` thường / `180s` Boss), thưởng **`+50%` mảnh đổi đồ** | Tối ưu tốc độ clear cho whale/party |

### 4.5 Phần Thưởng Tuần (Đã Mô Phỏng Trong `#125`)
Tổng phần thưởng full-clear **F1–100 / tuần**: **`11,500` Honor Coins**, **`1,120` Gems**, **`284` Shards**, **`1.06B` Gold** (chặn trần `30M`/tầng Boss để tránh lạm phát vàng theo mô phỏng `S2b`).
- Honor Coins dùng đổi vật phẩm cosmetic/hiệu ứng/mảnh BT4/ĐTS tại shop chuyên dụng (gắn kết với Spec 02 & 04).

### 4.6 Giao Thức `cmd 120 sub 6` (HUD Tháp Vô Tận — Khớp `#119`)
```text
Direction: S -> C
Framing:   Standard 2-byte length header (Message 120)
Payload:   [byte sub=6][byte schemaVer=1]
           [bool active]
           [short floor (1..100)]
           [short timerRemainSec]
           [short bossHpPct (-1 if non-boss, 0..100 if boss)]
           [byte modifierCount] × { [byte modId][short modParam] }
           [byte flags]  // bit0=party, bit1=paused, bit2=bossFloor, bit3=cleared
Cadence:   Gửi khi bắt đầu tầng, qua tầng, mỗi 1s (hoặc 5s delta) khi đang trong Tháp, và khi thoát.
Compat:    Client cũ (Unity e4b0f75c3 / J2ME 6a6a2bf6b) bỏ qua an toàn theo frame isolation.
           Khi active && chưa có client mới, server fallback dùng ItemTimeService.sendTextTime.
```

### 4.7 DB Schema — Tháp Vô Tận
```sql
CREATE TABLE IF NOT EXISTS `endless_tower_progress` (
  `player_id`         INT NOT NULL,
  `week_key`          VARCHAR(10) NOT NULL,
  `solo_max_floor`    SMALLINT NOT NULL DEFAULT 0,
  `solo_best_ms`      INT NOT NULL DEFAULT 0,
  `party_max_floor`   SMALLINT NOT NULL DEFAULT 0,
  `party_best_ms`     INT NOT NULL DEFAULT 0,
  `daily_runs`        TINYINT NOT NULL DEFAULT 0,
  `last_run_date`     DATE NULL,
  `claimed_milestones` VARCHAR(128) NOT NULL DEFAULT '',
  PRIMARY KEY (`player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `endless_tower_leaderboard` (
  `id`         INT NOT NULL AUTO_INCREMENT,
  `week_key`   VARCHAR(10) NOT NULL,
  `mode`       TINYINT NOT NULL COMMENT '0=Solo, 1=Party',
  `player_id`  INT NOT NULL,
  `clan_id`    INT NOT NULL DEFAULT -1,
  `floor`      SMALLINT NOT NULL,
  `clear_ms`   INT NOT NULL,
  `updated_at` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_week_mode_pl` (`week_key`, `mode`, `player_id`),
  KEY `idx_rank` (`week_key`, `mode`, `floor` DESC, `clear_ms` ASC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 4.8 Chống Gian Lận / Anti-Exploit (Tháp Vô Tận)
- Mọi spawn wave/boss và đếm quái đều server-authoritative bên trong `EndlessTowerInstance`.
- Cấm dịch chuyển/nhảy khu/theo dõi bạn bè vào zone đang diễn ra nếu `player.towerInstanceId != zone.towerInstanceId`.
- Chụp cứng danh sách Party lúc vào cửa (cấm mời carry giữa tầng hoặc kick trước khi mở rương).
- Chặn hiệu ứng `idNRNM != -1` và thú triệu hồi ngoài phạm vi; giới hạn `bossRawHitCap = 6M` từ F70+ để không thể skip phase bằng bug sát thương.
- Mọi tiêu thụ `daily_runs` và phát `claimed_milestones` đều ghi MySQL atomic.

---

## 5. Hệ Thống 2: Bang Chiến Liên Kênh & Boss Bang Hội 7 Ngày

### 5.1 Bang Chiến Liên Kênh (`FEATURE_CLAN_WAR`)
- **Maps độc quyền:** **`186, 187, 188`** tương ứng 3 Lãnh Địa: *Lãnh Địa Trái Đất (`186`)*, *Lãnh Địa Namếc (`187`)*, *Lãnh Địa Xayda (`188`)*.
- **Cơ chế Liên Kênh (Cross-Channel):** Toàn bộ người chơi từ mọi kênh/khu đi qua NPC đều vào **1 `Zone` chiến trường duy nhất** trên mỗi map lãnh địa → triệt tiêu chiến thuật "né kèo sang kênh vắng".
- **Lịch thi đấu:** Thứ 3 / Thứ 5 / Chủ Nhật lúc **`21:15 – 22:00`** (tránh trùng khung giờ `BlackBallWar` `20:00–21:00` trong `BlackBallWar.java:36-45`). Cấu hình linh hoạt qua `event_config.properties`.
- **Tái sử dụng mã nguồn:**
  - `src/services_dungeon/BlackBallWarService.java:49-125`: tái dùng tự động gán cờ cùng màu theo `player.clan.equals(pl.clan)` và logic rơi/giữ cờ (`TIME_CAN_PICK_BLACK_BALL_AFTER_DROP`).
  - `src/clan/Clan.java` & `src/services/ClanService.java` (sau khi vá Phase 0 P0-7 & P0-8).
- **Cách tính điểm lãnh địa:**
  - Chiếm giữ Cột Cờ / Tế Đàn: `+10 điểm / 5 giây` giữ liên tục.
  - Hạ gục đối phương (PK): `+5 điểm / kill` (áp dụng cooldown `30s` chống farm trên cùng cặp `(attacker, victim)`).
  - Hạ Boss Hộ Vệ Lãnh Địa (`BossID.WAR_GUARDIAN = -987`): `+100 điểm` cho bang last-hit **hoặc** bang gây tổng sát thương cao nhất (khuyến nghị **chia `60` sát thương cao nhất + `40` last-hit** để công bằng).
- **Quyền lợi chiếm đóng (7 ngày):** Bang thắng giữ lãnh địa hưởng:
  - Buff toàn bang (thành viên `joinTime >= 48h`): **`+5% TNSM`**, **`+5% vàng rơi`** (sau khi nối hook `tlGold`), hiển thị tên bang chiếm đóng tại NPC lãnh địa & Web Guild Hub (Spec 04).
  - Thuế lãnh địa mỗi ngày cộng vào `clan.treasury_gold` (chỉ Bang chủ phân phối bằng lệnh có audit log).
  - Danh hiệu **`data_badges #29`** cho Bang chủ / top đóng góp bang quán quân.

### 5.2 Boss Bang Hội 7 Ngày (`FEATURE_GUILD_BOSS`)
- **Tái sử dụng:** Kiến trúc instance riêng từng bang từ `GiaiCuuMiNuongService.java:65-101` + `Boss.java:697-725` (`Set Thần Hủy Diệt` hỗ trợ phá khiên).
- **BossIDs:** `-980..-986` (`GUILD_BOSS_STAGE_1` .. `GUILD_BOSS_STAGE_7`), `BossType.GUILD_BOSS`.
- **Cơ chế Máu Nhiều Thanh (Multi-Bar `int`-Safe):**
  - Toàn bộ tuần (`week_key` T2–CN) cả bang cùng bào 1 Boss tiến hóa qua 7 giai đoạn (`stage = 1..7`).
  - Tổng HP thực tế lưu dạng `BIGINT` (`total_hp` lên tới **`20,000,000,000` = `20B`**), nhưng entity Boss sống luôn giữ HP mỗi thanh **`<= 2,000,000,000`** (`int`-safe tuyệt đối!):
    ```text
    remainingTotalHp = (long) current_bar_hp + (long) phases_left * 2_000_000_000L
    Khi current_bar_hp <= 0 và phases_left > 0:
        phases_left--
        current_bar_hp = 2_000_000_000
        triggerPhaseShift() // kích hoạt khiên 25 hit để SKH 5p phát huy tác dụng
    ```
- **Giới hạn tham gia & đóng góp:** Mỗi thành viên đánh tối đa `2` lượt/ngày (`120s`/lượt), ghi tích lũy `damage_dealt` vào DB. Nhận rương tổng kết tuần yêu cầu đóng góp **`>= 1%` tổng sát thương bang HOẶC `>= 50M` dmg** (loại bỏ ăn bám AFK).
- **Thưởng:** Rương ngày (Honor/Mảnh/Nguyên liệu) + Rương Xếp Hạng Bang tuần (điểm EXP nâng `Clan.level` / `maxMember`, vật phẩm BT4/ĐTS số lượng kiểm soát theo chuẩn kinh tế `S2b`, huy hiệu **`data_badges #29`** cho Top bang).

### 5.3 DB Schema — Bang Chiến & Boss Bang Hội
```sql
ALTER TABLE `clan`
  ADD COLUMN `war_points` INT NOT NULL DEFAULT 0,
  ADD COLUMN `treasury_gold` BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN `last_war_territory` TINYINT NOT NULL DEFAULT -1;

CREATE TABLE IF NOT EXISTS `clan_territory` (
  `territory_id`  TINYINT NOT NULL COMMENT '0=TraiDat(186), 1=Namec(187), 2=Xayda(188)',
  `owner_clan_id` INT NOT NULL DEFAULT -1,
  `captured_at`   BIGINT NOT NULL DEFAULT 0,
  `season_key`    VARCHAR(10) NOT NULL,
  PRIMARY KEY (`territory_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `clan_war_log` (
  `id`           INT NOT NULL AUTO_INCREMENT,
  `season_key`   VARCHAR(10) NOT NULL,
  `territory_id` TINYINT NOT NULL,
  `clan_id`      INT NOT NULL,
  `score`        INT NOT NULL DEFAULT 0,
  `kills`        INT NOT NULL DEFAULT 0,
  `updated_at`   BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_war` (`season_key`, `territory_id`, `clan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `clan_boss_state` (
  `clan_id`         INT NOT NULL,
  `week_key`        VARCHAR(10) NOT NULL,
  `stage`           TINYINT NOT NULL DEFAULT 1,
  `phases_left`     INT NOT NULL DEFAULT 9,
  `current_bar_hp`  INT NOT NULL DEFAULT 2000000000,
  `total_dmg_dealt` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`clan_id`, `week_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `clan_boss_contrib` (
  `clan_id`        INT NOT NULL,
  `week_key`       VARCHAR(10) NOT NULL,
  `player_id`      INT NOT NULL,
  `damage_dealt`   BIGINT NOT NULL DEFAULT 0,
  `hits`           INT NOT NULL DEFAULT 0,
  `daily_runs`     TINYINT NOT NULL DEFAULT 0,
  `last_run_date`  DATE NULL,
  `claimed_weekly` TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`clan_id`, `week_key`, `player_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 5.4 Chống Gian Lận / Anti-Exploit (Bang Hội)
- **Chống nhảy bang (Guild hopping):** Yêu cầu `player.clanMember.getNumDateFromJoinTimeToToday() >= 2` (tái dùng chuẩn sẵn có tại `DestronGasService.java:46`, `SnakeWayService.java:49`). Khóa `player_id + week_key` (đã nhận thưởng Boss tuần ở bang cũ thì không nhận lặp ở bang mới).
- **Chống nuôi điểm PK (Alt-feeding):** Cùng cặp `(attacker_id, victim_id)` được `0` điểm trong `30s` và tối đa `3` lần tính điểm/trận; chặn cộng điểm PK giữa 2 tài khoản cùng IP/subnet `/24`.
- **An toàn crash/restart:** Cộng dồn sát thương Guild Boss nguyên tử (`UPDATE clan_boss_state SET total_dmg_dealt = total_dmg_dealt + ?`) mỗi `15s` và khi kết thúc lượt/Boss chết.

---

## 6. Hệ Thống 3: Đấu Trường Rank Mùa Giải (Siêu Hạng 2.0)

### 6.1 Định Hướng Kiến Trúc
- **Vị trí:** Tái sử dụng map `113` (Siêu Hạng hiện tại), bổ sung chế độ **Đấu Rank Mùa Giải (ELO)** riêng biệt sau menu NPC, điều khiển bởi cờ **`EventManager.FEATURE_SEASONAL_PVP`**.
- **Không cần `BossID` mới:** Tái dùng `boss/sieu_hang/Rival.java` (sau khi sửa triệt để P0-2, P0-3, P0-4, P0-5, P0-6!).
- **Chu kỳ mùa:** `30` ngày / mùa (`season_key = YYYY-MM`).

### 6.2 Hệ Thống ELO, Hạng & Soft Reset
- **ELO khởi điểm:** `1000`.
- **Công thức cập nhật Elo:**
  ```text
  E_win = 1 / (1 + 10^((R_lose - R_win) / 400))
  delta = round(K * (1 - E_win))
  K = 32 (ELO < 1400) | 24 (1400 <= ELO < 1800) | 16 (ELO >= 1800)
  ```
- **7 Bậc Rank:**

| Bậc Rank | Ngưỡng ELO | Danh hiệu / Huy hiệu (`data_badges`) |
|---|---|---|
| **Đồng** | `< 1200` | — |
| **Bạc** | `1200–1399` | — |
| **Vàng** | `1400–1599` | — |
| **Bạch Kim** | `1600–1799` | — |
| **Kim Cương** | `1800–2099` | **`#25`** (Chiến Binh Kim Cương) |
| **Cao Thủ** | `2100+` (Top 50) | **`#26`** (Cao Thủ Mùa Giải) |
| **Vô Địch** | Top 1–3 Server | **`#27`** (Độc Cô Cầu Bại) |

- **Soft Reset đầu mùa:** `newElo = 1000 + (oldElo - 1000) / 2`.
- **Inactivity Decay:** Người chơi `ELO >= 1800` không đánh trận ranked nào trong `7` ngày bị trừ `-25 ELO / tuần`.

### 6.3 Phần Thưởng Tuần & Mùa Giải (Chống Lạm Phát Vàng)
- **Thưởng tuần:** Rương bậc hạng phát **Honor Coins + Ngọc số lượng kiểm soát + Mảnh SKH/ĐTS** (không bơm vàng thuần vào kinh tế, đồng bộ mô phỏng `S2b`).
- **Thưởng cuối mùa:** Huy hiệu mùa (`data_badges #25–#27`), cải trang/aura độc quyền theo mùa, gem cố định Top 100.

### 6.4 Cân Bằng Meta SKH Trong PvP (PvP vs PvE Split)
> **Vấn đề thực tế:** Trong `boss/sieu_hang/SuperRank.java`, `Set Thần Hủy Diệt (251–254)` vẫn hưởng nguyên `+25% tlDameCrit`, `+25 tlSDCM`, `+5% crit` từ `NPoint.java:1138-1144,1308-1310`, dẫn đến tình trạng burst 1-shot không kịp phản ứng.

Áp dụng **luật PvP-only** bên trong map `113` (Siêu Hạng 2.0) và map `186–188` (Bang Chiến) — **giữ nguyên 100% sức mạnh PvE**:
1. **Cắt 50% hiệu quả crit bonus của `thanHuyDiet`:** `tlSDCM` & `tlDameCrit` cộng thêm từ `thanHuyDiet` giảm còn `+12%` (4p) / `+7%` (2p) thay vì `+25%` / `+15%`.
2. **Trần sát thương 1 đòn (TTK Floor):** Giới hạn `damage <= 25% * defender.nPoint.hpMax` mỗi hit (chặn đứng one-shot bất kể build).
3. **Điều tiết Đậu Thần:** Trong `boss/sieu_hang/SuperRank.java:67`, tăng hồi chiêu `eatPea` từ **`5s → 10s`**, giới hạn tối đa **`3` đậu / trận** cho cả người chơi lẫn Rival AI.
4. **Khắc chế kéo–búa–bao:** Các set tank/khống chế (`nappa`, `giamSatThuong`, `worldcup`) giữ trọn chỉ số thủ/giảm sát thương trong PvP để đối trọng với build crit.

### 6.5 Chống Win-Trading & DB Schema
- **Matchmaking server-side:** Chỉ ghép đối thủ trong dải **`±200 ELO`** (hoặc `±10` hạng trong Top 50). Cấm tự chọn đối thủ đích danh trong Top 100 để farm ELO.
- **Giới hạn cặp đấu:** Cùng cặp `(p1, p2)` trận thứ 2 trong ngày chỉ nhận **`50% ELO`**, từ trận thứ 3 nhận **`0 ELO`**.
- **Chặn cùng IP / thiết bị:** Hai tài khoản cùng IP hoặc device fingerprint nhận `0 ELO`.
- **Phát hiện dàn xếp:** Trận kết thúc `< 8s` hoặc bên thua gây `0` dmg sẽ tự gắn `flagged = 1` trong `pvp_match_log`; chạm `3` cờ/ngày tạm khóa cộng ELO và bắn cảnh báo qua `OpsAlertNotifier` (Spec 04).

```sql
CREATE TABLE IF NOT EXISTS `pvp_season_stats` (
  `season_key`         VARCHAR(7) NOT NULL COMMENT 'YYYY-MM',
  `player_id`          INT NOT NULL,
  `elo`                INT NOT NULL DEFAULT 1000,
  `peak_elo`           INT NOT NULL DEFAULT 1000,
  `wins`               INT NOT NULL DEFAULT 0,
  `losses`             INT NOT NULL DEFAULT 0,
  `streak`             INT NOT NULL DEFAULT 0,
  `matches_today`      TINYINT NOT NULL DEFAULT 0,
  `last_match_date`    DATE NULL,
  `last_ranked_at`     BIGINT NOT NULL DEFAULT 0,
  `claimed_weekly_key` VARCHAR(10) NOT NULL DEFAULT '',
  `claimed_season`     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`season_key`, `player_id`),
  KEY `idx_elo` (`season_key`, `elo` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `pvp_match_log` (
  `id`               BIGINT NOT NULL AUTO_INCREMENT,
  `season_key`       VARCHAR(7) NOT NULL,
  `winner_id`        INT NOT NULL,
  `loser_id`         INT NOT NULL,
  `winner_elo_delta` INT NOT NULL,
  `loser_elo_delta`  INT NOT NULL,
  `duration_ms`      INT NOT NULL,
  `winner_ip`        VARCHAR(45) NOT NULL DEFAULT '',
  `loser_ip`         VARCHAR(45) NOT NULL DEFAULT '',
  `flagged`          TINYINT NOT NULL DEFAULT 0,
  `created_at`       BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_pair_time` (`winner_id`, `loser_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

---

## 7. Lộ Trình Rollout Theo Giai Đoạn & Cờ Live `FEATURE_*`

| Giai đoạn | Tính năng | Cờ Live (`EventManager`) | Client Build? | Phụ thuộc bắt buộc |
|---|---|---|---|---|
| **Phase 0** | Vá 10 bug nền (`P0-1..P0-10`) + `Whis.java:35` + re-apply `sprint5_expansion_all.sql` | — | **Không** | — |
| **Phase 1** | **Đấu Trường Rank Mùa Giải (Siêu Hạng 2.0)** trên map `113` | `FEATURE_SEASONAL_PVP` | **Không (Zero-Rebuild)** | P0-2, P0-3, P0-4, P0-5, P0-6 |
| **Phase 2** | **Boss Bang Hội 7 Ngày** (instance bang riêng, Multi-Bar `2B` HP) | `FEATURE_GUILD_BOSS` | **Không (Zero-Rebuild)** | P0-7, P0-8, P0-10 |
| **Phase 3** | **Tháp Vô Tận 100 Tầng** (Solo & Party, maps `167, 169–173`, timer Boss `240s`) | `FEATURE_ENDLESS_TOWER` | Zero-Rebuild trước (`ItemTimeService`); FE sau (`cmd 120 sub 6`) | `map_template` `167, 169–173` + `BossID -970..-979` |
| **Phase 4** | **Bang Chiến Liên Kênh** (3 lãnh địa maps `186–188`, liên kết Web Guild Hub) | `FEATURE_CLAN_WAR` | **Không** (tùy chọn `Xmap` `.bytes` sau) | P0-7, `BlackBallWarService` hook, hook `tlGold` (Spec 02) |

---

## 8. Checklist Triển Khai Java & SQL Chi Tiết

### 8.1 SQL Migration (`scripts/sprint6_endgame_clan_tower_pvp.sql`)
- [ ] Re-apply `scripts/sprint5_expansion_all.sql` (section 3) & đồng bộ tile maps `193, 195, 196` vào `New/data/map/tile_map_data/`.
- [ ] Tạo 8 bảng mới: `endless_tower_progress`, `endless_tower_leaderboard`, `clan_territory`, `clan_war_log`, `clan_boss_state`, `clan_boss_contrib`, `pvp_season_stats`, `pvp_match_log`.
- [ ] `ALTER TABLE clan` thêm `war_points`, `treasury_gold`, `last_war_territory`.
- [ ] Seed `data_badges` tường minh `id = 25, 26, 27, 29` (không đụng `#28` của Spec 02!).
- [ ] Seed `map_template` `186, 187, 188` (dùng `tile_id`/`bg_id` sẵn có); cấu hình `167, 169–173` cho Tháp Vô Tận.

### 8.2 Java Patch Phase 0 (Prerequisite)
- [ ] `src/matches/ThachDau.java` — sửa double-deduct & công thức `reward()` + check `LIMIT_GOLD`.
- [ ] `src/matches/dai_hoi_vo_thuat/SuperRank.java` — bỏ `newFixedThreadPool(1)`, sửa `updateResults()` online-safe + fee check + `sendMoney()`.
- [ ] `src/matches/dai_hoi_vo_thuat/SuperRankService.java` — chuyển `SuperRankDAO.loadData(player)` lên trước block kiểm tra vé/ngọc.
- [ ] `src/player/SuperRank.java` — giới hạn `history` tối đa `10`, thêm `sendMoney()` + lưu DB `lastRewardTime`.
- [ ] `src/boss/sieu_hang/SuperRank.java` — bỏ aliasing `nPoint`/`effectSkill`/`setClothes`/`fusion`, thêm PvP cap `25% hpMax` & `eatPea` `10s`/max 3.
- [ ] `src/clan/Clan.java` — sửa `updateThongTinLeader()`, bỏ hardcode `tops = "cc"`.
- [ ] `src/server/Manager.java` — load thêm `thongTinLeader`, `war_points`, `treasury_gold`, `last_war_territory`.
- [ ] `src/services/ClanService.java` — deep-copy `itemOptions` trong `clanDonate()`.
- [ ] `src/map/phoban/DestronGas.java:84` — đổi sang `15_000_000L * (long) level`.
- [ ] `src/npc_list/Whis.java:35` — sửa `FALLBACK_EFFECT_KE_PHA_NGUC_TU = 230`.

### 8.3 Java Module Mới & Live Flags
- [ ] `src/event/EventManager.java` — thêm 4 cờ `FEATURE_ENDLESS_TOWER`, `FEATURE_CLAN_WAR`, `FEATURE_GUILD_BOSS`, `FEATURE_SEASONAL_PVP` (cập nhật `load()`/`save()`/`event_config.properties` & Web Admin sync ở Spec 04).
- [ ] `src/consts/BossType.java` — thêm `TOWER_ENDLESS`, `GUILD_BOSS`, `CLAN_WAR_GUARDIAN`.
- [ ] `src/boss/BossID.java` — khai báo `-970..-979`, `-980..-986`, `-987`.
- [ ] `src/services_dungeon/EndlessTowerService.java` + `src/map/phoban/EndlessTowerInstance.java` + `src/boss/tower/TowerBoss.java`.
- [ ] `src/services_dungeon/ClanWarService.java` + `src/services_dungeon/GuildBossService.java` + `src/boss/guild/GuildBoss.java`.
- [ ] `src/matches/dai_hoi_vo_thuat/SeasonalPvPService.java` + `src/database/SeasonalPvPDAO.java`.
- [ ] `src/services/Service.java` — thêm helper `sendEndlessTowerHud(Player, ...)` gửi `cmd 120 sub 6` (gating bởi `FEATURE_CMD120_EXT`).
