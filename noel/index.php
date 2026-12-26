<?php
require_once dirname(__DIR__) . '/includes/bootstrap.php';
require_once dirname(__DIR__) . '/includes/events_live.php';

$liveEv = web_events_fetch_live($pdo);
$catalog = $liveEv['catalog'] ?? [];
$activeMain = $liveEv['active_main'];
$activeMainKey = $liveEv['active_main_key'];
// Chỉ hiển thị duy nhất 1 sự kiện lễ hội chính đang BẬT trên server
$selectedKey = $activeMainKey;
$selectedEvent = $activeMain;
$selectedEnabled = ($selectedKey !== null && !empty($liveEv['events'][$selectedKey]));
$isChristmas = ($selectedKey === 'CHRISTMAS');
$topUpOn = !empty($liveEv['top_up_enabled']);
$giftcodes = $liveEv['giftcodes'] ?? [];
$sourceLabel = $liveEv['bridge_online']
    ? 'Live từ Server'
    : ($liveEv['source'] === 'database'
        ? 'Đồng bộ DB chính'
        : ($liveEv['source'] === 'config_file' ? 'Từ event_config' : 'Mặc định'));

$topEvent = get_top_sukien($pdo, 10);
$totalEventPoints = 0;
foreach ($topEvent as $r) {
    $totalEventPoints += (int)$r['point_sukien'];
}
$top1Name = !empty($topEvent) ? (string)$topEvent[0]['name'] : 'Chưa có';
$top1Point = !empty($topEvent) ? (int)$topEvent[0]['point_sukien'] : 0;

$displayName = $currentUser ? (!empty($currentUser['player']) ? $currentUser['player']['name'] : $currentUser['username']) : $top1Name;
$displayPoints = $currentUser && !empty($currentUser['player']) ? (int)$currentUser['player']['point_sukien'] : $top1Point;

$targetSnow = $isChristmas ? 200000 : ($activeMain !== null ? 200000 : 0);
$fillPercent = $targetSnow > 0 ? min(100, max(0, round(($totalEventPoints / $targetSnow) * 100, 1))) : 0;
$eventGoalLabel = $isChristmas
    ? 'Tiến độ Mốc Người Tuyết (' . format_vn_number($targetSnow) . ' điểm)'
    : ($activeMain !== null ? 'Mốc Top 10 toàn server (mục tiêu ' . format_vn_number($targetSnow) . ' điểm)' : '');

$eventHeading = $selectedEvent ? (string)$selectedEvent['label'] : 'Sự Kiện Máy Chủ — Đang Chờ Mở Mùa Mới';
$eventSubtitle = $selectedEvent
    ? (string)$selectedEvent['subtitle']
    : 'Hiện chưa có sự kiện chính nào được bật trên máy chủ. Theo dõi lịch mở sự kiện và danh sách Giftcode còn lượt ngay bên dưới.';
$eventBossHint = $selectedEvent ? (string)$selectedEvent['boss_hint'] : 'Chưa có Boss sự kiện đặc biệt nào đang hoạt động';
$eventNpcHint = $selectedEvent ? (string)$selectedEvent['npc_hint'] : 'NPC Sự Kiện sẽ xuất hiện khi Admin bật mùa mới';
$eventSummary = $selectedEvent
    ? (string)$selectedEvent['summary']
    : 'Bạn vẫn có thể kiểm tra Bảng Xếp Hạng, nhập Giftcode còn hiệu lực và theo dõi trạng thái các sự kiện của máy chủ.';
$eventSteps = ($selectedEvent && !empty($selectedEvent['steps'])) ? $selectedEvent['steps'] : [];
$eventRecipes = ($selectedEvent && !empty($selectedEvent['recipes'])) ? $selectedEvent['recipes'] : [];
$eventPointRules = ($selectedEvent && !empty($selectedEvent['point_rules'])) ? $selectedEvent['point_rules'] : [];
$eventNotes = ($selectedEvent && !empty($selectedEvent['notes'])) ? $selectedEvent['notes'] : [];
$eventWishes = ($selectedEvent && !empty($selectedEvent['wishes'])) ? $selectedEvent['wishes'] : [];
$eventQuests = ($selectedEvent && !empty($selectedEvent['quests'])) ? $selectedEvent['quests'] : [];
$eventForumPostId = ($selectedEvent && !empty($selectedEvent['forum_post_id'])) ? (int)$selectedEvent['forum_post_id'] : 0;
$selectedShortLabel = $selectedEvent ? (string)$selectedEvent['short_label'] : 'Sự Kiện';
$eventTopRewards = ($selectedEvent && !empty($selectedEvent['top_rewards'])) ? $selectedEvent['top_rewards'] : [];
$eventTop4To10 = ($selectedEvent && !empty($selectedEvent['top_4_10'])) ? (string)$selectedEvent['top_4_10'] : '';
$duaTopHref = 'dua-top.php';

