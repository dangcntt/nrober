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

*(Optional: run `scripts/enable_all_features_and_giap6_icon.sql` only when you intentionally want Sprint 6–9 feature flags turned ON; default from Sprint 6–9 scripts is `false` for safe rollout.)*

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
