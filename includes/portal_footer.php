<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}
$assetPrefix = $assetPrefix ?? '';
$activeCommunity = get_valid_community_links();
?>
      </main>
    </div>
  </div>

  <footer class="nro-shell-footer">
    <div class="footer-inner">
      <div class="footer-grid">
        <div>
          <div class="footer-brand"><?= e(SITE_TITLE) ?></div>
          <p>Máy chủ: <strong><?= e(SERVER_NAME) ?></strong> — <span><?= e(SITE_DOMAIN) ?></span></p>
          <p class="footer-copy">Chú Bé Rồng Online — Game nhập vai trực tuyến đa nền tảng trên PC, Android, iOS và Java.</p>
        </div>
        <div>
          <div class="footer-heading">Cộng đồng chính thức</div>
          <?php if (!empty($activeCommunity)): ?>
            <div class="footer-links">
              <?php foreach ($activeCommunity as $cLink): ?>
                <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer"><?= e($cLink['label']) ?></a>
              <?php endforeach; ?>
            </div>
          <?php else: ?>
            <p class="footer-copy">Liên kết cộng đồng đang được cập nhật.</p>
          <?php endif; ?>
        </div>
      </div>
      <div class="footer-bottom">
        <div>Game Chú Bé Rồng Số 147/QĐ-PTTH&amp;TTĐT (26/04/2025) · Giấy phép G1 số 358/GP-BTTTT (28/09/2023)</div>
        <div>Bản quyền thuộc về Gomobi · <a href="http://teamobi.com/dieukhoan.htm" target="_blank" rel="noopener noreferrer">Điều khoản sử dụng</a></div>
      </div>
    </div>
  </footer>

  <button type="button" id="backTop" class="back-top" aria-label="Cuộn lên đầu trang">
    <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
      <polyline points="18 15 12 9 6 15"></polyline>
    </svg>
  </button>

  <script src="<?= $assetPrefix ?>view/static/js/nro-redesign.js" defer></script>
  <?php if (!empty($extraBodyJs)) { echo $extraBodyJs; } ?>
</body>

</html>
