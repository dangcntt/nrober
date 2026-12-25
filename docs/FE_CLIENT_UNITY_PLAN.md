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
