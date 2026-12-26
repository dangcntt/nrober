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
    return sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_cache';
}

function rankings_cache_read(string $key, int $ttl): ?array
{
    $file = rankings_cache_dir() . DIRECTORY_SEPARATOR . preg_replace('/[^a-zA-Z0-9_.-]/', '_', $key) . '.json';
    if (!is_file($file) || (time() - (int)@filemtime($file)) >= $ttl) {
        return null;
    }
    $raw = @file_get_contents($file);
    if (!is_string($raw) || $raw === '') {
        return null;
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : null;
}

function rankings_cache_write(string $key, array $data): void
{
    $dir = rankings_cache_dir();
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    if (!is_dir($dir)) {
        return;
    }
    $json = json_encode($data, JSON_UNESCAPED_UNICODE);
    if (!is_string($json) || $json === '') {
        return;
    }
    $target = $dir . DIRECTORY_SEPARATOR . preg_replace('/[^a-zA-Z0-9_.-]/', '_', $key) . '.json';
    $tmp = @tempnam($dir, 'nrc_');
    if ($tmp === false) {
        @file_put_contents($target, $json, LOCK_EX);
        return;
    }
    if (@file_put_contents($tmp, $json, LOCK_EX) === false || !@rename($tmp, $target)) {
        @unlink($tmp);
        @file_put_contents($target, $json, LOCK_EX);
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

function get_top_power(?PDO $pdo, int $limit = 50, ?int $gender = null): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $genderKey = ($gender !== null && in_array($gender, [0, 1, 2], true)) ? (string)$gender : 'all';
    $cacheKey = 'top_power_' . $genderKey . '_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $sql = 'SELECT p.id, p.name, p.gender, p.head, p.clan_id, p.data_point, p.data_inventory, c.NAME AS clan_name ' .
               'FROM player p ' .
               'LEFT JOIN account a ON a.id = p.account_id ' .
               'LEFT JOIN clan c ON c.id = p.clan_id AND p.clan_id >= 0 ' .
               'WHERE (a.ban IS NULL OR a.ban = 0)';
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

        $result = array_slice($rows, 0, $limit);
        rankings_cache_write($cacheKey, $result);
        return $result;
    } catch (Throwable $e) {
        error_log('[NROWEB TOP POWER ERROR] ' . $e->getMessage());
        return [];
    }
}

function get_top_super_rank(?PDO $pdo, int $limit = 50): array
{
    if (!$pdo) {
        return [];
    }
    $limit = max(1, min(100, $limit));
    $cacheKey = 'top_super_rank_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT sr.rank, sr.player_id, sr.name, sr.win, sr.lose, sr.info ' .
            'FROM super_rank sr WHERE sr.rank > 0 ORDER BY sr.rank ASC, sr.win DESC LIMIT ?'
        );
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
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
        return $rows;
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
    $cacheKey = 'top_nap_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT COALESCE(p.name, a.username) AS display_name, p.gender, a.tongnap, a.vnd, a.thoi_vang, a.vip ' .
            'FROM account a LEFT JOIN player p ON p.account_id = a.id ' .
            'WHERE a.ban = 0 AND (a.tongnap > 0 OR a.vnd > 0 OR a.thoi_vang > 0) ' .
            'ORDER BY a.tongnap DESC, a.vnd DESC, a.thoi_vang DESC LIMIT ?'
        );
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return $rows;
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
    $cacheKey = 'top_maydam_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.name, p.gender, p.point_maydam, p.total_damage_maydam ' .
            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE (a.ban IS NULL OR a.ban = 0) AND (p.point_maydam > 0 OR p.total_damage_maydam > 0) ' .
            'ORDER BY p.point_maydam DESC, p.total_damage_maydam DESC LIMIT ?'
        );
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return $rows;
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
    $cacheKey = 'top_whis_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.name, p.gender, p.thachdauwhis ' .
            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE (a.ban IS NULL OR a.ban = 0) AND p.thachdauwhis > 0 ' .
            'ORDER BY p.thachdauwhis DESC LIMIT ?'
        );
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return $rows;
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
    $cacheKey = 'top_sukien_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.name, p.gender, p.point_sukien, p.point_sukien1, p.point_sukien2 ' .
            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
            'WHERE (a.ban IS NULL OR a.ban = 0) AND (p.point_sukien > 0 OR p.point_sukien1 > 0 OR p.point_sukien2 > 0) ' .
            'ORDER BY p.point_sukien DESC, p.point_sukien1 DESC, p.point_sukien2 DESC LIMIT ?'
        );
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
        $stmt->execute();
        $rows = $stmt->fetchAll();
        rankings_cache_write($cacheKey, $rows);
        return $rows;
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
    $cacheKey = 'top_clan_' . $limit;
    $cached = rankings_cache_read($cacheKey, 60);
    if (is_array($cached)) {
        return $cached;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT id, NAME, LEVEL, power_point, clan_point, max_member, members ' .
            'FROM clan ORDER BY power_point DESC, LEVEL DESC, clan_point DESC LIMIT ?'
        );
        $stmt->bindValue(1, $limit, PDO::PARAM_INT);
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
        return $rows;
    } catch (Throwable $e) {
        error_log('[NROWEB TOP CLAN ERROR] ' . $e->getMessage());
        return [];
    }
}
