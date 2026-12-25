# 13 — Cẩm Nang Triển Khai FE (`origin/client-unity` & `origin/client-j2me`) — Sprints 6–9

> **Phiên bản:** 25/12/2026 (đã đồng bộ full rollout M1–M4 + gộp VPS + fix `SHOP_CHI_CHI` / `vsItem=19`) · **Base nhánh FE:** `origin/client-unity @ 8dc59cbaa+` · `origin/client-j2me @ 6a6a2bf6b+`
> **Khớp BE `main @ 43c476071` & `web @ 9541d1b`:** `DataGame.java` (**`vsData=14`, `vsMap=6`, `vsSkill=1`, `vsItem=19`, `vsRes=1`**) · `ItemData.java:26` (**cap `255` mục = ID `0..254`**) · `ConstPlayer.HOP_THE_PORATA4 = 11` · `Whis.java:35` (`230`) · `src/server/Controller.java:700-733` · `src/server/ServerManager.java:404-556` · `src/server/Manager.java:244-288`
> **Trạng thái Backend:** Phase 0 hotfixes (`ee0d9fd0c`), Sprint 6 (`072dbd954`), Sprint 7 (`41b548103`), Sprint 8–9 + Telemetry BI (`a74fd1d6f`), gộp VPS + dời ID `1990/1991/1993–1997` (`b862dce9a`), và vá `SHOP_CHI_CHI` / 8 hộp quà VPS / `ItemData` `0..254` / `vsItem=19` (`43c476071`) **đã merge đủ trên `origin/main`**. Toàn bộ **28 cờ mới `FEATURE_*` Sprint 6–9 mặc định `false`**; toàn bộ SQL script đã nằm trong `scripts/`.
> **Phạm vi:** Hướng dẫn copy-paste cho lập trình viên FE triển khai Sprints 6–9 mà không làm gãy tương thích ngược với Client cũ (`capBits = 0`). Mọi tài liệu gốc: [`00_MASTER_FEATURE_ROADMAP_2026.md`](00_MASTER_FEATURE_ROADMAP_2026.md), [`01_`](01_ENDGAME_CLAN_TOWER_PVP_SPEC.md), [`04_`](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md), [`05_`](05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md), [`08_`](08_PROTOCOL_CMD120_LONG_ANTICHEAT_SPEC.md), [`FE_CLIENT_UNITY_PLAN.md`](../FE_CLIENT_UNITY_PLAN.md), [`FE_SYNC_SPRINT5_PLAN.md`](../FE_SYNC_SPRINT5_PLAN.md).

---

## 0. Điều Kiện Tiên Quyết & Trạng Thái Sẵn Có

| Hạng mục | Unity `e4b0f75c3` | J2ME `6a6a2bf6b` | Ghi chú kiểm chứng (đồng bộ `main @ a74fd1d6f`) |
|---|---|---|---|
| `readUnsignedByte()` mob/npc/map | ✅ (`f21f3f3a6`) | ✅ (`6a6a2bf6b`) | Trần BE **`DataGame.java` = `<= 255`** (`writeByte`) |
| `Option 255` Afterimage (`0/1/2/3`) | ✅ (`8a28795f0+`) | Không (skip để tiết kiệm RAM) | ⚠️ **BE tạm tắt trên 4 Boss expansion (`43c476071`)** — do `readUnsignedByte()` giới hạn `iOptionTemplates` tối đa `255` mục (**`0..254`**); cần nâng `readShort()` đồng bộ BE/FE nếu muốn bật lại |
| `Option 72 == 10` viền phát sáng `+10` | ✅ (`120d7d326`) | Màu mặc định | Đá `+10` = item `1960` (`FEATURE_UPGRADE_PLUS_10`) |
| `data_badges` `msg 24 sub 2` | ✅ (`1bb63428b`) | ✅ cơ bản | ✅ **BE ĐÃ vá `Whis.java:35`: `217 → 230` (`ee0d9fd0c`)** |
| `tile_map_data/{193,195,196}` trên `New/` | ✅ | ✅ | ✅ **BE ĐÃ đồng bộ SHA-256 trùng khớp (`ee0d9fd0c`)** |
| `Set Thần Hủy Diệt` (`opt 251–254`) | Cần kiểm thử hiển thị | Cần kiểm thử hiển thị | ✅ **BE live (`fe60c5e3f`); trần THỰC `0..254` (tối đa `255` dòng `ItemOptionTemplate`!)** |
| Porata 4 (`HOP_THE_PORATA4`) | ✅ (`567bc7578`) | **Phải dùng `11`** | ✅ **BE chốt `ConstPlayer.HOP_THE_PORATA4 = 11` (`10` là `HOP_THE_GOGETA`!)** |
| `DataGame` version bump (`14 / 6 / 19`) | Kiểm tra auto-reload RMS | Kiểm tra auto-reload RMS | ✅ **BE đã bump `vsData=14, vsMap=6, vsItem=19` (`43c476071`) + cap `ItemData.java:26` `<=255`** |
| `P2ExpansionHooks` (Oxy local, `bodyScale=0.72` map `194–200`, arrow) | ✅ (`aa96a04b2`, `f21f3f3a6`) | Không | Sprints 6–9 nối sync server qua `cmd 120 sub 4` (BE đã LIVE sau cờ `FEATURE_CMD120_EXT=false`) |
| Xmap `193 / 197 / 200` (`e4b0f75c3`) | ✅ (`minCap=256`) | N/A | Cần bổ sung **`195 ↔ 196`**, **`167, 169–173`**, **`186–188`** |
| Bug Map `143` double-escape | BE đã vá | BE đã vá | Đã sửa tại `fix_maps_166_and_npc_positions.sql` & `nro_dev_latest.sql` |

---

## 1. Xmap `.bytes` Blocks Chính Xác (`GameProject/DragonBoy/Assets/Resources/TextData/`)

### 1.1 Đối chiếu trực tiếp Menu Index trên Backend Java (Đã đọc `src/npc_list/`)

#### A. `GokuSSJ.java` (`ConstNpc.GOKU_SSJ = 60`, `src/npc_list/GokuSSJ.java:26-39, 64-86`) — tại **Map `0` (Làng Aru)**
Code BE xây dựng mảng `opts` động bằng `ArrayList<String>`:

