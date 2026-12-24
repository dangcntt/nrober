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
            'subtitle' => 'Săn Lân Con, Đường Tăng Tết, Hộp Quà Tết & Pháo Bông VIP',
            'badge' => 'Sự kiện Tết',
            'parallel' => false,
            'forum_post_id' => 116,
            'boss_hint' => '10 Boss Lân Con khắp 3 hành tinh (hạ hết HP để bắt giao Quy Lão)',
            'npc_hint' => 'NPC Đường Tăng (Làng Aru & Đảo Kamê) + Quy Lão Kame (giao Lân Con)',
            'summary' => 'Đánh quái rơi Thiệp chúc tết, Bánh tét, Bánh chưng & Pháo bông; gặp Đường Tăng đổi Hộp quà Tết / VIP và bắt Boss Lân Con đua Top.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Tết VIP (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 20 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '10 Hộp Quà Goku Day VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Tết VIP (90 ngày)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '5 Hộp Quà Goku Day VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '3 Hộp Quà Goku Day VIP'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 2 Hộp Quà Goku Day VIP + 10 Đá Ngũ Sắc',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Tìm NPC Tết', 'desc' => 'Đăng nhập game và gặp NPC Sự Kiện tại Làng Aru / Đảo Kame để xem công thức đổi quà.'],
                ['step' => 'Bước 2', 'title' => 'Săn Lân Con', 'desc' => 'Canh Boss Lân Con xuất hiện trên các hành tinh để thu thập vật phẩm Tết quý.'],
                ['step' => 'Bước 3', 'title' => 'Tích Điểm Sự Kiện', 'desc' => 'Nấu bánh và đổi hộp quà Tết để tăng điểm cống hiến trên BXH Sự Kiện máy chủ.'],
                ['step' => 'Bước 4', 'title' => 'Nhận Thưởng Đua Top', 'desc' => 'Cạnh tranh Top 1–3 nhận phần quà giới hạn cuối mùa Tết.'],
            ],
            'quests' => [
                ['code' => 'TET-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Boss Lân Con Du Xuân', 'location' => 'Rải rác các bản đồ Trái Đất, Namếc, Xayda', 'detail' => 'Hạ Boss Lân Con để nhận vật phẩm lì xì và điểm sự kiện.', 'reward' => 'Điểm Sự Kiện cao', 'limit' => '10 Boss hồi sinh liên tục'],
                ['code' => 'TET-02', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Nguyên Liệu Ngày Tết', 'location' => 'Các bản đồ quái thường & map Cold', 'detail' => 'Đánh quái thu thập nguyên liệu gói bánh đổi hộp quà đầu năm.', 'reward' => 'Nguyên liệu + Quà Tết', 'limit' => 'Không giới hạn'],
                ['code' => 'TET-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi Quà Tại Đảo Kame', 'location' => 'Làng Aru & Đảo Kame (NPC Sự Kiện Tết)', 'detail' => 'Sử dụng vật phẩm sự kiện để mở quà & đua top máy chủ.', 'reward' => 'Quà hiếm + Điểm BXH', 'limit' => 'Theo lượt sự kiện'],
            ],
        ],
        'INTERNATIONAL_WOMANS_DAY' => [
            'key' => 'INTERNATIONAL_WOMANS_DAY',
            'label' => 'Sự Kiện Quốc Tế Phụ Nữ 8/3 & 20/10',
            'short_label' => 'Sự Kiện 8/3 & 20/10',
            'subtitle' => 'Săn 5 nguyên liệu trồng Chậu Hoa Hồng Xanh, Lời Chúc & Đua Top',
            'badge' => 'Lễ 8/3',
            'parallel' => false,
            'forum_post_id' => 118,
            'boss_hint' => 'Không có Boss riêng — tập trung trồng Chậu Hoa Hồng Xanh',
            'npc_hint' => 'NPC Sứ Giả Sự Kiện — Thỏ Đỏ (Đảo Kamê & 3 Làng)',
            'summary' => 'Đánh quái rơi 5 nguyên liệu trồng cây, gặp Sứ Giả Sự Kiện ghép Chậu Hoa Hồng Xanh (1099), mở lấy Lời Chúc / Lời Chúc VIP & leo BXH Đua Top.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT VIP 8/3 – 20/10 (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 15 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopCadic.png', 'text' => '15 Hộp Cadic + 5 Hộp Quà Goku Day VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopCadic.png', 'text' => '10 Hộp Cadic + 3 Hộp Quà Goku Day VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopCadic.png', 'text' => '5 Hộp Cadic + 2 Hộp Quà Goku Day VIP'],
                ]],
            ],
            'top_4_10' => '2 Thỏi Vàng + 5 Hộp Cadic + 5 Đá Sao Pha Lê',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Đăng Nhập Game', 'desc' => 'Nhận thông báo hoạt động 8/3 trực tiếp trong game.'],
                ['step' => 'Bước 2', 'title' => 'Sưu Tầm Hoa Hồng', 'desc' => 'Train quái tại các bản đồ để thu thập Hoa Hồng & vật phẩm sự kiện.'],
                ['step' => 'Bước 3', 'title' => 'Mở Hộp Quà', 'desc' => 'Đổi vật phẩm lấy Hộp Quà và tích điểm sự kiện.'],
                ['step' => 'Bước 4', 'title' => 'Đua Top Sự Kiện', 'desc' => 'Giữ thứ hạng cao trên BXH để nhận quà đặc biệt.'],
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
            'subtitle' => 'Cây Thông Noel, Tất Giáng Sinh, Goku Santa, ChiChi Tuần Lộc & Rồng Băng',
            'badge' => 'Noel',
            'parallel' => false,
            'forum_post_id' => 109,
            'boss_hint' => 'Ông Già Noel (30), Goku Santa & ChiChi Tuần Lộc',
            'npc_hint' => 'NPC Ông Già Noel & Cây Thông Noel (Đảo Kame / Làng)',
            'summary' => 'Thu thập Bông Tuyết & Tất Giáng Sinh giao nộp tại Ông Già Noel / Cây Thông Noel để mở khóa quà server và triệu hồi Rồng Băng.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + Cờ Cây Thông (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '5 Sao Lê Vàng Lấp Lánh 10% + 20 Thỏi Vàng'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + Cờ Cây Thông (90 ngày)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '3 Sao Lê Vàng Lấp Lánh 10% + 10 Thỏi Vàng'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '1 Sao Lê Vàng Lấp Lánh 10% + 5 Thỏi Vàng'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 5 Hộp Quà Goku Day VIP + 5 Trứng Rồng',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Gặp Ông Già Noel', 'desc' => 'Đăng nhập game tìm Ông Già Noel & Cây Thông Noel để nhận nhiệm vụ mùa đông.'],
                ['step' => 'Bước 2', 'title' => 'Săn Tất & Boss Noel', 'desc' => 'Trang bị Tất Giáng Sinh train quái và săn Ông Già Noel, Goku Santa, ChiChi Tuần Lộc.'],
                ['step' => 'Bước 3', 'title' => 'Trang Trí & Nộp Quà', 'desc' => 'Giao nộp Bông Tuyết / vật phẩm Noel để cộng điểm toàn server.'],
                ['step' => 'Bước 4', 'title' => 'Rồng Băng & Đua Top', 'desc' => 'Ước Rồng Băng (5 điều ước / 10 phút), mở 4 mốc GiftCode và tranh Top 1–3.'],
            ],
            'quests' => [
                ['code' => 'NV-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn Tất Giáng Sinh & Bông Tuyết', 'location' => 'Các bản đồ quái 3 hành tinh & Cold', 'detail' => 'Hạ quái khi có Tất Giáng Sinh để rơi thêm nguyên liệu mùa đông.', 'reward' => 'Bông Tuyết + Tất + Điểm SK', 'limit' => 'Hằng ngày'],
                ['code' => 'NV-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Cây Thông Noel & Đổi Quà', 'location' => 'Ông Già Noel / Cây Thông Noel', 'detail' => 'Đổi nguyên liệu nhận hộp quà Noel & tích điểm cống hiến server.', 'reward' => 'Quà Noel + Điểm BXH', 'limit' => 'Không giới hạn'],
                ['code' => 'NV-03', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Ông Già Noel, Goku Santa & ChiChi Tuần Lộc', 'location' => 'Các bản đồ 3 hành tinh', 'detail' => 'Hạ Boss Noel nhận quà hiếm, cải trang & điểm cống hiến cao.', 'reward' => 'Quà Noel + Điểm cao', 'limit' => 'Liên tục trong ngày'],
                ['code' => 'NV-04', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Triệu Hồi Rồng Băng Shenron', 'location' => 'Đảo Kame / Bản đồ sự kiện', 'detail' => 'Thu thập Ngọc Rồng Băng ước 5 điều ước giá trị (cooldown 10 phút).', 'reward' => 'Điều ước VIP', 'limit' => 'Mỗi 10 phút'],
            ],
        ],
        'HALLOWEEN' => [
            'key' => 'HALLOWEEN',
            'label' => 'Sự Kiện Halloween — Lễ Hội Ma Quái',
            'short_label' => 'Halloween',
            'subtitle' => 'Truy lùng Bí Ma, Ma Trơi, Dơi Nhí & đổi Capsule / Hòm VIP',
            'badge' => 'Halloween',
            'parallel' => false,
            'forum_post_id' => 117,
            'boss_hint' => 'Bí Ma (10), Ma Trơi (10), Dơi Nhí (10)',
            'npc_hint' => 'NPC Sứ Giả Sự Kiện — Thỏ Đỏ (Đảo Kamê & 3 Làng)',
            'summary' => 'Đánh Boss Halloween & quái bản đồ rơi Bí ngô + 3 loại Kẹo, gặp Sứ Giả Sự Kiện đổi Capsule Halloween (818) & Hòm Halloween VIP (1116) đua Top.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Hóa Trang VIP (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 20 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/TrungRong.png', 'text' => '15 Trứng Rồng + 5 Đá Ngũ Sắc'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/TrungRong.png', 'text' => '10 Trứng Rồng + 3 Đá Ngũ Sắc'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/TrungRong.png', 'text' => '5 Trứng Rồng + 2 Đá Ngũ Sắc'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 5 Trứng Rồng + 5 Đá Sao Pha Lê',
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
            'subtitle' => 'Vua Hùng (Đảo Kamê), Nồi Bánh, Sơn Tinh & Thủy Tinh',
            'badge' => 'Hùng Vương',
            'parallel' => false,
            'forum_post_id' => 119,
            'boss_hint' => '10 cặp Boss Sơn Tinh & Thủy Tinh (rơi thêm lễ vật)',
            'npc_hint' => 'NPC Vua Hùng (Đảo Kamê) & Nồi Bánh (Đảo Kamê + 3 Làng)',
            'summary' => 'Đánh quái rơi đủ 10 nguyên liệu bánh & lễ vật, nấu Bánh Chưng/Bánh Dầy tại Nồi Bánh, dâng lễ tại Vua Hùng đổi Hộp Quà & Ngọc xanh đua Top.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Mị Hoàng Kim (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 20 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '5 Hộp Quà Goku Day VIP + 5 Đá Ngũ Sắc'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '3 Hộp Quà Goku Day VIP + 3 Đá Ngũ Sắc'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '2 Hộp Quà Goku Day VIP + 2 Đá Ngũ Sắc'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 2 Hộp Quà Goku Day VIP + 5 Mảnh Thiên Sứ',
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
            'subtitle' => 'Nồi Bánh, NPC Trung Thu, Thỏ Đại Ca, Nhật/Nguyệt Thần & Kiếm Gỗ',
            'badge' => 'Trung Thu',
            'parallel' => false,
            'forum_post_id' => 111,
            'boss_hint' => 'Nhật Thần, Nguyệt Thần, Khỉ Đột & Thỏ Đại Ca',
            'npc_hint' => 'Nồi Bánh, NPC Trung Thu (Đảo Kame) & Thỏ Đại Ca (3 Làng)',
            'summary' => 'Đánh quái gom nguyên liệu nấu bánh tại Nồi Bánh, dùng Kiếm Gỗ hạ Nhật/Nguyệt Thần và đổi Hộp Bánh Trung Thu đặc biệt / Quà VIP.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Gogeta / Hằng Nga (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 20 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '5 Sao Lê Vàng Lấp Lánh 10% + 10 Hộp Quà VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + Lồng Đèn VIP (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '3 Sao Lê Vàng Lấp Lánh 10% + 5 Hộp Quà VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '1 Sao Lê Vàng Lấp Lánh 10% + 3 Hộp Quà VIP'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 3 Hộp Bánh TT Đặc Biệt + 5 Đá Ngũ Sắc',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Train Nguyên Liệu', 'desc' => 'Đánh quái rơi bột mì, đậu xanh, trứng vịt muối, gà quay, hạt sen, lồng đèn (4%).'],
                ['step' => 'Bước 2', 'title' => 'Nấu Bánh Trung Thu', 'desc' => 'Gặp Nồi Bánh để nấu Bánh Gà Quay, Thập Cẩm và Hạt Sen (HSD 30 ngày).'],
                ['step' => 'Bước 3', 'title' => 'Săn Nhật/Nguyệt Thần', 'desc' => 'Dùng Kiếm Gỗ hạ Nhật Thần / Nguyệt Thần và Thỏ Đại Ca tại 3 Làng.'],
                ['step' => 'Bước 4', 'title' => 'Đổi Hộp Bánh VIP', 'desc' => 'Gặp NPC Trung Thu (Đảo Kame) đổi Hộp bánh đặc biệt, Lồng đèn & Capsule Trung Thu.'],
            ],
            'quests' => [
                ['code' => 'TT-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Nhật Thần, Nguyệt Thần & Khỉ Đột', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Trang bị Kiếm Gỗ hạ Boss Trung Thu nhận lồng đèn, đuôi khỉ & nguyên liệu hiếm.', 'reward' => 'Nguyên liệu hiếm + Điểm', 'limit' => 'Hồi sinh liên tục'],
                ['code' => 'TT-02', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn Nguyên Liệu Nấu Bánh', 'location' => 'Bản đồ quái toàn server (tỉ lệ 4%)', 'detail' => 'Gom bột mì, đậu xanh, trứng vịt muối, gà quay, hạt sen để nấu bánh tại Nồi Bánh.', 'reward' => 'Bánh TT + Điểm SK', 'limit' => 'Không giới hạn'],
                ['code' => 'TT-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi Quà Tại NPC Trung Thu & Thỏ Đại Ca', 'location' => 'Đảo Kame & 3 Làng khởi đầu', 'detail' => 'Đổi Hộp bánh đặc biệt, Lồng đèn (10% vĩnh viễn), Capsule Trung Thu & Quà VIP.', 'reward' => 'Quà VIP + Điểm BXH', 'limit' => 'Theo lượt sự kiện'],
            ],
        ],
        'SUMMER_EVENT' => [
            'key' => 'SUMMER_EVENT',
            'label' => 'Sự Kiện Hè & Thiếu Nhi',
            'short_label' => 'Sự Kiện Hè',
            'subtitle' => '20 Boss Mặt Trời, Xe Nước Mía, ChiChi & Hộp Quà Thiếu Nhi',
            'badge' => 'Mùa Hè',
            'parallel' => false,
            'forum_post_id' => 120,
            'boss_hint' => '20 Boss Mặt Trời rải đều các khu 3 hành tinh',
            'npc_hint' => 'NPC Xe Nước Mía (3 Làng) & ChiChi (Đảo Kamê)',
            'summary' => 'Đánh quái & Boss Mặt Trời rơi Khúc mía, ép Nước mía tại Xe Nước Mía, đổi Hộp quà thiếu nhi (10 Mía + 5M vàng) tại ChiChi & đua Top Hè.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Hè VIP (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 20 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '10 Hộp Quà Goku Day VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '5 Hộp Quà Goku Day VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopGokuDayVIP.png', 'text' => '3 Hộp Quà Goku Day VIP'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 5 Hộp Cadic + 5 Trứng Rồng',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Săn Khúc Mía', 'desc' => 'Đánh quái toàn bản đồ thu thập Khúc mía (5%).'],
                ['step' => 'Bước 2', 'title' => 'Ép Nước Mía', 'desc' => 'Mang Khúc mía & Nước đá tới NPC Xe Nước Mía đổi quà Hè.'],
                ['step' => 'Bước 3', 'title' => 'Săn Boss Mặt Trời', 'desc' => 'Hạ 20 Boss Mặt Trời kiếm điểm sự kiện & quà hiếm.'],
                ['step' => 'Bước 4', 'title' => 'Đua Top ChiChi', 'desc' => 'Nộp điểm & xem thứ hạng Hè tại NPC ChiChi (Đảo Kame).'],
            ],
            'quests' => [
                ['code' => 'HE-01', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn 20 Boss Mặt Trời', 'location' => 'Các bản đồ 3 hành tinh', 'detail' => 'Hạ Boss Mặt Trời thu thập quà Hè & điểm sự kiện.', 'reward' => 'Quà Hè + Điểm cao', 'limit' => '20 Boss hồi sinh'],
                ['code' => 'HE-02', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Khúc Mía', 'location' => 'Toàn bộ bản đồ quái', 'detail' => 'Rơi 5% Khúc mía để đổi Nước mía.', 'reward' => 'Nguyên liệu Hè', 'limit' => 'Không giới hạn'],
            ],
        ],
        'VU_LAN_FOOD_EVENT' => [
            'key' => 'VU_LAN_FOOD_EVENT',
            'label' => 'Sự Kiện Vu Lan — Thức Ăn Thần Bill',
            'short_label' => 'Vu Lan',
            'subtitle' => 'Rơi 5 món thức ăn toàn map, đổi Phiếu ăn & Shop VIP tại Thần Bill',
            'badge' => 'Vu Lan',
            'parallel' => false,
            'forum_post_id' => 121,
            'boss_hint' => 'Không có Boss riêng — tập trung gom 5 món thức ăn dâng Bill',
            'npc_hint' => 'NPC Thần Bill (Hành tinh Kaio — map 48)',
            'summary' => 'Thu thập 5 món thức ăn (Tayaki, Kẹo táo, Kem que đôi, Mochi, Ramen) đổi Phiếu ăn và mua quà tại Shop Sự Kiện Bill.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT VIP (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 15 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopCadic.png', 'text' => '15 Hộp Cadic + 5 Hộp VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopCadic.png', 'text' => '10 Hộp Cadic + 3 Hộp VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/HopCadic.png', 'text' => '5 Hộp Cadic + 2 Hộp VIP'],
                ]],
            ],
            'top_4_10' => '2 Thỏi Vàng + 5 Hộp Cadic + 5 Đá Sao Pha Lê',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Săn Thức Ăn', 'desc' => 'Đánh quái toàn map rơi Tayaki, Kẹo táo, Kem que đôi, Mochi, Ramen.'],
                ['step' => 'Bước 2', 'title' => 'Đổi Phiếu Ăn', 'desc' => 'Đủ 99 món đổi Phiếu ăn trực tiếp hoặc tại Thần Bill.'],
                ['step' => 'Bước 3', 'title' => 'Mở Shop Bill', 'desc' => 'Dùng Phiếu ăn đổi quà quý trong Shop Sự Kiện Bill.'],
            ],
            'quests' => [
                ['code' => 'VL-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Sưu Tầm 5 Món Thức Ăn', 'location' => 'Toàn bộ bản đồ quái', 'detail' => 'Gom đủ 99 món cùng loại để đổi Phiếu ăn dâng Thần Bill.', 'reward' => 'Phiếu ăn + Quà VIP', 'limit' => 'Không giới hạn'],
            ],
        ],
        'VALENTINE_EVENT' => [
            'key' => 'VALENTINE_EVENT',
            'label' => 'Sự Kiện Valentine — Gói Quà Socola & Hoa Hồng',
            'short_label' => 'Valentine',
            'subtitle' => 'Săn Giấy màu, Socola, Hoa hồng giấy & mở Hộp quà VIP Valentine',
            'badge' => '14/02',
            'parallel' => false,
            'forum_post_id' => 122,
            'boss_hint' => 'Không có Boss riêng — tập trung gói & mở Hộp quà Valentine',
            'npc_hint' => 'NPC Sứ Giả Sự Kiện — Thỏ Đỏ (Đảo Kamê & 3 Làng)',
            'summary' => 'Đánh quái rơi Giấy màu, Socola, Hoa hồng giấy; mua Nơ trang trí (5M vàng) tại Sứ Giả Sự Kiện, gói & mở Hộp quà nhẹ nhàng / chỉn chu đua Top.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5 + CT Đôi VIP (Vĩnh viễn)'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 15 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/TrungRong.png', 'text' => '10 Trứng Rồng + 5 Hộp VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/TrungRong.png', 'text' => '5 Trứng Rồng + 3 Hộp VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/TrungRong.png', 'text' => '3 Trứng Rồng + 2 Hộp VIP'],
                ]],
            ],
            'top_4_10' => '2 Thỏi Vàng + 5 Trứng Rồng + 5 Đá Sao Pha Lê',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Gói Hộp Đựng Quà', 'desc' => 'Dùng 99 Giấy màu + 2 triệu vàng để gói Hộp đựng quà.'],
                ['step' => 'Bước 2', 'title' => 'Gói Hộp Quà Valentine', 'desc' => 'Kết hợp Socola, Hoa hồng giấy & Nơ trang trí mở Hộp quà VIP.'],
            ],
            'quests' => [
                ['code' => 'VL-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Gói Hộp Quà Socola & Hoa Hồng', 'location' => 'Mở trực tiếp từ hành trang', 'detail' => 'Chế tạo Hộp quà nhẹ nhàng / chỉnh chu để săn quà Valentine hiếm.', 'reward' => 'Quà Valentine + Điểm SK', 'limit' => 'Trong thời gian sự kiện'],
            ],
        ],
        'TOP_UP' => [
            'key' => 'TOP_UP',
            'label' => 'Đua Top Sự Kiện (Song song)',
            'short_label' => 'Đua Top',
            'subtitle' => 'Hoạt động đua top tích lũy cống hiến chạy song song với sự kiện chính',
            'badge' => 'Song song',
            'parallel' => true,
            'forum_post_id' => 116,
            'boss_hint' => 'Không có Boss riêng — tính điểm BXH máy chủ',
            'npc_hint' => 'Tự động cập nhật trên Bảng Xếp Hạng',
            'summary' => 'Hoạt động Đua Top có thể bật song song cùng bất kỳ sự kiện chính nào trên máy chủ.',
            'top_rewards' => [
                ['rank' => 1, 'title' => 'TOP 1 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '5 Sao Pha Lê Ánh Kim + 20 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '5 Sao Lê Vàng Lấp Lánh 10% + 10 Hộp Quà VIP'],
                ]],
                ['rank' => 2, 'title' => 'TOP 2 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '3 Sao Pha Lê Ánh Kim + 10 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '3 Sao Lê Vàng Lấp Lánh 10% + 5 Hộp Quà VIP'],
                ]],
                ['rank' => 3, 'title' => 'TOP 3 Toàn Server', 'items' => [
                    ['img' => 'assets/aistudio/gltc5.png', 'text' => 'Giáp Luyện Tập Cấp 5'],
                    ['img' => 'assets/aistudio/splak.png', 'text' => '1 Sao Pha Lê Ánh Kim + 5 Thỏi Vàng'],
                    ['img' => 'assets/aistudio/splll.png', 'text' => '1 Sao Lê Vàng Lấp Lánh 10% + 3 Hộp Quà VIP'],
                ]],
            ],
            'top_4_10' => '3 Thỏi Vàng + 5 Hộp Cadic + 5 Trứng Rồng',
            'steps' => [
                ['step' => 'Bước 1', 'title' => 'Tham Gia Sự Kiện Chính', 'desc' => 'Săn quái, hạ Boss và đổi quà để tích lũy điểm sự kiện mỗi ngày.'],
                ['step' => 'Bước 2', 'title' => 'Theo Dõi BXH Live', 'desc' => 'Mở trang Đua Top & Phần Quà để xem thứ hạng Top 1–50 cập nhật từ DB.'],
                ['step' => 'Bước 3', 'title' => 'Nhận Quà Cuối Mùa', 'desc' => 'Giữ vững vị trí Top 1–3 để nhận Giáp Luyện Tập Cấp 5 & Sao Pha Lê.'],
            ],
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

