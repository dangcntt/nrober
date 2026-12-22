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

require __DIR__ . '/includes/portal_header.php';
?>
        <div class="bg-content">
          <div class="title">
            <h4>Thông Tin Tài Khoản</h4>
          </div>
          <div class="content">
            <?php if ($msgOk !== ''): ?>
              <div class="nro-alert nro-alert-ok"><?= e($msgOk) ?></div>
            <?php endif; ?>
            <?php if ($msgErr !== ''): ?>
              <div class="nro-alert nro-alert-err"><?= e($msgErr) ?></div>
            <?php endif; ?>

            <table class="nro-table">
              <tbody>
                <tr><th style="width:180px;">Tên tài khoản</th><td><strong><?= e($currentUser['username']) ?></strong></td></tr>
                <tr><th>Email</th><td><?= $currentUser['email'] !== '' ? e($currentUser['email']) : '<em>Chưa cập nhật</em>' ?></td></tr>
                <tr><th>Trạng thái</th><td><?= (int)$currentUser['active'] === 1 ? 'Đã kích hoạt' : 'Chưa kích hoạt' ?></td></tr>
                <tr><th>Cấp VIP</th><td>VIP <?= (int)$currentUser['vip'] ?></td></tr>
                <tr><th>Số dư VNĐ</th><td><strong><?= format_vn_number($currentUser['vnd']) ?></strong> VNĐ</td></tr>
                <tr><th>Tổng nạp</th><td><?= format_vn_number($currentUser['tongnap']) ?> VNĐ</td></tr>
                <tr><th>Thỏi vàng web</th><td><?= format_vn_number($currentUser['thoi_vang']) ?></td></tr>
                <tr><th>Điểm sự kiện</th><td><?= format_vn_number($currentUser['event_point']) ?></td></tr>
                <tr><th>Ngày tạo</th><td><?= e($currentUser['create_time']) ?></td></tr>
                <tr><th>Đăng nhập gần nhất</th><td><?= e($currentUser['last_time_login']) ?></td></tr>
              </tbody>
            </table>
          </div>
        </div>

        <div class="bg-content">
          <div class="title">
            <h4>Nhân Vật Trong Game</h4>
          </div>
          <div class="content">
            <?php if (empty($currentUser['player'])): ?>
              <p>Tài khoản chưa tạo nhân vật trong game. Hãy vào game (<?= e(SERVER_PUBLIC_IP) ?>:<?= (int)SERVER_GAME_PORT ?>) để khởi tạo nhân vật.</p>
            <?php else: $pl = $currentUser['player']; ?>
              <table class="nro-table">
                <tbody>
                  <tr><th style="width:180px;">Tên nhân vật</th><td><strong><?= e($pl['name']) ?></strong></td></tr>
                  <tr><th>Hành tinh</th><td><?= e(gender_label((int)$pl['gender'])) ?></td></tr>
                  <tr><th>Bang hội</th><td><?= !empty($pl['clan_name']) ? e($pl['clan_name']) : '<em>Chưa gia nhập</em>' ?></td></tr>
                  <tr><th>Sức mạnh</th><td><strong><?= e(format_power_short($pl['power'])) ?></strong> (<?= format_vn_number($pl['power']) ?>)</td></tr>
                  <tr><th>Tiềm năng</th><td><?= e(format_power_short($pl['tiem_nang'])) ?></td></tr>
                  <tr><th>HP / KI / SĐ gốc</th><td><?= format_vn_number($pl['hp_goc']) ?> / <?= format_vn_number($pl['ki_goc']) ?> / <?= format_vn_number($pl['dame_goc']) ?></td></tr>
                  <tr><th>Vàng / Ngọc / Hồng ngọc</th><td><?= format_vn_number($pl['gold']) ?> / <?= format_vn_number($pl['gem']) ?> / <?= format_vn_number($pl['ruby']) ?></td></tr>
                  <tr><th>Điểm Sự Kiện / Máy Đấm</th><td><?= format_vn_number($pl['point_sukien']) ?> / <?= format_vn_number($pl['point_maydam']) ?></td></tr>
                </tbody>
              </table>
            <?php endif; ?>
          </div>
        </div>

        <div class="bg-content">
          <div class="title">
            <h4>Đổi Mật Khẩu</h4>
          </div>
          <div class="content">
            <form method="post" action="tai-khoan.php" style="max-width:360px;">
              <?= csrf_field() ?>
              <input type="hidden" name="action" value="change_password">
              <p>
                <label>Mật khẩu hiện tại:</label><br>
                <input type="password" name="old_pass" required maxlength="64" style="width:100%;padding:6px;">
              </p>
              <p>
                <label>Mật khẩu mới (6–32 ký tự):</label><br>
                <input type="password" name="new_pass" required minlength="6" maxlength="32" style="width:100%;padding:6px;">
              </p>
              <p>
                <label>Nhập lại mật khẩu mới:</label><br>
                <input type="password" name="re_pass" required minlength="6" maxlength="32" style="width:100%;padding:6px;">
              </p>
              <p>
                <button type="submit" class="nro-btn">Cập Nhật Mật Khẩu</button>
              </p>
            </form>
          </div>
        </div>
<?php
require __DIR__ . '/includes/portal_footer.php';
