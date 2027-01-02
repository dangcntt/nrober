# PROMPT & ĐẶC TẢ KỸ THUẬT CHO FE UNITY (`client-unity`)
## Chuyển Sinh Thần Cảnh 120 Tỷ — Thiên Sứ (`nclass 3`) & Thần Hủy Diệt (`nclass 4`) (H17–H22)

> **Copy toàn bộ nội dung file này gửi cho Agent/Dev FE Unity (`origin/client-unity`).**  
> **FE có thể code & test VFX song song NGAY HÔM NAY (không cần đợi BE push xong)** bằng mock-trigger local (`F9/F10`) theo đúng hợp đồng byte bên dưới.  
> **Phiên bản dữ liệu BE sẽ bump:** `DataGame.vsData = 15` · `DataGame.vsSkill = 2` · `DataGame.vsItem = 30`.

---

## 1. Nguyên tắc kiến trúc (Không sửa `CreateCharScr.cs`!)

- **BẮT BUỘC `ADMIN_ONLY` — KHÔNG HIỂN THỊ CHO ROLE THƯỜNG:**
  - Tuyệt đối **KHÔNG** thêm bất kỳ nút, tab, chữ, công tắc hay hotkey Divine Ascension nào vào `ModMenuMain` / `CyberModUI` cho người chơi thường.
  - Mọi HUD (thanh `Tích Bản Năng`, vòng cổ `31944`, ấn `32044`) và VFX chỉ được kích hoạt **thụ động** khi nhận packet `cmd 120 sub 9` / `sub 10` từ BE (BE đã khóa `DivineAscensionService.ADMIN_ONLY = true`, chỉ gửi cho tài khoản Admin và ẩn nút ở NPC với role thường).
- **KHÔNG** thay đổi `Char.cgender` (`0 = Trái Đất`, `1 = Namek`, `2 = Xayda`) và **KHÔNG** mở rộng mảng tạo nhân vật `hairID[3]`, `defaultBody[3]`, `MapTemplate[3]` — tránh toàn bộ nguy cơ crash ở màn hình tạo nhân vật và map tân thủ.
- Dạng **Thiên Sứ** và **Thần Hủy Diệt** là **Chuyển Sinh Thần Cảnh mốc 120 tỷ** (chọn tại NPC ở nhà: Ông Gôhan / Ông Moori / Ông Paragus). BE đồng bộ trạng thái & kích hoạt VFX qua **2 sub mới của `cmd 120`** (`sub 9` & `sub 10`), giữ nguyên luồng cũ.
- **Bản mẫu animation chuẩn (mở trình duyệt đối chiếu từng nhịp):**
  - Thiên Sứ: `thien_su_full_combat_mock.html` *(vfx nền đen `lighter`)*
  - Thần Hủy Diệt: `than_huy_diet_full_combat_mock.html` *(AAA Movie Edition — khe nứt không gian nền sau, không tích nộ!)*

---

## 2. Bảng Tài Nguyên Đầy Đủ BE Sẽ Đẩy Lên Server

### 2.1 Nhân vật (`part 2172..2181` & Icon `x1..x4`)

| Nhánh | Dạng / Bộ phận | `part_id` | Icon IDs (`data/icon/x{1..4}/`) | Ghi chú vẽ thêm |
|---|---|:---:|---|---|
| **Thiên Sứ** | Đầu **Merus** | `2172` | `31900..31902` | `3` frame (`front / look / back`) |
| **Thiên Sứ** | Đầu **Whis Tập Sự** | `2173` | `31903..31905` | `3` frame |
| **Thiên Sứ** | Đầu **Vados Tập Sự** | `2174` | `31906..31908` | `3` frame |
| **Thiên Sứ** | Áo Thiên Sứ (`17` frame) | `2175` | `31910..31926` | Cùng offset `TD_body_1` |
| **Thiên Sứ** | Quần Thiên Sứ (`14` frame) | `2176` | `31930..31943` | Cùng offset `TD_leg_2` |
| **Thiên Sứ** | **Vòng Cổ Thiên Sứ** | *(overlay)* | **`31944`** | Vẽ **nửa trên sau đầu/thân**, **nửa dưới trước cổ** |
| **Thần Hủy Diệt** | Đầu **Beerus** | `2177` | `32000..32002` | `3` frame |
| **Thần Hủy Diệt** | Đầu **Toppo Hakaishin** | `2178` | `32003..32005` | `3` frame |
| **Thần Hủy Diệt** | Đầu **Bản Ngã Tối Thượng** | `2179` | `32006..32008` | `3` frame |
| **Thần Hủy Diệt** | Áo Hakaishin (`17` frame) | `2180` | `32010..32026` | Cổ Ai Cập cyan–đen–vàng |
| **Thần Hủy Diệt** | Quần Hakaishin (`14` frame) | `2181` | `32030..32043` | Quần tím–đai vàng |
| **Thần Hủy Diệt** | **Ấn Hủy Diệt sau vai** | *(overlay)* | **`32044`** | Vẽ **sau nhân vật**, xoay chậm `0.45 rad/s` |