| `select` | Khi cả `193_200=true` & `195_196=true` | Khi `193_200=false` & `195_196=true` | Khi `193_200=true` & `195_196=false` | Điều kiện Server |
|:---:|---|---|---|---|
| **`0`** | `Võ Đài\nSiêu Cấp` → Map **`145`** | `Võ Đài\nSiêu Cấp` → Map **`145`** | `Võ Đài\nSiêu Cấp` → Map **`145`** | Không yêu cầu SM |
| **`1`** | `Vũ Trụ 6\n(Map 193)` → Map **`193`** | **`Địa Ngục\n(Map 195)` → Map `195`** *(dịch từ `2→1`!)* | `Vũ Trụ 6\n(Map 193)` → Map **`193`** | `power >= 15B` (trừ Admin) |
| **`2`** | **`Địa Ngục\n(Map 195)` → Map `195`** | `Đóng` | `Đóng` | `power >= 15B` (trừ Admin) |
| **`3`** | `Đóng` | — | — | — |

#### B. `Whis.java` (`ConstNpc.WHIS = 56`, `src/npc_list/Whis.java:53-68, 134-156`) — tại **Map `154` (Hành tinh Bill)**
Code BE khởi tạo 6 mục cố định (`0..5`), rồi nối động:

| `select` | Nhãn menu thực tế | Khi cả `193_200=true` & `195_196=true` | Khi `193_200=false` & `195_196=true` | Điều kiện / Ghi chú |
|:---:|---|---|---|---|
| **`0`** | `Nói chuyện` | Submenu `5`: Shop thiên sứ / Chế tạo / *(nếu `FEATURE_DAI_THIEN_SU`)* Chế tạo Đại Thiên Sứ / Từ chối | Giữ nguyên | — |
| **`1`** | `Học\ntuyệt kỹ` | Submenu `6` | Giữ nguyên | `power >= 60B`, Bí kíp `1229` |
| **`2`** | `Top 100` | `Manager.Topwhis` | Giữ nguyên | — |
| **`3`** | `[LV:x]` | Gọi Boss Whis luyện tập | Giữ nguyên | — |
| **`4`** | `Mở giới hạn\n110-120 tỷ` | Submenu `7` | Giữ nguyên | Whis LV `20/30` |
| **`5`** | `Danh hiệu\nNgục Tù` | Submenu `8` | Giữ nguyên | ✅ **`FALLBACK_EFFECT_KE_PHA_NGUC_TU = 230` (đã sửa ở `ee0d9fd0c`)** |
| **`6`** | *(Động)* | `Vũ Trụ 6\n(Map 193)` → Map **`193`** | **`Địa Ngục\n(Map 195)` → Map `195`** *(dịch từ `7→6`!)* | `power >= 15B` (trừ Admin) |
| **`7`** | *(Động)* | **`Địa Ngục\n(Map 195)` → Map `195`** | *(không tồn tại)* | `power >= 15B` (trừ Admin) |

> [!WARNING]
> **Cảnh báo dịch chỉ số menu động (`FEATURE_NEW_MAPS_193_200`):**
> File `.bytes` tĩnh chỉ giữ được **1 cấu hình mặc định**. Khuyến nghị chốt mặc định cả `FEATURE_NEW_MAPS_193_200=true` & `FEATURE_MAPS_195_196=true` (dùng **`0 195 1 60 2`** và **`154 195 1 56 7`**). Trong `XmapController.cs`, **tốt nhất nên quét theo nhãn chứa `"(Map 195)"` / `"(Map 193)"`** làm fallback thay vì tin cứng `select` khi Admin tắt `FEATURE_NEW_MAPS_193_200`!

> [!NOTE]
> **Trạng thái Map `195–196`, `167/169–173`, `186–188` trên đĩa hiện tại:**
> - **`195, 196`**: Đã có waypoint thật trong `scripts/sprint5_expansion_all.sql:55-56` (`195` wp `0` → `154`, wp `1` → `196`; `196` wp `0` → `195`). **BE ĐÃ copy đủ `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/` (`ee0d9fd0c`, SHA-256 match).**
> - **`167, 169–173`** (Endless Tower): Đã có đủ cả `data/map/tile_map_data/*`, `New/data/map/tile_map_data/*`, và `data/map/item_bg_map_data/*`. **Chưa nối NPC menu trong `Whis.java`** (draft SQL Sprint 6).
> - **`186–188`** (Clan War 3 Lãnh Địa): **CHƯA có `tile_map_data` / `item_bg_map_data` trên đĩa** (`draft_sprint7_clanwar_codex.sql:12-13`). Giữ dạng commented cho đến khi BE nạp map & menu NPC.

### 1.2 `LinkMapsXmap.bytes`
Định dạng: `<mapFrom> <mapTo> <type: 0=waypoint, 1=NPC> <npcIdOrWpIndex> <menuIndex> [subMenuIndex]`

```text
# === SPRINT 4B (DA CO TREN e4b0f75c3 — KHONG XOA) ===
	0 193 1 60 1
	154 193 1 56 6
	193 154 0 0

# === SPRINT 5: DIA NGUC & LAU DAI MA VUONG (195 <-> 196) ===
# Mac dinh khi CA HAI co FEATURE_NEW_MAPS_193_200=true & FEATURE_MAPS_195_196=true:
#   GokuSSJ (NPC 60, map 0): select=2 ("Dia Nguc (Map 195)")
#   Whis    (NPC 56, map 154): select=7 ("Dia Nguc (Map 195)")
# NEU Admin tat FEATURE_NEW_MAPS_193_200 ma van bat FEATURE_MAPS_195_196:
#   Doi thanh:  0 195 1 60 1   va   154 195 1 56 6
	0 195 1 60 2
	154 195 1 56 7
	195 154 0 0

# === SPRINT 6 (DRAFT — CHUA MERGE BE): THAP VO TAN (167, 169-173) ===
# Ghi chu: 169-173 la instance dong do EndlessTowerService cap phat (KHONG tu chay waypoint thuong).
# Chi dat lien ket vao Sanh cho 167 khi BE bo sung menu vao Whis.java (NPC 56).
# Menu index du kien khi ca 193_200 & 195_196 bat: select=8 (XAC NHAN LAI KHI BE MERGE!).
#	154 167 1 56 8
#	167 154 1 56 0

# === SPRINT 7 (DRAFT — CHO TILE_MAP_DATA & MENU BE): BANG CHIEN (186-188) ===
# 186 = Lanh Dia Trai Dat | 187 = Lanh Dia Namec | 188 = Lanh Dia Xayda
# Cross-channel single zone qua NPC Lanh Dia (du kien NPC 13 Quy Lao Kame hoac NPC moi).
# BO COMMENT & THAY <NPC_ID>/<MENU_IDX> SAU KHI BE CHOT NPC BANG CHIEN:
#	5 186 1 13 <MENU_IDX_WAR_TD>
#	5 187 1 13 <MENU_IDX_WAR_NM>
#	5 188 1 13 <MENU_IDX_WAR_XD>
#	186 5 1 13 0
#	187 5 1 13 0
#	188 5 1 13 0
```

