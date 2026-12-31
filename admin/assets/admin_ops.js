(function () {
  'use strict';

  var CORE = window.NRO_ADMIN_CORE;
  if (!CORE) return;

  var apiGet = CORE.apiGet;
  var apiPost = CORE.apiPost;
  var esc = CORE.esc;
  var fmt = CORE.fmt;
  var iconHtml = CORE.iconHtml;
  var headIconHtml = CORE.headIconHtml || function () { return ''; };
  var flagIconHtml = CORE.flagIconHtml || function (fid, ficon, cls) { return Number(ficon) > 0 ? iconHtml(ficon, -1, cls) : ''; };
  var planetLabel = CORE.planetLabel;
  var toast = CORE.toast;
  var debounce = CORE.debounce;
  var openModal = CORE.openModal;
  var closeModal = CORE.closeModal;

  function offlineBannerHtml(title, desc) {
    return '<div class="bridge-offline-banner">'
      + '<svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">'
      + '<path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/>'
      + '<line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>'
      + '</svg>'
      + '<div><strong>' + esc(title) + '</strong><span>' + esc(desc) + '</span></div>'
      + '</div>';
  }

  function safeErr(err, fallback) {
    return (err && err.message) ? err.message : (fallback || 'Có lỗi xảy ra');
  }

  // =========================================================================
  // 1. ENHANCED EVENTS LIST, BXH SU KIEN & NHAT KY (#evTabList)
  // =========================================================================
  var evDetailState = {
    data: null,
    sortBy: 'point_sukien'
  };

  function ensureEventsListShell() {
    var root = document.getElementById('evTabList');
    if (!root || root.dataset.opsMounted === '1') return root;
    root.dataset.opsMounted = '1';
    root.innerHTML = ''
      + '<div class="card">'
      + '  <div class="card-head">'
      + '    <div><h2>Danh Sách Sự Kiện Chi Tiết &amp; Boss Liên Quan</h2></div>'
      + '    <div class="toolbar">'
      + '      <span id="evListActiveBadge" class="badge badge-muted">Đang tải...</span>'
      + '      <span id="evListSyncBadge" class="badge badge-muted">Chờ đồng bộ</span>'
      + '      <button type="button" id="evListRefreshBtn" class="btn btn-sm">Làm mới</button>'
      + '    </div>'
      + '  </div>'
      + '  <div class="table-wrap">'
      + '    <table class="table">'
      + '      <thead>'
      + '        <tr>'
      + '          <th>Sự kiện / Nhãn</th>'
      + '          <th>Key</th>'
      + '          <th>Trạng thái</th>'
      + '          <th>Boss sự kiện liên quan</th>'
      + '          <th>Mô tả chi tiết</th>'
      + '          <th>Thao tác nhanh</th>'
      + '        </tr>'
      + '      </thead>'
      + '      <tbody id="evListTableBody"><tr><td colspan="6" class="empty-row">Đang tải danh sách sự kiện...</td></tr></tbody>'
      + '    </table>'
      + '  </div>'
      + '</div>'
      + '<div class="grid-2">'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h3>BXH Sự Kiện &amp; Thách Đấu Whis</h3>'
      + '      <div class="toolbar" style="gap:5px;">'
      + '        <button type="button" class="chip-btn" data-ev-sort="point_sukien">Điểm SK</button>'
      + '        <button type="button" class="chip-btn" data-ev-sort="point_maydam">Máy Đấm</button>'
      + '        <button type="button" class="chip-btn" data-ev-sort="thachdauwhis">Whis</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>#</th>'
      + '            <th>Nhân vật</th>'
      + '            <th class="col-num">Điểm SK</th>'
      + '            <th class="col-num">Máy Đấm</th>'
      + '            <th class="col-num">Whis</th>'
      + '            <th class="col-num">Khác (SK1/2/EP)</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="evTopTableBody"><tr><td colspan="6" class="empty-row">Đang tải BXH sự kiện...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '  </div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h3>Nhật Ký Bật / Tắt Sự Kiện</h3>'
      + '      <span id="evLogsCountBadge" class="badge badge-muted">0 dòng</span>'
      + '    </div>'
      + '    <div class="card-body">'
      + '      <div id="evLogsList" class="log-list"><div style="color:var(--ink-muted);font-size:13px;">Đang tải nhật ký...</div></div>'
      + '    </div>'
      + '  </div>'
      + '</div>';

    document.getElementById('evListRefreshBtn').addEventListener('click', loadEventsDetail);
    root.querySelectorAll('[data-ev-sort]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        evDetailState.sortBy = btn.dataset.evSort;
        renderEventsTopTable();
      });
    });
    return root;
  }

  function renderEventsTopTable() {
    var root = document.getElementById('evTabList');
    if (root) {
      root.querySelectorAll('[data-ev-sort]').forEach(function (btn) {
        var active = btn.dataset.evSort === evDetailState.sortBy;
        btn.style.borderColor = active ? 'var(--accent)' : '';
        btn.style.color = active ? 'var(--accent-hover)' : '';
      });
    }
    var tb = document.getElementById('evTopTableBody');
    if (!tb) return;
    var rows = (evDetailState.data && Array.isArray(evDetailState.data.top_events))
      ? evDetailState.data.top_events.slice()
      : [];
    if (!rows.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty-row">Chưa có dữ liệu điểm sự kiện nào.</td></tr>';
      return;
    }
    var field = evDetailState.sortBy || 'point_sukien';
    rows.sort(function (a, b) {
      var diff = Number(b[field] || 0) - Number(a[field] || 0);
      if (diff !== 0) return diff;
      return Number(b.point_sukien || 0) - Number(a.point_sukien || 0);
    });
    tb.innerHTML = rows.map(function (r, idx) {
      var rankBadge = idx === 0 ? 'badge-warn' : (idx < 3 ? 'badge-info' : 'badge-muted');
      var extraPts = [
        Number(r.point_sukien1 || 0),
        Number(r.point_sukien2 || 0),
        Number(r.event_point || 0)
      ].join(' / ');
      return '<tr>'
        + '<td><span class="badge ' + rankBadge + ' num">#' + (idx + 1) + '</span></td>'
        + '<td><div class="entity-cell">' + headIconHtml(r.head, 'item-icon-sm') + '<div><strong>' + esc(r.name || ('Player #' + r.id)) + '</strong>'
        + '  <div class="boss-sub-meta">ID #' + esc(r.id) + ' · ' + planetLabel(Number(r.gender)) + '</div></div></div></td>'
        + '<td class="col-num" style="' + (field === 'point_sukien' ? 'color:var(--accent-hover);font-weight:700;' : '') + '">' + fmt(r.point_sukien || 0) + '</td>'
        + '<td class="col-num" style="' + (field === 'point_maydam' ? 'color:var(--accent-hover);font-weight:700;' : '') + '">' + fmt(r.point_maydam || 0) + '</td>'
        + '<td class="col-num" style="' + (field === 'thachdauwhis' ? 'color:var(--accent-hover);font-weight:700;' : '') + '">' + fmt(r.thachdauwhis || 0) + '</td>'
        + '<td class="col-num" style="color:var(--ink-muted);font-size:11.5px;">' + esc(extraPts) + '</td>'
        + '</tr>';
    }).join('');
  }

  function renderEventsDetail(data) {
    evDetailState.data = data;
    var activeBadge = document.getElementById('evListActiveBadge');
    if (activeBadge) {
      var act = Number(data.active_count || 0);
      var tot = Number(data.total_count || (data.events_list || []).length);
      activeBadge.className = act > 0 ? 'badge badge-ok' : 'badge badge-muted';
      activeBadge.textContent = 'Đang bật ' + act + '/' + tot + (data.updated_at ? ' · ' + data.updated_at : '');
    }
    var syncBadge = document.getElementById('evListSyncBadge');
    if (syncBadge) {
      if (data.bridge_synced || data.bridge_online) {
        syncBadge.className = 'badge badge-ok';
        syncBadge.textContent = 'Java Bridge Online';
      } else {
        syncBadge.className = 'badge badge-warn';
        syncBadge.textContent = 'File Disk (Bridge Offline)';
      }
    }

    var tb = document.getElementById('evListTableBody');
    var list = Array.isArray(data.events_list) ? data.events_list : [];
    if (!list.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty-row">Không có danh sách sự kiện.</td></tr>';
    } else {
      tb.innerHTML = list.map(function (ev) {
        var on = Boolean(ev.enabled);
        var isPar = Boolean(ev.parallel);
        return '<tr>'
          + '<td><div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">'
          + '  <strong>' + esc(ev.label || ev.key) + '</strong>'
          + (isPar ? '<span class="badge badge-info">Song song</span>' : '<span class="badge badge-muted">Chính (1/lần)</span>')
          + (ev.badge ? '<span class="badge badge-warn">' + esc(ev.badge) + '</span>' : '')
          + '</div></td>'
          + '<td><code style="font-size:11.5px;color:var(--ink-muted);">' + esc(ev.key) + '</code></td>'
          + '<td><span class="badge ' + (on ? 'badge-ok' : 'badge-muted') + '">'
          + '  <span class="status-dot-sm ' + (on ? 'is-on' : 'is-off') + '"></span>'
          + (on ? 'ĐANG BẬT' : 'TẮT') + '</span></td>'
          + '<td style="max-width:210px;font-size:12px;color:#fde68a;">' + esc(ev.boss_hint || '—') + '</td>'
          + '<td style="max-width:280px;font-size:12.5px;color:#cbd5e1;">' + esc(ev.desc || '') + '</td>'
          + '<td><button type="button" class="btn btn-sm ' + (on ? 'btn-danger' : 'btn-ok') + '" data-ev-quick-toggle="' + esc(ev.key) + '" data-ev-parallel="' + (isPar ? '1' : '0') + '" data-ev-next="' + (on ? '0' : '1') + '">'
          + (on ? 'Tắt nhanh' : 'Bật nhanh') + '</button></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-ev-quick-toggle]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var key = btn.dataset.evQuickToggle;
          var isPar = btn.dataset.evParallel === '1';
          var nextVal = btn.dataset.evNext === '1';
          var nextMap = Object.assign({}, (evDetailState.data && evDetailState.data.events) || {});
          if (nextVal && !isPar) {
            list.forEach(function (other) {
              if (!other.parallel && other.key !== key) {
                nextMap[other.key] = false;
              }
            });
          }
          nextMap[key] = nextVal;
          btn.disabled = true;
          try {
            var res = await apiPost('events_save', { events: nextMap });
            toast(res.message || (res.ok ? ('Đã ' + (nextVal ? 'bật' : 'tắt') + ' sự kiện ' + key) : 'Lỗi lưu sự kiện'), res.ok ? 'ok' : 'err');
            if (res.ok) await loadEventsDetail();
          } catch (err) {
            toast(safeErr(err, 'Lỗi kết nối khi lưu sự kiện'), 'err');
          } finally {
            btn.disabled = false;
          }
        });
      });
    }

    renderEventsTopTable();

    var logs = Array.isArray(data.logs) ? data.logs : [];
    var cntBadge = document.getElementById('evLogsCountBadge');
    if (cntBadge) cntBadge.textContent = logs.length + ' dòng';
    var logsEl = document.getElementById('evLogsList');
    if (!logs.length) {
      logsEl.innerHTML = '<div style="color:var(--ink-muted);font-size:13px;">Chưa có nhật ký bật/tắt sự kiện nào.</div>';
    } else {
      logsEl.innerHTML = logs.map(function (l) {
        return '<div class="log-row">'
          + '<div class="log-msg"><span class="badge badge-info">' + esc(l.module || 'events') + '</span> <strong>' + esc(l.actor || 'admin') + '</strong>: ' + esc(l.message || '') + '</div>'
          + '<div class="log-meta">' + esc(l.time || '') + (l.ip ? ' · ' + esc(l.ip) : '') + '</div>'
          + '</div>';
      }).join('');
    }
  }

  async function loadEventsDetail() {
    ensureEventsListShell();
    try {
      var data = await apiGet('events_detail');
      if (!data.ok) {
        toast(data.message || 'Không tải được chi tiết sự kiện', 'err');
        return;
      }
      renderEventsDetail(data);
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải chi tiết sự kiện'), 'err');
    }
  }

  CORE.registerViewLoader('events:list', loadEventsDetail);

  // =========================================================================
  // 2. MODULE 05 — BOT AO LIVE (#view-bots)
  // =========================================================================
  var botsState = {
    bridgeOnline: false,
    rows: [],
    stats: {}
  };

  function ensureBotsShell() {
    var root = document.getElementById('view-bots');
    if (!root || root.dataset.opsMounted === '1') return root;
    root.dataset.opsMounted = '1';
    root.innerHTML = ''
      + '<div id="botModOfflineWrap" style="display:none;"></div>'
      + '<div id="botModStatsGrid" class="stats-grid">'
      + '  <div class="stat-card"><div class="stat-label">Tổng Bot Đang Chạy</div><div class="stat-value is-accent">0</div></div>'
      + '  <div class="stat-card"><div class="stat-label">Bot Up Quái</div><div class="stat-value is-ok">0</div></div>'
      + '  <div class="stat-card"><div class="stat-label">Bot Thương Nhân</div><div class="stat-value">0</div></div>'
      + '  <div class="stat-card"><div class="stat-label">Săn Boss / PK</div><div class="stat-value">0</div></div>'
      + '</div>'
      + '<div class="card">'
      + '  <div class="card-head">'
      + '    <h2>Quản Lý Bot Ảo Live</h2>'
      + '    <div class="toolbar">'
      + '      <input id="botModSearch" class="input" style="width:210px;" placeholder="Tìm tên Bot / Map...">'
      + '      <select id="botModTypeFilter" class="select" style="width:165px;">'
      + '        <option value="">Tất cả loại Bot</option>'
      + '        <option value="0">Up Quái (Train)</option>'
      + '        <option value="1">Thương Nhân (Shop)</option>'
      + '        <option value="2">Săn Boss</option>'
      + '        <option value="3">PK Tự Do</option>'
      + '      </select>'
      + '      <button type="button" id="botModRefreshBtn" class="btn">Làm mới</button>'
      + '      <button type="button" id="botModCreateBtn" class="btn btn-primary">+ Thả Bot Mới</button>'
      + '      <button type="button" id="botModClearAllBtn" class="btn btn-danger">Xóa tất cả Bot</button>'
      + '    </div>'
      + '  </div>'
      + '  <div class="table-wrap">'
      + '    <table class="table">'
      + '      <thead>'
      + '        <tr>'
      + '          <th>ID</th>'
      + '          <th>Tên Bot</th>'
      + '          <th>Loại</th>'
      + '          <th class="col-num">Sức mạnh</th>'
      + '          <th class="col-num">HP / SĐ</th>'
      + '          <th>Vị trí Map / Khu</th>'
      + '          <th>Giao dịch / Ghi chú</th>'
      + '          <th>Thao tác</th>'
      + '        </tr>'
      + '      </thead>'
      + '      <tbody id="botModTableBody"><tr><td colspan="8" class="empty-row">Đang tải danh sách Bot...</td></tr></tbody>'
      + '    </table>'
      + '  </div>'
      + '</div>';

    document.getElementById('botModRefreshBtn').addEventListener('click', loadBots);
    document.getElementById('botModTypeFilter').addEventListener('change', loadBots);
    document.getElementById('botModSearch').addEventListener('input', debounce(loadBots, 320));
    document.getElementById('botModCreateBtn').addEventListener('click', openSpawnBotModal);
    document.getElementById('botModClearAllBtn').addEventListener('click', async function () {
      var typeVal = document.getElementById('botModTypeFilter').value;
      var typeLabels = { '0': 'Up Quái', '1': 'Thương Nhân', '2': 'Săn Boss', '3': 'PK' };
      var scopeText = typeVal !== '' ? ('tất cả Bot loại "' + (typeLabels[typeVal] || typeVal) + '"') : 'TẤT CẢ Bot đang chạy trên server';
      if (!confirm('Xác nhận xóa ' + scopeText + '?')) return;
      var payload = { cmd: 'clear_all' };
      if (typeVal !== '') payload.type = Number(typeVal);
      try {
        var res = await apiPost('bot_action', payload);
        toast(res.message || (res.ok ? 'Đã xóa Bot thành công' : 'Không thể xóa Bot'), res.ok ? 'ok' : 'err');
        if (res.ok) loadBots();
      } catch (err) {
        toast(safeErr(err, 'Lỗi xóa Bot'), 'err');
      }
    });
    return root;
  }

  function botTypeBadge(type, label) {
    var t = Number(type);
    var cls = t === 0 ? 'badge-ok' : (t === 1 ? 'badge-warn' : (t === 2 ? 'badge-err' : 'badge-info'));
    var text = label || (t === 0 ? 'Up Quái' : (t === 1 ? 'Thương Nhân' : (t === 2 ? 'Săn Boss' : 'PK')));
    return '<span class="badge ' + cls + '">' + esc(text) + '</span>';
  }

  function openSpawnBotModal() {
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="botSpawnType">Loại Bot</label>'
      + '      <select id="botSpawnType" class="select">'
      + '        <option value="0">0 · Bot Up Quái (Train)</option>'
      + '        <option value="1">1 · Bot Thương Nhân (Shop)</option>'
      + '        <option value="2">2 · Bot Săn Boss</option>'
      + '        <option value="3">3 · Bot PK Tự Do</option>'
      + '      </select>'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="botSpawnCount">Số lượng thả (1 - 100)</label>'
      + '      <input id="botSpawnCount" class="input num" type="number" min="1" max="100" value="5">'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="botSpawnMapId">Map ID (tùy chọn — bỏ trống để random)</label>'
      + '      <input id="botSpawnMapId" class="input num" type="number" placeholder="vd: 0, 5, 14...">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="botSpawnPrefix">Tiền tố tên Bot (tùy chọn)</label>'
      + '      <input id="botSpawnPrefix" class="input" placeholder="vd: Pro, Goku...">'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="botSpawnMinPow">Sức mạnh Min (tùy chọn)</label>'
      + '      <input id="botSpawnMinPow" class="input num" type="number" min="0" placeholder="Để trống = mặc định">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="botSpawnMaxPow">Sức mạnh Max (tùy chọn)</label>'
      + '      <input id="botSpawnMaxPow" class="input num" type="number" min="0" placeholder="Để trống = mặc định">'
      + '    </div>'
      + '  </div>'
      + '  <div id="botSpawnTradeFields" style="display:none;padding:10px 12px;border-radius:var(--radius-sm);background:var(--surface-input);border:1px solid var(--border);">'
      + '    <div style="font-size:12px;font-weight:700;color:var(--accent-hover);margin-bottom:8px;">Tùy chọn Bot Thương Nhân (không bắt buộc)</div>'
      + '    <div class="form-grid">'
      + '      <div class="form-group">'
      + '        <label for="botSpawnSellItem">Item ID Bán</label>'
      + '        <input id="botSpawnSellItem" class="input num" type="number" placeholder="vd: 457">'
      + '      </div>'
      + '      <div class="form-group">'
      + '        <label for="botSpawnBuyItem">Item ID Mua</label>'
      + '        <input id="botSpawnBuyItem" class="input num" type="number" placeholder="vd: 457">'
      + '      </div>'
      + '    </div>'
      + '    <div class="form-group" style="margin-top:8px;">'
      + '      <label for="botSpawnTradeRate">Tỉ lệ trao đổi (trade_rate)</label>'
      + '      <input id="botSpawnTradeRate" class="input num" type="number" min="1" placeholder="vd: 1">'
      + '    </div>'
      + '  </div>'
      + '  <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
      + '    <button type="button" id="botSpawnCancel" class="btn">Hủy</button>'
      + '    <button type="button" id="botSpawnSubmit" class="btn btn-primary">Thả Bot Ngay</button>'
      + '  </div>'
      + '</div>';

    var body = openModal('+ Thả Bot Ảo Mới', html, '560px');
    if (!body) return;
    var typeSel = body.querySelector('#botSpawnType');
    var tradeBox = body.querySelector('#botSpawnTradeFields');
    typeSel.addEventListener('change', function () {
      tradeBox.style.display = typeSel.value === '1' ? 'block' : 'none';
    });
    body.querySelector('#botSpawnCancel').addEventListener('click', closeModal);
    body.querySelector('#botSpawnSubmit').addEventListener('click', async function () {
      var btn = this;
      var count = Math.max(1, Math.min(100, Number(body.querySelector('#botSpawnCount').value || 1)));
      var payload = {
        cmd: 'create',
        type: Number(typeSel.value || 0),
        count: count
      };
      var mapVal = body.querySelector('#botSpawnMapId').value.trim();
      if (mapVal !== '') payload.map_id = Number(mapVal);
      var prefixVal = body.querySelector('#botSpawnPrefix').value.trim();
      if (prefixVal !== '') payload.name_prefix = prefixVal;
      var minPow = body.querySelector('#botSpawnMinPow').value.trim();
      if (minPow !== '') payload.min_power = Number(minPow);
      var maxPow = body.querySelector('#botSpawnMaxPow').value.trim();
      if (maxPow !== '') payload.max_power = Number(maxPow);
      if (payload.type === 1) {
        var sellId = body.querySelector('#botSpawnSellItem').value.trim();
        var buyId = body.querySelector('#botSpawnBuyItem').value.trim();
        var rate = body.querySelector('#botSpawnTradeRate').value.trim();
        if (sellId !== '') payload.sell_item_id = Number(sellId);
        if (buyId !== '') payload.buy_item_id = Number(buyId);
        if (rate !== '') payload.trade_rate = Number(rate);
      }
      btn.disabled = true;
      try {
        var res = await apiPost('bot_action', payload);
        toast(res.message || (res.ok ? 'Đã thả Bot thành công!' : 'Thả Bot thất bại'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          closeModal();
          loadBots();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi thả Bot'), 'err');
      } finally {
        btn.disabled = false;
      }
    });
  }

  function openTeleportBotModal(bot) {
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="pull-boss-banner">'
      + '    <strong>' + esc(bot.name || ('Bot #' + bot.id)) + ' (#' + esc(bot.id) + ')</strong>'
      + '    <div class="pull-boss-loc">Hiện tại: ' + esc(bot.map_name || ('Map #' + bot.map_id)) + ' (Map ' + esc(bot.map_id) + ' · Khu ' + esc(bot.zone_id) + ')</div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="botTpMapId">Map ID đích</label>'
      + '      <input id="botTpMapId" class="input num" type="number" value="' + esc(bot.map_id != null ? bot.map_id : 0) + '">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="botTpZoneId">Khu (Zone ID — tùy chọn)</label>'
      + '      <input id="botTpZoneId" class="input num" type="number" min="0" value="' + esc(bot.zone_id != null ? bot.zone_id : 0) + '">'
      + '    </div>'
      + '  </div>'
      + '  <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
      + '    <button type="button" id="botTpCancel" class="btn">Hủy</button>'
      + '    <button type="button" id="botTpSubmit" class="btn btn-primary">Chuyển Map Ngay</button>'
      + '  </div>'
      + '</div>';
    var body = openModal('Chuyển Map Cho Bot #' + bot.id, html, '440px');
    if (!body) return;
    body.querySelector('#botTpCancel').addEventListener('click', closeModal);
    body.querySelector('#botTpSubmit').addEventListener('click', async function () {
      var mapIdRaw = body.querySelector('#botTpMapId').value.trim();
      if (mapIdRaw === '' || isNaN(Number(mapIdRaw))) {
        toast('Vui lòng nhập Map ID hợp lệ.', 'err');
        return;
      }
      var payload = { cmd: 'teleport', id: Number(bot.id), map_id: Number(mapIdRaw) };
      var zoneRaw = body.querySelector('#botTpZoneId').value.trim();
      if (zoneRaw !== '' && !isNaN(Number(zoneRaw))) payload.zone_id = Number(zoneRaw);
      this.disabled = true;
      try {
        var res = await apiPost('bot_action', payload);
        toast(res.message || (res.ok ? 'Đã chuyển Map cho Bot!' : 'Lỗi chuyển Map'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          closeModal();
          loadBots();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi chuyển Map Bot'), 'err');
      } finally {
        this.disabled = false;
      }
    });
  }

  async function loadBots() {
    ensureBotsShell();
    var q = (document.getElementById('botModSearch').value || '').trim();
    var type = document.getElementById('botModTypeFilter').value;
    var params = {};
    if (q) params.q = q;
    if (type !== '') params.type = type;

    try {
      var data = await apiGet('bots_list', params);
      if (!data.ok) {
        toast(data.message || 'Không tải được danh sách Bot', 'err');
        return;
      }
      var online = Boolean(data.bridge_online);
      botsState.bridgeOnline = online;
      botsState.stats = data.stats || {};
      botsState.rows = Array.isArray(data.rows) ? data.rows : [];

      var offWrap = document.getElementById('botModOfflineWrap');
      if (!online) {
        offWrap.style.display = 'block';
        offWrap.innerHTML = offlineBannerHtml(
          'Java Live Bridge đang Offline',
          'Quản lý Bot Ảo Live yêu cầu máy chủ Game Java đang chạy và kết nối Bridge. Hiện không thể thả/xóa hoặc đọc danh sách Bot trực tiếp.'
        );
      } else {
        offWrap.style.display = 'none';
        offWrap.innerHTML = '';
      }

      var st = botsState.stats;
      var quaiCnt = st.quai != null ? Number(st.quai) : Number(st.train || 0);
      var npcCnt = st.npc != null ? Number(st.npc) : Number(st.shop || 0);
      var bossCnt = Number(st.boss || 0);
      var pkCnt = Number(st.pk || 0);

      document.getElementById('botModStatsGrid').innerHTML = ''
        + '<div class="stat-card"><div class="stat-label">Tổng Bot Đang Chạy</div><div class="stat-value is-accent">' + fmt(st.total || 0) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Up Quái (Train)</div><div class="stat-value is-ok">' + fmt(quaiCnt) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Thương Nhân (Shop)</div><div class="stat-value">' + fmt(npcCnt) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Săn Boss / PK</div><div class="stat-value">' + fmt(bossCnt + pkCnt)
        + '  <span style="font-size:12px;color:var(--ink-muted);font-weight:600;margin-left:6px;">(Boss ' + fmt(bossCnt) + ' · PK ' + fmt(pkCnt) + ')</span></div></div>';

      var tb = document.getElementById('botModTableBody');
      if (!botsState.rows.length) {
        tb.innerHTML = '<tr><td colspan="8" class="empty-row">'
          + (online ? 'Chưa có Bot nào khớp điều kiện lọc.' : 'Java Bridge đang tắt — không có dữ liệu Bot Live.')
          + '</td></tr>';
        return;
      }

      tb.innerHTML = botsState.rows.map(function (b, idx) {
        return '<tr>'
          + '<td class="num">#' + esc(b.id) + '</td>'
          + '<td><div class="entity-cell">' + headIconHtml(b.head, 'item-icon-sm') + '<div><strong>' + esc(b.name || ('Bot #' + b.id)) + '</strong>'
          + '  <div class="boss-sub-meta">' + planetLabel(Number(b.gender)) + (b.head != null ? ' · Head ' + esc(b.head) : '') + '</div></div></div></td>'
          + '<td>' + botTypeBadge(b.bot_type, b.bot_type_label) + '</td>'
          + '<td class="col-num">' + fmt(b.power || 0) + '</td>'
          + '<td class="col-num"><span style="color:#6ee7b7;">' + fmt(b.hp || 0) + '</span> <span style="color:var(--ink-muted);">/</span> <span style="color:#fde68a;">' + fmt(b.dame || 0) + '</span></td>'
          + '<td><strong>' + esc(b.map_name || ('Map #' + b.map_id)) + '</strong>'
          + '  <div class="boss-sub-meta num">Map ' + esc(b.map_id) + ' · Khu ' + esc(b.zone_id != null ? b.zone_id : 0) + '</div></td>'
          + '<td style="max-width:200px;font-size:12px;color:var(--ink-muted);">' + esc(b.trade_info || '—') + '</td>'
          + '<td><div class="toolbar">'
          + '  <button type="button" class="btn btn-sm" data-bot-tp="' + idx + '">Chuyển Map</button>'
          + '  <button type="button" class="btn btn-sm btn-danger" data-bot-rm="' + esc(b.id) + '" data-bot-name="' + esc(b.name || '') + '">Gỡ Bot</button>'
          + '</div></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-bot-tp]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var bot = botsState.rows[Number(btn.dataset.botTp)];
          if (bot) openTeleportBotModal(bot);
        });
      });

      tb.querySelectorAll('[data-bot-rm]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.botRm);
          var name = btn.dataset.botName || ('Bot #' + id);
          if (!confirm('Gỡ bỏ ' + name + ' (#' + id + ') khỏi game?')) return;
          btn.disabled = true;
          try {
            var res = await apiPost('bot_action', { cmd: 'remove', id: id });
            toast(res.message || (res.ok ? 'Đã gỡ Bot!' : 'Lỗi gỡ Bot'), res.ok ? 'ok' : 'err');
            if (res.ok) loadBots();
          } catch (err) {
            toast(safeErr(err, 'Lỗi gỡ Bot'), 'err');
          } finally {
            btn.disabled = false;
          }
        });
      });
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải danh sách Bot'), 'err');
    }
  }

  CORE.registerViewLoader('bots', loadBots);

  // =========================================================================
  // 3. MODULE 06 — QUAN LY BANG HOI (#view-clans)
  // =========================================================================
  var clanState = {
    rows: [],
    flags: [],
    selectedId: null,
    detail: null
  };

  function ensureClansShell() {
    var root = document.getElementById('view-clans');
    if (!root || root.dataset.opsMounted === '1') return root;
    root.dataset.opsMounted = '1';
    root.innerHTML = ''
      + '<div class="split-tree">'
      + '  <div class="card split-tree-left">'
      + '    <div class="card-head">'
      + '      <h3>Bang Hội (<span id="clanModTotal">0</span>)</h3>'
      + '      <button type="button" id="clanModRefreshBtn" class="btn btn-sm">Làm mới</button>'
      + '    </div>'
      + '    <div class="card-body" style="padding:10px 12px;border-bottom:1px solid var(--border);">'
      + '      <div class="toolbar">'
      + '        <input id="clanModSearch" class="input" style="flex:1;min-width:120px;" placeholder="Tìm tên bang / ID / bang chủ...">'
      + '        <button type="button" id="clanModSearchBtn" class="btn btn-sm">Tìm</button>'
      + '      </div>'
      + '    </div>'
      + '    <div id="clanModList" style="padding:8px;display:flex;flex-direction:column;gap:4px;">'
      + '      <div style="color:var(--ink-muted);font-size:13px;padding:12px;text-align:center;">Đang tải bang hội...</div>'
      + '    </div>'
      + '  </div>'
      + '  <div id="clanModDetailPane" class="split-tree-right" style="display:flex;flex-direction:column;gap:14px;">'
      + '    <div class="card"><div class="card-body" style="color:var(--ink-muted);text-align:center;padding:36px 16px;">'
      + '      Chọn một Bang hội ở danh sách bên trái để xem thông tin, chỉnh sửa và quản lý thành viên.'
      + '    </div></div>'
      + '  </div>'
      + '</div>';

    document.getElementById('clanModRefreshBtn').addEventListener('click', function () {
      loadClans(true);
    });
    document.getElementById('clanModSearchBtn').addEventListener('click', function () {
      loadClans(false);
    });
    document.getElementById('clanModSearch').addEventListener('input', debounce(function () {
      loadClans(false);
    }, 320));
    return root;
  }

  function renderClanList() {
    var box = document.getElementById('clanModList');
    if (!box) return;
    if (!clanState.rows.length) {
      box.innerHTML = '<div style="color:var(--ink-muted);font-size:13px;padding:16px;text-align:center;">Không tìm thấy bang hội nào.</div>';
      return;
    }
    box.innerHTML = clanState.rows.map(function (c) {
      var active = Number(clanState.selectedId) === Number(c.id);
      var lv = c.level != null ? c.level : (c.LEVEL != null ? c.LEVEL : 1);
      var icon = flagIconHtml(c.img_id, c.flag_icon_id, 'item-icon-sm');
      return '<button type="button" class="tree-item' + (active ? ' is-active' : '') + '" data-clan-pick="' + esc(c.id) + '" style="flex-direction:column;align-items:stretch;gap:3px;padding:9px 10px;">'
        + '  <div style="display:flex;align-items:center;justify-content:space-between;gap:6px;">'
        + '    <span style="display:inline-flex;align-items:center;gap:6px;min-width:0;">' + icon + '<strong style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">' + esc(c.NAME || ('Bang #' + c.id)) + '</strong></span>'
        + '    <span class="badge badge-info num">Lv.' + esc(lv) + '</span>'
        + '  </div>'
        + '  <div style="display:flex;align-items:center;justify-content:space-between;font-size:11.5px;color:var(--ink-muted);">'
        + '    <span>#' + esc(c.id) + (c.leader_name ? ' · BC: ' + esc(c.leader_name) : '') + '</span>'
        + '    <span class="num">' + fmt(c.member_count || 0) + '/' + fmt(c.max_member || 10) + ' TV</span>'
        + '  </div>'
        + '</button>';
    }).join('');

    box.querySelectorAll('[data-clan-pick]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        loadClanDetail(Number(btn.dataset.clanPick));
      });
    });
  }

  function renderClanDetail(data) {
    var pane = document.getElementById('clanModDetailPane');
    if (!pane) return;
    var c = data.clan;
    var members = Array.isArray(data.members) ? data.members : [];
    var flags = Array.isArray(data.flags) && data.flags.length ? data.flags : clanState.flags;
    if (!c) {
      pane.innerHTML = '<div class="card"><div class="card-body" style="color:var(--ink-muted);text-align:center;padding:30px;">Không tìm thấy dữ liệu bang hội.</div></div>';
      return;
    }

    var lv = c.level != null ? c.level : (c.LEVEL != null ? c.LEVEL : 1);
    var cap = c.capsule_clan != null ? c.capsule_clan : (c.clan_point != null ? c.clan_point : 0);
    var flagIcon = flagIconHtml(c.img_id, c.flag_icon_id, 'item-icon-sm');

    var flagControlHtml = '';
    if (flags && flags.length) {
      var opts = flags.map(function (f) {
        var sel = Number(f.id) === Number(c.img_id) ? ' selected' : '';
        return '<option value="' + esc(f.id) + '"' + sel + '>#' + esc(f.id) + ' · ' + esc(f.name || ('Cờ ' + f.id)) + '</option>';
      }).join('');
      flagControlHtml = '<select id="clanEditImgId" class="select">' + opts + '</select>';
    } else {
      flagControlHtml = '<input id="clanEditImgId" class="input num" type="number" value="' + esc(c.img_id != null ? c.img_id : 0) + '">';
    }

    var memberRowsHtml = !members.length
      ? '<tr><td colspan="7" class="empty-row">Bang hội chưa có thành viên nào.</td></tr>'
      : members.map(function (m) {
          var r = Number(m.role);
          var rCls = r === 0 ? 'badge-warn' : (r === 1 ? 'badge-info' : 'badge-muted');
          var rLabel = m.role_label || (r === 0 ? 'Bang chủ' : (r === 1 ? 'Phó bang' : 'Thành viên'));
          return '<tr>'
            + '<td class="num">#' + esc(m.id) + '</td>'
            + '<td><div class="entity-cell">' + headIconHtml(m.head, 'item-icon-sm') + '<div><strong>' + esc(m.name || ('Player #' + m.id)) + '</strong>'
            + '  <div class="boss-sub-meta">' + planetLabel(Number(m.gender)) + '</div></div></div></td>'
            + '<td><span class="badge ' + rCls + '">' + esc(rLabel) + '</span></td>'
            + '<td class="col-num">' + fmt(m.power || 0) + '</td>'
            + '<td class="col-num" style="font-size:12px;">' + fmt(m.donate || 0) + ' / ' + fmt(m.receive_donate || 0) + '</td>'
            + '<td class="col-num" style="font-size:12px;">' + fmt(m.member_point || 0) + ' / ' + fmt(m.clan_point || 0) + '</td>'
            + '<td><div class="toolbar" style="gap:5px;">'
            + '  <select class="select" data-clan-role-sel="' + esc(m.id) + '" style="width:120px;padding:4px 7px;font-size:12px;">'
            + '    <option value="0"' + (r === 0 ? ' selected' : '') + '>Bang chủ (0)</option>'
            + '    <option value="1"' + (r === 1 ? ' selected' : '') + '>Phó bang (1)</option>'
            + '    <option value="2"' + (r === 2 ? ' selected' : '') + '>Thành viên (2)</option>'
            + '  </select>'
            + '  <button type="button" class="btn btn-sm" data-clan-set-role="' + esc(m.id) + '">Đổi chức vụ</button>'
            + '  <button type="button" class="btn btn-sm btn-danger" data-clan-kick="' + esc(m.id) + '" data-clan-mname="' + esc(m.name || '') + '">Kick khỏi bang</button>'
            + '</div></td>'
            + '</tr>';
        }).join('');

    pane.innerHTML = ''
      + '<div class="card">'
      + '  <div class="card-head">'
      + '    <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">'
      + flagIcon
      + '      <h2>' + esc(c.NAME || ('Bang #' + c.id)) + '</h2>'
      + '      <span class="badge badge-muted num">ID #' + esc(c.id) + '</span>'
      + (c.flag_name ? '<span class="badge badge-info">' + esc(c.flag_name) + '</span>' : '')
      + '    </div>'
      + '    <button type="button" id="clanModDeleteBtn" class="btn btn-sm btn-danger">Giải tán bang</button>'
      + '  </div>'
      + '  <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">'
      + '    <div class="form-grid">'
      + '      <div class="form-group">'
      + '        <label for="clanEditName">Tên Bang Hội</label>'
      + '        <input id="clanEditName" class="input" value="' + esc(c.NAME || '') + '">'
      + '      </div>'
      + '      <div class="form-group">'
      + '        <label for="clanEditName2">Tên viết tắt (NAME_2)</label>'
      + '        <input id="clanEditName2" class="input" value="' + esc(c.NAME_2 || '') + '">'
      + '      </div>'
      + '    </div>'
      + '    <div class="form-grid">'
      + '      <div class="form-group">'
      + '        <label for="clanEditSlogan">Khẩu hiệu (Slogan)</label>'
      + '        <input id="clanEditSlogan" class="input" value="' + esc(c.slogan || '') + '">'
      + '      </div>'
      + '      <div class="form-group">'
      + '        <label for="clanEditImgId">Biểu tượng Cờ Bang (img_id)</label>'
      + flagControlHtml
      + '      </div>'
      + '    </div>'
      + '    <div class="form-grid">'
      + '      <div class="form-group">'
      + '        <label for="clanEditLevel">Cấp độ Bang (Level)</label>'
      + '        <input id="clanEditLevel" class="input num" type="number" min="1" value="' + esc(lv) + '">'
      + '      </div>'
      + '      <div class="form-group">'
      + '        <label for="clanEditCapsule">Capsule Bang (clan_point)</label>'
      + '        <input id="clanEditCapsule" class="input num" type="number" min="0" value="' + esc(cap) + '">'
      + '      </div>'
      + '    </div>'
      + '    <div class="form-grid">'
      + '      <div class="form-group">'
      + '        <label for="clanEditMaxMember">Số thành viên tối đa</label>'
      + '        <input id="clanEditMaxMember" class="input num" type="number" min="1" max="100" value="' + esc(c.max_member != null ? c.max_member : 10) + '">'
      + '      </div>'
      + '      <div class="form-group">'
      + '        <label for="clanEditPower">Sức mạnh Bang (power_point)</label>'
      + '        <input id="clanEditPower" class="input num" type="number" min="0" value="' + esc(c.power_point != null ? c.power_point : 0) + '">'
      + '      </div>'
      + '    </div>'
      + '    <div class="toolbar" style="justify-content:space-between;padding-top:8px;border-top:1px solid var(--border);">'
      + '      <span style="font-size:12px;color:var(--ink-muted);">Tạo lúc: <strong style="color:var(--ink);">' + esc(c.create_time || '—') + '</strong>'
      + (c.thanhTichBDKB ? ' · BĐKB: <strong style="color:var(--accent-hover);">' + esc(c.thanhTichBDKB) + '</strong>' : '')
      + '      </span>'
      + '      <button type="button" id="clanModSaveBtn" class="btn btn-primary">Lưu thông tin bang</button>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div class="card">'
      + '  <div class="card-head">'
      + '    <h3>Danh Sách Thành Viên (' + members.length + ' / ' + fmt(c.max_member || 10) + ')</h3>'
      + '    <button type="button" id="clanModReloadDetailBtn" class="btn btn-sm">Tải lại</button>'
      + '  </div>'
      + '  <div class="table-wrap">'
      + '    <table class="table">'
      + '      <thead>'
      + '        <tr>'
      + '          <th>ID</th>'
      + '          <th>Nhân vật</th>'
      + '          <th>Chức vụ</th>'
      + '          <th class="col-num">Sức mạnh</th>'
      + '          <th class="col-num">Cho / Nhận đậu</th>'
      + '          <th class="col-num">Điểm TV / Bang</th>'
      + '          <th>Thao tác</th>'
      + '        </tr>'
      + '      </thead>'
      + '      <tbody>' + memberRowsHtml + '</tbody>'
      + '    </table>'
      + '  </div>'
      + '</div>';

    document.getElementById('clanModReloadDetailBtn').addEventListener('click', function () {
      loadClanDetail(c.id);
    });

    document.getElementById('clanModSaveBtn').addEventListener('click', async function () {
      var btn = this;
      var nameVal = document.getElementById('clanEditName').value.trim();
      if (!nameVal) {
        toast('Tên bang hội không được để trống.', 'err');
        return;
      }
      btn.disabled = true;
      try {
        var res = await apiPost('clan_save', {
          id: Number(c.id),
          NAME: nameVal,
          NAME_2: document.getElementById('clanEditName2').value.trim(),
          slogan: document.getElementById('clanEditSlogan').value.trim(),
          img_id: Number(document.getElementById('clanEditImgId').value || 0),
          LEVEL: Number(document.getElementById('clanEditLevel').value || 1),
          capsule_clan: Number(document.getElementById('clanEditCapsule').value || 0),
          max_member: Number(document.getElementById('clanEditMaxMember').value || 10),
          power_point: Number(document.getElementById('clanEditPower').value || 0)
        });
        toast(res.message || (res.ok ? 'Đã lưu thông tin bang hội!' : 'Lỗi lưu bang hội'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          await loadClans(true);
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi lưu bang hội'), 'err');
      } finally {
        btn.disabled = false;
      }
    });

    document.getElementById('clanModDeleteBtn').addEventListener('click', async function () {
      if (!confirm('GIẢI TÁN vĩnh viễn bang hội "' + (c.NAME || ('#' + c.id)) + '" (#' + c.id + ')? Tất cả thành viên sẽ rời bang!')) return;
      if (!confirm('Xác nhận lần 2: Chắc chắn muốn xóa bang #' + c.id + '?')) return;
      this.disabled = true;
      try {
        var res = await apiPost('clan_delete', { id: Number(c.id) });
        toast(res.message || (res.ok ? 'Đã giải tán bang hội!' : 'Lỗi giải tán bang'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          clanState.selectedId = null;
          clanState.detail = null;
          pane.innerHTML = '<div class="card"><div class="card-body" style="color:var(--ink-muted);text-align:center;padding:36px 16px;">Bang hội đã được giải tán. Chọn bang khác ở bên trái.</div></div>';
          loadClans(false);
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi giải tán bang'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    pane.querySelectorAll('[data-clan-set-role]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var mid = Number(btn.dataset.clanSetRole);
        var sel = pane.querySelector('[data-clan-role-sel="' + mid + '"]');
        var role = sel ? Number(sel.value) : 2;
        btn.disabled = true;
        try {
          var res = await apiPost('clan_member_action', {
            clan_id: Number(c.id),
            member_id: mid,
            cmd: 'set_role',
            role: role
          });
          toast(res.message || (res.ok ? 'Đã đổi chức vụ thành viên!' : 'Lỗi đổi chức vụ'), res.ok ? 'ok' : 'err');
          if (res.ok) loadClanDetail(c.id);
        } catch (err) {
          toast(safeErr(err, 'Lỗi đổi chức vụ'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });

    pane.querySelectorAll('[data-clan-kick]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var mid = Number(btn.dataset.clanKick);
        var mname = btn.dataset.clanMname || ('#' + mid);
        if (!confirm('Kick thành viên "' + mname + '" (#' + mid + ') khỏi bang "' + (c.NAME || '') + '"?')) return;
        btn.disabled = true;
        try {
          var res = await apiPost('clan_member_action', {
            clan_id: Number(c.id),
            member_id: mid,
            cmd: 'kick'
          });
          toast(res.message || (res.ok ? 'Đã kick thành viên khỏi bang!' : 'Lỗi kick thành viên'), res.ok ? 'ok' : 'err');
          if (res.ok) {
            await loadClans(true);
          }
        } catch (err) {
          toast(safeErr(err, 'Lỗi kick thành viên'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });
  }

  async function loadClanDetail(id) {
    clanState.selectedId = Number(id);
    renderClanList();
    var pane = document.getElementById('clanModDetailPane');
    if (pane) {
      pane.innerHTML = '<div class="card"><div class="card-body" style="color:var(--ink-muted);text-align:center;padding:28px;">Đang tải chi tiết bang #' + esc(id) + '...</div></div>';
    }
    try {
      var data = await apiGet('clan_detail', { id: Number(id) });
      if (!data.ok) {
        toast(data.message || 'Không tải được chi tiết bang hội', 'err');
        return;
      }
      clanState.detail = data;
      renderClanDetail(data);
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải chi tiết bang hội'), 'err');
    }
  }

  async function loadClans(keepDetail) {
    ensureClansShell();
    var q = (document.getElementById('clanModSearch').value || '').trim();
    try {
      var data = await apiGet('clans_list', q ? { q: q } : {});
      if (!data.ok) {
        toast(data.message || 'Không tải được danh sách bang hội', 'err');
        return;
      }
      clanState.rows = Array.isArray(data.rows) ? data.rows : [];
      if (Array.isArray(data.flags) && data.flags.length) clanState.flags = data.flags;
      var totEl = document.getElementById('clanModTotal');
      if (totEl) totEl.textContent = fmt(data.total != null ? data.total : clanState.rows.length);
      renderClanList();

      if (keepDetail && clanState.selectedId) {
        loadClanDetail(clanState.selectedId);
      } else if (!clanState.selectedId && clanState.rows.length) {
        loadClanDetail(clanState.rows[0].id);
      }
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải danh sách bang hội'), 'err');
    }
  }

  CORE.registerViewLoader('clans', function () { loadClans(false); });

  // =========================================================================
  // 4. MODULE 07 — CHO KY GUI & NHAT KY GIAO DICH (#view-market)
  // =========================================================================
  var mktState = {
    activeTab: 'consign',
    tradePage: 1,
    tradeTotalPages: 1,
    tradeRows: [],
    combinePage: 1,
    combineTotalPages: 1,
    combineRows: [],
    combinePlayerId: 0,
    combinePlayerLabel: '',
    econPage: 1,
    econTotalPages: 1,
    econRows: []
  };

  function ensureMarketShell() {
    var root = document.getElementById('view-market');
    if (!root || root.dataset.opsMounted === '1') return root;
    root.dataset.opsMounted = '1';
    root.innerHTML = ''
      + '<div class="sub-tabs" role="tablist">'
      + '  <button type="button" class="sub-tab-btn is-active" data-mkt-tab="consign">Chợ Ký Gửi (shop_ky_gui)</button>'
      + '  <button type="button" class="sub-tab-btn" data-mkt-tab="trades">Nhật Ký Giao Dịch Chống Dupe</button>'
      + '  <button type="button" class="sub-tab-btn" data-mkt-tab="combines">Lịch Sử Đập Đồ</button>'
      + '  <button type="button" class="sub-tab-btn" data-mkt-tab="economy">Log Ký Gửi &amp; Giftcode</button>'
      + '</div>'
      + '<div id="mktPanelConsign" style="display:flex;flex-direction:column;gap:14px;">'
      + '  <div id="mktConsignKpi" class="kpi-row-compact"></div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Vật Phẩm Trên Chợ Ký Gửi</h2>'
      + '      <div class="toolbar">'
      + '        <input id="mktConsignSearch" class="input" style="width:200px;" placeholder="Tìm tên vật phẩm / người bán...">'
      + '        <select id="mktConsignTab" class="select" style="width:155px;">'
      + '          <option value="">Tất cả Tab</option>'
      + '          <option value="0">Tab 0 · Áo Quần</option>'
      + '          <option value="1">Tab 1 · Găng Tay</option>'
      + '          <option value="2">Tab 2 · Phụ Kiện</option>'
      + '          <option value="3">Tab 3 · Linh Tinh</option>'
      + '          <option value="4">Tab 4 · Khác</option>'
      + '        </select>'
      + '        <select id="mktConsignStatus" class="select" style="width:140px;">'
      + '          <option value="all">Tất cả trạng thái</option>'
      + '          <option value="selling">Đang bán</option>'
      + '          <option value="sold">Đã bán</option>'
      + '        </select>'
      + '        <button type="button" id="mktConsignRefreshBtn" class="btn">Lọc</button>'
      + '        <button type="button" id="mktConsignCleanupBtn" class="btn btn-danger">Dọn đồ đã bán</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Vật phẩm &amp; Chỉ số</th>'
      + '            <th>Người bán</th>'
      + '            <th>Tab</th>'
      + '            <th class="col-num">Giá bán</th>'
      + '            <th class="col-num">SL</th>'
      + '            <th>Trạng thái</th>'
      + '            <th>Thao tác</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="mktConsignBody"><tr><td colspan="8" class="empty-row">Đang tải chợ ký gửi...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div id="mktPanelTrades" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Nhật Ký Giao Dịch Chống Dupe (<code>history_transaction</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <input id="mktTradeSearch" class="input" style="width:230px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tên nhân vật / vật phẩm...">'
      + '        <button type="button" id="mktTradeSearchBtn" class="btn">Tìm</button>'
      + '        <button type="button" id="mktTradeCleanupBtn" class="btn btn-danger">Dọn log cũ (&gt;30 ngày)</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Thời gian</th>'
      + '            <th>Người chơi 1</th>'
      + '            <th>Vật phẩm GD 1</th>'
      + '            <th>Người chơi 2</th>'
      + '            <th>Vật phẩm GD 2</th>'
      + '            <th>Túi đồ</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="mktTradeBody"><tr><td colspan="7" class="empty-row">Đang tải nhật ký giao dịch...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '    <div id="mktTradePager" class="pager-bar">'
      + '      <span id="mktTradePagerInfo">Trang 1 / 1</span>'
      + '      <div class="toolbar">'
      + '        <button type="button" id="mktTradePrev" class="btn btn-sm">← Trang trước</button>'
      + '        <button type="button" id="mktTradeNext" class="btn btn-sm">Trang sau →</button>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div id="mktPanelCombines" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div id="mktCombineKpi" class="kpi-row-compact"></div>'
      + '  <div id="mktCombinePlayerChip" style="display:none;align-items:center;gap:8px;padding:8px 12px;border:1px solid rgba(251,191,36,.35);background:rgba(251,191,36,.1);border-radius:10px;font-size:13px;"></div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Lịch Sử Đập Đồ Nhân Vật (<code>history_combine</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <input id="mktCombineSearch" class="input" style="width:220px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tên NV, ID, vật phẩm...">'
      + '        <select id="mktCombineType" class="select" style="width:190px;">'
      + '          <option value="">Tất cả loại đập đồ</option>'
      + '        </select>'
      + '        <select id="mktCombineStatus" class="select" style="width:145px;">'
      + '          <option value="all">Tất cả kết quả</option>'
      + '          <option value="SUCCESS">Thành công</option>'
      + '          <option value="FAIL">Thất bại</option>'
      + '        </select>'
      + '        <button type="button" id="mktCombineSearchBtn" class="btn">Lọc</button>'
      + '        <button type="button" id="mktCombineCleanupBtn" class="btn btn-danger">Dọn log cũ (&gt;30 ngày)</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Thời gian</th>'
      + '            <th>Nhân vật</th>'
      + '            <th>Loại đập đồ</th>'
      + '            <th>Vật phẩm chính</th>'
      + '            <th>Kết quả &amp; Tỉ lệ</th>'
      + '            <th class="col-num">Tiêu hao (Vàng / Ngọc)</th>'
      + '            <th>Chi tiết</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="mktCombineBody"><tr><td colspan="8" class="empty-row">Đang tải lịch sử đập đồ...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '    <div id="mktCombinePager" class="pager-bar">'
      + '      <span id="mktCombinePagerInfo">Trang 1 / 1</span>'
      + '      <div class="toolbar">'
      + '        <button type="button" id="mktCombinePrev" class="btn btn-sm">← Trang trước</button>'
      + '        <button type="button" id="mktCombineNext" class="btn btn-sm">Trang sau →</button>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div id="mktPanelEconomy" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div id="mktEconKpi" class="kpi-row-compact"></div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Log Ký Gửi &amp; Giftcode (<code>history_economy</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <input id="mktEconSearch" class="input" style="width:230px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tên NV, ID, mã code, tên đồ...">'
      + '        <select id="mktEconType" class="select" style="width:185px;">'
      + '          <option value="all">Tất cả hành động</option>'
      + '          <option value="CONSIGN_LIST">Đăng bán ký gửi</option>'
      + '          <option value="CONSIGN_BUY">Mua ký gửi</option>'
      + '          <option value="CONSIGN_CANCEL">Hủy ký gửi</option>'
      + '          <option value="CONSIGN_CLAIM">Nhận tiền ký gửi</option>'
      + '          <option value="GIFTCODE_REDEEM">Nhập Giftcode</option>'
      + '        </select>'
      + '        <button type="button" id="mktEconSearchBtn" class="btn">Lọc</button>'
      + '        <button type="button" id="mktEconCleanupBtn" class="btn btn-danger">Dọn log cũ (&gt;30 ngày)</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Thời gian</th>'
      + '            <th>Hành động</th>'
      + '            <th>Nhân vật</th>'
      + '            <th>Mã / Tham chiếu</th>'
      + '            <th>Vật phẩm</th>'
      + '            <th class="col-num">Giá trị</th>'
      + '            <th>Chi tiết</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="mktEconBody"><tr><td colspan="8" class="empty-row">Đang tải log ký gửi &amp; giftcode...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '    <div id="mktEconPager" class="pager-bar">'
      + '      <span id="mktEconPagerInfo">Trang 1 / 1</span>'
      + '      <div class="toolbar">'
      + '        <button type="button" id="mktEconPrev" class="btn btn-sm">← Trang trước</button>'
      + '        <button type="button" id="mktEconNext" class="btn btn-sm">Trang sau →</button>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '</div>';

    root.querySelectorAll('[data-mkt-tab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        switchMarketTab(btn.dataset.mktTab);
      });
    });

    document.getElementById('mktConsignRefreshBtn').addEventListener('click', loadConsignList);
    document.getElementById('mktConsignTab').addEventListener('change', loadConsignList);
    document.getElementById('mktConsignStatus').addEventListener('change', loadConsignList);
    document.getElementById('mktConsignSearch').addEventListener('input', debounce(loadConsignList, 320));
    document.getElementById('mktConsignCleanupBtn').addEventListener('click', async function () {
      if (!confirm('Dọn sạch toàn bộ vật phẩm ĐÃ BÁN trên Chợ Ký Gửi?')) return;
      this.disabled = true;
      try {
        var res = await apiPost('consign_action', { cmd: 'cleanup_sold' });
        toast(res.message || (res.ok ? 'Đã dọn đồ đã bán!' : 'Lỗi dọn đồ đã bán'), res.ok ? 'ok' : 'err');
        if (res.ok) loadConsignList();
      } catch (err) {
        toast(safeErr(err, 'Lỗi dọn đồ đã bán'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    document.getElementById('mktTradeSearchBtn').addEventListener('click', function () {
      mktState.tradePage = 1;
      loadTradeLogs();
    });
    document.getElementById('mktTradeSearch').addEventListener('input', debounce(function () {
      mktState.tradePage = 1;
      loadTradeLogs();
    }, 350));
    document.getElementById('mktTradePrev').addEventListener('click', function () {
      if (mktState.tradePage > 1) {
        mktState.tradePage--;
        loadTradeLogs();
      }
    });
    document.getElementById('mktTradeNext').addEventListener('click', function () {
      if (mktState.tradePage < mktState.tradeTotalPages) {
        mktState.tradePage++;
        loadTradeLogs();
      }
    });
    document.getElementById('mktTradeCleanupBtn').addEventListener('click', async function () {
      var daysStr = prompt('Xóa các nhật ký giao dịch cũ hơn bao nhiêu ngày? (Mặc định 30 ngày):', '30');
      if (daysStr === null) return;
      var days = Math.max(1, Number(daysStr || 30));
      if (isNaN(days)) {
        toast('Số ngày không hợp lệ.', 'err');
        return;
      }
      if (!confirm('Xác nhận xóa tất cả log giao dịch cũ hơn ' + days + ' ngày?')) return;
      this.disabled = true;
      try {
        var res = await apiPost('trade_logs_cleanup', { days: days });
        toast(res.message || (res.ok ? 'Đã dọn nhật ký cũ!' : 'Lỗi dọn nhật ký'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          mktState.tradePage = 1;
          loadTradeLogs();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi dọn log giao dịch'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    document.getElementById('mktCombineSearchBtn').addEventListener('click', function () {
      mktState.combinePage = 1;
      loadCombineLogs();
    });
    document.getElementById('mktCombineType').addEventListener('change', function () {
      mktState.combinePage = 1;
      loadCombineLogs();
    });
    document.getElementById('mktCombineStatus').addEventListener('change', function () {
      mktState.combinePage = 1;
      loadCombineLogs();
    });
    document.getElementById('mktCombineSearch').addEventListener('input', debounce(function () {
      mktState.combinePage = 1;
      loadCombineLogs();
    }, 350));
    document.getElementById('mktCombinePrev').addEventListener('click', function () {
      if (mktState.combinePage > 1) {
        mktState.combinePage--;
        loadCombineLogs();
      }
    });
    document.getElementById('mktCombineNext').addEventListener('click', function () {
      if (mktState.combinePage < mktState.combineTotalPages) {
        mktState.combinePage++;
        loadCombineLogs();
      }
    });
    document.getElementById('mktCombineCleanupBtn').addEventListener('click', async function () {
      var daysStr = prompt('Xóa lịch sử đập đồ cũ hơn bao nhiêu ngày? (Mặc định 30 ngày):', '30');
      if (daysStr === null) return;
      var days = Math.max(1, Number(daysStr || 30));
      if (isNaN(days)) {
        toast('Số ngày không hợp lệ.', 'err');
        return;
      }
      if (!confirm('Xác nhận xóa tất cả lịch sử đập đồ cũ hơn ' + days + ' ngày?')) return;
      this.disabled = true;
      try {
        var res = await apiPost('combine_logs_cleanup', { days: days });
        toast(res.message || (res.ok ? 'Đã dọn lịch sử cũ!' : 'Lỗi dọn lịch sử đập đồ'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          mktState.combinePage = 1;
          loadCombineLogs();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi dọn lịch sử đập đồ'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    document.getElementById('mktEconSearchBtn').addEventListener('click', function () {
      mktState.econPage = 1;
      loadEconomyLogs();
    });
    document.getElementById('mktEconType').addEventListener('change', function () {
      mktState.econPage = 1;
      loadEconomyLogs();
    });
    document.getElementById('mktEconSearch').addEventListener('input', debounce(function () {
      mktState.econPage = 1;
      loadEconomyLogs();
    }, 350));
    document.getElementById('mktEconPrev').addEventListener('click', function () {
      if (mktState.econPage > 1) {
        mktState.econPage--;
        loadEconomyLogs();
      }
    });
    document.getElementById('mktEconNext').addEventListener('click', function () {
      if (mktState.econPage < mktState.econTotalPages) {
        mktState.econPage++;
        loadEconomyLogs();
      }
    });
    document.getElementById('mktEconCleanupBtn').addEventListener('click', async function () {
      var daysStr = prompt('Xóa log ký gửi/giftcode cũ hơn bao nhiêu ngày? (Mặc định 30 ngày):', '30');
      if (daysStr === null) return;
      var days = Math.max(1, Number(daysStr || 30));
      if (isNaN(days)) {
        toast('Số ngày không hợp lệ.', 'err');
        return;
      }
      if (!confirm('Xác nhận xóa tất cả log ký gửi/giftcode cũ hơn ' + days + ' ngày?')) return;
      this.disabled = true;
      try {
        var res = await apiPost('economy_logs_cleanup', { days: days });
        toast(res.message || (res.ok ? 'Đã dọn log cũ!' : 'Lỗi dọn log'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          mktState.econPage = 1;
          loadEconomyLogs();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi dọn log ký gửi/giftcode'), 'err');
      } finally {
        this.disabled = false;
      }
    });
    return root;
  }

  function switchMarketTab(tab) {
    mktState.activeTab = tab;
    var root = document.getElementById('view-market');
    if (root) {
      root.querySelectorAll('[data-mkt-tab]').forEach(function (b) {
        b.classList.toggle('is-active', b.dataset.mktTab === tab);
      });
    }
    var p1 = document.getElementById('mktPanelConsign');
    var p2 = document.getElementById('mktPanelTrades');
    var p3 = document.getElementById('mktPanelCombines');
    var p4 = document.getElementById('mktPanelEconomy');
    if (p1) p1.style.display = tab === 'consign' ? 'flex' : 'none';
    if (p2) p2.style.display = tab === 'trades' ? 'flex' : 'none';
    if (p3) p3.style.display = tab === 'combines' ? 'flex' : 'none';
    if (p4) p4.style.display = tab === 'economy' ? 'flex' : 'none';
    if (tab === 'consign') loadConsignList();
    else if (tab === 'trades') loadTradeLogs();
    else if (tab === 'combines') loadCombineLogs();
    else loadEconomyLogs();
  }

  async function loadConsignList() {
    var q = (document.getElementById('mktConsignSearch').value || '').trim();
    var tab = document.getElementById('mktConsignTab').value;
    var status = document.getElementById('mktConsignStatus').value;
    var params = { status: status };
    if (q) params.q = q;
    if (tab !== '') params.tab = tab;

    try {
      var data = await apiGet('consign_list', params);
      if (!data.ok) {
        toast(data.message || 'Không tải được chợ ký gửi', 'err');
        return;
      }
      var st = data.stats || {};
      document.getElementById('mktConsignKpi').innerHTML = ''
        + '<div class="stat-card"><div class="stat-label">Tổng tin ký gửi</div><div class="stat-value">' + fmt(st.total || 0) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Đang bày bán</div><div class="stat-value is-ok">' + fmt(st.selling || 0) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Đã bán</div><div class="stat-value is-accent">' + fmt(st.sold || 0) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Bán bằng Vàng / Ngọc</div><div class="stat-value">' + fmt(st.gold_items || 0) + ' <span style="color:var(--ink-muted);font-size:14px;">/</span> ' + fmt(st.gem_items || 0) + '</div></div>';

      var rows = Array.isArray(data.rows) ? data.rows : [];
      var tb = document.getElementById('mktConsignBody');
      if (!rows.length) {
        tb.innerHTML = '<tr><td colspan="8" class="empty-row">Không có vật phẩm ký gửi nào phù hợp.</td></tr>';
        return;
      }

      tb.innerHTML = rows.map(function (r) {
        var sold = Boolean(r.is_buy) || Number(r.is_buy) === 1;
        var priceParts = [];
        if (Number(r.gold || 0) > 0) priceParts.push('<span style="color:#fde68a;">' + fmt(r.gold) + ' vàng</span>');
        if (Number(r.gem || 0) > 0) priceParts.push('<span style="color:#6ee7b7;">' + fmt(r.gem) + ' ngọc</span>');
        var priceHtml = priceParts.length ? priceParts.join('<br>') : '<span style="color:var(--ink-muted);">0</span>';

        var optsHtml = (Array.isArray(r.options) && r.options.length)
          ? '<div class="opt-tags-wrap" style="margin-top:4px;">' + r.options.map(function (o) {
              return '<span class="badge badge-muted" style="font-size:10.5px;">' + esc(o.label || ('#' + o.id + ': ' + o.param)) + '</span>';
            }).join('') + '</div>'
          : '';

        return '<tr>'
          + '<td class="num">#' + esc(r.id) + '</td>'
          + '<td><div style="display:flex;align-items:flex-start;gap:8px;">'
          + iconHtml(r.icon_id, r.item_id, 'item-icon-sm')
          + '  <div style="min-width:0;"><strong>' + esc(r.item_name || ('Item #' + r.item_id)) + '</strong>'
          + '    <span style="color:var(--ink-muted);font-size:11.5px;margin-left:5px;" class="num">#' + esc(r.item_id) + '</span>'
          + optsHtml
          + '  </div></div></td>'
          + '<td><div class="entity-cell">' + headIconHtml(r.seller_head, 'item-icon-sm') + '<div><strong>' + esc(r.seller_name || ('Player #' + r.player_id)) + '</strong>'
          + '  <div class="boss-sub-meta num">ID #' + esc(r.player_id) + '</div></div></div></td>'
          + '<td><span class="badge badge-info">' + esc(r.tab_label || ('Tab ' + r.tab)) + '</span></td>'
          + '<td class="col-num">' + priceHtml + '</td>'
          + '<td class="col-num"><strong>x' + fmt(r.quantity || 1) + '</strong></td>'
          + '<td><div style="display:flex;flex-direction:column;gap:4px;align-items:flex-start;">'
          + '  <span class="badge ' + (sold ? 'badge-warn' : 'badge-ok') + '">' + esc(r.status_label || (sold ? 'Đã bán' : 'Đang bán')) + '</span>'
          + (r.is_up_top ? '<span class="badge badge-info" style="font-size:10.5px;">Up Top</span>' : '')
          + '</div></td>'
          + '<td><button type="button" class="btn btn-sm btn-danger" data-consign-del="' + esc(r.id) + '" data-consign-name="' + esc(r.item_name || '') + '">Gỡ vật phẩm</button></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-consign-del]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.consignDel);
          var name = btn.dataset.consignName || ('#' + id);
          if (!confirm('Gỡ bỏ vật phẩm ký gửi "' + name + '" (#' + id + ') khỏi chợ?')) return;
          btn.disabled = true;
          try {
            var res = await apiPost('consign_action', { cmd: 'delete', id: id });
            toast(res.message || (res.ok ? 'Đã gỡ vật phẩm khỏi chợ!' : 'Lỗi gỡ vật phẩm'), res.ok ? 'ok' : 'err');
            if (res.ok) loadConsignList();
          } catch (err) {
            toast(safeErr(err, 'Lỗi gỡ vật phẩm ký gửi'), 'err');
          } finally {
            btn.disabled = false;
          }
        });
      });
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải chợ ký gửi'), 'err');
    }
  }

  function openTradeSnapshotModal(row) {
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="pull-boss-banner">'
      + '    <strong>Giao dịch #' + esc(row.id) + ' · ' + esc(row.time_tran || '') + '</strong>'
      + '    <div class="pull-boss-loc">' + esc(row.player_1 || '') + ' ⇄ ' + esc(row.player_2 || '') + '</div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label>Vật phẩm GD của ' + esc(row.player_1 || 'Player 1') + '</label>'
      + '      <textarea class="code-editor" style="min-height:80px;" readonly>' + esc(row.item_player_1 || '') + '</textarea>'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label>Vật phẩm GD của ' + esc(row.player_2 || 'Player 2') + '</label>'
      + '      <textarea class="code-editor" style="min-height:80px;" readonly>' + esc(row.item_player_2 || '') + '</textarea>'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label>Túi ' + esc(row.player_1 || 'P1') + ' TRƯỚC giao dịch</label>'
      + '      <textarea class="code-editor" style="min-height:110px;" readonly>' + esc(row.bag_1_before_tran || '') + '</textarea>'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label>Túi ' + esc(row.player_1 || 'P1') + ' SAU giao dịch</label>'
      + '      <textarea class="code-editor" style="min-height:110px;" readonly>' + esc(row.bag_1_after_tran || '') + '</textarea>'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label>Túi ' + esc(row.player_2 || 'P2') + ' TRƯỚC giao dịch</label>'
      + '      <textarea class="code-editor" style="min-height:110px;" readonly>' + esc(row.bag_2_before_tran || '') + '</textarea>'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label>Túi ' + esc(row.player_2 || 'P2') + ' SAU giao dịch</label>'
      + '      <textarea class="code-editor" style="min-height:110px;" readonly>' + esc(row.bag_2_after_tran || '') + '</textarea>'
      + '    </div>'
      + '  </div>'
      + '</div>';
    openModal('Soi Túi Chống Dupe · GD #' + row.id, html, '820px');
  }

  async function loadTradeLogs() {
    var q = (document.getElementById('mktTradeSearch').value || '').trim();
    var params = { page: mktState.tradePage, per_page: 40 };
    if (q) params.q = q;
    try {
      var data = await apiGet('trade_logs_list', params);
      if (!data.ok) {
        toast(data.message || 'Không tải được nhật ký giao dịch', 'err');
        return;
      }
      var rows = Array.isArray(data.rows) ? data.rows : [];
      mktState.tradeRows = rows;
      mktState.tradePage = Number(data.page || 1);
      mktState.tradeTotalPages = Math.max(1, Number(data.total_pages || 1));

      var info = document.getElementById('mktTradePagerInfo');
      if (info) {
        info.innerHTML = 'Trang <strong>' + fmt(mktState.tradePage) + '</strong> / <strong>' + fmt(mktState.tradeTotalPages)
          + '</strong> · Tổng <strong>' + fmt(data.total || 0) + '</strong> giao dịch';
      }
      var prevBtn = document.getElementById('mktTradePrev');
      var nextBtn = document.getElementById('mktTradeNext');
      if (prevBtn) prevBtn.disabled = mktState.tradePage <= 1;
      if (nextBtn) nextBtn.disabled = mktState.tradePage >= mktState.tradeTotalPages;

      var tb = document.getElementById('mktTradeBody');
      if (!rows.length) {
        tb.innerHTML = '<tr><td colspan="7" class="empty-row">Chưa có nhật ký giao dịch nào khớp từ khóa.</td></tr>';
        return;
      }

      tb.innerHTML = rows.map(function (r, idx) {
        return '<tr>'
          + '<td class="num">#' + esc(r.id) + '</td>'
          + '<td class="num" style="font-size:12px;white-space:nowrap;">' + esc(r.time_tran || '') + '</td>'
          + '<td><strong>' + esc(r.player_1 || '') + '</strong></td>'
          + '<td style="max-width:230px;font-size:12px;word-break:break-word;color:#fde68a;">' + esc(r.item_player_1 || '—') + '</td>'
          + '<td><strong>' + esc(r.player_2 || '') + '</strong></td>'
          + '<td style="max-width:230px;font-size:12px;word-break:break-word;color:#7dd3fc;">' + esc(r.item_player_2 || '—') + '</td>'
          + '<td><button type="button" class="btn btn-sm" data-trade-snap="' + idx + '">Soi Túi</button></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-trade-snap]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var row = mktState.tradeRows[Number(btn.dataset.tradeSnap)];
          if (row) openTradeSnapshotModal(row);
        });
      });
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải nhật ký giao dịch'), 'err');
    }
  }

  function openCombineDetailModal(row) {
    var ok = String(row.status || '').toUpperCase() === 'SUCCESS';
    var badge = ok
      ? '<span class="badge badge-ok">Thành công</span>'
      : '<span class="badge badge-err">Thất bại</span>';
    var spendParts = [];
    if (Number(row.gold_spent || 0) > 0) spendParts.push(fmt(row.gold_spent) + ' vàng');
    if (Number(row.gem_spent || 0) > 0) spendParts.push(fmt(row.gem_spent) + ' ngọc');
    if (Number(row.ruby_spent || 0) > 0) spendParts.push(fmt(row.ruby_spent) + ' hồng ngọc');
    var spendText = spendParts.length ? spendParts.join(' · ') : '0';
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="pull-boss-banner">'
      + '    <strong>Lượt đập #' + esc(row.id) + ' · ' + esc(row.combine_name || ('#' + row.combine_type)) + ' ' + badge + '</strong>'
      + '    <div class="pull-boss-loc">'
      + '      ' + esc(row.player_name || '') + ' (#' + esc(row.player_id || 0) + ') · ' + esc(row.created_at || '')
      + '      · Số lần: x' + fmt(row.attempts || 1)
      + '      · Tỉ lệ: ' + (Number(row.ratio || 0) > 0 ? (Number(row.ratio).toFixed(2).replace(/\.00$/, '') + '%') : '—')
      + '      · Tiêu hao: ' + esc(spendText)
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label>TRƯỚC KHI ĐẬP</label>'
      + '      <textarea class="code-editor" style="min-height:180px;" readonly>' + esc(row.before_summary || '(Trống)') + '</textarea>'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label>SAU KHI ĐẬP</label>'
      + '      <textarea class="code-editor" style="min-height:180px;" readonly>' + esc(row.after_summary || '(Trống)') + '</textarea>'
      + '    </div>'
      + '  </div>'
      + '</div>';
    openModal('Đối chiếu Trước → Sau · #' + row.id, html, '820px');
  }

  function renderCombinePlayerChip() {
    var chip = document.getElementById('mktCombinePlayerChip');
    if (!chip) return;
    if (mktState.combinePlayerId > 0) {
      chip.style.display = 'flex';
      chip.innerHTML = '<span>Đang lọc theo nhân vật: <strong>' + esc(mktState.combinePlayerLabel || ('#' + mktState.combinePlayerId))
        + ' (#' + mktState.combinePlayerId + ')</strong></span>'
        + '<button type="button" id="mktCombineClearPlayerBtn" class="btn btn-sm" style="margin-left:auto;">× Bỏ lọc NV</button>';
      document.getElementById('mktCombineClearPlayerBtn').addEventListener('click', function () {
        mktState.combinePlayerId = 0;
        mktState.combinePlayerLabel = '';
        mktState.combinePage = 1;
        loadCombineLogs();
      });
    } else {
      chip.style.display = 'none';
      chip.innerHTML = '';
    }
  }

  async function loadCombineLogs() {
    renderCombinePlayerChip();
    var q = (document.getElementById('mktCombineSearch').value || '').trim();
    var typeVal = (document.getElementById('mktCombineType').value || '').trim();
    var statusVal = (document.getElementById('mktCombineStatus').value || 'all').trim();
    var params = { page: mktState.combinePage, per_page: 40, status: statusVal };
    if (q) params.q = q;
    if (typeVal !== '') params.combine_type = typeVal;
    if (mktState.combinePlayerId > 0) params.player_id = mktState.combinePlayerId;
    try {
      var data = await apiGet('combine_logs_list', params);
      if (!data.ok) {
        toast(data.message || 'Không tải được lịch sử đập đồ', 'err');
        return;
      }
      var rows = Array.isArray(data.rows) ? data.rows : [];
      var sum = data.summary || {};
      mktState.combineRows = rows;
      mktState.combinePage = Number(data.page || 1);
      mktState.combineTotalPages = Math.max(1, Number(data.total_pages || 1));

      var kpi = document.getElementById('mktCombineKpi');
      if (kpi) {
        kpi.innerHTML = ''
          + '<div class="kpi-mini"><span>Tổng lượt đập</span><strong class="num">' + fmt(sum.total || 0) + '</strong></div>'
          + '<div class="kpi-mini"><span>Thành công</span><strong class="num" style="color:var(--ok);">' + fmt(sum.success_count || 0) + '</strong></div>'
          + '<div class="kpi-mini"><span>Thất bại</span><strong class="num" style="color:var(--err);">' + fmt(sum.fail_count || 0) + '</strong></div>'
          + '<div class="kpi-mini"><span>Tổng Vàng / Ngọc tiêu</span><strong class="num" style="font-size:14px;">' + fmt(sum.total_gold_spent || 0) + ' V · ' + fmt(sum.total_gem_spent || 0) + ' N</strong></div>';
      }

      var typeSel = document.getElementById('mktCombineType');
      if (typeSel && Array.isArray(data.combine_types)) {
        var curVal = typeSel.value;
        var opts = '<option value="">Tất cả loại đập đồ</option>' + data.combine_types.map(function (t) {
          return '<option value="' + esc(t.type) + '">' + esc(t.name) + '</option>';
        }).join('');
        typeSel.innerHTML = opts;
        typeSel.value = curVal;
      }

      var info = document.getElementById('mktCombinePagerInfo');
      if (info) {
        info.innerHTML = 'Trang <strong>' + fmt(mktState.combinePage) + '</strong> / <strong>' + fmt(mktState.combineTotalPages)
          + '</strong> · Tổng <strong>' + fmt(data.total || 0) + '</strong> lượt';
      }
      var prevBtn = document.getElementById('mktCombinePrev');
      var nextBtn = document.getElementById('mktCombineNext');
      if (prevBtn) prevBtn.disabled = mktState.combinePage <= 1;
      if (nextBtn) nextBtn.disabled = mktState.combinePage >= mktState.combineTotalPages;

      var tb = document.getElementById('mktCombineBody');
      if (!rows.length) {
        tb.innerHTML = '<tr><td colspan="8" class="empty-row">Chưa có lịch sử đập đồ nào khớp bộ lọc.</td></tr>';
        return;
      }

      tb.innerHTML = rows.map(function (r, idx) {
        var ok = String(r.status || '').toUpperCase() === 'SUCCESS';
        var stBadge = ok
          ? '<span class="badge badge-ok">Thành công</span>'
          : '<span class="badge badge-err">Thất bại</span>';
        var attemptTag = Number(r.attempts || 1) > 1 ? (' <span class="badge badge-info">x' + fmt(r.attempts) + '</span>') : '';
        var ratioStr = Number(r.ratio || 0) > 0 ? (Number(r.ratio).toFixed(2).replace(/\.00$/, '') + '%') : '—';
        var itemLabel = r.item_name ? (esc(r.item_name) + (Number(r.item_id) >= 0 ? (' <span style="color:var(--ink-muted);">#' + esc(r.item_id) + '</span>') : '')) : '—';
        var spendParts = [];
        if (Number(r.gold_spent || 0) > 0) spendParts.push(fmt(r.gold_spent) + ' V');
        if (Number(r.gem_spent || 0) > 0) spendParts.push(fmt(r.gem_spent) + ' N');
        if (Number(r.ruby_spent || 0) > 0) spendParts.push(fmt(r.ruby_spent) + ' HN');
        return '<tr>'
          + '<td class="num">#' + esc(r.id) + '</td>'
          + '<td class="num" style="font-size:12px;white-space:nowrap;">' + esc(r.created_at || '') + '</td>'
          + '<td><strong>' + esc(r.player_name || '') + '</strong><div style="font-size:11.5px;color:var(--ink-muted);">#' + esc(r.player_id || 0) + '</div></td>'
          + '<td style="font-size:12.5px;">' + esc(r.combine_name || ('#' + r.combine_type)) + attemptTag + '</td>'
          + '<td style="font-size:12.5px;max-width:210px;word-break:break-word;">' + itemLabel + '</td>'
          + '<td style="white-space:nowrap;">' + stBadge + '<div style="font-size:11.5px;color:var(--ink-muted);margin-top:2px;">Tỉ lệ: ' + esc(ratioStr) + '</div></td>'
          + '<td class="col-num num" style="font-size:12px;white-space:nowrap;">' + (spendParts.length ? esc(spendParts.join(' · ')) : '0') + '</td>'
          + '<td><button type="button" class="btn btn-sm" data-combine-snap="' + idx + '">Soi Trước → Sau</button></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-combine-snap]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var row = mktState.combineRows[Number(btn.dataset.combineSnap)];
          if (row) openCombineDetailModal(row);
        });
      });
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải lịch sử đập đồ'), 'err');
    }
  }

  function econActionBadge(type) {
    switch (String(type || '').toUpperCase()) {
      case 'CONSIGN_LIST': return '<span class="badge badge-info">Đăng bán</span>';
      case 'CONSIGN_BUY': return '<span class="badge badge-ok">Mua KG</span>';
      case 'CONSIGN_CANCEL': return '<span class="badge badge-warn">Hủy KG</span>';
      case 'CONSIGN_CLAIM': return '<span class="badge badge-ok">Nhận tiền</span>';
      case 'GIFTCODE_REDEEM': return '<span class="badge" style="background:rgba(168,85,247,.2);color:#e9d5ff;">Giftcode</span>';
      default: return '<span class="badge">' + esc(type || '—') + '</span>';
    }
  }

  async function loadEconomyLogs() {
    var q = (document.getElementById('mktEconSearch').value || '').trim();
    var actionType = (document.getElementById('mktEconType').value || 'all').trim();
    var params = { page: mktState.econPage, per_page: 40, action_type: actionType };
    if (q) params.q = q;
    try {
      var data = await apiGet('economy_logs_list', params);
      if (!data.ok) {
        toast(data.message || 'Không tải được log ký gửi / giftcode', 'err');
        return;
      }
      var rows = Array.isArray(data.rows) ? data.rows : [];
      var sum = data.summary || {};
      mktState.econRows = rows;
      mktState.econPage = Number(data.page || 1);
      mktState.econTotalPages = Math.max(1, Number(data.total_pages || 1));

      var kpi = document.getElementById('mktEconKpi');
      if (kpi) {
        kpi.innerHTML = ''
          + '<div class="kpi-mini"><span>Tổng bản ghi</span><strong class="num">' + fmt(sum.total || 0) + '</strong></div>'
          + '<div class="kpi-mini"><span>Đăng bán / Mua KG</span><strong class="num">' + fmt(sum.consign_list_count || 0) + ' / ' + fmt(sum.consign_buy_count || 0) + '</strong></div>'
          + '<div class="kpi-mini"><span>Nhận tiền KG</span><strong class="num" style="color:var(--ok);">' + fmt(sum.consign_claim_count || 0) + '</strong></div>'
          + '<div class="kpi-mini"><span>Lượt nhập Giftcode</span><strong class="num" style="color:#d8b4fe;">' + fmt(sum.giftcode_count || 0) + '</strong></div>';
      }

      var info = document.getElementById('mktEconPagerInfo');
      if (info) {
        info.innerHTML = 'Trang <strong>' + fmt(mktState.econPage) + '</strong> / <strong>' + fmt(mktState.econTotalPages)
          + '</strong> · Tổng <strong>' + fmt(data.total || 0) + '</strong> bản ghi';
      }
      var prevBtn = document.getElementById('mktEconPrev');
      var nextBtn = document.getElementById('mktEconNext');
      if (prevBtn) prevBtn.disabled = mktState.econPage <= 1;
      if (nextBtn) nextBtn.disabled = mktState.econPage >= mktState.econTotalPages;

      var tb = document.getElementById('mktEconBody');
      if (!rows.length) {
        tb.innerHTML = '<tr><td colspan="8" class="empty-row">Chưa có log ký gửi / giftcode nào khớp bộ lọc.</td></tr>';
        return;
      }

      tb.innerHTML = rows.map(function (r) {
        var curLabel = r.currency === 'THOI_VANG' ? 'TV' : (r.currency === 'NGOC' ? 'Ngọc' : (r.currency === 'FREE' ? '—' : r.currency));
        var valStr = Number(r.amount || 0) > 0 ? (fmt(r.amount) + ' ' + esc(curLabel)) : '—';
        var itemStr = r.item_name
          ? (esc(r.item_name) + (Number(r.item_id) >= 0 ? (' <span style="color:var(--ink-muted);">#' + esc(r.item_id) + '</span>') : '') + (Number(r.quantity) > 1 ? (' x' + fmt(r.quantity)) : ''))
          : (Number(r.item_id) >= 0 ? ('Item #' + esc(r.item_id) + ' x' + fmt(r.quantity || 1)) : '—');
        return '<tr>'
          + '<td class="num">#' + esc(r.id) + '</td>'
          + '<td class="num" style="font-size:12px;white-space:nowrap;">' + esc(r.created_at || '') + '</td>'
          + '<td style="white-space:nowrap;">' + econActionBadge(r.action_type) + '</td>'
          + '<td><strong>' + esc(r.player_name || '') + '</strong><div style="font-size:11.5px;color:var(--ink-muted);">#' + esc(r.player_id || 0) + '</div></td>'
          + '<td class="num" style="font-size:12px;">' + esc(r.ref_code || '—') + '</td>'
          + '<td style="font-size:12.5px;">' + itemStr + '</td>'
          + '<td class="col-num num" style="white-space:nowrap;font-size:12px;">' + valStr + '</td>'
          + '<td style="font-size:12px;max-width:260px;word-break:break-word;color:var(--ink-muted);">' + esc(r.detail || '—') + '</td>'
          + '</tr>';
      }).join('');
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải log ký gửi / giftcode'), 'err');
    }
  }

  window.openCombineLogsForPlayer = function (playerId, playerName) {
    mktState.combinePlayerId = Number(playerId || 0);
    mktState.combinePlayerLabel = String(playerName || '');
    mktState.combinePage = 1;
    mktState.activeTab = 'combines';
    var navBtn = document.querySelector('[data-view="market"]');
    if (navBtn) {
      navBtn.click();
    } else {
      loadMarket();
    }
  };

  function loadMarket() {
    ensureMarketShell();
    switchMarketTab(mktState.activeTab || 'consign');
  }

  CORE.registerViewLoader('market', loadMarket);

  // =========================================================================
  // 5. MODULE 08 — VAN HANH SERVER, TI GIA, THONG BAO, NAP THE, SIEU HANG, BAI VIET (#view-ops)
  // =========================================================================
  var opsState = {
    activeTab: 'rates',
    overview: null,
    posts: []
  };

  function ensureOpsShell() {
    var root = document.getElementById('view-ops');
    if (!root || root.dataset.opsMounted === '1') return root;
    root.dataset.opsMounted = '1';
    root.innerHTML = ''
      + '<div class="toolbar" style="justify-content:space-between;">'
      + '  <div class="sub-tabs" role="tablist">'
      + '    <button type="button" class="sub-tab-btn is-active" data-ops-tab="rates">Tỉ Giá &amp; Bảo Trì</button>'
      + '    <button type="button" class="sub-tab-btn" data-ops-tab="notify">Thông Báo Đầu Game</button>'
      + '    <button type="button" class="sub-tab-btn" data-ops-tab="napthe">Đơn Nạp Thẻ Cào</button>'
      + '    <button type="button" class="sub-tab-btn" data-ops-tab="super_rank">Giải Đấu Siêu Hạng</button>'
      + '    <button type="button" class="sub-tab-btn" data-ops-tab="posts">Bài Viết / Thông Báo Web</button>'
      + '  </div>'
      + '  <button type="button" id="opsModReloadAll" class="btn btn-sm">Làm mới toàn bộ</button>'
      + '</div>'
      // Tab 1: Rates & Maintenance
      + '<div id="opsPanel-rates" style="display:flex;flex-direction:column;gap:14px;">'
      + '  <div id="opsRatesOfflineWrap" style="display:none;"></div>'
      + '  <div class="grid-2">'
      + '    <div class="card">'
      + '      <div class="card-head">'
      + '        <h2>Tỉ Giá &amp; Thông Số Server Live</h2>'
      + '        <span id="opsRatesBridgeBadge" class="badge badge-muted">Đang tải...</span>'
      + '      </div>'
      + '      <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">'
      + '        <div class="form-grid">'
      + '          <div class="form-group">'
      + '            <label for="opsRateExp">Tỉ lệ EXP (server.expserver: 1–127)</label>'
      + '            <input id="opsRateExp" class="input num" type="number" min="1" max="127" value="1">'
      + '            <div class="preset-chips" style="margin-top:4px;">'
      + '              <button type="button" class="chip-btn" data-ops-exp="1">x1</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="2">x2</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="3">x3</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="5">x5</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="10">x10</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="20">x20</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="50">x50</button>'
      + '              <button type="button" class="chip-btn" data-ops-exp="100">x100</button>'
      + '            </div>'
      + '          </div>'
      + '          <div class="form-group">'
      + '            <label for="opsMaxPerIp">Max tài khoản / IP</label>'
      + '            <input id="opsMaxPerIp" class="input num" type="number" min="1" max="500" value="10">'
      + '          </div>'
      + '        </div>'
      + '        <div class="form-grid">'
      + '          <div class="form-group">'
      + '            <label for="opsMaxPlayer">Max người chơi Online</label>'
      + '            <input id="opsMaxPlayer" class="input num" type="number" min="10" max="50000" value="1000">'
      + '          </div>'
      + '          <div class="form-group">'
      + '            <label for="opsWaitLogin">Giây chờ đăng nhập (wait_login_sec)</label>'
      + '            <input id="opsWaitLogin" class="input num" type="number" min="0" max="300" value="0">'
      + '          </div>'
      + '        </div>'
      + '        <div class="toolbar" style="gap:16px;padding:8px 10px;border-radius:var(--radius-sm);background:var(--surface-input);border:1px solid var(--border);">'
      + '          <label style="display:inline-flex;align-items:center;gap:7px;cursor:pointer;font-size:13px;">'
      + '            <input id="opsTestMode" type="checkbox" style="width:15px;height:15px;accent-color:var(--accent);"> Chế độ Test Server'
      + '          </label>'
      + '          <label style="display:inline-flex;align-items:center;gap:7px;cursor:pointer;font-size:13px;">'
      + '            <input id="opsRateAnnounce" type="checkbox" checked style="width:15px;height:15px;accent-color:var(--ok);"> Thông báo toàn server khi lưu'
      + '          </label>'
      + '        </div>'
      + '        <div class="toolbar" style="justify-content:space-between;padding-top:8px;border-top:1px solid var(--border);">'
      + '          <span id="opsNotifyLoadedMeta" style="font-size:12px;color:var(--ink-muted);"></span>'
      + '          <button type="button" id="opsBtnSaveRates" class="btn btn-primary">Áp dụng Tỉ Giá Live</button>'
      + '        </div>'
      + '      </div>'
      + '    </div>'
      + '    <div class="card">'
      + '      <div class="card-head"><h2>Bảo Trì Hẹn Giờ &amp; Tắt Server</h2></div>'
      + '      <div class="card-body" style="display:flex;flex-direction:column;gap:14px;">'
      + '        <div class="form-group">'
      + '          <label for="opsMaintSeconds">Thời gian đếm ngược bảo trì (10 - 3600 giây)</label>'
      + '          <input id="opsMaintSeconds" class="input num" type="number" min="10" max="3600" value="60">'
      + '          <div class="preset-chips">'
      + '            <button type="button" class="chip-btn" data-ops-sec="15">15 giây</button>'
      + '            <button type="button" class="chip-btn" data-ops-sec="30">30 giây</button>'
      + '            <button type="button" class="chip-btn" data-ops-sec="60">1 phút</button>'
      + '            <button type="button" class="chip-btn" data-ops-sec="180">3 phút</button>'
      + '            <button type="button" class="chip-btn" data-ops-sec="300">5 phút</button>'
      + '          </div>'
      + '        </div>'
      + '        <button type="button" id="opsBtnStartMaint" class="btn btn-primary btn-lg">Bắt đầu Bảo Trì Hẹn Giờ</button>'
      + '        <div style="padding:12px;border-radius:var(--radius-sm);background:rgba(239,68,68,0.08);border:1px solid rgba(239,68,68,0.32);display:flex;flex-direction:column;gap:8px;">'
      + '          <strong style="color:#fecaca;font-size:13px;">Vùng Nguy Hiểm — Tắt Server Ngay Lập Tức</strong>'
      + '          <span style="font-size:12px;color:var(--ink-muted);">Gửi lệnh shutdown trực tiếp đến máy chủ Java Game (sẽ ngắt kết nối toàn bộ người chơi).</span>'
      + '          <div><button type="button" id="opsBtnShutdown" class="btn btn-danger">Tắt Server (Shutdown)</button></div>'
      + '        </div>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      // Tab 2: Notify
      + '<div id="opsPanel-notify" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Popup Thông Báo Đăng Nhập (Tori-Bot / Admin) &amp; Chữ Chạy Định Kỳ</h2>'
      + '      <div class="toolbar">'
      + '        <span id="opsLoginNoticeSyncBadge" class="badge badge-muted">Đang tải...</span>'
      + '        <button type="button" id="opsLoginNoticeSaveBtn" class="btn btn-primary">Lưu &amp; Áp Dụng Ngay</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">'
      + '      <label style="display:inline-flex;align-items:center;gap:8px;cursor:pointer;font-weight:600;">'
      + '        <input type="checkbox" id="opsLoginNoticeEnabled" style="width:15px;height:15px;accent-color:var(--ok);">'
      + '        <span>Bật Popup Admin khi người chơi đăng nhập vào game</span>'
      + '      </label>'
      + '      <div class="form-group">'
      + '        <label for="opsLoginNoticeText">Nội dung Popup đăng nhập (mỗi dòng Enter là 1 dòng trong hộp thoại Tori-Bot)</label>'
      + '        <textarea id="opsLoginNoticeText" class="textarea" rows="5" maxlength="2000" placeholder="VD: Chào mừng bạn đến với Trả Thù Tuổi Thơ!&#10;Chi tiết xem tại trathutuoitho.online"></textarea>'
      + '        <span style="font-size:12px;color:var(--ink-muted);">Bỏ tick phía trên hoặc để trống nội dung để tắt hẳn popup khi vào game. Áp dụng tức thì khi Live Bridge đang bật.</span>'
      + '      </div>'
      + '      <div style="border-top:1px solid var(--border);padding-top:12px;display:flex;flex-direction:column;gap:8px;">'
      + '        <label style="display:inline-flex;align-items:center;gap:8px;cursor:pointer;font-weight:600;">'
      + '          <input type="checkbox" id="opsPeriodicNotifyEnabled" style="width:15px;height:15px;accent-color:var(--ok);">'
      + '          <span>Bật dòng chữ chạy toàn server định kỳ (~8 phút/lần)</span>'
      + '        </label>'
      + '        <input id="opsPeriodicNotifyText" class="input" maxlength="500" placeholder="Chào mừng bạn đến với Trả Thù Tuổi Thơ!">'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Thông Báo Đầu Game (<code>notify</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <button type="button" id="opsNotifyAddBtn" class="btn btn-primary">+ Thêm Thông Báo</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Tiêu đề (name)</th>'
      + '            <th>Nội dung (text)</th>'
      + '            <th>Thao tác</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="opsNotifyBody"><tr><td colspan="4" class="empty-row">Đang tải thông báo...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      // Tab 3: Napthe
      + '<div id="opsPanel-napthe" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div id="opsNaptheKpi" class="kpi-row-compact"></div>'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Đơn Nạp Thẻ Cào (<code>napthe</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <input id="opsNaptheSearch" class="input" style="width:200px;" placeholder="Tìm tài khoản / serial / mã thẻ...">'
      + '        <select id="opsNaptheFilter" class="select" style="width:145px;">'
      + '          <option value="all">Tất cả trạng thái</option>'
      + '          <option value="0">Chờ duyệt (0)</option>'
      + '          <option value="1">Đã duyệt (1)</option>'
      + '          <option value="2">Từ chối (2)</option>'
      + '        </select>'
      + '        <label style="display:inline-flex;align-items:center;gap:5px;font-size:12px;color:var(--ink-muted);">'
      + '          KM % <input id="opsNaptheBonus" class="input num" type="number" min="0" max="500" value="0" style="width:70px;padding:5px 8px;">'
      + '        </label>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Tài khoản</th>'
      + '            <th>Nhà mạng</th>'
      + '            <th class="col-num">Mệnh giá</th>'
      + '            <th>Serial / Mã thẻ</th>'
      + '            <th>Trạng thái</th>'
      + '            <th>Thời gian</th>'
      + '            <th>Thao tác</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="opsNaptheBody"><tr><td colspan="8" class="empty-row">Đang tải đơn nạp thẻ...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      // Tab 4: Super Rank
      + '<div id="opsPanel-super_rank" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Giải Đấu Siêu Hạng (<code>super_rank</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <input id="opsRankSearch" class="input" style="width:210px;" placeholder="Tìm tên nhân vật / ID / hạng...">'
      + '        <button type="button" id="opsRankGiftAllBtn" class="btn btn-ok">Tặng lượt toàn SV</button>'
      + '        <button type="button" id="opsRankRefreshTopsBtn" class="btn">Làm mới BXH Live</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>Hạng</th>'
      + '            <th>Nhân vật</th>'
      + '            <th class="col-num">Lượt còn</th>'
      + '            <th class="col-num">Thắng / Thua</th>'
      + '            <th>Thao tác</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="opsRankBody"><tr><td colspan="5" class="empty-row">Đang tải BXH Siêu Hạng...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      // Tab 5: Posts
      + '<div id="opsPanel-posts" style="display:none;flex-direction:column;gap:14px;">'
      + '  <div class="card">'
      + '    <div class="card-head">'
      + '      <h2>Bài Viết &amp; Thông Báo Web (<code>posts</code>)</h2>'
      + '      <div class="toolbar">'
      + '        <input id="opsPostsSearch" class="input" style="width:220px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tiêu đề / tác giả...">'
      + '        <button type="button" id="opsPostsSearchBtn" class="btn">Tìm</button>'
      + '        <button type="button" id="opsPostsAddBtn" class="btn btn-primary">+ Tạo Bài Viết</button>'
      + '      </div>'
      + '    </div>'
      + '    <div class="table-wrap">'
      + '      <table class="table">'
      + '        <thead>'
      + '          <tr>'
      + '            <th>ID</th>'
      + '            <th>Tiêu đề</th>'
      + '            <th>Tác giả</th>'
      + '            <th>Thể loại</th>'
      + '            <th class="col-num">Like / BL</th>'
      + '            <th>Ngày đăng</th>'
      + '            <th>Thao tác</th>'
      + '          </tr>'
      + '        </thead>'
      + '        <tbody id="opsPostsBody"><tr><td colspan="7" class="empty-row">Đang tải bài viết...</td></tr></tbody>'
      + '      </table>'
      + '    </div>'
      + '  </div>'
      + '</div>';

    // Tab switching
    root.querySelectorAll('[data-ops-tab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        switchOpsTab(btn.dataset.opsTab);
      });
    });

    document.getElementById('opsModReloadAll').addEventListener('click', loadOps);

    // Tab 1 bindings
    root.querySelectorAll('[data-ops-exp]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        document.getElementById('opsRateExp').value = btn.dataset.opsExp;
      });
    });

    root.querySelectorAll('[data-ops-sec]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        document.getElementById('opsMaintSeconds').value = btn.dataset.opsSec;
      });
    });

    document.getElementById('opsBtnSaveRates').addEventListener('click', async function () {
      var btn = this;
      btn.disabled = true;
      try {
        var res = await apiPost('ops_update_rates', {
          rate_exp: Number(document.getElementById('opsRateExp').value || 1),
          max_per_ip: Number(document.getElementById('opsMaxPerIp').value || 10),
          max_player: Number(document.getElementById('opsMaxPlayer').value || 1000),
          wait_login_sec: Number(document.getElementById('opsWaitLogin').value || 0),
          test_mode: Boolean(document.getElementById('opsTestMode').checked),
          announce: Boolean(document.getElementById('opsRateAnnounce').checked)
        });
        toast(res.message || (res.ok ? 'Đã cập nhật tỉ giá server!' : 'Lỗi cập nhật tỉ giá'), res.ok ? 'ok' : 'err');
        if (res.ok) loadOps();
      } catch (err) {
        toast(safeErr(err, 'Lỗi cập nhật tỉ giá'), 'err');
      } finally {
        btn.disabled = false;
      }
    });

    document.getElementById('opsBtnStartMaint').addEventListener('click', async function () {
      var sec = Math.max(10, Math.min(3600, Number(document.getElementById('opsMaintSeconds').value || 60)));
      if (!confirm('Bắt đầu Bảo Trì Hẹn Giờ sau ' + sec + ' giây? Toàn bộ người chơi sẽ nhận thông báo đếm ngược!')) return;
      this.disabled = true;
      try {
        var res = await apiPost('server_maintenance', { cmd: 'start_maintenance', seconds: sec });
        toast(res.message || (res.ok ? 'Đã kích hoạt bảo trì hẹn giờ!' : 'Lỗi bảo trì'), res.ok ? 'ok' : 'err');
      } catch (err) {
        toast(safeErr(err, 'Lỗi gửi lệnh bảo trì'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    document.getElementById('opsBtnShutdown').addEventListener('click', async function () {
      if (!confirm('CẢNH BÁO: Tắt Server Game NGAY LẬP TỨC?')) return;
      if (!confirm('Xác nhận lần 2: Chắc chắn muốn gửi lệnh SHUTDOWN tới máy chủ Game?')) return;
      this.disabled = true;
      try {
        var res = await apiPost('server_maintenance', { cmd: 'shutdown_server' });
        toast(res.message || (res.ok ? 'Đã gửi lệnh tắt Server!' : 'Lỗi tắt Server'), res.ok ? 'ok' : 'err');
      } catch (err) {
        toast(safeErr(err, 'Lỗi gửi lệnh shutdown'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    // Tab 2 bindings
    document.getElementById('opsNotifyAddBtn').addEventListener('click', function () {
      openNotifyModal(null);
    });
    document.getElementById('opsLoginNoticeSaveBtn').addEventListener('click', async function () {
      var btn = this;
      btn.disabled = true;
      try {
        var res = await apiPost('ops_login_notice_save', {
          enabled: Boolean(document.getElementById('opsLoginNoticeEnabled').checked),
          content: document.getElementById('opsLoginNoticeText').value,
          periodic_enabled: Boolean(document.getElementById('opsPeriodicNotifyEnabled').checked),
          periodic_text: document.getElementById('opsPeriodicNotifyText').value
        });
        toast(res.message || (res.ok ? 'Đã lưu thông báo đăng nhập!' : 'Lỗi lưu thông báo'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          if (opsState.overview) opsState.overview.login_notice = res.login_notice;
          var sb = document.getElementById('opsLoginNoticeSyncBadge');
          if (sb) {
            sb.className = res.bridge_synced ? 'badge badge-ok' : 'badge badge-warn';
            sb.textContent = res.bridge_synced ? 'Đã nạp Live RAM + DB' : 'Đã lưu DB (Chờ Live Bridge)';
          }
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi lưu thông báo đăng nhập'), 'err');
      } finally {
        btn.disabled = false;
      }
    });

    // Tab 3 filters
    document.getElementById('opsNaptheSearch').addEventListener('input', debounce(renderOpsNapthe, 200));
    document.getElementById('opsNaptheFilter').addEventListener('change', renderOpsNapthe);

    // Tab 4 bindings
    document.getElementById('opsRankSearch').addEventListener('input', debounce(renderOpsSuperRank, 200));
    document.getElementById('opsRankGiftAllBtn').addEventListener('click', async function () {
      var str = prompt('Nhập số lượt Siêu Hạng muốn tặng thêm cho toàn server:', '3');
      if (str === null) return;
      var tickets = Math.max(1, Number(str || 1));
      if (isNaN(tickets)) { toast('Số lượt không hợp lệ.', 'err'); return; }
      this.disabled = true;
      try {
        var res = await apiPost('ops_super_rank_action', { cmd: 'gift_tickets_all', tickets: tickets, all: true });
        toast(res.message || (res.ok ? 'Đã tặng lượt Siêu Hạng!' : 'Lỗi tặng lượt'), res.ok ? 'ok' : 'err');
        if (res.ok) loadOps();
      } catch (err) {
        toast(safeErr(err, 'Lỗi tặng lượt Siêu Hạng'), 'err');
      } finally {
        this.disabled = false;
      }
    });
    document.getElementById('opsRankRefreshTopsBtn').addEventListener('click', async function () {
      this.disabled = true;
      try {
        var res = await apiPost('ops_super_rank_action', { cmd: 'refresh_tops' });
        toast(res.message || (res.ok ? 'Đã làm mới BXH Live!' : 'Lỗi làm mới BXH'), res.ok ? 'ok' : 'err');
        if (res.ok) loadOps();
      } catch (err) {
        toast(safeErr(err, 'Lỗi làm mới BXH Siêu Hạng'), 'err');
      } finally {
        this.disabled = false;
      }
    });

    // Tab 5 bindings
    document.getElementById('opsPostsSearchBtn').addEventListener('click', loadOpsPosts);
    document.getElementById('opsPostsSearch').addEventListener('input', debounce(loadOpsPosts, 320));
    document.getElementById('opsPostsAddBtn').addEventListener('click', function () {
      openPostModal(null);
    });

    return root;
  }

  function switchOpsTab(tab) {
    opsState.activeTab = tab;
    var root = document.getElementById('view-ops');
    if (root) {
      root.querySelectorAll('[data-ops-tab]').forEach(function (b) {
        b.classList.toggle('is-active', b.dataset.opsTab === tab);
      });
    }
    ['rates', 'notify', 'napthe', 'super_rank', 'posts'].forEach(function (name) {
      var panel = document.getElementById('opsPanel-' + name);
      if (panel) panel.style.display = name === tab ? 'flex' : 'none';
    });
    if (tab === 'posts') loadOpsPosts();
  }

  function renderOpsRates(data) {
    var online = Boolean(data.bridge_online);
    var offWrap = document.getElementById('opsRatesOfflineWrap');
    if (offWrap) {
      if (!online) {
        offWrap.style.display = 'block';
        offWrap.innerHTML = offlineBannerHtml(
          'Java Live Bridge đang Offline',
          'Khi lưu Tỉ lệ EXP / Giới hạn, hệ thống vẫn ghi thẳng vào Config.properties (Server Java sẽ áp dụng khi khởi chạy). Bảo trì hẹn giờ và Tắt Server cần Java Bridge đang hoạt động.'
        );
      } else {
        offWrap.style.display = 'none';
        offWrap.innerHTML = '';
      }
    }
    var badge = document.getElementById('opsRatesBridgeBadge');
    if (badge) {
      badge.className = online ? 'badge badge-ok' : 'badge badge-warn';
      badge.textContent = online ? 'Live RAM + Config.properties' : 'Lưu Config.properties (Bridge Offline)';
    }
    var r = data.rates || {};
    var elExp = document.getElementById('opsRateExp');
    if (elExp && r.rate_exp != null) elExp.value = r.rate_exp;
    var elIp = document.getElementById('opsMaxPerIp');
    if (elIp && r.max_per_ip != null) elIp.value = r.max_per_ip;
    var elPl = document.getElementById('opsMaxPlayer');
    if (elPl && r.max_player != null) elPl.value = r.max_player;
    var elWl = document.getElementById('opsWaitLogin');
    if (elWl && r.wait_login_sec != null) elWl.value = r.wait_login_sec;
    var elTm = document.getElementById('opsTestMode');
    if (elTm) elTm.checked = Boolean(r.test_mode);
    var meta = document.getElementById('opsNotifyLoadedMeta');
    if (meta) {
      meta.textContent = r.notify_loaded_count != null
        ? ('Số thông báo đã nạp RAM: ' + fmt(r.notify_loaded_count))
        : '';
    }
  }

  function openNotifyModal(item) {
    var isEdit = Boolean(item && item.id);
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="form-group">'
      + '    <label for="opsNtfName">Tiêu đề thông báo (name)</label>'
      + '    <input id="opsNtfName" class="input" value="' + esc(isEdit ? (item.name || '') : '') + '" placeholder="vd: Chào mừng đến với NRO...">'
      + '  </div>'
      + '  <div class="form-group">'
      + '    <label for="opsNtfText">Nội dung thông báo (text)</label>'
      + '    <textarea id="opsNtfText" class="textarea" style="min-height:150px;" placeholder="Nhập nội dung thông báo đầu game...">' + esc(isEdit ? (item.text || '') : '') + '</textarea>'
      + '  </div>'
      + '  <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
      + '    <button type="button" id="opsNtfCancel" class="btn">Hủy</button>'
      + '    <button type="button" id="opsNtfSave" class="btn btn-primary">' + (isEdit ? 'Cập nhật thông báo' : 'Tạo thông báo') + '</button>'
      + '  </div>'
      + '</div>';
    var body = openModal(isEdit ? ('Sửa Thông Báo #' + item.id) : '+ Thêm Thông Báo Đầu Game', html, '560px');
    if (!body) return;
    body.querySelector('#opsNtfCancel').addEventListener('click', closeModal);
    body.querySelector('#opsNtfSave').addEventListener('click', async function () {
      var name = body.querySelector('#opsNtfName').value.trim();
      var text = body.querySelector('#opsNtfText').value.trim();
      if (!name || !text) {
        toast('Tiêu đề và nội dung thông báo không được để trống.', 'err');
        return;
      }
      this.disabled = true;
      try {
        var payload = { name: name, text: text };
        if (isEdit) payload.id = Number(item.id);
        var res = await apiPost('ops_notify_save', payload);
        toast(res.message || (res.ok ? 'Đã lưu thông báo!' : 'Lỗi lưu thông báo'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          closeModal();
          loadOps();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi lưu thông báo'), 'err');
      } finally {
        this.disabled = false;
      }
    });
  }

  function renderOpsLoginNotice(data) {
    var ln = (data && data.login_notice) ? data.login_notice : {};
    var elEn = document.getElementById('opsLoginNoticeEnabled');
    if (elEn) elEn.checked = ln.enabled !== false;
    var elTx = document.getElementById('opsLoginNoticeText');
    if (elTx && ln.content != null) elTx.value = String(ln.content);
    var elPEn = document.getElementById('opsPeriodicNotifyEnabled');
    if (elPEn) elPEn.checked = ln.periodic_enabled !== false;
    var elPTx = document.getElementById('opsPeriodicNotifyText');
    if (elPTx && ln.periodic_text != null) elPTx.value = String(ln.periodic_text);
    var sb = document.getElementById('opsLoginNoticeSyncBadge');
    if (sb) {
      var online = Boolean(data && data.bridge_online);
      sb.className = online ? 'badge badge-ok' : 'badge badge-warn';
      sb.textContent = online ? 'Live RAM + DB' : 'Lưu DB (Bridge Offline)';
    }
  }

  function renderOpsNotifies() {
    var tb = document.getElementById('opsNotifyBody');
    if (!tb) return;
    var list = (opsState.overview && Array.isArray(opsState.overview.notifies)) ? opsState.overview.notifies : [];
    if (!list.length) {
      tb.innerHTML = '<tr><td colspan="4" class="empty-row">Chưa có thông báo đầu game nào.</td></tr>';
      return;
    }
    tb.innerHTML = list.map(function (n, idx) {
      return '<tr>'
        + '<td class="num">#' + esc(n.id) + '</td>'
        + '<td><strong>' + esc(n.name || '') + '</strong></td>'
        + '<td style="max-width:460px;white-space:pre-wrap;word-break:break-word;font-size:12.5px;color:#cbd5e1;">' + esc(n.text || '') + '</td>'
        + '<td><div class="toolbar">'
        + '  <button type="button" class="btn btn-sm" data-ntf-edit="' + idx + '">Sửa</button>'
        + '  <button type="button" class="btn btn-sm btn-danger" data-ntf-del="' + esc(n.id) + '">Xóa</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-ntf-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var item = list[Number(btn.dataset.ntfEdit)];
        if (item) openNotifyModal(item);
      });
    });
    tb.querySelectorAll('[data-ntf-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.ntfDel);
        if (!confirm('Xóa thông báo đầu game #' + id + '?')) return;
        btn.disabled = true;
        try {
          var res = await apiPost('ops_notify_delete', { id: id });
          toast(res.message || (res.ok ? 'Đã xóa thông báo!' : 'Lỗi xóa thông báo'), res.ok ? 'ok' : 'err');
          if (res.ok) loadOps();
        } catch (err) {
          toast(safeErr(err, 'Lỗi xóa thông báo'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });
  }

  function renderOpsNapthe() {
    var kpiEl = document.getElementById('opsNaptheKpi');
    var st = (opsState.overview && opsState.overview.napthe_stats) || {};
    if (kpiEl) {
      kpiEl.innerHTML = ''
        + '<div class="stat-card"><div class="stat-label">Tổng VNĐ Đã Duyệt</div><div class="stat-value is-ok">' + fmt(st.total_approved_vnd || 0) + 'đ</div></div>'
        + '<div class="stat-card"><div class="stat-label">Chờ Duyệt</div><div class="stat-value is-accent">' + fmt(st.pending_count || 0) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Đã Duyệt</div><div class="stat-value">' + fmt(st.approved_count || 0) + '</div></div>'
        + '<div class="stat-card"><div class="stat-label">Từ Chối</div><div class="stat-value">' + fmt(st.rejected_count || 0) + '</div></div>';
    }

    var tb = document.getElementById('opsNaptheBody');
    if (!tb) return;
    var all = (opsState.overview && Array.isArray(opsState.overview.napthe)) ? opsState.overview.napthe : [];
    var q = (document.getElementById('opsNaptheSearch').value || '').trim().toLowerCase();
    var flt = document.getElementById('opsNaptheFilter').value;

    var rows = all.filter(function (r) {
      if (flt !== 'all' && String(r.status) !== flt) return false;
      if (!q) return true;
      var hay = [r.id, r.user_nap, r.telco, r.serial, r.code, r.request_id].join(' ').toLowerCase();
      return hay.indexOf(q) !== -1;
    });

    if (!rows.length) {
      tb.innerHTML = '<tr><td colspan="8" class="empty-row">Không có đơn nạp thẻ nào khớp bộ lọc.</td></tr>';
      return;
    }

    tb.innerHTML = rows.map(function (r) {
      var s = Number(r.status);
      var badge = s === 1
        ? '<span class="badge badge-ok">Đã duyệt</span>'
        : (s === 2 ? '<span class="badge badge-err">Từ chối</span>' : '<span class="badge badge-warn">Chờ duyệt</span>');
      var actions = '';
      if (s === 0) {
        actions += '<button type="button" class="btn btn-sm btn-ok" data-nt-act="approve" data-nt-id="' + esc(r.id) + '" data-nt-user="' + esc(r.user_nap || '') + '" data-nt-amt="' + esc(r.amount || 0) + '">Duyệt &amp; Cộng VNĐ</button>';
        actions += '<button type="button" class="btn btn-sm" data-nt-act="reject" data-nt-id="' + esc(r.id) + '">Từ chối</button>';
      }
      actions += '<button type="button" class="btn btn-sm btn-danger" data-nt-act="delete" data-nt-id="' + esc(r.id) + '">Xóa</button>';

      return '<tr>'
        + '<td class="num">#' + esc(r.id) + '</td>'
        + '<td><strong>' + esc(r.user_nap || '') + '</strong></td>'
        + '<td><span class="badge badge-info">' + esc(r.telco || '') + '</span></td>'
        + '<td class="col-num"><strong>' + fmt(r.amount || 0) + 'đ</strong></td>'
        + '<td class="num" style="font-size:12px;">'
        + '  <div>S: ' + esc(r.serial || '') + '</div>'
        + '  <div style="color:var(--ink-muted);">M: ' + esc(r.code || '') + '</div>'
        + '</td>'
        + '<td>' + badge + '</td>'
        + '<td class="num" style="font-size:12px;">' + esc(r.created_at || '') + '</td>'
        + '<td><div class="toolbar" style="gap:5px;">' + actions + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-nt-act]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var cmd = btn.dataset.ntAct;
        var id = Number(btn.dataset.ntId);
        var payload = { id: id, cmd: cmd };
        if (cmd === 'approve') {
          var bonus = Math.max(0, Number(document.getElementById('opsNaptheBonus').value || 0));
          var amt = Number(btn.dataset.ntAmt || 0);
          var credit = Math.round(amt * (1 + bonus / 100));
          var msg = 'Duyệt thẻ #' + id + ' cho tài khoản "' + (btn.dataset.ntUser || '') + '" và cộng ' + fmt(credit) + ' VNĐ'
            + (bonus > 0 ? ' (đã gồm KM +' + bonus + '%)' : '') + '?';
          if (!confirm(msg)) return;
          if (bonus > 0) payload.bonus_percent = bonus;
        } else if (cmd === 'reject') {
          if (!confirm('Đánh dấu TỪ CHỐI đơn nạp thẻ #' + id + '?')) return;
        } else if (cmd === 'delete') {
          if (!confirm('Xóa vĩnh viễn đơn nạp thẻ #' + id + '?')) return;
        }
        btn.disabled = true;
        try {
          var res = await apiPost('ops_napthe_action', payload);
          toast(res.message || (res.ok ? 'Đã xử lý đơn nạp thẻ!' : 'Lỗi xử lý đơn nạp thẻ'), res.ok ? 'ok' : 'err');
          if (res.ok) loadOps();
        } catch (err) {
          toast(safeErr(err, 'Lỗi xử lý đơn nạp thẻ'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });
  }

  function openSuperRankEditModal(row) {
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="pull-boss-banner">'
      + '    <strong>' + esc(row.name || ('Player #' + row.player_id)) + '</strong>'
      + '    <div class="pull-boss-loc">Record #' + esc(row.id) + ' · Player ID #' + esc(row.player_id) + '</div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="srEditRank">Thứ hạng (rank)</label>'
      + '      <input id="srEditRank" class="input num" type="number" min="1" value="' + esc(row.rank != null ? row.rank : 1) + '">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="srEditTicket">Số lượt còn (ticket)</label>'
      + '      <input id="srEditTicket" class="input num" type="number" min="0" value="' + esc(row.ticket != null ? row.ticket : 0) + '">'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="srEditWin">Số trận thắng (win)</label>'
      + '      <input id="srEditWin" class="input num" type="number" min="0" value="' + esc(row.win != null ? row.win : 0) + '">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="srEditLose">Số trận thua (lose)</label>'
      + '      <input id="srEditLose" class="input num" type="number" min="0" value="' + esc(row.lose != null ? row.lose : 0) + '">'
      + '    </div>'
      + '  </div>'
      + '  <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
      + '    <button type="button" id="srEditCancel" class="btn">Hủy</button>'
      + '    <button type="button" id="srEditSave" class="btn btn-primary">Lưu thay đổi</button>'
      + '  </div>'
      + '</div>';
    var body = openModal('Sửa Hạng Siêu Hạng · ' + (row.name || ('#' + row.player_id)), html, '480px');
    if (!body) return;
    body.querySelector('#srEditCancel').addEventListener('click', closeModal);
    body.querySelector('#srEditSave').addEventListener('click', async function () {
      this.disabled = true;
      try {
        var res = await apiPost('ops_super_rank_action', {
          cmd: 'update_rank',
          id: Number(row.id),
          rank: Number(body.querySelector('#srEditRank').value || 1),
          ticket: Number(body.querySelector('#srEditTicket').value || 0),
          win: Number(body.querySelector('#srEditWin').value || 0),
          lose: Number(body.querySelector('#srEditLose').value || 0)
        });
        toast(res.message || (res.ok ? 'Đã cập nhật Siêu Hạng!' : 'Lỗi cập nhật Siêu Hạng'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          closeModal();
          loadOps();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi cập nhật Siêu Hạng'), 'err');
      } finally {
        this.disabled = false;
      }
    });
  }

  function renderOpsSuperRank() {
    var tb = document.getElementById('opsRankBody');
    if (!tb) return;
    var all = (opsState.overview && Array.isArray(opsState.overview.super_rank)) ? opsState.overview.super_rank : [];
    var q = (document.getElementById('opsRankSearch').value || '').trim().toLowerCase();
    var rows = all.filter(function (r) {
      if (!q) return true;
      var hay = [r.id, r.player_id, r.name, r.rank].join(' ').toLowerCase();
      return hay.indexOf(q) !== -1;
    });

    if (!rows.length) {
      tb.innerHTML = '<tr><td colspan="5" class="empty-row">Không có dữ liệu Siêu Hạng phù hợp.</td></tr>';
      return;
    }

    tb.innerHTML = rows.map(function (r, idx) {
      var rankNum = Number(r.rank || 0);
      var rCls = rankNum === 1 ? 'badge-warn' : (rankNum <= 3 ? 'badge-info' : 'badge-muted');
      return '<tr>'
        + '<td><span class="badge ' + rCls + ' num">Top #' + esc(rankNum) + '</span></td>'
        + '<td><div class="entity-cell">' + headIconHtml(r.head, 'item-icon-sm') + '<div><strong>' + esc(r.name || ('Player #' + r.player_id)) + '</strong>'
        + '  <div class="boss-sub-meta">ID #' + esc(r.player_id) + ' · ' + planetLabel(Number(r.gender)) + '</div></div></div></td>'
        + '<td class="col-num"><strong>' + fmt(r.ticket || 0) + '</strong></td>'
        + '<td class="col-num"><span style="color:#6ee7b7;">' + fmt(r.win || 0) + 'W</span> / <span style="color:#fca5a5;">' + fmt(r.lose || 0) + 'L</span></td>'
        + '<td><div class="toolbar" style="gap:5px;">'
        + '  <button type="button" class="btn btn-sm" data-sr-edit="' + idx + '">Sửa hạng</button>'
        + '  <button type="button" class="btn btn-sm btn-ok" data-sr-reset="' + esc(r.id) + '">Reset lượt</button>'
        + '  <button type="button" class="btn btn-sm btn-danger" data-sr-del="' + esc(r.id) + '" data-sr-name="' + esc(r.name || '') + '">Xóa</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-sr-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var row = rows[Number(btn.dataset.srEdit)];
        if (row) openSuperRankEditModal(row);
      });
    });
    tb.querySelectorAll('[data-sr-reset]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.srReset);
        btn.disabled = true;
        try {
          var res = await apiPost('ops_super_rank_action', { cmd: 'reset_ticket', id: id });
          toast(res.message || (res.ok ? 'Đã reset lượt thi đấu!' : 'Lỗi reset lượt'), res.ok ? 'ok' : 'err');
          if (res.ok) loadOps();
        } catch (err) {
          toast(safeErr(err, 'Lỗi reset lượt'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });
    tb.querySelectorAll('[data-sr-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.srDel);
        var name = btn.dataset.srName || ('#' + id);
        if (!confirm('Xóa nhân vật "' + name + '" khỏi BXH Siêu Hạng?')) return;
        btn.disabled = true;
        try {
          var res = await apiPost('ops_super_rank_action', { cmd: 'delete', id: id });
          toast(res.message || (res.ok ? 'Đã xóa khỏi Siêu Hạng!' : 'Lỗi xóa Siêu Hạng'), res.ok ? 'ok' : 'err');
          if (res.ok) loadOps();
        } catch (err) {
          toast(safeErr(err, 'Lỗi xóa Siêu Hạng'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });
  }

  function openPostModal(post) {
    var isEdit = Boolean(post && post.id);
    var curType = isEdit && post.theloai != null ? Number(post.theloai) : 0;
    var curStatus = isEdit && Number(post.trangthai) === 1 ? 1 : 0;
    var html = ''
      + '<div style="display:flex;flex-direction:column;gap:12px;">'
      + '  <div class="form-group">'
      + '    <label for="opsPostTitle">Tiêu đề bài viết (tối đa 160 ký tự)</label>'
      + '    <input id="opsPostTitle" class="input" maxlength="160" value="' + esc(isEdit ? (post.tieude || '') : '') + '" placeholder="Nhập tiêu đề thông báo...">'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="opsPostAuthor">Tác giả (username)</label>'
      + '      <input id="opsPostAuthor" class="input" value="' + esc(isEdit ? (post.username || '') : '') + '" placeholder="Để trống = tài khoản admin hiện tại">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="opsPostType">Thể loại (theloai)</label>'
      + '      <select id="opsPostType" class="select">'
      + '        <option value="0"' + (curType === 0 ? ' selected' : '') + '>0 — Thảo Luận</option>'
      + '        <option value="1"' + (curType === 1 ? ' selected' : '') + '>1 — Thông Báo</option>'
      + '        <option value="2"' + (curType === 2 ? ' selected' : '') + '>2 — Hướng Dẫn</option>'
      + '        <option value="3"' + (curType === 3 ? ' selected' : '') + '>3 — Sự Kiện</option>'
      + '      </select>'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-grid">'
      + '    <div class="form-group">'
      + '      <label for="opsPostImage">Ảnh đính kèm (URL hoặc tên file — tùy chọn)</label>'
      + '      <input id="opsPostImage" class="input" value="' + esc(isEdit ? (post.image || '') : '') + '" placeholder="https://...">'
      + '    </div>'
      + '    <div class="form-group">'
      + '      <label for="opsPostStatus">Trạng thái hiển thị (trangthai)</label>'
      + '      <select id="opsPostStatus" class="select">'
      + '        <option value="0"' + (curStatus === 0 ? ' selected' : '') + '>0 — Hiển thị công khai</option>'
      + '        <option value="1"' + (curStatus === 1 ? ' selected' : '') + '>1 — Đang ẩn khỏi diễn đàn</option>'
      + '      </select>'
      + '    </div>'
      + '  </div>'
      + '  <div class="form-group">'
      + '    <label style="display:inline-flex;align-items:center;gap:8px;cursor:pointer;padding:9px 11px;border-radius:var(--radius-sm);background:var(--surface-input);border:1px solid var(--border-strong);">'
      + '      <input id="opsPostPinned" type="checkbox"' + (isEdit && Number(post.ghimbai) === 1 ? ' checked' : '') + ' style="width:15px;height:15px;accent-color:var(--accent);"> Ghim bài viết lên đầu (ghimbai)'
      + '    </label>'
      + '  </div>'
      + '  <div class="form-group">'
      + '    <label for="opsPostContent">Nội dung bài viết (noidung)</label>'
      + '    <textarea id="opsPostContent" class="textarea" style="min-height:180px;font-family:var(--font-body);" placeholder="Nhập nội dung bài viết / thông báo web...">' + esc(isEdit ? (post.noidung || '') : '') + '</textarea>'
      + '  </div>'
      + '  <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
      + '    <button type="button" id="opsPostCancel" class="btn">Hủy</button>'
      + '    <button type="button" id="opsPostSave" class="btn btn-primary">' + (isEdit ? 'Lưu bài viết' : 'Đăng bài viết') + '</button>'
      + '  </div>'
      + '</div>';
    var body = openModal(isEdit ? ('Sửa Bài Viết #' + post.id) : '+ Tạo Bài Viết / Thông Báo Web', html, '640px');
    if (!body) return;
    body.querySelector('#opsPostCancel').addEventListener('click', closeModal);
    body.querySelector('#opsPostSave').addEventListener('click', async function () {
      var title = body.querySelector('#opsPostTitle').value.trim();
      var content = body.querySelector('#opsPostContent').value.trim();
      if (!title || title.length > 160) {
        toast('Tiêu đề phải từ 1 đến 160 ký tự.', 'err');
        return;
      }
      if (!content) {
        toast('Nội dung bài viết không được để trống.', 'err');
        return;
      }
      var payload = {
        tieude: title,
        noidung: content,
        theloai: Number(body.querySelector('#opsPostType').value || 0),
        trangthai: Number(body.querySelector('#opsPostStatus').value || 0) === 1 ? 1 : 0,
        ghimbai: body.querySelector('#opsPostPinned').checked ? 1 : 0,
        image: body.querySelector('#opsPostImage').value.trim()
      };
      var author = body.querySelector('#opsPostAuthor').value.trim();
      if (author) payload.username = author;
      if (isEdit) payload.id = Number(post.id);

      this.disabled = true;
      try {
        var res = await apiPost('post_save', payload);
        toast(res.message || (res.ok ? 'Đã lưu bài viết!' : 'Lỗi lưu bài viết'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          closeModal();
          loadOpsPosts();
        }
      } catch (err) {
        toast(safeErr(err, 'Lỗi lưu bài viết'), 'err');
      } finally {
        this.disabled = false;
      }
    });
  }

  function renderOpsPosts(list) {
    var tb = document.getElementById('opsPostsBody');
    if (!tb) return;
    opsState.posts = Array.isArray(list) ? list : [];
    if (!opsState.posts.length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Chưa có bài viết nào phù hợp.</td></tr>';
      return;
    }
    var catNames = { 0: 'Thảo Luận', 1: 'Thông Báo', 2: 'Hướng Dẫn', 3: 'Sự Kiện' };
    tb.innerHTML = opsState.posts.map(function (p, idx) {
      var pinned = Number(p.ghimbai) === 1;
      var isHidden = Number(p.trangthai) === 1;
      var statusBadge = isHidden
        ? '<span class="badge badge-err">Đang ẩn</span>'
        : '<span class="badge badge-ok">Hiển thị</span>';
      var catId = p.theloai != null ? Number(p.theloai) : 0;
      var catLabel = catNames[catId] || ('Loại ' + catId);
      var preview = String(p.noidung || '').replace(/\s+/g, ' ').slice(0, 90);
      return '<tr>'
        + '<td class="num">#' + esc(p.id) + '</td>'
        + '<td style="max-width:340px;">'
        + '  <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">'
        + statusBadge
        + (pinned ? '<span class="badge badge-warn">Ghim</span>' : '')
        + '    <a href="../bai-viet.php?id=' + encodeURIComponent(p.id) + '" target="_blank" rel="noopener noreferrer"><strong>' + esc(p.tieude || '') + '</strong></a>'
        + '  </div>'
        + '  <div class="boss-sub-meta">' + esc(preview) + (String(p.noidung || '').length > 90 ? '…' : '') + '</div>'
        + '</td>'
        + '<td><strong>' + esc(p.username || '—') + '</strong></td>'
        + '<td><span class="badge badge-info">' + esc(catLabel) + '</span></td>'
        + '<td class="col-num" style="font-size:12px;">' + fmt(p.like || 0) + ' / ' + fmt(p.comments_count || 0) + '</td>'
        + '<td class="num" style="font-size:12px;white-space:nowrap;">' + esc(p.created_at || '') + '</td>'
        + '<td><div class="toolbar" style="gap:5px;">'
        + '  <button type="button" class="btn btn-sm" data-post-edit="' + idx + '">Sửa</button>'
        + '  <button type="button" class="btn btn-sm btn-danger" data-post-del="' + esc(p.id) + '">Xóa</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-post-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var p = opsState.posts[Number(btn.dataset.postEdit)];
        if (p) openPostModal(p);
      });
    });
    tb.querySelectorAll('[data-post-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.postDel);
        if (!confirm('Xóa vĩnh viễn bài viết #' + id + '?')) return;
        btn.disabled = true;
        try {
          var res = await apiPost('post_delete', { id: id });
          toast(res.message || (res.ok ? 'Đã xóa bài viết!' : 'Lỗi xóa bài viết'), res.ok ? 'ok' : 'err');
          if (res.ok) loadOpsPosts();
        } catch (err) {
          toast(safeErr(err, 'Lỗi xóa bài viết'), 'err');
        } finally {
          btn.disabled = false;
        }
      });
    });
  }

  async function loadOpsPosts() {
    var inp = document.getElementById('opsPostsSearch');
    var q = inp ? inp.value.trim() : '';
    try {
      var data = await apiGet('posts_list', q ? { q: q } : {});
      if (!data.ok) {
        toast(data.message || 'Không tải được bài viết', 'err');
        return;
      }
      renderOpsPosts(data.posts || []);
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải bài viết'), 'err');
    }
  }

  async function loadOps() {
    ensureOpsShell();
    try {
      var data = await apiGet('ops_overview');
      if (!data.ok) {
        toast(data.message || 'Không tải được dữ liệu Vận Hành', 'err');
        return;
      }
      opsState.overview = data;
      renderOpsRates(data);
      renderOpsLoginNotice(data);
      renderOpsNotifies();
      renderOpsNapthe();
      renderOpsSuperRank();
      if (opsState.activeTab === 'posts') {
        loadOpsPosts();
      } else {
        renderOpsPosts(data.posts || []);
      }
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải dữ liệu Vận Hành'), 'err');
    }
  }

  CORE.registerViewLoader('ops', loadOps);

  // =========================================================================
  // 6. MODULE CHONG DDOS & IP SHIELD (Game Port 14445 + Web L7 HTTP/HTTPS)
  // =========================================================================
  var ddosState = { data: null };

  function ensureDdosShell() {
    var root = document.getElementById('view-ddos');
    if (!root || root.dataset.ddosMounted === '1') return root;
    root.dataset.ddosMounted = '1';
    root.innerHTML = ''
      + '<div id="ddosNotice"></div>'
      + '<div class="kpi-grid" style="margin-bottom:14px;">'
      + '  <div class="kpi-card"><div class="kpi-label">Socket Game đang mở</div><div id="ddosKpiActive" class="kpi-val num">0</div><div id="ddosKpiUnique" class="kpi-sub">0 IP duy nhất</div></div>'
      + '  <div class="kpi-card"><div class="kpi-label">Game đã chặn (Conn / Pkt)</div><div id="ddosKpiGameBlocked" class="kpi-val num">0</div><div id="ddosKpiGameSub" class="kpi-sub">0 conn · 0 pkt · 0 rác</div></div>'
      + '  <div class="kpi-card"><div class="kpi-label">Web L7 đã chặn (429)</div><div id="ddosKpiWebBlocked" class="kpi-val num">0</div><div id="ddosKpiWebSub" class="kpi-sub">Chặn trước MySQL</div></div>'
      + '  <div class="kpi-card"><div class="kpi-label">IP đang bị Ban</div><div id="ddosKpiBans" class="kpi-val num">0</div><div id="ddosKpiWl" class="kpi-sub">0 IP Whitelist</div></div>'
      + '</div>'
      + '<div class="card" style="margin-bottom:14px;">'
      + '  <div class="card-head">'
      + '    <div><h2>Cấu hình Chống DDoS Nóng (Game Port 14445 &amp; Web L7)</h2></div>'
      + '    <div class="toolbar">'
      + '      <button type="button" id="btnDdosWlMe" class="btn btn-sm">+ Whitelist IP của tôi</button>'
      + '      <button type="button" id="btnDdosReload" class="btn btn-sm">Tải lại</button>'
      + '      <button type="button" id="btnDdosSaveCfg" class="btn btn-primary btn-sm">Lưu cấu hình nóng</button>'
      + '    </div>'
      + '  </div>'
      + '  <div class="card-body">'
      + '    <div class="split-2" style="gap:16px;">'
      + '      <div style="border:1px solid var(--border);border-radius:10px;padding:12px;">'
      + '        <div style="font-weight:700;margin-bottom:10px;">Lớp Game Server (TCP 14445)</div>'
      + '        <div class="form-grid">'
      + '          <label class="form-group" style="flex-direction:row;align-items:center;gap:8px;"><input type="checkbox" id="ddosGameEnabled" checked> <span>Bật Game Shield</span></label>'
      + '          <label class="form-group" style="flex-direction:row;align-items:center;gap:8px;"><input type="checkbox" id="ddosOsFw"> <span>Chặn tầng Windows Firewall</span></label>'
      + '          <div class="form-group"><label for="ddosMaxPerIp">Max kết nối / IP</label><input id="ddosMaxPerIp" class="input num" type="number" min="1" max="500" value="3"></div>'
      + '          <div class="form-group"><label for="ddosMaxGlobal">Max tổng socket</label><input id="ddosMaxGlobal" class="input num" type="number" min="20" max="50000" value="1500"></div>'
      + '          <div class="form-group"><label for="ddosConnWin">Cửa sổ kết nối (giây)</label><input id="ddosConnWin" class="input num" type="number" min="1" max="300" value="10"></div>'
      + '          <div class="form-group"><label for="ddosMaxConnWin">Max kết nối / cửa sổ</label><input id="ddosMaxConnWin" class="input num" type="number" min="2" max="5000" value="12"></div>'
      + '          <div class="form-group"><label for="ddosMaxPkt">Max gói tin / giây</label><input id="ddosMaxPkt" class="input num" type="number" min="10" max="5000" value="120"></div>'
      + '          <div class="form-group"><label for="ddosMaxBytes">Max gói tin (bytes)</label><input id="ddosMaxBytes" class="input num" type="number" min="1024" max="131072" value="16384"></div>'
      + '          <div class="form-group"><label for="ddosHandshake">Handshake timeout (ms)</label><input id="ddosHandshake" class="input num" type="number" min="3000" max="120000" value="15000"></div>'
      + '          <div class="form-group"><label for="ddosAutoBanMin">Auto-Ban (phút)</label><input id="ddosAutoBanMin" class="input num" type="number" min="1" max="1440" value="10"></div>'
      + '        </div>'
      + '      </div>'
      + '      <div style="border:1px solid var(--border);border-radius:10px;padding:12px;">'
      + '        <div style="font-weight:700;margin-bottom:10px;">Lớp Web L7 Shield (HTTP / HTTPS — trước MySQL)</div>'
      + '        <div class="form-grid">'
      + '          <label class="form-group" style="flex-direction:row;align-items:center;gap:8px;grid-column:1 / -1;"><input type="checkbox" id="ddosWebEnabled" checked> <span>Bật Web L7 Rate Limit (trả 429 trước MySQL)</span></label>'
      + '          <div class="form-group"><label for="ddosWebGet10">Max Request / 10 giây / IP</label><input id="ddosWebGet10" class="input num" type="number" min="5" max="2000" value="60"></div>'
      + '          <div class="form-group"><label for="ddosWebPost60">Max POST / 60 giây / IP</label><input id="ddosWebPost60" class="input num" type="number" min="3" max="500" value="15"></div>'
      + '          <div class="form-group"><label for="ddosWebBanSec">Thời gian chặn tạm (giây)</label><input id="ddosWebBanSec" class="input num" type="number" min="10" max="86400" value="120"></div>'
      + '        </div>'
      + '        <div style="margin-top:12px;font-size:12px;color:var(--muted);line-height:1.5;">'
      + '          IP thật của bạn: <strong id="ddosMyIp" class="num">-</strong><br>'
      + '          Tự nhận diện IP khách qua <code>CF-Connecting-IP</code>, <code>X-Real-IP</code>, <code>X-Forwarded-For</code> (tương thích vCloudDNS &amp; Cloudflare).'
      + '        </div>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div class="split-2" style="gap:14px;margin-bottom:14px;">'
      + '  <div class="card">'
      + '    <div class="card-head"><h2>Ban / Gỡ Ban nhanh 1 IP</h2></div>'
      + '    <div class="card-body">'
      + '      <div class="form-grid">'
      + '        <div class="form-group"><label for="ddosBanIp">Địa chỉ IP</label><input id="ddosBanIp" class="input num" placeholder="VD: 1.2.3.4"></div>'
      + '        <div class="form-group"><label for="ddosBanMin">Thời hạn (phút, 0 = Vĩnh viễn)</label><input id="ddosBanMin" class="input num" type="number" min="0" value="30"></div>'
      + '        <div class="form-group"><label for="ddosBanScope">Phạm vi</label><select id="ddosBanScope" class="select"><option value="both">Cả Game + Web</option><option value="game">Chỉ Game (14445)</option><option value="web">Chỉ Web (HTTP/HTTPS)</option></select></div>'
      + '        <div class="form-group"><label for="ddosBanReason">Lý do</label><input id="ddosBanReason" class="input" value="Spam / DDoS"></div>'
      + '      </div>'
      + '      <div style="margin-top:10px;display:flex;justify-content:flex-end;gap:8px;flex-wrap:wrap;">'
      + '        <button type="button" id="btnDdosUnbanIp" class="btn btn-ok">Gỡ ban IP này</button>'
      + '        <button type="button" id="btnDdosBanIp" class="btn btn-danger">Ban IP này</button>'
      + '      </div>'
      + '    </div>'
      + '  </div>'
      + '  <div class="card">'
      + '    <div class="card-head"><h2>Whitelist IP được bảo vệ</h2></div>'
      + '    <div class="card-body">'
      + '      <div class="toolbar" style="margin-bottom:10px;">'
      + '        <input id="ddosWlInput" class="input num" style="flex:1;" placeholder="Nhập IP Admin / tin cậy...">'
      + '        <button type="button" id="btnDdosWlAdd" class="btn btn-ok">+ Thêm</button>'
      + '      </div>'
      + '      <div id="ddosWlList" style="display:flex;flex-wrap:wrap;gap:6px;"></div>'
      + '    </div>'
      + '  </div>'
      + '</div>'
      + '<div class="card" style="margin-bottom:14px;">'
      + '  <div class="card-head" style="flex-wrap:wrap;gap:8px;">'
      + '    <h2>Danh sách IP đang bị Ban</h2>'
      + '    <div style="display:flex;gap:8px;flex-wrap:wrap;">'
      + '      <button type="button" id="btnDdosClearBans" class="btn btn-sm">Xóa Ban tạm</button>'
      + '      <button type="button" id="btnDdosClearAllBans" class="btn btn-danger btn-sm">Xóa TẤT CẢ IP bị Ban</button>'
      + '    </div>'
      + '  </div>'
      + '  <div class="table-wrap"><table class="table"><thead><tr><th>Lớp</th><th>IP</th><th>Lý do</th><th>Hết hạn</th><th>Thao tác</th></tr></thead><tbody id="ddosBansBody"></tbody></table></div>'
      + '</div>'
      + '<div class="split-2" style="gap:14px;">'
      + '  <div class="card">'
      + '    <div class="card-head"><h2>Top IP đang kết nối Game</h2></div>'
      + '    <div class="table-wrap"><table class="table"><thead><tr><th>IP</th><th class="col-num">Socket</th><th>Thao tác</th></tr></thead><tbody id="ddosTopIpsBody"></tbody></table></div>'
      + '  </div>'
      + '  <div class="card">'
      + '    <div class="card-head"><h2>Nhật ký Chống DDoS Realtime</h2></div>'
      + '    <div class="card-body" style="max-height:320px;overflow:auto;"><div id="ddosEventsList" class="log-list"></div></div>'
      + '  </div>'
      + '</div>';

    document.getElementById('btnDdosReload').addEventListener('click', loadDdos);
    document.getElementById('btnDdosSaveCfg').addEventListener('click', saveDdosConfig);
    document.getElementById('btnDdosBanIp').addEventListener('click', function () { banDdosIp(); });
    document.getElementById('btnDdosUnbanIp').addEventListener('click', async function () {
      var ip = (document.getElementById('ddosBanIp').value || '').trim();
      if (!ip) { toast('Hãy nhập IP cần gỡ ban', 'err'); return; }
      var scope = document.getElementById('ddosBanScope').value || 'both';
      var ok = await unbanDdosIp(ip, scope);
      if (ok) document.getElementById('ddosBanIp').value = '';
    });
    document.getElementById('btnDdosWlAdd').addEventListener('click', function () {
      var ip = (document.getElementById('ddosWlInput').value || '').trim();
      if (!ip) { toast('Hãy nhập IP cần thêm Whitelist', 'err'); return; }
      addDdosWhitelist(ip);
    });
    document.getElementById('btnDdosWlMe').addEventListener('click', function () {
      var ip = (ddosState.data && ddosState.data.admin_ip) ? ddosState.data.admin_ip : '';
      if (!ip) { toast('Chưa xác định được IP của bạn', 'err'); return; }
      addDdosWhitelist(ip);
    });
    document.getElementById('btnDdosClearBans').addEventListener('click', async function () {
      if (!window.confirm('Xóa toàn bộ các IP đang bị ban tạm (giữ lại ban vĩnh viễn)?')) return;
      try {
        var r = await apiPost('ddos_clear_bans', { include_permanent: false });
        toast(r.message || 'Đã xóa ban tạm', r.ok ? 'ok' : 'err');
        loadDdos();
      } catch (err) { toast(safeErr(err, 'Lỗi xóa ban tạm'), 'err'); }
    });
    document.getElementById('btnDdosClearAllBans').addEventListener('click', async function () {
      if (!window.confirm('Xóa TOÀN BỘ IP đang bị Ban (gồm cả Ban tạm và Ban vĩnh viễn trên Web + Game)?')) return;
      try {
        var r = await apiPost('ddos_clear_bans', { include_permanent: true });
        toast(r.message || 'Đã xóa tất cả IP bị ban', r.ok ? 'ok' : 'err');
        loadDdos();
      } catch (err) { toast(safeErr(err, 'Lỗi xóa tất cả IP bị ban'), 'err'); }
    });
    return root;
  }

  async function saveDdosConfig() {
    var payload = {
      enabled: document.getElementById('ddosGameEnabled').checked,
      os_firewall_block: document.getElementById('ddosOsFw').checked,
      max_per_ip: Number(document.getElementById('ddosMaxPerIp').value || 3),
      max_global_connections: Number(document.getElementById('ddosMaxGlobal').value || 1500),
      connect_window_sec: Number(document.getElementById('ddosConnWin').value || 10),
      max_connects_per_window: Number(document.getElementById('ddosMaxConnWin').value || 12),
      max_packets_per_sec: Number(document.getElementById('ddosMaxPkt').value || 250),
      max_packet_bytes: Number(document.getElementById('ddosMaxBytes').value || 16384),
      handshake_timeout_ms: Number(document.getElementById('ddosHandshake').value || 15000),
      auto_ban_minutes: Number(document.getElementById('ddosAutoBanMin').value || 10),
      web_enabled: document.getElementById('ddosWebEnabled').checked,
      web_get_limit_10s: Number(document.getElementById('ddosWebGet10').value || 60),
      web_post_limit_60s: Number(document.getElementById('ddosWebPost60').value || 15),
      web_ban_seconds: Number(document.getElementById('ddosWebBanSec').value || 120)
    };
    try {
      var r = await apiPost('ddos_config', payload);
      toast(r.message || 'Đã lưu cấu hình Anti-DDoS', r.ok ? 'ok' : 'err');
      loadDdos();
    } catch (err) { toast(safeErr(err, 'Lỗi lưu cấu hình Anti-DDoS'), 'err'); }
  }

  async function banDdosIp(overrideIp, overrideReason) {
    var ip = (overrideIp !== undefined ? String(overrideIp) : (document.getElementById('ddosBanIp').value || '')).trim();
    if (!ip) { toast('Hãy nhập IP cần Ban', 'err'); return; }
    var minutes = Number(document.getElementById('ddosBanMin').value || 30);
    var scope = document.getElementById('ddosBanScope').value || 'both';
    var reason = (overrideReason !== undefined ? String(overrideReason) : (document.getElementById('ddosBanReason').value || 'Spam / DDoS')).trim();
    try {
      var r = await apiPost('ddos_ban_ip', { ip: ip, minutes: minutes, scope: scope, reason: reason });
      toast(r.message || 'Đã ban IP', r.ok ? 'ok' : 'err');
      if (r.ok && overrideIp === undefined) document.getElementById('ddosBanIp').value = '';
      loadDdos();
    } catch (err) { toast(safeErr(err, 'Lỗi ban IP'), 'err'); }
  }

  async function unbanDdosIp(ip, scope) {
    try {
      var r = await apiPost('ddos_unban_ip', { ip: ip, scope: scope || 'both' });
      toast(r.message || 'Đã gỡ ban IP', r.ok ? 'ok' : 'err');
      loadDdos();
      return !!r.ok;
    } catch (err) { toast(safeErr(err, 'Lỗi gỡ ban IP'), 'err'); return false; }
  }

  async function addDdosWhitelist(ip) {
    try {
      var r = await apiPost('ddos_whitelist_add', { ip: ip });
      toast(r.message || 'Đã thêm Whitelist', r.ok ? 'ok' : 'err');
      if (r.ok) document.getElementById('ddosWlInput').value = '';
      loadDdos();
    } catch (err) { toast(safeErr(err, 'Lỗi thêm Whitelist'), 'err'); }
  }

  async function removeDdosWhitelist(ip) {
    try {
      var r = await apiPost('ddos_whitelist_remove', { ip: ip });
      toast(r.message || 'Đã xóa Whitelist', r.ok ? 'ok' : 'err');
      loadDdos();
    } catch (err) { toast(safeErr(err, 'Lỗi xóa Whitelist'), 'err'); }
  }

  async function loadDdos() {
    ensureDdosShell();
    try {
      var data = await apiGet('ddos_status');
      if (!data.ok) {
        toast(data.message || 'Không tải được trạng thái Anti-DDoS', 'err');
        return;
      }
      ddosState.data = data;
      var g = data.game || {};
      var gc = g.config || {};
      var gs = g.stats || {};
      var w = data.web || {};
      var ws = w.stats || {};

      var notice = document.getElementById('ddosNotice');
      if (!g.online) {
        notice.innerHTML = offlineBannerHtml('Java Game Bridge đang Offline', 'Lớp Web L7 Shield vẫn đang hoạt động. Bật Game Server (đã rebuild jar mới) để điều khiển lớp bảo vệ cổng 14445.');
      } else if (g.bridge_notice) {
        notice.innerHTML = offlineBannerHtml('Game Server cần cập nhật jar mới', g.bridge_notice);
      } else {
        notice.innerHTML = '';
      }

      document.getElementById('ddosMyIp').textContent = data.admin_ip || '-';
      document.getElementById('ddosKpiActive').textContent = fmt(gs.active_connections || 0);
      document.getElementById('ddosKpiUnique').textContent = fmt(gs.unique_ips || 0) + ' IP duy nhất';
      var gBlocked = (gs.blocked_connects || 0) + (gs.blocked_packets || 0) + (gs.malformed_packets || 0);
      document.getElementById('ddosKpiGameBlocked').textContent = fmt(gBlocked);
      document.getElementById('ddosKpiGameSub').textContent = fmt(gs.blocked_connects || 0) + ' conn · ' + fmt(gs.blocked_packets || 0) + ' pkt · ' + fmt(gs.malformed_packets || 0) + ' rác';
      document.getElementById('ddosKpiWebBlocked').textContent = fmt((ws.blocked_429 || 0) + (ws.blocked_ban || 0));
      document.getElementById('ddosKpiWebSub').textContent = fmt(ws.blocked_429 || 0) + ' auto-429 · ' + fmt(ws.blocked_ban || 0) + ' từ ban';
      document.getElementById('ddosKpiBans').textContent = fmt((gs.active_bans_count || 0) + (ws.active_bans_count || 0));

      var mergedWl = [];
      (w.whitelist || []).concat(g.whitelist || []).forEach(function (ip) {
        if (mergedWl.indexOf(ip) === -1) mergedWl.push(ip);
      });
      mergedWl.sort();
      document.getElementById('ddosKpiWl').textContent = fmt(mergedWl.length) + ' IP Whitelist';

      // Populate config inputs
      document.getElementById('ddosGameEnabled').checked = !!gc.enabled;
      document.getElementById('ddosOsFw').checked = !!gc.os_firewall_block;
      document.getElementById('ddosMaxPerIp').value = gc.max_per_ip != null ? gc.max_per_ip : 3;
      document.getElementById('ddosMaxGlobal').value = gc.max_global_connections != null ? gc.max_global_connections : 1500;
      document.getElementById('ddosConnWin').value = gc.connect_window_sec != null ? gc.connect_window_sec : 10;
      document.getElementById('ddosMaxConnWin').value = gc.max_connects_per_window != null ? gc.max_connects_per_window : 12;
      document.getElementById('ddosMaxPkt').value = gc.max_packets_per_sec != null ? gc.max_packets_per_sec : 250;
      document.getElementById('ddosMaxBytes').value = gc.max_packet_bytes != null ? gc.max_packet_bytes : 16384;
      document.getElementById('ddosHandshake').value = gc.handshake_timeout_ms != null ? gc.handshake_timeout_ms : 15000;
      document.getElementById('ddosAutoBanMin').value = gc.auto_ban_minutes != null ? gc.auto_ban_minutes : 10;

      document.getElementById('ddosWebEnabled').checked = !!w.enabled;
      document.getElementById('ddosWebGet10').value = w.get_limit_10s != null ? w.get_limit_10s : 60;
      document.getElementById('ddosWebPost60').value = w.post_limit_60s != null ? w.post_limit_60s : 15;
      document.getElementById('ddosWebBanSec').value = w.ban_seconds != null ? w.ban_seconds : 120;

      // Render Whitelist pills
      var wlEl = document.getElementById('ddosWlList');
      wlEl.innerHTML = mergedWl.map(function (ip) {
        var isLocal = (ip === '127.0.0.1' || ip === '::1' || ip === '0:0:0:0:0:0:0:1');
        return '<span class="badge" style="display:inline-flex;align-items:center;gap:6px;">'
          + '<span class="num">' + esc(ip) + '</span>'
          + (isLocal ? '' : '<button type="button" class="btn btn-sm" data-wl-del="' + esc(ip) + '" style="padding:0 5px;line-height:1.2;">×</button>')
          + '</span>';
      }).join('');
      wlEl.querySelectorAll('[data-wl-del]').forEach(function (btn) {
        btn.addEventListener('click', function () { removeDdosWhitelist(btn.dataset.wlDel); });
      });

      // Render bans table
      var allBans = [];
      (g.bans || []).forEach(function (b) { allBans.push({ scope: 'game', label: 'Game', data: b }); });
      (w.bans || []).forEach(function (b) { allBans.push({ scope: 'web', label: 'Web', data: b }); });
      var bansBody = document.getElementById('ddosBansBody');
      if (!allBans.length) {
        bansBody.innerHTML = '<tr><td colspan="5" class="empty-row">Chưa có IP nào đang bị ban.</td></tr>';
      } else {
        bansBody.innerHTML = allBans.map(function (row) {
          var b = row.data;
          return '<tr>'
            + '<td><span class="badge">' + esc(row.label) + '</span></td>'
            + '<td class="num"><strong>' + esc(b.ip) + '</strong></td>'
            + '<td>' + esc(b.reason || '-') + '</td>'
            + '<td class="num">' + esc(b.expires_at || '-') + '</td>'
            + '<td style="white-space:nowrap;display:flex;gap:6px;flex-wrap:wrap;">'
            + '<button type="button" class="btn btn-danger btn-sm" data-unban-ip="' + esc(b.ip) + '" data-unban-scope="' + esc(row.scope) + '">Xóa / Gỡ ban</button>'
            + '<button type="button" class="btn btn-ok btn-sm" data-unban-wl-ip="' + esc(b.ip) + '">Gỡ &amp; +WL</button>'
            + '</td>'
            + '</tr>';
        }).join('');
        bansBody.querySelectorAll('[data-unban-ip]').forEach(function (btn) {
          btn.addEventListener('click', function () { unbanDdosIp(btn.dataset.unbanIp, btn.dataset.unbanScope); });
        });
        bansBody.querySelectorAll('[data-unban-wl-ip]').forEach(function (btn) {
          btn.addEventListener('click', async function () {
            var ip = btn.dataset.unbanWlIp;
            await unbanDdosIp(ip, 'both');
            await addDdosWhitelist(ip);
          });
        });
      }

      // Render Top IPs
      var topBody = document.getElementById('ddosTopIpsBody');
      var topIps = g.top_ips || [];
      if (!topIps.length) {
        topBody.innerHTML = '<tr><td colspan="3" class="empty-row">Chưa có kết nối Game nào.</td></tr>';
      } else {
        topBody.innerHTML = topIps.map(function (r) {
          return '<tr>'
            + '<td class="num">' + esc(r.ip) + (r.whitelisted ? ' <span class="badge">WL</span>' : '') + '</td>'
            + '<td class="col-num num">' + fmt(r.connections || 0) + '</td>'
            + '<td style="white-space:nowrap;">'
            + (r.whitelisted ? '' : '<button type="button" class="btn btn-danger btn-sm" data-top-ban="' + esc(r.ip) + '">Ban</button> ')
            + (r.whitelisted ? '' : '<button type="button" class="btn btn-sm" data-top-wl="' + esc(r.ip) + '">+WL</button>')
            + '</td></tr>';
        }).join('');
        topBody.querySelectorAll('[data-top-ban]').forEach(function (btn) {
          btn.addEventListener('click', function () { banDdosIp(btn.dataset.topBan, 'Ban từ Top IPs'); });
        });
        topBody.querySelectorAll('[data-top-wl]').forEach(function (btn) {
          btn.addEventListener('click', function () { addDdosWhitelist(btn.dataset.topWl); });
        });
      }

      // Render events
      var evs = [];
      (g.recent_events || []).forEach(function (e) { evs.push({ src: 'GAME', time: e.time, type: e.type, ip: e.ip, detail: e.detail }); });
      (w.recent_events || []).forEach(function (e) { evs.push({ src: 'WEB', time: e.time, type: e.type, ip: e.ip, detail: e.detail }); });
      evs.sort(function (a, b) { return String(b.time || '').localeCompare(String(a.time || '')); });
      var evBox = document.getElementById('ddosEventsList');
      if (!evs.length) {
        evBox.innerHTML = '<div class="empty-row">Chưa có sự kiện chặn nào.</div>';
      } else {
        evBox.innerHTML = evs.slice(0, 60).map(function (e) {
          return '<div class="log-item">'
            + '<div class="log-meta"><span class="badge">' + esc(e.src) + ' · ' + esc(e.type) + '</span> <span class="num">' + esc(e.ip) + '</span> · ' + esc(e.time) + '</div>'
            + '<div class="log-msg">' + esc(e.detail) + '</div>'
            + '</div>';
        }).join('');
      }
    } catch (err) {
      toast(safeErr(err, 'Lỗi tải trạng thái Anti-DDoS'), 'err');
    }
  }

  CORE.registerViewLoader('ddos', loadDdos);
})();
