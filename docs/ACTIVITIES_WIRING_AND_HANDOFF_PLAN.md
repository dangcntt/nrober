# Kế Hoạch Triển Khai FE (Unity / J2ME) Cho 16 Hoạt Động Bài `#131` & Kiểm Toán Đủ Bộ Icon

> **Cập nhật:** 25/12/2026 — BE đã nối dây toàn bộ 16 mục trong bài `#131` ([post_131_big_update_features_guide.sql](../scripts/post_131_big_update_features_guide.sql)) vào menu NPC thực tế và hook gameplay cốt lõi qua **`src/services/ActivitiesHubService.java`** (`main @ c635536f3`).

---

## 1. Kiểm Toán Đủ Bộ Icon (`x1 / x2 / x3 / x4`) & Dữ Liệu Map

- **Icon vật phẩm: `74/74` icon duy nhất trên toàn bộ 27 file SQL đã có ĐỦ 4/4 độ phân giải `x1 / x2 / x3 / x4`** trong git `HEAD:data/icon/` và trên đĩa `New/data/icon/` (**`0` file thiếu**).
- **2 Custom Icon thiết kế mới đã xác minh đủ `x1–x4` (RGBA nền trong suốt):**

| Icon ID | Vật phẩm | `x1` | `x2` | `x3` | `x4` | Trạng thái |
|:---:|---|:---:|:---:|:---:|:---:|:---:|
| **`29320`** | Túi Ngọc Rồng Băng (`#1895`) | `1,304 B` | `4,540 B` | `8,993 B` | `15,526 B` | ĐỦ 4/4 |
| **`29321`** | Giáp Tập Luyện Cấp 6 (`#1904` — diện mạo mới) | `1,406 B` (`22×22`) | `4,372 B` (`44×44`) | `8,463 B` (`66×66`) | `13,688 B` (`88×88`) | ĐỦ 4/4 |

- **56/56 vật phẩm mới Sprint 6–9** (`1905–1929`, `1964–1989`, `1994–1997`) và Sprint 5 (`1930–1932`, `1940–1960`, `1990–1993`): **ĐỦ 4/4** độ phân giải `x1 / x2 / x3 / x4`.
- **Phiên bản dữ liệu BE hiện tại:** `vsData=14, vsMap=7, vsSkill=1, vsItem=21, vsRes=1`.
- **Tile map Bang Chiến (`186, 187, 188`):** đã đồng bộ đủ trên cả `data/map/tile_map_data/` và `New/data/map/tile_map_data/` (`185/185` parity).

---

## 2. Ma Trận 16 Hoạt Động Bài `#131` (Menu NPC & Hook Đã Nối)

