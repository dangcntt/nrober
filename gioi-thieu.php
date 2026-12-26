<?php
require_once __DIR__ . '/includes/bootstrap.php';
require_once __DIR__ . '/includes/events_live.php';

$showNewMapsGuide = true;
if ($pdo) {
    $liveMapsState = web_events_fetch_live($pdo);
    if (is_array($liveMapsState['events'] ?? null)
        && array_key_exists('FEATURE_NEW_MAPS_193_200', $liveMapsState['events'])
        && $liveMapsState['events']['FEATURE_NEW_MAPS_193_200'] === false) {
        $showNewMapsGuide = false;
    }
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
                <li><a href="#hanh-tinh">3 hành tinh</a></li>
                <li><a href="#he-thong-nha">Hệ thống nhà</a></li>
                <li><a href="#map-npc">Map và NPC</a></li>
                <li><a href="#chieu-thuc">Chiêu thức &amp; chiến đấu</a></li>
                <li><a href="#nhiem-vu">Nhiệm vụ &amp; thành tích</a></li>
                <li><a href="#vat-pham">Vật phẩm &amp; thú bay</a></li>
                <li><a href="#de-tu">Đệ tử Broly &amp; Mabư</a></li>
                <li><a href="#vo-dai">Các võ đài</a></li>
                <li><a href="#hop-the">Lưỡng Long Nhất Thể</a></li>
                <li><a href="#pha-le">Trang bị Pha Lê</a></li>
                <li><a href="#pho-ban">Phó bản hàng ngày</a></li>
                <li><a href="#he-thong-boss">Hệ thống Boss</a></li>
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

              <section id="pha-le" class="doc-section">
                <h2>Trang bị Pha Lê</h2>
                <p><strong>Nâng cấp:</strong> 5 loại đá nâng cấp (Lục bảo – rada, Saphia – giày, Ruby – quần, Titan – áo, Thạch anh tím – găng tay) kèm Đá bảo vệ chống rớt cấp.</p>
                <div class="doc-img"><img src="images/screen/11-2.png" alt="Nâng cấp trang bị" loading="lazy" decoding="async"></div>
                <p><strong>Pha lê hóa:</strong> Gặp Bà Hạt Mít tại Đảo Kame để đục sao xám và ép 9 loại pha lê màu sắc, hiệu ứng khác nhau.</p>
                <div class="doc-img"><img src="images/screen/11-3.png" alt="Pha lê hóa" loading="lazy" decoding="async"></div>
                <p><strong>Chuyển hóa trang bị:</strong> Dùng vàng hoặc ngọc chuyển hóa trang bị cấp 12 (Lưỡng long, Zealot, Jean Calic +4) cùng trang bị thần linh.</p>
                <div class="doc-img"><img src="images/screen/11-4.png" alt="Chuyển hóa trang bị" loading="lazy" decoding="async"></div>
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

              <section id="he-thong-boss" class="doc-section">
                <h2>Hệ thống Boss đa dạng</h2>
                <p>Săn dàn Boss phản diện kinh điển: Xên, Fide, Tiểu đội sát thủ, Bộ đôi Android 19 &amp; 20 để thu thập vật phẩm hiếm.</p>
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

              <section id="hao-quang-3-lop" class="doc-section">
                <h2>Hệ thống Hào Quang 3 Lớp (Không Cánh · #285–#314)</h2>
                <p>Toàn bộ 10 bộ Hào Quang mới đều thiết kế <strong>không cánh</strong> theo phong cách ngọn lửa nhọn chuẩn Dragon Boy 16 khung hình, gồm 3 lớp độc lập: <strong>Lớp Sau</strong> (<code>#285–#294</code>), <strong>Lớp Trước</strong> (<code>#295–#304</code>) và <strong>Vòng Ma Pháp Xoay</strong> (<code>#305–#314</code>).</p>
                <ul class="clean-list">
                  <li><strong>Mở khóa tự động:</strong> Mặc Cải Trang VIP tương ứng (VD: <em>Gogeta Super UI #1878, Ego #1879, Vegito CC #1894</em>) hoặc đủ <strong>Full Set 5/5</strong> (SKH Thần Vũ Trụ, Hủy Diệt, Kaio...).</li>
                  <li><strong>Tủ Hào Quang tại NPC Santa:</strong> Cho phép xem trước, phối chéo từng lớp, bật/tắt <strong>Aura Đệ Tử</strong> và <strong>Aura Huyết Chiến (&lt; 30% HP)</strong>; tùy chọn được lưu vĩnh viễn vào DB.</li>
                  <li><strong>Bộ lệnh tiện ích người chơi:</strong> <code>checkset</code> (kiểm tra kích hoạt set), <code>bosstime</code> (giờ Boss), <code>unstuck</code> (gỡ kẹt ngoài giao tranh), <code>helpme</code> / <code>lenh</code> (danh sách lệnh).</li>
                </ul>
                <p style="margin-top:12px;">
                  <a class="btn btn-gold" href="hao-quang.php">Mở Trang Trưng Bày Hào Quang 3 Lớp →</a>
                </p>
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
