<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Điểm Danh, Nhiệm Vụ & Vòng Quay - ' . SITE_TITLE;
$activeNav = 'retention';
$showHomeBanner = false;

$s6LoadFlags = static function (?PDO $db): array {
    if (!$db instanceof PDO) {
        return [];
    }
    try {
        $st = $db->query('SELECT `events_json` FROM `web_event_state` WHERE `id` = 1 LIMIT 1');
        $raw = $st ? $st->fetchColumn() : false;
        if (is_string($raw) && $raw !== '') {
            $decoded = json_decode($raw, true);
            if (is_array($decoded)) {
                return $decoded;
            }
        }
    } catch (Throwable $e) {
        return [];
    }
    return [];
};
$s6FlagOn = static function (array $flags, string $key): bool {
    if (!array_key_exists($key, $flags)) {
        return false;
    }
    $v = $flags[$key];
    if (is_bool($v)) {
        return $v;
    }
    if (is_int($v) || is_float($v)) {
        return ((int)$v) !== 0;
    }
    return in_array(strtolower(trim((string)$v)), ['1', 'true', 'yes', 'on'], true);
};

$flags = $s6LoadFlags($pdo);
$isAdminViewer = is_array($currentUser ?? null) && ((int)($currentUser['is_admin'] ?? 0) === 1);
$adminOnlyLock = array_key_exists('FEATURE_NEW_FEATURES_ADMIN_ONLY', $flags)
    ? $s6FlagOn($flags, 'FEATURE_NEW_FEATURES_ADMIN_ONLY')
    : true;
$canAccessNew = (!$adminOnlyLock || $isAdminViewer);
$hubOn = $canAccessNew && $s6FlagOn($flags, 'FEATURE_RETENTION_HUB');
$checkinOn = $canAccessNew && ($hubOn || $s6FlagOn($flags, 'FEATURE_DAILY_CHECKIN'));
$wheelOn = $canAccessNew && ($hubOn || $s6FlagOn($flags, 'FEATURE_LUCKY_WHEEL'));
$anyFeatureOn = $hubOn || $checkinOn || $wheelOn;

$maskUser = static function (string $name): string {
    $len = mb_strlen($name, 'UTF-8');
    if ($len <= 2) {
        return mb_substr($name, 0, 1, 'UTF-8') . '*';
    }
    if ($len <= 4) {
        return mb_substr($name, 0, 1, 'UTF-8') . '***' . mb_substr($name, -1, 1, 'UTF-8');
    }
    return mb_substr($name, 0, 2, 'UTF-8') . '***' . mb_substr($name, -2, 2, 'UTF-8');
};

$wheelPool = [
    ['slot' => 1, 'label' => '10M Vàng', 'weight' => 2800, 'daily_cap' => -1, 'grand' => false, 'item_id' => -1, 'qty' => 0, 'opts' => null, 'gold' => 10000000, 'gem' => 0],
    ['slot' => 2, 'label' => '15 Ngọc xanh', 'weight' => 2400, 'daily_cap' => -1, 'grand' => false, 'item_id' => -1, 'qty' => 0, 'opts' => null, 'gold' => 0, 'gem' => 15],
    ['slot' => 3, 'label' => 'Rương Hộ Chiếu I x1', 'weight' => 1800, 'daily_cap' => -1, 'grand' => false, 'item_id' => 1994, 'qty' => 1, 'opts' => '[[30,1]]', 'gold' => 0, 'gem' => 0],
    ['slot' => 4, 'label' => 'Xu Danh Dự Tháp x50', 'weight' => 1200, 'daily_cap' => -1, 'grand' => false, 'item_id' => 1911, 'qty' => 50, 'opts' => '[[30,1]]', 'gold' => 0, 'gem' => 0],
    ['slot' => 5, 'label' => 'Đá bảo vệ x1 (khóa)', 'weight' => 800, 'daily_cap' => 200, 'grand' => false, 'item_id' => 987, 'qty' => 1, 'opts' => '[[30,1]]', 'gold' => 0, 'gem' => 0],
    ['slot' => 6, 'label' => 'Mảnh Set Hủy Diệt x1', 'weight' => 650, 'daily_cap' => 150, 'grand' => false, 'item_id' => 1909, 'qty' => 1, 'opts' => '[[30,1]]', 'gold' => 0, 'gem' => 0],
    ['slot' => 7, 'label' => 'Thỏi vàng khóa x1', 'weight' => 250, 'daily_cap' => 50, 'grand' => false, 'item_id' => 457, 'qty' => 1, 'opts' => '[[30,1]]', 'gold' => 0, 'gem' => 0],
    ['slot' => 8, 'label' => 'Rương Chọn SKH Hủy Diệt', 'weight' => 100, 'daily_cap' => 10, 'grand' => true, 'item_id' => 1910, 'qty' => 1, 'opts' => '[[30,1]]', 'gold' => 0, 'gem' => 0],
];

$questDefs = [
    ['code' => 'D_CHECKIN', 'scope' => 'DAILY', 'title' => 'Điểm danh hôm nay trên Web Portal', 'target' => 1, 'reward_label' => '10M Vàng + 10 Ngọc xanh', 'item_id' => -1, 'qty' => 0, 'gold' => 10000000, 'gem' => 10, 'spin' => 0],
    ['code' => 'D_MOB_500', 'scope' => 'DAILY', 'title' => 'Hạ 500 quái hợp lệ trong game', 'target' => 500, 'reward_label' => '20M Vàng + 15 Ngọc xanh', 'item_id' => -1, 'qty' => 0, 'gold' => 20000000, 'gem' => 15, 'spin' => 0],
    ['code' => 'D_DUNGEON_1', 'scope' => 'DAILY', 'title' => 'Hoàn thành 1 phó bản trong ngày', 'target' => 1, 'reward_label' => '1 Mảnh Set Hủy Diệt + 15 Ngọc', 'item_id' => 1909, 'qty' => 1, 'gold' => 0, 'gem' => 15, 'spin' => 0],
    ['code' => 'W_BOSS_1', 'scope' => 'WEEKLY', 'title' => 'Hạ 1 Siêu Boss Endgame trong tuần', 'target' => 1, 'reward_label' => '3 Mảnh Set Hủy Diệt + 50 Ngọc + 1 Lượt quay', 'item_id' => 1909, 'qty' => 3, 'gold' => 0, 'gem' => 50, 'spin' => 1],
    ['code' => 'W_PVP_5', 'scope' => 'WEEKLY', 'title' => 'Thắng 5 trận Siêu Hạng', 'target' => 5, 'reward_label' => '1 Rương Hộ Chiếu I + 40 Ngọc + 1 Lượt quay', 'item_id' => 1994, 'qty' => 1, 'gold' => 0, 'gem' => 40, 'spin' => 1],
    ['code' => 'W_CHECKIN_3', 'scope' => 'WEEKLY', 'title' => 'Điểm danh đủ 3 ngày trong tuần', 'target' => 3, 'reward_label' => '100 Xu Danh Dự Tháp + 30 Ngọc + 1 Lượt quay', 'item_id' => 1911, 'qty' => 100, 'gold' => 0, 'gem' => 30, 'spin' => 1],
];

