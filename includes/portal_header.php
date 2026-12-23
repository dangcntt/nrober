<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

$pageTitle = $pageTitle ?? ('Trang Chủ - ' . SITE_TITLE);
$activeNav = $activeNav ?? 'home';
$showHomeBanner = $showHomeBanner ?? false;
$assetPrefix = $assetPrefix ?? '';
$serverStats = $serverStats ?? get_server_stats($pdo);
$activeCommunity = array_values(array_filter(COMMUNITY_LINKS, static fn($item) => !empty($item['url'])));

if (!function_exists('nro_planet_class')) {
    function nro_planet_class(int $gender): string
    {
        return match ($gender) {
            0 => 'planet-earth',
            1 => 'planet-namek',
            2 => 'planet-saiyan',
            default => 'planet-earth',
        };
    }
}

if (!function_exists('nro_dragon_badge')) {
    function nro_dragon_badge(int $rank): string
    {
        $cls = $rank <= 3 ? 'rank-badge rank-' . $rank : 'rank-badge';
        $star = '';
        if ($rank === 1) {
            $star = '<svg class="icon-sm" viewBox="0 0 24 24" fill="#92400e" style="width:12px;height:12px;"><polygon points="12 2 15 9 22 9.5 16.5 14 18.2 21 12 17.3 5.8 21 7.5 14 2 9.5 9 9"/></svg>';
        }
        return '<span class="' . $cls . '">' . $star . '#' . $rank . '</span>';
    }
}
?>
<!DOCTYPE html>
<html lang="vi">

<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title><?= e($pageTitle) ?></title>
  <meta name="keywords"
    content="Chú Bé Rồng Online, Ngọc Rồng Online, <?= e(SERVER_NAME) ?>, Dragon Ball Online, game ngoc rong">
  <meta name="description"
    content="Website chính thức của Chú Bé Rồng Online - <?= e(SERVER_NAME) ?> – Game nhập vai trực tuyến trên máy tính và điện thoại.">
  <meta name="robots" content="INDEX,FOLLOW">
  <?php
    $__reqPath = (string)(parse_url((string)($_SERVER['REQUEST_URI'] ?? '/'), PHP_URL_PATH) ?: '/');
    $__canonicalUrl = rtrim((string)SITE_BASE_URL, '/') . ($__reqPath[0] === '/' ? $__reqPath : ('/' . $__reqPath));
    $__ogImageUrl = rtrim((string)SITE_BASE_URL, '/') . '/images/logo-trathutuoitho.png';
  ?>
  <link rel="canonical" href="<?= e($__canonicalUrl) ?>">
  <meta property="og:url" content="<?= e($__canonicalUrl) ?>">
  <meta property="og:title" content="<?= e($pageTitle) ?>">
  <meta property="og:description" content="Game 7 Viên Ngọc Rồng trực tuyến trên PC và điện thoại.">
  <meta property="og:image" content="<?= e($__ogImageUrl) ?>">
  <link rel="apple-touch-icon" href="<?= $assetPrefix ?>images/favicon-48x48.ico">
  <link rel="icon" href="<?= $assetPrefix ?>images/favicon-48x48.ico" type="image/x-icon">
  <link rel="shortcut icon" href="<?= $assetPrefix ?>images/favicon-48x48.ico" type="image/x-icon">
  <link rel="icon" type="image/png" href="<?= $assetPrefix ?>images/favicon-32x32.png" sizes="32x32">
  <link rel="icon" type="image/png" href="<?= $assetPrefix ?>images/favicon-64x64.png" sizes="64x64">
  <link rel="icon" type="image/png" href="<?= $assetPrefix ?>images/favicon-128x128.png" sizes="128x128">
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Be+Vietnam+Pro:wght@400;500;600;700;800&family=Bricolage+Grotesque:wght@600;700;800&family=Chakra+Petch:wght@600;700&display=swap" rel="stylesheet">
  <link rel="stylesheet" href="<?= $assetPrefix ?>view/static/css/nro-redesign.css">
</head>

