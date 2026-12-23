<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

// Không lộ chi tiết lỗi PHP/DB ra trình duyệt
ini_set('display_errors', '0');
ini_set('log_errors', '1');

function is_https_request(): bool
{
    if (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') {
        return true;
    }
    if (!empty($_SERVER['SERVER_PORT']) && (int)$_SERVER['SERVER_PORT'] === 443) {
        return true;
    }
    if (strtolower((string)($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '')) === 'https') {
        return true;
    }
    if (str_contains((string)($_SERVER['HTTP_CF_VISITOR'] ?? ''), '"scheme":"https"')) {
        return true;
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
    header(
        "Content-Security-Policy: default-src 'self'; " .
        "script-src 'self' 'unsafe-inline' 'unsafe-eval'; " .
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
    if ($url === '') {
        return $fallback;
    }
    if (preg_match('#^(https?://|/)#i', $url) || !preg_match('#^[a-z][a-z0-9+.-]*:#i', $url)) {
        return $url;
    }
    return $fallback;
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
    $ip = (string)($_SERVER['REMOTE_ADDR'] ?? '127.0.0.1');
    if (strlen($ip) > 45) {
        $ip = substr($ip, 0, 45);
    }
    return $ip;
}

function rate_limit_dir(): string
{
    $dir = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_rl';
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    return $dir;
}

function rate_limit_file(string $action, string $identifier): string
{
    $hash = hash('sha256', $action . '|' . get_client_ip() . '|' . $identifier);
    return rate_limit_dir() . DIRECTORY_SEPARATOR . $hash . '.json';
}

function rate_limit_check(string $action, string $identifier = ''): array
{
    $file = rate_limit_file($action, $identifier);
    $now = time();
    if (!is_file($file)) {
        return ['blocked' => false, 'remaining' => RATE_LIMIT_MAX_ATTEMPTS, 'retry_after' => 0];
    }
    $raw = @file_get_contents($file);
    $data = json_decode((string)$raw, true);
    if (!is_array($data)) {
        return ['blocked' => false, 'remaining' => RATE_LIMIT_MAX_ATTEMPTS, 'retry_after' => 0];
    }
    $attempts = array_values(array_filter(
        $data['attempts'] ?? [],
        static fn($ts) => is_int($ts) && ($now - $ts) < RATE_LIMIT_WINDOW
    ));
    if (count($attempts) >= RATE_LIMIT_MAX_ATTEMPTS) {
        $oldest = (int)min($attempts);
        $retryAfter = max(1, RATE_LIMIT_WINDOW - ($now - $oldest));
        return ['blocked' => true, 'remaining' => 0, 'retry_after' => $retryAfter];
    }
    return ['blocked' => false, 'remaining' => RATE_LIMIT_MAX_ATTEMPTS - count($attempts), 'retry_after' => 0];
}

function rate_limit_hit(string $action, string $identifier = ''): void
{
    $file = rate_limit_file($action, $identifier);
    $now = time();
    $attempts = [];
    if (is_file($file)) {
        $data = json_decode((string)@file_get_contents($file), true);
        if (is_array($data['attempts'] ?? null)) {
            $attempts = array_values(array_filter(
                $data['attempts'],
                static fn($ts) => is_int($ts) && ($now - $ts) < RATE_LIMIT_WINDOW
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
        'noel/index.php',
        'noel/dua-top.php',
    ];
    if (in_array($target, $allowed, true)) {
        return $target;
    }
    return $fallback;
}