function web_events_ensure_table(PDO $pdo): void
{
    static $done = false;
    if ($done) {
        return;
    }
    $pdo->exec(
        'CREATE TABLE IF NOT EXISTS `web_event_state` ('
        . '`id` TINYINT UNSIGNED NOT NULL PRIMARY KEY, '
        . '`events_json` TEXT NOT NULL, '
        . '`source` VARCHAR(32) NOT NULL DEFAULT \'admin_panel\', '
        . '`updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP'
        . ') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci'
    );
    $done = true;
}

function web_events_all_flag_keys(): array
{
    return [
        'LUNNAR_NEW_YEAR', 'INTERNATIONAL_WOMANS_DAY', 'CHRISTMAS',
        'HALLOWEEN', 'HUNG_VUONG', 'TRUNG_THU',
        'SUMMER_EVENT', 'VU_LAN_FOOD_EVENT', 'VALENTINE_EVENT',
        'KOL_QUEST_EVENT', 'FREE_GEM_DAILY_EVENT', 'TOP_UP',
        'BLACK_BALL_WAR', 'MABU_12H_EVENT', 'MABU_14H_EVENT',
        'GOLDEN_FRIEZA_21H', 'HIRUDEGARN_EVENT', 'NGOC_RONG_NAMEC',
        'SHENRON_EVENT', 'MARTIAL_ARTS_TOURNAMENT', 'MINIGAME_LUCKY',
        'MINI_BOSS_EVENT',
        'FEATURE_UPGRADE_PLUS_10',
    ];
}

