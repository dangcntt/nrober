<?php
define('NO_CACHE_PAGE', true);
require_once dirname(__DIR__) . '/includes/bootstrap.php';

function admin_is_authorized(?array $user): bool
{
    if (!$user) {
        return false;
    }
    return (int)($user['ban'] ?? 0) === 0 && (int)($user['is_admin'] ?? 0) === 1;
}

function admin_require_page(?array $user): void
{
    if (!$user) {
        header('Location: ../dang-nhap.php?redirect=admin/index.php');
        exit;
    }
    if (!admin_is_authorized($user)) {
        http_response_code(403);
        header('Content-Type: text/html; charset=UTF-8');
        echo '<!DOCTYPE html><html lang="vi"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">'
           . '<title>403 - Không có quyền truy cập</title>'
           . '<style>body{margin:0;min-height:100vh;display:grid;place-items:center;background:#0f141e;color:#f1f5f9;font-family:system-ui,sans-serif;padding:24px;}'
           . '.box{max-width:440px;background:#161d2b;border:1.5px solid #ef4444;border-radius:14px;padding:28px;text-align:center;}'
           . 'h1{margin:0 0 8px;font-size:22px;color:#fca5a5;}p{margin:0 0 20px;color:#cbd5e1;font-size:14px;line-height:1.55;}'
           . 'a{display:inline-block;padding:10px 18px;border-radius:8px;background:#f59e0b;color:#0f141e;font-weight:700;text-decoration:none;}</style>'
           . '</head><body><div class="box"><h1>403 — Chỉ dành cho Admin</h1>'
           . '<p>Tài khoản <strong>' . e($user['username']) . '</strong> không có quyền quản trị (<code>is_admin = 1</code>) để truy cập Web Admin Panel.</p>'
           . '<a href="../trang-chu.php">Quay về Trang Chủ</a></div></body></html>';
        exit;
    }
}

