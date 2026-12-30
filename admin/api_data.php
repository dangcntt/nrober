<?php
/**
 * NRO Web Admin — Game Data API Module (PHP 8.0+ compatible)
 * Modules:
 *  - 09: NPC Shops (shop, tab_shop, item_shop, item_shop_option)
 *  - 13: Maps (map_template)
 *  - 14: Items, Part, Head Avatar, Head 2 Frames (item_template, part, head_avatar, array_head_2_frames)
 *  - 15: Radar Collectibles (radar)
 *
 * Called from api.php via admin_handle_data_action(...).
 */

if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

function admin_data_is_digits(string $s): bool
{
    return preg_match('/^\d+$/', $s) === 1;
}

function admin_data_is_int_string(string $s): bool
{
    return preg_match('/^-?\d+$/', $s) === 1;
}

function admin_data_parse_bool($val, bool $default = false): bool
{
    if ($val === null) {
        return $default;
    }
    if (is_bool($val)) {
        return $val;
    }
    if (is_int($val) || is_float($val)) {
        return ((int)$val) !== 0;
    }
    $s = strtolower(trim((string)$val));
    if ($s === '') {
        return $default;
    }
    if (in_array($s, ['1', 'true', 'yes', 'on'], true)) {
        return true;
    }
    if (in_array($s, ['0', 'false', 'no', 'off'], true)) {
        return false;
    }
    return $default;
}

function admin_data_substr(string $str, int $maxLen): string
{
    if ($maxLen <= 0) {
        return '';
    }
    if (function_exists('mb_substr')) {
        return mb_substr($str, 0, $maxLen, 'UTF-8');
    }
    return substr($str, 0, $maxLen);
}

function admin_data_reload_shop(array $currentUser): bool
{
    if (!function_exists('admin_bridge_call')) {
        return false;
    }
    try {
        $br = admin_bridge_call('reload_shop', [], 'POST', $currentUser);
        return !empty($br['reachable']) && is_array($br['data'] ?? null) && !empty($br['data']['ok']);
    } catch (Throwable $e) {
        return false;
    }
}

function admin_data_load_option_map(PDO $pdo): array
{
    $map = [];
    $stmt = $pdo->query('SELECT id, NAME FROM item_option_template');
    if ($stmt) {
        foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $row) {
            $map[(int)$row['id']] = (string)$row['NAME'];
        }
    }
    return $map;
}

function admin_data_enrich_options(array $optMap, array $rawOpts, bool $withActiveCard = false): array
{
    $out = [];
    foreach ($rawOpts as $o) {
        if (!is_array($o)) {
            continue;
        }
        $oid = isset($o['id']) ? (int)$o['id'] : (isset($o['option_id']) ? (int)$o['option_id'] : -1);
        if ($oid < 0) {
            continue;
        }
        $param = (int)($o['param'] ?? 0);
        $tpl = $optMap[$oid] ?? ('Option #' . $oid);
        $label = strpos($tpl, '#') !== false
            ? str_replace('#', (string)$param, $tpl)
            : ($tpl . ' (' . $param . ')');
        $row = [
            'id' => $oid,
            'param' => $param,
            'name' => $tpl,
            'label' => $label,
        ];
        if ($withActiveCard || array_key_exists('activeCard', $o)) {
            $row['activeCard'] = (int)($o['activeCard'] ?? 0);
        }
        $out[] = $row;
    }
    return $out;
}

function admin_data_parse_waypoints(?string $rawWaypoints, array $mapNames = []): array
{
    $out = [];
    if ($rawWaypoints === null) {
        return $out;
    }
    $t = trim($rawWaypoints);
    if ($t === '' || $t === '[]' || strtolower($t) === 'null') {
        return $out;
    }

    $normalized = str_replace(['["[', ']"]', '","'], ['[[', ']]', ','], $t);
    $outer = json_decode($normalized, true);
    if (!is_array($outer)) {
        $outer = json_decode($t, true);
    }
    if (!is_array($outer)) {
        return $out;
    }

    foreach ($outer as $idx => $el) {
        if (is_array($el) && isset($el['name'])) {
            $goMap = (int)($el['go_map'] ?? 0);
            $out[] = [
                'name' => (string)($el['name'] ?? ('Cổng #' . ($idx + 1))),
                'min_x' => (int)($el['min_x'] ?? 0),
                'min_y' => (int)($el['min_y'] ?? 0),
                'max_x' => (int)($el['max_x'] ?? 24),
                'max_y' => (int)($el['max_y'] ?? 24),
                'is_enter' => admin_data_parse_bool($el['is_enter'] ?? 0, false) ? 1 : 0,
                'is_offline' => admin_data_parse_bool($el['is_offline'] ?? 0, false) ? 1 : 0,
                'go_map' => $goMap,
                'go_map_name' => $mapNames[$goMap] ?? ('Map #' . $goMap),
                'go_x' => (int)($el['go_x'] ?? 60),
                'go_y' => (int)($el['go_y'] ?? 336),
            ];
            continue;
        }
        $arr = null;
        if (is_array($el)) {
            $arr = array_values($el);
        } elseif (is_string($el)) {
            $dec = json_decode($el, true);
            if (is_array($dec)) {
                $arr = array_values($dec);
            }
        }
        if (is_array($arr) && count($arr) >= 10) {
            $goMap = (int)$arr[7];
            $out[] = [
                'name' => (string)$arr[0],
                'min_x' => (int)$arr[1],
                'min_y' => (int)$arr[2],
                'max_x' => (int)$arr[3],
                'max_y' => (int)$arr[4],
                'is_enter' => ((int)$arr[5]) !== 0 ? 1 : 0,
                'is_offline' => ((int)$arr[6]) !== 0 ? 1 : 0,
                'go_map' => $goMap,
                'go_map_name' => $mapNames[$goMap] ?? ('Map #' . $goMap),
                'go_x' => (int)$arr[8],
                'go_y' => (int)$arr[9],
            ];
        }
    }
    return $out;
}

function admin_data_serialize_waypoints(array $wpList): string
{
    if (empty($wpList)) {
        return '[]';
    }
    $parts = [];
    foreach ($wpList as $w) {
        if (!is_array($w)) {
            continue;
        }
        if (isset($w['name']) || isset($w['go_map']) || isset($w['min_x'])) {
            $rawName = trim((string)($w['name'] ?? 'Cổng'));
            $minX = (int)($w['min_x'] ?? 0);
            $minY = (int)($w['min_y'] ?? 0);
            $maxX = (int)($w['max_x'] ?? ($minX + 24));
            $maxY = (int)($w['max_y'] ?? ($minY + 24));
            $isEnter = admin_data_parse_bool($w['is_enter'] ?? 0, false) ? 1 : 0;
            $isOffline = admin_data_parse_bool($w['is_offline'] ?? 0, false) ? 1 : 0;
            $goMap = (int)($w['go_map'] ?? 0);
            $goX = (int)($w['go_x'] ?? 60);
            $goY = (int)($w['go_y'] ?? 336);
        } else {
            $vals = array_values($w);
            if (count($vals) < 10) {
                continue;
            }
            $rawName = trim((string)$vals[0]);
            $minX = (int)$vals[1];
            $minY = (int)$vals[2];
            $maxX = (int)$vals[3];
            $maxY = (int)$vals[4];
            $isEnter = ((int)$vals[5]) !== 0 ? 1 : 0;
            $isOffline = ((int)$vals[6]) !== 0 ? 1 : 0;
            $goMap = (int)$vals[7];
            $goX = (int)$vals[8];
            $goY = (int)$vals[9];
        }
        $rawName = str_replace(['\\', '"', '[', ']', ','], ['', '', '(', ')', ' '], $rawName);
        if ($rawName === '') {
            $rawName = 'Cổng';
        }
        $parts[] = '"["' . $rawName . '",'
            . $minX . ','
            . $minY . ','
            . $maxX . ','
            . $maxY . ','
            . $isEnter . ','
            . $isOffline . ','
            . $goMap . ','
            . $goX . ','
            . $goY . ']"';
    }
    if (empty($parts)) {
        return '[]';
    }
    return '[' . implode(',', $parts) . ']';
}

function admin_data_parse_mobs(?string $rawMobs, array $mobMap = []): array
{
    $out = [];
    if ($rawMobs === null || trim($rawMobs) === '') {
        return $out;
    }
    $rawArr = json_decode($rawMobs, true);
    if (!is_array($rawArr) && strpos($rawMobs, '"') !== false) {
        $rawArr = json_decode(str_replace('"', '', $rawMobs), true);
    }
    if (!is_array($rawArr)) {
        return $out;
    }
    foreach ($rawArr as $el) {
        $arr = null;
        if (is_string($el)) {
            $dec = json_decode($el, true);
            if (is_array($dec)) {
                $arr = array_values($dec);
            }
        } elseif (is_array($el)) {
            if (isset($el['mob_id'])) {
                $mobId = (int)$el['mob_id'];
                $tpl = $mobMap[$mobId] ?? null;
                $out[] = [
                    'mob_id' => $mobId,
                    'name' => $tpl ? (string)$tpl['NAME'] : ('Quái #' . $mobId),
                    'level' => max(1, (int)($el['level'] ?? 1)),
                    'hp' => max(1, (int)($el['hp'] ?? ($tpl ? (int)$tpl['hp'] : 100))),
                    'x' => (int)($el['x'] ?? 100),
                    'y' => (int)($el['y'] ?? 300),
                ];
                continue;
            }
            $arr = array_values($el);
        }
        if (is_array($arr) && count($arr) >= 5) {
            $mobId = (int)$arr[0];
            $tpl = $mobMap[$mobId] ?? null;
            $out[] = [
                'mob_id' => $mobId,
                'name' => $tpl ? (string)$tpl['NAME'] : ('Quái #' . $mobId),
                'level' => (int)$arr[1],
                'hp' => (int)$arr[2],
                'x' => (int)$arr[3],
                'y' => (int)$arr[4],
            ];
        }
    }
    return $out;
}

function admin_data_serialize_mobs(array $mobs): string
{
    $mobStrings = [];
    foreach ($mobs as $m) {
        if (is_string($m)) {
            $dec = json_decode($m, true);
            if (!is_array($dec) || count($dec) < 5) {
                continue;
            }
            $m = array_values($dec);
        }
        if (!is_array($m)) {
            continue;
        }
        if (isset($m['mob_id'])) {
            $row = [
                (int)$m['mob_id'],
                max(1, (int)($m['level'] ?? 1)),
                max(1, (int)($m['hp'] ?? 100)),
                (int)($m['x'] ?? 100),
                (int)($m['y'] ?? 300),
            ];
        } else {
            $vals = array_values($m);
            if (count($vals) < 5) {
                continue;
            }
            $row = [
                (int)$vals[0],
                max(1, (int)$vals[1]),
                max(1, (int)$vals[2]),
                (int)$vals[3],
                (int)$vals[4],
            ];
        }
        $mobStrings[] = json_encode($row);
    }
    return json_encode($mobStrings, JSON_UNESCAPED_SLASHES);
}

