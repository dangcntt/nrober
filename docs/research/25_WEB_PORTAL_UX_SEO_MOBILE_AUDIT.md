# Báo Cáo Kiểm Toán UX, Mobile / iOS Safari, Hiệu Năng, Accessibility & SEO — Cổng Web & Admin

> **Phạm vi kiểm toán (chỉ đọc):** `web/index.php`, `web/trang-chu.php`, `web/bang-xep-hang.php`, `web/gioi-thieu.php`, `web/dien-dan.php`, `web/bai-viet.php`, `web/dang-nhap.php`, `web/dang-ky.php`, `web/tai-khoan.php`, `web/matkhau/index.php`, `web/noel/index.php`, `web/noel/dua-top.php`, `web/includes/` (`portal_header.php`, `portal_footer.php`, `security.php`, `bootstrap.php`, `forum_service.php`, `events_live.php`), `web/config/config.php`, `web/.htaccess`, `web/view/static/css/` (`nro-redesign.css`, `forum-epic.css`), `web/view/static/js/nro-redesign.js`, `web/admin/` (`index.php`, `_guard.php`, `api_ops.php`, `assets/admin.css`, `assets/admin_ops.js`), `web/images/` (88 tệp ảnh), cùng các bài viết diễn đàn `#123–#125`.  
> **Ngày kiểm toán:** 25/12/2026  
> **Trạng thái:** Chỉ lập báo cáo & snippet mẫu — **chưa chỉnh sửa bất kỳ file production nào**.  
> **Tổng số phát hiện (Findings):** **48** (P0 Khẩn cấp: **7** · P1 Cao: **20** · P2 Trung bình/Cải tiến: **21**) — được tóm lược thành 7 nhóm P0 (`F-01`–`F-07`) trong Executive Summary và chi tiết hóa theo mã `M/P/S/A/U`.

---

## Tóm Tắt Điều Hành (Executive Summary)

Cổng web `Trả Thù Tuổi Thơ` có nền tảng thẩm mỹ cổ điển khá tốt (bảng màu giấy da / gỗ ấm đồng bộ, độ tương phản phần lớn đạt AA–AAA, đã có `csrf_field()`, `htmlspecialchars()`, `prefers-reduced-motion`). Tuy nhiên, kiểm toán thực tế phát hiện **7 lỗi nghiêm trọng (P0)** ảnh hưởng trực tiếp tới khả năng dùng diễn đàn, quản trị bài viết `#123–#125`, hiển thị font tiếng Việt, tốc độ tải trên 4G và bảo mật phiên:

| Mã | Mức độ | Vấn đề cốt lõi | File:Line |
|---|---|---|---|
| **F-01** | **P0** | **Chặn cứng 100% đăng bài & bình luận diễn đàn:** kiểm tra `!$rl['allowed']` nhưng `rate_limit_check()` trả `'blocked'` (`undefined` → `!null === true`) | `web/dien-dan.php:27`, `web/bai-viet.php:37`, `web/includes/security.php:487-506` |
| **F-02** | **P0** | **Google Fonts bị CSP chặn 100%:** `portal_header.php` & `admin/index.php` nạp `fonts.googleapis.com` nhưng `security.php` chỉ cho `style-src 'self' 'unsafe-inline'` và `font-src 'self' data:` | `web/includes/security.php:37-43`, `web/includes/portal_header.php:56-58`, `web/admin/index.php:17-19` |
| **F-03** | **P0** | **Logo GIF nặng 6.78 MB (`6,940,834 B`) ngay above-the-fold trên MỌI trang** → phá hủy LCP trên 4G/iOS Safari | `web/includes/portal_header.php:76`, `web/images/logo-trathutuoitho.gif` |
| **F-04** | **P0** | **Admin cắt/từ chối sửa bài `#123–#125`:** giới hạn tiêu đề `75` ký tự (`maxlength="75"`) trong khi `forum_service.php` cho `160` ký tự; `#123` (94), `#124` (96), `#125` (79) đều vượt 75 | `web/admin/assets/admin_ops.js:2060,2099`, `web/admin/api_ops.php:1740`, `web/includes/forum_service.php:196` |
| **F-05** | **P0** | **`posts.trangthai` vô hình trong Admin:** API đã trả `trangthai` nhưng bảng `renderOpsPosts()` và modal `openPostModal()` không có cột trạng thái, badge hay nút Ẩn/Hiện | `web/admin/assets/admin_ops.js:1545-1570`, `2055-2163`, `web/admin/api_ops.php:241,1753` |
| **F-06** | **P0** | **Trang `matkhau/index.php` lệch session & thiếu security headers:** gọi `session_start()` trực tiếp (dùng `PHPSESSID` thay vì `NROBEAR_SESSID`), không gọi `send_security_headers()`, không dùng `safe_url()` | `web/matkhau/index.php:5-17,148` |
| **F-07** | **P0** | **Toàn site chỉ có 1/58 thẻ `<img>` dùng `loading="lazy"`** (`forum_service.php:400`); `gioi-thieu.php` tải eagerly ~50 ảnh từ kho `web/images/screen/` (22.09 MB) | `web/gioi-thieu.php:108-286`, `web/trang-chu.php:24,187,202,216,227-238`, `web/noel/index.php:123,281-282` |

---

## 1. Kiểm Toán Mobile & iOS Safari

### 1.1 Bảng phát hiện chi tiết

