# Lộ Trình Tính Năng Tổng Thể 2026 — Master Feature Roadmap (Sprints 6–9)

> **Cập nhật:** 25/12/2026 · **Phạm vi:** Single Source of Truth cho toàn bộ **26 tài liệu (`00_`–`25_`)**, **6 tệp SQL draft + `README.md` (`sql_drafts/` — `150,514 B`, `47` bảng mới, `31` `INSERT` / `255` dòng + `6` `UPDATE`, `0` errors)**, **bộ công cụ Python thực thi & mô phỏng (`docs/research/prototypes/` — 6 script + 3 JSON + 3 README/Report)**, và **8 Interactive HTML Studios (`docs/mockups/` — zero-CDN, vòng lặp `.portal-switcher` `8/8` đã kiểm chứng)**.
> **Trang chủ điều hướng trực quan:** **[`docs/mockups/research_hub_portal.html`](../mockups/research_hub_portal.html)** · **Tóm tắt ra quyết định 1–2 trang:** **[`21_EXECUTIVE_DECISION_SUMMARY.md`](21_EXECUTIVE_DECISION_SUMMARY.md)**.
> **Cam kết kỹ thuật:** Mở khóa dần qua cờ **`FEATURE_*`** (mặc định `false`), tương thích ngược 100% với **Unity `e4b0f75c3`** và **J2ME `6a6a2bf6b`** (`DataGame.java:31-35`: `vsData=13, vsMap=5, vsSkill=1, vsItem=17, vsRes=1`), không cấp phát trùng ID.

---

## 1. Tóm Tắt Điều Hành & Tổng Hợp Blocker Phase 0 (BẮT BUỘC Trước Tính Năng Mới)

### Bảng tổng hợp toàn bộ kiểm toán (`file:line` đã xác minh)

