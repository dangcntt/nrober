<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Trang Chủ - ' . SITE_TITLE;
$activeNav = 'home';
$showHomeBanner = true;

$topPower5 = get_top_power($pdo, 5);
$topSuper5 = get_top_super_rank($pdo, 5);

require __DIR__ . '/includes/portal_header.php';
?>
        <div class="download">
          <div class="bg-content text-center">
            <div id="columns" style="text-align:center">
              <?php if (LINK_TAI_JAVA !== ''): ?>
              <figure>
                <a href="<?= e(safe_url(LINK_TAI_JAVA)) ?>" target="_blank" rel="noopener noreferrer"><img height="35" src="images/jar.png" alt="Tải bản Java <?= e(SERVER_NAME) ?>"></a>
                <br>
                <figcaption><span style="color:rgb(209, 9, 50);"><?= e(VERSION_JAVA) ?></span> - <a href="<?= e(safe_url(LINK_TAI_JAVA)) ?>" target="_blank" rel="noopener noreferrer" title="Tải bản Java">JAD</a><br><br></figcaption>
              </figure>
              <?php endif; ?>
              <?php if (LINK_TAI_ANDROID_APK !== ''): ?>
              <figure>
                <a href="<?= e(safe_url(LINK_TAI_ANDROID_APK)) ?>" target="_blank" rel="noopener noreferrer" title="Tải Android APK"><img height="35" src="images/android.png" alt="Tải Android APK"></a>
                <figcaption><span style="color:rgb(209, 9, 50);"><?= e(VERSION_ANDROID_APK) ?></span><br><a href="gioi-thieu.php">Hướng dẫn cài</a></figcaption>
              </figure>
              <?php endif; ?>
              <?php if (LINK_TAI_ANDROID_PLAY !== ''): ?>
              <figure>
                <a href="<?= e(safe_url(LINK_TAI_ANDROID_PLAY)) ?>" target="_blank" rel="noopener noreferrer" title="Tải trên Google Play"><img height="35" src="images/play.png" alt="Google Play"></a>
                <figcaption><span style="color:rgb(209, 9, 50);"><?= e(VERSION_ANDROID_PLAY) ?></span><br><br></figcaption>
              </figure>
              <?php endif; ?>
              <?php if (LINK_TAI_PC !== ''): ?>
              <figure>
                <a href="<?= e(safe_url(LINK_TAI_PC)) ?>" target="_blank" rel="noopener noreferrer" title="Tải bản PC"><img height="35" src="images/pc.png" alt="Tải bản PC"></a>
                <figcaption><span style="color:rgb(209, 9, 50);"><?= e(VERSION_PC) ?></span><br><br></figcaption>
              </figure>
              <?php endif; ?>
              <?php if (LINK_TAI_IOS !== ''): ?>
              <figure>
                <a href="<?= e(safe_url(LINK_TAI_IOS)) ?>" target="_blank" rel="noopener noreferrer" title="Tải bản iOS"><img style="margin-bottom:0px" height="35" src="images/ip.png" alt="Tải bản iOS"></a>
                <figcaption><a href="<?= e(safe_url(LINK_TAI_IOS)) ?>" target="_blank" rel="noopener noreferrer"><?= e(VERSION_IOS) ?></a><br><br></figcaption>
              </figure>
              <?php endif; ?>
              <figure>
                <a href="<?= e(safe_url(LINK_NAP_NGOC)) ?>" target="_blank" rel="noopener noreferrer" title="Nạp Ngọc <?= e(SERVER_NAME) ?>"><img src="images/napngoc.png" height="35" alt="Nạp ngọc"></a>
                <figcaption>
                  <span style="color:rgb(209, 9, 50);"><a href="tai-khoan.php">Tài khoản</a></span><br>
                  <span style="color:rgb(209, 9, 50);"><a href="bang-xep-hang.php">Xem Top</a></span>
                </figcaption>
              </figure>
            </div>
          </div>
        </div>

        <div class="bg-content">
          <div>
            <div class="title">
              <h4>Bảng Xếp Hạng <?= e(SERVER_NAME) ?></h4>
            </div>
            <div class="content">
              <?php if (!$serverStats['db_ok']): ?>
                <div class="nro-alert nro-alert-err">Không thể kết nối cơ sở dữ liệu <code><?= e(DB_NAME) ?></code>. Vui lòng kiểm tra MySQL.</div>
              <?php else: ?>
                <p><strong>Top Sức Mạnh</strong> (dữ liệu trực tiếp từ máy chủ <?= e(SERVER_NAME) ?>):</p>
                <table class="nro-table">
                  <thead>
                    <tr>
                      <th style="width:48px;">Top</th>
                      <th>Nhân vật</th>
                      <th>Hành tinh</th>
                      <th>Sức mạnh</th>
                    </tr>
                  </thead>
                  <tbody>
                    <?php if (empty($topPower5)): ?>
                      <tr><td colspan="4">Chưa có dữ liệu nhân vật.</td></tr>
                    <?php else: ?>
                      <?php foreach ($topPower5 as $idx => $row): ?>
                        <?php $rank = $idx + 1; ?>
                        <tr>
                          <td><span class="rank-badge <?= $rank <= 3 ? 'rank-' . $rank : '' ?>">#<?= $rank ?></span></td>
                          <td><strong><?= e($row['name']) ?></strong></td>
                          <td><?= e(gender_label($row['gender'])) ?></td>
                          <td><?= e(format_power_short($row['power'])) ?> (<?= format_vn_number($row['power']) ?>)</td>
                        </tr>
                      <?php endforeach; ?>
                    <?php endif; ?>
                  </tbody>
                </table>

                <?php if (!empty($topSuper5)): ?>
                  <p style="margin-top:8px;"><strong>Top Siêu Hạng</strong>:</p>
                  <table class="nro-table">
                    <thead>
                      <tr>
                        <th style="width:48px;">Hạng</th>
                        <th>Chiến binh</th>
                        <th>Thắng / Thua</th>
                        <th>HP / SĐ</th>
                      </tr>
                    </thead>
                    <tbody>
                      <?php foreach ($topSuper5 as $sr): ?>
                        <tr>
                          <td><span class="rank-badge <?= $sr['rank'] <= 3 ? 'rank-' . $sr['rank'] : '' ?>">#<?= (int)$sr['rank'] ?></span></td>
                          <td><strong><?= e($sr['name']) ?></strong></td>
                          <td><?= (int)$sr['win'] ?> / <?= (int)$sr['lose'] ?></td>
                          <td><?= e(format_power_short($sr['hp'])) ?> / <?= e(format_power_short($sr['dame'])) ?></td>
                        </tr>
                      <?php endforeach; ?>
                    </tbody>
                  </table>
                <?php endif; ?>
              <?php endif; ?>
              <p class="text-center" style="margin-top:8px;">
                <a class="nro-btn" href="bang-xep-hang.php">Xem đầy đủ Bảng Xếp Hạng</a>
              </p>
            </div>
          </div>
        </div>

        <div class="bg-content">
          <div>
            <div class="title">
              <h4>Giới Thiệu</h4>
            </div>
            <div class="content">
              <p>Ngọc Rồng Online là Trò Chơi Trực Tuyến với cốt truyện xoay quanh bộ truyện tranh 7 viên Ngọc Rồng. Người chơi sẽ hóa thân thành một trong những anh hùng của 3 hành tinh: Trái Đất, Xayda, Namếc. Cùng luyện tập, tăng cường sức mạnh và kỹ năng. Đoàn kết cùng chiến đấu chống lại các thế lực hung ác. Cùng nhau tranh tài.<br>
                Đặc điểm nổi bật:<br>
                - Thể loại hành động, nhập vai. Trực tiếp điều khiển nhân vật hành động. Dễ chơi, dễ điều khiển nhân vật. Đồ họa sắc nét. Có phiên bản đồ họa cao cho điện thoại mạnh và phiên bản pixel cho máy cấu hình thấp.<br>
                - Cốt truyện bám sát nguyên tác. Người chơi sẽ gặp tất cả nhân vật từ Bunma, Quy lão kame, Jacky-chun, Tàu Pảy Pảy... cho đến Fide, Pic, Poc, Xên, Broly, đội Bojack.<br>
                - Đặc điểm nổi bật nhất: Tham gia đánh doanh trại độc nhãn. Tham gia đại hội võ thuật. Tham gia săn lùng ngọc rồng để mang lại điều ước cho bản thân.<br>
                - Tương thích tất cả các dòng máy trên thị trường hiện nay: Máy tính PC, Điện thoại di động Nokia Java, Android, iPhone, Windows Phone, và máy tính bảng Android, iPad.</p>
              <p class="content-p">Cơ Bản</p>
              <p class="text-center">
                <img alt="Ma phong ba" src="images/gif/gif_maphongba.gif">&nbsp;
                <img alt="Saiyain" src="images/gif/gif_gif_Saiyain.gif">&nbsp;
                <img alt="Super Kame" src="images/gif/gif_supber_kame.gif">&nbsp;
              </p>
              <p class="content-p">VIP</p>
              <p class="text-center">
                <img alt="Ma phong ba VIP" src="images/gif/gif_maphongba_VIP.gif">&nbsp;
                <img alt="Saiyain VIP" src="images/gif/gif_gif_Saiyain_VIP.gif">&nbsp;
                <img alt="Super Kame VIP" src="images/gif/gif_supber_kame_VIP.gif">&nbsp;
              </p>
              <p class="text-center">
                <a href="gioi-thieu.php">Xem thêm</a>
              </p>
            </div>
          </div>
        </div>

        <div class="bg-content">
          <div>
            <div class="title">
              <h4>Hướng Dẫn Tân Thủ</h4>
            </div>
            <div class="content">
              <p><strong>1. Đăng ký tài khoản</strong></p>
              <p>Ngọc Rồng Online sử dụng Tài Khoản riêng, không chung với bất kỳ Trò Chơi nào khác.<br>
                Bạn có thể <a href="dang-ky.php"><strong>đăng ký tài khoản miễn phí ngay trên website</strong></a> để đăng nhập vào game.<br>
                Khi đăng ký, hãy giữ kín mật khẩu và email của bạn. Admin không bao giờ hỏi mật khẩu của bạn.</p>
              <p><strong>2. Hướng dẫn điều khiển</strong></p>
              <p>Đối với máy bàn phím: Dùng phím mũi tên, phím số, để điều khiển nhân vật. Phím chọn giữa để tương tác.<br>
                Đối với máy cảm ứng: Dùng tay chạm vào màn hình cảm ứng để di chuyển. Chạm nhanh 2 lần vào 1 đối tượng để tương tác.<br>
                Đối với PC: Dùng chuột, click chuột phải để di chuyển, click chuột trái để chọn, click đôi vào đối tượng để tương tác</p>
              <p><strong>3. Một số thông tin căn bản</strong></p>
              <p>- Đậu thần dùng để tăng KI và HP ngay lập tức.<br>
                - Bạn chỉ mang theo người được 10 hạt đậu. Nếu muốn mang nhiều hơn, hãy xin từ bạn bè trong Bang.<br>
                - Tất cả các sách kỹ năng đều có thể học miễn phí tại Quy Lão Kame, khi bạn có đủ điểm tiềm năng.<br>
                - Bạn không thể bay, dùng kỹ năng, nếu hết KI.<br>
                - Tấn công quái vật cùng bạn bè trong Bang sẽ mang lại nhiều điểm tiềm năng hơn đánh một mình.<br>
                - Tập luyện với bạn bè tại khu vực thích hợp sẽ mang lại nhiều điểm tiềm năng hơn đánh quái vật.<br>
                - Khi được nâng cấp, đậu thần sẽ phục hồi nhiều HP và KI hơn.<br>
                - Vào trò chơi đều đặn mỗi ngày để nhận được Ngọc miễn phí.<br>
                - Đùi gà sẽ phục hồi 100% HP, KI. Cà chua phục hồi 100% KI. Cà rốt phục hồi 100% HP.<br>
                - Cây đậu thần kết một hạt sau một thời gian, cho dù bạn đang offline.<br>
                - Sau 3 ngày không tham gia trò chơi, bạn sẽ bị giảm sức mạnh do lười luyện tập.<br>
                - Bạn sẽ giảm thể lực khi đánh quái, nhưng sẽ tăng lại thể lực khi không đánh nữa.</p>
            </div>
          </div>
        </div>

        <div class="bg-content">
          <div>
            <div class="title">
              <h4>Bạn nên tải phiên bản nào?</h4>
            </div>
            <div class="content">
              <p>Nếu bạn dùng điện thoại Nokia cũ, có bàn phím như Nokia 6300, Nokia E72, Nokia X2, Nokia C2, Hãy tải bản JAVA</p>
              <p>Nếu bạn dùng máy cảm ứng sử dụng Android như: Samsung Galaxy Y, HTC, LG, Sky, HKPhone. Hãy tải bản Android APK hoặc Android Playstore đều được.</p>
              <p>Nếu bạn dùng điện thoại cảm ứng của NOKIA Lumia, hoặc các máy HTC chạy Windows Phone, hãy tải bản cho Windows Phone.</p>
              <p>Nếu bạn dùng máy vi tính cá nhân, laptop chạy Windows XP - Windows 7 trở lên, hãy tải bản PC.</p>
              <p>Nếu bạn dùng iPhone, iPod, iPad, hãy tải bản iPhone Appstore. Nếu bạn biết chắc rằng máy mình đã jailbreak, có cài AppSync hoặc AppstoreVN, hãy cài từ bản iPhone jailbreak để tốc độ nhanh hơn.</p>
            </div>
          </div>
        </div>
<?php
require __DIR__ . '/includes/portal_footer.php';
