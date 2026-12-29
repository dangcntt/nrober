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
            'subtitle' => 'Đường Tăng Tết, Hộp Quà Tết (397/398), Pháo Bông VIP & 10 Boss Lân Con',
            'badge' => 'Sự kiện Tết',
            'parallel' => false,
            'forum_post_id' => 116,
            'boss_hint' => '10 Boss Lân Con khắp 3 hành tinh (đánh hết HP bình thường để bắt giao Quy Lão)',
            'npc_hint' => 'NPC Đường Tăng (Làng Aru map 0 & Đảo Kamê map 5) + Quy Lão Kame (map 5)',
            'summary' => 'Đánh quái toàn bản đồ (4%) rơi Thiệp chúc tết (399), Bánh tét (752), Bánh chưng (753) & Pháo bông (1575). Gặp Đường Tăng đổi Hộp quà Tết (397), Hộp Tết VIP (398), Pháo bông VIP (1576) và săn bắt 10 Boss Lân Con đua Top.',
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
                ['step' => 'Bước 1', 'title' => 'Train Quái Gom Nguyên Liệu (4%)', 'desc' => 'Đánh quái toàn bản đồ (tỉ lệ 4%) rơi ngẫu nhiên Thiệp chúc tết (399), Bánh tét (752), Bánh chưng (753) hoặc Pháo bông (1575).'],
                ['step' => 'Bước 2', 'title' => 'Đổi Quà Tại Đường Tăng (Map 0/5)', 'desc' => 'Gặp NPC Đường Tăng tại Làng Aru hoặc Đảo Kamê đổi Hộp Quà Tết (397), Hộp Quà Tết VIP (398) và Pháo Bông VIP (1576).'],
                ['step' => 'Bước 3', 'title' => 'Săn & Giao Boss Lân Con', 'desc' => '10 Boss Lân Con xuất hiện khắp 3 hành tinh. Đánh hết HP bình thường để Lân đi theo rồi dẫn về Quy Lão Kame (Đảo Kamê) nhận thú cưỡi hiếm.'],
                ['step' => 'Bước 4', 'title' => 'Mở Hộp & Đốt Pháo Đua Top', 'desc' => 'Mở Hộp 397/398 và đốt Pháo bông 1575/1576 nhận vàng, thú cưỡi, đá nâng cấp, Thỏi vàng và cộng điểm Đua Top trực tiếp.'],
            ],
            'recipes' => [
                ['npc' => 'Đường Tăng (Map 0, 5)', 'inputs' => '10 Thiệp chúc tết (399) + 5 Bánh tét (752) + 5 Bánh chưng (753)', 'outputs' => '1 Hộp Quà Tết (397)', 'points' => '+3 điểm'],
                ['npc' => 'Đường Tăng (Map 0, 5)', 'inputs' => '3 Hộp Quà Tết (397) + 10.000.000 vàng', 'outputs' => '1 Hộp Quà Tết VIP (398)', 'points' => '+10 điểm'],
                ['npc' => 'Đường Tăng (Map 0, 5)', 'inputs' => '10 Pháo bông (1575)', 'outputs' => '1 Pháo bông VIP (1576)', 'points' => '+5 điểm'],
                ['npc' => 'Mở túi (Hộp 397)', 'inputs' => '1 Hộp Quà Tết (397)', 'outputs' => 'Thỏi vàng (1–2), ĐNC (1–3), Ngọc Thố / Gậy Như Ý (5% VV), Pháo bông', 'points' => '+2 điểm'],
                ['npc' => 'Mở túi (Hộp VIP 398)', 'inputs' => '1 Hộp Quà Tết VIP (398)', 'outputs' => 'Thỏi vàng (2–5), Đá ngũ sắc (3), Buff Cấp 2, Pháo Thăng Thiên / Cân Đẩu Vân (10% VV)', 'points' => '+5 điểm'],
                ['npc' => 'Quy Lão Kame (Map 5)', 'inputs' => 'Dẫn 1 Lân Con đã bắt về gặp', 'outputs' => 'Quà lì xì & Thú cưỡi Tết hiếm', 'points' => '+5 điểm'],
            ],
            'point_rules' => [
                ['action' => 'Đốt 1 Pháo bông (1575)', 'points' => '+1 điểm'],
                ['action' => 'Mở 1 Hộp Quà Tết (397)', 'points' => '+2 điểm'],
                ['action' => 'Đổi 1 Hộp Quà Tết (397) / Đốt Pháo VIP (1576)', 'points' => '+3 điểm'],
                ['action' => 'Đổi 1 Pháo bông VIP (1576) / Mở Hộp VIP (398) / Giao Lân Con', 'points' => '+5 điểm'],
                ['action' => 'Đổi 1 Hộp Quà Tết VIP (398)', 'points' => '+10 điểm'],
            ],
            'notes' => [
                'Luôn chừa ít nhất 1 ô trống hành trang trước khi đổi hoặc mở hộp quà Tết.',
                'Pháo bông (1575) tặng 5.000–20.000 vàng; Pháo bông VIP (1576) tặng 500.000–2.000.000 vàng kèm hiệu ứng pháo hoa.',
                'Boss Lân Con chỉ cho thu phục khi đánh hết HP bình thường (sát thương tối đa 500.000/hit) — nhớ giữ khoảng cách < 300px để Lân đi theo.',
            ],
            'quests' => [
                ['code' => 'TET-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn Nguyên Liệu Ngày Tết (4%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Rơi ngẫu nhiên Thiệp chúc tết (399), Bánh tét (752), Bánh chưng (753) và Pháo bông (1575).', 'reward' => '4 loại nguyên liệu Tết', 'limit' => 'Không giới hạn'],
                ['code' => 'TET-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi Hộp Quà & Pháo Bông Tại Đường Tăng', 'location' => 'Làng Aru (map 0) & Đảo Kamê (map 5)', 'detail' => 'Đổi Hộp Quà Tết (397), nâng lên Hộp Tết VIP (398) và ghép 10 Pháo bông → Pháo VIP (1576).', 'reward' => 'Thú cưỡi hiếm +3~+10đ', 'limit' => 'Không giới hạn'],
                ['code' => 'TET-03', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Bắt 10 Boss Lân Con Giao Quy Lão', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Đánh cạn HP Lân Con (cap 500k dame/hit) để Lân đi theo, tránh đổi map VIP để khỏi mất Lân, giao tại Đảo Kamê.', 'reward' => 'Thú cưỡi Tết +5đ', 'limit' => '10 Boss hồi sinh liên tục'],
                ['code' => 'TET-04', 'cat' => 'dungeon', 'diff' => 'Dễ', 'badge' => 'planet-earth', 'title' => 'Đốt Pháo Hoa Đón Xuân', 'location' => 'Dùng trực tiếp từ hành trang', 'detail' => 'Đốt Pháo bông (1575) & Pháo VIP (1576) nhận vàng, hiệu ứng pháo hoa và tiến độ danh hiệu XSMAX.', 'reward' => 'Vàng +1~+3đ', 'limit' => 'Theo số lượng sở hữu'],
            ],
        ],
        'INTERNATIONAL_WOMANS_DAY' => [
            'key' => 'INTERNATIONAL_WOMANS_DAY',
            'label' => 'Sự Kiện Quốc Tế Phụ Nữ 8/3 & 20/10',
            'short_label' => 'Sự Kiện 8/3 & 20/10',
            'subtitle' => 'Ghép Chậu Hoa Hồng Xanh (1099), Chậu Hoa Ăn Thịt & Đổi Lời Chúc VIP',
            'badge' => 'Lễ 8/3',
            'parallel' => false,
            'forum_post_id' => 118,
            'boss_hint' => 'Không có Boss riêng — tập trung gom 5 nguyên liệu trồng Chậu Hoa Hồng Xanh',
            'npc_hint' => 'NPC Sứ Giả Sự Kiện — Thỏ Đỏ (Đảo Kamê map 5 & 3 Làng 0, 7, 14)',
            'summary' => 'Đánh quái toàn bản đồ (4%) rơi 5 nguyên liệu trồng cây (1093–1097). Gặp Thỏ Đỏ ghép Chậu Hoa Hồng Xanh (1099), mở lấy Lời Chúc (1101/1102), Chậu Hoa Ăn Thịt (1100 — cắn 5% HP người cùng khu!) & đổi quà đua Top.',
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
                ['step' => 'Bước 1', 'title' => 'Săn 5 Nguyên Liệu Trồng Hoa (4%)', 'desc' => 'Đánh quái toàn bản đồ rơi Đất trồng cây (1093), Phân bón (1094), Hạt mầm (1095), Thuốc tăng trưởng (1096), Chậu sứ (1097).'],
                ['step' => 'Bước 2', 'title' => 'Ghép Chậu Hoa Hồng Xanh', 'desc' => 'Gặp Sứ Giả Sự Kiện — Thỏ Đỏ tại Đảo Kamê hoặc 3 Làng (0, 7, 14) ghép Chậu hoa hồng xanh (1099).'],
                ['step' => 'Bước 3', 'title' => 'Mở Chậu Săn Lời Chúc & Hoa Ăn Thịt', 'desc' => 'Mở 1099 trong túi nhận Lời chúc (1101), Lời chúc VIP (1102), Thỏi vàng, Buff cấp 2, Sao pha lê hoặc Chậu hoa ăn thịt (1100).'],
                ['step' => 'Bước 4', 'title' => 'Đổi Lời Chúc & Leo BXH', 'desc' => 'Mang 5 Lời chúc (1101) hoặc 3 Lời chúc VIP (1102) về Thỏ Đỏ đổi quà giá trị và cộng điểm Đua Top.'],
            ],
            'recipes' => [
                ['npc' => 'Thỏ Đỏ (Map 0, 5, 7, 14)', 'inputs' => '3 Đất (1093) + 3 Phân bón (1094) + 3 Hạt mầm (1095) + 3 Thuốc TT (1096) + 1 Chậu sứ (1097)', 'outputs' => '1 Chậu hoa hồng xanh (1099)', 'points' => '+3 điểm'],
                ['npc' => 'Mở túi (Chậu 1099)', 'inputs' => '1 Chậu hoa hồng xanh (1099)', 'outputs' => 'Lời chúc x2 (1101), Lời chúc VIP (1102), Chậu hoa ăn thịt (1100), Thỏi vàng (1–3), ĐNC, Buff C2, SPL', 'points' => '+2 điểm'],
                ['npc' => 'Thỏ Đỏ (Map 0, 5, 7, 14)', 'inputs' => '5 Lời chúc (1101)', 'outputs' => 'Ngẫu nhiên Thỏi vàng (1–2) hoặc Buff (1–3)', 'points' => '+3 điểm'],
                ['npc' => 'Thỏ Đỏ (Map 0, 5, 7, 14)', 'inputs' => '3 Lời chúc VIP (1102)', 'outputs' => 'Ngẫu nhiên Thỏi vàng (2–5), Buff Cấp 2 (1150–1153) hoặc Chậu hoa (1099)', 'points' => '+8 điểm'],
            ],
            'point_rules' => [
                ['action' => 'Mở 1 Chậu hoa hồng xanh (1099)', 'points' => '+2 điểm'],
                ['action' => 'Ghép 1 Chậu hoa hồng xanh (1099) / Đổi 5 Lời chúc (1101)', 'points' => '+3 điểm'],
                ['action' => 'Đổi 3 Lời chúc VIP (1102)', 'points' => '+8 điểm'],
            ],
            'notes' => [
                'Chậu hoa ăn thịt (1100 — đeo lưng): khi sử dụng sẽ cắn mất 5% HP tối đa của toàn bộ người chơi khác trong cùng khu (luôn chừa tối thiểu 1 HP, không gây chết oan).',
                'Luôn giữ ít nhất 1 ô trống hành trang trước khi ghép hoặc mở Chậu hoa.',
                'Đổi 3 Lời chúc VIP có cơ hội trả lại 1 Chậu hoa hồng xanh (1099) để tiếp tục mở cộng thêm điểm.',
            ],
            'quests' => [
                ['code' => '83-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn 5 Nguyên Liệu Trồng Hoa (4%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Train quái gom đủ Đất trồng, Phân bón, Hạt mầm, Thuốc tăng trưởng và Chậu sứ.', 'reward' => '5 nguyên liệu (1093–1097)', 'limit' => 'Không giới hạn'],
                ['code' => '83-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Ghép & Mở Chậu Hoa Hồng Xanh', 'location' => 'NPC Thỏ Đỏ (Map 0, 5, 7, 14)', 'detail' => 'Ghép Chậu 1099 (+3đ) và mở trực tiếp trong túi (+2đ) săn Lời chúc VIP & Hoa ăn thịt.', 'reward' => 'Lời chúc VIP +5đ tổng', 'limit' => 'Không giới hạn'],
                ['code' => '83-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi Lời Chúc & Lời Chúc VIP', 'location' => 'NPC Thỏ Đỏ (Map 0, 5, 7, 14)', 'detail' => 'Dùng 5 Lời chúc (1101) đổi Buff/Thỏi vàng hoặc 3 Lời chúc VIP (1102) săn Buff C2 & Thỏi vàng x2–5.', 'reward' => 'Thỏi vàng +3~+8đ', 'limit' => 'Theo lượt sự kiện'],
            ],
        ],
        'CHRISTMAS' => [
            'key' => 'CHRISTMAS',
            'label' => 'Sự Kiện Giáng Sinh — Đại Hội Bông Tuyết',
            'short_label' => 'Giáng Sinh',
            'subtitle' => 'Cây Thông Noel, Người Tuyết Băng Giá, Goku Santa, ChiChi Tuần Lộc & Rồng Băng 5 Điều Ước',
            'badge' => 'Noel',
            'parallel' => false,
            'forum_post_id' => 109,
            'boss_hint' => 'Ông Già Noel (30), Goku Santa (3 — map 105–107), ChiChi Tuần Lộc (3 — map 105–107)',
            'npc_hint' => 'Ông Già Noel (ID 78 — Đảo Kamê map 5) & Cây Thông Noel (ID 79 — 3 Làng 0, 7, 14)',
            'summary' => 'Đánh quái rơi 5 phụ kiện trang trí Cây Thông (1459–1463) và 4 nguyên liệu Người Tuyết (1444–1447, tại map tuyết 105–107). Trang trí Cây Thông, chế Người Tuyết Băng Giá tại Ông Già Noel, nhặt Hộp quà (648) bằng Tất vớ (649) và gọi Rồng Băng 5 điều ước.',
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
                ['step' => 'Bước 1', 'title' => 'Farm Phụ Kiện & Nguyên Liệu Tuyết', 'desc' => 'Đánh quái rơi Chuông, Quả châu, Ngôi sao, Dây kim tuyến, Móc treo (1459–1463: 5% ở map 105–107, 2% map khác) + riêng map Cold 105–107 rơi thêm 2% Mũi cà rốt, Tảng tuyết, Tay gỗ, Khăn choàng (1444–1447).'],
                ['step' => 'Bước 2', 'title' => 'Trang Trí Cây Thông (3 Làng)', 'desc' => 'Mang bộ 5 phụ kiện tới NPC Cây Thông Noel ở Làng Aru (0), Mori (7), Kakarot (14). Nộp x1 (+2đ) hoặc Siêu đẹp x10 (+20đ, chắc chắn nhận Người tuyết băng giá + 2 Thỏi vàng + 1 đồ hiếm!).'],
                ['step' => 'Bước 3', 'title' => 'Chế Người Tuyết & Đổi Quà Noel', 'desc' => 'Gặp Ông Già Noel (Đảo Kamê — map 5) mua Tất vớ (649) giá 10M vàng, làm Người tuyết (1448) → Người tuyết băng giá (1449) → đổi Cải trang Goku Santa / ChiChi Tuần Lộc (10% vĩnh viễn).'],
                ['step' => 'Bước 4', 'title' => 'Săn Boss, Mở Hộp 648 & Gọi Rồng Băng', 'desc' => 'Mang Tất vớ (649) nhặt Hộp quà 648 từ 30 Ông Già Noel, săn Goku Santa / ChiChi Tuần Lộc, mở 648 gom đủ Ngọc Rồng Băng 1–7 sao (925–931) gọi Rồng Băng (5 điều ước, +10đ).'],
            ],
            'recipes' => [
                ['npc' => 'Ông Già Noel (Map 5)', 'inputs' => '10.000.000 vàng', 'outputs' => '1 Tất, vớ Giáng Sinh (649) — dùng nhặt Hộp 648 & ghép tuyết', 'points' => '—'],
                ['npc' => 'Cây Thông Noel (Map 0, 7, 14)', 'inputs' => 'x1 mỗi loại: Chuông (1459), Quả châu (1460), Ngôi sao (1461), Dây KT (1462), Móc treo (1463)', 'outputs' => 'Ngẫu nhiên Tất (2–3), Hộp 648 (1–2), Thỏi vàng (1–2) hoặc Người tuyết (1448)', 'points' => '+2 điểm'],
                ['npc' => 'Cây Thông Noel (Map 0, 7, 14)', 'inputs' => 'x10 mỗi loại (5 phụ kiện 1459–1463) — cần ≥ 3 ô trống', 'outputs' => '1 Người tuyết băng (1449) + 2 Thỏi vàng (457) + 1 đồ hiếm (CT/Pet/Tuần lộc/Danh hiệu X-mas, 10–15% VV)', 'points' => '+20 điểm'],
                ['npc' => 'Ông Già Noel (Map 5)', 'inputs' => '10 Mũi cà rốt (1444) + 10 Tảng tuyết (1445) + 10 Tay gỗ (1446) + 10 Khăn choàng (1447)', 'outputs' => '1 Người tuyết (1448)', 'points' => '+3 điểm'],
                ['npc' => 'Ông Già Noel (Map 5)', 'inputs' => '1 Người tuyết (1448) + 10 Tảng tuyết (1445) + 5 Tất vớ (649)', 'outputs' => '1 Người tuyết băng giá (1449)', 'points' => '+5 điểm'],
                ['npc' => 'Ông Già Noel (Map 5)', 'inputs' => '1 Người tuyết băng giá (1449)', 'outputs' => 'Ngẫu nhiên CT Goku Santa (1424), CT ChiChi (1436), Pet, Quả bóng tuyết, Kiếm Kitetsu, Trực thăng / Tuần lộc (10% VV) hoặc 2 Hộp 648', 'points' => '+10 điểm'],
                ['npc' => 'Mở túi (Hộp quà 648)', 'inputs' => '1 Hộp quà Giáng Sinh (648)', 'outputs' => 'Ngọc xanh (10–20), Ngọc Rồng Băng (925–931), ĐNC (1–5), Mảnh Thiên Sứ (1–5), SPL (1–5), Kẹo GS (533), Capsule kỳ bí (380)', 'points' => '+2 điểm'],
                ['npc' => 'Ăn trực tiếp (Kẹo 533)', 'inputs' => '1 Kẹo Giáng Sinh (533)', 'outputs' => 'Hồi đầy HP/KI + 1–5 Ngọc xanh', 'points' => '+1 điểm'],
                ['npc' => 'Ngoài 3 làng (map ≠ 0, 7, 14)', 'inputs' => 'Đủ bộ 7 viên Ngọc Rồng Băng 1–7 sao (925–931)', 'outputs' => 'Triệu hồi Rồng Băng Shenron (5 điều ước, 5 phút chọn, cooldown 10p)', 'points' => '+10 điểm'],
            ],
            'point_rules' => [
                ['action' => 'Ăn 1 Kẹo Giáng Sinh (533)', 'points' => '+1 điểm'],
                ['action' => 'Trang trí Cây Thông x1 / Mở 1 Hộp quà 648', 'points' => '+2 điểm'],
                ['action' => 'Chế 1 Người tuyết (1448)', 'points' => '+3 điểm'],
                ['action' => 'Chế 1 Người tuyết băng (1449) / Hạ Goku Santa / Hạ ChiChi Tuần Lộc', 'points' => '+5 điểm'],
                ['action' => 'Đổi quà Noel tại Ông Già Noel / Triệu hồi Rồng Băng', 'points' => '+10 điểm'],
                ['action' => 'Trang trí Cây Thông Siêu đẹp x10', 'points' => '+20 điểm'],
            ],
            'wishes' => [
                'Điều ước 1: Đổi ngẫu nhiên chiêu 3 & 4 của Đệ tử (yêu cầu đệ đã mở chiêu 3; có thể trùng skill cũ).',
                'Điều ước 2: Thay đổi nội tại (yêu cầu sức mạnh nhân vật ≥ 10 tỷ).',
                'Điều ước 3: Cải trang Siêu Thần theo hành tinh (905/907/911 — HSD 90 ngày, +22% SĐ, +400 Giáp, +30% né đòn, Dịch chuyển tức thời).',
                'Điều ước 4: Cải trang Black Gohan Rose (883 — HSD 90 ngày, +24% SĐ, +3% CM, +19% KI, +10% hồi HP).',
                'Điều ước 5: Tăng +10% HP, KI, Sức đánh trong 30 phút (cộng dồn thời gian, tối đa 32.767 giây).',
            ],
            'notes' => [
                'Map tuyết Cold (105, 106, 107) là bãi farm ngon nhất mùa Noel: rơi 5% phụ kiện Cây Thông VÀ thêm 2% nguyên liệu làm Người Tuyết.',
                'Khi nhặt Hộp quà 648 do Ông Già Noel thả rơi bắt buộc phải có ít nhất 1 Tất, vớ Giáng Sinh (649) trong túi (mỗi lần nhặt trừ 1 Tất).',
                'Trang trí Cây Thông Siêu đẹp (x10) yêu cầu tối thiểu 3 ô trống hành trang để nhận đủ 3 phần quà.',
                'Triệu hồi Rồng Băng KHÔNG dùng được tại 3 Làng (0, 7, 14) — hãy ra map ngoài làng. Thời gian chọn điều ước là 5 phút, hồi chiêu gọi lại 10 phút.',
            ],
            'quests' => [
                ['code' => 'NOEL-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Farm Phụ Kiện Cây Thông & Nguyên Liệu Tuyết', 'location' => 'Map tuyết 105–107 (khuyến nghị) & toàn server', 'detail' => 'Phụ kiện 1459–1463 rơi 5% ở map 105–107 (2% map khác); nguyên liệu Người tuyết 1444–1447 rơi 2% ở map 105–107.', 'reward' => '9 loại nguyên liệu Noel', 'limit' => 'Không giới hạn'],
                ['code' => 'NOEL-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Trang Trí Cây Thông Noel (x1 / x10)', 'location' => '3 Làng: Aru (0), Mori (7), Kakarot (14)', 'detail' => 'Mốc x10 chắc chắn ra Người tuyết băng giá, 2 Thỏi vàng và 1 đồ Noel hiếm (10–15% VV) — cách cày Top nhanh nhất!', 'reward' => 'Đồ hiếm +2 / +20 điểm', 'limit' => 'Không giới hạn'],
                ['code' => 'NOEL-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Làm Người Tuyết & Đổi Quà Ông Già Noel', 'location' => 'Đảo Kamê (map 5 — NPC 78)', 'detail' => 'Mua Tất vớ (10M), ghép Người tuyết → Người tuyết băng giá → đổi CT Goku Santa / ChiChi Tuần Lộc (10% VV).', 'reward' => 'CT/Pet VIP +3/+5/+10đ', 'limit' => 'Không giới hạn'],
                ['code' => 'NOEL-04', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn 30 Ông Già Noel, Goku Santa & ChiChi Tuần Lộc', 'location' => 'Toàn server & map tuyết 105–107', 'detail' => 'Ông Già Noel rải Hộp 648 mỗi 60s (cần Tất 649 để nhặt). Goku Santa & ChiChi rơi CT Noel, Hộp 648, Tất & nguyên liệu tuyết.', 'reward' => 'CT/Hộp 648 +5đ/Boss', 'limit' => 'Hồi sinh liên tục'],
                ['code' => 'NOEL-05', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Triệu Hồi Rồng Băng (5 Điều Ước)', 'location' => 'Mọi map ngoài 3 Làng (0, 7, 14)', 'detail' => 'Gom đủ Ngọc Rồng Băng 1–7 sao (925–931) từ Hộp quà 648. Có 5 phút để chọn 1 trong 5 điều ước VIP (hồi chiêu 10 phút).', 'reward' => 'Điều ước VIP +10 điểm', 'limit' => 'Mỗi 10 phút'],
            ],
        ],
        'HALLOWEEN' => [
            'key' => 'HALLOWEEN',
            'label' => 'Sự Kiện Halloween — Lễ Hội Ma Quái',
            'short_label' => 'Halloween',
            'subtitle' => 'Bí Ma, Ma Trơi, Dơi Nhí, Capsule Halloween (818) & Hòm VIP (1116)',
            'badge' => 'Halloween',
            'parallel' => false,
            'forum_post_id' => 117,
            'boss_hint' => '10 Bí Ma, 10 Ma Trơi & 10 Dơi Nhí khắp 3 hành tinh (rơi Bí ngô, hóa trang ma)',
            'npc_hint' => 'NPC Sứ Giả Sự Kiện — Thỏ Đỏ (Đảo Kamê map 5 & 3 Làng 0, 7, 14)',
            'summary' => 'Đánh quái (4%) và săn 30 Boss Halloween rơi Bí ngô (585) cùng 3 loại Kẹo (899, 901, 1357). Gặp Thỏ Đỏ đổi Capsule Halloween (818) & Hòm Halloween VIP (1116) săn Chổi bay, CT Cađíc SSJ Blue & đua Top.',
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
                ['step' => 'Bước 1', 'title' => 'Train Quái Gom Bí Ngô & Kẹo (4%)', 'desc' => 'Đánh quái toàn server (4%) rơi Bí ngô (585), Kẹo một mắt (899), Kẹo bàn tay (901), Kẹo bí ngô (1357).'],
                ['step' => 'Bước 2', 'title' => 'Săn 30 Boss Ma Quái', 'desc' => 'Truy lùng 10 Bí Ma, 10 Ma Trơi và 10 Dơi Nhí khắp 3 hành tinh để rơi thêm Bí ngô (585) và nhận +3 điểm Đua Top mỗi con.'],
                ['step' => 'Bước 3', 'title' => 'Đổi Capsule & Hòm VIP (Thỏ Đỏ)', 'desc' => 'Gặp Sứ Giả Sự Kiện — Thỏ Đỏ (Map 0, 5, 7, 14) đổi Capsule Halloween (818) và nâng cấp lên Hòm Halloween VIP (1116).'],
                ['step' => 'Bước 4', 'title' => 'Mở Quà & Leo BXH', 'desc' => 'Mở Capsule (818) & Hòm VIP (1116) săn Thỏi vàng, Chổi bay Phù Thủy, CT Cađíc SSJ Blue (10% VV) và tích điểm Đua Top.'],
            ],
            'recipes' => [
                ['npc' => 'Thỏ Đỏ (Map 0, 5, 7, 14)', 'inputs' => '5 Bí ngô (585) + 5 Kẹo một mắt (899) + 5 Kẹo bàn tay (901) + 5 Kẹo bí ngô (1357)', 'outputs' => '1 Capsule Halloween (818)', 'points' => '+3 điểm'],
                ['npc' => 'Thỏ Đỏ (Map 0, 5, 7, 14)', 'inputs' => '3 Capsule Halloween (818) + 10.000.000 vàng', 'outputs' => '1 Hòm Halloween VIP (1116)', 'points' => '+10 điểm'],
                ['npc' => 'Mở túi (Capsule 818)', 'inputs' => '1 Capsule Halloween (818)', 'outputs' => 'Thỏi vàng (1–2), ĐNC (1–3), Bí ngô (585), Ngọc Rồng Bí ngô 3–4 sao (704/705)', 'points' => '+2 điểm'],
                ['npc' => 'Mở túi (Hòm VIP 1116)', 'inputs' => '1 Hòm Halloween VIP (1116)', 'outputs' => 'Thỏi vàng (2–5), Đá ngũ sắc (3), Buff C2, Chổi bay Phù Thủy (743), CT Cađíc SSJ Blue (1746 — 10% VV)', 'points' => '+5 điểm'],
            ],
            'point_rules' => [
                ['action' => 'Mở 1 Capsule Halloween (818)', 'points' => '+2 điểm'],
                ['action' => 'Đổi 1 Capsule Halloween (818) / Hạ Bí Ma, Ma Trơi hoặc Dơi Nhí', 'points' => '+3 điểm'],
                ['action' => 'Mở 1 Hòm Halloween VIP (1116)', 'points' => '+5 điểm'],
                ['action' => 'Đổi 1 Hòm Halloween VIP (1116)', 'points' => '+10 điểm'],
            ],
            'notes' => [
                'Hiệu ứng hóa trang ma từ Boss đã được vá tự hết đúng thời hạn (không còn bị dính ma vĩnh viễn).',
                'Luôn giữ ít nhất 1 ô trống hành trang trước khi đổi hoặc mở hộp quà Halloween.',
            ],
            'quests' => [
                ['code' => 'HW-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Bí Ngô & 3 Loại Kẹo (4%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Đánh quái rơi Bí ngô (585), Kẹo một mắt (899), Kẹo bàn tay (901), Kẹo bí ngô (1357).', 'reward' => '4 loại nguyên liệu Halloween', 'limit' => 'Không giới hạn'],
                ['code' => 'HW-02', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn 10 Bí Ma, 10 Ma Trơi & 10 Dơi Nhí', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Hạ 3 dòng Boss Halloween nhận Bí ngô (585) và điểm cống hiến Đua Top.', 'reward' => 'Bí ngô +3 điểm/Boss', 'limit' => '30 Boss hồi sinh'],
                ['code' => 'HW-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi & Mở Capsule / Hòm Halloween VIP', 'location' => 'NPC Thỏ Đỏ (Map 0, 5, 7, 14)', 'detail' => 'Ghép Capsule 818 và nâng lên Hòm VIP 1116 săn Chổi bay & CT Cađíc SSJ Blue.', 'reward' => 'Quà VIP +2~+10đ', 'limit' => 'Không giới hạn'],
            ],
        ],
        'HUNG_VUONG' => [
            'key' => 'HUNG_VUONG',
            'label' => 'Sự Kiện Giỗ Tổ Hùng Vương',
            'short_label' => 'Hùng Vương',
            'subtitle' => 'Vua Hùng (Đảo Kamê), Nồi Bánh, Trồng Dưa Hấu, Sơn Tinh & Thủy Tinh',
            'badge' => 'Hùng Vương',
            'parallel' => false,
            'forum_post_id' => 119,
            'boss_hint' => '10 cặp Boss Sơn Tinh & Thủy Tinh (rơi Ngà voi, Cựa gà, Hồng mao)',
            'npc_hint' => 'NPC Vua Hùng (ID 52 — Đảo Kamê map 5) & Nồi Bánh (ID 66 — Map 0, 5, 7, 14)',
            'summary' => 'Đánh quái (5%) rơi đủ 10 nguyên liệu bánh & sính lễ, săn Sơn Tinh & Thủy Tinh, nấu Bánh Dầy/Bánh Chưng tại Nồi Bánh, trồng Dưa Hấu đổi Ngọc xanh và dâng lễ tại Vua Hùng đổi Hộp Quà Thường/VIP (5–10% vĩnh viễn!).',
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
                ['step' => 'Bước 1', 'title' => 'Farm 10 Nguyên Liệu (5%)', 'desc' => 'Đánh quái toàn bản đồ (5%) rơi Cơm nếp, Bột gạo, Muối tiêu, Chả lụa, Đậu xanh, Thịt tươi, Ngà voi, Cựa gà, Hồng mao và Tem Mai An Tiêm.'],
                ['step' => 'Bước 2', 'title' => 'Nấu Bánh Dầy & Bánh Chưng', 'desc' => 'Gặp NPC Nồi Bánh tại Đảo Kamê & 3 Làng để nấu Bánh Dầy (1542) hoặc Bánh Chưng Lang Liêu (1556) — mỗi nồi +1 điểm Đua Top.'],
                ['step' => 'Bước 3', 'title' => 'Săn Sơn Tinh & Thủy Tinh', 'desc' => 'Hạ 10 cặp Boss Sơn Tinh & Thủy Tinh để gom nhanh lễ vật Ngà voi (1220), Cựa gà (1221), Hồng mao (1222) và +5 điểm/Boss.'],
                ['step' => 'Bước 4', 'title' => 'Dâng Lễ & Trồng Dưa Hấu Tại Vua Hùng', 'desc' => 'Dâng lễ đổi Hộp Quà Thường (1776) / VIP (1777), dâng bánh, hoặc đăng ký trồng Dưa Hấu (15p đầu mỗi giờ, max 10 suất) đổi tối đa 250 Ngọc!'],
            ],
            'recipes' => [
                ['npc' => 'Nồi Bánh (Map 0, 5, 7, 14)', 'inputs' => '99 Cơm nếp (1546) + 10 Bột gạo (1547) + 10 Muối tiêu (1545) + 1 Chả lụa (1544)', 'outputs' => '1 Bánh Dầy (1542, HSD 30 ngày)', 'points' => '+1 điểm'],
                ['npc' => 'Nồi Bánh (Map 0, 5, 7, 14)', 'inputs' => '99 Cơm nếp (1546) + 99 Đậu xanh (1548) + 99 Thịt tươi (1549)', 'outputs' => '1 Bánh Chưng Lang Liêu (1556, HSD 30 ngày)', 'points' => '+1 điểm'],
                ['npc' => 'Vua Hùng (Map 5)', 'inputs' => '9 Ngà voi (1220) + 9 Cựa gà (1221) + 9 Hồng mao (1222) + 1.000.000 vàng', 'outputs' => '1 Hộp Quà Thường (1776)', 'points' => '+3 điểm'],
                ['npc' => 'Vua Hùng (Map 5)', 'inputs' => '9 Ngà voi (1220) + 9 Cựa gà (1221) + 9 Hồng mao (1222) + 10 Ngọc xanh', 'outputs' => '1 Hộp Quà VIP (1777)', 'points' => '+8 điểm'],
                ['npc' => 'Mở túi (Hộp 1776 / VIP 1777)', 'inputs' => '1 Hộp Quà Thường (1776) / VIP (1777)', 'outputs' => '1776: đồ 1772/1773 (+10%, 5% VV) · 1777: đồ 1761/1731/1732 (+25%, 10% VV)', 'points' => '+2đ / +5đ'],
                ['npc' => 'Vua Hùng (Map 5)', 'inputs' => '1 Bánh Dầy (1542) / 1 Bánh Chưng (1556)', 'outputs' => 'Bánh Dầy: ĐNC / Cỏ 4 lá · Bánh Chưng: Buff C2 / Cỏ 4 lá / 1423 / 1438 / 1634', 'points' => '+2đ / +3đ'],
                ['npc' => 'Vua Hùng (Map 5)', 'inputs' => 'Dưa Hấu (569) + Tem (1558): 1+1 / 10+2 / 20+3 / 25+4 / 30+5', 'outputs' => '5 / 40 / 120 / 185 / 250 Ngọc xanh', 'points' => '+5 điểm'],
            ],
            'point_rules' => [
                ['action' => 'Nấu 1 Bánh Dầy hoặc Bánh Chưng tại Nồi Bánh', 'points' => '+1 điểm'],
                ['action' => 'Dâng 1 Bánh Dầy / Mở 1 Hộp Quà Thường (1776)', 'points' => '+2 điểm'],
                ['action' => 'Dâng 1 Bánh Chưng / Đổi 1 Hộp Quà Thường (1776)', 'points' => '+3 điểm'],
                ['action' => 'Đổi Dưa Hấu lấy Ngọc / Mở Hộp VIP (1777) / Hạ Sơn Tinh & Thủy Tinh', 'points' => '+5 điểm'],
                ['action' => 'Đổi 1 Hộp Quà VIP (1777)', 'points' => '+8 điểm'],
            ],
            'notes' => [
                'Trong 15 phút đầu mỗi giờ, nút "Trồng Dưa Hấu" xuất hiện chung ở menu chính Vua Hùng (tối đa 10 người/phiên giờ, tự làm mới mỗi giờ — KHÔNG khóa các menu dâng lễ).',
                'Đã vá lỗi mất quà khi đầy túi ở Vua Hùng & lỗi đồ vĩnh viễn 0 ngày ở Hộp Quà Thường/VIP (giờ vĩnh viễn thật: 5% Hộp Thường, 10% Hộp VIP).',
                'Nồi Bánh chỉ hiển thị đúng công thức của sự kiện đang bật (không lẫn bánh Trung Thu).',
            ],
            'quests' => [
                ['code' => 'HV-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập 10 Nguyên Liệu Hùng Vương (5%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Rơi nguyên liệu nấu Bánh Dầy/Chưng, Ngà voi, Cựa gà, Hồng mao và Tem Mai An Tiêm.', 'reward' => '10 loại nguyên liệu lễ', 'limit' => 'Không giới hạn'],
                ['code' => 'HV-02', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Khiêu Chiến 10 Cặp Sơn Tinh & Thủy Tinh', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Hạ Boss thu thập thêm lễ vật Ngà voi / Cựa gà / Hồng mao nhanh chóng.', 'reward' => 'Lễ vật +5 điểm/Boss', 'limit' => '10 cặp hồi sinh'],
                ['code' => 'HV-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Nấu Bánh & Dâng Lễ Đổi Hộp VIP', 'location' => 'Nồi Bánh (0, 5, 7, 14) & Vua Hùng (Map 5)', 'detail' => 'Nấu bánh dâng lễ và đổi Hộp Quà Thường (1776) / VIP (1777) với tỷ lệ vĩnh viễn thật.', 'reward' => 'Đồ +25% +1~+8đ', 'limit' => 'Không giới hạn'],
                ['code' => 'HV-04', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Trồng Dưa Hấu Đổi Tối Đa 250 Ngọc', 'location' => 'Vua Hùng (Đảo Kamê — map 5)', 'detail' => 'Đăng ký trong 15 phút đầu mỗi giờ (tối đa 10 người/phiên), chờ chín 6 giờ thu hoạch đổi Ngọc xanh.', 'reward' => '5–250 Ngọc +5đ', 'limit' => '1 cây / phiên giờ'],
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
            'boss_hint' => 'Nhật Thần, Nguyệt Thần (10), Khỉ Đột (10) & Thỏ Đại Ca (5)',
            'npc_hint' => 'Nồi Bánh (0, 5, 7, 14), NPC Trung Thu (Map 5) & Thỏ Đại Ca (Map 0, 7, 14)',
            'summary' => 'Đánh quái (4%) rơi 6 nguyên liệu nấu bánh & lồng đèn treo. Nấu bánh tại Nồi Bánh, dùng Kiếm Gỗ (1304) hạ Nhật/Nguyệt Thần, đổi Hộp bánh đặc biệt (1701), Lồng đèn, Capsule (737) & Quà VIP đua Top.',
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
                ['step' => 'Bước 1', 'title' => 'Train Quái Gom 6 Nguyên Liệu (4%)', 'desc' => 'Đánh quái toàn server (4%) rơi Trứng vịt muối (886), Gà quay (887), Bột mì (888), Đậu xanh (889), Hạt sen (1312) và Lồng đèn treo (1311).'],
                ['step' => 'Bước 2', 'title' => 'Nấu Bánh Trung Thu Tại Nồi Bánh', 'desc' => 'Gặp Nồi Bánh (Map 0, 5, 7, 14) nấu Bánh TT Gà Quay (20% tặng thêm Thập Cẩm 891) và Bánh TT Hạt Sen (HSD 30 ngày).'],
                ['step' => 'Bước 3', 'title' => 'Săn Nhật/Nguyệt Thần, Khỉ Đột & Thỏ', 'desc' => 'Săn Khỉ Đột lấy Đuôi khỉ (1045), Thỏ Đại Ca lấy Cà rốt (462) & Kiếm Gỗ (1304). Bắt buộc cầm Kiếm Gỗ để gây dame thật cho Nhật/Nguyệt Thần!'],
                ['step' => 'Bước 4', 'title' => 'Đổi Hộp Bánh VIP & Quà Đua Top', 'desc' => 'Đổi Hộp bánh đặc biệt (1701), Lồng đèn (10% VV), Capsule (737) và Quà VIP tại NPC Trung Thu (Map 5) & Thỏ Đại Ca (Map 0, 7, 14).'],
            ],
            'recipes' => [
                ['npc' => 'Nồi Bánh (Map 0, 5, 7, 14)', 'inputs' => '10 Bột mì (888) + 10 Đậu xanh (889) + 10 Trứng vịt (886) + 1 Gà quay (887)', 'outputs' => '1 Bánh Gà quay (890) + 20% tặng thêm 1 Bánh Thập cẩm (891)', 'points' => '+1 điểm'],
                ['npc' => 'Nồi Bánh (Map 0, 5, 7, 14)', 'inputs' => '10 Bột mì (888) + 10 Đậu xanh (889) + 10 Hạt sen (1312)', 'outputs' => '1 Bánh Hạt sen (1313)', 'points' => '+1 điểm'],
                ['npc' => 'NPC Trung Thu (Map 5)', 'inputs' => '5 Gà quay (890) + 5 Thập cẩm (891) + 5 Hạt sen (1313)', 'outputs' => '1 Hộp bánh TT đặc biệt (1701)', 'points' => '+5 điểm'],
                ['npc' => 'NPC Trung Thu (Map 5)', 'inputs' => '2 Gà quay (890) + 2 Thập cẩm (891)', 'outputs' => '1 Lồng đèn 467–471 (+5–10% SĐ, +5–12% HP/KI, 10% VV)', 'points' => '+2 điểm'],
                ['npc' => 'NPC Trung Thu (Map 5)', 'inputs' => '10 Đuôi khỉ (1045) hoặc 10 Lồng đèn treo (1311)', 'outputs' => '1 Capsule Trung Thu (737)', 'points' => '+2 điểm'],
                ['npc' => 'NPC Trung Thu (Map 5)', 'inputs' => '3 Hộp bánh TT đặc biệt (1701)', 'outputs' => 'CT Gogeta/Hằng Nga (+20–28% all, +5–12% CM) hoặc 1025/1188/1202 (15% VV)', 'points' => '+15 điểm'],
                ['npc' => 'Thỏ Đại Ca (Map 0, 7, 14)', 'inputs' => '10 Củ cà rốt (462)', 'outputs' => '2 Bánh TT / 1 Capsule 737 / Thỏ xám-trắng / Lồng đèn 7 ngày', 'points' => '+2 điểm'],
                ['npc' => 'Thỏ Đại Ca (Map 0, 7, 14)', 'inputs' => '1 Thỏ xám (892) + 1 Thỏ trắng (893)', 'outputs' => '1 Hộp bánh TT đặc biệt (1701)', 'points' => '+5 điểm'],
                ['npc' => 'Mở túi (1701 / 737)', 'inputs' => '1 Hộp 1701 / 1 Capsule 737', 'outputs' => '1701: CT/Pet/Lồng đèn/Thỏi vàng · 737: Bánh TT/Cà rốt/Thỏ/Kiếm gỗ', 'points' => '+3đ / +1đ'],
            ],
            'point_rules' => [
                ['action' => 'Nấu 1 Bánh Trung Thu / Mở 1 Capsule 737', 'points' => '+1 điểm'],
                ['action' => 'Đổi Lồng đèn / Đổi 10 Đuôi khỉ / Đổi 10 Lồng đèn treo / Đổi 10 Cà rốt / Hạ Khỉ Đột', 'points' => '+2 điểm'],
                ['action' => 'Mở 1 Hộp bánh đặc biệt (1701) / Hạ Nhật, Nguyệt Thần hoặc Thỏ Đại Ca', 'points' => '+3 điểm'],
                ['action' => 'Đổi 1 Hộp bánh đặc biệt (1701) / Đổi cặp Thỏ xám + trắng', 'points' => '+5 điểm'],
                ['action' => 'Đổi Quà VIP (3 hộp 1701)', 'points' => '+15 điểm'],
            ],
            'notes' => [
                'Nhật Thần & Nguyệt Thần yêu cầu mang Kiếm Gỗ (1304) để gây sát thương thật (khi hạ sẽ trừ 1 Kiếm Gỗ).',
                'Menu Nồi Bánh đã tách riêng — khi bật Trung Thu chỉ hiển thị đúng 2 công thức bánh Trung Thu.',
                'Luôn giữ ít nhất 1 ô trống (2 ô nếu muốn nhận thêm 20% Bánh Thập Cẩm khi nấu Gà Quay).',
            ],
            'quests' => [
                ['code' => 'TT-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn 6 Nguyên Liệu Nấu Bánh (4%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Gom bột mì, đậu xanh, trứng vịt muối, gà quay, hạt sen và lồng đèn treo.', 'reward' => '6 loại nguyên liệu TT', 'limit' => 'Không giới hạn'],
                ['code' => 'TT-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Nấu Bánh & Đổi Quà Trung Thu', 'location' => 'Nồi Bánh, NPC Trung Thu (5) & Thỏ Đại Ca (0, 7, 14)', 'detail' => 'Đổi Hộp bánh 1701 (+5đ), Lồng đèn (+2đ), Capsule 737 (+2đ) và Quà VIP (+15đ).', 'reward' => 'CT Gogeta/Hằng Nga +1~+15đ', 'limit' => 'Không giới hạn'],
                ['code' => 'TT-03', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn Khỉ Đột, Nhật/Nguyệt Thần & Thỏ Đại Ca', 'location' => 'Rải rác các bản đồ 3 hành tinh', 'detail' => 'Săn Kiếm Gỗ (1304) từ Thỏ Đại Ca/Capsule 737 rồi dùng đánh Nhật & Nguyệt Thần.', 'reward' => 'CT Nhật/Nguyệt Thần +2~+3đ', 'limit' => 'Hồi sinh liên tục'],
            ],
        ],
        'SUMMER_EVENT' => [
            'key' => 'SUMMER_EVENT',
            'label' => 'Sự Kiện Hè & Thiếu Nhi',
            'short_label' => 'Sự Kiện Hè',
            'subtitle' => '20 Boss Mặt Trời, Xe Nước Mía (3 Làng), Shop ChiChi & Hộp Quà Thiếu Nhi',
            'badge' => 'Mùa Hè',
            'parallel' => false,
            'forum_post_id' => 120,
            'boss_hint' => '20 Boss Mặt Trời rải đều các khu ở Làng Aru (0), Kamê (5), Mori (7), Kakarot (14)',
            'npc_hint' => 'NPC Xe Nước Mía (ID 84 — 3 Làng 0, 7, 14) & ChiChi (ID 81 — Đảo Kamê map 5)',
            'summary' => 'Đánh quái (5%) & săn 20 Boss Mặt Trời rơi Khúc mía (1612). Mua Nước đá (1613) tại Shop ChiChi để ép Ly Nước Mía (1614–1616) tại Xe Nước Mía, đổi Hộp quà thiếu nhi (1608) & đua Top Hè.',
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
                ['step' => 'Bước 1', 'title' => 'Săn Khúc Mía (5%) & 20 Boss Mặt Trời', 'desc' => 'Đánh quái toàn bản đồ rơi 5% Khúc mía (1612). Săn thêm 20 Boss Mặt Trời tại map 0, 5, 7, 14 nhận 1–2 Khúc mía, Mặt trời tí hon (1562) và +5 điểm/Boss.'],
                ['step' => 'Bước 2', 'title' => 'Mua Nước Đá & Kem Tại Shop ChiChi', 'desc' => 'Tới Đảo Kamê (map 5) gặp NPC ChiChi mở Shop mua Nước đá (1613), Kem trái cây (1609) & Pet Zịt vàng.'],
                ['step' => 'Bước 3', 'title' => 'Ép Ly Nước Mía Tại 3 Làng', 'desc' => 'Mang Khúc mía + Nước đá + vàng tới Xe Nước Mía (0, 7, 14) ép x1 (+1đ) hoặc x10 (+10đ) nhận Ly mía 1614/1615/1616 (đã fix đủ thời gian buff!).'],
                ['step' => 'Bước 4', 'title' => 'Đổi Hộp Quà Thiếu Nhi & Leo Top', 'desc' => 'Đổi 10 Khúc mía + 5M vàng lấy Hộp quà thiếu nhi (1608) tại ChiChi, mở 1608 (50% VV) và Kem trái cây (1609, 10% VV) cày Top Hè.'],
            ],
            'recipes' => [
                ['npc' => 'Xe Nước Mía (Map 0, 7, 14)', 'inputs' => '5 Khúc mía (1612) + 2 Nước đá (1613) + 5.000.000 vàng', 'outputs' => '1 Ly nước mía ngẫu nhiên (1614 / 1615 / 1616)', 'points' => '+1 điểm'],
                ['npc' => 'Xe Nước Mía (Map 0, 7, 14)', 'inputs' => '50 Khúc mía + 20 Nước đá + 50.000.000 vàng (cần ≥ 3 ô trống)', 'outputs' => '10 Ly nước mía ngẫu nhiên (1614 / 1615 / 1616)', 'points' => '+10 điểm'],
                ['npc' => 'ChiChi (Map 5)', 'inputs' => '10 Khúc mía (1612) + 5.000.000 vàng', 'outputs' => '1 Hộp quà thiếu nhi (1608)', 'points' => '+2 điểm'],
                ['npc' => 'Mở túi (Hộp 1608)', 'inputs' => '1 Hộp quà thiếu nhi (1608)', 'outputs' => 'Ngẫu nhiên đồ 1807/1599–1602 (+20–25% HP/KI/SĐ, 50% VV)', 'points' => '+1 điểm'],
                ['npc' => 'Mở túi (Kem 1609)', 'inputs' => '1 Kem trái cây (1609 — mua tại SHOP_CHI_CHI)', 'outputs' => 'Vật phẩm 1804 (+20–28% SĐ, +20–30% HP/KI, 10% VV)', 'points' => '+2 điểm'],
            ],
            'point_rules' => [
                ['action' => 'Ép 1 Ly nước mía / Mở 1 Hộp quà thiếu nhi (1608)', 'points' => '+1 điểm'],
                ['action' => 'Đổi Hộp 1608 tại ChiChi / Mở 1 Kem trái cây (1609)', 'points' => '+2 điểm'],
                ['action' => 'Hạ 1 Boss Mặt Trời', 'points' => '+5 điểm'],
                ['action' => 'Ép 10 Ly nước mía (x10)', 'points' => '+10 điểm'],
            ],
            'notes' => [
                'Đã vá lỗi đầy túi mất Nước mía (x1 cần ≥ 1 ô trống, x10 cần ≥ 3 ô trống) và vá exploit spam tiến độ danh hiệu XSMAX.',
                'Kem trái cây (1609) nay chỉ cần ≥ 1 ô trống (thay vì 5 ô) và luôn thông báo tên món nhận được.',
                'Đồng thời ghi nhận cả 3 bảng xếp hạng Top Hè tại ChiChi (Hộp quà thiếu nhi / Nước mía / Kem trái cây).',
            ],
            'quests' => [
                ['code' => 'HE-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Thu Thập Khúc Mía (5%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Train quái gom Khúc mía (1612) ép Nước mía hoặc đổi Hộp quà thiếu nhi tại ChiChi.', 'reward' => 'Khúc mía (1612)', 'limit' => 'Không giới hạn'],
                ['code' => 'HE-02', 'cat' => 'boss', 'diff' => 'Khó', 'badge' => 'planet-saiyan', 'title' => 'Săn 20 Boss Mặt Trời', 'location' => 'Rải đều khu ở map 0, 5, 7, 14', 'detail' => 'Rơi 1–2 Khúc mía (1612) và Mặt trời tí hon (1562) kèm điểm Đua Top cao.', 'reward' => 'Mía +5 điểm/Boss', 'limit' => '20 Boss hồi sinh'],
                ['code' => 'HE-03', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Ép Nước Mía & Mở Quà Thiếu Nhi', 'location' => 'Xe Nước Mía (0, 7, 14) & ChiChi (5)', 'detail' => 'Ép x1/x10 Ly nước mía (1614–1616) và đổi/mở Hộp quà thiếu nhi (1608) & Kem trái cây (1609).', 'reward' => 'Đồ +20–30% +1~+10đ', 'limit' => 'Không giới hạn'],
            ],
        ],
        'VU_LAN_FOOD_EVENT' => [
            'key' => 'VU_LAN_FOOD_EVENT',
            'label' => 'Sự Kiện Vu Lan — Thức Ăn Thần Bill',
            'short_label' => 'Vu Lan',
            'subtitle' => 'Rơi 5 món thức ăn toàn map, đổi Phiếu ăn (1805) & Shop VIP tại Thần Bill',
            'badge' => 'Vu Lan',
            'parallel' => false,
            'forum_post_id' => 121,
            'boss_hint' => 'Không có Boss riêng — tập trung gom 5 món thức ăn đổi Phiếu ăn dâng Bill',
            'npc_hint' => 'NPC Thần Bill (Hành tinh Kaio — map 48)',
            'summary' => 'Đánh quái toàn bản đồ rơi 5 món thức ăn (Tayaki, Kẹo táo, Kem que đôi, Mochi, Ramen). Gom 99 món cùng loại đổi Phiếu thức ăn (1805, +2 điểm Đua Top) trực tiếp hoặc đổi nhanh tại Thần Bill để mua quà VIP.',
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
                ['step' => 'Bước 1', 'title' => 'Train Quái Gom 5 Món Thức Ăn', 'desc' => 'Toàn map rơi Tayaki (1798, 5%), Kẹo táo (1799, 5%), Kem que đôi (1800, 5%), Mochi (1801, 1%) và Ramen (1802, ~0.77%).'],
                ['step' => 'Bước 2', 'title' => 'Quy Đổi Phiếu Thức Ăn (1805)', 'desc' => 'Đủ 99 món cùng loại bấm dùng trực tiếp trong túi hoặc tới Thần Bill (map 48) chọn "Đổi thức ăn lấy phiếu ăn" để đổi gộp hàng loạt.'],
                ['step' => 'Bước 3', 'title' => 'Mua Quà Tại Shop Thần Bill', 'desc' => 'Dùng Phiếu thức ăn (1805) mua Kho báu hải tặc (1569), Rada ngọc rồng (1822), Kem que (1806), Pet Baby Shark (1620), Hộp thần linh (1775).'],
                ['step' => 'Bước 4', 'title' => 'Cày Điểm Đua Top Toàn Server', 'desc' => 'Mỗi 1 Phiếu thức ăn (1805) đổi được cộng ngay +2 điểm Đua Top trên BXH máy chủ.'],
            ],
            'recipes' => [
                ['npc' => 'Dùng túi / Thần Bill (Map 48)', 'inputs' => '99 Tayaki (1798) hoặc 99 Kẹo táo (1799) hoặc 99 Kem que đôi (1800) hoặc 99 Mochi (1801) hoặc 99 Ramen (1802)', 'outputs' => '1 Phiếu thức ăn (1805)', 'points' => '+2 điểm / Phiếu'],
                ['npc' => 'Shop Thần Bill (SHOP_SU_KIEN_VL)', 'inputs' => 'Phiếu thức ăn (1805)', 'outputs' => 'Kho báu hải tặc (1569), Rada NR (1822), Kem que đeo lưng (1806), Pet Baby Shark (1620), Hộp thần linh (1775)', 'points' => '—'],
            ],
            'point_rules' => [
                ['action' => 'Mỗi 1 Phiếu thức ăn (1805) quy đổi (dùng túi hoặc đổi nhanh tại Bill)', 'points' => '+2 điểm'],
            ],
            'notes' => [
                'Đã vá lỗi nghiêm trọng tại Thần Bill: kiểm tra đủ 1 ô trống (hoặc có sẵn chồng Phiếu 1805) TRƯỚC khi trừ thức ăn — không bao giờ bị mất đồ oan.',
                'Dùng trực tiếp thức ăn trong túi nay chỉ cần ≥ 1 ô trống (hoặc có sẵn Phiếu 1805) thay vì bắt 5 ô trống như trước.',
            ],
            'quests' => [
                ['code' => 'VL-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Sưu Tầm 5 Món Thức Ăn', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Tayaki (5%), Kẹo táo (5%), Kem que đôi (5%), Mochi (1%), Ramen (~0.77%).', 'reward' => 'Nguyên liệu đổi Phiếu 1805', 'limit' => 'Không giới hạn'],
                ['code' => 'VL-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Đổi Nhanh Phiếu Ăn & Shop Thần Bill', 'location' => 'Hành tinh Kaio (map 48 — Thần Bill)', 'detail' => 'Đổi nhanh hàng loạt 99 món → Phiếu ăn (+2đ/phiếu) và mua vật phẩm quý trong Shop Sự Kiện.', 'reward' => 'Đồ VIP +2đ / Phiếu', 'limit' => 'Không giới hạn'],
            ],
        ],
        'VALENTINE_EVENT' => [
            'key' => 'VALENTINE_EVENT',
            'label' => 'Sự Kiện Valentine — Gói Quà Socola & Hoa Hồng',
            'short_label' => 'Valentine',
            'subtitle' => 'Săn Giấy màu, Socola, Hoa hồng giấy & gói Hộp quà nhẹ nhàng / chỉn chu',
            'badge' => '14/02',
            'parallel' => false,
            'forum_post_id' => 122,
            'boss_hint' => 'Không có Boss riêng — tập trung gói & mở Hộp quà Valentine',
            'npc_hint' => 'NPC Sứ Giả Sự Kiện — Thỏ Đỏ (Đảo Kamê map 5 & 3 Làng 0, 7, 14)',
            'summary' => 'Đánh quái toàn bản đồ (5%) rơi Giấy màu (1505), Socola trái tim (1507), Hoa hồng giấy (1508). Mua Nơ trang trí (1509, 5M vàng) tại Thỏ Đỏ, gói Hộp đựng quà (1506), Hộp nhẹ nhàng (1510) & Hộp chỉn chu (1511) đua Top.',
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
                ['step' => 'Bước 1', 'title' => 'Săn 3 Nguyên Liệu Valentine (5%)', 'desc' => 'Đánh quái toàn server (5%) rơi Giấy màu (1505), Sôcôla trái tim (1507) và Hoa hồng giấy (1508).'],
                ['step' => 'Bước 2', 'title' => 'Gói Hộp Đựng Quà & Mua Nơ', 'desc' => 'Gặp Thỏ Đỏ (Map 0, 5, 7, 14) hoặc bấm dùng Giấy màu: 99 Giấy màu + 2M vàng → 1 Hộp đựng quà (1506). Mua Nơ trang trí (1509) giá 5M vàng nếu muốn gói Hộp chỉn chu.'],
                ['step' => 'Bước 3', 'title' => 'Gói Hộp Nhẹ Nhàng (1510) / Chỉn Chu (1511)', 'desc' => 'Kết hợp Hộp đựng quà + 5 Socola + 30 Hoa hồng giấy (+1 Nơ nếu gói Chỉn chu) để nhận Hộp quà giá trị cao.'],
                ['step' => 'Bước 4', 'title' => 'Mở Hộp Quà Đua Top', 'desc' => 'Mở Hộp nhẹ nhàng (+3đ) hoặc Hộp chỉn chu (+6đ) săn Thỏi vàng, Buff cấp 2, Kiếm Kitetsu & Cửu Xỉ Đinh Ba (10% VV).'],
            ],
            'recipes' => [
                ['npc' => 'Thỏ Đỏ (Map 0, 5, 7, 14)', 'inputs' => '5.000.000 vàng', 'outputs' => '1 Nơ trang trí (1509)', 'points' => '—'],
                ['npc' => 'Thỏ Đỏ / Dùng Giấy màu (1505)', 'inputs' => '99 Giấy màu (1505) + 2.000.000 vàng', 'outputs' => '1 Hộp đựng quà (1506)', 'points' => '+1 điểm'],
                ['npc' => 'Thỏ Đỏ / Dùng 1506–1509', 'inputs' => '1 Hộp (1506) + 5 Socola (1507) + 30 Hoa hồng (1508)', 'outputs' => '1 Hộp quà nhẹ nhàng (1510 — không cần Nơ)', 'points' => '+2 điểm'],
                ['npc' => 'Thỏ Đỏ / Dùng 1506–1509', 'inputs' => '1 Hộp (1506) + 5 Socola (1507) + 30 Hoa hồng (1508) + 1 Nơ (1509)', 'outputs' => '1 Hộp quà chỉn chu (1511)', 'points' => '+4 điểm'],
                ['npc' => 'Mở túi (Hộp 1510 / VIP 1511)', 'inputs' => '1 Hộp 1510 / 1 Hộp 1511', 'outputs' => '1510: Thỏi vàng (1–2), ĐNC, SPL · 1511: Thỏi vàng (2–5), Đá ngũ sắc (3), Buff C2, 1456 / Cửu Xỉ Đinh Ba (1025 — 10% VV)', 'points' => '+3đ / +6đ'],
            ],
            'point_rules' => [
                ['action' => 'Gói 1 Hộp đựng quà (1506)', 'points' => '+1 điểm'],
                ['action' => 'Gói 1 Hộp quà nhẹ nhàng (1510)', 'points' => '+2 điểm'],
                ['action' => 'Mở 1 Hộp quà nhẹ nhàng (1510)', 'points' => '+3 điểm'],
                ['action' => 'Gói 1 Hộp quà chỉn chu (1511)', 'points' => '+4 điểm'],
                ['action' => 'Mở 1 Hộp quà chỉn chu (1511)', 'points' => '+6 điểm'],
            ],
            'notes' => [
                'Gói Hộp quà nhẹ nhàng (1510) KHÔNG cần Nơ trang trí — chỉ Hộp quà chỉn chu (1511) mới yêu cầu 1 Nơ (1509).',
                'Đã thay vật phẩm rơi nhầm Danh hiệu X-mas trong Hộp chỉn chu (1511) thành Cửu Xỉ Đinh Ba (1025).',
                'Luôn giữ ít nhất 1 ô trống hành trang trước khi gói hoặc mở hộp.',
            ],
            'quests' => [
                ['code' => 'VAL-01', 'cat' => 'monster', 'diff' => 'Dễ', 'badge' => 'planet-namek', 'title' => 'Săn Giấy Màu, Socola & Hoa Hồng (5%)', 'location' => 'Toàn bộ bản đồ quái 3 hành tinh', 'detail' => 'Rơi Giấy màu (1505), Sôcôla trái tim (1507), Hoa hồng giấy (1508).', 'reward' => '3 loại nguyên liệu Valentine', 'limit' => 'Không giới hạn'],
                ['code' => 'VAL-02', 'cat' => 'dungeon', 'diff' => 'Trung bình', 'badge' => 'planet-earth', 'title' => 'Gói & Mở Hộp Quà Valentine', 'location' => 'NPC Thỏ Đỏ (Map 0, 5, 7, 14) hoặc trực tiếp từ túi', 'detail' => 'Gói Hộp 1506 → 1510/1511 rồi mở nhận quà & leo Đua Top (tối đa +10đ mỗi hộp Chỉn chu gói + mở).', 'reward' => 'Thỏi vàng +1~+6đ', 'limit' => 'Không giới hạn'],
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
        'FEATURE_NEW_FEATURES_ADMIN_ONLY',
        'FEATURE_NEW_MAPS_ADMIN_ONLY',
        'FEATURE_UPGRADE_PLUS_10',
        'FEATURE_NEW_MAPS_193_200',
        'FEATURE_MAP_197_OXY',
        'FEATURE_MAPS_195_196',
        'FEATURE_BT4',
        'FEATURE_BT5',
        'FEATURE_DAI_THIEN_SU',
        // Sprint 6–9 Feature Rollout Flags
        'FEATURE_BATTLE_PASS',
        'FEATURE_RETENTION_HUB',
        'FEATURE_DAILY_CHECKIN',
        'FEATURE_LUCKY_WHEEL',
        'FEATURE_CLAN_WAR',
        'FEATURE_GUILD_BOSS',
        'FEATURE_BOSS_RADAR',
        'FEATURE_TELEMETRY_BI',
        'FEATURE_CMD120_EXT',
        'FEATURE_ENDLESS_TOWER',
        'FEATURE_FLAG_SCHEDULER',
        'FEATURE_OPS_WEBHOOK',
        'FEATURE_CODEX',
        'FEATURE_SEASONAL_PVP',
        'FEATURE_WORLD_BOSS_COOP',
        'FEATURE_COMEBACK_BOOST',
        'FEATURE_TRIVIA_EVENT',
        'FEATURE_EVENT_ENGINE_V2',
        'FEATURE_WEEKLY_MINI_EVENTS',
        'FEATURE_EVENT_AUTO_POSTS',
        'FEATURE_BLACK_MARKET',
        'FEATURE_ASCENSION',
        'FEATURE_PET_2_0',
        'FEATURE_NEWBIE_7DAY',
        'FEATURE_MENTOR_SYSTEM',
        'FEATURE_VIP_MILESTONES',
        'FEATURE_GIFTCODE_CAMPAIGN',
        'FEATURE_CRAFTING_2_0',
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

function web_current_user_is_admin(): bool
{
    $u = $GLOBALS['currentUser'] ?? null;
    return is_array($u) && ((int)($u['is_admin'] ?? 0) === 1);
}

function web_events_admin_only_active(?PDO $pdo): bool
{
    if (!$pdo instanceof PDO) {
        return true;
    }
    $dbState = web_events_load_db_state($pdo);
    if (is_array($dbState['events'] ?? null) && array_key_exists('FEATURE_NEW_FEATURES_ADMIN_ONLY', $dbState['events'])) {
        return web_events_parse_bool($dbState['events']['FEATURE_NEW_FEATURES_ADMIN_ONLY'], true);
    }
    $live = web_events_fetch_live($pdo);
    $liveEvents = $live['events'] ?? [];
    if (is_array($liveEvents) && array_key_exists('FEATURE_NEW_FEATURES_ADMIN_ONLY', $liveEvents)) {
        return web_events_parse_bool($liveEvents['FEATURE_NEW_FEATURES_ADMIN_ONLY'], true);
    }
    return true;
}

function web_events_hidden_forum_post_ids(?PDO $pdo): array
{
    static $cache = [];
    $isAdmin = web_current_user_is_admin();
    $cacheKey = $isAdmin ? 'admin' : 'guest';
    if (array_key_exists($cacheKey, $cache)) {
        return $cache[$cacheKey];
    }
    $hidden = [112]; // Bài gộp sự kiện cũ luôn ẩn
    if (!$pdo) {
        if (!$isAdmin) {
            foreach ([123, 131, 133, 134, 135] as $newPid) {
                $hidden[] = $newPid;
            }
        }
        $cache[$cacheKey] = array_values(array_unique($hidden));
        return $cache[$cacheKey];
    }
    $live = web_events_fetch_live($pdo);
    $activeKey = $live['active_main_key'] ?? null;
    foreach (web_events_forum_post_map() as $evKey => $postId) {
        if ($evKey !== $activeKey) {
            $hidden[] = (int)$postId;
        }
    }
    $liveEvents = $live['events'] ?? [];
    if (is_array($liveEvents) && array_key_exists('FEATURE_NEW_MAPS_193_200', $liveEvents) && $liveEvents['FEATURE_NEW_MAPS_193_200'] === false) {
        $hidden[] = 123;
    }
    // Khóa bài viết giới thiệu tính năng mới (#123, #131, #133, #134, #135) cho đến khi mở toàn server
    if (!$isAdmin && web_events_admin_only_active($pdo)) {
        foreach ([123, 131, 133, 134, 135] as $newPid) {
            $hidden[] = $newPid;
        }
    }
    $cache[$cacheKey] = array_values(array_unique($hidden));
    return $cache[$cacheKey];
}

function web_events_cache_file(): ?string
{
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    $tag = substr(hash('sha256', dirname(__DIR__) . '|' . $secret), 0, 12);
    $dir = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_cache_' . $tag;
    if (is_link($dir)) {
        return null;
    }
    if (!is_dir($dir)) {
        @mkdir($dir, 0700, true);
    }
    if (is_link($dir) || !is_dir($dir)) {
        return null;
    }
    $file = $dir . DIRECTORY_SEPARATOR . 'events_live_state.json';
    if (is_link($file)) {
        return null;
    }
    return $file;
}

function web_events_cache_invalidate(): void
{
    $file = web_events_cache_file();
    if ($file !== null && !is_link($file) && is_file($file)) {
        @unlink($file);
    }
}

function web_events_http_status_ok(array $headers): bool
{
    for ($i = count($headers) - 1; $i >= 0; $i--) {
        if (preg_match('#^HTTP/\S+\s+(\d{3})#i', (string)$headers[$i], $m) === 1) {
            $code = (int)$m[1];
            return $code >= 200 && $code < 300;
        }
    }
    return false;
}

function web_events_normalize_flags(array $events): array
{
    $clean = [];
    foreach (web_events_all_flag_keys() as $k) {
        $def = ($k === 'FEATURE_NEW_FEATURES_ADMIN_ONLY' || $k === 'FEATURE_NEW_MAPS_ADMIN_ONLY');
        $clean[$k] = array_key_exists($k, $events)
            ? web_events_parse_bool($events[$k], $def)
            : $def;
    }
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
    return $clean;
}

function web_events_save_db_state(PDO $pdo, array $events, string $source = 'admin_panel', ?string $updatedAt = null): bool
{
    try {
        web_events_ensure_table($pdo);
        $clean = web_events_normalize_flags($events);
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
            web_events_cache_invalidate();
        }
        return $ok;
    } catch (Throwable $e) {
        return false;
    }
}

function web_events_load_db_state(PDO $pdo, bool $allowDdl = false): ?array
{
    try {
        if ($allowDdl) {
            web_events_ensure_table($pdo);
        }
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

function web_events_build_result(array $catalog, array $events, array $giftcodes, string $source, bool $bridgeOnline, ?string $updatedAt): array
{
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

function web_events_fetch_live(PDO $pdo): array
{
    $catalog = web_events_catalog();
    $allKeys = web_events_all_flag_keys();
    $cacheTtl = 20;

    $cacheFile = web_events_cache_file();
    if ($cacheFile !== null && !is_link($cacheFile) && is_file($cacheFile) && (time() - (int)@filemtime($cacheFile)) < $cacheTtl) {
        $cachedRaw = @file_get_contents($cacheFile);
        $cached = is_string($cachedRaw) && $cachedRaw !== '' ? json_decode($cachedRaw, true) : null;
        if (is_array($cached) && is_array($cached['events'] ?? null) && is_array($cached['giftcodes'] ?? null)) {
            $cachedEvents = [];
            foreach ($allKeys as $k) {
                $cachedEvents[$k] = web_events_parse_bool($cached['events'][$k] ?? false, false);
            }
            return web_events_build_result(
                $catalog,
                $cachedEvents,
                $cached['giftcodes'],
                (string)($cached['source'] ?? 'cache'),
                !empty($cached['bridge_online']),
                isset($cached['updated_at']) && $cached['updated_at'] !== '' ? (string)$cached['updated_at'] : null
            );
        }
    }

    $events = [];
    foreach ($allKeys as $k) {
        $events[$k] = false;
    }

    $source = 'default';
    $updatedAt = null;
    $bridgeOnline = false;

    // 1. Gọi trực tiếp Java Live Bridge (đúng chuẩn POST /api + X-Bridge-Secret của WebAdminServer.java)
    if (defined('JAVA_BRIDGE_URL') && defined('JAVA_BRIDGE_SECRET') && trim((string)JAVA_BRIDGE_SECRET) !== '') {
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
            $hdrs = isset($http_response_header) && is_array($http_response_header) ? $http_response_header : [];
            if (web_events_http_status_ok($hdrs) && is_string($body) && $body !== '') {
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
                // Chỉ ghi DB khi trạng thái thực sự khác snapshot hiện có trong DB
                $existingDb = web_events_load_db_state($pdo, false);
                $normalizedLive = web_events_normalize_flags($events);
                $normalizedDb = (is_array($existingDb) && is_array($existingDb['events'] ?? null))
                    ? web_events_normalize_flags($existingDb['events'])
                    : null;
                if ($normalizedDb === null || $normalizedLive !== $normalizedDb) {
                    web_events_save_db_state($pdo, $normalizedLive, 'live_bridge', $updatedAt);
                }
            }
        }
    }

    // 2. Nếu Bridge offline -> đọc từ DB chính (web_event_state trong nro)
    $dbLoaded = false;
    if (!$bridgeOnline) {
        $dbState = web_events_load_db_state($pdo, false);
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

    // 4. Lấy danh sách Giftcode thật còn lượt từ Database (thay cho 'xxxxxx' cũ)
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

    if ($cacheFile !== null && !is_link($cacheFile)) {
        $cachePayload = json_encode([
            'source' => $source,
            'bridge_online' => $bridgeOnline,
            'updated_at' => $updatedAt,
            'events' => $events,
            'giftcodes' => $giftcodes,
        ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
        if (is_string($cachePayload) && $cachePayload !== '') {
            $cacheDir = dirname($cacheFile);
            $tmp = @tempnam($cacheDir, 'evc_');
            if ($tmp !== false) {
                $wrote = (@file_put_contents($tmp, $cachePayload, LOCK_EX) !== false) && @rename($tmp, $cacheFile);
                if (!$wrote) {
                    @unlink($tmp);
                    @file_put_contents($cacheFile, $cachePayload, LOCK_EX);
                }
            } else {
                @file_put_contents($cacheFile, $cachePayload, LOCK_EX);
            }
        }
    }

    return web_events_build_result($catalog, $events, $giftcodes, $source, $bridgeOnline, $updatedAt);
}
