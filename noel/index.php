<?php
require_once dirname(__DIR__) . '/includes/bootstrap.php';

$topEvent = get_top_sukien($pdo, 10);
$totalEventPoints = 0;
foreach ($topEvent as $r) {
    $totalEventPoints += (int)$r['point_sukien'];
}
$top1Name = !empty($topEvent) ? (string)$topEvent[0]['name'] : 'Chưa có';
$top1Point = !empty($topEvent) ? (int)$topEvent[0]['point_sukien'] : 0;

$displayName = $currentUser ? (!empty($currentUser['player']) ? $currentUser['player']['name'] : $currentUser['username']) : $top1Name;
$displayPoints = $currentUser && !empty($currentUser['player']) ? (int)$currentUser['player']['point_sukien'] : $top1Point;
$sessionUsername = $currentUser ? $currentUser['username'] : null;
$jsFlags = JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT;
?>
<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Sự Kiện Giáng Sinh - <?= e(SITE_TITLE) ?></title>
  <link rel="icon" href="favicon-48x48.ico" type="image/x-icon" />
  <link rel="icon" type="image/png" href="favicon-32x32.png" sizes="32x32">
  <link href="../external/fonts.googleapis.com/fonts_8f68c328f2.css" rel="stylesheet" />
  <link rel="stylesheet" href="assets/css/style.css" />
  <style>
    .gift-item { display: flex; align-items: center; gap: 8px; margin-bottom: 5px; }
    .gift-item img { width: 20px; height: 20px; object-fit: contain; }
  </style>
