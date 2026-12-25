# Pre-Deploy Gate & SQL Dump Health — Baseline Report

> **Ngày chạy:** 25/12/2026 · **Môi trường:** Windows PowerShell 5.1 · Python `3.12.10` · Node `v20.20.1`
> **Chế độ:** **100% read-only** trên `d:\Game\SRCGAME` (không sửa bất kỳ file production nào).

---

## 1. Tóm Tắt Thực Thi Tổng Quan

| Script | Lệnh chạy | Kết quả tổng | Exit Code |
|---|---|---|---:|
| [`pre_deploy_gate.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/pre_deploy_gate.py) | `python docs/research/prototypes/pre_deploy_gate.py --root "d:\Game\SRCGAME"` | `OVERALL: WARN` (`FAIL=0`, `WARN=3`, `PASS=4`, `INFO=2`) | **`0`** |
| [`verify_sql_dump_health.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/verify_sql_dump_health.py) *(full)* | `python docs/research/prototypes/verify_sql_dump_health.py --root "d:\Game\SRCGAME"` | `OVERALL: FAIL` (`FAIL=5`, `WARN=1`, `PASS=2`) | **`1`** |
| [`verify_sql_dump_health.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/verify_sql_dump_health.py) *(--strict-drafts)* | `python docs/research/prototypes/verify_sql_dump_health.py --root "d:\Game\SRCGAME" --strict-drafts` | `OVERALL: WARN` (`FAIL=0` across **6/6 draft SQL**, `WARN=1` dump utf8mb3) | **`0`** |
| [`tcp_smoke_test_client.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/tcp_smoke_test_client.py) | `python docs/research/prototypes/tcp_smoke_test_client.py --self-test` | **`7/7 PASSED`** (XOR + 2B/3B framing + `-27` + `120 sub 1-3` + loopback TCP) | **`0`** |

*(Chế độ JSON của `pre_deploy_gate.py --json` đã kiểm chứng parse hợp lệ: `JSON_OK overall= WARN checks= 9 exit= 0`.)*

---

## 2. Kết Quả Baseline — `pre_deploy_gate.py`

| Check | Status | Chi tiết xác minh trực tiếp |
|---|---|---|
| `utf8_no_bom` | **PASS** | Quét **734** file text trên `src/`, `web/`, `scripts/`, `docs/research/`: **0 BOM**, **0 invalid UTF-8**, **0 unreadable** *(file bị khóa ACL `beacon.min.js` không nằm trong tập đọc được của `os.walk` — xem ghi chú dưới)*. |
| `java_delimiters` | **PASS** | Quét **608** file `.java` trong `src/`: **0** lỗi mất cân bằng `()`, `{}`, `[]`, string/char/text block/comment. |
| `event_shadowing` | **INFO** | Chủ sở hữu field `PlayerEvent event`: **`['Player']`**. **0** tham chiếu bị shadowing trong class/subclass của `Player`; còn **52** tham chiếu `event.EventManager.` ở các file không kế thừa `Player` *(khuyến nghị `import event.EventManager;` để tránh rủi ro tương lai)*. |
| `writebyte_option_ceiling` | **WARN** | Phát hiện đúng **18** vị trí `writeByte(...optionTemplate.id...)` (trần `0–255`): `InventoryService.java` (3), `Service.java` (4), `Trade.java` (2), `ShopService.java` (6), `ConsignShopService.java` (3). **0** `item_option_template > 255` đang active trên **6** draft SQL! |
| `node_syntax` | **PASS** | `node --check` pass **15/15** file JS truy cập được trong `web/`. *(Lưu ý: `web/external/static.cloudflareinsights.com/beacon.min.js` có NTFS `PermissionError` khi đọc trực tiếp trên máy local.)* |
| `datagame_versions` | **PASS** | Đọc trực tiếp từ `src/data/DataGame.java`: **`vsData=13, vsMap=5, vsItem=17, vsSkill=1, vsRes=1`**. |
| `ps1_mysql_and_posts_polarity` | **INFO** | Quét **2** file `.ps1` (`scripts/auto_backup_nro.ps1`, `scripts/vps_ddos_hardening.ps1`): **0** pipe bị cấm `Get-Content \| mysql`. Có **11** file SQL động tới bảng `posts` — nhắc cực **`posts.trangthai`: `0 = VISIBLE`, `1 = HIDDEN/DRAFT`** (`web/includes/events_live.php:687-692`). |
| `tile_map_parity` | **WARN** | `data/map/tile_map_data/` = **182** file vs `New/data/map/tile_map_data/` = **179** file → **thiếu `['193', '195', '196']` trong `New/`** (`only_in_New=[]`). |
| `hardcoded_secrets` | **WARN** | Quét **656** file code/config — **4** cảnh báo *(giá trị thật đã redact)*: `src/server/webadmin/WebAdminServer.java:44` (`JAVA_BRIDGE_SECRET_FIELD`, len=33), `web/config/config.php:64,78` (`JAVA_BRIDGE_SECRET_LITERAL`, len=33), `scripts/auto_backup_nro.ps1:44` (`CLI_DB_PASSWORD_FLAG`, len=13 `-p$DbPassword`). |

---

## 3. Kết Quả Baseline — `verify_sql_dump_health.py`

> **Lưu ý:** Chế độ `full` trả **`EXIT=1`** là **đúng kỳ vọng** trên dump baseline chưa vá `sql/nro_dev_latest.sql`.

