<?php
/**
 * Modular Web Admin BI & Player Telemetry API (PHP 8.0+ compatible).
 * Read-only rollup analytics with graceful degradation when BI tables are missing
 * or FEATURE_TELEMETRY_BI is disabled.
 *
 * Works both:
 *  - Directly as `web/admin/api_bi.php?action=bi_overview&days=30&payer_tier=ALL`
 *  - Or included by `web/admin/api.php` via `admin_handle_bi_action(...)`
 */

if (!defined('APP_INIT')) {
    define('APP_INIT', true);
    $__biDirectEntry = true;
} else {
    $__biDirectEntry = (isset($_SERVER['SCRIPT_FILENAME']) && realpath((string)$_SERVER['SCRIPT_FILENAME']) === __FILE__);
}

require_once __DIR__ . '/_guard.php';

function admin_bi_required_tables(): array
{
    return [
        'player_retention_daily',
        'economy_daily_snapshot',
        'boss_activity_hourly',
        'feature_usage_daily',
        'cohort_retention_summary',
        'bi_alert_rules',
        'bi_alert_history',
    ];
}

function admin_bi_allowed_actions(): array
{
    return [
        'bi_overview',
        'bi_retention_cohort',
        'bi_newbie_funnel',
        'bi_economy_health',
        'bi_feature_adoption',
        'bi_boss_cadence',
        'bi_churn_alerts',
        'bi_alert_rules_get',
        'bi_alert_rule_save',
        'bi_test_alert',
    ];
}

function admin_bi_cache_dir(): string
{
    return __DIR__ . '/logs/bi_cache';
}

function admin_bi_ensure_cache_dir(): bool
{
    $dir = admin_bi_cache_dir();
    if (is_dir($dir)) {
        return true;
    }
    return @mkdir($dir, 0750, true) || is_dir($dir);
}

