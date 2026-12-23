<?php
define('APP_INIT', true);
require_once dirname(__DIR__) . '/config/config.php';

header('Content-Type: text/plain; charset=UTF-8');
header('X-Robots-Tag: noindex, nofollow');
header('Cache-Control: no-store, no-cache, must-revalidate');
header('Pragma: no-cache');

echo 'Trả Thù Tuổi Thơ:' . SERVER_PUBLIC_IP . ':' . SERVER_GAME_PORT . ':0:0:0,0,0';
