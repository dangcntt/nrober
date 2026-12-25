# Kế Hoạch Nối Dây Hoạt Động Bài `#131` & Bàn Giao BE / FE

> **Cập nhật:** 25/12/2026 — Đồng bộ toàn bộ 16 mục trong bài viết `#131` ([post_131_big_update_features_guide.sql](../scripts/post_131_big_update_features_guide.sql)) vào menu NPC thực tế và các hook gameplay cốt lõi qua **`src/services/ActivitiesHubService.java`**.

---

## 1. Ma Trận Trạng Thái Sau Khi Nối Dây (Đủ 16 Mục Bài `#131`)

| # | Hoạt động | Đường dẫn NPC cho người chơi | Service & Hook đã nối | Việc nâng cấp tiếp theo cho BE |
|---|---|---|---|---|
| 0 | Set SKH Thần Hủy Diệt · Giáp Cấp 6 (`+60%`, icon `29321`) · Shop Chi Chi | Bulma TL (Map `102`), Chi Chi (Map `5`) | `NangGiapCap6`, `ItemService` (`1904 -> 60%`), `fix_chichi_shop_combined.sql` | Hoàn tất 100% |
| 1 | Tháp Vô Tận 100 Tầng | **Santa → Hoạt động & Quà mới → Phó Bản & Boss Mới → Tháp Vô Tận** *(hoặc Quy Lão Kame → Câu cá & Hoạt động)* | `EndlessTowerService`, hook clear quái (`Mob.java`) & Boss (`Boss.java`) → `completeCurrentFloor` + `D_DUNGEON_1` | Spawn thực thể quái/Boss theo `FloorConfig` trên các map `169–173` & đẩy `ServerManager.sendEndlessTowerHud(...)` định kỳ 1s |
| 2 | Hộ Chiếu Chiến Binh 30 Ngày | **Santa → Hộ Chiếu & Chợ Đen → Hộ Chiếu Chiến Binh** + Web `/ho-chieu.php` | `BattlePassService`, hook `Mob.java` (`SRC_MOB_DAILY`), `Boss.java` (`SRC_BOSS_ENDGAME`), `UseItem.java` (`1997` XP card, `1994–1996` Rương I/II/VIP) | Đẩy `sendBpQuestNotice` khi người chơi lên cấp Hộ Chiếu để hiện toast real-time |
| 3 | Điểm Danh · NV Ngày · Vòng Quay · Hộp Thư | **Santa → Hộp Thư & Quà Mỗi Ngày** + Web `/retention.php` | `RewardInboxDAO`, `DailyRetentionService`, hook `Mob.java` (`D_MOB_500`), `Boss.java` (`W_BOSS_1`), `SuperRank.java` (`W_PVP_5`), `Client.put` nhắc quà chờ | Hoàn tất hook chính; có thể thêm thông báo nhắc lúc 19:00 mỗi ngày |
| 4 | Bảo Hiểm SKH (`251–254`) | **Bà Hạt Mít (Map 5) → Rèn nhanh & SKH** + mở Capsule SKH / Vé Tặng Ngọc | `ItemService.OpenSKH` & `OpenVeTangNgoc` → `SkhPityService.rollSkhOption251`, menu đổi 25 mảnh | Hoàn tất 100% |
| 5 | Radar Boss & Trang Bang Hội | Web `/radar-boss.php`, `/bang-hoi.php` | Đã có API + trang web + `FEATURE_BOSS_RADAR` | Hoàn tất 100% |
| 6 | Siêu Hạng Mùa Giải (ELO) | **Santa → Đấu Trường & Giải Trí → Siêu Hạng Mùa Giải** | `SuperRank.updateResults` → `SeasonalPvpService.recordMatchResult` + `W_PVP_5` | Truyền `durationMs` & `loserDamageDealt` thực tế từ `SuperRank.java` thay vì giá trị mặc định `60_000L / 1_000_000L`, thêm job chốt mùa cuối tháng |
| 7 | Boss Bang Hội 7 Tầng | **Santa → Phó Bản & Boss Mới → Boss Bang Hội** | `GuildBossService.startRun` & `claimWeeklyReward` | Tạo thực thể Boss vật lý theo `ClanBossSnapshot.stage` trong map bang và gọi hàm trừ máu khi người chơi đánh |
| 8 | Bang Chiến 3 Lãnh Địa | **Santa → Phó Bản & Boss Mới → Bang Chiến 3 Lãnh Địa** | `ClanWarService`, scheduler 60s trong `ServerManager.java`, buff `+5% EXP` trong `NPoint.java`, tile `186–188` | Spawn Hộ Vệ Lãnh Địa & Tế Đàn trên map `186–188`, móc sự kiện PvP chết người trong map `186–188` vào `recordKill` |
| 9 | Bách Khoa Toàn Thư (Codex) | **Santa → Chuyển Sinh, Đệ 2.0 & Codex → Bách Khoa Toàn Thư** | `CodexService`, hook `Client.put/remove`, `Mob.java`, `Boss.java`, `NPoint.applyPassiveBonus` | Gọi `onCostumeAcquired`, `onMapVisited` khi đổi map / nhận cải trang mới |
| 10 | Boss Thế Giới Toàn Server | **Santa → Phó Bản & Boss Mới → Boss Thế Giới** | `WorldBossCoopService`, scheduler 60s trong `ServerManager.java`, Heroic Aura HP% trong `NPoint.java` | Spawn thực thể Boss trên map `105–110` khi `startEvent` bật và móc sát thương vào `recordDamage` |
| 11 | Quà Trở Lại · Đố Vui · Câu Cá · Săn Kho Báu | **Santa → Đấu Trường & Giải Trí** & **Quy Lão Kame (Map 5) → Câu cá & Hoạt động** | `ComebackBoostService` (`Client.put` + `NPoint.calSucManhTiemNang`), `TriviaEventService` (`startQuizSession`, `submitAnswer`, `startFishingCast`, `confirmFishingReel`, `openCoopTreasureChest`) | Thêm scheduler tự mở Đố Vui lúc `19:30` T2/4/6 & `20:00` T7; bổ sung hiệu ứng hiển thị cần câu / rương kho báu trên map |
| 12 | Chợ Đen Cuối Tuần | **Santa → Hộ Chiếu & Chợ Đen → Chợ Đen Cuối Tuần** | `BlackMarketService` (`ensureCycleSeeded`, `getStockList`, `purchase`) | Mở rộng phân trang nếu đợt bán có `> 4` slot |
| 13 | Chuyển Sinh Vũ Trụ (`CS1–CS5`) | **Santa → Chuyển Sinh, Đệ 2.0 & Codex → Chuyển Sinh Vũ Trụ** | `AscensionService` (`ascend`, `allocateTalent`, `respecTalents`) + hook đầy đủ chỉ số vào `NPoint.applySprintSystemsBonuses()` | Mở rộng submenu cộng điểm cho đủ cả 12 node Thiên Phú (hiện đã gắn 3 node chủ lực: `WAR_BOSS_DMG`, `DEF_HP_PCT`, `ECO_TNSM` + Tẩy điểm) |
| 14 | Đệ Tử Tiến Hóa 2.0 & BT4 | **Santa → Chuyển Sinh, Đệ 2.0 & Codex → Đệ Tử 2.0** + Bà Hạt Mít (BT4) | `PetEvolutionService` (`evolvePet`, `awakenSkill5`) + hook cộng % chỉ số tiến hóa & Gắn kết vào `NPoint.applySprintSystemsBonuses()` cho Pet | Gọi `addBondExp` khi đệ tử đi cùng chủ đánh quái/Boss |
| 15 | Quà Tân Thủ 7 Ngày · Sư Đồ · NV `#36–#45` | **Santa → Hộp Thư & Quà Mỗi Ngày → Quà Tân Thủ 7 Ngày** | `NewbieMentorService` (`Client.put`, `Mob.java`, `Boss.java`, nhận all 7 ngày, tốt nghiệp Sư Đồ) + `TaskService` (`MAX_ACTIVE_MAIN_TASK=45`) | Thêm menu nhận/chấp nhận Sư Đồ trực tiếp khi click vào người chơi khác |
| 16 | Rèn Đồ Nhanh · Mốc Danh Hiệu · GiftCode | **Bà Hạt Mít → Rèn nhanh & SKH** · **Santa → Quà Trở Lại & Mốc Danh Hiệu** · **Santa → Nhập mã quà tặng** | `CraftingBatchService.batchPhaLeHoa`, `VipMilestoneService`, `GiftCodeService` fallback sang `GiftCodeCampaignService` | Thêm nút cho phép chọn đúng slot trang bị muốn PLH Nhanh (hiện lấy trang bị đầu tiên trong túi) |

