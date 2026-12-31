<?php
require_once __DIR__ . '/includes/bootstrap.php';
require_once __DIR__ . '/includes/forum_service.php';
require_once __DIR__ . '/includes/events_live.php';

$homeEv = web_events_fetch_live($pdo);
$homeEventLabel = $homeEv['active_main'] ? ('Sự kiện ' . $homeEv['active_main']['short_label']) : 'Sự Kiện Server';

$pageTitle = 'Trang Chủ - ' . SITE_TITLE;
$activeNav = 'home';
$showHomeBanner = true;
$extraHeadHtml = '<link rel="stylesheet" href="view/static/css/forum-epic.css?v=5">';

$topPower5 = get_top_power($pdo, 5);
$topSuper5 = get_top_super_rank($pdo, 5);
$latestForumPosts = forum_get_home_posts($pdo, 5);
$openTestCodes = [];
try {
    $stOt = $pdo->query("SELECT code FROM giftcode WHERE code LIKE 'OPENTEST%' AND (count_left = -1 OR count_left > 0) AND (expired IS NULL OR expired > NOW()) ORDER BY id ASC LIMIT 30");
    $openTestCodes = $stOt ? $stOt->fetchAll(PDO::FETCH_COLUMN) : [];
} catch (Throwable $e) {
    $openTestCodes = [];
}
$maxPower = !empty($topPower5) ? max(1, (int)$topPower5[0]['power']) : 1;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel" aria-label="Banner và Tải game <?= e(SERVER_NAME) ?>">
        <div class="nro-panel-body">
          <div class="hero-grid">
            <div class="hero-banner-card">
              <img class="hero-banner-img" src="images/banerNoelF.png" alt="Banner sự kiện <?= e(SERVER_NAME) ?>">
              <div class="hero-banner-footer">
                <div>
                  <h1 class="hero-title">Đại hội võ thuật <?= e(SERVER_NAME) ?></h1>
                  <p class="hero-sub">Hóa thân chiến binh 3 hành tinh, săn Boss mỗi ngày và tranh ngôi Siêu Hạng.</p>
                </div>
                <div class="hero-cta-group">
                  <?php if ($currentUser): ?>
                    <a class="btn btn-gold" href="tai-khoan.php">Tài khoản</a>
                    <a class="btn btn-primary" href="noel/index.php"><?= e($homeEventLabel) ?></a>
                  <?php else: ?>
                    <a class="btn btn-primary" href="dang-ky.php">Đăng ký chơi ngay</a>
                    <a class="btn btn-gold" href="noel/index.php"><?= e($homeEventLabel) ?></a>
                  <?php endif; ?>
                </div>
              </div>
            </div>

            <div class="dl-hub">
              <div>
                <div class="dl-hub-head">
                  <h2>Tải Game <?= e(SERVER_NAME) ?></h2>
                  <a href="gioi-thieu.php" style="font-size:12.5px;font-weight:700;">Hướng dẫn cài</a>
                </div>
                <div class="dl-grid" style="margin-top:10px;">
                  <?php if (LINK_TAI_PC !== ''): ?>
                    <a class="dl-tile" href="<?= e(safe_url(LINK_TAI_PC)) ?>" target="_blank" rel="noopener noreferrer">
                      <img src="images/pc.png" alt="PC">
                      <span class="dl-meta">
                        <span class="dl-name">Bản PC</span>
                        <span class="dl-ver">Phiên bản <?= e(VERSION_PC) ?></span>
                      </span>
                    </a>
                  <?php endif; ?>
                  <?php if (LINK_TAI_ANDROID_APK !== ''): ?>
                    <a class="dl-tile" href="<?= e(safe_url(LINK_TAI_ANDROID_APK)) ?>" target="_blank" rel="noopener noreferrer">
                      <img src="images/android.png" alt="Android APK">
                      <span class="dl-meta">
                        <span class="dl-name">Android APK</span>
                        <span class="dl-ver">Phiên bản <?= e(VERSION_ANDROID_APK) ?></span>
                      </span>
                    </a>
                  <?php endif; ?>
                  <?php if (LINK_TAI_ANDROID_PLAY !== ''): ?>
                    <a class="dl-tile" href="<?= e(safe_url(LINK_TAI_ANDROID_PLAY)) ?>" target="_blank" rel="noopener noreferrer">
                      <img src="images/play.png" alt="Google Play">
                      <span class="dl-meta">
                        <span class="dl-name">Google Play</span>
                        <span class="dl-ver">Phiên bản <?= e(VERSION_ANDROID_PLAY) ?></span>
                      </span>
                    </a>
                  <?php endif; ?>
                  <?php if (LINK_TAI_IOS !== ''): ?>
                    <a class="dl-tile" href="<?= e(safe_url(LINK_TAI_IOS)) ?>" target="_blank" rel="noopener noreferrer">
                      <img src="images/ip.png" alt="iOS">
                      <span class="dl-meta">
                        <span class="dl-name">Bản iOS</span>
                        <span class="dl-ver"><?= e(VERSION_IOS) ?></span>
                      </span>
                    </a>
                  <?php endif; ?>
                  <?php if (LINK_TAI_JAVA !== ''): ?>
                    <a class="dl-tile" href="<?= e(safe_url(LINK_TAI_JAVA)) ?>" target="_blank" rel="noopener noreferrer">
                      <img src="images/jar.png" alt="Java">
                      <span class="dl-meta">
                        <span class="dl-name">Java / JAD</span>
                        <span class="dl-ver">Phiên bản <?= e(VERSION_JAVA) ?></span>
                      </span>
                    </a>
                  <?php endif; ?>
                </div>
              </div>

              <div style="display:flex;gap:8px;flex-wrap:wrap;">
                <a class="btn btn-wood" style="flex:1;" href="bang-xep-hang.php">Xem Bảng Xếp Hạng</a>
                <a class="btn btn-outline" style="flex:1;" href="tai-khoan.php">Quản lý tài khoản</a>
                <a class="btn btn-gold" style="flex:1;" href="tai-khoan.php#unstuck">Kéo kẹt map</a>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section class="nro-panel" aria-label="Bảng xếp hạng nhanh">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M8 21h8"></path><path d="M12 17v4"></path>
              <path d="M7 4h10v5a5 5 0 0 1-10 0V4z"></path>
              <path d="M17 5h3v2a3 3 0 0 1-3 3"></path><path d="M7 5H4v2a3 3 0 0 0 3 3"></path>
            </svg>
            Bảng Xếp Hạng <?= e(SERVER_NAME) ?>
          </h2>
          <a class="nro-panel-link" href="bang-xep-hang.php">Xem đủ 7 bảng xếp hạng</a>
        </div>
        <div class="nro-panel-body">
          <?php if (!$serverStats['db_ok']): ?>
            <div class="alert alert-err">Không thể kết nối cơ sở dữ liệu. Vui lòng thử lại sau.</div>
          <?php else: ?>
            <div class="rankings-split">
              <div>
                <div style="font-weight:800;color:var(--wood-dark);margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;">
                  <span>Top 5 Sức Mạnh</span>
                  <a href="bang-xep-hang.php?tab=power" style="font-size:12.5px;">Xem Top 50</a>
                </div>
                <div class="nro-table-wrap">
                  <table class="nro-table">
                    <thead>
                      <tr>
                        <th style="width:62px;">Hạng</th>
                        <th>Nhân vật</th>
                        <th>Hành tinh</th>
                        <th class="col-num" style="width:140px;">Sức mạnh</th>
                      </tr>
                    </thead>
                    <tbody>
                      <?php if (empty($topPower5)): ?>
                        <tr><td colspan="4" class="empty-cell">Chưa có dữ liệu nhân vật.</td></tr>
                      <?php else: ?>
                        <?php foreach ($topPower5 as $idx => $row): $rank = $idx + 1; $pct = min(100, max(8, round(((int)$row['power'] / $maxPower) * 100))); ?>
                          <tr>
                            <td><?= nro_dragon_badge($rank) ?></td>
                            <td><strong><?= e($row['name']) ?></strong></td>
                            <td><span class="planet-pill <?= e(nro_planet_class((int)$row['gender'])) ?>"><?= e(gender_label($row['gender'])) ?></span></td>
                            <td class="col-num">
                              <strong><?= e(format_power_short($row['power'])) ?></strong>
                              <div class="power-bar-track"><div class="power-bar-fill" style="width:<?= $pct ?>%;"></div></div>
                            </td>
                          </tr>
                        <?php endforeach; ?>
                      <?php endif; ?>
                    </tbody>
                  </table>
                </div>
              </div>

              <div>
                <div style="font-weight:800;color:var(--wood-dark);margin-bottom:8px;display:flex;justify-content:space-between;align-items:center;">
                  <span>Top 5 Siêu Hạng</span>
                  <a href="bang-xep-hang.php?tab=super_rank" style="font-size:12.5px;">Xem Top 50</a>
                </div>
                <div class="nro-table-wrap">
                  <table class="nro-table">
                    <thead>
                      <tr>
                        <th style="width:62px;">Hạng</th>
                        <th>Chiến binh</th>
                        <th class="col-num">T / B</th>
                        <th class="col-num">HP / SĐ</th>
                      </tr>
                    </thead>
                    <tbody>
                      <?php if (empty($topSuper5)): ?>
                        <tr><td colspan="4" class="empty-cell">Chưa có dữ liệu Siêu Hạng.</td></tr>
                      <?php else: ?>
                        <?php foreach ($topSuper5 as $sr): ?>
                          <tr>
                            <td><?= nro_dragon_badge((int)$sr['rank']) ?></td>
                            <td><strong><?= e($sr['name']) ?></strong></td>
                            <td class="col-num"><?= (int)$sr['win'] ?> / <?= (int)$sr['lose'] ?></td>
                            <td class="col-num"><?= e(format_power_short($sr['hp'])) ?> / <?= e(format_power_short($sr['dame'])) ?></td>
                          </tr>
                        <?php endforeach; ?>
                      <?php endif; ?>
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          <?php endif; ?>
        </div>
      </section>

      <section class="nro-panel" aria-label="Khám phá 3 hành tinh và kỹ năng">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="9"></circle>
              <path d="M3.6 9h16.8"></path><path d="M3.6 15h16.8"></path>
            </svg>
            3 Hành Tinh &amp; Kỹ Năng Đặc Trưng
          </h2>
          <a class="nro-panel-link" href="gioi-thieu.php">Cẩm nang chi tiết</a>
        </div>
        <div class="nro-panel-body">
          <div class="showcase-split">
            <div class="parchment-box" data-planet-group>
              <div class="planet-tabs" role="tablist" aria-label="Chọn hành tinh">
                <button type="button" class="planet-tab is-active" data-planet="earth" role="tab" aria-selected="true">Trái Đất</button>
                <button type="button" class="planet-tab" data-planet="namek" role="tab" aria-selected="false">Namếc</button>
                <button type="button" class="planet-tab" data-planet="saiyan" role="tab" aria-selected="false">Xayda</button>
              </div>

              <div class="planet-panel is-active" data-planet-panel="earth">
                <div>
                  <h3 style="color:var(--earth);">Chiến binh Trái Đất</h3>
                  <p>Mạnh khi chiến đấu theo nhóm, bộ kỹ năng khống chế khó chịu. Đại diện: Gohan, Krillin, Yamcha.</p>
                  <p style="margin-top:6px;"><strong>Tuyệt kỹ:</strong> Quả cầu kênh khi, Kaioken, Trái dương hạ san, Kamejoko.</p>
                  <a class="btn btn-sm btn-outline" style="margin-top:10px;" href="bang-xep-hang.php?tab=power&amp;gender=0">Top Trái Đất</a>
                </div>
                <div class="planet-panel-img">
                  <img src="images/screen/4-2.png" alt="Chiêu thức Trái Đất">
                </div>
              </div>

              <div class="planet-panel" data-planet-panel="namek">
                <div>
                  <h3 style="color:var(--namek);">Chiến binh Namếc</h3>
                  <p>Tái tạo và hỗ trợ đồng đội vượt trội. Đại diện: Ốc tiêu, Pocollo và Kami.</p>
                  <p style="margin-top:6px;"><strong>Tuyệt kỹ:</strong> Makankosappo, Đẻ trứng, Trị thương.</p>
                  <a class="btn btn-sm btn-outline" style="margin-top:10px;" href="bang-xep-hang.php?tab=power&amp;gender=1">Top Namếc</a>
                </div>
                <div class="planet-panel-img">
                  <img src="images/screen/4-3.png" alt="Chiêu thức Namếc">
                </div>
              </div>

              <div class="planet-panel" data-planet-panel="saiyan">
                <div>
                  <h3 style="color:var(--saiyan);">Chiến binh Xayda</h3>
                  <p>Sức mạnh bùng nổ khi tác chiến đơn độc. Đại diện: Cađic, Rađic và Kakalot.</p>
                  <p style="margin-top:6px;"><strong>Tuyệt kỹ:</strong> Biến hình, Tự phát nổ.</p>
                  <a class="btn btn-sm btn-outline" style="margin-top:10px;" href="bang-xep-hang.php?tab=power&amp;gender=2">Top Xayda</a>
                </div>
                <div class="planet-panel-img">
                  <img src="images/screen/4-1.png" alt="Chiêu thức Xayda">
                </div>
              </div>
            </div>

            <div class="parchment-box" data-skill-stage>
              <div class="skill-stage-head">
                <strong style="font-size:15.5px;color:var(--wood-dark);">Sân khấu tuyệt kỹ</strong>
                <div class="segmented" role="group" aria-label="Chọn cấp kỹ năng">
                  <button type="button" class="seg-btn is-active" data-tier="basic" aria-pressed="true">Cơ Bản</button>
                  <button type="button" class="seg-btn" data-tier="vip" aria-pressed="false">VIP</button>
                </div>
              </div>
              <div class="skill-grid">
                <figure class="skill-item">
                  <img src="images/gif/gif_maphongba.gif" data-src-basic="images/gif/gif_maphongba.gif" data-src-vip="images/gif/gif_maphongba_VIP.gif" alt="Ma Phong Ba">
                  <figcaption>Ma Phong Ba</figcaption>
                </figure>
                <figure class="skill-item">
                  <img src="images/gif/gif_gif_Saiyain.gif" data-src-basic="images/gif/gif_gif_Saiyain.gif" data-src-vip="images/gif/gif_gif_Saiyain_VIP.gif" alt="Saiyan">
                  <figcaption>Saiyan</figcaption>
                </figure>
                <figure class="skill-item">
                  <img src="images/gif/gif_supber_kame.gif" data-src-basic="images/gif/gif_supber_kame.gif" data-src-vip="images/gif/gif_supber_kame_VIP.gif" alt="Super Kame">
                  <figcaption>Super Kame</figcaption>
                </figure>
              </div>
              <p style="margin-top:10px;font-size:12.5px;color:var(--ink-muted);">
                Chuyển giữa <strong>Cơ Bản</strong> và <strong>VIP</strong> để xem hiệu ứng kỹ năng thực tế trong game.
              </p>
            </div>
          </div>
        </div>
      </section>

      <?php if (!empty($openTestCodes)): ?>
      <section class="nro-panel" aria-label="Giftcode Open Test">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <span aria-hidden="true">🎁</span>
            Giftcode Open Test (<?= count($openTestCodes) ?> mã — mỗi mã nhập 1 lần)
          </h2>
          <a class="nro-panel-link" href="bai-viet.php?id=143">Xem chi tiết phần thưởng →</a>
        </div>
        <div class="nro-panel-body">
          <p style="margin:0 0 10px;font-size:13px;color:var(--ink-muted);">
            Bấm trực tiếp vào mã để <strong>copy 1 chạm</strong>, sau đó vào game gặp <strong>Ông Gôhan → GiftCode</strong>. Chừa sẵn ít nhất <strong>10 ô hành trang trống</strong>.
          </p>
          <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(130px,1fr));gap:8px;">
            <?php foreach ($openTestCodes as $otCode): ?>
              <button type="button" class="btn btn-gold" data-copy-code="<?= e((string)$otCode) ?>" onclick="window.__copyOtCode(this)" style="font-size:12.5px;padding:8px 10px;font-weight:800;letter-spacing:.3px;cursor:pointer;">
                <?= e((string)$otCode) ?>
              </button>
            <?php endforeach; ?>
          </div>
          <script>
            window.__copyOtCode = function(btn) {
              var code = btn.getAttribute('data-copy-code') || '';
              if (!code) return;
              var done = function() {
                var prev = btn.textContent;
                btn.textContent = 'Đã copy!';
                btn.disabled = true;
                setTimeout(function(){ btn.textContent = prev; btn.disabled = false; }, 1200);
              };
              if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(code).then(done).catch(function(){
                  var ta = document.createElement('textarea');
                  ta.value = code; document.body.appendChild(ta); ta.select();
                  try { document.execCommand('copy'); } catch (e) {}
                  document.body.removeChild(ta); done();
                });
              } else {
                var ta = document.createElement('textarea');
                ta.value = code; document.body.appendChild(ta); ta.select();
                try { document.execCommand('copy'); } catch (e) {}
                document.body.removeChild(ta); done();
              }
            };
          </script>
        </div>
      </section>
      <?php endif; ?>

      <?php if (!empty($latestForumPosts)): ?>
      <section class="nro-panel" aria-label="Diễn đàn và bản tin mới nhất">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <span aria-hidden="true">🔥</span>
            Diễn Đàn &amp; Bản Tin Mới Nhất
          </h2>
          <a class="nro-panel-link" href="dien-dan.php">Vào Diễn Đàn →</a>
        </div>
        <div class="nro-panel-body">
          <div class="fx-home-list">
            <?php foreach ($latestForumPosts as $fp): ?>
              <?php $fm = forum_category_meta((int)$fp['theloai']); ?>
              <a class="fx-home-row<?= (int)$fp['ghimbai'] === 1 ? ' is-pinned' : '' ?>" href="bai-viet.php?id=<?= (int)$fp['id'] ?>">
                <span class="fx-home-row-left">
                  <?php if ((int)$fp['ghimbai'] === 1): ?>
                    <span class="fx-badge fx-badge-pin">Ghim</span>
                  <?php endif; ?>
                  <span class="fx-badge fx-badge-<?= e($fm['tone']) ?>"><?= e($fm['icon'] . ' ' . $fm['short']) ?></span>
                  <span class="fx-home-row-title"><?= e(forum_clean_display_title((string)$fp['tieude'])) ?></span>
                </span>
                <span class="fx-metrics" style="flex-shrink:0;color:#7c3b21;font-size:12px;">
                  <span>❤️ <?= (int)$fp['likes'] ?></span>
                  <span>💬 <?= (int)$fp['comment_count'] ?></span>
                </span>
              </a>
            <?php endforeach; ?>
          </div>
        </div>
      </section>
      <?php endif; ?>

      <section class="nro-panel" aria-label="Cẩm Nang Toàn Tập 5 Bài Minh Họa">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <span aria-hidden="true">📘</span>
            Cẩm Nang Toàn Tập (5 Bài Minh Họa)
          </h2>
          <a class="nro-panel-link" href="gioi-thieu.php#cam-nang-tan-thu">Xem trọn bộ trên Giới Thiệu →</a>
        </div>
        <div class="nro-panel-body">
          <div class="schedule-grid" style="grid-template-columns:repeat(auto-fit,minmax(min(100%,190px),1fr));">
            <a class="schedule-item" href="bai-viet.php?id=136" style="text-decoration:none;color:inherit;">
              <div style="border-radius:var(--radius-sm);overflow:hidden;border:1.5px solid var(--wood-dark);background:#2b1206;aspect-ratio:15/8;">
                <img src="images/guides/guide_newbie_roadmap.png" alt="Lộ trình Tân Thủ từ 0 sức mạnh đến chuỗi 35 nhiệm vụ" loading="lazy" decoding="async" style="width:100%;height:100%;object-fit:cover;">
              </div>
              <span class="schedule-time">Tân Thủ</span>
              <h3>Lộ Trình NV 0–35</h3>
              <p>3 hành tinh, Bò Mộng, Thành Tích, Quà 7 Ngày &amp; Mentor.</p>
              <span style="margin-top:auto;font-size:12.5px;font-weight:700;color:#a33200;">Đọc ngay →</span>
            </a>

            <a class="schedule-item" href="bai-viet.php?id=137" style="text-decoration:none;color:inherit;">
              <div style="border-radius:var(--radius-sm);overflow:hidden;border:1px solid #d9cbb7;background:#1f1510;aspect-ratio:15/8;">
                <img src="images/guides/guide_boss_atlas.png" alt="Bách khoa săn Boss từ Boss Cốt Truyện đến 4 Siêu Boss Thần Giới" loading="lazy" decoding="async" style="width:100%;height:100%;object-fit:cover;">
              </div>
              <span class="schedule-time">Boss</span>
              <h3>Bách Khoa Săn Boss</h3>
              <p>Từ Fide, Xên, Mabư đến 4 Siêu Boss &amp; World Boss Co-Op.</p>
              <span style="margin-top:auto;font-size:12.5px;font-weight:700;color:#a33200;">Đọc ngay →</span>
            </a>

            <a class="schedule-item" href="bai-viet.php?id=138" style="text-decoration:none;color:inherit;">
              <div style="border-radius:var(--radius-sm);overflow:hidden;border:1px solid #d9cbb7;background:#1f1510;aspect-ratio:15/8;">
                <img src="images/guides/guide_combine_equipment.png" alt="Bí kíp đập đồ, pha lê hóa, set kích hoạt và Giáp Cấp 6" loading="lazy" decoding="async" style="width:100%;height:100%;object-fit:cover;">
              </div>
              <span class="schedule-time">Đập Đồ</span>
              <h3>Đập Đồ &amp; Giáp Cấp 6</h3>
              <p>Pha Lê, lỗ 8–9, Pity +10, SKH 5/5 &amp; Thiên Sứ.</p>
              <span style="margin-top:auto;font-size:12.5px;font-weight:700;color:#a33200;">Đọc ngay →</span>
            </a>

            <a class="schedule-item" href="bai-viet.php?id=139" style="text-decoration:none;color:inherit;">
              <div style="border-radius:var(--radius-sm);overflow:hidden;border:1px solid #d9cbb7;background:#1f1510;aspect-ratio:15/8;">
                <img src="images/guides/guide_porata_bt1_bt4.png" alt="Toàn tập nâng cấp Bông Tai Porata cấp 1 đến cấp 4" loading="lazy" decoding="async" style="width:100%;height:100%;object-fit:cover;">
              </div>
              <span class="schedule-time">Porata</span>
              <h3>Bông Tai BT1 → BT4</h3>
              <p>Nguyên liệu, tỉ lệ mở dòng, Khóa chỉ số &amp; hợp thể.</p>
              <span style="margin-top:auto;font-size:12.5px;font-weight:700;color:#a33200;">Đọc ngay →</span>
            </a>

            <a class="schedule-item" href="bai-viet.php?id=140" style="text-decoration:none;color:inherit;">
              <div style="border-radius:var(--radius-sm);overflow:hidden;border:1px solid #d9cbb7;background:#1f1510;aspect-ratio:15/8;">
                <img src="images/guides/guide_dungeons_pvp_pet.png" alt="Cẩm nang đệ tử, Ngọc Rồng, 5 phó bản bang hội và PvP" loading="lazy" decoding="async" style="width:100%;height:100%;object-fit:cover;">
              </div>
              <span class="schedule-time">Endgame</span>
              <h3>Đệ Tử, Phó Bản &amp; PvP</h3>
              <p>Tiến Hóa 2.0, 4 bộ NR, 5 phó bản &amp; Tháp 100 Tầng.</p>
              <span style="margin-top:auto;font-size:12.5px;font-weight:700;color:#a33200;">Đọc ngay →</span>
            </a>
          </div>
          <div style="margin-top:12px;display:flex;flex-wrap:wrap;gap:8px;align-items:center;">
            <a class="btn btn-primary" href="gioi-thieu.php#cam-nang-tan-thu">Mở Trang Cẩm Nang Minh Họa →</a>
            <a class="btn btn-wood" href="cong-cu.php">Mở Máy Tính Đập Đồ &amp; Bông Tai →</a>
            <a class="btn btn-outline" href="cong-cu.php#chuyen-sinh">Mô Phỏng Chuyển Sinh &amp; Đệ Tử 2.0 →</a>
            <a class="btn btn-gold" href="bai-viet.php?id=132">Xem Giáp Tập Luyện Cấp 6</a>
          </div>
        </div>
      </section>

      <section class="nro-panel" aria-label="Lịch hoạt động hằng ngày">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">
            <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="#ffd480" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="9"></circle>
              <polyline points="12 7 12 12 15.5 14"></polyline>
            </svg>
            Lịch Hoạt Động Hằng Ngày
          </h2>
          <a class="nro-panel-link" href="noel/index.php">Xem <?= e($homeEventLabel) ?></a>
        </div>
        <div class="nro-panel-body">
          <div class="schedule-grid">
            <div class="schedule-item">
              <span class="schedule-time">Mỗi giờ</span>
              <h3>Đại Hội Võ Thuật</h3>
              <p>Vách núi Kakarot: giải Nhi Đồng và Siêu Cấp 1–4. Vô địch nhận đá nâng cấp trang bị.</p>
            </div>
            <div class="schedule-item">
              <span class="schedule-time">12:00 &amp; 20:00</span>
              <h3>Võ Đài Liên Server</h3>
              <p>Diễn ra 48 phút mỗi trận — giành sống sót cuối cùng mang vinh quang về cho máy chủ.</p>
            </div>
            <div class="schedule-item">
              <span class="schedule-time">19:00 – 23:00</span>
              <h3>Giải Siêu Hạng</h3>
              <p>Thách đấu tranh Top 100 toàn server mỗi ngày để nhận hồng ngọc thưởng theo hạng.</p>
            </div>
            <div class="schedule-item">
              <span class="schedule-time">22:00 mỗi tối</span>
              <h3>Boss Hirudegarn</h3>
              <p>Thành phố Vegeta cùng Tapion hạ Boss săn trứng đệ tử Mabư sức mạnh khởi điểm 1tr5.</p>
            </div>
          </div>
        </div>
      </section>

      <section class="nro-panel" aria-label="Hướng dẫn tân thủ và chọn phiên bản">
        <div class="nro-panel-head">
          <h2 class="nro-panel-title">Hướng Dẫn Tân Thủ &amp; Chọn Phiên Bản</h2>
          <a class="nro-panel-link" href="gioi-thieu.php">Đọc thêm</a>
        </div>
        <div class="nro-panel-body">
          <div class="guide-list">
            <div class="guide-card">
              <h3>Đăng ký tài khoản</h3>
              <p>Ngọc Rồng Online sử dụng tài khoản riêng. <a href="dang-ky.php"><strong>Đăng ký miễn phí ngay tại đây</strong></a> để vào game. Giữ kín mật khẩu; Admin không bao giờ hỏi mật khẩu của bạn.</p>
            </div>
            <div class="guide-card">
              <h3>Điều khiển cơ bản</h3>
              <ul class="clean-list">
                <li><strong>Bàn phím:</strong> Mũi tên/phím số di chuyển, phím giữa tương tác.</li>
                <li><strong>Cảm ứng:</strong> Chạm để đi, chạm đúp để tương tác.</li>
                <li><strong>PC:</strong> Chuột phải di chuyển, chuột trái chọn, click đôi tương tác.</li>
              </ul>
            </div>
            <div class="guide-card">
              <h3>Mẹo luyện tập nhanh</h3>
              <ul class="clean-list">
                <li>Đậu thần hồi HP/KI ngay; tối đa mang 10 hạt, xin thêm từ Bang.</li>
                <li>Học sách kỹ năng miễn phí tại Quy Lão Kame khi đủ tiềm năng.</li>
                <li>Đánh quái cùng Bang nhận nhiều tiềm năng hơn đánh lẻ.</li>
                <li>Vào game mỗi ngày nhận Ngọc miễn phí (nghỉ quá 3 ngày giảm sức mạnh).</li>
              </ul>
            </div>
          </div>
        </div>
      </section>
<?php
require __DIR__ . '/includes/portal_footer.php';
