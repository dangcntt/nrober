<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Cổng Bang Hội - ' . SITE_TITLE;
$activeNav = 'clan';
$showHomeBanner = false;

$parseClanMembers = static function (?string $raw): array {
    if ($raw === null || trim($raw) === '') {
        return [];
    }
    $outer = json_decode($raw, true);
    if (!is_array($outer)) {
        return [];
    }
    $out = [];
    foreach ($outer as $entry) {
        $m = is_array($entry) ? $entry : (is_string($entry) ? json_decode($entry, true) : null);
        if (!is_array($m) || !isset($m['id'])) {
            continue;
        }
        $role = isset($m['role']) ? (int)$m['role'] : 2;
        $roleLabel = match ($role) {
            0 => 'Bang chủ',
            1 => 'Phó bang',
            default => 'Thành viên',
        };
        $out[] = [
            'id' => (int)$m['id'],
            'name' => (string)($m['name'] ?? ('Chiến binh #' . (int)$m['id'])),
            'role' => $role,
            'role_label' => $roleLabel,
            'power' => (int)($m['power'] ?? 0),
            'donate' => (int)($m['donate'] ?? 0),
            'clan_point' => (int)($m['clan_point'] ?? 0),
        ];
    }
    usort($out, static function (array $a, array $b): int {
        if ($a['role'] !== $b['role']) {
            return $a['role'] <=> $b['role'];
        }
        return $b['power'] <=> $a['power'];
    });
    return $out;
};

$parseBdkb = static function (?string $raw): array {
    $arr = json_decode((string)$raw, true);
    if (!is_array($arr)) {
        return ['level' => 0, 'time_ms' => 0];
    }
    return [
        'level' => (int)($arr[0] ?? 0),
        'time_ms' => (int)($arr[1] ?? 0),
    ];
};

