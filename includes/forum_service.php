<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

require_once __DIR__ . '/events_live.php';

function forum_hidden_event_sql(?PDO $pdo, string $alias = ''): string
{
    $ids = web_events_hidden_forum_post_ids($pdo);
    if (empty($ids)) {
        return '';
    }
    $col = ($alias !== '' ? $alias . '.' : '') . 'id';
    return ' AND ' . $col . ' NOT IN (' . implode(',', array_map('intval', $ids)) . ')';
}

function forum_categories(): array
{
    return [
        1 => ['label' => 'Thông Báo & Cập Nhật', 'short' => 'Thông Báo', 'icon' => '🔥', 'tone' => 'fire'],
        2 => ['label' => 'Hướng Dẫn & Boss', 'short' => 'Hướng Dẫn', 'icon' => '⚔️', 'tone' => 'gold'],
        3 => ['label' => 'Sự Kiện Live', 'short' => 'Sự Kiện', 'icon' => '❄️', 'tone' => 'ice'],
        0 => ['label' => 'Thảo Luận Cộng Đồng', 'short' => 'Thảo Luận', 'icon' => '💬', 'tone' => 'emerald'],
    ];
}

function forum_category_meta(int $cat): array
{
    $all = forum_categories();
    return $all[$cat] ?? $all[0];
}

function forum_get_stats(?PDO $pdo): array
{
    $empty = ['posts' => 0, 'pinned' => 0, 'comments' => 0, 'likes' => 0, 'by_cat' => [1 => 0, 2 => 0, 3 => 0, 0 => 0]];
    if (!$pdo) {
        return $empty;
    }
    $hideSql = forum_hidden_event_sql($pdo, '');
    try {
        $row = $pdo->query(
            'SELECT COUNT(*) AS posts, COALESCE(SUM(ghimbai = 1), 0) AS pinned, COALESCE(SUM(`like`), 0) AS likes ' .
            'FROM posts WHERE trangthai = 0' . $hideSql
        )->fetch(PDO::FETCH_ASSOC);
        $comments = (int)$pdo->query(
            'SELECT COUNT(*) FROM comments c INNER JOIN posts p ON p.id = c.post_id WHERE p.trangthai = 0' . forum_hidden_event_sql($pdo, 'p')
        )->fetchColumn();
        $catRows = $pdo->query(
            'SELECT theloai, COUNT(*) AS cnt FROM posts WHERE trangthai = 0' . $hideSql . ' GROUP BY theloai'
        )->fetchAll(PDO::FETCH_ASSOC);
        $byCat = [1 => 0, 2 => 0, 3 => 0, 0 => 0];
        foreach ($catRows as $cr) {
            $k = (int)$cr['theloai'];
            if (array_key_exists($k, $byCat)) {
                $byCat[$k] = (int)$cr['cnt'];
            }
        }
        return [
            'posts' => (int)($row['posts'] ?? 0),
            'pinned' => (int)($row['pinned'] ?? 0),
            'comments' => $comments,
            'likes' => (int)($row['likes'] ?? 0),
            'by_cat' => $byCat,
        ];
    } catch (Throwable $e) {
        return $empty;
    }
}

function forum_list_posts(?PDO $pdo, ?int $category = null, string $search = '', int $page = 1, int $perPage = 12): array
{
    if (!$pdo) {
        return ['items' => [], 'total' => 0, 'pages' => 1, 'page' => 1];
    }
    $page = max(1, $page);
    $perPage = max(1, min(30, $perPage));
    $where = ['p.trangthai = 0'];
    $params = [];

    if ($category !== null && array_key_exists($category, forum_categories())) {
        $where[] = 'p.theloai = :cat';
        $params[':cat'] = $category;
    }
    $search = trim($search);
    if ($search !== '') {
        $escapedSearch = str_replace(['!', '%', '_'], ['!!', '!%', '!_'], $search);
        $likePattern = '%' . $escapedSearch . '%';
        $where[] = "(p.tieude LIKE :q1 ESCAPE '!' OR p.noidung LIKE :q2 ESCAPE '!' OR p.username LIKE :q3 ESCAPE '!')";
        $params[':q1'] = $likePattern;
        $params[':q2'] = $likePattern;
        $params[':q3'] = $likePattern;
    }
    $whereSql = implode(' AND ', $where) . forum_hidden_event_sql($pdo, 'p');

    try {
        $countStmt = $pdo->prepare("SELECT COUNT(*) FROM posts p WHERE {$whereSql}");
        $countStmt->execute($params);
        $total = (int)$countStmt->fetchColumn();
        $pages = max(1, (int)ceil($total / $perPage));
        $page = min($page, $pages);
        $offset = ($page - 1) * $perPage;

        $sql = "SELECT p.id, p.tieude, p.noidung, p.username, p.created_at, p.theloai, p.ghimbai, p.`like` AS likes, " .
               "(SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comment_count " .
               "FROM posts p WHERE {$whereSql} " .
               "ORDER BY p.ghimbai DESC, p.id DESC LIMIT :lim OFFSET :off";
        $stmt = $pdo->prepare($sql);
        foreach ($params as $k => $v) {
            $stmt->bindValue($k, $v, is_int($v) ? PDO::PARAM_INT : PDO::PARAM_STR);
        }
        $stmt->bindValue(':lim', $perPage, PDO::PARAM_INT);
        $stmt->bindValue(':off', $offset, PDO::PARAM_INT);
        $stmt->execute();
        return [
            'items' => $stmt->fetchAll(PDO::FETCH_ASSOC) ?: [],
            'total' => $total,
            'pages' => $pages,
            'page' => $page,
        ];
    } catch (Throwable $e) {
        return ['items' => [], 'total' => 0, 'pages' => 1, 'page' => 1];
    }
}

function forum_get_home_posts(?PDO $pdo, int $limit = 5): array
{
    $res = forum_list_posts($pdo, null, '', 1, $limit);
    return $res['items'];
}

function forum_get_post(?PDO $pdo, int $id): ?array
{
    if (!$pdo || $id <= 0) {
        return null;
    }
    $hiddenIds = web_events_hidden_forum_post_ids($pdo);
    if (in_array($id, $hiddenIds, true)) {
        return null;
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.tieude, p.noidung, p.username, p.created_at, p.theloai, p.ghimbai, p.trangthai, p.`like` AS likes, ' .
            '(SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comment_count ' .
            'FROM posts p WHERE p.id = :id AND p.trangthai = 0 LIMIT 1'
        );
        $stmt->execute([':id' => $id]);
        $row = $stmt->fetch(PDO::FETCH_ASSOC);
        return $row ?: null;
    } catch (Throwable $e) {
        return null;
    }
}

