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

// Bảo mật Webhook nạp tiền (khớp với SePay / Casso / MacroDroid / Gmail Apps Script)
// define('TOPUP_WEBHOOK_SECRET', 'THAY_BANG_SECRET_WEBHOOK_NGAU_NHIEN_DAI_32_KY_TU');
// define('TOPUP_PROMO_MULTIPLIER', 1.0); // 1.0 = 1:1 | 1.2 = khuyến mãi +20%

// Thông tin nhận tiền VietQR Ngân hàng (nhận được cả MoMo & mọi App Ngân hàng)
// define('TOPUP_BANK_ID', 'MB');              // Mã VietQR: MB, VCB, TCB, ACB, BIDV, VTB...
// define('TOPUP_BANK_NAME', 'MB Bank');
// define('TOPUP_BANK_ACCOUNT', 'SO_TAI_KHOAN');
// define('TOPUP_BANK_OWNER', 'TEN CHU TAI KHOAN KHONG DAU');

// Thông tin Ví MoMo cá nhân (kết hợp MacroDroid hoặc Google Apps Script)
// define('TOPUP_MOMO_PHONE', '09xxxxxxxx');
// define('TOPUP_MOMO_OWNER', 'TEN CHU VI MOMO');
