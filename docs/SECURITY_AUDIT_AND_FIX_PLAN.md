# Báo Cáo Rà Quét Bảo Mật & Ổn Định Codebase (P0 / P1 / P2)

> **Ngày quét:** 24/12/2026  
> **Phạm vi:** `599` file Java (`src/`) + `32` file PHP (`web/`) — **đối chiếu trên `origin/main` @ `be9f179dd` & `origin/web` @ `2fab06a`**  
> **Trạng thái:** `ĐÃ VÁ XONG (CHỜ PUSH & BUILD VPS)` *(đã vá xong 16 file Java + 3 file PHP; chờ review/push & build kiểm thử trên VPS)*  
> **Cam kết phạm vi:** Toàn bộ các mục dưới đây chỉ nằm ở BE Java & Web PHP (**0 chạm `Client/`**).

---

## 1. Nhóm P0 — Nguy Hiểm Cực Cao (Hack đồ, Dupe đồ, Hack VND, Crash Server)

| # | File & Dòng code | Mô tả lỗ hổng tiềm ẩn | Mức rủi ro | Hướng vá đề xuất |
|---|---|---|---|---|
| **P0-1** | `src/services_func/Input.java:104-143`, `284-305` | - `GIVE_IT` (`L284`) **thiếu kiểm tra `player.isAdmin()`** (trong khi `GET_IT` & `SEND_ITEM_OP` có). Người chơi thường nếu kích hoạt được form sẽ tự buff bất kỳ item/option/số lượng.<br>- `BOTITEM`, `BOTBOSS`, `BOTQUAI`, `BOTATTACKPLAYER` (`L104-143`) **thiếu `player.isAdmin()`** và không giới hạn số lượng `slot`, dễ bị spawn hàng loạt Bot gây sập RAM/CPU VPS. | **Cực cao** | Thêm `if (!player.isAdmin()) { sendThongBao(...); break; }` cho cả 5 case; giới hạn biên an toàn cho `slot` và kiểm tra `NumberFormatException`. |
| **P0-2** | `src/services_func/Input.java:145-210` | - `TRADE_GOLD` & `TRADE_GEM` gọi `PlayerDAO.subvnd(player, ...)` nhưng **bỏ qua giá trị trả về `boolean`** — nếu DB lỗi/race condition trừ VND thất bại vẫn tặng miễn phí Thỏi vàng / Ngọc / Vé tặng ngọc.<br>- **Không kiểm tra ô trống hành trang** (`TRADE_GOLD` tặng 2 món `457` + `718`; `TRADE_GEM` tặng `718`) → đầy túi mất đồ sau khi trừ tối đa 5.000.000 VND.<br>- `TRADE_GEM` thiếu kiểm tra `player.getSession().actived` và cộng `gem` không chặn trần `Integer.MAX_VALUE`. | **Cực cao** | Kiểm tra `actived`, kiểm tra đủ ô trống (`>= 2` cho `TRADE_GOLD`, `>= 1` cho `TRADE_GEM`), bắt buộc `if (!PlayerDAO.subvnd(...))` mới cộng thưởng, chặn trần `Math.min((long) gem + quantity, Integer.MAX_VALUE)`. |
| **P0-3** | `src/services_func/Trade.java:346-405` | - Toàn bộ `Trade.java` (`454` dòng) có **`0` từ khóa `synchronized`**.<br>- `acceptTrade()` chỉ làm `this.accept++; if (this.accept == 2) startTrade();` mà **không lưu cờ xác nhận riêng cho từng bên** → 1 bên spam gói tin chấp nhận 2 lần có thể tự kích hoạt `startTrade()` khi bên kia chưa đồng ý hoặc chạy trùng gây dupe.<br>- `startTrade()` không kiểm tra lại 2 bên vẫn đủ vàng (`goldTrade <= inventory.gold`), còn online và chưa rời map/dispose trước khi chuyển đồ. | **Cực cao** | Chuyển sang `boolean accept1, accept2` + `synchronized` trên `acceptTrade()` / `cancelTrade()` / `startTrade()` + cờ `boolean finished`; re-validate online, same zone, đủ vàng trước khi tráo đổi. |
| **P0-4** | `src/shop_ky_gui/ConsignShopService.java:115-160` | - Toàn bộ file (`528` dòng) có **`0` từ khóa `synchronized`** → 2 người bấm mua cùng 1 món ký gửi trong cùng tích tắc (hoặc chủ bán vừa hủy ký gửi vừa cho acc phụ mua) có thể **DUPE x2 món đồ VIP**.<br>- `buyItem()` **không kiểm tra `getCountEmptyBag(pl) < 1`** trước khi trừ vàng/ngọc → đầy túi mất trắng tiền lẫn đồ. | **Cực cao** | `synchronized` trên lock chung (ví dụ `ConsignShopManager.gI()`) cho `buyItem()`, `claimOrDel()`, `KiGui()`; kiểm tra `getCountEmptyBag(pl) >= 1` **trước** khi trừ vàng/ngọc. |
| **P0-5** | `src/managers/GiftCodeManager.java:24-42, 63` & `src/services/GiftCodeService.java:62-82` | - `checkUseGiftCode` **không `synchronized`** → spam song song có thể ăn vượt `countLeft` hoặc nhập 2 lần cùng 1 mã.<br>- `GiftCodeService.java:70, 75` gán thẳng `itemGift.itemOptions = giftcode.option.get(key);` (**dùng chung reference `List<ItemOption>` gốc**) → 1 người mang đồ GiftCode đi ép sao/nâng cấp sẽ làm biến đổi option của mã GiftCode cho toàn bộ người nhập sau.<br>- `GiftCodeManager.checkInfomationGiftCode` (`L63`): nếu `listGiftCode` rỗng, `sb.deleteCharAt(sb.length() - 1)` crash `StringIndexOutOfBoundsException`. | **Cao** | `synchronized` `checkUseGiftCode`; clone từng `new Item.ItemOption(opt.optionTemplate.id, opt.param)` vào `new ArrayList<>()`; guard `if (listGiftCode.isEmpty())` trước `deleteCharAt`. |

