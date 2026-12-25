# ĐẶC TẢ KIẾN TRÚC TELEMETRY NGƯỜI CHƠI, BẢNG ROLLUP BI & WEB ADMIN ANALYTICS (`20_`)

> **Trạng thái:** Bản thiết kế sẵn sàng triển khai (Zero-Overhead, Read-Only Analytics).  
> **Cờ tính năng (mặc định `false`):** `FEATURE_TELEMETRY_BI` (tương thích **Zero-Rebuild 100%** với client Unity `e4b0f75c3` & J2ME `6a6a2bf6b`).  
> **Phạm vi đối chiếu thực tế:** [02_ECONOMY_REBIRTH_PET2_SPEC.md](02_ECONOMY_REBIRTH_PET2_SPEC.md) (`S2b`), [04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md](04_WEB_LIVEOPS_BATTLEPASS_PROTOCOL_SPEC.md) (`OpsAlertNotifier`, `player_reward_inbox`), [11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md](11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md) (`PERF-01..12`), [12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md](12_NEWBIE_ONBOARDING_QUEST_FUNNEL_SPEC.md) (`0 → 15B SM` Quit Cliffs), [16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md](16_ETHICAL_MONETIZATION_VIP_GIFTING_SPEC.md) (`wallet_ledger`), `web/admin/{index.php,_guard.php,api.php}`, `sql/nro_dev_latest.sql`, và số liệu mô phỏng `#125` (`sim_results.json`).  
> **Dashboard tương tác đi kèm:** [admin_bi_telemetry_dashboard.html](../mockups/admin_bi_telemetry_dashboard.html) (7th standalone dark-obsidian & gold-amber studio, zero external CDN).

---