<body>
  <div id="nroSnowLayer" class="nro-snow-layer" aria-hidden="true"></div>

  <div class="compliance-bar">
    <div class="compliance-inner">
      <div class="compliance-left">
        <img src="<?= $assetPrefix ?>18-1.png" alt="18+">
        <span>Chơi quá 180 phút một ngày sẽ ảnh hưởng xấu đến sức khỏe.</span>
      </div>
      <div class="compliance-right">
        <button type="button" id="snowToggleBtn" class="snow-toggle-btn" aria-pressed="true">Tắt tuyết</button>
      </div>
    </div>
  </div>

  <div class="nro-portal-wrap">
    <div class="nro-logo-crown">
      <a class="nro-logo-link" href="<?= $assetPrefix ?>index.php" title="<?= e(SITE_TITLE) ?>">
        <img class="nro-logo-img" src="<?= $assetPrefix ?>images/logo-trathutuoitho.gif" alt="<?= e(SITE_TITLE) ?>">
      </a>
    </div>

    <div class="nro-portal-shell">
      <nav class="nro-nav-bar" aria-label="Điều hướng chính">
        <a class="nro-nav-item<?= $activeNav === 'home' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>trang-chu.php">Trang Chủ</a>
        <a class="nro-nav-item<?= $activeNav === 'intro' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>gioi-thieu.php">Giới Thiệu</a>
        <a class="nro-nav-item<?= $activeNav === 'ranking' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>bang-xep-hang.php">Bảng Xếp Hạng</a>
        <a class="nro-nav-item<?= $activeNav === 'topup' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>nap-tien.php">Nạp Tiền</a>
        <a class="nro-nav-item<?= $activeNav === 'event' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>noel/index.php">Sự Kiện</a>
      </nav>

      <div class="mobile-nav-row">
        <button type="button" id="mobileMenuBtn" class="mobile-menu-btn" aria-expanded="false" aria-controls="mobileDrawer">
          <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
            <line x1="3" y1="6" x2="21" y2="6"></line>
            <line x1="3" y1="12" x2="21" y2="12"></line>
            <line x1="3" y1="18" x2="21" y2="18"></line>
          </svg>
          <span>Menu</span>
        </button>
        <span style="color:#fff8ea;font-weight:800;font-size:14px;"><?= e(SERVER_NAME) ?></span>
      </div>

      <div id="mobileDrawer" class="mobile-drawer">
        <a class="nro-nav-item<?= $activeNav === 'home' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>trang-chu.php">Trang Chủ</a>
        <a class="nro-nav-item<?= $activeNav === 'intro' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>gioi-thieu.php">Giới Thiệu</a>
        <a class="nro-nav-item<?= $activeNav === 'ranking' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>bang-xep-hang.php">Bảng Xếp Hạng</a>
        <a class="nro-nav-item<?= $activeNav === 'topup' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>nap-tien.php">Nạp Tiền</a>
        <a class="nro-nav-item<?= $activeNav === 'event' ? ' is-active' : '' ?>" href="<?= $assetPrefix ?>noel/index.php">Sự Kiện</a>
      </div>

      <div class="auth-bar">
        <div class="auth-bar-left">
          <span style="display:inline-flex;align-items:center;gap:7px;">
            <span class="status-dot<?= $serverStats['db_ok'] ? '' : ' offline' ?>"></span>
            <strong><?= e(SERVER_NAME) ?></strong>
          </span>
          <?php if ($serverStats['db_ok']): ?>
            <span class="server-stat-chip num"><?= format_vn_number($serverStats['accounts']) ?> tài khoản</span>
            <span class="server-stat-chip num"><?= format_vn_number($serverStats['players']) ?> nhân vật</span>
          <?php endif; ?>
          <button type="button" class="copy-ip-btn" data-copy-ip="<?= e(SERVER_PUBLIC_IP) ?>:<?= (int)SERVER_GAME_PORT ?>">
            <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="width:13px;height:13px;">
              <rect x="9" y="9" width="13" height="13" rx="2"></rect>
              <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path>
            </svg>
            <span><?= e(SERVER_PUBLIC_IP) ?>:<?= (int)SERVER_GAME_PORT ?></span>
          </button>
        </div>

        <div class="auth-bar-actions">
          <?php if ($currentUser): ?>
            <span class="user-greet">
              Xin chào <strong style="color:#ffffff;"><?= e($currentUser['username']) ?></strong>
              <?php if (!empty($currentUser['player'])): ?>
                (<?= e($currentUser['player']['name']) ?>)
              <?php endif; ?>
              · <strong class="num"><?= format_vn_number($currentUser['vnd']) ?>đ</strong>
            </span>
            <?php if ((int)($currentUser['is_admin'] ?? 0) === 1): ?>
              <a class="btn btn-sm btn-primary" href="<?= $assetPrefix ?>admin/index.php">Admin Panel</a>
            <?php endif; ?>
            <a class="btn btn-sm btn-gold" href="<?= $assetPrefix ?>tai-khoan.php">Tài Khoản</a>
            <form method="post" action="<?= $assetPrefix ?>logout.php" style="margin:0;">
              <?= csrf_field() ?>
              <button type="submit" class="btn btn-sm btn-wood">Đăng Xuất</button>
            </form>
          <?php else: ?>
            <a class="btn btn-sm btn-primary" href="<?= $assetPrefix ?>dang-nhap.php">Đăng Nhập</a>
            <a class="btn btn-sm btn-gold" href="<?= $assetPrefix ?>dang-ky.php">Đăng Ký</a>
          <?php endif; ?>
        </div>
      </div>

      <div id="bqtNotice" class="notice-strip" role="region" aria-label="Cảnh báo giả mạo từ Ban Quản Trị">
        <div class="notice-inner">
          <div class="notice-body">
            <span class="notice-icon-box" aria-hidden="true">
              <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 9v4"></path>
                <path d="M12 17h.01"></path>
                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
              </svg>
            </span>
            <div>
              <div class="notice-title">Cảnh báo Fanpage và tài khoản Facebook giả mạo BQT</div>
              <div>Cư dân không nhắn tin, không chuyển tiền, không tham gia nhóm lạ. BQT không bao giờ chủ động inbox mời vào nhóm.</div>
              <?php if (!empty($activeCommunity)): ?>
                <div class="notice-links">
                  <?php foreach ($activeCommunity as $cLink): ?>
                    <?php $cleanLabel = trim(preg_replace('/^[^\p{L}\p{N}]+/u', '', $cLink['label'])); ?>
                    <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer"><?= e($cleanLabel !== '' ? $cleanLabel : $cLink['label']) ?></a>
                  <?php endforeach; ?>
                </div>
              <?php endif; ?>
            </div>
          </div>
          <div class="notice-actions">
            <button type="button" id="bqtNoticeClose" class="notice-close" aria-label="Đóng thông báo">
              <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round">
                <line x1="18" y1="6" x2="6" y2="18"></line>
                <line x1="6" y1="6" x2="18" y2="18"></line>
              </svg>
            </button>
            <label class="notice-check">
              <input type="checkbox" id="bqtDontShow"> Ẩn 24h
            </label>
          </div>
        </div>
      </div>

      <main>
