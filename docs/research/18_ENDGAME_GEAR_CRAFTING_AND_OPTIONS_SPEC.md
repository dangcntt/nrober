# 18 — Đặc Tả Bậc Thang Trang Bị Endgame, Crafting UX 2.0 & Kiểm Toán `item_option_template` (0–255)

> **Trạng thái:** Blueprint kỹ thuật đã kiểm chứng read-only (không sửa mã nguồn sản phẩm).
> **Cơ sở kiểm chứng:** Audit trực tiếp **35/35 file** trong `src/combine/`, **256/256 dòng** `item_option_template (0–255)` trong `sql/nro_dev_latest.sql` (đối chiếu toàn bộ `src/`), `src/data/DataGame.java`, `src/services/Service.java`, và chéo với [02_ECONOMY_REBIRTH_PET2_SPEC.md](02_ECONOMY_REBIRTH_PET2_SPEC.md) · [06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md](06_DEEP_BUG_AND_TECH_DEBT_AUDIT.md) · [15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md](15_THREE_PLANETS_CLASS_SKILL_BALANCE_SPEC.md).

---

## 0. Tóm Tắt Điều Hành & 5 Phát Hiện Trọng Yếu

| # | Mức độ | Phát hiện đã kiểm chứng | Vị trí nguồn | Ảnh hưởng & Hướng xử lý |
|---|---|---|---|---|
| **1** | **CRITICAL (Protocol)** | **Trần cứng `0–255` của `optionTemplate.id`:** Mọi packet gửi item đều dùng `msg.writer().writeByte(optionTemplate.id)`. | `Service.java:866,886,906,1592`, `Trade.java:340,357`, `ShopService.java:199,254,308,346,389`, `ConsignShopService.java:225` | **Cảnh báo chéo với `02_`:** dải `256–259` sẽ tràn byte (wrap về `0–3`) nếu **Zero-Rebuild**. Bắt buộc tái sử dụng slot chết `0–255` (xem Mục 1.5) hoặc nâng packet sang `writeShort()` đồng bộ Client+Server. |
| **2** | **CRITICAL (Exploit/Bug)** | **Lỗi `TD-01..TD-03` + `CheTaoTS` + `NangChiSoBongTai4`:** `ChuyenHoaTrangBi_Ngoc` đòi `5K` ngọc nhưng trừ `2B` vàng không check số dư; `CheTaoTrangBiThienSu` có `else if` chết tái dùng đá vô hạn & `quantity >= 5` nhưng trừ `99`; `NangChiSoBongTai4` trừ `1932` cả khi fail & chọn dòng lock theo `param` thô. | `ChuyenHoaTrangBi_*.java`, `CheTaoTrangBiThienSu.java`, `NangChiSoBongTai4.java` | Vá toàn bộ ở Phase 0 trước khi bật bất kỳ `FEATURE_*` nào (Mục 2 & 4). |
| **3** | **HIGH (UX/Trust)** | **Tỉ lệ Pha Lê Hóa lệch hiển thị gấp `10×`:** `getFakeRatio()` hiển thị `80/40/30/20/10/5/3/2/1%` nhưng server roll `getRatio()` thật `50/20/10/5/1/0.7/0.5/0.1/0.1%`! | `PhaLeHoaTrangBi.java:65-111,163-167` | Xóa `getFakeRatio()`, công khai tỉ lệ thật + thêm Batch UX 2.0 auto-stop & cooldown chuẩn (Mục 3.1). |
| **4** | **HIGH (Data/Off-by-1)** | **Lỗi off-by-one `opt 155` vs `opt 156` + 4 option rơi thật nhưng chết:** SQL `155` mô tả *"Giảm 50% SĐ/HP/KI..."* lại **0 handler**; SQL `156` mô tả *"Cộng dồn 1% SĐ đấm..."* lại chạy đúng code của `155`! Thêm `15`, `112`, `154`, `204`, `206`, `207`, `255` **0 reader**. | `NPoint.java:396-400,625-629`, `Baby.java:52`, `ItemService.java:876-1054` | Tách/đảo đúng `155`/`156`, thay `15→41`, nối `204`/`206`/`207`/`154`/`112` hoặc bỏ khỏi drop (Mục 1.2). |
| **5** | **HIGH (DB Drift)** | **`item_template 1930–1959` đang trống (`type=75, name=''`)** trong `sql/nro_dev_latest.sql`; chỉ `1960` (`Đá nâng cấp +10`) đã có tên. Ngoài ra `LAM_PHEP_NHAP_DA (512)`, `PHAN_RA_DO_THAN_LINH (514)`, `DANG_SINH_LE (8999)` bị bỏ rơi/chưa nối dây. | `sql/nro_dev_latest.sql`, `CombineService.java:23,54,96-268` | Khôi phục mục 3 `scripts/sprint5_expansion_all.sql` và bump `DataGame.vsItem` (`17 → 18`) trước khi mở `FEATURE_BT4` / `FEATURE_DAI_THIEN_SU` (Mục 4.4). |

---

## 1. Kiểm Kê Toàn Diện `item_option_template` (`0–255` — 256/256 Dòng)

### 1.1 Tổng hợp phân loại (Loại trừ lẫn nhau — Cộng đúng `256`)

Quét toàn bộ `INSERT INTO item_option_template` trong `sql/nro_dev_latest.sql` (256 dòng liên tục `0..255`, không khuyết ID), `item_shop_option` (`11` dòng, `5` option: `50, 77, 94, 103, 108`), và toàn bộ switch/if/helper/producer trong `src/`:

| Nhóm trạng thái | Số lượng | Tỉ trọng | Danh sách ID tóm tắt |
|---|---:|---:|---|
| **Active (Hoạt động chuẩn & healthy)** | **`95`** | `37.1%` | `0–3, 5–9, 14, 16, 18–19, 21–28, 30–31, 33–36, 47–50, 72–73, 77, 80–81, 86–88, 93–99, 101–109, 111, 114, 116, 128–131, 133–138, 140–143, 147–148, 153, 159–160, 164, 173, 209–213, 217–220, 228, 231, 250–254` |
| **Partial / Buggy (Có handler nhưng lỗi / write-only / lệch mô tả)** | **`25`** | `9.8%` | `20, 100, 110, 117, 127, 132, 139, 144, 162, 226, 233–234, 236–248` |
| **Mismatched / Live-Dropped Dead (Đang cấp phát/sai ID nhưng 0 tác dụng)** | **`9`** | `3.5%` | `15, 112, 154, 155, 156, 204, 206, 207, 255` |
| **Tooltip-Only Live (Nhãn hiển thị từ Java, không cần logic chiến đấu)** | **`6`** | `2.3%` | `63, 64, 65, 74, 76, 89` |
| **Dead / Unused (0 handler, 0 Java producer, 0 `item_shop_option`)** | **`121`** | `47.3%` | Xem phân nhóm tại Mục 1.5 |
| **TỔNG KIỂM TRA** | **`256`** | **`100.0%`** | **Đủ `0–255`, không sót dòng** |

> [!WARNING]
> **Ràng buộc `writeByte()` trên toàn bộ tầng mạng:** `Service.java:866,886,906,1592`, `Trade.java:340,357`, `ShopService.java:199,254,308,346,389`, và `ConsignShopService.java:225` đều ghi `optionTemplate.id` bằng `writeByte(...)`. Do đó:
> - **Không được** thêm `item_option_template.id >= 256` nếu không sửa đồng bộ giao thức Client (Unity/J2ME) sang `writeShort()`.
> - Đề xuất slot `256–259` trong `02_ECONOMY_REBIRTH_PET2_SPEC.md` phải chuyển sang **slot trống an toàn trong `0–255`** (Mục 1.5) để giữ Zero-Rebuild 100%.

