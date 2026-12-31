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
  <script>
    (function () {
      var countEl = document.getElementById('liveOnlineCount');
      var wrapEl = document.getElementById('liveOnlineWrap');
      var dotEl = document.getElementById('liveServerDot');
      if (!countEl) return;
      var endpoint = <?= json_encode($assetPrefix . 'api-online.php', JSON_UNESCAPED_SLASHES) ?>;
      var lastCount = null;
      var busy = false;
      function pollOnline() {
        if (busy || document.hidden) return;
        busy = true;
        fetch(endpoint, { cache: 'no-store' })
          .then(function (r) { return r.ok ? r.json() : null; })
          .then(function (d) {
            if (!d || !d.ok) return;
            var online = Boolean(d.server_online);
            var n = Math.max(0, Number(d.online_players || 0));
            countEl.textContent = online ? n.toLocaleString('vi-VN') : '0';
            if (dotEl) dotEl.classList.toggle('offline', !online);
            if (wrapEl) {
              wrapEl.style.color = online ? '#4ade80' : '#f87171';
              if (lastCount !== null && n > lastCount) {
                wrapEl.style.opacity = '0.45';
                setTimeout(function () { wrapEl.style.opacity = '1'; }, 220);
              }
            }
            lastCount = n;
          })
          .catch(function () {})
          .finally(function () { busy = false; });
      }
      pollOnline();
      setInterval(pollOnline, 4000);
      document.addEventListener('visibilitychange', function () {
        if (!document.hidden) pollOnline();
      });
    })();
  </script>
  <?php if (!empty($extraBodyJs)) { echo $extraBodyJs; } ?>
</body>

</html>
