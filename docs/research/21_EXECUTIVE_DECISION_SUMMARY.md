# Tóm Tắt Điều Hành & Quyết Định Triển Khai — Nguyễn Minh Đăng

> **Ngày lập:** 25/12/2026 · **Quy mô bộ nghiên cứu:** **26 tài liệu (`00_`–`25_`)** · **6 SQL Drafts (`150.5 KB`, `47` bảng, `0` lỗi)** · **6 Python Scripts/Sims thực thi** · **8 Zero-CDN HTML Studios**.
> **Bắt đầu duyệt trực quan tại:** **[`docs/mockups/research_hub_portal.html`](../mockups/research_hub_portal.html)** · **Mục lục gốc:** [`00_MASTER_FEATURE_ROADMAP_2026.md`](00_MASTER_FEATURE_ROADMAP_2026.md) · **Sổ tay vá khẩn:** [`10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md`](10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md).

---

## 1. Hôm Nay Làm Gì Trước? — Top 10 Hotfix `CRITICAL` (Phase 0)

> [!CAUTION]
> **Nguyên tắc sống còn:** Tuyệt đối **KHÔNG bật** Battle Pass, Chợ Đen, Tháp Vô Tận, Rank Mùa Giải hay GiftCode trước khi bịt 10 lỗ hổng dưới đây.

| # | Mức | Lỗi chí mạng (`file:line`) | Tác động nếu chưa vá | Thời gian |
|---:|:---:|---|---|:---:|
| **1** | `P0` | **Dupe Ký gửi `Gold → 457` + Arbitrage bán `457` & `379`** (`ConsignShopService`, `ShopService:1032-1099`, `BUNMA_FUTURE item 379`) | **Sập kinh tế:** 1 loop ký gửi/ngày sinh **`302.7T`** sau 90 ngày; mua `379` `5M` bán `25M` (**`+400%` ROI vô hạn**) | `2–3h` |
| **2** | `P0` | **Tạo Ngọc vô hạn & trừ sai tiền** (`Input:461-481,623-630`, `ShopService:519,980/987`, `ChuyenHoaTrangBi_Ngoc/Vang`) | Tràn `int` `FIND_PLAYER_GIFT_RUBY`, `case 77` quên trừ ngọc, `ChuyenHoa` âm vàng vô hạn | `2h` |
| **3** | `P0` | **`PlayerDAO.subvnd()` thiếu `AND vnd >= ?` + `ToriBot` xả `2.4K–4K` TV + `player_buff_item` race** | Trừ VND âm, double-grant đồ khi web claim, xả lạm phát `457` từ gói VIP4 lặp lại | `2h` |
| **4** | `P0` | **Lỗi `ban = 0` + `cmd 66` path traversal + `CHANGE_NAME` thiếu `isAdmin()` + hardcode `JAVA_BRIDGE_SECRET`** | Lệnh khóa acc lại **mở khóa**, lộ file `.png`, chiếm tên, giả mạo Bridge API | `1.5h` |
| **5** | `P0` | **Web Forum chết + lỗi UX/Session P0** (`dien-dan.php:27`, `bai-viet.php:37`, Admin `75ch` cắt `#123–#125`, `matkhau` sai session, `logo` `6.78 MB` + Google Fonts bị CSP chặn) | **Chặn 100% bài viết/bình luận**, người chơi không giữ được session đổi mật khẩu, tải trang cực nặng | `1.5h` |
| **6** | `P0` | **`Trade` stale bag dupe + `ConsignShopManager` `TRUNCATE` + `Zone` item-dupe race** | Crash mất sạch chợ ký gửi, dupe đồ khi giao dịch & nhặt đồ cùng lúc | `2h` |
| **7** | `P0` | **Tắt server 0s & sập DB ở <100 CCU** (`Maintenance:32-37`, `Mob:190` ghi DB mỗi đòn, `Player:477` leak thread, `rankings.php` không `LIMIT`) | Đóng máy chủ mất dữ liệu, treo HikariCP khi đông người, OOM PHP trang BXH | `2h` |
| **8** | `P0` | **Lệch `MASENKO` `33.09M/s`, `Service:1531` hồi 100% MP free, `intrinsic` 8× dup (208 dòng)** | Namếc Nail phá cân bằng hơn `THD 5p`, `8.05%` roll nội tại chết `id=0` | `1.5h` |
| **9** | `P0` | **Bug `CheTaoTrangBiThienSu:112-128` + `GiftCode.timeCode()` + `ThachDau` trừ đúp vàng** | Tái dùng đá nâng cấp/may mắn vô hạn, mã GiftCode hết hạn sai, thắng Thách Đấu vẫn lỗ | `1.5h` |
| **10** | `P0` | **2 lỗi cú pháp `nro_dev_latest.sql` + Drift S5 + `Bot:70` map `95` + trần `opt 256–259`** | Lỗi import dump (`L607`, `post #109/#124`), 26 item S5 trống, `opt 256–259` tràn `writeByte 255` | `1h` |

