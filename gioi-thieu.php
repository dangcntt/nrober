<?php
require_once __DIR__ . '/includes/bootstrap.php';
require_once __DIR__ . '/includes/events_live.php';

$showNewMapsGuide = false;
$isAdminViewer = is_array($currentUser ?? null) && ((int)($currentUser['is_admin'] ?? 0) === 1);
if ($pdo) {
    $liveMapsState = web_events_fetch_live($pdo);
    $evMap = is_array($liveMapsState['events'] ?? null) ? $liveMapsState['events'] : [];
    $flagOn = static function (string $key, bool $default = false) use ($evMap): bool {
        if (!array_key_exists($key, $evMap)) {
            return $default;
        }
        $v = $evMap[$key];
        if (is_bool($v)) {
            return $v;
        }
        return in_array(strtolower(trim((string)$v)), ['1', 'true', 'yes', 'on'], true);
    };
    $mapsEnabled = $flagOn('FEATURE_NEW_MAPS_193_200', false);
    $adminLocked = $flagOn('FEATURE_NEW_FEATURES_ADMIN_ONLY', true) || $flagOn('FEATURE_NEW_MAPS_ADMIN_ONLY', true);
    $showNewMapsGuide = $mapsEnabled && (!$adminLocked || $isAdminViewer);
}

