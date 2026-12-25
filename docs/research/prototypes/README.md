# NRO SRCGAME — Read-Only QA / Ops Prototypes

Bộ **3 công cụ Python 3.12 độc lập (pure stdlib, 100% read-only)** phục vụ kiểm tra trước deploy, xác thực sức khỏe dump SQL và smoke-test giao thức TCP NRO.

> **Chuẩn shell:** Windows PowerShell **5.1** — chỉ dùng `;` và kiểm tra `$LASTEXITCODE`, **không** dùng `&&`/`||`, **không** pipe `Get-Content | mysql`.

---

## Danh Sách Tệp

| Tệp | Mục đích |
|---|---|
| [`pre_deploy_gate.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/pre_deploy_gate.py) | Cổng QA tĩnh read-only: UTF-8/no-BOM, delimiter Java, `event.EventManager.` shadowing, 18-site `writeByte(optionTemplate.id)` + active `>255`, `node --check`, hằng `DataGame`, cấm `Get-Content \| mysql` + nhắc cực `posts.trangthai`, parity `tile_map_data`, quét secret (redact). |
| [`verify_sql_dump_health.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/verify_sql_dump_health.py) | Kiểm toán read-only `sql/nro_dev_latest.sql`, `scripts/*.sql` và toàn bộ `docs/research/sql_drafts/*.sql`: lệch cột `item_shop_option` (dòng 607), `posts #109/#124` splicing, trùng `intrinsic` 8×, arbitrage `item_shop` (live & orphan), drift 26 `item_template` Sprint 5, `utf8mb3` + emoji 4-byte, active option `>255`. |
| [`tcp_smoke_test_client.py`](file:///d:/Game/SRCGAME/docs/research/prototypes/tcp_smoke_test_client.py) | Client TCP headless khớp byte-for-byte `src/network/MessageSendCollect.java` (XOR `curR`/`curW`, 2B BE / 3B LE `(b - 128)`), hỗ trợ `--self-test` offline (bao gồm loopback TCP) và kiểm tra live server (`-27` → `120 sub 1` → `120 sub 3`). |
| [`PRE_DEPLOY_GATE_BASELINE_REPORT.md`](file:///d:/Game/SRCGAME/docs/research/prototypes/PRE_DEPLOY_GATE_BASELINE_REPORT.md) | Báo cáo kết quả chạy thực tế baseline ngày 25/12/2026 trên `d:\Game\SRCGAME`. |

---

## Cách Chạy (Windows PowerShell 5.1, `;`-safe)

```powershell
# 1. Pre-deploy static QA gate (human & JSON)
python "d:\Game\SRCGAME\docs\research\prototypes\pre_deploy_gate.py" --root "d:\Game\SRCGAME"; Write-Host "EXIT=$LASTEXITCODE"
python "d:\Game\SRCGAME\docs\research\prototypes\pre_deploy_gate.py" --root "d:\Game\SRCGAME" --json

# 1b. Kèm thêm file SQL ngoài để quét active item_option_template > 255
python "d:\Game\SRCGAME\docs\research\prototypes\pre_deploy_gate.py" --root "d:\Game\SRCGAME" --sql "path\to\migration.sql"; Write-Host "EXIT=$LASTEXITCODE"

# 2. SQL dump health validator (full dump + scripts + drafts)
python "d:\Game\SRCGAME\docs\research\prototypes\verify_sql_dump_health.py" --root "d:\Game\SRCGAME"; Write-Host "EXIT=$LASTEXITCODE"

# 2b. Chỉ lấy exit code theo sức khỏe docs/research/sql_drafts/*.sql
python "d:\Game\SRCGAME\docs\research\prototypes\verify_sql_dump_health.py" --root "d:\Game\SRCGAME" --strict-drafts; Write-Host "EXIT=$LASTEXITCODE"

# 2c. Xuất JSON cho CI/CD
python "d:\Game\SRCGAME\docs\research\prototypes\verify_sql_dump_health.py" --root "d:\Game\SRCGAME" --json

# 3. Headless TCP smoke test — offline self-test (khuyến nghị chạy trước khi deploy)
python "d:\Game\SRCGAME\docs\research\prototypes\tcp_smoke_test_client.py" --self-test; Write-Host "EXIT=$LASTEXITCODE"

# 3b. Headless TCP smoke test — kiểm tra live game server
python "d:\Game\SRCGAME\docs\research\prototypes\tcp_smoke_test_client.py" --host 127.0.0.1 --port 14445 --timeout 5; Write-Host "EXIT=$LASTEXITCODE"
```

---

## Bảng Mã Thoát (Exit Codes)

| Script | `EXIT=0` | `EXIT=1` | `EXIT=2` |
|---|---|---|---|
| `pre_deploy_gate.py` | **PASS / WARN** (0 `FAIL`; có thể có `WARN`/`INFO`/`SKIP`) | **FAIL** (1+ check chặn fail: BOM/UTF-8 lỗi, Java delimiter lỗi, `event.EventManager.` shadowed, active `>255`, `node --check` fail, pipe `Get-Content \| mysql`, thiếu hằng `DataGame`) | Tham số / `--root` không hợp lệ |
| `verify_sql_dump_health.py` *(full)* | **PASS / WARN** (0 lỗi dump, scripts, drafts) | **FAIL** (lỗi dump baseline, scripts hoặc drafts — kỳ vọng `1` cho tới khi vá `nro_dev_latest.sql`) | Tham số / `--root` không hợp lệ |
| `verify_sql_dump_health.py --strict-drafts` | **PASS / WARN** (0 lỗi trên toàn bộ `docs/research/sql_drafts/*.sql`) | **FAIL** (có lỗi trong ít nhất 1 file draft SQL) | Tham số / `--root` không hợp lệ |
| `tcp_smoke_test_client.py` | **PASS** (toàn bộ self-test hoặc live handshake `-27` + `cmd 120` pass) | **FAIL** (assertion fail hoặc lỗi kết nối/giải mã TCP) | `--port` không hợp lệ |

---

## Lưu Ý An Toàn

- Cả 3 script đều **không ghi/sửa/xóa** bất kỳ file nào trong repo.
- `pre_deploy_gate.py` luôn **redact** giá trị secret trong output (`<REDACTED len=N>`).
- Thư mục con `simulations/` thuộc sở hữu gói mô phỏng riêng, không nằm trong phạm vi 3 script ops này.
