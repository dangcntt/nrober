# Kế Hoạch Triển Khai FE / Client Unity (`origin/client-unity` @ `7ed0d75fb`)

> **Phạm vi kiểm toán:** Đã triển khai & đồng bộ tới **`ed9f2ac9e`** (`origin/client-unity`, cập nhật **25/12/2026**), đối chiếu trực tiếp với Java Backend **`main @ c635536f3`** (`vsMap=7, vsItem=21`, bật đủ 34 cờ, ClanWar tiles `186–188`, `74/74` icon `x1–x4` đầy đủ gồm `29320` & `29321`, nối dây đủ 16 hoạt động Bài `#131`) và **`web @ 9541d1b`** *(xem thêm **Phần C** và **C5** bên dưới cho bàn giao Phase 0 + SKH Thần Hủy Diệt + Sprints 6–9)*.
> - **An toàn merge:** Toàn bộ commit trên `origin/client-unity` chỉ chạm `GameProject/`, `.github/workflows/` và `ci/` — **0 file BE/Web bị sửa**, không gây conflict với `main`.
> - **Nhánh phụ `origin/client-j2me` @ `6a6a2bf6b`:** Đã harden tải tài nguyên (`CMD -92`/`-74`, retry `8883`, partial TCP read guard `MessageCollector.java`), vá `readUnsignedByte()` cho `mob_template`/`npc_template` + bounds-guard `case 11` (`TraThuTuoiTho.jar` `1,852.2 KB`), rebrand Trả Thù Tuổi Thơ (`163.227.231.243:14445`).
> - **Bản thiết kế mở rộng & hướng dẫn FE chi tiết:**
>   - [`docs/research/13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md`](research/13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md) — **Cẩm nang copy-paste chính cho FE (Unity & J2ME)**
>   - [`docs/research/08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md`](research/08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md) — Đặc tả giao thức `cmd 120`
>   - [`docs/research/00_MASTER_FEATURE_ROADMAP_2026.md`](research/00_MASTER_FEATURE_ROADMAP_2026.md) — Bản đồ tổng thể Sprints 6–9
>   - [`docs/CONTENT_EXPANSION_PLAN_MAPS_MOBS_BOSSES_SKINS.md`](CONTENT_EXPANSION_PLAN_MAPS_MOBS_BOSSES_SKINS.md) & [`docs/FE_SYNC_SPRINT5_PLAN.md`](FE_SYNC_SPRINT5_PLAN.md)
> **Mục tiêu:** Theo dõi chính xác tiến độ hoàn thành **P0 / P1 / P2** và các đầu việc phối hợp BE/Asset còn lại.

---

## Phần A — Đánh giá khả năng đáp ứng hiện tại của `client-unity` (`7ed0d75fb`)

### Bảng tổng hợp đối chiếu Sprint 1 & Sprint 2 (`7ed0d75fb`)

