<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';

if ($currentUser) {
    header('Location: tai-khoan.php');
    exit;
}

$error = '';
$usernameVal = '';
$emailVal = '';

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST') {
    $usernameVal = trim((string)($_POST['user'] ?? ''));
    $emailVal = trim((string)($_POST['email'] ?? ''));
    $password = (string)($_POST['pass'] ?? '');
    $repassword = (string)($_POST['repass'] ?? '');
    $captchaInput = (string)($_POST['captcha'] ?? '');
    $csrf = $_POST['csrf_token'] ?? null;

    if (!verify_csrf($csrf)) {
        $error = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn. Vui lòng thử lại.';
    } elseif (!captcha_verify($captchaInput, 'register')) {
        $error = 'Mã xác nhận chưa đúng hoặc đã hết hạn.';
    } elseif (!$pdo) {
        $error = 'Không thể kết nối cơ sở dữ liệu ' . DB_NAME . '. Vui lòng kiểm tra MySQL.';
    } else {
        $res = register_account($pdo, $usernameVal, $password, $repassword, $emailVal);
        if ($res['ok']) {
            header('Location: tai-khoan.php?welcome=1');
            exit;
        }
        $error = $res['error'];
    }
}

$captchaQuestion = captcha_generate('register');
?>
<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Đăng Ký Tài Khoản - <?= e(SITE_TITLE) ?></title>
  <meta name="description" content="Đăng ký tài khoản game <?= e(SERVER_NAME) ?> - Chú Bé Rồng Online" />
  <link rel="icon" href="images/favicon-48x48.ico" type="image/x-icon" />
  <link rel="icon" type="image/png" href="images/favicon-32x32.png" sizes="32x32">
  <link rel="icon" type="image/png" href="images/favicon-64x64.png" sizes="64x64">
  <link href="external/fonts.googleapis.com/fonts_8f68c328f2.css" rel="stylesheet" />
  <link rel="stylesheet" href="noel/assets/css/style.css" />