### 1.3 `AutoLinkMapsWaypoint.bytes`
```text
# === SPRINT 4B (DA CO) ===
	193 197 200

# === SPRINT 5: DIA NGUC <-> LAU DAI MA VUONG ===
	195 196

# === SPRINT 6/7: KHONG THEM 167/169-173 VA 186-188 VAO AUTO-WAYPOINT ===
# Ly do: 169-173 (Thap Vo Tan) & 186-188 (Bang Chien) la pho ban/lien kenh vao qua NPC,
# khong co waypoint hai chieu co dinh. (Neu BE sau nay noi 167->169 bang wp, bo sung sau.)
```

### 1.4 `GroupMapsXmap.bytes`
```text
Vũ Trụ 6 & Ma Giới|U6 & Demon Realm
	193 197 200 195 196

# Them nhom moi (chi hien thi/dung duoc sau khi BE bat FEATURE_* va co map_template):
Tháp Vô Tận|Endless Tower
	167 169 170 171 172 173
Bang Chiến|Clan War
	186 187 188
```

> **Kiểm tra `XmapData.cs`:** Đảm bảo giữ `minCapacity >= 256` (đã nâng ở `e4b0f75c3`) để chứa toàn bộ map ID tới `255`.

---

## 2. Handler Skeletons Copy-Paste Cho `cmd 120` (`sub 1..7`)

### 2.1 Bảng Wire Format Tóm Tắt (`Message(120)`, header 2-byte chuẩn, max `16,384 B`)

| `sub` | Hướng | `capBits` | Payload sau `[byte sub]` *(sub 4–7 bắt đầu bằng `[byte schemaVer=1]`)* |
|:---:|:---:|:---:|---|
| **`1`** | C→S | — | *(không đọc thêm byte)* — BE gọi `sendDynamicConfig(_session)` (giữ nguyên tương thích ngược) |
| **`1`** | S→C | — | `[UTF linkWeb][bool isAdmin]` *(bất biến)* |
| **`2`** | C→S | — | `[UTF newUrl]` *(admin-only, max 200 chars)* |
| **`3`** | C→S / S→C | — | S→C: `[short count<=100] × {[UTF bossName][UTF mapName][short mapId][byte zoneId (-1 nếu !isAdmin)]}` |
| **`4`** | C→S | `0x01` (`bit0`) | *(LIVE BE `Controller.java:721-731` + `ServerManager.java:404`, sau `FEATURE_CMD120_EXT`)* *(optional)* `[int capBits]` — BE tự bật bit `0x01` và trả snapshot Oxy ngay |
| **`4`** | S→C | `0x01` (`bit0`) | `[byte ver=1][bool active][byte oxyPct 0..100][int buffTtlSec][byte flags]` *(f0=safe `y<=384`, f1=ngạt, f2=buff `1993`)* |
| **`5`** | C→S | `0x02` (`bit1`) | *(LIVE BE `ServerManager.java:436`)* *(optional)* `[int capBits]` — BE tự bật bit `0x02` và trả snapshot BP/Quest ngay |
| **`5`** | S→C | `0x02` (`bit1`) | `[byte ver=1][byte eventType (0=snap,1=toast,2=badge)][short claimableTotal][short bpUnclaimed][short dailyUnclaimed][short bpLevel][int bpXp][int bpXpNext][bool vipActive][UTF title][UTF body][short iconId]` |
| **`6`** | C→S | `0x04` (`bit2`) | *(LIVE BE `ServerManager.java:452`)* *(optional)* `[int capBits]` — BE tự bật bit `0x04` và trả snapshot Tower ngay |
| **`6`** | S→C | `0x04` (`bit2`) | `[byte ver=1][bool active][short floor 1..100][short timerRemainSec][short bossHpPct (-1 nếu không boss)][byte modCount] × {[byte modId][short modParam]}[byte flags]` *(f0=party, f1=pause, f2=bossFloor, f3=cleared)* |
| **`7`** | S→C / C→S | `0x08` (`bit3`) | *(DỰ PHÒNG — BE chưa wire handler `sub 7`, hiện bị `default`/bỏ qua an toàn)* S→C: `[byte ver=1][int seq][long serverTsMs][int nonce][byte reqFlags]` |

> **QUAN TRỌNG — Khớp BE thật (`Controller.java:700-733` & `ServerManager.java:404-465`):**
> `sub 1` **KHÔNG** đọc `capBits`! Để đăng ký nhận `sub 4/5/6` trên bản BE hiện tại (`a74fd1d6f`), Client gửi trực tiếp **`[byte 4|5|6]`** (kèm optional **`[int capBits]`**). BE sẽ tự OR thêm bit tương ứng (`0x01`/`0x02`/`0x04`) và gửi ngay snapshot đầu tiên. Toàn bộ `sub 4–6` bị chặn bởi `EventManager.FEATURE_CMD120_EXT` (mặc định `false`) + `CommandRateLimiter`.
> **Bit `0x10` (`bit4`):** Dự phòng cho Option B (`long` HP/MP/Dame wire). **Sprints 6–9 giữ Option A (`int`-safe `<= 2.05B`) — KHÔNG bật `0x10`!**
> **Đảm bảo tương thích ngược TCP:** `MessageSendCollect.readMessage` (`L29-46`) luôn nạp trọn `size` byte của frame `cmd 120` vào buffer riêng trước khi gọi handler. Tuy vậy, vẫn **bắt buộc** bọc `try/catch` từng `sub`, kiểm tra `schemaVer > 1` để bỏ qua phần mở rộng tương lai, và gọi `msg.cleanup()` trong `finally`.

