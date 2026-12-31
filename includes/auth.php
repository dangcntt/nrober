<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

function verify_account_password(string $inputPassword, string $storedPassword): bool
{
    if ($storedPassword === '') {
        return false;
    }
    if (str_starts_with($storedPassword, '$2y$') || str_starts_with($storedPassword, '$argon2')) {
        return password_verify($inputPassword, $storedPassword);
    }
    return hash_equals($storedPassword, $inputPassword);
}

function current_account(?PDO $pdo): ?array
{
    if (empty($_SESSION['account_id']) || !$pdo) {
        return null;
    }
    $accountId = (int)$_SESSION['account_id'];
    if ($accountId <= 0) {
        return null;
    }

    try {
        $stmt = $pdo->prepare(
            'SELECT id, username, email, create_time, last_time_login, ban, is_admin, active, thoi_vang, vnd, tongnap, luotquay, vang, event_point, vip ' .
            'FROM account WHERE id = ? LIMIT 1'
        );
        $stmt->execute([$accountId]);
        $acc = $stmt->fetch();
        if (!$acc || (int)$acc['ban'] === 1) {
            logout_account();
            return null;
        }
        $_SESSION['is_admin'] = ((int)($acc['is_admin'] ?? 0) === 1) ? 1 : 0;

        $pStmt = $pdo->prepare(
            'SELECT p.id, p.name, p.head, p.gender, p.clan_id, p.data_inventory, p.data_point, p.data_location, ' .
            'p.point_sukien, p.point_maydam, p.total_damage_maydam, p.thachdauwhis, p.rank, c.NAME AS clan_name ' .
            'FROM player p ' .
            'LEFT JOIN clan c ON c.id = p.clan_id AND p.clan_id >= 0 ' .
            'WHERE p.account_id = ? LIMIT 1'
        );
        $pStmt->execute([$accountId]);
        $player = $pStmt->fetch();

        if ($player) {
            $dp = json_decode((string)$player['data_point'], true);
            $inv = json_decode((string)$player['data_inventory'], true);
            $loc = json_decode((string)($player['data_location'] ?? '[]'), true);
            $player['map_id'] = is_array($loc) && isset($loc[0]) ? (int)$loc[0] : 0;
            $player['loc_x'] = is_array($loc) && isset($loc[1]) ? (int)$loc[1] : 300;
            $player['loc_y'] = is_array($loc) && isset($loc[2]) ? (int)$loc[2] : 336;
            $player['power'] = is_array($dp) && isset($dp[1]) ? (int)$dp[1] : 0;
            $player['tiem_nang'] = is_array($dp) && isset($dp[2]) ? (int)$dp[2] : 0;
            $player['hp_goc'] = is_array($dp) && isset($dp[5]) ? (int)$dp[5] : 0;
            $player['ki_goc'] = is_array($dp) && isset($dp[6]) ? (int)$dp[6] : 0;
            $player['dame_goc'] = is_array($dp) && isset($dp[7]) ? (int)$dp[7] : 0;
            $player['gold'] = is_array($inv) && isset($inv[0]) ? (int)$inv[0] : 0;
            $player['gem'] = is_array($inv) && isset($inv[1]) ? (int)$inv[1] : 0;
            $player['ruby'] = is_array($inv) && isset($inv[2]) ? (int)$inv[2] : 0;
        }

        $acc['player'] = $player ?: null;
        return $acc;
    } catch (Throwable $e) {
        error_log('[NROWEB AUTH ERROR] ' . $e->getMessage());
        return null;
    }
}

function auth_rate_limit_check_capped(string $key, int $maxAttempts, int $window = 300): array
{
    $file = rate_limit_dir() . DIRECTORY_SEPARATOR . hash('sha256', 'authcap|' . $key) . '.json';
    if (is_link($file) || !is_file($file)) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    $now = time();
    $fp = @fopen($file, 'rb');
    if (!$fp) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    $raw = '';
    if (@flock($fp, LOCK_SH)) {
        $raw = (string)stream_get_contents($fp);
        @flock($fp, LOCK_UN);
    }
    @fclose($fp);
    $data = $raw !== '' ? json_decode($raw, true) : null;
    if (!is_array($data)) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    $attempts = array_values(array_filter(
        $data['attempts'] ?? [],
        static fn($ts) => is_int($ts) && ($now - $ts) < $window
    ));
    if (count($attempts) >= $maxAttempts) {
        $oldest = (int)min($attempts);
        return ['blocked' => true, 'retry_after' => max(1, $window - ($now - $oldest))];
    }
    return ['blocked' => false, 'retry_after' => 0];
}

