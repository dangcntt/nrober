# SQL Draft Migrations — Phase 0 Repair & Sprints 6, 7, 7B, 8 & 9 (`docs/research/sql_drafts/`)

> **Trạng thái:** `DRAFT ONLY` — Chỉ phục vụ rà soát kiến trúc & kiểm thử trên môi trường dev/staging. **KHÔNG** import trực tiếp lên production khi chưa hoàn tất các điều kiện tiên quyết bên dưới và chưa duyệt Phase 0 hotfix (`10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md`).
> **Tương thích:** `MySQL 8.0+` / `MariaDB 10.3+` · `UTF-8 (no BOM)` · `SET NAMES utf8mb4;` · **Idempotent** (`CREATE TABLE IF NOT EXISTS`, `INSERT ... ON DUPLICATE KEY UPDATE`, `JSON_MERGE_PATCH`, `INFORMATION_SCHEMA`-guarded `ALTER TABLE` / dedup procedures).
> **Quan trọng về `posts.trangthai`:** Đã xác minh trực tiếp tại `web/includes/events_live.php:687-692` — **`trangthai = 0` là HIỂN THỊ (visible)**, **`trangthai = 1` là ẨN / DRAFT (hidden)**! Toàn bộ bài viết nháp `#126–#130` đều đặt **`trangthai = 1`**.

---

## 1. Danh Mục Tệp & Tổng Quan Bảng

