<?php
require_once __DIR__ . '/includes/bootstrap.php';
require_once __DIR__ . '/includes/forum_service.php';

$pageTitle = 'Diễn Đàn Cộng Đồng - ' . SITE_TITLE;
$activeNav = 'forum';
$showHomeBanner = false;
$extraHeadHtml = '<link rel="stylesheet" href="view/static/css/forum-epic.css?v=2">';

$flashError = '';
$composerOpen = false;

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST' && ($_POST['action'] ?? '') === 'create_post') {
    $composerOpen = true;
    if (!$currentUser) {
        $flashError = 'Vui lòng đăng nhập để đăng bài trên diễn đàn.';
    } elseif (!verify_csrf($_POST['csrf_token'] ?? null)) {
        $flashError = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn. Vui lòng thử lại.';
    } elseif (!$pdo) {
        $flashError = 'Không thể kết nối cơ sở dữ liệu.';
    } else {
        $rl = rate_limit_check('forum_post', (string)$currentUser['id']);
        if (!empty($rl['blocked'])) {
            $flashError = 'Bạn đăng bài hơi nhanh! Vui lòng chờ ' . max(1, (int)$rl['retry_after']) . ' giây.';
        } else {
            $res = forum_create_post(
                $pdo,
                $currentUser,
                (string)($_POST['tieude'] ?? ''),
                (string)($_POST['noidung'] ?? ''),
                (int)($_POST['theloai'] ?? 0),
                !empty($_POST['ghimbai'])
            );
            if ($res['ok']) {
                rate_limit_hit('forum_post', (string)$currentUser['id']);
                header('Location: bai-viet.php?id=' . (int)$res['id'] . '&created=1');
                exit;
            }
            $flashError = (string)$res['error'];
        }
    }
}

$catParam = $_GET['cat'] ?? '';
$selectedCat = null;
if ($catParam !== '' && in_array((string)$catParam, ['0', '1', '2', '3'], true)) {
    $selectedCat = (int)$catParam;
}
$searchQ = trim((string)($_GET['q'] ?? ''));
$page = max(1, (int)($_GET['page'] ?? 1));

$stats = forum_get_stats($pdo);
$list = forum_list_posts($pdo, $selectedCat, $searchQ, $page, 12);
$items = $list['items'];
$categories = forum_categories();

