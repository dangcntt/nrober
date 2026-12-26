# Engineering Audit & Changelog Report — 2026-12-26 (Waves 1–9)

Concise summary of all **12 commits** across **`main`** (9 commits) and **`web`** (3 commits), covering the 3-layer aura overhaul, Santa wardrobe, dynamic combat/boss auras, new `/hao-quang.php` showcase, P0/P1 security & exploit remediations, regression self-tests, and deploy gates.

---

## 1. Commit Inventory (`main` & `web`)

| Wave / Scope | Repo | Commit | Diff Stat | Summary |
|---|---|---|---:|---|
| Art (Aura Redesign) | `main` | `dc7bc20dd` | 10 files (`+55/-55`) | Redesigned `#289` (Phượng Hoàng Lửa) & `#292` (Thiên Sứ Thánh Quang) as wingless pointed flame arches across `x1–x4`, generator & studio mockup. |
| Wave 2 (Deep Audit) | `main` | `6322c5d45` | 35 files (`+691/-318`) | Fixed `NPoint`/`SkillService` overflows, DB/thread leaks (`PlayerDAO`, `ShopDAO`, `SuperRankDAO`, `HistoryTransactionDAO`, `beardev`), network DoS bounds (`Collector`, `Sender`, `Session`, `MessageSendCollect`, `Network`), `Zone`/`ChangeMapService`/dungeon races, and added Boss Top-3 damage summary. |
| Wave 3 (Aura Prefs & QoL) | `main` | `ce2af0d12` | 9 files (`+847/-57`) | Added `PlayerAuraPrefsDAO` (`player_aura_prefs`), Santa 3-layer Aura Wardrobe (`MENU_AURA_*`), Huyết Chiến `<30% HP` surge (`#293`), Pet aura sync, Top 1–3 Siêu Hạng royal aura, and `PlayerQoLService` chat commands (`checkset`, `bosstime`, `unstuck`, `helpme`). |
| Wave 4 (Tests & Hygiene) | `main` | `49c0c1ead` | 4 files (`+1242/-0`) | Added `RunCoreSelfTests.java` (initial **481 assertions**), `pre_deploy_gate.py`, `sprint_audit_db_hygiene_2026.sql` (`player_aura_prefs` + hot indexes), and `bootstrap_sprint6_9_checklist.md`. |
| Art (Edge Clamp) | `main` | `af2db57dd` | 24 files (binary PNGs) | Clamped 1px cell borders on `x1–x3` back sheets (`120/120` `ImgEffect` sheets at `edge=0`). |
| Wave 5B (Security & Locks) | `main` | `4b4c491d6` | 30 files (`+1182/-643`) | Closed security/lock bugs & Sprint 6–9 P0/P1 findings across `Boss`, `Mob`, `PlayerAuraPrefsDAO`, `RewardInboxDAO`, `TelemetryBiService`, `WebAdminApiHandler`, `AscensionService`, `BattlePassService`, `BlackMarketService`, `CodexService`, `CraftingBatchService`, `DailyRetentionService`, `EndlessTowerService`, `PetEvolutionService`, `PlayerQoLService`, `WorldBossCoopService`, etc. |
| Wave 6 (Tests & Gate) | `main` | `751e24457` | 4 files (`+709/-105`) | Expanded `RunCoreSelfTests.java` to **661 assertions** (Suites 1–10), hardened `pre_deploy_gate.py`, updated `sprint_audit_db_hygiene_2026.sql` (`post_likes`), and synced `docs/FE_CLIENT_UNITY_PLAN.md`. |
| Wave 7 (Combine/Clan/Task/Event) | `main` | `43b525187` | 42 files (`+1579/-968`) | Closed 14 P0/P1 exploits & bugs across 30 `src/combine/*` files (BT4, Thiên Sứ, Pha Lê, Chuyển Hóa, Giáp Cấp 6, etc.), `Clan`/`ClanMessage`/`ClanService` (invite TTL `pendingInvites`, `clanDonate` ordered locks, `phongPho` leader-only & cap, offline kicks, `close()` persistence), `TaskService`/`BadgesTaskService`/`ClanTask`/`SideTask`, and `Event`/`EventManager`/`NoiBanh`/`VuaHung`/`XeNuocMia`. |
| Wave 9 (Auth/Payment/Matches/NPC/Boss) | `main` | `13756f585` | 74 files (`+2422/-1260`) | Closed P0 admin auth bypass (`SubMenuService`, `NpcFactory`, `Input`), payment/inventory races, `ThachDau`/`PVP`/`DeathOrAliveArena`/`WorldMartialArtsTournament`/`The23rdMartialArtCongress`/`SuperRank` bugs, `LuckyRound` count/long overflow, `SummonDragon` state/wish races, `ItemService`/`UseItem`/`EffectSkillService`/`PlayerService` (removed hardcoded July 5 VIP wipe)/`IntrinsicService`/`FlagBagService`/`BuyBackService`, `WebAdminApiHandler`/`WebAdminCodec`/`WebAdminGameOps`, 18 Boss classes, and 26 NPC classes. |
| Web (Aura Showcase & Perf) | `web` | `88a686e` | 13 files (`+1242/-62`) | Added `hao-quang.php` interactive 3-layer aura showcase, Admin aura swatches (`admin.js`, `admin/index.php`), file-backed rankings cache (`includes/rankings.php`), portal nav link, and P1 security fixes (`.htaccess`, `config.php`, `bai-viet.php`, `ho-chieu.php`, `retention.php`, `matkhau/index.php`). |
| Web (Wave 5B Parity) | `web` | `ac5665c` | 11 files (`+741/-253`) | Standardized `Asia/Ho_Chi_Minh` timezone, DB-backed `post_likes`, retention parity, Battle Pass `bp_claim_all` with `FOR UPDATE` locking & `bp_claim_ledger`, rankings & `admin/api_bi.php` BI fixes. |
| Web (Wave 9 Admin Safety) | `web` | `84b9df2` | 2 files (`+114/-61`) | Prevented RAM/DB desync in `admin/api_data.php` & `admin/api_ops.php`, clamped balance updates, enforced `FOR UPDATE`, and validated item IDs `<= 32767` (Java `short` range). |