### 1.2 Chi tiết 9 Option Sai Lệch / Rơi Thật Nhưng Chết (`Mismatched / Live-Dropped Dead`)

| ID | Mô tả trong SQL (`nro_dev_latest.sql`) | Nơi phát sinh (`src/`) | Tình trạng thực tế | Đề xuất xử lý |
|---:|---|---|---|---|
| **`15`** | `Phản đòn cận chiến+#` | `CheTaoTrangBiThienSu.java:98` | **0 reader.** Sai ID từ `TD-31` (phải là `41`: `Chỉ số thưởng +#:`). | Đổi `15 → 41` trong `CheTaoTrangBiThienSu.java:98` (khi sửa luôn dead branch `TD-03`). |
| **`112`** | `Giảm #% khi mua Avatar hoặc Cải trang` | `CADICH.java:62`, `UseItem.java:2446` | **0 reader** trong `ShopService.java` / `InventoryService.java`. | Nối giảm giá thực tế tại `ShopService` (giới hạn max `80%`) **hoặc** sửa tooltip rõ *"Trang trí / Sự kiện"*. |
| **`154`** | `Không thể bán lại` | `11` vị trí (`SonTinh:63`, `ThuyTinh:61`, `NguyetThan:67`, `NhatThan:65`, `ChuaTeThanhCo:186`...) | **0 reader** trong `ShopService.java` / `InventoryService.java`. Người chơi vẫn bán shop NPC được! | Thêm kiểm tra `if (item.isHaveOption(154))` chặn bán ở `ShopService.sellItem()`. |
| **`155`** | `Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái` | `0` producer (`RewardService` chỉ khớp mapId `155`) | **0 handler!** Code của `155` bị đặt nhầm sang `case 156`. | Đổi `case 156 → case 155` trong `NPoint.java:396,625` (hoặc giữ `155` nếu migration item cũ). |
| **`156`** | `Cộng dồn 1% sức đánh khi chỉ dùng chiêu đấm, tối đa #` | `0` producer Java (có thể tồn tại trên item DB/client cũ) | **OFF-BY-ONE (`NPoint.java:396-400,625-629`):** Comment ghi nội dung của `155`, thực thi `tlSubSD += 50; tlTNSM.add(io.param); tlGold += io.param;`! | Tách khỏi `tlGold` (khớp `02_` P0-7); chuyển logic giảm 50% về `155` và giữ `156` đúng mô tả (cộng dồn đấm) hoặc đánh dấu deprecated. |
| **`204`** | `Tấn công+#% lên Boss` | `Baby.java:52` (`10–20%`) | **0 reader** trong `NPoint`/`Boss` (`TD-34`). | Nối vào `Boss.injured()` (cộng vào pool % ST Boss, cap cứng `+50%` tránh vỡ DPS `THD 5p`). |
| **`206`** | `Vật phẩm hiếm rơi từ quái (+#%)` | `ItemService.java:876+` (`12` call sites) | **0 reader** trong `Mob.java` (`TD-34`). | Nối vào `Mob.getItemMobReward()` bằng số thực `double` (tránh cắt `int`), cap `+100%`. |
| **`207`** | `Vật phẩm hiếm rơi từ boss (+#%)` | `ItemService.java:1006+` (`12` call sites) | **0 reader** trong `Boss.java` (`TD-34`). | Nối vào bảng drop boss (`double`), cap `+50%`, hoặc bỏ khỏi `ItemService` nếu không muốn lạm phát TV/Đá. |
| **`255`** | `Dư ảnh cấp #` | `4` boss mở rộng (`BrolySuperBoss:111`, `GogetaUIEgoBoss:125`, `UltimateHearts:135`, `VegitoUltraEgoBoss:133`) | **0 gameplay reader** — hiện chỉ là marker cấp bậc dư ảnh. | **Giữ nguyên** làm badge metadata hiển thị; nếu muốn có hiệu ứng thật, nối VFX nhẹ ở Phase sau (tránh đụng `NPoint` balance). |

### 1.3 Chi tiết 25 Option Hoạt Động Một Phần / Có Lỗi (`Partial / Buggy`)

| ID | Mô tả SQL | Lỗi / Độ lệch đã kiểm chứng | Nguồn đối chiếu | Hành động |
|---:|---|---|---|---|
| **`20`** | `PIN #` | Chỉ dùng để bỏ qua nhân chỉ số ở `CheTaoTrangBiThienSu.java:83`; chưa có logic tiêu/nạp pin. | `src/combine/CheTaoTrangBiThienSu.java:83` | Giữ nguyên (tránh lỗi item cũ). |
| **`100`** | `+#% vàng từ quái` | `NPoint.tlGold` **100% write-only** (7 dòng trong 1 file duy nhất `NPoint.java`, 0 nơi đọc). | `02_` P0-7, `NPoint.java:145,360,586,1146` | Nối vào `Mob.getItemMobReward()` cho item `{76,188,189,190}`, trần `+150%` và `1M`/drop. |
| **`110`** | `Dò pha lê` | `NPoint.isDoSPL` **100% write-only** (`NPoint.java:196,611,1366`). | `src/player/NPoint.java:611` | Nối tăng tỉ lệ rơi SPL `441–447` ở `Mob.java:1117` (chỉ khi sửa `(int)` truncation) hoặc sửa tooltip. |
| **`117`, `226`** | `Đẹp/Cute +#% SĐ...` | `tlSexyDame` bị cộng **2 lần** tại `NPoint.java:1227-1230` (khớp `02_` P0-7). | `02_` P0-7, `NPoint.java:387-391,616-620,1227` | Xóa dòng cộng trùng tại `:1227-1230`. |
| **`162`** | `Cute hồi #% KI/s...` | `NPoint.mpHoiCute` **100% write-only** (`NPoint.java:110,402,631,1331`). | `src/player/NPoint.java:402,631` | Nối vào tick hồi KI đồng đội (`EffectSkin.java`) hoặc sửa tooltip. |
| **`127`, `139`** | `Set Thên Xin Hăng` (×2 choáng) | Stun `9s → 18s` quá độc hại trong PvP. | `15_` BAL (`SkillService.java:605`) | Giảm DR/cap stun trong PvP 1v1 & Siêu Hạng 2.0 theo `15_`. |
| **`132`, `144`** | `Set Pikkoro Daimao` (`+100%` ST đệ) | Code nhân `dameAttack *= 4` (**`+300%`** thực tế!). | `15_` (`NPoint.java:1546`) | Chỉnh về `*= 2` (`+100%`) hoặc cân chỉnh tooltip khớp `15_`. |
| **`233`, `234`** | `Set Gohan` (`+150%` may mắn, `+30%` vàng) | Thực tế `Mob.java:874,924` chỉ `tileDrop *= 1.50` (`+50%`!), còn `tlGold += 30` nằm trong `setDame()` (`NPoint.java:1146`) và **write-only**. | `15_` (`2.2`), `02_` P0-7 | Sửa mô tả `234` → `"+50% may mắn"` (giữ cân bằng drop SKH) **hoặc** tăng `*= 2.50`; chuyển `tlGold += 30` sang `calPoint()`. |
| **`236`** | `+#% May mắn` | Ép `(int) tileDrop` ở `Mob.java:879,930` cắt `4.5 → 4` (`-11.11%`) và `5.4 → 5` (`-7.41%`). | `02_` P0-10, `06_` `TD-26` | Chuyển phép nhân sang `double` / mẫu số `×100` (`999_900`). |
| **`237–240`** | `Set Nail` (Namek) | 2p **DEAD** (`tlDameCrit` không cộng `tlSDCM`); 4p/5p có **bug MP refill & double-dip `percentXDame`** khiến đánh boss nhanh hơn cả `THD 5p`! | `15_` (Wave B, `BAL`) | Fix `Nail 2p` `tlSDCM += 10`, xóa double-dip & MP refill, thêm sàn CD `380ms`. |
| **`241–244`** | `Set Cađic M` (Xayda) | Nhánh `NPoint.java:1466` chết; kém ở bossing dài. | `15_` (`2.2`) | Dọn nhánh chết; rà soát hiệu ứng bom theo `15_`. |
| **`245–248`** | `Set Thần Vũ Trụ Kaio` | Thiếu giảm hao KI (`27,000` cố định dù 4p/5p ghi *"Giảm hao HP, KI"*). | `15_` (`2.2`, `SkillService.java:401-404`) | Nối giảm tiêu hao KI (`-25%` 4p / `-50%` 5p) để khớp mô tả. |

