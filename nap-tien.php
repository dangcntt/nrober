<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';
require_once __DIR__ . '/includes/topup_service.php';

$pageTitle = 'Nạp Tiền Tự Động - ' . SITE_TITLE;
$activeNav = 'topup';
$showHomeBanner = false;

$defaultAmount = 50000;
$presetAmounts = [20000, 50000, 100000, 200000, 500000, 1000000];
$promo = max(0.1, (float)TOPUP_PROMO_MULTIPLIER);
$syntax = $currentUser ? topup_transfer_syntax((int)$currentUser['id']) : '';

$history = [];
if ($currentUser && $pdo) {
    $hStmt = $pdo->prepare(
        'SELECT id, transaction_id, amount, description, status, sender_bank_name, created_at, is_credited ' .
        'FROM bank_transfers WHERE username = ? ORDER BY id DESC LIMIT 10'
    );
    $hStmt->execute([(string)$currentUser['username']]);
    $history = $hStmt->fetchAll(PDO::FETCH_ASSOC);
}

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Nạp Tiền Tự Động (VietQR &amp; MoMo)</h1>
          <span class="planet-pill planet-namek">
            Tỷ lệ: <?= $promo == 1.0 ? '1 : 1' : ('×' . rtrim(rtrim(number_format($promo, 2, '.', ''), '0'), '.')) ?>
          </span>
        </div>

        <div class="nro-panel-body">
          <?php if (!$currentUser): ?>
            <div class="parchment-box" style="text-align:center;padding:28px 16px;">
              <h2 style="font-size:18px;color:var(--wood-dark);margin-bottom:8px;">Vui lòng đăng nhập để lấy mã nạp riêng</h2>
              <p style="font-size:13.5px;color:var(--ink-muted);margin-bottom:16px;">
                Hệ thống tạo nội dung chuyển khoản riêng theo ID tài khoản để tự động cộng tiền chính xác trong 2 – 10 giây.
              </p>
              <a class="nro-btn nro-btn-primary" href="dang-nhap.php?redirect=nap-tien.php">Đăng nhập ngay</a>
            </div>
          <?php else: ?>
            <div id="topupLiveBanner" class="alert alert-ok" style="display:none;"></div>

            <div class="account-summary">
              <div class="summary-box">
                <div class="summary-label">Tài khoản nạp</div>
                <div class="summary-value"><?= e($currentUser['username']) ?></div>
              </div>
              <div class="summary-box">
                <div class="summary-label">Số dư VNĐ hiện tại</div>
                <div class="summary-value is-accent"><span id="tuVnd"><?= format_vn_number($currentUser['vnd']) ?></span>đ</div>
              </div>
              <div class="summary-box">
                <div class="summary-label">Tổng nạp</div>
                <div class="summary-value"><span id="tuTongnap"><?= format_vn_number($currentUser['tongnap']) ?></span>đ</div>
              </div>
              <div class="summary-box">
                <div class="summary-label">Cú pháp bắt buộc</div>
                <div class="summary-value num" style="font-size:18px;"><?= e($syntax) ?></div>
              </div>
            </div>

            <div class="parchment-box" style="margin-bottom:14px;">
              <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between;margin-bottom:12px;">
                <div style="display:flex;flex-wrap:wrap;gap:8px;">
                  <button type="button" class="nro-btn nro-btn-primary tu-tab" data-tab="vietqr">VietQR Ngân Hàng (Khuyên dùng)</button>
                  <button type="button" class="nro-btn tu-tab" data-tab="momo">Ví MoMo Cá Nhân</button>
                </div>
                <span style="font-size:12.5px;color:var(--ink-muted);">Tối thiểu: <strong class="num"><?= format_vn_number(TOPUP_MIN_AMOUNT) ?>đ</strong></span>
              </div>

              <div style="margin-bottom:12px;">
                <div style="font-size:13px;font-weight:700;color:var(--wood-dark);margin-bottom:6px;">Chọn mệnh giá cần nạp</div>
                <div style="display:flex;flex-wrap:wrap;gap:6px;margin-bottom:8px;">
                  <?php foreach ($presetAmounts as $amt): ?>
                    <button type="button" class="nro-btn tu-amt-btn<?= $amt === $defaultAmount ? ' nro-btn-primary' : '' ?>" data-amt="<?= $amt ?>">
                      <?= format_vn_number($amt) ?>đ
                    </button>
                  <?php endforeach; ?>
                </div>
                <div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <input id="tuAmountInput" type="number" min="<?= (int)TOPUP_MIN_AMOUNT ?>" step="1000" value="<?= $defaultAmount ?>"
                    style="padding:8px 12px;border:2px solid var(--wood-mid);border-radius:8px;font-weight:700;width:190px;background:#fff;">
                  <span style="font-size:13px;color:var(--ink-muted);">
                    Dự kiến nhận: <strong id="tuReceivePreview" class="num" style="color:#b45309;"><?= format_vn_number((int)round($defaultAmount * $promo)) ?>đ</strong>
                  </span>
                </div>
              </div>

              <!-- TAB 1: VietQR -->
              <div id="tuPanelVietqr" class="tu-panel" style="display:grid;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:16px;align-items:start;">
                <div style="text-align:center;background:#fff;padding:14px;border-radius:12px;border:2px solid var(--wood-mid);">
                  <img id="tuVietqrImg" src="<?= e(topup_vietqr_url($defaultAmount, $syntax)) ?>" alt="Mã VietQR nạp tiền" style="max-width:260px;width:100%;height:auto;border-radius:8px;">
                  <div style="font-size:12px;color:#57534e;margin-top:8px;">Quét bằng <strong>App MoMo</strong> hoặc bất kỳ <strong>App Ngân Hàng</strong> nào</div>
                </div>
                <div class="nro-table-wrap">
                  <table class="nro-table nro-table-kv">
                    <thead><tr><th colspan="2">Thông tin chuyển khoản VietQR</th></tr></thead>
                    <tbody>
                      <tr><th>Ngân hàng</th><td><strong><?= e(TOPUP_BANK_NAME) ?> (<?= e(TOPUP_BANK_ID) ?>)</strong></td></tr>
                      <tr>
                        <th>Số tài khoản</th>
                        <td>
                          <strong class="num"><?= e(TOPUP_BANK_ACCOUNT) ?></strong>
                          <button type="button" class="nro-btn tu-copy" data-copy="<?= e(TOPUP_BANK_ACCOUNT) ?>" style="padding:3px 9px;font-size:12px;margin-left:6px;">Copy</button>
                        </td>
                      </tr>
                      <tr><th>Chủ tài khoản</th><td><strong><?= e(TOPUP_BANK_OWNER) ?></strong></td></tr>
                      <tr>
                        <th>Số tiền</th>
                        <td>
                          <strong id="tuAmtLabelBank" class="num"><?= format_vn_number($defaultAmount) ?>đ</strong>
                          <button type="button" id="tuCopyAmtBank" class="nro-btn tu-copy" data-copy="<?= $defaultAmount ?>" style="padding:3px 9px;font-size:12px;margin-left:6px;">Copy</button>
                        </td>
                      </tr>
                      <tr>
                        <th>Nội dung CK</th>
                        <td>
                          <strong class="num" style="color:#b91c1c;"><?= e($syntax) ?></strong>
                          <button type="button" class="nro-btn tu-copy" data-copy="<?= e($syntax) ?>" style="padding:3px 9px;font-size:12px;margin-left:6px;">Copy</button>
                        </td>
                      </tr>
                    </tbody>
                  </table>
                  <p style="font-size:12.5px;color:var(--ink-muted);margin-top:8px;">
                    <strong>Lưu ý:</strong> Giữ nguyên nội dung <strong class="num"><?= e($syntax) ?></strong> để hệ thống cộng tiền tự động trong 2 – 5 giây (hỗ trợ cả SePay &amp; Casso, không sợ khóa ví).
                  </p>
                </div>
              </div>

              <!-- TAB 2: MoMo Cá Nhân -->
              <div id="tuPanelMomo" class="tu-panel" style="display:none;grid-template-columns:repeat(auto-fit,minmax(260px,1fr));gap:16px;align-items:start;">
                <div style="text-align:center;background:#fff;padding:14px;border-radius:12px;border:2px solid #a50064;">
                  <img id="tuMomoImg" src="<?= e(topup_momo_qr_url($defaultAmount, $syntax)) ?>" alt="Mã QR Ví MoMo" style="max-width:240px;width:100%;height:auto;border-radius:8px;">
                  <div style="font-size:12px;color:#a50064;font-weight:700;margin-top:8px;">Quét bằng Ví MoMo để chuyển trực tiếp</div>
                </div>
                <div class="nro-table-wrap">
                  <table class="nro-table nro-table-kv">
                    <thead><tr><th colspan="2">Thông tin chuyển khoản Ví MoMo</th></tr></thead>
                    <tbody>
                      <tr>
                        <th>Số điện thoại MoMo</th>
                        <td>
                          <strong class="num"><?= e(TOPUP_MOMO_PHONE) ?></strong>
                          <button type="button" class="nro-btn tu-copy" data-copy="<?= e(TOPUP_MOMO_PHONE) ?>" style="padding:3px 9px;font-size:12px;margin-left:6px;">Copy</button>
                        </td>
                      </tr>
                      <tr><th>Chủ ví MoMo</th><td><strong><?= e(TOPUP_MOMO_OWNER) ?></strong></td></tr>
                      <tr>
                        <th>Số tiền</th>
                        <td>
                          <strong id="tuAmtLabelMomo" class="num"><?= format_vn_number($defaultAmount) ?>đ</strong>
                          <button type="button" id="tuCopyAmtMomo" class="nro-btn tu-copy" data-copy="<?= $defaultAmount ?>" style="padding:3px 9px;font-size:12px;margin-left:6px;">Copy</button>
                        </td>
                      </tr>
                      <tr>
                        <th>Lời nhắn</th>
                        <td>
                          <strong class="num" style="color:#a50064;"><?= e($syntax) ?></strong>
                          <button type="button" class="nro-btn tu-copy" data-copy="<?= e($syntax) ?>" style="padding:3px 9px;font-size:12px;margin-left:6px;">Copy</button>
                        </td>
                      </tr>
                    </tbody>
                  </table>
                  <p style="font-size:12.5px;color:var(--ink-muted);margin-top:8px;">
                    Hệ thống tự kiểm tra biến động qua thông báo MoMo và cộng tiền tự động vào tài khoản. Nếu chuyển sai lời nhắn, vui lòng liên hệ Admin duyệt tay.
                  </p>
                </div>
              </div>
            </div>

            <div class="nro-table-wrap">
              <table class="nro-table">
                <thead>
                  <tr>
                    <th>Mã GD</th>
                    <th>Kênh</th>
                    <th style="text-align:right;">Số tiền</th>
                    <th>Trạng thái</th>
                    <th>Thời gian</th>
                  </tr>
                </thead>
                <tbody id="tuHistoryBody">
                  <?php if (empty($history)): ?>
                    <tr><td colspan="5" style="text-align:center;color:var(--ink-muted);padding:18px;">Chưa có giao dịch nạp nào. Trang sẽ tự cập nhật khi tiền về.</td></tr>
                  <?php else: foreach ($history as $row): ?>
                    <tr>
                      <td class="num" style="font-size:12px;"><?= e($row['transaction_id']) ?></td>
                      <td><?= e($row['sender_bank_name'] ?: 'Bank') ?></td>
                      <td class="num" style="text-align:right;"><strong><?= format_vn_number($row['amount']) ?>đ</strong></td>
                      <td>
                        <?php if ((int)$row['is_credited'] === 1): ?>
                          <span class="planet-pill planet-namek">Đã cộng</span>
                        <?php else: ?>
                          <span class="planet-pill planet-earth"><?= e($row['status']) ?></span>
                        <?php endif; ?>
                      </td>
                      <td class="num" style="font-size:12px;"><?= e($row['created_at']) ?></td>
                    </tr>
                  <?php endforeach; endif; ?>
                </tbody>
              </table>
            </div>

            <script>
              (function () {
                var CFG = {
                  bankId: <?= json_encode((string)TOPUP_BANK_ID) ?>,
                  bankAcc: <?= json_encode((string)TOPUP_BANK_ACCOUNT) ?>,
                  bankOwner: <?= json_encode((string)TOPUP_BANK_OWNER) ?>,
                  momoPhone: <?= json_encode(preg_replace('/\D+/', '', (string)TOPUP_MOMO_PHONE)) ?>,
                  momoOwner: <?= json_encode((string)TOPUP_MOMO_OWNER) ?>,
                  syntax: <?= json_encode($syntax) ?>,
                  promo: <?= json_encode($promo) ?>,
                  lastVnd: <?= (int)$currentUser['vnd'] ?>
                };

                function fmt(n) { return Number(n || 0).toLocaleString('vi-VN'); }
                function esc(s) {
                  return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
                    return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c];
                  });
                }

                function updateAmount(amt) {
                  var v = Math.max(1000, Math.round(Number(amt || 0)));
                  document.getElementById('tuReceivePreview').textContent = fmt(Math.round(v * CFG.promo)) + 'đ';
                  document.getElementById('tuAmtLabelBank').textContent = fmt(v) + 'đ';
                  document.getElementById('tuAmtLabelMomo').textContent = fmt(v) + 'đ';
                  document.getElementById('tuCopyAmtBank').dataset.copy = String(v);
                  document.getElementById('tuCopyAmtMomo').dataset.copy = String(v);

                  var vqr = 'https://img.vietqr.io/image/' + encodeURIComponent(CFG.bankId) + '-' + encodeURIComponent(CFG.bankAcc)
                    + '-compact2.png?amount=' + v + '&addInfo=' + encodeURIComponent(CFG.syntax)
                    + '&accountName=' + encodeURIComponent(CFG.bankOwner);
                  document.getElementById('tuVietqrImg').src = vqr;

                  var momoData = '2|99|' + CFG.momoPhone + '|' + CFG.momoOwner + '||0|0|' + v + '|' + CFG.syntax + '|transfer_myqr';
                  document.getElementById('tuMomoImg').src = 'https://api.qrserver.com/v1/create-qr-code/?size=280x280&data=' + encodeURIComponent(momoData);

                  document.querySelectorAll('.tu-amt-btn').forEach(function (b) {
                    b.classList.toggle('nro-btn-primary', Number(b.dataset.amt) === v);
                  });
                }

                document.querySelectorAll('.tu-amt-btn').forEach(function (btn) {
                  btn.addEventListener('click', function () {
                    var v = Number(btn.dataset.amt);
                    document.getElementById('tuAmountInput').value = String(v);
                    updateAmount(v);
                  });
                });
                document.getElementById('tuAmountInput').addEventListener('input', function () {
                  updateAmount(this.value);
                });

                document.querySelectorAll('.tu-tab').forEach(function (btn) {
                  btn.addEventListener('click', function () {
                    var tab = btn.dataset.tab;
                    document.querySelectorAll('.tu-tab').forEach(function (b) {
                      b.classList.toggle('nro-btn-primary', b.dataset.tab === tab);
                    });
                    document.getElementById('tuPanelVietqr').style.display = tab === 'vietqr' ? 'grid' : 'none';
                    document.getElementById('tuPanelMomo').style.display = tab === 'momo' ? 'grid' : 'none';
                  });
                });

                document.querySelectorAll('.tu-copy').forEach(function (btn) {
                  btn.addEventListener('click', function () {
                    var txt = btn.dataset.copy || '';
                    if (navigator.clipboard && navigator.clipboard.writeText) {
                      navigator.clipboard.writeText(txt);
                    }
                    var old = btn.textContent;
                    btn.textContent = 'Đã copy';
                    setTimeout(function () { btn.textContent = old; }, 1200);
                  });
                });

                // Polling mỗi 4 giây cập nhật số dư & lịch sử nạp
                setInterval(async function () {
                  try {
                    var res = await fetch('api/topup_status.php', { credentials: 'same-origin' });
                    if (!res.ok) return;
                    var data = await res.json();
                    if (!data.ok) return;
                    var newVnd = Number(data.vnd || 0);
                    document.getElementById('tuVnd').textContent = fmt(newVnd);
                    document.getElementById('tuTongnap').textContent = fmt(data.tongnap || 0);
                    if (newVnd > CFG.lastVnd) {
                      var diff = newVnd - CFG.lastVnd;
                      var banner = document.getElementById('topupLiveBanner');
                      banner.style.display = 'block';
                      banner.textContent = 'Nạp tiền thành công! Bạn vừa nhận thêm +' + fmt(diff) + ' VNĐ vào tài khoản.';
                    }
                    CFG.lastVnd = newVnd;
                    var tb = document.getElementById('tuHistoryBody');
                    if (Array.isArray(data.history) && data.history.length) {
                      tb.innerHTML = data.history.map(function (r) {
                        var st = Number(r.is_credited) === 1
                          ? '<span class="planet-pill planet-namek">Đã cộng</span>'
                          : '<span class="planet-pill planet-earth">' + esc(r.status) + '</span>';
                        return '<tr><td class="num" style="font-size:12px;">' + esc(r.transaction_id) + '</td>'
                          + '<td>' + esc(r.sender_bank_name || 'Bank') + '</td>'
                          + '<td class="num" style="text-align:right;"><strong>' + fmt(r.amount) + 'đ</strong></td>'
                          + '<td>' + st + '</td>'
                          + '<td class="num" style="font-size:12px;">' + esc(r.created_at) + '</td></tr>';
                      }).join('');
                    }
                  } catch (e) {}
                }, 4000);
              })();
            </script>
          <?php endif; ?>
        </div>
      </section>
<?php require __DIR__ . '/includes/portal_footer.php'; ?>
