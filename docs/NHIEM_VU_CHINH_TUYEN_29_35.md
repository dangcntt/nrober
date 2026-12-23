# Danh Sách Nhiệm Vụ Chính Tuyến Mới (NV 29 → NV 35)

> **Trạng thái hiện tại:** Đang **khóa tại NV 28** (`id = 29` là mốc kết thúc `..`, `max_count = -1`).  
> Code Java (`TaskService.java`, `Whis.java`, `GranolaNpc.java`, `beardev.java`) đã tích hợp sẵn chốt chặn `isTaskUnlocked(...)` và toàn bộ hook **41/41 nhiệm vụ con**. Khi muốn mở dần (mỗi 1–2 tuần), chỉ cần chạy đúng **1 file SQL** rồi **restart Server Java** — **không cần sửa hay build lại code**.

---

## 1. Tổng Quan Nhanh

| NV | Tên nhiệm vụ | Mốc SM | Quái yêu cầu | Boss chính | NPC trả | Thưởng (SM/TN · Vàng · Ngọc · Thỏi vàng) | File SQL mở |
| :---: | :--- | :---: | :---: | :--- | :--- | :--- | :--- |
| **29** | Chinh Phục Vùng Đất Lạnh | **20 tỷ** | **10.000** | Cooler | `%10` (Quy Lão / Guru / Vua Vegeta) | 50Tr · 100Tr · 200 · **2** | `01_unlock_nv29_cold.sql` |
| **30** | Thánh Địa & Black Goku | **30 tỷ** | **12.000** | Black Goku | Bunma tương lai (`37`) | 100Tr · 200Tr · 300 · **3** | `02_unlock_nv30_black_goku.sql` |
| **31** | Hành Tinh Bill & SSJ Broly | **45 tỷ** | **14.000** | SSJ Broly | Whis (`56`) | 200Tr · 300Tr · 500 · **3** | `03_unlock_nv31_ssj_broly.sql` |
| **32** | Phòng Thí Nghiệm Myuu | **60 tỷ** | **15.000** | Baby → Baby Vegeta → Super Baby | Dr. Myuu (`83`) | 300Tr · 500Tr · 500 · **5** | `04_unlock_nv32_baby_myuu.sql` |
| **33** | Phá Vỡ Hành Tinh Ngục Tù | **75 tỷ** | **16.000** | Cumber & Fu Ngục Tù | Whis (`56`) | 500Tr · 1 tỷ · 1.000 · **5** | `05_unlock_nv33_nguc_tu.sql` |
| **34** | Heeters & Căn Cứ Red Ribbon | **95 tỷ** | **18.000** | Heeter Elec, Gamma 1/2, Cell Max, Black Fide | Granola (`76`) | 1 tỷ · 1 tỷ · 1.500 · **8** | `06_unlock_nv34_heeters_rr.sql` |
| **35** | Đỉnh Cao Cây Vũ Trụ | **110 tỷ** | **20.000** | Super Janemba & Dark King Fu | Bardock (`70`) | 2 tỷ · 2 tỷ · 2.000 · **10** | `07_unlock_nv35_cay_vu_tru.sql` |
| **36** | `..` *(Mốc kết thúc mới)* | — | — | — | — | — | — |

> **Lưu ý:** Nếu hành trang đầy khi trả nhiệm vụ có Thỏi vàng, hệ thống tự bù **`50 ngọc / 1 Thỏi vàng`** kèm thông báo rõ.

---

## 2. Chi Tiết Toàn Bộ 41 Nhiệm Vụ Con

### NV 29 — Chinh Phục Vùng Đất Lạnh
- **File mở:** [`scripts/main_tasks/01_unlock_nv29_cold.sql`](../scripts/main_tasks/01_unlock_nv29_cold.sql)
- **Mốc kết thúc tạm sau khi mở:** `id = 30` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `29_0` | `125` | Đến Cánh đồng tuyết | `1` | `105` | `-1` | Vào bất kỳ map cụm Cold (`105–110`) |
| `29_1` | `126` | Đạt 20 tỷ sức mạnh | `1` | `-1` | `-1` | Tự qua nếu SM ≥ `20.000.000.000` |
| `29_2` | `127` | Tiêu diệt 10.000 quái vùng đất lạnh | `10000` | `105` | `-1` | Quái trong cụm map Cold (`105–110`) |
| `29_3` | `128` | Tiêu diệt Boss Cooler | `1` | `105` | `-1` | Kết liễu `BossID.COOLER` |
| `29_4` | `129` | Báo cáo với `%10` | `1` | `-9` | `-5` | Quy Lão Kame / Trưởng lão Guru / Vua Vegeta |

---

