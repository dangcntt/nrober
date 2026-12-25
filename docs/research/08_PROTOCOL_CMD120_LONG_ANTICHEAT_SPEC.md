# Đặc Tả Giao Thức Client, Mở Rộng `cmd 120`, Di Trú `long` Stats & Kiến Trúc Anti-Cheat

> **Tài liệu:** `08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md` · **Cập nhật:** 25/12/2026
> **Phạm vi đối chiếu:** Java BE `main` (`DataGame.java:31-35`: **`vsData=13, vsMap=5, vsSkill=1, vsItem=17, vsRes=1`**) · Unity `origin/client-unity @ e4b0f75c3` · J2ME `origin/client-j2me @ 6a6a2bf6b`.
> **Ràng buộc đã khóa (`#124`):** `item_template` **`1930–1960` đã chiếm dụng** (BT4 `1930–1932`, ĐTS `1940–1959`, Đá `+10` `1960`); **`1961–1963`** dành riêng cho 3 ô FE Ma Giới. Đường dẫn chuẩn: `src/services_func/Trade.java:456`, `src/database/HistoryTransactionDAO.java:88-89,95`, `src/services/PlayerService.java:254`.

---

## 1. Ma Trận Ranh Giới Tương Thích: Zero-Rebuild vs TextData vs FE-Enhanced