function admin_json_response(array $payload, int $status = 200): void
{
    http_response_code($status);
    header('Content-Type: application/json; charset=UTF-8');
    echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

function admin_require_api(?array $user): void
{
    if (!$user) {
        admin_json_response(['ok' => false, 'message' => 'Bạn chưa đăng nhập.'], 401);
    }
    if (!admin_is_authorized($user)) {
        admin_json_response(['ok' => false, 'message' => 'Truy cập bị từ chối: chỉ tài khoản role Admin (is_admin=1) mới được sử dụng API này.'], 403);
    }
    $method = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
    if ($method === 'POST') {
        $csrf = $_SERVER['HTTP_X_CSRF_TOKEN'] ?? ($_POST['csrf_token'] ?? null);
        if (!verify_csrf(is_string($csrf) ? $csrf : null)) {
            admin_json_response(['ok' => false, 'message' => 'CSRF token không hợp lệ hoặc đã hết hạn. Vui lòng tải lại trang.'], 403);
        }
    }
}

function admin_bridge_health(): array
{
    $url = rtrim(defined('JAVA_BRIDGE_URL') ? JAVA_BRIDGE_URL : 'http://127.0.0.1:18080', '/') . '/health';
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    if (trim($secret) === '') {
        return ['online' => false, 'status' => 0, 'message' => 'Java Live Bridge bị tắt (chưa cấu hình JAVA_BRIDGE_SECRET).'];
    }
    $ctx = stream_context_create([
        'http' => [
            'method' => 'GET',
            'timeout' => 1.0,
            'ignore_errors' => true,
            'header' => "X-Bridge-Secret: {$secret}\r\nAccept: application/json\r\n",
        ],
    ]);
    $raw = @file_get_contents($url, false, $ctx);
    if ($raw === false) {
        return ['online' => false, 'status' => 0, 'message' => 'Java Live Bridge chưa bật (đang dùng chế độ DB trực tiếp).'];
    }
    $data = json_decode($raw, true);
    $online = is_array($data) && !empty($data['ok']);
    return [
        'online' => $online,
        'status' => $online ? 200 : 403,
        'message' => $online ? 'Đã kết nối Live Bridge — Push đồ trực tiếp vào RAM game.' : 'Bridge phản hồi nhưng sai khóa bí mật.',
        'meta' => is_array($data) ? $data : null,
    ];
}

function admin_bridge_call(string $action, array $payload, string $method, array $admin): array
{
    $url = rtrim(defined('JAVA_BRIDGE_URL') ? JAVA_BRIDGE_URL : 'http://127.0.0.1:18080', '/') . '/api';
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    if (trim($secret) === '') {
        return ['reachable' => false, 'status' => 0, 'data' => null];
    }
    $body = json_encode([
        'method' => strtoupper($method),
        'action' => $action,
        'admin_id' => (int)($admin['id'] ?? -1),
        'admin_user' => (string)($admin['username'] ?? 'Admin'),
        'payload' => (object)$payload,
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

    $ctx = stream_context_create([
        'http' => [
            'method' => 'POST',
            'timeout' => 2.5,
            'ignore_errors' => true,
            'header' => "Content-Type: application/json; charset=UTF-8\r\nX-Bridge-Secret: {$secret}\r\nContent-Length: " . strlen($body) . "\r\n",
            'content' => $body,
        ],
    ]);
    $raw = @file_get_contents($url, false, $ctx);
    if ($raw === false) {
        return ['reachable' => false, 'status' => 0, 'data' => null];
    }
    $status = 200;
    if (isset($http_response_header) && is_array($http_response_header)) {
        for ($hi = count($http_response_header) - 1; $hi >= 0; $hi--) {
            if (preg_match('#^HTTP/\S+\s+(\d{3})#i', (string)$http_response_header[$hi], $m) === 1) {
                $status = (int)$m[1];
                break;
            }
        }
    }
    $decoded = json_decode($raw, true);
    return [
        'reachable' => is_array($decoded),
        'status' => $status,
        'data' => is_array($decoded) ? $decoded : null,
    ];
}

function admin_audit_log(string $actor, string $module, string $message): void
{
    $dir = __DIR__ . '/logs';
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }
    $row = [
        'time' => date('Y-m-d H:i:s'),
        'actor' => $actor,
        'ip' => function_exists('get_client_ip') ? get_client_ip() : '',
        'module' => $module,
        'message' => $message,
    ];
    @file_put_contents(
        $dir . '/admin_audit.jsonl',
        json_encode($row, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES) . "\n",
        FILE_APPEND | LOCK_EX
    );
}

function admin_read_audit_logs(int $limit = 80): array
{
    $file = __DIR__ . '/logs/admin_audit.jsonl';
    if (!is_file($file)) {
        return [];
    }
    $lines = @file($file, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
    if (!is_array($lines)) {
        return [];
    }
    $lines = array_reverse(array_slice($lines, -$limit));
    $out = [];
    foreach ($lines as $line) {
        $row = json_decode($line, true);
        if (is_array($row)) {
            $out[] = $row;
        }
    }
    return $out;
}

/**
 * Giải mã chính xác định dạng items_bag / items_box / items_body của server Java (WebAdminCodec).
 */
function nro_decode_items(?string $raw): array
{
    if ($raw === null || trim($raw) === '') {
        return [];
    }
    $outer = json_decode($raw, true);
    if (!is_array($outer)) {
        return [];
    }
    $now = (int)round(microtime(true) * 1000);
    $slots = [];
    foreach ($outer as $entry) {
        $itemArr = is_string($entry) ? json_decode($entry, true) : (is_array($entry) ? $entry : null);
        if (!is_array($itemArr)) {
            $slots[] = ['id' => -1, 'quantity' => 0, 'options' => [], 'create_time' => $now];
            continue;
        }
        $id = isset($itemArr[0]) ? (int)$itemArr[0] : -1;
        $qty = isset($itemArr[1]) ? (int)$itemArr[1] : 0;
        $optsRaw = $itemArr[2] ?? '[]';
        $ts = isset($itemArr[3]) ? (int)$itemArr[3] : $now;
        if ($ts <= 0) {
            $ts = $now;
        }

        $optsList = is_string($optsRaw) ? json_decode($optsRaw, true) : (is_array($optsRaw) ? $optsRaw : []);
        $options = [];
        if (is_array($optsList)) {
            foreach ($optsList as $oe) {
                $pair = is_string($oe) ? json_decode($oe, true) : (is_array($oe) ? $oe : null);
                if (is_array($pair) && isset($pair[0])) {
                    $oid = (int)$pair[0];
                    $param = isset($pair[1]) ? (int)$pair[1] : 0;
                    if ($oid >= 0) {
                        $options[] = ['id' => $oid, 'param' => $param];
                    }
                } elseif (is_array($oe) && isset($oe['id'])) {
                    $oid = (int)$oe['id'];
                    if ($oid >= 0) {
                        $options[] = ['id' => $oid, 'param' => (int)($oe['param'] ?? 0)];
                    }
                }
            }
        }
        $slots[] = [
            'id' => $id,
            'quantity' => $qty,
            'options' => $options,
            'create_time' => $ts,
        ];
    }
    return $slots;
}

/**
 * Mã hóa ngược chính xác định dạng lồng 3 tầng JSON của WebAdminCodec.encodeItems().
 */
function nro_encode_items(array $slots): string
{
    $now = (int)round(microtime(true) * 1000);
    $outer = [];
    foreach ($slots as $slot) {
        $id = isset($slot['id']) ? (int)$slot['id'] : -1;
        $qty = isset($slot['quantity']) ? (int)$slot['quantity'] : 0;
        $ts = isset($slot['create_time']) ? (int)$slot['create_time'] : $now;
        if ($ts <= 0) {
            $ts = $now;
        }

        $optEncoded = [];
        if ($id >= 0 && $qty > 0) {
            if (!empty($slot['options']) && is_array($slot['options'])) {
                foreach ($slot['options'] as $opt) {
                    if (!is_array($opt)) {
                        continue;
                    }
                    $oid = isset($opt['id']) ? (int)$opt['id'] : -1;
                    $param = isset($opt['param']) ? (int)$opt['param'] : 0;
                    if ($oid >= 0) {
                        $optEncoded[] = json_encode([$oid, $param]);
                    }
                }
            }
        } else {
            $id = -1;
            $qty = 0;
        }

        $itemRow = [
            $id,
            $qty,
            json_encode($optEncoded, JSON_UNESCAPED_SLASHES),
            $ts,
        ];
        $outer[] = json_encode($itemRow, JSON_UNESCAPED_SLASHES);
    }
    return json_encode($outer, JSON_UNESCAPED_SLASHES);
}

function nro_encode_inventory(int $gold, int $gem, int $ruby, ?string $existingRaw): string
{
    $arr = json_decode((string)$existingRaw, true);
    if (!is_array($arr)) {
        $arr = [0, 0, 0, 0, 0];
    }
    $arr[0] = max(0, $gold);
    $arr[1] = max(0, $gem);
    $arr[2] = max(0, $ruby);
    if (!isset($arr[3])) {
        $arr[3] = 0;
    }
    if (!isset($arr[4])) {
        $arr[4] = 0;
    }
    return json_encode(array_values($arr));
}