### NV 30 — Thánh Địa & Black Goku
- **File mở:** [`scripts/main_tasks/02_unlock_nv30_black_goku.sql`](../scripts/main_tasks/02_unlock_nv30_black_goku.sql)
- **Mốc kết thúc tạm sau khi mở:** `id = 31` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `30_0` | `130` | Đến Thánh Địa | `1` | `156` | `-1` | Vào bất kỳ map Thánh Địa (`156–159`) |
| `30_1` | `131` | Đạt 30 tỷ sức mạnh | `1` | `-1` | `-1` | Tự qua nếu SM ≥ `30.000.000.000` |
| `30_2` | `132` | Tiêu diệt 12.000 quái Thánh Địa | `12000` | `156` | `-1` | Quái trong 4 map Thánh Địa (`156–159`) |
| `30_3` | `133` | Tiêu diệt Boss Black Goku | `1` | `102` | `-1` | Kết liễu `BossID.BLACK_GOKU` |
| `30_4` | `134` | Báo với Bunma tương lai | `1` | `102` | `37` | NPC Bunma tương lai |

---

### NV 31 — Hành Tinh Bill & SSJ Broly
- **File mở:** [`scripts/main_tasks/03_unlock_nv31_ssj_broly.sql`](../scripts/main_tasks/03_unlock_nv31_ssj_broly.sql)
- **Mốc kết thúc tạm sau khi mở:** `id = 32` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `31_0` | `135` | Đến Hành tinh Bill | `1` | `154` | `-1` | Vào map `154` |
| `31_1` | `136` | Đạt 45 tỷ sức mạnh | `1` | `-1` | `-1` | Tự qua nếu SM ≥ `45.000.000.000` |
| `31_2` | `137` | Tiêu diệt 14.000 quái Map Riêng Tư hoặc Vùng Đất Lạnh | `14000` | `164` | `-1` | Map `164` hoặc cụm Cold (`105–110`) *(do map `154` không có quái)* |
| `31_3` | `138` | Tiêu diệt Siêu Boss SSJ Broly | `1` | `154` | `-1` | Kết liễu `BossID.SSJ_BROLY` |
| `31_4` | `139` | Báo cáo với Whis | `1` | `154` | `56` | NPC Whis |

---

### NV 32 — Phòng Thí Nghiệm Myuu
- **File mở:** [`scripts/main_tasks/04_unlock_nv32_baby_myuu.sql`](../scripts/main_tasks/04_unlock_nv32_baby_myuu.sql)
- **Mốc kết thúc tạm sau khi mở:** `id = 33` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `32_0` | `140` | Đến Phòng thí nghiệm Myuu | `1` | `166` | `-1` | Vào map `166` (qua Dr. Myuu) |
| `32_1` | `141` | Đạt 60 tỷ sức mạnh | `1` | `-1` | `-1` | Tự qua nếu SM ≥ `60.000.000.000` |
| `32_2` | `142` | Tiêu diệt 15.000 quái Sa mạc hoang vu | `15000` | `165` | `-1` | Map `165` *(do map `166` không có quái)* |
| `32_3` | `143` | Tiêu diệt Baby | `1` | `166` | `-1` | `BossID.BABY` (`currentLevel = 0`) |
| `32_4` | `144` | Tiêu diệt Baby Vegeta | `1` | `166` | `-1` | `BossID.BABY` (`currentLevel = 1`) |
| `32_5` | `145` | Tiêu diệt Super Baby | `1` | `166` | `-1` | `BossID.BABY` (`currentLevel = 2`) |
| `32_6` | `146` | Báo cáo với Dr. Myuu | `1` | `166` | `83` | NPC Dr. Myuu |

---

### NV 33 — Phá Vỡ Hành Tinh Ngục Tù
- **File mở:** [`scripts/main_tasks/05_unlock_nv33_nguc_tu.sql`](../scripts/main_tasks/05_unlock_nv33_nguc_tu.sql)
- **Mốc kết thúc tạm sau khi mở:** `id = 34` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `33_0` | `147` | Đến Hành tinh ngục tù | `1` | `155` | `-1` | Vào map `155` |
| `33_1` | `148` | Đạt 75 tỷ sức mạnh | `1` | `-1` | `-1` | Tự qua nếu SM ≥ `75.000.000.000` |
| `33_2` | `149` | Tiêu diệt 16.000 quái Hành tinh ngục tù | `16000` | `155` | `-1` | Quái trong map `155` |
| `33_3` | `150` | Tiêu diệt Boss Cumber | `1` | `155` | `-1` | Kết liễu `BossID.CUMBER` |
| `33_4` | `151` | Tiêu diệt Boss Fu Ngục Tù | `1` | `155` | `-1` | Kết liễu `BossID.FU_NGUC_TU` |
| `33_5` | `152` | Báo cáo với Whis | `1` | `154` | `56` | NPC Whis |

---