### 2.2 Unity C# Skeleton (`Mod/Cmd120ExtHandler.cs` — gọi từ `Controller.cs` `case 120`)

```csharp
using System;
using System.Security.Cryptography;
using System.Text;

public static class Cmd120ExtHandler
{
    // Bit flags gửi trong C->S cmd 120 sub 1
    public const int CAP_OXY_HUD      = 0x01; // sub 4
    public const int CAP_BP_TOAST     = 0x02; // sub 5
    public const int CAP_TOWER_HUD    = 0x04; // sub 6
    public const int CAP_HEARTBEAT    = 0x08; // sub 7
    // public const int CAP_LONG_STAT = 0x10; // CHI bat khi BE mo Option B

    public const int CLIENT_CAP_BITS  = CAP_OXY_HUD | CAP_BP_TOAST | CAP_TOWER_HUD | CAP_HEARTBEAT;
    public const int CLIENT_VERSION   = 241; // cap nhat theo ban build release

    // Duoc set sau khi login/handshake (hoac derive tu session key neu BE bat perSessionSecret)
    private static byte[] _sessionHmacKey = Array.Empty<byte>();
    private static string _clientHashShort = "unity-dev";

    // Cached UI state (UI doc thang, 0 allocation moi frame)
    public static int BpClaimableTotal, BpUnclaimed, DailyUnclaimed, BpLevel, BpXp, BpXpNext;
    public static bool BpVipActive;
    public static bool TowerActive, TowerParty, TowerPaused, TowerBossFloor, TowerCleared;
    public static int TowerFloor, TowerTimerSec, TowerBossHpPct = -1;
    public static int TowerModCount;
    public static readonly byte[] TowerModIds = new byte[5];
    public static readonly short[] TowerModParams = new short[5];

    public static void SetIntegrityConfig(byte[] sessionSecret, string buildDigestShort)
    {
        _sessionHmacKey = sessionSecret ?? Array.Empty<byte>();
        if (!string.IsNullOrEmpty(buildDigestShort))
            _clientHashShort = buildDigestShort.Length > 64 ? buildDigestShort.Substring(0, 64) : buildDigestShort;
    }

    // --- C->S: sub 1 giu nguyen; dang ky sub 4/5/6 bang cach gui thang sub + capBits (khop Controller.java:700-733) ---
    public static void SendConfigRequest()
    {
        Message msg = null;
        try
        {
            msg = new Message(120);
            msg.writer().writeByte(1);
            Session_ME.gI().sendMessage(msg);
        }
        catch (Exception) { }
        finally { msg?.cleanup(); }
    }

    public static void SendExtSubscribe(byte sub) // sub = 4 (Oxy), 5 (BP/Quest), 6 (Tower)
    {
        Message msg = null;
        try
        {
            msg = new Message(120);
            msg.writer().writeByte(sub);
            msg.writer().writeInt(CLIENT_CAP_BITS);
            Session_ME.gI().sendMessage(msg);
        }
        catch (Exception) { }
        finally { msg?.cleanup(); }
    }

    // --- S->C dispatcher (goi tu Controller.cs: case 120) ---
    public static void HandleMessage(Message msg)
    {
        if (msg == null) return;
        try
        {
            myReader r = msg.reader();
            if (r.available() < 1) return;
            int sub = r.readUnsignedByte();

            switch (sub)
            {
                case 1:
                    DynamicLinkManager.ReadConfigPayload(msg); // [UTF link][bool isAdmin]
                    break;
                case 3:
                    DynamicLinkManager.ReadActiveBossesPayload(msg);
                    break;
                case 4:
                    ReadOxyHud(r);
                    break;
                case 5:
                    ReadBpQuestToast(r);
                    break;
                case 6:
                    ReadTowerHud(r);
                    break;
                case 7:
                    ReadAndReplyHeartbeat(r);
                    break;
                default:
                    // Backward-compat guard: bo qua an toan moi sub chua biet trong buffer frame nay
                    DrainRemaining(r);
                    break;
            }
        }
        catch (Exception)
        {
            // Tuyet doi khong throw ra vong lap doc socket
        }
    }

    // --- sub 4: Live Oxy HUD Map 197 + Item 1993 TTL ---
    private static void ReadOxyHud(myReader r)
    {
        if (r.available() < 8) { DrainRemaining(r); return; } // 1+1+1+4+1 = 8B
        byte ver = r.readByte();
        if (ver < 1) { DrainRemaining(r); return; }

        bool active    = r.readBoolean();
        int oxyPct     = Math.Clamp(r.readUnsignedByte(), 0, 100);
        int buffTtlSec = Math.Max(0, r.readInt());
        byte flags     = r.readByte();
        // flags: bit0=onSafePlatform(y<=384), bit1=suffocating(oxy<=0), bit2=buff1898Active
        if (ver > 1) DrainRemaining(r);

        P2ExpansionHooks.SyncOxyFromServer(active, oxyPct, buffTtlSec, flags);
    }

    // --- sub 5: Battle Pass / Daily Quest Toast & Badge ---
    private static void ReadBpQuestToast(myReader r)
    {
        if (r.available() < 20) { DrainRemaining(r); return; }
        byte ver = r.readByte();
        if (ver < 1) { DrainRemaining(r); return; }

        byte eventType     = r.readByte(); // 0=snapshot, 1=toast, 2=badgeUpdate
        BpClaimableTotal   = r.readShort();
        BpUnclaimed        = r.readShort();
        DailyUnclaimed     = r.readShort();
        BpLevel            = r.readShort();
        BpXp               = r.readInt();
        BpXpNext           = r.readInt();
        BpVipActive        = r.readBoolean();
        string toastTitle  = r.readUTF();
        string toastBody   = r.readUTF();
        short iconId       = r.readShort();
        if (ver > 1) DrainRemaining(r);

        if (eventType == 1 && (!string.IsNullOrEmpty(toastTitle) || !string.IsNullOrEmpty(toastBody)))
            P2ExpansionHooks.EnqueueToast(toastTitle, toastBody, iconId, 3500);
    }

    // --- sub 6: Endless Tower Floor / Modifier / 240s Boss Timer ---
    private static void ReadTowerHud(myReader r)
    {
        if (r.available() < 9) { DrainRemaining(r); return; }
        byte ver = r.readByte();
        if (ver < 1) { DrainRemaining(r); return; }

        TowerActive    = r.readBoolean();
        TowerFloor     = r.readShort();
        TowerTimerSec  = Math.Max(0, r.readShort());
        TowerBossHpPct = r.readShort(); // -1 neu tang thuong, 0..100 neu boss
        int modCount   = Math.Clamp(r.readUnsignedByte(), 0, 5);
        TowerModCount  = modCount;
        for (int i = 0; i < modCount; i++)
        {
            TowerModIds[i]    = r.readByte();
            TowerModParams[i] = r.readShort();
        }
        byte flags     = r.readByte();
        TowerParty     = (flags & 0x01) != 0;
        TowerPaused    = (flags & 0x02) != 0;
        TowerBossFloor = (flags & 0x04) != 0;
        TowerCleared   = (flags & 0x08) != 0;
        if (ver > 1) DrainRemaining(r);

        P2ExpansionHooks.SyncTowerHud(TowerActive, TowerFloor, TowerTimerSec, TowerBossHpPct, flags);
    }

    // --- sub 7: Anti-Cheat Heartbeat Challenge/Response ---
    private static void ReadAndReplyHeartbeat(myReader r)
    {
        if (r.available() < 18) { DrainRemaining(r); return; } // 1+4+8+4+1 = 18B
        byte ver = r.readByte();
        if (ver < 1) { DrainRemaining(r); return; }

        int seq         = r.readInt();
        long serverTsMs = r.readLong();
        int nonce       = r.readInt();
        byte reqFlags   = r.readByte();
        if (ver > 1) DrainRemaining(r);

        byte platform = GetPlatformCode();
        int userId    = Char.myCharz() != null ? Char.myCharz().charID : 0;
        int modFlags  = GetActiveModFlags();
        byte[] tag16  = ComputeHmacTag16(_sessionHmacKey, seq, nonce, userId, _clientHashShort);

        Message reply = null;
        try
        {
            reply = new Message(120);
            reply.writer().writeByte(7);
            reply.writer().writeByte(1); // schemaVer
            reply.writer().writeInt(seq);
            reply.writer().writeLong(mSystem.currentTimeMillis());
            reply.writer().writeInt(CLIENT_VERSION);
            reply.writer().writeByte(platform);
            reply.writer().writeUTF(_clientHashShort);
            reply.writer().writeInt(modFlags);
            reply.writer().write(tag16, 0, 16);
            Session_ME.gI().sendMessage(reply);
        }
        catch (Exception) { }
        finally { reply?.cleanup(); }
    }

    private static byte[] ComputeHmacTag16(byte[] key, int seq, int nonce, int userId, string hashShort)
    {
        // Input: seq || nonce || userId || clientHashShort (UTF-8)
        byte[] utf = Encoding.UTF8.GetBytes(hashShort ?? "");
        byte[] payload = new byte[12 + utf.Length];
        WriteBigEndianInt(payload, 0, seq);
        WriteBigEndianInt(payload, 4, nonce);
        WriteBigEndianInt(payload, 8, userId);
        Buffer.BlockCopy(utf, 0, payload, 12, utf.Length);

        byte[] out16 = new byte[16];
        using (var hmac = new HMACSHA256(key.Length > 0 ? key : new byte[1]))
        {
            byte[] full = hmac.ComputeHash(payload);
            Buffer.BlockCopy(full, 0, out16, 0, 16);
        }
        return out16;
    }

    private static void WriteBigEndianInt(byte[] buf, int off, int v)
    {
        buf[off]     = (byte)((v >> 24) & 0xFF);
        buf[off + 1] = (byte)((v >> 16) & 0xFF);
        buf[off + 2] = (byte)((v >> 8) & 0xFF);
        buf[off + 3] = (byte)(v & 0xFF);
    }

    private static byte GetPlatformCode()
    {
#if UNITY_ANDROID
        return 1;
#elif UNITY_IOS
        return 2;
#else
        return 0; // win64
#endif
    }

    private static int GetActiveModFlags() => 0; // bat bit theo feature mod hop le neu BE yeu cau

    private static void DrainRemaining(myReader r)
    {
        int rem = r.available();
        if (rem > 0) r.read(new byte[rem]);
    }
}
```

