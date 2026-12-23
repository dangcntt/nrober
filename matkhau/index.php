<?php
define('APP_INIT', true);
require_once dirname(__DIR__) . '/config/config.php';

if (session_status() === PHP_SESSION_NONE) {
    @session_start();
}

if (!empty($_SESSION['user_id'])) {
    header('Location: /tai-khoan.php');
    exit;
}

header('Content-Type: text/html; charset=UTF-8');
header('X-Robots-Tag: noindex, nofollow');
header('Cache-Control: no-store, no-cache, must-revalidate');

$activeCommunity = array_values(array_filter(
    defined('COMMUNITY_LINKS') ? COMMUNITY_LINKS : [],
    static fn(array $item): bool => trim((string)($item['url'] ?? '')) !== ''
));
$siteName = defined('SERVER_NAME') ? SERVER_NAME : 'Trả Thù Tuổi Thơ';
?><!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta name="robots" content="noindex, nofollow">
    <title>Khôi phục mật khẩu - <?= htmlspecialchars($siteName, ENT_QUOTES, 'UTF-8') ?></title>
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            background: radial-gradient(circle at top, #2d1b0e 0%, #140f0c 55%, #0c0907 100%);
            color: #f8efe6;
            min-height: 100vh;
            display: flex;
            align-items: center;
            justify-content: center;
            padding: 24px 16px;
        }
        .card {
            width: 100%;
            max-width: 520px;
            background: rgba(28, 20, 15, 0.94);
            border: 1px solid rgba(255, 145, 0, 0.38);
            border-radius: 16px;
            padding: 28px 24px;
            box-shadow: 0 20px 60px rgba(0, 0, 0, 0.55);
        }
        .badge {
            display: inline-block;
            font-size: 12px;
            font-weight: 700;
            letter-spacing: 0.04em;
            text-transform: uppercase;
            color: #ffb74d;
            background: rgba(255, 145, 0, 0.14);
            border: 1px solid rgba(255, 145, 0, 0.32);
            border-radius: 999px;
            padding: 4px 12px;
            margin-bottom: 12px;
        }
        h1 {
            font-size: 24px;
            color: #ffb74d;
            margin-bottom: 10px;
        }
        p {
            font-size: 14.5px;
            line-height: 1.6;
            color: #e6d6c7;
            margin-bottom: 14px;
        }
        .steps {
            background: rgba(255, 255, 255, 0.04);
            border: 1px solid rgba(255, 255, 255, 0.08);
            border-radius: 12px;
            padding: 14px 16px 14px 32px;
            margin: 14px 0 18px;
            font-size: 14px;
            line-height: 1.65;
            color: #f3e6da;
        }
        .links {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
            gap: 8px;
            margin: 12px 0 20px;
        }
        .links a {
            display: block;
            text-align: center;
            text-decoration: none;
            color: #fff3e0;
            background: rgba(255, 145, 0, 0.12);
            border: 1px solid rgba(255, 145, 0, 0.32);
            border-radius: 10px;
            padding: 9px 12px;
            font-size: 13.5px;
            font-weight: 600;
            transition: background 0.15s ease, border-color 0.15s ease;
        }
        .links a:hover {
            background: rgba(255, 145, 0, 0.25);
            border-color: rgba(255, 183, 77, 0.65);
        }
        .actions {
            display: flex;
            flex-wrap: wrap;
            gap: 10px;
            margin-top: 8px;
        }
        .btn {
            flex: 1 1 140px;
            text-align: center;
            text-decoration: none;
            padding: 11px 14px;
            border-radius: 10px;
            font-size: 14px;
            font-weight: 700;
            transition: opacity 0.15s ease;
        }
        .btn:hover { opacity: 0.9; }
        .btn-primary {
            background: linear-gradient(135deg, #ff9100, #ff5722);
            color: #160d07;
        }
        .btn-secondary {
            background: rgba(255, 255, 255, 0.08);
            color: #f8efe6;
            border: 1px solid rgba(255, 255, 255, 0.16);
        }
    </style>
</head>
<body>
    <main class="card">
        <span class="badge"><?= htmlspecialchars($siteName, ENT_QUOTES, 'UTF-8') ?></span>
        <h1>Khôi phục mật khẩu</h1>
        <p>Để đảm bảo an toàn tài khoản, yêu cầu đặt lại mật khẩu được Admin xác minh thủ công qua kênh cộng đồng chính thức.</p>
        <ol class="steps">
            <li>Chuẩn bị <strong>tên đăng nhập</strong> và thông tin xác minh nhân vật trong game.</li>
            <li>Liên hệ Admin qua một trong các kênh hỗ trợ bên dưới (không gửi mật khẩu cũ cho người lạ).</li>
            <li>Nếu bạn vẫn đăng nhập được trên web, hãy vào mục <strong>Tài khoản</strong> để đổi mật khẩu ngay.</li>
        </ol>
        <?php if (!empty($activeCommunity)): ?>
            <div class="links">
                <?php foreach ($activeCommunity as $link): ?>
                    <a href="<?= htmlspecialchars((string)$link['url'], ENT_QUOTES, 'UTF-8') ?>" target="_blank" rel="noopener noreferrer">
                        <?= htmlspecialchars((string)$link['label'], ENT_QUOTES, 'UTF-8') ?>
                    </a>
                <?php endforeach; ?>
            </div>
        <?php endif; ?>
        <div class="actions">
            <a class="btn btn-primary" href="/dang-nhap.php">Đăng nhập</a>
            <a class="btn btn-secondary" href="/tai-khoan.php">Tài khoản</a>
            <a class="btn btn-secondary" href="/">Trang chủ</a>
        </div>
    </main>
</body>
</html>
