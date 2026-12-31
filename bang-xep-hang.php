<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Bảng Xếp Hạng - ' . SITE_TITLE;
$activeNav = 'ranking';
$showHomeBanner = false;

$validTabs = ['power', 'super_rank', 'boss_endgame', 'nap', 'maydam', 'whis', 'sukien', 'clan'];
$tab = (string)($_GET['tab'] ?? 'power');
if (!in_array($tab, $validTabs, true)) {
    $tab = 'power';
}

$genderFilter = null;
if (isset($_GET['gender']) && in_array($_GET['gender'], ['0', '1', '2'], true)) {
    $genderFilter = (int)$_GET['gender'];
}

$rows = [];
$recentBossDrops = [];
if ($pdo) {
    if ($tab === 'boss_endgame') {
        try {
            $excl = rankings_exclude_admin_test_sql('a');
            $rows = $pdo->query(
                "SELECT bel.player_id, MAX(bel.player_name) AS name, COUNT(*) AS kills, " .
                "SUM(bel.rare_drop <> '') AS rare_count, MAX(bel.killed_at) AS last_kill " .
                "FROM boss_endgame_logs bel " .
                "LEFT JOIN player p ON p.id = bel.player_id " .
                "LEFT JOIN account a ON a.id = p.account_id " .
                "WHERE {$excl} " .
                "GROUP BY bel.player_id " .
                "ORDER BY kills DESC, rare_count DESC, last_kill DESC LIMIT 50"
            )->fetchAll(PDO::FETCH_ASSOC) ?: [];
            $recentBossDrops = $pdo->query(
                "SELECT bel.player_name, bel.boss_name, bel.map_id, bel.rare_drop, bel.killed_at " .
                "FROM boss_endgame_logs bel " .
                "LEFT JOIN player p ON p.id = bel.player_id " .
                "LEFT JOIN account a ON a.id = p.account_id " .
                "WHERE bel.rare_drop <> '' AND {$excl} " .
                "ORDER BY bel.id DESC LIMIT 20"
            )->fetchAll(PDO::FETCH_ASSOC) ?: [];
        } catch (Throwable $e) {
            $rows = [];
            $recentBossDrops = [];
        }
    } else {
        $rows = match ($tab) {
            'power' => get_top_power($pdo, 50, $genderFilter),
            'super_rank' => get_top_super_rank($pdo, 50),
            'nap' => get_top_nap($pdo, 50),
            'maydam' => get_top_maydam($pdo, 50),
            'whis' => get_top_whis($pdo, 50),
            'sukien' => get_top_sukien($pdo, 50),
            'clan' => get_top_clan($pdo, 50),
        };
    }
}

$maxPower = ($tab === 'power' && !empty($rows)) ? max(1, (int)$rows[0]['power']) : 1;