| Tệp SQL Draft | Dung lượng | Bảng mới (`CREATE TABLE`) | Câu lệnh `INSERT` | Ghi chú trọng tâm |
|---|---:|---:|---:|---|
| [`draft_phase0_db_repair.sql`](draft_phase0_db_repair.sql) | 16,727 B | **0** *(backup guard `intrinsic_backup_20261225`)* | 1 (`1` dòng) + 4 `UPDATE` | **BƯỚC ÁP DỤNG ĐẦU TIÊN (Phase 0):** Vá arbitrage LIVE `item_shop 515` (`item 379`: `5M → 25M`), tắt `is_sell=0` 5 dòng orphan arbitrage (`tab_id 24/26`: `537, 570, 571, 573, 574`), dọn trùng `8×` `intrinsic` (`208 → 26` + `PRIMARY KEY (id)`, an toàn/no-op với `draft_sprint9`), sửa `task_sub_template` `ducvupro=164` (`map 162→163`) & `ducvupro=111` (`35K→10K`), backfill 5 cờ `web_event_state` (`JSON_MERGE_PATCH`), kèm **Manual Dump-Repair Checklist** (`line 607`, `posts #109/#124`, `sprint5_expansion_all.sql §3`). |
| [`draft_sprint6_tower_battlepass.sql`](draft_sprint6_tower_battlepass.sql) | 31,181 B | **16** | 7 (`96` dòng) | Backfill 5 cờ `web_event_state` (`#117`), `player_reward_inbox`, `feature_flag_schedule`, `security_audit_logs`, `player_suspicion_scores`, Battle Pass S1 (`item 1835` + `1901–1920`), Retention (`daily_checkin_log`, `daily_quest_progress`, `wheel_spin_log`, `referral_log`, `skh_pity_tracker`), Endless Tower (`tower_progress`, `tower_weekly_rank`, `map 167, 169–173`), `data_badges #10–11, #20–24`, `posts #126` (`trangthai=1`). |
| [`draft_sprint7_clanwar_codex.sql`](draft_sprint7_clanwar_codex.sql) | 15,245 B | **8** | 5 (`16` dòng) | Mở rộng an toàn bảng `clan` (`war_points`, `treasury_gold`, `last_war_territory`), Clan War & Weekly Guild Boss (`clan_territory`, `clan_war_log`, `clan_boss_state`, `clan_boss_contrib`, **draft `map 186–188`**), Seasonal PvP ELO (`pvp_season_stats`, `pvp_match_log`), Collection Codex modular (`codex_entry_template`, `player_codex_progress`), `data_badges #25–27, #29`, `posts #127` (`trangthai=1`). |
| [`draft_sprint7b_event_engine_v2.sql`](draft_sprint7b_event_engine_v2.sql) | 18,741 B | **8** | 4 (`23` dòng) | Event Engine 2.0 (`event_definitions`, `event_drop_rules`, `event_npc_overrides`, `event_shop_offers`, `event_reward_milestones`, `event_milestone_claims`, `event_mini_schedule`, `event_audit_logs`), dòng mẫu `NOEL_2027_DRAFT` (`status='DRAFT'`), 3 cờ `web_event_state` mới (`FEATURE_EVENT_ENGINE_V2`, `FEATURE_WEEKLY_MINI_EVENTS`, `FEATURE_EVENT_AUTO_POSTS`), đối soát tài nguyên tách biệt `05_` (`item 1964–1979`, `data_badges #30–34`), `posts #129` (`trangthai=1`). |
| [`draft_sprint8_rebirth_pet2.sql`](draft_sprint8_rebirth_pet2.sql) | 16,041 B | **4** | 4 (`16` dòng) + 2 `UPDATE` | Black Market cuối tuần (`black_market_stock`, `black_market_purchases`, `item 1921–1929`), Ascension CS1–CS5 chuẩn **`S2b`** (`player_ascension`, `data_badges #28`), Pet 2.0 chuẩn **`S2b`** (`pet_evolution`), **`writeByte`-safe `item_option_template` `39, 172`** (`256–259` bị khóa/comment chờ `writeShort` FE rebuild; loại trừ `66` vì có 30 dòng `item_shop_option`!), `posts #128` (`trangthai=1`). |
| [`draft_sprint9_perf_newbie_monetize.sql`](draft_sprint9_perf_newbie_monetize.sql) | 52,579 B | **11** | 10 (`103` dòng) | **24** index hiệu năng `INFORMATION_SCHEMA`-guarded (`11_`), dọn trùng `8×` bảng `intrinsic` (`208 → 26`, backup `intrinsic_backup_20261225`, `ADD PRIMARY KEY (id)` từ `15_`, tự skip nếu Phase 0 đã chạy), Tân Thủ 7 Ngày (`newbie_7day_*`, `0` TV `457`, `opt 30`), Sư Đồ (`mentor_*`), `item 1980–1989`, `data_badges #35–40`, mở rộng `player_reward_inbox.source` ENUM (`NEWBIE_7DAY`, `MENTOR`, `VIP_MILESTONE`, `GIFTCODE`), hotfix `NV 35` (`ducvupro=164 → map 163`) + chính tuyến `36–45` (`ducvupro 166–218`, `53` dòng), **Monetization phi-P2W & GiftCode (`16_`):** `wallet_ledger`, `payment_webhook_events`, `chargeback_cases`, `vip_milestone_*`, `giftcode_campaigns`, `giftcode_redemptions`, 4 cờ `FEATURE_* = false`, `posts #130` (`trangthai=1`, gộp `#141`). |
| **Tổng cộng (6 drafts)** | **150,514 B** | **47** | **31 (`255` dòng) + 6 `UPDATE`** | **0 lỗi cấu trúc · 0 xung đột ID/icon/effect · 0 option hoạt động `> 255` · 0 thay đổi `part` · 24 index kiểm chứng.** |

---

## 2. Điều Kiện Tiên Quyết (Bắt Buộc Trước Khi Áp Dụng)

1. **Sao lưu toàn bộ DB hiện tại:** `mysqldump --single-transaction --routines --triggers nro > backup_pre_sprint6.sql`.
2. **Đồng bộ Sprint 5 drift (từ `#124`):**
   - Chạy lại [`scripts/sprint5_expansion_all.sql`](../../../scripts/sprint5_expansion_all.sql) (mục 3–5) để khôi phục 26 dòng `item_template` đang trống trong `sql/nro_dev_latest.sql` (`1896–1898`, `1930–1932` BT4, `1940–1959` ĐTS).
   - Copy `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/`.