*(Note: Follow-up web cleanup commit `8647060` also landed on `web` to remove 3 dead legacy JS files containing 7 DOM XSS sinks, catch SQLSTATE `23000` in `includes/auth.php`, and add `ESCAPE '!'` + Guild Boss card on `bang-hoi.php`.)*

---

## 2. Key Technical Highlights

### A. 3-Layer Aura System, Wardrobe & Boss Phases
- **Asset Layers:** Ground ring `#305–#314` (16F rotating, Z-layer 0) → Back flame `#285–#294` (Z-layer 0, `120/120` sheets `edge=0`) → Front lightning `#295–#304` (Z-layer 1).
- **Wingless Redesigns:** `#289` (Phượng Hoàng Lửa) and `#292` (Thiên Sứ Thánh Quang) redesigned as sharp pointed flame arches.
- **Persistence:** `player_aura_prefs` table via `PlayerAuraPrefsDAO` stores custom presets, Mix-and-Match ring/back/front overrides, `hideEquipAura`, `petAuraSync`, and `dynamicCombatAura`.
- **Dynamic Triggers:**
  - *Huyết Chiến:* activates `#293` (ring `#313`, front `#303`) when `HP < 30%`; clears when `HP >= 35%`.
  - *Top 1–3 Siêu Hạng Royal Fallback:* Top 1 → `#294`, Top 2 → `#285`, Top 3 → `#287`.
  - *Pet Sync:* mirrors master's resolved 3 layers onto active pet when `petAuraSync` is enabled.
