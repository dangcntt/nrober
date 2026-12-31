<?php
declare(strict_types=1);

define('APP_INIT', true);
require_once __DIR__ . '/config/config.php';

header('Content-Type: application/json; charset=UTF-8');
header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
header('Pragma: no-cache');

$cacheTtlSec = 2;
$now = time();
$bridgeUrl = rtrim(defined('JAVA_BRIDGE_URL') ? (string)JAVA_BRIDGE_URL : 'http://127.0.0.1:18080', '/');
$secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';

$cacheFile = sys_get_temp_dir() . DIRECTORY_SEPARATOR
    . 'nrobear_live_online_' . substr(hash('sha256', __DIR__ . '|' . $bridgeUrl), 0, 10) . '.json';

if (is_file($cacheFile) && !is_link($cacheFile) && ($now - (int)@filemtime($cacheFile)) < $cacheTtlSec) {
    $cachedRaw = @file_get_contents($cacheFile);
    if (is_string($cachedRaw) && $cachedRaw !== '') {
        echo $cachedRaw;
        exit;
    }
}

$result = [
    'ok' => true,
    'server_online' => false,
    'online_players' => 0,
    'source' => 'offline',
    'updated_at' => $now,
];

if (trim($secret) !== '') {
    $healthCtx = stream_context_create([
        'http' => [
            'method' => 'GET',
            'timeout' => 0.8,
            'ignore_errors' => true,
            'header' => "X-Bridge-Secret: {$secret}\r\nAccept: application/json\r\n",
        ],
    ]);
    $healthRaw = @file_get_contents($bridgeUrl . '/health', false, $healthCtx);
    $health = is_string($healthRaw) ? json_decode($healthRaw, true) : null;

    if (is_array($health) && !empty($health['ok'])) {
        if (array_key_exists('online_players', $health)) {
            $result['server_online'] = array_key_exists('server_online', $health)
                ? (bool)$health['server_online']
                : true;
            $result['online_players'] = max(0, (int)$health['online_players']);
            $result['source'] = 'health';
        } else {
            // Fallback khi BE chua rebuild field online_players tren /health
            $body = json_encode([
                'method' => 'GET',
                'action' => 'overview',
                'admin_id' => 0,
                'admin_user' => 'public_online',
                'payload' => new stdClass(),
            ], JSON_UNESCAPED_UNICODE);
            $apiCtx = stream_context_create([
                'http' => [
                    'method' => 'POST',
                    'timeout' => 1.2,
                    'ignore_errors' => true,
                    'header' => "Content-Type: application/json\r\nX-Bridge-Secret: {$secret}\r\nAccept: application/json\r\n",
                    'content' => $body,
                ],
            ]);
            $apiRaw = @file_get_contents($bridgeUrl . '/api', false, $apiCtx);
            $api = is_string($apiRaw) ? json_decode($apiRaw, true) : null;
            if (is_array($api) && !empty($api['ok']) && isset($api['data']['server']) && is_array($api['data']['server'])) {
                $srv = $api['data']['server'];
                $result['server_online'] = !isset($srv['online']) || (bool)$srv['online'];
                $result['online_players'] = max(0, (int)($srv['online_players'] ?? 0));
                $result['source'] = 'overview';
            } else {
                $result['server_online'] = true;
                $result['source'] = 'health';
            }
        }
    }
}

$json = json_encode($result, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
if (is_string($json) && $json !== '') {
    @file_put_contents($cacheFile, $json, LOCK_EX);
    echo $json;
} else {
    echo '{"ok":true,"server_online":false,"online_players":0,"source":"offline","updated_at":' . $now . '}';
}