3. **Hoàn tất Phase 0 Hotfix trước khi bật bất kỳ cờ `FEATURE_*` nào:**
   - Bảo mật/Web: đồng bộ `live_op` ↔ `server_runtime_action`, xoay `JAVA_BRIDGE_SECRET`, khóa `onlinePl` / ngừng dùng `player_buff_item` cho người chơi, vá `PlayerService.java:254` (`ban = 1`), sửa `web/bai-viet.php:35-37` & `web/dien-dan.php:22-24` (`SEC-05`).
   - Kinh tế: vá dupe `ConsignShopService` (vàng ↔ TV `457`), thống nhất giá bán `457` (`37M` vs `500M`), vá dupe Ruby (`ShopService:519`, `Input.java:623-630`), sửa `tlGold`, `randTempItemKichHoat()` (`20%` đều), các chỗ cắt `(int)` ở `Mob.java`.
   - Clan/PvP: vá `Clan.java:408-420,494-496`, `ClanService.java:173-206`, `ThachDau.java`, `SuperRank*.java`.
   - Event Engine 2.0 (Sprint 7B): triển khai `EventConfigValidator` (chặn `457` rơi từ quái thường, trần `rate_bp <= 500`/rule, `<= 1500`/map, khóa `opt 30` thưởng sự kiện).
   - Pet/BT4 (Sprint 8): thêm `ConstPlayer.HOP_THE_PORATA4 = 11` *(tuyệt đối không dùng `10` vì đã là `HOP_THE_GOGETA`!)*; giữ toàn bộ `item_option_template` hoạt động **`<= 255`** (do 18 điểm gửi gói tin dùng `writeByte(optionTemplate.id)` — `256–259` sẽ tự wrap về `0–3` nếu chưa nâng cấp giao thức FE sang `writeShort()`!). Bump `DataGame.vsItem` (`17 → 18`) khi áp dụng đổi tên `39, 172`.
   - Bản đồ Bang Chiến (Sprint 7): tạo hoặc sao chép `tile_map_data` & `item_bg_map_data` cho **`186, 187, 188`** trước khi bật `FEATURE_CLAN_WAR=true`.
   - Hiệu năng / Tân thủ / Chính tuyến / Monetization (Sprint 9): giữ `EventManager.java:358,398` clamp ở `35` cho tới khi nối hook `NV 36–45`; vá `Service.java:1531` (`MP refill`), `GiftCodeService.java:71-73`, `PlayerDAO.java:40,1091-1129` (`SEC-04` `subvnd`), `OngGohan.java:58-102`, `TaskService.java:321,904,1264,1545-1597`, `NPoint.java:1665` (`tdTriTue4`), và chỉ cấp quyền `SELECT, INSERT` trên `wallet_ledger` ở production.

---

## 3. Thứ Tự Áp Dụng (Staging → Production)

```text
Step 0: Full mysqldump backup + verify MySQL >= 8.0 or MariaDB >= 10.3 (JSON_MERGE_PATCH)
        + Complete Manual Dump-Repair Checklist (sql/nro_dev_latest.sql line 607, posts #109/#124)
        if importing from scratch!
Step 1: draft_phase0_db_repair.sql                  (FIRST APPLY STEP: arbitrage fixes + intrinsic
                                                     dedup/PK + task_sub 164/111 + 5-flag backfill)
Step 2: scripts/sprint5_expansion_all.sql           (§3-§5: restore 26 Sprint 5 items, Chi Chi, maps 195/196)
Step 3: draft_sprint6_tower_battlepass.sql          (Phase 0 sync + infra + BP + Retention + Tower)
Step 4: draft_sprint7_clanwar_codex.sql             (Clan War + Guild Boss + PvP ELO + Codex draft)
Step 5: draft_sprint7b_event_engine_v2.sql          (Event Engine 2.0 + doc 05_ disjoint items/badges)
Step 6: draft_sprint8_rebirth_pet2.sql              (Black Market + Ascension S2b + Pet 2.0 S2b)
Step 7: draft_sprint9_perf_newbie_monetize.sql      (24 Perf indexes + intrinsic guard no-op + Newbie 7D +
                                                     Mentor + Task 36-45 + VIP/GiftCode/Wallet Ledger)
Step 8: Verify item_shop 515 cost>=25M & 5 orphan arbitrage is_sell=0, `trangthai=1` (hidden) on
        posts #126-#130, NOEL_2027_DRAFT & giftcode samples status='DRAFT', `intrinsic` = 26 rows w/ PK
        (`intrinsic_backup_20261225` preserved), and all new FEATURE_* flags = false until staged rollout
```

