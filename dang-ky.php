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
$refVal = trim((string)($_POST['ref'] ?? $_GET['ref'] ?? ''));
if ($refVal !== '' && !preg_match('/^[a-zA-Z0-9_]{3,20}$/D', $refVal)) {
    $refVal = '';
}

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
        $res = register_account($pdo, $usernameVal, $password, $repassword, $emailVal, $refVal);
        if ($res['ok']) {
            header('Location: tai-khoan.php?welcome=1');
            exit;
        }
        $error = $res['error'];
    }
}

$captchaQuestion = captcha_generate('register');
$pageTitle = 'Đăng Ký Tài Khoản - ' . SITE_TITLE;
$activeNav = 'home';
$showHomeBanner = false;

$extraHeadHtml = <<<'HTML'
<style>
.auth-visual{border:1px solid rgba(255,212,128,0.45);min-width:0}
.auth-visual img{border:1px solid rgba(255,175,76,0.55)}
.auth-card{min-width:0;background:#fffaf1;border:1px solid #dfc198;padding:20px}
.auth-tab{border:1px solid #d9b689;background:#fff3df}
.auth-tab.is-active{border-color:#561d00}
.form-control{border:1px solid #d9b689;background:#fffdf8}
.captcha-badge{background:rgba(180,83,9,0.1);color:#78350f;border:1px solid rgba(180,83,9,0.25)}
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Tạo Tài Khoản <?= e(SERVER_NAME) ?></h2>
          <a class="nro-panel-link" href="trang-chu.php">Về Trang Chủ</a>
        </div>
        <div class="nro-panel-body">
          <div class="auth-layout">
            <div class="auth-visual">
              <div>
                <h2>Gia nhập chiến trường</h2>
                <p>Tạo tài khoản miễn phí trong 30 giây để bước vào thế giới 7 Viên Ngọc Rồng.</p>
              </div>
              <img src="images/banerNoelF.png" alt="Banner <?= e(SERVER_NAME) ?>">
              <ul class="auth-perks">
                <li>
                  <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                  Chọn 1 trong 3 hành tinh: Trái Đất, Namếc, Xayda
                </li>
                <li>
                  <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                  Chơi mượt trên PC, Android, iOS và Java
                </li>
                <li>
                  <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                  Máy chủ: <?= e(SERVER_NAME) ?> (Server 1)
                </li>
              </ul>
            </div>

            <div class="auth-card">
              <h1>Đăng Ký Tài Khoản</h1>

              <div class="auth-tabs" role="tablist">
                <a class="auth-tab" href="dang-nhap.php">Đăng Nhập</a>
                <a class="auth-tab is-active" href="dang-ky.php">Đăng Ký Tài Khoản</a>
              </div>

              <?php if ($error !== ''): ?>
                <div class="alert alert-err"><?= e($error) ?></div>
              <?php endif; ?>

              <form action="dang-ky.php" method="post" class="form-stack" autocomplete="off">
                <?= csrf_field() ?>
                <?php if ($refVal !== ''): ?>
                  <input type="hidden" name="ref" value="<?= e($refVal) ?>">
                <?php endif; ?>

                <div class="form-group">
                  <label for="reg-user">Tên tài khoản (3–20 ký tự: a-z, 0-9, _)</label>
                  <input class="form-control" name="user" id="reg-user" type="text" required minlength="3" maxlength="20" pattern="[A-Za-z0-9_]{3,20}"
                    value="<?= e($usernameVal) ?>" placeholder="Ví dụ: songoku123">
                </div>

                <div class="form-group">
                  <label for="reg-email">Email bảo mật (tùy chọn)</label>
                  <input class="form-control" name="email" id="reg-email" type="email" maxlength="120"
                    value="<?= e($emailVal) ?>" placeholder="name@example.com">
                </div>

                <div class="form-group">
                  <label for="reg-pass">Mật khẩu (6–32 ký tự)</label>
                  <input class="form-control" name="pass" id="reg-pass" type="password" required minlength="6" maxlength="32"
                    placeholder="Nhập mật khẩu...">
                </div>

                <div class="form-group">
                  <label for="reg-repass">Nhập lại mật khẩu</label>
                  <input class="form-control" name="repass" id="reg-repass" type="password" required minlength="6" maxlength="32"
                    placeholder="Nhập lại mật khẩu...">
                </div>

                <div class="form-group">
                  <label for="reg-captcha">
                    Xác thực bảo mật:
                    <span class="captcha-badge"><?= e($captchaQuestion) ?></span>
                  </label>
                  <input class="form-control" name="captcha" id="reg-captcha" type="text" inputmode="numeric" required maxlength="6"
                    placeholder="Nhập kết quả phép tính...">
                </div>

                <button type="submit" class="btn btn-primary btn-block btn-lg">Tạo Tài Khoản Ngay</button>

                <div class="auth-footer-links">
                  <span>Đã có tài khoản? <a href="dang-nhap.php"><strong>Đăng nhập</strong></a></span>
                  <a href="trang-chu.php">Về Trang Chủ</a>
                </div>
              </form>
            </div>
          </div>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