function admin_bi_cache_read(string $key, int $ttlSec = 60): ?array
{
    $safeKey = preg_replace('/[^a-zA-Z0-9_-]/', '_', $key);
    $file = admin_bi_cache_dir() . '/' . $safeKey . '.json';
    if (!is_file($file)) {
        return null;
    }
    $mtime = @filemtime($file);
    if ($mtime === false || (time() - $mtime) >= $ttlSec) {
        return null;
    }
    $raw = @file_get_contents($file);
    if (!is_string($raw) || $raw === '') {
        return null;
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : null;
}

function admin_bi_cache_write(string $key, array $payload): void
{
    if (!admin_bi_ensure_cache_dir()) {
        return;
    }
    $safeKey = preg_replace('/[^a-zA-Z0-9_-]/', '_', $key);
    $file = admin_bi_cache_dir() . '/' . $safeKey . '.json';
    $json = json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    if (is_string($json)) {
        @file_put_contents($file, $json, LOCK_EX);
    }
}

function admin_bi_cache_clear(): void
{
    $dir = admin_bi_cache_dir();
    if (!is_dir($dir)) {
        return;
    }
    $files = @glob($dir . '/bi_*.json');
    if (!is_array($files)) {
        return;
    }
    foreach ($files as $f) {
        if (is_file($f)) {
            @unlink($f);
        }
    }
}

function admin_bi_rate_limit(int $adminId, string $bucket, int $maxHits, int $windowSec): bool
{
    if (!admin_bi_ensure_cache_dir()) {
        return true;
    }
    $safeBucket = preg_replace('/[^a-zA-Z0-9_-]/', '_', $bucket);
    $file = admin_bi_cache_dir() . '/rl_' . $safeBucket . '_' . max(0, $adminId) . '.json';
    $now = time();

    $fp = @fopen($file, 'c+');
    if (!$fp) {
        return true;
    }
    $allowed = true;
    if (@flock($fp, LOCK_EX)) {
        $raw = stream_get_contents($fp);
        $hits = is_string($raw) && $raw !== '' ? json_decode($raw, true) : [];
        if (!is_array($hits)) {
            $hits = [];
        }
        $cutoff = $now - $windowSec;
        $kept = [];
        foreach ($hits as $ts) {
            if (is_int($ts) && $ts > $cutoff) {
                $kept[] = $ts;
            }
        }
        if (count($kept) >= $maxHits) {
            $allowed = false;
        } else {
            $kept[] = $now;
        }
        ftruncate($fp, 0);
        rewind($fp);
        fwrite($fp, (string)json_encode($kept));
        fflush($fp);
        @flock($fp, LOCK_UN);
    }
    @fclose($fp);
    return $allowed;
}

function admin_bi_inspect_tables(PDO $pdo): array
{
    $required = admin_bi_required_tables();
    $optional = ['wallet_ledger', 'web_event_state'];
    $all = array_merge($required, $optional);
    $map = [];
    foreach ($all as $t) {
        $map[$t] = false;
    }

    try {
        $placeholders = implode(',', array_fill(0, count($all), '?'));
        $stmt = $pdo->prepare(
            "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN ({$placeholders})"
        );
        $stmt->execute($all);
        foreach ($stmt->fetchAll(PDO::FETCH_COLUMN) as $tbl) {
            $name = (string)$tbl;
            if (array_key_exists($name, $map)) {
                $map[$name] = true;
            }
        }
    } catch (Throwable $e) {
        error_log('[NRO BI API] table inspection failed: ' . $e->getMessage());
    }

    $missing = [];
    $presentCount = 0;
    foreach ($required as $t) {
        if (!empty($map[$t])) {
            $presentCount++;
        } else {
            $missing[] = $t;
        }
    }

    return [
        'map' => $map,
        'missing' => $missing,
        'present_count' => $presentCount,
        'total_required' => count($required),
        'tables_ready' => ($presentCount === count($required)),
        'wallet_ledger_ready' => !empty($map['wallet_ledger']),
        'web_event_state_ready' => !empty($map['web_event_state']),
    ];
}

function admin_bi_is_feature_enabled(PDO $pdo, bool $hasWebEventState): bool
{
    // 1. Check web_event_state table when present
    if ($hasWebEventState) {
        try {
            $stmt = $pdo->query('SELECT events_json FROM web_event_state WHERE id = 1 LIMIT 1');
            $raw = $stmt ? $stmt->fetchColumn() : false;
            if (is_string($raw) && trim($raw) !== '') {
                $decoded = json_decode($raw, true);
                if (is_array($decoded) && array_key_exists('FEATURE_TELEMETRY_BI', $decoded)) {
                    return !empty($decoded['FEATURE_TELEMETRY_BI']);
                }
            }
        } catch (Throwable $e) {
            error_log('[NRO BI API] feature flag DB read failed: ' . $e->getMessage());
        }
    }

    // 2. Fallback read of event_config.properties on disk (read-only)
    $candidates = [
        dirname(__DIR__, 2) . '/event_config.properties',
        dirname(__DIR__, 2) . '/data/config/event_config.properties',
    ];
    foreach ($candidates as $path) {
        if (!is_file($path) || !is_readable($path)) {
            continue;
        }
        $lines = @file($path, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
        if (!is_array($lines)) {
            continue;
        }
        foreach ($lines as $line) {
            $trim = trim($line);
            if ($trim === '' || $trim[0] === '#') {
                continue;
            }
            if (strpos($trim, 'FEATURE_TELEMETRY_BI=') === 0) {
                $val = strtolower(trim(substr($trim, strlen('FEATURE_TELEMETRY_BI='))));
                return ($val === 'true' || $val === '1' || $val === 'yes');
            }
        }
    }

    return false;
}

function admin_bi_build_meta(array $tblInfo, bool $featureEnabled, bool $cached = false): array
{
    $notice = '';
    if (!$tblInfo['tables_ready']) {
        $notice = 'Chưa khởi tạo đầy đủ bảng rollup BI ('
            . $tblInfo['present_count'] . '/' . $tblInfo['total_required']
            . ' bảng sẵn sàng). Vui lòng chạy migration scripts/sprint9_perf_newbie_monetize.sql.';
    } elseif (!$featureEnabled) {
        $notice = 'Cờ FEATURE_TELEMETRY_BI hiện đang TẮT (mặc định an toàn). Dashboard chỉ hiển thị dữ liệu lịch sử nếu có — không ghi DB trong combat.';
    }

    return [
        'feature_enabled' => $featureEnabled,
        'tables_ready' => $tblInfo['tables_ready'],
        'tables_present' => $tblInfo['present_count'],
        'tables_total' => $tblInfo['total_required'],
        'missing_tables' => $tblInfo['missing'],
        'tables' => $tblInfo['map'],
        'wallet_ledger_ready' => $tblInfo['wallet_ledger_ready'],
        'cached' => $cached,
        'generated_at' => date('Y-m-d H:i:s'),
        'status_notice' => $notice,
    ];
}

function admin_bi_fetch_revenue_series(PDO $pdo, array $tblInfo, int $days): array
{
    if (!$tblInfo['wallet_ledger_ready'] || empty($tblInfo['map']['player_retention_daily'])) {
        return [
            'available' => false,
            'net_revenue_vnd' => 0,
            'paying_users' => 0,
            'arpu_vnd' => 0,
            'arppu_vnd' => 0,
            'payer_conversion_pct' => 0.0,
            'series' => [],
        ];
    }

    $days = max(1, min(90, $days));
    $sql = "SELECT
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
            FROM (
                SELECT activity_date, COUNT(DISTINCT account_id) AS dau
                FROM player_retention_daily
                WHERE activity_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                GROUP BY activity_date
            ) d
            LEFT JOIN (
                SELECT
                    DATE(created_at) AS rev_date,
                    account_id,
                    SUM(CASE
                        WHEN source_type IN ('TOPUP_CARD','TOPUP_BANK') THEN tongnap_delta
                        WHEN source_type IN ('CHARGEBACK_FREEZE','REFUND_CLAWBACK') THEN -ABS(tongnap_delta)
                        ELSE 0
                    END) AS net_vnd
                FROM wallet_ledger
                WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                GROUP BY DATE(created_at), account_id
                HAVING net_vnd <> 0
            ) r ON r.rev_date = d.activity_date
            GROUP BY d.activity_date, d.dau
            ORDER BY d.activity_date ASC
            LIMIT 95";
    $stmt = $pdo->prepare($sql);
    $stmt->execute([$days, $days]);
    $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

    $totalRev = 0;
    $lastArpu = 0;
    $lastArppu = 0;
    $lastConv = 0.0;
    $lastPayers = 0;
    $series = [];
    foreach ($rows as $row) {
        $net = (int)($row['net_revenue_vnd'] ?? 0);
        $payers = (int)($row['paying_users'] ?? 0);
        $arpu = (int)($row['arpu_vnd'] ?? 0);
        $arppu = (int)($row['arppu_vnd'] ?? 0);
        $conv = (float)($row['payer_conversion_pct'] ?? 0);
        $totalRev += $net;
        $lastPayers = $payers;
        $lastArpu = $arpu;
        $lastArppu = $arppu;
        $lastConv = $conv;
        $series[] = [
            'date' => (string)$row['activity_date'],
            'dau' => (int)$row['dau'],
            'net_revenue_vnd' => $net,
            'paying_users' => $payers,
            'arpu_vnd' => $arpu,
            'arppu_vnd' => $arppu,
            'payer_conversion_pct' => $conv,
        ];
    }

    return [
        'available' => true,
        'net_revenue_vnd' => $totalRev,
        'paying_users' => $lastPayers,
        'arpu_vnd' => $lastArpu,
        'arppu_vnd' => $lastArppu,
        'payer_conversion_pct' => $lastConv,
        'series' => $series,
    ];
}

function admin_bi_fetch_dau_series(PDO $pdo, int $days, string $tier): array
{
    $tierClause = ($tier !== 'ALL') ? ' AND payer_tier = ?' : '';
    $tierSubClause = ($tier !== 'ALL') ? ' AND payer_tier = ?' : '';

    $params = [];
    if ($tier !== 'ALL') {
        $params[] = $tier;
    }
    if ($tier !== 'ALL') {
        $params[] = $tier;
    }
    $params[] = $days;
    if ($tier !== 'ALL') {
        $params[] = $tier;
    }

    $sql = "SELECT
                d.activity_date,
                COUNT(DISTINCT d.account_id) AS dau,
                (
                    SELECT COUNT(DISTINCT w.account_id)
                    FROM player_retention_daily w
                    WHERE w.activity_date BETWEEN DATE_SUB(d.activity_date, INTERVAL 6 DAY) AND d.activity_date{$tierSubClause}
                ) AS wau,
                (
                    SELECT COUNT(DISTINCT m.account_id)
                    FROM player_retention_daily m
                    WHERE m.activity_date BETWEEN DATE_SUB(d.activity_date, INTERVAL 29 DAY) AND d.activity_date{$tierSubClause}
                ) AS mau
            FROM player_retention_daily d
            WHERE d.activity_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY){$tierClause}
            GROUP BY d.activity_date
            ORDER BY d.activity_date ASC
            LIMIT 95";
    $stmt = $pdo->prepare($sql);
    $stmt->execute($params);

    $series = [];
    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
        $dau = (int)$r['dau'];
        $wau = (int)$r['wau'];
        $mau = (int)$r['mau'];
        $series[] = [
            'date' => (string)$r['activity_date'],
            'dau' => $dau,
            'wau' => $wau,
            'mau' => $mau,
            'stickiness_pct' => $mau > 0 ? round(100.0 * $dau / $mau, 1) : 0.0,
        ];
    }
    return $series;
}

function admin_bi_validate_nullable_decimal($raw): array
{
    if ($raw === null || $raw === '') {
        return ['ok' => true, 'val' => null];
    }
    if (!is_numeric($raw)) {
        return ['ok' => false, 'val' => null];
    }
    $val = (float)$raw;
    if (!is_finite($val) || $val < -1000000.0 || $val > 100000000.0) {
        return ['ok' => false, 'val' => null];
    }
    return ['ok' => true, 'val' => round($val, 3)];
}

/**
 * Main BI Telemetry action handler.
 * Returns true if action matched and a JSON response was sent, false otherwise.
 */