| Mã | Mức độ | Phát hiện | File:Line | Tác động trên iOS / Mobile |
|---|---|---|---|---|
| **M-01** | **P1** | Thiếu `viewport-fit=cover` trong thẻ `<meta name="viewport">` | `web/includes/portal_header.php:34`, `web/admin/index.php:12`, `web/matkhau/index.php:25` | Không tận dụng toàn màn hình / khó kiểm soát notch & Dynamic Island khi quay ngang |
| **M-02** | **P1** | Thiếu `env(safe-area-inset-*)` trên `.compliance-bar`, `.nro-portal-wrap`, `.back-top`, `.fx-toast`, `.topbar` | `web/view/static/css/nro-redesign.css:80,188,1762`, `web/view/static/css/forum-epic.css:945`, `web/admin/assets/admin.css:171` | Nút `backTop` (`bottom: 18px; right: 18px`) và toast (`bottom: 24px`) có thể đè thanh Home Indicator của iPhone |
| **M-03** | **P1** | **iOS Safari tự phóng to (auto-zoom) khi chạm vào input/select/textarea** vì `font-size < 16px` | `nro-redesign.css:1621` (`14px`), `forum-epic.css:354` (`13.5px`), `forum-epic.css:423` (`14px`), `admin.css:332` (`13.5px`) | Gây lệch viewport, người dùng phải pinch-out thủ công sau khi gõ tìm kiếm/đăng nhập |
| **M-04** | **P1** | Nhiều **touch target `< 44×44px`** (chuẩn Apple HIG & WCAG 2.5.8) | `nro-redesign.css:608` (`.notice-close` `28×28px`), `:1487` (`.gallery-dot` `30×30px`), `:225` (`.snow-toggle-btn` ~`22px`), `:478` (`.btn-sm` ~`30px`), `:960` (`.seg-btn` ~`24px`), `:1292` (`.tab-bar-sub .tab-link` ~`28px`), `:1762` (`.back-top` `42×42px`) | Bấm trượt nhiều trên màn hình cảm ứng, nhất là nút đóng thông báo BQT và chấm gallery |
| **M-05** | **P1** | `.nro-table-wrap` và `.table-wrap` chỉ có `overflow-x: auto`, thiếu `-webkit-overflow-scrolling: touch`, thiếu gợi ý cuộn ngang & không `sticky` cột Hạng/Tên | `nro-redesign.css:1066-1072`, `admin.css:487`, `bang-xep-hang.php:156-419`, `noel/index.php:375-419` | Trên màn hình 375px, người dùng khó nhận biết bảng còn cột bên phải và cuộn mất tên nhân vật |
| **M-06** | **P2** | `apple-touch-icon` chỉ trỏ `128×128px` (iOS khuyến nghị `180×180px`); thiếu `manifest.webmanifest`, `theme-color`, `apple-mobile-web-app-capable`, `apple-mobile-web-app-status-bar-style` | `web/includes/portal_header.php:52-56`, `web/admin/index.php:14-15` | Khi “Thêm vào MH chính” trên iPhone bị mờ icon, không có màu thanh trạng thái |
| **M-07** | **P2** | `web/admin/index.php` ở `<=780px` đổ toàn bộ ~20 nút sidebar thành hàng `flex-wrap` chiếm hết màn hình đầu tiên | `web/admin/assets/admin.css:1532-1538` | Admin trên điện thoại phải cuộn qua ~450px menu mới thấy số liệu Live Ops |
| **M-08** | **P2** | `web/noel/assets/css/style.css` tồn tại nhưng `noel/index.php` dùng layout chung `nro-redesign.css` (không nạp `style.css` này); `.snowman-frame` cần kiểm tra touch drag trên `<input type="range">` | `web/noel/index.php:96,299`, `web/noel/assets/css/style.css:1-185` | Tài sản CSS mồ côi dễ gây nhầm khi bảo trì; thanh trượt demo Người Tuyết khó kéo trên ngón tay nếu thumb mặc định nhỏ |
| **M-09** | **P2** | `web/matkhau/index.php` thiếu `apple-touch-icon`, favicon, `theme-color` và `viewport-fit=cover` | `web/matkhau/index.php:23-28` | Trải nghiệm không đồng nhất khi mở từ trình duyệt iOS |

### 1.2 Snippet cải thiện Mobile & iOS Safari (CSP-compliant)

Thêm vào `<head>` của `web/includes/portal_header.php` (và đồng bộ cho `admin/index.php`, `matkhau/index.php`):

```html
<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
<meta name="theme-color" content="#3d1604">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
<meta name="apple-mobile-web-app-title" content="<?= e(SERVER_NAME) ?>">
<link rel="apple-touch-icon" sizes="180x180" href="<?= $assetPrefix ?>images/apple-touch-icon-180.png?v=1">
<link rel="manifest" href="<?= $assetPrefix ?>manifest.webmanifest?v=1">
```

File mới đề xuất `web/manifest.webmanifest`:

```json
{
  "name": "Chú Bé Rồng Online - Trả Thù Tuổi Thơ",
  "short_name": "NRO TTTT",
  "lang": "vi",
  "start_url": "/trang-chu.php",
  "scope": "/",
  "display": "standalone",
  "background_color": "#3d1604",
  "theme_color": "#ff5601",
  "icons": [
    { "src": "/images/favicon-128x128.png", "sizes": "128x128", "type": "image/png" },
    { "src": "/images/icon-192.png", "sizes": "192x192", "type": "image/png" },
    { "src": "/images/icon-512.png", "sizes": "512x512", "type": "image/png", "purpose": "any maskable" }
  ]
}
```

*(Lưu ý: cần xuất thêm `apple-touch-icon-180.png`, `icon-192.png`, `icon-512.png` từ `logo-trathutuoitho.png` gốc `1104×816` cắt vuông nền trong suốt hoặc `#3d1604`.)*

CSS bổ sung vào `web/view/static/css/nro-redesign.css` (cuối file, không cần inline style):

```css
/* Safe-area insets cho iPhone notch / Dynamic Island / Home Indicator */
.compliance-bar {
  padding-top: env(safe-area-inset-top);
  padding-left: env(safe-area-inset-left);
  padding-right: env(safe-area-inset-right);
}
body {
  padding-bottom: calc(34px + env(safe-area-inset-bottom));
}
.back-top {
  width: 44px;
  height: 44px;
  right: calc(16px + env(safe-area-inset-right));
  bottom: calc(16px + env(safe-area-inset-bottom));
}
.fx-toast {
  bottom: calc(24px + env(safe-area-inset-bottom));
}

/* Chống iOS Safari auto-zoom khi focus form */
@media (max-width: 780px) {
  .form-control,
  .fx-search-form input,
  .fx-field input[type="text"],
  .fx-field select,
  .fx-field textarea {
    font-size: 16px;
  }
}

/* Touch targets >= 44px trên màn hình cảm ứng */
@media (pointer: coarse) {
  .notice-close { min-width: 44px; min-height: 44px; }
  .gallery-dot { min-width: 44px; min-height: 44px; }
  .snow-toggle-btn, .seg-btn, .planet-tab, .tab-link, .btn-sm, .mobile-menu-btn {
    min-height: 44px;
    padding-left: 14px;
    padding-right: 14px;
  }
  .btn-sm { display: inline-flex; align-items: center; justify-content: center; }
}

/* Bảng cuộn ngang mượt + sticky cột Hạng trên mobile */
.nro-table-wrap {
  -webkit-overflow-scrolling: touch;
  overscroll-behavior-x: contain;
  position: relative;
}
@media (max-width: 680px) {
  .nro-table th:first-child,
  .nro-table td:first-child {
    position: sticky;
    left: 0;
    z-index: 2;
    background: var(--parchment);
    box-shadow: 2px 0 6px -4px rgba(58, 20, 0, 0.35);
  }
  .nro-table thead th:first-child {
    background: var(--wood-dark);
    z-index: 3;
  }
}
```

---

## 2. Core Web Vitals (LCP / CLS / INP) & Tối Ưu Tài Nguyên

### 2.1 Thống kê dung lượng thực tế trong `web/`

| Thư mục | Số tệp | Tổng dung lượng | Vấn đề nổi bật |
|---|---:|---:|---|
| `web/images/screen/` | 49 | **22.09 MB** | PNG chưa nén; lớn nhất `7-1.png` (`836.4 KB`, `1023×599`), `12-7.png` (`746.4 KB`), `2-3.png` (`727.4 KB`), `2-6.png` (`721.5 KB`) |
| `web/images/` (root) | 22 | **8.86 MB** | **`logo-trathutuoitho.gif` = `6,778.2 KB` (6.62 MB, `850×629`)**; `banner_maps_193_197_200.png` = `787.5 KB` (`1148×1092`); `logo-trathutuoitho.png` = `657.3 KB` (`1104×816`); `bannerNoelQ.png` = `338.9 KB` (`630×280`) |
| `web/images/gif/` | 6 | **1.59 MB** (`1,623.1 KB`) | Mỗi GIF chỉ `120×90px` nhưng nặng `259–278 KB`! (`gif_maphongba_VIP.gif` `277.8 KB`, `gif_supber_kame_VIP.gif` `277 KB`, `gif_gif_Saiyain_VIP.gif` `267.5 KB`) |
| `web/noel/assets/aistudio/` | 9 | **0.66 MB** | `image_34b0e8bd.png` (`430.2 KB`), `Small16436_320x4201.png` (`139.7 KB`) |
| `web/18-1.png` | 1 | `0.4 KB` (`16×16`) | Ổn nhưng thiếu `width="16" height="16"` |
| **Tổng ảnh kiểm toán** | **88** | **33.24 MB** | Chưa có bản WebP/AVIF nào |
| `web/external/fonts.gstatic.com/` | 10 | **122.5 KB** | Đã có sẵn font WOFF2 local (`JetBrains Mono` & `Plus Jakarta Sans`, hỗ trợ tiếng Việt!) nhưng chưa dùng! |

