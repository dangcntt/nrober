<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

// Không lộ chi tiết lỗi PHP/DB ra trình duyệt
ini_set('display_errors', '0');
ini_set('log_errors', '1');

function ip_in_cidr(string $ip, string $cidr): bool
{
    $cidr = trim($cidr);
    if ($cidr === '' || strpos($cidr, '/') === false) {
        return false;
    }
    [$subnet, $bitsRaw] = explode('/', $cidr, 2);
    $ipBin = @inet_pton($ip);
    $subBin = @inet_pton(trim($subnet));
    if ($ipBin === false || $subBin === false || strlen($ipBin) !== strlen($subBin)) {
        return false;
    }
    $maxBits = strlen($ipBin) * 8;
    if (!ctype_digit(trim($bitsRaw))) {
        return false;
    }
    $bits = (int)trim($bitsRaw);
    if ($bits < 0 || $bits > $maxBits) {
        return false;
    }
    $fullBytes = intdiv($bits, 8);
    $remBits = $bits % 8;
    if ($fullBytes > 0 && substr($ipBin, 0, $fullBytes) !== substr($subBin, 0, $fullBytes)) {
        return false;
    }
    if ($remBits > 0) {
        $mask = (0xFF << (8 - $remBits)) & 0xFF;
        if ((ord($ipBin[$fullBytes]) & $mask) !== (ord($subBin[$fullBytes]) & $mask)) {
            return false;
        }
    }
    return true;
}

function is_trusted_proxy_ip(string $ip): bool
{
    $ip = trim($ip);
    if ($ip === '' || filter_var($ip, FILTER_VALIDATE_IP) === false) {
        return false;
    }
    $trustedProxies = defined('TRUSTED_PROXY_IPS') && is_array(TRUSTED_PROXY_IPS)
        ? TRUSTED_PROXY_IPS
        : ['127.0.0.1', '::1'];
    foreach ($trustedProxies as $entry) {
        $entry = trim((string)$entry);
        if ($entry === '') {
            continue;
        }
        if (strpos($entry, '/') !== false) {
            if (ip_in_cidr($ip, $entry)) {
                return true;
            }
        } elseif ($ip === $entry) {
            return true;
        }
    }
    return false;
}

function is_https_request(): bool
{
    if (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') {
        return true;
    }
    if (!empty($_SERVER['SERVER_PORT']) && (int)$_SERVER['SERVER_PORT'] === 443) {
        return true;
    }
    $remote = trim((string)($_SERVER['REMOTE_ADDR'] ?? ''));
    if (is_trusted_proxy_ip($remote)) {
        if (strtolower((string)($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '')) === 'https') {
            return true;
        }
        if (str_contains((string)($_SERVER['HTTP_CF_VISITOR'] ?? ''), '"scheme":"https"')) {
            return true;
        }
    }
    return false;
}

function send_security_headers(bool $noCache = false): void
{
    if (headers_sent()) {
        return;
    }
    header('X-Frame-Options: SAMEORIGIN');
    header('X-Content-Type-Options: nosniff');
    header('Referrer-Policy: strict-origin-when-cross-origin');
    header('X-XSS-Protection: 1; mode=block');
    header("Permissions-Policy: geolocation=(), microphone=(), camera=()");
    if (is_https_request()) {
        header('Strict-Transport-Security: max-age=31536000; includeSubDomains');
    }
    header(
        "Content-Security-Policy: default-src 'self'; " .
        "script-src 'self' 'unsafe-inline'; " .
        "style-src 'self' 'unsafe-inline'; " .
        "img-src 'self' data: https:; " .
        "font-src 'self' data:; " .
        "connect-src 'self'; " .
        "frame-ancestors 'self'; base-uri 'self'; form-action 'self'"
    );
    if ($noCache) {
        header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
        header('Pragma: no-cache');
    }
}