$checkinIpBurst = static function (string $key, bool $hit = false, int $max = 30, int $window = 300): array {
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    $tag = substr(hash('sha256', __DIR__ . '|' . $secret), 0, 12);
    $dir = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_chk_rl_' . $tag;
    if (is_link($dir)) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    if (is_link($dir) || !is_dir($dir)) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    $file = $dir . DIRECTORY_SEPARATOR . hash('sha256', $key) . '.json';
    if (is_link($file)) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    $now = time();
    $fp = @fopen($file, $hit ? 'c+' : 'rb');
    if (!$fp) {
        return ['blocked' => false, 'retry_after' => 0];
    }
    if (!@flock($fp, $hit ? LOCK_EX : LOCK_SH)) {
        @fclose($fp);
        return ['blocked' => false, 'retry_after' => 0];
    }
    $raw = stream_get_contents($fp);
    $data = json_decode($raw !== false && $raw !== '' ? $raw : '{}', true);
    $attempts = is_array($data['attempts'] ?? null) ? $data['attempts'] : [];
    $attempts = array_values(array_filter(
        $attempts,
        static fn($ts) => is_int($ts) && ($now - $ts) < $window
    ));
    if ($hit) {
        $attempts[] = $now;
        @ftruncate($fp, 0);
        @rewind($fp);
        @fwrite($fp, (string)json_encode(['attempts' => $attempts]));
        @fflush($fp);
    }
    @flock($fp, LOCK_UN);
    @fclose($fp);
    if (!$hit && count($attempts) >= $max) {
        $oldest = (int)min($attempts);
        return ['blocked' => true, 'retry_after' => max(1, $window - ($now - $oldest))];
    }
    return ['blocked' => false, 'retry_after' => 0];
};

$validTabs = ['checkin', 'quests', 'wheel', 'referral'];
$tab = (string)($_GET['tab'] ?? ($checkinOn ? 'checkin' : ($wheelOn ? 'wheel' : 'quests')));
if (!in_array($tab, $validTabs, true)) {
    $tab = 'checkin';
}

$msgOk = '';
$msgErr = '';
$lastSpinResult = null;
if (!empty($_SESSION['_flash_retention']) && is_array($_SESSION['_flash_retention'])) {
    $msgOk = (string)($_SESSION['_flash_retention']['ok'] ?? '');
    $msgErr = (string)($_SESSION['_flash_retention']['err'] ?? '');
    if (isset($_SESSION['_flash_retention']['spin']) && is_array($_SESSION['_flash_retention']['spin'])) {
        $lastSpinResult = $_SESSION['_flash_retention']['spin'];
    }
    unset($_SESSION['_flash_retention']);
}
$monthKey = date('Y-m');
$todayDay = (int)date('j');
$daysInMonth = (int)date('t');
$todayPeriod = date('Y-m-d');
$weekPeriod = date('o-\WW');
$ipHash = hash('sha256', get_client_ip());
$uaHash = hash('sha256', substr((string)($_SERVER['HTTP_USER_AGENT'] ?? ''), 0, 200));