### 2.3 J2ME Java Skeleton (`Cmd120ExtHandler.java` — gọi từ `Controller.java` `case 120`)

> **Lưu ý CLDC 1.1 / MIDP 2.0:** J2ME không có `javax.crypto.Mac` hay `Math.clamp`. Chỉ khai báo các bit J2ME thực sự cài đặt (khuyến nghị **`0x01 | 0x04 | 0x08`**, thêm `0x02` chỉ đọc counter số nguyên, bỏ animation toast!). Khi triển khai `sub 7`, nhúng class **SHA-256 + HMAC rút gọn** thuần Java (hoặc dùng `org.bouncycastle.crypto.macs.HMac` dạng lightweight) thay vì `javax.crypto`.

```java
// Cmd120ExtHandler.java (CLDC 1.1 / MIDP 2.0 compatible)
public final class Cmd120ExtHandler {
    public static final int CAP_OXY_HUD   = 0x01; // sub 4
    public static final int CAP_BP_BADGE  = 0x02; // sub 5 (chi ve badge so nguyen, skip toast)
    public static final int CAP_TOWER_HUD = 0x04; // sub 6 (chi ve pill text gon)
    public static final int CAP_HEARTBEAT = 0x08; // sub 7 (chi bat khi da nhung pure-Java HMAC-SHA256)

    public static final int J2ME_CAP_BITS = CAP_OXY_HUD | CAP_BP_BADGE | CAP_TOWER_HUD | CAP_HEARTBEAT;
    public static final int CLIENT_VERSION = 241;

    // Trang thai gon (0 cap phat String/Object moi frame)
    public static boolean oxyActive;
    public static int oxyPct = 100, oxyBuffTtlSec;
    public static byte oxyFlags;

    public static short bpClaimableTotal, bpLevel;
    public static boolean towerActive, towerBossFloor;
    public static short towerFloor, towerTimerSec, towerBossHpPct = -1;

    private static byte[] sessionHmacKey = new byte[0];
    private static String clientHashShort = "j2me-241";

    public static void sendConfigRequest() {
        Message msg = null;
        try {
            msg = new Message((byte) 120);
            msg.writer().writeByte(1);
            msg.writer().writeInt(J2ME_CAP_BITS);
            Session_ME.gI().sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) msg.cleanup();
        }
    }

    public static void handleMessage(Message msg) {
        if (msg == null) return;
        try {
            DataInputStream r = msg.reader();
            if (r.available() < 1) return;
            int sub = r.readUnsignedByte();
            if (sub == 4) {
                readOxyHud(r);
            } else if (sub == 5) {
                readBpBadgeOnly(r);
            } else if (sub == 6) {
                readTowerHud(r);
            } else if (sub == 7) {
                readAndReplyHeartbeat(r);
            } else {
                drainRemaining(r); // Backward-compat guard cho sub 1/3 cu xu ly rieng hoac sub tuong lai
            }
        } catch (Exception ignored) {
            // Khong de loi 1 sub lam sap vong doc TCP MessageCollector
        }
    }

    private static void readOxyHud(DataInputStream r) throws Exception {
        if (r.available() < 8) { drainRemaining(r); return; }
        byte ver = r.readByte();
        if (ver < 1) { drainRemaining(r); return; }
        oxyActive = r.readBoolean();
        int rawOxy = r.readUnsignedByte();
        oxyPct = rawOxy < 0 ? 0 : (rawOxy > 100 ? 100 : rawOxy);
        int ttl = r.readInt();
        oxyBuffTtlSec = ttl < 0 ? 0 : ttl;
        oxyFlags = r.readByte();
        if (ver > 1) drainRemaining(r);
    }

    private static void readBpBadgeOnly(DataInputStream r) throws Exception {
        if (r.available() < 20) { drainRemaining(r); return; }
        byte ver = r.readByte();
        if (ver < 1) { drainRemaining(r); return; }
        r.readByte(); // eventType (bo qua animation toast tren J2ME RAM thap)
        bpClaimableTotal = r.readShort();
        r.readShort(); // bpUnclaimed
        r.readShort(); // dailyUnclaimed
        bpLevel = r.readShort();
        r.readInt();   // bpXp
        r.readInt();   // bpXpNext
        r.readBoolean(); // vipActive
        r.readUTF();   // toastTitle (bo qua)
        r.readUTF();   // toastBody (bo qua)
        r.readShort(); // iconId (bo qua)
        if (ver > 1) drainRemaining(r);
    }

    private static void readTowerHud(DataInputStream r) throws Exception {
        if (r.available() < 9) { drainRemaining(r); return; }
        byte ver = r.readByte();
        if (ver < 1) { drainRemaining(r); return; }
        towerActive = r.readBoolean();
        towerFloor = r.readShort();
        short t = r.readShort();
        towerTimerSec = t < 0 ? 0 : t;
        towerBossHpPct = r.readShort();
        int modCount = r.readUnsignedByte();
        if (modCount > 5) modCount = 5;
        for (int i = 0; i < modCount; i++) {
            r.readByte();
            r.readShort();
        }
        byte flags = r.readByte();
        towerBossFloor = (flags & 0x04) != 0;
        if (ver > 1) drainRemaining(r);
    }

    private static void readAndReplyHeartbeat(DataInputStream r) throws Exception {
        if (r.available() < 18) { drainRemaining(r); return; }
        byte ver = r.readByte();
        if (ver < 1) { drainRemaining(r); return; }
        int seq = r.readInt();
        r.readLong(); // serverTsMs
        int nonce = r.readInt();
        r.readByte(); // reqFlags
        if (ver > 1) drainRemaining(r);

        int userId = Char.myCharz() != null ? Char.myCharz().charID : 0;
        byte[] tag16 = MiniHmacSha256.hmac16(sessionHmacKey, seq, nonce, userId, clientHashShort);
        Message reply = null;
        try {
            reply = new Message((byte) 120);
            reply.writer().writeByte(7);
            reply.writer().writeByte(1);
            reply.writer().writeInt(seq);
            reply.writer().writeLong(System.currentTimeMillis());
            reply.writer().writeInt(CLIENT_VERSION);
            reply.writer().writeByte(3); // platform = j2me
            reply.writer().writeUTF(clientHashShort);
            reply.writer().writeInt(0);
            reply.writer().write(tag16, 0, 16);
            Session_ME.gI().sendMessage(reply);
        } finally {
            if (reply != null) reply.cleanup();
        }
    }

    private static void drainRemaining(DataInputStream r) {
        try {
            int rem = r.available();
            if (rem > 0) r.skip(rem);
        } catch (Exception ignored) { }
    }
}
```