---

## 2. Kế Hoạch Cho BE Teammate (Ưu Tiên Làm Tiếp)

1. **Ưu tiên P0 — Triển khai VPS & Kiểm thử trực tiếp bằng NPC:**
   - Dừng Java Server → `git pull --ff-only origin main` → chạy `SOURCE` các file SQL (`enable_all_features_and_giap6_icon.sql`, `post_131_big_update_features_guide.sql`, `post_132_giap_tap_luyen_cap_6.sql`) → Clean & Build bằng **JDK 17** → Khởi động Server.
   - Mở **Santa** → `Hoạt động & Quà mới`, **Bà Hạt Mít (Map 5)** → `Rèn nhanh & SKH`, **Quy Lão Kame (Map 5)** → `Câu cá & Hoạt động` để kiểm thử toàn bộ 20 menu con (`9600..9640`).
2. **Ưu tiên P1 — Thực thể chiến đấu vật lý cho 3 phó bản Co-Op/PvP:**
   - **`EndlessTowerService`:** Spawn wave quái (map `169–172`) & Boss mốc 10 tầng (map `173`), gọi `ServerManager.sendEndlessTowerHud(...)` mỗi giây khi người chơi đang trong tháp.
   - **`WorldBossCoopService` & `GuildBossService`:** Spawn Boss vật lý thực trên map `105–110` và map Bang Hội, móc trực tiếp hàm `injured(...)` vào `recordDamage(...)`.
   - **`ClanWarService`:** Spawn Hộ Vệ Lãnh Địa trên map `186–188` và móc hạ gục PvP trong map chiến trường vào `recordKill(...)`.