function web_events_forum_post_map(): array
{
    return [
        'CHRISTMAS' => 109,
        'TRUNG_THU' => 111,
        'LUNNAR_NEW_YEAR' => 116,
        'HALLOWEEN' => 117,
        'INTERNATIONAL_WOMANS_DAY' => 118,
        'HUNG_VUONG' => 119,
        'SUMMER_EVENT' => 120,
        'VU_LAN_FOOD_EVENT' => 121,
        'VALENTINE_EVENT' => 122,
    ];
}

function web_events_sync_forum_visibility(PDO $pdo, array $events): void
{
    try {
        $map = web_events_forum_post_map();
        $activeKey = null;
        foreach ($map as $key => $pid) {
            if (!empty($events[$key])) {
                $activeKey = $key;
                break;
            }
        }
        $hideIds = [112]; // Luôn ẩn bài gộp cũ #112
        $showId = null;
        foreach ($map as $key => $pid) {
            if ($key === $activeKey) {
                $showId = (int)$pid;
            } else {
                $hideIds[] = (int)$pid;
            }
        }
        if ($showId !== null) {
            $st = $pdo->prepare('UPDATE posts SET trangthai = 0 WHERE id = :id');
            $st->execute([':id' => $showId]);
        }
        if (!empty($hideIds)) {
            $in = implode(',', array_map('intval', $hideIds));
            $pdo->exec("UPDATE posts SET trangthai = 1, ghimbai = 0 WHERE id IN ({$in})");
        }
    } catch (Throwable $e) {
    }
}