## MỤC LỤC
1. [Nguyên Tắc Kiến Trúc Zero-Overhead (KHÔNG Ghi DB Đồng Bộ Trong Combat)](#1-nguyên-tắc-kiến-trúc-zero-overhead-không-ghi-db-đồng-bộ-trong-combat)
2. [Thiết Kế 4 Bảng Rollup BI & Bảng Cấu Hình Cảnh Báo (MySQL 8 / MariaDB 10.6)](#2-thiết-kế-4-bảng-rollup-bi--bảng-cấu-hình-cảnh-báo-mysql-8--mariadb-106)
3. [Bộ Truy Vấn & SQL Views Chuẩn (DAU/WAU/MAU, Cohort, ARPU/ARPPU, S2b, SKH/THD, Funnel)](#3-bộ-truy-vấn--sql-views-chuẩn-dauwau-mau-cohort-arpuarppu-s2b-skhthd-funnel)
4. [Hệ Thống Cảnh Báo Churn Risk & Kinh Tế (Tích Hợp `OpsAlertNotifier`)](#4-hệ-thống-cảnh-báo-churn-risk--kinh-tế-tích-hợp-opsalertnotifier)
5. [Đặc Tả Tích Hợp Web Admin BI Tab (`web/admin/api_bi.php`)](#5-đặc-tả-tích-hợp-web-admin-bi-tab-webadminapi_biphp)
6. [Dung Lượng Lưu Trữ, Chính Sách Retention & Lộ Trình Triển Khai](#6-dung-lượng-lưu-trữ-chính-sách-retention--lộ-trình-triển-khai)

---

## 1. Nguyên Tắc Kiến Trúc Zero-Overhead (KHÔNG Ghi DB Đồng Bộ Trong Combat)

### 1.1 Bài học từ Kiểm toán Hiệu năng (`11_SERVER_PERFORMANCE_GC_MYSQL_AUDIT.md`)
Trong kiểm toán `11_`, hệ thống hiện tại đang dính **`PERF-01`** (`Mob.java:190` → `Service.java:2710` chạy `UPDATE player` đồng bộ trên mỗi đòn đánh quái vào pool HikariCP chỉ `10` kết nối) và lỗi **`rankings.php:66-109`** kéo toàn bộ bảng `player` (70 cột, 35 cột `TEXT`) vào RAM PHP để `json_decode` + `usort`.

Do đó, phân hệ Telemetry & BI **bắt buộc tuân thủ 4 rào chắn kỹ thuật cứng**:

1. **ZERO Synchronous Combat DB Writes:** Mọi luồng nóng (`Mob.injured`, `Boss.injured`, `Player.update`, `Trade`, `ConsignShopService`, `UseItem`) **CHỈ** tăng bộ đếm lock-free trong RAM (`LongAdder` trong `ConcurrentHashMap`) hoặc đẩy event nhỏ bất biến vào `ArrayBlockingQueue` có giới hạn (`capacity = 4096`, cơ chế **`offer()` — drop-oldest & tăng biến đếm `droppedEvents`** khi hàng đợi đầy). Tuyệt đối không chặn tick game để chờ JDBC.
2. **Batch Flush Bất Đồng Bộ Theo Cửa Sổ Thời Gian:** Một daemon thread duy nhất (`telemetry-flusher`, kế thừa đúng pattern `src/database/BossEndgameLogDAO.java:17-48`) gom dữ liệu RAM và ghi batch `INSERT ... ON DUPLICATE KEY UPDATE` mỗi **`60 giây`** cho `boss_activity_hourly` / bộ đếm faucet-sink ngày, và chạy job chốt sổ (`TelemetryRollupJob`) lúc **`03:15 UTC+7`** hàng ngày.
3. **100% Read-Only BI Queries Trên Bảng Rollup:** Mọi API của tab Admin BI (`web/admin/api_bi.php`) **tuyệt đối không `SELECT *` hay `ORDER BY` trên bảng `player` / `history_transaction` thô**. Mọi biểu đồ đọc trực tiếp từ 4 bảng rollup nhỏ có chỉ mục sẵn + cache JSON phía server `60s`.
4. **An Toàn Kết Nối Pool:** Giới hạn job BI dùng tối đa `1` connection tại 1 thời điểm; mọi truy vấn đi qua PDO Prepared Statements với `LIMIT` tường minh và `SET SESSION MAX_EXECUTION_TIME = 3000` (MySQL 8) / `SET STATEMENT max_statement_time = 3 FOR` (MariaDB 10.6).

### 1.2 Sơ đồ Luồng Dữ Liệu End-to-End

```mermaid
flowchart LR
    subgraph JAVA["Java Game Server (Zero Sync I/O)"]
        G1["Combat / Boss / Shop / Trade"] -->|"LongAdder.increment()<br/>~5ns lock-free"| BUF["InMemoryTelemetryBuffer<br/>ConcurrentHashMap + BoundedQueue(4096)"]
        BUF -->|"Drain batch mỗi 60s"| FL["TelemetryFlushWorker<br/>(1 Daemon Thread)"]
        JOB["TelemetryRollupJob<br/>(03:15 UTC+7 hàng ngày)"]
        ALT["BiAlertEvaluator<br/>(mỗi 5 phút)"]
    end

    subgraph DB["MySQL 8 / MariaDB 10.6 (Rollup Layer)"]
        T1[("economy_daily_snapshot")]
        T2[("player_retention_daily<br/>+ cohort_retention_summary")]
        T3[("boss_activity_hourly<br/>(từ boss_endgame_logs)")]
        T4[("feature_usage_daily")]
        T5[("bi_alert_rules<br/>+ bi_alert_history")]
        WL[("wallet_ledger (16_)")]
    end

    subgraph WEB["Web Admin (is_admin=1 + CSRF)"]
        API["web/admin/api_bi.php<br/>(Read-Only + 60s Cache)"]
        UI["Tab BI Analytics<br/>(admin_bi.js)"]
    end

    subgraph OPS["Ops Notification"]
        WH["OpsAlertNotifier (04_)<br/>Discord / Telegram"]
    end

    FL -->|"Batch UPSERT"| T1
    FL -->|"Batch UPSERT"| T3
    FL -->|"Batch UPSERT"| T4
    JOB -->|"Read/Aggregate"| T2
    JOB -->|"Read wallet_ledger"| WL
    JOB --> T1
    JOB --> T4
    ALT -->|"Check thresholds"| T1
    ALT --> T2
    ALT --> T3
    ALT --> T5
    ALT -->|"Cooldown 60s-15m"| WH
    API -->|"SELECT Prepared"| T1
    API --> T2
    API --> T3
    API --> T4
    API --> T5
    UI <-->|"GET / POST + CSRF"| API
```

### 1.3 Mẫu Bộ Đệm Lock-Free Phía Java (`InMemoryTelemetryBuffer.java`)

```java
// Thiết kế mục tiêu — đặt tại src/server/telemetry/InMemoryTelemetryBuffer.java khi triển khai Sprint 9+
// ZERO lock toàn cục, ZERO DB call trên game loop.
public final class InMemoryTelemetryBuffer {
    private static final InMemoryTelemetryBuffer INSTANCE = new InMemoryTelemetryBuffer();
    public static InMemoryTelemetryBuffer gI() { return INSTANCE; }

    // Key: "GOLD_FAUCET_MOB", "TV_SINK_PET2", "GOLD_SINK_ASCENSION", ...
    private final ConcurrentHashMap<String, LongAdder> counters = new ConcurrentHashMap<>();
    // Key: bossId -> BossBucket tạm trong giờ hiện tại
    private final ConcurrentHashMap<Integer, BossHourAccumulator> bossBuckets = new ConcurrentHashMap<>();
    // Key: featureKey -> tập account_id active (reset mỗi ngày sau flush)
    private final ConcurrentHashMap<String, Set<Integer>> featureUsers = new ConcurrentHashMap<>();
    // Đếm sự kiện bị drop nếu DB ngừng phản hồi (không bao giờ làm OOM game loop)
    private final LongAdder droppedSnapshots = new LongAdder();

    public void addFlow(String metricKey, long delta) {
        if (delta <= 0L) return;
        counters.computeIfAbsent(metricKey, k -> new LongAdder()).add(delta);
    }

    public void markFeatureUsed(String featureKey, int accountId) {
        if (accountId <= 0 || featureKey == null) return;
        featureUsers.computeIfAbsent(featureKey, k -> ConcurrentHashMap.newKeySet()).add(accountId);
    }

    // Gọi bởi TelemetryFlushWorker mỗi 60s: dùng .sumThenReset() để không mất dữ liệu giữa chừng
    public Map<String, Long> drainCounters() {
        Map<String, Long> batch = new HashMap<>();
        counters.forEach((k, adder) -> {
            long val = adder.sumThenReset();
            if (val > 0L) batch.put(k, val);
        });
        return batch;
    }
}
```

> **Lưu ý an toàn bộ nhớ (`1.500 CCU` / `10.000 DAU`):** Mỗi `Set<Integer>` trên `featureUsers` chứa tối đa ~`10.000` `Integer` (~`400 KB` per feature). Với `8–10` cờ `FEATURE_*`, tổng RAM đệm chỉ **`~4 MB`** (không đáng kể so với heap `2 GB+`). Khi `FEATURE_TELEMETRY_BI = false`, toàn bộ hook thoát ngay ở dòng đầu (`if (!EventManager.FEATURE_TELEMETRY_BI) return;`).

---

## 2. Thiết Kế 4 Bảng Rollup BI & Bảng Cấu Hình Cảnh Báo (MySQL 8 / MariaDB 10.6)

Tất cả bảng dùng **`ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci`** (khớp chuẩn `boss_endgame_logs` và `web_event_state` trong `sql/nro_dev_latest.sql:1421-1467`). Cú pháp hoàn toàn idempotent (`CREATE TABLE IF NOT EXISTS`).

> **Quy ước quy đổi thanh khoản chuẩn (`#125`):**  
> `liq_37m_gold_eq = gold_supply + (tv_457_supply * 37_000_000)`  
> Mọi chỉ số `D90/D15` tham chiếu trực tiếp **bản hiệu chỉnh `S2b_Calibrated_Target`** (`1.41x Gold / 1.87x TV / 1.34x Gem / 1.54x Liq37M`).

### 2.1 `economy_daily_snapshot` — Ảnh Chụp Cung Tiền, Faucet/Sink & Phân Vị Tài Sản

```sql
CREATE TABLE IF NOT EXISTS `economy_daily_snapshot` (
  `snap_date` DATE NOT NULL COMMENT 'Ngày chốt sổ (UTC+7)',
  `cohort` ENUM('ALL','F2P','DOLPHIN','WHALE') NOT NULL DEFAULT 'ALL',
  `active_accounts` INT UNSIGNED NOT NULL DEFAULT 0,

  -- Tổng cung lưu thông cuối ngày
  `gold_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_457_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `gem_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `ruby_supply` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `liq_37m_gold_eq` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'gold + tv_457 * 37,000,000',

  -- Faucets (Nguồn bơm vào trong ngày)
  `gold_faucet_mob` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `gold_faucet_quest` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `gold_faucet_other` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_faucet_boss` INT UNSIGNED NOT NULL DEFAULT 0,
  `tv_faucet_event` INT UNSIGNED NOT NULL DEFAULT 0,
  `tv_faucet_suspicious` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Cảnh báo P0-1/P0-4 exploit loop',
  `gem_faucet_total` INT UNSIGNED NOT NULL DEFAULT 0,

  -- Sinks (Nguồn rút khỏi lưu thông trong ngày)
  `gold_sink_combine` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Đập đồ, pha lê hóa, nâng cấp',
  `gold_sink_ascension` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Chuyển sinh CS1-CS5 (S2b)',
  `gold_sink_consign_tax` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Thuế ký gửi động 8-22%',
  `gold_sink_black_market` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_sink_pet2` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Đệ tử 2.0 (S2b: 40/100/200 TV)',
  `tv_sink_black_market` INT UNSIGNED NOT NULL DEFAULT 0,
  `tv_sink_consign_tax` INT UNSIGNED NOT NULL DEFAULT 0,
  `gem_sink_total` INT UNSIGNED NOT NULL DEFAULT 0,
  `ruby_sink_bm` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Sink hồng ngọc tại Chợ Đen',

  -- Phân phối tài sản (tính trên cohort != ALL hoặc toàn server)
  `p50_liq_37m` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `p90_liq_37m` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `p99_liq_37m` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `avg_gold_per_cap` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `avg_tv_per_cap` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `avg_gem_per_cap` DECIMAL(12,2) NOT NULL DEFAULT 0.00,

  -- Chỉ số sức khỏe lạm phát (trượt so với mốc D15 của mùa hoặc ngày N-75)
  `ratio_vs_d15_gold` DECIMAL(8,3) NULL,
  `ratio_vs_d15_tv` DECIMAL(8,3) NULL,
  `ratio_vs_d15_gem` DECIMAL(8,3) NULL,
  `ratio_vs_d15_liq37m` DECIMAL(8,3) NULL,
  `health_status` ENUM('GREEN','AMBER','RED') NOT NULL DEFAULT 'GREEN',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`snap_date`, `cohort`),
  KEY `idx_econ_health_date` (`health_status`, `snap_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 2.2 `player_retention_daily` & `cohort_retention_summary` — Theo Dõi Giữ Chân & Phễu `0 → 15B SM`

```sql
CREATE TABLE IF NOT EXISTS `player_retention_daily` (
  `activity_date` DATE NOT NULL,
  `account_id` INT NOT NULL,
  `cohort_date` DATE NOT NULL COMMENT 'Ngày tạo tài khoản (DATE(account.create_time))',
  `days_since_signup` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `payer_tier` ENUM('F2P','DOLPHIN','WHALE') NOT NULL DEFAULT 'F2P',
  `active_minutes` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `session_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `max_power_snap` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `max_task_id` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `in_clan` TINYINT(1) NOT NULL DEFAULT 0,
  `reached_15b` TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Cổng Endgame Map 193/195/196',
  `skh_thd_pieces` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0..5 món Set Thần Hủy Diệt (opt 251)',
  `newbie_day_mask` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'bit 0..6 từ newbie_7day_progress',
  `ip_hash` CHAR(64) NOT NULL DEFAULT '' COMMENT 'SHA-256 salted (không lưu IP trần)',
  PRIMARY KEY (`activity_date`, `account_id`),
  KEY `idx_ret_cohort_day` (`cohort_date`, `days_since_signup`),
  KEY `idx_ret_acc_date` (`account_id`, `activity_date`),
  KEY `idx_ret_tier_date` (`payer_tier`, `activity_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng tóm tắt siêu nhẹ cho Heatmap D1/D7/D14/D30 (Dashboard đọc < 5ms)
CREATE TABLE IF NOT EXISTS `cohort_retention_summary` (
  `cohort_date` DATE NOT NULL,
  `payer_tier` ENUM('ALL','F2P','DOLPHIN','WHALE') NOT NULL DEFAULT 'ALL',
  `cohort_size` INT UNSIGNED NOT NULL DEFAULT 0,
  `d1_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d3_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d7_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d14_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `d30_retained` INT UNSIGNED NOT NULL DEFAULT 0,
  `reached_15b_d7` INT UNSIGNED NOT NULL DEFAULT 0,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`cohort_date`, `payer_tier`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

> **Phân tầng `payer_tier` (đồng bộ `16_` Ethical VIP):**  
> - `F2P`: `tongnap = 0`  
> - `DOLPHIN`: `1 <= tongnap < 1_000_000` VND  
> - `WHALE`: `tongnap >= 1_000_000` VND  
> Mọi tính toán `tongnap` chỉ cộng giao dịch đã đối soát trong `wallet_ledger` (loại trừ `bonus`, `admin_gift`, `chargeback`).

### 2.3 `boss_activity_hourly` — Nhịp Hạ Boss Endgame & Tỉ Trọng `THD 5p`

```sql
CREATE TABLE IF NOT EXISTS `boss_activity_hourly` (
  `bucket_hour` DATETIME NOT NULL COMMENT 'Làm tròn xuống đầu giờ (YYYY-MM-DD HH:00:00)',
  `boss_id` INT NOT NULL,
  `boss_name` VARCHAR(80) NOT NULL,
  `map_id` INT NOT NULL DEFAULT -1,
  `spawns` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `avg_ttk_sec` DECIMAL(7,1) NOT NULL DEFAULT 0.0,
  `p50_ttk_sec` DECIMAL(7,1) NOT NULL DEFAULT 0.0,
  `kills_classic_a` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills_midlate_b` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills_thd_4p` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `kills_thd_5p` SMALLINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Đo độ độc quyền set 5 món',
  `rare_drops_count` SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_457_dropped` INT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`bucket_hour`, `boss_id`),
  KEY `idx_boss_hr_boss_time` (`boss_id`, `bucket_hour`),
  KEY `idx_boss_hr_time` (`bucket_hour`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

> **Liên kết sẵn có:** 4 Boss Endgame (`DarkKingFu`, `UltimateHearts`, `VegitoUltraEgoBoss`, `GogetaUIEgoBoss`) đã gọi `BossEndgameLogDAO.logKill(...)` ghi vào `boss_endgame_logs` (`sql/nro_dev_latest.sql:1455`). `TelemetryFlushWorker` chỉ cần gắn thêm 1 bộ đếm bucket giờ trong RAM (ghi `ttk_sec` và `thd_pieces_killer` tại thời điểm chết), **không** thêm query đồng bộ nào.

### 2.4 `feature_usage_daily` — Đo Lường Hiệu Quả Từng Cờ `FEATURE_*`

```sql
CREATE TABLE IF NOT EXISTS `feature_usage_daily` (
  `stat_date` DATE NOT NULL,
  `feature_key` VARCHAR(64) NOT NULL COMMENT 'VD: FEATURE_BATTLE_PASS, FEATURE_BLACK_MARKET, ...',
  `is_enabled` TINYINT(1) NOT NULL DEFAULT 0,
  `dau_eligible` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Số DAU đủ điều kiện dùng tính năng',
  `dau_users` INT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Số DAU thực tế tương tác >= 1 lần',
  `adoption_pct` DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  `tx_count` INT UNSIGNED NOT NULL DEFAULT 0,
  `gold_sunk` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  `tv_sunk` INT UNSIGNED NOT NULL DEFAULT 0,
  `gem_sunk` INT UNSIGNED NOT NULL DEFAULT 0,
  `avg_session_delta_min` DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT 'So với nhóm DAU không dùng',
  `d7_retention_lift_pp` DECIMAL(6,2) NOT NULL DEFAULT 0.00 COMMENT 'Điểm phần trăm (+/- pp)',
  PRIMARY KEY (`stat_date`, `feature_key`),
  KEY `idx_feat_key_date` (`feature_key`, `stat_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 2.5 `bi_alert_rules` & `bi_alert_history` — Ngưỡng Động & Lịch Sử Cảnh Báo Ops

```sql
CREATE TABLE IF NOT EXISTS `bi_alert_rules` (
  `metric_key` VARCHAR(64) NOT NULL,
  `label_vi` VARCHAR(120) NOT NULL,
  `comparator` ENUM('GT','LT','OUTSIDE_RANGE') NOT NULL DEFAULT 'GT',
  `amber_min` DECIMAL(14,3) NULL,
  `amber_max` DECIMAL(14,3) NULL,
  `red_min` DECIMAL(14,3) NULL,
  `red_max` DECIMAL(14,3) NULL,
  `cooldown_sec` INT UNSIGNED NOT NULL DEFAULT 900,
  `channel` ENUM('NONE','DISCORD','TELEGRAM','BOTH') NOT NULL DEFAULT 'BOTH',
  `enabled` TINYINT(1) NOT NULL DEFAULT 1,
  `updated_by` VARCHAR(32) NOT NULL DEFAULT 'system',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`metric_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `bi_alert_history` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `metric_key` VARCHAR(64) NOT NULL,
  `severity` ENUM('INFO','AMBER','RED') NOT NULL,
  `observed_value` DECIMAL(14,3) NOT NULL,
  `threshold_desc` VARCHAR(120) NOT NULL,
  `summary_vi` VARCHAR(255) NOT NULL,
  `suggested_action` VARCHAR(255) NOT NULL DEFAULT '',
  `dispatched_to` VARCHAR(24) NOT NULL DEFAULT 'NONE',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_bi_alert_time` (`created_at`),
  KEY `idx_bi_alert_sev_time` (`severity`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## 3. Bộ Truy Vấn & SQL Views Chuẩn (DAU/WAU/MAU, Cohort, ARPU/ARPPU, S2b, SKH/THD, Funnel)

Tất cả truy vấn dưới đây tương thích **MySQL 8.0+** và **MariaDB 10.6+**, không dùng `FULL OUTER JOIN`, chỉ đọc trên bảng rollup.

### 3.1 DAU / WAU / MAU & Độ Dính (`Stickiness = DAU/MAU`)

```sql
-- Lấy chuỗi 30 ngày gần nhất (tham số hóa :end_date)
SELECT
    d.activity_date,
    COUNT(DISTINCT d.account_id) AS dau,
    (
        SELECT COUNT(DISTINCT w.account_id)
        FROM player_retention_daily w
        WHERE w.activity_date BETWEEN DATE_SUB(d.activity_date, INTERVAL 6 DAY) AND d.activity_date
    ) AS wau,
    (
        SELECT COUNT(DISTINCT m.account_id)
        FROM player_retention_daily m
        WHERE m.activity_date BETWEEN DATE_SUB(d.activity_date, INTERVAL 29 DAY) AND d.activity_date
    ) AS mau
FROM player_retention_daily d
WHERE d.activity_date BETWEEN DATE_SUB(:end_date, INTERVAL 29 DAY) AND :end_date
GROUP BY d.activity_date
ORDER BY d.activity_date ASC;
```

> **Ghi chú tối ưu ở quy mô lớn (> 50K tài khoản):** Subquery trượt WAU/MAU nên được `TelemetryRollupJob` tính 1 lần/đêm ghi vào bảng `kpi_daily_summary` (hoặc dùng `HyperLogLog`/bitset) để API Web chỉ `SELECT` 30 dòng trong `< 2ms`.

### 3.2 Ma Trận Giữ Chân Theo Cohort (`D1 / D3 / D7 / D14 / D30`)

```sql
-- Bước A: Job đêm cập nhật cohort_retention_summary (idempotent)
INSERT INTO cohort_retention_summary (
    cohort_date, payer_tier, cohort_size,
    d1_retained, d3_retained, d7_retained, d14_retained, d30_retained, reached_15b_d7
)
SELECT
    base.cohort_date,
    'ALL' AS payer_tier,
    COUNT(*) AS cohort_size,
    SUM(CASE WHEN EXISTS (
        SELECT 1 FROM player_retention_daily r
        WHERE r.account_id = base.account_id AND r.days_since_signup = 1
    ) THEN 1 ELSE 0 END) AS d1_retained,
    SUM(CASE WHEN EXISTS (
        SELECT 1 FROM player_retention_daily r
        WHERE r.account_id = base.account_id AND r.days_since_signup = 3
    ) THEN 1 ELSE 0 END) AS d3_retained,
    SUM(CASE WHEN EXISTS (
        SELECT 1 FROM player_retention_daily r
        WHERE r.account_id = base.account_id AND r.days_since_signup = 7
    ) THEN 1 ELSE 0 END) AS d7_retained,
    SUM(CASE WHEN EXISTS (
        SELECT 1 FROM player_retention_daily r
        WHERE r.account_id = base.account_id AND r.days_since_signup = 14
    ) THEN 1 ELSE 0 END) AS d14_retained,
    SUM(CASE WHEN EXISTS (
        SELECT 1 FROM player_retention_daily r
        WHERE r.account_id = base.account_id AND r.days_since_signup = 30
    ) THEN 1 ELSE 0 END) AS d30_retained,
    SUM(CASE WHEN EXISTS (
        SELECT 1 FROM player_retention_daily r
        WHERE r.account_id = base.account_id AND r.days_since_signup <= 7 AND r.reached_15b = 1
    ) THEN 1 ELSE 0 END) AS reached_15b_d7
FROM (
    SELECT DISTINCT account_id, cohort_date
    FROM player_retention_daily
    WHERE days_since_signup = 0
      AND cohort_date BETWEEN DATE_SUB(:ref_date, INTERVAL 60 DAY) AND :ref_date
) base
GROUP BY base.cohort_date
ON DUPLICATE KEY UPDATE
    cohort_size    = VALUES(cohort_size),
    d1_retained    = VALUES(d1_retained),
    d3_retained    = VALUES(d3_retained),
    d7_retained    = VALUES(d7_retained),
    d14_retained   = VALUES(d14_retained),
    d30_retained   = VALUES(d30_retained),
    reached_15b_d7 = VALUES(reached_15b_d7);

-- Bước B: API Web đọc nhanh ma trận %
SELECT
    cohort_date,
    cohort_size,
    ROUND(100.0 * d1_retained  / NULLIF(cohort_size, 0), 1) AS d1_pct,
    ROUND(100.0 * d3_retained  / NULLIF(cohort_size, 0), 1) AS d3_pct,
    ROUND(100.0 * d7_retained  / NULLIF(cohort_size, 0), 1) AS d7_pct,
    ROUND(100.0 * d14_retained / NULLIF(cohort_size, 0), 1) AS d14_pct,
    ROUND(100.0 * d30_retained / NULLIF(cohort_size, 0), 1) AS d30_pct,
    ROUND(100.0 * reached_15b_d7 / NULLIF(cohort_size, 0), 1) AS gate_15b_d7_pct
FROM cohort_retention_summary
WHERE payer_tier = :payer_tier
  AND cohort_date >= DATE_SUB(CURDATE(), INTERVAL :days DAY)
ORDER BY cohort_date DESC;
```

### 3.3 ARPU / ARPPU & Kiểm Toán Doanh Thu Đạo Đức (`Ethical VIP` — Khớp `16_`)

```sql
-- Chỉ tính tiền thực sau đối soát trong wallet_ledger (loại bỏ bonus / admin_gift / chargeback)
WITH rev AS (
    SELECT
        DATE(wl.created_at) AS rev_date,
        wl.account_id,
        SUM(CASE
            WHEN wl.reason_code IN ('TOPUP_CARD','TOPUP_BANK','TOPUP_MOMO') THEN wl.vnd_delta
            WHEN wl.reason_code = 'CHARGEBACK_REVERSAL' THEN -ABS(wl.vnd_delta)
            ELSE 0
        END) AS net_vnd
    FROM wallet_ledger wl
    WHERE wl.created_at >= :start_dt AND wl.created_at < :end_dt
    GROUP BY DATE(wl.created_at), wl.account_id
    HAVING net_vnd <> 0
),
dau_cnt AS (
    SELECT activity_date, COUNT(DISTINCT account_id) AS dau
    FROM player_retention_daily
    WHERE activity_date BETWEEN DATE(:start_dt) AND DATE(:end_dt)
    GROUP BY activity_date
)
SELECT
    d.activity_date,
    d.dau,
    COALESCE(SUM(r.net_vnd), 0) AS net_revenue_vnd,
    COUNT(DISTINCT CASE WHEN r.net_vnd > 0 THEN r.account_id END) AS paying_users,
    ROUND(COALESCE(SUM(r.net_vnd), 0) / NULLIF(d.dau, 0), 0) AS arpu_vnd,
    ROUND(
        COALESCE(SUM(CASE WHEN r.net_vnd > 0 THEN r.net_vnd ELSE 0 END), 0)
        / NULLIF(COUNT(DISTINCT CASE WHEN r.net_vnd > 0 THEN r.account_id END), 0),
        0
    ) AS arppu_vnd,
    ROUND(
        100.0 * COUNT(DISTINCT CASE WHEN r.net_vnd > 0 THEN r.account_id END)
        / NULLIF(d.dau, 0),
        2
    ) AS payer_conversion_pct
FROM dau_cnt d
LEFT JOIN rev r ON r.rev_date = d.activity_date
GROUP BY d.activity_date, d.dau
ORDER BY d.activity_date ASC;
```

> **Chỉ số Ethical VIP bổ sung:** Theo dõi thêm tỷ trọng chi tiêu **`vnd` theo mục đích** (`BATTLE_PASS_1835`, `COSMETIC_SKIN`, `QOL_BAG_AUTOPICKUP`, `VIP_MILESTONE_CLAIM`) để đảm bảo **`0%` doanh thu đổi trực tiếp Thỏi vàng `457`**.

### 3.4 Chỉ Số Sức Khỏe Kinh Tế (`Economy Health Ratio` — Mục Tiêu `S2b: 1.3x–1.9x D90/D15`)

```sql
-- View tổng hợp so sánh D90 (hoặc ngày mới nhất) với mốc D15 tham chiếu
CREATE OR REPLACE VIEW `v_bi_economy_health` AS
SELECT
    cur.snap_date,
    cur.cohort,
    cur.gold_supply,
    cur.tv_457_supply,
    cur.gem_supply,
    cur.liq_37m_gold_eq,
    (cur.gold_faucet_mob + cur.gold_faucet_quest + cur.gold_faucet_other) AS total_gold_faucet,
    (cur.gold_sink_combine + cur.gold_sink_ascension + cur.gold_sink_consign_tax + cur.gold_sink_black_market) AS total_gold_sink,
    (cur.tv_faucet_boss + cur.tv_faucet_event + cur.tv_faucet_suspicious) AS total_tv_faucet,
    (cur.tv_sink_pet2 + cur.tv_sink_black_market + cur.tv_sink_consign_tax) AS total_tv_sink,
    cur.ratio_vs_d15_gold,
    cur.ratio_vs_d15_tv,
    cur.ratio_vs_d15_gem,
    cur.ratio_vs_d15_liq37m,
    CASE
        WHEN cur.tv_faucet_suspicious > 0 THEN 'RED'
        WHEN cur.ratio_vs_d15_liq37m IS NULL THEN 'GREEN'
        WHEN cur.ratio_vs_d15_liq37m BETWEEN 1.200 AND 1.900 THEN 'GREEN'
        WHEN cur.ratio_vs_d15_liq37m > 1.900 AND cur.ratio_vs_d15_liq37m <= 2.500 THEN 'AMBER'
        ELSE 'RED' -- > 2.500x (siêu lạm phát) hoặc < 0.800x (giảm phát như S2 draft cũ!)
    END AS computed_health_status
FROM economy_daily_snapshot cur;
```

**Bảng đối chiếu chuẩn từ mô phỏng `#125` (`sim_results.json`, 100 người chơi: `70 F2P / 25 Dolphin / 5 Whale`):**

| Kịch bản (`#125`) | `D90/D15` Gold | `D90/D15` TV (`457`) | `D90/D15` Gem | `D90/D15` `Liq37M` | Đánh giá Ngưỡng BI |
|---|---:|---:|---:|---:|---|
| **S2b — Calibrated Target** | **`1.41x`** | **`1.87x`** | **`1.34x`** | **`1.54x`** | **GREEN (`1.2–1.9x`)** — Mục tiêu chính thức |
| **S2 — Raw `#120` Over-Sink** | `2.88x` | `0.32x` | `0.15x` | `2.38x` | **AMBER / RED** — Giảm phát TV/Gem cực đoan |
| **S1 — Patched Baseline** | `3.21x` | `3.94x` | `2.90x` | `3.47x` | **RED (`>2.5x`)** — Lạm phát do thiếu sink |
| **S3 — Unpatched Exploit** | `3.21x` | `5.99x` | `2.90x` | `5.97x` | **RED (`302.7T` @37M!)** — Báo động P0-1/P0-4 |

### 3.5 Mức Độ Sở Hữu `SKH / Set Thần Hủy Diệt (251–254)` & So Sánh Boss TTK

```sql
-- Tỷ lệ sở hữu THD trong nhóm DAU Endgame (>= 15B SM)
SELECT
    activity_date,
    COUNT(DISTINCT account_id) AS endgame_dau,
    ROUND(100.0 * COUNT(DISTINCT CASE WHEN skh_thd_pieces >= 1 THEN account_id END)
          / NULLIF(COUNT(DISTINCT account_id), 0), 2) AS thd_any_pct,
    ROUND(100.0 * COUNT(DISTINCT CASE WHEN skh_thd_pieces = 4 THEN account_id END)
          / NULLIF(COUNT(DISTINCT account_id), 0), 2) AS thd_4p_pct,
    ROUND(100.0 * COUNT(DISTINCT CASE WHEN skh_thd_pieces = 5 THEN account_id END)
          / NULLIF(COUNT(DISTINCT account_id), 0), 2) AS thd_5p_pct
FROM player_retention_daily
WHERE reached_15b = 1
  AND activity_date BETWEEN DATE_SUB(CURDATE(), INTERVAL 29 DAY) AND CURDATE()
GROUP BY activity_date
ORDER BY activity_date ASC;
```

```sql
-- Tổng hợp Boss Endgame 7 ngày gần nhất & thị phần hạ bằng THD 5p
SELECT
    boss_id,
    boss_name,
    SUM(kills) AS total_kills,
    ROUND(SUM(avg_ttk_sec * kills) / NULLIF(SUM(kills), 0), 1) AS weighted_avg_ttk_sec,
    ROUND(100.0 * SUM(kills_thd_5p) / NULLIF(SUM(kills), 0), 1) AS thd_5p_share_pct,
    ROUND(100.0 * SUM(kills_thd_4p) / NULLIF(SUM(kills), 0), 1) AS thd_4p_share_pct,
    SUM(rare_drops_count) AS rare_drops,
    SUM(tv_457_dropped) AS tv_dropped
FROM boss_activity_hourly
WHERE bucket_hour >= DATE_SUB(NOW(), INTERVAL 7 DAY)
GROUP BY boss_id, boss_name
ORDER BY total_kills DESC;
```

### 3.6 Phễu Tân Thủ (`0 → 15B SM`, Tham Chiếu `12_` Quit Cliffs)

```sql
-- Đo tỷ lệ chuyển đổi theo từng cohort tạo tài khoản trong 7 ngày đầu
SELECT
    cohort_date,
    COUNT(DISTINCT account_id) AS s0_signup,
    COUNT(DISTINCT CASE WHEN max_power_snap >= 40000 OR max_task_id >= 8 THEN account_id END) AS s1_40k_sm,
    COUNT(DISTINCT CASE WHEN (max_power_snap >= 600000 AND in_clan = 1) OR max_task_id >= 12 THEN account_id END) AS s2_600k_clan,
    COUNT(DISTINCT CASE WHEN max_power_snap >= 2000000000 OR max_task_id >= 21 THEN account_id END) AS s3_2b_fide,
    COUNT(DISTINCT CASE WHEN max_task_id >= 28 THEN account_id END) AS s4_nv28_mabu,
    COUNT(DISTINCT CASE WHEN reached_15b = 1 THEN account_id END) AS s5_15b_gate
FROM (
    SELECT
        account_id,
        cohort_date,
        MAX(max_power_snap) AS max_power_snap,
        MAX(max_task_id) AS max_task_id,
        MAX(in_clan) AS in_clan,
        MAX(reached_15b) AS reached_15b
    FROM player_retention_daily
    WHERE days_since_signup <= 7
      AND cohort_date BETWEEN DATE_SUB(CURDATE(), INTERVAL :days DAY) AND DATE_SUB(CURDATE(), INTERVAL 7 DAY)
    GROUP BY account_id, cohort_date
) t
GROUP BY cohort_date
ORDER BY cohort_date DESC;
```

---

## 4. Hệ Thống Cảnh Báo Churn Risk & Kinh Tế (Tích Hợp `OpsAlertNotifier`)

Tái sử dụng trực tiếp **`src/server/OpsAlertNotifier.java`** (`04_` Mục 5.3):
- Executor daemon đơn, HTTP connect/read timeout `3000ms`, retry tối đa `1` lần khi `5xx`.
- Cooldown per-`metric_key` bằng `ConcurrentHashMap<String, Long>` (mặc định `15` phút cho KPI ngày, `60s` cho exploit P0) — tránh spam Discord rate-limit `429`.
- Webhook URL / Bot Token chỉ lưu trong `Config.properties` (`ops.alert.discord.webhook`, `ops.alert.telegram.bot_token`, `ops.alert.telegram.chat_id`) và `web/config/config.secret.php`.

### 4.1 Bảng Quy Tắc Ngưỡng Cảnh Báo Mặc Định (Seed `bi_alert_rules`)

| `metric_key` | Ngưỡng **GREEN** | Ngưỡng **AMBER** | Ngưỡng **RED** | Cooldown | Hành động khuyến nghị |
|---|---|---|---|---:|---|
| **`ECON_D90_D15_LIQ37M`** | `1.20x – 1.90x` | `1.91x – 2.50x` | `> 2.50x` hoặc `< 0.80x` | `3600s` | Kiểm tra nguồn Faucet/Sink, điều chỉnh stock Chợ Đen hoặc CS/Pet2 |
| **`ECON_TV_MINT_SPIKE_PCT`** | `< +40%` vs MA7 | `+40% – +150%` | `> +150%` (hoặc `tv_faucet_suspicious > 0`) | `60s` | **Khẩn cấp P0:** kiểm tra lại `ConsignShopService` (P0-1) & bán `457` (P0-4) |
| **`RETENTION_D1_PCT`** | `>= 38%` | `28% – 37.9%` | `< 28%` | `3600s` | Rà soát Crash/Lag login & trải nghiệm `D0` (`FEATURE_NEWBIE_7DAY`) |
| **`RETENTION_D7_PCT`** | `>= 16%` | `11% – 15.9%` | `< 11%` | `3600s` | Kiểm tra tường `NV 12–15` (Bang), `NV 28` (12h) và cổng `15B SM` |
| **`CHURN_WHALE_IDLE_DAYS`** | `< 3` ngày | `3 – 5` ngày | `> 5` ngày (`>= 2` Whale) | `7200s` | Kiểm tra lịch sử lỗi/chargeback/phản ánh CSKH hoặc mở sự kiện cuối tuần |
| **`FUNNEL_CLIFF_DROP_PCT`** | `< 35%` | `35% – 50%` | `> 50%` | `3600s` | Kiểm tra bug Map/NPC tại bước rơi (vd `NV 35` Map 162/163 ở `12_`) |
| **`BOSS_THD5P_SHARE_PCT`** | `<= 55%` | `55.1% – 75%` | `> 75%` | `3600s` | Xem xét cân bằng `MAX_RAW_DAMAGE` / cơ chế boss (`#125` `5p` vượt cap) |

### 4.2 Truy Vấn Phát Hiện Tài Khoản Có Nguy Cơ Rời Bỏ (`Churn Risk Cohort`)

```sql
-- Danh sách tài khoản có giá trị cao (Dolphin/Whale) hoặc đã đạt 15B SM có nguy cơ churn
SELECT
    r.account_id,
    r.payer_tier,
    MAX(r.activity_date) AS last_active_date,
    DATEDIFF(CURDATE(), MAX(r.activity_date)) AS idle_days,
    MAX(r.max_power_snap) AS peak_power,
    MAX(r.skh_thd_pieces) AS thd_pieces
FROM player_retention_daily r
WHERE r.activity_date >= DATE_SUB(CURDATE(), INTERVAL 45 DAY)
  AND (r.payer_tier IN ('DOLPHIN','WHALE') OR r.reached_15b = 1)
GROUP BY r.account_id, r.payer_tier
HAVING
    (r.payer_tier = 'WHALE'   AND idle_days >= :whale_idle_days)
 OR (r.payer_tier = 'DOLPHIN' AND idle_days >= :dolphin_idle_days)
 OR (r.payer_tier = 'F2P'     AND idle_days >= :f2p_idle_days)
ORDER BY
    FIELD(r.payer_tier, 'WHALE', 'DOLPHIN', 'F2P'),
    idle_days DESC
LIMIT 100;
```

### 4.3 Mẫu Payload Gửi Discord Embed & Telegram

**Discord Webhook Embed (`color`: Green `0x34d399`, Amber `0xf5b942`, Red `0xf43f5e`):**
```json
{
  "username": "NRO Ops Telemetry",
  "embeds": [{
    "title": "[RED] Cảnh báo Lạm phát & Exploit TV (457)",
    "color": 15997790,
    "fields": [
      { "name": "Chỉ số", "value": "`ECON_TV_MINT_SPIKE_PCT`", "inline": true },
      { "name": "Giá trị hiện tại", "value": "**+218%** vs MA7", "inline": true },
      { "name": "Ngưỡng kích hoạt", "value": "> +150% (RED)", "inline": true },
      { "name": "Nghi vấn gốc", "value": "Phát hiện `tv_faucet_suspicious = 340` TV trong 60 phút qua (nghi vòng lặp ký gửi hoặc giá bán 500M)." },
      { "name": "Hành động đề xuất", "value": "Tạm tắt `FEATURE_BLACK_MARKET`, kiểm tra `shop_ky_gui` và log `security_audit_logs`." }
    ],
    "footer": { "text": "NRO BI Telemetry • Rollup Read-Only • Cooldown 60s" }
  }]
}
```

**Telegram Bot (`sendMessage`, `parse_mode: "MarkdownV2"` — escape ký tự đặc biệt phía server):**
```text
*[RED] Cảnh báo Churn Whale*
Chỉ số: `CHURN_WHALE_IDLE_DAYS`
Phát hiện: *2 tài khoản Whale* không đăng nhập ≥ *5 ngày*
Nguyên nhân khả nghi: Thiếu mục tiêu Endgame sau F100 / kẹt Boss THD 5p
Đề xuất: Gửi thông báo sự kiện cuối tuần hoặc kích hoạt `FEATURE_COMEBACK_BOOST`
```

---

## 5. Đặc Tả Tích Hợp Web Admin BI Tab (`web/admin/api_bi.php`)

### 5.1 Gắn Kết Theo Đúng Kiến Trúc Có Sẵn (`web/admin/`)
Khớp 100% mẫu modular của `api_ops.php` và `api_data.php` (`web/admin/api.php:7-14, 2133-2141`):

1. **`web/admin/api.php`** (chỉ thêm 4 dòng hook):
   - Đầu file: `if (is_file(__DIR__ . '/api_bi.php')) { require_once __DIR__ . '/api_bi.php'; }`
   - Trong `default:`: `if (function_exists('admin_handle_bi_action') && admin_handle_bi_action($action, $method, $in, $pdo, $currentUser, $actor)) { return; }`
2. **`web/admin/index.php`**:
   - Thêm 1 nút trong `.nav-list` (nhóm `Vận Hành`): `<button type="button" class="nav-btn" data-view="bi"><span>BI &amp; Telemetry</span></button>`
   - Thêm `<section id="view-bi" class="view-panel">` (chứa 3 sub-tab như mockup `admin_bi_telemetry_dashboard.html`).
   - Nạp `<script src="assets/admin_bi.js"></script>` cuối trang.

### 5.2 Guard Bảo Mật Bắt Buộc Trong `web/admin/api_bi.php`

- Kế thừa trực tiếp **`admin_require_api($currentUser)`** (`web/admin/_guard.php:43-58`): kiểm tra đăng nhập (`401`), `is_admin = 1 && ban = 0` (`403`), và **kiểm tra `X-CSRF-Token` trên mọi `POST`** (`403`).
- **Allowlist Strict:** Mọi bộ lọc đầu vào (`days`, `cohort`, `feature_key`, `metric_key`) kiểm tra qua `in_array(..., true)` trước khi bind PDO `?`.
- **100% Read-Only trên nhóm `GET`:** Không chạy bất kỳ `INSERT/UPDATE/DELETE` nào; không đọc bảng `player`/`account` trực tiếp (ngoài đếm `COUNT` có index hoặc dùng hoàn toàn bảng rollup).
- **Server-side File Cache `60s`:** Cache JSON theo khóa `bi_{action}_{days}_{cohort}.json` trong `web/admin/logs/bi_cache/` với `LOCK_EX` — đảm bảo 10 admin cùng bấm F5 cũng chỉ sinh `1` truy vấn MySQL/phút.
- **Rate-limit:** Tối đa `20` req/phút/`admin_id` (`bi_test_alert`: tối đa `1` req/`30s`).
- **Audit log:** Mọi thao tác sửa `bi_alert_rules` hoặc gửi thử webhook đều gọi `admin_audit_log($actor, 'bi_alert', ...)`.

### 5.3 Danh Sách Endpoints `web/admin/api_bi.php`

| Action | Method | CSRF | Nguồn Bảng SQL | Dữ liệu trả về |
|---|---|:---:|---|---|
| `bi_overview` | `GET` | — | `cohort_retention_summary`, `economy_daily_snapshot`, `player_retention_daily` | KPI top strip (`DAU/WAU/MAU`, `D1/D7/D30`, `ARPU/ARPPU`, `D90/D15`, `THD 5p %`) |
| `bi_retention_cohort` | `GET` | — | `cohort_retention_summary` | Ma trận Heatmap theo `days ∈ {30,60,90}`, `payer_tier` |
| `bi_newbie_funnel` | `GET` | — | `player_retention_daily` | Phễu 6 bậc `0 → 15B SM` (kèm cờ so sánh trước/sau `FEATURE_NEWBIE_7DAY`) |
| `bi_economy_health` | `GET` | — | `economy_daily_snapshot` (`v_bi_economy_health`) | Chuỗi faucet/sink, gauge `D90/D15`, phân vị tài sản `F2P/Dolphin/Whale` |
| `bi_feature_adoption` | `GET` | — | `feature_usage_daily` | Thẻ impact cho từng `FEATURE_*` (`adoption_pct`, sink, `d7_retention_lift_pp`) |
| `bi_boss_cadence` | `GET` | — | `boss_activity_hourly` | Lượt hạ 4 Boss Endgame, TTK trung bình & thị phần `THD 5p` |
| `bi_churn_alerts` | `GET` | — | `player_retention_daily`, `bi_alert_history` | Top 100 tài khoản có nguy cơ churn + lịch sử cảnh báo 7 ngày |
| `bi_alert_rules_get` | `GET` | — | `bi_alert_rules` | Danh sách ngưỡng cảnh báo hiện hành |
| `bi_alert_rule_save` | `POST` | **Bắt buộc** | `bi_alert_rules` + `admin_audit_log` | Cập nhật ngưỡng `amber/red`, `cooldown_sec`, `channel` (validate min < max) |
| `bi_test_alert` | `POST` | **Bắt buộc** | `OpsAlertNotifier` qua Bridge `bi_test_alert` | Gửi 1 cảnh báo mẫu vào Discord/Telegram để xác nhận cấu hình (rate-limit 30s) |

### 5.4 Mẫu Khung Code `web/admin/api_bi.php` (Read-Only + Parameterized + Cache)

```php
<?php
// Spec tham chiếu cho web/admin/api_bi.php (không chỉnh sửa web/ trong đợt nghiên cứu)
function admin_handle_bi_action(string $action, string $method, array $in, PDO $pdo, array $currentUser, string $actor): bool
{
    $allowedActions = [
        'bi_overview', 'bi_retention_cohort', 'bi_newbie_funnel',
        'bi_economy_health', 'bi_feature_adoption', 'bi_boss_cadence',
        'bi_churn_alerts', 'bi_alert_rules_get', 'bi_alert_rule_save', 'bi_test_alert',
    ];
    if (!in_array($action, $allowedActions, true)) {
        return false;
    }

    // Validate allowlist đầu vào
    $days = (int)($in['days'] ?? 30);
    if (!in_array($days, [7, 14, 30, 60, 90], true)) {
        $days = 30;
    }
    $tier = strtoupper(trim((string)($in['payer_tier'] ?? 'ALL')));
    if (!in_array($tier, ['ALL', 'F2P', 'DOLPHIN', 'WHALE'], true)) {
        $tier = 'ALL';
    }

    if ($action === 'bi_economy_health' && $method === 'GET') {
        $cacheFile = __DIR__ . "/logs/bi_cache/econ_{$days}_{$tier}.json";
        if (is_file($cacheFile) && (time() - filemtime($cacheFile) < 60)) {
            header('Content-Type: application/json; charset=UTF-8');
            readfile($cacheFile);
            exit;
        }
        $stmt = $pdo->prepare(
            'SELECT snap_date, cohort, gold_supply, tv_457_supply, gem_supply, liq_37m_gold_eq,
                    total_gold_faucet, total_gold_sink, total_tv_faucet, total_tv_sink,
                    ratio_vs_d15_gold, ratio_vs_d15_tv, ratio_vs_d15_gem, ratio_vs_d15_liq37m,
                    computed_health_status
             FROM v_bi_economy_health
             WHERE cohort = ? AND snap_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
             ORDER BY snap_date ASC'
        );
        $stmt->execute([$tier, $days]);
        $payload = json_encode(['ok' => true, 'demo' => false, 'days' => $days, 'rows' => $stmt->fetchAll(PDO::FETCH_ASSOC)],
                               JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
        @mkdir(dirname($cacheFile), 0750, true);
        @file_put_contents($cacheFile, $payload, LOCK_EX);
        header('Content-Type: application/json; charset=UTF-8');
        echo $payload;
        exit;
    }
    // ... các case còn lại cùng chuẩn parameterized + read-only + cache 60s
    return true;
}
```

---

## 6. Dung Lượng Lưu Trữ, Chính Sách Retention & Lộ Trình Triển Khai

### 6.1 Dự Toán Dung Lượng (Quy Mô `1.500 CCU` / `10.000 DAU`)

| Bảng | Số dòng phát sinh / năm | Kích thước ước tính / năm | Thời hạn lưu chi tiết |
|---|---:|---:|---|
| `economy_daily_snapshot` | `~1.460` (`4 cohort × 365`) | `< 1 MB` | `730` ngày |
| `cohort_retention_summary` | `~1.460` | `< 0.5 MB` | Vĩnh viễn |
| `feature_usage_daily` | `~3.650` (`10 flags × 365`) | `< 1 MB` | `730` ngày |
| `boss_activity_hourly` | `~35.040` (`4 boss × 8.760h`) | `~6 MB` | `90` ngày (chi tiết giờ), sau đó gộp ngày |
| `player_retention_daily` | `~3.650.000` (`10K DAU × 365`) | `~260 MB` | **`180` ngày** (prune theo lô `LIMIT 5000`!) |
| `bi_alert_history` | `~3.000 – 10.000` | `< 2 MB` | `365` ngày |

> **So sánh:** Raw combat log (`10K` người × `2.000` hits/ngày) sẽ tốn `> 20 GB/tháng` và giết MySQL. Bảng rollup chỉ tốn **`~130 MB`** cho `180` ngày vận hành ở `1.500 CCU`!

### 6.2 Thứ Tự Triển Khai An Toàn (Sprint 9+) & Checklist Nghiệm Thu
1. **Điều kiện tiên quyết:** Đã hoàn tất **Phase 0 (`PERF-01..04` + P0-1..P0-5 kinh tế)** và đã chạy bảng **`wallet_ledger`** (`16_`).
2. **DB Migration:** Tạo 4 bảng rollup + `cohort_retention_summary` + `bi_alert_rules/history` + view `v_bi_economy_health` + seed 7 quy tắc cảnh báo mặc định.
3. **Java Backend:** Thêm `InMemoryTelemetryBuffer` + `TelemetryFlushWorker` (`60s`) + `TelemetryRollupJob` (`03:15 UTC+7`) + `BiAlertEvaluator` nối `OpsAlertNotifier` — tất cả đặt sau cờ **`FEATURE_TELEMETRY_BI=false`**.
4. **Web Admin:** Thêm `web/admin/api_bi.php`, `assets/admin_bi.js`, hook 4 dòng ở `api.php` và 1 nav tab ở `index.php`.
5. **Checklist Kiểm thử (Smoke & Security Gate):**
   - [ ] Load test `500` CCU giả lập: thời gian `Mob.injured()` / `Boss.injured()` tăng `< 1 µs` khi bật `FEATURE_TELEMETRY_BI=true`; **0 câu `SQL UPDATE/INSERT` đồng bộ** phát sinh trong combat loop.
   - [ ] Tắt MySQL tạm `30s`: game loop không treo, `droppedSnapshots` tăng thay vì `OutOfMemoryError`, server phục hồi tự động khi MySQL lên lại.
   - [ ] Gọi `web/admin/api_bi.php` bằng tài khoản thường (`is_admin=0`) → trả `403`. Gọi `POST bi_alert_rule_save` thiếu CSRF → trả `403`.
   - [ ] Kiểm tra SQLi/parameter tampering (`?days=999;DROP`, `?payer_tier=' OR 1=1`) → bị allowlist ép về giá trị mặc định an toàn.
   - [ ] Giả lập `tv_faucet_suspicious = 50` → Discord/Telegram nhận cảnh báo `[RED]` đúng 1 lần trong `60s` cooldown.
   - [ ] Verify encoding UTF-8 (no BOM) trên mọi file SQL/Java/PHP/JS/MD.