function admin_data_parse_npcs(?string $rawNpcs, array $npcMap = []): array
{
    $out = [];
    if ($rawNpcs === null || trim($rawNpcs) === '') {
        return $out;
    }
    $rawArr = json_decode($rawNpcs, true);
    if (!is_array($rawArr) && strpos($rawNpcs, '"') !== false) {
        $rawArr = json_decode(str_replace('"', '', $rawNpcs), true);
    }
    if (!is_array($rawArr)) {
        return $out;
    }
    foreach ($rawArr as $el) {
        $arr = null;
        if (is_string($el)) {
            $dec = json_decode($el, true);
            if (is_array($dec)) {
                $arr = array_values($dec);
            }
        } elseif (is_array($el)) {
            if (isset($el['npc_id'])) {
                $npcId = (int)$el['npc_id'];
                $tpl = $npcMap[$npcId] ?? null;
                $out[] = [
                    'npc_id' => $npcId,
                    'name' => $tpl ? str_replace('<>', ' - ', (string)$tpl['NAME']) : ('NPC #' . $npcId),
                    'head' => $tpl ? (int)$tpl['head'] : -1,
                    'body' => $tpl ? (int)$tpl['body'] : -1,
                    'leg' => $tpl ? (int)$tpl['leg'] : -1,
                    'avatar' => $tpl ? (int)$tpl['avatar'] : 0,
                    'x' => (int)($el['x'] ?? 200),
                    'y' => (int)($el['y'] ?? 300),
                ];
                continue;
            }
            $arr = array_values($el);
        }
        if (is_array($arr) && count($arr) >= 3) {
            $npcId = (int)$arr[0];
            $tpl = $npcMap[$npcId] ?? null;
            $out[] = [
                'npc_id' => $npcId,
                'name' => $tpl ? str_replace('<>', ' - ', (string)$tpl['NAME']) : ('NPC #' . $npcId),
                'head' => $tpl ? (int)$tpl['head'] : -1,
                'body' => $tpl ? (int)$tpl['body'] : -1,
                'leg' => $tpl ? (int)$tpl['leg'] : -1,
                'avatar' => $tpl ? (int)$tpl['avatar'] : 0,
                'x' => (int)$arr[1],
                'y' => (int)$arr[2],
            ];
        }
    }
    return $out;
}

function admin_data_serialize_npcs(array $npcs): string
{
    $npcArrays = [];
    foreach ($npcs as $n) {
        if (is_string($n)) {
            $dec = json_decode($n, true);
            if (!is_array($dec) || count($dec) < 3) {
                continue;
            }
            $n = array_values($dec);
        }
        if (!is_array($n)) {
            continue;
        }
        if (isset($n['npc_id'])) {
            $npcArrays[] = [
                (int)$n['npc_id'],
                (int)($n['x'] ?? 200),
                (int)($n['y'] ?? 300),
            ];
        } else {
            $vals = array_values($n);
            if (count($vals) < 3) {
                continue;
            }
            $npcArrays[] = [
                (int)$vals[0],
                (int)$vals[1],
                (int)$vals[2],
            ];
        }
    }
    return json_encode($npcArrays, JSON_UNESCAPED_SLASHES);
}