> **Lưu ý đồng nhất ngữ nghĩa trước khi go-live:**
> - Hai cặp placeholder tách biệt ID/icon: `1909` (S6 *Mảnh Set Hủy Diệt*) vs `1964` (`05_` *Mảnh Bảo Hiểm SKH*), và `1913` (S6 *Vé Đổi Nội Tại Miễn Phí*) vs `1979` (`05_` *Vé Đổi Nội Tại dự phòng*). Khi nối code Java cần chọn 1 ID chuẩn duy nhất cho mỗi cơ chế.

---

## 4. Ma Trận Cấp Phát ID & Hiệu Ứng Đã Xác Minh (100% Disjoint)

| Tài nguyên | Đã chiếm (Cấm đụng) | Sprint 6 | Sprint 7 | Sprint 7B (`05_`/`07_`) | Sprint 8 | Sprint 9 (`11_`/`12_`/`15_`/`16_`) | Ghi chú kiểm chứng |
|---|---|---|---|---|---|---|---|
| **`item_template`** | `1835` (tái dùng), `1896–1898`, `1900`, `1930–1932`, `1940–1959`, `1960` | **`1901–1920`** | — | **`1964–1979`** | **`1921–1929`** | **`1980–1989`** | Trong dump gốc, `1901–1929`, `1964–1979`, `1980–1989` đều là placeholder rỗng (`TYPE=75, NAME='', icon_id=0`); ghi đè bằng `ON DUPLICATE KEY UPDATE`. Tất cả `description <= 75` ký tự. |
| **`icon_id` (x1+x4)** | Các icon đang dùng trong DB | **`15623–15642`** | — | **`15652–15659` & `14449–14456`** | **`15643–15651`** | **`14457–14466`** | **55/55** icon duy nhất có mặt ở **cả** `New/data/icon/x1` và `x4`, `0` trùng giữa 5 draft/DB/S5. |
| **`item_option_template`** | `0–255` (`251–254` THD, `255` Dư ảnh; **`66` có 30 dòng `item_shop_option` `id 435–464`!**) | — | — | — | **`39, 172`** (`UPDATE` wire-safe `<=255`); *`188–190` giữ nguyên AS-IS*; **`256–259` BLOCKED** | — | **Đã vá trần `writeByte 0–255` (`#182/#191`):** 18 call site mạng ghi `writeByte(optionTemplate.id)`. `39` & `172` xác minh **0** tham chiếu DB/Java; `256–259` đã comment khóa `[BLOCKED UNTIL writeShort FE REBUILD]`. |
| **`map_template`** | `168`, `183–185`, `193, 195–197, 200` | **`167, 169–173`** | **`186–188`** | — | — | — | `167, 169–173` đủ `tile_map_data` + `item_bg_map_data` ở cả root & `New/`. **`186–188` thiếu file đĩa** (cảnh báo dự kiến). |
| **`data_badges`** | `1–9, 12–19` (`AUTO_INCREMENT=223`) | **`10–11, 20–24`** | **`25–27, 29`** | **`30–34`** | **`28`** | **`35–40`** | **Luôn ghi rõ PK `id`**. Cột `NAME` là `utf8mb3` (không dùng emoji 4-byte!). |
| **`data_badges.idEffect`** | `218–226, 228, 230, 240, 242–243, 247, 253, 256` | **`231–237`** | **`238, 239, 241, 244`** | **`246, 248, 249, 252, 254`** | **`245`** | **`250–251, 201, 202, 204, 205`** | **23/23** có đủ `data/effdata/DataEffect_*` + `New/data/effect/x1` + `x4`, `0` trùng. |
| **`task_main` / `task_sub`** | `0–35` / `1–165` (`36`/`166` sentinel) | — | — | — | — | **`36–46` / `166–218`** | `53` dòng `ducvupro` liên tiếp, hotfix `164 → map 163`. |
| **`posts`** | `...123, 124, 125` (`AUTO_INCREMENT=126`) | **`#126`** | **`#127`** | **`#129`** | **`#128`** | **`#130`** *(gộp `#141`)* | Đặt sẵn **`trangthai = 1`** (ẩn theo `events_live.php:687-692`). Đổi về `0` khi mở live! |
| **`part`** | `0–2171` (gồm `2166–2171` Sprint 5) | — | — | — | — | — | Không chạm `part`. |