function auth_rate_limit_hit_capped(string $key, int $window = 300): void
{
    $file = rate_limit_dir() . DIRECTORY_SEPARATOR . hash('sha256', 'authcap|' . $key) . '.json';
    if (is_link($file)) {
        return;
    }
    $now = time();
    $fp = @fopen($file, 'c+');
    if (!$fp) {
        return;
    }
    if (@flock($fp, LOCK_EX)) {
        $raw = stream_get_contents($fp);
        $data = ($raw !== false && $raw !== '') ? json_decode($raw, true) : null;
        $attempts = [];
        if (is_array($data) && is_array($data['attempts'] ?? null)) {
            $attempts = array_values(array_filter(
                $data['attempts'],
                static fn($ts) => is_int($ts) && ($now - $ts) < $window
            ));
        }
        $attempts[] = $now;
        @ftruncate($fp, 0);
        @rewind($fp);
        @fwrite($fp, (string)json_encode(['attempts' => $attempts]));
        @fflush($fp);
        @flock($fp, LOCK_UN);
    }
    @fclose($fp);
}

function login_account(PDO $pdo, string $username, string $password): array
{
    $username = trim($username);
    if (!preg_match('/^[a-zA-Z0-9_]{1,20}$/', $username)) {
        return ['ok' => false, 'error' => 'Tên tài khoản không hợp lệ (chỉ gồm chữ, số, dấu _ tối đa 20 ký tự).'];
    }
    if ($password === '' || strlen($password) > 64 || str_contains($password, "\0")) {
        return ['ok' => false, 'error' => 'Mật khẩu không hợp lệ.'];
    }

    $userKey = strtolower($username);
    $clientIp = get_client_ip();
    $window = defined('RATE_LIMIT_WINDOW') ? (int)RATE_LIMIT_WINDOW : 300;
    $rl = rate_limit_check('login', $userKey);
    $rlIp = auth_rate_limit_check_capped('login_ip|' . $clientIp, 20, $window);
    if ($rl['blocked'] || $rlIp['blocked']) {
        $retryAfter = max((int)($rl['retry_after'] ?? 0), (int)($rlIp['retry_after'] ?? 0), 1);
        return ['ok' => false, 'error' => 'Thao tác quá nhiều lần. Vui lòng thử lại sau ' . $retryAfter . ' giây.'];
    }

    $stmt = $pdo->prepare('SELECT id, username, password, ban, active, is_admin FROM account WHERE username = ? LIMIT 1');
    $stmt->execute([$username]);
    $acc = $stmt->fetch();

    if (!$acc || !verify_account_password($password, (string)$acc['password'])) {
        rate_limit_hit('login', $userKey);
        auth_rate_limit_hit_capped('login_ip|' . $clientIp, $window);
        return ['ok' => false, 'error' => 'Thông tin tài khoản hoặc mật khẩu không chính xác.'];
    }

    if ((int)$acc['ban'] === 1) {
        return ['ok' => false, 'error' => 'Tài khoản này đang bị khóa. Liên hệ Admin để biết thêm thông tin.'];
    }

    rate_limit_clear('login', $userKey);
    session_regenerate_id(true);
    $_SESSION['account_id'] = (int)$acc['id'];
    $_SESSION['username'] = (string)$acc['username'];
    $_SESSION['is_admin'] = ((int)($acc['is_admin'] ?? 0) === 1) ? 1 : 0;

    $upd = $pdo->prepare('UPDATE account SET last_time_login = NOW(), ip_address = ?, update_time = NOW() WHERE id = ?');
    $upd->execute([$clientIp, (int)$acc['id']]);

    return ['ok' => true, 'account_id' => (int)$acc['id'], 'username' => (string)$acc['username']];
}