### 2.2 Bộ 18 Kỹ Năng (`nclass 3` & `nclass 4` — slot 7 dùng chung Khiên gốc `19 / 3784`)

| Slot | Thiên Sứ (`nclass 3`) — `skillTemplate.id` | Icon | Thần Hủy Diệt (`nclass 4`) — `skillTemplate.id` | Icon |
|:---:|---|:---:|---|:---:|
| 1 | `27` — Quyền Trượng Trảm | `31950` | `36` — Loạn Vũ Ma Trảo | `32050` |
| 2 | `28` — Thánh Quang Chưởng | `31951` | `37` — Liên Hoàn Đạn Hakai | `32051` |
| 3 | `29` — Ngưng Đọng Thời Gian | `31952` | `38` — Bạo Nộ Thần Hủy Diệt | `32052` |
| 4 | `30` — Đảo Ngược Thời Gian | `31953` | `39` — Hố Đen Trọng Lực | `32053` |
| 5 | `31` — Bản Năng Tự Vệ | `31954` | `40` — Mưa Thiên Thạch Diệt Thế | `32054` |
| 6 | `32` — Vòng Hào Quang Phong Ấn | `31955` | `41` — Búng Tay Xóa Sổ | `32055` |
| 7 | `19` — Khiên Năng Lượng *(gốc)* | **`3784`** | `19` — Khiên Năng Lượng *(gốc)* | **`3784`** |
| 8 | `34` — Thập Nhị Vũ Trụ Trận | `31957` | `43` — Thiên Hà Hủy Diệt Cầu | `32057` |
| 9 | `35` — Thiên Phạt Đại Thiên Sứ | `31958` | `44` — Hakai Tuyệt Diệt | `32058` |

### 2.3 12 Icon Nội Tại & 3 Icon Vật Phẩm Chuyển Sinh (`x1..x4`)
- **Thiên Sứ (`gender = 4`, `id 26..31`):** `31960..31965`
- **Thần Hủy Diệt (`gender = 5`, `id 32..37`):** `32060..32065`
- **3 Vật phẩm cốt truyện DBS (`item_template 2000..2002`):**
  - `2000` — **Thần Khí Đại Thiên Sứ** (`icon 32070`)
  - `2001` — **Mảnh Quyền Trượng Thiên Sứ** (`icon 32071`)
  - `2002` — **Hỏa Hồn Hủy Diệt** (`icon 32072`)
*(Lưu ý: `gender = 3` giữ nguyên cho 3 hành tinh gốc!)*

### 2.4 Bộ 20 Texture VFX Additive Nền Đen `#000000` (Đóng gói vào `Assets/Resources/DivineVFX/`)
> Tất cả dùng Material **Additive (`Blend One One`)** — nền `#000000` tự trong suốt 100%, không cần cắt alpha thủ công!

- **Từ `docs/divine_vfx/thien_su/` (9 file):**
  `vfx_mandala.png`, `vfx_supernova.png`, `vfx_verdictHalo.png`, `vfx_slash.png`, `vfx_uiAura.png`, `vfx_clock.png`, `vfx_seal.png`, `vfx_timeCage.png`, `vfx_goldChains.png`
- **Từ `docs/divine_vfx/than_huy_diet/` (11 file):**
  `vfx_hakaiSphere.png`, `vfx_hakaiExplosion.png`, `vfx_blackHole.png`, `vfx_meteor.png`, `vfx_groundCrack.png`, `vfx_spaceRift.png`, `vfx_magmaPillar.png`, `vfx_clawSlash.png`, `vfx_egoAura.png`, `vfx_hakaiSigil.png`, `vfx_hakaiVortex.png`

---

## 3. Đặc Tả Byte-Level Giao Thức `cmd 120` (S→C)

*(Mở rộng tiếp nối `sub 1..6` hiện có trên `cmd 120` — bảo đảm tương thích ngược, kiểm tra `available()` trước khi đọc.)*