### 2.2 Bảng phát hiện Core Web Vitals

| Mã | Mức độ | Phát hiện | File:Line | Chỉ số CWV |
|---|---|---|---|---|
| **P-01** | **P0** | Logo `logo-trathutuoitho.gif` (`6.78 MB`) tải trên **mọi trang portal**, không có `width`/`height`, không có `fetchpriority="high"` | `web/includes/portal_header.php:76` | **LCP > 10s** trên 4G |
| **P-02** | **P0** | CSP chặn Google Fonts (`style-src 'self' 'unsafe-inline'; font-src 'self' data:`), nhưng trình duyệt vẫn tốn DNS+TCP+TLS preconnect tới `fonts.googleapis.com` & `fonts.gstatic.com` rồi báo lỗi console | `web/includes/security.php:37-43`, `portal_header.php:56-58`, `admin/index.php:17-19` | **FCP/LCP + Font Flash** |
| **P-03** | **P0** | **57/58 thẻ `<img>` thiếu `loading="lazy"`**; riêng `gioi-thieu.php` nhúng ~50 ảnh PNG (27 thẻ tĩnh + 23 slide gallery `8+7+8` ẩn bằng CSS) tải hết ngay lúc mở trang | `web/gioi-thieu.php:108-286`, `web/trang-chu.php:24,187,202,216,227-238`, `web/noel/index.php:123,281-282` | **LCP, TBT & Băng thông** |
| **P-04** | **P1** | Thiếu `width` & `height` rõ ràng trên phần lớn `<img>` (`18-1.png`, logo, icon tải game, GIF skill, ảnh `doc-img`, ảnh quà `noel/index.php`) | `portal_header.php:66,76`, `trang-chu.php:48-82,227-238`, `noel/index.php:236,331` | **CLS** (giật bố cục) |
| **P-05** | **P1** | `web/.htaccess` không có `Cache-Control`/`mod_expires` cho ảnh/CSS/JS/WOFF2 và không bật nén `mod_deflate`/Brotli | `web/.htaccess:1-18` | Tải lại chậm mọi lần chuyển trang |
| **P-06** | **P1** | Render-blocking CSS: `nro-redesign.css` (2,238 dòng, ~55 KB) và `forum-epic.css` (986 dòng) không minify, không cache-busting query `?v=` nhất quán trên `nro-redesign.css` và `admin.css`/`admin.js` | `portal_header.php:59`, `admin/index.php:20,956-958` | **FCP / Render-blocking** |
| **P-07** | **P1** | 6 GIF kỹ năng (`120×90px`) nặng `~270 KB/tệp` (`1.59 MB` tổng). Ở `dien-dan.php:85-97` tải ngay 3 GIF VIP (~`822 KB`) chỉ để trang trí hero | `web/dien-dan.php:85-97`, `web/trang-chu.php:227-238` | Chuyển GIF → **animated WebP** hoặc **MP4/WebM loop** giảm ~75–85% dung lượng |
| **P-08** | **P2** | `web/noel/index.php:281-282` tải **2 thẻ `<img>` cùng ảnh** `Small16436_320x4201.png?v2` (`139.7 KB`, query sai chuẩn `?v2` thay vì `?v=2`); `banner_maps_193_197_200.png` (`787.5 KB`, `1148×1092`) tỷ lệ gần vuông nhưng nằm trong `.doc-img` / `.fx-media-banner` | `web/noel/index.php:281-282`, `web/gioi-thieu.php:281` | Trùng request & tốn bộ nhớ GPU trên iOS cũ |
| **P-09** | **P2** | `web/view/static/js/nro-redesign.js:48-63` chèn `innerHTML` 18 thẻ `nro-flake` + animation ngay cả khi `prefers-reduced-motion` (chỉ ẩn bằng CSS `display:none`); `dien-dan.php:287-299` tạo 20 `fx-ember` có kiểm tra `matchMedia` nhưng chưa `pause` khi tab ẩn (`visibilitychange`) | `web/view/static/js/nro-redesign.js:48-63`, `web/dien-dan.php:287-299` | Hao pin/GPU nhẹ trên mobile |
| **P-10** | **P2** | `events_live.php` gọi cURL/HTTP tới `JAVA_BRIDGE_URL` timeout `1s connect + 2s total` đồng bộ trên **mỗi lượt tải** `trang-chu.php`, `gioi-thieu.php`, `noel/index.php`, `dien-dan.php` (khi Bridge offline sẽ cộng dồn độ trễ TTFB!) | `web/includes/events_live.php:814-851` | **TTFB tăng +1.0s** khi Java Bridge tắt |

### 2.3 Giải pháp tối ưu tài nguyên (mục tiêu LCP `< 2.5s` trên 4G)

1. **Chuyển đổi ảnh (không sửa logic PHP):**
   - `logo-trathutuoitho.gif` (`6.78 MB`) → **MP4/WebM `autoplay loop muted playsinline` (~180 KB)** hoặc **animated WebP (~250–400 KB)** kèm `poster="/images/logo-trathutuoitho-opt.webp"` (~45 KB, resize `width=560` thay vì `1104`).
   - 49 ảnh `web/images/screen/*.png` (`22.09 MB`) → nén `WebP quality=78, max-width=960` → dự kiến giảm còn **~2.5–3.5 MB (-85%)**.
   - 6 GIF `web/images/gif/*.gif` (`1.59 MB`) → **animated WebP** → dự kiến giảm còn **~220–300 KB (-82%)**.
   - `banner_maps_193_197_200.png` (`787.5 KB`) → WebP `quality=80` → **~110 KB**.
2. **Thẻ `<picture>` / `<img>` cho logo tại `web/includes/portal_header.php:76`:**
   ```html
   <picture>
     <source srcset="<?= $assetPrefix ?>images/logo-trathutuoitho.webp?v=3" type="image/webp">
     <img class="nro-logo-img"
          src="<?= $assetPrefix ?>images/logo-trathutuoitho.png?v=3"
          alt="<?= e(SITE_TITLE) ?>"
          width="256" height="190"
          fetchpriority="high" decoding="async">
   </picture>
   ```
   *(Lưu ý: giữ CSP-safe `img-src 'self' data: https:;` — nếu dùng `<video>` thì thêm `media-src 'self';` vào `security.php`.)*
