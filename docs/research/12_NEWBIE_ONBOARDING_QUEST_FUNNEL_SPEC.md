# Đặc Tả Phễu Tân Thủ, Tân Thủ 7 Ngày, Hệ Thống Sư Đồ & Chính Tuyến 36–45

> **Cập nhật:** 25/12/2026 · **Phạm vi:** Tài liệu đặc tả triển khai độc lập (`12_`), liên kết trực tiếp với [`00_MASTER_FEATURE_ROADMAP_2026.md`](00_MASTER_FEATURE_ROADMAP_2026.md), [`01_ENDGAME_CLAN_TOWER_PVP_SPEC.md`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md), [`02_ECONOMY_REBIRTH_PET2_SPEC.md`](02_ECONOMY_REBIRTH_PET2_SPEC.md), [`05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md`](05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md), và [`docs/NHIEM_VU_CHINH_TUYEN_29_35.md`](../NHIEM_VU_CHINH_TUYEN_29_35.md).
> **Nguyên tắc thiết kế:** **Zero-Rebuild 100%** (tương thích ngược Unity `e4b0f75c3` & J2ME `6a6a2bf6b`), mở khóa dần bằng cờ `FEATURE_NEWBIE_7DAY` và `FEATURE_MENTOR_SYSTEM` (mặc định **`false`**), **0 lạm phát vàng/Thỏi vàng** (mọi quà tân thủ/sư đồ gắn **`opt 30` — Không thể giao dịch** và hiệu chỉnh theo kinh tế mục tiêu **`S2b`** tại `#125`), phát thưởng ACID qua **`player_reward_inbox`**.

---

## 1. Kiểm Toán Phễu Tân Thủ Day-0 → Day-7 (`0 → 15 Tỷ SM`)

### 1.1 Điểm xuất phát thực tế của nhân vật mới (`src/database/PlayerDAO.java`)

