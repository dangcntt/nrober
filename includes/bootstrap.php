<?php
if (!defined('APP_INIT')) {
    define('APP_INIT', true);
}

if (date_default_timezone_get() !== 'Asia/Ho_Chi_Minh') {
    date_default_timezone_set('Asia/Ho_Chi_Minh');
}

$rootDir = dirname(__DIR__);
require_once $rootDir . '/config/config.php';
require_once $rootDir . '/config/db.php';
require_once $rootDir . '/includes/security.php';
web_ddos_guard();
require_once $rootDir . '/includes/auth.php';
require_once $rootDir . '/includes/rankings.php';

$noCachePage = defined('NO_CACHE_PAGE') && NO_CACHE_PAGE === true;
send_security_headers($noCachePage);
start_secure_session();

$pdo = get_db();
$currentUser = current_account($pdo);
