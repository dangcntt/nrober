# PROMPT & ĐẶC TẢ KỸ THUẬT CHO FE UNITY (`client-unity`)
## Rebuild 9 Map Mới (`tile_id 43..51`, `bg_id 34..42`), Hiệu Ứng Biển Sâu Map 197 & Nâng Cấp Đồ Họa

> **Copy toàn bộ nội dung file này gửi cho Agent/Dev FE Unity (`origin/client-unity`).**  
> **Phiên bản dữ liệu BE chuẩn bị push:** `DataGame.vsMap = 12` · `DataGame.vsRes = 2` · `DataGame.vsItem = 28` · `DataGame.vsData = 14`.

---

## 1. Tài nguyên mới BE đã tạo sẵn & đẩy lên Server

Tất cả đều theo đúng chuẩn giao thức NRO gốc (không cần hardcode map ID nếu không thêm hiệu ứng shader/overlay):

| Nhóm | ID / Đường dẫn | Giao thức tải | Ghi chú |
|---|---|---|---|
| **9 Tileset mới** | `data/res/x{1..4}/<43..51>$<1..12>` *(12 tile/bộ, không đuôi `.png`)* | `Message -74` (`sendRes`) | Đã gắn đủ vào `tile_set_Info` (`n_sets = 51`, giữ nguyên `1..42`) |
| **9 Parallax BG 4 lớp liền mạch** | `data/res/x{1..4}/b<34..42><0..3>` *(không đuôi `.png`)* | `Message -74` (`sendRes`) | `b*3` trời, `b*2` xa, `b*1` trung cảnh, `b*0` chân trời — **seamless trái=phải** |
| **9 Địa hình mới điêu khắc lại** | `data/map/tile_map_data/{167,186,187,188,193,195,196,197,200}` | `Message -28 sub 10` | Bo cạnh, trụ đỡ `tile 11`, tường biên `tile 12`, **không copy map cũ** |
| **32 Prop cảnh quan mới** | `data/item_bg_temp/x{1..4}/500..531.png` (`bg_item_template 597..628`) | `Message -32` / `-93` | Đã căn lại tọa độ `item_bg_map_data` bám đúng mặt đất mới |
| **12 Animation 8-frame mới** | `data/effdata/DataEffect_{330..341}` + `data/effect/x{1..4}/ImgEffect_{330..341}.png` | `Message -66` | Sóng/cá/tôm/cua/mực/bọt khí (`330–335`), lửa/Hakai/dung nham/dơi (`336–339`), sặc/ngạt nước (`340–341`) |
| **111 `eff_map` map cũ + 14 map mới** | `data/map/eff_map/{0..110,167..200}` | `Message -24` | Đã giải nén `eff_map.rar` và căn lại `eff_map` cho 9 map rebuild |
| **SQL đồng bộ DB** | `scripts/rebuild_9_new_maps_custom_all.sql` | MySQL idempotent | Đổi `tile_id/bg_id/bg_type=0`, `waypoints`, `mobs` đúng `T_TOP` |

### Bảng ánh xạ 9 map mới

| Map ID | Tên | `tile_id` | `bg_id` | Kích thước | Chủ đề đồ họa mới |
|:---:|---|:---:|:---:|:---:|---|
| **`167`** | Tháp Vô Tận — Sảnh Chờ | `51` | `42` | `40×20` | Đá cổ xanh đen + phù văn cyan/vàng + tháp vô tận xuyên mây |
| **`186`** | Lãnh Địa Trái Đất | `43` | `34` | `56×20` | Cỏ lục bảo + tường thành vàng đất + hoàng hôn ấm |
| **`187`** | Lãnh Địa Namếc | `44` | `35` | `56×20` | Cỏ ngọc bích + đền đá phát sáng + 3 mặt trời Namếc |
| **`188`** | Lãnh Địa Xayda | `45` | `36` | `56×21` | Thép hợp kim chiến đấu + mạch cam + trời đêm đỏ Vegeta |
| **`193`** | Lõi Hủy Diệt U6 | `46` | `37` | `70×21` | Hắc diện tím + khe nứt Hakai hồng + hành tinh vỡ |
| **`195`** | Địa Ngục Dung Nham | `49` | `40` | `70×20` | Đá bazan đen nứt dung nham cam + núi lửa phun trời đỏ rực |
| **`196`** | Lâu Đài Ma Vương | `50` | `41` | `64×24` | Gạch gothic tím than + vữa ma hỏa + trăng máu |
| **`197`** | Vực Băng & Biển Sâu Ma Giới | `47` | `38` | `70×24` | Bệ băng an toàn `y <= 384`, đáy biển sâu `y = 456`, cực quang |
| **`200`** | Cung Điện Tối Thượng | `48` | `39` | `52×20` | Cẩm thạch trắng + viền hoàng kim + thiên giới vàng rực |

