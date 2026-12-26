<?php
require_once dirname(__DIR__) . '/includes/bootstrap.php';
require_once dirname(__DIR__) . '/includes/events_live.php';

$liveEv = web_events_fetch_live($pdo);
$catalog = $liveEv['catalog'] ?? [];
$activeMain = $liveEv['active_main'];
$selectedEvent = $activeMain;
$topUpOn = !empty($liveEv['top_up_enabled']);
$evShortLabel = $selectedEvent ? (string)$selectedEvent['short_label'] : 'Sự Kiện';
$sourceLabel = $liveEv['bridge_online']
    ? 'Live từ Server'
    : ($liveEv['source'] === 'database'
        ? 'Đồng bộ DB chính'
        : ($liveEv['source'] === 'config_file' ? 'Từ event_config' : 'Mặc định'));

$topEvent = get_top_sukien($pdo, 50);
$isFallbackPower = false;
$contributors = [];

if (!empty($topEvent)) {
    foreach ($topEvent as $r) {
        $contributors[] = [
            'name' => (string)$r['name'],
            'sub' => gender_label((int)$r['gender']),
            'gender' => (int)$r['gender'],
            'score' => (int)$r['point_sukien'],
            'scoreLabel' => format_vn_number($r['point_sukien']) . ' điểm',
        ];
    }
} else {
    $isFallbackPower = true;
    $topPower = get_top_power($pdo, 20);
    foreach ($topPower as $r) {
        $contributors[] = [
            'name' => (string)$r['name'],
            'sub' => gender_label((int)$r['gender']),
            'gender' => (int)$r['gender'],
            'score' => (int)$r['power'],
            'scoreLabel' => format_power_short($r['power']),
        ];
    }
}

$maxScore = !empty($contributors) ? max(1, (int)$contributors[0]['score']) : 1;

$rewardTiers = ($activeMain !== null && !empty($selectedEvent['top_rewards']))
    ? $selectedEvent['top_rewards']
    : ($activeMain !== null ? [
        [
            'rank' => 1,
            'title' => 'TOP 1 Toàn Server',
            'items' => [
                ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim'],
                ['img' => 'assets/aistudio/splll.png', 'text' => '5 Sao Lê Vàng Lấp Lánh 10%'],
            ],
        ],
        [
            'rank' => 2,
            'title' => 'TOP 2 Toàn Server',
            'items' => [
                ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim'],
                ['img' => 'assets/aistudio/splll.png', 'text' => '3 Sao Lê Vàng Lấp Lánh 10%'],
            ],
        ],
        [
            'rank' => 3,
            'title' => 'TOP 3 Toàn Server',
            'items' => [
                ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim'],
                ['img' => 'assets/aistudio/splll.png', 'text' => '1 Sao Lê Vàng Lấp Lánh 10%'],
            ],
        ],
    ] : []);
$top4To10 = ($activeMain !== null && !empty($selectedEvent['top_4_10']))
    ? (string)$selectedEvent['top_4_10']
    : ($activeMain !== null ? '3 Thỏi Vàng + 5 Hộp Cadic + 5 Trứng Rồng' : '');

$pageTitle = 'Đua Top ' . $evShortLabel . ' - ' . SITE_TITLE;
$activeNav = 'event';
$assetPrefix = '../';