### NV 34 — Heeters & Căn Cứ Red Ribbon
- **File mở:** [`scripts/main_tasks/06_unlock_nv34_heeters_rr.sql`](../scripts/main_tasks/06_unlock_nv34_heeters_rr.sql)
- **Mốc kết thúc tạm sau khi mở:** `id = 35` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `34_0` | `153` | Đạt 95 tỷ sức mạnh | `1` | `-1` | `-1` | Tự qua nếu SM ≥ `95.000.000.000` |
| `34_1` | `154` | Tiêu diệt 18.000 quái Rừng băng giá hoặc Sa mạc hoang vu | `18000` | `108` | `-1` | Map `108–110` hoặc map `165` |
| `34_2` | `155` | Tiêu diệt thủ lĩnh Heeter Elec | `1` | `108` | `-1` | `BossID.HEETER_ELEC` (sau Oil → Maki → Gas) |
| `34_3` | `156` | Tiêu diệt Gamma 1 hoặc Gamma 2 | `1` | `166` | `-1` | `BossID.GAMMA_1` hoặc `BossID.GAMMA_2` |
| `34_4` | `157` | Tiêu diệt Cell Max | `1` | `165` | `-1` | `BossID.CELL_MAX` |
| `34_5` | `158` | Tiêu diệt Black Fide | `1` | `165` | `-1` | `BossID.BLACK_FIDE` |
| `34_6` | `159` | Báo cáo với Granola | `1` | `108` | `76` | NPC Granola |

---

### NV 35 — Đỉnh Cao Cây Vũ Trụ
- **File mở:** [`scripts/main_tasks/07_unlock_nv35_cay_vu_tru.sql`](../scripts/main_tasks/07_unlock_nv35_cay_vu_tru.sql)
- **Mốc kết thúc sau khi mở:** `id = 36` (`..`)

| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC | Ghi chú kích hoạt |
| :---: | :---: | :--- | :---: | :---: | :---: | :--- |
| `35_0` | `160` | Đến Khu hang động | `1` | `160` | `-1` | Vào cụm map `160–163` |
| `35_1` | `161` | Đạt 110 tỷ sức mạnh | `1` | `-1` | `-1` | Vượt Whis Lv 20 mở giới hạn 110 tỷ |
| `35_2` | `162` | Tiêu diệt 20.000 quái Rừng nguyên thủy | `20000` | `161` | `-1` | Quái trong cụm map `160–163` |
| `35_3` | `163` | Tiêu diệt Super Janemba | `1` | `161` | `-1` | `BossID.JANEMBA_BOSS` |
| `35_4` | `164` | Tiêu diệt Dark King Fu | `1` | `162` | `-1` | `BossID.DARK_KING_FU` |
| `35_5` | `165` | Báo cáo với Bardock | `1` | `160` | `70` | NPC Bardock |

---

### NV 36 — `..` *(Mốc kết thúc cuối chuỗi)*
| Mã | `ducvupro` | Nhiệm vụ con | SL | Map | NPC |
| :---: | :---: | :--- | :---: | :---: | :---: |
| `36_0` | `166` | Bạn đã hoàn thành toàn bộ nhiệm vụ chính tuyến! | `-1` | `-1` | `-1` |

---

## 3. Các Bản Vá Nhiệm Vụ Cũ Đã Tích Hợp Kèm

- **NV 21 (`TASK_21_4`):** Thay thoại `"null\nnull\nnull"` bằng lời dẫn sang tuyến Ca Lích / tương lai.
- **NV 25 → 28:** Bổ sung phần thưởng hoàn thành (trước đó `id >= 25` không thưởng):
  - NV 25: `5Tr SM/TN · 10Tr vàng · 50 ngọc`
  - NV 26: `10Tr SM/TN · 20Tr vàng · 100 ngọc`
  - NV 27: `20Tr SM/TN · 30Tr vàng · 150 ngọc`
  - NV 28: `30Tr SM/TN · 50Tr vàng · 200 ngọc · 1 Thỏi vàng`
- **NV 27 (`TASK_27_0`):** Sửa điều kiện sức đánh gốc từ `35.000` → **`10.000`**; sửa thoại Karin `500` → **`50` viên Capsule kì bí** (khớp DB `max_count = 50`).
- **NV 28 (`TASK_28_5`):** Gỡ `TASK_28_5` khỏi nhánh `BUNMA_TL` (chặn nhảy cóc bước hạ Drabura lần 2).
- **Load save an toàn (`beardev.java`):** Tự kẹp `taskMain.index = 0` nếu vượt biên khi mở NV mới cho người chơi cũ.

---

## 4. Lệnh PowerShell Mở Dần Trên VPS (Không Cần Rebuild Java)

Sau khi chạy file SQL xong, chỉ cần **restart Server Java**.

```powershell
# Khóa lại ở NV 28 (trạng thái hiện tại)
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/00_lock_at_nv28.sql"

# Mở dần từng nhiệm vụ (mỗi 1-2 tuần chạy 1 dòng)
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/01_unlock_nv29_cold.sql"
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/02_unlock_nv30_black_goku.sql"
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/03_unlock_nv31_ssj_broly.sql"
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/04_unlock_nv32_baby_myuu.sql"
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/05_unlock_nv33_nguc_tu.sql"
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/06_unlock_nv34_heeters_rr.sql"
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/main_tasks/07_unlock_nv35_cay_vu_tru.sql"

# Hoặc mở 1 lần cả 7 nhiệm vụ (NV 29 -> 35)
& C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 nro -e "SOURCE C:/Users/Administrator/Desktop/MANAGERGAME/scripts/sprint4_main_tasks.sql"
```