### 1.4 Chi tiết 6 Option Tooltip-Only Live (`63, 64, 65, 74, 76, 89`)
- **`63`** (`Còn lại # ngày`), **`64`** (`Còn lại # giờ`), **`65`** (`Còn lại # phút`): sinh bởi `ShopService.java:158-162` để hiển thị thời hạn phía Client → **Giữ nguyên**.
- **`74`** (`Dùng để ép thành đá`): sinh bởi `Mob.java:1068,1074` → **Giữ nguyên**.
- **`76`** (`Vip`): sinh bởi `ItemService.java:533` → **Giữ nguyên**.
- **`89`** (`Dùng để bay và phục hồi HP, KI`): sinh bởi `ItemService.java:592,630` → kiểm tra xem thú bay có hồi HP/KI thật không; nếu chỉ nhãn hiển thị, giữ nguyên hoặc cập nhật tooltip ngắn gọn.

### 1.5 Phân Loại 121 Option Dead / Unused (Chính sách *"Không Đụng Bừa"* vs *"Tooltip / Tái Sử Dụng An Toàn"*)

| Phân nhóm | SL | Các ID cụ thể | Khuyến nghị chính sách |
|---|---:|---|---|
| **(A) Di sản Cải trang / Sự kiện / NPC / Ký gửi cũ (Cấm đụng nếu DB/Client cũ còn tham chiếu)** | **`103`** | `4, 11–13, 17, 29, 32, 37–38, 40, 42–46, 51–62, 67–71, 75, 78–79, 82–85, 90–92, 113, 115, 118–126, 145–146, 149–152, 157–158, 161, 163, 165–171, 174–187, 193–200, 205, 208, 221–225, 227, 229–230, 249` | **Giữ nguyên tuyệt đối** để không làm sai hiển thị cải trang/vật phẩm tồn kho cũ trong DB hoặc Client cache. *(Riêng `37` có thể cân nhắc cập nhật nếu làm giới hạn số lần ký gửi.)* |
| **(B) Ứng viên Tái Kích Hoạt / Cập Nhật Tooltip Sạch (Đúng nghĩa cho Endgame & Đệ tử 2.0)** | **`15`** | **`10`** (`Sát thương chuẩn #%` → Nhánh Chiến Thần CS tầng 4!), **`41`** (`Chỉ số thưởng +#:` → thay cho `15` ở `CheTaoTrangBiThienSu`!), **`188–190`** (`Đệ tử chưởng Kame/Antomic/Masenko +#% ST` → **Đệ tử 2.0!**), **`191–192`** (`Né chí mạng+#%`, `+#% Chí mạng`), **`201–203`** (`+#% SĐ/HP/KI gần 2 thành viên bang` → **Bang hội Endgame!**), **`214–216`** (`Phạm vi / Mục tiêu / ST Tuyệt kỹ`), **`232`, `235`** (`Số lần giao dịch/ký gửi còn lại`) | Rất giá trị! Không cần ID mới, khớp 100% mô tả gốc trong Client nên **0 cần rebuild Client** và **0 tốn `vsItem` bump**! |
| **(C) Slot Placeholder Trống Sạch (Ưu tiên tái sử dụng nếu cần option mới dưới trần byte `255`)** | **`2` sạch + `1` cần tránh** | **`39`** (`<Cập nhật bản mới để xem>`), **`172`** (`#`) *(lưu ý: `opt 66` có 30 dòng `item_shop_option` (`param=0`, `#198`), đã loại khỏi `draft_sprint8`)* | Nếu bắt buộc thêm option mới cho Đệ tử 2.0 / Chuyển sinh / Crafting 2.0 (thay cho `256–259` bị tràn `writeByte`), dùng `39` và `172` (+ tái kích hoạt `188–190`), sau đó **bump `DataGame.vsItem` (`17 → 18`)**. |

*(Kiểm tra tổng nhóm Dead / Unused: `103 + 15 + 3 = 121` ID không trùng nhau; khớp chính xác `95 + 25 + 9 + 6 + 121 = 256` dòng `0–255`.)*

---

## 2. Ma Trận Sức Khỏe Toàn Bộ 35 File `src/combine/`

### 2.1 Kiến trúc Core / Utility (`4` file)

| # | File | Dòng | Vai trò | Lỗ hổng / Nợ kỹ thuật đã kiểm chứng |
|---:|---|---:|---|---|
| 1 | `Combine.java` | `46` | Data model (`goldCombine`, `gemCombine`, `ratioCombine`, `lastTimeCombine`, `itemsCombine`) | Chỉ dùng `lastTimeCombine` ở `CombineService`, **phân mảnh** với `player.idMark.lastTimeCombine` ở `PhaLeHoaTrangBi.java:116`. |
| 2 | `CombineService.java` | `770` | Bộ điều phối trung tâm (`MAX_STAR_ITEM = 9`, `MAX_LEVEL_ITEM = 10`) | **3 hằng chết/chưa nối dây:** `LAM_PHEP_NHAP_DA (512)`, `PHAN_RA_DO_THAN_LINH (514)`, `DANG_SINH_LE (8999)`. Không có cooldown gate tập trung trong `startCombine()` / `startCombineVip()`. `sendEffSuccessVip`/`FailVip` không gọi `sendItemBags` (`TD-32`). |
| 3 | `CombineSystem.java` | `377` | Bảng chi phí/tỉ lệ (`PhaLeHoa`, `NangCapVatPham`, `ITEM_DA_NANG_CAP_10 = 1960`) | Hàm `getRatioPhaLeHoa()` (`:162-193`) **lệch** với `PhaLeHoaTrangBi.getRatio()` (xem Mục 2.3). Hàm `rollSuccess()` (`:349-375`) là dead code thừa (`private`). |
| 4 | `RandomCollection.java` | `39` | Tiện ích chọn ngẫu nhiên có trọng số | Ổn định; kiểm tra chia `0` / rỗng nếu mở rộng. |

### 2.2 Ma Trận 31 File Nghiệp Vụ `src/combine/` (100% Checked)