function start_secure_session(): void
{
    if (session_status() === PHP_SESSION_ACTIVE || headers_sent()) {
        return;
    }

    ini_set('session.use_strict_mode', '1');
    ini_set('session.use_only_cookies', '1');
    ini_set('session.cookie_httponly', '1');

    session_name('NROBEAR_SESSID');
    session_set_cookie_params([
        'lifetime' => 0,
        'path' => '/',
        'domain' => '',
        'secure' => is_https_request(),
        'httponly' => true,
        'samesite' => 'Lax',
    ]);

    session_start();

    $now = time();
    $ua = substr((string)($_SERVER['HTTP_USER_AGENT'] ?? ''), 0, 200);

    if (isset($_SESSION['_last_activity']) && ($now - (int)$_SESSION['_last_activity']) > SESSION_IDLE_TIMEOUT) {
        $_SESSION = [];
        session_regenerate_id(true);
    } elseif (isset($_SESSION['_ua']) && !hash_equals((string)$_SESSION['_ua'], $ua)) {
        $_SESSION = [];
        session_regenerate_id(true);
    }

    $_SESSION['_last_activity'] = $now;
    $_SESSION['_ua'] = $ua;
}

function e($value): string
{
    return htmlspecialchars((string)$value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

function safe_url(?string $url, string $fallback = '#'): string
{
    $url = trim((string)$url);
    if ($url === '' || str_starts_with($url, '//') || preg_match('/[\x00-\x20\x7f]/', $url)) {
        return $fallback;
    }
    if (preg_match('#^https?://#i', $url)) {
        return $url;
    }
    if (str_starts_with($url, '/')) {
        return $url;
    }
    if (!preg_match('#^[a-z][a-z0-9+.-]*:#i', $url)) {
        return $url;
    }
    return $fallback;
}

function get_valid_community_links(): array
{
    if (!defined('COMMUNITY_LINKS') || !is_array(COMMUNITY_LINKS)) {
        return [];
    }
    $result = [];
    $seen = [];
    foreach (COMMUNITY_LINKS as $item) {
        if (!is_array($item)) {
            continue;
        }
        $url = trim((string)($item['url'] ?? ''));
        if ($url === '' || $url === '#' || preg_match('/[\x00-\x20\x7f]/', $url)) {
            continue;
        }
        if (str_contains($url, '...') || stripos($url, 'example.com') !== false) {
            continue;
        }
        if (!preg_match('#^https?://#i', $url) || filter_var($url, FILTER_VALIDATE_URL) === false) {
            continue;
        }
        $parts = parse_url($url);
        $host = strtolower((string)($parts['host'] ?? ''));
        $path = trim((string)($parts['path'] ?? ''));
        if ($host === '' || !str_contains($host, '.')) {
            continue;
        }
        // Only allow real Zalo group/profile links (reject bare https://zalo.me/)
        if ($host === 'zalo.me' || str_ends_with($host, '.zalo.me')) {
            $cleanPath = trim($path, '/');
            if (strlen($cleanPath) < 3) {
                continue;
            }
        }
        $key = strtolower($url);
        if (isset($seen[$key])) {
            continue;
        }
        $seen[$key] = true;
        $label = trim((string)($item['label'] ?? 'Cộng đồng'));
        $cleanLabel = trim((string)preg_replace('/^[^\p{L}\p{N}]+/u', '', $label));
        $result[] = [
            'label' => $cleanLabel !== '' ? $cleanLabel : 'Cộng đồng',
            'url' => $url,
        ];
    }
    return $result;
}

function csrf_token(): string
{
    if (empty($_SESSION['_csrf_token']) || !is_string($_SESSION['_csrf_token'])) {
        $_SESSION['_csrf_token'] = bin2hex(random_bytes(32));
    }
    return $_SESSION['_csrf_token'];
}

function csrf_field(): string
{
    return '<input type="hidden" name="csrf_token" value="' . e(csrf_token()) . '">';
}

function verify_csrf(?string $token): bool
{
    if (!is_string($token) || $token === '' || empty($_SESSION['_csrf_token'])) {
        return false;
    }
    return hash_equals($_SESSION['_csrf_token'], $token);
}

function get_client_ip(): string
{
    $remote = trim((string)($_SERVER['REMOTE_ADDR'] ?? '127.0.0.1'));
    if (is_trusted_proxy_ip($remote)) {
        $proxyCandidates = [];
        if (!empty($_SERVER['HTTP_CF_CONNECTING_IP'])) {
            $proxyCandidates[] = trim((string)$_SERVER['HTTP_CF_CONNECTING_IP']);
        }
        if (!empty($_SERVER['HTTP_X_REAL_IP'])) {
            $proxyCandidates[] = trim((string)$_SERVER['HTTP_X_REAL_IP']);
        }
        if (!empty($_SERVER['HTTP_X_FORWARDED_FOR'])) {
            $parts = array_reverse(array_map('trim', explode(',', (string)$_SERVER['HTTP_X_FORWARDED_FOR'])));
            foreach ($parts as $hop) {
                if ($hop !== '' && !is_trusted_proxy_ip($hop)) {
                    $proxyCandidates[] = $hop;
                    break;
                }
            }
        }
        foreach ($proxyCandidates as $cand) {
            if (filter_var($cand, FILTER_VALIDATE_IP) !== false) {
                return substr($cand, 0, 45);
            }
        }
    }
    return filter_var($remote, FILTER_VALIDATE_IP) !== false ? substr($remote, 0, 45) : '127.0.0.1';
}

function web_ddos_normalize_ip(string $raw): string
{
    $ip = trim($raw);
    if (strpos($ip, '::ffff:') === 0) {
        $ip = substr($ip, 7);
    }
    if ($ip === '' || strlen($ip) > 45 || filter_var($ip, FILTER_VALIDATE_IP) === false) {
        return '';
    }
    return $ip;
}

function security_gc_json_dir(string $dir, int $maxAgeSeconds, int $intervalSeconds = 300, int $maxDeletes = 200): void
{
    if (is_link($dir) || !is_dir($dir)) {
        return;
    }
    $stamp = $dir . DIRECTORY_SEPARATOR . '.gc_stamp';
    if (is_link($stamp)) {
        return;
    }
    $now = time();
    if (is_file($stamp) && ($now - (int)@filemtime($stamp)) < $intervalSeconds) {
        return;
    }
    @touch($stamp);
    $dh = @opendir($dir);
    if (!$dh) {
        return;
    }
    $cutoff = $now - $maxAgeSeconds;
    $deleted = 0;
    while ($deleted < $maxDeletes && ($entry = readdir($dh)) !== false) {
        if ($entry === '.' || $entry === '..' || substr($entry, -5) !== '.json') {
            continue;
        }
        $path = $dir . DIRECTORY_SEPARATOR . $entry;
        if (is_link($path) || !is_file($path)) {
            continue;
        }
        $mtime = @filemtime($path);
        if ($mtime !== false && $mtime < $cutoff) {
            if (@unlink($path)) {
                $deleted++;
            }
        }
    }
    @closedir($dh);
}

function web_ddos_dir(): string
{
    $dir = dirname(__DIR__) . '/admin/logs/ratelimit';
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    if (!is_link($dir) && is_dir($dir)) {
        security_gc_json_dir($dir, 300, 300, 200);
    }
    return $dir;
}

function web_ddos_rules_file(): string
{
    $logDir = dirname(__DIR__) . '/admin/logs';
    if (!is_dir($logDir)) {
        @mkdir($logDir, 0700, true);
    }
    return $logDir . '/web_ddos_rules.json';
}

function web_ddos_default_rules(): array
{
    return [
        'enabled' => true,
        'get_limit_10s' => 60,
        'post_limit_60s' => 15,
        'ban_seconds' => 120,
        'whitelist' => ['127.0.0.1', '::1'],
        'bans' => [],
        'stats' => [
            'blocked_429' => 0,
            'blocked_ban' => 0,
            'recent_events' => [],
        ],
    ];
}

function web_ddos_load_rules(): array
{
    $file = web_ddos_rules_file();
    if (!is_file($file)) {
        return web_ddos_default_rules();
    }
    $fp = @fopen($file, 'r');
    if (!$fp) {
        return web_ddos_default_rules();
    }
    $raw = '';
    if (@flock($fp, LOCK_SH)) {
        $raw = (string)stream_get_contents($fp);
        @flock($fp, LOCK_UN);
    }
    @fclose($fp);
    $data = $raw !== '' ? json_decode($raw, true) : null;
    return web_ddos_normalize_rules_array(is_array($data) ? $data : null);
}

function web_ddos_save_rules(array $rules): bool
{
    $file = web_ddos_rules_file();
    $json = json_encode($rules, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
    if ($json === false) {
        return false;
    }
    return @file_put_contents($file, $json, LOCK_EX) !== false;
}

function web_ddos_normalize_rules_array(?array $data): array
{
    $defaults = web_ddos_default_rules();
    if (!is_array($data)) {
        return $defaults;
    }
    $rules = array_merge($defaults, $data);
    $rules['enabled'] = !empty($rules['enabled']);
    $rules['get_limit_10s'] = max(5, min(2000, (int)($rules['get_limit_10s'] ?? 60)));
    $rules['post_limit_60s'] = max(3, min(500, (int)($rules['post_limit_60s'] ?? 15)));
    $rules['ban_seconds'] = max(10, min(86400, (int)($rules['ban_seconds'] ?? 120)));

    $wl = ['127.0.0.1', '::1'];
    if (is_array($rules['whitelist'] ?? null)) {
        foreach ($rules['whitelist'] as $wip) {
            $nip = web_ddos_normalize_ip((string)$wip);
            if ($nip !== '' && !in_array($nip, $wl, true)) {
                $wl[] = $nip;
            }
        }
    }
    sort($wl);
    $rules['whitelist'] = $wl;

    $now = time();
    $bans = [];
    if (is_array($rules['bans'] ?? null)) {
        foreach ($rules['bans'] as $ip => $entry) {
            $nip = web_ddos_normalize_ip((string)$ip);
            if ($nip === '' || in_array($nip, $wl, true) || !is_array($entry)) {
                continue;
            }
            $exp = (int)($entry['expires'] ?? 0);
            if ($exp > 0 && $now >= $exp) {
                continue;
            }
            $bans[$nip] = [
                'expires' => $exp,
                'reason' => (string)($entry['reason'] ?? 'Flood L7'),
                'banned_at' => (int)($entry['banned_at'] ?? $now),
            ];
        }
    }
    $rules['bans'] = $bans;

    $stats = is_array($rules['stats'] ?? null) ? $rules['stats'] : [];
    $rules['stats'] = [
        'blocked_429' => max(0, (int)($stats['blocked_429'] ?? 0)),
        'blocked_ban' => max(0, (int)($stats['blocked_ban'] ?? 0)),
        'recent_events' => is_array($stats['recent_events'] ?? null) ? array_slice($stats['recent_events'], 0, 40) : [],
    ];
    return $rules;
}

function web_ddos_update_rules(callable $mutator): bool
{
    $file = web_ddos_rules_file();
    $fp = @fopen($file, 'c+');
    if (!$fp) {
        return false;
    }
    $ok = false;
    $locked = false;
    try {
        if (@flock($fp, LOCK_EX)) {
            $locked = true;
            $raw = stream_get_contents($fp);
            $decoded = ($raw !== false && $raw !== '') ? json_decode($raw, true) : null;
            $rules = web_ddos_normalize_rules_array(is_array($decoded) ? $decoded : null);
            $mutator($rules);
            $json = json_encode($rules, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
            if ($json !== false) {
                @ftruncate($fp, 0);
                @rewind($fp);
                $written = @fwrite($fp, $json);
                @fflush($fp);
                $ok = ($written !== false);
            }
        }
    } finally {
        if ($locked) {
            @flock($fp, LOCK_UN);
        }
        @fclose($fp);
    }
    return $ok;
}

function web_ddos_append_event(array &$rules, string $type, string $ip, string $detail): void
{
    $events = $rules['stats']['recent_events'] ?? [];
    if (!is_array($events)) {
        $events = [];
    }
    array_unshift($events, [
        'time' => date('Y-m-d H:i:s'),
        'type' => $type,
        'ip' => $ip,
        'detail' => $detail,
    ]);
    $rules['stats']['recent_events'] = array_slice($events, 0, 40);
}

function web_ddos_ban_ip(string $rawIp, int $minutes = 10, string $reason = 'Manual ban (Web)'): bool
{
    $ip = web_ddos_normalize_ip($rawIp);
    if ($ip === '') {
        return false;
    }
    $applied = false;
    $ok = web_ddos_update_rules(static function (array &$rules) use ($ip, $minutes, $reason, &$applied): void {
        if (in_array($ip, $rules['whitelist'], true)) {
            return;
        }
        $now = time();
        $expires = $minutes <= 0 ? 0 : ($now + ($minutes * 60));
        $finalReason = trim($reason) !== '' ? trim($reason) : 'Manual ban (Web)';
        $rules['bans'][$ip] = [
            'expires' => $expires,
            'reason' => $finalReason,
            'banned_at' => $now,
        ];
        web_ddos_append_event($rules, $minutes <= 0 ? 'WEB_BAN_PERM' : 'WEB_BAN_TEMP', $ip, $finalReason);
        $applied = true;
    });
    return $ok && $applied;
}

function web_ddos_unban_ip(string $rawIp): bool
{
    $ip = web_ddos_normalize_ip($rawIp);
    if ($ip === '') {
        return false;
    }
    $existed = false;
    web_ddos_update_rules(static function (array &$rules) use ($ip, &$existed): void {
        if (isset($rules['bans'][$ip])) {
            $existed = true;
            unset($rules['bans'][$ip]);
            web_ddos_append_event($rules, 'WEB_UNBAN', $ip, 'Da go ban Web L7');
        }
    });
    $rlFile = web_ddos_dir() . '/' . hash('sha256', 'wrl|' . $ip) . '.json';
    if (!is_link($rlFile) && is_file($rlFile)) {
        @unlink($rlFile);
    }
    return $existed;
}

function web_ddos_whitelist_add(string $rawIp): bool
{
    $ip = web_ddos_normalize_ip($rawIp);
    if ($ip === '') {
        return false;
    }
    return web_ddos_update_rules(static function (array &$rules) use ($ip): void {
        if (!in_array($ip, $rules['whitelist'], true)) {
            $rules['whitelist'][] = $ip;
            sort($rules['whitelist']);
        }
        if (isset($rules['bans'][$ip])) {
            unset($rules['bans'][$ip]);
        }
        web_ddos_append_event($rules, 'WEB_WL_ADD', $ip, 'Them Whitelist Web L7');
    });
}

function web_ddos_whitelist_remove(string $rawIp): bool
{
    $ip = web_ddos_normalize_ip($rawIp);
    if ($ip === '' || $ip === '127.0.0.1' || $ip === '::1') {
        return false;
    }
    $removed = false;
    $ok = web_ddos_update_rules(static function (array &$rules) use ($ip, &$removed): void {
        $idx = array_search($ip, $rules['whitelist'], true);
        if ($idx === false) {
            return;
        }
        array_splice($rules['whitelist'], (int)$idx, 1);
        web_ddos_append_event($rules, 'WEB_WL_DEL', $ip, 'Xoa Whitelist Web L7');
        $removed = true;
    });
    return $ok && $removed;
}

function web_ddos_clear_bans(bool $includePermanent = false): int
{
    $count = 0;
    web_ddos_update_rules(static function (array &$rules) use ($includePermanent, &$count): void {
        foreach ($rules['bans'] as $ip => $entry) {
            $isPerm = ((int)($entry['expires'] ?? 0) <= 0);
            if ($includePermanent || !$isPerm) {
                unset($rules['bans'][$ip]);
                $count++;
            }
        }
        if ($count > 0) {
            if ($includePermanent) {
                web_ddos_append_event($rules, 'WEB_CLEAR_ALL_BANS', '-', 'Xoa tat ca ' . $count . ' IP bi ban (ke ca vinh vien)');
            } else {
                web_ddos_append_event($rules, 'WEB_CLEAR_BANS', '-', 'Xoa ' . $count . ' ban tam Web L7');
            }
        }
    });
    return $count;
}

function web_ddos_respond_429(int $retryAfter, string $reason): void
{
    if (!headers_sent()) {
        http_response_code(429);
        header('Retry-After: ' . max(1, $retryAfter));
        header('Cache-Control: no-store, no-cache, must-revalidate');
    }
    $uri = (string)($_SERVER['REQUEST_URI'] ?? '');
    $accept = strtolower((string)($_SERVER['HTTP_ACCEPT'] ?? ''));
    $isApi = (strpos($uri, 'api') !== false && strpos($uri, '.php') !== false) || strpos($accept, 'application/json') !== false;
    if ($isApi) {
        if (!headers_sent()) {
            header('Content-Type: application/json; charset=UTF-8');
        }
        echo json_encode([
            'ok' => false,
            'message' => 'Bạn thao tác quá nhanh. Vui lòng thử lại sau ' . max(1, $retryAfter) . ' giây.',
            'reason' => $reason,
        ], JSON_UNESCAPED_UNICODE);
    } else {
        if (!headers_sent()) {
            header('Content-Type: text/html; charset=UTF-8');
        }
        echo '<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>429 - Bảo vệ chống DDoS</title>'
            . '<style>body{font-family:system-ui,sans-serif;background:#1a1109;color:#fff4dc;display:grid;place-items:center;min-height:100vh;margin:0;padding:20px}'
            . '.box{max-width:460px;background:#2b1b0e;border:2px solid #f59e0b;border-radius:14px;padding:24px;text-align:center}'
            . 'h1{color:#fbbf24;margin:0 0 10px;font-size:22px}p{line-height:1.6;margin:6px 0;color:#f3dec0}</style></head>'
            . '<body><div class="box"><h1>429 — Tạm giới hạn truy cập</h1>'
            . '<p>Hệ thống chống DDoS phát hiện quá nhiều yêu cầu liên tục từ IP của bạn.</p>'
            . '<p>Vui lòng chờ <strong>' . max(1, $retryAfter) . ' giây</strong> rồi tải lại trang.</p></div></body></html>';
    }
    exit;
}

/**
 * Chặn HTTP Flood (Layer 7) TRƯỚC KHI chạm vào MySQL.
 */
function web_ddos_guard(?string $overrideIp = null, bool $returnResultInsteadOfExit = false): array
{
    if ($overrideIp === null && PHP_SAPI === 'cli') {
        return ['blocked' => false, 'reason' => 'cli', 'retry_after' => 0];
    }
    if ($overrideIp === null && !empty($_SESSION['account_id']) && (int)($_SESSION['is_admin'] ?? 0) === 1) {
        return ['blocked' => false, 'reason' => 'admin_bypass', 'retry_after' => 0];
    }

    $ip = $overrideIp !== null ? web_ddos_normalize_ip($overrideIp) : get_client_ip();
    if ($ip === '') {
        return ['blocked' => false, 'reason' => 'invalid_ip', 'retry_after' => 0];
    }

    $rules = web_ddos_load_rules();
    if (empty($rules['enabled'])) {
        return ['blocked' => false, 'reason' => 'disabled', 'retry_after' => 0];
    }
    if (in_array($ip, $rules['whitelist'], true)) {
        return ['blocked' => false, 'reason' => 'whitelisted', 'retry_after' => 0];
    }

    $now = time();
    if (isset($rules['bans'][$ip])) {
        $exp = (int)($rules['bans'][$ip]['expires'] ?? 0);
        $retry = $exp > 0 ? max(1, $exp - $now) : 3600;
        // Không ghi lại toàn bộ web_ddos_rules.json mỗi lần hit đã bị ban (tránh nghẽn I/O & race condition)
        if ($returnResultInsteadOfExit) {
            return ['blocked' => true, 'reason' => 'banned', 'retry_after' => $retry];
        }
        web_ddos_respond_429($retry, 'banned');
    }

    $method = strtoupper((string)($_SERVER['REQUEST_METHOD'] ?? 'GET'));
    $isPost = ($method === 'POST');
    $rlFile = web_ddos_dir() . '/' . hash('sha256', 'wrl|' . $ip) . '.json';

    $state = ['w10_start' => $now, 'w10_cnt' => 0, 'w60_start' => $now, 'w60_post' => 0];
    $fp = @fopen($rlFile, 'c+');
    if ($fp && @flock($fp, LOCK_EX)) {
        $raw = stream_get_contents($fp);
        $loaded = json_decode($raw !== false && $raw !== '' ? $raw : '{}', true);
        if (is_array($loaded)) {
            $state = array_merge($state, $loaded);
        }

        if (($now - (int)$state['w10_start']) >= 10) {
            $state['w10_start'] = $now;
            $state['w10_cnt'] = 0;
        }
        $state['w10_cnt'] = (int)$state['w10_cnt'] + 1;

        if ($isPost) {
            if (($now - (int)$state['w60_start']) >= 60) {
                $state['w60_start'] = $now;
                $state['w60_post'] = 0;
            }
            $state['w60_post'] = (int)$state['w60_post'] + 1;
        }

        @ftruncate($fp, 0);
        @rewind($fp);
        @fwrite($fp, (string)json_encode($state));
        @fflush($fp);
        @flock($fp, LOCK_UN);
        @fclose($fp);
    } else {
        if ($fp) {
            @fclose($fp);
        }
        if (is_file($rlFile)) {
            $loaded = json_decode((string)@file_get_contents($rlFile), true);
            if (is_array($loaded)) {
                $state = array_merge($state, $loaded);
            }
        }
        if (($now - (int)$state['w10_start']) >= 10) {
            $state['w10_start'] = $now;
            $state['w10_cnt'] = 0;
        }
        $state['w10_cnt'] = (int)$state['w10_cnt'] + 1;
        if ($isPost) {
            if (($now - (int)$state['w60_start']) >= 60) {
                $state['w60_start'] = $now;
                $state['w60_post'] = 0;
            }
            $state['w60_post'] = (int)$state['w60_post'] + 1;
        }
        @file_put_contents($rlFile, json_encode($state), LOCK_EX);
    }

    $getLimit = (int)$rules['get_limit_10s'];
    $postLimit = (int)$rules['post_limit_60s'];
    $banSec = (int)$rules['ban_seconds'];

    $reason = '';
    if ((int)$state['w10_cnt'] > $getLimit) {
        $reason = 'GET/HTTP flood (' . (int)$state['w10_cnt'] . '/10s)';
    } elseif ($isPost && (int)$state['w60_post'] > $postLimit) {
        $reason = 'POST flood (' . (int)$state['w60_post'] . '/60s)';
    }

    if ($reason !== '') {
        web_ddos_update_rules(static function (array &$lockedRules) use ($ip, $now, $banSec, $reason): void {
            if (in_array($ip, $lockedRules['whitelist'], true)) {
                return;
            }
            $lockedRules['stats']['blocked_429'] = (int)($lockedRules['stats']['blocked_429'] ?? 0) + 1;
            $lockedRules['bans'][$ip] = [
                'expires' => $now + $banSec,
                'reason' => $reason,
                'banned_at' => $now,
            ];
            web_ddos_append_event($lockedRules, 'WEB_AUTO_BAN', $ip, $reason . ' -> block ' . $banSec . 's');
        });
        if ($returnResultInsteadOfExit) {
            return ['blocked' => true, 'reason' => $reason, 'retry_after' => $banSec];
        }
        web_ddos_respond_429($banSec, $reason);
    }

    return ['blocked' => false, 'reason' => 'ok', 'retry_after' => 0];
}

function rate_limit_dir(): string
{
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    $tag = substr(hash('sha256', dirname(__DIR__) . '|' . $secret), 0, 12);
    $dir = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_rl_' . $tag;
    if (is_link($dir)) {
        $dir = dirname(__DIR__) . '/admin/logs/ratelimit_auth';
    }
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    if (!is_link($dir) && is_dir($dir)) {
        $maxAge = defined('RATE_LIMIT_WINDOW') ? max(300, (int)RATE_LIMIT_WINDOW * 2) : 600;
        security_gc_json_dir($dir, $maxAge, 300, 200);
    }
    return $dir;
}

function rate_limit_file(string $action, string $identifier): string
{
    $hash = hash('sha256', $action . '|' . get_client_ip() . '|' . $identifier);
    return rate_limit_dir() . DIRECTORY_SEPARATOR . $hash . '.json';
}

function rate_limit_check(string $action, string $identifier = '', ?int $maxAttempts = null, ?int $window = null): array
{
    $max = max(1, $maxAttempts ?? RATE_LIMIT_MAX_ATTEMPTS);
    $win = max(1, $window ?? RATE_LIMIT_WINDOW);
    $file = rate_limit_file($action, $identifier);
    $now = time();
    if (is_link($file) || !is_file($file)) {
        return ['blocked' => false, 'remaining' => $max, 'retry_after' => 0];
    }
    $fp = @fopen($file, 'rb');
    if (!$fp) {
        return ['blocked' => false, 'remaining' => $max, 'retry_after' => 0];
    }
    $raw = '';
    if (@flock($fp, LOCK_SH)) {
        $raw = (string)stream_get_contents($fp);
        @flock($fp, LOCK_UN);
    }
    @fclose($fp);
    $data = $raw !== '' ? json_decode($raw, true) : null;
    if (!is_array($data)) {
        return ['blocked' => false, 'remaining' => $max, 'retry_after' => 0];
    }
    $attempts = array_values(array_filter(
        $data['attempts'] ?? [],
        static fn($ts) => is_int($ts) && ($now - $ts) < $win
    ));
    if (count($attempts) >= $max) {
        $oldest = (int)min($attempts);
        $retryAfter = max(1, $win - ($now - $oldest));
        return ['blocked' => true, 'remaining' => 0, 'retry_after' => $retryAfter];
    }
    return ['blocked' => false, 'remaining' => $max - count($attempts), 'retry_after' => 0];
}

function rate_limit_hit(string $action, string $identifier = '', ?int $window = null): void
{
    $win = max(1, $window ?? RATE_LIMIT_WINDOW);
    $file = rate_limit_file($action, $identifier);
    $now = time();
    $fp = @fopen($file, 'c+');
    if ($fp && @flock($fp, LOCK_EX)) {
        $raw = stream_get_contents($fp);
        $data = json_decode($raw !== false && $raw !== '' ? $raw : '{}', true);
        $attempts = [];
        if (is_array($data) && is_array($data['attempts'] ?? null)) {
            $attempts = array_values(array_filter(
                $data['attempts'],
                static fn($ts) => is_int($ts) && ($now - $ts) < $win
            ));
        }
        $attempts[] = $now;
        @ftruncate($fp, 0);
        @rewind($fp);
        @fwrite($fp, (string)json_encode(['attempts' => $attempts]));
        @fflush($fp);
        @flock($fp, LOCK_UN);
        @fclose($fp);
        return;
    }
    if ($fp) {
        @fclose($fp);
    }
    $attempts = [];
    if (is_file($file)) {
        $data = json_decode((string)@file_get_contents($file), true);
        if (is_array($data['attempts'] ?? null)) {
            $attempts = array_values(array_filter(
                $data['attempts'],
                static fn($ts) => is_int($ts) && ($now - $ts) < $win
            ));
        }
    }
    $attempts[] = $now;
    @file_put_contents($file, json_encode(['attempts' => $attempts]), LOCK_EX);
}

function rate_limit_clear(string $action, string $identifier = ''): void
{
    $file = rate_limit_file($action, $identifier);
    if (is_file($file)) {
        @unlink($file);
    }
}

function captcha_generate(string $scope = 'default'): string
{
    $a = random_int(1, 15);
    $b = random_int(1, 15);
    $op = random_int(0, 1) === 0 ? '+' : '-';
    if ($op === '-' && $a < $b) {
        [$a, $b] = [$b, $a];
    }
    $answer = $op === '+' ? ($a + $b) : ($a - $b);
    $_SESSION['_captcha'][$scope] = [
        'answer' => (string)$answer,
        'exp' => time() + 600,
    ];
    return sprintf('%d %s %d = ?', $a, $op, $b);
}

function captcha_verify(string $input, string $scope = 'default'): bool
{
    $stored = $_SESSION['_captcha'][$scope] ?? null;
    unset($_SESSION['_captcha'][$scope]); // single-use
    if (!is_array($stored) || time() > (int)($stored['exp'] ?? 0)) {
        return false;
    }
    $clean = trim($input);
    if ($clean === '' || !preg_match('/^-?\d+$/', $clean)) {
        return false;
    }
    return hash_equals((string)$stored['answer'], $clean);
}

function safe_redirect_target(?string $target, string $fallback = 'index.php'): string
{
    if (!is_string($target) || $target === '') {
        return $fallback;
    }
    $allowed = [
        'index.php',
        'trang-chu.php',
        'tai-khoan.php',
        'bang-xep-hang.php',
        'gioi-thieu.php',
        'dien-dan.php',
        'bai-viet.php',
        'ho-chieu.php',
        'retention.php',
        'admin/index.php',
        'noel/index.php',
        'noel/dua-top.php',
    ];
    if (in_array($target, $allowed, true)) {
        return $target;
    }
    if (preg_match('/^bai-viet\.php\?id=\d{1,10}(?:#comments)?$/D', $target) === 1) {
        return $target;
    }
    if (preg_match('/^retention\.php\?tab=(?:checkin|quests|wheel|referral)$/D', $target) === 1) {
        return $target;
    }
    return $fallback;
}