$podiumItems = [];
foreach (array_slice($rows, 0, 3) as $idx => $r) {
    $rankNum = $tab === 'super_rank' ? (int)$r['rank'] : ($idx + 1);
    $podiumItems[] = match ($tab) {
        'power' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => gender_label((int)$r['gender']) . ($r['clan_name'] !== '' ? ' · ' . $r['clan_name'] : ''),
            'score' => format_power_short($r['power']),
        ],
        'super_rank' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => format_vn_number($r['win']) . ' thắng · ' . format_vn_number($r['lose']) . ' thua',
            'score' => 'Hạng #' . $rankNum,
        ],
        'boss_endgame' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => format_vn_number($r['rare_count']) . ' lần rơi đồ hiếm',
            'score' => format_vn_number($r['kills']) . ' lần hạ',
        ],
        'nap' => [
            'rank' => $rankNum,
            'name' => (string)$r['display_name'],
            'sub' => 'VIP ' . (int)$r['vip'],
            'score' => format_vn_number($r['tongnap']) . 'đ',
        ],
        'maydam' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => gender_label((int)$r['gender']),
            'score' => format_vn_number($r['point_maydam']) . ' điểm',
        ],
        'whis' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => gender_label((int)$r['gender']),
            'score' => 'Cấp ' . format_vn_number($r['thachdauwhis']),
        ],
        'sukien' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => gender_label((int)$r['gender']),
            'score' => format_vn_number($r['point_sukien']) . ' điểm',
        ],
        'clan' => [
            'rank' => $rankNum,
            'name' => (string)$r['name'],
            'sub' => 'Lv.' . (int)$r['level'] . ' · ' . (int)$r['member_count'] . '/' . (int)$r['max_member'] . ' TV',
            'score' => format_vn_number($r['power_point']),
        ],
    };
}

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">
            <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M8 21h8"></path><path d="M12 17v4"></path>
              <path d="M7 4h10v5a5 5 0 0 1-10 0V4z"></path>
            </svg>
            Bảng Xếp Hạng Thực Tế - <?= e(SERVER_NAME) ?>
          </h1>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">Cập nhật trực tiếp từ DB</span>
        </div>

        <div class="nro-panel-body">
          <?php if (!$serverStats['db_ok']): ?>
            <div class="alert alert-err">Không thể kết nối cơ sở dữ liệu <strong style="background:rgba(180,83,9,0.08);color:#92400e;padding:1px 6px;border-radius:4px;"><?= e(DB_NAME) ?></strong>. Vui lòng bật MySQL và kiểm tra cấu hình.</div>
          <?php endif; ?>

          <div class="tab-bar" role="tablist" aria-label="Loại bảng xếp hạng">
            <a class="tab-link<?= $tab === 'power' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'power' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=power">Sức Mạnh</a>
            <a class="tab-link<?= $tab === 'super_rank' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'super_rank' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=super_rank">Siêu Hạng</a>
            <a class="tab-link<?= $tab === 'boss_endgame' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'boss_endgame' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=boss_endgame">Siêu Boss Endgame</a>
            <a class="tab-link<?= $tab === 'nap' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'nap' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=nap">Top Nạp</a>
            <a class="tab-link<?= $tab === 'maydam' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'maydam' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=maydam">Máy Đấm</a>
            <a class="tab-link<?= $tab === 'whis' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'whis' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=whis">Thách Đấu Whis</a>
            <a class="tab-link<?= $tab === 'sukien' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'sukien' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=sukien">Sự Kiện</a>
            <a class="tab-link<?= $tab === 'clan' ? ' is-active' : '' ?>" role="tab" aria-selected="<?= $tab === 'clan' ? 'true' : 'false' ?>" href="bang-xep-hang.php?tab=clan">Bang Hội</a>
          </div>

          <?php if ($tab === 'power'): ?>
            <div class="tab-bar tab-bar-sub" aria-label="Lọc theo hành tinh">
              <a class="tab-link<?= $genderFilter === null ? ' is-active' : '' ?>" href="bang-xep-hang.php?tab=power">Tất cả hành tinh</a>
              <a class="tab-link<?= $genderFilter === 0 ? ' is-active' : '' ?>" href="bang-xep-hang.php?tab=power&amp;gender=0">Trái Đất</a>
              <a class="tab-link<?= $genderFilter === 1 ? ' is-active' : '' ?>" href="bang-xep-hang.php?tab=power&amp;gender=1">Namếc</a>
              <a class="tab-link<?= $genderFilter === 2 ? ' is-active' : '' ?>" href="bang-xep-hang.php?tab=power&amp;gender=2">Xayda</a>
            </div>
          <?php endif; ?>

          <?php if (!empty($podiumItems)): ?>
            <div class="podium-grid" aria-label="Top 3 nổi bật">
              <?php foreach ($podiumItems as $pItem): ?>
                <div class="podium-card is-rank-<?= (int)$pItem['rank'] <= 3 ? (int)$pItem['rank'] : 3 ?>">
                  <?= nro_dragon_badge((int)$pItem['rank']) ?>
                  <div class="podium-name"><?= e($pItem['name']) ?></div>
                  <div class="podium-sub"><?= e($pItem['sub']) ?></div>
                  <div class="podium-score"><?= e($pItem['score']) ?></div>
                </div>
              <?php endforeach; ?>
            </div>
          <?php endif; ?>

          <div class="nro-table-wrap">
            <?php if ($tab === 'power'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th>Bang hội</th>
                    <th class="col-num" style="width:190px;">Sức mạnh</th>
                    <th class="col-num">Tiềm năng</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="6" class="empty-cell">Chưa có dữ liệu nhân vật.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; $pct = min(100, max(8, round(((int)$r['power'] / $maxPower) * 100))); ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><span class="planet-pill <?= e(nro_planet_class((int)$r['gender'])) ?>"><?= e(gender_label($r['gender'])) ?></span></td>
                        <td><?= $r['clan_name'] !== '' ? e($r['clan_name']) : '—' ?></td>
                        <td class="col-num">
                          <strong><?= e(format_power_short($r['power'])) ?></strong>
                          <span style="color:var(--ink-muted);font-size:11.5px;">(<?= format_vn_number($r['power']) ?>)</span>
                          <div class="power-bar-track"><div class="power-bar-fill" style="width:<?= $pct ?>%;"></div></div>
                        </td>
                        <td class="col-num"><?= e(format_power_short($r['tiem_nang'])) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'super_rank'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Tên chiến binh</th>
                    <th class="col-num">Thắng</th>
                    <th class="col-num">Thua</th>
                    <th class="col-num">HP</th>
                    <th class="col-num">Sức đánh</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="6" class="empty-cell">Chưa có dữ liệu Siêu Hạng.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $r): ?>
                      <tr>
                        <td><?= nro_dragon_badge((int)$r['rank']) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td class="col-num"><?= format_vn_number($r['win']) ?></td>
                        <td class="col-num"><?= format_vn_number($r['lose']) ?></td>
                        <td class="col-num"><?= format_vn_number($r['hp']) ?></td>
                        <td class="col-num"><?= format_vn_number($r['dame']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'nap'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Chiến binh</th>
                    <th>VIP</th>
                    <th class="col-num">Tổng nạp</th>
                    <th class="col-num">VNĐ</th>
                    <th class="col-num">Thỏi vàng</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="6" class="empty-cell">Chưa có dữ liệu Top Nạp.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['display_name']) ?></strong></td>
                        <td><span class="rank-badge" style="background:rgba(180,83,9,0.1);color:#92400e;border:1px solid rgba(180,83,9,0.2);font-weight:700;">VIP <?= (int)$r['vip'] ?></span></td>
                        <td class="col-num"><strong><?= format_vn_number($r['tongnap']) ?></strong></td>
                        <td class="col-num"><?= format_vn_number($r['vnd']) ?></td>
                        <td class="col-num"><?= format_vn_number($r['thoi_vang']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'maydam'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th class="col-num">Điểm máy đấm</th>
                    <th class="col-num">Tổng sát thương</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5" class="empty-cell">Chưa có dữ liệu Máy Đấm.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><span class="planet-pill <?= e(nro_planet_class((int)$r['gender'])) ?>"><?= e(gender_label((int)$r['gender'])) ?></span></td>
                        <td class="col-num"><strong><?= format_vn_number($r['point_maydam']) ?></strong></td>
                        <td class="col-num"><?= format_vn_number($r['total_damage_maydam']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'whis'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th class="col-num">Cấp Thách Đấu Whis</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="4" class="empty-cell">Chưa có dữ liệu Thách Đấu Whis.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><span class="planet-pill <?= e(nro_planet_class((int)$r['gender'])) ?>"><?= e(gender_label((int)$r['gender'])) ?></span></td>
                        <td class="col-num"><strong>Cấp <?= format_vn_number($r['thachdauwhis']) ?></strong></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'sukien'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th class="col-num">Điểm Sự Kiện</th>
                    <th class="col-num">SK1 / SK2</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5" class="empty-cell">Chưa có dữ liệu Sự Kiện.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><span class="planet-pill <?= e(nro_planet_class((int)$r['gender'])) ?>"><?= e(gender_label((int)$r['gender'])) ?></span></td>
                        <td class="col-num"><strong><?= format_vn_number($r['point_sukien']) ?></strong></td>
                        <td class="col-num"><?= format_vn_number($r['point_sukien1']) ?> / <?= format_vn_number($r['point_sukien2']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'boss_endgame'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Thợ săn Boss</th>
                    <th class="col-num">Số lần hạ Siêu Boss</th>
                    <th class="col-num">Số lần rơi đồ hiếm</th>
                    <th>Lần hạ gần nhất</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5" class="empty-cell">Chưa có lịch sử hạ Siêu Boss Endgame (193 · 197 · 200).</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td class="col-num"><strong><?= format_vn_number($r['kills']) ?></strong></td>
                        <td class="col-num"><?= format_vn_number($r['rare_count']) ?></td>
                        <td><?= e((string)($r['last_kill'] ?? '')) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

              <?php if (!empty($recentBossDrops)): ?>
                <h2 style="margin:18px 0 10px;color:#561d00;font-size:15px;font-weight:700;">Nhật Ký Rơi Đồ Hiếm Gần Nhất</h2>
                <table class="nro-table">
                  <thead>
                    <tr>
                      <th>Người chơi</th>
                      <th>Siêu Boss</th>
                      <th>Map</th>
                      <th>Vật phẩm hiếm</th>
                      <th>Thời gian</th>
                    </tr>
                  </thead>
                  <tbody>
                    <?php foreach ($recentBossDrops as $d): ?>
                      <tr>
                        <td><strong><?= e($d['player_name']) ?></strong></td>
                        <td><?= e($d['boss_name']) ?></td>
                        <td class="col-num">#<?= (int)$d['map_id'] ?></td>
                        <td><strong style="color:#92400e;"><?= e($d['rare_drop']) ?></strong></td>
                        <td><?= e((string)$d['killed_at']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  </tbody>
                </table>
              <?php endif; ?>

            <?php elseif ($tab === 'clan'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:68px;">Hạng</th>
                    <th>Bang hội</th>
                    <th class="col-num">Cấp độ</th>
                    <th class="col-num">Thành viên</th>
                    <th class="col-num">Điểm sức mạnh</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5" class="empty-cell">Chưa có dữ liệu Bang Hội.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><?= nro_dragon_badge($rank) ?></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td class="col-num">Lv.<?= (int)$r['level'] ?></td>
                        <td class="col-num"><?= (int)$r['member_count'] ?> / <?= (int)$r['max_member'] ?></td>
                        <td class="col-num"><strong><?= format_vn_number($r['power_point']) ?></strong></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>
            <?php endif; ?>
          </div>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
