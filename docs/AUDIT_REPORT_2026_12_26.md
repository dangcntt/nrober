# Engineering Audit & Changelog Report — 2026-12-26 (Waves 1–21)

Complete engineering summary of all **27 commits** across **`main`** (**19 commits**, `dc7bc20dd..HEAD`) and **`web`** (**8 commits**, `88a686e..d180419`), covering the 3-layer wingless aura overhaul, Santa wardrobe, dynamic combat/boss auras (including late-joiner sync), `/hao-quang.php` showcase + Home/Guide CTAs + 320px mobile fix, full P0/P1/P2 security, concurrency, economy, event, arena, boss & dungeon hardening across Waves 1–21, **2,564-assertion** regression self-tests (Suites 1–24), and deploy gates.

---

## 1. Complete Commit Inventory — Waves 1–21 (`main` & `web`)

### `main` Repo (`dc7bc20dd` → `HEAD`, 19 commits)

| Wave / Scope | Commit | Diff Stat | Summary |
|---|---|---:|---|
| Art (Aura Redesign) | `dc7bc20dd` | 10 files (`+55/-55`) | `art(aura): redesign #289 phoenix & #292 archangel as wingless pointed flame arches` |
| Wave 2 (Deep Audit) | `6322c5d45` | 35 files (`+691/-318`) | `fix: Wave 2 deep audit — NPoint/Skill overflows, DB/thread leaks, net DoS, Zone races & Boss Top-3` |
| Wave 3 (Aura Prefs & QoL) | `ce2af0d12` | 9 files (`+847/-57`) | `feat: Wave 3 — player_aura_prefs, dynamic combat/pet/top3 aura & QoL cmds (checkset/bosstime/unstuck)` |
| Wave 4 (Tests & Hygiene) | `49c0c1ead` | 4 files (`+1242/-0`) | `test(db): Wave 4 — 481-assertion RunCoreSelfTests, PHP/aura deploy gate & DB hygiene SQL` |
| Art (Edge Clamp) | `af2db57dd` | 24 files (`0/0`, PNGs) | `art(aura): clamp 1px cell borders on x1-x3 back sheets (120/120 edge=0)` |
| Wave 5B (Security & Locks) | `4b4c491d6` | 30 files (`+1182/-643`) | `fix: Wave 5B — close #360 security/lock bugs & #361 Sprint 6-9 P0/P1 findings` |
| Wave 6 (Tests & Gate) | `751e24457` | 4 files (`+709/-105`) | `test(docs): Wave 6 — 661-assertion RunCoreSelfTests, hardened gate, post_likes SQL & FE docs` |
| Wave 7 (Combine/Clan/Task/Event) | `43b525187` | 42 files (`+1579/-968`) | `fix: Wave 7 — close 14 P0/P1 Combine, Clan, Task & Event exploits/bugs` |
| Wave 9 (Auth/Pay/Matches/NPC/Boss) | `13756f585` | 74 files (`+2422/-1260`) | `fix: Wave 9 — close P0 auth bypass, payment race, ThachDau/LuckyRound/Shenron/BT4/boss/NPC bugs` |
| Wave 10 (Cross-file & Tests) | `0ea43f494` | 10 files (`+1000/-71`) | `chore(wave10): cross-file fixes, SQL post 135 draft, audit report & 14-suite regression tests (795 pass)` |
| Wave 11 (Bot/Map/Data/Player) | `a8e5f54d6` | 23 files (`+1144/-602`) | `fix(wave11): harden Bot, Map, Data, LocalManager, TopCDRD & Player/Badges (23 files)` |
| Wave 12 (Shop/Consign/Managers) | `820c3ed79` | 33 files (`+1200/-703`) | `fix(wave12): close all shop/consign dupes, AntiLogin, GiftCode expiry, thread leaks & manager races (33 files)` |
| Wave 14 (13 P0s & Suites 15–17) | `706009178` | 28 files (`+2677/-1207`) | `fix(wave14): close 13 P0s in Inventory/Skill/Service/Social/Server/Net + sec-review-w712 polish + Suites 15-17 (1459 pass)` |
| Wave 16 (Trade/Mini/NPC/Mob/CDRD) | `89c68bd35` | 41 files (`+2870/-1266`) | `fix(wave16): harden Trade/Minigames/NPC/Mob/BigBoss/CDRD + W14 polish + Suites 18-19 (1699 pass)` |
| Wave 17 (Dungeons/BBW/SR/PS1) | `0acb57e79` | 29 files (`+1582/-311`) | `fix(wave17): harden dungeons/BlackBallWar/SuperRankDAO/ps1 + sec-review-w16 polish + Suites 20-21 (2147 pass)` |
| Wave 18 (Misc/Docs/Suite 22) | `a99a59210` | 7 files (`+650/-124`) | `chore(wave18): ServerManager manual ClanWar guard, root secret scan, portable aura gen, docs sync & Suite 22 (2331 pass)` |
| Wave 19 (Boss/Arena/Aura Sync) | `468a4d6dc` | 12 files (`+140/-36`) | `fix(wave19): DeathOrAlive bet dupe, boss 3-layer aura sync to late joiners, WMAT leak, GoldenFrieza/SieuBoHung daemons & BadgesTask` |
| Wave 20 (Suite 23 & Report Sync) | `01f3c8560` | 3 files (`+445/-14`) | `test(docs): Wave 20 — Suite 23 (2465 pass) & final Waves 1-19 report sync` |
| Wave 21 (NPC/Event/Admin & Suite 24) | *(this commit)* | 9 files | `fix(wave21): harden Whis/ChiChi/BaHatMit/EventEngineV2/XeNuocMia/WebAdminApiHandler + Suite 24 (2564 pass)` |

