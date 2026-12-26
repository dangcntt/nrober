<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

// Cấu hình kết nối DB & Server dành riêng cho Docker Compose
define('APP_ENV', strtolower(getenv('APP_ENV') ?: 'prod'));
define('DB_HOST', getenv('DB_HOST') ?: 'db');
define('DB_PORT', (int)(getenv('DB_PORT') ?: 3306));
define('DB_NAME', getenv('DB_NAME') ?: 'nro');
define('DB_USER', getenv('DB_USER') ?: 'root');
define('DB_PASS', getenv('DB_PASS') !== false ? getenv('DB_PASS') : 'nro123456');
define('DB_CHARSET', 'utf8mb4');

define('SERVER_NAME', 'Trả Thù Tuổi Thơ');
define('SITE_DOMAIN', getenv('SITE_DOMAIN') ?: 'trathutuoitho.online');
define('SITE_BASE_URL', getenv('SITE_BASE_URL') ?: 'https://trathutuoitho.online');
define('SERVER_PUBLIC_IP', getenv('SERVER_PUBLIC_IP') ?: '163.227.231.243');
define('SERVER_GAME_PORT', 14445);
define('SERVER_LIST', [
    1 => 'Trả Thù Tuổi Thơ - Server 1 (' . SERVER_PUBLIC_IP . ':' . SERVER_GAME_PORT . ')',
]);

// Proxy tin cậy trong Docker Compose (cho phép ghi đè qua biến môi trường TRUSTED_PROXY_IPS)
if (!defined('TRUSTED_PROXY_IPS')) {
    $rawTrustedProxies = trim((string)(getenv('TRUSTED_PROXY_IPS') ?: '127.0.0.1,::1,172.16.0.0/12'));
    $trustedProxyList = array_values(array_filter(array_map('trim', explode(',', $rawTrustedProxies)), static fn($v) => $v !== ''));
    define('TRUSTED_PROXY_IPS', $trustedProxyList ?: ['127.0.0.1', '::1']);
}

// Tương thích với server Java (beardev.java & Service.java kiểm tra account.password trực tiếp)
// Vẫn hỗ trợ password_verify() nếu mật khẩu là hash $2y$/$argon2
define('GAME_COMPAT_PLAINTEXT_PASSWORD', true);

// Kết nối Java Live Bridge nội bộ mạng Docker Compose
define('JAVA_BRIDGE_URL', getenv('JAVA_BRIDGE_URL') ?: 'http://server:18080');
define('JAVA_BRIDGE_SECRET', getenv('JAVA_BRIDGE_SECRET') ?: 'NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4');

// Thư mục icon vật phẩm trong container web
define('GAME_ICON_DIR', getenv('GAME_ICON_DIR') ?: '/var/www/data/icon');

// Cấu hình nạp tiền tự động (VietQR SePay/Casso + MoMo MacroDroid/Gmail)
define('TOPUP_SANDBOX_ENABLED', filter_var(getenv('TOPUP_SANDBOX_ENABLED') ?: 'false', FILTER_VALIDATE_BOOLEAN));
define('TOPUP_WEBHOOK_SECRET', getenv('TOPUP_WEBHOOK_SECRET') ?: 'CHANGE_ME_PROD_WEBHOOK_SECRET');
define('TOPUP_SYNTAX_PREFIX', getenv('TOPUP_SYNTAX_PREFIX') ?: 'NROBEAR');
define('TOPUP_MIN_AMOUNT', (int)(getenv('TOPUP_MIN_AMOUNT') ?: 10000));
define('TOPUP_PROMO_MULTIPLIER', (float)(getenv('TOPUP_PROMO_MULTIPLIER') ?: 1.0));
define('TOPUP_BANK_ID', getenv('TOPUP_BANK_ID') ?: 'MB');
define('TOPUP_BANK_NAME', getenv('TOPUP_BANK_NAME') ?: 'MB Bank');
define('TOPUP_BANK_ACCOUNT', getenv('TOPUP_BANK_ACCOUNT') ?: '0000000000');
define('TOPUP_BANK_OWNER', getenv('TOPUP_BANK_OWNER') ?: 'NGUYEN MINH DANG');
define('TOPUP_MOMO_PHONE', getenv('TOPUP_MOMO_PHONE') ?: '0900000000');
define('TOPUP_MOMO_OWNER', getenv('TOPUP_MOMO_OWNER') ?: 'NGUYEN MINH DANG');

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

define('LINK_NAP_NGOC', 'tai-khoan.php');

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
