<?php
require_once __DIR__ . '/includes/bootstrap.php';
require_once __DIR__ . '/includes/forum_service.php';

$postId = (int)($_GET['id'] ?? $_POST['post_id'] ?? 0);
$post = forum_get_post($pdo, $postId);

$notice = '';
$errorMsg = '';

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST' && $pdo && $post) {
    $action = (string)($_POST['action'] ?? '');
    $isAjax = strtolower((string)($_SERVER['HTTP_X_REQUESTED_WITH'] ?? '')) === 'xmlhttprequest';

    if (!verify_csrf($_POST['csrf_token'] ?? null)) {
        if ($isAjax) {
            header('Content-Type: application/json; charset=UTF-8');
            echo json_encode(['ok' => false, 'error' => 'Phiên không hợp lệ, hãy tải lại trang.']);
            exit;
        }
        $errorMsg = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn.';
    } elseif ($action === 'like') {
        if (!$currentUser) {
            $res = ['ok' => false, 'require_login' => true, 'error' => 'Vui lòng đăng nhập để thả tim bài viết.'];
            if ($isAjax) {
                http_response_code(401);
                header('Content-Type: application/json; charset=UTF-8');
                echo json_encode($res);
                exit;
            }
            $errorMsg = (string)$res['error'];
        } else {
            $rl = forum_like_rate_limit_check((int)$currentUser['id'], 30, 60);
            if (!empty($rl['blocked'])) {
                $res = ['ok' => false, 'error' => 'Bạn thao tác thích hơi nhanh! Chờ ' . max(1, (int)$rl['retry_after']) . ' giây nhé.'];
                if ($isAjax) {
                    http_response_code(429);
                    header('Content-Type: application/json; charset=UTF-8');
                    echo json_encode($res);
                    exit;
                }
                $errorMsg = (string)$res['error'];
            } else {
                $res = forum_toggle_like($pdo, $postId, (int)$currentUser['id']);
                if (!empty($res['ok'])) {
                    forum_like_rate_limit_hit((int)$currentUser['id'], 60);
                }
                if ($isAjax) {
                    header('Content-Type: application/json; charset=UTF-8');
                    echo json_encode($res);
                    exit;
                }
                header('Location: bai-viet.php?id=' . $postId);
                exit;
            }
        }
    } elseif ($action === 'comment') {
        if (!$currentUser) {
            $errorMsg = 'Vui lòng đăng nhập để bình luận.';
        } else {
            $rl = rate_limit_check('forum_comment', (string)$currentUser['id']);
            if (!empty($rl['blocked'])) {
                $errorMsg = 'Bạn bình luận hơi nhanh! Chờ ' . max(1, (int)$rl['retry_after']) . ' giây nhé.';
            } else {
                $res = forum_add_comment($pdo, $currentUser, $postId, (string)($_POST['traloi'] ?? ''));
                if ($res['ok']) {
                    rate_limit_hit('forum_comment', (string)$currentUser['id']);
                    header('Location: bai-viet.php?id=' . $postId . '&commented=1#comments');
                    exit;
                }
                $errorMsg = (string)$res['error'];
            }
        }
    } elseif (in_array($action, ['admin_pin', 'admin_unpin', 'admin_hide'], true)) {
        $map = ['admin_pin' => 'pin', 'admin_unpin' => 'unpin', 'admin_hide' => 'hide'];
        $res = forum_admin_action($pdo, $currentUser ?? [], $postId, $map[$action]);
        if ($res['ok']) {
            if ($action === 'admin_hide') {
                header('Location: dien-dan.php?hidden=1');
                exit;
            }
            $notice = (string)$res['message'];
            $post = forum_get_post($pdo, $postId);
        } else {
            $errorMsg = (string)$res['error'];
        }
    }
}

if (!$post) {
    http_response_code(404);
    $pageTitle = 'Không tìm thấy bài viết - ' . SITE_TITLE;
    $activeNav = 'forum';
    $extraHeadHtml = '<link rel="stylesheet" href="view/static/css/forum-epic.css?v=2">';
    require __DIR__ . '/includes/portal_header.php';
    echo '<div class="fx-empty" style="margin:20px 0;"><h2>Không tìm thấy bài viết</h2><p>Bài viết có thể đã bị ẩn hoặc đường dẫn chưa đúng.</p><a class="fx-btn-fire" href="dien-dan.php" style="margin-top:10px;">← Quay về Diễn Đàn</a></div>';
    require __DIR__ . '/includes/portal_footer.php';
    exit;
}

