(function () {
  'use strict';

  var CORE = window.NRO_ADMIN_CORE;
  if (!CORE) return;

  var CFG = window.NRO_ADMIN || { csrf: '', adminId: 0, adminUser: 'Admin' };
  var SVG_NS = 'http://www.w3.org/2000/svg';

  function esc(s) {
    if (CORE.esc) return CORE.esc(s);
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c];
    });
  }

  function fmt(n) {
    if (n === null || n === undefined || isNaN(Number(n))) return '—';
    return Math.round(Number(n)).toLocaleString('vi-VN');
  }

  function fmtCompact(n) {
    var v = Number(n || 0);
    if (!isFinite(v)) return '0';
    var abs = Math.abs(v);
    if (abs >= 1e12) return (v / 1e12).toFixed(2) + 'T';
    if (abs >= 1e9) return (v / 1e9).toFixed(2) + 'B';
    if (abs >= 1e6) return (v / 1e6).toFixed(1) + 'M';
    if (abs >= 1e3) return (v / 1e3).toFixed(1) + 'K';
    return String(Math.round(v));
  }

  function fmtVnd(n) {
    if (n === null || n === undefined || isNaN(Number(n))) return '—';
    return Math.round(Number(n)).toLocaleString('vi-VN') + 'đ';
  }

  function toast(msg, type) {
    if (CORE.toast) CORE.toast(msg, type);
  }

  function svgEl(tag, attrs) {
    var node = document.createElementNS(SVG_NS, tag);
    if (attrs) {
      Object.keys(attrs).forEach(function (k) {
        node.setAttribute(k, String(attrs[k]));
      });
    }
    return node;
  }

  async function parseBiResponse(res) {
    var ct = String(res.headers.get('content-type') || '').toLowerCase();
    var isJson = ct.indexOf('application/json') !== -1 || ct.indexOf('+json') !== -1;
    var data = null;
    if (isJson) {
      try {
        data = await res.json();
      } catch (_e) {
        data = null;
      }
    }
    if (res.status === 401) {
      var msg401 = (data && data.message) || 'Phiên đăng nhập đã hết hạn. Đang chuyển về trang đăng nhập...';
      toast(msg401, 'err');
      setTimeout(function () {
        window.location.href = '../dang-nhap.php?redirect=admin/index.php';
      }, 600);
      return data && typeof data === 'object' ? Object.assign({ ok: false, status: 401 }, data) : { ok: false, status: 401, message: msg401 };
    }
    if (!res.ok) {
      var fallback = 'Lỗi máy chủ (HTTP ' + res.status + ').';
      if (res.status === 403) fallback = 'Truy cập bị từ chối hoặc CSRF hết hạn (HTTP 403).';
      else if (res.status === 429) fallback = 'Bạn thao tác quá nhanh, vui lòng thử lại sau (HTTP 429).';
      else if (res.status === 502 || res.status === 503 || res.status === 504) fallback = 'Máy chủ tạm thời không phản hồi (HTTP ' + res.status + ').';
      var errMsg = (data && data.message) || fallback;
      if (!isJson || res.status === 403 || res.status === 429 || res.status >= 500) {
        toast(errMsg, 'err');
      }
      return data && typeof data === 'object' ? Object.assign({ ok: false, status: res.status }, data) : { ok: false, status: res.status, message: errMsg };
    }
    if (!isJson || data === null) {
      var nonJsonMsg = 'Phản hồi không hợp lệ từ máy chủ (không phải JSON).';
      toast(nonJsonMsg, 'err');
      return { ok: false, status: res.status, message: nonJsonMsg };
    }
    return data;
  }

  async function biGet(action, params) {
    var qs = new URLSearchParams(Object.assign({ action: action }, params || {}));
    var res = await fetch('api_bi.php?' + qs.toString(), { credentials: 'same-origin' });
    return parseBiResponse(res);
  }

  async function biPost(action, body) {
    var res = await fetch('api_bi.php?action=' + encodeURIComponent(action), {
      method: 'POST',
      credentials: 'same-origin',
      headers: {
        'Content-Type': 'application/json',
        'X-CSRF-Token': CFG.csrf
      },
      body: JSON.stringify(Object.assign({ action: action }, body || {}))
    });
    return parseBiResponse(res);
  }

  // Scoped styles (uses admin.css design tokens; zero external CDN)
  function injectBiStyles() {
    if (document.getElementById('nro-bi-styles')) return;
    var css = [
      '.bi-kpi-grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:12px;}',
      '.bi-kpi{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius-md);padding:13px 15px;position:relative;overflow:hidden;}',
      '.bi-kpi::before{content:"";position:absolute;left:0;top:0;bottom:0;width:3px;background:var(--bi-accent,var(--accent));}',
      '.bi-kpi-label{font-size:11px;color:var(--ink-muted);text-transform:uppercase;letter-spacing:.45px;font-weight:700;}',
      '.bi-kpi-val{font-family:var(--font-num);font-size:21px;font-weight:700;color:var(--ink);margin:4px 0 3px;}',
      '.bi-kpi-sub{font-size:11.5px;color:var(--ink-muted);display:flex;align-items:center;gap:6px;flex-wrap:wrap;}',
      '.bi-grid-2{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px;align-items:start;}',
      '.bi-grid-12{display:grid;grid-template-columns:minmax(0,1.45fr) minmax(0,1fr);gap:14px;align-items:start;}',
      '.bi-grid-4{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:8px;}',
      '.bi-chart-box{width:100%;min-height:180px;position:relative;}',
      '.bi-chart-box svg{width:100%;height:auto;display:block;overflow:visible;}',
      '.bi-empty-chart{padding:36px 16px;text-align:center;color:var(--ink-muted);font-size:13px;background:var(--surface-input);border:1px dashed var(--border-strong);border-radius:var(--radius-sm);}',
      '.bi-legend{display:flex;flex-wrap:wrap;gap:12px;margin-top:10px;font-size:12px;color:var(--ink-muted);}',
      '.bi-swatch{display:inline-block;width:10px;height:10px;border-radius:3px;margin-right:5px;vertical-align:middle;}',
      '.bi-hm{text-align:center;font-family:var(--font-num);font-weight:700;font-size:12px;border-radius:6px;padding:6px 5px;color:#fff;border:1px solid rgba(255,255,255,.06);}',
      '.bi-hm-empty{background:rgba(51,65,85,.35);color:var(--ink-muted);font-weight:500;}',
      '.bi-funnel-row{margin-bottom:10px;}',
      '.bi-funnel-row:last-child{margin-bottom:0;}',
      '.bi-funnel-meta{display:flex;justify-content:space-between;align-items:center;gap:8px;font-size:12.5px;margin-bottom:4px;}',
      '.bi-funnel-track{width:100%;height:20px;background:var(--surface-input);border:1px solid var(--border);border-radius:6px;overflow:hidden;}',
      '.bi-funnel-fill{height:100%;border-radius:5px;display:flex;align-items:center;padding-left:8px;font-family:var(--font-num);font-size:11px;font-weight:700;color:#0b1019;white-space:nowrap;}',
      '.bi-feat-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:10px;}',
      '.bi-feat-card{background:var(--surface-input);border:1px solid var(--border);border-radius:var(--radius-sm);padding:12px;display:flex;flex-direction:column;gap:8px;}',
      '.bi-feat-card.is-on{border-color:rgba(16,185,129,.42);}',
      '.bi-feat-key{font-family:ui-monospace,Consolas,monospace;font-size:11px;color:var(--accent-hover);font-weight:700;word-break:break-word;}',
      '.bi-feat-bar{height:6px;background:var(--surface-2);border-radius:99px;overflow:hidden;}',
      '.bi-feat-bar span{display:block;height:100%;background:linear-gradient(90deg,var(--accent),var(--ok));border-radius:99px;}',
      '.bi-alert-item{background:var(--surface-input);border:1px solid var(--border);border-left:3px solid var(--info);border-radius:var(--radius-sm);padding:10px 12px;font-size:12.5px;}',
      '.bi-alert-item.sev-RED{border-left-color:var(--err);}',
      '.bi-alert-item.sev-AMBER{border-left-color:var(--accent);}',
      '.bi-tooltip{position:fixed;z-index:9999;pointer-events:none;display:none;background:#0b1019;border:1px solid rgba(245,158,11,.5);border-radius:8px;padding:8px 11px;font-size:12px;color:var(--ink);box-shadow:var(--shadow);max-width:260px;line-height:1.45;}',
      '.bi-mini-tile{background:var(--surface-input);border:1px solid var(--border);border-radius:8px;padding:8px;text-align:center;}',
      '.bi-chip-on{border-color:var(--accent)!important;color:var(--accent-hover)!important;background:var(--accent-tint)!important;}',
      '@media(max-width:1280px){.bi-kpi-grid{grid-template-columns:repeat(3,minmax(0,1fr));}.bi-feat-grid{grid-template-columns:repeat(2,minmax(0,1fr));}.bi-grid-12,.bi-grid-2{grid-template-columns:1fr;}}',
      '@media(max-width:720px){.bi-kpi-grid,.bi-feat-grid,.bi-grid-4{grid-template-columns:1fr;}}'
    ].join('');
    var style = document.createElement('style');
    style.id = 'nro-bi-styles';
    style.textContent = css;
    document.head.appendChild(style);
  }

  var state = {
    days: 30,
    tier: 'ALL',
    subtab: 'overview',
    econMetric: 'gold',
    sevFilter: 'ALL',
    seriesVisible: { dau: true, wau: true, mau: true },
    cache: {
      overview: null,
      cohort: null,
      funnel: null,
      economy: null,
      features: null,
      bosses: null,
      churn: null,
      rules: null
    }
  };

  var tipEl = null;
  function ensureTooltip() {
    if (!tipEl) {
      tipEl = document.createElement('div');
      tipEl.className = 'bi-tooltip';
      document.body.appendChild(tipEl);
    }
    return tipEl;
  }

  function showTipLines(ev, lines) {
    var t = ensureTooltip();
    while (t.firstChild) t.removeChild(t.firstChild);
    lines.forEach(function (ln, idx) {
      var div = document.createElement('div');
      if (idx === 0) div.style.fontWeight = '700';
      div.textContent = ln;
      t.appendChild(div);
    });
    t.style.display = 'block';
    t.style.left = Math.max(8, Math.min(window.innerWidth - 270, ev.clientX + 14)) + 'px';
    t.style.top = Math.max(12, ev.clientY - 16) + 'px';
  }

  function hideTip() {
    if (tipEl) tipEl.style.display = 'none';
  }

  function ensureBiShell() {
    injectBiStyles();
    var root = document.getElementById('view-bi');
    if (!root || root.dataset.biMounted === '1') return root;
    root.dataset.biMounted = '1';

    root.innerHTML = ''
      + '<div class="card">'
      + '  <div class="card-head">'
      + '    <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;">'
      + '      <h2>Admin BI &amp; Player Telemetry</h2>'
      + '      <span id="biFlagBadge" class="badge badge-muted">FLAG: ...</span>'
      + '      <span id="biTablesBadge" class="badge badge-muted">Tables: ...</span>'
      + '      <span id="biCacheBadge" class="badge badge-muted" style="display:none;">CACHE 60s</span>'
      + '    </div>'
      + '    <div class="toolbar">'
      + '      <select id="biDaysSel" class="select" style="width:145px;" aria-label="Khoảng thời gian">'
      + '        <option value="7">7 ngày qua</option>'
      + '        <option value="14">14 ngày qua</option>'
      + '        <option value="30" selected>30 ngày qua</option>'
      + '        <option value="60">60 ngày qua</option>'
      + '        <option value="90">90 ngày qua</option>'
      + '      </select>'
      + '      <select id="biTierSel" class="select" style="width:155px;" aria-label="Nhóm người chơi">'
      + '        <option value="ALL" selected>Cohort: Tất cả</option>'
      + '        <option value="F2P">Cohort: F2P</option>'
      + '        <option value="DOLPHIN">Cohort: Dolphin</option>'
      + '        <option value="WHALE">Cohort: Whale</option>'
      + '      </select>'
      + '      <button type="button" id="biRefreshBtn" class="btn btn-sm">Làm mới</button>'
      + '      <button type="button" id="biExportBtn" class="btn btn-sm btn-primary">Xuất JSON</button>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div id="biNoticeBanner" class="bridge-offline-banner" style="display:none;"></div>'
      + '<div id="biKpiGrid" class="bi-kpi-grid"></div>'
      + '<div class="subtab-bar" role="tablist" aria-label="Phân hệ BI Telemetry">'
      + '  <button type="button" class="subtab-btn is-active" data-bi-tab="overview" role="tab" aria-selected="true">1. KPI &amp; Giữ Chân</button>'
      + '  <button type="button" class="subtab-btn" data-bi-tab="economy" role="tab" aria-selected="false">2. Kinh Tế &amp; Lạm Phát</button>'
      + '  <button type="button" class="subtab-btn" data-bi-tab="ops" role="tab" aria-selected="false">3. Tính Năng, Boss &amp; Cảnh Báo</button>'
      + '</div>'
      // Subtab 1: Overview & Retention
      + '<div id="biTab-overview" class="subtab-panel is-active">'
      + '  <div class="bi-grid-12">'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <div><h3>Xu Hướng DAU / WAU / MAU &amp; Stickiness</h3></div>'
      + '        <div id="biDauLegend" class="toolbar" style="gap:5px;"></div>'
      + '      </div>'
      + '      <div class="card-body">'
      + '        <div id="biDauChart" class="bi-chart-box"></div>'
      + '        <div id="biDauMeta" class="bi-legend"></div>'
      + '      </div>'
      + '    </div>'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h3>Doanh Thu Đạo Đức (Ethical VIP)</h3>'
      + '        <span class="badge badge-ok">0% TV 457</span>'
      + '      </div>'
      + '      <div class="card-body" id="biRevenueBox"></div>'
      + '    </div>'
      + '  </div>'
      + '  <div class="bi-grid-2">'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h3>Ma Trận Giữ Chân Cohort (D1 → D30)</h3>'
      + '        <span id="biCohortTierBadge" class="badge badge-warn">ALL</span>'
      + '      </div>'
      + '      <div class="card-body">'
      + '        <div class="table-wrap" id="biCohortBox"></div>'
      + '        <div class="bi-legend">'
      + '          <span><i class="bi-swatch" style="background:#065f46"></i>≥ 40%</span>'
      + '          <span><i class="bi-swatch" style="background:#0f766e"></i>25–39%</span>'
      + '          <span><i class="bi-swatch" style="background:#b45309"></i>15–24%</span>'
      + '          <span><i class="bi-swatch" style="background:#9f1239"></i>&lt; 15%</span>'
      + '        </div>'
      + '      </div>'
      + '    </div>'
      + '    <div class="card">'
      + '      <div class="card-head"><h3>Phễu Tân Thủ (0 → 15 Tỷ SM)</h3></div>'
      + '      <div class="card-body" id="biFunnelBox"></div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      // Subtab 2: Economy Health
      + '<div id="biTab-economy" class="subtab-panel">'
      + '  <div class="bi-grid-12">'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h3>Faucet vs Sink &amp; Tổng Cung</h3>'
      + '        <div class="toolbar" id="biEconMetricBar" style="gap:5px;">'
      + '          <button type="button" class="btn btn-sm bi-chip-on" data-bi-em="gold">Gold</button>'
      + '          <button type="button" class="btn btn-sm" data-bi-em="tv">TV 457</button>'
      + '          <button type="button" class="btn btn-sm" data-bi-em="gem">Gem</button>'
      + '          <button type="button" class="btn btn-sm" data-bi-em="liq">Liq37M</button>'
      + '        </div>'
      + '      </div>'
      + '      <div class="card-body">'
      + '        <div id="biEconChart" class="bi-chart-box"></div>'
      + '        <div class="bi-legend">'
      + '          <span><i class="bi-swatch" style="background:#10b981"></i>Faucet</span>'
      + '          <span><i class="bi-swatch" style="background:#ef4444"></i>Sink</span>'
      + '          <span><i class="bi-swatch" style="background:#f59e0b"></i>Tổng cung</span>'
      + '        </div>'
      + '      </div>'
      + '    </div>'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h3>Sức Khỏe D90/D15 Ratio</h3>'
      + '        <span id="biGaugeBadge" class="badge badge-muted">—</span>'
      + '      </div>'
      + '      <div class="card-body" style="text-align:center;">'
      + '        <div id="biGaugeBox" class="bi-chart-box" style="max-width:360px;margin:0 auto;"></div>'
      + '        <div id="biRatioTiles" class="bi-grid-4" style="margin-top:10px;"></div>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '  <div class="bi-grid-2">'
      + '    <div class="card">'
      + '      <div class="card-head"><h3>Phân Vị Tài Sản Theo Cohort</h3></div>'
      + '      <div class="table-wrap" id="biWealthBox"></div>'
      + '    </div>'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h3>Lịch Sử Cảnh Báo (bi_alert_history)</h3>'
      + '        <div class="toolbar" id="biSevBar" style="gap:5px;">'
      + '          <button type="button" class="btn btn-sm bi-chip-on" data-bi-sev="ALL">Tất cả</button>'
      + '          <button type="button" class="btn btn-sm" data-bi-sev="RED">RED</button>'
      + '          <button type="button" class="btn btn-sm" data-bi-sev="AMBER">AMBER</button>'
      + '          <button type="button" class="btn btn-sm" data-bi-sev="INFO">INFO</button>'
      + '        </div>'
      + '      </div>'
      + '      <div class="card-body">'
      + '        <div id="biAlertFeed" class="log-list"></div>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      // Subtab 3: Features, Bosses, Rules & Churn
      + '<div id="biTab-ops" class="subtab-panel">'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h3>Hiệu Quả Tính Năng (feature_usage_daily)</h3>'
      + '      <span id="biFeatCountBadge" class="badge badge-muted">0 tính năng</span>'
      + '    </div>'
      + '    <div class="card-body" id="biFeatGrid"></div>'
      + '  </div>'
      + '  <div class="bi-grid-2">'
      + '    <div class="card">'
      + '      <div class="card-head"><h3>Nhịp Hạ Boss Endgame &amp; Thị Phần THD 5p</h3></div>'
      + '      <div class="card-body">'
      + '        <div id="biBossChart" class="bi-chart-box" style="margin-bottom:12px;"></div>'
      + '        <div class="table-wrap" id="biBossTable"></div>'
      + '      </div>'
      + '    </div>'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h3>Danh Sách Nguy Cơ Rời Bỏ (Churn Queue)</h3>'
      + '        <span id="biChurnCountBadge" class="badge badge-muted">0 acc</span>'
      + '      </div>'
      + '      <div class="table-wrap" id="biChurnTable"></div>'
      + '    </div>'
      + '  </div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h3>Quy Tắc Ngưỡng Cảnh Báo (bi_alert_rules)</h3>'
      + '      <div class="toolbar">'
      + '        <button type="button" id="biTestAlertBtn" class="btn btn-sm btn-primary">Gửi cảnh báo thử (Ops)</button>'
      + '        <button type="button" id="biNewRuleBtn" class="btn btn-sm">+ Thêm quy tắc</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap" id="biRulesTable"></div>'
      + '  </div>'
      + '</div>';

    document.getElementById('biDaysSel').addEventListener('change', function () {
      state.days = Number(this.value) || 30;
      loadActiveTab(true);
    });
    document.getElementById('biTierSel').addEventListener('change', function () {
      state.tier = this.value || 'ALL';
      loadActiveTab(true);
    });
    document.getElementById('biRefreshBtn').addEventListener('click', function () {
      loadActiveTab(true);
    });
    document.getElementById('biExportBtn').addEventListener('click', exportSnapshotJson);

    root.querySelectorAll('[data-bi-tab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        state.subtab = btn.dataset.biTab;
        root.querySelectorAll('[data-bi-tab]').forEach(function (b) {
          var active = b.dataset.biTab === state.subtab;
          b.classList.toggle('is-active', active);
          b.setAttribute('aria-selected', active ? 'true' : 'false');
        });
        root.querySelectorAll('.subtab-panel').forEach(function (p) {
          p.classList.toggle('is-active', p.id === 'biTab-' + state.subtab);
        });
        loadActiveTab(false);
      });
    });

    root.querySelectorAll('[data-bi-em]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        state.econMetric = btn.dataset.biEm;
        root.querySelectorAll('[data-bi-em]').forEach(function (b) {
          b.classList.toggle('bi-chip-on', b.dataset.biEm === state.econMetric);
        });
        renderEconomySection(state.cache.economy);
      });
    });

    root.querySelectorAll('[data-bi-sev]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        state.sevFilter = btn.dataset.biSev;
        root.querySelectorAll('[data-bi-sev]').forEach(function (b) {
          b.classList.toggle('bi-chip-on', b.dataset.biSev === state.sevFilter);
        });
        loadChurnAlerts();
      });
    });

    document.getElementById('biTestAlertBtn').addEventListener('click', async function () {
      this.disabled = true;
      try {
        var res = await biPost('bi_test_alert', { metric_key: 'ECON_D90_D15_LIQ37M', channel: 'BOTH' });
        toast(res.message || (res.ok ? 'Đã gửi yêu cầu kiểm tra cảnh báo.' : 'Không gửi được cảnh báo.'), res.ok ? 'ok' : 'err');
      } catch (err) {
        toast('Không thể gọi API gửi cảnh báo thử.', 'err');
      } finally {
        this.disabled = false;
      }
    });

    document.getElementById('biNewRuleBtn').addEventListener('click', function () {
      openRuleModal(null);
    });

    return root;
  }

  function updateStatusHeader(meta) {
    if (!meta) return;
    var flagBadge = document.getElementById('biFlagBadge');
    var tblBadge = document.getElementById('biTablesBadge');
    var cacheBadge = document.getElementById('biCacheBadge');
    var banner = document.getElementById('biNoticeBanner');

    if (flagBadge) {
      var on = Boolean(meta.feature_enabled);
      flagBadge.className = 'badge ' + (on ? 'badge-ok' : 'badge-warn');
      flagBadge.textContent = 'FEATURE_TELEMETRY_BI: ' + (on ? 'BẬT' : 'TẮT');
    }
    if (tblBadge) {
      var ready = Boolean(meta.tables_ready);
      var pres = Number(meta.tables_present || 0);
      var tot = Number(meta.tables_total || 7);
      tblBadge.className = 'badge ' + (ready ? 'badge-ok' : 'badge-warn');
      tblBadge.textContent = 'BI Tables: ' + pres + '/' + tot;
    }
    if (cacheBadge) {
      cacheBadge.style.display = meta.cached ? 'inline-flex' : 'none';
    }
    if (banner) {
      if (meta.status_notice) {
        banner.style.display = 'flex';
        var missing = Array.isArray(meta.missing_tables) && meta.missing_tables.length
          ? ' Thiếu: ' + meta.missing_tables.join(', ') + '.'
          : '';
        banner.innerHTML = '<div><strong>Trạng thái Telemetry BI</strong><span>' + esc(meta.status_notice + missing) + '</span></div>';
      } else {
        banner.style.display = 'none';
        banner.innerHTML = '';
      }
    }
  }

  function renderKpiStrip(ov) {
    var grid = document.getElementById('biKpiGrid');
    if (!grid) return;
    var act = (ov && ov.latest_activity) || {};
    var ret = (ov && ov.retention) || {};
    var rev = (ov && ov.revenue) || {};
    var econ = (ov && ov.economy_latest) || null;
    var thd = (ov && ov.thd_adoption) || {};
    var bossShare = (ov && ov.boss_thd5p_share_pct != null) ? Number(ov.boss_thd5p_share_pct) : null;

    var ratioLiq = (econ && econ.ratio_vs_d15_liq37m != null) ? Number(econ.ratio_vs_d15_liq37m) : null;
    var hStatus = econ ? String(econ.health_status || 'GREEN') : '—';
    var hCls = hStatus === 'RED' ? 'badge-err' : (hStatus === 'AMBER' ? 'badge-warn' : (hStatus === 'GREEN' ? 'badge-ok' : 'badge-muted'));
    var hColor = hStatus === 'RED' ? '#ef4444' : (hStatus === 'AMBER' ? '#f59e0b' : '#10b981');

    var cards = [
      {
        label: 'DAU / WAU / MAU',
        val: act.date ? fmt(act.dau) : '—',
        accent: '#38bdf8',
        sub: '<span>WAU ' + esc(fmt(act.wau)) + ' · MAU ' + esc(fmt(act.mau)) + '</span>'
          + '<span class="badge badge-info">Stick ' + esc(act.date ? Number(act.stickiness_pct || 0).toFixed(1) + '%' : '—') + '</span>'
      },
      {
        label: 'Cohort D1 / D7 / D30',
        val: ret.d1_pct != null ? ret.d1_pct.toFixed(1) + '%' : '—',
        accent: '#10b981',
        sub: '<span>D7: <b>' + esc(ret.d7_pct != null ? ret.d7_pct.toFixed(1) + '%' : '—')
          + '</b> · D30: <b>' + esc(ret.d30_pct != null ? ret.d30_pct.toFixed(1) + '%' : '—') + '</b></span>'
      },
      {
        label: 'ARPU / ARPPU (Ethical)',
        val: rev.available ? fmtVnd(rev.arpu_vnd) : '—',
        accent: '#a78bfa',
        sub: rev.available
          ? ('<span>ARPPU: <b>' + esc(fmtVnd(rev.arppu_vnd)) + '</b> · Conv ' + esc(Number(rev.payer_conversion_pct || 0).toFixed(2)) + '%</span>')
          : '<span class="badge badge-muted">Chờ bảng wallet_ledger</span>'
      },
      {
        label: 'D90/D15 Liq37M',
        val: ratioLiq != null ? ratioLiq.toFixed(2) + 'x' : '—',
        accent: hColor,
        sub: '<span>Gold ' + esc(econ && econ.ratio_vs_d15_gold != null ? Number(econ.ratio_vs_d15_gold).toFixed(2) + 'x' : '—')
          + ' · TV ' + esc(econ && econ.ratio_vs_d15_tv != null ? Number(econ.ratio_vs_d15_tv).toFixed(2) + 'x' : '—')
          + '</span><span class="badge ' + hCls + '">' + esc(hStatus) + '</span>'
      },
      {
        label: 'THD 5p Share (Boss 7d)',
        val: bossShare != null ? bossShare.toFixed(1) + '%' : '—',
        accent: '#f59e0b',
        sub: '<span>≥15B THD 5p: <b>' + esc(Number(thd.thd_5p_pct || 0).toFixed(1)) + '%</b></span>'
      }
    ];

    grid.innerHTML = cards.map(function (c) {
      return '<div class="bi-kpi" style="--bi-accent:' + esc(c.accent) + ';">'
        + '<div class="bi-kpi-label">' + esc(c.label) + '</div>'
        + '<div class="bi-kpi-val">' + esc(c.val) + '</div>'
        + '<div class="bi-kpi-sub">' + c.sub + '</div>'
        + '</div>';
    }).join('');
  }

  function renderDauChart(ov) {
    var box = document.getElementById('biDauChart');
    var leg = document.getElementById('biDauLegend');
    var meta = document.getElementById('biDauMeta');
    if (!box) return;

    var styles = {
      mau: { color: '#a78bfa', label: 'MAU' },
      wau: { color: '#38bdf8', label: 'WAU' },
      dau: { color: '#f59e0b', label: 'DAU' }
    };
    if (leg) {
      leg.innerHTML = ['dau', 'wau', 'mau'].map(function (k) {
        return '<button type="button" class="btn btn-sm ' + (state.seriesVisible[k] ? 'bi-chip-on' : '') + '" data-bi-skey="' + k + '">'
          + '<i class="bi-swatch" style="background:' + styles[k].color + '"></i>' + styles[k].label + '</button>';
      }).join('');
      leg.querySelectorAll('[data-bi-skey]').forEach(function (b) {
        b.addEventListener('click', function () {
          var k = b.dataset.biSkey;
          state.seriesVisible[k] = !state.seriesVisible[k];
          renderDauChart(state.cache.overview);
        });
      });
    }

    var data = (ov && Array.isArray(ov.dau_series)) ? ov.dau_series : [];
    if (!data.length) {
      box.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu DAU/WAU/MAU trong bảng <code>player_retention_daily</code>.</div>';
      if (meta) meta.textContent = '';
      return;
    }

    var W = 680, H = 240, pad = { t: 16, r: 16, b: 28, l: 48 };
    var innerW = W - pad.l - pad.r, innerH = H - pad.t - pad.b;
    var active = ['mau', 'wau', 'dau'].filter(function (k) { return state.seriesVisible[k]; });
    var maxV = 10;
    data.forEach(function (d) {
      active.forEach(function (k) { maxV = Math.max(maxV, Number(d[k] || 0)); });
    });
    maxV = Math.ceil(maxV * 1.15);

    var xOf = function (i) { return pad.l + (data.length <= 1 ? innerW / 2 : (i / (data.length - 1)) * innerW); };
    var yOf = function (v) { return pad.t + innerH - (v / maxV) * innerH; };

    var svg = svgEl('svg', { viewBox: '0 0 ' + W + ' ' + H });
    for (var g = 0; g <= 4; g++) {
      var gy = pad.t + (innerH * g) / 4;
      svg.appendChild(svgEl('line', { x1: pad.l, y1: gy, x2: W - pad.r, y2: gy, stroke: 'rgba(148,163,184,0.16)', 'stroke-dasharray': g === 4 ? '' : '4 4' }));
      var txt = svgEl('text', { x: pad.l - 6, y: gy + 4, fill: '#9aa8be', 'font-size': 10, 'text-anchor': 'end' });
      txt.textContent = fmtCompact(maxV * (1 - g / 4));
      svg.appendChild(txt);
    }

    ['mau', 'wau', 'dau'].forEach(function (k) {
      if (!state.seriesVisible[k]) return;
      var pts = data.map(function (d, i) { return xOf(i).toFixed(1) + ',' + yOf(Number(d[k] || 0)).toFixed(1); });
      if (k === 'dau' && data.length > 1) {
        var area = 'M ' + xOf(0).toFixed(1) + ',' + (pad.t + innerH).toFixed(1) + ' L ' + pts.join(' L ') + ' L ' + xOf(data.length - 1).toFixed(1) + ',' + (pad.t + innerH).toFixed(1) + ' Z';
        svg.appendChild(svgEl('path', { d: area, fill: 'rgba(245,158,11,0.13)' }));
      }
      if (data.length > 1) {
        svg.appendChild(svgEl('polyline', { points: pts.join(' '), fill: 'none', stroke: styles[k].color, 'stroke-width': k === 'dau' ? 2.4 : 1.7, 'stroke-linejoin': 'round' }));
      } else {
        svg.appendChild(svgEl('circle', { cx: xOf(0), cy: yOf(Number(data[0][k] || 0)), r: 4, fill: styles[k].color }));
      }
    });

    var step = Math.max(1, Math.floor(data.length / 6));
    data.forEach(function (d, i) {
      var cx = xOf(i);
      if (i % step === 0 || i === data.length - 1) {
        var lb = svgEl('text', { x: cx, y: H - 8, fill: '#9aa8be', 'font-size': 10, 'text-anchor': 'middle' });
        lb.textContent = String(d.date || '').slice(5);
        svg.appendChild(lb);
      }
      var hw = Math.max(10, innerW / Math.max(1, data.length));
      var rect = svgEl('rect', { x: cx - hw / 2, y: pad.t, width: hw, height: innerH, fill: 'transparent' });
      rect.addEventListener('mousemove', function (ev) {
        showTipLines(ev, [
          'Ngày ' + String(d.date || ''),
          'DAU: ' + fmt(d.dau),
          'WAU: ' + fmt(d.wau),
          'MAU: ' + fmt(d.mau),
          'Stickiness: ' + Number(d.stickiness_pct || 0).toFixed(1) + '%'
        ]);
      });
      rect.addEventListener('mouseleave', hideTip);
      svg.appendChild(rect);
    });

    box.innerHTML = '';
    box.appendChild(svg);

    if (meta) {
      var sum = data.reduce(function (acc, x) { return acc + Number(x.dau || 0); }, 0);
      var peak = data.reduce(function (m, x) { return Number(x.dau || 0) > Number(m.dau || 0) ? x : m; }, data[0]);
      meta.innerHTML = '<span>DAU TB: <b style="color:var(--ink);">' + esc(fmt(sum / data.length)) + '</b></span>'
        + '<span>Đỉnh DAU: <b style="color:var(--accent-hover);">' + esc(fmt(peak.dau)) + ' (' + esc(peak.date) + ')</b></span>'
        + '<span>Chế độ: <b style="color:#6ee7b7;">Read-Only Rollup</b></span>';
    }
  }

  function renderRevenueBox(ov) {
    var box = document.getElementById('biRevenueBox');
    if (!box) return;
    var rev = ov && ov.revenue;
    if (!rev || !rev.available) {
      box.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu <code>wallet_ledger</code> hoặc <code>player_retention_daily</code> để tính ARPU/ARPPU.</div>';
      return;
    }
    var alerts = (ov && ov.alert_counts_7d) || {};
    box.innerHTML = ''
      + '<div style="display:flex;justify-content:space-between;align-items:baseline;gap:8px;margin-bottom:14px;">'
      + '  <div><div style="font-size:11px;color:var(--ink-muted);text-transform:uppercase;">Doanh thu thuần (' + esc(state.days) + 'd)</div>'
      + '  <div class="num" style="font-size:24px;font-weight:700;color:var(--ink);">' + esc(fmtVnd(rev.net_revenue_vnd)) + '</div></div>'
      + '  <span class="badge badge-ok">Đối soát wallet_ledger</span>'
      + '</div>'
      + '<div class="bi-grid-2" style="gap:8px;margin-bottom:12px;">'
      + '  <div class="bi-mini-tile"><div style="font-size:11px;color:var(--ink-muted);">ARPU (ngày cuối)</div><div class="num" style="font-size:16px;font-weight:700;color:var(--ink);">' + esc(fmtVnd(rev.arpu_vnd)) + '</div></div>'
      + '  <div class="bi-mini-tile"><div style="font-size:11px;color:var(--ink-muted);">ARPPU (ngày cuối)</div><div class="num" style="font-size:16px;font-weight:700;color:var(--accent-hover);">' + esc(fmtVnd(rev.arppu_vnd)) + '</div></div>'
      + '</div>'
      + '<div class="bi-mini-tile" style="display:flex;justify-content:space-between;align-items:center;padding:10px 12px;margin-bottom:10px;">'
      + '  <span style="font-size:12px;color:var(--ink-muted);">Chuyển đổi trả phí / Người nạp</span>'
      + '  <span class="num" style="font-weight:700;">' + esc(Number(rev.payer_conversion_pct || 0).toFixed(2)) + '% · ' + esc(fmt(rev.paying_users)) + ' acc</span>'
      + '</div>'
      + '<div style="font-size:12px;color:var(--ink-muted);display:flex;gap:8px;flex-wrap:wrap;align-items:center;">'
      + '  <span>Cảnh báo 7 ngày:</span>'
      + '  <span class="badge badge-err">RED ' + esc(alerts.RED || 0) + '</span>'
      + '  <span class="badge badge-warn">AMBER ' + esc(alerts.AMBER || 0) + '</span>'
      + '  <span class="badge badge-info">INFO ' + esc(alerts.INFO || 0) + '</span>'
      + '</div>';
  }

  function heatColor(v) {
    if (v === null || v === undefined) return '';
    if (v >= 40) return '#065f46';
    if (v >= 25) return '#0f766e';
    if (v >= 15) return '#b45309';
    return '#9f1239';
  }

  function renderCohortHeatmap(data) {
    var box = document.getElementById('biCohortBox');
    var tierBadge = document.getElementById('biCohortTierBadge');
    if (tierBadge) tierBadge.textContent = state.tier;
    if (!box) return;
    var rows = (data && Array.isArray(data.rows)) ? data.rows : [];
    if (!rows.length) {
      box.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu cohort trong bảng <code>cohort_retention_summary</code>.</div>';
      return;
    }

    function cell(pct, kept, size) {
      if (pct === null || pct === undefined) return '<td><div class="bi-hm bi-hm-empty">—</div></td>';
      return '<td><div class="bi-hm" style="background:' + heatColor(pct) + ';" title="' + esc(fmt(kept) + '/' + fmt(size) + ' tài khoản') + '">' + esc(Number(pct).toFixed(1)) + '%</div></td>';
    }

    box.innerHTML = '<table class="table"><thead><tr>'
      + '<th>Ngày tạo</th><th class="col-num">Quy mô</th>'
      + '<th style="text-align:center;">D1</th><th style="text-align:center;">D3</th>'
      + '<th style="text-align:center;">D7</th><th style="text-align:center;">D14</th>'
      + '<th style="text-align:center;">D30</th><th style="text-align:center;">15B D7</th>'
      + '</tr></thead><tbody>'
      + rows.map(function (r) {
        return '<tr>'
          + '<td class="num">' + esc(r.cohort_date) + '</td>'
          + '<td class="col-num">' + esc(fmt(r.cohort_size)) + '</td>'
          + cell(r.d1_pct, r.d1_retained, r.cohort_size)
          + cell(r.d3_pct, r.d3_retained, r.cohort_size)
          + cell(r.d7_pct, r.d7_retained, r.cohort_size)
          + cell(r.d14_pct, r.d14_retained, r.cohort_size)
          + cell(r.d30_pct, r.d30_retained, r.cohort_size)
          + cell(r.gate_15b_d7_pct, r.reached_15b_d7, r.cohort_size)
          + '</tr>';
      }).join('')
      + '</tbody></table>';
  }

  function renderFunnel(data) {
    var box = document.getElementById('biFunnelBox');
    if (!box) return;
    var stages = (data && Array.isArray(data.stages)) ? data.stages : [];
    var base = stages.length ? Number(stages[0].count || 0) : 0;
    if (!stages.length || base <= 0) {
      box.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu phễu tân thủ trong bảng <code>player_retention_daily</code>.</div>';
      return;
    }
    var colors = ['#38bdf8', '#22d3ee', '#10b981', '#f59e0b', '#fb923c', '#a78bfa'];
    box.innerHTML = stages.map(function (s, i) {
      var cnt = Number(s.count || 0);
      var pct = (cnt * 100 / base);
      var prev = i > 0 ? Number(stages[i - 1].count || 0) : base;
      var dropPct = (i > 0 && prev > 0) ? ((cnt - prev) * 100 / prev) : 0;
      var badgeHtml = i === 0
        ? '<span class="badge badge-info">100.0%</span>'
        : '<span class="badge ' + (dropPct <= -40 ? 'badge-err' : 'badge-ok') + '">' + esc(dropPct.toFixed(1)) + '%</span>';
      return '<div class="bi-funnel-row">'
        + '<div class="bi-funnel-meta"><strong>' + esc(s.label) + '</strong>' + badgeHtml + '</div>'
        + '<div class="bi-funnel-track"><div class="bi-funnel-fill" style="width:' + Math.max(0, Math.min(100, pct)).toFixed(1) + '%;background:' + colors[i % colors.length] + ';">'
        + esc(pct.toFixed(1) + '% · ' + fmt(cnt)) + '</div></div></div>';
    }).join('');
  }

  function renderEconomySection(data) {
    var box = document.getElementById('biEconChart');
    var gaugeBox = document.getElementById('biGaugeBox');
    var gaugeBadge = document.getElementById('biGaugeBadge');
    var tiles = document.getElementById('biRatioTiles');
    var wealth = document.getElementById('biWealthBox');
    if (!box) return;

    var rows = (data && Array.isArray(data.rows)) ? data.rows : [];
    var latest = data && data.latest;
    if (!rows.length) {
      box.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu kinh tế trong bảng <code>economy_daily_snapshot</code>.</div>';
    } else {
      var em = state.econMetric;
      var mapKeys = {
        gold: { f: 'total_gold_faucet', s: 'total_gold_sink', sup: 'gold_supply', label: 'Gold' },
        tv:   { f: 'total_tv_faucet',   s: 'total_tv_sink',   sup: 'tv_457_supply', label: 'TV 457' },
        gem:  { f: 'gem_faucet_total',  s: 'gem_sink_total',  sup: 'gem_supply', label: 'Gem' },
        liq:  { f: 'total_gold_faucet', s: 'total_gold_sink', sup: 'liq_37m_gold_eq', label: 'Liq37M' }
      }[em] || { f: 'total_gold_faucet', s: 'total_gold_sink', sup: 'gold_supply', label: 'Gold' };

      var W = 680, H = 250, pad = { t: 18, r: 52, b: 30, l: 52 };
      var innerW = W - pad.l - pad.r, innerH = H - pad.t - pad.b;
      var maxBar = 1, maxSup = 1;
      rows.forEach(function (r) {
        maxBar = Math.max(maxBar, Number(r[mapKeys.f] || 0), Number(r[mapKeys.s] || 0));
        maxSup = Math.max(maxSup, Number(r[mapKeys.sup] || 0));
      });
      maxBar *= 1.2;
      maxSup *= 1.12;

      var svg = svgEl('svg', { viewBox: '0 0 ' + W + ' ' + H });
      for (var g = 0; g <= 4; g++) {
        var gy = pad.t + (innerH * g) / 4;
        svg.appendChild(svgEl('line', { x1: pad.l, y1: gy, x2: W - pad.r, y2: gy, stroke: 'rgba(148,163,184,0.16)', 'stroke-dasharray': g === 4 ? '' : '4 4' }));
        var tl = svgEl('text', { x: pad.l - 6, y: gy + 4, fill: '#9aa8be', 'font-size': 10, 'text-anchor': 'end' });
        tl.textContent = fmtCompact(maxBar * (1 - g / 4));
        svg.appendChild(tl);
        var tr = svgEl('text', { x: W - pad.r + 6, y: gy + 4, fill: '#f59e0b', 'font-size': 10, 'text-anchor': 'start' });
        tr.textContent = fmtCompact(maxSup * (1 - g / 4));
        svg.appendChild(tr);
      }

      var gw = innerW / rows.length;
      var bw = Math.max(4, Math.min(18, gw * 0.34));
      var pts = [];
      var step = Math.max(1, Math.floor(rows.length / 7));

      rows.forEach(function (r, i) {
        var gx = pad.l + i * gw + gw / 2;
        var fv = Number(r[mapKeys.f] || 0);
        var sv = Number(r[mapKeys.s] || 0);
        var supV = Number(r[mapKeys.sup] || 0);
        var fh = (fv / maxBar) * innerH;
        var sh = (sv / maxBar) * innerH;
        var rf = svgEl('rect', { x: gx - bw - 1, y: pad.t + innerH - fh, width: bw, height: fh, rx: 2, fill: '#10b981', opacity: '0.85' });
        var rs = svgEl('rect', { x: gx + 1, y: pad.t + innerH - sh, width: bw, height: sh, rx: 2, fill: '#ef4444', opacity: '0.85' });
        [rf, rs].forEach(function (elBar) {
          elBar.addEventListener('mousemove', function (ev) {
            showTipLines(ev, [
              String(r.snap_date) + ' · ' + mapKeys.label,
              'Faucet: +' + fmtCompact(fv),
              'Sink: -' + fmtCompact(sv),
              'Supply: ' + fmtCompact(supV)
            ]);
          });
          elBar.addEventListener('mouseleave', hideTip);
        });
        svg.appendChild(rf);
        svg.appendChild(rs);
        pts.push(gx.toFixed(1) + ',' + (pad.t + innerH - (supV / maxSup) * innerH).toFixed(1));
        if (i % step === 0 || i === rows.length - 1) {
          var lb = svgEl('text', { x: gx, y: H - 8, fill: '#9aa8be', 'font-size': 10, 'text-anchor': 'middle' });
          lb.textContent = String(r.snap_date || '').slice(5);
          svg.appendChild(lb);
        }
      });

      if (pts.length > 1) {
        svg.appendChild(svgEl('polyline', { points: pts.join(' '), fill: 'none', stroke: '#f59e0b', 'stroke-width': 2.2 }));
      }
      box.innerHTML = '';
      box.appendChild(svg);
    }

    // Gauge D90/D15 Liq37M
    if (gaugeBox) {
      if (!latest || latest.ratio_vs_d15_liq37m == null) {
        gaugeBox.innerHTML = '<div class="bi-empty-chart">Chưa đủ chuỗi ngày để tính tỷ lệ <code>D90/D15</code>.</div>';
        if (gaugeBadge) { gaugeBadge.className = 'badge badge-muted'; gaugeBadge.textContent = '—'; }
      } else {
        var ratio = Number(latest.ratio_vs_d15_liq37m);
        var st = String(latest.computed_health_status || 'GREEN');
        var sColor = st === 'RED' ? '#ef4444' : (st === 'AMBER' ? '#f59e0b' : '#10b981');
        if (gaugeBadge) {
          gaugeBadge.className = 'badge ' + (st === 'RED' ? 'badge-err' : (st === 'AMBER' ? 'badge-warn' : 'badge-ok'));
          gaugeBadge.textContent = st;
        }
        var GW = 340, GH = 195, cx = 170, cy = 165, R = 116;
        var angOf = function (v) { return Math.PI * (1 - Math.max(0, Math.min(4, v)) / 4); };
        var ptOf = function (v, rad) { var a = angOf(v); return [cx + Math.cos(a) * rad, cy - Math.sin(a) * rad]; };
        var arcD = function (v1, v2) {
          var p1 = ptOf(v1, R), p2 = ptOf(v2, R);
          return 'M ' + p1[0].toFixed(1) + ' ' + p1[1].toFixed(1) + ' A ' + R + ' ' + R + ' 0 0 1 ' + p2[0].toFixed(1) + ' ' + p2[1].toFixed(1);
        };
        var gsvg = svgEl('svg', { viewBox: '0 0 ' + GW + ' ' + GH });
        [
          [0, 0.8, '#ef4444'],
          [0.8, 1.2, '#f59e0b'],
          [1.2, 1.9, '#10b981'],
          [1.9, 2.5, '#f59e0b'],
          [2.5, 4.0, '#ef4444']
        ].forEach(function (sg) {
          gsvg.appendChild(svgEl('path', { d: arcD(sg[0], sg[1]), fill: 'none', stroke: sg[2], 'stroke-width': 20, opacity: '0.88' }));
        });
        var tip = ptOf(ratio, R - 16);
        gsvg.appendChild(svgEl('line', { x1: cx, y1: cy, x2: tip[0].toFixed(1), y2: tip[1].toFixed(1), stroke: '#ffffff', 'stroke-width': 4, 'stroke-linecap': 'round' }));
        gsvg.appendChild(svgEl('circle', { cx: cx, cy: cy, r: 8, fill: sColor, stroke: '#0b1019', 'stroke-width': 3 }));
        var vt = svgEl('text', { x: cx, y: cy - 30, fill: '#f1f5f9', 'font-size': 28, 'font-weight': '700', 'text-anchor': 'middle' });
        vt.textContent = ratio.toFixed(2) + 'x';
        gsvg.appendChild(vt);
        var stxt = svgEl('text', { x: cx, y: cy - 12, fill: sColor, 'font-size': 11.5, 'font-weight': '700', 'text-anchor': 'middle' });
        stxt.textContent = 'Mục tiêu S2b: 1.2x – 1.9x';
        gsvg.appendChild(stxt);
        gaugeBox.innerHTML = '';
        gaugeBox.appendChild(gsvg);
      }
    }

    if (tiles) {
      var list = [
        ['Gold', latest ? latest.ratio_vs_d15_gold : null],
        ['TV 457', latest ? latest.ratio_vs_d15_tv : null],
        ['Gem', latest ? latest.ratio_vs_d15_gem : null],
        ['Liq37M', latest ? latest.ratio_vs_d15_liq37m : null]
      ];
      tiles.innerHTML = list.map(function (it) {
        var v = it[1];
        var txt = v != null ? Number(v).toFixed(2) + 'x' : '—';
        return '<div class="bi-mini-tile"><div style="font-size:10.5px;color:var(--ink-muted);">' + esc(it[0]) + '</div>'
          + '<div class="num" style="font-size:15px;font-weight:700;">' + esc(txt) + '</div></div>';
      }).join('');
    }

    if (wealth) {
      var pcts = (data && Array.isArray(data.percentiles)) ? data.percentiles : [];
      if (!pcts.length) {
        wealth.innerHTML = '<div style="padding:18px;text-align:center;color:var(--ink-muted);font-size:13px;">Chưa có dữ liệu phân vị tài sản.</div>';
      } else {
        wealth.innerHTML = '<table class="table"><thead><tr>'
          + '<th>Cohort</th><th class="col-num">Acc</th><th class="col-num">TB Gold</th><th class="col-num">TB TV</th>'
          + '<th class="col-num">P50 Liq</th><th class="col-num">P90 Liq</th><th class="col-num">P99 Liq</th>'
          + '</tr></thead><tbody>'
          + pcts.map(function (p) {
            return '<tr><td><strong>' + esc(p.cohort) + '</strong></td>'
              + '<td class="col-num">' + esc(fmt(p.active_accounts)) + '</td>'
              + '<td class="col-num">' + esc(fmtCompact(p.avg_gold_per_cap)) + '</td>'
              + '<td class="col-num">' + esc(Number(p.avg_tv_per_cap || 0).toFixed(1)) + '</td>'
              + '<td class="col-num">' + esc(fmtCompact(p.p50_liq_37m)) + '</td>'
              + '<td class="col-num">' + esc(fmtCompact(p.p90_liq_37m)) + '</td>'
              + '<td class="col-num">' + esc(fmtCompact(p.p99_liq_37m)) + '</td></tr>';
          }).join('')
          + '</tbody></table>';
      }
    }
  }

  function renderChurnAndAlerts(data) {
    var feed = document.getElementById('biAlertFeed');
    var churnTbl = document.getElementById('biChurnTable');
    var churnBadge = document.getElementById('biChurnCountBadge');

    if (feed) {
      var alerts = (data && Array.isArray(data.alerts)) ? data.alerts : [];
      if (!alerts.length) {
        feed.innerHTML = '<div style="color:var(--ink-muted);font-size:13px;padding:12px 0;">Không có cảnh báo nào trong khoảng lọc này.</div>';
      } else {
        feed.innerHTML = alerts.map(function (a) {
          var bCls = a.severity === 'RED' ? 'badge-err' : (a.severity === 'AMBER' ? 'badge-warn' : 'badge-info');
          return '<div class="bi-alert-item sev-' + esc(a.severity) + '">'
            + '<div style="display:flex;justify-content:space-between;gap:8px;align-items:center;margin-bottom:4px;">'
            + '  <strong>' + esc(a.metric_key) + '</strong>'
            + '  <span style="display:flex;gap:6px;align-items:center;"><span class="badge ' + bCls + '">' + esc(a.severity) + '</span>'
            + '  <span style="font-size:11px;color:var(--ink-muted);">' + esc(a.created_at) + '</span></span>'
            + '</div>'
            + '<div style="color:#cbd5e1;">' + esc(a.summary_vi) + '</div>'
            + (a.suggested_action ? '<div style="margin-top:4px;font-size:11.5px;color:var(--accent-hover);">→ ' + esc(a.suggested_action) + '</div>' : '')
            + '</div>';
        }).join('');
      }
    }

    if (churnTbl) {
      var q = (data && Array.isArray(data.churn_queue)) ? data.churn_queue : [];
      if (churnBadge) churnBadge.textContent = q.length + ' acc';
      if (!q.length) {
        churnTbl.innerHTML = '<div style="padding:18px;text-align:center;color:var(--ink-muted);font-size:13px;">Chưa có tài khoản có nguy cơ rời bỏ.</div>';
      } else {
        churnTbl.innerHTML = '<table class="table"><thead><tr>'
          + '<th>Account</th><th>Tier</th><th class="col-num">Nghỉ</th><th class="col-num">Max SM</th><th class="col-num">THD</th><th>Lần cuối</th>'
          + '</tr></thead><tbody>'
          + q.map(function (c) {
            var cls = c.payer_tier === 'WHALE' ? 'badge-warn' : (c.payer_tier === 'DOLPHIN' ? 'badge-info' : 'badge-muted');
            return '<tr><td class="num">#' + esc(c.account_id) + '</td>'
              + '<td><span class="badge ' + cls + '">' + esc(c.payer_tier) + '</span></td>'
              + '<td class="col-num">' + esc(c.idle_days) + 'd</td>'
              + '<td class="col-num">' + esc(fmtCompact(c.peak_power)) + '</td>'
              + '<td class="col-num">' + esc(c.thd_pieces) + '/5</td>'
              + '<td class="num" style="font-size:12px;">' + esc(c.last_active_date) + '</td></tr>';
          }).join('')
          + '</tbody></table>';
      }
    }
  }

  function renderFeatures(data) {
    var box = document.getElementById('biFeatGrid');
    var badge = document.getElementById('biFeatCountBadge');
    if (!box) return;
    var rows = (data && Array.isArray(data.rows)) ? data.rows : [];
    if (badge) badge.textContent = rows.length + ' tính năng';
    if (!rows.length) {
      box.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu sử dụng tính năng trong bảng <code>feature_usage_daily</code>.</div>';
      return;
    }
    box.innerHTML = '<div class="bi-feat-grid">' + rows.map(function (f) {
      var pct = Math.max(0, Math.min(100, Number(f.adoption_pct || 0)));
      var lift = Number(f.d7_retention_lift_pp || 0);
      return '<div class="bi-feat-card ' + (f.is_enabled ? 'is-on' : '') + '">'
        + '<div style="display:flex;justify-content:space-between;align-items:flex-start;gap:6px;">'
        + '  <span class="bi-feat-key">' + esc(f.feature_key) + '</span>'
        + '  <span class="badge ' + (f.is_enabled ? 'badge-ok' : 'badge-muted') + '">' + (f.is_enabled ? 'ON' : 'OFF') + '</span>'
        + '</div>'
        + '<div style="display:flex;justify-content:space-between;font-size:12px;color:var(--ink-muted);">'
        + '  <span>Adoption (' + esc(fmt(f.dau_users)) + '/' + esc(fmt(f.dau_eligible)) + ')</span>'
        + '  <b class="num" style="color:var(--ink);">' + esc(pct.toFixed(1)) + '%</b>'
        + '</div>'
        + '<div class="bi-feat-bar"><span style="width:' + pct.toFixed(1) + '%;"></span></div>'
        + '<div style="display:flex;justify-content:space-between;font-size:11.5px;color:var(--ink-muted);">'
        + '  <span>Sink: <b style="color:var(--ink);">' + esc(fmtCompact(f.gold_sunk) + ' G / ' + fmt(f.tv_sunk) + ' TV') + '</b></span>'
        + '  <span>D7 Lift: <b style="color:' + (lift >= 0 ? '#6ee7b7' : '#fca5a5') + ';">' + esc((lift >= 0 ? '+' : '') + lift.toFixed(1) + 'pp') + '</b></span>'
        + '</div></div>';
    }).join('') + '</div>';
  }

  function renderBossCadence(data) {
    var cbox = document.getElementById('biBossChart');
    var tbox = document.getElementById('biBossTable');
    if (!cbox || !tbox) return;
    var rows = (data && Array.isArray(data.rows)) ? data.rows : [];
    if (!rows.length) {
      cbox.innerHTML = '<div class="bi-empty-chart">Chưa có dữ liệu Boss trong bảng <code>boss_activity_hourly</code>.</div>';
      tbox.innerHTML = '';
      return;
    }

    var W = 560, H = Math.max(140, rows.length * 42 + 40), pad = { t: 14, r: 16, b: 26, l: 138 };
    var innerW = W - pad.l - pad.r, innerH = H - pad.t - pad.b;
    var rowH = innerH / rows.length;
    var svg = svgEl('svg', { viewBox: '0 0 ' + W + ' ' + H });
    var segs = [
      { k: 'kills_classic_a', c: '#64748b', n: 'Classic' },
      { k: 'kills_midlate_b', c: '#38bdf8', n: 'Mid-Late' },
      { k: 'kills_thd_4p', c: '#f59e0b', n: 'THD 4p' },
      { k: 'kills_thd_5p', c: '#ef4444', n: 'THD 5p' }
    ];

    rows.forEach(function (b, idx) {
      var tot = Math.max(1, Number(b.total_kills || 0));
      var y = pad.t + idx * rowH + 6;
      var bh = Math.max(16, rowH - 12);
      var lbl = svgEl('text', { x: pad.l - 8, y: y + bh / 2 + 4, fill: '#f1f5f9', 'font-size': 11, 'text-anchor': 'end' });
      lbl.textContent = String(b.boss_name || ('Boss #' + b.boss_id));
      svg.appendChild(lbl);

      var ax = pad.l;
      segs.forEach(function (sd) {
        var val = Number(b[sd.k] || 0);
        var w = (val / tot) * innerW;
        if (w <= 0) return;
        var rect = svgEl('rect', { x: ax, y: y, width: w, height: bh, fill: sd.c });
        rect.addEventListener('mousemove', function (ev) {
          showTipLines(ev, [
            String(b.boss_name) + ' · ' + sd.n,
            'Hạ: ' + fmt(val) + '/' + fmt(tot) + ' (' + (val * 100 / tot).toFixed(1) + '%)'
          ]);
        });
        rect.addEventListener('mouseleave', hideTip);
        svg.appendChild(rect);
        ax += w;
      });
    });

    var lx = pad.l;
    segs.forEach(function (sd) {
      svg.appendChild(svgEl('rect', { x: lx, y: H - 14, width: 10, height: 10, rx: 2, fill: sd.c }));
      var t = svgEl('text', { x: lx + 14, y: H - 5, fill: '#9aa8be', 'font-size': 10 });
      t.textContent = sd.n;
      svg.appendChild(t);
      lx += 88;
    });

    cbox.innerHTML = '';
    cbox.appendChild(svg);

    tbox.innerHTML = '<table class="table"><thead><tr>'
      + '<th>Boss</th><th class="col-num">Kills</th><th class="col-num">TTK TB</th>'
      + '<th class="col-num">THD 4p%</th><th class="col-num">THD 5p%</th><th class="col-num">TV rơi</th>'
      + '</tr></thead><tbody>'
      + rows.map(function (b) {
        var sh5 = Number(b.thd_5p_share_pct || 0);
        return '<tr><td><strong>' + esc(b.boss_name) + '</strong></td>'
          + '<td class="col-num">' + esc(fmt(b.total_kills)) + '</td>'
          + '<td class="col-num">' + esc(Number(b.weighted_avg_ttk_sec || 0).toFixed(1)) + 's</td>'
          + '<td class="col-num">' + esc(Number(b.thd_4p_share_pct || 0).toFixed(1)) + '%</td>'
          + '<td class="col-num"><span class="badge ' + (sh5 > 70 ? 'badge-err' : (sh5 > 55 ? 'badge-warn' : 'badge-ok')) + '">' + esc(sh5.toFixed(1)) + '%</span></td>'
          + '<td class="col-num">' + esc(fmt(b.tv_dropped)) + '</td></tr>';
      }).join('')
      + '</tbody></table>';
  }

  function renderRulesTable(data) {
    var box = document.getElementById('biRulesTable');
    if (!box) return;
    var rows = (data && Array.isArray(data.rows)) ? data.rows : [];
    if (!rows.length) {
      box.innerHTML = '<div style="padding:18px;text-align:center;color:var(--ink-muted);font-size:13px;">Chưa có quy tắc cảnh báo nào trong bảng <code>bi_alert_rules</code>.</div>';
      return;
    }
    box.innerHTML = '<table class="table"><thead><tr>'
      + '<th>metric_key</th><th>Nhãn</th><th>So sánh</th><th class="col-num">Amber</th><th class="col-num">Red</th>'
      + '<th class="col-num">Cooldown</th><th>Kênh</th><th>Trạng thái</th><th>Thao tác</th>'
      + '</tr></thead><tbody>'
      + rows.map(function (r, idx) {
        var amb = (r.amber_min != null ? r.amber_min : '—') + ' .. ' + (r.amber_max != null ? r.amber_max : '—');
        var red = (r.red_min != null ? r.red_min : '—') + ' .. ' + (r.red_max != null ? r.red_max : '—');
        return '<tr>'
          + '<td><code style="font-size:11.5px;color:var(--accent-hover);">' + esc(r.metric_key) + '</code></td>'
          + '<td>' + esc(r.label_vi) + '</td>'
          + '<td class="num">' + esc(r.comparator) + '</td>'
          + '<td class="col-num">' + esc(amb) + '</td>'
          + '<td class="col-num">' + esc(red) + '</td>'
          + '<td class="col-num">' + esc(r.cooldown_sec) + 's</td>'
          + '<td><span class="badge badge-info">' + esc(r.channel) + '</span></td>'
          + '<td><span class="badge ' + (r.enabled ? 'badge-ok' : 'badge-muted') + '">' + (r.enabled ? 'BẬT' : 'TẮT') + '</span></td>'
          + '<td><button type="button" class="btn btn-sm" data-bi-rule-edit="' + idx + '">Sửa</button></td>'
          + '</tr>';
      }).join('')
      + '</tbody></table>';

    box.querySelectorAll('[data-bi-rule-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var r = rows[Number(btn.dataset.biRuleEdit)];
        if (r) openRuleModal(r);
      });
    });
  }

  function openRuleModal(rule) {
    if (!CORE.openModal) return;
    var r = rule || {
      metric_key: '', label_vi: '', comparator: 'GT',
      amber_min: '', amber_max: '', red_min: '', red_max: '',
      cooldown_sec: 900, channel: 'BOTH', enabled: true
    };
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="form-grid">'
      + '    <div class="form-group"><label for="biRuleKey">metric_key</label>'
      + '      <input id="biRuleKey" class="input" value="' + esc(r.metric_key) + '"' + (rule ? ' readonly' : '') + ' placeholder="VD: ECON_D90_D15_LIQ37M"></div>'
      + '    <div class="form-group"><label for="biRuleLabel">Nhãn tiếng Việt</label>'
      + '      <input id="biRuleLabel" class="input" value="' + esc(r.label_vi) + '" placeholder="Tên mô tả cảnh báo"></div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group"><label for="biRuleComp">So sánh</label>'
      + '      <select id="biRuleComp" class="select">'
      + '        <option value="GT"' + (r.comparator === 'GT' ? ' selected' : '') + '>GT (&gt; ngưỡng)</option>'
      + '        <option value="LT"' + (r.comparator === 'LT' ? ' selected' : '') + '>LT (&lt; ngưỡng)</option>'
      + '        <option value="OUTSIDE_RANGE"' + (r.comparator === 'OUTSIDE_RANGE' ? ' selected' : '') + '>OUTSIDE_RANGE</option>'
      + '      </select></div>'
      + '    <div class="form-group"><label for="biRuleChannel">Kênh gửi</label>'
      + '      <select id="biRuleChannel" class="select">'
      + '        <option value="BOTH"' + (r.channel === 'BOTH' ? ' selected' : '') + '>BOTH (Discord + Telegram)</option>'
      + '        <option value="DISCORD"' + (r.channel === 'DISCORD' ? ' selected' : '') + '>DISCORD</option>'
      + '        <option value="TELEGRAM"' + (r.channel === 'TELEGRAM' ? ' selected' : '') + '>TELEGRAM</option>'
      + '        <option value="NONE"' + (r.channel === 'NONE' ? ' selected' : '') + '>NONE</option>'
      + '      </select></div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group"><label for="biRuleAmbMin">Amber Min</label><input id="biRuleAmbMin" class="input num" type="number" step="0.001" value="' + esc(r.amber_min == null ? '' : r.amber_min) + '"></div>'
      + '    <div class="form-group"><label for="biRuleAmbMax">Amber Max</label><input id="biRuleAmbMax" class="input num" type="number" step="0.001" value="' + esc(r.amber_max == null ? '' : r.amber_max) + '"></div>'
      + '    <div class="form-group"><label for="biRuleRedMin">Red Min</label><input id="biRuleRedMin" class="input num" type="number" step="0.001" value="' + esc(r.red_min == null ? '' : r.red_min) + '"></div>'
      + '    <div class="form-group"><label for="biRuleRedMax">Red Max</label><input id="biRuleRedMax" class="input num" type="number" step="0.001" value="' + esc(r.red_max == null ? '' : r.red_max) + '"></div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group"><label for="biRuleCooldown">Cooldown (giây, 60–86400)</label><input id="biRuleCooldown" class="input num" type="number" min="60" max="86400" value="' + esc(r.cooldown_sec || 900) + '"></div>'
      + '    <div class="form-group" style="justify-content:flex-end;"><label style="display:flex;align-items:center;gap:8px;cursor:pointer;"><input id="biRuleEnabled" type="checkbox"' + (r.enabled ? ' checked' : '') + '> Kích hoạt quy tắc này</label></div>'
      + '  </div>'
      + '  <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
      + '    <button type="button" id="biRuleCancel" class="btn">Hủy</button>'
      + '    <button type="button" id="biRuleSave" class="btn btn-primary">Lưu quy tắc</button>'
      + '  </div>'
      + '</div>';

    var body = CORE.openModal(rule ? ('Sửa Quy Tắc: ' + rule.metric_key) : 'Thêm Quy Tắc Cảnh Báo BI', html, '560px');
    if (!body) return;
    body.querySelector('#biRuleCancel').addEventListener('click', CORE.closeModal);
    body.querySelector('#biRuleSave').addEventListener('click', async function () {
      var btn = this;
      var payload = {
        metric_key: body.querySelector('#biRuleKey').value.trim(),
        label_vi: body.querySelector('#biRuleLabel').value.trim(),
        comparator: body.querySelector('#biRuleComp').value,
        channel: body.querySelector('#biRuleChannel').value,
        amber_min: body.querySelector('#biRuleAmbMin').value.trim(),
        amber_max: body.querySelector('#biRuleAmbMax').value.trim(),
        red_min: body.querySelector('#biRuleRedMin').value.trim(),
        red_max: body.querySelector('#biRuleRedMax').value.trim(),
        cooldown_sec: Number(body.querySelector('#biRuleCooldown').value || 900),
        enabled: body.querySelector('#biRuleEnabled').checked
      };
      btn.disabled = true;
      try {
        var res = await biPost('bi_alert_rule_save', payload);
        toast(res.message || (res.ok ? 'Đã lưu quy tắc.' : 'Không lưu được quy tắc.'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          CORE.closeModal();
          await loadRules();
        }
      } catch (err) {
        toast('Lỗi kết nối khi lưu quy tắc BI.', 'err');
      } finally {
        btn.disabled = false;
      }
    });
  }

  function exportSnapshotJson() {
    var snap = {
      exported_at: new Date().toISOString(),
      days: state.days,
      payer_tier: state.tier,
      data: state.cache
    };
    var blob = new Blob([JSON.stringify(snap, null, 2)], { type: 'application/json;charset=utf-8' });
    var url = URL.createObjectURL(blob);
    var a = document.createElement('a');
    a.href = url;
    a.download = 'nro_bi_snapshot_' + state.days + 'd_' + state.tier.toLowerCase() + '.json';
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
    toast('Đã xuất Snapshot BI JSON.', 'ok');
  }

  async function loadOverview() {
    try {
      var res = await biGet('bi_overview', { days: state.days, payer_tier: state.tier });
      if (!res || !res.ok) {
        toast((res && res.message) || 'Không tải được tổng quan BI.', 'err');
        return;
      }
      state.cache.overview = res;
      updateStatusHeader(res);
      renderKpiStrip(res);
      renderDauChart(res);
      renderRevenueBox(res);
    } catch (err) {
      toast('Lỗi tải tổng quan BI.', 'err');
    }
  }

  async function loadCohortAndFunnel() {
    try {
      var pair = await Promise.all([
        biGet('bi_retention_cohort', { days: state.days, payer_tier: state.tier }),
        biGet('bi_newbie_funnel', { days: state.days, payer_tier: state.tier })
      ]);
      if (pair[0] && pair[0].ok) {
        state.cache.cohort = pair[0];
        renderCohortHeatmap(pair[0]);
      }
      if (pair[1] && pair[1].ok) {
        state.cache.funnel = pair[1];
        renderFunnel(pair[1]);
      }
    } catch (err) {
      toast('Lỗi tải dữ liệu Cohort/Funnel.', 'err');
    }
  }

  async function loadEconomy() {
    try {
      var res = await biGet('bi_economy_health', { days: state.days, payer_tier: state.tier });
      if (res && res.ok) {
        state.cache.economy = res;
        updateStatusHeader(res);
        renderEconomySection(res);
      }
    } catch (err) {
      toast('Lỗi tải dữ liệu kinh tế BI.', 'err');
    }
  }

  async function loadChurnAlerts() {
    try {
      var res = await biGet('bi_churn_alerts', { days: state.days, severity: state.sevFilter });
      if (res && res.ok) {
        state.cache.churn = res;
        renderChurnAndAlerts(res);
      }
    } catch (err) {
      toast('Lỗi tải lịch sử cảnh báo & Churn.', 'err');
    }
  }

  async function loadFeaturesAndBosses() {
    try {
      var pair = await Promise.all([
        biGet('bi_feature_adoption', { days: state.days }),
        biGet('bi_boss_cadence', { days: Math.min(state.days, 30) })
      ]);
      if (pair[0] && pair[0].ok) {
        state.cache.features = pair[0];
        renderFeatures(pair[0]);
      }
      if (pair[1] && pair[1].ok) {
        state.cache.bosses = pair[1];
        renderBossCadence(pair[1]);
      }
    } catch (err) {
      toast('Lỗi tải dữ liệu tính năng/Boss BI.', 'err');
    }
  }

  async function loadRules() {
    try {
      var res = await biGet('bi_alert_rules_get', {});
      if (res && res.ok) {
        state.cache.rules = res;
        renderRulesTable(res);
      }
    } catch (err) {
      toast('Lỗi tải quy tắc cảnh báo BI.', 'err');
    }
  }

  async function loadActiveTab(forceOverview) {
    ensureBiShell();
    var titleEl = document.getElementById('topbarTitle');
    if (titleEl) titleEl.textContent = 'BI Analytics & Player Telemetry';
    if (forceOverview || !state.cache.overview) {
      await loadOverview();
    }
    if (state.subtab === 'overview') {
      await loadCohortAndFunnel();
    } else if (state.subtab === 'economy') {
      await Promise.all([loadEconomy(), loadChurnAlerts()]);
    } else if (state.subtab === 'ops') {
      await Promise.all([loadFeaturesAndBosses(), loadChurnAlerts(), loadRules()]);
    }
  }

  CORE.registerViewLoader('bi', function () {
    loadActiveTab(true);
  });
})();
