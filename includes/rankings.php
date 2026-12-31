<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

function gender_label(int $gender): string
{
    return match ($gender) {
        0 => 'Trái Đất',
        1 => 'Namếc',
        2 => 'Xayda',
        default => 'Khác',
    };
}

function format_vn_number($num): string
{
    return number_format((int)$num, 0, ',', '.');
}

function format_power_short($num): string
{
    $n = (float)$num;
    if ($n >= 1000000000) {
        return number_format($n / 1000000000, 2, ',', '.') . ' Tỷ';
    }
    if ($n >= 1000000) {
        return number_format($n / 1000000, 2, ',', '.') . ' Tr';
    }
    if ($n >= 1000) {
        return number_format($n / 1000, 1, ',', '.') . ' K';
    }
    return number_format((int)$n, 0, ',', '.');
}

function rankings_cache_dir(): string
{
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    $tag = substr(hash('sha256', __DIR__ . '|' . $secret), 0, 12);
    return sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_cache_' . $tag;
}

function rankings_ensure_cache_dir(string $dir): bool
{
    if (is_link($dir)) {
        return false;
    }
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    return !is_link($dir) && is_dir($dir);
}

function rankings_bucket_limit(int $limit): int
{
    $limit = max(1, min(100, $limit));
    foreach ([10, 20, 50, 100] as $bucket) {
        if ($limit <= $bucket) {
            return $bucket;
        }
    }
    return 100;
}