| Nguồn kiểm toán | Quy mô phát hiện | Các CRITICAL Blocker nổi bật bắt buộc vá trước khi mở rộng | Tài liệu gốc |
|---|---|---|---|
| **Wave 1/2 P0 (`#124`)** | `16` cụm P0–PREREQ | Dupe Ký gửi `Gold→457`, arbitrage `457` `37M/500M`, Ruby/Gem swap (`ShopService:519`, `Input:623-630`), `PlayerService:254` (`ban=0→1`), `live_op` lệch payload, `player_buff_item` race, `JAVA_BRIDGE_SECRET` hardcode, `ThachDau` trừ đúp, `src/services_func/Trade.java:456`, `SuperRank`, `Clan`, `ItemService:721-737` skew `4.11×`, `Mob:817,930`, `NPoint` `tlGold`/`tlSexyDame`/`HOP_THE_PORATA4=11`, `Whis:35`, `DestronGas:84`, `sprint5_expansion_all.sql` | [`10_`](10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md) · [`08_`](08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md) |
| **Tech Debt & Bug (`06_`, `#143`)** | **`40` lỗi mới** (`9C / 12H / 14M / 5L`) | `ChuyenHoaTrangBi_Ngoc/Vang` (trừ sai tiền/âm vàng vô hạn), `CheTaoTrangBiThienSu:112-128` (tái dùng `daNC/daMM` vô hạn), thread leak `TrainingService`/`TraThu`, busy-wait `Boss:900-922`, `Pet` `HAKAI` giết người `<1B HP`, `ConsignShopManager` CME sau `TRUNCATE`, `Zone:334-391` item-dupe race, 5 chỗ truncation `Mob.java` | [`06_`](06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) |
| **Core & Web Security (`09_`, `#153`)** | **`30` lỗi mới** (`8C / 10H / 8M / 4L`) | `Input:461-481` `FIND_PLAYER_GIFT_RUBY` tràn `int` tạo ngọc vô hạn, `cmd 66` path traversal `.png`, `CHANGE_NAME` thiếu `isAdmin()`, `PlayerDAO.subvnd()` thiếu `AND vnd>=?`, **`web/bai-viet.php:37` & `dien-dan.php:27` sai key `!$rl['allowed']` (chặn 100% bài viết!)**, `Trade` stale bag snapshot dupe, `get_client_ip()` tin spoof headers, mật khẩu plaintext | [`09_`](09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md) |
| **Hiệu năng & MySQL (`11_`, `#171`)** | `11` lỗi (`PERF-01..11`) + 43 bảng | **`Mob.java:190` + `Service:2710-2735` ghi DB đồng bộ mỗi đòn đánh**, **`Player.java:477` leak non-daemon thread mỗi login**, `Sender.java:49-60` busy-poll 10ms, `rankings.php:66-109` query toàn bảng `player` không `LIMIT` (OOM), 31/43 bảng thiếu secondary index, 5 bảng thiếu PK | [`11_`](11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md) |
| **QA & VPS DevOps (`14_`, `#169`)** | `10` phát hiện (`F1–F10`) | **`Maintenance.java:32-37` `start(min)` tắt server 0 giây**, `AutoMaintenance` đụng `PanelQuanLy`, `restart_server.bat` ngủ 300s + `PAUSE`, `docker-compose.yml` mount dump cũ 41 bảng, `auto_backup_nro.ps1` lộ `-p$DbPassword`, thiếu `tile_map_data/{193,195,196}` ở `New/` | [`14_`](14_QA_AUTOMATION_AND_VPS_DEVOPS_BLUEPRINT.md) |
| **Cân bằng 3 Hành Tinh (`15_`, `#175`)** | `9` lỗi (`BAL-01..09`) | **`intrinsic` nhân 8× = 208 dòng** (không PK, lãng phí `8.05%` roll `id=0`), **`Service.java:1531` hồi 100% `mpMax` miễn phí mỗi lần reset CD**, **`MASENKO` double-dip `543.25%` (`33.09M/s` DPS)**, `setIsCrit()` đọc `intrinsic` cũ, `MA_PHONG_BA` tự sát `2%`, `TD` thắng PvP mở `99.1–99.8%` | [`15_`](15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md) |
| **Monetization / VIP (`16_`, `#181`)** | `15` phát hiện (`MON-01..15`) | **`ToriBot.java:141-400` xả `2,400–4,000` TV `457` + đồ vĩnh viễn**, **`GiftCode.timeCode()` (`:29-31`) đảo ngược so sánh ngày**, `PlayerService:337-347` reset VIP mỗi ngày sau 5/7, `OngGohan:83` set `actived=true` trước DB, `napthe` lộ PIN plaintext | [`16_`](16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md) |
| **Trang bị & Options (`18_`, `#182`, `#200`)** | `256` opts · `35` combine | **Trần `writeByte(optionTemplate.id)` `0–255` (18 vị trí ghi)!** — Đã vá trong `draft_sprint8`: dùng **`39, 172`** (`<=255`, 0 ref), **LOẠI `66`** (30 dòng live `item_shop_option` *Bùa 1h*), giữ nguyên **`188–190`** AS-IS cho Pet 2.0, comment-guard `256–259` chờ FE rebuild `writeShort`. Sửa thêm `NangChiSoBongTai4` 4 lỗi & `PhaLeHoa` lệch `10×–20×`. | [`18_`](18_ENDGAME_GEAR_CRAFTING_AND_OPTIONS_SPEC.md) |
| **Kiểm toán DB Toàn phần (`19_`, `#187`)** | Map/Shop/Item/Skill | **Arbitrage SỐNG `item 379` (`BUNMA_FUTURE` `5M → 25M`, `+400%` ROI!)**, **`ShopService.java:980/987` `case 77` quên trừ ngọc**, **2 lỗi cú pháp `nro_dev_latest.sql`** (`item_shop_option` L607 thiếu cột `id`; `posts #109/#124` splicing L1075), **`Bot.java:70` trỏ map `95` thiếu tile**, 8 map thiếu tile, 17 icon thực sự thiếu | [`19_`](19_FULL_DB_MAP_SHOP_SKILL_DATA_AUDIT.md) |
| **Web UX / SEO / Mobile (`25_`, `#209`)** | `48` phát hiện (`7 P0 · 20 P1 · 21 P2`) | **`dien-dan.php:27` & `bai-viet.php:37` chặn 100% bài/bình luận**, Google Fonts bị CSP `security.php:37-43` chặn (có sẵn 10 WOFF2 local), **`logo-trathutuoitho.gif` `6.78 MB`**, Admin cắt tiêu đề `75` ký tự làm hỏng **`#123(94), #124(96), #125(79)`**, `posts.trangthai` ẩn khỏi UI Admin, **`matkhau/index.php` sai tên session (`PHPSESSID ≠ NROBEAR_SESSID`)**, 1/58 ảnh có `loading="lazy"` | [`25_`](25_WEB_PORTAL_UX_SEO_MOBILE_AUDIT.md) |
| **Kiến trúc Đa kênh (`23_`, `#210`)** | `16` singletons + DB | `Clan.NEXT_ID` thiếu `AUTO_INCREMENT`, `player.account_id` UNIQUE, `Manager.java:1076-1086` lỗi `:0,`, lệch collation `player.name` vs `super_rank.name` | [`23_`](23_MULTI_CHANNEL_AND_DISASTER_SCALING_SPEC.md) |

> [!WARNING]
> **Quy ước `posts.trangthai` đã xác minh (`web/includes/events_live.php:687-695`):** **`0` = HIỆN** · **`1` = ẨN (Draft)**. Toàn bộ 5 tệp SQL draft có bài viết (`#126–#130`) hiện đã đồng bộ chuẩn **`trangthai = 1`** (`#183`, `#214`).

> [!IMPORTANT]
> **Thứ tự đồng bộ DB/Disk trước Wave thực thi:** (1) `mysqldump` backup; (2) Chạy **`sql_drafts/draft_phase0_db_repair.sql`** (Step 1: vá `item 379`, 5 orphan arbitrage, dedup `intrinsic 208→26`, NV `164→163` / `111`, 5 cờ `web_event_state`); (3) Chạy [`scripts/sprint5_expansion_all.sql`](../../scripts/sprint5_expansion_all.sql) §3–§5 (26 dòng `item_template 1896–1898, 1930–1932, 1940–1959`); (4) Copy `data/map/tile_map_data/{193,195,196}` → `New/`; (5) Sửa `Whis.java:35` (`217 → 230`) & thêm `ConstPlayer.HOP_THE_PORATA4 = 11` *(KHÔNG dùng `10` = `HOP_THE_GOGETA`)*; (6) Chạy `prototypes/pre_deploy_gate.py` & `verify_sql_dump_health.py` để xác nhận sạch.