$pageTitle = $selectedShortLabel . ' - ' . SITE_TITLE;
$activeNav = 'event';
$assetPrefix = '../';

$milestones = $isChristmas ? [
    [
        'pct' => 10,
        'threshold' => 20000,
        'title' => 'Mốc 1: Khởi Tạo Khung Tuyết',
        'gifts' => [
            ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '1 Hộp Gokuday Vip 2025'],
            ['img' => 'assets/aistudio/HopCadic.png', 'text' => '5 Hộp Cadic'],
        ],
    ],
    [
        'pct' => 25,
        'threshold' => 50000,
        'title' => 'Mốc 2: Choàng Khăn Đỏ & Mũ Noel',
        'gifts' => [
            ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '4 Hộp Gokuday Vip 2025'],
            ['img' => 'assets/aistudio/HopCadic.png', 'text' => '10 Hộp Cadic'],
            ['img' => 'assets/aistudio/TrungRong.png', 'text' => '10 Trứng Rồng'],
        ],
    ],
    [
        'pct' => 50,
        'threshold' => 100000,
        'title' => 'Mốc 3: Quyền Trượng Ngọc Rồng Băng',
        'gifts' => [
            ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '6 Hộp Gokuday Vip 2025'],
            ['img' => 'assets/aistudio/HopCadic.png', 'text' => '20 Hộp Cadic'],
            ['img' => 'assets/aistudio/TrungRong.png', 'text' => '15 Trứng Rồng'],
        ],
    ],
    [
        'pct' => 100,
        'threshold' => 200000,
        'title' => 'Mốc 4: Người Tuyết Thần Long (Full Màu)',
        'gifts' => [
            ['img' => 'assets/aistudio/CoCayThong3.png', 'text' => 'Cờ Cây Thông Mới 365 ngày'],
            ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '6 Hộp Gokuday Vip 2025'],
            ['img' => 'assets/aistudio/HopCadic.png', 'text' => '20 Hộp Cadic'],
        ],
    ],
] : [];

