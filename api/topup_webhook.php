<?php
define('APP_INIT', true);
define('NO_CACHE_PAGE', true);

require_once dirname(__DIR__) . '/config/config.php';
require_once dirname(__DIR__) . '/config/db.php';
require_once dirname(__DIR__) . '/includes/topup_service.php';

header('Content-Type: application/json; charset=UTF-8');

if (strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET') !== 'POST') {
    http_response_code(405);
    echo json_encode(['success' => false, 'message' => 'Chỉ chấp nhận POST.'], JSON_UNESCAPED_UNICODE);
    exit;
}

$rawBody = (string)file_get_contents('php://input');
$data = json_decode($rawBody, true);
if (!is_array($data)) {
    $data = $_POST;
}

// Lấy secret từ Header (SePay / Casso / MacroDroid) hoặc JSON body
$provided = '';
$authHeader = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
if (preg_match('/^(?:Apikey|Bearer)\s+(.+)$/i', trim($authHeader), $m)) {
    $provided = trim($m[1]);
} elseif (!empty($_SERVER['HTTP_X_WEBHOOK_SECRET'])) {
    $provided = trim((string)$_SERVER['HTTP_X_WEBHOOK_SECRET']);
} elseif (!empty($_SERVER['HTTP_SECURE_TOKEN'])) {
    $provided = trim((string)$_SERVER['HTTP_SECURE_TOKEN']);
} elseif (!empty($data['secret'])) {
    $provided = trim((string)$data['secret']);
}

$expected = (string)TOPUP_WEBHOOK_SECRET;
if ($expected === '' || $provided === '' || !hash_equals($expected, $provided)) {
    topup_log_webhook([
        'source' => 'webhook_rejected',
        'ip' => $_SERVER['REMOTE_ADDR'] ?? '',
        'reason' => 'invalid_secret',
    ]);
    http_response_code(401);
    echo json_encode(['success' => false, 'message' => 'Unauthorized webhook secret.'], JSON_UNESCAPED_UNICODE);
    exit;
}

$pdo = get_db();
if (!$pdo) {
    http_response_code(500);
    echo json_encode(['success' => false, 'message' => 'Database connection failed.'], JSON_UNESCAPED_UNICODE);
    exit;
}

$results = [];

// 1. SePay webhook format
if (isset($data['transferAmount'])) {
    $type = strtolower(trim((string)($data['transferType'] ?? 'in')));
    if ($type !== 'in') {
        echo json_encode(['success' => true, 'message' => 'Ignored outgoing transfer.'], JSON_UNESCAPED_UNICODE);
        exit;
    }
    $ref = trim((string)($data['referenceCode'] ?? $data['id'] ?? ''));
    if ($ref === '') {
        $ref = substr(hash('sha256', $rawBody), 0, 20);
    }
    $gateway = trim((string)($data['gateway'] ?? 'Bank'));
    $res = topup_process_incoming($pdo, [
        'transaction_id' => 'SEPAY_' . $ref,
        'amount' => (int)$data['transferAmount'],
        'description' => (string)($data['content'] ?? $data['description'] ?? ''),
        'sender_bank_name' => 'SePay / ' . $gateway,
    ]);
    $results[] = $res;
    topup_log_webhook(['source' => 'sepay', 'ip' => $_SERVER['REMOTE_ADDR'] ?? '', 'result' => $res]);
}
// 2. Casso webhook format
elseif (isset($data['data']) && is_array($data['data'])) {
    foreach ($data['data'] as $row) {
        if (!is_array($row)) {
            continue;
        }
        $amt = (int)($row['amount'] ?? 0);
        if ($amt <= 0) {
            continue;
        }
        $tid = trim((string)($row['tid'] ?? $row['id'] ?? ''));
        if ($tid === '') {
            $tid = substr(hash('sha256', json_encode($row)), 0, 20);
        }
        $res = topup_process_incoming($pdo, [
            'transaction_id' => 'CASSO_' . $tid,
            'amount' => $amt,
            'description' => (string)($row['description'] ?? ''),
            'sender_bank_name' => 'Casso / ' . (string)($row['bank_sub_acc_id'] ?? 'Bank'),
        ]);
        $results[] = $res;
        topup_log_webhook(['source' => 'casso', 'ip' => $_SERVER['REMOTE_ADDR'] ?? '', 'result' => $res]);
    }
}
// 3. MoMo MacroDroid / Gmail Google Apps Script format
else {
    $channel = strtolower(trim((string)($data['channel'] ?? 'momo_macrodroid')));
    $rawText = trim((string)($data['raw_text'] ?? $data['text'] ?? ''));
    $amount = (int)($data['amount'] ?? 0);
    $description = trim((string)($data['description'] ?? $data['content'] ?? ''));
    $sender = trim((string)($data['sender'] ?? ''));

    if ($rawText !== '' && ($amount <= 0 || $description === '')) {
        $parsed = topup_parse_momo_text($rawText);
        if (!$parsed) {
            echo json_encode(['success' => true, 'message' => 'Ignored non-incoming MoMo notification.'], JSON_UNESCAPED_UNICODE);
            exit;
        }
        if ($amount <= 0) {
            $amount = (int)$parsed['amount'];
        }
        if ($description === '') {
            $description = (string)$parsed['description'];
        }
        if ($sender === '' && !empty($parsed['sender'])) {
            $sender = (string)$parsed['sender'];
        }
    }

    if ($amount <= 0) {
        http_response_code(400);
        echo json_encode(['success' => false, 'message' => 'Không trích xuất được số tiền hợp lệ.'], JSON_UNESCAPED_UNICODE);
        exit;
    }

    $txId = trim((string)($data['transaction_id'] ?? ''));
    if ($txId === '') {
        $txId = 'MOMO_' . substr(hash('sha256', date('YmdHi') . '|' . $amount . '|' . $description), 0, 20);
    }
    $label = ($channel === 'momo_gmail') ? 'MoMo (Gmail)' : 'MoMo (MacroDroid)';
    if ($sender !== '') {
        $label .= ' · ' . $sender;
    }

    $res = topup_process_incoming($pdo, [
        'transaction_id' => $txId,
        'amount' => $amount,
        'description' => $description,
        'sender_bank_name' => $label,
    ]);
    $results[] = $res;
    topup_log_webhook(['source' => $channel, 'ip' => $_SERVER['REMOTE_ADDR'] ?? '', 'result' => $res]);
}

echo json_encode(['success' => true, 'results' => $results], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