function admin_handle_data_action(string $action, string $method, array $in, PDO $pdo, array $currentUser, string $actor): bool
{
    switch ($action) {
        // =================================================================
        // MODULE 09: NPC SHOPS (shop, tab_shop, item_shop, item_shop_option)
        // =================================================================
        case 'shops_tree': {
            $shopsRaw = $pdo->query(
                'SELECT s.id, s.npc_id, s.tag_name, s.type_shop, ' .
                'n.NAME AS npc_name, n.avatar AS npc_avatar, n.head AS npc_head ' .
                'FROM shop s LEFT JOIN npc_template n ON n.id = s.npc_id ' .
                'ORDER BY s.id ASC'
            )->fetchAll(PDO::FETCH_ASSOC);

            $tabsRaw = $pdo->query(
                'SELECT t.id, t.shop_id, t.NAME, ' .
                '(SELECT COUNT(*) FROM item_shop i WHERE i.tab_id = t.id) AS item_count ' .
                'FROM tab_shop t ORDER BY t.shop_id ASC, t.id ASC'
            )->fetchAll(PDO::FETCH_ASSOC);

            $npcsRaw = $pdo->query(
                'SELECT id, NAME, head, avatar FROM npc_template ORDER BY id ASC'
            )->fetchAll(PDO::FETCH_ASSOC);

            $tabsByShop = [];
            $tabsOut = [];
            foreach ($tabsRaw as $t) {
                $tab = [
                    'id' => (int)$t['id'],
                    'shop_id' => (int)$t['shop_id'],
                    'NAME' => (string)$t['NAME'],
                    'item_count' => (int)$t['item_count'],
                ];
                $tabsOut[] = $tab;
                $tabsByShop[$tab['shop_id']][] = $tab;
            }

            $shopsOut = [];
            foreach ($shopsRaw as $s) {
                $sid = (int)$s['id'];
                $npcId = (int)$s['npc_id'];
                $rawNpcName = $s['npc_name'] !== null && $s['npc_name'] !== ''
                    ? (string)$s['npc_name']
                    : ('NPC #' . $npcId);
                $cleanNpcName = str_replace('<>', ' - ', $rawNpcName);
                $shopsOut[] = [
                    'id' => $sid,
                    'npc_id' => $npcId,
                    'npc_name' => $cleanNpcName,
                    'NAME' => $cleanNpcName,
                    'npc_avatar' => $s['npc_avatar'] !== null ? (int)$s['npc_avatar'] : 0,
                    'npc_head' => $s['npc_head'] !== null ? (int)$s['npc_head'] : -1,
                    'tag_name' => (string)($s['tag_name'] ?? ''),
                    'type_shop' => $s['type_shop'] !== null ? (int)$s['type_shop'] : 0,
                    'tabs' => $tabsByShop[$sid] ?? [],
                ];
            }

            $npcsOut = [];
            foreach ($npcsRaw as $n) {
                $npcsOut[] = [
                    'id' => (int)$n['id'],
                    'NAME' => str_replace('<>', ' - ', (string)$n['NAME']),
                    'head' => (int)$n['head'],
                    'avatar' => $n['avatar'] !== null ? (int)$n['avatar'] : 0,
                ];
            }

            admin_json_response([
                'ok' => true,
                'shops' => $shopsOut,
                'tabs' => $tabsOut,
                'npcs' => $npcsOut,
            ]);
            return true;
        }

        case 'shop_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            $npcId = isset($in['npc_id']) ? (int)$in['npc_id'] : -1;
            $tagName = admin_data_substr(trim((string)($in['tag_name'] ?? '')), 50);
            $typeShop = (int)($in['type_shop'] ?? 0);

            if ($npcId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng chọn NPC hợp lệ.'], 422);
            }
            if ($tagName === '') {
                admin_json_response(['ok' => false, 'message' => 'Tag Name không được để trống.'], 422);
            }

            $npcChk = $pdo->prepare('SELECT id FROM npc_template WHERE id = ? LIMIT 1');
            $npcChk->execute([$npcId]);
            if ($npcChk->fetchColumn() === false) {
                admin_json_response(['ok' => false, 'message' => "NPC #{$npcId} không tồn tại trong npc_template."], 422);
            }

            if ($id > 0) {
                $chk = $pdo->prepare('SELECT id FROM shop WHERE id = ? LIMIT 1');
                $chk->execute([$id]);
                if ($chk->fetchColumn() === false) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy Shop #{$id}."], 404);
                }
                $up = $pdo->prepare('UPDATE shop SET npc_id = ?, tag_name = ?, type_shop = ? WHERE id = ?');
                $up->execute([$npcId, $tagName, $typeShop, $id]);
                admin_audit_log($actor, 'shops', "Cập nhật Shop #{$id} (npc_id={$npcId}, tag={$tagName}, type={$typeShop})");
                $msg = "Đã cập nhật Shop #{$id} ({$tagName}).";
            } else {
                $ins = $pdo->prepare('INSERT INTO shop (npc_id, tag_name, type_shop) VALUES (?, ?, ?)');
                $ins->execute([$npcId, $tagName, $typeShop]);
                $id = (int)$pdo->lastInsertId();
                admin_audit_log($actor, 'shops', "Tạo Shop mới #{$id} (npc_id={$npcId}, tag={$tagName}, type={$typeShop})");
                $msg = "Đã tạo Shop mới #{$id} ({$tagName}).";
            }

            $reloaded = admin_data_reload_shop($currentUser);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_reloaded' => $reloaded,
                'message' => $msg . ($reloaded ? ' Đã reload Shop nóng trên Server.' : ''),
            ]);
            return true;
        }

        case 'shop_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Shop không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT tag_name FROM shop WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $tagName = $chk->fetchColumn();
            if ($tagName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Shop #{$id}."], 404);
            }

            $pdo->beginTransaction();
            try {
                $tabStmt = $pdo->prepare('SELECT id FROM tab_shop WHERE shop_id = ?');
                $tabStmt->execute([$id]);
                $tabIds = $tabStmt->fetchAll(PDO::FETCH_COLUMN);

                if (!empty($tabIds)) {
                    $dOpt = $pdo->prepare(
                        'DELETE FROM item_shop_option WHERE item_shop_id IN (SELECT id FROM item_shop WHERE tab_id = ?)'
                    );
                    $dItem = $pdo->prepare('DELETE FROM item_shop WHERE tab_id = ?');
                    foreach ($tabIds as $tid) {
                        $tidInt = (int)$tid;
                        $dOpt->execute([$tidInt]);
                        $dItem->execute([$tidInt]);
                    }
                }
                $dTabs = $pdo->prepare('DELETE FROM tab_shop WHERE shop_id = ?');
                $dTabs->execute([$id]);
                $dShop = $pdo->prepare('DELETE FROM shop WHERE id = ?');
                $dShop->execute([$id]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'shops', "Xóa Shop #{$id} ({$tagName}) cùng toàn bộ Tab & vật phẩm bên trong");
            $reloaded = admin_data_reload_shop($currentUser);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_reloaded' => $reloaded,
                'message' => "Đã xóa Shop #{$id} ({$tagName}).",
            ]);
            return true;
        }

        case 'tab_shop_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            $shopId = (int)($in['shop_id'] ?? 0);
            $name = admin_data_substr(trim((string)($in['NAME'] ?? $in['name'] ?? '')), 50);

            if ($shopId <= 0 || $name === '') {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng chọn Shop và nhập tên Tab.'], 422);
            }
            $shopChk = $pdo->prepare('SELECT id FROM shop WHERE id = ? LIMIT 1');
            $shopChk->execute([$shopId]);
            if ($shopChk->fetchColumn() === false) {
                admin_json_response(['ok' => false, 'message' => "Shop #{$shopId} không tồn tại."], 422);
            }

            if ($id > 0) {
                $chk = $pdo->prepare('SELECT id FROM tab_shop WHERE id = ? LIMIT 1');
                $chk->execute([$id]);
                if ($chk->fetchColumn() === false) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy Tab #{$id}."], 404);
                }
                $up = $pdo->prepare('UPDATE tab_shop SET shop_id = ?, NAME = ? WHERE id = ?');
                $up->execute([$shopId, $name, $id]);
                admin_audit_log($actor, 'shops', "Cập nhật Tab Shop #{$id} (shop_id={$shopId}, NAME={$name})");
                $msg = "Đã cập nhật Tab #{$id} ({$name}).";
            } else {
                $ins = $pdo->prepare('INSERT INTO tab_shop (shop_id, NAME) VALUES (?, ?)');
                $ins->execute([$shopId, $name]);
                $id = (int)$pdo->lastInsertId();
                admin_audit_log($actor, 'shops', "Tạo Tab Shop #{$id} (shop_id={$shopId}, NAME={$name})");
                $msg = "Đã tạo Tab mới #{$id} ({$name}).";
            }

            $reloaded = admin_data_reload_shop($currentUser);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_reloaded' => $reloaded,
                'message' => $msg . ($reloaded ? ' Đã reload Shop nóng.' : ''),
            ]);
            return true;
        }

        case 'tab_shop_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Tab không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT NAME FROM tab_shop WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $tabName = $chk->fetchColumn();
            if ($tabName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Tab #{$id}."], 404);
            }

            $pdo->beginTransaction();
            try {
                $d1 = $pdo->prepare(
                    'DELETE FROM item_shop_option WHERE item_shop_id IN (SELECT id FROM item_shop WHERE tab_id = ?)'
                );
                $d1->execute([$id]);
                $d2 = $pdo->prepare('DELETE FROM item_shop WHERE tab_id = ?');
                $d2->execute([$id]);
                $d3 = $pdo->prepare('DELETE FROM tab_shop WHERE id = ?');
                $d3->execute([$id]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'shops', "Xóa Tab Shop #{$id} ({$tabName})");
            $reloaded = admin_data_reload_shop($currentUser);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_reloaded' => $reloaded,
                'message' => "Đã xóa Tab #{$id} ({$tabName}).",
            ]);
            return true;
        }

        case 'item_shop_list': {
            $tabId = (int)($in['tab_id'] ?? 0);
            $q = trim((string)($in['q'] ?? ''));

            $where = [];
            $params = [];
            if ($tabId > 0) {
                $where[] = 'i.tab_id = ?';
                $params[] = $tabId;
            }
            if ($q !== '') {
                if (admin_data_is_digits($q)) {
                    $where[] = '(i.temp_id = ? OR i.id = ? OR it.NAME LIKE ?)';
                    $num = (int)$q;
                    $params[] = $num;
                    $params[] = $num;
                    $params[] = '%' . $q . '%';
                } else {
                    $where[] = 'it.NAME LIKE ?';
                    $params[] = '%' . $q . '%';
                }
            }
            $sqlWhere = empty($where) ? '' : ('WHERE ' . implode(' AND ', $where));
            $sql = 'SELECT i.id, i.tab_id, i.temp_id, i.is_new, i.is_sell, i.type_sell, i.cost, i.icon_spec, i.create_time, ' .
                'it.NAME AS item_name, it.icon_id, it.TYPE AS item_type, ' .
                't.NAME AS tab_name, s.tag_name AS shop_tag ' .
                'FROM item_shop i ' .
                'LEFT JOIN item_template it ON it.id = i.temp_id ' .
                'LEFT JOIN tab_shop t ON t.id = i.tab_id ' .
                'LEFT JOIN shop s ON s.id = t.shop_id ' .
                $sqlWhere . ' ORDER BY i.id ASC LIMIT 300';

            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rawRows = $stmt->fetchAll(PDO::FETCH_ASSOC);

            $optsByItem = [];
            if (!empty($rawRows)) {
                $optMap = admin_data_load_option_map($pdo);
                $ids = [];
                foreach ($rawRows as $r) {
                    $ids[] = (int)$r['id'];
                }
                $placeholders = implode(',', array_fill(0, count($ids), '?'));
                $optStmt = $pdo->prepare(
                    "SELECT item_shop_id, option_id, param FROM item_shop_option WHERE item_shop_id IN ({$placeholders}) ORDER BY id ASC"
                );
                $optStmt->execute($ids);
                $groupedRaw = [];
                foreach ($optStmt->fetchAll(PDO::FETCH_ASSOC) as $or) {
                    $groupedRaw[(int)$or['item_shop_id']][] = [
                        'id' => (int)$or['option_id'],
                        'param' => (int)$or['param'],
                    ];
                }
                foreach ($groupedRaw as $isid => $list) {
                    $optsByItem[$isid] = admin_data_enrich_options($optMap, $list);
                }
            }

            $items = [];
            foreach ($rawRows as $r) {
                $iid = (int)$r['id'];
                $itemName = $r['item_name'] !== null ? (string)$r['item_name'] : ('Item #' . (int)$r['temp_id']);
                $items[] = [
                    'id' => $iid,
                    'tab_id' => (int)$r['tab_id'],
                    'temp_id' => (int)$r['temp_id'],
                    'is_new' => (int)$r['is_new'],
                    'is_sell' => (int)$r['is_sell'],
                    'type_sell' => $r['type_sell'] !== null ? (int)$r['type_sell'] : 0,
                    'cost' => $r['cost'] !== null ? (int)$r['cost'] : 0,
                    'icon_spec' => $r['icon_spec'] !== null ? (int)$r['icon_spec'] : 0,
                    'create_time' => $r['create_time'] !== null ? (string)$r['create_time'] : null,
                    'NAME' => $itemName,
                    'item_name' => $itemName,
                    'icon_id' => $r['icon_id'] !== null ? (int)$r['icon_id'] : -1,
                    'item_type' => $r['item_type'] !== null ? (int)$r['item_type'] : -1,
                    'tab_name' => $r['tab_name'] !== null ? (string)$r['tab_name'] : '',
                    'shop_tag' => $r['shop_tag'] !== null ? (string)$r['shop_tag'] : '',
                    'options' => $optsByItem[$iid] ?? [],
                ];
            }

            admin_json_response([
                'ok' => true,
                'items' => $items,
                'total' => count($items),
            ]);
            return true;
        }

        case 'item_shop_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            $tabId = (int)($in['tab_id'] ?? 0);
            $tempId = isset($in['temp_id']) ? (int)$in['temp_id'] : -1;
            $isNew = admin_data_parse_bool($in['is_new'] ?? 1, true) ? 1 : 0;
            $isSell = admin_data_parse_bool($in['is_sell'] ?? 1, true) ? 1 : 0;
            $typeSell = (int)($in['type_sell'] ?? 0);
            $cost = max(0, (int)($in['cost'] ?? 0));
            $iconSpec = (int)($in['icon_spec'] ?? 0);

            if ($tabId <= 0 || $tempId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng chọn Tab cửa hàng và Vật phẩm hợp lệ.'], 422);
            }

            $tabChk = $pdo->prepare('SELECT id FROM tab_shop WHERE id = ? LIMIT 1');
            $tabChk->execute([$tabId]);
            if ($tabChk->fetchColumn() === false) {
                admin_json_response(['ok' => false, 'message' => "Tab Shop #{$tabId} không tồn tại."], 422);
            }

            $itemChk = $pdo->prepare('SELECT id FROM item_template WHERE id = ? LIMIT 1');
            $itemChk->execute([$tempId]);
            if ($itemChk->fetchColumn() === false) {
                admin_json_response(['ok' => false, 'message' => "Vật phẩm template #{$tempId} không tồn tại."], 422);
            }

            $rawOpts = $in['options'] ?? [];
            if (is_string($rawOpts)) {
                $decOpts = json_decode($rawOpts, true);
                if (json_last_error() !== JSON_ERROR_NONE || !is_array($decOpts)) {
                    admin_json_response(['ok' => false, 'message' => 'Định dạng JSON options không hợp lệ.'], 422);
                }
                $rawOpts = $decOpts;
            }
            if (!is_array($rawOpts)) {
                $rawOpts = [];
            }

            $cleanOpts = [];
            $optMap = admin_data_load_option_map($pdo);
            foreach ($rawOpts as $o) {
                if (!is_array($o)) {
                    continue;
                }
                $oid = isset($o['id']) ? (int)$o['id'] : (isset($o['option_id']) ? (int)$o['option_id'] : -1);
                if ($oid < 0) {
                    continue;
                }
                if (!array_key_exists($oid, $optMap)) {
                    admin_json_response(['ok' => false, 'message' => "Option ID #{$oid} không tồn tại trong item_option_template."], 422);
                }
                $cleanOpts[] = [
                    'id' => $oid,
                    'param' => (int)($o['param'] ?? 0),
                ];
            }

            $pdo->beginTransaction();
            try {
                if ($id > 0) {
                    $chk = $pdo->prepare('SELECT id FROM item_shop WHERE id = ? LIMIT 1');
                    $chk->execute([$id]);
                    if ($chk->fetchColumn() === false) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy vật phẩm shop #{$id}."], 404);
                    }
                    $up = $pdo->prepare(
                        'UPDATE item_shop SET tab_id = ?, temp_id = ?, is_new = ?, is_sell = ?, type_sell = ?, cost = ?, icon_spec = ? WHERE id = ?'
                    );
                    $up->execute([$tabId, $tempId, $isNew, $isSell, $typeSell, $cost, $iconSpec, $id]);
                    $delOpt = $pdo->prepare('DELETE FROM item_shop_option WHERE item_shop_id = ?');
                    $delOpt->execute([$id]);
                } else {
                    $ins = $pdo->prepare(
                        'INSERT INTO item_shop (tab_id, temp_id, is_new, is_sell, type_sell, cost, icon_spec, create_time) ' .
                        'VALUES (?, ?, ?, ?, ?, ?, ?, NOW())'
                    );
                    $ins->execute([$tabId, $tempId, $isNew, $isSell, $typeSell, $cost, $iconSpec]);
                    $id = (int)$pdo->lastInsertId();
                }

                if (!empty($cleanOpts)) {
                    $insOpt = $pdo->prepare('INSERT INTO item_shop_option (item_shop_id, option_id, param) VALUES (?, ?, ?)');
                    foreach ($cleanOpts as $co) {
                        $insOpt->execute([$id, $co['id'], $co['param']]);
                    }
                }
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'shops', "Lưu item_shop #{$id} (Item #{$tempId}, Tab #{$tabId}, cost={$cost}, type_sell={$typeSell}, opts=" . count($cleanOpts) . ')');
            $reloaded = admin_data_reload_shop($currentUser);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_reloaded' => $reloaded,
                'message' => "Đã lưu vật phẩm bán #{$id} trong Shop." . ($reloaded ? ' Đã reload Shop nóng.' : ''),
            ]);
            return true;
        }

        case 'item_shop_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID vật phẩm shop không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT temp_id, tab_id FROM item_shop WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $row = $chk->fetch(PDO::FETCH_ASSOC);
            if (!$row) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy vật phẩm shop #{$id}."], 404);
            }

            $pdo->beginTransaction();
            try {
                $d1 = $pdo->prepare('DELETE FROM item_shop_option WHERE item_shop_id = ?');
                $d1->execute([$id]);
                $d2 = $pdo->prepare('DELETE FROM item_shop WHERE id = ?');
                $d2->execute([$id]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'shops', "Xóa item_shop #{$id} (Item #{$row['temp_id']}, Tab #{$row['tab_id']})");
            $reloaded = admin_data_reload_shop($currentUser);
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'bridge_reloaded' => $reloaded,
                'message' => "Đã xóa vật phẩm bán #{$id}.",
            ]);
            return true;
        }

        // =================================================================
        // MODULE 13: MAPS (map_template)
        // =================================================================
        case 'maps_list': {
            $q = trim((string)($in['q'] ?? ''));
            $planetStr = trim((string)($in['planet_id'] ?? ''));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(100, (int)($in['per_page'] ?? 30)));
            $offset = ($page - 1) * $perPage;

            $where = [];
            $params = [];
            if ($q !== '') {
                if (admin_data_is_digits($q)) {
                    $where[] = '(id = ? OR NAME LIKE ?)';
                    $params[] = (int)$q;
                    $params[] = '%' . $q . '%';
                } else {
                    $where[] = 'NAME LIKE ?';
                    $params[] = '%' . $q . '%';
                }
            }
            if ($planetStr !== '' && admin_data_is_int_string($planetStr)) {
                $where[] = 'planet_id = ?';
                $params[] = (int)$planetStr;
            }
            $sqlWhere = empty($where) ? '' : ('WHERE ' . implode(' AND ', $where));

            $cntStmt = $pdo->prepare("SELECT COUNT(*) FROM map_template {$sqlWhere}");
            $cntStmt->execute($params);
            $total = (int)$cntStmt->fetchColumn();

            $sql = 'SELECT id, NAME, zones, max_player, type, planet_id, bg_type, tile_id, bg_id, is_map_double, waypoints, mobs, npcs ' .
                "FROM map_template {$sqlWhere} ORDER BY id ASC LIMIT {$perPage} OFFSET {$offset}";
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rawRows = $stmt->fetchAll(PDO::FETCH_ASSOC);

            $rows = [];
            foreach ($rawRows as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'NAME' => (string)$r['NAME'],
                    'zones' => (int)$r['zones'],
                    'max_player' => (int)$r['max_player'],
                    'type' => (int)$r['type'],
                    'planet_id' => (int)$r['planet_id'],
                    'bg_type' => (int)$r['bg_type'],
                    'tile_id' => (int)$r['tile_id'],
                    'bg_id' => (int)$r['bg_id'],
                    'is_map_double' => (int)$r['is_map_double'],
                    'mob_count' => count(admin_data_parse_mobs($r['mobs'])),
                    'npc_count' => count(admin_data_parse_npcs($r['npcs'])),
                    'waypoint_count' => count(admin_data_parse_waypoints($r['waypoints'])),
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
            ]);
            return true;
        }

        case 'map_get': {
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }
            $stmt = $pdo->prepare('SELECT * FROM map_template WHERE id = ? LIMIT 1');
            $stmt->execute([$id]);
            $row = $stmt->fetch(PDO::FETCH_ASSOC);
            if (!$row) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy bản đồ #{$id}."], 404);
            }

            $mobTemplates = [];
            $mobMap = [];
            foreach ($pdo->query('SELECT id, NAME, hp, TYPE FROM mob_template ORDER BY id ASC')->fetchAll(PDO::FETCH_ASSOC) as $m) {
                $mid = (int)$m['id'];
                $item = [
                    'id' => $mid,
                    'NAME' => (string)$m['NAME'],
                    'hp' => (int)$m['hp'],
                    'TYPE' => (int)$m['TYPE'],
                ];
                $mobTemplates[] = $item;
                $mobMap[$mid] = $item;
            }

            $npcTemplates = [];
            $npcMap = [];
            foreach ($pdo->query('SELECT id, NAME, head, body, leg, avatar FROM npc_template ORDER BY id ASC')->fetchAll(PDO::FETCH_ASSOC) as $n) {
                $nid = (int)$n['id'];
                $item = [
                    'id' => $nid,
                    'NAME' => str_replace('<>', ' - ', (string)$n['NAME']),
                    'head' => (int)$n['head'],
                    'body' => (int)$n['body'],
                    'leg' => (int)$n['leg'],
                    'avatar' => $n['avatar'] !== null ? (int)$n['avatar'] : 0,
                ];
                $npcTemplates[] = $item;
                $npcMap[$nid] = $item;
            }

            $mapNames = [];
            $mapsLookup = [];
            foreach ($pdo->query('SELECT id, NAME FROM map_template ORDER BY id ASC')->fetchAll(PDO::FETCH_ASSOC) as $mp) {
                $mpId = (int)$mp['id'];
                $mpName = (string)$mp['NAME'];
                $mapNames[$mpId] = $mpName;
                $mapsLookup[] = ['id' => $mpId, 'NAME' => $mpName];
            }

            $mapObj = [
                'id' => (int)$row['id'],
                'NAME' => (string)$row['NAME'],
                'zones' => (int)$row['zones'],
                'max_player' => (int)$row['max_player'],
                'data' => (string)($row['data'] ?? '[]'),
                'type' => (int)$row['type'],
                'planet_id' => (int)$row['planet_id'],
                'bg_type' => (int)$row['bg_type'],
                'tile_id' => (int)$row['tile_id'],
                'bg_id' => (int)$row['bg_id'],
                'is_map_double' => (int)$row['is_map_double'],
                'waypoints' => (string)($row['waypoints'] ?? '[]'),
                'mobs' => (string)($row['mobs'] ?? '[]'),
                'npcs' => (string)($row['npcs'] ?? '[]'),
                'mobs_parsed' => admin_data_parse_mobs($row['mobs'], $mobMap),
                'npcs_parsed' => admin_data_parse_npcs($row['npcs'], $npcMap),
                'waypoints_parsed' => admin_data_parse_waypoints($row['waypoints'], $mapNames),
            ];

            admin_json_response([
                'ok' => true,
                'map' => $mapObj,
                'mob_templates' => $mobTemplates,
                'npc_templates' => $npcTemplates,
                'maps_lookup' => $mapsLookup,
            ]);
            return true;
        }

        case 'map_render_data': {
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }
            $payload = ['id' => $id];
            foreach (['tile_id', 'bg_id', 'bg_type'] as $optKey) {
                if (isset($in[$optKey]) && trim((string)$in[$optKey]) !== '') {
                    $payload[$optKey] = (int)$in[$optKey];
                }
            }
            if (!function_exists('admin_bridge_call') || !function_exists('admin_bridge_is_ok')) {
                admin_json_response(['ok' => false, 'message' => 'Cần bật Java Live Bridge để tải ảnh Map trực quan.'], 503);
            }
            $br = admin_bridge_call('map_render_data', $payload, 'GET', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response(['ok' => false, 'message' => 'Java Live Bridge đang tắt — không thể tải ảnh Map trực quan.'], 503);
            }
            $resData = is_array($br['data'] ?? null) ? $br['data'] : ['ok' => false, 'message' => 'Java Bridge không phản hồi hợp lệ.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            if ($resData['ok']) {
                $ver = isset($resData['preview_ver']) ? (int)$resData['preview_ver'] : time();
                $resData['preview_url'] = 'map_asset.php?type=preview&id=' . $id . '&w=1080&v=' . $ver;
            }
            admin_json_response($resData, !empty($br['status']) ? (int)$br['status'] : ($resData['ok'] ? 200 : 500));
            return true;
        }

        case 'map_save_bg_items': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            $items = (isset($in['bg_items']) && is_array($in['bg_items'])) ? $in['bg_items'] : [];
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }
            if (!function_exists('admin_bridge_call') || !function_exists('admin_bridge_is_ok')) {
                admin_json_response(['ok' => false, 'message' => 'Cần bật Java Live Bridge để lưu Item BG vào file game.'], 503);
            }
            $br = admin_bridge_call('map_save_bg_items', ['id' => $id, 'bg_items' => $items], 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response(['ok' => false, 'message' => 'Java Live Bridge đang tắt — không thể lưu Item BG.'], 503);
            }
            $resData = is_array($br['data'] ?? null) ? $br['data'] : ['ok' => false, 'message' => 'Bridge phản hồi lỗi.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            if ($resData['ok']) {
                admin_audit_log($actor, 'maps', "Lưu Item BG Map #{$id} (" . (int)($resData['saved_count'] ?? count($items)) . " prop)");
            }
            admin_json_response($resData, !empty($br['status']) ? (int)$br['status'] : ($resData['ok'] ? 200 : 500));
            return true;
        }

        case 'map_save_eff_map': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            $entries = (isset($in['eff_map']) && is_array($in['eff_map'])) ? $in['eff_map'] : [];
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }
            if (!function_exists('admin_bridge_call') || !function_exists('admin_bridge_is_ok')) {
                admin_json_response(['ok' => false, 'message' => 'Cần bật Java Live Bridge để lưu Hiệu Ứng Map.'], 503);
            }
            $br = admin_bridge_call('map_save_eff_map', ['id' => $id, 'eff_map' => $entries], 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response(['ok' => false, 'message' => 'Java Live Bridge đang tắt — không thể lưu Hiệu Ứng Map.'], 503);
            }
            $resData = is_array($br['data'] ?? null) ? $br['data'] : ['ok' => false, 'message' => 'Bridge phản hồi lỗi.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            if ($resData['ok']) {
                admin_audit_log($actor, 'maps', "Lưu Eff Map #{$id} (" . (int)($resData['saved_count'] ?? count($entries)) . " hiệu ứng)");
            }
            admin_json_response($resData, !empty($br['status']) ? (int)$br['status'] : ($resData['ok'] ? 200 : 500));
            return true;
        }

        case 'map_clone_terrain': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $srcId = isset($in['src_id']) ? (int)$in['src_id'] : -1;
            $dstId = isset($in['dst_id']) ? (int)$in['dst_id'] : -1;
            $copyBg = admin_data_parse_bool($in['copy_bg'] ?? true, true);
            $copyEff = admin_data_parse_bool($in['copy_eff'] ?? false, false);
            if ($srcId < 0 || $dstId < 0 || $srcId === $dstId) {
                admin_json_response(['ok' => false, 'message' => 'Map nguồn và Map đích không hợp lệ hoặc trùng nhau.'], 422);
            }
            if (!function_exists('admin_bridge_call') || !function_exists('admin_bridge_is_ok')) {
                admin_json_response(['ok' => false, 'message' => 'Cần bật Java Live Bridge để clone địa hình map.'], 503);
            }
            $br = admin_bridge_call('map_clone_terrain', [
                'src_id' => $srcId,
                'dst_id' => $dstId,
                'copy_bg' => $copyBg,
                'copy_eff' => $copyEff,
            ], 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response(['ok' => false, 'message' => 'Java Live Bridge đang tắt — không thể clone địa hình.'], 503);
            }
            $resData = is_array($br['data'] ?? null) ? $br['data'] : ['ok' => false, 'message' => 'Bridge phản hồi lỗi.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            if ($resData['ok']) {
                admin_audit_log($actor, 'maps', "Clone địa hình Map #{$srcId} -> #{$dstId} (bg=" . ($copyBg ? 1 : 0) . ", eff=" . ($copyEff ? 1 : 0) . ")");
            }
            admin_json_response($resData, !empty($br['status']) ? (int)$br['status'] : ($resData['ok'] ? 200 : 500));
            return true;
        }

        case 'map_hot_reload': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }
            if (!function_exists('admin_bridge_call') || !function_exists('admin_bridge_is_ok')) {
                admin_json_response(['ok' => false, 'message' => 'Cần bật Java Live Bridge để Hot-Reload bản đồ.'], 503);
            }
            $br = admin_bridge_call('map_hot_reload', ['id' => $id], 'POST', $currentUser);
            if (empty($br['reachable'])) {
                admin_json_response(['ok' => false, 'message' => 'Java Live Bridge đang tắt — không thể Hot-Reload bản đồ.'], 503);
            }
            $resData = is_array($br['data'] ?? null) ? $br['data'] : ['ok' => false, 'message' => 'Bridge phản hồi lỗi.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            if ($resData['ok']) {
                admin_audit_log($actor, 'maps', "Hot-Reload RAM Map #{$id}");
            }
            admin_json_response($resData, !empty($br['status']) ? (int)$br['status'] : ($resData['ok'] ? 200 : 500));
            return true;
        }

        case 'map_quick_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            $zones = max(1, min(127, (int)($in['zones'] ?? 1)));
            $maxPlayer = max(1, min(127, (int)($in['max_player'] ?? 15)));
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }

            $chk = $pdo->prepare('SELECT NAME FROM map_template WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $mapName = $chk->fetchColumn();
            if ($mapName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy bản đồ #{$id}."], 404);
            }

            $up = $pdo->prepare('UPDATE map_template SET zones = ?, max_player = ? WHERE id = ?');
            $up->execute([$zones, $maxPlayer, $id]);

            admin_audit_log($actor, 'maps', "Cập nhật nhanh Map #{$id} ({$mapName}): {$zones} khu, {$maxPlayer} người/khu");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'zones' => $zones,
                'max_player' => $maxPlayer,
                'message' => "Đã cập nhật Map #{$id} ({$zones} khu, {$maxPlayer} người/khu).",
            ]);
            return true;
        }

        case 'map_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $m = (isset($in['map']) && is_array($in['map'])) ? $in['map'] : $in;
            $hasIsEdit = array_key_exists('is_edit', $in) || array_key_exists('is_edit', $m);
            $isEdit = admin_data_parse_bool($in['is_edit'] ?? ($m['is_edit'] ?? true), true);

            $id = isset($m['id']) ? (int)$m['id'] : -1;
            $name = admin_data_substr(trim((string)($m['NAME'] ?? $m['name'] ?? '')), 55);
            if ($id < 0 || $name === '') {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập ID (>= 0) và Tên bản đồ hợp lệ.'], 422);
            }

            $chk = $pdo->prepare('SELECT id, data, is_map_double, waypoints, mobs, npcs FROM map_template WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $existingRow = $chk->fetch(PDO::FETCH_ASSOC);
            $exists = is_array($existingRow);

            if ($exists && $hasIsEdit && !$isEdit) {
                admin_json_response(['ok' => false, 'message' => "Map ID #{$id} đã tồn tại!"], 422);
            }

            $zones = max(1, min(127, (int)($m['zones'] ?? 1)));
            $maxPlayer = max(1, min(127, (int)($m['max_player'] ?? 15)));
            $type = (int)($m['type'] ?? 0);
            $planetId = (int)($m['planet_id'] ?? 0);
            $bgType = (int)($m['bg_type'] ?? 0);
            $tileId = max(1, (int)($m['tile_id'] ?? 1));
            $bgId = (int)($m['bg_id'] ?? 0);
            $isDouble = array_key_exists('is_map_double', $m)
                ? (admin_data_parse_bool($m['is_map_double'], false) ? 1 : 0)
                : ($exists ? (int)$existingRow['is_map_double'] : 0);

            // Validate data JSON string (preserve existing map_template.data if omitted on update)
            if (array_key_exists('data', $m)) {
                $dataStr = trim((string)$m['data']);
                if ($dataStr === '') {
                    $dataStr = '[]';
                }
                json_decode($dataStr, true);
                if (json_last_error() !== JSON_ERROR_NONE) {
                    admin_json_response(['ok' => false, 'message' => 'Trường data phải là JSON hợp lệ.'], 422);
                }
            } else {
                $dataStr = $exists ? (string)($existingRow['data'] ?? '[]') : '[]';
            }

            // Encode / validate mobs
            if (isset($m['mobs_parsed']) && is_array($m['mobs_parsed'])) {
                $mobsJson = admin_data_serialize_mobs($m['mobs_parsed']);
            } elseif (isset($m['mobs']) && is_array($m['mobs'])) {
                $mobsJson = admin_data_serialize_mobs($m['mobs']);
            } elseif (array_key_exists('mobs', $m)) {
                $rawMobs = trim((string)$m['mobs']);
                if ($rawMobs === '') {
                    $mobsJson = '[]';
                } else {
                    $decMobs = json_decode($rawMobs, true);
                    if (json_last_error() !== JSON_ERROR_NONE || !is_array($decMobs)) {
                        admin_json_response(['ok' => false, 'message' => 'Trường mobs không phải mảng JSON hợp lệ.'], 422);
                    }
                    $mobsJson = admin_data_serialize_mobs($decMobs);
                }
            } else {
                $mobsJson = $exists ? (string)($existingRow['mobs'] ?? '[]') : '[]';
            }

            // Encode / validate npcs
            if (isset($m['npcs_parsed']) && is_array($m['npcs_parsed'])) {
                $npcsJson = admin_data_serialize_npcs($m['npcs_parsed']);
            } elseif (isset($m['npcs']) && is_array($m['npcs'])) {
                $npcsJson = admin_data_serialize_npcs($m['npcs']);
            } elseif (array_key_exists('npcs', $m)) {
                $rawNpcs = trim((string)$m['npcs']);
                if ($rawNpcs === '') {
                    $npcsJson = '[]';
                } else {
                    $decNpcs = json_decode($rawNpcs, true);
                    if (json_last_error() !== JSON_ERROR_NONE || !is_array($decNpcs)) {
                        admin_json_response(['ok' => false, 'message' => 'Trường npcs không phải mảng JSON hợp lệ.'], 422);
                    }
                    $npcsJson = admin_data_serialize_npcs($decNpcs);
                }
            } else {
                $npcsJson = $exists ? (string)($existingRow['npcs'] ?? '[]') : '[]';
            }

            // Encode / validate waypoints
            if (isset($m['waypoints_parsed']) && is_array($m['waypoints_parsed'])) {
                $waypointsStr = admin_data_serialize_waypoints($m['waypoints_parsed']);
            } elseif (isset($m['waypoints']) && is_array($m['waypoints'])) {
                $waypointsStr = admin_data_serialize_waypoints($m['waypoints']);
            } elseif (array_key_exists('waypoints', $m)) {
                $rawWp = trim((string)$m['waypoints']);
                if ($rawWp === '' || $rawWp === '[]') {
                    $waypointsStr = '[]';
                } else {
                    $normWp = str_replace(['["[', ']"]', '","'], ['[[', ']]', ','], $rawWp);
                    $decWp = json_decode($normWp, true);
                    if (json_last_error() !== JSON_ERROR_NONE || !is_array($decWp)) {
                        $decWp = json_decode($rawWp, true);
                        if (json_last_error() !== JSON_ERROR_NONE || !is_array($decWp)) {
                            admin_json_response(['ok' => false, 'message' => 'Trường waypoints không phải JSON hợp lệ.'], 422);
                        }
                    }
                    $waypointsStr = admin_data_serialize_waypoints($decWp);
                }
            } else {
                $waypointsStr = $exists ? (string)($existingRow['waypoints'] ?? '[]') : '[]';
            }

            if ($exists) {
                $up = $pdo->prepare(
                    'UPDATE map_template SET NAME = ?, zones = ?, max_player = ?, data = ?, type = ?, ' .
                    'planet_id = ?, bg_type = ?, tile_id = ?, bg_id = ?, waypoints = ?, mobs = ?, npcs = ?, is_map_double = ? ' .
                    'WHERE id = ?'
                );
                $up->execute([
                    $name, $zones, $maxPlayer, $dataStr, $type,
                    $planetId, $bgType, $tileId, $bgId, $waypointsStr, $mobsJson, $npcsJson, $isDouble,
                    $id,
                ]);
                admin_audit_log($actor, 'maps', "Cập nhật Map #{$id} ({$name})");
                $msg = "Đã cập nhật bản đồ #{$id} ({$name}).";
            } else {
                $ins = $pdo->prepare(
                    'INSERT INTO map_template (id, NAME, zones, max_player, data, type, planet_id, bg_type, tile_id, bg_id, waypoints, mobs, npcs, is_map_double) ' .
                    'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)'
                );
                $ins->execute([
                    $id, $name, $zones, $maxPlayer, $dataStr, $type,
                    $planetId, $bgType, $tileId, $bgId, $waypointsStr, $mobsJson, $npcsJson, $isDouble,
                ]);
                admin_audit_log($actor, 'maps', "Thêm mới Map #{$id} ({$name})");
                $msg = "Đã thêm mới bản đồ #{$id} ({$name}).";
            }

            $hotReloaded = false;
            if (admin_data_parse_bool($in['hot_reload'] ?? false, false) && function_exists('admin_bridge_call') && function_exists('admin_bridge_is_ok')) {
                $brReload = admin_bridge_call('map_hot_reload', ['id' => $id], 'POST', $currentUser);
                $hotReloaded = admin_bridge_is_ok($brReload);
                if ($hotReloaded) {
                    $msg .= ' (Đã áp dụng nóng vào RAM!)';
                }
            }

            admin_json_response([
                'ok' => true,
                'id' => $id,
                'hot_reloaded' => $hotReloaded,
                'message' => $msg,
            ]);
            return true;
        }

        case 'map_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID bản đồ không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT NAME FROM map_template WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $mapName = $chk->fetchColumn();
            if ($mapName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy bản đồ #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM map_template WHERE id = ?');
            $del->execute([$id]);

            admin_audit_log($actor, 'maps', "Xóa Map #{$id} ({$mapName})");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã xóa bản đồ #{$id} ({$mapName}).",
            ]);
            return true;
        }

        // =================================================================
        // 13B. DANH SÁCH VỊ TRÍ NPC & CHỈNH NÓNG TỌA ĐỘ LIVE
        // =================================================================
        case 'npcs_live_list': {
            $q = trim((string)($_GET['q'] ?? $in['q'] ?? ''));
            $mapIdRaw = trim((string)($_GET['map_id'] ?? $in['map_id'] ?? ''));
            $onlyWarnings = admin_data_parse_bool($_GET['only_warnings'] ?? $in['only_warnings'] ?? false, false);

            $brParams = [];
            if ($q !== '') {
                $brParams['q'] = $q;
            }
            if ($mapIdRaw !== '' && admin_data_is_int_string($mapIdRaw)) {
                $brParams['map_id'] = (int)$mapIdRaw;
            }
            if ($onlyWarnings) {
                $brParams['only_warnings'] = true;
            }

            if (function_exists('admin_bridge_call') && function_exists('admin_bridge_is_ok')) {
                $br = admin_bridge_call('npcs_live_list', $brParams, 'GET', $currentUser);
                if (admin_bridge_is_ok($br) && is_array($br['data'] ?? null)) {
                    $payload = $br['data'];
                    $payload['ok'] = true;
                    $payload['bridge_online'] = true;
                    $payload['source'] = 'live_bridge';
                    admin_json_response($payload);
                    return true;
                }
            }

            // Fallback: đọc từ MySQL map_template + npc_template khi Live Bridge offline
            $npcMap = [];
            try {
                foreach ($pdo->query('SELECT id, NAME FROM npc_template')->fetchAll(PDO::FETCH_ASSOC) as $nt) {
                    $npcMap[(int)$nt['id']] = (string)($nt['NAME'] ?? ('NPC #' . (int)$nt['id']));
                }
            } catch (Throwable $e) {
            }

            $qLower = mb_strtolower($q, 'UTF-8');
            $mapFilter = ($mapIdRaw !== '' && admin_data_is_int_string($mapIdRaw)) ? (int)$mapIdRaw : null;
            $rows = [];
            $mapsLookup = [];
            $warningCount = 0;
            $eventIds = [41, 52, 66, 69, 75, 78, 79, 84];

            $allMaps = $pdo->query('SELECT id, NAME, waypoints, npcs FROM map_template ORDER BY id ASC')->fetchAll(PDO::FETCH_ASSOC);
            foreach ($allMaps as $mr) {
                $mid = (int)$mr['id'];
                $mname = (string)($mr['NAME'] ?? ('Map #' . $mid));
                $mapsLookup[] = ['id' => $mid, 'name' => $mname, 'pxw' => 0, 'pxh' => 0];
                if ($mapFilter !== null && $mid !== $mapFilter) {
                    continue;
                }
                $parsedNpcs = admin_data_parse_npcs((string)($mr['npcs'] ?? '[]'), $npcMap);
                $parsedWps = admin_data_parse_waypoints((string)($mr['waypoints'] ?? '[]'), []);
                foreach ($parsedNpcs as $n) {
                    $tid = (int)($n['npc_id'] ?? -1);
                    $nname = $npcMap[$tid] ?? ('NPC #' . $tid);
                    $cx = (int)($n['x'] ?? 0);
                    $cy = (int)($n['y'] ?? 0);

                    if ($qLower !== '') {
                        $matched = ((string)$tid === $qLower)
                            || ((string)$mid === $qLower)
                            || (mb_stripos($nname, $qLower, 0, 'UTF-8') !== false)
                            || (mb_stripos($mname, $qLower, 0, 'UTF-8') !== false);
                        if (!$matched) {
                            continue;
                        }
                    }

                    $nearestWpName = '';
                    $nearestWpDx = PHP_INT_MAX;
                    foreach ($parsedWps as $wp) {
                        $wminX = (int)($wp['min_x'] ?? $wp['minX'] ?? 0);
                        $wmaxX = (int)($wp['max_x'] ?? $wp['maxX'] ?? 0);
                        $wmaxY = (int)($wp['max_y'] ?? $wp['maxY'] ?? 0);
                        if (abs($cy - $wmaxY) < 120) {
                            $dx = ($cx >= $wminX && $cx <= $wmaxX) ? 0 : min(abs($cx - $wminX), abs($cx - $wmaxX));
                            if ($dx < $nearestWpDx) {
                                $nearestWpDx = $dx;
                                $nearestWpName = (string)($wp['name'] ?? '');
                            }
                        }
                    }
                    $warning = ($nearestWpDx < 75) ? 'BLOCKING_WAYPOINT' : '';
                    if ($warning !== '') {
                        $warningCount++;
                    }
                    if ($onlyWarnings && $warning === '') {
                        continue;
                    }
                    $isEvent = in_array($tid, $eventIds, true) || ($tid === 49 && ($mid === 0 || $mid === 5));
                    $rows[] = [
                        'map_id' => $mid,
                        'map_name' => $mname,
                        'pxw' => 0,
                        'pxh' => 0,
                        'players_in_map' => 0,
                        'temp_id' => $tid,
                        'npc_name' => $nname,
                        'cx' => $cx,
                        'cy' => $cy,
                        'ground_y' => $cy,
                        'nearest_wp_name' => $nearestWpName,
                        'nearest_wp_dx' => $nearestWpDx === PHP_INT_MAX ? -1 : $nearestWpDx,
                        'is_event' => $isEvent,
                        'visible_now' => true,
                        'warning' => $warning,
                    ];
                }
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'maps_lookup' => $mapsLookup,
                'total' => count($rows),
                'warning_count' => $warningCount,
                'bridge_online' => false,
                'source' => 'db_fallback',
                'message' => 'Đang đọc từ Database (Live Bridge đang tắt — bật server để chỉnh nóng RAM).',
            ]);
            return true;
        }

        case 'npc_move_live': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $mapId = isset($in['map_id']) ? (int)$in['map_id'] : -1;
            $tempId = isset($in['temp_id']) ? (int)$in['temp_id'] : -1;
            $newMapId = isset($in['new_map_id']) ? (int)$in['new_map_id'] : $mapId;
            $cx = isset($in['cx']) ? (int)$in['cx'] : -1;
            $cy = isset($in['cy']) ? (int)$in['cy'] : -1;
            $snapGround = admin_data_parse_bool($in['snap_ground'] ?? false, false);
            $persistDb = admin_data_parse_bool($in['persist_db'] ?? true, true);

            if ($mapId < 0 || $tempId < 0 || $newMapId < 0 || $cx < 0 || $cy < 0) {
                admin_json_response(['ok' => false, 'message' => 'Thông số map_id / temp_id / tọa độ không hợp lệ.'], 422);
            }

            $payload = [
                'map_id' => $mapId,
                'temp_id' => $tempId,
                'new_map_id' => $newMapId,
                'cx' => $cx,
                'cy' => $cy,
                'snap_ground' => $snapGround,
                'persist_db' => $persistDb,
            ];

            if (function_exists('admin_bridge_call') && function_exists('admin_bridge_is_ok')) {
                $br = admin_bridge_call('npc_move_live', $payload, 'POST', $currentUser);
                if (admin_bridge_is_ok($br) && is_array($br['data'] ?? null)) {
                    $out = $br['data'];
                    $out['ok'] = true;
                    $out['bridge_online'] = true;
                    $out['message'] = (string)($br['data']['message'] ?? $out['message'] ?? 'Đã dời nóng NPC thành công!');
                    admin_audit_log($actor, 'npcs', "Chỉnh nóng NPC #{$tempId}: Map #{$mapId} -> #{$newMapId} ({$cx}, {$cy})");
                    admin_json_response($out);
                    return true;
                }
                $brStatus = (int)($br['status'] ?? 0);
                if (!empty($br['reachable']) || $brStatus >= 400) {
                    if ($brStatus < 400 || $brStatus > 599) {
                        $brStatus = 502;
                    }
                    $brMsg = (string)($br['data']['message'] ?? 'Live Bridge từ chối dời NPC (đã hủy ghi trực tiếp DB để tránh lệch RAM/DB).');
                    admin_json_response([
                        'ok' => false,
                        'bridge_online' => true,
                        'message' => $brMsg,
                    ], $brStatus);
                }
            }

            // Fallback: cập nhật trực tiếp map_template.npcs trong MySQL (có Transaction)
            $npcMap = [];
            $pdo->beginTransaction();
            try {
                $chk = $pdo->prepare('SELECT npcs FROM map_template WHERE id = ? LIMIT 1 FOR UPDATE');
                $chk->execute([$mapId]);
                $oldRaw = $chk->fetchColumn();
                if ($oldRaw === false) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy Map #{$mapId}."], 404);
                }
                $oldList = admin_data_parse_npcs((string)$oldRaw, $npcMap);
                $found = false;
                if ($newMapId === $mapId) {
                    foreach ($oldList as &$item) {
                        if ((int)($item['npc_id'] ?? -1) === $tempId && !$found) {
                            $item['x'] = $cx;
                            $item['y'] = $cy;
                            $found = true;
                        }
                    }
                    unset($item);
                    if (!$found) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy NPC #{$tempId} trong DB Map #{$mapId}."], 404);
                    }
                    $pdo->prepare('UPDATE map_template SET npcs = ? WHERE id = ?')
                        ->execute([admin_data_serialize_npcs($oldList), $mapId]);
                } else {
                    $filtered = [];
                    foreach ($oldList as $item) {
                        if ((int)($item['npc_id'] ?? -1) === $tempId && !$found) {
                            $found = true;
                            continue;
                        }
                        $filtered[] = $item;
                    }
                    $chkNew = $pdo->prepare('SELECT npcs FROM map_template WHERE id = ? LIMIT 1 FOR UPDATE');
                    $chkNew->execute([$newMapId]);
                    $newRaw = $chkNew->fetchColumn();
                    if ($newRaw === false) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Không tìm thấy Map đích #{$newMapId}."], 404);
                    }
                    $newList = admin_data_parse_npcs((string)$newRaw, $npcMap);
                    $replaced = false;
                    foreach ($newList as &$item) {
                        if ((int)($item['npc_id'] ?? -1) === $tempId && !$replaced) {
                            $item['x'] = $cx;
                            $item['y'] = $cy;
                            $replaced = true;
                        }
                    }
                    unset($item);
                    if (!$replaced) {
                        $newList[] = ['npc_id' => $tempId, 'x' => $cx, 'y' => $cy];
                    }
                    $pdo->prepare('UPDATE map_template SET npcs = ? WHERE id = ?')
                        ->execute([admin_data_serialize_npcs($filtered), $mapId]);
                    $pdo->prepare('UPDATE map_template SET npcs = ? WHERE id = ?')
                        ->execute([admin_data_serialize_npcs($newList), $newMapId]);
                }
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'npcs', "Cập nhật DB NPC #{$tempId}: Map #{$mapId} -> #{$newMapId} ({$cx}, {$cy}) [bridge offline]");
            admin_json_response([
                'ok' => true,
                'bridge_online' => false,
                'map_id' => $newMapId,
                'temp_id' => $tempId,
                'cx' => $cx,
                'cy' => $cy,
                'ground_y' => $cy,
                'players_refreshed' => 0,
                'persisted_db' => true,
                'message' => "Đã lưu DB NPC #{$tempId} tại Map #{$newMapId} ({$cx}, {$cy}). Live Bridge đang tắt nên RAM sẽ cập nhật khi khởi động lại server.",
            ]);
            return true;
        }

        // =================================================================
        // MODULE 14: ITEMS, PART, HEAD AVATAR, HEAD 2 FRAMES
        // =================================================================
        case 'items_list': {
            $q = trim((string)($in['q'] ?? ''));
            $typeStr = trim((string)($in['type'] ?? ''));
            $genderStr = trim((string)($in['gender'] ?? ''));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(100, (int)($in['per_page'] ?? 30)));
            $offset = ($page - 1) * $perPage;

            $where = [];
            $params = [];
            if ($q !== '') {
                if (admin_data_is_digits($q)) {
                    $num = (int)$q;
                    $where[] = '(id = ? OR icon_id = ? OR NAME LIKE ?)';
                    $params[] = $num;
                    $params[] = $num;
                    $params[] = '%' . $q . '%';
                } else {
                    $where[] = '(NAME LIKE ? OR description LIKE ?)';
                    $params[] = '%' . $q . '%';
                    $params[] = '%' . $q . '%';
                }
            }
            if ($typeStr !== '' && admin_data_is_int_string($typeStr)) {
                $where[] = 'TYPE = ?';
                $params[] = (int)$typeStr;
            }
            if ($genderStr !== '' && admin_data_is_int_string($genderStr)) {
                $where[] = 'gender = ?';
                $params[] = (int)$genderStr;
            }
            $sqlWhere = empty($where) ? '' : ('WHERE ' . implode(' AND ', $where));

            $cntStmt = $pdo->prepare("SELECT COUNT(*) FROM item_template {$sqlWhere}");
            $cntStmt->execute($params);
            $total = (int)$cntStmt->fetchColumn();

            $nextId = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM item_template')->fetchColumn();

            $sql = 'SELECT id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, head, body, leg ' .
                "FROM item_template {$sqlWhere} ORDER BY id DESC LIMIT {$perPage} OFFSET {$offset}";
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rawRows = $stmt->fetchAll(PDO::FETCH_ASSOC);

            $rows = [];
            foreach ($rawRows as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'TYPE' => (int)$r['TYPE'],
                    'gender' => (int)$r['gender'],
                    'NAME' => (string)$r['NAME'],
                    'description' => (string)($r['description'] ?? ''),
                    'level' => (int)$r['level'],
                    'icon_id' => (int)$r['icon_id'],
                    'part' => (int)$r['part'],
                    'is_up_to_up' => (int)$r['is_up_to_up'],
                    'power_require' => (int)$r['power_require'],
                    'gold' => (int)$r['gold'],
                    'gem' => (int)$r['gem'],
                    'head' => (int)$r['head'],
                    'body' => (int)$r['body'],
                    'leg' => (int)$r['leg'],
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
                'next_id' => $nextId,
            ]);
            return true;
        }

        case 'item_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $it = (isset($in['item']) && is_array($in['item'])) ? $in['item'] : $in;
            $hasIsEdit = array_key_exists('is_edit', $in) || array_key_exists('is_edit', $it);
            $isEdit = admin_data_parse_bool($in['is_edit'] ?? ($it['is_edit'] ?? true), true);

            $id = isset($it['id']) && $it['id'] !== '' ? (int)$it['id'] : -1;
            if ($id < 0) {
                $id = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM item_template')->fetchColumn();
            }
            if ($id > 32767) {
                admin_json_response(['ok' => false, 'message' => "Item ID #{$id} vượt quá giới hạn short (tối đa 32767)."], 422);
            }
            $name = admin_data_substr(trim((string)($it['NAME'] ?? $it['name'] ?? '')), 255);
            if ($name === '') {
                admin_json_response(['ok' => false, 'message' => 'Tên vật phẩm không được để trống.'], 422);
            }

            $type = (int)($it['TYPE'] ?? $it['type'] ?? 0);
            $gender = (int)($it['gender'] ?? 3);
            $desc = admin_data_substr(trim((string)($it['description'] ?? '')), 75);
            $level = (int)($it['level'] ?? 0);
            $iconId = (int)($it['icon_id'] ?? 0);
            $part = (int)($it['part'] ?? -1);
            $upToUp = admin_data_parse_bool($it['is_up_to_up'] ?? 0, false) ? 1 : 0;
            $powerReq = (int)($it['power_require'] ?? 0);
            $gold = (int)($it['gold'] ?? 0);
            $gem = (int)($it['gem'] ?? 0);
            $head = (int)($it['head'] ?? -1);
            $body = (int)($it['body'] ?? -1);
            $leg = (int)($it['leg'] ?? -1);

            $chk = $pdo->prepare('SELECT COUNT(*) FROM item_template WHERE id = ?');
            $chk->execute([$id]);
            $exists = ((int)$chk->fetchColumn()) > 0;

            if ($exists) {
                if ($hasIsEdit && !$isEdit) {
                    admin_json_response(['ok' => false, 'message' => "Item ID #{$id} đã tồn tại, hãy chọn ID khác."], 422);
                }
                $up = $pdo->prepare(
                    'UPDATE item_template SET TYPE = ?, gender = ?, NAME = ?, description = ?, level = ?, icon_id = ?, ' .
                    'part = ?, is_up_to_up = ?, power_require = ?, gold = ?, gem = ?, head = ?, body = ?, leg = ? WHERE id = ?'
                );
                $up->execute([
                    $type, $gender, $name, $desc, $level, $iconId,
                    $part, $upToUp, $powerReq, $gold, $gem, $head, $body, $leg, $id,
                ]);
                admin_audit_log($actor, 'items', "Cập nhật Item #{$id} ({$name})");
                $msg = "Đã cập nhật vật phẩm #{$id} ({$name}).";
            } else {
                $ins = $pdo->prepare(
                    'INSERT INTO item_template (id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, head, body, leg) ' .
                    'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)'
                );
                $ins->execute([
                    $id, $type, $gender, $name, $desc, $level, $iconId,
                    $part, $upToUp, $powerReq, $gold, $gem, $head, $body, $leg,
                ]);
                admin_audit_log($actor, 'items', "Thêm mới Item #{$id} ({$name})");
                $msg = "Đã thêm mới vật phẩm #{$id} ({$name}).";
            }

            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => $msg,
            ]);
            return true;
        }

        case 'item_batch_create': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $startId = isset($in['start_id']) && $in['start_id'] !== '' ? (int)$in['start_id'] : -1;
            if ($startId < 0) {
                $startId = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM item_template')->fetchColumn();
            }
            $count = max(1, min(100, (int)($in['count'] ?? 5)));
            if ($startId > 32767 || ($startId + $count - 1) > 32767) {
                admin_json_response(['ok' => false, 'message' => "Dải Item ID ({$startId}.." . ($startId + $count - 1) . ") vượt quá giới hạn short (tối đa 32767)."], 422);
            }
            $prefix = trim((string)($in['name_prefix'] ?? 'Vật phẩm mới'));
            if ($prefix === '') {
                $prefix = 'Vật phẩm mới';
            }
            $type = (int)($in['TYPE'] ?? $in['type'] ?? 27);
            $gender = (int)($in['gender'] ?? 3);
            $iconStart = (int)($in['icon_start'] ?? $in['start_icon_id'] ?? 0);
            $autoIncIcon = array_key_exists('auto_inc_icon', $in)
                ? admin_data_parse_bool($in['auto_inc_icon'], false)
                : ($iconStart > 0);
            $partStart = (int)($in['part_start'] ?? -1);
            $autoIncPart = array_key_exists('auto_inc_part', $in)
                ? admin_data_parse_bool($in['auto_inc_part'], false)
                : ($partStart >= 0);
            $desc = admin_data_substr(trim((string)($in['description'] ?? '')), 75);
            $level = (int)($in['level'] ?? 0);
            $upToUp = admin_data_parse_bool($in['is_up_to_up'] ?? 1, true) ? 1 : 0;

            $created = 0;
            $skipped = 0;
            $createdIds = [];

            $pdo->beginTransaction();
            try {
                $chk = $pdo->prepare('SELECT COUNT(*) FROM item_template WHERE id = ?');
                $ins = $pdo->prepare(
                    'INSERT INTO item_template (id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, head, body, leg) ' .
                    'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 0, 0, -1, -1, -1)'
                );
                for ($i = 0; $i < $count; $i++) {
                    $curId = $startId + $i;
                    $chk->execute([$curId]);
                    if (((int)$chk->fetchColumn()) > 0) {
                        $skipped++;
                        continue;
                    }
                    $curIcon = $autoIncIcon ? ($iconStart + $i) : $iconStart;
                    $curPart = ($partStart >= 0 && $autoIncPart) ? ($partStart + $i) : $partStart;
                    $itemName = admin_data_substr($prefix . ' ' . ($i + 1), 255);
                    $ins->execute([$curId, $type, $gender, $itemName, $desc, $level, $curIcon, $curPart, $upToUp]);
                    $created++;
                    $createdIds[] = $curId;
                }
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'items', "Tạo hàng loạt {$created} vật phẩm từ ID #{$startId} (bỏ qua {$skipped})");
            admin_json_response([
                'ok' => true,
                'created' => $created,
                'skipped' => $skipped,
                'start_id' => $startId,
                'created_ids' => $createdIds,
                'message' => "Đã tạo thành công {$created} vật phẩm mới từ ID #{$startId}" . ($skipped > 0 ? " (bỏ qua {$skipped} ID đã tồn tại)." : '.'),
            ]);
            return true;
        }

        case 'item_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID vật phẩm không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT NAME FROM item_template WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $itemName = $chk->fetchColumn();
            if ($itemName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy vật phẩm #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM item_template WHERE id = ?');
            $del->execute([$id]);

            admin_audit_log($actor, 'items', "Xóa Item #{$id} ({$itemName})");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã xóa vật phẩm #{$id} ({$itemName}).",
            ]);
            return true;
        }

        case 'parts_list': {
            $q = trim((string)($in['q'] ?? ''));
            $typeStr = trim((string)($in['type'] ?? ''));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(100, (int)($in['per_page'] ?? 30)));
            $offset = ($page - 1) * $perPage;

            $where = [];
            $params = [];
            if ($q !== '') {
                if (admin_data_is_digits($q)) {
                    $where[] = '(id = ? OR DATA LIKE ?)';
                    $params[] = (int)$q;
                    $params[] = '%' . $q . '%';
                } else {
                    $where[] = 'DATA LIKE ?';
                    $params[] = '%' . $q . '%';
                }
            }
            if ($typeStr !== '' && admin_data_is_int_string($typeStr)) {
                $where[] = 'TYPE = ?';
                $params[] = (int)$typeStr;
            }
            $sqlWhere = empty($where) ? '' : ('WHERE ' . implode(' AND ', $where));

            $cntStmt = $pdo->prepare("SELECT COUNT(*) FROM part {$sqlWhere}");
            $cntStmt->execute($params);
            $total = (int)$cntStmt->fetchColumn();

            $nextId = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM part')->fetchColumn();

            $stmt = $pdo->prepare("SELECT id, TYPE, DATA FROM part {$sqlWhere} ORDER BY id DESC LIMIT {$perPage} OFFSET {$offset}");
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'TYPE' => (int)$r['TYPE'],
                    'DATA' => (string)$r['DATA'],
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
                'next_id' => $nextId,
            ]);
            return true;
        }

        case 'part_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) && $in['id'] !== '' ? (int)$in['id'] : -1;
            if ($id < 0) {
                $id = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM part')->fetchColumn();
            }
            $type = (int)($in['TYPE'] ?? $in['type'] ?? 0);
            $rawData = $in['DATA'] ?? $in['data'] ?? '[]';
            if (is_array($rawData)) {
                $dataStr = json_encode($rawData, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
            } else {
                $dataStr = trim((string)$rawData);
                json_decode($dataStr, true);
                if ($dataStr === '' || json_last_error() !== JSON_ERROR_NONE) {
                    admin_json_response(['ok' => false, 'message' => 'Chuỗi JSON DATA của Part không hợp lệ.'], 422);
                }
            }
            $hasIsEdit = array_key_exists('is_edit', $in);
            $isEdit = admin_data_parse_bool($in['is_edit'] ?? true, true);

            $chk = $pdo->prepare('SELECT COUNT(*) FROM part WHERE id = ?');
            $chk->execute([$id]);
            $exists = ((int)$chk->fetchColumn()) > 0;

            if ($exists) {
                if ($hasIsEdit && !$isEdit) {
                    admin_json_response(['ok' => false, 'message' => "Part ID #{$id} đã tồn tại."], 422);
                }
                $up = $pdo->prepare('UPDATE part SET TYPE = ?, DATA = ? WHERE id = ? LIMIT 1');
                $up->execute([$type, $dataStr, $id]);
            } else {
                $ins = $pdo->prepare('INSERT INTO part (id, TYPE, DATA) VALUES (?, ?, ?)');
                $ins->execute([$id, $type, $dataStr]);
            }

            admin_audit_log($actor, 'items', "Lưu Part #{$id} (TYPE={$type})");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã lưu Part #{$id}.",
            ]);
            return true;
        }

        case 'part_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Part không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT COUNT(*) FROM part WHERE id = ?');
            $chk->execute([$id]);
            if (((int)$chk->fetchColumn()) === 0) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Part #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM part WHERE id = ?');
            $del->execute([$id]);

            admin_audit_log($actor, 'items', "Xóa Part #{$id}");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã xóa Part #{$id}.",
            ]);
            return true;
        }

        case 'heads_list': {
            $q = trim((string)($in['q'] ?? ''));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(200, (int)($in['per_page'] ?? 50)));
            $offset = ($page - 1) * $perPage;

            $where = '';
            $params = [];
            if ($q !== '' && admin_data_is_digits($q)) {
                $num = (int)$q;
                $where = 'WHERE head_id = ? OR avatar_id = ?';
                $params = [$num, $num];
            }

            $cntStmt = $pdo->prepare("SELECT COUNT(*) FROM head_avatar {$where}");
            $cntStmt->execute($params);
            $total = (int)$cntStmt->fetchColumn();

            $stmt = $pdo->prepare("SELECT head_id, avatar_id FROM head_avatar {$where} ORDER BY head_id DESC LIMIT {$perPage} OFFSET {$offset}");
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                $rows[] = [
                    'head_id' => (int)$r['head_id'],
                    'avatar_id' => (int)$r['avatar_id'],
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
            ]);
            return true;
        }

        case 'head_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $headId = isset($in['head_id']) ? (int)$in['head_id'] : -1;
            $avatarId = isset($in['avatar_id']) ? (int)$in['avatar_id'] : -1;
            if ($headId < 0 || $avatarId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Head ID và Avatar Icon ID phải >= 0.'], 422);
            }

            $chk = $pdo->prepare('SELECT COUNT(*) FROM head_avatar WHERE head_id = ?');
            $chk->execute([$headId]);
            if (((int)$chk->fetchColumn()) > 0) {
                $up = $pdo->prepare('UPDATE head_avatar SET avatar_id = ? WHERE head_id = ?');
                $up->execute([$avatarId, $headId]);
            } else {
                $ins = $pdo->prepare('INSERT INTO head_avatar (head_id, avatar_id) VALUES (?, ?)');
                $ins->execute([$headId, $avatarId]);
            }

            admin_audit_log($actor, 'items', "Lưu Head Avatar (head_id={$headId} -> avatar_id={$avatarId})");
            admin_json_response([
                'ok' => true,
                'head_id' => $headId,
                'avatar_id' => $avatarId,
                'message' => "Đã lưu liên kết Head #{$headId} -> Icon #{$avatarId}.",
            ]);
            return true;
        }

        case 'head_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $headId = isset($in['head_id']) ? (int)$in['head_id'] : -1;
            if ($headId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Head ID không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT COUNT(*) FROM head_avatar WHERE head_id = ?');
            $chk->execute([$headId]);
            if (((int)$chk->fetchColumn()) === 0) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Head Avatar #{$headId}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM head_avatar WHERE head_id = ?');
            $del->execute([$headId]);

            admin_audit_log($actor, 'items', "Xóa Head Avatar #{$headId}");
            admin_json_response([
                'ok' => true,
                'head_id' => $headId,
                'message' => "Đã xóa Head Avatar #{$headId}.",
            ]);
            return true;
        }

        case 'head_frames_list': {
            $q = trim((string)($in['q'] ?? ''));
            $where = '';
            $params = [];
            if ($q !== '') {
                if (admin_data_is_digits($q)) {
                    $where = 'WHERE id = ? OR data LIKE ?';
                    $params = [(int)$q, '%' . $q . '%'];
                } else {
                    $where = 'WHERE data LIKE ?';
                    $params = ['%' . $q . '%'];
                }
            }
            $nextId = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM array_head_2_frames')->fetchColumn();
            $stmt = $pdo->prepare("SELECT id, data FROM array_head_2_frames {$where} ORDER BY id DESC LIMIT 300");
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll(PDO::FETCH_ASSOC) as $r) {
                $rows[] = [
                    'id' => (int)$r['id'],
                    'data' => (string)$r['data'],
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => count($rows),
                'next_id' => $nextId,
            ]);
            return true;
        }

        case 'head_frame_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) && $in['id'] !== '' ? (int)$in['id'] : -1;
            if ($id < 0) {
                $id = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM array_head_2_frames')->fetchColumn();
            }
            $rawData = $in['data'] ?? '[]';
            if (is_array($rawData)) {
                $dataStr = json_encode($rawData, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
            } else {
                $dataStr = trim((string)$rawData);
                json_decode($dataStr, true);
                if ($dataStr === '' || json_last_error() !== JSON_ERROR_NONE) {
                    admin_json_response(['ok' => false, 'message' => 'Chuỗi JSON data của Head 2 Frames không hợp lệ.'], 422);
                }
            }

            $chk = $pdo->prepare('SELECT COUNT(*) FROM array_head_2_frames WHERE id = ?');
            $chk->execute([$id]);
            if (((int)$chk->fetchColumn()) > 0) {
                $up = $pdo->prepare('UPDATE array_head_2_frames SET data = ? WHERE id = ?');
                $up->execute([$dataStr, $id]);
            } else {
                $ins = $pdo->prepare('INSERT INTO array_head_2_frames (id, data) VALUES (?, ?)');
                $ins->execute([$id, $dataStr]);
            }

            admin_audit_log($actor, 'items', "Lưu Head 2 Frames #{$id}");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã lưu Head 2 Frames #{$id}.",
            ]);
            return true;
        }

        case 'head_frame_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Head 2 Frames không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT COUNT(*) FROM array_head_2_frames WHERE id = ?');
            $chk->execute([$id]);
            if (((int)$chk->fetchColumn()) === 0) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy Head 2 Frames #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM array_head_2_frames WHERE id = ?');
            $del->execute([$id]);

            admin_audit_log($actor, 'items', "Xóa Head 2 Frames #{$id}");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã xóa Head 2 Frames #{$id}.",
            ]);
            return true;
        }

        // =================================================================
        // MODULE 15: RADAR COLLECTIBLES (radar)
        // =================================================================
        case 'radars_list': {
            $q = trim((string)($in['q'] ?? ''));
            $page = max(1, (int)($in['page'] ?? 1));
            $perPage = max(10, min(200, (int)($in['per_page'] ?? 50)));
            $offset = ($page - 1) * $perPage;

            $where = '';
            $params = [];
            if ($q !== '') {
                if (admin_data_is_digits($q)) {
                    $num = (int)$q;
                    $where = 'WHERE r.id = ? OR r.iconId = ? OR r.name LIKE ? OR it.NAME LIKE ?';
                    $params = [$num, $num, '%' . $q . '%', '%' . $q . '%'];
                } else {
                    $where = 'WHERE r.name LIKE ? OR r.info LIKE ? OR it.NAME LIKE ? OR m.NAME LIKE ?';
                    $like = '%' . $q . '%';
                    $params = [$like, $like, $like, $like];
                }
            }

            $cntStmt = $pdo->prepare(
                'SELECT COUNT(*) FROM radar r ' .
                'LEFT JOIN mob_template m ON m.id = r.mob_id ' .
                "LEFT JOIN item_template it ON it.id = r.id {$where}"
            );
            $cntStmt->execute($params);
            $total = (int)$cntStmt->fetchColumn();

            $nextId = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM radar')->fetchColumn();
            $optMap = admin_data_load_option_map($pdo);

            $sql = 'SELECT r.id, r.iconId, r.rank, r.max, r.type, r.mob_id, r.body, r.name, r.info, r.options, ' .
                'r.`require`, r.require_level, r.aura_id, ' .
                'm.NAME AS mob_name, it.NAME AS item_name, it.icon_id AS item_icon_id ' .
                'FROM radar r ' .
                'LEFT JOIN mob_template m ON m.id = r.mob_id ' .
                'LEFT JOIN item_template it ON it.id = r.id ' .
                "{$where} ORDER BY r.id ASC LIMIT {$perPage} OFFSET {$offset}";
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rawRows = $stmt->fetchAll(PDO::FETCH_ASSOC);

            $rows = [];
            foreach ($rawRows as $r) {
                $bodyArr = json_decode((string)($r['body'] ?? '[]'), true);
                $firstBody = (is_array($bodyArr) && isset($bodyArr[0]) && is_array($bodyArr[0])) ? $bodyArr[0] : [];
                $bodyParsed = [
                    'head' => (int)($firstBody['head'] ?? -1),
                    'body' => (int)($firstBody['body'] ?? -1),
                    'leg' => (int)($firstBody['leg'] ?? -1),
                    'bag' => (int)($firstBody['bag'] ?? -1),
                ];

                $rawOpts = json_decode((string)($r['options'] ?? '[]'), true);
                $optionsParsed = admin_data_enrich_options($optMap, is_array($rawOpts) ? $rawOpts : [], true);
                $iconId = $r['iconId'] !== null ? (int)$r['iconId'] : ($r['item_icon_id'] !== null ? (int)$r['item_icon_id'] : 0);

                $rows[] = [
                    'id' => (int)$r['id'],
                    'iconId' => $iconId,
                    'icon_id' => $iconId,
                    'rank' => (int)($r['rank'] ?? 0),
                    'max' => (int)($r['max'] ?? 60),
                    'type' => (int)($r['type'] ?? 0),
                    'mob_id' => (int)($r['mob_id'] ?? -1),
                    'mob_name' => $r['mob_name'] !== null ? (string)$r['mob_name'] : '',
                    'item_name' => $r['item_name'] !== null ? (string)$r['item_name'] : '',
                    'body' => (string)($r['body'] ?? '[]'),
                    'body_parsed' => $bodyParsed,
                    'name' => (string)($r['name'] ?? ''),
                    'info' => (string)($r['info'] ?? ''),
                    'options' => (string)($r['options'] ?? '[]'),
                    'options_parsed' => $optionsParsed,
                    'require' => (int)($r['require'] ?? -1),
                    'require_level' => (int)($r['require_level'] ?? 0),
                    'aura_id' => (int)($r['aura_id'] ?? -1),
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => $total,
                'page' => $page,
                'per_page' => $perPage,
                'next_id' => $nextId,
            ]);
            return true;
        }

        case 'radar_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $rd = (isset($in['radar']) && is_array($in['radar'])) ? $in['radar'] : $in;
            $hasIsEdit = array_key_exists('is_edit', $in) || array_key_exists('is_edit', $rd);
            $isEdit = admin_data_parse_bool($in['is_edit'] ?? ($rd['is_edit'] ?? true), true);

            $id = isset($rd['id']) && $rd['id'] !== '' ? (int)$rd['id'] : -1;
            if ($id < 0) {
                $id = (int)$pdo->query('SELECT COALESCE(MAX(id), 0) + 1 FROM radar')->fetchColumn();
            }
            $name = admin_data_substr(trim((string)($rd['name'] ?? '')), 500);
            if ($name === '') {
                admin_json_response(['ok' => false, 'message' => 'Tên thẻ Radar không được để trống.'], 422);
            }

            $iconId = (int)($rd['iconId'] ?? $rd['icon_id'] ?? 0);
            $rank = max(0, min(6, (int)($rd['rank'] ?? 0)));
            $max = max(1, min(127, (int)($rd['max'] ?? 60)));
            $type = (int)($rd['type'] ?? 0);
            $mobId = (int)($rd['mob_id'] ?? -1);
            $info = admin_data_substr(trim((string)($rd['info'] ?? '')), 2000);
            $require = (int)($rd['require'] ?? -1);
            $reqLevel = (int)($rd['require_level'] ?? 0);
            $auraId = (int)($rd['aura_id'] ?? -1);

            // Body JSON encoding
            if (isset($rd['body_parsed']) && is_array($rd['body_parsed'])) {
                $bp = $rd['body_parsed'];
                $h = (int)($bp['head'] ?? -1);
                $b = (int)($bp['body'] ?? -1);
                $l = (int)($bp['leg'] ?? -1);
                $bag = (int)($bp['bag'] ?? -1);
                if ($type === 1 || $h >= 0 || $b >= 0 || $l >= 0 || $bag >= 0) {
                    $bodyJson = json_encode([['head' => $h, 'body' => $b, 'leg' => $l, 'bag' => $bag]], JSON_UNESCAPED_SLASHES);
                } else {
                    $bodyJson = '[]';
                }
            } elseif (isset($rd['head']) || isset($rd['leg']) || isset($rd['bag'])) {
                $h = (int)($rd['head'] ?? -1);
                $b = is_numeric($rd['body'] ?? null) ? (int)$rd['body'] : -1;
                $l = (int)($rd['leg'] ?? -1);
                $bag = (int)($rd['bag'] ?? -1);
                if ($type === 1 || $h >= 0 || $b >= 0 || $l >= 0 || $bag >= 0) {
                    $bodyJson = json_encode([['head' => $h, 'body' => $b, 'leg' => $l, 'bag' => $bag]], JSON_UNESCAPED_SLASHES);
                } else {
                    $bodyJson = '[]';
                }
            } elseif (isset($rd['body']) && is_string($rd['body']) && trim($rd['body']) !== '') {
                $bodyStr = trim($rd['body']);
                $decBody = json_decode($bodyStr, true);
                if (json_last_error() !== JSON_ERROR_NONE || !is_array($decBody)) {
                    admin_json_response(['ok' => false, 'message' => 'Trường body của Radar không phải JSON hợp lệ.'], 422);
                }
                $bodyJson = json_encode($decBody, JSON_UNESCAPED_SLASHES);
            } else {
                $bodyJson = '[]';
            }

            // Options JSON encoding
            $rawOpts = $rd['options_parsed'] ?? ($rd['options'] ?? []);
            if (is_string($rawOpts)) {
                $decOpts = json_decode($rawOpts, true);
                if (json_last_error() !== JSON_ERROR_NONE || !is_array($decOpts)) {
                    admin_json_response(['ok' => false, 'message' => 'Trường options của Radar không phải JSON hợp lệ.'], 422);
                }
                $rawOpts = $decOpts;
            }
            if (!is_array($rawOpts)) {
                $rawOpts = [];
            }

            $cleanOpts = [];
            foreach ($rawOpts as $o) {
                if (!is_array($o)) {
                    continue;
                }
                $oid = isset($o['id']) ? (int)$o['id'] : (isset($o['option_id']) ? (int)$o['option_id'] : -1);
                if ($oid < 0) {
                    continue;
                }
                $cleanOpts[] = [
                    'id' => $oid,
                    'param' => (int)($o['param'] ?? 0),
                    'activeCard' => (int)($o['activeCard'] ?? $o['active_card'] ?? 0),
                ];
            }
            $optJson = json_encode($cleanOpts, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

            $chk = $pdo->prepare('SELECT COUNT(*) FROM radar WHERE id = ?');
            $chk->execute([$id]);
            $exists = ((int)$chk->fetchColumn()) > 0;

            if ($exists) {
                if ($hasIsEdit && !$isEdit) {
                    admin_json_response(['ok' => false, 'message' => "Radar ID #{$id} đã tồn tại."], 422);
                }
                $up = $pdo->prepare(
                    'UPDATE radar SET iconId = ?, rank = ?, max = ?, type = ?, mob_id = ?, body = ?, name = ?, ' .
                    'info = ?, options = ?, `require` = ?, require_level = ?, aura_id = ? WHERE id = ? LIMIT 1'
                );
                $up->execute([
                    $iconId, $rank, $max, $type, $mobId, $bodyJson, $name,
                    $info, $optJson, $require, $reqLevel, $auraId, $id,
                ]);
                admin_audit_log($actor, 'radars', "Cập nhật Thẻ Radar #{$id} ({$name})");
                $msg = "Đã cập nhật thẻ Radar #{$id} ({$name}).";
            } else {
                $ins = $pdo->prepare(
                    'INSERT INTO radar (id, iconId, rank, max, type, mob_id, body, name, info, options, `require`, require_level, aura_id) ' .
                    'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)'
                );
                $ins->execute([
                    $id, $iconId, $rank, $max, $type, $mobId, $bodyJson, $name,
                    $info, $optJson, $require, $reqLevel, $auraId,
                ]);
                admin_audit_log($actor, 'radars', "Thêm mới Thẻ Radar #{$id} ({$name})");
                $msg = "Đã thêm mới thẻ Radar #{$id} ({$name}).";
            }

            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => $msg,
            ]);
            return true;
        }

        case 'radar_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = isset($in['id']) ? (int)$in['id'] : -1;
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID Radar không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT name FROM radar WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $rName = $chk->fetchColumn();
            if ($rName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy thẻ Radar #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM radar WHERE id = ?');
            $del->execute([$id]);

            admin_audit_log($actor, 'radars', "Xóa Thẻ Radar #{$id} ({$rName})");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã xóa thẻ Radar #{$id} ({$rName}).",
            ]);
            return true;
        }

        default:
            return false;
    }
}