$pinnedItems = [];
$regularItems = [];
if ($selectedCat === null && $searchQ === '' && $list['page'] === 1) {
    foreach ($items as $it) {
        if ((int)$it['ghimbai'] === 1) {
            $pinnedItems[] = $it;
        } else {
            $regularItems[] = $it;
        }
    }
} else {
    $regularItems = $items;
}

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="fx-hero" aria-label="Diễn đàn <?= e(SERVER_NAME) ?>">
        <div class="fx-hero-halo" aria-hidden="true"></div>
        <div class="fx-embers" id="fxEmbers" aria-hidden="true"></div>
        <div class="fx-hero-grid">
          <div>
            <span class="fx-hero-kicker">🐉 Trạm Thông Tin &amp; Cộng Đồng Chính Thức</span>
            <h1 class="fx-hero-title">Diễn Đàn <?= e(SERVER_NAME) ?></h1>
            <p class="fx-hero-sub">Cập nhật nóng tính năng mới, cẩm nang săn Boss 120 Tỷ, Phó bản Giải Cứu Mị Nương, Giftcode thật &amp; thảo luận chiến thuật cùng cộng đồng 3 hành tinh.</p>
            <div class="fx-hero-stats">
              <span class="fx-stat-pill">📜 <strong class="num"><?= format_vn_number($stats['posts']) ?></strong> bài viết</span>
              <span class="fx-stat-pill">🔥 <strong class="num"><?= format_vn_number($stats['pinned']) ?></strong> bài ghim</span>
              <span class="fx-stat-pill">❤️ <strong class="num"><?= format_vn_number($stats['likes']) ?></strong> lượt thích</span>
              <span class="fx-stat-pill">💬 <strong class="num"><?= format_vn_number($stats['comments']) ?></strong> bình luận</span>
            </div>
            <div class="fx-hero-actions">
              <?php if ($currentUser): ?>
                <button type="button" class="fx-btn-fire" id="toggleComposerBtn">✍️ Đăng Bài Mới</button>
              <?php else: ?>
                <a class="fx-btn-fire" href="dang-nhap.php?redirect=dien-dan.php">🔑 Đăng Nhập Để Đăng Bài</a>
              <?php endif; ?>
              <a class="fx-btn-ghost" href="noel/index.php">❄️ Sự Kiện Live</a>
              <a class="fx-btn-ghost" href="bang-xep-hang.php">🏆 Bảng Xếp Hạng</a>
            </div>
          </div>

          <div class="fx-hero-showcase" aria-hidden="true">
            <div class="fx-gif-orb">
              <img src="images/gif/gif_supber_kame_VIP.gif" alt="">
              <span>Super Kame</span>
            </div>
            <div class="fx-gif-orb">
              <img src="images/gif/gif_gif_Saiyain_VIP.gif" alt="">
              <span>Siêu Xayda</span>
            </div>
            <div class="fx-gif-orb">
              <img src="images/gif/gif_maphongba_VIP.gif" alt="">
              <span>Ma Phong Ba</span>
            </div>
          </div>
        </div>
      </section>

      <?php if (!empty($_GET['hidden'])): ?>
        <div class="fx-callout fx-callout-tip" style="margin-bottom:14px;">
          <div class="fx-callout-body">✅ Đã ẩn bài viết khỏi diễn đàn thành công.</div>
        </div>
      <?php endif; ?>

      <?php if ($flashError !== ''): ?>
        <div class="fx-callout fx-callout-warn" style="margin-bottom:14px;">
          <div class="fx-callout-title">⚠️ Không thể đăng bài</div>
          <div class="fx-callout-body"><?= e($flashError) ?></div>
        </div>
      <?php endif; ?>

      <?php if ($currentUser): ?>
        <section id="forumComposer" class="fx-composer<?= $composerOpen ? ' is-open' : '' ?>" aria-label="Đăng bài viết mới">
          <h3>✍️ Tạo Bài Viết Mới</h3>
          <form method="post" action="dien-dan.php">
            <?= csrf_field() ?>
            <input type="hidden" name="action" value="create_post">
            <div class="fx-field">
              <label for="postTitle">Tiêu đề (5–160 ký tự)</label>
              <input id="postTitle" type="text" name="tieude" maxlength="160" required placeholder="Ví dụ: Kinh nghiệm săn Dark King Fu map 163..." value="<?= e($_POST['tieude'] ?? '') ?>">
            </div>
            <div class="fx-field">
              <label for="postCat">Chuyên mục</label>
              <select id="postCat" name="theloai">
                <?php foreach ($categories as $cid => $meta): ?>
                  <?php if (in_array($cid, [1, 3], true) && empty($currentUser['is_admin'])) { continue; } ?>
                  <option value="<?= (int)$cid ?>"<?= ((int)($_POST['theloai'] ?? 0) === $cid) ? ' selected' : '' ?>>
                    <?= e($meta['icon'] . ' ' . $meta['label']) ?>
                  </option>
                <?php endforeach; ?>
              </select>
            </div>
            <div class="fx-field">
              <label for="postBody">Nội dung (hỗ trợ `## Tiêu đề`, `**in đậm**`, `` `code` ``, `- danh sách`, `&gt; [!TIP] mẹo`)</label>
              <textarea id="postBody" name="noidung" maxlength="15000" required placeholder="Chia sẻ hướng dẫn, chiến thuật hoặc câu hỏi của bạn..."><?= e($_POST['noidung'] ?? '') ?></textarea>
            </div>
            <?php if (!empty($currentUser['is_admin'])): ?>
              <div class="fx-field" style="display:flex;align-items:center;gap:8px;">
                <input id="postPin" type="checkbox" name="ghimbai" value="1"<?= !empty($_POST['ghimbai']) ? ' checked' : '' ?>>
                <label for="postPin" style="margin:0;cursor:pointer;">🔥 Ghim bài này lên đầu diễn đàn (Admin)</label>
              </div>
            <?php endif; ?>
            <div style="display:flex;flex-wrap:wrap;gap:10px;">
              <button type="submit" class="fx-btn-fire">🚀 Đăng Bài Ngay</button>
              <button type="button" class="fx-btn-ghost" id="closeComposerBtn" style="color:#561d00;border-color:#c98842;">Đóng</button>
            </div>
          </form>
        </section>
      <?php endif; ?>

      <div class="fx-toolbar">
        <nav class="fx-cats" aria-label="Lọc chuyên mục">
          <a class="fx-cat-pill<?= $selectedCat === null ? ' is-active' : '' ?>" href="dien-dan.php">
            <span>🌟 Tất Cả</span>
            <span class="fx-cat-count"><?= (int)$stats['posts'] ?></span>
          </a>
          <?php foreach ($categories as $cid => $meta): ?>
            <a class="fx-cat-pill<?= $selectedCat === $cid ? ' is-active' : '' ?>" href="dien-dan.php?cat=<?= (int)$cid ?>">
              <span><?= e($meta['icon'] . ' ' . $meta['short']) ?></span>
              <span class="fx-cat-count"><?= (int)($stats['by_cat'][$cid] ?? 0) ?></span>
            </a>
          <?php endforeach; ?>
        </nav>

        <form class="fx-search-form" method="get" action="dien-dan.php">
          <?php if ($selectedCat !== null): ?>
            <input type="hidden" name="cat" value="<?= (int)$selectedCat ?>">
          <?php endif; ?>
          <input type="text" name="q" placeholder="Tìm Boss, sự kiện, code..." value="<?= e($searchQ) ?>" aria-label="Tìm kiếm bài viết">
          <button type="submit">🔍 Tìm</button>
        </form>
      </div>

      <?php if (!empty($pinnedItems)): ?>
        <section aria-label="Bài viết được ghim" style="margin-bottom:20px;">
          <div class="fx-sec-head">
            <h2 class="fx-sec-title">🔥 Thông Báo &amp; Cẩm Nang Nổi Bật</h2>
          </div>
          <div class="fx-post-grid">
            <?php foreach ($pinnedItems as $idx => $post): ?>
              <?php $cm = forum_category_meta((int)$post['theloai']); ?>
              <a class="fx-card is-pinned" style="--i:<?= $idx ?>" href="bai-viet.php?id=<?= (int)$post['id'] ?>">
                <div class="fx-card-top">
                  <span class="fx-badge fx-badge-pin">🔥 GHIM HOT</span>
                  <span class="fx-badge fx-badge-<?= e($cm['tone']) ?>"><?= e($cm['icon'] . ' ' . $cm['short']) ?></span>
                </div>
                <h3 class="fx-card-title"><?= e($post['tieude']) ?></h3>
                <p class="fx-card-excerpt"><?= e(forum_excerpt((string)$post['noidung'], 140)) ?></p>
                <div class="fx-card-foot">
                  <span class="fx-author">
                    <?php if (strtolower((string)$post['username']) === 'admin'): ?>
                      <span class="fx-admin-tag">👑 ADMIN</span>
                    <?php endif; ?>
                    <span><?= e($post['username']) ?></span>
                    <span>· <?= e(forum_time_ago((string)$post['created_at'])) ?></span>
                  </span>
                  <span class="fx-metrics">
                    <span>❤️ <?= (int)$post['likes'] ?></span>
                    <span>💬 <?= (int)$post['comment_count'] ?></span>
                  </span>
                </div>
              </a>
            <?php endforeach; ?>
          </div>
        </section>
      <?php endif; ?>

      <section aria-label="Danh sách bài viết">
        <div class="fx-sec-head">
          <h2 class="fx-sec-title">
            <?php if ($searchQ !== ''): ?>
              🔎 Kết quả cho "<?= e($searchQ) ?>" (<?= (int)$list['total'] ?>)
            <?php elseif ($selectedCat !== null): ?>
              <?= e($categories[$selectedCat]['icon'] . ' ' . $categories[$selectedCat]['label']) ?> (<?= (int)$list['total'] ?>)
            <?php else: ?>
              ⚔️ Cẩm Nang, Boss &amp; Thảo Luận Mới Nhất
            <?php endif; ?>
          </h2>
          <?php if ($searchQ !== '' || $selectedCat !== null): ?>
            <a class="nro-panel-link" href="dien-dan.php">Xem tất cả</a>
          <?php endif; ?>
        </div>

        <?php if (empty($regularItems) && empty($pinnedItems)): ?>
          <div class="fx-empty">
            <p style="font-size:16px;font-weight:800;margin:0 0 6px;">Chưa tìm thấy bài viết phù hợp</p>
            <p style="margin:0;">Thử từ khóa khác hoặc quay lại danh sách <a href="dien-dan.php"><strong>tất cả bài viết</strong></a>.</p>
          </div>
        <?php elseif (!empty($regularItems)): ?>
          <div class="fx-post-grid">
            <?php foreach ($regularItems as $idx => $post): ?>
              <?php $cm = forum_category_meta((int)$post['theloai']); ?>
              <a class="fx-card<?= (int)$post['ghimbai'] === 1 ? ' is-pinned' : '' ?>" style="--i:<?= $idx ?>" href="bai-viet.php?id=<?= (int)$post['id'] ?>">
                <div class="fx-card-top">
                  <?php if ((int)$post['ghimbai'] === 1): ?>
                    <span class="fx-badge fx-badge-pin">🔥 GHIM</span>
                  <?php endif; ?>
                  <span class="fx-badge fx-badge-<?= e($cm['tone']) ?>"><?= e($cm['icon'] . ' ' . $cm['short']) ?></span>
                </div>
                <h3 class="fx-card-title"><?= e($post['tieude']) ?></h3>
                <p class="fx-card-excerpt"><?= e(forum_excerpt((string)$post['noidung'], 140)) ?></p>
                <div class="fx-card-foot">
                  <span class="fx-author">
                    <?php if (strtolower((string)$post['username']) === 'admin'): ?>
                      <span class="fx-admin-tag">👑 ADMIN</span>
                    <?php endif; ?>
                    <span><?= e($post['username']) ?></span>
                    <span>· <?= e(forum_time_ago((string)$post['created_at'])) ?></span>
                  </span>
                  <span class="fx-metrics">
                    <span>❤️ <?= (int)$post['likes'] ?></span>
                    <span>💬 <?= (int)$post['comment_count'] ?></span>
                  </span>
                </div>
              </a>
            <?php endforeach; ?>
          </div>
        <?php endif; ?>

        <?php if ($list['pages'] > 1): ?>
          <nav style="display:flex;justify-content:center;gap:8px;margin:16px 0;" aria-label="Phân trang">
            <?php for ($p = 1; $p <= $list['pages']; $p++): ?>
              <?php
                $qs = http_build_query(array_filter([
                    'cat' => $selectedCat,
                    'q' => $searchQ !== '' ? $searchQ : null,
                    'page' => $p > 1 ? $p : null,
                ], static fn($v) => $v !== null));
              ?>
              <a class="fx-cat-pill<?= $p === $list['page'] ? ' is-active' : '' ?>" href="dien-dan.php<?= $qs !== '' ? '?' . e($qs) : '' ?>"><?= $p ?></a>
            <?php endfor; ?>
          </nav>
        <?php endif; ?>
      </section>