### `web` Repo (`88a686e` → `d180419`, 8 commits)

| Wave / Scope | Commit | Diff Stat | Summary |
|---|---|---:|---|
| Web (Aura Showcase & Perf) | `88a686e` | 13 files (`+1242/-62`) | `feat(web): add hao-quang.php showcase, admin aura swatches, perf cache & P1 security fixes` |
| Web (Wave 5B Parity) | `ac5665c` | 11 files (`+741/-253`) | `fix(web): Wave 5B — VN timezone, DB post_likes, retention parity, BP claim-all & BI fixes` |
| Web (Dead XSS & Guild Boss) | `8647060` | 5 files (`+210/-954`) | `fix(web): delete dead XSS JS, handle auth 23000 race & add Guild Boss card on bang-hoi.php` |
| Web (Wave 9 Admin Safety) | `84b9df2` | 2 files (`+114/-61`) | `fix(web): Wave 9 — prevent RAM/DB desync, clamp balance & validate item IDs <= 32767` |
| Web (Aura Showcase CTAs) | `706e7bc` | 2 files (`+52/-0`) | `feat(web): add 3-layer wingless aura showcase CTA on home & guide pages` |
| Web (Core Hardening) | `3648d0c` | 12 files (`+744/-313`) | `fix(web): prod secret fail-closed, redirects, events cache, wheel lock, ref tracking & admin tx safety` |
| Web (Wave 17 Polish) | `e37ed8b` | 3 files (`+70/-28`) | `fix(web): APP_ENV secret load order, bridge delete counts & flock finally safety` |
| Web (Wave 19 Mobile CSS) | `d180419` | 1 file (`+2/-2`) | `fix(web): prevent 320px mobile overflow on hao-quang.php grids` |

---

## 2. Summary of P0 / P1 / P2 Categories Closed (Waves 1–17)

### A. 3-Layer Wingless Aura System, Wardrobe, Web Showcase & Boss Phases
- **Asset Layers:** Ground ring `#305–#314` (16F rotating, Z-layer 0) → Back flame `#285–#294` (Z-layer 0, `120/120` sheets `global_edge_max == 0`) → Front lightning `#295–#304` (Z-layer 1), `150/150` SHA-256 parity (`data/` ↔ `New/data/`).
- **Wingless Redesigns:** `#289` (*Phượng Hoàng Lửa*) and `#292` (*Thiên Sứ Thánh Quang*) redesigned as sharp pointed flame arches (**0 wings**); inline preview refreshed.
- **Persistence & Dynamic Triggers:** `player_aura_prefs` (`PlayerAuraPrefsDAO`), Santa wardrobe, Mix & Match, Huyết Chiến `<30% HP` surge (`#293`, clears `>=35%`), Top 1–3 Siêu Hạng royal fallback (`#294 / #285 / #287`), Pet aura sync, 9 Boss Phase 3-layer auras, and `Boss.broadcastTopDamageSummary()`.
- **Web Portal CTAs:** `/hao-quang.php` live showcase + Admin `#auraSwatchGrid` / `#auraOnlineQuickPick` + new 3-layer wingless aura showcase CTA cards on `trang-chu.php` and `gioi-thieu.php` (`706e7bc`).
- **Portability:** `scripts/generate_10_auras_285_294.py` now reads `NRO_AURA_ARTIFACT_DIR` with default `ROOT / "scratch" / "auras_285_294"` instead of a hardcoded user/conversation path.

