<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

// Cấu hình kết nối DB & Server dành riêng cho Docker Compose
define('DB_HOST', getenv('DB_HOST') ?: 'db');
define('DB_PORT', (int)(getenv('DB_PORT') ?: 3306));
define('DB_NAME', getenv('DB_NAME') ?: 'nro');
define('DB_USER', getenv('DB_USER') ?: 'root');
define('DB_PASS', getenv('DB_PASS') !== false ? getenv('DB_PASS') : 'nro123456');
define('DB_CHARSET', 'utf8mb4');

define('SERVER_NAME', 'NROBEAR');
define('SERVER_PUBLIC_IP', '127.0.0.1');
define('SERVER_GAME_PORT', 14445);
define('SERVER_LIST', [
    1 => 'NROBEAR - Server 1 (127.0.0.1:14445)',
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

define('LINK_NAP_NGOC', 'https://pay.teamobi.com/?game=nr&name=');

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
