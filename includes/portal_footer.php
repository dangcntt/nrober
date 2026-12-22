<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}
?>
      </div>
    </div>
    <br>
    <div class="bg_tree"></div>
    <div class="foot_bg"></div>
    <div class="left_b_bottom">
      <div class="right_b_bottom">
        <div class="footer">
          <div class="left_bottom"></div>
          <div class="right_bottom"></div>
        </div>
      </div>
    </div>
    <div class="copyright" style="line-height: 1.5">
      <?php
      $activeCommunity = array_values(array_filter(COMMUNITY_LINKS, static fn($item) => !empty($item['url'])));
      if (!empty($activeCommunity)):
      ?>
        <p style="margin: 6px 0 8px;">
          <strong>Cộng Đồng <?= e(SERVER_NAME) ?>:</strong>
          <?php foreach ($activeCommunity as $idx => $cLink): ?>
            <?= $idx > 0 ? ' · ' : ' ' ?>
            <a href="<?= e(safe_url($cLink['url'])) ?>" target="_blank" rel="noopener noreferrer" style="text-decoration:underline;"><?= e($cLink['label']) ?></a>
          <?php endforeach; ?>
        </p>
      <?php endif; ?>
      <p>
        Máy Chủ: <strong><?= e(SERVER_NAME) ?></strong> (<?= e(SERVER_PUBLIC_IP) ?>:<?= (int)SERVER_GAME_PORT ?>)
      </p>
      <p>
        Game Chú Bé Rồng Số 147/QĐ-PTTH&TTĐT do Bộ Thông Tin và Truyền Thông cấp ngày 26/04/2025
      </p>
      <p>
        Giấy phép cung cấp dịch vụ trò chơi điện tử G1 trên mạng số: 358/GP-BTTTT — do Bộ Thông Tin và Truyền Thông cấp ngày 28 tháng 9 năm 2023
      </p>
      Bản Quyền thuộc về Gomobi - <a href="http://teamobi.com/dieukhoan.htm" target="_blank" rel="noopener noreferrer"><small>Điều Khoản Sử Dụng</small></a>
    </div>
  </div>

  <script src="external/ajax.googleapis.com/ajax/libs/jquery/3.7.1/jquery.min.js" type="text/javascript"></script>
  <script src="view/static/js/ThreeCanvas.js" type="text/javascript"></script>
  <script src="view/static/js/Snow3d.js" type="text/javascript"></script>
  <script src="view/static/js/animation.js" type="text/javascript"></script>
  <script src="view/static/js/tp.js" type="text/javascript"></script>
  <script src="view/static/js/tpsk.js" type="text/javascript"></script>
  <?php if (!empty($extraBodyJs)) { echo $extraBodyJs; } ?>
  <script type="text/javascript">
    (function ($) {
      "use strict";
      $(function () {
        if ($('#backTop').length) {
          var scrollTrigger = 100;
          var backToTop = function () {
            if ($(window).scrollTop() > scrollTrigger) {
              $('#backTop').addClass('show');
            } else {
              $('#backTop').removeClass('show');
            }
          };
          backToTop();
          $(window).on('scroll', backToTop);
          $('#backTop').on('click', function (e) {
            e.preventDefault();
            $('html,body').animate({ scrollTop: 0 }, 700);
          });
        }
      });
    })(jQuery);
  </script>
</body>

</html>
