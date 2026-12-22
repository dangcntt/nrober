<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}
$assetPrefix = $assetPrefix ?? '';
$activeCommunity = array_values(array_filter(COMMUNITY_LINKS, static fn($item) => !empty($item['url'])));
?>
      </main>

      <footer class="nro-shell-footer">
        <div class="footer-grid">
          <div>
            <div class="footer-brand"><?= e(SITE_TITLE) ?></div>
            <p>Máy chủ: <strong><?= e(SERVER_NAME) ?></strong> (<span class="num"><?= e(SERVER_PUBLIC_IP) ?>:<?= (int)SERVER_GAME_PORT ?></span>)</p>
            <p style="margin-top:4px;color:rgba(255,248,234,0.82);">Chú Bé Rồng Online — Game nhập vai trực tuyến đa nền tảng trên PC, Android, iOS và Java.</p>
          </div>
          <div>
            <div style="font-weight:800;color:#fff6e0;margin-bottom:4px;">Cộng đồng chính thức <?= e(SERVER_NAME) ?></div>
            <?php if (!empty($activeCommunity)): ?>
              <div class="footer-links">
                <?php foreach ($activeCommunity as $cLink): ?>
                  <?php $cleanLabel = trim(preg_replace('/^[^\p{L}\p{N}]+/u', '', $cLink['label'])); ?>
                  <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer"><?= e($cleanLabel !== '' ? $cleanLabel : $cLink['label']) ?></a>
                <?php endforeach; ?>
              </div>
            <?php endif; ?>
          </div>
        </div>
        <div class="footer-bottom">
          <div>Game Chú Bé Rồng Số 147/QĐ-PTTH&amp;TTĐT (26/04/2025) · Giấy phép G1 số 358/GP-BTTTT (28/09/2023)</div>
          <div>Bản quyền thuộc về Gomobi · <a href="http://teamobi.com/dieukhoan.htm" target="_blank" rel="noopener noreferrer">Điều khoản sử dụng</a></div>
        </div>
      </footer>
    </div>
  </div>

  <button type="button" id="backTop" class="back-top" aria-label="Cuộn lên đầu trang">
    <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
      <polyline points="18 15 12 9 6 15"></polyline>
    </svg>
  </button>

  <script src="<?= $assetPrefix ?>view/static/js/nro-redesign.js" defer></script>
  <?php if (!empty($extraBodyJs)) { echo $extraBodyJs; } ?>
</body>

</html>