function forum_get_related_posts(?PDO $pdo, int $excludeId, int $category, int $limit = 4): array
{
    if (!$pdo) {
        return [];
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT p.id, p.tieude, p.theloai, p.ghimbai, p.`like` AS likes, p.created_at ' .
            'FROM posts p WHERE p.trangthai = 0 AND p.id <> :ex ' . forum_hidden_event_sql($pdo, 'p') . ' ' .
            'ORDER BY (p.theloai = :cat) DESC, p.ghimbai DESC, p.id DESC LIMIT :lim'
        );
        $stmt->bindValue(':ex', $excludeId, PDO::PARAM_INT);
        $stmt->bindValue(':cat', $category, PDO::PARAM_INT);
        $stmt->bindValue(':lim', $limit, PDO::PARAM_INT);
        $stmt->execute();
        return $stmt->fetchAll(PDO::FETCH_ASSOC) ?: [];
    } catch (Throwable $e) {
        return [];
    }
}

function forum_get_comments(?PDO $pdo, int $postId): array
{
    if (!$pdo || $postId <= 0) {
        return [];
    }
    try {
        $stmt = $pdo->prepare(
            'SELECT id, post_id, nguoidung, traloi, gender, admin, created_at ' .
            'FROM comments WHERE post_id = :pid ORDER BY created_at ASC, id ASC'
        );
        $stmt->execute([':pid' => $postId]);
        return $stmt->fetchAll(PDO::FETCH_ASSOC) ?: [];
    } catch (Throwable $e) {
        return [];
    }
}

function forum_create_post(PDO $pdo, array $user, string $title, string $content, int $category, bool $pin = false): array
{
    $title = trim($title);
    $content = trim($content);
    $isAdmin = !empty($user['is_admin']);
    $titleLen = mb_strlen($title, 'UTF-8');
    $contentLen = mb_strlen($content, 'UTF-8');

    if ($titleLen < 5 || $titleLen > 160) {
        return ['ok' => false, 'error' => 'Tiêu đề cần từ 5 đến 160 ký tự.'];
    }
    if ($contentLen < 20 || $contentLen > 15000) {
        return ['ok' => false, 'error' => 'Nội dung cần từ 20 đến 15.000 ký tự.'];
    }
    if (!array_key_exists($category, forum_categories())) {
        $category = 0;
    }
    if (in_array($category, [1, 3], true) && !$isAdmin) {
        $category = 0;
    }
    $pinVal = ($isAdmin && $pin) ? 1 : 0;

    try {
        $stmt = $pdo->prepare(
            'INSERT INTO posts (tieude, noidung, username, theloai, ghimbai, trangthai, `like`) ' .
            'VALUES (:tieude, :noidung, :username, :theloai, :ghimbai, 0, 0)'
        );
        $stmt->execute([
            ':tieude' => $title,
            ':noidung' => $content,
            ':username' => (string)$user['username'],
            ':theloai' => $category,
            ':ghimbai' => $pinVal,
        ]);
        return ['ok' => true, 'id' => (int)$pdo->lastInsertId()];
    } catch (Throwable $e) {
        return ['ok' => false, 'error' => 'Không thể đăng bài lúc này. Vui lòng thử lại sau.'];
    }
}

function forum_add_comment(PDO $pdo, array $user, int $postId, string $body): array
{
    $body = trim($body);
    $len = mb_strlen($body, 'UTF-8');
    if ($len < 2 || $len > 2000) {
        return ['ok' => false, 'error' => 'Bình luận cần từ 2 đến 2.000 ký tự.'];
    }
    if (!forum_get_post($pdo, $postId)) {
        return ['ok' => false, 'error' => 'Bài viết không tồn tại hoặc đã bị ẩn.'];
    }
    try {
        $stmt = $pdo->prepare(
            'INSERT INTO comments (post_id, nguoidung, traloi, gender, admin, binhluan, server) ' .
            'VALUES (:pid, :user, :body, 0, :is_admin, 0, 1)'
        );
        $stmt->execute([
            ':pid' => $postId,
            ':user' => (string)$user['username'],
            ':body' => $body,
            ':is_admin' => !empty($user['is_admin']) ? 1 : 0,
        ]);
        return ['ok' => true];
    } catch (Throwable $e) {
        return ['ok' => false, 'error' => 'Không thể gửi bình luận lúc này.'];
    }
}