| Check | Status | Phát hiện xác minh trực tiếp |
|---|---|---|
| `item_shop_option_cols` | **FAIL** | Parse **1.431** tuple tại `sql/nro_dev_latest.sql:607` (mong đợi 4 cột): **11** tuple lỗi chỉ có 3 cột (bắt đầu từ tuple #1421 `(1008,50,10)` đến `(1010,108,5)`). |
| `posts_splicing_quotes` | **FAIL** | `sql/nro_dev_latest.sql:1075`: **4** lỗi splicing/quote/cột — post **`#109`** bị cắt cụt ngay sau `chiêu 3,` và nối thẳng vào `(124,'[CẬP NHẬT SPRINT 5]...` không đóng nháy/tuple (`cols=5` vs expected **`11`**). |
| `intrinsic_duplicates` | **FAIL** | Bảng `intrinsic`: **208** dòng / **26** ID duy nhất → **trùng lặp đúng `8.0×`** cho toàn bộ 26 ID (`0..25`). |
| `item_shop_arbitrage` | **FAIL** | Quét **838** dòng `item_shop` (đúng thứ tự cột `id, tab_id, temp_id, is_new, is_sell, type_sell, cost, icon_spec, create_time`): **1 LIVE arbitrage** (`id=515`, `tab_id=20`, item `379` *Máy dò Capsule kì bí*, mua **`5,000,000`** → bán lại **`25,000,000`**, lãi **`+20,000,000`/click**); **5 orphan-tab arbitrage** ngủ đông (`id=537` tab `24`, `id=570, 571, 573, 574` tab `26`, lãi `+42.5M` đến `+125.0M`/click); tổng orphan rows: **`tab_id=24`: 21 dòng, `tab_id=26`: 5 dòng**. |
| `item_template_sprint5_drift` | **FAIL** | Kiểm tra **26** ID Sprint 5 (`1896–1898, 1930–1932, 1940–1959`): **26/26 trống** (`name=''` hoặc `icon_id=0`), **0** thiếu dòng. |
| `utf8mb3_and_emoji_traps` | **WARN** | **7** dòng khai báo `utf8mb3` trong `sql/nro_dev_latest.sql` (dòng `342, 755, 756, 990, 991, 1199, 1342`) và **17** dòng chứa ký tự UTF-8 4-byte (`> U+FFFF` / emoji, ví dụ dòng `1075` có `58` emoji như `U+1F4E3`, `U+1F6CE`, `U+1F525`; và các dòng trong `scripts/forum_seed_posts.sql`). |
| `scripts_sql_health` | **PASS** | Validate **17** file `scripts/*.sql`: **0 lỗi, 0 cảnh báo**. |
| `draft_sql_health` | **PASS** | Validate **6/6** file `docs/research/sql_drafts/*.sql`: **0 lỗi, 0 cảnh báo, 0 active `item_option_template > 255`**! *(Danh sách: `draft_phase0_db_repair.sql`, `draft_sprint6_tower_battlepass.sql`, `draft_sprint7_clanwar_codex.sql`, `draft_sprint7b_event_engine_v2.sql`, `draft_sprint8_rebirth_pet2.sql`, `draft_sprint9_perf_newbie_monetize.sql`.)* |

---

## 4. Kết Quả Self-Test — `tcp_smoke_test_client.py --self-test`

Khớp byte-for-byte với `src/network/MessageSendCollect.java` (`curR`/`curW`, 2B BE, 3B LE `(b - 128)` cho 7 lệnh `-32, -66, -74, 11, -67, -87, 66`), `src/network/KeyHandler.java` (`cmd -27`), và `src/server/ServerManager.java` (`cmd 120 sub 1-3`):

- `[PASS] xor_rolling_cipher_roundtrip` (`{0}`, `"NRO"`, 7B random, wrap-around 5 gói)
- `[PASS] frame_2byte_pre_and_post_key` (`0, 1, 255, 300, 4096, 16384 B`)
- `[PASS] frame_3byte_all_7_extended_cmds` (cả 7 lệnh, bao gồm payload `70,000 B` > `65,535 B`)
- `[PASS] cmd_neg27_handshake_codec` (`{0}`, `"NRO"`, 7B random)
- `[PASS] cmd_120_sub_1_2_3_codec` (legacy 1B + `capBits` 5B + tiếng Việt UTF-8 + signed `zoneId=-1`)
- `[PASS] oversize_packet_guard_16384` (từ chối khung chuẩn `> 16,384 B`)
- `[PASS] loopback_tcp_e2e_handshake` (socket thật `127.0.0.1:0`: `-27` → `120 sub 1` → `120 sub 3`)
- **Tổng:** **`7/7 PASSED | EXIT=0`**

---

## 5. Hành Động Ưu Tiên (Theo Baseline Thật)

1. **P0 — Vá dump `sql/nro_dev_latest.sql`** (line `607`, `posts #109/#124` line `1075`, `intrinsic` 8× dedup, `item_shop 515` + 5 orphan arbitrage rows, Sprint 5 `item_template` re-apply) — xem `docs/research/sql_drafts/draft_phase0_db_repair.sql`.
2. **P1 — Đổi secret & bỏ `-p$DbPassword` CLI** tại `WebAdminServer.java:44`, `web/config/config.php:64,78`, `scripts/auto_backup_nro.ps1:44` (chuyển sang `--defaults-extra-file=`).
3. **P1 — Đồng bộ map tiles `193, 195, 196`** từ `data/map/tile_map_data/` sang `New/data/map/tile_map_data/`.
4. **P2 — Khóa trần `writeByte` (18 site)** trước khi kích hoạt bất kỳ `item_option_template > 255` nào, và chuẩn hóa `utf8mb3` → `utf8mb4` cho các bảng chứa emoji.