| Cấp độ | Hạng mục tính năng | Cơ chế đồng bộ / Gói tin | Unity `e4b0f75c3` | J2ME `6a6a2bf6b` | Trần kỹ thuật & Lưu ý bắt buộc |
|---|---|---|---|---|---|
| **Zero-Rebuild** (`0` build Client) | Item/Option/Cải trang mới (`1896–1898`, `1901–1929`, `1930–1960`, `1964–1999`), Icon PNG (`x1..x4`), `part` (`2166–2171`, `2172+`), `DataEffect_*` (`x1+x4`) | Tăng `vsItem`/`vsData` → `CMD -28 sub 8`, `CMD -87` (`NR_part`), `CMD -67` (icon), `CMD -66` (effect) | ✅ Tự tải động | ✅ Tự tải động | Luôn xuất đủ PNG `x1` + `x4` cho mọi icon/effect mới (tránh hố đen thiếu `x1`). `1930–1960` **đã dùng**, không ghi đè làm cải trang. |
| **Zero-Rebuild** (`0` build Client) | Bản đồ mới tái dùng `tile_id`/`bg_id` sẵn có (`167, 169–173` Tháp Vô Tận; `186–188` Bang Chiến; `193, 195–197, 200`) | Tăng `vsMap` → `CMD -28 sub 6` & `sub 10` | ✅ Tự tải động (`Resources/mymap/` rỗng) | ✅ Tự tải động | **Trần `writeByte = 255`** tại `DataGame.java:220-234` cho `MAP_TEMPLATES` & `NPC_TEMPLATES`. Đồng bộ `tile_map_data/{193,195,196}` sang `New/`. |
| **Zero-Rebuild** (`0` build Client) | Quái mới (`119+`, tái dùng trước 13 con có sẵn `x1`), Boss mới (`-970..-987`), Đá `+10` (`1960` — Option `72==10` sáng viền sẵn), Option `255` Afterimage (`0/1/2/3`), Danh hiệu (`msg 24 sub 2`), Radar (`cmd 127`) | `CMD -28 sub 6`, `CMD 24 sub 2`, `CMD 127` | ✅ Đã nâng `readUnsignedByte()` (`f21f3f3a6`) | ✅ Đã nâng `readUnsignedByte()` (`6a6a2bf6b`) | **Trần cứng `255` quái** (`DataGame.java:234` dùng `writeByte`). Vượt `255` **bắt buộc** nâng đồng bộ `writeShort`/`readUnsignedShort`. |
| **Zero-Rebuild** (`0` build Client) | Oxy thật tại Map `197` + Bình Oxy `1898`, Chợ Đen, Chuyển Sinh, Đệ Tử 2.0 (`BT4=11`), Battle Pass / Điểm Danh qua NPC + Web, `FEATURE_*` flags | Logic server-side, `sendThongBao`, menu NPC, Web Portal | ✅ | ✅ | Thanh Oxy local Unity (`P2ExpansionHooks`) chưa khớp buff `1898` thời gian thực cho tới khi bật `cmd 120 sub 4`. |
| **TextData-Only Rebuild** (`0` sửa C#/Java logic) | Lộ trình Xmap tự động cho Map `195 ↔ 196` (và `167, 169–173`, `186–188` nếu cần) | `Resources/TextData/{LinkMapsXmap,AutoLinkMapsWaypoint,GroupMapsXmap}.bytes` | ⚠ Cần đóng gói lại `.bytes` | N/A (hoặc cập nhật bảng map mod nếu có) | Chỉ số menu `Địa Ngục (195)` dịch chuyển khi admin tắt `FEATURE_NEW_MAPS_193_200` nhưng giữ `FEATURE_MAPS_195_196` (`GokuSSJ: 2→1`, `Whis: 7→6`). |
| **FE-Enhanced** (sửa code & build Client) | HUD Oxy đồng bộ live (`cmd 120 sub 4`), Toast/Badge BP & Quest (`sub 5`), HUD Tháp Vô Tận (`sub 6`), Anti-Cheat Heartbeat (`sub 7`), `long` HP/MP/Dame wire (`>2.14B`), 3 ô Ma Giới (`1961–1963`), UI 4 minigame Ma Giới, art PNG riêng BT4/ĐTS, `>255` mob/map | `cmd 120 sub 4–7`, `capBits`, `writeLong` có cổng | 🔨 Build Unity mới | 🔨 Build J2ME mới | Cách ly 100% client cũ qua `capBits` trên `sub 1` C→S (mục 2.3). |

### Đối chiếu nhanh `DataGame.java:215-245` (`CMD -28 sub 6` byte limit)
```java
msg.writer().writeByte(Manager.MAP_TEMPLATES.length);  // DataGame.java:220 (safe <= 255)
msg.writer().writeByte(Manager.NPC_TEMPLATES.size());    // DataGame.java:224 (safe <= 255)
msg.writer().writeByte(Manager.MOB_TEMPLATES.size());    // DataGame.java:234 (safe <= 255)
```

---

## 2. Đặc Tả Mở Rộng `cmd 120` (Byte-for-Byte Wire Format)

### 2.1. Khung gói tin (`MessageSendCollect.java:29-46, 78-85`)
- `cmd = 120` **KHÔNG** nằm trong danh sách 3-byte extended (`-32, -66, -74, 11, -67, -87, 66`).
- Định dạng khung chuẩn: `[1B cmd^key][2B big-endian size^key][size B payload^key]`.
- Trần kích thước gói: `AntiDdosGuard.gI().getMaxPacketBytes()` = **`16,384 B`**.
- Toàn bộ chuỗi dùng `DataOutputStream.writeUTF` (2B unsigned length + modified UTF-8), số nguyên big-endian.

### 2.2. Các `sub` hiện hữu (BẤT BIẾN — `Controller.java:695-715`, `ServerManager.java:303-379`)

| `sub` | Hướng | Wire Format chính xác | Ghi chú vá lỗi bắt buộc |
|:---:|:---:|---|---|
| **`1`** | C→S | `[byte sub=1]` *(mở rộng tùy chọn: `[int capBits]`)* | Client cũ gửi đúng 1 byte → server đọc `capBits = 0`. Cooldown **`2s/session`**. |
| **`1`** | S→C | `[byte sub=1][UTF linkWeb][bool isAdmin]` | Không thay đổi thứ tự/kiểu byte để giữ tương thích ngược tuyệt đối. |
| **`2`** | C→S | `[byte sub=2][UTF newUrl]` | Chỉ Admin (`player.isAdmin()`). Cooldown **`3s/session`**, validate URL ≤ `200` ký tự. |
| **`3`** | C→S | `[byte sub=3]` | **Lỗ hổng hiện tại:** quét lại 4 `BossManager` mỗi lần gọi! Thêm cooldown **`3s/session`** + cache snapshot **`2s`**. |
| **`3`** | S→C | `[byte sub=3][short count<=100] × { [UTF bossName][UTF mapName][short mapId][byte zoneId (-1 nếu !isAdmin)] }` | Bất biến. |

### 2.3. Thương lượng năng lực (`capBits`) & Bảo đảm tương thích ngược

1. **Cách ly khung gói:** `MessageSendCollect.readMessage` (`L29-46`) luôn đọc chính xác `size` byte vào `byte[] data` riêng (`new ByteArrayInputStream(data)`). Gói tin không nhận dạng không bao giờ làm lệch byte stream của gói tiếp theo.
2. **Opt-in không gửi rác (`capBits`):** Khi gửi `cmd 120 sub 1` C→S, client mới nối thêm `int capBits` (4 byte). Client cũ (`e4b0f75c3`, `6a6a2bf6b`) không gửi 4 byte này → server mặc định `session.cmd120CapBits = 0` và **KHÔNG BAO GIỜ đẩy `sub 4/5/6/7`** cho client cũ:
   - `bit 0 (0x01)` → Hỗ trợ `sub 4` (Live Oxy HUD Map `197`)
   - `bit 1 (0x02)` → Hỗ trợ `sub 5` (Battle Pass / Daily Quest Toast & Badge)
   - `bit 2 (0x04)` → Hỗ trợ `sub 6` (Endless Tower HUD)
   - `bit 3 (0x08)` → Hỗ trợ `sub 7` (Anti-Cheat Heartbeat & Integrity Token)
   - `bit 4 (0x10)` → Hỗ trợ Option B **`long` HP/MP/Dame wire** (mục 3.3)
3. **Đánh phiên bản Schema:** Mọi `sub` mới (`4–7`) đều bắt đầu bằng `[byte sub][byte schemaVer=1]`. Reader mới phải bỏ qua phần dư nếu `schemaVer > 1` và bọc `try/catch` riêng từng `sub`.

### 2.4. Wire Format chi tiết `sub 4`, `sub 5`, `sub 6`, `sub 7`

#### `sub 4` — Đồng bộ Thanh Oxy Map `197` (S→C)
- **Kích hoạt:** Khi vào/rời Map `197`, ngay sau `useBinhOxyMaGioi` (`UseItem.java:1918-1927`), và mỗi tick `3s` trong `Player.updateMap197Oxy()` (`Player.java:167-203`) khi giá trị thay đổi.
- **Bytes:**
  - `byte sub = 4`
  - `byte schemaVer = 1`
  - `bool active` *(true khi ở Map `197` & `FEATURE_MAP_197_OXY == true`)*
  - `byte oxyPct` *(`0..100`)*
  - `int buffTtlSec` *(giây còn lại của `oxyBuffUntil`, `0` nếu hết hạn)*
  - `byte flags` *(`bit0 = onSafePlatform (y <= 384)`, `bit1 = suffocating (oxy <= 0)`, `bit2 = buff1898Active`)*

#### `sub 5` — Battle Pass / Daily Quest Toast & Badge Counter (S→C)
- **Kích hoạt:** Sau đăng nhập (`Controller.sendInfo`), khi tăng tiến độ/claim mốc BP hoặc Quest, khi đổi trạng thái `FEATURE_BATTLE_PASS`.
- **Bytes:**
  - `byte sub = 5`
  - `byte schemaVer = 1`
  - `byte eventType` *(`0 = snapshot`, `1 = toast`, `2 = badgeUpdate`)*
  - `short claimableTotal`
  - `short bpUnclaimed`
  - `short dailyUnclaimed`
  - `short bpLevel` *(`0..30`)*
  - `int bpXp`
  - `int bpXpNext`
  - `bool vipActive`
  - `UTF toastTitle` *(`""` nếu `eventType != 1`)*
  - `UTF toastBody` *(`""` nếu `eventType != 1`)*
  - `short iconId` *(`-1` nếu `eventType != 1`)*

#### `sub 6` — Endless Tower Floor / Modifier / Timer HUD (S→C)
- **Kích hoạt:** Bắt đầu/qua tầng (`1..100`), mỗi `1s` (hoặc delta `5s` + client đếm ngược local), khi đổi pha/HP boss (tầng `10, 20, ..., 100`), và khi rời tháp (`active = false`).
- **Bytes:**
  - `byte sub = 6`
  - `byte schemaVer = 1`
  - `bool active`
  - `short floor` *(`1..100`)*
  - `short timerRemainSec` *(tầng thường `180`, tầng Boss **`240`** theo `#125`)*
  - `short bossHpPct` *(`0..100`, `-1` nếu tầng thường)*
  - `byte modifierCount` *(`0..5`)*
  - Lặp `modifierCount` lần: `[byte modId][short modParam]`
  - `byte flags` *(`bit0 = party`, `bit1 = paused`, `bit2 = bossFloor`, `bit3 = cleared`)*

#### `sub 7` — Anti-Cheat Heartbeat / Client Integrity Token (S→C challenge · C→S response)
- **Kích hoạt:** Server phát challenge mỗi **`30s ± 5s` jitter** sau khi vào game; client phản hồi trong **`10s`**. Quá `3` lần miss/sai HMAC → ghi `security_audit_logs` (`category='HEARTBEAT'`) & cộng `heartbeat_misses`/`risk_score` (chỉ soft-kick khi cờ enforce bật).
- **S→C (Challenge):**
  - `byte sub = 7`, `byte schemaVer = 1`
  - `int seq`
  - `long serverTsMs`
  - `int nonce` *(CSPRNG)*
  - `byte reqFlags` *(`bit0 = requireDigest`, `bit1 = speedProbe`)*
- **C→S (Response):**
  - `byte sub = 7`, `byte schemaVer = 1`
  - `int seq`
  - `long clientTsMs`
  - `int clientVersion`
  - `byte platform` *(`0 = win64`, `1 = android`, `2 = ios`, `3 = j2me`)*
  - `UTF clientHashShort` *(≤ `64` ký tự)*
  - `int activeModFlags`
  - `byte[16] hmacTag` *(`HMAC-SHA256(perSessionSecret, seq || nonce || userId || clientHashShort)` cắt 16 byte đầu)*

### 2.5. Mã giả triển khai Server (Java) & Client (Unity C# / J2ME)

**Java Server (`Controller.java:695` + `Cmd120Service.java`):**
```java
// Controller.java — case 120
case 120: {
    if (!EventManager.FEATURE_CMD120_EXT && _msg.reader().available() < 1) break;
    if (_msg.reader().available() < 1) break;
    byte sub = _msg.reader().readByte();
    if (!CommandRateLimiter.gI().allow(_session.getID(), 120, sub)) break;
    switch (sub) {
        case 1 -> {
            int caps = (_msg.reader().available() >= 4) ? _msg.reader().readInt() : 0;
            _session.cmd120CapBits = caps;
            ServerManager.sendDynamicConfig(_session);
        }
        case 2 -> handleUpdateLinkWeb(_session, player, _msg);
        case 3 -> ServerManager.sendActiveBossesCached(_session); // TTL 2s
        case 7 -> IntegrityGuard.gI().onHeartbeatResponse(_session, player, _msg);
        default -> { /* ignore unknown sub safely */ }
    }
    break;
}

// S->C sub 4 helper
public static void sendOxyHud(Player pl, boolean active, int oxyPct, int buffTtlSec, byte flags) {
    if (pl == null || pl.getSession() == null || (pl.getSession().cmd120CapBits & 0x01) == 0) return;
    Message msg = null;
    try {
        msg = new Message(120);
        msg.writer().writeByte(4);
        msg.writer().writeByte(1); // schemaVer
        msg.writer().writeBoolean(active);
        msg.writer().writeByte(Math.max(0, Math.min(100, oxyPct)));
        msg.writer().writeInt(Math.max(0, buffTtlSec));
        msg.writer().writeByte(flags);
        pl.sendMessage(msg);
    } catch (Exception ignored) {
    } finally {
        if (msg != null) msg.cleanup();
    }
}
```

**Unity C# (`DynamicLinkManager.cs` / `Controller.cs` `case 120`):**
```csharp
// Send capBits when requesting config (sub 1)
public static void RequestConfigWithCaps() {
    var m = new Message(120);
    m.writer().writeByte(1);
    m.writer().writeInt(0x01 | 0x02 | 0x04 | 0x08); // sub 4,5,6,7 (add 0x10 when long stats ready)
    Session_ME.gI().sendMessage(m);
    m.cleanup();
}

// Receive handler (isolated per sub)
public static void HandleMessage(Message msg) {
    byte sub = msg.reader().readByte();
    try {
        switch (sub) {
            case 1: ReadConfig(msg); break;
            case 3: ReadActiveBosses(msg); break;
            case 4: {
                byte ver = msg.reader().readByte(); if (ver < 1) return;
                bool active = msg.reader().readBoolean();
                int oxy = msg.reader().readUnsignedByte();
                int ttl = msg.reader().readInt();
                byte flags = msg.reader().readByte();
                P2ExpansionHooks.SyncOxyFromServer(active, oxy, ttl, flags);
                break;
            }
            case 5: ReadBattlePassBadgeOrToast(msg); break;
            case 6: ReadEndlessTowerHud(msg); break;
            case 7: ReadAndReplyHeartbeat(msg); break;
            default: break; // ignore future subs cleanly
        }
    } catch (System.Exception) { /* never break socket loop */ }
}
```

**J2ME Java (`Controller.java` `case 120`):**
```java
// C->S opt-in (chỉ bật bit J2ME thực sự hỗ trợ)
// m.writer().writeByte(1); m.writer().writeInt(0x01 | 0x08); // Oxy + Heartbeat
byte sub = msg.reader().readByte();
try {
    if (sub == 4) {
        byte ver = msg.reader().readByte();
        if (ver < 1) return;
        boolean active = msg.reader().readBoolean();
        int oxy = msg.reader().readUnsignedByte();
        int ttl = msg.reader().readInt();
        byte flags = msg.reader().readByte();
        GameScr.syncOxyHud(active, oxy, ttl, flags);
    } else if (sub == 5) {
        // lightweight unread badge counter only (skip toast animation if RAM tight)
    } else if (sub == 6) {
        // simple text HUD: "T" + floor + " " + timerRemainSec + "s"
    } else if (sub == 7) {
        // compute truncated HMAC-SHA256 & reply
    }
} catch (Exception ignored) { }
```

---

## 3. Kế Hoạch Di Trú `long` HP / MP / Dame (`96` Stat Writer Đã Quét)

### 3.1. Hiện trạng giới hạn `int` trên Backend
- `src/player/NPoint.java:70-72`: `int hp, hpMax, hpg, mp, mpMax, mpg, dame, dameg` — bị kẹp trần `2_147_483_647` tại `:936-940`, `:1059-1063`, `:1269-1273`, `:1376`, `:1397`, `:1405`, `:1507-1514`. (`power`/`tiemNang` **đã là `long`** tại `:67-68`.)
- `src/mob/MobPoint.java:9-11`: `int hp, maxHp, dame`.
- **Tiền lệ dual-mode sẵn có trong repo:** `src/services/PlayerService.java:130-134` ghi vàng bằng `writeLong` khi `session.version >= 214`, ngược lại ghi `writeInt`.

### 3.2. Kiểm kê đầy đủ `96` stat writer (`84 Int · 4 Short · 3 Byte · 5 Long`)

> Nguồn quét trực tiếp `src/`: `stat_writers_audit.txt`. Tổng cộng **84** dòng `writeInt` cần đi qua helper `writeStat(...)` nếu di trú sang `long`.

| Lệnh / Sub | Số `writeInt` | File:Line chính xác | Trường dữ liệu | Reader Client bị ảnh hưởng |
|---|---:|---|---|---|
| **`CMD -42`** *(me point)* | `9` | `services/Service.java:776-782, 787-788` *(đã `Byte`: `789,793`; `Short`: `792`; `Long`: `790`)* | `hpg, mpg, dameg, hpMax, mpMax, hp, mp, dame, def` | `Char.cHPGoc/cMPGoc/cDamGoc/cHPFull/cMPFull/cHP/cMP/cDamFull` |
| **`CMD -107`** *(pet info)* | `5` | `services/Service.java:1598-1602` *(đã `Long`: `1605-1606`; `Byte/Short`: `1610-1611`)* | `pet.hp, pet.hpMax, pet.mp, pet.mpMax, pet.dame` | `Char.myPetz()` (`Controller.cs`) |
| **`CMD -30 sub 4`** *(money/hp/mp)* | `2` | `services/PlayerService.java:139-140` *(gold đã `Long` ở `:131`)* | `hp, mp` | `Controller.cs` `sub 4` |
| **`CMD -30 sub 5 / 6`** *(hp / mp)* | `2` | `services/PlayerService.java:83, 95` | `hp`, `mp` | `Controller.cs` `sub 5/6` |
| **`CMD -30 sub 7`** *(player load)* | `4` | `services/Service.java:2561-2562, 2876-2877` *(lưu ý `:2870-2880` lệch header thiếu `currLevel/bool` so với `:2554`!)* | `hp, hpMax` | `Controller.cs` `sub 7` |
| **`CMD -30 sub 9 / 14`** *(HP sync)* | `8` | `services/Service.java:595,597,611,613,627,629,643,644` | `hp, hpMax` | `Controller.cs` `sub 9/14` |
| **`CMD -30 sub 15`** *(revive)* | `2` | `services/Service.java:1120-1121` | `hp, mp` | `Controller.cs` `sub 15` |
| **`CMD -5`** *(char enter map)* | `4` | `map/Zone.java:555-556` · `services/Service.java:2780-2781` | `pl/bot.hp, hpMax` | `Controller.cs` `case -5` |
| **`CMD -24`** *(map mob info)* | `2` | `map/Zone.java:668, 670` | `mob.hp, mob.hpFull` | `Mob.hp/maxHp` |
| **`CMD -13`** *(mob spawn)* | `5` | `mob/Mob.java:488,1181,1198` · `services/Service.java:2907-2908` | `mob.hp, mob.hpFull` | `Controller.cs` `case -13` |
| **`CMD -9 / -10 / -11 / -12`** *(mob combat)* | `14` | `mob/Mob.java:441,456,507-508,527-528,547,1161-1162,1309-1310` · `mob_bigboss/Hirudegarn.java:41,124,149` | `mob.hp, dame/dameHit/damePST, player.hp` | `Controller.cs` `case -9..-12` |
| **`CMD -60`** *(PvP attack)* | `2` | `services/SkillService.java:942` · `Bot/BotAttackplayer.java:167` | `dameHit, realDame` | `Controller.cs` `case -60` |
| **`CMD 51 / 56`** *(AoE / PST)* | `5` | `services/Service.java:2441` · `services/SkillService.java:868-869` · `Bot/BotAttackplayer.java:235-236` | `damage, pl.hp, damePST` | `Controller.cs` `case 51/56` |
| **`CMD -95`** *(MobMe)* | `10` | `map/service/ChangeMapService.java:631,640,755` · `mob/MobMe.java:49-50,64-65,83,135-136` | `mobMe.hp, dameHit, mob.hp, pl.hp` | `Controller.cs` `case -95` |
| **`CMD 101 / 102`** *(BigBoss)* | `9` | `mob_bigboss/Hirudegarn.java:191,204` · `services/Service.java:2288` · `GaChinCua:74, GauTuongCuop:79, NguaChinLmao:74, Piano:82, VoiChinNga:74, VuaBachTuoc:47` | `dame` | `Controller.cs` `case 101/102` |
| **`CMD -28 sub 6`** *(mob template)* | `1` | `data/DataGame.java:237` *(chú ý `Skill.damage` ở `:284,300` là `short` hệ số `%`)* | `temp.hp` | `MobTemplate.hp` |
| **`CMD -3`** *(TNSM gain — ngoài regex stat)* | *(1)* | `services/PlayerService.java:53` | `(int) param` — **bị cắt số nếu > `2.14B`!** | `Controller.cs` `case -3` |

*(5 hit `Long` đã an toàn sẵn: `Service.java:790, 835, 1605, 1606, 1725`. Ghi chú số lượng chính xác `CMD 101/102`: 2 ở `Hirudegarn`, 1 ở `Service:2288`, 6 ở các file `mob_bigboss` khác = `9`, cộng tổng chính xác `84` `writeInt` + `4` `writeShort` + `3` `writeByte` + `5` `writeLong` = `96` hit.)*

### 3.3. So sánh chiến lược & Lộ trình di trú

- **Option A — `int`-Capped Scaling (KHUYẾN NGHỊ cho Sprints 6–8):**
  - Giữ toàn bộ HP/MP/Dame **`<= 2,100,000,000` (`int`-safe)** (Tháp Vô Tận tầng 100 = `2.05B`, 4 Siêu Boss = `1.8B–2.1B`).
  - Tăng độ khó bằng giáp (`def%`), khiên chặn đòn (`shield_hits`), `MAX_RAW_DAMAGE`, đa pha (Gomah 3 dạng) và hiệu ứng tầng.
  - **Ưu điểm:** `0` phá giao thức, `0` build lại Unity/J2ME, `0` rủi ro lệch byte.
- **Option B — Phased Dual-Mode `long` Migration (CHỈ khi game thực sự cần vượt `2.14B`):**
  1. *Pha 1 (BE nội bộ):* Nâng `NPoint` (`hp/hpMax/hpg/mp/mpMax/mpg/dame/dameg`) & `MobPoint` (`hp/maxHp/dame`) lên `long`; viết helper `writeStat(Message msg, long val, boolean useLong)` kẹp `Math.min(val, Integer.MAX_VALUE)` cho session cũ. Vá luôn `PlayerService.java:53` TNSM truncation & `DestronGas.java:84` (`15_000_000L * level`).
  2. *Pha 2 (Đàm phán session):* Bật `useLong = ((session.cmd120CapBits & 0x10) != 0) || session.version >= 230` (giống tiền lệ vàng `version >= 214` tại `PlayerService.java:130-134`). **Cấm trộn lẫn `int` và `long` trong cùng 1 session.**
  3. *Pha 3 (Cắt FE đồng bộ):* Unity (`Char.cs`, `Mob.cs`, `Controller.cs`) & J2ME (`Char.java`, `Mob.java`, `Controller.java`) đổi field sang `long`, thay `readInt3Byte`/`readInt` ở các lệnh bảng 3.2 thành `readLong` khi `capBits & 0x10` bật.

### 3.4. Checklist chống tràn `HP / MP / Dame` ngay lập tức
- [ ] `src/map/phoban/DestronGas.java:84`: đổi `15000000 * level` → `15_000_000L * level`. *(Lưu ý: `RedRibbonHQ.java:346-349` **đã clamp `2_000_000_000L`** an toàn.)*
- [ ] `src/services/PlayerService.java:53`: chặn `Math.min(param, Integer.MAX_VALUE)` hoặc đổi sang `writeLong` khi nâng `CMD -3`.
- [ ] `src/player/NPoint.java:961`: sửa `setMpMax()` dùng biến cục bộ `mpMax` thay vì `this.mpMax` cũ.
- [ ] `src/player/NPoint.java:1227-1230`: xóa 1 lần cộng trùng `tlSexyDame`.
- [ ] `src/services/Service.java:2870-2880`: kiểm chứng/đồng bộ header `CMD -30 sub 7` với `:2545-2562`.

---

## 4. Kiến Trúc Anti-Cheat, Rate-Limit, Anti-Auto & Dupe-Guard

### 4.1. Đánh giá hiện trạng & Các lỗ hổng đã xác minh
- **Đã có sẵn:** `src/network/AntiDdosGuard.java` (`maxPerIp=3`, `maxGlobalConnections=1500`, connect `12/10s`, global packet `120 msg/s/IP`, `maxPacketBytes=16384`, 3-strike temp ban, `ddos_config.properties` hot-reload), gắn tại `Network.java:140,156`, `Collector.java:36`, `MessageSendCollect.java:29,31`, `Session.java:48,127,168`. `Trade.java:405-445` & `ConsignShopService.java:116,277,396` đã có `synchronized`.
- **Lỗ hổng còn hở (bắt buộc vá ở Phase 0 / S6):**
  1. **`src/services/PlayerService.java:254` (`CRITICAL`):** `banPlayer()` chạy `update account set ban = 0` → **mở khóa thay vì khóa!** (`beardev.java:86` đọc `rs.getBoolean("ban")`). Sửa thành `ban = 1`.
  2. **`src/services_func/Trade.java:456` (`HIGH`):** kiểm tra `!player2.isBot` thay vì `!player1.isBot` khi cộng `itemsTrade2` vào `itemsBag1`.
  3. **`src/database/HistoryTransactionDAO.java:88-89, 95` (`LOW`):** nối chuỗi ngày vào SQL `DELETE` và gọi `ps.close()` trong `finally` không kiểm tra null.
  4. **Mã hóa đường truyền yếu (`Session.java:22`, `MySession.java:32`):** `Session.KEYS = "NRO".getBytes()` (XOR tĩnh 3 byte; `MySession.KEYS={0}` là field chết/bị che). Cần bật `Network.randomKey=true` + ký `HMAC-SHA256` ở `cmd 120 sub 7`.
  5. **`QueueHandler.java` bỏ không:** `Collector.java:43` gọi thẳng `Controller.onMessage()` trên thread đọc socket — chưa có throttle theo từng lệnh.
  6. **Thiếu kiểm tra di chuyển (`Controller.java:382-385`, `PlayerService.java:149-203`):** mới chỉ chặn khoảng cách `>500px` ở BlackBallWar.
  7. **Thiếu cooldown `cmd 120 sub 3`** (`Controller.java:711`).

### 4.2. Bộ giới hạn tần suất theo lệnh (`CommandRateLimiter` — gắn đầu `Controller.onMessage`)
Theo dõi **per `session.id`** (tránh khóa nhầm quán nét/NAT cùng IP; `AntiDdosGuard` vẫn gác tầng IP pre-auth).

| Nhóm lệnh | `cmd` | Tốc độ (token/s) | Burst | Xử lý khi vượt |
|---|---|---:|---:|---|
| Di chuyển | `-7` | `20` | `30` | Bỏ gói lặng lẽ (không kick vì lag) |
| Đánh / Skill | `54, -60, -45` | `12` | `20` | Bỏ gói + cộng `packet_strikes` nhẹ nếu kéo dài |
| Nhặt đồ | `-20` | `10` | `15` | Bỏ gói |
| Kinh tế nhạy cảm | `-86` (trade), `-100` (consign), `-81` (combine), `6/7` (shop), `-43` (use/drop) | `4` | `6` | Chặn + ghi `RATE_LIMIT` (`WARN`) |
| Chat thường / Thế giới | `44` / `-71` | `2` / `0.2` (1/5s) | `4` / `1` | Chặn + nhắc chờ |
| Hệ thống `cmd 120` | `120` (`sub 1/2/3`) | `0.5` (1/2s) | `2` | Trả cache (`sub 3` TTL 2s) hoặc bỏ |

### 4.3. Bộ kiểm tra Speedhack / Teleport (`PlayerService.playerMove`, `L149-203`)
```java
// Gọi đầu PlayerService.playerMove(player, toX, toY)
if (player.isPl() && !player.isAdmin() && !player.teleport
        && System.currentTimeMillis() > player.moveGraceUntilMs) {
    double dtSec = Math.max(0.05, Math.min(1.5, (now - player.location.lastTimeplayerMove) / 1000.0));
    double basePxPerSec = calcMaxSpeedPx(player.nPoint.speed, player.getMount(), player.isFly);
    double maxAllowedPx = basePxPerSec * dtSec * 1.45 + 96.0; // dung sai lag/knockback
    double dist = Math.hypot(toX - player.location.x, toY - player.location.y);
    if (toX < 0 || toY < 0 || toX > player.zone.map.mapWidth || toY > player.zone.map.mapHeight
            || dist > maxAllowedPx) {
        Service.gI().resetPoint(player, player.location.x, player.location.y); // snapback mềm
        SecurityAuditDAO.recordSpeedStrike(player, dist, maxAllowedPx);
        return;
    }
}
```
- Miễn trừ `moveGraceUntilMs = now + 2000L` sau mỗi lần `ChangeMapService`, `setPos*`, `resetPoint`, dịch chuyển tức thời hoặc đẩy lùi từ Boss.
- Ngưỡng log: `3` strike / `10s` → ghi `SPEEDHACK` (`WARN`); `10` strike / `60s` → nâng `risk_score` & cảnh báo Web Admin.

### 4.4. Heuristic chống Auto-Farm / Macro (tái dùng `Player.captcha` / `doesNotAttack` ở `Player.java:162-164`)
- Thu thập tín hiệu cửa sổ trượt `10` phút:
  1. Độ biến thiên chu kỳ đánh/nhặt `CV < 0.08` (nhịp máy đều tăm tắp).
  2. Farm liên tục `> 3h` với `0` tương tác chat / đổi map / mở menu.
  3. `> 95%` lượt nhặt đồ `< 120ms` ngay sau khi rơi.
  4. Cụm nhiều tài khoản cùng `ip_hash` đồng bộ đánh/trade cùng thời điểm.
- Thang phản ứng mềm:
  - `risk_score 0–49`: Chỉ ghi log quan sát.
  - `risk_score 50–79`: Kích hoạt **Captcha mềm** (`doesNotAttack = true` tới khi nhập đúng).
  - `risk_score >= 80`: Gửi cảnh báo Discord/Telegram Ops + tạm giới hạn rơi đồ hiếm chờ Admin duyệt *(tuyệt đối không auto perm-ban chỉ bằng heuristic)*.

### 4.5. Khóa chống Dupe giao dịch / Ký gửi / Nhận quà
1. Giữ `synchronized` ở `Trade.java:405-445` (vá `:456` `!player1.isBot`) & `ConsignShopService.java:116,277,396` (vá lỗ hổng đổi đơn vị `gold → 457`, trừ phí trước validate, `page` overflow).
2. Gắn `txNonce` duy nhất (`UUID`/monotonic `long`) cho mỗi lượt giao dịch/nhận quà; chặn mọi thao tác đổi đồ (`-43, -81, -100, 6/7`) khi `TransactionService.check(player) || player.beforeDispose || Maintenance.isRunning`.
3. Mọi phần thưởng Web/Battle Pass/Check-in/Vòng quay **đi qua `player_reward_inbox`** (atomic claim trong transaction, cấm dùng `WebAdminApiHandler.player_buff_item` `L1399-1424`).
4. Biến động số dư VND/tiền tệ dùng SQL nguyên tử: `UPDATE account SET vnd = vnd - ? WHERE id = ? AND vnd >= ?` (khẳng định `affectedRows == 1`) + kiểm tra đủ ô túi trống trước khi trao đồ.

### 4.6. Schema Audit Log (Khớp 100% `sql_drafts/draft_sprint6_tower_battlepass.sql:139-170`)

```sql
CREATE TABLE IF NOT EXISTS `security_audit_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `account_id` INT NULL,
  `player_id` INT NULL,
  `ip_hash` CHAR(64) NOT NULL DEFAULT '',
  `category` VARCHAR(32) NOT NULL COMMENT 'RATE_LIMIT,SPEEDHACK,TRADE,CONSIGN,HEARTBEAT,DOUBLE_CLAIM,REFERRAL',
  `severity` ENUM('INFO','WARN','HIGH','CRITICAL') NOT NULL DEFAULT 'INFO',
  `cmd_id` SMALLINT NULL,
  `detail_json` TEXT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sec_severity_time` (`severity`, `created_at`),
  KEY `idx_sec_player_time` (`player_id`, `created_at`),
  KEY `idx_sec_cat_time` (`category`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `player_suspicion_scores` (
  `player_id` INT NOT NULL,
  `account_id` INT NOT NULL,
  `risk_score` INT UNSIGNED NOT NULL DEFAULT 0,
  `speed_strikes` INT UNSIGNED NOT NULL DEFAULT 0,
  `packet_strikes` INT UNSIGNED NOT NULL DEFAULT 0,
  `econ_strikes` INT UNSIGNED NOT NULL DEFAULT 0,
  `heartbeat_misses` INT UNSIGNED NOT NULL DEFAULT 0,
  `last_flag_reason` VARCHAR(120) NOT NULL DEFAULT '',
  `last_flagged_at` DATETIME NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`player_id`),
  KEY `idx_sus_score` (`risk_score` DESC),
  KEY `idx_sus_account` (`account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

- **Writer bất đồng bộ:** `SecurityAuditDAO` dùng `Executors.newSingleThreadExecutor` daemon (đúng mẫu `src/database/BossEndgameLogDAO.java:17-48`) để không bao giờ chặn game loop.
- **Lưu trữ & dọn dẹp:** Dọn `INFO/WARN` > `14` ngày, giữ `HIGH/CRITICAL` `90` ngày bằng `PreparedStatement` tham số hóa (không nối chuỗi như `HistoryTransactionDAO.java:88-89`).
- **Quyền riêng tư:** Băm `SHA-256(ip + salt)` vào `ip_hash` thay vì lưu IP trần dài hạn.
