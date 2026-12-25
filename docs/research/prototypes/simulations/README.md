# Reproducible Simulations Package (`docs/research/prototypes/simulations/`)

Bộ **3 mô phỏng Python tái lập 100%** (read-only, không đụng production code), đối chiếu trực tiếp với mã nguồn Java (`Boss.java:697-725`, `NPoint.java:1582-1587`, `ItemService.java:721-737`, `Mob.java:899-930`) và các đặc tả `01_`, `02_`, `05_`, `15_`, `17_`.

## 1. Danh mục file

| Script | JSON Output | Dependencies | Phạm vi mô phỏng |
|---|---|---|---|
| `sim_tower_economy_skh.py` | `sim_results.json` | `numpy` | Tháp Vô Tận F1–F100 + 4 Boss Endgame, Kinh tế 90 ngày (100 người chơi: `S1`/`S2`/`S2b`/`S3`), Monte-Carlo SKH/Thần Hủy Diệt (`N=20,000`) |
| `sim_class_balance.py` | `sim_class_balance.json` | Python stdlib | PvE Farm 3 tầng HP quái (300s), 5 Boss Endgame × 11 build (50 runs/cell), Ma trận PvP `3×3 × 4` chế độ (1,000 trận/cell), Impact đại tu Nội tại |
| `sim_guild_world_boss.py` | `sim_guild_world_boss.json` | `numpy` | 7 Boss Bang Hội Multi-Bar hàng tuần (`-980..-986`, `1B..20B`) + World Boss Liên Khu (`-988..-992`, `50/150/500` online) |

## 2. Cách chạy & Tính tái lập (`Seed = 20261225`)

- Mọi script dùng đường dẫn xuất **portable** theo `Path(__file__).resolve().parent` (chạy từ bất kỳ thư mục nào đều ghi JSON đúng vào `simulations/`).
- Tất cả RNG đều khóa cứng **`SEED = 20261225`** (`numpy.random.default_rng(20261225)` / `random.Random(20261225)`), đảm bảo kết quả xác định khi tái chạy.
- Lưu ý môi trường Windows PowerShell 5.1 (dùng `;`, không dùng `&&`):

```powershell
python d:\Game\SRCGAME\docs\research\prototypes\simulations\sim_tower_economy_skh.py; python d:\Game\SRCGAME\docs\research\prototypes\simulations\sim_class_balance.py; python d:\Game\SRCGAME\docs\research\prototypes\simulations\sim_guild_world_boss.py
```

## 3. Tóm tắt các chỉ số chính (Verified Headline Findings)

### A. `sim_tower_economy_skh.py` → `sim_results.json`
- **Tháp Vô Tận F100 (`2.05B` HP, `<= 2.1B` `int`-safe):** `THD 5p` hạ trong **`204.5s`** vs `THD 4p` **`294.5s`** (`-30.6%`).
- **4 Boss Endgame (equal base, apples-to-apples):** `THD 5p` nhanh hơn `THD 4p` **`25.8%–37.3%`** (`DarkKingFu`: `138.5s` vs `221.0s`, **`37.3%`**; `UltimateHearts`: `166.0s` vs `235.5s`; `VegitoUltraEgoBoss`: `176.0s` vs `246.0s`; `GogetaUIEgoBoss`: `165.0s` vs `222.5s`).
- **Kinh tế 90 ngày (100 players: 70 F2P / 25 Dolphin / 5 Whale):**
  - `S1_Patched_Baseline` (thiếu sink endgame): `D90/D15` Gold **`3.214x`**, TV **`3.938x`**, Gem **`2.904x`**.
  - `S2_Proposed_Sinks` (sink quá tay): `D90/D15` TV **`0.315x`**, Gem **`0.153x`** (cạn kiệt tài nguyên).
  - **`S2b_Calibrated_Target` (mục tiêu cân bằng):** `D90/D15` Gold **`1.405x`**, TV **`1.874x`**, Gem **`1.344x`**, LiqGold37M **`1.541x`**.
  - `S3_Unpatched_Exploit` (chỉ `1` vòng consignment/ngày + `5%` TV arbitrage): Ngày 90 phình tới **`8,124,830` TV** / **`302.667T` LiqGold37M** (hỏng kinh tế tức thì).
- **SKH / Thần Hủy Diệt Monte-Carlo (`N = 20,000`):**
  - Mở rương ngẫu nhiên lệch slot `12%` không pity: TB **`132.61`** rương (`p90=236`, `p99=411`).
  - Chọn slot `12%` + pity `15` + mảnh (`10` mảnh/món từ non-THD): TB **`23.66`** rương (`p90=32`, `p99=32`).
  - Farm mob `isMapUpSKH` (`2,000` kills/h): lệch slot kéo dài từ `285.4h` → **`400.3h`** (không buff); lỗi ép kiểu `(int) tileDrop` tại `Mob.java:930` gây hao hụt **`-11.11%`** khi chồng Cỏ 4 Lá + Gohan 5p (`4.5 → 4`).

