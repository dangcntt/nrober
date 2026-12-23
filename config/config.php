<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

// =========================================================================
// CHỈ CẦN ĐỔI 1 BIẾN NÀY: 'auto' (tự nhận diện theo domain), 'local' hoặc 'prod'
// Hoặc đặt biến môi trường APP_ENV=prod trên VPS / Docker
// =========================================================================
$__rawHost = strtolower((string)($_SERVER['HTTP_HOST'] ?? ''));
$__hostNoPort = preg_replace('/:\d+$/', '', $__rawHost);
$__isHttps = (
    (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ||
    (!empty($_SERVER['SERVER_PORT']) && (int)$_SERVER['SERVER_PORT'] === 443) ||
    strtolower((string)($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '')) === 'https' ||
    str_contains((string)($_SERVER['HTTP_CF_VISITOR'] ?? ''), '"scheme":"https"')
);
$__prodHosts = ['trathutuoitho.online', 'www.trathutuoitho.online', '163.227.231.243'];

if (!defined('APP_ENV')) {
    $__envRaw = strtolower(trim((string)(getenv('APP_ENV') ?: 'auto')));
    if ($__envRaw === 'auto' || $__envRaw === '') {
        define('APP_ENV', in_array($__hostNoPort, $__prodHosts, true) ? 'prod' : 'local');
    } else {
        define('APP_ENV', $__envRaw);
    }
}

// Cho phép ghi đè mật khẩu DB, secret, STK ngân hàng / MoMo ngoài Git
if (is_file(__DIR__ . '/config.secret.php')) {
    require_once __DIR__ . '/config.secret.php';
}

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
        // Cấu hình nạp tiền (Local cho phép Sandbox giả lập webhook)
        'TOPUP_SANDBOX_ENABLED' => true,
        'TOPUP_WEBHOOK_SECRET' => 'LOCAL_DEV_WEBHOOK_SECRET_2026',
        'TOPUP_SYNTAX_PREFIX' => 'NROBEAR',
        'TOPUP_MIN_AMOUNT' => 10000,
        'TOPUP_PROMO_MULTIPLIER' => 1.0,
        'TOPUP_BANK_ID' => 'MB',
        'TOPUP_BANK_NAME' => 'MB Bank',
        'TOPUP_BANK_ACCOUNT' => '0000000000',
        'TOPUP_BANK_OWNER' => 'NGUYEN MINH DANG',
        'TOPUP_MOMO_PHONE' => '0900000000',
        'TOPUP_MOMO_OWNER' => 'NGUYEN MINH DANG',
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
        'JAVA_BRIDGE_SECRET' => 'NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4',
        'GAME_ICON_DIR' => $__detectProdIconDir(),
        // Cấu hình nạp tiền (Prod TẮT Sandbox, BẮT BUỘC đặt secret thật trong config.secret.php)
        'TOPUP_SANDBOX_ENABLED' => false,
        'TOPUP_WEBHOOK_SECRET' => 'CHANGE_ME_PROD_WEBHOOK_SECRET',
        'TOPUP_SYNTAX_PREFIX' => 'NROBEAR',
        'TOPUP_MIN_AMOUNT' => 10000,
        'TOPUP_PROMO_MULTIPLIER' => 1.0,
        'TOPUP_BANK_ID' => 'MB',
        'TOPUP_BANK_NAME' => 'MB Bank',
        'TOPUP_BANK_ACCOUNT' => '0000000000',
        'TOPUP_BANK_OWNER' => 'NGUYEN MINH DANG',
        'TOPUP_MOMO_PHONE' => '0900000000',
        'TOPUP_MOMO_OWNER' => 'NGUYEN MINH DANG',
    ],
];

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
unset($__rawHost, $__hostNoPort, $__isHttps, $__prodHosts, $__envRaw, $__prodScheme, $__detectProdIconDir, $ENV_PROFILES, $__activeProfile, $__key, $__defaultVal, $__envVal);

if (!defined('DB_CHARSET')) {
    define('DB_CHARSET', 'utf8mb4');
}

define('SERVER_NAME', 'NROBEAR');
define('SERVER_LIST', [
    1 => 'NROBEAR - Server 1 (' . SERVER_PUBLIC_IP . ':' . SERVER_GAME_PORT . ')',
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
define('LINK_TAI_IOS', 'https://ios.gomobi.vn/game-ngoc-rong-online');
define('VERSION_IOS', 'IOS');

define('LINK_TAI_PC', 'http://dl.teamobi.com/drive/get/vP');
define('VERSION_PC', '252');

define('LINK_TAI_ANDROID_APK', 'http://dl.teamobi.com/drive/get/uN');
define('VERSION_ANDROID_APK', '250');

define('LINK_TAI_ANDROID_PLAY', 'https://play.google.com/store/apps/details?id=com.bluedragonss.boysss');
define('VERSION_ANDROID_PLAY', '252');

define('LINK_TAI_JAVA', 'https://wap2.gomobi.vn/game2/jar/116/1');
define('VERSION_JAVA', '252');

define('LINK_NAP_NGOC', 'nap-tien.php');

// =========================================================================
// LINK CỘNG ĐỒNG (Để trống '' nếu muốn ẩn nút đó trên web)
// =========================================================================
define('LINK_FANPAGE', '');
define('LINK_GROUP_FB', '');
define('LINK_ZALO_THONG_BAO', 'https://zalo.me/g/d7buqta3pj31jx3gifrx');
define('LINK_ZALO_CHAT_1', 'https://zalo.me/g/zahdqy1wheul86t7w22j');
define('LINK_ZALO_CHAT_2', 'https://zalo.me/g/badewlx69tbj5idzfpcm');
define('LINK_ZALO_CHAT_3', 'https://zalo.me/g/bthaqcgfut94hvttcsli');
define('LINK_DISCORD', 'https://discord.gg/yAev8XgR');
define('LINK_TELEGRAM', 'https://t.me/nroteamobi');

define('COMMUNITY_LINKS', [
    ['label' => '📘 Fanpage',         'url' => LINK_FANPAGE],
    ['label' => '👥 Group Facebook',  'url' => LINK_GROUP_FB],
    ['label' => '📦 Zalo Thông Báo',  'url' => LINK_ZALO_THONG_BAO],
    ['label' => '📦 Zalo Box Chat 1', 'url' => LINK_ZALO_CHAT_1],
    ['label' => '📦 Zalo Box Chat 2', 'url' => LINK_ZALO_CHAT_2],
    ['label' => '📦 Zalo Box Chat 3', 'url' => LINK_ZALO_CHAT_3],
    ['label' => '💬 Box Discord',     'url' => LINK_DISCORD],
    ['label' => '✈️ Box Telegram',    'url' => LINK_TELEGRAM],
]);

