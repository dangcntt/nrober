<?php
define('NO_CACHE_PAGE', true);
require_once __DIR__ . '/includes/bootstrap.php';

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'POST' && verify_csrf($_POST['csrf_token'] ?? null)) {
    logout_account();
}

$target = safe_redirect_target($_POST['redirect'] ?? $_GET['redirect'] ?? 'index.php', 'index.php');
header('Location: ' . $target);
exit;
