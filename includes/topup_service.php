<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

function topup_transfer_syntax(int $accountId): string
{
    $prefix = strtoupper(preg_replace('/[^A-Z0-9]/i', '', (string)TOPUP_SYNTAX_PREFIX));
    if ($prefix === '') {
        $prefix = 'NROBEAR';
    }
    return $prefix . max(0, $accountId);
}

function topup_vietqr_url(int $amount, string $syntax): string
{
    $bank = rawurlencode(trim((string)TOPUP_BANK_ID));
    $acc = rawurlencode(trim((string)TOPUP_BANK_ACCOUNT));
    $owner = urlencode(trim((string)TOPUP_BANK_OWNER));
    $info = urlencode($syntax);
    $amt = max(0, $amount);
    return "https://img.vietqr.io/image/{$bank}-{$acc}-compact2.png?amount={$amt}&addInfo={$info}&accountName={$owner}";
}

function topup_momo_qr_url(int $amount, string $syntax): string
{
    $phone = preg_replace('/\D+/', '', (string)TOPUP_MOMO_PHONE);
    $owner = trim((string)TOPUP_MOMO_OWNER);
    $amt = max(0, $amount);
    $payload = "2|99|{$phone}|{$owner}||0|0|{$amt}|{$syntax}|transfer_myqr";
    return 'https://api.qrserver.com/v1/create-qr-code/?size=280x280&data=' . rawurlencode($payload);
}

function topup_parse_account(PDO $pdo, string $description): ?array
{
    $desc = trim($description);
    if ($desc === '') {
        return null;
    }
    $prefix = preg_quote(strtoupper(trim((string)TOPUP_SYNTAX_PREFIX)), '/');
    if ($prefix === '') {
        $prefix = 'NROBEAR';
    }

    // Ưu tiên 1: NROBEAR3728 hoặc NROBEAR 3728 (theo account.id)
    if (preg_match('/\b' . $prefix . '\s*(\d{1,10})\b/i', $desc, $m)) {
        $stmt = $pdo->prepare('SELECT id, username, vnd, tongnap FROM account WHERE id = ? LIMIT 1');
        $stmt->execute([(int)$m[1]]);
        $row = $stmt->fetch(PDO::FETCH_ASSOC);
        if ($row) {
            return $row;
        }
    }

    // Ưu tiên 2: "NROBEAR username" hoặc "NAP username"
    if (preg_match('/\b(?:' . $prefix . '|NAP)\s+([a-zA-Z0-9_]{1,50})\b/i', $desc, $m)) {
        $token = trim($m[1]);
        if (ctype_digit($token)) {
            $stmt = $pdo->prepare('SELECT id, username, vnd, tongnap FROM account WHERE id = ? LIMIT 1');
            $stmt->execute([(int)$token]);
            $row = $stmt->fetch(PDO::FETCH_ASSOC);
            if ($row) {
                return $row;
            }
        }
        $stmt = $pdo->prepare('SELECT id, username, vnd, tongnap FROM account WHERE LOWER(username) = LOWER(?) LIMIT 1');
        $stmt->execute([$token]);
        $row = $stmt->fetch(PDO::FETCH_ASSOC);
        if ($row) {
            return $row;
        }
    }

    return null;
}