---

## 3. Đặc Tả UI Layout & UX (`1280×720` / Mobile / J2ME `240×320`)

### 3.1 Ma trận vị trí neo (Anchor & Pixel Guidelines)

| Thành phần HUD | Desktop `1280×720` (Unity) | Mobile Safe-Area (Notch) | J2ME `240×320` | Quy tắc màu / trạng thái |
|---|---|---|---|---|
| **1. Thanh Oxy Map `197`** (`sub 4`) | Anchor **`Bottom-Center`**, `(0, +92px)` trên thanh skill; size **`220×16px`** (radius `4`) | `(0, +104px)` tránh home-bar; **`190×18px`** | **`Top-Center`**, `x=45, y=42`, **`150×10px`** (rect đơn giản + `%`) | `>40%`: `#38BDF8` (cyan) · `20–40%`: `#FBBF24` (vàng, cảnh báo `20%/12%` khớp `Player.java:191`) · `<20%` hoặc `bit1=ngạt`: `#EF4444` nhấp nháy `4 Hz` · `bit2=buff1898`: viền **`#22C55E`**, text `"OXY ∞ MM:SS"` (`buffTtlSec`) · `bit0=onSafePlatform`: mũi tên xanh `▲` hồi `+20%/3s` |
| **2. Pill Tháp Vô Tận** (`sub 6`) | Anchor **`Top-Center`**, `(0, +12px)` dưới mép trên; size **`280×42px`** (boss floor: mở rộng thanh HP phụ `6px` ở đáy pill) | `(0, +14px + safeTop)`; **`248×40px`** | **`Top-Center`**, `x=20, y=4`, **`200×18px`** 1 dòng text: `"T" + floor + " " + mm:ss` + (`" B" + hp%`) | `timer <= 30s`: đổi chữ `#EF4444` + rung nhẹ. Tầng thường: `180s`; **Tầng Boss (`F%10==0`): `240s`**. Modifier icons `16×16px` tối đa `5` ô ngay dưới pill (J2ME: chỉ ghi mã `M1..M5`) |
| **3. Toast BP / Nhiệm vụ** (`sub 5`) | Anchor **`Top-Right`**, `(-16px, +112px)` dưới minimap/khu; size **`280×56px`**; trượt vào `200ms`, giữ `3.5s`, trượt ra `200ms` (hàng đợi max `3`, không đè!) | `(-12px, +100px)`; **`240×50px`** | **KHÔNG vẽ toast động.** Chỉ vẽ badge chấm đỏ **`#EF4444`** (`10×10px`) + số `bpClaimableTotal` cạnh nút Menu | Badge `bpClaimableTotal > 0` vẽ trên icon Hộ Chiếu/Menu ở cả Desktop & Mobile (`99+` nếu `>99`). Nhấp toast mở tab Hộ Chiếu / Web Portal (`DynamicLinkManager`) |
| **4. Tab Sổ Sưu Tập Codex** (`Panel` / `RadarScr`) | Tái dùng **`RadarScr`** (`cmd 127`) hoặc thêm tab trong **`Panel`** (`560×440px` giữa màn hình): **4 sub-tab ngang** (`Thẻ Radar` · `Cải Trang` · `Danh Hiệu` · `Siêu Boss`), grid `4×3` ô (`64×64px`), footer thanh tiến độ mốc `50/100/150/250/400 pt` + preview trần PvE/PvP (`50%`) | `88% × 82%` viewport, scroll dọc 1 chiều, grid `3` cột, nút chạm `>= 44×44px` | Read-only dạng danh sách chữ chuẩn `Panel` (1 cột, phân trang `8` dòng/trang) — khuyến nghị xem chi tiết trên **`web/codex.php`** | Dùng lại màu nền/khung viền `Panel` gốc (`mGraphics.fillRect` + `border`), không tạo font/shader mới. Ghi rõ tooltip **`PvP = 50%`** cho bonus Michaelis–Menten |

