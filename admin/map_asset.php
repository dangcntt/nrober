<?php
/**
 * NRO Web Admin — Map Binary Asset Proxy (auth-protected)
 * Streams rendered map previews, tiles, bg_layers, bg_items, mobs, and NPCs
 * via Java Live Bridge (with local filesystem fallback for bg_item).
 */
if (!defined('APP_INIT')) {
    define('APP_INIT', true);
}
require_once __DIR__ . '/_guard.php';

if (!$currentUser || !admin_is_authorized($currentUser)) {
    http_response_code(403);
    exit;
}

$type = strtolower(trim((string)($_GET['type'] ?? 'preview')));
$allowed = ['preview', 'tile', 'bg_layer', 'bg_item', 'mob', 'npc_stand'];
if (!in_array($type, $allowed, true)) {
    http_response_code(400);
    exit;
}

$payload = ['type' => $type];
foreach (['id', 'tile_id', 'idx', 'img', 'w'] as $numKey) {
    if (isset($_GET[$numKey]) && $_GET[$numKey] !== '') {
        $payload[$numKey] = (int)$_GET[$numKey];
    }
}
if (isset($_GET['name'])) {
    $payload['name'] = preg_replace('/[^0-9a-zA-Z_-]/', '', (string)$_GET['name']);
}
if (isset($_GET['full'])) {
    $payload['full'] = ($_GET['full'] === '1' || $_GET['full'] === 'true');
}

// Try Java Live Bridge first
if (function_exists('admin_bridge_call')) {
    $br = admin_bridge_call('map_asset', $payload, 'GET', $currentUser);
    if (!empty($br['reachable']) && is_array($br['data'] ?? null) && !empty($br['data']['ok']) && !empty($br['data']['data_b64'])) {
        $raw = base64_decode((string)$br['data']['data_b64'], true);
        if ($raw !== false && strlen($raw) > 0) {
            $ct = (string)($br['data']['content_type'] ?? 'image/png');
            $cc = (string)($br['data']['cache_control'] ?? 'public, max-age=120');
            header('Content-Type: ' . $ct);
            header('Cache-Control: ' . $cc);
            header('X-Content-Type-Options: nosniff');
            header('Content-Length: ' . strlen($raw));
            echo $raw;
            exit;
        }
    }
}

// Local disk fallback for bg_item thumbnails when Bridge is offline
if ($type === 'bg_item' && isset($payload['img']) && $payload['img'] >= 0) {
    $imgId = (int)$payload['img'];
    $roots = [
        dirname(__DIR__, 2) . '/data/item_bg_temp',
        '/var/www/data/item_bg_temp',
        'C:/Users/Administrator/Desktop/MANAGERGAME/data/item_bg_temp',
    ];
    foreach ($roots as $root) {
        if (!is_dir($root)) {
            continue;
        }
        foreach (['x2', 'x4', 'x3', 'x1'] as $z) {
            $f = $root . '/' . $z . '/' . $imgId . '.png';
            if (is_file($f)) {
                header('Content-Type: image/png');
                header('Cache-Control: public, max-age=3600');
                header('X-Content-Type-Options: nosniff');
                header('Content-Length: ' . filesize($f));
                readfile($f);
                exit;
            }
        }
    }
}

http_response_code(404);
exit;
