<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Bảng Xếp Hạng - ' . SITE_TITLE;
$activeNav = 'ranking';
$showHomeBanner = false;

$validTabs = ['power', 'super_rank', 'nap', 'maydam', 'whis', 'sukien', 'clan'];
$tab = (string)($_GET['tab'] ?? 'power');
if (!in_array($tab, $validTabs, true)) {
    $tab = 'power';
}

$genderFilter = null;
if (isset($_GET['gender']) && in_array($_GET['gender'], ['0', '1', '2'], true)) {
    $genderFilter = (int)$_GET['gender'];
}

$rows = [];
if ($pdo) {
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

require __DIR__ . '/includes/portal_header.php';
?>
        <div class="bg-content">
          <div class="title">
            <h4>Bảng Xếp Hạng Thực Tế - <?= e(SERVER_NAME) ?></h4>
          </div>
          <div class="content">
            <?php if (!$serverStats['db_ok']): ?>
              <div class="nro-alert nro-alert-err">Không thể kết nối cơ sở dữ liệu <code><?= e(DB_NAME) ?></code>. Vui lòng bật MySQL và kiểm tra cấu hình.</div>
            <?php endif; ?>

            <div class="tab-bar">
              <a class="tab-link <?= $tab === 'power' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=power">Sức Mạnh</a>
              <a class="tab-link <?= $tab === 'super_rank' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=super_rank">Siêu Hạng</a>
              <a class="tab-link <?= $tab === 'nap' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=nap">Top Nạp</a>
              <a class="tab-link <?= $tab === 'maydam' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=maydam">Máy Đấm</a>
              <a class="tab-link <?= $tab === 'whis' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=whis">Thách Đấu Whis</a>
              <a class="tab-link <?= $tab === 'sukien' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=sukien">Sự Kiện</a>
              <a class="tab-link <?= $tab === 'clan' ? 'active' : '' ?>" href="bang-xep-hang.php?tab=clan">Bang Hội</a>
            </div>

            <?php if ($tab === 'power'): ?>
              <div class="tab-bar">
                <a class="tab-link <?= $genderFilter === null ? 'active' : '' ?>" href="bang-xep-hang.php?tab=power">Tất cả hành tinh</a>
                <a class="tab-link <?= $genderFilter === 0 ? 'active' : '' ?>" href="bang-xep-hang.php?tab=power&amp;gender=0">Trái Đất</a>
                <a class="tab-link <?= $genderFilter === 1 ? 'active' : '' ?>" href="bang-xep-hang.php?tab=power&amp;gender=1">Namếc</a>
                <a class="tab-link <?= $genderFilter === 2 ? 'active' : '' ?>" href="bang-xep-hang.php?tab=power&amp;gender=2">Xayda</a>
              </div>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:50px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th>Bang hội</th>
                    <th>Sức mạnh</th>
                    <th>Tiềm năng</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="6">Chưa có dữ liệu nhân vật.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><?= e(gender_label($r['gender'])) ?></td>
                        <td><?= $r['clan_name'] !== '' ? e($r['clan_name']) : '—' ?></td>
                        <td><strong><?= e(format_power_short($r['power'])) ?></strong> (<?= format_vn_number($r['power']) ?>)</td>
                        <td><?= e(format_power_short($r['tiem_nang'])) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'super_rank'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:55px;">Hạng</th>
                    <th>Tên chiến binh</th>
                    <th>Thắng</th>
                    <th>Thua</th>
                    <th>HP</th>
                    <th>Sức đánh</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="6">Chưa có dữ liệu Siêu Hạng.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $r): ?>
                      <tr>
                        <td><span class="rank-badge <?= $r['rank'] <= 3 ? 'rank-' . $r['rank'] : '' ?>">#<?= (int)$r['rank'] ?></span></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><?= format_vn_number($r['win']) ?></td>
                        <td><?= format_vn_number($r['lose']) ?></td>
                        <td><?= format_vn_number($r['hp']) ?></td>
                        <td><?= format_vn_number($r['dame']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'nap'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:50px;">Hạng</th>
                    <th>Chiến binh</th>
                    <th>VIP</th>
                    <th>Tổng nạp</th>
                    <th>VNĐ</th>
                    <th>Thỏi vàng</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="6">Chưa có dữ liệu Top Nạp.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                        <td><strong><?= e($r['display_name']) ?></strong></td>
                        <td>VIP <?= (int)$r['vip'] ?></td>
                        <td><strong><?= format_vn_number($r['tongnap']) ?></strong></td>
                        <td><?= format_vn_number($r['vnd']) ?></td>
                        <td><?= format_vn_number($r['thoi_vang']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'maydam'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:50px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th>Điểm máy đấm</th>
                    <th>Tổng sát thương</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5">Chưa có dữ liệu Máy Đấm.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><?= e(gender_label((int)$r['gender'])) ?></td>
                        <td><strong><?= format_vn_number($r['point_maydam']) ?></strong></td>
                        <td><?= format_vn_number($r['total_damage_maydam']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'whis'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:50px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th>Cấp Thách Đấu Whis</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="4">Chưa có dữ liệu Thách Đấu Whis.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><?= e(gender_label((int)$r['gender'])) ?></td>
                        <td><strong>Cấp <?= format_vn_number($r['thachdauwhis']) ?></strong></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'sukien'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:50px;">Hạng</th>
                    <th>Nhân vật</th>
                    <th>Hành tinh</th>
                    <th>Điểm Sự Kiện</th>
                    <th>SK1 / SK2</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5">Chưa có dữ liệu Sự Kiện.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td><?= e(gender_label((int)$r['gender'])) ?></td>
                        <td><strong><?= format_vn_number($r['point_sukien']) ?></strong></td>
                        <td><?= format_vn_number($r['point_sukien1']) ?> / <?= format_vn_number($r['point_sukien2']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>

            <?php elseif ($tab === 'clan'): ?>
              <table class="nro-table">
                <thead>
                  <tr>
                    <th style="width:50px;">Hạng</th>
                    <th>Bang hội</th>
                    <th>Cấp độ</th>
                    <th>Thành viên</th>
                    <th>Điểm sức mạnh</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($rows)): ?>
                    <tr><td colspan="5">Chưa có dữ liệu Bang Hội.</td></tr>
                  <?php else: ?>
                    <?php foreach ($rows as $idx => $r): $rank = $idx + 1; ?>
                      <tr>
                        <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                        <td><strong><?= e($r['name']) ?></strong></td>
                        <td>Lv.<?= (int)$r['level'] ?></td>
                        <td><?= (int)$r['member_count'] ?> / <?= (int)$r['max_member'] ?></td>
                        <td><strong><?= format_vn_number($r['power_point']) ?></strong></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>
            <?php endif; ?>
          </div>
        </div>
<?php
require __DIR__ . '/includes/portal_footer.php';
