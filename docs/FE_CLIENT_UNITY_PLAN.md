# Kế Hoạch Triển Khai FE / Client Unity (`origin/client-unity` @ `e4fb40a9b`)

> **Phạm vi kiểm toán:** Đọc **chỉ đọc (READ-ONLY)** commit `e4fb40a9b` (`origin/client-unity`), đối chiếu trực tiếp với Java Backend `main` / `bb40aeabc` và thư mục `web/` hiện tại.
> **Mục tiêu:** Cung cấp đánh giá chính xác khả năng đáp ứng của `client-unity` và lộ trình **P0 / P1 / P2** cụ thể cho Dev FE/Client Unity.

---

## Phần A — Đánh giá khả năng đáp ứng hiện tại của `client-unity` (`e4fb40a9b`)

### Bảng tổng hợp đối chiếu Sprint 1 & Sprint 2

| Hạng mục kiểm tra | Trạng thái | File & Dòng code trên `e4fb40a9b` | Đánh giá chi tiết |
|---|---|---|---|
| **1. Sức mạnh 120 tỷ (`long`) & định dạng số** | `PARTIAL` | `Char.cs:72, 110, 140, 142, 150, 1025-1029, 1270-1294`; `NinjaUtil.cs:126-143`; `mSystem.cs:180-220`; `GameScr.cs:1200-1208`; `Panel.cs:1450, 5432, 5608-5618, 5832-5833`; `Controller.cs:185-186, 1103, 3959, 4809-4813, 5021`; `Message.cs:47-50` | `cPower`, `cTiemNang`, `GameScr.exps` đều là `long`, đọc `readLong()` và `NinjaUtil.getMoneys(long)` / `mSystem.numberTostring(long)` xử lý tốt 120 tỷ. **Lưu ý:** `GameScr.getMaxExp` (dòng `1205`) ép `(int)exps[i]` dễ tràn; `cHP/cMP/cDamFull/cHPGoc/cMPGoc/cDamGoc` đang là `int` (`readInt3Byte()` ở `Message.cs:49` thực chất gọi `dis.readInt()`, max ~2,14 tỷ); vài chỗ trên `Panel.cs` in raw `cPower` / `cDamFull` / `HP` / `MP` không format dấu chấm. |
| **2. Hành trang Đệ tử 9 ô (`itemsBody` slot 7 & 8 — VIP / Đệ Black Goku)** | `PARTIAL` | `Controller.cs:141-177, 206-220`; `Panel.cs:3033-3035, 3727-3847, 5426-5456, 6472-6488` | **Mảng động hoàn toàn:** `Controller.cs:143` cấp phát `new Item[num26]`, `Panel.paintPetInventory` lặp `arrItemBody.Length + arrPetSkill.Length`, `doFirePetMain` kiểm tra `arrItemBody.Length - 1` → **hiển thị và thao tác tốt ô 7 & 8**. **Tồn đọng:** (1) `Controller.cs:206-220` đang comment khối tự mở `setTypePetMain()`, cần test lại UX mở tab Đệ; (2) `Panel.cs:5438, 5454` bị **đảo tham số `X` vào trục Y** trong `g.setClip(100, X + 41, num, 20)` và `g.setClip(95, X + 19, num, 20)` làm lệch/cắt thanh thể lực. |
| **3. UI 5 Kỹ năng Đệ tử (`arrPetSkill`)** | `PASS` | `Controller.cs:192-205`; `Panel.cs:3034-3035, 3728-3733, 3829-3844` | Đọc động `new Skill[msg.reader().readByte()]`. Nếu `skillId == -1` thì đọc chuỗi `moreInfo` (mô tả khóa ô 5 `"Cần đạt sức mạnh 40tỷ để mở"` / `"Không thể mở kỹ năng này"`) và vẽ icon khóa `GameScr.efs[98]`. **Cảnh báo phía Java BE:** `src/services/Service.java:1613` đang hardcode `writeByte(5)` nhưng vòng lặp chạy theo `sizeSkill` → cần BE sửa thành `writeByte(sizeSkill)` để tránh lỗi EOF với đệ cũ 4 skill. |
| **4. Option `72` nâng cấp `+10` (chữ, nền ô, tia chạy viền)** | `PARTIAL` | `Panel.cs:740-753, 1376-1377, 2055-2061, 2074-2075, 3539-3540, 3754-3756, 3774-3775, 4202-4204, 4217-4218, 4763-4765, 4778-4779, 5017-5018, 5116-5118, 5136-5137, 9223-9318, 9397-9404`; `Item.cs:207-214, 241-293`; `ChatPopup.cs:79` | Tên `[+10]` hiển thị đầy đủ; màu nền ô đồ `GetColor_Item_Upgrade(10)` trả về `1` → `GetColor_ItemBg(1) = 2786816` (xanh lá đậm). **Thiếu:** (1) `Panel.paintOptSlotItem` (`Panel.cs:9397-9404`) chỉ vẽ tia sáng chạy viền cho **Option `102`** (số sao pha lê > `ChatPopup.numSlot = 7`), **chưa vẽ** cho Option `72`; (2) `Item.paintUpgradeEffect` (`Item.cs:245, 283`) gộp `+10` chung nhóm cam `num3 = 2` (`+8..+11`) và **loại trừ `upgrade != 10`** nên mất tia chạy thứ 4 (kém nổi bật hơn cả `+7`). |
| **5. Xmap Sprint 1 + 2 (`145, 153, 154, 155, 165, 166, 183–185`)** | `MISSING` | `Resources/TextData/LinkMapsXmap.bytes`; `AutoLinkMapsWaypoint.bytes`; `GroupMapsXmap.bytes`; `Mod/Xmap/XmapData.cs:13-15, 107, 162, 258` | Chỉ mới có `154 ↔ 155` (qua Ôsin `44` từ map `50`) trong `LinkMapsXmap.bytes`. **Thiếu hoàn toàn** `145` (Võ Đài Siêu Cấp), `153` (Lãnh địa Bang Hội), `165` (Sa mạc hoang vu), `166` (Phòng thí nghiệm Myuu), `183, 184, 185` (Thành cổ 1/2/Đấu trường) ở cả `LinkMapsXmap.bytes` lẫn `AutoLinkMapsWaypoint.bytes`, và thiếu tất cả trong `GroupMapsXmap.bytes`. |
| **6. Tải động `item_template`, `part`, `icon`, `effect`** | `PASS` | `Controller.cs:2338-2372, 4133-4146, 4768-4795, 4858-4861, 5595-5709`; `SmallImage.cs:142-209`; `Service.cs:1668-1740, 2190` | Hỗ trợ đầy đủ: `item_template`/`item_option_template` (`case -28` sub `8`, lưu RMS `NRitem0..2, NRitem100, NRitem101`); `part` (`NR_part` trong `createData`, đọc ở `GameScr.readPart()`); `icon` (`case -67`, lưu `zoomLevel + "Small" + id`); `effect` (`case -66`). |
| **7. Tải động `tile_map_data` (map mới Sprint 1 + 2)** | `PASS` | `Controller.cs:3137-3146, 4862-4903`; `TileMap.cs:616-628`; `Service.cs:1932`; `Resources/mymap/` (**0 file**) | `Resources/mymap/` không chứa file map nhúng cứng nên 100% map tự bắt exception ở `loadMapFromResource` → gọi `Service.gI().requestMaptemplate(TileMap.mapID)` → nhận `case -28` sub `10` từ Java `DataGame.sendMapTemp`. Hoạt động tốt cho `145, 153, 154, 155, 165, 166, 183–185` mà không cần nhúng map cứng. |
| **8. Dữ liệu Danh hiệu (`data_badges`)** | `MISSING` | `Controller.cs`; `Assets.src.f/Controller2.cs`; `GameScr.cs` | Không tồn tại handler packet, model hay renderer cho `data_badges` / vòng danh hiệu trên Client. (Chờ triển khai ở P1/P2 khi Server đẩy protocol danh hiệu). |
| **9. `cmd 120` — Link web động & đồng bộ Boss live (`bb40aeabc`)** | `PASS` | `Mod/DynamicLinkManager.cs:1-177`; `Mod/Boss.cs:96-140`; `Mod/ModMenu/CyberModUI.cs:640, 675, 760, 1677-1681, 1805, 1880-1897, 1994`; `Controller.cs:123-125` | **Khớp 100% từng byte** với Java BE (`src/server/Controller.java:695-714`, `src/server/ServerManager.java:293-367`): `sub 1` (`UTF url`, `bool isAdmin`), `sub 2` (`UTF url`, chỉ Admin), `sub 3` (`short count`, lặp `UTF name`, `UTF mapName`, `short mapId`, `byte zoneId` — Admin nhận khu thật, player thường nhận `-1`). Nút "Làm mới" & "Đổi link (ADM)" đã nối dây đầy đủ. |
| **10. `ServerEndpointConfig` & đồng bộ route `web/`** | `PARTIAL` | `Mod/ServerEndpointConfig.cs:8-25`; `ServerListScreen.cs`; `Mod/DynamicLinkManager.cs:45-51` | Client `PROD_BUILD` gọi `https://trathutuoitho.online/mod/server_extra.php` (Local gọi `http://127.0.0.1/mod/server_extra.php`) và nối `/matkhau` cho hướng dẫn quên mật khẩu. **Phát hiện lệch với `web/`:** Repo `d:\Game\SRCGAME\web\` hiện **CHƯA có** `web/mod/server_extra.php` và **CHƯA có** route `/matkhau` (sẽ trả HTTP 404 khi gọi lấy host phụ hoặc bấm quên mật khẩu). |
| **11. Hook sẵn cho P1/P2 (Aura, Bóng mờ, PetFollow, Scale)** | `PARTIAL` | `Char.cs:28-36, 1143-1149, 1701-1719, 3312-3315, 4739-4796, 4826, 4888, 5406` | Đã có sẵn `idAuraEff` (`paintAuraBehind/Front`), `petFollow` (`PetFollow.cs`), `shadowX/Y/Life` (mới chỉ 1 bóng đơn cố định frame `25`/`7`). **Chưa có** hàng đợi multi-afterimage, đổi màu Aura theo cấp thẻ Radar, và biến/ma trận scale thu nhỏ nhân vật. |

---

## Phần B — Kế hoạch triển khai cho Dev FE Client (`client-unity`) theo 3 giai đoạn

> Đường dẫn gốc C#: `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/`
> Đường dẫn gốc TextData: `GameProject/DragonBoy/Assets/Resources/TextData/`

---

### Giai đoạn P0 — Làm ngay để khớp 100% Server Sprint 1 + Sprint 2

#### 1. Bổ sung Xmap cho các map Sprint 1 & Sprint 2
Cập nhật 3 file dưới `GameProject/DragonBoy/Assets/Resources/TextData/`:

**a) `LinkMapsXmap.bytes`** (định dạng `<mapFrom> <mapTo> 1 <npcId> <indexMenu> [indexSubMenu]`):
> *Lưu ý dev Client kiểm tra lại `indexMenu` thực tế trên `GokuSSJ.java`, `DrMyuu.java`, `GiuMaDauBo` / NPC vào `153`, `183–185` trước khi đóng bản release:*
```text
# Làng Aru (0) -> Võ Đài Siêu Cấp (145) qua GokuSSJ (NPC 60)
	0 145 1 60 0