function topup_parse_momo_text(string $rawText): ?array
{
    $text = trim(preg_replace('/\s+/u', ' ', $rawText));
    if ($text === '') {
        return null;
    }
    $lower = mb_strtolower($text, 'UTF-8');

    // Chặn thông báo chuyển tiền ĐI (trừ khi có cụm "nhận được")
    $isIncoming = (str_contains($lower, 'nhận được') || str_contains($lower, 'nhan duoc') || str_contains($lower, 'được cộng') || preg_match('/\+\s*[\d.,]+\s*(?:đ|vnd|vnđ)/ui', $text));
    if (!$isIncoming && (str_contains($lower, 'bạn đã chuyển') || str_contains($lower, 'thanh toán thành công') || str_contains($lower, 'chuyển tiền thành công'))) {
        return null;
    }

    $amount = 0;
    if (preg_match('/(?:nhận\s*được|nhan\s*duoc|số\s*tiền|so\s*tien|\+)\s*[:\-]?\s*([\d.,]+)\s*(?:đ|d|vnđ|vnd)?/ui', $text, $m)) {
        $amount = (int)preg_replace('/\D+/', '', $m[1]);
    } elseif (preg_match('/([\d]{1,3}(?:[.,]\d{3})+|\d{4,})\s*(?:đ|vnđ|vnd)/ui', $text, $m)) {
        $amount = (int)preg_replace('/\D+/', '', $m[1]);
    }
    if ($amount <= 0) {
        return null;
    }

    $sender = '';
    if (preg_match('/từ\s+([^\.:\n]+?)(?:\s*(?:lời\s*nhắn|nội\s*dung|mã\s*giao\s*dịch|\.|$))/ui', $text, $ms)) {
        $sender = trim($ms[1]);
    }

    $note = $text;
    if (preg_match('/(?:lời\s*nhắn|loi\s*nhan|nội\s*dung|noi\s*dung)\s*[:\-]\s*(.+)$/ui', $text, $mn)) {
        $note = trim($mn[1]);
    }

    return [
        'amount' => $amount,
        'description' => $note,
        'sender' => $sender,
    ];
}

