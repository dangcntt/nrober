<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

$pageTitle = $pageTitle ?? ('Trang Chủ - ' . SITE_TITLE);
$activeNav = $activeNav ?? 'home';
$showHomeBanner = $showHomeBanner ?? false;
$serverStats = $serverStats ?? get_server_stats($pdo);
?>
<!DOCTYPE html PUBLIC "-//WAPFORUM//DTD XHTML Mobile 1.0//EN" "http://www.wapforum.org/DTD/xhtml-mobile10.dtd">
<html lang="vi">

<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title><?= e($pageTitle) ?></title>
  <meta name="keywords"
    content="Chú Bé Rồng Online - Ngọc Rồng Online, NROBEAR, Dragon Ball Online, game ngoc rong, ngoc rong online">
  <meta name="description"
    content="Website chính thức của Chú Bé Rồng Online - <?= e(SERVER_NAME) ?> – Game nhập vai trực tuyến trên máy tính và điện thoại." />
  <meta name="robots" content="INDEX,FOLLOW" />
  <meta property="og:title" content="<?= e(SITE_TITLE) ?>">
  <meta property="og:description" content="Game 7 Viên Ngọc Rồng hàng đầu trên mobile & PC.">
  <meta property="og:image" content="images/banerNoel.png">
  <link rel="apple-touch-icon" href="images/favicon-48x48.ico" />
  <link rel="icon" href="images/favicon-48x48.ico" type="image/x-icon" />
  <link rel="shortcut icon" href="images/favicon-48x48.ico" type="image/x-icon" />
  <link rel="icon" type="image/png" href="images/favicon-32x32.png" sizes="32x32">
  <link rel="icon" type="image/png" href="images/favicon-64x64.png" sizes="64x64">
  <link rel="icon" type="image/png" href="images/favicon-128x128.png" sizes="128x128">
  <link rel="icon" type="image/png" href="images/favicon-48x48.png" sizes="48x48">
  <link rel="stylesheet" href="view/static/css/template.css">
  <link rel="stylesheet" href="view/static/css/eff.css">
  <link rel="stylesheet" href="view/static/css/tpstyle.css">
  <link rel="stylesheet" href="view/static/css/tpsk.css">
  <style>
    #snow-container {
      position: fixed;
      top: 0;
      left: 0;
      width: 100%;
      height: 100%;
      pointer-events: none;
      z-index: 99999;
      overflow: hidden;
    }
    .snowflake {
      position: absolute;
      top: -20px;
      color: #fff;
      opacity: 0.8;
      user-select: none;
      pointer-events: none;
      animation-name: snow-fall;
      animation-timing-function: linear;
      animation-iteration-count: infinite;
      text-shadow: 0 0 5px rgba(255, 255, 255, 0.5);
    }
    @keyframes snow-fall {
      0% { transform: translate3d(0, -10px, 0) rotate(0deg); }
      50% { transform: translate3d(30px, 50vh, 0) rotate(180deg); }
      100% { transform: translate3d(-20px, 100vh, 0) rotate(360deg); }
    }
    @media (prefers-reduced-motion: reduce) {
      #snow-container { display: none; }
    }
    .auth-bar {
      background: #7c3b21;
      border: 2px solid #ffaf4c;
      border-radius: 6px;
      padding: 6px 10px;
      margin: 4px 0 6px;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 6px;
      color: #fff8ea;
      font-size: 12px;
    }
    .auth-bar-actions {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 6px;
    }
    .nro-btn {
      display: inline-block;
      padding: 4px 10px;
      border-radius: 4px;
      font-weight: bold;
      font-size: 11px;
      text-decoration: none;
      border: 1px solid #ffd480;
      background: #e75b00;
      color: #fff !important;
      cursor: pointer;
    }
    .nro-btn:hover { background: #c94800; }
    .nro-btn-secondary {
      background: #561d00;
      border-color: #c98842;
    }
    .nro-btn-secondary:hover { background: #3f1500; }
    .nro-alert {
      padding: 8px 10px;
      border-radius: 4px;
      margin-bottom: 8px;
      font-size: 12px;
    }
    .nro-alert-err { background: #fde8e8; border: 1px solid #e02424; color: #9b1c1c; }
    .nro-alert-ok { background: #def7ec; border: 1px solid #0e9f6e; color: #03543f; }
    .nro-table {
      width: 100%;
      border-collapse: collapse;
      background: #fff6e6;
      font-size: 12px;
      margin-top: 6px;
    }
    .nro-table th, .nro-table td {
      border: 1px solid #d49b57;
      padding: 6px 8px;
      text-align: left;
    }
    .nro-table th {
      background: #924c31;
      color: #fff;
      font-weight: bold;
    }
    .nro-table tr:nth-child(even) td { background: #ffeed2; }
    .rank-badge {
      display: inline-block;
      min-width: 22px;
      text-align: center;
      padding: 2px 5px;
      border-radius: 4px;
      font-weight: bold;
      font-size: 11px;
    }
    .rank-1 { background: #f59e0b; color: #fff; }
    .rank-2 { background: #64748b; color: #fff; }
    .rank-3 { background: #b45309; color: #fff; }
    .tab-bar {
      display: flex;
      flex-wrap: wrap;
      gap: 4px;
      margin: 6px 0 8px;
    }
    .tab-link {
      padding: 5px 10px;
      background: #924c31;
      color: #fff !important;
      border: 2px solid #561d00;
      border-radius: 4px;
      font-size: 12px;
      font-weight: bold;
      text-decoration: none;
    }
    .tab-link.active {
      background: #ffaf4c;
      color: #561d00 !important;
      border-color: #ff5601;
    }
  </style>
</head>

<body class="">
  <div class="snowEffect"></div>
  <script type="text/javascript">
    (function () {
      var container = document.createElement('div');
      container.id = 'snow-container';
      document.body.appendChild(container);
      var snowCount = 45;
      for (var i = 0; i < snowCount; i++) {
        var snow = document.createElement('div');
        snow.className = 'snowflake';
        snow.innerHTML = '❄';
        snow.style.left = (Math.random() * 100) + '%';
        snow.style.fontSize = (Math.random() * 10 + 8) + 'px';
        snow.style.animationDuration = (Math.random() * 10 + 8) + 's';
        snow.style.animationDelay = '-' + (Math.random() * 15) + 's';
        snow.style.opacity = Math.random() * 0.5 + 0.3;
        container.appendChild(snow);
      }
    })();
  </script>

  <div id="topupNotice" class="topup-notice-tb" role="dialog" aria-live="polite"
    aria-label="Thông báo của Ban Quản Trị">
    <div class="topup-inner-tb">
      <div class="icon-tb" aria-hidden>!</div>
      <div class="content-tb">
        <h3>Hiện có nhiều Fanpage và tài khoản Facebook giả mạo BQT</h3>
        <p>
          Cư dân không nhắn tin – không chuyển tiền – không tham gia, share nhóm lạ.<br>
          BQT chính thức không bao giờ chủ động inbox, mời like, hay mời vào nhóm.
        </p>
        <div class="links-tb">
          <?php foreach (COMMUNITY_LINKS as $cLink): ?>
            <?php if (!empty($cLink['url'])): ?>
              <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer"><?= e($cLink['label']) ?></a>
            <?php endif; ?>
          <?php endforeach; ?>
        </div>
        <p style="margin-top:8px;font-size:13px;opacity:0.9">
          Nếu có sự cố hoặc nghi ngờ, liên hệ ngay key trong Box Zalo khẩn cấp.
        </p>
      </div>
      <div class="actions-tb">
        <button id="closeBtn" class="btn-close-tb" aria-label="Đóng thông báo">✕</button>
        <label class="small-opts-tb">
          <input type="checkbox" id="dontShow" /> Không hiện lại 24h
        </label>
      </div>
    </div>
  </div>

  <div style="position: relative;" class="body_body">
    <a href="#" id="backTop"><img id="backTopimg" src="images/favicon-32x32.png" alt="top" /></a>

    <div class="div-12">
      <img height="12" src="18-1.png" style="vertical-align: middle;" alt="18+" />
      <span style="vertical-align: middle; color:#fff">Chơi quá 180 phút một ngày sẽ ảnh hưởng xấu đến sức khỏe.</span>
    </div>
    <div class="left_top"></div>
    <div class="bg_top">
      <div class="right_top"></div>
    </div>

    <div class="body-content">
      <div class="bg-content2">
        <h1 class="a">
          <a href="index.php" title="<?= e(SITE_TITLE) ?>">
            <img height="90" src="images/logoNoel.png" alt="<?= e(SITE_TITLE) ?>" />
          </a>
        </h1>
        <div id="top">
          <div class="link-more">
            <div class="h">
              <div class="bg_noel"></div>
              <div class="menu2">
                <table width="100%" cellspacing="4">
                  <tr class="menu">
                    <td <?= $activeNav === 'home' ? "id='selected'" : '' ?>>
                      <a href="trang-chu.php">Trang Chủ</a>
                    </td>
                    <td <?= $activeNav === 'intro' ? "id='selected'" : '' ?>>
                      <a href="gioi-thieu.php">Giới Thiệu</a>
                    </td>
                    <td <?= $activeNav === 'ranking' ? "id='selected'" : '' ?>>
                      <a href="bang-xep-hang.php">Bảng Xếp Hạng</a>
                    </td>
                    <td <?= $activeNav === 'event' ? "id='selected'" : '' ?>>
                      <a href="noel/index.php">Sự Kiện</a>
                    </td>
                  </tr>
                </table>
              </div>

              <div class="auth-bar">
                <div>
                  <strong><?= e(SERVER_NAME) ?></strong>
                  <?php if ($serverStats['db_ok']): ?>
                    · <?= format_vn_number($serverStats['accounts']) ?> tài khoản · <?= format_vn_number($serverStats['players']) ?> nhân vật
                  <?php endif; ?>
                </div>
                <div class="auth-bar-actions">
                  <?php if ($currentUser): ?>
                    <span>
                      Xin chào <strong><?= e($currentUser['username']) ?></strong>
                      <?php if (!empty($currentUser['player'])): ?>
                        (<?= e($currentUser['player']['name']) ?>)
                      <?php endif; ?>
                      · <?= format_vn_number($currentUser['vnd']) ?> VNĐ
                    </span>
                    <a class="nro-btn" href="tai-khoan.php">Tài Khoản</a>
                    <form method="post" action="logout.php" style="display:inline;margin:0;">
                      <?= csrf_field() ?>
                      <button type="submit" class="nro-btn nro-btn-secondary">Đăng Xuất</button>
                    </form>
                  <?php else: ?>
                    <a class="nro-btn" href="dang-nhap.php">Đăng Nhập</a>
                    <a class="nro-btn nro-btn-secondary" href="dang-ky.php">Đăng Ký</a>
                  <?php endif; ?>
                </div>
              </div>

              <?php if ($showHomeBanner): ?>
                <div class="bg_top_22">
                  <img src="images/banerNoelF.png" width="100%" alt="Banner Noel" />
                </div>
              <?php endif; ?>
            </div>
          </div>
        </div>