### B. `sim_class_balance.py` → `sim_class_balance.json`
- **PvP `Open World` vs `Siêu Hạng 2.0` (`1,000` trận/cell):**
  - `signature_skh__open_world`: Tỉ lệ one-shot **`85.8%–87.9%`** khi gặp TD (TTK `0.5–0.8s`), TD thắng NM **`99.8%`** / XD **`99.1%`**.
  - `thd_5p_meta__sieu_hang_2` (cap hit `25% hpMax` + CD đậu `10s`): **0.0% one-shot**, kéo dài trận `6.0–19.0s`, TD vs NM **`73.2%`**, TD vs XD **`69.8%`**, XD vs NM **`76.0%`**.
- **Nội tại (`intrinsic`):** Trùng lặp **8×** (`208` dòng / `26` ID duy nhất), lãng phí kỳ vọng **`1,287.4M` vàng / 100 lượt roll** do bản sao `id=0` chiếm `7/87` (`8.05%`). Bug double-dip `Masenko` đẩy DPS lý thuyết từ `~7.95M` (fixed) vọt lên **`33.09M`**.

### C. `sim_guild_world_boss.py` → `sim_guild_world_boss.json`
- **7 Boss Bang Hội Multi-Bar (`-980..-986`, tổng `47.0B` HP, mọi thanh `<= 2.0B` `int`-safe, `0` TV `457`):**
  - 1 lượt `120s` (Stage 1 / Stage 7): Build A **`222.1M / 142.7M`**, B **`778.4M / 500.3M`**, C (`THD 4p`) **`1,388.0M / 892.1M`**, D (`THD 5p`) **`1,936.7M / 1,279.8M`**.
  - **Cảnh báo tiến độ tuần:** Với `2` lượt/ngày × `120s`, bang `standard_active_clan` quét sạch 7/7 stage ở **D5 (`n=10`) / D3 (`n=20`) / D2 (`n=35`)**; bang `endgame_hardcore_clan` **`n=35`** quét sạch **ngay trong Ngày 1** (dẫn tới `7` thành viên lỡ Ngày 1 bị chặn thưởng!). *Khuyến nghị:* bổ sung Stage 8+ Endless hoặc scale HP/lượt theo `clan_size`.
  - **Anti-AFK / Guild-Hop & S2b:** Quỹ bang tối đa **`335.0M`/tuần**, **`0` TV `457`**, chặn chính xác thành viên AFK & nhảy bang `< 2` ngày.
- **World Boss Liên Khu (`-988..-992`, `<= 2.0B`/thanh, `5` trials/cell, `50 / 150 / 500` online):**

| Formula | `N` Online | Zones | Tổng HP (`AtomicLong`) | Số thanh (`<=2B`) | Thời lượng TB (min) | Trong `12–25m` | Chặn AFK | `Last-Hit` % Gem | `TV 457` |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `spec_05_raw` | `50` | `2` | `9.0B` | `5` | `1.55` `[1.2–2.1]` | `0%` | `100%` | `0.52%` | `0` |
| `spec_05_raw` | `150` | `6` | `27.0B` | `14` | `1.69` `[1.5–1.8]` | `0%` | `100%` | `0.20%` | `0` |
| `spec_05_raw` | `500` | `20` | `54.0B` | `27` | `1.20` `[1.1–1.3]` | `0%` | `100%` | `0.10%` | `0` |
| **`calibrated_coop`** | **`50`** | `2` | **`100.0B`** | `50` | **`16.53`** `[15.1–18.9]` | **`100%`** | `100%` | `0.35%` | `0` |
| **`calibrated_coop`** | **`150`** | `6` | **`300.0B`** | `150` | **`18.77`** `[16.9–21.7]` | **`100%`** | `100%` | `0.15%` | `0` |
| **`calibrated_coop`** | **`500`** | `20` | **`1,000.0B`** | `500` | **`18.30`** `[16.8–19.6]` | **`100%`** | `100%` | `0.05%` | `0` |

  - **Phát hiện quan trọng ở `05_§3.2`:** Đặc tả ghi `expectedDpsPerPlayer = 1.5M/s` và `targetDurationSec = 900s` (tích = `1.35B/người`), nhưng lại viết công thức `180M/người` (thấp hơn ~`7.5×–10×`) kèm clamp `300` người → boss bốc hơi sau **`1.2–1.7` phút**, khiến newbie tại `N=500` đạt **`0.0/47.4`** Tier 1+!
  - **Sau hiệu chỉnh (`calibrated_coop` = `2.0B`/người online, bỏ trần 300 người, giữ `BAR_HP <= 2.0B` + 9 khiên phase ở `90%..10%` HP):** **`100%`** sự kiện nằm gọn trong **`15.1–21.7` phút**, **`100%`** newbie active đạt Tier 1+ (`5.0/5.0`, `17.0/17.0`, `50.0/50.0`), chặn **`100%`** AFK, bonus last-hit chỉ chiếm **`0.05%–0.35%`** tổng Gem, và `raw_tv_457 = 0` (`avgGold/p ~ 45–47M <= 50M` cap).
