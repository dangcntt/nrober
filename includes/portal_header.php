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
$activeCommunity = get_valid_community_links();

$__s6Flags = [];
if (isset($pdo) && $pdo instanceof PDO) {
    try {
        if (function_exists('web_events_load_db_state')) {
            $__evState = web_events_load_db_state($pdo);
            if (is_array($__evState['events'] ?? null)) {
                $__s6Flags = $__evState['events'];
            }
        } else {
            $__stFlags = $pdo->query('SELECT `events_json` FROM `web_event_state` WHERE `id` = 1 LIMIT 1');
            $__rawFlags = $__stFlags ? $__stFlags->fetchColumn() : false;
            if (is_string($__rawFlags) && $__rawFlags !== '') {
                $__decodedFlags = json_decode($__rawFlags, true);
                if (is_array($__decodedFlags)) {
                    $__s6Flags = $__decodedFlags;
                }
            }
        }
    } catch (Throwable $e) {
        $__s6Flags = [];
    }
}
$__s6FlagOn = static function (string $key) use ($__s6Flags): bool {
    if (!array_key_exists($key, $__s6Flags)) {
        return false;
    }
    $v = $__s6Flags[$key];
    if (is_bool($v)) {
        return $v;
    }
    if (is_int($v) || is_float($v)) {
        return ((int)$v) !== 0;
    }
    return in_array(strtolower(trim((string)$v)), ['1', 'true', 'yes', 'on'], true);
};
$__isAdminViewer = is_array($currentUser ?? null) && ((int)($currentUser['is_admin'] ?? 0) === 1);
$__adminOnlyLock = array_key_exists('FEATURE_NEW_FEATURES_ADMIN_ONLY', $__s6Flags)
    ? $__s6FlagOn('FEATURE_NEW_FEATURES_ADMIN_ONLY')
    : true;
$__canSeeNewWeb = (!$__adminOnlyLock || $__isAdminViewer);
$__navShowBp = $__canSeeNewWeb && $__s6FlagOn('FEATURE_BATTLE_PASS');
$__navShowRetention = $__canSeeNewWeb && ($__s6FlagOn('FEATURE_RETENTION_HUB') || $__s6FlagOn('FEATURE_DAILY_CHECKIN') || $__s6FlagOn('FEATURE_LUCKY_WHEEL'));
$__navShowClan = $__canSeeNewWeb && ($__s6FlagOn('FEATURE_CLAN_HUB') || $__s6FlagOn('FEATURE_CLAN_WAR') || $__s6FlagOn('FEATURE_GUILD_BOSS'));
$__navShowRadar = $__canSeeNewWeb && $__s6FlagOn('FEATURE_BOSS_RADAR');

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
        return '<span class="' . $cls . '">' . $star . $rank . '</span>';
    }
}

$__navItems = [
    ['id' => 'home', 'label' => 'Trang Chủ', 'href' => $assetPrefix . 'trang-chu.php'],
    ['id' => 'intro', 'label' => 'Giới Thiệu', 'href' => $assetPrefix . 'gioi-thieu.php'],
    ['id' => 'ranking', 'label' => 'Bảng Xếp Hạng', 'href' => $assetPrefix . 'bang-xep-hang.php'],
    ['id' => 'forum', 'label' => 'Diễn Đàn', 'href' => $assetPrefix . 'dien-dan.php'],
    ['id' => 'event', 'label' => 'Sự Kiện', 'href' => $assetPrefix . 'noel/index.php'],
    ['id' => 'tools', 'label' => 'Công Cụ', 'href' => $assetPrefix . 'cong-cu.php'],
];
if ($__navShowBp) {
    $__navItems[] = ['id' => 'battlepass', 'label' => 'Hộ Chiếu', 'href' => $assetPrefix . 'ho-chieu.php'];
}
if ($__navShowRetention) {
    $__navItems[] = ['id' => 'retention', 'label' => 'Điểm Danh', 'href' => $assetPrefix . 'retention.php'];
}
if ($__navShowClan) {
    $__navItems[] = ['id' => 'clan', 'label' => 'Bang Hội', 'href' => $assetPrefix . 'bang-hoi.php'];
}
if ($__navShowRadar) {
    $__navItems[] = ['id' => 'radar', 'label' => 'Radar Boss', 'href' => $assetPrefix . 'radar-boss.php'];
}
?>
<!DOCTYPE html>
<html lang="vi">