$comments = forum_get_comments($pdo, $postId);
$related = forum_get_related_posts($pdo, $postId, (int)$post['theloai'], 4);
$catMeta = forum_category_meta((int)$post['theloai']);
$readMin = forum_reading_minutes((string)$post['noidung']);
$hasLiked = forum_has_liked($postId, $pdo, $currentUser ? (int)$currentUser['id'] : null);

if (!empty($_GET['created'])) {
    $notice = '🎉 Đăng bài thành công! Cảm ơn bạn đã đóng góp cho cộng đồng.';
} elseif (!empty($_GET['commented'])) {
    $notice = '💬 Đã gửi bình luận của bạn!';
}

$pageTitle = (string)$post['tieude'] . ' - Diễn Đàn ' . SERVER_NAME;
$activeNav = 'forum';
$showHomeBanner = false;
$canonicalUrl = rtrim((string)SITE_BASE_URL, '/') . '/bai-viet.php?id=' . $postId;
$metaDescription = forum_excerpt((string)$post['noidung'], 155);
$ogType = 'article';
$extraHeadHtml = '<link rel="stylesheet" href="view/static/css/forum-epic.css?v=2">';

require __DIR__ . '/includes/portal_header.php';
?>
      <div class="fx-progress-track" aria-hidden="true">
        <div class="fx-progress-bar" id="fxProgressBar"></div>
      </div>

      <div style="margin-bottom:12px;display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px;">
        <a class="fx-btn-ghost" href="dien-dan.php" style="color:#561d00;border-color:#c98842;background:#fff6e6;">← Quay về Diễn Đàn</a>
        <a class="fx-cat-pill" href="dien-dan.php?cat=<?= (int)$post['theloai'] ?>"><?= e($catMeta['icon'] . ' ' . $catMeta['label']) ?></a>
      </div>

      <?php if ($notice !== ''): ?>
        <div class="fx-callout fx-callout-tip" style="margin-bottom:14px;">
          <div class="fx-callout-body"><?= e($notice) ?></div>
        </div>
      <?php endif; ?>
      <?php if ($errorMsg !== ''): ?>
        <div class="fx-callout fx-callout-warn" style="margin-bottom:14px;">
          <div class="fx-callout-body"><?= e($errorMsg) ?></div>
        </div>
      <?php endif; ?>

      <article class="fx-article-shell">
        <header class="fx-article-hero">
          <div class="fx-hero-halo" aria-hidden="true"></div>
          <div class="fx-embers" id="fxEmbers" aria-hidden="true"></div>
          <div style="position:relative;z-index:2;display:flex;flex-wrap:wrap;gap:8px;">
            <?php if ((int)$post['ghimbai'] === 1): ?>
              <span class="fx-badge fx-badge-pin">🔥 GHIM HOT</span>
            <?php endif; ?>
            <span class="fx-badge fx-badge-<?= e($catMeta['tone']) ?>"><?= e($catMeta['icon'] . ' ' . $catMeta['short']) ?></span>
          </div>
          <h1 class="fx-article-title"><?= e($post['tieude']) ?></h1>
          <div class="fx-article-meta">
            <span class="fx-author">
              <?php if (strtolower((string)$post['username']) === 'admin'): ?>
                <span class="fx-admin-tag">👑 ADMIN</span>
              <?php endif; ?>
              <strong><?= e($post['username']) ?></strong>
            </span>
            <span>🕒 <?= e(forum_time_ago((string)$post['created_at'])) ?></span>
            <span>📖 ~<?= $readMin ?> phút đọc</span>
            <span>💬 <strong class="num"><?= count($comments) ?></strong> bình luận</span>
          </div>
        </header>

        <div class="fx-article-body">
          <?= forum_render_rich_content((string)$post['noidung']) ?>
        </div>

        <div class="fx-action-bar">
          <div style="display:flex;flex-wrap:wrap;align-items:center;gap:10px;">
            <form method="post" action="bai-viet.php?id=<?= $postId ?>" id="fxLikeForm" class="fx-like-wrap">
              <?= csrf_field() ?>
              <input type="hidden" name="action" value="like">
              <input type="hidden" name="post_id" value="<?= $postId ?>">
              <button type="submit" id="fxLikeBtn" class="fx-like-btn<?= $hasLiked ? ' is-liked' : '' ?>">
                <span id="fxLikeIcon"><?= $hasLiked ? '🔥' : '❤️' ?></span>
                <span>Thích</span>
                <span id="fxLikeCount" class="num"><?= (int)$post['likes'] ?></span>
              </button>
            </form>
            <button type="button" class="fx-btn-ghost" id="fxShareBtn" style="color:#561d00;border-color:#c98842;background:#fff;">🔗 Sao chép link</button>
          </div>

          <?php if (!empty($currentUser['is_admin'])): ?>
            <div style="display:flex;flex-wrap:wrap;gap:8px;">
              <form method="post" action="bai-viet.php?id=<?= $postId ?>" style="display:inline;">
                <?= csrf_field() ?>
                <input type="hidden" name="post_id" value="<?= $postId ?>">
                <input type="hidden" name="action" value="<?= (int)$post['ghimbai'] === 1 ? 'admin_unpin' : 'admin_pin' ?>">
                <button type="submit" class="fx-cat-pill" style="cursor:pointer;">
                  <?= (int)$post['ghimbai'] === 1 ? '📌 Bỏ ghim' : '🔥 Ghim bài' ?>
                </button>
              </form>
              <form method="post" action="bai-viet.php?id=<?= $postId ?>" style="display:inline;" onsubmit="return confirm('Ẩn bài viết này khỏi diễn đàn?');">
                <?= csrf_field() ?>
                <input type="hidden" name="post_id" value="<?= $postId ?>">
                <input type="hidden" name="action" value="admin_hide">
                <button type="submit" class="fx-cat-pill" style="cursor:pointer;color:#991b1b;border-color:#fca5a5;">🙈 Ẩn bài</button>
              </form>
            </div>
          <?php endif; ?>
        </div>
      </article>

      <section id="comments" class="fx-comments" aria-label="Bình luận">
        <h2 class="fx-sec-title" style="margin-bottom:14px;">💬 Bình Luận Cộng Đồng (<?= count($comments) ?>)</h2>

        <?php if (empty($comments)): ?>
          <p style="color:#7c3b21;font-size:14px;margin:0 0 16px;">Chưa có bình luận nào — hãy là người mở bát đầu tiên nhé!</p>
        <?php else: ?>
          <?php foreach ($comments as $c): ?>
            <div class="fx-comment-card<?= (int)$c['admin'] === 1 ? ' is-admin' : '' ?>">
              <div class="fx-comment-head">
                <span class="fx-author">
                  <?php if ((int)$c['admin'] === 1): ?>
                    <span class="fx-admin-tag">👑 ADMIN</span>
                  <?php endif; ?>
                  <strong><?= e($c['nguoidung']) ?></strong>
                </span>
                <span style="color:#8a5534;"><?= e(forum_time_ago((string)$c['created_at'])) ?></span>
              </div>
              <div style="font-size:14.2px;line-height:1.58;color:#3a1400;"><?= nl2br(e($c['traloi'])) ?></div>
            </div>
          <?php endforeach; ?>
        <?php endif; ?>

        <?php if ($currentUser): ?>
          <form method="post" action="bai-viet.php?id=<?= $postId ?>" style="margin-top:16px;">
            <?= csrf_field() ?>
            <input type="hidden" name="action" value="comment">
            <input type="hidden" name="post_id" value="<?= $postId ?>">
            <div class="fx-field">
              <label for="commentBox">Gửi bình luận của bạn (<?= e($currentUser['username']) ?>)</label>
              <textarea id="commentBox" name="traloi" maxlength="2000" required placeholder="Góp ý, chia sẻ mẹo săn Boss hoặc hỏi đáp..." style="min-height:90px;"></textarea>
            </div>
            <button type="submit" class="fx-btn-fire">💬 Gửi Bình Luận</button>
          </form>
        <?php else: ?>
          <div style="margin-top:14px;padding:12px 14px;border-radius:10px;background:#fff;border:1px dashed #c98842;font-size:14px;">
            <a href="dang-nhap.php?redirect=<?= e(urlencode('bai-viet.php?id=' . $postId . '#comments')) ?>"><strong>Đăng nhập ngay</strong></a> để tham gia bình luận cùng cộng đồng!
          </div>
        <?php endif; ?>
      </section>

      <?php if (!empty($related)): ?>
        <section aria-label="Bài viết liên quan" style="margin-bottom:14px;">
          <div class="fx-sec-head">
            <h2 class="fx-sec-title">📚 Đọc Tiếp Trên Diễn Đàn</h2>
          </div>
          <div class="fx-post-grid">
            <?php foreach ($related as $idx => $rel): ?>
              <?php $rm = forum_category_meta((int)$rel['theloai']); ?>
              <a class="fx-card<?= (int)$rel['ghimbai'] === 1 ? ' is-pinned' : '' ?>" style="--i:<?= $idx ?>" href="bai-viet.php?id=<?= (int)$rel['id'] ?>">
                <div class="fx-card-top">
                  <span class="fx-badge fx-badge-<?= e($rm['tone']) ?>"><?= e($rm['icon'] . ' ' . $rm['short']) ?></span>
                </div>
                <h3 class="fx-card-title" style="font-size:15px;"><?= e($rel['tieude']) ?></h3>
                <div class="fx-card-foot">
                  <span><?= e(forum_time_ago((string)$rel['created_at'])) ?></span>
                  <span class="fx-metrics">❤️ <?= (int)$rel['likes'] ?></span>
                </div>
              </a>
            <?php endforeach; ?>
          </div>
        </section>
      <?php endif; ?>

      <div class="fx-toast" id="fxToast" role="status" aria-live="polite"></div>