3. **Ưu tiên P2 — Hoàn thiện trải nghiệm End-game:**
   - Truyền `durationMs` và `loserDamageDealt` thực tế từ `SuperRank.java` sang `SeasonalPvpService.recordMatchResult(...)`.
   - Gọi `PetEvolutionService.gI().addBondExp(master, ...)` khi đệ tử hạ quái.
   - Gọi `CodexService.gI().onMapVisited(player, mapId)` trong `ChangeMapService` và `onCostumeAcquired` khi mở hộp cải trang.
   - Bổ sung submenu 12 node Thiên Phú cho `MENU_ASCENSION` nếu muốn người chơi nâng đủ 3 nhánh × 4 tầng từ NPC.
   - Thêm lịch tự động mở Đố Vui (`19:30` T2/4/6, `20:00` T7) trong `sprint-events-scheduler` tại `ServerManager.java`.

---

## 3. Lưu Ý Phối Hợp Cho FE (Unity / J2ME)

1. **An toàn tuyệt đối cho Xmap (`0` dịch chuyển index):**
   - Tất cả nút mới đều được **gắn ở cuối cùng** của menu gốc:
     - **Santa (`Map 5/13/20`):** `"Hoạt động\n& Quà mới"` ở cuối (`case 6` khi không có phiếu 80%, `case 7` khi có phiếu 80%).
     - **Bà Hạt Mít (`Map 5`):** `"Rèn nhanh\n& SKH"` ở cuối (`case 6`).
     - **Quy Lão Kame (`Map 5`):** `"Câu cá &\nHoạt động"` ở cuối danh sách (tự động tính index sau `KOL_QUEST_EVENT` và `Giao Rùa con`).
   - Toàn bộ menu con dùng dải ID riêng **`9600..9649`** qua `CON_MEO` (`createMenuConMeo`), client Unity & J2ME hiển thị tự nhiên mà **không cần cập nhật protocol**.
2. **Trả lời báo cáo `5a51b237c` của FE về `ItemData.java:26` (`optCount = 255`):**
   - Giao thức NRO gốc ghi số lượng option bằng **`writeByte(optCount)`** (1 byte, tối đa `255`). Nếu ghi `256`, byte sẽ tràn về **`0`** khiến client đọc thành **`0 option` (lỗi mất toàn bộ mô tả trang bị)**.
   - Vì vậy BE giữ clamp `Math.min(255, ...)` cho an toàn giao thức. Option `255` (*Afterimage*) đã được comment trên 4 Boss mở rộng; chỉ gỡ giới hạn này nếu cả **BE + Unity + J2ME** cùng nâng đồng thời `ItemData` sang `writeShort / readShort`.
