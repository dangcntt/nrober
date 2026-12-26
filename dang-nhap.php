<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';

$redirect = safe_redirect_target($_GET['redirect'] ?? $_POST['redirect'] ?? 'tai-khoan.php', 'tai-khoan.php');

if ($currentUser) {
    header('Location: ' . $redirect);
    exit;
}

$error = '';
$usernameVal = '';

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST') {
    $usernameVal = trim((string)($_POST['user'] ?? ''));
    $password = (string)($_POST['pass'] ?? '');
    $captchaInput = (string)($_POST['captcha'] ?? '');
    $csrf = $_POST['csrf_token'] ?? null;

    if (!verify_csrf($csrf)) {
        $error = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn. Vui lòng thử lại.';
    } elseif (!captcha_verify($captchaInput, 'login')) {
        $error = 'Mã xác nhận chưa đúng hoặc đã hết hạn.';
    } elseif (!$pdo) {
        $error = 'Không thể kết nối cơ sở dữ liệu ' . DB_NAME . '. Vui lòng kiểm tra MySQL.';
    } else {
        $res = login_account($pdo, $usernameVal, $password);
        if ($res['ok']) {
            header('Location: ' . $redirect);
            exit;
        }
        $error = $res['error'];
    }
}

$captchaQuestion = captcha_generate('login');
$pageTitle = 'Đăng Nhập - ' . SITE_TITLE;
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
          <h2 class="nro-panel-title">Cổng Tài Khoản <?= e(SERVER_NAME) ?></h2>
          <a class="nro-panel-link" href="trang-chu.php">Về Trang Chủ</a>
        </div>
        <div class="nro-panel-body">
          <div class="auth-layout">
            <div class="auth-visual">
              <div>
                <h2>Đăng nhập chiến binh</h2>
                <p>Theo dõi nhân vật, số dư VNĐ, điểm sự kiện và đổi mật khẩu bảo mật ngay trên website.</p>
              </div>
              <img src="images/banerNoelF.png" alt="Banner <?= e(SERVER_NAME) ?>">
              <ul class="auth-perks">
                <li>
                  <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                  Dùng chung tài khoản đăng nhập trực tiếp trong game
                </li>
                <li>
                  <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                  Xem nhanh HP / KI / Sức đánh &amp; Bang hội
                </li>
                <li>
                  <svg class="icon-sm" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"></polyline></svg>
                  Không chia sẻ mật khẩu với bất kỳ ai
                </li>
              </ul>
            </div>

            <div class="auth-card">
              <h1>Đăng Nhập</h1>

              <div class="auth-tabs" role="tablist">
                <a class="auth-tab is-active" href="dang-nhap.php">Đăng Nhập</a>
                <a class="auth-tab" href="dang-ky.php">Đăng Ký Tài Khoản</a>
              </div>

              <?php if ($error !== ''): ?>
                <div class="alert alert-err"><?= e($error) ?></div>
              <?php endif; ?>

              <form id="login-form" action="dang-nhap.php" method="post" class="form-stack" autocomplete="off">
                <?= csrf_field() ?>
                <input type="hidden" name="redirect" value="<?= e($redirect) ?>">

                <div class="form-group">
                  <label for="inp-user">Tên tài khoản</label>
                  <input class="form-control" name="user" id="inp-user" type="text" required maxlength="20" pattern="[A-Za-z0-9_]{1,20}"
                    value="<?= e($usernameVal) ?>" placeholder="Nhập tài khoản game...">
                </div>

                <div class="form-group">
                  <label for="inp-pass">Mật khẩu</label>
                  <input class="form-control" name="pass" id="inp-pass" type="password" required maxlength="64" placeholder="Nhập mật khẩu...">
                </div>

                <div class="form-group">
                  <label for="inp-server">Máy chủ</label>
                  <select class="form-control" name="server" id="inp-server">
                    <?php foreach (SERVER_LIST as $svId => $svLabel): ?>
                      <option value="<?= (int)$svId ?>"><?= e($svLabel) ?></option>
                    <?php endforeach; ?>
                  </select>
                </div>

                <div class="form-group">
                  <label for="inp-captcha">
                    Xác thực bảo mật:
                    <span class="captcha-badge"><?= e($captchaQuestion) ?></span>
                  </label>
                  <input class="form-control" name="captcha" id="inp-captcha" type="text" inputmode="numeric" required maxlength="6"
                    placeholder="Nhập kết quả phép tính...">
                </div>

                <button type="submit" class="btn btn-primary btn-block btn-lg">Đăng Nhập</button>

                <div class="auth-footer-links">
                  <span>Chưa có tài khoản? <a href="dang-ky.php"><strong>Đăng ký ngay</strong></a></span>
                  <a href="trang-chu.php">Về Trang Chủ</a>
                </div>
              </form>
            </div>
          </div>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