| # | Hoạt động | Đường dẫn NPC cho người chơi | Service & Hook BE đã nối |
|---|---|---|---|
| 0 | Set SKH Thần Hủy Diệt · Giáp Cấp 6 (`+60%`, icon `29321`) · Shop Chi Chi | Bulma TL (Map `102`), Chi Chi (Map `5`) | `NangGiapCap6`, `ItemService` (`1904 -> 60%`), `fix_chichi_shop_combined.sql` |
| 1 | Tháp Vô Tận 100 Tầng | **Santa → Hoạt động & Quà mới → Phó Bản & Boss Mới → Tháp Vô Tận** *(hoặc Quy Lão Kame → Câu cá & Hoạt động)* | `EndlessTowerService`, hook `Mob.java` & `Boss.java` → `completeCurrentFloor` + `D_DUNGEON_1` |
| 2 | Hộ Chiếu Chiến Binh 30 Ngày | **Santa → Hộ Chiếu & Chợ Đen → Hộ Chiếu Chiến Binh** + Web `/ho-chieu.php` | `BattlePassService`, hook `Mob.java` (`SRC_MOB_DAILY`), `Boss.java` (`SRC_BOSS_ENDGAME`), `UseItem.java` (`1997`, `1994–1996`) |
| 3 | Điểm Danh · NV Ngày · Vòng Quay · Hộp Thư | **Santa → Hộp Thư & Quà Mỗi Ngày** + Web `/retention.php` | `RewardInboxDAO`, `DailyRetentionService`, hook `D_MOB_500`, `W_BOSS_1`, `W_PVP_5`, `Client.put` nhắc quà chờ |
| 4 | Bảo Hiểm SKH (`251–254`) | **Bà Hạt Mít (Map 5) → Rèn nhanh & SKH** + mở Capsule SKH / Vé Tặng Ngọc | `ItemService.OpenSKH` & `OpenVeTangNgoc` → `SkhPityService.rollSkhOption251`, menu đổi 25 mảnh |
| 5 | Radar Boss & Trang Bang Hội | Web `/radar-boss.php`, `/bang-hoi.php` | API + trang web + `FEATURE_BOSS_RADAR` |
| 6 | Siêu Hạng Mùa Giải (ELO) | **Santa → Đấu Trường & Giải Trí → Siêu Hạng Mùa Giải** | `SuperRank.updateResults` → `SeasonalPvpService.recordMatchResult` + `W_PVP_5` |
| 7 | Boss Bang Hội 7 Tầng | **Santa → Phó Bản & Boss Mới → Boss Bang Hội** | `GuildBossService.startRun` & `claimWeeklyReward` |
| 8 | Bang Chiến 3 Lãnh Địa | **Santa → Phó Bản & Boss Mới → Bang Chiến 3 Lãnh Địa** | `ClanWarService`, scheduler `60s` (`ServerManager.java`), buff `+5% EXP` (`NPoint.java`), tile `186–188` |
| 9 | Bách Khoa Toàn Thư (Codex) | **Santa → Chuyển Sinh, Đệ 2.0 & Codex → Bách Khoa Toàn Thư** | `CodexService`, hook `Client.put/remove`, `Mob.java`, `Boss.java`, `NPoint.applyPassiveBonus` |
| 10 | Boss Thế Giới Toàn Server | **Santa → Phó Bản & Boss Mới → Boss Thế Giới** | `WorldBossCoopService`, scheduler `60s` (`ServerManager.java`), Heroic Aura HP% (`NPoint.java`) |
| 11 | Quà Trở Lại · Đố Vui · Câu Cá · Săn Kho Báu | **Santa → Đấu Trường & Giải Trí** & **Quy Lão Kame (Map 5) → Câu cá & Hoạt động** | `ComebackBoostService` (`Client.put` + `NPoint.calSucManhTiemNang`), `TriviaEventService` |
| 12 | Chợ Đen Cuối Tuần | **Santa → Hộ Chiếu & Chợ Đen → Chợ Đen Cuối Tuần** | `BlackMarketService` (`ensureCycleSeeded`, `getStockList`, `purchase`) |
| 13 | Chuyển Sinh Vũ Trụ (`CS1–CS5`) | **Santa → Chuyển Sinh, Đệ 2.0 & Codex → Chuyển Sinh Vũ Trụ** | `AscensionService` (`ascend`, `allocateTalent`, `respecTalents`) + hook `NPoint.applySprintSystemsBonuses()` |
| 14 | Đệ Tử Tiến Hóa 2.0 & BT4 | **Santa → Chuyển Sinh, Đệ 2.0 & Codex → Đệ Tử 2.0** + Bà Hạt Mít (BT4) | `PetEvolutionService` (`evolvePet`, `awakenSkill5`) + hook % chỉ số Pet (`NPoint.java`) |
| 15 | Quà Tân Thủ 7 Ngày · Sư Đồ · NV `#36–#45` | **Santa → Hộp Thư & Quà Mỗi Ngày → Quà Tân Thủ 7 Ngày** | `NewbieMentorService` (`Client.put`, `Mob.java`, `Boss.java`) + `TaskService` (`MAX_ACTIVE_MAIN_TASK=45`) |
| 16 | Rèn Đồ Nhanh · Mốc Danh Hiệu · GiftCode | **Bà Hạt Mít → Rèn nhanh & SKH** · **Santa → Quà Trở Lại & Mốc Danh Hiệu** · **Santa → Nhập mã quà tặng** | `CraftingBatchService.batchPhaLeHoa`, `VipMilestoneService`, `GiftCodeService` → `GiftCodeCampaignService` |