3. **Sửa CSP font (2 phương án — chọn Phương án A khuyến nghị nhất vì 0 phụ thuộc bên ngoài & nhanh hơn):**
   - **Phương án A (Self-host — khuyến nghị):** Xóa 3 dòng Google Fonts bên ngoài ở `portal_header.php:56-58` và `admin/index.php:17-19`, dùng thẳng bộ font local đã có sẵn trong `web/external/` (đã có `unicode-range` tiếng Việt đầy đủ!). Ví dụ:
     ```html
     <link rel="stylesheet" href="<?= $assetPrefix ?>external/fonts.googleapis.com/fonts_8f68c328f2.css?v=1">
     ```
     Và cập nhật biến `--font-body: 'Plus Jakarta Sans', system-ui, -apple-system, sans-serif;` (hoặc tự host `Be Vietnam Pro` WOFF2 `vietnamese` + `latin` vào `web/external/fonts/`). **Không cần nới lỏng CSP!**
   - **Phương án B (Cho phép Google Fonts qua CSP):** Sửa `web/includes/security.php:39-41`:
     ```php
     "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; " .
     "font-src 'self' data: https://fonts.gstatic.com; " .
     ```
4. **Thêm `Cache-Control` / `mod_expires` & nén gzip vào `web/.htaccess`:**
   ```apache
   <IfModule mod_deflate.c>
       AddOutputFilterByType DEFLATE text/html text/plain text/css text/javascript application/javascript application/json image/svg+xml application/manifest+json
   </IfModule>

   <IfModule mod_expires.c>
       ExpiresActive On
       ExpiresByType image/webp "access plus 30 days"
       ExpiresByType image/png "access plus 30 days"
       ExpiresByType image/gif "access plus 30 days"
       ExpiresByType image/x-icon "access plus 30 days"
       ExpiresByType font/woff2 "access plus 1 year"
       ExpiresByType text/css "access plus 7 days"
       ExpiresByType application/javascript "access plus 7 days"
   </IfModule>

   <IfModule mod_headers.c>
       <FilesMatch "\.(webp|png|jpg|jpeg|gif|ico|woff2|svg)$">
           Header set Cache-Control "public, max-age=2592000, immutable"
       </FilesMatch>
       <FilesMatch "\.(css|js)$">
           Header set Cache-Control "public, max-age=604800"
       </FilesMatch>
   </IfModule>
   ```
5. **Tối ưu cache ngắn cho `web_events_fetch_live()`:** lưu snapshot trạng thái `bridge_online=false` trong file cache tạm `15–30s` (tránh mọi request phải chờ `1s` timeout khi Java Bridge tắt).
6. **Lazy-load `gioi-thieu.php` & slide ẩn:** gắn `loading="lazy" decoding="async"` cho mọi ảnh dưới màn hình đầu tiên, và với 20 slide gallery không active (`$i > 1`), chỉ gắn `data-src` và nạp khi người dùng bấm `Tiếp`/`Trước`.

---

## 3. SEO, Open Graph & Chia Sẻ Mạng Xã Hội (Zalo / Facebook / Discord)

### 3.1 Bảng phát hiện chi tiết

| Mã | Mức độ | Phát hiện | File:Line |
|---|---|---|---|
| **S-01** | **P1** | Thiếu hoàn toàn `robots.txt` và `sitemap.xml` tại `web/` | `web/robots.txt` (không tồn tại), `web/sitemap.xml` (không tồn tại) |
| **S-02** | **P1** | Meta OG sơ sài & **dùng chung cứng một `og:description` và `og:image`** cho mọi trang (kể cả `bai-viet.php?id=123–125`!); thiếu `og:type`, `og:site_name`, `og:locale`, `og:image:width`/`height`, `twitter:card`, `twitter:title`, `twitter:description`, `twitter:image` | `web/includes/portal_header.php:40-51` |
| **S-03** | **P1** | `og:image` hiện trỏ `logo-trathutuoitho.png` (`1104×816px`, `657 KB`, tỷ lệ `4:3` — bị cắt chữ/logo khi Zalo/Facebook/Discord hiển thị khung `1.91:1` `1200×630px`!) | `web/includes/portal_header.php:47` |
| **S-04** | **P1** | **Canonical URL loại bỏ query string** (`parse_url(..., PHP_URL_PATH)`): `bai-viet.php?id=123`, `124`, `125` và `bang-xep-hang.php?tab=super_rank` đều tự trỏ canonical về `/bai-viet.php` và `/bang-xep-hang.php` → Google **de-index toàn bộ bài viết diễn đàn!** | `web/includes/portal_header.php:44-46` |
| **S-05** | **P2** | Thiếu dữ liệu có cấu trúc **JSON-LD** (`VideoGame` + `WebSite` ở trang chủ, `Article` + `BreadcrumbList` ở `bai-viet.php`) | `web/includes/portal_header.php`, `web/trang-chu.php`, `web/bai-viet.php` |
| **S-06** | **P2** | URL bài viết dạng `bai-viet.php?id=123` không có slug thân thiện SEO (`/bai-viet/123-cam-nang-3-ban-do-moi-193-197-200`) | `web/bai-viet.php`, `web/.htaccess` |
| **S-07** | **P2** | Trang đăng nhập/đăng ký/tài khoản chưa gắn `noindex, nofollow` (chỉ có `matkhau/index.php:15,26` có) | `web/dang-nhap.php`, `web/dang-ky.php`, `web/tai-khoan.php`, `web/admin/index.php` |
| **S-08** | **P2** | Liên kết `http://` không bảo mật: `LINK_TAI_PC` (`http://dl.teamobi.com/...`), `LINK_TAI_ANDROID_APK`, và điều khoản footer `http://teamobi.com/dieukhoan.htm` | `web/config/config.php:129,132`, `web/includes/portal_footer.php:32` |
| **S-09** | **P2** | `trang-chu.php` có `<h1>` ổn, nhưng `dang-nhap.php` / `dang-ky.php` có `<h2>` trong header panel trước `<h1>` trong card; `bang-xep-hang.php` nhảy từ `<h1>` sang `<h3>` (bỏ `<h2>` ở dòng 362) | `web/dang-nhap.php:47,73`, `web/dang-ky.php:46,75`, `web/bang-xep-hang.php:111,362` |

### 3.2 Snippet SEO / Open Graph / Canonical / JSON-LD (CSP-compliant)

Trong `web/includes/portal_header.php` (cho phép từng trang ghi đè `$metaDescription`, `$ogType`, `$ogImage`, `$canonicalUrl`, `$metaRobots`, `$jsonLdData`):