<?php
$extraBodyJs = <<<'HTML'
<script>
(function () {
  var box = document.getElementById('fxEmbers');
  if (box && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    for (var i = 0; i < 20; i++) {
      var dot = document.createElement('span');
      dot.className = 'fx-ember';
      var size = 3 + Math.random() * 5;
      dot.style.width = size + 'px';
      dot.style.height = size + 'px';
      dot.style.left = (Math.random() * 100) + '%';
      dot.style.setProperty('--dur', (3.2 + Math.random() * 3.8).toFixed(2) + 's');
      dot.style.setProperty('--delay', (Math.random() * 4.5).toFixed(2) + 's');
      dot.style.setProperty('--drift', ((Math.random() - 0.5) * 44).toFixed(0) + 'px');
      box.appendChild(dot);
    }
  }
  var composer = document.getElementById('forumComposer');
  var openBtn = document.getElementById('toggleComposerBtn');
  var closeBtn = document.getElementById('closeComposerBtn');
  if (composer && openBtn) {
    openBtn.addEventListener('click', function () {
      composer.classList.toggle('is-open');
      if (composer.classList.contains('is-open')) {
        composer.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
    });
  }
  if (composer && closeBtn) {
    closeBtn.addEventListener('click', function () {
      composer.classList.remove('is-open');
    });
  }
})();
</script>
HTML;
require __DIR__ . '/includes/portal_footer.php';
?>