</head>
<body class="min-h-screen relative text-slate-100 flex flex-col">
  <div aria-hidden="true" class="fixed inset-0 z-0 pointer-events-none bg-[#03091c]">
    <img src="noel/assets/aistudio/image_34b0e8bd.png" alt="" class="w-full h-full object-cover object-center opacity-95" />
    <div class="absolute inset-0 bg-gradient-to-b from-[#03091c]/30 via-[#040f29]/50 to-[#03091c]/45"></div>
  </div>

  <div id="snowfall-overlay" aria-hidden="true" class="fixed inset-0 z-20 pointer-events-none overflow-hidden"></div>

  <header class="sticky top-0 z-30 border-b border-sky-300/20 bg-[#03091c]/85 backdrop-blur-md">
    <div class="max-w-7xl mx-auto flex flex-wrap items-center justify-between gap-4 px-4 sm:px-6 lg:px-8 py-3">
      <a href="index.php" class="flex items-center gap-2.5 shrink-0">
        <img src="images/logoNoel.png" alt="<?= e(SERVER_NAME) ?>" style="width: 145px;" />
      </a>
      <nav class="flex flex-wrap items-center gap-4 text-xs sm:text-sm font-medium text-sky-100/85">
        <a href="trang-chu.php" class="hover:text-amber-300 transition-colors">Trang Chủ</a>
        <a href="gioi-thieu.php" class="hover:text-amber-300 transition-colors">Giới Thiệu</a>
        <a href="bang-xep-hang.php" class="hover:text-amber-300 transition-colors">Bảng Xếp Hạng</a>
        <a href="noel/index.php" class="hover:text-amber-300 transition-colors">Sự Kiện</a>
      </nav>
      <div class="flex items-center gap-2">
        <a href="dang-nhap.php" class="px-3.5 py-1.5 text-xs font-semibold text-slate-950 bg-amber-300 rounded-lg hover:bg-amber-200 transition-colors">Đăng Nhập</a>
      </div>
    </div>
  </header>

  <main class="relative z-10 flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-10 sm:py-14">
    <div class="max-w-lg mx-auto rounded-2xl border border-sky-300/25 bg-[#05102a]/90 p-6 sm:p-8 backdrop-blur-md space-y-6 shadow-2xl">
      <div class="border-b border-sky-400/15 pb-4">
        <p class="text-xs font-medium text-sky-300">Tạo Tài Khoản Chơi Game <?= e(SERVER_NAME) ?></p>
        <h1 class="text-2xl font-bold text-white mt-1">Đăng Ký Ngọc Rồng Online</h1>
      </div>

      <div class="flex border-b border-blue-950/80 gap-2">
        <a href="dang-nhap.php" class="pb-2.5 px-3 text-xs font-black transition-all border-b-2 border-transparent text-sky-300 hover:text-amber-200">Đăng Nhập</a>
        <a href="dang-ky.php" class="pb-2.5 px-3 text-xs font-black transition-all border-b-2 border-amber-400 text-amber-300">Đăng Ký Tài Khoản</a>
      </div>

      <?php if ($error !== ''): ?>
        <div class="rounded-xl border border-red-400/40 bg-red-950/60 px-4 py-3 text-xs text-red-200">
          <?= e($error) ?>
        </div>
      <?php endif; ?>

      <form action="dang-ky.php" method="post" class="space-y-4" autocomplete="off">
        <?= csrf_field() ?>

        <div>
          <label for="reg-user" class="block text-xs font-medium text-sky-200 mb-1.5">Tên Tài Khoản (3–20 ký tự, a-z, 0-9, _)</label>
          <input name="user" id="reg-user" type="text" required minlength="3" maxlength="20" pattern="[A-Za-z0-9_]{3,20}"
            value="<?= e($usernameVal) ?>" placeholder="Ví dụ: songoku123"
            class="w-full px-3.5 py-2.5 rounded-xl text-sm bg-[#03091c] text-white border border-sky-300/25 focus:outline-none focus:border-amber-300">
        </div>

        <div>
          <label for="reg-email" class="block text-xs font-medium text-sky-200 mb-1.5">Email Bảo Mật (Tùy chọn)</label>
          <input name="email" id="reg-email" type="email" maxlength="120"
            value="<?= e($emailVal) ?>" placeholder="name@example.com"
            class="w-full px-3.5 py-2.5 rounded-xl text-sm bg-[#03091c] text-white border border-sky-300/25 focus:outline-none focus:border-amber-300">
        </div>

        <div>
          <label for="reg-pass" class="block text-xs font-medium text-sky-200 mb-1.5">Mật Khẩu (6–32 ký tự)</label>
          <input name="pass" id="reg-pass" type="password" required minlength="6" maxlength="32"
            placeholder="Nhập mật khẩu..."
            class="w-full px-3.5 py-2.5 rounded-xl text-sm bg-[#03091c] text-white border border-sky-300/25 focus:outline-none focus:border-amber-300">
        </div>

        <div>
          <label for="reg-repass" class="block text-xs font-medium text-sky-200 mb-1.5">Nhập Lại Mật Khẩu</label>
          <input name="repass" id="reg-repass" type="password" required minlength="6" maxlength="32"
            placeholder="Nhập lại mật khẩu..."
            class="w-full px-3.5 py-2.5 rounded-xl text-sm bg-[#03091c] text-white border border-sky-300/25 focus:outline-none focus:border-amber-300">
        </div>

        <div>
          <label for="reg-captcha" class="block text-xs font-medium text-sky-200 mb-1.5">
            Xác Thực Bảo Mật: <strong class="text-amber-300 font-mono text-sm"><?= e($captchaQuestion) ?></strong>
          </label>
          <input name="captcha" id="reg-captcha" type="text" inputmode="numeric" required maxlength="6"
            placeholder="Nhập kết quả phép tính..."
            class="w-full px-3.5 py-2.5 rounded-xl text-sm bg-[#03091c] text-white border border-sky-300/25 focus:outline-none focus:border-amber-300">
        </div>

        <button type="submit"
          class="w-full py-3 rounded-xl text-sm font-bold bg-amber-300 text-slate-950 hover:bg-amber-200 transition-colors cursor-pointer">
          Tạo Tài Khoản Ngay
        </button>

        <div class="flex items-center justify-between text-xs text-sky-200/80 pt-1">
          <span>Đã có tài khoản? <a href="dang-nhap.php" class="text-amber-300 hover:text-amber-200 underline font-semibold">Đăng nhập</a></span>
          <a href="trang-chu.php" class="text-sky-300 hover:text-white underline">Về Trang Chủ</a>
        </div>
      </form>
    </div>
  </main>

  <footer class="relative z-10 border-t border-sky-300/15 bg-[#020716]/90 backdrop-blur-md mt-12">
    <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-5 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-slate-400">
      <div><strong class="text-sky-200"><?= e(SITE_TITLE) ?></strong> · Server <?= e(SERVER_PUBLIC_IP) ?>:<?= (int)SERVER_GAME_PORT ?></div>
      <div class="flex items-center gap-4">
        <a href="trang-chu.php" class="hover:text-sky-200">Trang Chủ</a>
        <a href="bang-xep-hang.php" class="hover:text-sky-200">Bảng Xếp Hạng</a>
        <a href="dang-nhap.php" class="hover:text-sky-200">Đăng Nhập</a>
      </div>
    </div>
  </footer>

  <script src="noel/assets/js/js.js" type="text/javascript"></script>
  <script type="text/javascript">
    (function () {
      var overlay = document.getElementById('snowfall-overlay');
      if (!overlay) return;
      var html = '';
      for (var i = 0; i < 20; i++) {
        var left = ((i * 5) % 100) + '%';
        var size = (i % 3 === 0 ? 10 : 6) + 'px';
        var dur = (10 + (i % 6) * 2) + 's';
        var delay = '-' + ((i * 1.4) % 12) + 's';
        html += '<div class="absolute top-0 animate-snowfall-screen" style="left:' + left + ';width:' + size + ';height:' + size + ';--snow-duration:' + dur + ';--snow-delay:' + delay + ';"><span class="block w-full h-full rounded-full bg-white/75"></span></div>';
      }
      overlay.innerHTML = html;
    })();
  </script>
</body>
</html>
