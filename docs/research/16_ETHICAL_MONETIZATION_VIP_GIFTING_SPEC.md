# ĐẶC TẢ KIẾN TRÚC KIẾM TIỀN ĐẠO ĐỨC, MỐC VIP PHI-P2W, GIFTCODE CHIẾN DỊCH & SỔ CÁI ĐỐI SOÁT

> **Mã tài liệu:** `16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md` · **Phiên bản:** `1.0 (Blueprint)` · **Ngày:** `25/12/2026`
> **Trạng thái:** `DESIGN COMPLETE` — Sẵn sàng cho `sql-drafter-2` đóng gói **`draft_sprint9`** (chưa chỉnh sửa code sản phẩm `src/`, `web/`, `sql/`).
> **Cờ tính năng (mặc định `false`):** `FEATURE_VIP_MILESTONES`, `FEATURE_GIFTCODE_CAMPAIGN` (tương thích **Zero-Rebuild 100%** với client Unity & J2ME hiện hữu).
> **Liên kết chuẩn:** [00_MASTER_FEATURE_ROADMAP_2026.md](00_MASTER_FEATURE_ROADMAP_2026.md) · [02_ECONOMY_REBIRTH_PET2_SPEC.md](02_ECONOMY_REBIRTH_PET2_SPEC.md) (`S2b`) · [04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) (`player_reward_inbox`) · [09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md](09_REMAINING_CORE_AND_WEB_SECURITY_AUDIT.md) (`SEC-04`, `SEC-13`) · [10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md](10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md) (`A8`) · [12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md](12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md).

---

## Mục Lục

