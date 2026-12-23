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

function admin_find_icon_png(int $iconId): ?string
{
    if ($iconId <= 0) {
        return null;
    }
    static $candidates = null;
    if ($candidates === null) {
        $list = [];
        if (defined('GAME_ICON_DIR') && GAME_ICON_DIR !== '') {
            $list[] = rtrim(GAME_ICON_DIR, '/\\');
        }
        $list[] = dirname(__DIR__, 2) . '/data/icon';
        $list[] = '/var/www/data/icon';
        $list[] = 'C:/Users/Administrator/Desktop/MANAGERGAME/data/icon';
        $candidates = array_values(array_unique($list));
    }

    $zooms = ['x2', 'x3', 'x4', 'x1'];
    foreach ($candidates as $base) {
        if (!is_dir($base)) {
            continue;
        }
        foreach ($zooms as $z) {
            $path = $base . '/' . $z . '/' . $iconId . '.png';
            if (is_file($path)) {
                return $path;
            }
        }
    }
    return null;
}

function admin_extract_first_part_icon(PDO $pdo, int $partId): int
{
    if ($partId < 0) {
        return -1;
    }
    $stmt = $pdo->prepare('SELECT DATA FROM part WHERE id = ? LIMIT 1');
    $stmt->execute([$partId]);
    $raw = $stmt->fetchColumn();
    if (!is_string($raw) || trim($raw) === '') {
        return -1;
    }
    $arr = json_decode($raw, true);
    if (!is_array($arr)) {
        return -1;
    }
    foreach ($arr as $entry) {
        if (is_array($entry) && isset($entry[0]) && (int)$entry[0] > 0) {
            return (int)$entry[0];
        }
    }
    return -1;
}

function admin_resolve_head_icon_file(PDO $pdo, int $headId): ?string
{
    if ($headId < 0) {
        return null;
    }
    // 1. Ưu tiên bảng head_avatar
    $stmt = $pdo->prepare('SELECT avatar_id FROM head_avatar WHERE head_id = ? LIMIT 1');
    $stmt->execute([$headId]);
    $av = $stmt->fetchColumn();
    if ($av !== false && (int)$av > 0) {
        $f = admin_find_icon_png((int)$av);
        if ($f !== null) {
            return $f;
        }
    }
    // 2. Fallback sprite đầu tiên trong bảng part
    $partIcon = admin_extract_first_part_icon($pdo, $headId);
    if ($partIcon > 0) {
        return admin_find_icon_png($partIcon);
    }
    return null;
}

$foundFile = null;

try {
    // 1. Direct icon ID (?id=)
    if (isset($_GET['id']) && (int)$_GET['id'] > 0) {
        $foundFile = admin_find_icon_png((int)$_GET['id']);
    }

    // 2. Item template (?item_id=)
    if ($foundFile === null && isset($_GET['item_id']) && (int)$_GET['item_id'] >= 0 && $pdo) {
        $stmt = $pdo->prepare('SELECT icon_id FROM item_template WHERE id = ? LIMIT 1');
        $stmt->execute([(int)$_GET['item_id']]);
        $val = $stmt->fetchColumn();
        if ($val !== false && (int)$val > 0) {
            $foundFile = admin_find_icon_png((int)$val);
        }
    }

    // 3. Clan flag (?flag=)
    if ($foundFile === null && isset($_GET['flag']) && (int)$_GET['flag'] >= 0 && $pdo) {
        $stmt = $pdo->prepare('SELECT icon_id FROM flag_bag WHERE id = ? LIMIT 1');
        $stmt->execute([(int)$_GET['flag']]);
        $val = $stmt->fetchColumn();
        if ($val !== false && (int)$val > 0) {
            $foundFile = admin_find_icon_png((int)$val);
        }
    }

    // 4. Part sprite preview (?part=)
    if ($foundFile === null && isset($_GET['part']) && (int)$_GET['part'] >= 0 && $pdo) {
        $partIcon = admin_extract_first_part_icon($pdo, (int)$_GET['part']);
        if ($partIcon > 0) {
            $foundFile = admin_find_icon_png($partIcon);
        }
    }

    // 5. Head avatar / Boss / Player / Bot (?head=)
    if ($foundFile === null && isset($_GET['head']) && (int)$_GET['head'] >= 0 && $pdo) {
        $foundFile = admin_resolve_head_icon_file($pdo, (int)$_GET['head']);
    }

    // 6. NPC template (?npc=)
    if ($foundFile === null && isset($_GET['npc']) && (int)$_GET['npc'] >= 0 && $pdo) {
        $stmt = $pdo->prepare('SELECT avatar, head FROM npc_template WHERE id = ? LIMIT 1');
        $stmt->execute([(int)$_GET['npc']]);
        $row = $stmt->fetch(PDO::FETCH_ASSOC);
        if ($row) {
            if ((int)$row['avatar'] > 0) {
                $foundFile = admin_find_icon_png((int)$row['avatar']);
            }
            if ($foundFile === null && (int)$row['head'] >= 0) {
                $foundFile = admin_resolve_head_icon_file($pdo, (int)$row['head']);
            }
        }
    }
} catch (Throwable $e) {
    $foundFile = null;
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