---

## 3. Kế Hoạch Thực Thi Cho FE (Unity & J2ME)

### P0 — Tương thích Dữ liệu, Icon & Menu NPC (Làm ngay)
- [ ] **Tải sạch dữ liệu mới `vsData=14, vsMap=7, vsItem=21`** (đã có bản vá chia đôi `ItemData` cân bằng byte `computeBalancedSplitIndex()` ~59.7 KB/chunk — xác nhận không còn treo `"Xin chờ"`).
- [ ] **Verify 2 icon mới đủ 4/4 độ phân giải (`x1/x2/x3/x4`):**
  - Icon **`29320`** (*Túi Ngọc Rồng Băng* trong Shop Chi Chi).
  - Icon **`29321`** (*Giáp Tập Luyện Cấp 6* — tím vũ trụ/đen obsidian/viền vàng kim/lõi xanh, kiểm tra cả trong túi đồ lẫn khi mặc).
- [ ] **Verify 3 nút NPC mới ở CUỐI danh sách (0 dịch chuyển index Xmap cũ):**
  - **Santa (`Map 5/13/20`):** `"Hoạt động\n& Quà mới"` (`case 6` khi không có phiếu giảm giá 80%, `case 7` khi có phiếu 80%).
  - **Bà Hạt Mít (`Map 5`):** `"Rèn nhanh\n& SKH"` (`case 6`).
  - **Quy Lão Kame (`Map 5`):** `"Câu cá &\nHoạt động"` (cuối danh sách sau `KOL_QUEST_EVENT` và `Giao Rùa con`).
  - Submenu **`CON_MEO` dải `9600..9649`** không cần đổi protocol — xác nhận render text dài/xuống dòng gọn trên cả màn hình nhỏ.
- [ ] **Mở khóa nhóm Xmap `Bang Chiến (186–188)`** *(nếu muốn hỗ trợ chạy nhanh)* — tile map `186, 187, 188` đã sẵn sàng trên BE.
- [ ] **Giữ guard `optionId >= 0 && optionId < iOptionTemplates.Length`** *(phản hồi báo cáo `5a51b237c`)*: BE giữ clamp `Math.min(255, ...)` trong `ItemData.java:26` vì `writeByte(optCount)` chỉ chứa max `255` (`256` sẽ tràn thành `0` làm mất toàn bộ option!). Option `255` (*Afterimage*) đã comment trên 4 Boss mở rộng; chỉ nâng khi **BE + Unity + J2ME** cùng đổi sang `writeShort / readShort`.

### P1 — UI/HUD & Tiện Ích Hoạt Động
- [ ] **Badge / Toast Hộp Thư (`cmd 120 sub 5`):** đồng bộ chấm đỏ số quà chờ từ `ActivitiesHubService.claimInboxAndNotify` (`eventType=1`); click mở `/ho-chieu.php` hoặc `/retention.php`.
- [ ] **HUD Tháp Vô Tận (`cmd 120 sub 6`):** hiển thị tầng, đồng hồ đếm ngược (`180s` thường / `240s` Boss), biến số tuần và HP Boss khi BE bật đẩy tick.
- [ ] **Tiện ích Mod Menu (tùy chọn):** nút nhanh gửi/mở menu cho **Đố Vui (A/B/C/D)**, **Thả/Giật Cần Câu Cá**, lịch **Boss Thế Giới (`20:30` T3/T5/CN)** & **Bang Chiến (`21:15` T3/T5/CN)**.
- [ ] **Xác nhận hiển thị chỉ số & hiệu ứng:** Chuyển Sinh `CS1–CS5`, Đệ Tử 2.0, hợp thể **Bông Tai Cấp 4 (`typeFusion == 11`)**, Set Thần Hủy Diệt (`251–254`).