function register_account(PDO $pdo, string $username, string $password, string $repassword, string $email = '', string $referrerUsername = ''): array
{
    $username = trim($username);
    $email = trim($email);

    if (!preg_match('/^[a-zA-Z0-9_]{3,20}$/', $username)) {
        return ['ok' => false, 'error' => 'Tên tài khoản phải từ 3 đến 20 ký tự (chữ cái không dấu, số hoặc dấu _).'];
    }
    if (strlen($password) < 6 || strlen($password) > 32 || str_contains($password, "\0")) {
        return ['ok' => false, 'error' => 'Mật khẩu phải từ 6 đến 32 ký tự.'];
    }
    if (!hash_equals($password, $repassword)) {
        return ['ok' => false, 'error' => 'Mật khẩu nhập lại không khớp.'];
    }
    if ($email !== '' && (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 120)) {
        return ['ok' => false, 'error' => 'Email không đúng định dạng.'];
    }

    $rl = rate_limit_check('register');
    if ($rl['blocked']) {
        return ['ok' => false, 'error' => 'Bạn đã đăng ký quá nhanh. Vui lòng thử lại sau ' . $rl['retry_after'] . ' giây.'];
    }

    $check = $pdo->prepare('SELECT id FROM account WHERE username = ? LIMIT 1');
    $check->execute([$username]);
    if ($check->fetch()) {
        rate_limit_hit('register');
        return ['ok' => false, 'error' => 'Tên tài khoản đã tồn tại. Vui lòng chọn tên khác.'];
    }

    $storedPass = GAME_COMPAT_PLAINTEXT_PASSWORD
        ? $password
        : password_hash($password, PASSWORD_BCRYPT);

    $stmt = $pdo->prepare(
        'INSERT INTO account (' .
        'username, password, email, create_time, update_time, ban, is_admin, ip_address, active, ' .
        'thoi_vang, server_login, bd_player, is_gift_box, gift_time, vnd, tongnap, ' .
        'token, xsrf_token, newpass, luotquay, vang, event_point, vip, tichdiem, ' .
        'point_post, last_post, xacnhan_gioitheu, baiviet, xacminh, admin' .
        ') VALUES (' .
        '?, ?, ?, NOW(), NOW(), 0, 0, ?, 1, ' .
        '0, -1, 1, 0, \'0\', 0, 0, ' .
        '\'\', \'\', \'\', 0, 0, 0, 0, 0, ' .
        '0, 0, 0, 0, 0, 0' .
        ')'
    );
    try {
        $stmt->execute([$username, $storedPass, $email, get_client_ip()]);
    } catch (PDOException $e) {
        if ((string)$e->getCode() === '23000' || (string)($e->errorInfo[0] ?? '') === '23000') {
            rate_limit_hit('register');
            return ['ok' => false, 'error' => 'Tên đăng nhập đã tồn tại, vui lòng chọn tên khác.'];
        }
        throw $e;
    }
    $newId = (int)$pdo->lastInsertId();
    $refName = trim($referrerUsername);
    if ($newId > 0 && $refName !== '' && preg_match('/^[a-zA-Z0-9_]{3,20}$/D', $refName) === 1 && strcasecmp($refName, $username) !== 0) {
        try {
            $stRef = $pdo->prepare('SELECT id, ip_address FROM account WHERE username = ? AND ban = 0 LIMIT 1');
            $stRef->execute([$refName]);
            $refAcc = $stRef->fetch();
            if ($refAcc && (int)$refAcc['id'] > 0 && (int)$refAcc['id'] !== $newId) {
                $refereeIp = get_client_ip();
                $referrerIp = trim((string)($refAcc['ip_address'] ?? ''));
                $refereeIpHash = hash('sha256', $refereeIp);
                $referrerIpHash = hash('sha256', $referrerIp !== '' ? $referrerIp : ('unknown:' . (int)$refAcc['id']));
                $refStatus = ($referrerIp !== '' && hash_equals($referrerIpHash, $refereeIpHash)) ? 'REJECTED_ABUSE' : 'PENDING';
                $stRefIns = $pdo->prepare(
                    'INSERT IGNORE INTO `referral_log` ' .
                    '(`referrer_account_id`, `referee_account_id`, `referrer_ip_hash`, `referee_ip_hash`, `status`) ' .
                    'VALUES (?, ?, ?, ?, ?)'
                );
                $stRefIns->execute([(int)$refAcc['id'], $newId, $referrerIpHash, $refereeIpHash, $refStatus]);
            }
        } catch (Throwable $refEx) {
            error_log('[NROWEB REFERRAL LOG SKIP] ' . $refEx->getMessage());
        }
    }

    rate_limit_hit('register');
    session_regenerate_id(true);
    $_SESSION['account_id'] = $newId;
    $_SESSION['username'] = $username;
    $_SESSION['is_admin'] = 0;

    return ['ok' => true, 'account_id' => $newId, 'username' => $username];
}