</head>
<body data-page="quests" class="min-h-screen relative text-slate-100 flex flex-col">
  <div aria-hidden="true" class="fixed inset-0 z-0 pointer-events-none bg-[#03091c]">
    <img src="assets/aistudio/image_34b0e8bd.png" alt="" class="w-full h-full object-cover object-center opacity-95" />
    <div class="absolute inset-0 bg-gradient-to-b from-[#03091c]/30 via-[#040f29]/50 to-[#03091c]/45"></div>
  </div>
  <div id="snowfall-overlay" aria-hidden="true" class="fixed inset-0 z-20 pointer-events-none overflow-hidden"></div>
  <header id="site-header" class="sticky top-0 z-30 border-b border-sky-300/20 bg-[#03091c]/85 backdrop-blur-md"></header>
  <div id="hero-banner-root" class="relative z-10 w-full"></div>

  <main class="relative z-10 flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8 space-y-10">
    <section aria-label="Thông tin nhân vật tham gia sự kiện" class="rounded-2xl border border-sky-300/25 bg-[#05102a]/90 px-5 py-4 sm:px-6 sm:py-5 backdrop-blur-md shadow-lg">
      <div class="grid grid-cols-1 lg:grid-cols-10 gap-5 items-center">
        <div class="lg:col-span-5 flex items-center gap-4 min-w-0">
          <div class="relative rounded-full overflow-hidden shrink-0 bg-[#071536] w-14 h-14 border-2 border-amber-300">
            <img alt="User" class="w-full h-full object-cover" src="../external/forum.ngocrongonline.com/avatar/small3897.png">
          </div>
          <div class="min-w-0 space-y-0.5">
            <div class="text-xs text-sky-300"><?= $currentUser ? 'Nhân vật đang đăng nhập' : 'Top 1 Sự Kiện ' . e(SERVER_NAME) ?></div>
            <h2 class="text-lg font-bold text-white truncate"><?= e($displayName) ?></h2>
            <p class="text-xs text-slate-300 truncate"><?= e(SERVER_NAME) ?></p>
          </div>
        </div>
        <div class="lg:col-span-5 lg:border-x lg:border-sky-400/15 lg:px-5 flex flex-col justify-center">
          <span class="text-xs font-medium text-sky-200/85">Điểm đã cống hiến</span>
          <div class="flex items-baseline gap-1.5 mt-0.5">
            <strong class="text-2xl sm:text-[26px] font-bold font-mono tabular-nums text-yellow-300"><?= format_vn_number($displayPoints) ?></strong>
            <span class="text-xs font-semibold text-amber-200 whitespace-nowrap">Điểm Sự Kiện</span>
          </div>
        </div>
      </div>
    </section>

    <div id="snowman-stage-root"></div>

    <section aria-labelledby="how-to-play-heading" class="rounded-2xl border border-sky-300/20 bg-[#05102a]/85 p-6 sm:p-8 backdrop-blur-md space-y-6">
      <div class="flex flex-col sm:flex-row sm:items-end justify-between gap-4 border-b border-sky-400/15 pb-5">
        <div>
          <p class="text-xs font-medium text-sky-300">Quy Trình Thực Hiện Trong Game · <?= e(SERVER_NAME) ?></p>
          <h2 id="how-to-play-heading" class="text-2xl font-bold text-white mt-1">Hướng Dẫn Cách Chơi &amp; Thu Thập Bông Tuyết</h2>
        </div>
        <a href="dua-top.php" class="px-4 py-2 rounded-xl text-xs font-semibold bg-[#0b214d] text-amber-300 border border-amber-300/30 hover:bg-[#112d66] transition-colors whitespace-nowrap shrink-0">Xem Bảng Xếp Hạng Đua Top</a>
      </div>
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-5">
        <div class="rounded-xl border border-sky-300/15 bg-[#030b1f]/85 p-5 space-y-2">
          <h3 class="text-base font-bold text-amber-300">01. Làm Nhiệm Bò Mộng Hằng Ngày</h3>
          <p class="text-sm text-slate-300 leading-relaxed">Đăng nhập vào game <?= e(SERVER_NAME) ?> để nhận nhiệm vụ thu thập bông tuyết.</p>
        </div>
        <div class="rounded-xl border border-sky-300/15 bg-[#030b1f]/85 p-5 space-y-2">
          <h3 class="text-base font-bold text-amber-300">02. Săn Bông Tuyết Tại Nhiệm Bò Mộng</h3>
          <p class="text-sm text-slate-300 leading-relaxed">Dễ: 1 Bông Tuyết · Khó: 3 Bông Tuyết · Siêu Khó: 5 Bông Tuyết</p>
        </div>
        <div class="rounded-xl border border-sky-300/15 bg-[#030b1f]/85 p-5 space-y-2">
          <h3 class="text-base font-bold text-amber-300">03. Đắp Người Tuyết Liên Vũ Trụ</h3>
          <p class="text-sm text-slate-300 leading-relaxed">Mang Bông Tuyết về giao nộp tại Quy Lão trong game để cộng điểm Cống Hiến.</p>
        </div>
        <div class="rounded-xl border border-sky-300/15 bg-[#030b1f]/85 p-5 space-y-2">
          <h3 class="text-base font-bold text-amber-300">04. Nhận Quà Mốc &amp; Đua Top Server</h3>
          <p class="text-sm text-slate-300 leading-relaxed">Đạt các mốc 25%, 50%, 75% và 100% để nhận quà toàn máy chủ.</p>
        </div>
      </div>
    </section>

    <section id="quests-list-root" class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start"></section>
  </main>

  <footer id="site-footer" class="relative z-10 border-t border-sky-300/15 bg-[#020716]/90 backdrop-blur-md mt-12"></footer>

  <script type="text/javascript">
    window.CSRF_TOKEN = <?= json_encode(csrf_token(), $jsFlags) ?>;
    const INITIAL_CONTRIBUTORS = [];
    var Code1 = "xxxxxx", Code2 = "xxxxxx", Code3 = "xxxxxx", Code4 = "xxxxxx";
    var topPlayerName = <?= json_encode($top1Name, $jsFlags) ?>;
    var point = <?= (int)$totalEventPoints ?>;
    var username = <?= json_encode($sessionUsername, $jsFlags) ?>;
    var uServer = <?= json_encode(SERVER_NAME, $jsFlags) ?>;
    var avtUser = "logoNoel.png";
    var uPoint1 = <?= json_encode((string)$displayPoints, $jsFlags) ?>;
    var uPoint2 = "0";
  </script>
  <script src="assets/js/js.js" type="text/javascript"></script>
  <script src="assets/js/event-logic.js" type="text/javascript"></script>
  <script src="assets/js/app.js" type="text/javascript"></script>
</body>
</html>