- **Boss Phase 3-Layer Auras (9 bosses):**
  - `SieuBoHung` (`#291 → #287 → #286`)
  - `Cooler` (`#288 → #286`)
  - `GoldenFrieza` (`#287 → #289`)
  - `Cumber` (`#290 → #293`)
  - `CellMax` (`#289 → #293`)
  - `BrolySuperBoss` (`#291 / #287 / #291 → #286`)
  - `GogetaUIEgoBoss` (`#285 → #294`)
  - `VegitoUltraEgoBoss` (`#288 → #286`)
  - `UltimateHearts` (`#290 → #292`)
- **Boss Top-3 Damage:** `Boss.broadcastTopDamageSummary()` announces top 3 damage dealers in the zone on boss defeat.

### B. Security, Concurrency & Economy Integrity
- **Auth & Privilege Gates:** Enforced `player.isAdmin()` on `BAN`/`BUFF_PET`/`FIND_PLAYER`/`MENU_ADMIN`; validated WebAdmin payloads, masked secrets, and enforced `<= 32767` item IDs.
- **Inventory & Currency Locking:** Added ordered `synchronized (player.inventory)` locks (by `player.id` for two-player transfers/trades/donations), `long` arithmetic to prevent overflow, `LIMIT_GOLD` / `Integer.MAX_VALUE` clamping, and `addItemBag` return checks prior to consuming materials.
- **Thread & Collection Safety:** Replaced unsafe mutations on shared lists/maps with `CopyOnWriteArrayList`, `ConcurrentHashMap`, `AtomicBoolean`, and `AtomicInteger`; stopped instance `SuperRank.shutdown()` from killing the shared static `threadPool`.
- **Network & DB Hygiene:** Tightened packet/session bounds, added `msg.cleanup()` in `finally` blocks, closed leaked DB resources, removed hardcoded July 5 VIP wipe in `PlayerService.dailyLogin`, and replaced profanity in `Input.java` MBV prompts.
- **Web Hardening:** VN timezone normalization (`Asia/Ho_Chi_Minh`), `FOR UPDATE` locks on Battle Pass claims/unlocks, DB-backed `post_likes`, rankings cache, and dead-XSS JS cleanup.

---

## 3. Verification Snapshot (QA Runner)

Latest verified green baseline after Wave 9:
- **Java Compile (JDK 21 `-encoding UTF-8 -source 17 -target 17`):** `EXIT=0`, `errors=0`, `warnings=0` (**640 files**).
- **`RunCoreSelfTests`:** **`RESULT: PASS=661 FAIL=0`** (Suites 1–10: `115/301/33/27/12/81/22/24/40/6`).
- **`python scripts/pre_deploy_gate.py`:** `FAIL=0 WARN=2 EXIT=0` (`utf8_no_bom` 794/794, `java_delimiters` 640/640, `node_syntax` 13/13 JS, `php_static_brackets` 38/38 PHP, `aura_effects_integrity` 30/30 `DataEffect_285..314` + 120/120 `ImgEffect` PNGs x1–x4 `New/` parity, `tile_map_parity` 185/185).
- **`python scripts/verify_sql_dump_health.py`:** `FAIL=0 WARN=2 EXIT=0` (`scripts_sql_health` 32/32, 0 errors/warnings — re-verify after adding `post_135_mega_audit_aura3_update.sql`).

---

## 4. Operator Deploy Notes

1. Import DB hygiene SQL (`scripts/sprint_audit_db_hygiene_2026.sql`) if not yet applied on target environment (`player_aura_prefs`, `post_likes`, hot indexes).
2. Import **`scripts/post_135_mega_audit_aura3_update.sql`** — inserted with **`trangthai = 1` (HIDDEN draft)** for admin review.
   - To publish: `UPDATE posts SET trangthai = 0, ghimbai = 1 WHERE id = 135;`
3. Deploy updated Java server JAR + `data/effect/x1..x4/ImgEffect_285..314.png` + `web/` repo (`>= 84b9df2`).
4. Players should relog once after maintenance to refresh the redesigned `#289`/`#292` and 3-layer ring sprite caches.
