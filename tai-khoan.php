<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';

if (!$currentUser) {
    header('Location: dang-nhap.php?redirect=tai-khoan.php');
    exit;
}

$pageTitle = 'Tài Khoản - ' . SITE_TITLE;
$activeNav = 'home';
$showHomeBanner = false;

$msgOk = isset($_GET['welcome']) ? 'Đăng ký tài khoản thành công! Bạn có thể dùng tài khoản này để đăng nhập vào game.' : '';
$msgErr = '';

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST' && ($_POST['action'] ?? '') === 'change_password') {
    if (!verify_csrf($_POST['csrf_token'] ?? null)) {
        $msgErr = 'Phiên biểu mẫu không hợp lệ hoặc đã hết hạn.';
    } elseif (!$pdo) {
        $msgErr = 'Không thể kết nối cơ sở dữ liệu.';
    } else {
        $res = change_account_password(
            $pdo,
            (int)$currentUser['id'],
            (string)($_POST['old_pass'] ?? ''),
            (string)($_POST['new_pass'] ?? ''),
            (string)($_POST['re_pass'] ?? '')
        );
        if ($res['ok']) {
            $msgOk = 'Đổi mật khẩu thành công!';
        } else {
            $msgErr = $res['error'];
        }
    }
}

$extraHeadHtml = <<<'HTML'
<style>
.account-summary{grid-template-columns:repeat(auto-fit,minmax(min(100%,150px),1fr))}
.summary-box{min-width:0;overflow-wrap:anywhere;background:#fffaf1;border:1px solid #dfc198}
.summary-value{overflow-wrap:anywhere}
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Hồ Sơ Chiến Binh - <?= e($currentUser['username']) ?></h1>
          <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
            <span class="planet-pill <?= (int)$currentUser['active'] === 1 ? 'planet-namek' : 'planet-saiyan' ?>">
              <?= (int)$currentUser['active'] === 1 ? 'Đã kích hoạt' : 'Chưa kích hoạt' ?>
            </span>
          </div>
        </div>

        <div class="nro-panel-body">
          <?php if ($msgOk !== ''): ?>
            <div class="alert alert-ok"><?= e($msgOk) ?></div>
          <?php endif; ?>
          <?php if ($msgErr !== ''): ?>
            <div class="alert alert-err"><?= e($msgErr) ?></div>
          <?php endif; ?>

          <div class="account-summary">
            <div class="summary-box">
              <div class="summary-label">Số dư VNĐ</div>
              <div class="summary-value is-accent"><?= format_vn_number($currentUser['vnd']) ?>đ</div>
            </div>
            <div class="summary-box">
              <div class="summary-label">Tổng nạp</div>
              <div class="summary-value"><?= format_vn_number($currentUser['tongnap']) ?>đ</div>
            </div>
            <div class="summary-box">
              <div class="summary-label">Thỏi vàng web</div>
              <div class="summary-value"><?= format_vn_number($currentUser['thoi_vang']) ?></div>
            </div>
            <div class="summary-box">
              <div class="summary-label">Cấp VIP</div>
              <div class="summary-value">VIP <?= (int)$currentUser['vip'] ?></div>
            </div>
          </div>

          <div class="account-grid">
            <div class="account-col">
              <div class="nro-table-wrap">
                <table class="nro-table nro-table-kv">
                  <thead>
                    <tr><th colspan="2">Thông tin tài khoản</th></tr>
                  </thead>
                  <tbody>
                    <tr><th>Tên tài khoản</th><td><strong><?= e($currentUser['username']) ?></strong></td></tr>
                    <tr><th>Email</th><td><?= $currentUser['email'] !== '' ? e($currentUser['email']) : '<span style="color:var(--ink-muted);">Chưa cập nhật</span>' ?></td></tr>
                    <tr><th>Điểm sự kiện</th><td class="num"><?= format_vn_number($currentUser['event_point']) ?></td></tr>
                    <tr><th>Ngày tạo</th><td class="num"><?= e($currentUser['create_time']) ?></td></tr>
                    <tr><th>Đăng nhập gần nhất</th><td class="num"><?= e($currentUser['last_time_login']) ?></td></tr>
                  </tbody>
                </table>
              </div>

              <?php if (empty($currentUser['player'])): ?>
                <div class="parchment-box">
                  <h2 style="font-size:16px;color:var(--wood-dark);margin-bottom:6px;">Nhân vật trong game</h2>
                  <p style="font-size:13.5px;color:var(--ink-muted);">
                    Tài khoản chưa tạo nhân vật trong game. Hãy đăng nhập vào máy chủ <strong><?= e(SERVER_NAME) ?></strong> để khởi tạo nhân vật.
                  </p>
                </div>
              <?php else: $pl = $currentUser['player']; ?>
                <div class="nro-table-wrap">
                  <table class="nro-table nro-table-kv">
                    <thead>
                      <tr><th colspan="2">Nhân vật trong game — <?= e($pl['name']) ?></th></tr>
                    </thead>
                    <tbody>
                      <tr><th>Hành tinh</th><td><span class="planet-pill <?= e(nro_planet_class((int)$pl['gender'])) ?>"><?= e(gender_label((int)$pl['gender'])) ?></span></td></tr>
                      <tr><th>Bang hội</th><td><?= !empty($pl['clan_name']) ? e($pl['clan_name']) : '<span style="color:var(--ink-muted);">Chưa gia nhập</span>' ?></td></tr>
                      <tr><th>Sức mạnh</th><td class="num"><strong><?= e(format_power_short($pl['power'])) ?></strong> (<?= format_vn_number($pl['power']) ?>)</td></tr>
                      <tr><th>Tiềm năng</th><td class="num"><?= e(format_power_short($pl['tiem_nang'])) ?></td></tr>
                      <tr><th>HP / KI / SĐ gốc</th><td class="num"><?= format_vn_number($pl['hp_goc']) ?> / <?= format_vn_number($pl['ki_goc']) ?> / <?= format_vn_number($pl['dame_goc']) ?></td></tr>
                      <tr><th>Vàng / Ngọc / Hồng ngọc</th><td class="num"><?= format_vn_number($pl['gold']) ?> / <?= format_vn_number($pl['gem']) ?> / <?= format_vn_number($pl['ruby']) ?></td></tr>
                      <tr><th>Sự kiện / Máy đấm</th><td class="num"><?= format_vn_number($pl['point_sukien']) ?> / <?= format_vn_number($pl['point_maydam']) ?></td></tr>
                    </tbody>
                  </table>
                </div>
              <?php endif; ?>
            </div>

            <div class="parchment-box">
              <h2 style="font-size:17px;color:var(--wood-dark);margin-bottom:12px;">Đổi mật khẩu</h2>
              <form method="post" action="tai-khoan.php" class="form-stack">
                <?= csrf_field() ?>
                <input type="hidden" name="action" value="change_password">
                <div class="form-group">
                  <label for="old_pass">Mật khẩu hiện tại</label>
                  <input id="old_pass" class="form-control" type="password" name="old_pass" required maxlength="64" placeholder="Nhập mật khẩu hiện tại">
                </div>
                <div class="form-group">
                  <label for="new_pass">Mật khẩu mới (6–32 ký tự)</label>
                  <input id="new_pass" class="form-control" type="password" name="new_pass" required minlength="6" maxlength="32" placeholder="Nhập mật khẩu mới">
                </div>
                <div class="form-group">
                  <label for="re_pass">Nhập lại mật khẩu mới</label>
                  <input id="re_pass" class="form-control" type="password" name="re_pass" required minlength="6" maxlength="32" placeholder="Xác nhận mật khẩu mới">
                </div>
                <button type="submit" class="btn btn-primary btn-block btn-lg">Cập nhật mật khẩu</button>
              </form>
            </div>
          </div>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