function topup_notify_java_live(int $accountId, int $addVnd, int $addTongnap, string $msg): bool
{
    $url = rtrim((string)JAVA_BRIDGE_URL, '/') . '/api?action=account_notify_topup';
    $payload = json_encode([
        'id' => $accountId,
        'add_vnd' => $addVnd,
        'add_tongnap' => $addTongnap,
        'message' => $msg,
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

    $headers = [
        'Content-Type: application/json',
        'X-Bridge-Secret: ' . JAVA_BRIDGE_SECRET,
    ];

    if (function_exists('curl_init')) {
        $ch = curl_init($url);
        curl_setopt_array($ch, [
            CURLOPT_POST => true,
            CURLOPT_POSTFIELDS => $payload,
            CURLOPT_HTTPHEADER => $headers,
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_CONNECTTIMEOUT_MS => 800,
            CURLOPT_TIMEOUT_MS => 1500,
        ]);
        $raw = curl_exec($ch);
        $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
        curl_close($ch);
        if ($raw !== false && $code >= 200 && $code < 300) {
            $json = json_decode((string)$raw, true);
            return is_array($json) && !empty($json['ok']);
        }
        return false;
    }

    $ctx = stream_context_create([
        'http' => [
            'method' => 'POST',
            'header' => implode("\r\n", $headers) . "\r\n",
            'content' => $payload,
            'timeout' => 1.5,
            'ignore_errors' => true,
        ],
    ]);
    $raw = @file_get_contents($url, false, $ctx);
    if ($raw === false) {
        return false;
    }
    $json = json_decode($raw, true);
    return is_array($json) && !empty($json['ok']);
}

function topup_log_webhook(array $entry): void
{
    $dir = dirname(__DIR__) . '/admin/logs';
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }
    $entry['time'] = date('Y-m-d H:i:s');
    $line = json_encode($entry, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    if ($line !== false) {
        @file_put_contents($dir . '/topup_webhook.jsonl', $line . "\n", FILE_APPEND | LOCK_EX);
    }
}

function topup_process_incoming(PDO $pdo, array $tx): array
{
    $txId = trim((string)($tx['transaction_id'] ?? ''));
    if ($txId === '' || strlen($txId) > 200) {
        return ['ok' => false, 'status' => 'invalid_tx', 'message' => 'transaction_id không hợp lệ.'];
    }
    $amount = (int)($tx['amount'] ?? 0);
    if ($amount <= 0) {
        return ['ok' => false, 'status' => 'invalid_amount', 'message' => 'Số tiền phải lớn hơn 0.'];
    }
    $description = trim((string)($tx['description'] ?? ''));
    $senderBank = trim((string)($tx['sender_bank_name'] ?? 'Bank'));
    if (strlen($senderBank) > 250) {
        $senderBank = substr($senderBank, 0, 250);
    }

    $minAmount = max(1000, (int)TOPUP_MIN_AMOUNT);
    $multiplier = max(0.1, (float)TOPUP_PROMO_MULTIPLIER);

    $pdo->beginTransaction();
    try {
        $chk = $pdo->prepare('SELECT id, is_credited, status, username, amount FROM bank_transfers WHERE transaction_id = ? LIMIT 1 FOR UPDATE');
        $chk->execute([$txId]);
        $existing = $chk->fetch(PDO::FETCH_ASSOC);
        if ($existing) {
            $pdo->rollBack();
            return [
                'ok' => true,
                'duplicate' => true,
                'credited' => false,
                'status' => 'duplicate',
                'transaction_id' => $txId,
                'message' => 'Giao dịch đã tồn tại (bỏ qua chống cộng trùng).',
            ];
        }

        if ($amount < $minAmount) {
            $ins = $pdo->prepare(
                'INSERT INTO bank_transfers (transaction_id, username, amount, description, status, sender_bank_name, created_at, is_credited) ' .
                'VALUES (?, ?, ?, ?, ?, ?, NOW(), 0)'
            );
            $ins->execute([$txId, '', $amount, $description, 'below_min', $senderBank]);
            $pdo->commit();
            return [
                'ok' => true,
                'duplicate' => false,
                'credited' => false,
                'status' => 'below_min',
                'transaction_id' => $txId,
                'amount' => $amount,
                'message' => 'Số tiền nhỏ hơn mức tối thiểu (' . number_format($minAmount, 0, ',', '.') . 'đ) — đã lưu chờ Admin xem.',
            ];
        }

        $acc = topup_parse_account($pdo, $description);
        if (!$acc) {
            $ins = $pdo->prepare(
                'INSERT INTO bank_transfers (transaction_id, username, amount, description, status, sender_bank_name, created_at, is_credited) ' .
                'VALUES (?, ?, ?, ?, ?, ?, NOW(), 0)'
            );
            $ins->execute([$txId, '', $amount, $description, 'pending_manual', $senderBank]);
            $pdo->commit();
            return [
                'ok' => true,
                'duplicate' => false,
                'credited' => false,
                'status' => 'pending_manual',
                'transaction_id' => $txId,
                'amount' => $amount,
                'message' => 'Không khớp cú pháp nạp — đã lưu chờ Admin duyệt tay.',
            ];
        }

        $vndAdd = (int)round($amount * $multiplier);
        $ins = $pdo->prepare(
            'INSERT INTO bank_transfers (transaction_id, username, amount, description, status, sender_bank_name, created_at, is_credited) ' .
            'VALUES (?, ?, ?, ?, ?, ?, NOW(), 1)'
        );
        $ins->execute([$txId, (string)$acc['username'], $amount, $description, 'credited', $senderBank]);

        $upd = $pdo->prepare('UPDATE account SET vnd = vnd + ?, tongnap = tongnap + ?, update_time = NOW() WHERE id = ?');
        $upd->execute([$vndAdd, $amount, (int)$acc['id']]);

        $pdo->commit();
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        if ((string)$e->getCode() === '23000') {
            return [
                'ok' => true,
                'duplicate' => true,
                'credited' => false,
                'status' => 'duplicate',
                'transaction_id' => $txId,
                'message' => 'Giao dịch trùng lặp (unique key) — đã bỏ qua an toàn.',
            ];
        }
        return ['ok' => false, 'status' => 'db_error', 'message' => 'Lỗi xử lý giao dịch: ' . $e->getMessage()];
    }

    $notifyMsg = 'Nạp tiền thành công! Bạn vừa nhận được +' . number_format($vndAdd, 0, ',', '.') . ' VNĐ từ ' . $senderBank . '.';
    $liveOk = topup_notify_java_live((int)$acc['id'], $vndAdd, $amount, $notifyMsg);

    return [
        'ok' => true,
        'duplicate' => false,
        'credited' => true,
        'status' => 'credited',
        'transaction_id' => $txId,
        'account_id' => (int)$acc['id'],
        'username' => (string)$acc['username'],
        'amount' => $amount,
        'vnd_added' => $vndAdd,
        'live_synced' => $liveOk,
        'message' => 'Đã cộng +' . number_format($vndAdd, 0, ',', '.') . ' VNĐ cho tài khoản ' . $acc['username'] . ($liveOk ? ' (đồng bộ Live RAM).' : '.'),
    ];
}

function topup_manual_credit(PDO $pdo, int $transferId, int $accountId, string $actor): array
{
    if ($transferId <= 0 || $accountId <= 0) {
        return ['ok' => false, 'message' => 'Thông tin giao dịch hoặc tài khoản không hợp lệ.'];
    }
    $multiplier = max(0.1, (float)TOPUP_PROMO_MULTIPLIER);

    $pdo->beginTransaction();
    try {
        $tStmt = $pdo->prepare('SELECT id, transaction_id, amount, is_credited, status, sender_bank_name FROM bank_transfers WHERE id = ? LIMIT 1 FOR UPDATE');
        $tStmt->execute([$transferId]);
        $tx = $tStmt->fetch(PDO::FETCH_ASSOC);
        if (!$tx) {
            $pdo->rollBack();
            return ['ok' => false, 'message' => 'Không tìm thấy giao dịch #' . $transferId . '.'];
        }
        if ((int)$tx['is_credited'] === 1) {
            $pdo->rollBack();
            return ['ok' => false, 'message' => 'Giao dịch này đã được cộng tiền trước đó.'];
        }

        $aStmt = $pdo->prepare('SELECT id, username FROM account WHERE id = ? LIMIT 1 FOR UPDATE');
        $aStmt->execute([$accountId]);
        $acc = $aStmt->fetch(PDO::FETCH_ASSOC);
        if (!$acc) {
            $pdo->rollBack();
            return ['ok' => false, 'message' => 'Không tìm thấy tài khoản #' . $accountId . '.'];
        }

        $amount = (int)round((float)$tx['amount']);
        $vndAdd = (int)round($amount * $multiplier);

        $updAcc = $pdo->prepare('UPDATE account SET vnd = vnd + ?, tongnap = tongnap + ?, update_time = NOW() WHERE id = ?');
        $updAcc->execute([$vndAdd, $amount, (int)$acc['id']]);

        $updTx = $pdo->prepare('UPDATE bank_transfers SET username = ?, status = ?, is_credited = 1 WHERE id = ?');
        $updTx->execute([(string)$acc['username'], 'manual_credited', $transferId]);

        $pdo->commit();
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        return ['ok' => false, 'message' => 'Lỗi duyệt cộng tay: ' . $e->getMessage()];
    }

    $notifyMsg = 'Admin đã duyệt giao dịch nạp tiền! Bạn vừa nhận +' . number_format($vndAdd, 0, ',', '.') . ' VNĐ.';
    $liveOk = topup_notify_java_live((int)$acc['id'], $vndAdd, $amount, $notifyMsg);

    topup_log_webhook([
        'source' => 'manual_approve',
        'actor' => $actor,
        'transfer_id' => $transferId,
        'account_id' => (int)$acc['id'],
        'username' => (string)$acc['username'],
        'amount' => $amount,
        'vnd_added' => $vndAdd,
    ]);

    return [
        'ok' => true,
        'account_id' => (int)$acc['id'],
        'username' => (string)$acc['username'],
        'amount' => $amount,
        'vnd_added' => $vndAdd,
        'live_synced' => $liveOk,
        'message' => 'Đã duyệt cộng +' . number_format($vndAdd, 0, ',', '.') . ' VNĐ cho ' . $acc['username'] . ' (giao dịch #' . $transferId . ').',
    ];
}