### B. P0 / P1 / P2 Security, Economy, Concurrency & Gameplay Categories Closed
- **Auth, Privileges & Secrets (`main` + `web`):** Enforced `player.isAdmin()` gates (`SubMenuService`, `NpcFactory`, `Input`); removed hardcoded prod `JAVA_BRIDGE_SECRET` default in `web/config/config.php` (fail-closed + load `config.secret.php` before `APP_ENV`); safe redirect allowlist, secondary login rate limits, `ban = 0` check on password change, dead XSS JS removal, and SQLSTATE `23000` race handling.
- **Economy, Inventory, Shop & Consign Dupes:** Closed dupes/races across `ShopService`, `ConsignShopService` (including `addThoiVangChunked` partial-merge rollback near `100M`), `Trade` (`MAX_TRADE_SLOTS=20`, `MAX_ITEM_QUANTITY_SPLIT=9999`, self-trade rejection, canonical `first.inventory -> second.inventory` locks, `cancelTrade()` outside locks), `TransactionService`, `Input` (`subvnd`/`refundVnd` locked on `session`, `CHANGE_NAME_BY_ITEM`, `DISSOLUTION_CLAN`), `UseItem` (14 box/capsule branches + `openCSKB` re-fetch), `InventoryService` (throw/move/remove guards), `LuckyRound`, and `WebAdminGameOps` / `api_data.php` / `api_ops.php` (TX safety, `<= 32767` item IDs, bridge delete counts).
- **GiftCode & BlackBallWar Exploits:** Atomic SQL `UPDATE giftcode SET count_left = count_left - 1 WHERE id = ? AND count_left > 0` + `rollbackGiftCodeInDb()` + `GiftCodeService` full `itemsBag` snapshot rollback on error; **`BlackBallWarService` (P0)** added `default: return;` in `xHPKI`/`xDame` switches (preventing free `x127` tampered packet buff + int overflow) and clamped HP/MP via `long`.
- **Minigames, Matches & SuperRank History:** Snapshotted & reset `ChonAiDay_{Gem,Gold}` bets atomically inside `synchronized (this)` + synchronized `LyTieuNuong` updates; `ConSoMayMan{Gem,Gold}` fixed `max=99`/even generator, `roundLock -> player.inventory`, partial-merge `457` rollback, bounded `CopyOnWriteArrayList` (`MAX_HISTORY_RESULTS=50`); **`SuperRankDAO`** fixed `historyList.add(history)` (eliminating guaranteed `ClassCastException` on reads); hardened `ThachDau`/`PVP`/`DeathOrAliveArena`/`WorldMartialArtsTournament`/`The23rdMartialArtCongress`/`SuperRank`.
- **Dungeons & World Events (Wave 17):** `WorldBossCoopService` (`lastScheduledRunDate` once/window + CAS shield-break broadcast), `EndlessTowerService` (`reservedZoneKeys` + `activeByPlayer.get(memberId) == inst` warp guard), `GiaiCuuMiNuongService` (`synchronized (clan)` around check+charge+allocate+open), `NgocRongNamecService` (sync `gI()`, bounds & null checks), `GuildBossService` (respawn on stage change), `ClanWarService` (lock `round`, `manualOpen`/`endsAtMs`), `MajinBuuService`/`SuperDivineWaterService` (null NPC guards + `mpMax` fix), `DestronGas`/`RedRibbonHQ`/`SnakeWay`/`TreasureUnderSea` (`synchronized (clan)` + `timesPerDayKGHD >= 3` cap), `TrainingService` (`synchronized (player.inventory)` + `!player.isDie()`).
- **Bot, Map, Mob, Data, Net & Managers (Waves 11–16):** Hardened `Bot*` (7 files), `Map`/`MapService`/`ItemMap`/`NpcManager`, `DataGame`/`ItemData`/`LocalManager`/`ResultSetImpl` (`Asia/Ho_Chi_Minh` JDBC), `Manager`/`Maintenance`/`AutoMaintenance`/`ServerNotify`/`ChatGlobalService`/`FriendAndEnemyService`, `SkillService` (`TU_SAT` token guard + executor failure cleanup), `Mob`/`MobPoint`/`MobEffectSkill`/`MobMe`, `BigBoss*` (9 files), `CDRD` (`SAIBAMEN`/`NADIC`/`CADICH`), `MagicTree`/`DuaHauEgg`/`MabuEgg`/`NpcFactory`, `AntiLogin` (both packages), `Network`/`QueueHandler`/`AntiDdosGuard`/`Session`/`Message`, and `Top*`/`PVPManager`/`ShenronEventManager`/`SuperRankManager`.
- **Web Perf & Operational Hardening:** 20s TTL `events_live.php` file cache + `$allowDdl=false`, `GET_LOCK('nro_wheel_main_cap', 5)` on Lucky Wheel, `flock` double-checked `rankings.php` cache, `try/finally` `flock` cleanup in `web_ddos_update_rules()`, `?ref=` referral tracking, `post_likes` atomic table, and `scripts/vps_ddos_hardening.ps1` (`#Requires -RunAsAdministrator`, IPv6 rules excluding `::1`, `$LASTEXITCODE` checks).