### 3.2 Tích hợp `P2ExpansionHooks.cs` (Unity)

Giữ nguyên toàn bộ API local test (`p2help`, `p2scale`, `p2aura`, `p2shadow`, `p2badge`, `p2breath`, `p2arrow`, `p2snow`, `p2reset`) và bổ sung 3 hàm nối server-authoritative:

```csharp
// Goi tu Cmd120ExtHandler (thread main hoac co flag dirty neu nhan tu socket thread!)
public static void SyncOxyFromServer(bool active, int oxyPct, int buffTtlSec, byte flags)
{
    _oxyServerDriven = true;
    _oxyActive       = active;
    _oxyPct          = oxyPct;
    _oxyBuffTtlSec   = buffTtlSec;
    _oxyBuffSyncAtMs = mSystem.currentTimeMillis(); // dem nguoc muot giua cac tick 3s cua BE
    _oxySafePlatform = (flags & 0x01) != 0;
    _oxySuffocating  = (flags & 0x02) != 0;
    _oxyBuff1898     = (flags & 0x04) != 0;
}

public static void SyncTowerHud(bool active, int floor, int timerSec, int bossHpPct, byte flags)
{
    _towerActive      = active;
    _towerFloor       = floor;
    _towerTimerSec    = timerSec;
    _towerTimerSyncMs = mSystem.currentTimeMillis();
    _towerBossHpPct   = bossHpPct;
    _towerFlags       = flags;
}

public static void EnqueueToast(string title, string body, short iconId, int durationMs)
{
    if (_toastQueue.Count >= 3) _toastQueue.Dequeue();
    _toastQueue.Enqueue(new HudToast { Title = title, Body = body, IconId = iconId, DurationMs = durationMs });
}
```

- **Quy tắc `OnMapLoaded(int mapId)` (đã có từ `f21f3f3a6`):**
  - `mapId` trong `194..200`: `bodyScale = 0.72f` (neo chân `Char` & đệ tử); rời khỏi `194..200` reset `1.0f`.
  - Rời `mapId == 197`: tự tắt `_oxyActive = false` (kể cả chưa kịp nhận gói `sub 4 active=false`).
  - Rời `169..173`: tự tắt `_towerActive = false`.
- **3 ô hành trang Ma Giới (`1961–1963` — CHỈ bật khi FE + BE cùng mở):** *Con mắt thứ 3 (`1961`)*, *Danh hiệu Hộ Vệ Vũ Trụ (`1962`)*, *Thú cưng đệ tử (`1963`, tái dùng `PetFollow` `Char.cs:36,1701-1719`)*. Panel đã hỗ trợ mảng động `>10` slot từ `aa96a04b2`.

---

## 4. Asset Pipeline & Checklist Kiểm Chứng Trước Release

### 4.1 Quy chuẩn PNG `x1..x4` (`New/data/icon/x1..x4`)
- [ ] Mọi icon mới **bắt buộc đủ RGBA PNG trong suốt ở cả `x1` và `x4`** (khuyến nghị đủ cả `x2, x3`):
  - Chuẩn kích thước cơ sở: `x1` (`1×`), `x2` (`2×`), `x3` (`3×`), `x4` (`4×`).
  - `DataGame.initAssetVersions()` (`DataGame.java:40-75`) chỉ quét `*.png` với tên số nguyên `< 32767` và lưu version `(byte)(file.length() % 127)`.
- [ ] **Không đụng dải icon đã cấp phát** (nguồn `00_` & `05_`):
  - `15623–15642` (S6 drafts), `15643–15651` (S8 drafts), **`15652–15659` + `14449–14456`** (Spec `05_`).
  - Kho icon sạch còn lại đủ `x1+x4`: **`856`** icon (tra cứu `03_ZERO_REBUILD_HIDDEN_ASSETS_CATALOG.md`).
- [ ] Không dùng dải `item_template` **`1930–1960`** (đã dùng cho BT4 `1930–1932`, ĐTS `1940–1959`, Đá `+10` `1960`) và **`1961–1963`** (3 ô FE Ma Giới).