### 3.1 `cmd 120 sub 9` — `DIVINE_STATE_SYNC` (Đồng bộ trạng thái & HUD)
```text
[byte  sub = 9]
[byte  schemaVer = 1]
[int   charId]              // player.id trong map
[byte  divinePath]          // 0 = Gốc, 1 = Thiên Sứ, 2 = Thần Hủy Diệt
[byte  divineForm]          // 0 / 1 / 2 (chọn 1 trong 3 dạng đầu)
[byte  flags]               // bitmask trạng thái đang bật:
                            //   0x01 = đang bật Dạng Thần (hiện vòng cổ 31944 / ấn 32044)
                            //   0x02 = đang bật Bản Năng Tự Vệ (Thiên Sứ - skill 31)
                            //   0x04 = đang bị Ngưng Đọng Thời Gian (skill 29)
                            //   0x08 = đang bị Phong Ấn Hào Quang (skill 32)
                            //   0x10 = đang bật Bạo Nộ Thần Hủy Diệt (skill 38)
                            //   0x20 = đang bị Choáng/Nhấc Hakai (skill 41 / 44)
[short uiChargeTenths]      // 0..300 (giá trị × 0.1 giây tích Bản Năng; 0 khi không dùng)
[short durationRemainSec]   // giây còn lại của hiệu ứng chính (nếu có)
```

**Mẫu đọc C# trong `Mod/Cmd120ExtHandler.cs` (`HandleMessage` -> `switch (sub)`):**
```csharp
case 9:
{
    if (r.available() < 12) { DrainRemaining(r); break; }
    sbyte schemaVer = r.readByte();
    int charId = r.readInt();
    sbyte divinePath = r.readByte();
    sbyte divineForm = r.readByte();
    byte flags = (byte)r.readByte();
    short uiChargeTenths = r.readShort();
    short durSec = r.readShort();
    Char ch = (Char.myCharz().charID == charId) ? Char.myCharz() : GameScr.findCharInMap(charId);
    if (ch != null)
    {
        ch.divinePath = divinePath;
        ch.divineForm = divineForm;
        ch.divineFlags = flags;
        ch.divineUiChargeSec = uiChargeTenths / 10f;
        ch.divineDurRemainSec = durSec;
    }
    break;
}
```

### 3.2 `cmd 120 sub 10` — `DIVINE_SKILL_VFX` (Kích hoạt VFX điện ảnh)
```text
[byte  sub = 10]
[byte  schemaVer = 1]
[int   casterId]            // ID người tung chiêu
[short skillTemplateId]     // 27..35 (Thiên Sứ) hoặc 36..44 (Thần Hủy Diệt)
[byte  targetType]          // 0 = self/area, 1 = player/boss, 2 = mob
[int   targetId]            // charId hoặc mobId (-1 nếu tự thân/vùng)
[short targetX]             // tọa độ X thế giới (dùng làm tâm nổ/hố đen/cột lửa)
[short targetY]             // tọa độ Y mặt đất tại mục tiêu
[short param1]              // giá trị phụ: mult×100 (skill 34), duration×10 (29/32/39/41),
                            // hoặc hitCount (skill 36/37/40)
[byte  flags]               // 0x01 = chí mạng / execute (<20% HP cho skill 43/44)
                            // 0x02 = kết thúc đóng băng (bắn shatter vỡ băng cho skill 29)
```

**Mẫu đọc C# trong `Mod/Cmd120ExtHandler.cs` (`HandleMessage` -> `switch (sub)`):**
```csharp
case 10:
{
    if (r.available() < 19) { DrainRemaining(r); break; }
    sbyte schemaVer = r.readByte();
    int casterId = r.readInt();
    short skillTemplateId = r.readShort();
    sbyte targetType = r.readByte();
    int targetId = r.readInt();
    short targetX = r.readShort();
    short targetY = r.readShort();
    short param1 = r.readShort();
    byte flags = (byte)r.readByte();
    DivineVfxManager.gI().Play(casterId, skillTemplateId, targetType, targetId, targetX, targetY, param1, flags);
    break;
}
```

---

## 4. Checklist Nhiệm Vụ FE Unity (`H17–H22`)

