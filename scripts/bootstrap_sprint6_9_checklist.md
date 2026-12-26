# Fresh DB Bootstrap Runbook (Sprint 6–9 + Custom Auras + Hygiene)

Concise operator checklist to bootstrap a **fresh** MySQL 8.0+ / MariaDB 10.6+ database from `sql/nro_dev_latest.sql` so all **61 Sprint 6–9 tables**, **24+ performance indexes**, **custom 3-layer auras (`#41..#50`)**, and **`player_aura_prefs`** apply cleanly in one shot.

> **Windows PowerShell Encoding Rule:** Never pipe SQL through `Get-Content | mysql` (PowerShell 5.1 mangles UTF-8 Vietnamese text). Always use `cmd /c "mysql ... < file.sql"` or `mysql --execute="SOURCE ...;"`.

## Prerequisites

- Database engine: MySQL 8.0+ or MariaDB 10.6+
- Default schema charset: `utf8mb4` / `utf8mb4_unicode_ci`
- Create target database first (skip if Docker already created it):

```powershell
cmd /c "mysql -h 127.0.0.1 -P 3306 -u root -p -e ""CREATE DATABASE IF NOT EXISTS nro CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"""
```

## Exact Import Order

| Step | File | Purpose |
|---:|---|---|
| 0 | `sql/nro_dev_latest.sql` | Base schema & game data dump |
| 1 | `scripts/phase0_db_repair.sql` | Phase 0 arbitrage fixes & pre-Sprint 6 hygiene |
| 2 | `scripts/sprint1_db_patch.sql` | Dr. Myuu NPC (maps 20, 166) |
| 3 | `scripts/sprint2_db_patch.sql` | Sprint 2 patch |
| 4 | `scripts/sprint3_db_patch.sql` | Sprint 3 patch |
| 5 | `scripts/sprint4_main_tasks.sql` | Main tasks NV 29–35 + sentinel 36 |
| 6 | `scripts/sprint4a_preflight_patch.sql` | Sprint 4A pre-flight patch |
| 7 | `scripts/sprint4a_costumes_iconnew.sql` | 24 IconNew costumes |
| 8 | `scripts/sprint4a1_da_cap_10.sql` | Upgrade stone +10 (item 1960) |
| 9 | `scripts/sprint4b_maps_193_197_200.sql` | Maps 193, 197, 200 & endgame mobs |
| 10 | `scripts/sprint5_expansion_all.sql` | Restores 26 Sprint 5 items (1990, 1991, 1993, 1930–1932, 1940–1959) + maps 195/196 |
| 11 | `scripts/sprint6_tower_battlepass.sql` | **16 tables** (Inbox, Battle Pass, Tower, Retention) + `web_event_state` |
| 12 | `scripts/sprint7_clanwar_codex.sql` | **13 tables** (Clan War, Guild Boss, Codex, World Boss, Trivia) |
| 13 | `scripts/sprint7b_event_engine_v2.sql` | **8 tables** (Event Engine 2.0) |
| 14 | `scripts/sprint8_rebirth_pet2.sql` | **4 tables** (Black Market, Ascension CS1–5, Pet 2.0) |
| 15 | `scripts/sprint9_perf_newbie_monetize.sql` | **20 tables** + **24 perf indexes** + `intrinsic` dedup/PK + Main tasks 36–45 |
| 16 | `scripts/add_10_custom_auras_285_294.sql` | Custom auras `DataEffect #285..#294` (`data_badges #41..#50`) |
| 17 | `scripts/sprint_audit_db_hygiene_2026.sql` | `player_aura_prefs` table + missing hot indexes (`shop_ky_gui`, `account.is_admin`) |

*(Optional: run `scripts/enable_all_features_and_giap6_icon.sql` only when you intentionally want all 34 Sprint 6–9 feature flags turned ON and `#1904` Giáp tập luyện cấp 6 icon `29321` synced; default from Sprint 6–9 scripts is `false` for safe rollout.)*

## Sprint #2 Deploy Update (VPS Pull + Idempotent SQL Order)

### 1. Pull Latest `main` & `web`

```powershell
# Windows VPS
cd C:\Users\Administrator\Desktop\MANAGERGAME
git pull origin main
git -C web pull origin web
ant -f . clean jar
```

```bash
# Linux VPS / Docker host
git pull origin main
git -C web pull origin web
```

### 2. Safe Idempotent SQL Import Order (Existing/Bootstrapped DB)

Apply in this exact order using `cmd /c "mysql --default-character-set=utf8mb4 ... < file.sql"` (never pipe through PowerShell `Get-Content`):