```php
<?php
$__baseUrl = rtrim((string)SITE_BASE_URL, '/');
$__reqPath = (string)(parse_url((string)($_SERVER['REQUEST_URI'] ?? '/'), PHP_URL_PATH) ?: '/');
$__defaultCanonical = $__baseUrl . ($__reqPath[0] === '/' ? $__reqPath : ('/' . $__reqPath));
$__canonicalUrl = $canonicalUrl ?? $__defaultCanonical;
$__metaDesc = $metaDescription ?? ('Website chính thức Chú Bé Rồng Online - ' . SERVER_NAME . ' — Game nhập vai Dragon Ball đa nền tảng trên PC, Android, iOS.');
$__metaRobots = $metaRobots ?? 'index, follow';
$__ogType = $ogType ?? 'website';
$__ogImageUrl = $ogImage ?? ($__baseUrl . '/images/og-cover-1200x630.jpg');
?>
<meta name="description" content="<?= e($__metaDesc) ?>">
<meta name="robots" content="<?= e($__metaRobots) ?>">
<link rel="canonical" href="<?= e($__canonicalUrl) ?>">

<meta property="og:locale" content="vi_VN">
<meta property="og:type" content="<?= e($__ogType) ?>">
<meta property="og:site_name" content="<?= e(SITE_TITLE) ?>">
<meta property="og:url" content="<?= e($__canonicalUrl) ?>">
<meta property="og:title" content="<?= e($pageTitle) ?>">
<meta property="og:description" content="<?= e($__metaDesc) ?>">
<meta property="og:image" content="<?= e($__ogImageUrl) ?>">
<meta property="og:image:width" content="1200">
<meta property="og:image:height" content="630">
<meta property="og:image:alt" content="<?= e($pageTitle) ?>">

<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="<?= e($pageTitle) ?>">
<meta name="twitter:description" content="<?= e($__metaDesc) ?>">
<meta name="twitter:image" content="<?= e($__ogImageUrl) ?>">

<?php if (!empty($jsonLdData) && is_array($jsonLdData)): ?>
  <script type="application/ld+json"><?= json_encode($jsonLdData, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_HEX_TAG | JSON_HEX_AMP) ?></script>
<?php endif; ?>
```

*(Lưu ý CSP: `<script type="application/ld+json">` là dữ liệu không thực thi, hợp lệ 100% dưới mọi chính sách CSP mà không cần `'unsafe-inline'`!)*

Trong `web/bai-viet.php` (đặt trước `require portal_header.php`):

```php
$canonicalUrl = rtrim((string)SITE_BASE_URL, '/') . '/bai-viet.php?id=' . $postId;
$metaDescription = forum_excerpt((string)$post['noidung'], 155);
$ogType = 'article';
$jsonLdData = [
    '@context' => 'https://schema.org',
    '@type' => 'Article',
    'headline' => (string)$post['tieude'],
    'description' => $metaDescription,
    'author' => ['@type' => 'Person', 'name' => (string)$post['username']],
    'datePublished' => date(DATE_ATOM, strtotime((string)$post['created_at']) ?: time()),
    'mainEntityOfPage' => $canonicalUrl,
    'publisher' => ['@type' => 'Organization', 'name' => SITE_TITLE],
];
```

Trong `web/trang-chu.php`:

```php
$jsonLdData = [
    '@context' => 'https://schema.org',
    '@type' => 'VideoGame',
    'name' => SITE_TITLE,
    'alternateName' => ['NRO ' . SERVER_NAME, 'Ngọc Rồng Online'],
    'genre' => ['MMORPG', 'Action RPG'],
    'gamePlatform' => ['Windows PC', 'Android', 'iOS', 'Java'],
    'inLanguage' => 'vi',
    'url' => rtrim((string)SITE_BASE_URL, '/') . '/',
    'operatingSystem' => 'Windows, Android, iOS',
    'offers' => ['@type' => 'Offer', 'price' => '0', 'priceCurrency' => 'VND'],
];
```

**Clean Slugs cho bài `#123–#125` (tuỳ chọn nâng cấp P2):**

| ID | Tiêu đề | URL Slug đề xuất |
|---:|---|---|
| **123** | `[CẬP NHẬT LỚN] Cẩm Nang 3 Bản Đồ Mới (193 · 197 · 200)...` | `/bai-viet/123-cam-nang-3-ban-do-moi-193-197-200-4-sieu-boss` |
| **124** | `[CẬP NHẬT SPRINT 5] Dư Ảnh Option 255, Oxy Vực Băng 197...` | `/bai-viet/124-du-anh-option-255-oxy-vuc-bang-197-bt4-dts` |
| **125** | `[CẬP NHẬT SKH] Ra Mắt Set Thần Hủy Diệt (3 Hành Tinh)...` | `/bai-viet/125-ra-mat-set-than-huy-diet-va-sua-5-loi-skh` |

Quy tắc rewrite trong `web/.htaccess` (giữ tương thích ngược `bai-viet.php?id=123`!):

```apache
<IfModule mod_rewrite.c>
    RewriteEngine On
    RewriteRule ^bai-viet/([0-9]+)(?:-[a-z0-9-]+)?/?$ bai-viet.php?id=$1 [L,QSA]
</IfModule>
```

File mới `web/robots.txt`:

```text
User-agent: *
Allow: /
Disallow: /admin/
Disallow: /config/
Disallow: /includes/
Disallow: /matkhau/
Disallow: /tai-khoan.php
Disallow: /logout.php
Sitemap: https://trathutuoitho.online/sitemap.xml
```

File động `web/sitemap.xml.php` (hoặc rewrite `^sitemap\.xml$` → `sitemap.xml.php`): xuất các trang tĩnh (`trang-chu.php`, `gioi-thieu.php`, `bang-xep-hang.php`, `dien-dan.php`, `noel/index.php`, `noel/dua-top.php`) + danh sách động `SELECT id, created_at FROM posts WHERE trangthai = 0 ORDER BY id DESC` (loại trừ `web_events_hidden_forum_post_ids()`).

---

## 4. Accessibility (A11y) & Khả Năng Đọc Tiếng Việt

### 4.1 Kết quả đo tỷ lệ tương phản WCAG thực tế

| Cặp màu | Vị trí | Tỷ lệ | Xếp loại WCAG |
|---|---|---:|---|
| `#3a1400` trên `#fff6e6` | `--ink` trên giấy da (chữ chính) | **15.29:1** | ✅ AAA |
| `#6e3718` trên `#fff6e6` | `--ink-muted` trên giấy da | **8.81:1** | ✅ AAA |
| `#ffd480` trên `#3d1604` | `--gold-trim` trên thanh cảnh báo | **11.39:1** | ✅ AAA |
| `#fff8ea` trên `#924c31` | Chữ sáng trên nền gỗ | **6.02:1** | ✅ AA |
| `#a33200` trên `#fff6e6` | Link trên giấy da | **6.50:1** | ✅ AA |
| `#8a5534` trên `#fff8ea` | Thời gian bình luận forum | **5.79:1** | ✅ AA |
| `#b45309` trên `#fff6e6` | Tên đồ hiếm `bang-xep-hang.php` | **4.68:1** | ✅ AA |
| `#9e6b46` trên `#ffffff` | Placeholder `.form-control` | **4.52:1** | ⚠️ Sát ngưỡng AA |
| **`#ffffff` trên `#d94300`** | **Nút `.btn-primary` (`--cta`)** | **4.42:1** | ❌ **Hụt AA (< 4.5:1)** |
| **`#ffffff` trên `#ff5601`** | **Chữ trắng trên `--shell-orange`** | **3.19:1** | ❌ **Trượt AA chữ thường** |
| `#9aa8be` trên `#161d2b` | Admin `--ink-muted` trên card | **7.00:1** | ✅ AAA |
| `#f59e0b` trên `#161d2b` | Admin `--accent` trên card | **7.86:1** | ✅ AAA |
| `#111827` trên `#f59e0b` | Admin nút chính | **8.26:1** | ✅ AAA |
| `#64748b` trên `#161d2b` | Admin `.status-dot-sm.is-off` | **3.55:1** | ⚠️ Chỉ đạt AA-lg / UI |

