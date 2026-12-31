<?php
if (!defined('APP_INIT')) {
    define('APP_INIT', true);
}
require_once __DIR__ . '/_guard.php';
require_once dirname(__DIR__) . '/includes/events_live.php';
if (is_file(__DIR__ . '/api_ops.php')) {
    require_once __DIR__ . '/api_ops.php';
}
if (is_file(__DIR__ . '/api_data.php')) {
    require_once __DIR__ . '/api_data.php';
}

admin_require_api($currentUser);

if (!$pdo) {
    admin_json_response(['ok' => false, 'message' => 'Không thể kết nối cơ sở dữ liệu ' . DB_NAME . '.'], 500);
}

$method = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
if ($method === 'GET' && session_status() === PHP_SESSION_ACTIVE) {
    session_write_close();
}
$action = trim((string)($_GET['action'] ?? $_POST['action'] ?? ''));
$in = [];
if ($method === 'POST') {
    $rawBody = file_get_contents('php://input');
    $decodedBody = is_string($rawBody) && trim($rawBody) !== '' ? json_decode($rawBody, true) : null;
    $in = is_array($decodedBody) ? $decodedBody : $_POST;
    if ($action === '' && isset($in['action'])) {
        $action = trim((string)$in['action']);
    }
} else {
    $in = $_GET;
}

$actor = (string)$currentUser['username'];

function admin_enrich_giftcode_items(PDO $pdo, array $rawItems): array
{
    $itemIds = [];
    $optIds = [];
    foreach ($rawItems as $it) {
        if (!is_array($it)) {
            continue;
        }
        $iid = isset($it['id']) ? (int)$it['id'] : -1;
        if ($iid >= 0) {
            $itemIds[$iid] = true;
        }
        if (!empty($it['options']) && is_array($it['options'])) {
            foreach ($it['options'] as $o) {
                if (is_array($o) && isset($o['id']) && (int)$o['id'] >= 0) {
                    $optIds[(int)$o['id']] = true;
                }
            }
        }
    }

    $itemMeta = [];
    if (!empty($itemIds)) {
        $inIds = implode(',', array_map('intval', array_keys($itemIds)));
        foreach ($pdo->query("SELECT id, NAME, icon_id FROM item_template WHERE id IN ($inIds)")->fetchAll() as $row) {
            $itemMeta[(int)$row['id']] = [
                'name' => (string)$row['NAME'],
                'icon_id' => (int)$row['icon_id'],
            ];
        }
    }

    $optMeta = [];
    if (!empty($optIds)) {
        $inOids = implode(',', array_map('intval', array_keys($optIds)));
        foreach ($pdo->query("SELECT id, NAME FROM item_option_template WHERE id IN ($inOids)")->fetchAll() as $row) {
            $optMeta[(int)$row['id']] = (string)$row['NAME'];
        }
    }

    $out = [];
    foreach ($rawItems as $it) {
        if (!is_array($it)) {
            continue;
        }
        $iid = isset($it['id']) ? (int)$it['id'] : -99;
        if ($iid < -3) {
            continue;
        }
        $qty = max(1, (int)($it['quantity'] ?? 1));
        if ($iid === -1) {
            $out[] = ['id' => -1, 'name' => 'Vàng', 'exists' => true, 'icon_id' => 930, 'quantity' => $qty, 'options' => []];
            continue;
        }
        if ($iid === -2) {
            $out[] = ['id' => -2, 'name' => 'Ngọc Xanh', 'exists' => true, 'icon_id' => 932, 'quantity' => $qty, 'options' => []];
            continue;
        }
        if ($iid === -3) {
            $out[] = ['id' => -3, 'name' => 'Hồng Ngọc', 'exists' => true, 'icon_id' => 7743, 'quantity' => $qty, 'options' => []];
            continue;
        }
        $meta = $itemMeta[$iid] ?? null;
        $opts = [];
        if (!empty($it['options']) && is_array($it['options'])) {
            foreach ($it['options'] as $o) {
                if (!is_array($o) || !isset($o['id'])) {
                    continue;
                }
                $oid = (int)$o['id'];
                if ($oid < 0) {
                    continue;
                }
                $param = (int)($o['param'] ?? 0);
                $tpl = $optMeta[$oid] ?? ('Option #' . $oid);
                $opts[] = [
                    'id' => $oid,
                    'param' => $param,
                    'name' => $tpl,
                    'label' => str_replace('#', (string)$param, $tpl),
                ];
            }
        }
        $out[] = [
            'id' => $iid,
            'name' => $meta ? $meta['name'] : ('Không tồn tại (#' . $iid . ')'),
            'exists' => $meta !== null,
            'icon_id' => $meta ? $meta['icon_id'] : -1,
            'quantity' => $qty,
            'options' => $opts,
        ];
    }
    return $out;
}

function admin_normalize_datetime(string $raw): ?string
{
    $raw = trim($raw);
    if ($raw === '') {
        return null;
    }
    $raw = str_replace('T', ' ', $raw);
    $formats = ['Y-m-d H:i:s', 'Y-m-d H:i', 'Y-m-d', 'd/m/Y H:i:s', 'd/m/Y H:i', 'd/m/Y'];
    foreach ($formats as $fmt) {
        $dt = DateTimeImmutable::createFromFormat($fmt, $raw);
        if ($dt instanceof DateTimeImmutable) {
            $errors = DateTimeImmutable::getLastErrors();
            if ($errors === false || ($errors['warning_count'] === 0 && $errors['error_count'] === 0)) {
                return $dt->format('Y-m-d H:i:s');
            }
        }
    }
    try {
        $dt = new DateTimeImmutable($raw);
        return $dt->format('Y-m-d H:i:s');
    } catch (Throwable $e) {
        return null;
    }
}

function admin_item_type_name(int $type): string
{
    $map = [
        0 => 'Áo',
        1 => 'Quần',
        2 => 'Găng tay',
        3 => 'Giầy',
        4 => 'Rada / Nhẫn',
        5 => 'Cải trang / Avatar',
        6 => 'Đậu thần',
        7 => 'Sách kỹ năng',
        8 => 'Vật phẩm nhiệm vụ',
        9 => 'Vàng',
        10 => 'Ngọc xanh',
        11 => 'Đeo lưng',
        12 => 'Ngọc rồng',
        13 => 'Bùa',
        14 => 'Đá nâng cấp',
        15 => 'Đá nâng cấp',
        16 => 'Bông tai',
        22 => 'Vệ tinh',
        23 => 'Ván bay',
        24 => 'Ván bay',
        25 => 'Rada dò ngọc',
        27 => 'Vật phẩm sự kiện / Khác',
        28 => 'Cờ',
        29 => 'Thức ăn / Buff',
        30 => 'Sao pha lê',
        31 => 'Bánh / Vật phẩm',
        32 => 'Giáp tập luyện',
        33 => 'Thẻ sưu tầm',
        34 => 'Danh hiệu',
        36 => 'Vật phẩm đặc biệt',
        37 => 'Linh thú / Pet',
        75 => 'Phụ kiện / Đặc biệt',
    ];
    return $map[$type] ?? ('Loại #' . $type);
}

function admin_item_gender_name(int $gender): string
{
    if ($gender === 0) return 'Trái Đất';
    if ($gender === 1) return 'Namếc';
    if ($gender === 2) return 'Xayda';
    return 'Tất cả hành tinh';
}

function admin_resolve_default_options(PDO $pdo, array $tpl): array
{
    $itemId = (int)$tpl['id'];
    $type = (int)$tpl['type'];
    $level = max(1, (int)$tpl['level']);

    // Tier 1: Canonical server base stats from ItemService.java
    static $serverPresets = [
        // Thần Linh (555..567)
        555 => [[47, 800], [21, 15]],
        557 => [[47, 850], [21, 15]],
        559 => [[47, 900], [21, 15]],
        556 => [[22, 52], [27, 2600], [21, 15]],
        558 => [[22, 50], [27, 2500], [21, 15]],
        560 => [[22, 48], [27, 2400], [21, 15]],
        562 => [[0, 4400], [21, 15]],
        564 => [[0, 4300], [21, 15]],
        566 => [[0, 4500], [21, 15]],
        563 => [[23, 48], [28, 2400], [21, 15]],
        565 => [[23, 50], [28, 2500], [21, 15]],
        567 => [[23, 46], [28, 6900], [21, 15]],
        561 => [[14, 14], [21, 15]],
        // Hủy Diệt (650..662, clean base without SKH #141)
        650 => [[47, 1600], [21, 40]],
        652 => [[47, 1700], [21, 40]],
        654 => [[47, 1800], [21, 40]],
        651 => [[22, 104], [21, 40]],
        653 => [[22, 100], [21, 40]],
        655 => [[22, 96], [21, 40]],
        657 => [[0, 8800], [21, 40]],
        659 => [[0, 8600], [21, 40]],
        661 => [[0, 9000], [21, 40]],
        658 => [[23, 96], [21, 40]],
        660 => [[23, 100], [21, 40]],
        662 => [[23, 92], [21, 40]],
        656 => [[14, 16], [21, 40]],
        // Thiên Sứ (1048..1062 from ItemService.DoThienSu)
        1048 => [[47, 3200], [21, 30], [30, 1]],
        1049 => [[47, 3200], [21, 30], [30, 1]],
        1050 => [[47, 3520], [21, 30], [30, 1]],
        1051 => [[22, 138], [21, 30], [30, 1]],
        1052 => [[22, 125], [21, 30], [30, 1]],
        1053 => [[22, 125], [21, 30], [30, 1]],
        1054 => [[0, 10600], [21, 30], [30, 1]],
        1055 => [[0, 10600], [21, 30], [30, 1]],
        1056 => [[0, 11660], [21, 30], [30, 1]],
        1057 => [[23, 100], [21, 30], [30, 1]],
        1058 => [[23, 110], [21, 30], [30, 1]],
        1059 => [[23, 100], [21, 30], [30, 1]],
        1060 => [[14, 19], [21, 30], [30, 1]],
        1061 => [[14, 21], [21, 30], [30, 1]],
        1062 => [[14, 19], [21, 30], [30, 1]],
    ];

    $pairs = [];
    $source = 'none';
    $sourceLabel = 'Vật phẩm này mặc định không cần chỉ số phụ';

    if (isset($serverPresets[$itemId])) {
        $pairs = $serverPresets[$itemId];
        $source = 'server_preset';
        $sourceLabel = 'Chỉ số chuẩn Server (ItemService)';
    } else {
        // Tier 2: One best item_shop entry from item_shop_option
        $shopStmt = $pdo->prepare(
            'SELECT s.id FROM item_shop s ' .
            'INNER JOIN item_shop_option o ON o.item_shop_id = s.id ' .
            'WHERE s.temp_id = ? ' .
            'GROUP BY s.id ' .
            'ORDER BY SUM(CASE WHEN o.option_id BETWEEN 127 AND 144 OR o.option_id BETWEEN 233 AND 248 THEN 1 ELSE 0 END) ASC, ' .
            's.is_sell DESC, s.id ASC LIMIT 1'
        );
        $shopStmt->execute([$itemId]);
        $shopId = $shopStmt->fetchColumn();
        if ($shopId !== false && (int)$shopId > 0) {
            $optStmt = $pdo->prepare('SELECT option_id, param FROM item_shop_option WHERE item_shop_id = ? ORDER BY id ASC');
            $optStmt->execute([(int)$shopId]);
            $seen = [];
            foreach ($optStmt->fetchAll() as $orow) {
                $oid = (int)$orow['option_id'];
                $param = (int)$orow['param'];
                if ($oid < 0) {
                    continue;
                }
                $key = $oid . ':' . $param;
                if (isset($seen[$key])) {
                    continue;
                }
                $seen[$key] = true;
                $pairs[] = [$oid, $param];
            }
            if (!empty($pairs)) {
                $source = 'item_shop_option';
                $sourceLabel = 'Chỉ số mặc định từ DB Shop (item_shop_option)';
            }
        }
    }

    // Tier 3: Fallback only for base equipment TYPE 0..4
    if (empty($pairs) && $type >= 0 && $type <= 4) {
        if ($type === 0) {
            $pairs = [[47, max(2, $level * 10)]];
        } elseif ($type === 1) {
            $pairs = [[6, max(30, $level * 100)]];
        } elseif ($type === 2) {
            $pairs = [[0, max(4, $level * 15)]];
        } elseif ($type === 3) {
            $pairs = [[7, max(10, $level * 100)]];
        } elseif ($type === 4) {
            $pairs = [[14, max(1, min(15, $level))]];
        }
        $source = 'type_fallback';
        $sourceLabel = 'Gợi ý theo loại trang bị';
    }

    if (empty($pairs)) {
        return [
            'source' => $source,
            'source_label' => $sourceLabel,
            'options' => [],
        ];
    }

    $optIds = [];
    foreach ($pairs as $pair) {
        $optIds[$pair[0]] = true;
    }
    $optMeta = [];
    $inIds = implode(',', array_map('intval', array_keys($optIds)));
    foreach ($pdo->query("SELECT id, NAME FROM item_option_template WHERE id IN ($inIds)")->fetchAll() as $row) {
        $optMeta[(int)$row['id']] = trim((string)$row['NAME']);
    }

    $options = [];
    foreach ($pairs as $pair) {
        $oid = (int)$pair[0];
        $param = (int)$pair[1];
        $rawName = $optMeta[$oid] ?? '';
        $name = $rawName !== '' ? $rawName : ('Option #' . $oid);
        $options[] = [
            'id' => $oid,
            'param' => $param,
            'name' => $name,
            'label' => str_replace('#', (string)$param, $name),
        ];
    }

    return [
        'source' => $source,
        'source_label' => $sourceLabel,
        'options' => $options,
    ];
}

function admin_bridge_is_ok(array $br): bool
{
    if (empty($br['reachable']) || !is_array($br['data'] ?? null)) {
        return false;
    }
    $d = $br['data'];
    if (array_key_exists('ok', $d)) {
        return (bool)$d['ok'];
    }
    if (isset($d['status']) && is_string($d['status'])) {
        return strtolower($d['status']) === 'success';
    }
    $st = (int)($br['status'] ?? 0);
    return $st >= 200 && $st < 300;
}

function admin_parse_bool($value, bool $default = false): bool
{
    if (is_bool($value)) {
        return $value;
    }
    if (is_int($value) || is_float($value)) {
        return ((int)$value) !== 0;
    }
    if (is_string($value)) {
        $v = strtolower(trim($value));
        if (in_array($v, ['1', 'true', 'yes', 'on'], true)) {
            return true;
        }
        if (in_array($v, ['0', 'false', 'no', 'off', ''], true)) {
            return false;
        }
    }
    return $default;
}