function rankings_cache_read(string $key, int $ttl): ?array
{
    $dir = rankings_cache_dir();
    if (is_link($dir) || !is_dir($dir)) {
        return null;
    }
    $file = $dir . DIRECTORY_SEPARATOR . preg_replace('/[^a-zA-Z0-9_.-]/', '_', $key) . '.json';
    if (is_link($file) || !is_file($file) || (time() - (int)@filemtime($file)) >= $ttl) {
        return null;
    }
    $fp = @fopen($file, 'rb');
    if (!$fp) {
        return null;
    }
    $raw = false;
    if (@flock($fp, LOCK_SH)) {
        $raw = stream_get_contents($fp);
        @flock($fp, LOCK_UN);
    }
    @fclose($fp);
    if (!is_string($raw) || $raw === '') {
        return null;
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : null;
}

function rankings_cache_write(string $key, array $data): void
{
    $dir = rankings_cache_dir();
    if (!rankings_ensure_cache_dir($dir)) {
        return;
    }
    $json = json_encode($data, JSON_UNESCAPED_UNICODE);
    if (!is_string($json) || $json === '') {
        return;
    }
    $target = $dir . DIRECTORY_SEPARATOR . preg_replace('/[^a-zA-Z0-9_.-]/', '_', $key) . '.json';
    if (is_link($target)) {
        return;
    }
    $tmp = @tempnam($dir, 'nrc_');
    if ($tmp !== false) {
        $ok = (@file_put_contents($tmp, $json, LOCK_EX) !== false) && @rename($tmp, $target);
        if ($ok) {
            return;
        }
        @unlink($tmp);
    }
    // Locked fallback for Windows when rename() hits a concurrent reader handle
    $fp = @fopen($target, 'c+');
    if ($fp) {
        if (@flock($fp, LOCK_EX)) {
            @ftruncate($fp, 0);
            @rewind($fp);
            @fwrite($fp, $json);
            @fflush($fp);
            @flock($fp, LOCK_UN);
        }
        @fclose($fp);
    }
}

function get_server_stats(?PDO $pdo): array
{
    $stats = [
        'accounts' => 0,
        'players' => 0,
        'clans' => 0,
        'super_ranks' => 0,
        'db_ok' => false,
    ];
    if (!$pdo) {
        return $stats;
    }
    $cached = rankings_cache_read('server_stats', 30);
    if (is_array($cached) && !empty($cached['db_ok'])) {
        return $cached;
    }
    try {
        $stats['accounts'] = (int)$pdo->query('SELECT COUNT(*) FROM account')->fetchColumn();
        $stats['players'] = (int)$pdo->query('SELECT COUNT(*) FROM player')->fetchColumn();
        $stats['clans'] = (int)$pdo->query('SELECT COUNT(*) FROM clan')->fetchColumn();
        $stats['super_ranks'] = (int)$pdo->query('SELECT COUNT(*) FROM super_rank')->fetchColumn();
        $stats['db_ok'] = true;
        rankings_cache_write('server_stats', $stats);
    } catch (Throwable $e) {
        error_log('[NROWEB STATS ERROR] ' . $e->getMessage());
    }
    return $stats;
}

function rankings_exclude_admin_test_sql(string $alias = 'a'): string
{
    return "({$alias}.ban IS NULL OR {$alias}.ban = 0) "
        . "AND ({$alias}.is_admin IS NULL OR {$alias}.is_admin = 0) "
        . "AND ({$alias}.admin IS NULL OR {$alias}.admin = 0) "
        . "AND ({$alias}.username IS NULL OR LOWER({$alias}.username) NOT IN ('admin','dangcntt1','dangcntt2','dangcntt3'))";
}

function get_top_power(?PDO $pdo, int $limit = 50, ?int $gender = null): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $genderKey = ($gender !== null && in_array($gender, [0, 1, 2], true)) ? (string)$gender : 'all';
    $cacheKey = 'top_power_v3_' . $genderKey . '_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    $lockFp = null;
    $dir = rankings_cache_dir();
    if (rankings_ensure_cache_dir($dir)) {
        $lockFile = $dir . DIRECTORY_SEPARATOR . preg_replace('/[^a-zA-Z0-9_.-]/', '_', $cacheKey) . '.lock';
        if (!is_link($lockFile)) {
            $lockFp = @fopen($lockFile, 'c+');
            if ($lockFp) {
                if (@flock($lockFp, LOCK_EX)) {
                    $cachedAfter = rankings_cache_read($cacheKey, 60);
                    if (is_array($cachedAfter)) {
                        @flock($lockFp, LOCK_UN);
                        @fclose($lockFp);
                        return array_slice($cachedAfter, 0, $limit);
                    }
                } else {
                    @fclose($lockFp);
                    $lockFp = null;
                }
            }
        }
    }
    try {
        $sql = 'SELECT p.id, p.name, p.gender, p.head, p.clan_id, p.data_point, p.data_inventory, c.NAME AS clan_name ' .
               'FROM player p ' .
               'LEFT JOIN account a ON a.id = p.account_id ' .
               'LEFT JOIN clan c ON c.id = p.clan_id AND p.clan_id >= 0 ' .
               'WHERE ' . rankings_exclude_admin_test_sql('a');
        $params = [];
        if ($gender !== null && in_array($gender, [0, 1, 2], true)) {
            $sql .= ' AND p.gender = ?';
            $params[] = $gender;
        }
        $stmt = $pdo->prepare($sql);
        $stmt->execute($params);

        $rows = [];
        while ($r = $stmt->fetch(PDO::FETCH_ASSOC)) {
            $dp = json_decode((string)$r['data_point'], true);
            $inv = json_decode((string)$r['data_inventory'], true);
            $power = is_array($dp) && isset($dp[1]) ? (int)$dp[1] : 0;
            $tiemNang = is_array($dp) && isset($dp[2]) ? (int)$dp[2] : 0;
            $rows[] = [
                'id' => (int)$r['id'],
                'name' => (string)$r['name'],
                'gender' => (int)$r['gender'],
                'clan_name' => (string)($r['clan_name'] ?? ''),
                'power' => $power,
                'tiem_nang' => $tiemNang,
                'gold' => is_array($inv) && isset($inv[0]) ? (int)$inv[0] : 0,
            ];
        }
        $stmt->closeCursor();

        usort($rows, static function ($a, $b) {
            if ($a['power'] !== $b['power']) {
                return $b['power'] <=> $a['power'];
            }
            return $b['tiem_nang'] <=> $a['tiem_nang'];
        });

        $result = array_slice($rows, 0, $bucket);
        rankings_cache_write($cacheKey, $result);
        return array_slice($result, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB TOP POWER ERROR] ' . $e->getMessage());
        return [];
    } finally {
        if ($lockFp) {
            @flock($lockFp, LOCK_UN);
            @fclose($lockFp);
        }
    }
}