if ($anyFeatureOn && $pdo instanceof PDO && (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST')) {
    $action = (string)($_POST['action'] ?? '');
    if (!$currentUser) {
        $msgErr = 'Vui lòng đăng nhập để tham gia.';
    } elseif (!verify_csrf($_POST['csrf_token'] ?? null)) {
        $msgErr = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn.';
    } else {
        $aid = (int)$currentUser['id'];
        $pid = !empty($currentUser['player']['id']) ? (int)$currentUser['player']['id'] : null;

        if ($action === 'checkin') {
            $tab = 'checkin';
            if (!$checkinOn) {
                $msgErr = 'Tính năng điểm danh hiện đang tạm đóng.';
            } else {
                $rlAcc = rate_limit_check('checkin', (string)$aid, 30, 60);
                if (!empty($rlAcc['blocked'])) {
                    $wait = max((int)($rlAcc['retry_after'] ?? 0), 1);
                    $msgErr = 'Thao tác quá nhanh. Thử lại sau ' . $wait . ' giây.';
                } else {
                    $ipLockName = 'nro_chk_' . substr($ipHash, 0, 16) . '_' . $monthKey . '_' . $todayDay;
                    $ipLockAcquired = false;
                    try {
                        $stLock = $pdo->prepare('SELECT GET_LOCK(?, 5)');
                        $stLock->execute([$ipLockName]);
                        $ipLockAcquired = ((int)$stLock->fetchColumn() === 1);
                        if (!$ipLockAcquired) {
                            $msgErr = 'Hệ thống điểm danh đang bận, vui lòng thử lại sau vài giây.';
                        } else {
                            // Burst cap per IP evaluated AFTER lock acquisition (CGNAT-friendly: 30 / 300s)
                            $rlIp = $checkinIpBurst('checkin_ip|' . $ipHash, false, 30, 300);
                            if (!empty($rlIp['blocked'])) {
                                $msgErr = 'Địa chỉ mạng đang có quá nhiều lượt điểm danh. Vui lòng thử lại sau ' . max(1, (int)$rlIp['retry_after']) . ' giây.';
                            } else {
                                $pdo->beginTransaction();
                                $stIp = $pdo->prepare(
                                    'SELECT COUNT(DISTINCT `account_id`) FROM `daily_checkin_log` ' .
                                    'WHERE `ip_hash` = ? AND `month_key` = ? AND `day_num` = ?'
                                );
                                $stIp->execute([$ipHash, $monthKey, $todayDay]);
                                if ((int)$stIp->fetchColumn() >= 3) {
                                    $pdo->rollBack();
                                    $msgErr = 'Đã đạt giới hạn tối đa 3 tài khoản điểm danh trên cùng một địa chỉ IP trong ngày.';
                                } else {
                                    // Carry check-in streak across month boundaries (matching DailyRetentionService.computeNextStreak)
                                    $yTs = strtotime('-1 day');
                                    $yMonthKey = date('Y-m', $yTs);
                                    $yDay = (int)date('j', $yTs);
                                    $stPrev = $pdo->prepare(
                                        'SELECT `streak` FROM `daily_checkin_log` ' .
                                        'WHERE `account_id` = ? AND `month_key` = ? AND `day_num` = ? LIMIT 1 FOR UPDATE'
                                    );
                                    $stPrev->execute([$aid, $yMonthKey, $yDay]);
                                    $prevRow = $stPrev->fetch(PDO::FETCH_ASSOC);
                                    $streak = $prevRow ? min(365, (int)$prevRow['streak'] + 1) : 1;

                                    $stIns = $pdo->prepare(
                                        'INSERT INTO `daily_checkin_log` (`account_id`, `month_key`, `day_num`, `streak`, `ip_hash`, `ua_hash`) ' .
                                        'VALUES (?, ?, ?, ?, ?, ?)'
                                    );
                                    $stIns->execute([$aid, $monthKey, $todayDay, $streak, $ipHash, $uaHash]);

                                    $stCnt = $pdo->prepare(
                                        'SELECT COUNT(*) FROM `daily_checkin_log` WHERE `account_id` = ? AND `month_key` = ?'
                                    );
                                    $stCnt->execute([$aid, $monthKey]);
                                    $totalMonthDays = (int)$stCnt->fetchColumn();

                                    $baseRef = 'CHK:' . $aid . ':' . $monthKey . ':' . $todayDay;
                                    $rGold = ($todayDay % 2 === 1) ? 15000000 : 0;
                                    $rGem = ($todayDay % 2 === 0) ? 15 : 5;
                                    $title = 'Điểm danh ngày ' . $todayDay . '/' . date('m');

                                    $stInbox = $pdo->prepare(
                                        'INSERT INTO `player_reward_inbox` ' .
                                        '(`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`, ' .
                                        '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`) ' .
                                        'VALUES (?, ?, \'CHECKIN\', ?, ?, ?, ?, ?, ?, ?, 0, ?, \'PENDING\')'
                                    );
                                    $stInbox->execute([
                                        $aid, $pid, $baseRef,
                                        $title, -1, 0, null, $rGold, $rGem, 0,
                                    ]);

                                    // Milestone bonus rows (aligned with DailyRetentionService.java)
                                    if (in_array($totalMonthDays, [7, 14, 21], true)) {
                                        $stInbox->execute([
                                            $aid, $pid, $baseRef . ':M' . $totalMonthDays,
                                            'Thưởng mốc Điểm danh ' . $totalMonthDays . ' ngày tháng ' . date('m'),
                                            1907, 1, '[[30,1]]', 0, 25, 1,
                                        ]);
                                    } elseif ($totalMonthDays === 30) {
                                        $stInbox->execute([
                                            $aid, $pid, $baseRef . ':M30',
                                            'Thưởng mốc Điểm danh 30 ngày tháng ' . date('m'),
                                            1908, 1, '[[30,1]]', 0, 100, 2,
                                        ]);
                                    }

                                    // Best-effort sync Daily & Weekly checkin quests
                                    try {
                                        $stQ1 = $pdo->prepare(
                                            'INSERT INTO `daily_quest_progress` (`account_id`, `quest_code`, `scope`, `period_key`, `progress`, `target`) ' .
                                            'VALUES (?, \'D_CHECKIN\', \'DAILY\', ?, 1, 1) ' .
                                            'ON DUPLICATE KEY UPDATE `progress` = GREATEST(`progress`, 1)'
                                        );
                                        $stQ1->execute([$aid, $todayPeriod]);
                                        $stQ2 = $pdo->prepare(
                                            'INSERT INTO `daily_quest_progress` (`account_id`, `quest_code`, `scope`, `period_key`, `progress`, `target`) ' .
                                            'VALUES (?, \'W_CHECKIN_3\', \'WEEKLY\', ?, 1, 3) ' .
                                            'ON DUPLICATE KEY UPDATE `progress` = LEAST(`target`, `progress` + 1)'
                                        );
                                        $stQ2->execute([$aid, $weekPeriod]);
                                    } catch (Throwable $qe) {
                                        error_log('[NROWEB CHECKIN QUEST SYNC] ' . $qe->getMessage());
                                    }

                                    $pdo->commit();
                                    // Record rate-limit hits only after real check-in validation succeeds
                                    rate_limit_hit('checkin', (string)$aid, 60);
                                    $checkinIpBurst('checkin_ip|' . $ipHash, true, 30, 300);
                                    $msgOk = 'Điểm danh ngày ' . $todayDay . ' thành công! Phần thưởng đã chuyển vào Hộp Quà trong game (Chuỗi: ' . $streak . ' ngày).';
                                }
                            }
                        }
                    } catch (PDOException $e) {
                        if ($pdo->inTransaction()) {
                            $pdo->rollBack();
                        }
                        $sqlCode = (string)($e->errorInfo[1] ?? '');
                        if ($e->getCode() === '23000' || $sqlCode === '1062') {
                            $msgErr = 'Hôm nay bạn đã điểm danh rồi. Hẹn gặp lại ngày mai!';
                        } else {
                            error_log('[NROWEB CHECKIN ERROR] ' . $e->getMessage());
                            $msgErr = 'Tính năng điểm danh chưa sẵn sàng. Vui lòng thử lại sau.';
                        }
                    } catch (Throwable $e) {
                        if ($pdo->inTransaction()) {
                            $pdo->rollBack();
                        }
                        error_log('[NROWEB CHECKIN ERROR] ' . $e->getMessage());
                        $msgErr = 'Tính năng điểm danh chưa sẵn sàng. Vui lòng thử lại sau.';
                    } finally {
                        if ($ipLockAcquired) {
                            try {
                                $stRel = $pdo->prepare('SELECT RELEASE_LOCK(?)');
                                $stRel->execute([$ipLockName]);
                            } catch (Throwable $re) {
                                // Ignore lock release error on closed connection
                            }
                        }
                    }
                }
            }
        } elseif ($action === 'quest_claim') {
            $tab = 'quests';
            if (!$hubOn && !$checkinOn) {
                $msgErr = 'Tính năng nhiệm vụ hiện đang tạm đóng.';
            } else {
                $rlQ = rate_limit_check('quest_claim', (string)$aid, 30, 60);
                if (!empty($rlQ['blocked'])) {
                    $msgErr = 'Bạn thao tác quá nhanh. Vui lòng thử lại sau ' . max(1, (int)$rlQ['retry_after']) . ' giây.';
                } else {
                    $qCode = trim((string)($_POST['quest_code'] ?? ''));
                    $qDef = null;
                    foreach ($questDefs as $qd) {
                        if ($qd['code'] === $qCode) {
                            $qDef = $qd;
                            break;
                        }
                    }
                    if (!$qDef) {
                        $msgErr = 'Nhiệm vụ không hợp lệ.';
                    } else {
                        $pKey = $qDef['scope'] === 'WEEKLY' ? $weekPeriod : $todayPeriod;
                        try {
                            $pdo->beginTransaction();
                            $stClaim = $pdo->prepare(
                                'UPDATE `daily_quest_progress` SET `claimed_at` = NOW() ' .
                                'WHERE `account_id` = ? AND `quest_code` = ? AND `period_key` = ? ' .
                                'AND `progress` >= `target` AND `claimed_at` IS NULL'
                            );
                            $stClaim->execute([$aid, $qCode, $pKey]);
                            if ($stClaim->rowCount() !== 1) {
                                $pdo->rollBack();
                                $msgErr = 'Nhiệm vụ chưa hoàn thành hoặc đã được nhận thưởng.';
                            } else {
                                $stInbox = $pdo->prepare(
                                    'INSERT INTO `player_reward_inbox` ' .
                                    '(`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`, ' .
                                    '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`) ' .
                                    'VALUES (?, ?, \'QUEST\', ?, ?, ?, ?, ?, ?, ?, 0, ?, \'PENDING\')'
                                );
                                $stInbox->execute([
                                    $aid,
                                    $pid,
                                    'QST:' . $aid . ':' . $qCode . ':' . $pKey,
                                    'Thưởng NV: ' . $qDef['reward_label'],
                                    (int)$qDef['item_id'],
                                    (int)$qDef['qty'],
                                    (int)$qDef['item_id'] >= 0 ? '[[30,1]]' : null,
                                    (int)$qDef['gold'],
                                    (int)$qDef['gem'],
                                    (int)$qDef['spin'],
                                ]);
                                $pdo->commit();
                                rate_limit_hit('quest_claim', (string)$aid, 60);
                                $msgOk = 'Đã nhận thưởng nhiệm vụ (' . $qDef['reward_label'] . ') vào Hộp Quà!';
                            }
                        } catch (Throwable $e) {
                            if ($pdo->inTransaction()) {
                                $pdo->rollBack();
                            }
                            error_log('[NROWEB QUEST CLAIM ERROR] ' . $e->getMessage());
                            $msgErr = 'Không thể nhận thưởng nhiệm vụ lúc này.';
                        }
                    }
                }
            }
        } elseif ($action === 'wheel_spin') {
            $tab = 'wheel';
            if (!$wheelOn) {
                $msgErr = 'Vòng quay may mắn hiện đang tạm đóng.';
            } else {
                $rl = rate_limit_check('wheel_spin', (string)$aid, 30, 60);
                if ($rl['blocked']) {
                    $msgErr = 'Bạn quay quá nhanh. Vui lòng thử lại sau ' . (int)$rl['retry_after'] . ' giây.';
                } else {
                    $wheelLockAcquired = false;
                    try {
                        $stLock = $pdo->query("SELECT GET_LOCK('nro_wheel_main_cap', 5)");
                        $wheelLockAcquired = $stLock && ((int)$stLock->fetchColumn() === 1);
                        if (!$wheelLockAcquired) {
                            $msgErr = 'Vòng quay đang bận xử lý lượt khác. Vui lòng thử lại sau vài giây.';
                        } else {
                            $pdo->beginTransaction();
                            $stDeduct = $pdo->prepare(
                                'UPDATE `account` SET `luotquay` = `luotquay` - 1 WHERE `id` = ? AND `luotquay` > 0'
                            );
                            $stDeduct->execute([$aid]);
                            if ($stDeduct->rowCount() !== 1) {
                                $pdo->rollBack();
                                $msgErr = 'Bạn đã hết lượt quay! Hãy điểm danh hoặc làm nhiệm vụ để nhận thêm.';
                            } else {
                                $stPity = $pdo->prepare(
                                    'SELECT `pity_counter_after` FROM `wheel_spin_log` ' .
                                    'WHERE `account_id` = ? AND `pool_code` = \'MAIN\' ORDER BY `id` DESC LIMIT 1 FOR UPDATE'
                                );
                                $stPity->execute([$aid]);
                                $pityBefore = (int)($stPity->fetchColumn() ?: 0);

                                // Check daily stock caps per slot (serialized by GET_LOCK('nro_wheel_main_cap', 5))
                                $stStock = $pdo->query(
                                    'SELECT `slot_order`, COUNT(*) AS cnt FROM `wheel_spin_log` ' .
                                    'WHERE `pool_code` = \'MAIN\' AND DATE(`created_at`) = CURDATE() GROUP BY `slot_order`'
                                );
                                $stockUsed = [];
                                foreach (($stStock ? $stStock->fetchAll(PDO::FETCH_ASSOC) : []) as $sr) {
                                    $stockUsed[(int)$sr['slot_order']] = (int)$sr['cnt'];
                                }

                                $available = [];
                                $weightSum = 0;
                                $grandSlot = null;
                                foreach ($wheelPool as $item) {
                                    $used = $stockUsed[$item['slot']] ?? 0;
                                    if ($item['daily_cap'] >= 0 && $used >= $item['daily_cap']) {
                                        continue;
                                    }
                                    $available[] = $item;
                                    $weightSum += (int)$item['weight'];
                                    if ($item['grand']) {
                                        $grandSlot = $item;
                                    }
                                }
                                if (empty($available) || $weightSum <= 0) {
                                    $available = [$wheelPool[0]];
                                    $weightSum = (int)$wheelPool[0]['weight'];
                                }

                                $pityTriggered = 0;
                                $chosen = $available[0];
                                $roll = 0;
                                if ($pityBefore >= 49 && $grandSlot !== null) {
                                    $chosen = $grandSlot;
                                    $pityTriggered = 1;
                                    $roll = $weightSum;
                                } else {
                                    $roll = random_int(1, $weightSum);
                                    $acc = 0;
                                    foreach ($available as $cand) {
                                        $acc += (int)$cand['weight'];
                                        if ($roll <= $acc) {
                                            $chosen = $cand;
                                            break;
                                        }
                                    }
                                }

                                $pityAfter = $chosen['grand'] ? 0 : ($pityBefore + 1);
                                $idemKey = 'WHL:' . $aid . ':' . bin2hex(random_bytes(8));

                                $stLog = $pdo->prepare(
                                    'INSERT INTO `wheel_spin_log` ' .
                                    '(`account_id`, `pool_code`, `slot_order`, `reward_label`, `pity_counter_after`, ' .
                                    '`pity_triggered`, `rng_roll`, `weight_sum`, `ip_hash`, `idempotency_key`) ' .
                                    'VALUES (?, \'MAIN\', ?, ?, ?, ?, ?, ?, ?, ?)'
                                );
                                $stLog->execute([
                                    $aid, (int)$chosen['slot'], (string)$chosen['label'], $pityAfter,
                                    $pityTriggered, $roll, $weightSum, $ipHash, $idemKey,
                                ]);
                                $logId = (int)$pdo->lastInsertId();

                                $stInbox = $pdo->prepare(
                                    'INSERT INTO `player_reward_inbox` ' .
                                    '(`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`, ' .
                                    '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`) ' .
                                    'VALUES (?, ?, \'WHEEL\', ?, ?, ?, ?, ?, ?, ?, 0, 0, \'PENDING\')'
                                );
                                $stInbox->execute([
                                    $aid, $pid, 'WHL:' . $logId, 'Vòng quay: ' . (string)$chosen['label'],
                                    (int)$chosen['item_id'], (int)$chosen['qty'], $chosen['opts'],
                                    (int)$chosen['gold'], (int)$chosen['gem'],
                                ]);

                                $pdo->commit();
                                rate_limit_hit('wheel_spin', (string)$aid, 60);
                                $currentUser['luotquay'] = max(0, (int)($currentUser['luotquay'] ?? 1) - 1);
                                $lastSpinResult = $chosen;
                                $msgOk = 'Chúc mừng bạn trúng: ' . (string)$chosen['label'] . ($pityTriggered ? ' (Bảo hiểm lượt 50!)' : '') . ' — Đã chuyển vào Hộp Quà!';
                            }
                        }
                    } catch (Throwable $e) {
                        if ($pdo->inTransaction()) {
                            $pdo->rollBack();
                        }
                        error_log('[NROWEB WHEEL SPIN ERROR] ' . $e->getMessage());
                        $msgErr = 'Vòng quay hiện chưa sẵn sàng. Vui lòng thử lại sau.';
                    } finally {
                        if ($wheelLockAcquired) {
                            try {
                                $pdo->query("SELECT RELEASE_LOCK('nro_wheel_main_cap')");
                            } catch (Throwable $releaseEx) {
                            }
                        }
                    }
                }
            }
        }
    }
    if ($msgOk !== '') {
        $_SESSION['_flash_retention'] = [
            'ok' => $msgOk,
            'err' => '',
            'spin' => $lastSpinResult,
        ];
        header('Location: retention.php?tab=' . rawurlencode($tab));
        exit;
    }
}

// Read-only view data (all wrapped in try/catch)
$checkedDays = [];
$monthStreak = 0;
$questRows = [];
$wheelRecent = [];
$wheelPity = 0;
$refStats = ['PENDING' => 0, 'QUALIFIED' => 0, 'REJECTED_ABUSE' => 0];
$refList = [];

if ($anyFeatureOn && $pdo instanceof PDO) {
    if ($currentUser) {
        $aid = (int)$currentUser['id'];
        try {
            $stChk = $pdo->prepare(
                'SELECT `day_num`, `streak` FROM `daily_checkin_log` ' .
                'WHERE `account_id` = ? AND `month_key` = ? ORDER BY `day_num` ASC'
            );
            $stChk->execute([$aid, $monthKey]);
            foreach ($stChk->fetchAll(PDO::FETCH_ASSOC) ?: [] as $r) {
                $checkedDays[(int)$r['day_num']] = true;
                $monthStreak = (int)$r['streak'];
            }
            // Carry over yesterday's streak across month boundary when today is not checked in yet
            if (empty($checkedDays[$todayDay])) {
                $yTs = strtotime('-1 day');
                $yMonthKey = date('Y-m', $yTs);
                $yDay = (int)date('j', $yTs);
                $stY = $pdo->prepare(
                    'SELECT `streak` FROM `daily_checkin_log` WHERE `account_id` = ? AND `month_key` = ? AND `day_num` = ? LIMIT 1'
                );
                $stY->execute([$aid, $yMonthKey, $yDay]);
                $yStreak = $stY->fetchColumn();
                if ($yStreak !== false) {
                    $monthStreak = (int)$yStreak;
                }
            }
        } catch (Throwable $e) {
            $checkedDays = [];
        }

        try {
            $stQ = $pdo->prepare(
                'SELECT `quest_code`, `period_key`, `progress`, `target`, `claimed_at` ' .
                'FROM `daily_quest_progress` WHERE `account_id` = ? AND `period_key` IN (?, ?)'
            );
            $stQ->execute([$aid, $todayPeriod, $weekPeriod]);
            foreach ($stQ->fetchAll(PDO::FETCH_ASSOC) ?: [] as $r) {
                $questRows[(string)$r['quest_code']] = $r;
            }
        } catch (Throwable $e) {
            $questRows = [];
        }

        try {
            $stP = $pdo->prepare(
                'SELECT `pity_counter_after` FROM `wheel_spin_log` ' .
                'WHERE `account_id` = ? AND `pool_code` = \'MAIN\' ORDER BY `id` DESC LIMIT 1'
            );
            $stP->execute([$aid]);
            $wheelPity = (int)($stP->fetchColumn() ?: 0);
        } catch (Throwable $e) {
            $wheelPity = 0;
        }

        try {
            $stRf = $pdo->prepare(
                'SELECT `status`, COUNT(*) AS cnt FROM `referral_log` WHERE `referrer_account_id` = ? GROUP BY `status`'
            );
            $stRf->execute([$aid]);
            foreach ($stRf->fetchAll(PDO::FETCH_ASSOC) ?: [] as $r) {
                $sKey = (string)$r['status'];
                if (isset($refStats[$sKey])) {
                    $refStats[$sKey] = (int)$r['cnt'];
                }
            }
            $stRfList = $pdo->prepare(
                'SELECT r.`status`, r.`created_at`, a.`username` ' .
                'FROM `referral_log` r LEFT JOIN `account` a ON a.`id` = r.`referee_account_id` ' .
                'WHERE r.`referrer_account_id` = ? ORDER BY r.`id` DESC LIMIT 20'
            );
            $stRfList->execute([$aid]);
            $refList = $stRfList->fetchAll(PDO::FETCH_ASSOC) ?: [];
        } catch (Throwable $e) {
            $refList = [];
        }
    }

    try {
        $stRecent = $pdo->query(
            'SELECT w.`reward_label`, w.`pity_triggered`, w.`created_at`, COALESCE(a.`username`, \'player\') AS uname ' .
            'FROM `wheel_spin_log` w LEFT JOIN `account` a ON a.`id` = w.`account_id` ' .
            'ORDER BY w.`id` DESC LIMIT 20'
        );
        $wheelRecent = $stRecent ? ($stRecent->fetchAll(PDO::FETCH_ASSOC) ?: []) : [];
    } catch (Throwable $e) {
        $wheelRecent = [];
    }
}

$extraHeadHtml = <<<'HTML'
<style>
.rt-coming{background:#fffaf1;border:1.5px dashed #d9b689;border-radius:var(--radius-lg);padding:26px 18px;text-align:center}
.rt-cal{display:grid;grid-template-columns:repeat(auto-fill,minmax(min(100%,74px),1fr));gap:8px;margin:14px 0}
.rt-day{min-width:0;overflow-wrap:anywhere;background:#fffdf8;border:1px solid #dfc198;border-radius:var(--radius-sm);padding:10px 6px;text-align:center;font-weight:700;color:var(--ink)}
.rt-day.is-done{background:rgba(6,95,70,0.08);border-color:rgba(6,95,70,0.3);color:var(--ok)}
.rt-day.is-today{border-color:#c2410c;box-shadow:0 0 0 2px rgba(194,65,12,0.16)}
.rt-day.is-milestone{background:rgba(180,83,9,0.08);border-color:#d9a66c}
.rt-summary{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,170px),1fr));gap:12px;margin-bottom:14px}
.rt-card{min-width:0;overflow-wrap:anywhere;background:#fffaf1;border:1px solid #dfc198;border-radius:var(--radius-md);padding:12px 14px}
.rt-card-lbl{font-size:11.5px;font-weight:700;color:var(--ink-muted);text-transform:uppercase;letter-spacing:.02em}
.rt-card-val{font-family:var(--font-num);font-size:21px;font-weight:800;color:var(--wood-dark);margin-top:4px;overflow-wrap:anywhere}
.rt-ref-box{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:10px 0 16px}
.rt-ref-input{flex:1;min-width:min(100%,220px);padding:9px 12px;border:1px solid #d9b689;border-radius:var(--radius-sm);background:#fffdf8;color:var(--ink);font-family:var(--font-body);font-size:13.5px}
.rt-wheel-layout{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,290px),1fr));gap:18px;align-items:start}
.rt-wheel-box{min-width:0;overflow-wrap:anywhere;background:#fffaf1;border:1px solid #dfc198;border-radius:var(--radius-lg);padding:18px;text-align:center}
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Điểm Danh, Nhiệm Vụ &amp; Vòng Quay May Mắn</h1>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">
            <?= $anyFeatureOn ? 'Tháng ' . e(date('m/Y')) : 'Sắp ra mắt' ?>
          </span>
        </div>

        <div class="nro-panel-body">
          <?php if (!$anyFeatureOn): ?>
            <div class="rt-coming">
              <div style="font-size:20px;font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Tính năng sắp ra mắt</div>
              <p style="color:var(--ink-muted);max-width:620px;margin:0 auto 18px;">
                Trung tâm Điểm Danh 30 ngày, Nhiệm Vụ Ngày/Tuần, Vòng Quay Minh Bạch (bảo hiểm lượt 50) và Mời Bạn Bè đang chờ kích hoạt.
              </p>
              <a class="btn btn-gold" href="trang-chu.php">Quay lại Trang Chủ</a>
            </div>
          <?php else: ?>
            <?php if ($msgOk !== ''): ?>
              <div class="alert alert-ok"><?= e($msgOk) ?></div>
            <?php endif; ?>
            <?php if ($msgErr !== ''): ?>
              <div class="alert alert-err"><?= e($msgErr) ?></div>
            <?php endif; ?>

            <div class="tab-bar" role="tablist">
              <a class="tab-link<?= $tab === 'checkin' ? ' is-active' : '' ?>" href="retention.php?tab=checkin">Điểm Danh 30 Ngày</a>
              <a class="tab-link<?= $tab === 'quests' ? ' is-active' : '' ?>" href="retention.php?tab=quests">Nhiệm Vụ Ngày / Tuần</a>
              <a class="tab-link<?= $tab === 'wheel' ? ' is-active' : '' ?>" href="retention.php?tab=wheel">Vòng Quay Minh Bạch</a>
              <a class="tab-link<?= $tab === 'referral' ? ' is-active' : '' ?>" href="retention.php?tab=referral">Mời Bạn Bè</a>
            </div>

            <?php if ($tab === 'checkin'): ?>
              <?php if (!$checkinOn): ?>
                <div class="rt-coming"><div style="font-weight:800;color:var(--wood-dark);">Điểm danh đang tạm đóng</div></div>
              <?php else: ?>
                <div class="rt-summary">
                  <div class="rt-card">
                    <div class="rt-card-lbl">Đã điểm danh tháng <?= e(date('m')) ?></div>
                    <div class="rt-card-val"><?= count($checkedDays) ?> / <?= $daysInMonth ?> ngày</div>
                  </div>
                  <div class="rt-card">
                    <div class="rt-card-lbl">Chuỗi liên tiếp</div>
                    <div class="rt-card-val"><?= $monthStreak ?> ngày</div>
                  </div>
                  <div class="rt-card" style="display:flex;align-items:center;justify-content:center;">
                    <?php if (!$currentUser): ?>
                      <a class="btn btn-primary" href="dang-nhap.php?redirect=retention.php%3Ftab%3Dcheckin">Đăng nhập để điểm danh</a>
                    <?php elseif (!empty($checkedDays[$todayDay])): ?>
                      <span class="btn btn-wood" style="cursor:default;">Đã điểm danh hôm nay</span>
                    <?php else: ?>
                      <form method="post" action="retention.php?tab=checkin" style="margin:0;">
                        <?= csrf_field() ?>
                        <input type="hidden" name="action" value="checkin">
                        <button type="submit" class="btn btn-gold btn-lg">Điểm Danh Ngày <?= $todayDay ?></button>
                      </form>
                    <?php endif; ?>
                  </div>
                </div>

                <div class="rt-cal">
                  <?php for ($d = 1; $d <= $daysInMonth; $d++): ?>
                    <?php
                      $isDone = !empty($checkedDays[$d]);
                      $isToday = ($d === $todayDay);
                      $isMs = in_array($d, [7, 14, 21, 30], true);
                      $cls = 'rt-day' . ($isDone ? ' is-done' : '') . ($isToday ? ' is-today' : '') . (!$isDone && $isMs ? ' is-milestone' : '');
                    ?>
                    <div class="<?= $cls ?>">
                      <div class="num" style="font-size:15px;">Ngày <?= $d ?></div>
                      <div style="font-size:11px;margin-top:2px;color:<?= $isDone ? 'var(--ok)' : 'var(--ink-muted)' ?>;">
                        <?= $isDone ? 'Đã nhận' : ($isMs ? 'Mốc thưởng' : ($d % 2 === 1 ? '15M Vàng' : '15 Ngọc')) ?>
                      </div>
                    </div>
                  <?php endfor; ?>
                </div>
              <?php endif; ?>

            <?php elseif ($tab === 'quests'): ?>
              <?php if (!$hubOn && !$checkinOn): ?>
                <div class="rt-coming"><div style="font-weight:800;color:var(--wood-dark);">Nhiệm vụ ngày / tuần đang tạm đóng</div></div>
              <?php else: ?>
              <div class="nro-table-wrap">
                <table class="nro-table">
                  <thead>
                    <tr>
                      <th style="width:90px;">Loại</th>
                      <th>Nhiệm vụ</th>
                      <th class="col-num" style="width:140px;">Tiến độ</th>
                      <th>Phần thưởng</th>
                      <th style="width:130px;">Trạng thái</th>
                    </tr>
                  </thead>
                  <tbody>
                    <?php foreach ($questDefs as $qd): ?>
                      <?php
                        $row = $questRows[$qd['code']] ?? null;
                        $prog = $row ? (int)$row['progress'] : 0;
                        $target = (int)$qd['target'];
                        $claimed = $row && !empty($row['claimed_at']);
                        $done = $prog >= $target;
                      ?>
                      <tr>
                        <td><span class="rank-badge"><?= $qd['scope'] === 'WEEKLY' ? 'TUẦN' : 'NGÀY' ?></span></td>
                        <td><strong><?= e($qd['title']) ?></strong></td>
                        <td class="col-num"><strong><?= min($prog, $target) ?> / <?= $target ?></strong></td>
                        <td><?= e($qd['reward_label']) ?></td>
                        <td>
                          <?php if (!$currentUser): ?>
                            <a class="btn btn-sm btn-outline" href="dang-nhap.php?redirect=retention.php%3Ftab%3Dquests">Đăng nhập</a>
                          <?php elseif ($claimed): ?>
                            <span style="color:var(--ok);font-weight:700;">Đã nhận</span>
                          <?php elseif ($done): ?>
                            <form method="post" action="retention.php?tab=quests" style="margin:0;">
                              <?= csrf_field() ?>
                              <input type="hidden" name="action" value="quest_claim">
                              <input type="hidden" name="quest_code" value="<?= e($qd['code']) ?>">
                              <button type="submit" class="btn btn-sm btn-gold">Nhận</button>
                            </form>
                          <?php else: ?>
                            <span style="color:var(--ink-muted);">Chưa xong</span>
                          <?php endif; ?>
                        </td>
                      </tr>
                    <?php endforeach; ?>
                  </tbody>
                </table>
              </div>
              <?php endif; ?>

            <?php elseif ($tab === 'wheel'): ?>
              <?php if (!$wheelOn): ?>
                <div class="rt-coming"><div style="font-weight:800;color:var(--wood-dark);">Vòng quay may mắn đang tạm đóng</div></div>
              <?php else: ?>
                <div class="rt-wheel-layout">
                  <div class="rt-wheel-box">
                    <div style="font-size:18px;font-weight:800;color:var(--wood-dark);margin-bottom:6px;">Vòng Quay Minh Bạch</div>
                    <div style="font-size:13px;color:var(--ink-muted);margin-bottom:14px;">CSPRNG Server-side · Bảo hiểm lượt 50 cho Rương Chọn SKH</div>

                    <div class="rt-summary">
                      <div class="rt-card">
                        <div class="rt-card-lbl">Lượt quay hiện có</div>
                        <div class="rt-card-val"><?= $currentUser ? format_vn_number((int)($currentUser['luotquay'] ?? 0)) : '0' ?></div>
                      </div>
                      <div class="rt-card">
                        <div class="rt-card-lbl">Tiến độ Pity</div>
                        <div class="rt-card-val"><?= $wheelPity ?> / 50</div>
                        <div class="power-bar-track" style="margin-top:6px;"><div class="power-bar-fill" style="width:<?= min(100, (int)round(($wheelPity / 50) * 100)) ?>%;"></div></div>
                      </div>
                    </div>

                    <?php if ($lastSpinResult): ?>
                      <div class="alert alert-ok" style="margin-bottom:14px;">
                        Kết quả lượt vừa quay: <strong><?= e((string)$lastSpinResult['label']) ?></strong>
                      </div>
                    <?php endif; ?>

                    <?php if (!$currentUser): ?>
                      <a class="btn btn-primary btn-lg" href="dang-nhap.php?redirect=retention.php%3Ftab%3Dwheel">Đăng nhập để quay</a>
                    <?php else: ?>
                      <form method="post" action="retention.php?tab=wheel" style="margin:0;">
                        <?= csrf_field() ?>
                        <input type="hidden" name="action" value="wheel_spin">
                        <button type="submit" class="btn btn-gold btn-lg" <?= ((int)($currentUser['luotquay'] ?? 0) <= 0) ? 'disabled' : '' ?>>
                          Quay 1 Lượt
                        </button>
                      </form>
                    <?php endif; ?>
                  </div>

                  <div>
                    <div style="font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Bảng Tỷ Lệ Công Khai (Tổng = 100.00%)</div>
                    <div class="nro-table-wrap">
                      <table class="nro-table">
                        <thead>
                          <tr>
                            <th style="width:46px;">Ô</th>
                            <th>Phần thưởng</th>
                            <th class="col-num">Tỷ lệ</th>
                            <th class="col-num">Kho/ngày</th>
                          </tr>
                        </thead>
                        <tbody>
                          <?php foreach ($wheelPool as $wp): ?>
                            <tr>
                              <td class="col-num"><?= (int)$wp['slot'] ?></td>
                              <td>
                                <strong><?= e($wp['label']) ?></strong>
                                <?php if ($wp['grand']): ?>
                                  <span class="rank-badge" style="margin-left:4px;background:rgba(180,83,9,0.1);color:#92400e;border:1px solid rgba(180,83,9,0.22);font-size:11px;font-weight:700;">PITY 50</span>
                                <?php endif; ?>
                              </td>
                              <td class="col-num"><?= number_format($wp['weight'] / 100, 2, '.', '') ?>%</td>
                              <td class="col-num"><?= $wp['daily_cap'] < 0 ? '∞' : format_vn_number($wp['daily_cap']) ?></td>
                            </tr>
                          <?php endforeach; ?>
                        </tbody>
                      </table>
                    </div>
                  </div>
                </div>

                <h2 style="margin:18px 0 10px;color:#561d00;font-size:15px;">20 Lượt Trúng Gần Nhất</h2>
                <div class="nro-table-wrap">
                  <table class="nro-table">
                    <thead>
                      <tr>
                        <th>Tài khoản</th>
                        <th>Phần thưởng</th>
                        <th>Thời gian</th>
                      </tr>
                    </thead>
                    <tbody>
                      <?php if (empty($wheelRecent)): ?>
                        <tr><td colspan="3" class="empty-cell">Chưa có lượt quay nào.</td></tr>
                      <?php else: ?>
                        <?php foreach ($wheelRecent as $wr): ?>
                          <tr>
                            <td><strong><?= e($maskUser((string)$wr['uname'])) ?></strong></td>
                            <td>
                              <?= e((string)$wr['reward_label']) ?>
                              <?php if ((int)$wr['pity_triggered'] === 1): ?>
                                <span class="rank-badge" style="margin-left:4px;background:rgba(180,83,9,0.1);color:#92400e;border:1px solid rgba(180,83,9,0.22);font-size:11px;font-weight:700;">PITY</span>
                              <?php endif; ?>
                            </td>
                            <td><?= e((string)$wr['created_at']) ?></td>
                          </tr>
                        <?php endforeach; ?>
                      <?php endif; ?>
                    </tbody>
                  </table>
                </div>
              <?php endif; ?>

            <?php elseif ($tab === 'referral'): ?>
              <?php if (!$currentUser): ?>
                <div class="rt-coming">
                  <p style="margin-bottom:12px;color:var(--ink-muted);">Đăng nhập để lấy liên kết mời bạn bè và theo dõi trạng thái duyệt thưởng.</p>
                  <a class="btn btn-primary" href="dang-nhap.php?redirect=retention.php%3Ftab%3Dreferral">Đăng Nhập</a>
                </div>
              <?php else: ?>
                <?php
                  $refUrl = rtrim((string)SITE_BASE_URL, '/') . '/dang-ky.php?ref=' . rawurlencode((string)$currentUser['username']);
                ?>
                <div class="rt-summary">
                  <div class="rt-card">
                    <div class="rt-card-lbl">Đang chờ duyệt</div>
                    <div class="rt-card-val"><?= format_vn_number($refStats['PENDING']) ?></div>
                  </div>
                  <div class="rt-card">
                    <div class="rt-card-lbl">Đủ điều kiện</div>
                    <div class="rt-card-val" style="color:var(--ok);"><?= format_vn_number($refStats['QUALIFIED']) ?></div>
                  </div>
                  <div class="rt-card">
                    <div class="rt-card-lbl">Từ chối (Trùng IP)</div>
                    <div class="rt-card-val" style="color:var(--err);"><?= format_vn_number($refStats['REJECTED_ABUSE']) ?></div>
                  </div>
                </div>

                <label for="refLinkInput" style="font-weight:700;color:var(--wood-dark);font-size:13.5px;">Liên kết mời bạn bè của bạn</label>
                <div class="rt-ref-box">
                  <input id="refLinkInput" class="rt-ref-input" type="text" readonly value="<?= e($refUrl) ?>">
                  <button type="button" id="copyRefBtn" class="btn btn-gold">Sao chép</button>
                </div>

                <div class="nro-table-wrap">
                  <table class="nro-table">
                    <thead>
                      <tr>
                        <th>Bạn bè</th>
                        <th>Trạng thái</th>
                        <th>Ngày đăng ký</th>
                      </tr>
                    </thead>
                    <tbody>
                      <?php if (empty($refList)): ?>
                        <tr><td colspan="3" class="empty-cell">Chưa có lượt mời bạn bè nào.</td></tr>
                      <?php else: ?>
                        <?php foreach ($refList as $rf): ?>
                          <tr>
                            <td><strong><?= e($maskUser((string)($rf['username'] ?? 'user'))) ?></strong></td>
                            <td>
                              <?php
                                $stLbl = match ((string)$rf['status']) {
                                    'QUALIFIED' => 'Đủ điều kiện',
                                    'REJECTED_ABUSE' => 'Từ chối (IP)',
                                    default => 'Đang chờ',
                                };
                              ?>
                              <?= e($stLbl) ?>
                            </td>
                            <td><?= e((string)$rf['created_at']) ?></td>
                          </tr>
                        <?php endforeach; ?>
                      <?php endif; ?>
                    </tbody>
                  </table>
                </div>
              <?php endif; ?>
            <?php endif; ?>
          <?php endif; ?>
        </div>
      </section>
<?php
$extraBodyJs = <<<'HTML'
<script>
(function () {
  var btn = document.getElementById('copyRefBtn');
  var inp = document.getElementById('refLinkInput');
  if (!btn || !inp) return;
  btn.addEventListener('click', function () {
    inp.select();
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(inp.value).then(function () {
        btn.textContent = 'Đã chép!';
        setTimeout(function () { btn.textContent = 'Sao chép'; }, 1800);
      }).catch(function () {});
    } else {
      try {
        document.execCommand('copy');
        btn.textContent = 'Đã chép!';
        setTimeout(function () { btn.textContent = 'Sao chép'; }, 1800);
      } catch (e) {}
    }
  });
})();
</script>
HTML;
require __DIR__ . '/includes/portal_footer.php';