| # | File | ID (`CombineService`) | NPC | Chi phí (Vàng / Ngọc / Nguyên liệu) | Empty Bag Check | `addItemBag` ret? | Cooldown / `FEATURE_*` | Đánh giá sức khỏe & Bug (`06_` ref) |
|---:|---|---:|---|---|---|---|---|---|
| 5 | `EpSaoTrangBi.java` | `500` | Bà Hạt Mít | `gem` theo `getGemEpSao(star)` (`10–?`) | N/A (gắn vào item) | N/A | ❌ / — | Khá ổn; **thiếu cooldown** + dùng `subGem` sau check. |
| 6 | `PhaLeHoaTrangBi.java` | `501` | Bà Hạt Mít | `5M→300M` vàng + `1→9` ngọc (sao `0–8`) | N/A | N/A | ⚠️ `500ms` (`idMark`) / — | **HIGH:** `getFakeRatio()` **lừa gấp 10×** `getRatio()`; **không cap `n`** ở `startCombineVip(n)` (DoS vòng lặp); `gold`/`gem` snapshot cũ nếu desync; trừ trực tiếp `gem` không dùng `subGem`. |
| 7 | `NangCapVatPham.java` | `510` | Bà Hạt Mít | `10K→1B` vàng + ĐNC (`220–224` / **`1960`**) + ĐBV (`987`) | N/A | N/A | ❌ / **`FEATURE_UPGRADE_PLUS_10`** | **HIGH (`TD-13`):** Trừ vàng `:231` **trước** null-check `option` (`:248`); tràn `int` trên `param * 10 / 100`; NPE `:110` nếu thiếu base opt; `optionLevel` thiếu null-check khi rớt cấp. |
| 8 | `NangCapBongTai.java` | `511` | Bà Hạt Mít | `200M` vàng + `1K` ngọc + `9,999` mảnh `933` (`50%`) | ❌ | ❌ (replace?) | ❌ / — | Thiếu `getCountEmptyBag()` check; trừ trực tiếp không kiểm tra atomic. |
| 9 | `NangChiSoBongTai.java` | `517` | Bà Hạt Mít | `1K` ngọc + `200` Hồn `934` + `935` (`45%`, opt `5–15`) | N/A | N/A | ❌ / — | Thiếu cooldown; có thể roll trùng `optionId`. |
| 10 | `NangCapBongTai3.java` | `455` | Bà Hạt Mít | `200M` vàng + `1K` ngọc + `20,000` mảnh `1820` (`50%`) | ❌ | ❌ | ❌ / — | Thiếu `getCountEmptyBag()` check & cooldown. |
| 11 | `NangChiSoBongTai3.java` | `457` | Bà Hạt Mít | `1K` ngọc + `99` Hồn `934` + `935` (`30%`, opt `5–15`) | N/A | N/A | ❌ / — | Tỉ lệ `30%` thấp hơn BT2 (`45%`) mà opt vẫn `5–15` (cần làm rõ UX / bổ sung lock!). |
| 12 | `NangCapBongTai4.java` | `458` | Bà Hạt Mít | `500M` vàng + `2K` ngọc + `30,000` mảnh `1931` (`40%`, fail `-300`) | ❌ | ❌ (`:105`) | ❌ / **`FEATURE_BT4`** | **MEDIUM:** Không check ô trống trước `addItemBag(bt4)`; DB `1930–1932` trống (`02_`); `ConstPlayer.HOP_THE_PORATA4 = 11` chưa nối dây! |
| 13 | `NangChiSoBongTai4.java` | `459` | Bà Hạt Mít | `2K` ngọc + `99` Hồn `934` + `2` Đá `935` (+opt `1932`, `35%`, opt `8–18`) | N/A | N/A | ❌ / **`FEATURE_BT4`** | **HIGH (UX/Bug):** (1) **Tiêu mất `1932` cả khi fail `65%`!** (2) Chọn dòng lock theo `op.param` thô (`HP/30s 18` đè `SĐ 17%`!) (3) **Cho phép trùng `optionId`** (4) **`clear()` xóa mất `opt 30`!** |
| 14 | `ChuyenHoaTrangBi_Vang.java` | `994` | Bà Hạt Mít | `2B` vàng (`0` check thực thi!) | ❌ | ❌ (`0/1`) | ❌ / — | **CRITICAL (`TD-02`, `TD-40`):** Trừ `2B` không check vàng/túi/size/`itemOptions.isEmpty()` → **vàng âm vô hạn**, IOOBE, tràn `(int) Math.pow(1.1, lv)`. |
| 15 | `ChuyenHoaTrangBi_Ngoc.java` | `995` | Bà Hạt Mít | Menu **`5,000` ngọc** nhưng code trừ **`2B` vàng**! | ❌ | ❌ (`0/1`) | ❌ / — | **CRITICAL (`TD-01`, `TD-40`):** Lệch tiền tệ copy-paste + 0 guard số dư/túi/size → **vàng âm vô hạn**, IOOBE. |
| 16 | `PhanRaTrangBiKichHoat.java` | `996` | Bà Hạt Mít | `2B` vàng (`100%`) | ❌ | ❌ (`0/1`) | ❌ / — | Thiếu check túi trống nếu input stack; cần log receipt cho đồ SKH. |
| 17 | `TaiTaoCapsuleKichHoat.java` | `997` | Bà Hạt Mít | `2B` vàng + `3` Khoáng `1656` + `1` Capsule `1634` (`100%`) | ❌ | ❌ (`0/1`) | ❌ / — | **HIGH (`TD-12`):** Stack input >`3`/`1` không giải phóng ô → **mất `2B` vàng + nguyên liệu trắng tay** khi túi đầy! |
| 18 | `NhapNgocRong.java` | `513` | Bà Hạt Mít | `7` NRO `15–20` → `1` NRO bậc trên (`100%`) | ✅ (`2` chỗ) | ❌ (`0/1`) | ❌ / — | Sạch nhất trong nhóm cũ; nên check boolean `addItemBag`. |
| 19 | `LamPhepNhapDa.java` | `512` | Bà Hạt Mít | `10M` vàng + `225`/`226` (`80%`) | ❌ | ❌ (`0/1`) | ❌ / — | **UNWIRED** trong `CombineService`! Sai logic thứ tự slot (`item1.qty < 10 || item2.qty < 1`), dùng `new Item()` thay `createNewItem()`. |
| 20 | `NangCapSaoPhaLe.java` | `100` | Bà Hạt Mít | `200M` vàng + `10` ngọc (`50%`) | ❌ | ❌ (`0/1`) | ❌ / — | Thiếu `getCountEmptyBag()` (input SPL stackable có thể đầy túi!). |
| 21 | `DanhBongSaoPhaLe.java` | `101` | Bà Hạt Mít | `100M` vàng + ngọc (`100%`) | ❌ | ❌ (`0/1`) | ❌ / — | Thiếu `getCountEmptyBag()` khi input stackable. |
| 22 | `CuongHoaLoSaoPhaLe.java` | `102` | Bà Hạt Mít | `500M` vàng + Hematite `1423` + Dùi đục `1438` (`50/200 = 25%`) | ✅ (`2` chỗ) | N/A | ❌ / — | Check vàng & túi tốt; chỉ thiếu cooldown & rõ tooltip tỉ lệ `25%` (lỗ 8–9). |
| 23 | `TaoDaHematite.java` | `103` | Bà Hạt Mít | `50M` vàng (`100%`) | ❌ | ❌ (`0/1`) | ❌ / — | Comment ghi `80%` nhưng code `100%`; thiếu `getCountEmptyBag()`. |
| 24 | `CheTaoDuiDuc.java` | `109` | Bà Hạt Mít | `50M` vàng (`100%`) | ❌ | ❌ (`0/1`) | ❌ / — | Thiếu `getCountEmptyBag()`. |
| 25 | `TaoDaMai.java` | `110` | Bà Hạt Mít | `50M` vàng (`100%`) | ❌ | ❌ (`0/1`) | ❌ / — | Thiếu `getCountEmptyBag()`. |
| 26 | `GiamDinhSach.java` | `104` | Bà Hạt Mít | Bùa giám định + Sách (`opt 217`) | N/A | N/A | ❌ / — | Ổn; thiếu cooldown. |
| 27 | `TaySach.java` | `105` | Bà Hạt Mít | Sách (`opt 219 > 0`, chưa có `217`) | N/A | N/A | ❌ / — | Ổn; thiếu cooldown. |
| 28 | `NangCapSachTuyetKy.java` | `106` | Bà Hạt Mít | `10` Kìm bấm giấy `1285` (`10%`) | N/A | N/A | ❌ / — | Ổn; nên cân nhắc pity mềm hoặc tooltip rõ `10%`. |
| 29 | `HoiPhucSach.java` | `107` | Bà Hạt Mít | `5–50` ngọc theo độ bền `opt 212` | N/A | N/A | ❌ / — | Ổn; check `getGem()` đủ trước `subGem()`. |
| 30 | `PhanRaSach.java` | `108` | Bà Hạt Mít | `10M` vàng | ❌ | ❌ (`0/1`) | ❌ / — | Thiếu `getCountEmptyBag()` check; `sendMoney` có. |
| 31 | `CheTaoTrangBiThienSu.java` | `515` | Whis | `500M` vàng + `1` Đồ HĐ + `99` Mảnh TS (`CheTaoTS`) / nhánh cũ `10M` vàng + CT VIP + `999` Mảnh + `daNC`/`daMM` | ✅ (`2` chỗ) | ❌ (`0/2`) | ❌ / — | **CRITICAL (`TD-03`, `TD-31`, `02_` P0-8):** (1) Nhánh `:112-128` `else if` chết tái dùng `daNC`/`daMM` vô hạn; (2) `:154` check `qty >= 5` nhưng `:163` trừ `99`!; (3) `:76` hardcode `tilemacdinh = 100` (nhân đôi chỉ số); (4) `:98` gắn `opt 15` thay `41`; (5) `4× .findFirst().get()` không check. |
| 32 | `CheTaoTrangBiDaiThienSu.java` | `460` | Whis | `1` Đồ TS (`1048–1062`) + `999` Mảnh ĐTS (`1955–1959`) + `10` TV (`457`), **+15% chỉ số** (`100%`) | ❌ | ❌ (`0/1`) | ❌ / **`FEATURE_DAI_THIEN_SU`** | **LOW (`TD-36`):** Thiếu check `getCountEmptyBag()`/`addItemBag` boolean; `1940–1959` đang trống trong DB (`02_`). |

