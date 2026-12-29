<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Hộ Chiếu Chiến Binh (Battle Pass) - ' . SITE_TITLE;
$activeNav = 'battlepass';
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
$featureEnabled = (!$adminOnlyLock || $isAdminViewer) && $s6FlagOn($flags, 'FEATURE_BATTLE_PASS');

$msgOk = '';
$msgErr = '';
if (!empty($_SESSION['_flash_bp']) && is_array($_SESSION['_flash_bp'])) {
    $msgOk = (string)($_SESSION['_flash_bp']['ok'] ?? '');
    $msgErr = (string)($_SESSION['_flash_bp']['err'] ?? '');
    unset($_SESSION['_flash_bp']);
}
$season = null;
$rewardsByLevel = [];
$progress = null;
$claimedMap = [];
$pendingInboxCount = 0;
$tablesReady = true;

if ($featureEnabled && $pdo instanceof PDO) {
    try {
        $stSeason = $pdo->query(
            'SELECT `id`, `code`, `name`, `start_at`, `end_at`, `is_active`, ' .
            '`vip_price_vnd`, `vip_ticket_item_id`, `max_level`, `xp_per_level`, `daily_mob_xp_cap` ' .
            'FROM `bp_season` WHERE `is_active` = 1 ORDER BY `id` DESC LIMIT 1'
        );
        $season = $stSeason ? ($stSeason->fetch(PDO::FETCH_ASSOC) ?: null) : null;
        if (!$season) {
            $stFallback = $pdo->query(
                'SELECT `id`, `code`, `name`, `start_at`, `end_at`, `is_active`, ' .
                '`vip_price_vnd`, `vip_ticket_item_id`, `max_level`, `xp_per_level`, `daily_mob_xp_cap` ' .
                'FROM `bp_season` ORDER BY `id` DESC LIMIT 1'
            );
            $season = $stFallback ? ($stFallback->fetch(PDO::FETCH_ASSOC) ?: null) : null;
        }
    } catch (Throwable $e) {
        error_log('[NROWEB BP SEASON ERROR] ' . $e->getMessage());
        $tablesReady = false;
        $season = null;
    }

    if ($tablesReady && $season && (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST')) {
        $action = (string)($_POST['action'] ?? '');
        if (!$currentUser) {
            $msgErr = 'Vui lòng đăng nhập để thực hiện thao tác.';
        } elseif (!verify_csrf($_POST['csrf_token'] ?? null)) {
            $msgErr = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn. Vui lòng tải lại trang.';
        } else {
            $aid = (int)$currentUser['id'];
            $pid = !empty($currentUser['player']['id']) ? (int)$currentUser['player']['id'] : null;
            $sid = (int)$season['id'];
            $rlKey = $action === 'bp_unlock_vip' ? 'bp_unlock_vip' : ($action === 'bp_claim_all' ? 'bp_claim_all' : 'bp_claim');
            $rlMax = $action === 'bp_unlock_vip' ? 15 : 30;
            $rlWindow = 60;
            $rl = rate_limit_check($rlKey, (string)$aid, $rlMax, $rlWindow);
            if ($rl['blocked']) {
                $msgErr = 'Thao tác quá nhanh. Vui lòng thử lại sau ' . (int)$rl['retry_after'] . ' giây.';
            } else {
                if ($action === 'bp_claim') {
                    $targetLevel = (int)($_POST['level'] ?? 0);
                    $track = strtoupper(trim((string)($_POST['track'] ?? 'FREE')));
                    $maxLevel = max(1, (int)$season['max_level']);
                    if ($targetLevel < 1 || $targetLevel > $maxLevel || !in_array($track, ['FREE', 'VIP'], true)) {
                        $msgErr = 'Mốc phần thưởng không hợp lệ.';
                    } else {
                        try {
                            $pdo->beginTransaction();
                            $stProg = $pdo->prepare(
                                'SELECT `level`, `is_vip`, `player_id` FROM `bp_progress` ' .
                                'WHERE `season_id` = ? AND `account_id` = ? FOR UPDATE'
                            );
                            $stProg->execute([$sid, $aid]);
                            $pRow = $stProg->fetch(PDO::FETCH_ASSOC);
                            if (!$pRow) {
                                $pdo->rollBack();
                                $msgErr = 'Bạn chưa có tiến độ Hộ Chiếu mùa này. Hãy đăng nhập game hoặc điểm danh để nhận XP.';
                            } elseif ((int)$pRow['level'] < $targetLevel) {
                                $pdo->rollBack();
                                $msgErr = 'Bạn chưa đạt cấp ' . $targetLevel . ' để nhận mốc này.';
                            } elseif ($track === 'VIP' && (int)$pRow['is_vip'] !== 1) {
                                $pdo->rollBack();
                                $msgErr = 'Mốc này yêu cầu kích hoạt nhánh VIP.';
                            } else {
                                $stCfg = $pdo->prepare(
                                    'SELECT `label`, `item_id`, `qty`, `options_json`, ' .
                                    '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin` ' .
                                    'FROM `bp_reward_config` WHERE `season_id` = ? AND `level` = ? AND `track` = ? LIMIT 1'
                                );
                                $stCfg->execute([$sid, $targetLevel, $track]);
                                $cfg = $stCfg->fetch(PDO::FETCH_ASSOC);
                                if (!$cfg) {
                                    $pdo->rollBack();
                                    $msgErr = 'Chưa cấu hình phần thưởng cho mốc này.';
                                } else {
                                    $idemKey = 'BP:' . $sid . ':' . $aid . ':' . $targetLevel . ':' . $track;
                                    $insPid = $pid ?? (!empty($pRow['player_id']) ? (int)$pRow['player_id'] : null);
                                    $stLedger = $pdo->prepare(
                                        'INSERT INTO `bp_claim_ledger` ' .
                                        '(`season_id`, `account_id`, `player_id`, `level`, `track`, `source`, `status`, `idempotency_key`) ' .
                                        'VALUES (?, ?, ?, ?, ?, \'WEB\', \'PENDING_MAIL\', ?)'
                                    );
                                    $stLedger->execute([$sid, $aid, $insPid, $targetLevel, $track, $idemKey]);
                                    $ledgerId = (int)$pdo->lastInsertId();

                                    $title = 'Hộ Chiếu Lv.' . $targetLevel . ' (' . $track . '): ' . mb_substr((string)$cfg['label'], 0, 80, 'UTF-8');
                                    $stInbox = $pdo->prepare(
                                        'INSERT INTO `player_reward_inbox` ' .
                                        '(`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`, ' .
                                        '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`) ' .
                                        'VALUES (?, ?, \'BATTLE_PASS\', ?, ?, ?, ?, ?, ?, ?, ?, ?, \'PENDING\')'
                                    );
                                    $stInbox->execute([
                                        $aid,
                                        $insPid,
                                        'BP:' . $ledgerId,
                                        $title,
                                        (int)$cfg['item_id'],
                                        (int)$cfg['qty'],
                                        $cfg['options_json'] !== null ? (string)$cfg['options_json'] : null,
                                        (int)$cfg['reward_gold'],
                                        (int)$cfg['reward_gem'],
                                        (int)$cfg['reward_ruby'],
                                        (int)$cfg['reward_spin'],
                                    ]);
                                    $pdo->commit();
                                    rate_limit_hit($rlKey, (string)$aid, $rlWindow);
                                    $msgOk = 'Đã gửi thưởng mốc Lv.' . $targetLevel . ' (' . $track . ') vào Hộp Quà trong game!';
                                }
                            }
                        } catch (PDOException $e) {
                            if ($pdo->inTransaction()) {
                                $pdo->rollBack();
                            }
                            $sqlCode = (string)($e->errorInfo[1] ?? '');
                            if ($e->getCode() === '23000' || $sqlCode === '1062') {
                                $msgErr = 'Mốc phần thưởng này đã được nhận trước đó.';
                            } else {
                                error_log('[NROWEB BP CLAIM ERROR] ' . $e->getMessage());
                                $msgErr = 'Hệ thống đang bận, không thể nhận thưởng lúc này.';
                            }
                        } catch (Throwable $e) {
                            if ($pdo->inTransaction()) {
                                $pdo->rollBack();
                            }
                            error_log('[NROWEB BP CLAIM ERROR] ' . $e->getMessage());
                            $msgErr = 'Hệ thống đang bận, không thể nhận thưởng lúc này.';
                        }
                    }
                } elseif ($action === 'bp_claim_all') {
                    try {
                        $pdo->beginTransaction();
                        $stProg = $pdo->prepare(
                            'SELECT `level`, `is_vip`, `player_id` FROM `bp_progress` ' .
                            'WHERE `season_id` = ? AND `account_id` = ? FOR UPDATE'
                        );
                        $stProg->execute([$sid, $aid]);
                        $pRow = $stProg->fetch(PDO::FETCH_ASSOC);
                        if (!$pRow || (int)$pRow['level'] < 1) {
                            $pdo->rollBack();
                            $msgErr = 'Bạn chưa đạt mốc Hộ Chiếu nào để nhận thưởng.';
                        } else {
                            $curLvlClaim = (int)$pRow['level'];
                            $isVipClaim = (int)$pRow['is_vip'] === 1;
                            $insPid = $pid ?? (!empty($pRow['player_id']) ? (int)$pRow['player_id'] : null);

                            $stClaimed = $pdo->prepare(
                                'SELECT `level`, `track` FROM `bp_claim_ledger` WHERE `season_id` = ? AND `account_id` = ?'
                            );
                            $stClaimed->execute([$sid, $aid]);
                            $already = [];
                            foreach ($stClaimed->fetchAll(PDO::FETCH_ASSOC) ?: [] as $cr) {
                                $already[(int)$cr['level'] . ':' . (string)$cr['track']] = true;
                            }

                            $sqlCfg = 'SELECT `level`, `track`, `label`, `item_id`, `qty`, `options_json`, ' .
                                '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin` ' .
                                'FROM `bp_reward_config` WHERE `season_id` = ? AND `level` <= ? ' .
                                ($isVipClaim ? '' : 'AND `track` = \'FREE\' ') .
                                'ORDER BY `level` ASC, `track` ASC';
                            $stCfg = $pdo->prepare($sqlCfg);
                            $stCfg->execute([$sid, $curLvlClaim]);
                            $candidates = $stCfg->fetchAll(PDO::FETCH_ASSOC) ?: [];

                            $stLedger = $pdo->prepare(
                                'INSERT IGNORE INTO `bp_claim_ledger` ' .
                                '(`season_id`, `account_id`, `player_id`, `level`, `track`, `source`, `status`, `idempotency_key`) ' .
                                'VALUES (?, ?, ?, ?, ?, \'WEB\', \'PENDING_MAIL\', ?)'
                            );
                            $stInbox = $pdo->prepare(
                                'INSERT INTO `player_reward_inbox` ' .
                                '(`account_id`, `player_id`, `source`, `ref_key`, `title`, `item_id`, `qty`, `options_json`, ' .
                                '`reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `status`) ' .
                                'VALUES (?, ?, \'BATTLE_PASS\', ?, ?, ?, ?, ?, ?, ?, ?, ?, \'PENDING\')'
                            );

                            $claimedCount = 0;
                            foreach ($candidates as $cfg) {
                                $lvlC = (int)$cfg['level'];
                                $trC = (string)$cfg['track'];
                                if (isset($already[$lvlC . ':' . $trC])) {
                                    continue;
                                }
                                $idemKey = 'BP:' . $sid . ':' . $aid . ':' . $lvlC . ':' . $trC;
                                $stLedger->execute([$sid, $aid, $insPid, $lvlC, $trC, $idemKey]);
                                if ($stLedger->rowCount() !== 1) {
                                    continue;
                                }
                                $ledgerId = (int)$pdo->lastInsertId();
                                $title = 'Hộ Chiếu Lv.' . $lvlC . ' (' . $trC . '): ' . mb_substr((string)$cfg['label'], 0, 80, 'UTF-8');
                                $stInbox->execute([
                                    $aid,
                                    $insPid,
                                    'BP:' . $ledgerId,
                                    $title,
                                    (int)$cfg['item_id'],
                                    (int)$cfg['qty'],
                                    $cfg['options_json'] !== null ? (string)$cfg['options_json'] : null,
                                    (int)$cfg['reward_gold'],
                                    (int)$cfg['reward_gem'],
                                    (int)$cfg['reward_ruby'],
                                    (int)$cfg['reward_spin'],
                                ]);
                                $claimedCount++;
                            }
                            $pdo->commit();
                            if ($claimedCount > 0) {
                                rate_limit_hit($rlKey, (string)$aid, $rlWindow);
                                $msgOk = 'Đã gửi ' . $claimedCount . ' phần thưởng Hộ Chiếu vào Hộp Quà trong game!';
                            } else {
                                $msgErr = 'Không còn mốc nào đủ điều kiện chưa nhận.';
                            }
                        }
                    } catch (Throwable $e) {
                        if ($pdo->inTransaction()) {
                            $pdo->rollBack();
                        }
                        error_log('[NROWEB BP CLAIM ALL ERROR] ' . $e->getMessage());
                        $msgErr = 'Hệ thống đang bận, không thể nhận tất cả lúc này.';
                    }
                } elseif ($action === 'bp_unlock_vip') {
                    if ((int)($season['is_active'] ?? 0) !== 1) {
                        $msgErr = 'Mùa Hộ Chiếu này đã kết thúc, không thể mở khóa nhánh VIP.';
                    } else {
                        $vipPrice = max(1, (int)$season['vip_price_vnd']);
                        try {
                            $pdo->beginTransaction();
                            // Ensure progress row exists so FOR UPDATE locks a concrete row (prevents double-charge race)
                            $stEnsure = $pdo->prepare(
                                'INSERT IGNORE INTO `bp_progress` (`season_id`, `account_id`, `player_id`, `xp`, `level`, `is_vip`) ' .
                                'VALUES (?, ?, ?, 0, 0, 0)'
                            );
                            $stEnsure->execute([$sid, $aid, $pid]);

                            $stCheck = $pdo->prepare(
                                'SELECT `is_vip` FROM `bp_progress` WHERE `season_id` = ? AND `account_id` = ? FOR UPDATE'
                            );
                            $stCheck->execute([$sid, $aid]);
                            $existing = $stCheck->fetch(PDO::FETCH_ASSOC);
                            if (!$existing) {
                                $pdo->rollBack();
                                $msgErr = 'Không thể khởi tạo dữ liệu Hộ Chiếu lúc này, vui lòng thử lại sau.';
                            } elseif ((int)$existing['is_vip'] === 1) {
                                $pdo->rollBack();
                                $msgErr = 'Bạn đã kích hoạt nhánh VIP cho mùa này rồi.';
                            } else {
                                $stPay = $pdo->prepare(
                                    'UPDATE `account` SET `vnd` = `vnd` - ? WHERE `id` = ? AND `vnd` >= ?'
                                );
                                $stPay->execute([$vipPrice, $aid, $vipPrice]);
                                if ($stPay->rowCount() !== 1) {
                                    $pdo->rollBack();
                                    $msgErr = 'Số dư VNĐ không đủ (cần ' . format_vn_number($vipPrice) . 'đ).';
                                } else {
                                    $stUp = $pdo->prepare(
                                        'UPDATE `bp_progress` SET `is_vip` = 1, `vip_unlocked_at` = NOW(), `vip_unlock_source` = \'VND\' ' .
                                        'WHERE `season_id` = ? AND `account_id` = ? AND `is_vip` = 0'
                                    );
                                    $stUp->execute([$sid, $aid]);
                                    if ($stUp->rowCount() !== 1) {
                                        $pdo->rollBack();
                                        $msgErr = 'Bạn đã kích hoạt nhánh VIP cho mùa này rồi.';
                                    } else {
                                        $pdo->commit();
                                        rate_limit_hit($rlKey, (string)$aid, $rlWindow);
                                        $currentUser['vnd'] = max(0, (int)$currentUser['vnd'] - $vipPrice);
                                        $msgOk = 'Kích hoạt Hộ Chiếu VIP thành công! Bạn có thể nhận bù toàn bộ mốc VIP đã đạt.';
                                    }
                                }
                            }
                        } catch (Throwable $e) {
                            if ($pdo->inTransaction()) {
                                $pdo->rollBack();
                            }
                            error_log('[NROWEB BP UNLOCK ERROR] ' . $e->getMessage());
                            $msgErr = 'Không thể kích hoạt nhánh VIP lúc này.';
                        }
                    }
                }
            }
        }
        if ($msgOk !== '') {
            $_SESSION['_flash_bp'] = ['ok' => $msgOk, 'err' => ''];
            header('Location: ho-chieu.php');
            exit;
        }
    }

    if ($tablesReady && $season) {
        $sid = (int)$season['id'];
        try {
            $stCfgAll = $pdo->prepare(
                'SELECT `level`, `track`, `label`, `item_id`, `qty`, `reward_gold`, `reward_gem`, `reward_ruby`, `reward_spin`, `icon_id` ' .
                'FROM `bp_reward_config` WHERE `season_id` = ? ORDER BY `level` ASC, `track` ASC'
            );
            $stCfgAll->execute([$sid]);
            foreach ($stCfgAll->fetchAll(PDO::FETCH_ASSOC) ?: [] as $row) {
                $lvl = (int)$row['level'];
                $tr = (string)$row['track'];
                if (!isset($rewardsByLevel[$lvl])) {
                    $rewardsByLevel[$lvl] = ['FREE' => null, 'VIP' => null];
                }
                $rewardsByLevel[$lvl][$tr] = $row;
            }
        } catch (Throwable $e) {
            error_log('[NROWEB BP REWARDS ERROR] ' . $e->getMessage());
            $rewardsByLevel = [];
        }

        if ($currentUser) {
            $aid = (int)$currentUser['id'];
            try {
                $stProg = $pdo->prepare(
                    'SELECT `xp`, `level`, `is_vip`, `vip_unlocked_at`, `vip_unlock_source` ' .
                    'FROM `bp_progress` WHERE `season_id` = ? AND `account_id` = ? LIMIT 1'
                );
                $stProg->execute([$sid, $aid]);
                $progress = $stProg->fetch(PDO::FETCH_ASSOC) ?: [
                    'xp' => 0,
                    'level' => 0,
                    'is_vip' => 0,
                    'vip_unlocked_at' => null,
                    'vip_unlock_source' => null,
                ];
            } catch (Throwable $e) {
                $progress = ['xp' => 0, 'level' => 0, 'is_vip' => 0];
            }

            try {
                $stClaim = $pdo->prepare(
                    'SELECT `level`, `track`, `status` FROM `bp_claim_ledger` WHERE `season_id` = ? AND `account_id` = ?'
                );
                $stClaim->execute([$sid, $aid]);
                foreach ($stClaim->fetchAll(PDO::FETCH_ASSOC) ?: [] as $cr) {
                    $claimedMap[(int)$cr['level'] . ':' . (string)$cr['track']] = (string)$cr['status'];
                }
            } catch (Throwable $e) {
                $claimedMap = [];
            }

            try {
                $stMail = $pdo->prepare(
                    'SELECT COUNT(*) FROM `player_reward_inbox` WHERE `account_id` = ? AND `status` = \'PENDING\''
                );
                $stMail->execute([$aid]);
                $pendingInboxCount = (int)$stMail->fetchColumn();
            } catch (Throwable $e) {
                $pendingInboxCount = 0;
            }
        }
    }
}

$extraHeadHtml = <<<'HTML'
<style>
.bp-stats-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,175px),1fr));gap:12px;margin-bottom:16px}
.bp-stat-card{min-width:0;overflow-wrap:anywhere;background:#fffaf1;border:1px solid #dfc198;border-radius:var(--radius-md);padding:13px 15px;box-shadow:0 2px 10px -6px rgba(58,20,0,0.14)}
.bp-stat-label{font-size:11.5px;font-weight:700;color:var(--ink-muted);text-transform:uppercase;letter-spacing:.03em}
.bp-stat-val{font-family:var(--font-num);font-size:21px;font-weight:800;color:var(--wood-dark);margin-top:4px;overflow-wrap:anywhere}
.bp-coming-box{background:#fffaf1;border:1.5px dashed #d9b689;border-radius:var(--radius-lg);padding:26px 18px;text-align:center}
.bp-track-vip{background:rgba(217,119,6,0.06)}
.bp-lvl-pill{display:inline-flex;align-items:center;justify-content:center;min-width:44px;padding:3px 9px;border-radius:999px;background:#7c3b21;color:#fff8ea;font-family:var(--font-num);font-weight:700;font-size:12.5px}
.bp-lvl-pill.is-reached{background:var(--ok)}
.bp-reward-cell{display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap}
.bp-reward-meta{font-size:11.5px;color:var(--ink-muted);margin-top:2px}
.bp-badge-done{display:inline-block;padding:3px 9px;border-radius:999px;background:rgba(6,95,70,0.08);border:1px solid rgba(6,95,70,0.22);color:var(--ok);font-size:12px;font-weight:700}
.bp-badge-lock{display:inline-block;padding:3px 9px;border-radius:999px;background:rgba(86,29,0,0.06);border:1px solid rgba(86,29,0,0.1);color:var(--ink-muted);font-size:12px;font-weight:700}
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Hộ Chiếu Chiến Binh (Battle Pass 30 Ngày)</h1>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">
            <?= $featureEnabled && $season ? e((string)$season['code']) : 'Sắp ra mắt' ?>
          </span>
        </div>

        <div class="nro-panel-body">
          <?php if (!$featureEnabled): ?>
            <div class="bp-coming-box">
              <div style="font-size:20px;font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Tính năng sắp ra mắt</div>
              <p style="color:var(--ink-muted);max-width:620px;margin:0 auto 18px;">
                Hộ Chiếu Chiến Binh 30 ngày (Battle Pass Mùa 1) đang được hoàn thiện và sẽ mở khi Ban Quản Trị kích hoạt cờ sự kiện.
                Tất cả phần thưởng sẽ gửi qua Hộp Quà hợp nhất trong game để đảm bảo an toàn, không bao giờ mất đồ hay nhận trùng.
              </p>
              <div class="bp-stats-grid" style="max-width:760px;margin:0 auto;">
                <div class="bp-stat-card">
                  <div class="bp-stat-label">Thời lượng mùa</div>
                  <div class="bp-stat-val">30 ngày</div>
                </div>
                <div class="bp-stat-card">
                  <div class="bp-stat-label">Số mốc thưởng</div>
                  <div class="bp-stat-val">30 cấp</div>
                </div>
                <div class="bp-stat-card">
                  <div class="bp-stat-label">Nhánh thưởng</div>
                  <div class="bp-stat-val">FREE &amp; VIP</div>
                </div>
              </div>
              <div style="margin-top:18px;">
                <a class="btn btn-gold" href="trang-chu.php">Quay lại Trang Chủ</a>
              </div>
            </div>
          <?php elseif (!$tablesReady || !$season): ?>
            <div class="bp-coming-box">
              <div style="font-size:18px;font-weight:800;color:var(--wood-dark);margin-bottom:6px;">Dữ liệu mùa giải chưa sẵn sàng</div>
              <p style="color:var(--ink-muted);">Hiện chưa có mùa Hộ Chiếu nào đang mở hoặc cơ sở dữ liệu chưa được cập nhật. Vui lòng quay lại sau.</p>
            </div>
          <?php else: ?>
            <?php if ($msgOk !== ''): ?>
              <div class="alert alert-ok"><?= e($msgOk) ?></div>
            <?php endif; ?>
            <?php if ($msgErr !== ''): ?>
              <div class="alert alert-err"><?= e($msgErr) ?></div>
            <?php endif; ?>

            <?php
              $maxLvl = max(1, (int)$season['max_level']);
              $xpPerLvl = max(1, (int)$season['xp_per_level']);
              $curXp = $progress ? (int)$progress['xp'] : 0;
              $curLvl = $progress ? (int)$progress['level'] : 0;
              $isVip = $progress && (int)$progress['is_vip'] === 1;
              $seasonIsActive = ((int)($season['is_active'] ?? 0) === 1);
              $xpInLvl = $curLvl >= $maxLvl ? $xpPerLvl : ($curXp % $xpPerLvl);
              $pctLvl = min(100, max(0, (int)round(($xpInLvl / $xpPerLvl) * 100)));
              $claimableCount = 0;
              if ($currentUser && !empty($rewardsByLevel)) {
                  for ($cl = 1; $cl <= min($curLvl, $maxLvl); $cl++) {
                      if (!empty($rewardsByLevel[$cl]['FREE']) && !isset($claimedMap[$cl . ':FREE'])) {
                          $claimableCount++;
                      }
                      if ($isVip && !empty($rewardsByLevel[$cl]['VIP']) && !isset($claimedMap[$cl . ':VIP'])) {
                          $claimableCount++;
                      }
                  }
              }
            ?>

            <div class="bp-stats-grid">
              <div class="bp-stat-card">
                <div class="bp-stat-label">Mùa hiện tại</div>
                <div style="font-weight:800;color:var(--wood-dark);margin-top:4px;"><?= e((string)$season['name']) ?></div>
                <div class="bp-reward-meta"><?= e((string)$season['start_at']) ?> → <?= e((string)$season['end_at']) ?></div>
              </div>
              <div class="bp-stat-card">
                <div class="bp-stat-label">Cấp Hộ Chiếu</div>
                <div class="bp-stat-val">Lv.<?= $curLvl ?> / <?= $maxLvl ?></div>
                <div class="power-bar-track" style="margin-top:6px;"><div class="power-bar-fill" style="width:<?= $pctLvl ?>%;"></div></div>
                <div class="bp-reward-meta num"><?= format_vn_number($curXp) ?> XP · <?= format_vn_number($xpInLvl) ?> / <?= format_vn_number($xpPerLvl) ?></div>
              </div>
              <div class="bp-stat-card">
                <div class="bp-stat-label">Trạng thái VIP</div>
                <div class="bp-stat-val" style="color:<?= $isVip ? 'var(--ok)' : 'var(--ink-muted)' ?>;"><?= $isVip ? 'ĐÃ MỞ VIP' : 'NHÁNH FREE' ?></div>
                <?php if ($currentUser && !$isVip && $seasonIsActive): ?>
                  <form method="post" action="ho-chieu.php" style="margin-top:8px;">
                    <?= csrf_field() ?>
                    <input type="hidden" name="action" value="bp_unlock_vip">
                    <button type="submit" class="btn btn-sm btn-primary">Mở VIP (<?= format_vn_number((int)$season['vip_price_vnd']) ?>đ)</button>
                  </form>
                <?php elseif ($currentUser && !$isVip && !$seasonIsActive): ?>
                  <div class="bp-reward-meta">Mùa giải đã kết thúc</div>
                <?php elseif (!$currentUser): ?>
                  <div class="bp-reward-meta"><a href="dang-nhap.php?redirect=ho-chieu.php">Đăng nhập</a> để xem tiến độ</div>
                <?php else: ?>
                  <div class="bp-reward-meta">Nhận bù toàn bộ mốc VIP đã đạt</div>
                <?php endif; ?>
              </div>
              <div class="bp-stat-card">
                <div class="bp-stat-label">Hộp Quà Chờ Nhận</div>
                <div class="bp-stat-val"><?= format_vn_number($pendingInboxCount) ?></div>
                <div class="bp-reward-meta">Vào game mở NPC Thư / Hộp Quà</div>
                <?php if ($currentUser && $claimableCount > 0): ?>
                  <form method="post" action="ho-chieu.php" style="margin-top:8px;">
                    <?= csrf_field() ?>
                    <input type="hidden" name="action" value="bp_claim_all">
                    <button type="submit" class="btn btn-sm btn-gold">Nhận tất cả (<?= $claimableCount ?>)</button>
                  </form>
                <?php endif; ?>
              </div>
            </div>

            <div class="nro-table-wrap">
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:82px;">Mốc</th>
                    <th>Nhánh Miễn Phí (FREE)</th>
                    <th class="bp-track-vip">Nhánh VIP (Vé #<?= (int)$season['vip_ticket_item_id'] ?> / VNĐ)</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rewardsByLevel)): ?>
                    <tr><td colspan="3" class="empty-cell">Chưa có cấu hình phần thưởng cho mùa này.</td></tr>
                  <?php else: ?>
                    <?php for ($lvl = 1; $lvl <= $maxLvl; $lvl++): ?>
                      <?php
                        $freeRow = $rewardsByLevel[$lvl]['FREE'] ?? null;
                        $vipRow = $rewardsByLevel[$lvl]['VIP'] ?? null;
                        $reached = $currentUser && $curLvl >= $lvl;
                        $freeKey = $lvl . ':FREE';
                        $vipKey = $lvl . ':VIP';
                        $freeClaimed = isset($claimedMap[$freeKey]);
                        $vipClaimed = isset($claimedMap[$vipKey]);
                      ?>
                      <tr>
                        <td>
                          <span class="bp-lvl-pill<?= $reached ? ' is-reached' : '' ?>">Lv.<?= $lvl ?></span>
                        </td>
                        <td>
                          <?php if ($freeRow): ?>
                            <div class="bp-reward-cell">
                              <div>
                                <strong><?= e((string)$freeRow['label']) ?></strong>
                                <?php if ((int)$freeRow['reward_gold'] > 0 || (int)$freeRow['reward_gem'] > 0 || (int)$freeRow['reward_ruby'] > 0 || (int)$freeRow['reward_spin'] > 0): ?>
                                  <div class="bp-reward-meta num">
                                    <?php
                                      $parts = [];
                                      if ((int)$freeRow['reward_gold'] > 0) $parts[] = format_vn_number((int)$freeRow['reward_gold']) . ' Vàng';
                                      if ((int)$freeRow['reward_gem'] > 0) $parts[] = format_vn_number((int)$freeRow['reward_gem']) . ' Ngọc';
                                      if ((int)$freeRow['reward_ruby'] > 0) $parts[] = format_vn_number((int)$freeRow['reward_ruby']) . ' Hồng ngọc';
                                      if ((int)$freeRow['reward_spin'] > 0) $parts[] = format_vn_number((int)$freeRow['reward_spin']) . ' Lượt quay';
                                      echo e(implode(' · ', $parts));
                                    ?>
                                  </div>
                                <?php endif; ?>
                              </div>
                              <div>
                                <?php if (!$currentUser): ?>
                                  <span class="bp-badge-lock">Đăng nhập</span>
                                <?php elseif ($freeClaimed): ?>
                                  <span class="bp-badge-done">Đã nhận</span>
                                <?php elseif ($reached): ?>
                                  <form method="post" action="ho-chieu.php" style="margin:0;">
                                    <?= csrf_field() ?>
                                    <input type="hidden" name="action" value="bp_claim">
                                    <input type="hidden" name="level" value="<?= $lvl ?>">
                                    <input type="hidden" name="track" value="FREE">
                                    <button type="submit" class="btn btn-sm btn-gold">Nhận</button>
                                  </form>
                                <?php else: ?>
                                  <span class="bp-badge-lock">Chưa đạt</span>
                                <?php endif; ?>
                              </div>
                            </div>
                          <?php else: ?>
                            <span style="color:var(--ink-muted);">—</span>
                          <?php endif; ?>
                        </td>
                        <td class="bp-track-vip">
                          <?php if ($vipRow): ?>
                            <div class="bp-reward-cell">
                              <div>
                                <strong><?= e((string)$vipRow['label']) ?></strong>
                                <?php if ((int)$vipRow['reward_gold'] > 0 || (int)$vipRow['reward_gem'] > 0 || (int)$vipRow['reward_ruby'] > 0 || (int)$vipRow['reward_spin'] > 0): ?>
                                  <div class="bp-reward-meta num">
                                    <?php
                                      $parts = [];
                                      if ((int)$vipRow['reward_gold'] > 0) $parts[] = format_vn_number((int)$vipRow['reward_gold']) . ' Vàng';
                                      if ((int)$vipRow['reward_gem'] > 0) $parts[] = format_vn_number((int)$vipRow['reward_gem']) . ' Ngọc';
                                      if ((int)$vipRow['reward_ruby'] > 0) $parts[] = format_vn_number((int)$vipRow['reward_ruby']) . ' Hồng ngọc';
                                      if ((int)$vipRow['reward_spin'] > 0) $parts[] = format_vn_number((int)$vipRow['reward_spin']) . ' Lượt quay';
                                      echo e(implode(' · ', $parts));
                                    ?>
                                  </div>
                                <?php endif; ?>
                              </div>
                              <div>
                                <?php if (!$currentUser): ?>
                                  <span class="bp-badge-lock">Đăng nhập</span>
                                <?php elseif ($vipClaimed): ?>
                                  <span class="bp-badge-done">Đã nhận</span>
                                <?php elseif (!$isVip): ?>
                                  <span class="bp-badge-lock">Cần VIP</span>
                                <?php elseif ($reached): ?>
                                  <form method="post" action="ho-chieu.php" style="margin:0;">
                                    <?= csrf_field() ?>
                                    <input type="hidden" name="action" value="bp_claim">
                                    <input type="hidden" name="level" value="<?= $lvl ?>">
                                    <input type="hidden" name="track" value="VIP">
                                    <button type="submit" class="btn btn-sm btn-primary">Nhận VIP</button>
                                  </form>
                                <?php else: ?>
                                  <span class="bp-badge-lock">Chưa đạt</span>
                                <?php endif; ?>
                              </div>
                            </div>
                          <?php else: ?>
                            <span style="color:var(--ink-muted);">—</span>
                          <?php endif; ?>
                        </td>
                      </tr>
                    <?php endfor; ?>
                  <?php endif; ?>
                </tbody>
              </table>
            </div>
          <?php endif; ?>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