### 4.2 Bảng phát hiện Accessibility & Tiếng Việt

| Mã | Mức độ | Phát hiện | File:Line |
|---|---|---|---|
| **A-01** | **P1** | **Sửa màu `--cta` từ `#d94300` → `#c23a00`** (tương phản chữ trắng tăng `4.42:1` → **`5.44:1`**, đạt AA) | `web/view/static/css/nro-redesign.css:20` |
| **A-02** | **P1** | `role="tablist"` chứa thẻ `<a>` hoặc `<button>` nhưng thiếu `role="tab"` và `aria-selected` | `web/bang-xep-hang.php:123`, `web/dang-nhap.php:76`, `web/dang-ky.php:76`, `web/noel/index.php:455` |
| **A-03** | **P1** | `outline: none` xóa focus ring mặc định mà không có `:focus-visible` rõ nét tương ứng ở form input | `web/admin/assets/admin.css:336`, `web/view/static/css/forum-epic.css:359` |
| **A-04** | **P1** | Thiếu **Skip-to-content link** (`<a class="skip-link" href="#main-content">Chuyển đến nội dung chính</a>`) và `<main id="main-content" tabindex="-1">` | `web/includes/portal_header.php:196` |
| **A-05** | **P2** | **Dấu tiếng Việt (`ằ, ắ, ệ, ồ, ử, Đ`):** do Google Fonts `Be Vietnam Pro` bị CSP chặn (xem **P-02**), Windows rơi về `Segoe UI`, macOS/iOS rơi về `SF Pro` — các tiêu đề đậm có `line-height` thấp cần kiểm tra không cắt dấu mũ trên (`Ổ`, `Ắ`, `Ệ`). Khi bật lại `Plus Jakarta Sans` local hoặc self-host `Be Vietnam Pro`, đặt `line-height >= 1.25` cho `h1–h3` | `web/includes/portal_header.php:56-58`, `web/view/static/css/forum-epic.css:143,675` |
| **A-06** | **P2** | `bai-viet.php:182` dùng `onsubmit="return confirm('...');"` inline handler (vướng nếu siết CSP bỏ `'unsafe-inline'`); nên chuyển sang `data-confirm` + `addEventListener` | `web/bai-viet.php:182` |
| **A-07** | **P2** | `<div class="fx-like-btn">` có icon emoji `🔥`/`❤️` chưa gắn `aria-hidden="true"` trên span icon & `aria-pressed` trên nút Like; `aria-live="polite"` cho thông báo lỗi form `dang-nhap.php`, `dang-ky.php`, `dien-dan.php` | `web/bai-viet.php:162-167`, `web/dang-nhap.php:82`, `web/dien-dan.php:111` |
| **A-08** | **P2** | `gallery-dot` chỉ ghi số `1..8`, thiếu `aria-label="Xem ảnh 1"` | `web/gioi-thieu.php:112,248,269` |
| **A-09** | **P2** | Các form `dang-nhap.php:91`, `dang-ky.php` dùng `autocomplete="off"` trên cả ô tên đăng nhập & mật khẩu → làm hỏng **iOS AutoFill / Keychain / Password Manager**! Nên gắn `autocomplete="username"` và `autocomplete="current-password"` / `new-password` | `web/dang-nhap.php:86,91,97` |

---

## 5. Nâng Cấp UX Diễn Đàn, Trang Chủ & Web Admin

### 5.1 Lỗi nghiệp vụ khẩn cấp trên Diễn Đàn & Admin (`#123–#125`)

| Mã | Mức độ | Phát hiện | File:Line |
|---|---|---|---|
| **U-01** | **P0** | **`rate_limit_check()` trả `['blocked'=>bool, 'remaining'=>int, 'retry_after'=>int]`**, nhưng `dien-dan.php` và `bai-viet.php` lại đọc **`$rl['allowed']`** → luôn lỗi *"Bạn đăng bài/bình luận hơi nhanh! Chờ 1 giây"* và chặn cứng 100% bài viết/bình luận mới! | `web/dien-dan.php:27`, `web/bai-viet.php:37`, `web/includes/security.php:487-506` |
| **U-02** | **P0** | **`posts.trangthai` không hiển thị & không chỉnh được trong Admin:** không có cột `Trạng thái`, không có badge `Đang hiện` (`0`) / `Đang ẩn` (`1`), không có checkbox/select trong `openPostModal()` và `UPDATE posts` ở `api_ops.php:1753` bỏ qua cột `trangthai` | `web/admin/assets/admin_ops.js:1545-1570`, `2055-2163`, `web/admin/api_ops.php:1753` |
| **U-03** | **P0** | **Lệch giới hạn tiêu đề `75` vs `160` ký tự:** mở sửa `#123` (94), `#124` (96) hoặc `#125` (79) trong Admin bị chặn lưu (`422`) hoặc bị cắt ngắn tại `maxlength="75"`! | `web/admin/assets/admin_ops.js:2060,2099`, `web/admin/api_ops.php:1740`, `web/includes/forum_service.php:196` |
| **U-04** | **P1** | `theloai` trong `openPostModal()` dùng `<input type="number">` thô thay vì `<select>` có nhãn (`0 Thảo Luận`, `1 Thông Báo`, `2 Hướng Dẫn`, `3 Sự Kiện`) | `web/admin/assets/admin_ops.js:2068-2070` |
| **U-05** | **P1** | **`forum_render_rich_content()` (Markdown audit cho `#123–#125`):** (1) **Đặt thứ tự regex sai** trong `forum_format_inline()` — nội dung bên trong `` `code` `` vẫn bị regex `*italic*` và `**bold**` xử lý lại (ví dụ `` `a * b * c` `` vỡ thành `<em>`!); (2) không hỗ trợ liên kết Markdown `[text](https://...)` & neo `#id` cho các mục `## 1.`, `## 2.`; (3) không hỗ trợ `# ` (H1) hay code block ```` ``` ````; (4) bảng pipe không bù cột thiếu khi 1 dòng lệch số dấu `\|`; (5) `forum_excerpt()` không xóa `---`/`***`, dấu `*` đơn và `[!TIP]`/`[!WARN]` đứng lẻ → thẻ bài ngoài `dien-dan.php` có thể lộ ký tự markdown | `web/includes/forum_service.php:316-352,363-541` |
| **U-06** | **P0** | **Thống nhất bảng quyền & phiên:** `web/matkhau/index.php` dùng `session_start()` riêng (`PHPSESSID` thay vì `NROBEAR_SESSID`), nên người đã đăng nhập vào `/matkhau/` sẽ **không** được nhận diện để chuyển về `/tai-khoan.php`, đồng thời thiếu `send_security_headers()` & `safe_url()`; giao diện tối (`#140f0c`) lạc tông với portal giấy da sáng (`#fff6e6`) | `web/matkhau/index.php:5-17,30-149` |
| **U-07** | **P1** | **Nút tải game thiếu nhận diện thiết bị & cảnh báo iOS:** trên `trang-chu.php`, 5 ô tải game xếp ngang nhau; người dùng iPhone/Android phải tự dò và chưa có ghi chú nhanh cách cài/tin cậy profile iOS hay Win64 | `web/trang-chu.php:40-94` |
| **U-08** | **P2** | **Admin Mobile Quick-Ops:** trên màn hình `<=780px`, sidebar đổ dọc 20 nút chiếm hết viewport; nên gom thành thanh tab ngang/drawer hamburger + 4 thẻ thao tác nhanh đầu trang (`Reload Shop`, `Gửi Thông Báo`, `Dọn RAM`, `Bảo Trì 30s`) | `web/admin/index.php:23-128,150-245`, `web/admin/assets/admin.css:1532-1538` |
| **U-09** | **P2** | **`web/includes/security.php` CSP & HSTS:** đang bật `'unsafe-inline' 'unsafe-eval'` trên `script-src` và chưa gửi `Strict-Transport-Security` khi `is_https_request()` là `true`; `web/admin/index.php` cũng có inline script `window.NRO_ADMIN = ...` (khuyên dùng nonce hoặc `<meta name="nro-admin">` JSON không thực thi) | `web/includes/security.php:27-44`, `web/admin/index.php:949-955` |
| **U-10** | **P2** | **Nhất quán Light/Dark theme:** Portal công khai dùng tone ấm sáng (`#fff6e6`/`#924c31`), nhưng `matkhau/index.php`, màn lỗi `429` (`security.php:375`) và lỗi `403` (`admin/_guard.php:23`) dùng nền tối `#0f141e`/`#140f0c`. Nên thống nhất `matkhau/` theo `portal_header.php` để người chơi không tưởng trang giả mạo! | `web/matkhau/index.php`, `web/includes/security.php:375`, `web/admin/_guard.php:23` |
| **U-11** | **P2** | `admin_ops.js:2150` gộp `like / comments_count` không chú thích & không có link bấm mở trực tiếp `../bai-viet.php?id=<id>` để Admin kiểm tra bài `#123–#125` sau khi lưu | `web/admin/assets/admin_ops.js:2143-2160` |