*(Nhóm crafting Sách & Tuyệt Kỹ gọi trực tiếp từ luồng sử dụng vật phẩm/NPC — hoàn thiện đủ **35/35 file** trong `src/combine/`):*

| # | File | Ghi chú tích hợp (`33–35` / `35` file `src/combine/`) | Empty Bag | `addItemBag` ret? | Lỗi (`06_` ref) |
|---:|---|---|---|---|---|
| 33 | `CheTaoCuonSachCu.java` | `110L` — `9,999` Trang sách cũ (`1281`) + `1` Bìa sách (`1282`) → `1283` (`20%`, fail `-99` trang) | ✅ (`1`) | ❌ (`0/1`) | **MEDIUM (`TD-32`):** Thiếu `sendItemBags(player)`. |
| 34 | `DoiSachTuyetKy.java` | `159L` — `10` Cuốn sách cũ + `1` Kìm bấm + optional `1` Con dấu → sách `1044/1211/1212` (`20%`) | ✅ (`1`) | ❌ (`0/1`) | **MEDIUM (`TD-32`):** Thiếu `sendItemBags(player)`; tooltip `"X5 tỷ lệ"` lệch thực tế (`0%` vs `13.33%`). |
| 35 | `HocTuyetKy.java` | `117L` — `9,999`/`999` Bí kíp + `99`/`0` ngọc + `10M` vàng | N/A | N/A | **MEDIUM (`TD-33`):** Thiếu `sendMoney(player)`; `findSkillTemplate()` chưa null-check; **0 check `gold >= 10M`**. |

### 2.3 Bảng Đối Chiếu Tỉ Lệ & Chi Phí Thực Tế (Phát Hiện Lệch `getFakeRatio` vs `getRatio` vs `CombineSystem`)

**Pha Lê Hóa Trang Bị (`PhaLeHoaTrangBi.java` vs `CombineSystem.java`):**

| Sao hiện tại → Sao mới | Vàng (`CombineSystem:137`) | Ngọc (`CombineSystem:195`) | `getFakeRatio` (Hiển thị!) | **`getRatio` (Roll THẬT!)** | `CombineSystem.getRatioPhaLeHoa` (Không dùng!) | Độ lệch hiển thị / thật |
|---|---:|---:|---:|---:|---:|---:|
| `0 → 1` | `5,000,000` | `1` | `80%` | **`50.0%`** | `50.0%` | `1.6×` |
| `1 → 2` | `10,000,000` | `2` | `40%` | **`20.0%`** | `20.0%` | `2.0×` |
| `2 → 3` | `20,000,000` | `3` | `30%` | **`10.0%`** | `10.0%` | `3.0×` |
| `3 → 4` | `40,000,000` | `4` | `20%` | **`5.0%`** | `5.0%` | `4.0×` |
| `4 → 5` | `60,000,000` | `5` | `10%` | **`1.0%`** | `2.0%` | **`10.0×`!** |
| `5 → 6` | `90,000,000` | `6` | `5%` | **`0.7%`** | `1.0%` | `7.1×` |
| `6 → 7` | `120,000,000` | `7` | `3%` | **`0.5%`** | `1.0%` | `6.0×` |
| `7 → 8` | `200,000,000` | `8` | `2%` | **`0.1%`** | `0.5%` | **`20.0×`!** |
| `8 → 9` | `300,000,000` | `9` | `1%` | **`0.1%`** | `0.3%` | **`10.0×`!** |
| `9 → 12` *(khóa `MAX_STAR_ITEM = 9`)* | `0` *(lỗi!)* | `280 / 560 / 1,120 / 2,240` | `0%` | `0%` | `0.5/0.2/0.1/0.1%` | Chưa kích hoạt |

**Nâng Cấp Trang Bị (`NangCapVatPham.java` + `CombineSystem.java:257-347`):**

| Cấp hiện tại → Mới | Vàng | Đá nâng cấp (`type=14`) | Đá BV (`987`) | Tỉ lệ thật | Phạt thất bại hiện tại | Cờ khóa |
|---|---:|---:|---:|---:|---|---|
| `+0 → +1` | `10,000` | `3` | tùy chọn (`1`) | `80.0%` | Giữ cấp | — |
| `+1 → +2` | `70,000` | `7` | tùy chọn (`1`) | `50.0%` | Giữ cấp | — |
| `+2 → +3` | `300,000` | `11` | tùy chọn (`1`) | `20.0%` | **Rớt `+1`** (+`opt 209`) nếu không ĐBV | — |
| `+3 → +4` | `1,500,000` | `17` | tùy chọn (`1`) | `10.0%` | Giữ cấp | — |
| `+4 → +5` | `7,000,000` | `23` | tùy chọn (`1`) | `7.0%` | **Rớt `+3`** (+`opt 209`) nếu không ĐBV | — |
| `+5 → +6` | `23,000,000` | `35` | tùy chọn (`1`) | `5.0%` | Giữ cấp | — |
| `+6 → +7` | `100,000,000` | `50` | tùy chọn (`1`) | `1.0%` | **Rớt `+5`** (+`opt 209`) nếu không ĐBV | — |
| `+7 → +8` | `250,000,000` | `70` | tùy chọn (`1`) | `0.3%` | Giữ cấp *(mốc `THANH_DAP_DO_7`)* | — |
| `+8 → +9` | `500,000,000` | `100` | **Bắt buộc `1`** | `0.2%` | Giữ cấp (tiêu ĐBV) | — |
| **`+9 → +10`** | **`1,000,000,000`** | **`5 × 1960`** | **Bắt buộc `2`** | **`0.1%`** | Giữ cấp (tiêu `2` ĐBV + `5× 1960`) | **`FEATURE_UPGRADE_PLUS_10`** |