require dirname(__DIR__) . '/includes/portal_header.php';
?>
      <section class="nro-panel" aria-label="Sự kiện máy chủ <?= e(SERVER_NAME) ?>">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title"><?= e($eventHeading) ?></h1>
          <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
            <span class="planet-pill <?= $liveEv['bridge_online'] ? 'planet-namek' : 'planet-earth' ?>" style="font-size:11.5px;">
              <?= e($sourceLabel) ?>
            </span>
            <?php if ($topUpOn): ?>
              <span class="planet-pill planet-saiyan" style="font-size:11.5px;">Đua Top đang bật song song</span>
            <?php endif; ?>
            <?php if (!empty($liveEv['updated_at'])): ?>
              <span class="num" style="font-size:11.5px;color:#ffd480;font-weight:700;"><?= e($liveEv['updated_at']) ?></span>
            <?php endif; ?>
          </div>
        </div>

        <div class="nro-panel-body">
          <div class="event-nav-tabs">
            <a class="tab-link is-active" href="index.php">Sự Kiện Đang Mở</a>
            <a class="tab-link" href="dua-top.php">Đua Top &amp; Phần Quà</a>
            <a class="tab-link" href="../bang-xep-hang.php?tab=sukien">BXH Sự Kiện Server</a>
            <?php if ($eventForumPostId > 0): ?>
              <a class="tab-link" href="../bai-viet.php?id=<?= $eventForumPostId ?>">Hướng Dẫn Chi Tiết</a>
            <?php endif; ?>
          </div>

          <?php if ($activeMain === null): ?>
            <div style="background:#fffaf1;border:1.5px dashed #d9b689;border-radius:var(--radius-lg);padding:26px 18px;text-align:center;">
              <div style="font-size:20px;font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Hiện chưa có sự kiện chính nào đang mở</div>
              <p style="color:var(--ink-muted);max-width:620px;margin:0 auto 18px;line-height:1.58;">
                <?= e($eventSubtitle) ?>
              </p>
              <div style="display:flex;flex-wrap:wrap;gap:8px;justify-content:center;">
                <a class="btn btn-gold" href="../bang-xep-hang.php">Xem Bảng Xếp Hạng</a>
                <a class="btn btn-outline" href="../dien-dan.php">Xem Tin Tức &amp; Thông Báo</a>
              </div>
            </div>
          <?php else: ?>
          <div class="hero-grid">
            <div class="hero-banner-card">
              <img class="hero-banner-img" src="../images/bannerNoelQ.png" alt="Banner sự kiện <?= e(SERVER_NAME) ?>">
              <div class="hero-banner-footer">
                <div>
                  <div style="display:flex;flex-wrap:wrap;align-items:center;gap:8px;margin-bottom:4px;">
                    <span class="planet-pill <?= $selectedEnabled ? 'planet-namek' : 'planet-earth' ?>" style="font-size:11px;">
                      <?= $selectedEnabled ? 'ĐANG DIỄN RA' : 'Đang chờ mở mùa mới' ?>
                    </span>
                  </div>
                  <div style="font-family:var(--font-display);font-size:20px;font-weight:800;color:#fff6e0;"><?= e($eventHeading) ?></div>
                  <p class="hero-sub"><?= e($eventSubtitle) ?></p>
                </div>
                <div class="hero-cta-group">
                  <?php if ($selectedKey === 'TOP_UP'): ?>
                    <a class="btn btn-gold" href="dua-top.php">Xem BXH Đua Top</a>
                  <?php elseif ($eventForumPostId > 0): ?>
                    <a class="btn btn-primary" href="../bai-viet.php?id=<?= $eventForumPostId ?>">Xem hướng dẫn chi tiết</a>
                    <a class="btn btn-gold" href="dua-top.php">Xem BXH Đua Top</a>
                  <?php else: ?>
                    <a class="btn btn-gold" href="dua-top.php">Xem BXH Đua Top</a>
                  <?php endif; ?>
                </div>
              </div>
            </div>

            <div class="dl-hub">
              <div class="event-player-strip">
                <div class="event-player-info">
                  <div class="event-avatar">
                    <img src="../external/forum.ngocrongonline.com/avatar/small3897.png" alt="<?= e($displayName) ?>" loading="lazy" decoding="async">
                  </div>
                  <div style="min-width:0;">
                    <div style="font-size:12px;color:var(--ink-muted);font-weight:600;">
                      <?= $currentUser ? 'Chiến binh đang đăng nhập' : 'Top 1 Sự Kiện ' . e(SERVER_NAME) ?>
                    </div>
                    <div style="font-family:var(--font-display);font-size:18px;font-weight:800;color:var(--wood-dark);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                      <?= e($displayName) ?>
                    </div>
                  </div>
                </div>
                <div class="event-score-box">
                  <div style="font-size:11.5px;color:var(--ink-muted);font-weight:600;">Điểm sự kiện</div>
                  <div class="event-score-val"><?= format_vn_number($displayPoints) ?></div>
                </div>
              </div>

              <div class="parchment-box" style="padding:12px 14px;">
                <div style="font-size:13px;font-weight:700;color:var(--wood-dark);margin-bottom:4px;">
                  Boss &amp; NPC sự kiện
                </div>
                <div style="font-size:12.5px;color:var(--ink-muted);line-height:1.5;">
                  <div><strong style="color:var(--wood-dark);">Boss:</strong> <?= e($eventBossHint) ?></div>
                  <div><strong style="color:var(--wood-dark);">NPC:</strong> <?= e($eventNpcHint) ?></div>
                </div>
              </div>

              <div class="parchment-box" style="padding:12px 14px;">
                <div style="display:flex;justify-content:space-between;font-size:13px;font-weight:700;color:var(--wood-dark);">
                  <span><?= e($eventGoalLabel) ?></span>
                  <span class="num"><?= format_vn_number($totalEventPoints) ?> điểm</span>
                </div>
                <div class="power-bar-track" style="height:10px;margin-top:7px;">
                  <div id="eventTopBar" class="power-bar-fill" style="width:<?= $fillPercent ?>%;"></div>
                </div>
                <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--ink-muted);margin-top:6px;">
                  <span>Dẫn đầu Top 1: <strong style="color:var(--wood-dark);"><?= e($top1Name) ?></strong></span>
                  <strong id="eventTopPct" class="num" style="color:var(--cta);"><?= $fillPercent ?>%</strong>
                </div>
              </div>
            </div>
          </div>
          <?php endif; ?>
        </div>
      </section>

      <section class="nro-panel" aria-label="Danh sách GiftCode đang mở">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">GiftCode Đang Còn Lượt (Trực Tiếp Từ DB)</h2>
          <span class="num" style="font-size:12.5px;color:#ffd480;font-weight:600;"><?= count($giftcodes) ?> mã khả dụng</span>
        </div>
        <div class="nro-panel-body">
          <?php if (empty($giftcodes)): ?>
            <div class="parchment-box" style="text-align:center;color:var(--ink-muted);">
              Hiện chưa có GiftCode công khai còn lượt. Hãy theo dõi thông báo từ BQT để nhận mã mới!
            </div>
          <?php else: ?>
            <div class="giftcode-grid">
              <?php foreach ($giftcodes as $gc): ?>
                <div class="giftcode-card">
                  <div class="giftcode-card-top">
                    <span class="schedule-time num">Còn <?= format_vn_number($gc['count_left']) ?> lượt</span>
                    <button type="button" class="giftcode-copy-btn" data-copy-code="<?= e($gc['code']) ?>" aria-label="Sao chép mã <?= e($gc['code']) ?>">
                      <span>Sao chép</span>
                    </button>
                  </div>
                  <div class="giftcode-code"><?= e($gc['code']) ?></div>
                  <div class="giftcode-card-foot">
                    <span>Hạn dùng: <strong class="num"><?= e($gc['expired'] !== '' ? $gc['expired'] : 'Không giới hạn') ?></strong></span>
                  </div>
                </div>
              <?php endforeach; ?>
            </div>
          <?php endif; ?>
        </div>
      </section>

      <?php if (!empty($eventTopRewards)): ?>
      <section class="nro-panel" aria-label="Phần quà Đua Top <?= e($selectedShortLabel) ?>">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Phần Quà Đua Top <?= e($selectedShortLabel) ?> (Top 1 – Top 10)</h2>
          <a class="nro-panel-link" href="<?= e($duaTopHref) ?>">Xem BXH Đua Top →</a>
        </div>
        <div class="nro-panel-body">
          <div class="reward-tier-grid" aria-label="Phần quà Top 1 đến Top 3">
            <?php foreach ($eventTopRewards as $tier): ?>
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
          <?php if ($eventTop4To10 !== ''): ?>
            <div class="parchment-box" style="margin-top:12px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;font-size:13px;">
              <div><strong style="color:var(--wood-dark);">Quà TOP 4 – TOP 10:</strong> <?= e($eventTop4To10) ?></div>
              <span style="font-size:11.5px;color:var(--ink-muted);">(Quà dự kiến — BQT có thể chỉnh lại từng đợt)</span>
            </div>
          <?php endif; ?>
        </div>
      </section>
      <?php endif; ?>

      <?php if ($isChristmas): ?>
      <section class="nro-panel" aria-label="Hoạt ảnh Đắp Người Tuyết Full Màu">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Đắp Người Tuyết Full Màu &amp; 4 Mốc Quà Server</h2>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">Nộp tại Ông Già Noel / Cây Thông Noel</span>
        </div>
        <div class="nro-panel-body">
          <div class="snowman-grid">
            <div class="snowman-arena">
              <div class="snowman-arena-head">
                <div>
                  <div style="font-size:12px;color:rgba(255,248,234,0.8);">Toàn Máy Chủ</div>
                  <div id="smPctText" class="snowman-pct"><?= $fillPercent ?>% Full Màu</div>
                </div>
                <div style="text-align:right;">
                  <div style="font-size:12px;color:rgba(255,248,234,0.8);">Đã thu thập</div>
                  <div id="smSnowText" class="num" style="font-size:15px;font-weight:700;color:#fff6e0;">
                    <?= format_vn_number($totalEventPoints) ?> / <?= format_vn_number($targetSnow) ?>
                  </div>
                </div>
              </div>

              <div class="snowman-stage-wrap">
                <div class="snowman-frame">
                  <img class="snowman-img-base" src="assets/aistudio/Small16436_320x4201.png?v=2" alt="" loading="lazy" decoding="async">
                  <img id="smFillImg" class="snowman-img-fill" src="assets/aistudio/Small16436_320x4201.png?v=2" alt="Người Tuyết Ngọc Rồng" loading="lazy" decoding="async" style="clip-path: inset(<?= max(0, 100 - $fillPercent) ?>% 0% 0% 0%);">
                  <div id="smLine" class="snowman-line" style="bottom:<?= $fillPercent ?>%;">
                    <span id="smLineText"><?= $fillPercent ?>%</span>
                  </div>
                </div>
              </div>

              <div class="snowman-controls">
                <div style="display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;">
                  <span style="font-size:12px;color:var(--gold-trim);font-weight:700;">Xem thử mốc màu sắc:</span>
                  <div class="preset-row">
                    <button type="button" class="preset-btn is-active" data-sm-preset="live">Thực tế</button>
                    <button type="button" class="preset-btn" data-sm-preset="10">10%</button>
                    <button type="button" class="preset-btn" data-sm-preset="25">25%</button>
                    <button type="button" class="preset-btn" data-sm-preset="50">50%</button>
                    <button type="button" class="preset-btn" data-sm-preset="100">100%</button>
                  </div>
                </div>
                <div class="slider-row">
                  <input id="smSlider" type="range" min="0" max="100" step="1" value="<?= (int)round($fillPercent) ?>" aria-label="Kéo thử tiến độ màu Người Tuyết">
                  <button type="button" id="smDemoAdd" class="btn btn-sm btn-gold">+5.000 thử</button>
                </div>
              </div>
            </div>

            <div>
              <div class="parchment-box">
                <h3 style="font-size:16px;color:var(--wood-dark);margin-bottom:6px;">Tiến độ mở khóa quà toàn server</h3>
                <p style="font-size:13.5px;color:var(--ink-muted);line-height:1.58;">
                  <?= e($eventSummary) ?>
                </p>
                <div class="power-bar-track" style="height:12px;margin-top:10px;">
                  <div id="smSideBar" class="power-bar-fill" style="width:<?= $fillPercent ?>%;"></div>
                </div>
              </div>

              <div class="milestone-grid" id="smMilestones">
                <?php foreach ($milestones as $idx => $m): $unlocked = $fillPercent >= $m['pct']; $hasRealCode = isset($giftcodes[$idx]); $realCode = $hasRealCode ? $giftcodes[$idx]['code'] : 'Theo thông báo BQT'; ?>
                  <div class="milestone-card<?= $unlocked ? ' is-unlocked' : '' ?>" data-threshold="<?= (int)$m['pct'] ?>">
                    <div class="milestone-meta">
                      <span>Mốc <?= (int)$m['pct'] ?>% · <?= format_vn_number($m['threshold']) ?></span>
                      <span class="ms-status"><?= $unlocked ? 'Đã mở' : 'Chưa đạt' ?></span>
                    </div>
                    <h3><?= e($m['title']) ?></h3>
                    <?php foreach ($m['gifts'] as $g): ?>
                      <div class="gift-row">
                        <img src="<?= e($g['img']) ?>" alt="" loading="lazy" decoding="async">
                        <span><?= e($g['text']) ?></span>
                      </div>
                    <?php endforeach; ?>
                    <div class="giftcode-line">
                      <span>GIFTCODE: <?= e($realCode) ?></span>
                      <?php if ($hasRealCode): ?>
                        <button type="button" class="giftcode-copy-btn" data-copy-code="<?= e($realCode) ?>" aria-label="Sao chép mã <?= e($realCode) ?>">
                          <span>Sao chép</span>
                        </button>
                      <?php endif; ?>
                    </div>
                  </div>
                <?php endforeach; ?>
              </div>
            </div>
          </div>
        </div>
      </section>
      <?php endif; ?>

      <?php if (!empty($eventSteps)): ?>
      <section class="nro-panel" aria-label="Hướng dẫn cách chơi">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Hướng Dẫn Tham Gia <?= e($selectedShortLabel) ?></h2>
          <div style="display:flex;gap:12px;align-items:center;">
            <?php if ($eventForumPostId > 0): ?>
              <a class="nro-panel-link" href="../bai-viet.php?id=<?= $eventForumPostId ?>">Bài viết chi tiết →</a>
            <?php endif; ?>
            <a class="nro-panel-link" href="dua-top.php">Xem Quà Đua Top</a>
          </div>
        </div>
        <div class="nro-panel-body">
          <div class="schedule-grid">
            <?php foreach ($eventSteps as $st): ?>
              <div class="schedule-item">
                <span class="schedule-time"><?= e($st['step']) ?></span>
                <h3><?= e($st['title']) ?></h3>
                <p><?= e($st['desc']) ?></p>
              </div>
            <?php endforeach; ?>
          </div>
        </div>
      </section>
      <?php endif; ?>

      <?php if (!empty($eventRecipes)): ?>
      <section class="nro-panel" aria-label="Bảng Công Thức Đổi Quà <?= e($selectedShortLabel) ?>">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Bảng Công Thức Đổi Quà &amp; Nguyên Liệu — <?= e($selectedShortLabel) ?></h2>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">Khớp 100% cơ chế Server</span>
        </div>
        <div class="nro-panel-body">
          <div class="nro-table-wrap">
            <table class="nro-table">
              <thead>
                <tr>
                  <th style="width:190px;">NPC / Nơi thực hiện</th>
                  <th>Nguyên liệu yêu cầu</th>
                  <th>Phần thưởng nhận được</th>
                  <th class="col-num" style="width:130px;">Điểm Đua Top</th>
                </tr>
              </thead>
              <tbody>
                <?php foreach ($eventRecipes as $rc): ?>
                  <tr>
                    <td><strong><?= e($rc['npc']) ?></strong></td>
                    <td><?= e($rc['inputs']) ?></td>
                    <td><?= e($rc['outputs']) ?></td>
                    <td class="col-num"><strong style="color:var(--cta);"><?= e($rc['points']) ?></strong></td>
                  </tr>
                <?php endforeach; ?>
              </tbody>
            </table>
          </div>
        </div>
      </section>
      <?php endif; ?>

      <?php if (!empty($eventPointRules) || !empty($eventNotes) || ($isChristmas && !empty($eventWishes))): ?>
      <section class="nro-panel" aria-label="Cách Tính Điểm Đua Top và Lưu Ý">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Cách Tính Điểm Đua Top &amp; Lưu Ý Quan Trọng</h2>
          <a class="nro-panel-link" href="dua-top.php">Xem BXH Đua Top →</a>
        </div>
        <div class="nro-panel-body">
          <?php if (!empty($eventPointRules)): ?>
            <div class="nro-table-wrap" style="margin-bottom:14px;">
              <table class="nro-table">
                <thead>
                  <tr>
                    <th>Hoạt động cộng điểm Đua Top</th>
                    <th class="col-num" style="width:160px;">Điểm cộng</th>
                  </tr>
                </thead>
                <tbody>
                  <?php foreach ($eventPointRules as $pr): ?>
                    <tr>
                      <td><?= e($pr['action']) ?></td>
                      <td class="col-num"><strong style="color:var(--cta);"><?= e($pr['points']) ?></strong></td>
                    </tr>
                  <?php endforeach; ?>
                </tbody>
              </table>
            </div>
          <?php endif; ?>

          <?php if ($isChristmas && !empty($eventWishes)): ?>
            <div class="parchment-box" style="margin-bottom:14px;border-color:#0284c7;background:#f0f9ff;">
              <h3 style="font-size:15.5px;color:#0c4a6e;margin-bottom:8px;">5 Điều Ước Rồng Băng (Ngọc Rồng Băng 1–7 Sao: 925–931)</h3>
              <ul style="margin:0;padding-left:18px;font-size:13.5px;color:#0f172a;line-height:1.68;">
                <?php foreach ($eventWishes as $w): ?>
                  <li><?= e($w) ?></li>
                <?php endforeach; ?>
              </ul>
              <div style="margin-top:8px;font-size:12.5px;color:#0369a1;font-weight:600;">
                Điều kiện: Gọi tại map ngoài 3 Làng (0, 7, 14) · 5 phút chọn điều ước · Hồi chiêu 10 phút · +10 điểm Đua Top mỗi lần triệu hồi.
              </div>
            </div>
          <?php endif; ?>

          <?php if (!empty($eventNotes)): ?>
            <div class="parchment-box">
              <h3 style="font-size:15px;color:var(--wood-dark);margin-bottom:6px;">Lưu ý quan trọng khi tham gia</h3>
              <ul style="margin:0;padding-left:18px;font-size:13.5px;color:var(--ink-muted);line-height:1.68;">
                <?php foreach ($eventNotes as $nt): ?>
                  <li><?= e($nt) ?></li>
                <?php endforeach; ?>
              </ul>
            </div>
          <?php endif; ?>
        </div>
      </section>
      <?php endif; ?>

      <?php if (!empty($eventQuests)): ?>
      <section class="nro-panel" aria-label="Danh sách nhiệm vụ sự kiện">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Hoạt Động &amp; Nhiệm Vụ <?= e($selectedShortLabel) ?></h2>
        </div>
        <div class="nro-panel-body">
          <div class="tab-bar tab-bar-sub" id="questFilterBar" role="tablist">
            <button type="button" class="tab-link is-active" data-qcat="all">Tất cả (<?= count($eventQuests) ?>)</button>
            <button type="button" class="tab-link" data-qcat="monster">Săn Quái</button>
            <button type="button" class="tab-link" data-qcat="dungeon">Phó Bản &amp; Đổi Quà</button>
            <button type="button" class="tab-link" data-qcat="boss">Săn Boss</button>
          </div>

          <div class="quest-grid" id="questGrid">
            <?php foreach ($eventQuests as $q): ?>
              <article class="quest-card" data-qitem="<?= e($q['cat']) ?>">
                <div class="quest-card-head">
                  <span class="rank-badge"><?= e($q['code']) ?></span>
                  <span class="planet-pill <?= e($q['badge']) ?>"><?= e($q['diff']) ?></span>
                </div>
                <h3><?= e($q['title']) ?></h3>
                <p><strong>Vị trí:</strong> <?= e($q['location']) ?></p>
                <p><?= e($q['detail']) ?></p>
                <div class="quest-meta-row">
                  <span style="color:var(--cta);"><?= e($q['reward']) ?></span>
                  <span>·</span>
                  <span><?= e($q['limit']) ?></span>
                </div>
              </article>
            <?php endforeach; ?>
          </div>
        </div>
      </section>
      <?php endif; ?>

      <div class="nro-toast" id="evToast" role="status" aria-live="polite"></div>

      <script>
        (function () {
          var basePoints = <?= (int)$totalEventPoints ?>;
          var targetPoints = <?= (int)$targetSnow ?>;
          var bonusPoints = 0;

          var evToast = document.getElementById('evToast');
          var evToastTimer = null;
          function showToast(msg) {
            if (!evToast) return;
            evToast.textContent = msg;
            evToast.classList.add('is-show');
            clearTimeout(evToastTimer);
            evToastTimer = setTimeout(function () { evToast.classList.remove('is-show'); }, 2000);
          }

          function copyGiftCode(code, btn) {
            function markDone() {
              showToast('Đã sao chép GiftCode: ' + code);
              if (btn) {
                var span = btn.querySelector('span');
                var oldText = span ? span.textContent : btn.textContent;
                btn.classList.add('is-copied');
                if (span) { span.textContent = 'Đã chép'; } else { btn.textContent = 'Đã chép'; }
                clearTimeout(btn._copyTimer);
                btn._copyTimer = setTimeout(function () {
                  btn.classList.remove('is-copied');
                  if (span) { span.textContent = oldText; } else { btn.textContent = oldText; }
                }, 1600);
              }
            }

            function fallback() {
              var ta = document.createElement('textarea');
              ta.value = code;
              ta.setAttribute('readonly', '');
              ta.style.position = 'fixed';
              ta.style.opacity = '0';
              document.body.appendChild(ta);
              ta.select();
              try {
                document.execCommand('copy');
                markDone();
              } catch (err) {
                showToast('Mã: ' + code);
              }
              ta.remove();
            }

            if (navigator.clipboard && navigator.clipboard.writeText) {
              navigator.clipboard.writeText(code).then(markDone).catch(fallback);
            } else {
              fallback();
            }
          }

          document.querySelectorAll('[data-copy-code]').forEach(function (btn) {
            btn.addEventListener('click', function () {
              var code = btn.getAttribute('data-copy-code') || '';
              if (code) copyGiftCode(code, btn);
            });
          });

          var smPctText = document.getElementById('smPctText');
          var smSnowText = document.getElementById('smSnowText');
          var smFillImg = document.getElementById('smFillImg');
          var smLine = document.getElementById('smLine');
          var smLineText = document.getElementById('smLineText');
          var smSideBar = document.getElementById('smSideBar');
          var smSlider = document.getElementById('smSlider');
          var topBar = document.getElementById('eventTopBar');
          var topPct = document.getElementById('eventTopPct');
          var presetBtns = document.querySelectorAll('[data-sm-preset]');
          var milestoneCards = document.querySelectorAll('#smMilestones [data-threshold]');

          function fmt(n) { return Number(n || 0).toLocaleString('vi-VN'); }

          function updateSnowman(pct, totalSnow) {
            if (!smPctText || !smFillImg || !smLine || targetPoints <= 0) return;
            pct = Math.min(100, Math.max(0, Number(pct.toFixed(1))));
            var topClip = Math.max(0, Number((100 - pct).toFixed(1)));
            smPctText.textContent = pct + '% Full Màu';
            if (smSnowText) smSnowText.textContent = fmt(totalSnow) + ' / ' + fmt(targetPoints);
            smFillImg.style.clipPath = 'inset(' + topClip + '% 0% 0% 0%)';
            smLine.style.bottom = pct + '%';
            if (smLineText) smLineText.textContent = pct + '%';
            if (smSideBar) smSideBar.style.width = pct + '%';
            if (smSlider) smSlider.value = Math.round(pct);
            if (topBar) topBar.style.width = pct + '%';
            if (topPct) topPct.textContent = pct + '%';

            milestoneCards.forEach(function (card) {
              var th = Number(card.getAttribute('data-threshold'));
              var ok = pct >= th;
              card.classList.toggle('is-unlocked', ok);
              var st = card.querySelector('.ms-status');
              if (st) st.textContent = ok ? 'Đã mở' : 'Chưa đạt';
            });
          }

          presetBtns.forEach(function (btn) {
            btn.addEventListener('click', function () {
              presetBtns.forEach(function (b) { b.classList.toggle('is-active', b === btn); });
              var val = btn.getAttribute('data-sm-preset');
              if (val === 'live') {
                var total = basePoints + bonusPoints;
                updateSnowman((total / targetPoints) * 100, total);
              } else {
                var p = Number(val);
                updateSnowman(p, Math.round((p / 100) * targetPoints));
              }
            });
          });

          if (smSlider) {
            smSlider.addEventListener('input', function () {
              var p = Number(smSlider.value);
              presetBtns.forEach(function (b) { b.classList.remove('is-active'); });
              updateSnowman(p, Math.round((p / 100) * targetPoints));
            });
          }

          var addBtn = document.getElementById('smDemoAdd');
          if (addBtn) {
            addBtn.addEventListener('click', function () {
              bonusPoints += 5000;
              var total = basePoints + bonusPoints;
              presetBtns.forEach(function (b) { b.classList.toggle('is-active', b.getAttribute('data-sm-preset') === 'live'); });
              updateSnowman((total / targetPoints) * 100, total);
            });
          }

          var qBtns = document.querySelectorAll('#questFilterBar [data-qcat]');
          var qCards = document.querySelectorAll('#questGrid [data-qitem]');
          qBtns.forEach(function (btn) {
            btn.addEventListener('click', function () {
              var cat = btn.getAttribute('data-qcat');
              qBtns.forEach(function (b) { b.classList.toggle('is-active', b === btn); });
              qCards.forEach(function (c) {
                c.style.display = (cat === 'all' || c.getAttribute('data-qitem') === cat) ? '' : 'none';
              });
            });
          });
        })();
      </script>
<?php
require dirname(__DIR__) . '/includes/portal_footer.php';