### P2 — Đóng Gói & Smoke Test Đa Nền Tảng
- [ ] Build & kiểm thử **Win64 / Android / iOS / J2ME** (giữ `capBits = 0` trên J2ME).
- [ ] Smoke test bấm hết 5 nhánh menu **Santa → Hoạt động & Quà mới**, **Bà Hạt Mít → Rèn nhanh & SKH**, **Quy Lão Kame → Câu cá & Hoạt động** đảm bảo **`0` lỗi `Player.log`**.

---

## 4. Trạng Thái Hoàn Thiện Phía BE (Đã Xong Toàn Bộ Đợt 1 + Đợt 2 + Đợt 3!)

- **Đợt 1 — Thực thể chiến đấu vật lý (`src/boss/SprintEventBoss.java`):** **XONG 100%**
  - `EndlessTowerService`: tự spawn 5 quái wave (`169–172`) & Boss mốc 10 tầng (`173`) kèm giáp/né/khiên THD 4–5p + `tickActiveTowers()` đẩy `sendEndlessTowerHud` mỗi `5s`.
  - `WorldBossCoopService`: spawn Boss vật lý lên tối đa 5 khu (`105–110`) khi `startEvent()`, móc thẳng `injured()` vào `recordDamage()` & despawn sạch khi kết thúc.
  - `GuildBossService`: spawn Boss Bang Hội vật lý ở map `153` (fallback map hiện tại), móc thẳng `injured()` vào `recordHit()`.
  - `ClanWarService`: spawn **Hộ Vệ Lãnh Địa** (`186–188`), móc `Player.setDie(plAtt)` vào `recordKill()`, `ChangeMapService.finishLoadMap` vào `setAltarHolder()`.
- **Đợt 2 — Chiều sâu End-game & Tự động hóa:** **XONG 100%**
  - Đủ **12 node Thiên Phú (`CS1–CS5`)** chia 3 nhánh (`MENU_ASC_WAR=9641`, `MENU_ASC_DEF=9642`, `MENU_ASC_ECO=9643`) trong `ActivitiesHubService.java`.
  - **Đệ Tử Gắn Kết (`addBondExp`)**: `+3 EXP` khi chủ hạ quái cùng khu, `+5 EXP` khi đệ tử tự kết liễu (`Mob.java`).
  - **Codex `onMapVisited`**: tự ghi nhận khi đổi map (`ChangeMapService.java`).
  - **Siêu Hạng Mùa Giải (`SuperRank.java`)**: truyền `durationMs` và `loserDmg` thực tế vào `SeasonalPvpService.recordMatchResult()`.
  - **Lịch tự động Đố Vui (`ServerManager.java`)**: tự mở `SOLO` lúc `19:30` T2/4/6 và `CLAN` lúc `20:00` T7 (GMT+7).
- **Đợt 3 — Bài viết hướng dẫn người chơi (Web Live):** **XONG 100%**
  - **`scripts/post_133_thap_vo_tan_boss_the_gioi_bang_chien.sql`** (`posts.id = 133`, `trangthai=0`).
  - **`scripts/post_134_chuyen_sinh_detu2_codex.sql`** (`posts.id = 134`, `trangthai=0`).

> *Thứ 3 bạn FE sửa máy xong chỉ cần `git fetch origin main` kéo toàn bộ thay đổi + làm tiếp phần Mod/HUD bóng bẩy ở Mục 3 mà không bị vướng bất kỳ thay đổi giao thức nào.*