*(Ghi chú kinh tế `S2b`: ở `+9 → +10` tỉ lệ `0.1%` nghĩa là trung bình **1,000 lần đập = 1,000 tỷ vàng + 5,000 Đá `+10` + 2,000 ĐBV** — **không khả thi** ngay cả với Whale trong 90 ngày! Xem đề xuất Pity/Tỉ lệ calibrated ở Mục 3.2.)*

---

## 3. Đặc Tả Crafting UX 2.0 (`FEATURE_CRAFTING_2_0`, mặc định `false`)

> **Mục tiêu:** Zero-Rebuild (chỉ dùng `createOtherMenu`, NPC text color `|1|..|7|`, `sendEffectSuccessCombine`/`Fail`, và bảng SQL mới), **không khóa luồng game**, minh bạch 100% tỉ lệ, và cân chỉnh chi phí khớp chặt với mục tiêu **`S2b Calibrated` (`02_`: `D90` F2P `4.58B/50TV/1.18K Gem`, Dolphin `6.79B/96TV/3.28K Gem`, Whale `6.40B/356TV/20.5K Gem`)**.

### 3.1 Batch Pha Lê Hóa (`×10` / `×100` — Tự Dừng Theo Mục Tiêu Sao, Zero Thread Block)
1. **Xóa `getFakeRatio()`:** Hiển thị **duy nhất** `getRatio(star)` thực tế (đồng bộ 1 nguồn chân lý tại `CombineSystem.getRatioPhaLeHoa(star)`).
2. **Bảo vệ server khỏi vòng lặp vô hạn / thread block:**
   - Trần cứng `public static final int MAX_BATCH_ROLLS = 100;` (`n = Math.max(1, Math.min(n, MAX_BATCH_ROLLS))`).
   - Vòng lặp chạy thuần CPU in-memory (`100` lần `Util.isTrue()` mất `< 0.05 ms`, **0 `Thread.sleep`**, **0 JDBC call trong vòng lặp**).
   - Hợp nhất cooldown **`500 ms`** trên **`player.combineNew.lastTimeCombine`** (bỏ `player.idMark.lastTimeCombine`) và guard tái nhập `AtomicBoolean` per-player (`player.combineNew.inProgress`).
3. **Auto-Stop thông minh (menu 0-rebuild qua nút Bà Hạt Mít):**
   - `targetStar = Math.min(star + 1, CombineService.MAX_STAR_ITEM)` (mặc định dừng ngay khi tăng +1 sao, **hoặc** tùy chọn *"Auto tới 7 sao / 8 sao"* khi người chơi chọn preset trong menu!).
   - Dừng ngay lập tức khi: (a) đạt `targetStar`, (b) `gold < nextGold` hoặc `gem < nextGem`, (c) item không còn trong `itemsBag` (chống race khi move item giữa chừng), (d) `i >= MAX_BATCH_ROLLS`.
4. **Tính tiền chính xác mỗi vòng lặp:** Luôn gọi `getGoldPhaLeHoa(curStar)` & `getGemPhaLeHoa(curStar)` **trước** khi kiểm tra & trừ tiền (dùng `player.inventory.subGold(long)` / `player.inventory.subGem(int)` thay vì `-=` trực tiếp!).
5. **Tổng kết 1 thông báo gọn (giảm spam packet):** Gửi **1** `sendItemBags`, **1** `sendMoney`, **1** `npcChat` báo: *"Đã thử `k/n` lần — Tiêu `X` vàng, `Y` ngọc — Kết quả: `sao mới` sao!"*

### 3.2 Bùa Bảo Vệ & Cân Chỉnh Nâng Cấp `+7 → +10` (`S2b Calibrated`)
- **Vấn đề hiện tại:** Tỉ lệ `+7/+8/+9 → +8/+9/+10` là `0.3% / 0.2% / 0.1%` làm tiêu hao `250B / 500B / 1,000B` vàng trung bình — vượt xa thanh khoản `S2b` toàn server (`805B` tổng @ D90!).
- **Đề xuất Calibration khi bật `FEATURE_CRAFTING_2_0` (chỉ áp dụng `+7..+10`, không phá trải nghiệm `+0..+6`):**

| Bước | Đá nâng cấp | Đá BV / Bùa Bảo Vệ (`987`) | Vàng / lần | Tỉ lệ khuyến nghị (`S2b`) | Pity bảo đảm (soft→hard) | Kỳ vọng chi phí / món |
|---|---|---|---|---:|---:|---|
| **`+6 → +7`** | `50` ĐNC | Tùy chọn `1` ĐBV (khóa rớt `+5` & `opt 209`) | `100M` | `3.0%` *(cũ `1.0%`)* | `45` lần | `~3.3B` vàng *(Dolphin đạt dễ)* |
| **`+7 → +8`** | `70` ĐNC | Tùy chọn `1` ĐBV (`+1` TV nếu chọn *Bùa An Toàn* giữ dòng `opt 209`) | `200M` | `2.0%` *(cũ `0.3%`)* | `65` lần | `~10.0B` vàng *(mục tiêu mid-season)* |
| **`+8 → +9`** | `100` ĐNC | Bắt buộc **`1` ĐBV** (`987`) | `350M` | `1.5%` *(cũ `0.2%`)* | `90` lần | `~23.3B` vàng *(mục tiêu late-season)* |
| **`+9 → +10`** | **`5 × 1960`** | Bắt buộc **`2` ĐBV** (`987`) + **`1` TV (`457`)** *(sink TV sạch!)* | `500M` | **`1.0%`** *(cũ `0.1%`)* | **`120` lần** *(trần `60B` vàng + `120` TV + `600×1960`)* | Whale end-of-season target (1 món tiêu biểu) |

- **Lưu trữ Pity nâng cấp:** Lưu theo `(player_id, equip_slot_type)` hoặc trên bảng mới `crafting_pity_state` (tránh nhồi thêm `itemOption` làm phình JSON `itemsBag`!). Reset `miss_count = 0` khi lên cấp thành công.
- **Tài nguyên bảo vệ Zero-Rebuild:** Tái dùng `Đá bảo vệ (987)` hiện có (không cần icon mới); `Bùa Bảo Vệ` mở rộng chỉ là chế độ *"Giữ không tăng `opt 209`"* bằng `987` + phí TV nhỏ (`1–2` TV/lần).
- **Bảo toàn số nguyên:** Sửa `TD-13` trong `NangCapVatPham.java`:
  ```java
  long delta = Math.max(1L, (long) option.param * 10L / 100L);
  option.param = (int) Math.min(Integer.MAX_VALUE, (long) option.param + delta);
  ```

