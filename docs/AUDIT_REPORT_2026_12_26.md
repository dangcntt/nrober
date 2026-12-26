# Engineering Audit & Changelog Report — 2026-12-26 (Sprint #1 Waves 1–21, Sprint #2 Stage 1–9J & Sprint #3 Balance & Hardening Waves B–L)

Complete engineering summary of all **67 commits** across **`main`** (**45 commits**: 19 Sprint #1 `dc7bc20dd..8e242b706` + 15 Sprint #2 `f2379704c..27878290d` + 11 Sprint #3 `c5c2dea2b..6caf4f0cd`) and **`web`** (**22 commits**: 8 Sprint #1 `88a686e..d180419` + 9 Sprint #2 `6b02c55..653cd33` + 5 Sprint #3 `aca0036..f8e8a17`), covering the 3-layer wingless aura overhaul, Santa wardrobe, dynamic combat/boss auras, calm warm-parchment web redesign, 6 real-asset guide infographics, 7-tab `cong-cu.php` (`#can-bang`), official Box Zalo consolidation, 5 progressive HP-cap bosses, power-limit gear gates & 1d/15d drop balance, full P0/P1/P2 economy/combat/NPC/DAO/WebAdmin/security hardening across Waves B–M, **5,302-assertion** regression self-tests (**46/46 suites**), and deploy gates.

---

## 1. Complete Commit Inventory (`main` & `web`)

### Sprint #1 — `main` Repo (`dc7bc20dd` → `8e242b706`, 19 commits)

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
| Wave 21 (NPC/Event/Admin & Suite 24) | `8e242b706` | 9 files (`+818/-253`) | `fix(wave21): harden Whis/ChiChi/BaHatMit/EventEngineV2/XeNuocMia/WebAdminApiHandler + Suite 24 (2564 pass)` |

### Sprint #2 — `main` Repo (`f2379704c` → `27878290d`, 15 commits)

| Stage / Scope | Commit | Diff Stat | Summary |
|---|---|---:|---|
| S2 (BT4, Tasks, Dungeons, `#1904`) | `f2379704c` | 44 files (`+633/-395`) | `fix(s2): wire BT4 fusion/stats, BaHatMit cancel, Hole 8 50%, tasks/Mentor/ClanWar/BDKB/Porunga/SuperRank/dungeons/#1904 SQL` |
| S3 (Guides `#136–140` & Suites 25–26) | `62f3722de` | 5 files (`+2710/-71`) | `feat(s3): 6 real-asset guide PNG generator, illustrated guides #136-140, cleaned #132/#135 & Suites 25-26 (2754 pass)` |
| S4 (QoL Cmds & Review Fixes) | `73cd9be7b` | 13 files (`+463/-72`) | `feat(s4): huongdan/dapdo/bongtai QoL cmds & fix review-s2-all Java findings (12 files)` |
| S5 (Mentor, BossID, THD, DeathBeam) | `4f8010c21` | 20 files (`+528/-87`) | `feat(s5): wire Mentor System hooks & #1982 token, fix BossID collisions, THD clamps, DeathBeam drops & REST_24_H` |
| S6 (24 Major Bosses & Suites 27–28) | `b60009c43` | 40 files (`+949/-160`) | `feat(s6): Boss THD/NRNM/leaderboard helpers on 24 major bosses, SoiHecQuyn1 refs, loop hoists & Suites 27-28 (3372 pass)` |
| S7 (Legacy Guide Posts Polish) | `33e75ba8c` | 4 files (`+85/-54`) | `docs(s7): illustrate and polish legacy guide posts #123, #131, #133, #134` |
| S8 (Mentor/NPoint & 20+ Bosses) | `abdcd6970` | 41 files (`+659/-245`) | `fix(s8): harden Mentor cache, NPoint clamps, Whis/SuperRank/BlackFide & wire 20 DoanhTrai/GCMN/Event bosses` |
| S9A (Trade/Consign/Mentor & Suite 31) | `5defb8d54` | 12 files (`+1609/-288`) | `fix(s9): patch P0 Trade/Consign exploits, NPoint underflow, Mentor per-player epoch & Suites 27-31 (3875 pass)` |
| S9D (Combat, 35 NPCs, Shop, DAO) | `843bee720` | 65 files (`+4872/-3332`) | `fix(s9d): patch 9 P0s & P1s across Combat/Skills, 35 NPCs, Shop/UseItem/Combine & DAOs` |
| S9E (Deadlock, Hitbox, ToriBot & Suite 32) | `7f6b71eec` | 6 files (`+597/-13`) | `fix(s9e): resolve AB-BA clan deadlock, beam Y-hitbox floor, ToriBot pre-check & add Suite 32 (4069 pass)` |
| S9G (Inventory, Clan, Controller, Shutdown, Service) | `416079abf` | 5 files (`+1039/-467`) | `fix(s9g): patch Inventory box dupe & atomic addItemList, Clan races, Controller auth, ServerManager shutdown & Service thread leak` |
| S9H (ComebackBoost, Qty, goToGiuMa & Suite 33) | `7ab711ad9` | 8 files (`+535/-17`) | `fix(s9h): patch ComebackBoost gold overwrite, preserve currency qty, goToGiuMa flag, pendingClanCreators & Suite 33 (4202 pass)` |
| S9I (Docs Sync & Runbook) | `6a3ea2f94` | 3 files (`+170/-14`) | `docs(s9h): sync Sprint #1-#2 commit tables, SQL import order, 6 guide PNGs & 4202/4202 PASS scoreboard` |
| S9J (Dungeons, GuildBoss, EndlessTower & PvP) | `ed7959b50` | 19 files (`+863/-396`) | `fix(s9j): add dungeon pool locks, BDKB/BlackBallWar locks, GuildBoss/EndlessTower reward safety & SuperRank entry charge` |
| S10 (Audit & Runbook Sync) | `27878290d` | 2 files (`+5/-2`) | `docs(s10): record Stage 9J (ed7959b50) and web 653cd33 in final audit & runbook` |

### Sprint #3 — `main` Repo (`c5c2dea2b` → `6caf4f0cd`, 11 commits)

| Wave / Scope | Commit | Diff Stat | Summary |
|---|---|---:|---|
| Progressive HP-Cap Bosses & Suite 34 | `c5c2dea2b` | 7 files (`+206/-14`) | `feat(boss): progressive current-HP-% damage cap on 5 non-quest hunting bosses & Suite 34` |
| Power Gates, 1d/15d Balance & Suite 35 | `9b27dec3c` | 23 files (`+682/-99`) | `feat(balance): power-limit gear gates, 15d drop balance with luck reduction, HP-scaled 20%->15% boss gear drops & Suite 35 (4409 pass)` |
| Wave B (10 P0s across Core/Net/Zone) | `adb3ba890` | 89 files (`+2816/-1421`) | `fix(s3b): patch 10 P0s across WebAdmin, Network, Shenron, PVP, GiftCode, Reward, Ascension, Bot, BigBoss, Map & Zone` |
| Suite 36 & Balance Guides `#136–#138` | `7769f2f5c` | 2 files (`+537/-2`) | `test(s3b): add Suite 36 (4557 pass) & sync balance notes in guides #136-#138` |
| Wave D + D2 (Core/Panel/Utils & Suites 37–38) | `e0e42b202` | 60 files (`+1861/-594`) | `fix(s3d): resolve Wave D/D2 P0-P2 bugs across SummonDragon, combine, core, panel, utils & Suites 37-38 (4629 pass)` |
| Suite 39 (Wave D2 Lockdown) | `404d50da8` | 1 file (`+345/-0`) | `test(s3d2): add Suite 39 locking down Wave D2 panel, data, utils, badges, shop & scripts (4706 pass)` |
| Wave D3 + D4 (Consign/NPC/DAO/Boss & Suites 40–41) | `834b83b41` | 123 files (`+3373/-1488`) | `fix(s3e): resolve Wave D3/D4 P0-P2 bugs across ConsignShop, UseItem, Input, NPC, DAO, NPoint, Service, Boss & Suites 40-41 (4839 pass)` |
| Wave G + H (Boss/PhoBan/Pity/Clan & Suites 42–43) | `2f911cfe5` | 47 files (`+3325/-1099`) | `fix(s3gh): resolve Wave G/H P0-P2 bugs across Boss, Matches, PhoBan, Pity, Inventory, Clan, Task, Zone & Suites 42-43 (4939 pass)` |
| Wave I + J (Dungeons/Trade/Combine & Suites 44–45) | `a46847405` | 20 files (`+1297/-393`) | `fix(s3ij): resolve Wave I/J P0-P2 bugs across ToriBot/OngGohan, Dungeons, Trade, Combine, ClanService & Suites 44-45 (5236 pass)` |
| Wave K + L (WebAdmin/S6–9/Mini/Core & Suite 46) | `8fc657b99` | 26 files (`+2391/-754`) | `fix(s3kl): resolve Wave K/L P0-P2 bugs across WebAdmin, Sprint 6-9 svcs, Minigames, Client/Command/Manager & Suite 46 (5301 pass)` |
| Wave M (`ShopService` autobox fix) | `6caf4f0cd` | 2 files (`+6/-1`) | `fix(shop): cast short is.temp.id to (int) in BoughtSkill.contains & Suite 46 (5302 pass)` |

### Sprint #1 — `web` Repo (`88a686e` → `d180419`, 8 commits)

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

### Sprint #2 — `web` Repo (`6b02c55` → `653cd33`, 9 commits)

| Stage / Scope | Commit | Diff Stat | Summary |
|---|---|---:|---|
| Web (Calm Redesign & Forum UX) | `6b02c55` | 7 files (`+1021/-592`) | `feat(web): calm event/forum redesign, natural .fx-code pills, inline guide images, TOC, callouts & 1-click GiftCode copy` |
| Web (6 Guide PNGs & Hub) | `6d07188` | 8 files (`+139/-2`) | `feat(web): add 6 real-asset guide infographics & illustrated encyclopedia hub on gioi-thieu/trang-chu` |
| Web (Parchment UI & 320px) | `2616365` | 8 files (`+80/-48`) | `style(web): unify calm warm-parchment UI & 320px responsive grids across 8 portal pages` |
| Web (`cong-cu.php` Tabs 1–4) | `f26f330` | 4 files (`+1670/-3`) | `feat(web): ship interactive cong-cu.php calculator, code-span placeholder fix & Thien Su wording` |
| Web (Cross-links & Admin Mobile) | `57be8d2` | 4 files (`+61/-27`) | `feat(web): cross-link cong-cu.php tabs & polish admin mobile layout (>=320px)` |
| Web (`cong-cu.php` Tabs 5–6) | `9fe8eb1` | 1 file (`+668/-5`) | `feat(web): add SKH/Aura (Tab 5) and Rebirth/Pet 2.0 (Tab 6) to cong-cu.php` |
| Web (Cross-link Tabs 5–6) | `67d6a8a` | 3 files (`+63/-4`) | `feat(web): cross-link cong-cu.php SKH/Aura & Rebirth/Pet 2.0 tabs` |
| Web (S9 Polish & Safe Links) | `7bdcb6e` | 8 files (`+147/-122`) | `fix(web): callout bullets, safe links, nested lists, mobile overflow, hashchange & remove conflicting style.css` |
| Web (429 Viewport Meta) | `653cd33` | 1 file (`+1/-1`) | `fix(web): add viewport meta to 429 rate-limit page` |

### Sprint #3 — `web` Repo (`aca0036` → `f8e8a17`, 5 commits)

| Wave / Scope | Commit | Diff Stat | Summary |
|---|---|---:|---|
| Web (Official Box Zalo Link) | `aca0036` | 1 file (`+2/-16`) | `feat(web): set official Box Zalo link & remove Discord/Telegram/other social links` |
| Web (7th Tab `#can-bang` & Docs) | `ec5df13` | 2 files (`+422/-4`) | `feat(web): add 7th balance calculator tab (#can-bang) & GHSM/drop docs` |
| Web (Wave C2 Security & Mobile UX) | `b345baf` | 14 files (`+304/-118`) | `fix(web): resolve 5 P1 + 11 P2 security, rate-limit, PRG & mobile UX findings` |
| Web (Wave D3 Flag Gates & `<320px`) | `d66bb22` | 5 files (`+214/-116`) | `fix(web): gate bang-hoi & Noel pages when flags off and fix <320px mobile overflow` |
| Web (Wave K Bridge Contract Align) | `f8e8a17` | 3 files (`+32/-7`) | `fix(web): align server_revoke_item player_ids, aura_id=0 mix mode, bi_test_alert & add_tongnap bridge contract` |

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

## 3. Sprint #2 Summary — Stage 1–9H Fixes (`main @ 7ab711ad9`, `web @ 7bdcb6e`)

### A. Web Calm Redesign, 6 Guide PNGs, 6-Tab Calculator & Security (`6b02c55..7bdcb6e`)
- **Calm warm-parchment redesign (`6b02c55`, `2616365`, `57be8d2`, `7bdcb6e`):** unified 8 portal pages, removed noisy `.fx-code` pill overuse, added inline guide images, TOC, 1-click GiftCode copy, and `>=320px` responsive grids (fixed bare `minmax(...)` overflow in `nro-redesign.css`, `hao-quang.php`, `matkhau/index.php`; added `.snowman-arena { overflow: hidden }` & `.slider-row { flex-wrap: wrap }`; deleted conflicting unused `web/noel/assets/css/style.css`).
- **Forum parser & XSS safety (`web/includes/forum_service.php`, `scripts/forum_seed_posts.sql`):** added `forum_is_safe_link_url()` (strictly allowing `http://`, `https://`, or single-slash `/...`; blocking `javascript:`, `data:`, `//`), `FXCODE_` → `FXLINK_` stash ordering with `forum_format_emphasis()`, 1-level nested unordered lists in top-level & callout blocks (`> [!WARN]`/`[!TIP]`/`[!REWARD]`), and cleaned Post `#101` Markdown links. Removed `DB_NAME` / SQL hint leak from `web/trang-chu.php` DB error alert.
- **6 real-asset guide PNGs (`web/images/guides/*.png`) & Encyclopedia Hub (`6d07188`, `62f3722de`, `33e75ba8c`):** generated `guide_aura_3_layers.png`, `guide_boss_atlas.png`, `guide_combine_equipment.png`, `guide_dungeons_pvp_pet.png`, `guide_newbie_roadmap.png`, `guide_porata_bt1_bt4.png`; published illustrated `#136–#140` and polished `#123/#131/#132/#133/#134` (`#135` kept as draft `trangthai=1`).
- **6-tab `web/cong-cu.php` (`f26f330`, `9fe8eb1`, `67d6a8a`, `7bdcb6e`):** `#dap-do`, `#porata`, `#tra-cuu`, `#giap-tap-luyen`, `#skh-aura`, `#chuyen-sinh` with `hashchange` deep-linking and cross-links.

### B. Mechanics, Tasks, Bosses, Mentor & QoL (`f2379704c..abdcd6970`)
- **BT4/Porata & Upgrade/Combine (`f2379704c`, `73cd9be7b`):** wired BT4 (`#1930` / `HOP_THE_PORATA4=11`) fusion & stats, `BaHatMit` cancel cleanup, Hole 8 50% rate, `ChuyenHoaTrangBi`/`CuongHoaLoSaoPhaLe`/`LamPhepNhapDa`/`NangCapBongTai*`/`NangChiSoBongTai*`, and `#1904` Giáp 6 SQL (`enable_all_features_and_giap6_icon.sql`).
- **Tasks 0–35 & QoL Commands (`f2379704c`, `73cd9be7b`):** hardened `TaskService`, `ConstTask`, `BoMong`, `DrDrief`, `OngGohan`, `AchievementService`, `GuildBossService`, `ClanWarService`, `BDKB`/`RedRibbonHQ`/`DestronGas`/`SnakeWay`/`TreasureUnderSea`, `SummonDragonNamek` (Porunga), `SuperRank`/`DeathOrAliveArena`; added `huongdan`, `dapdo`, `bongtai` commands in `PlayerQoLService.java`.
- **Mentor System & Major Boss Wiring (`4f8010c21`, `b60009c43`, `abdcd6970`, `5defb8d54`):** wired Mentor hooks & `#1982` token, replaced global `cacheEpoch` with per-player `playerCacheEpochs`/`epochSeq`, enforced `flushMentorWeeklyBuffer(true)` on claims, retained logout open-cooldown (60s sweep), resolved `BossID` collisions, added THD clamps, DeathBeam drops & `REST_24_H`, wired THD/NRNM/leaderboard helpers onto **24 major bosses** (`b60009c43`), and wired **20 DoanhTrai/GCMN/Event bosses** (`abdcd6970`).

### C. P0/P1/P2 Economy, Combat, NPC & DAO Hardening (`5defb8d54`, `843bee720`, `7f6b71eec`, `416079abf`, `7ab711ad9`)
- **Trade & Consign (`5defb8d54`):** closed **P0 Trade option-laundering / `+10` dupe** (`copyBagSnapshot`, `areItemOptionsEqual`, direct `optionTemplate` ref copy avoiding `IndexOutOfBoundsException`, `copyTradeSnapshot` before `addItemList`, swapped bag-full error, `acceptTrade` lock gate, `TransactionService` mutual checks & `kickIfLoggedOut` on accept); closed **P0 Consign `save()` race / DB resurrection** (`saveLock` + monotonic `saveVersion`/`lastSavedVersion` transactional commit), multi-stack `ThoiVangDebit` + overflow clamp, pre-debit validation & gem overflow guard.
- **Combat, Skills & Bosses (`5defb8d54`, `843bee720`, `7f6b71eec`):** `NPoint.subDameInjureWithDeff` underflow fix (`Long.MIN_VALUE`) & `int percentXDame`; ignored client `dx/dy` for type-4 AoE spoof in `SkillService`; `NewSkill` `_yObjTaget` clamped to **`[60..150]`** (prevents spoof & same-Y misses after `7f6b71eec`); fixed **permanent `anTroi` lock** (`lastTimeAnTroi`/`timeAnTroi`, `removeUseTroi` on dispose/overwrite, cleared on die); QCKK/Laze min charge (`3500`/`2500`) + `IdentityHashMap` dedup; Mafuba 1/50 death+close; `releaseCooldownSkill(..., boolean refillMp)`; `actualDamage` for `hutHPMP`; `volatile bossStatus`, `SuperBu` locked `isDie() || bossStatus == DIE`, `NguyetThan`/`NhatThan` `#1304` check before `breakShield`.
- **35 NPCs (`843bee720`, `7f6b71eec`):** closed **P0 `QuyLaoKame` KOL dupe** (`synchronized (player.inventory)` + snapshot rollback + `questsMap` null guard); fixed **`GiuMaDauBo` AB-BA deadlock** (`clan -> player.inventory` lock order in `7f6b71eec`) & **infinite boss spawn** (`WeakReference` + daily cap under `clan`); removed `GhiDanh` shared `menuselect` field; `ToriBot.BuyVip` pre-check & `newPurchaseCount = 0`; hardened `BaHatMit`, `Karin`, `GokuSSJ2`, `ThanVuTru`, `MrPoPo`, `ThuongDe`, `Whis`, `Tapion`, `Calick`, `Dende`, `NpcFactory` (`RUONG_GO`/`case 671`), and 8 event/exchange NPCs.
- **Shop, UseItem & Combine (`843bee720`, `7f6b71eec`):** fixed **Sprint 2B gold wipe** in `SprintItemUseService` (`Inventory.LIMIT_GOLD` instead of `2_000_000_000L` + rollback); locked **8 VIP/capsule box openers** in `UseItem` (`openRuongGo`, `#1758–1760`, `#460`, `1503 || 1504`); locked **`LuckyRound`** (`getItemSideBoxLuckyRound`); blocked **`type_sell` free-item** exploits (`default: return false` in `subMoneyByItemShop*`, filtered invalid `typeSell` in `openShopType0`/`openShopDanhHieu`); cached `clan` in `ShopService` against disband TOCTOU NPE (`7f6b71eec`); hardened `combine/*` (`CheTaoCuonSachCu`, `DoiSachTuyetKy`, `NangCapVatPham`, `NangGiapCap6` + 5 `createNewItem` combines, `ChuyenHoaTrangBi` option dedup).
- **DAOs (`843bee720`, `7f6b71eec`):** fixed **`data_item_time` `12..29` index shift** (exact 1:1 alignment `[12..17, 26..29]` between `beardev.java` & `PlayerDAO.java`), `masterDoesNotAttack`, `conduongrandoc`, `items_box_lucky_round` `createTime`, safe `plHp`/`plMp` fallback on corrupt/short `data_point` (`7f6b71eec`), `PlayerDAO` inventory save lock, `ShopDAO` null tab guard, `SuperRankDAO` `LIMIT_GOLD`, and `RewardInboxDAO` `[RECONCILE-CRITICAL]`.
- **Stage 9G & 9H Deep Hardening (`416079abf`, `7ab711ad9`):** patched `InventoryService` box dupe & `ComebackBoost` `gain +=` gold loss fix, atomic `addItemList`; preserved `pickedQty`/`itemQty` in `Zone`/`ShopService`; fixed `ClanService` races & `pendingClanCreators`; hardened `Controller` (`createChar`, `cmd 120 sub 3`, `goToGiuMa` flag); enforced `ServerManager` idempotent shutdown order + `NewbieMentorService.shutdown()`/`TelemetryBiService.flushAllNow()`; switched `Service` `LOGIC_EFFECT_SCHED` to daemon & added `cFlag` bounds; added **Suite 33 (`133/0`)**.

---

## 4. Sprint #3 Summary — Zalo, Balance & Hardening Waves B–M (`main @ 6caf4f0cd`, `web @ f8e8a17`)

### A. Community Channel Consolidation & Web Balance Calculator
- **Official Box Zalo link (`web @ aca0036`, `main @ a46847405`):** pinned `LINK_ZALO_BOX` to `https://zalo.me/g/rtfz1ajbwu1gbmngxaqe`; removed all user-facing Discord/Telegram/FB/old-Zalo links; cleaned `scripts/forum_seed_posts.sql:15` from `"Zalo / Discord"` to `"Zalo"`.
- **Web 7-tab `cong-cu.php` (`#can-bang`) & guides (`web @ ec5df13`, `main @ 7769f2f5c`):** added interactive 15-day drop/luck/GHSM/boss estimator tab (`#can-bang`), added `gioi-thieu.php` `#can-bang-roi-do-ghsm` documentation section, and synced balance notes into illustrated guides **`#136–#138`** (`scripts/posts_136_140_complete_guides_illustrated.sql`).

### B. Progressive Boss HP Caps, Power-Limit Gear Gates & Drop Balance
- **5 Progressive Current-HP-% Cap Bosses (`main @ c5c2dea2b`, Suite 34):** `Mabu2H`, `SuperBu`, `SUPER_BOJACK`, `GoldenFrieza`, and `HeeterGas` enforce progressive current-HP-% damage caps (`100%→5%`, `80%→4.3%`, `50%→3.2%`, finish floor `max(1, maxHp/300)`).
- **Power-Limit Gear Gates & 1d/15d Drop Balance (`main @ 9b27dec3c`, Suite 35):**
  - **5/5 gear gates:** Thần Linh (`40→80B`), Hủy Diệt (`80→100B`), Thiên Sứ (`100→120B`; Đại Thiên Sứ tier 4 satisfies tier 3).
  - **`src/services/DropRateBalanceService.java` (`10k kills/day` baseline):** Thức ăn `4.2%` (`x99/1d`), Mảnh TS `3.1%` (`x999/15d`), SKH 3-map `0.012%` / map `164` `0.018%`, Thần Linh `0.008%`, Bí kíp `6.7%`, with luck reduction up to **`-75%`**.
  - **HP-scaled boss gear drops across 14 bosses:** `20M→20%`, `400M→19%`, `≥1.92B→15%` (VPSK drops untouched).

### C. Sprint #3 Hardening Waves (B, C2, D/D2, D3, D4, G/H, I/J, K/L)
- **Wave B (`adb3ba890` + Suite 36 `7769f2f5c`):** 89 files, **10 P0s** closed across WebAdmin, Network, Shenron, PVP, GiftCode, Reward, Ascension, Bot, BigBoss, Map, and Zone.
- **Wave C2 (`web @ b345baf`):** 14 `web/` files, **5 P1s + 11 P2s** (prod fail-closed, `events_save` preserve flags, auth DoS fix, username regex, forum like fail-closed, `safe_url`, no `unsafe-eval`, `LOCK_SH`, PRG + action rate limits, mobile `<320px`).
- **Wave D + D2 (`e0e42b202` + Suite 39 `404d50da8`):** 60 files — `SummonDragon` AB-BA deadlock, `ComebackBoostService`/`CodexService` sentinel `true`, `combine/` opt-30 & bounds, `ItemTimeService`, `EventEngineV2`, `EventManager` 56 `volatile` flags, `Pet`, `Clan`, `doanh_trai/`, `PanelTheme`/`PlayersView`/`AccountsView` strict parsing & `JPasswordField`, `ItemData` `>255` warn, `LocalManager`, `ResultSetImpl`, `Util` VN timezone, `BadgesData` `86_400_000L`, `TabShopSoHuu`/`TabShopDanhHieu` `(int)` autobox fix.
- **Wave D3 (`web @ d66bb22`, `main @ 834b83b41`):** `web/` `bang-hoi.php` 3-flag gate, `noel/*.php` flag-off state, `<320px` mobile CSS; `main/` `ConsignShopService` opt-30 `457` laundering fix, `UseItem` stale-item/double-consume, `Input`/`LuckyRound`/`Trade`, `NpcFactory`/`Whis`/`ToriBot`/`MagicTree`/`LyTieuNuong`/`MabuEgg`/`Bardock`, `PlayerDAO` 16 `data_item_event` fields, `beardev`, `RewardInboxDAO`, `NPoint` (`long`, `subMP`, removed duplicate `tdTriTue4`), `Service` (`"part"` admin gate, `PreparedStatement` leak, `500K vàng`), `SkillService`.
- **Wave D4 (`834b83b41`, Suite 41):** `Yardart` infinite per-hit fix, 8 reversed null-check bosses, `ShenronEvent`, `MobEffectSkill`/`MobMe`, `Broly`/`Pocolo`/`Whis`/`SonTinh`/`ThuyTinh`/`Mabu2H`/`SuperBu`/`SieuBoHung`/`GoldenFrieza`/`LanCon`/`Cumber`/`SuperRank`/`Boss_mini/*`; **0 unguarded `.event.addEventPoint(`** remaining across `src/boss/`.
- **Wave G + H (`2f911cfe5`, Suites 42–43):** `Hirudegarn` Áo-only Thần Linh stats, `DrDrief`, `Boss.setBom()`, `ServerManager.close()`, `Controller` resource rate limit, `matches/*`, `BlackBallWar` clan double-reward fix, `RedRibbonHQ`/`SnakeWay`/`BanDoKhoBau`/`GiaiCuuMiNuong`, clan-dissolution phoban cleanup, `SkhPityService`↔`ItemService` AB-BA deadlock, `InventoryService.handleOption210` infinite loop fix, `ME_RONG` badge, `Zone.pickItem` lock, `ClanService`, `TaskService`, `NgocRongNamecService`, `Session` RST NPE, `AntiDdosGuard`.
- **Wave I + J (`a46847405`, Suites 44–45 incl. runtime stress):** `ToriBot`↔`OngGohan` AB-BA deadlock, `ClanService` fresh `peaCopy` & `lateOnline.clanMember`, `EndlessTowerService`/`SuperDivineWaterService`/`GiaiCuuMiNuongService`/`ClanWarService`/`DestronGasService`/`TrainingService`, `TransactionService`/`Trade`, `CombineService`, `ChatGlobalService`, `SubMenuService`, `scripts/forum_seed_posts.sql:15`.
- **Wave K + L (`web @ f8e8a17`, `main @ 8fc657b99`, Suite 46):** `server_revoke_item` Live Bridge contract, `player_set_aura` `aura_id: 0` mix mode, `bi_test_alert`, `account_quick_balance`, `account_save` `long` gold, `WebAdminCodec.readLogs` tail scan, `BlackMarketService` dupe/JDBC fix, `SkhPityService`/`BattlePassService`/`DailyRetentionService`/`AscensionService` (CS5 base-stat preservation)/`PetEvolutionService`/`SprintItemUseService`/`GuildBossService` (`persistLock`), `TriviaEventService`, `VipMilestoneService`, `AchievementService`, `CodexService`, `NewbieMentorService`, `TelemetryBiService`, `minigame/*`, `Client`/`Command`/`Manager` + `Manager.shutdown()`.
- **Wave M (`main @ 6caf4f0cd`):** `ShopService.java:742` fixed `pl.BoughtSkill.contains((int) is.temp.id)` (`List<Integer>` vs `short` autobox bug).

---

## 5. Latest QA Verification Snapshot (Sprint #3 Final Green Baseline)

Verified after **`main @ 6caf4f0cd`** & **`web @ f8e8a17`** (Suites 1–46):
- **Java Compile (`javac 21`):** **`641/641` files, `0 errors`** (`EXIT=0`).
- **`RunCoreSelfTests`:** **`RESULT: PASS=5302 FAIL=0`** (**46/46 suites**; Sprint #3 progression: Suite 34 `c5c2dea2b` → Suite 35 `4409` → Suite 36 `4557` → Suites 37–38 `4629` → Suite 39 `4706` → Suites 40–41 `4839` → Suites 42–43 `4939` → Suites 44–45 `5236` → Suite 46 `5302`).
- **`python scripts/pre_deploy_gate.py`:** **`FAIL=0 WARN=2`** (`EXIT=0`).
  - *Pre-existing WARNs:* `writebyte_option_ceiling` (16 sites; `0..254` protocol cap until `readShort()` upgrade), `hardcoded_secrets` (root deploy configs — rotate before prod).
- **`python scripts/verify_sql_dump_health.py`:** **`fail_count=0 warn_count=2`** (`EXIT=0`).
  - *Pre-existing WARNs:* orphan `item_shop` tabs (`{24:21, 26:5}`), dump baseline `utf8mb3` (13 tables) + 17 emoji lines.

*Previous milestone snapshot (Stage 9H, `main @ 7ab711ad9`, `web @ 7bdcb6e`): `640` Java files `0 errors`, `PASS=4202 FAIL=0` (33/33 suites).*

---

## 6. Operator, FE & Infra Follow-Up Notes

### Explicit Sprint #3 FE / Infra Action Items (4 Open Items)
1. **`ItemData` `writeByte` → `writeShort` upgrade:** upgrade protocol option count & option ID encoding across Java BE + Unity + J2ME so option **`#255`** (*Dư ảnh cấp #*, 256 rows `0..255`) syncs cleanly to clients without overflowing 1-byte `writeByte`.
2. **Coordinated plaintext → bcrypt password migration:** coordinate Java + Web + DB migration simultaneously (currently kept plaintext for existing game login compatibility).
3. **`VipMilestoneService.autoPickupUntilMs` DB persistence:** add DB schema persistence (currently held in-memory and lost on server restart).
4. **Canonical SQL post-ID import order:** document and enforce a single canonical import order because post IDs **`109`, `111`, `116`, `123`** appear in multiple historical SQL scripts.

### Docker / VPS Follow-Up Notes (from `#468`)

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