Đối chiếu trực tiếp hàm `createNewPlayer` ([`PlayerDAO.java:37-180`](../../src/database/PlayerDAO.java#L37-L180)) và bảng `giftcode` trong [`sql/nro_dev_latest.sql`](../../sql/nro_dev_latest.sql):

| Thông số khởi tạo | Giá trị thực tế | Nguồn xác minh | Nhận định rủi ro Day-0 |
|---|---|---|---|
| **Vàng / Ngọc xanh / Hồng ngọc** | `2,000` vàng · **`10,000` ngọc xanh** (`1B` nếu `Manager.TEST`) · `0` hồng ngọc | `PlayerDAO.java:40-46` | **Mất cân bằng hai chiều:** thừa ngọc xanh để mua Bùa/Sách sớm nhưng **thiếu vàng trầm trọng** cho đồ lv1–lv6 & tàu vũ trụ (chưa có vàng thì vẫn phải đi bán ngọc/nhặt vàng hoặc nhập code). |
| **Trang bị mặc sẵn & Túi đồ** | Áo (`0/1/2`, `opt 47 = 2/3`), Quần (`6/7/8`, `opt 6 = 30/20`), **10× Đậu thần cấp 5 (`item 63`, `opt [2,8]`)**, Rada cấp 1 (`12`, `opt 14 = 1`) nằm trong **Rương (`items_box`)** | `PlayerDAO.java:81-160` | Comment code tại `PlayerDAO.java:132` ghi nhầm `//thỏi vàng` nhưng thực tế là **`item 63` (Đậu thần cấp 5)**; comment `opt 2` ghi `//id option` (trên DB `item_option_template` dùng `opt 48` cho đậu thần). Không có Găng/Giày khởi đầu (`type 2, 3`). |
| **Giftcode tân thủ (`tanthu`)** | `count_left = 9003`, hết hạn `2030-01-01`: **`50× Thỏi vàng (457, opt 30)`** + `10×` mỗi loại `381–385` (Bổ huyết/Bổ khí/Giáp xên/Cuồng nộ/Ẩn danh) | `sql/nro_dev_latest.sql` (`giftcode` `id=1`) | **Rủi ro lạm phát CỰC CAO (`Day-0 Inflation`):** Dù có `opt 30` khóa GD, bán `50` Thỏi vàng vào shop tạo ngay **`1.85 tỷ` vàng** (hoặc **`25 tỷ`** nếu lỗi giá bán `500M` chưa vá ở Phase 0!). Ngoài ra `GiftCodeService.java:71-73` đặt điều kiện ép `opt 30` cho `457` **bên trong nhánh `type 0..5`** — đây là **dead code** vì `457` có `type = 27`! |
| **Nhiệm vụ khởi đầu** | `taskId = 0` (`28` nếu `Manager.TEST`) · `subIndex = 0` · `count = 0` | `PlayerDAO.java:229-233` | Không có màn hình chào mừng / lộ trình Day-1 → Day-7; NPC nhà `OngGohan` ([`OngGohan.java:34-43`](../../src/npc_list/OngGohan.java#L34-L43)) **quảng cáo nạp tiền/VND/COIN ngay ở màn hình đầu tiên**. |

---

### 1.2 Sơ đồ phễu Day-0 → Day-7 (`0 → 15 Tỷ SM`) & Các điểm rơi người chơi (`Quit Cliffs`)

```mermaid
flowchart LR
    A["D0: Tạo acc (2K SM)<br/>NV 0-6 (Làng & Mộc nhân)"] --> B["D0: NV 7-10<br/>(16K -> 200K SM)"]
    B --> C["D1: NV 11-16<br/>(500K-600K SM + Bang hội)"]
    C --> D["D2: NV 17-21<br/>(Vegeta -> 2 Tỷ SM, Fide)"]
    D --> E["D3-D5: NV 22-28<br/>(Tương lai -> Mabư 12h)"]
    E --> F["CỔNG 15 TỶ SM<br/>(Map 193 / 195 / 196)"]
    F --> G["D6-D7+: NV 29-35<br/>(20B -> 110B SM)"]
    G --> H["MỚI: NV 36-45<br/>(Tháp + U6 + Ma Giới + THD)"]

    B -. "Cliff #1: Không hướng dẫn shop/đậu" .-> X1["Rời bỏ D0"]
    C -. "Cliff #2: Ép tạo/vào Bang + thoại sai" .-> X2["Rời bỏ D1"]
    D -. "Cliff #3: Tường XP 2M -> 2B + OngGohan lỗi" .-> X3["Rời bỏ D2-D3"]
    E -. "Cliff #4: Khóa giờ 12h + Boss cạnh tranh" .-> X4["Rời bỏ D4-D5"]
    F -. "Cliff #5: 0 cảnh báo trước 15B SM" .-> X5["Bị kẹt ở 2B-14B"]
```

---

### 1.3 Kiểm toán ma sát từng nhiệm vụ (`NV 0 → NV 28` + cầu nối `NV 29 → NV 35`)

| Nhóm NV | `task_id` / `ducvupro` | Lỗi / Điểm ma sát thực tế đã xác minh | Bằng chứng (`file:line` / SQL) | Mức độ rơi (Cliff) |
|---|---|---|---|---|
| **Khởi đầu & NPC nhà** | `0–3` (`1–13`) | 1. `OngGohan` chào bằng nội dung *"VND, COIN, nạp qua admin key vàng"* thay vì dẫn hướng tân thủ.<br>2. Hoàn thành `TASK_0_5` xong không nhắc vị trí mua Găng/Giày/Đậu (`Bunma/Dende/Appule`). | `OngGohan.java:34-43`<br>`TaskService.java:782-790` | **CAO (D0)** |
| **Chặn lỗi NV 7** | `7_3` (`29`) | Thoại không chuyên nghiệp: **`"Ôi bạn ơi, sức đề kháng bạn yếu là do bạn chưa chơi đồ đấy bạn ạ"`**; thiếu `break;` ở cuối case `TASK_7_3` (rơi vào case rỗng `TASK_8_0`). | `TaskService.java:902-907` | **TRUNG BÌNH (D0)** |
| **Nhảy cóc NV 11** | `11_0` (`38`) | **`checkDoneTaskPower` kiểm tra `if (power >= 40000) doneTask(TASK_11_0);` ngay trước `if (power >= 500000)`** → bước *"Đạt 500k sức mạnh"* tự qua ngay từ **40.000 SM**! Chưa kể `detail` của NV 11 trong DB chứa **câu trích cờ bạc** phản cảm (*"làm ăn bươn trải... cờ bạc..."*). | `TaskService.java:320-325`<br>`task_main_template` `id=11` | **TRUNG BÌNH (D0–D1)** |
| **Tường Bang Hội NV 12–15** | `12–15` (`42–54`) | 1. **Mâu thuẫn số thành viên:** `task_sub_template` `ducvupro=45` yêu cầu **`có 2 thành viên`**, nhưng thoại `TASK_12_2` nói **`đủ 5 thành viên`**, còn thoại `TASK_13_1` & `TASK_14_3` nói **`3 người trong bang`**, trong khi code hằng số `NMEMBER_DO_TASK_TOGETHER = 2`!<br>2. **Dead-end khi rời bang:** `TASK_14_0..2` và `TASK_15_0..2` nằm trong `if (player.clan != null)` — người chơi đơn lẻ hoặc bị kick bang **giết quái KHÔNG được tính** mà không hiện thông báo!<br>3. **Lỗi chính tả lộ rõ:** `"tạo thành 1 bang àội"`, `"s   iao nhiệm vụ"`. | `TaskService.java:45, 577, 622, 968, 975, 990`<br>`task_sub_template` `45` | **RẤT CAO (D1 — Quit Cliff #2)** |
| **Tường SM 50M → 600M → 2B** | `18–21` (`61–82`) | 1. **Thiếu hướng dẫn & công cụ hỗ trợ sai lệch:** `OngGohan` nút **"Hỗ trợ nhiệm vụ"** ghi *"Chỉ hỗ trợ nhiệm vụ DHVT, Trung úy trắng"*, nhưng code lại kiểm tra `TASK_18_0 <= id < TASK_20_0`, gán `taskMain.id = 19` rồi gọi `sendNextTaskMain()` → **nhảy thẳng sang NV 20** (bỏ qua NV 18 + 19, vẫn phát thưởng NV 19!).<br>2. **Lỗi thu phí oan "Mở Thành Viên":** Thoại ghi *"hoàn thành nhiệm vụ **Fide cấp 3** hoặc 10k VNĐ"*, nhưng code kiểm tra **`TASK_23_3`** (đánh Xên con cấp 3 — **sau cả Fide 2 NV!**), và **nếu người chơi đã xong `TASK_23_3` mà ví vẫn có `>= 10,000 VND`, code vẫn trừ 10,000 VND!**<br>3. **Thoại cụt/placeholder:** `TASK_20_6` chỉ in `"NgocRongOnline"`!<br>4. **Vách đá XP:** Không có `Rookie Boost` hay `Tân Thủ 7 Ngày`, khoảng cách từ `600K SM` (`NV 11`) → `50M` (`NV 18`) → `600M` (`NV 20`) → `2B SM` (`NV 21`) là cú nhảy **`3.333×`**, buộc tân thủ cày chay nhiều ngày liền. | `OngGohan.java:58-66`<br>`OngGohan.java:75-102`<br>`TaskService.java:1078`<br>`TaskService.java:314-319` | **CỰC CAO (D2–D3 — Quit Cliff #3)** |
| **Tuyến Tương Lai & Thoại Rác** | `22–26` (`83–110`) | 1. Thoại thiếu nghiêm túc phá vỡ nhập vai: `TASK_22_0` = `"Ngon"`, `TASK_22_2` = `"I a cờ bú"`, `TASK_22_5` = `"tiêu diệt Tokuda à nhầm Dr.Kore"`, `TASK_24_4` = `"Quá ghê gớm =))"`, `TASK_25_5` = `"Cũng ra gì đấy! Khét đấy nhề!"`.<br>2. `task_main_template` `id=23`: sai chính tả `"Chạm chán"`. | `TaskService.java:1096, 1102, 1110, 1134, 1149`<br>`task_main_template` `id=23` | **THẤP–TB (Trải nghiệm)** |
| **Mâu thuẫn text NV 27** | `27_0` (`111`) | `NAME` đã sửa thành `'Nâng sức đánh gốc lên 10K'` và code kiểm tra `dameg < 10000`, **nhưng cột `notify` trong DB vẫn ghi `'Nâng sức đánh gốc lên 35K'`** khiến người chơi mới hoang mang cày quá mức cần thiết. | `TaskService.java:440`<br>`task_sub_template` `ducvupro=111` | **TRUNG BÌNH (D3–D4)** |
| **Khóa khung giờ NV 28** | `28_0..6` (`117–123`) | Bắt buộc chờ **12h trưa** gặp Ôsin ở Đại hội võ thuật — người chơi mới đi làm/đi học buổi trưa bị **đóng băng chuỗi chính tuyến vô thời hạn**. Chưa có đường mở/hỗ trợ ngoài giờ hay ghi rõ nhắc hẹn. | `task_main_template` `id=28`<br>`TaskService.java:1183-1190` | **CAO (D4–D5 — Quit Cliff #4)** |
| **Lỗ hổng phần thưởng & Side Task** | `SideTask` & `NV 0–24` | 1. **`ConstTask.GOLD_HELL = 25`** (chỉ **25 vàng** cho độ khó *Địa Ngục* — rõ ràng thiếu số `0`, trong khi `GOLD_VERY_HARD = 200,000`!).<br>2. **Bug đếm gấp 3 lần danh hiệu `NONG_DAN_CHAM_CHI`:** `paySideTask` gọi `updateCountBagesTask(..., 1)` ở cả **3 nơi**: trong `switch (level)` (`:1545-1565`), khi add vật phẩm (`:1585/1592`), và khi cộng vàng (`:1597`).<br>3. **Lệch `TaskService.loadTask()`:** Tồn tại đoạn **IP hardcode `36.50.135.149` gọi `System.exit(1)`** (rủi ro sập server nếu gọi hàm này trên VPS khác). | `ConstTask.java:12-16`<br>`TaskService.java:1545-1597`<br>`TaskService.java:1264-1275` | **CAO (Cân bằng & An toàn)** |
| **Khoảng trống `2B → 15B → 20B SM` & Bug Map NV 35** | `28 → 29..35` | 1. **Khoảng mù `15 Tỷ SM`:** Cổng vào Map `193` (Vũ Trụ 6) và `195` (Địa Ngục) ở cả **`GokuSSJ.java:71,79`** lẫn **`Whis.java:143,151`** đều chặn cứng **`< 15_000_000_000L`**, nhưng **không hề có mốc chính tuyến hay gợi ý HUD** nào cho biết `15B SM` là cổng mở Endgame!<br>2. **Bug sai Map ở NV 35 (`Dark King Fu`):** `task_sub_template` `ducvupro=164` và tài liệu [`NHIEM_VU_CHINH_TUYEN_29_35.md`](../NHIEM_VU_CHINH_TUYEN_29_35.md) ghi **`map 162` (Rừng nguyên thủy)**, **nhưng thực tế `BossesData.java:3063` spawn `DARK_KING_FU` tại `map 163` (Làng Plant nguyên thủy)**! Người chơi canh đúng `162` sẽ không bao giờ gặp boss.<br>3. **Số lượng quái tăng vọt:** `NV 29–35` yêu cầu `10.000 → 20.000` quái/bước (tổng **`105.000` quái**) dù không có bộ lọc chia sẻ party. | `GokuSSJ.java:71,79`<br>`Whis.java:143,151`<br>`BossesData.java:3063`<br>`task_sub_template` `127..164` | **RẤT CAO (D5–D7 — Quit Cliff #5)** |

> **Lưu ý kiểm toán Shop khởi đầu (`sql/nro_dev_latest.sql` — bảng `shop` / `tab_shop` / `item_shop`):**
> - **Map `0/7/14` (`Shop 1 BUNMA`, `Shop 2 DENDE`, `Shop 3 APPULE`):** Đủ 12 cấp Áo/Quần/Găng/Giày/Rada (`lv1` = `300–700` vàng, `lv12` = `34M–150M` vàng) + `Tự động luyện tập (521)` giá `2` ngọc + `Capsule đặc biệt (194)` giá `1,000` ngọc. **Khoảng trống:** thiếu **gói đậu thần hồi phục bằng vàng giá rẻ** cho tân thủ (`Uron` bán gói đậu bằng `10` ngọc/gói) và **`521` không có bản miễn phí dùng thử 1 giờ** dẫn tân thủ làm quen Auto-Train.
> - **Map `5/13/20` (`Shop 25 QUY_LAO`):** **CẢ 3 TAB (`41: Sách Võ`, `42: Sách Chưởng`, `43: Sách Đặc biệt`) ĐỀU TRỐNG (`0` dòng trong `item_shop`)!** Tân thủ bấm nhầm vào shop Quy Lão ở Đảo Kamê/Đảo Guru/Vách núi đen sẽ thấy shop trắng rỗng.
> - **Map `24/25/26` (`Shop 4 URON`):** Đầy đủ sách kỹ năng lv1–7 (`5–700` ngọc) và `Bông tai Porata (454)` giá `1,000` ngọc (`pwr = 1.5M`), **nhưng `is_sell = 0` trên một số bản sao phụ kiện (`isid 506–514`)** và **không có ghi chú hiển thị cho tân thủ rằng ở `1.5M SM` có thể mua `Porata (454)` để hợp thể đệ tử**.
> - **Bùa (`Shop 6/7/8`):** `Bùa Trí Tuệ x3 (671)` giá `15/60/1,500` ngọc, `x4 (672)` giá `45/180/4,500` ngọc. Cảnh báo: **`NPoint.java:1662-1667` lặp 2 lần kiểm tra `tdTriTue4`** khiến Bùa x4 thực tế cộng **`×9` TNSM** thay vì `×5` (cần vá ở Phase 0 trước khi mở Rookie Boost / Mentor!).

---

## 2. Chương Trình Tân Thủ 7 Ngày (`FEATURE_NEWBIE_7DAY`)

### 2.1 Nguyên tắc cân bằng (`S2b`-Aligned, Zero Inflation)
- **Mục tiêu:** Rút ngắn hành trình từ **`0 → 15 Tỷ SM`** xuống **`3–5 ngày`** cho người chơi thực sự, đồng thời giữ thanh khoản `S2b` (`D90 Liq37M <= 0.85T`).
- **3 Cấm kỵ kinh tế bắt buộc:**
  1. **KHÔNG phát Thỏi vàng (`457`) hay lượng vàng thô lớn** trong 7 ngày đầu (thay `tanthu` cũ `50× 457` bằng `Gói Tân Thủ` cân bằng: `5×` mỗi buff `381–385` khóa GD + `1` Bùa Trí Tuệ 24h + `20` Đậu thần cấp 5 + `200` Ngọc xanh).
  2. **100% vật phẩm thưởng Tân Thủ gắn `opt 30` (Không thể giao dịch)** — ngăn chặn tuyệt đối việc cày acc clone gom đồ bán/chuyển về acc chính.
  3. **Mọi phần thưởng đi qua `player_reward_inbox`** (khóa `UNIQUE KEY ref_key`) → chống double-claim, chống mất quà khi đầy hành trang hoặc disconnect.

### 2.2 Lộ trình Điểm Danh + Mốc Nhiệm Vụ 7 Ngày (Zero-Rebuild)

Truy cập qua **NPC `OngGohan/OngMoori/OngParagus` (menu `"Quà Tân Thủ 7 Ngày"`)** hoặc **Web Portal Retention Hub (`04_`)**. Không cần sửa client.

| Ngày | Điều kiện mở khóa (Điểm danh + Milestone) | Quà Đăng Nhập (Khóa `opt 30`) | Quà Milestone Ngày (Khóa `opt 30`) | Ý nghĩa giữ chân |
|:---:|---|---|---|---|
| **D1** | Tạo nhân vật & hoàn thành `NV 3` (hoặc chơi `>= 15 phút`) | `1×` **Rương Tân Thủ Ngày 1 (`1980`)**: `50` Ngọc, `1×` `Bùa Trí Tuệ` (`213`, 2h), `1×` `Tự động luyện tập` (`521`, 60p), `10×` `Đậu thần cấp 5` (`63`) | Đạt `40,000 SM` (`NV 8`): `100,000` vàng + `1×` `Cân đẩu vân` (`346`, `opt 93=7` ngày) | Vượt **Cliff #1** tức thì, có auto-train + tốc độ bay ngày đầu |
| **D2** | Online `>= 20 phút` + hoàn thành `NV 10` | `80` Ngọc + `1×` `Bùa Mạnh Mẽ` (`214`, 2h) + `2×` mỗi loại `381–384` | Đạt `600,000 SM` (`NV 11`) + Vào 1 Bang hội: `1×` `Bùa Trí Tuệ x3` (`671`, 1h) + `500,000` vàng | Kéo tân thủ vượt **Cliff #2** (Bang hội) & tiếp sức farm |
| **D3** | Online `>= 25 phút` + `1` Side Task Bò Mộng (bất kỳ) | `100` Ngọc + `1×` `Bùa Da Trâu` (`215`, 4h) + `5×` `Capsule (193)` | Đạt `10M SM` (mua đồ lv8): `1×` **Bông tai Porata dùng thử** (`454`, `opt 93=7`, `opt 30`) + `1×` `Bùa Đệ Tử` (`522`, 2h) | Giới thiệu trải nghiệm **Hợp thể + Đệ tử** sớm ở D3! |
| **D4** | Online `>= 30 phút` + hạ `1` Boss bất kỳ (Kuku/Mập/Rambo/…) | `120` Ngọc + `1×` `Gói 30 Đậu cấp 7` (`299`) | Đạt `200M SM` (`NV 19`): `2,000,000` vàng + `1×` `Bùa Trí Tuệ x3` (`671`, 2h) + `10×` **Xu Codex (`1977`)** *(hoặc `1` vé quay `1906`)* | Neo tân thủ qua **Cliff #3**, nối sang Codex (`05_`) |
| **D5** | Online `>= 30 phút` + hoàn thành `NV 21` (hạ Fide) | `150` Ngọc + `1×` `Rương Hộ Chiếu I` (`1901`) *(khi `FEATURE_BATTLE_PASS` bật; nếu chưa bật: `50` Ngọc)* | Đạt `2 Tỷ SM` + mở khóa tuyến Tương Lai: `1×` `Capsule đặc biệt` dùng thử (`194`, `opt 93=7`, `opt 30`) + `1×` `Vé Đổi Nội Tại` (`1913`/`1979`) | Mở đường sang Tương Lai & làm quen **Battle Pass** |
| **D6** | Online `>= 30 phút` + hoàn thành `3` Side Task hoặc `1` nhiệm vụ Bang | `180` Ngọc + `1×` `Bình Oxy` (`1898`, chuẩn bị Map `197`!) | Đạt `8 Tỷ SM`: `1×` `Bùa Trí Tuệ x4` (`672`, 1h — *sau khi vá bug dup `tdTriTue4`!*) + `5,000,000` vàng | Chạy nước rút qua đoạn `2B → 15B SM` |
| **D7** | Online `>= 30 phút` + đạt tổng `>= 5/7` milestone | `250` Ngọc + `1×` **Rương Tốt Nghiệp 15B (`1981`)**: `1×` `Mảnh Set Hủy Diệt` (`1909` — khóa GD), `1×` `Vé Vào Tháp Vô Tận` (`1912`), `1×` `Bùa Đệ Tử` (`522`, 8h) | **Đạt `15 Tỷ SM` (Grand Finale):** Danh hiệu **`#35` Tân Thủ Kiến Tạo** (`idEffect = 250`, `30` ngày) + **`300` Ngọc** + **`1×` Vé Vòng Quay (`1906`)** | Chốt **Mốc Cổng Endgame `15B SM`**, mở Map `193/195/196`! |

**Tổng giá trị D1–D7 (1 tài khoản hoàn thành 100%):**
- **Ngọc xanh khóa/thường:** `930` (login) + `300` (mốc `15B`) = **`1,230` Ngọc** (chỉ bằng ~12% ngọc tạo acc hiện tại, **an toàn tuyệt đối** — khuyến nghị hạ ngọc tạo acc `PlayerDAO.java:40` từ `10,000 → 1,500` ở bản cân bằng mới!).
- **Vàng thô tổng cộng:** **`7,600,000` vàng** (~`0.20` giá trị 1 Thỏi vàng `37M`!) — **bằng `0.4%` lạm phát so với code `tanthu` cũ (`1.85B`)**.
- **Thỏi vàng (`457`):** **`0` viên!**

### 2.3 Chống lạm dụng Acc Phụ / Farm IP (`Anti-Alt & IP-Abuse Rules`)
1. **Khóa cấp Tài khoản (`account_id`):** Mỗi tài khoản chỉ nhận toàn bộ hành trình 7 ngày **đúng 1 lần duy nhất** (khóa `PRIMARY KEY (account_id)` + `UNIQUE KEY (account_id, day_no, claim_type)`).
2. **Giới hạn IP / Thiết bị (`MySession.ipAddress`):** Lưu `SHA-256(ip + server_salt)` vào cột `ip_hash` (`CHAR(64)` — tuyệt đối không lưu IP trần nhạy cảm ngoài audit nội bộ!).
   - Tối đa **`3` tài khoản mới** cùng `ip_hash` được nhận **Quà D1–D7** trong **`30` ngày**. (Cho phép gia đình/quán net nhỏ, nhưng chặn cứng bot farm 50 acc!).
   - Nếu vượt trần `3` acc/IP: vẫn cho chơi bình thường và nhận **Rookie Boost XP**, nhưng **khóa claim quà tài nguyên (`Ngọc/Bùa/Rương`)** và ghi `security_audit_logs` (`category='NEWBIE_ALT'`).
3. **Yêu cầu chống AFK đứng yên:** Điều kiện *"Online `X` phút"* chỉ cộng khi người chơi **có ít nhất 1 hành động hợp lệ mỗi `3` phút** (đánh quái, đổi map, nói chuyện NPC, nâng chỉ số — không tính treo đứng yên ở nhà).
4. **Cửa sổ 14 ngày linh hoạt:** Hành trình `D1–D7` mở trong **`14` ngày** kể từ `first_claim_date` (nếu nghỉ 1–2 ngày vẫn nhận đủ D7, không gây tâm lý *"lỡ 1 ngày bỏ game luôn"*).
5. **Khóa `opt 30` bắt buộc:** Toàn bộ phần thưởng `NEWBIE_7DAY` chèn `[[30,0], ...]` trong `options_json` của `player_reward_inbox`.

### 2.4 DDL Cơ Sở Dữ Liệu (`newbie_7day_progress`, `newbie_7day_rewards`)

> **Tương thích `player_reward_inbox` (`draft_sprint6_tower_battlepass.sql:113-135`):** Cột `source` hiện là `ENUM('BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','TOWER','EVENT','ADMIN')`. Trước khi bật live, chạy lệnh `ALTER TABLE` bổ sung **`'NEWBIE_7DAY','MENTOR'`** (hoặc dùng tạm `'EVENT'` kèm tiền tố `ref_key = 'N7D:...'` / `'MNT:...'` nếu chưa muốn alter).

```sql
-- ============================================================================
-- FEATURE_NEWBIE_7DAY — Bảng tiến độ & cấu hình quà Tân Thủ 7 Ngày
-- MySQL 8.0+ / MariaDB 10.3+ | utf8mb4 | Idempotent
-- ============================================================================
CREATE TABLE IF NOT EXISTS `newbie_7day_rewards` (
  `day_no` TINYINT UNSIGNED NOT NULL COMMENT '1..7',
  `claim_type` ENUM('LOGIN','MILESTONE') NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `min_online_sec` INT UNSIGNED NOT NULL DEFAULT 0,
  `req_task_id` SMALLINT NOT NULL DEFAULT -1 COMMENT '-1 = khong yeu cau',
  `req_power` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `req_extra_key` VARCHAR(40) NOT NULL DEFAULT '' COMMENT 'VD: JOIN_CLAN, SIDE_TASK_1, BOSS_1, REACH_15B',
  `reward_gold` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'S2b cap: khong phat hang chuc trieu vang',
  `reward_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `items_json` TEXT NOT NULL COMMENT 'JSON [{"id":1980,"qty":1,"opts":[[30,0]]},...]',
  `badge_id` INT NOT NULL DEFAULT -1 COMMENT 'VD: 35 (Tan Thu Kien Tao) o D7 MILESTONE',
  `badge_days` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`day_no`, `claim_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `newbie_7day_progress` (
  `account_id` INT NOT NULL,
  `player_id` INT NOT NULL,
  `started_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `expires_at` DATETIME NOT NULL COMMENT 'started_at + 14 ngay',
  `unlocked_day` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1..7 theo ngay lich co active',
  `active_sec_today` INT UNSIGNED NOT NULL DEFAULT 0,
  `last_active_date` DATE NULL,
  `login_claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..6 = D1..D7 LOGIN',
  `milestone_claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..6 = D1..D7 MILESTONE',
  `ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `reward_blocked` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '1 = vuot tran 3 acc/IP/30d',
  `block_reason` VARCHAR(80) NOT NULL DEFAULT '',
  `completed_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`account_id`),
  UNIQUE KEY `uq_n7d_player` (`player_id`),
  KEY `idx_n7d_ip_time` (`ip_hash`, `started_at`),
  KEY `idx_n7d_expires` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed 14 dong cau hinh (idempotent) — 0 Thoi vang 457, 100% opt 30
INSERT INTO `newbie_7day_rewards`
  (`day_no`,`claim_type`,`title`,`min_online_sec`,`req_task_id`,`req_power`,`req_extra_key`,`reward_gold`,`reward_gem`,`items_json`,`badge_id`,`badge_days`)
VALUES
  (1,'LOGIN','Điểm danh Ngày 1',900,3,0,'',0,50,'[{"id":1980,"qty":1,"opts":[[30,0]]},{"id":213,"qty":1,"opts":[[30,0],[93,1]]},{"id":521,"qty":1,"opts":[[30,0],[93,1]]},{"id":63,"qty":10,"opts":[[30,0]]}]',-1,0),
  (1,'MILESTONE','Chạm mốc 40K SM',0,8,40000,'',100000,0,'[{"id":346,"qty":1,"opts":[[30,0],[93,7]]}]',-1,0),
  (2,'LOGIN','Điểm danh Ngày 2',1200,10,0,'',0,80,'[{"id":214,"qty":1,"opts":[[30,0],[93,1]]},{"id":381,"qty":2,"opts":[[30,0]]},{"id":382,"qty":2,"opts":[[30,0]]},{"id":383,"qty":2,"opts":[[30,0]]},{"id":384,"qty":2,"opts":[[30,0]]}]',-1,0),
  (2,'MILESTONE','Gia nhập Bang & 600K SM',0,11,600000,'JOIN_CLAN',500000,0,'[{"id":671,"qty":1,"opts":[[30,0],[93,1]]}]',-1,0),
  (3,'LOGIN','Điểm danh Ngày 3',1500,-1,0,'SIDE_TASK_1',0,100,'[{"id":215,"qty":1,"opts":[[30,0],[93,1]]},{"id":193,"qty":5,"opts":[[30,0]]}]',-1,0),
  (3,'MILESTONE','Trải nghiệm Porata (10M SM)',0,-1,10000000,'',0,0,'[{"id":454,"qty":1,"opts":[[30,0],[93,7]]},{"id":522,"qty":1,"opts":[[30,0],[93,1]]}]',-1,0),
  (4,'LOGIN','Điểm danh Ngày 4',1800,-1,0,'BOSS_1',0,120,'[{"id":299,"qty":1,"opts":[[30,0]]}]',-1,0),
  (4,'MILESTONE','Chiến binh 200M SM (NV 19)',0,19,200000000,'',2000000,0,'[{"id":671,"qty":1,"opts":[[30,0],[93,1]]},{"id":1977,"qty":10,"opts":[[30,0]]}]',-1,0),
  (5,'LOGIN','Điểm danh Ngày 5',1800,21,0,'',0,150,'[{"id":1901,"qty":1,"opts":[[30,0]]}]',-1,0),
  (5,'MILESTONE','Mở cửa Tương Lai (2B SM)',0,-1,2000000000,'',0,0,'[{"id":194,"qty":1,"opts":[[30,0],[93,7]]},{"id":1913,"qty":1,"opts":[[30,0]]}]',-1,0),
  (6,'LOGIN','Điểm danh Ngày 6',1800,-1,0,'SIDE_TASK_3',0,180,'[{"id":1898,"qty":1,"opts":[[30,0]]}]',-1,0),
  (6,'MILESTONE','Chạy nước rút 8B SM',0,-1,8000000000,'',5000000,0,'[{"id":672,"qty":1,"opts":[[30,0],[93,1]]}]',-1,0),
  (7,'LOGIN','Điểm danh Ngày 7',1800,-1,0,'MS_COUNT_5',0,250,'[{"id":1981,"qty":1,"opts":[[30,0]]}]',-1,0),
  (7,'MILESTONE','Tốt nghiệp 15 Tỷ SM',0,-1,15000000000,'REACH_15B',0,300,'[{"id":1906,"qty":1,"opts":[[30,0]]}]',35,30)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`),
  `reward_gold` = VALUES(`reward_gold`),
  `reward_gem` = VALUES(`reward_gem`),
  `items_json` = VALUES(`items_json`);

-- Mo rong ENUM player_reward_inbox.source (chi chay sau khi da import draft_sprint6):
-- ALTER TABLE `player_reward_inbox`
--   MODIFY COLUMN `source` ENUM('BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','TOWER','EVENT','ADMIN','NEWBIE_7DAY','MENTOR') NOT NULL;
```

> **Lưu ý:** Không tạo bảng lưu item trùng lặp ngoài `player_reward_inbox` — khi player bấm nhận, server chạy `INSERT IGNORE INTO player_reward_inbox (account_id, player_id, source, ref_key, ...)` với `ref_key = 'N7D:{account_id}:D{day_no}:{LOGIN|MILESTONE}'`, rồi mới cập nhật bitmask `login_claimed_mask` / `milestone_claimed_mask` trong cùng 1 transaction!

---

## 3. Hệ Thống Sư Đồ / Mentor–Apprentice (`FEATURE_MENTOR_SYSTEM`)

### 3.1 Điều kiện ghép đôi & Quy tắc vận hành (Zero-Rebuild qua `QuyLaoKame` / `Guru` / `Vua Vegeta`)

| Vai trò | Điều kiện nhận / bái sư | Giới hạn slot | Quyền lợi chính |
|---|---|:---:|---|
| **Sư Phụ (Mentor)** | `power >= 15,000,000,000` (**`15 Tỷ SM`**), `actived = 1` (đã mở thành viên), tài khoản tạo `>= 7` ngày, không đang bị phạt `risk_score >= 50` (`player_suspicion_scores`) | Tối đa **`3` đệ tử đang học** đồng thời · Tối đa **`6` lượt tốt nghiệp/tháng** (chống cày điểm danh hiệu vô hạn) | Nhận **Điểm Ân Sư (`mentor_points`)**, `Xu Codex (1977)`, `Mảnh Set Hủy Diệt (1909)` (khóa), và danh hiệu **`#36` Ân Sư Vũ Trụ** (`idEffect = 251`) |
| **Đệ Tử (Apprentice)** | `power < 1,500,000,000` (**`< 1.5 Tỷ SM`**), chưa từng tốt nghiệp Sư Đồ trước đó | Chỉ **`1` sư phụ** cùng lúc (muốn đổi phải rời sau cooldown `24h`) | **`+25%` TNSM bổ sung** khi cùng bản đồ/khu với Sư Phụ (cộng tuyến tính có trần, **không nhân chồng lên nhau**); nhận quà mỗi tuần + **Rương Tốt Nghiệp (`1983`)** khi chạm `15B SM` |

### 3.2 Vòng lặp Nhiệm Vụ Tuần & Phần thưởng Tốt Nghiệp (`opt 30`, 0 lạm phát)

Reset mỗi **`00:00` Thứ Hai (UTC+7)**. Cả 2 cùng tiến độ qua **`mentor_weekly_log`** (không query DB trong combat loop — buffer trong RAM, flush mỗi `60s` & khi logout):

| # | Nhiệm vụ tuần Sư Đồ | Mục tiêu | Thưởng Đệ Tử (`opt 30`) | Thưởng Sư Phụ (`opt 30`) |
|---:|---|---:|---|---|
| **1** | **Đồng hành săn quái** (cùng map, cách nhau `<= 500px`) | `500` quái | `30` Ngọc + `1×` `Bùa Trí Tuệ` (`213`, 2h) | `15` **Điểm Ân Sư** + `5×` `Xu Codex (1977)` |
| **2** | **Săn Boss tập sự** (hạ bất kỳ Boss NV `19–21` hoặc Boss mini khi cùng khu) | `2` lần | `50` Ngọc + `1×` `Gói 30 Đậu cấp 7` (`299`) | `25` **Điểm Ân Sư** + `30` Ngọc |
| **3** | **Khảo nghiệm Bò Mộng / Bang** (Đệ tử trả `5` Side Task) | `5` NV | `40` Ngọc + `500,000` vàng | `20` **Điểm Ân Sư** + `1×` `Rương Hộ Chiếu I (1901)` |
| **4** | **Vượt Tháp Tập Huấn / Địa Ngục** *(tùy chọn khi `FEATURE_ENDLESS_TOWER` bật)* | `10` tầng | `50` Ngọc + `50` `Xu Danh Dự Tháp (1911)` | `30` **Điểm Ân Sư** + `1×` `Mảnh Set Hủy Diệt (1909)` |

**Thưởng Tốt Nghiệp (khi Đệ Tử đạt `power >= 15,000,000,000` VÀ quan hệ kéo dài `>= 48 giờ` VÀ hoàn thành `>= 2` nhiệm vụ tuần):**
- **Đệ Tử:** `1×` **Rương Đệ Tử Xuất Sư (`1983`)** gồm `200` Ngọc, `1×` `Mảnh Set Hủy Diệt (1909)`, `1×` `Vé Đổi Nội Tại (1913)`, `1×` `Bình Oxy (1898)` — toàn bộ `opt 30`.
- **Sư Phụ:** `1×` **Lệnh Bài Ân Sư (`1982`)** quy đổi **`100` Điểm Ân Sư**, `150` Ngọc, `1×` `Vé Vòng Quay (1906)`, cộng `1` bậc tiến độ danh hiệu **`#36` Ân Sư Vũ Trụ** (`3` đệ tử tốt nghiệp = nhận danh hiệu `30` ngày!).
- **Tất cả gửi qua `player_reward_inbox`** (`ref_key = 'MNT:GRAD:{relation_id}:{role}'`).

### 3.3 Chống Tự Làm Sư Phụ Cho Chính Mình (`Anti-Self-Mentoring`)

Bắt buộc kiểm tra **tại thời điểm ghép đôi VÀ tại thời điểm phát thưởng tuần / tốt nghiệp**:
1. **Khác tài khoản (`mentor_account_id != apprentice_account_id`).**
2. **Khác IP (`mentor_ip_hash != apprentice_ip_hash`):** Lấy từ `session.ipAddress` ([`MySession.java:34,70`](../../src/network/MySession.java#L34-L70)), băm `SHA-256(ip + salt)`. Ngoài ra lưu cả `signup_ip_hash` và `last_login_ip_hash` — nếu **từng trùng nhau trong 7 ngày gần nhất**, **từ chối ghép đôi**!
3. **Khác thiết bị (`device_fp`):** Nếu client FE gửi `deviceHash` (trong `cmd 120 sub 7` hoặc login payload tương lai), chặn cứng `mentor_device_hash == apprentice_device_hash`. Nếu client Zero-Rebuild chưa có `deviceHash`, bù bằng luật **không cùng IP + độ lệch giờ online tối thiểu + hoạt động thực tế của đệ tử** (`apprentice` phải tự gây `>= 40%` sát thương hoặc hoàn thành `>= 3` NV chính tuyến độc lập trong thời gian học!).
4. **Chống farm cấp tốc:** Quan hệ bị khóa tốt nghiệp nếu `< 48 giờ` kể từ `accepted_at` hoặc `mentor_weekly_log` có `< 2` nhiệm vụ tuần hoàn thành. Nếu phát hiện đổi IP sau khi ghép đôi để tự kéo 2 acc, gắn `status = 'SUSPENDED'` và ghi `security_audit_logs` (`category='MENTOR_ABUSE'`).
5. **Chống cướp công cuối chặng:** Không cho nhận làm đệ tử nếu nhân vật từng đạt `>= 1.5B SM` rồi hạ/lỗi dữ liệu, hoặc đã có dòng `status = 'GRADUATED'` trước đó.

### 3.4 DDL Cơ Sở Dữ Liệu (`mentor_relations`, `mentor_weekly_log`)

```sql
-- ============================================================================
-- FEATURE_MENTOR_SYSTEM — Bảng quan hệ Sư Đồ & nhật ký nhiệm vụ tuần
-- MySQL 8.0+ / MariaDB 10.3+ | utf8mb4 | Idempotent
-- ============================================================================
CREATE TABLE IF NOT EXISTS `mentor_relations` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `mentor_account_id` INT NOT NULL,
  `mentor_player_id` INT NOT NULL,
  `apprentice_account_id` INT NOT NULL,
  `apprentice_player_id` INT NOT NULL,
  `status` ENUM('PENDING','ACTIVE','GRADUATED','BROKEN','SUSPENDED') NOT NULL DEFAULT 'PENDING',
  `mentor_ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `apprentice_ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `mentor_device_hash` CHAR(64) NOT NULL DEFAULT '' COMMENT 'Rong neu client Zero-Rebuild',
  `apprentice_device_hash` CHAR(64) NOT NULL DEFAULT '',
  `apprentice_start_power` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `mentor_points_earned` INT UNSIGNED NOT NULL DEFAULT 0,
  `weekly_quests_done_total` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `requested_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `accepted_at` DATETIME NULL,
  `ended_at` DATETIME NULL,
  `end_reason` VARCHAR(100) NOT NULL DEFAULT '',
  `grad_reward_sent` TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_mr_mentor_status` (`mentor_player_id`, `status`),
  KEY `idx_mr_apprentice_status` (`apprentice_player_id`, `status`),
  KEY `idx_mr_ip_pair` (`mentor_ip_hash`, `apprentice_ip_hash`),
  KEY `idx_mr_grad_month` (`mentor_player_id`, `status`, `ended_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `mentor_weekly_log` (
  `relation_id` BIGINT UNSIGNED NOT NULL,
  `week_key` CHAR(8) NOT NULL COMMENT 'ISO year-week, VD: 2027-W01',
  `q_mob_kill` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 500 quai cung map',
  `q_boss_kill` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 2 Boss tap su',
  `q_side_task` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 5 Side Task',
  `q_tower_floor` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Muc tieu 10 tang Thap',
  `claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..3 = Q1..Q4',
  `mentor_claimed_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`relation_id`, `week_key`),
  KEY `idx_mwl_week` (`week_key`),
  CONSTRAINT `fk_mwl_relation` FOREIGN KEY (`relation_id`) REFERENCES `mentor_relations` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

*(Ghi chú: Trước khi `INSERT` trạng thái `ACTIVE`, Java service thực thi transaction kiểm tra: `COUNT(ACTIVE) < 3` cho `mentor_player_id`, `COUNT(ACTIVE|GRADUATED) == 0` cho `apprentice_player_id`, và `mentor_ip_hash != apprentice_ip_hash`.)*

---

## 4. Dự Thảo Cốt Truyện Chính Tuyến 36 → 45 (`MAX_ACTIVE_MAIN_TASK = 45`)

### 4.1 Kiểm chứng ID trống & Điều kiện kỹ thuật tiên quyết

Đối chiếu trực tiếp [`sql/nro_dev_latest.sql`](../../sql/nro_dev_latest.sql) và [`src/consts/ConstTask.java`](../../src/consts/ConstTask.java):

| Thành phần | Trạng thái hiện tại trong Repo/DB | Kế hoạch cấp phát NV 36–45 (0 xung đột) |
|---|---|---|
| **`task_main_template.id`** | `0..36` (`37` dòng, 0 gap); **`id = 36` đang là mốc kết thúc `'..'`** | **Ghi đè `id = 36`**, thêm mới **`id = 37..45`**, đặt mốc kết thúc mới tại **`id = 46` (`'..'`)** |
| **`task_sub_template.ducvupro`** | `1..166` (`166` dòng, 0 gap); **`166` đang là dòng kết thúc của `id = 36`** | **Ghi đè `ducvupro = 166`**, thêm liên tiếp **`ducvupro = 167..218`** (tổng **`53`** dòng gồm 1 sentinel `id=46`) |
| **`ConstTask.java`** | Đã sinh sẵn tới `TASK_299_20`! (`TASK_36_0 = 73728` L812, `TASK_45_0 = 92160` L1001, `TASK_46_0 = 94208` L1022) | **Không cần thêm hằng số!** |
| **`EventManager.java:90,358,398`** | Đang hard-clamp `Math.max(28, Math.min(35, ...))` | **Sửa giới hạn `35 → 45`** (mặc định vẫn giữ `MAX_ACTIVE_MAIN_TASK = 35` để mở dần từng NV!) |
| **Hotfix kèm theo cho NV 35** | `task_sub_template` `ducvupro = 164` ghi `map = 162`, nhưng **`BossesData.java:3063` spawn `DARK_KING_FU` tại `map 163`**! | **Sửa `ducvupro = 164` → `map = 163`** (Làng Plant nguyên thủy) và cập nhật `docs/NHIEM_VU_CHINH_TUYEN_29_35.md` |
| **Hook `TaskService.java`** | Chưa có `case 193, 195, 196, 197, 200` trong `checkDoneTaskGoToMap` / `checkDoneTaskKillMob` | Thêm `5` map case + `hookTowerFloor()` + `hookEquipTHDSetCount()` + `hookBossExpansion()` |

### 4.2 Ma trận tổng quan chuỗi NV 36 → 45 (Nối sạch từ `NV 35`)

> **Thưởng hiệu chỉnh `S2b`:** Giảm phát `Thỏi vàng (457)` ồ ạt so với `NV 29–35`, chuyển sang **`Xu Danh Dự Tháp (1911)`**, **`Mảnh Set Hủy Diệt (1909)`**, **`Ngọc`**, và **`SM/TN`** (vì ở `110B → 120B SM`, người chơi đã rất mạnh và `calSubTNSM` chia `100`). Mọi vật phẩm rơi từ NV đều gắn **`opt 30`**.

| NV | Tên nhiệm vụ | Mốc SM | Bản đồ / Hệ thống cầu nối | Boss / Mục tiêu chính | NPC trả | Thưởng hoàn thành (`S2b`, khóa `opt 30`) |
|:---:|---|:---:|---|---|---|---|
| **36** | Khởi Đầu Tháp Vô Tận | `110B` | `167, 169–173` *(Tháp Vô Tận)* | Hoàn thành Tầng 1 & Tầng 10 Tháp Vô Tận | `Quy Lão (13)` | `200` Ngọc · `150` Xu Tháp (`1911`) · `1` Vé Tháp (`1912`) |
| **37** | Bậc Thềm 115 Tỷ | `115B` | `167, 169–173` *(Tháp Vô Tận)* | Đạt Tầng 25 Tháp + `1,000` quái Cây Vũ Trụ (`160–163`) | `Whis (56)` | `300` Ngọc · `200` Xu Tháp · `1` Mảnh Hủy Diệt (`1909`) |
| **38** | Lõi Hủy Diệt Vũ Trụ 6 | `115B` | **`193`** *(Lõi Hủy Diệt U6)* | Hạ `2,500` quái U6 (`mob 92/99/104`) | `Whis (56)` | `350` Ngọc · `2` Mảnh Hủy Diệt · `50` Xu Codex (`1977`) |
| **39** | Khối Lập Phương Trọng Lực | `115B` | **`193`** *(Lõi Hủy Diệt U6)* | **`Ultimate Hearts` (`-963`, `1.8B HP`)** | `Whis (56)` | `500` Ngọc · `3` Mảnh Hủy Diệt · `1` Bình Oxy (`1898`) |
| **40** | Địa Ngục Dung Nham | `115B` | **`195`** *(Địa Ngục Dung Nham)* | Hạ `3,000` quái Địa Ngục (`mob 94/96/105/106`) | `Goku SSJ (60)` | `400` Ngọc · `2` Mảnh Hủy Diệt · `200` Xu Tháp |
| **41** | Lâu Đài Ma Vương & Hủy Diệt | `115B` | **`196`** *(Lâu Đài Ma Vương)* | Hạ `3,000` quái (`mob 97/98/102`) + kích hoạt **`2p` Set THD (`opt 251–252`)** | `Whis (56)` | `500` Ngọc · `4` Mảnh Hủy Diệt · `1` Vé Đổi Nội Tại (`1913`) |
| **42** | Vực Băng & Biển Sâu Ma Giới | `118B` | **`197`** *(Cơ chế Oxy `1898`)* | Hạ `3,000` quái (`mob 101/107/108`) + **`Broly Super` 3 dạng (`-960`)** | `Whis (56)` | `600` Ngọc · `5` Mảnh Hủy Diệt · `2` Bình Oxy |
| **43** | Cung Điện Tối Thượng — Vô Cực | `118B` | **`200`** *(Cung Điện Tối Thượng)* | Hạ `3,500` quái (`mob 88/89/100`) + **`Gogeta UI-Ego` (`-961`, `2.0B HP`)** | `Whis (56)` | `700` Ngọc · `5` Mảnh Hủy Diệt · `300` Xu Tháp |
| **44** | Bản Ngã Tối Thượng | `120B` | **`200`** + Tháp `167–173` | **`Vegito Ultra Ego` (`-962`, `2.1B HP`)** + Tầng `50` Tháp + **`4p` Set THD (`opt 253`)** | `Whis (56)` | `800` Ngọc · `6` Mảnh Hủy Diệt · `1` Hộp Đá `+10` *(chỉ khi `FEATURE_UPGRADE_PLUS_10`)* |
| **45** | Hồi Kết Kỷ Nguyên Vũ Trụ | `120B` | `163` + `167–173` + `200` | **`Dark King Fu` (`-949`, map `163`)** + Tầng **`100`** Tháp + **`5p` Set THD (`opt 254`)** | `Bardock (70)` / `Whis (56)` | `1,500` Ngọc · **`1` Rương Chọn SKH Hủy Diệt (`1910`, `opt 30`)** · `500` Xu Tháp |
| **46** | `..` *(Mốc kết thúc mới)* | — | — | Sentinel (`max_count = -1`) | — | — |

### 4.3 Chi tiết toàn bộ `53` dòng `task_sub_template` (`ducvupro = 166..218`)

| Mã NV | `ducvupro` | Nhiệm vụ con | `max_count` | `map` | `npc_id` | Điều kiện kích hoạt / Ghi chú |
|:---:|:---:|---|:---:|:---:|:---:|---|
| `36_0` | `166` *(thay sentinel)* | Gặp Quy Lão tìm hiểu Tháp Vô Tận | `1` | `5` | `13` | Nói chuyện `QuyLaoKame` (`map 5`) |
| `36_1` | `167` | Tiến vào Tháp Vô Tận | `1` | `167` | `-1` | Vào map `167` *(yêu cầu `FEATURE_ENDLESS_TOWER=true`)* |
| `36_2` | `168` | Vượt qua Tầng 1 Tháp Vô Tận | `1` | `169` | `-1` | Hook `EndlessTowerService.onFloorClear(p, floor >= 1)` |
| `36_3` | `169` | Vượt qua Tầng 10 Tháp Vô Tận | `1` | `170` | `-1` | Hook `EndlessTowerService.onFloorClear(p, floor >= 10)` |
| `36_4` | `170` | Báo cáo với Quy Lão Kame | `1` | `5` | `13` | Mở hướng sang Chuyển Sinh CS1 & Vũ Trụ 6 |
| `37_0` | `171` | Đạt 115 tỷ sức mạnh | `1` | `-1` | `-1` | `power >= 115_000_000_000L` (hoặc `ascension_tier >= 1`) |
| `37_1` | `172` | Tiêu diệt 1.000 quái Cây Vũ Trụ | `1000` | `161` | `-1` | Quái cụm `160–163` |
| `37_2` | `173` | Vượt qua Tầng 25 Tháp Vô Tận | `1` | `171` | `-1` | Hook `EndlessTowerService.onFloorClear(p, floor >= 25)` |
| `37_3` | `174` | Tích lũy 100 Xu Danh Dự Tháp | `100` | `-1` | `-1` | Đếm lúc nhận thưởng Tháp (`item 1911`) |
| `37_4` | `175` | Báo cáo với Whis | `1` | `154` | `56` | Whis mở dẫn truyện Lõi Hủy Diệt U6 |
| `38_0` | `176` | Đến Lõi Hủy Diệt U6 (Map 193) | `1` | `193` | `-1` | Qua `GokuSSJ (map 0)` hoặc `Whis (map 154)`, gate `15B` |
| `38_1` | `177` | Hạ 1.000 Godzila Hủy Diệt | `1000` | `193` | `-1` | `mob 92` tại map `193` (`32M HP`) |
| `38_2` | `178` | Hạ 1.000 Lõi Đỏ | `1000` | `193` | `-1` | `mob 99` tại map `193` (`18M HP`) |
| `38_3` | `179` | Hạ 500 Phù Thủy Hắc Ám | `500` | `193` | `-1` | `mob 104` tại map `193` (`38M HP`) |
| `38_4` | `180` | Báo cáo với Whis | `1` | `154` | `56` | Nhận manh mối Ultimate Hearts |
| `39_0` | `181` | Quay lại Lõi Hủy Diệt U6 | `1` | `193` | `-1` | `zone.map.mapId == 193` |
| `39_1` | `182` | Phá khiên & hạ Ultimate Hearts | `1` | `193` | `-1` | `BossID.ULTIMATE_HEARTS (-963)` (`1.8B HP`, 40 hit khiên) |
| `39_2` | `183` | Thu thập 1 Mảnh Set Hủy Diệt | `1` | `-1` | `-1` | Hook nhặt/đổi `1909` (hoặc `1964` sau hợp nhất) |
| `39_3` | `184` | Hạ thêm 1 lần Ultimate Hearts (Tổ đội) | `1` | `193` | `-1` | Tính cả người có `damage >= 5%` để khuyến khích co-op! |
| `39_4` | `185` | Báo cáo với Whis | `1` | `154` | `56` | Mở dẫn truyện Địa Ngục Dung Nham |
| `40_0` | `186` | Đến Địa Ngục Dung Nham (Map 195) | `1` | `195` | `-1` | Qua `GokuSSJ (0)` / `Whis (154)` (`FEATURE_MAPS_195_196`) |
| `40_1` | `187` | Hạ 1.000 Toppo hoặc Janemba | `1000` | `195` | `-1` | `mob 94` hoặc `mob 96` tại map `195` |
| `40_2` | `188` | Hạ 1.000 Frostbite | `1000` | `195` | `-1` | `mob 105` tại map `195` |
| `40_3` | `189` | Hạ 1.000 Snowy Tangerine | `1000` | `195` | `-1` | `mob 106` tại map `195` |
| `40_4` | `190` | Báo cáo với Goku SSJ | `1` | `0` | `60` | Chỉ dẫn tiến sang waypoint `195 → 196` |
| `41_0` | `191` | Tiến vào Lâu Đài Ma Vương (Map 196) | `1` | `196` | `-1` | Đi qua cổng phía đông map `195` (`x=1896..1920`) |
| `41_1` | `192` | Hạ 1.500 Thây ma Ma Giới | `1500` | `196` | `-1` | `mob 102` tại map `196` (`44M HP`) |
| `41_2` | `193` | Hạ 1.500 MEZ hoặc GOZ | `1500` | `196` | `-1` | `mob 97` hoặc `mob 98` tại map `196` (`46M HP`) |
| `41_3` | `194` | Kích hoạt hiệu ứng **2 món Set Thần Hủy Diệt** | `1` | `-1` | `-1` | `SetClothes` đếm `>= 2` món mang `opt 251` (`opt 252`) |
| `41_4` | `195` | Báo cáo với Whis | `1` | `154` | `56` | Trao gợi ý dùng Bình Oxy (`1898`) vào `197` |
| `42_0` | `196` | Tiến vào Vực Băng & Biển Sâu (Map 197) | `1` | `197` | `-1` | Đi từ cổng đông map `193` (`FEATURE_MAP_197_OXY`) |
| `42_1` | `197` | Hạ 1.500 Khủng Long Băng / Rắn Độc Ma Giới | `1500` | `197` | `-1` | `mob 107` hoặc `mob 108` tại map `197` |
| `42_2` | `198` | Hạ 1.500 Lõi Băng Xanh | `1500` | `197` | `-1` | `mob 101` tại map `197` (`20M HP`) |
| `42_3` | `199` | Hạ Broly Super (Dạng Base & SSJ1) | `1` | `197` | `-1` | `BossID.BROLY_SUPER_BOSS (-960)` (`currentLevel = 1`) |
| `42_4` | `200` | Hạ Broly Super SSJ3 | `1` | `197` | `-1` | `BossID.BROLY_SUPER_BOSS (-960)` (`currentLevel = 2`, `1.9B HP`) |
| `42_5` | `201` | Báo cáo với Whis | `1` | `154` | `56` | Mở cổng sang Cung Điện Tối Thượng (`200`) |
| `43_0` | `202` | Tiến vào Cung Điện Tối Thượng (Map 200) | `1` | `200` | `-1` | Đi từ cổng đông map `197` (`x=1968..1992`) |
| `43_1` | `203` | Đạt 118 tỷ sức mạnh | `1` | `-1` | `-1` | `power >= 118_000_000_000L` |
| `43_2` | `204` | Hạ 2.000 Hộ Vệ Quỷ Đỏ / Quỷ Xanh | `2000` | `200` | `-1` | `mob 88` hoặc `mob 89` tại map `200` (`45M HP`) |
| `43_3` | `205` | Hạ 1.500 Thánh Thạch Vàng & Gogeta UI-Ego | `1` | `200` | `-1` | Chỉnh tách nếu muốn: ưu tiên hạ `BossID.GOGETA_UI_EGO (-961)` |
| `43_4` | `206` | Báo cáo với Whis | `1` | `154` | `56` | Gợi ý kích hoạt 4 món THD trước Vegito |
| `44_0` | `207` | Đạt 120 tỷ sức mạnh (Giới hạn tối đa) | `1` | `-1` | `-1` | `power >= 120_000_000_000L` (`limitPower = 12`) |
| `44_1` | `208` | Kích hoạt **4 món Set Thần Hủy Diệt** | `1` | `-1` | `-1` | `SetClothes` đếm `>= 4` món mang `opt 251` (`opt 253` bỏ né Boss) |
| `44_2` | `209` | Vượt qua Tầng 50 Tháp Vô Tận | `1` | `172` | `-1` | Hook `EndlessTowerService.onFloorClear(p, floor >= 50)` |
| `44_3` | `210` | Tiêu diệt Vegito Ultra Ego | `1` | `200` | `-1` | `BossID.VEGITO_ULTRA_EGO (-962)` (`2.1B HP`, 35 hit khiên) |
| `44_4` | `211` | Báo cáo với Whis | `1` | `154` | `56` | Nhắc trận quyết chiến cuối cùng |
| `45_0` | `212` | Kích hoạt **5 món Set Thần Hủy Diệt** | `1` | `-1` | `-1` | `opt 254` (Xuyên 50% khiên, phá khiên `×2`, `+35%` ST Boss) |
| `45_1` | `213` | Vượt qua Tầng 100 Tháp Vô Tận | `1` | `173` | `-1` | Timer Boss **`240s`** (`#125`), thưởng huy hiệu Bá Chủ Tháp |
| `45_2` | `214` | Tái chiến Dark King Fu (Làng Plant NT) | `1` | **`163`** | `-1` | `BossID.DARK_KING_FU (-949)` tại **map `163`** (fix lỗi cũ `162`!) |
| `45_3` | `215` | Hạ lại Ultimate Hearts hoặc Vegito (Solo/Party) | `1` | `200` | `-1` | Tính cả 2 boss `-963` / `-962` (tối thiểu `5%` dmg) |
| `45_4` | `216` | Hoàn tất ghi danh Bảng Vinh Danh / Chuyển Sinh | `1` | `154` | `56` | Khuyến khích trải nghiệm `FEATURE_ASCENSION` CS1–CS5 |
| `45_5` | `217` | Báo cáo chiến thắng cuối cùng với Whis | `1` | `154` | `56` | Phát `Rương Chọn SKH Hủy Diệt (1910, opt 30)` |
| `46_0` | `218` | Bạn đã chinh phục đỉnh cao kỷ nguyên mới! | `-1` | `-1` | `-1` | Sentinel mới (`max_count = -1`) |

> **Thiết kế công bằng cho Boss co-op (`NV 39–45`):** Để tránh tình trạng tân thủ/người chơi trung cấp bị ks last-hit Boss (`-960..-963, -949`), hàm `checkDoneTaskKillBoss` nên mở rộng **nhận cả danh sách `topContributors`** (`damage >= 5% HP boss`) trong cùng zone, tương tự cơ chế `World Boss` tại `05_`.

---

## 5. Cải Thiện UX / Hint / Power-Gate (Zero-Rebuild 100%)

### 5.1 Chuẩn hóa lời thoại NPC & Quest-Tracker (`TaskService.java` + `OngGohan.java`)

| Vị trí cần sửa | Nội dung cũ gây khó hiểu / phản cảm | Nội dung mới ngắn gọn, rõ mục tiêu (Zero-Rebuild) |
|---|---|---|
| `OngGohan.java:34-43` | Quảng cáo VND/COIN/nạp admin ngay màn hình đầu | `"Chào con! Bắt đầu hành trình tại đây:\n- Nhấn [GiftCode] nhập mã tân thủ.\n- Mở [Quà 7 Ngày] để tăng tốc lên 15 Tỷ SM!\n- Đạt 15 Tỷ SM sẽ mở khóa Vũ Trụ 6 (Map 193) & Địa Ngục (Map 195)."` *(giữ menu nạp tiền gọn ở mục cuối / NPC Santa)* |
| `OngGohan.java:58-66` | Nói *"hỗ trợ DHVT, Trung úy trắng"* nhưng thực tế nhảy NV 18→20 | Sửa cả điều kiện lẫn text: chỉ hỗ trợ đúng mốc ghi rõ (ví dụ **`TASK_18_0`**, giảm số lượng hoặc nhắc *"Mở menu Hỗ trợ → Sư Đồ / Bùa x3 để vượt nhanh!"*) — **bỏ bug cộng thưởng NV 19 miễn phí**. |
| `OngGohan.java:75-102` | Nói *"Fide cấp 3"* nhưng check `TASK_23_3` + **trừ oan 10k VND** | Đồng bộ điều kiện **`TASK_21_3` (Fide cấp 3)** và sửa: **`int cost = doneTask ? 0 : 10000;`** (miễn phí tuyệt đối khi đã xong NV!). |
| `TaskService.java:904` (`TASK_7_3`) | *"chưa chơi đồ"* | `"Con làm tốt lắm! Ghé %8 mua Găng, Giày & Đậu thần nếu cần.\nĐừng quên mở [Quà 7 Ngày] nhận Cân đẩu vân & Bùa x2!"` + thêm `break;`. |
| `TaskService.java:968,975,990` (`TASK_12–14`) | Sai số thành viên (`5`/`3`/`2`) + lỗi chính tả `"àội"`, `"s   iao"` | Thống nhất đúng hằng số code: **`"cùng 1 đồng bang (2 người trở lên) tốc độ tính ×2; đi 1 mình vẫn tính ×1!"`** — đồng thời **bỏ khóa chặn `if (player.clan != null)`** ở `TASK_14/15` để người chưa có bang không bị softlock! |
| `TaskService.java:1078,1096,1102,1110,1134,1149` | `"NgocRongOnline"`, `"Ngon"`, `"I a cờ bú"`, `"Tokuda"`, `"=))"`, `"Khét đấy nhề!"` | Thay bằng thoại hướng dẫn đúng lore + chỉ rõ map kế tiếp (VD `TASK_20_6`: *"Tiểu đội Sát Thủ đã bị đánh bại! Tiếp theo hãy đạt 2 tỷ SM và tìm diệt Fide đại ca ở Xayda."*). |
| `task_sub_template` `ducvupro=111` (`NV 27`) | `notify`: `'Nâng sức đánh gốc lên 35K'` | Sửa đồng bộ DB: **`'Nâng sức đánh gốc lên 10K (mở bảng Tiềm năng nâng Sức đánh)'`**. |
| `task_main_template` `id=11` & `23` | Câu trích cờ bạc & lỗi `"Chạm chán"` | Đổi `id=11` thành hướng dẫn ngắn + nhắc mốc **Mở Porata ở `1.5M SM` (Uron)**; sửa `"Chạm chán"` → **`"Chạm trán"`**. |
| `task_sub_template` `ducvupro=164` (`NV 35`) | `map = 162` (sai chỗ!) | Sửa **`map = 163`** (Làng Plant nguyên thủy — khớp `BossesData.java:3063`). |
| `TaskService.java:321` (`TASK_11_0`) | `if (power >= 40000)` chạy nhầm vào `TASK_11_0` | **Xóa dòng `320-322`**, giữ duy nhất `if (power >= 500_000) doneTask(TASK_11_0);`. |
| `TaskService.java:1545-1597` (`paySideTask`) | Triple-count `NONG_DAN_CHAM_CHI` | Giữ duy nhất **1** lệnh `updateCountBagesTask(..., NONG_DAN_CHAM_CHI, 1)` sau khi cộng thưởng thành công! |
| `ConstTask.java:16` (`GOLD_HELL`) | `25` vàng! | Sửa thành **`500_000`** vàng (khớp tiến trình `5K → 20K → 50K → 200K → 500K`). |
| `TaskService.java:1264` (`loadTask`) | Hardcode IP `36.50.135.149` + `System.exit(1)` | Gỡ/vô hiệu hóa trong bản Phase 0 hoặc đọc từ config (an toàn VPS mới). |
| `Shop 25 QUY_LAO` (`tab 41–43`) | Trống `0` item | Ẩn menu shop trống hoặc nhân bản các sách cơ bản từ `Shop 4 URON` sang để tránh shop rỗng. |

### 5.2 Telegraph Cổng Sức Mạnh **`15 Tỷ SM`** (`Power-Gate Telegraphs`)

Áp dụng **Zero-Rebuild** (chỉ gửi text menu / `sendThongBao` — không cần sửa client):
1. **Nhãn menu động tại `GokuSSJ.java:30-35` & `Whis.java:58-63`:**
   - Khi `power < 15_000_000_000L`: hiển thị **`"Vũ Trụ 6\n(Cần 15 Tỷ SM)"`** và **`"Địa Ngục\n(Cần 15 Tỷ SM)"`**.
   - Khi `power >= 15_000_000_000L`: bỏ cảnh báo, hiện **`"Vũ Trụ 6\n(Map 193)"`** / **`"Địa Ngục\n(Map 195)"`**!
2. **Thông báo tiến độ % khi chạm cổng (`GokuSSJ.java:72,80`, `Whis.java:144,152`):**
   - Thay câu cụt cũ bằng: **`"Cần 15 Tỷ SM để vào Map 193/195! Hiện có: X Tỷ (YY%). Gợi ý: Bật Rookie Boost x2, nhận Quà 7 Ngày & bái Sư Phụ (+25% TNSM)!"`**
3. **Thông báo chúc mừng tự động khi vượt ngưỡng `15,000,000,000L` (hook `NPoint.java`):**
   - Phát 1 lần `sendThongBao` + toast `cmd 120 sub 5` *(nếu `capBits bit1`)*: **`"CHÚC MỪNG ĐẠT 15 TỶ SM! Bạn đã mở khóa Vũ Trụ 6 (193), Địa Ngục (195) & có thể nhận Đệ Tử Sư Đồ!"`**

### 5.3 Liên Kết Chặt Chẽ Với `Rookie Boost → 15B SM` (`05_` Mục 4.1)

Tránh nhân bội mất kiểm soát (**Anti-Stack Explosion**) tại **`src/player/NPoint.java:1647`**:

```java
// 1. BẮT BUỘC: Xóa dòng lặp tdTriTue4 tại NPoint.java:1665-1667 (đang gây ×9 thay vì ×5!)
// 2. Rookie Boost (từ Spec 05_ Mục 4.1) — CHỈ TĂNG TNSM, KHÔNG tăng drop vàng/457/SKH:
long bonusPercent = 0; // cộng tuyến tính trước khi nhân RATE_EXP_SERVER
if (this.power < 1_500_000_000L) {
    bonusPercent += 200; // ×3.0 TNSM tổng (base 100% + 200%)
} else if (this.power < 15_000_000_000L) {
    bonusPercent += 100; // ×2.0 TNSM tổng
}
// 3. Mentor Buff (khi FEATURE_MENTOR_SYSTEM bật & cùng map/khu với Sư Phụ):
if (EventManager.FEATURE_MENTOR_SYSTEM && this.player.isWithActiveMentorSameZone()) {
    bonusPercent += 25;  // +25% cộng tuyến tính (không nhân chồng!)
}
// 4. Trần an toàn cho Tân Thủ (< 15B): tối đa tổng hệ số EXP nội bộ <= ×10 (trước RATE_EXP_SERVER)
long maxExpMult = 10L;
tiemNang = Math.min(tiemNang + (tn * bonusPercent / 100L), tn * maxExpMult);
```

- **Khóa thời gian đạt `15B SM`:** Có `Rookie Boost` (`05_`) + `Quà 7 Ngày` (`D1–D7`) + `Sư Đồ (+25%)` → người chơi mới chăm chỉ (60–90 phút/ngày) đạt **`1.5B SM` trong `~1.5 ngày`** và **`15B SM` trong `3–5 ngày`**, chạm đúng nhịp mở Map `193/195/196` & `Tốt nghiệp Sư Đồ`!
- **Bảo vệ kinh tế:** Tân thủ `< 1.5B SM` giữ nguyên khóa giao dịch tự do (`Trade` / `Consign`) chống clone farm; **0** tăng tỷ lệ rơi `457` hay `SKH`.

---

## 6. Kiểm Tra Chống Trùng Lặp ID & Tài Nguyên (Đối Chiếu `00_MASTER_FEATURE_ROADMAP_2026.md`)

Tất cả tài nguyên mới đề xuất trong tài liệu này đã được kiểm chứng **0 xung đột** trên `sql/nro_dev_latest.sql`, `scripts/sprint5_expansion_all.sql`, `docs/research/sql_drafts/*.sql`, và `00_`–`10_`:

| Loại tài nguyên | Cấp phát của `12_` | Dải đã chiếm dụng (`00_`) | Kết quả kiểm chứng |
|---|---|---|---|
| **Cờ `FEATURE_*`** | `FEATURE_NEWBIE_7DAY = false`, `FEATURE_MENTOR_SYSTEM = false` | 29 cờ cũ + 3 cờ `07_` | **0 trùng** (mặc định `false`, thêm vào `EventManager`, `event_config.properties`, `web_event_state`) |
| **Bảng DB mới (`4` bảng)** | `newbie_7day_progress`, `newbie_7day_rewards`, `mentor_relations`, `mentor_weekly_log` | 42 bảng live + 36 bảng `sql_drafts` | **0 trùng** (quét regex toàn repo = `0` hits) |
| **`item_template`** | **`1980–1983`**: `1980` Rương Tân Thủ N1, `1981` Rương Tốt Nghiệp 15B, `1982` Lệnh Bài Ân Sư, `1983` Rương Đệ Tử Xuất Sư | `1835, 1871–1898, 1900, 1901–1929, 1930–1960, 1961–1963, 1964–1979` | **0 trùng** (trích từ dải trống **`1980–1999`**; tái dùng `1898, 1901, 1906, 1909/1964, 1910, 1911–1913, 1977, 1979`) |
| **`icon_id` (`x1+x4`)** | **`14457–14460`** (map 1:1 cho `1980–1983`) | `15623–15659`, `14449–14456` | **0 trùng** (`x1` + `x4` đã xác minh tồn tại trên `New/data/icon/`, `0` hits toàn SQL/drafts/docs) |
| **`data_badges`** | **`#35`** Tân Thủ Kiến Tạo · **`#36`** Ân Sư Vũ Trụ *(PK rõ ràng!)* | `1–9, 10–11, 12–19, 20–24, 25–29, 30–34` | **0 trùng** (dải trống **`35+`**; `AUTO_INCREMENT = 223`) |
| **`data_badges.idEffect`** | **`250`** (`#35`) · **`251`** (`#36`) | `218–256` trừ `250, 251` | **0 trùng** (`effdata + x1 + x4` đã xác minh đủ, `0` hits trong `data_badges`/drafts) |
| **`ConstNpc`** | **`1036–1039`** (Menu Tân Thủ 7 Ngày & Sư Đồ) | Tới `1014`, `1020–1035` (`05_`) | **0 trùng** (dải trống **`1036+`**) |
| **`task_main_template`** | Ghi đè sentinel **`36`**, thêm **`37..45`**, sentinel mới **`46`** | `0..36` | **0 trùng** (theo đúng chuẩn mở dần `01_..07_`) |
| **`task_sub_template.ducvupro`** | Ghi đè sentinel **`166`**, thêm **`167..218`** (`53` dòng) | `1..166` | **0 trùng** (liên tiếp, 0 gap) |
| **`BossID`** | Tái dùng **`-949`**, **`-960..-963`** *(không cấp mới)* | `-949`, `-960..-963`, `-970..-992` | **0 trùng** |

> **Cảnh báo đồng bộ trước khi chạy live:** Hợp nhất mã `Mảnh Set Hủy Diệt` (`1909` ở `draft_sprint6` vs `1964` ở `05_`/`draft_sprint7b`) và `Vé Đổi Nội Tại` (`1913` vs `1979`) theo đúng khuyến nghị `sql-drafter` (`#161`) để chỉ tồn tại **1 mã duy nhất** trong code Java và seed `newbie_7day_rewards`.

---

## 7. Lộ Trình Triển Khai Đề Xuất (Tích Hợp Vào `00_`)

| Bước | Đợt Sprint | Hạng mục thực thi | Effort | Điều kiện nghiệm thu (Smoke Test) |
|:---:|:---:|---|:---:|---|
| **1** | **Phase 0 (`W1`)** | Vá `GiftCodeService.java:71-73` + hạ `tanthu` (bỏ `50× 457`), hạ ngọc tạo acc `PlayerDAO.java:40`, xóa dup `tdTriTue4` (`NPoint.java:1665`), vá `OngGohan.java:58-102`, `TaskService.java:321,904,1264,1545-1597`, `ConstTask.java:16`, fix `ducvupro=111,164` (`map 163`) | **`S`** | Acc mới nhập `tanthu` không nhận `1.85B` vàng; `TASK_11_0` chỉ qua ở `500K`; `OngGohan` không trừ oan `10K VND`; `Dark King Fu` đúng map `163` |
| **2** | **W3–W4** | UX/Hint Zero-Rebuild (viết lại thoại `TASK_7_3..25_5`, bỏ khóa `clan != null` NV `14–15`, telegraph `15B SM` trên `GokuSSJ`/`Whis`, ẩn/đổ sách `Shop 25 QUY_LAO`) | **`S`** | Test tân thủ không vào bang vẫn đếm quái `NV 14/15`; menu hiện đúng `(Cần 15 Tỷ SM)` khi `< 15B` |
| **3** | **W4–W5** | Triển khai **`FEATURE_NEWBIE_7DAY`** (`newbie_7day_progress`, `newbie_7day_rewards`, `item 1980–1981`, `badge #35`, `player_reward_inbox`) | **`M`** | Tạo 4 acc cùng IP: acc thứ 4 bị gắn `reward_blocked=1`; ngắt kết nối khi nhận quà không double-claim |
| **4** | **W5–W6** | Triển khai **`FEATURE_MENTOR_SYSTEM`** (`mentor_relations`, `mentor_weekly_log`, `item 1982–1983`, `badge #36`, cộng `+25%` TNSM cùng zone) | **`M`** | Test ghép 2 acc cùng IP/cùng `account_id` bị chặn; tốt nghiệp `< 48h` hoặc `< 2` NV tuần bị chặn |
| **5** | **W10+** | Nâng clamp `EventManager.java:358,398` (`35 → 45`), thêm hook `193/195/196/197/200` + Tháp + `Set THD 2/4/5p`, rồi mở dần từng SQL `NV 36 → NV 45` mỗi 1–2 tuần | **`M–L`** | `MAX_ACTIVE_MAIN_TASK` giữ `35` lúc deploy; mở thử `NV 36` trên staging → hoàn thành đủ 5 bước, 0 `IndexOutOfBoundsException` khi load save cũ |