| Step | File | Status / Purpose |
|---:|---|---|
| 1 | `scripts/enable_all_features_and_giap6_icon.sql` | Upserts `#1904` Giáp tập luyện cấp 6 (icon `29321` `x1..x4`), enables all 34 `FEATURE_*` flags + `MAX_ACTIVE_MAIN_TASK = 45` |
| 2 | `scripts/forum_seed_posts.sql` | Base forum seed posts (Post `#101` updated with safe Markdown links) |
| 3 | `scripts/posts_136_140_complete_guides_illustrated.sql` | Illustrated encyclopedia guides `#136–#140` (Newbie Roadmap, Boss Atlas, Equipment/SKH, Porata BT1–BT4, Pet 2.0/PvP/CS/Aura) |
| 4 | `scripts/post_123_maps_bosses_guide.sql` | Legacy guide `#123` (Maps 193/197/200 & Bosses — polished/illustrated) |
| 5 | `scripts/post_131_big_update_features_guide.sql` | Legacy guide `#131` (Big Update 16 activities — polished/illustrated) |
| 6 | `scripts/post_132_giap_tap_luyen_cap_6.sql` | Guide `#132` (Giáp tập luyện cấp 6 — cleaned & aligned) |
| 7 | `scripts/post_133_thap_vo_tan_boss_the_gioi_bang_chien.sql` | Guide `#133` (Endless Tower, World Boss, Clan War — polished/illustrated) |
| 8 | `scripts/post_134_chuyen_sinh_detu2_codex.sql` | Guide `#134` (Ascension CS1–CS5, Pet 2.0, Codex — polished/illustrated) |
| 9 *(draft)* | `scripts/post_135_mega_audit_aura3_update.sql` | **HIDDEN draft (`trangthai = 1`)** — Mega audit & 3-layer aura changelog (publish only when approved: `UPDATE posts SET trangthai = 0, ghimbai = 1 WHERE id = 135;`) |

```powershell
$dbHost = "127.0.0.1"
$dbPort = "3306"
$dbUser = "root"
$dbName = "nro"
$repo   = "D:\Game\SRCGAME"

$sprint2Sql = @(
  "scripts\enable_all_features_and_giap6_icon.sql",
  "scripts\forum_seed_posts.sql",
  "scripts\posts_136_140_complete_guides_illustrated.sql",
  "scripts\post_123_maps_bosses_guide.sql",
  "scripts\post_131_big_update_features_guide.sql",
  "scripts\post_132_giap_tap_luyen_cap_6.sql",
  "scripts\post_133_thap_vo_tan_boss_the_gioi_bang_chien.sql",
  "scripts\post_134_chuyen_sinh_detu2_codex.sql",
  "scripts\post_135_mega_audit_aura3_update.sql" # stays trangthai=1 draft
)

foreach ($rel in $sprint2Sql) {
  $full = Join-Path $repo $rel
  Write-Host "Applying $rel ..." -ForegroundColor Cyan
  cmd /c "mysql --default-character-set=utf8mb4 -h $dbHost -P $dbPort -u $dbUser -p $dbName < ""$full"""
  if ($LASTEXITCODE -ne 0) {
    throw "FAILED on $rel (exit=$LASTEXITCODE)"
  }
}
Write-Host "Sprint #2 SQL sync complete!" -ForegroundColor Green
```

### 3. Web Assets & Interactive Calculator Notes

- **6 real-asset guide PNGs (`web/images/guides/*.png`):**
  - `guide_aura_3_layers.png`
  - `guide_boss_atlas.png`
  - `guide_combine_equipment.png`
  - `guide_dungeons_pvp_pet.png`
  - `guide_newbie_roadmap.png`
  - `guide_porata_bt1_bt4.png`
