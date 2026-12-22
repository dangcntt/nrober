<?php
require_once dirname(__DIR__) . '/includes/bootstrap.php';

$topEvent = get_top_sukien($pdo, 50);
$contributors = [];
$totalEventPoints = 0;

if (!empty($topEvent)) {
    foreach ($topEvent as $r) {
        $pts = (int)$r['point_sukien'];
        $totalEventPoints += $pts;
        $contributors[] = [
            'id' => (int)$r['id'],
            'name' => (string)$r['name'],
            'server' => SERVER_NAME,
            'serverId' => SERVER_NAME,
            'snowflakes' => $pts,
            'lastUpdatedLabel' => 1,
            'avatarVariant' => '../external/forum.ngocrongonline.com/avatar/6101.gif',
            'powerText' => 5,
            'favoriteQuest' => 20,
        ];
    }
} else {
    // Fallback sang bảng xếp hạng sức mạnh thực tế từ bảng player nếu chưa có điểm sự kiện
    $topPower = get_top_power($pdo, 20);
    foreach ($topPower as $r) {
        $contributors[] = [
            'id' => (int)$r['id'],
            'name' => (string)$r['name'],
            'server' => SERVER_NAME . ' (' . gender_label((int)$r['gender']) . ')',
            'serverId' => SERVER_NAME,
            'snowflakes' => (int)$r['power'],
            'lastUpdatedLabel' => 1,
            'avatarVariant' => '../external/forum.ngocrongonline.com/avatar/6101.gif',
            'powerText' => 5,
            'favoriteQuest' => 20,
        ];
    }
}

$top1Name = !empty($contributors) ? (string)$contributors[0]['name'] : 'Chưa có';
$sessionUsername = $currentUser ? $currentUser['username'] : null;
$jsFlags = JSON_HEX_TAG | JSON_HEX_AMP | JSON_HEX_APOS | JSON_HEX_QUOT;
?>
<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Đua Top Sự Kiện - <?= e(SITE_TITLE) ?></title>
  <link rel="icon" href="favicon-48x48.ico" type="image/x-icon" />
  <link rel="icon" type="image/png" href="favicon-32x32.png" sizes="32x32">
  <link href="../external/fonts.googleapis.com/fonts_8f68c328f2.css" rel="stylesheet" />
  <link rel="stylesheet" href="assets/css/style.css" />
  <style>
    .gift-item { display: flex; align-items: center; gap: 8px; margin-bottom: 5px; }
    .gift-item img { width: 20px; height: 20px; object-fit: contain; }
  </style>
</head>
<body data-page="leaderboard" class="min-h-screen relative text-slate-100 flex flex-col">
  <div aria-hidden="true" class="fixed inset-0 z-0 pointer-events-none bg-[#03091c]">
    <img src="assets/aistudio/image_34b0e8bd.png" alt="" class="w-full h-full object-cover object-center opacity-95" />
    <div class="absolute inset-0 bg-gradient-to-b from-[#03091c]/30 via-[#040f29]/50 to-[#03091c]/45"></div>
  </div>
  <div id="snowfall-overlay" aria-hidden="true" class="fixed inset-0 z-20 pointer-events-none overflow-hidden"></div>
  <header id="site-header" class="sticky top-0 z-30 border-b border-sky-300/20 bg-[#03091c]/85 backdrop-blur-md"></header>
  <div id="hero-banner-root" class="relative z-10 w-full"></div>
  <main id="leaderboard-root" class="relative z-10 flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8"></main>
  <footer id="site-footer" class="relative z-10 border-t border-sky-300/15 bg-[#020716]/90 backdrop-blur-md mt-12"></footer>

  <script type="text/javascript">
    window.CSRF_TOKEN = <?= json_encode(csrf_token(), $jsFlags) ?>;
    const INITIAL_CONTRIBUTORS = <?= json_encode($contributors, $jsFlags | JSON_UNESCAPED_UNICODE) ?>;
    var Code1 = "xxxxxx", Code2 = "xxxxxx", Code3 = "xxxxxx", Code4 = "xxxxxx";
    var topPlayerName = <?= json_encode($top1Name, $jsFlags) ?>;
    var point = <?= (int)$totalEventPoints ?>;
    var username = <?= json_encode($sessionUsername, $jsFlags) ?>;
    var uServer = <?= json_encode(SERVER_NAME, $jsFlags) ?>;
    var avtUser = "logoNoel.png";
    var uPoint1 = "0";
    var uPoint2 = "0";
  </script>
  <script src="assets/js/js.js" type="text/javascript"></script>
  <script src="assets/js/event-logic.js" type="text/javascript"></script>
  <script src="assets/js/app.js" type="text/javascript"></script>
</body>
</html>
