<?php
/**
 * Modular Web Admin Operations API Handler (PHP 8.0+ compatible).
 * Covers:
 * - Enhanced Events Detail & Logs (`events_detail`)
 * - Module 05: Bots Live (`bots_list`, `bot_action`)
 * - Module 06: Clans (`clans_list`, `clan_detail`, `clan_save`, `clan_member_action`, `clan_delete`)
 * - Module 07: Market (`consign_list`, `consign_action`, `trade_logs_list`, `trade_logs_cleanup`)
 * - Module 08: Operations (`ops_overview`, `ops_top_events`, `ops_update_rates`, `ops_notify_save`,
 *   `ops_notify_delete`, `ops_napthe_action`, `ops_super_rank_action`, `posts_list`, `post_save`,
 *   `post_delete`, `server_maintenance`)
 * - Module 02 & 03 Extras (`player_kick`, `account_create`, `account_quick_balance`, `account_delete`)
 */

if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

function admin_ops_require_post(string $method): void
{
    if ($method !== 'POST') {
        admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ phương thức POST.'], 405);
    }
}

function admin_ops_strlen(string $s): int
{
    return function_exists('mb_strlen') ? mb_strlen($s, 'UTF-8') : strlen($s);
}

function admin_ops_substr(string $s, int $start, int $length): string
{
    return function_exists('mb_substr') ? mb_substr($s, $start, $length, 'UTF-8') : substr($s, $start, $length);
}

function admin_ops_format_option_label(string $tpl, int $param): string
{
    if (strpos($tpl, '#') !== false) {
        return str_replace('#', (string)$param, $tpl);
    }
    return $tpl . ' (' . $param . ')';
}

function admin_ops_clan_role_label(int $role): string
{
    if ($role === 0) {
        return 'Bang chủ';
    }
    if ($role === 1) {
        return 'Phó bang';
    }
    return 'Thành viên';
}

function admin_ops_event_boss_hints(): array
{
    return [
        'LUNNAR_NEW_YEAR' => 'Lân Con & Boss Sự Kiện Tết (LunarNewYearEventManager)',
        'INTERNATIONAL_WOMANS_DAY' => 'Không có Boss riêng — sự kiện Hoa hồng & Hộp quà 8/3',
        'CHRISTMAS' => 'Ông Già Noel (ChristmasEventManager)',
        'HALLOWEEN' => 'Bí Ma, Ma Trơi, Dơi Nhí (HalloweenEventManager)',
        'HUNG_VUONG' => 'Sơn Tinh, Thủy Tinh (HungVuongEventManager)',
        'TRUNG_THU' => 'Thỏ Ngọc, Khỉ Đột & Boss Trung Thu (TrungThuEventManager)',
        'TOP_UP' => 'Không có Boss riêng — sự kiện Đua Top Nạp toàn server',
    ];
}

function admin_ops_fetch_top_events(PDO $pdo, int $limit = 20): array
{
    $limit = max(1, min(100, $limit));
    $sql = 'SELECT id, name, head, gender, point_sukien, point_maydam, thachdauwhis, point_sukien1, point_sukien2, event_point '
        . 'FROM player '
        . 'ORDER BY point_sukien DESC, thachdauwhis DESC, point_maydam DESC, id ASC '
        . 'LIMIT ' . $limit;
    $rows = [];
    foreach ($pdo->query($sql)->fetchAll() as $r) {
        $rows[] = [
            'id' => (int)$r['id'],
            'name' => (string)$r['name'],
            'head' => (int)$r['head'],
            'gender' => (int)$r['gender'],
            'point_sukien' => (int)$r['point_sukien'],
            'point_maydam' => (int)$r['point_maydam'],
            'thachdauwhis' => (int)$r['thachdauwhis'],
            'point_sukien1' => (int)$r['point_sukien1'],
            'point_sukien2' => (int)$r['point_sukien2'],
            'event_point' => (int)$r['event_point'],
        ];
    }
    return $rows;
}

/**
 * Decodes `clan.members` (JSON array of JSON-encoded objects or direct objects),
 * mirroring WebAdminGameOps.parseClanMembersRaw().
 */
function admin_ops_parse_clan_members(?string $raw): array
{
    if ($raw === null || trim($raw) === '') {
        return [];
    }
    $outer = json_decode($raw, true);
    if (!is_array($outer)) {
        return [];
    }
    $members = [];
    foreach ($outer as $entry) {
        $mObj = null;
        if (is_array($entry)) {
            $mObj = $entry;
        } elseif (is_string($entry) && trim($entry) !== '') {
            $decoded = json_decode($entry, true);
            if (is_array($decoded)) {
                $mObj = $decoded;
            }
        }
        if (!is_array($mObj) || !isset($mObj['id'])) {
            continue;
        }
        $pid = (int)$mObj['id'];
        $role = isset($mObj['role']) ? (int)$mObj['role'] : 2;
        $members[] = [
            'id' => $pid,
            'name' => isset($mObj['name']) ? (string)$mObj['name'] : ('Player #' . $pid),
            'head' => (int)($mObj['head'] ?? 0),
            'body' => (int)($mObj['body'] ?? 0),
            'leg' => (int)($mObj['leg'] ?? 0),
            'role' => $role,
            'role_label' => admin_ops_clan_role_label($role),
            'power' => (int)($mObj['power'] ?? 0),
            'donate' => (int)($mObj['donate'] ?? 0),
            'receive_donate' => (int)($mObj['receive_donate'] ?? 0),
            'member_point' => (int)($mObj['member_point'] ?? 0),
            'clan_point' => (int)($mObj['clan_point'] ?? 0),
            'join_time' => (int)($mObj['join_time'] ?? 0),
            'ask_pea_time' => (int)($mObj['ask_pea_time'] ?? 0),
        ];
    }
    return $members;
}

/**
 * Encodes `clan.members` back into JSON array of JSON strings,
 * mirroring WebAdminGameOps.encodeClanMembersRaw().
 */