### 4.2 Quy chuẩn `part` Detail Counts (`src/server/Manager.java:244-288`)
- [ ] Mọi bộ `part` mới **bắt buộc khớp chính xác số frame con** theo `expectedPartDetailCount(type)`:
  - `type 0` (**head**) → **`3`** phần tử
  - `type 1` (**body**) → **`17`** phần tử
  - `type 2` (**leg**) → **`14`** phần tử
  - `type 3` (**other/accessory**) → **`2`** phần tử
- [ ] Nếu thiếu, `[PART GUARD]` tự đệm icon rỗng `2955` (`dx=0, dy=0`); nếu thừa sẽ bị cắt cụt (gây lệch sprite!). Sau khi thêm `part`, kiểm tra log server không xuất hiện `[PART GUARD]`, và không đụng `part 2166–2171` (`1990–1991` Sprint 5, remapped từ `1896–1897`). *(Lưu ý: `1896–1904` là item live VPS — `1896–1898` Hộp VIP Day, `1899` Ngôi sao tinh tú, `1900` Ghost Rider, `1901` Capsule CT VIP, `1902` Hộp Quà Thiên Sứ, `1903` Thỏi Vàng NRJ, `1904` Giáp cấp 6; S6 `1901–1904` đã chuyển sang `1994–1997`.)*

### 4.3 Kiểm Tra An Toàn `DataEffect_*` (`data/effdata/` + `New/data/effect/x1 & x4`)
- [ ] Mọi danh hiệu/aura mới **bắt buộc tồn tại đồng thời** `data/effdata/DataEffect_<id>` **AND** `New/data/effect/x1/ImgEffect_<id>.png` **AND** `New/data/effect/x4/ImgEffect_<id>.png`.
- [ ] **BLACKLIST — TUYỆT ĐỐI KHÔNG DÙNG** (thiếu cả `x1` lẫn `x4` — đã xác minh trực tiếp trên đĩa):
  - **`501`, `1003–1026`, `1028`** (`26` file hỏng → lỗi trắng/vô hình!).
  - **`217`** (`Whis.java:35` stale fallback — không tồn tại `DataEffect_217` lẫn PNG; **dùng `230`**!).
- [ ] **Cảnh báo `x4`-only (thiếu `x1`, lỗi trên J2ME zoom thấp):** **`226`** *(badge KOL)*, **`256`** *(badge Mẹ Rồng)*, **`280–284`**, **`1027`**.
- [ ] **Cảnh báo `ImgEffect_x1` mồ côi (không có `DataEffect_*`):** **`34, 38, 42–46, 100–109`**.
- [ ] **Dải an toàn đã xác nhận `de=True, x1=True, x4=True` cho S6–S9:** `230` (`#19`), `231–237` (S6), `238–239, 241, 244` (S7), `245` (S8), `246, 248, 249, 252, 254` (Spec `05_`), và `201–202, 204–210, 212–214` (Aura Radar).

### 4.4 Kiểm Tra Trần `readUnsignedByte()` (`<= 255`)
- [ ] `DataGame.java:220` (`MAP_TEMPLATES.length`), `:224` (`NPC_TEMPLATES.size()`), `:234` (`MOB_TEMPLATES.size()`) đều ghi 1 byte (`writeByte`) → **CẤM vượt `255`!**
- [ ] Xác minh cả Unity (`Controller.cs`, `f21f3f3a6`) và J2ME (`Controller.java`, `6a6a2bf6b`) đọc bằng `readUnsignedByte()` và có bounds-guard (`id >= 0 && id < arr.Length`).

### 4.5 Smoke Test Đồng Bộ Cache (`vsData / vsMap / vsItem`) & Bản Đồ
- [ ] Xác minh server đang phát đúng **`vsData=13, vsMap=5, vsSkill=1, vsItem=17, vsRes=1`** (tăng số phiên bản tương ứng mỗi lần sửa `part`/map/item và kiểm tra Client cũ tự tải lại `CMD -28 sub 6/8/10`, `CMD -87`, `CMD -67`, `CMD -66`).
- [ ] **Đồng bộ file bản đồ trước test live:**
  - Copy `data/map/tile_map_data/{193,195,196}` sang `New/data/map/tile_map_data/` *(hiện đang thiếu trên `New/`!)*.
  - Chỉ bật test `186–188` sau khi có đủ `tile_map_data/{186..188}` & `item_bg_map_data/{186..188}`.
- [ ] **Smoke test tương thích ngược `cmd 120`:**
  1. Chạy **Client cũ (`e4b0f75c3` / `6a6a2bf6b`, `capBits=0`)** → vào Map `197`, mở BP, chạy `60s`: xác nhận **0 gói `sub 4/5/6/7` gửi xuống**, `0` exception socket, `Player.log` `0` lỗi.
  2. Chạy **Client mới (`capBits = 0x0F`)** → xác nhận `sub 4` khớp % Oxy & `buffTtlSec` khi dùng bình `1993` và khi bay `y <= 384`; `sub 5` hiện đúng badge/toast; `sub 6` đếm ngược đúng `240s` ở tầng Boss Tháp; `sub 7` trả lời đúng HMAC trong `10s`.
  3. Kiểm tra xóa RMS cache (`NRitem*`, `NRdataVersion`, `x*Small*`) rồi đăng nhập lại từ đầu → không dính retry loop `8883` hay màn đen `GameCanvas.loadBG`.

### 4.6 Guard RAM Thấp Cho J2ME (`TraThuTuoiTho.jar` `1,852.2 KB`)
- [ ] Không nạp/cache sprite `x4` trên J2ME; luôn ưu tiên **`x1`** (`zoomLevel = 1`).
- [ ] **Tắt mặc định** `Afterimage` (Option `255`) và animation toast (`sub 5` chỉ vẽ chấm đỏ + số nguyên `bpClaimableTotal`).
- [ ] Dùng mảng nguyên thủy cố định (0 `new byte[]` / `new String()` mỗi frame trong `paint()`), luôn đóng `msg.cleanup()` trong `finally`.
- [ ] Giữ **`MessageCollector.java` partial-read guard** (`6a6a2bf6b`) và giới hạn cache `SmallImage` LRU (evict khi vượt ngưỡng heap MIDP); không bật `CAP_HEARTBEAT` (`0x08`) nếu chưa kiểm tra bộ nhớ thực thi `MiniHmacSha256`.
