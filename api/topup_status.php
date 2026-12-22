<?php
define('NO_CACHE_PAGE', true);
require_once dirname(__DIR__) . '/includes/bootstrap.php';

header('Content-Type: application/json; charset=UTF-8');

if (!$currentUser) {
    http_response_code(401);
    echo json_encode(['ok' => false, 'message' => 'Bạn chưa đăng nhập.'], JSON_UNESCAPED_UNICODE);
    exit;
}

if (!$pdo) {
    http_response_code(500);
    echo json_encode(['ok' => false, 'message' => 'Lỗi kết nối cơ sở dữ liệu.'], JSON_UNESCAPED_UNICODE);
    exit;
}

$stmt = $pdo->prepare(
    'SELECT id, transaction_id, amount, description, status, sender_bank_name, created_at, is_credited ' .
    'FROM bank_transfers WHERE username = ? ORDER BY id DESC LIMIT 10'
);
$stmt->execute([(string)$currentUser['username']]);
$history = $stmt->fetchAll(PDO::FETCH_ASSOC);

echo json_encode([
    'ok' => true,
    'vnd' => (int)$currentUser['vnd'],
    'tongnap' => (int)$currentUser['tongnap'],
    'thoi_vang' => (int)$currentUser['thoi_vang'],
    'history' => $history,
], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