$pageTitle = 'Giới Thiệu - ' . SITE_TITLE;
$activeNav = 'intro';
$showHomeBanner = false;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Cẩm Nang Chú Bé Rồng Online</h1>
          <a class="nro-panel-link" href="trang-chu.php">Về Trang Chủ</a>
        </div>
        <div class="nro-panel-body">
          <div class="docs-layout">
            <aside class="docs-toc" aria-label="Mục lục cẩm nang">
              <div class="docs-toc-title">Mục lục</div>
              <ul class="docs-toc-list">
                <li><a href="#so-luoc">Sơ lược game</a></li>
                <li><a href="#cam-nang-tan-thu">Lộ trình Tân Thủ (NV 0–35)</a></li>
                <li><a href="#hanh-tinh">3 hành tinh</a></li>
                <li><a href="#he-thong-nha">Hệ thống nhà</a></li>
                <li><a href="#map-npc">Map và NPC</a></li>
                <li><a href="#chieu-thuc">Chiêu thức &amp; chiến đấu</a></li>
                <li><a href="#nhiem-vu">Nhiệm vụ &amp; thành tích</a></li>
                <li><a href="#vat-pham">Vật phẩm &amp; thú bay</a></li>
                <li><a href="#de-tu">Đệ tử Broly &amp; Mabư</a></li>
                <li><a href="#vo-dai">Các võ đài</a></li>
                <li><a href="#hop-the">Lưỡng Long Nhất Thể</a></li>
                <li><a href="#bong-tai-porata">Bông Tai Porata (BT1 → BT4)</a></li>
                <li><a href="#pha-le">Trang bị Pha Lê</a></li>
                <li><a href="#dap-do-nang-cap">Đập Đồ, SKH &amp; Giáp Cấp 6</a></li>
                <li><a href="#pho-ban">Phó bản hàng ngày</a></li>
                <li><a href="#de-tu-pho-ban-pvp">Đệ Tử 2.0, Phó Bản &amp; PvP</a></li>
                <li><a href="#he-thong-boss">Hệ thống Boss</a></li>
                <li><a href="#can-bang-roi-do-ghsm">Cân bằng Rơi Đồ, GHSM &amp; Boss HP</a></li>
                <li><a href="#hao-quang-3-lop">Hào Quang 3 Lớp (#285–#314)</a></li>
                <?php if ($showNewMapsGuide): ?>
                  <li><a href="#map-boss-moi">3 Map Mới &amp; 4 Siêu Boss</a></li>
                <?php endif; ?>
              </ul>
            </aside>

            <article class="docs-article">
              <section id="so-luoc" class="doc-section">
                <h2>Sơ lược về Chú Bé Rồng Online</h2>
                <p>Chú Bé Rồng Online – game nhập vai trực tuyến với cốt truyện và nhân vật dựa trên bộ truyện tranh nổi tiếng Nhật Bản Dragon Ball. Bạn sẽ chọn theo hành tinh Trái Đất, Namếc hay Xayda để bắt đầu hành trình tìm kiếm Ngọc Rồng và chống lại kẻ hung ác.</p>
                <p>Cùng sự hướng dẫn của các bậc tiền bối và đồng đội bang hội, bạn có thể đạt đến sức mạnh vượt trội, trở thành chiến binh siêu hạng.</p>
                <p>Game hỗ trợ đa nền tảng: PC Windows, iPhone/iPad, Android, Windows Phone và Nokia Java (S40, S60 cũ) với tốc độ mượt mà trên mọi đường truyền mạng.</p>
              </section>

              <section id="cam-nang-tan-thu" class="doc-section">
                <h2>Lộ trình Tân Thủ Toàn Tập (0 Sức Mạnh → NV 35)</h2>
                <p>Mỗi tài khoản mới khởi đầu với <strong>2.000 Vàng</strong>, <strong>10.000 Ngọc Xanh</strong> và <strong>10 Đậu Thần cấp 5</strong> để bứt tốc ngay từ phút đầu. Nắm vững 5 chặng dưới đây để hoàn thành chuỗi <strong>35 nhiệm vụ chính tuyến</strong> nhanh nhất:</p>
                <div class="doc-img"><img src="images/guides/guide_newbie_roadmap.png" alt="Lộ trình Tân Thủ toàn tập từ 0 Sức Mạnh đến chuỗi 35 nhiệm vụ chính tuyến" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li><strong>NV 0–12 (Giai đoạn khởi động):</strong> Chọn Trái Đất, Namếc hoặc Xayda; làm quen rương đồ, cây đậu thần, bay nhặt Capsule tại cửa hàng làng và bái sư Quy Lão / Trưởng lão Guru / Vua Vegeta.</li>
                  <li><strong>NV 13–20 (Bang hội &amp; Tiểu Đội Sát Thủ):</strong> Gia nhập bang hội để nhân đôi tiến độ quái bang, săn Tambourine, Drum, Akkuman, đội Kuku – Mập Đầu Đinh – Rambo và Tiểu Đội Sát Thủ (yêu cầu <strong>600 triệu</strong> sức mạnh).</li>
                  <li><strong>NV 21–35 (Fide → Xên → Endgame):</strong> Chinh phục Fide Đại Ca (<strong>2 tỷ</strong> SM), Robot Sát Thủ, Xên Bọ Hung, Siêu Bọ Hung (cần sức đánh gốc từ <strong>10.000</strong>) và tiếp nối chuỗi nhiệm vụ cao cấp.</li>
                  <li><strong>Động lực mỗi ngày:</strong> Kết hợp nhiệm vụ hàng ngày <strong>Bò Mộng</strong> (tối đa <strong>10 lượt/ngày</strong>, độ khó Địa Ngục thưởng <strong>500.000 vàng</strong>), Thành Tựu, quà Tân Thủ 7 Ngày và hệ thống Mentor để tích lũy Hồng Ngọc, vật phẩm quý.</li>
                </ul>
                <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-primary" href="bai-viet.php?id=136">Đọc Cẩm Nang Tân Thủ Toàn Tập (Bài #136) →</a>
                  <a class="btn btn-outline" href="cong-cu.php#tra-cuu">Tra Cứu Item &amp; Chỉ Số →</a>
                </div>
              </section>

              <section id="hanh-tinh" class="doc-section" data-planet-group>
                <h2>Class nhân vật &amp; 3 hành tinh</h2>
                <p>Khi bước vào thế giới Chú Bé Rồng Online, bạn chọn 1 trong 3 hành tinh với hình dạng và bộ chiêu thức riêng biệt:</p>

                <div class="planet-tabs" role="tablist" aria-label="Chọn hành tinh">
                  <button type="button" class="planet-tab is-active" data-planet="earth" role="tab" aria-selected="true">Trái Đất</button>
                  <button type="button" class="planet-tab" data-planet="namek" role="tab" aria-selected="false">Namếc</button>
                  <button type="button" class="planet-tab" data-planet="saiyan" role="tab" aria-selected="false">Xayda</button>
                </div>

                <div class="planet-panel is-active" data-planet-panel="earth">
                  <div>
                    <h3 style="margin-top:0;color:var(--earth);">Chiến binh Trái Đất</h3>
                    <p>Sở hữu những kỹ năng đặc biệt khó chịu và rất mạnh khi chiến đấu theo nhóm. Đại diện: Gohan, Krillin, Yamcha.</p>
                    <p><strong>Chiêu thức điển hình:</strong> Quả cầu kênh khi, Kaioken, Trái dương hạ san, Kamejoko.</p>
                  </div>
                  <div class="planet-panel-img">
                    <img src="images/screen/4-2.png" alt="Chiêu thức Trái Đất" loading="lazy" decoding="async">
                  </div>
                </div>

                <div class="planet-panel" data-planet-panel="namek">
                  <div>
                    <h3 style="margin-top:0;color:var(--namek);">Chiến binh Namếc</h3>
                    <p>Khả năng tái tạo và hỗ trợ đồng đội đáng kinh ngạc. Đại diện: Ốc tiêu, Pocollo và Kami.</p>
                    <p><strong>Chiêu thức điển hình:</strong> Makankosappo, Đẻ trứng, Trị thương.</p>
                  </div>
                  <div class="planet-panel-img">
                    <img src="images/screen/4-3.png" alt="Chiêu thức Namếc" loading="lazy" decoding="async">
                  </div>
                </div>

                <div class="planet-panel" data-planet-panel="saiyan">
                  <div>
                    <h3 style="margin-top:0;color:var(--saiyan);">Chiến binh Xayda</h3>
                    <p>Trải nghiệm sức mạnh kinh hoàng khi chiến đấu đơn độc. Đại diện: Cađic, Rađic và Kakalot.</p>
                    <p><strong>Chiêu thức điển hình:</strong> Biến hình, Tự phát nổ.</p>
                  </div>
                  <div class="planet-panel-img">
                    <img src="images/screen/4-1.png" alt="Chiêu thức Xayda" loading="lazy" decoding="async">
                  </div>
                </div>
              </section>

              <section id="he-thong-nha" class="doc-section">
                <h2>Hệ thống nhà</h2>
                <div class="doc-img"><img src="images/screen/2-10.png" alt="Hệ thống nhà" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li>Nguồn hồi phục KI và HP chính đến từ cây đậu thần. Nâng cấp đậu thần bằng vàng để tăng lượng hồi phục.</li>
                  <li>Rương đồ dùng để cất giữ tài sản quý giá không tiện mang theo người.</li>
                </ul>
              </section>

              <section id="map-npc" class="doc-section">
                <h2>Hệ thống map và NPC đa dạng</h2>
                <p>Những NPC gắn liền với cốt truyện Dragon Ball như Thượng Đế, Thần Mèo, Thần Vũ Trụ sẽ giúp bạn rèn luyện và tăng sức mạnh, tiềm năng.</p>
                <div class="gallery" data-gallery>
                  <div class="gallery-stage">
                    <?php for ($i = 1; $i <= 8; $i++): ?>
                      <img class="gallery-slide<?= $i === 1 ? ' is-active' : '' ?>" src="images/screen/2-<?= $i ?>.png" alt="Bản đồ và NPC <?= $i ?>" loading="lazy" decoding="async">
                    <?php endfor; ?>
                  </div>
                  <div class="gallery-controls">
                    <div class="gallery-dots">
                      <?php for ($i = 1; $i <= 8; $i++): ?>
                        <button type="button" class="gallery-dot<?= $i === 1 ? ' is-active' : '' ?>" aria-label="Xem ảnh <?= $i ?>" aria-pressed="<?= $i === 1 ? 'true' : 'false' ?>"><?= $i ?></button>
                      <?php endfor; ?>
                    </div>
                    <div class="gallery-nav">
                      <button type="button" class="btn btn-sm btn-outline" data-gallery-prev>Trước</button>
                      <button type="button" class="btn btn-sm btn-outline" data-gallery-next>Tiếp</button>
                    </div>
                  </div>
                </div>
              </section>

              <section id="chieu-thuc" class="doc-section">
                <h2>Hệ thống chiêu thức &amp; chiến đấu</h2>
                <p>Mỗi hành tinh sở hữu bộ chiêu thức riêng. Cân bằng hài hòa giữa chỉ số bản thân và nâng cấp chiêu thức là chìa khóa để trở thành chiến binh huyền thoại.</p>
                <h3>Xayda — Biến hình, Tự phát nổ</h3>
                <div class="doc-img"><img src="images/screen/4-1.png" alt="Chiêu thức Xayda" loading="lazy" decoding="async"></div>
                <h3>Trái Đất — Quả cầu kênh khi, Kaioken, Trái dương hạ san, Kamejoko</h3>
                <div class="doc-img"><img src="images/screen/4-2.png" alt="Chiêu thức Trái Đất" loading="lazy" decoding="async"></div>
                <h3>Namếc — Makankosappo, Đẻ trứng, Trị thương</h3>
                <div class="doc-img"><img src="images/screen/4-3.png" alt="Chiêu thức Namếc" loading="lazy" decoding="async"></div>
              </section>

              <section id="nhiem-vu" class="doc-section">
                <h2>Nhiệm vụ chính tuyến &amp; thành tích</h2>
                <p>Nhiệm vụ chính tuyến tiêu diệt quái, đạt sức mạnh, hạ boss bám sát cốt truyện giúp rèn luyện nhân vật.</p>
                <div class="doc-img"><img src="images/screen/5-1.png" alt="Nhiệm vụ chính tuyến" loading="lazy" decoding="async"></div>
                <p>Nhiệm vụ hàng ngày từ dễ đến khó giúp tích lũy thêm sức mạnh và tiềm năng.</p>
                <div class="doc-img"><img src="images/screen/5-2.png" alt="Nhiệm vụ hàng ngày" loading="lazy" decoding="async"></div>
                <p>Hoạt động thành tựu thưởng hồng ngọc thông qua các mốc đạt sức mạnh, đánh quái, online chăm chỉ.</p>
                <div class="doc-img"><img src="images/screen/5-3.png" alt="Hoạt động thành tựu" loading="lazy" decoding="async"></div>
              </section>

              <section id="vat-pham" class="doc-section">
                <h2>Vật phẩm &amp; thú bay</h2>
                <p>Trang bị kiếm từ vàng, đánh quái hoặc hạ Boss. Có thể mua sách kỹ năng nâng cấp chiêu thức và cải trang để tạo phong cách riêng.</p>
                <div class="doc-img"><img src="images/screen/6-1.png" alt="Trang bị" loading="lazy" decoding="async"></div>
                <div class="doc-img"><img src="images/screen/6-2.png" alt="Sách kỹ năng và cải trang" loading="lazy" decoding="async"></div>
                <div class="doc-img"><img src="images/screen/6-3.png" alt="Vật phẩm đặc biệt" loading="lazy" decoding="async"></div>
                <h3>Vật phẩm bay</h3>
                <p>Thú cưỡi giúp phục hồi KI khi bay; các vật phẩm bay đặc biệt cộng thêm chỉ số HP/KI từ cửa hàng hoặc vòng quay Thượng Đế.</p>
                <div class="doc-img"><img src="images/screen/7-1.png" alt="Vật phẩm bay" loading="lazy" decoding="async"></div>
              </section>

              <section id="de-tu" class="doc-section">
                <h2>Hệ thống Đệ tử</h2>
                <p><strong>Đệ tử Broly:</strong> Boss Broly ban đầu yếu, đánh càng lâu càng biến thành Super Broly và dắt theo đệ tử. Hạ Super Broly để nhận đệ tử.</p>
                <div class="doc-img"><img src="images/screen/8-2.png" alt="Super Broly" loading="lazy" decoding="async"></div>
                <p><strong>Đệ tử Mabư:</strong> 22h hàng ngày tại Thành phố Vegeta, đi theo Tapion hạ Boss Hirudegarn để có cơ hội nhận Quả trứng.</p>
                <div class="doc-img"><img src="images/screen/8-3.png" alt="Boss Hirudegarn" loading="lazy" decoding="async"></div>
                <p>Trứng xuất hiện trong nhà; làm nhiệm vụ khó/siêu khó tại Bò Mộng để rút ngắn thời gian nở. Mở trứng nhận đệ tử Mabư (sức mạnh sẵn 1tr5).</p>
                <div class="doc-img"><img src="images/screen/8-4.png" alt="Mở trứng Mabư" loading="lazy" decoding="async"></div>
              </section>

              <section id="vo-dai" class="doc-section">
                <h2>Hệ thống Võ Đài</h2>
                <h3>Đại Hội Võ Thuật (Vách núi Kakarot)</h3>
                <div class="doc-img"><img src="images/screen/9-1.png" alt="Đại Hội Võ Thuật" loading="lazy" decoding="async"></div>
                <p>Tổ chức mỗi giờ theo từng giải; nhà vô địch nhận đá nâng cấp:</p>
                <ul class="clean-list">
                  <li>Giải Nhi Đồng: 8h, 14h, 18h</li>
                  <li>Giải Siêu cấp 1: 9h, 13h, 19h</li>
                  <li>Giải Siêu cấp 2: 10h, 15h, 20h</li>
                  <li>Giải Siêu cấp 3: 11h, 16h, 21h</li>
                  <li>Giải Siêu cấp 4: 12h, 17h, 22h, 23h</li>
                </ul>
                <div class="doc-img"><img src="images/screen/9-2.png" alt="Vách núi Kakarot" loading="lazy" decoding="async"></div>

                <h3>Võ đài Bà Hạt Mít (Đảo Kame)</h3>
                <p>Dành cho nhân vật dưới 150 triệu sức mạnh (miễn phí lần đầu). Đối đầu Dracula, Người vô hình, Bông băng, Vua quỷ, Thỏ đầu bạc để nhận bùa 1h hoặc vệ tinh; khán giả có thể bình chọn.</p>
                <div class="doc-img"><img src="images/screen/9-3.png" alt="Võ đài Bà Hạt Mít" loading="lazy" decoding="async"></div>

                <h3>Võ đài lần thứ 23</h3>
                <p>Lần lượt đánh bại Sói héc quyn, Ở dơ, Xinbato, Tàu pảy pảy để nhận rương gỗ tương ứng cấp độ.</p>
                <div class="doc-img"><img src="images/screen/9-4.png" alt="Võ đài lần thứ 23" loading="lazy" decoding="async"></div>

                <h3>Giải Siêu Hạng &amp; Võ đài liên server</h3>
                <p>Giải Siêu Hạng (19h–23h) trao hồng ngọc cho Top 100. Võ đài liên server diễn ra 12h trưa và 20h tối hàng ngày (48 phút).</p>
                <div class="doc-img"><img src="images/screen/9-5.png" alt="Giải Siêu Hạng" loading="lazy" decoding="async"></div>
              </section>

              <section id="hop-the" class="doc-section">
                <h2>Chiêu thức Lưỡng Long Nhất Thể</h2>
                <div class="doc-img"><img src="images/screen/10-1.png" alt="Lưỡng Long Nhất Thể" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li><strong>Lưỡng long nhất thể:</strong> Giữ trạng thái biến hình 10 phút, hồi chiêu 10 phút (Trái Đất &amp; Xayda).</li>
                  <li><strong>Bông tai Porata:</strong> Bán tại NPC Urôn, dùng vĩnh viễn, bật/tắt hợp thể tùy ý (Trái Đất &amp; Xayda).</li>
                  <li><strong>Hợp thể Namếc:</strong> Dành riêng cho người Namếc.</li>
                  <li><strong>Hợp thể vĩnh viễn Namếc:</strong> Toàn bộ sức mạnh đệ tử chuyển thành tiềm năng của sư phụ.</li>
                </ul>
              </section>

              <section id="bong-tai-porata" class="doc-section">
                <h2>Toàn Tập Bông Tai Porata (BT1 → BT2 → BT3 → BT4)</h2>
                <p>Bông Tai Porata là chìa khóa tăng lực chiến mạnh nhất khi hợp thể cùng đệ tử. Toàn bộ công thức nâng cấp và mở chỉ số thực tế tại máy chủ đã được kiểm chứng trực tiếp:</p>
                <div class="doc-img"><img src="images/guides/guide_porata_bt1_bt4.png" alt="Sơ đồ nâng cấp và mở chỉ số Bông Tai Porata từ cấp 1 đến cấp 4" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li><strong>BT1 → BT2 (#454 → #921):</strong> Cần <strong>9.999</strong> Mảnh vỡ BT (#933), <strong>200M vàng</strong> và <strong>1.000 ngọc</strong> (tỉ lệ <strong>50%</strong>). Mở 1 dòng chỉ số BT2 (5%–15%) cần <strong>200</strong> Mảnh hồn (#934), <strong>1</strong> Đá xanh lam (#935) và <strong>1.000 ngọc</strong> (tỉ lệ <strong>45%</strong>).</li>
                  <li><strong>BT2 → BT3 (#921 → #1819):</strong> Cần <strong>20.000</strong> Mảnh vỡ BT3 (#1820), <strong>200M vàng</strong> và <strong>1.000 ngọc</strong> (tỉ lệ <strong>50%</strong>). Mở 2 dòng chỉ số BT3 (5%–15%) cần <strong>99</strong> Mảnh hồn (#934), <strong>1</strong> Đá xanh lam (#935) và <strong>1.000 ngọc</strong> (tỉ lệ <strong>30%</strong>).</li>
                  <li><strong>BT3 → BT4 (#1819 → #1930):</strong> Cần <strong>30.000</strong> Mảnh vỡ BT4 (#1931), <strong>500M vàng</strong> và <strong>2.000 ngọc</strong> (tỉ lệ <strong>40%</strong>, mở theo đợt sự kiện máy chủ). Mở 2–3 dòng chỉ số BT4 (<strong>8%–18%</strong>, bổ sung dòng <strong>Chí mạng %</strong>) với tỉ lệ <strong>35%</strong>; có thể kèm <strong>Khóa Chỉ Số BT4 (#1932)</strong> để giữ 1 dòng cao nhất và không bị mất khóa khi xịt.</li>
                  <li><strong>Hợp thể &amp; bảo toàn khóa giao dịch:</strong> Các cấp mở chỉ số BT2/BT3/BT4 đều <strong>giữ nguyên khóa giao dịch</strong>. Khi hợp thể với đệ Uub / Kid Beer / Kid Jiren được cộng thêm <strong>+35%</strong> (Đệ Black Goku <strong>+25%</strong>).</li>
                </ul>
                <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-primary" href="bai-viet.php?id=139">Xem Toàn Tập Bông Tai Porata BT1 → BT4 (Bài #139) →</a>
                  <a class="btn btn-gold" href="cong-cu.php#porata">Mô Phỏng Bông Tai Porata →</a>
                </div>
              </section>

              <section id="pha-le" class="doc-section">
                <h2>Trang bị Pha Lê</h2>
                <p><strong>Nâng cấp:</strong> 5 loại đá nâng cấp (Lục bảo – rada, Saphia – giày, Ruby – quần, Titan – áo, Thạch anh tím – găng tay) kèm Đá bảo vệ chống rớt cấp.</p>
                <div class="doc-img"><img src="images/screen/11-2.png" alt="Nâng cấp trang bị" loading="lazy" decoding="async"></div>
                <p><strong>Pha lê hóa:</strong> Gặp Bà Hạt Mít tại Đảo Kame để đục sao xám và ép 9 loại pha lê màu sắc, hiệu ứng khác nhau.</p>
                <div class="doc-img"><img src="images/screen/11-3.png" alt="Pha lê hóa" loading="lazy" decoding="async"></div>
                <p><strong>Chuyển hóa trang bị:</strong> Dùng vàng hoặc ngọc chuyển hóa trang bị cấp 12 (Lưỡng long, Zealot, Jean Calic +4) cùng trang bị thần linh.</p>
                <div class="doc-img"><img src="images/screen/11-4.png" alt="Chuyển hóa trang bị" loading="lazy" decoding="async"></div>
              </section>

              <section id="dap-do-nang-cap" class="doc-section">
                <h2>Bí Kíp Đập Đồ, Set Kích Hoạt, Thiên Sứ &amp; Giáp Tập Luyện Cấp 6</h2>
                <p>Từ đục lỗ sao pha lê, đập cấp bảo hiểm Pity cho đến chế tạo trang bị Thiên Sứ và nâng cấp <strong>Giáp Tập Luyện Cấp 6 (#1904)</strong> — mọi công thức chính xác tại Bà Hạt Mít, Whis và Bulma Tương Lai đều nằm gọn trong infographic sau:</p>
                <div class="doc-img"><img src="images/guides/guide_combine_equipment.png" alt="Sơ đồ đập đồ, pha lê hóa, cường hóa lỗ sao, set kích hoạt, Thiên Sứ và Giáp Tập Luyện Cấp 6" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li><strong>Pha Lê Hóa &amp; Cường Hóa Lỗ Sao:</strong> Tối đa <strong>9 sao</strong>; cường hóa lỗ 8 và lỗ 9 tại Bà Hạt Mít có tỉ lệ <strong>50%</strong> (cần Hematite, Dùi đục và <strong>500M vàng</strong>). Có thể nâng cấp SPL Cấp 2 (<strong>50%</strong>) và đánh bóng SPL Lấp Lánh (<strong>100%</strong>).</li>
                  <li><strong>Nâng Cấp +0 → +10 &amp; Mốc Bảo Hiểm (Pity):</strong> Áp dụng Hard Pity từ mốc +6 lên +7 (<strong>45 lượt</strong>), +7 lên +8 (<strong>65 lượt</strong>), +8 lên +9 (<strong>90 lượt</strong>, bắt buộc 1 Đá bảo vệ) và +9 lên +10 (<strong>120 lượt</strong>, bắt buộc 2 Đá bảo vệ &amp; 5 Đá +10 khi bật sự kiện).</li>
                  <li><strong>Set Kích Hoạt &amp; Chuyển Hóa:</strong> Phân rã đồ SKH lấy Khoáng tái chế (#1656) và tái tạo Capsule Kích Hoạt (#1655), hoặc đổi <strong>25 mảnh</strong> nhận Rương Chọn SKH Hủy Diệt (#1910). Chuyển hóa bằng vàng/ngọc <strong>bảo toàn đầy đủ dòng SKH và lỗ sao 8–9</strong>.</li>
                  <li><strong>Thiên Sứ, Đại Thiên Sứ &amp; Giáp Cấp 6:</strong> Chế tạo trang bị Thiên Sứ (<strong>0–15%</strong> thưởng thêm) và Đại Thiên Sứ (+<strong>15%</strong> chỉ số gốc) tại Whis. Riêng <strong>Giáp Tập Luyện Cấp 6 (#1904)</strong> tại Bulma Tương Lai ghép từ <strong>3 Giáp Cấp 5 + 10.000 Ngọc Xanh</strong> (tỉ lệ <strong>50%</strong>), cho hiệu ứng mặc giảm <strong>60%</strong> / tháo ra tăng <strong>60%</strong> Sức đánh (<a href="cong-cu.php#giap-tap-luyen"><strong>mô phỏng ngay →</strong></a>).</li>
                </ul>
                <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-primary" href="bai-viet.php?id=138">Đọc Bí Kíp Đập Đồ &amp; Chế Tạo (Bài #138) →</a>
                  <a class="btn btn-wood" href="cong-cu.php#dap-do">Máy Tính Đập Đồ &amp; Pity →</a>
                  <a class="btn btn-outline" href="cong-cu.php#giap-tap-luyen">Mô Phỏng Giáp Cấp 6 →</a>
                  <a class="btn btn-outline" href="cong-cu.php#skh-aura">Tra Cứu 14 SKH 5/5 &amp; Hào Quang →</a>
                  <a class="btn btn-gold" href="bai-viet.php?id=132">Hướng Dẫn Giáp Tập Luyện Cấp 6 (Bài #132) →</a>
                </div>
              </section>

              <section id="pho-ban" class="doc-section">
                <h2>Hoạt động phó bản hàng ngày</h2>
                <p>Gặp Lính canh rừng Bambo (Trái Đất) để tham gia 10 cửa ải: từ tường thành đến Trại độc nhãn và các Tầng 1–4.</p>
                <div class="gallery" data-gallery>
                  <div class="gallery-stage">
                    <?php for ($i = 1; $i <= 7; $i++): ?>
                      <img class="gallery-slide<?= $i === 1 ? ' is-active' : '' ?>" src="images/screen/12-<?= $i ?>.png" alt="Phó bản <?= $i ?>" loading="lazy" decoding="async">
                    <?php endfor; ?>
                  </div>
                  <div class="gallery-controls">
                    <div class="gallery-dots">
                      <?php for ($i = 1; $i <= 7; $i++): ?>
                        <button type="button" class="gallery-dot<?= $i === 1 ? ' is-active' : '' ?>" aria-label="Xem ảnh <?= $i ?>" aria-pressed="<?= $i === 1 ? 'true' : 'false' ?>"><?= $i ?></button>
                      <?php endfor; ?>
                    </div>
                    <div class="gallery-nav">
                      <button type="button" class="btn btn-sm btn-outline" data-gallery-prev>Trước</button>
                      <button type="button" class="btn btn-sm btn-outline" data-gallery-next>Tiếp</button>
                    </div>
                  </div>
                </div>
              </section>

              <section id="de-tu-pho-ban-pvp" class="doc-section">
                <h2>Cẩm Nang Đệ Tử 2.0, Ngọc Rồng, 5 Phó Bản Bang Hội &amp; PvP</h2>
                <p>Ngoài hoạt động cốt truyện, hệ thống endgame kết nối chặt chẽ giữa nuôi đệ tử tiến hóa, săn 4 bộ Ngọc Rồng, vượt 5 phó bản bang hội và tranh hạng liên server:</p>
                <div class="doc-img"><img src="images/guides/guide_dungeons_pvp_pet.png" alt="Tổng hợp 6 hệ đệ tử, Đệ Tử 2.0, 4 bộ Ngọc Rồng, 5 phó bản bang hội và PvP" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li><strong>6 Hệ Đệ Tử &amp; Tiến Hóa 2.0:</strong> Gồm Thường, Mabư, Uub, Kid Beer, Kid Jiren và Đệ Black Goku. Mở khóa Tiến Hóa 2.0 qua 3 bậc tại <strong>40 tỷ / 80 tỷ / 120 tỷ</strong> sức mạnh để nhận thêm đến <strong>+25% HP/KI/SĐ</strong>, giảm <strong>15%</strong> hao Stamina và nâng tối đa kỹ năng số 5.</li>
                  <li><strong>4 Bộ Ngọc Rồng:</strong> Ngọc Rồng Trái Đất (điều ước 1–3 sao tại Thần Rồng), Ngọc Rồng Namek (Porunga toàn bang), Ngọc Rồng Sao Đen và Túi Ngọc Rồng Băng (#1895).</li>
                  <li><strong>5 Phó Bản Bang Hội:</strong> Doanh Trại Độc Nhãn, Bản Đồ Kho Báu (tối đa <strong>3 lượt/ngày</strong>), Con Đường Rắn Độc, Khí Gas Hủy Diệt (bang tối thiểu <strong>5 thành viên</strong>) và Giải Cứu Mị Nương (cuối tuần).</li>
                  <li><strong>PvP &amp; Tiến Trình Dài Hạn:</strong> Chinh phục Tháp Vô Tận <strong>100 Tầng</strong>, Giải Siêu Hạng, Võ Đài Bà Hạt Mít, Bang Chiến tranh lãnh thổ và hệ thống <strong>Chuyển Sinh CS1–CS5</strong>.</li>
                </ul>
                <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-primary" href="bai-viet.php?id=140">Xem Cẩm Nang Đệ Tử, Phó Bản &amp; PvP (Bài #140) →</a>
                  <a class="btn btn-outline" href="cong-cu.php#chuyen-sinh">Mô Phỏng Chuyển Sinh &amp; Đệ Tử 2.0 →</a>
                </div>
              </section>

              <section id="he-thong-boss" class="doc-section">
                <h2>Hệ thống Boss đa dạng</h2>
                <p>Từ dàn Boss cốt truyện kinh điển (Fide, Tiểu Đội Sát Thủ, Android, Xên Bọ Hung, Black Goku, Cumber) cho đến BigBoss/Sự kiện, Tháp 100 Tầng, Boss Bang 7 Tầng, World Boss Co-Op và 4 Siêu Boss Thần Giới (Map 193/197/200). Đạt đủ <strong>Set Thần Hủy Diệt 5/5</strong> để gây thêm <strong>+35% sát thương</strong> lên Boss, xuyên <strong>50%</strong> phần khiên chặn và ghi tên vào <strong>Top 3 Sát Thương</strong>:</p>
                <div class="doc-img"><img src="images/guides/guide_boss_atlas.png" alt="Bản đồ tổng hợp các tầng Boss từ Boss Cốt Truyện đến 4 Siêu Boss Thần Giới và World Boss" loading="lazy" decoding="async"></div>
                <div style="margin:10px 0 8px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-primary" href="bai-viet.php?id=137">Mở Bách Khoa Săn Boss Toàn Tập (Bài #137) →</a>
                  <a class="btn btn-outline" href="cong-cu.php#tra-cuu">Tra Cứu Item &amp; Chỉ Số →</a>
                </div>
                <div class="gallery" data-gallery>
                  <div class="gallery-stage">
                    <?php for ($i = 1; $i <= 8; $i++): ?>
                      <img class="gallery-slide<?= $i === 1 ? ' is-active' : '' ?>" src="images/screen/14-<?= $i ?>.png" alt="Boss <?= $i ?>" loading="lazy" decoding="async">
                    <?php endfor; ?>
                  </div>
                  <div class="gallery-controls">
                    <div class="gallery-dots">
                      <?php for ($i = 1; $i <= 8; $i++): ?>
                        <button type="button" class="gallery-dot<?= $i === 1 ? ' is-active' : '' ?>" aria-label="Xem ảnh <?= $i ?>" aria-pressed="<?= $i === 1 ? 'true' : 'false' ?>"><?= $i ?></button>
                      <?php endfor; ?>
                    </div>
                    <div class="gallery-nav">
                      <button type="button" class="btn btn-sm btn-outline" data-gallery-prev>Trước</button>
                      <button type="button" class="btn btn-sm btn-outline" data-gallery-next>Tiếp</button>
                    </div>
                  </div>
                </div>
              </section>

              <section id="can-bang-roi-do-ghsm" class="doc-section">
                <h2>Cân Bằng Rơi Đồ 1/15 Ngày, Cổng GHSM &amp; Boss HP</h2>
                <p>Hệ thống cân bằng mới chuẩn hóa nhịp cày cuốc khoảng <strong>10.000 quái active/ngày</strong>, gắn cổng trang bị khi mở giới hạn sức mạnh và điều chỉnh sát thương/rơi đồ Boss rõ ràng, minh bạch:</p>
                <ul class="clean-list">
                  <li><strong>Điều kiện trang bị mở giới hạn SM (áp dụng cả Sư phụ &amp; Đệ tử):</strong> Mốc <strong>40 → 80 tỷ</strong> cần đủ <strong>5/5 Thần Linh</strong> (#555–#567); mốc <strong>80 → 100 tỷ</strong> cần đủ <strong>5/5 Hủy Diệt</strong> (#650–#662); mốc <strong>100 → 120 tỷ</strong> cần đủ <strong>5/5 Thiên Sứ</strong> (#1048–#1062). Trang bị bậc cao hơn (kể cả Đại Thiên Sứ #1940–#1954) đều hợp lệ.</li>
                  <li><strong>Lộ trình rơi đồ 1 ngày / 15 ngày &amp; trừ ngày theo May Mắn:</strong> Thức ăn (#663–#667) <strong>4,2%</strong> (~1 ngày x99); Mảnh Thiên Sứ (#1066–#1070) <strong>3,1%</strong> (~15 ngày x999); SKH 3 map đầu <strong>0,012%</strong> (~15 ngày đủ 1 set 5/5) &amp; Map riêng tư 164 <strong>0,018%</strong> (1,5×); Đồ Thần Linh Cold <strong>0,008%</strong> (~15 ngày); Bí kíp tuyệt kỹ (#1229) <strong>6,7%</strong> (~15 ngày đủ 9.999). Chỉ số <strong>May Mắn (opt 236)</strong> + <strong>Cỏ 4 lá (+15%)</strong> + <strong>Set Gohan 5/5 (+25%)</strong> trừ thẳng thời gian farm tối đa <strong>75%</strong> (15 ngày xuống thấp nhất 3,75 ngày).</li>
                  <li><strong>5 Boss giới hạn sát thương giảm dần theo % máu hiện tại:</strong> Áp dụng cho <strong>Mabư 14h</strong> (Kid Bư vẫn kết liễu bằng Quả Cầu Kênh Khi), <strong>Super Bư</strong>, <strong>Siêu Bojack</strong>, <strong>Fide Vàng (Golden Frieza)</strong> và <strong>Heeter Gas</strong> — trần đòn giảm mượt từ <strong>5,0%</strong> (ở 100% HP) → <strong>4,3%</strong> (80% HP) → <strong>3,2%</strong> (50% HP) và giữ sàn kết liễu <strong>~0,33% maxHp</strong>.</li>
                  <li><strong>Tỉ lệ Boss rơi đồ co giãn theo HP (20% → 15%):</strong> Boss ≤ 20M HP rơi <strong>20%</strong>, giảm dần về sàn <strong>15%</strong> từ 1,92 tỷ HP (VD: 400M → <strong>19%</strong>, 1,2B → <strong>16,9%</strong>, 2B → <strong>15%</strong>), cộng thưởng May Mắn tối đa <strong>+1,5%</strong>. Áp dụng cho Baby, Black Goku, Siêu Bọ Hung, Cooler, Cumber và 9 Boss Mabư 12h; <strong>vật phẩm sự kiện (VPSK) giữ nguyên tỉ lệ gốc</strong>.</li>
                </ul>
                <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-gold" href="cong-cu.php#can-bang">Mở Máy Tính Rơi Đồ &amp; GHSM →</a>
                  <a class="btn btn-outline" href="bai-viet.php?id=137">Chi tiết 5 Boss &amp; Rơi Đồ (Bài #137) →</a>
                </div>
              </section>

              <section id="hao-quang-3-lop" class="doc-section">
                <h2>Hệ thống Hào Quang 3 Lớp (Không Cánh · #285–#314)</h2>
                <p>Toàn bộ 10 bộ Hào Quang mới đều thiết kế <strong>không cánh</strong> theo phong cách ngọn lửa nhọn chuẩn Dragon Boy 16 khung hình, gồm 3 lớp độc lập: <strong>Lớp Sau (#285–#294)</strong>, <strong>Lớp Trước (#295–#304)</strong> và <strong>Vòng Ma Pháp Xoay (#305–#314)</strong>.</p>
                <div class="doc-img"><img src="images/guides/guide_aura_3_layers.png" alt="Trọn bộ 10 Hào Quang 3 Lớp không cánh #285–#314 dựng từ sprite thực tế trong game" loading="lazy" decoding="async"></div>
                <ul class="clean-list">
                  <li><strong>Mở khóa tự động:</strong> Mặc Cải Trang VIP tương ứng (VD: <em>Gogeta Super UI #1878, Ego #1879, Vegito CC #1894</em>) hoặc đủ <strong>Full Set 5/5</strong> (SKH Thần Vũ Trụ, Hủy Diệt, Kaio...).</li>
                  <li><strong>Tủ Hào Quang tại NPC Santa:</strong> Cho phép xem trước, phối chéo từng lớp, bật/tắt <strong>Aura Đệ Tử</strong> và <strong>Aura Huyết Chiến (&lt; 30% HP)</strong>; tùy chọn được lưu vĩnh viễn vào DB.</li>
                  <li><strong>Bộ lệnh tiện ích người chơi:</strong> <code>checkset</code> (kiểm tra kích hoạt set), <code>bosstime</code> (giờ Boss), <code>unstuck</code> (gỡ kẹt ngoài giao tranh), <code>helpme</code> / <code>lenh</code> (danh sách lệnh).</li>
                </ul>
                <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
                  <a class="btn btn-gold" href="hao-quang.php">Mở Trang Trưng Bày Hào Quang 3 Lớp →</a>
                  <a class="btn btn-outline" href="cong-cu.php#skh-aura">Tra Cứu 14 SKH 5/5 &amp; Hào Quang →</a>
                </div>
              </section>

              <?php if ($showNewMapsGuide): ?>
                <section id="map-boss-moi" class="doc-section">
                  <h2>3 Bản Đồ Mới (193 · 197 · 200) &amp; 4 Siêu Boss Thần Giới</h2>
                  <p>Gặp <strong>Goku SSJ</strong> (Làng Aru, Map 0) hoặc <strong>Whis</strong> (Hành tinh Bill, Map 154) khi đạt từ <strong>15 Tỷ sức mạnh</strong> trở lên để tiến vào chuỗi bản đồ endgame mới:</p>
                  <div class="doc-img"><img src="images/banner_maps_193_197_200.png" alt="3 Bản đồ mới 193, 197, 200 và 4 Siêu Boss" loading="lazy" decoding="async"></div>
                  <ul class="clean-list">
                    <li><strong>Map 193 — Lõi Hủy Diệt U6:</strong> Quái <em>Godzila Hủy Diệt, Lõi Đỏ, Phù Thủy Hắc Ám</em> · Boss <strong>Ultimate Hearts</strong> (1.8B HP, Khiên Lập Phương 40 đòn).</li>
                    <li><strong>Map 197 — Vực Băng &amp; Biển Sâu Ma Giới:</strong> Hiệu ứng tuyết rơi &amp; thanh Oxy · Quái <em>Khủng Long Băng, Rắn Độc Ma Giới, Lõi Băng Xanh</em> · Boss <strong>Broly Super 3 Pha</strong> (Base 900M → SSJ1 1.4B → SSJ3 1.9B HP).</li>
                    <li><strong>Map 200 — Cung Điện Tối Thượng:</strong> Quái <em>Hộ Vệ Quỷ Đỏ, Hộ Vệ Quỷ Xanh, Thánh Thạch Vàng</em> · Song đấu <strong>Gogeta Super UI-Ego</strong> (2.0B HP, né 25%) &amp; <strong>Vegito CC Ultra Ego</strong> (2.1B HP, Khiên Tím 35 đòn).</li>
                    <li><strong>Quà rơi hiếm:</strong> Thỏi vàng (457), <strong>Túi Ngọc Rồng Băng (1895 — mở nhận trọn bộ 7 viên)</strong>, bộ Cải trang mới (<em>SĐ/HP/KI +35%, CM +20%</em>) và Đá nâng cấp +10 khi bật tính năng.</li>
                  </ul>
                  <p style="margin-top:12px;">
                    <a class="btn btn-primary" href="bai-viet.php?id=123">Xem Cẩm Nang Chi Tiết (Bài #123) →</a>
                  </p>
                </section>
              <?php endif; ?>
            </article>
          </div>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