---

## 2. Nhóm P1 — Lỗi Logic, Hỏng Đồ & Tràn Số (`120 tỷ SM` / `> 2.14 tỷ HP`)

| # | File & Dòng code | Mô tả lỗi | Hướng vá đề xuất |
|---|---|---|---|
| **P1-1** | `src/services_func/UseItem.java:2236, 2266, 2334` *(sau vá)* | 3 hàm `OpenHopQuaGokuDay`, `OpenHopQuaGokuDayVangNgoc`, `OpenHopQuaCadic` khi trúng tỉ lệ vĩnh viễn (`randomOption < 0.5`) lại gắn **`ItemOption(93, 0)`** → vật phẩm hết hạn **0 ngày** (tự biến mất ngay lập tức). | Đã bỏ hẳn `option 93` khi trúng vĩnh viễn (`if (randomOption >= 0.5)` mới thêm `ItemOption(93, 3)`). Quét đệ quy toàn bộ `src/` xác nhận `0` còn sót `ItemOption(93, 0)` / `(93, 0)`. |
| **P1-2** | `src/npc_list/Osin.java:225-226`<br>`src/services/EffectSkillService.java:450`<br>`src/models/ShenronEvent.java:176-177`<br>`src/boss_con_duong_ran_doc/CADICH.java:165`<br>`src/services/SkillService.java:678-709, 815` | Ép kiểu **`(int)`** lên `hpMax` / `mpMax` / `hp` khi gọi `setHp(...)`, `setMp(...)` hoặc tính hồi máu / Trị thương. Khi nhân vật/Boss có HP/KI vượt `2.147.483.647`, giá trị bị **tràn âm** gây chết oan hoặc tự trừ máu khi bơm máu. | Bỏ `(int)` trên các lời gọi `setHp`/`setMp` (vì `NPoint.setHp(long)` đã nhận `long`); tính toán phần trăm hồi máu trên `long` trước khi gán. |

---

## 3. Nhóm P2 — Gia Cố Bảo Mật & Sạch Mã

| # | File & Dòng code | Mô tả | Hướng vá đề xuất |
|---|---|---|---|
| **P2-1** | `web/admin/api.php`<br>`web/admin/api_data.php`<br>`web/admin/api_ops.php` | 2 file module được `require` từ `api.php` nhưng chưa có guard chặn gọi trực tiếp qua HTTP. | Đã đảm bảo `api.php` `define('APP_INIT', true)` trước khi `require_once` và thêm guard `if (!defined('APP_INIT')) { http_response_code(403); exit('Forbidden'); }` ở đầu `api_data.php` & `api_ops.php`. |
| **P2-2** | `src/database/beardev.java:126`<br>`src/database/SuperRankDAO.java:158, 190`<br>`src/services/ClanService.java:890` | Còn 4 chỗ nối chuỗi SQL trực tiếp bằng toán tử `+` thay vì tham số `?`. | Chuyển sang `PreparedStatement` tham số `?` đồng bộ chuẩn repo. |