function change_account_password(PDO $pdo, int $accountId, string $oldPass, string $newPass, string $rePass): array
{
    $rlKey = 'acc_' . $accountId;
    $rl = rate_limit_check('change_password', $rlKey);
    $now = time();
    $maxAttempts = defined('RATE_LIMIT_MAX_ATTEMPTS') ? (int)RATE_LIMIT_MAX_ATTEMPTS : 5;
    $window = defined('RATE_LIMIT_WINDOW') ? (int)RATE_LIMIT_WINDOW : 300;
    $sessFails = array_values(array_filter(
        is_array($_SESSION['_pwd_change_fails'] ?? null) ? $_SESSION['_pwd_change_fails'] : [],
        static fn($ts) => is_int($ts) && ($now - $ts) < $window
    ));
    $_SESSION['_pwd_change_fails'] = $sessFails;
    if (!empty($rl['blocked']) || count($sessFails) >= $maxAttempts) {
        $retryAfter = !empty($rl['blocked'])
            ? (int)$rl['retry_after']
            : max(1, $window - ($now - (int)min($sessFails)));
        return ['ok' => false, 'error' => 'Bạn thử đổi mật khẩu sai quá nhiều lần. Vui lòng thử lại sau ' . $retryAfter . ' giây.'];
    }

    if (strlen($newPass) < 6 || strlen($newPass) > 32 || str_contains($newPass, "\0")) {
        return ['ok' => false, 'error' => 'Mật khẩu mới phải từ 6 đến 32 ký tự.'];
    }
    if (!hash_equals($newPass, $rePass)) {
        return ['ok' => false, 'error' => 'Mật khẩu mới nhập lại không khớp.'];
    }

    $stmt = $pdo->prepare('SELECT id, password, ban FROM account WHERE id = ? LIMIT 1');
    $stmt->execute([$accountId]);
    $acc = $stmt->fetch();
    if (!$acc) {
        rate_limit_hit('change_password', $rlKey);
        $_SESSION['_pwd_change_fails'][] = $now;
        return ['ok' => false, 'error' => 'Mật khẩu hiện tại không chính xác.'];
    }
    if ((int)($acc['ban'] ?? 0) !== 0) {
        return ['ok' => false, 'error' => 'Tài khoản này đang bị khóa. Không thể đổi mật khẩu.'];
    }
    if (!verify_account_password($oldPass, (string)$acc['password'])) {
        rate_limit_hit('change_password', $rlKey);
        $_SESSION['_pwd_change_fails'][] = $now;
        return ['ok' => false, 'error' => 'Mật khẩu hiện tại không chính xác.'];
    }

    $storedPass = GAME_COMPAT_PLAINTEXT_PASSWORD
        ? $newPass
        : password_hash($newPass, PASSWORD_BCRYPT);

    $upd = $pdo->prepare('UPDATE account SET password = ?, update_time = NOW() WHERE id = ? AND ban = 0');
    $upd->execute([$storedPass, $accountId]);
    if ($upd->rowCount() === 0) {
        $chkBan = $pdo->prepare('SELECT ban FROM account WHERE id = ? LIMIT 1');
        $chkBan->execute([$accountId]);
        $banVal = $chkBan->fetchColumn();
        if ($banVal === false || (int)$banVal !== 0) {
            return ['ok' => false, 'error' => 'Tài khoản này đang bị khóa hoặc không tồn tại.'];
        }
    }

    rate_limit_clear('change_password', $rlKey);
    unset($_SESSION['_pwd_change_fails']);
    session_regenerate_id(true);
    return ['ok' => true];
}

function logout_account(): void
{
    $_SESSION = [];
    if (ini_get('session.use_cookies')) {
        $params = session_get_cookie_params();
        setcookie(
            session_name(),
            '',
            time() - 42000,
            $params['path'],
            $params['domain'],
            $params['secure'],
            $params['httponly']
        );
    }
    session_destroy();
}