require dirname(__DIR__) . '/includes/portal_header.php';
?>
      <section class="nro-panel" aria-label="Đua Top <?= e($evShortLabel) ?>">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Đua Top <?= e($evShortLabel) ?> - <?= e(SERVER_NAME) ?></h1>
          <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
            <span class="planet-pill <?= $liveEv['bridge_online'] ? 'planet-namek' : 'planet-earth' ?>" style="font-size:11.5px;"><?= e($sourceLabel) ?></span>
            <?php if ($topUpOn): ?>
              <span class="planet-pill planet-saiyan" style="font-size:11.5px;">Đua Top đang bật</span>
            <?php endif; ?>
            <?php if (!empty($liveEv['updated_at'])): ?>
              <span class="num" style="font-size:11.5px;color:#ffd480;font-weight:700;"><?= e($liveEv['updated_at']) ?></span>
            <?php endif; ?>
          </div>
        </div>

        <div class="nro-panel-body">
          <div class="event-nav-tabs">
            <a class="tab-link" href="index.php">Sự Kiện Đang Mở</a>
            <a class="tab-link is-active" href="dua-top.php">Đua Top &amp; Phần Quà</a>
            <a class="tab-link" href="../bang-xep-hang.php?tab=sukien">BXH Sự Kiện Server</a>
          </div>

          <?php if ($activeMain === null || empty($rewardTiers)): ?>
            <div style="background:#fffaf1;border:1.5px dashed #d9b689;border-radius:var(--radius-lg);padding:26px 18px;text-align:center;">
              <div style="font-size:18px;font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Chưa có phần thưởng Đua Top đang mở</div>
              <p style="color:var(--ink-muted);max-width:620px;margin:0 auto 16px;line-height:1.58;">
                Hiện chưa có sự kiện chính nào được bật trên máy chủ. Cơ cấu phần thưởng Đua Top sẽ được cập nhật khi mùa sự kiện mới bắt đầu.
              </p>
              <a class="btn btn-gold" href="../bang-xep-hang.php">Xem Bảng Xếp Hạng</a>
            </div>
          <?php else: ?>
            <div class="reward-tier-grid" aria-label="Phần quà Top 1 đến Top 3">
              <?php foreach ($rewardTiers as $tier): ?>
                <div class="reward-tier-card is-rank-<?= (int)$tier['rank'] ?>">
                  <div><?= nro_dragon_badge((int)$tier['rank']) ?></div>
                  <h3><?= e($tier['title']) ?></h3>
                  <?php foreach ($tier['items'] as $it): ?>
                    <div class="gift-row">
                      <img src="<?= e($it['img']) ?>" alt="" loading="lazy" decoding="async">
                      <span><?= e($it['text']) ?></span>
                    </div>
                  <?php endforeach; ?>
                </div>
              <?php endforeach; ?>
            </div>
            <?php if ($top4To10 !== ''): ?>
              <div class="parchment-box" style="margin-top:12px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;font-size:13px;">
                <div><strong style="color:var(--wood-dark);">Quà TOP 4 – TOP 10:</strong> <?= e($top4To10) ?></div>
                <span style="font-size:11.5px;color:var(--ink-muted);">(Quà dự kiến — BQT có thể điều chỉnh từng đợt)</span>
              </div>
            <?php endif; ?>
          <?php endif; ?>
        </div>
      </section>

      <section class="nro-panel" aria-label="Bảng xếp hạng Đua Top <?= e($evShortLabel) ?>">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <?= $isFallbackPower ? 'Bảng Xếp Hạng Sức Mạnh (Tạm hiển thị khi chưa có điểm sự kiện)' : ('Bảng Xếp Hạng Sự Kiện ' . e($evShortLabel)) ?>
          </h2>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;"><?= count($contributors) ?> chiến binh</span>
        </div>

        <div class="nro-panel-body">
          <?php if (!empty($contributors)): ?>
            <div class="podium-grid">
              <?php foreach (array_slice($contributors, 0, 3) as $idx => $p): $rk = $idx + 1; ?>
                <div class="podium-card is-rank-<?= $rk ?>">
                  <?= nro_dragon_badge($rk) ?>
                  <div class="podium-name"><?= e($p['name']) ?></div>
                  <div class="podium-sub"><?= e($p['sub']) ?></div>
                  <div class="podium-score"><?= e($p['scoreLabel']) ?></div>
                </div>
              <?php endforeach; ?>
            </div>
          <?php endif; ?>

          <div class="search-bar">
            <input id="topSearchInput" type="search" class="form-control" style="max-width:340px;flex:1 1 200px;" placeholder="Tìm nhanh tên chiến binh...">
            <span id="topSearchCount" class="num" style="font-size:12.5px;font-weight:700;color:var(--wood-dark);">
              Hiển thị <?= count($contributors) ?> / <?= count($contributors) ?> chiến binh
            </span>
          </div>

          <div class="nro-table-wrap">
            <table class="nro-table" id="noelRankTable">
              <thead>
                <tr>
                  <th style="width:68px;">Hạng</th>
                  <th>Chiến binh</th>
                  <th>Hành tinh</th>
                  <th class="col-num" style="width:200px;"><?= $isFallbackPower ? 'Sức mạnh' : 'Điểm Sự Kiện' ?></th>
                </tr>
              </thead>
              <tbody>
                <?php if (empty($contributors)): ?>
                  <tr><td colspan="4" class="empty-cell">Chưa có dữ liệu bảng xếp hạng.</td></tr>
                <?php else: ?>
                  <?php foreach ($contributors as $idx => $r): $rk = $idx + 1; $pct = min(100, max(8, round(((int)$r['score'] / $maxScore) * 100))); ?>
                    <tr data-player-name="<?= e(mb_strtolower($r['name'], 'UTF-8')) ?>">
                      <td><?= nro_dragon_badge($rk) ?></td>
                      <td><strong><?= e($r['name']) ?></strong></td>
                      <td><span class="planet-pill <?= e(nro_planet_class((int)$r['gender'])) ?>"><?= e($r['sub']) ?></span></td>
                      <td class="col-num">
                        <strong><?= e($r['scoreLabel']) ?></strong>
                        <div class="power-bar-track"><div class="power-bar-fill" style="width:<?= $pct ?>%;"></div></div>
                      </td>
                    </tr>
                  <?php endforeach; ?>
                <?php endif; ?>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <script>
        (function () {
          var input = document.getElementById('topSearchInput');
          var countEl = document.getElementById('topSearchCount');
          var rows = document.querySelectorAll('#noelRankTable tbody tr[data-player-name]');
          if (!input) return;
          input.addEventListener('input', function () {
            var q = input.value.trim().toLowerCase();
            var shown = 0;
            rows.forEach(function (tr) {
              var match = !q || (tr.getAttribute('data-player-name') || '').indexOf(q) !== -1;
              tr.style.display = match ? '' : 'none';
              if (match) shown++;
            });
            if (countEl) {
              countEl.textContent = 'Hiển thị ' + shown + ' / ' + rows.length + ' chiến binh';
            }
          });
        })();
      </script>
<?php
require dirname(__DIR__) . '/includes/portal_footer.php';