### 5.2 Snippet sửa lỗi P0 & nâng cấp UX (CSP-compliant)

#### A. Sửa lỗi chặn đăng bài & bình luận (`web/dien-dan.php:27` & `web/bai-viet.php:37`)

```php
// TRƯỚC (SAI — key 'allowed' không tồn tại!):
if (!$rl['allowed']) {

// SAU (ĐÚNG — khớp security.php:487-506):
if (!empty($rl['blocked'])) {
```

#### B. Sửa `posts.trangthai` + giới hạn tiêu đề `160` + chọn `theloai` trong Admin

`web/admin/api_ops.php:1740` & `:1753`:

```php
$trangthai = isset($in['trangthai']) ? ((int)$in['trangthai'] === 1 ? 1 : 0) : 0;
if ($title === '' || admin_ops_strlen($title) > 160) {
    admin_json_response(['ok' => false, 'message' => 'Tiêu đề bài viết phải từ 1–160 ký tự.'], 422);
}
// UPDATE:
$up = $pdo->prepare('UPDATE posts SET tieude = ?, noidung = ?, username = ?, ghimbai = ?, theloai = ?, image = ?, trangthai = ? WHERE id = ?');
$up->execute([$title, $body, $author, $pin, $theloai, $image, $trangthai, $id]);
```

`web/admin/assets/admin_ops.js` (trong `renderOpsPosts` & `openPostModal`):

```javascript
// Trong bảng opsPosts: thêm cột Trạng thái (0=Đang hiện, 1=Đang ẩn) + link xem bài
var isHidden = Number(p.trangthai) === 1;
var statusBadge = isHidden
  ? '<span class="badge badge-err">Đang ẩn</span>'
  : '<span class="badge badge-ok">Hiển thị</span>';
var catNames = { 0: 'Thảo Luận', 1: 'Thông Báo', 2: 'Hướng Dẫn', 3: 'Sự Kiện' };
// ...trong ô Tiêu đề:
+ statusBadge + ' '
+ '<a href="../bai-viet.php?id=' + encodeURIComponent(p.id) + '" target="_blank" rel="noopener"><strong>' + esc(p.tieude || '') + '</strong></a>'
// Trong openPostModal: đổi maxlength="75" -> maxlength="160" & validate title.length > 160
// Thay <input type="number" id="opsPostType"> bằng:
+ '<select id="opsPostType" class="select">'
+ '  <option value="1">Thông Báo &amp; Cập Nhật</option>'
+ '  <option value="2">Hướng Dẫn &amp; Boss</option>'
+ '  <option value="3">Sự Kiện Live</option>'
+ '  <option value="0">Thảo Luận Cộng Đồng</option>'
+ '</select>'
// Thêm select Trạng thái hiển thị:
+ '<select id="opsPostStatus" class="select">'
+ '  <option value="0">0 — Hiển thị công khai</option>'
+ '  <option value="1">1 — Đang ẩn khỏi diễn đàn</option>'
+ '</select>'
```

#### C. Sửa lỗi Markdown inline & link trong `web/includes/forum_service.php`

```php
function forum_format_inline(string $escaped): string
{
    // 1) Tách token `code` ra placeholder trước để không bị bold/italic phá bên trong
    $codeTokens = [];
    $escaped = preg_replace_callback('/`([^`\n]+)`/', static function (array $m) use (&$codeTokens): string {
        $key = "\x00CODE" . count($codeTokens) . "\x00";
        $codeTokens[$key] = '<code class="fx-code" data-copy="' . $m[1] . '" title="Bấm để sao chép">' . $m[1] . '</code>';
        return $key;
    }, $escaped);

    // 2) Hỗ trợ link Markdown an toàn [label](https://...) hoặc /...
    $escaped = preg_replace_callback('/\[([^\]]+)\]\((https?:\/\/[^\s)]+|\/[^\s)]+)\)/i', static function (array $m): string {
        $url = safe_url(html_entity_decode($m[2], ENT_QUOTES, 'UTF-8'), '#');
        return '<a class="fx-link" href="' . e($url) . '" rel="noopener noreferrer">' . $m[1] . '</a>';
    }, $escaped);

    // 3) Bold & italic bên ngoài code
    $escaped = preg_replace('/\*\*([^*\n]+)\*\*/', '<strong class="fx-strong">$1</strong>', $escaped);
    $escaped = preg_replace('/(?<!\*)\*([^*\n]+)\*(?!\*)/', '<em class="fx-em">$1</em>', $escaped);

    // 4) Trả lại token code
    return strtr($escaped, $codeTokens);
}
```

#### D. Sửa `web/matkhau/index.php` dùng chung `bootstrap.php` (đồng bộ session + CSP + theme)

```php
<?php
define('NO_CACHE_PAGE', true);
require_once dirname(__DIR__) . '/includes/bootstrap.php';

if ($currentUser) {
    header('Location: ../tai-khoan.php');
    exit;
}