function admin_event_definitions(): array
{
    return [
        // Nhóm 1: Lễ hội & Sự kiện mùa (12: 9 chính + 3 song song)
        'LUNNAR_NEW_YEAR' => [
            'key' => 'LUNNAR_NEW_YEAR',
            'label' => 'Tết Nguyên Đán',
            'desc' => 'Sự kiện Tết cổ truyền, bánh chưng bánh tét, NPC Đường Tăng & 10 Boss Lân Con',
            'badge' => 'Mùa Xuân',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'INTERNATIONAL_WOMANS_DAY' => [
            'key' => 'INTERNATIONAL_WOMANS_DAY',
            'label' => 'Quốc Tế Phụ Nữ (8/3)',
            'desc' => 'Sự kiện hoa hồng & hộp quà ngày Quốc tế Phụ nữ 8/3',
            'badge' => 'Tháng 3',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'CHRISTMAS' => [
            'key' => 'CHRISTMAS',
            'label' => 'Giáng Sinh (Noel)',
            'desc' => 'Ông già Noel, Goku Santa, ChiChi Tuần Lộc, Cây Thông Noel & Hộp quà (648)',
            'badge' => 'Tháng 12',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'HALLOWEEN' => [
            'key' => 'HALLOWEEN',
            'label' => 'Halloween',
            'desc' => 'Sự kiện Bí ngô ma quái, kẹo Halloween, Bí Ma / Ma Trơi / Dơi',
            'badge' => 'Tháng 10',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'HUNG_VUONG' => [
            'key' => 'HUNG_VUONG',
            'label' => 'Giỗ Tổ Hùng Vương',
            'desc' => 'Dưa hấu Mai An Tiêm, Nồi Bánh, Sơn Tinh & Thủy Tinh',
            'badge' => '10/3 ÂL',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'TRUNG_THU' => [
            'key' => 'TRUNG_THU',
            'label' => 'Trung Thu',
            'desc' => 'Nồi Bánh Trung Thu, Nhật/Nguyệt Thần, Khỉ Đột & Thỏ Đại Ca',
            'badge' => 'Rằm T8',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'SUMMER_EVENT' => [
            'key' => 'SUMMER_EVENT',
            'label' => 'Sự Kiện Hè & Thiếu Nhi',
            'desc' => '20 Boss Mặt Trời, NPC Xe Nước Mía & ChiChi, rơi Khúc mía (1612)',
            'badge' => 'Mùa Hè',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'VU_LAN_FOOD_EVENT' => [
            'key' => 'VU_LAN_FOOD_EVENT',
            'label' => 'Vu Lan / Thức Ăn Thần Bill',
            'desc' => 'Rơi 5 món thức ăn (1798–1802), đổi Phiếu ăn (1805) & Shop SHOP_SU_KIEN_VL tại Bill',
            'badge' => 'Vu Lan',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'VALENTINE_EVENT' => [
            'key' => 'VALENTINE_EVENT',
            'label' => 'Valentine / Gói Quà Socola',
            'desc' => 'Gói Giấy màu (1505) -> Hộp quà (1506), Socola & Hoa hồng -> Hộp quà 1510/1511',
            'badge' => '14/02',
            'group' => 'SEASONAL',
            'parallel' => false,
        ],
        'KOL_QUEST_EVENT' => [
            'key' => 'KOL_QUEST_EVENT',
            'label' => 'Nhiệm Vụ KOL & Đổi Điểm',
            'desc' => 'Menu KOL / KOL VIP & Shop Đổi Điểm tại Quy Lão + Cuốn chả giò Doanh Trại (song song)',
            'badge' => 'KOL',
            'group' => 'SEASONAL',
            'parallel' => true,
        ],
        'FREE_GEM_DAILY_EVENT' => [
            'key' => 'FREE_GEM_DAILY_EVENT',
            'label' => 'Đánh Quái Nhận Ngọc Hằng Ngày',
            'desc' => 'Rơi 2 Ngọc xanh khi hạ quái đầu tiên mỗi ngày (song song)',
            'badge' => 'Hằng Ngày',
            'group' => 'SEASONAL',
            'parallel' => true,
        ],
        'TOP_UP' => [
            'key' => 'TOP_UP',
            'label' => 'Đua Top Nạp',
            'desc' => 'Sự kiện tích lũy nạp thẻ và bảng xếp hạng cống hiến máy chủ (được bật song song)',
            'badge' => 'Đua Top',
            'group' => 'SEASONAL',
            'parallel' => true,
        ],
        // Nhóm 2: Sự kiện khung giờ & Hoạt động In-Game (10)
        'BLACK_BALL_WAR' => [
            'key' => 'BLACK_BALL_WAR',
            'label' => 'Ngọc Rồng Sao Đen (20h–21h)',
            'desc' => 'Mở/đóng đại chiến Ngọc Rồng Sao Đen tại Rồng Omega',
            'badge' => '20h–21h',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'MABU_12H_EVENT' => [
            'key' => 'MABU_12H_EVENT',
            'label' => 'Đại Chiến Ma Bư 12h (12h–13h)',
            'desc' => 'Mở/đóng sự kiện Babiday & Ma Bư khung 12h tại NPC Osin',
            'badge' => '12h–13h',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'MABU_14H_EVENT' => [
            'key' => 'MABU_14H_EVENT',
            'label' => 'Ma Bư 14h / Lãnh Địa 2H',
            'desc' => 'Mở/đóng sự kiện Ma Bư thoát vỏ bọc khung 14h tại NPC Osin',
            'badge' => '14h–15h',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'GOLDEN_FRIEZA_21H' => [
            'key' => 'GOLDEN_FRIEZA_21H',
            'label' => 'Fide Vàng 21h (21h–22h)',
            'desc' => 'Mở/đóng Boss Golden Frieza khung 21h',
            'badge' => '21h–22h',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'HIRUDEGARN_EVENT' => [
            'key' => 'HIRUDEGARN_EVENT',
            'label' => 'Ác Quỷ Hirudegarn (Tapion)',
            'desc' => 'Mở/đóng dịch chuyển map 126 săn Hirudegarn (15h & 22h)',
            'badge' => '15h / 22h',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'NGOC_RONG_NAMEC' => [
            'key' => 'NGOC_RONG_NAMEC',
            'label' => 'Ngọc Rồng Namek',
            'desc' => 'Bật/tắt săn 7 viên Ngọc Rồng Namek (tắt sẽ thu hồi ngọc ngay)',
            'badge' => 'Namek',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'SHENRON_EVENT' => [
            'key' => 'SHENRON_EVENT',
            'label' => 'Triệu Hồi Rồng Băng',
            'desc' => 'Cho phép triệu hồi Rồng Băng từ bộ 1–7 Sao (925–931)',
            'badge' => 'Rồng Thần',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'MARTIAL_ARTS_TOURNAMENT' => [
            'key' => 'MARTIAL_ARTS_TOURNAMENT',
            'label' => 'Đại Hội Võ Thuật Thế Giới',
            'desc' => 'Bật/tắt đăng ký & mở các giải đấu tại Ghi Danh',
            'badge' => 'ĐHVT',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'MINIGAME_LUCKY' => [
            'key' => 'MINIGAME_LUCKY',
            'label' => 'Mini-Game Lý Tiểu Nương',
            'desc' => 'Kéo Búa Bao, Con Số May Mắn & Chọn Ai Đây (map 5)',
            'badge' => 'Mini-Game',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'MINI_BOSS_EVENT' => [
            'key' => 'MINI_BOSS_EVENT',
            'label' => 'Boss Mini (Ăn Trộm / Ở Dơ / Sói)',
            'desc' => '5 Boss Ăn Trộm, 5 Boss Ở Dơ & 2 Boss Sói Hẹc Quyn',
            'badge' => 'Boss Mini',
            'group' => 'ACTIVITY',
            'parallel' => true,
        ],
        'FEATURE_NEW_FEATURES_ADMIN_ONLY' => [
            'key' => 'FEATURE_NEW_FEATURES_ADMIN_ONLY',
            'label' => 'Khóa Tất Cả Tính Năng Mới (Chỉ Admin Thấy)',
            'desc' => 'Công tắc tổng: BẬT = chỉ Admin thấy/dùng toàn bộ tính năng Sprint 5–9, map mới, lệnh test & bài viết hướng dẫn (#123, #131, #133–#135). Riêng Tủ Hào Quang luôn mở cho mọi người.',
            'badge' => 'Khóa Tổng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_NEW_MAPS_ADMIN_ONLY' => [
            'key' => 'FEATURE_NEW_MAPS_ADMIN_ONLY',
            'label' => 'Khóa 5 Bản Đồ Mới (193/195/196/197/200) — Chỉ Admin',
            'desc' => 'Chỉ cho phép Admin vào Vũ Trụ 6 (193/197/200) và Địa Ngục / Lâu Đài Ma Vương (195/196) để kiểm thử',
            'badge' => 'Admin Test',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_UPGRADE_PLUS_10' => [
            'key' => 'FEATURE_UPGRADE_PLUS_10',
            'label' => 'Nâng Cấp Trang Bị +10 (Đá Cấp 10)',
            'desc' => 'Mở khóa ép trang bị +9 lên +10 bằng 5 Đá nâng cấp +10 (1960) + 2 Đá bảo vệ & bật rơi Đá +10 ở Boss endgame / map cao',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_NEW_MAPS_193_200' => [
            'key' => 'FEATURE_NEW_MAPS_193_200',
            'label' => '3 Bản Đồ Mới (193 · 197 · 200) & 4 Siêu Boss',
            'desc' => 'Bật/tắt 3 bản đồ mới (193, 197, 200), 4 Siêu Boss Thần Giới và tự động ẩn/hiện bài hướng dẫn #123 trên diễn đàn',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_MAP_197_OXY' => [
            'key' => 'FEATURE_MAP_197_OXY',
            'label' => 'Cơ Chế Oxy Map 197 (Vực Băng Ma Giới)',
            'desc' => 'Trừ Oxy mỗi 3s dưới vực, hồi khi bay lên bệ cao (y<=384) hoặc dùng Bình Oxy Ma Giới (1993)',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_MAPS_195_196' => [
            'key' => 'FEATURE_MAPS_195_196',
            'label' => '2 Bản Đồ Mở Rộng (195 / 196)',
            'desc' => 'Mở cổng Goku SSJ / Whis tới Địa Ngục Dung Nham (195) & Lâu Đài Ma Vương (196)',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_BT4' => [
            'key' => 'FEATURE_BT4',
            'label' => 'Bông Tai Porata Cấp 4 (1930) & Khóa Chỉ Số (1932)',
            'desc' => 'Mở nâng cấp BT3->BT4 tại Bà Hạt Mít & rơi Mảnh vỡ BT4 / Khóa chỉ số tại Song Boss Map 200',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_BT5' => [
            'key' => 'FEATURE_BT5',
            'label' => 'Bông Tai Porata Cấp 5 Mẫu C (1933) & Khóa 2 Dòng (1935)',
            'desc' => 'Mở nâng cấp BT4->BT5 Bạch Kim Thánh Quang (+15% hợp thể, Aura Thiên Sứ 3 lớp) & rơi Mảnh vỡ BT5 / Khóa 2 dòng tại Map 200',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_DAI_THIEN_SU' => [
            'key' => 'FEATURE_DAI_THIEN_SU',
            'label' => 'Trang Bị Đại Thiên Sứ (1940–1954)',
            'desc' => 'Mở chế tạo 15 món ĐTS (+15% chỉ số Thiên Sứ) tại Whis & rơi Mảnh ĐTS (1955–1959) tại Map 200',
            'badge' => 'Tính năng',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_BATTLE_PASS' => [
            'key' => 'FEATURE_BATTLE_PASS',
            'label' => 'Hộ Chiếu Chiến Binh (Battle Pass 30 Ngày)',
            'desc' => 'Mở mùa Battle Pass 30 mốc (FREE/VIP bằng vé 1835) và đồng bộ XP/phần thưởng qua hộp thư hợp nhất',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_BOSS_RADAR' => [
            'key' => 'FEATURE_BOSS_RADAR',
            'label' => 'Radar Săn Boss Trực Tuyến',
            'desc' => 'Mở trang Web/API theo dõi trạng thái Boss theo thời gian thực',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_CMD120_EXT' => [
            'key' => 'FEATURE_CMD120_EXT',
            'label' => 'Mở Rộng Giao Thức CMD 120 (Sub 4–6)',
            'desc' => 'Bật các gói mở rộng cmd 120 sub 4–6 cho tính năng mới (tắt khi client chưa đồng bộ)',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_DAILY_CHECKIN' => [
            'key' => 'FEATURE_DAILY_CHECKIN',
            'label' => 'Điểm Danh 30 Ngày',
            'desc' => 'Bật điểm danh hàng ngày/chuỗi thưởng 7–30 ngày đồng bộ Web & Game',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_ENDLESS_TOWER' => [
            'key' => 'FEATURE_ENDLESS_TOWER',
            'label' => 'Tháp Vô Tận 100 Tầng (Solo/Party)',
            'desc' => 'Mở sảnh chờ map 167, tầng thường 169–172 và đài Boss 173 (BXH tuần & huy hiệu #20/#21)',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_FLAG_SCHEDULER' => [
            'key' => 'FEATURE_FLAG_SCHEDULER',
            'label' => 'Lập Lịch Bật/Tắt Cờ Tự Động',
            'desc' => 'Cho phép scheduler tự động đổi cờ từ bảng feature_flag_schedule theo thời gian thực',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_LUCKY_WHEEL' => [
            'key' => 'FEATURE_LUCKY_WHEEL',
            'label' => 'Vòng Quay May Mắn Minh Bạch',
            'desc' => 'Mở vòng quay CSPRNG trên Web Portal kèm bảo hiểm Pity lượt 50',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_OPS_WEBHOOK' => [
            'key' => 'FEATURE_OPS_WEBHOOK',
            'label' => 'Cảnh Báo Vận Hành (Ops Webhook)',
            'desc' => 'Bật gửi cảnh báo bất thường/bảo mật qua webhook nền (daemon)',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_RETENTION_HUB' => [
            'key' => 'FEATURE_RETENTION_HUB',
            'label' => 'Trung Tâm Retention & Bảo Hiểm SKH',
            'desc' => 'Bật Hub nhiệm vụ ngày/tuần, mời bạn bè và theo dõi Pity rương SKH',
            'badge' => 'Sprint 6',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_CLAN_WAR' => [
            'key' => 'FEATURE_CLAN_WAR',
            'label' => 'Bang Chiến Liên Kênh (Maps 186–188)',
            'desc' => 'Tranh đoạt 3 lãnh địa Trái Đất/Namếc/Xayda và Thủ Vệ Lãnh Địa (-987); cần đủ tile_map_data trước khi bật',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_CODEX' => [
            'key' => 'FEATURE_CODEX',
            'label' => 'Sổ Tay Sưu Tầm (Codex)',
            'desc' => 'Mở khóa theo dõi sưu tầm quái/boss/cải trang/radar và đổi thưởng mốc Xu Sưu Tập (1977)',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_GUILD_BOSS' => [
            'key' => 'FEATURE_GUILD_BOSS',
            'label' => 'Boss Bang Hội 7 Ngày',
            'desc' => 'Mở Boss Bang 7 giai đoạn (BossID -980..-986) máu nhiều thanh BIGINT và thưởng đóng góp tuần',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_SEASONAL_PVP' => [
            'key' => 'FEATURE_SEASONAL_PVP',
            'label' => 'Siêu Hạng 2.0 (PvP ELO Mùa Giải)',
            'desc' => 'Bật tính điểm ELO mùa giải, cân bằng PvP riêng (giảm 50% crit SKH, trần 25% HP) và huy hiệu #25–#27',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_WORLD_BOSS_COOP' => [
            'key' => 'FEATURE_WORLD_BOSS_COOP',
            'label' => 'Đại Chiến World Boss Liên Khu',
            'desc' => 'Mở sự kiện World Boss Co-Op scale theo số người online (2.0B/player, 9 khiên pha) thưởng rương 1968–1971',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_COMEBACK_BOOST' => [
            'key' => 'FEATURE_COMEBACK_BOOST',
            'label' => 'Phúc Lợi Chiến Binh Trở Về (Comeback)',
            'desc' => 'Tự động tặng Hộp Trở Về (1972/1973, khóa opt 30) cho người chơi nghỉ >= 7 hoặc >= 14 ngày',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_TRIVIA_EVENT' => [
            'key' => 'FEATURE_TRIVIA_EVENT',
            'label' => 'Đố Vui Vũ Trụ (Trivia Event)',
            'desc' => 'Mở minigame câu hỏi kiến thức Dragon Ball phi lạm phát, thưởng Vé Học Giả (1975) và huy hiệu #33',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_EVENT_ENGINE_V2' => [
            'key' => 'FEATURE_EVENT_ENGINE_V2',
            'label' => 'Event Engine 2.0 (Config-Driven DB)',
            'desc' => 'Chuyển đọc sự kiện, luật rơi đồ basis-point, NPC override, cửa hàng & mốc thưởng sang 8 bảng động',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_WEEKLY_MINI_EVENTS' => [
            'key' => 'FEATURE_WEEKLY_MINI_EVENTS',
            'label' => 'Mini-Event Xoay Vòng Hàng Tuần',
            'desc' => 'Bật lịch xoay vòng 7 mini-event (x2 TNSM, Đua Tháp, Bang Chiến, Chợ Đen, World Boss, Trivia, Co-Op)',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_EVENT_AUTO_POSTS' => [
            'key' => 'FEATURE_EVENT_AUTO_POSTS',
            'label' => 'Tự Động Đồng Bộ Bài Viết Sự Kiện',
            'desc' => 'Cho phép EventEngineV2 tự ẩn/hiện & ghim bài hướng dẫn từ event_definitions.forum_post_id (bảo vệ #123–#128)',
            'badge' => 'Sprint 7',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_BLACK_MARKET' => [
            'key' => 'FEATURE_BLACK_MARKET',
            'label' => 'Chợ Đen Cuối Tuần (Black Market)',
            'desc' => 'Mở cửa Thứ 6 (18:00) → Chủ Nhật (23:59) với tồn kho giới hạn, hỗ trợ Vàng thô, Thỏi vàng, Ngọc xanh & Hồng ngọc (opt 30)',
            'badge' => 'Sprint 8',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_ASCENSION' => [
            'key' => 'FEATURE_ASCENSION',
            'label' => 'Chuyển Sinh CS1–CS5 & Bảng Thiên Phú',
            'desc' => 'Cho phép người chơi đạt 120B SM chuyển sinh CS1–CS5 theo lịch S2b (5/12/25/45/75B vàng thô), nhận 20 điểm Thiên Phú & huy hiệu #28',
            'badge' => 'Sprint 8',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_PET_2_0' => [
            'key' => 'FEATURE_PET_2_0',
            'label' => 'Đệ Tử 2.0 (Tiến Hóa, Duyên Phận & Ô 7–8)',
            'desc' => 'Mở 3 bậc tiến hóa (40/100/200 TV), mở ô trang bị 7–8 (1924–1929), duyên phận Lv1–10 (cap 500/ngày) & thức tỉnh chiêu 5',
            'badge' => 'Sprint 8',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_NEWBIE_7DAY' => [
            'key' => 'FEATURE_NEWBIE_7DAY',
            'label' => 'Hành Trình Tân Thủ 7 Ngày',
            'desc' => 'Mở chuỗi điểm danh & mốc sức mạnh D1–D7 đến 15B SM (0 TV 457, khóa opt 30, giới hạn 3 acc/IP/30 ngày, huy hiệu #35)',
            'badge' => 'Sprint 9',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_MENTOR_SYSTEM' => [
            'key' => 'FEATURE_MENTOR_SYSTEM',
            'label' => 'Hệ Thống Sư Đồ',
            'desc' => 'Sư phụ >= 15B SM dẫn dắt đệ tử < 1.5B SM, nhiệm vụ tuần & thưởng tốt nghiệp (1982–1983, huy hiệu #36, chống tự nhận đệ tử)',
            'badge' => 'Sprint 9',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_VIP_MILESTONES' => [
            'key' => 'FEATURE_VIP_MILESTONES',
            'label' => 'Mốc VIP Hào Quang Phi-P2W',
            'desc' => 'Mở 6 mốc tích lũy 100K → 5M VND tập trung ngoại trang, mở túi (<=120 ô) & tự nhặt (1984–1988, huy hiệu #37–#40, 0 TV)',
            'badge' => 'Sprint 9',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_GIFTCODE_CAMPAIGN' => [
            'key' => 'FEATURE_GIFTCODE_CAMPAIGN',
            'label' => 'GiftCode Chiến Dịch & Cohort',
            'desc' => 'Kích hoạt hệ thống giftcode theo chiến dịch, nhóm đối tượng (NEWBIE/COMEBACK/EVENT/KOL), giới hạn IP & kiểm duyệt S2b',
            'badge' => 'Sprint 9',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_CRAFTING_2_0' => [
            'key' => 'FEATURE_CRAFTING_2_0',
            'label' => 'Chế Tạo 2.0 (Bảo Hiểm & Nâng Cấp)',
            'desc' => 'Mở tính năng chế tạo nâng cao có bảo hiểm pity & công thức kiểm soát nguyên liệu endgame cân bằng S2b',
            'badge' => 'Sprint 9',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
        'FEATURE_TELEMETRY_BI' => [
            'key' => 'FEATURE_TELEMETRY_BI',
            'label' => 'Telemetry & Admin BI Rollup',
            'desc' => 'Bật thu thập snapshot rollup bất đồng bộ vào 7 bảng BI (kinh tế, giữ chân, Boss theo giờ, adoption tính năng & cảnh báo)',
            'badge' => 'Sprint 9',
            'group' => 'FEATURE',
            'parallel' => true,
        ],
    ];
}

function admin_event_config_path(): string
{
    $candidates = [
        dirname(__DIR__, 2) . '/event_config.properties',
    ];
    if (defined('GAME_ICON_DIR') && is_string(GAME_ICON_DIR) && GAME_ICON_DIR !== '') {
        $fromIcon = dirname(GAME_ICON_DIR, 2) . '/event_config.properties';
        if (!in_array($fromIcon, $candidates, true)) {
            $candidates[] = $fromIcon;
        }
    }
    foreach ([
        'C:/Users/Administrator/Desktop/MANAGERGAME/event_config.properties',
        'C:/MANAGERGAME/event_config.properties',
        'D:/MANAGERGAME/event_config.properties',
    ] as $vpsPath) {
        if (!in_array($vpsPath, $candidates, true)) {
            $candidates[] = $vpsPath;
        }
    }
    foreach ($candidates as $path) {
        if (is_file($path)) {
            return $path;
        }
    }
    if (defined('APP_ENV') && APP_ENV === 'prod') {
        foreach (array_slice($candidates, 1) as $path) {
            if (is_dir(dirname($path))) {
                return $path;
            }
        }
    }
    return $candidates[0];
}

function admin_read_events_state(?array $bridgeEvents = null, bool $bridgeSynced = false, ?string $overridePath = null): array
{
    $defs = admin_event_definitions();
    $allowedKeys = array_keys($defs);
    $path = ($overridePath !== null && trim($overridePath) !== '' && is_file($overridePath))
        ? $overridePath
        : admin_event_config_path();

    $events = [];
    foreach ($allowedKeys as $k) {
        $events[$k] = ($k === 'FEATURE_NEW_FEATURES_ADMIN_ONLY' || $k === 'FEATURE_NEW_MAPS_ADMIN_ONLY');
    }

    $exists = is_file($path);
    $updatedAt = null;
    if ($exists) {
        $mtime = @filemtime($path);
        if ($mtime !== false) {
            $updatedAt = date('Y-m-d H:i:s', $mtime);
        }
        $lines = @file($path, FILE_IGNORE_NEW_LINES);
        if (is_array($lines)) {
            foreach ($lines as $line) {
                $trimmed = trim($line);
                if ($trimmed === '' || $trimmed[0] === '#' || $trimmed[0] === '!') {
                    continue;
                }
                $eqPos = strpos($trimmed, '=');
                if ($eqPos === false) {
                    continue;
                }
                $key = trim(substr($trimmed, 0, $eqPos));
                $val = trim(substr($trimmed, $eqPos + 1));
                if (isset($defs[$key])) {
                    $events[$key] = admin_parse_bool($val, false);
                }
            }
        }
    }

    if (is_array($bridgeEvents)) {
        foreach ($allowedKeys as $k) {
            if (array_key_exists($k, $bridgeEvents)) {
                $events[$k] = admin_parse_bool($bridgeEvents[$k], $events[$k]);
            }
        }
    }

    $activeCount = 0;
    $activeMainEvents = [];
    foreach ($events as $k => $v) {
        if ($v) {
            $activeCount++;
            if (empty($defs[$k]['parallel'])) {
                $activeMainEvents[] = $k;
            }
        }
    }

    return [
        'path' => $path,
        'exists' => $exists,
        'updated_at' => $updatedAt,
        'definitions' => array_values($defs),
        'events' => $events,
        'active_count' => $activeCount,
        'total_count' => count($defs),
        'active_main_events' => $activeMainEvents,
        'has_conflict' => count($activeMainEvents) > 1,
        'bridge_synced' => $bridgeSynced,
    ];
}

function admin_server_config_path(): string
{
    $candidates = [
        dirname(__DIR__, 2) . '/Config.properties',
    ];
    if (defined('GAME_ICON_DIR') && is_string(GAME_ICON_DIR) && GAME_ICON_DIR !== '') {
        $fromIcon = dirname(GAME_ICON_DIR, 2) . '/Config.properties';
        if (!in_array($fromIcon, $candidates, true)) {
            $candidates[] = $fromIcon;
        }
    }
    foreach ([
        'C:/Users/Administrator/Desktop/MANAGERGAME/Config.properties',
        'C:/MANAGERGAME/Config.properties',
        'D:/MANAGERGAME/Config.properties',
    ] as $vpsPath) {
        if (!in_array($vpsPath, $candidates, true)) {
            $candidates[] = $vpsPath;
        }
    }
    foreach ($candidates as $path) {
        if (is_file($path)) {
            return $path;
        }
    }
    return $candidates[0];
}

function admin_read_server_rates(): array
{
    $path = admin_server_config_path();
    $rates = [
        'rate_exp' => 1,
        'max_per_ip' => 3,
        'max_player' => 1000,
        'wait_login_sec' => 0,
        'test_mode' => false,
        'notify_loaded_count' => 0,
        'config_path' => $path,
        'config_exists' => is_file($path),
    ];
    if (!is_file($path)) {
        return $rates;
    }
    $lines = @file($path, FILE_IGNORE_NEW_LINES);
    if (!is_array($lines)) {
        return $rates;
    }
    foreach ($lines as $line) {
        $t = trim($line);
        if ($t === '' || $t[0] === '#' || $t[0] === '!') {
            continue;
        }
        $eq = strpos($t, '=');
        if ($eq === false) {
            continue;
        }
        $k = trim(substr($t, 0, $eq));
        $v = trim(substr($t, $eq + 1));
        if ($k === 'server.expserver') {
            $rates['rate_exp'] = max(1, min(127, (int)$v));
        } elseif ($k === 'server.maxperip') {
            $rates['max_per_ip'] = max(1, min(10000, (int)$v));
        } elseif ($k === 'server.maxplayer') {
            $rates['max_player'] = max(10, min(20000, (int)$v));
        } elseif ($k === 'server.waitlogin') {
            $rates['wait_login_sec'] = max(0, min(60, (int)$v));
        } elseif ($k === 'server.test') {
            $rates['test_mode'] = admin_parse_bool($v, false);
        }
    }
    return $rates;
}

function admin_write_server_rates(array $rates): bool
{
    $path = admin_server_config_path();
    if (!is_file($path)) {
        return false;
    }
    $raw = @file_get_contents($path);
    if (!is_string($raw)) {
        return false;
    }
    $eol = str_contains($raw, "\r\n") ? "\r\n" : "\n";
    $hasTrailingEol = ($raw !== '' && (str_ends_with($raw, "\n") || str_ends_with($raw, "\r")));
    $lines = preg_split('/\r\n|\r|\n/', $raw);
    if (!is_array($lines)) {
        return false;
    }
    if ($hasTrailingEol && end($lines) === '') {
        array_pop($lines);
    }

    $updates = [];
    if (array_key_exists('rate_exp', $rates)) {
        $updates['server.expserver'] = (string)max(1, min(127, (int)$rates['rate_exp']));
    }
    if (array_key_exists('max_per_ip', $rates)) {
        $updates['server.maxperip'] = (string)max(1, min(10000, (int)$rates['max_per_ip']));
    }
    if (array_key_exists('max_player', $rates)) {
        $updates['server.maxplayer'] = (string)max(10, min(20000, (int)$rates['max_player']));
    }
    if (array_key_exists('wait_login_sec', $rates)) {
        $updates['server.waitlogin'] = (string)max(0, min(60, (int)$rates['wait_login_sec']));
    }
    if (array_key_exists('test_mode', $rates)) {
        $updates['server.test'] = !empty($rates['test_mode']) ? 'true' : 'false';
    }
    if (empty($updates)) {
        return true;
    }

    $seen = [];
    foreach ($lines as $i => $line) {
        $t = trim($line);
        if ($t === '' || $t[0] === '#' || $t[0] === '!') {
            continue;
        }
        $eq = strpos($t, '=');
        if ($eq === false) {
            continue;
        }
        $k = trim(substr($t, 0, $eq));
        if (array_key_exists($k, $updates)) {
            $lines[$i] = $k . '=' . $updates[$k];
            $seen[$k] = true;
        }
    }
    foreach ($updates as $k => $v) {
        if (!isset($seen[$k])) {
            $lines[] = $k . '=' . $v;
        }
    }
    $out = implode($eol, $lines) . ($hasTrailingEol ? $eol : '');
    return @file_put_contents($path, $out, LOCK_EX) !== false;
}

function admin_write_events_file(string $path, array $events): bool
{
    $defs = admin_event_definitions();
    $sortedKeys = array_keys($defs);
    sort($sortedKeys, SORT_STRING);

    $updates = [];
    foreach ($sortedKeys as $k) {
        $updates[$k] = !empty($events[$k]) ? 'true' : 'false';
    }

    $dir = dirname($path);
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }

    if (is_file($path)) {
        $raw = @file_get_contents($path);
        if (!is_string($raw)) {
            return false;
        }
        $eol = str_contains($raw, "\r\n") ? "\r\n" : "\n";
        $hasTrailingEol = ($raw !== '' && (str_ends_with($raw, "\n") || str_ends_with($raw, "\r")));
        $lines = preg_split('/\r\n|\r|\n/', $raw);
        if (!is_array($lines)) {
            return false;
        }
        if ($hasTrailingEol && end($lines) === '') {
            array_pop($lines);
        }

        $seen = [];
        foreach ($lines as $i => $line) {
            $t = trim($line);
            if ($t === '' || $t[0] === '#' || $t[0] === '!') {
                continue;
            }
            $eq = strpos($t, '=');
            if ($eq === false) {
                continue;
            }
            $k = trim(substr($t, 0, $eq));
            if (array_key_exists($k, $updates)) {
                $lines[$i] = $k . '=' . $updates[$k];
                $seen[$k] = true;
            }
        }
        foreach ($updates as $k => $v) {
            if (!isset($seen[$k])) {
                $lines[] = $k . '=' . $v;
            }
        }
        $content = implode($eol, $lines) . $eol;
        return @file_put_contents($path, $content, LOCK_EX) !== false;
    }

    $lines = [
        '#Cau hinh bat/tat su kien (Event on/off config)',
        '#' . date('D M d H:i:s T Y'),
    ];
    foreach ($updates as $k => $val) {
        $lines[] = $k . '=' . $val;
    }
    $content = implode("\r\n", $lines) . "\r\n";

    return @file_put_contents($path, $content, LOCK_EX) !== false;
}

try {
    switch ($action) {
        case 'overview': {
            $health = admin_bridge_health();
            $bridgeOverview = null;
            if ($health['online']) {
                $br = admin_bridge_call('dashboard_overview', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $bridgeOverview = $br['data'];
                }
            }

            $serverData = is_array($bridgeOverview['server'] ?? null) ? $bridgeOverview['server'] : null;
            $onlineAccountsCount = 0;
            if (is_array($serverData) && !empty($serverData['online_list']) && is_array($serverData['online_list'])) {
                $pIds = [];
                foreach ($serverData['online_list'] as $op) {
                    if (is_array($op) && isset($op['id']) && (int)$op['id'] > 0) {
                        $pIds[] = (int)$op['id'];
                    }
                }
                $pIds = array_values(array_unique($pIds));
                $dbMap = [];
                if (!empty($pIds)) {
                    try {
                        $ph = implode(',', array_fill(0, count($pIds), '?'));
                        $st = $pdo->prepare(
                            'SELECT p.id, p.account_id, p.name, p.head, p.gender, p.data_point, ' .
                            'a.username, a.ip_address, a.vnd, a.tongnap, a.active, a.is_admin, a.last_time_login ' .
                            'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
                            "WHERE p.id IN ({$ph})"
                        );
                        $st->execute($pIds);
                        foreach ($st->fetchAll() as $row) {
                            $dp = json_decode((string)($row['data_point'] ?? ''), true);
                            $row['power'] = is_array($dp) && isset($dp[1]) ? (int)$dp[1] : 0;
                            $dbMap[(int)$row['id']] = $row;
                        }
                    } catch (Throwable $_e) {
                        $dbMap = [];
                    }
                }
                $accSeen = [];
                $enriched = [];
                foreach ($serverData['online_list'] as $op) {
                    if (!is_array($op)) {
                        continue;
                    }
                    $pid = (int)($op['id'] ?? 0);
                    $extra = $dbMap[$pid] ?? null;
                    if (is_array($extra)) {
                        $op['account_id'] = (int)($extra['account_id'] ?? 0);
                        $op['username'] = (string)($extra['username'] ?? '');
                        $op['ip_address'] = (string)($extra['ip_address'] ?? '');
                        $op['vnd'] = (int)($extra['vnd'] ?? 0);
                        $op['tongnap'] = (int)($extra['tongnap'] ?? 0);
                        $op['active'] = (int)($extra['active'] ?? 0);
                        $op['is_admin'] = (int)($extra['is_admin'] ?? 0);
                        $op['power'] = (int)($extra['power'] ?? 0);
                        $op['last_time_login'] = (string)($extra['last_time_login'] ?? '');
                        if (!isset($op['gender']) && isset($extra['gender'])) {
                            $op['gender'] = (int)$extra['gender'];
                        }
                        if (!isset($op['head']) && isset($extra['head'])) {
                            $op['head'] = (int)$extra['head'];
                        }
                        if ($op['account_id'] > 0) {
                            $accSeen[$op['account_id']] = true;
                        }
                    }
                    $enriched[] = $op;
                }
                $serverData['online_list'] = $enriched;
                $onlineAccountsCount = count($accSeen);
            }

            $stats = [
                'accounts' => (int)$pdo->query('SELECT COUNT(*) FROM account')->fetchColumn(),
                'players' => (int)$pdo->query('SELECT COUNT(*) FROM player')->fetchColumn(),
                'clans' => (int)$pdo->query('SELECT COUNT(*) FROM clan')->fetchColumn(),
                'giftcodes' => (int)$pdo->query('SELECT COUNT(*) FROM giftcode')->fetchColumn(),
                'items' => (int)$pdo->query('SELECT COUNT(*) FROM item_template')->fetchColumn(),
                'total_nap' => (int)$pdo->query('SELECT COALESCE(SUM(tongnap),0) FROM account')->fetchColumn(),
                'admins' => (int)$pdo->query('SELECT COUNT(*) FROM account WHERE is_admin = 1')->fetchColumn(),
                'banned' => (int)$pdo->query('SELECT COUNT(*) FROM account WHERE ban = 1')->fetchColumn(),
                'online_accounts_count' => $onlineAccountsCount,
            ];

            $ratesState = admin_read_server_rates();
            if ($health['online']) {
                $brRates = admin_bridge_call('ops_overview', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($brRates) && is_array($brRates['data']['rates'] ?? null)) {
                    $rr = $brRates['data']['rates'];
                    $ratesState['rate_exp'] = (int)($rr['rate_exp'] ?? $ratesState['rate_exp']);
                    $ratesState['max_per_ip'] = (int)($rr['max_per_ip'] ?? $ratesState['max_per_ip']);
                    $ratesState['max_player'] = (int)($rr['max_player'] ?? $ratesState['max_player']);
                    $ratesState['wait_login_sec'] = (int)($rr['wait_login_sec'] ?? $ratesState['wait_login_sec']);
                    $ratesState['test_mode'] = !empty($rr['test_mode']);
                    $ratesState['notify_loaded_count'] = (int)($rr['notify_loaded_count'] ?? 0);
                }
            }

            admin_json_response([
                'ok' => true,
                'bridge' => $health,
                'server' => $serverData,
                'stats' => $stats,
                'rates' => $ratesState,
                'db_time' => date('d/m/Y H:i:s'),
                'logs' => admin_read_audit_logs(15),
            ]);
        }

        case 'lookup_items': {
            $q = trim((string)($in['q'] ?? ''));
            $limit = max(1, min(300, (int)($in['limit'] ?? 100)));
            $offset = max(0, (int)($in['offset'] ?? 0));
            $cols = 'id, NAME AS name, TYPE AS type, gender, level, icon_id, description, power_require';
            if ($q === '') {
                $total = (int)$pdo->query('SELECT COUNT(*) FROM item_template')->fetchColumn();
                $stmt = $pdo->query("SELECT $cols FROM item_template ORDER BY id ASC LIMIT $limit OFFSET $offset");
                $rows = $stmt->fetchAll();
            } elseif (ctype_digit($q)) {
                $qid = (int)$q;
                $like = '%' . $q . '%';
                $cStmt = $pdo->prepare('SELECT COUNT(*) FROM item_template WHERE id = ? OR NAME LIKE ?');
                $cStmt->execute([$qid, $like]);
                $total = (int)$cStmt->fetchColumn();
                $stmt = $pdo->prepare("SELECT $cols FROM item_template WHERE id = ? OR NAME LIKE ? ORDER BY (id = ?) DESC, id ASC LIMIT $limit OFFSET $offset");
                $stmt->execute([$qid, $like, $qid]);
                $rows = $stmt->fetchAll();
            } else {
                $like = '%' . $q . '%';
                $cStmt = $pdo->prepare('SELECT COUNT(*) FROM item_template WHERE NAME LIKE ?');
                $cStmt->execute([$like]);
                $total = (int)$cStmt->fetchColumn();
                $stmt = $pdo->prepare("SELECT $cols FROM item_template WHERE NAME LIKE ? ORDER BY id ASC LIMIT $limit OFFSET $offset");
                $stmt->execute([$like]);
                $rows = $stmt->fetchAll();
            }
            admin_json_response([
                'ok' => true,
                'items' => $rows,
                'total' => $total,
                'offset' => $offset,
                'limit' => $limit,
                'has_more' => ($offset + count($rows)) < $total,
            ]);
        }

        case 'item_default_info': {
            $id = (int)($in['id'] ?? -1);
            if ($id < 0) {
                admin_json_response(['ok' => false, 'message' => 'ID vật phẩm không hợp lệ.'], 400);
            }
            $stmt = $pdo->prepare(
                'SELECT id, NAME AS name, TYPE AS type, gender, description, level, icon_id, part, power_require, gold, gem, is_up_to_up ' .
                'FROM item_template WHERE id = ? LIMIT 1'
            );
            $stmt->execute([$id]);
            $row = $stmt->fetch();
            if (!$row) {
                admin_json_response(['ok' => false, 'message' => 'Không tìm thấy vật phẩm #' . $id . '.'], 404);
            }
            $resolved = admin_resolve_default_options($pdo, $row);
            admin_json_response([
                'ok' => true,
                'item' => [
                    'id' => (int)$row['id'],
                    'name' => (string)$row['name'],
                    'type' => (int)$row['type'],
                    'type_name' => admin_item_type_name((int)$row['type']),
                    'gender' => (int)$row['gender'],
                    'gender_name' => admin_item_gender_name((int)$row['gender']),
                    'description' => (string)($row['description'] ?? ''),
                    'level' => (int)$row['level'],
                    'icon_id' => (int)$row['icon_id'],
                    'part' => (int)$row['part'],
                    'power_require' => (int)$row['power_require'],
                    'gold' => (int)$row['gold'],
                    'gem' => (int)$row['gem'],
                    'is_up_to_up' => (int)$row['is_up_to_up'],
                ],
                'source' => $resolved['source'],
                'source_label' => $resolved['source_label'],
                'default_options' => $resolved['options'],
            ]);
        }

        case 'lookup_options': {
            $q = trim((string)($in['q'] ?? ''));
            $limit = 500;
            if ($q === '') {
                $total = (int)$pdo->query('SELECT COUNT(*) FROM item_option_template')->fetchColumn();
                $stmt = $pdo->query("SELECT id, NAME AS name FROM item_option_template ORDER BY id ASC LIMIT $limit");
                $rows = $stmt->fetchAll();
            } elseif (ctype_digit($q)) {
                $qid = (int)$q;
                $like = '%' . $q . '%';
                $cStmt = $pdo->prepare('SELECT COUNT(*) FROM item_option_template WHERE id = ? OR NAME LIKE ?');
                $cStmt->execute([$qid, $like]);
                $total = (int)$cStmt->fetchColumn();
                $stmt = $pdo->prepare("SELECT id, NAME AS name FROM item_option_template WHERE id = ? OR NAME LIKE ? ORDER BY (id = ?) DESC, id ASC LIMIT $limit");
                $stmt->execute([$qid, $like, $qid]);
                $rows = $stmt->fetchAll();
            } else {
                $like = '%' . $q . '%';
                $cStmt = $pdo->prepare('SELECT COUNT(*) FROM item_option_template WHERE NAME LIKE ?');
                $cStmt->execute([$like]);
                $total = (int)$cStmt->fetchColumn();
                $stmt = $pdo->prepare("SELECT id, NAME AS name FROM item_option_template WHERE NAME LIKE ? ORDER BY id ASC LIMIT $limit");
                $stmt->execute([$like]);
                $rows = $stmt->fetchAll();
            }
            admin_json_response([
                'ok' => true,
                'options' => $rows,
                'total' => $total,
            ]);
        }

        case 'players_list': {
            $q = trim((string)($in['q'] ?? ''));
            $limit = max(1, min(100, (int)($in['limit'] ?? 40)));

            $onlineMap = [];
            $health = admin_bridge_health();
            if ($health['online']) {
                $br = admin_bridge_call('dashboard_overview', [], 'GET', $currentUser);
                if ($br['reachable'] && !empty($br['data']['server']['online_list']) && is_array($br['data']['server']['online_list'])) {
                    foreach ($br['data']['server']['online_list'] as $op) {
                        if (isset($op['id'])) {
                            $onlineMap[(int)$op['id']] = $op;
                        }
                    }
                }
            }

            $sql = 'SELECT p.id, p.name, p.head, p.account_id, p.gender, p.data_inventory, p.data_point, ' .
                   'p.point_sukien, a.username, a.ban, a.is_admin, c.NAME AS clan_name ' .
                   'FROM player p ' .
                   'LEFT JOIN account a ON a.id = p.account_id ' .
                   'LEFT JOIN clan c ON c.id = p.clan_id AND p.clan_id >= 0 ';
            $params = [];
            if ($q !== '') {
                if (ctype_digit($q)) {
                    $sql .= 'WHERE p.id = ? OR p.account_id = ? OR p.name LIKE ? OR a.username LIKE ? ';
                    $params = [(int)$q, (int)$q, '%' . $q . '%', '%' . $q . '%'];
                } else {
                    $sql .= 'WHERE p.name LIKE ? OR a.username LIKE ? ';
                    $params = ['%' . $q . '%', '%' . $q . '%'];
                }
            }
            $sql .= 'ORDER BY p.id DESC LIMIT ' . $limit;
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rows = [];
            foreach ($stmt->fetchAll() as $r) {
                $pid = (int)$r['id'];
                $dp = json_decode((string)$r['data_point'], true);
                $inv = json_decode((string)$r['data_inventory'], true);
                $rows[] = [
                    'id' => $pid,
                    'name' => (string)$r['name'],
                    'head' => (int)$r['head'],
                    'account_id' => (int)$r['account_id'],
                    'username' => (string)($r['username'] ?? ''),
                    'gender' => (int)$r['gender'],
                    'clan_name' => (string)($r['clan_name'] ?? ''),
                    'power' => is_array($dp) && isset($dp[1]) ? (int)$dp[1] : 0,
                    'gold' => is_array($inv) && isset($inv[0]) ? (int)$inv[0] : 0,
                    'gem' => is_array($inv) && isset($inv[1]) ? (int)$inv[1] : 0,
                    'ruby' => is_array($inv) && isset($inv[2]) ? (int)$inv[2] : 0,
                    'point_sukien' => (int)$r['point_sukien'],
                    'ban' => (int)($r['ban'] ?? 0),
                    'online' => isset($onlineMap[$pid]),
                    'map_id' => $onlineMap[$pid]['map_id'] ?? null,
                ];
            }
            admin_json_response(['ok' => true, 'players' => $rows, 'bridge_online' => $health['online']]);
        }

        case 'player_detail': {
            $pid = (int)($in['id'] ?? 0);
            if ($pid <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID nhân vật không hợp lệ.'], 422);
            }
            $stmt = $pdo->prepare(
                'SELECT p.id, p.name, p.head, p.account_id, p.gender, p.data_inventory, p.data_point, ' .
                'p.skills, p.pet, p.items_body, p.items_bag, p.items_box, p.point_sukien, p.point_maydam, a.username, a.vnd, a.vip, c.NAME AS clan_name ' .
                'FROM player p LEFT JOIN account a ON a.id = p.account_id ' .
                'LEFT JOIN clan c ON c.id = p.clan_id AND p.clan_id >= 0 WHERE p.id = ? LIMIT 1'
            );
            $stmt->execute([$pid]);
            $p = $stmt->fetch();
            if (!$p) {
                admin_json_response(['ok' => false, 'message' => 'Không tìm thấy nhân vật.'], 404);
            }

            $body = nro_decode_items($p['items_body']);
            $bag = nro_decode_items($p['items_bag']);
            $box = nro_decode_items($p['items_box']);

            $itemIds = [];
            $optIds = [];
            foreach ([$body, $bag, $box] as $list) {
                foreach ($list as $slot) {
                    if ($slot['id'] >= 0) {
                        $itemIds[$slot['id']] = true;
                        foreach ($slot['options'] as $o) {
                            $optIds[$o['id']] = true;
                        }
                    }
                }
            }

            $itemNames = [];
            $itemIcons = [];
            if (!empty($itemIds)) {
                $idList = implode(',', array_map('intval', array_keys($itemIds)));
                foreach ($pdo->query("SELECT id, NAME, icon_id FROM item_template WHERE id IN ($idList)")->fetchAll() as $it) {
                    $itemNames[(int)$it['id']] = (string)$it['NAME'];
                    $itemIcons[(int)$it['id']] = (int)$it['icon_id'];
                }
            }
            $optNames = [];
            if (!empty($optIds)) {
                $oidList = implode(',', array_map('intval', array_keys($optIds)));
                foreach ($pdo->query("SELECT id, NAME FROM item_option_template WHERE id IN ($oidList)")->fetchAll() as $ot) {
                    $optNames[(int)$ot['id']] = (string)$ot['NAME'];
                }
            }

            $enrich = static function (array $slots) use ($itemNames, $itemIcons, $optNames): array {
                $out = [];
                foreach ($slots as $idx => $s) {
                    if ($s['id'] < 0 || $s['quantity'] <= 0) {
                        continue;
                    }
                    $opts = [];
                    foreach ($s['options'] as $o) {
                        $tpl = $optNames[$o['id']] ?? ('Option #' . $o['id']);
                        $opts[] = [
                            'id' => $o['id'],
                            'param' => $o['param'],
                            'label' => str_replace('#', (string)$o['param'], $tpl),
                        ];
                    }
                    $out[] = [
                        'slot' => $idx,
                        'id' => $s['id'],
                        'name' => $itemNames[$s['id']] ?? ('Item #' . $s['id']),
                        'icon_id' => $itemIcons[$s['id']] ?? -1,
                        'quantity' => $s['quantity'],
                        'options' => $opts,
                    ];
                }
                return $out;
            };

            $dp = json_decode((string)$p['data_point'], true);
            $inv = json_decode((string)$p['data_inventory'], true);
            $skillNameMap = [
                -1 => 'Chưa mở',
                0 => 'Dragon', 1 => 'Kamejoko', 2 => 'Demon', 3 => 'Masenko',
                4 => 'Galick', 5 => 'Antomic', 6 => 'Thái Dương Hạ San',
                7 => 'Trị Thương', 8 => 'Tái Tạo NL', 9 => 'Kaioken',
                10 => 'Quả Cầu Kênh Khi', 11 => 'Makankosappo', 12 => 'Đẻ Trứng',
                13 => 'Biến Khỉ', 14 => 'Tự Sát', 17 => 'Liên Hoàn',
                18 => 'Socola', 19 => 'Khiên NL', 20 => 'Dịch Chuyển',
                21 => 'Huýt Sáo', 22 => 'Thôi Miên', 23 => 'Trói',
                24 => 'Super Kame', 25 => 'Liên Hoàn Chưởng', 26 => 'Ma Phong Ba',
            ];
            $decodeSkillList = static function (?string $raw) use ($skillNameMap): array {
                $arr = json_decode((string)$raw, true);
                if (!is_array($arr)) {
                    return [];
                }
                $out = [];
                foreach ($arr as $idx => $entry) {
                    $row = is_string($entry) ? json_decode($entry, true) : $entry;
                    if (!is_array($row) || count($row) < 2) {
                        continue;
                    }
                    $sid = (int)$row[0];
                    $lv = (int)$row[1];
                    $out[] = [
                        'slot' => $idx + 1,
                        'id' => $sid,
                        'level' => $lv,
                        'name' => $skillNameMap[$sid] ?? ('Skill #' . $sid),
                    ];
                }
                return $out;
            };
            $masterSkills = $decodeSkillList($p['skills'] ?? '[]');
            $petRoot = json_decode((string)($p['pet'] ?? '[]'), true);
            $petOut = ['has_pet' => false];
            if (is_array($petRoot) && count($petRoot) >= 4) {
                $pInfo = is_string($petRoot[0]) ? json_decode($petRoot[0], true) : $petRoot[0];
                $pPt = is_string($petRoot[1]) ? json_decode($petRoot[1], true) : $petRoot[1];
                if (is_array($pInfo) && is_array($pPt) && count($pInfo) >= 6 && count($pPt) >= 12) {
                    $petOut = [
                        'has_pet' => true,
                        'type' => (int)$pInfo[0],
                        'gender' => (int)$pInfo[1],
                        'name' => (string)$pInfo[2],
                        'fusion_type' => (int)$pInfo[3],
                        'status' => (int)$pInfo[5],
                        'limit_power' => (int)$pPt[0],
                        'power' => (int)$pPt[1],
                        'tiem_nang' => (int)$pPt[2],
                        'stamina' => (int)$pPt[3],
                        'max_stamina' => (int)$pPt[4],
                        'hpg' => (int)$pPt[5],
                        'mpg' => (int)$pPt[6],
                        'dameg' => (int)$pPt[7],
                        'defg' => (int)$pPt[8],
                        'critg' => (int)$pPt[9],
                        'hp' => (int)$pPt[10],
                        'mp' => (int)$pPt[11],
                        'skills' => $decodeSkillList(is_string($petRoot[3]) ? $petRoot[3] : json_encode($petRoot[3])),
                    ];
                }
            }

            admin_json_response([
                'ok' => true,
                'player' => [
                    'id' => (int)$p['id'],
                    'name' => (string)$p['name'],
                    'head' => (int)$p['head'],
                    'account_id' => (int)$p['account_id'],
                    'username' => (string)($p['username'] ?? ''),
                    'gender' => (int)$p['gender'],
                    'clan_name' => (string)($p['clan_name'] ?? ''),
                    'limit_power' => is_array($dp) && isset($dp[0]) ? (int)$dp[0] : 0,
                    'power' => is_array($dp) && isset($dp[1]) ? (int)$dp[1] : 0,
                    'tiem_nang' => is_array($dp) && isset($dp[2]) ? (int)$dp[2] : 0,
                    'hp_goc' => is_array($dp) && isset($dp[5]) ? (int)$dp[5] : 0,
                    'ki_goc' => is_array($dp) && isset($dp[6]) ? (int)$dp[6] : 0,
                    'dame_goc' => is_array($dp) && isset($dp[7]) ? (int)$dp[7] : 0,
                    'def_goc' => is_array($dp) && isset($dp[8]) ? (int)$dp[8] : 0,
                    'crit_goc' => is_array($dp) && isset($dp[9]) ? (int)$dp[9] : 0,
                    'gold' => is_array($inv) && isset($inv[0]) ? (int)$inv[0] : 0,
                    'gem' => is_array($inv) && isset($inv[1]) ? (int)$inv[1] : 0,
                    'ruby' => is_array($inv) && isset($inv[2]) ? (int)$inv[2] : 0,
                    'skills' => $masterSkills,
                    'pet' => $petOut,
                    'body' => $enrich($body),
                    'bag' => $enrich($bag),
                    'box' => $enrich($box),
                ],
            ]);
        }

        case 'player_control_action': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $pid = (int)($in['player_id'] ?? 0);
            $op = strtolower(trim((string)($in['op'] ?? '')));
            $allowedOps = ['save_master_stats', 'add_master_tnsm', 'max_master_skills', 'save_pet_stats', 'add_pet_tnsm', 'max_pet_skills'];
            if ($pid <= 0 || !in_array($op, $allowedOps, true)) {
                admin_json_response(['ok' => false, 'message' => 'Tham số điều khiển nhân vật không hợp lệ.'], 422);
            }

            $br = admin_bridge_call('player_control_action', $in, 'POST', $currentUser);
            if (!empty($br['reachable'])) {
                if (admin_bridge_is_ok($br) && is_array($br['data'] ?? null)) {
                    admin_audit_log($actor, 'players', "[LIVE] Điều khiển {$op} player #{$pid}");
                    admin_json_response(array_merge(['ok' => true], $br['data']), $br['status']);
                }
                $brStatus = (int)($br['status'] ?? 502);
                if ($brStatus < 400 || $brStatus > 599) {
                    $brStatus = 502;
                }
                admin_json_response([
                    'ok' => false,
                    'mode' => 'live_bridge',
                    'message' => (string)($br['data']['message'] ?? 'Java Bridge từ chối thao tác (đã hủy ghi trực tiếp DB để tránh lệch RAM/DB).'),
                ], $brStatus);
            }

            $pdo->beginTransaction();
            try {
                $ps = $pdo->prepare('SELECT id, name, gender, data_point, skills, pet FROM player WHERE id = ? LIMIT 1 FOR UPDATE');
                $ps->execute([$pid]);
                $p = $ps->fetch();
                if (!$p) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => 'Không tìm thấy nhân vật.'], 404);
                }
                $pname = (string)$p['name'];
                $pGender = (int)$p['gender'];
                $msg = '';

                if ($op === 'save_master_stats') {
                    $dp = json_decode((string)$p['data_point'], true);
                    if (!is_array($dp)) {
                        $dp = [0, 2000, 2000, 1000, 1000, 2000, 2000, 100, 20, 0, 2000, 2000];
                    }
                    while (count($dp) < 12) {
                        $dp[] = 0;
                    }
                    $dp[0] = max(0, min(15, (int)($in['limit_power'] ?? $dp[0])));
                    $dp[1] = max(0, (int)($in['power'] ?? $dp[1]));
                    $dp[2] = max(0, (int)($in['tiem_nang'] ?? $dp[2]));
                    $dp[5] = max(1, min(2000000000, (int)($in['hpg'] ?? $dp[5])));
                    $dp[6] = max(1, min(2000000000, (int)($in['mpg'] ?? $dp[6])));
                    $dp[7] = max(1, min(2000000000, (int)($in['dameg'] ?? $dp[7])));
                    $dp[8] = max(0, min(100000, (int)($in['defg'] ?? $dp[8])));
                    $dp[9] = max(0, min(100, (int)($in['critg'] ?? $dp[9])));
                    $pdo->prepare('UPDATE player SET data_point = ? WHERE id = ?')->execute([json_encode($dp), $pid]);
                    $msg = "Đã lưu chỉ số Sư Phụ cho {$pname}.";
                } elseif ($op === 'add_master_tnsm') {
                    $amt = (int)($in['amount'] ?? 0);
                    if ($amt < 1 || $amt > 500000000000) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => 'Số TNSM phải từ 1 đến 500 tỷ.'], 422);
                    }
                    $dp = json_decode((string)$p['data_point'], true);
                    if (!is_array($dp) || count($dp) < 3) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => 'Dữ liệu data_point không hợp lệ.'], 422);
                    }
                    $dp[1] = (int)$dp[1] + $amt;
                    $dp[2] = (int)$dp[2] + $amt;
                    $pdo->prepare('UPDATE player SET data_point = ? WHERE id = ?')->execute([json_encode($dp), $pid]);
                    $msg = 'Đã cộng +' . number_format($amt) . " TNSM Sư Phụ cho {$pname}.";
                } elseif ($op === 'max_master_skills') {
                    $planetSkills = $pGender === 1
                        ? [2, 3, 7, 11, 12, 17, 18, 19]
                        : ($pGender === 2 ? [4, 5, 8, 13, 14, 21, 23, 19]
                        : [0, 1, 6, 9, 10, 20, 22, 19]);
                    $skArr = json_decode((string)($p['skills'] ?? '[]'), true);
                    if (!is_array($skArr)) {
                        $skArr = [];
                    }
                    $seen = [];
                    $newSk = [];
                    foreach ($skArr as $entry) {
                        $row = is_string($entry) ? json_decode($entry, true) : $entry;
                        if (!is_array($row) || count($row) < 2) {
                            continue;
                        }
                        $tid = (int)$row[0];
                        $lastTime = isset($row[2]) ? (int)$row[2] : 0;
                        $currLv = isset($row[3]) ? (int)$row[3] : 0;
                        $seen[$tid] = true;
                        $newSk[] = "[{$tid},7,{$lastTime},{$currLv}]";
                    }
                    foreach ($planetSkills as $tid) {
                        if (!isset($seen[$tid])) {
                            $newSk[] = "[{$tid},7,0,0]";
                        }
                    }
                    $pdo->prepare('UPDATE player SET skills = ? WHERE id = ?')->execute([json_encode($newSk), $pid]);
                    $msg = "Đã nâng full kỹ năng Sư Phụ lên cấp 7 cho {$pname}.";
                } else {
                    $petRoot = json_decode((string)($p['pet'] ?? '[]'), true);
                    if (!is_array($petRoot) || count($petRoot) < 4) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => "Nhân vật {$pname} chưa có Đệ Tử."], 422);
                    }
                    $pInfo = is_string($petRoot[0]) ? json_decode($petRoot[0], true) : $petRoot[0];
                    $pPt = is_string($petRoot[1]) ? json_decode($petRoot[1], true) : $petRoot[1];
                    if (!is_array($pInfo) || !is_array($pPt) || count($pInfo) < 6 || count($pPt) < 12) {
                        $pdo->rollBack();
                        admin_json_response(['ok' => false, 'message' => 'Dữ liệu Đệ Tử không hợp lệ.'], 422);
                    }
                    if ($op === 'save_pet_stats') {
                        $petName = trim((string)($in['name'] ?? $pInfo[2]));
                        $pInfo[2] = $petName !== '' ? $petName : '$Đệ tử';
                        $pInfo[0] = max(0, min(5, (int)($in['type'] ?? $pInfo[0])));
                        $pPt[0] = max(0, min(15, (int)($in['limit_power'] ?? $pPt[0])));
                        $pPt[1] = max(0, (int)($in['power'] ?? $pPt[1]));
                        $pPt[2] = max(0, (int)($in['tiem_nang'] ?? $pPt[2]));
                        $pPt[5] = max(1, min(2000000000, (int)($in['hpg'] ?? $pPt[5])));
                        $pPt[6] = max(1, min(2000000000, (int)($in['mpg'] ?? $pPt[6])));
                        $pPt[7] = max(1, min(2000000000, (int)($in['dameg'] ?? $pPt[7])));
                        $pPt[8] = max(0, min(100000, (int)($in['defg'] ?? $pPt[8])));
                        $pPt[9] = max(0, min(100, (int)($in['critg'] ?? $pPt[9])));
                        $petRoot[0] = json_encode($pInfo, JSON_UNESCAPED_UNICODE);
                        $petRoot[1] = json_encode($pPt);
                        $msg = "Đã lưu chỉ số Đệ Tử của {$pname}.";
                    } elseif ($op === 'add_pet_tnsm') {
                        $amt = (int)($in['amount'] ?? 0);
                        if ($amt < 1 || $amt > 500000000000) {
                            $pdo->rollBack();
                            admin_json_response(['ok' => false, 'message' => 'Số TNSM đệ tử phải từ 1 đến 500 tỷ.'], 422);
                        }
                        $pPt[1] = (int)$pPt[1] + $amt;
                        $pPt[2] = (int)$pPt[2] + $amt;
                        $petRoot[1] = json_encode($pPt);
                        $msg = 'Đã cộng +' . number_format($amt) . " TNSM Đệ Tử cho {$pname}.";
                    } elseif ($op === 'max_pet_skills') {
                        $petType = (int)$pInfo[0];
                        $petGender = (int)$pInfo[1];
                        $maxSlots = in_array($petType, [2, 3, 4], true) ? 6 : ($petType === 5 ? 5 : 4);
                        $skArr = json_decode(is_string($petRoot[3]) ? $petRoot[3] : json_encode($petRoot[3]), true);
                        if (!is_array($skArr)) {
                            $skArr = [];
                        }
                        $defaults = [
                            $petGender === 1 ? 2 : ($petGender === 2 ? 4 : 0),
                            $petGender === 1 ? 3 : ($petGender === 2 ? 5 : 1),
                            $petGender === 1 ? 8 : 6,
                            $petGender === 1 ? 12 : ($petGender === 2 ? 19 : 13),
                            $petGender === 1 ? 26 : ($petGender === 2 ? 25 : 24),
                            $petGender === 1 ? 24 : 26,
                        ];
                        $newSk = [];
                        $s5Id = -1;
                        for ($i = 0; $i < $maxSlots; $i++) {
                            $tid = -1;
                            $lastTime = 0;
                            $currLv = 0;
                            if (isset($skArr[$i])) {
                                $row = is_string($skArr[$i]) ? json_decode($skArr[$i], true) : $skArr[$i];
                                if (is_array($row) && count($row) >= 2) {
                                    $tid = (int)$row[0];
                                    $lastTime = isset($row[2]) ? (int)$row[2] : 0;
                                    $currLv = isset($row[3]) ? (int)$row[3] : 0;
                                }
                            }
                            if ($tid < 0) {
                                $tid = $defaults[$i];
                                if ($i === 5 && $tid === $s5Id) {
                                    $tid = ($s5Id === 24) ? 26 : 24;
                                }
                            }
                            if ($i === 4) {
                                $s5Id = $tid;
                            }
                            $newSk[] = "[{$tid},7,{$lastTime},{$currLv}]";
                        }
                        $petRoot[3] = json_encode($newSk);
                        $msg = "Đã mở & nâng full {$maxSlots} kỹ năng Đệ Tử lên cấp 7 cho {$pname}.";
                    }
                    $pdo->prepare('UPDATE player SET pet = ? WHERE id = ?')->execute([json_encode($petRoot, JSON_UNESCAPED_UNICODE), $pid]);
                }
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }
            admin_audit_log($actor, 'players', "[DB] {$msg}");
            admin_json_response(['ok' => true, 'message' => $msg]);
        }

        case 'player_delete_item_slot': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $pid = (int)($in['player_id'] ?? 0);
            $target = strtolower(trim((string)($in['target'] ?? 'bag')));
            $slot = (int)($in['slot'] ?? -1);
            $itemId = (int)($in['item_id'] ?? -1);
            if ($pid <= 0 || !in_array($target, ['bag', 'box', 'body'], true) || $slot < 0 || $itemId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Tham số xóa ô vật phẩm không hợp lệ.'], 422);
            }

            $colMap = ['bag' => 'items_bag', 'box' => 'items_box', 'body' => 'items_body'];
            $labelMap = ['bag' => 'Hành trang', 'box' => 'Rương đồ', 'body' => 'Đang mặc'];
            $col = $colMap[$target];
            $label = $labelMap[$target];

            $br = admin_bridge_call('player_delete_item_slot', [
                'player_id' => $pid,
                'target' => $target,
                'slot' => $slot,
                'item_id' => $itemId,
            ], 'POST', $currentUser);
            if (!empty($br['reachable'])) {
                if (admin_bridge_is_ok($br) && is_array($br['data'] ?? null)) {
                    admin_audit_log($actor, 'players', "[LIVE] Xóa ô #{$slot} ({$label}) item #{$itemId} của player #{$pid}");
                    admin_json_response(array_merge(['ok' => true], $br['data']), $br['status']);
                }
                $brStatus = (int)($br['status'] ?? 502);
                if ($brStatus < 400 || $brStatus > 599) {
                    $brStatus = 502;
                }
                admin_json_response([
                    'ok' => false,
                    'mode' => 'live_bridge',
                    'message' => (string)($br['data']['message'] ?? 'Java Bridge từ chối yêu cầu xóa ô vật phẩm (đã hủy ghi trực tiếp DB để tránh lệch RAM/DB).'),
                ], $brStatus);
            }

            $pdo->beginTransaction();
            try {
                $ps = $pdo->prepare('SELECT id, name, items_bag, items_box, items_body FROM player WHERE id = ? LIMIT 1 FOR UPDATE');
                $ps->execute([$pid]);
                $p = $ps->fetch();
                if (!$p) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => 'Không tìm thấy nhân vật.'], 404);
                }
                $slots = nro_decode_items($p[$col]);
                if (!isset($slots[$slot]) || (int)$slots[$slot]['id'] !== $itemId || (int)$slots[$slot]['quantity'] <= 0) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => "Ô đồ #{$slot} đã thay đổi hoặc không còn khớp vật phẩm #{$itemId}."], 409);
                }
                $removedQty = (int)$slots[$slot]['quantity'];
                $slots[$slot] = [
                    'id' => -1,
                    'quantity' => 0,
                    'options' => [],
                    'create_time' => (int)round(microtime(true) * 1000),
                ];
                $encoded = nro_encode_items($slots);
                $up = $pdo->prepare("UPDATE player SET {$col} = ? WHERE id = ?");
                $up->execute([$encoded, $pid]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }
            admin_audit_log($actor, 'players', "[DB] Xóa ô #{$slot} ({$label}) x{$removedQty} item #{$itemId} của {$p['name']} (#{$pid})");
            admin_json_response([
                'ok' => true,
                'message' => "Đã xóa x{$removedQty} vật phẩm #{$itemId} ở ô #{$slot} ({$label}) của {$p['name']}.",
            ]);
        }

        case 'push_item': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $target = trim((string)($in['target'] ?? ''));
            $itemId = (int)($in['item_id'] ?? -1);
            $qty = max(1, min(99999, (int)($in['quantity'] ?? 1)));
            $targetBag = strtolower(trim((string)($in['target_bag'] ?? 'bag'))) === 'box' ? 'box' : 'bag';
            $rawOpts = isset($in['options']) && is_array($in['options']) ? $in['options'] : [];

            if ($target === '' || $itemId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng chọn nhân vật và vật phẩm hợp lệ.'], 422);
            }

            $itStmt = $pdo->prepare('SELECT NAME FROM item_template WHERE id = ? LIMIT 1');
            $itStmt->execute([$itemId]);
            $itemName = $itStmt->fetchColumn();
            if ($itemName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tồn tại vật phẩm ID #{$itemId}."], 422);
            }

            $options = [];
            foreach ($rawOpts as $o) {
                if (!is_array($o)) {
                    continue;
                }
                $oid = isset($o['id']) ? (int)$o['id'] : -1;
                $prm = isset($o['param']) ? (int)$o['param'] : 0;
                if ($oid >= 0) {
                    $options[] = ['id' => $oid, 'param' => $prm];
                }
            }
            if (empty($options)) {
                $bStmt = $pdo->prepare('SELECT Options FROM data_badges WHERE idItem = ? LIMIT 1');
                $bStmt->execute([$itemId]);
                $bRaw = $bStmt->fetchColumn();
                if (is_string($bRaw) && $bRaw !== '') {
                    $bOpts = json_decode($bRaw, true);
                    if (is_array($bOpts)) {
                        $has30 = false;
                        foreach ($bOpts as $bo) {
                            if (is_array($bo) && isset($bo['id']) && (int)$bo['id'] >= 0) {
                                $boid = (int)$bo['id'];
                                $options[] = ['id' => $boid, 'param' => (int)($bo['param'] ?? 0)];
                                if ($boid === 30) {
                                    $has30 = true;
                                }
                            }
                        }
                        if (!empty($options) && !$has30) {
                            $options[] = ['id' => 30, 'param' => 0];
                        }
                    }
                }
            }

            $boxLabel = $targetBag === 'box' ? 'Rương đồ' : 'Hành trang';

            // 1. Ưu tiên gọi Java Live Bridge để đẩy đồ trực tiếp vào RAM (không cần reload SV / out game)
            $bridgePayload = [
                'target' => $target,
                'item_id' => $itemId,
                'quantity' => $qty,
                'target_bag' => $targetBag,
                'options' => $options,
            ];
            $br = admin_bridge_call('player_buff_item', $bridgePayload, 'POST', $currentUser);
            if ($br['reachable'] && is_array($br['data'])) {
                if (!empty($br['data']['ok'])) {
                    $msg = (string)($br['data']['message'] ?? "Đã push x{$qty} [{$itemName}] vào {$boxLabel}.");
                    $isLive = stripos($msg, 'trực tiếp') !== false;
                    admin_audit_log($actor, 'push_item', ($isLive ? '[LIVE ONLINE] ' : '[BRIDGE DB] ') . "x{$qty} {$itemName} (#{$itemId}) -> {$boxLabel} của {$target} | opts=" . json_encode($options));
                    admin_json_response([
                        'ok' => true,
                        'mode' => $isLive ? 'live_online' : 'live_bridge',
                        'message' => $msg,
                    ]);
                }
                admin_json_response([
                    'ok' => false,
                    'mode' => 'live_bridge',
                    'message' => (string)($br['data']['message'] ?? 'Java Bridge từ chối yêu cầu.'),
                ], $br['status'] >= 400 ? $br['status'] : 422);
            }

            // 2. Fallback ghi trực tiếp MySQL chuẩn byte-for-byte WebAdminCodec.encodeItems
            $col = $targetBag === 'box' ? 'items_box' : 'items_bag';
            $pdo->beginTransaction();
            try {
                if (ctype_digit($target)) {
                    $pStmt = $pdo->prepare("SELECT id, name, {$col} FROM player WHERE id = ? OR name = ? LIMIT 1 FOR UPDATE");
                    $pStmt->execute([(int)$target, $target]);
                } else {
                    $pStmt = $pdo->prepare("SELECT id, name, {$col} FROM player WHERE name = ? LIMIT 1 FOR UPDATE");
                    $pStmt->execute([$target]);
                }
                $player = $pStmt->fetch();
                if (!$player) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy nhân vật '{$target}'."], 404);
                }

                $pid = (int)$player['id'];
                $pname = (string)$player['name'];
                $slots = nro_decode_items($player[$col]);
                $now = (int)round(microtime(true) * 1000);
                $placed = false;
                foreach ($slots as &$slot) {
                    if ((int)$slot['id'] < 0) {
                        $slot = [
                            'id' => $itemId,
                            'quantity' => $qty,
                            'options' => $options,
                            'create_time' => $now,
                        ];
                        $placed = true;
                        break;
                    }
                }
                unset($slot);
                if (!$placed) {
                    $slots[] = [
                        'id' => $itemId,
                        'quantity' => $qty,
                        'options' => $options,
                        'create_time' => $now,
                    ];
                }

                $encoded = nro_encode_items($slots);
                $up = $pdo->prepare("UPDATE player SET {$col} = ? WHERE id = ?");
                $up->execute([$encoded, $pid]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }

            admin_audit_log($actor, 'push_item', "[DB FALLBACK] x{$qty} {$itemName} (#{$itemId}) -> {$boxLabel} của {$pname} (#{$pid}) | opts=" . json_encode($options));
            admin_json_response([
                'ok' => true,
                'mode' => 'db_offline',
                'message' => "Đã ghi x{$qty} [{$itemName}] vào {$boxLabel} của {$pname} (#{$pid}) qua DB (Java Live Bridge hiện chưa bật — bật Java Server mới để push Live khi Online).",
            ]);
        }

        case 'player_quick_assets': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $pid = (int)($in['id'] ?? 0);
            $gold = max(0, (int)($in['gold'] ?? 0));
            $gem = max(0, (int)($in['gem'] ?? 0));
            $ruby = max(0, (int)($in['ruby'] ?? 0));
            if ($pid <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID nhân vật không hợp lệ.'], 422);
            }

            $br = admin_bridge_call('player_quick_assets', [
                'id' => $pid,
                'gold' => $gold,
                'gem' => $gem,
                'ruby' => $ruby,
            ], 'POST', $currentUser);
            if ($br['reachable'] && is_array($br['data'])) {
                if (!empty($br['data']['ok'])) {
                    admin_audit_log($actor, 'players', "[LIVE] Sửa Vàng/Ngọc/Hồng ngọc cho #{$pid}: {$gold}/{$gem}/{$ruby}");
                }
                admin_json_response($br['data'], $br['status']);
            }

            $ps = $pdo->prepare('SELECT name, data_inventory FROM player WHERE id = ? LIMIT 1');
            $ps->execute([$pid]);
            $p = $ps->fetch();
            if (!$p) {
                admin_json_response(['ok' => false, 'message' => 'Không tìm thấy nhân vật.'], 404);
            }
            $newInv = nro_encode_inventory($gold, $gem, $ruby, $p['data_inventory']);
            $up = $pdo->prepare('UPDATE player SET data_inventory = ? WHERE id = ?');
            $up->execute([$newInv, $pid]);
            admin_audit_log($actor, 'players', "[DB] Sửa Vàng/Ngọc/Hồng ngọc cho {$p['name']} (#{$pid}): {$gold}/{$gem}/{$ruby}");
            admin_json_response(['ok' => true, 'mode' => 'db_offline', 'message' => "Đã cập nhật Vàng / Ngọc / Hồng ngọc cho {$p['name']} (chế độ DB)."]);
        }

        case 'server_scan_item': {
            $itemId = (int)($in['item_id'] ?? -1);
            if ($itemId < 0) {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập ID vật phẩm cần quét.'], 422);
            }
            $itStmt = $pdo->prepare('SELECT NAME, icon_id FROM item_template WHERE id = ? LIMIT 1');
            $itStmt->execute([$itemId]);
            $itRow = $itStmt->fetch();
            $itemName = $itRow ? (string)$itRow['NAME'] : ('Item #' . $itemId);
            $itemIcon = $itRow ? (int)$itRow['icon_id'] : -1;

            $found = [];
            $grandTotal = 0;
            $lastId = -1;
            $scanStmt = $pdo->prepare('SELECT id, name, items_bag, items_box, items_body FROM player WHERE id > ? ORDER BY id ASC LIMIT 500');
            while (true) {
                $scanStmt->execute([$lastId]);
                $rows = $scanStmt->fetchAll(PDO::FETCH_ASSOC);
                if (empty($rows)) {
                    break;
                }
                foreach ($rows as $r) {
                    $lastId = (int)$r['id'];
                    $bagCnt = 0;
                    $boxCnt = 0;
                    $bodyCnt = 0;
                    foreach (nro_decode_items($r['items_bag']) as $s) {
                        if ($s['id'] === $itemId && $s['quantity'] > 0) $bagCnt += $s['quantity'];
                    }
                    foreach (nro_decode_items($r['items_box']) as $s) {
                        if ($s['id'] === $itemId && $s['quantity'] > 0) $boxCnt += $s['quantity'];
                    }
                    foreach (nro_decode_items($r['items_body']) as $s) {
                        if ($s['id'] === $itemId && $s['quantity'] > 0) $bodyCnt += $s['quantity'];
                    }
                    $total = $bagCnt + $boxCnt + $bodyCnt;
                    if ($total > 0) {
                        $grandTotal += $total;
                        $found[] = [
                            'player_id' => (int)$r['id'],
                            'player_name' => (string)$r['name'],
                            'bag' => $bagCnt,
                            'box' => $boxCnt,
                            'body' => $bodyCnt,
                            'total' => $total,
                        ];
                    }
                }
                if (count($rows) < 500) {
                    break;
                }
            }
            usort($found, static fn($a, $b) => $b['total'] <=> $a['total']);
            admin_json_response([
                'ok' => true,
                'item_id' => $itemId,
                'item_name' => $itemName,
                'icon_id' => $itemIcon,
                'grand_total' => $grandTotal,
                'holders' => $found,
            ]);
        }

        case 'server_revoke_item': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $itemId = (int)($in['item_id'] ?? -1);
            $pid = (int)($in['player_id'] ?? 0);
            if ($itemId < 0 || $pid <= 0) {
                admin_json_response(['ok' => false, 'message' => 'Thiếu item_id hoặc player_id.'], 422);
            }

            $br = admin_bridge_call('server_revoke_item', [
                'item_id' => $itemId,
                'player_id' => $pid,
                'player_ids' => $pid > 0 ? [$pid] : [],
            ], 'POST', $currentUser);
            if (!empty($br['reachable'])) {
                if (admin_bridge_is_ok($br) && is_array($br['data'] ?? null)) {
                    admin_audit_log($actor, 'scan', "[LIVE] Thu hồi item #{$itemId} của player #{$pid}");
                    admin_json_response(array_merge(['ok' => true], $br['data']), $br['status']);
                }
                $brStatus = (int)($br['status'] ?? 502);
                if ($brStatus < 400 || $brStatus > 599) {
                    $brStatus = 502;
                }
                admin_json_response([
                    'ok' => false,
                    'mode' => 'live_bridge',
                    'message' => (string)($br['data']['message'] ?? 'Java Bridge từ chối yêu cầu thu hồi vật phẩm (đã hủy ghi trực tiếp DB để tránh lệch RAM/DB).'),
                ], $brStatus);
            }

            $pdo->beginTransaction();
            try {
                $ps = $pdo->prepare('SELECT id, name, items_bag, items_box, items_body FROM player WHERE id = ? LIMIT 1 FOR UPDATE');
                $ps->execute([$pid]);
                $p = $ps->fetch();
                if (!$p) {
                    $pdo->rollBack();
                    admin_json_response(['ok' => false, 'message' => 'Không tìm thấy nhân vật.'], 404);
                }
                $removed = 0;
                $now = (int)round(microtime(true) * 1000);
                $cols = [];
                foreach (['items_bag', 'items_box', 'items_body'] as $col) {
                    $slots = nro_decode_items($p[$col]);
                    foreach ($slots as &$s) {
                        if ($s['id'] === $itemId && $s['quantity'] > 0) {
                            $removed += $s['quantity'];
                            $s = ['id' => -1, 'quantity' => 0, 'options' => [], 'create_time' => $now];
                        }
                    }
                    unset($s);
                    $cols[$col] = nro_encode_items($slots);
                }
                $up = $pdo->prepare('UPDATE player SET items_bag = ?, items_box = ?, items_body = ? WHERE id = ?');
                $up->execute([$cols['items_bag'], $cols['items_box'], $cols['items_body'], $pid]);
                $pdo->commit();
            } catch (Throwable $e) {
                if ($pdo->inTransaction()) {
                    $pdo->rollBack();
                }
                throw $e;
            }
            admin_audit_log($actor, 'scan', "[DB] Thu hồi x{$removed} item #{$itemId} của {$p['name']} (#{$pid})");
            admin_json_response(['ok' => true, 'removed' => $removed, 'message' => "Đã thu hồi x{$removed} vật phẩm #{$itemId} từ {$p['name']}."]);
        }

        case 'accounts_list': {
            $q = trim((string)($in['q'] ?? ''));
            $sql = 'SELECT a.id, a.username, a.email, a.vnd, a.tongnap, a.thoi_vang, a.vip, a.ban, a.is_admin, ' .
                   'a.active, a.last_time_login, p.name AS player_name, p.head AS player_head ' .
                   'FROM account a LEFT JOIN player p ON p.account_id = a.id ';
            $params = [];
            if ($q !== '') {
                if (ctype_digit($q)) {
                    $sql .= 'WHERE a.id = ? OR a.username LIKE ? OR p.name LIKE ? ';
                    $params = [(int)$q, '%' . $q . '%', '%' . $q . '%'];
                } else {
                    $sql .= 'WHERE a.username LIKE ? OR a.email LIKE ? OR p.name LIKE ? ';
                    $params = ['%' . $q . '%', '%' . $q . '%', '%' . $q . '%'];
                }
            }
            $sql .= 'ORDER BY a.id DESC LIMIT 60';
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            admin_json_response(['ok' => true, 'accounts' => $stmt->fetchAll()]);
        }

        case 'account_update': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID tài khoản không hợp lệ.'], 422);
            }
            $vnd = max(0, (int)($in['vnd'] ?? 0));
            $tongnap = max(0, (int)($in['tongnap'] ?? 0));
            $thoiVang = max(0, (int)($in['thoi_vang'] ?? 0));
            $vip = max(0, min(20, (int)($in['vip'] ?? 0)));
            $ban = !empty($in['ban']) ? 1 : 0;
            $isAdmin = !empty($in['is_admin']) ? 1 : 0;

            if ($id === (int)$currentUser['id'] && ($ban === 1 || $isAdmin === 0)) {
                admin_json_response(['ok' => false, 'message' => 'Không thể tự khóa hoặc tự gỡ quyền Admin của chính mình.'], 422);
            }

            $up = $pdo->prepare('UPDATE account SET vnd = ?, tongnap = ?, thoi_vang = ?, vip = ?, ban = ?, is_admin = ? WHERE id = ?');
            $up->execute([$vnd, $tongnap, $thoiVang, $vip, $ban, $isAdmin, $id]);
            admin_audit_log($actor, 'accounts', "Cập nhật account #{$id} (vnd={$vnd}, tongnap={$tongnap}, thoi_vang={$thoiVang}, vip={$vip}, ban={$ban}, is_admin={$isAdmin})");
            admin_json_response(['ok' => true, 'message' => "Đã cập nhật tài khoản #{$id}."]);
        }

        case 'resolve_items_json': {
            $raw = trim((string)($in['detail'] ?? ''));
            if ($raw === '') {
                admin_json_response(['ok' => true, 'items' => []]);
            }
            $parsed = json_decode($raw, true);
            if (json_last_error() !== JSON_ERROR_NONE || !is_array($parsed)) {
                admin_json_response(['ok' => false, 'message' => 'JSON không hợp lệ: ' . json_last_error_msg()], 422);
            }
            $items = admin_enrich_giftcode_items($pdo, $parsed);
            admin_json_response(['ok' => true, 'items' => $items]);
        }

        case 'giftcodes_list': {
            $rows = $pdo->query('SELECT id, code, count_left, detail, datecreate, expired FROM giftcode ORDER BY id DESC LIMIT 100')->fetchAll();
            foreach ($rows as &$r) {
                $parsed = json_decode((string)$r['detail'], true);
                $r['items_preview'] = is_array($parsed) ? admin_enrich_giftcode_items($pdo, $parsed) : [];
            }
            unset($r);
            admin_json_response(['ok' => true, 'giftcodes' => $rows]);
        }

        case 'giftcode_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            $code = trim((string)($in['code'] ?? ''));
            $countLeft = max(-1, (int)($in['count_left'] ?? 100));
            $detail = trim((string)($in['detail'] ?? '[]'));
            $expiredRaw = trim((string)($in['expired'] ?? '2037-12-31 17:00:00'));

            if ($code === '') {
                admin_json_response(['ok' => false, 'message' => 'Mã Giftcode không được để trống.'], 422);
            }
            $expired = admin_normalize_datetime($expiredRaw);
            if ($expired === null) {
                admin_json_response(['ok' => false, 'message' => 'Ngày hết hạn không hợp lệ. Vui lòng chọn lại trên bộ chọn ngày giờ.'], 422);
            }
            $parsedDetail = json_decode($detail, true);
            if (json_last_error() !== JSON_ERROR_NONE || !is_array($parsedDetail)) {
                admin_json_response(['ok' => false, 'message' => 'Nội dung JSON detail không hợp lệ.'], 422);
            }
            $detailNormalized = json_encode(array_values($parsedDetail), JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

            if ($id > 0) {
                $up = $pdo->prepare('UPDATE giftcode SET code = ?, count_left = ?, detail = ?, expired = ? WHERE id = ?');
                $up->execute([$code, $countLeft, $detailNormalized, $expired, $id]);
                admin_audit_log($actor, 'giftcode', "Sửa giftcode #{$id} ({$code}, hạn={$expired})");
                $msg = "Đã cập nhật giftcode [{$code}] (hết hạn: {$expired}).";
            } else {
                $ins = $pdo->prepare('INSERT INTO giftcode (code, count_left, detail, expired) VALUES (?, ?, ?, ?)');
                $ins->execute([$code, $countLeft, $detailNormalized, $expired]);
                admin_audit_log($actor, 'giftcode', "Tạo mới giftcode ({$code}, lượt={$countLeft}, hạn={$expired})");
                $msg = "Đã tạo giftcode [{$code}] (hết hạn: {$expired}).";
            }
            // Reload nóng nếu bridge online
            admin_bridge_call('reload_giftcode', [], 'POST', $currentUser);
            admin_json_response(['ok' => true, 'expired' => $expired, 'message' => $msg]);
        }

        case 'giftcode_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID giftcode không hợp lệ.'], 422);
            }
            $del = $pdo->prepare('DELETE FROM giftcode WHERE id = ?');
            $del->execute([$id]);
            admin_audit_log($actor, 'giftcode', "Xóa giftcode #{$id}");
            admin_bridge_call('reload_giftcode', [], 'POST', $currentUser);
            admin_json_response(['ok' => true, 'message' => "Đã xóa giftcode #{$id}."]);
        }

        case 'live_op': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $op = trim((string)($in['op'] ?? ''));
            $allowed = ['broadcast_notify', 'reload_shop', 'reload_giftcode', 'reload_npc', 'gc_ram', 'start_maintenance'];
            if (!in_array($op, $allowed, true)) {
                admin_json_response(['ok' => false, 'message' => 'Lệnh Live Ops không hợp lệ.'], 422);
            }
            $payload = ['cmd' => $op];
            if ($op === 'broadcast_notify') {
                $payload['text'] = trim((string)($in['message'] ?? ''));
                if ($payload['text'] === '') {
                    admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập nội dung thông báo.'], 422);
                }
            }
            if ($op === 'start_maintenance') {
                $payload['seconds'] = max(10, min(3600, (int)($in['seconds'] ?? 60)));
            }
            $br = admin_bridge_call('server_runtime_action', $payload, 'POST', $currentUser);
            if (!$br['reachable']) {
                admin_json_response(['ok' => false, 'message' => 'Java Live Bridge hiện chưa chạy. Hãy khởi động bản Server Java đã build lại để dùng Live Ops.'], 503);
            }
            admin_audit_log($actor, 'live_ops', "Chạy lệnh {$op}");
            admin_json_response($br['data'] ?? ['ok' => false, 'message' => 'Bridge không phản hồi.'], $br['status']);
        }

        case 'bosses_list': {
            $q = trim((string)($in['q'] ?? ''));
            $state = strtolower(trim((string)($in['state'] ?? 'all')));
            if (!in_array($state, ['all', 'alive', 'rest'], true)) {
                $state = 'all';
            }

            $health = admin_bridge_health();
            if ($health['online']) {
                $br = admin_bridge_call('bosses_list', ['q' => $q, 'state' => $state], 'GET', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $onlinePlayers = [];
                    $ov = admin_bridge_call('dashboard_overview', [], 'GET', $currentUser);
                    if (admin_bridge_is_ok($ov) && !empty($ov['data']['server']['online_list']) && is_array($ov['data']['server']['online_list'])) {
                        $onlinePlayers = $ov['data']['server']['online_list'];
                    }
                    admin_json_response([
                        'ok' => true,
                        'bridge_online' => true,
                        'stats' => is_array($br['data']['stats'] ?? null)
                            ? $br['data']['stats']
                            : ['total' => 0, 'alive_on_map' => 0, 'resting' => 0, 'ratio_reward' => 10],
                        'spawnable' => is_array($br['data']['spawnable'] ?? null) ? $br['data']['spawnable'] : [],
                        'rows' => is_array($br['data']['rows'] ?? null) ? $br['data']['rows'] : [],
                        'online_players' => $onlinePlayers,
                    ]);
                }
            }

            admin_json_response([
                'ok' => true,
                'bridge_online' => false,
                'message' => 'Java Live Bridge đang tắt — khởi động bản Server Java đã build JDK 17 để xem & điều khiển Boss live.',
                'stats' => [
                    'total' => 0,
                    'alive_on_map' => 0,
                    'resting' => 0,
                    'ratio_reward' => 10,
                ],
                'spawnable' => [],
                'rows' => [],
                'online_players' => [],
            ]);
        }

        case 'boss_action': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $cmd = strtolower(trim((string)($in['cmd'] ?? '')));
            $allowedCmds = [
                'respawn',
                'heal',
                'teleport',
                'leave',
                'respawn_all_rest',
                'set_ratio',
                'spawn',
                'spawn_new',
                'pull_player',
            ];
            if (!in_array($cmd, $allowedCmds, true)) {
                admin_json_response(['ok' => false, 'message' => 'Lệnh Boss không hợp lệ: ' . $cmd], 422);
            }

            $bridgeCmd = ($cmd === 'spawn') ? 'spawn_new' : $cmd;
            $payload = ['cmd' => $bridgeCmd];
            $logDetail = $cmd;

            switch ($cmd) {
                case 'respawn':
                case 'heal':
                case 'leave': {
                    $uid = (int)($in['uid'] ?? 0);
                    if ($uid === 0) {
                        admin_json_response(['ok' => false, 'message' => 'Thiếu UID Boss hợp lệ.'], 422);
                    }
                    $payload['uid'] = $uid;
                    $logDetail = "{$cmd} uid={$uid}";
                    break;
                }
                case 'teleport': {
                    $uid = (int)($in['uid'] ?? 0);
                    $mapId = isset($in['map_id']) && $in['map_id'] !== '' ? (int)$in['map_id'] : -1;
                    $zoneId = max(0, (int)($in['zone_id'] ?? 0));
                    $announce = !array_key_exists('announce', $in) || admin_parse_bool($in['announce'], true);
                    if ($uid === 0 || $mapId < 0) {
                        admin_json_response(['ok' => false, 'message' => 'Vui lòng cung cấp UID Boss và Map ID hợp lệ.'], 422);
                    }
                    $payload['uid'] = $uid;
                    $payload['map_id'] = $mapId;
                    $payload['zone_id'] = $zoneId;
                    $payload['announce'] = $announce;
                    $logDetail = "teleport uid={$uid} -> map={$mapId} zone={$zoneId}";
                    break;
                }
                case 'respawn_all_rest': {
                    $announce = !array_key_exists('announce', $in) || admin_parse_bool($in['announce'], true);
                    $payload['announce'] = $announce;
                    $logDetail = 'respawn_all_rest';
                    break;
                }
                case 'set_ratio': {
                    $ratio = max(0, min(100, (int)($in['ratio_reward'] ?? $in['ratio'] ?? 10)));
                    $payload['ratio_reward'] = $ratio;
                    $logDetail = "set_ratio ratio_reward={$ratio}";
                    break;
                }
                case 'spawn':
                case 'spawn_new': {
                    if (!isset($in['boss_id']) || $in['boss_id'] === '' || (int)$in['boss_id'] === 0) {
                        admin_json_response(['ok' => false, 'message' => 'Vui lòng chọn loại Boss cần triệu hồi (boss_id).'], 422);
                    }
                    $bossId = (int)$in['boss_id'];
                    $count = max(1, min(10, (int)($in['count'] ?? 1)));
                    $payload['boss_id'] = $bossId;
                    $payload['count'] = $count;
                    if (isset($in['map_id']) && $in['map_id'] !== '' && $in['map_id'] !== null && (int)$in['map_id'] >= 0) {
                        $payload['map_id'] = (int)$in['map_id'];
                        $payload['zone_id'] = max(0, (int)($in['zone_id'] ?? 0));
                    }
                    $logDetail = "spawn boss_id={$bossId} x{$count}"
                        . (isset($payload['map_id']) ? " map={$payload['map_id']} zone={$payload['zone_id']}" : '');
                    break;
                }
                case 'pull_player': {
                    $uid = (int)($in['uid'] ?? 0);
                    $pullAll = admin_parse_bool($in['pull_all'] ?? false, false);
                    $playerTarget = trim((string)($in['player_target'] ?? ''));
                    if ($uid === 0) {
                        admin_json_response(['ok' => false, 'message' => 'Thiếu UID Boss hợp lệ.'], 422);
                    }
                    if (!$pullAll && $playerTarget === '') {
                        admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập tên / ID người chơi hoặc chọn kéo tất cả người chơi đang Online.'], 422);
                    }
                    $payload['uid'] = $uid;
                    $payload['pull_all'] = $pullAll;
                    $payload['player_target'] = $pullAll ? 'all_online' : $playerTarget;
                    $logDetail = "pull_player uid={$uid} target=" . ($pullAll ? 'ALL_ONLINE' : $playerTarget);
                    break;
                }
            }

            $br = admin_bridge_call('boss_action', $payload, 'POST', $currentUser);
            if (!$br['reachable']) {
                admin_json_response([
                    'ok' => false,
                    'message' => 'Java Live Bridge hiện đang tắt — không thể thực thi lệnh Boss. Vui lòng khởi động Server Java (JDK 17) có Live Bridge.',
                ], 503);
            }

            $resData = is_array($br['data']) ? $br['data'] : ['ok' => false, 'message' => 'Java Bridge không phản hồi hợp lệ.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            $resMsg = (string)($resData['message'] ?? '');
            admin_audit_log($actor, 'bosses', $logDetail . ($resMsg !== '' ? (' | ' . $resMsg) : ''));
            admin_json_response($resData, $br['status']);
        }

        case 'events_get': {
            $health = admin_bridge_health();
            $bridgeEvents = null;
            $bridgeSynced = false;
            $bridgePath = null;
            $bridgeUpdatedAt = null;
            if ($health['online']) {
                $br = admin_bridge_call('events_get', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($br) && isset($br['data']['config']['events']) && is_array($br['data']['config']['events'])) {
                    $bridgeEvents = $br['data']['config']['events'];
                    $bridgeSynced = true;
                    if (!empty($br['data']['config']['path'])) {
                        $bridgePath = (string)$br['data']['config']['path'];
                    }
                    if (!empty($br['data']['config']['updated_at'])) {
                        $bridgeUpdatedAt = (string)$br['data']['config']['updated_at'];
                    }
                    if (function_exists('web_events_save_db_state')) {
                        web_events_save_db_state($pdo, $bridgeEvents, 'live_bridge', $bridgeUpdatedAt);
                    }
                }
            }
            $state = admin_read_events_state($bridgeEvents, $bridgeSynced, $bridgePath);
            if ($bridgeUpdatedAt !== null && ($state['updated_at'] === null || $bridgeSynced)) {
                $state['updated_at'] = $bridgeUpdatedAt;
            }
            admin_json_response(array_merge(['ok' => true], $state));
        }

        case 'events_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $incoming = isset($in['events']) && is_array($in['events']) ? $in['events'] : null;
            if ($incoming === null) {
                admin_json_response(['ok' => false, 'message' => 'Thiếu dữ liệu cấu hình sự kiện (events).'], 422);
            }

            $defs = admin_event_definitions();
            $health = admin_bridge_health();
            $bridgeBefore = null;
            if ($health['online']) {
                $brGet = admin_bridge_call('events_get', [], 'GET', $currentUser);
                if (admin_bridge_is_ok($brGet) && isset($brGet['data']['config']['events']) && is_array($brGet['data']['config']['events'])) {
                    $bridgeBefore = $brGet['data']['config']['events'];
                }
            }
            $currentState = admin_read_events_state($bridgeBefore, $bridgeBefore !== null);
            $cleanEvents = [];
            $changes = [];
            $enabledMain = [];
            foreach ($defs as $key => $meta) {
                $oldVal = !empty($currentState['events'][$key]);
                $newVal = array_key_exists($key, $incoming) ? admin_parse_bool($incoming[$key], $oldVal) : $oldVal;
                $cleanEvents[$key] = $newVal;
                if ($newVal && empty($meta['parallel'])) {
                    $enabledMain[] = $meta['label'];
                }
                if ($newVal !== $oldVal) {
                    $changes[] = $meta['label'] . ': ' . ($newVal ? 'BẬT' : 'TẮT');
                }
            }

            if (count($enabledMain) > 1) {
                admin_json_response([
                    'ok' => false,
                    'message' => 'Chỉ được phép bật tối đa 1 sự kiện chính tại một thời điểm (đang chọn: ' . implode(', ', $enabledMain) . '). Chỉ riêng Đua Top Nạp được bật song song.',
                ], 422);
            }

            $path = admin_event_config_path();
            $bridgeSynced = false;
            $bridgeUpdatedAt = null;

            // Uu tien goi Java Live Bridge TRUOC (tranh loi 500 khi XAMPP khong co quyen ghi thu muc Desktop)
            if ($health['online']) {
                $br = admin_bridge_call('events_save', ['events' => $cleanEvents], 'POST', $currentUser);
                if (admin_bridge_is_ok($br)) {
                    $bridgeSynced = true;
                    if (!empty($br['data']['config']['path'])) {
                        $path = (string)$br['data']['config']['path'];
                    }
                    if (!empty($br['data']['config']['updated_at'])) {
                        $bridgeUpdatedAt = (string)$br['data']['config']['updated_at'];
                    }
                }
            }

            $fileSaved = false;
            if (!$bridgeSynced) {
                if (!admin_write_events_file($path, $cleanEvents)) {
                    error_log('[NROWEB ADMIN EVENTS] Failed to write event config file: ' . $path);
                    admin_json_response([
                        'ok' => false,
                        'message' => 'Không thể lưu cấu hình sự kiện (Java Bridge offline và không ghi được file cấu hình).',
                    ], 500);
                }
                $fileSaved = true;
            } else {
                // Best-effort dong bo file neu PHP co quyen ghi cung duong dan
                $localPath = admin_event_config_path();
                if (is_writable($localPath) || (!is_file($localPath) && is_writable(dirname($localPath)))) {
                    @admin_write_events_file($localPath, $cleanEvents);
                    $fileSaved = true;
                }
            }

            if (function_exists('web_events_save_db_state')) {
                // Giữ nguyên các cờ Sprint 6–9 không nằm trong admin_event_definitions() để tránh ghi đè về false
                $dbEventsToSave = [];
                if (function_exists('web_events_load_db_state')) {
                    $existingDb = web_events_load_db_state($pdo);
                    if (is_array($existingDb['events'] ?? null)) {
                        $dbEventsToSave = $existingDb['events'];
                    }
                }
                if (is_array($bridgeBefore)) {
                    foreach ($bridgeBefore as $bk => $bv) {
                        if (!isset($defs[$bk])) {
                            $dbEventsToSave[$bk] = admin_parse_bool($bv, (bool)($dbEventsToSave[$bk] ?? false));
                        }
                    }
                }
                foreach ($cleanEvents as $ck => $cv) {
                    $dbEventsToSave[$ck] = $cv;
                }
                web_events_save_db_state($pdo, $dbEventsToSave, $bridgeSynced ? 'live_bridge' : 'admin_panel', $bridgeUpdatedAt ?? date('Y-m-d H:i:s'));
            }

            $changeText = !empty($changes)
                ? (' (' . implode(', ', $changes) . ')')
                : ' (giữ nguyên trạng thái hiện tại)';
            $msg = $bridgeSynced
                ? ('Đã lưu & áp dụng trực tiếp vào Java Runtime' . $changeText . '.')
                : ('Đã lưu event_config.properties (Java Live Bridge đang tắt — sẽ áp dụng khi khởi động lại Server)' . $changeText . '.');

            admin_audit_log($actor, 'events', ($bridgeSynced ? '[LIVE] ' : '[FILE] ') . $msg);
            $newState = admin_read_events_state($cleanEvents, $bridgeSynced, $path);
            if ($bridgeUpdatedAt !== null) {
                $newState['updated_at'] = $bridgeUpdatedAt;
            }
            admin_json_response(array_merge([
                'ok' => true,
                'message' => $msg,
                'changes' => $changes,
                'file_saved' => $fileSaved,
            ], $newState));
        }

        case 'badges_list': {
            $q = trim((string)($in['q'] ?? ''));
            $sql = 'SELECT b.id, b.idEffect, b.idItem, b.NAME, b.Options, it.NAME AS item_name, it.icon_id ' .
                   'FROM data_badges b ' .
                   'LEFT JOIN item_template it ON it.id = b.idItem ';
            $params = [];
            if ($q !== '') {
                $like = '%' . $q . '%';
                if (ctype_digit($q)) {
                    $num = (int)$q;
                    $sql .= 'WHERE b.NAME LIKE ? OR b.id = ? OR b.idEffect = ? OR b.idItem = ? OR it.NAME LIKE ? ';
                    $params = [$like, $num, $num, $num, $like];
                } else {
                    $sql .= 'WHERE b.NAME LIKE ? OR it.NAME LIKE ? ';
                    $params = [$like, $like];
                }
            }
            $sql .= 'ORDER BY b.id ASC';
            $stmt = $pdo->prepare($sql);
            $stmt->execute($params);
            $rawRows = $stmt->fetchAll();

            $optIds = [];
            $decodedOptsByRow = [];
            foreach ($rawRows as $idx => $r) {
                $parsed = json_decode((string)($r['Options'] ?? '[]'), true);
                if (!is_array($parsed)) {
                    $parsed = [];
                }
                $decodedOptsByRow[$idx] = $parsed;
                foreach ($parsed as $o) {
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
                foreach ($pdo->query("SELECT id, NAME FROM item_option_template WHERE id IN ($inOids)")->fetchAll() as $or) {
                    $optMeta[(int)$or['id']] = (string)$or['NAME'];
                }
            }

            $rows = [];
            foreach ($rawRows as $idx => $r) {
                $optsParsed = [];
                foreach ($decodedOptsByRow[$idx] as $o) {
                    if (!is_array($o)) {
                        continue;
                    }
                    $oid = isset($o['id']) ? (int)$o['id'] : (isset($o['option_id']) ? (int)$o['option_id'] : -1);
                    if ($oid < 0) {
                        continue;
                    }
                    $param = (int)($o['param'] ?? 0);
                    $tpl = $optMeta[$oid] ?? ('Option #' . $oid);
                    $label = strpos($tpl, '#') !== false
                        ? str_replace('#', (string)$param, $tpl)
                        : ($tpl . ' (' . $param . ')');
                    $optsParsed[] = [
                        'id' => $oid,
                        'param' => $param,
                        'name' => $tpl,
                        'tpl_name' => $tpl,
                        'label' => $label,
                    ];
                }
                $rows[] = [
                    'id' => (int)$r['id'],
                    'idEffect' => (int)$r['idEffect'],
                    'idItem' => (int)$r['idItem'],
                    'NAME' => (string)$r['NAME'],
                    'item_name' => $r['item_name'] !== null ? (string)$r['item_name'] : '',
                    'icon_id' => $r['icon_id'] !== null ? (int)$r['icon_id'] : -1,
                    'Options' => (string)($r['Options'] ?? '[]'),
                    'options_parsed' => $optsParsed,
                ];
            }

            admin_json_response([
                'ok' => true,
                'rows' => $rows,
                'total' => count($rows),
            ]);
        }

        case 'badge_save': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            $name = trim((string)($in['NAME'] ?? $in['name'] ?? ''));
            $idEffect = (int)($in['idEffect'] ?? $in['id_effect'] ?? 0);
            $idItem = (int)($in['idItem'] ?? $in['id_item'] ?? -1);

            if ($name === '') {
                admin_json_response(['ok' => false, 'message' => 'Tên danh hiệu không được để trống.'], 422);
            }

            $rawOpts = $in['options'] ?? ($in['Options'] ?? []);
            if (is_string($rawOpts)) {
                $decodedOpts = json_decode($rawOpts, true);
                if (json_last_error() !== JSON_ERROR_NONE || !is_array($decodedOpts)) {
                    admin_json_response(['ok' => false, 'message' => 'Định dạng JSON Options không hợp lệ.'], 422);
                }
                $rawOpts = $decodedOpts;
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
                $param = (int)($o['param'] ?? 0);
                $cleanOpts[] = [
                    'id' => $oid,
                    'param' => $param,
                ];
            }
            $optJson = json_encode($cleanOpts, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

            if ($id > 0) {
                $chk = $pdo->prepare('SELECT id FROM data_badges WHERE id = ? LIMIT 1');
                $chk->execute([$id]);
                if (!$chk->fetchColumn()) {
                    admin_json_response(['ok' => false, 'message' => "Không tìm thấy danh hiệu #{$id}."], 404);
                }
                $up = $pdo->prepare('UPDATE data_badges SET idEffect = ?, idItem = ?, NAME = ?, Options = ? WHERE id = ?');
                $up->execute([$idEffect, $idItem, $name, $optJson, $id]);
                admin_audit_log($actor, 'badges', "Cập nhật Danh hiệu #{$id} ({$name}, idEffect={$idEffect}, idItem={$idItem})");
                $msg = "Đã cập nhật danh hiệu '{$name}' (#{$id}).";
            } else {
                $ins = $pdo->prepare('INSERT INTO data_badges (idEffect, idItem, NAME, Options) VALUES (?, ?, ?, ?)');
                $ins->execute([$idEffect, $idItem, $name, $optJson]);
                $id = (int)$pdo->lastInsertId();
                admin_audit_log($actor, 'badges', "Thêm Danh hiệu mới #{$id} ({$name}, idEffect={$idEffect}, idItem={$idItem})");
                $msg = "Đã thêm danh hiệu mới '{$name}' (#{$id}).";
            }

            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => $msg,
            ]);
        }

        case 'badge_delete': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $id = (int)($in['id'] ?? 0);
            if ($id <= 0) {
                admin_json_response(['ok' => false, 'message' => 'ID danh hiệu không hợp lệ.'], 422);
            }
            $chk = $pdo->prepare('SELECT NAME FROM data_badges WHERE id = ? LIMIT 1');
            $chk->execute([$id]);
            $badgeName = $chk->fetchColumn();
            if ($badgeName === false) {
                admin_json_response(['ok' => false, 'message' => "Không tìm thấy danh hiệu #{$id}."], 404);
            }
            $del = $pdo->prepare('DELETE FROM data_badges WHERE id = ?');
            $del->execute([$id]);
            admin_audit_log($actor, 'badges', "Xóa Danh hiệu #{$id} ({$badgeName})");
            admin_json_response([
                'ok' => true,
                'id' => $id,
                'message' => "Đã xóa danh hiệu #{$id} ({$badgeName}).",
            ]);
        }

        case 'aura_action': {
            if ($method !== 'POST') {
                admin_json_response(['ok' => false, 'message' => 'Chỉ hỗ trợ POST.'], 405);
            }
            $playerId = isset($in['player_id']) && $in['player_id'] !== '' ? (int)$in['player_id'] : 0;
            $playerName = trim((string)($in['player_name'] ?? ''));
            if ($playerId <= 0 && $playerName === '') {
                admin_json_response(['ok' => false, 'message' => 'Vui lòng nhập ID hoặc tên nhân vật đang Online.'], 422);
            }
            $mode = strtolower(trim((string)($in['mode'] ?? 'full')));
            $allowedModes = ['full', 'single', 'mix', 'auto', 'off'];
            if (!in_array($mode, $allowedModes, true)) {
                admin_json_response(['ok' => false, 'message' => 'Chế độ aura không hợp lệ: ' . $mode], 422);
            }

            $payload = ['mode' => $mode];
            if ($playerId > 0) {
                $payload['player_id'] = $playerId;
            }
            if ($playerName !== '') {
                $payload['player_name'] = $playerName;
            }

            if ($mode === 'full') {
                $auraId = isset($in['aura_id']) ? (int)$in['aura_id'] : 0;
                if ($auraId < 285 || $auraId > 294) {
                    admin_json_response(['ok' => false, 'message' => 'aura_id phải nằm trong khoảng 285–294.'], 422);
                }
                $payload['aura_id'] = $auraId;
            } elseif ($mode === 'single') {
                $auraId = isset($in['aura_id']) ? (int)$in['aura_id'] : 0;
                if ($auraId < 285 || $auraId > 314) {
                    admin_json_response(['ok' => false, 'message' => 'aura_id ở chế độ single phải nằm trong khoảng 285–314.'], 422);
                }
                $layer = isset($in['layer']) ? (int)$in['layer'] : 0;
                if ($layer < 0 || $layer > 2) {
                    admin_json_response(['ok' => false, 'message' => 'layer phải là 0, 1 hoặc 2.'], 422);
                }
                $payload['aura_id'] = $auraId;
                $payload['layer'] = $layer;
            } elseif ($mode === 'mix') {
                $ringId = isset($in['ring_id']) && $in['ring_id'] !== '' ? (int)$in['ring_id'] : -1;
                $auraId = isset($in['aura_id']) && $in['aura_id'] !== '' ? (int)$in['aura_id'] : 0;
                $frontId = isset($in['front_id']) && $in['front_id'] !== '' ? (int)$in['front_id'] : -1;
                if ($ringId === 0) {
                    $ringId = -1;
                }
                if ($auraId === -1) {
                    $auraId = 0;
                }
                if ($frontId === 0) {
                    $frontId = -1;
                }
                if ($ringId !== -1 && ($ringId < 305 || $ringId > 314)) {
                    admin_json_response(['ok' => false, 'message' => 'ring_id (Vòng Trận Pháp) phải là 0/-1 hoặc 305–314.'], 422);
                }
                if ($auraId !== 0 && ($auraId < 285 || $auraId > 294)) {
                    admin_json_response(['ok' => false, 'message' => 'aura_id (Lửa Sau Lưng) phải là 0/-1 hoặc 285–294.'], 422);
                }
                if ($frontId !== -1 && ($frontId < 295 || $frontId > 304)) {
                    admin_json_response(['ok' => false, 'message' => 'front_id (Tia Sét Trước Mặt) phải là 0/-1 hoặc 295–304.'], 422);
                }
                if ($ringId === -1 && $auraId === 0 && $frontId === -1) {
                    admin_json_response(['ok' => false, 'message' => 'Chọn ít nhất 1 lớp (Vòng / Lửa / Tia Sét) để phối lớp.'], 422);
                }
                $payload['ring_id'] = $ringId;
                $payload['aura_id'] = $auraId;
                $payload['front_id'] = $frontId;
            }

            $br = admin_bridge_call('player_set_aura', $payload, 'POST', $currentUser);
            if (!$br['reachable']) {
                admin_json_response([
                    'ok' => false,
                    'message' => 'Java Live Bridge hiện đang tắt — không thể điều khiển Hào Quang Live.',
                ], 503);
            }

            $resData = is_array($br['data']) ? $br['data'] : ['ok' => false, 'message' => 'Java Bridge không phản hồi hợp lệ.'];
            $resData['ok'] = admin_bridge_is_ok($br);
            $targetLabel = $playerName !== '' ? $playerName : ('#' . $playerId);
            $resMsg = (string)($resData['message'] ?? '');
            admin_audit_log(
                $actor,
                'aura',
                "aura_action mode={$mode} target={$targetLabel}"
                . (isset($payload['aura_id']) ? " aura={$payload['aura_id']}" : '')
                . (isset($payload['ring_id']) ? " ring={$payload['ring_id']}" : '')
                . (isset($payload['front_id']) ? " front={$payload['front_id']}" : '')
                . (isset($payload['layer']) ? " layer={$payload['layer']}" : '')
                . ($resMsg !== '' ? (' | ' . $resMsg) : '')
            );
            admin_json_response($resData, !empty($br['status']) ? (int)$br['status'] : ($resData['ok'] ? 200 : 500));
        }

        case 'audit_logs': {
            admin_json_response(['ok' => true, 'logs' => admin_read_audit_logs(100)]);
        }

        default:
            if (function_exists('admin_handle_ops_action') && admin_handle_ops_action($action, $method, $in, $pdo, $currentUser, $actor)) {
                return;
            }
            if (function_exists('admin_handle_data_action') && admin_handle_data_action($action, $method, $in, $pdo, $currentUser, $actor)) {
                return;
            }
            admin_json_response(['ok' => false, 'message' => 'Action không tồn tại: ' . $action], 404);
    }
} catch (Throwable $e) {
    error_log('[NRO ADMIN API] ' . $e->getMessage());
    admin_json_response(['ok' => false, 'message' => 'Lỗi máy chủ nội bộ, vui lòng kiểm tra log.'], 500);
}
