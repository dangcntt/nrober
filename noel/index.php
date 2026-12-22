<?php
require_once dirname(__DIR__) . '/includes/bootstrap.php';

$topEvent = get_top_sukien($pdo, 10);
$totalEventPoints = 0;
foreach ($topEvent as $r) {
    $totalEventPoints += (int)$r['point_sukien'];
}
$top1Name = !empty($topEvent) ? (string)$topEvent[0]['name'] : 'Chưa có';
$top1Point = !empty($topEvent) ? (int)$topEvent[0]['point_sukien'] : 0;

$displayName = $currentUser ? (!empty($currentUser['player']) ? $currentUser['player']['name'] : $currentUser['username']) : $top1Name;
$displayPoints = $currentUser && !empty($currentUser['player']) ? (int)$currentUser['player']['point_sukien'] : $top1Point;

$targetSnow = 200000;
$fillPercent = $targetSnow > 0 ? min(100, max(0, round(($totalEventPoints / $targetSnow) * 100, 1))) : 0;

$pageTitle = 'Sự Kiện Giáng Sinh - ' . SITE_TITLE;
$activeNav = 'event';
$assetPrefix = '../';

$milestones = [
    [
        'pct' => 10,
        'threshold' => 20000,
        'title' => 'Mốc 1: Khởi Tạo Khung Tuyết',
        'code' => 'xxxxxx',
        'gifts' => [
            ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '1 Hộp Gokuday Vip 2025'],
            ['img' => 'assets/aistudio/HopCadic.png', 'text' => '5 Hộp Cadic'],
        ],
    ],
    [
        'pct' => 25,
        'threshold' => 50000,
        'title' => 'Mốc 2: Choàng Khăn Đỏ & Mũ Noel',
        'code' => 'xxxxxx',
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
        'code' => 'xxxxxx',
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
        'code' => 'xxxxxx',
        'gifts' => [
            ['img' => 'assets/aistudio/CoCayThong3.png', 'text' => 'Cờ Cây Thông Mới 365 ngày'],
            ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '6 Hộp Gokuday Vip 2025'],
            ['img' => 'assets/aistudio/HopCadic.png', 'text' => '20 Hộp Cadic'],
        ],
    ],
];

$quests = [
    [
        'code' => 'NV-01',
        'cat' => 'monster',
        'diff' => 'Dễ',
        'badge' => 'planet-namek',
        'title' => 'Tuần Tra Cánh Đồng Tuyết & Hang Băng',
        'location' => 'Hang Băng, Thung Lũng Đá, Cánh Đồng Tuyết (Cold)',
        'detail' => 'Hạ quái vật có chữ [Tuyết] có 35% tỷ lệ rơi Bông Tuyết Tinh Khiết.',
        'reward' => '40 Tuyết / lượt',
        'limit' => '10 lượt / ngày',
    ],
    [
        'code' => 'NV-02',
        'cat' => 'dungeon',
        'diff' => 'Trung bình',
        'badge' => 'planet-earth',
        'title' => 'Giải Cứu Xe Tuần Lộc Tại Doanh Trại Độc Nhãn',
        'location' => 'Doanh Trại Độc Nhãn — Rừng Bamboo',
        'detail' => 'Hoàn thành vượt ải trước 15 phút nhận rương Bông Tuyết tại Tầng Thượng.',
        'reward' => '120 Tuyết / lượt',
        'limit' => '3 lượt / ngày',
    ],
    [
        'code' => 'NV-03',
        'cat' => 'boss',
        'diff' => 'Khó',
        'badge' => 'planet-saiyan',
        'title' => 'Khiêu Chiến Boss Hiệp Sĩ Tuyết & Cooler Băng Giá',
        'location' => 'Đảo Kame, Núi Khỉ Đỏ, Thành Phố Phía Đông (10h, 14h, 19h, 21h30)',
        'detail' => 'Kết liễu nhận 250 Bông Tuyết; gây trên 5% sát thương nhận 80 Bông Tuyết.',
        'reward' => '250 Tuyết / lượt',
        'limit' => '4 lượt / ngày',
    ],
    [
        'code' => 'NV-04',
        'cat' => 'dungeon',
        'diff' => 'Trung bình',
        'badge' => 'planet-earth',
        'title' => 'Chinh Phục Bản Đồ Kho Báu Mùa Đông',
        'location' => 'Đảo Kame — Gặp NPC Quy Lão Tiên Sinh',
        'detail' => 'Hạ Thuyền Trưởng Băng Hải Tặc rơi 100% Túi Bông Tuyết Lớn.',
        'reward' => '150 Tuyết / lượt',
        'limit' => '2 lượt / ngày',
    ],
    [
        'code' => 'NV-05',
        'cat' => 'monster',
        'diff' => 'Dễ',
        'badge' => 'planet-namek',
        'title' => 'Giao Quà Cùng Ông Già Noel Liên Hành Tinh',
        'location' => 'Đảo Kame → Làng Mori → Làng Kakarot',
        'detail' => 'Hộ tống túi quà an toàn qua 3 trạm; khung 18h–20h nhân đôi điểm cống hiến.',
        'reward' => '90 Tuyết / lượt',
        'limit' => '5 lượt / ngày',
    ],
];

