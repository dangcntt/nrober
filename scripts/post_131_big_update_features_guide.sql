-- ============================================================================
-- Post #131: Big Update 2026-2027 Feature List & Step-by-Step Player Guide
-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, zero USE statements.
-- Safe to import live — NO Java restart required!
-- URL after import: /bai-viet.php?id=131
-- ============================================================================

SET NAMES utf8mb4;

INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `trangthai`, `like`) VALUES (
131,
'[BIG UPDATE 2026-2027] Lộ Trình Tính Năng Mới & Hướng Dẫn Chi Tiết Từng Bước (Phase 0 -> Sprint 6-9)',
'Chào các chiến binh **Trả Thù Tuổi Thơ**! Bản cập nhật lớn lần này hoàn thiện toàn bộ nền tảng bảo mật **Phase 0**, đồng bộ **Giáp Cấp 6 & Shop Chi Chi**, và **tích hợp sẵn 28 hệ thống mới thuộc Sprint 6–9** sẽ được **mở dần theo từng đợt** để máy chủ luôn sôi động và cân bằng.

> [!IMPORTANT] **Nguyên tắc mở tính năng:** Toàn bộ hệ thống Sprint 6–9 đã cài sẵn trong mã nguồn nhưng **đang tạm đóng (`false`)** và sẽ mở từng đợt kèm thông báo chính thức trên Diễn đàn & nút trên thanh menu Web. Khi một tính năng chưa mở, các trang liên quan sẽ tự ẩn hoặc hiển thị trạng thái *"Sắp ra mắt"*.

---

## Bảng Tổng Quan Lộ Trình Cập Nhật

| Đợt | Giai đoạn | Tính năng nổi bật | Trạng thái hiện tại |
|---|---|---|---|
| **Đợt 0** | **Phase 0 + VPS Sync** | Vá chống dupe/lỗi giao dịch, **Set Thần Hủy Diệt (`251–254`)**, **Giáp tập luyện cấp 6 (`#1904`)**, **Shop Chi Chi 21 món**, **8 Hộp quà VIP/Sự kiện**, fix tràn `short`/`byte` | **ĐÃ MỞ LIVE** |
| **Đợt 1** | **Sprint 6** | **Tháp Vô Tận 100 Tầng**, **Hộ Chiếu 30 Ngày**, **Điểm danh · NV Ngày · Vòng quay Pity 50 · Mời bạn**, **Bảo hiểm rơi SKH**, **Radar Boss Live**, **Trang Bang Hội**, **HUD `cmd 120`** | Sắp mở (đang tắt) |
| **Đợt 2** | **Sprint 7** | **Siêu Hạng Mùa Giải (ELO)**, **Boss Bang Hội 7 Tầng**, **Bang Chiến 3 Lãnh Địa**, **Bách Khoa Toàn Thư (Codex)**, **Boss Thế Giới Liên Kênh**, **Hỗ trợ trở lại (Comeback)**, **Đố Vui · Câu Cá · Săn Kho Báu**, **Sự Kiện 2.0** | Sắp mở (đang tắt) |
| **Đợt 3** | **Sprint 8 & 9** | **Chợ Đen Cuối Tuần**, **Chuyển Sinh Vũ Trụ (`CS1–CS5`)**, **Đệ Tử Tiến Hóa 2.0 & BT4 (`#1930–#1932`)**, **Tân Thủ 7 Ngày & Sư Đồ**, **NV Chính `#36–#45`**, **Mốc Tích Nạp Minh Bạch**, **Chiến dịch GiftCode**, **Rèn Đồ Nhanh (`Crafting 2.0`)**, **Admin BI Telemetry** | Sắp mở (đang tắt) |

---

## Phần 1 — ĐÃ MỞ LIVE NGAY (Phase 0 · Giáp Cấp 6 · Shop Chi Chi)

### 1.1 Vá Bảo Mật, Chống Dupe & Ổn Định Máy Chủ (Phase 0)
- **Giao dịch & Ký gửi:** Khóa vật phẩm ngay khi bấm Khóa/Sẵn sàng, chống đổi đồ phút chót, đồng bộ tiền tệ Ký gửi về **Thỏi Vàng (`#457`)**, chặn hoàn toàn lỗi mua bán số âm / tràn số `int`.
- **Chuyển hóa & Chế tạo Thiên Sứ:** Kiểm tra đủ ô trống túi trước khi trừ vàng/ngọc/nguyên liệu; giữ nguyên **Set Thần Hủy Diệt (`251–254`)** khi chuyển hóa trang bị.
- **Đổi tên, Quà tặng, Thách đấu & Rơi đồ:** Đóng chặt các lỗ hổng tràn số, trừ tiền nguyên tử (`atomic`) trong DB, khóa tiền cược Thách đấu trước khi vào trận (trả 90% tổng cược cho người thắng).
- **Diễn đàn & Web:** Khôi phục truy cập Diễn đàn & bài viết, chống giả mạo IP, tối ưu tải bảng xếp hạng.
- **Hợp thể & Hiệu năng:** Chốt mã hợp thể **Bông Tai Cấp 4 (`typeFusion = 11`, không trùng Gogeta `10`)**; chặn tràn gói tin `ItemOptionTemplate` giúp Client không còn bị treo màn hình *"Xin chờ"*.

### 1.2 Hướng Dẫn Nâng Giáp Tập Luyện Cấp 6 (`#1904`)
1. **Bước 1 — Chuẩn bị nguyên liệu:** Sắm **3 Giáp tập luyện cấp 5 (`#1869`)** (có bán tại **Shop Chi Chi** — đã chuẩn hóa chỉ số `Giáp +20.000`, `60 phút` an toàn không tràn số) và **10.000 Ngọc Xanh**.
2. **Bước 2 — Gặp NPC:** Di chuyển tới **Map `102`** và nói chuyện với **Bulma Tương Lai**.
3. **Bước 3 — Chọn nâng cấp:** Chọn mục **"Nâng cấp Giáp cấp 6"** → bỏ 1 Giáp cấp 5 đại diện vào ô nâng cấp (hệ thống tự cộng đủ 3 Giáp cấp 5 trong hành trang).
4. **Bước 4 — Xác nhận:** Chừa ít nhất **1 ô trống hành trang**, bấm xác nhận. Tỉ lệ thành công **50%**:
   - *Thành công:* nhận **1 Giáp tập luyện cấp 6 (`#1904`)**, giữ nguyên toàn bộ dòng chỉ số của giáp được chọn (mất 3 Giáp cấp 5 + 10.000 ngọc).
   - *Thất bại:* mất 3 Giáp cấp 5 và 10.000 ngọc.

### 1.3 Shop Chi Chi (Đảo Kame — Map `5`) & 8 Hộp Quà Sự Kiện
- **Đã gộp đủ 21 món** trong Shop Chi Chi (`SHOP_CHI_CHI`):
  - Giữ đủ **12 món hiện hành** (Túi Ngọc Rồng Băng `#1895`, Hộp/Tất Giáng Sinh `#648/#649`, Ngôi sao tinh tú `#1899`, 3 Cải trang `#710` `2.000` ngọc · `#711` `3.000` ngọc · `#1710` `5.000` ngọc, 3 Hộp VIP Day `#1896–#1898`, Thỏi Vàng NRJ `#1903` loại `27`, Giáp cấp 5 `#1869`).
  - Khôi phục đủ **9 món sự kiện Noel** (`#1608, #1614–#1616, #1628, #1635`, Pet Capybara `#1629`, Thú cưỡi Cây thông `#1749`, Diều rồng băng `#1751` kèm đầy đủ chỉ số).
- **Đã vá 8 Hộp quà / Rương:** `GGTSUPER Day VIP (#1896)`, `GGTXENO Day VIP (#1897)`, `VGTCC Day VIP (#1898 — sửa hạn 3 ngày thành 30 ngày)`, `Ngôi sao tinh tú (#1899 — cộng đúng điểm Top Ngôi sao tinh tú & chặn tràn HP/KI)`, `Capsule cải trang VIP (#1901)`, `Hộp Thiên Sứ (#1902)`, `Rương SPL VIP (#1453)`, `Rương Mảnh Thiên Sứ (#1173)`.
- **Bán SLL Thỏi Vàng NRJ (`#1903`):** Bấm bán `#457` hoặc `#1903` hệ thống sẽ bán đúng loại bạn đã chọn (hết nhầm lẫn), có kiểm tra tràn vàng tối đa.

---

## Phần 2 — ĐỢT 1: Sprint 6 (Sắp Mở Dần)

### 2.1 Tháp Vô Tận 100 Tầng (`Maps 167, 169–173`)
1. **Bước 1 — Vào Sảnh Chờ:** Qua NPC dẫn đường để tới **Sảnh Tháp Vô Tận (Map `167`)**.
2. **Bước 2 — Lượt vào mỗi ngày:** Mỗi nhân vật có **3 lượt miễn phí/ngày**, có thể dùng thêm **Vé Tháp (`#1912`, tối đa +2 lượt/ngày)**. Có thể đi **Solo** hoặc **Tổ đội tối đa 4 người** (có cơ chế chống kéo tân thủ sai tầng).
3. **Bước 3 — Vượt tầng & Canh giờ:**
   - Tầng quái thường (`169–172`): thời gian **`180 giây`**.
   - Tầng Boss (`173`, mỗi mốc tầng Boss `-970..-979`): thời gian **`240 giây`** *(đã cân bằng chuẩn cho cả tầng 100)*.
   - Mỗi tuần xoay vòng **1 trong 5 Biến Số Tuần** (trong đó biến số *Speed Run* rút ngắn 25% thời gian).
4. **Bước 4 — Nhận thưởng:** Quà vượt mốc & BXH Tuần được chuyển thẳng vào **Hộp Thư Thưởng (`player_reward_inbox`)**, không lo mất đồ khi đầy hành trang.

### 2.2 Hộ Chiếu Chiến Binh 30 Ngày (`/ho-chieu.php`)
1. **Bước 1 — Theo dõi trên Web & trong Game:** Khi bật tính năng, thanh menu Web hiện mục **Hộ Chiếu** (`/ho-chieu.php`); trong game hiện chấm đỏ số quà chưa nhận (qua `cmd 120 sub 5`).
2. **Bước 2 — Tích XP hằng ngày:** Giới hạn công bằng mỗi ngày gồm **300 XP** từ quái/nhiệm vụ ngày + **500 XP** từ săn Boss. Có thể dùng **Thẻ +250 XP Hộ Chiếu (`#1997`)** hoặc **Thẻ XP (`#1905`)** để tăng nhanh.
3. **Bước 3 — Mở nhánh VIP (tùy chọn):** Dùng **Vé VIP Hộ Chiếu (`#1835`)** để mở thêm toàn bộ hàng thưởng VIP (gồm **Rương HC I `#1994`**, **Rương HC II `#1995`**, **Rương HC VIP `#1996`** và **Danh hiệu `#20–#24`**).
4. **Bước 4 — Nhận quà:** Bấm nhận trực tiếp từng mốc trên `/ho-chieu.php` — quà vào Hộp Thư Thưởng an toàn (chống bấm đúp).

### 2.3 Trung Tâm Giữ Chân Người Chơi (`/retention.php`)
1. **Điểm danh 30 ngày:** Điểm danh mỗi ngày trên Web giữ chuỗi (`streak`), nhận thưởng đặc biệt tại mốc **Ngày 7 · 14 · 21 · 30** (giới hạn 3 tài khoản/IP/ngày, tặng kèm `+150 XP Hộ Chiếu`).
2. **Nhiệm vụ Ngày / Tuần:** 6 nhiệm vụ tự đồng bộ tiến độ → bấm nhận trực tiếp trên Web.
3. **Vòng quay May Mắn minh bạch:** 8 ô tỉ lệ công khai tổng **`100%`**, có **bảo hiểm cứng 50 lượt (`Hard Pity 50`)** chắc chắn nổ thưởng lớn, giới hạn 100 lượt/ngày.
4. **Mời bạn đồng hành:** Lấy link giới thiệu trên Web; nhận thưởng khi bạn đạt mốc **100M Sức mạnh + điểm danh đủ 3 ngày** (giới hạn 5 lượt/IP/tháng).

### 2.4 Bảo Hiểm Rơi SKH (`SkhPity`)
- Mở **Rương SKH / Vé Tặng Ngọc** có tỉ lệ **`12%`** gốc ra **Set Thần Hủy Diệt (`251–254`)**.
- **Soft Pity:** Từ lần trượt thứ **11**, mỗi lần mở tiếp theo cộng thêm **`+10%` tỉ lệ**.
- **Hard Pity:** Đến lần thứ **15**, chắc chắn nhận đồ Set Thần Hủy Diệt.
- **Đổi Mảnh:** Tích đủ **25 Mảnh SKH (`#1909`)** đổi ngay **1 Rương chọn SKH (`#1910`, khóa giao dịch)**.

### 2.5 Radar Boss Live (`/radar-boss.php`) & Trung Tâm Bang Hội (`/bang-hoi.php`)
- **Radar Boss (`/radar-boss.php`):** Xem danh sách Boss đang xuất hiện, bản đồ và 20 lịch sử hạ Boss gần nhất (tự ẩn số khu/tọa độ người chơi để đảm bảo công bằng săn Boss).
- **Trung Tâm Bang Hội (`/bang-hoi.php`):** Xem BXH Top 3 Bang Hội, tìm kiếm Bang và xem thành viên / thành tích BĐKB công khai.
- **HUD mới (`cmd 120`):** Khi mở trên Client Unity: **`sub 4`** đồng bộ thanh **Oxy Map 197 (`#1993`)**, **`sub 5`** báo chấm đỏ Hộ Chiếu/NV ngày, **`sub 6`** hiện tầng & đồng hồ Tháp Vô Tận.

---

## Phần 3 — ĐỢT 2: Sprint 7 (Sắp Mở Dần)

### 3.1 Siêu Hạng Mùa Giải 30 Ngày (`Seasonal PvP`)
1. **Bước 1 — Ghép trận:** Chu kỳ mùa giải **30 ngày (`YYYY-MM`)**, điểm khởi đầu **`1.000 ELO`**, hệ thống tự ghép đối thủ trong khoảng **`±200 ELO`**.
2. **Bước 2 — Luật cân bằng PvP:** Giảm 50% hiệu ứng chí mạng Set Thần Hủy Diệt (`7%` 2 món / `12%` 4 món), giới hạn mỗi đòn tối đa **`25% HPmax`**, hồi chiêu Đậu thần **`10 giây` / tối đa 3 viên/trận**.
3. **Bước 3 — Chống cày điểm ảo:** Tự động giảm điểm khi gặp trùng đối thủ, chặn cộng ELO cùng IP, trừ `-25 ELO/tuần` nếu nghỉ trên 7 ngày từ mốc `>= 1.800 ELO`.
4. **Bước 4 — Nhận thưởng:** Đạt 7 bậc hạng nhận **Điểm Vinh Dự (`#1911`)**, Ngọc, **Mảnh SKH (`#1909`)** và **Danh hiệu `#25–#27`** qua Hộp Thư Thưởng.

### 3.2 Boss Bang Hội 7 Tầng (`Guild Boss -980..-986`)
1. **Bước 1 — Điều kiện:** Thành viên đã ở trong Bang tối thiểu **`2 ngày`**.
2. **Bước 2 — Tham chiến:** Mỗi ngày có **2 lượt đánh (`120 giây`/lượt)**. Tổng 7 tầng Boss có khiên pha & cửa sổ phá khiên (tối ưu cho đội hình đeo **Set Thần Hủy Diệt 4–5 món**).
3. **Bước 3 — Chia thưởng tuần:** Cần đạt sát thương tối thiểu **`>= 1%` tổng sát thương Bang** hoặc **`>= 50 triệu`** để nhận thưởng cuối tuần qua Hộp Thư (mỗi tài khoản chỉ nhận 1 Bang/tuần).

### 3.3 Bang Chiến 3 Lãnh Địa (`Maps 186–188`)
1. **Bước 1 — Lịch mở:** Thứ **3 · 5 · Chủ Nhật** khung giờ **`21:15–22:00`** (không trùng khung Ngọc Rồng Sao Đen).
2. **Bước 2 — Ghi điểm:** Tranh giành 3 lãnh địa (*Trái Đất · Namếc · Xayda*) liên kênh (`zone 0`): giữ tế đàn (`+10 điểm / 5 giây`), hạ Hộ Vệ `-987` (`+60` top sát thương / `+40` đòn cuối), PK đối thủ (`+5 điểm`, có chặn farm clone cùng IP).
3. **Bước 3 — Đặc quyền Bang thắng:** Nhận buff **`+5% EXP & Vàng`**, quỹ vàng Bang và **Danh hiệu `#29`** cho Bang chủ.

### 3.4 Bách Khoa Toàn Thư (`Codex`)
1. **Bước 1 — Mở mục sưu tập:** Tích lũy 6 nhóm: *Quái · Boss · Cải trang · Thẻ Radar · Bản đồ · Thành tựu*.
2. **Bước 2 — Nhận chỉ số vĩnh viễn:** Mỗi mục mở khóa cộng chỉ số vĩnh viễn (tự giới hạn an toàn: **100% hiệu lực PvE / 50% trong PvP**).
3. **Bước 3 — Đổi thẻ dư & nhận mốc:** Thẻ dư tự tái chế thành điểm; các mốc **`50 / 100 / 150 / 250 / 400 điểm`** thưởng **Danh hiệu `#30–#34`** và vật phẩm hiếm (`#1964, #1965, #1977, #1979`).

### 3.5 Boss Thế Giới Liên Kênh (`World Boss Co-Op -988..-992`)
1. **Bước 1 — Lịch xuất hiện:** Thứ **3 · 5 · Chủ Nhật** lúc **`20:30–21:00`** tại cụm Map `105–110`.
2. **Bước 2 — Cơ chế co-op:** Máu Boss tự cân bằng theo lượng người online (**`2 tỷ HP / người online`**), có **9 lớp khiên pha** tại các mốc `90% -> 10% HP` (mỗi khiên yêu cầu nhiều người cùng đánh phá, **THD 5 món** phá khiên x2).
3. **Bước 3 — Hào Quang Tân Thủ:** Người chơi dưới **`15 tỷ SM`** được bảo hộ sát thương tối thiểu `10.000` và `+100% HPmax` để cùng tham gia săn Boss.
4. **Bước 4 — Nhận thưởng 4 bậc:** Cần đánh ít nhất **10 đòn**, không AFK quá `180 giây`; thưởng cuối trận phát qua Hộp Thư Thưởng (chống ks đòn cuối).

### 3.6 Hỗ Trợ Trở Lại, Đố Vui, Câu Cá & Lịch Sự Kiện 2.0
- **Hỗ trợ trở lại (`Comeback Boost`):** Người chơi nghỉ **7–13 ngày** nhận gói **`+150% TNSM` (`#1972`)**; nghỉ **`>= 14 ngày`** nhận **`+250% TNSM` (`#1973`)** kèm chuỗi nhiệm vụ D1–D7 (tân thủ `< 1.5B SM` được nhân **x3 EXP**, `1.5B–15B` nhân **x2 EXP**).
- **Hoạt động giải trí không cờ bạc:**
  - *Đố vui Cá nhân:* **19:30 Thứ 2/4/6** (10 câu × 20 giây).
  - *Đố vui Bang hội:* **20:00 Thứ 7** (tính top 5 thành viên/Bang).
  - *Câu cá nhóm Đảo Kame (Map `5`):* Dùng `#1974`, đứng gần đồng đội tăng tối đa `+50%` tốc độ.
  - *Săn Kho Báu Co-Op:* Dùng `#1976`, tổ đội `2–5` người.
- **Sự kiện 2.0 (`EventEngineV2`):** Lịch sự kiện lớn & mini-event xoay vòng hằng tuần tự động, bài hướng dẫn trên Web tự bật/ẩn đúng theo từng sự kiện.

---

## Phần 4 — ĐỢT 3: Sprint 8 & 9 (Sắp Mở Dần)

### 4.1 Chợ Đen Cuối Tuần (`Black Market`)
1. **Bước 1 — Giờ mở cửa:** Thứ **6 (`18:00`)** đến hết **Chủ Nhật (`23:59`)**.
2. **Bước 2 — Mua sắm giới hạn:** Mỗi đợt mở số lượng toàn server & giới hạn mỗi tài khoản: **vật phẩm `#1921` (`2B` vàng)**, **`#1922` (`10` Thỏi Vàng)**, **`#1923` (`500` Ngọc)**, **Đá `+10` (`#1960` — `200` Hồng Ngọc)**, **Mảnh SKH (`#1909` — `1.5B` vàng)**. Tất cả đồ mua tự gắn khóa giao dịch (`opt 30`) để giữ ổn định kinh tế.

### 4.2 Chuyển Sinh Vũ Trụ (`Ascension CS1–CS5`)
1. **Bước 1 — Điều kiện:** Đạt giới hạn sức mạnh tối đa (**`120 tỷ SM`**, `limitPower = 12`).
2. **Bước 2 — Chi phí theo bậc:** `CS1: 5B vàng` · `CS2: 12B vàng` · `CS3: 25B vàng` · `CS4: 45B vàng` · `CS5: 75B vàng` *(kèm Ngọc & Mảnh Hồn BT `#934`)*.
3. **Bước 3 — Giữ nguyên tài sản:** Chỉ reset sức mạnh về `1.5B` ở `CS1–CS4` (`CS5` giữ nguyên `120B`), **giữ 100% trang bị, kỹ năng, đệ tử, nhiệm vụ và Bang hội**.
4. **Bước 4 — Cây Thiên Phú & Danh hiệu:** Mở khóa **3 nhánh × 4 tầng (tối đa 20 điểm Thiên Phú)**, có hỗ trợ tẩy điểm (hồi 24 giờ); đạt **`CS5`** nhận **Danh hiệu `#28`**.

### 4.3 Đệ Tử Tiến Hóa 2.0 & Bông Tai Cấp 4 (`BT4`)
1. **Bước 1 — Tiến hóa 3 bậc:** Tốn **`40 / 100 / 200` Thỏi Vàng (`#457`)** + Ngọc + Mảnh Hồn BT (`#934`), cộng **`+8% / +16% / +25%`** chỉ số Đệ tử.
2. **Bước 2 — Mở ô trang bị mới:** Ngay từ Bậc 1 mở khóa **2 ô trang bị slot `7–8`** cho vật phẩm `#1924–#1929` (áp dụng cả Đệ tử cũ).
3. **Bước 3 — Gắn Kết & Skill 5:** Tích điểm Gắn Kết **Lv 1–10** (tối đa 500 EXP/ngày); thức tỉnh **Kỹ năng 5** Lv 1–5 (thất bại **không bao giờ** xóa hay đổi skill).
4. **Bước 4 — Bông Tai Cấp 4 (`#1930–#1932`):** Hợp thể `typeFusion = 11` (tách biệt hoàn toàn với Gogeta `10`), dùng `#1932` khóa dòng chỉ số khi quay.

### 4.4 Tân Thủ 7 Ngày & Hệ Thống Sư Đồ
- **Tân thủ 7 ngày:** Trong 14 ngày đầu tạo tài khoản nhận chuỗi quà `#1980–#1983` & **Danh hiệu `#35`** (giới hạn 3 tài khoản/IP/30 ngày).
- **Sư Đồ:** Cao thủ **`>= 15 tỷ SM`** nhận tối đa **3 Đệ tử (`< 1.5 tỷ SM`)**. Đứng cùng khu vực cách nhau `<= 500px` nhận **`+25% EXP`**, hoàn thành nhiệm vụ tuần & tốt nghiệp nhận **Danh hiệu `#36`** *(chặn tự nhận acc phụ cùng IP)*.

### 4.5 Chuỗi Nhiệm Vụ Chính `#36–#45` & Rèn Đồ Nhanh (`Crafting 2.0`)
- **Nhiệm vụ chính `#36–#45`:** Tiếp nối câu chuyện qua **Tháp Vô Tận → Lõi Hủy Diệt U6 (`193`) → Địa Ngục (`195`) → Lâu Đài Ma Vương (`196`) → Vực Băng (`197`) → Cung Điện Tối Thượng (`200`) → Tầng 100 & Set THD 5 món**. *(Hiện server giữ trần mặc định **`35`**, Admin sẽ mở dần tới **`45`** theo lộ trình.)*
- **Rèn Đồ Nhanh (`Crafting 2.0`):**
  - Pha Lê Hóa nhanh tối đa **`100 lần/lần bấm`** (dùng đúng 1 tỉ lệ thật, không lag server).
  - Bảo hiểm cứng đập cấp **`+7 / +8 / +9 / +10`** với mốc **`45 / 65 / 90 / 120`** lần trượt (`3% / 2% / 1.5% / 1%`).
  - Khóa dòng chỉ số Bông Tai Cấp 4 (chỉ trừ vật phẩm khóa `#1932` khi thành công).

### 4.6 Mốc Tích Nạp Minh Bạch (`VIP Milestones`) & Chiến Dịch GiftCode
- **VIP Milestones:** Nhận các mốc tích lũy minh bạch (`#1984–#1988`, **Danh hiệu `#37–#40`**, tiện ích QoL tự động nhặt đồ, mở rộng rương túi tới 120 ô; **cam kết 0 Thỏi Vàng P2W**).
- **Chiến dịch GiftCode:** Nhập code tự kiểm tra khung giờ, nhóm đối tượng (*Tất cả · Tân thủ · Trở lại · Sự kiện · Streamer · Đền bù*), chống nhập trùng và phát thưởng an toàn qua Hộp Thư Thưởng.

---

## Phần 5 — Lưu Ý Cập Nhật Client & Hỏi Đáp Nhanh

1. **Phiên bản dữ liệu mới:** **`vsData = 14`**, **`vsMap = 6`**, **`vsItem = 19`** — hãy **thoát hẳn game và mở lại** để Client tự tải sạch dữ liệu mới (nếu vẫn thấy tên/chỉ số cũ, xóa cache `NRitem` rồi đăng nhập lại).
2. **Bảo toàn vật phẩm hiện có:** Toàn bộ vật phẩm đang sống ở dải **`#1896–#1904`** (*Hộp VIP Day, Ngôi sao tinh tú, Ghost Rider, Capsule CT VIP, Hộp Thiên Sứ, Thỏi Vàng NRJ, Giáp tập luyện cấp 6*) được **giữ nguyên 100%**. Các vật phẩm mở rộng Sprint 5–6 được đặt ở dải **`#1990, #1991, #1993–#1997`** không gây trùng lặp.
3. **Tại sao tôi chưa thấy menu Hộ Chiếu / Tháp Vô Tận?** Vì hệ thống đang mở dần theo lộ trình (Đợt 1 → Đợt 2 → Đợt 3) để anh em kịp chuẩn bị Set Thần Hủy Diệt & Giáp cấp 6 trước khi bước vào đua Top mùa mới!

*Mọi góp ý hoặc báo lỗi vui lòng gửi tại mục **Diễn Đàn** — chúc anh em chơi game vui vẻ!*',
'admin',
1,
1,
0,
0
) ON DUPLICATE KEY UPDATE
`tieude` = VALUES(`tieude`),
`noidung` = VALUES(`noidung`),
`username` = VALUES(`username`),
`theloai` = VALUES(`theloai`),
`ghimbai` = VALUES(`ghimbai`),
`trangthai` = VALUES(`trangthai`);
