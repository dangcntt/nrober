(function () {
  'use strict';

  var CFG = window.NRO_ADMIN || { csrf: '', adminId: 0, adminUser: 'Admin' };
  var VIEW_TITLES = {
    overview: 'Tổng Quan Server',
    bosses: 'Quản Lý Boss & Kéo Map',
    bots: 'Bot Ảo Live',
    ops: 'Vận Hành Server, Tỉ Giá & Bài Viết',
    ddos: 'Chống DDoS & IP Shield',
    bi: 'BI & Telemetry',
    events: 'Sự Kiện & Danh Hiệu',
    push: 'Push Đồ Live',
    players: 'Nhân Vật & Túi Đồ',
    accounts: 'Tài Khoản & Quyền Admin',
    clans: 'Quản Lý Bang Hội',
    market: 'Chợ Ký Gửi & Nhật Ký Giao Dịch',
    scan: 'Quét & Thu Hồi Đồ Toàn Server',
    giftcodes: 'Quản Lý Giftcode',
    shops: 'Cửa Hàng NPC Shop',
    maps: 'Dữ Liệu Bản Đồ (Map)',
    npcs: 'Vị Trí NPC & Chỉnh Nóng Tọa Độ',
    items: 'Vật Phẩm, Part & Head Avatar',
    radars: 'Thẻ Sưu Tầm Radar',
    logs: 'Nhật Ký Hoạt Động Admin'
  };

  var viewLoaders = {};

  function registerViewLoader(view, fn) {
    if (view && typeof fn === 'function') {
      viewLoaders[String(view)] = fn;
    }
  }

  function openModal(title, html, maxWidth) {
    var bd = document.getElementById('dynModal');
    var box = document.getElementById('dynModalBox');
    var titleEl = document.getElementById('dynModalTitle');
    var bodyEl = document.getElementById('dynModalBody');
    if (!bd || !box || !titleEl || !bodyEl) return null;
    titleEl.textContent = title == null ? '' : String(title);
    bodyEl.innerHTML = html == null ? '' : String(html);
    if (maxWidth) {
      box.style.maxWidth = typeof maxWidth === 'number' ? (maxWidth + 'px') : String(maxWidth);
    } else {
      box.style.maxWidth = '780px';
    }
    bd.classList.add('is-open');
    return bodyEl;
  }

  function closeModal() {
    var bd = document.getElementById('dynModal');
    if (bd) bd.classList.remove('is-open');
  }

  var state = {
    view: 'overview',
    selectedPlayer: null,
    selectedItem: null,
    selectedItemDefaults: [],
    selectedItemSource: '',
    itemInfoSeq: 0,
    gcInfoSeq: 0,
    options: [],
    pushDraftOpt: null,
    pushHistory: [],
    giftcodes: [],
    gcSelectedItem: null,
    gcSelectedItemDefaults: [],
    gcOptions: [],
    gcDraftOpt: null,
    gcEditingIndex: -1,
    gcPreviewItems: [],
    onlinePlayers: [],
    ovBridgeOnline: false,
    ovRefreshTimer: null,
    bossesData: { bridge_online: false, stats: { total: 0, alive_on_map: 0, resting: 0, ratio_reward: 10 }, spawnable: [], rows: [] },
    pullTargetBoss: null,
    eventsTab: 'server-events',
    eventsConfig: { definitions: [], events: {}, path: '', updated_at: '', bridge_synced: false },
    badges: [],
    badgeOptions: [],
    badgeDraftOpt: null,
    badgeSelectedItem: null
  };

  function esc(s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c];
    });
  }

  function fmt(n) { return Number(n || 0).toLocaleString('vi-VN'); }

  function iconHtml(iconId, itemId, sizeClass) {
    var src = (iconId && Number(iconId) > 0)
      ? 'icon.php?id=' + Number(iconId)
      : 'icon.php?item_id=' + Number(itemId || 0);
    return '<img class="item-icon ' + (sizeClass || '') + '" src="' + src + '" alt="" loading="lazy">';
  }

  function headIconHtml(headId, sizeClass) {
    if (headId == null || headId === '' || Number(headId) < 0) return '';
    return '<img class="item-icon ' + (sizeClass || '') + '" src="icon.php?head=' + Number(headId) + '" alt="" loading="lazy">';
  }

  function npcIconHtml(npcId, avatarId, headId, sizeClass) {
    var src = '';
    if (avatarId != null && Number(avatarId) > 0) {
      src = 'icon.php?id=' + Number(avatarId);
    } else if (npcId != null && Number(npcId) >= 0) {
      src = 'icon.php?npc=' + Number(npcId);
    } else if (headId != null && Number(headId) >= 0) {
      src = 'icon.php?head=' + Number(headId);
    } else {
      return '';
    }
    return '<img class="item-icon ' + (sizeClass || '') + '" src="' + src + '" alt="" loading="lazy">';
  }

  function flagIconHtml(flagId, flagIconId, sizeClass) {
    var src = '';
    if (flagIconId != null && Number(flagIconId) > 0) {
      src = 'icon.php?id=' + Number(flagIconId);
    } else if (flagId != null && Number(flagId) >= 0) {
      src = 'icon.php?flag=' + Number(flagId);
    } else {
      return '';
    }
    return '<img class="item-icon ' + (sizeClass || '') + '" src="' + src + '" alt="" loading="lazy">';
  }

  function partIconHtml(partId, sizeClass) {
    if (partId == null || partId === '' || Number(partId) < 0) return '';
    return '<img class="item-icon ' + (sizeClass || '') + '" src="icon.php?part=' + Number(partId) + '" alt="" loading="lazy">';
  }

  function optionLabel(tpl, param) {
    return String(tpl || 'Option').replace(/#/g, String(param));
  }

  function planetLabel(g) {
    if (g === 1) return '<span class="badge badge-ok">Namếc</span>';
    if (g === 2) return '<span class="badge badge-err">Xayda</span>';
    return '<span class="badge badge-info">Trái Đất</span>';
  }

  function toast(msg, type) {
    var stack = document.getElementById('toastStack');
    var el = document.createElement('div');
    el.className = 'toast ' + (type === 'err' ? 'is-err' : 'is-ok');
    el.textContent = msg;
    stack.appendChild(el);
    setTimeout(function () { el.remove(); }, 4400);
  }

  async function parseApiResponse(res) {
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
    if (data && typeof data === 'object' && !('ok' in data) && typeof data.status === 'string') {
      data.ok = data.status.toLowerCase() === 'success';
    }
    return data;
  }

  async function apiGet(action, params) {
    var qs = new URLSearchParams(Object.assign({ action: action }, params || {}));
    var res = await fetch('api.php?' + qs.toString(), { credentials: 'same-origin' });
    return parseApiResponse(res);
  }

  async function apiPost(action, body) {
    var res = await fetch('api.php?action=' + encodeURIComponent(action), {
      method: 'POST',
      credentials: 'same-origin',
      headers: {
        'Content-Type': 'application/json',
        'X-CSRF-Token': CFG.csrf
      },
      body: JSON.stringify(Object.assign({ action: action }, body || {}))
    });
    return parseApiResponse(res);
  }

  function debounce(fn, ms) {
    var t;
    return function () {
      var args = arguments;
      clearTimeout(t);
      t = setTimeout(function () { fn.apply(null, args); }, ms);
    };
  }

  function dbDateToInput(dbStr) {
    var s = String(dbStr || '').trim().replace(' ', 'T');
    if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(s)) return s + ':00';
    if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}/.test(s)) return s.slice(0, 19);
    if (/^\d{4}-\d{2}-\d{2}$/.test(s)) return s + 'T23:59:59';
    return '2037-12-31T17:00:00';
  }

  function inputToDbDate(inpVal) {
    var s = String(inpVal || '').trim().replace('T', ' ');
    if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$/.test(s)) return s + ':00';
    if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}/.test(s)) return s.slice(0, 19);
    return s;
  }

  function formatLocalDatetimeInput(d) {
    function pad(x) { return String(x).padStart(2, '0'); }
    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
      + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
  }

  // Navigation
  function switchView(view) {
    state.view = view;
    document.querySelectorAll('.nav-btn').forEach(function (b) {
      b.classList.toggle('is-active', b.dataset.view === view);
    });
    document.querySelectorAll('.view-panel').forEach(function (p) {
      p.classList.toggle('is-active', p.id === 'view-' + view);
    });
    document.getElementById('topbarTitle').textContent = VIEW_TITLES[view] || view;
    if (view !== 'overview' && state.ovRefreshTimer) {
      clearInterval(state.ovRefreshTimer);
      state.ovRefreshTimer = null;
    }
    if (view === 'overview') loadOverview();
    if (view === 'bosses') loadBosses();
    if (view === 'events') {
      if (state.eventsTab === 'badges') loadBadges();
      else if (state.eventsTab === 'list') {
        if (typeof viewLoaders['events:list'] === 'function') viewLoaders['events:list']();
      } else loadEvents();
    }
    if (view === 'push') renderPushPreview();
    if (view === 'players') loadPlayers();
    if (view === 'accounts') loadAccounts();
    if (view === 'giftcodes') { loadGiftcodes(); resolveGiftcodeJson(true); }
    if (view === 'logs') loadLogs();
    if (typeof viewLoaders[view] === 'function') {
      viewLoaders[view]();
    }
  }

  document.querySelectorAll('.nav-btn').forEach(function (b) {
    b.addEventListener('click', function () { switchView(b.dataset.view); });
  });
  document.querySelectorAll('[data-jump-view]').forEach(function (b) {
    b.addEventListener('click', function () { switchView(b.dataset.jumpView); });
  });
  document.getElementById('btnRefreshAll').addEventListener('click', function () { switchView(state.view); });

  function updateBridgeUi(bridge, server) {
    var pill = document.getElementById('bridgePill');
    var txt = document.getElementById('bridgePillText');
    var pushBadge = document.getElementById('pushModeBadge');
    var meta = document.getElementById('liveServerMeta');
    if (bridge && bridge.online) {
      pill.className = 'bridge-pill is-online';
      txt.textContent = 'Live Bridge Online' + (server ? ' · ' + (server.online_players || 0) + ' online' : '');
      if (pushBadge) { pushBadge.className = 'badge badge-ok'; pushBadge.textContent = 'Live RAM sẵn sàng'; }
      if (meta && server) {
        meta.className = 'badge badge-ok';
        meta.textContent = 'RAM ' + (server.ram_used_mb || 0) + '/' + (server.ram_max_mb || 0) + 'MB · ' + (server.uptime || '');
      }
    } else {
      pill.className = 'bridge-pill is-offline';
      txt.textContent = 'DB Mode (Bridge Offline)';
      if (pushBadge) { pushBadge.className = 'badge badge-warn'; pushBadge.textContent = 'Ghi DB trực tiếp'; }
      if (meta) { meta.className = 'badge badge-warn'; meta.textContent = 'Java Server chưa bật Bridge'; }
    }
  }

  // 1. OVERVIEW: SERVER & ONLINE ACCOUNTS
  function scheduleOverviewAutoRefresh() {
    if (state.ovRefreshTimer) {
      clearInterval(state.ovRefreshTimer);
      state.ovRefreshTimer = null;
    }
    var cb = document.getElementById('ovAutoRefreshToggle');
    if (state.view !== 'overview' || (cb && !cb.checked)) return;
    state.ovRefreshTimer = setInterval(function () {
      if (state.view === 'overview' && !document.hidden && !state.ovRefreshing && (!cb || cb.checked)) {
        loadOverview(true);
      }
    }, 3000);
  }

  function renderOverviewServerInfo(data) {
    var box = document.getElementById('ovServerInfo');
    var badge = document.getElementById('ovSrvStatusBadge');
    if (!box) return;

    var bridgeOn = Boolean(data.bridge && data.bridge.online);
    var srv = data.server || null;
    var s = data.stats || {};
    var r = data.rates || {};

    if (badge) {
      if (bridgeOn && srv && srv.online !== false) {
        badge.className = 'badge badge-ok';
        badge.textContent = 'ONLINE · ' + (srv.latency_ms != null ? srv.latency_ms + 'ms' : 'OK');
      } else if (bridgeOn) {
        badge.className = 'badge badge-warn';
        badge.textContent = 'Bridge Online · TCP chờ';
      } else {
        badge.className = 'badge badge-warn';
        badge.textContent = 'Offline (DB Mode)';
      }
    }

    var cpu = (srv && srv.cpu_percent != null) ? Math.max(0, Math.min(100, Number(srv.cpu_percent))) : 0;
    var ramUsed = (srv && srv.ram_used_mb != null) ? Number(srv.ram_used_mb) : 0;
    var ramMax = (srv && srv.ram_max_mb != null) ? Number(srv.ram_max_mb) : 0;
    var ramPct = ramMax > 0 ? Math.max(0, Math.min(100, Math.round((ramUsed / ramMax) * 100))) : 0;
    var cpuCls = cpu >= 85 ? 'is-err' : (cpu >= 65 ? 'is-warn' : 'is-ok');
    var ramCls = ramPct >= 85 ? 'is-err' : (ramPct >= 70 ? 'is-warn' : 'is-ok');

    var metersHtml = '<div class="srv-meter-grid">'
      + '<div class="srv-meter-card">'
      + '<div class="srv-meter-head"><span>CPU Process</span><strong class="num">' + (srv ? cpu.toFixed(1) + '%' : '—') + '</strong></div>'
      + '<div class="srv-meter-bar"><div class="srv-meter-fill ' + cpuCls + '" style="width:' + (srv ? cpu : 0) + '%;"></div></div>'
      + '</div>'
      + '<div class="srv-meter-card">'
      + '<div class="srv-meter-head"><span>RAM JVM</span><strong class="num">' + (srv ? fmt(ramUsed) + ' / ' + fmt(ramMax) + ' MB (' + ramPct + '%)' : '—') + '</strong></div>'
      + '<div class="srv-meter-bar"><div class="srv-meter-fill ' + ramCls + '" style="width:' + (srv ? ramPct : 0) + '%;"></div></div>'
      + '</div>'
      + '</div>';

    var kvItems = [
      { k: 'Cổng Game', v: srv ? ((srv.host || '127.0.0.1') + ':' + (srv.port || 14445)) : 'Bridge offline' },
      { k: 'Uptime', v: (srv && srv.uptime) ? srv.uptime : '—' },
      { k: 'Khởi chạy lúc', v: (srv && srv.time_start) ? srv.time_start : '—' },
      { k: 'Giờ Server (PHP)', v: data.db_time || '—' },
      { k: 'Sessions / Threads', v: srv ? (fmt(srv.sessions || 0) + ' / ' + fmt(srv.threads || 0)) : '—' },
      { k: 'EXP / Max Player', v: 'x' + (r.rate_exp || 1) + ' / ' + fmt(r.max_player || 0) },
      { k: 'Max / IP · Chờ Login', v: fmt(r.max_per_ip || 0) + ' acc · ' + fmt(r.wait_login_sec || 0) + 's' },
      { k: 'Test Mode', v: r.test_mode ? 'ĐANG BẬT' : 'Tắt' },
      { k: 'Bang hội / Giftcode', v: fmt(s.clans || 0) + ' / ' + fmt(s.giftcodes || 0) },
      { k: 'Tổng Vật Phẩm (DB)', v: fmt(s.items || 0) }
    ];

    var kvHtml = '<div class="srv-kv-grid">'
      + kvItems.map(function (it) {
          return '<div class="srv-kv-item"><span class="srv-kv-k">' + esc(it.k) + '</span><strong class="srv-kv-v num">' + esc(it.v) + '</strong></div>';
        }).join('')
      + '</div>';

    box.innerHTML = metersHtml + kvHtml;
  }

  function renderOverviewOnline() {
    var tb = document.getElementById('ovOnlineList');
    var countBadge = document.getElementById('ovOnlineCountBadge');
    var banner = document.getElementById('ovOnlineOfflineBanner');
    if (!tb) return;

    var list = Array.isArray(state.onlinePlayers) ? state.onlinePlayers : [];
    var qEl = document.getElementById('ovOnlineSearch');
    var q = qEl ? (qEl.value || '').trim().toLowerCase() : '';

    if (banner) {
      banner.style.display = state.ovBridgeOnline ? 'none' : 'block';
    }
    if (countBadge) {
      if (!state.ovBridgeOnline) {
        countBadge.className = 'badge badge-warn num';
        countBadge.textContent = 'Bridge Offline';
      } else {
        countBadge.className = list.length ? 'badge badge-ok num' : 'badge badge-muted num';
        countBadge.textContent = fmt(list.length) + ' đang online';
      }
    }

    if (!state.ovBridgeOnline) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Java Live Bridge chưa bật — chưa thể đọc danh sách online realtime.</td></tr>';
      return;
    }

    var filtered = list.filter(function (op) {
      if (!q) return true;
      var hay = [op.name, op.id, op.username, op.account_id, op.map_name, op.ip_address].join(' ').toLowerCase();
      return hay.indexOf(q) !== -1;
    });

    if (!filtered.length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">' + (list.length ? 'Không có tài khoản online nào khớp bộ lọc.' : 'Hiện chưa có người chơi nào đang online.') + '</td></tr>';
      return;
    }

    tb.innerHTML = filtered.map(function (op) {
      var mapText = op.map_name ? esc(op.map_name) : ('Map ' + (op.map_id != null ? op.map_id : '?'));
      var accHtml = op.username
        ? ('<div><strong>' + esc(op.username) + '</strong>'
          + (Number(op.is_admin) === 1 ? ' <span class="badge badge-warn" style="font-size:10px;padding:1px 6px;">ADMIN</span>' : '')
          + '</div><div style="font-size:11.5px;color:var(--ink-muted);">TK #' + (op.account_id || 0)
          + (Number(op.active) === 1 ? ' · Đã mở TV' : '') + '</div>')
        : '<span style="color:var(--ink-muted);">—</span>';
      var balHtml = (op.vnd != null || op.tongnap != null)
        ? ('<div><strong>' + fmt(op.vnd || 0) + 'đ</strong></div><div style="font-size:11.5px;color:var(--ink-muted);">Nạp: ' + fmt(op.tongnap || 0) + 'đ</div>')
        : '<span style="color:var(--ink-muted);">—</span>';
      var ipText = op.ip_address ? esc(op.ip_address) : '—';
      return '<tr>'
        + '<td><span class="entity-cell">' + headIconHtml(op.head, 'item-icon-sm')
        + '<div><div><strong>' + esc(op.name) + '</strong> <span class="num" style="color:var(--ink-muted);font-size:11.5px;">#' + op.id + '</span></div>'
        + '<div>' + planetLabel(Number(op.gender || 0)) + '</div></div></span></td>'
        + '<td>' + accHtml + '</td>'
        + '<td class="col-num"><strong>' + (op.power != null ? fmt(op.power) : '—') + '</strong></td>'
        + '<td><div><strong>' + mapText + '</strong></div><div style="font-size:11.5px;color:var(--ink-muted);">Khu ' + (op.zone_id != null ? op.zone_id : 0) + '</div></td>'
        + '<td class="col-num">' + balHtml + '</td>'
        + '<td class="num" style="font-size:12.5px;">' + ipText + '</td>'
        + '<td class="col-num"><button type="button" class="btn btn-sm" data-ov-view-player="' + esc(op.name || '') + '">Xem NV</button></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-ov-view-player]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var inp = document.getElementById('playerSearchInput');
        if (inp) inp.value = btn.dataset.ovViewPlayer || '';
        switchView('players');
      });
    });
  }

  async function loadOverview(silent) {
    if (silent && state.ovRefreshing) return;
    state.ovRefreshing = true;
    var data;
    try {
      data = await apiGet('overview');
    } finally {
      state.ovRefreshing = false;
    }
    if (!data || !data.ok) {
      if (!silent) toast((data && data.message) || 'Lỗi tải tổng quan', 'err');
      return;
    }
    updateBridgeUi(data.bridge, data.server);
    var s = data.stats || {};
    var srv = data.server || null;
    var rObj = data.rates || {};
    var onlineCount = srv ? Number(srv.online_players || 0) : 0;
    var sessionsCount = srv ? Number(srv.sessions || 0) : 0;
    var ramUsed = srv ? Number(srv.ram_used_mb || 0) : 0;
    var ramMax = srv ? Number(srv.ram_max_mb || 0) : 0;
    var cpuPct = srv && srv.cpu_percent != null ? Number(srv.cpu_percent).toFixed(1) + '%' : '—';

    document.getElementById('statsGrid').innerHTML = [
      { label: 'Đang Online (Sessions)', val: srv ? (fmt(onlineCount) + ' / ' + fmt(sessionsCount)) : 'Offline', cls: srv && onlineCount > 0 ? 'is-ok' : '' },
      { label: 'RAM JVM · CPU', val: srv ? (fmt(ramUsed) + '/' + fmt(ramMax) + ' MB · ' + cpuPct) : '—', cls: '' },
      { label: 'Tài khoản / Nhân vật', val: fmt(s.accounts) + ' / ' + fmt(s.players), cls: '' },
      { label: 'Tổng nạp · Admin/Khóa', val: fmt(s.total_nap) + 'đ · ' + (s.admins || 0) + '/' + (s.banned || 0), cls: 'is-accent' }
    ].map(function (c) {
      return '<div class="stat-card"><div class="stat-label">' + esc(c.label) + '</div><div class="stat-value ' + c.cls + '">' + esc(c.val) + '</div></div>';
    }).join('');

    var ovExp = Math.max(1, Math.min(127, Number(rObj.rate_exp || 1)));
    var ovExpInp = document.getElementById('ovRateExp');
    var ovExpBadge = document.getElementById('ovExpBadge');
    if (ovExpInp) ovExpInp.value = String(ovExp);
    if (ovExpBadge) ovExpBadge.textContent = 'EXP x' + ovExp;

    state.ovBridgeOnline = Boolean(data.bridge && data.bridge.online);
    state.onlinePlayers = (srv && Array.isArray(srv.online_list)) ? srv.online_list : [];

    renderOverviewServerInfo(data);
    renderOverviewOnline();
    scheduleOverviewAutoRefresh();
  }

  var ovOnlineSearchEl = document.getElementById('ovOnlineSearch');
  if (ovOnlineSearchEl) ovOnlineSearchEl.addEventListener('input', debounce(renderOverviewOnline, 120));
  var ovAutoRefreshEl = document.getElementById('ovAutoRefreshToggle');
  if (ovAutoRefreshEl) ovAutoRefreshEl.addEventListener('change', scheduleOverviewAutoRefresh);
  document.addEventListener('visibilitychange', function () {
    if (!document.hidden && state.view === 'overview' && (!ovAutoRefreshEl || ovAutoRefreshEl.checked)) {
      loadOverview(true);
    }
  });

  function formatBossStatusBadge(b) {
    if (b.is_on_map) {
      return '<span class="badge badge-ok">ALIVE</span>';
    }
    var sec = Number(b.rest_left_sec || 0);
    if (sec > 0) {
      return '<span class="badge badge-warn">REST ' + sec + 's</span>';
    }
    return '<span class="badge badge-muted">' + esc(b.status || 'REST') + '</span>';
  }

  function formatBossHpCell(b) {
    var hp = Number(b.hp || 0);
    var hpMax = Number(b.hp_max || 0);
    var pct = hpMax > 0 ? Math.max(0, Math.min(100, Math.round((hp / hpMax) * 100))) : 0;
    var fillCls = pct <= 20 ? 'is-low' : (pct <= 50 ? 'is-mid' : '');
    return '<div class="hp-cell">'
      + '<div class="hp-nums"><span>' + fmt(hp) + ' / ' + fmt(hpMax) + '</span><small>' + pct + '%</small></div>'
      + '<div class="hp-bar"><div class="hp-bar-fill ' + fillCls + '" style="width:' + pct + '%;"></div></div>'
      + '</div>';
  }

  function formatBossNameCell(b) {
    var lv = Number(b.level || 1);
    var maxLv = Number(b.max_level || 1);
    var lvText = maxLv > 1 ? ('Lv ' + lv + '/' + maxLv) : ('Lv ' + lv);
    return '<div class="entity-cell">'
      + headIconHtml(b.head, '')
      + '<div><div class="boss-name-main"><span>' + esc(b.name || ('Boss #' + b.boss_id)) + '</span>'
      + '<span class="boss-lv-pill">' + lvText + '</span></div>'
      + (b.boss_id != null ? '<div class="boss-sub-meta">ID #' + b.boss_id + '</div>' : '')
      + '</div></div>';
  }

  function formatBossLocationCell(b) {
    if (b.is_on_map && Number(b.map_id) >= 0) {
      var extra = 'Khu ' + (b.zone_id != null ? b.zone_id : 0);
      if (b.x != null && b.y != null) extra += ' · (' + b.x + ', ' + b.y + ')';
      if (Number(b.players_in_zone || 0) > 0) extra += ' · ' + b.players_in_zone + ' người';
      return '<div><strong>' + esc(b.map_name || ('Map #' + b.map_id)) + '</strong> <span class="num" style="color:var(--ink-muted);font-size:11.5px;">#' + b.map_id + '</span></div>'
        + '<div class="boss-sub-meta">' + esc(extra) + '</div>';
    }
    return '<div style="color:var(--ink-muted);">' + esc(b.map_name || 'Chưa xuất hiện') + '</div>'
      + (b.default_maps ? '<div class="boss-sub-meta">Map: ' + esc(b.default_maps) + '</div>' : '');
  }

  // (Overview boss/events widgets removed — full views stay on dedicated sidebar tabs)

  // 1B. BOSSES & PULL MAP
  async function loadBosses() {
    var q = (document.getElementById('bossSearchInput').value || '').trim();
    var stFilter = document.getElementById('bossStateFilter').value || 'all';
    var data = await apiGet('bosses_list', { q: q, state: stFilter });
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách Boss', 'err');
      return;
    }
    var st = data.stats || { total: 0, alive_on_map: 0, resting: 0, ratio_reward: 10 };
    var rows = Array.isArray(data.rows) ? data.rows : [];
    var spawnable = Array.isArray(data.spawnable) ? data.spawnable : [];
    state.bossesData = {
      bridge_online: Boolean(data.bridge_online),
      stats: st,
      spawnable: spawnable,
      rows: rows
    };
    if (Array.isArray(data.online_players)) {
      state.onlinePlayers = data.online_players;
    }

    document.getElementById('bossStatsGrid').innerHTML = [
      { label: 'Tổng Boss', val: fmt(st.total), cls: '' },
      { label: 'Đang trên Map', val: fmt(st.alive_on_map), cls: 'is-ok' },
      { label: 'Đang nghỉ', val: fmt(st.resting), cls: 'is-accent' },
      { label: 'Tỉ lệ Drop%', val: fmt(st.ratio_reward != null ? st.ratio_reward : 10) + '%', cls: '' }
    ].map(function (c) {
      return '<div class="stat-card"><div class="stat-label">' + esc(c.label) + '</div><div class="stat-value ' + c.cls + '">' + esc(c.val) + '</div></div>';
    }).join('');

    var ratioInp = document.getElementById('bossRatioInput');
    if (ratioInp && st.ratio_reward != null) {
      ratioInp.value = String(st.ratio_reward);
    }

    var banner = document.getElementById('bossOfflineBanner');
    if (banner) {
      banner.style.display = data.bridge_online ? 'none' : 'flex';
      if (!data.bridge_online && data.message) {
        var span = banner.querySelector('span');
        if (span) span.textContent = data.message;
      }
    }

    var spawnSel = document.getElementById('spawnBossSelect');
    if (spawnSel) {
      if (spawnable.length) {
        spawnSel.innerHTML = spawnable.map(function (s) {
          return '<option value="' + s.boss_id + '">' + esc(s.label) + ' (ID: ' + s.boss_id + ')</option>';
        }).join('');
      } else {
        spawnSel.innerHTML = '<option value="">-- Live Bridge chưa bật (không có danh mục) --</option>';
      }
    }

    var tb = document.getElementById('bossesTableBody');
    if (!data.bridge_online) {
      tb.innerHTML = '<tr><td colspan="8" class="empty-row">Java Live Bridge đang tắt — hãy khởi động Server Java có Live Bridge để quản lý Boss trực tiếp.</td></tr>';
      return;
    }
    if (!rows.length) {
      tb.innerHTML = '<tr><td colspan="8" class="empty-row">Không tìm thấy Boss nào phù hợp bộ lọc.</td></tr>';
      return;
    }

    tb.innerHTML = rows.map(function (b) {
      var offDis = b.is_on_map ? '' : ' disabled';
      return '<tr>'
        + '<td>' + formatBossNameCell(b) + '</td>'
        + '<td><span class="badge badge-muted">' + esc(b.group || '—') + '</span></td>'
        + '<td>' + formatBossStatusBadge(b) + '</td>'
        + '<td>' + formatBossHpCell(b) + '</td>'
        + '<td class="col-num">' + fmt(b.dame) + '</td>'
        + '<td>' + formatBossLocationCell(b) + '</td>'
        + '<td>' + (b.target_name ? '<strong>' + esc(b.target_name) + '</strong>' : '<span style="color:var(--ink-muted);">—</span>') + '</td>'
        + '<td><div class="boss-actions">'
          + '<button type="button" class="btn btn-sm btn-primary" data-boss-pull="' + b.uid + '"' + offDis + '>Kéo Player</button>'
          + '<button type="button" class="btn btn-sm btn-ok" data-boss-cmd="respawn" data-boss-uid="' + b.uid + '">Hồi sinh</button>'
          + '<button type="button" class="btn btn-sm" data-boss-cmd="heal" data-boss-uid="' + b.uid + '"' + offDis + '>Full HP</button>'
          + '<button type="button" class="btn btn-sm" data-boss-tp="' + b.uid + '">Chuyển Map</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-boss-cmd="leave" data-boss-uid="' + b.uid + '"' + offDis + '>Thu hồi</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-boss-pull]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var uid = Number(btn.dataset.bossPull);
        var boss = rows.find(function (r) { return Number(r.uid) === uid; });
        if (boss) openPullBossModal(boss);
      });
    });

    tb.querySelectorAll('[data-boss-cmd]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var cmd = btn.dataset.bossCmd;
        var uid = Number(btn.dataset.bossUid);
        if (cmd === 'leave' && !confirm('Thu hồi Boss này rời khỏi bản đồ về trạng thái nghỉ?')) return;
        btn.disabled = true;
        var res = await apiPost('boss_action', { cmd: cmd, uid: uid });
        btn.disabled = false;
        toast(res.message || (res.ok ? 'Thành công!' : 'Thao tác thất bại'), res.ok ? 'ok' : 'err');
        if (res.ok) loadBosses();
      });
    });

    tb.querySelectorAll('[data-boss-tp]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var uid = Number(btn.dataset.bossTp);
        var boss = rows.find(function (r) { return Number(r.uid) === uid; });
        if (!boss) return;
        document.getElementById('tpBossUid').value = String(boss.uid);
        document.getElementById('tpBossTitle').textContent = 'Chuyển Map Boss: ' + (boss.name || ('#' + boss.boss_id));
        document.getElementById('tpBossMapId').value = (boss.map_id != null && Number(boss.map_id) >= 0) ? String(boss.map_id) : '';
        document.getElementById('tpBossZoneId').value = (boss.zone_id != null && Number(boss.zone_id) >= 0) ? String(boss.zone_id) : '0';
        document.getElementById('tpBossAnnounce').checked = true;
        document.getElementById('teleportBossModal').classList.add('is-open');
      });
    });
  }

  document.getElementById('btnBossSearch').addEventListener('click', loadBosses);
  document.getElementById('bossStateFilter').addEventListener('change', loadBosses);
  document.getElementById('bossSearchInput').addEventListener('keydown', function (e) {
    if (e.key === 'Enter') { e.preventDefault(); loadBosses(); }
  });

  document.getElementById('btnBossSaveRatio').addEventListener('click', async function () {
    var ratio = Number(document.getElementById('bossRatioInput').value || 10);
    if (isNaN(ratio) || ratio < 0 || ratio > 100) {
      toast('Tỉ lệ Drop% phải nằm trong khoảng 0 - 100.', 'err');
      return;
    }
    var res = await apiPost('boss_action', { cmd: 'set_ratio', ratio_reward: ratio });
    toast(res.message || (res.ok ? 'Đã lưu Drop%' : 'Lỗi lưu Drop%'), res.ok ? 'ok' : 'err');
    if (res.ok) loadBosses();
  });

  document.getElementById('btnBossRespawnAll').addEventListener('click', async function () {
    if (!confirm('Hồi sinh đồng loạt tất cả Boss Thế Giới đang nghỉ và phát thông báo toàn server?')) return;
    var btn = this;
    btn.disabled = true;
    var res = await apiPost('boss_action', { cmd: 'respawn_all_rest', announce: true });
    btn.disabled = false;
    toast(res.message || (res.ok ? 'Đã hồi sinh tất cả Boss' : 'Thất bại'), res.ok ? 'ok' : 'err');
    if (res.ok) loadBosses();
  });

  document.getElementById('btnBossOpenSpawn').addEventListener('click', function () {
    if (!state.bossesData.bridge_online) {
      toast('Java Live Bridge đang tắt — không thể triệu hồi Boss mới.', 'err');
      return;
    }
    document.getElementById('spawnBossCount').value = '1';
    document.getElementById('spawnBossMapId').value = '';
    document.getElementById('spawnBossZoneId').value = '';
    document.getElementById('spawnBossModal').classList.add('is-open');
  });

  document.getElementById('spawnBossClose').addEventListener('click', function () {
    document.getElementById('spawnBossModal').classList.remove('is-open');
  });

  document.getElementById('btnSpawnBossSubmit').addEventListener('click', async function () {
    var bossId = Number(document.getElementById('spawnBossSelect').value || 0);
    var count = Math.max(1, Math.min(10, Number(document.getElementById('spawnBossCount').value || 1)));
    if (!bossId) {
      toast('Vui lòng chọn loại Boss cần triệu hồi.', 'err');
      return;
    }
    var payload = { cmd: 'spawn', boss_id: bossId, count: count };
    var rawMap = document.getElementById('spawnBossMapId').value.trim();
    var rawZone = document.getElementById('spawnBossZoneId').value.trim();
    if (rawMap !== '') {
      payload.map_id = Number(rawMap);
      payload.zone_id = rawZone !== '' ? Number(rawZone) : 0;
    }
    var btn = this;
    btn.disabled = true;
    var res = await apiPost('boss_action', payload);
    btn.disabled = false;
    toast(res.message || (res.ok ? 'Đã triệu hồi Boss!' : 'Triệu hồi thất bại'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      document.getElementById('spawnBossModal').classList.remove('is-open');
      loadBosses();
    }
  });

  document.getElementById('tpBossClose').addEventListener('click', function () {
    document.getElementById('teleportBossModal').classList.remove('is-open');
  });

  document.getElementById('btnTpBossSubmit').addEventListener('click', async function () {
    var uid = Number(document.getElementById('tpBossUid').value || 0);
    var rawMap = document.getElementById('tpBossMapId').value.trim();
    var zoneId = Number(document.getElementById('tpBossZoneId').value || 0);
    var announce = document.getElementById('tpBossAnnounce').checked;
    if (rawMap === '' || isNaN(Number(rawMap)) || Number(rawMap) < 0) {
      toast('Vui lòng nhập Map ID đích hợp lệ.', 'err');
      return;
    }
    var btn = this;
    btn.disabled = true;
    var res = await apiPost('boss_action', {
      cmd: 'teleport',
      uid: uid,
      map_id: Number(rawMap),
      zone_id: isNaN(zoneId) ? 0 : zoneId,
      announce: announce
    });
    btn.disabled = false;
    toast(res.message || (res.ok ? 'Đã chuyển Map Boss!' : 'Chuyển Map thất bại'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      document.getElementById('teleportBossModal').classList.remove('is-open');
      loadBosses();
    }
  });

  // Pull Player to Boss Modal (shared by Overview & Bosses view)
  function openPullBossModal(boss) {
    state.pullTargetBoss = boss;
    document.getElementById('pullBossUid').value = String(boss.uid);
    document.getElementById('pullBossTitle').textContent = 'Kéo Player tới Boss: ' + (boss.name || ('#' + boss.boss_id));
    var locText = (boss.map_name || ('Map #' + boss.map_id)) + ' (ID #' + boss.map_id + ') · Khu ' + boss.zone_id;
    if (boss.x != null && boss.y != null) locText += ' · Tọa độ (' + boss.x + ', ' + boss.y + ')';
    document.getElementById('pullBossSummary').innerHTML = ''
      + '<strong>' + esc(boss.name || 'Boss') + '</strong>'
      + '<div class="pull-boss-loc">' + esc(locText) + '</div>';

    var sel = document.getElementById('pullOnlineSelect');
    var hint = document.getElementById('pullOnlineHint');
    var list = state.onlinePlayers || [];
    if (list.length) {
      sel.innerHTML = '<option value="">-- Chọn người chơi đang Online (' + list.length + ') --</option>'
        + list.map(function (p) {
            var m = p.map_name ? p.map_name : ('Map ' + (p.map_id != null ? p.map_id : '?'));
            return '<option value="' + p.id + '">#' + p.id + ' · ' + esc(p.name) + ' — ' + esc(m) + ' (Khu ' + (p.zone_id != null ? p.zone_id : 0) + ')</option>';
          }).join('');
      hint.textContent = 'Đang có ' + list.length + ' người chơi online trong Java Server.';
    } else {
      sel.innerHTML = '<option value="">-- Không có danh sách người chơi online --</option>';
      hint.textContent = 'Bạn vẫn có thể nhập trực tiếp Tên hoặc ID nhân vật ở ô bên dưới.';
    }
    document.getElementById('pullPlayerTarget').value = '';
    document.getElementById('pullAllCheck').checked = false;
    document.getElementById('pullSingleGroup').classList.remove('is-dimmed');
    document.getElementById('pullBossModal').classList.add('is-open');
  }

  document.getElementById('pullBossClose').addEventListener('click', function () {
    document.getElementById('pullBossModal').classList.remove('is-open');
  });

  document.getElementById('pullOnlineSelect').addEventListener('change', function () {
    if (this.value) {
      document.getElementById('pullPlayerTarget').value = this.value;
    }
  });

  document.getElementById('pullAllCheck').addEventListener('change', function () {
    document.getElementById('pullSingleGroup').classList.toggle('is-dimmed', this.checked);
  });

  async function submitPullPlayer(pullAll) {
    var uid = Number(document.getElementById('pullBossUid').value || 0);
    var boss = state.pullTargetBoss;
    var bName = boss ? (boss.name || 'Boss') : 'Boss';
    var bMap = boss ? ((boss.map_name || ('Map #' + boss.map_id)) + ' (Khu ' + boss.zone_id + ')') : '';
    var target = '';

    if (pullAll) {
      if (!confirm('Chắc chắn kéo TẤT CẢ người chơi đang Online tới Boss "' + bName + '" tại ' + bMap + '?')) return;
      target = 'all_online';
    } else {
      target = document.getElementById('pullPlayerTarget').value.trim() || document.getElementById('pullOnlineSelect').value.trim();
      if (!target) {
        toast('Vui lòng chọn người chơi online hoặc nhập Tên / ID nhân vật.', 'err');
        return;
      }
    }

    var btnSingle = document.getElementById('btnPullSingle');
    var btnAll = document.getElementById('btnPullAll');
    btnSingle.disabled = true;
    btnAll.disabled = true;
    var res = await apiPost('boss_action', {
      cmd: 'pull_player',
      uid: uid,
      player_target: target,
      pull_all: Boolean(pullAll)
    });
    btnSingle.disabled = false;
    btnAll.disabled = false;

    toast(res.message || (res.ok ? 'Đã kéo người chơi tới Boss!' : 'Kéo người chơi thất bại'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      document.getElementById('pullBossModal').classList.remove('is-open');
      if (state.view === 'overview') loadOverview();
      else if (state.view === 'bosses') loadBosses();
    }
  }

  document.getElementById('btnPullSingle').addEventListener('click', function () {
    var isAll = document.getElementById('pullAllCheck').checked;
    submitPullPlayer(isAll);
  });
  document.getElementById('btnPullAll').addEventListener('click', function () {
    submitPullPlayer(true);
  });

  // 1C. EVENTS & BADGES
  function switchEventsTab(tabName) {
    state.eventsTab = tabName;
    document.querySelectorAll('[data-ev-tab]').forEach(function (btn) {
      var active = btn.dataset.evTab === tabName;
      btn.classList.toggle('is-active', active);
      btn.setAttribute('aria-selected', active ? 'true' : 'false');
    });
    document.getElementById('evTab-server-events').classList.toggle('is-active', tabName === 'server-events');
    document.getElementById('evTab-badges').classList.toggle('is-active', tabName === 'badges');
    var auraTab = document.getElementById('evTab-aura-live');
    if (auraTab) auraTab.classList.toggle('is-active', tabName === 'aura-live');
    var listTab = document.getElementById('evTabList');
    if (listTab) listTab.classList.toggle('is-active', tabName === 'list');
    if (tabName === 'badges') loadBadges();
    else if (tabName === 'aura-live') {
      if (typeof window.__nroRefreshAuraOnline === 'function') {
        window.__nroRefreshAuraOnline();
      }
    } else if (tabName === 'list') {
      if (typeof viewLoaders['events:list'] === 'function') viewLoaders['events:list']();
    } else loadEvents();
  }

  document.querySelectorAll('[data-ev-tab]').forEach(function (btn) {
    btn.addEventListener('click', function () { switchEventsTab(btn.dataset.evTab); });
  });

  function renderEventCards(data) {
    var defs = Array.isArray(data.definitions) ? data.definitions : [];
    var evMap = data.events || {};
    var activeCount = Number(data.active_count != null ? data.active_count : 0);
    var totalCount = Number(data.total_count != null ? data.total_count : defs.length);

    var metaEl = document.getElementById('eventsMetaBadge');
    metaEl.className = activeCount > 0 ? 'badge badge-ok' : 'badge badge-muted';
    metaEl.textContent = 'Đang bật ' + activeCount + '/' + totalCount + (data.updated_at ? ' · ' + data.updated_at : '');

    var syncEl = document.getElementById('eventsSyncBadge');
    if (data.bridge_synced) {
      syncEl.className = 'badge badge-ok';
      syncEl.textContent = 'Đồng bộ Java Runtime';
    } else {
      syncEl.className = 'badge badge-warn';
      syncEl.textContent = 'File Disk (Bridge Offline)';
    }

    var grid = document.getElementById('eventsCardsGrid');
    if (!defs.length) {
      grid.innerHTML = '<div style="color:var(--ink-muted);font-size:13px;">Không có danh sách sự kiện.</div>';
      return;
    }

    var activeMainKeys = defs.filter(function (d) { return !d.parallel && Boolean(evMap[d.key]); }).map(function (d) { return d.label || d.key; });
    var ruleBanner = document.getElementById('evRuleBanner');
    function updateRuleBanner() {
      if (!ruleBanner) return;
      var checkedMains = [];
      grid.querySelectorAll('[data-event-key]').forEach(function (c) {
        if (c.checked && c.dataset.parallel !== '1') {
          checkedMains.push(c.dataset.label || c.dataset.eventKey);
        }
      });
      if (checkedMains.length > 1) {
        ruleBanner.className = 'save-status-banner is-err';
        ruleBanner.innerHTML = 'Cảnh báo: đang bật <strong>' + checkedMains.length + ' sự kiện chính</strong> (' + esc(checkedMains.join(', ')) + '). Vui lòng chỉ giữ lại 1 sự kiện chính trước khi lưu (chỉ riêng <strong>Đua Top Nạp</strong> được bật song song).';
      } else {
        ruleBanner.className = 'save-status-banner is-warn';
        ruleBanner.innerHTML = 'Quy tắc: Chỉ bật tối đa <strong>1 sự kiện chính</strong> tại một thời điểm (chỉ riêng <strong>Đua Top Nạp</strong> được bật song song).';
      }
    }

    function renderCardHtml(d) {
      var on = Boolean(evMap[d.key]);
      var isPar = Boolean(d.parallel);
      return '<div class="event-card' + (isPar ? ' is-parallel' : '') + (on ? ' is-enabled' : '') + '" data-ev-card="' + esc(d.key) + '">'
        + '<div class="event-card-info">'
          + '<div class="event-card-head">'
            + '<span class="event-card-title">' + esc(d.label || d.key) + '</span>'
            + (isPar ? '<span class="badge badge-info">Song song</span>' : '<span class="badge badge-muted">Sự kiện chính (1/lần)</span>')
            + (d.badge ? '<span class="badge badge-warn">' + esc(d.badge) + '</span>' : '')
          + '</div>'
          + '<div class="event-card-key">' + esc(d.key) + '</div>'
          + '<div class="event-card-desc">' + esc(d.desc || '') + '</div>'
        + '</div>'
        + '<div class="event-card-ctrl">'
          + '<label class="toggle-switch" title="Bật / tắt ' + esc(d.label || d.key) + '">'
            + '<input type="checkbox" data-event-key="' + esc(d.key) + '" data-parallel="' + (isPar ? '1' : '0') + '" data-label="' + esc(d.label || d.key) + '"' + (on ? ' checked' : '') + '>'
            + '<span class="toggle-track"></span>'
          + '</label>'
          + '<span class="badge ' + (on ? 'badge-ok' : 'badge-muted') + '" data-ev-state-label="' + esc(d.key) + '">' + (on ? 'ĐANG BẬT' : 'TẮT') + '</span>'
        + '</div>'
        + '</div>';
    }

    var groups = [
      { key: 'SEASONAL', title: 'SỰ KIỆN LỄ HỘI & THEO MÙA', items: [] },
      { key: 'ACTIVITY', title: 'HOẠT ĐỘNG & SỰ KIỆN KHUNG GIỜ IN-GAME', items: [] },
      { key: 'FEATURE', title: 'TÍNH NĂNG MỞ RỘNG & KHÓA ADMIN-ONLY (SPRINT 5–9)', items: [] }
    ];
    defs.forEach(function (d) {
      var g = String(d.group || 'SEASONAL').toUpperCase();
      if (g === 'ACTIVITY') groups[1].items.push(d);
      else if (g === 'FEATURE') groups[2].items.push(d);
      else groups[0].items.push(d);
    });

    grid.style.display = 'flex';
    grid.style.flexDirection = 'column';
    grid.style.gap = '18px';
    grid.innerHTML = groups.filter(function (g) { return g.items.length > 0; }).map(function (g) {
      return '<section class="ev-group-section">'
        + '<div style="font-size:12.5px;font-weight:800;letter-spacing:0.04em;color:var(--brand,#38bdf8);margin-bottom:8px;">'
          + esc(g.title) + ' (' + g.items.length + ')'
        + '</div>'
        + '<div class="events-grid">' + g.items.map(renderCardHtml).join('') + '</div>'
        + '</section>';
    }).join('');

    function syncEventCardVisual(chk) {
      var key = chk.dataset.eventKey;
      var card = grid.querySelector('[data-ev-card="' + key + '"]');
      var lbl = grid.querySelector('[data-ev-state-label="' + key + '"]');
      if (card) card.classList.toggle('is-enabled', chk.checked);
      if (lbl) {
        lbl.className = 'badge ' + (chk.checked ? 'badge-ok' : 'badge-muted');
        lbl.textContent = chk.checked ? 'ĐANG BẬT' : 'TẮT';
      }
    }

    grid.querySelectorAll('[data-event-key]').forEach(function (chk) {
      chk.addEventListener('change', function () {
        if (chk.checked && chk.dataset.parallel !== '1') {
          var turnedOff = [];
          grid.querySelectorAll('[data-event-key]').forEach(function (other) {
            if (other !== chk && other.dataset.parallel !== '1' && other.checked) {
              other.checked = false;
              syncEventCardVisual(other);
              turnedOff.push(other.dataset.label || other.dataset.eventKey);
            }
          });
          if (turnedOff.length) {
            toast('Đã tự tắt sự kiện chính cũ (' + turnedOff.join(', ') + ') — chỉ bật 1 sự kiện chính mỗi lần.', 'ok');
          }
        }
        syncEventCardVisual(chk);
        updateRuleBanner();
      });
    });

    if (activeMainKeys.length > 1) updateRuleBanner();
    else updateRuleBanner();
  }

  async function loadEvents() {
    var data = await apiGet('events_get');
    if (!data.ok) {
      toast(data.message || 'Lỗi tải cấu hình sự kiện', 'err');
      return;
    }
    state.eventsConfig = data;
    renderEventCards(data);
  }

  async function saveEventsPayload(eventsMap) {
    var btnSave = document.getElementById('btnEventsSave');
    var btnOff = document.getElementById('btnEventsDisableAll');
    btnSave.disabled = true;
    btnOff.disabled = true;
    var res = await apiPost('events_save', { events: eventsMap });
    btnSave.disabled = false;
    btnOff.disabled = false;

    toast(res.message || (res.ok ? 'Đã lưu cấu hình sự kiện!' : 'Lỗi lưu sự kiện'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      state.eventsConfig = res;
      renderEventCards(res);
      var statusEl = document.getElementById('eventsSaveStatus');
      statusEl.style.display = 'block';
      statusEl.className = 'save-status-banner' + (res.bridge_synced ? '' : ' is-warn');
      var syncText = res.bridge_synced
        ? 'Đã lưu file event_config.properties VÀ đồng bộ trực tiếp vào Java Runtime ngay lập tức!'
        : 'Đã lưu file event_config.properties trên đĩa (Java Live Bridge đang tắt — Server sẽ nạp cấu hình mới khi khởi chạy).';
      statusEl.textContent = syncText + (res.path ? ' [' + res.path + ']' : '');
    }
  }

  document.getElementById('btnEventsSave').addEventListener('click', function () {
    var eventsMap = {};
    document.querySelectorAll('#eventsCardsGrid [data-event-key]').forEach(function (chk) {
      eventsMap[chk.dataset.eventKey] = Boolean(chk.checked);
    });
    saveEventsPayload(eventsMap);
  });

  var btnAdminLock = document.getElementById('btnEventsAdminOnlyLock');
  if (btnAdminLock) {
    btnAdminLock.addEventListener('click', function () {
      var eventsMap = {};
      document.querySelectorAll('#eventsCardsGrid [data-event-key]').forEach(function (chk) {
        eventsMap[chk.dataset.eventKey] = Boolean(chk.checked);
      });
      eventsMap.FEATURE_NEW_FEATURES_ADMIN_ONLY = true;
      eventsMap.FEATURE_NEW_MAPS_ADMIN_ONLY = true;
      saveEventsPayload(eventsMap);
    });
  }

  var btnPublicUnlock = document.getElementById('btnEventsPublicUnlock');
  if (btnPublicUnlock) {
    btnPublicUnlock.addEventListener('click', function () {
      if (!confirm('Mở toàn bộ tính năng mới, map mới & bài viết (#123, #131, #133–#135) cho TẤT CẢ người chơi?')) return;
      var eventsMap = {};
      document.querySelectorAll('#eventsCardsGrid [data-event-key]').forEach(function (chk) {
        eventsMap[chk.dataset.eventKey] = Boolean(chk.checked);
      });
      eventsMap.FEATURE_NEW_FEATURES_ADMIN_ONLY = false;
      eventsMap.FEATURE_NEW_MAPS_ADMIN_ONLY = false;
      saveEventsPayload(eventsMap);
    });
  }

  document.getElementById('btnEventsDisableAll').addEventListener('click', function () {
    var totalChk = document.querySelectorAll('#eventsCardsGrid [data-event-key]').length;
    if (!confirm('Tắt tất cả ' + totalChk + ' sự kiện & tính năng và lưu áp dụng ngay?')) return;
    var eventsMap = {};
    document.querySelectorAll('#eventsCardsGrid [data-event-key]').forEach(function (chk) {
      chk.checked = false;
      eventsMap[chk.dataset.eventKey] = false;
    });
    saveEventsPayload(eventsMap);
  });

  // Tab 2: Badges CRUD
  function renderBadgeOptRows() {
    renderOptionTable('badgeOptRows', state.badgeOptions);
  }

  async function loadBadges() {
    var q = (document.getElementById('badgeSearchInput').value || '').trim();
    var data = await apiGet('badges_list', { q: q });
    var tb = document.getElementById('badgesTableBody');
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách danh hiệu', 'err');
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Không tải được dữ liệu danh hiệu.</td></tr>';
      return;
    }
    var rows = Array.isArray(data.rows) ? data.rows : [];
    state.badges = rows;
    if (!rows.length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Chưa có danh hiệu nào phù hợp.</td></tr>';
      return;
    }
    tb.innerHTML = rows.map(function (b, idx) {
      var itemCell = (Number(b.idItem) >= 0)
        ? '<div style="display:flex;align-items:center;gap:7px;">'
            + iconHtml(b.icon_id, b.idItem, 'item-icon-sm')
            + '<span><strong>#' + b.idItem + '</strong> · ' + esc(b.item_name || ('Item #' + b.idItem)) + '</span></div>'
        : '<span style="color:var(--ink-muted);">— (-1)</span>';
      var optsHtml = (b.options_parsed || []).length
        ? '<div class="opt-tags-wrap">' + b.options_parsed.map(function (o) {
            return '<span class="opt-tag">' + esc(o.label || optionLabel(o.tpl_name || o.name, o.param)) + '</span>';
          }).join('') + '</div>'
        : '<span style="color:var(--ink-muted);font-size:12px;">Không có</span>';
      return '<tr>'
        + '<td>' + iconHtml(b.icon_id, b.idItem, '') + '</td>'
        + '<td class="num">#' + b.id + '</td>'
        + '<td><strong>' + esc(b.NAME) + '</strong></td>'
        + '<td class="col-num">' + fmt(b.idEffect) + '</td>'
        + '<td>' + itemCell + '</td>'
        + '<td>' + optsHtml + '</td>'
        + '<td><div class="toolbar">'
          + '<button type="button" class="btn btn-sm" data-badge-edit="' + idx + '">Sửa</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-badge-del="' + b.id + '">Xóa</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-badge-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var b = state.badges[Number(btn.dataset.badgeEdit)];
        if (b) openBadgeModal(b);
      });
    });

    tb.querySelectorAll('[data-badge-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.badgeDel);
        if (!confirm('Xóa danh hiệu #' + id + ' khỏi bảng data_badges?')) return;
        var res = await apiPost('badge_delete', { id: id });
        toast(res.message || (res.ok ? 'Đã xóa danh hiệu' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
        if (res.ok) loadBadges();
      });
    });
  }

  document.getElementById('btnBadgeSearch').addEventListener('click', loadBadges);
  document.getElementById('badgeSearchInput').addEventListener('keydown', function (e) {
    if (e.key === 'Enter') { e.preventDefault(); loadBadges(); }
  });

  document.querySelectorAll('[data-live-op]').forEach(function (btn) {
    btn.addEventListener('click', async function () {
      var op = btn.dataset.liveOp;
      var payload = { op: op };
      if (op === 'broadcast_notify') {
        payload.message = document.getElementById('broadcastMsg').value.trim();
      }
      var res = await apiPost('live_op', payload);
      toast(res.message || (res.ok ? 'Thành công!' : 'Lỗi thao tác'), res.ok ? 'ok' : 'err');
      if (op === 'broadcast_notify' && res.ok) document.getElementById('broadcastMsg').value = '';
    });
  });

  var btnQuickMaint = document.getElementById('btnQuickMaintenance');
  if (btnQuickMaint) {
    btnQuickMaint.addEventListener('click', async function () {
      if (!confirm('Bắt đầu đếm ngược BẢO TRÌ SERVER trong 30 giây?\nToàn bộ người chơi sẽ nhận thông báo và bị ngắt kết nối khi hết giờ!')) return;
      if (!confirm('Xác nhận lần 2: Chắc chắn kích hoạt Bảo trì (30s) ngay bây giờ?')) return;
      btnQuickMaint.disabled = true;
      var res = await apiPost('server_maintenance', { cmd: 'start_maintenance', seconds: 30 });
      btnQuickMaint.disabled = false;
      toast(res.message || (res.ok ? 'Đã kích hoạt bảo trì 30s!' : 'Lỗi kích hoạt bảo trì'), res.ok ? 'ok' : 'err');
    });
  }

  // 2. PUSH ITEM LIVE (with real icons + multi-option + live preview)
  function renderPushPreview() {
    var box = document.getElementById('pushLivePreview');
    if (!box) return;
    if (!state.selectedItem) {
      box.innerHTML = '';
      return;
    }
    var it = state.selectedItem;
    var qty = Number(document.getElementById('pushQty').value || 1);
    var bagLabel = document.getElementById('pushBag').value === 'box' ? 'Rương đồ' : 'Hành trang';
    var targetText = state.selectedPlayer ? (state.selectedPlayer.name + ' (#' + state.selectedPlayer.id + ')') : 'Chưa chọn nhân vật';
    var optsHtml = state.options.length
      ? state.options.map(function (o) {
          return '<span class="opt-tag">' + esc(optionLabel(o.name, o.param)) + '</span>';
        }).join('')
      : '<span style="font-size:12px;color:var(--ink-muted);">Không có chỉ số phụ (option rỗng)</span>';

    var specPills = [];
    specPills.push('<span class="spec-pill">ID #' + it.id + '</span>');
    if (it.type_name) specPills.push('<span class="spec-pill">' + esc(it.type_name) + '</span>');
    if (it.gender_name) specPills.push('<span class="spec-pill">' + esc(it.gender_name) + '</span>');
    if (it.level != null && Number(it.level) > 0) specPills.push('<span class="spec-pill">Cấp ' + Number(it.level) + '</span>');
    if (it.power_require != null && Number(it.power_require) > 0) specPills.push('<span class="spec-pill">YC SM: ' + fmt(it.power_require) + '</span>');
    if (state.selectedItemSource) specPills.push('<span class="spec-pill is-source">' + esc(state.selectedItemSource) + '</span>');

    var descHtml = (it.description && String(it.description).trim() !== '')
      ? '<div class="item-preview-desc">' + esc(it.description) + '</div>'
      : '';

    box.innerHTML = '<div class="item-preview-card">'
      + iconHtml(it.icon_id, it.id, 'item-icon-lg')
      + '<div class="item-preview-body">'
        + '<div class="item-preview-title">' + esc(it.name) + ' <span class="num" style="color:var(--ink-muted);font-size:12px;">×' + fmt(qty) + '</span></div>'
        + '<div class="item-preview-meta">Icon #' + (it.icon_id || '?') + ' · Gửi vào: ' + bagLabel + ' của ' + esc(targetText) + '</div>'
        + '<div class="item-spec-row">' + specPills.join('') + '</div>'
        + descHtml
        + '<div class="item-preview-opts">' + optsHtml + '</div>'
      + '</div></div>';
  }

  function updateDefaultStatusUi(count, loading) {
    var badge = document.getElementById('pushDefaultStatus');
    var btn = document.getElementById('btnRestoreDefaultOpts');
    if (!badge || !btn) return;
    if (loading) {
      badge.style.display = 'inline-flex';
      badge.className = 'badge badge-info';
      badge.textContent = 'Đang nạp chỉ số mặc định...';
      btn.style.display = 'none';
      return;
    }
    if (!state.selectedItem) {
      badge.style.display = 'none';
      btn.style.display = 'none';
      return;
    }
    badge.style.display = 'inline-flex';
    if (count > 0) {
      badge.className = 'badge badge-ok';
      badge.textContent = 'Tự gắn ' + count + ' chỉ số mặc định';
      btn.style.display = 'inline-flex';
    } else {
      badge.className = 'badge badge-muted';
      badge.textContent = 'Không có chỉ số mặc định';
      btn.style.display = 'none';
    }
  }

  function selectPlayer(p) {
    state.selectedPlayer = p;
    document.getElementById('pushPlayerSearch').value = p.name;
    document.getElementById('pushPlayerChip').innerHTML =
      '<span class="selected-chip">Đã chọn: ' + esc(p.name) + ' (#' + p.id + ')</span>';
    document.getElementById('pushPlayerList').classList.remove('is-open');
    renderPushPreview();
  }

  async function selectItem(it) {
    var mySeq = ++state.itemInfoSeq;
    state.selectedItem = it;
    state.selectedItemDefaults = [];
    state.selectedItemSource = '';
    document.getElementById('pushItemSearch').value = it.name;
    document.getElementById('pushItemChip').innerHTML =
      '<span class="selected-chip">' + iconHtml(it.icon_id, it.id, 'item-icon-sm') + ' #' + it.id + ' · ' + esc(it.name) + '</span>';
    document.getElementById('pushItemList').classList.remove('is-open');
    updateDefaultStatusUi(0, true);
    renderPushPreview();

    try {
      var res = await apiGet('item_default_info', { id: it.id });
      if (mySeq !== state.itemInfoSeq) return;
      if (res && res.ok && res.item) {
        state.selectedItem = res.item;
        state.selectedItemDefaults = Array.isArray(res.default_options) ? res.default_options : [];
        state.selectedItemSource = res.source_label || '';
        state.options = state.selectedItemDefaults.map(function (o) {
          return { id: Number(o.id), name: o.name, param: Number(o.param) };
        });
        updateDefaultStatusUi(state.selectedItemDefaults.length, false);
        renderOptRows();
      } else {
        updateDefaultStatusUi(0, false);
        renderPushPreview();
      }
    } catch (e) {
      if (mySeq === state.itemInfoSeq) {
        updateDefaultStatusUi(0, false);
        renderPushPreview();
      }
    }
  }

  function formatOptionLivePreview(opt, param) {
    var tpl = String((opt && opt.name) || ('Option #' + (opt ? opt.id : 0)));
    var hasHash = tpl.indexOf('#') !== -1;
    return {
      hasHash: hasHash,
      rendered: optionLabel(tpl, param)
    };
  }

  function renderOptionTable(containerId, list, onChange) {
    var box = document.getElementById(containerId);
    if (!box) return;
    if (!list.length) {
      box.innerHTML = '';
      if (onChange) onChange();
      return;
    }
    var head = '<div class="opt-table-head">'
      + '<span>Cột 1: Chỉ số (Option) &amp; Xem trước</span>'
      + '<span>Cột 2: Param (#)</span>'
      + '<span></span>'
      + '</div>';
    box.innerHTML = head + list.map(function (o, i) {
      var prev = formatOptionLivePreview(o, o.param);
      var hintHtml = prev.hasHash
        ? '<div class="opt-row-preview">→ ' + esc(prev.rendered) + '</div>'
        : '<div class="opt-row-hint">Không có dấu # (thường để 0)</div>';
      return '<div class="opt-row" data-opt-row="' + i + '">'
        + '<div class="opt-row-info">'
          + '<div class="opt-row-name"><small>#' + o.id + '</small>' + esc(o.name) + '</div>'
          + hintHtml
        + '</div>'
        + '<input class="input num" type="number" data-opt-idx="' + i + '" value="' + o.param + '">'
        + '<button type="button" class="btn btn-sm btn-danger" data-opt-del="' + i + '">Xóa</button>'
        + '</div>';
    }).join('');
    box.querySelectorAll('[data-opt-idx]').forEach(function (inp) {
      inp.addEventListener('input', function () {
        var idx = Number(inp.dataset.optIdx);
        var val = Number(inp.value || 0);
        if (isNaN(val)) val = 0;
        list[idx].param = val;
        var rowEl = inp.closest('.opt-row');
        if (rowEl) {
          var prevEl = rowEl.querySelector('.opt-row-preview');
          if (prevEl) {
            prevEl.textContent = '→ ' + formatOptionLivePreview(list[idx], val).rendered;
          }
        }
        if (onChange) onChange();
      });
    });
    box.querySelectorAll('[data-opt-del]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        list.splice(Number(btn.dataset.optDel), 1);
        renderOptionTable(containerId, list, onChange);
      });
    });
    if (onChange) onChange();
  }

  function createOptionComposer(cfg) {
    var searchEl = document.getElementById(cfg.searchId);
    var listEl = document.getElementById(cfg.listId);
    var paramEl = document.getElementById(cfg.paramId);
    var addBtn = document.getElementById(cfg.addBtnId);
    var previewEl = document.getElementById(cfg.previewId);
    var searchSeq = 0;
    var cachedOptions = [];

    function renderDraft() {
      var draft = cfg.getDraft();
      if (!draft) {
        previewEl.style.display = 'none';
        previewEl.innerHTML = '';
        return;
      }
      var param = Number(paramEl.value || 0);
      if (isNaN(param)) param = 0;
      var prev = formatOptionLivePreview(draft, param);
      var sub = prev.hasHash
        ? 'Mẫu gốc: ' + esc(draft.name) + ' · Thay <code>#</code> = <strong>' + esc(String(param)) + '</strong>'
        : 'Option này không có dấu <code>#</code> (thường để Param = 0)';
      previewEl.style.display = 'block';
      previewEl.innerHTML = '<div>Xem trước: <strong>#' + draft.id + '</strong> → ' + esc(prev.rendered) + '</div>'
        + '<div class="opt-draft-sub">' + sub + '</div>';
    }

    function clearDraft() {
      cfg.setDraft(null);
      searchEl.value = '';
      paramEl.value = '0';
      listEl.classList.remove('is-open');
      renderDraft();
    }

    async function doSearch() {
      var q = searchEl.value.trim();
      var mySeq = ++searchSeq;
      var data = await apiGet('lookup_options', { q: q });
      if (mySeq !== searchSeq) return;
      if (!data.ok || !(data.options || []).length) {
        listEl.classList.remove('is-open');
        cachedOptions = [];
        return;
      }
      cachedOptions = data.options;
      var totalOpts = Number(data.total != null ? data.total : data.options.length);
      listEl.innerHTML = data.options.map(function (o, idx) {
        return '<button type="button" class="picker-item" data-idx="' + idx + '">'
          + '<span>' + esc(o.name) + '</span>'
          + '<span class="muted">#' + o.id + '</span></button>';
      }).join('') + '<div class="picker-footer"><span>Đang hiện ' + fmt(data.options.length) + ' / ' + fmt(totalOpts) + ' chỉ số</span></div>';
      listEl.classList.add('is-open');
      listEl.querySelectorAll('.picker-item').forEach(function (el) {
        el.addEventListener('click', function () {
          var picked = cachedOptions[Number(el.dataset.idx)];
          if (!picked) return;
          cfg.setDraft({ id: Number(picked.id), name: String(picked.name || ('Option #' + picked.id)) });
          searchEl.value = '#' + picked.id + ' · ' + picked.name;
          listEl.classList.remove('is-open');
          var hasHash = String(picked.name || '').indexOf('#') !== -1;
          if (!hasHash && (paramEl.value === '' || paramEl.value === '1')) {
            paramEl.value = '0';
          }
          renderDraft();
          paramEl.focus();
          paramEl.select();
        });
      });
    }

    async function commitDraft(silentIfEmpty) {
      var draft = cfg.getDraft();
      var rawSearch = searchEl.value.trim();
      var param = Number(paramEl.value || 0);
      if (isNaN(param)) param = 0;

      if (!draft) {
        if (rawSearch === '') {
          if (!silentIfEmpty) toast('Chọn Option ở Cột 1 (hoặc nhập ID option) trước khi thêm.', 'err');
          return false;
        }
        if (/^\d+$/.test(rawSearch)) {
          var oid = Number(rawSearch);
          var name = 'Option #' + oid;
          var data = await apiGet('lookup_options', { q: String(oid) });
          if (data.ok && data.options) {
            var found = data.options.find(function (o) { return Number(o.id) === oid; });
            if (found) name = found.name;
          }
          draft = { id: oid, name: name };
        } else {
          if (!silentIfEmpty) toast('Vui lòng chọn 1 chỉ số từ danh sách thả xuống hoặc nhập đúng Option ID.', 'err');
          return false;
        }
      }

      cfg.onAdd({ id: Number(draft.id), name: String(draft.name), param: param });
      clearDraft();
      return true;
    }

    var debouncedSearch = debounce(doSearch, 180);
    searchEl.addEventListener('input', function () {
      if (cfg.getDraft()) {
        cfg.setDraft(null);
        renderDraft();
      }
      debouncedSearch();
    });
    searchEl.addEventListener('focus', function () {
      if (!cfg.getDraft()) doSearch();
    });
    paramEl.addEventListener('input', renderDraft);
    paramEl.addEventListener('keydown', function (e) {
      if (e.key === 'Enter') {
        e.preventDefault();
        commitDraft(false);
      }
    });
    addBtn.addEventListener('click', function () {
      commitDraft(false);
    });

    return {
      clear: clearDraft,
      commitPendingIfAny: function () {
        var rawSearch = searchEl.value.trim();
        if (cfg.getDraft() || /^\d+$/.test(rawSearch)) {
          return commitDraft(true);
        }
        return Promise.resolve(false);
      }
    };
  }

  function renderOptRows() {
    renderOptionTable('pushOptRows', state.options, renderPushPreview);
  }

  document.getElementById('pushQty').addEventListener('input', renderPushPreview);
  document.getElementById('pushBag').addEventListener('change', renderPushPreview);

  var pushOptComposer = createOptionComposer({
    searchId: 'pushOptSearch',
    listId: 'pushOptList',
    paramId: 'pushOptParam',
    addBtnId: 'btnPushOptAdd',
    previewId: 'pushOptDraftPreview',
    getDraft: function () { return state.pushDraftOpt; },
    setDraft: function (d) { state.pushDraftOpt = d; },
    onAdd: function (opt) {
      state.options.push(opt);
      renderOptRows();
    }
  });

  function createPaginatedItemPicker(inputId, listId, onSelect) {
    var inputEl = document.getElementById(inputId);
    var listEl = document.getElementById(listId);
    var PAGE_SIZE = 100;
    var pager = { q: '', offset: 0, total: 0, hasMore: false, loading: false, items: [], seq: 0 };

    function render() {
      if (!pager.items.length) {
        listEl.classList.remove('is-open');
        listEl.innerHTML = '';
        return;
      }
      var rowsHtml = pager.items.map(function (it, idx) {
        var desc = (it.description && String(it.description).trim() !== '')
          ? '<span class="picker-item-desc">' + esc(it.description) + '</span>'
          : '';
        return '<button type="button" class="picker-item" data-idx="' + idx + '">'
          + '<span class="picker-item-left">' + iconHtml(it.icon_id, it.id, '')
          + '<span class="picker-item-text"><span>' + esc(it.name) + '</span>' + desc + '</span></span>'
          + '<span class="muted">ID #' + it.id + '</span></button>';
      }).join('');
      var moreBtn = pager.hasMore
        ? '<button type="button" class="picker-more-btn"' + (pager.loading ? ' disabled' : '') + '>'
          + (pager.loading ? 'Đang tải...' : 'Tải thêm (+' + PAGE_SIZE + ')')
          + '</button>'
        : '<span style="color:#6ee7b7;">Đã hiện hết</span>';
      var footerHtml = '<div class="picker-footer">'
        + '<span>Đang hiện ' + fmt(pager.items.length) + ' / ' + fmt(pager.total) + ' vật phẩm</span>'
        + moreBtn
        + '</div>';
      listEl.innerHTML = rowsHtml + footerHtml;
      listEl.classList.add('is-open');

      listEl.querySelectorAll('.picker-item').forEach(function (el) {
        el.addEventListener('click', function () {
          var picked = pager.items[Number(el.dataset.idx)];
          if (picked) {
            onSelect({
              id: Number(picked.id),
              icon_id: Number(picked.icon_id != null ? picked.icon_id : -1),
              name: String(picked.name || ''),
              type: Number(picked.type != null ? picked.type : 0),
              gender: Number(picked.gender != null ? picked.gender : 3),
              level: Number(picked.level != null ? picked.level : 0),
              description: String(picked.description || ''),
              power_require: Number(picked.power_require != null ? picked.power_require : 0)
            });
          }
          listEl.classList.remove('is-open');
        });
      });
      var btn = listEl.querySelector('.picker-more-btn');
      if (btn) {
        btn.addEventListener('click', function (e) {
          e.preventDefault();
          e.stopPropagation();
          loadPage(false);
        });
      }
    }

    async function loadPage(reset) {
      var q = inputEl.value.trim();
      if (!reset && (pager.loading || !pager.hasMore)) return;
      var mySeq = ++pager.seq;
      if (reset) {
        pager.q = q;
        pager.offset = 0;
        pager.items = [];
        pager.hasMore = false;
      }
      pager.loading = true;
      if (!reset) {
        var curBtn = listEl.querySelector('.picker-more-btn');
        if (curBtn) { curBtn.disabled = true; curBtn.textContent = 'Đang tải...'; }
      }
      try {
        var data = await apiGet('lookup_items', { q: pager.q, limit: PAGE_SIZE, offset: pager.offset });
        if (mySeq !== pager.seq) return;
        pager.loading = false;
        if (!data.ok) return;
        var batch = data.items || [];
        pager.items = reset ? batch : pager.items.concat(batch);
        pager.total = Number(data.total != null ? data.total : pager.items.length);
        pager.offset = pager.items.length;
        pager.hasMore = Boolean(data.has_more);
        if (reset) listEl.scrollTop = 0;
        render();
      } catch (err) {
        if (mySeq === pager.seq) pager.loading = false;
      }
    }

    var onSearch = debounce(function () { loadPage(true); }, 180);
    inputEl.addEventListener('input', onSearch);
    inputEl.addEventListener('focus', function () {
      var q = inputEl.value.trim();
      if (pager.items.length && pager.q === q) {
        listEl.classList.add('is-open');
      } else {
        loadPage(true);
      }
    });
    listEl.addEventListener('scroll', function () {
      if (pager.loading || !pager.hasMore) return;
      if (listEl.scrollHeight - listEl.scrollTop - listEl.clientHeight < 60) {
        loadPage(false);
      }
    });
  }

  var searchPushPlayers = debounce(async function () {
    var q = document.getElementById('pushPlayerSearch').value.trim();
    var data = await apiGet('players_list', { q: q, limit: 50 });
    var list = document.getElementById('pushPlayerList');
    if (!data.ok || !(data.players || []).length) { list.classList.remove('is-open'); return; }
    list.innerHTML = data.players.map(function (p) {
      return '<button type="button" class="picker-item" data-id="' + p.id + '" data-name="' + esc(p.name) + '">'
        + '<span class="picker-item-left">' + headIconHtml(p.head, 'item-icon-sm') + '<span><strong>' + esc(p.name) + '</strong> ' + (p.online ? '<span class="badge badge-ok">Online</span>' : '') + '</span></span>'
        + '<span class="muted">#' + p.id + ' · ' + esc(p.username) + '</span></button>';
    }).join('');
    list.classList.add('is-open');
    list.querySelectorAll('.picker-item').forEach(function (el) {
      el.addEventListener('click', function () {
        selectPlayer({ id: Number(el.dataset.id), name: el.dataset.name });
      });
    });
  }, 180);

  createPaginatedItemPicker('pushItemSearch', 'pushItemList', function (it) {
    selectItem(it);
  });

  document.getElementById('pushPlayerSearch').addEventListener('input', searchPushPlayers);
  document.getElementById('pushPlayerSearch').addEventListener('focus', searchPushPlayers);

  document.addEventListener('click', function (e) {
    if (!e.target.closest('.picker')) {
      document.querySelectorAll('.picker-list').forEach(function (l) { l.classList.remove('is-open'); });
    }
  });

  document.querySelectorAll('[data-opt-preset]').forEach(function (btn) {
    btn.addEventListener('click', async function () {
      var parts = btn.dataset.optPreset.split(':');
      var oid = Number(parts[0]);
      var param = Number(parts[1]);
      var label = btn.textContent.replace(/^\+\s*/, '').replace(/\s*\(#\d+\)$/, '');
      var data = await apiGet('lookup_options', { q: String(oid) });
      if (data.ok && data.options) {
        var found = data.options.find(function (o) { return Number(o.id) === oid; });
        if (found) label = found.name;
      }
      state.options.push({ id: oid, name: label, param: param });
      renderOptRows();
    });
  });

  document.getElementById('btnRestoreDefaultOpts').addEventListener('click', function () {
    if (!state.selectedItem) return;
    state.options = state.selectedItemDefaults.map(function (o) {
      return { id: Number(o.id), name: o.name, param: Number(o.param) };
    });
    renderOptRows();
    toast('Đã nạp lại chỉ số mặc định của vật phẩm.', 'ok');
  });

  document.getElementById('btnClearPush').addEventListener('click', function () {
    state.itemInfoSeq++;
    state.selectedPlayer = null;
    state.selectedItem = null;
    state.selectedItemDefaults = [];
    state.selectedItemSource = '';
    state.options = [];
    pushOptComposer.clear();
    document.getElementById('pushPlayerSearch').value = '';
    document.getElementById('pushItemSearch').value = '';
    document.getElementById('pushPlayerChip').innerHTML = '';
    document.getElementById('pushItemChip').innerHTML = '';
    document.getElementById('pushQty').value = '1';
    updateDefaultStatusUi(0, false);
    renderOptRows();
  });

  document.getElementById('btnSubmitPush').addEventListener('click', async function () {
    await pushOptComposer.commitPendingIfAny();
    var target = state.selectedPlayer ? String(state.selectedPlayer.id) : document.getElementById('pushPlayerSearch').value.trim();
    var itemId = state.selectedItem ? state.selectedItem.id : Number(document.getElementById('pushItemSearch').value.trim());
    var qty = Number(document.getElementById('pushQty').value || 1);
    var bag = document.getElementById('pushBag').value;
    if (!target || isNaN(itemId) || itemId < 0) {
      toast('Vui lòng chọn nhân vật và vật phẩm hợp lệ.', 'err');
      return;
    }
    var btn = this;
    btn.disabled = true;
    var res = await apiPost('push_item', {
      target: target,
      item_id: itemId,
      quantity: qty,
      target_bag: bag,
      options: state.options.map(function (o) { return { id: o.id, param: o.param }; })
    });
    btn.disabled = false;
    toast(res.message || (res.ok ? 'Đã push đồ!' : 'Push đồ thất bại.'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      var ic = state.selectedItem ? state.selectedItem.icon_id : -1;
      var iName = state.selectedItem ? state.selectedItem.name : '#' + itemId;
      state.pushHistory.unshift({
        time: new Date().toLocaleTimeString('vi-VN'),
        mode: res.mode || 'db',
        icon_id: ic,
        item_id: itemId,
        optCount: state.options.length,
        text: 'x' + qty + ' ' + iName + ' → ' + (state.selectedPlayer ? state.selectedPlayer.name : target) + ' (' + (bag === 'box' ? 'Rương' : 'Túi') + ')'
      });
      document.getElementById('pushHistoryList').innerHTML = state.pushHistory.slice(0, 12).map(function (h) {
        var b = h.mode === 'live_online' ? '<span class="badge badge-ok">LIVE</span>' : '<span class="badge badge-warn">DB</span>';
        return '<div class="log-row"><div class="log-msg" style="display:flex;align-items:center;gap:8px;">'
          + iconHtml(h.icon_id, h.item_id, 'item-icon-sm') + b + ' <span>' + esc(h.text)
          + (h.optCount ? ' <small style="color:var(--info);">(' + h.optCount + ' opt)</small>' : '')
          + '</span></div><div class="log-meta">' + esc(h.time) + '</div></div>';
      }).join('');
    }
  });

  // 3. PLAYERS
  async function loadPlayers() {
    var q = document.getElementById('playerSearchInput').value.trim();
    var data = await apiGet('players_list', { q: q, limit: 50 });
    var tb = document.getElementById('playersTableBody');
    if (!data.ok || !(data.players || []).length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Không tìm thấy nhân vật nào.</td></tr>';
      return;
    }
    tb.innerHTML = data.players.map(function (p) {
      var st = p.ban ? '<span class="badge badge-err">Bị khóa</span>' : (p.online ? '<span class="badge badge-ok">Online</span>' : '<span class="badge badge-muted">Offline</span>');
      return '<tr>'
        + '<td class="num">#' + p.id + '</td>'
        + '<td><span class="entity-cell">' + headIconHtml(p.head, 'item-icon-sm') + '<span><strong>' + esc(p.name) + '</strong> ' + planetLabel(p.gender) + '</span></span></td>'
        + '<td>' + esc(p.username) + '</td>'
        + '<td>' + st + '</td>'
        + '<td class="col-num">' + fmt(p.power) + '</td>'
        + '<td class="col-num">' + fmt(p.gold) + ' / ' + fmt(p.gem) + ' / ' + fmt(p.ruby) + '</td>'
        + '<td><div class="toolbar">'
          + '<button type="button" class="btn btn-sm btn-ok" data-p-ctrl="' + p.id + '">Điều khiển</button>'
          + '<button type="button" class="btn btn-sm" data-p-detail="' + p.id + '">Xem túi đồ</button>'
          + '<button type="button" class="btn btn-sm" data-p-combine="' + p.id + '" data-p-cname="' + esc(p.name) + '">Lịch sử đập đồ</button>'
          + '<button type="button" class="btn btn-sm btn-primary" data-p-push="' + p.id + '" data-p-name="' + esc(p.name) + '">Push Đồ</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-p-kick="' + p.id + '" data-p-kname="' + esc(p.name) + '">Kick</button>'
        + '</div></td></tr>';
    }).join('');
    tb.querySelectorAll('[data-p-ctrl]').forEach(function (btn) {
      btn.addEventListener('click', function () { openPlayerDetail(Number(btn.dataset.pCtrl), 'master'); });
    });
    tb.querySelectorAll('[data-p-detail]').forEach(function (btn) {
      btn.addEventListener('click', function () { openPlayerDetail(Number(btn.dataset.pDetail), 'bag'); });
    });
    tb.querySelectorAll('[data-p-combine]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        if (typeof window.openCombineLogsForPlayer === 'function') {
          window.openCombineLogsForPlayer(Number(btn.dataset.pCombine), btn.dataset.pCname || '');
        }
      });
    });
    tb.querySelectorAll('[data-p-push]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        selectPlayer({ id: Number(btn.dataset.pPush), name: btn.dataset.pName });
        switchView('push');
      });
    });
    tb.querySelectorAll('[data-p-kick]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var pid = Number(btn.dataset.pKick);
        var pname = btn.dataset.pKname || ('#' + pid);
        if (!confirm('Kick nhân vật "' + pname + '" (#' + pid + ') ra khỏi Server ngay lập tức?')) return;
        btn.disabled = true;
        var res = await apiPost('player_kick', { id: pid });
        btn.disabled = false;
        toast(res.message || (res.ok ? 'Đã kick nhân vật!' : 'Không thể kick nhân vật'), res.ok ? 'ok' : 'err');
        if (res.ok) loadPlayers();
      });
    });
  }
  document.getElementById('btnPlayerSearch').addEventListener('click', loadPlayers);

  async function openPlayerDetail(pid, activeTab) {
    var tab = activeTab || 'bag';
    var data = await apiGet('player_detail', { id: pid });
    if (!data.ok) { toast(data.message || 'Không tải được nhân vật', 'err'); return; }
    var p = data.player;
    var pet = p.pet || { has_pet: false };
    document.getElementById('pmTitle').textContent = p.name + ' (#' + p.id + ') — Tài khoản: ' + p.username + ' ' + planetLabel(p.gender);

    function renderItems(list, targetKey, targetLabel) {
      if (!list.length) return '<div style="color:var(--ink-muted);font-size:13px;padding:8px 0;">Trống.</div>';
      return '<div class="inv-grid">' + list.map(function (it) {
        var opts = (it.options || []).map(function (o) { return esc(o.label); }).join(' · ');
        return '<div class="inv-card">'
          + '<div class="inv-card-head">'
            + iconHtml(it.icon_id, it.id, '')
            + '<div><strong>' + esc(it.name) + '</strong><div class="inv-meta">Ô #' + it.slot + ' · ID #' + it.id + ' · SL x' + it.quantity + '</div></div>'
            + '<button type="button" class="btn btn-sm btn-danger inv-del-btn" data-del-target="' + esc(targetKey) + '" data-del-label="' + esc(targetLabel) + '" data-del-slot="' + it.slot + '" data-del-id="' + it.id + '" data-del-name="' + esc(it.name) + '">Xóa</button>'
          + '</div>'
          + '<div class="inv-opts">' + (opts || 'Không có chỉ số') + '</div></div>';
      }).join('') + '</div>';
    }
    function renderSkillChips(skills) {
      if (!skills || !skills.length) return '<div style="color:var(--ink-muted);font-size:13px;">Chưa có dữ liệu kỹ năng.</div>';
      return '<div class="pm-skill-grid">' + skills.map(function (sk) {
        var locked = Number(sk.id) < 0 || Number(sk.level) <= 0;
        var maxed = Number(sk.level) >= 7;
        var cls = maxed ? 'is-max' : (locked ? 'is-lock' : '');
        return '<div class="pm-skill-chip ' + cls + '">'
          + '<span>' + (sk.slot ? ('Ô ' + sk.slot + ': ') : '') + esc(sk.name || ('#' + sk.id)) + '</span>'
          + '<strong>' + (locked ? 'Chưa học' : ('Lv ' + sk.level)) + '</strong></div>';
      }).join('') + '</div>';
    }

    var bodyList = p.body || [];
    var bagList = p.bag || [];
    var boxList = p.box || [];
    var petTypeLabels = { 0: 'Thường', 1: 'Mabư', 2: 'Uub (Endgame · 6 skill)', 3: 'Kid Beer (Endgame · 6 skill)', 4: 'Kid Jiren (Endgame · 6 skill)', 5: 'Black Goku (5 skill)' };

    var masterHtml = ''
      + '<div class="pm-panel">'
        + '<div class="pm-panel-title">Tài sản nhanh</div>'
        + '<div class="form-grid">'
          + '<div class="form-group"><label>Vàng</label><input id="qaGold" class="input num" type="number" value="' + p.gold + '"></div>'
          + '<div class="form-group"><label>Ngọc xanh</label><input id="qaGem" class="input num" type="number" value="' + p.gem + '"></div>'
          + '<div class="form-group"><label>Hồng ngọc</label><input id="qaRuby" class="input num" type="number" value="' + p.ruby + '"></div>'
          + '<div class="form-group" style="justify-content:flex-end;"><button type="button" id="qaSave" class="btn btn-primary">Lưu Vàng / Ngọc</button></div>'
        + '</div>'
      + '</div>'
      + '<div class="pm-panel">'
        + '<div class="pm-panel-title">Chỉ số Sư Phụ</div>'
        + '<div class="form-grid">'
          + '<div class="form-group"><label>Sức mạnh</label><input id="msPower" class="input num" type="number" min="0" value="' + (p.power || 0) + '"></div>'
          + '<div class="form-group"><label>Tiềm năng</label><input id="msTiemNang" class="input num" type="number" min="0" value="' + (p.tiem_nang || 0) + '"></div>'
          + '<div class="form-group"><label>Giới hạn SM (0-15)</label><input id="msLimit" class="input num" type="number" min="0" max="15" value="' + (p.limit_power || 0) + '"></div>'
          + '<div class="form-group"><label>HP gốc</label><input id="msHpg" class="input num" type="number" min="1" value="' + (p.hp_goc || 0) + '"></div>'
          + '<div class="form-group"><label>KI gốc</label><input id="msMpg" class="input num" type="number" min="1" value="' + (p.ki_goc || 0) + '"></div>'
          + '<div class="form-group"><label>SĐ gốc</label><input id="msDameg" class="input num" type="number" min="1" value="' + (p.dame_goc || 0) + '"></div>'
          + '<div class="form-group"><label>Giáp gốc</label><input id="msDefg" class="input num" type="number" min="0" value="' + (p.def_goc || 0) + '"></div>'
          + '<div class="form-group"><label>Chí mạng gốc (%)</label><input id="msCritg" class="input num" type="number" min="0" max="100" value="' + (p.crit_goc || 0) + '"></div>'
        + '</div>'
        + '<div class="toolbar" style="justify-content:flex-end;margin-top:10px;"><button type="button" id="btnSaveMasterStats" class="btn btn-primary">Lưu chỉ số Sư Phụ (Live)</button></div>'
      + '</div>'
      + '<div class="pm-panel">'
        + '<div class="pm-panel-title">Cộng nhanh TNSM Sư Phụ</div>'
        + '<div class="toolbar" style="gap:8px;flex-wrap:wrap;">'
          + '<input id="msTnsmAmt" class="input num" type="number" min="1" value="10000000000" style="width:200px;max-width:100%;">'
          + '<button type="button" class="chip-btn" data-ms-tnsm="1000000000">+1 Tỷ</button>'
          + '<button type="button" class="chip-btn" data-ms-tnsm="10000000000">+10 Tỷ</button>'
          + '<button type="button" class="chip-btn" data-ms-tnsm="50000000000">+50 Tỷ</button>'
          + '<button type="button" class="chip-btn" data-ms-tnsm="100000000000">+100 Tỷ</button>'
          + '<button type="button" id="btnAddMasterTnsm" class="btn btn-ok">+ Cộng TNSM SP</button>'
        + '</div>'
      + '</div>'
      + '<div class="pm-panel">'
        + '<div class="pm-panel-head">'
          + '<div class="pm-panel-title" style="margin:0;">Kỹ năng Sư Phụ (' + ((p.skills || []).length) + ')</div>'
          + '<button type="button" id="btnMaxMasterSkills" class="btn btn-primary">⚡ Cộng Full Skill SP lên cấp 7</button>'
        + '</div>'
        + renderSkillChips(p.skills || [])
      + '</div>';

    var petHtml = '';
    if (!pet.has_pet) {
      petHtml = '<div class="pm-panel" style="color:var(--ink-muted);text-align:center;padding:24px;">Nhân vật này chưa sở hữu Đệ Tử.</div>';
    } else {
      var typeOpts = [0, 1, 2, 3, 4, 5].map(function (t) {
        return '<option value="' + t + '"' + (Number(pet.type) === t ? ' selected' : '') + '>' + esc(petTypeLabels[t]) + '</option>';
      }).join('');
      petHtml = ''
        + '<div class="pm-panel">'
          + '<div class="pm-panel-title">Thông tin &amp; Chỉ số Đệ Tử</div>'
          + '<div class="form-grid">'
            + '<div class="form-group"><label>Tên đệ tử</label><input id="petName" class="input" value="' + esc(pet.name || '$Đệ tử') + '"></div>'
            + '<div class="form-group"><label>Loại đệ tử</label><select id="petType" class="select">' + typeOpts + '</select></div>'
            + '<div class="form-group"><label>Giới hạn SM (0-15)</label><input id="petLimit" class="input num" type="number" min="0" max="15" value="' + (pet.limit_power || 0) + '"></div>'
            + '<div class="form-group"><label>Sức mạnh</label><input id="petPower" class="input num" type="number" min="0" value="' + (pet.power || 0) + '"></div>'
            + '<div class="form-group"><label>Tiềm năng</label><input id="petTiemNang" class="input num" type="number" min="0" value="' + (pet.tiem_nang || 0) + '"></div>'
            + '<div class="form-group"><label>HP gốc</label><input id="petHpg" class="input num" type="number" min="1" value="' + (pet.hpg || 0) + '"></div>'
            + '<div class="form-group"><label>KI gốc</label><input id="petMpg" class="input num" type="number" min="1" value="' + (pet.mpg || 0) + '"></div>'
            + '<div class="form-group"><label>SĐ gốc</label><input id="petDameg" class="input num" type="number" min="1" value="' + (pet.dameg || 0) + '"></div>'
            + '<div class="form-group"><label>Giáp gốc</label><input id="petDefg" class="input num" type="number" min="0" value="' + (pet.defg || 0) + '"></div>'
            + '<div class="form-group"><label>Chí mạng gốc (%)</label><input id="petCritg" class="input num" type="number" min="0" max="100" value="' + (pet.critg || 0) + '"></div>'
          + '</div>'
          + '<div class="toolbar" style="justify-content:flex-end;margin-top:10px;"><button type="button" id="btnSavePetStats" class="btn btn-primary">Lưu chỉ số Đệ Tử (Live)</button></div>'
        + '</div>'
        + '<div class="pm-panel">'
          + '<div class="pm-panel-title">Cộng nhanh TNSM Đệ Tử</div>'
          + '<div class="toolbar" style="gap:8px;flex-wrap:wrap;">'
            + '<input id="petTnsmAmt" class="input num" type="number" min="1" value="10000000000" style="width:200px;max-width:100%;">'
            + '<button type="button" class="chip-btn" data-pet-tnsm="1000000000">+1 Tỷ</button>'
            + '<button type="button" class="chip-btn" data-pet-tnsm="10000000000">+10 Tỷ</button>'
            + '<button type="button" class="chip-btn" data-pet-tnsm="50000000000">+50 Tỷ</button>'
            + '<button type="button" class="chip-btn" data-pet-tnsm="100000000000">+100 Tỷ</button>'
            + '<button type="button" id="btnAddPetTnsm" class="btn btn-ok">+ Cộng TNSM Đệ</button>'
          + '</div>'
        + '</div>'
        + '<div class="pm-panel">'
          + '<div class="pm-panel-head">'
            + '<div class="pm-panel-title" style="margin:0;">Kỹ năng Đệ Tử (' + ((pet.skills || []).length) + ' ô)</div>'
            + '<button type="button" id="btnMaxPetSkills" class="btn btn-primary">⚡ Mở &amp; Max Full Skill Đệ lên cấp 7</button>'
          + '</div>'
          + renderSkillChips(pet.skills || [])
        + '</div>';
    }

    var bagHtml = ''
      + '<div class="inv-section"><strong>Đang mặc (' + bodyList.length + ' vật phẩm)</strong>' + renderItems(bodyList, 'body', 'Đang mặc') + '</div>'
      + '<div class="inv-section"><strong>Hành trang (' + bagList.length + ' vật phẩm)</strong>' + renderItems(bagList, 'bag', 'Hành trang') + '</div>'
      + '<div class="inv-section"><strong>Rương đồ (' + boxList.length + ' vật phẩm)</strong>' + renderItems(boxList, 'box', 'Rương đồ') + '</div>';

    document.getElementById('pmBody').innerHTML = ''
      + '<div class="pm-tabs">'
        + '<button type="button" class="pm-tab' + (tab === 'master' ? ' is-active' : '') + '" data-pm-tab="master">Chỉ số &amp; Skill SP</button>'
        + '<button type="button" class="pm-tab' + (tab === 'pet' ? ' is-active' : '') + '" data-pm-tab="pet">Đệ Tử ' + (pet.has_pet ? ('(' + esc(pet.name) + ')') : '(Chưa có)') + '</button>'
        + '<button type="button" class="pm-tab' + (tab === 'bag' ? ' is-active' : '') + '" data-pm-tab="bag">Túi đồ (' + (bodyList.length + bagList.length + boxList.length) + ')</button>'
      + '</div>'
      + '<div class="pm-tab-pane' + (tab === 'master' ? ' is-active' : '') + '" data-pm-pane="master">' + masterHtml + '</div>'
      + '<div class="pm-tab-pane' + (tab === 'pet' ? ' is-active' : '') + '" data-pm-pane="pet">' + petHtml + '</div>'
      + '<div class="pm-tab-pane' + (tab === 'bag' ? ' is-active' : '') + '" data-pm-pane="bag">' + bagHtml + '</div>';

    document.getElementById('playerModal').classList.add('is-open');

    document.querySelectorAll('#pmBody [data-pm-tab]').forEach(function (tbtn) {
      tbtn.addEventListener('click', function () {
        tab = tbtn.getAttribute('data-pm-tab');
        document.querySelectorAll('#pmBody [data-pm-tab]').forEach(function (b) { b.classList.toggle('is-active', b === tbtn); });
        document.querySelectorAll('#pmBody [data-pm-pane]').forEach(function (pn) { pn.classList.toggle('is-active', pn.getAttribute('data-pm-pane') === tab); });
      });
    });

    async function runCtrl(payload, nextTab) {
      var res = await apiPost('player_control_action', Object.assign({ player_id: p.id }, payload));
      toast(res.message || (res.ok ? 'Thành công' : 'Không thực hiện được'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        var modalEl = document.querySelector('#playerModal .modal');
        var prevScroll = modalEl ? modalEl.scrollTop : 0;
        await openPlayerDetail(pid, nextTab || tab);
        if (modalEl) modalEl.scrollTop = prevScroll;
        loadPlayers();
      }
    }

    document.getElementById('qaSave').addEventListener('click', async function () {
      var res = await apiPost('player_quick_assets', {
        id: p.id,
        gold: Number(document.getElementById('qaGold').value || 0),
        gem: Number(document.getElementById('qaGem').value || 0),
        ruby: Number(document.getElementById('qaRuby').value || 0)
      });
      toast(res.message || 'Đã lưu', res.ok ? 'ok' : 'err');
      if (res.ok) loadPlayers();
    });
    document.getElementById('btnSaveMasterStats').addEventListener('click', function () {
      runCtrl({
        op: 'save_master_stats',
        power: Number(document.getElementById('msPower').value || 0),
        tiem_nang: Number(document.getElementById('msTiemNang').value || 0),
        limit_power: Number(document.getElementById('msLimit').value || 0),
        hpg: Number(document.getElementById('msHpg').value || 1),
        mpg: Number(document.getElementById('msMpg').value || 1),
        dameg: Number(document.getElementById('msDameg').value || 1),
        defg: Number(document.getElementById('msDefg').value || 0),
        critg: Number(document.getElementById('msCritg').value || 0)
      }, 'master');
    });
    document.querySelectorAll('#pmBody [data-ms-tnsm]').forEach(function (b) {
      b.addEventListener('click', function () { document.getElementById('msTnsmAmt').value = b.getAttribute('data-ms-tnsm'); });
    });
    document.getElementById('btnAddMasterTnsm').addEventListener('click', function () {
      runCtrl({ op: 'add_master_tnsm', amount: Number(document.getElementById('msTnsmAmt').value || 0) }, 'master');
    });
    document.getElementById('btnMaxMasterSkills').addEventListener('click', function () {
      if (!window.confirm('Nâng TOÀN BỘ kỹ năng Sư Phụ của ' + p.name + ' lên cấp 7?')) return;
      runCtrl({ op: 'max_master_skills' }, 'master');
    });

    if (pet.has_pet) {
      document.getElementById('btnSavePetStats').addEventListener('click', function () {
        runCtrl({
          op: 'save_pet_stats',
          name: document.getElementById('petName').value.trim(),
          type: Number(document.getElementById('petType').value || 0),
          limit_power: Number(document.getElementById('petLimit').value || 0),
          power: Number(document.getElementById('petPower').value || 0),
          tiem_nang: Number(document.getElementById('petTiemNang').value || 0),
          hpg: Number(document.getElementById('petHpg').value || 1),
          mpg: Number(document.getElementById('petMpg').value || 1),
          dameg: Number(document.getElementById('petDameg').value || 1),
          defg: Number(document.getElementById('petDefg').value || 0),
          critg: Number(document.getElementById('petCritg').value || 0)
        }, 'pet');
      });
      document.querySelectorAll('#pmBody [data-pet-tnsm]').forEach(function (b) {
        b.addEventListener('click', function () { document.getElementById('petTnsmAmt').value = b.getAttribute('data-pet-tnsm'); });
      });
      document.getElementById('btnAddPetTnsm').addEventListener('click', function () {
        runCtrl({ op: 'add_pet_tnsm', amount: Number(document.getElementById('petTnsmAmt').value || 0) }, 'pet');
      });
      document.getElementById('btnMaxPetSkills').addEventListener('click', function () {
        if (!window.confirm('Mở tất cả ô skill và nâng FULL kỹ năng Đệ Tử của ' + p.name + ' lên cấp 7?')) return;
        runCtrl({ op: 'max_pet_skills' }, 'pet');
      });
    }

    document.querySelectorAll('#pmBody [data-del-slot]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var target = btn.getAttribute('data-del-target');
        var label = btn.getAttribute('data-del-label');
        var slot = Number(btn.getAttribute('data-del-slot'));
        var itemId = Number(btn.getAttribute('data-del-id'));
        var name = btn.getAttribute('data-del-name') || ('#' + itemId);
        if (!window.confirm('Xóa vật phẩm [' + name + '] (ID #' + itemId + ') ở ô #' + slot + ' (' + label + ') của ' + p.name + '?')) return;
        btn.disabled = true;
        try {
          var res = await apiPost('player_delete_item_slot', {
            player_id: p.id,
            target: target,
            slot: slot,
            item_id: itemId
          });
          toast(res.message || (res.ok ? 'Đã xóa vật phẩm' : 'Không thể xóa vật phẩm'), res.ok ? 'ok' : 'err');
          if (res.ok) {
            var modalEl = document.querySelector('#playerModal .modal');
            var prevScroll = modalEl ? modalEl.scrollTop : 0;
            await openPlayerDetail(pid, 'bag');
            if (modalEl) modalEl.scrollTop = prevScroll;
            loadPlayers();
          } else {
            btn.disabled = false;
          }
        } catch (err) {
          btn.disabled = false;
          toast('Lỗi xóa vật phẩm: ' + (err && err.message ? err.message : err), 'err');
        }
      });
    });
  }
  document.getElementById('pmClose').addEventListener('click', function () {
    document.getElementById('playerModal').classList.remove('is-open');
  });

  // 4. ACCOUNTS
  async function loadAccounts() {
    var q = document.getElementById('accSearchInput').value.trim();
    var data = await apiGet('accounts_list', { q: q });
    var tb = document.getElementById('accountsTableBody');
    if (!data.ok || !(data.accounts || []).length) {
      tb.innerHTML = '<tr><td colspan="8" class="empty-row">Không tìm thấy tài khoản.</td></tr>';
      return;
    }
    tb.innerHTML = data.accounts.map(function (a) {
      var role = Number(a.is_admin) === 1 ? '<span class="badge badge-warn">Admin</span>' : '<span class="badge badge-muted">Member</span>';
      var st = Number(a.ban) === 1 ? '<span class="badge badge-err">Bị khóa</span>' : '<span class="badge badge-ok">Hoạt động</span>';
      var isSelf = Number(a.id) === Number(CFG.adminId);
      return '<tr>'
        + '<td class="num">#' + a.id + '</td>'
        + '<td><strong>' + esc(a.username) + '</strong></td>'
        + '<td>' + (a.player_name ? ('<span class="entity-cell">' + headIconHtml(a.player_head, 'item-icon-sm') + '<span>' + esc(a.player_name) + '</span></span>') : '—') + '</td>'
        + '<td class="col-num">' + fmt(a.vnd) + 'đ</td>'
        + '<td class="col-num">VIP ' + a.vip + '</td>'
        + '<td>' + role + '</td>'
        + '<td>' + st + '</td>'
        + '<td><div class="toolbar">'
          + '<button type="button" class="btn btn-sm" data-acc-edit=\'' + esc(JSON.stringify(a)) + '\'>Sửa</button>'
          + '<button type="button" class="btn btn-sm btn-ok" data-acc-bal=\'' + esc(JSON.stringify({ id: a.id, username: a.username, vnd: a.vnd, tongnap: a.tongnap, thoi_vang: a.thoi_vang })) + '\'>+/- Số dư</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-acc-del="' + a.id + '" data-acc-name="' + esc(a.username) + '"' + (isSelf ? ' disabled title="Không thể tự xóa tài khoản đang đăng nhập"' : '') + '>Xóa</button>'
        + '</div></td></tr>';
    }).join('');
    tb.querySelectorAll('[data-acc-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var a = JSON.parse(btn.dataset.accEdit);
        document.getElementById('amId').value = a.id;
        document.getElementById('amTitle').textContent = 'Chỉnh sửa: ' + a.username + ' (#' + a.id + ')';
        document.getElementById('amVnd').value = a.vnd;
        document.getElementById('amTongnap').value = a.tongnap;
        document.getElementById('amThoivang').value = a.thoi_vang;
        document.getElementById('amVip').value = a.vip;
        document.getElementById('amAdmin').checked = Number(a.is_admin) === 1;
        document.getElementById('amBan').checked = Number(a.ban) === 1;
        document.getElementById('accModal').classList.add('is-open');
      });
    });
    tb.querySelectorAll('[data-acc-bal]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var a = JSON.parse(btn.dataset.accBal);
        var html = '<div style="display:flex;flex-direction:column;gap:12px;">'
          + '<div style="font-size:12.5px;color:var(--ink-muted);">Hiện tại: VNĐ <strong class="num" style="color:var(--accent-hover);">' + fmt(a.vnd) + 'đ</strong> · Tổng nạp <strong class="num">' + fmt(a.tongnap) + 'đ</strong> · Thỏi vàng <strong class="num">' + fmt(a.thoi_vang) + '</strong></div>'
          + '<div class="form-group"><label for="qbAddVnd">Cộng / Trừ VNĐ (nhập số âm để trừ)</label><input id="qbAddVnd" class="input num" type="number" value="0"></div>'
          + '<div class="form-group"><label for="qbAddTongnap">Cộng / Trừ Tổng nạp</label><input id="qbAddTongnap" class="input num" type="number" value="0"></div>'
          + '<div class="form-group"><label for="qbAddThoiVang">Cộng / Trừ Thỏi vàng web</label><input id="qbAddThoiVang" class="input num" type="number" value="0"></div>'
          + '<div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
            + '<button type="button" id="qbCancel" class="btn">Hủy</button>'
            + '<button type="button" id="qbSubmit" class="btn btn-primary">Áp dụng số dư</button>'
          + '</div></div>';
        openModal('Cộng / Trừ Số Dư: ' + a.username + ' (#' + a.id + ')', html, 480);
        document.getElementById('qbCancel').addEventListener('click', closeModal);
        document.getElementById('qbSubmit').addEventListener('click', async function () {
          var subBtn = this;
          var addVnd = Number(document.getElementById('qbAddVnd').value || 0);
          var addTongnap = Number(document.getElementById('qbAddTongnap').value || 0);
          var addThoiVang = Number(document.getElementById('qbAddThoiVang').value || 0);
          if (!addVnd && !addTongnap && !addThoiVang) {
            toast('Vui lòng nhập ít nhất 1 giá trị khác 0.', 'err');
            return;
          }
          subBtn.disabled = true;
          var res = await apiPost('account_quick_balance', {
            id: Number(a.id),
            add_vnd: addVnd,
            add_tongnap: addTongnap,
            add_thoi_vang: addThoiVang
          });
          subBtn.disabled = false;
          toast(res.message || (res.ok ? 'Đã cập nhật số dư!' : 'Lỗi cập nhật số dư'), res.ok ? 'ok' : 'err');
          if (res.ok) { closeModal(); loadAccounts(); }
        });
      });
    });
    tb.querySelectorAll('[data-acc-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var aid = Number(btn.dataset.accDel);
        if (aid === Number(CFG.adminId)) return;
        var uname = btn.dataset.accName || ('#' + aid);
        if (!confirm('Xóa vĩnh viễn tài khoản "' + uname + '" (#' + aid + ')? Thao tác không thể hoàn tác!')) return;
        btn.disabled = true;
        var res = await apiPost('account_delete', { id: aid });
        btn.disabled = false;
        toast(res.message || (res.ok ? 'Đã xóa tài khoản!' : 'Không thể xóa tài khoản'), res.ok ? 'ok' : 'err');
        if (res.ok) loadAccounts();
      });
    });
  }
  document.getElementById('btnAccSearch').addEventListener('click', loadAccounts);
  var btnAccCreate = document.getElementById('btnAccCreate');
  if (btnAccCreate) {
    btnAccCreate.addEventListener('click', function () {
      var html = '<div style="display:flex;flex-direction:column;gap:12px;">'
        + '<div class="form-grid">'
          + '<div class="form-group"><label for="newAccUser">Tên đăng nhập (username)</label><input id="newAccUser" class="input" placeholder="vd: player01" autocomplete="off"></div>'
          + '<div class="form-group"><label for="newAccPass">Mật khẩu</label><input id="newAccPass" class="input" type="password" placeholder="Nhập mật khẩu..." autocomplete="new-password"></div>'
        + '</div>'
        + '<div class="form-grid">'
          + '<div class="form-group"><label for="newAccEmail">Email (tùy chọn)</label><input id="newAccEmail" class="input" type="email" placeholder="name@example.com"></div>'
          + '<div class="form-group"><label for="newAccVnd">Số dư VNĐ khởi tạo</label><input id="newAccVnd" class="input num" type="number" min="0" value="0"></div>'
        + '</div>'
        + '<div class="toolbar" style="gap:18px;">'
          + '<label style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="checkbox" id="newAccActive" checked> Kích hoạt ngay (<code>active=1</code>)</label>'
          + '<label style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="checkbox" id="newAccAdmin"> Cấp quyền Admin (<code>is_admin=1</code>)</label>'
        + '</div>'
        + '<div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">'
          + '<button type="button" id="newAccCancel" class="btn">Hủy</button>'
          + '<button type="button" id="newAccSubmit" class="btn btn-primary">Tạo tài khoản</button>'
        + '</div></div>';
      openModal('Tạo Tài Khoản Mới', html, 540);
      document.getElementById('newAccCancel').addEventListener('click', closeModal);
      document.getElementById('newAccSubmit').addEventListener('click', async function () {
        var subBtn = this;
        var username = document.getElementById('newAccUser').value.trim();
        var password = document.getElementById('newAccPass').value;
        var email = document.getElementById('newAccEmail').value.trim();
        var vnd = Number(document.getElementById('newAccVnd').value || 0);
        var active = document.getElementById('newAccActive').checked ? 1 : 0;
        var is_admin = document.getElementById('newAccAdmin').checked ? 1 : 0;
        if (!username || !password) {
          toast('Vui lòng nhập đầy đủ Tên đăng nhập và Mật khẩu.', 'err');
          return;
        }
        subBtn.disabled = true;
        var res = await apiPost('account_create', {
          username: username,
          password: password,
          email: email,
          vnd: vnd,
          is_admin: is_admin,
          active: active
        });
        subBtn.disabled = false;
        toast(res.message || (res.ok ? 'Đã tạo tài khoản!' : 'Tạo tài khoản thất bại'), res.ok ? 'ok' : 'err');
        if (res.ok) { closeModal(); loadAccounts(); }
      });
    });
  }
  document.getElementById('amClose').addEventListener('click', function () {
    document.getElementById('accModal').classList.remove('is-open');
  });
  document.getElementById('amSave').addEventListener('click', async function () {
    var res = await apiPost('account_update', {
      id: Number(document.getElementById('amId').value),
      vnd: Number(document.getElementById('amVnd').value || 0),
      tongnap: Number(document.getElementById('amTongnap').value || 0),
      thoi_vang: Number(document.getElementById('amThoivang').value || 0),
      vip: Number(document.getElementById('amVip').value || 0),
      is_admin: document.getElementById('amAdmin').checked ? 1 : 0,
      ban: document.getElementById('amBan').checked ? 1 : 0
    });
    toast(res.message || 'Đã lưu', res.ok ? 'ok' : 'err');
    if (res.ok) {
      document.getElementById('accModal').classList.remove('is-open');
      loadAccounts();
    }
  });

  // 5. SCAN & REVOKE
  document.getElementById('btnRunScan').addEventListener('click', async function () {
    var itemId = Number(document.getElementById('scanItemId').value || -1);
    if (itemId < 0) { toast('Nhập ID vật phẩm hợp lệ.', 'err'); return; }
    var data = await apiGet('server_scan_item', { item_id: itemId });
    if (!data.ok) { toast(data.message || 'Lỗi quét', 'err'); return; }
    var sum = document.getElementById('scanSummary');
    sum.style.display = 'block';
    sum.innerHTML = '<div style="display:flex;align-items:center;gap:10px;">'
      + iconHtml(data.icon_id, data.item_id, '')
      + '<span>Vật phẩm: <strong>#' + data.item_id + ' · ' + esc(data.item_name) + '</strong> — Tổng phát hiện: <strong class="num" style="color:var(--accent);">' + fmt(data.grand_total) + '</strong> trên <strong>' + data.holders.length + '</strong> nhân vật.</span></div>';
    var tb = document.getElementById('scanTableBody');
    tb.innerHTML = data.holders.length
      ? data.holders.map(function (h) {
          return '<tr><td class="num">#' + h.player_id + '</td><td><strong>' + esc(h.player_name) + '</strong></td>'
            + '<td class="col-num">' + fmt(h.bag) + '</td><td class="col-num">' + fmt(h.box) + '</td><td class="col-num">' + fmt(h.body) + '</td>'
            + '<td class="col-num"><strong>' + fmt(h.total) + '</strong></td>'
            + '<td><button type="button" class="btn btn-sm btn-danger" data-revoke-pid="' + h.player_id + '" data-revoke-item="' + data.item_id + '">Thu hồi</button></td></tr>';
        }).join('')
      : '<tr><td colspan="7" class="empty-row">Không có nhân vật nào sở hữu vật phẩm này.</td></tr>';
    tb.querySelectorAll('[data-revoke-pid]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        if (!confirm('Chắc chắn thu hồi toàn bộ vật phẩm #' + btn.dataset.revokeItem + ' của nhân vật #' + btn.dataset.revokePid + '?')) return;
        var r = await apiPost('server_revoke_item', { item_id: Number(btn.dataset.revokeItem), player_id: Number(btn.dataset.revokePid) });
        toast(r.message || 'Đã thu hồi', r.ok ? 'ok' : 'err');
        if (r.ok) document.getElementById('btnRunScan').click();
      });
    });
  });

  // 6. GIFTCODES (Visual JSON Decoder + 2-Column Option/Param Builder + Datetime-local Picker)
  function renderGcOptRows() {
    renderOptionTable('gcOptRows', state.gcOptions);
  }

  function updateGcDefaultStatusUi(count, loading) {
    var badge = document.getElementById('gcDefaultStatus');
    var btn = document.getElementById('btnGcRestoreDefault');
    if (!badge || !btn) return;
    if (loading) {
      badge.style.display = 'inline-flex';
      badge.className = 'badge badge-info';
      badge.textContent = 'Đang nạp mặc định...';
      btn.style.display = 'none';
      return;
    }
    if (!state.gcSelectedItem) {
      badge.style.display = 'none';
      btn.style.display = 'none';
      return;
    }
    badge.style.display = 'inline-flex';
    if (count > 0) {
      badge.className = 'badge badge-ok';
      badge.textContent = 'Tự gắn ' + count + ' chỉ số mặc định';
      btn.style.display = 'inline-flex';
    } else {
      badge.className = 'badge badge-muted';
      badge.textContent = 'Không có chỉ số mặc định';
      btn.style.display = 'none';
    }
  }

  var gcOptComposer = createOptionComposer({
    searchId: 'gcOptSearch',
    listId: 'gcOptList',
    paramId: 'gcOptParam',
    addBtnId: 'btnGcOptAdd',
    previewId: 'gcOptDraftPreview',
    getDraft: function () { return state.gcDraftOpt; },
    setDraft: function (d) { state.gcDraftOpt = d; },
    onAdd: function (opt) {
      state.gcOptions.push(opt);
      renderGcOptRows();
    }
  });

  function resetGcBuilder() {
    state.gcInfoSeq++;
    state.gcSelectedItem = null;
    state.gcSelectedItemDefaults = [];
    state.gcOptions = [];
    state.gcEditingIndex = -1;
    gcOptComposer.clear();
    document.getElementById('gcItemSearch').value = '';
    document.getElementById('gcItemChip').innerHTML = '';
    document.getElementById('gcItemQty').value = '1';
    document.getElementById('gcEditHint').style.display = 'none';
    document.getElementById('btnGcCancelEdit').style.display = 'none';
    document.getElementById('btnGcAddItem').textContent = '+ Thêm vật phẩm vào quà';
    updateGcDefaultStatusUi(0, false);
    renderGcOptRows();
  }

  function renderGcVisual(items, errMsg) {
    var box = document.getElementById('gcVisualPreview');
    if (!box) return;
    if (errMsg) {
      box.innerHTML = '<div class="gc-visual-item is-missing"><div class="gc-visual-info"><div class="gc-visual-title" style="color:#fca5a5;">' + esc(errMsg) + '</div></div></div>';
      return;
    }
    if (!items || !items.length) {
      box.innerHTML = '<div style="color:var(--ink-muted);font-size:12.5px;padding:6px 0;">Chưa có vật phẩm nào trong JSON quà.</div>';
      return;
    }
    box.innerHTML = items.map(function (it, idx) {
      var opts = (it.options || []).map(function (o) {
        return '<span class="opt-tag">' + esc(o.label) + '</span>';
      }).join('');
      return '<div class="gc-visual-item' + (it.exists === false ? ' is-missing' : '') + '">'
        + iconHtml(it.icon_id, it.id, '')
        + '<div class="gc-visual-info">'
          + '<div class="gc-visual-title">' + esc(it.name) + ' <span class="num" style="color:var(--accent-hover);">×' + fmt(it.quantity) + '</span></div>'
          + '<div class="gc-visual-meta">ID #' + it.id + '</div>'
          + (opts ? '<div class="item-preview-opts" style="margin-top:4px;">' + opts + '</div>' : '')
        + '</div>'
        + '<div class="toolbar" style="gap:6px;flex-shrink:0;">'
          + '<button type="button" class="btn btn-sm" data-gc-edit-idx="' + idx + '">Sửa</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-gc-rm-idx="' + idx + '">Xóa</button>'
        + '</div>'
        + '</div>';
    }).join('');
    box.querySelectorAll('[data-gc-edit-idx]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var idx = Number(btn.dataset.gcEditIdx);
        var it = items[idx];
        if (!it) return;
        state.gcEditingIndex = idx;
        state.gcSelectedItem = { id: Number(it.id), icon_id: Number(it.icon_id || -1), name: String(it.name || '') };
        state.gcSelectedItemDefaults = [];
        state.gcOptions = (it.options || []).map(function (o) {
          return { id: Number(o.id), name: String(o.name || ('Option #' + o.id)), param: Number(o.param || 0) };
        });
        document.getElementById('gcItemSearch').value = it.name;
        document.getElementById('gcItemQty').value = String(it.quantity || 1);
        document.getElementById('gcItemChip').innerHTML =
          '<span class="selected-chip">' + iconHtml(it.icon_id, it.id, 'item-icon-sm') + ' #' + it.id + ' · ' + esc(it.name) + '</span>';
        gcOptComposer.clear();
        updateGcDefaultStatusUi(0, false);
        document.getElementById('gcDefaultStatus').style.display = 'none';
        document.getElementById('gcEditHint').textContent = 'Đang sửa mục #' + (idx + 1) + ' (' + it.name + ')';
        document.getElementById('gcEditHint').style.display = 'inline-flex';
        document.getElementById('btnGcCancelEdit').style.display = 'inline-flex';
        document.getElementById('btnGcAddItem').textContent = 'Cập nhật vật phẩm';
        renderGcOptRows();
        document.getElementById('gcItemSearch').scrollIntoView({ behavior: 'smooth', block: 'center' });
      });
    });
    box.querySelectorAll('[data-gc-rm-idx]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var idx = Number(btn.dataset.gcRmIdx);
        try {
          var arr = JSON.parse(document.getElementById('gcDetail').value || '[]');
          if (Array.isArray(arr)) {
            arr.splice(idx, 1);
            document.getElementById('gcDetail').value = JSON.stringify(arr);
            if (state.gcEditingIndex === idx) resetGcBuilder();
            else if (state.gcEditingIndex > idx) state.gcEditingIndex--;
            resolveGiftcodeJson(true);
          }
        } catch (e) {}
      });
    });
  }

  async function resolveGiftcodeJson(silent) {
    var raw = document.getElementById('gcDetail').value.trim();
    var res = await apiPost('resolve_items_json', { detail: raw });
    if (!res.ok) {
      renderGcVisual([], res.message || 'JSON không hợp lệ');
      if (!silent) toast(res.message || 'JSON không hợp lệ', 'err');
      return;
    }
    state.gcPreviewItems = res.items || [];
    renderGcVisual(state.gcPreviewItems, null);
    if (!silent) toast('Đã giải mã ' + state.gcPreviewItems.length + ' vật phẩm trong JSON.', 'ok');
  }

  createPaginatedItemPicker('gcItemSearch', 'gcItemList', async function (it) {
    var mySeq = ++state.gcInfoSeq;
    state.gcSelectedItem = it;
    state.gcSelectedItemDefaults = [];
    document.getElementById('gcItemSearch').value = it.name;
    document.getElementById('gcItemChip').innerHTML =
      '<span class="selected-chip">' + iconHtml(it.icon_id, it.id, 'item-icon-sm') + ' #' + it.id + ' · ' + esc(it.name) + '</span>';
    updateGcDefaultStatusUi(0, true);
    try {
      var res = await apiGet('item_default_info', { id: it.id });
      if (mySeq !== state.gcInfoSeq) return;
      if (res && res.ok && res.item) {
        state.gcSelectedItem = res.item;
        state.gcSelectedItemDefaults = Array.isArray(res.default_options) ? res.default_options : [];
        state.gcOptions = state.gcSelectedItemDefaults.map(function (o) {
          return { id: Number(o.id), name: String(o.name || ('Option #' + o.id)), param: Number(o.param || 0) };
        });
        var extra = '';
        if (res.item.description && String(res.item.description).trim() !== '') {
          extra += '<div class="item-preview-desc">' + esc(res.item.description) + '</div>';
        }
        document.getElementById('gcItemChip').innerHTML =
          '<span class="selected-chip">' + iconHtml(res.item.icon_id, res.item.id, 'item-icon-sm') + ' #' + res.item.id + ' · ' + esc(res.item.name)
          + (res.item.type_name ? ' <small style="opacity:0.8;">(' + esc(res.item.type_name) + ')</small>' : '') + '</span>' + extra;
        updateGcDefaultStatusUi(state.gcSelectedItemDefaults.length, false);
        renderGcOptRows();
      } else {
        updateGcDefaultStatusUi(0, false);
      }
    } catch (e) {
      if (mySeq === state.gcInfoSeq) updateGcDefaultStatusUi(0, false);
    }
  });

  document.querySelectorAll('[data-gc-opt-preset]').forEach(function (btn) {
    btn.addEventListener('click', async function () {
      var parts = btn.dataset.gcOptPreset.split(':');
      var oid = Number(parts[0]);
      var param = Number(parts[1]);
      var label = btn.textContent.replace(/^\+\s*/, '').replace(/\s*\(#\d+\)$/, '');
      var data = await apiGet('lookup_options', { q: String(oid) });
      if (data.ok && data.options) {
        var found = data.options.find(function (o) { return Number(o.id) === oid; });
        if (found) label = found.name;
      }
      state.gcOptions.push({ id: oid, name: label, param: param });
      renderGcOptRows();
    });
  });

  document.getElementById('btnGcRestoreDefault').addEventListener('click', function () {
    if (!state.gcSelectedItem) return;
    state.gcOptions = state.gcSelectedItemDefaults.map(function (o) {
      return { id: Number(o.id), name: o.name, param: Number(o.param) };
    });
    renderGcOptRows();
    toast('Đã nạp lại chỉ số mặc định của vật phẩm.', 'ok');
  });

  document.getElementById('btnGcCancelEdit').addEventListener('click', resetGcBuilder);
  document.getElementById('btnGcCheckJson').addEventListener('click', function () { resolveGiftcodeJson(false); });
  document.getElementById('gcDetail').addEventListener('input', debounce(function () { resolveGiftcodeJson(true); }, 350));

  document.getElementById('btnGcAddItem').addEventListener('click', async function () {
    await gcOptComposer.commitPendingIfAny();
    var itemId = state.gcSelectedItem ? state.gcSelectedItem.id : Number(document.getElementById('gcItemSearch').value.trim());
    var qty = Math.max(1, Number(document.getElementById('gcItemQty').value || 1));
    if (isNaN(itemId) || itemId < 0) {
      toast('Chọn vật phẩm hợp lệ trước khi thêm.', 'err');
      return;
    }
    var entry = {
      id: itemId,
      quantity: qty,
      options: state.gcOptions.map(function (o) { return { id: Number(o.id), param: Number(o.param || 0) }; })
    };
    var arr = [];
    try {
      var parsed = JSON.parse(document.getElementById('gcDetail').value || '[]');
      if (Array.isArray(parsed)) arr = parsed;
    } catch (e) {}
    var isEdit = state.gcEditingIndex >= 0 && state.gcEditingIndex < arr.length;
    if (isEdit) {
      arr[state.gcEditingIndex] = entry;
    } else {
      arr.push(entry);
    }
    document.getElementById('gcDetail').value = JSON.stringify(arr);
    resetGcBuilder();
    resolveGiftcodeJson(true);
    toast(isEdit ? ('Đã cập nhật vật phẩm #' + itemId + ' trong JSON quà.') : ('Đã thêm vật phẩm #' + itemId + ' vào JSON quà.'), 'ok');
  });

  document.querySelectorAll('[data-gc-date]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var val = btn.dataset.gcDate;
      var inp = document.getElementById('gcExpired');
      if (val === '2037') {
        inp.value = '2037-12-31T17:00:00';
      } else {
        var d = new Date();
        d.setDate(d.getDate() + Number(val));
        d.setHours(23, 59, 59, 0);
        inp.value = formatLocalDatetimeInput(d);
      }
    });
  });

  async function loadGiftcodes() {
    var data = await apiGet('giftcodes_list');
    var tb = document.getElementById('giftcodesTableBody');
    if (!data.ok || !(data.giftcodes || []).length) {
      tb.innerHTML = '<tr><td colspan="5" class="empty-row">Chưa có giftcode.</td></tr>';
      return;
    }
    state.giftcodes = data.giftcodes;
    tb.innerHTML = data.giftcodes.map(function (g, i) {
      var preview = (g.items_preview || []).map(function (it) {
        return '<span class="gc-table-gift" title="' + esc((it.options || []).map(function (o) { return o.label; }).join(', ')) + '">'
          + iconHtml(it.icon_id, it.id, 'item-icon-sm')
          + esc(it.name) + ' <strong class="num" style="color:var(--accent-hover);">x' + it.quantity + '</strong></span>';
      }).join('');
      return '<tr>'
        + '<td><strong>' + esc(g.code) + '</strong></td>'
        + '<td><div class="gc-table-gifts">' + (preview || '<span style="color:var(--ink-muted);">Trống</span>') + '</div></td>'
        + '<td class="col-num">' + fmt(g.count_left) + '</td>'
        + '<td class="num" style="font-size:12px;">' + esc(g.expired) + '</td>'
        + '<td><div class="toolbar">'
          + '<button type="button" class="btn btn-sm" data-gc-edit="' + i + '">Sửa</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-gc-del="' + g.id + '">Xóa</button>'
        + '</div></td></tr>';
    }).join('');
    tb.querySelectorAll('[data-gc-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var g = state.giftcodes[Number(btn.dataset.gcEdit)];
        document.getElementById('gcId').value = g.id;
        document.getElementById('gcCode').value = g.code;
        document.getElementById('gcCount').value = g.count_left;
        document.getElementById('gcExpired').value = dbDateToInput(g.expired);
        document.getElementById('gcDetail').value = g.detail;
        resolveGiftcodeJson(true);
      });
    });
    tb.querySelectorAll('[data-gc-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        if (!confirm('Xóa giftcode #' + btn.dataset.gcDel + '?')) return;
        var r = await apiPost('giftcode_delete', { id: Number(btn.dataset.gcDel) });
        toast(r.message || 'Đã xóa', r.ok ? 'ok' : 'err');
        if (r.ok) loadGiftcodes();
      });
    });
  }
  document.getElementById('btnGcSave').addEventListener('click', async function () {
    var r = await apiPost('giftcode_save', {
      id: Number(document.getElementById('gcId').value || 0),
      code: document.getElementById('gcCode').value.trim(),
      count_left: Number(document.getElementById('gcCount').value || 0),
      expired: inputToDbDate(document.getElementById('gcExpired').value),
      detail: document.getElementById('gcDetail').value.trim()
    });
    toast(r.message || 'Đã lưu', r.ok ? 'ok' : 'err');
    if (r.ok) { document.getElementById('btnGcReset').click(); loadGiftcodes(); }
  });
  document.getElementById('btnGcReset').addEventListener('click', function () {
    document.getElementById('gcId').value = '0';
    document.getElementById('gcCode').value = '';
    document.getElementById('gcCount').value = '100';
    document.getElementById('gcExpired').value = '2037-12-31T17:00:00';
    document.getElementById('gcDetail').value = '[{"id":457,"quantity":50,"options":[{"id":30,"param":0}]}]';
    resetGcBuilder();
    resolveGiftcodeJson(true);
  });

  // 8. AUDIT LOGS
  async function loadLogs() {
    var data = await apiGet('audit_logs');
    var box = document.getElementById('auditLogList');
    if (!data.ok || !(data.logs || []).length) {
      box.innerHTML = '<div style="color:var(--ink-muted);font-size:13px;">Chưa có nhật ký hoạt động nào.</div>';
      return;
    }
    box.innerHTML = data.logs.map(function (l) {
      return '<div class="log-row"><div class="log-msg"><span class="badge badge-info">' + esc(l.module) + '</span> <strong>' + esc(l.actor) + '</strong>: ' + esc(l.message) + '</div><div class="log-meta">' + esc(l.time) + ' · ' + esc(l.ip || '') + '</div></div>';
    }).join('');
  }
  document.getElementById('btnReloadLogs').addEventListener('click', loadLogs);

  // Badge Modal composer + item picker (initialized after createOptionComposer & createPaginatedItemPicker exist)
  var badgeOptComposer = createOptionComposer({
    searchId: 'badgeOptSearch',
    listId: 'badgeOptList',
    paramId: 'badgeOptParam',
    addBtnId: 'btnBadgeOptAdd',
    previewId: 'badgeOptDraftPreview',
    getDraft: function () { return state.badgeDraftOpt; },
    setDraft: function (d) { state.badgeDraftOpt = d; },
    onAdd: function (opt) {
      state.badgeOptions.push(opt);
      renderBadgeOptRows();
    }
  });

  createPaginatedItemPicker('badgeItemSearch', 'badgeItemList', function (it) {
    state.badgeSelectedItem = it;
    document.getElementById('badgeItemId').value = String(it.id);
    document.getElementById('badgeItemSearch').value = it.name;
    document.getElementById('badgeItemChip').innerHTML =
      '<span class="selected-chip">' + iconHtml(it.icon_id, it.id, 'item-icon-sm') + ' #' + it.id + ' · ' + esc(it.name) + '</span>';
  });

  document.getElementById('badgeItemId').addEventListener('input', function () {
    var val = Number(this.value);
    if (isNaN(val) || val < 0) {
      state.badgeSelectedItem = null;
      document.getElementById('badgeItemChip').innerHTML = '';
    }
  });

  function openBadgeModal(b) {
    badgeOptComposer.clear();
    if (b) {
      document.getElementById('badgeModalTitle').textContent = 'Sửa Danh Hiệu #' + b.id;
      document.getElementById('badgeId').value = String(b.id);
      document.getElementById('badgeName').value = String(b.NAME || '');
      document.getElementById('badgeEffectId').value = String(b.idEffect != null ? b.idEffect : 0);
      document.getElementById('badgeItemId').value = String(b.idItem != null ? b.idItem : -1);
      document.getElementById('badgeItemSearch').value = b.item_name ? String(b.item_name) : '';
      if (Number(b.idItem) >= 0) {
        state.badgeSelectedItem = { id: Number(b.idItem), icon_id: Number(b.icon_id || -1), name: String(b.item_name || ('Item #' + b.idItem)) };
        document.getElementById('badgeItemChip').innerHTML =
          '<span class="selected-chip">' + iconHtml(b.icon_id, b.idItem, 'item-icon-sm') + ' #' + b.idItem + ' · ' + esc(b.item_name || ('Item #' + b.idItem)) + '</span>';
      } else {
        state.badgeSelectedItem = null;
        document.getElementById('badgeItemChip').innerHTML = '';
      }
      state.badgeOptions = (b.options_parsed || []).map(function (o) {
        return {
          id: Number(o.id || 0),
          name: String(o.tpl_name || o.name || ('Option #' + o.id)),
          param: Number(o.param || 0)
        };
      });
    } else {
      document.getElementById('badgeModalTitle').textContent = 'Thêm Danh Hiệu Mới';
      document.getElementById('badgeId').value = '0';
      document.getElementById('badgeName').value = '';
      document.getElementById('badgeEffectId').value = '0';
      document.getElementById('badgeItemId').value = '-1';
      document.getElementById('badgeItemSearch').value = '';
      state.badgeSelectedItem = null;
      document.getElementById('badgeItemChip').innerHTML = '';
      state.badgeOptions = [];
    }
    renderBadgeOptRows();
    document.getElementById('badgeModal').classList.add('is-open');
  }

  document.getElementById('btnBadgeNew').addEventListener('click', function () { openBadgeModal(null); });
  document.getElementById('badgeModalClose').addEventListener('click', function () {
    document.getElementById('badgeModal').classList.remove('is-open');
  });
  document.getElementById('btnBadgeCancel').addEventListener('click', function () {
    document.getElementById('badgeModal').classList.remove('is-open');
  });

  document.getElementById('btnBadgeSave').addEventListener('click', async function () {
    await badgeOptComposer.commitPendingIfAny();
    var id = Number(document.getElementById('badgeId').value || 0);
    var name = document.getElementById('badgeName').value.trim();
    var idEffect = Number(document.getElementById('badgeEffectId').value || 0);
    var idItem = Number(document.getElementById('badgeItemId').value);
    if (isNaN(idItem)) idItem = -1;
    if (!name) {
      toast('Tên danh hiệu không được để trống.', 'err');
      return;
    }
    var btn = this;
    btn.disabled = true;
    var res = await apiPost('badge_save', {
      id: id,
      NAME: name,
      idEffect: isNaN(idEffect) ? 0 : idEffect,
      idItem: idItem,
      options: state.badgeOptions.map(function (o) { return { id: Number(o.id), param: Number(o.param || 0) }; })
    });
    btn.disabled = false;
    toast(res.message || (res.ok ? 'Đã lưu danh hiệu!' : 'Lưu danh hiệu thất bại'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      document.getElementById('badgeModal').classList.remove('is-open');
      loadBadges();
    }
  });

  var dynModalCloseBtn = document.getElementById('dynModalClose');
  if (dynModalCloseBtn) {
    dynModalCloseBtn.addEventListener('click', closeModal);
  }

  // Backdrop click & Escape to close open modals
  document.querySelectorAll('.modal-backdrop').forEach(function (bd) {
    bd.addEventListener('click', function (e) {
      if (e.target === bd) bd.classList.remove('is-open');
    });
  });
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape') {
      document.querySelectorAll('.modal-backdrop.is-open').forEach(function (bd) {
        bd.classList.remove('is-open');
      });
    }
  });

  // Expose shared Admin Core API for modular extensions (admin_ops.js & admin_data.js)
  window.NRO_ADMIN_CORE = {
    apiGet: apiGet,
    apiPost: apiPost,
    esc: esc,
    fmt: fmt,
    iconHtml: iconHtml,
    headIconHtml: headIconHtml,
    npcIconHtml: npcIconHtml,
    flagIconHtml: flagIconHtml,
    partIconHtml: partIconHtml,
    optionLabel: optionLabel,
    planetLabel: planetLabel,
    toast: toast,
    debounce: debounce,
    createPaginatedItemPicker: createPaginatedItemPicker,
    createOptionComposer: createOptionComposer,
    renderOptionTable: renderOptionTable,
    registerViewLoader: registerViewLoader,
    switchView: switchView,
    openModal: openModal,
    closeModal: closeModal,
    state: state
  };

  // Quick EXP control on Overview Dashboard
  document.querySelectorAll('[data-ov-exp]').forEach(function (chip) {
    chip.addEventListener('click', function () {
      var inp = document.getElementById('ovRateExp');
      if (inp) inp.value = chip.dataset.ovExp;
    });
  });

  var btnOvSaveExp = document.getElementById('btnOvSaveExp');
  if (btnOvSaveExp) {
    btnOvSaveExp.addEventListener('click', async function () {
      var expVal = Math.max(1, Math.min(127, Number(document.getElementById('ovRateExp').value || 1)));
      var ann = Boolean(document.getElementById('ovRateExpAnnounce').checked);
      btnOvSaveExp.disabled = true;
      var res = await apiPost('ops_update_rates', { rate_exp: expVal, announce: ann });
      btnOvSaveExp.disabled = false;
      toast(res.message || (res.ok ? ('Đã cập nhật EXP x' + expVal) : 'Lỗi cập nhật EXP'), res.ok ? 'ok' : 'err');
      if (res.ok && res.rates) {
        var badge = document.getElementById('ovExpBadge');
        if (badge) badge.textContent = 'EXP x' + res.rates.rate_exp;
        document.getElementById('ovRateExp').value = String(res.rates.rate_exp);
      }
    });
  }

  // 1C-B. HÀO QUANG LIVE (3-layer Aura Live Control)
  (function initAuraLiveControls() {
    var presetSel = document.getElementById('auraPresetSelect');
    var ringSel = document.getElementById('auraRingSelect');
    var backSel = document.getElementById('auraBackSelect');
    var frontSel = document.getElementById('auraFrontSelect');
    var targetInp = document.getElementById('auraPlayerTarget');
    var quickPickSel = document.getElementById('auraOnlineQuickPick');
    var refreshOnlineBtn = document.getElementById('btnAuraRefreshOnline');
    var swatchGrid = document.getElementById('auraSwatchGrid');
    var statusEl = document.getElementById('auraLiveStatus');
    if (!presetSel || !targetInp) return;

    var AURA_PRESETS = [
      { id: 285, name: 'Bản Năng Vô Cực', c1: '#e2f4ff', c2: '#60a5fa' },
      { id: 286, name: 'Bản Năng Hủy Diệt', c1: '#c084fc', c2: '#7e22ce' },
      { id: 287, name: 'SSJ Thần Long', c1: '#fde047', c2: '#f59e0b' },
      { id: 288, name: 'Thần Kiếm Băng Giá', c1: '#38bdf8', c2: '#0284c7' },
      { id: 289, name: 'Phượng Hoàng Lửa', c1: '#fb923c', c2: '#dc2626' },
      { id: 290, name: 'Lôi Thần Hắc Ám', c1: '#818cf8', c2: '#312e81' },
      { id: 291, name: 'Long Ngọc Lục Bảo', c1: '#34d399', c2: '#059669' },
      { id: 292, name: 'Thiên Sứ Thánh Quang', c1: '#fef9c3', c2: '#eab308' },
      { id: 293, name: 'Huyết Ma Chiến Thần', c1: '#f87171', c2: '#991b1b' },
      { id: 294, name: 'Tinh Tú Vũ Trụ', c1: '#f472b6', c2: '#38bdf8' }
    ];

    function setAuraStatus(msg, kind) {
      if (!statusEl) return;
      statusEl.style.display = 'block';
      statusEl.className = 'save-status-banner ' + (kind === 'ok' ? 'is-ok' : (kind === 'warn' ? 'is-warn' : 'is-err'));
      statusEl.textContent = msg;
    }

    function syncPresetLayers(id) {
      if (id >= 285 && id <= 294) {
        presetSel.value = String(id);
        if (backSel) backSel.value = String(id);
        if (frontSel) frontSel.value = String(id + 10);
        if (ringSel) ringSel.value = String(id + 20);
      }
      if (swatchGrid) {
        swatchGrid.querySelectorAll('[data-aura-swatch]').forEach(function (card) {
          var active = Number(card.dataset.auraSwatch) === id;
          card.style.borderColor = active ? '#f59e0b' : 'rgba(148,163,184,0.22)';
          card.style.boxShadow = active ? '0 0 0 2px rgba(245,158,11,0.32)' : 'none';
          card.style.background = active ? 'rgba(245,158,11,0.12)' : 'var(--surface-2)';
        });
      }
    }

    function renderSwatches() {
      if (!swatchGrid) return;
      swatchGrid.innerHTML = AURA_PRESETS.map(function (a) {
        return '<button type="button" data-aura-swatch="' + a.id + '" style="'
          + 'display:flex;align-items:center;gap:9px;padding:8px 10px;border-radius:10px;'
          + 'border:1px solid rgba(148,163,184,0.22);background:var(--surface-2);color:var(--ink);'
          + 'cursor:pointer;text-align:left;transition:border-color .15s,background .15s;">'
          + '<span style="width:24px;height:24px;border-radius:50%;flex-shrink:0;'
          + 'border:1px solid rgba(255,255,255,0.45);'
          + 'background:radial-gradient(circle at 35% 30%,' + a.c1 + ',' + a.c2 + ' 72%);'
          + 'box-shadow:0 0 10px ' + a.c2 + ';"></span>'
          + '<span style="min-width:0;line-height:1.25;">'
          + '<strong style="display:block;font-size:12px;color:#fff;">#' + a.id + '</strong>'
          + '<span style="display:block;font-size:11.5px;color:var(--ink-muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">' + esc(a.name) + '</span>'
          + '</span></button>';
      }).join('');
      swatchGrid.querySelectorAll('[data-aura-swatch]').forEach(function (card) {
        card.addEventListener('click', function () {
          syncPresetLayers(Number(card.dataset.auraSwatch || 285));
        });
      });
      syncPresetLayers(Number(presetSel.value || 285));
    }

    function populateOnlineQuickPick(list, statusText) {
      if (!quickPickSel) return;
      var items = Array.isArray(list) ? list : [];
      var curVal = quickPickSel.value;
      if (!items.length) {
        quickPickSel.innerHTML = '<option value="">' + esc(statusText || '-- Chưa có nhân vật online --') + '</option>';
        quickPickSel.value = '';
        return;
      }
      quickPickSel.innerHTML = '<option value="">-- Chọn nhân vật Online (' + items.length + ') --</option>'
        + items.map(function (op) {
            var label = '#' + op.id + ' · ' + (op.name || ('Player ' + op.id));
            if (op.map_name) label += ' (' + op.map_name + ')';
            else if (op.map_id != null) label += ' (Map ' + op.map_id + ')';
            return '<option value="' + esc(String(op.id)) + '" data-name="' + esc(String(op.name || '')) + '">' + esc(label) + '</option>';
          }).join('');
      var stillOnline = curVal && items.some(function (op) { return String(op.id) === curVal; });
      quickPickSel.value = stillOnline ? curVal : '';
      if (curVal && !stillOnline) {
        setAuraStatus('Nhân vật #' + curVal + ' đã rời mạng, đã đặt lại lựa chọn.', 'warn');
      }
    }

    async function refreshAuraOnline(forceFetch) {
      if (Array.isArray(state.onlinePlayers) && state.onlinePlayers.length && !forceFetch) {
        populateOnlineQuickPick(state.onlinePlayers);
        return;
      }
      populateOnlineQuickPick(state.onlinePlayers || [], '-- Đang tải danh sách online... --');
      try {
        var res = await apiGet('overview');
        if (res && res.ok && res.server) {
          if (res.server.online === false) {
            state.onlinePlayers = [];
            populateOnlineQuickPick([], '-- Live Bridge đang ngoại tuyến --');
            if (forceFetch) toast('Live Bridge đang ngoại tuyến.', 'err');
            setAuraStatus('Live Bridge đang ngoại tuyến.', 'err');
            return;
          }
          var list = Array.isArray(res.server.online_list) ? res.server.online_list : [];
          state.onlinePlayers = list;
          if (!list.length) {
            populateOnlineQuickPick([], '-- Chưa có nhân vật online --');
            if (forceFetch) toast('Hiện chưa có nhân vật nào online.', 'info');
            setAuraStatus('Hiện chưa có nhân vật nào online.', 'info');
          } else {
            populateOnlineQuickPick(list);
            if (forceFetch) toast('Đã làm mới: ' + list.length + ' nhân vật online.', 'ok');
          }
        } else {
          populateOnlineQuickPick(state.onlinePlayers || [], '-- Không đọc được dữ liệu máy chủ --');
          if (forceFetch) toast('Không thể lấy danh sách online.', 'err');
          setAuraStatus('Không thể lấy danh sách online.', 'err');
        }
      } catch (e) {
        populateOnlineQuickPick(state.onlinePlayers || [], '-- Lỗi kết nối API overview --');
        if (forceFetch) toast('Lỗi kết nối khi làm mới danh sách online.', 'err');
        setAuraStatus('Lỗi kết nối khi làm mới danh sách online.', 'err');
      }
    }
    window.__nroRefreshAuraOnline = refreshAuraOnline;

    if (quickPickSel) {
      quickPickSel.addEventListener('change', function () {
        var opt = quickPickSel.options[quickPickSel.selectedIndex];
        if (!opt || !opt.value) return;
        targetInp.value = opt.value;
        var pName = opt.getAttribute('data-name') || '';
        setAuraStatus('Đã chọn nhân vật #' + opt.value + (pName ? ' (' + pName + ')' : '') + '.', 'ok');
      });
    }
    if (refreshOnlineBtn) {
      refreshOnlineBtn.addEventListener('click', function () {
        refreshAuraOnline(true);
      });
    }

    presetSel.addEventListener('change', function () {
      syncPresetLayers(Number(presetSel.value || 285));
    });

    renderSwatches();
    populateOnlineQuickPick(state.onlinePlayers || []);

    async function sendAuraAction(mode, btn) {
      var rawTarget = targetInp.value.trim();
      if (!rawTarget) {
        toast('Vui lòng nhập ID hoặc tên nhân vật đang Online.', 'err');
        setAuraStatus('Thiếu ID hoặc tên nhân vật.', 'err');
        return;
      }
      var payload = { mode: mode };
      if (/^\d+$/.test(rawTarget)) {
        payload.player_id = Number(rawTarget);
      } else {
        payload.player_name = rawTarget;
      }

      if (mode === 'full') {
        payload.aura_id = Number(presetSel.value || 285);
      } else if (mode === 'mix') {
        payload.ring_id = Number(ringSel ? ringSel.value : 0);
        payload.aura_id = Number(backSel ? backSel.value : 0);
        payload.front_id = Number(frontSel ? frontSel.value : 0);
        if (!payload.ring_id && !payload.aura_id && !payload.front_id) {
          toast('Chọn ít nhất 1 lớp (Vòng / Lửa / Tia Sét) để phối lớp.', 'err');
          setAuraStatus('Chưa chọn lớp nào để phối.', 'err');
          return;
        }
      }

      if (btn) btn.disabled = true;
      setAuraStatus('Đang gửi lệnh Hào Quang (' + mode + ')...', 'warn');
      try {
        var res = await apiPost('aura_action', payload);
        var msg = res.message || (res.ok ? 'Đã áp dụng Hào Quang Live thành công!' : 'Thao tác Hào Quang thất bại.');
        toast(msg, res.ok ? 'ok' : 'err');
        setAuraStatus(msg, res.ok ? 'ok' : 'err');
      } catch (e) {
        toast('Lỗi kết nối API aura_action.', 'err');
        setAuraStatus('Lỗi kết nối API aura_action.', 'err');
      } finally {
        if (btn) btn.disabled = false;
      }
    }

    var btnFull = document.getElementById('btnAuraFull');
    var btnMix = document.getElementById('btnAuraMix');
    var btnAuto = document.getElementById('btnAuraAuto');
    var btnOff = document.getElementById('btnAuraOff');
    if (btnFull) btnFull.addEventListener('click', function () { sendAuraAction('full', btnFull); });
    if (btnMix) btnMix.addEventListener('click', function () { sendAuraAction('mix', btnMix); });
    if (btnAuto) btnAuto.addEventListener('click', function () { sendAuraAction('auto', btnAuto); });
    if (btnOff) btnOff.addEventListener('click', function () { sendAuraAction('off', btnOff); });
  })();

  // Boot
  loadOverview();
})();
