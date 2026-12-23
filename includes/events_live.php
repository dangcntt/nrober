<?php
if (!defined('APP_INIT')) {
    http_response_code(403);
    exit('Forbidden');
}

/**
 * Helper đọc trực tiếp trạng thái Sự Kiện từ Java Live Bridge (ưu tiên)
 * hoặc fallback event_config.properties trên đĩa (tương thích PHP 8.0+).
 */
function web_events_catalog(): array
{
    return [
        'LUNNAR_NEW_YEAR' => [
            'key' => 'LUNNAR_NEW_YEAR',
            'label' => 'Sự Kiện Tết Nguyên Đán',
            'short_label' => 'Tết Nguyên Đán',
            'subtitle' => 'Săn Lân Con & Thu Thập Pháo Hoa, Bánh Chưng đầu năm',
            'badge' => 'Sự kiện Tết',
            'parallel' => false,
            'boss_hint' => 'Lân Con (10 Boss toàn máy chủ)',
            'npc_hint' => 'NPC Sự Kiện Tết tại Đảo Kame',
            'summary' => 'Đánh Boss Lân Con và quái bản đồ để thu thập nguyên liệu gói Bánh Chưng, Bánh Tét đổi phần thưởng Tết hấp dẫn.',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Tìm NPC Tết', 'desc' => 'Đăng nhập game và gặp NPC Sự Kiện tại Đảo Kame để xem công thức đổi quà.'],
                ['step' => 'Bước 2', 'title' => 'Săn Lân Con', 'desc' => 'Canh Boss Lân Con xuất hiện trên các hành tinh để thu thập vật phẩm Tết quý.'],
                ['step' => 'Bước 3', 'title' => 'Tích Điểm Sự Kiện', 'desc' => 'Đổi hộp quà Tết để tăng điểm cống hiến trên BXH Sự Kiện máy chủ.'],
                ['step' => 'Bước 4', 'title' => 'Nhận Thưởng Đua Top', 'desc' => 'Cạnh tranh Top 1–3 nhận phần quà giới hạn cuối mùa Tết.'],
            ],
            'quests' => [
                ['code' => 'TET-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Boss Lân Con Du Xuân', 'location' => 'Rải rác các bản đồ Trái Đất, Namếc, Xayda', 'detail' => 'Hạ Boss Lân Con để nhận vật phẩm lì xì và điểm sự kiện.', 'reward' => 'Điểm Sự Kiện cao', 'limit' => '10 Boss hồi sinh liên tục'],
                ['code' => 'TET-02', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Nguyên Liệu Ngày Tết', 'location' => 'Các bản đồ quái thường & map Cold', 'detail' => 'Đánh quái thu thập nguyên liệu gói bánh đổi hộp quà đầu năm.', 'reward' => 'Nguyên liệu + Quà Tết', 'limit' => 'Không giới hạn'],
                ['code' => 'TET-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi Quà Tại Đảo Kame', 'location' => 'Đảo Kame (NPC Sự Kiện Tết)', 'detail' => 'Sử dụng vật phẩm sự kiện để mở quà & đua top máy chủ.', 'reward' => 'Quà hiếm + Điểm BXH', 'limit' => 'Theo lượt sự kiện'],
            ],
        ],
        'INTERNATIONAL_WOMANS_DAY' => [
            'key' => 'INTERNATIONAL_WOMANS_DAY',
            'label' => 'Sự Kiện Quốc Tế Phụ Nữ 8/3',
            'short_label' => 'Sự Kiện 8/3',
            'subtitle' => 'Thu thập Hoa Hồng & Hộp Quà 8/3 trao tặng cư dân vũ trụ',
            'badge' => 'Lễ 8/3',
            'parallel' => false,
            'boss_hint' => 'Không có Boss riêng — tập trung Hoa Hồng & Hộp Quà 8/3',
            'npc_hint' => 'NPC Sự Kiện tại Đảo Kame / Làng khởi đầu',
            'summary' => 'Thu thập Hoa Hồng và Hộp Quà trong game để đổi phần thưởng giá trị và leo BXH Sự Kiện 8/3.',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Đăng Nhập Game', 'desc' => 'Nhận thông báo hoạt động 8/3 trực tiếp trong game.'],
                ['step' => 'Bước 2', 'title' => 'Sưu Tầm Hoa Hồng', 'desc' => 'Train quái tại các bản đồ để thu thập Hoa Hồng & vật phẩm 8/3.'],
                ['step' => 'Bước 3', 'title' => 'Mở Hộp Quà 8/3', 'desc' => 'Đổi vật phẩm lấy Hộp Quà 8/3 và tích điểm sự kiện.'],
                ['step' => 'Bước 4', 'title' => 'Đua Top 8/3', 'desc' => 'Giữ thứ hạng cao trên BXH để nhận quà đặc biệt.'],
            ],
            'quests' => [
                ['code' => '83-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn Hoa Hồng Khắp Vũ Trụ', 'location' => 'Bản đồ quái 3 hành tinh', 'detail' => 'Hạ quái vật thu thập hoa tươi sự kiện 8/3.', 'reward' => 'Hoa Hồng + Điểm SK', 'limit' => 'Hằng ngày'],
                ['code' => '83-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Mở Hộp Quà Tri Ân 8/3', 'location' => 'Đảo Kame', 'detail' => 'Dùng hoa đổi hộp quà nhận vật phẩm nâng cấp & điểm BXH.', 'reward' => 'Vật phẩm hiếm', 'limit' => 'Trong thời gian sự kiện'],
            ],
        ],
        'CHRISTMAS' => [
            'key' => 'CHRISTMAS',
            'label' => 'Sự Kiện Giáng Sinh — Đại Hội Bông Tuyết',
            'short_label' => 'Giáng Sinh',
            'subtitle' => 'Chung tay đắp Người Tuyết Toàn Server & Săn Ông Già Noel',
            'badge' => 'Noel',
            'parallel' => false,
            'boss_hint' => 'Ông Già Noel (30 Boss phát quà toàn máy chủ)',
            'npc_hint' => 'NPC Quy Lão Tiên Sinh (Đảo Kame)',
            'summary' => 'Thu thập Bông Tuyết giao nộp tại Quy Lão để tăng tiến độ Người Tuyết toàn server và mở khóa quà GiftCode.',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Nhận nhiệm vụ Bò Mộng', 'desc' => 'Đăng nhập game để nhận nhiệm vụ thu thập Bông Tuyết hằng ngày.'],
                ['step' => 'Bước 2', 'title' => 'Săn Bông Tuyết & Noel', 'desc' => 'Train quái tuyết và canh Boss Ông Già Noel để nhận túi quà.'],
                ['step' => 'Bước 3', 'title' => 'Đắp Người Tuyết', 'desc' => 'Mang Bông Tuyết giao nộp tại NPC Quy Lão cộng điểm server.'],
                ['step' => 'Bước 4', 'title' => 'Nhận Quà & Đua Top', 'desc' => 'Mở khóa 4 mốc GiftCode toàn server và tranh giải Top 1–3.'],
            ],
            'quests' => [
                ['code' => 'NV-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Tuần Tra Cánh Đồng Tuyết & Hang Băng', 'location' => 'Hang Băng, Thung Lũng Đá, Cánh Đồng Tuyết (Cold)', 'detail' => 'Hạ quái vật mùa đông thu thập Bông Tuyết Tinh Khiết.', 'reward' => 'Bông Tuyết + Điểm SK', 'limit' => 'Hằng ngày'],
                ['code' => 'NV-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Giải Cứu Xe Tuần Lộc', 'location' => 'Doanh Trại Độc Nhãn — Rừng Bamboo', 'detail' => 'Hoàn thành phó bản nhận thêm rương Bông Tuyết.', 'reward' => 'Túi Bông Tuyết', 'limit' => '3 lượt / ngày'],
                ['code' => 'NV-03', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Boss Ông Già Noel', 'location' => 'Các bản đồ 3 hành tinh (30 Boss)', 'detail' => 'Gặp Boss Ông Già Noel nhận quà Noel & điểm cống hiến.', 'reward' => 'Quà Noel + Điểm cao', 'limit' => 'Liên tục trong ngày'],
                ['code' => 'NV-04', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Chinh Phục Bản Đồ Kho Báu Mùa Đông', 'location' => 'Đảo Kame — Gặp NPC Quy Lão Tiên Sinh', 'detail' => 'Vượt ải nhận thêm nguyên liệu sự kiện.', 'reward' => 'Túi Bông Tuyết Lớn', 'limit' => '2 lượt / ngày'],
            ],
        ],
        'HALLOWEEN' => [
            'key' => 'HALLOWEEN',
            'label' => 'Sự Kiện Halloween — Lễ Hội Ma Quái',
            'short_label' => 'Halloween',
            'subtitle' => 'Truy lùng Bí Ma, Ma Trơi, Dơi Nhí khắp 3 hành tinh',
            'badge' => 'Halloween',
            'parallel' => false,
            'boss_hint' => 'Bí Ma (10), Ma Trơi (10), Dơi Nhí (10)',
            'npc_hint' => 'Quầy đổi quà sự kiện Halloween',
            'summary' => 'Tiêu diệt bộ ba Boss Halloween để thu thập Kẹo Bí Ngô và vật phẩm hóa trang giới hạn.',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Vào Game', 'desc' => 'Đăng nhập kiểm tra danh sách Boss Halloween đang hoạt động.'],
                ['step' => 'Bước 2', 'title' => 'Săn 3 Boss Ma Quái', 'desc' => 'Hạ Bí Ma, Ma Trơi và Dơi Nhí xuất hiện trên nhiều bản đồ.'],
                ['step' => 'Bước 3', 'title' => 'Đổi Quà Bí Ngô', 'desc' => 'Thu thập Kẹo Bí Ngô đổi cải trang & vật phẩm sự kiện.'],
                ['step' => 'Bước 4', 'title' => 'Leo BXH Sự Kiện', 'desc' => 'Tích điểm tối đa để giành vị trí Top 1–3 toàn server.'],
            ],
            'quests' => [
                ['code' => 'HW-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Boss Bí Ma', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Boss Bí Ma rơi Kẹo Bí Ngô & điểm sự kiện.', 'reward' => 'Vật phẩm Halloween', 'limit' => '10 Boss hồi sinh'],
                ['code' => 'HW-02', 'cat' => 'boss', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Truy Lùng Ma Trơi & Dơi Nhí', 'location' => 'Nhiều bản đồ thường & map trung cấp', 'detail' => 'Hạ Ma Trơi và Dơi Nhí thu thập nguyên liệu đổi quà.', 'reward' => 'Điểm SK + Kẹo', 'limit' => '20 Boss hồi sinh'],
                ['code' => 'HW-03', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Kẹo Quái Vật', 'location' => 'Các bản đồ quái thường', 'detail' => 'Đánh quái nhận thêm nguyên liệu ghép hộp Halloween.', 'reward' => 'Nguyên liệu SK', 'limit' => 'Hằng ngày'],
            ],
        ],
        'HUNG_VUONG' => [
            'key' => 'HUNG_VUONG',
            'label' => 'Sự Kiện Giỗ Tổ Hùng Vương',
            'short_label' => 'Hùng Vương',
            'subtitle' => 'Khiêu chiến Boss Thủy Tinh & Dâng Lễ Vật Vua Hùng',
            'badge' => 'Hùng Vương',
            'parallel' => false,
            'boss_hint' => 'Boss Thủy Tinh (10 Boss toàn máy chủ)',
            'npc_hint' => 'NPC Sự Kiện Hùng Vương / Nồi Bánh Chưng',
            'summary' => 'Thu thập lễ vật Vua Hùng, nấu Bánh Chưng – Bánh Giầy và tiêu diệt Boss Thủy Tinh để tranh giải Top máy chủ.',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Gặp Nồi Bánh', 'desc' => 'Đăng nhập game tìm NPC / Nồi Bánh để xem nguyên liệu cần dâng lễ.'],
                ['step' => 'Bước 2', 'title' => 'Săn Thủy Tinh', 'desc' => 'Phối hợp hoặc solo hạ Boss Thủy Tinh kiếm vật phẩm lễ hội.'],
                ['step' => 'Bước 3', 'title' => 'Dâng Lễ Vật', 'desc' => 'Hoàn thành bánh chưng, lễ vật để nhận điểm cống hiến sự kiện.'],
                ['step' => 'Bước 4', 'title' => 'Tranh Top Server', 'desc' => 'Giữ vững Top 1–3 trên BXH Sự Kiện để nhận thưởng lớn.'],
            ],
            'quests' => [
                ['code' => 'HV-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Khiêu Chiến Boss Thủy Tinh', 'location' => 'Các bản đồ trên 3 hành tinh (10 Boss)', 'detail' => 'Hạ Boss Thủy Tinh thu thập vật phẩm dâng lễ Vua Hùng.', 'reward' => 'Lễ vật hiếm + Điểm SK', 'limit' => '10 Boss hồi sinh'],
                ['code' => 'HV-02', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Nguyên Liệu Nấu Bánh', 'location' => 'Bản đồ quái Trái Đất, Namếc, Xayda', 'detail' => 'Săn nguyên liệu nấu Bánh Chưng – Bánh Giầy dâng Vua Hùng.', 'reward' => 'Nguyên liệu + Điểm SK', 'limit' => 'Không giới hạn'],
                ['code' => 'HV-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Nấu Bánh & Dâng Lễ', 'location' => 'Nồi Bánh Sự Kiện (Làng / Đảo Kame)', 'detail' => 'Hoàn tất dâng lễ đổi phần thưởng quý và điểm BXH.', 'reward' => 'Quà Hùng Vương', 'limit' => 'Trong thời gian SK'],
            ],
        ],
        'TRUNG_THU' => [
            'key' => 'TRUNG_THU',
            'label' => 'Sự Kiện Trung Thu — Đêm Hội Trăng Rằm',
            'short_label' => 'Trung Thu',
            'subtitle' => 'Săn Khỉ Đột, Nguyệt Thần & Làm Bánh Trung Thu',
            'badge' => 'Trung Thu',
            'parallel' => false,
            'boss_hint' => 'Khỉ Đột (10), Nguyệt Thần (10)',
            'npc_hint' => 'NPC Sự Kiện Trung Thu',
            'summary' => 'Tiêu diệt Boss Khỉ Đột & Nguyệt Thần để thu thập nguyên liệu làm Bánh Trung Thu và leo Top máy chủ.',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Vào Game', 'desc' => 'Đăng nhập kiểm tra hoạt động Trung Thu đang mở.'],
                ['step' => 'Bước 2', 'title' => 'Săn Boss Trung Thu', 'desc' => 'Canh hạ Khỉ Đột và Nguyệt Thần để nhận nguyên liệu quý.'],
                ['step' => 'Bước 3', 'title' => 'Đổi Bánh Trung Thu', 'desc' => 'Dùng nguyên liệu ghép hộp bánh nhận vật phẩm & điểm sự kiện.'],
                ['step' => 'Bước 4', 'title' => 'Đua Top Trăng Rằm', 'desc' => 'Cạnh tranh Top 1–3 nhận phần thưởng giới hạn.'],
            ],
            'quests' => [
                ['code' => 'TT-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Boss Khỉ Đột & Nguyệt Thần', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Hạ 2 Boss Trung Thu thu thập lồng đèn & nguyên liệu bánh.', 'reward' => 'Nguyên liệu hiếm + Điểm', 'limit' => '20 Boss hồi sinh'],
                ['code' => 'TT-02', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn Nguyên Liệu Làm Bánh', 'location' => 'Bản đồ quái thường', 'detail' => 'Đánh quái thu thập bột, nhân bánh đổi hộp quà Trung Thu.', 'reward' => 'Nguyên liệu SK', 'limit' => 'Không giới hạn'],
                ['code' => 'TT-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Rước Đèn & Mở Hộp Bánh', 'location' => 'Đảo Kame', 'detail' => 'Đổi hộp quà Trung Thu tăng điểm BXH máy chủ.', 'reward' => 'Quà hiếm + Điểm BXH', 'limit' => 'Theo lượt sự kiện'],
            ],
        ],
        'TOP_UP' => [
            'key' => 'TOP_UP',
            'label' => 'Đua Top Nạp (Song song)',
            'short_label' => 'Đua Top',
            'subtitle' => 'Sự kiện đua top tích lũy cống hiến chạy song song với sự kiện chính',
            'badge' => 'Song song',
            'parallel' => true,
            'boss_hint' => 'Không có Boss riêng — tính điểm BXH máy chủ',
            'npc_hint' => 'Tự động cập nhật trên Bảng Xếp Hạng',
            'summary' => 'Hoạt động Đua Top có thể bật song song cùng bất kỳ sự kiện chính nào trên máy chủ.',
            'steps' => [],
            'quests' => [],
        ],
    ];
}

function web_events_parse_bool($raw, bool $default = false): bool
{
    if (is_bool($raw)) {
        return $raw;
    }
    if (is_int($raw) || is_float($raw)) {
        return ((int)$raw) !== 0;
    }
    $s = strtolower(trim((string)$raw));
    if (in_array($s, ['1', 'true', 'yes', 'on'], true)) {
        return true;
    }
    if (in_array($s, ['0', 'false', 'no', 'off'], true)) {
        return false;
    }
    return $default;
}

function web_events_fetch_live(PDO $pdo): array
{
    $catalog = web_events_catalog();
    $events = [];
    foreach ($catalog as $k => $meta) {
        $events[$k] = false;
    }

    $source = 'default';
    $updatedAt = null;
    $bridgeOnline = false;

    // 1. Gọi trực tiếp Java Live Bridge (timeout ngắn để không làm chậm trang web)
    if (defined('JAVA_BRIDGE_URL') && defined('JAVA_BRIDGE_SECRET')) {
        $url = rtrim((string)JAVA_BRIDGE_URL, '/') . '/api/admin?action=events_get';
        $secret = (string)JAVA_BRIDGE_SECRET;
        $rawResp = null;

        if (function_exists('curl_init')) {
            $ch = @curl_init($url);
            if ($ch) {
                curl_setopt_array($ch, [
                    CURLOPT_RETURNTRANSFER => true,
                    CURLOPT_CONNECTTIMEOUT => 1,
                    CURLOPT_TIMEOUT => 2,
                    CURLOPT_HTTPHEADER => [
                        'X-Admin-Secret: ' . $secret,
                        'Accept: application/json',
                    ],
                ]);
                $body = curl_exec($ch);
                $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
                curl_close($ch);
                if (is_string($body) && $code >= 200 && $code < 300) {
                    $rawResp = $body;
                }
            }
        } else {
            $ctx = stream_context_create([
                'http' => [
                    'method' => 'GET',
                    'timeout' => 1.5,
                    'ignore_errors' => true,
                    'header' => "X-Admin-Secret: {$secret}\r\nAccept: application/json\r\n",
                ],
            ]);
            $body = @file_get_contents($url, false, $ctx);
            if (is_string($body) && $body !== '') {
                $rawResp = $body;
            }
        }

        if ($rawResp !== null) {
            $json = json_decode($rawResp, true);
            $cfg = is_array($json['config'] ?? null) ? $json['config'] : (is_array($json['data']['config'] ?? null) ? $json['data']['config'] : null);
            if (is_array($cfg) && is_array($cfg['events'] ?? null)) {
                foreach ($catalog as $k => $meta) {
                    if (array_key_exists($k, $cfg['events'])) {
                        $events[$k] = web_events_parse_bool($cfg['events'][$k], false);
                    }
                }
                $bridgeOnline = true;
                $source = 'live_bridge';
                $updatedAt = !empty($cfg['updated_at']) ? (string)$cfg['updated_at'] : null;
            }
        }
    }

    // 2. Fallback đọc file event_config.properties trên đĩa nếu Bridge tắt
    if (!$bridgeOnline) {
        $candidates = [dirname(__DIR__, 2) . '/event_config.properties'];
        if (defined('GAME_ICON_DIR') && is_string(GAME_ICON_DIR) && GAME_ICON_DIR !== '') {
            $candidates[] = dirname(GAME_ICON_DIR, 2) . '/event_config.properties';
        }
        $candidates[] = 'C:/Users/Administrator/Desktop/MANAGERGAME/event_config.properties';
        $candidates[] = 'C:/MANAGERGAME/event_config.properties';
        $candidates[] = 'D:/MANAGERGAME/event_config.properties';

        foreach (array_unique($candidates) as $path) {
            if (!is_file($path)) {
                continue;
            }
            $lines = @file($path, FILE_IGNORE_NEW_LINES);
            if (!is_array($lines)) {
                continue;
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
                $key = trim(substr($t, 0, $eq));
                $val = trim(substr($t, $eq + 1));
                if (isset($catalog[$key])) {
                    $events[$key] = web_events_parse_bool($val, false);
                }
            }
            $source = 'config_file';
            $mtime = @filemtime($path);
            if ($mtime !== false) {
                $updatedAt = date('Y-m-d H:i:s', $mtime);
            }
            break;
        }
    }

    $activeMainKey = null;
    $activeMainList = [];
    foreach ($catalog as $k => $meta) {
        if (!empty($events[$k]) && empty($meta['parallel'])) {
            $activeMainList[] = $k;
            if ($activeMainKey === null) {
                $activeMainKey = $k;
            }
        }
    }

    // 3. Lấy danh sách Giftcode thật còn lượt từ Database (thay cho 'xxxxxx' cũ)
    $giftcodes = [];
    try {
        $stmt = $pdo->query(
            'SELECT code, count_left, expired FROM giftcode '
            . 'WHERE count_left > 0 AND (expired IS NULL OR expired > NOW()) '
            . 'ORDER BY id DESC LIMIT 8'
        );
        if ($stmt) {
            foreach ($stmt->fetchAll() as $row) {
                $giftcodes[] = [
                    'code' => (string)$row['code'],
                    'count_left' => (int)$row['count_left'],
                    'expired' => (string)($row['expired'] ?? ''),
                ];
            }
        }
    } catch (Throwable $e) {
        $giftcodes = [];
    }

    $allItems = [];
    foreach ($catalog as $k => $meta) {
        $allItems[] = array_merge($meta, [
            'enabled' => !empty($events[$k]),
        ]);
    }

    return [
        'source' => $source,
        'bridge_online' => $bridgeOnline,
        'updated_at' => $updatedAt,
        'events' => $events,
        'catalog' => $catalog,
        'all_events' => $allItems,
        'active_main_key' => $activeMainKey,
        'active_main_keys' => $activeMainList,
        'active_main' => ($activeMainKey !== null && isset($catalog[$activeMainKey])) ? $catalog[$activeMainKey] : null,
        'top_up_enabled' => !empty($events['TOP_UP']),
        'giftcodes' => $giftcodes,
    ];
}