1. [Kiểm Toán Thực Tế Luồng Nạp Tiền, VIP & GiftCode Hiện Có (`file:line`)](#1-kiểm-toán-thực-tế-luồng-nạp-tiền-vip--giftcode-hiện-có-fileline)
2. [Hệ Thống Mốc VIP & Cosmetic Pass Đạo Đức (`FEATURE_VIP_MILESTONES`)](#2-hệ-thống-mốc-vip--cosmetic-pass-đạo-đức-feature_vip_milestones)
3. [Promo GiftCode Campaign Engine (`FEATURE_GIFTCODE_CAMPAIGN`)](#3-promo-giftcode-campaign-engine-feature_giftcode_campaign)
4. [Chống Chargeback, Đóng Băng Hoàn Tiền & Sổ Cái Đối Soát (`wallet_ledger`)](#4-chống-chargeback-đóng-băng-hoàn-tiền--sổ-cái-đối-soát-wallet_ledger)
5. [Ma Trận Cấp Phát ID & DDL MySQL Idempotent (`draft_sprint9`)](#5-ma-trận-cấp-phát-id--ddl-mysql-idempotent-draft_sprint9)
6. [Lộ Trình Triển Khai, Kiểm Thử Nghiệm Thu & Rollback](#6-lộ-trình-triển-khai-kiểm-thử-nghiệm-thu--rollback)

---

## 1. Kiểm Toán Thực Tế Luồng Nạp Tiền, VIP & GiftCode Hiện Có (`file:line`)

Toàn bộ phát hiện dưới đây được đối chiếu trực tiếp từ mã nguồn và dump `sql/nro_dev_latest.sql` (chỉ đọc).

### 1.1 Tổng Hợp Lỗ Hổng Nghiêm Trọng & Rủi Ro Kinh Tế

| Mã | Mức độ | Vị trí chính xác (`file:line`) | Vấn đề thực tế | Liên kết chuẩn / Tác động |
|---|---|---|---|---|
| **MON-01** | **CRITICAL** | `src/database/PlayerDAO.java:1091-1109` (`subvnd`) & `:1111-1129` (`MuaThanhVien`) | Kiểm tra `player.getSession().vnd >= num` chỉ trên RAM (không có `AND vnd >= ?` ở SQL, không kiểm tra `executeUpdate() == 1`); **không chặn `num <= 0`** (`num` âm biến trừ tiền thành cộng tiền); `PreparedStatement ps = null` nằm ngoài `try-with-resources` gây leak; thiếu kiểm tra `player.getSession() == null`. | Khớp trực tiếp **`SEC-04`** & **`10_PHASE0` mục `A8`**. Race 2 request song song làm âm `account.vnd` / nhân đôi mua gói. |
| **MON-02** | **HIGH** | `src/npc_list/OngGohan.java:68-102` | Gán **`player.getSession().actived = true` ở dòng `:83` TRƯỚC khi gọi `PlayerDAO.MuaThanhVien(player, cost)` ở dòng `:87`**. Nếu DB lỗi hoặc không đủ tiền khi đua lệnh, RAM vẫn giữ `actived = true` trong suốt phiên. Ngoài ra không kiểm tra `player.getSession() == null` và không dùng `try-rollback`. | Lệch trạng thái RAM/DB, mở thành viên miễn phí tạm thời khi lỗi DB. |
| **MON-03** | **CRITICAL** | `src/npc_list/ToriBot.java:141-400` (`BuyVip`, `VIP1..VIP4`) | **P2W nặng & xả Thỏi vàng (`457`) phá vỡ `S2b`:**<br>- `VIP1 (50k)`: `200` TV (`457`), `VIP2 (100k)`: `500` TV, `VIP3 (150k)`: `700` TV, `VIP4 (200k)`: `1,000` TV → Tổng `1` vòng 4 gói (`500k VND`) = **`2,400` TV = `88.8B` Gold @37M** (hoặc **`1.2T` @500M** nếu chưa vá P0-4!), **không gắn `opt 30`**.<br>- Cho phép mua **trùng gói VIP tới 4 lần** (`:145, :162-164`): `4× VIP4` = **`4,000` TV = `148B` Gold** + 4 bộ trang bị vĩnh viễn (`+25% SD/HP/KI/opt 236`, Trứng Mabu `568`, `5` Capsule KH `1655`, `50` Đá bảo vệ `987`, `X3 TNSM` cộng dồn `120` ngày!). | Phá nát mô hình **`S2b`** (toàn server 100 người chơi Ngày 90 chỉ có `7,645` TV!). Chỉ 2 Whale mua lặp `VIP4` là nhấn chìm toàn bộ thanh khoản server. |
| **MON-04** | **CRITICAL** | `src/services/PlayerService.java:337-347` | Hardcode `LocalDate.of(year, Month.JULY, 5)` và điều kiện `if (currentDate.isAfter(...))` → **mọi ngày từ 06/07 đến 31/12**, mỗi lần đăng nhập ngày mới đều reset **`vip = 0, timevip = 0L, vipPurchaseCount = 0`**! | (1) Người chơi mua VIP nửa cuối năm bị mất VIP sau 1 ngày (gây khiếu nại/chargeback). (2) Whale có thể **mua lại `4× VIP4` mỗi ngày**! |
| **MON-05** | **CRITICAL** | `src/server/webadmin/WebAdminGameOps.java:1720-1828` | `approve_card` (`:1726-1767`) & `approve_bank` (`:1778-1819`): **không có transaction (`setAutoCommit(false)`), không có `FOR UPDATE`, không có `WHERE status = 0` / `WHERE is_credited = 0`** → 2 cú click đồng thời cộng tiền **2 lần**! Không đồng bộ RAM `onl.getSession().vnd` / `tongnap` (chỉ gửi chat `:1761`). `reject_card` / `reject_bank` không kiểm tra chưa duyệt → có thể gắn `REJECTED` lên đơn đã cộng tiền! | Đôi-chi cộng tiền, sai lệch báo cáo doanh thu, không có `wallet_ledger`. |
| **MON-06** | **MEDIUM** | `web/admin/api_ops.php:1488-1600` | Đã làm tốt hơn Java ở chỗ có `beginTransaction() + FOR UPDATE` (`:1500-1536`) và gọi `account_notify_topup` (`:1546`). **Nhưng:** (1) không ghi sổ cái `wallet_ledger` (không lưu `before/after` + `bonus_percent`), (2) `bonus_percent` cho phép tới `500%` không duyệt 2 cấp, (3) không kiểm tra trùng `(telco, serial, code)`, (4) chỉ duyệt `napthe`, **không có luồng duyệt `bank_transfers` hay đối soát `payments`**. | Thiếu kiểm toán tài chính, rủi ro cộng sai khuyến mãi. |
| **MON-07** | **HIGH** | `web/admin/api.php:1537-1551`, `web/admin/api_ops.php:1954-1980`, `src/server/webadmin/WebAdminApiHandler.java:981-1037` | Chỉnh sửa trực tiếp `account.vnd` / `account.tongnap` không có sổ cái bất biến (`wallet_ledger`), không có lý do chuẩn hóa (`reason_code`), không có `idempotency_key`. `WebAdminApiHandler.java:1015-1037` (`account_notify_topup`) cộng trực tiếp vào RAM mà không check `idempotency_key` (gửi retry = cộng RAM 2 lần!). Riêng `api.php:1548` ghi đè tuyệt đối `vnd = ?` mà không đồng bộ RAM online → có thể gây lệch nếu người chơi đang ở NPC. | Không thể đối soát hoặc truy vết thất thoát doanh thu khi có tranh chấp. |
| **MON-08** | **CRITICAL** | `src/database/beardev.java:1324-1326` | Nếu `session.vnd < 0` khi load nhân vật, server **tự động gán `actived = false; vnd = 0;`** (chỉ trong RAM, không ghi log, không lưu DB) → che giấu dấu vết âm tiền/chargeback hoặc race condition! | Mất bằng chứng kiểm toán gian lận. |
| **MON-09** | **HIGH** | `sql/nro_dev_latest.sql:722-734` (`napthe`) & `:896-914` (`payments`) & `:179-192` (`bank_transfers`) | - **2 bảng nạp thẻ trùng lặp (`napthe` vs `payments`)**; `payments` đang lưu **`card_pin` plaintext** (`:901`) và có `api_status_code='99'` nhưng `status_text='Thành công'` (`:920-921`, mojibake UTF-8).<br>- `napthe` **không có `UNIQUE KEY` trên `(telco, serial, code)` hay `request_id`** → spam cùng 1 thẻ nhiều đơn.<br>- `account.vnd` và `account.tongnap` kiểu `INT` (trần `2.14B VND`), `account.active` **`DEFAULT '1'`** (`:42`) trái ngược luồng mở thành viên ở `OngGohan`. | Rủi ro lộ mã thẻ, trùng đơn, hiểu sai trạng thái `active`. |
| **MON-10** | **HIGH** | `src/player_system/GiftCode.java:29-31` & `sql/nro_dev_latest.sql:393-400` (`giftcode`) | `timeCode()` viết **`return this.datecreate.getTime() > this.dateexpired.getTime();`** (sai hoàn toàn — phải so với `System.currentTimeMillis()`)! Lại thêm cột `giftcode.datecreate` có **`ON UPDATE CURRENT_TIMESTAMP`**! Hệ quả: code hết hạn **vẫn dùng được** ở lượt đầu tiên sau khi hết hạn; khi `UPDATE count_left` chạy, `datecreate` nhảy lên `NOW()`, mới kích hoạt chặn ở lượt sau. | Code sự kiện quá hạn vẫn phát thưởng; không có cửa sổ mở sớm (`start_at`). |
| **MON-11** | **CRITICAL** | `src/services/GiftCodeService.java:51-89` | Khớp **`SEC-13`**:<br>- `item 457` trong DB có **`type = 27`** (`sql/nro_dev_latest.sql`, `icon=4028`), nhưng dòng `:69-77` đặt kiểm tra `if (itemGift.template.type == 0..5)` → `if (id == 457)` là **dead code 100%**, Thỏi vàng rơi xuống `else` **mất `opt 30`**! (Và nếu bị sửa thành `type 0..5` thì nhánh `if` lại **quên gọi `addItemBag()`** → mất đồ!)<br>- Dùng `Math.min(..., 2_000_000_000L)` cho vàng (lệch `Inventory.LIMIT_GOLD = 200B`).<br>- Không gọi `Service.gI().sendMoney(player)` sau khi cộng vàng/ngọc/ruby.<br>- `cloneOptions()` dùng `itemGiftTemplate` tạo rồi bỏ đi (tạo rác RAM). | Mất `opt 30` hoặc mất vật phẩm, không cập nhật tiền trên UI client. |
| **MON-12** | **HIGH** | `src/managers/GiftCodeManager.java:24-54` & `src/player/GiftCode.java` & `src/database/beardev.java:1222-1226` | - `checkUseGiftCode` **trừ `countLeft` và thêm `code` vào `player.giftCode` TRƯỚC khi `GiftCodeService` check `timeCode()`** → nhập code hết hạn vẫn bị trừ lượt!<br>- `updateGiftCode` ghi đè `SET count_left = ?` (không nguyên tử `count_left = count_left - 1 WHERE count_left > 0`).<br>- `giftCode.code.equals(code)` phân biệt hoa/thường, không `.trim()`.<br>- Lưu lịch sử nhận theo **`player` (`player.giftcode` JSON)** chứ **không theo `account_id`**, không chặn clone/IP/min-power. | Race mất lượt, farm giftcode bằng nhiều nhân vật/clone cùng IP, mất tính idempotent. |
| **MON-13** | **HIGH** | `src/server/webadmin/WebAdminApiHandler.java:316-360` (`reloadGiftcodeRuntimeSafe`) | - Dòng `:338` **`if (itemId < 0) continue;`** → khi Admin hot-reload giftcode từ Web, **mọi phần thưởng `-1` (vàng), `-2` (ngọc), `-3` (ruby) bị xóa âm thầm**!<br>- Không xử lý `count_left == -1` (vô hạn → `999999999` như `Manager.java:942-944`).<br>- Gọi `listGiftCode.clear()` + `.add()` **không `synchronized`** → `ConcurrentModificationException` khi có người chơi đang nhập code! | Mất thưởng tiền tệ sau mỗi lần Admin bấm Lưu Giftcode trên Web. |
| **MON-14** | **LOW** | `src/daily_Giftcode/DailyGiftData.java` & `DailyGiftService.java:1-37` | Chỉ quản lý đúng **2 slot boolean (`0, 1`)** trong RAM, reset theo `PlayerService.dailyLogin()`, không ghi nhận ngày/chuỗi/DB audit. Chỉ phù hợp làm cờ điểm danh nội bộ trong ngày (theo spec `03_`/`05_`), không dùng được cho chiến dịch GiftCode. | Không mở rộng trực tiếp thành GiftCode Campaign được; tách hẳn sang bảng mới. |
| **MON-15** | **MEDIUM** | `web/tai-khoan.php:57-73` & `web/bang-xep-hang.php:79-80` | `tai-khoan.php` hiện mới hiển thị `vnd`, `tongnap`, `thoi_vang`, `vip` (chưa có trang lịch sử nạp/ledger minh bạch, chưa có ô nhập GiftCode web → inbox). Bảng xếp hạng Top Nạp (`bang-xep-hang.php`) hiển thị công khai số tiền `tongnap` chính xác (nên có tùy chọn ẩn danh/hiển thị theo bậc để giảm áp lực P2W và bảo vệ quyền riêng tư). | Trải nghiệm minh bạch & quyền riêng tư người chơi. |

### 1.2 Ghi Chú Tương Thích `SEC-04` (`PlayerDAO.java`)

Trong giai đoạn **Phase 0 (`10_PHASE0_CRITICAL_HOTFIX_PLAYBOOK.md` mục `A8`)**, `subvnd()` và `MuaThanhVien()` được vá atomic SQL guard (`num > 0`, `AND vnd >= ?`, `try-with-resources`). Khi **Sprint 9** mở `wallet_ledger`, cả hai hàm này được nâng cấp thêm 1 lớp mỏng (không phá chữ ký hàm hiện có) để ghi bản ghi `DEBIT` bất biến trong **cùng một DB transaction**:

```java
// Sprint 9 wrapper tren nen Phase 0 SEC-04 (A8):
// 1. Validate: num > 0, player != null, player.getSession() != null
// 2. con.setAutoCommit(false)
// 3. SELECT vnd, tongnap FROM account WHERE id = ? FOR UPDATE
// 4. CHECK vnd >= num (va voi MuaThanhVien: active = 0)
// 5. UPDATE account SET vnd = vnd - ? [, active = 1] WHERE id = ? AND vnd >= ?
// 6. INSERT INTO wallet_ledger (..., idempotency_key, direction='DEBIT', vnd_before, vnd_delta=-num, vnd_after, ...)
// 7. con.commit() -> CHI SAU KHI COMMIT THANH CONG moi cap nhat RAM session.vnd & session.actived!
```

---

## 2. Hệ Thống Mốc VIP & Cosmetic Pass Đạo Đức (`FEATURE_VIP_MILESTONES`)

### 2.1 Triết Lý Thiết Kế Phi-P2W (Ethical Monetization Principles)

1. **Tôn trọng F2P & không bán sức mạnh trực tiếp:**
   - **KHÔNG** bán chỉ số chiến đấu vĩnh viễn vượt trần F2P (`+25% SD/HP/KI`, `+15% opt 236`, Trang bị ĐTS/THD, Trứng Mabu độc quyền).
   - **KHÔNG** xả Thỏi vàng (`457`) không kiểm soát như `ToriBot.VIP1..VIP4` cũ.
   - **Tập trung vào 4 nhóm giá trị bền vững:** (a) **Ngoại trang / Hào quang / Danh hiệu** (`data_badges`, khung hiển thị), (b) **Tiện ích / QoL** (mở rộng ô hành trang tối đa chạm `Inventory.MAX_ITEMS_BAG = 120`, tự động nhặt vật phẩm rơi trong phạm vi hợp lệ, dịch chuyển tiện lợi), (c) **Tài nguyên tiêu hao nhẹ khóa `opt 30`** (`Đá bảo vệ`, `Ngọc`, `Vé vòng quay`, `Vé đổi nội tại`, `Xu Codex`), và (d) **Tôn vinh cộng đồng** (hiển thị khung danh hiệu trên Web/Game).
2. **Bảo vệ kinh tế `S2b` (`02_ECONOMY_REBIRTH_PET2_SPEC.md`):**
   - Trong `S2b`, tổng thanh khoản 100 người chơi Ngày 90 là **`0.805T` (`522.4B` Gold / `7,645` TV / `267,100` Gem)**.
   - Vì vậy mọi mốc nạp tích lũy (`100K → 5M VND`) **phát `0` Thỏi vàng (`457`) giao dịch được** (chỉ cho phép tối đa **`0`–`5` TV khóa `opt 30` ở mốc cao? → Khuyến nghị chuẩn: `0` TV `457` ở MỌI mốc**, thay bằng **Ngọc + `Đá bảo vệ (987)` + `Rương Hào Quang VIP` + `Thẻ Mở Rộng Túi` + `Thẻ Tự Động Nhặt` + `Danh hiệu Cosmetic`**!).
   - **100% vật phẩm từ mốc VIP bắt buộc gắn `opt 30` (`Không thể giao dịch`)**, ngăn chuyển nhượng tạo chợ đen RMT và ngăn lạm phát chéo.
3. **Kênh phát thưởng duy nhất — `player_reward_inbox`:**
   - Người chơi đủ `account.tongnap >= threshold_vnd` bấm nhận trên Web hoặc NPC `Tori-Bot` → server chạy atomic claim vào `vip_milestone_claims` (`UNIQUE(account_id, milestone_id)`) + chèn **`player_reward_inbox`** với `source = 'VIP_MILESTONE'`, `ref_key = 'VIPM:{account_id}:T{tier}'`.
   - Khắc phục hoàn toàn lỗi mất đồ khi đầy hành trang (`InventoryService.getCountEmptyBag`) hoặc ngắt kết nối giữa chừng.
4. **Quy tắc chuyển tiếp (Sunset `ToriBot.VIP1..VIP4` cũ):**
   - Khi `FEATURE_VIP_MILESTONES = true`:
     - Khóa mua lặp `ToriBot.VIP1..VIP4` (gỡ hoàn toàn `player.vipPurchaseCount` & **xóa logic reset `Month.JULY, 5` tại `PlayerService.java:337-347`**).
     - **Grandfathering:** Người chơi cũ đã có `account.tongnap > 0` được **tự động đủ điều kiện** nhận các mốc `<= tongnap` (nếu từng nhận gói cũ trước cutover, gắn cờ ghi chú minh bạch trên Web/NPC — không thu hồi đồ đã mua trước đó trừ trường hợp gian lận).

### 2.2 Bảng Mốc Nạp Tích Lũy (`100K → 200K → 500K → 1M → 2M → 5M VND` — Chuẩn `S2b`)

> **Lưu ý:** Mỗi mốc chỉ nhận **1 lần duy nhất cho mỗi `account_id`** (không reset hàng tháng để không ép nạp lại). Tính theo **`tongnap` thực tế sau đối soát** (không tính tiền bonus khuyến mãi hay `vnd` do Admin tặng sự kiện).

| Mốc (`tier`) | Ngưỡng `tongnap` | Tên mốc | Tiện ích QoL / Ngoại trang (0 phá cân bằng) | Vật phẩm tiêu hao chuẩn `S2b` (`opt 30` 100%) | TV `457` | Tổng `Ngọc` |
|---:|---:|---|---|---|---:|---:|
| **1** | **`100,000đ`** | Khởi Hành Hào Quang | **Danh hiệu `#37` Nhà Tài Trợ Đồng** (`idEffect=201`, cosmetic 0 stat combat) · `1×` **Rương Hào Quang VIP I (`1984`)** · `1×` **Thẻ Mở Rộng Túi +10 ô (`1987`)** | `100` Ngọc · `5×` `Đá bảo vệ (987)` · `1×` `Bùa Trí Tuệ (213, 24h)` · `1×` `Vé Vòng Quay (1906)` | **`0`** | `100` |
| **2** | **`200,000đ`** | Tiếp Sức Hành Trang | `1×` **Thẻ Tự Động Nhặt 30 ngày (`1988`)** *(tự nhặt vàng/vật phẩm rơi hợp lệ trong zone của mình, 0 tăng tỉ lệ drop)* · `1×` **Thẻ Mở Rộng Túi +10 ô (`1987`)** | `200` Ngọc · `10×` `Đá bảo vệ (987)` · `2×` `Vé Vào Tháp Vô Tận (1912)` · `1×` `Vé Đổi Nội Tại (1913)` | **`0`** | `200` |
| **3** | **`500,000đ`** | Dấu Ấn Ngân Hà | **Danh hiệu `#38` Nhà Tài Trợ Bạc** (`idEffect=202`, cosmetic) · `1×` **Rương Hào Quang VIP II (`1985`)** *(cải trang/thú cưỡi skin vĩnh viễn, max chỉ số chỉ ngang đồ miễn phí F2P — hoặc thuần đẹp + `opt 117`)* · `1×` **Thẻ Mở Rộng Túi +10 ô (`1987`)** | `350` Ngọc · `15×` `Đá bảo vệ (987)` · `20×` `Xu Codex (1977)` · `2×` `Vé Vòng Quay (1906)` | **`0`** | `350` |
| **4** | **`1,000,000đ`** | Tri Ân Chiến Binh | **Danh hiệu `#39` Nhà Tài Trợ Vàng** (`idEffect=204`, cosmetic) · `2×` **Thẻ Tự Động Nhặt 30 ngày (`1988`)** · Mở khóa **3 preset trang bị lưu nhanh (QoL)** *(hoặc 1 ô tủ đồ hiển thị Web)* | `500` Ngọc · `25×` `Đá bảo vệ (987)` · `2×` `Mảnh Set Hủy Diệt (1909)` *(khóa `opt 30`)* · `3×` `Vé Vòng Quay (1906)` | **`0`** | `500` |
| **5** | **`2,000,000đ`** | Vệ Thần Vũ Trụ | `1×` **Rương Hào Quang VIP III (`1986`)** *(skin pet/phi thuyền giới hạn cosmetic, 0 vượt trần chỉ số F2P)* · `2×` **Thẻ Mở Rộng Túi +10 ô (`1987`)** *(cộng dồn chạm trần `120` ô)* | `800` Ngọc · `35×` `Đá bảo vệ (987)` · `3×` `Mảnh Set Hủy Diệt (1909)` · `30×` `Xu Codex (1977)` · `2×` `Vé Đổi Nội Tại (1913)` | **`0`** | `800` |
| **6** | **`5,000,000đ`** | Hào Quang Vĩnh Cửu | **Danh hiệu `#40` Hào Quang Vũ Trụ** (`idEffect=205`, cosmetic huyền thoại) · **Tượng / Khung Vinh Danh trên Web (`tai-khoan` / Hall of Fame)** · `3×` **Thẻ Tự Động Nhặt 30 ngày (`1988`)** · Quyền **đổi tên màu hiển thị danh hiệu (không ảnh hưởng combat)** | `1,500` Ngọc · `50×` `Đá bảo vệ (987)` · `5×` `Mảnh Set Hủy Diệt (1909)` · `5×` `Vé Vòng Quay (1906)` · `50×` `Xu Codex (1977)` | **`0`** | `1,500` |

**Tổng cộng nếu nhận đủ 6 mốc (`5,000,000đ` trọn đời):**
- **`0` Thỏi vàng (`457`)** · **`0` vàng thô bơm vào kinh tế** · **`3,450` Ngọc khóa/tiêu dùng nội bộ** (~`1.3%` tổng cung Ngọc `D90` của `S2b = 267,100` Gem cho 1 Whale — an toàn tuyệt đối!) · **`10` Mảnh Set Hủy Diệt (`1909`, khóa `opt 30`)** (chỉ rút ngắn `< 0.4` món theo tỉ lệ đổi mảnh `25:1`, không cho đồ sẵn).
- **`+50` ô hành trang** (kiểm tra cứng `Math.min(currentSlots + 10, Inventory.MAX_ITEMS_BAG)` với `MAX_ITEMS_BAG = 120` tại `src/player/Inventory.java:21`).
- **`6` tháng Thẻ Tự Động Nhặt (`1988`)** — pure QoL, chỉ hoạt động trong cùng map/zone khi nhân vật đang online & **không vượt qua Anti-Cheat/captcha auto-farm** (`08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md`).

> **Khuyến nghị sản phẩm phụ (Cosmetic Shop / Battle Pass):**
> Ngoài mốc tích lũy trọn đời ở trên, doanh thu định kỳ lành mạnh tiếp tục vận hành qua **Battle Pass Mùa (`item 1835` — đã thiết kế ở `04_`)** và **cửa hàng `vnd` bán vật phẩm Cosmetic/QoL có giá niêm yết rõ ràng** (Thẻ đổi tên, Thẻ mở túi `+10` ô, Thẻ tự động nhặt `30` ngày, Hộp skin ngoại trang theo mùa) — tất cả đều thanh toán qua **`wallet_ledger`** và **0 bán power-creep**.

### 2.3 Ràng Buộc Bảo Mật & Client Compatibility (`Zero-Rebuild`)

- **Danh hiệu `data_badges` `#37–#40`:** `idEffect = 201, 202, 204, 205` đã xác minh có đủ bộ `data/effdata/DataEffect_*` + `New/data/effect/x1/ImgEffect_*.png` + `New/data/effect/x4/ImgEffect_*.png`. Cột `NAME` giới hạn `utf8mb3` (không emoji 4-byte). `Options` đặt `[]` (hoặc thuần cosmetic `[{"id":30,"param":0}]`) để đảm bảo **0 power-creep**.
- **Chân dung `Thẻ Mở Rộng Túi (1987)`:** Khi `itemsBag.size() >= Inventory.MAX_ITEMS_BAG (120)`, server chặn tiêu thụ thẻ và hoàn trả / giữ nguyên trong inbox để tránh mất tiền oan.
- **Tự động nhặt (`1988`):** Triển khai server-side bằng trường `long autoPickupUntilMs` (lưu trong `vip_benefit_state` hoặc cột mở rộng riêng; **không** sửa packet định nghĩa cũ → **0 rebuild client**). Khi `now < autoPickupUntilMs`, chỉ tự nhặt item có `playerId == player.id` hoặc `playerId == -1` trong bán kính `<= 150px` và **bị tạm tắt khi `player.isSuspiciousBot()` hoặc đang hiện captcha**.

---

## 3. Promo GiftCode Campaign Engine (`FEATURE_GIFTCODE_CAMPAIGN`)

### 3.1 Kiến Trúc Tách Lớp (Tương Thích Ngược Bảng `giftcode` Cũ)

Giữ bảng `giftcode` legacy trong giai đoạn chuyển tiếp (chỉ đọc/vô hiệu hóa dần sau khi vá `MON-10..MON-13`), đồng thời triển khai 2 bảng chuẩn mới:
- **`giftcode_campaigns`**: lưu định nghĩa chiến dịch, phân nhóm đối tượng, khung thời gian, trần phát thưởng, audit `S2b`.
- **`giftcode_redemptions`**: sổ đổi mã nguyên tử, khóa `UNIQUE(campaign_id, account_id, seq_no)` chống double-claim ở tầng DB.

### 3.2 Các Nhóm Đối Tượng (`cohort_type`) & Quy Tắc Hợp Lệ

| `cohort_type` | Mục đích | Điều kiện đủ chuẩn (Server kiểm tra trước khi trừ lượt) | Gợi ý giới hạn mặc định |
|---|---|---|---|
| **`ALL`** | Mã chung toàn server (bảo trì, livestream lớn, lễ Tết) | `account.ban = 0`, đạt `min_power` (mặc định `>= 1,000,000 SM` chống clone cấp 1) | `max_per_account = 1`, `max_per_ip = 3` / chiến dịch |
| **`NEWBIE`** | Thu hút tân thủ qua kênh Facebook/TikTok/Zalo | `account.create_time >= campaign.start_at - 7 ngày`, `player.power <= 1,500,000,000` (1.5B SM) | `max_per_account = 1`, `max_per_ip = 2`, bắt buộc `opt 30` |
| **`COMEBACK`** | Kéo người chơi cũ quay lại (`Churn Recovery`) | `DATEDIFF(NOW(), account.last_time_logout) >= 14` (tính theo snapshot lần đăng nhập gần nhất) và `account.create_time <= NOW() - 30 ngày` | `max_per_account = 1`, `max_per_ip = 2`, phát vé `FEATURE_COMEBACK_BOOST` |
| **`EVENT`** | Mã gắn theo mùa sự kiện (`LUNNAR_NEW_YEAR`, `SUMMER_EVENT`...) | Nằm trong `start_at..end_at`, có thể yêu cầu `require_active = 1` nếu quà giá trị cao | `max_per_account = 1`, `max_per_ip = 3`, kiểm duyệt trần `S2b` |
| **`STREAMER`** | Mã KOL / Streamer riêng (đo lường hiệu quả chuyển đổi) | `cohort_type = 'STREAMER'`, gắn `partner_tag` (vd `KOL_MINH_NRO`) + giới hạn `max_total_uses` (vd `500` lượt), **bắt buộc `min_account_age_days >= 0` & IP cap chặt** | `max_per_account = 1`, `max_per_ip = 2`; hỗ trợ thống kê D1/D7 retention theo `partner_tag` |
| **`COMPENSATION`** | Đền bù sự cố kỹ thuật cụ thể | Có thể gắn `target_account_ids_json` (allowlist) hoặc `account.create_time <= incident_at` (chỉ đền bù người chơi đã tồn tại trước sự cố!) | `max_per_account = 1`, không chặn IP quá chặt nếu lỗi toàn cụm |

**Chuẩn hóa mã nhập:** Mọi đầu vào đều chạy `UPPER(TRIM(code))`, regex `^[A-Z0-9_-]{4,32}$` (ngăn SQLi/khoảng trắng ẩn/Unicode homoglyph).

### 3.3 Luồng Đổi Mã Nguyên Tử (`INSERT IGNORE` + `UNIQUE` + `player_reward_inbox`)

Thứ tự bắt buộc trong **1 DB transaction duy nhất** (áp dụng chung cho cả endpoint Web và NPC/lệnh trong Game):

```sql
-- 0. Chuan hoa code = UPPER(TRIM(:input_code)), ip_hash = SHA2(CONCAT(:salt, :real_ip), 256)
START TRANSACTION;

-- 1. Khoa dong chien dich va kiem tra khung thoi gian + trang thai + tong luot
SELECT id, status, cohort_type, start_at, end_at, max_total_uses, used_count,
       max_per_account, max_per_ip, min_power, min_account_age_days, require_active,
       target_account_ids_json, rewards_json
FROM giftcode_campaigns
WHERE campaign_code = :code
LIMIT 1
FOR UPDATE;
-- Server check: status == 'ACTIVE', NOW() BETWEEN start_at AND end_at,
-- used_count < max_total_uses (hoac max_total_uses == 0 neu khong gioi han),
-- account du dieu kien cohort / min_power / min_account_age_days / require_active / ban == 0.

-- 2. Kiem tra gioi han theo IP (da xu ly tin cay proxy theo SEC-07!)
SELECT COUNT(*) FROM giftcode_redemptions
WHERE campaign_id = :cid AND ip_hash = :ip_hash AND status IN ('PENDING_INBOX','DELIVERED');
-- Neu count >= max_per_ip -> ROLLBACK + ghi security_audit_logs (category='GIFTCODE_IP_CAP', severity='WARN')

-- 3. Chong double-claim nguyen tu bang UNIQUE KEY uq_gcr_acc_seq (campaign_id, account_id, seq_no)
-- (voi max_per_account = 1 thi seq_no = 1; neu >1 thi dem slot tiep theo trong lock)
INSERT IGNORE INTO giftcode_redemptions
  (campaign_id, account_id, player_id, seq_no, ip_hash, channel, inbox_ref_key, status)
VALUES
  (:cid, :acc_id, :player_id, :seq_no, :ip_hash, :channel, :ref_key, 'PENDING_INBOX');
-- Neu ROW_COUNT() != 1 -> ROLLBACK ("Ban da su dung ma nay roi!")

-- 4. Tang bo dem tong co dieu kien (chong vuot max_total_uses)
UPDATE giftcode_campaigns
SET used_count = used_count + 1
WHERE id = :cid AND (max_total_uses = 0 OR used_count < max_total_uses);
-- Neu ROW_COUNT() != 1 -> ROLLBACK ("GiftCode da het luot su dung!")

-- 5. Day tung phan thuong vao player_reward_inbox (100% opt 30 neu la item giao dich duoc!)
INSERT IGNORE INTO player_reward_inbox
  (account_id, player_id, source, ref_key, title, item_id, qty, options_json,
   reward_gold, reward_gem, reward_ruby, reward_spin, status, expires_at)
VALUES (...); -- ref_key = CONCAT('GC:', :cid, ':', :acc_id, ':', :seq_no, ':', :part_idx)

COMMIT;
```

**Đảm bảo an toàn `S2b` (`GiftCodeRewardValidator` chạy lúc Admin tạo/sửa):**
- Chặn cứng **`item_id = 457` (Thỏi vàng)** nếu không kèm `[[30, 0]]` hoặc vượt quá trần `2` viên/code (`event`/`compensation` chỉ Admin cấp cao + lý do audit).
- Tự động chèn **`[30, 0]`** cho toàn bộ vật phẩm có thể giao dịch/stack nếu Admin quên.
- Chặn trần tài nguyên 1 mã: `reward_gold <= 10_000_000` (mặc định), `reward_gem <= 500`, `reward_ruby <= 500` (vượt trần cần xác nhận `s2b_override_reason` + log `WARN`).
- **Tự động khắc phục `MON-10..MON-13`:** Xác thực hạn dùng bằng `System.currentTimeMillis() > end_at`, giữ nguyên `-1/-2/-3` khi hot-reload, dùng `CopyOnWriteArrayList` hoặc `synchronized` khi reload RAM.

### 3.4 Thiết Kế Giao Diện Web Admin & Dashboard Chống Lạm Dụng

Tích hợp vào tab mới **"GiftCode Chiến Dịch"** trên `web/admin/index.php` (backend mở rộng trong `web/admin/api_ops.php`, bắt buộc `_guard.php`, CSRF token, RBAC `admin >= 2`, ghi `admin_audit_log`):

1. **Form Tạo / Sửa Chiến Dịch:**
   - Mã chiến dịch (tự viết hoa, nút sinh mã ngẫu nhiên theo tiền tố `TANTHU-`, `LIVE-`, `TET-`).
   - Bộ chọn `cohort_type` + hiển thị động ô điều kiện (`min_power`, `min_account_age_days`, `require_active`, `partner_tag`, allowlist `target_account_ids`).
   - Bộ chọn `start_at` / `end_at`, `max_total_uses`, `max_per_account`, `max_per_ip`.
   - Trình chọn vật phẩm có **preview icon + tên item thực từ `item_template`** + cảnh báo trực tiếp **`S2b` Guard** (đánh dấu đỏ nếu chứa `457` không `opt 30` hoặc vượt trần Gem/Vàng).
   - Nút **`DRAFT` → `ACTIVE` → `PAUSED`** (tắt nóng tức thì không cần restart server).
2. **Dashboard Chống Lạm Dụng (Abuse & ROI View):**
   - Thẻ KPI: Tổng lượt đổi hôm nay · Tỉ lệ bị chặn (`IP_CAP` / `DUPLICATE` / `COHORT_FAIL`) · Tổng Ngọc/Item đã phát so với ngân sách `S2b`.
   - Bảng **Top IP đáng ngờ** (`COUNT(DISTINCT account_id) >= 3` đổi cùng 1 chiến dịch trong 24h, kèm nút **"Khóa chiến dịch" / "Chặn IP"**).
   - Bảng **Hiệu quả KOL / Streamer** (lọc theo `partner_tag`: tổng lượt đổi, số tài khoản mới thực sự, số tài khoản quay lại `D1`/`D7`, tỉ lệ tài khoản nghi clone).
   - **Tích hợp `web/tai-khoan.php`:** Bổ sung khung **"Nhập GiftCode"** trên hồ sơ tài khoản (rate-limit `SEC-05` + CSRF + nhận thẳng qua `player_reward_inbox`).

---

## 4. Chống Chargeback, Đóng Băng Hoàn Tiền & Sổ Cái Đối Soát (`wallet_ledger`)

### 4.1 Sổ Cái Bất Biến `wallet_ledger` (Append-Only Financial Truth)

Mọi biến động `account.vnd` hoặc `account.tongnap` từ **TẤT CẢ** nguồn (thẻ cào, chuyển khoản/QR ngân hàng, mua trong game `subvnd`, `MuaThanhVien`, Admin cộng/trừ thủ công, thưởng sự kiện, hoàn tiền/chargeback) **đều PHẢI đi qua `wallet_ledger` trong cùng 1 transaction**:

- **Cấu trúc kép `BEFORE`/`AFTER`:** Ghi đủ `vnd_before`, `vnd_delta`, `vnd_after`, `tongnap_before`, `tongnap_delta`, `tongnap_after`.
- **Khóa Idempotency toàn cục:** `UNIQUE KEY uq_wl_idem (idempotency_key)` — VD:
  - `BANK:{provider}:{transaction_id}`
  - `CARD:{provider}:{request_id}`
  - `PURCHASE:{player_id}:{nonce}:{unix_ms}`
  - `ADMIN:{admin_id}:{ticket_or_uuid}`
  - `CLAWBACK:{case_id}`
- **Tách bạch `tongnap` vs `bonus_vnd`:** Khuyến mãi nạp (VD `+10%`) ghi vào `vnd_delta` (`credit = amount + bonus`) nhưng **`tongnap_delta = amount` gốc** (chống lạm dụng khuyến mãi để cày mốc VIP ảo!).
- **Quyền DB tối thiểu (Production Hardening):** User MySQL của app Web/Game chỉ được cấp **`SELECT, INSERT`** trên `wallet_ledger` (tuyệt đối **không cấp `UPDATE`/`DELETE`** → sửa sai chỉ được phép ghi dòng bù trừ `ADJUST_CREDIT` / `ADJUST_DEBIT` mới!).

### 4.2 Xác Minh Webhook HMAC-SHA256 & Hợp Nhất Bảng Nạp Thẻ

1. **Quy trình nhận Webhook (`/web/api/payment_webhook.php` — bổ sung mới ở Sprint 9):**
   - Đọc **raw request body** (`php://input`) — không tái mã hóa JSON trước khi ký.
   - Kiểm tra timestamp header (`X-Webhook-Timestamp`): từ chối nếu lệch `> 300s` (chống replay).
   - Xác minh chữ ký: `hash_equals(hash_hmac('sha256', $timestamp . '.' . $rawBody, $secret), $signature)`. `$secret` lấy từ `config.secret.php` / biến môi trường (tuyệt đối không hardcode — tuân thủ `SEC-14`).
   - Ghi ngay vào **`payment_webhook_events`** (`UNIQUE(provider, event_id)`): nếu trùng `event_id` → trả HTTP `200 OK` idempotent ngay, **không cộng tiền lần 2**.
   - Nếu chữ ký sai → ghi `signature_valid = 0`, trả HTTP `401`, log `security_audit_logs (category='WEBHOOK_BAD_SIG', severity='CRITICAL')`.
2. **Hợp nhất `napthe` / `payments` (chấm dứt `MON-09`):**
   - Ngừng lưu **`card_pin`** plaintext ở bảng `payments` (thay bằng `card_pin_hash = SHA256(pepper + pin)` hoặc chỉ lưu 4 ký tự cuối `****1234`).
   - Bổ sung `UNIQUE KEY` chống trùng đơn trên `napthe` (kiểm tra trùng dữ liệu cũ trước khi tạo index trong migration!).
   - Đặt trạng thái `bonus_percent` trần cứng **`0..50%`** cho Admin thường; `> 50%` bắt buộc quyền Super Admin + xác nhận 2 bước.

### 4.3 Quy Trình Đóng Băng Hoàn Tiền & Chargeback (`chargeback_cases`)

Khi cổng thanh toán / ngân hàng báo **khiếu nại, giao dịch nghi vấn, hoặc hoàn tiền (`REFUND` / `CHARGEBACK`)**:

```mermaid
flowchart LR
  A["Webhook REFUND / Admin báo tranh chấp"] --> B["Tạo chargeback_cases (OPEN)"]
  B --> C["Đóng băng giao dịch & khóa GD/ký gửi tài khoản (FROZEN)"]
  C --> D{"Xác minh với ngân hàng / cổng"}
  D -->|Hợp lệ / Hủy khiếu nại| E["RESOLVED_RESTORE: Mở khóa & ghi audit"]
  D -->|Gian lận / Hoàn tiền thật| F["RESOLVED_REVOKE: Ghi wallet_ledger CLAWBACK"]
  F --> G{"vnd_after < 0?"}
  G -->|Không (>= 0)| H["Hoàn tất thu hồi + thu hồi mốc VIP nếu tongnap tụt"]
  G -->|Có (< 0 / đã tiêu)| I["Tự động ban tạm (account.ban=1) + giữ nguyên số âm trong DB!"]
```

**Nguyên tắc vàng (sửa triệt để `MON-08`):**
- **Gỡ bỏ đoạn reset âm tiền âm thầm ở `beardev.java:1324-1326`!** Khi `account.vnd < 0` do clawback, giữ nguyên giá trị âm trong `wallet_ledger` và `account.vnd` (để truy thu nếu người chơi muốn mở lại tài khoản), đồng thời **chặn đăng nhập/giao dịch/ký gửi** rõ ràng kèm mã hồ sơ `case_code`.
- **Chặn bán lại đồ đã mua bằng tiền bẩn:** Trong trạng thái `FROZEN`, khóa ngay `Trade`, `ConsignShop`, `Shop` tiêu `vnd`/`ngọc`, và hủy mọi phần thưởng `PENDING` trong `player_reward_inbox` bắt nguồn từ mốc VIP tương ứng.
- **Tự động thu hồi mốc VIP (`vip_milestone_claims`):** Nếu `tongnap` sau clawback tụt xuống dưới ngưỡng mốc đã nhận và chưa claim (`PENDING`), chuyển `player_reward_inbox.status = 'EXPIRED'`; nếu đã nhận đồ, ghi cờ `clawback_status = 'ITEMS_CONSUMED'` để Admin xử lý thủ công theo chính sách.

### 4.4 Đối Soát Tự Động Hàng Ngày (`cron_reconcile_wallet`)

Chạy 1 lần/ngày lúc `03:00` (hoặc trước bảo trì), xuất báo cáo vào `admin_audit_log` và cảnh báo Telegram/Discord nếu có sai lệch **`!= 0đ`**:
1. **Kiểm tra cân bằng sổ cái (per-account):**
   `account.vnd == SUM(wallet_ledger.vnd_delta)` (sau ngày cutover baseline `OPENING_BALANCE`).
2. **Kiểm tra `tongnap`:**
   `account.tongnap == SUM(wallet_ledger.tongnap_delta)`.
3. **Kiểm tra chéo đơn nạp đã duyệt:**
   Mọi `napthe` có `status = 1` và mọi `bank_transfers` có `is_credited = 1` đều có **đúng 1 dòng** tương ứng trong `wallet_ledger` (không thiếu, không thừa).
4. **Kiểm tra âm tiền bất thường:**
   Liệt kê mọi `account.vnd < 0` không gắn với hồ sơ `chargeback_cases` đang mở → cảnh báo **`CRITICAL`**.

---

## 5. Ma Trận Cấp Phát ID & DDL MySQL Idempotent (`draft_sprint9`)

### 5.1 Ma Trận Chống Xung Đột (Đã Kiểm Chứng Toàn Repo `00_..15_` + `sql_drafts/`)

| Tài nguyên | Đã chiếm (Cấm đụng) | Cấp phát riêng cho `draft_sprint9` (`16_`) | Trạng thái xác minh |
|---|---|---|---|
| **Bảng mới (7 bảng)** | 43 bảng gốc + 36 bảng S6–S8 + `newbie_7day_*` / `mentor_*` (`12_`) | `wallet_ledger`, `payment_webhook_events`, `chargeback_cases`, `vip_milestone_config`, `vip_milestone_claims`, `giftcode_campaigns`, `giftcode_redemptions` | **0 trùng** toàn bộ `docs/research/` & `sql/` |
| **`item_template`** | `1835, 1896–1983` (`1980–1983` thuộc `12_`) | **`1984–1989`** (6 slot rỗng `type=75, name='', icon=0` trong dump gốc) | **0 trùng** |
| **`icon_id` (`x1+x4`)** | `14449–14460`, `15623–15659` | **`14461–14466`** (map 1:1 cho `1984–1989`) | **6/6** tồn tại đủ `New/data/icon/x1` & `x4`, **0 trùng** |
| **`data_badges`** | `1–9, 10–36` (`35–36` thuộc `12_`) | **`37–40`** (`Nhà Tài Trợ Đồng/Bạc/Vàng`, `Hào Quang Vũ Trụ`) | **0 trùng**, `NAME` thuần `utf8mb3` (0 emoji 4-byte) |
| **`data_badges.idEffect`** | `218–256` (gồm live + S6–S8 + `12_` `250–251`) | **`201, 202, 204, 205`** | **4/4** đủ `data/effdata/DataEffect_*` + `New/data/effect/x1` + `x4`, **0 trùng** |
| **`posts`** | `#5–#125` (live), `#126–#129` (drafts), `#130–#140` (`07_`) | **`#141`** *(đặt sẵn `trangthai = 1` — ẨN / DRAFT theo `events_live.php:687-692`!)* | **0 trùng** |
| **`web_event_state` flags** | Các cờ hiện có + S6–S8 + `12_` | **`FEATURE_VIP_MILESTONES`: `false`**, **`FEATURE_GIFTCODE_CAMPAIGN`: `false`** | **0 trùng**, mặc định tắt an toàn |
| **`player_reward_inbox.source`** | `'BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','TOWER','EVENT','ADMIN'` (+ `'NEWBIE_7DAY','MENTOR'` của `12_`) | Bổ sung **`'VIP_MILESTONE','GIFTCODE'`** bằng `ALTER TABLE` có điều kiện sau khi import `draft_sprint6` | **0 mất dữ liệu cũ** |

### 5.2 Complete Idempotent MySQL DDL (Dành cho `sql-drafter-2` đóng gói `draft_sprint9`)

> **Tương thích:** `MySQL 8.0+` / `MariaDB 10.3+` · `UTF-8 (no BOM)` · `SET NAMES utf8mb4;` · **Idempotent** (`CREATE TABLE IF NOT EXISTS`, `INSERT ... ON DUPLICATE KEY UPDATE`, `JSON_MERGE_PATCH`). Không chứa `DROP` / `TRUNCATE`.

```sql
-- ============================================================================
-- DRAFT SPRINT 9: Ethical Monetization, VIP Milestones, GiftCode Campaigns
--                 & Immutable Wallet Reconciliation Ledger
-- Nguon spec: docs/research/16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md
-- Trang thai: DRAFT ONLY (mac dinh FEATURE_* = false, posts #141 trangthai = 1)
-- ============================================================================
SET NAMES utf8mb4;

-- ----------------------------------------------------------------------------
-- 1. BACKFILL CO FEATURE (mac dinh FALSE - khong kich hoat cho den khi QA xong)
-- ----------------------------------------------------------------------------
INSERT INTO `web_event_state` (`id`, `events_json`, `source`, `updated_at`)
VALUES (1, '{"FEATURE_VIP_MILESTONES":false,"FEATURE_GIFTCODE_CAMPAIGN":false}', 'draft_sprint9', NOW())
ON DUPLICATE KEY UPDATE
  `events_json` = JSON_MERGE_PATCH(
    `events_json`,
    '{"FEATURE_VIP_MILESTONES":false,"FEATURE_GIFTCODE_CAMPAIGN":false}'
  ),
  `updated_at` = NOW();

-- ----------------------------------------------------------------------------
-- 2. SO CAI TAI CHINH BAT BIEN (APPEND-ONLY)
--    Production: chi cap SELECT, INSERT cho DB user app (cam UPDATE/DELETE)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `wallet_ledger` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `idempotency_key` VARCHAR(128) NOT NULL COMMENT 'VD: BANK:VCB:TX123, CARD:TSR:REQ9, PURCHASE:P1:N1',
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `direction` ENUM('CREDIT','DEBIT') NOT NULL,
  `source_type` ENUM(
    'OPENING_BALANCE','TOPUP_CARD','TOPUP_BANK','PROMO_BONUS',
    'PURCHASE_GAME','PURCHASE_WEB','MEMBERSHIP_ACTIVE',
    'ADMIN_ADJUST','REFUND_CLAWBACK','CHARGEBACK_FREEZE','EVENT_REWARD'
  ) NOT NULL,
  `vnd_before` BIGINT NOT NULL,
  `vnd_delta` BIGINT NOT NULL COMMENT 'Duong = cong, am = tru (bao gom bonus)',
  `vnd_after` BIGINT NOT NULL,
  `tongnap_before` BIGINT NOT NULL,
  `tongnap_delta` BIGINT NOT NULL COMMENT 'Chi cong tien nap goc, KHONG cong bonus khuyen mai',
  `tongnap_after` BIGINT NOT NULL,
  `ref_table` VARCHAR(48) NOT NULL DEFAULT '' COMMENT 'napthe, bank_transfers, payments, chargeback_cases...',
  `ref_id` BIGINT NULL,
  `actor` VARCHAR(64) NOT NULL DEFAULT 'system' COMMENT 'system, webhook:<provider>, admin:<username>, player:<id>',
  `reason` VARCHAR(255) NOT NULL DEFAULT '',
  `metadata_json` JSON NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_wl_idem` (`idempotency_key`),
  KEY `idx_wl_acc_time` (`account_id`, `created_at`),
  KEY `idx_wl_source_time` (`source_type`, `created_at`),
  KEY `idx_wl_ref` (`ref_table`, `ref_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 3. NHAT KY WEBHOOK THANH TOAN & CHONG REPLAY (HMAC-SHA256)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `payment_webhook_events` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `provider` VARCHAR(32) NOT NULL COMMENT 'VIETQR, SEPAY, CASSO, THESIEURE...',
  `event_id` VARCHAR(128) NOT NULL COMMENT 'Ma su kien duy nhat tu cong thanh toan',
  `event_type` VARCHAR(48) NOT NULL DEFAULT 'PAYMENT_PAID' COMMENT 'PAYMENT_PAID, REFUND, CHARGEBACK',
  `event_timestamp` BIGINT NOT NULL DEFAULT 0 COMMENT 'Unix sec tu header X-Webhook-Timestamp',
  `signature_header` VARCHAR(128) NOT NULL DEFAULT '',
  `signature_valid` TINYINT(1) NOT NULL DEFAULT 0,
  `payload_sha256` CHAR(64) NOT NULL,
  `payload_json` JSON NULL COMMENT 'Da loai bo/mask card_pin truoc khi luu',
  `process_status` ENUM('RECEIVED','PROCESSED','IGNORED_DUP','REJECTED_SIG','FAILED') NOT NULL DEFAULT 'RECEIVED',
  `error_msg` VARCHAR(255) NULL,
  `ip_address` VARCHAR(45) NOT NULL DEFAULT '',
  `received_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `processed_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_pwe_provider_event` (`provider`, `event_id`),
  KEY `idx_pwe_status_time` (`process_status`, `received_at`),
  KEY `idx_pwe_type_time` (`event_type`, `received_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 4. HO SO CHARGEBACK / HOAN TIEN / DONG BANG TAI KHOAN
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `chargeback_cases` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `case_code` VARCHAR(32) NOT NULL COMMENT 'VD: CB-20261225-0001',
  `account_id` INT NOT NULL,
  `ref_table` VARCHAR(48) NOT NULL COMMENT 'napthe, bank_transfers, payments',
  `ref_id` BIGINT NOT NULL,
  `provider` VARCHAR(32) NOT NULL DEFAULT '',
  `provider_tx_id` VARCHAR(128) NOT NULL DEFAULT '',
  `disputed_amount_vnd` BIGINT NOT NULL,
  `clawback_vnd` BIGINT NOT NULL DEFAULT 0,
  `clawback_tongnap` BIGINT NOT NULL DEFAULT 0,
  `status` ENUM('OPEN','FROZEN','RESOLVED_RESTORE','RESOLVED_REVOKE') NOT NULL DEFAULT 'OPEN',
  `freeze_trade_consign` TINYINT(1) NOT NULL DEFAULT 1,
  `freeze_account_ban` TINYINT(1) NOT NULL DEFAULT 0,
  `clawback_status` ENUM('NONE','PENDING','COMPLETED','NEGATIVE_BALANCE','ITEMS_CONSUMED') NOT NULL DEFAULT 'NONE',
  `wallet_ledger_id` BIGINT UNSIGNED NULL,
  `opened_by` VARCHAR(64) NOT NULL DEFAULT 'system',
  `resolved_by` VARCHAR(64) NULL,
  `note` VARCHAR(500) NOT NULL DEFAULT '',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `resolved_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_cb_code` (`case_code`),
  UNIQUE KEY `uq_cb_ref` (`ref_table`, `ref_id`),
  KEY `idx_cb_acc_status` (`account_id`, `status`),
  KEY `idx_cb_status_time` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 5. CAU HINH & LICH SU NHAN MOC VIP PHI-P2W (CHUAN S2b, 0 TV 457)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `vip_milestone_config` (
  `milestone_id` TINYINT UNSIGNED NOT NULL,
  `tier_code` VARCHAR(24) NOT NULL,
  `title` VARCHAR(100) NOT NULL,
  `threshold_vnd` BIGINT UNSIGNED NOT NULL COMMENT 'Nguong account.tongnap thuc te (khong tinh bonus)',
  `reward_gem` INT UNSIGNED NOT NULL DEFAULT 0,
  `badge_id` INT NOT NULL DEFAULT -1 COMMENT 'data_badges #37-#40 (cosmetic, 0 stat combat)',
  `auto_pickup_days` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'So ngay QoL tu dong nhat',
  `bag_expand_slots` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Cong don cham tran Inventory.MAX_ITEMS_BAG=120',
  `items_json` JSON NOT NULL COMMENT '[{"id":1984,"qty":1,"opts":[[30,0]]},...] - BAT BUOC opt 30',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `sort_order` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`milestone_id`),
  UNIQUE KEY `uq_vmc_code` (`tier_code`),
  UNIQUE KEY `uq_vmc_threshold` (`threshold_vnd`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `vip_milestone_claims` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NOT NULL,
  `player_id` INT NOT NULL,
  `milestone_id` TINYINT UNSIGNED NOT NULL,
  `tongnap_snapshot` BIGINT UNSIGNED NOT NULL,
  `inbox_ref_key` VARCHAR(96) NOT NULL COMMENT 'VIPM:{account_id}:T{milestone_id}',
  `status` ENUM('CLAIMED','REVOKED') NOT NULL DEFAULT 'CLAIMED',
  `claimed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `revoked_at` DATETIME NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_vmcl_acc_milestone` (`account_id`, `milestone_id`),
  UNIQUE KEY `uq_vmcl_inbox_ref` (`inbox_ref_key`),
  KEY `idx_vmcl_status` (`status`, `claimed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 6. GIFTCODE CHIEN DICH & LICH SU DOI MA NGUYEN TU
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `giftcode_campaigns` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `campaign_code` VARCHAR(32) NOT NULL COMMENT 'Luon luu IN HOA (UPPER TRIM)',
  `title` VARCHAR(120) NOT NULL,
  `cohort_type` ENUM('ALL','NEWBIE','COMEBACK','EVENT','STREAMER','COMPENSATION') NOT NULL DEFAULT 'ALL',
  `partner_tag` VARCHAR(48) NOT NULL DEFAULT '' COMMENT 'Ma KOL/Streamer de do luong retention',
  `start_at` DATETIME NOT NULL,
  `end_at` DATETIME NOT NULL,
  `max_total_uses` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 = khong gioi han tong',
  `used_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `max_per_account` TINYINT UNSIGNED NOT NULL DEFAULT 1,
  `max_per_ip` SMALLINT UNSIGNED NOT NULL DEFAULT 3,
  `min_power` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `min_account_age_days` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `comeback_inactive_days` SMALLINT UNSIGNED NOT NULL DEFAULT 14 COMMENT 'Chi ap dung khi cohort_type=COMEBACK',
  `require_active` TINYINT(1) NOT NULL DEFAULT 0,
  `target_account_ids_json` JSON NULL COMMENT 'Allowlist account_id (dung cho COMPENSATION)',
  `rewards_json` JSON NOT NULL COMMENT '[{"id":-2,"qty":100,"opts":[]},{"id":1989,"qty":1,"opts":[[30,0]]}]',
  `s2b_audit_flag` ENUM('OK','WARN_HIGH_VALUE','OVERRIDE_APPROVED') NOT NULL DEFAULT 'OK',
  `s2b_override_reason` VARCHAR(255) NOT NULL DEFAULT '',
  `status` ENUM('DRAFT','ACTIVE','PAUSED','ENDED') NOT NULL DEFAULT 'DRAFT',
  `created_by` VARCHAR(64) NOT NULL DEFAULT 'Admin',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_gcc_code` (`campaign_code`),
  KEY `idx_gcc_status_window` (`status`, `start_at`, `end_at`),
  KEY `idx_gcc_cohort_partner` (`cohort_type`, `partner_tag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `giftcode_redemptions` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `campaign_id` INT UNSIGNED NOT NULL,
  `account_id` INT NOT NULL,
  `player_id` INT NULL,
  `seq_no` TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '1..max_per_account',
  `ip_hash` CHAR(64) NOT NULL DEFAULT '' COMMENT 'SHA256(salt + trusted_client_ip)',
  `channel` ENUM('GAME','WEB') NOT NULL DEFAULT 'GAME',
  `inbox_ref_key` VARCHAR(96) NOT NULL COMMENT 'GC:{campaign_id}:{account_id}:{seq_no}',
  `status` ENUM('PENDING_INBOX','DELIVERED','REVOKED') NOT NULL DEFAULT 'PENDING_INBOX',
  `redeemed_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_gcr_acc_seq` (`campaign_id`, `account_id`, `seq_no`),
  UNIQUE KEY `uq_gcr_inbox_ref` (`inbox_ref_key`),
  KEY `idx_gcr_campaign_ip` (`campaign_id`, `ip_hash`),
  KEY `idx_gcr_acc_time` (`account_id`, `redeemed_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 7. SEED DU LIEU CHUAN S2b: ITEM 1984-1989, BADGES #37-#40, VIP 1-6, POST #141
-- ----------------------------------------------------------------------------
-- 7.1 item_template (6 slot rong type=75 trong dump goc; icon 14461-14466 du x1+x4)
INSERT INTO `item_template` (`id`, `TYPE`, `gender`, `NAME`, `description`, `level`, `icon_id`, `part`, `is_up_to_up`, `power_require`, `gold`, `gem`, `head`, `body`, `leg`) VALUES
(1984, 27, 3, 'Rương Hào Quang VIP I', 'Quà ngoại trang mốc 100K (không giao dịch)', 0, 14461, -1, 0, 0, 0, 0, -1, -1, -1),
(1985, 27, 3, 'Rương Hào Quang VIP II', 'Quà ngoại trang mốc 500K (không giao dịch)', 0, 14462, -1, 0, 0, 0, 0, -1, -1, -1),
(1986, 27, 3, 'Rương Hào Quang VIP III', 'Quà ngoại trang mốc 2M (không giao dịch)', 0, 14463, -1, 0, 0, 0, 0, -1, -1, -1),
(1987, 27, 3, 'Thẻ Mở Rộng Túi (+10 ô)', 'Mở rộng túi đồ tối đa 120 ô (QoL)', 0, 14464, -1, 1, 0, 0, 0, -1, -1, -1),
(1988, 27, 3, 'Thẻ Tự Động Nhặt (30 ngày)', 'Tự nhặt vật phẩm rơi hợp lệ trong khu', 0, 14465, -1, 1, 0, 0, 0, -1, -1, -1),
(1989, 27, 3, 'Hộp GiftCode Chiến Dịch', 'Hộp quà chiến dịch (không giao dịch)', 0, 14466, -1, 0, 0, 0, 0, -1, -1, -1)
ON DUPLICATE KEY UPDATE
  `TYPE` = VALUES(`TYPE`), `gender` = VALUES(`gender`), `NAME` = VALUES(`NAME`),
  `description` = VALUES(`description`), `icon_id` = VALUES(`icon_id`),
  `is_up_to_up` = VALUES(`is_up_to_up`);

-- 7.2 data_badges (#37-#40, idEffect 201,202,204,205; utf8mb3-safe, 0 emoji)
INSERT INTO `data_badges` (`id`, `idEffect`, `idItem`, `NAME`, `Options`) VALUES
(37, 201, 1984, 'Nhà Tài Trợ Đồng', '[{"id":30,"param":0}]'),
(38, 202, 1985, 'Nhà Tài Trợ Bạc', '[{"id":30,"param":0}]'),
(39, 204, 1986, 'Nhà Tài Trợ Vàng', '[{"id":30,"param":0}]'),
(40, 205, 1986, 'Hào Quang Vũ Trụ', '[{"id":30,"param":0}]')
ON DUPLICATE KEY UPDATE
  `idEffect` = VALUES(`idEffect`), `idItem` = VALUES(`idItem`),
  `NAME` = VALUES(`NAME`), `Options` = VALUES(`Options`);

-- 7.3 vip_milestone_config (6 moc: 100K -> 200K -> 500K -> 1M -> 2M -> 5M VND; 0 TV 457!)
INSERT INTO `vip_milestone_config` (`milestone_id`, `tier_code`, `title`, `threshold_vnd`, `reward_gem`, `badge_id`, `auto_pickup_days`, `bag_expand_slots`, `items_json`, `enabled`, `sort_order`) VALUES
(1, 'VIP_100K', 'Khởi Hành Hào Quang', 100000, 100, 37, 0, 10, '[{"id":1984,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":1,"opts":[[30,0]]},{"id":987,"qty":5,"opts":[[30,0]]},{"id":213,"qty":1,"opts":[[30,0],[93,1]]},{"id":1906,"qty":1,"opts":[[30,0]]}]', 1, 1),
(2, 'VIP_200K', 'Tiếp Sức Hành Trang', 200000, 200, -1, 30, 10, '[{"id":1988,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":1,"opts":[[30,0]]},{"id":987,"qty":10,"opts":[[30,0]]},{"id":1912,"qty":2,"opts":[[30,0]]},{"id":1913,"qty":1,"opts":[[30,0]]}]', 1, 2),
(3, 'VIP_500K', 'Dấu Ấn Ngân Hà', 500000, 350, 38, 0, 10, '[{"id":1985,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":1,"opts":[[30,0]]},{"id":987,"qty":15,"opts":[[30,0]]},{"id":1977,"qty":20,"opts":[[30,0]]},{"id":1906,"qty":2,"opts":[[30,0]]}]', 1, 3),
(4, 'VIP_1M', 'Tri Ân Chiến Binh', 1000000, 500, 39, 60, 0, '[{"id":1988,"qty":2,"opts":[[30,0]]},{"id":987,"qty":25,"opts":[[30,0]]},{"id":1909,"qty":2,"opts":[[30,0]]},{"id":1906,"qty":3,"opts":[[30,0]]}]', 1, 4),
(5, 'VIP_2M', 'Vệ Thần Vũ Trụ', 2000000, 800, -1, 0, 20, '[{"id":1986,"qty":1,"opts":[[30,0]]},{"id":1987,"qty":2,"opts":[[30,0]]},{"id":987,"qty":35,"opts":[[30,0]]},{"id":1909,"qty":3,"opts":[[30,0]]},{"id":1977,"qty":30,"opts":[[30,0]]},{"id":1913,"qty":2,"opts":[[30,0]]}]', 1, 5),
(6, 'VIP_5M', 'Hào Quang Vĩnh Cửu', 5000000, 1500, 40, 90, 0, '[{"id":1988,"qty":3,"opts":[[30,0]]},{"id":987,"qty":50,"opts":[[30,0]]},{"id":1909,"qty":5,"opts":[[30,0]]},{"id":1977,"qty":50,"opts":[[30,0]]},{"id":1906,"qty":5,"opts":[[30,0]]}]', 1, 6)
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`), `threshold_vnd` = VALUES(`threshold_vnd`),
  `reward_gem` = VALUES(`reward_gem`), `badge_id` = VALUES(`badge_id`),
  `auto_pickup_days` = VALUES(`auto_pickup_days`), `bag_expand_slots` = VALUES(`bag_expand_slots`),
  `items_json` = VALUES(`items_json`), `enabled` = VALUES(`enabled`), `sort_order` = VALUES(`sort_order`);

-- 7.4 Mau GiftCode chien dich (status='DRAFT' de an toan!)
INSERT INTO `giftcode_campaigns` (`campaign_code`, `title`, `cohort_type`, `partner_tag`, `start_at`, `end_at`, `max_total_uses`, `max_per_account`, `max_per_ip`, `min_power`, `min_account_age_days`, `require_active`, `rewards_json`, `s2b_audit_flag`, `status`, `created_by`) VALUES
('TANTHU2027_DRAFT', 'Quà Tân Thủ Khởi Hành (Mẫu)', 'NEWBIE', '', '2027-01-01 00:00:00', '2027-12-31 23:59:59', 5000, 1, 2, 0, 0, 0, '[{"id":-2,"qty":100,"opts":[]},{"id":1989,"qty":1,"opts":[[30,0]]},{"id":63,"qty":10,"opts":[[30,0]]}]', 'OK', 'DRAFT', 'system'),
('COMEBACK14_DRAFT', 'Chào Mừng Trở Lại (Mẫu)', 'COMEBACK', '', '2027-01-01 00:00:00', '2027-12-31 23:59:59', 2000, 1, 2, 1000000, 30, 0, '[{"id":-2,"qty":150,"opts":[]},{"id":1906,"qty":1,"opts":[[30,0]]},{"id":521,"qty":1,"opts":[[30,0],[93,1]]}]', 'OK', 'DRAFT', 'system')
ON DUPLICATE KEY UPDATE
  `title` = VALUES(`title`), `rewards_json` = VALUES(`rewards_json`), `status` = VALUES(`status`);

-- 7.5 Bai viet nhap cong bo chinh sach VIP Phi-P2W (trangthai=1 = AN/DRAFT theo events_live.php:687-692!)
INSERT INTO `posts` (`id`, `tieude`, `noidung`, `username`, `theloai`, `ghimbai`, `image`, `trangthai`, `tinhtrang`, `like`) VALUES
(141, '[CẬP NHẬT] Hệ Thống Mốc VIP Hào Quang Phi-P2W & GiftCode Chiến Dịch', 'Thông báo nháp: Ra mắt 6 mốc tích lũy 100K - 5M VND tập trung ngoại trang, tiện ích mở rộng hành trang và tự động nhặt, cam kết 0 xả Thỏi vàng (457) và không bán sức mạnh vượt trần người chơi miễn phí. Đổi trạng thái về 0 khi mở live.', 'Admin', 0, 0, NULL, 1, 0, 0)
ON DUPLICATE KEY UPDATE
  `tieude` = VALUES(`tieude`), `noidung` = VALUES(`noidung`), `trangthai` = VALUES(`trangthai`);

-- ----------------------------------------------------------------------------
-- 8. GHI CHU ALTER AN TOAN CHO draft_sprint9 (CHI CHAY SAU draft_sprint6!)
--    sql-drafter-2 boc trong PREPARE/EXECUTE co dieu kien INFORMATION_SCHEMA:
--    1) Mo rong player_reward_inbox.source ENUM them 'VIP_MILESTONE','GIFTCODE'
--       (phoi hop voi 'NEWBIE_7DAY','MENTOR' tu spec 12_ de dung 1 lan ALTER):
--       ALTER TABLE `player_reward_inbox`
--         MODIFY COLUMN `source` ENUM(
--           'BATTLE_PASS','CHECKIN','QUEST','REFERRAL','WHEEL','TOWER','EVENT','ADMIN',
--           'NEWBIE_7DAY','MENTOR','VIP_MILESTONE','GIFTCODE'
--         ) NOT NULL;
--    2) Them UNIQUE KEY cho napthe CHONG TRUNG THE (sau khi dedup ban ghi cu):
--       ALTER TABLE `napthe`
--         ADD UNIQUE KEY `uq_napthe_card` (`telco`, `serial`, `code`),
--         ADD UNIQUE KEY `uq_napthe_req` (`request_id`);
--    3) Che/bo cot plaintext card_pin o payments (chuyen sang card_pin_hash SHA256).
-- ----------------------------------------------------------------------------
```

---

## 6. Lộ Trình Triển Khai, Kiểm Thử Nghiệm Thu & Rollback

### 6.1 Các Pha Triển Khai (Gắn Với `00_MASTER_FEATURE_ROADMAP_2026.md`)

| Pha | Nội dung chính | Cỡ việc | Điều kiện tiên quyết |
|---|---|---|---|
| **S9.0 (Phase 0)** | Vá `SEC-04` (`PlayerDAO.subvnd` & `MuaThanhVien`), sửa `OngGohan:83`, **xóa reset `July 5` ở `PlayerService.java:337-347`**, vá `SEC-13` (`GiftCodeService:69-77`), `GiftCode.timeCode()`, `reloadGiftcodeRuntimeSafe()`, thêm transaction `FOR UPDATE` cho `WebAdminGameOps.java:1720-1828`. | **`S`** | Bắt buộc xong trước khi mở nạp live |
| **S9.1 (DB & Ledger)** | Đóng gói & import **`draft_sprint9`**, backfill `OPENING_BALANCE` vào `wallet_ledger`, triển khai `payment_webhook.php` (`HMAC-SHA256`), khóa `UPDATE/DELETE` trên `wallet_ledger`, bật `cron_reconcile_wallet`. | **`M`** | Đã có `draft_sprint6` (`player_reward_inbox`) |
| **S9.2 (VIP Milestones)** | Nối `FEATURE_VIP_MILESTONES` (`Tori-Bot` + `web/tai-khoan.php`), mở **6 mốc `100K → 5M`**, tắt mua lặp `ToriBot.VIP1..VIP4` cũ (grandfather người chơi cũ), hỗ trợ `Thẻ Mở Rộng Túi (1987)` & `Thẻ Tự Động Nhặt (1988)`. | **`M`** | S9.0 + S9.1 hoàn tất |
| **S9.3 (GiftCode Engine)** | Nối `FEATURE_GIFTCODE_CAMPAIGN` (API Game + Web `tai-khoan.php` + Admin UI & Abuse Dashboard), di trú mã đang sống từ `giftcode` sang `giftcode_campaigns`. | **`M`** | S9.0 + S9.1 + `SEC-07` (`get_client_ip`) |

### 6.2 Tiêu Chí Kiểm Thử Nghiệm Thu (`QA Gate`)

1. **Race & Double-Spend:** Bắn 10 request song song `subvnd` / `approve_card` / `approve_bank` / `redeem_giftcode` khi số dư/lượt chỉ đủ `1` lần → **đúng `1` thành công, `9` bị từ chối**, `account.vnd == SUM(wallet_ledger.vnd_delta)`.
2. **Webhook Replay & Bad Sig:** Gửi lại payload cũ cùng `event_id` → HTTP `200`, **không cộng tiền lần 2**. Sửa 1 byte body giữ nguyên `signature` → HTTP `401`, log `CRITICAL`.
3. **Chargeback Freeze:** Chuyển 1 `chargeback_case` sang `FROZEN` → tài khoản không thể Trade/Consign/nhận mốc VIP `PENDING`; chạy `RESOLVED_REVOKE` khi `vnd` đã tiêu hết → `account.vnd` **lưu đúng số âm** (không bị `beardev.java` reset về `0`!), `account.ban = 1`.
4. **S2b Economy Audit:** Nhận trọn 6 mốc VIP (`5M VND`) → **`0` Thỏi vàng `457`**, `0` vàng thô, toàn bộ item có `opt 30`, không giao dịch qua Trade/Consign được.
5. **GiftCode Abuse:** Tạo 4 acc cùng IP nhập mã `max_per_ip = 2` → acc #3, #4 bị chặn và ghi `security_audit_logs`; kiểm tra `timeCode()` với mã hết hạn 1 giây trước → bị từ chối **và không bị trừ `used_count`**; nhập `item -1/-2/-3` rồi bấm `reload_giftcode` → phần thưởng tiền tệ **giữ nguyên 100%**.
6. **VIP Reset Regression:** Đổi đồng hồ test sang ngày `15/10/2027` → `dailyLogin()` **không** xóa `vip`, `timevip`, `vip_milestone_claims`.

### 6.3 Rollback An Toàn

- **Live (0 mất dữ liệu):** Đặt `FEATURE_VIP_MILESTONES = false`, `FEATURE_GIFTCODE_CAMPAIGN = false` trong `web_event_state` và giữ `posts #141` ở `trangthai = 1`.
- **Schema (chỉ dùng trên Staging khi chưa có dữ liệu tài chính thực):**
  `DROP TABLE IF EXISTS giftcode_redemptions, giftcode_campaigns, vip_milestone_claims, vip_milestone_config, chargeback_cases, payment_webhook_events, wallet_ledger;` · xóa `data_badges WHERE id BETWEEN 37 AND 40`, `posts WHERE id = 141` · trả `item_template 1984–1989` về `TYPE=75, NAME='', icon_id=0`.