### `[P0] H17` — Hỗ trợ `part 2172..2181`, Icon `>= 31900` & Vòng Cổ `31944` / Ấn Hủy Diệt `32044`
- Kiểm tra `SmallImage.cs`: bảo đảm tải động icon `31900..32065` qua `Message -67` **không bị crash/cắt mảng** nếu trước đó giới hạn `smallImg.Length` cố định (bổ sung fallback `Dictionary<int, Small>` hoặc resize động).
- Thêm 4 field nhẹ vào `Char.cs`: `public sbyte divinePath, divineForm; public byte divineFlags; public float divineUiChargeSec, divineDurRemainSec;`.
- Khi `(divineFlags & 0x01) != 0`:
  - `divinePath == 1` (Thiên Sứ): vẽ **`31944`** tách 2 nửa (nửa trên *trước* đầu/thân, nửa dưới *sau* thân — ôm sát cổ áo, tắt ở pose bay/tấn công nằm ngang `cf == 8 || cf == 12`).
  - `divinePath == 2` (Thần Hủy Diệt): vẽ **`32044`** *phía sau* nhân vật, xoay chậm `0.45 rad/s` quanh tâm vai.

### `[P0] H18` — Đọc `NCLASS 3 & 4` (`vsSkill = 2`) & Hotbar/AutoSkill không lỗi
- Kiểm tra `Controller.cs` (`updateSkill`) và `GameScr.cs` (`readSkill`, `sks[]`): không fix cứng size `3` cho `nClasss` và bảo đảm `sks[]` chứa an toàn `skillTemplate.id` tới `44`.
- Cập nhật `AutoSkill.cs` / `SkillType.cs` nhận diện 16 skill mới (tấn công / buff / AoE) để không bỏ sót cooldown hoặc kẹt phím khi bật auto.

### `[P0] H19` — `DivineVfxManager.cs` — Bộ 9 Skill **Thiên Sứ** (Additive `Blend One One`)
| `skillTemplateId` | Tên | Animation bắt buộc |
|:---:|---|---|
| **`27`** | Quyền Trượng Trảm | Dash + 2–3 bóng ma xanh + 4 nhịp `vfx_slash` xoay góc + quyền trượng ánh sáng + hit-stop nhẹ. |
| **`28`** | Thánh Quang Chưởng | Tụ ấn `vfx_seal` tại tay + phóng mũi giáo xoắn kép xanh-vàng + nổ `vfx_supernova`. |
| **`29`** | Ngưng Đọng Thời Gian | **TUYỆT ĐỐI không vẽ hình ngũ giác!** Sau lưng & dưới chân Boss vẽ `vfx_clock` (sàn 3D perspective); ôm trọn Boss bằng **`vfx_timeCage`** (snap-in `0.18s`); khi nhận `flags & 0x02` bắn hiệu ứng vỡ băng (shatter + sóng xanh). |
| **`30`** | Đảo Ngược Thời Gian | 2 vòng `vfx_clock` + `vfx_seal` xoay ngược chiều quanh nhân vật, hạt xanh ngọc bay lên. |
| **`31`** | Bản Năng Tự Vệ | Phủ `vfx_uiAura` lên nhân vật khi `flags & 0x02`; vẽ thanh nhỏ gọn **`Tích Bản Năng: xx.xs (×mult)`** ngay dưới thanh KI (dùng `divineUiChargeSec`). |
| **`32`** | Vòng Hào Quang Phong Ấn | **TUYỆT ĐỐI không vẽ 4 gạch chéo chữ X!** Dưới chân Boss xoay `vfx_seal` 3D + quấn **`vfx_goldChains`** (siết `1.35× → 1.0×` khi tung chiêu) + 1 vòng vàng mảnh nghiêng. |
| **`19`** | Khiên Năng Lượng | **Giữ nguyên 100% Khiên gốc** (icon `3784`). |
| **`34`** | Thập Nhị Vũ Trụ Trận | Bay lên, sau lưng mở `vfx_mandala` xoay + 12 tinh cầu có vành bay đường cong Bezier vào Boss → nổ `vfx_supernova` (cường hóa kích thước theo `param1`). |
| **`35`** | Thiên Phạt Đại Thiên Sứ | Trên trời mở `vfx_verdictHalo` + dưới đất `vfx_seal` + cột ánh sáng 5 lớp + tia sét + `vfx_supernova`. |