---

## 2. Ma Trận Ưu Tiên Tính Năng Tổng Thể (Sprints 6–9)

| Rank | Tính năng | Sprint | Loại FE | Cờ `FEATURE_*` | Giữ chân | Kinh tế / DT | Effort | Spec |
|---:|---|:---:|:---:|---|:---:|:---:|:---:|---|
| **1** | **Phase 0: Hotfix Bảo mật, Kinh tế, Perf, Data, Web UX & Test Harness** | **S6** | `Zero-Rebuild` | *(always-on)* | 5/5 | 5/5 | `L` | [`10_`](10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md) · [`24_`](24_EXPLOIT_REPRO_AND_UNIT_TEST_HARNESS_SPEC.md) · [`25_`](25_WEB_PORTAL_UX_SEO_MOBILE_AUDIT.md) |
| **2** | **Anti-Cheat Lõi + Token-Bucket + `player_reward_inbox`** | **S6** | `Zero-Rebuild` | `FEATURE_CMD120_EXT` | 4/5 | 5/5 | `M` | [`08_`](08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md) |
| **3** | **Fix `tlGold` + Phí Ký Gửi Động + Chợ Đen Cuối Tuần** | **S6** | `Zero-Rebuild` | `FEATURE_BLACK_MARKET` | 4/5 | 5/5 | `S` | [`02_`](02_ECONOMY_REBIRTH_PET2_SPEC.md) |
| **4** | **Web Guild Hub + Boss Radar (cache 10s) + Ops Webhooks + BI Telemetry** | **S6** | `Zero-Rebuild` *(Web)* | `FEATURE_BOSS_RADAR`, `FEATURE_OPS_WEBHOOK` | 4/5 | 3/5 | `M` | [`04_`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) · [`20_`](20_PLAYER_TELEMETRY_AND_ADMIN_BI_SPEC.md) |
| **5** | **QA Automation (`pre_deploy_gate`, `tcp_smoke_test`) & 3-2-1 Backup** | **S6** | `Zero-Rebuild` *(Ops)* | *(infra)* | 4/5 | 4/5 | `S` | [`14_`](14_QA_AUTOMATION_AND_VPS_DEVOPS_BLUEPRINT.md) · [`prototypes/`](prototypes/README.md) |
| **6** | **Fix Danh Hiệu `10–11, 20–24` + Mở rộng Radar 21→60+ thẻ** | **S6** | `Zero-Rebuild` | *(always-on)* | 4/5 | 3/5 | `S` | [`03_`](03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md) |
| **7** | **Cân bằng 3 Hành Tinh + Dedup `intrinsic` 208→26 + Overhaul 3 bậc** | **S6–7** | `Zero-Rebuild` | *(balance patch)* | 5/5 | 4/5 | `M` | [`15_`](15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md) |
| **8** | **Event Engine 2.0 + Flag Scheduler + 7 Mini-Events + Auto Posts + Lore Pack** | **S7** | `Zero-Rebuild` *(BE/Web)* | `FEATURE_EVENT_ENGINE_V2`, `FEATURE_FLAG_SCHEDULER`, `FEATURE_WEEKLY_MINI_EVENTS`, `FEATURE_EVENT_AUTO_POSTS` | 5/5 | 4/5 | `M` | [`07_`](07_EVENT_ENGINE_2_AND_6MONTH_CALENDAR.md) · [`22_`](22_DRAGON_BALL_LORE_EVENT_COPY_PACK.md) |
| **9** | **Điểm Danh 30d + Quest Ngày/Tuần + Referral + Newbie 7d + Mentor** | **S7** | `Zero-Rebuild` | `FEATURE_DAILY_CHECKIN`, `FEATURE_RETENTION_HUB`, `FEATURE_NEWBIE_7DAY`, `FEATURE_MENTOR_SYSTEM` | 5/5 | 4/5 | `M` | [`04_`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) · [`12_`](12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md) |
| **10** | **SKH Pity 15 + Đổi Mảnh `25:1` (`1964`) + Sổ Sưu Tập Codex + Comeback** | **S7** | `Zero-Rebuild` | `FEATURE_PITY_EXCHANGE`, `FEATURE_CODEX`, `FEATURE_COMEBACK_BOOST` | 5/5 | 4/5 | `M` | [`05_`](05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md) |
| **11** | **Battle Pass 30d (`1835`) + Vòng Quay Minh Bạch (Pity 50)** | **S7** | `Zero-Rebuild` *(+`sub 5`)* | `FEATURE_BATTLE_PASS`, `FEATURE_LUCKY_WHEEL` | 5/5 | 5/5 | `M` | [`04_`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) |
| **12** | **VIP Milestones (`0` TV `457`, QoL) + GiftCode Campaign + Wallet Ledger** | **S7–8** | `Zero-Rebuild` | `FEATURE_VIP_MILESTONES`, `FEATURE_GIFTCODE_CAMPAIGN` | 4/5 | 5/5 | `M` | [`16_`](16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md) |
| **13** | **Crafting UX 2.0 (Batch Pha Lê Hóa, BT4 lock fix, Pity `+7..+10`)** | **S8** | `Zero-Rebuild` | `FEATURE_CRAFTING_2_0` | 4/5 | 5/5 | `M` | [`18_`](18_ENDGAME_GEAR_CRAFTING_AND_OPTIONS_SPEC.md) |
| **14** | **World Boss Liên Khu (`2.0B/online player` calibrated!) + Trivia/Câu Cá/Tượng** | **S8** | `Zero-Rebuild` | `FEATURE_WORLD_BOSS_COOP`, `FEATURE_TRIVIA_EVENT`, `FEATURE_STATUE_FLEX` | 5/5 | 4/5 | `M` | [`05_`](05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md) · [`simulations/`](prototypes/simulations/README.md) |
| **15** | **Đấu Trường Rank Mùa Giải / Siêu Hạng 2.0 (ELO + SKH/CC Split)** | **S8** | `Zero-Rebuild` | `FEATURE_SEASONAL_PVP`, `FEATURE_SEASON_PRESTIGE` | 5/5 | 4/5 | `M` | [`01_`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [`15_`](15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md) |
| **16** | **Boss Bang Hội 7 Ngày + Tháp Vô Tận 100 Tầng (`167,169–173`, `240s`)** | **S8** | `Zero-Rebuild` *(+`sub 6`)* | `FEATURE_GUILD_BOSS`, `FEATURE_ENDLESS_TOWER` | 5/5 | 4/5 | `L` | [`01_`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) · [`17_`](17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md) |
| **17** | **Smart Bots (chống `isBot` exploit, CCU auto-scale) + Boss AI V2** | **S8–9** | `Zero-Rebuild` | `FEATURE_SMART_BOTS` | 4/5 | 3/5 | `M` | [`17_`](17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md) · [`22_`](22_DRAGON_BALL_LORE_EVENT_COPY_PACK.md) |
| **18** | **Chuyển Sinh CS1–CS5 + Thiên Phú (chuẩn `S2b`)** | **S8–9** | `Zero-Rebuild` | `FEATURE_ASCENSION` | 5/5 | 5/5 | `M` | [`02_`](02_ECONOMY_REBIRTH_PET2_SPEC.md) |
| **19** | **Đệ Tử 2.0 (`BT4=11`, Evo `40/100/200` TV) + Bang Chiến (`186–188`)** | **S9** | `Zero-Rebuild` | `FEATURE_PET_2_0`, `FEATURE_CLAN_WAR` | 5/5 | 5/5 | `L` | [`02_`](02_ECONOMY_REBIRTH_PET2_SPEC.md) · [`01_`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) |
| **20** | **Đa Kênh S1+S2 + Redis Bus + Runbook Gộp Server (`S2→S1`)** | **S9+** | `Zero-Rebuild` *(Infra)* | *(scaling infra)* | 4/5 | 5/5 | `L` | [`23_`](23_MULTI_CHANNEL_AND_DISASTER_SCALING_SPEC.md) |
| **21** | **Cốt truyện Task `36–46` + FE `cmd 120 sub 4–7` + 3 ô Ma Giới (`1961–1963`)** | **S9+** | `TextData` + `FE-Enhanced` | `FEATURE_CMD120_EXT`, `FEATURE_NEW_MAPS_193_200` | 5/5 | 5/5 | `L` | [`12_`](12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md) · [`13_`](13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md) · [`08_`](08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md) |

---

## 3. Bảng Cấp Phát ID Độc Quyền (Single Source of Truth — Đã Kiểm Chứng `0` Xung Đột)

> [!NOTE]
> **Đồng bộ `writeByte 0–255` (`#200`):** `draft_sprint8_rebirth_pet2.sql` đã bỏ `INSERT 256–259` khỏi luồng active, thay bằng `UPDATE` an toàn cho **`opt 39`** (`Duyên phận đệ tử +#%`) và **`opt 172`** (`Cảnh giới chuyển sinh cấp #`); **`opt 66`** bị LOẠI (30 dòng live `item_shop_option`); **`opt 188–190`** giữ nguyên AS-IS cho Pet 2.0; `256–259` được comment-guard chờ rebuild FE `writeShort`.

| Tài nguyên | Đã chiếm (Cấm đè) | S6–S8 (`draft_s6/s7/s7b/s8`) | S9 & Spec `12_/16_/FE` | Ghi chú / Còn trống |
|---|---|---|---|---|
| **`item_template`** | `1835`, `1871–1898`, `1900`, **`1930–1960`** (BT4/ĐTS/`+10`) | `1901–1920` (S6) · `1921–1929` (S8) · `1964–1979` (S7b/`05_`) | **`1980–1983`** (`12_` Newbie/Mentor) · **`1984–1989`** (`16_` VIP/Gift) · **`1961–1963`** (FE Ma Giới) | `1899`, **`1990–1999`** |
| **`icon_id` (`x1+x4`)** | Các icon live DB | `15623–15642` (S6) · `15643–15651` (S8) · `15652–15659, 14449–14456` (S7b) | **`14457–14460`** (`12_`) · **`14461–14466`** (`16_`) | 55/55 PNG verified `x1+x4` |
| **`item_option_template`** | `0–255` (`251–254` THD, `255` Dư ảnh, **`66`** bùa 1h live!) | **`39, 172`** active (`UPDATE <=255`) · **`188–190`** giữ AS-IS cho Pet 2.0 | `256–259` **BỊ KHÓA** *(chờ `writeShort` FE)* | 0 active `>255` trong 6 draft |
| **`part` / `head_avatar`** | `part 0–2171`, `head_avatar 2166, 2169` | — *(0 chạm `part`)* | — | **`2172+`** |
| **`map_template`** | `168, 183–185, 193, 195–197, 200` | `167, 169–173` (Tháp) · `186–188` (Bang Chiến — cần tile) | Tái dùng `105–110, 155, 5` | `150, 174–182, 189–192, 194, 198–199, 201+` |
| **`mob_template`** | `0–118` (13 con dư `x1`) | Tái dùng 13 con `x1` trước | — | `119–255` (trần `writeByte`) |
| **`BossID`** | `-960..-963` *(tránh `-77,-78,-79,-613`)* | `-970..-979` (Tháp) · `-980..-986` (Guild) · `-987` (War) · `-988..-992` (WB `05_`) | — | `-993..-999, -964..-969, -950..-959` |
| **`data_badges`** *(explicit PK!)* | `1–9, 12–19` (`#19`=`230`) | `#10–11, #20–24` (S6) · `#25–27, #29` (S7) · `#28` (S8) · `#30–34` (S7b/`05_`) | **`#35–36`** (`12_`) · **`#37–40`** (`16_`) | **`#41+`** (`AUTO_INCREMENT=223`) |
| **`data_badges.idEffect`** | Live `218–226,228,230,240,242–243,247,253,256` | `231–237` (S6) · `238,239,241,244` (S7) · `245` (S8) · `246,248,249,252,254` (S7b) | **`250–251`** (`12_`) · **`201,202,204,205`** (`16_`) | 23/23 verified `DataEffect+x1+x4` |
| **`task_main_template` / `ducvupro`** | `0–35` / `0–165` *(hotfix `164→map 163`, `111` `35K→10K`)* | — | **`36–46`** / **`166–218`** (`12_`, 53 dòng liên tiếp) | Nâng clamp `EventManager:358,398` → `45` |
| **`npc_template` / `ConstNpc`** | `0–84, 103–110` / tới `1014` | — | **`85–87`** (`05_`) · **`1020–1035`** (`05_`) · **`1036–1039`** (`12_`) | `88–102, 111+` / `1040+` |
| **`posts`** *(`0`=hiện, `1`=ẩn)* | `...120–125` | **`#126`** (S6) · **`#127`** (S7) · **`#128`** (S8) · **`#129`** (S7b) | **`#130`** (S9 gộp `12_/16_`) | **`#131+`** (lịch auto-posts `07_`) |
| **`ConstPlayer` fusion / `cmd 120`** | `10=HOP_THE_GOGETA` / `sub 1–3` | **`HOP_THE_PORATA4 = 11`** | **`cmd 120 sub 4–7`** (`capBits`) | `12+` / `8+` |

---

## 4. Điểm Nhấn Định Lượng (`prototypes/simulations/` — `SEED=20261225`)

- **Kinh tế 90 ngày (`100` user: `70 F2P / 25 Dolphin / 5 Whale`):** `S3` chưa vá (1 loop ký gửi/ngày) = **`302.667T`** @`37M` (`4.05` triệu tỷ @`500M`!); `S1` baseline đã vá = `2.274T`; `S2` nháp thô giảm phát (`0.32×` TV, `0.15×` Gem); **`S2b` hiệu chỉnh = `0.805T` (`1.405× G / 1.874× TV / 1.344× Gem / 1.54× Liq`)**.
- **Tháp Vô Tận 100 tầng (`HP <= 2.05B`):** Full clear/tuần thưởng `11,500` Honor, `1,120` Gem, `284` Mảnh, `1.06B` Gold. Build D `THD 5p` solo F100 TTK = **`204.5s`** → nâng timer tầng Boss **`180s → 240s`**.
- **World Boss Co-Op (`-988..-992`) — Đã bắt lỗi `05_§3.2` (`#215`):** Công thức cũ chảy trong **`1.20–1.69 phút`** (`0%` tân thủ đạt Tier 1 ở `N=500`). Chuẩn hiệu chỉnh **`2.0B / online player` + 9 khiên pha toàn server** giữ trận đấu **`16.53–18.77 phút`** (`100%` trong khung `12–25p`, `100%` tân thủ tham gia đạt Tier 1+, `0` TV `457`).
- **7 Guild Bosses (`-980..-986`, `47.0B` tổng):** Cảnh báo bang hardcore 35 người clear 7/7 ngay Ngày 1 → bổ sung Stage 8+ Endless hoặc nhân HP theo sĩ số bang.
- **SKH Pity (`N=20,000`):** `OpenSKH (12%)` `41.85` → **`30.94`** (Pity 15 + Mảnh `25:1`, khuyến nghị) / `23.66` (Mảnh `10:1`). Fix skew `4.11×` + `Mob.java:817,930` giảm giờ cày `400.3h → ~285h`.
- **Cân bằng 3 Hành Tinh (`#175`):** Vá `MASENKO` (`33.09M/s`) & 3 bậc intrinsic rút khoảng cách DPS **`30.08× → 1.20×`**. Siêu Hạng 2.0 cắt 1-shot từ `85.8–87.9%` → **`0.0%`**.

---

## 5. Mục Lục Toàn Bộ Bộ Tài Liệu (26 Docs · 6 SQL Drafts · 6 Python Scripts · 8 HTML Studios)

### A. 26 Tài liệu Đặc tả & Kiểm toán (`docs/research/` — `00_`–`25_`)
| # | Tài liệu | Nội dung chính |
|:---:|---|---|
| `00` | **[`00_MASTER_FEATURE_ROADMAP_2026.md`](00_MASTER_FEATURE_ROADMAP_2026.md)** | *(Tài liệu này)* Single Source of Truth, ma trận 21 hạng mục, bảng ID & mục lục gốc. |
| `01` | [`01_ENDGAME_CLAN_TOWER_PVP_SPEC.md`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md) | Tháp Vô Tận 100 tầng, Boss Bang 7 ngày, Bang Chiến Liên Kênh & Siêu Hạng 2.0 ELO. |
| `02` | [`02_ECONOMY_REBIRTH_PET2_SPEC.md`](02_ECONOMY_REBIRTH_PET2_SPEC.md) | Lạm phát, Chợ Đen Cuối Tuần, `tlGold`, Chuyển Sinh CS1–CS5 & Đệ Tử 2.0 (`S2b`). |
| `03` | [`03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md`](03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md) | Kho tài nguyên ẩn (15 map, 13 mob `x1`, icon/effect dư) & dải ID trống. |
| `04` | [`04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) | Battle Pass 30d, Điểm Danh/Quest/Referral/Lucky Wheel, Guild Hub, Boss Radar, Webhooks, Scheduler. |
| `05` | [`05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md`](05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md) | Codex 4 ngăn, Pity/Exchange (`1964–1967`), World Boss Liên Khu, Comeback, Trivia/Câu Cá/Tượng. |
| `06` | [`06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md`](06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) | Kiểm toán sâu **40 lỗi mới** (`9C / 12H / 14M / 5L`). |
| `07` | [`07_EVENT_ENGINE_2_AND_6MONTH_CALENDAR.md`](07_EVENT_ENGINE_2_AND_6MONTH_CALENDAR.md) | Event Engine 2.0 (config-driven + rate-cap guard), 7 mini-events & lịch 26 tuần (01–06/2027). |
| `08` | [`08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md`](08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md) | Zero-Rebuild vs FE, wire `cmd 120 sub 4–7`, 96 stat writer `long`, Anti-Cheat & Audit DDL. |
| `09` | [`09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md`](09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md) | Kiểm toán bảo mật/lõi còn lại **30 lỗi mới** (`8C / 10H / 8M / 4L`). |
| `10` | [`10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md`](10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md) | Cẩm nang vá khẩn Phase 0 hợp nhất theo batch `0A–0D`, checklist & smoke test. |
| `11` | [`11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md`](11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md) | Hiệu năng, GC (`G1GC/ZGC`), thread leak, 43 bảng MySQL, 24 index draft & `my.ini`. |
| `12` | [`12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md`](12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md) | Phễu D0–D7 (`0→15B`), Newbie 7 ngày, Mentor System & cốt truyện Task `36–46`. |
| `13` | [`13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md`](13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md) | Hướng dẫn FE Unity & J2ME (Xmap `.bytes`, `cmd 120`, UI anchor, asset guard). |
| `14` | [`14_QA_AUTOMATION_AND_VPS_DEVOPS_BLUEPRINT.md`](14_QA_AUTOMATION_AND_VPS_DEVOPS_BLUEPRINT.md) | `deploy_nro.ps1`, `rollback_nro.ps1`, `pre_deploy_gate.py`, `tcp_smoke_test.py`, backup 3-2-1 & watchdog. |
| `15` | [`15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md`](15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md) | Cân bằng 3 Hành Tinh, `BAL-01..09`, dedup `intrinsic` & 36,000 trận PvP. |
| `16` | [`16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md`](16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md) | Kiểm toán `MON-01..15`, VIP 6 mốc sạch (`0` TV `457`), GiftCode Campaign & `wallet_ledger`. |
| `17` | [`17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md`](17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md) | Smart Bots (CCU auto-scale, fix `isBot` exploit), Boss AI V2 & 17 Boss Tháp/Bang. |
| `18` | [`18_ENDGAME_GEAR_CRAFTING_AND_OPTIONS_SPEC.md`](18_ENDGAME_GEAR_CRAFTING_AND_OPTIONS_SPEC.md) | 256 `item_option_template`, trần `writeByte 0–255`, 35 combine & Crafting UX 2.0. |
| `19` | [`19_FULL_DB_MAP_SHOP_SKILL_DATA_AUDIT.md`](19_FULL_DB_MAP_SHOP_SKILL_DATA_AUDIT.md) | Kiểm toán toàn DB (Map/Shop/Item/Skill/root vs `New/`), arbitrage `379` & 2 lỗi cú pháp SQL. |
| `20` | [`20_PLAYER_TELEMETRY_AND_ADMIN_BI_SPEC.md`](20_PLAYER_TELEMETRY_AND_ADMIN_BI_SPEC.md) | Telemetry `LongAdder`, rollup BI, `api_bi.php` & cảnh báo churn/kinh tế. |
| `21` | **[`21_EXECUTIVE_DECISION_SUMMARY.md`](21_EXECUTIVE_DECISION_SUMMARY.md)** | Tóm tắt điều hành 1–2 trang: Top 10 P0, so sánh Sprint 6–9 & prompt duyệt nhanh. |
| `22` | [`22_DRAGON_BALL_LORE_EVENT_COPY_PACK.md`](22_DRAGON_BALL_LORE_EVENT_COPY_PACK.md) | Gói nội dung tiếng Việt: 55 item (`<=75ch`), 64 câu chat Smart Bot, 6 Discord/3 Telegram templates, thoại NPC/Boss. |
| `23` | [`23_MULTI_CHANNEL_AND_DISASTER_SCALING_SPEC.md`](23_MULTI_CHANNEL_AND_DISASTER_SCALING_SPEC.md) | Kiến trúc đa kênh `S1+S2+Auth+Redis`, ZSET/Co-Op Lua & Runbook gộp server `<15p` rollback. |
| `24` | [`24_EXPLOIT_REPRO_AND_UNIT_TEST_HARNESS_SPEC.md`](24_EXPLOIT_REPRO_AND_UNIT_TEST_HARNESS_SPEC.md) | 43 bài test hồi quy (28 Java JUnit/standalone + 8 Python + 7 PHP CLI) & CI/CD `run_all_tests.ps1`. |
| `25` | [`25_WEB_PORTAL_UX_SEO_MOBILE_AUDIT.md`](25_WEB_PORTAL_UX_SEO_MOBILE_AUDIT.md) | 48 phát hiện UX/SEO/Mobile/CSP (`7 P0 · 20 P1 · 21 P2`): `6.78 MB` GIF, WOFF2, tiêu đề `75ch`, `matkhau` session. |

### B. 6 Tệp SQL Draft Migration (`docs/research/sql_drafts/` — `150,514 B`, `47` bảng, `31` `INSERT`/`255` dòng + `6` `UPDATE`, `0 errors`)
| Thứ tự | Tệp | Dung lượng | Trọng tâm |
|:---:|---|---:|---|
| — | [`README.md`](sql_drafts/README.md) | `21,007 B` | Thứ tự chạy, điều kiện tiên quyết, rollback & kiểm chứng tự động (`6/6 PASS, 0 errors`). |
| `Step 1` | [`draft_phase0_db_repair.sql`](sql_drafts/draft_phase0_db_repair.sql) | `16,727 B` | Vá `item 379`, 5 orphan arbs, dedup `intrinsic 208→26`, NV `164→163`/`111`, 5 cờ `web_event_state`. |
| `Step 2` | [`draft_sprint6_tower_battlepass.sql`](sql_drafts/draft_sprint6_tower_battlepass.sql) | `31,181 B` | 16 bảng: inbox, audit log, BP S1, Retention, Tower (`167,169–173`), Badges `#10–11,#20–24`, post `#126` (`1`). |
| `Step 3` | [`draft_sprint7_clanwar_codex.sql`](sql_drafts/draft_sprint7_clanwar_codex.sql) | `15,245 B` | 8 bảng: Clan War (`186–188`), Guild Boss, PvP ELO, Codex modular, Badges `#25–27,#29`, post `#127` (`1`). |
| `Step 4` | [`draft_sprint7b_event_engine_v2.sql`](sql_drafts/draft_sprint7b_event_engine_v2.sql) | `18,741 B` | 8 bảng: Event Engine 2.0 + Spec `05_` (`1964–1979`, Badges `#30–34`), post `#129` (`1`). |
| `Step 5` | [`draft_sprint8_rebirth_pet2.sql`](sql_drafts/draft_sprint8_rebirth_pet2.sql) | `16,041 B` | 4 bảng: Black Market (`1921–1929`), Ascension & Pet 2.0 (`S2b`), **`UPDATE opt 39/172`**, Badge `#28`, post `#128` (`1`). |
| `Step 6` | [`draft_sprint9_perf_newbie_monetize.sql`](sql_drafts/draft_sprint9_perf_newbie_monetize.sql) | `52,579 B` | 11 bảng: 24 index `11_`, dedup `intrinsic`, Newbie/Mentor `12_` (`1980–1983`, Task `36–46`, `#35–36`), VIP/Gift `16_` (`1984–1989`, `#37–40`), post `#130` (`1`). |

### C. Bộ Prototype & Simulation Thực Thi (`docs/research/prototypes/`)
| Tệp | Dung lượng | Chức năng / Kết quả baseline |
|---|---:|---|
| [`prototypes/README.md`](prototypes/README.md) | `4,899 B` | Hướng dẫn chạy PS 5.1 (`;`) & bảng mã thoát. |
| [`prototypes/pre_deploy_gate.py`](prototypes/pre_deploy_gate.py) | `27,963 B` | Cổng kiểm tra trước deploy (read-only). Baseline: **`OVERALL=WARN | FAIL=0 WARN=3 | EXIT=0`**. |
| [`prototypes/verify_sql_dump_health.py`](prototypes/verify_sql_dump_health.py) | `24,759 B` | Kiểm toán dump SQL + 6 drafts. Baseline: `FAIL=5 WARN=1` (`--strict-drafts EXIT=0`). |
| [`prototypes/tcp_smoke_test_client.py`](prototypes/tcp_smoke_test_client.py) | `20,877 B` | Smoke test khung `MessageSendCollect` XOR (`-27`, `120 sub 1–3`). `--self-test`: **`7/7 PASS`**. |
| [`prototypes/PRE_DEPLOY_GATE_BASELINE_REPORT.md`](prototypes/PRE_DEPLOY_GATE_BASELINE_REPORT.md) | `8,530 B` | Báo cáo quét thực tế `nro_dev_latest.sql` + Java/JS/PS1. |
| [`prototypes/simulations/README.md`](prototypes/simulations/README.md) | `7,158 B` | Tổng hợp 3 script mô phỏng & JSON kết quả (`SEED=20261225`). |
| [`sim_tower_economy_skh.py`](prototypes/simulations/sim_tower_economy_skh.py) · [JSON](prototypes/simulations/sim_results.json) | `47,969 B` | Tháp Vô Tận 100 tầng, Kinh tế 90 ngày (`S1/S2/S2b/S3`) & SKH Monte-Carlo (`N=20,000`). |
| [`sim_class_balance.py`](prototypes/simulations/sim_class_balance.py) · [JSON](prototypes/simulations/sim_class_balance.json) | `43,056 B` | Cân bằng 3 Hành Tinh, PvE/Boss & 36,000 trận PvP 1v1. |
| [`sim_guild_world_boss.py`](prototypes/simulations/sim_guild_world_boss.py) · [JSON](prototypes/simulations/sim_guild_world_boss.json) | `44,882 B` | 7 Guild Bosses (`47B`) & hiệu chỉnh World Boss Co-Op (`2.0B/player` = `16.5–18.8m`). |

### D. 8 Interactive HTML Studio Mockups (`docs/mockups/` — Standalone Zero-CDN, `8/8` `.portal-switcher`)
| # | Studio | Công dụng chính |
|:---:|---|---|
| `★` | **[`research_hub_portal.html`](../mockups/research_hub_portal.html)** | **Trang chủ Portal** — điều hướng tìm kiếm toàn bộ kho nghiên cứu, SQL, scripts & 7 tool còn lại. |
| `1` | [`feature_roadmap_studio.html`](../mockups/feature_roadmap_studio.html) | Lộ trình Sprints 6–9, lọc cờ `FEATURE_*`, Zero-Rebuild & ma trận ID. |
| `2` | [`economy_tower_balancer.html`](../mockups/economy_tower_balancer.html) | Cân bằng kinh tế 90 ngày (`S1/S2/S2b/S3`), độ khó Tháp Vô Tận 100 tầng & Pity SKH. |
| `3` | [`combat_skh_dps_simulator.html`](../mockups/combat_skh_dps_simulator.html) | Mô phỏng DPS/TTK 14 bộ SKH (`16` cấu hình) trên 5 Boss, vá 5 lỗi SKH & PvP Siêu Hạng 2.0. |
| `4` | [`liveops_event_builder_studio.html`](../mockups/liveops_event_builder_studio.html) | Lịch LiveOps 6 tháng (26 tuần), Event Builder + Rate-Cap Validator & Battle Pass / Vòng Quay. |
| `5` | [`hotfix_security_command_center.html`](../mockups/hotfix_security_command_center.html) | Trung tâm điều phối bug bảo mật/lõi/perf/DB + Batch Readiness Gates & Export checklist. |
| `6` | [`world_map_boss_codex_atlas.html`](../mockups/world_map_boss_codex_atlas.html) | Sơ đồ Warp SVG 20 map, Roster 28 Boss (`int`-safe) & Explorer tài nguyên Zero-Rebuild. |
| `7` | [`admin_bi_telemetry_dashboard.html`](../mockups/admin_bi_telemetry_dashboard.html) | Admin BI (`DEMO DATA S2b`): Gauge lạm phát, Funnel Newbie, TTK & ngưỡng cảnh báo Webhook. |