---

## 5. Lưu Ý Về Giá Trị Kinh Tế (`S2b Calibrated` — Nguồn `#125`)

- **Ascension CS1–CS5 (`draft_sprint8`):** CS1 `5B` · CS2 `12B` · CS3 `25B` · CS4 `45B` · CS5 `75B` vàng thô (kèm ngọc & nguyên liệu Boss). **KHÔNG** dùng nháp cũ `#120` (`520B` vàng làm giảm phát nặng `S2`).
- **Pet 2.0 Evo (`draft_sprint8`):** Tier 1 `40 TV` · Tier 2 `100 TV` · Tier 3 `200 TV` (kèm ngọc & Hồn Bông Tai `934`).
- **Endless Tower (`draft_sprint6`):** Timer tầng Boss = **`240s`** (vì Build D `THD 5p` solo F100 mất `204.5s`, vượt timer `180s` cũ).
- **Black Market (`draft_sprint8`):** Giới hạn tồn kho server + gắn `opt 30` (không giao dịch), mở **sink Hồng ngọc (Ruby)** đầu tiên của server.
- **Event Engine 2.0 (`draft_sprint7b`):** Dùng basis points `1..10000` (không truncate `int`), chặn `457` rơi từ quái thường, dòng mẫu `NOEL_2027_DRAFT` giữ `status = 'DRAFT'`.
- **Tân Thủ 7 Ngày, Sư Đồ & VIP Phi-P2W (`draft_sprint9`):** Toàn bộ quà `newbie_7day_rewards` (`7.6M` vàng, `1,230` ngọc) và `vip_milestone_config` (`100K → 5M VND`, `3,450` ngọc, tập trung QoL/ngoại trang) đều **`0` Thỏi vàng `457`**, **100% `opt 30`** khóa giao dịch. GiftCode mẫu (`TANTHU2027_DRAFT`, `COMEBACK14_DRAFT`) giữ `status = 'DRAFT'`.

---

## 6. Ghi Chú Rollback (An Toàn Dữ Liệu)