function web_events_hidden_forum_post_ids(?PDO $pdo): array
{
    static $cache = null;
    if ($cache !== null) {
        return $cache;
    }
    $hidden = [112]; // Bài gộp sự kiện cũ luôn ẩn
    if (!$pdo) {
        $cache = $hidden;
        return $cache;
    }
    $live = web_events_fetch_live($pdo);
    $activeKey = $live['active_main_key'] ?? null;
    foreach (web_events_forum_post_map() as $evKey => $postId) {
        if ($evKey !== $activeKey) {
            $hidden[] = (int)$postId;
        }
    }
    $cache = array_values(array_unique($hidden));
    return $cache;
}

function web_events_save_db_state(PDO $pdo, array $events, string $source = 'admin_panel', ?string $updatedAt = null): bool
{
    try {
        web_events_ensure_table($pdo);
        $clean = [];
        foreach (web_events_all_flag_keys() as $k) {
            $clean[$k] = web_events_parse_bool($events[$k] ?? false, false);
        }
        // Khóa cứng chỉ giữ duy nhất 1 sự kiện lễ hội chính
        $foundMain = false;
        foreach (array_keys(web_events_forum_post_map()) as $mk) {
            if (!empty($clean[$mk])) {
                if ($foundMain) {
                    $clean[$mk] = false;
                } else {
                    $foundMain = true;
                }
            }
        }
        $ts = ($updatedAt !== null && trim($updatedAt) !== '') ? trim($updatedAt) : date('Y-m-d H:i:s');
        $json = json_encode($clean, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
        $stmt = $pdo->prepare(
            'INSERT INTO `web_event_state` (`id`, `events_json`, `source`, `updated_at`) '
            . 'VALUES (1, :json, :source, :updated_at) '
            . 'ON DUPLICATE KEY UPDATE `events_json` = VALUES(`events_json`), `source` = VALUES(`source`), `updated_at` = VALUES(`updated_at`)'
        );
        $ok = $stmt->execute([
            ':json' => $json,
            ':source' => substr($source, 0, 32),
            ':updated_at' => $ts,
        ]);
        if ($ok) {
            web_events_sync_forum_visibility($pdo, $clean);
        }
        return $ok;
    } catch (Throwable $e) {
        return false;
    }
}

function web_events_load_db_state(PDO $pdo): ?array
{
    try {
        web_events_ensure_table($pdo);
        $stmt = $pdo->query('SELECT `events_json`, `source`, `updated_at` FROM `web_event_state` WHERE `id` = 1 LIMIT 1');
        $row = $stmt ? $stmt->fetch(PDO::FETCH_ASSOC) : false;
        if (!is_array($row) || empty($row['events_json'])) {
            return null;
        }
        $decoded = json_decode((string)$row['events_json'], true);
        if (!is_array($decoded)) {
            return null;
        }
        return [
            'events' => $decoded,
            'source' => (string)($row['source'] ?? 'database'),
            'updated_at' => !empty($row['updated_at']) ? (string)$row['updated_at'] : null,
        ];
    } catch (Throwable $e) {
        return null;
    }
}

function web_events_fetch_live(PDO $pdo): array
{
    $catalog = web_events_catalog();
    $allKeys = web_events_all_flag_keys();
    $events = [];
    foreach ($allKeys as $k) {
        $events[$k] = false;
    }

    $source = 'default';
    $updatedAt = null;
    $bridgeOnline = false;

    // 1. Gọi trực tiếp Java Live Bridge (đúng chuẩn POST /api + X-Bridge-Secret của WebAdminServer.java)
    if (defined('JAVA_BRIDGE_URL') && defined('JAVA_BRIDGE_SECRET')) {
        $url = rtrim((string)JAVA_BRIDGE_URL, '/') . '/api';
        $secret = (string)JAVA_BRIDGE_SECRET;
        $reqBody = json_encode([
            'method' => 'GET',
            'action' => 'events_get',
            'admin_id' => 0,
            'admin_user' => 'WebPortal',
            'payload' => (object)[],
        ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
        $rawResp = null;

        if (function_exists('curl_init')) {
            $ch = @curl_init($url);
            if ($ch) {
                curl_setopt_array($ch, [
                    CURLOPT_RETURNTRANSFER => true,
                    CURLOPT_POST => true,
                    CURLOPT_POSTFIELDS => $reqBody,
                    CURLOPT_CONNECTTIMEOUT => 1,
                    CURLOPT_TIMEOUT => 2,
                    CURLOPT_HTTPHEADER => [
                        'Content-Type: application/json; charset=UTF-8',
                        'X-Bridge-Secret: ' . $secret,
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
                    'method' => 'POST',
                    'timeout' => 1.5,
                    'ignore_errors' => true,
                    'header' => "Content-Type: application/json; charset=UTF-8\r\nX-Bridge-Secret: {$secret}\r\nAccept: application/json\r\nContent-Length: " . strlen($reqBody) . "\r\n",
                    'content' => $reqBody,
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
                foreach ($allKeys as $k) {
                    if (array_key_exists($k, $cfg['events'])) {
                        $events[$k] = web_events_parse_bool($cfg['events'][$k], false);
                    }
                }
                $bridgeOnline = true;
                $source = 'live_bridge';
                $updatedAt = !empty($cfg['updated_at']) ? (string)$cfg['updated_at'] : date('Y-m-d H:i:s');
                // Đồng bộ snapshot mới nhất xuống DB chính nro
                web_events_save_db_state($pdo, $events, 'live_bridge', $updatedAt);
            }
        }
    }

    // 2. Nếu Bridge offline -> đọc từ DB chính (web_event_state trong nro)
    $dbLoaded = false;
    if (!$bridgeOnline) {
        $dbState = web_events_load_db_state($pdo);
        if (is_array($dbState) && is_array($dbState['events'] ?? null)) {
            foreach ($allKeys as $k) {
                if (array_key_exists($k, $dbState['events'])) {
                    $events[$k] = web_events_parse_bool($dbState['events'][$k], false);
                }
            }
            $source = 'database';
            $updatedAt = $dbState['updated_at'] ?? null;
            $dbLoaded = true;
        }
    }

    // 3. Fallback đọc file event_config.properties trên đĩa nếu cả Bridge tắt lẫn DB chưa có dữ liệu
    if (!$bridgeOnline && !$dbLoaded) {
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
                if (in_array($key, $allKeys, true)) {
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