> **Sẵn công cụ kiểm chứng tự động:** Chạy ngay `python docs/research/prototypes/pre_deploy_gate.py` (`FAIL=0 WARN=3`) và `python docs/research/prototypes/verify_sql_dump_health.py` (`--strict-drafts EXIT=0`). Bộ 43 test hồi quy có sẵn tại [`24_`](24_EXPLOIT_REPRO_AND_UNIT_TEST_HARNESS_SPEC.md).

---

## 2. Đợt Cập Nhật Kế Tiếp Chọn Gói Nào? (So Sánh Sprint 6–9)

| Gói / Sprint | Nội dung trọng tâm | % Zero-Rebuild | Effort | Giữ chân (ROI) | Kinh tế / Doanh thu | Cờ `FEATURE_*` chính (mặc định `false`) |
|---|---|---:|:---:|:---:|:---:|---|
| **Sprint 6 — Nền móng & Hái quả ngọt** | Phase 0 + `draft_phase0_db_repair.sql` + Chống cheat lõi + `player_reward_inbox` + `tlGold`/Chợ Đen + Guild Hub/Boss Radar/BI + Backup 3-2-1 + Danh hiệu/Radar 60+ | **`100%`** | `M–L` | ⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ *(chặn mất tiền)* | `FEATURE_CMD120_EXT`, `FEATURE_BLACK_MARKET`, `FEATURE_BOSS_RADAR`, `FEATURE_OPS_WEBHOOK` |
| **Sprint 7 — Vòng lặp Giữ chân & LiveOps** | Battle Pass 30d (`1835`) + Điểm Danh 30d + Newbie 7d/Mentor + SKH Pity 15/`25:1` + Codex + Vòng Quay minh bạch + Event Engine 2.0 + VIP sạch + Lore Pack `22_` | **`100%`** | `M–L` | ⭐⭐⭐⭐⭐ *(D7/D30)* | ⭐⭐⭐⭐⭐ *(S2b chuẩn)* | `FEATURE_BATTLE_PASS`, `FEATURE_DAILY_CHECKIN`, `FEATURE_RETENTION_HUB`, `FEATURE_NEWBIE_7DAY`, `FEATURE_MENTOR_SYSTEM`, `FEATURE_PITY_EXCHANGE`, `FEATURE_CODEX`, `FEATURE_LUCKY_WHEEL`, `FEATURE_EVENT_ENGINE_V2`, `FEATURE_VIP_MILESTONES`, `FEATURE_GIFTCODE_CAMPAIGN` |
| **Sprint 8 — Đỉnh cao Endgame** | Tháp Vô Tận 100 tầng (`167,169–173`, timer **`240s`**) + Boss Bang 7 ngày + Siêu Hạng 2.0 ELO + World Boss Liên Khu (**`2.0B/online player`**) + Chuyển Sinh `S2b` + Crafting 2.0 | **`100%`** | `L` | ⭐⭐⭐⭐⭐ *(D30/D60+)* | ⭐⭐⭐⭐ *(sink lớn)* | `FEATURE_ENDLESS_TOWER`, `FEATURE_GUILD_BOSS`, `FEATURE_SEASONAL_PVP`, `FEATURE_WORLD_BOSS_COOP`, `FEATURE_ASCENSION`, `FEATURE_CRAFTING_2_0`, `FEATURE_TRIVIA_EVENT`, `FEATURE_STATUE_FLEX` |
| **Sprint 9 — Mở rộng Quy mô & FE** | Đệ Tử 2.0 (`BT4=11`, Evo `40/100/200` TV) + Bang Chiến (`186–188`) + Smart Bots + Task `36–46` + Đa kênh `S1+S2+Redis` (`23_`) + FE `cmd 120 sub 4–7` & 3 ô Ma Giới | **`70%`** *(30% FE)* | `L` | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐⭐ | `FEATURE_PET_2_0`, `FEATURE_CLAN_WAR`, `FEATURE_SMART_BOTS`, `FEATURE_NEW_MAPS_193_200` |

