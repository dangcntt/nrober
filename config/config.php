<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

// Cho phép ghi đè APP_ENV, mật khẩu DB, JAVA_BRIDGE_SECRET, TRUSTED_PROXY_IPS, STK ngân hàng / MoMo ngoài Git
// (Để xoay vòng secret không downtime, định nghĩa hằng trong config.secret.php hoặc biến môi trường)
if (is_file(__DIR__ . '/config.secret.php')) {
    require_once __DIR__ . '/config.secret.php';
}

// =========================================================================
// CHỈ CẦN ĐỔI 1 BIẾN NÀY: 'auto' (tự nhận diện theo domain), 'local' hoặc 'prod'
// Hoặc đặt biến môi trường APP_ENV=prod (hoặc define trong config.secret.php)
// =========================================================================
$__rawHost = strtolower((string)($_SERVER['HTTP_HOST'] ?? ''));
$__hostNoPort = preg_replace('/:\d+$/', '', $__rawHost);
$__prodHosts = ['trathutuoitho.online', 'www.trathutuoitho.online', '163.227.231.243'];

if (!defined('APP_ENV')) {
    $__envRaw = strtolower(trim((string)(getenv('APP_ENV') ?: 'auto')));
    if ($__envRaw === 'auto' || $__envRaw === '') {
        define('APP_ENV', in_array($__hostNoPort, $__prodHosts, true) ? 'prod' : 'local');
    } else {
        define('APP_ENV', $__envRaw);
    }
}

if (!defined('TRUSTED_PROXY_IPS')) {
    define('TRUSTED_PROXY_IPS', ['127.0.0.1', '::1']);
}