$pageTitle = 'Khôi phục mật khẩu - ' . SITE_TITLE;
$activeNav = 'home';
$assetPrefix = '../';
$metaRobots = 'noindex, nofollow';
require dirname(__DIR__) . '/includes/portal_header.php';
// ... dùng safe_url($link['url']) cho toàn bộ liên kết cộng đồng
```

#### E. Quick-Download Switcher Card tự chọn OS (`iOS / Android / Win64`) trên `trang-chu.php`

Thêm 1 block nhận diện UA phía client (CSP-compliant, đặt trong `nro-redesign.js`, không dùng inline script):

```html
<div class="dl-recommended" id="dlRecommended" data-default-os="pc">
  <span class="dl-rec-label">Đề xuất cho thiết bị của bạn:</span>
  <div class="dl-rec-tabs" role="tablist" aria-label="Chọn nền tảng tải game">
    <button type="button" class="dl-rec-tab" role="tab" aria-selected="false" data-os="ios">iOS</button>
    <button type="button" class="dl-rec-tab" role="tab" aria-selected="false" data-os="android">Android</button>
    <button type="button" class="dl-rec-tab is-active" role="tab" aria-selected="true" data-os="pc">Win64 / PC</button>
  </div>
</div>
```

```javascript
// Trong nro-redesign.js (CSP-safe, không eval/inline):
(function () {
  var box = document.getElementById('dlRecommended');
  if (!box) return;
  var ua = navigator.userAgent || '';
  var os = /iPhone|iPad|iPod/i.test(ua) ? 'ios' : (/Android/i.test(ua) ? 'android' : 'pc');
  var tabs = box.querySelectorAll('[data-os]');
  var tiles = document.querySelectorAll('.dl-grid .dl-tile');
  function pick(target) {
    tabs.forEach(function (t) {
      var on = t.getAttribute('data-os') === target;
      t.classList.toggle('is-active', on);
      t.setAttribute('aria-selected', on ? 'true' : 'false');
    });
    tiles.forEach(function (tile) {
      var href = (tile.getAttribute('alt') || tile.textContent || '').toLowerCase();
      var match = (target === 'ios' && href.indexOf('ios') !== -1)
        || (target === 'android' && href.indexOf('android') !== -1)
        || (target === 'pc' && href.indexOf('pc') !== -1);
      tile.classList.toggle('is-recommended', match);
    });
  }
  tabs.forEach(function (t) { t.addEventListener('click', function () { pick(t.getAttribute('data-os')); }); });
  pick(os);
})();
```

#### F. Bổ sung HSTS & lộ trình siết CSP trong `web/includes/security.php:27-44`

```php
if (is_https_request()) {
    header('Strict-Transport-Security: max-age=31536000; includeSubDomains');
}
// Sau khi tách inline <script> ở dien-dan.php, bai-viet.php, noel/index.php, admin/index.php
// sang file .js tĩnh và đổi window.NRO_ADMIN sang <script type="application/json" id="nroAdminCfg">:
// "script-src 'self'; " .
// "style-src 'self' 'unsafe-inline'; " . // giai đoạn tiếp theo dùng nonce
// "font-src 'self' data:; " .
// "media-src 'self'; " . // nếu đổi logo GIF sang MP4/WebM
```

---

## 6. Lộ Trình Triển Khai Ưu Tiên (P0 → P2)

| Đợt | Thời gian ước tính | Hạng mục | File liên quan | KPI kỳ vọng |
|---|---|---|---|---|
| **P0 — Hotfix ngay** | 1–2 giờ | `F-01` sửa `!$rl['allowed']` → `!empty($rl['blocked'])`; `F-04`/`F-05` nâng max title `160` + badge/select `trangthai` trong Admin; `F-06` chuyển `matkhau/index.php` sang `bootstrap.php`; `F-02` tự host font local có sẵn (bỏ chặn CSP) | `dien-dan.php`, `bai-viet.php`, `admin/api_ops.php`, `admin/assets/admin_ops.js`, `matkhau/index.php`, `portal_header.php`, `admin/index.php` | Diễn đàn đăng bài/BL hoạt động 100%, sửa `#123–#125` không cắt, 0 lỗi CSP console |
| **P1 — Hiệu năng & Mobile** | 1 ngày | `F-03` đổi logo `6.78 MB` GIF → WebP/MP4; `F-07` nén `screen/` + `gif/` sang WebP & gắn `loading="lazy"` + `width`/`height`; `.htaccess` caching + gzip; `viewport-fit=cover` + safe-area + `font-size: 16px` mobile + touch targets `>=44px`; sửa canonical query string & `og:image` `1200×630`; tạo `robots.txt` & `sitemap.xml.php`; nâng `--cta` lên `#c23a00` | `web/images/`, `web/.htaccess`, `portal_header.php`, `nro-redesign.css`, `forum-epic.css`, `admin.css`, `gioi-thieu.php`, `trang-chu.php`, `noel/index.php`, `bai-viet.php` | LCP 4G giảm từ `>10s` xuống `<2.5s`; dung lượng `web/images/` giảm `>80%`; 0 auto-zoom iOS |
| **P2 — Hoàn thiện UX/SEO** | 1–2 ngày | JSON-LD `VideoGame`/`Article`, clean slug `/bai-viet/123-...`, PWA `manifest.webmanifest` + icon `180/192/512`, `dlRecommended` OS switcher, Admin mobile collapsible sidebar + Quick-Ops cards, sửa Markdown parser `forum_format_inline`, siết CSP bỏ `'unsafe-eval'` & inline JS | `forum_service.php`, `nro-redesign.js`, `admin/index.php`, `security.php`, `config/config.php`, `portal_footer.php`, `manifest.webmanifest` | Lighthouse Mobile: Perf `≥85`, A11y `≥95`, SEO `≥95` |

---

## 7. Checklist Kiểm Chứng Sau Triển Khai

- [ ] Mở DevTools Console trên `trang-chu.php`, `bai-viet.php?id=123`, `admin/index.php` → **0 lỗi CSP**, font tiếng Việt `Plus Jakarta Sans` / `Be Vietnam Pro` hiển thị đúng dấu.
- [ ] Đăng nhập tài khoản thường → tạo 1 bài viết & 1 bình luận trên `dien-dan.php` / `bai-viet.php` thành công, gửi liên tiếp lần 6 bị chặn đúng bởi `rate_limit_check()['blocked']`.
- [ ] Mở Admin → tab Bài Viết → kiểm tra cột `Trạng thái` hiển thị đúng badge `Hiển thị`/`Đang ẩn` cho bài `#123–#125`, sửa lưu `#124` (96 ký tự) không bị cắt tiêu đề.
- [ ] Kiểm tra trên iPhone (Safari thật / DevTools 390×844): không auto-zoom khi chạm ô đăng nhập/tìm kiếm, `backTop` & `fx-toast` không đè thanh Home Indicator, bảng `bang-xep-hang.php` giữ cột Hạng `sticky`.
- [ ] Chia sẻ link `https://trathutuoitho.online/bai-viet.php?id=123` lên Zalo / Facebook Debugger / Discord → hiện đúng tiêu đề bài `#123`, mô tả riêng và ảnh `1200×630` không bị cắt.
- [ ] Chạy Lighthouse Mobile (throttled 4G) trên `trang-chu.php` và `gioi-thieu.php`: LCP `< 2.5s`, CLS `< 0.1`, tổng dung lượng ảnh tải lần đầu `< 1.2 MB`.
- [ ] Kiểm tra header `Cache-Control`, `Strict-Transport-Security` (trên HTTPS), `robots.txt` và `sitemap.xml` trả HTTP `200`.