### 4 Quyết định kiến trúc đã chốt (khóa rủi ro)
1. **Giữ Option A (`int`-safe `<= 2.05B`)** cho HP/MP/Dame ở Sprints 6–8 — không phá client Unity/J2ME hiện hành.
2. **Dùng số liệu `S2b` (`1.41× G / 1.87× TV / 1.34× Gem`)** — KHÔNG dùng nháp cũ `#120` (giảm phát nặng).
3. **Giữ trần `item_option_template <= 255` (`#200`):** Dùng **`39, 172`** (`UPDATE` an toàn) + giữ **`188–190`** AS-IS; không đụng `66` (bùa 1h live) và khóa `256–259` chờ FE `writeShort`.
4. **Hiệu chỉnh World Boss Co-Op (`#215`):** Đổi từ công thức `05_§3.2` (tan chảy `1.2–1.7p`) sang **`2.0B / online player` + 9 khiên pha toàn server** (`16.5–18.8p`, `100%` tân thủ đạt Tier 1+).

---

## 3. Lệnh Duyệt Nhanh (Copy-Paste Trả Lời Ngay)

- **Duyệt vá khẩn bảo mật, kinh tế & hiệu năng (khuyến nghị làm ĐẦU TIÊN):**
  > `Duyệt Batch 0A+0B theo 10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md (vá Ký gửi, 457/379, Ruby/subvnd, ban=1, cmd 66, Trade, ConsignShopManager, Maintenance 0s, Mob:190, Player:477)`
- **Duyệt vá Web/Diễn đàn/UX, Cân bằng & DB Repair:**
  > `Duyệt Batch 0C Web/Forum + Data (sửa bai-viet.php/dien-dan.php, live_op, JAVA_BRIDGE_SECRET, matkhau session, tiêu đề Admin 160ch, tối ưu logo GIF, rankings.php LIMIT, intrinsic 8x dedup, MASENKO/Service:1531, draft_phase0_db_repair.sql + sprint5_expansion_all.sql)`
- **Duyệt mở Sprint 6 (Zero-Rebuild, kiếm tiền & giữ chân ngay):**
  > `Duyệt Sprint 6: player_reward_inbox + Battle Pass 30d (item 1835) + Tháp Vô Tận 100 tầng (timer 240s, map 167/169-173) + Chợ Đen Cuối Tuần + Boss Radar & Ops Webhook`
- **Duyệt triển khai QA, Test Harness & Sao lưu VPS:**
  > `Duyệt triển khai QA/DevOps theo 14_ & 24_ (pre_deploy_gate.py, tcp_smoke_test_client.py, ExploitRegressionTest, auto_backup_nro.ps1 3-2-1, watchdog_nro.ps1)`
- **Duyệt sửa FE đồng bộ Xmap & `cmd 120`:**
  > `Duyệt FE Sprint kế tiếp theo 13_ & 08_ (Xmap 195-196, capBits + cmd 120 sub 4 Oxy / sub 5 BP / sub 6 Tower / sub 7 Heartbeat)`