function admin_handle_bi_action(string $action, string $method, array $in, ?PDO $pdo, ?array $currentUser, string $actor): bool
{
    $allowedActions = admin_bi_allowed_actions();
    if (!in_array($action, $allowedActions, true)) {
        return false;
    }

    // Defensive auth check even if called from another router
    if (!admin_is_authorized($currentUser)) {
        admin_json_response([
            'ok' => false,
            'message' => 'Truy cập bị từ chối: chỉ tài khoản Admin (is_admin=1) mới có quyền xem BI Telemetry.',
        ], 403);
    }

    $method = strtoupper($method);
    if ($method === 'POST') {
        $csrf = $_SERVER['HTTP_X_CSRF_TOKEN'] ?? ($in['csrf_token'] ?? null);
        if (!verify_csrf(is_string($csrf) ? $csrf : null)) {
            admin_json_response([
                'ok' => false,
                'message' => 'CSRF token không hợp lệ hoặc đã hết hạn. Vui lòng tải lại trang.',
            ], 403);
        }
    }

    if (!$pdo) {
        admin_json_response([
            'ok' => true,
            'available' => false,
            'feature_enabled' => false,
            'tables_ready' => false,
            'tables_present' => 0,
            'tables_total' => count(admin_bi_required_tables()),
            'missing_tables' => admin_bi_required_tables(),
            'empty' => true,
            'rows' => [],
            'status_notice' => 'Không thể kết nối cơ sở dữ liệu lúc này. Hệ thống BI tạm thời chưa khả dụng.',
            'generated_at' => date('Y-m-d H:i:s'),
        ], 200);
    }

    $adminId = (int)($currentUser['id'] ?? 0);

    // Rate limit per admin
    if ($action === 'bi_test_alert') {
        if (!admin_bi_rate_limit($adminId, 'bi_test_alert', 1, 30)) {
            admin_json_response([
                'ok' => false,
                'message' => 'Vui lòng chờ 30 giây giữa hai lần gửi cảnh báo thử nghiệm.',
            ], 429);
        }
    } elseif ($method === 'GET') {
        if (!admin_bi_rate_limit($adminId, 'bi_read', 30, 60)) {
            admin_json_response([
                'ok' => false,
                'message' => 'Thao tác quá nhanh. Vui lòng thử lại sau ít giây.',
            ], 429);
        }
    }

    // Strict input allowlists
    $days = (int)($in['days'] ?? 30);
    if (!in_array($days, [7, 14, 30, 60, 90], true)) {
        $days = 30;
    }
    $tier = strtoupper(trim((string)($in['payer_tier'] ?? ($in['cohort'] ?? 'ALL'))));
    if (!in_array($tier, ['ALL', 'F2P', 'DOLPHIN', 'WHALE'], true)) {
        $tier = 'ALL';
    }
    $sevFilter = strtoupper(trim((string)($in['severity'] ?? 'ALL')));
    if (!in_array($sevFilter, ['ALL', 'INFO', 'AMBER', 'RED'], true)) {
        $sevFilter = 'ALL';
    }

    $tblInfo = admin_bi_inspect_tables($pdo);
    $featureEnabled = admin_bi_is_feature_enabled($pdo, $tblInfo['web_event_state_ready']);
    $tblMap = $tblInfo['map'];

    try {
        switch ($action) {
            // =================================================================
            // 1. OVERVIEW KPIs (GET)
            // =================================================================
            case 'bi_overview': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_overview_{$days}_{$tier}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $dauSeries = [];
                $retention = ['d1_pct' => null, 'd3_pct' => null, 'd7_pct' => null, 'd14_pct' => null, 'd30_pct' => null, 'cohort_size' => 0];
                $econ = null;
                $thdAdoption = ['endgame_dau' => 0, 'thd_any_pct' => 0.0, 'thd_4p_pct' => 0.0, 'thd_5p_pct' => 0.0];
                $bossThd5pShare = null;
                $alertCounts = ['RED' => 0, 'AMBER' => 0, 'INFO' => 0];

                if (!empty($tblMap['player_retention_daily'])) {
                    $dauSeries = admin_bi_fetch_dau_series($pdo, $days, $tier);
                    $tierSql = ($tier !== 'ALL') ? ' AND payer_tier = ?' : '';
                    $tParams = ($tier !== 'ALL') ? [$days, $tier] : [$days];
                    $stmt = $pdo->prepare(
                        "SELECT
                            COUNT(DISTINCT account_id) AS endgame_dau,
                            ROUND(100.0 * COUNT(DISTINCT CASE WHEN skh_thd_pieces >= 1 THEN account_id END) / NULLIF(COUNT(DISTINCT account_id), 0), 2) AS thd_any_pct,
                            ROUND(100.0 * COUNT(DISTINCT CASE WHEN skh_thd_pieces = 4 THEN account_id END) / NULLIF(COUNT(DISTINCT account_id), 0), 2) AS thd_4p_pct,
                            ROUND(100.0 * COUNT(DISTINCT CASE WHEN skh_thd_pieces = 5 THEN account_id END) / NULLIF(COUNT(DISTINCT account_id), 0), 2) AS thd_5p_pct
                         FROM player_retention_daily
                         WHERE reached_15b = 1
                           AND activity_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY){$tierSql}
                         LIMIT 1"
                    );
                    $stmt->execute($tParams);
                    $thRow = $stmt->fetch(PDO::FETCH_ASSOC);
                    if (is_array($thRow)) {
                        $thdAdoption = [
                            'endgame_dau' => (int)($thRow['endgame_dau'] ?? 0),
                            'thd_any_pct' => (float)($thRow['thd_any_pct'] ?? 0),
                            'thd_4p_pct' => (float)($thRow['thd_4p_pct'] ?? 0),
                            'thd_5p_pct' => (float)($thRow['thd_5p_pct'] ?? 0),
                        ];
                    }
                }

                if (!empty($tblMap['cohort_retention_summary'])) {
                    $stmt = $pdo->prepare(
                        "SELECT
                            SUM(cohort_size) AS total_size,
                            ROUND(100.0 * SUM(d1_retained) / NULLIF(SUM(cohort_size), 0), 1) AS d1_pct,
                            ROUND(100.0 * SUM(d3_retained) / NULLIF(SUM(cohort_size), 0), 1) AS d3_pct,
                            ROUND(100.0 * SUM(d7_retained) / NULLIF(SUM(cohort_size), 0), 1) AS d7_pct,
                            ROUND(100.0 * SUM(d14_retained) / NULLIF(SUM(cohort_size), 0), 1) AS d14_pct,
                            ROUND(100.0 * SUM(d30_retained) / NULLIF(SUM(cohort_size), 0), 1) AS d30_pct
                         FROM cohort_retention_summary
                         WHERE payer_tier = ?
                           AND cohort_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                         LIMIT 1"
                    );
                    $stmt->execute([$tier, $days]);
                    $cRow = $stmt->fetch(PDO::FETCH_ASSOC);
                    if (is_array($cRow) && (int)($cRow['total_size'] ?? 0) > 0) {
                        $retention = [
                            'cohort_size' => (int)$cRow['total_size'],
                            'd1_pct' => $cRow['d1_pct'] !== null ? (float)$cRow['d1_pct'] : null,
                            'd3_pct' => $cRow['d3_pct'] !== null ? (float)$cRow['d3_pct'] : null,
                            'd7_pct' => $cRow['d7_pct'] !== null ? (float)$cRow['d7_pct'] : null,
                            'd14_pct' => $cRow['d14_pct'] !== null ? (float)$cRow['d14_pct'] : null,
                            'd30_pct' => $cRow['d30_pct'] !== null ? (float)$cRow['d30_pct'] : null,
                        ];
                    }
                }

                if (!empty($tblMap['economy_daily_snapshot'])) {
                    $stmt = $pdo->prepare(
                        "SELECT snap_date, cohort, gold_supply, tv_457_supply, gem_supply, liq_37m_gold_eq,
                                ratio_vs_d15_gold, ratio_vs_d15_tv, ratio_vs_d15_gem, ratio_vs_d15_liq37m,
                                tv_faucet_suspicious, health_status
                         FROM economy_daily_snapshot
                         WHERE cohort = ?
                         ORDER BY snap_date DESC
                         LIMIT 1"
                    );
                    $stmt->execute([$tier]);
                    $eRow = $stmt->fetch(PDO::FETCH_ASSOC);
                    if (is_array($eRow)) {
                        $econ = [
                            'snap_date' => (string)$eRow['snap_date'],
                            'cohort' => (string)$eRow['cohort'],
                            'gold_supply' => (int)$eRow['gold_supply'],
                            'tv_457_supply' => (int)$eRow['tv_457_supply'],
                            'gem_supply' => (int)$eRow['gem_supply'],
                            'liq_37m_gold_eq' => (int)$eRow['liq_37m_gold_eq'],
                            'ratio_vs_d15_gold' => $eRow['ratio_vs_d15_gold'] !== null ? (float)$eRow['ratio_vs_d15_gold'] : null,
                            'ratio_vs_d15_tv' => $eRow['ratio_vs_d15_tv'] !== null ? (float)$eRow['ratio_vs_d15_tv'] : null,
                            'ratio_vs_d15_gem' => $eRow['ratio_vs_d15_gem'] !== null ? (float)$eRow['ratio_vs_d15_gem'] : null,
                            'ratio_vs_d15_liq37m' => $eRow['ratio_vs_d15_liq37m'] !== null ? (float)$eRow['ratio_vs_d15_liq37m'] : null,
                            'tv_faucet_suspicious' => (int)($eRow['tv_faucet_suspicious'] ?? 0),
                            'health_status' => (string)($eRow['health_status'] ?? 'GREEN'),
                        ];
                    }
                }

                if (!empty($tblMap['boss_activity_hourly'])) {
                    $stmt = $pdo->prepare(
                        "SELECT SUM(kills) AS total_kills, SUM(kills_thd_5p) AS thd5_kills
                         FROM boss_activity_hourly
                         WHERE bucket_hour >= DATE_SUB(NOW(), INTERVAL 7 DAY)
                         LIMIT 1"
                    );
                    $stmt->execute();
                    $bRow = $stmt->fetch(PDO::FETCH_ASSOC);
                    if (is_array($bRow) && (int)($bRow['total_kills'] ?? 0) > 0) {
                        $bossThd5pShare = round(100.0 * (int)$bRow['thd5_kills'] / (int)$bRow['total_kills'], 1);
                    }
                }

                if (!empty($tblMap['bi_alert_history'])) {
                    $stmt = $pdo->prepare(
                        "SELECT severity, COUNT(*) AS cnt
                         FROM bi_alert_history
                         WHERE created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)
                         GROUP BY severity"
                    );
                    $stmt->execute();
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $ar) {
                        $sev = strtoupper((string)$ar['severity']);
                        if (array_key_exists($sev, $alertCounts)) {
                            $alertCounts[$sev] = (int)$ar['cnt'];
                        }
                    }
                }

                $revenue = admin_bi_fetch_revenue_series($pdo, $tblInfo, $days);
                $latestDau = !empty($dauSeries) ? $dauSeries[count($dauSeries) - 1] : ['dau' => 0, 'wau' => 0, 'mau' => 0, 'stickiness_pct' => 0.0, 'date' => null];
                $empty = (empty($dauSeries) && $econ === null && $retention['cohort_size'] === 0);

                $payload = array_merge(['ok' => true, 'days' => $days, 'payer_tier' => $tier, 'empty' => $empty], $meta, [
                    'latest_activity' => $latestDau,
                    'dau_series' => $dauSeries,
                    'retention' => $retention,
                    'revenue' => $revenue,
                    'economy_latest' => $econ,
                    'thd_adoption' => $thdAdoption,
                    'boss_thd5p_share_pct' => $bossThd5pShare,
                    'alert_counts_7d' => $alertCounts,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 2. COHORT RETENTION HEATMAP (GET)
            // =================================================================
            case 'bi_retention_cohort': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_cohort_{$days}_{$tier}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $rows = [];
                if (!empty($tblMap['cohort_retention_summary'])) {
                    $stmt = $pdo->prepare(
                        "SELECT
                            cohort_date,
                            payer_tier,
                            cohort_size,
                            d1_retained,
                            d3_retained,
                            d7_retained,
                            d14_retained,
                            d30_retained,
                            reached_15b_d7,
                            ROUND(100.0 * d1_retained / NULLIF(cohort_size, 0), 1) AS d1_pct,
                            ROUND(100.0 * d3_retained / NULLIF(cohort_size, 0), 1) AS d3_pct,
                            ROUND(100.0 * d7_retained / NULLIF(cohort_size, 0), 1) AS d7_pct,
                            ROUND(100.0 * d14_retained / NULLIF(cohort_size, 0), 1) AS d14_pct,
                            ROUND(100.0 * d30_retained / NULLIF(cohort_size, 0), 1) AS d30_pct,
                            ROUND(100.0 * reached_15b_d7 / NULLIF(cohort_size, 0), 1) AS gate_15b_d7_pct
                         FROM cohort_retention_summary
                         WHERE payer_tier = ?
                           AND cohort_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                         ORDER BY cohort_date DESC
                         LIMIT 90"
                    );
                    $stmt->execute([$tier, $days]);
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                        $rows[] = [
                            'cohort_date' => (string)$r['cohort_date'],
                            'payer_tier' => (string)$r['payer_tier'],
                            'cohort_size' => (int)$r['cohort_size'],
                            'd1_retained' => (int)$r['d1_retained'],
                            'd3_retained' => (int)$r['d3_retained'],
                            'd7_retained' => (int)$r['d7_retained'],
                            'd14_retained' => (int)$r['d14_retained'],
                            'd30_retained' => (int)$r['d30_retained'],
                            'reached_15b_d7' => (int)$r['reached_15b_d7'],
                            'd1_pct' => $r['d1_pct'] !== null ? (float)$r['d1_pct'] : null,
                            'd3_pct' => $r['d3_pct'] !== null ? (float)$r['d3_pct'] : null,
                            'd7_pct' => $r['d7_pct'] !== null ? (float)$r['d7_pct'] : null,
                            'd14_pct' => $r['d14_pct'] !== null ? (float)$r['d14_pct'] : null,
                            'd30_pct' => $r['d30_pct'] !== null ? (float)$r['d30_pct'] : null,
                            'gate_15b_d7_pct' => $r['gate_15b_d7_pct'] !== null ? (float)$r['gate_15b_d7_pct'] : null,
                        ];
                    }
                }

                $payload = array_merge(['ok' => true, 'days' => $days, 'payer_tier' => $tier, 'empty' => empty($rows)], $meta, [
                    'rows' => $rows,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 3. NEWBIE FUNNEL 0 -> 15B SM (GET)
            // =================================================================
            case 'bi_newbie_funnel': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_funnel_{$days}_{$tier}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $rows = [];
                $totals = [
                    's0_signup' => 0,
                    's1_40k_sm' => 0,
                    's2_600k_clan' => 0,
                    's3_2b_fide' => 0,
                    's4_nv28_mabu' => 0,
                    's5_15b_gate' => 0,
                ];

                if (!empty($tblMap['player_retention_daily'])) {
                    $tierSql = ($tier !== 'ALL') ? ' AND payer_tier = ?' : '';
                    $params = [$days];
                    if ($tier !== 'ALL') {
                        $params[] = $tier;
                    }
                    $sql = "SELECT
                                t.cohort_date,
                                COUNT(DISTINCT t.account_id) AS s0_signup,
                                COUNT(DISTINCT CASE WHEN t.max_power_snap >= 40000 OR t.max_task_id >= 8 THEN t.account_id END) AS s1_40k_sm,
                                COUNT(DISTINCT CASE WHEN (t.max_power_snap >= 600000 AND t.in_clan = 1) OR t.max_task_id >= 12 THEN t.account_id END) AS s2_600k_clan,
                                COUNT(DISTINCT CASE WHEN t.max_power_snap >= 2000000000 OR t.max_task_id >= 21 THEN t.account_id END) AS s3_2b_fide,
                                COUNT(DISTINCT CASE WHEN t.max_task_id >= 28 THEN t.account_id END) AS s4_nv28_mabu,
                                COUNT(DISTINCT CASE WHEN t.reached_15b = 1 THEN t.account_id END) AS s5_15b_gate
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
                                  AND cohort_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY){$tierSql}
                                GROUP BY account_id, cohort_date
                            ) t
                            GROUP BY t.cohort_date
                            ORDER BY t.cohort_date DESC
                            LIMIT 60";
                    $stmt = $pdo->prepare($sql);
                    $stmt->execute($params);
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                        $row = [
                            'cohort_date' => (string)$r['cohort_date'],
                            's0_signup' => (int)$r['s0_signup'],
                            's1_40k_sm' => (int)$r['s1_40k_sm'],
                            's2_600k_clan' => (int)$r['s2_600k_clan'],
                            's3_2b_fide' => (int)$r['s3_2b_fide'],
                            's4_nv28_mabu' => (int)$r['s4_nv28_mabu'],
                            's5_15b_gate' => (int)$r['s5_15b_gate'],
                        ];
                        foreach ($totals as $k => $v) {
                            $totals[$k] += $row[$k];
                        }
                        $rows[] = $row;
                    }
                }

                $stages = [
                    ['key' => 's0_signup', 'label' => 'D0: Tạo tài khoản (0 SM)', 'count' => $totals['s0_signup']],
                    ['key' => 's1_40k_sm', 'label' => 'D0: NV 8 (40K SM)', 'count' => $totals['s1_40k_sm']],
                    ['key' => 's2_600k_clan', 'label' => 'D1: NV 12 (600K SM + Bang)', 'count' => $totals['s2_600k_clan']],
                    ['key' => 's3_2b_fide', 'label' => 'D2-D3: NV 21 (2 Tỷ SM, Fide)', 'count' => $totals['s3_2b_fide']],
                    ['key' => 's4_nv28_mabu', 'label' => 'D4-D5: NV 28 (Mabư 12h)', 'count' => $totals['s4_nv28_mabu']],
                    ['key' => 's5_15b_gate', 'label' => 'D6-D7: Cổng 15 Tỷ SM (Endgame)', 'count' => $totals['s5_15b_gate']],
                ];

                $payload = array_merge(['ok' => true, 'days' => $days, 'payer_tier' => $tier, 'empty' => ($totals['s0_signup'] === 0)], $meta, [
                    'totals' => $totals,
                    'stages' => $stages,
                    'rows' => $rows,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 4. ECONOMY HEALTH & FAUCET/SINK (GET)
            // =================================================================
            case 'bi_economy_health': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_econ_{$days}_{$tier}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $rows = [];
                $percentiles = [];
                if (!empty($tblMap['economy_daily_snapshot'])) {
                    $stmt = $pdo->prepare(
                        "SELECT
                            snap_date,
                            cohort,
                            active_accounts,
                            gold_supply,
                            tv_457_supply,
                            gem_supply,
                            ruby_supply,
                            liq_37m_gold_eq,
                            (gold_faucet_mob + gold_faucet_quest + gold_faucet_other) AS total_gold_faucet,
                            (gold_sink_combine + gold_sink_ascension + gold_sink_consign_tax + gold_sink_black_market) AS total_gold_sink,
                            (tv_faucet_boss + tv_faucet_event + tv_faucet_suspicious) AS total_tv_faucet,
                            (tv_sink_pet2 + tv_sink_black_market + tv_sink_consign_tax) AS total_tv_sink,
                            tv_faucet_suspicious,
                            gem_faucet_total,
                            gem_sink_total,
                            ruby_sink_bm,
                            p50_liq_37m,
                            p90_liq_37m,
                            p99_liq_37m,
                            avg_gold_per_cap,
                            avg_tv_per_cap,
                            avg_gem_per_cap,
                            ratio_vs_d15_gold,
                            ratio_vs_d15_tv,
                            ratio_vs_d15_gem,
                            ratio_vs_d15_liq37m,
                            CASE
                                WHEN tv_faucet_suspicious > 0 THEN 'RED'
                                WHEN ratio_vs_d15_liq37m IS NULL THEN 'GREEN'
                                WHEN ratio_vs_d15_liq37m < 0.800 THEN 'RED'
                                WHEN ratio_vs_d15_liq37m < 1.200 THEN 'AMBER'
                                WHEN ratio_vs_d15_liq37m <= 1.900 THEN 'GREEN'
                                WHEN ratio_vs_d15_liq37m <= 2.500 THEN 'AMBER'
                                ELSE 'RED'
                            END AS computed_health_status
                         FROM economy_daily_snapshot
                         WHERE cohort = ?
                           AND snap_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                         ORDER BY snap_date ASC
                         LIMIT 95"
                    );
                    $stmt->execute([$tier, $days]);
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                        $rows[] = [
                            'snap_date' => (string)$r['snap_date'],
                            'cohort' => (string)$r['cohort'],
                            'active_accounts' => (int)$r['active_accounts'],
                            'gold_supply' => (int)$r['gold_supply'],
                            'tv_457_supply' => (int)$r['tv_457_supply'],
                            'gem_supply' => (int)$r['gem_supply'],
                            'ruby_supply' => (int)$r['ruby_supply'],
                            'liq_37m_gold_eq' => (int)$r['liq_37m_gold_eq'],
                            'total_gold_faucet' => (int)$r['total_gold_faucet'],
                            'total_gold_sink' => (int)$r['total_gold_sink'],
                            'total_tv_faucet' => (int)$r['total_tv_faucet'],
                            'total_tv_sink' => (int)$r['total_tv_sink'],
                            'tv_faucet_suspicious' => (int)$r['tv_faucet_suspicious'],
                            'gem_faucet_total' => (int)$r['gem_faucet_total'],
                            'gem_sink_total' => (int)$r['gem_sink_total'],
                            'ruby_sink_bm' => (int)$r['ruby_sink_bm'],
                            'p50_liq_37m' => (int)$r['p50_liq_37m'],
                            'p90_liq_37m' => (int)$r['p90_liq_37m'],
                            'p99_liq_37m' => (int)$r['p99_liq_37m'],
                            'avg_gold_per_cap' => (int)$r['avg_gold_per_cap'],
                            'avg_tv_per_cap' => (float)$r['avg_tv_per_cap'],
                            'avg_gem_per_cap' => (float)$r['avg_gem_per_cap'],
                            'ratio_vs_d15_gold' => $r['ratio_vs_d15_gold'] !== null ? (float)$r['ratio_vs_d15_gold'] : null,
                            'ratio_vs_d15_tv' => $r['ratio_vs_d15_tv'] !== null ? (float)$r['ratio_vs_d15_tv'] : null,
                            'ratio_vs_d15_gem' => $r['ratio_vs_d15_gem'] !== null ? (float)$r['ratio_vs_d15_gem'] : null,
                            'ratio_vs_d15_liq37m' => $r['ratio_vs_d15_liq37m'] !== null ? (float)$r['ratio_vs_d15_liq37m'] : null,
                            'computed_health_status' => (string)$r['computed_health_status'],
                        ];
                    }

                    // Latest wealth distribution across all cohorts
                    $pStmt = $pdo->query(
                        "SELECT e.snap_date, e.cohort, e.active_accounts,
                                e.avg_gold_per_cap, e.avg_tv_per_cap, e.avg_gem_per_cap,
                                e.p50_liq_37m, e.p90_liq_37m, e.p99_liq_37m
                         FROM economy_daily_snapshot e
                         INNER JOIN (
                             SELECT cohort, MAX(snap_date) AS max_date
                             FROM economy_daily_snapshot
                             GROUP BY cohort
                         ) m ON m.cohort = e.cohort AND m.max_date = e.snap_date
                         ORDER BY FIELD(e.cohort, 'ALL', 'F2P', 'DOLPHIN', 'WHALE')
                         LIMIT 4"
                    );
                    if ($pStmt) {
                        foreach ($pStmt->fetchAll(PDO::FETCH_ASSOC) as $pr) {
                            $percentiles[] = [
                                'snap_date' => (string)$pr['snap_date'],
                                'cohort' => (string)$pr['cohort'],
                                'active_accounts' => (int)$pr['active_accounts'],
                                'avg_gold_per_cap' => (int)$pr['avg_gold_per_cap'],
                                'avg_tv_per_cap' => (float)$pr['avg_tv_per_cap'],
                                'avg_gem_per_cap' => (float)$pr['avg_gem_per_cap'],
                                'p50_liq_37m' => (int)$pr['p50_liq_37m'],
                                'p90_liq_37m' => (int)$pr['p90_liq_37m'],
                                'p99_liq_37m' => (int)$pr['p99_liq_37m'],
                            ];
                        }
                    }
                }

                $latest = !empty($rows) ? $rows[count($rows) - 1] : null;
                $payload = array_merge(['ok' => true, 'days' => $days, 'payer_tier' => $tier, 'empty' => empty($rows)], $meta, [
                    'latest' => $latest,
                    'rows' => $rows,
                    'percentiles' => $percentiles,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 5. FEATURE_* ADOPTION & IMPACT (GET)
            // =================================================================
            case 'bi_feature_adoption': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_feat_{$days}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $rows = [];
                if (!empty($tblMap['feature_usage_daily'])) {
                    $stmt = $pdo->prepare(
                        "SELECT
                            f.stat_date,
                            f.feature_key,
                            f.is_enabled,
                            f.dau_eligible,
                            f.dau_users,
                            f.adoption_pct,
                            f.tx_count,
                            f.gold_sunk,
                            f.tv_sunk,
                            f.gem_sunk,
                            f.avg_session_delta_min,
                            f.d7_retention_lift_pp
                         FROM feature_usage_daily f
                         INNER JOIN (
                             SELECT feature_key, MAX(stat_date) AS max_date
                             FROM feature_usage_daily
                             WHERE stat_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                             GROUP BY feature_key
                         ) m ON m.feature_key = f.feature_key AND m.max_date = f.stat_date
                         ORDER BY f.is_enabled DESC, f.adoption_pct DESC, f.feature_key ASC
                         LIMIT 60"
                    );
                    $stmt->execute([$days]);
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                        $rows[] = [
                            'stat_date' => (string)$r['stat_date'],
                            'feature_key' => (string)$r['feature_key'],
                            'is_enabled' => ((int)$r['is_enabled']) === 1,
                            'dau_eligible' => (int)$r['dau_eligible'],
                            'dau_users' => (int)$r['dau_users'],
                            'adoption_pct' => (float)$r['adoption_pct'],
                            'tx_count' => (int)$r['tx_count'],
                            'gold_sunk' => (int)$r['gold_sunk'],
                            'tv_sunk' => (int)$r['tv_sunk'],
                            'gem_sunk' => (int)$r['gem_sunk'],
                            'avg_session_delta_min' => (float)$r['avg_session_delta_min'],
                            'd7_retention_lift_pp' => (float)$r['d7_retention_lift_pp'],
                        ];
                    }
                }

                $payload = array_merge(['ok' => true, 'days' => $days, 'empty' => empty($rows)], $meta, [
                    'rows' => $rows,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 6. BOSS ENDGAME CADENCE & THD 5P SHARE (GET)
            // =================================================================
            case 'bi_boss_cadence': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_boss_{$days}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $rows = [];
                if (!empty($tblMap['boss_activity_hourly'])) {
                    $stmt = $pdo->prepare(
                        "SELECT
                            boss_id,
                            boss_name,
                            SUM(spawns) AS total_spawns,
                            SUM(kills) AS total_kills,
                            ROUND(SUM(avg_ttk_sec * kills) / NULLIF(SUM(kills), 0), 1) AS weighted_avg_ttk_sec,
                            SUM(kills_classic_a) AS kills_classic_a,
                            SUM(kills_midlate_b) AS kills_midlate_b,
                            SUM(kills_thd_4p) AS kills_thd_4p,
                            SUM(kills_thd_5p) AS kills_thd_5p,
                            ROUND(100.0 * SUM(kills_thd_4p) / NULLIF(SUM(kills), 0), 1) AS thd_4p_share_pct,
                            ROUND(100.0 * SUM(kills_thd_5p) / NULLIF(SUM(kills), 0), 1) AS thd_5p_share_pct,
                            SUM(rare_drops_count) AS rare_drops,
                            SUM(tv_457_dropped) AS tv_dropped
                         FROM boss_activity_hourly
                         WHERE bucket_hour >= DATE_SUB(NOW(), INTERVAL ? DAY)
                         GROUP BY boss_id, boss_name
                         ORDER BY total_kills DESC
                         LIMIT 50"
                    );
                    $stmt->execute([$days]);
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                        $rows[] = [
                            'boss_id' => (int)$r['boss_id'],
                            'boss_name' => (string)$r['boss_name'],
                            'total_spawns' => (int)$r['total_spawns'],
                            'total_kills' => (int)$r['total_kills'],
                            'weighted_avg_ttk_sec' => (float)($r['weighted_avg_ttk_sec'] ?? 0),
                            'kills_classic_a' => (int)$r['kills_classic_a'],
                            'kills_midlate_b' => (int)$r['kills_midlate_b'],
                            'kills_thd_4p' => (int)$r['kills_thd_4p'],
                            'kills_thd_5p' => (int)$r['kills_thd_5p'],
                            'thd_4p_share_pct' => (float)($r['thd_4p_share_pct'] ?? 0),
                            'thd_5p_share_pct' => (float)($r['thd_5p_share_pct'] ?? 0),
                            'rare_drops' => (int)$r['rare_drops'],
                            'tv_dropped' => (int)$r['tv_dropped'],
                        ];
                    }
                }

                $payload = array_merge(['ok' => true, 'days' => $days, 'empty' => empty($rows)], $meta, [
                    'rows' => $rows,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 7. CHURN RISK QUEUE & ALERT HISTORY (GET)
            // =================================================================
            case 'bi_churn_alerts': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $cacheKey = "bi_churn_{$days}_{$sevFilter}";
                $cached = admin_bi_cache_read($cacheKey, 60);
                if ($cached !== null) {
                    $cached['cached'] = true;
                    admin_json_response($cached);
                }

                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $alerts = [];
                $churnQueue = [];

                if (!empty($tblMap['bi_alert_history'])) {
                    if ($sevFilter !== 'ALL') {
                        $stmt = $pdo->prepare(
                            "SELECT id, metric_key, severity, observed_value, threshold_desc, summary_vi, suggested_action, dispatched_to, created_at
                             FROM bi_alert_history
                             WHERE severity = ? AND created_at >= DATE_SUB(NOW(), INTERVAL ? DAY)
                             ORDER BY created_at DESC, id DESC
                             LIMIT 60"
                        );
                        $stmt->execute([$sevFilter, $days]);
                    } else {
                        $stmt = $pdo->prepare(
                            "SELECT id, metric_key, severity, observed_value, threshold_desc, summary_vi, suggested_action, dispatched_to, created_at
                             FROM bi_alert_history
                             WHERE created_at >= DATE_SUB(NOW(), INTERVAL ? DAY)
                             ORDER BY created_at DESC, id DESC
                             LIMIT 60"
                        );
                        $stmt->execute([$days]);
                    }
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $a) {
                        $alerts[] = [
                            'id' => (int)$a['id'],
                            'metric_key' => (string)$a['metric_key'],
                            'severity' => (string)$a['severity'],
                            'observed_value' => (float)$a['observed_value'],
                            'threshold_desc' => (string)$a['threshold_desc'],
                            'summary_vi' => (string)$a['summary_vi'],
                            'suggested_action' => (string)$a['suggested_action'],
                            'dispatched_to' => (string)$a['dispatched_to'],
                            'created_at' => (string)$a['created_at'],
                        ];
                    }
                }

                if (!empty($tblMap['player_retention_daily'])) {
                    $stmt = $pdo->prepare(
                        "SELECT
                            r.account_id,
                            CASE MAX(CASE r.payer_tier WHEN 'WHALE' THEN 3 WHEN 'DOLPHIN' THEN 2 ELSE 1 END)
                                WHEN 3 THEN 'WHALE'
                                WHEN 2 THEN 'DOLPHIN'
                                ELSE 'F2P'
                            END AS payer_tier,
                            MAX(r.activity_date) AS last_active_date,
                            DATEDIFF(CURDATE(), MAX(r.activity_date)) AS idle_days,
                            MAX(r.max_power_snap) AS peak_power,
                            MAX(r.skh_thd_pieces) AS thd_pieces
                         FROM player_retention_daily r
                         WHERE r.activity_date >= DATE_SUB(CURDATE(), INTERVAL 45 DAY)
                           AND (r.payer_tier IN ('DOLPHIN','WHALE') OR r.reached_15b = 1)
                         GROUP BY r.account_id
                         HAVING
                            (payer_tier = 'WHALE' AND idle_days >= 3)
                            OR (payer_tier = 'DOLPHIN' AND idle_days >= 5)
                            OR (payer_tier = 'F2P' AND idle_days >= 7)
                         ORDER BY FIELD(payer_tier, 'WHALE', 'DOLPHIN', 'F2P'), idle_days DESC
                         LIMIT 100"
                    );
                    $stmt->execute();
                    foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $c) {
                        $churnQueue[] = [
                            'account_id' => (int)$c['account_id'],
                            'payer_tier' => (string)$c['payer_tier'],
                            'last_active_date' => (string)$c['last_active_date'],
                            'idle_days' => (int)$c['idle_days'],
                            'peak_power' => (int)$c['peak_power'],
                            'thd_pieces' => (int)$c['thd_pieces'],
                        ];
                    }
                }

                $payload = array_merge(['ok' => true, 'days' => $days, 'severity' => $sevFilter, 'empty' => (empty($alerts) && empty($churnQueue))], $meta, [
                    'alerts' => $alerts,
                    'churn_queue' => $churnQueue,
                ]);
                admin_bi_cache_write($cacheKey, $payload);
                admin_json_response($payload);
                return true;
            }

            // =================================================================
            // 8. ALERT RULES GET (GET)
            // =================================================================
            case 'bi_alert_rules_get': {
                if ($method !== 'GET') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ GET.'], 405);
                }
                $meta = admin_bi_build_meta($tblInfo, $featureEnabled, false);
                $rows = [];
                if (!empty($tblMap['bi_alert_rules'])) {
                    $stmt = $pdo->query(
                        "SELECT metric_key, label_vi, comparator, amber_min, amber_max, red_min, red_max,
                                cooldown_sec, channel, enabled, updated_by, updated_at
                         FROM bi_alert_rules
                         ORDER BY metric_key ASC
                         LIMIT 100"
                    );
                    if ($stmt) {
                        foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                            $rows[] = [
                                'metric_key' => (string)$r['metric_key'],
                                'label_vi' => (string)$r['label_vi'],
                                'comparator' => (string)$r['comparator'],
                                'amber_min' => $r['amber_min'] !== null ? (float)$r['amber_min'] : null,
                                'amber_max' => $r['amber_max'] !== null ? (float)$r['amber_max'] : null,
                                'red_min' => $r['red_min'] !== null ? (float)$r['red_min'] : null,
                                'red_max' => $r['red_max'] !== null ? (float)$r['red_max'] : null,
                                'cooldown_sec' => (int)$r['cooldown_sec'],
                                'channel' => (string)$r['channel'],
                                'enabled' => ((int)$r['enabled']) === 1,
                                'updated_by' => (string)$r['updated_by'],
                                'updated_at' => (string)$r['updated_at'],
                            ];
                        }
                    }
                }
                admin_json_response(array_merge(['ok' => true, 'empty' => empty($rows)], $meta, ['rows' => $rows]));
                return true;
            }

            // =================================================================
            // 9. ALERT RULE SAVE (POST + CSRF)
            // =================================================================
            case 'bi_alert_rule_save': {
                if ($method !== 'POST') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
                }
                if (empty($tblMap['bi_alert_rules'])) {
                    admin_json_response([
                        'ok' => false,
                        'tables_ready' => false,
                        'message' => 'Chưa tạo bảng bi_alert_rules. Vui lòng chạy migration Sprint 9 trước.',
                    ], 200);
                }

                $metricKey = strtoupper(trim((string)($in['metric_key'] ?? '')));
                if (!preg_match('/^[A-Z0-9_]{3,64}$/', $metricKey)) {
                    admin_json_response(['ok' => false, 'message' => 'metric_key không hợp lệ.'], 422);
                }
                $labelVi = trim((string)($in['label_vi'] ?? ''));
                if ($labelVi === '' || mb_strlen($labelVi, 'UTF-8') > 120) {
                    admin_json_response(['ok' => false, 'message' => 'Nhãn cảnh báo phải từ 1–120 ký tự.'], 422);
                }
                $comparator = strtoupper(trim((string)($in['comparator'] ?? 'GT')));
                if (!in_array($comparator, ['GT', 'LT', 'OUTSIDE_RANGE'], true)) {
                    admin_json_response(['ok' => false, 'message' => 'comparator không hợp lệ.'], 422);
                }
                $channel = strtoupper(trim((string)($in['channel'] ?? 'BOTH')));
                if (!in_array($channel, ['NONE', 'DISCORD', 'TELEGRAM', 'BOTH'], true)) {
                    admin_json_response(['ok' => false, 'message' => 'Kênh thông báo không hợp lệ.'], 422);
                }

                $ambMin = admin_bi_validate_nullable_decimal($in['amber_min'] ?? null);
                $ambMax = admin_bi_validate_nullable_decimal($in['amber_max'] ?? null);
                $redMin = admin_bi_validate_nullable_decimal($in['red_min'] ?? null);
                $redMax = admin_bi_validate_nullable_decimal($in['red_max'] ?? null);
                if (!$ambMin['ok'] || !$ambMax['ok'] || !$redMin['ok'] || !$redMax['ok']) {
                    admin_json_response(['ok' => false, 'message' => 'Giá trị ngưỡng phải là số hợp lệ.'], 422);
                }
                if ($ambMin['val'] !== null && $ambMax['val'] !== null && $ambMin['val'] >= $ambMax['val']) {
                    admin_json_response(['ok' => false, 'message' => 'amber_min phải nhỏ hơn amber_max.'], 422);
                }
                if ($redMin['val'] !== null && $redMax['val'] !== null && $redMin['val'] >= $redMax['val']) {
                    admin_json_response(['ok' => false, 'message' => 'red_min phải nhỏ hơn red_max.'], 422);
                }

                $cooldownSec = (int)($in['cooldown_sec'] ?? 900);
                $cooldownSec = max(60, min(86400, $cooldownSec));
                $enabled = !empty($in['enabled']) ? 1 : 0;
                $safeActor = substr($actor, 0, 32);

                $stmt = $pdo->prepare(
                    "INSERT INTO bi_alert_rules
                        (metric_key, label_vi, comparator, amber_min, amber_max, red_min, red_max, cooldown_sec, channel, enabled, updated_by)
                     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                     ON DUPLICATE KEY UPDATE
                        label_vi = VALUES(label_vi),
                        comparator = VALUES(comparator),
                        amber_min = VALUES(amber_min),
                        amber_max = VALUES(amber_max),
                        red_min = VALUES(red_min),
                        red_max = VALUES(red_max),
                        cooldown_sec = VALUES(cooldown_sec),
                        channel = VALUES(channel),
                        enabled = VALUES(enabled),
                        updated_by = VALUES(updated_by)"
                );
                $stmt->execute([
                    $metricKey,
                    $labelVi,
                    $comparator,
                    $ambMin['val'],
                    $ambMax['val'],
                    $redMin['val'],
                    $redMax['val'],
                    $cooldownSec,
                    $channel,
                    $enabled,
                    $safeActor,
                ]);

                admin_bi_cache_clear();
                admin_audit_log($actor, 'bi_alert', "Cập nhật rule {$metricKey} (channel={$channel}, enabled={$enabled}, cooldown={$cooldownSec}s)");
                admin_json_response([
                    'ok' => true,
                    'metric_key' => $metricKey,
                    'message' => "Đã lưu quy tắc cảnh báo {$metricKey}.",
                ]);
                return true;
            }

            // =================================================================
            // 10. TEST OPS ALERT (POST + CSRF + 30s rate-limit)
            // =================================================================
            case 'bi_test_alert': {
                if ($method !== 'POST') {
                    admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
                }
                $metricKey = strtoupper(trim((string)($in['metric_key'] ?? 'ECON_D90_D15_LIQ37M')));
                if (!preg_match('/^[A-Z0-9_]{3,64}$/', $metricKey)) {
                    $metricKey = 'ECON_D90_D15_LIQ37M';
                }
                $channel = strtoupper(trim((string)($in['channel'] ?? 'BOTH')));
                if (!in_array($channel, ['DISCORD', 'TELEGRAM', 'BOTH'], true)) {
                    $channel = 'BOTH';
                }

                $preview = [
                    'metric_key' => $metricKey,
                    'severity' => 'INFO',
                    'channel' => $channel,
                    'title' => '[TEST] NRO Admin BI Telemetry',
                    'body' => 'Kiểm tra kết nối cảnh báo từ Web Admin BI (môi trường ' . strtoupper(APP_ENV) . ').',
                    'triggered_by' => $actor,
                    'time' => date('Y-m-d H:i:s'),
                ];

                $dispatched = false;
                $bridgeOnline = false;
                $message = 'Java Live Bridge đang tắt — đã tạo bản xem trước cảnh báo nội bộ (chưa gửi ra Discord/Telegram).';

                $health = admin_bridge_health();
                if (!empty($health['online'])) {
                    $bridgeOnline = true;
                    $br = admin_bridge_call('bi_test_alert', $preview, 'POST', $currentUser);
                    $brStatus = (int)($br['status'] ?? 0);
                    $brData = is_array($br['data'] ?? null) ? $br['data'] : [];
                    $brMsg = trim((string)($brData['message'] ?? ''));
                    if (!empty($br['reachable']) && $brStatus >= 200 && $brStatus < 300 && !empty($brData)) {
                        if (!empty($brData['dispatched']) || !empty($brData['ok'])) {
                            $dispatched = true;
                            $message = $brMsg !== ''
                                ? $brMsg
                                : 'Đã chuyển yêu cầu gửi cảnh báo thử nghiệm qua Java Bridge (' . $channel . ').';
                        } elseif (array_key_exists('dispatched', $brData) && $brData['dispatched'] === false) {
                            $dispatched = false;
                            $message = $brMsg !== ''
                                ? $brMsg
                                : 'Java Bridge đã nhận bi_test_alert nhưng OpsAlertNotifier chưa bật (dispatched=false).';
                        } else {
                            $message = $brMsg !== ''
                                ? $brMsg
                                : 'Java Bridge đang online nhưng chưa kích hoạt action bi_test_alert — đã ghi log kiểm tra.';
                        }
                    } else {
                        $message = $brMsg !== ''
                            ? ('Java Bridge phản hồi lỗi (HTTP ' . $brStatus . '): ' . $brMsg)
                            : 'Java Bridge đang online nhưng chưa kích hoạt action bi_test_alert — đã ghi log kiểm tra.';
                    }
                }

                admin_audit_log($actor, 'bi_alert', "Test alert {$metricKey} channel={$channel} dispatched=" . ($dispatched ? '1' : '0'));
                admin_json_response([
                    'ok' => true,
                    'bridge_online' => $bridgeOnline,
                    'dispatched' => $dispatched,
                    'preview' => $preview,
                    'message' => $message,
                ]);
                return true;
            }
        }
    } catch (Throwable $e) {
        error_log('[NRO BI API] action=' . $action . ' err=' . $e->getMessage());
        admin_json_response([
            'ok' => false,
            'error_code' => 'bi_query_failed',
            'feature_enabled' => $featureEnabled,
            'tables_ready' => $tblInfo['tables_ready'],
            'missing_tables' => $tblInfo['missing'],
            'empty' => true,
            'rows' => [],
            'message' => 'Không thể truy vấn dữ liệu BI lúc này. Vui lòng kiểm tra migration bảng rollup hoặc thử lại sau.',
        ], 200);
    }

    return false;
}

// Direct standalone invocation entrypoint (`web/admin/api_bi.php?action=...`)
if (!empty($__biDirectEntry)) {
    admin_require_api($currentUser);

    $__biMethod = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
    $__biAction = trim((string)($_GET['action'] ?? $_POST['action'] ?? ''));
    $__biIn = [];
    if ($__biMethod === 'POST') {
        $__biRaw = file_get_contents('php://input');
        $__biDecoded = is_string($__biRaw) && trim($__biRaw) !== '' ? json_decode($__biRaw, true) : null;
        $__biIn = is_array($__biDecoded) ? $__biDecoded : $_POST;
        if ($__biAction === '' && isset($__biIn['action'])) {
            $__biAction = trim((string)$__biIn['action']);
        }
    } else {
        $__biIn = $_GET;
    }

    $__biActor = (string)($currentUser['username'] ?? 'Admin');
    if ($__biAction === '') {
        $__biAction = 'bi_overview';
    }

    $__biHandled = admin_handle_bi_action($__biAction, $__biMethod, $__biIn, ($pdo instanceof PDO) ? $pdo : null, $currentUser, $__biActor);
    if (!$__biHandled) {
        admin_json_response(['ok' => false, 'message' => 'Action BI không tồn tại.'], 404);
    }
}