---

## 2. Yêu cầu FE Unity kiểm tra & làm đẹp (Ưu tiên từ P0 → P2)

### `[P0]` Kiểm tra tải Tileset `43..51` & Parallax BG `34..42` không lỗi seam
1. **`TileMap.cs` (`getTile`)**:
   - Đảm bảo vòng lặp tải `tileID >= 43` từ `RMS` (`x<zoom><tileID>$<1..12>`) sạch đẹp, không kẹt cache cũ khi **`vsRes` tăng `1 → 2`**.
   - Nếu `zoomLevel == 1` (client thấp), bổ sung fallback `loadImageRMS("/t/" + tileID + "$" + (k+1) + ".png")` khi `Resources` không có sẵn bộ `43..51`.
2. **`GameCanvas.cs` (`loadBG`)**:
   - Nhánh `default:` hiện đã đặt `layerSpeed = {1, 3, 5, 7}`, `nBg = 4` và tự lấy `skyColor` từ `b<bgId>3` — **hãy kiểm tra lại căn lề dọc `yb[0..3]`** cho `bg_id = 34..42` trên cả màn hình 16:9 widescreen PC (`1280×720+`) và mobile (`20:9`), tuyệt đối **không hở vệt đen giữa bầu trời và núi xa**!
   - Kiểm tra `Controller.cs` `case -82:` đọc đủ `51` tilesets (`tile_set_Info` header byte `51`, an toàn trong `sbyte 0..127`).

### `[P0]` Map 197 (*Vực Băng & Biển Sâu*) — Phủ nước biển động & Thanh Oxy HUD đẹp
BE đã gửi sẵn `cmd 120 sub 4` (S→C):
`[byte sub=4][byte schemaVer=1][bool active][byte oxyPct 0..100][int buffTtlSec][byte flags]`
- `flags & 0x01`: đang trên bệ băng an toàn (`y <= 384`, hồi `+20% Oxy/nhịp`)
- `flags & 0x02`: đang ngạt nước nặng / nguy kịch (`oxyPct <= 25%`)
- `flags & 0x04`: đang có buff Bình Oxy Ma Giới `#1898` (`buffTtlSec > 0`)

**Việc FE làm cho thật đẹp:**
1. **Lớp nước biển trong suốt + tia nắng đáy biển (`caustics`)** phủ từ **`y = 392`** xuống đáy map `197` (vẽ *sau* tile nền & prop nhưng *trước* quái/nhân vật, hoặc blend mờ ~22–30% alpha trên nhân vật khi lặn sâu `y > 392` để cảm giác đang thực sự bơi dưới nước!).
2. **Mặt nước lấp lánh** tại `y = 392` hòa quyện mượt với sprite sóng biển `#330` và bọt sóng `#4`.
3. **Nâng cấp Thanh Oxy HUD** khi `active == true`:
   - Đặt gọn phía trên/dưới HUD map mà **không đè icon buff `ItemTime`** (tuân thủ mốc neo **H8** `MapInfoStripBottomLogicalY`).
   - Màu chuyển mượt theo ngưỡng 4 mốc BE:
     - `51–100%`: Xanh ngọc cyan `#3ee094` → `#38d6ff`
     - `26–50%` (Mốc 1 — Sặc nước `#340`): Vàng hổ phách `#ffd248` + icon bọt khí rung nhẹ
     - `1–25%` (Mốc 2 — Ngạt nặng `#341`): Cam đỏ `#ff8036` + **viền màn hình xanh/đỏ nhấp nháy nhẹ** + rung camera siêu nhẹ `1–2px`
     - `0%` (Mốc 3 — Nguy kịch `#341`): Đỏ `#ff4052` nhấp nháy cảnh báo
   - Nếu `flags & 0x04`: hiện badge đếm ngược `buffTtlSec` (*Miễn mất Oxy: `mm:ss`*).