| Hạng mục kiểm tra | Trạng thái | File & Dòng code trên `7ed0d75fb` | Đánh giá chi tiết |
|---|---|---|---|
| **1. Sức mạnh 120 tỷ (`long`) & định dạng số** | `PASS` | `Char.cs:72, 110, 140, 142, 150, 1025-1029, 1270-1294`; `NinjaUtil.cs:126-143`; `mSystem.cs:180-220`; `GameScr.cs:1200-1210`; `Panel.cs:1446-1450, 5432, 5608-5618, 5832-5833`; `Controller.cs:185-186, 1103, 3959, 4809-4813, 5021`; `Message.cs:47-50` | Đã sửa `GameScr.getMaxExp` sang **`long`** (thêm null-guard `exps` & `i < exps.Length`) và format `NinjaUtil.getMoneys(...)` cho `strRequire`/`cPower`/`cDamFull`/`HP`/`MP` trên `Panel.cs` (`120d7d326`). *(Lưu ý tương lai: `cHP/cMP/cDamFull` hiện vẫn là `int`, cần nâng đồng bộ Java `writeLong` + C# `readLong` nếu chỉ số vượt `2,14 tỷ`.)* |
| **2. Hành trang Đệ tử 9 ô (`itemsBody` slot 7 & 8 — VIP / Đệ Black Goku)** | `PASS` | `Controller.cs:141-177, 206-220`; `Mod/GameEventHook.cs:229, 235`; `Panel.cs:3030-3045, 3727-3847, 5426-5456, 6480-6500` | **Mảng động hoàn toàn** + đã thêm null-guard `arrItemBody`/`arrPetSkill` và gọi `setTabPetInventory()` làm mới UI ngay khi `CMD -107` về (`f85bd82bd`). `GameEventHook.cs:229, 235` tự mở `setTypePetMain()`. Đã test live `CMD -107` trên JDK 17 (`0` byte thừa/EOF). |
| **3. UI 5 Kỹ năng Đệ tử (`arrPetSkill`)** | `PASS` | `Controller.cs:192-205`; `Panel.cs:3034-3035, 3728-3733, 3829-3844`; BE `src/services/Service.java:1612-1614` | Đọc động `new Skill[msg.reader().readByte()]`. Nếu `skillId == -1` thì đọc `moreInfo` và vẽ icon khóa `GameScr.efs[98]`. **Phía Java BE `src/services/Service.java:1613` đã sửa sang `writeByte(sizeSkill)`** (hết nguy cơ EOF với đệ cũ 4 skill). |
| **4. Option `72` nâng cấp `+10` (chữ, nền ô, tia chạy viền)** | `PASS` | `Panel.cs:9397-9407`; `Item.cs:207-214, 246, 284`; `ChatPopup.cs:79` | Đã hoàn tất (`120d7d326`): thêm `colorBorder[5]` riêng cho `upgrade == 10`, bỏ điều kiện loại trừ `upgrade != 10` tại `Item.cs:284` (đủ 4 tia chạy viền), và thêm nhánh vẽ tia viền cho `idOpt == 72 && param >= 10` trong `Panel.paintOptSlotItem` (`Panel.cs:9404`). |
| **5. Xmap Sprint 1 + 2 (`145, 153, 154, 155, 165, 166, 183–185`)** | `PASS` | `Resources/TextData/LinkMapsXmap.bytes`; `AutoLinkMapsWaypoint.bytes`; `GroupMapsXmap.bytes` | Đã bổ sung đầy đủ (`120d7d326`): `0 -> 145` (NPC `60` menu `0`), `20 <-> 166` (NPC `83` menu `0`), `5 -> 153` (NPC `13` menu `0 -> 2`), `153 -> 183` (NPC `47` menu `4`), `52 -> 165` (NPC `44` menu `1 -> 0`), waypoint `183 184 185`, và 2 nhóm `Thần Hủy Diệt` / `Phòng TN & Bang Hội`. **Đối chiếu Java BE: cả 5 menu index khớp 100%** (`GokuSSJ.java`, `DrMyuu.java`, `QuyLaoKame.java`, `GiuMaDauBo.java`, `Osin.java`). |
| **6. Tải động `item_template`, `part`, `icon`, `effect`** | `PASS` | `Controller.cs:2338-2372, 4133-4146, 4768-4795, 4858-4861, 5595-5709`; `SmallImage.cs:142-209`; `Service.cs:1668-1740, 2190` | Hỗ trợ đầy đủ: `item_template`/`item_option_template` (`case -28` sub `8`, lưu RMS `NRitem0..2, NRitem100, NRitem101`); `part` (`NR_part` trong `createData`, đọc ở `GameScr.readPart()`); `icon` (`case -67`, lưu `zoomLevel + "Small" + id`); `effect` (`case -66`). |
| **7. Tải động `tile_map_data` (map mới Sprint 1 + 2)** | `PASS` | `Controller.cs:3137-3146, 4862-4903`; `TileMap.cs:616-628`; `Service.cs:1932`; `Resources/mymap/` (**0 file**) | `Resources/mymap/` không chứa file map nhúng cứng nên 100% map tự bắt exception ở `loadMapFromResource` → gọi `Service.gI().requestMaptemplate(TileMap.mapID)` → nhận `case -28` sub `10` từ Java `DataGame.sendMapTemp`. Hoạt động tốt cho `145, 153, 154, 155, 165, 166, 183–185` mà không cần nhúng map cứng. |
| **8. Dữ liệu Danh hiệu (`data_badges`)** | `PASS` | `Controller.cs:5871-5889`; `Char.cs` (`applyBadgeEffect`, `paintBadgeTierRing`, `setDanhHieu`); BE `scripts/sprint4a_preflight_patch.sql` | Đã harden handler `msg 24 sub 2` (`1bb63428b`): bỏ gọi thừa `banner_` (`CMD 66`), cập nhật trực tiếp lên `Char` trong map (TTL tối thiểu `12s` chống chớp với heartbeat `10s` của server), vẽ vòng danh hiệu cấp `0 → 5`, và sửa `setDanhHieu` hết ghi đè tham số. **BE đã chuyển `idEffect` danh hiệu `19` (*Kẻ phá Ngục Tù*) từ `217` (thiếu file) → `230` (có đủ `DataEffect_230` & `ImgEffect_230.png` `x1..x4`).** |
| **9. `cmd 120` — Link web động & đồng bộ Boss live (`bb40aeabc`)** | `PASS` | `Mod/DynamicLinkManager.cs:1-177`; `Mod/Boss.cs:96-140`; `Mod/ModMenu/CyberModUI.cs`; `Controller.cs:123-125` | **Đã smoke test live trên JDK 17 (`fa99ac86f`):** tài khoản thường nhận `isAdmin=false`, `100` boss đều `zoneId=-1`, `sub 2` bị từ chối; tài khoản Admin nhận `isAdmin=true`, trả đúng `zoneId` thật, `sub 2` lưu & khôi phục `Config.properties` thành công. |
| **10. `ServerEndpointConfig` & đồng bộ route `web/`** | `PASS` | `Mod/ServerEndpointConfig.cs:8-25`; `web/mod/server_extra.php`; `web/matkhau/` | Đã tồn tại `web/mod/server_extra.php` và `web/matkhau/` trên repo `web`, khớp với cấu hình `PROD_BUILD` (`https://trathutuoitho.online/mod/server_extra.php`, `/matkhau`). |
| **11. Hook sẵn cho P1/P2 (Aura, Bóng mờ, PetFollow, Scale, Map/Oxy/Arrow)** | `PASS` | `Char.cs`; `mGraphics.cs`; `FrameImage.cs`; `Panel.cs`; `TileMap.cs`; `GameCanvas.cs`; `SmallImage.cs`; `RadarScr.cs`; `BackgroudEffect.cs`; `Mod/P2ExpansionHooks.cs` | Đã hoàn tất toàn bộ hook client (`1bb63428b`, `aa96a04b2`, `c954954f4`): trigger bóng mờ `styleId 0..3`, Aura đổi màu 5 bậc theo thẻ Radar + badge `Aura B<tier>`, `bodyScale` neo chân nhân vật, ô hành trang động `>10`, sửa hướng `PetFollow`, tuyết Noel fallback + `GraphicsReducer`, chống crash map/background mới, `SmallImage.EnsureSlot`, mũi tên chỉ đường nhấp nháy & thanh Oxy (có lệnh chat test local `p2help`, `p2scale`, `p2aura`, `p2shadow`, `p2badge`, `p2breath`, `p2arrow`, `p2snow`, `p2reset`). |

### Cải tiến hạ tầng & nền tảng ngoài kế hoạch ban đầu (`origin/client-unity`)

| Commit | Hạng mục | Nội dung chính |
|---|---|---|
| `042af9a7c` · `3fad4fd44` · `d4da4a83d` | CI/CD Unity `2022.3.62f1` | Tách export iOS (Ubuntu) khỏi đóng gói Xcode IPA (macOS), tự xuất artifact `.alf` kích hoạt bản quyền, đặt mặc định `useCustomKeystore = false` khi build Android không truyền keystore. |
| `b88954576` | Tối ưu hiệu năng Android | Gỡ gate `paintCount <= updateCount` trong `Main.cs`, tắt upload GIF logo động trên mobile (dùng ảnh tĩnh `Brand/logo_emblem`), ưu tiên `OpenGLES3` + tắt `Swappy`, khóa 60 FPS (`vSyncCount = 0`), tối ưu `CyberModUI.cs`. |
| `d819d1f02` | Vá tải tài nguyên & mạng | Sửa race condition `CMD -92` xóa nhầm RMS lần đầu tải, chống short-read ở `Session_ME` / `Session_ME2`, ghi `Rms.cs` an toàn (atomic), thêm retry flow (`case 8883`) tự tải lại khi rớt mạng thay vì đá văng game. |
| `9617a0244` | Hoàn thiện bản iOS | Chuyển `IsAndroidBuild()` → `IsMobile()` để iOS lưu đúng `PersistentDataPath`, tính đúng `zoomLevel` & 60 FPS, thêm null-guard `FileChooser` ở `CustomBackground.cs`, thêm `.github/workflows/package-ios-from-release.yml`. |
| `5ed5f856f` · `f325f98f8` · `63af38fe7` · `7e24a6957` | Build iOS IPA `macos-15` & camera fix | Clamp `TileMap`/`GameScr` camera (sửa giật khung Nhà Gôhan → Làng Aru), bỏ push trigger CI lỗi; đóng gói thành công **`TraThuTuoiTho-unsigned.ipa`** (69.39 MB, ARM64 Mach-O) qua GitHub Actions `macos-15`. |
| `56ea11444` · `ede8e1f75` | Sửa leak & stability Unity | Vá rò rỉ GPU/RAM texture trong `mGraphics.cs` (deferred destroy), sửa `Boss.cs` trùng map / div-0, `AutoLogin.cs` `% 0f`, `Xmap*` null guards, `CustomGraphics.cs:148` (`TryGetValue`). Đã rebuild đồng bộ **APK** & **Win64 Release**. |
| `1bb63428b` · `f85bd82bd` | Hoàn thiện P1 & UI Đệ tử | Trigger bóng mờ `styleId 0..3`, Aura 5 bậc màu theo thẻ Radar (`drawRegionTinted`/`drawFrameTinted`), handler `data_badges` `msg 24 sub 2` + vòng bậc `0→5`, null-guard & refresh UI Đệ tử khi `CMD -107` về. |
| `aa96a04b2` · `c954954f4` | Hooks P2 & `build_ios.ps1` | Chống crash map/background tương lai, `bodyScale`, ô hành trang động `>10`, mũi tên chỉ đường, thanh Oxy, `SmallImage.EnsureSlot`, fix hướng `PetFollow`, tuyết Noel fallback + `GraphicsReducer`, nhóm Xmap `Sự kiện`, script 1 lệnh `ci/build_ios.ps1`. |
| `7ed0d75fb` | Deep Audit rớt map & frame drop (26 file) | Vá `cyStartFall` rơi xuyên sàn khi qua map, `loadInfoMap` so `pxw`, `TileMap` wrap hàng & fallback đáy, swept 4px floor check, `Main.cs` gate `Repaint`/network, `CustomGraphics` leak `Texture2D`/`RenderTexture`, `mGraphics` `solidTextures`, `SmallImage` dedup 30s, cap `Effect*`, cache `GUIStyle` `Boss.cs`, nâng `Controller.cs:4144` lên `readUnsignedByte()` (`0..255` quái), sửa `AutoGoback`/`AutoTrain*`/`anhat` toggle, xóa sạch 42 dòng exception giả `CommonModData` (`Player.log`: 841 → 40 dòng, **0 exception**). |
| `client-j2me @ c15f651d3` | Harden J2ME JAR | Vá tải dữ liệu (`CMD -92`/`-74`, retry `8883`), vá lỗi partial TCP read `MessageCollector.java`, rebuild & smoke-test `TraThuTuoiTho.jar` (`1,896,618` B, 0 stderr). |
| `7503d8660` | Fix giật chuyển map | Chặn bão `CMD -32`/`-67` phía client (`BgItem.IsVersionMatch`, `SmallImage` bỏ qua `0`), giữ LRU `BgItem` RAM, bỏ `UnloadUnusedAssets`/`GC.Collect`/`mSystem.gcc()` đồng bộ, sửa gọi đúp `switchToMe()` (`CMD -39`), throttle `openUIZone`, bỏ `Thread.Sleep` khi còn buffer, `Fixed Timestep` `0.0333333` (`30 Hz`), `cmxMin=0` cho map nhỏ. Đã build release `win64-v2.4.1-prod`. |
| `f21f3f3a6` · `client-j2me @ 6a6a2bf6b` | Đóng blocker `>127` & hook P2 | Unity: `MobTemplate.mobTemplateId` → `int`, `Controller.cs` `readUnsignedByte()` cho mob/npc + guard, `Char.cs` đọc option `255` Afterimage + ID `1913–1916, 1920–1922` + `"ultra ego"`, `P2ExpansionHooks.OnMapLoaded` tự bật `bodyScale=0.72` (map `194–200`) & tắt Oxy khi rời `197`. J2ME: `readUnsignedByte()` cho mob/npc + bounds-guard `case 11`, rebuild `TraThuTuoiTho.jar` (`1,852.2 KB`). Đã test live với BE `924b104a4` (`NRdataVersion=10`, `NR_part=88,125 B`). |
| `8a28795f0` | Vá nền đen, LRU TileSet, hitch `gcc()` & VRAM leak (8 file) | `Image.cs` (`isOwnedRuntimeTexture`), `mGraphics.cs` (`QueueDestroyTexture`/`QueueDestroyImage` an toàn không phá asset `Resources`), `mSystem.cs` (chặn `gcc()` trong `GameScr`, bỏ `GC.Collect()` đồng bộ & throttle 120s ngoài gameplay), `Panel.cs` (dispose `imgMap`), `GameCanvas.cs` (fallback `skyColor` thay vì đen, bounds-guard nhánh `typeBg >= 20`, fallback bỏ `-bgType`, sample `colorTop/colorBotton` cho layer fallback & hủy texture BG cũ), `TileMap.cs` (LRU cache 6 tileset, fix `isHighterMap` dùng `highterId.Length`, tái dùng `firstTile`), `Char.cs` (null/empty guard `Arr_Head_2Fr`), `SmallImage.cs` (dispose khi eviction `lowGraphic`). Đã build Win64 Dev (`UNITY_EXIT=0`) & smoke test `Player.log` `0` lỗi/exception. |
| `e4b0f75c3` | Xmap Sprint 4B (`193 / 197 / 200`) | Bổ sung `LinkMapsXmap.bytes` (`0→193` GokuSSJ NPC `60` menu `1`; `154→193` Whis NPC `56` menu `6`; `193→154` waypoint `0`), `AutoLinkMapsWaypoint.bytes` (`193 197 200`), `GroupMapsXmap.bytes` (`Vũ Trụ 6 & Ma Giới`), nâng min capacity `XmapData.cs` `200→256`. Đã build Win64 Dev (`UNITY_EXIT=0`), smoke test sạch `Player.log` (`0` lỗi) với BE `4aba5aadf` (`icons=16769`, `map_template=172`). **Bug BE cần vá:** `scripts/fix_maps_166_and_npc_positions.sql:13` (Map `143` `waypoints`) bị double-escape `\\"` gây `NullPointerException` tại `Manager.java:845` *(BE đã vá tại `6a7b695d1`)*. |
| `567bc7578` | Sync FE Sprint 5–9 (`195/196`, BT4 `11`, `cmd 120 sub 4/5/6`) | Xmap Sprint 5 (`0→195` NPC `60` menu `2`, `154→195` NPC `56` menu `7`, `195→154` wp `0`, auto wp `195 196`, nhóm `Tháp Vô Tận 167/169–173`), `Char.cs` (`fusion == 6 \|\| fusion == 11` cho BT4), thêm `Mod/Cmd120ExtHandler.cs` (`CLIENT_CAP_BITS=0x07`, khớp byte-for-byte `ServerManager.java:404-556`), route `Controller.cs:123` + `DynamicLinkManager.cs`, HUD server-driven trong `P2ExpansionHooks.cs` (Oxy Map `197` + buff `1993`, Tháp Vô Tận pill/HP boss/modifier chips, Toast + badge `Quà: N`). Build Win64 Dev (`UNITY_EXIT=0`, `1m50s`) & smoke test `Player.log` `40` dòng `0` lỗi với BE `61b1cf9fb` (`183` map, `256` option, `39` badge). |
| `8dc59cbaa` | Polish HUD, Xmap fallback & Release `win64-v2.4.2-prod` | Dời Oxy Map `197` xuống Bottom-Center (`y = h - 68`) & Pill Tháp Vô Tận xuống `y = 44` (tránh chạm thanh `Menu [X]`), thêm fallback quét nhãn menu `"(Map 193)"`/`"(Map 195)"` trong `Pk9rXmap.cs`, nâng nhãn `CyberModUI.DISPLAY_VERSION = "2.4.2"` (giữ nguyên `GameMidlet.VERSION = "2.4.0"`). Đã build **Win64 Dev** (`0` lỗi), **Win64 Prod** (`63.05 MB` ZIP), **Android APK** (`78.44 MB`), và publish GitHub Release **`win64-v2.4.2-prod`** kèm **Win64 ZIP + APK + JAR** (`6a6a2bf6b`). Đã kéo & chạy local BE **`b862dce9a`** (`634` file Java, `EXIT=0`). |
| `ed9f2ac9e` | Mở khóa `ListCharsInMap`, clickable Toast & iOS `ios-xcode-v2.4.2` | `Mod/ListCharsInMap.cs` (cache `GUIStyle` theo `zoomLevel`, guard div-by-zero `hpFull`/`maxPlayer`, guard `listChars.Count`), `Mod/GameEvents.cs` (`Update` + `Paint` + `UpdateTouch`), `ModMenuMain.cs` (mở khóa `ShowCharList_Toggle` & `ShowPetInCharList_Toggle`), `P2ExpansionHooks.UpdateTouch()` (click Toast/Badge mở `/ho-chieu.php`). Đã build Win64 Dev (`0` lỗi `Player.log`) trên BE **`43c476071`** (`vsItem=19`, `fix_chichi_shop_combined.sql` `EXIT=0`), export Xcode iOS + upload đủ 6 chunk & đẩy tag **`ios-xcode-v2.4.2`** kích hoạt `macos-15` đóng gói `.ipa`. **Bug BE cần lưu ý (`43c476071`):** `src/data/ItemData.java:26` clamp `optCount = Math.min(255, Manager.ITEM_OPTION_TEMPLATES.size())` — với `256` option (`0..255`), dòng này **cắt mất option cuối `255` (Afterimage)**. |

> **Lưu ý phối hợp BE trước Sprint 4/5 (xem chi tiết tại [`CONTENT_EXPANSION_PLAN_MAPS_MOBS_BOSSES_SKINS.md`](CONTENT_EXPANSION_PLAN_MAPS_MOBS_BOSSES_SKINS.md) Section 0):**
> 1. **`mob_template > 127` (`DONE` trên cả Unity & J2ME):** Unity `f21f3f3a6` (`MobTemplate.mobTemplateId` → `int`, `Pk9rPickMob.AddOrRemoveMonsterTypeAutoAttack(int)`, `Controller.cs` dùng `readUnsignedByte()` cho cả `createMap` & `loadInfoMap` kèm bounds-guard) và J2ME `6a6a2bf6b` (`Controller.java` dùng `readUnsignedByte()` + guard `case 11`, rebuild `TraThuTuoiTho.jar`).
> 2. **Xác minh BE `924b104a4` (`PASS` live):** Đã test live Unity Dev với BE `924b104a4` (`127.0.0.1:14445`) — tự tải `NRdataVersion=10`, `NR_part=88,125 B` (sửa lỗi `part 1999`), tương thích `CMD -93/-77` precomputed (`icons=16767, bgItems=597`), `60 FPS`, `0` lỗi `readPart`/gameplay.
> 3. **Map `168`:** đã vá SQL trong `scripts/sprint4a_preflight_patch.sql` *(copy từ `map 129`, khớp 12 boss ĐHVT)*.
> 4. **Icon `20097`:** đã vá SQL trong `scripts/sprint4a_preflight_patch.sql` *(đổi `1851` Broly Nes → `12272` Broly Base đủ `x1..x4`)*.
> 5. **Asset P1/P2 chờ BE tạo:** BT4 (3 part), 15 món + 5 mảnh ĐTS, Mảnh & 2 part Jiren trưởng thành, lắp ráp SQL 24 bộ cải trang `IconNew/` (`1871–1894`) theo `docs/PLAN_COSTUMES_ICONNEW.md` *(riêng `data_badges` `19` đã đổi `idEffect 217 → 230`; **Đá nâng cấp `+10` `1960`** đã có trên BE + DB kèm công tắc live **`FEATURE_UPGRADE_PLUS_10`**, mặc định `false`)*.
> 6. **Tối ưu server `DataGame.sendRes`:** đã hoàn tất — chuyển sang `Files.readAllBytes` để giảm ~14× GC churn (`~1.45 GiB → ~100 MB`).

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
- [x] Cập nhật `LinkMapsXmap.bytes`, `AutoLinkMapsWaypoint.bytes`, `GroupMapsXmap.bytes` cho `145, 153, 154, 155, 165, 166, 183–185` (`120d7d326`).
- [x] Xác minh chính xác `indexMenu` của NPC `60` (GokuSSJ `0`), `83` (Dr. Myuu `0`), `13` (Quy Lão Kame `0 -> 2`), `47` (GiuMaDauBo `4`), `44` (Ôsin `1 -> 0`) — khớp 100% Java BE.
- [x] Sửa `(int)exps[i]` → `long` trong `GameScr.cs:1205` (`120d7d326`).
- [x] Sửa lỗi đảo `X`/`Y` trong `g.setClip(...)` ở `Panel.cs:5438, 5454` (`120d7d326`).
- [x] Format `NinjaUtil.getMoneys(...)` cho các dòng stat thô trên `Panel.cs:1446-1450, 5432, 5608-5618, 5832-5833` (`120d7d326`).
- [x] Kiểm thử thực tế Đệ tử (`CMD -107` wire bytes khớp 100%, 0 EOF; `f85bd82bd` guard null & refresh UI khi `-107` về; `GameEventHook.cs:229, 235` tự mở `setTypePetMain()`).
- [x] Xác nhận BE vá `src/services/Service.java:1613` (`writeByte(sizeSkill)`).
- [x] Xác nhận team Web bổ sung `/mod/server_extra.php` và `/matkhau` (đã có `web/mod/server_extra.php` & `web/matkhau/`).
- [x] Smoke test `cmd 120` sub `1 / 2 / 3` với Server JDK 17 (`fa99ac86f`) cho cả acc thường (`isAdmin=false`, `zoneId=-1`, chặn `sub 2`) và acc Admin (`isAdmin=true`, `zoneId` thật, đổi & khôi phục `Config.properties`).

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
- [x] Thêm hiệu ứng tia viền/glow riêng cho Option `72 == 10` tại `Panel.cs:9404` và `Item.cs:207-214, 246, 284` (`120d7d326`).
- [x] Nâng cấp engine bóng mờ (`List<AfterimageFrame>` tối đa 5 bóng) trong `Char.cs` cho 4 chủ đề (Sao đen / Whis / Halloween / Noel) + toggle `GraphicsReducer.Level >= Level2` (`120d7d326`).
- [x] Nối trigger truyền `styleId` `1/2/3` (Whis / Halloween / Noel) theo cải trang/buff/sự kiện khi gọi `createShadow(...)` (`1bb63428b`).
- [x] Bổ sung Aura đổi màu theo cấp thẻ Radar (`1bb63428b`, `c954954f4` + badge `Aura B<tier>` trong `RadarScr.cs`).
- [x] Thiết kế & ghép packet handler `data_badges` (vòng danh hiệu cấp `0 → 5`) trong `Controller.cs` + `Char.cs` (`1bb63428b`).
- [ ] *(Chờ BE/Asset)* Xác minh icon/part nạp động qua `NR_part` & `case -67` cho: `DataEffect_217`, Đá cấp 10, BT4 (3 part hợp thể), 15 món + 5 mảnh ĐTS, Mảnh Jiren + 2 part Jiren.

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
- [x] Chống crash `tileID`/`bgID` cho map mới (`aa96a04b2` — `TileMap.loadMap` bỏ `exit()`, `GameCanvas.loadBG` fallback `/bg/b00.png`).
- [x] Hoàn thiện hook Client P2 (`aa96a04b2`, `c954954f4`): mũi tên chỉ đường nhấp nháy, thanh Oxy biển, `bodyScale` neo chân nhân vật & đệ tử, ô hành trang động `>10`, tuyết Noel fallback + `GraphicsReducer`, `SmallImage.EnsureSlot`, fix hướng `PetFollow`, nhóm Xmap `Sự kiện (126)`.
- [x] Lập bản thiết kế ID trống an toàn trên MySQL `nro` cho toàn bộ 15 map / 15 quái / 8 boss / cải trang mới (`CONTENT_EXPANSION_PLAN_MAPS_MOBS_BOSSES_SKINS.md`).
- [ ] *(Chờ BE/Asset)* Nạp & test map `186–200`, `part` Goku UI Sign / Perfected UI, 4 map Làng Giáng Sinh & GLT cấp 6, 6 map Vũ Trụ 6, 7 map Ma Giới & 4 minigame Ma Giới.

---

## Phần C — Bàn Giao FE: Đồng Bộ Phase 0, SKH Thần Hủy Diệt & Sprints 6–9 (`main @ 43c476071` · `web @ 9541d1b`)

> **Trạng thái BE (25/12/2026):** Toàn bộ **M1–M4** (`ee0d9fd0c` → `a74fd1d6f`), gộp VPS (`b862dce9a`), và vá **`SHOP_CHI_CHI` / 8 hộp quà VPS / `ItemData` `0..254` / `vsItem=19`** (`43c476071`) đã push. **Tất cả 28 cờ mới Sprint 6–9 mặc định `false`** nên Client cũ vẫn chạy bình thường. Chi tiết code mẫu copy-paste xem [`docs/research/13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md`](research/13_FE_UNITY_J2ME_IMPLEMENTATION_GUIDE.md).

### C1. Hạng mục bắt buộc làm ngay (P0 Sprint 5–9)

1. **Auto-reload RMS theo `DataGame` mới (`43c476071`):**
   - Server đã nâng phiên bản: **`vsData = 14`**, **`vsMap = 6`**, **`vsItem = 19`** (`vsSkill = 1`, `vsRes = 1`).
   - Đảm bảo Unity & J2ME xóa/tải lại sạch `NRitem*`, `NRdata*`, `NRmap*` khi version tăng, không bị dính cache cũ (nhất là `NRitem0` cũ ở `vsItem = 18`).
   - *(BE đã vá xong các blocker cũ: `Whis.java:35` `217 → 230`, đồng bộ `New/data/map/tile_map_data/{193,195,196}`, sửa Map `143` double-escape, `HistoryTransactionDAO.java:87` `3L → 3`.)*
2. **Set Thần Hủy Diệt (`item_option_template 251–254`, 3 hành tinh) & trần Option THỰC `0..254` (tối đa `255` mục!):**
   - Option mới đã live từ `fe60c5e3f` (`[2]` +5% CM/+15% SDCM; `[4]` +25% SDCM & bỏ qua né Boss; `[5]` +35% sát thương Boss, xuyên 50% khiên & phá khiên x2).
   - **CẢNH BÁO QUAN TRỌNG — HARD CEILING `0..254` (`255` phần tử):** `Controller.cs:5689` đọc số lượng `iOptionTemplates` bằng `d.readUnsignedByte()` (tối đa `255`). Trước đó DB có `256` dòng (`0..255`) làm `ItemData.java:26` gửi `writeByte(256)` tràn về **`0`** → client cấp phát `new ItemOptionTemplate[0]` và crash/treo **`"Xin chờ"`**! BE (`43c476071`) đã chặn `Math.min(255, ...)` (`0..254`, giữ nguyên `251–254`) và **tạm tắt `option 255` (*Dư ảnh*)** trên 4 Boss expansion.
   - **Yêu cầu FE làm ngay:**
     - (a) Thêm guard an toàn `optionId >= 0 && optionId < GameScr.gI().iOptionTemplates.Length` khi đọc option vật phẩm trên cả **Unity & J2ME**.
     - (b) Nếu muốn bật lại `option 255` (và các option `> 254` sau này), phối hợp BE nâng giao thức `NRitem0` + option ID từ `readUnsignedByte()` → **`readShort()`** (có gate theo phiên bản client / bit năng lực `cmd 120`).
3. **Shop Chi Chi (`SHOP_CHI_CHI` — `43c476071`) & 8 hộp quà VPS:**
   - Shop Chi Chi hiện gộp sạch **21 món** (12 món VPS + 9 món Noel khôi phục); `1710` (`CT Android 21 Tiến Sĩ` có `head=-1`) nay BE gửi `writeByte(0)` để hiện icon thay vì khung trống `-1,-1,-1`; `1869` Giáp cấp 5 sửa thành `47:20000` & `9:60`; `1903` Thỏi Vàng NRJ đổi `TYPE 25 → 27`.
   - `ShopService.java` đã clamp `option.param` trong `[-32768..32767]` ở cả 3 hàm mở shop.
4. **Hợp thể Porata 4 (`BT4`):**
   - BE đã chốt **`ConstPlayer.HOP_THE_PORATA4 = 11`** (tuyệt đối **KHÔNG** dùng `10`, vì `10` là `HOP_THE_GOGETA`!).
   - FE kiểm tra lại mọi chỗ switch/hiển thị `typeFusion == 11` cho BT4 và giữ nguyên `10` cho Gogeta.
4. **Cập nhật Xmap Sprint 5 (`195 ↔ 196`)** trong `GameProject/DragonBoy/Assets/Resources/TextData/`:
   - `LinkMapsXmap.bytes`:
     ```text
     0 195 1 60 2
     154 195 1 56 7
     195 154 0 0
     ```
     *(Khuyến nghị thêm fallback trong `XmapController.cs` quét nhãn menu chứa `"(Map 195)"` / `"(Map 193)"` để không lệch index nếu Admin tắt `FEATURE_NEW_MAPS_193_200`.)*
   - `AutoLinkMapsWaypoint.bytes`: thêm `195 196`.
   - `GroupMapsXmap.bytes`: bổ sung `195 196` vào nhóm `Vũ Trụ 6 & Ma Giới|U6 & Demon Realm`.

### C2. Giao thức `cmd 120` Sub `4, 5, 6` (`FEATURE_CMD120_EXT`, mặc định `false`)

> Khớp **100% byte-for-byte** với `src/server/Controller.java:700-733` và `src/server/ServerManager.java:404-556`.
> **Lưu ý quan trọng:** `sub 1` **KHÔNG** đọc `capBits`! Để đăng ký nhận `sub 4/5/6`, FE gửi thẳng `[byte 4|5|6]` kèm optional `[int capBits]`; BE tự bật bit tương ứng (`0x01` / `0x02` / `0x04`) và gửi ngay snapshot đầu tiên. **J2ME giữ `capBits = 0` để tiết kiệm RAM.**

| `sub` | Hướng | Payload chính xác (sau `[byte sub]`) | Gắn UI trên Unity |
|:---:|:---:|---|---|
| **`4`** | C→S | *(optional)* `[int capBits]` — BE tự bật `0x01` | Gửi khi vào Map `197` / đăng nhập |
| **`4`** | S→C | `[byte ver=1][bool active][byte oxyPct 0..100][int buffTtlSec][byte flags]` (`bit0=safe y<=384`, `bit1=ngạt`, `bit2=buff 1993`) | `P2ExpansionHooks.SyncOxyFromServer(...)` |
| **`5`** | C→S | *(optional)* `[int capBits]` — BE tự bật `0x02` | Gửi sau khi đăng nhập |
| **`5`** | S→C | `[byte ver=1][byte eventType (0=snap,1=toast,2=badge)][short claimableTotal][short bpUnclaimed][short dailyUnclaimed][short bpLevel][int bpXp][int bpXpNext][bool vipActive][UTF toastTitle][UTF toastBody][short iconId]` | Chấm đỏ Hộ chiếu/NV ngày + Toast (`eventType == 1`) |
| **`6`** | C→S | *(optional)* `[int capBits]` — BE tự bật `0x04` | Gửi khi vào sảnh `167` / đăng nhập |
| **`6`** | S→C | `[byte ver=1][bool active][short floor][short timerRemainSec][short bossHpPct (-1 nếu thường)][byte modCount] × {[byte modId][short modParam]}[byte flags]` (`bit0=party`, `bit1=pause`, `bit2=bossFloor`, `bit3=cleared`) | HUD Tháp Vô Tận (F100 Boss timer `240s`) |

*(Bit `0x08` / `sub 7` heartbeat và bit `0x10` `long` HP/MP/Dame **chưa bật trên BE** — FE chưa gửi/chưa dùng.)*

### C3. Registry ID & Route Web đã chốt (Zero-Collision)

| Loại | Dải ID / Route | Ghi chú |
|---|---|---|
| `item_template` | **`1896–1904` (LIVE VPS — giữ nguyên: `1896–1898` Hộp VIP Day, `1899` Ngôi sao tinh tú, `1900` Ghost Rider, `1901` Capsule CT VIP, `1902` Hộp Quà Thiên Sứ, `1903` Thỏi Vàng NRJ, `1904` Giáp tập luyện cấp 6)**, `1905–1920` (BP/Retention/Badges), `1921–1929` (Chợ Đen/Pet 2.0), `1930–1932` (BT4), `1940–1959` (ĐTS), `1960` (Đá `+10`), `1964–1979` (Codex/Pity/WB/Trivia), `1980–1983` (Newbie/Mentor), `1984–1989` (VIP/GiftCode), **`1990, 1991, 1993` (S5 remapped từ `1896–1898`: CT Future Gohan, CT Vegeta Giáp Đen, Bình Oxy)**, **`1994–1997` (S6 remapped từ `1901–1904`: Rương Hộ Chiếu I/II/VIP, Thẻ +250 XP Hộ Chiếu)** *(giữ nguyên `1992`, `1999`)* | Tất cả `power_require` của ĐTS `1940–1954` đã clamp `2_000_000_000` (an toàn `int32`). |
| `item_option_template` | `251–254` (Set THD), **`255` (Afterimage — tạm tắt trên BE do trần `readUnsignedByte()` `255` phần tử `0..254`)**, `39 / 172 / 188–190` (Pet 2.0 / Ascension) | **Trần thực `0..254` (255 dòng)** cho tới khi nâng `readShort()`. |
| `data_badges` | `#10–11, #20–24` (S6, eff `231–237`), `#25–27, #29` (PvP/Clan, eff `238,239,241,244`), `#28` (CS5, eff `245`), `#30–34` (Codex, eff `246,248,249,252,254`), `#35–36` (Newbie/Mentor, eff `250–251`), `#37–40` (VIP, eff `201,202,204,205`) | Hiển thị qua `msg 24 sub 2` sẵn có. |
| `map_template` | `167, 169–173` (Tháp Vô Tận — đã có file đĩa), `186–188` (Bang Chiến — chưa có file đĩa, giữ commented trong Xmap) | `tile_map_data/{193,195,196}` đã đồng bộ. |
| `BossID` | `-970..-979` (Tháp), `-980..-986` (Guild Boss), `-987` (War Guardian), `-988..-992` (World Boss Co-Op) | Không đụng `-960..-963` cũ. |
| `task_main_template` | `36–46` (`task_sub_template 166–218`) | BE giữ mặc định `MAX_ACTIVE_MAIN_TASK = 35` (clamp `28..45`). |
| Route Web mới (`web @ 9541d1b`) | `/ho-chieu.php`, `/retention.php`, `/bang-hoi.php`, `/radar-boss.php`, `/admin/api_bi.php` | Đều tự ẩn trên navbar khi cờ `FEATURE_* = false`. |

### C4. Checklist Nghiệm Thu FE (Unity & J2ME)

- [ ] Verify Unity & J2ME tự tải lại dữ liệu sạch với **`vsData=14, vsMap=6, vsItem=19`** (`NRitem0` nạp đủ **`255` option `0..254`**, `0` crash `readPart`/`readItem`/treo `"Xin chờ"`).
- [ ] Thêm guard `optionId >= 0 && optionId < iOptionTemplates.Length` trên **Unity & J2ME**; lên kế hoạch nâng `readShort()` nếu muốn mở lại `option 255` (*Dư ảnh*).
- [ ] Verify mở **`SHOP_CHI_CHI`** (21 món: `1710` hiện icon thay vì khung trống, `1869` Giáp cấp 5 hiện `Giáp+20000` & `60 phút`, `1903` là `TYPE=27`).
- [ ] Verify hiển thị **Set Thần Hủy Diệt (`251–254`)**, không có hardcode option `> 254`.
- [x] Verify hợp thể **BT4 dùng `typeFusion == 11`** (`Char.cs`, `567bc7578`, giữ nguyên `10` cho Gogeta).
- [x] Cập nhật Xmap Sprint 5 (`195 ↔ 196` + nhóm `Tháp Vô Tận 167, 169–173`, `567bc7578`). *(Fallback nhãn `"(Map 195)"` trong `XmapController.cs` sẽ làm thêm nếu Admin cần tắt `FEATURE_NEW_MAPS_193_200`.)*
- [x] Viết `Mod/Cmd120ExtHandler.cs` trên Unity theo **đúng luồng đăng ký `sub 4/5/6`** ở mục C2; nối `P2ExpansionHooks` (Oxy HUD, BP/Quest badge + toast, Endless Tower HUD `240s`) (`567bc7578`).
- [ ] Giữ `capBits = 0` trên J2ME; xác nhận tương thích ngược khi `FEATURE_CMD120_EXT = false` và khi `= true`.
- [ ] Build & smoke test Win64 / Android / iOS / J2ME (`0` exception trong `Player.log`) trước khi bật lần lượt từng cờ trên VPS. *(Đã pass Win64 Dev `567bc7578`, `UNITY_EXIT=0`, `0` lỗi `Player.log`.)*

> **Lưu ý Bug BE phát hiện khi compile & migrate local `61b1cf9fb` (25/12/2026):**
> 1. ~~`src/database/HistoryTransactionDAO.java:87`~~ — **ĐÃ VÁ (`7d7e24cdf`)**: đổi `3L * 24 * 60 * 60 * 1000` → `3 * 24 * 60 * 60 * 1000` (`int`).
> 2. **Thứ tự SQL trên DB chưa có `web_event_state`:** phải chạy `scripts/event_npc_and_guides_patch.sql` trước `scripts/phase0_db_repair.sql` (nếu không báo `ERROR 1146: Table 'nro.web_event_state' doesn't exist` ở dòng `199`).
>
> **Cập nhật đồng bộ BE (25/12/2026 — Nối dây 16 hoạt động Bài `#131` & phản hồi `5a51b237c`):**
> 1. **Menu NPC mới (0 dịch chuyển index Xmap):** BE đã nối toàn bộ hoạt động Sprint 6–9 vào `src/services/ActivitiesHubService.java` (menu ID riêng `9600..9649` qua `CON_MEO`) và gắn 3 lối vào ở **cuối cùng** của menu gốc: **Santa** (`"Hoạt động & Quà mới"`), **Bà Hạt Mít Map 5** (`"Rèn nhanh & SKH"`), **Quy Lão Kame Map 5** (`"Câu cá & Hoạt động"`). Xem đầy đủ ma trận & kế hoạch BE/FE tại [`ACTIVITIES_WIRING_AND_HANDOFF_PLAN.md`](ACTIVITIES_WIRING_AND_HANDOFF_PLAN.md).
> 2. **Phản hồi báo cáo `5a51b237c` (`ItemData.java:26` `optCount=255`):** Giao thức NRO gốc ghi số option bằng `writeByte(optCount)` (1 byte, max `255`); nếu gửi `256` sẽ tràn về `0` khiến client mất toàn bộ option. Vì vậy BE giữ clamp `Math.min(255, ...)` (`0..254`, option `255` Afterimage đã comment trên Boss mở rộng) cho tới khi BE + Unity + J2ME cùng nâng đồng thời lên `writeShort / readShort`.

---

### C5. Kế Hoạch Triển Khai FE Cho 16 Hoạt Động Bài `#131` & Kiểm Toán Đủ Bộ Icon (`x1 / x2 / x3 / x4`)

#### 1. Kiểm toán đầy đủ bộ Icon & Map (Xác nhận `0` file thiếu)
- **`74/74` icon duy nhất trên toàn bộ 27 file SQL đã đủ 4/4 độ phân giải (`x1 / x2 / x3 / x4`)** trong git `HEAD:data/icon/` và trên đĩa `New/data/icon/` (**`0` thiếu**).
- **2 Custom Icon thiết kế mới:**
  - **`29320`** (*Túi Ngọc Rồng Băng* `#1895`): `x1=1,304 B`, `x2=4,540 B`, `x3=8,993 B`, `x4=15,526 B` (**ĐỦ 4/4**).
  - **`29321`** (*Giáp Tập Luyện Cấp 6* `#1904` — diện mạo mới): `x1=1,406 B (22×22)`, `x2=4,372 B (44×44)`, `x3=8,463 B (66×66)`, `x4=13,688 B (88×88)` RGBA nền trong suốt (**ĐỦ 4/4**).
- **56/56 vật phẩm mới Sprint 6–9** (`1905–1929`, `1964–1989`, `1994–1997`) + Sprint 5 (`1930–1932`, `1940–1960`, `1990–1993`): **ĐỦ 4/4** độ phân giải.
- **Data versions:** `vsData=14, vsMap=7, vsSkill=1, vsItem=21, vsRes=1`.
- **Tile map Bang Chiến `186, 187, 188`:** đã đồng bộ đủ trên `data/map/tile_map_data/` & `New/data/map/tile_map_data/` (`185/185` parity).

#### 2. Checklist Thực Thi FE (P0 → P2)
- **P0 — Data, Icon & Menu Compatibility:**
  - [ ] Tải sạch `vsMap=7, vsItem=21` (xác nhận không còn treo `"Xin chờ"` sau bản vá `computeBalancedSplitIndex()` ~59.7 KB/chunk).
  - [ ] Verify icon `29320` (*Túi NR Băng*) và `29321` (*Giáp Tập Luyện Cấp 6*) hiển thị sắc nét trên `x1..x4` (túi đồ + khi mặc).
  - [ ] Verify 3 nút NPC mới ở **cuối cùng** (0 lệch Xmap cũ): **Santa** (`"Hoạt động\n& Quà mới"`), **Bà Hạt Mít Map 5** (`"Rèn nhanh\n& SKH"`), **Quy Lão Kame Map 5** (`"Câu cá &\nHoạt động"`) và submenu `CON_MEO` (`9600..9649`).
  - [ ] *(Tùy chọn)* Mở khóa nhóm Xmap `Bang Chiến (186–188)` — tile map đã đủ.
  - [ ] Giữ guard `optionId >= 0 && optionId < iOptionTemplates.Length` (phản hồi `optCount=255` từ `5a51b237c`).
- **P1 — UI / HUD Hoạt động:**
  - [ ] Đồng bộ badge/toast Hộp Thư (`cmd 120 sub 5`, click mở `/ho-chieu.php` hoặc `/retention.php`).
  - [ ] Đồng bộ HUD Tháp Vô Tận (`cmd 120 sub 6`).
  - [ ] *(Tùy chọn)* Nút nhanh Mod Menu cho Đố Vui (`A/B/C/D`), Thả/Giật Cần Câu Cá, lịch Boss TG (`20:30` T3/T5/CN) & Bang Chiến (`21:15` T3/T5/CN).
  - [ ] Xác nhận hiển thị chỉ số **Chuyển Sinh `CS1–CS5`**, **Đệ Tử 2.0**, và hợp thể **BT4 (`typeFusion == 11`)**.
- **P2 — Build & Smoke Test:**
  - [ ] Build Win64 / Android / iOS / J2ME (`capBits=0`), đi hết các menu **Santa / Bà Hạt Mít / Quy Lão Kame** với **`0` lỗi `Player.log`**.

> *(Chi tiết đầy đủ ma trận 16 hoạt động & đầu việc BE đã hoàn tất: xem [`ACTIVITIES_WIRING_AND_HANDOFF_PLAN.md`](ACTIVITIES_WIRING_AND_HANDOFF_PLAN.md).)*
>
> **Cập nhật BE Hoàn Tất Đợt 1 + 2 + 3 (25/12/2026 — Sẵn sàng cho FE Thứ 3 kéo về làm Mod tiếp):**
> - Đã thêm `src/boss/SprintEventBoss.java` (spawn thực thể vật lý cho **Tháp Vô Tận 100T**, **Boss Thế Giới**, **Boss Bang Hội 7T**, **Hộ Vệ Bang Chiến** `186–188`).
> - Đã thêm `EndlessTowerService.tickActiveTowers()` đẩy `cmd 120 sub 6` mỗi `5s` + wave 5 quái tầng thường.
> - Đã mở đủ **12 node Thiên Phú** (`9641–9643`), nối **Pet Bond EXP** (`Mob.java`), **Codex `onMapVisited`** (`ChangeMapService.java`), **PvP `recordKill` Bang Chiến** (`Player.java`), **SuperRank ELO duration thực**, và **scheduler tự mở Đố Vui** (`ServerManager.java`).
> - Đã xuất bản 2 bài hướng dẫn người chơi **`#133`** (`post_133_thap_vo_tan_boss_the_gioi_bang_chien.sql`) & **`#134`** (`post_134_chuyen_sinh_detu2_codex.sql`).
> - **Cam kết `0` phá vỡ FE:** `vsData=14, vsMap=7, vsItem=21`, `optCount <= 255`, `0` dịch chuyển index Xmap cũ, `74/74` icon `x1–x4` đầy đủ.

---

## Phần D — Bàn giao cho FE làm vào Thứ 3 (26/12/2026) — Tổng hợp Waves 1–17 & Hệ thống Aura 3 Lớp

> **Bối cảnh:** Tổng hợp toàn bộ kết quả nâng cấp, kiểm toán và vá lỗi **Waves 1–21 (26/12/2026)** — **`main`** (`640` file Java, **19 commits**, `dc7bc20dd..HEAD`) và **`web @ d180419`** (**8 commits**), Asset (`#285–#314`), SQL (`post_135_mega_audit_aura3_update.sql` draft) & bộ tự kiểm thử tự động (**`2,564 PASS / 0 FAIL`**, Suites 1–24). Chi tiết commit đầy đủ xem [`docs/AUDIT_REPORT_2026_12_26.md`](AUDIT_REPORT_2026_12_26.md). Tài liệu tách rõ: **(D1)** các tính năng chạy ngay `0` rebuild FE, **(D2)** **Tuesday FE Action Checklist (P0 / P1 / P2)** gọn rõ, và **(D3)** lưu ý vận hành / DB / kiểm thử trước khi deploy.
> - **DataGame hiện tại (`pre_deploy_gate.py`):** `vsData=14, vsMap=7, vsItem=22, vsSkill=1, vsRes=1` *(FE chú ý kiểm tra reload RMS nếu `vsItem` tăng `21 → 22`)*.

### D1. Đã hoàn tất & chạy NGAY trên Client hiện tại (KHÔNG cần rebuild FE)

#### 1. Hệ thống Hào Quang (Aura) 3 Lớp — Wingless `#289`/`#292` & Asset Sạch 100%
- **Chuẩn kỹ thuật tương thích 100% client cũ (`CMD -66` / `CMD -128`):**
  - **Z-order 3 lớp:** `#305–#314` (**Vòng Trận Pháp Mặt Đất**, `layer=0`) → `#285–#294` (**Lửa Sau Lưng**, `layer=0`) → Nhân vật → `#295–#304` (**Tia Sét Trước Mặt**, `layer=1`), `loop=-1, loopCount=1`.
  - **Chuẩn nhị phân:** `DataEffect_285..314` đủ **`30/30 == 215 B`**, lưới `4×4 = 16F`, `x1 = 248×252 <= 255`, neo `dx = -31, dy = -58`.
- **Nâng cấp đồ họa Wave 1 (`#330/#331`, `#358/#359`):**
  - **Wingless `#289` (*Phượng Hoàng Lửa*) & `#292` (*Thiên Sứ Thánh Quang*):** tái sinh từ vòm lửa **pure Dragon Ball Super** nhọn sắc nét — **ZERO wings**, đồng bộ `open_bottom: False`, chuyển động ngọn lửa vươn lên trong `scripts/generate_10_auras_285_294.py` *(đã bỏ path cứng, dùng env `NRO_AURA_ARTIFACT_DIR`)* và đã làm mới inline preview trên `docs/mockups/aura_studio_285_294.html`.
  - **Viền cell sạch tuyệt đối:** clamp 1px biên ngoài (`3.500` pixel ở `24` sheet `x1..x3` cũ `#285..#288, #290, #291, #293, #294`) về `alpha = 0` (giữ nguyên RGB & nội thất) → **`120/120` PNG sheets đạt `global_edge_max == 0`**.
  - **Đồng bộ gương:** **`150/150` SHA-256 parity** (`data/` ↔ `New/data/`, `miss=0, diff=0`).
- **Tích hợp Next-Gen Aura (`player_aura_prefs`, Combat Surge, Pet Sync, Top Royal):**
  - **Lưu bền vững `player_aura_prefs` (`src/database/PlayerAuraPrefsDAO.java`):** tự tạo bảng lazy (`ensureTable()`), **backoff `60s`** khi DDL/DB lỗi (không spam stack trace); **`saveNow()` chạy async** trên daemon `SAVE_EXECUTOR` kèm **cooldown `2s`/người chơi** (trong cooldown chỉ bật `auraPrefsDirty=true` để `PlayerDAO.updatePlayer()` ghi sau); nạp ở `src/database/beardev.java`, lưu đồng bộ khi thoát ở `src/database/PlayerDAO.java`.
  - **Dynamic Combat Aura (`<30% HP` — Huyết Chiến):** trong `Player.update()` (throttle `>=1500ms`) → `Service.checkDynamicCombatAura()`: khi `0 < HP < 30%`, tự bùng **#293 (*Huyết Ma Chiến Thần*)** full 3 lớp + báo 1 lần; khi hồi **`>= 35% HP`**, chết hoặc tắt tính năng sẽ trả về aura thường. Chọn thủ công trong `Santa` / `FeatureTestCommands` tự xóa `combatSurgeActive = false`.
  - **Pet Aura Sync:** đồng bộ đủ 3 lớp aura của chủ sang `pl.pet` cùng khu (và resend trong `sendEffAllPlayerMapToMe`); đã gắn hook dọn/đồng bộ ở `src/player/Pet.java`: `clearPetAura(master)` tại `goHome()`, `fusion*()`, nhánh map offline/`113`; `syncPetAura(master, true)` tại `unFusion()` và `joinMapMaster()`.
  - **Top 1–3 Siêu Hạng Royal Aura Fallback:** khi không ẩn/override và không có aura CT VIP / Full Set, tự cấp **`#294`** (Top 1), **`#285`** (Top 2), **`#287`** (Top 3) từ cache `super_rank` **TTL `60s`** chạy trên daemon `ScheduledExecutorService` (`TOP_ROYAL_SCHED`, lỗi thì **backoff `15s`**, chỉ tin cache sau khi `topRoyalCacheLoaded == true`).
  - **NPC `Tủ Hào Quang` tại `Santa` (Maps `5, 13, 20`):** đủ 10 preset, Mix-and-Match, `Tự động`, `Ẩn`, **toggle `Aura Đệ Tử: BẬT/TẮT`** và **`Huyết Chiến <30%: BẬT/TẮT`**, tất cả lưu qua `PlayerAuraPrefsDAO.saveNow()`.
  - **Lệnh chat aura (`src/server/FeatureTestCommands.java`):** `aura <285..294> [0|1|2]`, `aura <305..314>`, `aura mix <ring> <back> <front>`, `aura auto`, `aura off` *(đồng bộ `Santa`: chỉ gọi `removeActiveCustomAura`)*, **`aura pet on|off`**, **`aura combat on|off`**, **`aura save`**.
  - **Boss Phase 3-Layer Aura:** tiến hóa aura theo mốc máu (`HP <= 30%–50%`) cho `BrolySuperBoss`, `VegitoUltraEgoBoss`, `UltimateHearts`, `GogetaUIEgoBoss` và các world boss liên quan.

| Badge ID | Back (Lửa Sau) | Front (Tia Sét Trước) | Ring (Vòng Mặt Đất) | Tên Hào Quang (`data_badges`) |
|:---:|:---:|:---:|:---:|---|
| `41` | `285` | `295` | `305` | Hào Quang Bản Năng Vô Cực |
| `42` | `286` | `296` | `306` | Hào Quang Bản Năng Hủy Diệt |
| `43` | `287` | `297` | `307` | Hào Quang Siêu Xayda Thần Long |
| `44` | `288` | `298` | `308` | Hào Quang Thần Kiếm Băng Giá |
| `45` | `289` | `299` | `309` | Hào Quang Phượng Hoàng Lửa *(wingless)* |
| `46` | `290` | `300` | `310` | Hào Quang Lôi Thần Hắc Ám |
| `47` | `291` | `301` | `311` | Hào Quang Long Hồn Ngọc Lục Bảo |
| `48` | `292` | `302` | `312` | Hào Quang Thiên Sứ Thánh Quang *(wingless)* |
| `49` | `293` | `303` | `313` | Hào Quang Huyết Ma Chiến Thần *(Huyết Chiến `<30% HP`)* |
| `50` | `294` | `304` | `314` | Hào Quang Tinh Tú Vũ Trụ *(Top 1 Royal fallback)* |

#### 2. Lệnh QoL Người Chơi & Boss Top-3 Damage Summary
- **`src/services/PlayerQoLService.java` (gắn qua `src/server/Command.java`):**
  - **`checkset`** *(alias: `set`, `kích hoạt`, `kich hoat`, `skh`)*: quét null/size-safe `itemsBody` & `setClothes`, hiển thị tiến độ `X/5` từng set + aura 3 lớp mở khóa + phản ánh trung thực trạng thái `[ĐANG ẨN]` / `[BỊ GHI ĐÈ]` (`hideEquipAura`, `combatSurgeActive`, `customAuraOverrideId`, Cải Trang VIP, thứ tự ưu tiên set `5/5`).
  - **`bosstime`** *(alias: `bosslist`, `sanboss`)*: liệt kê tối đa `25` boss thế giới/mở rộng **đang sống**, lọc map hạn chế bằng helper chung `isRestrictedMap(int)`; **zero-leak** — **tuyệt đối KHÔNG lộ `zoneId`** cho người chơi thường (chỉ Admin thấy `(Khu X)`).
  - **`unstuck`** *(alias: `ketmap`, `kẹt map`, `gohome`)*: cooldown `60s`/người chơi; chặn khi chết, đang giao dịch, `cFlag != 0`, PvP/PK, cầm Ngọc Rồng, dính **CC** (`isMabuHold`, `useTroi`, `anTroi`, `isBlindDCTT`, `isStone`, `isSocola`, `isThoiMien`, `isStun`), hoặc ở map hạn chế (`isRestrictedMap` gồm phó bản, sự kiện, đấu trường `112/113/129`, tháp `173`, `isMapOffline`...). Dịch chuyển qua `changeMapInYard` + giữ trần `savedHp/savedMp` (**không hồi đầy máu miễn phí!**).
  - **`helpme` / `lenh`**: popup tổng hợp toàn bộ lệnh người chơi.
  - **Vá `#328` trong `Command.java`:** các lệnh đệ tử (`di theo`/`bao ve`/`tan cong`/`ve nha`/`bien hinh`) và `ten con la ` đã `return true;` (hết vọng ra chat thường).
- **Boss Top-3 Damage Summary (`src/boss/Boss.java`):** dùng `ConcurrentHashMap dmgLeaderboard` + `dmgNames` (dọn ở `joinMap`/`leaveMap`, quy sát thương `Pet` về `master`), phát **`"🏆 Top Sát Thương [<boss>]: 1. ... | 2. ... | 3. ..."`** cho người chơi trong khu khi boss chết (`>= 1` người gây sát thương). Đồng thời thu hẹp `synchronized (this)` ở cả `Mob.injured()` và `Boss.injured()` chỉ quanh delta HP/dead-state (giải phóng monitor trước khi gửi thưởng/packet).

#### 3. Nâng cấp Web & Vá Lỗi Toàn Diện (Waves 1–17 — `main @ 0acb57e79`, `web @ e37ed8b`)
- **Web Portal & Admin (`web @ e37ed8b`):**
  - **NEW `web/hao-quang.php` + CTA Trang Chủ/Hướng Dẫn (`706e7bc`):** trang trưng bày **10 Hào Quang 3 lớp không cánh** (zero-CDN, preview CSS 3 lớp, Mix & Match builder, Top 1–3 Royal fallback, lệnh click-to-copy có fallback `document.execCommand('copy')` trên HTTP, mô tả chuẩn `bosstime`/`unstuck`), đã gắn link ở navbar, mobile drawer (`portal_header.php`), **thẻ CTA trên `trang-chu.php` & `gioi-thieu.php`**, và cân đối `.nro-nav-bar`.
  - **Hardening Waves 9–17 (`8647060`, `84b9df2`, `3648d0c`, `e37ed8b`):** xóa 3 file JS chết chứa XSS sinks; `config.php` fail-closed ở `prod` + nạp `config.secret.php` trước `APP_ENV`; allowlist redirect, rate limit phụ, kiểm `ban = 0` khi đổi mật khẩu & tracking `?ref=`; cache file `events_live.php` `20s` TTL (`$allowDdl=false`); `GET_LOCK('nro_wheel_main_cap', 5)` ở Lucky Wheel; `flock` `finally` safety ở `web_ddos_update_rules()` & `rankings.php`; `api_data.php`/`api_ops.php` TX safety, clamp `<= 32767` và trả đúng số dòng xóa qua bridge; `auth.php` xử lý SQLSTATE `23000`; thẻ Guild Boss trên `bang-hoi.php`.
  - **Tab `Hào Quang Live` (`web/admin/index.php`, `web/admin/assets/admin.js`):** thêm dropdown quick-pick người chơi online (`#auraOnlineQuickPick`, tự reset khi offline + toast rõ lỗi/offline/rỗng) và lưới thẻ chọn màu **`#auraSwatchGrid`** cho đủ 10 hào quang.
  - **`web/ho-chieu.php`:** bổ sung nút nhận nhanh **`bp_claim_all`**, chặn mua VIP khi mùa đã đóng (`is_active != 1`), tách lỗi hệ thống vs đã VIP sau `INSERT IGNORE` + `FOR UPDATE` + `rowCount() === 1`, hiển thị `reward_ruby > 0`.
  - **Diễn đàn & `post_likes` (`web/includes/forum_service.php`, `web/bai-viet.php`):** chuyển like sang bảng atomic **`post_likes (post_id, user_id, created_at, PRIMARY KEY (post_id, user_id))`** trong transaction `FOR UPDATE` (yêu cầu đăng nhập, rate limit riêng theo user `30/60s`); escape tìm kiếm `ESCAPE '!'` với `:q1/:q2/:q3` (hết wildcard abuse & `HY093`); khóa đăng bài chuyên mục `3` cho Admin.
  - **VN Timezone Pinning (đồng bộ 3 tầng):** PHP (`web/includes/bootstrap.php`: `Asia/Ho_Chi_Minh`), MySQL (`web/config/db.php`: `SET time_zone = '+07:00'`), JDBC (`DBConnecter.ensureVietnamTimezone` áp dụng tại `src/data/LocalManager.java`).
  - **Bảo mật & hiệu năng Web khác:** `web/retention.php` (đồng bộ reward/wheel slot `4–5`/quest với `DailyRetentionService.java`, giữ chuỗi điểm danh qua tháng, `GET_LOCK` + rate limit sau validate + gate `FEATURE_RETENTION_HUB || FEATURE_DAILY_CHECKIN`); `web/includes/rankings.php` (cache stats `30s` / BXH `60s`, thư mục temp hash riêng + `is_link` + bucket `$limit` + `flock`); `web/admin/api_bi.php` (đồng bộ ngưỡng `ratio_vs_d15_liq37m`, fix `GROUP BY r.account_id`, `mb_strlen`); `web/includes/events_live.php` (đủ 9 cờ Sprint 6–9 chống flag-wipe, gỡ cờ mồ côi `FEATURE_CLAN_HUB`); `web/admin/api_data.php` (proxy `map_render_data`); `web/.htaccess` (chặn `.json`); `web/matkhau/index.php` (link `../`); `web/config/config.php` (`$__isHttps` qua `TRUSTED_PROXY_IPS`).
- **Sprint 6–9 Java Fixes (Wave 4 — `javac` 640 file, `0` errors, `0` warnings):**
  - **`RewardInboxDAO.java`:** parse cả `[[id,param]]` lẫn `[{"id"|"option_id","param"}]` (vá lỗi mất **`opt 30` bound**, `172`, `39`), bổ sung 4 source Sprint 9 (`NEWBIE_7DAY`, `MENTOR`, `VIP_MILESTONE`, `GIFTCODE`), giữ hàng `PENDING` nếu vượt `Inventory.LIMIT_GOLD`.
  - **`DailyRetentionService.java` + `SprintItemUseService.java`:** vá **double-charge vé quay `1906`** (`spinWheelWithTicket()` không trừ `account.luotquay`), khóa `WHEEL_STOCK_LOCK` chống đua cap ngày và kiểm tra cap ở pity fallback.
  - **`BattlePassService.java`:** vá **AB-BA deadlock** (luôn khóa `lockForAccount → player.inventory`), đồng bộ claim key `:{level}:` với `web/ho-chieu.php`.
  - **`TelemetryBiService.java`:** đồng bộ `flushLock` + rollover theo ngày (flush trước khi xóa `retentionBuckets` / `featureBuckets.users`), đưa bucket giờ cũ vào `pendingBossFlushes`.
  - **`FeatureFlagScheduler.java`:** sửa tương thích **MariaDB 10.3+** (`CAST(? AS JSON)` → `?` + `setBoolean`).
  - **`WorldBossCoopService.java`:** tách **`finishEvent()` sang async `finishExecutor`** (không block thread người đánh cuối), khớp `MAX_SPAWN_ZONES = 5`, trả `-1L` khi SQL lỗi.
  - **`EndlessTowerService.java`:** giữ `prevWeekSoloMaxFloor`/`prevWeekPartyMaxFloor` trước reset tuần để hoạt động đúng checkpoint, khóa `partyReserveLock` cho **mọi thành viên party**, xóa boss khi người cuối rời tháp.
  - **`ClanWarService.java`:** `onTick()` tự gọi `concludeWar()` khi `!isWarWindowActive()`.
  - **`CodexService.java`:** vá lỗi recycle thẻ Radar (khóa per-player, kiểm tra & trừ `owned.Amount` trước khi enqueue, `refKey` dùng `System.nanoTime()`) và đẩy `calPoint()`/`Service.point()` về caller thread.
  - **`NewbieMentorService.java`:** `claimAllWeeklyQuests()` lặp đủ **`q = 1..4`** (hết bỏ sót Q4 `q_tower_floor`), hoàn delta về `weeklyBuffer` khi flush DB lỗi.
  - **`VipMilestoneService.java`:** thêm `safeRollback(con)` & `setAutoCommit(true)` trước khi trả connection về pool ở `revokeMilestonesOnClawback()`.
  - **`AscensionService.java`:** giữ `critg` đã luyện bằng **`Math.max(player.nPoint.critg, spec.critBonus)`**; bọc `synchronized (player.inventory)` đồng bộ với `BlackMarketService`, `PetEvolutionService`, `CraftingBatchService` (+ `pityLocks` & chặn cost âm).
  - **`GiftCodeCampaignService.java`:** tôn trọng `OVERRIDE_APPROVED` + `s2b_override_reason` cho `457` bound (vẫn giữ `opt 30`).
  - **`EventEngineV2.java`:** nâng `PROTECTED_POST_MAX_ID` từ **`128 → 134`** (bảo vệ bài `#129–#134`) và bổ sung đủ 24 cờ Sprint 6/8/9 vào `legacyFlagLookup()`.
  - **`WebAdminApiHandler.java`:** `start_trivia_clan` gọi `"GUILD"` (hết chạy nhầm `"SOLO"`), thêm **`case "bi_test_alert"`** khớp `api_bi.php`.
- **Hardening Core & Gameplay Waves 1–17 (`main @ 0acb57e79` — tóm tắt):**
  - **Waves 1–9:** `NPoint`/`SkillService` overflow, `SetClothes`/`NewPet`, DB/thread/net leaks, `Zone`/`ChangeMapService`, 30 file `combine/*`, `Clan`/`Task`/`Event`, auth bypass `isAdmin()`, `ThachDau`/`PVP`/`Arenas`/`LuckyRound`/`SummonDragon`, `18` Boss & `26` NPC classes.
  - **Waves 11–12 (`a8e5f54d6`, `820c3ed79`):** `Bot*` (7 file), `Map`/`MapService`/`ItemMap`/`NpcManager`, `DataGame`/`ItemData`/`LocalManager`/`ResultSetImpl`, `ShopService`/`ConsignShopService` (đóng dupes), `AntiLogin`, `GiftCode` expiry, thread leaks & `Top*`/`SuperRankManager`/`ShenronEventManager`.
  - **Waves 14–16 (`706009178`, `89c68bd35`):** 13 P0 ở `InventoryService`/`SkillService` (`TU_SAT` token guard)/`Service`/`Social`/`Server`/`Manager`/`Net`; `Trade` (`MAX_TRADE_SLOTS=20`, `MAX_ITEM_QUANTITY_SPLIT=9999`, self-trade reject, canonical lock), `TransactionService`, `Input` (`subvnd`/`refundVnd`), `UseItem` (14 box/capsule), `ChonAiDay_{Gem,Gold}` & `ConSoMayMan{Gem,Gold}`, `ConsignShopService.addThoiVangChunked` partial-merge rollback, `MagicTree`/`DuaHauEgg`/`MabuEgg`/`NpcFactory`, `Mob*`/`BigBoss*`/`CDRD`.
  - **Wave 17 (`0acb57e79`):** **`BlackBallWarService`** (chặn tampered packet `x` ngoài `{X3,X5,X7}` + clamp `long`), **`SuperRankDAO`** (sửa `historyList.add(history)` hết `ClassCastException`), **`GiftCodeManager`/`GiftCodeService`** (atomic SQL `count_left` + rollback `itemsBag`), `Trade`/`TransactionService` (`cancelTrade()` ngoài lock), `ChonAiDay`/`LyTieuNuong` (snapshot bet nguyên tử), `ConSoMayMan` (`MAX_HISTORY_RESULTS=50`, rollback `457`), `UseItem.openCSKB`, `PlayerDAO.subvnd` lock, `SkillService` cleanup; toàn bộ `services_dungeon/*` (`WorldBossCoop`, `EndlessTower`, `GiaiCuuMiNuong`, `NgocRongNamec`, `GuildBoss`, `ClanWar`, `MajinBuu`, `SuperDivineWater`, `DestronGas`, `RedRibbonHQ`, `SnakeWay`, `TreasureUnderSea`, `Training`) + `scripts/vps_ddos_hardening.ps1` (Admin, IPv6, `$LASTEXITCODE`).

#### 4. Bộ Tự Kiểm Thử, Gate & Vệ Sinh DB Mới (`scripts/`)
- **`scripts/tests/RunCoreSelfTests.java`** *(zero-dependency, chạy offline/in-memory)*: **Suites 1–24** đạt **`RESULT: PASS=2564 FAIL=0`** (`115/301/33/27/12/81/22/24/40/6/36/20/38/40/143/89/432/154/86/322/126/184/134/99` — gồm Aura 3 lớp, `PlayerAuraPrefsDAO`, `WebAdminCodec`, `ItemData <= 254`, `PlayerQoLService`, `RewardInboxDAO`, `DBConnecter`, `Shop`/`Consign` partial-merge rollback, `Trade`, `Minigames`, `Mob`/`CDRD`, `GiftCode`, `TuSat` token, `BlackBallWarService`, `SuperRankDAO`, `NgocRongNamecService`, `WorldBossCoop`/`GuildBoss`/`ClanWar`, `DeathOrAliveArena`, `BadgesTask`, `BossManager`, `WMAT`, `GoldenFrieza`/`SieuBoHung`, late-joiner boss aura sync, `Whis`/`ChiChi`/`BaHatMit`/`EventEngineV2`/`XeNuocMia`/`WebAdminApiHandler`, `vps_ddos_hardening.ps1` & `web/hao-quang.php` mobile CSS).
- **`scripts/pre_deploy_gate.py`**: **`FAIL=0 WARN=2 EXIT=0`** (`utf8_no_bom` `795/795`, `java_delimiters` `640/640`, `node_syntax` `13/13` JS, `php_static_brackets` `38/38` PHP, `aura_effects_integrity` `30/30` `DataEffect_285..314` + `120/120` `ImgEffect` `edge=0` + `150/150` SHA-256 parity `New/`, `tile_map_parity` `185/185`).
- **`scripts/sprint_audit_db_hygiene_2026.sql`**: SQL idempotent tạo `player_aura_prefs`, `post_likes`, helper `_nro_hygiene_add_index` thêm index nóng không trùng lặp (`idx_kygui_player_id`, `idx_kygui_tab`, `idx_account_is_admin`...), mục opt-in comment cho `utf8mb4` & backup/xóa 26 dòng `item_shop` mồ côi. **`scripts/post_135_mega_audit_aura3_update.sql`**: bài nháp `#135` (**`trangthai = 1` HIDDEN**). `verify_sql_dump_health.py`: **`FAIL=0 WARN=2 EXIT=0`** (`scripts_sql_health` `33/33`).
- **`scripts/bootstrap_sprint6_9_checklist.md`**: runbook import DB sạch theo đúng thứ tự (`sql/nro_dev_latest.sql` → `phase0` → `sprint1–5` → `sprint6–9` `61` bảng + `24` index → `add_10_custom_auras_285_294.sql` → `sprint_audit_db_hygiene_2026.sql`, dùng `cmd /c "mysql ... < file.sql"`). Đã chuẩn hóa **CRLF → LF** trên 8 file SQL cũ.

---

### D2. Tuesday FE Action Checklist (P0 / P1 / P2)

| Ưu tiên | Hạng mục | File / Packet liên quan | Nội dung cần FE thực hiện Thứ 3 |
|:---:|---|---|---|
| **P0** | **Aura 3 Lớp, Wingless `#289`/`#292` & Đồng bộ** | `CMD -66` / `CMD -128`; `Char.cs` (`paintAuraBehind` / `paintAuraFront`); `Service.java` | Xác nhận Z-order **`#305–#314` → `#285–#294` → Nhân vật → `#295–#304`**, **0 cánh** trên `#289`/`#292`, viền sạch (`120/120` `global_edge_max=0`) trên cả nền tối **Vũ Trụ** & cát sáng **Đảo Kame**. Test `Santa` `Tủ Hào Quang` (`Aura Đệ Tử`, `Huyết Chiến <30%`), `aura mix`, relog xác nhận **`player_aura_prefs`** lưu bền, fusion/unfusion/goHome đệ tử, người thứ 2 vào map, và gỡ sạch khi đổi preset / qua map / `aura off`. |
| **P0** | **Reload RMS `vsItem=22`, `mapId > 127` & `bossCount > 127`** | `DataGame` (`vsData=14, vsMap=7, vsItem=22`); `Zone.java:625`; `BossManager.java:458`; `Controller.cs` / `Controller.java` | Kiểm tra Unity & J2ME tự xóa/nạp lại sạch dữ liệu ở **`vsItem=22`** (`0` treo `"Xin chờ"`). Xác nhận đọc `mapId` bằng **`readUnsignedByte()`** (map `128..200`) và khớp `bossCount <= 127`. Nếu vượt `255` map hoặc `127` boss, chốt nâng `writeShort / readShort`. |
| **P0** | **Smoke test QoL Commands & Boss Top-3 Summary** | `PlayerQoLService.java`; `Boss.java`; `Command.java` | Test in-game **`checkset`**, **`bosstime`** (acc thường **không** thấy `Khu X`, Admin có thấy), **`unstuck`** (cooldown `60s`, bị chặn khi PK/CC/map `112, 113, 129, 173`, **không hồi đầy máu**), **`helpme`/`lenh`**, lệnh đệ tử/`ten con la ` không vọng chat, và thông báo **`🏆 Top Sát Thương`** khi boss chết. |
| **P1** | **Mở khóa Option ID `255` (`Dư ảnh cấp #`)** | `ItemData.java:73-74` (clamp `0..254`); `InventoryService`, `Service`, `Trade`, `ShopService`, `ConsignShopService` | **Hiện tại:** giữ guard `optionId >= 0 && optionId < iOptionTemplates.Length` trên Unity & J2ME. **Khi muốn mở `255+`:** nâng đồng bộ BE `writeShort` + FE `readShort` (gồm `NRitem0` count & option ID, gate theo client version / `cmd 120`) rồi mới bật lại `ItemOption(255, ...)` trên 4 Boss mở rộng. |
| **P1** | **Shop / Consign `param` & `quantity` > `32767`** | `ShopService.java:312, 397`; `ConsignShopService.java:249`; packet Shop & Ký gửi | Nâng đồng bộ BE `writeInt` + FE `readInt` nếu chỉ số/stack/ID ký gửi vượt `Short.MAX_VALUE` (`32767`) để hết clamp/wrap âm. |
| **P1** | **Tooltip `#956`, `idItem=-1` & Smoke Test Web** | `item_template #956` (`77` ký tự); `data_badges 41..50`; `web/hao-quang.php`, `ho-chieu.php`, `bai-viet.php` | Verify wrap dòng tooltip `#956` (Unity & J2ME), danh hiệu `41..50` (`idItem = -1`) không nhận nhầm `Áo vải 3 lỗ`. Mở thử **`/hao-quang.php`** (desktop + mobile drawer, nút copy trên HTTP), **`bp_claim_all`** trên `/ho-chieu.php`, nút like trên `/bai-viet.php` (`post_likes`), và tab admin **`Hào Quang Live`** (`#auraOnlineQuickPick` + `#auraSwatchGrid`). |
| **P2** | **FE Polish Aura, Hạ tầng tải & CI Gate** | `Char.cs` / `mGraphics.cs`; `web/config/config.php`; CI/Docker | (1) Hỗ trợ **`layer=2`** vẽ vòng trận pháp **dưới** bóng chân nhân vật. (2) Hỗ trợ **additive blend** (tôn trọng `GraphicsReducer`). (3) Chuyển link tải ngoài `web/config/config.php` sang **HTTPS**. (4) Bật **`php -l`** trong CI/Docker (máy dev local không có `php` CLI) và thêm **`RunCoreSelfTests`** + `pre_deploy_gate.py` vào bước kiểm tra bắt buộc trước release. |

---

### D3. Lưu ý vận hành / Production (DB, Secrets, Docker & Handoff)

- **Chạy SQL theo đúng runbook [`scripts/bootstrap_sprint6_9_checklist.md`](../scripts/bootstrap_sprint6_9_checklist.md):**
  - Fresh DB: `sql/nro_dev_latest.sql` → `phase0` → `sprint1–5` → `sprint6–9` (`61` bảng + `24` index) → `scripts/add_10_custom_auras_285_294.sql` (`data_badges 41..50` có **`idItem = -1`**) → **`scripts/sprint_audit_db_hygiene_2026.sql`** (`player_aura_prefs`, guarded indexes, `post_likes`) → **`scripts/post_135_mega_audit_aura3_update.sql`** (**`trangthai = 1` HIDDEN draft** chờ Admin duyệt đăng).
  - Bảo trì opt-in (cuối `sprint_audit_db_hygiene_2026.sql`): chuyển `utf8mb4_unicode_ci` cho `data_badges`, `giftcode`, `notify`, `task_badges_template`, `shop_ky_gui` và backup/dọn **26 dòng `item_shop` mồ côi** (`tab_id IN (24, 26)`).
- **Docker `data/icon` & Xoay vòng Secrets trước Production (`#468`):**
  - **`docker-compose.yml:67`:** sửa mount `./data/icon:/var/www/data/icon:ro` → **`./New/data/icon:/var/www/data/icon:ro`** (hoặc sync `data/icon`) để `nro-web` không phục vụ 0 icon vật phẩm.
  - Xoay vòng các secret mặc định trong Git (`JAVA_BRIDGE_SECRET`, `DB_PASS`, `TOPUP_WEBHOOK_SECRET`, `Config.docker.properties`, `config.docker.php`) và inject qua env (`nro-server` hiện mount tĩnh `Config.docker.properties:ro`).
  - **Tắt `GAME_COMPAT_PLAINTEXT_PASSWORD`** sau khi chuyển đổi mật khẩu băm; cấu hình chuẩn **`TRUSTED_PROXY_IPS`** sau Docker/reverse proxy.
- **Vệ sinh phụ & Kiểm chứng:** `scripts/auto_backup_nro.ps1` đã dùng `$env:MYSQL_PWD` an toàn; `scripts/vps_ddos_hardening.ps1` đã bổ sung `#Requires -RunAsAdministrator`, IPv6 block (trừ `::1`) & kiểm `$LASTEXITCODE`. Thêm `web/admin/logs/*.jsonl` vào `.gitignore`; kiểm tra `SERVER_NAME` / `LINK_NAP_NGOC` trong `config.docker.php`; chạy `php -l` trên Docker/CI.
- **Gate xác nhận (Wave 21 final, `web @ d180419`):** `javac 21 -source 17` **0 err / 0 warn** (`640` file), **`RunCoreSelfTests` `2,564 PASS / 0 FAIL`** (Suites 1–24), `pre_deploy_gate.py` `FAIL=0 WARN=2`, `verify_sql_dump_health.py` `FAIL=0 WARN=2`, `150/150` SHA-256 parity, `120/120` `global_edge_max == 0`.
- **Lệnh deploy VPS 1 dòng:** `cd C:\Users\Administrator\Desktop\MANAGERGAME; git pull origin main; git -C web pull origin web; ant -f . clean jar`

---

## Phần E — Ghi Chú Bàn Giao Sprint #2 (Stage 1–9H, `main @ 7ab711ad9` · `web @ 7bdcb6e`)

> **Không phá vỡ giao thức wire:** Không có thay đổi breaking wire protocol nào trong Stage 8–9H (`DataGame` giữ nguyên `vsData=14, vsMap=7, vsItem=22, vsSkill=1, vsRes=1`). Toàn bộ **`RunCoreSelfTests` đạt `4,202/4,202 PASS` (33/33 suites)**, `javac 21` `640` file `0` lỗi, `pre_deploy_gate.py` & `verify_sql_dump_health.py` đều `FAIL=0 WARN=2`.

1. **Bông tai Porata BT4 (`#1930` / `HOP_THE_PORATA4 = 11`):** đã nối đủ công thức hợp thể, chỉ số & rollback hủy (`BaHatMit` / `NangCapBongTai4` / `NangChiSoBongTai4`). FE giữ đúng `typeFusion == 11` cho BT4 (`10` dành cho Gogeta).
2. **Hitbox chiêu đặc biệt type-4 (Server-clamped):** `SkillService.useNewSkillNotFocus` bỏ qua `dx/dy` từ client; `NewSkill.setSkillSpecial` clamp `_yObjTaget` trong khoảng **`[60..150]`** (`Math.max(60, Math.min(Math.abs(targetY - serverY), 150))`, không còn sụt về `0` khi đứng cùng cao độ Y), đồng thời kiểm tra thời gian vận tối thiểu QCKK (`3500ms`) / Laze (`2500ms`).
3. **Shop lọc `typeSell` không hợp lệ:** `ShopService.openShopType0` và `openShopDanhHieu` lọc trước các món có `typeSell` ngoài `{GOLD, GEM, RUBY, COUPON}` rồi mới ghi count + payload (gói tin khớp số lượng tuyệt đối, chặn mua miễn phí); `subMoneyByItemShop*` trả `false` cho mọi `default`.
4. **Giáp Tập Luyện Cấp 6 (`#1904`, icon `29321`):** upsert qua `scripts/enable_all_features_and_giap6_icon.sql` (đủ `x1–x4`), kèm bật đủ 34 cờ `FEATURE_*` và `MAX_ACTIVE_MAIN_TASK = 45`.
5. **Lệnh QoL mới trong game (`PlayerQoLService.java`):** `huongdan` (`lotrinh`/`guide`/`tanthu`), `dapdo` (`phale`/`cuonghoa`/`giap6`), `bongtai` (`porata`/`bt4`).
6. **Cẩm nang & Công cụ tính toán 6 tab trên Web (`web @ 7bdcb6e`):**
   - Máy tính tương tác **`/cong-cu.php`**: `#dap-do`, `#porata`, `#tra-cuu`, `#giap-tap-luyen`, `#skh-aura`, `#chuyen-sinh` (hỗ trợ deep-link `hashchange`).
   - **6 ảnh minh họa tài nguyên thật** tại `web/images/guides/*.png` + bộ bài viết **`#123`, `#131–#134`, `#136–#140`** (`#135` giữ draft `trangthai=1`).
   - Đã gỡ file CSS xung đột cũ `web/noel/assets/css/style.css` và tối ưu hiển thị mobile `>=320px`.
7. **Stage 9G (`416079abf`) & Stage 9H (`7ab711ad9`) — P0/P1 Hardening & Suite 33 (`133/0`):** `InventoryService` box dupe & `ComebackBoost` `gain +=` gold loss fix, atomic `addItemList`; `Zone`/`ShopService` preserved `pickedQty`/`itemQty`; `ClanService` races & `pendingClanCreators`; `Controller` `createChar`/`cmd 120 sub 3`/`goToGiuMa` flag; `ServerManager` idempotent shutdown order + `NewbieMentorService.shutdown()`/`TelemetryBiService.flushAllNow()`; `Service` daemon `LOGIC_EFFECT_SCHED` & `cFlag` bounds.

---

## Phần F — Ghi Chú Bàn Giao Sprint #3 (Balance, Zalo & Hardening Waves B–M, `main @ 6caf4f0cd` · `web @ f8e8a17`)

> **Final Scoreboard:** `javac 21` **`641/641` `0 errors`**, `RunCoreSelfTests` **`PASS=5302 FAIL=0` (46/46 suites)**, `pre_deploy_gate.py` **`FAIL=0 WARN=2`**, `verify_sql_dump_health.py` **`fail_count=0 warn_count=2`**. `DataGame` giữ nguyên `vsData=14, vsMap=7, vsItem=22, vsSkill=1, vsRes=1` (không có thay đổi breaking wire protocol trong Sprint #3).

### F1. Tóm tắt thay đổi Sprint #3 ảnh hưởng FE / Web / Admin / Người chơi

1. **Kênh Box Zalo chính thức (`web @ aca0036`, `main @ a46847405`):**
   - `LINK_ZALO_BOX = 'https://zalo.me/g/rtfz1ajbwu1gbmngxaqe'`; đã gỡ toàn bộ link Discord/Telegram/FB/Zalo cũ khỏi giao diện người dùng; `scripts/forum_seed_posts.sql:15` đổi `"Zalo / Discord"` → `"Zalo"`.
2. **5 Boss áp trần sát thương lũy tiến theo % HP hiện tại (`main @ c5c2dea2b`, Suite 34):**
   - `Mabu2H`, `SuperBu`, `SUPER_BOJACK`, `GoldenFrieza`, `HeeterGas` (`100%→5%`, `80%→4.3%`, `50%→3.2%`, sàn kết liễu `max(1, maxHp/300)`).
3. **Khóa mốc sức mạnh mặc đồ & Cân bằng rơi đồ 1d/15d (`main @ 9b27dec3c`, Suite 35):**
   - Bộ `5/5`: **Thần Linh** (`40→80B`), **Hủy Diệt** (`80→100B`), **Thiên Sứ** (`100→120B`; Đại Thiên Sứ tier 4 thỏa điều kiện tier 3).
   - `DropRateBalanceService` (`10k kills/day`): Thức ăn `4.2%` (`x99/1d`), Mảnh TS `3.1%` (`x999/15d`), SKH 3-map `0.012%` / map `164` `0.018%`, Thần Linh `0.008%`, Bí kíp `6.7%`, giảm may mắn tới **`-75%`**.
   - Tỉ lệ rơi đồ boss co giãn theo HP trên **14 boss**: `20M→20%`, `400M→19%`, `≥1.92B→15%` (VPSK giữ nguyên).
4. **Web `cong-cu.php` 7 tab (`#can-bang`) & cẩm nang (`web @ ec5df13`, `main @ 7769f2f5c`):**
   - Bổ sung tab **`#can-bang`** ước tính rơi đồ 15 ngày / giảm may mắn / GHSM / boss, mục `gioi-thieu.php` **`#can-bang-roi-do-ghsm`**, và đồng bộ số liệu vào bài **`#136–#138`**.
5. **Tổng hợp Waves B–L Hardening (`main` + `web`):**

| Wave | Commit | Nội dung trọng tâm liên quan FE / Admin / Runtime |
|:---:|---|---|
| **B** | `adb3ba890` + `7769f2f5c` (S36) | 89 file, 10 P0 (WebAdmin, Network, Shenron, PVP, GiftCode, Reward, Ascension, Bot, BigBoss, Map, Zone). |
| **C2** | `web @ b345baf` | 14 file `web/`, 5 P1 + 11 P2 (prod fail-closed, `events_save` giữ cờ, auth DoS, username regex, forum like fail-closed, `safe_url`, bỏ `unsafe-eval`, `LOCK_SH`, PRG + rate limit, mobile `<320px`). |
| **D + D2** | `e0e42b202` + `404d50da8` (S39) | 60 file: deadlock `SummonDragon`, `ComebackBoostService`/`CodexService` sentinel `true`, `combine/` opt-30 & bounds, `ItemTimeService`, `EventEngineV2`, `EventManager` 56 cờ `volatile`, `Pet`/`Clan`/`doanh_trai/`, panel admin (`JPasswordField` + strict parse), `ItemData >255` warn, `LocalManager`, `ResultSetImpl`, `Util` VN TZ, `BadgesData` `86_400_000L`, `TabShopSoHuu`/`TabShopDanhHieu` `(int)` autobox fix. |
| **D3** | `web @ d66bb22`, `834b83b41` | `bang-hoi.php` 3-flag gate, `noel/*.php` trạng thái tắt cờ, mobile CSS; `ConsignShopService` opt-30 `457`, `UseItem`, `Input`/`LuckyRound`/`Trade`, NPCs, `PlayerDAO` 16 trường `data_item_event`, `beardev`, `RewardInboxDAO`, `NPoint` (`long`, `subMP`, bỏ `tdTriTue4` trùng), `Service` (gate admin `"part"`, leak `PreparedStatement`, `500K vàng`), `SkillService`. |
| **D4** | `834b83b41` (S41) | `Yardart` vô hạn mỗi đòn, 8 boss đảo null-check, `ShenronEvent`, `MobEffectSkill`/`MobMe`, 13 nhóm boss, **0** `.event.addEventPoint(` chưa guard trong `src/boss/`. |
| **G + H** | `2f911cfe5` (S42–S43) | `Hirudegarn` (Thần Linh chỉ Áo), `DrDrief`, `Boss.setBom()`, `ServerManager.close()`, `Controller` rate limit, `matches/*`, `BlackBallWar` double-reward, dọn phoban khi giải tán bang, deadlock `SkhPityService`↔`ItemService`, vòng lặp vô hạn `InventoryService.handleOption210`, badge `ME_RONG`, lock `Zone.pickItem`, `ClanService`, `TaskService`, `NgocRongNamecService`, `Session` RST NPE, `AntiDdosGuard`. |
| **I + J** | `a46847405` (S44–S45) | Deadlock `ToriBot`↔`OngGohan`, `ClanService` `peaCopy`/`lateOnline.clanMember`, 6 service phó bản/huấn luyện, `TransactionService`/`Trade`, `CombineService`, `ChatGlobalService`, `SubMenuService`, `scripts/forum_seed_posts.sql:15`. |
| **K + L** | `web @ f8e8a17`, `8fc657b99` (S46) | Contract Live Bridge `server_revoke_item`, `player_set_aura` `aura_id: 0` (mix mode), `bi_test_alert`, `account_quick_balance`, `account_save` vàng `long`, `WebAdminCodec.readLogs` tail scan, `BlackMarketService`, Sprint 6–9 (`GuildBossService` `persistLock`, `AscensionService` giữ chỉ số gốc CS5), `minigame/*`, `Client`/`Command`/`Manager` + `Manager.shutdown()`. |
| **M** | `6caf4f0cd` (S46) | Sửa lỗi autobox `List<Integer>.contains(short)` tại `ShopService.java:742` (`pl.BoughtSkill.contains((int) is.temp.id)`). |

### F2. 4 Đầu Việc FE / Hạ Tầng Còn Mở (Explicit Action Items)

| # | Ưu tiên | Hạng mục | Mô tả & Hành động cần phối hợp |
|:---:|:---:|---|---|
| **1** | **P1** | **`ItemData` `writeByte` → `writeShort`** | Nâng đồng bộ Java BE + Unity + J2ME để đồng bộ đủ **option `#255`** (*Dư ảnh cấp #*, 256 dòng `0..255`) mà không tràn 1-byte `writeByte`. |
| **2** | **P1** | **Chuyển đổi mật khẩu plaintext → bcrypt** | Phối hợp đồng bộ **Java + Web + DB** (hiện giữ plaintext để tương thích đăng nhập game cũ). |
| **3** | **P2** | **Lưu DB cho `VipMilestoneService.autoPickupUntilMs`** | Bổ sung schema/persistence DB (hiện chỉ lưu RAM, mất khi restart server). |
| **4** | **P2** | **Thứ tự import SQL chuẩn cho post ID trùng** | Các post ID **`109`, `111`, `116`, `123`** xuất hiện trong nhiều file SQL lịch sử — luôn áp theo đúng thứ tự chuẩn trong `scripts/bootstrap_sprint6_9_checklist.md`. |

---

## Phần G — Đồng bộ FE Unity `v2.4.3` (`origin/client-unity @ 60b84624b`) với BE `6182c34d9` (29/12/2026)

- **Bản phát hành iOS IPA `v2.4.2` đã hoàn tất:** GitHub Actions run `51774811772` (`completed / success`) từ `client-unity @ ed9f2ac9e`, xuất **`TraThuTuoiTho-unsigned.ipa`** (`69,456,665 B` = `66.24 MB`) tại release `ios-xcode-v2.4.2`.
- **Các hạng mục FE `v2.4.3` đã hoàn thành & push `origin/client-unity @ 60b84624b` (giữ 100% UI NRO gốc, `GameMidlet.VERSION = "2.4.0"` giữ nguyên):**
  1. **P0 Bounds & Null Guard (`ItemOption.cs`):** kiểm tra biên `optionTemplateId` theo `GameScr.gI().iOptionTemplates` (fallback `ItemOptionTemplate` rỗng nếu vượt biên/null) và null-guard trong `getOptionString()`, `getOptionName()`, `getOptiongColor()`.
  2. **P0/P2 Z-Order 3 Lớp Hào Quang (`Char.cs`):** bổ sung `paintEffGround(g)` vẽ trước `paintEffBehind(g)` cho `effect.layer == 2` hoặc vòng chân `#305–#314` (`layer == 0`), tách khỏi lửa sau `#285–#294` để tránh vẽ chồng/đúp, và giữ lớp sét trước `#295–#304` (`layer == 1`) kèm null-guard.
  3. **P1 Xmap `Bang Chiến` (`GroupMapsXmap.bytes`):** thêm nhóm `Bang Chiến|Clan War` (`186 187 188`).
  4. **P1 QoL & Liên kết nhanh (`CyberModUI.cs` — `DISPLAY_VERSION = "2.4.3"`):** thêm thẻ **TIỆN ÍCH & LỆNH NHANH** trong tab `Hệ thống` (`checkset`, `bosstime`, `unstuck`, `huongdan`, `dapdo`, `bongtai`) và nút mở nhanh `/hao-quang.php`, `/cong-cu.php`, `/ho-chieu.php`, Box Zalo chính thức (`https://zalo.me/g/rtfz1ajbwu1gbmngxaqe`).
- **Kiểm thử local:** Đã pull BE `6182c34d9`, áp migration SQL (`add_10_custom_auras_285_294.sql`, `add_skh_full_star_c5_c12_boxes.sql`, `sprint_audit_db_hygiene_2026.sql`, và bật đủ 34 cờ `FEATURE_*` / `#1904` tương thích MariaDB 10.4), build JDK 17 (`641` file, `0` lỗi) + khởi chạy BE (`3306/14445/18080 LISTEN`), build Unity Win64 Dev `UNITY_EXIT=0` (`Build succeeded!`) và smoke test `10s` (`Player.log`: `34` dòng, `0` lỗi/exception).
- **Trạng thái release:** Chưa cắt tag `v2.4.3-prod` (`Win64 / APK / IPA`) — sẵn sàng build khi có xác nhận.

---

## Phần H — Tối Ưu Tàn Sát (`48aeb3e9b`) & Kiểm Toán Trực Quan Map Mới Bàn Giao BE (29/12/2026)

### H1. Tối ưu Tàn sát dịch thẳng tới quái (`origin/client-unity @ 48aeb3e9b`)
- Thêm công tắc **`Dịch tới quái khi tàn sát`** (`Pk9rPickMob.IsTeleportToMob`, mặc định **`ON`**, lệnh chat **`dtts`**, lưu RMS `pickmob_teleport_to_mob`) ngay trong tab **`Tàn sát`** của `CyberModUI`.
- **Tối ưu tốc độ & an toàn (`PickMobController.cs`):**
  - Giảm nhịp chờ `TIME_DELAY_TANSAT`: `500 ms → 180 ms`, `TIME_REPICKITEM`: `500 ms → 220 ms`.
  - Dịch thẳng tới cạnh quái mặt đất (`±20 px`, snap `GetYGround`, clamp `24..pxw-24 / pxh-24`), quái bay theo tọa độ hiện tại, **tấn công ngay cùng tick** (cả chế độ gửi lệnh `sendPlayerAttack` và đánh thường).
  - Dịch thẳng tới vật phẩm rơi (`PickItemTanSat`) rồi gọi `pickItem` ngay; hết quái thì dịch thẳng sang vị trí `GetMobNext()` chuẩn bị đón respawn.
  - Sửa lỗi tiềm ẩn `NullReferenceException` trong `IsSkillBetter` (`skill.template.id` khi `skill == null`) và null-guard `mob.getTemplate()` trong `IsMobNext` / `FilterMobTanSat`.
- **Đã test live trên `TraThuTuoiTho.exe` + BE `6182c34d9` (map 1 Đồi hoa cúc):** dịch chuyển & đánh `Khủng long` mượt ở `60 FPS`, nhặt vàng `+651`, **0 kick/disconnect** phía BE và **0 exception C#** trong `Player.log`.

### H2. Kiểm toán trực quan Map mới — Toàn bộ lỗi bố cục do **dữ liệu BE** (`data/map/*`, `map_template`)
*(Client Unity tải động 100% map qua `DataGame.sendMapTemp`, không sửa `.java`/`.sql`/`data/map/*` phía FE.)*

| Ưu tiên | Map ID & Tên | `tile_id / bg_id` | Dung lượng `item_bg` / `eff` | Lỗi trực quan ghi nhận trực tiếp trong game |
|:---:|---|:---:|:---:|---|
| **P0** | **`186, 187, 188`** (`[DRAFT] Lãnh địa TD/NM/Xayda`) | `42 / 1` | `146 B / thiếu` | Copy `tile_map_data` từ `185` (`83×32`) nhưng lệch `tile_id=42, bg_id=1` → nửa trên biến thành **mảng nước sọc caro xanh**, khối đất/cây góc phải cắt cụt lơ lửng; `waypoints=[]`, `mobs=[]`, `npcs=[]`. |
| **ĐÃ SỬA** | **`167, 169–173`** (`Tháp Vô Tận`) | `10/11`, `9/8`, `29/16`, `23/8`, `24/8`, `20/8` | `62–362 B / —` | **Đã thiết kế lại toàn bộ 6 tầng** bằng 6 map gốc đồng tông, full-width, verify live `60 FPS` (xem **H3** bên dưới; **BE cần chạy SQL + tăng `DataGame.vsMap 7→8`**). |
| **P1** | **`195`** (`Địa Ngục Dung Nham`) | `30 / 21` | `2 B / thiếu` | `bg_id=21` núi đỏ dung nham đẹp nhưng `tile_id=30` lại là **cỏ xanh lá + đất vàng sọc đứng** chỏi tông hoàn toàn; bục trên cắt vuông lơ lửng; thiếu tường rìa hàng `20–21`. |
| **P1** | **`196`** (`Lâu Đài Ma Vương`) | `32 / 26` | `2 B / thiếu` | `bg_id=26` đêm Halloween hợp tông nhưng `tile_id=32` lặp sọc 3-tile cứng, bục tầng 2/3 cắt cụt không bo viền/trụ đỡ; thiếu tường rìa trái hàng `20–21`. |
| **P1** | **`200`** (`Cung Điện Tối Thượng`) | `42 / 33` | `2 B / thiếu` | `tile_id=42` cỏ xanh + gạch vàng + `bg_id=33` trời vàng + quái `HELL` lệch tông với tên map; bục trên cắt vuông lơ lửng; thiếu tường rìa trái hàng `20–21`. |
| **P1** | **`193`** (`Lõi Hủy Diệt U6`) | `29 / 22` | `2 B / thiếu` | `bg_id=22` đêm sao đẹp nhưng bục `tile_id=29` là khối chữ nhật lơ lửng cắt cụt không cột đỡ hay trang trí nền (`item_bg_map_data = 2 B`); thiếu tường rìa hàng `20–21`. |
| **P2** | **`197`** (`Vực Băng & Biển Sâu Ma Giới`) | `25 / 25` | `2 B / thiếu` | Đồng tông đẹp nhất (băng tuyết + thanh Oxy chuẩn). Chỉ cần bo cạnh bục tầng trên, bịt tường rìa hàng `20–21` và bổ sung decor băng vào `item_bg_map_data`. |

**Đề xuất hướng sửa nhanh cho BE:**
1. Clone đúng **cặp tương thích `(tile_map_data, item_bg_map_data, tile_id, bg_id)`** từ các map gốc chuẩn (Hành tinh Bill/Kaio, Cold, Ngục Tù, Thần Điện, Đấu Trường) thay vì dựng lưới chữ nhật thủ công hay copy chéo `tile_id`.
2. Bịt kín tường biên ở hàng `20–21` và bo cạnh/thêm trụ đỡ cho các bục trên ở `193/195/196/197/200`.
3. Bổ sung `item_bg_map_data` (cây/đá/trụ/đuốc/băng) và `eff_map` phù hợp để map có chiều sâu.
4. Gắn lại `waypoints`, `mobs`, `npcs` khớp đúng tọa độ mặt đất thật cho **`186–188`**.

### H3. Đã thiết kế lại 6 tầng Tháp Vô Tận (`167, 169–173`) & Note cho BE
- **Lý do chọn map gốc full-width (không dùng map `isDoubleMap()` như `51/103/117/120`):** BE hiện không gửi trường `is_map_double`, còn client chỉ hardcode phản chiếu cho các ID cũ trong `TileMap.isDoubleMap()`, nên copy map hẹp (`720–768 px`) sang ID mới `169–173` sẽ bị cắt dọc nửa phải trên màn hình rộng `1024 px`. Đã chuyển sang 6 cặp `(tile_map_data, item_bg_map_data, tile_id, bg_id, bg_type, planet_id)` full-width đẹp & khớp mặt đất phẳng cho `EndlessTowerService.yPhysicInTop(...)`:

| Map ID | Tên Tầng | Map Nguồn | Kích thước | `tile_id / bg_id / bg_type` | `floorY` |
|:---:|---|:---:|:---:|:---:|:---:|
| **`167`** | Tháp Vô Tận — Sảnh Chờ | `50` (Thánh Địa Kaio) | `30×20` | `10 / 11 / 1` | `336` |
| **`169`** | Tháp Vô Tận — Tầng Khởi Nguồn | `139` (Hành Tinh Potaufeu) | `52×24` | `9 / 8 / 0` | `408` |
| **`170`** | Tháp Vô Tận — Tầng Cuồng Phong | `154` (Hành Tinh Bill) | `40×20` | `29 / 16 / 0` | `312–360` |
| **`171`** | Tháp Vô Tận — Tầng Hắc Ám | `97` (Thành Phố Phía Bắc) | `70×22` | `23 / 8 / 100` | `384` |
| **`172`** | Tháp Vô Tận — Tầng Thử Thách | `105` (Cánh Đồng Tuyết Cold) | `70×24` | `24 / 8 / 4` | `408` |
| **`173`** | Tháp Vô Tận — Đài Boss | `82` (Đỉnh Núi Khỉ Đen) | `70×22` | `20 / 8 / 0` | `384` |

- **File đã cập nhật:** `data/map/tile_map_data/{167,169,170,171,172,173}`, `data/map/item_bg_map_data/{167,169,170,171,172,173}`, và SQL idempotent **`scripts/fix_endless_tower_maps_167_173.sql`** (đã áp DB local & verify trực tiếp trong game ở `60 FPS`, **0 exception** trong `Player.log`).
- **Action Note cho BE khi deploy VPS/prod:**
  1. Chạy **`scripts/fix_endless_tower_maps_167_173.sql`** trên DB prod/VPS.
  2. Tăng **`DataGame.vsMap`** (`7 → 8`) trong `src/data/DataGame.java` để client cũ tự đồng bộ cache map mới.
  3. Khi làm **`186–188`** (Bang Chiến) và chỉnh **`193/195/196/197/200`**, nên ưu tiên dùng map gốc full-width (không phải `isDoubleMap()`) để hiển thị liền mạch trên cả PC widescreen lẫn mobile.

### H4. Kết quả kiểm toán live BE `47eb0bba4` (`vsMap=9`) & Lỗi còn lại bàn giao BE (29/12/2026)
*(FE đã sửa dứt điểm cảnh báo `Unable to find style 'upbutton'/'downbutton'` trong `CyberModUI.cs` — `UPDOWN_WARNINGS=0`, **`0` exception C#** trên `Player.log`.)*

**Kết quả soi trực tiếp từng map mới của BE `47eb0bba4` trong game (`60 FPS`):**

| Map | Trạng thái | Ghi nhận thực tế & Yêu cầu sửa cho BE |
|:---:|:---:|---|
| **`186`** (`Lãnh Địa Trái Đất`) | **`PASS`** | Đẹp, liền mạch, quái đầy đủ. |
| **`187`** (`Lãnh Địa Namếc`) | **`PASS`** | Đẹp, liền mạch, tên map `Lãnh Địa Namếc` chuẩn `vsMap=9`, `Cabira` + quái đầy đủ. |
| **`188`** (`Lãnh Địa Xayda`) | **`PASS`** | Đẹp, thành phố công nghệ + trời hồng + quái bay/đất đầy đủ. |
| **`169`** (`Tháp Vô Tận — Khởi Nguồn`) | **`PASS`** | Nền Potaufeu + quái mới `47eb0bba4` (bay + đất) đồng tông, đẹp. |
| **`193`** (`Lõi Hủy Diệt U6`) | **`PASS`** | Đẹp, đêm trăng máu + `Phù Thủy Hắc Ám` + nhà vòm + quái mượt. |
| **`197`** (`Vực Băng & Biển Sâu`) | **`ĐÃ SỬA`** | Thay bằng **`109` (Rừng băng, `70×24`, `tile=25 / bg=8 / bg_type=5`)**, đồng bộ lại tọa độ `T_TOP` (`y=432` hành lang chính) cho `waypoints` (`193↔197↔200`) và quái. |
| **`200`** (`Cung Điện Tối Thượng`) | **`ĐÃ SỬA`** | Thay bằng **`154` (Hành tinh Bill, `40×20`, `tile=29 / bg=16 / bg_type=0`)** — sàn đá vũ trụ liền mạch, cột trụ cung điện rõ nét, hết lỗi đứng lơ lửng. |
| **`195`** (`Địa Ngục Dung Nham`) | **`ĐÃ SỬA`** | Thay bằng **`76` (Núi đá, `70×20`, `tile=21 / bg=0 / bg_type=3`)** — đã verify trực tiếp trong game với `Chiến Binh Toppo` & `Ác Quỷ Janemba` đứng đúng mặt đất. |
| **`196`** (`Lâu Đài Ma Vương`) | **`ĐÃ SỬA`** | Thay bằng **`131` (Hành Tinh Yardrat, `60×25`, `tile=27 / bg=8 / bg_type=4`)** — tháp đá tối trên nền núi tuyết, đồng tông Lâu Đài Ma Vương, `waypoints`/`mobs` khớp exact `T_TOP`. |

*(Action Note cho BE: **ĐÃ XONG** — BE đã đồng bộ `data/map/{tile_map_data,item_bg_map_data}/{195,196,197,200}` sang `New/data/map/` (`185/185` SHA-256 parity) và tăng **`DataGame.vsMap`** `9 → 10` để client cũ tự đồng bộ lại map. Trên VPS chỉ cần pull `main` và chạy lại `scripts/fix_maps_186_188_193_200.sql`.)*

**Các đầu việc BE / phối hợp dài hạn:**
1. **`DONE` — `enable_all_features_and_giap6_icon.sql` tương thích MariaDB 10.4:** đã thay `CAST('true' AS JSON)` bằng literal JSON string trong `JSON_MERGE_PATCH(...)`.
2. **`OPEN` — `ItemData` `writeByte → writeShort`** (phối hợp dài hạn BE + Unity + J2ME để sync đủ option `#255` *Dư ảnh cấp #*).
3. **`DONE` — `VipMilestoneService.autoPickupUntilMs`:** đã nạp lại từ DB (`vip_milestone_claims` JOIN `vip_milestone_config`) khi cache miss và xóa cache ngay khi revoke/chargeback.
4. **`OPEN` — Bảo mật mật khẩu plaintext → bcrypt** (phối hợp dài hạn BE + Web + DB).
5. **`DONE` — Cảnh báo HikariCP khi boot:** đã set `config.setIdleTimeout(...)` hợp lệ `< maxLifetime - 30s` trong `src/data/LocalManager.java`.

### H4. BE Đã Hoàn Tất Toàn Bộ H2 & H3 (`DataGame.vsMap = 8` + Thiết Kế Lại 8 Map `186–188, 193, 195–197, 200`)
- **Đã tăng `DataGame.vsMap`: `7 → 8`** (`src/data/DataGame.java`) để Unity/J2ME tự xóa & tải lại cache `NRmap*` cho cả 6 tầng Tháp Vô Tận (`167, 169–173`) lẫn 8 map Bang Chiến & Mở rộng (`186–188, 193, 195–197, 200`).
- **Đã đồng bộ Tháp Vô Tận (`167, 169–173`)** từ `data/map/` sang `New/data/map/` (`185/185` parity).
- **Đã clone 8 cặp `(tile_map_data, item_bg_map_data)` gốc full-width (`is_map_double = 0`)** bằng script `scripts/rebuild_new_maps_186_200.py`, tính lại toàn bộ tọa độ `waypoints` (khớp 2 chiều trái/phải) & `mobs` bám sát mặt đất `T_TOP` thật (`tile_set_info`), và xuất SQL idempotent **`scripts/fix_maps_186_188_193_200.sql`**:

| Map ID | Tên Map | Map Nguồn | Kích thước | `tile_id / bg_id / bg_type / planet` | `item_bg` |
|:---:|---|:---:|:---:|:---:|:---:|
| **`186`** | Lãnh Địa Trái Đất | `6` (Đông Karin) | `52×20` | `4 / 3 / 0 / 0` | `254 B` |
| **`187`** | Lãnh Địa Namếc | `10` (Thung lũng Namếc) | `52×20` | `6 / 5 / 0 / 1` | `296 B` |
| **`188`** | Lãnh Địa Xayda | `19` (Thành phố Vegeta) | `52×21` | `11 / 10 / 0 / 2` | `254 B` |
| **`193`** | Lõi Hủy Diệt U6 | `151` (Hành tinh bóng tối) | `70×21` | `12 / 11 / 0 / 2` | `506 B` |
| **`195`** | Địa Ngục Dung Nham | `79` (Núi khỉ đỏ) | `70×23` | `19 / 11 / 0 / 2` | `254 B` |
| **`196`** | Lâu Đài Ma Vương | `98` (Ngọn núi phía bắc) | `70×22` | `23 / 8 / 100 / 2` | `320 B` |
| **`197`** | Vực Băng & Biển Sâu Ma Giới | `158` (Bắc thánh địa) | `70×30` | `25 / 8 / 5 / 2` | `56 B` |
| **`200`** | Cung Điện Tối Thượng | `145` (Võ Đài Siêu Cấp) | `70×35` | `13 / 10 / 0 / 2` | `272 B` |

- **SQL bắt buộc chạy trên VPS/prod (cả 2 đều idempotent):**
  1. `scripts/fix_endless_tower_maps_167_173.sql` (6 tầng Tháp Vô Tận từ FE `4210a59a3`)
  2. `scripts/fix_maps_186_188_193_200.sql` (3 map Bang Chiến + 5 map Mở rộng + waypoints/mobs chuẩn `T_TOP`)
- **Lưu ý cho FE:** Bản build kế tiếp nên test live toàn bộ 8 map mới với `vsMap = 8` (lưu ý `map 197` vách băng trên `y <= 384` hồi Oxy, vùng trũng dưới `y = 432` tụt Oxy đúng cơ chế!).
- *(Ghi chú thêm: BE đã khóa toàn bộ tính năng/map mới mặc định chỉ Admin thấy qua `FEATURE_NEW_FEATURES_ADMIN_ONLY = true` + mở đủ 36 cờ trên cả Desktop Panel & Web Admin; riêng Tủ Hào Quang luôn mở công khai và 120 sprite Aura `285..314` đã phóng to sắc nét ở `main @ f5eeb9622`.)*

### H5. Bàn giao FE: Hệ thống 5 cấp Bông Tai Porata (BT1 → BT5 Mẫu C), `cmd 125` (`type 11/12`), `vsItem = 23` & Admin-Lock (`main @ 6c8441380`, 29/12/2026)

**Bối cảnh & Phiên bản dữ liệu hiện tại:**
- BE: `main @ 6c8441380` | Web: `web @ 00f9d27`
- **`DataGame.vsItem = 23`** (tăng `22 → 23`) | **`DataGame.vsMap = 10`** (tăng `9 → 10`)
- **SQL idempotent cần chạy trên VPS/dev trước khi test:** `scripts/sprint10_bt5_and_bt4_upgrade.sql` — upsert `#1930/#1931/#1933/#1934/#1935`, bật `FEATURE_BT4` & `FEATURE_BT5`, và cấp sẵn `#1933` (BT5 max option `[72,5],[50,25],[77,25],[103,25],[30,0]`) + `#1935 x10` + `#1934 x40.000` cho tài khoản Admin **`1` / `1`**.

**6 đầu việc FE Unity/C# cần làm & kiểm tra:**

1. **`[BẮT BUỘC]` Protocol `cmd 125` (`fusionEffect`) hỗ trợ `type = 11` & `type = 12`:**
   - BE đã thêm `ConstPlayer.HOP_THE_PORATA4 = 11` và `ConstPlayer.HOP_THE_PORATA5 = 12`, gửi qua `Message(125)` (`writeByte(type)`).
   - FE kiểm tra `ReadMessage.cs` / `Char.cs` (`setFusion` / handler `cmd 125`) đảm bảo `type == 11` và `type == 12` được nhận diện là hợp thể Porata (phát hiệu ứng lóe sáng + cờ trạng thái hợp thể giống `type == 6/8/10`, tuyệt đối không rơi vào nhánh `default` hay reset về `0`).
2. **`[NÊN LÀM]` Cập nhật phím tắt / nút Hợp Thể Nhanh (`CyberModUI` / `AutoUtil`):**
   - Nếu mod Unity có phím tắt hoặc nút quét hành trang tìm Bông Tai Porata để hợp thể nhanh, cập nhật thứ tự ưu tiên từ cao xuống thấp: **`1933 (BT5) > 1930 (BT4) > 1819 (BT3) > 921 (BT2) > 454 (BT1)`**.
3. **`[KIỂM TRA]` 5 bộ Icon mới `29322..29326` (`x1..x4`) & Cache `vsItem = 23`:**
   - Đã commit đủ 20 PNG vào `data/icon/x{1..4}/29322..29326.png` (`29322` `#1930` BT4 Tím Vũ Trụ, `29323` `#1931` Mảnh BT4, `29324` `#1933` BT5 Mẫu C Bạch Kim Thánh Quang + Halo, `29325` `#1934` Mảnh BT5, `29326` `#1935` Khóa 2 Dòng BT5).
   - Client cũ sẽ tự xóa cache item & tải lại khi nhận `vsItem = 23`. Nếu bản build Unity có nhúng gói icon offline/bundle cục bộ thì cần đồng bộ thêm 5 ID icon trên.
4. **`[KIỂM TRA]` Bộ Sprite Cải Trang Hợp Thể riêng theo từng cấp (`Player.idOutfitFusion` 15 dòng):**
   - Bảng đối chiếu `head / body / leg` hiện BE đang gửi (toàn bộ là `part` có sẵn trong `data/update_data/part`):
     - **BT4 (`type=11`):** Trái Đất `2161/2164/2165` (*Vegito Ego*, icons `26217/26262/26274`), Namếc `1410/1411/1412` (*Pôcôlô Dragon*), Xayda `2119/2125/2126` (*Gogeta Ego*, icons `29233/29288/29304`).
     - **BT5 (`type=12`):** Trái Đất `2122/2125/2126` (*Gogeta UI-Ego*, icons `29240/29288/29304`), Namếc `906/904/905` (*Thánh Quang White*), Xayda `2117/2125/2126` (*Gogeta UI Silver*, icons `29228/29288/29304`).
   - FE xác nhận live trong game các icon `Vegito/Gogeta` (`26217..26274`, `29228..29304`) render đủ, không bị tàng hình/lệch chân (nếu VPS thiếu PNG các ID này trong `data/icon/x1..x4` thì báo BE chép bổ sung từ gói `IconNew/`).
   - *(Mở rộng Phase 2 — tùy chọn):* Nếu muốn nâng cấp ngoại hình BT5 lên bộ sprite riêng *Bạch Kim Thánh Quang + Vòng Halo* cho 3 hành tinh, FE + BE sẽ phối hợp thêm 9 `part` mới và tăng `vsData`.
5. **`[KIỂM TRA]` Hào Quang 3 lớp riêng cho từng cấp Hợp Thể (`Service.resolveEquipmentAuraId`):**
   - BE tự động đẩy live 3 lớp (`Ring → Back → Char → Front`) khi hợp thể và trả về hào quang trang bị cũ khi tách hợp thể (`Pet.java` + `Service.refreshEquipmentAura`):
     - `BT1` → `287 / 297 / 307` (Vàng Thánh Chiến)
     - `BT2` → `291 / 301 / 311` (Ngọc Lục Bảo)
     - `BT3` → `288 / 298 / 308` (Băng Huyền Ảnh)
     - `BT4` → `286 / 296 / 306` (Tím Vũ Trụ — Ultra Ego)
     - `BT5` → `292 / 302 / 312` (Bạch Kim Thánh Quang — Archangel)
   - FE test chuyển cảnh `Hợp thể ↔ Tách hợp thể` ở 60/144 FPS xem Z-order có bị chồng/kẹt effect cũ không.
6. **`[LƯU Ý TEST]` Khóa Admin-Only tuyệt đối (`FEATURE_NEW_FEATURES_ADMIN_ONLY = true`, `b209d2b04`):**
   - `cmd 120` sub `4/5/6` (Tủ đồ / VIP / Event) và toàn bộ tính năng mới (`BT4`, `BT5`, `+10`, `ĐTS`, Map `167–200`, Giftcode chiến dịch) đều đã khóa tuyệt đối chỉ Admin (`isAdmin()`) thấy/dùng cho đến khi mở cờ.
   - FE dùng tài khoản Admin **`1` / `1`** (đã có sẵn BT5 `#1933` trong hành trang sau khi chạy `scripts/sprint10_bt5_and_bt4_upgrade.sql`) để test đủ luồng Hợp thể BT5, Bà Hạt Mít (Nâng cấp BT4→BT5 & Mở chỉ số BT5 khóa 2 dòng `#1935`), và 14 map mới.

**Kết quả FE hoàn tất & kiểm thử live Phần H5 (`v2.4.4`, 29/12/2026):**
- **`Char.cs` (`setFusion`, Unity `client-unity`):** hỗ trợ đủ `cmd 125` `type = 6/8/9/10/11/12` (phát `Effect(38)` lóe sáng cho cả BT1..BT5 & Gogeta); sửa `fusion == 0 || fusion == 1` → `isNhapThe = false` (trước đây `NON_FUSION = 0` rơi vào nhánh `else` gây kẹt `isNhapThe = true`). Đã đồng bộ cùng fix `var1 == 0 || var1 == 1` sang **J2ME** (`src/nro/Char.java:b(byte)`, `javac -source 8 -target 8` exit `0`).
- **`Mod/Utils.cs` (`usePorata` — phím `F` / chat `bt`):** thêm helper `getIndexItemBagByPriority(params short[])` (có null-check) và chuyển `usePorata()` sang `1933 (BT5) > 1930 (BT4) > 1819 (BT3) > 921 (BT2) > 454 (BT1)` đảm bảo ưu tiên tuyệt đối theo cấp, không phụ thuộc vị trí ô túi đồ.
- **`Mod/ModMenu/CyberModUI.cs`:** tăng `DISPLAY_VERSION = "2.4.4"` (giữ nguyên 100% UI gốc NRO & `GameMidlet.VERSION = "2.4.0"`).
- **Icon & cache `vsItem = 23` / `vsMap = 10`:** Unity tải icon động trực tiếp từ server (không nhúng bundle offline). Đã xác nhận đủ **13 bộ icon** (`26217/26262/26274`, `29228/29233/29240/29288/29304`, `29322..29326`) trên cả `x1..x4` trong `origin/main`.
- **Kiểm thử live trên BE local `f18cdf782` (acc Admin `1` / `1`, `gender=0`, *Làng Mori* `m7`):**
  - `h5_bag_tab4.png`: `#1933` *Bông tai Porata cấp 5 [+5]* hiển thị icon **`29324`** sắc nét, không mất icon.
  - `h5_after_chat_bt_1s.png`: lệnh chat `bt` ưu tiên chọn **BT5 `#1933` (ô 52)** thay vì **BT3 `#1819` (ô 5)** → HP tăng `400M → 575,01M` (`+43,75%`), KI `100M → 143,75M`, phát silhouette trắng `Effect(38)` đúng lúc.
  - `h5_bt5_fused.png`: ngoại hình BT5 Trái Đất (`2122/2125/2126` *Gogeta UI-Ego*) sắc nét, đủ đầu/thân/chân, đứng chuẩn mặt đất ở `60 FPS`.
  - `h5_bt5_refused.png`: `SendKeys "f"` tách hợp thể về `400M / 100M` và trả về ngoại hình cũ (`#1817`) sạch sẽ. `Player.log`: **`0` C# gameplay exceptions**, **`UPDOWN_WARNINGS=0`**.
  - **Kết quả sửa & kiểm thử lại Aura 3 lớp BT5 (`292/302/312`) + toàn bộ 30 Aura (`285..314`, 29/12/2026):**
    - **Nguyên nhân gốc rễ (BE commit `f5eeb9622`):** `scripts/upscale_auras_285_314.py` dòng 191 thiếu offset `+ c * CELL_W, + r * CELL_H` trong `alpha_composite`, làm cả 16 frame bị ghép chồng lên ô `(0, 0)` và **15/16 frame bị xóa trắng** trên toàn bộ 30 aura (`120` PNG `x1..x4`).
    - **Đã sửa:** sửa offset ô + bỏ phụ thuộc `numpy` (dùng Pillow `RGBa` + `assert` chặt đủ `16/16` ô & viền trong suốt `1px`), khôi phục 30 nguồn sạch từ `f5eeb9622~1` và tái tạo đủ `120/120` PNG chuẩn `16/16` frame.
    - **Đã sửa Unity `Char.cs`:** thêm `hasCustomAuraEff()` để **ẩn hào quang tím 40 tỉ (`clevel >= 16`)** trong `paintSuperEffBehind`/`paintSuperEffFront` khi nhân vật đang bật aura 3 lớp (`285..314`), tự hiện lại bình thường khi tách hợp thể / tắt aura.
    - **Verify live (`Làng Mori`, `60 FPS`, `GAMEPLAY_EXC_COUNT=0`, `UPDOWN_WARNINGS=0`):**
      - `h5_aura_02_bt5_fused.png` & `h5_aura_03_bt5_fused_still.png`: hiện rõ trọn vẹn **3 lớp Bạch Kim Thánh Quang (`312` vòng pháp trận dưới chân → `292` lửa vàng-trắng sau lưng → *Gogeta UI-Ego* → `302` tia sét phía trước)**, **ẩn hoàn toàn aura tím 40 tỉ** kể cả khi đứng yên vượt `timeBlue`.
      - `h5_aura_04_unfused.png`: tách hợp thể gỡ sạch cả 3 lớp BT5, `$Đệ tử` hiện lại và **aura tím 40 tỉ tự quay lại bình thường**.
  - **Lưu ý nhỏ còn lại gửi BE:**
    1. `PlayerQoLService.handleBongTai` (`src/services/PlayerQoLService.java:407`) hiện mới kiểm tra tới **BT4 (`#1930`)**, chưa bổ sung **BT5 (`#1933`)** và alias `"bt5"`.
    2. Trên bản Windows Dev, phím đơn `keybd_event` không kích hoạt `usePorata()` ổn định bằng `SendKeys` / chat `bt` (bàn phím thật vẫn dùng `F` bình thường; theo dõi thêm nếu có người chơi báo).

### H6. Bàn giao BE: 3 bộ Hào Quang BT5 riêng theo 3 Hành Tinh (`315..323`) & Fix cụt đầu `285..294` (`29/12/2026`)

**1. Đã hoàn tất phía Asset & Client Unity (`client-unity`):**
- **Sửa triệt để lỗi cụt đầu trên 10 bộ Back Aura cũ (`285..294`, `x1..x4`):** cập nhật `scripts/upscale_auras_285_314.py` thêm `TOP_HEADROOM = 14` và `feather_top_crown()` tạo đỉnh nhọn mềm, tái tạo sạch `40` PNG `285..294` (`x1..x4`). Đã kiểm chứng live `#292` hết hẳn vết cắt phẳng (`bt5_live_00_292_fixed.png`).
- **Tạo mới 3 bộ Hào quang 3 lớp riêng cho BT5 (`315..323`):** `scripts/build_bt5_planet_auras_315_323.py` xuất đủ **36 PNG (`x1..x4`) + 9 file `data/effdata/DataEffect_{315..323}`** (`3×3` 9 frame, `80×84` logical = `320×336` px/ô ở `x4`, sheet `960×1008`, `dx=-40, dy=-74`, chuẩn `b62=0`, luôn giữ khoảng trống đỉnh `>= 16px`).

| Hành tinh (`pl.gender`) | Back Flame (`layer=0`) | Front Lightning (`layer=1`) | Ground Ring (`layer=0 → paintEffGround`) | Chủ đề & Màu sắc |
|---|---|---|---|---|
| **Trái Đất (`0`)** | **`315`** | **`318`** | **`321`** | *Thiên Sứ Bạch Kim* — Bạch kim trắng, vàng hoàng kim, ánh xanh thiên thanh, vòng sao 8 cánh |
| **Namếc (`1`)** | **`316`** | **`319`** | **`322`** | *Thần Long Lục Bảo* — Ngọc lục bảo, xanh ngọc, vàng cổ ngữ Porunga, vòng 7 ngọc Rồng Thần |
| **Xayda (`2`)** | **`317`** | **`320`** | **`323`** | *Hủy Diệt Tinh Vân* — Tím hoàng gia Ultra Ego, hồng hủy diệt Hakai, lõi bạc, vòng 6 tia Hakai |

- **FE Unity đã sẵn sàng (`Char.cs`):** mở rộng `hasCustomAuraEff()` bao gồm **`285..323`** (ẩn aura tím 40 tỉ khi đang bật aura 3 lớp), định tuyến `321..323` vào `paintEffGround` và loại trừ khỏi `paintEffBehind` để giữ chuẩn Z-order `Ring → Back → Char → Front`.
- **Kiểm thử live (*Làng Aru*, `60 FPS`, `GAMEPLAY_EXC_COUNT=0`, `UPDOWN_WARNINGS=0`):** qua lệnh preview cục bộ `bt5demo <0|1|2|off>` (đã gắn trong `GameEvents.OnSendChat()` + `Mod/Utils.cs`) đã chụp đủ 4 ảnh xác nhận:
  - `bt5_live_00_292_fixed.png` (`#292` hết cụt đầu).
  - `bt5_live_01_td_315.png` (Trái Đất `321/315/318`).
  - `bt5_live_02_nm_316.png` (Namếc `322/316/319`).
  - `bt5_live_03_xd_317.png` (Xayda `323/317/320`).
  Tất cả đều vút nhọn cao trên đỉnh tóc Gogeta, 0% đứt đầu, ẩn sạch aura tím 40 tỉ.

**2. Đầu việc BE cần đấu nối (`src/services/Service.java`):**
1. **`resolveEquipmentAuraId(Player pl)`:** khi `pl.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5`, rẽ nhánh theo `pl.gender`:
   ```java
   if (pl.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5) {
       if (pl.gender == ConstPlayer.NAMEC) {
           return 316; // BT5 Namếc -> Thần Long Lục Bảo
       }
       if (pl.gender == ConstPlayer.XAYDA) {
           return 317; // BT5 Xayda -> Hủy Diệt Tinh Vân
       }
       return 315; // BT5 Trái Đất -> Thiên Sứ Bạch Kim
   }
   ```
2. **`resolveAuraRingId(Player pl, int backEffId)` & `resolveAuraFrontId(Player pl, int backEffId)`:** thêm nhánh cho `315..317`:
   ```java
   // Trong resolveAuraRingId:
   if (backEffId >= 315 && backEffId <= 317) {
       return backEffId + 6; // 315->321, 316->322, 317->323
   }
   // Trong resolveAuraFrontId:
   if (backEffId >= 315 && backEffId <= 317) {
       return backEffId + 3; // 315->318, 316->319, 317->320
   }
   ```
3. *(Tùy chọn)* Mở rộng lệnh `aura` trong `src/server/FeatureTestCommands.java` nếu muốn cho người chơi/admin preview thêm `315..323` từ phía server.
4. *(Nhắc lại từ H5)* `PlayerQoLService.handleBongTai` hiện mới kiểm tra tới BT4 (`#1930`), cần bổ sung BT5 (`#1933`) và alias `"bt5"`.

**BE xác nhận hoàn tất H5 + H6 & cập nhật Đệ Tử (29/12/2026):**
- Đã đấu nối xong 3 bộ Hào Quang BT5 theo hành tinh (`315/318/321` Trái Đất, `316/319/322` Namếc, `317/320/323` Xayda) trong `src/services/Service.java` (`resolveEquipmentAuraId`, `resolveAuraRingId`, `resolveAuraFrontId`).
- Đã cập nhật `PlayerQoLService.handleBongTai` hỗ trợ BT5 (`#1933/#1934/#1935`) + alias `"bt5"`, và cho Admin preview `aura 315..317` / `321..323` trong `src/server/FeatureTestCommands.java`.
- Đã nâng cấp hệ thống Đệ Tử 4 bậc: bắt buộc qua Đệ Black (`typePet == 5`) mới mở `#1795`, Đệ Black `700k/28k` ngang SP 120 tỷ (`9` ô đồ / `5` skill), 3 đệ cuối `1M/40k` (`10` ô đồ gồm ô `9` Thú cưỡi/Cánh bay, `6` skill với Tuyệt Kỹ thứ 2 mở ở `80B`, Hakai `8%` cả Kid Beer) — chạy động hoàn toàn trên `CMD -107`, không cần sửa client.
- **Nhắc FE:** push nhánh `client-unity` `v2.4.4` và xuất release `win64-v2.4.4-prod` để đồng bộ bản `.exe` mới (hiện GitHub Releases mới nhất vẫn là `win64-v2.4.3-prod`).




---

## H7. Bàn giao BE: Đồng bộ cờ kích hoạt `session.actived` (`active = 1`) qua `cmd 120` sub `1`

FE Unity đã cập nhật thêm thanh HUD tên map/khu/tọa độ/ngày giờ, tối ưu các vòng lặp mod, sửa Xmap đi boss mới (`197`/`200`/`160–163`, nhãn `(Admin Test)` trên GokuSSJ/Whis) và bổ sung **Auto KS Boss (1-Hit)** (`Mod/Auto/AutoKsBoss.cs`) yêu cầu tài khoản đã kích hoạt (`active = 1`) hoặc Admin. Hiện FE đọc thêm 1 boolean tùy chọn cuối payload `cmd 120` sub `1` (tương thích ngược: chưa có cờ thì fallback về `isAdmin`).
*(Ghi chú: bản release `win64-v2.4.4-prod` đã xuất trước đó; sau khi BE thêm H7 sẽ xuất bản Prod tiếp theo.)*

**Đầu việc BE cần thêm (2 dòng):**
1. **`src/server/ServerManager.java` (`sendDynamicConfig`, dòng ~516):**
   ```java
   msg.writer().writeBoolean(session.isAdmin);
   msg.writer().writeBoolean(session.actived); // H7: đồng bộ cờ active = 1 cho FE
   ```
2. **Khi tài khoản vừa kích hoạt thành công** (`OngGohan.java`, `VipMilestoneService.java`, `PlayerDAO.java` sau khi set `session.actived = true`): gọi lại `ServerManager.sendDynamicConfig(session);` để FE mở khóa Auto KS Boss ngay mà không cần relog.

**BE xác nhận hoàn tất H7 (29/12/2026 — commit `45b2c596b`):**
- Đã thêm `msg.writer().writeBoolean(session.actived);` vào cuối `ServerManager.sendDynamicConfig(MySession)` (`cmd 120 sub 1`).
- Đã gọi lại `ServerManager.sendDynamicConfig(...)` ngay sau khi kích hoạt thành công tại cả 3 điểm: `PlayerDAO.java`, `OngGohan.java`, `VipMilestoneService.java`.
- *(Thông tin thêm)* BE đã thêm 2 danh hiệu động 8 frame mới (`DataEffect_324/325` 175B, `ImgEffect_324/325.png` x1..x4, icon `31863/31864`, item `#1998/#1999`, `DataGame.vsItem = 25`), chạy động hoàn toàn qua `CMD 24` / `CMD -66` — không cần sửa code FE.

---

## H8. Báo lỗi UI cho FE (Win64 `v2.4.5`): Thanh HUD Map/Khu/Tọa độ/Ngày giờ đè lên icon buff `ItemTime`

**Mô tả lỗi (ảnh chụp thực tế từ người dùng 29/12/2026):**
- Thanh HUD đen mới (`Làng Aru · Khu 3 · X:885 Y:432 · 29/12/2026 17:32:19`) ở góc trên bên trái đang **đè thẳng lên nửa trên hàng icon buff `ItemTime`** (`Bổ huyết`, `Giáp xên`, `Cuồng nộ`,...) và nằm sát/đụng nút mũi tên cam thu gọn panel bên mép trái.

**Đề xuất hướng sửa cho FE (chọn 1 trong 2):**
1. **Cách A (Khuyến nghị):** Dời thanh HUD Map/Khu/Tọa độ/Ngày giờ ra vùng trống — đặt **ngay dưới thanh top-center `FPS · K3 · X bật · ADM · Menu [X]`** (hoặc góc dưới trái phía trên thanh skill) để hoàn toàn tách biệt với hàng icon buff `ItemTime` và mũi tên cam bên trái.
2. **Cách B:** Nếu giữ thanh HUD ở góc trên trái dưới khung HP/KI, cần **dịch `x` sang phải tránh nút mũi tên cam** và **đẩy toàn bộ hàng icon buff `ItemTime` + dòng text đếm ngược (`Nhận ngẫu nhiên bùa...`) xuống thêm `+24..28px`** khi thanh HUD đang hiển thị.

**FE xác nhận hoàn tất H8 (30/12/2026 — `client-unity` commit `cdae01bdb`):**
- Đã tách `stripX` cách rõ nút mũi tên cam (`Mathf.Max(24f, arrowLogicalW + 10f)`) và xuất `CyberModUI.MapInfoStripBottomLogicalY` theo đúng `uiScale` / `zoomLevel`.
- Đã neo động hàng icon buff `ItemTime` (căn giữa `24×24`) và dòng text đếm ngược `textTime` ngay bên dưới thanh HUD trong `GameScr.cs` (không còn chồng lấp ở mọi độ phân giải/DPI); Dev EXE compile sạch (`UNITY_BUILD_EXIT=0`).

---

## v2.4.5 PROD (Bộ 4 App — Đã phát hành 30/12/2026)

- **Source:** `client-unity @ cdae01bdb` (bao gồm bản vá **H8**) · `client-j2me @ 8dad50edf`
- **Endpoint PROD:** `163.227.231.243:14445` · `https://trathutuoitho.online`
- **Release tags:** [`win64-v2.4.5-prod`](https://github.com/dangcntt/nrober/releases/tag/win64-v2.4.5-prod) (Win64 + APK + JAR) · [`ios-xcode-v2.4.5`](https://github.com/dangcntt/nrober/releases/tag/ios-xcode-v2.4.5) (iOS IPA, workflow [`52653138486`](https://github.com/dangcntt/nrober/actions/runs/52653138486) `success`)

| Nền tảng | Tệp | Commit | Dung lượng | SHA-256 |
|---|---|---|---:|---|
| **Win64 EXE** | [`TraThuTuoiTho-Win64.zip`](https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho-Win64.zip) | `cdae01bdb` | `62.91 MB` (`65,970,553` B) | `f20f14cee2485e84d0a446bcc1b179b9f1cc7c9fa67da7b03472350c7cb1dee4` |
| **Android APK** (`v2.4.5`, code `245`) | [`TraThuTuoiTho.apk`](https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho.apk) | `cdae01bdb` | `78.48 MB` (`82,290,309` B) | `2371f10be1dcb6431d77cf88fb5af29a87ad5083f4a8ec16db44e40cbb730c57` |
| **J2ME JAR** | [`TraThuTuoiTho.jar`](https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho.jar) | `8dad50edf` | `1.81 MB` (`1,897,413` B) | `6897f5c67c7a2af6f68468b193f61b37690839e32a4bd933b2fa9ecc59a40542` |
| **iOS IPA** (unsigned) | [`TraThuTuoiTho-unsigned.ipa`](https://github.com/dangcntt/nrober/releases/download/ios-xcode-v2.4.5/TraThuTuoiTho-unsigned.ipa) | `cdae01bdb` | `66.27 MB` (`69,488,251` B) | `5c8c6ecc09d07ce8440917bff504ab9bf6ea41073099a5ca67c0a19e1b861616` |

---

## H9. Bàn giao FE: Rebuild toàn bộ 9 map mới (`tile_id 43..51`, `bg_id 34..42`), Biển sâu Map 197 & Ocean/Oxy HUD (`vsMap = 12`, `vsRes = 2`)

- **Tài liệu Prompt & Đặc tả đầy đủ (gửi thẳng cho FE):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Thay đổi BE (chưa push — chờ duyệt ảnh preview):**
  - 9 bộ **tileset mới `43..51`** (`12` tile/bộ × `x1..x4` = `432` file trong `data/res/x{1..4}/<43..51>$<1..12>`, cập nhật `tile_set_Info` `n_sets = 51`).
  - 9 bộ **parallax BG 4 lớp liền mạch `34..42`** (`data/res/x{1..4}/b<34..42><0..3>`, `144` file).
  - 9 địa hình **`tile_map_data`** điêu khắc mới hoàn toàn (`167, 186, 187, 188, 193, 195, 196, 197, 200`), căn lại `item_bg_map_data` (`597..628`), `eff_map` (`330..339`), `waypoints`, `mobs` đúng `T_TOP` qua `scripts/rebuild_9_new_maps_custom_all.sql`.
  - Tăng **`DataGame.vsMap = 12`**, **`DataGame.vsRes = 2`** (giữ `vsItem = 28`).
- **Đầu việc FE ưu tiên:**
  1. Kiểm tra `TileMap.cs` (`getTile` cho `tileID >= 43`, fallback `x1`) & `GameCanvas.cs` (`loadBG` `yb[0..3]` cho `bg_id = 34..42` không hở seam).
  2. Map `197`: phủ nước + tia `caustics` dưới `y = 392`, nâng cấp Thanh Oxy HUD (`cmd 120 sub 4`, 4 mốc màu, viền đỏ/xanh nhấp nháy khi `flags & 0x02`).
  3. Lớp phủ khí quyển nhẹ (`<= 12%`) cho `195` (dung nham), `193` (Hakai), `196` (trăng máu), `200/167` (thiên giới), `186–188` (3 phe).
  4. Đồng bộ Xmap `TextData` cho 8 map vừa khôi phục (`78, 95, 101, 116, 121, 125, 130, 134`) và nghiệm thu live (`testoxy`, `oxy 45/20/0/100`).

---

## H10. Báo lỗi `[P0]` Tàn Sát kẹt nóc cầu/hang & Yêu cầu kết hợp Tự Động Luyện Tập (`#521`)

- **Chi tiết đầy đủ gửi FE (Mục 3):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Bug 1 (`Mod/PickMob/PickMobController.cs`):** trên map nhiều tầng/hang (tái hiện thực tế ở **Map `195`**), `Utils.GetYGround(mobFocus.x)` quét từ `y = 0` nên trả về **mái bục trên** thay vì nền tầng dưới chứa quái → nhân vật đứng im trên cầu nhìn dấu `X` đỏ dưới hang. Cần thêm **`Utils.GetYGroundNear(x, refY)`** (quét từ `refY - 24` trở xuống) và xử lý vượt mép/chống kẹt khi `IsTeleportToMob == false` (`stuckTicks > ~2s`).
- **Tính năng 2 (Kết hợp Tàn Sát × Item `#521` *Tự động luyện tập* / Auto-Train Mode):** hợp nhất vòng lặp giữa `PickMobController` và `GameScr.isAutoPlay` (icon buff `4387`, tùy chọn tự dùng `#521` nếu còn trong túi) **hoặc** bổ sung chế độ **Tàn Sát chuẩn TĐLT** (xuống hang/lên bục mượt, xoay tua skill không khựng, hồi HP/KI, nhặt đồ gần, chống kẹt map nhiều tầng `195–197`).

---

## H11. Yêu cầu `[P1]` Nút Con Mắt xem Tổng Hiệu Ứng & Chỉ Số Cộng Dồn (`Panel.cs`)

- **Chi tiết đầy đủ gửi FE (Mục 4):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Giao diện header nhân vật:** sửa chữ `HP:` tràn đè nút đỏ `[X]`, đồng thời thêm nút **Con Mắt** (lưu RMS `panel_show_full_stats`) bật/tắt **Bảng Tổng Hiệu Ứng Nhân Vật** hiển thị mọi chỉ số khác `0` cộng dồn từ `arrItemBody` + `Intrinsic` + `ItemTime` + Set/Danh hiệu (`% Hút HP` `95`, `% Hút KI` `96`, `% Hút HP quái` `104`, `% Phản ST` `97`, `% Né đòn` `108`, `% SĐCM` `5`, `% SĐ/HP/KI/Giáp`, `% Vàng/TNSM`, `Kháng lạnh`, Set Kích Hoạt, Buff đang bật).
- *(Tùy chọn)* BE sẵn sàng bổ sung `cmd 120 sub 8` đẩy tổng chuẩn `NPoint` nếu FE cần đồng bộ cả Chuyển Sinh / Danh hiệu / Hợp thể.

---

## H12. Note về Auto KS Boss, `BossComboMacro` & Fix ID Bình Oxy (`AutoOxy.cs`)

- **Chi tiết đầy đủ gửi FE (Mục 5):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Tách riêng KS Boss & công cụ Admin:** ghi nhận `AutoKsBoss.cs` (`Q` / `/ksboss`, 3 giai đoạn kết liễu 1-hit ở ngưỡng `≤ oneHit`) và `BossComboMacro.cs` (`508403e5a`, `local-custom`, `SmartKsFinish`). Theo yêu cầu của Admin, **tuyệt đối không đưa** KS Boss, `BossComboMacro`, hay công cụ Admin vào hướng dẫn người chơi trên web (`docs/HUONG_DAN_SU_DUNG_MOD.md` & bài viết web `#142` đã lọc sạch). Nếu phát hành bản public cho người chơi thường, FE nên tách bằng cờ compile/build hoặc ẩn hoàn toàn ở UI & phím tắt public.
- **Fix nhỏ `Mod/Auto/AutoOxy.cs`:** hiện chỉ tìm `#1993`, nhưng Backend (`UseItem.java`) hỗ trợ cả **`#1898` (*Bình Oxy Ma Giới*)** và **`#1993`** → đề nghị FE quét cả hai ID.

---

## H13. Sửa lỗi toàn bộ Kỹ năng (QCKK `10`, Laze `11`, Tự Sát `14`, Biến Khỉ `13`, TTNL `8`, Skill mới `24–26`, Huýt Sáo `21`, Khiên `19`, Masenko `3`) — BE xong, FE harden chống kẹt

- **Chi tiết đầy đủ gửi FE (Mục 6):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **BE đã sửa xong (`SkillService.java`, `EffectSkillService.java`, `EffectSkill.java`, `NPoint.java`, `ChangeMapService.java`):**
  - `QCKK (10)` / `Makankosappo (11)`: tách luồng 3 gói người chơi thật vs 2 lần gọi Boss/Pet/Bot; gửi `-45 sub 5` mở khóa khi từ chối/đổi chiêu/xong chiêu; xóa cờ khi đổi map.
  - `Tự Sát (14)`: tự hẹn giờ nổ sau `2000ms` qua `TU_SAT_EXECUTOR` (chống lỗi client `Char.cs:4515` chặn gói nổ #2), mở khóa `-45 sub 5` khi từ chối `status=7` hoặc khi nổ.
  - `Super Kame (24)` / `Liên Hoàn Chưởng (25)` / `Ma Phong Ba (26)`: sửa hitbox dọc `_yObjTaget` khi không khóa mục tiêu (`x=-1, y=-1` → `120px`), cho ra chiêu ngay lần bấm đầu khi đổi skill (`status=20`), cộng `skillSelect.damage` cho `24/25`, bỏ tỉ lệ `2%` tự chết của Ma Phong Ba.
  - `TTNL (8)`: xử lý `status=2/3` trước kiểm tra cooldown, lấy đúng cấp `TAI_TAO_NANG_LUONG`.
  - `Biến Khỉ (13)`: gửi `-45 sub 5` khi từ chối `status=6`, lấy đúng cấp `BIEN_KHI` khi hoàn thành biến hình.
  - `Huýt Sáo (21)`: gọi `calPoint()` & cắt `hp <= hpMax` khi hết 30s. `Khiên (19)`: xóa icon `ItemTime 3784` khi hết thời gian. `Masenko (3)`: sửa tính đúp `percentXDame` của nội tại & Set Nail 5.
- **Đầu việc FE Unity bổ sung:**
  1. `Mod/Auto/AutoSendAttack.cs`: bỏ qua auto-attack khi `myChar.isFlyAndCharge || myChar.isStandAndCharge || myChar.isUseSkillAfterCharge || myChar.isLockMove || myChar.isWaitMonkey || myskill.template.id == 10 || myskill.template.id == 11`.
  2. `Char.cs`: gọi `stopUseChargeSkill()` ở các nhánh `return` sớm trong `setSkillPaint()` (`4494–4519`) và khi `updateSkillPaint()` (`2920–2962`) xóa `skillPaint = null` với `dart == null`; **thêm `isWaitMonkey = false;` vào `stopUseChargeSkill()` (`4652–4661`)** để nhận `-45 sub 5` khi Biến Khỉ bị từ chối.
  3. *(Tối ưu tùy chọn)* `Char.cs:2040` / `4515`: bỏ qua check cooldown lặp khi gửi gói nổ #2 của **Tự Sát (`14`)** (BE đã tự hẹn giờ nổ `2s` sẵn).

---

## H14. Báo lỗi UI `[P1]`: Lớp nền chữ nhật tối đè lên thanh HP / KI (`Mod/GameEvents.cs:1625–1654`)

- **Chi tiết đầy đủ gửi FE (Mục 7):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Nguyên nhân:** `OnPaintImageBar` gọi `g.setColor(new Color(0.2f, 0.2f, 0.2f, 0.6f))` + 4 lệnh `g.fillRect(...)` (`1641, 1644, 1649, 1651`) lót hộp đen mờ phía sau số HP/KI, cắt ngang & tràn viền thanh HP/KI.
- **Hướng sửa:** xóa 4 lệnh `g.fillRect(...)`, thay bằng đổ bóng chữ 1px hoặc viền `mFont` tối để chữ vàng sắc nét mà thanh HP/KI sạch đẹp.

---

## H15. Yêu cầu UI `[P1]`: Hiện tên tài khoản (`Username`) trong Quản Lý Tài Khoản & sửa lỗi `"unknown"`

- **Chi tiết đầy đủ gửi FE (Mục 8):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Đầu việc FE:**
  1. `Mod/AccountManager/InGameAccountManager.cs` (`794`, `1258`, `827`): luôn hiện `account.Username` (dạng `"{account.Username} ({account.Info.Name})"` khi đã có tên nhân vật, không bao giờ hiện `"unknown"`), thêm dòng `"TK: " + account.Username` ở panel chi tiết.
  2. `Mod/GameEvents.cs:484`: sửa điều kiện khớp server cho `!account.Server.IsCustomIP()` (so `account.Server.index == ServerListScreen.ipSelect` hoặc lấy từ `ServerListScreen.address`/`port`) để tự lưu đúng `Info.Name`, avatar & chỉ số.

---

## H16. Đồng bộ Cooldown Đổi Khu `20s` / `10s` TDLT (`AutoZone.cs`) & Gói Chỉnh Đẹp UI (`H14–H16`)

- **Chi tiết đầy đủ gửi FE (Mục 9):** [`docs/FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md`](FE_PROMPT_NEW_MAPS_REBUILD_AND_OCEAN_HUD.md)
- **Thay đổi BE (`main @ afbe6e9dd`):** `ChangeMapService.changeZone()` đã siết giới hạn đổi khu lên **`20s`** (khi đang dùng **Tự động luyện tập `#521`** / `isUseTDLT` giảm còn **`10s`**; Admin/Boss miễn giới hạn).
- **Đầu việc FE (`Mod/Auto/AutoZone.cs:11–12`):** nâng `SCAN_INTERVAL_MS` (hiện `2200L`) và `AVOID_COOLDOWN_MS` (hiện `5000L`) lên **`20_500ms`** mặc định / **`10_500ms`** khi bật TDLT (icon buff `4387` / `GameScr.isAutoPlay`), đồng thời tự lùi nhịp khi nhận popup `"Chưa thể chuyển khu vực lúc này"` từ server để tránh spam.
- **Gói làm đẹp UI gửi FE build gộp 1 lần:** **H14** (bỏ 4 ô hộp đen đè thanh HP/KI) + **H15** (hiện `Username` trong Quản Lý Tài Khoản, sửa `"unknown"`) + **H16** (đồng bộ nhịp `AutoZone.cs`).
