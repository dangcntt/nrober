<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Công Cụ Tính Toán & Tra Cứu - ' . SITE_TITLE;
$activeNav = 'tools';
$showHomeBanner = false;
$metaDescription = 'Trung tâm công cụ tính toán và tra cứu cơ chế ' . SERVER_NAME . ': Đập đồ & Pha Lê Hóa, Dự toán Bông Tai Porata BT1–BT4, Tra cứu Nhiệm vụ chính 0–35 & Boss Map, Mô phỏng Giáp Tập Luyện Cấp 1–6, Set Kích Hoạt (SKH 5/5) & Hào Quang 3 Lớp, Chuyển Sinh CS1–CS5 & Đệ Tử Tiến Hóa 2.0, Cân bằng Rơi Đồ 1/15 ngày, Cổng GHSM & Boss HP.';

$extraHeadHtml = <<<'HTML'
<style>
  .calc-shell {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }

  .calc-hero {
    background: linear-gradient(135deg, #fff6e6 0%, #ffebd0 100%);
    border: 1.5px solid #d9a773;
    border-radius: 14px;
    padding: 18px 20px;
    color: var(--ink);
  }

  .calc-hero-top {
    display: flex;
    flex-wrap: wrap;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .calc-hero h1 {
    font-size: clamp(20px, 3vw, 26px);
    color: var(--wood-dark);
    margin-bottom: 6px;
  }

  .calc-hero p {
    font-size: 14px;
    line-height: 1.55;
    color: var(--ink-muted);
    max-width: 720px;
  }

  .calc-hero-links {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .calc-tabs {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 175px), 1fr));
    gap: 8px;
  }

  .calc-tab-btn {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
    padding: 11px 14px;
    border-radius: 10px;
    border: 1.5px solid #cfa070;
    background: #fff4df;
    color: var(--ink);
    font-family: var(--font-body);
    text-align: left;
    cursor: pointer;
    min-height: 54px;
    transition: background 0.15s ease, border-color 0.15s ease, color 0.15s ease;
  }

  .calc-tab-btn strong {
    font-family: var(--font-display);
    font-size: 14px;
    font-weight: 800;
    line-height: 1.25;
  }

  .calc-tab-btn span {
    font-size: 12px;
    color: var(--ink-muted);
    line-height: 1.3;
  }

  .calc-tab-btn:hover {
    background: #ffe9c4;
    border-color: var(--wood-border);
  }

  .calc-tab-btn[aria-selected="true"] {
    background: var(--wood-dark);
    border-color: var(--wood-dark);
    color: #fff8ea;
  }

  .calc-tab-btn[aria-selected="true"] span {
    color: #f4d8b3;
  }

  .calc-panel {
    display: none;
  }

  .calc-panel.is-active {
    display: block;
  }

  .calc-grid-2 {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr));
    gap: 14px;
  }

  .calc-form-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 190px), 1fr));
    gap: 12px;
    margin-bottom: 14px;
  }

  .calc-field {
    display: flex;
    flex-direction: column;
    gap: 5px;
    min-width: 0;
  }

  .calc-field label {
    font-size: 12.5px;
    font-weight: 700;
    color: var(--wood-dark);
  }

  .calc-field small {
    font-size: 11.5px;
    color: var(--ink-muted);
  }

  .calc-field .form-control {
    min-height: 40px;
    background: #fffdf8;
    border: 1.5px solid #cfa070;
    color: var(--ink);
    border-radius: 8px;
    padding: 8px 10px;
    font-family: var(--font-body);
    font-size: 14px;
    width: 100%;
  }

  .calc-seg {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 14px;
  }

  .calc-seg-btn {
    padding: 8px 13px;
    min-height: 38px;
    border-radius: 999px;
    border: 1.5px solid #cfa070;
    background: #fffaf0;
    color: var(--ink);
    font-family: var(--font-body);
    font-size: 13px;
    font-weight: 700;
    cursor: pointer;
    transition: background 0.15s ease, border-color 0.15s ease, color 0.15s ease;
  }

  .calc-seg-btn:hover {
    background: #ffefd4;
  }

  .calc-seg-btn.is-active {
    background: var(--wood-mid);
    border-color: var(--wood-dark);
    color: #fff8ea;
  }

  .calc-check {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    font-weight: 600;
    color: var(--ink);
    cursor: pointer;
    padding: 8px 0;
  }

  .calc-check input[type="checkbox"] {
    width: 17px;
    height: 17px;
    accent-color: var(--wood-mid);
    flex-shrink: 0;
  }

  .calc-metrics {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 170px), 1fr));
    gap: 10px;
    margin-bottom: 14px;
  }

  .calc-metric {
    background: #fffaf0;
    border: 1px solid #e3c299;
    border-radius: 10px;
    padding: 12px 13px;
    min-width: 0;
  }

  .calc-metric.is-accent {
    background: rgba(180, 83, 9, 0.08);
    border-color: #d4a36a;
  }

  .calc-metric-label {
    font-size: 11.5px;
    font-weight: 700;
    color: var(--ink-muted);
    margin-bottom: 4px;
  }

  .calc-metric-val {
    font-family: var(--font-num);
    font-size: clamp(17px, 2.4vw, 21px);
    font-weight: 700;
    color: var(--wood-dark);
    line-height: 1.2;
    word-break: break-word;
  }

  .calc-metric.is-accent .calc-metric-val {
    color: #92400e;
  }

  .calc-metric-sub {
    font-size: 11.5px;
    color: var(--ink-muted);
    margin-top: 3px;
    line-height: 1.35;
  }

  .calc-note {
    background: #fdf4e4;
    border-left: 3.5px solid #b45309;
    border-radius: 0 8px 8px 0;
    padding: 11px 14px;
    font-size: 13px;
    line-height: 1.55;
    color: var(--ink);
    margin-top: 12px;
  }

  .calc-note strong {
    color: var(--wood-dark);
  }

  .calc-note-ok {
    background: #f0f8f4;
    border-left-color: #047857;
  }

  .calc-subhead {
    font-family: var(--font-display);
    font-size: 15px;
    font-weight: 800;
    color: var(--wood-dark);
    margin: 16px 0 8px;
  }

  .calc-row-hl td {
    background: rgba(180, 83, 9, 0.08) !important;
    font-weight: 600;
  }

  .calc-em {
    color: #92400e;
    font-weight: 700;
  }

  .calc-good {
    color: #065f46;
    font-weight: 700;
  }

  .calc-warn {
    color: #991b1b;
    font-weight: 700;
  }

  .calc-tag {
    display: inline-block;
    padding: 2px 8px;
    border-radius: 999px;
    background: rgba(146, 76, 49, 0.11);
    color: #6e3718;
    font-size: 11.5px;
    font-weight: 700;
    line-height: 1.45;
  }

  .calc-tag.is-bt4 {
    background: rgba(180, 83, 9, 0.14);
    color: #92400e;
  }

  .calc-search-bar {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    align-items: center;
    margin-bottom: 10px;
  }

  .calc-search-bar .form-control {
    flex: 1 1 240px;
    min-height: 42px;
    background: #fffdf8;
    border: 1.5px solid #cfa070;
    border-radius: 8px;
    padding: 8px 12px;
    color: var(--ink);
    font-size: 14px;
  }

  .calc-count {
    font-size: 12.5px;
    font-weight: 700;
    color: var(--ink-muted);
    white-space: nowrap;
  }

  .calc-list {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr));
    gap: 10px;
    margin-top: 12px;
  }

  .calc-entry {
    background: #fffaf0;
    border: 1px solid #e3c299;
    border-radius: 10px;
    padding: 12px 14px;
    display: flex;
    flex-direction: column;
    gap: 6px;
    min-width: 0;
  }

  .calc-entry-head {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    justify-content: space-between;
    gap: 6px;
  }

  .calc-entry-title {
    font-family: var(--font-display);
    font-size: 14.5px;
    font-weight: 800;
    color: var(--wood-dark);
  }

  .calc-entry-meta {
    font-size: 12.5px;
    color: var(--ink-muted);
    line-height: 1.45;
  }

  .calc-entry-meta strong {
    color: var(--ink);
  }

  .calc-entry-foot {
    margin-top: auto;
    padding-top: 4px;
    font-size: 12px;
    color: var(--ink-muted);
    display: flex;
    flex-wrap: wrap;
    justify-content: space-between;
    gap: 6px;
  }

  .calc-armor-toggle {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(min(100%, 190px), 1fr));
    gap: 8px;
    margin-bottom: 14px;
  }

  .calc-state-btn {
    padding: 11px 14px;
    border-radius: 10px;
    border: 1.5px solid #cfa070;
    background: #fffaf0;
    color: var(--ink);
    font-family: var(--font-body);
    font-size: 13.5px;
    font-weight: 700;
    cursor: pointer;
    text-align: center;
    min-height: 44px;
  }

  .calc-state-btn.is-active {
    background: var(--wood-mid);
    border-color: var(--wood-dark);
    color: #fff8ea;
  }

  .calc-bar-track {
    width: 100%;
    height: 10px;
    border-radius: 999px;
    background: #eedcc4;
    overflow: hidden;
    margin-top: 6px;
  }

  .calc-bar-fill {
    height: 100%;
    border-radius: 999px;
    background: #b45309;
    transition: width 0.2s ease;
  }

  .calc-divider {
    height: 1px;
    background: #e5caa8;
    margin: 18px 0;
  }

  .calc-empty {
    background: #fffaf0;
    border: 1px dashed #cfa070;
    border-radius: 10px;
    padding: 22px 16px;
    text-align: center;
    color: var(--ink-muted);
    font-size: 13.5px;
  }

  .calc-range {
    width: 100%;
    accent-color: var(--wood-mid);
  }

  .calc-inline-link {
    font-weight: 700;
    color: #92400e;
    text-decoration: underline;
    text-underline-offset: 2px;
  }

  .calc-inline-link:hover {
    color: var(--wood-dark);
  }

  .calc-aura-layers {
    display: flex;
    flex-wrap: wrap;
    gap: 5px;
    align-items: center;
  }

  .calc-aura-chip {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 2px 8px;
    border-radius: 999px;
    background: #fff4df;
    border: 1px solid #d9b080;
    font-size: 11.5px;
    font-weight: 700;
    color: var(--wood-dark);
    white-space: nowrap;
  }

  .calc-aura-swatch {
    width: 9px;
    height: 9px;
    border-radius: 50%;
    flex-shrink: 0;
    border: 1px solid rgba(0, 0, 0, 0.16);
  }

  .calc-cmd-pill {
    display: inline-block;
    padding: 1px 7px;
    border-radius: 6px;
    background: #f3e4cc;
    border: 1px solid #d4ad7d;
    color: var(--wood-dark);
    font-weight: 700;
    font-size: 12.5px;
    line-height: 1.45;
  }

  .calc-perk-list {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 8px;
  }

  .calc-perk {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    padding: 3px 9px;
    border-radius: 999px;
    background: #eef7f1;
    border: 1px solid #b6dac3;
    color: #065f46;
    font-size: 12px;
    font-weight: 700;
  }

  .calc-perk.is-locked {
    background: #f7efe2;
    border-color: #dec8a8;
    color: var(--ink-muted);
    font-weight: 600;
  }

  .calc-badge-gold {
    display: inline-block;
    padding: 2px 8px;
    border-radius: 999px;
    background: rgba(180, 83, 9, 0.14);
    color: #92400e;
    font-size: 11.5px;
    font-weight: 700;
  }

  @media (max-width: 520px) {
    .calc-hero {
      padding: 14px;
    }

    .calc-tab-btn {
      padding: 10px 12px;
    }

    .calc-metric {
      padding: 10px 11px;
    }
  }
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
<div class="calc-shell">
  <section class="calc-hero" aria-label="Giới thiệu công cụ">
    <div class="calc-hero-top">
      <div>
        <h1>Công Cụ Tính Toán &amp; Tra Cứu <?= e(SERVER_NAME) ?></h1>
        <p>Tập hợp 7 công cụ tương tác chạy trực tiếp trên trình duyệt — số liệu được đối chiếu trực tiếp từ mã nguồn máy chủ (đã cập nhật đầy đủ các bản vá Đập Đồ, Lỗ 8–9, Porata BT4, SKH 5/5, Chuyển Sinh CS1–CS5, Đệ Tử 2.0, Chuỗi Nhiệm Vụ 0–35, Rơi Đồ 1/15 ngày, Cổng GHSM &amp; Boss HP).</p>
      </div>
      <div class="calc-hero-links">
        <a class="btn btn-sm btn-outline" href="bai-viet.php?id=136">Cẩm nang 35 NV</a>
        <a class="btn btn-sm btn-outline" href="bai-viet.php?id=137">Bách khoa Boss</a>
        <a class="btn btn-sm btn-outline" href="bai-viet.php?id=138">Bí kíp Đập Đồ</a>
        <a class="btn btn-sm btn-outline" href="bai-viet.php?id=139">Porata BT1–BT4</a>
        <a class="btn btn-sm btn-outline" href="bai-viet.php?id=134">Chuyển Sinh &amp; Đệ 2.0</a>
      </div>
    </div>
  </section>

  <div class="calc-tabs" role="tablist" aria-label="Chọn công cụ">
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-enhance" aria-controls="panel-enhance" aria-selected="true" data-tab="enhance">
      <strong>1. Đập Đồ &amp; Pha Lê Hóa</strong>
      <span>PLH 1–9 sao, +0→+10 Pity, Lỗ 8–9</span>
    </button>
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-porata" aria-controls="panel-porata" aria-selected="false" data-tab="porata">
      <strong>2. Dự Toán Bông Tai Porata</strong>
      <span>Nâng cấp BT1→BT4 &amp; roll chỉ số</span>
    </button>
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-lookup" aria-controls="panel-lookup" aria-selected="false" data-tab="lookup">
      <strong>3. Tra Cứu NV (0–35) &amp; Boss</strong>
      <span>Lọc nhanh map, HP, hào quang, drop</span>
    </button>
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-armor" aria-controls="panel-armor" aria-selected="false" data-tab="armor">
      <strong>4. Giáp Tập Luyện (Cấp 1–6)</strong>
      <span>Mô phỏng mặc/cất &amp; ghép Giáp C6</span>
    </button>
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-skh" aria-controls="panel-skh" aria-selected="false" data-tab="skh">
      <strong>5. SKH 5/5 &amp; Hào Quang 3 Lớp</strong>
      <span>Hiệu ứng chuẩn &amp; bộ #285–#314</span>
    </button>
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-rebirth" aria-controls="panel-rebirth" aria-selected="false" data-tab="rebirth">
      <strong>6. Chuyển Sinh &amp; Đệ Tử 2.0</strong>
      <span>CS1–CS5, T1–T3 &amp; Duyên Phận</span>
    </button>
    <button type="button" class="calc-tab-btn" role="tab" id="tab-btn-balance" aria-controls="panel-balance" aria-selected="false" data-tab="balance">
      <strong>7. Rơi Đồ &amp; GHSM</strong>
      <span>May Mắn 15 ngày, cổng đồ &amp; Boss HP</span>
    </button>
  </div>

  <!-- TAB 1: ENHANCE & PHA LE HOA -->
  <section class="nro-panel calc-panel is-active" role="tabpanel" id="panel-enhance" aria-labelledby="tab-btn-enhance">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Máy Tính Đập Đồ &amp; Pha Lê Hóa</h2>
      <a class="nro-panel-link" href="bai-viet.php?id=138">Xem Cẩm nang Đập Đồ</a>
    </div>
    <div class="nro-panel-body">
      <div class="calc-seg" role="group" aria-label="Chế độ tính toán">
        <button type="button" class="calc-seg-btn is-active" data-enh-mode="plh-normal">Pha Lê Hóa Thường (1–9 sao)</button>
        <button type="button" class="calc-seg-btn" data-enh-mode="plh-batch">PLH Nhanh (1–7 sao)</button>
        <button type="button" class="calc-seg-btn" data-enh-mode="upgrade">Nâng Cấp (+0 → +10 Hard Pity)</button>
        <button type="button" class="calc-seg-btn" data-enh-mode="hole">Cường Hóa Lỗ 8–9 (50% thật)</button>
      </div>

      <div class="calc-form-grid" id="enhFormGrid">
        <div class="calc-field">
          <label for="enhFrom">Cấp hiện tại</label>
          <select id="enhFrom" class="form-control"></select>
        </div>
        <div class="calc-field">
          <label for="enhTo">Cấp mục tiêu</label>
          <select id="enhTo" class="form-control"></select>
        </div>
        <div class="calc-field" id="enhExtraField">
          <label for="enhExtraInfo">Lưu ý bảo hiểm / nguyên liệu</label>
          <div id="enhExtraInfo" style="font-size:13px;color:var(--ink-muted);padding-top:9px;line-height:1.4;">Chọn mốc để xem chi tiết.</div>
        </div>
      </div>

      <div id="enhMetrics" class="calc-metrics"></div>

      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Bảng chi tiết từng mốc đập đồ">
          <thead id="enhTableHead"></thead>
          <tbody id="enhTableBody"></tbody>
        </table>
      </div>

      <div id="enhNote" class="calc-note"></div>

      <h3 class="calc-subhead">So sánh nhanh: Pha Lê Hóa Thường vs PLH Nhanh (Bà Hạt Mít — Đảo Kame)</h3>
      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="So sánh tỉ lệ Pha Lê Hóa thường và nhanh">
          <thead>
            <tr>
              <th>Mốc sao</th>
              <th class="col-num">PLH Thường</th>
              <th class="col-num">PLH Nhanh</th>
              <th class="col-num">Vàng / lần</th>
              <th class="col-num">Ngọc / lần</th>
              <th>Ghi chú</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>0 → 1 sao</td>
              <td class="col-num">50%</td>
              <td class="col-num">50%</td>
              <td class="col-num">5M</td>
              <td class="col-num">1</td>
              <td>Tỉ lệ bằng nhau</td>
            </tr>
            <tr>
              <td>1 → 2 sao</td>
              <td class="col-num">20%</td>
              <td class="col-num">20%</td>
              <td class="col-num">10M</td>
              <td class="col-num">2</td>
              <td>Tỉ lệ bằng nhau</td>
            </tr>
            <tr>
              <td>2 → 3 sao</td>
              <td class="col-num">10%</td>
              <td class="col-num">10%</td>
              <td class="col-num">20M</td>
              <td class="col-num">3</td>
              <td>Tỉ lệ bằng nhau</td>
            </tr>
            <tr>
              <td>3 → 4 sao</td>
              <td class="col-num">5%</td>
              <td class="col-num">5%</td>
              <td class="col-num">40M</td>
              <td class="col-num">4</td>
              <td>Tỉ lệ bằng nhau</td>
            </tr>
            <tr class="calc-row-hl">
              <td>4 → 5 sao</td>
              <td class="col-num">1%</td>
              <td class="col-num calc-em">2%</td>
              <td class="col-num">60M</td>
              <td class="col-num">5</td>
              <td>PLH Nhanh cao gấp 2×</td>
            </tr>
            <tr class="calc-row-hl">
              <td>5 → 6 sao</td>
              <td class="col-num">0.7%</td>
              <td class="col-num calc-em">1%</td>
              <td class="col-num">90M</td>
              <td class="col-num">6</td>
              <td>PLH Nhanh cao ~1,43×</td>
            </tr>
            <tr class="calc-row-hl">
              <td>6 → 7 sao</td>
              <td class="col-num">0.5%</td>
              <td class="col-num calc-em">1.5%</td>
              <td class="col-num">120M</td>
              <td class="col-num">7</td>
              <td>PLH Nhanh cao gấp 3× (mốc cao nhất của Batch)</td>
            </tr>
            <tr>
              <td>7 → 8 sao</td>
              <td class="col-num">0.1%</td>
              <td class="col-num">—</td>
              <td class="col-num">200M</td>
              <td class="col-num">8</td>
              <td>Chỉ mở ở tab PLH Thường</td>
            </tr>
            <tr>
              <td>8 → 9 sao</td>
              <td class="col-num">0.1%</td>
              <td class="col-num">—</td>
              <td class="col-num">300M</td>
              <td class="col-num">9</td>
              <td>Chỉ mở ở tab PLH Thường (tối đa 9 sao)</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>

  <!-- TAB 2: PORATA BT1-BT4 -->
  <section class="nro-panel calc-panel" role="tabpanel" id="panel-porata" aria-labelledby="tab-btn-porata">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Dự Toán Bông Tai Porata (BT1 → BT4)</h2>
      <a class="nro-panel-link" href="bai-viet.php?id=139">Xem Cẩm nang Porata</a>
    </div>
    <div class="nro-panel-body">
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="btFrom">Bông tai hiện có</label>
          <select id="btFrom" class="form-control">
            <option value="0">0 — Chưa có (bắt đầu từ BT1 #454)</option>
            <option value="1" selected>BT1 (#454)</option>
            <option value="2">BT2 (#921)</option>
            <option value="3">BT3 (#1819)</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="btTo">Mục tiêu nâng cấp</label>
          <select id="btTo" class="form-control">
            <option value="1">BT1 (#454)</option>
            <option value="2">BT2 (#921)</option>
            <option value="3">BT3 (#1819)</option>
            <option value="4" selected>BT4 (#1930)</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="btRollTier">Dự toán mở / tẩy chỉ số kèm theo</label>
          <select id="btRollTier" class="form-control">
            <option value="0">Không tính roll chỉ số</option>
            <option value="2">Roll chỉ số BT2 (45% — 200 Hồn BT)</option>
            <option value="3">Roll chỉ số BT3 (30% — 99 Hồn BT)</option>
            <option value="4" selected>Roll chỉ số BT4 (35% — 99 Hồn + 2 Đá XL)</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="btRollCount">Số lần muốn roll thành công</label>
          <input id="btRollCount" type="number" min="1" max="20" value="1" class="form-control">
          <small>Áp dụng cho chế độ dự toán roll ở bên cạnh.</small>
        </div>
      </div>

      <label class="calc-check">
        <input type="checkbox" id="btUseLock">
        <span>Kèm Khóa Chỉ Số BT4 (#1932) khi roll BT4 (giữ dòng ưu tiên cao nhất, <strong>chỉ tiêu hao khi thành công</strong>)</span>
      </label>

      <div id="btMetrics" class="calc-metrics" style="margin-top:8px;"></div>

      <h3 class="calc-subhead">Chi tiết từng bước nâng cấp &amp; mở chỉ số</h3>
      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Chi tiết công thức Bông Tai Porata">
          <thead>
            <tr>
              <th>Bước</th>
              <th>Nguyên liệu cần để quay</th>
              <th class="col-num">Tỉ lệ</th>
              <th>Tiêu hao khi xịt</th>
              <th class="col-num">TB / P90 (lượt)</th>
            </tr>
          </thead>
          <tbody id="btTableBody"></tbody>
        </table>
      </div>

      <div class="calc-grid-2" style="margin-top:16px;">
        <div>
          <h3 class="calc-subhead" style="margin-top:0;">Pool chỉ số BT2 – BT4</h3>
          <div class="nro-table-wrap">
            <table class="nro-table" aria-label="Pool chỉ số Bông Tai Porata">
              <thead>
                <tr>
                  <th>Opt ID</th>
                  <th>Chỉ số</th>
                  <th>BT2 / BT3</th>
                  <th>BT4 (#1930)</th>
                </tr>
              </thead>
              <tbody>
                <tr><td class="num">#50</td><td>Sức đánh (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr><td class="num">#77</td><td>HP tối đa (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr><td class="num">#103</td><td>KI tối đa (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr><td class="num">#5</td><td>ST Chí mạng (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr><td class="num">#94</td><td>Giáp (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr><td class="num">#80</td><td>HP / 30s (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr><td class="num">#81</td><td>KI / 30s (%)</td><td>5% – 15%</td><td>8% – 18%</td></tr>
                <tr class="calc-row-hl">
                  <td class="num">#14</td>
                  <td><strong class="calc-em">Chí mạng (%)</strong> <span class="calc-tag is-bt4">Độc quyền BT4</span></td>
                  <td>Không có</td>
                  <td class="calc-em">8% – 18%</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
        <div>
          <h3 class="calc-subhead" style="margin-top:0;">Hợp thể &amp; Lưu ý quan trọng (sau bản vá)</h3>
          <div class="nro-table-wrap">
            <table class="nro-table" aria-label="Hiệu ứng hợp thể Porata">
              <thead>
                <tr>
                  <th>Loại đệ tử</th>
                  <th class="col-num">Bonus hợp thể</th>
                </tr>
              </thead>
              <tbody>
                <tr><td>Uub / Kid Beer / Kid Jiren</td><td class="col-num calc-good">+35%</td></tr>
                <tr><td>Đệ Black Goku</td><td class="col-num calc-good">+25%</td></tr>
                <tr><td>Thường / Mabư</td><td class="col-num">Chuẩn Porata</td></tr>
              </tbody>
            </table>
          </div>
          <div class="calc-note calc-note-ok">
            <strong>Điểm mới sau bản vá:</strong> Hợp thể <strong>BT4 (#1930)</strong> đã cộng đầy đủ toàn bộ chỉ số; khi nâng cấp BT1→BT4 đều <strong>chặn sở hữu trùng</strong> và <strong>giữ nguyên khóa giao dịch (opt 30)</strong>. Roll chỉ số BT4 dùng cơ chế chống trùng dòng: <strong>30% ra 3 dòng</strong>, <strong>70% ra 2 dòng</strong> (khi dùng Khóa #1932 trên BT4 3 dòng sẽ giữ nguyên 3 dòng).
          </div>
          <div class="calc-note">
            <strong>Lưu ý chi phí Hồn BT:</strong> Mở chỉ số BT2 thực tế tốn <strong>200 Hồn BT</strong> (cao hơn BT3/BT4 vốn chỉ tốn <strong>99 Hồn BT</strong>). Tính năng BT4 áp dụng khi máy chủ bật cờ <strong>FEATURE_BT4</strong>.
          </div>
        </div>
      </div>
    </div>
  </section>

  <!-- TAB 3: TASKS 0-35 & BOSS MAP LOOKUP -->
  <section class="nro-panel calc-panel" role="tabpanel" id="panel-lookup" aria-labelledby="tab-btn-lookup">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Tra Cứu Nhiệm Vụ Chính (0–35) &amp; Boss Map</h2>
      <a class="nro-panel-link" href="bai-viet.php?id=136">Bài #136 (NV)</a>
    </div>
    <div class="nro-panel-body">
      <div class="calc-search-bar">
        <input id="lookupSearch" type="search" class="form-control" placeholder="Tìm theo số NV, map, tên Boss, vật phẩm... (VD: NV 29, 155, Gogeta, Đá +10, Cooler)">
        <span id="lookupCount" class="calc-count">0 kết quả</span>
      </div>

      <div class="calc-seg" role="group" aria-label="Lọc danh mục">
        <button type="button" class="calc-seg-btn is-active" data-lk-cat="all">Tất cả</button>
        <button type="button" class="calc-seg-btn" data-lk-cat="task">NV Chính (0–35)</button>
        <button type="button" class="calc-seg-btn" data-lk-cat="story-boss">Boss Cốt Truyện</button>
        <button type="button" class="calc-seg-btn" data-lk-cat="super-boss">Siêu Boss 193/197/200</button>
        <button type="button" class="calc-seg-btn" data-lk-cat="endgame-boss">Liên Khu / Bang / Tháp</button>
        <button type="button" class="calc-seg-btn" data-lk-cat="big-boss">BigBoss</button>
      </div>

      <div id="lookupResults" class="calc-list" aria-live="polite"></div>

      <div class="calc-note">
        <strong>Đọc bản hướng dẫn đầy đủ:</strong> Chi tiết từng bước nhiệm vụ xem tại
        <a class="calc-inline-link" href="bai-viet.php?id=136">Cẩm nang #1: Từ 0 SM đến 35 NV (Bài #136)</a>;
        bảng drop và cơ chế Boss chuyên sâu xem tại
        <a class="calc-inline-link" href="bai-viet.php?id=137">Cẩm nang #2: Bách khoa Săn Boss (Bài #137)</a>.
      </div>
    </div>
  </section>

  <!-- TAB 4: TRAINING ARMOR 1-6 -->
  <section class="nro-panel calc-panel" role="tabpanel" id="panel-armor" aria-labelledby="tab-btn-armor">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Mô Phỏng Giáp Tập Luyện (Cấp 1–6)</h2>
      <a class="nro-panel-link" href="bai-viet.php?id=132">Xem bài Giáp Cấp 6</a>
    </div>
    <div class="nro-panel-body">
      <div class="calc-armor-toggle" role="group" aria-label="Trạng thái Giáp Tập Luyện">
        <button type="button" class="calc-state-btn is-active" data-armor-state="bag">Tháo cất trong túi (Tăng SĐ)</button>
        <button type="button" class="calc-state-btn" data-armor-state="wear">Đang mặc luyện tập (Tích phút)</button>
      </div>

      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="armorLevel">Cấp Giáp Tập Luyện</label>
          <select id="armorLevel" class="form-control">
            <option value="1">Cấp 1 (#529 / #534) — 10%</option>
            <option value="2">Cấp 2 (#530 / #535) — 20%</option>
            <option value="3">Cấp 3 (#531 / #536) — 30%</option>
            <option value="4">Cấp 4 (#1716) — 40%</option>
            <option value="5">Cấp 5 (#1869) — 50%</option>
            <option value="6" selected>Cấp 6 (#1904) — 60%</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="armorBaseSd">Sức đánh gốc minh họa</label>
          <input id="armorBaseSd" type="number" min="1000" max="50000000" step="1000" value="100000" class="form-control">
        </div>
        <div class="calc-field">
          <label for="armorMinutes">Số phút tích trữ: <span id="armorMinLabel" class="num">300</span> / 1.000 phút</label>
          <input id="armorMinutes" type="range" min="0" max="1000" step="10" value="300" class="calc-range">
          <small>Mặc và đánh quái để tăng +1 phút/60s (trần 1.000 phút); cất túi/rương trừ 1 phút/60s.</small>
        </div>
      </div>

      <div id="armorMetrics" class="calc-metrics"></div>

      <div class="calc-note calc-note-ok" id="armorTip"></div>

      <div class="nro-table-wrap" style="margin-top:14px;">
        <table class="nro-table" aria-label="Bảng so sánh Giáp Tập Luyện cấp 1 đến 6">
          <thead>
            <tr>
              <th>Cấp</th>
              <th>Item ID</th>
              <th class="col-num">Đang mặc (giảm SĐ)</th>
              <th class="col-num">Tháo cất túi (tăng SĐ)</th>
              <th class="col-num">Tối đa tích trữ</th>
            </tr>
          </thead>
          <tbody id="armorCompareBody"></tbody>
        </table>
      </div>

      <div class="calc-divider"></div>

      <h3 class="calc-subhead" style="margin-top:0;">Dự toán ghép Giáp Tập Luyện Cấp 5 → Cấp 6 (Bulma Tương Lai)</h3>
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="g6Attempts">Số lần dự định thử</label>
          <input id="g6Attempts" type="number" min="1" max="20" value="2" class="form-control">
          <small>Mỗi lần tốn <strong>3× Giáp C5 (#1869) + 10.000 Ngọc</strong>, tỉ lệ <strong>50%</strong>.</small>
        </div>
        <div class="calc-field">
          <label class="calc-check" style="margin-top:20px;">
            <input type="checkbox" id="g6IncludeShop">
            <span>Tính thêm mua Giáp C5 tại Chi Chi (15.000 Ngọc/cái)</span>
          </label>
        </div>
      </div>

      <div id="g6Metrics" class="calc-metrics"></div>
      <div class="calc-note">
        <strong>Cơ chế rủi ro:</strong> Khi ghép thất bại sẽ mất toàn bộ <strong>3 Giáp C5 + 10.000 Ngọc</strong> của lần đó. Khi thành công nhận <strong>Giáp Tập Luyện Cấp 6 (#1904)</strong> kế thừa nguyên vẹn các option từ chiếc Giáp C5 được chọn ở ô đầu tiên (không mất sao pha lê / opt đã có).
      </div>
    </div>
  </section>

  <!-- TAB 5: SET KICH HOAT (SKH 5/5) & HAO QUANG 3 LOP -->
  <section class="nro-panel calc-panel" role="tabpanel" id="panel-skh" aria-labelledby="tab-btn-skh">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Tra Cứu Set Kích Hoạt (SKH 5/5) &amp; Hào Quang 3 Lớp (#285–#314)</h2>
      <a class="nro-panel-link" href="bai-viet.php?id=131">Xem hướng dẫn cập nhật</a>
    </div>
    <div class="nro-panel-body">
      <div class="calc-seg" role="group" aria-label="Lọc Set Kích Hoạt theo hành tinh">
        <button type="button" class="calc-seg-btn is-active" data-skh-planet="all">Tất cả (14 Set)</button>
        <button type="button" class="calc-seg-btn" data-skh-planet="td">Trái Đất</button>
        <button type="button" class="calc-seg-btn" data-skh-planet="nm">Namếc</button>
        <button type="button" class="calc-seg-btn" data-skh-planet="xd">Xayda</button>
        <button type="button" class="calc-seg-btn" data-skh-planet="thd">Thần Hủy Diệt</button>
      </div>

      <div id="skhMetrics" class="calc-metrics"></div>

      <div id="skhGrid" class="calc-list" aria-live="polite"></div>

      <div class="calc-note calc-note-ok">
        <strong>Kiểm tra trực tiếp trong game:</strong> Gõ lệnh chat
        <span class="calc-cmd-pill">checkset</span>
        (hoặc <span class="calc-cmd-pill">skh</span> / <span class="calc-cmd-pill">set</span>)
        để xem ngay số món 5/5 đang mặc, bộ hào quang nào đang ưu tiên và lý do nếu bị ghi đè.
        Dùng <span class="calc-cmd-pill">aura auto</span> để hiện lại hào quang tự động,
        <span class="calc-cmd-pill">aura pet on</span> / <span class="calc-cmd-pill">aura pet off</span> để đồng bộ 3 lớp sang đệ tử, hoặc ghé <strong>Santa → Tủ Hào Quang</strong> để phối và lưu vĩnh viễn!
      </div>

      <div class="calc-divider"></div>

      <h3 class="calc-subhead" style="margin-top:0;">Danh mục 10 Bộ Hào Quang 3 Lớp (#285–#314) &amp; Thứ tự ưu tiên</h3>
      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Danh mục 10 bộ Hào Quang 3 lớp">
          <thead>
            <tr>
              <th>Tên Hào Quang</th>
              <th>Ring / Back / Front</th>
              <th>Cách mở khóa tự động (theo mã nguồn)</th>
            </tr>
          </thead>
          <tbody id="auraCatalogBody"></tbody>
        </table>
      </div>

      <div class="calc-note">
        <strong>Thứ tự ưu tiên hiển thị tự động:</strong>
        1. <strong>Huyết Chiến (&lt;30% HP, tắt ≥35%)</strong> → #293 Huyết Ma Chiến Thần →
        2. <strong>Tùy chọn tại Santa → Tủ Hào Quang</strong> →
        3. <strong>Cải Trang VIP (#1871–#1894, #1990–#1991)</strong> →
        4. <strong>Full Set 5/5</strong> (THD → +10 → Thiên Sứ → Hủy Diệt → Thần Vũ Trụ Kaio → Thần Linh → SKH Trái Đất → SKH Namếc → Cadic/M → Kakarot/Nappa) →
        5. <strong>Top 1–3 Siêu Hạng</strong> (#294 / #285 / #287).
        <br><strong>Cơ chế Z-order 3 lớp:</strong> Vòng chân (Ring #305–#314, lớp 0) → Lửa sau (Back #285–#294, lớp 0) → Tia sét trước (Front #295–#304, lớp 1).
      </div>
    </div>
  </section>

  <!-- TAB 6: CHUYEN SINH (CS1-CS5) & DE TU TIEN HOA 2.0 -->
  <section class="nro-panel calc-panel" role="tabpanel" id="panel-rebirth" aria-labelledby="tab-btn-rebirth">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Mô Phỏng Chuyển Sinh (CS1–CS5) &amp; Đệ Tử Tiến Hóa 2.0</h2>
      <a class="nro-panel-link" href="bai-viet.php?id=134">Xem Codex CS &amp; Đệ 2.0</a>
    </div>
    <div class="nro-panel-body">
      <h3 class="calc-subhead" style="margin-top:0;">Phần A — Dự toán Chuyển Sinh (CS1–CS5) &amp; Thiên Phú Nội Tại</h3>
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="csFrom">Cảnh giới hiện tại</label>
          <select id="csFrom" class="form-control">
            <option value="0" selected>CS0 — Chưa chuyển sinh</option>
            <option value="1">CS1 — Phá Kén</option>
            <option value="2">CS2 — Thức Tỉnh</option>
            <option value="3">CS3 — Thần Cảnh</option>
            <option value="4">CS4 — Hủy Diệt</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="csTo">Cảnh giới mục tiêu</label>
          <select id="csTo" class="form-control">
            <option value="1">CS1 — Phá Kén</option>
            <option value="2">CS2 — Thức Tỉnh</option>
            <option value="3">CS3 — Thần Cảnh</option>
            <option value="4">CS4 — Hủy Diệt</option>
            <option value="5" selected>CS5 — Siêu Việt (Badge #28)</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="csPowerNote">Điều kiện mỗi mốc chuyển sinh</label>
          <div id="csPowerNote" style="font-size:13px;color:var(--ink-muted);padding-top:9px;line-height:1.45;">
            Đạt giới hạn sức mạnh tối đa &amp; <strong>≥120 tỷ SM</strong>. Bảo toàn 100% trang bị, kỹ năng, đệ tử, bang hội &amp; nhiệm vụ chính.
          </div>
        </div>
      </div>

      <div id="csMetrics" class="calc-metrics"></div>

      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Bảng mốc Chuyển Sinh CS1 đến CS5">
          <thead>
            <tr>
              <th>Cảnh giới</th>
              <th class="col-num">Vàng</th>
              <th class="col-num">Ngọc</th>
              <th class="col-num">Hồn BT (#934)</th>
              <th class="col-num">Trần CS</th>
              <th class="col-num">Crit</th>
              <th class="col-num">Điểm TP</th>
              <th>Mốc đặc biệt</th>
            </tr>
          </thead>
          <tbody id="csTableBody"></tbody>
        </table>
      </div>

      <div class="calc-note">
        <strong>Thiên Phú Nội Tại (tối đa 20 điểm):</strong> Gồm 3 nhánh <strong>WAR</strong> (Sát thương Boss / Xuyên giáp / ST Chí mạng / T4 Kết liễu),
        <strong>DEF</strong> (HP% / Giảm ST / Hồi phục / T4 Bất tử), và <strong>ECO</strong> (Vàng TL / TNSM / Tiết kiệm Oxy / T4 Tiết kiệm Đậu).
        Tẩy điểm tốn <strong>500 Ngọc + 5 Thỏi vàng (#457)</strong>, hồi chiêu <strong>24 giờ</strong>.
      </div>

      <div class="calc-divider"></div>

      <h3 class="calc-subhead" style="margin-top:0;">Phần B — Mô Phỏng Đệ Tử Tiến Hóa 2.0 (T1 / T2 / T3) &amp; Duyên Phận (Lv1–10)</h3>
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="petEvoFrom">Bậc tiến hóa hiện tại</label>
          <select id="petEvoFrom" class="form-control">
            <option value="0" selected>Chưa tiến hóa (T0)</option>
            <option value="1">Tier 1 (+8% chỉ số)</option>
            <option value="2">Tier 2 (+16% chỉ số)</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="petEvoTo">Bậc mục tiêu</label>
          <select id="petEvoTo" class="form-control">
            <option value="1">Tier 1 (40 tỷ SM đệ)</option>
            <option value="2">Tier 2 (80 tỷ SM đệ)</option>
            <option value="3" selected>Tier 3 (120 tỷ SM đệ · S5 Lv5)</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="petBaseStat">Chỉ số gốc minh họa (HP/KI/SĐ đệ)</label>
          <input id="petBaseStat" type="number" min="1000" max="2000000000" step="10000" value="500000" class="form-control">
          <small>Áp dụng phép tính an toàn kẹp trần 2.000.000.000.</small>
        </div>
        <div class="calc-field">
          <label for="petBondLv">Duyên Phận (Bond): <span id="petBondLabel" class="num">Lv5</span> / 10</label>
          <input id="petBondLv" type="range" min="1" max="10" step="1" value="5" class="calc-range">
          <label class="calc-check" style="padding:2px 0 0;">
            <input type="checkbox" id="petIsFusion" checked>
            <span>Đang hợp thể (kích hoạt bonus Bond Lv5/Lv10)</span>
          </label>
        </div>
      </div>

      <div id="petEvoMetrics" class="calc-metrics"></div>

      <div id="petBondBox" class="calc-note calc-note-ok"></div>

      <div class="nro-table-wrap" style="margin-top:14px;">
        <table class="nro-table" aria-label="Bảng mốc Tiến Hóa Đệ Tử 2.0">
          <thead>
            <tr>
              <th>Bậc</th>
              <th class="col-num">SM đệ yêu cầu</th>
              <th class="col-num">Thỏi vàng (#457)</th>
              <th class="col-num">Ngọc xanh</th>
              <th class="col-num">Hồn BT (#934)</th>
              <th class="col-num">Bonus HP/KI/SĐ</th>
              <th class="col-num">Giảm hao Thể lực</th>
              <th class="col-num">Max S5 Awake</th>
            </tr>
          </thead>
          <tbody id="petEvoTableBody"></tbody>
        </table>
      </div>

      <h3 class="calc-subhead">Thức Tỉnh Chiêu 5 Đệ Tử (Lv1–Lv5: Super Kame / Ma Phong Ba / Liên Hoàn Chưởng)</h3>
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="awakeFrom">Cấp Thức Tỉnh hiện tại</label>
          <select id="awakeFrom" class="form-control">
            <option value="0" selected>Lv0 (chưa thức tỉnh)</option>
            <option value="1">Lv1</option>
            <option value="2">Lv2</option>
            <option value="3">Lv3</option>
            <option value="4">Lv4</option>
          </select>
        </div>
        <div class="calc-field">
          <label for="awakeTo">Cấp mục tiêu</label>
          <select id="awakeTo" class="form-control">
            <option value="1">Lv1 (-6% CD, +5% ST)</option>
            <option value="2">Lv2 (-12% CD, +10% ST)</option>
            <option value="3">Lv3 (-18% CD, +15% ST)</option>
            <option value="4">Lv4 (-24% CD, +20% ST)</option>
            <option value="5" selected>Lv5 (-30% CD, +25% ST)</option>
          </select>
        </div>
        <div class="calc-field">
          <label>Cơ chế an toàn</label>
          <div style="font-size:13px;color:var(--ink-muted);padding-top:9px;line-height:1.45;">
            Thất bại <strong>không mất</strong> và <strong>không roll lại kỹ năng</strong>. Mỗi cấp yêu cầu bậc Tiến Hóa đủ giới hạn (T1: Lv2, T2: Lv4, T3: Lv5).
          </div>
        </div>
      </div>

      <div id="awakeMetrics" class="calc-metrics"></div>

      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Chi phí và tỉ lệ Thức Tỉnh Chiêu 5">
          <thead>
            <tr>
              <th>Cấp</th>
              <th class="col-num">TV (#457)</th>
              <th class="col-num">Hồn BT (#934)</th>
              <th class="col-num">Tỉ lệ</th>
              <th class="col-num">TB (lượt)</th>
              <th class="col-num">Giảm CD / Tăng ST</th>
            </tr>
          </thead>
          <tbody id="awakeTableBody"></tbody>
        </table>
      </div>
    </div>
  </section>

  <!-- TAB 7: DROP BALANCE, POWER LIMIT GATES & BOSS HP -->
  <section class="nro-panel calc-panel" role="tabpanel" id="panel-balance" aria-labelledby="tab-btn-balance">
    <div class="nro-panel-head">
      <h2 class="nro-panel-title">Cân Bằng Rơi Đồ 1/15 Ngày, Cổng GHSM &amp; Boss HP</h2>
      <a class="nro-panel-link" href="gioi-thieu.php#can-bang-roi-do-ghsm">Xem Tóm Tắt Cẩm Nang</a>
    </div>
    <div class="nro-panel-body">
      <h3 class="calc-subhead" style="margin-top:0;">1. Ước Tính Rơi Đồ 15 Ngày &amp; Giảm Thời Gian Theo May Mắn</h3>
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="balOpt236">Chỉ số May Mắn từ trang bị (opt 236 %)</label>
          <input id="balOpt236" type="number" class="form-control" min="0" max="200" step="1" value="0">
          <input id="balOpt236Range" type="range" class="calc-range" min="0" max="120" step="1" value="0" aria-label="Kéo chọn phần trăm May Mắn opt 236">
          <small>Cộng dồn toàn bộ trang bị đang mặc (kể cả vượt 100%, trần giảm ngày là 75%).</small>
        </div>
        <div class="calc-field">
          <label>Hiệu ứng cộng thêm May Mắn</label>
          <label class="calc-check" style="padding:4px 0;">
            <input id="balClover" type="checkbox">
            <span>Cỏ 4 lá (<strong>+15%</strong> May Mắn)</span>
          </label>
          <label class="calc-check" style="padding:4px 0;">
            <input id="balGohan" type="checkbox">
            <span>Set Gohan 5/5 (<strong>+25%</strong> May Mắn)</span>
          </label>
          <small>Các nguồn cộng thẳng trước khi áp trần giảm thời gian <strong>75%</strong>.</small>
        </div>
        <div class="calc-field">
          <label>Cấu hình nhanh</label>
          <div class="calc-seg" style="margin-bottom:0;">
            <button type="button" class="calc-seg-btn" data-luck-preset="0,0,0">Mặc định 0%</button>
            <button type="button" class="calc-seg-btn" data-luck-preset="20,1,0">20% + Cỏ</button>
            <button type="button" class="calc-seg-btn" data-luck-preset="35,1,1">Trần 75%</button>
            <button type="button" class="calc-seg-btn" data-luck-preset="60,1,1">100% (vẫn 75%)</button>
          </div>
          <small>Cân chỉnh theo chuẩn <strong>10.000 quái active/ngày</strong> (150.000 quái / 15 ngày).</small>
        </div>
      </div>

      <div id="balLuckMetrics" class="calc-metrics"></div>

      <div class="calc-field" style="margin-bottom:14px;">
        <div style="display:flex;justify-content:space-between;align-items:center;font-size:12.5px;color:var(--ink-muted);">
          <span>Tiến độ rút ngắn thời gian farm (tối đa 75%):</span>
          <strong id="balLuckBarLabel" style="color:var(--wood-dark);">0% / 75%</strong>
        </div>
        <div class="calc-bar-track" aria-hidden="true">
          <div id="balLuckBarFill" class="calc-bar-fill" style="width:0%;"></div>
        </div>
      </div>

      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Bảng tỉ lệ rơi đồ 1 ngày và 15 ngày sau May Mắn">
          <thead>
            <tr>
              <th>Nhóm vật phẩm</th>
              <th>Mục tiêu gốc</th>
              <th class="col-num">Gốc</th>
              <th class="col-num">Sau May Mắn</th>
              <th class="col-num">Kỳ vọng / 10K quái</th>
              <th class="col-num">Ngày mục tiêu</th>
            </tr>
          </thead>
          <tbody id="balDropTableBody"></tbody>
        </table>
      </div>

      <div class="calc-note">
        <strong>Công thức máy chủ:</strong> Giảm ngày hiệu dụng = min(75%, opt 236 + Cỏ 4 lá + Set Gohan 5/5). Tỉ lệ rơi scale nguyên đúng theo hàm máy chủ: <em>scaledNum = floor((baseNum × 100 + floor((100 − effLuck) / 2)) / (100 − effLuck))</em>. Riêng <strong>Đồ Thần Linh Cold</strong> và các dòng SKH đều tính May Mắn về chủ nhân khi đệ tử kết liễu quái.
      </div>

      <div class="calc-divider"></div>

      <h3 class="calc-subhead">2. Cổng Trang Bị Mở Giới Hạn Sức Mạnh (GHSM)</h3>
      <div class="nro-table-wrap">
        <table class="nro-table" aria-label="Điều kiện trang bị mở giới hạn sức mạnh">
          <thead>
            <tr>
              <th>Mốc mở giới hạn</th>
              <th>Cấp limitPower</th>
              <th>Trang bị bắt buộc (đủ 5/5 món)</th>
              <th>NPC phụ trách</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td><strong>Tới 40 tỷ</strong></td>
              <td>0 → 3</td>
              <td>Không yêu cầu trang bị đặc biệt</td>
              <td>Quốc Vương / Tổ Sư Kaio</td>
            </tr>
            <tr>
              <td><strong>40 → 80 tỷ</strong></td>
              <td>4 → 7</td>
              <td><span class="calc-em">5/5 Thần Linh</span> trở lên (#555–#567)</td>
              <td>Quốc Vương / Tổ Sư Kaio</td>
            </tr>
            <tr>
              <td><strong>80 → 100 tỷ</strong></td>
              <td>8 → 9</td>
              <td><span class="calc-em">5/5 Hủy Diệt</span> trở lên (#650–#662)</td>
              <td>Quốc Vương / Tổ Sư Kaio</td>
            </tr>
            <tr class="calc-row-hl">
              <td><strong>100 → 120 tỷ</strong></td>
              <td>10+</td>
              <td><span class="calc-good">5/5 Thiên Sứ</span> trở lên (#1048–#1062)</td>
              <td>Whis / Đại Thiên Sứ</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="calc-note calc-note-ok">
        <strong>Lưu ý:</strong> Trang bị bậc cao hơn (kể cả <strong>Đại Thiên Sứ #1940–#1954</strong>) đều được tính hợp lệ cho mốc thấp hơn. Điều kiện áp dụng đồng nhất cho cả <strong>Sư phụ</strong> và <strong>Đệ tử</strong> (cả mở thường lẫn mở nhanh bằng vàng).
      </div>

      <div class="calc-divider"></div>

      <h3 class="calc-subhead">3. Boss Rơi Đồ Theo HP (20% → 15%) &amp; 5 Boss Giới Hạn % Máu Hiện Tại</h3>
      <div class="calc-form-grid">
        <div class="calc-field">
          <label for="balBossHp">Máu tối đa của Boss (triệu HP)</label>
          <input id="balBossHp" type="number" class="form-control" min="20" max="2000" step="10" value="400">
          <input id="balBossHpRange" type="range" class="calc-range" min="20" max="2000" step="10" value="400" aria-label="Kéo chọn máu tối đa Boss theo triệu HP">
          <small>Khoảng chuẩn tính toán: <strong>20M</strong> đến <strong>2.000M (2 tỷ)</strong> HP.</small>
        </div>
        <div class="calc-field">
          <label for="balBossCurPct">% máu hiện tại của Boss (tính trần ST)</label>
          <input id="balBossCurPct" type="number" class="form-control" min="1" max="100" step="1" value="100">
          <input id="balBossCurPctRange" type="range" class="calc-range" min="1" max="100" step="1" value="100" aria-label="Kéo chọn phần trăm máu hiện tại của Boss">
          <small>Dùng cho 5 Boss không thuộc nhiệm vụ áp trần giảm dần theo % máu hiện tại.</small>
        </div>
        <div class="calc-field">
          <label>Mốc HP nhanh</label>
          <div class="calc-seg" style="margin-bottom:0;">
            <button type="button" class="calc-seg-btn" data-boss-hp="20">20M</button>
            <button type="button" class="calc-seg-btn" data-boss-hp="400">400M</button>
            <button type="button" class="calc-seg-btn" data-boss-hp="1200">1.2B</button>
            <button type="button" class="calc-seg-btn" data-boss-hp="1540">1.54B</button>
            <button type="button" class="calc-seg-btn" data-boss-hp="2000">2B</button>
          </div>
          <small>Đang cộng bonus May Mắn từ mục 1 (tối đa <strong>+1,5%</strong> khi đạt trần 75%).</small>
        </div>
      </div>

      <div id="balBossMetrics" class="calc-metrics"></div>

      <div class="calc-grid-2">
        <div class="nro-table-wrap">
          <table class="nro-table" aria-label="Mốc tỉ lệ rơi đồ Boss theo HP tối đa">
            <thead>
              <tr>
                <th>HP Boss</th>
                <th class="col-num">Gốc (‰ / %)</th>
                <th class="col-num">Với May Mắn hiện tại</th>
              </tr>
            </thead>
            <tbody id="balBossDropBody"></tbody>
          </table>
        </div>

        <div class="nro-table-wrap">
          <table class="nro-table" aria-label="Mốc trần sát thương giảm dần theo % máu hiện tại">
            <thead>
              <tr>
                <th>% HP hiện tại</th>
                <th class="col-num">Trần % máu hiện tại</th>
                <th class="col-num">Trần ST (Boss đang chọn)</th>
              </tr>
            </thead>
            <tbody id="balBossCapBody"></tbody>
          </table>
        </div>
      </div>

      <div class="calc-note">
        <strong>Boss rơi đồ co giãn theo HP (20% → 15%):</strong> Công thức <em>max(150, 200 − floor((maxHp − 20M) × 10 / 380M))‰</em> + <em>floor(effLuck / 5)‰</em> (tối đa +1,5%). Áp dụng cho <strong>Baby, Black Goku, Siêu Bọ Hung, Cooler, Cumber</strong> và <strong>9 Boss Mabư 12h</strong>. <strong>Vật phẩm sự kiện (VPSK) giữ nguyên tỉ lệ gốc.</strong>
      </div>
      <div class="calc-note calc-note-ok">
        <strong>5 Boss giới hạn sát thương giảm dần theo % máu hiện tại:</strong> <strong>Mabư 14h</strong> <em>(dạng cuối Kid Bư vẫn cần kết liễu bằng Quả Cầu Kênh Khi)</em>, <strong>Super Bư</strong>, <strong>Siêu Bojack</strong>, <strong>Fide Vàng (Golden Frieza)</strong> và <strong>Heeter Gas</strong> <em>(dưới 50% HP vẫn hồi 30% HP &amp; tăng ST)</em>. Đoạn máu cuối luôn giữ sàn kết liễu <strong>0,33% maxHp</strong> (tối thiểu 1).
      </div>
    </div>
  </section>
</div>
<?php
$extraBodyJs = <<<'HTML'
<script>
(function () {
  'use strict';

  function fmtInt(n) {
    return Math.round(n).toLocaleString('vi-VN');
  }

  function fmtGold(v) {
    if (v >= 1e9) {
      var b = v / 1e9;
      return (b % 1 === 0 ? b.toFixed(0) : b.toFixed(2).replace(/\.?0+$/, '')) + ' tỷ';
    }
    if (v >= 1e6) {
      var m = v / 1e6;
      return (m % 1 === 0 ? m.toFixed(0) : m.toFixed(2).replace(/\.?0+$/, '')) + 'M';
    }
    if (v >= 1e3) {
      var k = v / 1e3;
      return (k % 1 === 0 ? k.toFixed(0) : k.toFixed(1).replace(/\.?0+$/, '')) + 'K';
    }
    return fmtInt(v);
  }

  function fmtAttempts(v) {
    return v % 1 === 0 ? String(v) : v.toFixed(2).replace('.', ',');
  }

  function expectedAttempts(ratePct, hardPity) {
    var p = ratePct / 100;
    if (p <= 0) return 0;
    if (hardPity && hardPity > 0) {
      return (1 - Math.pow(1 - p, hardPity)) / p;
    }
    return 1 / p;
  }

  function p90Attempts(ratePct, hardPity) {
    var p = ratePct / 100;
    if (p <= 0) return 0;
    if (p >= 1) return 1;
    var raw = Math.ceil(Math.log(0.1) / Math.log(1 - p));
    if (hardPity && hardPity > 0) return Math.min(hardPity, raw);
    return raw;
  }

  function negBinomP90(r, p) {
    var cdf = 0;
    var k = r;
    function comb(n, c) {
      var res = 1;
      for (var i = 1; i <= c; i++) {
        res = res * (n - i + 1) / i;
      }
      return res;
    }
    while (k < 200) {
      cdf += comb(k - 1, r - 1) * Math.pow(p, r) * Math.pow(1 - p, k - r);
      if (cdf >= 0.9) return k;
      k++;
    }
    return k;
  }

  function escHtml(s) {
    return String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  // ==================== TAB NAVIGATION ====================
  var tabBtns = Array.prototype.slice.call(document.querySelectorAll('.calc-tab-btn'));
  var tabPanels = Array.prototype.slice.call(document.querySelectorAll('.calc-panel'));
  var hashMap = {
    'dap-do': 'enhance',
    'porata': 'porata',
    'tra-cuu': 'lookup',
    'giap-tap-luyen': 'armor',
    'skh-aura': 'skh',
    'chuyen-sinh': 'rebirth',
    'can-bang': 'balance'
  };
  var revHash = {
    enhance: 'dap-do',
    porata: 'porata',
    lookup: 'tra-cuu',
    armor: 'giap-tap-luyen',
    skh: 'skh-aura',
    rebirth: 'chuyen-sinh',
    balance: 'can-bang'
  };

  function activateTab(key, pushHash) {
    tabBtns.forEach(function (btn) {
      var active = btn.getAttribute('data-tab') === key;
      btn.setAttribute('aria-selected', active ? 'true' : 'false');
    });
    tabPanels.forEach(function (p) {
      p.classList.toggle('is-active', p.id === 'panel-' + key);
    });
    if (pushHash && revHash[key] && history.replaceState) {
      history.replaceState(null, '', '#' + revHash[key]);
    }
  }

  tabBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      activateTab(btn.getAttribute('data-tab'), true);
    });
  });

  var initHash = (location.hash || '').replace('#', '').toLowerCase();
  if (hashMap[initHash]) {
    activateTab(hashMap[initHash], false);
  }

  window.addEventListener('hashchange', function () {
    var h = (location.hash || '').replace('#', '').toLowerCase();
    if (hashMap[h]) {
      activateTab(hashMap[h], false);
    }
  });

  // ==================== TAB 1: ENHANCE & PLH ====================
  var PLH_NORMAL = [50, 20, 10, 5, 1, 0.7, 0.5, 0.1, 0.1];
  var PLH_BATCH = [50, 20, 10, 5, 2, 1, 1.5];
  var PLH_GOLD = [5e6, 10e6, 20e6, 40e6, 60e6, 90e6, 120e6, 200e6, 300e6];
  var PLH_GEM = [1, 2, 3, 4, 5, 6, 7, 8, 9];

  var UPGRADE_STEPS = [
    { from: 0, rate: 80, stones: 3, stoneType: 'Đá NC', gold: 10000, pity: 0, drop: false, dbvReq: 0 },
    { from: 1, rate: 50, stones: 7, stoneType: 'Đá NC', gold: 70000, pity: 0, drop: false, dbvReq: 0 },
    { from: 2, rate: 20, stones: 11, stoneType: 'Đá NC', gold: 300000, pity: 0, drop: true, dbvReq: 0 },
    { from: 3, rate: 10, stones: 17, stoneType: 'Đá NC', gold: 1500000, pity: 0, drop: false, dbvReq: 0 },
    { from: 4, rate: 7, stones: 23, stoneType: 'Đá NC', gold: 7000000, pity: 0, drop: true, dbvReq: 0 },
    { from: 5, rate: 5, stones: 35, stoneType: 'Đá NC', gold: 23000000, pity: 0, drop: false, dbvReq: 0 },
    { from: 6, rate: 3, stones: 50, stoneType: 'Đá NC', gold: 100000000, pity: 45, drop: true, dbvReq: 0 },
    { from: 7, rate: 2, stones: 70, stoneType: 'Đá NC', gold: 200000000, pity: 65, drop: false, dbvReq: 0 },
    { from: 8, rate: 1.5, stones: 100, stoneType: 'Đá NC', gold: 350000000, pity: 90, drop: false, dbvReq: 1 },
    { from: 9, rate: 1, stones: 5, stoneType: 'Đá +10 (#1960)', gold: 500000000, pity: 120, drop: false, dbvReq: 2 }
  ];

  var enhMode = 'plh-normal';
  var enhModeBtns = Array.prototype.slice.call(document.querySelectorAll('[data-enh-mode]'));
  var enhFrom = document.getElementById('enhFrom');
  var enhTo = document.getElementById('enhTo');
  var enhExtraInfo = document.getElementById('enhExtraInfo');
  var enhMetrics = document.getElementById('enhMetrics');
  var enhTableHead = document.getElementById('enhTableHead');
  var enhTableBody = document.getElementById('enhTableBody');
  var enhNote = document.getElementById('enhNote');

  function getEnhMax() {
    if (enhMode === 'plh-normal') return 9;
    if (enhMode === 'plh-batch') return 7;
    if (enhMode === 'upgrade') return 10;
    return 9;
  }

  function getEnhMin() {
    return enhMode === 'hole' ? 7 : 0;
  }

  function populateEnhSelects() {
    var min = getEnhMin();
    var max = getEnhMax();
    var prefix = (enhMode === 'upgrade') ? '+' : '';
    var suffix = (enhMode === 'hole') ? ' lỗ' : ((enhMode === 'upgrade') ? '' : ' sao');

    enhFrom.innerHTML = '';
    enhTo.innerHTML = '';
    for (var i = min; i < max; i++) {
      var o1 = document.createElement('option');
      o1.value = String(i);
      o1.textContent = prefix + i + suffix;
      enhFrom.appendChild(o1);
    }
    for (var j = min + 1; j <= max; j++) {
      var o2 = document.createElement('option');
      o2.value = String(j);
      o2.textContent = prefix + j + suffix;
      enhTo.appendChild(o2);
    }

    if (enhMode === 'plh-normal') {
      enhFrom.value = '4';
      enhTo.value = '7';
    } else if (enhMode === 'plh-batch') {
      enhFrom.value = '4';
      enhTo.value = '7';
    } else if (enhMode === 'upgrade') {
      enhFrom.value = '6';
      enhTo.value = '10';
    } else {
      enhFrom.value = '7';
      enhTo.value = '9';
    }
  }

  function metricCard(label, val, sub, accent) {
    return '<div class="calc-metric' + (accent ? ' is-accent' : '') + '">'
      + '<div class="calc-metric-label">' + escHtml(label) + '</div>'
      + '<div class="calc-metric-val">' + escHtml(val) + '</div>'
      + (sub ? '<div class="calc-metric-sub">' + escHtml(sub) + '</div>' : '')
      + '</div>';
  }

  function renderEnhance() {
    var from = parseInt(enhFrom.value, 10);
    var to = parseInt(enhTo.value, 10);
    if (to <= from) {
      to = from + 1;
      enhTo.value = String(to);
    }

    var totExp = 0;
    var totP90 = 0;
    var totExpGold = 0;
    var totP90Gold = 0;
    var totExpGem = 0;
    var totP90Gem = 0;
    var totExpStones = 0;
    var totExpStone10 = 0;
    var totExpDbvReq = 0;
    var totPity = 0;
    var allHavePity = true;
    var rows = [];

    if (enhMode === 'plh-normal' || enhMode === 'plh-batch') {
      var arr = enhMode === 'plh-batch' ? PLH_BATCH : PLH_NORMAL;
      for (var s = from; s < to; s++) {
        var r = arr[s];
        var g = PLH_GOLD[s];
        var gm = PLH_GEM[s];
        var ex = expectedAttempts(r, 0);
        var p90 = p90Attempts(r, 0);
        totExp += ex;
        totP90 += p90;
        totExpGold += ex * g;
        totP90Gold += p90 * g;
        totExpGem += ex * gm;
        totP90Gem += p90 * gm;
        rows.push(
          '<tr>'
          + '<td>' + s + ' → ' + (s + 1) + ' sao</td>'
          + '<td class="col-num">' + r + '%</td>'
          + '<td class="col-num">' + fmtGold(g) + '</td>'
          + '<td class="col-num">' + fmtInt(gm) + '</td>'
          + '<td class="col-num">' + fmtAttempts(ex) + '</td>'
          + '<td class="col-num">' + fmtInt(p90) + '</td>'
          + '<td class="col-num">' + fmtGold(ex * g) + ' / ' + fmtInt(Math.ceil(ex * gm)) + ' ngọc</td>'
          + '</tr>'
        );
      }
      var isSingle = (to - from === 1);
      enhExtraInfo.innerHTML = enhMode === 'plh-batch'
        ? '<strong>PLH Nhanh:</strong> tối đa 7 sao (x10/x50/x100). Sao 4→6 tỉ lệ cao gấp 1,43–3× bản thường.'
        : '<strong>PLH Thường:</strong> tối đa 9 sao (x1/x10/x100). Dùng để lên 8–9 sao.';

      enhMetrics.innerHTML =
        metricCard(isSingle ? 'Tỉ lệ mỗi lần' : 'Số mốc đã chọn', isSingle ? arr[from] + '%' : (from + ' → ' + to + ' sao'), isSingle ? 'Phí: ' + fmtGold(PLH_GOLD[from]) + ' + ' + PLH_GEM[from] + ' ngọc/lần' : 'Không rớt sao khi thất bại', true)
        + metricCard('Lượt trung bình', fmtAttempts(totExp) + ' lần', 'Tổng kỳ vọng', false)
        + metricCard('Ngân sách trung bình', fmtGold(totExpGold), Math.ceil(totExpGem) + ' ngọc xanh', false)
        + metricCard('Ngân sách tự tin 90%', fmtGold(totP90Gold), fmtInt(totP90) + ' lần · ' + fmtInt(totP90Gem) + ' ngọc', false);

      enhTableHead.innerHTML = '<tr><th>Mốc sao</th><th class="col-num">Tỉ lệ</th><th class="col-num">Vàng/lần</th><th class="col-num">Ngọc/lần</th><th class="col-num">TB (lần)</th><th class="col-num">P90 (lần)</th><th class="col-num">Dự toán TB</th></tr>';
      enhTableBody.innerHTML = rows.join('');
      enhNote.innerHTML = enhMode === 'plh-batch'
        ? '<strong>Lưu ý:</strong> PLH Nhanh nằm tại <em>Bà Hạt Mít → Rèn nhanh &amp; SKH</em> (tối đa 7 sao, không có fake ratio). Sau khi đạt 7–9 sao hãy dùng <strong>Ép Sao Pha Lê</strong> (10 ngọc/viên, 100%) và <strong>Cường Hóa Lỗ 8–9</strong> nếu muốn gắn lỗ 8–9.'
        : '<strong>Gợi ý tiết kiệm:</strong> Từ 4→7 sao nên chuyển sang tab <strong>PLH Nhanh</strong> vì tỉ lệ cao hơn rõ rệt (2% / 1% / 1,5% so với 1% / 0,7% / 0,5%). Lưu ý P90 đa mốc là tổng P90 từng mốc riêng lẻ.';

    } else if (enhMode === 'upgrade') {
      var totPityGold = 0;
      var totPityStones = 0;
      var totPityStone10 = 0;
      var totPityDbv = 0;
      var hasDropStep = false;

      for (var u = from; u < to; u++) {
        var st = UPGRADE_STEPS[u];
        var uEx = expectedAttempts(st.rate, st.pity);
        var uP90 = p90Attempts(st.rate, st.pity);
        totExp += uEx;
        totP90 += uP90;
        totExpGold += uEx * st.gold;
        totP90Gold += uP90 * st.gold;
        if (st.from === 9) {
          totExpStone10 += uEx * st.stones;
        } else {
          totExpStones += uEx * st.stones;
        }
        totExpDbvReq += uEx * st.dbvReq;
        if (st.drop) hasDropStep = true;
        if (st.pity > 0) {
          totPity += st.pity;
          totPityGold += st.pity * st.gold;
          if (st.from === 9) totPityStone10 += st.pity * st.stones;
          else totPityStones += st.pity * st.stones;
          totPityDbv += st.pity * st.dbvReq;
        } else {
          allHavePity = false;
        }

        var flagText = st.pity > 0 ? ('Pity ' + st.pity) : 'Không Pity';
        if (st.drop) flagText += ' · Rớt -1';
        if (st.dbvReq > 0) flagText += ' · Bắt buộc ' + st.dbvReq + ' ĐBV';

        rows.push(
          '<tr' + (st.pity > 0 ? ' class="calc-row-hl"' : '') + '>'
          + '<td>+' + st.from + ' → +' + (st.from + 1) + '</td>'
          + '<td class="col-num">' + st.rate + '%</td>'
          + '<td class="col-num">' + st.stones + ' ' + escHtml(st.stoneType) + '</td>'
          + '<td class="col-num">' + fmtGold(st.gold) + '</td>'
          + '<td class="col-num">' + fmtAttempts(uEx) + ' / ' + uP90 + '</td>'
          + '<td>' + escHtml(flagText) + '</td>'
          + '</tr>'
        );
      }

      var singleUp = (to - from === 1);
      var singleSt = UPGRADE_STEPS[from];
      enhExtraInfo.innerHTML = 'Áo <strong>#223</strong> Titan · Quần <strong>#222</strong> Ruby · Găng <strong>#224</strong> Tím · Giày <strong>#221</strong> Saphia · Rada <strong>#220</strong> Lục bảo.';

      var stoneSub = (totExpStones > 0 ? fmtInt(Math.ceil(totExpStones)) + ' Đá NC' : '');
      if (totExpStone10 > 0) {
        stoneSub += (stoneSub ? ' + ' : '') + fmtInt(Math.ceil(totExpStone10)) + ' Đá +10';
      }
      if (totExpDbvReq > 0) {
        stoneSub += ' · ' + fmtInt(Math.ceil(totExpDbvReq)) + ' ĐBV bắt buộc';
      }

      var pityVal = allHavePity ? (totPity + ' lượt') : (totPity > 0 ? 'Từ +6: ' + totPity + ' lượt' : 'Không áp dụng');
      var pitySub = allHavePity
        ? ('Tối đa ' + fmtGold(totPityGold) + (totPityStone10 > 0 ? ' · ' + totPityStone10 + ' Đá +10' : '') + (totPityDbv > 0 ? ' · ' + totPityDbv + ' ĐBV' : ''))
        : 'Hard Pity áp dụng cho mốc +6→+10 (45/65/90/120)';

      enhMetrics.innerHTML =
        metricCard(singleUp ? 'Tỉ lệ mỗi lần' : 'Số mốc đã chọn', singleUp ? singleSt.rate + '%' : ('+' + from + ' → +' + to), singleUp ? (fmtGold(singleSt.gold) + ' + ' + singleSt.stones + ' ' + singleSt.stoneType) : (hasDropStep ? 'Có mốc rớt cấp (-11% chỉ số nếu không ĐBV)' : 'Không rớt cấp'), true)
        + metricCard('TB (có tính Pity)', fmtAttempts(totExp) + ' lần', stoneSub, false)
        + metricCard('Ngân sách TB / P90', fmtGold(totExpGold), 'P90: ' + fmtGold(totP90Gold) + ' (' + fmtInt(totP90) + ' lần)', false)
        + metricCard('Trần Hard Pity xấu nhất', pityVal, pitySub, true);

      enhTableHead.innerHTML = '<tr><th>Mốc cấp</th><th class="col-num">Tỉ lệ</th><th class="col-num">Đá / lần</th><th class="col-num">Vàng / lần</th><th class="col-num">TB / P90</th><th>Cơ chế &amp; Bảo hiểm</th></tr>';
      enhTableBody.innerHTML = rows.join('');
      enhNote.innerHTML = '<strong>Đã vá an toàn ở Bà Hạt Mít:</strong> Nút <em>"Từ chối"</em> hủy đập đồ đúng chuẩn (không còn bị trừ đồ/vàng). Mỗi lần thành công tăng <strong>+10%</strong> chỉ số chính (tối thiểu +1); rớt cấp (+2→+3, +4→+5, +6→+7 không ĐBV) trừ <strong>11%</strong> chỉ số (mỗi vòng lên-rớt lỗ ~2,1%). Mốc <strong>+9→+10</strong> yêu cầu cờ <strong>FEATURE_UPGRADE_PLUS_10</strong>.';

    } else {
      var holes = to - from;
      var hEx = holes * 2;
      var hP90 = negBinomP90(holes, 0.5);
      var goldPerTry = 500e6;
      for (var h = from; h < to; h++) {
        rows.push(
          '<tr class="calc-row-hl">'
          + '<td>Lỗ ' + (h + 1) + '</td>'
          + '<td class="col-num">50%</td>'
          + '<td class="col-num">1 Hematite (#1423) + 1 Dùi đục (#1438)</td>'
          + '<td class="col-num">500M</td>'
          + '<td class="col-num">2 / 4</td>'
          + '<td>Gắn opt 228 = ' + (h + 1) + '</td>'
          + '</tr>'
        );
      }

      enhExtraInfo.innerHTML = 'Yêu cầu trang bị <strong>8 hoặc 9 sao</strong> (opt 107). Tạo Hematite: 5× SPL C1 + 50M vàng (100%).';
      enhMetrics.innerHTML =
        metricCard('Tỉ lệ thật mỗi lần', '50%', 'Đã vá Lỗ 8 chuẩn 50% như hiển thị', true)
        + metricCard('Số lần trung bình', hEx + ' lần', holes + ' lỗ cần cường hóa', false)
        + metricCard('Ngân sách trung bình', fmtGold(hEx * goldPerTry), hEx + ' Hematite + ' + hEx + ' Dùi đục', false)
        + metricCard('Ngân sách tự tin 90%', fmtGold(hP90 * goldPerTry), hP90 + ' lần · ' + hP90 + ' Hematite + ' + hP90 + ' Dùi đục', true);

      enhTableHead.innerHTML = '<tr><th>Lỗ cường hóa</th><th class="col-num">Tỉ lệ</th><th class="col-num">Nguyên liệu / lần</th><th class="col-num">Vàng / lần</th><th class="col-num">TB / P90</th><th>Kết quả</th></tr>';
      enhTableBody.innerHTML = rows.join('');
      enhNote.innerHTML = '<strong>Bản vá mới nhất:</strong> Cả <strong>Lỗ 8</strong> và <strong>Lỗ 9</strong> đều kiểm tra tỉ lệ thật <strong>50%</strong> (không còn lỗi lỗ 8 lên 100%). Chi phí tạo <strong>1 Hematite (#1423)</strong> là 5× SPL C1 + 50M vàng (100%). Khi ép viên pha lê thứ 8 trên đồ 9 sao, hệ thống yêu cầu mở sẵn lỗ cường hóa.';
    }
  }

  enhModeBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      enhModeBtns.forEach(function (b) { b.classList.remove('is-active'); });
      btn.classList.add('is-active');
      enhMode = btn.getAttribute('data-enh-mode');
      populateEnhSelects();
      renderEnhance();
    });
  });
  enhFrom.addEventListener('change', function () {
    if (parseInt(enhTo.value, 10) <= parseInt(enhFrom.value, 10)) {
      enhTo.value = String(Math.min(getEnhMax(), parseInt(enhFrom.value, 10) + 1));
    }
    renderEnhance();
  });
  enhTo.addEventListener('change', renderEnhance);
  populateEnhSelects();
  renderEnhance();

  // ==================== TAB 2: PORATA BT1-BT4 ====================
  var BT_UPGRADES = [
    null,
    { label: 'BT1 → BT2 (#921)', shardName: 'Mảnh vỡ BT (#933)', full: 9999, fail: 99, gold: 200e6, gem: 1000, rate: 50 },
    { label: 'BT2 → BT3 (#1819)', shardName: 'Mảnh vỡ BT3 (#1820)', full: 20000, fail: 200, gold: 200e6, gem: 1000, rate: 50 },
    { label: 'BT3 → BT4 (#1930)', shardName: 'Mảnh vỡ BT4 (#1931)', full: 30000, fail: 300, gold: 500e6, gem: 2000, rate: 40 }
  ];
  var BT_ROLLS = {
    2: { label: 'Mở CS BT2 (#921)', hon: 200, da: 1, gem: 1000, rate: 45, lines: '1 dòng (5%–15%)' },
    3: { label: 'Mở CS BT3 (#1819)', hon: 99, da: 1, gem: 1000, rate: 30, lines: '2 dòng (5%–15%, có thể trùng)' },
    4: { label: 'Mở CS BT4 (#1930)', hon: 99, da: 2, gem: 2000, rate: 35, lines: '30% 3 dòng / 70% 2 dòng (8%–18%, không trùng)' }
  };

  var btFrom = document.getElementById('btFrom');
  var btTo = document.getElementById('btTo');
  var btRollTier = document.getElementById('btRollTier');
  var btRollCount = document.getElementById('btRollCount');
  var btUseLock = document.getElementById('btUseLock');
  var btMetrics = document.getElementById('btMetrics');
  var btTableBody = document.getElementById('btTableBody');

  function renderPorata() {
    var cur = parseInt(btFrom.value, 10);
    var tgt = parseInt(btTo.value, 10);
    if (tgt < cur) {
      tgt = cur;
      btTo.value = String(tgt);
    }
    var rollTier = parseInt(btRollTier.value, 10);
    var rollSuccessTarget = Math.max(1, Math.min(20, parseInt(btRollCount.value, 10) || 1));
    btRollCount.value = String(rollSuccessTarget);
    var useLock = btUseLock.checked && rollTier === 4;

    var startStep = Math.max(1, cur);
    var totGold = 0;
    var totGem = 0;
    var totHon = 0;
    var totDa = 0;
    var totGoldP90 = 0;
    var totGemP90 = 0;
    var totHonP90 = 0;
    var totDaP90 = 0;
    var shardParts = [];
    var rows = [];

    if (cur === 0 && tgt >= 1) {
      rows.push(
        '<tr>'
        + '<td>Khởi tạo BT1 (#454)</td>'
        + '<td>Mua / sở hữu Bông tai Porata cấp 1 (#454)</td>'
        + '<td class="col-num">100%</td>'
        + '<td>—</td>'
        + '<td class="col-num">1 / 1</td>'
        + '</tr>'
      );
    }

    for (var tier = startStep; tier < tgt; tier++) {
      var up = BT_UPGRADES[tier];
      var ex = expectedAttempts(up.rate, 0);
      var p90 = p90Attempts(up.rate, 0);
      var expShards = up.full + Math.max(0, ex - 1) * up.fail;
      var p90Shards = up.full + Math.max(0, p90 - 1) * up.fail;
      totGold += ex * up.gold;
      totGem += ex * up.gem;
      totGoldP90 += p90 * up.gold;
      totGemP90 += p90 * up.gem;
      shardParts.push(fmtInt(Math.ceil(expShards)) + ' ' + up.shardName.replace('Mảnh vỡ ', 'Mảnh '));
      rows.push(
        '<tr' + (tier === 3 ? ' class="calc-row-hl"' : '') + '>'
        + '<td><strong>' + escHtml(up.label) + '</strong></td>'
        + '<td>' + fmtInt(up.full) + ' ' + escHtml(up.shardName) + ' + ' + fmtGold(up.gold) + ' + ' + fmtInt(up.gem) + ' ngọc</td>'
        + '<td class="col-num">' + up.rate + '%</td>'
        + '<td>-' + fmtInt(up.fail) + ' mảnh, mất vàng &amp; ngọc</td>'
        + '<td class="col-num">' + fmtAttempts(ex) + ' / ' + p90 + ' <span style="font-size:11px;color:var(--ink-muted);">(' + fmtInt(Math.ceil(expShards)) + '–' + fmtInt(p90Shards) + ' mảnh)</span></td>'
        + '</tr>'
      );
    }

    if (rollTier > 0 && BT_ROLLS[rollTier]) {
      var rl = BT_ROLLS[rollTier];
      var rEx = expectedAttempts(rl.rate, 0) * rollSuccessTarget;
      var rP90 = rollSuccessTarget === 1 ? p90Attempts(rl.rate, 0) : negBinomP90(rollSuccessTarget, rl.rate / 100);
      totHon += rEx * rl.hon;
      totDa += rEx * rl.da;
      totGem += rEx * rl.gem;
      totHonP90 += rP90 * rl.hon;
      totDaP90 += rP90 * rl.da;
      totGemP90 += rP90 * rl.gem;

      var lockNote = (rollTier === 4 && useLock) ? (' + ' + rollSuccessTarget + ' Khóa #1932') : '';
      rows.push(
        '<tr class="calc-row-hl">'
        + '<td><strong>' + escHtml(rl.label) + (rollSuccessTarget > 1 ? ' ×' + rollSuccessTarget : '') + '</strong></td>'
        + '<td>' + rl.hon + ' Hồn BT (#934) + ' + rl.da + ' Đá XL (#935) + ' + fmtInt(rl.gem) + ' ngọc' + escHtml(lockNote) + '</td>'
        + '<td class="col-num">' + rl.rate + '%</td>'
        + '<td>Mất hết Hồn, Đá XL &amp; ngọc' + (rollTier === 4 && useLock ? ' (<strong>giữ #1932</strong>)' : '') + '</td>'
        + '<td class="col-num">' + fmtAttempts(rEx) + ' / ' + rP90 + '</td>'
        + '</tr>'
      );
    }

    if (!rows.length) {
      rows.push('<tr><td colspan="5" style="text-align:center;color:var(--ink-muted);">Chọn mục tiêu cao hơn hoặc bật dự toán roll chỉ số để xem bảng tính.</td></tr>');
    }

    var metricsHtml = '';
    metricsHtml += metricCard('Tổng Vàng dự kiến', totGold > 0 ? fmtGold(totGold) : '0', totGoldP90 > 0 ? 'P90: ' + fmtGold(totGoldP90) : 'Roll CS không tốn vàng', false);
    metricsHtml += metricCard('Tổng Ngọc dự kiến', fmtInt(Math.ceil(totGem)) + ' ngọc', 'P90: ' + fmtInt(totGemP90) + ' ngọc', true);
    metricsHtml += metricCard('Hồn BT & Đá Xanh Lam', fmtInt(Math.ceil(totHon)) + ' Hồn · ' + fmtInt(Math.ceil(totDa)) + ' Đá', totHonP90 > 0 ? ('P90: ' + fmtInt(totHonP90) + ' Hồn · ' + fmtInt(totDaP90) + ' Đá') : 'Chưa bật roll chỉ số', false);
    if (shardParts.length > 0) {
      metricsHtml += metricCard('Mảnh Vỡ (kỳ vọng TB)', shardParts.length + ' loại mảnh', shardParts.join(' · '), false);
    } else if (rollTier === 4 && useLock) {
      metricsHtml += metricCard('Khóa Chỉ Số BT4 (#1932)', rollSuccessTarget + ' cái', 'Chỉ tiêu hao khi roll thành công', true);
    } else {
      metricsHtml += metricCard('Khóa Chỉ Số BT4 (#1932)', 'Không dùng', 'Tùy chọn khi roll BT4', false);
    }

    btMetrics.innerHTML = metricsHtml;
    btTableBody.innerHTML = rows.join('');
  }

  [btFrom, btTo, btRollTier, btRollCount, btUseLock].forEach(function (el) {
    el.addEventListener('change', renderPorata);
    el.addEventListener('input', renderPorata);
  });
  renderPorata();

  // ==================== TAB 3: TASKS 0-35 & BOSS LOOKUP ====================
  var LOOKUP_DATA = [
    // Main Tasks 0..35
    { cat: 'task', title: 'NV 0: Nhiệm vụ đầu tiên', badge: 'NV Chính', map: '39/40/41 → 21/22/23', hp: '—', aura: '—', drops: '500 SM, 500 TN', tip: 'Ra vách núi x≥635, về nhà gặp Ông, mở rương lấy đồ, hái đậu thần rồi báo cáo.' },
    { cat: 'task', title: 'NV 1: Nhiệm vụ tập luyện', badge: 'NV Chính', map: 'Làng 0/7/14', hp: 'Mộc nhân', aura: '—', drops: '2.000 SM/TN, 200K vàng', tip: 'Đánh 5 Mộc nhân rồi quay lại báo cáo Ông.' },
    { cat: 'task', title: 'NV 2: Nhiệm vụ tìm thức ăn', badge: 'NV Chính', map: 'Đồi 1/8/15', hp: 'Quái sơ cấp', aura: '—', drops: '2.700 SM/TN, 300K vàng, Đùi gà nướng (#74)', tip: 'Nhặt 10 Đùi gà (#73) rồi báo cáo Ông.' },
    { cat: 'task', title: 'NV 3: Nhiệm vụ sao băng', badge: 'NV Chính', map: 'Vách núi 39/40/41', hp: '—', aura: '—', drops: '5.000 SM/TN, 400K vàng', tip: 'Cộng tiềm năng 1 lần, nhặt Đứa bé (#78) mang về nhà.' },
    { cat: 'task', title: 'NV 4: Nhiệm vụ thử thách (Trái Đất)', badge: 'NV Chính', map: 'Thung lũng tre', hp: 'Quái mẹ', aura: '—', drops: '9.500 SM/TN, 500K vàng', tip: 'Diệt 3 Khủng long mẹ, 3 Lợn lòi mẹ, 3 Quỷ đất mẹ.' },
    { cat: 'task', title: 'NV 5: Nhiệm vụ thử thách (Namếc)', badge: 'NV Chính', map: 'Thị trấn Moori', hp: 'Quái mẹ', aura: '—', drops: '23.000 SM/TN, 500K vàng', tip: 'Diệt 3 Lợn lòi mẹ, 3 Khủng long mẹ, 3 Quỷ đất mẹ.' },
    { cat: 'task', title: 'NV 6: Nhiệm vụ thử thách (Xayda)', badge: 'NV Chính', map: 'Làng Plant', hp: 'Quái mẹ', aura: '—', drops: 'SM/TN theo bản vá, 500K vàng', tip: 'Diệt 3 Quỷ đất mẹ, 3 Khủng long mẹ, 3 Lợn lòi mẹ.' },
    { cat: 'task', title: 'NV 7: Nhiệm vụ giải cứu', badge: 'NV Chính', map: '3/11/17 → 0/7/14', hp: 'Quái bay', aura: '—', drops: '4.000 SM/TN, 500K vàng, 75× Capsule (#193)', tip: 'Đạt 16.000 SM, diệt 20 quái bay, nói chuyện Bunma/Dende/Appule.' },
    { cat: 'task', title: 'NV 8: Nhiệm vụ tìm ngọc', badge: 'NV Chính', map: '1/8/15', hp: '—', aura: '—', drops: '4.500 SM/TN, 500K vàng', tip: 'Đạt 40.000 SM (đã vá không còn tự pass khi vào làng), tìm viên Ngọc 7 sao.' },
    { cat: 'task', title: 'NV 9: Nhiệm vụ bái sư', badge: 'NV Chính', map: '5 / 13 / 20', hp: '—', aura: '—', drops: '5.000 SM/TN, 500K vàng', tip: 'Đến Đảo Kame / Đảo Guru / Vách núi đen gặp Sư phụ hành tinh.' },
    { cat: 'task', title: 'NV 10: Nhiệm vụ thử sức', badge: 'NV Chính', map: '5 / 13 / 20', hp: 'Ốc mượn hồn / Ốc sên / Heo Xayda mẹ', aura: '—', drops: '5.500 SM/TN, 500K vàng, 1 Sách kỹ năng (#94/#101/#108)', tip: 'Đạt 200.000 SM, diệt 10 quái thử sức rồi trả NV cho Sư phụ.' },
    { cat: 'task', title: 'NV 11: Gia tăng sức mạnh', badge: 'NV Chính', map: 'Tự do → Nhà', hp: '—', aura: '—', drops: '6.000 SM/TN, 500K vàng', tip: 'Lần lượt đạt 500K / 550K / 600K SM (đã vá lỗi pass sớm ở 40K SM), về báo Ông.' },
    { cat: 'task', title: 'NV 12: Nhiệm vụ xin phép', badge: 'NV Chính', map: 'Nhà 21/22/23 → Sư phụ', hp: '—', aura: '—', drops: '6.500 SM/TN, 500K vàng', tip: 'Về nhà xin phép Ông rồi quay lại báo cáo Sư phụ.' },
    { cat: 'task', title: 'NV 13: Gia nhập bang hội', badge: 'NV Chính', map: 'Đảo Kame (5)', hp: '—', aura: '—', drops: '7.000 SM/TN, 500K vàng', tip: 'Bắt buộc vào hoặc tạo bang hội thật (đã vá bug bỏ qua bang) để không kẹt NV 14–15.' },
    { cat: 'task', title: 'NV 14: Bang hội đầu tiên', badge: 'NV Chính', map: '27 / 31 / 35', hp: 'Heo rừng / da xanh / Xayda', aura: '—', drops: '7.500 SM/TN, 500K vàng', tip: 'Diệt 30 con mỗi loại khi đã có bang; đứng cùng ≥2 thành viên bang tính ×2!' },
    { cat: 'task', title: 'NV 15: Bang hội thứ 2', badge: 'NV Chính', map: '30 / 34 / 38', hp: 'Bulon / Ukulele / Quỷ mập', aura: '—', drops: '8.000 SM/TN, 500K vàng', tip: 'Diệt 30 con mỗi loại cùng bang; đứng cùng ≥2 thành viên bang tính ×2.' },
    { cat: 'task', title: 'NV 16: Tiêu diệt quái vật', badge: 'NV Chính', map: '6 / 10 / 19', hp: 'Tambourine / Drum / Akkuman', aura: '—', drops: '8.500 SM/TN, 500K vàng', tip: 'Mỗi con 1 lần rồi quay lại báo cáo Sư phụ.' },
    { cat: 'task', title: 'NV 17: Giúp đỡ Cui', badge: 'NV Chính', map: 'Map 19', hp: '—', aura: '—', drops: '9.000 SM/TN, 500K vàng', tip: 'Vào map 19 và nói chuyện với NPC Cui (npc 12).' },
    { cat: 'task', title: 'NV 18: Nhiệm vụ bất khả thi', badge: 'NV Chính', map: 'Nappa (63–77)', hp: 'Quái Nappa', aura: '—', drops: '9.500 SM/TN, 500K vàng', tip: 'Diệt 500 Nappa, 400 Soldier, 300 Appule, 200 Raspberry, 100 Thằn lằn xanh.' },
    { cat: 'task', title: 'NV 19: Tìm diệt đệ tử', badge: 'NV Chính', map: '63–77', hp: 'Kuku 500K / MĐĐ 1M / Rambo 1.5M', aura: '—', drops: '10.000 SM/TN, 500K vàng', tip: 'Săn đủ 3 boss Kuku, Mập Đầu Đinh, Rambo (đã vá không cho OngGohan skip sai).' },
    { cat: 'task', title: 'NV 20: Tiểu đội sát thủ', badge: 'NV Chính', map: '79, 81–83', hp: '25M → 50M', aura: '—', drops: '10.500 SM/TN, 500K vàng', tip: 'Đạt 600M SM, hạ Số 4, Số 3, Số 2, Số 1 và Tiểu Đội Trưởng.' },
    { cat: 'task', title: 'NV 21: Chạm trán Fide đại ca', badge: 'NV Chính', map: 'Map 80', hp: '10M → 20M → 30M', aura: '—', drops: '11.000 SM/TN, 500K vàng', tip: 'Đạt 2 tỷ SM, hạ đủ 3 pha Fide Đại Ca.' },
    { cat: 'task', title: 'NV 22: Chú bé đến từ tương lai', badge: 'NV Chính', map: '5 → 102', hp: 'Xên con cấp 1', aura: '—', drops: '11.500 SM/TN, 500K vàng', tip: 'Báo Ông → Ca Lích → Quy Lão → Bunma TL → diệt 1.000 Xên con cấp 1.' },
    { cat: 'task', title: 'NV 23: Robot sát thủ lần 1', badge: 'NV Chính', map: '93 / 94 / 96', hp: 'A19 1M / Dr.Kôrê 2M', aura: '—', drops: '12.000 SM/TN, 500K vàng', tip: 'Vào map 93, săn Android 19 & Dr.Kôrê (spawn 93, 94, 96), diệt 900 Xên con cấp 3.' },
    { cat: 'task', title: 'NV 24: Robot sát thủ lần 2', badge: 'NV Chính', map: 'Map 104', hp: 'A14 4M / A15 5M / A13 3M', aura: '—', drops: '12.500 SM/TN, 500K vàng', tip: 'Hạ đủ bộ ba Android 15, 14, 13 tại map 104 rồi gặp Bunma TL.' },
    { cat: 'task', title: 'NV 25: Robot sát thủ lần 3', badge: 'NV Chính', map: '97–99', hp: 'Pic 10M / Poc 15M / KK 20M', aura: '—', drops: '5M SM/TN, 10M vàng, 50 ngọc', tip: 'Vào map 97, hạ Póc, Píc, King Kong và 800 Xên con cấp 5.' },
    { cat: 'task', title: 'NV 26: Chạm trán Xên bọ hung', badge: 'NV Chính', map: 'Map 100', hp: '50M → 100M → 150M', aura: '—', drops: '10M SM/TN, 20M vàng, 100 ngọc', tip: 'Hạ 3 pha Xên Bọ Hung và diệt 700 Xên con cấp 8.' },
    { cat: 'task', title: 'NV 27: Cuộc dạo chơi của Xên', badge: 'NV Chính', map: 'Map 103', hp: 'SBH 150M→200M', aura: 'Aura 50% HP', drops: '20M SM/TN, 30M vàng, 150 ngọc', tip: 'SĐ gốc ≥10K (đã vá không bypass qua Karin), nhặt 50 Capsule kì bí (#380), hạ 7 Xên Con + SBH.' },
    { cat: 'task', title: 'NV 28: Cuộc đối đầu không cân sức', badge: 'NV Chính', map: '114–120', hp: '20M → 100M', aura: '—', drops: '30M SM/TN, 50M vàng, 200 ngọc, 1 TV (#457)', tip: 'Gặp Ôsin, hạ mỗi boss (Drabura, Pui Pui 1/2, Yacôn, Drabura 2, Mabư) đúng 10 lần.' },
    { cat: 'task', title: 'NV 29: Chinh Phục Vùng Đất Lạnh', badge: 'NV Chính', map: 'Cold 105–110 (Boss 110)', hp: 'Cooler 200M → 500M', aura: '—', drops: '50M SM/TN, 100M vàng, 200 ngọc, 2 TV', tip: 'Đạt 20 tỷ SM, diệt 10.000 quái Cold, săn Cooler tại Hang Băng (map 110)!' },
    { cat: 'task', title: 'NV 30: Thánh Địa & Black Goku', badge: 'NV Chính', map: '156–159 / 92–102', hp: 'Black Goku 500M → 2B', aura: '—', drops: '100M SM/TN, 200M vàng, 300 ngọc, 3 TV', tip: 'Đạt 30 tỷ SM, farm 12.000 quái up Porata rồi hạ Black Goku, báo Bunma TL (102).' },
    { cat: 'task', title: 'NV 31: Hành Tinh Bill & SSJ Broly', badge: 'NV Chính', map: 'Map 154 / 164 / Cold', hp: 'SSJ Broly 1B → 2B', aura: '—', drops: '200M SM/TN, 300M vàng, 500 ngọc, 3 TV', tip: 'Đạt 45 tỷ SM, farm 14.000 quái, hạ SSJ Broly tại map 154, báo Whis.' },
    { cat: 'task', title: 'NV 32: Phòng Thí Nghiệm Myuu', badge: 'NV Chính', map: 'Map 165 / 166', hp: 'Baby 2B × 3 pha', aura: '—', drops: '300M SM/TN, 500M vàng, 500 ngọc, 5 TV', tip: 'Đạt 60 tỷ SM, diệt 15.000 quái map 165, hạ 3 pha Baby (166), báo Dr. Myuu.' },
    { cat: 'task', title: 'NV 33: Phá Vỡ Hành Tinh Ngục Tù', badge: 'NV Chính', map: 'Map 155', hp: 'Cumber 500M→2B · Fu 1.5B', aura: 'Cumber #2 / Fu khiên', drops: '500M SM/TN, 1 tỷ vàng, 1.000 ngọc, 5 TV', tip: 'Đạt 75 tỷ SM, farm 16.000 quái map 155, hạ Cumber & Fu Ngục Tù, báo Whis (154).' },
    { cat: 'task', title: 'NV 34: Heeters & Căn Cứ Red Ribbon', badge: 'NV Chính', map: '108–110, 151, 165, 166', hp: '1B → 2B', aura: 'Cell Max pha 2', drops: '1 tỷ SM/TN, 1 tỷ vàng, 1.500 ngọc, 8 TV', tip: 'Đạt 95 tỷ SM, hạ Elec, Gamma 1/2, Cell Max, Black Fide rồi báo Granola (108).' },
    { cat: 'task', title: 'NV 35: Đỉnh Cao Cây Vũ Trụ', badge: 'NV Chính', map: '160–163 (Fu map 163)', hp: 'Janemba 1.2B · Dark King Fu 2B', aura: '—', drops: '2 tỷ SM/TN, 2 tỷ vàng, 2.000 ngọc, 10 TV', tip: 'Đạt 110 tỷ SM, farm 20.000 quái 160–163, hạ Super Janemba & Dark King Fu (map 163), báo Bardock (160).' },

    // Story Bosses
    { cat: 'story-boss', title: 'Kuku / Mập Đầu Đinh / Rambo', badge: 'Story Boss', map: '68–72 / 63–67 / 74–77', hp: '500K / 1M / 1.5M', aura: 'Không', drops: 'Vàng 20K–30K (100%), 80% NR 5–7s', tip: 'Spawn 5 con/loại, hồi sinh 10 phút.' },
    { cat: 'story-boss', title: 'Tiểu Đội Sát Thủ (Nappa & Namek)', badge: 'Story Boss', map: '79,81–83 / 7–13,25,33,34,43', hp: '25M–50M / 2.5M–5M', aura: 'Không', drops: 'Nappa: NR 5–7s · Namek: Ngọc xanh + CT (#429–433) + NR6/7s', tip: 'Spawn cùng cả đội, hồi sinh 5 phút.' },
    { cat: 'story-boss', title: 'Fide Đại Ca (3 pha)', badge: 'Story Boss', map: 'Map 80', hp: '10M → 20M → 30M', aura: 'Không', drops: 'Vàng 20K–30K, 80% NR 5–7s, +5 Point', tip: 'Hồi sinh 10 phút. Mốc NV 21.' },
    { cat: 'story-boss', title: 'Xên Bọ Hung & Siêu Bọ Hung', badge: 'Story Boss', map: 'Map 100 / Map 103', hp: '50M→150M / 150M→200M', aura: 'SBH aura tại 50% HP', drops: 'SBH: 5% Đồ TL, 30% đồ 1–6s, 80% NR 2–7s', tip: 'Xên hút 2% HP người chơi; SBH gọi 7 Xên Con & tự sát khi chết.' },
    { cat: 'story-boss', title: 'Cooler (2 pha)', badge: 'Story Boss', map: 'Map 110 (Hang Băng)', hp: '200M → 500M', aura: 'Không', drops: '5% Đồ TL, 5% đồ 1–6s, 80% NR 2–7s', tip: 'Hồi sinh 30 phút. Chỉ spawn map 110!' },
    { cat: 'story-boss', title: 'Black Goku (2 pha)', badge: 'Story Boss', map: '92–94, 96–100, 102', hp: '500M → 2B', aura: 'Không', drops: '5% Đồ TL, 5% đồ sao, 10% NR / Nhẫn #992', tip: 'Pha 2 giảm 50% sát thương nhận vào; hồi sinh 5 phút.' },
    { cat: 'story-boss', title: 'Cumber (3 pha) & Fu Ngục Tù', badge: 'Story Boss', map: 'Map 155', hp: 'Cumber 500M→2B · Fu 1.5B', aura: 'Cumber pha 2 tại 50% HP', drops: 'Cumber 15% Đá +10 · Fu 3–5 TV & 25% Đá +10 (cờ)', tip: 'Fu bật khiên dưới 50% HP.' },
    { cat: 'story-boss', title: 'Baby (3 pha) & Gamma 1–2', badge: 'Story Boss', map: 'Map 166', hp: 'Baby 2B×3 · Gamma 1B×2', aura: 'Không', drops: 'Baby: 10% TL, 1% CT Baby, 1–3 TV · Gamma: TV + buff c2', tip: 'Baby chịu ~35% dmg trước giáp.' },
    { cat: 'story-boss', title: 'SSJ Broly (2 pha)', badge: 'Story Boss', map: 'Map 154', hp: '1B → 2B', aura: 'Không', drops: 'Mảnh khỉ Oozaru (#1791–1793), 1–5 TV', tip: 'Pha 2 giảm 30% sát thương nhận vào.' },
    { cat: 'story-boss', title: 'Heeters (Oil, Maki, Gas, Elec)', badge: 'Story Boss', map: '108–110, 152', hp: '600M / 750M / 1.2B / 1.5B', aura: 'Gas hồi 30% HP ≤50%', drops: 'NR 1–3s, 1–2 TV, Gas 15% Đá +10 (cờ)', tip: 'Hồi sinh 15 phút.' },
    { cat: 'story-boss', title: 'Cell Max & Black Fide', badge: 'Story Boss', map: '151, 165', hp: '2B / 2B', aura: 'Cell Max pha 2', drops: '2 TV, 8% CT nhí/Fide vàng, 20–25% Đá +10 (cờ)', tip: 'Hồi sinh 15 phút. Thuộc NV 34.' },
    { cat: 'story-boss', title: 'Super Janemba & Dark King Fu', badge: 'Story Boss', map: '161–163 / Map 163', hp: '1.2B / 2B', aura: 'Không', drops: '1–3 TV, Dark King Fu 35% rơi 1–2 Đá +10 (cờ)', tip: 'Fu thưởng điểm theo % HP đóng góp.' },
    { cat: 'story-boss', title: 'Golden Frieza (21h) + 5 DeathBeam', badge: 'Story Boss', map: 'Map 6', hp: '1B (DB 500 HP)', aura: 'Pha 2 tại 50% HP', drops: 'Mỗi con rơi 100% CT Fide Vàng (#629, 20d)', tip: 'Trần 50M/đòn; tổng 6× CT Fide Vàng mỗi lượt.' },
    { cat: 'story-boss', title: 'Mabư 12h & Mabư 14h (Kid Bư)', badge: 'Story Boss', map: '114–120 / 127–128', hp: '20M→100M / 50M→150M', aura: 'Không', drops: '1% TL, 10% NR 2–7s, điểm fightMabu', tip: 'Kid Bư bắt buộc kết liễu bằng Quả Cầu Kênh Khi!' },

    // 4 Super Bosses (193 / 197 / 200)
    { cat: 'super-boss', title: 'Ultimate Hearts (-963)', badge: 'Siêu Boss 193', map: 'Map 193 (Lõi Hủy Diệt)', hp: '1.8B (dame 150K)', aura: '3 lớp: #290 → #292', drops: '2–3 TV, 35% Túi NR Băng, CT #1888 (5% VV/15% 7d), 30% Đá +10', tip: 'Trần 4.0M (5.4M THD 5p). ≤30% HP bật Khiên 40 hits; vỡ x1.5 dmg trong 10s!' },
    { cat: 'super-boss', title: 'Broly Super (-960)', badge: 'Siêu Boss 197', map: 'Map 197 (Bình Oxy #1993)', hp: '3 pha: 900M → 1.4B → 1.9B', aura: '3 lớp: #291 → #287 → #286', drops: '2–4 TV, 50% Túi NR Băng, CT Broly (6% VV/18% 7d), 35% Đá +10', tip: 'Trần 3.5M (4.725M THD 5p). Chỉ rơi đồ khi hạ xong pha 3.' },
    { cat: 'super-boss', title: 'Gogeta UI-Ego (-961)', badge: 'Siêu Boss 200', map: 'Map 200 (Cung Điện Tối Thượng)', hp: '2.0B (dame 200K)', aura: '3 lớp: #285 → #294', drops: '3–5 TV, 50% NR Băng, CT Gogeta, 40% Mảnh BT4 #1931 + 15% Khóa #1932 + 35% Mảnh ĐTS (cờ)', tip: 'Trần 4.5M (6.075M THD 5p). Luân phiên mỗi 20s thế UI né 25% (THD 4p xuyên né).' },
    { cat: 'super-boss', title: 'Vegito Ultra Ego (-962)', badge: 'Siêu Boss 200', map: 'Map 200 (Cung Điện Tối Thượng)', hp: '2.1B (dame 210K)', aura: '3 lớp: #288 → #286', drops: '3–5 TV, 50% NR Băng, CT Vegito, 40% Mảnh BT4 #1931 + 15% Khóa #1932 + 35% Mảnh ĐTS (cờ)', tip: 'Trần 4.5M (6.075M THD 5p). ≤35% HP bật Khiên Tím 35 hits (lọt 30%).' },

    // World Boss, Guild Boss, Endless Tower
    { cat: 'endgame-boss', title: 'World Boss Liên Khu (5 Boss -988..-992)', badge: 'Liên Khu', map: 'Xoay vòng 105–110', hp: '20B → 1.5T (2B/người online)', aura: '9 khiên phase (90%→10%)', drops: '0 TV · Rương Đồng/Bạc/Vàng/HT (#1968–1971), 50 Xu Codex, Mảnh BH SKH/BT4', tip: 'Lịch T3/T5/CN 20:30–21:00. Trần 4.5M; tân thủ <15B SM nhận Heroic Aura +100% HP.' },
    { cat: 'endgame-boss', title: 'Boss Bang Hội 7 Tầng (-980..-986)', badge: 'Guild Boss', map: 'Map 153 (khu theo bang)', hp: 'Tổng 47.0B (1.0B → 20.0B)', aura: 'Khiên 15–25 hits/thanh', drops: 'EXP Bang, Xu #1911 (100→800), Ngọc (0→100)', tip: '2 lượt/ngày × 120s, cần ở bang ≥2 ngày. Thưởng tuần cần ≥1% tổng dmg hoặc ≥50M dmg.' },
    { cat: 'endgame-boss', title: 'Tháp Vô Tận 100 Tầng (-970..-979)', badge: 'Tháp 100T', map: 'Sảnh 167 · Tầng 169–173', hp: 'F10 25M → F100 2.05B', aura: 'Khiên F50+ (15→70 hits)', drops: 'Mảnh Set Hủy Diệt #1909, Xu Tháp #1911, Huy hiệu F50/F100', tip: '3 lượt free + 2 vé #1912/ngày. Party tối đa 4 người. Trần 6M từ F70+ (THD 5p +35%).' },

    // BigBoss
    { cat: 'big-boss', title: 'Hirudegarn (BigBoss)', badge: 'BigBoss', map: 'Sự kiện Hirudegarn', hp: '3 pha (lvMob 0→1→2→3)', aura: 'Trần 1% HP hiện tại/đòn', drops: '960K vàng/pha, 20% Quả Trứng #568, 20% Bình #1795, 2.5% Áo TL', tip: 'Chuyển pha 5s, hồi sinh 600s sau khi chết hoàn toàn.' },
    { cat: 'big-boss', title: 'Gấu Tướng Cướp (BigBoss)', badge: 'BigBoss', map: 'Phó bản / Khu bang', hp: 'Giảm 95% dmg nhận vào', aura: 'Đánh 19.99M dmg / 300ms', drops: 'Chia 50 Capsule Bang theo % sát thương', tip: 'Cần phối hợp đông người và canh hồi máu / khiên.' },
    { cat: 'big-boss', title: 'Máy Đo Sức Mạnh (BigBoss)', badge: 'BigBoss', map: 'Sân tập', hp: 'Tự hồi đầy mỗi 1s', aura: '—', drops: 'Mỗi 10M tổng dmg = +10 điểm Máy Đấm', tip: 'Dùng để test sát thương tối đa bộ trang bị, SKH & BT4.' }
  ];

  var lkCat = 'all';
  var lookupSearch = document.getElementById('lookupSearch');
  var lookupCount = document.getElementById('lookupCount');
  var lookupResults = document.getElementById('lookupResults');
  var lkBtns = Array.prototype.slice.call(document.querySelectorAll('[data-lk-cat]'));

  function normText(s) {
    return String(s).toLowerCase()
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
      .replace(/đ/g, 'd');
  }

  function renderLookup() {
    var q = normText((lookupSearch.value || '').trim());
    var filtered = LOOKUP_DATA.filter(function (item) {
      if (lkCat !== 'all' && item.cat !== lkCat) return false;
      if (!q) return true;
      var hay = normText(item.title + ' ' + item.badge + ' ' + item.map + ' ' + item.hp + ' ' + item.aura + ' ' + item.drops + ' ' + item.tip);
      return hay.indexOf(q) !== -1;
    });

    lookupCount.textContent = filtered.length + ' kết quả';
    if (!filtered.length) {
      lookupResults.innerHTML = '<div class="calc-empty" style="grid-column:1 / -1;">Không tìm thấy mục nào khớp từ khóa. Thử tìm ngắn hơn như <em>NV 29</em>, <em>Cooler</em>, <em>193</em>, <em>Đá +10</em>.</div>';
      return;
    }

    lookupResults.innerHTML = filtered.map(function (it) {
      var linkHref = it.cat === 'task' ? 'bai-viet.php?id=136' : 'bai-viet.php?id=137';
      var linkLabel = it.cat === 'task' ? 'Xem Bài #136' : 'Xem Bài #137';
      var auraHtml = (it.aura && it.aura !== '—' && it.aura !== 'Không')
        ? '<div class="calc-entry-meta"><strong>Cơ chế / Hào quang:</strong> ' + escHtml(it.aura) + '</div>'
        : '';
      return '<article class="calc-entry">'
        + '<div class="calc-entry-head">'
        + '<span class="calc-entry-title">' + escHtml(it.title) + '</span>'
        + '<span class="calc-tag">' + escHtml(it.badge) + '</span>'
        + '</div>'
        + '<div class="calc-entry-meta"><strong>Map:</strong> ' + escHtml(it.map) + (it.hp !== '—' ? ' · <strong>HP:</strong> ' + escHtml(it.hp) : '') + '</div>'
        + auraHtml
        + '<div class="calc-entry-meta"><strong>Thưởng / Drop:</strong> ' + escHtml(it.drops) + '</div>'
        + '<div class="calc-entry-meta">' + escHtml(it.tip) + '</div>'
        + '<div class="calc-entry-foot"><span>Dữ liệu đối chiếu code</span><a class="calc-inline-link" href="' + linkHref + '">' + linkLabel + '</a></div>'
        + '</article>';
    }).join('');
  }

  lkBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      lkBtns.forEach(function (b) { b.classList.remove('is-active'); });
      btn.classList.add('is-active');
      lkCat = btn.getAttribute('data-lk-cat');
      renderLookup();
    });
  });
  lookupSearch.addEventListener('input', renderLookup);
  renderLookup();

  // ==================== TAB 4: TRAINING ARMOR 1-6 ====================
  var ARMORS = [
    { lv: 1, ids: '#529 / #534', pct: 10 },
    { lv: 2, ids: '#530 / #535', pct: 20 },
    { lv: 3, ids: '#531 / #536', pct: 30 },
    { lv: 4, ids: '#1716', pct: 40 },
    { lv: 5, ids: '#1869', pct: 50 },
    { lv: 6, ids: '#1904', pct: 60 }
  ];

  var armorState = 'bag';
  var armorStateBtns = Array.prototype.slice.call(document.querySelectorAll('[data-armor-state]'));
  var armorLevel = document.getElementById('armorLevel');
  var armorBaseSd = document.getElementById('armorBaseSd');
  var armorMinutes = document.getElementById('armorMinutes');
  var armorMinLabel = document.getElementById('armorMinLabel');
  var armorMetrics = document.getElementById('armorMetrics');
  var armorTip = document.getElementById('armorTip');
  var armorCompareBody = document.getElementById('armorCompareBody');
  var g6Attempts = document.getElementById('g6Attempts');
  var g6IncludeShop = document.getElementById('g6IncludeShop');
  var g6Metrics = document.getElementById('g6Metrics');

  function formatDurationMin(mins) {
    if (mins <= 0) return '0 phút';
    var h = Math.floor(mins / 60);
    var m = mins % 60;
    if (h === 0) return m + ' phút';
    return h + ' giờ ' + (m > 0 ? m + ' phút' : '');
  }

  function renderArmor() {
    var lv = parseInt(armorLevel.value, 10);
    var a = ARMORS[lv - 1];
    var baseSd = Math.max(0, parseInt(armorBaseSd.value, 10) || 100000);
    var mins = Math.max(0, Math.min(1000, parseInt(armorMinutes.value, 10) || 0));
    armorMinLabel.textContent = fmtInt(mins);

    var isBag = (armorState === 'bag');
    var activeBuff = (isBag && mins > 0) ? a.pct : (isBag ? 0 : -a.pct);
    var effSd = Math.round(baseSd * (1 + activeBuff / 100));
    var remainingToCap = Math.max(0, 1000 - mins);

    var html = '';
    html += metricCard(
      isBag ? 'Buff Sức Đánh (cất túi)' : 'Giảm Sức Đánh (đang mặc)',
      (isBag ? (mins > 0 ? '+' + a.pct + '%' : '0% (hết phút)') : ('-' + a.pct + '%')),
      'Giáp Cấp ' + a.lv + ' (' + a.ids + ')',
      isBag && mins > 0
    );
    html += metricCard(
      'SĐ thực tế minh họa',
      fmtInt(effSd),
      'Từ gốc ' + fmtInt(baseSd),
      false
    );
    html += metricCard(
      isBag ? 'Thời gian hiệu lực còn lại' : 'Thời gian để đầy 1.000 phút',
      formatDurationMin(isBag ? mins : remainingToCap),
      (mins + ' / 1.000 phút tích trữ'),
      false
    );

    armorMetrics.innerHTML = html;

    var pctBar = Math.round((mins / 1000) * 100);
    if (isBag) {
      armorTip.className = 'calc-note calc-note-ok';
      armorTip.innerHTML = mins > 0
        ? ('<strong>Chế độ Săn Boss / PK:</strong> Tháo Giáp Cấp ' + a.lv + ' cất vào túi đang kích hoạt <strong>+' + a.pct + '% Sức Đánh</strong> và tiêu hao 1 phút mỗi 60s. <div class="calc-bar-track"><div class="calc-bar-fill" style="width:' + pctBar + '%;"></div></div>')
        : '<strong>Đã hết phút hiệu lực:</strong> Bạn cần mặc lại giáp lên người (ô slot 6) và đánh quái để nạp lại phút trước khi tháo ra nhận buff tăng SĐ.';
    } else {
      armorTip.className = 'calc-note';
      armorTip.innerHTML = '<strong>Chế độ Luyện Tập:</strong> Mặc Giáp Cấp ' + a.lv + ' giúp giảm <strong>' + a.pct + '% SĐ</strong> gây ra và tự nạp <strong>+1 phút mỗi 60s</strong> (khi đánh trong vòng 30s gần nhất), trần tối đa <strong>1.000 phút</strong>. <div class="calc-bar-track"><div class="calc-bar-fill" style="width:' + pctBar + '%;"></div></div>';
    }

    armorCompareBody.innerHTML = ARMORS.map(function (row) {
      return '<tr' + (row.lv === lv ? ' class="calc-row-hl"' : '') + '>'
        + '<td>Giáp Cấp ' + row.lv + '</td>'
        + '<td>' + escHtml(row.ids) + '</td>'
        + '<td class="col-num">-' + row.pct + '% SĐ</td>'
        + '<td class="col-num calc-good">+' + row.pct + '% SĐ</td>'
        + '<td class="col-num">1.000 phút</td>'
        + '</tr>';
    }).join('');
  }

  function renderG6() {
    var k = Math.max(1, Math.min(20, parseInt(g6Attempts.value, 10) || 2));
    g6Attempts.value = String(k);
    var includeShop = g6IncludeShop.checked;
    var gemPerTry = includeShop ? (10000 + 3 * 15000) : 10000;
    var probSuccess = (1 - Math.pow(0.5, k)) * 100;
    var expTries = 2;
    var p90Tries = 4;

    g6Metrics.innerHTML =
      metricCard('Tỉ lệ mỗi lần ghép', '50%', '3× Giáp C5 + 10.000 Ngọc / lần', true)
      + metricCard('Xác suất thành công sau ' + k + ' lần', probSuccess.toFixed(1).replace('.', ',') + '%', 'Chi phí ' + k + ' lần: ' + fmtInt(k * gemPerTry) + ' ngọc', false)
      + metricCard('Dự toán trung bình (2 lần)', fmtInt(expTries * gemPerTry) + ' ngọc', (expTries * 3) + ' Giáp C5' + (includeShop ? ' (đã tính mua shop)' : ' (chỉ tính phí ghép)'), false)
      + metricCard('Tự tin 90% (4 lần)', fmtInt(p90Tries * gemPerTry) + ' ngọc', (p90Tries * 3) + ' Giáp C5' + (includeShop ? ' (đã tính mua shop)' : ' (chỉ tính phí ghép)'), true);
  }

  armorStateBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      armorStateBtns.forEach(function (b) { b.classList.remove('is-active'); });
      btn.classList.add('is-active');
      armorState = btn.getAttribute('data-armor-state');
      renderArmor();
    });
  });
  [armorLevel, armorBaseSd, armorMinutes].forEach(function (el) {
    el.addEventListener('input', renderArmor);
    el.addEventListener('change', renderArmor);
  });
  [g6Attempts, g6IncludeShop].forEach(function (el) {
    el.addEventListener('input', renderG6);
    el.addEventListener('change', renderG6);
  });
  renderArmor();
  renderG6();

  // ==================== TAB 5: SKH 5/5 & HAO QUANG 3 LOP ====================
  var AURA_BUNDLES = {
    285: { back: 285, front: 295, ring: 305, name: 'Bản Năng Vô Cực', color: '#cbd5e1', unlock: 'SKH Thần Vũ Trụ Kaio (5/5) · Cải trang Gogeta UI (#1878/#1885) · Top 2 Siêu Hạng' },
    286: { back: 286, front: 296, ring: 306, name: 'Bản Năng Hủy Diệt', color: '#7c3aed', unlock: 'SKH Thần Hủy Diệt (5/5) · Cải trang Ego (#1879/#1886/#1894)' },
    287: { back: 287, front: 297, ring: 307, name: 'Siêu Xayda Thần Long', color: '#f59e0b', unlock: 'SKH Trái Đất (Songoku / Kirin / TXH 5/5) · Cải trang SSJ (#1875/#1876/#1882/#1883/#1890/#1891) · Top 3 Siêu Hạng' },
    288: { back: 288, front: 298, ring: 308, name: 'Thần Kiếm Băng Giá', color: '#0ea5e9', unlock: 'SKH Xayda Cadic / Cadic M (5/5) · Cải trang Blue (#1877/#1884/#1893)' },
    289: { back: 289, front: 299, ring: 309, name: 'Phượng Hoàng Lửa', color: '#ea580c', unlock: 'Full Set Thần Linh (#555–#567) · Cải trang Vegito God (#1892)' },
    290: { back: 290, front: 300, ring: 310, name: 'Lôi Thần Hắc Ám', color: '#475569', unlock: 'Full Set Hủy Diệt (#650–#662) · Cải trang Base (#1881/#1889/#1991)' },
    291: { back: 291, front: 301, ring: 311, name: 'Long Hồn Ngọc Lục Bảo', color: '#10b981', unlock: 'SKH Namếc (Ốc Tiêu / Picolo / Daimao / Nail 5/5) · Cải trang Broly Super (#1871–#1873)' },
    292: { back: 292, front: 302, ring: 312, name: 'Thiên Sứ Thánh Quang', color: '#eab308', unlock: 'Full Set Thiên Sứ (#1048–#1062) · Cải trang Ultimate Hearts (#1888) / Future Gohan (#1990)' },
    293: { back: 293, front: 303, ring: 313, name: 'Huyết Ma Chiến Thần', color: '#dc2626', unlock: 'SKH Xayda Kakarot / Nappa (5/5) · Huyết Chiến (<30% HP) · Gogeta Super Base (#1874)' },
    294: { back: 294, front: 304, ring: 314, name: 'Tinh Tú Vũ Trụ', color: '#4f46e5', unlock: 'Full Set +10 (5/5) · Cải trang UI-Ego (#1880/#1887) · Top 1 Siêu Hạng' }
  };

  var SKH_SETS = [
    // Trái Đất
    { planet: 'td', planetLabel: 'Trái Đất', name: 'Set Songoku', opts: '#129, #141', aura: 287, eff5: '+100% sát thương Kamejoko (NPoint.java)', extra: '' },
    { planet: 'td', planetLabel: 'Trái Đất', name: 'Set Thiên Xin Hăng', opts: '#127, #139', aura: 287, eff5: '×2 thời gian làm choáng Thái Dương Hạ San (SkillService.java)', extra: '' },
    { planet: 'td', planetLabel: 'Trái Đất', name: 'Set Kirin', opts: '#128, #140', aura: 287, eff5: '×2 sát thương Quả Cầu Kênh Khi (NPoint.java)', extra: '' },
    { planet: 'td', planetLabel: 'Trái Đất', name: 'Set Thần Vũ Trụ Kaio', opts: '#245–#248', aura: 285, eff5: 'Kaioken chỉ tốn 3% HP (gốc 10%) & +30% sát thương Kaioken', extra: '2/5: +15% Chí mạng · 4/5: Kaioken tốn 5% HP' },
    { planet: 'td', planetLabel: 'Trái Đất', name: 'Set Gohan', opts: '#233, #234', aura: 0, eff5: '+30% vàng rơi (tlGold) & ×1,50 (+50%) tỉ lệ rơi đồ kích hoạt khi farm', extra: 'Set farm chuyên dụng (không gán hào quang riêng trong code)' },
    // Namếc
    { planet: 'nm', planetLabel: 'Namếc', name: 'Set Ốc Tiêu', opts: '#131, #143', aura: 291, eff5: '+100% sát thương Liên Hoàn (NPoint.java)', extra: '' },
    { planet: 'nm', planetLabel: 'Namếc', name: 'Set Pikkoro Daimao', opts: '#132, #144', aura: 291, eff5: '×4 sát thương Đẻ Trứng (NPoint.java)', extra: '' },
    { planet: 'nm', planetLabel: 'Namếc', name: 'Set Picolo', opts: '#130, #142', aura: 291, eff5: '×2 sát thương Makankosappo / Laze (NPoint.java)', extra: '' },
    { planet: 'nm', planetLabel: 'Namếc', name: 'Set Nail', opts: '#237–#240', aura: 291, eff5: '+80% sát thương Masenko & giảm 50% hồi chiêu Masenko', extra: '2/5: +10% ST Chí mạng · 4/5: giảm 20% hồi chiêu Masenko' },
    // Xayda
    { planet: 'xd', planetLabel: 'Xayda', name: 'Set Kakarot', opts: '#133, #136', aura: 293, eff5: '+100% sát thương Galick (NPoint.java)', extra: '' },
    { planet: 'xd', planetLabel: 'Xayda', name: 'Set Nappa', opts: '#135, #138', aura: 293, eff5: '+80% HP tối đa (NPoint.java)', extra: '' },
    { planet: 'xd', planetLabel: 'Xayda', name: 'Set Cadic', opts: '#134, #137', aura: 288, eff5: '×5 thời gian Biến Khỉ (EffectSkillService.java)', extra: '' },
    { planet: 'xd', planetLabel: 'Xayda', name: 'Set Cadic M', opts: '#241–#244', aura: 288, eff5: '+50% sát thương Tự Sát (lên cả công thức HPMax & sát thương skill)', extra: '2/5: +20% HP tối đa & +200 tầm nổ Tự Sát · 4/5: +20% ST Tự Sát' },
    // Thần Hủy Diệt
    { planet: 'thd', planetLabel: 'Thần Hủy Diệt', name: 'Set Thần Hủy Diệt (THD)', opts: '#251–#254', aura: 286, eff5: '+35% sát thương cuối lên Boss / Tháp / World Boss (kẹp trần hit), xuyên 50% khiên bảo hộ & ×2 tốc độ phá khiên hit', extra: '2/5: +5% Chí mạng, +15% ST CM PvE (PvP mùa giải: +7%) · 4/5: +25% ST CM PvE (PvP mùa giải: +12%) & Xuyên né đòn Boss' }
  ];

  var skhPlanet = 'all';
  var skhBtns = Array.prototype.slice.call(document.querySelectorAll('[data-skh-planet]'));
  var skhMetrics = document.getElementById('skhMetrics');
  var skhGrid = document.getElementById('skhGrid');
  var auraCatalogBody = document.getElementById('auraCatalogBody');

  function auraChipsHtml(auraId) {
    if (!auraId || !AURA_BUNDLES[auraId]) {
      return '<span style="font-size:12px;color:var(--ink-muted);">Không gán hào quang riêng (dùng hào quang set gốc/Top/Cải trang)</span>';
    }
    var a = AURA_BUNDLES[auraId];
    return '<div class="calc-aura-layers">'
      + '<span class="calc-aura-chip"><span class="calc-aura-swatch" style="background:' + a.color + ';"></span>' + escHtml(a.name) + '</span>'
      + '<span class="calc-tag">Ring #' + a.ring + ' · Back #' + a.back + ' · Front #' + a.front + '</span>'
      + '</div>';
  }

  function renderSkh() {
    var items = SKH_SETS.filter(function (s) {
      return skhPlanet === 'all' || s.planet === skhPlanet;
    });
    var auraSet = {};
    items.forEach(function (s) {
      if (s.aura) auraSet[s.aura] = true;
    });
    var uniqueAuras = Object.keys(auraSet).length;
    var planetMap = { all: '4 hành tinh / nhóm', td: 'Trái Đất', nm: 'Namếc', xd: 'Xayda', thd: 'Thần Hủy Diệt' };

    skhMetrics.innerHTML =
      metricCard('Bộ lọc đang xem', planetMap[skhPlanet], 'Đối chiếu trực tiếp SetClothes.java', true)
      + metricCard('Số Set SKH hiển thị', items.length + ' Set', 'Đủ 5/5 món cùng option mới kích hoạt', false)
      + metricCard('Bộ Hào Quang tương ứng', uniqueAuras + ' bộ 3 lớp', 'Hệ thống gồm 10 bộ (#285–#314)', false)
      + metricCard('Lệnh kiểm tra trong game', 'checkset', 'Hiển thị số món 5/5 & hào quang ưu tiên', false);

    skhGrid.innerHTML = items.map(function (s) {
      return '<article class="calc-entry">'
        + '<div class="calc-entry-head">'
        + '<span class="calc-entry-title">' + escHtml(s.name) + '</span>'
        + '<span class="calc-tag' + (s.planet === 'thd' ? ' is-bt4' : '') + '">' + escHtml(s.planetLabel) + ' · ' + escHtml(s.opts) + '</span>'
        + '</div>'
        + '<div class="calc-entry-meta"><strong>Hiệu ứng 5/5:</strong> ' + escHtml(s.eff5) + '</div>'
        + (s.extra ? '<div class="calc-entry-meta"><strong>Mốc phụ (2/5 · 4/5):</strong> ' + escHtml(s.extra) + '</div>' : '')
        + '<div class="calc-entry-foot" style="flex-direction:column;align-items:flex-start;gap:4px;">'
        + '<span style="font-weight:700;color:var(--wood-dark);font-size:11.5px;">Hào Quang 3 Lớp khi đủ 5/5:</span>'
        + auraChipsHtml(s.aura)
        + '</div>'
        + '</article>';
    }).join('');
  }

  function renderAuraCatalog() {
    var ids = [285, 286, 287, 288, 289, 290, 291, 292, 293, 294];
    auraCatalogBody.innerHTML = ids.map(function (id) {
      var a = AURA_BUNDLES[id];
      return '<tr>'
        + '<td><span style="display:inline-flex;align-items:center;gap:6px;font-weight:700;color:var(--wood-dark);"><span class="calc-aura-swatch" style="background:' + a.color + ';"></span>' + escHtml(a.name) + '</span></td>'
        + '<td><span class="calc-tag">Ring #' + a.ring + ' · Back #' + a.back + ' · Front #' + a.front + '</span></td>'
        + '<td>' + escHtml(a.unlock) + '</td>'
        + '</tr>';
    }).join('');
  }

  skhBtns.forEach(function (btn) {
    btn.addEventListener('click', function () {
      skhBtns.forEach(function (b) { b.classList.remove('is-active'); });
      btn.classList.add('is-active');
      skhPlanet = btn.getAttribute('data-skh-planet');
      renderSkh();
    });
  });
  renderAuraCatalog();
  renderSkh();

  // ==================== TAB 6: CHUYEN SINH (CS1-CS5) & DE TU 2.0 ====================
  var CS_SPECS = [
    null,
    { lv: 1, title: 'CS1 — Phá Kén', gold: 5e9, gem: 500, hon: 0, capPct: 2, crit: 0, tp: 2, keep: false, extra: 'Về 1,5 tỷ SM' },
    { lv: 2, title: 'CS2 — Thức Tỉnh', gold: 12e9, gem: 1000, hon: 20, capPct: 4, crit: 0, tp: 3, keep: false, extra: 'Về 1,5 tỷ SM' },
    { lv: 3, title: 'CS3 — Thần Cảnh', gold: 25e9, gem: 2000, hon: 50, capPct: 6, crit: 1, tp: 4, keep: false, extra: 'Về 1,5 tỷ SM' },
    { lv: 4, title: 'CS4 — Hủy Diệt', gold: 45e9, gem: 4000, hon: 80, capPct: 8, crit: 2, tp: 5, keep: false, extra: 'Về 1,5 tỷ SM' },
    { lv: 5, title: 'CS5 — Siêu Việt', gold: 75e9, gem: 6000, hon: 120, capPct: 10, crit: 3, tp: 6, keep: true, extra: 'Giữ 120B SM + Badge #28 + Hộp #1922' }
  ];

  var PET_EVO_SPECS = [
    null,
    { tier: 1, sm: '40 tỷ', tv: 40, gem: 1000, hon: 50, statPct: 8, stamRed: 0, maxAwake: 2, extra: 'Mở slot 7–8 (Vòng cổ #1924–1926, Cổ vật #1927–1929)' },
    { tier: 2, sm: '80 tỷ', tv: 100, gem: 2500, hon: 120, statPct: 16, stamRed: 15, maxAwake: 4, extra: 'Giảm 15% hao thể lực đệ tử' },
    { tier: 3, sm: '120 tỷ', tv: 200, gem: 5000, hon: 250, statPct: 25, stamRed: 15, maxAwake: 5, extra: 'Tặng Hộp quà #1923 vào hộp thư + mở khóa S5 Lv5' }
  ];

  var BOND_THRESHOLDS = [0, 200, 500, 900, 1400, 2000, 2700, 3500, 4400, 5500];
  var AWAKE_STEPS = [
    null,
    { lv: 1, tv: 5, hon: 20, rate: 100, cd: 6, dmg: 5 },
    { lv: 2, tv: 10, hon: 40, rate: 80, cd: 12, dmg: 10 },
    { lv: 3, tv: 15, hon: 60, rate: 60, cd: 18, dmg: 15 },
    { lv: 4, tv: 20, hon: 80, rate: 45, cd: 24, dmg: 20 },
    { lv: 5, tv: 25, hon: 100, rate: 30, cd: 30, dmg: 25 }
  ];

  var csFrom = document.getElementById('csFrom');
  var csTo = document.getElementById('csTo');
  var csMetrics = document.getElementById('csMetrics');
  var csTableBody = document.getElementById('csTableBody');

  function renderRebirth() {
    var from = parseInt(csFrom.value, 10);
    var to = parseInt(csTo.value, 10);
    if (to <= from) {
      to = Math.min(5, from + 1);
      csTo.value = String(to);
    }

    var totGold = 0;
    var totGem = 0;
    var totHon = 0;
    var gainTp = 0;
    var cumTpAtTarget = 0;
    for (var i = 1; i <= 5; i++) {
      if (i <= to) cumTpAtTarget += CS_SPECS[i].tp;
      if (i > from && i <= to) {
        totGold += CS_SPECS[i].gold;
        totGem += CS_SPECS[i].gem;
        totHon += CS_SPECS[i].hon;
        gainTp += CS_SPECS[i].tp;
      }
    }
    var tgtSpec = CS_SPECS[to];

    csMetrics.innerHTML =
      metricCard('Chi phí cộng dồn (CS' + from + '→CS' + to + ')', fmtGold(totGold) + ' vàng', fmtInt(totGem) + ' ngọc · ' + fmtInt(totHon) + ' Hồn BT (#934)', true)
      + metricCard('Bonus chỉ số tại CS' + to, '+' + tgtSpec.capPct + '% trần · +' + tgtSpec.crit + '% Crit', tgtSpec.keep ? 'Giữ nguyên 120 tỷ SM' : 'Sau CS quay về 1,5 tỷ SM', false)
      + metricCard('Điểm Thiên Phú', cumTpAtTarget + ' / 20 điểm', 'Nhận thêm +' + gainTp + ' điểm từ chặng này', false)
      + metricCard('Danh hiệu & Mốc đặc biệt', to === 5 ? 'Badge #28 + Hộp #1922' : 'Chưa tới mốc CS5', to === 5 ? 'Hạn 3.650 ngày · gửi vào hộp thư' : 'Đạt CS5 nhận Badge #28 & giữ 120B SM', to === 5);

    csTableBody.innerHTML = [1, 2, 3, 4, 5].map(function (lv) {
      var sp = CS_SPECS[lv];
      var inRange = (lv > from && lv <= to);
      return '<tr' + (inRange ? ' class="calc-row-hl"' : '') + '>'
        + '<td><strong>' + escHtml(sp.title) + '</strong></td>'
        + '<td class="col-num">' + fmtGold(sp.gold) + '</td>'
        + '<td class="col-num">' + fmtInt(sp.gem) + '</td>'
        + '<td class="col-num">' + fmtInt(sp.hon) + '</td>'
        + '<td class="col-num calc-good">+' + sp.capPct + '%</td>'
        + '<td class="col-num">' + (sp.crit > 0 ? ('+' + sp.crit + '%') : '—') + '</td>'
        + '<td class="col-num">+' + sp.tp + '</td>'
        + '<td>' + (sp.keep ? '<span class="calc-badge-gold">' + escHtml(sp.extra) + '</span>' : escHtml(sp.extra)) + '</td>'
        + '</tr>';
    }).join('');
  }

  csFrom.addEventListener('change', function () {
    if (parseInt(csTo.value, 10) <= parseInt(csFrom.value, 10)) {
      csTo.value = String(Math.min(5, parseInt(csFrom.value, 10) + 1));
    }
    renderRebirth();
  });
  csTo.addEventListener('change', renderRebirth);
  renderRebirth();

  var petEvoFrom = document.getElementById('petEvoFrom');
  var petEvoTo = document.getElementById('petEvoTo');
  var petBaseStat = document.getElementById('petBaseStat');
  var petBondLv = document.getElementById('petBondLv');
  var petBondLabel = document.getElementById('petBondLabel');
  var petIsFusion = document.getElementById('petIsFusion');
  var petEvoMetrics = document.getElementById('petEvoMetrics');
  var petBondBox = document.getElementById('petBondBox');
  var petEvoTableBody = document.getElementById('petEvoTableBody');

  function renderPetEvo() {
    var from = parseInt(petEvoFrom.value, 10);
    var to = parseInt(petEvoTo.value, 10);
    if (to <= from) {
      to = Math.min(3, from + 1);
      petEvoTo.value = String(to);
    }
    var baseStat = Math.max(1000, Math.min(2000000000, parseInt(petBaseStat.value, 10) || 500000));
    var bondLv = Math.max(1, Math.min(10, parseInt(petBondLv.value, 10) || 1));
    var isFusion = petIsFusion.checked;
    petBondLabel.textContent = 'Lv' + bondLv;

    var totTv = 0;
    var totGem = 0;
    var totHon = 0;
    for (var t = from + 1; t <= to; t++) {
      totTv += PET_EVO_SPECS[t].tv;
      totGem += PET_EVO_SPECS[t].gem;
      totHon += PET_EVO_SPECS[t].hon;
    }

    var tgt = PET_EVO_SPECS[to];
    var fusionBondPct = isFusion ? (bondLv >= 10 ? 10 : (bondLv >= 5 ? 5 : 0)) : 0;
    var totalStatPct = tgt.statPct + fusionBondPct;
    var scaledStat = Math.min(2000000000, Math.floor(baseStat * (100 + totalStatPct) / 100));
    var totalStamRed = Math.min(50, tgt.stamRed + (bondLv >= 3 ? 10 : 0));
    var expReq = BOND_THRESHOLDS[bondLv - 1];
    var minDays = Math.ceil(expReq / 500);
    var pctBondBar = Math.round((expReq / 5500) * 100);

    petEvoMetrics.innerHTML =
      metricCard('Chi phí T' + from + ' → T' + to, totTv + ' TV (#457)', fmtInt(totGem) + ' ngọc · ' + fmtInt(totHon) + ' Hồn BT (#934)', true)
      + metricCard('Yêu cầu SM đệ (T' + to + ')', tgt.sm, 'Mở tối đa Thức Tỉnh S5: Lv' + tgt.maxAwake, false)
      + metricCard('Tổng bonus HP / KI / SĐ', '+' + totalStatPct + '%', 'Tiến hóa +' + tgt.statPct + '%' + (fusionBondPct > 0 ? (' + Bond +' + fusionBondPct + '%') : ''), true)
      + metricCard('Chỉ số minh họa & Thể lực', fmtInt(scaledStat), 'Giảm ' + totalStamRed + '% hao Stamina (cap 50%)', false);

    function perkChip(active, text) {
      return '<span class="calc-perk' + (active ? '' : ' is-locked') + '">' + (active ? '✓ ' : '○ ') + escHtml(text) + '</span>';
    }

    petBondBox.innerHTML =
      '<strong>Duyên Phận Lv' + bondLv + '/10:</strong> Cần tổng <strong>' + fmtInt(expReq) + ' EXP</strong> '
      + '(giới hạn <strong>500 EXP/ngày</strong> → tối thiểu <strong>' + minDays + ' ngày</strong> tích lũy). '
      + '<strong>Mốc T' + to + ':</strong> ' + escHtml(tgt.extra) + '.'
      + '<div class="calc-bar-track"><div class="calc-bar-fill" style="width:' + pctBondBar + '%;"></div></div>'
      + '<div class="calc-perk-list">'
      + perkChip(bondLv >= 3, 'Lv3: -10% hao Stamina')
      + perkChip(bondLv >= 5, 'Lv5: +5% khi hợp thể')
      + perkChip(bondLv >= 8, 'Lv8: Chia sẻ vàng Thần Linh')
      + perkChip(bondLv >= 10, 'Lv10: +10% hợp thể + Tự hồi sinh PvE (CD 5p)')
      + '</div>';

    petEvoTableBody.innerHTML = [1, 2, 3].map(function (t) {
      var sp = PET_EVO_SPECS[t];
      var inRange = (t > from && t <= to);
      return '<tr' + (inRange ? ' class="calc-row-hl"' : '') + '>'
        + '<td><strong>Tier ' + t + '</strong></td>'
        + '<td class="col-num">' + escHtml(sp.sm) + '</td>'
        + '<td class="col-num">' + sp.tv + '</td>'
        + '<td class="col-num">' + fmtInt(sp.gem) + '</td>'
        + '<td class="col-num">' + sp.hon + '</td>'
        + '<td class="col-num calc-good">+' + sp.statPct + '%</td>'
        + '<td class="col-num">' + (sp.stamRed > 0 ? ('-' + sp.stamRed + '%') : '0%') + '</td>'
        + '<td class="col-num">Lv' + sp.maxAwake + '</td>'
        + '</tr>';
    }).join('');
  }

  petEvoFrom.addEventListener('change', function () {
    if (parseInt(petEvoTo.value, 10) <= parseInt(petEvoFrom.value, 10)) {
      petEvoTo.value = String(Math.min(3, parseInt(petEvoFrom.value, 10) + 1));
    }
    renderPetEvo();
  });
  [petEvoTo, petBaseStat, petBondLv, petIsFusion].forEach(function (el) {
    el.addEventListener('input', renderPetEvo);
    el.addEventListener('change', renderPetEvo);
  });
  renderPetEvo();

  var awakeFrom = document.getElementById('awakeFrom');
  var awakeTo = document.getElementById('awakeTo');
  var awakeMetrics = document.getElementById('awakeMetrics');
  var awakeTableBody = document.getElementById('awakeTableBody');

  function renderAwake() {
    var from = parseInt(awakeFrom.value, 10);
    var to = parseInt(awakeTo.value, 10);
    if (to <= from) {
      to = Math.min(5, from + 1);
      awakeTo.value = String(to);
    }

    var totExpTries = 0;
    var totExpTv = 0;
    var totExpHon = 0;
    var totP90Tv = 0;
    var totP90Hon = 0;
    for (var lv = from + 1; lv <= to; lv++) {
      var st = AWAKE_STEPS[lv];
      var ex = expectedAttempts(st.rate, 0);
      var p90 = p90Attempts(st.rate, 0);
      totExpTries += ex;
      totExpTv += ex * st.tv;
      totExpHon += ex * st.hon;
      totP90Tv += p90 * st.tv;
      totP90Hon += p90 * st.hon;
    }
    var tgt = AWAKE_STEPS[to];
    var tierNeed = to <= 2 ? 'Tier 1' : (to <= 4 ? 'Tier 2' : 'Tier 3');

    awakeMetrics.innerHTML =
      metricCard('Chi phí TB (Lv' + from + ' → Lv' + to + ')', fmtInt(Math.ceil(totExpTv)) + ' TV', fmtInt(Math.ceil(totExpHon)) + ' Hồn BT · TB ' + fmtAttempts(totExpTries) + ' lượt', true)
      + metricCard('Dự toán tự tin 90%', fmtInt(totP90Tv) + ' TV', fmtInt(totP90Hon) + ' Hồn BT (#934)', false)
      + metricCard('Hiệu ứng tại Lv' + to, '-' + tgt.cd + '% CD · +' + tgt.dmg + '% ST', 'Áp dụng cho Chiêu 5 đệ tử', false)
      + metricCard('Yêu cầu Tiến Hóa', tierNeed, 'Lv5 cần Đệ Tử 2.0 Tier 3', false);

    awakeTableBody.innerHTML = [1, 2, 3, 4, 5].map(function (lv) {
      var st = AWAKE_STEPS[lv];
      var ex = expectedAttempts(st.rate, 0);
      var inRange = (lv > from && lv <= to);
      return '<tr' + (inRange ? ' class="calc-row-hl"' : '') + '>'
        + '<td><strong>Lv' + lv + '</strong></td>'
        + '<td class="col-num">' + st.tv + '</td>'
        + '<td class="col-num">' + st.hon + '</td>'
        + '<td class="col-num">' + st.rate + '%</td>'
        + '<td class="col-num">' + fmtAttempts(ex) + '</td>'
        + '<td class="col-num calc-good">-' + st.cd + '% CD / +' + st.dmg + '% ST</td>'
        + '</tr>';
    }).join('');
  }

  awakeFrom.addEventListener('change', function () {
    if (parseInt(awakeTo.value, 10) <= parseInt(awakeFrom.value, 10)) {
      awakeTo.value = String(Math.min(5, parseInt(awakeFrom.value, 10) + 1));
    }
    renderAwake();
  });
  awakeTo.addEventListener('change', renderAwake);
  renderAwake();

  // ==================== TAB 7: DROP BALANCE, GHSM & BOSS HP ====================
  var BALANCE_DROPS = [
    { name: 'Thức ăn (#663–#667)', note: '5 loại · ~420 cái/ngày → x99/ngày', num: 42, den: 1000, baseDays: 1, unit: 'cái' },
    { name: 'Mảnh Thiên Sứ (#1066–#1070)', note: '5 loại · ~4.650 mảnh/15d → x999/15d', num: 31, den: 1000, baseDays: 15, unit: 'mảnh' },
    { name: 'SKH 3 map đầu', note: '~18 món/15d → đủ 1 set 5/5', num: 12, den: 100000, baseDays: 15, unit: 'món' },
    { name: 'SKH Map riêng tư 164 (1.5×)', note: 'Bonus 1.5× so với 3 map đầu', num: 18, den: 100000, baseDays: 10, unit: 'món' },
    { name: 'Đồ Thần Linh Cold', note: '~12 món/15d (tính chủ nhân nếu đệ hạ)', num: 8, den: 100000, baseDays: 15, unit: 'món' },
    { name: 'Bí kíp tuyệt kỹ (#1229)', note: '~10.050/15d → đủ 9.999 học Tuyệt Kỹ', num: 67, den: 1000, baseDays: 15, unit: 'cái' }
  ];
  var BOSS_HP_POINTS = [20e6, 400e6, 780e6, 1160e6, 1200e6, 1540e6, 1920e6, 2000e6];
  var BOSS_CAP_PCTS = [100, 80, 60, 50, 40, 20];

  var balOpt236 = document.getElementById('balOpt236');
  var balOpt236Range = document.getElementById('balOpt236Range');
  var balClover = document.getElementById('balClover');
  var balGohan = document.getElementById('balGohan');
  var balLuckMetrics = document.getElementById('balLuckMetrics');
  var balLuckBarLabel = document.getElementById('balLuckBarLabel');
  var balLuckBarFill = document.getElementById('balLuckBarFill');
  var balDropTableBody = document.getElementById('balDropTableBody');

  var balBossHp = document.getElementById('balBossHp');
  var balBossHpRange = document.getElementById('balBossHpRange');
  var balBossCurPct = document.getElementById('balBossCurPct');
  var balBossCurPctRange = document.getElementById('balBossCurPctRange');
  var balBossMetrics = document.getElementById('balBossMetrics');
  var balBossDropBody = document.getElementById('balBossDropBody');
  var balBossCapBody = document.getElementById('balBossCapBody');

  function calcEffLuck(rawLuck) {
    return Math.min(75, Math.max(0, rawLuck));
  }

  function calcScaledNum(baseNum, baseDen, rawLuck) {
    var eff = calcEffLuck(rawLuck);
    var scaled = Math.floor((baseNum * 100 + Math.floor((100 - eff) / 2)) / (100 - eff));
    return Math.max(1, Math.min(baseDen, scaled));
  }

  function fmtPctVi(pct, digits) {
    return pct.toFixed(digits).replace('.', ',') + '%';
  }

  function fmtDaysVi(d) {
    return d.toFixed(2).replace('.', ',') + ' ngày';
  }

  function calcBossGearPermille(maxHp) {
    if (maxHp <= 20e6) return 200;
    var drop = Math.floor(((maxHp - 20e6) * 10) / 380e6);
    return Math.max(150, 200 - drop);
  }

  function calcBossGearPermilleWithLuck(maxHp, rawLuck) {
    var eff = calcEffLuck(rawLuck);
    return Math.min(250, calcBossGearPermille(maxHp) + Math.floor(eff / 5));
  }

  function calcProgCap(curHp, maxHp) {
    if (curHp <= 0 || maxHp <= 0) return { cap: 1, pctPermille: 15, floor: 1 };
    var clamped = Math.min(curHp, maxHp);
    var pctPermille = 15 + Math.floor((35 * clamped) / maxHp);
    var progCap = Math.floor((clamped * pctPermille) / 1000);
    var finishFloor = Math.max(1, Math.floor(maxHp / 300));
    var cap = Math.min(clamped, Math.min(2147483647, Math.max(finishFloor, progCap)));
    return { cap: cap, pctPermille: pctPermille, floor: finishFloor };
  }

  function getRawLuck() {
    var opt = Math.max(0, Math.min(500, parseInt(balOpt236.value, 10) || 0));
    return opt + (balClover.checked ? 15 : 0) + (balGohan.checked ? 25 : 0);
  }

  function renderBalance() {
    var rawLuck = getRawLuck();
    var effLuck = calcEffLuck(rawLuck);
    var eff15 = 15 * (100 - effLuck) / 100;
    var eff1 = 1 * (100 - effLuck) / 100;
    var bossBonusPermille = Math.floor(effLuck / 5);

    balLuckMetrics.innerHTML =
      metricCard('Tổng May Mắn thô', rawLuck + '%', 'opt 236 + Cỏ 4 lá + Set Gohan 5/5', false)
      + metricCard('Giảm ngày hiệu dụng', '-' + effLuck + '%', rawLuck > 75 ? 'Đã chạm trần 75% (dư ' + (rawLuck - 75) + '%)' : 'Trần tối đa 75%', true)
      + metricCard('Mục tiêu 15 ngày còn', fmtDaysVi(eff15), 'Áp dụng: Mảnh TS, SKH, TL, Bí kíp', false)
      + metricCard('Thức ăn & Boss bonus', fmtDaysVi(eff1), 'Boss rơi đồ: +' + (bossBonusPermille / 10).toFixed(1).replace('.', ',') + '% (tối đa +1,5%)', false);

    balLuckBarLabel.textContent = effLuck + '% / 75%';
    balLuckBarFill.style.width = Math.min(100, (effLuck / 75) * 100).toFixed(1) + '%';

    balDropTableBody.innerHTML = BALANCE_DROPS.map(function (row) {
      var basePct = (row.num / row.den) * 100;
      var scaledNum = calcScaledNum(row.num, row.den, rawLuck);
      var scaledPct = (scaledNum / row.den) * 100;
      var digits = row.den === 100000 ? 3 : 2;
      var expectedPerDay = (scaledNum / row.den) * 10000;
      var effRowDays = row.baseDays * (100 - effLuck) / 100;
      var mult = scaledNum / row.num;
      return '<tr>'
        + '<td><strong>' + escHtml(row.name) + '</strong><br><small style="color:var(--ink-muted);">' + escHtml(row.note) + '</small></td>'
        + '<td>' + row.baseDays + ' ngày</td>'
        + '<td class="col-num">' + fmtPctVi(basePct, row.den === 100000 ? 3 : 1) + '</td>'
        + '<td class="col-num calc-good">' + fmtPctVi(scaledPct, digits) + ' <small style="color:var(--ink-muted);">(' + mult.toFixed(2).replace('.', ',') + '×)</small></td>'
        + '<td class="col-num">' + (expectedPerDay >= 10 ? fmtInt(expectedPerDay) : expectedPerDay.toFixed(1).replace('.', ',')) + ' ' + row.unit + '</td>'
        + '<td class="col-num calc-em">' + fmtDaysVi(effRowDays) + '</td>'
        + '</tr>';
    }).join('');

    var maxHpM = Math.max(20, Math.min(2000, parseInt(balBossHp.value, 10) || 400));
    var maxHp = maxHpM * 1e6;
    var curPct = Math.max(1, Math.min(100, parseInt(balBossCurPct.value, 10) || 100));
    var curHp = Math.max(1, Math.floor((maxHp * curPct) / 100));

    var baseP = calcBossGearPermille(maxHp);
    var luckP = calcBossGearPermilleWithLuck(maxHp, rawLuck);
    var prog = calcProgCap(curHp, maxHp);

    balBossMetrics.innerHTML =
      metricCard('Tỉ lệ rơi gốc (' + fmtGold(maxHp) + ')', (baseP / 10).toFixed(1).replace('.', ',') + '%', baseP + '‰ · VPSK giữ nguyên gốc', false)
      + metricCard('Sau May Mắn hiện tại', (luckP / 10).toFixed(1).replace('.', ',') + '%', luckP + '‰ (cộng +' + ((luckP - baseP) / 10).toFixed(1).replace('.', ',') + '%)', true)
      + metricCard('Trần ST tại ' + curPct + '% HP', fmtGold(prog.cap), fmtInt(prog.cap) + ' dmg · ' + (prog.pctPermille / 10).toFixed(1).replace('.', ',') + '% HP hiện tại', false)
      + metricCard('Sàn kết liễu cuối', fmtGold(prog.floor), '~0,33% maxHp (' + fmtInt(prog.floor) + ' dmg)', false);

    var nearestIdx = 0;
    var bestDiff = Infinity;
    BOSS_HP_POINTS.forEach(function (pt, idx) {
      var diff = Math.abs(pt - maxHp);
      if (diff < bestDiff) {
        bestDiff = diff;
        nearestIdx = idx;
      }
    });

    balBossDropBody.innerHTML = BOSS_HP_POINTS.map(function (pt, idx) {
      var bp = calcBossGearPermille(pt);
      var lp = calcBossGearPermilleWithLuck(pt, rawLuck);
      return '<tr' + (idx === nearestIdx ? ' class="calc-row-hl"' : '') + '>'
        + '<td><strong>' + fmtGold(pt) + '</strong>' + (pt === 1920e6 ? ' <small style="color:var(--ink-muted);">(chạm sàn)</small>' : '') + '</td>'
        + '<td class="col-num">' + bp + '‰ (' + (bp / 10).toFixed(1).replace('.', ',') + '%)</td>'
        + '<td class="col-num calc-good">' + (lp / 10).toFixed(1).replace('.', ',') + '%</td>'
        + '</tr>';
    }).join('');

    balBossCapBody.innerHTML = BOSS_CAP_PCTS.map(function (pct) {
      var hpAt = Math.floor((maxHp * pct) / 100);
      var res = calcProgCap(hpAt, maxHp);
      var isNear = Math.abs(pct - curPct) <= 5;
      return '<tr' + (isNear ? ' class="calc-row-hl"' : '') + '>'
        + '<td><strong>' + pct + '% HP</strong> (' + fmtGold(hpAt) + ')</td>'
        + '<td class="col-num">' + (res.pctPermille / 10).toFixed(1).replace('.', ',') + '%</td>'
        + '<td class="col-num calc-em">' + fmtGold(res.cap) + '</td>'
        + '</tr>';
    }).join('')
      + '<tr>'
      + '<td><strong>Sàn kết liễu</strong></td>'
      + '<td class="col-num">~0,33% maxHp</td>'
      + '<td class="col-num calc-good">' + fmtGold(prog.floor) + '</td>'
      + '</tr>';
  }

  balOpt236.addEventListener('input', function () {
    var v = Math.max(0, Math.min(200, parseInt(balOpt236.value, 10) || 0));
    balOpt236Range.value = String(Math.min(120, v));
    renderBalance();
  });
  balOpt236Range.addEventListener('input', function () {
    balOpt236.value = balOpt236Range.value;
    renderBalance();
  });
  balClover.addEventListener('change', renderBalance);
  balGohan.addEventListener('change', renderBalance);

  Array.prototype.slice.call(document.querySelectorAll('[data-luck-preset]')).forEach(function (btn) {
    btn.addEventListener('click', function () {
      var parts = btn.getAttribute('data-luck-preset').split(',');
      balOpt236.value = parts[0];
      balOpt236Range.value = String(Math.min(120, parseInt(parts[0], 10)));
      balClover.checked = parts[1] === '1';
      balGohan.checked = parts[2] === '1';
      renderBalance();
    });
  });

  balBossHp.addEventListener('input', function () {
    var v = Math.max(20, Math.min(2000, parseInt(balBossHp.value, 10) || 20));
    balBossHpRange.value = String(v);
    renderBalance();
  });
  balBossHpRange.addEventListener('input', function () {
    balBossHp.value = balBossHpRange.value;
    renderBalance();
  });
  balBossCurPct.addEventListener('input', function () {
    var v = Math.max(1, Math.min(100, parseInt(balBossCurPct.value, 10) || 1));
    balBossCurPctRange.value = String(v);
    renderBalance();
  });
  balBossCurPctRange.addEventListener('input', function () {
    balBossCurPct.value = balBossCurPctRange.value;
    renderBalance();
  });

  Array.prototype.slice.call(document.querySelectorAll('[data-boss-hp]')).forEach(function (btn) {
    btn.addEventListener('click', function () {
      var v = btn.getAttribute('data-boss-hp');
      balBossHp.value = v;
      balBossHpRange.value = v;
      renderBalance();
    });
  });

  renderBalance();
})();
</script>
HTML;
require __DIR__ . '/includes/portal_footer.php';
?>