### `[P0] H20` — `DivineVfxManager.cs` — Bộ 9 Skill **Thần Hủy Diệt** *(KHÔNG có thanh/cơ chế tích nộ!)*
| `skillTemplateId` | Tên | Animation bắt buộc |
|:---:|---|---|
| **`36`** | Loạn Vũ Ma Trảo | Blink **5 góc** quanh Boss kèm tia sét tím nối bóng ma + `vfx_clawSlash` + cú cuối đập sập nổ `vfx_groundCrack` + `vfx_magmaPillar` + mảnh đá vỡ. |
| **`37`** | Liên Hoàn Đạn Hakai | Phóng **6 cầu `vfx_hakaiSphere` mini** rẽ vòng cung Bezier đuổi mục tiêu kèm vệt lửa liên tục → nổ `vfx_hakaiExplosion`. |
| **`38`** | Bạo Nộ Thần Hủy Diệt | Phủ `vfx_egoAura` + nứt sàn `vfx_groundCrack` nhấp nháy dưới chân + sét tím giáng quanh người khi `flags & 0x10`. |
| **`39`** | Hố Đen Trọng Lực | Mở **`vfx_blackHole`** cạnh/trên Boss, hút tia lửa & mảnh vỡ vào tâm + rung kéo Boss hướng về tâm, kết thúc nổ `vfx_magmaPillar`. |
| **`40`** | Mưa Thiên Thạch Diệt Thế | **TUYỆT ĐỐI không vẽ thanh ngang tím ở mép trên!** Mở **`vfx_spaceRift`** ở **nền trời phía sau nhân vật & Boss** (`easeOutBack`, văng mảnh kính thực tại + sét khe nứt); **10 thiên thạch `vfx_meteor`** chui từ *bên trong* khe nứt phóng to dần `0.22× → 1.38×` kèm dải lửa liên tục (không dùng chuỗi chấm tròn!), chạm đất nổ **`vfx_magmaPillar`** + `vfx_groundCrack` + `vfx_hakaiExplosion`. |
| **`41`** | Búng Tay Xóa Sổ | Blink trước mặt Boss + **impact-frame `0.11s`** (nền sáng + vạch tốc độ xuyên tâm) + **`vfx_magmaPillar` xoay ngang 90°** (không vẽ tam giác phẳng!) + `vfx_hakaiExplosion` + mảnh kính vỡ. |
| **`19`** | Khiên Năng Lượng | **Giữ nguyên 100% Khiên gốc** (icon `3784`). |
| **`43`** | Thiên Hà Hủy Diệt Cầu | Bay lên nén **`vfx_hakaiSphere`** khổng lồ (hút tia lửa từ sàn nứt) → lao xuống → **pha gồng đọ lực `0.35s`** → nổ **`vfx_magmaPillar` + `vfx_hakaiExplosion` + `vfx_groundCrack`**. |
| **`44`** | Hakai Tuyệt Diệt | Mở **`vfx_spaceRift` xoay dọc** sau lưng Boss + 2 ấn `vfx_hakaiSigil` trên/dưới **nhấc bổng Boss lên `~68px`** + chữ **`H A K A I !`** phát sáng vàng–tím + `vfx_hakaiVortex` + `100+` hạt bụi tím bay ngược lên trời. |

### `[P1] H21` — Tối ưu hiệu năng, Particle & Chế độ Đồ họa thấp
- **Object Pooling** cho toàn bộ Sprite VFX & particle (`streak` kéo vệt theo vận tốc, `shard` mảnh kính/đá nảy trên sàn `y`). Giới hạn `<= 180` particle hoạt động đồng thời trên mobile.
- Số sát thương bay tự **tách dòng dọc** (chống chồng chữ khi đánh đa hit như `34 / 36 / 37 / 40`).
- Khi bật **Đồ họa thấp**, giữ texture VFX chính, tự tắt mảnh kính phụ, lightning phụ & impact-frame để giữ **`60 FPS`** khi đông người săn Boss.

### `[P2] H22` — Checklist Nghiệm Thu Song Song (Test Local trước khi BE push)
- [ ] **Admin-only guard:** Xác nhận bản build cho player thường **không có** bất kỳ nút/tab/menu/chữ Divine Ascension nào trong `ModMenuMain` / `CyberModUI`. Mọi HUD/VFX chỉ chạy khi BE gửi `cmd 120 sub 9` / `sub 10`.
- [ ] Thêm phím tắt dev (bắt buộc bọc **chỉ** `#if UNITY_EDITOR` để không bao giờ lộ ra bản build cho player thường) giả lập nhận `cmd 120 sub 9` & `sub 10` cho đủ **18 skill** + cả 6 dạng đầu (`Merus/Whis/Vados`, `Beerus/Toppo/Bản Ngã`).
- [ ] Xác nhận `vfx_timeCage` (29) không còn ngũ giác, `vfx_goldChains` (32) không còn 4 gạch chữ X, `vfx_spaceRift` (40) nằm sau nhân vật/Boss và không còn thanh ngang.
- [ ] Xác nhận không có thanh/chữ **"Tích Nộ"** nào xuất hiện bên nhánh Thần Hủy Diệt.
- [ ] Xác nhận `SmallImage.cs` tải mượt `31900..32065` và Khiên gốc `3784` hiển thị nguyên bản.
- [ ] Đạt `60 FPS`, `0` C# exception trong `Player.log` khi test Auto-Combo cả 2 nhánh.