1. **Rollback ưu tiên (Live, 0 mất dữ liệu):** Tắt cờ tương ứng trong `event_config.properties` / `web_event_state` (đặt `false`), giữ `EventManager` clamp = `35`, và đặt `posts #126–#130` về **`trangthai = 1`** (ẩn).
2. **Rollback Schema (chỉ dùng trên Staging hoặc trước khi có dữ liệu người chơi thực):**
   - **Sprint 9:** `DROP TABLE IF EXISTS giftcode_redemptions, giftcode_campaigns, vip_milestone_claims, vip_milestone_config, chargeback_cases, payment_webhook_events, wallet_ledger, mentor_weekly_log, mentor_relations, newbie_7day_progress, newbie_7day_rewards;` · xóa `data_badges WHERE id BETWEEN 35 AND 40`, `posts WHERE id = 130`; trả `item_template 1980–1989` về `TYPE=75, NAME='', icon_id=0`; xóa `task_sub_template WHERE ducvupro BETWEEN 167 AND 218` & `task_main_template WHERE id BETWEEN 37 AND 46` (khôi phục sentinel `36`/`166`, tùy chọn trả `ducvupro=164` nếu cần); giữ lại **`intrinsic_backup_20261225`** để restore `intrinsic` nếu cần; chỉ mục hiệu năng có thể giữ nguyên hoặc `DROP INDEX` theo tên trong Mục 2 của file SQL.
   - **Sprint 8:** `DROP TABLE IF EXISTS pet_evolution, player_ascension, black_market_purchases, black_market_stock;` · xóa `data_badges WHERE id = 28`, `posts WHERE id = 128`; khôi phục `item_option_template`: `UPDATE item_option_template SET NAME = '<Cập nhật bản mới để xem>' WHERE id = 39;` và `UPDATE item_option_template SET NAME = '#' WHERE id = 172;`; *(nếu từng mở comment `256–259`, xóa thêm `WHERE id BETWEEN 256 AND 259`)*; trả `item_template 1921–1929` về `TYPE=75, NAME='', icon_id=0` (hoặc restore từ dump).
   - **Sprint 7B:** `DROP TABLE IF EXISTS event_audit_logs, event_mini_schedule, event_milestone_claims, event_reward_milestones, event_shop_offers, event_npc_overrides, event_drop_rules, event_definitions;` · xóa `data_badges WHERE id BETWEEN 30 AND 34`, `posts WHERE id = 129`; trả `item_template 1964–1979` về `TYPE=75, NAME='', icon_id=0`.
   - **Sprint 7:** `DROP TABLE IF EXISTS player_codex_progress, codex_entry_template, pvp_match_log, pvp_season_stats, clan_boss_contrib, clan_boss_state, clan_war_log, clan_territory;` · xóa `data_badges WHERE id IN (25,26,27,29)`, `map_template WHERE id IN (186,187,188)`, `posts WHERE id = 127`; gỡ 3 cột thêm trên `clan` nếu chưa dùng (`war_points`, `treasury_gold`, `last_war_territory`).
   - **Sprint 6:** `DROP TABLE IF EXISTS tower_weekly_rank, tower_progress, skh_pity_tracker, referral_log, wheel_spin_log, daily_quest_progress, daily_checkin_log, bp_xp_log, bp_claim_ledger, bp_progress, bp_reward_config, bp_season, player_suspicion_scores, security_audit_logs, feature_flag_schedule, player_reward_inbox;` · xóa `data_badges WHERE id IN (10,11,20,21,22,23,24)`, `map_template WHERE id IN (167,169,170,171,172,173)`, `posts WHERE id = 126`; trả `item_template 1901–1920` về `TYPE=75, NAME='', icon_id=0`.
   - **Phase 0 Repair (`draft_phase0_db_repair.sql`):** `intrinsic` khôi phục từ **`intrinsic_backup_20261225`** nếu cần; `task_sub_template` trả `ducvupro=164 map=162`, `ducvupro=111 notify='Nâng sức đánh gốc lên 35K'`; `web_event_state` gỡ key bằng `JSON_REMOVE(events_json, '$.FEATURE_...')`; *không khuyến nghị* hoàn tác `item_shop 515` về `5M` hay bật lại 5 dòng orphan arbitrage `tab_id 24/26`.

---

## 7. Báo Cáo Kiểm Chứng Tự Động (`scratch\verify_sql_drafts.py`)

Kiểm tra thực thi lúc `2026-12-25` trên **toàn bộ 6 tệp SQL draft (`phase0, 6, 7, 7b, 8, 9`)**:

