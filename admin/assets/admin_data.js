(function () {
  'use strict';

  var CORE = window.NRO_ADMIN_CORE;
  if (!CORE) {
    console.error('[admin_data] window.NRO_ADMIN_CORE chưa sẵn sàng.');
    return;
  }

  var apiGet = CORE.apiGet;
  var apiPost = CORE.apiPost;
  var esc = CORE.esc;
  var fmt = CORE.fmt;
  var iconHtml = CORE.iconHtml;
  var headIconHtml = CORE.headIconHtml || function () { return ''; };
  var npcIconHtml = CORE.npcIconHtml || function () { return ''; };
  var partIconHtml = CORE.partIconHtml || function () { return ''; };
  var optionLabel = CORE.optionLabel;
  var toast = CORE.toast;
  var debounce = CORE.debounce;
  var openModal = CORE.openModal;
  var closeModal = CORE.closeModal;

  /* =========================================================================
   * SHARED CONSTANTS & HELPERS
   * ========================================================================= */

  var PLANETS = [
    { id: 0, label: 'Trái Đất', badge: 'badge-info' },
    { id: 1, label: 'Namếc', badge: 'badge-ok' },
    { id: 2, label: 'Xayda', badge: 'badge-err' },
    { id: 3, label: 'Chung / Khác', badge: 'badge-muted' }
  ];

  function planetBadge(pid) {
    var n = Number(pid);
    if (n === 0) return '<span class="badge badge-info">Trái Đất (0)</span>';
    if (n === 1) return '<span class="badge badge-ok">Namếc (1)</span>';
    if (n === 2) return '<span class="badge badge-err">Xayda (2)</span>';
    return '<span class="badge badge-muted">Chung (' + esc(String(isNaN(n) ? 3 : n)) + ')</span>';
  }

  var TYPE_SELL_MAP = {
    0: { label: 'Vàng', badge: 'badge-warn' },
    1: { label: 'Ngọc xanh', badge: 'badge-ok' },
    2: { label: 'Đổi vật phẩm (Spec)', badge: 'badge-info' },
    3: { label: 'Hồng ngọc', badge: 'badge-err' },
    4: { label: 'Điểm / Khác', badge: 'badge-muted' }
  };

  function typeSellBadge(typeSell, iconSpec) {
    var t = Number(typeSell || 0);
    var info = TYPE_SELL_MAP[t] || { label: 'Loại #' + t, badge: 'badge-muted' };
    var extra = '';
    if (Number(iconSpec || 0) > 0) {
      extra = ' <span style="display:inline-flex;align-items:center;gap:4px;margin-left:4px;">'
        + iconHtml(Number(iconSpec), 0, 'item-icon-sm')
        + '<small class="num" style="color:var(--ink-muted);">spec:' + Number(iconSpec) + '</small></span>';
    }
    return '<span class="badge ' + info.badge + '">' + esc(info.label) + '</span>' + extra;
  }

  var ITEM_TYPES = [
    { id: 0, label: '0 · Áo' },
    { id: 1, label: '1 · Quần' },
    { id: 2, label: '2 · Găng' },
    { id: 3, label: '3 · Giày' },
    { id: 4, label: '4 · Rada' },
    { id: 5, label: '5 · Cải trang' },
    { id: 6, label: '6 · Đậu thần' },
    { id: 7, label: '7 · Sách kỹ năng' },
    { id: 8, label: '8 · Vật phẩm nhiệm vụ' },
    { id: 9, label: '9 · Vàng' },
    { id: 10, label: '10 · Ngọc' },
    { id: 11, label: '11 · Đeo lưng / Cờ' },
    { id: 12, label: '12 · Ngọc rồng' },
    { id: 13, label: '13 · Bùa' },
    { id: 14, label: '14 · Đá nâng cấp' },
    { id: 15, label: '15 · Mảnh đá vụn' },
    { id: 16, label: '16 · Bình nước phép' },
    { id: 21, label: '21 · Pet / Linh thú' },
    { id: 22, label: '22 · Vệ tinh' },
    { id: 23, label: '23 · Thú cưỡi / Bay' },
    { id: 24, label: '24 · Cờ bay' },
    { id: 25, label: '25 · Rada dò ngọc' },
    { id: 27, label: '27 · Vật phẩm sử dụng / Rương' },
    { id: 29, label: '29 · Thức ăn' },
    { id: 30, label: '30 · Sao pha lê' },
    { id: 31, label: '31 · Bánh trung thu' },
    { id: 32, label: '32 · Giáp luyện tập' },
    { id: 33, label: '33 · Thẻ Radar' },
    { id: 35, label: '35 · Pet / Khác' },
    { id: 72, label: '72 · Linh thú' },
    { id: 73, label: '73 · Danh hiệu' }
  ];

  function itemTypeLabel(t) {
    var n = Number(t);
    var found = ITEM_TYPES.find(function (x) { return x.id === n; });
    return found ? found.label : ('Loại ' + n);
  }

  var PART_TYPES = {
    0: '0 · Đầu (Head)',
    1: '1 · Thân (Body)',
    2: '2 · Chân (Leg)',
    3: '3 · Túi / Cờ (Bag)'
  };

  var RADAR_RANKS = {
    0: { label: 'C (0)', badge: 'badge-muted' },
    1: { label: 'B (1)', badge: 'badge-info' },
    2: { label: 'A (2)', badge: 'badge-ok' },
    3: { label: 'S (3)', badge: 'badge-warn' },
    4: { label: 'SS (4)', badge: 'badge-err' },
    5: { label: 'SSS (5)', badge: 'badge-err' },
    6: { label: 'UR (6)', badge: 'badge-err' }
  };

  function radarRankBadge(r) {
    var n = Number(r || 0);
    var info = RADAR_RANKS[n] || { label: 'Rank ' + n, badge: 'badge-muted' };
    return '<span class="badge ' + info.badge + '">' + esc(info.label) + '</span>';
  }

  function renderPagerBar(container, page, perPage, total, onPageChange) {
    if (!container) return;
    var totalNum = Math.max(0, Number(total || 0));
    var pp = Math.max(1, Number(perPage || 30));
    var totalPages = Math.max(1, Math.ceil(totalNum / pp));
    var cur = Math.min(Math.max(1, Number(page || 1)), totalPages);
    var start = totalNum === 0 ? 0 : ((cur - 1) * pp + 1);
    var end = Math.min(totalNum, cur * pp);

    container.innerHTML = ''
      + '<div>Hiển thị <strong>' + fmt(start) + '–' + fmt(end) + '</strong> / <strong>' + fmt(totalNum) + '</strong> bản ghi · Trang <strong>' + cur + '</strong>/' + totalPages + '</div>'
      + '<div class="toolbar">'
        + '<button type="button" class="btn btn-sm" data-pg="first"' + (cur <= 1 ? ' disabled' : '') + '>« Đầu</button>'
        + '<button type="button" class="btn btn-sm" data-pg="prev"' + (cur <= 1 ? ' disabled' : '') + '>‹ Trước</button>'
        + '<button type="button" class="btn btn-sm" data-pg="next"' + (cur >= totalPages ? ' disabled' : '') + '>Sau ›</button>'
        + '<button type="button" class="btn btn-sm" data-pg="last"' + (cur >= totalPages ? ' disabled' : '') + '>Cuối »</button>'
      + '</div>';

    container.querySelectorAll('[data-pg]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var act = btn.dataset.pg;
        var next = cur;
        if (act === 'first') next = 1;
        else if (act === 'prev') next = Math.max(1, cur - 1);
        else if (act === 'next') next = Math.min(totalPages, cur + 1);
        else if (act === 'last') next = totalPages;
        if (next !== cur) onPageChange(next);
      });
    });
  }

  function prettyJsonOrNull(str) {
    try {
      var parsed = JSON.parse(String(str || ''));
      return JSON.stringify(parsed, null, 2);
    } catch (e) {
      return null;
    }
  }

  function compactJsonOrNull(str) {
    try {
      var parsed = JSON.parse(String(str || ''));
      return JSON.stringify(parsed);
    } catch (e) {
      return null;
    }
  }

  function renderOptionTags(opts) {
    if (!Array.isArray(opts) || !opts.length) {
      return '<span style="color:var(--ink-muted);font-size:12px;">Không có</span>';
    }
    return '<div class="opt-tags-wrap">' + opts.map(function (o) {
      var lbl = o.label || optionLabel(o.name || ('Option #' + o.id), o.param);
      var extra = (o.activeCard != null && Number(o.activeCard) > 0)
        ? ' [Lv' + Number(o.activeCard) + ']'
        : '';
      return '<span class="opt-tag" title="ID #' + Number(o.id) + ' · Param=' + Number(o.param) + '">'
        + esc(lbl + extra) + '</span>';
    }).join('') + '</div>';
  }

  /* =========================================================================
   * MODULE 09 — CỬA HÀNG NPC SHOP (#view-shops)
   * ========================================================================= */

  var shopState = {
    mounted: false,
    shops: [],
    npcs: [],
    expandedShops: {},
    selectedShopId: 0,
    selectedTabId: 0,
    treeQuery: '',
    itemQuery: '',
    items: []
  };

  function ensureShopsView() {
    var root = document.getElementById('view-shops');
    if (!root || shopState.mounted) return;
    shopState.mounted = true;

    root.innerHTML = ''
      + '<div class="kpi-row-compact" id="shopsKpiRow"></div>'
      + '<div class="card">'
        + '<div class="card-head">'
          + '<h2>Quản Lý Cửa Hàng NPC Shop</h2>'
          + '<div class="toolbar">'
            + '<button type="button" id="btnShopCreate" class="btn btn-primary">+ Tạo Shop</button>'
            + '<button type="button" id="btnShopReloadHot" class="btn btn-ok">Reload Shop nóng</button>'
            + '<button type="button" id="btnShopRefresh" class="btn">Tải lại</button>'
          + '</div>'
        + '</div>'
      + '</div>'
      + '<div class="split-tree">'
        + '<div class="card split-tree-left">'
          + '<div class="card-head" style="gap:8px;">'
            + '<h3>Cây Shop → Tab</h3>'
            + '<input id="shopTreeSearch" class="input" style="padding:6px 10px;font-size:12.5px;" placeholder="Lọc NPC, tag, tab...">'
          + '</div>'
          + '<div id="shopTreeBody"></div>'
        + '</div>'
        + '<div class="card split-tree-right">'
          + '<div class="card-head" id="shopRightHead">'
            + '<div>'
              + '<h3 id="shopRightTitle">Chọn 1 Tab Shop ở cột trái</h3>'
              + '<div id="shopRightSub" style="font-size:12px;color:var(--ink-muted);margin-top:2px;"></div>'
            + '</div>'
            + '<div class="toolbar" id="shopRightActions"></div>'
          + '</div>'
          + '<div class="card-body" style="padding:12px 16px;border-bottom:1px solid var(--border);display:flex;flex-wrap:wrap;gap:10px;align-items:center;justify-content:space-between;">'
            + '<input id="shopItemFilter" class="input" style="max-width:320px;" placeholder="Tìm vật phẩm trong tab (tên hoặc ID)...">'
            + '<div id="shopItemCountMeta" style="font-size:12.5px;color:var(--ink-muted);"></div>'
          + '</div>'
          + '<div class="table-wrap">'
            + '<table class="table">'
              + '<thead><tr>'
                + '<th>ID</th>'
                + '<th>Vật phẩm</th>'
                + '<th>Giá &amp; Loại tiền</th>'
                + '<th>Trạng thái</th>'
                + '<th>Chỉ số Option</th>'
                + '<th style="width:130px;">Thao tác</th>'
              + '</tr></thead>'
              + '<tbody id="shopItemsBody">'
                + '<tr><td colspan="6" class="empty-row">Chọn 1 Tab Shop để xem danh sách vật phẩm đang bán.</td></tr>'
              + '</tbody>'
            + '</table>'
          + '</div>'
        + '</div>'
      + '</div>';

    document.getElementById('btnShopCreate').addEventListener('click', function () {
      openShopModal(null);
    });

    document.getElementById('btnShopRefresh').addEventListener('click', function () {
      loadShopsTree(true);
    });

    document.getElementById('btnShopReloadHot').addEventListener('click', async function () {
      var btn = this;
      btn.disabled = true;
      var res = await apiPost('live_op', { op: 'reload_shop' });
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã reload Shop nóng trên Java Server!' : 'Không thể reload Shop nóng.'), res.ok ? 'ok' : 'err');
    });

    document.getElementById('shopTreeSearch').addEventListener('input', debounce(function (e) {
      shopState.treeQuery = (e.target.value || '').trim().toLowerCase();
      renderShopTree();
    }, 150));

    document.getElementById('shopItemFilter').addEventListener('input', debounce(function (e) {
      shopState.itemQuery = (e.target.value || '').trim();
      if (shopState.selectedTabId > 0) {
        loadShopItems(shopState.selectedTabId);
      }
    }, 200));
  }

  function findShopById(id) {
    return shopState.shops.find(function (s) { return Number(s.id) === Number(id); }) || null;
  }

  function findTabById(tabId) {
    for (var i = 0; i < shopState.shops.length; i++) {
      var s = shopState.shops[i];
      var tabs = s.tabs || [];
      for (var j = 0; j < tabs.length; j++) {
        if (Number(tabs[j].id) === Number(tabId)) {
          return { shop: s, tab: tabs[j] };
        }
      }
    }
    return null;
  }

  function renderShopsKpi() {
    var box = document.getElementById('shopsKpiRow');
    if (!box) return;
    var totalShops = shopState.shops.length;
    var totalTabs = 0;
    var totalItemsAll = 0;
    shopState.shops.forEach(function (s) {
      var tabs = s.tabs || [];
      totalTabs += tabs.length;
      tabs.forEach(function (t) { totalItemsAll += Number(t.item_count || 0); });
    });
    box.innerHTML = [
      { label: 'Tổng Cửa Hàng (Shop)', val: fmt(totalShops), cls: '' },
      { label: 'Tổng Tab Cửa Hàng', val: fmt(totalTabs), cls: 'is-accent' },
      { label: 'Tổng Mặt Hàng Đang Cấu Hình', val: fmt(totalItemsAll), cls: 'is-ok' },
      { label: 'NPC Danh Mục', val: fmt(shopState.npcs.length), cls: '' }
    ].map(function (c) {
      return '<div class="stat-card"><div class="stat-label">' + esc(c.label) + '</div><div class="stat-value ' + c.cls + '">' + esc(c.val) + '</div></div>';
    }).join('');
  }

  async function loadShopsTree(keepSelection) {
    ensureShopsView();
    var data = await apiGet('shops_tree');
    if (!data.ok) {
      toast(data.message || 'Lỗi tải cây cửa hàng NPC Shop', 'err');
      return;
    }
    shopState.shops = Array.isArray(data.shops) ? data.shops : [];
    shopState.npcs = Array.isArray(data.npcs) ? data.npcs : [];

    // Pick initial tab if none selected or selected tab was deleted
    var existing = keepSelection && shopState.selectedTabId ? findTabById(shopState.selectedTabId) : null;
    if (!existing) {
      shopState.selectedTabId = 0;
      shopState.selectedShopId = 0;
      for (var i = 0; i < shopState.shops.length; i++) {
        var s = shopState.shops[i];
        if (s.tabs && s.tabs.length) {
          shopState.selectedShopId = Number(s.id);
          shopState.selectedTabId = Number(s.tabs[0].id);
          shopState.expandedShops[s.id] = true;
          break;
        }
      }
      if (!shopState.selectedShopId && shopState.shops.length) {
        shopState.selectedShopId = Number(shopState.shops[0].id);
        shopState.expandedShops[shopState.shops[0].id] = true;
      }
    } else {
      shopState.selectedShopId = Number(existing.shop.id);
      shopState.expandedShops[existing.shop.id] = true;
    }

    renderShopsKpi();
    renderShopTree();
    renderShopRightHeader();
    if (shopState.selectedTabId > 0) {
      loadShopItems(shopState.selectedTabId);
    } else {
      var tb = document.getElementById('shopItemsBody');
      if (tb) tb.innerHTML = '<tr><td colspan="6" class="empty-row">Chưa có Tab Shop nào được chọn. Hãy tạo Tab hoặc chọn 1 Tab ở cột trái.</td></tr>';
    }
  }

  function renderShopTree() {
    var box = document.getElementById('shopTreeBody');
    if (!box) return;
    var q = shopState.treeQuery;
    var filtered = shopState.shops.filter(function (s) {
      if (!q) return true;
      var hay = [s.id, s.npc_id, s.npc_name, s.tag_name].join(' ').toLowerCase();
      if (hay.indexOf(q) !== -1) return true;
      return (s.tabs || []).some(function (t) {
        return String(t.NAME || '').toLowerCase().indexOf(q) !== -1 || String(t.id) === q;
      });
    });

    if (!filtered.length) {
      box.innerHTML = '<div style="padding:18px;text-align:center;color:var(--ink-muted);font-size:13px;">Không có cửa hàng nào khớp bộ lọc.</div>';
      return;
    }

    box.innerHTML = filtered.map(function (s) {
      var sid = Number(s.id);
      var isOpen = q ? true : Boolean(shopState.expandedShops[sid]);
      var tabs = s.tabs || [];
      var tabRows = tabs.filter(function (t) {
        if (!q) return true;
        var shopMatch = [s.id, s.npc_id, s.npc_name, s.tag_name].join(' ').toLowerCase().indexOf(q) !== -1;
        return shopMatch || String(t.NAME || '').toLowerCase().indexOf(q) !== -1 || String(t.id) === q;
      });

      var childrenHtml = '';
      if (isOpen) {
        childrenHtml = '<div class="tree-children">'
          + (tabRows.length ? tabRows.map(function (t) {
              var tid = Number(t.id);
              var active = tid === Number(shopState.selectedTabId);
              var cleanName = String(t.NAME || ('Tab #' + tid)).replace(/<>/g, ' · ');
              return '<div style="display:flex;align-items:center;gap:4px;">'
                + '<button type="button" class="tree-item ' + (active ? 'is-active' : '') + '" data-select-tab="' + tid + '" style="flex:1;min-width:0;">'
                  + '<span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;" title="' + esc(t.NAME || '') + '">' + esc(cleanName) + '</span>'
                  + '<span class="badge badge-muted" style="font-size:10.5px;">' + fmt(t.item_count || 0) + '</span>'
                + '</button>'
                + '<button type="button" class="btn btn-sm" style="padding:4px 7px;" title="Sửa Tab" data-edit-tab="' + tid + '">✎</button>'
                + '<button type="button" class="btn btn-sm btn-danger" style="padding:4px 7px;" title="Xóa Tab" data-del-tab="' + tid + '">×</button>'
                + '</div>';
            }).join('') : '<div style="padding:6px 8px;font-size:12px;color:var(--ink-muted);">Chưa có Tab nào</div>')
          + '<div style="display:flex;gap:4px;padding-top:4px;">'
            + '<button type="button" class="btn btn-sm btn-ok" style="flex:1;font-size:11.5px;" data-add-tab="' + sid + '">+ Tạo Tab</button>'
            + '<button type="button" class="btn btn-sm" style="font-size:11.5px;" data-edit-shop="' + sid + '">Sửa Shop</button>'
            + '<button type="button" class="btn btn-sm btn-danger" style="font-size:11.5px;" data-del-shop="' + sid + '">Xóa</button>'
          + '</div>'
          + '</div>';
      }

      return '<div class="tree-node">'
        + '<div class="tree-node-head" data-toggle-shop="' + sid + '">'
          + '<div style="min-width:0;display:flex;align-items:center;gap:8px;">'
            + '<span style="font-size:11px;color:var(--ink-muted);">' + (isOpen ? '▾' : '▸') + '</span>'
            + npcIconHtml(s.npc_id, s.npc_avatar, s.npc_head, 'item-icon-sm')
            + '<div style="min-width:0;">'
              + '<div style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">'
                + esc(s.npc_name || ('NPC #' + s.npc_id))
                + ' <span class="num" style="font-size:11px;color:var(--ink-muted);">#' + sid + '</span>'
              + '</div>'
              + '<div style="font-size:11px;font-weight:500;color:var(--accent);">' + esc(s.tag_name || 'DEFAULT') + ' · type ' + Number(s.type_shop || 0) + '</div>'
            + '</div>'
          + '</div>'
          + '<span class="badge badge-info" style="font-size:10.5px;">' + tabs.length + ' tab</span>'
        + '</div>'
        + childrenHtml
        + '</div>';
    }).join('');

    box.querySelectorAll('[data-toggle-shop]').forEach(function (el) {
      el.addEventListener('click', function () {
        var sid = Number(el.dataset.toggleShop);
        shopState.expandedShops[sid] = !shopState.expandedShops[sid];
        renderShopTree();
      });
    });

    box.querySelectorAll('[data-select-tab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var tid = Number(btn.dataset.selectTab);
        var found = findTabById(tid);
        if (!found) return;
        shopState.selectedShopId = Number(found.shop.id);
        shopState.selectedTabId = tid;
        shopState.expandedShops[found.shop.id] = true;
        renderShopTree();
        renderShopRightHeader();
        loadShopItems(tid);
      });
    });

    box.querySelectorAll('[data-add-tab]').forEach(function (btn) {
      btn.addEventListener('click', function (e) {
        e.stopPropagation();
        openTabModal(null, Number(btn.dataset.addTab));
      });
    });

    box.querySelectorAll('[data-edit-shop]').forEach(function (btn) {
      btn.addEventListener('click', function (e) {
        e.stopPropagation();
        openShopModal(findShopById(Number(btn.dataset.editShop)));
      });
    });

    box.querySelectorAll('[data-del-shop]').forEach(function (btn) {
      btn.addEventListener('click', function (e) {
        e.stopPropagation();
        deleteShop(Number(btn.dataset.delShop));
      });
    });

    box.querySelectorAll('[data-edit-tab]').forEach(function (btn) {
      btn.addEventListener('click', function (e) {
        e.stopPropagation();
        var found = findTabById(Number(btn.dataset.editTab));
        if (found) openTabModal(found.tab, Number(found.shop.id));
      });
    });

    box.querySelectorAll('[data-del-tab]').forEach(function (btn) {
      btn.addEventListener('click', function (e) {
        e.stopPropagation();
        deleteTab(Number(btn.dataset.delTab));
      });
    });
  }

  function renderShopRightHeader() {
    var titleEl = document.getElementById('shopRightTitle');
    var subEl = document.getElementById('shopRightSub');
    var actEl = document.getElementById('shopRightActions');
    if (!titleEl || !actEl) return;

    var found = findTabById(shopState.selectedTabId);
    if (!found) {
      titleEl.textContent = 'Chọn 1 Tab Shop ở cột trái';
      subEl.textContent = 'Mỗi NPC có thể chứa nhiều Shop & nhiều Tab bán vật phẩm.';
      actEl.innerHTML = '';
      return;
    }

    var s = found.shop;
    var t = found.tab;
    titleEl.textContent = String(t.NAME || ('Tab #' + t.id)).replace(/<>/g, ' · ') + ' (Tab #' + t.id + ')';
    subEl.textContent = 'Shop #' + s.id + ' · NPC: ' + (s.npc_name || ('#' + s.npc_id)) + ' · Tag: ' + (s.tag_name || '—');
    actEl.innerHTML = ''
      + '<button type="button" class="btn btn-sm btn-primary" id="btnAddItemShop">+ Thêm vật phẩm bán</button>'
      + '<button type="button" class="btn btn-sm" id="btnEditCurTab">Sửa Tab</button>'
      + '<button type="button" class="btn btn-sm btn-danger" id="btnDelCurTab">Xóa Tab</button>';

    document.getElementById('btnAddItemShop').addEventListener('click', function () {
      openItemShopModal(null, Number(t.id));
    });
    document.getElementById('btnEditCurTab').addEventListener('click', function () {
      openTabModal(t, Number(s.id));
    });
    document.getElementById('btnDelCurTab').addEventListener('click', function () {
      deleteTab(Number(t.id));
    });
  }

  async function loadShopItems(tabId) {
    var tb = document.getElementById('shopItemsBody');
    var meta = document.getElementById('shopItemCountMeta');
    if (!tb) return;
    tb.innerHTML = '<tr><td colspan="6" class="empty-row">Đang tải vật phẩm trong Tab...</td></tr>';

    var data = await apiGet('item_shop_list', { tab_id: tabId, q: shopState.itemQuery });
    if (!data.ok) {
      tb.innerHTML = '<tr><td colspan="6" class="empty-row">Lỗi tải vật phẩm: ' + esc(data.message || '') + '</td></tr>';
      return;
    }
    var rows = Array.isArray(data.items) ? data.items : [];
    shopState.items = rows;
    if (meta) {
      meta.innerHTML = 'Đang hiện <strong>' + fmt(rows.length) + '</strong> vật phẩm trong Tab #' + Number(tabId);
    }
    if (!rows.length) {
      tb.innerHTML = '<tr><td colspan="6" class="empty-row">Tab này chưa có vật phẩm bán nào. Nhấn "+ Thêm vật phẩm bán" để thêm mới.</td></tr>';
      return;
    }

    tb.innerHTML = rows.map(function (it) {
      var sellBadge = Number(it.is_sell) === 1
        ? '<span class="badge badge-ok">Đang bán</span>'
        : '<span class="badge badge-err">Tạm ẩn</span>';
      var newBadge = Number(it.is_new) === 1
        ? ' <span class="badge badge-warn">Mới</span>'
        : '';
      return '<tr>'
        + '<td class="num">#' + it.id + '</td>'
        + '<td><div style="display:flex;align-items:center;gap:9px;">'
          + iconHtml(it.icon_id, it.temp_id, '')
          + '<div>'
            + '<div><strong>' + esc(it.item_name || it.NAME || ('Item #' + it.temp_id)) + '</strong></div>'
            + '<div class="num" style="font-size:11.5px;color:var(--ink-muted);">temp_id #' + it.temp_id + ' · icon ' + Number(it.icon_id || 0) + '</div>'
          + '</div>'
        + '</div></td>'
        + '<td>'
          + '<div class="num" style="font-weight:700;font-size:14px;">' + fmt(it.cost) + '</div>'
          + '<div style="margin-top:3px;">' + typeSellBadge(it.type_sell, it.icon_spec) + '</div>'
        + '</td>'
        + '<td>' + sellBadge + newBadge + '</td>'
        + '<td>' + renderOptionTags(it.options) + '</td>'
        + '<td><div class="toolbar">'
          + '<button type="button" class="btn btn-sm btn-primary" data-edit-ishop="' + it.id + '">Sửa</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-del-ishop="' + it.id + '">Xóa</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-edit-ishop]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var id = Number(btn.dataset.editIshop);
        var found = shopState.items.find(function (x) { return Number(x.id) === id; });
        if (found) openItemShopModal(found, Number(found.tab_id));
      });
    });

    tb.querySelectorAll('[data-del-ishop]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.delIshop);
        if (!confirm('Xóa vật phẩm bán #' + id + ' (và toàn bộ option đi kèm) khỏi Tab Shop?')) return;
        btn.disabled = true;
        var res = await apiPost('item_shop_delete', { id: id });
        btn.disabled = false;
        toast(res.message || (res.ok ? 'Đã xóa vật phẩm bán!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
        if (res.ok) {
          loadShopsTree(true);
        }
      });
    });
  }

  function openShopModal(shop) {
    var isEdit = Boolean(shop);
    var npcOptions = shopState.npcs.map(function (n) {
      var sel = isEdit && Number(n.id) === Number(shop.npc_id) ? ' selected' : '';
      return '<option value="' + n.id + '"' + sel + '>#' + n.id + ' · ' + esc(n.NAME || ('NPC #' + n.id)) + '</option>';
    }).join('');

    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group">'
          + '<label for="mShopNpc">NPC chủ cửa hàng (<code>npc_id</code>)</label>'
          + '<select id="mShopNpc" class="select">' + (npcOptions || '<option value="0">#0 · Mặc định</option>') + '</select>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mShopTag">Mã định danh Shop (<code>tag_name</code>)</label>'
          + '<input id="mShopTag" class="input" value="' + esc(isEdit ? (shop.tag_name || '') : '') + '" placeholder="VD: NORMAL, BUNMA, SANTA, EVENT...">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mShopType">Loại Shop (<code>type_shop</code>)</label>'
          + '<input id="mShopType" class="input num" type="number" value="' + (isEdit ? Number(shop.type_shop || 0) : 0) + '">'
          + '<small style="color:var(--ink-muted);">0: Thường · 1: Đổi đặc biệt · 2: Ký gửi · 3: Sự kiện/Bùa · 4: Danh hiệu</small>'
        + '</div>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mShopCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mShopSave">' + (isEdit ? 'Lưu Shop' : 'Tạo Shop') + '</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Shop #' + shop.id) : 'Tạo Cửa Hàng Shop Mới', html, '560px');
    if (!body) return;
    body.querySelector('#mShopCancel').addEventListener('click', closeModal);
    body.querySelector('#mShopSave').addEventListener('click', async function () {
      var btn = this;
      var payload = {
        npc_id: Number(body.querySelector('#mShopNpc').value || 0),
        tag_name: body.querySelector('#mShopTag').value.trim(),
        type_shop: Number(body.querySelector('#mShopType').value || 0)
      };
      if (isEdit) payload.id = Number(shop.id);
      if (!payload.tag_name) {
        toast('Vui lòng nhập tag_name cho Shop.', 'err');
        return;
      }
      btn.disabled = true;
      var res = await apiPost('shop_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Shop!' : 'Lỗi lưu Shop'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        if (res.id) shopState.expandedShops[res.id] = true;
        loadShopsTree(true);
      }
    });
  }

  async function deleteShop(shopId) {
    var s = findShopById(shopId);
    var label = s ? ('#' + s.id + ' (' + (s.npc_name || '') + ' · ' + (s.tag_name || '') + ')') : ('#' + shopId);
    if (!confirm('XÓA Shop ' + label + ' sẽ xóa toàn bộ Tab & Vật phẩm bán bên trong. Bạn chắc chắn chứ?')) return;
    var res = await apiPost('shop_delete', { id: shopId });
    toast(res.message || (res.ok ? 'Đã xóa Shop!' : 'Lỗi xóa Shop'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      if (Number(shopState.selectedShopId) === Number(shopId)) {
        shopState.selectedShopId = 0;
        shopState.selectedTabId = 0;
      }
      loadShopsTree(true);
    }
  }

  function openTabModal(tab, shopId) {
    var isEdit = Boolean(tab);
    var shopOpts = shopState.shops.map(function (s) {
      var sel = Number(s.id) === Number(shopId) ? ' selected' : '';
      return '<option value="' + s.id + '"' + sel + '>Shop #' + s.id + ' · ' + esc(s.npc_name || ('NPC #' + s.npc_id)) + ' (' + esc(s.tag_name || '') + ')</option>';
    }).join('');

    var html = ''
      + '<div class="form-group" style="margin-bottom:12px;">'
        + '<label for="mTabShopId">Thuộc Cửa Hàng (<code>shop_id</code>)</label>'
        + '<select id="mTabShopId" class="select">' + shopOpts + '</select>'
      + '</div>'
      + '<div class="form-group">'
        + '<label for="mTabName">Tên Tab (<code>NAME</code>)</label>'
        + '<input id="mTabName" class="input" value="' + esc(isEdit ? (tab.NAME || '') : '') + '" placeholder="VD: Cửa hàng<>Vật phẩm">'
        + '<small style="color:var(--ink-muted);">Mẹo NRO: Dùng ký hiệu <code>&lt;&gt;</code> để xuống dòng trên nút Tab trong game.</small>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mTabCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mTabSave">' + (isEdit ? 'Lưu Tab' : 'Tạo Tab') + '</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Tab #' + tab.id) : 'Tạo Tab Shop Mới', html, '520px');
    if (!body) return;
    body.querySelector('#mTabCancel').addEventListener('click', closeModal);
    body.querySelector('#mTabSave').addEventListener('click', async function () {
      var btn = this;
      var payload = {
        shop_id: Number(body.querySelector('#mTabShopId').value || shopId || 0),
        NAME: body.querySelector('#mTabName').value.trim()
      };
      if (isEdit) payload.id = Number(tab.id);
      if (!payload.NAME) {
        toast('Tên Tab không được để trống.', 'err');
        return;
      }
      btn.disabled = true;
      var res = await apiPost('tab_shop_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Tab!' : 'Lỗi lưu Tab'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        shopState.expandedShops[payload.shop_id] = true;
        if (res.id) shopState.selectedTabId = Number(res.id);
        loadShopsTree(true);
      }
    });
  }

  async function deleteTab(tabId) {
    var found = findTabById(tabId);
    var lbl = found ? ('#' + tabId + ' (' + String(found.tab.NAME || '').replace(/<>/g, ' ') + ')') : ('#' + tabId);
    if (!confirm('Xóa Tab ' + lbl + ' và toàn bộ vật phẩm đang bán trong Tab này?')) return;
    var res = await apiPost('tab_shop_delete', { id: tabId });
    toast(res.message || (res.ok ? 'Đã xóa Tab!' : 'Lỗi xóa Tab'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      if (Number(shopState.selectedTabId) === Number(tabId)) {
        shopState.selectedTabId = 0;
      }
      loadShopsTree(true);
    }
  }

  function openItemShopModal(item, tabId) {
    var isEdit = Boolean(item);
    var modalOpts = isEdit && Array.isArray(item.options)
      ? item.options.map(function (o) {
          return {
            id: Number(o.id || 0),
            name: String(o.name || ('Option #' + o.id)),
            param: Number(o.param || 0)
          };
        })
      : [];
    var draftOpt = null;

    var typeSellOptions = [0, 1, 2, 3, 4].map(function (k) {
      var sel = Number(isEdit ? item.type_sell : 0) === k ? ' selected' : '';
      return '<option value="' + k + '"' + sel + '>' + k + ' · ' + esc(TYPE_SELL_MAP[k].label) + '</option>';
    }).join('');

    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group picker" style="grid-column:1/-1;">'
          + '<label for="mIshopItemSearch">Chọn vật phẩm bán (<code>item_template</code>)</label>'
          + '<input id="mIshopItemSearch" class="input" value="' + esc(isEdit ? (item.item_name || item.NAME || '') : '') + '" placeholder="Gõ tên hoặc ID vật phẩm (vd: 457 Thỏi vàng)..." autocomplete="off">'
          + '<div id="mIshopItemList" class="picker-list"></div>'
          + '<div id="mIshopItemChip" style="margin-top:6px;"></div>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mIshopTempId">Item Template ID (<code>temp_id</code>)</label>'
          + '<input id="mIshopTempId" class="input num" type="number" value="' + (isEdit ? Number(item.temp_id) : '') + '" placeholder="ID vật phẩm">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mIshopCost">Giá bán (<code>cost</code>)</label>'
          + '<input id="mIshopCost" class="input num" type="number" min="0" value="' + (isEdit ? Number(item.cost || 0) : 1000) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mIshopTypeSell">Loại tiền bán (<code>type_sell</code>)</label>'
          + '<select id="mIshopTypeSell" class="select">' + typeSellOptions + '</select>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mIshopIconSpec">Icon vật phẩm đổi (<code>icon_spec</code>)</label>'
          + '<div style="display:flex;align-items:center;gap:8px;">'
            + '<input id="mIshopIconSpec" class="input num" type="number" value="' + (isEdit ? Number(item.icon_spec || 0) : 0) + '" style="flex:1;">'
            + '<span id="mIshopIconSpecPrev"></span>'
          + '</div>'
        + '</div>'
      + '</div>'
      + '<div class="toolbar" style="margin:12px 0;gap:18px;">'
        + '<label style="display:inline-flex;align-items:center;gap:6px;cursor:pointer;">'
          + '<input type="checkbox" id="mIshopIsSell"' + (!isEdit || Number(item.is_sell) === 1 ? ' checked' : '') + '> Đang mở bán (<code>is_sell</code>)'
        + '</label>'
        + '<label style="display:inline-flex;align-items:center;gap:6px;cursor:pointer;">'
          + '<input type="checkbox" id="mIshopIsNew"' + (isEdit && Number(item.is_new) === 1 ? ' checked' : '') + '> Gắn nhãn Mới (<code>is_new</code>)'
        + '</label>'
      + '</div>'
      + '<div style="padding-top:12px;border-top:1px solid var(--border);">'
        + '<label style="display:block;font-weight:700;margin-bottom:8px;">Chỉ số Option của vật phẩm bán (<code>item_shop_option</code>)</label>'
        + '<div class="opt-composer-grid">'
          + '<div class="form-group picker">'
            + '<label for="mIshopOptSearch">Cột 1: Chọn chỉ số (Option)</label>'
            + '<input id="mIshopOptSearch" class="input" placeholder="Gõ tên hoặc ID option (vd: 50, sức đánh, HP)..." autocomplete="off">'
            + '<div id="mIshopOptList" class="picker-list"></div>'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mIshopOptParam">Cột 2: Giá trị Param (<code>#</code>)</label>'
            + '<div class="toolbar">'
              + '<input id="mIshopOptParam" class="input num" type="number" value="0" style="flex:1;min-width:90px;">'
              + '<button type="button" id="mIshopOptAdd" class="btn btn-ok">+ Thêm</button>'
            + '</div>'
          + '</div>'
        + '</div>'
        + '<div id="mIshopOptPreview" class="opt-draft-preview" style="display:none;"></div>'
        + '<div id="mIshopOptRows" class="opt-list"></div>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mIshopCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mIshopSave">' + (isEdit ? 'Lưu Vật Phẩm Bán' : 'Thêm Vào Tab') + '</button>'
      + '</div>';

    var body = openModal(
      isEdit ? ('Sửa Vật Phẩm Shop #' + item.id) : ('Thêm Vật Phẩm Bán — Tab #' + tabId),
      html,
      '820px'
    );
    if (!body) return;

    function updateItemChip(id, iconId, name) {
      var chip = document.getElementById('mIshopItemChip');
      if (!chip) return;
      if (id == null || id === '' || Number(id) < 0) {
        chip.innerHTML = '';
        return;
      }
      chip.innerHTML = '<span class="selected-chip">' + iconHtml(iconId, id, 'item-icon-sm') + ' #' + Number(id) + ' · ' + esc(name || ('Item #' + id)) + '</span>';
    }

    function updateSpecPreview() {
      var prev = document.getElementById('mIshopIconSpecPrev');
      var val = Number(document.getElementById('mIshopIconSpec').value || 0);
      if (prev) prev.innerHTML = val > 0 ? iconHtml(val, 0, '') : '';
    }

    if (isEdit) {
      updateItemChip(item.temp_id, item.icon_id, item.item_name || item.NAME);
    }
    updateSpecPreview();

    document.getElementById('mIshopIconSpec').addEventListener('input', updateSpecPreview);
    document.getElementById('mIshopTempId').addEventListener('input', function () {
      var v = this.value.trim();
      if (/^\d+$/.test(v)) updateItemChip(Number(v), 0, 'Item #' + v);
      else updateItemChip(null, 0, '');
    });

    CORE.createPaginatedItemPicker('mIshopItemSearch', 'mIshopItemList', function (picked) {
      document.getElementById('mIshopTempId').value = String(picked.id);
      document.getElementById('mIshopItemSearch').value = picked.name;
      updateItemChip(picked.id, picked.icon_id, picked.name);
    });

    function redrawOpts() {
      CORE.renderOptionTable('mIshopOptRows', modalOpts);
    }
    var optComposer = CORE.createOptionComposer({
      searchId: 'mIshopOptSearch',
      listId: 'mIshopOptList',
      paramId: 'mIshopOptParam',
      addBtnId: 'mIshopOptAdd',
      previewId: 'mIshopOptPreview',
      getDraft: function () { return draftOpt; },
      setDraft: function (d) { draftOpt = d; },
      onAdd: function (opt) {
        modalOpts.push(opt);
        redrawOpts();
      }
    });
    redrawOpts();

    body.querySelector('#mIshopCancel').addEventListener('click', closeModal);
    body.querySelector('#mIshopSave').addEventListener('click', async function () {
      await optComposer.commitPendingIfAny();
      var tempIdRaw = document.getElementById('mIshopTempId').value.trim();
      if (tempIdRaw === '' || isNaN(Number(tempIdRaw)) || Number(tempIdRaw) < 0) {
        toast('Vui lòng chọn hoặc nhập Item Template ID hợp lệ.', 'err');
        return;
      }
      var payload = {
        tab_id: Number(tabId),
        temp_id: Number(tempIdRaw),
        cost: Math.max(0, Number(document.getElementById('mIshopCost').value || 0)),
        type_sell: Number(document.getElementById('mIshopTypeSell').value || 0),
        icon_spec: Number(document.getElementById('mIshopIconSpec').value || 0),
        is_sell: document.getElementById('mIshopIsSell').checked ? 1 : 0,
        is_new: document.getElementById('mIshopIsNew').checked ? 1 : 0,
        options: modalOpts.map(function (o) {
          return { id: Number(o.id), param: Number(o.param || 0) };
        })
      };
      if (isEdit) payload.id = Number(item.id);

      var btn = this;
      btn.disabled = true;
      var res = await apiPost('item_shop_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu vật phẩm bán!' : 'Lỗi lưu vật phẩm bán'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadShopsTree(true);
      }
    });
  }

  /* =========================================================================
   * MODULE 13 — DỮ LIỆU BẢN ĐỒ (#view-maps)
   * ========================================================================= */

  var mapState = {
    mounted: false,
    q: '',
    planet_id: '',
    page: 1,
    per_page: 30,
    total: 0,
    rows: []
  };

  function ensureMapsView() {
    var root = document.getElementById('view-maps');
    if (!root || mapState.mounted) return;
    mapState.mounted = true;

    root.innerHTML = ''
      + '<div class="card">'
        + '<div class="card-head">'
          + '<h2>Dữ Liệu Bản Đồ (map_template)</h2>'
          + '<div class="toolbar">'
            + '<input id="mapsSearch" class="input" style="width:240px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tên map hoặc ID...">'
            + '<select id="mapsPlanetFilter" class="select" style="width:165px;">'
              + '<option value="">Tất cả hành tinh</option>'
              + '<option value="0">Trái Đất (0)</option>'
              + '<option value="1">Namếc (1)</option>'
              + '<option value="2">Xayda (2)</option>'
              + '<option value="3">Khác (3)</option>'
            + '</select>'
            + '<button type="button" id="btnMapCreate" class="btn btn-primary">+ Tạo Map</button>'
            + '<button type="button" id="btnMapReload" class="btn">Tải lại</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th>ID</th>'
              + '<th>Tên Bản Đồ</th>'
              + '<th>Hành tinh</th>'
              + '<th style="width:105px;">Số Khu</th>'
              + '<th style="width:110px;">Max / Khu</th>'
              + '<th>Tile / BG</th>'
              + '<th>Quái · NPC · Cổng</th>'
              + '<th style="width:255px;">Thao tác</th>'
            + '</tr></thead>'
            + '<tbody id="mapsTableBody">'
              + '<tr><td colspan="8" class="empty-row">Đang tải danh sách bản đồ...</td></tr>'
            + '</tbody>'
          + '</table>'
        + '</div>'
        + '<div id="mapsPagerBar" class="pager-bar"></div>'
      + '</div>';

    document.getElementById('mapsSearch').addEventListener('input', debounce(function (e) {
      mapState.q = (e.target.value || '').trim();
      mapState.page = 1;
      loadMaps();
    }, 200));

    document.getElementById('mapsPlanetFilter').addEventListener('change', function (e) {
      mapState.planet_id = e.target.value;
      mapState.page = 1;
      loadMaps();
    });

    document.getElementById('btnMapReload').addEventListener('click', loadMaps);
    document.getElementById('btnMapCreate').addEventListener('click', function () {
      openMapDetailModal(null);
    });
  }

  async function loadMaps() {
    ensureMapsView();
    var tb = document.getElementById('mapsTableBody');
    var params = { q: mapState.q, page: mapState.page, per_page: mapState.per_page };
    if (mapState.planet_id !== '') params.planet_id = mapState.planet_id;

    var data = await apiGet('maps_list', params);
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách bản đồ', 'err');
      if (tb) tb.innerHTML = '<tr><td colspan="8" class="empty-row">Lỗi tải dữ liệu bản đồ.</td></tr>';
      return;
    }

    mapState.rows = Array.isArray(data.rows) ? data.rows : [];
    mapState.total = Number(data.total || 0);
    mapState.page = Number(data.page || 1);

    if (!mapState.rows.length) {
      tb.innerHTML = '<tr><td colspan="8" class="empty-row">Không có bản đồ nào khớp bộ lọc.</td></tr>';
    } else {
      tb.innerHTML = mapState.rows.map(function (m) {
        return '<tr data-map-row="' + m.id + '">'
          + '<td class="num"><strong>#' + m.id + '</strong></td>'
          + '<td><strong>' + esc(m.NAME || '') + '</strong>'
            + (Number(m.is_map_double) === 1 ? ' <span class="badge badge-muted" style="font-size:10px;">Double</span>' : '')
          + '</td>'
          + '<td>' + planetBadge(m.planet_id) + '</td>'
          + '<td><input type="number" min="1" max="127" class="input num" data-mq-zones="' + m.id + '" value="' + Number(m.zones || 1) + '" style="padding:5px 8px;width:82px;"></td>'
          + '<td><input type="number" min="1" max="127" class="input num" data-mq-max="' + m.id + '" value="' + Number(m.max_player || 15) + '" style="padding:5px 8px;width:82px;"></td>'
          + '<td class="num" style="font-size:12px;">Tile <strong>' + Number(m.tile_id || 0) + '</strong> · BG <strong>' + Number(m.bg_id || 0) + '</strong> <span style="color:var(--ink-muted);">(t:' + Number(m.bg_type || 0) + ')</span></td>'
          + '<td class="num" style="font-size:12px;">'
            + '<span class="badge badge-muted">' + Number(m.mob_count || 0) + ' Quái</span> '
            + '<span class="badge badge-info">' + Number(m.npc_count || 0) + ' NPC</span> '
            + '<span class="badge badge-ok">' + Number(m.waypoint_count || 0) + ' Cổng</span>'
          + '</td>'
          + '<td><div class="toolbar">'
            + '<button type="button" class="btn btn-sm btn-ok" data-map-qsave="' + m.id + '">Lưu Khu/Max</button>'
            + '<button type="button" class="btn btn-sm btn-primary" data-map-detail="' + m.id + '">Chi tiết</button>'
            + '<button type="button" class="btn btn-sm btn-danger" data-map-del="' + m.id + '">Xóa</button>'
          + '</div></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-map-qsave]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.mapQsave);
          var zEl = tb.querySelector('[data-mq-zones="' + id + '"]');
          var mEl = tb.querySelector('[data-mq-max="' + id + '"]');
          var zones = Math.max(1, Math.min(127, Number(zEl ? zEl.value : 1)));
          var maxP = Math.max(1, Math.min(127, Number(mEl ? mEl.value : 15)));
          btn.disabled = true;
          var res = await apiPost('map_quick_save', { id: id, zones: zones, max_player: maxP });
          btn.disabled = false;
          toast(res.message || (res.ok ? 'Đã cập nhật Khu/Max!' : 'Lỗi lưu nhanh'), res.ok ? 'ok' : 'err');
        });
      });

      tb.querySelectorAll('[data-map-detail]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          openMapDetailModal(Number(btn.dataset.mapDetail));
        });
      });

      tb.querySelectorAll('[data-map-del]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.mapDel);
          if (!confirm('Xóa bản đồ Map #' + id + ' khỏi map_template? Hành động này không thể hoàn tác!')) return;
          btn.disabled = true;
          var res = await apiPost('map_delete', { id: id });
          btn.disabled = false;
          toast(res.message || (res.ok ? 'Đã xóa bản đồ!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
          if (res.ok) loadMaps();
        });
      });
    }

    renderPagerBar(document.getElementById('mapsPagerBar'), mapState.page, mapState.per_page, mapState.total, function (next) {
      mapState.page = next;
      loadMaps();
    });
  }

  async function openMapDetailModal(mapId) {
    var isEdit = mapId != null;
    var mapObj = {
      id: '',
      NAME: '',
      zones: 10,
      max_player: 15,
      planet_id: 0,
      tile_id: 1,
      bg_id: 0,
      bg_type: 0,
      type: 0,
      is_map_double: 0,
      mobs_parsed: [],
      npcs_parsed: [],
      waypoints_parsed: []
    };
    var mobTemplates = [];
    var npcTemplates = [];
    var mapsLookup = [];

    if (isEdit) {
      var data = await apiGet('map_get', { id: mapId });
      if (!data.ok || !data.map) {
        toast(data.message || 'Không tải được chi tiết bản đồ.', 'err');
        return;
      }
      mapObj = data.map;
      mobTemplates = Array.isArray(data.mob_templates) ? data.mob_templates : [];
      npcTemplates = Array.isArray(data.npc_templates) ? data.npc_templates : [];
      mapsLookup = Array.isArray(data.maps_lookup) ? data.maps_lookup : [];
    } else {
      // Load lookups from map 0 best-effort for dropdowns when creating a new map
      var sample = await apiGet('map_get', { id: 0 });
      if (sample && sample.ok) {
        mobTemplates = Array.isArray(sample.mob_templates) ? sample.mob_templates : [];
        npcTemplates = Array.isArray(sample.npc_templates) ? sample.npc_templates : [];
        mapsLookup = Array.isArray(sample.maps_lookup) ? sample.maps_lookup : [];
      }
    }

    var mobsList = Array.isArray(mapObj.mobs_parsed) ? mapObj.mobs_parsed.map(function (x) { return Object.assign({}, x); }) : [];
    var npcsList = Array.isArray(mapObj.npcs_parsed) ? mapObj.npcs_parsed.map(function (x) { return Object.assign({}, x); }) : [];
    var wpsList = Array.isArray(mapObj.waypoints_parsed) ? mapObj.waypoints_parsed.map(function (x) { return Object.assign({}, x); }) : [];

    var planetOpts = PLANETS.map(function (p) {
      var sel = Number(mapObj.planet_id) === p.id ? ' selected' : '';
      return '<option value="' + p.id + '"' + sel + '>' + esc(p.label) + ' (' + p.id + ')</option>';
    }).join('');

    var html = ''
      + '<div class="sub-tabs" style="margin-bottom:14px;flex-wrap:wrap;">'
        + '<button type="button" class="sub-tab-btn is-active" data-mtab="general">1. Thông số chung</button>'
        + '<button type="button" class="sub-tab-btn" data-mtab="visual">2. Xem &amp; Chỉnh Trực Quan</button>'
        + '<button type="button" class="sub-tab-btn" data-mtab="mobs">3. Quái vật (<span id="mMapMobCnt">' + mobsList.length + '</span>)</button>'
        + '<button type="button" class="sub-tab-btn" data-mtab="npcs">4. NPC (<span id="mMapNpcCnt">' + npcsList.length + '</span>)</button>'
        + '<button type="button" class="sub-tab-btn" data-mtab="waypoints">5. Cổng (<span id="mMapWpCnt">' + wpsList.length + '</span>)</button>'
        + '<button type="button" class="sub-tab-btn" data-mtab="assets">6. Prop &amp; Hiệu Ứng (<span id="mMapAssetCnt">0</span>)</button>'
      + '</div>'

      + '<div data-mpane="general">'
        + '<div class="form-grid">'
          + '<div class="form-group">'
            + '<label for="mMapId">Map ID</label>'
            + '<input id="mMapId" class="input num" type="number" value="' + esc(mapObj.id) + '"' + (isEdit ? ' readonly style="opacity:0.75;"' : '') + '>'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapName">Tên Bản Đồ (<code>NAME</code>)</label>'
            + '<input id="mMapName" class="input" maxlength="55" value="' + esc(mapObj.NAME || '') + '">'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapPlanet">Hành tinh (<code>planet_id</code>)</label>'
            + '<select id="mMapPlanet" class="select">' + planetOpts + '</select>'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapZones">Số Khu (<code>zones</code>, 1..127)</label>'
            + '<input id="mMapZones" class="input num" type="number" min="1" max="127" value="' + Number(mapObj.zones || 1) + '">'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapMaxP">Max Player / Khu (<code>max_player</code>)</label>'
            + '<input id="mMapMaxP" class="input num" type="number" min="1" max="127" value="' + Number(mapObj.max_player || 15) + '">'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapType">Loại Map (<code>type</code>)</label>'
            + '<input id="mMapType" class="input num" type="number" value="' + Number(mapObj.type || 0) + '">'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapTile">Tile ID (<code>tile_id</code>)</label>'
            + '<input id="mMapTile" class="input num" type="number" min="1" value="' + Number(mapObj.tile_id || 1) + '">'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapBg">Background ID (<code>bg_id</code>)</label>'
            + '<input id="mMapBg" class="input num" type="number" value="' + Number(mapObj.bg_id || 0) + '">'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mMapBgType">Background Type (<code>bg_type</code>)</label>'
            + '<input id="mMapBgType" class="input num" type="number" value="' + Number(mapObj.bg_type || 0) + '">'
          + '</div>'
          + '<div class="form-group" style="display:flex;align-items:flex-end;">'
            + '<label style="display:inline-flex;align-items:center;gap:7px;cursor:pointer;margin-bottom:8px;">'
              + '<input type="checkbox" id="mMapDouble"' + (Number(mapObj.is_map_double) === 1 ? ' checked' : '') + '> Bản đồ 2 chiều (<code>is_map_double</code>)'
            + '</label>'
          + '</div>'
        + '</div>'
        + (isEdit ? (
          '<div class="card" style="margin-top:14px;padding:12px;background:var(--surface-2);">'
            + '<div style="font-size:12.5px;font-weight:700;margin-bottom:8px;">Công cụ Clone Địa Hình từ Map Mẫu</div>'
            + '<div class="toolbar" style="flex-wrap:wrap;gap:10px;align-items:center;">'
              + '<select id="mCloneSrc" class="select" style="min-width:220px;flex:1;"></select>'
              + '<label style="display:inline-flex;align-items:center;gap:5px;font-size:12.5px;cursor:pointer;"><input type="checkbox" id="mCloneBg" checked> Copy Item BG</label>'
              + '<label style="display:inline-flex;align-items:center;gap:5px;font-size:12.5px;cursor:pointer;"><input type="checkbox" id="mCloneEff"> Copy Eff Map</label>'
              + '<button type="button" class="btn btn-sm btn-warn" id="btnMapCloneTerrain">Clone địa hình vào Map này</button>'
            + '</div>'
          + '</div>'
        ) : '')
      + '</div>'

      + '<div data-mpane="visual" style="display:none;">'
        + '<div class="toolbar" style="justify-content:space-between;flex-wrap:wrap;gap:8px;margin-bottom:10px;">'
          + '<div class="toolbar" style="gap:8px;flex-wrap:wrap;">'
            + '<label style="font-size:12px;color:var(--ink-muted);">Chế độ click:</label>'
            + '<select id="mVisMode" class="select" style="width:210px;padding:5px 8px;font-size:12.5px;">'
              + '<option value="inspect">Chỉ xem / Lấy tọa độ (X, Y)</option>'
              + '<option value="mob">+ Click đặt Quái mới</option>'
              + '<option value="npc">+ Click đặt NPC mới</option>'
              + '<option value="bg">+ Click đặt Prop nền (Item BG)</option>'
              + '<option value="eff">+ Click đặt Hiệu ứng động (Eff Map)</option>'
            + '</select>'
            + '<span id="mVisCoords" class="badge badge-muted">X: -, Y: -</span>'
          + '</div>'
          + '<div class="toolbar" style="gap:8px;">'
            + '<label style="font-size:11.5px;display:inline-flex;align-items:center;gap:4px;"><input type="checkbox" id="mOvMob" checked> Quái</label>'
            + '<label style="font-size:11.5px;display:inline-flex;align-items:center;gap:4px;"><input type="checkbox" id="mOvNpc" checked> NPC</label>'
            + '<label style="font-size:11.5px;display:inline-flex;align-items:center;gap:4px;"><input type="checkbox" id="mOvWp" checked> Cổng</label>'
            + '<label style="font-size:11.5px;display:inline-flex;align-items:center;gap:4px;"><input type="checkbox" id="mOvBg" checked> Prop</label>'
            + '<label style="font-size:11.5px;display:inline-flex;align-items:center;gap:4px;"><input type="checkbox" id="mOvEff" checked> Eff</label>'
            + '<button type="button" class="btn btn-sm" id="btnVisReload">Tải lại ảnh Map</button>'
          + '</div>'
        + '</div>'
        + '<div id="mVisBox" style="overflow:auto;max-height:52vh;border:1px solid var(--border);border-radius:10px;background:#0b1220;min-height:220px;display:flex;align-items:center;justify-content:center;">'
          + '<div style="padding:24px;color:var(--ink-muted);font-size:13px;">Mở tab này để tải ảnh mô phỏng trực tiếp từ Java Live Bridge...</div>'
        + '</div>'
        + '<div id="mVisHint" style="margin-top:8px;font-size:11.5px;color:var(--ink-muted);">Mẹo: Chọn <code>+ Click đặt ...</code> rồi bấm trực tiếp lên ảnh bản đồ. Sau khi đặt xong bấm <b>Lưu Bản Đồ</b> (và lưu Item BG / Eff ở Tab 6 nếu có chỉnh).</div>'
      + '</div>'

      + '<div data-mpane="mobs" style="display:none;">'
        + '<div class="toolbar" style="justify-content:space-between;margin-bottom:10px;">'
          + '<span style="font-size:12.5px;color:var(--ink-muted);">Danh sách quái vật sinh ra trên bản đồ.</span>'
          + '<button type="button" class="btn btn-sm btn-ok" id="btnMapAddMob">+ Thêm Quái</button>'
        + '</div>'
        + '<div class="table-wrap" style="max-height:360px;overflow:auto;">'
          + '<table class="table"><thead><tr>'
            + '<th>Loại Quái (mob_id)</th>'
            + '<th style="width:90px;">Level</th>'
            + '<th style="width:130px;">HP</th>'
            + '<th style="width:90px;">X</th>'
            + '<th style="width:90px;">Y</th>'
            + '<th style="width:60px;"></th>'
          + '</tr></thead><tbody id="mMapMobsBody"></tbody></table>'
        + '</div>'
      + '</div>'

      + '<div data-mpane="npcs" style="display:none;">'
        + '<div class="toolbar" style="justify-content:space-between;margin-bottom:10px;">'
          + '<span style="font-size:12.5px;color:var(--ink-muted);">Danh sách NPC đứng cố định trên bản đồ.</span>'
          + '<button type="button" class="btn btn-sm btn-ok" id="btnMapAddNpc">+ Thêm NPC</button>'
        + '</div>'
        + '<div class="table-wrap" style="max-height:360px;overflow:auto;">'
          + '<table class="table"><thead><tr>'
            + '<th>NPC (npc_id)</th>'
            + '<th style="width:110px;">Tọa độ X</th>'
            + '<th style="width:110px;">Tọa độ Y</th>'
            + '<th style="width:60px;"></th>'
          + '</tr></thead><tbody id="mMapNpcsBody"></tbody></table>'
        + '</div>'
      + '</div>'

      + '<div data-mpane="waypoints" style="display:none;">'
        + '<div class="toolbar" style="justify-content:space-between;margin-bottom:10px;">'
          + '<span style="font-size:12.5px;color:var(--ink-muted);">Cổng chuyển map (Waypoints): vùng kích hoạt <code>minX,minY → maxX,maxY</code> và đích đến.</span>'
          + '<button type="button" class="btn btn-sm btn-ok" id="btnMapAddWp">+ Thêm Cổng</button>'
        + '</div>'
        + '<div id="mMapWpsWrap" style="max-height:380px;overflow:auto;display:flex;flex-direction:column;gap:10px;"></div>'
      + '</div>'

      + '<div data-mpane="assets" style="display:none;">'
        + '<div class="card" style="padding:12px;margin-bottom:12px;background:var(--surface-2);">'
          + '<div class="toolbar" style="justify-content:space-between;flex-wrap:wrap;gap:8px;margin-bottom:8px;">'
            + '<strong>A. Vật thể nền (<code>item_bg_map_data</code>) — <span id="mBgCnt">0</span> prop</strong>'
            + '<div class="toolbar" style="gap:6px;flex-wrap:wrap;">'
              + '<select id="mBgTplPick" class="select" style="width:200px;padding:4px 8px;font-size:12px;"><option value="597">Tải danh mục...</option></select>'
              + '<button type="button" class="btn btn-sm btn-ok" id="btnAddBgProp">+ Thêm Prop</button>'
              + '<button type="button" class="btn btn-sm btn-primary" id="btnSaveBgProps">Lưu Item BG</button>'
            + '</div>'
          + '</div>'
          + '<div class="table-wrap" style="max-height:200px;overflow:auto;">'
            + '<table class="table"><thead><tr><th style="width:48px;">Ảnh</th><th>Template ID</th><th style="width:95px;">X</th><th style="width:95px;">Y</th><th style="width:52px;"></th></tr></thead><tbody id="mMapBgBody"><tr><td colspan="5" class="empty-row">Chưa tải dữ liệu (mở Tab 2 hoặc Tab 6).</td></tr></tbody></table>'
          + '</div>'
        + '</div>'
        + '<div class="card" style="padding:12px;background:var(--surface-2);">'
          + '<div class="toolbar" style="justify-content:space-between;flex-wrap:wrap;gap:8px;margin-bottom:8px;">'
            + '<strong>B. Hiệu ứng động &amp; Thời tiết (<code>eff_map</code>) — <span id="mEffCnt">0</span> mục</strong>'
            + '<div class="toolbar" style="gap:6px;flex-wrap:wrap;">'
              + '<select id="mEffPreset" class="select" style="width:230px;padding:4px 8px;font-size:12px;">'
                + '<option value="beff|11">Thời tiết: Tuyết / Biển sâu (beff=11)</option>'
                + '<option value="beff|1">Thời tiết: Lá rừng (beff=1)</option>'
                + '<option value="beff|2">Thời tiết: Bào tử Namếc (beff=2)</option>'
                + '<option value="beff|6">Thời tiết: Tia lửa / Bụi (beff=6)</option>'
                + '<option value="beff|13">Thời tiết: Gió làng (beff=13)</option>'
                + '<option value="eff|330.3.300.408">Biển 197: Sóng biển Ma Giới (#330)</option>'
                + '<option value="eff|331.2.300.340">Biển 197: Đàn cá biển sâu (#331)</option>'
                + '<option value="eff|332.2.300.396">Biển 197: Tôm hùm (#332)</option>'
                + '<option value="eff|333.2.300.408">Biển 197: Cua đáy biển (#333)</option>'
                + '<option value="eff|334.2.300.348">Biển 197: Mực phát quang (#334)</option>'
                + '<option value="eff|335.3.300.412">Biển 197: Bọt khí đáy biển (#335)</option>'
                + '<option value="eff|336.2.300.336">Ngọn lửa linh khí (#336)</option>'
                + '<option value="eff|337.2.300.250">Lõi Hủy Diệt Hakai (#337)</option>'
                + '<option value="eff|338.2.300.336">Dung nham phun trào (#338)</option>'
                + '<option value="eff|339.2.300.384">Ma hỏa &amp; Dơi (#339)</option>'
                + '<option value="eff|4.3.300.412.-1.35">Sóng bọt Kamê cổ điển (#4)</option>'
                + '<option value="eff|1.2.300.300.-1.180.0.55.90">Chim / Bướm bay (#1)</option>'
              + '</select>'
              + '<button type="button" class="btn btn-sm btn-ok" id="btnAddEffEntry">+ Thêm</button>'
              + '<button type="button" class="btn btn-sm btn-primary" id="btnSaveEffMap">Lưu Eff Map</button>'
            + '</div>'
          + '</div>'
          + '<div class="table-wrap" style="max-height:200px;overflow:auto;">'
            + '<table class="table"><thead><tr><th style="width:100px;">Key</th><th>Value (<code>id.layer.x.y</code> hoặc số <code>beff</code>)</th><th style="width:52px;"></th></tr></thead><tbody id="mMapEffBody"><tr><td colspan="3" class="empty-row">Chưa tải dữ liệu (mở Tab 2 hoặc Tab 6).</td></tr></tbody></table>'
          + '</div>'
        + '</div>'
      + '</div>'

      + '<div class="toolbar" style="justify-content:space-between;flex-wrap:wrap;gap:8px;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<div class="toolbar" style="gap:8px;">'
          + (isEdit ? '<button type="button" class="btn btn-warn" id="mMapHotReload">Áp dụng nóng RAM</button>' : '')
        + '</div>'
        + '<div class="toolbar" style="gap:8px;">'
          + '<button type="button" class="btn" id="mMapCancel">Hủy</button>'
          + '<button type="button" class="btn btn-primary" id="mMapSave">Lưu Bản Đồ</button>'
        + '</div>'
      + '</div>';

    var body = openModal(
      isEdit ? ('Map Studio #' + mapObj.id + ' — ' + (mapObj.NAME || '')) : 'Tạo Bản Đồ Mới',
      html,
      '1080px'
    );
    if (!body) return;

    var bundleCache = null;
    var bgItemsList = [];
    var bgCatalog = [];
    var effMapList = [];

    function updateAssetCnt() {
      var el = body.querySelector('#mMapAssetCnt');
      if (el) el.textContent = String(bgItemsList.length + effMapList.length);
      var bEl = body.querySelector('#mBgCnt');
      if (bEl) bEl.textContent = String(bgItemsList.length);
      var eEl = body.querySelector('#mEffCnt');
      if (eEl) eEl.textContent = String(effMapList.length);
    }

    // Sub-tabs switching
    body.querySelectorAll('[data-mtab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var target = btn.dataset.mtab;
        body.querySelectorAll('[data-mtab]').forEach(function (b) {
          b.classList.toggle('is-active', b.dataset.mtab === target);
        });
        body.querySelectorAll('[data-mpane]').forEach(function (p) {
          p.style.display = p.dataset.mpane === target ? '' : 'none';
        });
        if (isEdit && (target === 'visual' || target === 'assets') && !bundleCache) {
          loadMapStudioBundle(false);
        } else if (target === 'visual' && bundleCache) {
          renderVisualStage();
        }
      });
    });

    if (isEdit) {
      var cloneSel = body.querySelector('#mCloneSrc');
      if (cloneSel) {
        cloneSel.innerHTML = mapsLookup.filter(function (ml) { return Number(ml.id) !== Number(mapObj.id); }).map(function (ml) {
          return '<option value="' + ml.id + '">#' + ml.id + ' · ' + esc(ml.NAME || ('Map #' + ml.id)) + '</option>';
        }).join('');
      }
      var btnClone = body.querySelector('#btnMapCloneTerrain');
      if (btnClone) {
        btnClone.addEventListener('click', async function () {
          var srcId = Number(cloneSel.value || -1);
          if (srcId < 0) return;
          if (!confirm('Clone địa hình từ Map #' + srcId + ' ghi đè vào Map #' + mapObj.id + '?')) return;
          btnClone.disabled = true;
          var res = await apiPost('map_clone_terrain', {
            src_id: srcId,
            dst_id: Number(mapObj.id),
            copy_bg: Boolean(body.querySelector('#mCloneBg').checked),
            copy_eff: Boolean(body.querySelector('#mCloneEff').checked)
          });
          btnClone.disabled = false;
          toast(res.message || (res.ok ? 'Đã clone địa hình!' : 'Lỗi clone địa hình'), res.ok ? 'ok' : 'err');
          if (res.ok) {
            bundleCache = null;
            loadMapStudioBundle(true);
          }
        });
      }
    }

    function buildMobSelect(selectedId) {
      var opts = mobTemplates.map(function (mt) {
        var sel = Number(mt.id) === Number(selectedId) ? ' selected' : '';
        return '<option value="' + mt.id + '"' + sel + '>#' + mt.id + ' · ' + esc(mt.NAME || ('Mob #' + mt.id)) + ' (HP ' + fmt(mt.hp) + ')</option>';
      });
      var hasMatch = mobTemplates.some(function (mt) { return Number(mt.id) === Number(selectedId); });
      if (!hasMatch) {
        opts.unshift('<option value="' + Number(selectedId || 0) + '" selected>#' + Number(selectedId || 0) + ' · Mob</option>');
      }
      return opts.join('');
    }

    function buildNpcSelect(selectedId) {
      var opts = npcTemplates.map(function (nt) {
        var sel = Number(nt.id) === Number(selectedId) ? ' selected' : '';
        return '<option value="' + nt.id + '"' + sel + '>#' + nt.id + ' · ' + esc(nt.NAME || ('NPC #' + nt.id)) + '</option>';
      });
      var hasMatch = npcTemplates.some(function (nt) { return Number(nt.id) === Number(selectedId); });
      if (!hasMatch) {
        opts.unshift('<option value="' + Number(selectedId || 0) + '" selected>#' + Number(selectedId || 0) + ' · NPC</option>');
      }
      return opts.join('');
    }

    function buildMapLookupSelect(selectedId) {
      var opts = mapsLookup.map(function (ml) {
        var sel = Number(ml.id) === Number(selectedId) ? ' selected' : '';
        return '<option value="' + ml.id + '"' + sel + '>#' + ml.id + ' · ' + esc(ml.NAME || ('Map #' + ml.id)) + '</option>';
      });
      var hasMatch = mapsLookup.some(function (ml) { return Number(ml.id) === Number(selectedId); });
      if (!hasMatch) {
        opts.unshift('<option value="' + Number(selectedId || 0) + '" selected>#' + Number(selectedId || 0) + '</option>');
      }
      return opts.join('');
    }

    function renderMobs() {
      var tb = body.querySelector('#mMapMobsBody');
      body.querySelector('#mMapMobCnt').textContent = String(mobsList.length);
      if (!mobsList.length) {
        tb.innerHTML = '<tr><td colspan="6" class="empty-row">Chưa có quái vật trên bản đồ này.</td></tr>';
        return;
      }
      tb.innerHTML = mobsList.map(function (mb, i) {
        return '<tr>'
          + '<td><select class="select" data-mf="mob_id" data-mi="' + i + '">' + buildMobSelect(mb.mob_id) + '</select></td>'
          + '<td><input class="input num" type="number" data-mf="level" data-mi="' + i + '" value="' + Number(mb.level || 1) + '"></td>'
          + '<td><input class="input num" type="number" data-mf="hp" data-mi="' + i + '" value="' + Number(mb.hp || 100) + '"></td>'
          + '<td><input class="input num" type="number" data-mf="x" data-mi="' + i + '" value="' + Number(mb.x || 100) + '"></td>'
          + '<td><input class="input num" type="number" data-mf="y" data-mi="' + i + '" value="' + Number(mb.y || 240) + '"></td>'
          + '<td><button type="button" class="btn btn-sm btn-danger" data-mdel="' + i + '">×</button></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-mf]').forEach(function (el) {
        el.addEventListener('change', function () {
          var i = Number(el.dataset.mi);
          var f = el.dataset.mf;
          mobsList[i][f] = Number(el.value || 0);
          if (f === 'mob_id') {
            var tpl = mobTemplates.find(function (t) { return Number(t.id) === Number(el.value); });
            if (tpl && Number(mobsList[i].hp || 0) <= 100 && Number(tpl.hp) > 0) {
              mobsList[i].hp = Number(tpl.hp);
              renderMobs();
            }
          }
        });
      });
      tb.querySelectorAll('[data-mdel]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          mobsList.splice(Number(btn.dataset.mdel), 1);
          renderMobs();
        });
      });
    }

    function renderNpcs() {
      var tb = body.querySelector('#mMapNpcsBody');
      body.querySelector('#mMapNpcCnt').textContent = String(npcsList.length);
      if (!npcsList.length) {
        tb.innerHTML = '<tr><td colspan="4" class="empty-row">Chưa có NPC trên bản đồ này.</td></tr>';
        return;
      }
      tb.innerHTML = npcsList.map(function (np, i) {
        var tpl = npcTemplates.find(function (t) { return Number(t.id) === Number(np.npc_id); });
        var nIcon = tpl ? npcIconHtml(tpl.id, tpl.avatar, tpl.head, 'item-icon-sm') : npcIconHtml(np.npc_id, np.avatar, np.head, 'item-icon-sm');
        return '<tr>'
          + '<td><div class="entity-cell">' + nIcon + '<select class="select" data-nf="npc_id" data-ni="' + i + '" style="flex:1;min-width:140px;">' + buildNpcSelect(np.npc_id) + '</select></div></td>'
          + '<td><input class="input num" type="number" data-nf="x" data-ni="' + i + '" value="' + Number(np.x || 100) + '"></td>'
          + '<td><input class="input num" type="number" data-nf="y" data-ni="' + i + '" value="' + Number(np.y || 240) + '"></td>'
          + '<td><button type="button" class="btn btn-sm btn-danger" data-ndel="' + i + '">×</button></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-nf]').forEach(function (el) {
        el.addEventListener('change', function () {
          var idx = Number(el.dataset.ni);
          var f = el.dataset.nf;
          npcsList[idx][f] = Number(el.value || 0);
          if (f === 'npc_id') renderNpcs();
        });
      });
      tb.querySelectorAll('[data-ndel]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          npcsList.splice(Number(btn.dataset.ndel), 1);
          renderNpcs();
        });
      });
    }

    function renderWaypoints() {
      var wrap = body.querySelector('#mMapWpsWrap');
      body.querySelector('#mMapWpCnt').textContent = String(wpsList.length);
      if (!wpsList.length) {
        wrap.innerHTML = '<div style="padding:18px;text-align:center;color:var(--ink-muted);font-size:13px;">Chưa có cổng chuyển map (Waypoint) nào.</div>';
        return;
      }
      wrap.innerHTML = wpsList.map(function (w, i) {
        return '<div class="card" style="padding:12px;background:var(--surface-2);">'
          + '<div class="toolbar" style="justify-content:space-between;margin-bottom:8px;">'
            + '<strong style="font-size:13px;">Cổng #' + (i + 1) + '</strong>'
            + '<button type="button" class="btn btn-sm btn-danger" data-wdel="' + i + '">Xóa Cổng</button>'
          + '</div>'
          + '<div class="form-grid" style="grid-template-columns:repeat(auto-fit,minmax(min(100%,140px),1fr));gap:8px;">'
            + '<div class="form-group" style="grid-column:1/-1;"><label>Tên cổng</label><input class="input" data-wf="name" data-wi="' + i + '" value="' + esc(w.name || '') + '"></div>'
            + '<div class="form-group" style="grid-column:1/-1;"><label>Map đích (go_map)</label><select class="select" data-wf="go_map" data-wi="' + i + '">' + buildMapLookupSelect(w.go_map) + '</select></div>'
            + '<div class="form-group"><label>min_x</label><input class="input num" type="number" data-wf="min_x" data-wi="' + i + '" value="' + Number(w.min_x || 0) + '"></div>'
            + '<div class="form-group"><label>min_y</label><input class="input num" type="number" data-wf="min_y" data-wi="' + i + '" value="' + Number(w.min_y || 0) + '"></div>'
            + '<div class="form-group"><label>max_x</label><input class="input num" type="number" data-wf="max_x" data-wi="' + i + '" value="' + Number(w.max_x || 0) + '"></div>'
            + '<div class="form-group"><label>max_y</label><input class="input num" type="number" data-wf="max_y" data-wi="' + i + '" value="' + Number(w.max_y || 0) + '"></div>'
            + '<div class="form-group"><label>Đích X (go_x)</label><input class="input num" type="number" data-wf="go_x" data-wi="' + i + '" value="' + Number(w.go_x || 0) + '"></div>'
            + '<div class="form-group"><label>Đích Y (go_y)</label><input class="input num" type="number" data-wf="go_y" data-wi="' + i + '" value="' + Number(w.go_y || 0) + '"></div>'
            + '<div class="form-group" style="display:flex;align-items:flex-end;">'
              + '<label style="display:inline-flex;align-items:center;gap:6px;margin-bottom:6px;cursor:pointer;"><input type="checkbox" data-wf="is_enter" data-wi="' + i + '"' + (Number(w.is_enter) === 1 ? ' checked' : '') + '> Vào nhà (is_enter)</label>'
            + '</div>'
            + '<div class="form-group" style="display:flex;align-items:flex-end;">'
              + '<label style="display:inline-flex;align-items:center;gap:6px;margin-bottom:6px;cursor:pointer;"><input type="checkbox" data-wf="is_offline" data-wi="' + i + '"' + (Number(w.is_offline) === 1 ? ' checked' : '') + '> Offline (is_offline)</label>'
            + '</div>'
          + '</div>'
          + '</div>';
      }).join('');

      wrap.querySelectorAll('[data-wf]').forEach(function (el) {
        var evt = el.tagName === 'INPUT' && el.type === 'text' ? 'input' : 'change';
        el.addEventListener(evt, function () {
          var idx = Number(el.dataset.wi);
          var f = el.dataset.wf;
          if (el.type === 'checkbox') {
            wpsList[idx][f] = el.checked ? 1 : 0;
          } else if (f === 'name') {
            wpsList[idx][f] = el.value;
          } else {
            wpsList[idx][f] = Number(el.value || 0);
          }
        });
      });
      wrap.querySelectorAll('[data-wdel]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          wpsList.splice(Number(btn.dataset.wdel), 1);
          renderWaypoints();
        });
      });
    }

    body.querySelector('#btnMapAddMob').addEventListener('click', function () {
      var firstMob = mobTemplates[0] || { id: 1, hp: 200 };
      mobsList.push({ mob_id: Number(firstMob.id), level: 1, hp: Number(firstMob.hp || 200), x: 300, y: 240 });
      renderMobs();
    });

    body.querySelector('#btnMapAddNpc').addEventListener('click', function () {
      var firstNpc = npcTemplates[0] || { id: 0 };
      npcsList.push({ npc_id: Number(firstNpc.id), x: 200, y: 240 });
      renderNpcs();
    });

    body.querySelector('#btnMapAddWp').addEventListener('click', function () {
      wpsList.push({
        name: 'Cổng mới',
        min_x: 0, min_y: 200, max_x: 60, max_y: 360,
        is_enter: 0, is_offline: 0, go_map: 0, go_x: 100, go_y: 240
      });
      renderWaypoints();
    });

    renderMobs();
    renderNpcs();
    renderWaypoints();

    function findCatalogImage(tplId) {
      var found = bgCatalog.find(function (c) { return Number(c.id) === Number(tplId); });
      return found ? Number(found.image_id) : -1;
    }

    function renderBgItems() {
      var tb = body.querySelector('#mMapBgBody');
      updateAssetCnt();
      if (!tb) return;
      if (!bgItemsList.length) {
        tb.innerHTML = '<tr><td colspan="5" class="empty-row">Chưa có prop nền (Item BG) nào.</td></tr>';
        return;
      }
      tb.innerHTML = bgItemsList.map(function (it, i) {
        var imgId = findCatalogImage(it.tpl_id);
        var thumb = imgId >= 0
          ? '<img src="map_asset.php?type=bg_item&img=' + imgId + '" alt="" style="width:32px;height:32px;object-fit:contain;background:#0f172a;border-radius:4px;" onerror="this.style.visibility=\'hidden\'">'
          : '';
        return '<tr>'
          + '<td>' + thumb + '</td>'
          + '<td><input class="input num" type="number" data-bgf="tpl_id" data-bgi="' + i + '" value="' + Number(it.tpl_id || 0) + '" style="width:110px;padding:4px 7px;">'
            + '<span style="font-size:11px;color:var(--ink-muted);margin-left:6px;">img#' + imgId + '</span></td>'
          + '<td><input class="input num" type="number" data-bgf="x" data-bgi="' + i + '" value="' + Number(it.x || 0) + '" style="padding:4px 7px;"></td>'
          + '<td><input class="input num" type="number" data-bgf="y" data-bgi="' + i + '" value="' + Number(it.y || 0) + '" style="padding:4px 7px;"></td>'
          + '<td><button type="button" class="btn btn-sm btn-danger" data-bgdel="' + i + '">×</button></td>'
          + '</tr>';
      }).join('');
      tb.querySelectorAll('[data-bgf]').forEach(function (el) {
        el.addEventListener('change', function () {
          var i = Number(el.dataset.bgi);
          bgItemsList[i][el.dataset.bgf] = Number(el.value || 0);
          renderVisualStage();
        });
      });
      tb.querySelectorAll('[data-bgdel]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          bgItemsList.splice(Number(btn.dataset.bgdel), 1);
          renderBgItems();
          renderVisualStage();
        });
      });
    }

    function renderEffMap() {
      var tb = body.querySelector('#mMapEffBody');
      updateAssetCnt();
      if (!tb) return;
      if (!effMapList.length) {
        tb.innerHTML = '<tr><td colspan="3" class="empty-row">Chưa có hiệu ứng động (eff_map) nào.</td></tr>';
        return;
      }
      tb.innerHTML = effMapList.map(function (ef, i) {
        return '<tr>'
          + '<td><select class="select" data-eff="key" data-efi="' + i + '" style="padding:4px 7px;">'
            + '<option value="eff"' + (ef.key === 'eff' ? ' selected' : '') + '>eff</option>'
            + '<option value="beff"' + (ef.key === 'beff' ? ' selected' : '') + '>beff</option>'
          + '</select></td>'
          + '<td><input class="input" data-eff="value" data-efi="' + i + '" value="' + esc(ef.value || '') + '" style="padding:4px 7px;font-family:monospace;"></td>'
          + '<td><button type="button" class="btn btn-sm btn-danger" data-efdel="' + i + '">×</button></td>'
          + '</tr>';
      }).join('');
      tb.querySelectorAll('[data-eff]').forEach(function (el) {
        el.addEventListener(el.tagName === 'INPUT' ? 'input' : 'change', function () {
          var i = Number(el.dataset.efi);
          effMapList[i][el.dataset.eff] = el.value.trim();
          renderVisualStage();
        });
      });
      tb.querySelectorAll('[data-efdel]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          effMapList.splice(Number(btn.dataset.efdel), 1);
          renderEffMap();
          renderVisualStage();
        });
      });
    }

    function populateBgCatalogSelect() {
      var sel = body.querySelector('#mBgTplPick');
      if (!sel || !bgCatalog.length) return;
      sel.innerHTML = bgCatalog.slice().sort(function (a, b) { return Number(b.id) - Number(a.id); }).map(function (c) {
        return '<option value="' + c.id + '">tpl#' + c.id + ' (img#' + c.image_id + ' · L' + c.layer + ')</option>';
      }).join('');
    }

    function renderVisualStage() {
      var box = body.querySelector('#mVisBox');
      if (!box || !bundleCache || !bundleCache.preview_url) return;
      var pxw = Math.max(1, Number(bundleCache.pxw || 1200));
      var pxh = Math.max(1, Number(bundleCache.pxh || 600));
      var showMob = body.querySelector('#mOvMob').checked;
      var showNpc = body.querySelector('#mOvNpc').checked;
      var showWp = body.querySelector('#mOvWp').checked;
      var showBg = body.querySelector('#mOvBg').checked;
      var showEff = body.querySelector('#mOvEff').checked;

      var overlays = '';
      if (showWp) {
        overlays += wpsList.map(function (w) {
          var l = (Number(w.min_x || 0) / pxw * 100).toFixed(2);
          var t = (Number(w.min_y || 0) / pxh * 100).toFixed(2);
          var wd = (Math.max(16, Number(w.max_x || 24) - Number(w.min_x || 0)) / pxw * 100).toFixed(2);
          var ht = (Math.max(24, Number(w.max_y || 24) - Number(w.min_y || 0)) / pxh * 100).toFixed(2);
          return '<div title="Cổng: ' + esc(w.name || '') + ' → Map #' + Number(w.go_map || 0) + '" style="position:absolute;left:' + l + '%;top:' + t + '%;width:' + wd + '%;height:' + ht + '%;border:2px dashed #38bdf8;background:rgba(56,189,248,0.16);pointer-events:none;"></div>';
        }).join('');
      }
      if (showBg) {
        overlays += bgItemsList.map(function (b) {
          var l = (Number(b.x || 0) * 24 / pxw * 100).toFixed(2);
          var t = (Number(b.y || 0) * 24 / pxh * 100).toFixed(2);
          return '<div title="Prop tpl#' + Number(b.tpl_id) + ' (' + b.x + ',' + b.y + ')" style="position:absolute;left:' + l + '%;top:' + t + '%;width:9px;height:9px;margin:-4px 0 0 -4px;border-radius:2px;background:#22c55e;border:1px solid #fff;pointer-events:none;"></div>';
        }).join('');
      }
      if (showEff) {
        overlays += effMapList.filter(function (e) { return e.key === 'eff'; }).map(function (e) {
          var pts = String(e.value || '').split('.');
          if (pts.length < 4) return '';
          var l = (Number(pts[2] || 0) / pxw * 100).toFixed(2);
          var t = (Number(pts[3] || 0) / pxh * 100).toFixed(2);
          return '<div title="Eff #' + esc(pts[0]) + ' (' + esc(e.value) + ')" style="position:absolute;left:' + l + '%;top:' + t + '%;width:10px;height:10px;margin:-5px 0 0 -5px;border-radius:50%;background:#c084fc;border:1.5px solid #fff;box-shadow:0 0 6px #a855f7;pointer-events:none;"></div>';
        }).join('');
      }
      if (showMob) {
        overlays += mobsList.map(function (m) {
          var l = (Number(m.x || 0) / pxw * 100).toFixed(2);
          var t = (Number(m.y || 0) / pxh * 100).toFixed(2);
          return '<div title="Quái #' + Number(m.mob_id) + ' (' + m.x + ',' + m.y + ')" style="position:absolute;left:' + l + '%;top:' + t + '%;width:12px;height:12px;margin:-6px 0 0 -6px;border-radius:50%;background:#ef4444;border:2px solid #fff;pointer-events:none;"></div>';
        }).join('');
      }
      if (showNpc) {
        overlays += npcsList.map(function (n) {
          var l = (Number(n.x || 0) / pxw * 100).toFixed(2);
          var t = (Number(n.y || 0) / pxh * 100).toFixed(2);
          return '<div title="NPC #' + Number(n.npc_id) + ' (' + n.x + ',' + n.y + ')" style="position:absolute;left:' + l + '%;top:' + t + '%;width:14px;height:14px;margin:-7px 0 0 -7px;border-radius:50%;background:#f59e0b;border:2px solid #fff;pointer-events:none;"></div>';
        }).join('');
      }

      box.innerHTML = '<div id="mVisStage" style="position:relative;display:inline-block;cursor:crosshair;line-height:0;min-width:100%;">'
        + '<img src="' + esc(bundleCache.preview_url) + '" alt="Map Preview" style="display:block;width:100%;height:auto;user-select:none;" draggable="false">'
        + overlays
        + '</div>';

      var stage = box.querySelector('#mVisStage');
      var coordBadge = body.querySelector('#mVisCoords');
      stage.addEventListener('mousemove', function (ev) {
        var r = stage.getBoundingClientRect();
        var mx = Math.max(0, Math.min(pxw, Math.round((ev.clientX - r.left) / r.width * pxw)));
        var my = Math.max(0, Math.min(pxh, Math.round((ev.clientY - r.top) / r.height * pxh)));
        if (coordBadge) coordBadge.textContent = 'X: ' + mx + ', Y: ' + my;
      });
      stage.addEventListener('click', function (ev) {
        var r = stage.getBoundingClientRect();
        var mx = Math.max(0, Math.min(pxw, Math.round((ev.clientX - r.left) / r.width * pxw)));
        var my = Math.max(0, Math.min(pxh, Math.round((ev.clientY - r.top) / r.height * pxh)));
        var mode = body.querySelector('#mVisMode').value;
        if (mode === 'inspect') {
          toast('Tọa độ đã chọn: X=' + mx + ', Y=' + my + ' (tile ' + Math.floor(mx / 24) + ',' + Math.floor(my / 24) + ')', 'ok');
        } else if (mode === 'mob') {
          var firstMob = mobTemplates[0] || { id: 1, hp: 200 };
          mobsList.push({ mob_id: Number(firstMob.id), level: 1, hp: Number(firstMob.hp || 200), x: mx, y: my });
          renderMobs();
          renderVisualStage();
          toast('Đã thêm Quái #' + firstMob.id + ' tại (' + mx + ', ' + my + ')', 'ok');
        } else if (mode === 'npc') {
          var firstNpc = npcTemplates[0] || { id: 0 };
          npcsList.push({ npc_id: Number(firstNpc.id), x: mx, y: my });
          renderNpcs();
          renderVisualStage();
          toast('Đã thêm NPC #' + firstNpc.id + ' tại (' + mx + ', ' + my + ')', 'ok');
        } else if (mode === 'bg') {
          var tplId = Number(body.querySelector('#mBgTplPick').value || 597);
          var tx = Math.floor(mx / 24);
          var ty = Math.floor(my / 24);
          bgItemsList.push({ tpl_id: tplId, x: tx, y: ty });
          renderBgItems();
          renderVisualStage();
          toast('Đã thêm Prop tpl#' + tplId + ' tại tile (' + tx + ', ' + ty + ') — nhớ Lưu Item BG ở Tab 6!', 'ok');
        } else if (mode === 'eff') {
          var pv = String(body.querySelector('#mEffPreset').value || 'eff|336.2.300.336').split('|');
          if (pv[0] === 'eff') {
            var ep = pv[1].split('.');
            ep[2] = String(mx);
            ep[3] = String(my);
            effMapList.push({ key: 'eff', value: ep.join('.') });
          } else {
            effMapList.push({ key: 'beff', value: pv[1] });
          }
          renderEffMap();
          renderVisualStage();
          toast('Đã thêm Hiệu ứng tại (' + mx + ', ' + my + ') — nhớ Lưu Eff Map ở Tab 6!', 'ok');
        }
      });
    }

    async function loadMapStudioBundle(forceRefresh) {
      if (!isEdit) return;
      var box = body.querySelector('#mVisBox');
      if (box) box.innerHTML = '<div style="padding:24px;color:var(--ink-muted);font-size:13px;">Đang tải ảnh &amp; dữ liệu bản đồ #' + mapObj.id + '...</div>';
      var params = { id: Number(mapObj.id) };
      if (forceRefresh) {
        params.tile_id = Number(body.querySelector('#mMapTile').value || mapObj.tile_id || 1);
        params.bg_id = Number(body.querySelector('#mMapBg').value || mapObj.bg_id || 0);
        params.bg_type = Number(body.querySelector('#mMapBgType').value || mapObj.bg_type || 0);
      }
      var res = await apiGet('map_render_data', params);
      if (!res || !res.ok) {
        if (box) box.innerHTML = '<div style="padding:24px;color:#f87171;font-size:13px;">' + esc((res && res.message) ? res.message : 'Cần bật Java Live Bridge để tải ảnh Map trực quan.') + '</div>';
        return;
      }
      bundleCache = res;
      bgItemsList = Array.isArray(res.bg_items) ? res.bg_items.map(function (x) { return Object.assign({}, x); }) : [];
      bgCatalog = Array.isArray(res.bg_catalog) ? res.bg_catalog : [];
      effMapList = Array.isArray(res.eff_map) ? res.eff_map.map(function (x) { return Object.assign({}, x); }) : [];
      populateBgCatalogSelect();
      renderBgItems();
      renderEffMap();
      renderVisualStage();
    }

    ['mOvMob', 'mOvNpc', 'mOvWp', 'mOvBg', 'mOvEff'].forEach(function (oid) {
      var el = body.querySelector('#' + oid);
      if (el) el.addEventListener('change', renderVisualStage);
    });
    var btnVisReload = body.querySelector('#btnVisReload');
    if (btnVisReload) btnVisReload.addEventListener('click', function () { loadMapStudioBundle(true); });

    var btnAddBg = body.querySelector('#btnAddBgProp');
    if (btnAddBg) btnAddBg.addEventListener('click', function () {
      var tplId = Number(body.querySelector('#mBgTplPick').value || 597);
      bgItemsList.push({ tpl_id: tplId, x: 10, y: 12 });
      renderBgItems();
      renderVisualStage();
    });
    var btnSaveBg = body.querySelector('#btnSaveBgProps');
    if (btnSaveBg) btnSaveBg.addEventListener('click', async function () {
      if (!isEdit) { toast('Hãy Lưu Bản Đồ mới trước khi lưu Item BG.', 'err'); return; }
      btnSaveBg.disabled = true;
      var res = await apiPost('map_save_bg_items', { id: Number(mapObj.id), bg_items: bgItemsList });
      btnSaveBg.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Item BG!' : 'Lỗi lưu Item BG'), res.ok ? 'ok' : 'err');
      if (res.ok) loadMapStudioBundle(true);
    });
    var btnAddEff = body.querySelector('#btnAddEffEntry');
    if (btnAddEff) btnAddEff.addEventListener('click', function () {
      var pv = String(body.querySelector('#mEffPreset').value || 'beff|11').split('|');
      effMapList.push({ key: pv[0], value: pv[1] });
      renderEffMap();
      renderVisualStage();
    });
    var btnSaveEff = body.querySelector('#btnSaveEffMap');
    if (btnSaveEff) btnSaveEff.addEventListener('click', async function () {
      if (!isEdit) { toast('Hãy Lưu Bản Đồ mới trước khi lưu Eff Map.', 'err'); return; }
      btnSaveEff.disabled = true;
      var res = await apiPost('map_save_eff_map', { id: Number(mapObj.id), eff_map: effMapList });
      btnSaveEff.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Eff Map!' : 'Lỗi lưu Eff Map'), res.ok ? 'ok' : 'err');
      if (res.ok) loadMapStudioBundle(true);
    });

    var btnHotReload = body.querySelector('#mMapHotReload');
    if (btnHotReload) btnHotReload.addEventListener('click', async function () {
      btnHotReload.disabled = true;
      var res = await apiPost('map_hot_reload', { id: Number(mapObj.id) });
      btnHotReload.disabled = false;
      toast(res.message || (res.ok ? 'Đã áp dụng nóng vào RAM!' : 'Lỗi Hot-Reload'), res.ok ? 'ok' : 'err');
    });

    body.querySelector('#mMapCancel').addEventListener('click', closeModal);
    body.querySelector('#mMapSave').addEventListener('click', async function () {
      var idVal = body.querySelector('#mMapId').value.trim();
      var nameVal = body.querySelector('#mMapName').value.trim();
      if (idVal === '' || isNaN(Number(idVal)) || Number(idVal) < 0 || !nameVal) {
        toast('Vui lòng nhập ID (>= 0) và Tên bản đồ.', 'err');
        return;
      }
      var payload = {
        is_edit: isEdit,
        hot_reload: true,
        id: Number(idVal),
        NAME: nameVal,
        planet_id: Number(body.querySelector('#mMapPlanet').value || 0),
        zones: Math.max(1, Math.min(127, Number(body.querySelector('#mMapZones').value || 1))),
        max_player: Math.max(1, Math.min(127, Number(body.querySelector('#mMapMaxP').value || 15))),
        type: Number(body.querySelector('#mMapType').value || 0),
        tile_id: Math.max(1, Number(body.querySelector('#mMapTile').value || 1)),
        bg_id: Number(body.querySelector('#mMapBg').value || 0),
        bg_type: Number(body.querySelector('#mMapBgType').value || 0),
        is_map_double: body.querySelector('#mMapDouble').checked ? 1 : 0,
        mobs_parsed: mobsList,
        npcs_parsed: npcsList,
        waypoints_parsed: wpsList
      };
      var btn = this;
      btn.disabled = true;
      var res = await apiPost('map_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu bản đồ!' : 'Lỗi lưu bản đồ'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadMaps();
      }
    });
  }

  /* =========================================================================
   * MODULE 14 — VẬT PHẨM, PART, HEAD AVATAR & HEAD 2 FRAMES (#view-items)
   * ========================================================================= */

  var itemState = {
    mounted: false,
    subTab: 'items',
    items: { q: '', type: '', gender: '', page: 1, per_page: 30, total: 0, next_id: 0, rows: [] },
    parts: { q: '', type: '', page: 1, per_page: 30, total: 0, next_id: 0, rows: [] },
    heads: { q: '', page: 1, per_page: 40, total: 0, rows: [] },
    frames: { q: '', total: 0, next_id: 0, rows: [] }
  };

  function ensureItemsView() {
    var root = document.getElementById('view-items');
    if (!root || itemState.mounted) return;
    itemState.mounted = true;

    var typeFilterOpts = '<option value="">Tất cả loại (TYPE)</option>' + ITEM_TYPES.map(function (t) {
      return '<option value="' + t.id + '">' + esc(t.label) + '</option>';
    }).join('');

    root.innerHTML = ''
      + '<div class="sub-tabs" id="itemsSubTabs">'
        + '<button type="button" class="sub-tab-btn is-active" data-itab="items">1. Vật Phẩm (item_template)</button>'
        + '<button type="button" class="sub-tab-btn" data-itab="parts">2. Part Ngoại Trang</button>'
        + '<button type="button" class="sub-tab-btn" data-itab="heads">3. Head Avatar</button>'
        + '<button type="button" class="sub-tab-btn" data-itab="frames">4. Head 2 Frames</button>'
      + '</div>'

      // TAB 1: ITEMS
      + '<div id="itemPane-items" class="card">'
        + '<div class="card-head">'
          + '<h2>Danh Mục Vật Phẩm (item_template)</h2>'
          + '<div class="toolbar">'
            + '<input id="itSearch" class="input" style="width:220px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tên, mô tả hoặc ID...">'
            + '<select id="itTypeFilter" class="select" style="width:185px;">' + typeFilterOpts + '</select>'
            + '<select id="itGenderFilter" class="select" style="width:140px;">'
              + '<option value="">Tất cả hành tinh</option>'
              + '<option value="0">Trái Đất (0)</option>'
              + '<option value="1">Namếc (1)</option>'
              + '<option value="2">Xayda (2)</option>'
              + '<option value="3">Chung (3)</option>'
            + '</select>'
            + '<button type="button" id="btnItemCreate" class="btn btn-primary">+ Tạo Item</button>'
            + '<button type="button" id="btnItemBatch" class="btn btn-ok">Tạo hàng loạt (Batch)</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th style="width:54px;">Icon</th>'
              + '<th style="width:74px;">ID</th>'
              + '<th>Tên &amp; Mô tả</th>'
              + '<th>Loại (TYPE)</th>'
              + '<th>Hành tinh</th>'
              + '<th>Part / H-B-L</th>'
              + '<th>Icon ID / Lv</th>'
              + '<th style="width:130px;">Thao tác</th>'
            + '</tr></thead>'
            + '<tbody id="itemsTableBody"><tr><td colspan="8" class="empty-row">Đang tải vật phẩm...</td></tr></tbody>'
          + '</table>'
        + '</div>'
        + '<div id="itemsPagerBar" class="pager-bar"></div>'
      + '</div>'

      // TAB 2: PARTS
      + '<div id="itemPane-parts" class="card" style="display:none;">'
        + '<div class="card-head">'
          + '<h2>Part Ngoại Trang (part)</h2>'
          + '<div class="toolbar">'
            + '<input id="partSearch" class="input" style="width:220px;max-width:100%;box-sizing:border-box;" placeholder="Tìm ID hoặc dữ liệu...">'
            + '<select id="partTypeFilter" class="select" style="width:170px;">'
              + '<option value="">Tất cả loại Part</option>'
              + '<option value="0">0 · Đầu (Head)</option>'
              + '<option value="1">1 · Thân (Body)</option>'
              + '<option value="2">2 · Chân (Leg)</option>'
              + '<option value="3">3 · Túi / Cờ (Bag)</option>'
            + '</select>'
            + '<button type="button" id="btnPartCreate" class="btn btn-primary">+ Tạo Part</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th style="width:62px;">Preview</th>'
              + '<th style="width:90px;">Part ID</th>'
              + '<th style="width:170px;">Loại (TYPE)</th>'
              + '<th>Dữ liệu JSON (DATA)</th>'
              + '<th style="width:130px;">Thao tác</th>'
            + '</tr></thead>'
            + '<tbody id="partsTableBody"><tr><td colspan="5" class="empty-row">Chưa tải dữ liệu.</td></tr></tbody>'
          + '</table>'
        + '</div>'
        + '<div id="partsPagerBar" class="pager-bar"></div>'
      + '</div>'

      // TAB 3: HEAD AVATAR
      + '<div id="itemPane-heads" class="card" style="display:none;">'
        + '<div class="card-head">'
          + '<h2>Head Avatar (head_avatar)</h2>'
          + '<div class="toolbar">'
            + '<input id="headSearch" class="input" style="width:220px;max-width:100%;box-sizing:border-box;" placeholder="Tìm head_id hoặc avatar_id...">'
            + '<button type="button" id="btnHeadCreate" class="btn btn-primary">+ Thêm Head Avatar</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th style="width:74px;">Preview</th>'
              + '<th>Head ID</th>'
              + '<th>Avatar Icon ID</th>'
              + '<th style="width:130px;">Thao tác</th>'
            + '</tr></thead>'
            + '<tbody id="headsTableBody"><tr><td colspan="4" class="empty-row">Chưa tải dữ liệu.</td></tr></tbody>'
          + '</table>'
        + '</div>'
        + '<div id="headsPagerBar" class="pager-bar"></div>'
      + '</div>'

      // TAB 4: HEAD 2 FRAMES
      + '<div id="itemPane-frames" class="card" style="display:none;">'
        + '<div class="card-head">'
          + '<h2>Head 2 Frames (array_head_2_frames)</h2>'
          + '<div class="toolbar">'
            + '<input id="frameSearch" class="input" style="width:220px;max-width:100%;box-sizing:border-box;" placeholder="Tìm ID hoặc nội dung data...">'
            + '<button type="button" id="btnFrameCreate" class="btn btn-primary">+ Thêm Head 2 Frames</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th style="width:128px;">Preview</th>'
              + '<th style="width:90px;">ID</th>'
              + '<th>Dữ liệu JSON (data)</th>'
              + '<th style="width:130px;">Thao tác</th>'
            + '</tr></thead>'
            + '<tbody id="framesTableBody"><tr><td colspan="4" class="empty-row">Chưa tải dữ liệu.</td></tr></tbody>'
          + '</table>'
        + '</div>'
      + '</div>';

    // Sub-tab switch
    root.querySelectorAll('[data-itab]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        switchItemSubTab(btn.dataset.itab);
      });
    });

    // Items events
    document.getElementById('itSearch').addEventListener('input', debounce(function (e) {
      itemState.items.q = (e.target.value || '').trim();
      itemState.items.page = 1;
      loadItemsList();
    }, 200));
    document.getElementById('itTypeFilter').addEventListener('change', function (e) {
      itemState.items.type = e.target.value;
      itemState.items.page = 1;
      loadItemsList();
    });
    document.getElementById('itGenderFilter').addEventListener('change', function (e) {
      itemState.items.gender = e.target.value;
      itemState.items.page = 1;
      loadItemsList();
    });
    document.getElementById('btnItemCreate').addEventListener('click', function () { openItemModal(null); });
    document.getElementById('btnItemBatch').addEventListener('click', openItemBatchModal);

    // Parts events
    document.getElementById('partSearch').addEventListener('input', debounce(function (e) {
      itemState.parts.q = (e.target.value || '').trim();
      itemState.parts.page = 1;
      loadPartsList();
    }, 200));
    document.getElementById('partTypeFilter').addEventListener('change', function (e) {
      itemState.parts.type = e.target.value;
      itemState.parts.page = 1;
      loadPartsList();
    });
    document.getElementById('btnPartCreate').addEventListener('click', function () { openPartModal(null); });

    // Heads events
    document.getElementById('headSearch').addEventListener('input', debounce(function (e) {
      itemState.heads.q = (e.target.value || '').trim();
      itemState.heads.page = 1;
      loadHeadsList();
    }, 200));
    document.getElementById('btnHeadCreate').addEventListener('click', function () { openHeadModal(null); });

    // Frames events
    document.getElementById('frameSearch').addEventListener('input', debounce(function (e) {
      itemState.frames.q = (e.target.value || '').trim();
      loadHeadFramesList();
    }, 200));
    document.getElementById('btnFrameCreate').addEventListener('click', function () { openHeadFrameModal(null); });
  }

  function switchItemSubTab(tab) {
    itemState.subTab = tab;
    document.querySelectorAll('#itemsSubTabs [data-itab]').forEach(function (b) {
      b.classList.toggle('is-active', b.dataset.itab === tab);
    });
    ['items', 'parts', 'heads', 'frames'].forEach(function (k) {
      var el = document.getElementById('itemPane-' + k);
      if (el) el.style.display = k === tab ? '' : 'none';
    });
    if (tab === 'items') loadItemsList();
    else if (tab === 'parts') loadPartsList();
    else if (tab === 'heads') loadHeadsList();
    else if (tab === 'frames') loadHeadFramesList();
  }

  function loadItemsView() {
    ensureItemsView();
    switchItemSubTab(itemState.subTab || 'items');
  }

  // --- Sub-tab 1: item_template ---
  async function loadItemsList() {
    var st = itemState.items;
    var tb = document.getElementById('itemsTableBody');
    var params = { q: st.q, page: st.page, per_page: st.per_page };
    if (st.type !== '') params.type = st.type;
    if (st.gender !== '') params.gender = st.gender;

    var data = await apiGet('items_list', params);
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách vật phẩm', 'err');
      return;
    }
    st.rows = Array.isArray(data.rows) ? data.rows : [];
    st.total = Number(data.total || 0);
    st.next_id = Number(data.next_id || 0);
    st.page = Number(data.page || 1);

    if (!st.rows.length) {
      tb.innerHTML = '<tr><td colspan="8" class="empty-row">Không tìm thấy vật phẩm nào khớp bộ lọc.</td></tr>';
    } else {
      tb.innerHTML = st.rows.map(function (it) {
        var hbl = (Number(it.head) >= 0 || Number(it.body) >= 0 || Number(it.leg) >= 0)
          ? '<div class="num" style="font-size:11px;color:var(--ink-muted);">H:' + it.head + ' B:' + it.body + ' L:' + it.leg + '</div>'
          : '';
        return '<tr>'
          + '<td>' + iconHtml(it.icon_id, it.id, '') + '</td>'
          + '<td class="num"><strong>#' + it.id + '</strong></td>'
          + '<td>'
            + '<div><strong>' + esc(it.NAME || '') + '</strong></div>'
            + (it.description ? '<div style="font-size:12px;color:var(--ink-muted);max-width:340px;">' + esc(it.description) + '</div>' : '')
          + '</td>'
          + '<td><span class="badge badge-muted">' + esc(itemTypeLabel(it.TYPE)) + '</span></td>'
          + '<td>' + planetBadge(it.gender) + '</td>'
          + '<td class="num">part <strong>' + Number(it.part != null ? it.part : -1) + '</strong>' + hbl + '</td>'
          + '<td class="num" style="font-size:12px;">icon <strong>' + Number(it.icon_id || 0) + '</strong><div>Lv ' + Number(it.level || 0) + '</div></td>'
          + '<td><div class="toolbar">'
            + '<button type="button" class="btn btn-sm btn-primary" data-it-edit="' + it.id + '">Sửa</button>'
            + '<button type="button" class="btn btn-sm btn-danger" data-it-del="' + it.id + '">Xóa</button>'
          + '</div></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-it-edit]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var id = Number(btn.dataset.itEdit);
          var row = st.rows.find(function (x) { return Number(x.id) === id; });
          if (row) openItemModal(row);
        });
      });
      tb.querySelectorAll('[data-it-del]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.itDel);
          if (!confirm('Xóa vật phẩm #' + id + ' khỏi item_template? Hãy chắc chắn không có shop/túi đồ đang phụ thuộc!')) return;
          btn.disabled = true;
          var res = await apiPost('item_delete', { id: id });
          btn.disabled = false;
          toast(res.message || (res.ok ? 'Đã xóa vật phẩm!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
          if (res.ok) loadItemsList();
        });
      });
    }

    renderPagerBar(document.getElementById('itemsPagerBar'), st.page, st.per_page, st.total, function (next) {
      st.page = next;
      loadItemsList();
    });
  }

  function openItemModal(it) {
    var isEdit = Boolean(it);
    var d = isEdit ? it : {
      id: itemState.items.next_id || '',
      TYPE: 5,
      gender: 3,
      NAME: '',
      description: '',
      level: 0,
      icon_id: 0,
      part: -1,
      is_up_to_up: 0,
      power_require: 0,
      gold: 0,
      gem: 0,
      head: -1,
      body: -1,
      leg: -1
    };

    var genderOpts = PLANETS.map(function (p) {
      return '<option value="' + p.id + '"' + (Number(d.gender) === p.id ? ' selected' : '') + '>' + esc(p.label) + ' (' + p.id + ')</option>';
    }).join('');

    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group">'
          + '<label for="mItId">Item ID</label>'
          + '<input id="mItId" class="input num" type="number" value="' + esc(d.id) + '"' + (isEdit ? ' readonly style="opacity:0.75;"' : '') + '>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItName">Tên vật phẩm (<code>NAME</code>)</label>'
          + '<input id="mItName" class="input" value="' + esc(d.NAME || '') + '" placeholder="Nhập tên vật phẩm...">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItType">Loại (<code>TYPE</code>)</label>'
          + '<input id="mItType" class="input num" type="number" list="mItTypeHints" value="' + Number(d.TYPE || 0) + '">'
          + '<datalist id="mItTypeHints">' + ITEM_TYPES.map(function (t) { return '<option value="' + t.id + '">' + esc(t.label) + '</option>'; }).join('') + '</datalist>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItGender">Hành tinh (<code>gender</code>)</label>'
          + '<select id="mItGender" class="select">' + genderOpts + '</select>'
        + '</div>'
        + '<div class="form-group" style="grid-column:1/-1;">'
          + '<label for="mItDesc">Mô tả (<code>description</code> · tối đa 75 ký tự <span id="mItDescLen" class="num"></span>)</label>'
          + '<input id="mItDesc" class="input" maxlength="75" value="' + esc(d.description || '') + '" placeholder="Mô tả ngắn hiển thị trong game...">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItIcon">Icon ID (<code>icon_id</code>)</label>'
          + '<div style="display:flex;align-items:center;gap:8px;">'
            + '<input id="mItIcon" class="input num" type="number" value="' + Number(d.icon_id || 0) + '" style="flex:1;">'
            + '<span id="mItIconPrev"></span>'
          + '</div>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItPart">Part (<code>part</code>)</label>'
          + '<input id="mItPart" class="input num" type="number" value="' + Number(d.part != null ? d.part : -1) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItLevel">Level (<code>level</code>)</label>'
          + '<input id="mItLevel" class="input num" type="number" value="' + Number(d.level || 0) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItPower">Yêu cầu sức mạnh (<code>power_require</code>)</label>'
          + '<input id="mItPower" class="input num" type="number" value="' + Number(d.power_require || 0) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItGold">Giá bán shop NPC Vàng (<code>gold</code>)</label>'
          + '<input id="mItGold" class="input num" type="number" value="' + Number(d.gold || 0) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItGem">Giá Ngọc (<code>gem</code>)</label>'
          + '<input id="mItGem" class="input num" type="number" value="' + Number(d.gem || 0) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItHead">Head (<code>head</code>)</label>'
          + '<input id="mItHead" class="input num" type="number" value="' + Number(d.head != null ? d.head : -1) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItBody">Body (<code>body</code>)</label>'
          + '<input id="mItBody" class="input num" type="number" value="' + Number(d.body != null ? d.body : -1) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mItLeg">Leg (<code>leg</code>)</label>'
          + '<input id="mItLeg" class="input num" type="number" value="' + Number(d.leg != null ? d.leg : -1) + '">'
        + '</div>'
        + '<div class="form-group" style="display:flex;align-items:flex-end;">'
          + '<label style="display:inline-flex;align-items:center;gap:7px;cursor:pointer;margin-bottom:8px;">'
            + '<input type="checkbox" id="mItUpToUp"' + (Number(d.is_up_to_up) === 1 ? ' checked' : '') + '> Xếp chồng (<code>is_up_to_up</code>)'
          + '</label>'
        + '</div>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mItCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mItSave">' + (isEdit ? 'Lưu Vật Phẩm' : 'Tạo Vật Phẩm') + '</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Vật Phẩm #' + d.id) : 'Tạo Vật Phẩm Mới', html, '760px');
    if (!body) return;

    function syncIconPrev() {
      var v = Number(body.querySelector('#mItIcon').value || 0);
      body.querySelector('#mItIconPrev').innerHTML = v > 0 ? iconHtml(v, 0, '') : '';
    }
    function syncDescLen() {
      var len = body.querySelector('#mItDesc').value.length;
      body.querySelector('#mItDescLen').textContent = '(' + len + '/75)';
    }
    syncIconPrev();
    syncDescLen();
    body.querySelector('#mItIcon').addEventListener('input', syncIconPrev);
    body.querySelector('#mItDesc').addEventListener('input', syncDescLen);

    body.querySelector('#mItCancel').addEventListener('click', closeModal);
    body.querySelector('#mItSave').addEventListener('click', async function () {
      var name = body.querySelector('#mItName').value.trim();
      if (!name) {
        toast('Tên vật phẩm không được để trống.', 'err');
        return;
      }
      var idRaw = body.querySelector('#mItId').value.trim();
      var payload = {
        is_edit: isEdit,
        TYPE: Number(body.querySelector('#mItType').value || 0),
        gender: Number(body.querySelector('#mItGender').value || 3),
        NAME: name,
        description: body.querySelector('#mItDesc').value.trim(),
        icon_id: Number(body.querySelector('#mItIcon').value || 0),
        part: Number(body.querySelector('#mItPart').value),
        level: Number(body.querySelector('#mItLevel').value || 0),
        power_require: Number(body.querySelector('#mItPower').value || 0),
        gold: Number(body.querySelector('#mItGold').value || 0),
        gem: Number(body.querySelector('#mItGem').value || 0),
        head: Number(body.querySelector('#mItHead').value),
        body: Number(body.querySelector('#mItBody').value),
        leg: Number(body.querySelector('#mItLeg').value),
        is_up_to_up: body.querySelector('#mItUpToUp').checked ? 1 : 0
      };
      if (idRaw !== '') payload.id = Number(idRaw);

      var btn = this;
      btn.disabled = true;
      var res = await apiPost('item_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu vật phẩm!' : 'Lỗi lưu vật phẩm'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadItemsList();
      }
    });
  }

  function openItemBatchModal() {
    var nextId = itemState.items.next_id || 2000;
    var genderOpts = PLANETS.map(function (p) {
      return '<option value="' + p.id + '"' + (p.id === 3 ? ' selected' : '') + '>' + esc(p.label) + ' (' + p.id + ')</option>';
    }).join('');

    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group">'
          + '<label for="mBatchStartId">ID bắt đầu (<code>start_id</code>)</label>'
          + '<input id="mBatchStartId" class="input num" type="number" value="' + Number(nextId) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mBatchCount">Số lượng tạo (<code>count</code>, 1..100)</label>'
          + '<input id="mBatchCount" class="input num" type="number" min="1" max="100" value="5">'
        + '</div>'
        + '<div class="form-group" style="grid-column:1/-1;">'
          + '<label for="mBatchPrefix">Tiền tố tên vật phẩm (<code>name_prefix</code>)</label>'
          + '<input id="mBatchPrefix" class="input" value="Vật phẩm mới" placeholder="VD: Cải trang VIP">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mBatchType">Loại (<code>TYPE</code>)</label>'
          + '<input id="mBatchType" class="input num" type="number" list="mBatchTypeHints" value="5">'
          + '<datalist id="mBatchTypeHints">' + ITEM_TYPES.map(function (t) { return '<option value="' + t.id + '">' + esc(t.label) + '</option>'; }).join('') + '</datalist>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mBatchGender">Hành tinh (<code>gender</code>)</label>'
          + '<select id="mBatchGender" class="select">' + genderOpts + '</select>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mBatchIcon">Icon ID bắt đầu (<code>icon_start</code>)</label>'
          + '<input id="mBatchIcon" class="input num" type="number" value="0">'
          + '<label style="display:inline-flex;align-items:center;gap:6px;margin-top:6px;font-weight:500;cursor:pointer;">'
            + '<input type="checkbox" id="mBatchIncIcon" checked> Tự động tăng Icon ID (+1 mỗi item)'
          + '</label>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mBatchPart">Part bắt đầu (<code>part_start</code>)</label>'
          + '<input id="mBatchPart" class="input num" type="number" value="-1">'
          + '<label style="display:inline-flex;align-items:center;gap:6px;margin-top:6px;font-weight:500;cursor:pointer;">'
            + '<input type="checkbox" id="mBatchIncPart"> Tự động tăng Part (+1 mỗi item)'
          + '</label>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mBatchLevel">Level</label>'
          + '<input id="mBatchLevel" class="input num" type="number" value="0">'
        + '</div>'
        + '<div class="form-group" style="display:flex;align-items:flex-end;">'
          + '<label style="display:inline-flex;align-items:center;gap:6px;margin-bottom:8px;cursor:pointer;">'
            + '<input type="checkbox" id="mBatchUpToUp"> Xếp chồng (<code>is_up_to_up</code>)'
          + '</label>'
        + '</div>'
        + '<div class="form-group" style="grid-column:1/-1;">'
          + '<label for="mBatchDesc">Mô tả chung (tối đa 75 ký tự)</label>'
          + '<input id="mBatchDesc" class="input" maxlength="75" value="" placeholder="Mô tả cho cả nhóm vật phẩm...">'
        + '</div>'
      + '</div>'
      + '<div id="mBatchPreview" style="margin-top:12px;padding:10px 12px;border-radius:var(--radius-sm);background:#0b1019;border:1px solid var(--border);font-size:12.5px;color:var(--ink-muted);"></div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mBatchCancel">Hủy</button>'
        + '<button type="button" class="btn btn-ok" id="mBatchRun">Tạo Hàng Loạt</button>'
      + '</div>';

    var body = openModal('Tạo Hàng Loạt Vật Phẩm (Batch Create)', html, '720px');
    if (!body) return;

    function updatePreview() {
      var sid = Number(body.querySelector('#mBatchStartId').value || 0);
      var cnt = Math.max(1, Math.min(100, Number(body.querySelector('#mBatchCount').value || 1)));
      var prefix = (body.querySelector('#mBatchPrefix').value || 'Item').trim();
      var ic = Number(body.querySelector('#mBatchIcon').value || 0);
      var incIc = body.querySelector('#mBatchIncIcon').checked;
      var pt = Number(body.querySelector('#mBatchPart').value);
      var incPt = body.querySelector('#mBatchIncPart').checked;
      var sample = [];
      for (var i = 0; i < Math.min(3, cnt); i++) {
        sample.push('#' + (sid + i) + ' "' + prefix + ' ' + (i + 1) + '" (icon=' + (incIc ? ic + i : ic) + ', part=' + (incPt ? pt + i : pt) + ')');
      }
      if (cnt > 3) sample.push('... đến #' + (sid + cnt - 1));
      body.querySelector('#mBatchPreview').innerHTML = '<strong>Xem trước (' + cnt + ' vật phẩm):</strong><br>' + sample.map(esc).join('<br>');
    }
    ['#mBatchStartId', '#mBatchCount', '#mBatchPrefix', '#mBatchIcon', '#mBatchIncIcon', '#mBatchPart', '#mBatchIncPart'].forEach(function (sel) {
      var el = body.querySelector(sel);
      el.addEventListener('input', updatePreview);
      el.addEventListener('change', updatePreview);
    });
    updatePreview();

    body.querySelector('#mBatchCancel').addEventListener('click', closeModal);
    body.querySelector('#mBatchRun').addEventListener('click', async function () {
      var cnt = Number(body.querySelector('#mBatchCount').value || 0);
      var prefix = body.querySelector('#mBatchPrefix').value.trim();
      if (!prefix || cnt < 1 || cnt > 100) {
        toast('Nhập tiền tố tên và số lượng từ 1 đến 100.', 'err');
        return;
      }
      var payload = {
        start_id: Number(body.querySelector('#mBatchStartId').value || 0),
        count: cnt,
        name_prefix: prefix,
        TYPE: Number(body.querySelector('#mBatchType').value || 0),
        gender: Number(body.querySelector('#mBatchGender').value || 3),
        icon_start: Number(body.querySelector('#mBatchIcon').value || 0),
        auto_inc_icon: body.querySelector('#mBatchIncIcon').checked,
        part_start: Number(body.querySelector('#mBatchPart').value),
        auto_inc_part: body.querySelector('#mBatchIncPart').checked,
        level: Number(body.querySelector('#mBatchLevel').value || 0),
        is_up_to_up: body.querySelector('#mBatchUpToUp').checked ? 1 : 0,
        description: body.querySelector('#mBatchDesc').value.trim()
      };
      var btn = this;
      btn.disabled = true;
      var res = await apiPost('item_batch_create', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? ('Đã tạo ' + res.created + ' vật phẩm!') : 'Lỗi tạo hàng loạt'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadItemsList();
      }
    });
  }

  // --- Sub-tab 2: part ---
  async function loadPartsList() {
    var st = itemState.parts;
    var tb = document.getElementById('partsTableBody');
    var params = { q: st.q, page: st.page, per_page: st.per_page };
    if (st.type !== '') params.type = st.type;

    var data = await apiGet('parts_list', params);
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách Part', 'err');
      return;
    }
    st.rows = Array.isArray(data.rows) ? data.rows : [];
    st.total = Number(data.total || 0);
    st.next_id = Number(data.next_id || 0);
    st.page = Number(data.page || 1);

    if (!st.rows.length) {
      tb.innerHTML = '<tr><td colspan="5" class="empty-row">Không có Part nào khớp bộ lọc.</td></tr>';
    } else {
      tb.innerHTML = st.rows.map(function (p) {
        var raw = String(p.DATA || '');
        var preview = raw.length > 140 ? (raw.slice(0, 140) + '...') : raw;
        return '<tr>'
          + '<td>' + partIconHtml(p.id, '') + '</td>'
          + '<td class="num"><strong>#' + p.id + '</strong></td>'
          + '<td><span class="badge badge-info">' + esc(PART_TYPES[Number(p.TYPE)] || ('Type ' + p.TYPE)) + '</span></td>'
          + '<td><code style="font-size:11.5px;color:#cbd5e1;word-break:break-all;">' + esc(preview) + '</code>'
            + ' <span style="font-size:11px;color:var(--ink-muted);">(' + raw.length + ' ký tự)</span></td>'
          + '<td><div class="toolbar">'
            + '<button type="button" class="btn btn-sm btn-primary" data-part-edit="' + p.id + '">Sửa</button>'
            + '<button type="button" class="btn btn-sm btn-danger" data-part-del="' + p.id + '">Xóa</button>'
          + '</div></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-part-edit]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var id = Number(btn.dataset.partEdit);
          var row = st.rows.find(function (x) { return Number(x.id) === id; });
          if (row) openPartModal(row);
        });
      });
      tb.querySelectorAll('[data-part-del]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.partDel);
          if (!confirm('Xóa Part #' + id + '?')) return;
          btn.disabled = true;
          var res = await apiPost('part_delete', { id: id });
          btn.disabled = false;
          toast(res.message || (res.ok ? 'Đã xóa Part!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
          if (res.ok) loadPartsList();
        });
      });
    }

    renderPagerBar(document.getElementById('partsPagerBar'), st.page, st.per_page, st.total, function (next) {
      st.page = next;
      loadPartsList();
    });
  }

  function openPartModal(p) {
    var isEdit = Boolean(p);
    var initData = isEdit ? (prettyJsonOrNull(p.DATA) || String(p.DATA || '[]')) : '[\n  [0, 0, 0],\n  [0, 0, 0]\n]';
    var typeOpts = [0, 1, 2, 3].map(function (k) {
      var sel = Number(isEdit ? p.TYPE : 0) === k ? ' selected' : '';
      return '<option value="' + k + '"' + sel + '>' + esc(PART_TYPES[k]) + '</option>';
    }).join('');

    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group">'
          + '<label for="mPartId">Part ID</label>'
          + '<input id="mPartId" class="input num" type="number" value="' + (isEdit ? Number(p.id) : Number(itemState.parts.next_id || 0)) + '"' + (isEdit ? ' readonly style="opacity:0.75;"' : '') + '>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mPartType">Loại Part (<code>TYPE</code>)</label>'
          + '<select id="mPartType" class="select">' + typeOpts + '</select>'
        + '</div>'
      + '</div>'
      + '<div class="form-group" style="margin-top:12px;">'
        + '<div class="toolbar" style="justify-content:space-between;margin-bottom:6px;">'
          + '<label for="mPartData" style="margin:0;">Dữ liệu JSON (<code>DATA</code>)</label>'
          + '<button type="button" class="btn btn-sm" id="mPartFmtJson">Kiểm tra &amp; Format JSON</button>'
        + '</div>'
        + '<textarea id="mPartData" class="code-editor" spellcheck="false">' + esc(initData) + '</textarea>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mPartCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mPartSave">' + (isEdit ? 'Lưu Part' : 'Tạo Part') + '</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Part #' + p.id) : 'Tạo Part Ngoại Trang Mới', html, '680px');
    if (!body) return;

    body.querySelector('#mPartFmtJson').addEventListener('click', function () {
      var ta = body.querySelector('#mPartData');
      var pretty = prettyJsonOrNull(ta.value);
      if (pretty === null) toast('JSON không hợp lệ! Kiểm tra lại dấu ngoặc và dấu phẩy.', 'err');
      else { ta.value = pretty; toast('JSON hợp lệ!', 'ok'); }
    });
    body.querySelector('#mPartCancel').addEventListener('click', closeModal);
    body.querySelector('#mPartSave').addEventListener('click', async function () {
      var compact = compactJsonOrNull(body.querySelector('#mPartData').value);
      if (compact === null) {
        toast('Trường DATA phải là JSON hợp lệ!', 'err');
        return;
      }
      var idRaw = body.querySelector('#mPartId').value.trim();
      var payload = {
        is_edit: isEdit,
        TYPE: Number(body.querySelector('#mPartType').value || 0),
        DATA: compact
      };
      if (idRaw !== '') payload.id = Number(idRaw);

      var btn = this;
      btn.disabled = true;
      var res = await apiPost('part_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Part!' : 'Lỗi lưu Part'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadPartsList();
      }
    });
  }

  // --- Sub-tab 3: head_avatar ---
  async function loadHeadsList() {
    var st = itemState.heads;
    var tb = document.getElementById('headsTableBody');
    var data = await apiGet('heads_list', { q: st.q, page: st.page, per_page: st.per_page });
    if (!data.ok) {
      toast(data.message || 'Lỗi tải Head Avatar', 'err');
      return;
    }
    st.rows = Array.isArray(data.rows) ? data.rows : [];
    st.total = Number(data.total || 0);
    st.page = Number(data.page || 1);

    if (!st.rows.length) {
      tb.innerHTML = '<tr><td colspan="4" class="empty-row">Không có Head Avatar nào khớp bộ lọc.</td></tr>';
    } else {
      tb.innerHTML = st.rows.map(function (h) {
        return '<tr>'
          + '<td>' + iconHtml(h.avatar_id, 0, '') + '</td>'
          + '<td class="num"><strong>head_id #' + h.head_id + '</strong></td>'
          + '<td class="num">avatar_id <strong>' + h.avatar_id + '</strong></td>'
          + '<td><div class="toolbar">'
            + '<button type="button" class="btn btn-sm btn-primary" data-head-edit="' + h.head_id + '">Sửa</button>'
            + '<button type="button" class="btn btn-sm btn-danger" data-head-del="' + h.head_id + '">Xóa</button>'
          + '</div></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-head-edit]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var hid = Number(btn.dataset.headEdit);
          var row = st.rows.find(function (x) { return Number(x.head_id) === hid; });
          if (row) openHeadModal(row);
        });
      });
      tb.querySelectorAll('[data-head-del]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var hid = Number(btn.dataset.headDel);
          if (!confirm('Xóa Head Avatar #' + hid + '?')) return;
          btn.disabled = true;
          var res = await apiPost('head_delete', { head_id: hid });
          btn.disabled = false;
          toast(res.message || (res.ok ? 'Đã xóa Head Avatar!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
          if (res.ok) loadHeadsList();
        });
      });
    }

    renderPagerBar(document.getElementById('headsPagerBar'), st.page, st.per_page, st.total, function (next) {
      st.page = next;
      loadHeadsList();
    });
  }

  function openHeadModal(h) {
    var isEdit = Boolean(h);
    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group">'
          + '<label for="mHeadId">Head ID (<code>head_id</code>)</label>'
          + '<input id="mHeadId" class="input num" type="number" value="' + (isEdit ? Number(h.head_id) : '') + '"' + (isEdit ? ' readonly style="opacity:0.75;"' : '') + ' placeholder="VD: 500">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mAvatarId">Avatar Icon ID (<code>avatar_id</code>)</label>'
          + '<div style="display:flex;align-items:center;gap:10px;">'
            + '<input id="mAvatarId" class="input num" type="number" value="' + (isEdit ? Number(h.avatar_id) : '') + '" style="flex:1;" placeholder="VD: 500">'
            + '<span id="mHeadIconPrev"></span>'
          + '</div>'
        + '</div>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mHeadCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mHeadSave">Lưu Head Avatar</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Head Avatar #' + h.head_id) : 'Thêm Head Avatar Mới', html, '520px');
    if (!body) return;

    function syncPrev() {
      var v = Number(body.querySelector('#mAvatarId').value || 0);
      body.querySelector('#mHeadIconPrev').innerHTML = v > 0 ? iconHtml(v, 0, '') : '';
    }
    syncPrev();
    body.querySelector('#mAvatarId').addEventListener('input', syncPrev);
    body.querySelector('#mHeadCancel').addEventListener('click', closeModal);
    body.querySelector('#mHeadSave').addEventListener('click', async function () {
      var hidRaw = body.querySelector('#mHeadId').value.trim();
      var aidRaw = body.querySelector('#mAvatarId').value.trim();
      if (hidRaw === '' || aidRaw === '') {
        toast('Vui lòng nhập đầy đủ head_id và avatar_id.', 'err');
        return;
      }
      var btn = this;
      btn.disabled = true;
      var res = await apiPost('head_save', { head_id: Number(hidRaw), avatar_id: Number(aidRaw) });
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Head Avatar!' : 'Lỗi lưu'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadHeadsList();
      }
    });
  }

  // --- Sub-tab 4: array_head_2_frames ---
  async function loadHeadFramesList() {
    var st = itemState.frames;
    var tb = document.getElementById('framesTableBody');
    var data = await apiGet('head_frames_list', { q: st.q });
    if (!data.ok) {
      toast(data.message || 'Lỗi tải Head 2 Frames', 'err');
      return;
    }
    st.rows = Array.isArray(data.rows) ? data.rows : [];
    st.total = Number(data.total || st.rows.length);
    st.next_id = Number(data.next_id || 0);

    if (!st.rows.length) {
      tb.innerHTML = '<tr><td colspan="4" class="empty-row">Chưa có cấu hình Head 2 Frames nào.</td></tr>';
      return;
    }

    tb.innerHTML = st.rows.map(function (f) {
      var frames = [];
      try {
        var parsed = JSON.parse(String(f.data || '[]'));
        if (Array.isArray(parsed)) frames = parsed.slice(0, 4);
      } catch (e) {}
      var previewHtml = frames.length
        ? '<div class="icon-pair">' + frames.map(function (hid) { return headIconHtml(hid, 'item-icon-sm'); }).join('') + '</div>'
        : '<span style="color:var(--ink-muted);font-size:11.5px;">—</span>';
      return '<tr>'
        + '<td>' + previewHtml + '</td>'
        + '<td class="num"><strong>#' + f.id + '</strong></td>'
        + '<td><code style="font-size:12px;color:#cbd5e1;word-break:break-all;">' + esc(f.data || '') + '</code></td>'
        + '<td><div class="toolbar">'
          + '<button type="button" class="btn btn-sm btn-primary" data-fr-edit="' + f.id + '">Sửa</button>'
          + '<button type="button" class="btn btn-sm btn-danger" data-fr-del="' + f.id + '">Xóa</button>'
        + '</div></td>'
        + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-fr-edit]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var id = Number(btn.dataset.frEdit);
        var row = st.rows.find(function (x) { return Number(x.id) === id; });
        if (row) openHeadFrameModal(row);
      });
    });
    tb.querySelectorAll('[data-fr-del]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var id = Number(btn.dataset.frDel);
        if (!confirm('Xóa Head 2 Frames #' + id + '?')) return;
        btn.disabled = true;
        var res = await apiPost('head_frame_delete', { id: id });
        btn.disabled = false;
        toast(res.message || (res.ok ? 'Đã xóa!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
        if (res.ok) loadHeadFramesList();
      });
    });
  }

  function openHeadFrameModal(f) {
    var isEdit = Boolean(f);
    var initData = isEdit ? (prettyJsonOrNull(f.data) || String(f.data || '[]')) : '[1000, 1001]';

    var html = ''
      + '<div class="form-group" style="margin-bottom:12px;">'
        + '<label for="mFrId">ID (<code>id</code>)</label>'
        + '<input id="mFrId" class="input num" type="number" value="' + (isEdit ? Number(f.id) : Number(itemState.frames.next_id || 0)) + '"' + (isEdit ? ' readonly style="opacity:0.75;"' : '') + '>'
      + '</div>'
      + '<div class="form-group">'
        + '<div class="toolbar" style="justify-content:space-between;margin-bottom:6px;">'
          + '<label for="mFrData" style="margin:0;">Mảng Head IDs JSON (<code>data</code>)</label>'
          + '<button type="button" class="btn btn-sm" id="mFrFmt">Kiểm tra JSON</button>'
        + '</div>'
        + '<textarea id="mFrData" class="code-editor" spellcheck="false">' + esc(initData) + '</textarea>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mFrCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mFrSave">Lưu Head 2 Frames</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Head 2 Frames #' + f.id) : 'Thêm Head 2 Frames Mới', html, '560px');
    if (!body) return;

    body.querySelector('#mFrFmt').addEventListener('click', function () {
      var ta = body.querySelector('#mFrData');
      var pretty = prettyJsonOrNull(ta.value);
      if (pretty === null) toast('JSON không hợp lệ!', 'err');
      else { ta.value = pretty; toast('JSON hợp lệ!', 'ok'); }
    });
    body.querySelector('#mFrCancel').addEventListener('click', closeModal);
    body.querySelector('#mFrSave').addEventListener('click', async function () {
      var compact = compactJsonOrNull(body.querySelector('#mFrData').value);
      if (compact === null) {
        toast('Trường data phải là JSON hợp lệ!', 'err');
        return;
      }
      var idRaw = body.querySelector('#mFrId').value.trim();
      var payload = { data: compact };
      if (idRaw !== '') payload.id = Number(idRaw);

      var btn = this;
      btn.disabled = true;
      var res = await apiPost('head_frame_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu Head 2 Frames!' : 'Lỗi lưu'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadHeadFramesList();
      }
    });
  }

  /* =========================================================================
   * MODULE 15 — THẺ SƯU TẦM RADAR (#view-radars)
   * ========================================================================= */

  var radarState = {
    mounted: false,
    q: '',
    page: 1,
    per_page: 30,
    total: 0,
    next_id: 0,
    rows: []
  };

  function ensureRadarsView() {
    var root = document.getElementById('view-radars');
    if (!root || radarState.mounted) return;
    radarState.mounted = true;

    root.innerHTML = ''
      + '<div class="card">'
        + '<div class="card-head">'
          + '<h2>Thẻ Sưu Tầm Radar (radar)</h2>'
          + '<div class="toolbar">'
            + '<input id="radarSearch" class="input" style="width:240px;max-width:100%;box-sizing:border-box;" placeholder="Tìm tên thẻ, thông tin hoặc ID...">'
            + '<button type="button" id="btnRadarCreate" class="btn btn-primary">+ Tạo Thẻ Radar</button>'
            + '<button type="button" id="btnRadarReload" class="btn">Tải lại</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th style="width:54px;">Icon</th>'
              + '<th style="width:68px;">ID</th>'
              + '<th>Tên Thẻ / Quái &amp; Item</th>'
              + '<th>Cấp bậc</th>'
              + '<th>Aura / Max</th>'
              + '<th>Chỉ số Option</th>'
              + '<th style="width:130px;">Thao tác</th>'
            + '</tr></thead>'
            + '<tbody id="radarsTableBody"><tr><td colspan="7" class="empty-row">Đang tải danh sách Radar...</td></tr></tbody>'
          + '</table>'
        + '</div>'
        + '<div id="radarsPagerBar" class="pager-bar"></div>'
      + '</div>';

    document.getElementById('radarSearch').addEventListener('input', debounce(function (e) {
      radarState.q = (e.target.value || '').trim();
      radarState.page = 1;
      loadRadars();
    }, 200));

    document.getElementById('btnRadarReload').addEventListener('click', loadRadars);
    document.getElementById('btnRadarCreate').addEventListener('click', function () {
      openRadarModal(null);
    });
  }

  async function loadRadars() {
    ensureRadarsView();
    var tb = document.getElementById('radarsTableBody');
    var data = await apiGet('radars_list', { q: radarState.q, page: radarState.page, per_page: radarState.per_page });
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách Radar', 'err');
      return;
    }
    radarState.rows = Array.isArray(data.rows) ? data.rows : [];
    radarState.total = Number(data.total || 0);
    radarState.next_id = Number(data.next_id || 0);
    radarState.page = Number(data.page || 1);

    if (!radarState.rows.length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Không có thẻ Radar nào khớp bộ lọc.</td></tr>';
    } else {
      tb.innerHTML = radarState.rows.map(function (r) {
        var iconId = Number(r.iconId != null ? r.iconId : (r.icon_id || 0));
        var subMeta = [];
        if (r.mob_name) subMeta.push('Quái: ' + r.mob_name + ' (#' + r.mob_id + ')');
        else if (Number(r.mob_id) >= 0) subMeta.push('Mob #' + r.mob_id);
        if (r.item_name) subMeta.push('Item: ' + r.item_name);

        return '<tr>'
          + '<td>' + iconHtml(iconId, r.id, '') + '</td>'
          + '<td class="num"><strong>#' + r.id + '</strong></td>'
          + '<td>'
            + '<div><strong>' + esc(r.name || ('Radar #' + r.id)) + '</strong></div>'
            + (subMeta.length ? '<div style="font-size:11.5px;color:var(--info);">' + esc(subMeta.join(' · ')) + '</div>' : '')
            + (r.info ? '<div style="font-size:11.5px;color:var(--ink-muted);max-width:300px;">' + esc(r.info) + '</div>' : '')
          + '</td>'
          + '<td>' + radarRankBadge(r.rank) + '<div class="num" style="font-size:11px;color:var(--ink-muted);margin-top:2px;">type ' + Number(r.type || 0) + '</div></td>'
          + '<td class="num" style="font-size:12px;">'
            + '<div>Aura: <strong>' + Number(r.aura_id != null ? r.aura_id : -1) + '</strong></div>'
            + '<div>Max: <strong>' + Number(r.max || 0) + '</strong> · Req: ' + Number(r.require != null ? r.require : -1) + ' (Lv' + Number(r.require_level || 0) + ')</div>'
          + '</td>'
          + '<td>' + renderOptionTags(r.options_parsed) + '</td>'
          + '<td><div class="toolbar">'
            + '<button type="button" class="btn btn-sm btn-primary" data-rd-edit="' + r.id + '">Sửa</button>'
            + '<button type="button" class="btn btn-sm btn-danger" data-rd-del="' + r.id + '">Xóa</button>'
          + '</div></td>'
          + '</tr>';
      }).join('');

      tb.querySelectorAll('[data-rd-edit]').forEach(function (btn) {
        btn.addEventListener('click', function () {
          var id = Number(btn.dataset.rdEdit);
          var row = radarState.rows.find(function (x) { return Number(x.id) === id; });
          if (row) openRadarModal(row);
        });
      });

      tb.querySelectorAll('[data-rd-del]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
          var id = Number(btn.dataset.rdDel);
          if (!confirm('Xóa thẻ sưu tầm Radar #' + id + '?')) return;
          btn.disabled = true;
          var res = await apiPost('radar_delete', { id: id });
          btn.disabled = false;
          toast(res.message || (res.ok ? 'Đã xóa thẻ Radar!' : 'Xóa thất bại'), res.ok ? 'ok' : 'err');
          if (res.ok) loadRadars();
        });
      });
    }

    renderPagerBar(document.getElementById('radarsPagerBar'), radarState.page, radarState.per_page, radarState.total, function (next) {
      radarState.page = next;
      loadRadars();
    });
  }

  function openRadarModal(rd) {
    var isEdit = Boolean(rd);
    var d = isEdit ? rd : {
      id: radarState.next_id || '',
      name: '',
      iconId: 0,
      rank: 0,
      max: 60,
      type: 0,
      mob_id: -1,
      aura_id: -1,
      require: -1,
      require_level: 0,
      info: '',
      body_parsed: { head: -1, body: -1, leg: -1, bag: -1 },
      options_parsed: []
    };
    var bp = d.body_parsed || { head: -1, body: -1, leg: -1, bag: -1 };
    var modalOpts = Array.isArray(d.options_parsed)
      ? d.options_parsed.map(function (o) {
          return {
            id: Number(o.id || 0),
            name: String(o.name || ('Option #' + o.id)),
            param: Number(o.param || 0),
            activeCard: Number(o.activeCard != null ? o.activeCard : 0)
          };
        })
      : [];
    var draftOpt = null;

    var rankOpts = [0, 1, 2, 3, 4, 5, 6].map(function (k) {
      var sel = Number(d.rank || 0) === k ? ' selected' : '';
      return '<option value="' + k + '"' + sel + '>' + esc(RADAR_RANKS[k].label) + '</option>';
    }).join('');

    var html = ''
      + '<div class="form-grid">'
        + '<div class="form-group">'
          + '<label for="mRdId">Radar ID</label>'
          + '<input id="mRdId" class="input num" type="number" value="' + esc(d.id) + '"' + (isEdit ? ' readonly style="opacity:0.75;"' : '') + '>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdName">Tên thẻ Radar (<code>name</code>)</label>'
          + '<input id="mRdName" class="input" value="' + esc(d.name || '') + '" placeholder="Tên thẻ sưu tầm...">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdIcon">Icon ID (<code>iconId</code>)</label>'
          + '<div style="display:flex;align-items:center;gap:8px;">'
            + '<input id="mRdIcon" class="input num" type="number" value="' + Number(d.iconId != null ? d.iconId : (d.icon_id || 0)) + '" style="flex:1;">'
            + '<span id="mRdIconPrev"></span>'
          + '</div>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdRank">Cấp bậc (<code>rank</code>)</label>'
          + '<select id="mRdRank" class="select">' + rankOpts + '</select>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdMax">Max cấp thẻ (<code>max</code>, 1..127)</label>'
          + '<input id="mRdMax" class="input num" type="number" min="1" max="127" value="' + Number(d.max || 60) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdType">Loại hiển thị (<code>type</code>)</label>'
          + '<select id="mRdType" class="select">'
            + '<option value="0"' + (Number(d.type || 0) === 0 ? ' selected' : '') + '>0 · Quái vật (Mob)</option>'
            + '<option value="1"' + (Number(d.type || 0) === 1 ? ' selected' : '') + '>1 · Nhân vật / Boss (Head-Body-Leg)</option>'
          + '</select>'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdMob">Mob ID (<code>mob_id</code>)</label>'
          + '<input id="mRdMob" class="input num" type="number" value="' + Number(d.mob_id != null ? d.mob_id : -1) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdAura">Aura ID (<code>aura_id</code>)</label>'
          + '<input id="mRdAura" class="input num" type="number" value="' + Number(d.aura_id != null ? d.aura_id : -1) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdReq">Yêu cầu thẻ (<code>require</code>)</label>'
          + '<input id="mRdReq" class="input num" type="number" value="' + Number(d.require != null ? d.require : -1) + '">'
        + '</div>'
        + '<div class="form-group">'
          + '<label for="mRdReqLv">Cấp yêu cầu (<code>require_level</code>)</label>'
          + '<input id="mRdReqLv" class="input num" type="number" value="' + Number(d.require_level || 0) + '">'
        + '</div>'
        + '<div class="form-group" style="grid-column:1/-1;">'
          + '<label for="mRdInfo">Thông tin thẻ (<code>info</code>)</label>'
          + '<textarea id="mRdInfo" class="input" rows="2" placeholder="Mô tả thẻ Radar...">' + esc(d.info || '') + '</textarea>'
        + '</div>'
      + '</div>'

      + '<div style="margin-top:12px;padding:12px;border-radius:var(--radius-sm);background:#0b1019;border:1px solid var(--border);">'
        + '<div style="font-size:12.5px;font-weight:700;margin-bottom:8px;">Ngoại hình thẻ (<code>body</code>: Head / Body / Leg / Bag · để -1 nếu không dùng)</div>'
        + '<div class="form-grid" style="grid-template-columns:repeat(auto-fit,minmax(min(100%,140px),1fr));gap:8px;">'
          + '<div class="form-group"><label for="mRdHead">Head</label><input id="mRdHead" class="input num" type="number" value="' + Number(bp.head != null ? bp.head : -1) + '"></div>'
          + '<div class="form-group"><label for="mRdBody">Body</label><input id="mRdBody" class="input num" type="number" value="' + Number(bp.body != null ? bp.body : -1) + '"></div>'
          + '<div class="form-group"><label for="mRdLeg">Leg</label><input id="mRdLeg" class="input num" type="number" value="' + Number(bp.leg != null ? bp.leg : -1) + '"></div>'
          + '<div class="form-group"><label for="mRdBag">Bag</label><input id="mRdBag" class="input num" type="number" value="' + Number(bp.bag != null ? bp.bag : -1) + '"></div>'
        + '</div>'
      + '</div>'

      + '<div style="margin-top:14px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<label style="display:block;font-weight:700;margin-bottom:8px;">Chỉ số Option của thẻ Radar (<code>options</code>)</label>'
        + '<div class="opt-composer-grid">'
          + '<div class="form-group picker">'
            + '<label for="mRdOptSearch">Cột 1: Chọn chỉ số (Option)</label>'
            + '<input id="mRdOptSearch" class="input" placeholder="Gõ tên hoặc ID option (vd: 50, sức đánh, HP)..." autocomplete="off">'
            + '<div id="mRdOptList" class="picker-list"></div>'
          + '</div>'
          + '<div class="form-group">'
            + '<label for="mRdOptParam">Cột 2: Param (<code>#</code>) &amp; Cấp kích hoạt (<code>activeCard</code>)</label>'
            + '<div class="toolbar">'
              + '<input id="mRdOptParam" class="input num" type="number" value="0" style="flex:1;min-width:80px;" placeholder="Param">'
              + '<input id="mRdOptActive" class="input num" type="number" min="0" value="0" style="width:76px;" title="Cấp thẻ kích hoạt (activeCard)" placeholder="Lv kích">'
              + '<button type="button" id="mRdOptAdd" class="btn btn-ok">+ Thêm</button>'
            + '</div>'
          + '</div>'
        + '</div>'
        + '<div id="mRdOptPreview" class="opt-draft-preview" style="display:none;"></div>'
        + '<div id="mRdOptRows" class="opt-list"></div>'
      + '</div>'

      + '<div class="toolbar" style="justify-content:flex-end;margin-top:16px;padding-top:12px;border-top:1px solid var(--border);">'
        + '<button type="button" class="btn" id="mRdCancel">Hủy</button>'
        + '<button type="button" class="btn btn-primary" id="mRdSave">' + (isEdit ? 'Lưu Thẻ Radar' : 'Tạo Thẻ Radar') + '</button>'
      + '</div>';

    var body = openModal(isEdit ? ('Sửa Thẻ Radar #' + d.id) : 'Tạo Thẻ Radar Mới', html, '840px');
    if (!body) return;

    function syncIconPrev() {
      var v = Number(body.querySelector('#mRdIcon').value || 0);
      body.querySelector('#mRdIconPrev').innerHTML = v > 0 ? iconHtml(v, 0, '') : '';
    }
    syncIconPrev();
    body.querySelector('#mRdIcon').addEventListener('input', syncIconPrev);

    function injectActiveCardControls() {
      var rowsBox = document.getElementById('mRdOptRows');
      if (!rowsBox) return;
      rowsBox.querySelectorAll('.opt-row').forEach(function (rowEl) {
        var idx = Number(rowEl.dataset.optRow);
        if (isNaN(idx) || !modalOpts[idx]) return;
        if (rowEl.querySelector('[data-rd-active]')) return;
        var infoEl = rowEl.querySelector('.opt-row-info');
        if (!infoEl) return;
        var wrap = document.createElement('div');
        wrap.style.cssText = 'display:inline-flex;align-items:center;gap:6px;margin-top:4px;font-size:11.5px;color:var(--ink-muted);';
        wrap.innerHTML = '<span>Cấp kích hoạt (activeCard):</span>'
          + '<input type="number" min="0" class="input num" data-rd-active="' + idx + '" value="' + Number(modalOpts[idx].activeCard || 0) + '" style="width:68px;padding:3px 6px;font-size:12px;">';
        infoEl.appendChild(wrap);
        wrap.querySelector('[data-rd-active]').addEventListener('input', function () {
          modalOpts[idx].activeCard = Math.max(0, Number(this.value || 0));
        });
      });
    }

    function redrawRadarOpts() {
      CORE.renderOptionTable('mRdOptRows', modalOpts, injectActiveCardControls);
    }

    var optComposer = CORE.createOptionComposer({
      searchId: 'mRdOptSearch',
      listId: 'mRdOptList',
      paramId: 'mRdOptParam',
      addBtnId: 'mRdOptAdd',
      previewId: 'mRdOptPreview',
      getDraft: function () { return draftOpt; },
      setDraft: function (dr) { draftOpt = dr; },
      onAdd: function (opt) {
        var acEl = document.getElementById('mRdOptActive');
        opt.activeCard = Math.max(0, Number(acEl ? acEl.value : 0));
        modalOpts.push(opt);
        if (acEl) acEl.value = '0';
        redrawRadarOpts();
      }
    });
    redrawRadarOpts();

    body.querySelector('#mRdCancel').addEventListener('click', closeModal);
    body.querySelector('#mRdSave').addEventListener('click', async function () {
      await optComposer.commitPendingIfAny();
      var name = body.querySelector('#mRdName').value.trim();
      if (!name) {
        toast('Tên thẻ Radar không được để trống.', 'err');
        return;
      }
      var idRaw = body.querySelector('#mRdId').value.trim();
      var payload = {
        is_edit: isEdit,
        name: name,
        iconId: Number(body.querySelector('#mRdIcon').value || 0),
        rank: Number(body.querySelector('#mRdRank').value || 0),
        max: Math.max(1, Math.min(127, Number(body.querySelector('#mRdMax').value || 60))),
        type: Number(body.querySelector('#mRdType').value || 0),
        mob_id: Number(body.querySelector('#mRdMob').value),
        aura_id: Number(body.querySelector('#mRdAura').value),
        require: Number(body.querySelector('#mRdReq').value),
        require_level: Number(body.querySelector('#mRdReqLv').value || 0),
        info: body.querySelector('#mRdInfo').value.trim(),
        body_parsed: {
          head: Number(body.querySelector('#mRdHead').value),
          body: Number(body.querySelector('#mRdBody').value),
          leg: Number(body.querySelector('#mRdLeg').value),
          bag: Number(body.querySelector('#mRdBag').value)
        },
        options_parsed: modalOpts.map(function (o) {
          return {
            id: Number(o.id),
            param: Number(o.param || 0),
            activeCard: Math.max(0, Number(o.activeCard || 0))
          };
        })
      };
      if (idRaw !== '') payload.id = Number(idRaw);

      var btn = this;
      btn.disabled = true;
      var res = await apiPost('radar_save', payload);
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã lưu thẻ Radar!' : 'Lỗi lưu thẻ Radar'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadRadars();
      }
    });
  }

  /* =========================================================================
   * MODULE 13B — VỊ TRÍ NPC & CHỈNH NÓNG TỌA ĐỘ (#view-npcs)
   * ========================================================================= */

  var npcLiveState = {
    mounted: false,
    q: '',
    map_id: '',
    only_warnings: false,
    rows: [],
    maps_lookup: []
  };

  function ensureNpcsLiveView() {
    var root = document.getElementById('view-npcs');
    if (!root || npcLiveState.mounted) return;
    npcLiveState.mounted = true;

    root.innerHTML = ''
      + '<div class="card">'
        + '<div class="card-head">'
          + '<div class="toolbar" style="gap:10px;flex-wrap:wrap;">'
            + '<h2>Danh Sách Vị Trí NPC &amp; Chỉnh Nóng</h2>'
            + '<span id="npcLiveSourceBadge" class="badge badge-muted">Đang tải...</span>'
            + '<span id="npcLiveWarnBadge" class="badge badge-muted">0 cảnh báo</span>'
          + '</div>'
          + '<div class="toolbar" style="flex-wrap:wrap;">'
            + '<input id="npcLiveSearch" class="input" style="width:210px;" placeholder="Tìm tên/ID NPC hoặc Map...">'
            + '<select id="npcLiveMapFilter" class="select" style="width:190px;"><option value="">Tất cả Map</option></select>'
            + '<label style="display:inline-flex;align-items:center;gap:6px;font-size:12.5px;cursor:pointer;white-space:nowrap;">'
              + '<input type="checkbox" id="npcLiveOnlyWarn"> Chỉ hiện cảnh báo'
            + '</label>'
            + '<button type="button" id="btnNpcLiveReload" class="btn">Tải lại</button>'
          + '</div>'
        + '</div>'
        + '<div class="table-wrap">'
          + '<table class="table">'
            + '<thead><tr>'
              + '<th>Map (kích thước · người)</th>'
              + '<th>NPC</th>'
              + '<th>Trạng thái vị trí</th>'
              + '<th style="width:92px;">Map đích</th>'
              + '<th style="width:92px;">Tọa độ X</th>'
              + '<th style="width:105px;">Tọa độ Y</th>'
              + '<th style="width:175px;">Chỉnh Nóng</th>'
            + '</tr></thead>'
            + '<tbody id="npcLiveTableBody">'
              + '<tr><td colspan="7" class="empty-row">Đang tải vị trí NPC...</td></tr>'
            + '</tbody>'
          + '</table>'
        + '</div>'
      + '</div>';

    document.getElementById('npcLiveSearch').addEventListener('input', debounce(function (e) {
      npcLiveState.q = (e.target.value || '').trim();
      loadNpcsLive();
    }, 220));

    document.getElementById('npcLiveMapFilter').addEventListener('change', function (e) {
      npcLiveState.map_id = e.target.value;
      loadNpcsLive();
    });

    document.getElementById('npcLiveOnlyWarn').addEventListener('change', function (e) {
      npcLiveState.only_warnings = Boolean(e.target.checked);
      loadNpcsLive();
    });

    document.getElementById('btnNpcLiveReload').addEventListener('click', loadNpcsLive);
  }

  async function loadNpcsLive() {
    ensureNpcsLiveView();
    var tb = document.getElementById('npcLiveTableBody');
    var params = { q: npcLiveState.q };
    if (npcLiveState.map_id !== '') params.map_id = npcLiveState.map_id;
    if (npcLiveState.only_warnings) params.only_warnings = 1;

    var data = await apiGet('npcs_live_list', params);
    if (!data.ok) {
      toast(data.message || 'Lỗi tải danh sách NPC', 'err');
      if (tb) tb.innerHTML = '<tr><td colspan="7" class="empty-row">Lỗi tải dữ liệu vị trí NPC.</td></tr>';
      return;
    }

    npcLiveState.rows = Array.isArray(data.rows) ? data.rows : [];
    var srcBadge = document.getElementById('npcLiveSourceBadge');
    if (srcBadge) {
      if (data.bridge_online) {
        srcBadge.className = 'badge badge-ok';
        srcBadge.textContent = 'LIVE RAM BRIDGE (' + Number(data.total || npcLiveState.rows.length) + ' NPC)';
      } else {
        srcBadge.className = 'badge badge-warn';
        srcBadge.textContent = 'DB FALLBACK (' + Number(data.total || npcLiveState.rows.length) + ' NPC)';
      }
    }

    var warnBadge = document.getElementById('npcLiveWarnBadge');
    var wCount = Number(data.warning_count || 0);
    if (warnBadge) {
      warnBadge.className = wCount > 0 ? 'badge badge-err' : 'badge badge-ok';
      warnBadge.textContent = wCount > 0 ? (wCount + ' cảnh báo') : '0 cảnh báo';
    }

    var mapSel = document.getElementById('npcLiveMapFilter');
    if (mapSel && Array.isArray(data.maps_lookup) && data.maps_lookup.length && mapSel.options.length <= 1) {
      npcLiveState.maps_lookup = data.maps_lookup;
      var cur = npcLiveState.map_id;
      mapSel.innerHTML = '<option value="">Tất cả Map (' + data.maps_lookup.length + ')</option>'
        + data.maps_lookup.map(function (m) {
          return '<option value="' + m.id + '"' + (String(m.id) === String(cur) ? ' selected' : '') + '>#' + m.id + ' ' + esc(m.name || '') + '</option>';
        }).join('');
    }

    if (!npcLiveState.rows.length) {
      tb.innerHTML = '<tr><td colspan="7" class="empty-row">Không có NPC nào khớp bộ lọc.</td></tr>';
      return;
    }

    tb.innerHTML = npcLiveState.rows.map(function (r, idx) {
      var stBadge = '<span class="badge badge-ok">An toàn</span>';
      if (r.warning === 'BLOCKING_WAYPOINT') {
        stBadge = '<span class="badge badge-err">Chắn cổng ' + esc(r.nearest_wp_name || '') + ' (dx=' + Number(r.nearest_wp_dx) + ')</span>';
      } else if (r.warning === 'FLOATING') {
        stBadge = '<span class="badge badge-warn">Lơ lửng (đất y=' + Number(r.ground_y) + ')</span>';
      } else if (Number(r.nearest_wp_dx) >= 0) {
        stBadge += ' <span style="font-size:11px;color:var(--ink-muted);">cách ' + esc(r.nearest_wp_name || 'cổng') + ' ' + Number(r.nearest_wp_dx) + 'px</span>';
      }

      var typeBadge = r.is_event
        ? '<span class="badge badge-warn" style="font-size:10px;">Sự kiện</span>'
        : '<span class="badge badge-muted" style="font-size:10px;">Cố định</span>';
      var visBadge = r.visible_now
        ? '<span class="badge badge-ok" style="font-size:10px;">Đang hiện</span>'
        : '<span class="badge badge-muted" style="font-size:10px;">Đang ẩn</span>';
      var sizeHint = (Number(r.pxw) > 0) ? (Number(r.pxw) + '×' + Number(r.pxh) + 'px · ' + Number(r.players_in_map || 0) + ' người') : 'DB mode';

      return '<tr data-npc-row="' + idx + '">'
        + '<td><strong>#' + Number(r.map_id) + ' ' + esc(r.map_name || '') + '</strong><div style="font-size:11px;color:var(--ink-muted);">' + esc(sizeHint) + '</div></td>'
        + '<td><strong>#' + Number(r.temp_id) + ' ' + esc(r.npc_name || '') + '</strong><div style="margin-top:2px;display:flex;gap:4px;flex-wrap:wrap;">' + typeBadge + visBadge + '</div></td>'
        + '<td>' + stBadge + '</td>'
        + '<td><input type="number" min="0" class="input num" data-nl-map="' + idx + '" value="' + Number(r.map_id) + '" style="padding:5px 6px;width:78px;"></td>'
        + '<td><input type="number" min="0" class="input num" data-nl-x="' + idx + '" value="' + Number(r.cx) + '" style="padding:5px 6px;width:78px;"></td>'
        + '<td><input type="number" min="0" class="input num" data-nl-y="' + idx + '" value="' + Number(r.cy) + '" style="padding:5px 6px;width:78px;"><div style="font-size:10.5px;color:var(--ink-muted);">đất: ' + Number(r.ground_y) + '</div></td>'
        + '<td><div style="display:flex;gap:5px;flex-wrap:wrap;">'
          + '<button type="button" class="btn btn-sm" data-nl-pick="' + idx + '" title="Chọn tọa độ trực tiếp trên ảnh Map">Ảnh Map</button>'
          + '<button type="button" class="btn btn-sm" data-nl-snap="' + idx + '" title="Ép Y sát mặt đất">Sát đất</button>'
          + '<button type="button" class="btn btn-sm btn-primary" data-nl-save="' + idx + '">Lưu Nóng</button>'
        + '</div></td>'
      + '</tr>';
    }).join('');

    tb.querySelectorAll('[data-nl-pick]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var idx = Number(btn.dataset.nlPick);
        var r = npcLiveState.rows[idx];
        if (!r) return;
        openNpcVisualPicker(idx, r);
      });
    });

    tb.querySelectorAll('[data-nl-snap]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var idx = Number(btn.dataset.nlSnap);
        var r = npcLiveState.rows[idx];
        if (!r) return;
        await saveNpcMoveLive(idx, r, true, btn);
      });
    });

    tb.querySelectorAll('[data-nl-save]').forEach(function (btn) {
      btn.addEventListener('click', async function () {
        var idx = Number(btn.dataset.nlSave);
        var r = npcLiveState.rows[idx];
        if (!r) return;
        await saveNpcMoveLive(idx, r, false, btn);
      });
    });
  }

  async function saveNpcMoveLive(idx, r, snapGround, btn) {
    var mapEl = document.querySelector('[data-nl-map="' + idx + '"]');
    var xEl = document.querySelector('[data-nl-x="' + idx + '"]');
    var yEl = document.querySelector('[data-nl-y="' + idx + '"]');
    var payload = {
      map_id: Number(r.map_id),
      temp_id: Number(r.temp_id),
      new_map_id: Number(mapEl ? mapEl.value : r.map_id),
      cx: Number(xEl ? xEl.value : r.cx),
      cy: Number(yEl ? yEl.value : r.cy),
      snap_ground: Boolean(snapGround),
      persist_db: true
    };
    if (btn) btn.disabled = true;
    var res = await apiPost('npc_move_live', payload);
    if (btn) btn.disabled = false;
    toast(res.message || (res.ok ? 'Đã dời nóng NPC!' : 'Lỗi cập nhật tọa độ NPC'), res.ok ? 'ok' : 'err');
    if (res.ok) {
      loadNpcsLive();
    }
  }

  async function openNpcVisualPicker(idx, r) {
    var bundle = await apiGet('map_render_data', { id: Number(r.map_id) });
    if (!bundle || !bundle.ok || !bundle.preview_url) {
      toast((bundle && bundle.message) ? bundle.message : 'Cần bật Java Live Bridge để tải ảnh Map trực quan!', 'err');
      return;
    }
    var pxw = Math.max(1, Number(bundle.pxw || r.pxw || 1200));
    var pxh = Math.max(1, Number(bundle.pxh || r.pxh || 600));
    var curX = Number(r.cx || 100);
    var curY = Number(r.cy || 300);
    var wpHtml = (Array.isArray(bundle.waypoints) ? bundle.waypoints : []).map(function (w) {
      var left = (Number(w.min_x || 0) / pxw * 100).toFixed(2);
      var top = (Number(w.min_y || 0) / pxh * 100).toFixed(2);
      var width = (Math.max(16, Number(w.max_x || 24) - Number(w.min_x || 0)) / pxw * 100).toFixed(2);
      var height = (Math.max(24, Number(w.max_y || 24) - Number(w.min_y || 0)) / pxh * 100).toFixed(2);
      return '<div title="Cổng: ' + esc(w.name || '') + '" style="position:absolute;left:' + left + '%;top:' + top + '%;width:' + width + '%;height:' + height + '%;border:2px dashed #38bdf8;background:rgba(56,189,248,0.18);pointer-events:none;"></div>';
    }).join('');

    var html = ''
      + '<div style="font-size:12.5px;color:var(--ink-muted);margin-bottom:8px;">'
        + 'Bấm vào vị trí bất kỳ trên ảnh <strong>Map #' + Number(r.map_id) + ' ' + esc(r.map_name || '') + '</strong> (' + pxw + '×' + pxh + 'px) để đặt <strong>' + esc(r.npc_name || '') + '</strong>. Khung xanh nét đứt là cổng chuyển map (nên đặt cách xa!).'
      + '</div>'
      + '<div style="overflow:auto;max-height:60vh;border:1px solid var(--border);border-radius:8px;background:#0f172a;">'
        + '<div id="npcPickerStage" style="position:relative;display:inline-block;cursor:crosshair;line-height:0;min-width:100%;">'
          + '<img id="npcPickerImg" src="' + esc(bundle.preview_url) + '" alt="Map Preview" style="display:block;width:100%;height:auto;user-select:none;" draggable="false">'
          + wpHtml
          + '<div id="npcPickerPin" style="position:absolute;left:' + (curX / pxw * 100).toFixed(2) + '%;top:' + (curY / pxh * 100).toFixed(2) + '%;width:14px;height:14px;margin:-7px 0 0 -7px;border-radius:50%;background:#f59e0b;border:2px solid #fff;box-shadow:0 0 0 3px rgba(245,158,11,0.45);pointer-events:none;"></div>'
        + '</div>'
      + '</div>'
      + '<div class="toolbar" style="justify-content:space-between;margin-top:12px;flex-wrap:wrap;gap:8px;">'
        + '<div class="toolbar" style="gap:8px;">'
          + '<span>X: <input id="npPickX" type="number" class="input num" style="width:82px;padding:4px 7px;" value="' + curX + '"></span>'
          + '<span>Y: <input id="npPickY" type="number" class="input num" style="width:82px;padding:4px 7px;" value="' + curY + '"></span>'
        + '</div>'
        + '<div class="toolbar" style="gap:8px;">'
          + '<button type="button" class="btn" id="npPickCancel">Đóng</button>'
          + '<button type="button" class="btn btn-primary" id="npPickApply">Dời Nóng &amp; Sát Đất</button>'
        + '</div>'
      + '</div>';

    var body = openModal('Đặt Tọa Độ Trực Quan — #' + Number(r.temp_id) + ' ' + (r.npc_name || ''), html, '980px');
    var stage = body.querySelector('#npcPickerStage');
    var pin = body.querySelector('#npcPickerPin');
    var xIn = body.querySelector('#npPickX');
    var yIn = body.querySelector('#npPickY');

    stage.addEventListener('click', function (ev) {
      var rect = stage.getBoundingClientRect();
      var nx = Math.max(24, Math.min(pxw - 24, Math.round((ev.clientX - rect.left) / rect.width * pxw)));
      var ny = Math.max(24, Math.min(pxh - 24, Math.round((ev.clientY - rect.top) / rect.height * pxh)));
      xIn.value = nx;
      yIn.value = ny;
      pin.style.left = (nx / pxw * 100).toFixed(2) + '%';
      pin.style.top = (ny / pxh * 100).toFixed(2) + '%';
    });

    body.querySelector('#npPickCancel').addEventListener('click', closeModal);
    body.querySelector('#npPickApply').addEventListener('click', async function () {
      var btn = this;
      btn.disabled = true;
      var res = await apiPost('npc_move_live', {
        map_id: Number(r.map_id),
        temp_id: Number(r.temp_id),
        new_map_id: Number(r.map_id),
        cx: Number(xIn.value || curX),
        cy: Number(yIn.value || curY),
        snap_ground: true,
        persist_db: true
      });
      btn.disabled = false;
      toast(res.message || (res.ok ? 'Đã dời nóng NPC!' : 'Lỗi dời NPC'), res.ok ? 'ok' : 'err');
      if (res.ok) {
        closeModal();
        loadNpcsLive();
      }
    });
  }

  /* =========================================================================
   * REGISTER ALL 5 DATA VIEWS WITH NRO_ADMIN_CORE
   * ========================================================================= */

  CORE.registerViewLoader('shops', function () { loadShopsTree(true); });
  CORE.registerViewLoader('maps', loadMaps);
  CORE.registerViewLoader('npcs', loadNpcsLive);
  CORE.registerViewLoader('items', loadItemsView);
  CORE.registerViewLoader('radars', loadRadars);
})();