function admin_ops_encode_clan_members(array $members): string
{
    $outer = [];
    foreach ($members as $m) {
        if (!is_array($m) || !isset($m['id'])) {
            continue;
        }
        $row = [
            'id' => (int)$m['id'],
            'name' => (string)($m['name'] ?? ''),
            'head' => (int)($m['head'] ?? 0),
            'body' => (int)($m['body'] ?? 0),
            'leg' => (int)($m['leg'] ?? 0),
            'role' => (int)($m['role'] ?? 2),
            'donate' => (int)($m['donate'] ?? 0),
            'receive_donate' => (int)($m['receive_donate'] ?? 0),
            'member_point' => (int)($m['member_point'] ?? 0),
            'clan_point' => (int)($m['clan_point'] ?? 0),
            'join_time' => (int)($m['join_time'] ?? 0),
            'ask_pea_time' => (int)($m['ask_pea_time'] ?? 0),
            'power' => (int)($m['power'] ?? 0),
        ];
        $outer[] = json_encode($row, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    }
    return json_encode($outer, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
}

function admin_ops_format_leader_str(?array $leader): string
{
    if (!is_array($leader)) {
        return '[0,0,0,0,0]';
    }
    return json_encode([
        (int)($leader['id'] ?? 0),
        (string)($leader['name'] ?? ''),
        (int)($leader['head'] ?? 0),
        (int)($leader['body'] ?? 0),
        (int)($leader['leg'] ?? 0),
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
}

function admin_ops_load_flags(PDO $pdo): array
{
    $flags = [];
    $map = [];
    try {
        foreach ($pdo->query('SELECT id, NAME, icon_id FROM flag_bag ORDER BY id ASC')->fetchAll() as $r) {
            $fid = (int)$r['id'];
            $item = [
                'id' => $fid,
                'name' => (string)$r['NAME'],
                'icon_id' => (int)$r['icon_id'],
            ];
            $flags[] = $item;
            $map[$fid] = $item;
        }
    } catch (Throwable $e) {
        // Ignore if flag_bag unavailable
    }
    return ['list' => $flags, 'map' => $map];
}

function admin_ops_fetch_posts(PDO $pdo, string $q = '', int $limit = 50): array
{
    $limit = max(1, min(200, $limit));
    $sql = 'SELECT p.id, p.tieude, p.noidung, p.username, p.created_at, p.theloai, p.ghimbai, p.image, '
        . 'p.trangthai, p.tinhtrang, p.`like`, '
        . '(SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comments_count '
        . 'FROM posts p ';
    $params = [];
    if ($q !== '') {
        $like = '%' . $q . '%';
        if (ctype_digit($q)) {
            $sql .= 'WHERE p.id = ? OR p.tieude LIKE ? OR p.noidung LIKE ? OR p.username LIKE ? ';
            $params = [(int)$q, $like, $like, $like];
        } else {
            $sql .= 'WHERE p.tieude LIKE ? OR p.noidung LIKE ? OR p.username LIKE ? ';
            $params = [$like, $like, $like];
        }
    }
    $sql .= 'ORDER BY p.ghimbai DESC, p.id DESC LIMIT ' . $limit;
    $stmt = $pdo->prepare($sql);
    $stmt->execute($params);
    $rows = [];
    foreach ($stmt->fetchAll() as $r) {
        $rows[] = [
            'id' => (int)$r['id'],
            'tieude' => (string)$r['tieude'],
            'noidung' => (string)$r['noidung'],
            'username' => (string)$r['username'],
            'created_at' => (string)($r['created_at'] ?? ''),
            'theloai' => (int)$r['theloai'],
            'ghimbai' => (int)$r['ghimbai'],
            'image' => (string)($r['image'] ?? ''),
            'trangthai' => (int)$r['trangthai'],
            'tinhtrang' => (int)$r['tinhtrang'],
            'like' => (int)$r['like'],
            'comments_count' => (int)$r['comments_count'],
        ];
    }
    return $rows;
}

function admin_ops_ensure_login_notice_table(PDO $pdo): void
{
    $pdo->exec(
        'CREATE TABLE IF NOT EXISTS server_login_notice ('
        . 'id INT PRIMARY KEY DEFAULT 1, '
        . 'enabled TINYINT(1) NOT NULL DEFAULT 1, '
        . 'content TEXT NOT NULL, '
        . 'periodic_enabled TINYINT(1) NOT NULL DEFAULT 1, '
        . 'periodic_text VARCHAR(500) NOT NULL DEFAULT \'\', '
        . 'updated_by VARCHAR(64) NOT NULL DEFAULT \'\', '
        . 'updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP'
        . ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci'
    );
}

function admin_ops_read_login_notice(PDO $pdo): array
{
    $defaults = [
        'enabled' => true,
        'content' => "Chào mừng bạn đến với Trả Thù Tuổi Thơ!\nChúc các chiến binh cày cuốc vui vẻ và săn thật nhiều Boss!\nChi tiết sự kiện xem tại trang chủ trathutuoitho.online.",
        'periodic_enabled' => true,
        'periodic_text' => 'Chào mừng bạn đến với Trả Thù Tuổi Thơ!',
    ];
    try {
        admin_ops_ensure_login_notice_table($pdo);
        $row = $pdo->query('SELECT enabled, content, periodic_enabled, periodic_text, updated_by, updated_at FROM server_login_notice WHERE id = 1')->fetch();
        if ($row) {
            return [
                'enabled' => ((int)$row['enabled']) !== 0,
                'content' => (string)($row['content'] ?? ''),
                'periodic_enabled' => ((int)$row['periodic_enabled']) !== 0,
                'periodic_text' => (string)($row['periodic_text'] ?? ''),
                'updated_by' => (string)($row['updated_by'] ?? ''),
                'updated_at' => (string)($row['updated_at'] ?? ''),
            ];
        }
        $ins = $pdo->prepare(
            'INSERT IGNORE INTO server_login_notice (id, enabled, content, periodic_enabled, periodic_text, updated_by) '
            . 'VALUES (1, ?, ?, ?, ?, \'system\')'
        );
        $ins->execute([
            $defaults['enabled'] ? 1 : 0,
            $defaults['content'],
            $defaults['periodic_enabled'] ? 1 : 0,
            $defaults['periodic_text'],
        ]);
    } catch (Throwable $e) {
        // return defaults cleanly
    }
    return $defaults;
}

/**
 * Main Ops Action Router called from web/admin/api.php.
 * Returns true if action was handled (and sends JSON response), false otherwise.
 */
function admin_handle_ops_action(string $action, string $method, array $in, PDO $pdo, array $currentUser, string $actor): bool
{
    switch ($action) {
        // =====================================================================
        // 1. ENHANCED EVENTS & LOGS
        // =====================================================================
        case 'events_detail': {
            $health = admin_bridge_health();
            $bridgeOnline = !empty($health['online']);
            $bridgeEvents = null;
            $bridgeSynced = false;
            $bridgePath = null;
            if ($bridgeOnline) {
                $br = admin_bridge_call('events_get', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($br) && isset($br['data']['config']['events']) && is_array($br['data']['config']['events'])) {
                    $bridgeEvents = $br['data']['config']['events'];
                    $bridgeSynced = true;
                    if (!empty($br['data']['config']['path'])) {
                        $bridgePath = (string)$br['data']['config']['path'];
                    }
                }
            }

            $state = admin_read_events_state($bridgeEvents, $bridgeSynced, $bridgePath);
            $hints = admin_ops_event_boss_hints();
            $eventsMap = is_array($state['events'] ?? null) ? $state['events'] : [];
            $defs = is_array($state['definitions'] ?? null) ? $state['definitions'] : array_values(admin_event_definitions());

            $eventsList = [];
            foreach ($defs as $def) {
                $key = (string)$def['key'];
                $eventsList[] = [
                    'key' => $key,
                    'label' => (string)$def['label'],
                    'desc' => (string)$def['desc'],
                    'badge' => (string)$def['badge'],
                    'parallel' => !empty($def['parallel']),
                    'enabled' => !empty($eventsMap[$key]),
                    'boss_hint' => $hints[$key] ?? 'Sự kiện theo cấu hình server',
                    'config_path' => (string)($state['path'] ?? ''),
                    'updated_at' => $state['updated_at'] ?? null,
                    'bridge_online' => $bridgeOnline,
                ];
            }

            $allLogs = admin_read_audit_logs(100);
            $eventLogs = [];
            foreach ($allLogs as $log) {
                if (is_array($log) && strtolower((string)($log['module'] ?? '')) === 'events') {
                    $eventLogs[] = $log;
                }
            }

            $topEvents = admin_ops_fetch_top_events($pdo, 20);

            admin_json_response([
                'ok' => true,
                'bridge_online' => $bridgeOnline,
                'bridge_synced' => $bridgeSynced,
                'config_path' => (string)($state['path'] ?? ''),
                'updated_at' => $state['updated_at'] ?? null,
                'active_count' => (int)($state['active_count'] ?? 0),
                'total_count' => count($eventsList),
                'active_main_events' => $state['active_main_events'] ?? [],
                'has_conflict' => !empty($state['has_conflict']),
                'events' => $eventsMap,
                'events_list' => $eventsList,
                'logs' => $eventLogs,
                'top_events' => $topEvents,
            ]);
            return true;
        }

        // =====================================================================
        // 2. MODULE 05 — BOTS LIVE
        // =====================================================================
        case 'bots_list': {
            $q = trim((string)($in['q'] ?? ''));
            $type = trim((string)($in['type'] ?? ($in['bot_type'] ?? '')));

            $health = admin_bridge_health();
            if (empty($health['online'])) {
                admin_json_response([
                    'ok' => true,
                    'bridge_online' => false,
                    'stats' => [
                        'total' => 0,
                        'quai' => 0,
                        'train' => 0,
                        'npc' => 0,
                        'shop' => 0,
                        'boss' => 0,
                        'pk' => 0,
                    ],
                    'rows' => [],
                ]);
                return true;
            }

            $br = admin_bridge_call('bots_list', [
                'q' => $q,
                'bot_type' => $type,
            ], 'GET', $currentUser);
            if (!admin_bridge_is_ok($br)) {
                admin_json_response([
                    'ok' => true,
                    'bridge_online' => false,
                    'stats' => [
                        'total' => 0,
                        'quai' => 0,
                        'train' => 0,
                        'npc' => 0,
                        'shop' => 0,
                        'boss' => 0,
                        'pk' => 0,
                    ],
                    'rows' => [],
                    'message' => (string)($br['data']['message'] ?? 'Java Bridge không phản hồi danh sách Bot.'),
                ]);
                return true;
            }

            $rawStats = is_array($br['data']['stats'] ?? null) ? $br['data']['stats'] : [];
            $trainCnt = (int)($rawStats['train'] ?? ($rawStats['quai'] ?? 0));
            $shopCnt = (int)($rawStats['shop'] ?? ($rawStats['npc'] ?? 0));
            $bossCnt = (int)($rawStats['boss'] ?? 0);
            $pkCnt = (int)($rawStats['pk'] ?? 0);
            $totalCnt = (int)($rawStats['total'] ?? ($trainCnt + $shopCnt + $bossCnt + $pkCnt));

            $rows = is_array($br['data']['rows'] ?? null) ? $br['data']['rows'] : [];
            admin_json_response([
                'ok' => true,
                'bridge_online' => true,
                'stats' => [
                    'total' => $totalCnt,
                    'quai' => $trainCnt,
                    'train' => $trainCnt,
                    'npc' => $shopCnt,
                    'shop' => $shopCnt,
                    'boss' => $bossCnt,
                    'pk' => $pkCnt,
                ],
                'rows' => $rows,
            ]);
            return true;
        }

        case 'bot_action': {
            admin_ops_require_post($method);
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));
            $allowed = ['create', 'spawn', 'teleport', 'remove', 'clear_all'];
            if (!in_array($cmd, $allowed, true)) {
                admin_json_response(['ok' => false, 'message' => 'Lệnh Bot không hợp lệ: ' . $cmd], 422);
            }

            $javaCmd = ($cmd === 'create') ? 'spawn' : $cmd;
            $payload = ['cmd' => $javaCmd];
            $logDetail = $cmd;

            if ($javaCmd === 'spawn') {
                $botType = max(0, min(3, (int)($in['bot_type'] ?? ($in['type'] ?? 0))));
                $count = max(1, min(100, (int)($in['count'] ?? 5)));
                $namePrefix = trim((string)($in['name_prefix'] ?? ''));
                $minPow = max(1000, (int)($in['min_power'] ?? 5000000));
                $maxPow = max($minPow + 1000, (int)($in['max_power'] ?? 80000000));
                $mapId = (isset($in['map_id']) && $in['map_id'] !== '' && $in['map_id'] !== null) ? (int)$in['map_id'] : -1;

                $payload['bot_type'] = $botType;
                $payload['count'] = $count;
                $payload['name_prefix'] = $namePrefix;
                $payload['min_power'] = $minPow;
                $payload['max_power'] = $maxPow;
                $payload['map_id'] = $mapId;
                if ($botType === 1) {
                    $payload['sell_item_id'] = (int)($in['sell_item_id'] ?? 457);
                    $payload['buy_item_id'] = (int)($in['buy_item_id'] ?? 16);
                    $payload['trade_rate'] = max(1, (int)($in['trade_rate'] ?? 1));
                }
                $logDetail = "create type={$botType} count={$count}" . ($mapId >= 0 ? " map={$mapId}" : '');
            } elseif ($javaCmd === 'teleport') {
                $botId = (int)($in['id'] ?? -1);
                $mapId = (isset($in['map_id']) && $in['map_id'] !== '') ? (int)$in['map_id'] : -1;
                $zoneId = max(0, (int)($in['zone_id'] ?? 0));
                if ($botId < 0 || $mapId < 0) {
                    admin_json_response(['ok' => false, 'message' => 'Vui lòng cung cấp ID Bot và Map ID hợp lệ.'], 422);
                }
                $payload['id'] = $botId;
                $payload['map_id'] = $mapId;
                $payload['zone_id'] = $zoneId;
                $logDetail = "teleport id={$botId} map={$mapId} zone={$zoneId}";
            } elseif ($javaCmd === 'remove') {
                $botId = (int)($in['id'] ?? -1);
                if ($botId < 0) {
                    admin_json_response(['ok' => false, 'message' => 'ID Bot không hợp lệ.'], 422);
                }
                $payload['id'] = $botId;
                $logDetail = "remove id={$botId}";
            } elseif ($javaCmd === 'clear_all') {
                $filterType = trim((string)($in['bot_type'] ?? ($in['type'] ?? '')));
                if ($filterType !== '') {
                    $payload['bot_type'] = $filterType;
                }
                $logDetail = 'clear_all' . ($filterType !== '' ? " type={$filterType}" : '');
            }

            $br = admin_bridge_call('bot_action', $payload, 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response([
                    'ok' => false,
                    'bridge_online' => false,
                    'message' => 'Java Live Bridge hiện đang tắt — không thể thực thi lệnh Bot Live. Vui lòng khởi động Server Java.',
                ], 503);
            }

            $resData = is_array($br['data']) ? $br['data'] : ['message' => 'Java Bridge không phản hồi hợp lệ.'];
            $isOk = admin_bridge_is_ok($br);
            $resData['ok'] = $isOk;
            $resData['bridge_online'] = true;
            if ($isOk) {
                admin_audit_log($actor, 'bots', $logDetail . (!empty($resData['message']) ? (' | ' . (string)$resData['message']) : ''));
            }
            admin_json_response($resData, (int)($br['status'] ?: ($isOk ? 200 : 500)));
            return true;
        }

        // =====================================================================
        // 3. MODULE 06 — CLANS (`clan` + `player` + `flag_bag`)
        // =====================================================================
        case 'clans_list': {
            $q = trim((string)($in['q'] ?? ''));
            $flagsData = admin_ops_load_flags($pdo);
            $flagMap = $flagsData['map'];

            $playerCounts = [];
            foreach ($pdo->query('SELECT clan_id, COUNT(*) AS cnt FROM player WHERE clan_id >= 0 GROUP BY clan_id')->fetchAll() as $pc) {
                $playerCounts[(int)$pc['clan_id']] = (int)$pc['cnt'];
            }

            $sql = 'SELECT id, NAME, NAME_2, slogan, img_id, power_point, max_member, clan_point, LEVEL, members, create_time, thanhTichBDKB, thongTinLeader '
                . 'FROM clan ';
            $params = [];
            if ($q !== '') {
                $like = '%' . $q . '%';
                if (ctype_digit($q)) {
                    $sql .= 'WHERE id = ? OR NAME LIKE ? OR NAME_2 LIKE ? OR slogan LIKE ? ';
                    $params = [(int)$q, $like, $like, $like];
                } else {
                    $sql .= 'WHERE NAME LIKE ? OR NAME_2 LIKE ? OR slogan LIKE ? ';
                    $params = [$like, $like, $like];
                }
            }
            $sql .= 'ORDER BY LEVEL DESC, clan_point DESC, id ASC LIMIT 200';
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);

            $rows = [];
            foreach ($stmt->fetchAll() as $r) {
                $cid = (int)$r['id'];
                $imgId = (int)$r['img_id'];
                $members = admin_ops_parse_clan_members($r['members'] ?? '');
                $leaderName = 'Chưa rõ';
                $leaderHead = 0;
                $sumPower = 0;
                foreach ($members as $m) {
                    $sumPower += (int)$m['power'];
                    if ((int)$m['role'] === 0) {
                        $leaderName = (string)$m['name'];
                        $leaderHead = (int)$m['head'];
                    }
                }
                if ($leaderName === 'Chưa rõ' && !empty($r['thongTinLeader'])) {
                    $rawLeader = trim((string)$r['thongTinLeader'], "[] \t\n\r");
                    $parts = explode(',', $rawLeader);
                    if (isset($parts[1]) && trim($parts[1]) !== '' && trim($parts[1]) !== '0') {
                        $leaderName = trim($parts[1], "\"' ");
                        $leaderHead = isset($parts[2]) ? (int)$parts[2] : 0;
                    }
                }
                $dbPower = (int)$r['power_point'];
                $fl = $flagMap[$imgId] ?? null;
                $jsonCount = count($members);
                $dbCount = $playerCounts[$cid] ?? 0;
                $memberCount = $jsonCount > 0 ? $jsonCount : $dbCount;
                $clanPoint = (int)$r['clan_point'];
                $level = (int)$r['LEVEL'];

                $rows[] = [
                    'id' => $cid,
                    'NAME' => (string)$r['NAME'],
                    'NAME_2' => (string)($r['NAME_2'] ?? ''),
                    'slogan' => (string)($r['slogan'] ?? ''),
                    'img_id' => $imgId,
                    'flag_icon_id' => $fl ? (int)$fl['icon_id'] : -1,
                    'flag_name' => $fl ? (string)$fl['name'] : ('Cờ #' . $imgId),
                    'power_point' => $dbPower > 0 ? $dbPower : $sumPower,
                    'max_member' => (int)$r['max_member'],
                    'member_count' => $memberCount,
                    'player_db_count' => $dbCount,
                    'clan_point' => $clanPoint,
                    'capsule_clan' => $clanPoint,
                    'LEVEL' => $level,
                    'level' => $level,
                    'leader_name' => $leaderName,
                    'leader_head' => $leaderHead,
                    'thanhTichBDKB' => (string)($r['thanhTichBDKB'] ?? '[0,0]'),
                    'create_time' => (string)($r['create_time'] ?? ''),
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'flags' => $flagsData['list'],
                'total' => count($rows),
            ]);
            return true;
        }

        case 'clan_detail': {
            if (!isset($in['id']) || $in['id'] === '' || (int)$in['id'] < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Bang hội không hợp lệ.'], 422);
            }
            $id = (int)$in['id'];
            $stmt = $pdo->prepare('SELECT * FROM clan WHERE id = ? LIMIT 1');
            $stmt->execute([$id]);
            $row = $stmt->fetch();
            if (!$row) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Bang hội #{$id}."], 404);
            }

            $jsonMembers = admin_ops_parse_clan_members($row['members'] ?? '');
            $jsonById = [];
            foreach ($jsonMembers as $jm) {
                $jsonById[(int)$jm['id']] = $jm;
            }

            $pStmt = $pdo->prepare('SELECT id, name, head, gender, data_point FROM player WHERE clan_id = ? ORDER BY id ASC');
            $pStmt->execute([$id]);
            $dbPlayers = $pStmt->fetchAll();

            $merged = [];
            $seen = [];
            foreach ($jsonMembers as $jm) {
                $pid = (int)$jm['id'];
                $seen[$pid] = true;
                $merged[$pid] = $jm;
                $merged[$pid]['gender'] = 0;
            }
            foreach ($dbPlayers as $dp) {
                $pid = (int)$dp['id'];
                $pts = json_decode((string)($dp['data_point'] ?? '[]'), true);
                $power = (is_array($pts) && isset($pts[1])) ? (int)$pts[1] : 0;
                if (isset($merged[$pid])) {
                    $merged[$pid]['name'] = (string)$dp['name'];
                    $merged[$pid]['head'] = (int)$dp['head'];
                    $merged[$pid]['gender'] = (int)$dp['gender'];
                    if ($power > 0) {
                        $merged[$pid]['power'] = $power;
                    }
                } else {
                    $seen[$pid] = true;
                    $merged[$pid] = [
                        'id' => $pid,
                        'name' => (string)$dp['name'],
                        'head' => (int)$dp['head'],
                        'body' => 0,
                        'leg' => 0,
                        'gender' => (int)$dp['gender'],
                        'role' => 2,
                        'role_label' => admin_ops_clan_role_label(2),
                        'power' => $power,
                        'donate' => 0,
                        'receive_donate' => 0,
                        'member_point' => 0,
                        'clan_point' => 0,
                        'join_time' => 0,
                        'ask_pea_time' => 0,
                    ];
                }
            }

            $membersList = array_values($merged);
            usort($membersList, static function (array $a, array $b): int {
                if ((int)$a['role'] !== (int)$b['role']) {
                    return (int)$a['role'] <=> (int)$b['role'];
                }
                return (int)$b['power'] <=> (int)$a['power'];
            });

            $flagsData = admin_ops_load_flags($pdo);
            $imgId = (int)$row['img_id'];
            $fl = $flagsData['map'][$imgId] ?? null;
            $clanPoint = (int)$row['clan_point'];
            $level = (int)$row['LEVEL'];

            $clanObj = [
                'id' => (int)$row['id'],
                'NAME' => (string)$row['NAME'],
                'NAME_2' => (string)($row['NAME_2'] ?? ''),
                'slogan' => (string)($row['slogan'] ?? ''),
                'img_id' => $imgId,
                'flag_icon_id' => $fl ? (int)$fl['icon_id'] : -1,
                'flag_name' => $fl ? (string)$fl['name'] : ('Cờ #' . $imgId),
                'power_point' => (int)$row['power_point'],
                'max_member' => (int)$row['max_member'],
                'clan_point' => $clanPoint,
                'capsule_clan' => $clanPoint,
                'LEVEL' => $level,
                'level' => $level,
                'thanhTichBDKB' => (string)($row['thanhTichBDKB'] ?? '[0,0]'),
                'create_time' => (string)($row['create_time'] ?? ''),
                'members' => $membersList,
            ];

            admin_json_response([
                'ok' => true,
                'clan' => $clanObj,
                'members' => $membersList,
                'flags' => $flagsData['list'],
            ]);
            return true;
        }

        case 'clan_save': {
            admin_ops_require_post($method);
            if (!isset($in['id']) || $in['id'] === '' || (int)$in['id'] < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Bang hội không hợp lệ.'], 422);
            }
            $id = (int)$in['id'];
            $name = trim((string)($in['NAME'] ?? ($in['name'] ?? '')));
            $name2 = trim((string)($in['NAME_2'] ?? ($in['name_2'] ?? '')));
            $slogan = trim((string)($in['slogan'] ?? ''));
            $imgId = (int)($in['img_id'] ?? 0);
            $level = max(1, min(30, (int)($in['LEVEL'] ?? ($in['level'] ?? 1))));
            $maxMember = max(10, min(50, (int)($in['max_member'] ?? 10)));
            $clanPoint = max(0, (int)($in['clan_point'] ?? ($in['capsule_clan'] ?? 0)));
            $powerPoint = max(0, (int)($in['power_point'] ?? 0));

            if ($name === '' || admin_ops_strlen($name) > 255) {
                admin_json_response(['ok' => false, 'message' => 'Tên Bang hội phải từ 1–255 ký tự.'], 422);
            }
            if (admin_ops_strlen($name2) > 4) {
                $name2 = admin_ops_substr($name2, 0, 4);
            }
            if (admin_ops_strlen($slogan) > 255) {
                $slogan = admin_ops_substr($slogan, 0, 255);
            }

            $chk = $pdo->prepare('SELECT id FROM clan WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            if ($chk->fetchColumn() === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Bang hội #{$id}."], 404);
            }

            $up = $pdo->prepare(
                'UPDATE clan SET NAME = ?, NAME_2 = ?, slogan = ?, img_id = ?, LEVEL = ?, max_member = ?, clan_point = ?, power_point = ? '
                . 'WHERE id = ? LIMIT 1'
            );
            $up->execute([$name, $name2, $slogan, $imgId, $level, $maxMember, $clanPoint, $powerPoint, $id]);

            $bridgeSynced = false;
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('clan_save', [
                    'id' => $id,
                    'NAME' => $name,
                    'NAME_2' => $name2,
                    'slogan' => $slogan,
                    'img_id' => $imgId,
                    'LEVEL' => $level,
                    'max_member' => $maxMember,
                    'clan_point' => $clanPoint,
                    'power_point' => $powerPoint,
                ], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $bridgeSynced = true;
                }
            }

            admin_audit_log($actor, 'clans', "Cập nhật Bang hội #{$id} ({$name}, Lv.{$level}, Capsule={$clanPoint})" . ($bridgeSynced ? ' [LIVE]' : ' [DB]'));
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_synced' => $bridgeSynced,
                'message' => $bridgeSynced
                    ? "Đã lưu thông tin Bang hội '{$name}' & đồng bộ bộ nhớ Server."
                    : "Đã lưu thông tin Bang hội '{$name}' vào Database.",
            ]);
            return true;
        }

        case 'clan_member_action': {
            admin_ops_require_post($method);
            $clanId = isset($in['clan_id']) && $in['clan_id'] !== '' ? (int)$in['clan_id'] : -1;
            $memberId = (int)($in['member_id'] ?? ($in['player_id'] ?? 0));
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));

            if ($clanId < 0 || $memberId <= 0) {
                admin_json_response(['ok' => false, 'message' => 'Thông tin Bang hội hoặc Thành viên không hợp lệ.'], 422);
            }
            if (!in_array($cmd, ['kick', 'kick_member', 'set_role'], true)) {
                admin_json_response(['ok' => false, 'message' => 'Thao tác thành viên Bang không hợp lệ: ' . $cmd], 422);
            }

            $isKick = ($cmd === 'kick' || $cmd === 'kick_member');
            $newRole = max(0, min(2, (int)($in['role'] ?? 2)));

            // Try Java Bridge first when online so RAM + DB stay synchronized cleanly
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $brPayload = [
                    'clan_id' => $clanId,
                    'member_id' => $memberId,
                    'cmd' => $isKick ? 'kick_member' : 'set_role',
                ];
                if (!$isKick) {
                    $brPayload['role'] = $newRole;
                }
                $br = admin_bridge_call('clan_member_action', $brPayload, 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $msg = (string)($br['data']['message'] ?? ($isKick
                        ? "Đã đuổi thành viên #{$memberId} khỏi Bang #{$clanId}."
                        : "Đã đổi chức vụ thành viên #{$memberId}."));
                    admin_audit_log($actor, 'clans', '[LIVE] ' . $msg);
                    admin_json_response([
                        'ok' => true,
                        'bridge_synced' => true,
                        'message' => $msg,
                    ]);
                    return true;
                }
                $brStatus = (int)($br['status'] ?? 502);
                if ($brStatus < 400 || $brStatus > 599) {
                    $brStatus = 502;
                }
                $brMsg = (string)($br['data']['message'] ?? 'Live Bridge từ chối thao tác thành viên Bang (đã hủy ghi trực tiếp DB để tránh lệch RAM/DB).');
                admin_json_response([
                    'ok' => false,
                    'bridge_synced' => false,
                    'message' => $brMsg,
                ], $brStatus);
            }

            $pdo->beginTransaction();
            try {
                $stmt = $pdo->prepare('SELECT members FROM clan WHERE id = ? LIMIT 1 FOR UPDATE');
                $stmt->execute([$clanId]);
                $clanRow = $stmt->fetch();
                if (!$clanRow) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy Bang hội #{$clanId}."], 404);
                }

                $members = admin_ops_parse_clan_members($clanRow['members'] ?? '');
                if ($isKick) {
                    $kept = [];
                    $wasLeader = false;
                    $foundMember = false;
                    foreach ($members as $m) {
                        if ((int)$m['id'] === $memberId) {
                            $foundMember = true;
                            if ((int)$m['role'] === 0) {
                                $wasLeader = true;
                            }
                            continue;
                        }
                        $kept[] = $m;
                    }
                    if (!$foundMember) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy thành viên #{$memberId} trong Bang #{$clanId}."], 404);
                    }
                    $leaderObj = null;
                    if ($wasLeader && !empty($kept)) {
                        $kept[0]['role'] = 0;
                    }
                    foreach ($kept as $km) {
                        if ((int)$km['role'] === 0) {
                            $leaderObj = $km;
                            break;
                        }
                    }

                    $upClan = $pdo->prepare('UPDATE clan SET members = ?, thongTinLeader = ? WHERE id = ? LIMIT 1');
                    $upClan->execute([admin_ops_encode_clan_members($kept), admin_ops_format_leader_str($leaderObj), $clanId]);

                    $upPl = $pdo->prepare('UPDATE player SET clan_id = -1 WHERE id = ? AND clan_id = ?');
                    $upPl->execute([$memberId, $clanId]);

                    $pdo->commit();
                    $msg = "Đã đuổi thành viên #{$memberId} khỏi Bang #{$clanId}.";
                    admin_audit_log($actor, 'clans', '[DB] ' . $msg);
                    admin_json_response(['ok' => true, 'bridge_synced' => false, 'message' => $msg]);
                    return true;
                }

                // set_role
                $found = false;
                $leaderObj = null;
                foreach ($members as &$m) {
                    $pid = (int)$m['id'];
                    if ($newRole === 0 && (int)$m['role'] === 0 && $pid !== $memberId) {
                        $m['role'] = 1;
                    }
                    if ($pid === $memberId) {
                        $m['role'] = $newRole;
                        $found = true;
                    }
                }
                unset($m);

                if (!$found) {
                    $pStmt = $pdo->prepare('SELECT id, name, head, data_point FROM player WHERE id = ? AND clan_id = ? LIMIT 1');
                    $pStmt->execute([$memberId, $clanId]);
                    $pl = $pStmt->fetch();
                    if (!$pl) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy thành viên #{$memberId} trong Bang #{$clanId}."], 404);
                    }
                    $pts = json_decode((string)($pl['data_point'] ?? '[]'), true);
                    $members[] = [
                        'id' => (int)$pl['id'],
                        'name' => (string)$pl['name'],
                        'head' => (int)$pl['head'],
                        'body' => 0,
                        'leg' => 0,
                        'role' => $newRole,
                        'donate' => 0,
                        'receive_donate' => 0,
                        'member_point' => 0,
                        'clan_point' => 0,
                        'join_time' => time(),
                        'ask_pea_time' => 0,
                        'power' => (is_array($pts) && isset($pts[1])) ? (int)$pts[1] : 0,
                    ];
                }

                foreach ($members as $m) {
                    if ((int)$m['role'] === 0) {
                        $leaderObj = $m;
                        break;
                    }
                }

                $upClan = $pdo->prepare('UPDATE clan SET members = ?, thongTinLeader = ? WHERE id = ? LIMIT 1');
                $upClan->execute([admin_ops_encode_clan_members($members), admin_ops_format_leader_str($leaderObj), $clanId]);
                $pdo->commit();

                $roleLabel = admin_ops_clan_role_label($newRole);
                $msg = "Đã đổi chức vụ thành viên #{$memberId} trong Bang #{$clanId} thành {$roleLabel}.";
                admin_audit_log($actor, 'clans', '[DB] ' . $msg);
                admin_json_response(['ok' => true, 'bridge_synced' => false, 'message' => $msg]);
                return true;
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }
        }

        case 'clan_delete': {
            admin_ops_require_post($method);
            if (!isset($in['id']) || $in['id'] === '' || (int)$in['id'] < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Bang hội không hợp lệ.'], 422);
            }
            $id = (int)$in['id'];
            $chk = $pdo->prepare('SELECT NAME FROM clan WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $clanName = $chk->fetchColumn();
            if ($clanName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Bang hội #{$id}."], 404);
            }

            $bridgeSynced = false;
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('clan_delete', ['id' => $id], 'POST', $currentUser);
                if (!admin_bridge_is_ok($br)) {
                    $brStatus = (int)($br['status'] ?? 502);
                    if ($brStatus < 400 || $brStatus > 599) {
                        $brStatus = 502;
                    }
                    $brMsg = (string)($br['data']['message'] ?? 'Live Bridge từ chối giải tán Bang hội (đã hủy xóa trực tiếp DB để tránh lệch RAM/DB).');
                    admin_json_response([
                        'ok' => false,
                        'bridge_synced' => false,
                        'message' => $brMsg,
                    ], $brStatus);
                }
                $bridgeSynced = true;
            }

            $pdo->beginTransaction();
            try {
                $p1 = $pdo->prepare('UPDATE player SET clan_id = -1 WHERE clan_id = ?');
                $p1->execute([$id]);
                $p2 = $pdo->prepare('DELETE FROM clan WHERE id = ?');
                $p2->execute([$id]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            $msg = "Đã giải tán Bang hội '{$clanName}' (#{$id}).";
            admin_audit_log($actor, 'clans', ($bridgeSynced ? '[LIVE] ' : '[DB] ') . $msg);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_synced' => $bridgeSynced,
                'message' => $msg,
            ]);
            return true;
        }

        // =====================================================================
        // 4. MODULE 07 — MARKET (`shop_ky_gui` + `history_transaction`)
        // =====================================================================
        case 'consign_list': {
            $q = trim((string)($in['q'] ?? ''));
            $tabRaw = trim((string)($in['tab'] ?? ''));
            $status = strtolower(trim((string)($in['status'] ?? ($in['state'] ?? 'all'))));

            $statsRow = $pdo->query(
                'SELECT COUNT(*) AS total, '
                . 'COALESCE(SUM(CASE WHEN isBuy = 0 THEN 1 ELSE 0 END), 0) AS selling, '
                . 'COALESCE(SUM(CASE WHEN isBuy = 1 THEN 1 ELSE 0 END), 0) AS sold, '
                . 'COALESCE(SUM(CASE WHEN gold > 0 THEN 1 ELSE 0 END), 0) AS gold_items, '
                . 'COALESCE(SUM(CASE WHEN gem > 0 THEN 1 ELSE 0 END), 0) AS gem_items '
                . 'FROM shop_ky_gui'
            )->fetch();

            $where = [];
            $params = [];
            if ($tabRaw !== '' && ctype_digit($tabRaw)) {
                $where[] = 's.tab = ?';
                $params[] = (int)$tabRaw;
            }
            if ($status === 'selling' || $status === '0') {
                $where[] = 's.isBuy = 0';
            } elseif ($status === 'sold' || $status === '1') {
                $where[] = 's.isBuy = 1';
            }
            if ($q !== '') {
                $like = '%' . $q . '%';
                if (ctype_digit($q)) {
                    $num = (int)$q;
                    $where[] = '(s.id = ? OR s.item_id = ? OR s.player_id = ? OR it.NAME LIKE ? OR p.name LIKE ?)';
                    $params[] = $num;
                    $params[] = $num;
                    $params[] = $num;
                    $params[] = $like;
                    $params[] = $like;
                } else {
                    $where[] = '(it.NAME LIKE ? OR p.name LIKE ?)';
                    $params[] = $like;
                    $params[] = $like;
                }
            }

            $sql = 'SELECT s.id, s.player_id, s.tab, s.item_id, s.gold, s.gem, s.quantity, s.itemOption, s.isUpTop, s.isBuy, '
                . 'it.NAME AS item_name, it.icon_id, p.name AS seller_name, p.head AS seller_head '
                . 'FROM shop_ky_gui s '
                . 'LEFT JOIN item_template it ON it.id = s.item_id '
                . 'LEFT JOIN player p ON p.id = s.player_id '
                . (!empty($where) ? ('WHERE ' . implode(' AND ', $where) . ' ') : '')
                . 'ORDER BY s.id DESC LIMIT 300';
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rawRows = $stmt->fetchAll();

            $optIds = [];
            $decodedOpts = [];
            foreach ($rawRows as $idx => $r) {
                $arr = json_decode((string)($r['itemOption'] ?? '[]'), true);
                if (!is_array($arr)) {
                    $arr = [];
                }
                $decodedOpts[$idx] = $arr;
                foreach ($arr as $o) {
                    if (!is_array($o)) {
                        continue;
                    }
                    $oid = isset($o['id']) ? (int)$o['id'] : (isset($o['option_id']) ? (int)$o['option_id'] : -1);
                    if ($oid >= 0) {
                        $optIds[$oid] = true;
                    }
                }
            }

            $optMeta = [];
            if (!empty($optIds)) {
                $inOids = implode(',', array_map('intval', array_keys($optIds)));
                foreach ($pdo->query("SELECT id, NAME FROM item_option_template WHERE id IN ({$inOids})")->fetchAll() as $or) {
                    $optMeta[(int)$or['id']] = (string)$or['NAME'];
                }
            }

            $tabLabels = ['Áo Quần', 'Găng Tay', 'Phụ Kiện', 'Linh Tinh', 'Khác'];
            $rows = [];
            foreach ($rawRows as $idx => $r) {
                $opts = [];
                foreach ($decodedOpts[$idx] as $o) {
                    if (!is_array($o)) {
                        continue;
                    }
                    $oid = isset($o['id']) ? (int)$o['id'] : (isset($o['option_id']) ? (int)$o['option_id'] : -1);
                    if ($oid < 0) {
                        continue;
                    }
                    $param = (int)($o['param'] ?? 0);
                    $tpl = $optMeta[$oid] ?? ('Option #' . $oid);
                    $opts[] = [
                        'id' => $oid,
                        'param' => $param,
                        'label' => admin_ops_format_option_label($tpl, $param),
                    ];
                }
                $tabIdx = max(0, min(count($tabLabels) - 1, (int)$r['tab']));
                $iid = (int)$r['item_id'];
                $pid = (int)$r['player_id'];
                $isBuy = (int)$r['isBuy'];
                $rows[] = [
                    'id' => (int)$r['id'],
                    'player_id' => $pid,
                    'seller_name' => $r['seller_name'] !== null ? (string)$r['seller_name'] : ('Player #' . $pid),
                    'seller_head' => (int)($r['seller_head'] ?? 0),
                    'tab' => (int)$r['tab'],
                    'tab_label' => $tabLabels[$tabIdx],
                    'item_id' => $iid,
                    'item_name' => $r['item_name'] !== null ? (string)$r['item_name'] : ('Item #' . $iid),
                    'icon_id' => $r['icon_id'] !== null ? (int)$r['icon_id'] : -1,
                    'gold' => (int)$r['gold'],
                    'gem' => (int)$r['gem'],
                    'quantity' => (int)$r['quantity'],
                    'is_up_top' => (int)$r['isUpTop'],
                    'is_buy' => $isBuy,
                    'status_label' => $isBuy === 1 ? 'Đã bán' : 'Đang bán',
                    'options' => $opts,
                ];
            }

            admin_json_response([
                'ok' => true,
                'stats' => [
                    'total' => (int)($statsRow['total'] ?? 0),
                    'selling' => (int)($statsRow['selling'] ?? 0),
                    'sold' => (int)($statsRow['sold'] ?? 0),
                    'gold_items' => (int)($statsRow['gold_items'] ?? 0),
                    'gem_items' => (int)($statsRow['gem_items'] ?? 0),
                ],
                'rows' => $rows,
                'total' => count($rows),
            ]);
            return true;
        }

        case 'consign_action': {
            admin_ops_require_post($method);
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));
            if (!in_array($cmd, ['delete', 'delete_item', 'cleanup_sold', 'clear_sold'], true)) {
                admin_json_response(['ok' => false, 'message' => 'Lệnh Chợ Ký Gửi không hợp lệ: ' . $cmd], 422);
            }

            $isSingleDelete = ($cmd === 'delete' || $cmd === 'delete_item');
            $health = admin_bridge_health();
            $bridgeSynced = false;

            if ($isSingleDelete) {
                $id = (int)($in['id'] ?? -1);
                if ($id < 0) {
                    admin_json_response(['ok' => false, 'message' => 'ID vật phẩm ký gửi không hợp lệ.'], 422);
                }
                $brDeleted = null;
                $brMsg = '';
                if (!empty($health['online'])) {
                    $br = admin_bridge_call('consign_action', ['cmd' => 'delete_item', 'id' => $id], 'POST', $currentUser);
                    if (!admin_bridge_is_ok($br)) {
                        $brStatus = (int)($br['status'] ?? 502);
                        if ($brStatus < 400 || $brStatus > 599) {
                            $brStatus = 502;
                        }
                        $brMsg = (string)($br['data']['message'] ?? 'Live Bridge từ chối gỡ vật phẩm ký gửi (đã hủy xóa trực tiếp DB để tránh lệch RAM/DB).');
                        admin_json_response([
                            'ok' => false,
                            'bridge_synced' => false,
                            'message' => $brMsg,
                        ], $brStatus);
                    }
                    $bridgeSynced = true;
                    $brMsg = trim((string)($br['data']['message'] ?? ''));
                    if (isset($br['data']['deleted'])) {
                        $brDeleted = (int)$br['data']['deleted'];
                    } elseif (isset($br['data']['removed'])) {
                        $brDeleted = (int)$br['data']['removed'];
                    }
                }
                if ($bridgeSynced) {
                    $deleted = $brDeleted;
                    $msg = $brMsg !== '' ? $brMsg : "Đã gỡ vật phẩm ký gửi #{$id} (đồng bộ RAM & DB).";
                } else {
                    $del = $pdo->prepare('DELETE FROM shop_ky_gui WHERE id = ?');
                    $del->execute([$id]);
                    $deleted = $del->rowCount();
                    $msg = "Đã gỡ vật phẩm ký gửi #{$id} khỏi Database.";
                }
                admin_audit_log($actor, 'market', ($bridgeSynced ? '[LIVE] ' : '[DB] ') . $msg);
                admin_json_response([
                    'ok' => true,
                    'deleted' => $deleted,
                    'bridge_synced' => $bridgeSynced,
                    'message' => $msg,
                ]);
                return true;
            }

            // cleanup_sold / clear_sold
            $brDeleted = null;
            $brMsg = '';
            if (!empty($health['online'])) {
                $br = admin_bridge_call('consign_action', ['cmd' => 'clear_sold'], 'POST', $currentUser);
                if (!admin_bridge_is_ok($br)) {
                    $brStatus = (int)($br['status'] ?? 502);
                    if ($brStatus < 400 || $brStatus > 599) {
                        $brStatus = 502;
                    }
                    $brMsg = (string)($br['data']['message'] ?? 'Live Bridge từ chối dọn đơn ký gửi đã bán (đã hủy xóa trực tiếp DB để tránh lệch RAM/DB).');
                    admin_json_response([
                        'ok' => false,
                        'bridge_synced' => false,
                        'message' => $brMsg,
                    ], $brStatus);
                }
                $bridgeSynced = true;
                $brMsg = trim((string)($br['data']['message'] ?? ''));
                if (isset($br['data']['deleted'])) {
                    $brDeleted = (int)$br['data']['deleted'];
                } elseif (isset($br['data']['removed'])) {
                    $brDeleted = (int)$br['data']['removed'];
                } elseif ($brMsg !== '' && preg_match('/\b(\d+)\b/u', $brMsg, $m)) {
                    $brDeleted = (int)$m[1];
                }
            }
            if ($bridgeSynced) {
                $deleted = $brDeleted;
                if ($deleted !== null) {
                    $msg = "Đã dọn dẹp {$deleted} đơn ký gửi đã bán (đồng bộ RAM & DB).";
                } elseif ($brMsg !== '') {
                    $msg = $brMsg;
                } else {
                    $msg = 'Đã dọn dẹp các đơn ký gửi đã bán (đồng bộ RAM & DB).';
                }
            } else {
                $del = $pdo->prepare('DELETE FROM shop_ky_gui WHERE isBuy = 1');
                $del->execute();
                $deleted = $del->rowCount();
                $msg = "Đã dọn dẹp {$deleted} đơn ký gửi đã bán khỏi Database.";
            }
            admin_audit_log($actor, 'market', ($bridgeSynced ? '[LIVE] ' : '[DB] ') . $msg);
            admin_json_response([
                'ok' => true,
                'deleted' => $deleted,
                'bridge_synced' => $bridgeSynced,
                'message' => $msg,
            ]);
            return true;
        }

        case 'trade_logs_list': {
            $q = trim((string)($in['q'] ?? ''));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(100, (int)($in['per_page'] ?? 40)));
            $offset = ($page - 1) * $perPage;

            $where = '';
            $params = [];
            if ($q !== '') {
                $like = '%' . $q . '%';
                if (ctype_digit($q)) {
                    $where = 'WHERE id = ? OR player_1 LIKE ? OR player_2 LIKE ? OR item_player_1 LIKE ? OR item_player_2 LIKE ? ';
                    $params = [(int)$q, $like, $like, $like, $like];
                } else {
                    $where = 'WHERE player_1 LIKE ? OR player_2 LIKE ? OR item_player_1 LIKE ? OR item_player_2 LIKE ? ';
                    $params = [$like, $like, $like, $like];
                }
            }

            $cStmt = $pdo->prepare('SELECT COUNT(*) FROM history_transaction ' . $where);
            $cStmt->execute($params);
            $total = (int)$cStmt->fetchColumn();

            $sql = 'SELECT id, player_1, player_2, item_player_1, item_player_2, '
                . 'bag_1_before_tran, bag_2_before_tran, bag_1_after_tran, bag_2_after_tran, time_tran '
                . 'FROM history_transaction ' . $where
                . 'ORDER BY id DESC LIMIT ' . $perPage . ' OFFSET ' . $offset;
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll() as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'player_1' => (string)$r['player_1'],
                    'player_2' => (string)$r['player_2'],
                    'item_player_1' => (string)$r['item_player_1'],
                    'item_player_2' => (string)$r['item_player_2'],
                    'bag_1_before_tran' => (string)$r['bag_1_before_tran'],
                    'bag_2_before_tran' => (string)$r['bag_2_before_tran'],
                    'bag_1_after_tran' => (string)$r['bag_1_after_tran'],
                    'bag_2_after_tran' => (string)$r['bag_2_after_tran'],
                    'time_tran' => (string)($r['time_tran'] ?? ''),
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
                'total_pages' => max(1, (int)ceil($total / $perPage)),
            ]);
            return true;
        }

        case 'trade_logs_cleanup': {
            admin_ops_require_post($method);
            $days = max(1, min(3650, (int)($in['days'] ?? 30)));
            $del = $pdo->prepare('DELETE FROM history_transaction WHERE time_tran < DATE_SUB(NOW(), INTERVAL ? DAY)');
            $del->execute([$days]);
            $deleted = $del->rowCount();
            $msg = "Đã dọn dẹp {$deleted} bản ghi lịch sử giao dịch cũ hơn {$days} ngày.";
            admin_audit_log($actor, 'market', $msg);
            admin_json_response([
                'ok' => true,
                'deleted' => $deleted,
                'days' => $days,
                'message' => $msg,
            ]);
            return true;
        }

        case 'combine_logs_list': {
            try {
                $pdo->exec(
                    'CREATE TABLE IF NOT EXISTS history_combine ('
                    . 'id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,'
                    . 'player_id BIGINT NOT NULL,'
                    . 'player_name VARCHAR(64) NOT NULL,'
                    . 'account_id INT NOT NULL DEFAULT 0,'
                    . 'combine_type INT NOT NULL,'
                    . 'combine_name VARCHAR(100) NOT NULL,'
                    . 'status VARCHAR(16) NOT NULL,'
                    . 'attempts INT NOT NULL DEFAULT 1,'
                    . 'item_id INT NOT NULL DEFAULT -1,'
                    . 'item_name VARCHAR(120) NOT NULL DEFAULT \'\','
                    . 'before_summary TEXT,'
                    . 'after_summary TEXT,'
                    . 'gold_spent BIGINT NOT NULL DEFAULT 0,'
                    . 'gem_spent INT NOT NULL DEFAULT 0,'
                    . 'ruby_spent INT NOT NULL DEFAULT 0,'
                    . 'ratio FLOAT NOT NULL DEFAULT 0,'
                    . 'created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,'
                    . 'KEY idx_hc_player_time (player_id, created_at),'
                    . 'KEY idx_hc_name_time (player_name, created_at),'
                    . 'KEY idx_hc_type_status_time (combine_type, status, created_at),'
                    . 'KEY idx_hc_created (created_at)'
                    . ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci'
                );
            } catch (Throwable $e) {
                // ignore if table already exists or lacking CREATE privilege
            }

            $q = trim((string)($in['q'] ?? ''));
            $playerId = (int)($in['player_id'] ?? 0);
            $combineTypeRaw = trim((string)($in['combine_type'] ?? ''));
            $status = strtoupper(trim((string)($in['status'] ?? 'all')));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(100, (int)($in['per_page'] ?? 40)));
            $offset = ($page - 1) * $perPage;

            $clauses = [];
            $params = [];
            if ($playerId > 0) {
                $clauses[] = 'player_id = ?';
                $params[] = $playerId;
            }
            if ($combineTypeRaw !== '' && is_numeric($combineTypeRaw)) {
                $clauses[] = 'combine_type = ?';
                $params[] = (int)$combineTypeRaw;
            }
            if ($status === 'SUCCESS' || $status === 'FAIL') {
                $clauses[] = 'status = ?';
                $params[] = $status;
            }
            if ($q !== '') {
                $like = '%' . $q . '%';
                if (ctype_digit($q)) {
                    $clauses[] = '(player_id = ? OR item_id = ? OR player_name LIKE ? OR item_name LIKE ? OR combine_name LIKE ?)';
                    $params[] = (int)$q;
                    $params[] = (int)$q;
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                } else {
                    $clauses[] = '(player_name LIKE ? OR item_name LIKE ? OR combine_name LIKE ? OR before_summary LIKE ? OR after_summary LIKE ?)';
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                }
            }
            $where = $clauses ? ('WHERE ' . implode(' AND ', $clauses) . ' ') : '';

            $sumStmt = $pdo->prepare(
                'SELECT COUNT(*) AS total, '
                . 'SUM(CASE WHEN status = \'SUCCESS\' THEN 1 ELSE 0 END) AS success_count, '
                . 'SUM(CASE WHEN status = \'FAIL\' THEN 1 ELSE 0 END) AS fail_count, '
                . 'COALESCE(SUM(gold_spent), 0) AS total_gold_spent, '
                . 'COALESCE(SUM(gem_spent), 0) AS total_gem_spent, '
                . 'COALESCE(SUM(ruby_spent), 0) AS total_ruby_spent '
                . 'FROM history_combine ' . $where
            );
            $sumStmt->execute($params);
            $sumRow = $sumStmt->fetch() ?: [];
            $total = (int)($sumRow['total'] ?? 0);

            $sql = 'SELECT id, player_id, player_name, account_id, combine_type, combine_name, '
                . 'status, attempts, item_id, item_name, before_summary, after_summary, '
                . 'gold_spent, gem_spent, ruby_spent, ratio, created_at '
                . 'FROM history_combine ' . $where
                . 'ORDER BY id DESC LIMIT ' . $perPage . ' OFFSET ' . $offset;
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll() as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'player_id' => (int)$r['player_id'],
                    'player_name' => (string)$r['player_name'],
                    'account_id' => (int)$r['account_id'],
                    'combine_type' => (int)$r['combine_type'],
                    'combine_name' => (string)$r['combine_name'],
                    'status' => (string)$r['status'],
                    'attempts' => (int)$r['attempts'],
                    'item_id' => (int)$r['item_id'],
                    'item_name' => (string)$r['item_name'],
                    'before_summary' => (string)($r['before_summary'] ?? ''),
                    'after_summary' => (string)($r['after_summary'] ?? ''),
                    'gold_spent' => (int)$r['gold_spent'],
                    'gem_spent' => (int)$r['gem_spent'],
                    'ruby_spent' => (int)$r['ruby_spent'],
                    'ratio' => (float)$r['ratio'],
                    'created_at' => (string)($r['created_at'] ?? ''),
                ];
            }

            $combineTypes = [];
            try {
                $tStmt = $pdo->query('SELECT DISTINCT combine_type, combine_name FROM history_combine ORDER BY combine_name ASC');
                foreach ($tStmt->fetchAll() as $tr) {
                    $combineTypes[] = [
                        'type' => (int)$tr['combine_type'],
                        'name' => (string)$tr['combine_name'],
                    ];
                }
            } catch (Throwable $e) {
                // ignore
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
                'total_pages' => max(1, (int)ceil($total / $perPage)),
                'summary' => [
                    'total' => $total,
                    'success_count' => (int)($sumRow['success_count'] ?? 0),
                    'fail_count' => (int)($sumRow['fail_count'] ?? 0),
                    'total_gold_spent' => (int)($sumRow['total_gold_spent'] ?? 0),
                    'total_gem_spent' => (int)($sumRow['total_gem_spent'] ?? 0),
                    'total_ruby_spent' => (int)($sumRow['total_ruby_spent'] ?? 0),
                ],
                'combine_types' => $combineTypes,
            ]);
            return true;
        }

        case 'combine_logs_cleanup': {
            admin_ops_require_post($method);
            $days = max(1, min(3650, (int)($in['days'] ?? 30)));
            try {
                $del = $pdo->prepare('DELETE FROM history_combine WHERE created_at < DATE_SUB(NOW(), INTERVAL ? DAY)');
                $del->execute([$days]);
                $deleted = $del->rowCount();
                $msg = "Đã dọn dẹp {$deleted} bản ghi lịch sử đập đồ cũ hơn {$days} ngày.";
                admin_audit_log($actor, 'market', $msg);
                admin_json_response([
                    'ok' => true,
                    'deleted' => $deleted,
                    'days' => $days,
                    'message' => $msg,
                ]);
            } catch (Throwable $e) {
                admin_json_response([
                    'ok' => false,
                    'message' => 'Lỗi dọn lịch sử đập đồ: ' . $e->getMessage(),
                ], 500);
            }
            return true;
        }

        case 'economy_logs_list': {
            try {
                $pdo->exec(
                    'CREATE TABLE IF NOT EXISTS history_economy ('
                    . 'id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,'
                    . 'action_type VARCHAR(32) NOT NULL,'
                    . 'player_id BIGINT NOT NULL,'
                    . 'player_name VARCHAR(64) NOT NULL,'
                    . 'account_id INT NOT NULL DEFAULT 0,'
                    . 'counterparty_id BIGINT NOT NULL DEFAULT 0,'
                    . 'ref_code VARCHAR(64) NOT NULL DEFAULT \'\','
                    . 'item_id INT NOT NULL DEFAULT -1,'
                    . 'item_name VARCHAR(120) NOT NULL DEFAULT \'\','
                    . 'quantity INT NOT NULL DEFAULT 1,'
                    . 'currency VARCHAR(24) NOT NULL DEFAULT \'\','
                    . 'amount BIGINT NOT NULL DEFAULT 0,'
                    . 'detail TEXT,'
                    . 'created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,'
                    . 'KEY idx_he_player_time (player_id, created_at),'
                    . 'KEY idx_he_action_time (action_type, created_at),'
                    . 'KEY idx_he_ref (ref_code),'
                    . 'KEY idx_he_created (created_at)'
                    . ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci'
                );
            } catch (Throwable $e) {
                // ignore
            }

            $q = trim((string)($in['q'] ?? ''));
            $playerId = (int)($in['player_id'] ?? 0);
            $actionType = strtoupper(trim((string)($in['action_type'] ?? 'all')));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(100, (int)($in['per_page'] ?? 40)));
            $offset = ($page - 1) * $perPage;

            $allowedTypes = ['CONSIGN_LIST', 'CONSIGN_BUY', 'CONSIGN_CANCEL', 'CONSIGN_CLAIM', 'GIFTCODE_REDEEM'];
            $clauses = [];
            $params = [];
            if ($playerId > 0) {
                $clauses[] = 'player_id = ?';
                $params[] = $playerId;
            }
            if (in_array($actionType, $allowedTypes, true)) {
                $clauses[] = 'action_type = ?';
                $params[] = $actionType;
            }
            if ($q !== '') {
                $like = '%' . $q . '%';
                if (ctype_digit($q)) {
                    $clauses[] = '(player_id = ? OR counterparty_id = ? OR item_id = ? OR player_name LIKE ? OR ref_code LIKE ? OR item_name LIKE ?)';
                    $params[] = (int)$q;
                    $params[] = (int)$q;
                    $params[] = (int)$q;
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                } else {
                    $clauses[] = '(player_name LIKE ? OR ref_code LIKE ? OR item_name LIKE ? OR detail LIKE ?)';
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                    $params[] = $like;
                }
            }
            $where = $clauses ? ('WHERE ' . implode(' AND ', $clauses) . ' ') : '';

            $sumStmt = $pdo->prepare(
                'SELECT COUNT(*) AS total, '
                . 'SUM(CASE WHEN action_type = \'CONSIGN_BUY\' THEN 1 ELSE 0 END) AS consign_buy_count, '
                . 'SUM(CASE WHEN action_type = \'CONSIGN_LIST\' THEN 1 ELSE 0 END) AS consign_list_count, '
                . 'SUM(CASE WHEN action_type = \'CONSIGN_CLAIM\' THEN 1 ELSE 0 END) AS consign_claim_count, '
                . 'SUM(CASE WHEN action_type = \'GIFTCODE_REDEEM\' THEN 1 ELSE 0 END) AS giftcode_count '
                . 'FROM history_economy ' . $where
            );
            $sumStmt->execute($params);
            $sumRow = $sumStmt->fetch() ?: [];
            $total = (int)($sumRow['total'] ?? 0);

            $sql = 'SELECT id, action_type, player_id, player_name, account_id, counterparty_id, '
                . 'ref_code, item_id, item_name, quantity, currency, amount, detail, created_at '
                . 'FROM history_economy ' . $where
                . 'ORDER BY id DESC LIMIT ' . $perPage . ' OFFSET ' . $offset;
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll() as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'action_type' => (string)$r['action_type'],
                    'player_id' => (int)$r['player_id'],
                    'player_name' => (string)$r['player_name'],
                    'account_id' => (int)$r['account_id'],
                    'counterparty_id' => (int)$r['counterparty_id'],
                    'ref_code' => (string)$r['ref_code'],
                    'item_id' => (int)$r['item_id'],
                    'item_name' => (string)$r['item_name'],
                    'quantity' => (int)$r['quantity'],
                    'currency' => (string)$r['currency'],
                    'amount' => (int)$r['amount'],
                    'detail' => (string)($r['detail'] ?? ''),
                    'created_at' => (string)($r['created_at'] ?? ''),
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
                'total_pages' => max(1, (int)ceil($total / $perPage)),
                'summary' => [
                    'total' => $total,
                    'consign_buy_count' => (int)($sumRow['consign_buy_count'] ?? 0),
                    'consign_list_count' => (int)($sumRow['consign_list_count'] ?? 0),
                    'consign_claim_count' => (int)($sumRow['consign_claim_count'] ?? 0),
                    'giftcode_count' => (int)($sumRow['giftcode_count'] ?? 0),
                ],
            ]);
            return true;
        }

        case 'economy_logs_cleanup': {
            admin_ops_require_post($method);
            $days = max(1, min(3650, (int)($in['days'] ?? 30)));
            try {
                $del = $pdo->prepare('DELETE FROM history_economy WHERE created_at < DATE_SUB(NOW(), INTERVAL ? DAY)');
                $del->execute([$days]);
                $deleted = $del->rowCount();
                $msg = "Đã dọn dẹp {$deleted} bản ghi log ký gửi/giftcode cũ hơn {$days} ngày.";
                admin_audit_log($actor, 'market', $msg);
                admin_json_response([
                    'ok' => true,
                    'deleted' => $deleted,
                    'days' => $days,
                    'message' => $msg,
                ]);
            } catch (Throwable $e) {
                admin_json_response([
                    'ok' => false,
                    'message' => 'Lỗi dọn log ký gửi/giftcode: ' . $e->getMessage(),
                ], 500);
            }
            return true;
        }

        // =====================================================================
        // 5. MODULE 08 — OPERATIONS (`notify`, `napthe`, `super_rank`, `posts`, rates, maintenance)
        // =====================================================================
        case 'ops_overview': {
            $health = admin_bridge_health();
            $bridgeOnline = !empty($health['online']);
            $rates = admin_read_server_rates();
            $loginNotice = admin_ops_read_login_notice($pdo);
            if ($bridgeOnline) {
                $br = admin_bridge_call('ops_overview', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($br) && is_array($br['data']['rates'] ?? null)) {
                    $r = $br['data']['rates'];
                    $rates['rate_exp'] = (int)($r['rate_exp'] ?? $rates['rate_exp']);
                    $rates['max_per_ip'] = (int)($r['max_per_ip'] ?? $rates['max_per_ip']);
                    $rates['max_player'] = (int)($r['max_player'] ?? $rates['max_player']);
                    $rates['wait_login_sec'] = (int)($r['wait_login_sec'] ?? $rates['wait_login_sec']);
                    $rates['test_mode'] = !empty($r['test_mode']);
                    $rates['notify_loaded_count'] = (int)($r['notify_loaded_count'] ?? 0);
                }
                if (admin_bridge_is_ok($br) && is_array($br['data']['login_notice'] ?? null)) {
                    $ln = $br['data']['login_notice'];
                    $loginNotice['enabled'] = !empty($ln['enabled']);
                    $loginNotice['content'] = (string)($ln['content'] ?? $loginNotice['content']);
                    $loginNotice['periodic_enabled'] = !empty($ln['periodic_enabled']);
                    $loginNotice['periodic_text'] = (string)($ln['periodic_text'] ?? $loginNotice['periodic_text']);
                }
            }

            $notifies = [];
            try {
                foreach ($pdo->query('SELECT id, name, text FROM notify ORDER BY id DESC LIMIT 100')->fetchAll() as $n) {
                    $notifies[] = [
                        'id' => (int)$n['id'],
                        'name' => (string)$n['name'],
                        'text' => (string)$n['text'],
                    ];
                }
            } catch (Throwable $e) {
                // ignore if table absent
            }

            $napthe = [];
            $naptheStats = [
                'total_approved_vnd' => 0,
                'pending_count' => 0,
                'approved_count' => 0,
                'rejected_count' => 0,
            ];
            try {
                $ns = $pdo->query(
                    'SELECT COALESCE(SUM(CASE WHEN status = 1 THEN amount ELSE 0 END), 0) AS total_approved_vnd, '
                    . 'COALESCE(SUM(CASE WHEN status = 0 THEN 1 ELSE 0 END), 0) AS pending_count, '
                    . 'COALESCE(SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END), 0) AS approved_count, '
                    . 'COALESCE(SUM(CASE WHEN status = 2 THEN 1 ELSE 0 END), 0) AS rejected_count '
                    . 'FROM napthe'
                )->fetch();
                if ($ns) {
                    $naptheStats = [
                        'total_approved_vnd' => (int)$ns['total_approved_vnd'],
                        'pending_count' => (int)$ns['pending_count'],
                        'approved_count' => (int)$ns['approved_count'],
                        'rejected_count' => (int)$ns['rejected_count'],
                    ];
                }
                foreach ($pdo->query('SELECT id, user_nap, telco, serial, code, amount, status, request_id, created_at FROM napthe ORDER BY id DESC LIMIT 60')->fetchAll() as $c) {
                    $napthe[] = [
                        'id' => (int)$c['id'],
                        'user_nap' => (string)$c['user_nap'],
                        'telco' => (string)$c['telco'],
                        'serial' => (string)$c['serial'],
                        'code' => (string)$c['code'],
                        'amount' => (int)$c['amount'],
                        'status' => (int)$c['status'],
                        'request_id' => (string)$c['request_id'],
                        'created_at' => (string)($c['created_at'] ?? ''),
                    ];
                }
            } catch (Throwable $e) {
                // ignore
            }

            $superRank = [];
            try {
                $srSql = 'SELECT sr.id, sr.player_id, sr.name, sr.rank, sr.ticket, sr.win, sr.lose, '
                    . 'COALESCE(p.head, 0) AS head, COALESCE(p.gender, 0) AS gender '
                    . 'FROM super_rank sr '
                    . 'LEFT JOIN player p ON p.id = sr.player_id '
                    . 'ORDER BY sr.rank ASC, sr.id ASC LIMIT 50';
                foreach ($pdo->query($srSql)->fetchAll() as $sr) {
                    $superRank[] = [
                        'id' => (int)$sr['id'],
                        'player_id' => (int)$sr['player_id'],
                        'name' => (string)$sr['name'],
                        'rank' => (int)$sr['rank'],
                        'ticket' => (int)$sr['ticket'],
                        'win' => (int)$sr['win'],
                        'lose' => (int)$sr['lose'],
                        'head' => (int)$sr['head'],
                        'gender' => (int)$sr['gender'],
                    ];
                }
            } catch (Throwable $e) {
                // ignore
            }

            $topEvents = admin_ops_fetch_top_events($pdo, 20);
            $posts = admin_ops_fetch_posts($pdo, '', 50);

            admin_json_response([
                'ok' => true,
                'bridge_online' => $bridgeOnline,
                'rates' => $rates,
                'login_notice' => $loginNotice,
                'notifies' => $notifies,
                'napthe' => $napthe,
                'napthe_stats' => $naptheStats,
                'super_rank' => $superRank,
                'top_events' => $topEvents,
                'posts' => $posts,
            ]);
            return true;
        }

        case 'ops_top_events': {
            $limit = max(1, min(100, (int)($in['limit'] ?? 20)));
            admin_json_response([
                'ok' => true,
                'top_events' => admin_ops_fetch_top_events($pdo, $limit),
            ]);
            return true;
        }

        case 'ops_update_rates': {
            admin_ops_require_post($method);
            $currentRates = admin_read_server_rates();
            $payload = [
                'rate_exp' => max(1, min(127, (int)($in['rate_exp'] ?? $currentRates['rate_exp']))),
                'max_per_ip' => max(1, min(10000, (int)($in['max_per_ip'] ?? $currentRates['max_per_ip']))),
                'max_player' => max(10, min(20000, (int)($in['max_player'] ?? $currentRates['max_player']))),
                'wait_login_sec' => max(0, min(60, (int)($in['wait_login_sec'] ?? $currentRates['wait_login_sec']))),
                'test_mode' => array_key_exists('test_mode', $in) ? admin_parse_bool($in['test_mode'], false) : !empty($currentRates['test_mode']),
                'announce' => admin_parse_bool($in['announce'] ?? false, false),
            ];

            $savedFile = admin_write_server_rates($payload);
            $health = admin_bridge_health();
            $bridgeOnline = !empty($health['online']);
            $bridgeSynced = false;
            $bridgeMsg = '';
            if ($bridgeOnline) {
                $br = admin_bridge_call('ops_update_rates', $payload, 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $bridgeSynced = true;
                    $bridgeMsg = (string)($br['data']['message'] ?? '');
                }
            }

            if (!$savedFile && !$bridgeSynced) {
                admin_json_response([
                    'ok' => false,
                    'bridge_online' => $bridgeOnline,
                    'persisted_file' => false,
                    'message' => 'Không thể ghi Config.properties và Java Live Bridge đang tắt.',
                ], 500);
            }

            $msg = $bridgeSynced
                ? ($bridgeMsg !== '' ? $bridgeMsg : "Đã áp dụng LIVE & lưu Config.properties: EXP x{$payload['rate_exp']}.")
                : "Đã lưu Config.properties (EXP x{$payload['rate_exp']}, Max/IP={$payload['max_per_ip']}, MaxPlayer={$payload['max_player']}, Wait={$payload['wait_login_sec']}s) — Server Java sẽ nạp ngay khi khởi động.";

            admin_audit_log(
                $actor,
                'operations',
                ($bridgeSynced ? '[LIVE+FILE] ' : '[FILE] ') . "EXP x{$payload['rate_exp']}, Max/IP={$payload['max_per_ip']}, MaxPlayer={$payload['max_player']}, Wait={$payload['wait_login_sec']}s"
            );

            admin_json_response([
                'ok' => true,
                'bridge_online' => $bridgeOnline,
                'bridge_synced' => $bridgeSynced,
                'persisted_file' => $savedFile,
                'rates' => $payload,
                'message' => $msg,
            ]);
            return true;
        }

        case 'ops_login_notice_save': {
            admin_ops_require_post($method);
            $enabled = !empty($in['enabled']);
            $content = str_replace(["\r\n", "\r"], "\n", (string)($in['content'] ?? ''));
            $content = trim($content);
            if (function_exists('mb_substr')) {
                $content = mb_substr($content, 0, 2000, 'UTF-8');
            } else {
                $content = substr($content, 0, 2000);
            }
            $periodicEnabled = !empty($in['periodic_enabled']);
            $periodicText = trim(str_replace(["\r\n", "\r", "\n"], ' ', (string)($in['periodic_text'] ?? '')));
            if (function_exists('mb_substr')) {
                $periodicText = mb_substr($periodicText, 0, 500, 'UTF-8');
            } else {
                $periodicText = substr($periodicText, 0, 500);
            }

            $payload = [
                'enabled' => $enabled,
                'content' => $content,
                'periodic_enabled' => $periodicEnabled,
                'periodic_text' => $periodicText,
            ];

            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('ops_login_notice_save', $payload, 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $msg = (string)($br['data']['message'] ?? 'Đã lưu Popup Thông báo đăng nhập & áp dụng ngay vào RAM Server!');
                    admin_audit_log($actor, 'operations', '[LIVE] Cập nhật Popup Đăng Nhập & Chữ Chạy Định Kỳ');
                    admin_json_response([
                        'ok' => true,
                        'bridge_synced' => true,
                        'login_notice' => $payload,
                        'message' => $msg,
                    ]);
                    return true;
                }
            }

            admin_ops_ensure_login_notice_table($pdo);
            $up = $pdo->prepare(
                'INSERT INTO server_login_notice (id, enabled, content, periodic_enabled, periodic_text, updated_by) '
                . 'VALUES (1, ?, ?, ?, ?, ?) '
                . 'ON DUPLICATE KEY UPDATE '
                . 'enabled = VALUES(enabled), content = VALUES(content), '
                . 'periodic_enabled = VALUES(periodic_enabled), periodic_text = VALUES(periodic_text), '
                . 'updated_by = VALUES(updated_by)'
            );
            $up->execute([
                $enabled ? 1 : 0,
                $content,
                $periodicEnabled ? 1 : 0,
                $periodicText,
                $actor,
            ]);
            admin_audit_log($actor, 'operations', '[DB] Cập nhật Popup Đăng Nhập & Chữ Chạy Định Kỳ');
            admin_json_response([
                'ok' => true,
                'bridge_synced' => false,
                'login_notice' => $payload,
                'message' => 'Đã lưu vào DB (Server Java sẽ tự nạp khi khởi động / bật Live Bridge).',
            ]);
            return true;
        }

        case 'ops_notify_save': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            $name = trim((string)($in['name'] ?? ''));
            $text = trim((string)($in['text'] ?? ''));
            if ($name === '' || $text === '') {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập đầy đủ tiêu đề và nội dung thông báo.'], 422);
            }

            // If Bridge online, let Java write DB + reload Manager.NOTIFY atomically (avoids double-insert)
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('ops_notify_save', [
                    'id' => $id,
                    'name' => $name,
                    'text' => $text,
                ], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $msg = (string)($br['data']['message'] ?? "Đã lưu thông báo đầu game '{$name}' & nạp vào RAM Server.");
                    admin_audit_log($actor, 'operations', "[LIVE] Lưu Thông báo đầu game ({$name})");
                    admin_json_response([
                        'ok' => true,
                        'id' => $id,
                        'bridge_synced' => true,
                        'message' => $msg,
                    ]);
                    return true;
                }
            }

            if ($id > 0) {
                $chk = $pdo->prepare('SELECT id FROM notify WHERE id = ? LIMIT 1');
                $chk->execute([$id]);
                if ($chk->fetchColumn() === false) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy thông báo #{$id}."], 404);
                }
                $up = $pdo->prepare('UPDATE notify SET name = ?, text = ? WHERE id = ?');
                $up->execute([$name, $text, $id]);
                $msg = "Đã cập nhật thông báo đầu game #{$id} ({$name}).";
            } else {
                $ins = $pdo->prepare('INSERT INTO notify (name, text) VALUES (?, ?)');
                $ins->execute([$name, $text]);
                $id = (int)$pdo->lastInsertId();
                $msg = "Đã thêm thông báo đầu game #{$id} ({$name}).";
            }
            admin_audit_log($actor, 'operations', '[DB] ' . $msg);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_synced' => false,
                'message' => $msg,
            ]);
            return true;
        }

        case 'ops_notify_delete': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID thông báo không hợp lệ.'], 422);
            }

            $chk = $pdo->prepare('SELECT name FROM notify WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $nName = $chk->fetchColumn();
            if ($nName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy thông báo #{$id}."], 404);
            }

            $bridgeSynced = false;
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('ops_notify_delete', ['id' => $id], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $bridgeSynced = true;
                }
            }
            if (!$bridgeSynced) {
                $del = $pdo->prepare('DELETE FROM notify WHERE id = ?');
                $del->execute([$id]);
            }

            $msg = "Đã xóa thông báo đầu game #{$id} ({$nName})" . ($bridgeSynced ? ' & đồng bộ RAM Server.' : '.');
            admin_audit_log($actor, 'operations', ($bridgeSynced ? '[LIVE] ' : '[DB] ') . $msg);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_synced' => $bridgeSynced,
                'message' => $msg,
            ]);
            return true;
        }

        case 'ops_napthe_action': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));
            $bonusPct = max(0, min(500, (int)($in['bonus_percent'] ?? 0)));

            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID đơn nạp thẻ không hợp lệ.'], 422);
            }
            if (!in_array($cmd, ['approve', 'reject', 'delete'], true)) {
                admin_json_response(['ok' => false, 'message' => 'Thao tác đơn nạp thẻ không hợp lệ: ' . $cmd], 422);
            }

            if ($cmd === 'approve') {
                $pdo->beginTransaction();
                try {
                    $stmt = $pdo->prepare('SELECT id, user_nap, amount, status FROM napthe WHERE id = ? LIMIT 1 FOR UPDATE');
                    $stmt->execute([$id]);
                    $card = $stmt->fetch();
                    if (!$card) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy đơn thẻ #{$id}."], 404);
                    }
                    if ((int)$card['status'] !== 0) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Chỉ có thể duyệt đơn thẻ #{$id} ở trạng thái chờ duyệt (status=0)."], 422);
                    }

                    $username = (string)$card['user_nap'];
                    $amount = max(0, (int)$card['amount']);
                    $credit = $amount + (int)floor(($amount * $bonusPct) / 100);

                    $accStmt = $pdo->prepare('SELECT id, username FROM account WHERE username = ? LIMIT 1 FOR UPDATE');
                    $accStmt->execute([$username]);
                    $acc = $accStmt->fetch();
                    if (!$acc) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy tài khoản '{$username}'."], 404);
                    }
                    $accId = (int)$acc['id'];

                    $upAcc = $pdo->prepare('UPDATE account SET vnd = vnd + ?, tongnap = tongnap + ?, update_time = NOW() WHERE id = ?');
                    $upAcc->execute([$credit, $amount, $accId]);

                    $upCard = $pdo->prepare('UPDATE napthe SET status = 1 WHERE id = ?');
                    $upCard->execute([$id]);

                    $pdo->commit();
                } catch (Throwable $e) {
                    if ($pdo->inTransaction()) {
                        $pdo->rollBack();
                    }
                    throw $e;
                }

                $bridgeSynced = false;
                $health = admin_bridge_health();
                if (!empty($health['online'])) {
                    $br = admin_bridge_call('account_notify_topup', [
                        'id' => $accId,
                        'add_vnd' => $credit,
                        'add_tongnap' => $amount,
                        'message' => "Nạp thẻ thành công! Tài khoản được cộng +" . number_format($credit) . " VNĐ!",
                    ], 'POST', $currentUser);
                    if (admin_bridge_is_ok($br)) {
                        $bridgeSynced = true;
                    }
                }

                $msg = "Đã duyệt đơn thẻ #{$id} & cộng +" . number_format($credit) . " VNĐ cho '{$username}'!";
                admin_audit_log($actor, 'operations', $msg . ($bridgeSynced ? ' [LIVE NOTIFIED]' : ' [DB]'));
                admin_json_response([
                    'ok' => true,
                    'id' => $id,
                    'username' => $username,
                    'credited_vnd' => $credit,
                    'bridge_synced' => $bridgeSynced,
                    'message' => $msg,
                ]);
                return true;
            }

            if ($cmd === 'reject') {
                $up = $pdo->prepare('UPDATE napthe SET status = 2 WHERE id = ? AND status = 0');
                $up->execute([$id]);
                if ($up->rowCount() !== 1) {
                    $stmt = $pdo->prepare('SELECT status FROM napthe WHERE id = ? LIMIT 1');
                    $stmt->execute([$id]);
                    $st = $stmt->fetchColumn();
                    if ($st === false) {
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy đơn thẻ #{$id}."], 404);
                    }
                    if ((int)$st === 1) {
                        admin_json_response(['ok' => false, 'message' => "Đơn thẻ #{$id} đã duyệt thành công, không thể từ chối."], 422);
                    }
                    admin_json_response(['ok' => false, 'message' => "Đơn thẻ #{$id} đã được từ chối trước đó."], 422);
                }
                $msg = "Đã từ chối đơn thẻ #{$id}.";
                admin_audit_log($actor, 'operations', $msg);
                admin_json_response(['ok' => true, 'id' => $id, 'message' => $msg]);
                return true;
            }

            // delete
            $chk = $pdo->prepare('SELECT id FROM napthe WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            if ($chk->fetchColumn() === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy đơn thẻ #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM napthe WHERE id = ?');
            $del->execute([$id]);
            $msg = "Đã xóa đơn nạp thẻ #{$id}.";
            admin_audit_log($actor, 'operations', $msg);
            admin_json_response(['ok' => true, 'id' => $id, 'message' => $msg]);
            return true;
        }

        case 'ops_super_rank_action': {
            admin_ops_require_post($method);
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));
            if (!in_array($cmd, ['update_rank', 'save', 'reset_ticket', 'gift_tickets_all', 'delete', 'refresh_tops'], true)) {
                admin_json_response(['ok' => false, 'message' => 'Lệnh Siêu Hạng không hợp lệ: ' . $cmd], 422);
            }

            if ($cmd === 'update_rank' || $cmd === 'save') {
                $id = (int)($in['id'] ?? 0);
                if ($id <= 0) {
                    admin_json_response(['ok' => false, 'message' => 'ID đấu sĩ Siêu Hạng không hợp lệ.'], 422);
                }
                $curStmt = $pdo->prepare('SELECT id, name, rank, ticket, win, lose FROM super_rank WHERE id = ? LIMIT 1');
                $curStmt->execute([$id]);
                $cur = $curStmt->fetch();
                if (!$cur) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy bản ghi Siêu Hạng #{$id}."], 404);
                }
                $rank = max(1, (int)($in['rank'] ?? $cur['rank']));
                $ticket = array_key_exists('ticket', $in) ? max(0, (int)$in['ticket']) : (int)$cur['ticket'];
                $win = array_key_exists('win', $in) ? max(0, (int)$in['win']) : (int)$cur['win'];
                $lose = array_key_exists('lose', $in) ? max(0, (int)$in['lose']) : (int)$cur['lose'];

                $up = $pdo->prepare('UPDATE super_rank SET rank = ?, ticket = ?, win = ?, lose = ? WHERE id = ?');
                $up->execute([$rank, $ticket, $win, $lose, $id]);
                $msg = "Đã cập nhật Siêu Hạng '{$cur['name']}' (#{$id}): Hạng #{$rank}, Vé={$ticket}, Thắng={$win}, Thua={$lose}.";
                admin_audit_log($actor, 'operations', $msg);
                admin_json_response(['ok' => true, 'id' => $id, 'message' => $msg]);
                return true;
            }

            if ($cmd === 'reset_ticket') {
                $id = (int)($in['id'] ?? 0);
                $ticketVal = max(0, min(999, (int)($in['ticket'] ?? 3)));
                $resetAll = admin_parse_bool($in['all'] ?? false, false) || $id <= 0;

                if ($resetAll) {
                    $up = $pdo->prepare('UPDATE super_rank SET ticket = ?');
                    $up->execute([$ticketVal]);
                    $affected = $up->rowCount();
                    $msg = "Đã reset vé Siêu Hạng = {$ticketVal} cho toàn bộ {$affected} đấu sĩ.";
                } else {
                    $chk = $pdo->prepare('SELECT name FROM super_rank WHERE id = ? LIMIT 1');
                    $chk->execute([$id]);
                    $srName = $chk->fetchColumn();
                    if ($srName === false) {
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy bản ghi Siêu Hạng #{$id}."], 404);
                    }
                    $up = $pdo->prepare('UPDATE super_rank SET ticket = ? WHERE id = ?');
                    $up->execute([$ticketVal, $id]);
                    $affected = 1;
                    $msg = "Đã reset lượt đấu Siêu Hạng của '{$srName}' (#{$id}) về {$ticketVal} vé.";
                }
                admin_audit_log($actor, 'operations', $msg);
                admin_json_response(['ok' => true, 'affected' => $affected, 'message' => $msg]);
                return true;
            }

            if ($cmd === 'gift_tickets_all') {
                $addTickets = max(1, min(50, (int)($in['tickets'] ?? 3)));
                $up = $pdo->prepare('UPDATE super_rank SET ticket = ticket + ?');
                $up->execute([$addTickets]);
                $affected = $up->rowCount();
                $msg = "Đã tặng thêm +{$addTickets} vé Siêu Hạng cho toàn bộ {$affected} đấu sĩ.";
                admin_audit_log($actor, 'operations', $msg);
                admin_json_response(['ok' => true, 'affected' => $affected, 'message' => $msg]);
                return true;
            }

            if ($cmd === 'delete') {
                $id = (int)($in['id'] ?? 0);
                if ($id <= 0) {
                    admin_json_response(['ok' => false, 'message' => 'ID Siêu Hạng không hợp lệ.'], 422);
                }
                $chk = $pdo->prepare('SELECT name FROM super_rank WHERE id = ? LIMIT 1');
                $chk->execute([$id]);
                $srName = $chk->fetchColumn();
                if ($srName === false) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy bản ghi Siêu Hạng #{$id}."], 404);
                }
                $del = $pdo->prepare('DELETE FROM super_rank WHERE id = ?');
                $del->execute([$id]);
                $msg = "Đã xóa '{$srName}' (#{$id}) khỏi bảng Siêu Hạng.";
                admin_audit_log($actor, 'operations', $msg);
                admin_json_response(['ok' => true, 'id' => $id, 'message' => $msg]);
                return true;
            }

            // refresh_tops
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('ops_super_rank_action', ['cmd' => 'refresh_tops'], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $msg = (string)($br['data']['message'] ?? 'Đã làm mới toàn bộ BXH Đua Top trên RAM Server.');
                    admin_audit_log($actor, 'operations', '[LIVE] ' . $msg);
                    admin_json_response(['ok' => true, 'bridge_synced' => true, 'message' => $msg]);
                    return true;
                }
            }
            admin_json_response([
                'ok' => true,
                'bridge_synced' => false,
                'message' => 'Đã ghi nhận yêu cầu làm mới BXH (Java Live Bridge hiện đang tắt).',
            ]);
            return true;
        }

        case 'posts_list': {
            $q = trim((string)($in['q'] ?? ''));
            $limit = max(1, min(200, (int)($in['limit'] ?? 100)));
            $rows = admin_ops_fetch_posts($pdo, $q, $limit);
            admin_json_response([
                'ok' => true,
                'posts' => $rows,
                'total' => count($rows),
            ]);
            return true;
        }

        case 'post_save': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            $title = trim((string)($in['tieude'] ?? ''));
            $body = trim((string)($in['noidung'] ?? ''));
            $author = trim((string)($in['username'] ?? $actor));
            if ($author === '') {
                $author = $actor !== '' ? $actor : 'Admin';
            }
            if (admin_ops_strlen($author) > 50) {
                $author = admin_ops_substr($author, 0, 50);
            }
            $pin = admin_parse_bool($in['ghimbai'] ?? false, false) ? 1 : 0;
            $theloai = (int)($in['theloai'] ?? 0);
            $image = trim((string)($in['image'] ?? ''));
            if (admin_ops_strlen($image) > 255) {
                $image = admin_ops_substr($image, 0, 255);
            }
            if ($image !== '') {
                $validatedImage = safe_url($image, '');
                $isSafeImage = $validatedImage !== '' && (
                    (preg_match('#^https?://#i', $validatedImage) === 1 && filter_var($validatedImage, FILTER_VALIDATE_URL) !== false) ||
                    (preg_match('#^/?[a-zA-Z0-9_./-]+$#', $validatedImage) === 1 && !str_contains($validatedImage, '..') && !str_starts_with($validatedImage, '//'))
                );
                if (!$isSafeImage) {
                    admin_json_response(['ok' => false, 'message' => 'Đường dẫn ảnh bài viết không hợp lệ (chỉ chấp nhận URL http/https hoặc đường dẫn nội bộ an toàn).'], 422);
                }
                $image = $validatedImage;
            }

            $hasTrangThai = array_key_exists('trangthai', $in);
            $trangthai = $hasTrangThai ? ((int)$in['trangthai'] === 1 ? 1 : 0) : 0;

            if ($title === '' || admin_ops_strlen($title) > 160) {
                admin_json_response(['ok' => false, 'message' => 'Tiêu đề bài viết phải từ 1–160 ký tự.'], 422);
            }
            if ($body === '') {
                admin_json_response(['ok' => false, 'message' => 'Nội dung bài viết không được để trống.'], 422);
            }

            if ($id > 0) {
                $chk = $pdo->prepare('SELECT id, trangthai FROM posts WHERE id = ? LIMIT 1');
                $chk->execute([$id]);
                $existingPost = $chk->fetch();
                if (!$existingPost) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy bài viết #{$id}."], 404);
                }
                if (!$hasTrangThai) {
                    $trangthai = (int)$existingPost['trangthai'] === 1 ? 1 : 0;
                }
                $up = $pdo->prepare('UPDATE posts SET tieude = ?, noidung = ?, username = ?, ghimbai = ?, theloai = ?, image = ?, trangthai = ? WHERE id = ?');
                $up->execute([$title, $body, $author, $pin, $theloai, $image, $trangthai, $id]);
                $msg = "Đã cập nhật bài viết #{$id}: {$title}.";
                admin_audit_log($actor, 'posts', $msg);
            } else {
                $ins = $pdo->prepare(
                    'INSERT INTO posts (tieude, noidung, username, created_at, theloai, ghimbai, image, trangthai, tinhtrang, `like`) '
                    . 'VALUES (?, ?, ?, NOW(), ?, ?, ?, ?, 0, 0)'
                );
                $ins->execute([$title, $body, $author, $theloai, $pin, $image, $trangthai]);
                $id = (int)$pdo->lastInsertId();
                $msg = "Đã đăng bài viết mới #{$id}: {$title}.";
                admin_audit_log($actor, 'posts', $msg);
            }

            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => $msg,
            ]);
            return true;
        }

        case 'post_delete': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bài viết không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT tieude FROM posts WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $title = $chk->fetchColumn();
            if ($title === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy bài viết #{$id}."], 404);
            }

            $pdo->beginTransaction();
            try {
                $d1 = $pdo->prepare('DELETE FROM comments WHERE post_id = ?');
                $d1->execute([$id]);
                $d2 = $pdo->prepare('DELETE FROM posts WHERE id = ?');
                $d2->execute([$id]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            $msg = "Đã xóa bài viết #{$id} ({$title}).";
            admin_audit_log($actor, 'posts', $msg);
            admin_json_response(['ok' => true, 'id' => $id, 'message' => $msg]);
            return true;
        }

        case 'server_maintenance': {
            admin_ops_require_post($method);
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));
            if (!in_array($cmd, ['start_maintenance', 'shutdown_server'], true)) {
                admin_json_response(['ok' => false, 'message' => 'Lệnh bảo trì không hợp lệ: ' . $cmd], 422);
            }

            $payload = ['cmd' => $cmd];
            $logMsg = $cmd;
            if ($cmd === 'start_maintenance') {
                $seconds = max(10, min(3600, (int)($in['seconds'] ?? 60)));
                $payload['seconds'] = $seconds;
                $logMsg = "Kích hoạt đếm ngược bảo trì máy chủ ({$seconds}s)";
            } else {
                $logMsg = 'Gửi lệnh lưu dữ liệu & tắt máy chủ (shutdown_server)';
            }

            $br = admin_bridge_call('server_runtime_action', $payload, 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response([
                    'ok' => false,
                    'bridge_online' => false,
                    'message' => 'Java Live Bridge hiện đang tắt — không thể gửi lệnh bảo trì / tắt Server.',
                ], 503);
            }

            $resData = is_array($br['data']) ? $br['data'] : ['message' => 'Java Bridge không phản hồi hợp lệ.'];
            $isOk = admin_bridge_is_ok($br);
            $resData['ok'] = $isOk;
            $resData['bridge_online'] = true;
            if ($isOk) {
                admin_audit_log($actor, 'operations', $logMsg);
            }
            admin_json_response($resData, (int)($br['status'] ?: ($isOk ? 200 : 500)));
            return true;
        }

        // =====================================================================
        // 6. MODULE 02 & 03 EXTRAS (PLAYER KICK, ACCOUNT CREATE / QUICK BALANCE / DELETE)
        // =====================================================================
        case 'player_kick': {
            admin_ops_require_post($method);
            $pid = (int)($in['id'] ?? 0);
            $accountId = (int)($in['account_id'] ?? 0);
            if ($pid <= 0 && $accountId > 0) {
                $pStmt = $pdo->prepare('SELECT id FROM player WHERE account_id = ? LIMIT 1');
                $pStmt->execute([$accountId]);
                $pid = (int)$pStmt->fetchColumn();
            }
            if ($pid <= 0) {
                admin_json_response(['ok' => false, 'message' => 'Không tìm thấy ID nhân vật cần kick.'], 422);
            }

            $br = admin_bridge_call('player_kick', ['id' => $pid], 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response([
                    'ok' => false,
                    'bridge_online' => false,
                    'message' => 'Java Live Bridge hiện đang tắt — không thể kick nhân vật đang online.',
                ], 503);
            }

            $resData = is_array($br['data']) ? $br['data'] : ['message' => 'Java Bridge không phản hồi hợp lệ.'];
            $isOk = admin_bridge_is_ok($br);
            $resData['ok'] = $isOk;
            $resData['bridge_online'] = true;
            if ($isOk) {
                admin_audit_log($actor, 'players', "Kick nhân vật #{$pid}: " . (string)($resData['message'] ?? 'OK'));
            }
            admin_json_response($resData, (int)($br['status'] ?: ($isOk ? 200 : 500)));
            return true;
        }

        case 'account_create': {
            admin_ops_require_post($method);
            $username = trim((string)($in['username'] ?? ''));
            $password = (string)($in['password'] ?? '');
            $email = trim((string)($in['email'] ?? ''));
            $vnd = max(0, (int)($in['vnd'] ?? 0));
            $tongnap = max(0, (int)($in['tongnap'] ?? 0));
            $thoiVang = max(0, (int)($in['thoi_vang'] ?? 0));
            $vip = max(0, min(20, (int)($in['vip'] ?? 0)));
            $isAdmin = admin_parse_bool($in['is_admin'] ?? false, false) ? 1 : 0;
            $active = array_key_exists('active', $in) ? (admin_parse_bool($in['active'], true) ? 1 : 0) : 1;

            if (!preg_match('/^[a-zA-Z0-9_]{3,20}$/D', $username)) {
                admin_json_response(['ok' => false, 'message' => 'Tên đăng nhập phải từ 3 đến 20 ký tự (chữ cái không dấu, số hoặc dấu _).'], 422);
            }
            if ($password === '' || strlen($password) > 100) {
                admin_json_response(['ok' => false, 'message' => 'Mật khẩu phải từ 1–100 ký tự.'], 422);
            }

            $dup = $pdo->prepare('SELECT id FROM account WHERE username = ? LIMIT 1');
            $dup->execute([$username]);
            if ($dup->fetchColumn() !== false) {
                admin_json_response(['ok' => false, 'message' => "Tên đăng nhập '{$username}' đã tồn tại."], 422);
            }

            $storedPass = (defined('GAME_COMPAT_PLAINTEXT_PASSWORD') && !GAME_COMPAT_PLAINTEXT_PASSWORD)
                ? password_hash($password, PASSWORD_BCRYPT)
                : $password;
            $ipAddr = function_exists('get_client_ip') ? get_client_ip() : '';

            $ins = $pdo->prepare(
                'INSERT INTO account ('
                . 'username, password, email, create_time, update_time, ban, is_admin, ip_address, active, '
                . 'thoi_vang, server_login, bd_player, is_gift_box, gift_time, vnd, tongnap, '
                . 'token, xsrf_token, newpass, luotquay, vang, event_point, vip, tichdiem, '
                . 'point_post, last_post, xacnhan_gioitheu, baiviet, xacminh, admin'
                . ') VALUES ('
                . '?, ?, ?, NOW(), NOW(), 0, ?, ?, ?, '
                . '?, -1, 1, 0, \'0\', ?, ?, '
                . '\'\', \'\', \'\', 0, 0, 0, ?, 0, '
                . '0, 0, 0, 0, 0, ?'
                . ')'
            );
            $ins->execute([
                $username,
                $storedPass,
                $email,
                $isAdmin,
                $ipAddr,
                $active,
                $thoiVang,
                $vnd,
                $tongnap,
                $vip,
                $isAdmin,
            ]);
            $newId = (int)$pdo->lastInsertId();

            $msg = "Đã tạo tài khoản mới #{$newId} ({$username}, vnd={$vnd}, is_admin={$isAdmin}, active={$active}).";
            admin_audit_log($actor, 'accounts', $msg);
            admin_json_response([
                'ok' => true,
                'id' => $newId,
                'username' => $username,
                'message' => $msg,
            ]);
            return true;
        }

        case 'account_quick_balance': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            $addVnd = max(-2147483647, min(2147483647, (int)($in['add_vnd'] ?? 0)));
            $addTongnap = max(-2147483647, min(2147483647, (int)($in['add_tongnap'] ?? 0)));
            $addThoiVang = max(-2147483647, min(2147483647, (int)($in['add_thoi_vang'] ?? 0)));
            $customMsg = trim((string)($in['message'] ?? ($in['note'] ?? '')));

            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID tài khoản không hợp lệ.'], 422);
            }
            if ($addVnd === 0 && $addTongnap === 0 && $addThoiVang === 0) {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập ít nhất một giá trị cộng/trừ khác 0.'], 422);
            }

            $chk = $pdo->prepare('SELECT id, username FROM account WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $acc = $chk->fetch();
            if (!$acc) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy tài khoản #{$id}."], 404);
            }

            $up = $pdo->prepare(
                'UPDATE account '
                . 'SET vnd = LEAST(2147483647, GREATEST(0, CAST(vnd AS SIGNED) + ?)), '
                . 'tongnap = LEAST(2147483647, GREATEST(0, CAST(tongnap AS SIGNED) + ?)), '
                . 'thoi_vang = LEAST(2147483647, GREATEST(0, CAST(thoi_vang AS SIGNED) + ?)), '
                . 'update_time = NOW() '
                . 'WHERE id = ?'
            );
            $up->execute([$addVnd, $addTongnap, $addThoiVang, $id]);

            $afterStmt = $pdo->prepare('SELECT vnd, tongnap, thoi_vang FROM account WHERE id = ? LIMIT 1');
            $afterStmt->execute([$id]);
            $after = $afterStmt->fetch();

            $bridgeSynced = false;
            $onlineNotified = false;
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $notifyText = $customMsg !== ''
                    ? $customMsg
                    : ($addVnd > 0
                        ? ('Tài khoản của bạn vừa được cộng +' . number_format($addVnd) . ' VNĐ!'
                            . ($addTongnap > 0 ? ' (+' . number_format($addTongnap) . ' Tổng nạp)' : ''))
                        : ($addTongnap > 0
                            ? ('Tài khoản của bạn vừa được cộng +' . number_format($addTongnap) . ' Tổng nạp!')
                            : 'Số dư tài khoản của bạn vừa được Admin cập nhật.'));
                $br = admin_bridge_call('account_notify_topup', [
                    'id' => $id,
                    'add_vnd' => $addVnd,
                    'add_tongnap' => $addTongnap,
                    'message' => $notifyText,
                ], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $bridgeSynced = true;
                    $onlineNotified = !empty($br['data']['online']);
                }
            }

            $uname = (string)$acc['username'];
            $msg = "Đã cập nhật số dư TK '{$uname}' (#{$id}): VND " . ($addVnd >= 0 ? '+' : '') . "{$addVnd}, "
                . 'Tổng nạp ' . ($addTongnap >= 0 ? '+' : '') . "{$addTongnap}, "
                . 'Thỏi vàng ' . ($addThoiVang >= 0 ? '+' : '') . "{$addThoiVang}"
                . ($onlineNotified ? ' (đã đồng bộ RAM & thông báo trong game).' : '.');
            admin_audit_log($actor, 'accounts', $msg);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'username' => $uname,
                'vnd' => (int)($after['vnd'] ?? 0),
                'tongnap' => (int)($after['tongnap'] ?? 0),
                'thoi_vang' => (int)($after['thoi_vang'] ?? 0),
                'bridge_synced' => $bridgeSynced,
                'online_notified' => $onlineNotified,
                'message' => $msg,
            ]);
            return true;
        }

        case 'account_delete': {
            admin_ops_require_post($method);
            $id = (int)($in['id'] ?? 0);
            $deletePlayer = admin_parse_bool($in['delete_player'] ?? false, false);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID tài khoản không hợp lệ.'], 422);
            }
            if ($id === (int)($currentUser['id'] ?? 0)) {
                admin_json_response(['ok' => false, 'message' => 'Không thể tự xóa tài khoản Admin đang đăng nhập.'], 422);
            }

            $chk = $pdo->prepare('SELECT id, username FROM account WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $acc = $chk->fetch();
            if (!$acc) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy tài khoản #{$id}."], 404);
            }

            // Kick online player if Bridge is running
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $pStmt = $pdo->prepare('SELECT id FROM player WHERE account_id = ? LIMIT 1');
                $pStmt->execute([$id]);
                $pid = (int)$pStmt->fetchColumn();
                if ($pid > 0) {
                    admin_bridge_call('player_kick', ['id' => $pid], 'POST', $currentUser);
                }
            }

            $pdo->beginTransaction();
            try {
                if ($deletePlayer) {
                    $dp = $pdo->prepare('DELETE FROM player WHERE account_id = ?');
                    $dp->execute([$id]);
                }
                $da = $pdo->prepare('DELETE FROM account WHERE id = ?');
                $da->execute([$id]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            $uname = (string)$acc['username'];
            $msg = "Đã xóa tài khoản '{$uname}' (#{$id})" . ($deletePlayer ? ' kèm nhân vật.' : '.');
            admin_audit_log($actor, 'accounts', $msg);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'username' => $uname,
                'message' => $msg,
            ]);
            return true;
        }

        // =====================================================================
        // MODULE ANTI-DDOS & IP SHIELD (Game Port 14445 + Web L7 HTTP/HTTPS)
        // =====================================================================
        case 'ddos_status': {
            $health = admin_bridge_health();
            $game = [
                'online' => !empty($health['online']),
                'config' => [
                    'enabled' => true,
                    'max_per_ip' => 3,
                    'max_global_connections' => 1500,
                    'connect_window_sec' => 10,
                    'max_connects_per_window' => 12,
                    'max_packets_per_sec' => 120,
                    'max_packet_bytes' => 16384,
                    'handshake_timeout_ms' => 15000,
                    'idle_timeout_ms' => 180000,
                    'auto_ban_minutes' => 10,
                    'os_firewall_block' => false,
                ],
                'stats' => [
                    'active_connections' => 0,
                    'unique_ips' => 0,
                    'total_accepted' => 0,
                    'blocked_connects' => 0,
                    'blocked_packets' => 0,
                    'malformed_packets' => 0,
                    'auto_bans' => 0,
                    'active_bans_count' => 0,
                    'whitelist_count' => 0,
                ],
                'bans' => [],
                'whitelist' => ['127.0.0.1', '::1'],
                'top_ips' => [],
                'recent_events' => [],
            ];

            if (!empty($health['online'])) {
                $br = admin_bridge_call('ddos_status', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($br) && is_array($br['data'] ?? null)) {
                    $d = $br['data'];
                    if (is_array($d['config'] ?? null)) $game['config'] = array_merge($game['config'], $d['config']);
                    if (is_array($d['stats'] ?? null)) $game['stats'] = array_merge($game['stats'], $d['stats']);
                    if (is_array($d['bans'] ?? null)) $game['bans'] = $d['bans'];
                    if (is_array($d['whitelist'] ?? null)) $game['whitelist'] = $d['whitelist'];
                    if (is_array($d['top_ips'] ?? null)) $game['top_ips'] = $d['top_ips'];
                    if (is_array($d['recent_events'] ?? null)) $game['recent_events'] = $d['recent_events'];
                } else {
                    $game['bridge_notice'] = (string)($br['data']['message'] ?? 'Java Bridge chưa có endpoint ddos_status (cần rebuild jar bằng JDK 17).');
                }
            }

            $rules = web_ddos_load_rules();
            $now = time();
            $webBans = [];
            foreach ($rules['bans'] as $bip => $entry) {
                $exp = (int)($entry['expires'] ?? 0);
                $webBans[] = [
                    'ip' => (string)$bip,
                    'reason' => (string)($entry['reason'] ?? 'Flood L7'),
                    'permanent' => $exp <= 0,
                    'banned_at' => date('Y-m-d H:i:s', (int)($entry['banned_at'] ?? $now)),
                    'expires_at' => $exp <= 0 ? 'Vĩnh viễn' : date('Y-m-d H:i:s', $exp),
                    'remaining_sec' => $exp <= 0 ? -1 : max(0, $exp - $now),
                ];
            }

            $webShield = [
                'enabled' => !empty($rules['enabled']),
                'get_limit_10s' => (int)$rules['get_limit_10s'],
                'post_limit_60s' => (int)$rules['post_limit_60s'],
                'ban_seconds' => (int)$rules['ban_seconds'],
                'whitelist' => array_values($rules['whitelist']),
                'bans' => $webBans,
                'stats' => [
                    'blocked_429' => (int)($rules['stats']['blocked_429'] ?? 0),
                    'blocked_ban' => (int)($rules['stats']['blocked_ban'] ?? 0),
                    'active_bans_count' => count($webBans),
                ],
                'recent_events' => $rules['stats']['recent_events'] ?? [],
            ];

            admin_json_response([
                'ok' => true,
                'admin_ip' => get_client_ip(),
                'bridge' => $health,
                'game' => $game,
                'web' => $webShield,
            ]);
            return true;
        }

        case 'ddos_config': {
            admin_ops_require_post($method);

            // 1. Update Web L7 rules atomically (prevents racing with auto-bans)
            $clientIp = get_client_ip();
            $savedWeb = web_ddos_update_rules(static function (array &$rules) use ($in, $clientIp): void {
                if (array_key_exists('web_enabled', $in)) {
                    $rules['enabled'] = !empty($in['web_enabled']);
                }
                if (isset($in['web_get_limit_10s'])) {
                    $rules['get_limit_10s'] = max(5, min(2000, (int)$in['web_get_limit_10s']));
                }
                if (isset($in['web_post_limit_60s'])) {
                    $rules['post_limit_60s'] = max(3, min(500, (int)$in['web_post_limit_60s']));
                }
                if (isset($in['web_ban_seconds'])) {
                    $rules['ban_seconds'] = max(10, min(86400, (int)$in['web_ban_seconds']));
                }
                web_ddos_append_event($rules, 'WEB_CONFIG', $clientIp, 'Cap nhat cau hinh Web L7 Shield');
            });
            if (!$savedWeb) {
                admin_json_response(['ok' => false, 'message' => 'Không thể lưu cấu hình Web L7 Shield (kiểm tra quyền ghi file rule).'], 500);
            }

            // 2. Update Game Shield via Live Bridge if online
            $gamePayload = [
                'enabled' => !empty($in['enabled']),
                'max_per_ip' => max(1, min(500, (int)($in['max_per_ip'] ?? 3))),
                'max_global_connections' => max(20, min(50000, (int)($in['max_global_connections'] ?? 1500))),
                'connect_window_sec' => max(1, min(300, (int)($in['connect_window_sec'] ?? 10))),
                'max_connects_per_window' => max(2, min(5000, (int)($in['max_connects_per_window'] ?? 12))),
                'max_packets_per_sec' => max(10, min(5000, (int)($in['max_packets_per_sec'] ?? 120))),
                'max_packet_bytes' => max(1024, min(131072, (int)($in['max_packet_bytes'] ?? 16384))),
                'handshake_timeout_ms' => max(3000, min(120000, (int)($in['handshake_timeout_ms'] ?? 15000))),
                'idle_timeout_ms' => max(30000, min(1800000, (int)($in['idle_timeout_ms'] ?? 180000))),
                'auto_ban_minutes' => max(1, min(1440, (int)($in['auto_ban_minutes'] ?? 10))),
                'os_firewall_block' => !empty($in['os_firewall_block']),
            ];

            $health = admin_bridge_health();
            $gameMsg = 'Chưa đồng bộ Game (Bridge offline).';
            if (!empty($health['online'])) {
                $br = admin_bridge_call('ddos_config', $gamePayload, 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $gameMsg = 'Đã áp dụng nóng lên Game Server.';
                } else {
                    $gameMsg = 'Game Bridge báo: ' . (string)($br['data']['message'] ?? 'Không hỗ trợ.');
                }
            }

            admin_audit_log($actor, 'ddos', 'Cập nhật cấu hình Chống DDoS (Web + Game). ' . $gameMsg);
            admin_json_response([
                'ok' => true,
                'message' => 'Đã lưu cấu hình Web L7 Shield. ' . $gameMsg,
            ]);
            return true;
        }

        case 'ddos_ban_ip': {
            admin_ops_require_post($method);
            $ip = web_ddos_normalize_ip((string)($in['ip'] ?? ''));
            if ($ip === '') {
                admin_json_response(['ok' => false, 'message' => 'Địa chỉ IP không hợp lệ.'], 422);
            }
            $minutes = isset($in['minutes']) ? (int)$in['minutes'] : 10;
            $reason = trim((string)($in['reason'] ?? 'Ban thủ công từ Web Admin'));
            $scope = strtolower(trim((string)($in['scope'] ?? 'both')));
            if (!in_array($scope, ['both', 'game', 'web'], true)) {
                $scope = 'both';
            }

            $parts = [];
            if ($scope === 'both' || $scope === 'web') {
                if (web_ddos_ban_ip($ip, $minutes, $reason)) {
                    $parts[] = 'Web L7';
                } else {
                    $parts[] = 'Web (bị bỏ qua do Whitelist)';
                }
            }
            if ($scope === 'both' || $scope === 'game') {
                $health = admin_bridge_health();
                if (!empty($health['online'])) {
                    $br = admin_bridge_call('ddos_ban_ip', [
                        'ip' => $ip,
                        'minutes' => $minutes,
                        'reason' => $reason,
                    ], 'POST', $currentUser);
                    if (admin_bridge_is_ok($br)) {
                        $parts[] = 'Game Server';
                    } else {
                        $parts[] = 'Game (' . (string)($br['data']['message'] ?? 'lỗi') . ')';
                    }
                } else {
                    $parts[] = 'Game (Bridge offline)';
                }
            }

            $dur = $minutes <= 0 ? 'vĩnh viễn' : ($minutes . ' phút');
            $msg = "Đã xử lý ban IP {$ip} ({$dur}): " . implode(' + ', $parts) . '.';
            admin_audit_log($actor, 'ddos', $msg);
            admin_json_response(['ok' => true, 'message' => $msg]);
            return true;
        }

        case 'ddos_unban_ip': {
            admin_ops_require_post($method);
            $ip = web_ddos_normalize_ip((string)($in['ip'] ?? ''));
            if ($ip === '') {
                admin_json_response(['ok' => false, 'message' => 'Địa chỉ IP không hợp lệ.'], 422);
            }
            $scope = strtolower(trim((string)($in['scope'] ?? 'both')));
            if ($scope === 'both' || $scope === 'web') {
                web_ddos_unban_ip($ip);
            }
            if ($scope === 'both' || $scope === 'game') {
                $health = admin_bridge_health();
                if (!empty($health['online'])) {
                    admin_bridge_call('ddos_unban_ip', ['ip' => $ip], 'POST', $currentUser);
                }
            }
            $msg = "Đã gỡ ban IP {$ip}.";
            admin_audit_log($actor, 'ddos', $msg);
            admin_json_response(['ok' => true, 'message' => $msg]);
            return true;
        }

        case 'ddos_whitelist_add': {
            admin_ops_require_post($method);
            $ip = web_ddos_normalize_ip((string)($in['ip'] ?? ''));
            if ($ip === '') {
                admin_json_response(['ok' => false, 'message' => 'Địa chỉ IP không hợp lệ.'], 422);
            }
            web_ddos_whitelist_add($ip);
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                admin_bridge_call('ddos_whitelist_add', ['ip' => $ip], 'POST', $currentUser);
            }
            $msg = "Đã thêm {$ip} vào Whitelist (Web + Game).";
            admin_audit_log($actor, 'ddos', $msg);
            admin_json_response(['ok' => true, 'message' => $msg]);
            return true;
        }

        case 'ddos_whitelist_remove': {
            admin_ops_require_post($method);
            $ip = web_ddos_normalize_ip((string)($in['ip'] ?? ''));
            if ($ip === '' || $ip === '127.0.0.1' || $ip === '::1') {
                admin_json_response(['ok' => false, 'message' => 'Không thể xóa IP mặc định (localhost).'], 422);
            }
            web_ddos_whitelist_remove($ip);
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                admin_bridge_call('ddos_whitelist_remove', ['ip' => $ip], 'POST', $currentUser);
            }
            $msg = "Đã xóa {$ip} khỏi Whitelist.";
            admin_audit_log($actor, 'ddos', $msg);
            admin_json_response(['ok' => true, 'message' => $msg]);
            return true;
        }

        case 'ddos_clear_bans': {
            admin_ops_require_post($method);
            $includePermanent = !empty($in['include_permanent']);
            $webCleared = web_ddos_clear_bans($includePermanent);
            $gameCleared = 0;
            $health = admin_bridge_health();
            if (!empty($health['online'])) {
                $br = admin_bridge_call('ddos_clear_bans', [
                    'include_permanent' => $includePermanent,
                ], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $gameCleared = 1;
                }
            }
            $scopeLabel = $includePermanent ? 'IP bị ban (kể cả vĩnh viễn)' : 'IP ban tạm';
            $msg = "Đã xóa {$webCleared} {$scopeLabel} trên Web L7" . ($gameCleared ? " và đã xóa {$scopeLabel} trên Game Server." : '.');
            admin_audit_log($actor, 'ddos', $msg);
            admin_json_response(['ok' => true, 'message' => $msg]);
            return true;
        }

        default:
            return false;
    }
}