---

## H23 — Fix Độ Sáng, Độ Nét & Thứ Tự Vẽ VFX Divine Ascension 120B (2027-01-02)

> **Hiện trạng thực tế trong game:** Bộ VFX chạy thật bị **tối/mờ còn ~25% độ sáng** so với bản HTML5 mock (`lighter`) và bị cây cối/cảnh nền che đè vòng ấn, đồng hồ thời gian & vòng xích dưới chân.

### 1. `GameProject/DragonBoy/Assets/Resources/DivineVFX/DivineAdditive.shader` *(lỗi mất 75% độ sáng!)*
- **Nguyên nhân:** `DivineVfxManager.DrawAdd` gọi `UnityEngine.Graphics.DrawTexture(r, tex, addMat)`. Trong Unity, `Graphics.DrawTexture` luôn truyền vertex color mặc định **`v.color = (0.5, 0.5, 0.5, 0.5)`**. Shader hiện tại nhân `o.color = v.color * _Color;` rồi `col.rgb *= i.color.rgb * i.color.a;` $\Longrightarrow$ `0.5 × 0.5 = 0.25` (**mất đúng 75% độ sáng trên toàn bộ 18 skill**).
- **Cách sửa:**
  - Thêm property `_Intensity ("Intensity", Range(0.5, 4.0)) = 1.75` và khai báo `fixed _Intensity;`.
  - Trong `vert`: đổi `o.color = v.color * _Color;` thành **`o.color = _Color;`** (bỏ `v.color` để lấy lại đủ `4×` độ sáng gốc).
  - Trong `frag`:
    ```hlsl
    fixed4 col = tex2D(_MainTex, i.texcoord);
    // Giữ nền đen tuyệt đối = 0 (không gây viền vuông), đẩy sáng lõi rực như HTML5 lighter
    fixed luma = max(col.r, max(col.g, col.b));
    fixed3 boosted = pow(max(col.rgb, 0.0001), 0.88) * step(0.02, luma);
    col.rgb = boosted * i.color.rgb * i.color.a * _Intensity;
    col.a = 1.0;
    return col;
    ```

### 2. `GameProject/DragonBoy/Assets/Scripts/Assembly-CSharp/GameScr.cs` *(lỗi thứ tự vẽ)*
- Chuyển dòng `Mod.DivineVfxManager.gI().PaintBehindEntities(g);` xuống **sau `paintBgItem(g, 3);`** (ngay trước khi vẽ `vMob` / `vCharInMap`).
- Mục đích: ngăn cây cối, bụi cỏ và cảnh nền layer 3 vẽ đè lên vòng ấn, đồng hồ thời gian, hố đen, khe nứt và hào quang dưới chân.

### 3. `GameProject/DragonBoy/Assets/Resources/DivineVFX/vfx_*.png.meta` & `DivineVfxManager.cs` *(độ nét & lõi sáng)*
- Trong file `.meta` của đủ **20 texture `vfx_*.png`**:
  - `mipmapEnabled: 0`
  - `textureCompression: 0` *(Uncompressed / RGBA32 — tránh nén DXT gây mờ nét mảnh)*
  - `filterMode: 1` *(Bilinear)*
- Trong `DivineVfxManager.cs`: với các skill lớn (**`28, 29, 32, 34, 35, 39, 40, 41, 43, 44`**), ở `DrawAdd` vẽ thêm **1 pass lõi sáng nhẹ** (`scale = 0.78f`, `alpha = 0.55f`) để ánh sáng rực, rõ khối và sắc nét tương đương 100% bản HTML5 mock.
- **Lưu ý phiên bản dữ liệu BE hiện tại:** `DataGame.vsData = 16` · `DataGame.vsSkill = 4` · `DataGame.vsItem = 31`.
- Sau khi sửa: push lên `client-unity` và build lại bản mới để kéo đè `.exe` kiểm tra.