function get_top_super_rank(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $cacheKey = 'top_super_rank_v3_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT sr.rank, sr.player_id, sr.name, sr.win, sr.lose, sr.info ' .
            'FROM super_rank sr ' .
            'LEFT JOIN player p ON p.id = sr.player_id ' .
            'LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE sr.rank > 0 AND ' . rankings_exclude_admin_test_sql('a') . ' ' .
            'ORDER BY sr.rank ASC, sr.win DESC LIMIT ?'
        );
        $stmt->bindValue(1, $bucket, PDO::PARAM_INT);
        $stmt->execute();
        $rows = [];
        while ($r = $stmt->fetch()) {
            $info = json_decode((string)$r['info'], true);
            $rows[] = [
                'rank' => (int)$r['rank'],
                'player_id' => (int)$r['player_id'],
                'name' => (string)$r['name'],
                'win' => (int)$r['win'],
                'lose' => (int)$r['lose'],
                'hp' => is_array($info) ? (int)($info['hp'] ?? 0) : 0,
                'dame' => is_array($info) ? (int)($info['dame'] ?? 0) : 0,
                'def' => is_array($info) ? (int)($info['def'] ?? 0) : 0,
            ];
        }
        rankings_cache_write($cacheKey, $rows);
        return array_slice($rows, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB SUPER RANK ERROR] ' . $e->getMessage());
        return [];
    }
}

function get_top_nap(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $cacheKey = 'top_nap_v3_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT COALESCE(p.name, a.username) AS display_name, p.gender, a.tongnap, a.vnd, a.thoi_vang, a.vip ' .
            'FROM account a LEFT JOIN player p ON p.account_id = a.id ' .
            'WHERE ' . rankings_exclude_admin_test_sql('a') . ' AND (a.tongnap > 0 OR a.vnd > 0 OR a.thoi_vang > 0) ' .
            'ORDER BY a.tongnap DESC, a.vnd DESC, a.thoi_vang DESC LIMIT ?'
        );
        $stmt->bindValue(1, $bucket, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return array_slice($rows, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB TOP NAP ERROR] ' . $e->getMessage());
        return [];
    }
}

function get_top_maydam(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $cacheKey = 'top_maydam_v3_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.name, p.gender, p.point_maydam, p.total_damage_maydam ' .
            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE ' . rankings_exclude_admin_test_sql('a') . ' AND (p.point_maydam > 0 OR p.total_damage_maydam > 0) ' .
            'ORDER BY p.point_maydam DESC, p.total_damage_maydam DESC LIMIT ?'
        );
        $stmt->bindValue(1, $bucket, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return array_slice($rows, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB TOP MAYDAM ERROR] ' . $e->getMessage());
        return [];
    }
}

function get_top_whis(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $cacheKey = 'top_whis_v3_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.name, p.gender, p.thachdauwhis ' .
            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE ' . rankings_exclude_admin_test_sql('a') . ' AND p.thachdauwhis > 0 ' .
            'ORDER BY p.thachdauwhis DESC LIMIT ?'
        );
        $stmt->bindValue(1, $bucket, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return array_slice($rows, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB TOP WHIS ERROR] ' . $e->getMessage());
        return [];
    }
}

function get_top_sukien(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $cacheKey = 'top_sukien_v3_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.name, p.gender, p.point_sukien, p.point_sukien1, p.point_sukien2 ' .
            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE ' . rankings_exclude_admin_test_sql('a') . ' AND (p.point_sukien > 0 OR p.point_sukien1 > 0 OR p.point_sukien2 > 0) ' .
            'ORDER BY p.point_sukien DESC, p.point_sukien1 DESC, p.point_sukien2 DESC LIMIT ?'
        );
        $stmt->bindValue(1, $bucket, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return array_slice($rows, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB TOP SUKIEN ERROR] ' . $e->getMessage());
        return [];
    }
}

function get_top_clan(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $bucket = rankings_bucket_limit($limit);
    $cacheKey = 'top_clan_' . $bucket;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return array_slice($cached, 0, $limit);
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT id, NAME, LEVEL, power_point, clan_point, max_member, members ' .
            'FROM clan ORDER BY power_point DESC, LEVEL DESC, clan_point DESC LIMIT ?'
        );
        $stmt->bindValue(1, $bucket, PDO::PARAM_INT);
        $stmt->execute();
        $rows = [];
        while ($r = $stmt->fetch()) {
            $members = json_decode((string)$r['members'], true);
            $rows[] = [
                'id' => (int)$r['id'],
                'name' => (string)$r['NAME'],
                'level' => (int)$r['LEVEL'],
                'power_point' => (int)$r['power_point'],
                'clan_point' => (int)$r['clan_point'],
                'member_count' => is_array($members) ? count($members) : 0,
                'max_member' => (int)$r['max_member'],
            ];
        }
        rankings_cache_write($cacheKey, $rows);
        return array_slice($rows, 0, $limit);
    } catch (Throwable $e) {
        error_log('[NROWEB TOP CLAN ERROR] ' . $e->getMessage());
        return [];
    }
}