### 3.3 Khóa Dòng & Reroll Sink cho BT4 (`1932`) & Phụ Kiện Endgame
Sửa dứt điểm 4 lỗi của `NangChiSoBongTai4.java` và mở rộng cơ chế **Option Lock & Reroll 2.0**:
1. **Bảo vệ vật phẩm Khóa (`1932`):** Chỉ trừ `1× 1932` **sau khi** validate đủ `hon`, `da`, `gem` VÀ **chỉ tiêu hao khi roll thành công** (hoặc hoàn trả `100%` nếu fail `65%` — tăng mạnh sự hài lòng của người chơi mà vẫn giữ sink `Gem + Hồn BT + Đá xanh lam`).
2. **Chọn dòng khóa thông minh (không lấy `op.param` thô!):**
   - Trong `NangChiSoBongTai4.java:96-100`, ưu tiên khóa dòng **giá trị cao nhất theo trọng số `OPTION_PRIORITY`** (VD: `opt 50` SĐ% và `opt 5` STCM% × `1.5`, `opt 14` Crit% × `1.4`, `opt 77/103` HP/KI% × `1.2`, `opt 94` Giáp% × `1.0`, `opt 80/81` hồi HP/KI × `0.6`) — **hoặc** cho menu Zero-Rebuild `createOtherMenu` hiển thị danh sách dòng hiện tại để người chơi **bấm chọn đúng dòng muốn khóa** (tối ưu nhất!).
3. **Chống trùng `optionId` khi roll:** Lấy mẫu không hoàn lại (`List<Byte> pool` → `remove(idx)`) để BT4 (`2–3` dòng) không bao giờ ra 2 dòng giống hệt.
4. **Bảo toàn `opt 30` (Không thể giao dịch):** Lưu cờ `boolean hadOpt30 = bongTai.isHaveOption(30);` trước `clear()`, gắn lại sau khi roll!
5. **Mở rộng Reroll Sink cho Phụ Kiện Endgame (`S2b Tuned`):**

| Phụ kiện | Vật phẩm khóa | Chi phí mỗi lần Reroll | Tỉ lệ thành công | Sink mục tiêu |
|---|---|---|---:|---|
| **BT2 (`921`)** | Không / `100` ngọc (tùy chọn) | `500` ngọc + `100` Hồn BT (`934`) + `1` Đá (`935`) | `45%` | Mid-game gem sink |
| **BT3 (`1819`)** | `1× 1932` *(hoặc `500` ngọc)* | `1,000` ngọc + `99` Hồn BT (`934`) + `2` Đá (`935`) | `40%` *(cũ `30%`)* | Dolphin gem/material sink |
| **BT4 (`1930`)** | **`1× 1932`** *(giữ dòng chọn)* | `2,000` ngọc + `99` Hồn BT (`934`) + `2` Đá (`935`) + `200M` vàng | `40%` *(cũ `35%`)* | Whale gem/gold/BT4 sink |
| **Cổ vật Đệ tử 2.0 (`1924–1929`, `02_`)** | `1× 1932` | `1,000` ngọc + `1` TV (`457`) + `200M` vàng | `50%` | Endgame TV/gem sink (opt max `+15% HP/KI/SĐ, +5% crit`) |

### 3.4 Bậc Thang Trang Bị Endgame Hoàn Chỉnh (Complete Gear Ladder)

```mermaid
flowchart LR
    S["Starter (0-200M SM)"] --> TL["Đồ Thần Linh (TL)"]
    TL --> HD["Đồ Hủy Diệt (HĐ)"]
    HD --> TS["Thiên Sứ (1048–1062)"]
    TS --> DTS["Đại Thiên Sứ (1940–1959, +15% chỉ số)"]

    S -.-> SKH["SKH Classic (TD/NM/XD)"]
    SKH -.-> THD["Set Thần Hủy Diệt (251–254)"]
    THD -.-> BOSS["Boss Endgame / Tháp / Bang Hội"]
    DTS --> BOSS

    BT1["BT1 (454)"] --> BT2["BT2 (921)"] --> BT3["BT3 (1819)"] --> BT4["BT4 (1930–1932, fusion=11)"]
    BT4 --> BOSS

    U0["Cường hóa +0..+6"] --> U7["+7..+9 (ĐBV 987)"] --> U10["+10 (5× 1960 + 2× 987)"]
    SPL["Sao Pha Lê 0..7"] --> SPL9["Cường hóa lỗ 8–9 (Hematite 1423 + Dùi đục 1438)"]
```

| Tầng | Trang bị / ID | Điều kiện & Cách chế tạo | Cờ khóa / Trạng thái DB | Vai trò trong Meta (`02_` / `15_`) |
|---|---|---|---|---|
| **T1 — Starter** | Đồ thường 3 hành tinh | Shop NPC, quái cơ bản | Live | Làm quen, lên `1.5B` SM |
| **T2 — Đồ Thần Linh** | Set TL (`gender 0/1/2`) | Boss/phó bản Cold/Tương Lai (`Mob.java`) | Live (`PHAN_RA_DO_THAN_LINH 514` **chưa nối dây**) | Mở khóa nhiệm vụ & farm map SKH |
| **T3 — Đồ Hủy Diệt** | Set HĐ (`opt 21=80`) | Đổi NPC Bill / Sự kiện | Live | Nguyên liệu đầu vào bắt buộc cho **Thiên Sứ (`CheTaoTS`)** |
| **T4 — Thiên Sứ** | **`1048–1062`** (15 món: 3 tộc × 5 slot) | Whis (`515`): `1` HĐ + `99` Mảnh TS + `500M` vàng *(sửa `TD-03/31` + `qty >= 5→99`!)* | Live (đang lỗi `opt 15`, `tilemacdinh=100`) | Gear chính mid/late endgame |
| **T5 — Đại Thiên Sứ** | **`1940–1954`** (15 món) + Mảnh **`1955–1959`** | Whis (`460`): `1` TS + `999` Mảnh ĐTS cùng loại + `10` TV (`457`) → **`+15%` chỉ số**, gắn `opt 30` | **`FEATURE_DAI_THIEN_SU = false`** · DB `1940–1959` **trống** (chạy `sprint5`!) | Đỉnh bậc thang chỉ số cơ bản (cap `Integer.MAX_VALUE`) |
| **Song hành A — SKH / THD** | SKH Classic + **`Set Thần Hủy Diệt (251–254)`** | `OpenSKH` + `skh_pity_tracker` (`02_`: `Pity 25` hoặc `Pity 15 + Đổi mảnh 25:1`) | Live (cần fix `randTemp` `4.11×` + `Mob` `(int)` truncation!) | **THD 5p:** xuyên `50%` khiên Boss, phá khiên `×2`, `+35%` ST Boss (`15_`) |
| **Song hành B — Bông Tai Porata** | **`454 → 921 → 1819 → 1930`** (`1931` mảnh, `1932` khóa) | Bà Hạt Mít (`511→455→458`, mở dòng `517→457→459`) | **`FEATURE_BT4 = false`** · DB `1930–1932` **trống** · Bắt buộc **`HOP_THE_PORATA4 = 11`** (tránh `Gogeta = 10`!) | Chỉ số cộng thêm hợp thể + kích hoạt cùng **Đệ tử 2.0 (`02_`)** |
| **Song hành C — Cường Hóa & SPL** | `+0..+9 →` **`+10 (1960)`** · SPL `0..9` (`228`) | Bà Hạt Mít (`510`, `501`, `500`, `102`) | **`FEATURE_UPGRADE_PLUS_10 = false`** · `1960` đã có tên DB | Multiplier cuối cùng (`+10%`/cấp, SPL cường hóa lỗ 8–9) |

---

## 4. Hàng Rào Zero-Rebuild, Chống Dupe & Checklist `vsItem`

### 4.1 Mẫu Giao Dịch Nguyên Tử Chuẩn (Atomic Pre-Validation Pattern)
Mọi handler trong `src/combine/` (đặc biệt sau khi mở `FEATURE_CRAFTING_2_0`) **bắt buộc** tuân theo đúng **7 bước**:

```java
// 1. Cooldown + Re-entrancy lock (hợp nhất về combineNew, KHÔNG dùng song song idMark!)
if (!player.combineNew.tryAcquire(500L)) return;
try {
    // 2. Re-validate FEATURE_* + itemsCombine size + ownership trong itemsBag (không tin cache!)
    if (!FeatureGuard.isEnabled(type) || !validateInputsStillInBag(player)) return;
    // 3. Bag-space check kể cả input stackable!
    int emptyNeed = calcRequiredEmptySlots(inputs, expectedOutputs);
    if (InventoryService.gI().getCountEmptyBag(player) < emptyNeed) {
        Service.gI().sendThongBao(player, "Cần ít nhất " + emptyNeed + " ô trống hành trang!");
        return;
    }
    // 4. Kiểm tra tiền tệ bằng long (CHẶN âm vàng/ngọc/ruby!)
    if (player.inventory.gold < goldCost || player.inventory.getGem() < gemCost) return;
    // 5. Tạo item kết quả trước & kiểm tra null/cap Integer.MAX_VALUE (nếu thành công)
    Item reward = buildRewardSafely(...);
    // 6. Trừ tiền & nguyên liệu (dùng subGold/subGem/subQuantityItemsBag có guard >= 0) -> addItemBag (check boolean!)
    //    Nếu addItemBag trả false -> hoàn tác gold/gem/item và ghi ERROR log!
    // 7. Ghi biên lai bất biến (crafting_receipt_log) -> sendItemBags + sendMoney + reOpenItemCombine
} finally {
    player.combineNew.release();
}
```

### 4.2 Công Thức Kiểm Tra Ô Trống Hành Trang (`calcRequiredEmptySlots`)
- **Sai lầm phổ biến** (gặp ở `TaiTaoCapsuleKichHoat`, `NangCapSaoPhaLe`, `LamPhepNhapDa`, `NangCapBongTai4`): giả định *"tiêu 1 món là trống 1 ô"*.
- **Quy tắc chuẩn:** Chỉ tính ô được giải phóng nếu **mọi** stack nguyên liệu **bị trừ về đúng `0`** (`item.quantity == consumeQty`) **và** là slot riêng biệt; mọi input còn dư (`quantity > consumeQty`) giải phóng **`0` ô**! An toàn nhất: luôn yêu cầu **`getCountEmptyBag(player) >= 1`** cho mọi công thức tạo item mới (`addItemBag`).

### 4.3 Schema Nhật Ký Biên Lai Bất Biến (`crafting_receipt_log`, `InnoDB`)

```sql
CREATE TABLE IF NOT EXISTS `crafting_receipt_log` (
  `receipt_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `idempotency_key` VARCHAR(64) NOT NULL COMMENT 'playerId:combineType:seqMs',
  `player_id` BIGINT NOT NULL,
  `combine_type` INT NOT NULL,
  `batch_count` SMALLINT NOT NULL DEFAULT 1,
  `gold_spent` BIGINT NOT NULL DEFAULT 0,
  `gem_spent` INT NOT NULL DEFAULT 0,
  `tv_spent` INT NOT NULL DEFAULT 0,
  `input_snapshot` JSON NOT NULL,
  `output_snapshot` JSON NULL,
  `result_status` ENUM('SUCCESS','FAIL','ROLLBACK') NOT NULL,
  `created_at` BIGINT NOT NULL,
  PRIMARY KEY (`receipt_id`),
  UNIQUE KEY `uq_idemp` (`idempotency_key`),
  KEY `idx_player_time` (`player_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `crafting_pity_state` (
  `player_id` BIGINT NOT NULL,
  `system_key` VARCHAR(32) NOT NULL COMMENT 'UPG_7|UPG_8|UPG_9|UPG_10|SPL_7|SPL_8|BT4',
  `miss_count` INT NOT NULL DEFAULT 0,
  `total_attempts` INT NOT NULL DEFAULT 0,
  `updated_at` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`player_id`, `system_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

- **Chống dupe/double-click/replay:** `idempotency_key` duy nhất; chỉ ghi DB **bất đồng bộ theo batch queue** (không chặn thread socket game!) cho các công thức thông thường, và **ghi đồng bộ** cho giao dịch giá trị cao (`+9/+10`, `BT4`, `ĐTS`, `Chuyển hóa`, `Tái tạo Capsule SKH`).
- **Tích hợp `02_`:** Tuân thủ nghiêm trần vàng `Inventory.LIMIT_GOLD` (`200B`), `long` math chống tràn `int` (`TD-13`, `TD-40`), và gắn `opt 30` cho vật phẩm ĐTS/Chợ Đen.

### 4.4 Checklist `DataGame.vsItem` Bump & Thứ Tự Rollout An Toàn

Hiện tại `src/data/DataGame.java:34` đặt **`public static byte vsItem = 17;`**. Bắt buộc bump **`17 → 18`** (chỉ tăng khi đã xong SQL + restart/reload `ItemData`) nếu thực hiện **bất kỳ** thay đổi nào sau:
- [ ] Chạy mục 3 `scripts/sprint5_expansion_all.sql` khôi phục `item_template 1896–1898, 1930–1932, 1940–1959` (hiện đang trống `type=75, name=''`).
- [ ] Cập nhật bất kỳ dòng `NAME` nào trong `item_option_template` (VD: sửa mô tả `opt 234` Gohan `"+50% may mắn"`, hoặc tái sử dụng slot `39` / `172` — *`opt 66` có 30 dòng `item_shop_option` (`param=0`, `#198`), đã loại khỏi `draft_sprint8`*).
- [ ] Thêm `item_template` mới (`1921–1929` Chợ Đen / Đệ tử 2.0 từ `02_`, `1980–1983` Newbie từ `12_`).
- [ ] **Kiểm chứng bắt buộc sau bump:** Xóa cache Client test (`Unity`/`J2ME`), đăng nhập mới, xác nhận gói `cmd -28` tải `vsItem = 18` thành công, hiển thị đúng tên & icon `1930–1932`, `1940–1959`, `1960` và không tràn byte `optionTemplate.id` (`<= 255`!).

**Lộ trình triển khai 4 Wave:**
1. **Wave 0 (Hotfix khẩn cấp):** `TD-01`, `TD-02`, `TD-03`, `TD-12`, `TD-13`, `TD-31`, `TD-32`, `TD-33`, `TD-36`, `CheTaoTS` (`qty >= 5 → 99`), hợp nhất cooldown `combineNew` + chặn `n <= 100` ở `PhaLeHoaTrangBi` + bỏ `getFakeRatio()`.
2. **Wave 1 (Option & Balance Sync):** Đảo `155`/`156`, nối `tlGold`/`154`/`112`/`204`/`206`/`207`, sửa `Nail`/`Pikkoro`/`Kaio`/`Gohan`/`tlSexyDame` theo `02_` & `15_`, sửa `(int)` truncation `Mob.java`, dọn hoặc nối `LAM_PHEP_NHAP_DA (512)` & `PHAN_RA_DO_THAN_LINH (514)`.
3. **Wave 2 (Sprint 5 Activation + `vsItem=18`):** Khôi phục SQL `1930–1959`, nối `HOP_THE_PORATA4 = 11`, sửa 4 lỗi `NangChiSoBongTai4`, bump `vsItem 17 → 18`, bật lần lượt `FEATURE_BT4` → `FEATURE_DAI_THIEN_SU` → `FEATURE_UPGRADE_PLUS_10`.
4. **Wave 3 (`FEATURE_CRAFTING_2_0`):** Triển khai `crafting_receipt_log` + `crafting_pity_state`, mở Batch Pha Lê Hóa auto-stop, Bùa Bảo Vệ & tỉ lệ `+7..+10` calibrated `S2b`, Option Lock theo lựa chọn người chơi cho `BT3`/`BT4`/Cổ vật Đệ tử 2.0.
