<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

/**
 * Copy file này thành config.secret.php trên VPS thật (file đã nằm trong .gitignore).
 * Bất kỳ hằng số nào define ở đây sẽ ưu tiên ghi đè lên $ENV_PROFILES trong config.php.
 */

// define('APP_ENV', 'prod');

// Database VPS
// define('DB_HOST', '127.0.0.1');
// define('DB_PORT', 3306);
// define('DB_NAME', 'nro');
// define('DB_USER', 'root');
// define('DB_PASS', 'MAT_KHAU_DB_VPS');

// Đường dẫn Live Bridge & Icon trên VPS
// define('SITE_BASE_URL', 'https://trathutuoitho.online');
// define('SERVER_PUBLIC_IP', '163.227.231.243');
// define('JAVA_BRIDGE_SECRET', 'THAY_BANG_CHUOI_BI_MAT_RIENG');
// define('GAME_ICON_DIR', 'C:/Users/Administrator/Desktop/MANAGERGAME/data/icon');
