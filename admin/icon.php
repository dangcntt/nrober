<?php
require_once __DIR__ . '/_guard.php';

if (!$currentUser) {
    http_response_code(401);
    exit;
}
if (!admin_is_authorized($currentUser)) {
    http_response_code(403);
    exit;
}

$iconId = isset($_GET['id']) ? (int)$_GET['id'] : -1;
$itemId = isset($_GET['item_id']) ? (int)$_GET['item_id'] : -1;

if ($iconId <= 0 && $itemId >= 0 && $pdo) {
    try {
        $stmt = $pdo->prepare('SELECT icon_id FROM item_template WHERE id = ? LIMIT 1');
        $stmt->execute([$itemId]);
        $val = $stmt->fetchColumn();
        if ($val !== false) {
            $iconId = (int)$val;
        }
    } catch (Throwable $e) {
        $iconId = -1;
    }
}

$foundFile = null;
if ($iconId > 0) {
    $candidates = [];
    if (defined('GAME_ICON_DIR') && GAME_ICON_DIR !== '') {
        $candidates[] = rtrim(GAME_ICON_DIR, '/\\');
    }
    $candidates[] = dirname(__DIR__, 2) . '/data/icon';
    $candidates[] = '/var/www/data/icon';
    $candidates[] = 'C:/Users/Administrator/Desktop/MANAGERGAME/data/icon';
    $candidates = array_values(array_unique($candidates));

    $zooms = ['x2', 'x3', 'x4', 'x1'];
    foreach ($candidates as $base) {
        if (!is_dir($base)) {
            continue;
        }
        foreach ($zooms as $z) {
            $path = $base . '/' . $z . '/' . $iconId . '.png';
            if (is_file($path)) {
                $foundFile = $path;
                break 2;
            }
        }
    }
}

if ($foundFile !== null) {
    header('Content-Type: image/png');
    header('Cache-Control: private, max-age=604800');
    header('Content-Length: ' . filesize($foundFile));
    readfile($foundFile);
    exit;
}

// Placeholder SVG khi không tìm thấy file PNG icon
header('Content-Type: image/svg+xml; charset=UTF-8');
header('Cache-Control: private, max-age=3600');
echo '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32">'
   . '<rect x="1" y="1" width="30" height="30" rx="6" fill="#1e2738" stroke="#475569" stroke-width="1.5"/>'
   . '<circle cx="16" cy="16" r="7" fill="none" stroke="#f59e0b" stroke-width="1.8" opacity="0.65"/>'
   . '<circle cx="16" cy="16" r="2" fill="#f59e0b" opacity="0.75"/>'
   . '</svg>';