<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
  <title><?= e($pageTitle) ?></title>
  <?php
    $__baseUrl = rtrim((string)SITE_BASE_URL, '/');
    $__reqPath = (string)(parse_url((string)($_SERVER['REQUEST_URI'] ?? '/'), PHP_URL_PATH) ?: '/');
    $__defaultCanonical = $__baseUrl . ($__reqPath[0] === '/' ? $__reqPath : ('/' . $__reqPath));
    $__canonicalUrl = $canonicalUrl ?? $__defaultCanonical;
    $__metaDesc = $metaDescription ?? ('Website chính thức của Chú Bé Rồng Online - ' . SERVER_NAME . ' – Game nhập vai trực tuyến trên máy tính và điện thoại.');
    $__metaRobots = $metaRobots ?? 'INDEX,FOLLOW';
    $__ogType = $ogType ?? 'website';
    $__ogImageUrl = $ogImage ?? ($__baseUrl . '/images/logo-trathutuoitho.png');
  ?>
  <meta name="keywords"
    content="Chú Bé Rồng Online, Ngọc Rồng Online, <?= e(SERVER_NAME) ?>, Dragon Ball Online, game ngoc rong">
  <meta name="description" content="<?= e($__metaDesc) ?>">
  <meta name="robots" content="<?= e($__metaRobots) ?>">
  <link rel="canonical" href="<?= e($__canonicalUrl) ?>">
  <meta property="og:locale" content="vi_VN">
  <meta property="og:type" content="<?= e($__ogType) ?>">
  <meta property="og:site_name" content="<?= e(SITE_TITLE) ?>">
  <meta property="og:url" content="<?= e($__canonicalUrl) ?>">
  <meta property="og:title" content="<?= e($pageTitle) ?>">
  <meta property="og:description" content="<?= e($__metaDesc) ?>">
  <meta property="og:image" content="<?= e($__ogImageUrl) ?>">
  <link rel="apple-touch-icon" href="<?= $assetPrefix ?>images/favicon-128x128.png?v=2">
  <link rel="icon" href="<?= $assetPrefix ?>images/favicon-48x48.ico?v=2" type="image/x-icon">
  <link rel="shortcut icon" href="<?= $assetPrefix ?>images/favicon-48x48.ico?v=2" type="image/x-icon">
  <link rel="icon" type="image/png" href="<?= $assetPrefix ?>images/favicon-32x32.png?v=2" sizes="32x32">
  <link rel="icon" type="image/png" href="<?= $assetPrefix ?>images/favicon-64x64.png?v=2" sizes="64x64">
  <link rel="icon" type="image/png" href="<?= $assetPrefix ?>images/favicon-128x128.png?v=2" sizes="128x128">
  <link rel="stylesheet" href="<?= $assetPrefix ?>external/fonts.googleapis.com/fonts_8f68c328f2.css?v=1">
  <link rel="stylesheet" href="<?= $assetPrefix ?>view/static/css/nro-redesign.css?v=5">
  <?php if (!empty($extraHeadHtml)) { echo $extraHeadHtml . "\n"; } ?>
</head>