- **6-tab `web/cong-cu.php` (Sprint #2 baseline; upgraded to 7 tabs in Sprint #3 below)** (with `hashchange` deep-linking): `#dap-do`, `#porata`, `#tra-cuu`, `#giap-tap-luyen`, `#skh-aura`, `#chuyen-sinh`.
- Legacy conflicting stylesheet `web/noel/assets/css/style.css` has been removed (ensure stale copy is deleted on VPS via `git -C web pull origin web`).

### 4. Historical Verification Baseline (Stage 9H — `main @ 7ab711ad9`, `web @ 7bdcb6e`)

- **`javac 21 -source 17 -target 17`:** **640** Java files, **`0` errors**.
- **`RunCoreSelfTests`:** **`4,202/4,202 PASS` across `33/33` suites** (`FAIL=0`; Suite 33 `133/0` covering Stage 9G + 9H fixes).
- **Stage 9G (`416079abf`) + 9H (`7ab711ad9`) + 9J (`ed7959b50`) P0/P1 highlights:** `InventoryService` box dupe & `ComebackBoost` `gain +=` gold loss fix, atomic `addItemList`, `Zone`/`ShopService` preserved `pickedQty`/`itemQty`, `ClanService` races/`pendingClanCreators`, `Controller` `createChar`/`cmd 120 sub 3`/`goToGiuMa`, `ServerManager` idempotent shutdown order + `NewbieMentorService.shutdown()`/`TelemetryBiService.flushAllNow()`, `Service` daemon `LOGIC_EFFECT_SCHED` & `cFlag` bounds, plus 4-dungeon cross-clan pool locks, BDKB `#611` lock, `BlackBallWar` gold/ruby locks, `GuildBoss`/`EndlessTower` reward-loss protection, `WorldBossCoop` shield/snapshot & `ClanWar` score sync, `SuperRank` atomic entry charge, and `NgocRongNamec` offline reset.
- **`python scripts/pre_deploy_gate.py`:** **`FAIL=0 WARN=2 EXIT=0`** (`utf8_no_bom` `797/797`, `java_delimiters` `640/640`, `node_syntax` `13/13`, `php_static_brackets` `39/39`, `aura_effects_integrity` `30/30` + `120/120` PNGs `x1–x4`, `tile_map_parity` `185/185`).
- **`python scripts/verify_sql_dump_health.py`:** **`FAIL=0 WARN=2 EXIT=0`** (`scripts_sql_health` `34/34`, `draft_sql_health` `6/6`, `intrinsic_duplicates` `26/26`, `posts_splicing_quotes` PASS).

## Sprint #3 Deploy & Verification Update (`main @ 6caf4f0cd`, `web @ f8e8a17`)

### Key Changes Included After Pulling Latest `main` & `web`
- **Official Box Zalo link (`web @ aca0036`, `main @ a46847405`):** `LINK_ZALO_BOX = 'https://zalo.me/g/rtfz1ajbwu1gbmngxaqe'`; all Discord/Telegram/FB/old-Zalo user-facing links removed; `scripts/forum_seed_posts.sql:15` `"Zalo / Discord"` cleaned to `"Zalo"`.
- **5 Progressive Current-HP-% Cap Bosses (`main @ c5c2dea2b`):** `Mabu2H`, `SuperBu`, `SUPER_BOJACK`, `GoldenFrieza`, `HeeterGas` (`100%→5%`, `80%→4.3%`, `50%→3.2%`, finish floor `max(1, maxHp/300)`).
- **Power-Limit Gear Gates & 1d/15d Drop Balance (`main @ 9b27dec3c`):** 5/5 Thần Linh (`40→80B`), Hủy Diệt (`80→100B`), Thiên Sứ (`100→120B`; Đại Thiên Sứ tier 4 satisfies tier 3); `DropRateBalanceService` (`10k kills/day`: Thức ăn 4.2% x99/1d, Mảnh TS 3.1% x999/15d, SKH 3-map 0.012% / map 164 0.018%, Thần Linh 0.008%, Bí kíp 6.7%, luck reduction up to `-75%`), HP-scaled 14-boss gear drops (`20M→20%`, `400M→19%`, `≥1.92B→15%`, VPSK untouched).
- **Web 7-tab `cong-cu.php` (`#can-bang`) & guides (`web @ ec5df13`, `main @ 7769f2f5c`):** interactive 15-day drop/luck/GHSM/boss estimator, `gioi-thieu.php` `#can-bang-roi-do-ghsm`, guides `#136–#138` updated in `scripts/posts_136_140_complete_guides_illustrated.sql`.
- **Hardening Waves B–L:**
  - Wave B (`adb3ba890` + Suite 36 `7769f2f5c`): 89 files, 10 P0s across WebAdmin, Network, Shenron, PVP, GiftCode, Reward, Ascension, Bot, BigBoss, Map, Zone.
  - Wave C2 (`web @ b345baf`): 14 `web/` files, 5 P1s + 11 P2s (prod fail-closed, `events_save` preserve flags, auth DoS fix, username regex, forum like fail-closed, `safe_url`, no `unsafe-eval`, `LOCK_SH`, PRG + action rate limits, mobile `<320px`).
  - Wave D + D2 (`e0e42b202` + Suite 39 `404d50da8`): 60 files (`SummonDragon` deadlock, `ComebackBoostService`/`CodexService`, `combine/` opt-30 & bounds, `ItemTimeService`, `EventEngineV2`, `EventManager` 56 volatile flags, `Pet`, `Clan`, `doanh_trai/`, admin Swing panels, `ItemData >255` warn, `LocalManager`, `ResultSetImpl`, `Util` VN TZ, `BadgesData` `86_400_000L`, `TabShopSoHuu`/`TabShopDanhHieu` `(int)` autobox fix).
  - Wave D3 + D4 (`web @ d66bb22`, `main @ 834b83b41`, Suites 40–41): `bang-hoi.php` 3-flag gate, `noel/*.php` flag-off state, mobile CSS; `ConsignShopService` opt-30 `457`, `UseItem`, `Input`/`LuckyRound`/`Trade`, NPCs, `PlayerDAO` 16 `data_item_event` fields, `beardev`, `RewardInboxDAO`, `NPoint`, `Service` (`"part"` admin gate, `PreparedStatement` leak, `500K vàng`), `SkillService`, `Yardart`, 8 reversed null-check bosses, 0 unguarded `.event.addEventPoint(` across `src/boss/`.
  - Wave G + H (`2f911cfe5`, Suites 42–43): `Hirudegarn`, `DrDrief`, `Boss.setBom()`, `ServerManager.close()`, `Controller` rate limit, `matches/*`, `BlackBallWar` double-reward fix, phoban cleanup, `SkhPityService`↔`ItemService` deadlock, `InventoryService.handleOption210`, `ME_RONG` badge, `Zone.pickItem`, `ClanService`, `TaskService`, `NgocRongNamecService`, `Session` RST NPE, `AntiDdosGuard`.
  - Wave I + J (`a46847405`, Suites 44–45): `ToriBot`↔`OngGohan` deadlock, `ClanService` fresh `peaCopy`/`lateOnline.clanMember`, dungeons, `TransactionService`/`Trade`, `CombineService`, `ChatGlobalService`, `SubMenuService`, `scripts/forum_seed_posts.sql:15`.
  - Wave K + L (`web @ f8e8a17`, `main @ 8fc657b99`, Suite 46): `server_revoke_item` Live Bridge contract, `player_set_aura` `aura_id: 0`, `bi_test_alert`, `account_quick_balance`, `account_save` `long` gold, `WebAdminCodec.readLogs` tail scan, `BlackMarketService`, Sprint 6–9 services (`GuildBossService` `persistLock`, `AscensionService` CS5 base-stat preservation), `minigame/*`, `Client`/`Command`/`Manager` + `Manager.shutdown()`.
  - Wave M (`main @ 6caf4f0cd`): `ShopService.java:742` `pl.BoughtSkill.contains((int) is.temp.id)` autobox bug fix.

### Latest Verification Scoreboard (Sprint #3 Final Green Baseline)
- **`javac 21`:** **`641/641` files, `0 errors`**.
- **`RunCoreSelfTests`:** **`PASS=5302 FAIL=0` (46/46 suites)**.
- **`python scripts/pre_deploy_gate.py`:** **`FAIL=0 WARN=2`**.
- **`python scripts/verify_sql_dump_health.py`:** **`fail_count=0 warn_count=2`**.

### Canonical Post-ID Warning & Open FE / Infra Action Items
1. **`ItemData` `writeByte` → `writeShort` upgrade:** needed so option `#255` (*Dư ảnh cấp #*, 256 rows `0..255`) syncs to clients.
2. **Coordinated Java + Web + DB plaintext → bcrypt password migration:** passwords are kept plaintext for existing game login compatibility until all 3 layers migrate together.
3. **`VipMilestoneService.autoPickupUntilMs` DB schema persistence:** currently in-memory and lost on server restart.
4. **Canonical SQL post-ID import order:** post IDs **`109`, `111`, `116`, `123`** appear in multiple historical SQL scripts — always import `scripts/forum_seed_posts.sql` and dedicated guide scripts in the exact order listed above so older rows do not overwrite newer guides (`#136–#140` / `#123` / `#131–#134`).

## One-Shot Windows PowerShell Execution

```powershell
$dbHost = "127.0.0.1"
$dbPort = "3306"
$dbUser = "root"
$dbName = "nro"
$repo   = "D:\Game\SRCGAME"

$sqlFiles = @(
  "sql\nro_dev_latest.sql",
  "scripts\phase0_db_repair.sql",
  "scripts\sprint1_db_patch.sql",
  "scripts\sprint2_db_patch.sql",
  "scripts\sprint3_db_patch.sql",
  "scripts\sprint4_main_tasks.sql",
  "scripts\sprint4a_preflight_patch.sql",
  "scripts\sprint4a_costumes_iconnew.sql",
  "scripts\sprint4a1_da_cap_10.sql",
  "scripts\sprint4b_maps_193_197_200.sql",
  "scripts\sprint5_expansion_all.sql",
  "scripts\sprint6_tower_battlepass.sql",
  "scripts\sprint7_clanwar_codex.sql",
  "scripts\sprint7b_event_engine_v2.sql",
  "scripts\sprint8_rebirth_pet2.sql",
  "scripts\sprint9_perf_newbie_monetize.sql",
  "scripts\add_10_custom_auras_285_294.sql",
  "scripts\sprint_audit_db_hygiene_2026.sql"
)

foreach ($rel in $sqlFiles) {
  $full = Join-Path $repo $rel
  Write-Host "Applying $rel ..." -ForegroundColor Cyan
  cmd /c "mysql --default-character-set=utf8mb4 -h $dbHost -P $dbPort -u $dbUser -p $dbName < ""$full"""
  if ($LASTEXITCODE -ne 0) {
    throw "FAILED on $rel (exit=$LASTEXITCODE)"
  }
}
Write-Host "Bootstrap complete!" -ForegroundColor Green
```

*(Tip: use a `~/.my.cnf` or `MYSQL_PWD` env var if you do not want a password prompt per file, or feed a single wrapper `.sql` using `SOURCE` statements via `mysql --default-character-set=utf8mb4 -e "SOURCE ..."`.)*

## Docker / Linux VPS Equivalent

```bash
DB_CONTAINER=nro-mysql
DB_USER=root
DB_PASS='CHANGE_ME'
DB_NAME=nro

for f in \
  sql/nro_dev_latest.sql \
  scripts/phase0_db_repair.sql \
  scripts/sprint1_db_patch.sql \
  scripts/sprint2_db_patch.sql \
  scripts/sprint3_db_patch.sql \
  scripts/sprint4_main_tasks.sql \
  scripts/sprint4a_preflight_patch.sql \
  scripts/sprint4a_costumes_iconnew.sql \
  scripts/sprint4a1_da_cap_10.sql \
  scripts/sprint4b_maps_193_197_200.sql \
  scripts/sprint5_expansion_all.sql \
  scripts/sprint6_tower_battlepass.sql \
  scripts/sprint7_clanwar_codex.sql \
  scripts/sprint7b_event_engine_v2.sql \
  scripts/sprint8_rebirth_pet2.sql \
  scripts/sprint9_perf_newbie_monetize.sql \
  scripts/add_10_custom_auras_285_294.sql \
  scripts/sprint_audit_db_hygiene_2026.sql
do
  echo "Applying $f ..."
  docker exec -i "$DB_CONTAINER" mysql --default-character-set=utf8mb4 -u"$DB_USER" -p"$DB_PASS" "$DB_NAME" < "$f"
done
```

## Post-Bootstrap Verification

```powershell
# 1. Confirm SQL repository health (expect FAIL=0)
python scripts\verify_sql_dump_health.py

# 2. Confirm player_aura_prefs, custom auras #41-#50, intrinsic dedup, and indexes
cmd /c "mysql --default-character-set=utf8mb4 -h 127.0.0.1 -P 3306 -u root -p nro -e ""SHOW TABLES LIKE 'player_aura_prefs'; SELECT COUNT(*) AS aura_badges FROM data_badges WHERE id BETWEEN 41 AND 50; SELECT COUNT(*) AS intrinsic_rows, COUNT(DISTINCT id) AS intrinsic_ids FROM intrinsic; SELECT TABLE_NAME, INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS cols FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('player','account','shop_ky_gui','posts','history_transaction','super_rank') GROUP BY TABLE_NAME, INDEX_NAME ORDER BY TABLE_NAME, INDEX_NAME;"""
```

Expected highlights:
- `player_aura_prefs` table exists (`8` columns, `ENGINE=InnoDB`, `utf8mb4_unicode_ci`)
- `aura_badges = 10` (`#41..#50`)
- `intrinsic_rows = 26`, `intrinsic_ids = 26`
- All **61** Sprint 6–9 tables created (16 + 13 + 8 + 4 + 20)
- All **24** Sprint 9 indexes + `idx_kygui_player_id`, `idx_kygui_tab`, `idx_account_is_admin` present

## Opt-In Maintenance (Scheduled Window Only)

Uncomment Sections 3 & 4 in `scripts/sprint_audit_db_hygiene_2026.sql` **only** after taking a backup:
1. Convert 5 legacy-charset tables (`data_badges`, `giftcode`, `notify`, `task_badges_template`, `shop_ky_gui`) to `utf8mb4_unicode_ci`.
2. Backup (`item_shop_orphan_backup_20261226`) and optionally delete 26 orphan `item_shop` rows (`tab_id IN (24, 26)`).