require dirname(__DIR__) . '/includes/portal_header.php';
?>
      <section class="nro-panel" aria-label="Sự kiện Giáng Sinh <?= e(SERVER_NAME) ?>">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Sự Kiện Giáng Sinh — Đại Hội Bông Tuyết</h1>
          <span class="num" style="font-size:12.5px;color:#ffd480;font-weight:700;">19/12/2026 → 17/01/2027</span>
        </div>

        <div class="nro-panel-body">
          <div class="event-nav-tabs">
            <a class="tab-link is-active" href="index.php">Nhiệm Vụ &amp; Người Tuyết</a>
            <a class="tab-link" href="dua-top.php">Đua Top &amp; Phần Quà</a>
            <a class="tab-link" href="../bang-xep-hang.php?tab=sukien">BXH Sự Kiện Server</a>
          </div>

          <div class="hero-grid">
            <div class="hero-banner-card">
              <img class="hero-banner-img" src="../images/bannerNoelQ.png" alt="Banner Giáng Sinh <?= e(SERVER_NAME) ?>">
              <div class="hero-banner-footer">
                <div>
                  <div style="font-family:var(--font-display);font-size:20px;font-weight:800;color:#fff6e0;">Chung tay đắp Người Tuyết Toàn Server</div>
                  <p class="hero-sub">Thu thập Bông Tuyết giao nộp tại Quy Lão để mở khóa 4 mốc GiftCode toàn máy chủ.</p>
                </div>
                <a class="btn btn-gold" href="dua-top.php">Xem Đua Top Noel</a>
              </div>
            </div>

            <div class="dl-hub">
              <div class="event-player-strip" style="border-width:1.5px;">
                <div class="event-player-info">
                  <div class="event-avatar">
                    <img src="../external/forum.ngocrongonline.com/avatar/small3897.png" alt="<?= e($displayName) ?>">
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
                  <div style="font-size:11.5px;color:var(--ink-muted);font-weight:600;">Điểm cống hiến</div>
                  <div class="event-score-val"><?= format_vn_number($displayPoints) ?></div>
                </div>
              </div>

              <div class="parchment-box" style="padding:12px 14px;">
                <div style="display:flex;justify-content:space-between;font-size:13px;font-weight:700;color:var(--wood-dark);">
                  <span>Bông tuyết toàn server</span>
                  <span class="num"><?= format_vn_number($totalEventPoints) ?> / <?= format_vn_number($targetSnow) ?></span>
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
        </div>
      </section>

      <section class="nro-panel" aria-label="Hoạt ảnh Đắp Người Tuyết Full Màu">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Đắp Người Tuyết Full Màu &amp; 4 Mốc GiftCode</h2>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;">Nộp tại NPC Quy Lão</span>
        </div>
        <div class="nro-panel-body">
          <div class="snowman-grid">
            <div class="snowman-arena">
              <div class="snowman-arena-head">
                <div>
                  <div style="font-size:12px;color:rgba(255,248,234,0.8);">Toàn Máy Chủ (Liên Vũ Trụ)</div>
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
                  <img class="snowman-img-base" src="assets/aistudio/Small16436_320x4201.png?v2" alt="">
                  <img id="smFillImg" class="snowman-img-fill" src="assets/aistudio/Small16436_320x4201.png?v2" alt="Người Tuyết Ngọc Rồng" style="clip-path: inset(<?= max(0, 100 - $fillPercent) ?>% 0% 0% 0%);">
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
                  Mỗi Bông Tuyết chiến binh nộp cho <strong style="color:var(--wood-dark);">Quy Lão</strong> trong game đều cộng trực tiếp vào quỹ tuyết chung. Khi đạt từng mốc, toàn bộ cư dân đều nhận GiftCode tương ứng.
                </p>
                <div class="power-bar-track" style="height:12px;margin-top:10px;">
                  <div id="smSideBar" class="power-bar-fill" style="width:<?= $fillPercent ?>%;"></div>
                </div>
              </div>

              <div class="milestone-grid" id="smMilestones">
                <?php foreach ($milestones as $m): $unlocked = $fillPercent >= $m['pct']; ?>
                  <div class="milestone-card<?= $unlocked ? ' is-unlocked' : '' ?>" data-threshold="<?= (int)$m['pct'] ?>">
                    <div class="milestone-meta">
                      <span>Mốc <?= (int)$m['pct'] ?>% · <?= format_vn_number($m['threshold']) ?></span>
                      <span class="ms-status"><?= $unlocked ? 'Đã mở' : 'Chưa đạt' ?></span>
                    </div>
                    <h3><?= e($m['title']) ?></h3>
                    <?php foreach ($m['gifts'] as $g): ?>
                      <div class="gift-row">
                        <img src="<?= e($g['img']) ?>" alt="">
                        <span><?= e($g['text']) ?></span>
                      </div>
                    <?php endforeach; ?>
                    <div class="giftcode-line">GIFTCODE: <?= e($m['code']) ?></div>
                  </div>
                <?php endforeach; ?>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section class="nro-panel" aria-label="Hướng dẫn cách chơi">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Hướng Dẫn Thu Thập Bông Tuyết</h2>
          <a class="nro-panel-link" href="dua-top.php">Xem Quà Đua Top</a>
        </div>
        <div class="nro-panel-body">
          <div class="schedule-grid">
            <div class="schedule-item">
              <span class="schedule-time">Bước 1</span>
              <h3>Nhận nhiệm vụ Bò Mộng</h3>
              <p>Đăng nhập vào game <?= e(SERVER_NAME) ?> để nhận nhiệm vụ thu thập bông tuyết hằng ngày.</p>
            </div>
            <div class="schedule-item">
              <span class="schedule-time">Bước 2</span>
              <h3>Săn Bông Tuyết</h3>
              <p>Hoàn thành Dễ: 1 Bông Tuyết · Khó: 3 Bông Tuyết · Siêu Khó: 5 Bông Tuyết.</p>
            </div>
            <div class="schedule-item">
              <span class="schedule-time">Bước 3</span>
              <h3>Đắp Người Tuyết</h3>
              <p>Mang Bông Tuyết giao nộp tại NPC Quy Lão để cộng điểm Cống Hiến cá nhân &amp; server.</p>
            </div>
            <div class="schedule-item">
              <span class="schedule-time">Bước 4</span>
              <h3>Nhận Quà &amp; Đua Top</h3>
              <p>Mở khóa quà mốc 25%–100% toàn server và tranh giải Top 1–3 cuối sự kiện.</p>
            </div>
          </div>
        </div>
      </section>

      <section class="nro-panel" aria-label="Danh sách nhiệm vụ Bông Tuyết">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Danh Sách Nhiệm Vụ Bông Tuyết</h2>
        </div>
        <div class="nro-panel-body">
          <div class="tab-bar tab-bar-sub" id="questFilterBar" role="tablist">
            <button type="button" class="tab-link is-active" data-qcat="all">Tất cả (5)</button>
            <button type="button" class="tab-link" data-qcat="monster">Săn Quái Bản Đồ</button>
            <button type="button" class="tab-link" data-qcat="dungeon">Phó Bản &amp; Hoạt Động</button>
            <button type="button" class="tab-link" data-qcat="boss">Săn Boss Sự Kiện</button>
          </div>

          <div class="quest-grid" id="questGrid">
            <?php foreach ($quests as $q): ?>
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

      <script>
        (function () {
          var basePoints = <?= (int)$totalEventPoints ?>;
          var targetPoints = <?= (int)$targetSnow ?>;
          var bonusPoints = 0;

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
            pct = Math.min(100, Math.max(0, Number(pct.toFixed(1))));
            var topClip = Math.max(0, Number((100 - pct).toFixed(1)));
            smPctText.textContent = pct + '% Full Màu';
            smSnowText.textContent = fmt(totalSnow) + ' / ' + fmt(targetPoints);
            smFillImg.style.clipPath = 'inset(' + topClip + '% 0% 0% 0%)';
            smLine.style.bottom = pct + '%';
            smLineText.textContent = pct + '%';
            smSideBar.style.width = pct + '%';
            smSlider.value = Math.round(pct);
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

          // Quest Category Filter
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