<body>
  <div id="nroSnowLayer" class="nro-snow-layer" aria-hidden="true"></div>

  <div class="compliance-bar">
    <div class="compliance-inner">
      <div class="compliance-left">
        <img src="<?= $assetPrefix ?>18-1.png" alt="18+" width="16" height="16">
        <span>Chơi quá 180 phút một ngày sẽ ảnh hưởng xấu đến sức khỏe.</span>
      </div>
      <div class="compliance-right">
        <button type="button" id="snowToggleBtn" class="snow-toggle-btn" aria-pressed="true">Tắt tuyết</button>
      </div>
    </div>
  </div>

  <header class="site-header">
    <div class="site-header-inner">
      <a class="site-brand" href="<?= $assetPrefix ?>index.php" title="<?= e(SITE_TITLE) ?>">
        <img class="site-brand-img" src="<?= $assetPrefix ?>images/logo-trathutuoitho.gif?v=2" alt="<?= e(SITE_TITLE) ?>" fetchpriority="high" decoding="async">
      </a>

      <nav class="nro-nav-bar" aria-label="Điều hướng chính">
        <?php foreach ($__navItems as $__ni): ?>
          <a class="nro-nav-item<?= $activeNav === $__ni['id'] ? ' is-active' : '' ?>" href="<?= $__ni['href'] ?>"><?= e($__ni['label']) ?></a>
        <?php endforeach; ?>
      </nav>

      <div class="header-auth">
        <?php if ($currentUser): ?>
          <?php if ((int)($currentUser['is_admin'] ?? 0) === 1): ?>
            <a class="btn btn-sm btn-outline-light" href="<?= $assetPrefix ?>admin/index.php">Quản trị</a>
          <?php endif; ?>
          <a class="btn btn-sm btn-primary" href="<?= $assetPrefix ?>tai-khoan.php">Tài khoản</a>
          <form method="post" action="<?= $assetPrefix ?>logout.php" style="margin:0;">
            <?= csrf_field() ?>
            <button type="submit" class="btn btn-sm btn-ghost-light">Đăng xuất</button>
          </form>
        <?php else: ?>
          <a class="btn btn-sm btn-ghost-light" href="<?= $assetPrefix ?>dang-nhap.php">Đăng nhập</a>
          <a class="btn btn-sm btn-primary" href="<?= $assetPrefix ?>dang-ky.php">Đăng ký</a>
        <?php endif; ?>
      </div>

      <button type="button" id="mobileMenuBtn" class="mobile-menu-btn" aria-expanded="false" aria-controls="mobileDrawer">
        <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
          <line x1="3" y1="6" x2="21" y2="6"></line>
          <line x1="3" y1="12" x2="21" y2="12"></line>
          <line x1="3" y1="18" x2="21" y2="18"></line>
        </svg>
        <span>Menu</span>
      </button>
    </div>

    <div id="mobileDrawer" class="mobile-drawer">
      <?php foreach ($__navItems as $__ni): ?>
        <a class="nro-nav-item<?= $activeNav === $__ni['id'] ? ' is-active' : '' ?>" href="<?= $__ni['href'] ?>"><?= e($__ni['label']) ?></a>
      <?php endforeach; ?>
      <div class="mobile-drawer-auth">
        <?php if ($currentUser): ?>
          <a class="btn btn-sm btn-primary" href="<?= $assetPrefix ?>tai-khoan.php">Tài khoản</a>
          <form method="post" action="<?= $assetPrefix ?>logout.php" style="margin:0;">
            <?= csrf_field() ?>
            <button type="submit" class="btn btn-sm btn-ghost-light">Đăng xuất</button>
          </form>
        <?php else: ?>
          <a class="btn btn-sm btn-ghost-light" href="<?= $assetPrefix ?>dang-nhap.php">Đăng nhập</a>
          <a class="btn btn-sm btn-primary" href="<?= $assetPrefix ?>dang-ky.php">Đăng ký</a>
        <?php endif; ?>
      </div>
    </div>
  </header>

  <div class="status-subbar">
    <div class="status-subbar-inner">
      <div class="auth-bar-left">
        <span class="server-name-live">
          <span id="liveServerDot" class="status-dot<?= $serverStats['db_ok'] ? '' : ' offline' ?>"></span>
          <strong><?= e(SERVER_NAME) ?></strong>
        </span>
        <span class="server-meta-sep">·</span>
        <span id="liveOnlineWrap" class="server-stat-text num" style="color:#4ade80;font-weight:700;transition:opacity .2s ease;" title="Số người chơi đang online trực tuyến">
          <span id="liveOnlineCount">—</span> đang online
        </span>
        <?php if ($serverStats['db_ok']): ?>
          <span class="server-meta-sep">·</span>
          <span class="server-stat-text num"><?= format_vn_number($serverStats['accounts']) ?> tài khoản</span>
          <span class="server-meta-sep">·</span>
          <span class="server-stat-text num"><?= format_vn_number($serverStats['players']) ?> nhân vật</span>
        <?php endif; ?>
      </div>
      <?php if ($currentUser): ?>
        <div class="user-greet">
          Xin chào <strong><?= e($currentUser['username']) ?></strong><?php if (!empty($currentUser['player'])): ?> (<?= e($currentUser['player']['name']) ?>)<?php endif; ?> · <strong class="num"><?= format_vn_number($currentUser['vnd']) ?>đ</strong>
        </div>
      <?php elseif (!empty($activeCommunity)): ?>
        <div class="subbar-community">
          <?php foreach ($activeCommunity as $cLink): ?>
            <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer"><?= e($cLink['label']) ?></a>
          <?php endforeach; ?>
        </div>
      <?php endif; ?>
    </div>
  </div>

  <div class="nro-portal-wrap">
    <div class="nro-portal-shell">
      <div id="bqtNotice" class="notice-strip" role="region" aria-label="Cảnh báo giả mạo từ Ban Quản Trị">
        <div class="notice-inner">
          <div class="notice-body">
            <span class="notice-icon-box" aria-hidden="true">
              <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M12 9v4"></path>
                <path d="M12 17h.01"></path>
                <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path>
              </svg>
            </span>
            <div>
              <div class="notice-title">Cảnh báo Fanpage và tài khoản Facebook giả mạo BQT</div>
              <div class="notice-desc">Cư dân không nhắn tin, không chuyển tiền, không tham gia nhóm lạ. BQT không bao giờ chủ động inbox mời vào nhóm.</div>
              <?php if (!empty($activeCommunity)): ?>
                <div class="notice-links">
                  <?php foreach ($activeCommunity as $cLink): ?>
                    <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer"><?= e($cLink['label']) ?></a>
                  <?php endforeach; ?>
                </div>
              <?php endif; ?>
            </div>
          </div>
          <div class="notice-actions">
            <button type="button" id="bqtNoticeClose" class="notice-close" aria-label="Đóng thông báo">
              <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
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