<?php
$extraBodyJs = <<<'HTML'
<script>
(function () {
  var bar = document.getElementById('fxProgressBar');
  if (bar) {
    window.addEventListener('scroll', function () {
      var doc = document.documentElement;
      var max = doc.scrollHeight - doc.clientHeight;
      bar.style.width = (max > 0 ? Math.min(100, (window.scrollY / max) * 100) : 0) + '%';
    }, { passive: true });
  }

  var box = document.getElementById('fxEmbers');
  if (box && !window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    for (var i = 0; i < 14; i++) {
      var dot = document.createElement('span');
      dot.className = 'fx-ember';
      var size = 3 + Math.random() * 4;
      dot.style.width = size + 'px';
      dot.style.height = size + 'px';
      dot.style.left = (Math.random() * 100) + '%';
      dot.style.setProperty('--dur', (3.4 + Math.random() * 3.6).toFixed(2) + 's');
      dot.style.setProperty('--delay', (Math.random() * 4).toFixed(2) + 's');
      dot.style.setProperty('--drift', ((Math.random() - 0.5) * 40).toFixed(0) + 'px');
      box.appendChild(dot);
    }
  }

  var toast = document.getElementById('fxToast');
  var toastTimer = null;
  function showToast(msg) {
    if (!toast) return;
    toast.textContent = msg;
    toast.classList.add('is-show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toast.classList.remove('is-show'); }, 2100);
  }

  document.querySelectorAll('.fx-code[data-copy]').forEach(function (el) {
    el.addEventListener('click', function () {
      var text = el.getAttribute('data-copy') || el.textContent;
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(function () { showToast('✅ Đã sao chép: ' + text); });
      } else {
        showToast('Mã: ' + text);
      }
    });
  });

  var shareBtn = document.getElementById('fxShareBtn');
  if (shareBtn) {
    shareBtn.addEventListener('click', function () {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(window.location.href).then(function () { showToast('🔗 Đã sao chép đường dẫn bài viết!'); });
      }
    });
  }

  function spawnBurst(btn) {
    var rect = btn.getBoundingClientRect();
    var icons = ['🔥', '❤️', '✨', '⚡'];
    for (var i = 0; i < 8; i++) {
      var p = document.createElement('span');
      p.className = 'fx-burst-dot';
      p.textContent = icons[i % icons.length];
      p.style.left = (rect.left + rect.width / 2) + 'px';
      p.style.top = (rect.top + 6) + 'px';
      p.style.setProperty('--bx', ((Math.random() - 0.5) * 90).toFixed(0) + 'px');
      document.body.appendChild(p);
      setTimeout((function (node) { return function () { node.remove(); }; })(p), 900);
    }
  }

  var likeForm = document.getElementById('fxLikeForm');
  var likeBtn = document.getElementById('fxLikeBtn');
  var likeCount = document.getElementById('fxLikeCount');
  var likeIcon = document.getElementById('fxLikeIcon');
  if (likeForm && likeBtn) {
    likeForm.addEventListener('submit', function (e) {
      e.preventDefault();
      var fd = new FormData(likeForm);
      fetch(likeForm.action, {
        method: 'POST',
        headers: { 'X-Requested-With': 'XMLHttpRequest' },
        body: fd
      }).then(function (r) { return r.json(); }).then(function (data) {
        if (data && data.ok) {
          likeCount.textContent = data.likes;
          likeBtn.classList.toggle('is-liked', !!data.liked);
          likeIcon.textContent = data.liked ? '🔥' : '❤️';
          if (data.liked) {
            spawnBurst(likeBtn);
            showToast('🔥 Đã thả tim bài viết!');
          }
        } else if (data && data.error) {
          showToast(data.error);
        }
      }).catch(function () { likeForm.submit(); });
    });
  }
})();
</script>
HTML;
require __DIR__ . '/includes/portal_footer.php';
?>