### `[P1]` Hiệu ứng khí quyển (Atmosphere Polish) cho 8 map còn lại
Thêm lớp phủ nhẹ (`<= 12%` opacity, toggle tắt được ở chế độ *Low Graphic*):
- **`195` (Địa Ngục Dung Nham):** Ánh hắt cam đỏ nhẹ từ đáy màn hình + hạt tàn lửa bay lên chậm.
- **`193` (Lõi Hủy Diệt U6):** Sương tím mỏng trôi ngang + chớp Hakai xa mờ mỗi `6–10s`.
- **`196` (Lâu Đài Ma Vương):** Ánh trăng máu mờ + đom đóm xanh lục/tím trôi nhẹ.
- **`200` (Cung Điện Tối Thượng) & `167` (Sảnh Tháp Vô Tận):** Tia sáng thiên giới vàng/cyan xiên chéo dịu mắt (alpha thấp `5–8%`, không gây chói).
- **`186–188` (Bang Chiến 3 Hành Tinh):** Bụi sáng/ánh nắng nhẹ đồng bộ màu hành tinh.

### `[P2]` Đồng bộ Xmap `TextData` & Kiểm tra thực tế
1. Cập nhật `Resources/TextData/{LinkMapsXmap,AutoLinkMapsWaypoint,GroupMapsXmap}.bytes` bổ sung 8 map vừa khôi phục (`78, 95, 101, 116, 121, 125, 130, 134`) và kiểm tra luồng `154 ↔ 193 ↔ 197 ↔ 200` và `154 ↔ 195 ↔ 196`.
2. **Checklist nghiệm thu live (`60 FPS`, `0` C# exception trong `Player.log`):**
   - [ ] Vào đủ cả **9 map** (`167, 186, 187, 188, 193, 195, 196, 197, 200`) xác nhận hiển thị đúng nền & khối đá mới, không hở viền đen, không bị cắt nửa phải.
   - [ ] Map `195` tối rực chất **Địa Ngục Dung Nham** (không còn trời vàng hay đá nâu Núi Khỉ Đỏ).
   - [ ] Map `197` thấy rõ **bệ băng trên cao**, **mặt sóng biển**, **cá/tôm/cua/mực/bọt khí** bơi mượt.
   - [ ] Chạy lệnh Admin `testoxy` rồi thử `oxy 45`, `oxy 20`, `oxy 0`, `oxy 100` để kiểm tra đủ 4 mốc ngạt nước (`#340`, `#341`, giảm tốc, viền màn hình & thanh Oxy HUD).
   - [ ] Đảm bảo `H8` (HUD không đè icon `ItemTime`) vẫn giữ sạch ở cả `1280×720` lẫn mobile.

---

## 3. `[P0]` Sửa lỗi Tàn Sát không xuống được tầng dưới / trong hang & Kết hợp Tự Động Luyện Tập (`#521`)

### 3.1. Lỗi thực tế (đã tái hiện trực tiếp trong ảnh người dùng — Map `195`)
- **Hiện tượng:** Nhân vật đang đứng **trên mặt cầu/bục trên**, mục tiêu Tàn Sát (dấu `X` đỏ) nằm **bên dưới trong hốc/hang tầng dưới** ngay dưới chân nhân vật nhưng Tàn Sát **đứng im không đi/bay xuống được**.
- **Nguyên nhân gốc (`Mod/PickMob/PickMobController.cs`):**
  - Đang gọi `Utils.GetYGround(mobFocus.x)` — hàm này quét `T_TOP` từ trên xuống (`y = 0`), nên khi có **bục/cầu ở tầng trên** che đúng cột `mobFocus.x`, nó trả về **mái tầng trên** thay vì **mặt đất thật ngay dưới chân quái** (`mobFocus.y`)!
- **Yêu cầu sửa chính xác phía FE:**
  1. Thêm helper `Utils.GetYGroundNear(int x, int refY)`: quét `T_TOP` bắt đầu từ **`refY - 24`** trở xuống (ưu tiên mặt đất gần nhất tại/dưới `refY`), fallback về `refY` nếu không gặp tile phù hợp — tuyệt đối không trả về mái tầng trên cao hơn `refY`!
  2. Khi `IsTeleportToMob == true`: dịch chuyển thẳng tới `(mobFocus.x ± 20, targetY)` với:
     - Quái bay (`MonsterType.Fly`): `targetY = mobFocus.y`.
     - Quái đất: `targetY = Utils.GetYGroundNear(mobFocus.x, mobFocus.y)`.
  3. Khi `IsTeleportToMob == false`: nếu `mobFocus.y > myChar.cy + 48` và có tile đất/cầu chặn ngay dưới chân nhân vật, tự tìm mép trái/phải của bục để rớt xuống tầng dưới (hoặc fallback dịch chuyển bước ngắn / tele khi bị kẹt `stuckTicks > ~2s`), không bao giờ đứng đóng băng trên nóc hang!

### 3.2. Kết hợp Tàn Sát với Item **Tự Động Luyện Tập (`#521`)** / Chế độ Auto-Train tương đương TĐLT
> Gợi ý triển khai gọn & mượt nhất: **hợp nhất cả 2 hướng** để không bị xung đột điều khiển.

1. **Kết hợp trực tiếp với item Tự Động Luyện Tập (`#521`, icon buff `ItemTime 4387`, cờ gốc `GameScr.isAutoPlay`):**
   - Thêm công tắc tùy chọn trong tab **Tàn sát** (`CyberModUI`): **"Tự dùng / kết hợp TĐLT (#521)"**.
   - Khi người chơi **đã có buff TĐLT (`isAutoPlay == true`)** và bật Tàn Sát: hợp nhất/nhường quyền chọn mục tiêu & di chuyển về **1 vòng lặp duy nhất** (không để `GameScr.updateAutoPlay()` và `PickMobController` giành giật `mobFocus` / `charMove()` gây giật 2 chiều).
   - Khi bật tùy chọn tự dùng: nếu túi có item `#521` và chưa bật TĐLT thì tự kích hoạt (kèm cooldown kiểm tra tránh spam gói tin).
2. **Hoặc chạy chế độ "Tàn Sát chuẩn Tự Động Luyện Tập (Auto-Train Mode)"** (mượt y hệt TĐLT ngay cả khi không còn item `#521`):
   - Tự chọn quái gần nhất cả cùng tầng lẫn khác tầng (dùng `GetYGroundNear` xuống hang/lên bục mượt).
   - Áp sát & ra đòn liên tục không khựng, tự xoay tua skill đang sẵn sàng (bỏ qua skill cooldown / thiếu KI).
   - Tự ăn đậu / hồi HP–KI khi xuống thấp, tự nhặt đồ rơi gần, và tự né kẹt địa hình trên các map nhiều tầng (**`195`, `196`, `197`, `186–188`, `200`**).
3. **Kiểm thử bổ sung:**
   - [ ] Test đứng trên nóc cầu/hang Map `195` bật Tàn Sát (cả `dtts ON` lẫn `dtts OFF`) → nhân vật xuống được tầng dưới tiêu diệt quái cam bình thường, không đứng đơ.
   - [ ] Test bật song song Tàn Sát + item `#521` (*Tự động luyện tập*) → đánh mượt 60 FPS, không giật mục tiêu, không disconnect, `0` C# exception.

---

## 4. `[P1]` Nút Con Mắt bật/tắt **Bảng Tổng Hiệu Ứng & Chỉ Số Nhân Vật** (Header `Panel.cs`)

### 4.1. Vị trí đặt & Sửa tràn chữ HP
- Trong ảnh người dùng gửi (`Panel.cs` → tab **Hành Trang** / header chỉ số góc trên bên trái):
  1. **Sửa tràn chữ `HP:` chạm nút đỏ `[X]`:** hiện dòng `HP: 4.265.044 / 27.679.851` đang đụng mép trái nút `[X]` → thu gọn font/format (`4.26M / 27.68M` khi dài) hoặc chừa `padding-right` tránh đè `[X]`.
  2. **Thêm nút Con Mắt (👁 bật/tắt)** gọn đẹp ngay cạnh/dưới nút `[X]` trên dòng `Giáp / Chí mạng` (lưu trạng thái vào RMS `panel_show_full_stats`).

### 4.2. Nội dung khi bật Con Mắt
Mở **Bảng Tổng Hiệu Ứng & Chỉ Số Cộng Dồn** (panel phụ nổi gọn kế bên hoặc cuộn được, tự căn theo `uiScale`/`zoomLevel`, không che HUD). Tự động cộng dồn toàn bộ chỉ số khác `0` từ `arrItemBody` + `Intrinsic` + `ItemTime` + Set/Danh hiệu:
- **Tấn công:** `% Sức đánh` (`opt 50`), `% SĐ Chí mạng` (`opt 5`), `% Chí mạng` (`cCritical`), `% Đánh quái` (`opt 19`), `% Đánh Boss` (`opt 159/160`), `% Tốc chạy` (`opt 16`).
- **Sinh tồn & Hút/Phản:** `% HP` (`opt 77`), `% KI` (`opt 103`), `% Giáp` (`opt 94`), **`% Hút HP` (`opt 95`)**, **`% Hút KI` (`opt 96`)**, `% Hút HP quái` (`opt 104`), **`% Phản sát thương` (`opt 97`)**, **`% Né đòn` (`opt 108`)**, `% Hồi HP/KI 30s` (`opt 80/81`), `Kháng lạnh` (`opt 106`).
- **Farm & Hiệu ứng đang kích hoạt:** `% Vàng` (`opt 100`), `% TNSM` (`opt 101`), **Set Kích Hoạt** (ví dụ: `5/5 Set Thần Hủy Diệt (251)` / `Songoku` / `Kakarot`...), **Danh hiệu & Buff `ItemTime`** (Cuồng nộ, Bổ huyết, Bổ khí, Giáp xên, Thức ăn, Bình Oxy `#1898`, TĐLT `#521`).
- *(Tùy chọn giai đoạn 2)* Nếu FE muốn số liệu **chính xác tuyệt đối 100% từ Server** (bao gồm Chuyển Sinh, Danh hiệu, Hợp thể, Hào quang), báo BE mở thêm gói `cmd 120 sub 8` đẩy trực tiếp snapshot từ `NPoint` (`tlHutHp`, `tlHutMp`, `tlHutHpMob`, `tlSDCM`, `tlPST`, `getRealTlNeDon()`, `tlGold`, `tlSpeed`, ...).

### 4.3. Kiểm thử
- [ ] Bấm nút Con Mắt mở/tắt mượt ở `1280×720` và mobile; dòng `HP:` không còn đụng nút `[X]`.
- [ ] Thử mặc/tháo đồ có **Hút HP (`opt 95`) / Hút KI (`opt 96`) / Phản ST (`opt 97`) / Né đòn (`opt 108`) / SĐCM (`opt 5`)** → bảng tổng cập nhật đúng tức thì.

---

## 5. `[P1]` Note về Auto KS Boss, `BossComboMacro` & Fix ID Bình Oxy trong `AutoOxy.cs`

### 5.1. Xác nhận & tách riêng cơ chế Auto KS Boss (`Q` / `/ksboss`) và `BossComboMacro` (`local-custom`)
- **Cơ chế hiện tại của `Mod/Auto/AutoKsBoss.cs`** (phím `Q` / `/ksboss`): hoạt động theo 3 giai đoạn:
  1. Đánh thường kết hợp tự hiệu chỉnh giáp & trần sát thương thực tế của Boss.
  2. Tạm giữ/dừng tự đánh khi máu Boss xuống `≤ 2× oneHit` (tránh đánh trượt nhịp kết liễu).
  3. Dịch chuyển và tung đòn 1-Hit kết liễu ngay khi máu Boss chạm ngưỡng tử (`≤ oneHit`).
- **Ghi nhận thêm commit `508403e5a` (`local-custom`):** đã có `Mod/Auto/BossComboMacro.cs` hỗ trợ gán phím nóng tùy ý và cờ `SmartKsFinish`.
- **Yêu cầu chính sách sản phẩm từ Admin:**
  - **KHÔNG** đưa `AutoKsBoss` (`Q`, `/ksboss`), `BossComboMacro` (`local-custom`), hoặc các công cụ quản trị (**Đổi Link Web (Admin)**, **công cụ xuất JSON**, badge **`ADM`**) vào tài liệu hướng dẫn người chơi trên web hay bản public.
  - Phía FE giữ tách biệt các tính năng KS Boss và `local-custom` khỏi tài liệu public (`docs/HUONG_DAN_SU_DUNG_MOD.md` đã được BE làm sạch theo chính sách này). Nếu cần ẩn/gỡ hẳn khỏi bản release public cho người chơi thường, hãy tách bằng cờ build/compile (`#if`) hoặc ẩn hoàn toàn trên UI & phím tắt public.

### 5.2. Bug nhỏ phát hiện ở `Mod/Auto/AutoOxy.cs` (`06abe0086`)
- Hiện `AutoOxy.cs` đang gán cứng `ITEM_BINH_OXY = 1993` nên chỉ tìm đúng item `#1993` trong hành trang.
- Trong khi đó Backend (`src/services_func/UseItem.java`) hỗ trợ **cả `#1898` (*Bình Oxy Ma Giới*) lẫn `#1993`** (cùng gọi `useBinhOxyMaGioi`).
- **Yêu cầu FE sửa:** cập nhật `AutoOxy.cs` quét **cả `#1898` và `#1993`** (ưu tiên loại đang có trong hành trang, và cập nhật câu thông báo cho khớp) để không báo nhầm *"Hết Bình Oxy"* khi người chơi mang bình `#1898`.

---

## 6. `[P0]` H13 — Sửa lỗi kẹt di chuyển & xung đột Auto khi dùng QCKK (`10`), Laze (`11`), Tự Sát (`14`) & Biến Khỉ (`13`)

> Backend đã sửa xong toàn bộ 7 lỗi kỹ năng (`QCKK 10`, `Makankosappo 11`, `Tự Sát 14` tự hẹn giờ nổ 2s, `Super Kame 24` / `Liên Hoàn Chưởng 25` / `Ma Phong Ba 26` hitbox dọc + hệ số damage + cast ngay lần bấm đầu + bỏ 2% tự chết, `TTNL 8` tắt gồng & đúng cấp, `Biến Khỉ 13` đúng cấp, `Huýt Sáo 21` cắt HP về trần khi hết buff, `Khiên 19` xóa icon hết giờ, `Masenko 3` bỏ tính đúp sát thương) và chủ động gửi `Message -45 sub 5` (`stopUseChargeSkill`) khi từ chối `status = 4 / 6 / 7`. Phía FE Unity cần bổ sung 3 lớp bảo vệ sau:

1. **`Mod/Auto/AutoSendAttack.cs`:**
   - Bỏ qua tự động gửi gói tấn công khi nhân vật đang tụ hoặc dùng skill tụ:
     ```csharp
     if (myChar.isFlyAndCharge || myChar.isStandAndCharge || myChar.isUseSkillAfterCharge || myChar.isLockMove
         || myChar.isWaitMonkey || myskill.template.id == 10 || myskill.template.id == 11)
         return;
     ```
   - Tránh việc `AutoSendAttack` ghi đè `myskill.lastTimeUseThisSkill` giữa lúc đang tụ khiến `Char.setSkillPaint()` thoát sớm ở dòng `4518` mà không gọi `stopUseChargeSkill()`.
2. **`Char.cs` (`setSkillPaint`, `updateSkillPaint`, `stopUseChargeSkill`):**
   - Trong `setSkillPaint()` (các nhánh `return` sớm khoảng dòng `4494–4519`): nếu đang `isUseSkillAfterCharge || isCreateDark || isLockMove`, bắt buộc gọi `stopUseChargeSkill()` trước khi `return`.
   - Trong `updateSkillPaint()` (khoảng dòng `2920–2962`): khi xóa `skillPaint = null` lúc `dart == null`, nếu đang `isUseSkillAfterCharge || isCreateDark`, gọi `stopUseChargeSkill()` để giải phóng hoàn toàn `isLockMove` & `isCreateDark`.
   - Trong `stopUseChargeSkill()` (dòng `4652–4661`): **bổ sung `isWaitMonkey = false;`** để khi BE gửi `Message -45 sub 5` lúc từ chối **Biến Khỉ (`status = 6`)**, người chơi không bị kẹt `isWaitMonkey` / `isLockMove` suốt `500` frame! *(Cũng kiểm tra thêm `Controller.cs:623` chỉ reset `isWaitMonkey = false` khi `@char.isMonkey != 0` — nếu muốn chắc chắn hơn thì gọi reset ngay khi nhận `-45 sub 5`.)*
3. **Lưu ý Tự Sát (`id = 14`, `Char.cs:4515` & `2040`):**
   - Client ghi `lastTimeUseThisSkill = now` ngay lúc bắt đầu gồng nên sau 2s gồng xong, `setSkillPaint()` ở dòng `2040` bị dòng `4515` chặn không gửi gói nổ #2 (`skill_not_focus(7)`).
   - **BE đã tự hẹn giờ nổ sau `2000ms`** nên game hiện đã chạy đúng ngay cả khi chưa sửa FE; tuy nhiên phía FE nên bổ sung cờ phân biệt `isEndChargeTuSat` (hoặc không kiểm tra cooldown lại ở dòng `2040`) để animation nổ và gói tin đồng bộ chuẩn 100%.

---

## 7. `[P1]` H14 — Xóa lớp nền chữ nhật tối đè lên thanh HP / KI (`Mod/GameEvents.cs`)

- **Hiện tượng (ảnh chụp thực tế người dùng 30/12/2026):** Chữ số HP (`22.83M`) và KI (`1.51M`) trên góc trái đang bị lót 1 **khối chữ nhật đen mờ bán trong suốt** cắt ngang và tràn đè ra cả viền đỏ thanh HP lẫn thanh KI.
- **Vị trí chính xác:** `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/Mod/GameEvents.cs` → hàm `OnPaintImageBar(mGraphics g, bool isLeft, Char c)` dòng **`1625–1654`**.
- **Nguyên nhân gốc:**
  - Dòng `1637`: `g.setColor(new Color(0.2f, 0.2f, 0.2f, 0.6f));`
  - 4 dòng vẽ hộp tối **`g.fillRect(...)`** tại dòng **`1641, 1644, 1649, 1651`**.
- **Yêu cầu FE sửa:**
  1. **Xóa dòng `g.setColor(new Color(0.2f, 0.2f, 0.2f, 0.6f))` và cả 4 lệnh `g.fillRect(...)`** ở dòng `1641, 1644, 1649, 1651`.
  2. Thay bằng **đổ bóng chữ 1px / viền tối gọn** (ví dụ: vẽ `cHP` / `cMP` lệch `(+1, +1)` bằng màu đen/tối trước khi vẽ chữ vàng chính, hoặc dùng overload có viền của `mFont`) để chữ vẫn sắc nét trên cả phần đầy lẫn phần rỗng của thanh máu/KI mà **không che hay cắt ngang thanh HP/KI**.

---

## 8. `[P1]` H15 — Hiện Tên Tài Khoản (`Username`) trong Quản Lý Tài Khoản & Sửa lỗi `"unknown"` (`InGameAccountManager.cs` + `GameEvents.cs`)

- **Hiện tượng (ảnh chụp thực tế người dùng 30/12/2026):** Trong màn hình **Tài khoản**, tất cả các dòng đều chỉ hiện **`unknown`** (không hiện tên tài khoản đăng nhập lẫn tên nhân vật, trống avatar) nên không phân biệt được acc nào với acc nào.
- **Vị trí chính xác:**
  1. `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/Mod/AccountManager/InGameAccountManager.cs` → dòng **`794`** (panel chi tiết bên phải) và dòng **`1258`** (mỗi dòng danh sách bên trái).
  2. `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/Mod/GameEvents.cs` → hàm `OnUpdateGameScr()` dòng **`484`**.
- **Yêu cầu FE sửa:**
  1. **Luôn hiện tên tài khoản (`account.Username`)** tại dòng `794` & `1258` của `InGameAccountManager.cs`:
     - Viết helper hiển thị tiêu đề: nếu `account.Info?.Name` khác rỗng và khác `"unknown"` thì hiện **`"{account.Username} ({account.Info.Name})"`** (hoặc `"{account.Info.Name} — TK: {account.Username}"`); nếu chưa có tên nhân vật thì hiện thẳng **`account.Username`** *(không bao giờ hiện `"unknown"`)*.
     - Ở khung chi tiết bên phải (quanh dòng **`827`**), bổ sung thêm dòng **`"TK: " + account.Username`** để nhìn rõ cả tên tài khoản lẫn `CharID`.
  2. **Sửa điều kiện đồng bộ thông tin nhân vật tại `Mod/GameEvents.cs:484`:**
     - Hiện đang so cứng `account.Server.hostnameOrIPAddress == currentHost && account.Server.port == currentPort` nên với server mặc định (`!account.Server.IsCustomIP()`) điều kiện này **không khớp** → `account.Info.Name`, `Icon`, `Gender`, `MaxHP`, `EXP` không bao giờ được cập nhật/lưu lại.
     - Sửa lại: nếu `!account.Server.IsCustomIP()` thì so **`account.Server.index == ServerListScreen.ipSelect`** (hoặc lấy host/port qua `ServerListScreen.address[index]` & `ServerListScreen.port[index]`) để tự động lưu đúng tên nhân vật & avatar khi vào game.

---

## 9. `[P1]` H16 — Đồng bộ `AutoZone.cs` với giới hạn đổi khu `20s` / `10s` TDLT (BE `afbe6e9dd`)

- **Bối cảnh BE (`src/map/service/ChangeMapService.java`):**
  - Đổi khu thường phải chờ **20 giây**.
  - Khi đang dùng **Tự động luyện tập (`itemTime.isUseTDLT`, `#521` / icon buff `4387`)** giảm còn **10 giây**.
  - Bấm lại đúng khu đang đứng / khu đầy / sai `zoneId` sẽ không làm mất cooldown.
- **Vấn đề hiện tại trên FE (`Mod/Auto/AutoZone.cs:11–12`):**
  - `SCAN_INTERVAL_MS = 2200L` (Auto dò khu Boss)
  - `AVOID_COOLDOWN_MS = 5000L` (Auto né người/PK)
  - Hai ngưỡng này ngắn hơn cooldown mới của BE → nếu bật Auto dò khu hoặc Auto né người, FE sẽ gọi `requestChangeZone` liên tục và bị server bật popup `"Chưa thể chuyển khu vực lúc này vui lòng chờ..."` mỗi 2–5 giây.
- **Hướng sửa đề nghị:**
  1. Thêm hàm nhỏ `GetZoneCooldownMs()`: trả **`10_500L`** nếu đang bật Tự động luyện tập (`ItemTime.isExistItem(4387)` hoặc `GameScr.isAutoPlay`), ngược lại trả **`20_500L`**.
  2. Dùng `GetZoneCooldownMs()` làm nhịp chờ cho `IsScanningBoss`, `AvoidPlayerMode` và `FindQuietestZone()` (bỏ 2 hằng cố định `2200L` / `5000L`).
  3. Khi nhận thông báo `"Chưa thể chuyển khu vực lúc này"` từ server thì tự đẩy lùi `lastScanMs` / `lastAvoidMs` để không spam popup (có thể hiển thị đếm ngược gọn trên HUD thay vì gọi request thừa).
- **Combo build gộp 1 lần cho FE (`H14 + H15 + H16`):**
  - **H14:** Bỏ 4 ô hộp đen `g.fillRect` đè lên thanh HP / KI (`Mod/GameEvents.cs:1625–1654`), thay bằng viền/bóng chữ 1px sắc nét.
  - **H15:** Hiện đúng `Username` trong Quản Lý Tài Khoản & sửa lỗi `"unknown"` (`InGameAccountManager.cs` + `GameEvents.cs:484`).
  - **H16:** Đồng bộ nhịp chờ `AutoZone.cs` (`20.5s` thường / `10.5s` khi bật TDLT).