# Vách núi đen (20) <-> Phòng thí nghiệm Myuu (166) qua Dr. Myuu (NPC 83)
	20 166 1 83 0
	166 20 1 83 0

# Lãnh địa Bang Hội (153) <-> chuỗi Giải cứu Mị Nương (183 -> 184 -> 185) qua NPC 47 (GiuMaDauBo)
# (Cần đối chiếu index menu chính xác khi S2-1 hoàn tất bên Server)
	153 183 1 47 0

# Sa mạc hoang vu (165) — xác nhận NPC/waypoint nguồn nối vào 165 (hiện MapService.isMapCadic(165) == true)
```

**b) `AutoLinkMapsWaypoint.bytes`**:
```text
# Giải cứu Mị Nương (Thành cổ 1 -> Thành cổ 2 -> Đấu trường)
	183 184 185

# Nếu 165 nối bằng waypoint từ chuỗi tương lai/khác, bổ sung cặp map liền kề tại đây.
```

**c) `GroupMapsXmap.bytes`**:
```text
Thần Hủy Diệt|God of Destruction
	154 155 145
Phòng TN & Bang Hội|Lab & Clan
	166 165 153 183 184 185
```

- **Kiểm tra thêm `Mod/Xmap/XmapData.cs:107, 121, 162, 169, 258, 283`:** đảm bảo luôn đọc đúng từ `Resources/TextData/*.bytes` trên bản build (không chỉ fallback `.txt` khi test Editor).

#### 2. Vá lỗi tràn số, format hiển thị 120B & UI Đệ tử
- `GameScr.cs:1200-1208` (`getMaxExp`): đổi kiểu trả về và biến `num` từ `int` → **`long`** (tránh tràn `(int)exps[i]` khi tổng vượt 2,14 tỷ).
- `Panel.cs:1450`: đổi `Char.myCharz().cPower` → `NinjaUtil.getMoneys(Char.myCharz().cPower)`.
- `Panel.cs:5432`: đổi `Char.myPetz().cDamFull` → `NinjaUtil.getMoneys(Char.myPetz().cDamFull)`.
- `Panel.cs:5608-5618` & `5832-5833`: cân nhắc format `cHP`, `cHPFull`, `cMP`, `cMPFull`, `cDamFull` bằng `NinjaUtil.getMoneys(...)` để dễ đọc khi chỉ số hàng chục triệu.
- `Panel.cs:5438` & `5454`: **sửa bug tọa độ clip bị đảo X/Y**:
  - `g.setClip(100, X + 41, num, 20);` → `g.setClip(X + 100, 41, num, 20);`
  - `g.setClip(95, X + 19, num, 20);` → `g.setClip(X + 95, 19, num, 20);`
- `Controller.cs:206-220`: test thực tế khi mở Panel Đệ tử (từ menu nhân vật → `Service.gI().petInfo()` ở `Panel.cs:7053`). Nếu UI không tự refresh khi Server đẩy `-107` cho Đệ 9 ô / 5 skill, bật lại đoạn mở `panel2` / `setTypePetMain()` có guard null.
- **Lưu ý phối hợp Java BE:** nhắc team BE sửa `src/services/Service.java:1613` từ `msg.writer().writeByte(5);` → `msg.writer().writeByte(sizeSkill);` (để đệ cũ 4 skill không gây lỗi EOF ở `Controller.cs:192-205`).
- *(Ghi chú tương lai)*: `Message.cs:47-50` (`readInt3Byte()`) đang đọc 4-byte `int`. Nếu tương lai HP/KI/SĐ vượt `2.147.483.647`, cần nâng đồng bộ Java `writeLong` + C# `readLong` và đổi field `cHP/cMP/cDamFull` sang `long`.

#### 3. Căn chỉnh `ServerEndpointConfig`, `web/` & kiểm chứng `cmd 120`
- **Tạo hoặc cấu hình phía `web/`** (không tự ý sửa từ phía client):
  - Bổ sung `/mod/server_extra.php` trả chuỗi list server đúng định dạng `ServerListScreen.smartPhoneVN` (phục vụ `ServerEndpointConfig.cs:14, 21`).
  - Bổ sung route `/matkhau` (hoặc sửa lại redirect trong `.htaccess` / `DynamicLinkManager.cs:45` trỏ tới trang đổi/quên mật khẩu thực tế trên web).
- **Xác minh `cmd 120` trên môi trường Live JDK 17 (`bb40aeabc`):**
  - Test đăng nhập tài khoản thường: nhận `sub 1` (`isAdmin = false`), không thấy nút `"Đổi link (ADM)"` ở `CyberModUI.cs:1890`, Boss sync `sub 3` trả `zoneId = -1`.
  - Test đăng nhập tài khoản Admin: nhận `sub 1` (`isAdmin = true`), bấm `"Đổi link (ADM)"` gửi `sub 2` lưu thành công vào `Config.properties`, bấm `"Làm mới"` trong tab Săn Boss (`CyberModUI.cs:1679`) thấy đúng `zoneId` thật.

#### Checklist P0
- [ ] Cập nhật `LinkMapsXmap.bytes`, `AutoLinkMapsWaypoint.bytes`, `GroupMapsXmap.bytes` cho `145, 153, 154, 155, 165, 166, 183–185`.
- [ ] Xác minh chính xác `indexMenu` của NPC `60` (GokuSSJ), `83` (Dr. Myuu), `47` (GiuMaDauBo) với team BE.
- [ ] Sửa `(int)exps[i]` → `long` trong `GameScr.cs:1205`.
- [ ] Sửa lỗi đảo `X`/`Y` trong `g.setClip(...)` ở `Panel.cs:5438, 5454`.
- [ ] Format `NinjaUtil.getMoneys(...)` cho các dòng stat thô trên `Panel.cs:1450, 5432, 5608-5618, 5832-5833`.
- [ ] Kiểm thử thực tế Đệ Black Goku (`typePet = 5`): 9 ô đồ (gồm ô 7 & 8) + 5 kỹ năng + `Controller.cs:206-220`.
- [ ] Xác nhận BE vá `Service.java:1613` (`writeByte(sizeSkill)`).
- [ ] Xác nhận team Web bổ sung `/mod/server_extra.php` và `/matkhau` (hoặc cập nhật URL đích tương ứng trong `ServerEndpointConfig.cs` / `DynamicLinkManager.cs`).
- [ ] Smoke test `cmd 120` sub `1 / 2 / 3` với Server JDK 17 (`bb40aeabc`) cho cả acc thường và acc Admin.

---

### Giai đoạn P1 — Hiệu ứng & Asset mở khóa tính năng mới

#### 1. Viền / hiệu ứng phát sáng ô đồ `+10` (Option `72`)
- `Panel.cs:9397-9404` (`paintOptSlotItem`): mở rộng thêm nhánh vẽ tia viền cho `idOpt == 72 && param >= 10` (hoặc tách helper `paintPlus10Glow`) — không chỉ giới hạn ở `idOpt == 102`.
- `Item.cs:207-214, 241-293` (`paintUpgradeEffect`):
  - Tách bảng màu riêng cho `upgrade == 10` (ví dụ đỏ-vàng kim/lục bảo phát sáng) thay vì gộp `num3 = 2` chung với `+8/+9/+11`.
  - Bỏ điều kiện loại trừ `upgrade != 10` ở `Item.cs:283` để `+10` có đủ 4 tia sáng chạy viền.
- Phối hợp asset: icon **Đá cấp 10** (tự tải qua `case -67` `SmallImage` nếu Server đẩy đúng `iconID`).

#### 2. Hệ thống Bóng mờ (Afterimage) đa chủ đề
- Nâng cấp `Char.cs:28-32, 2121-2122, 4739-4743, 4789-4796`:
  - Thay cặp đơn `shadowX / shadowY / shadowLife` bằng `List<AfterimageFrame>` (mỗi phần tử gồm `x, y, cdir, cf, alpha, life, tintColor, styleId`), giới hạn 4–6 bóng/char để giữ FPS ổn định.
  - Hỗ trợ 4 preset hiệu ứng theo cải trang / buff: **Sao đen**, **Whis**, **Bí ngô Halloween**, **Bông tuyết Noel**.
  - Lưu ý tôn trọng cờ tối ưu máy yếu / giảm đồ họa trong `CyberModUI.cs` (tắt bóng mờ khi người dùng bật chế độ tiết kiệm/giảm đồ họa mức 2–3).

#### 3. Aura đổi màu theo cấp thẻ Radar & hệ thống Danh hiệu (`data_badges`)
- **Aura theo cấp thẻ Radar:** mở rộng `Char.paintAuraBehind` / `Char.paintAuraFront` (`Char.cs:4785, 4826`) hỗ trợ tint màu / chọn sprite aura dựa trên `idAuraEff` hoặc level thẻ Radar do Server gửi.
- **Danh hiệu (`data_badges`):** tạo `BadgeData` / `BadgeTemplate`, thêm handler packet tương ứng trong `Controller.cs` (hoặc `Controller2.cs`), vẽ vòng/huy hiệu trên đầu nhân vật trong `Char.cs` (thay/song song chỗ `idHat` / `clanID`).

#### 4. Asset & hiển thị tính năng P1 (nạp qua `NR_part` + `SmallImage` + `NRitem`)
- **Bông tai cấp 4 (`BT4`):** item/icon **BT4**, **Mảnh vỡ BT4**, **Khóa chỉ số**, và **3 bộ `part`** hợp thể cấp 4 (Trái Đất / Namếc / Xayda).
- **Võ Đài Siêu Cấp & Đồ Đại Thiên Sứ:** 15 món **Trang bị Đại Thiên Sứ** + 5 **Mảnh ĐTS** (icon + part), **Mảnh Jiren**, **2 bộ `part` Jiren trưởng thành** (`Suppressed` / `Limit Breaker`).

#### Checklist P1
- [ ] Thêm hiệu ứng tia viền/glow riêng cho Option `72 == 10` tại `Panel.cs:9397-9404` và `Item.cs:245, 283`.
- [ ] Nâng cấp hệ thống Bóng mờ (Afterimage queue 4–6 frame) trong `Char.cs` cho 4 chủ đề (Sao đen / Whis / Halloween / Noel) + toggle giảm đồ họa.
- [ ] Bổ sung Aura đổi màu theo cấp thẻ Radar (`Char.cs:4785, 4826`).
- [ ] Thiết kế & ghép packet handler `data_badges` (vòng danh hiệu cấp `0 → 5`) trong `Controller.cs` + `Char.cs`.
- [ ] Xác minh icon/part nạp động qua `NR_part` & `case -67` cho: Đá cấp 10, BT4 (3 part hợp thể), 15 món + 5 mảnh ĐTS, Mảnh Jiren + 2 part Jiren.

---

### Giai đoạn P2 — Bản mở rộng Map & Hệ thống lớn

> Tham chiếu chi tiết nghiệp vụ tại `docs/ROADMAP_SERVER_VS_CLIENT.md` (Phần 3).

| Cụm mở rộng | Map / Asset cần bổ sung | Thay đổi code Client Unity chính |
|---|---|---|
| **1. Cung điện Toàn năng** | `map_template` + `tile_map_data` (nạp động qua `case -28` sub `10`) + background riêng + Xmap link | Kiểm tra `TileMap.loadMap(tileID)` (`TileMap.cs:332`) và `bgID` mới không crash khi chưa có ảnh nền trong `Resources`. |
| **2. Cánh rừng Bill & Goku UI 2 dạng** | Map **Cánh rừng Bill**, `part` **Goku UI Sign** & **Perfected UI**, icon/radar **Thẻ & Mảnh Goku/Jiren** | Gắn UI thẻ sưu tầm / Radar (`Info_RadaScr.cs`), nối hiệu ứng aura đổi màu & bóng mờ Whis từ P1. |
| **3. Sự kiện Làng Giáng Sinh & Custom Skins** | **4 map Làng Giáng Sinh**, **Giáp tập luyện cấp 6**, que diêm/hộp diêm/búa NRO Băng, CT custom (Goku/Chi Chi Áo Dài, Gohan Zombie, Android 18 Noel, Krillin Tuần Lộc) | Kiểm tra `SmallImage` zoom x1–x4 & hiệu ứng tuyết rơi nền (`BackgroudEffect.cs`); bổ sung Xmap sự kiện nếu mở dài ngày. |
| **4. Vũ Trụ 6 (NV 43–46)** | **6 map Vũ Trụ 6**, sprite `Kefla / Caulifla / Kale / Cabba / Fuwa / Oren / Kamin / Kamioren / Hearts` | Thêm nhóm Xmap **Hủy Diệt** trong `GroupMapsXmap.bytes` + `LinkMapsXmap.bytes` + `AutoLinkMapsWaypoint.bytes`; thêm **mũi tên chỉ đường nhấp nháy**; nối vòng danh hiệu đổi màu cấp `0 → 5`. |
| **5. Ma Giới (NV 51–57)** | **7 map Ma Giới** (dung nham, vùng biển + **thanh hơi thở**), sprite `Gomah 3 dạng`, `3 Tamagami`, NPC/minigame (câu cá, ghép phù điêu, đoán cốc, bưng khoai) | **Render thu nhỏ char & đệ tử** (áp dụng scale factor trong `Char.paintCharBody` ở `Char.cs:5406` hoặc transform matrix trên `mGraphics`); **3 ô hành trang mới** (*Con mắt thứ 3*, *Danh hiệu Hộ Vệ VT*, *Thú cưng đệ tử* — tận dụng `PetFollow` sẵn có ở `Char.cs:36, 1701-1719`); HUD thanh hơi thở dưới nước; UI minigame. |

#### Checklist P2
- [ ] Xác minh `tileID`/`bgID` & Xmap cho **Cung điện Toàn năng** và **Cánh rừng Bill**.
- [ ] Nạp & test `part` Goku UI Sign / Perfected UI + giao diện thẻ Radar Goku/Jiren.
- [ ] Kiểm thử 4 map Làng Giáng Sinh, GLT cấp 6, item & cải trang sự kiện Noel/Halloween/Áo dài.
- [ ] Hoàn tất 6 map Vũ Trụ 6, nhóm Xmap Hủy Diệt, mũi tên chỉ đường nhấp nháy, sprite NV 43–46.
- [ ] Hoàn tất 7 map Ma Giới, thanh hơi thở biển, scale thu nhỏ char & đệ tử (`Char.cs:5406`), mở rộng **3 ô hành trang mới**, tích hợp 4 minigame Ma Giới.