---

## 3. Latest QA Verification Snapshot (Wave 21 Final Green Baseline)

Verified after Wave 21 (`main`) & `d180419` (`web`) + Suite 24:
- **Java Compile (JDK 21 `-encoding UTF-8 -source 17 -target 17`):** `EXIT=0`, **`errors=0`**, **`warnings=0`** (**640 files**).
- **`RunCoreSelfTests`:** **`RESULT: PASS=2564 FAIL=0`** (Suites 1–24 ALL PASS: `115/301/33/27/12/81/22/24/40/6/36/20/38/40/143/89/432/154/86/322/126/184/134/99`).
- **`python scripts/pre_deploy_gate.py`:** **`FAIL=0 WARN=2 EXIT=0`** (`utf8_no_bom` 795/795, `java_delimiters` 640/640, `node_syntax` 13/13 JS, `php_static_brackets` 38/38 PHP, `aura_effects_integrity` 30/30 `DataEffect_285..314` + **120/120** `ImgEffect` PNGs `x1–x4` with `global_edge_max == 0`, **150/150** SHA-256 `New/` parity, `tile_map_parity` 185/185, `hardcoded_secrets` 9 WARN hits across 697 files incl. root deploy configs).
- **`python scripts/verify_sql_dump_health.py`:** **`FAIL=0 WARN=2 EXIT=0`** (`scripts_sql_health` 33/33, `draft_sql_health` 6/6, 0 errors/warnings).

---

## 4. Operator & Docker/VPS Follow-Up Notes (from `#468`)

1. **Docker `data/icon` mount (`[P1] docker-compose.yml:67`):** Currently mounts `./data/icon:/var/www/data/icon:ro`, which does NOT exist in the working tree (icons live under `New/data/icon`), causing Docker to create an empty dir and `nro-web` to serve 0 item icons. Update to `./New/data/icon:/var/www/data/icon:ro` (or sync `data/icon`) before deploying via Docker.
2. **Docker/VPS secret rotation (`[P1] docker-compose.yml:14,42,61`, `Config.docker.properties:21,31,33`, `config.docker.php:13,38,45`):** Rotate all committed default/weak secrets (`nro123456`, `NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4`, `CHANGE_ME_PROD_WEBHOOK_SECRET`), restrict `webadmin.bridge.host` as appropriate, and inject DB/bridge secrets via env (fail fast in prod; note `nro-server` mounts static `Config.docker.properties:ro` so changing `.env` `MARIADB_ROOT_PASSWORD` alone breaks server DB login).
3. **Minor non-blocking follow-ups (`#468`/`#475`):** *(Done in `a99a59210`: `pre_deploy_gate.py` root-config secret scan & `ServerManager.java:194` manual-round guard!)* Remaining: widen `total_bars TINYINT UNSIGNED` if `WorldBossCoopService` ever exceeds 255 bars; persist `EndlessTowerService` prev-week max floors if required across restarts; run `php -l` in CI/Docker.
4. **DB Import:** Apply `scripts/sprint_audit_db_hygiene_2026.sql` (`player_aura_prefs`, `post_likes`, hot indexes) and import **`scripts/post_135_mega_audit_aura3_update.sql`** (**`trangthai = 1` HIDDEN draft**).
   - To publish post #135: `UPDATE posts SET trangthai = 0, ghimbai = 1 WHERE id = 135;`
5. **1-Line VPS Deploy Command:**
   ```powershell
   cd C:\Users\Administrator\Desktop\MANAGERGAME; git pull origin main; git -C web pull origin web; ant -f . clean jar
   ```
6. Players should relog once after maintenance to refresh the redesigned `#289`/`#292` and 3-layer ring sprite caches.
