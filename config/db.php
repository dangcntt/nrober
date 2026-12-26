<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

function get_db(): ?PDO
{
    static $pdo = null;
    static $failed = false;

    if ($pdo instanceof PDO) {
        return $pdo;
    }
    if ($failed) {
        return null;
    }

    $dsn = sprintf(
        'mysql:host=%s;port=%d;dbname=%s;charset=%s',
        DB_HOST,
        DB_PORT,
        DB_NAME,
        DB_CHARSET
    );

    try {
        $pdo = new PDO($dsn, DB_USER, DB_PASS, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
            PDO::ATTR_TIMEOUT => 2,
        ]);
        try {
            $pdo->exec("SET time_zone = '+07:00'");
        } catch (PDOException $tzEx) {
            error_log('[NROWEB DB TIMEZONE] ' . $tzEx->getMessage());
        }
        return $pdo;
    } catch (PDOException $e) {
        $failed = true;
        error_log('[NROWEB DB ERROR] ' . $e->getMessage());
        return null;
    }
}