$__isTrustedProxy = static function (string $ip): bool {
    $ip = trim($ip);
    if ($ip === '' || filter_var($ip, FILTER_VALIDATE_IP) === false) {
        return false;
    }
    $list = defined('TRUSTED_PROXY_IPS') && is_array(TRUSTED_PROXY_IPS) ? TRUSTED_PROXY_IPS : ['127.0.0.1', '::1'];
    foreach ($list as $entry) {
        $entry = trim((string)$entry);
        if ($entry === '') {
            continue;
        }
        if (strpos($entry, '/') !== false) {
            [$subnet, $bitsRaw] = explode('/', $entry, 2);
            $ipBin = @inet_pton($ip);
            $subBin = @inet_pton(trim($subnet));
            if ($ipBin === false || $subBin === false || strlen($ipBin) !== strlen($subBin) || !ctype_digit(trim($bitsRaw))) {
                continue;
            }
            $bits = (int)trim($bitsRaw);
            if ($bits < 0 || $bits > strlen($ipBin) * 8) {
                continue;
            }
            $fullBytes = intdiv($bits, 8);
            $remBits = $bits % 8;
            if ($fullBytes > 0 && substr($ipBin, 0, $fullBytes) !== substr($subBin, 0, $fullBytes)) {
                continue;
            }
            if ($remBits > 0) {
                $mask = (0xFF << (8 - $remBits)) & 0xFF;
                if ((ord($ipBin[$fullBytes]) & $mask) !== (ord($subBin[$fullBytes]) & $mask)) {
                    continue;
                }
            }
            return true;
        } elseif ($ip === $entry) {
            return true;
        }
    }
    return false;
};
$__remoteAddr = trim((string)($_SERVER['REMOTE_ADDR'] ?? ''));
$__isHttps = (
    (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ||
    (!empty($_SERVER['SERVER_PORT']) && (int)$_SERVER['SERVER_PORT'] === 443) ||
    ($__isTrustedProxy($__remoteAddr) && (
        strtolower((string)($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '')) === 'https' ||
        str_contains((string)($_SERVER['HTTP_CF_VISITOR'] ?? ''), '"scheme":"https"')
    ))
);
unset($__isTrustedProxy, $__remoteAddr);

$__detectProdIconDir = static function (): string {
    $candidates = [
        'C:/Users/Administrator/Desktop/MANAGERGAME/data/icon',
        'C:/MANAGERGAME/data/icon',
        'D:/MANAGERGAME/data/icon',
        dirname(__DIR__, 2) . '/data/icon',
    ];
    foreach ($candidates as $path) {
        if (is_dir($path)) {
            return $path;
        }
    }
    return dirname(__DIR__, 2) . '/data/icon';
};

$__prodScheme = $__isHttps ? 'https' : 'http';

$ENV_PROFILES = [
    'local' => [
        'DB_HOST' => '127.0.0.1',
        'DB_PORT' => 3307,
        'DB_NAME' => 'nro',
        'DB_USER' => 'root',
        'DB_PASS' => '',
        'SITE_DOMAIN' => '127.0.0.1',
        'SITE_BASE_URL' => 'http://127.0.0.1:8080',
        'SERVER_PUBLIC_IP' => '127.0.0.1',
        'SERVER_GAME_PORT' => 14445,
        'JAVA_BRIDGE_URL' => 'http://127.0.0.1:18080',
        'JAVA_BRIDGE_SECRET' => 'NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4',
        'GAME_ICON_DIR' => dirname(__DIR__, 2) . '/data/icon',
    ],
    'prod' => [
        'DB_HOST' => '127.0.0.1',
        'DB_PORT' => 3306,
        'DB_NAME' => 'nro',
        'DB_USER' => 'root',
        'DB_PASS' => '',
        'SITE_DOMAIN' => 'trathutuoitho.online',
        'SITE_BASE_URL' => $__prodScheme . '://trathutuoitho.online',
        'SERVER_PUBLIC_IP' => '163.227.231.243',
        'SERVER_GAME_PORT' => 14445,
        'JAVA_BRIDGE_URL' => 'http://127.0.0.1:18080',
        'JAVA_BRIDGE_SECRET' => '',
        'GAME_ICON_DIR' => $__detectProdIconDir(),
    ],
];

$__missingProdSecrets = [];
if (APP_ENV === 'prod') {
    $__envDbPass = getenv('DB_PASS');
    if (!defined('DB_PASS') && $__envDbPass === false) {
        $__missingProdSecrets[] = 'DB_PASS';
    }
    $__envBridgeSecret = getenv('JAVA_BRIDGE_SECRET');
    if (!defined('JAVA_BRIDGE_SECRET') && ($__envBridgeSecret === false || trim((string)$__envBridgeSecret) === '')) {
        $__missingProdSecrets[] = 'JAVA_BRIDGE_SECRET';
    } elseif (defined('JAVA_BRIDGE_SECRET') && trim((string)JAVA_BRIDGE_SECRET) === '') {
        $__missingProdSecrets[] = 'JAVA_BRIDGE_SECRET';
    }
    if (!empty($__missingProdSecrets)) {
        error_log('[NROWEB CONFIG FATAL] Prod profile missing required secret(s) via config.secret.php/env: ' . implode(', ', $__missingProdSecrets));
        if (PHP_SAPI !== 'cli' && !headers_sent()) {
            http_response_code(503);
            header('Content-Type: text/plain; charset=UTF-8');
            header('Retry-After: 300');
        }
        exit('Service Unavailable: missing production secret configuration.');
    }
}

$__activeProfile = $ENV_PROFILES[APP_ENV] ?? $ENV_PROFILES['local'];
foreach ($__activeProfile as $__key => $__defaultVal) {
    if (defined($__key)) {
        continue;
    }
    $__envVal = getenv($__key);
    if ($__envVal !== false && $__envVal !== '') {
        if (is_bool($__defaultVal)) {
            define($__key, filter_var($__envVal, FILTER_VALIDATE_BOOLEAN));
        } elseif (is_int($__defaultVal)) {
            define($__key, (int)$__envVal);
        } elseif (is_float($__defaultVal)) {
            define($__key, (float)$__envVal);
        } else {
            define($__key, $__envVal);
        }
    } else {
        define($__key, $__defaultVal);
    }
}
unset($__rawHost, $__hostNoPort, $__isHttps, $__prodHosts, $__envRaw, $__prodScheme, $__detectProdIconDir, $ENV_PROFILES, $__activeProfile, $__key, $__defaultVal, $__envVal, $__missingProdSecrets, $__envDbPass, $__envBridgeSecret);

if (!defined('DB_CHARSET')) {
    define('DB_CHARSET', 'utf8mb4');
}

define('SERVER_NAME', 'Trả Thù Tuổi Thơ');
define('SERVER_LIST', [
    1 => 'Trả Thù Tuổi Thơ - Server 1',
]);

// Tương thích với server Java (beardev.java & Service.java kiểm tra account.password trực tiếp)
// Vẫn hỗ trợ password_verify() nếu mật khẩu là hash $2y$/$argon2
define('GAME_COMPAT_PLAINTEXT_PASSWORD', true);

define('SESSION_IDLE_TIMEOUT', 1800); // 30 phút
define('RATE_LIMIT_MAX_ATTEMPTS', 5);
define('RATE_LIMIT_WINDOW', 300); // 5 phút
define('SITE_TITLE', 'Chú Bé Rồng Online - ' . SERVER_NAME);

// =========================================================================
// LINK TẢI GAME (Sửa trực tiếp URL hoặc phiên bản tại đây)
// =========================================================================
define('LINK_TAI_IOS', 'https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho-unsigned.ipa');
define('VERSION_IOS', 'v2.4.7 IPA');

define('LINK_TAI_PC', 'https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho-Win64.zip');
define('VERSION_PC', 'v2.4.5');

define('LINK_TAI_ANDROID_APK', 'https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho.apk');
define('VERSION_ANDROID_APK', 'v2.4.5 APK');

define('LINK_TAI_ANDROID_PLAY', '');
define('VERSION_ANDROID_PLAY', '');

define('LINK_TAI_JAVA', 'https://github.com/dangcntt/nrober/releases/download/win64-v2.4.5-prod/TraThuTuoiTho.jar');
define('VERSION_JAVA', 'v2.4.5 JAR');

// =========================================================================
// LINK CỘNG ĐỒNG (Để trống '' nếu muốn ẩn nút đó trên web)
// =========================================================================
define('LINK_ZALO_BOX', 'https://zalo.me/g/rtfz1ajbwu1gbmngxaqe');

define('COMMUNITY_LINKS', [
    ['label' => '💬 Box Zalo Cộng Đồng', 'url' => LINK_ZALO_BOX],
]);