- **Encoding & cú pháp:** Cả 6 tệp hợp lệ UTF-8, **không BOM**, đủ `SET NAMES utf8mb4;`, cân bằng dấu nháy đơn và ngoặc trên mọi câu lệnh (hỗ trợ cả `DELIMITER $$`), **không** chứa `DROP TABLE` thường hay `TRUNCATE` (chỉ `DROP PROCEDURE IF EXISTS _nro_*` và `DROP TEMPORARY TABLE`), mọi `CREATE TABLE` (trừ backup guard trong procedure) có `IF NOT EXISTS`, mọi `INSERT` có `ON DUPLICATE KEY UPDATE`.
- **Kiểm chứng riêng Phase 0 (`draft_phase0_db_repair.sql`):** Xác nhận đủ bản vá `item_shop 515` (`cost = 25,000,000`), khóa `is_sell = 0` đúng 5 cặp orphan arbitrage (`537/24/559`, `570/26/555`, `571/26/556`, `573/26/563`, `574/26/561`), guard `intrinsic_backup_20261225` + `ADD PRIMARY KEY (id)`, `task_sub_template` `164 → map 163` & `111 → 10K`, `web_event_state` 5 cờ qua `JSON_MERGE_PATCH`, và Manual Dump-Repair Checklist (`line 607`, `posts #109/#124`, `sprint5_expansion_all.sql`).
- **Khớp DDL, JSON & Polarity:** 100% `INSERT` khớp số cột & tên cột của `sql/nro_dev_latest.sql` (43 bảng gốc) và DDL draft; tất cả `varchar(N)` hợp lệ (`description <= 75`, `NAME <= 55`, `tieude <= 160`); tất cả cột JSON (gồm 10 cột JSON Event Engine 2.0, `newbie_7day_rewards`, `vip_milestone_config`, `giftcode_campaigns`) hợp lệ; `newbie_7day_rewards` & `vip_milestone_config` đạt **`0` Thỏi vàng `457` & `100% opt 30`**; mẫu `giftcode_campaigns` đều `status='DRAFT'`; `data_badges` không chứa ký tự 4-byte (`utf8mb3`-safe); **toàn bộ `posts #126–#130` có `trangthai = 1` (hidden draft)**.
- **Kiểm chứng 24 chỉ mục & `task_sub_template`:** `24/24` lời gọi `_nro_add_index_if_missing` tham chiếu đúng bảng & cột thực tế, **0** trùng tên/tổ hợp cột với 17 index gốc hoặc lẫn nhau; `task_sub_template` đủ **`53` dòng liên tiếp `ducvupro 166..218`**.
- **Chống xung đột ID / Icon / Effect (Baseline + Sprint 5 + 6 Drafts):**
  - **Bảng mới:** `47` bảng (**0** trùng lặp với 43 bảng gốc).
  - `item_template`: `1901–1929`, `1964–1989` (**55/55** icon `14449..14466, 15623..15659` duy nhất đủ `x1+x4`, **0** va chạm).
  - `item_option_template`: **`>255 active options = []`** (**`writeByte 0–255` wire-safe fix!** `draft_sprint8_rebirth_pet2.sql` chỉ có 2 `UPDATE` có điều kiện trên slot chết sạch **`39, 172`**; loại trừ `66` vì có 30 dòng `item_shop_option` `id 435–464`; giữ nguyên `188–190` AS-IS cho Đệ tử 2.0; `INSERT 256–259` đã comment khóa `[BLOCKED UNTIL writeShort FE REBUILD]`).
  - `map_template`: `167, 169–173, 186–188` (**0** va chạm).
  - `data_badges`: `10, 11, 20–40` (**23/23** `idEffect` `201, 202, 204, 205, 231–239, 241, 244–246, 248–252, 254` duy nhất đủ `data/effdata/DataEffect_* + New/data/effect/x1 + x4`, **0** va chạm).
  - `posts`: `126, 127, 128, 129, 130` (**0** va chạm `#124–#125`).
  - `part`: không sửa đổi.
- **Kết quả:** **`ALL CHECKS PASSED (6/6 drafts, 0 ERRORS, 6 EXPECTED WARNINGS, >255 active options = [])`** — 6 cảnh báo dự kiến cho `map 186, 187, 188` thiếu `tile_map_data` & `item_bg_map_data` trên đĩa (`root=False, New=False`).