function forum_ensure_post_likes_table(PDO $pdo): bool
{
    static $ready = null;
    if ($ready !== null) {
        return $ready;
    }
    try {
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS `post_likes` (' .
            '`post_id` INT NOT NULL, ' .
            '`user_id` INT NOT NULL, ' .
            '`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP, ' .
            'PRIMARY KEY (`post_id`, `user_id`)' .
            ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $ready = true;
        return true;
    } catch (Throwable $e) {
        try {
            $pdo->query('SELECT 1 FROM `post_likes` LIMIT 1');
            $ready = true;
            return true;
        } catch (Throwable $probeErr) {
            error_log('[NROWEB FORUM LIKES TABLE] ' . $e->getMessage());
            $ready = false;
            return false;
        }
    }
}

function forum_like_rl_file(int $userId): string
{
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    $tag = substr(hash('sha256', __DIR__ . '|' . $secret), 0, 12);
    $dir = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_like_rl_' . $tag;
    if (is_link($dir)) {
        return '';
    }
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    if (is_link($dir) || !is_dir($dir)) {
        return '';
    }
    $hash = hash('sha256', 'forum_like_uid|' . $userId);
    return $dir . DIRECTORY_SEPARATOR . $hash . '.json';
}

function forum_like_rate_limit_check(int $userId, int $max = 30, int $window = 60): array
{
    $now = time();
    $file = $userId > 0 ? forum_like_rl_file($userId) : '';
    $attempts = [];
    if ($file !== '' && is_file($file) && !is_link($file)) {
        $fp = @fopen($file, 'rb');
        if ($fp && @flock($fp, LOCK_SH)) {
            $raw = stream_get_contents($fp);
            @flock($fp, LOCK_UN);
            @fclose($fp);
            $data = json_decode($raw !== false ? $raw : '{}', true);
            if (is_array($data['attempts'] ?? null)) {
                $attempts = $data['attempts'];
            }
        } elseif ($fp) {
            @fclose($fp);
        }
    } elseif (isset($_SESSION['forum_like_rl']) && is_array($_SESSION['forum_like_rl'])) {
        $attempts = $_SESSION['forum_like_rl'];
    }
    $attempts = array_values(array_filter(
        $attempts,
        static fn($ts) => is_int($ts) && ($now - $ts) < $window
    ));
    if (count($attempts) >= $max) {
        $oldest = (int)min($attempts);
        return ['blocked' => true, 'remaining' => 0, 'retry_after' => max(1, $window - ($now - $oldest))];
    }
    return ['blocked' => false, 'remaining' => $max - count($attempts), 'retry_after' => 0];
}

function forum_like_rate_limit_hit(int $userId, int $window = 60): void
{
    $now = time();
    $file = $userId > 0 ? forum_like_rl_file($userId) : '';
    if ($file !== '' && !is_link($file)) {
        $fp = @fopen($file, 'c+');
        if ($fp && @flock($fp, LOCK_EX)) {
            $raw = stream_get_contents($fp);
            $data = json_decode($raw !== false && $raw !== '' ? $raw : '{}', true);
            $attempts = is_array($data['attempts'] ?? null) ? $data['attempts'] : [];
            $attempts = array_values(array_filter(
                $attempts,
                static fn($ts) => is_int($ts) && ($now - $ts) < $window
            ));
            $attempts[] = $now;
            @ftruncate($fp, 0);
            @rewind($fp);
            @fwrite($fp, (string)json_encode(['attempts' => $attempts]));
            @fflush($fp);
            @flock($fp, LOCK_UN);
            @fclose($fp);
            return;
        }
        if ($fp) {
            @fclose($fp);
        }
    }
    $sess = (isset($_SESSION['forum_like_rl']) && is_array($_SESSION['forum_like_rl'])) ? $_SESSION['forum_like_rl'] : [];
    $sess = array_values(array_filter($sess, static fn($ts) => is_int($ts) && ($now - $ts) < $window));
    $sess[] = $now;
    $_SESSION['forum_like_rl'] = $sess;
}

function forum_toggle_like(PDO $pdo, int $postId, ?int $userId = null): array
{
    if ($userId === null || $userId <= 0) {
        return ['ok' => false, 'require_login' => true, 'error' => 'Vui lòng đăng nhập để thả tim bài viết.', 'likes' => 0, 'liked' => false];
    }
    if ($postId <= 0) {
        return ['ok' => false, 'likes' => 0, 'liked' => false];
    }
    if (!isset($_SESSION['forum_likes']) || !is_array($_SESSION['forum_likes'])) {
        $_SESSION['forum_likes'] = [];
    }
    $useTable = forum_ensure_post_likes_table($pdo);
    if ($useTable) {
        try {
            $pdo->beginTransaction();
            $stPost = $pdo->prepare('SELECT `id` FROM `posts` WHERE `id` = :id AND `trangthai` = 0 LIMIT 1 FOR UPDATE');
            $stPost->execute([':id' => $postId]);
            if (!$stPost->fetchColumn()) {
                $pdo->rollBack();
                return ['ok' => false, 'error' => 'Bài viết không tồn tại hoặc đã bị ẩn.', 'likes' => 0, 'liked' => false];
            }

            $stDel = $pdo->prepare('DELETE FROM `post_likes` WHERE `post_id` = :pid AND `user_id` = :uid');
            $stDel->execute([':pid' => $postId, ':uid' => $userId]);
            if ($stDel->rowCount() > 0) {
                $pdo->prepare('UPDATE `posts` SET `like` = GREATEST(0, `like` - 1) WHERE `id` = :id AND `trangthai` = 0')
                    ->execute([':id' => $postId]);
                unset($_SESSION['forum_likes'][$postId]);
                $liked = false;
            } else {
                $stIns = $pdo->prepare('INSERT IGNORE INTO `post_likes` (`post_id`, `user_id`) VALUES (:pid, :uid)');
                $stIns->execute([':pid' => $postId, ':uid' => $userId]);
                if ($stIns->rowCount() > 0) {
                    $pdo->prepare('UPDATE `posts` SET `like` = `like` + 1 WHERE `id` = :id AND `trangthai` = 0')
                        ->execute([':id' => $postId]);
                }
                $_SESSION['forum_likes'][$postId] = true;
                $liked = true;
            }

            $stmt = $pdo->prepare('SELECT `like` FROM `posts` WHERE `id` = :id LIMIT 1');
            $stmt->execute([':id' => $postId]);
            $likes = (int)$stmt->fetchColumn();
            $pdo->commit();
            return ['ok' => true, 'likes' => $likes, 'liked' => $liked];
        } catch (Throwable $e) {
            if ($pdo->inTransaction()) {
                $pdo->rollBack();
            }
            error_log('[NROWEB FORUM LIKE ERROR] ' . $e->getMessage());
            return ['ok' => false, 'error' => 'Không thể cập nhật lượt thích lúc này.', 'likes' => 0, 'liked' => !empty($_SESSION['forum_likes'][$postId])];
        }
    }

    // Fail closed when post_likes table does not exist (prevent session-reset like inflation)
    error_log('[NROWEB FORUM LIKE] post_likes table is unavailable; failing closed.');
    return [
        'ok' => false,
        'error' => 'Tính năng thích bài viết đang tạm bảo trì. Vui lòng thử lại sau.',
        'likes' => 0,
        'liked' => !empty($_SESSION['forum_likes'][$postId]),
    ];
}

function forum_has_liked(int $postId, ?PDO $pdo = null, ?int $userId = null): bool
{
    if ($pdo instanceof PDO && $userId !== null && $userId > 0 && $postId > 0 && forum_ensure_post_likes_table($pdo)) {
        try {
            $stmt = $pdo->prepare('SELECT 1 FROM `post_likes` WHERE `post_id` = :pid AND `user_id` = :uid LIMIT 1');
            $stmt->execute([':pid' => $postId, ':uid' => $userId]);
            return (bool)$stmt->fetchColumn();
        } catch (Throwable $e) {
            return !empty($_SESSION['forum_likes'][$postId]);
        }
    }
    return !empty($_SESSION['forum_likes'][$postId]);
}

function forum_admin_action(PDO $pdo, array $user, int $postId, string $action): array
{
    if (empty($user['is_admin'])) {
        return ['ok' => false, 'error' => 'Chỉ tài khoản Admin mới có quyền thực hiện thao tác này.'];
    }
    try {
        if ($action === 'pin') {
            $pdo->prepare('UPDATE posts SET ghimbai = 1 WHERE id = :id')->execute([':id' => $postId]);
            return ['ok' => true, 'message' => 'Đã ghim bài viết lên đầu diễn đàn.'];
        }
        if ($action === 'unpin') {
            $pdo->prepare('UPDATE posts SET ghimbai = 0 WHERE id = :id')->execute([':id' => $postId]);
            return ['ok' => true, 'message' => 'Đã bỏ ghim bài viết.'];
        }
        if ($action === 'hide') {
            $pdo->prepare('UPDATE posts SET trangthai = 1, ghimbai = 0 WHERE id = :id')->execute([':id' => $postId]);
            return ['ok' => true, 'message' => 'Đã ẩn bài viết khỏi diễn đàn.'];
        }
    } catch (Throwable $e) {
        return ['ok' => false, 'error' => 'Thao tác thất bại, vui lòng thử lại.'];
    }
    return ['ok' => false, 'error' => 'Hành động không hợp lệ.'];
}

function forum_is_safe_local_image(string $path): bool
{
    if ($path === '' || str_contains($path, '..') || str_contains($path, '//') || str_contains($path, '\\')) {
        return false;
    }
    return (bool)preg_match('#^images/[a-zA-Z0-9_./-]+\.(?:png|jpg|jpeg|gif|webp)$#i', $path);
}

function forum_item_icon_map(): array
{
    static $map = null;
    if ($map === null) {
        $file = __DIR__ . '/item_icons_map.php';
        if (is_file($file)) {
            $loaded = require $file;
            $map = is_array($loaded) ? $loaded : [];
        } else {
            $map = [];
        }
    }
    return $map;
}

function forum_render_inline_icon_img(int $iconId, string $alt, string $title = ''): string
{
    if ($iconId <= 0) {
        return '';
    }
    $src = 'images/icons_x4/' . $iconId . '.png';
    if (!forum_is_safe_local_image($src)) {
        return '';
    }
    $safeAlt = htmlspecialchars($alt, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
    $safeTitle = htmlspecialchars($title !== '' ? $title : $alt, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
    return '<img class="fx-inline-icon" src="' . $src . '" alt="' . $safeAlt . '" title="' . $safeTitle . '" loading="lazy" decoding="async">';
}

function forum_clean_display_title(string $title): string
{
    // Strip parenthesized #ID / range refs like (#285–#314) or (Bài #132)
    $title = preg_replace('/\s*\((?:[^()]*#\d+[^()]*)\)/u', '', $title) ?? $title;
    // Strip trailing or standalone #ID / #A–#B ranges like #136–#140, #1904
    $title = preg_replace('/\s*(?:·|-|–|—)?\s*#\d{1,5}(?:\s*(?:–|—|-|→|\/)\s*#?\d{1,5})*/u', '', $title) ?? $title;
    $title = preg_replace('/\s{2,}/u', ' ', $title) ?? $title;
    return trim($title, " \t\n\r\0\x0B·—–-");
}

function forum_strip_inline_icon_tokens(string $text): string
{
    $text = preg_replace('/\[(?:item|icon):\d+\]\s*/i', '', $text) ?? $text;
    $text = preg_replace('/!\[[^\]]*\]\([^)]*\)\s*/', '', $text) ?? $text;
    $text = preg_replace('/\s*\((?:[^()]*#\d+[^()]*)\)/u', '', $text) ?? $text;
    $text = preg_replace('/#\d{1,5}(?:\s*(?:–|—|-|→|\/)\s*#?\d{1,5})*/u', '', $text) ?? $text;
    $text = preg_replace('/\s{2,}/u', ' ', $text) ?? $text;
    return trim($text);
}

function forum_expand_id_group_icons(array $ids, array $iconMap, int $maxIcons = 5): string
{
    $out = [];
    $seenIcon = [];
    foreach ($ids as $id) {
        $id = (int)$id;
        if (!isset($iconMap[$id])) {
            continue;
        }
        $meta = $iconMap[$id];
        $iconId = (int)($meta['icon'] ?? 0);
        if ($iconId <= 0 || isset($seenIcon[$iconId])) {
            continue;
        }
        $seenIcon[$iconId] = true;
        $name = (string)($meta['name'] ?? '');
        $img = forum_render_inline_icon_img($iconId, $name, $name);
        if ($img !== '') {
            $out[] = $img;
        }
        if (count($out) >= $maxIcons) {
            break;
        }
    }
    return implode('', $out);
}

function forum_extract_toc(string $raw): array
{
    $lines = preg_split('/\r\n|\r|\n/', $raw) ?: [];
    $toc = [];
    $secIndex = 0;
    foreach ($lines as $line) {
        $t = trim($line);
        if (str_starts_with($t, '## ')) {
            $secIndex++;
            $title = trim(substr($t, 3));
            $title = forum_strip_inline_icon_tokens($title);
            $title = str_replace(['**', '`'], '', $title);
            $title = preg_replace('/(?<!\*)\*([^*\n]+)\*(?!\*)/', '$1', $title);
            $title = trim((string)$title);
            if ($title !== '') {
                $toc[] = [
                    'id' => 'sec-' . $secIndex,
                    'title' => $title,
                ];
            }
        }
    }
    return $toc;
}

function forum_excerpt(string $raw, int $maxLen = 145): string
{
    $lines = preg_split('/\r\n|\r|\n/', $raw) ?: [];
    $clean = [];
    foreach ($lines as $line) {
        $t = trim($line);
        if (
            $t === '' ||
            str_starts_with($t, '|') ||
            preg_match('/^\[(GIF|BANNER):/i', $t) ||
            preg_match('/^!\[[^\]]*\]\([^)]*\)$/', $t)
        ) {
            continue;
        }
        $t = preg_replace('/!\[[^\]]*\]\([^)]*\)/', '', $t);
        $t = preg_replace('/\[(?:item|icon):\d+\]\s*/i', '', (string)$t);
        $t = preg_replace('/\s*\((?:[^()]*#\d+[^()]*)\)/u', '', (string)$t);
        $t = preg_replace('/#\d{1,5}(?:\s*(?:–|—|-|→|\/)\s*#?\d{1,5})*/u', '', (string)$t);
        $t = preg_replace('/^#{1,3}\s*/', '', (string)$t);
        $t = preg_replace('/^>\s*(\[![A-Z]+\]\s*)?/i', '', (string)$t);
        $t = preg_replace('/^[-*]\s+/', '', (string)$t);
        $t = str_replace(['**', '`'], '', (string)$t);
        $t = preg_replace('/\s{2,}/u', ' ', (string)$t);
        $t = trim((string)$t);
        if ($t !== '') {
            $clean[] = $t;
        }
    }
    $text = implode(' · ', $clean);
    if (mb_strlen($text, 'UTF-8') > $maxLen) {
        return mb_substr($text, 0, $maxLen - 1, 'UTF-8') . '…';
    }
    return $text;
}

function forum_reading_minutes(string $raw): int
{
    $words = preg_split('/\s+/u', trim(strip_tags($raw)), -1, PREG_SPLIT_NO_EMPTY);
    $count = is_array($words) ? count($words) : 0;
    return max(1, (int)ceil($count / 190));
}

function forum_is_safe_link_url(string $escapedUrl): ?array
{
    $raw = html_entity_decode($escapedUrl, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
    if ($raw === '' || preg_match('/[\x00-\x20\x7f<>"\'\\\\]/', $raw)) {
        return null;
    }
    if (preg_match('#^https?://#i', $raw)) {
        $scheme = strtolower((string)parse_url($raw, PHP_URL_SCHEME));
        $host = parse_url($raw, PHP_URL_HOST);
        if (($scheme !== 'http' && $scheme !== 'https') || empty($host) || filter_var($raw, FILTER_VALIDATE_URL) === false) {
            return null;
        }
        return [
            'href' => htmlspecialchars($raw, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8'),
            'external' => true,
        ];
    }
    if (str_starts_with($raw, '/') && !str_starts_with($raw, '//')) {
        return [
            'href' => htmlspecialchars($raw, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8'),
            'external' => false,
        ];
    }
    return null;
}

function forum_format_emphasis(string $text): string
{
    $text = preg_replace('/\*\*([^*\n]+)\*\*/', '<strong class="fx-strong">$1</strong>', $text) ?? $text;
    $text = preg_replace('/(?<!\*)\*([^*\n]+)\*(?!\*)/', '<em class="fx-em">$1</em>', $text) ?? $text;
    return $text;
}

function forum_format_inline(string $escaped): string
{
    // Unwrap backticks around pure #ID tokens (e.g. `#1898` / `#1993`) so they resolve to direct icons
    $escaped = preg_replace('/`(#\d{1,5}(?:\s*(?:–|—|-|→|\/)\s*#?\d{1,5})*)`/u', '$1', $escaped) ?? $escaped;

    $codeSpans = [];
    $codePrefix = "\x00FXCODE_";
    while (str_contains($escaped, $codePrefix)) {
        $codePrefix .= 'X';
    }
    $escaped = preg_replace_callback('/`([^`\n]+)`/', static function (array $m) use (&$codeSpans, $codePrefix): string {
        $val = $m[1];
        $key = $codePrefix . count($codeSpans) . "\x00";
        $codeSpans[$key] = '<strong class="fx-strong">' . $val . '</strong>';
        return $key;
    }, $escaped) ?? $escaped;

    $iconSpans = [];
    $iconPrefix = "\x00FXICON_";
    while (str_contains($escaped, $iconPrefix) || str_contains($iconPrefix, $codePrefix)) {
        $iconPrefix .= 'X';
    }
    $iconMap = forum_item_icon_map();

    // Stash inline local images ![alt](images/icons_x4/...)
    $escaped = preg_replace_callback('/!\[([^\]\n]*)\]\(([^)\s]+)\)/', static function (array $m) use (&$iconSpans, $iconPrefix): string {
        $src = trim($m[2]);
        if (!forum_is_safe_local_image($src)) {
            return $m[0];
        }
        $alt = trim($m[1]);
        $key = $iconPrefix . count($iconSpans) . "\x00";
        $iconSpans[$key] = '<img class="fx-inline-icon" src="' . $src . '" alt="' . $alt . '" title="' . $alt . '" loading="lazy" decoding="async">';
        return $key;
    }, $escaped) ?? $escaped;

    // Stash explicit [item:ID] tokens directly as crisp x4 icon (no #ID text)
    $escaped = preg_replace_callback('/\[item:(\d+)\]/i', static function (array $m) use (&$iconSpans, $iconPrefix, $iconMap): string {
        $itemId = (int)$m[1];
        if (!isset($iconMap[$itemId])) {
            return '';
        }
        $meta = $iconMap[$itemId];
        $iconId = (int)($meta['icon'] ?? 0);
        $name = (string)($meta['name'] ?? '');
        $img = forum_render_inline_icon_img($iconId, $name, $name);
        if ($img === '') {
            return '';
        }
        $key = $iconPrefix . count($iconSpans) . "\x00";
        $iconSpans[$key] = $img;
        return $key;
    }, $escaped) ?? $escaped;

    // Stash explicit [icon:ICON_ID] tokens
    $escaped = preg_replace_callback('/\[icon:(\d+)\]/i', static function (array $m) use (&$iconSpans, $iconPrefix): string {
        $iconId = (int)$m[1];
        if ($iconId <= 0 || !is_file(__DIR__ . '/../images/icons_x4/' . $iconId . '.png')) {
            return '';
        }
        $img = forum_render_inline_icon_img($iconId, '');
        if ($img === '') {
            return '';
        }
        $key = $iconPrefix . count($iconSpans) . "\x00";
        $iconSpans[$key] = $img;
        return $key;
    }, $escaped) ?? $escaped;

    $linkSpans = [];
    $linkPrefix = "\x00FXLINK_";
    while (str_contains($escaped, $linkPrefix) || str_contains($linkPrefix, $codePrefix) || str_contains($linkPrefix, $iconPrefix)) {
        $linkPrefix .= 'X';
    }
    $escaped = preg_replace_callback('/\[([^\]\n]+)\]\(([^)\s]+)\)/', static function (array $m) use (&$linkSpans, $linkPrefix): string {
        $safe = forum_is_safe_link_url($m[2]);
        if ($safe === null) {
            return $m[0];
        }
        $label = forum_format_emphasis($m[1]);
        $attrs = $safe['external'] ? ' target="_blank" rel="noopener noreferrer"' : '';
        $key = $linkPrefix . count($linkSpans) . "\x00";
        $linkSpans[$key] = '<a class="fx-link" href="' . $safe['href'] . '"' . $attrs . '>' . $label . '</a>';
        return $key;
    }, $escaped) ?? $escaped;

    // Convert "Bài #138", "bài viết **#138**", "Cẩm nang #139" into clean clickable links without '#'
    $escaped = preg_replace_callback('/\b(bài(?:\s+viết)?)\s*(?:\*\*|\*)*#(\d{2,4})(?:\*\*|\*)*/iu', static function (array $m) use (&$linkSpans, $linkPrefix): string {
        $pid = (int)$m[2];
        $key = $linkPrefix . count($linkSpans) . "\x00";
        $linkSpans[$key] = '<a class="fx-link" href="bai-viet.php?id=' . $pid . '">' . $m[1] . ' ' . $pid . '</a>';
        return $key;
    }, $escaped) ?? $escaped;

    // Format bold/italic before replacing #ID groups
    $escaped = forum_format_emphasis($escaped);

    // Non-item contexts where #ID must be stripped cleanly without attaching random item icons
    $nonItemPrefixRe = '/(?:bài|post|map|bản\s+đồ|npc|boss|tầng|kênh|top|hạng|mốc|nv|nhiệm\s+vụ|'
        . 'set|option|opt|dòng|chỉ\s+số|số|sprint|wave|suite|đợt|cấp|lv\.?|slot|ô|'
        . 'tab|khu|zone|giai\s+đoạn|gói|phần|bước|mục|chương|tập|aura|hào\s+quang|eff|effect|'
        . 'ring|back|front|danh\s+hiệu|badge|kỹ\s+năng|skill|id|câu|phút|giây|giờ|ngày|tuần|tháng|'
        . 'season|mùa|bậc|phòng|chặng|lượt|hệ|mã|cẩm\s+nang|bộ|phần)\s*(?:[\d–—-]+\s*)?(?:<[^>]+>\s*)*$/iu';

    // Replace parenthesized #ID groups like (#663), (#381/#1150), (#1048–#1062), (#1898 / #1993)
    $out = '';
    $cursor = 0;
    if (preg_match_all('/\s*\(([^()]*#\d{1,5}[^()]*)\)/u', $escaped, $pMatches, PREG_OFFSET_CAPTURE)) {
        foreach ($pMatches[0] as $idx => $fullMatch) {
            $pos = $fullMatch[1];
            $rawFull = $fullMatch[0];
            $inner = trim($pMatches[1][$idx][0]);
            $out .= substr($escaped, $cursor, $pos - $cursor);
            $cursor = $pos + strlen($rawFull);

            $startByte = max(0, $pos - 80);
            $prefixRaw = substr($escaped, $startByte, $pos - $startByte);
            if ($startByte > 0) {
                $prefixRaw = ltrim($prefixRaw, "\x80..\xBF");
            }
            $prefixText = trim(strip_tags($prefixRaw));
            $isNonItemCtx = (preg_match($nonItemPrefixRe, $prefixText) === 1);

            if (preg_match('/^(?:(?:#\d{1,5})(?:\s*(?:–|—|-|→|\/|,|·)\s*#?\d{1,5})*\s*)+$/u', $inner)) {
                if ($isNonItemCtx) {
                    continue;
                }
                $ids = [];
                if (preg_match_all('/#(\d{1,5})\s*(?:–|—|-|→)\s*#?(\d{1,5})/u', $inner, $rm, PREG_SET_ORDER)) {
                    foreach ($rm as $r) {
                        $a = (int)$r[1];
                        $b = (int)$r[2];
                        if ($b >= $a && ($b - $a) <= 30) {
                            for ($k = $a; $k <= $b; $k++) {
                                $ids[] = $k;
                            }
                        } else {
                            $ids[] = $a;
                            $ids[] = $b;
                        }
                    }
                }
                if (preg_match_all('/#(\d{1,5})/u', $inner, $sm)) {
                    foreach ($sm[1] as $rawId) {
                        $ids[] = (int)$rawId;
                    }
                }
                $ids = array_values(array_unique($ids));
                $imgs = forum_expand_id_group_icons($ids, $iconMap, 5);
                if ($imgs === '') {
                    continue;
                }
                $key = $iconPrefix . count($iconSpans) . "\x00";
                $iconSpans[$key] = $imgs;
                $out .= ' ' . $key;
                continue;
            }

            // Mixed text + #ID inside parentheses
            $cleanedInner = preg_replace_callback('/#(\d{1,5})\s*(?:–|—|-|→)\s*#?(\d{1,5})/u', static function (array $r) use (&$iconSpans, $iconPrefix, $iconMap, $isNonItemCtx): string {
                if ($isNonItemCtx) {
                    return '';
                }
                $a = (int)$r[1];
                $b = (int)$r[2];
                $ids = ($b >= $a && ($b - $a) <= 30) ? range($a, $b) : [$a, $b];
                $imgs = forum_expand_id_group_icons($ids, $iconMap, 4);
                if ($imgs === '') {
                    return '';
                }
                $key = $iconPrefix . count($iconSpans) . "\x00";
                $iconSpans[$key] = $imgs;
                return $key;
            }, $inner) ?? $inner;
            $cleanedInner = preg_replace_callback('/#(\d{1,5})/u', static function (array $sm) use (&$iconSpans, $iconPrefix, $iconMap, $isNonItemCtx): string {
                if ($isNonItemCtx) {
                    return '';
                }
                $iid = (int)$sm[1];
                $imgs = forum_expand_id_group_icons([$iid], $iconMap, 1);
                if ($imgs === '') {
                    return '';
                }
                $key = $iconPrefix . count($iconSpans) . "\x00";
                $iconSpans[$key] = $imgs;
                return $key;
            }, $cleanedInner) ?? $cleanedInner;
            $cleanedInner = trim((string)preg_replace('/\s*(?:,|\/|·)\s*(?=[,\/·]|$)/u', '', $cleanedInner), " ,;/·-–—");
            $cleanedInner = preg_replace('/\s{2,}/u', ' ', $cleanedInner) ?? $cleanedInner;
            if ($cleanedInner !== '') {
                $out .= ' (' . $cleanedInner . ')';
            }
        }
        $out .= substr($escaped, $cursor);
        $escaped = $out;
    }

    // Replace standalone #A–#B or #A → #B ranges with up to 5 direct icons (or empty if non-item context)
    $out = '';
    $cursor = 0;
    if (preg_match_all('/(?<![A-Za-z0-9_&\/;])#(\d{1,5})\s*(?:–|—|-|→)\s*#?(\d{1,5})(?![0-9;])/u', $escaped, $rMatches, PREG_OFFSET_CAPTURE)) {
        foreach ($rMatches[0] as $idx => $fullMatch) {
            $pos = $fullMatch[1];
            $tok = $fullMatch[0];
            $a = (int)$rMatches[1][$idx][0];
            $b = (int)$rMatches[2][$idx][0];
            $out .= substr($escaped, $cursor, $pos - $cursor);
            $cursor = $pos + strlen($tok);

            $startByte = max(0, $pos - 64);
            $prefixRaw = substr($escaped, $startByte, $pos - $startByte);
            if ($startByte > 0) {
                $prefixRaw = ltrim($prefixRaw, "\x80..\xBF");
            }
            if (preg_match($nonItemPrefixRe, trim(strip_tags($prefixRaw))) === 1) {
                continue;
            }
            $ids = ($b >= $a && ($b - $a) <= 30) ? range($a, $b) : [$a, $b];
            $imgs = forum_expand_id_group_icons($ids, $iconMap, 5);
            if ($imgs === '') {
                continue;
            }
            $key = $iconPrefix . count($iconSpans) . "\x00";
            $iconSpans[$key] = $imgs;
            $out .= $key;
        }
        $out .= substr($escaped, $cursor);
        $escaped = $out;
    }

    // Replace remaining standalone #ID with direct x4 icon (NO #ID text!) or strip if non-item context
    $out = '';
    $cursor = 0;
    if (preg_match_all('/(?<![A-Za-z0-9_&\/;])#(\d{1,5})(?![0-9;])/', $escaped, $sMatches, PREG_OFFSET_CAPTURE)) {
        foreach ($sMatches[0] as $idx => $fullMatch) {
            $pos = $fullMatch[1];
            $tok = $fullMatch[0];
            $itemId = (int)$sMatches[1][$idx][0];
            $out .= substr($escaped, $cursor, $pos - $cursor);
            $cursor = $pos + strlen($tok);

            $startByte = max(0, $pos - 64);
            $prefixRaw = substr($escaped, $startByte, $pos - $startByte);
            if ($startByte > 0) {
                $prefixRaw = ltrim($prefixRaw, "\x80..\xBF");
            }
            if (preg_match($nonItemPrefixRe, trim(strip_tags($prefixRaw))) === 1) {
                continue;
            }
            if (!isset($iconMap[$itemId])) {
                continue;
            }
            $meta = $iconMap[$itemId];
            $iconId = (int)($meta['icon'] ?? 0);
            $name = (string)($meta['name'] ?? '');
            $img = forum_render_inline_icon_img($iconId, $name, $name);
            if ($img === '') {
                continue;
            }
            $key = $iconPrefix . count($iconSpans) . "\x00";
            $iconSpans[$key] = $img;
            $out .= $key;
        }
        $out .= substr($escaped, $cursor);
        $escaped = $out;
    }

    // Clean leftover empty separators like " /  / " between replaced icons
    $escaped = preg_replace('/(' . preg_quote($iconPrefix, '/') . '\d+\x00)\s*\/\s*(?=' . preg_quote($iconPrefix, '/') . ')/', '$1 ', $escaped) ?? $escaped;
    $escaped = preg_replace('/\(\s*\)/', '', $escaped) ?? $escaped;
    $escaped = preg_replace('/\s+([,.;:!?])/', '$1', $escaped) ?? $escaped;
    $escaped = preg_replace('/\s{2,}/u', ' ', $escaped) ?? $escaped;

    if ($linkSpans !== []) {
        $escaped = strtr($escaped, $linkSpans);
    }
    if ($iconSpans !== []) {
        $escaped = strtr($escaped, $iconSpans);
    }
    if ($codeSpans !== []) {
        $escaped = strtr($escaped, $codeSpans);
    }
    return $escaped;
}

function forum_render_unordered_list(array $lines, int &$i): string
{
    $n = count($lines);
    $items = [];
    while ($i < $n) {
        $raw = $lines[$i];
        if (!preg_match('/^([ \t]*)[-*]\s+(.*)$/', $raw, $lm)) {
            break;
        }
        $indent = strlen(str_replace("\t", '  ', $lm[1]));
        $item = ['html' => forum_format_inline($lm[2]), 'sub' => [], 'subTag' => 'ul'];
        $i++;
        if ($indent < 2) {
            while ($i < $n) {
                $nextRaw = $lines[$i];
                if (preg_match('/^([ \t]+)[-*]\s+(.*)$/', $nextRaw, $sm) && strlen(str_replace("\t", '  ', $sm[1])) >= 2) {
                    $item['subTag'] = 'ul';
                    $item['sub'][] = '<li>' . forum_format_inline($sm[2]) . '</li>';
                    $i++;
                } elseif (preg_match('/^([ \t]+)\d+\.\s+(.*)$/', $nextRaw, $sm) && strlen(str_replace("\t", '  ', $sm[1])) >= 2) {
                    $item['subTag'] = 'ol';
                    $item['sub'][] = '<li>' . forum_format_inline($sm[2]) . '</li>';
                    $i++;
                } else {
                    break;
                }
            }
        }
        $items[] = $item;
    }
    $out = [];
    foreach ($items as $it) {
        $subHtml = '';
        if (!empty($it['sub'])) {
            $tag = $it['subTag'];
            $cls = $tag === 'ol' ? 'fx-ol' : 'fx-list';
            $subHtml = '<' . $tag . ' class="' . $cls . ' fx-sublist">' . implode('', $it['sub']) . '</' . $tag . '>';
        }
        $out[] = '<li>' . $it['html'] . $subHtml . '</li>';
    }
    return '<ul class="fx-list">' . implode('', $out) . '</ul>';
}

function forum_is_table_sep(string $line): bool
{
    return (bool)preg_match('/^\|?[\s:\-|]+\|?$/', $line) && str_contains($line, '-');
}

function forum_split_table_row(string $line): array
{
    $trimmed = trim($line);
    $trimmed = trim($trimmed, '|');
    return array_map('trim', explode('|', $trimmed));
}

function forum_render_rich_content(string $raw): string
{
    $safe = htmlspecialchars($raw, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
    $lines = preg_split('/\r\n|\r|\n/', $safe) ?: [];
    $mediaMap = [
        'GIF:kame' => ['src' => 'images/gif/gif_supber_kame_VIP.gif', 'cap' => 'Super Kamehameha VIP'],
        'GIF:saiyan' => ['src' => 'images/gif/gif_gif_Saiyain_VIP.gif', 'cap' => 'Siêu Xayda Aura VIP'],
        'GIF:maphongba' => ['src' => 'images/gif/gif_maphongba_VIP.gif', 'cap' => 'Ma Phong Ba VIP'],
        'BANNER:noel' => ['src' => 'images/banerNoelF.png', 'cap' => 'Chuỗi Sự Kiện Live — Trả Thù Tuổi Thơ'],
        'BANNER:maps_expansion' => ['src' => 'images/banner_maps_193_197_200.png', 'cap' => '3 Bản Đồ Mới (193 · 197 · 200) & 4 Siêu Boss Thần Giới'],
    ];

    $html = [];
    $n = count($lines);
    $i = 0;
    $secIndex = 0;

    while ($i < $n) {
        $line = trim($lines[$i]);
        if ($line === '') {
            $i++;
            continue;
        }

        // Media embed [GIF:...] or [BANNER:...]
        if (preg_match('/^\[(GIF:[a-z0-9_]+|BANNER:[a-z0-9_]+)\]$/i', $line, $mm)) {
            $key = $mm[1];
            foreach ($mediaMap as $mk => $info) {
                if (strcasecmp($mk, $key) === 0) {
                    $isBanner = str_starts_with($mk, 'BANNER:');
                    $cls = $isBanner ? 'fx-media fx-media-banner' : 'fx-media fx-media-gif';
                    $html[] = '<figure class="' . $cls . '"><img src="' . $info['src'] . '" alt="' . $info['cap'] . '" loading="lazy" decoding="async"><figcaption>' . $info['cap'] . '</figcaption></figure>';
                    break;
                }
            }
            $i++;
            continue;
        }

        // Safe local markdown image ![Chú thích](images/...)
        if (preg_match('/^!\[([^\]\n]*)\]\(([^)\s]+)\)$/', $line, $im)) {
            $alt = trim($im[1]);
            $src = trim($im[2]);
            if (forum_is_safe_local_image($src)) {
                $html[] = '<figure class="fx-media fx-media-guide"><img src="' . $src . '" alt="' . $alt . '" loading="lazy" decoding="async"><figcaption>' . $alt . '</figcaption></figure>';
            }
            $i++;
            continue;
        }

        // Headings
        if (str_starts_with($line, '## ')) {
            $secIndex++;
            $title = forum_format_inline(trim(substr($line, 3)));
            $html[] = '<h2 id="sec-' . $secIndex . '" class="fx-h2"><span class="fx-h2-bar" aria-hidden="true"></span><span>' . $title . '</span></h2>';
            $i++;
            continue;
        }
        if (str_starts_with($line, '### ')) {
            $title = forum_format_inline(trim(substr($line, 4)));
            $html[] = '<h3 class="fx-h3">' . $title . '</h3>';
            $i++;
            continue;
        }

        // Horizontal rule
        if ($line === '---' || $line === '***') {
            $html[] = '<hr class="fx-hr">';
            $i++;
            continue;
        }

        // Pipe tables
        if (str_starts_with($line, '|') && $i + 1 < $n && forum_is_table_sep(trim($lines[$i + 1]))) {
            $headers = forum_split_table_row($line);
            $i += 2;
            $rows = [];
            while ($i < $n && str_starts_with(trim($lines[$i]), '|')) {
                $rows[] = forum_split_table_row($lines[$i]);
                $i++;
            }
            $tbl = '<div class="fx-table-wrap"><table class="fx-table"><thead><tr>';
            foreach ($headers as $h) {
                $tbl .= '<th>' . forum_format_inline($h) . '</th>';
            }
            $tbl .= '</tr></thead><tbody>';
            foreach ($rows as $row) {
                $tbl .= '<tr>';
                foreach ($row as $cell) {
                    $tbl .= '<td>' . forum_format_inline($cell) . '</td>';
                }
                $tbl .= '</tr>';
            }
            $tbl .= '</tbody></table></div>';
            $html[] = $tbl;
            continue;
        }

        // Callouts & blockquotes
        if (str_starts_with($line, '&gt;')) {
            $quoteLines = [];
            while ($i < $n && str_starts_with(trim($lines[$i]), '&gt;')) {
                $ql = trim($lines[$i]);
                $ql = substr($ql, 4);
                if (str_starts_with($ql, ' ')) {
                    $ql = substr($ql, 1);
                }
                $quoteLines[] = $ql;
                $i++;
            }
            $first = $quoteLines[0] ?? '';
            $tone = 'info';
            $label = 'Ghi chú';
            if (preg_match('/^\[!REWARD\]\s*(.*)$/i', $first, $cm)) {
                $tone = 'reward';
                $label = '🏆 Phần thưởng & Mốc VIP';
                $quoteLines[0] = $cm[1];
            } elseif (preg_match('/^\[!CAUTION\]\s*(.*)$/i', $first, $cm)) {
                $tone = 'warn';
                $label = '⚠️ Cảnh báo';
                $quoteLines[0] = $cm[1];
            } elseif (preg_match('/^\[!(WARN|WARNING)\]\s*(.*)$/i', $first, $cm)) {
                $tone = 'warn';
                $label = '⚠️ Lưu ý quan trọng';
                $quoteLines[0] = $cm[2];
            } elseif (preg_match('/^\[!IMPORTANT\]\s*(.*)$/i', $first, $cm)) {
                $tone = 'important';
                $label = '📌 Quan trọng';
                $quoteLines[0] = $cm[1];
            } elseif (preg_match('/^\[!NOTE\]\s*(.*)$/i', $first, $cm)) {
                $tone = 'info';
                $label = 'ℹ️ Ghi chú';
                $quoteLines[0] = $cm[1];
            } elseif (preg_match('/^\[!TIP\]\s*(.*)$/i', $first, $cm)) {
                $tone = 'tip';
                $label = '💡 Mẹo chơi';
                $quoteLines[0] = $cm[1];
            }
            $quoteLines = array_values(array_filter($quoteLines, static fn($x) => trim($x) !== ''));
            $parts = [];
            $qi = 0;
            $qn = count($quoteLines);
            while ($qi < $qn) {
                if (preg_match('/^[ \t]*[-*]\s+/', $quoteLines[$qi])) {
                    $parts[] = forum_render_unordered_list($quoteLines, $qi);
                    continue;
                }
                $textRun = [];
                while ($qi < $qn && !preg_match('/^[ \t]*[-*]\s+/', $quoteLines[$qi])) {
                    $textRun[] = forum_format_inline(trim($quoteLines[$qi]));
                    $qi++;
                }
                if ($textRun !== []) {
                    $parts[] = implode('<br>', $textRun);
                }
            }
            $body = implode('', $parts);
            $html[] = '<div class="fx-callout fx-callout-' . $tone . '"><div class="fx-callout-title">' . $label . '</div><div class="fx-callout-body">' . $body . '</div></div>';
            continue;
        }

        // Unordered list (supports 1 nesting level of indented sub-bullets)
        if (preg_match('/^[-*]\s+/', $line)) {
            $html[] = forum_render_unordered_list($lines, $i);
            continue;
        }

        // Ordered list
        if (preg_match('/^\d+\.\s+/', $line)) {
            $items = [];
            while ($i < $n && preg_match('/^\d+\.\s+(.*)$/', trim($lines[$i]), $lm)) {
                $items[] = '<li>' . forum_format_inline($lm[1]) . '</li>';
                $i++;
            }
            $html[] = '<ol class="fx-ol">' . implode('', $items) . '</ol>';
            continue;
        }

        // Paragraph
        $pLines = [];
        while ($i < $n) {
            $cur = trim($lines[$i]);
            if (
                $cur === '' ||
                str_starts_with($cur, '## ') ||
                str_starts_with($cur, '### ') ||
                str_starts_with($cur, '|') ||
                str_starts_with($cur, '&gt;') ||
                $cur === '---' ||
                $cur === '***' ||
                preg_match('/^[-*]\s+/', $cur) ||
                preg_match('/^\d+\.\s+/', $cur) ||
                preg_match('/^\[(GIF|BANNER):/i', $cur) ||
                preg_match('/^!\[[^\]\n]*\]\([^)\s]+\)$/', $cur)
            ) {
                break;
            }
            $pLines[] = forum_format_inline($cur);
            $i++;
        }
        if (!empty($pLines)) {
            $html[] = '<p class="fx-p">' . implode('<br>', $pLines) . '</p>';
        } else {
            $i++;
        }
    }

    return implode("\n", $html);
}

function forum_time_ago(string $datetime): string
{
    $ts = strtotime($datetime);
    if ($ts === false) {
        return $datetime;
    }
    $diff = time() - $ts;
    if ($diff < 60 && $diff >= 0) {
        return 'Vừa xong';
    }
    if ($diff < 3600 && $diff >= 0) {
        return floor($diff / 60) . ' phút trước';
    }
    if ($diff < 86400 && $diff >= 0) {
        return floor($diff / 3600) . ' giờ trước';
    }
    if ($diff < 604800 && $diff >= 0) {
        return floor($diff / 86400) . ' ngày trước';
    }
    return date('d/m/Y H:i', $ts);
}