---

## 4. Các Hạng Mục Đã Kiểm Tra & Đang AN TOÀN

| Hạng mục | Kết quả | Ghi chú |
|---|---|---|
| **Rò rỉ `Connection` DB** (`LocalManager.getConnection()`) | `PASS (0 lỗi)` | Toàn bộ nằm trong `try-with-resources`. |
| **Mã hóa mật khẩu Web (`web/`)** | `PASS` | Dùng `password_verify`, `0` dùng `md5()` / `sha1()`. |
| **Lỗi bấm `"Đóng"` vẫn mua ở NPC (`npc_list/`, `event/`)** | `PASS (0 lỗi còn sót)` | Đã vá `ToriBot.java` (`be9f179dd`); không phát hiện NPC nào khác thiếu guard `select`. |
| **9 Sự kiện lễ hội & Web hướng dẫn** | `PASS` | Đã vá 17 lỗ hổng (`c8ca0ccd4` & `2fab06a`). |
| **Lệnh SQL nội suy PHP (`web/admin/api.php`, `api_ops.php`)** | `INFO` | Các chuỗi `IN ($inIds)` / `LIMIT $limit` hiện đã ép `int`/an toàn nhưng vẫn nên giữ kiểm tra chặt khi sửa thêm. |

---

## 5. Checklist Kế Hoạch Vá (16 File Java + 3 File PHP)

### Đợt 1 — P0 (Ưu tiên vá ngay trước khi mở rộng người chơi)
- [x] `src/services_func/Input.java` — Khóa `isAdmin()` cho `GIVE_IT` + `BOT*` (kèm clamp `slot` 1..50, guard `text.length`/`NumberFormatException`); kiểm tra `subvnd`, `actived`, ô trống & trần `gem` ở `TRADE_GOLD` / `TRADE_GEM`.
- [x] `src/services_func/Trade.java` (+ 2 file caller `src/services_func/TransactionService.java:163`, `src/Bot/BotGiaoDich.java:89`) — Thêm `accept1`/`accept2`, `synchronized`, cờ `finished`, re-validate vàng/online/zone; cập nhật cả 2 caller sang `acceptTrade(Player)`.
- [x] `src/shop_ky_gui/ConsignShopService.java` — `synchronized (ConsignShopManager.gI())` cho mua/hủy/đăng ký gửi + check ô trống trước khi trừ tiền + remove-before-grant & trần `gem`.
- [x] `src/managers/GiftCodeManager.java` & `src/services/GiftCodeService.java` — `synchronized` `checkUseGiftCode` & `checkInfomationGiftCode`, clone `ItemOption` (null-safe), guard `listGiftCode.isEmpty()`.

### Đợt 2 — P1 (Chống hỏng đồ & tràn số)
- [x] `src/services_func/UseItem.java` — Fix 3 chỗ `ItemOption(93, 0)` ở `OpenHopQuaGokuDay`, `OpenHopQuaGokuDayVangNgoc`, `OpenHopQuaCadic` (0 còn sót toàn `src/`).
- [x] `src/npc_list/Osin.java`, `src/services/EffectSkillService.java` *(gồm cả `L234`)*, `src/models/ShenronEvent.java`, `src/boss_con_duong_ran_doc/CADICH.java`, `src/services/SkillService.java` — Bỏ ép `(int)` trên `hpMax`/`mpMax`/`setHp`/`setMp` và nâng phép tính HP/KI lên `long`.

### Đợt 3 — P2 (Gia cố & chuẩn hóa)
- [x] `web/admin/api.php`, `web/admin/api_data.php` & `web/admin/api_ops.php` — `api.php` define `APP_INIT` trước `require_once`; `api_data.php` & `api_ops.php` guard `APP_INIT` trả 403.
- [x] `src/database/beardev.java`, `src/database/SuperRankDAO.java`, `src/services/ClanService.java` — Tham số hóa `?` cho 4 câu SQL.