$s6LoadFlags = static function (?PDO $db): array {
    if (!$db instanceof PDO) {
        return [];
    }
    try {
        if (function_exists('web_events_load_db_state')) {
            $evState = web_events_load_db_state($db);
            if (is_array($evState['events'] ?? null)) {
                return $evState['events'];
            }
        }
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

$s6Flags = $s6LoadFlags($pdo);
$isAdminViewer = is_array($currentUser ?? null) && ((int)($currentUser['is_admin'] ?? 0) === 1);
$adminOnlyLock = array_key_exists('FEATURE_NEW_FEATURES_ADMIN_ONLY', $s6Flags)
    ? $s6FlagOn($s6Flags, 'FEATURE_NEW_FEATURES_ADMIN_ONLY')
    : true;
$canAccessNew = (!$adminOnlyLock || $isAdminViewer);
$clanHubEnabled = $canAccessNew && $s6FlagOn($s6Flags, 'FEATURE_CLAN_HUB');
$clanWarEnabled = $canAccessNew && $s6FlagOn($s6Flags, 'FEATURE_CLAN_WAR');
$guildBossEnabled = $canAccessNew && $s6FlagOn($s6Flags, 'FEATURE_GUILD_BOSS');
$featureEnabled = $clanHubEnabled || $clanWarEnabled || $guildBossEnabled;

$q = trim((string)($_GET['q'] ?? ''));
$selectedClanId = isset($_GET['id']) ? (int)$_GET['id'] : 0;
$clans = [];
$selectedClan = null;
$flagNames = [];
$dbReady = true;

$guildBossWeekKey = '';
$guildBossCountdown = '';
$selectedClanBoss = null;
$guildBossTopRows = [];

$guildBossStages = [
    1 => ['name' => 'Vua Bạch Tuộc Biển Sâu', 'bars' => 1,  'bar_hp' => 1000000000],
    2 => ['name' => 'Sơn Vương Thần Thú',     'bars' => 2,  'bar_hp' => 1000000000],
    3 => ['name' => 'Gấu Tướng Thiết Pháo',   'bars' => 2,  'bar_hp' => 1500000000],
    4 => ['name' => 'Thánh Thành Cổ Hắc Ám',  'bars' => 3,  'bar_hp' => 1500000000],
    5 => ['name' => 'Bạo Chúa Hoàng Kim',     'bars' => 4,  'bar_hp' => 1500000000],
    6 => ['name' => 'Hợp Thể Bóng Đêm',       'bars' => 6,  'bar_hp' => 1750000000],
    7 => ['name' => 'Đại Ma Đế Hủy Diệt',     'bars' => 10, 'bar_hp' => 2000000000],
];

$buildGuildBossCard = static function (array $row) use ($guildBossStages): array {
    $stage = max(1, min(7, (int)($row['stage'] ?? 1)));
    $cfg = $guildBossStages[$stage];
    $phasesLeft = max(0, (int)($row['phases_left'] ?? 0));
    $curBarHp = max(0, min(2000000000, (int)($row['current_bar_hp'] ?? 0)));
    $totalDmg = max(0, (int)($row['total_dmg_dealt'] ?? 0));
    $allCleared = ($stage === 7 && $phasesLeft === 0 && $curBarHp === 0);
    $totalBars = (int)$cfg['bars'];
    $barHp = (int)$cfg['bar_hp'];
    $totalStageHp = $totalBars * $barHp;
    $remainingHp = $allCleared ? 0 : max(0, $curBarHp + $phasesLeft * $barHp);
    $remainingHp = min($totalStageHp, $remainingHp);
    $hpPct = $totalStageHp > 0 ? max(0.0, min(100.0, round(($remainingHp / $totalStageHp) * 100, 1))) : 0.0;
    $activeBarsLeft = $allCleared ? 0 : min($totalBars, $phasesLeft + ($curBarHp > 0 ? 1 : 0));

    return [
        'clan_id' => (int)($row['clan_id'] ?? 0),
        'clan_name' => (string)($row['clan_name'] ?? ''),
        'clan_tag' => (string)($row['clan_tag'] ?? ''),
        'stage' => $stage,
        'boss_name' => (string)$cfg['name'],
        'total_bars' => $totalBars,
        'active_bars_left' => $activeBarsLeft,
        'phases_left' => $phasesLeft,
        'current_bar_hp' => $curBarHp,
        'remaining_hp' => $remainingHp,
        'total_stage_hp' => $totalStageHp,
        'hp_pct' => $hpPct,
        'total_dmg' => $totalDmg,
        'all_cleared' => $allCleared,
    ];
};

if ($featureEnabled && $pdo instanceof PDO) {
    try {
        $stFlags = $pdo->query('SELECT `id`, `NAME` FROM `flag_bag`');
        if ($stFlags) {
            foreach ($stFlags->fetchAll(PDO::FETCH_ASSOC) ?: [] as $fr) {
                $flagNames[(int)$fr['id']] = (string)$fr['NAME'];
            }
        }
    } catch (Throwable $e) {
        $flagNames = [];
    }

    try {
        if ($selectedClanId > 0) {
            $stOne = $pdo->prepare(
                'SELECT `id`, `NAME`, `NAME_2`, `slogan`, `img_id`, `power_point`, ' .
                '`max_member`, `clan_point`, `LEVEL`, `members`, `create_time`, `thanhTichBDKB` ' .
                'FROM `clan` WHERE `id` = ? LIMIT 1'
            );
            $stOne->execute([$selectedClanId]);
            $row = $stOne->fetch(PDO::FETCH_ASSOC);
            if ($row) {
                $members = $parseClanMembers((string)$row['members']);
                $leaderName = '—';
                foreach ($members as $m) {
                    if ($m['role'] === 0) {
                        $leaderName = $m['name'];
                        break;
                    }
                }
                $selectedClan = [
                    'id' => (int)$row['id'],
                    'name' => (string)$row['NAME'],
                    'tag' => (string)$row['NAME_2'],
                    'slogan' => (string)$row['slogan'],
                    'img_id' => (int)$row['img_id'],
                    'flag_name' => $flagNames[(int)$row['img_id']] ?? ('Cờ #' . (int)$row['img_id']),
                    'power_point' => (int)$row['power_point'],
                    'clan_point' => (int)$row['clan_point'],
                    'level' => (int)$row['LEVEL'],
                    'max_member' => (int)$row['max_member'],
                    'create_time' => (string)$row['create_time'],
                    'bdkb' => $parseBdkb((string)$row['thanhTichBDKB']),
                    'leader_name' => $leaderName,
                    'members' => $members,
                ];
            }
        }

        if ($q !== '') {
            $stList = $pdo->prepare(
                'SELECT `id`, `NAME`, `NAME_2`, `slogan`, `img_id`, `power_point`, ' .
                '`max_member`, `clan_point`, `LEVEL`, `members`, `thanhTichBDKB` ' .
                'FROM `clan` WHERE `NAME` LIKE ? ESCAPE \'!\' OR `NAME_2` LIKE ? ESCAPE \'!\' ' .
                'ORDER BY `power_point` DESC, `LEVEL` DESC, `clan_point` DESC LIMIT 50'
            );
            $escapedQ = str_replace(['!', '%', '_'], ['!!', '!%', '!_'], $q);
            $like = '%' . $escapedQ . '%';
            $stList->execute([$like, $like]);
        } else {
            $stList = $pdo->query(
                'SELECT `id`, `NAME`, `NAME_2`, `slogan`, `img_id`, `power_point`, ' .
                '`max_member`, `clan_point`, `LEVEL`, `members`, `thanhTichBDKB` ' .
                'FROM `clan` ORDER BY `power_point` DESC, `LEVEL` DESC, `clan_point` DESC LIMIT 50'
            );
        }

        foreach (($stList ? $stList->fetchAll(PDO::FETCH_ASSOC) : []) as $r) {
            $members = $parseClanMembers((string)$r['members']);
            $leaderName = '—';
            foreach ($members as $m) {
                if ($m['role'] === 0) {
                    $leaderName = $m['name'];
                    break;
                }
            }
            $clans[] = [
                'id' => (int)$r['id'],
                'name' => (string)$r['NAME'],
                'tag' => (string)$r['NAME_2'],
                'slogan' => (string)$r['slogan'],
                'flag_name' => $flagNames[(int)$r['img_id']] ?? ('Cờ #' . (int)$r['img_id']),
                'power_point' => (int)$r['power_point'],
                'clan_point' => (int)$r['clan_point'],
                'level' => (int)$r['LEVEL'],
                'member_count' => count($members),
                'max_member' => (int)$r['max_member'],
                'leader_name' => $leaderName,
                'bdkb' => $parseBdkb((string)$r['thanhTichBDKB']),
            ];
        }
    } catch (Throwable $e) {
        error_log('[NROWEB CLAN HUB ERROR] ' . $e->getMessage());
        $dbReady = false;
        $clans = [];
        $selectedClan = null;
    }

    if ($dbReady && $guildBossEnabled) {
        try {
            $tz = new DateTimeZone('Asia/Ho_Chi_Minh');
            $nowDt = new DateTimeImmutable('now', $tz);
            $guildBossWeekKey = $nowDt->format('o-\WW');
            $daysToNextMon = 8 - (int)$nowDt->format('N');
            $nextResetDt = $nowDt->setTime(0, 0, 0)->modify('+' . $daysToNextMon . ' days');
            $secsLeft = max(0, $nextResetDt->getTimestamp() - $nowDt->getTimestamp());
            $cdDays = intdiv($secsLeft, 86400);
            $cdHours = intdiv($secsLeft % 86400, 3600);
            $cdMins = intdiv($secsLeft % 3600, 60);
            $guildBossCountdown = ($cdDays > 0 ? ($cdDays . ' ngày ') : '') . $cdHours . ' giờ ' . $cdMins . ' phút';

            $tblCheck = $pdo->query("SHOW TABLES LIKE 'clan_boss_state'");
            if ($tblCheck && $tblCheck->fetchColumn() !== false) {
                if ($selectedClan) {
                    $stBossOne = $pdo->prepare(
                        'SELECT `clan_id`, `stage`, `phases_left`, `current_bar_hp`, `total_dmg_dealt` ' .
                        'FROM `clan_boss_state` WHERE `clan_id` = ? AND `week_key` = ? LIMIT 1'
                    );
                    $stBossOne->execute([(int)$selectedClan['id'], $guildBossWeekKey]);
                    $bRow = $stBossOne->fetch(PDO::FETCH_ASSOC);
                    if ($bRow) {
                        $bRow['clan_name'] = $selectedClan['name'];
                        $bRow['clan_tag'] = $selectedClan['tag'];
                        $selectedClanBoss = $buildGuildBossCard($bRow);
                    }
                } else {
                    $stBossTop = $pdo->prepare(
                        'SELECT s.`clan_id`, s.`stage`, s.`phases_left`, s.`current_bar_hp`, s.`total_dmg_dealt`, ' .
                        'c.`NAME` AS `clan_name`, c.`NAME_2` AS `clan_tag` ' .
                        'FROM `clan_boss_state` s ' .
                        'INNER JOIN `clan` c ON c.`id` = s.`clan_id` ' .
                        'WHERE s.`week_key` = ? ' .
                        'ORDER BY s.`stage` DESC, s.`total_dmg_dealt` DESC LIMIT 5'
                    );
                    $stBossTop->execute([$guildBossWeekKey]);
                    foreach (($stBossTop->fetchAll(PDO::FETCH_ASSOC) ?: []) as $bRow) {
                        $guildBossTopRows[] = $buildGuildBossCard($bRow);
                    }
                }
            }
        } catch (Throwable $e) {
            error_log('[NROWEB GUILD BOSS SUMMARY ERROR] ' . $e->getMessage());
            $selectedClanBoss = null;
            $guildBossTopRows = [];
        }
    }
} elseif ($featureEnabled) {
    $dbReady = false;
}

$extraHeadHtml = <<<'HTML'
<style>
.ch-coming{background:#fffaf1;border:1.5px dashed #d9b689;border-radius:var(--radius-lg);padding:26px 18px;text-align:center}
.ch-search-row{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:14px}
.ch-search-input{flex:1;min-width:min(100%,210px);padding:9px 12px;border:1px solid #d9b689;border-radius:var(--radius-sm);background:#fffdf8;color:var(--ink);font-family:var(--font-body);font-size:14px}
.ch-meta-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,160px),1fr));gap:10px;margin:12px 0 16px}
.ch-meta-card{min-width:0;overflow-wrap:anywhere;background:#fffaf1;border:1px solid #dfc198;border-radius:var(--radius-md);padding:11px 13px}
.ch-meta-lbl{font-size:11.5px;font-weight:700;color:var(--ink-muted);text-transform:uppercase;letter-spacing:.02em}
.ch-meta-val{font-family:var(--font-num);font-size:17px;font-weight:800;color:var(--wood-dark);margin-top:3px;overflow-wrap:anywhere}
.ch-role-0{background:rgba(180,83,9,0.12);color:#78350f;border:1px solid rgba(180,83,9,0.22)}
.ch-role-1{background:rgba(217,119,6,0.09);color:#92400e;border:1px solid rgba(217,119,6,0.2)}
.gb-card{margin:12px 0 16px;padding:14px 16px;background:#fffaf1;border:1px solid #dfc198;border-radius:var(--radius-md);overflow-wrap:anywhere}
.gb-head{display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:8px}
.gb-title{font-size:15px;font-weight:800;color:#561d00}
.gb-meta{font-size:12.5px;color:var(--ink-muted);font-weight:600}
.gb-hp-wrap{position:relative;height:18px;border-radius:999px;background:#f0e2ce;border:1px solid #d9b689;overflow:hidden;margin:6px 0}
.gb-hp-fill{height:100%;background:linear-gradient(90deg,#c2410c,#dc2626);transition:width .25s ease}
.gb-hp-fill.is-cleared{background:linear-gradient(90deg,#047857,#10b981)}
.gb-hp-text{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-family:var(--font-num);font-size:11.5px;font-weight:800;color:#2b1100;text-shadow:0 1px 0 rgba(255,255,255,.75)}
.gb-stats{display:flex;flex-wrap:wrap;gap:12px;font-size:12.5px;color:var(--wood-dark);margin-top:4px}
.gb-row-list{display:grid;gap:8px;margin-top:8px}
.gb-row{min-width:0;overflow-wrap:anywhere;padding:10px 12px;background:#fffdf8;border:1px solid #e6cda8;border-radius:var(--radius-sm)}
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
      <?php if (!$featureEnabled): ?>
        <section class="nro-panel">
          <div class="nro-panel-head">
            <h1 class="nro-panel-title">Cổng Bang Hội - <?= e(SERVER_NAME) ?></h1>
            <span style="font-size:12.5px;color:#ffd480;font-weight:600;">Sắp ra mắt</span>
          </div>
          <div class="nro-panel-body">
            <div class="ch-coming">
              <div style="font-size:20px;font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Tính năng sắp ra mắt</div>
              <p style="color:var(--ink-muted);max-width:620px;margin:0 auto 18px;">
                Cổng Bang Hội, Bang Chiến và Boss Bang Hội hiện đang chờ Ban Quản Trị kích hoạt. Trong lúc chờ đợi, bạn có thể theo dõi bảng xếp hạng các chiến binh toàn máy chủ.
              </p>
              <a class="btn btn-gold" href="bang-xep-hang.php">Xem Bảng Xếp Hạng</a>
            </div>
          </div>
        </section>
      <?php else: ?>
      <?php if ($selectedClan): ?>
        <section class="nro-panel">
          <div class="nro-panel-head">
            <h1 class="nro-panel-title">[<?= e($selectedClan['tag']) ?>] <?= e($selectedClan['name']) ?></h1>
            <a class="nro-panel-link" href="bang-hoi.php">← Danh sách Bang Hội</a>
          </div>
          <div class="nro-panel-body">
            <?php if ($selectedClan['slogan'] !== ''): ?>
              <p style="font-style:italic;color:var(--ink-muted);margin-bottom:12px;">“<?= e($selectedClan['slogan']) ?>”</p>
            <?php endif; ?>

            <div class="ch-meta-grid">
              <div class="ch-meta-card">
                <div class="ch-meta-lbl">Bang chủ</div>
                <div style="font-weight:800;color:var(--wood-dark);margin-top:4px;"><?= e($selectedClan['leader_name']) ?></div>
              </div>
              <div class="ch-meta-card">
                <div class="ch-meta-lbl">Cấp độ / Điểm bang</div>
                <div class="ch-meta-val">Lv.<?= $selectedClan['level'] ?> · <?= format_vn_number($selectedClan['clan_point']) ?></div>
              </div>
              <div class="ch-meta-card">
                <div class="ch-meta-lbl">Thành viên</div>
                <div class="ch-meta-val"><?= count($selectedClan['members']) ?> / <?= $selectedClan['max_member'] ?></div>
              </div>
              <div class="ch-meta-card">
                <div class="ch-meta-lbl">Sức mạnh Bang</div>
                <div class="ch-meta-val"><?= format_vn_number($selectedClan['power_point']) ?></div>
              </div>
              <div class="ch-meta-card">
                <div class="ch-meta-lbl">Kỷ lục BDKB</div>
                <div class="ch-meta-val">Cấp <?= (int)$selectedClan['bdkb']['level'] ?></div>
              </div>
              <div class="ch-meta-card">
                <div class="ch-meta-lbl">Biểu tượng cờ</div>
                <div style="font-weight:700;color:var(--wood-dark);margin-top:4px;"><?= e($selectedClan['flag_name']) ?></div>
              </div>
            </div>

            <?php if ($guildBossEnabled && $selectedClanBoss): ?>
              <div class="gb-card" aria-label="Tiến độ Boss Bang Hội tuần này">
                <div class="gb-head">
                  <div class="gb-title">Boss Bang Hội Tuần <?= e($guildBossWeekKey) ?> · Tầng <?= (int)$selectedClanBoss['stage'] ?>/7: <?= e($selectedClanBoss['boss_name']) ?></div>
                  <div class="gb-meta">Reset sau: <strong><?= e($guildBossCountdown) ?></strong></div>
                </div>
                <div class="gb-hp-wrap" role="progressbar" aria-valuenow="<?= e((string)$selectedClanBoss['hp_pct']) ?>" aria-valuemin="0" aria-valuemax="100">
                  <div class="gb-hp-fill<?= $selectedClanBoss['all_cleared'] ? ' is-cleared' : '' ?>" style="width:<?= e((string)($selectedClanBoss['all_cleared'] ? 100 : $selectedClanBoss['hp_pct'])) ?>%"></div>
                  <div class="gb-hp-text">
                    <?php if ($selectedClanBoss['all_cleared']): ?>
                      Đã hạ gục toàn bộ 7 tầng!
                    <?php else: ?>
                      HP còn lại: <?= e(format_vn_number($selectedClanBoss['remaining_hp'])) ?> / <?= e(format_vn_number($selectedClanBoss['total_stage_hp'])) ?> (<?= e((string)$selectedClanBoss['hp_pct']) ?>%)
                    <?php endif; ?>
                  </div>
                </div>
                <div class="gb-stats">
                  <span>Thanh máu còn lại: <strong><?= (int)$selectedClanBoss['active_bars_left'] ?> / <?= (int)$selectedClanBoss['total_bars'] ?></strong></span>
                  <span>Tổng sát thương tuần: <strong><?= e(format_vn_number($selectedClanBoss['total_dmg'])) ?></strong></span>
                  <?php if (!$selectedClanBoss['all_cleared']): ?>
                    <span>Thanh hiện tại: <strong><?= e(format_vn_number($selectedClanBoss['current_bar_hp'])) ?></strong></span>
                  <?php endif; ?>
                </div>
              </div>
            <?php endif; ?>

            <h2 style="margin:8px 0 10px;color:#561d00;font-size:15.5px;">Danh Sách Thành Viên (<?= count($selectedClan['members']) ?>)</h2>
            <div class="nro-table-wrap">
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:60px;">#</th>
                    <th>Nhân vật</th>
                    <th>Vai trò</th>
                    <th class="col-num">Sức mạnh</th>
                    <th class="col-num">Cống hiến đậu</th>
                    <th class="col-num">Điểm bang</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($selectedClan['members'])): ?>
                    <tr><td colspan="6" class="empty-cell">Chưa có thành viên nào trong bang.</td></tr>
                  <?php else: ?>
                    <?php foreach ($selectedClan['members'] as $i => $m): ?>
                      <tr>
                        <td class="col-num"><?= $i + 1 ?></td>
                        <td><strong><?= e($m['name']) ?></strong></td>
                        <td>
                          <span class="rank-badge<?= $m['role'] === 0 ? ' ch-role-0' : ($m['role'] === 1 ? ' ch-role-1' : '') ?>">
                            <?= e($m['role_label']) ?>
                          </span>
                        </td>
                        <td class="col-num"><?= e(format_power_short($m['power'])) ?></td>
                        <td class="col-num"><?= format_vn_number($m['donate']) ?></td>
                        <td class="col-num"><?= format_vn_number($m['clan_point']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>
            </div>
          </div>
        </section>
      <?php endif; ?>

      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Cổng Bang Hội - <?= e(SERVER_NAME) ?></h1>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">Xếp hạng công khai</span>
        </div>

        <div class="nro-panel-body">
          <?php if (!$dbReady): ?>
            <div class="alert alert-err">Dữ liệu Bang Hội tạm thời chưa sẵn sàng. Vui lòng thử lại sau.</div>
          <?php endif; ?>

          <form class="ch-search-row" method="get" action="bang-hoi.php">
            <input class="ch-search-input" type="text" name="q" value="<?= e($q) ?>" placeholder="Tìm theo tên hoặc ký hiệu bang hội..." maxlength="40">
            <button type="submit" class="btn btn-gold">Tìm kiếm</button>
            <?php if ($q !== ''): ?>
              <a class="btn btn-outline" href="bang-hoi.php">Xóa lọc</a>
            <?php endif; ?>
          </form>

          <?php if ($q === '' && !$selectedClan && !empty($clans)): ?>
            <div class="podium-grid" aria-label="Top 3 Bang Hội">
              <?php foreach (array_slice($clans, 0, 3) as $idx => $top): $rNum = $idx + 1; ?>
                <div class="podium-card is-rank-<?= $rNum ?>">
                  <?= nro_dragon_badge($rNum) ?>
                  <div class="podium-name"><a href="bang-hoi.php?id=<?= (int)$top['id'] ?>"><?= e($top['name']) ?></a></div>
                  <div class="podium-sub">Lv.<?= (int)$top['level'] ?> · <?= (int)$top['member_count'] ?>/<?= (int)$top['max_member'] ?> TV · <?= e($top['leader_name']) ?></div>
                  <div class="podium-score"><?= format_vn_number($top['power_point']) ?></div>
                </div>
              <?php endforeach; ?>
            </div>
          <?php endif; ?>

          <?php if ($guildBossEnabled && !$selectedClan && !empty($guildBossTopRows)): ?>
            <div class="gb-card" aria-label="Tổng quan Boss Bang Hội tuần này">
              <div class="gb-head">
                <div class="gb-title">Boss Bang Hội Tuần <?= e($guildBossWeekKey) ?></div>
                <div class="gb-meta">Reset sau: <strong><?= e($guildBossCountdown) ?></strong></div>
              </div>
              <div class="gb-row-list">
                <?php foreach ($guildBossTopRows as $gb): ?>
                  <div class="gb-row">
                    <div class="gb-head" style="margin-bottom:4px;">
                      <span>
                        <a href="bang-hoi.php?id=<?= (int)$gb['clan_id'] ?>"><strong><?= e($gb['clan_name']) ?></strong></a>
                        <?php if ($gb['clan_tag'] !== ''): ?>
                          <span style="color:var(--ink-muted);font-size:12px;">[<?= e($gb['clan_tag']) ?>]</span>
                        <?php endif; ?>
                      </span>
                      <span class="gb-meta">
                        Tầng <?= (int)$gb['stage'] ?>/7 · <?= e($gb['boss_name']) ?> ·
                        <?php if ($gb['all_cleared']): ?>
                          <strong>Hoàn thành</strong>
                        <?php else: ?>
                          Còn <strong><?= (int)$gb['active_bars_left'] ?>/<?= (int)$gb['total_bars'] ?></strong> thanh
                        <?php endif; ?>
                      </span>
                    </div>
                    <div class="gb-hp-wrap" style="height:14px;margin:4px 0;">
                      <div class="gb-hp-fill<?= $gb['all_cleared'] ? ' is-cleared' : '' ?>" style="width:<?= e((string)($gb['all_cleared'] ? 100 : $gb['hp_pct'])) ?>%"></div>
                      <div class="gb-hp-text" style="font-size:10.5px;">
                        <?= $gb['all_cleared'] ? 'Đã hạ gục' : (e((string)$gb['hp_pct']) . '% HP · ' . e(format_vn_number($gb['remaining_hp']))) ?>
                      </div>
                    </div>
                    <div class="gb-meta">Tổng sát thương: <strong><?= e(format_vn_number($gb['total_dmg'])) ?></strong></div>
                  </div>
                <?php endforeach; ?>
              </div>
            </div>
          <?php endif; ?>

          <div class="nro-table-wrap">
            <table class="nro-table">
              <thead>
                <tr>
                  <th style="width:68px;">Hạng</th>
                  <th>Bang hội</th>
                  <th>Bang chủ</th>
                  <th class="col-num">Cấp độ</th>
                  <th class="col-num">Thành viên</th>
                  <th class="col-num">BDKB</th>
                  <th class="col-num">Sức mạnh</th>
                </tr>
              </thead>
              <tbody>
                <?php if (empty($clans)): ?>
                  <tr><td colspan="7" class="empty-cell">Chưa có dữ liệu bang hội phù hợp.</td></tr>
                <?php else: ?>
                  <?php foreach ($clans as $idx => $c): ?>
                    <tr>
                      <td><?= nro_dragon_badge($idx + 1) ?></td>
                      <td>
                        <a href="bang-hoi.php?id=<?= (int)$c['id'] ?>"><strong><?= e($c['name']) ?></strong></a>
                        <?php if ($c['tag'] !== ''): ?>
                          <span style="color:var(--ink-muted);font-size:12px;">[<?= e($c['tag']) ?>]</span>
                        <?php endif; ?>
                      </td>
                      <td><?= e($c['leader_name']) ?></td>
                      <td class="col-num">Lv.<?= (int)$c['level'] ?></td>
                      <td class="col-num"><?= (int)$c['member_count'] ?> / <?= (int)$c['max_member'] ?></td>
                      <td class="col-num">Cấp <?= (int)$c['bdkb']['level'] ?></td>
                      <td class="col-num"><strong><?= format_vn_number($c['power_point']) ?></strong></td>
                    </tr>
                  <?php endforeach; ?>
                <?php endif; ?>
              </tbody>
            </table>
          </div>
        </div>
      </section>
      <?php endif; ?>
<?php
require __DIR__ . '/includes/portal_footer.php';
