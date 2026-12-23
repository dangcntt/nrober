<?php
require_once __DIR__ . '/_guard.php';
admin_require_page($currentUser);

$csrfToken = csrf_token();
$adminUser = (string)$currentUser['username'];
$adminId = (int)$currentUser['id'];
?>
<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Admin Control Center - <?= e(SERVER_NAME) ?></title>
  <link rel="icon" href="../images/favicon-48x48.ico" type="image/x-icon">
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Be+Vietnam+Pro:wght@400;500;600;700;800&family=Chakra+Petch:wght@600;700&display=swap" rel="stylesheet">
  <link rel="stylesheet" href="assets/admin.css">
</head>
<body>
  <div class="app">
    <aside class="sidebar">
      <a class="brand" href="../trang-chu.php">
        <div class="brand-mark">NR</div>
        <div>
          <div class="brand-title"><?= e(SERVER_NAME) ?> Admin</div>
          <div class="brand-sub">Web Control Center</div>
        </div>
      </a>

      <nav class="nav-list" aria-label="Phân hệ quản trị">
        <div class="nav-group-label">Vận Hành</div>
        <button type="button" class="nav-btn is-active" data-view="overview">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7"/><rect x="14" y="3" width="7" height="7"/><rect x="14" y="14" width="7" height="7"/><rect x="3" y="14" width="7" height="7"/></svg>
          <span>Tổng Quan &amp; Live Ops</span>
        </button>
        <button type="button" class="nav-btn" data-view="bosses">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3"/><line x1="12" y1="2" x2="12" y2="5"/><line x1="12" y1="19" x2="12" y2="22"/><line x1="2" y1="12" x2="5" y2="12"/><line x1="19" y1="12" x2="22" y2="12"/></svg>
          <span>Quản Lý Boss &amp; Kéo Map</span>
        </button>
        <button type="button" class="nav-btn" data-view="bots">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="11" width="18" height="10" rx="2"/><circle cx="12" cy="5" r="2"/><path d="M12 7v4"/><line x1="8" y1="16" x2="8.01" y2="16"/><line x1="16" y1="16" x2="16.01" y2="16"/></svg>
          <span>Bot Ảo Live</span>
        </button>
        <button type="button" class="nav-btn" data-view="ops">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>
          <span>Vận Hành, Tỉ Giá &amp; Bài Viết</span>
        </button>

        <div class="nav-group-label">Người Chơi &amp; Kinh Tế</div>
        <button type="button" class="nav-btn" data-view="push">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
          <span>Push Đồ Live</span>
        </button>
        <button type="button" class="nav-btn" data-view="players">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
          <span>Nhân Vật &amp; Túi Đồ</span>
        </button>
        <button type="button" class="nav-btn" data-view="accounts">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
          <span>Tài Khoản &amp; Quyền</span>
        </button>
        <button type="button" class="nav-btn" data-view="clans">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><line x1="4" y1="22" x2="4" y2="15"/></svg>
          <span>Bang Hội</span>
        </button>
        <button type="button" class="nav-btn" data-view="market">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 0 1-8 0"/></svg>
          <span>Chợ Ký Gửi &amp; Log GD</span>
        </button>
        <button type="button" class="nav-btn" data-view="topups">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="5" width="20" height="14" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/></svg>
          <span>Nạp Tiền &amp; Webhook</span>
        </button>
        <button type="button" class="nav-btn" data-view="scan">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          <span>Quét &amp; Thu Hồi Đồ</span>
        </button>

        <div class="nav-group-label">Sự Kiện &amp; Quà</div>
        <button type="button" class="nav-btn" data-view="events">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
          <span>Sự Kiện &amp; Danh Hiệu</span>
        </button>
        <button type="button" class="nav-btn" data-view="giftcodes">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 12 20 22 4 22 4 12"/><rect x="2" y="7" width="20" height="5"/><line x1="12" y1="22" x2="12" y2="7"/></svg>
          <span>Giftcode</span>
        </button>

        <div class="nav-group-label">Dữ Liệu Game</div>
        <button type="button" class="nav-btn" data-view="shops">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l2-5h14l2 5"/><path d="M3 9v10a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V9"/><path d="M9 21V13h6v8"/></svg>
          <span>Cửa Hàng NPC Shop</span>
        </button>
        <button type="button" class="nav-btn" data-view="maps">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/><line x1="8" y1="2" x2="8" y2="18"/><line x1="16" y1="6" x2="16" y2="22"/></svg>
          <span>Bản Đồ Map</span>
        </button>
        <button type="button" class="nav-btn" data-view="items">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/><polyline points="3.27 6.96 12 12.01 20.73 6.96"/><line x1="12" y1="22.08" x2="12" y2="12"/></svg>
          <span>Vật Phẩm / Part / Head</span>
        </button>
        <button type="button" class="nav-btn" data-view="radars">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><circle cx="12" cy="12" r="6"/><circle cx="12" cy="12" r="2"/><line x1="12" y1="12" x2="19" y2="5"/></svg>
          <span>Thẻ Radar</span>
        </button>
        <button type="button" class="nav-btn" data-view="logs">
          <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>
          <span>Nhật Ký Admin</span>
        </button>
      </nav>

      <div class="sidebar-footer">
        <div class="admin-chip">
          <strong><?= e($adminUser) ?> (#<?= $adminId ?>)</strong>
          <span>Role: Administrator (is_admin=1)</span>
        </div>
        <a class="btn btn-sm" href="../trang-chu.php">Về Cổng Game</a>
      </div>
    </aside>

    <div class="main-col">
      <header class="topbar">
        <h1 id="topbarTitle" class="topbar-title">Tổng Quan &amp; Live Ops</h1>
        <div class="topbar-right">
          <span class="badge <?= APP_ENV === 'prod' ? 'badge-ok' : 'badge-warn' ?>">ENV: <?= strtoupper(e(APP_ENV)) ?></span>
          <span id="bridgePill" class="bridge-pill">
            <span class="dot"></span>
            <span id="bridgePillText">Đang kiểm tra Live Bridge...</span>
          </span>
          <button type="button" id="btnRefreshAll" class="btn btn-sm">Làm mới</button>
        </div>
      </header>

      <main class="content">
        <!-- 1. OVERVIEW -->
        <section id="view-overview" class="view-panel is-active">
          <div id="statsGrid" class="stats-grid"></div>

          <!-- Sự kiện đang bật summary bar -->
          <div class="card">
            <div class="card-head">
              <div class="toolbar" style="gap:10px;">
                <h2>Sự Kiện Đang Bật</h2>
                <span id="ovEventsSyncMeta" class="badge badge-muted">Đang tải...</span>
              </div>
              <button type="button" class="btn btn-sm btn-primary" data-jump-view="events">Cấu hình Sự Kiện</button>
            </div>
            <div class="card-body" style="padding:12px 16px;">
              <div id="ovEventsBadges" class="events-summary-bar">
                <span class="badge badge-muted">Đang tải danh sách sự kiện...</span>
              </div>
            </div>
          </div>

          <!-- Toàn Bộ Thông Tin Boss Live -->
          <div class="card">
            <div class="card-head">
              <div class="toolbar" style="gap:10px;">
                <h2>Toàn Bộ Thông Tin Boss Live</h2>
                <div id="ovBossKpiPills" class="boss-kpi-pills"></div>
              </div>
              <button type="button" class="btn btn-sm btn-primary" data-jump-view="bosses">Mở Quản Lý Boss đầy đủ</button>
            </div>
            <div class="card-body" style="padding:12px 16px;border-bottom:1px solid var(--border);display:flex;flex-direction:column;gap:10px;">
              <div class="toolbar" style="justify-content:space-between;">
                <div class="toolbar" style="flex:1;min-width:240px;">
                  <input id="ovBossSearch" class="input" style="max-width:280px;" placeholder="Tìm tên Boss, nhóm, bản đồ...">
                  <select id="ovBossState" class="select" style="width:170px;">
                    <option value="all">Trạng thái: Tất cả</option>
                    <option value="alive">Đang trên Map</option>
                    <option value="rest">Đang nghỉ</option>
                  </select>
                </div>
                <span style="font-size:12px;color:var(--ink-muted);">Bấm <strong>Kéo Player</strong> để đưa người chơi tới thẳng vị trí Boss</span>
              </div>
              <div id="ovBossOfflineBanner" class="bridge-offline-banner" style="display:none;">
                <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
                <div>
                  <strong>Java Live Bridge đang tắt (Chế độ Offline)</strong>
                  <span>Bảng thông tin Boss Live, HP theo thời gian thực và tính năng Kéo Player sẽ tự động cập nhật ngay khi Server Java khởi chạy cùng Live Bridge.</span>
                </div>
              </div>
            </div>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>Tên Boss</th>
                    <th>Nhóm</th>
                    <th>Trạng thái</th>
                    <th>HP / Max HP</th>
                    <th class="col-num">Sức đánh</th>
                    <th>Bản đồ / Khu</th>
                    <th>Mục tiêu</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody id="ovBossTableBody"><tr><td colspan="8" class="empty-row">Đang tải thông tin Boss Live...</td></tr></tbody>
              </table>
            </div>
          </div>

          <div class="grid-2">
            <div class="card">
              <div class="card-head">
                <h2>Điều khiển nhanh Live Server</h2>
                <span id="liveServerMeta" class="badge badge-muted">Chờ kết nối Bridge</span>
              </div>
              <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">
                <div class="form-group">
                  <label for="broadcastMsg">Phát thông báo toàn server</label>
                  <div class="toolbar">
                    <input id="broadcastMsg" class="input" style="flex:1;min-width:200px;" placeholder="Nhập thông báo gửi ngay tới người chơi đang online...">
                    <button type="button" class="btn btn-primary" data-live-op="broadcast_notify">Gửi ngay</button>
                  </div>
                </div>
                <div class="ops-grid">
                  <button type="button" class="btn" data-live-op="reload_shop">Reload Shop nóng</button>
                  <button type="button" class="btn" data-live-op="reload_giftcode">Reload Giftcode nóng</button>
                  <button type="button" class="btn" data-live-op="reload_npc">Reload NPC nóng</button>
                  <button type="button" class="btn" data-live-op="gc_ram">Dọn RAM (GC)</button>
                  <button type="button" id="btnQuickMaintenance" class="btn btn-danger" style="grid-column:1/-1;">Bảo trì (30s)</button>
                </div>
                <div class="exp-control-box">
                  <div class="toolbar" style="justify-content:space-between;gap:8px;">
                    <label for="ovRateExp" style="font-size:12.5px;font-weight:700;color:#cbd5e1;margin:0;">Tỉ lệ EXP máy chủ (<code>server.expserver</code>)</label>
                    <span id="ovExpBadge" class="badge badge-warn num">EXP x1</span>
                  </div>
                  <div class="toolbar" style="gap:8px;">
                    <input id="ovRateExp" class="input num" type="number" min="1" max="127" value="1" style="width:92px;">
                    <label style="display:inline-flex;align-items:center;gap:6px;cursor:pointer;font-size:12.5px;color:#cbd5e1;">
                      <input type="checkbox" id="ovRateExpAnnounce" checked style="width:14px;height:14px;accent-color:var(--ok);"> Báo toàn SV
                    </label>
                    <button type="button" id="btnOvSaveExp" class="btn btn-primary btn-sm" style="margin-left:auto;">Áp dụng EXP</button>
                  </div>
                  <div class="preset-chips" style="margin-top:0;">
                    <button type="button" class="chip-btn" data-ov-exp="1">x1</button>
                    <button type="button" class="chip-btn" data-ov-exp="2">x2</button>
                    <button type="button" class="chip-btn" data-ov-exp="3">x3</button>
                    <button type="button" class="chip-btn" data-ov-exp="5">x5</button>
                    <button type="button" class="chip-btn" data-ov-exp="10">x10</button>
                    <button type="button" class="chip-btn" data-ov-exp="20">x20</button>
                    <button type="button" class="chip-btn" data-ov-exp="50">x50</button>
                    <button type="button" class="chip-btn" data-ov-exp="100">x100</button>
                  </div>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-head">
                <h2>Top 5 Sức Mạnh</h2>
                <button type="button" class="btn btn-sm btn-primary" data-jump-view="push">Push Đồ ngay</button>
              </div>
              <div class="table-wrap">
                <table class="table">
                  <thead><tr><th>Nhân vật</th><th class="col-num">Sức mạnh</th><th class="col-num">Thao tác</th></tr></thead>
                  <tbody id="ovTopPlayers"><tr><td colspan="3" class="empty-row">Đang tải...</td></tr></tbody>
                </table>
              </div>
            </div>
          </div>

          <div class="card">
            <div class="card-head">
              <h2>Người chơi đang Online (từ Java Live Bridge)</h2>
            </div>
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>ID</th><th>Tên nhân vật</th><th>Map</th><th>Thao tác</th></tr></thead>
                <tbody id="ovOnlineList"><tr><td colspan="4" class="empty-row">Live Bridge chưa bật hoặc chưa có người chơi online.</td></tr></tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- 1B. BOSSES & PULL MAP -->
        <section id="view-bosses" class="view-panel">
          <div id="bossStatsGrid" class="stats-grid"></div>

          <div id="bossOfflineBanner" class="bridge-offline-banner" style="display:none;">
            <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
            <div>
              <strong>Java Live Bridge đang tắt</strong>
              <span>Khởi động Server Java (bản JDK 17 có Live Bridge) để xem danh sách Boss Live, triệu hồi, hồi sinh và kéo người chơi tới Boss theo thời gian thực.</span>
            </div>
          </div>

          <div class="card">
            <div class="card-head">
              <h2>Quản Lý Boss &amp; Kéo Map</h2>
              <div class="toolbar">
                <button type="button" id="btnBossRespawnAll" class="btn btn-ok">Hồi sinh tất cả đang nghỉ</button>
                <button type="button" id="btnBossOpenSpawn" class="btn btn-primary">+ Triệu hồi Boss mới</button>
              </div>
            </div>
            <div class="card-body boss-controls-bar">
              <div class="toolbar" style="flex:1;min-width:260px;">
                <input id="bossSearchInput" class="input" style="max-width:260px;" placeholder="Tìm tên Boss, nhóm, map...">
                <select id="bossStateFilter" class="select" style="width:170px;">
                  <option value="all">Tất cả trạng thái</option>
                  <option value="alive">Đang trên Map</option>
                  <option value="rest">Đang nghỉ</option>
                </select>
                <button type="button" id="btnBossSearch" class="btn btn-primary">Lọc</button>
              </div>
              <div class="toolbar boss-ratio-box">
                <label for="bossRatioInput" style="font-size:12.5px;font-weight:700;color:#cbd5e1;white-space:nowrap;">Tỉ lệ Drop%:</label>
                <input id="bossRatioInput" class="input num" type="number" min="0" max="100" value="10" style="width:84px;">
                <button type="button" id="btnBossSaveRatio" class="btn btn-sm">Lưu Drop%</button>
              </div>
            </div>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>Tên Boss</th>
                    <th>Nhóm</th>
                    <th>Trạng thái</th>
                    <th>HP / Max HP</th>
                    <th class="col-num">Sức đánh</th>
                    <th>Bản đồ / Khu</th>
                    <th>Mục tiêu</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody id="bossesTableBody"><tr><td colspan="8" class="empty-row">Đang tải danh sách Boss...</td></tr></tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- 1C. EVENTS & BADGES -->
        <section id="view-events" class="view-panel">
          <div class="subtab-bar" role="tablist" aria-label="Sự kiện và Danh hiệu">
            <button type="button" id="tabBtnServerEvents" class="subtab-btn is-active" data-ev-tab="server-events" role="tab" aria-selected="true">
              Bật / Tắt Sự Kiện Server
            </button>
            <button type="button" id="tabBtnBadges" class="subtab-btn" data-ev-tab="badges" role="tab" aria-selected="false">
              Quản Lý Danh Hiệu
            </button>
            <button type="button" id="tabBtnEventList" class="subtab-btn" data-ev-tab="list" role="tab" aria-selected="false">
              Chi Tiết, Nhật Ký &amp; BXH Sự Kiện
            </button>
          </div>

          <!-- Tab 1: Server Events -->
          <div id="evTab-server-events" class="subtab-panel is-active">
            <div class="card">
              <div class="card-head">
                <div>
                  <h2>Cấu Hình Sự Kiện Máy Chủ (<code>event_config.properties</code>)</h2>
                </div>
                <div class="toolbar">
                  <span id="eventsMetaBadge" class="badge badge-muted">Đang tải...</span>
                  <span id="eventsSyncBadge" class="badge badge-muted">Chờ đồng bộ</span>
                </div>
              </div>
              <div class="card-body" style="display:flex;flex-direction:column;gap:14px;">
                <div id="evRuleBanner" class="save-status-banner is-warn">
                  Quy tắc: Chỉ bật tối đa <strong>1 sự kiện chính</strong> tại một thời điểm (chỉ riêng <strong>Đua Top Nạp</strong> được bật song song với sự kiện chính).
                </div>
                <div id="eventsCardsGrid" class="events-grid">
                  <div style="color:var(--ink-muted);font-size:13px;">Đang tải cấu hình sự kiện...</div>
                </div>
                <div id="eventsSaveStatus" class="save-status-banner" style="display:none;"></div>
                <div class="toolbar" style="justify-content:space-between;padding-top:10px;border-top:1px solid var(--border);">
                  <button type="button" id="btnEventsDisableAll" class="btn btn-danger">Tắt tất cả</button>
                  <button type="button" id="btnEventsSave" class="btn btn-primary btn-lg">Lưu &amp; Áp dụng ngay</button>
                </div>
              </div>
            </div>
          </div>

          <!-- Tab 2: Badges -->
          <div id="evTab-badges" class="subtab-panel">
            <div class="card">
              <div class="card-head">
                <h2>Quản Lý Danh Hiệu (<code>data_badges</code>)</h2>
                <div class="toolbar">
                  <input id="badgeSearchInput" class="input" style="width:230px;" placeholder="Tìm tên danh hiệu / ID / Effect...">
                  <button type="button" id="btnBadgeSearch" class="btn">Tìm</button>
                  <button type="button" id="btnBadgeNew" class="btn btn-primary">+ Thêm danh hiệu</button>
                </div>
              </div>
              <div class="table-wrap">
                <table class="table">
                  <thead>
                    <tr>
                      <th>Icon</th>
                      <th>ID</th>
                      <th>Tên danh hiệu</th>
                      <th class="col-num">Effect ID</th>
                      <th>Item kích hoạt</th>
                      <th>Chỉ số Option</th>
                      <th>Thao tác</th>
                    </tr>
                  </thead>
                  <tbody id="badgesTableBody"><tr><td colspan="7" class="empty-row">Đang tải danh sách danh hiệu...</td></tr></tbody>
                </table>
              </div>
            </div>
          </div>

          <!-- Tab 3: Events Detail, Audit Logs & BXH (mounted by admin_ops.js) -->
          <div id="evTabList" class="subtab-panel"></div>
        </section>

        <!-- 2. PUSH ITEM LIVE -->
        <section id="view-push" class="view-panel">
          <div class="grid-push">
            <div class="card">
              <div class="card-head">
                <h2>Push Đồ Trực Tiếp (Không cần reload SV / out game)</h2>
                <span id="pushModeBadge" class="badge badge-info">Ưu tiên Live RAM</span>
              </div>
              <div class="card-body" style="display:flex;flex-direction:column;gap:14px;">
                <div class="form-grid">
                  <div class="form-group picker">
                    <label for="pushPlayerSearch">Chọn nhân vật (tên hoặc ID)</label>
                    <input id="pushPlayerSearch" class="input" placeholder="Gõ tên hoặc ID nhân vật..." autocomplete="off">
                    <div id="pushPlayerList" class="picker-list"></div>
                    <div id="pushPlayerChip"></div>
                  </div>

                  <div class="form-group picker">
                    <label for="pushItemSearch">Chọn vật phẩm (item_template)</label>
                    <input id="pushItemSearch" class="input" placeholder="Gõ tên hoặc ID vật phẩm (vd: 457 Thỏi vàng)..." autocomplete="off">
                    <div id="pushItemList" class="picker-list"></div>
                    <div id="pushItemChip"></div>
                  </div>
                </div>

                <div class="form-grid">
                  <div class="form-group">
                    <label for="pushQty">Số lượng</label>
                    <input id="pushQty" class="input num" type="number" min="1" max="99999" value="1">
                  </div>
                  <div class="form-group">
                    <label for="pushBag">Nơi nhận vật phẩm</label>
                    <select id="pushBag" class="select">
                      <option value="bag">Hành trang (items_bag)</option>
                      <option value="box">Rương đồ (items_box)</option>
                    </select>
                  </div>
                </div>

                <div class="form-group">
                  <div class="opt-header-row">
                    <label>Chỉ số vật phẩm (tách riêng 2 cột Option &amp; Param)</label>
                    <div class="toolbar" style="gap:6px;">
                      <span id="pushDefaultStatus" class="badge badge-muted" style="display:none;"></span>
                      <button type="button" id="btnRestoreDefaultOpts" class="btn btn-sm" style="display:none;">Nạp lại chỉ số mặc định</button>
                    </div>
                  </div>
                  <div class="opt-composer-grid">
                    <div class="form-group picker">
                      <label for="pushOptSearch">Cột 1: Chọn chỉ số (Option)</label>
                      <input id="pushOptSearch" class="input" placeholder="Gõ tên hoặc ID option (vd: 3, biến, tấn công, HP)..." autocomplete="off">
                      <div id="pushOptList" class="picker-list"></div>
                    </div>
                    <div class="form-group">
                      <label for="pushOptParam">Cột 2: Giá trị Param (thay cho <code>#</code>)</label>
                      <div class="toolbar">
                        <input id="pushOptParam" class="input num" type="number" value="0" style="flex:1;min-width:90px;" placeholder="Giá trị #">
                        <button type="button" id="btnPushOptAdd" class="btn btn-ok">+ Thêm chỉ số</button>
                      </div>
                    </div>
                  </div>
                  <div id="pushOptDraftPreview" class="opt-draft-preview" style="display:none;"></div>
                  <div class="preset-chips">
                    <button type="button" class="chip-btn" data-opt-preset="30:0">+ Không giao dịch (#30)</button>
                    <button type="button" class="chip-btn" data-opt-preset="0:5000">+ Tấn công 5000 (#0)</button>
                    <button type="button" class="chip-btn" data-opt-preset="6:100000">+ HP 100.000 (#6)</button>
                    <button type="button" class="chip-btn" data-opt-preset="7:100000">+ KI 100.000 (#7)</button>
                    <button type="button" class="chip-btn" data-opt-preset="5:25">+ Chí mạng 25% (#5)</button>
                    <button type="button" class="chip-btn" data-opt-preset="93:30">+ Hạn 30 ngày (#93)</button>
                  </div>
                  <div id="pushOptRows" class="opt-list"></div>
                </div>

                <div id="pushLivePreview"></div>

                <div class="toolbar" style="justify-content:space-between;padding-top:6px;border-top:1px solid var(--border);">
                  <button type="button" id="btnClearPush" class="btn">Xóa trắng</button>
                  <button type="button" id="btnSubmitPush" class="btn btn-primary btn-lg">
                    <svg class="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>
                    Push Đồ Ngay
                  </button>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-head"><h3>Lịch sử Push gần đây</h3></div>
              <div class="card-body">
                <div id="pushHistoryList" class="log-list">
                  <div style="color:var(--ink-muted);font-size:13px;">Chưa có lần Push đồ nào trong phiên này.</div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 3. PLAYERS -->
        <section id="view-players" class="view-panel">
          <div class="card">
            <div class="card-head">
              <h2>Quản lý Nhân Vật &amp; Túi Đồ</h2>
              <div class="toolbar">
                <input id="playerSearchInput" class="input" style="width:240px;" placeholder="Tìm tên nhân vật / username / ID...">
                <button type="button" id="btnPlayerSearch" class="btn btn-primary">Tìm</button>
              </div>
            </div>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Nhân vật</th>
                    <th>Tài khoản</th>
                    <th>Trạng thái</th>
                    <th class="col-num">Sức mạnh</th>
                    <th class="col-num">Vàng / Ngọc / Hồng</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody id="playersTableBody"><tr><td colspan="7" class="empty-row">Đang tải...</td></tr></tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- 4. ACCOUNTS & RBAC -->
        <section id="view-accounts" class="view-panel">
          <div class="card">
            <div class="card-head">
              <h2>Quản lý Tài Khoản &amp; Phân Quyền Admin</h2>
              <div class="toolbar">
                <input id="accSearchInput" class="input" style="width:240px;" placeholder="Tìm username / email / nhân vật...">
                <button type="button" id="btnAccSearch" class="btn btn-primary">Tìm</button>
                <button type="button" id="btnAccCreate" class="btn btn-ok">+ Tạo tài khoản</button>
              </div>
            </div>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Username</th>
                    <th>Nhân vật</th>
                    <th class="col-num">VNĐ</th>
                    <th class="col-num">VIP</th>
                    <th>Vai trò</th>
                    <th>Trạng thái</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody id="accountsTableBody"><tr><td colspan="8" class="empty-row">Đang tải...</td></tr></tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- 5. SCAN & REVOKE -->
        <section id="view-scan" class="view-panel">
          <div class="card">
            <div class="card-head">
              <h2>Quét &amp; Thu Hồi Vật Phẩm Toàn Server</h2>
              <div class="toolbar">
                <input id="scanItemId" class="input num" type="number" min="0" style="width:180px;" placeholder="Nhập ID vật phẩm...">
                <button type="button" id="btnRunScan" class="btn btn-primary">Quét toàn server</button>
              </div>
            </div>
            <div id="scanSummary" class="card-body" style="display:none;border-bottom:1px solid var(--border);font-size:13.5px;"></div>
            <div class="table-wrap">
              <table class="table">
                <thead><tr><th>Player ID</th><th>Nhân vật</th><th class="col-num">Hành trang</th><th class="col-num">Rương</th><th class="col-num">Đang mặc</th><th class="col-num">Tổng</th><th>Thao tác</th></tr></thead>
                <tbody id="scanTableBody"><tr><td colspan="7" class="empty-row">Nhập ID vật phẩm (ví dụ: 457) và bấm Quét toàn server.</td></tr></tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- 6. GIFTCODES -->
        <section id="view-giftcodes" class="view-panel">
          <div class="grid-2">
            <div class="card">
              <div class="card-head"><h3>Tạo / Sửa Giftcode</h3></div>
              <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">
                <input type="hidden" id="gcId" value="0">
                <div class="form-grid">
                  <div class="form-group"><label for="gcCode">Mã code</label><input id="gcCode" class="input" placeholder="vd: NROBEAR2026"></div>
                  <div class="form-group"><label for="gcCount">Số lượt còn lại</label><input id="gcCount" class="input num" type="number" min="0" value="100"></div>
                </div>
                <div class="form-group">
                  <label for="gcExpired">Hạn dùng (chọn ngày giờ — tự convert <code>YYYY-MM-DD HH:MM:SS</code>)</label>
                  <input id="gcExpired" class="input num" type="datetime-local" step="1" value="2037-12-31T17:00:00">
                  <div class="date-presets">
                    <button type="button" class="chip-btn" data-gc-date="7">+7 ngày</button>
                    <button type="button" class="chip-btn" data-gc-date="30">+30 ngày</button>
                    <button type="button" class="chip-btn" data-gc-date="365">+1 năm</button>
                    <button type="button" class="chip-btn" data-gc-date="2037">31/12/2037</button>
                  </div>
                </div>

                <div class="gc-builder-box">
                  <div style="font-size:12.5px;font-weight:700;color:#fde68a;">Thêm nhanh vật phẩm vào Giftcode</div>
                  <div class="form-grid">
                    <div class="form-group picker">
                      <label for="gcItemSearch">Tìm vật phẩm (có icon)</label>
                      <input id="gcItemSearch" class="input" placeholder="Gõ tên hoặc ID..." autocomplete="off">
                      <div id="gcItemList" class="picker-list"></div>
                      <div id="gcItemChip"></div>
                    </div>
                    <div class="form-group">
                      <label for="gcItemQty">Số lượng</label>
                      <input id="gcItemQty" class="input num" type="number" min="1" max="99999" value="1">
                    </div>
                  </div>
                  <div class="form-group">
                    <div class="opt-header-row">
                      <label>Chỉ số của vật phẩm này (Option riêng · Param riêng)</label>
                      <div class="toolbar" style="gap:6px;">
                        <span id="gcDefaultStatus" class="badge badge-muted" style="display:none;"></span>
                        <button type="button" id="btnGcRestoreDefault" class="btn btn-sm" style="display:none;">Nạp lại mặc định</button>
                      </div>
                    </div>
                    <div class="opt-composer-grid">
                      <div class="form-group picker">
                        <label for="gcOptSearch">Cột 1: Chọn chỉ số (Option)</label>
                        <input id="gcOptSearch" class="input" placeholder="Gõ tên hoặc ID option (vd: 3, biến, không giao dịch)..." autocomplete="off">
                        <div id="gcOptList" class="picker-list"></div>
                      </div>
                      <div class="form-group">
                        <label for="gcOptParam">Cột 2: Giá trị Param (thay cho <code>#</code>)</label>
                        <div class="toolbar">
                          <input id="gcOptParam" class="input num" type="number" value="0" style="flex:1;min-width:90px;" placeholder="Giá trị #">
                          <button type="button" id="btnGcOptAdd" class="btn btn-sm btn-primary">+ Thêm dòng</button>
                        </div>
                      </div>
                    </div>
                    <div id="gcOptDraftPreview" class="opt-draft-preview" style="display:none;"></div>
                    <div class="preset-chips">
                      <button type="button" class="chip-btn" data-gc-opt-preset="30:0">+ Không giao dịch (#30)</button>
                      <button type="button" class="chip-btn" data-gc-opt-preset="50:20">+ Sức đánh 20% (#50)</button>
                      <button type="button" class="chip-btn" data-gc-opt-preset="77:20">+ HP 20% (#77)</button>
                      <button type="button" class="chip-btn" data-gc-opt-preset="103:20">+ KI 20% (#103)</button>
                      <button type="button" class="chip-btn" data-gc-opt-preset="5:10">+ Sức đánh CM 10% (#5)</button>
                      <button type="button" class="chip-btn" data-gc-opt-preset="93:7">+ Hạn 7 ngày (#93)</button>
                    </div>
                    <div id="gcOptRows" class="opt-list"></div>
                  </div>
                  <div class="toolbar" style="justify-content:space-between;padding-top:6px;border-top:1px solid var(--border);">
                    <div class="toolbar" style="gap:6px;">
                      <span id="gcEditHint" class="badge badge-warn" style="display:none;"></span>
                      <button type="button" id="btnGcCancelEdit" class="btn btn-sm" style="display:none;">Hủy sửa</button>
                    </div>
                    <button type="button" id="btnGcAddItem" class="btn btn-ok">+ Thêm vật phẩm vào quà</button>
                  </div>
                </div>

                <div class="form-group">
                  <div class="toolbar" style="justify-content:space-between;">
                    <label style="margin:0;">Xem trước vật phẩm trong JSON (icon + tên + option)</label>
                    <button type="button" id="btnGcCheckJson" class="btn btn-sm">Kiểm tra / Giải mã JSON</button>
                  </div>
                  <div id="gcVisualPreview" class="gc-visual-list"></div>
                </div>

                <div class="form-group">
                  <label for="gcDetail">Danh sách quà (JSON gốc — đồng bộ 2 chiều)</label>
                  <textarea id="gcDetail" class="textarea">[{"id":457,"quantity":50,"options":[{"id":30,"param":0}]}]</textarea>
                </div>
                <div class="toolbar">
                  <button type="button" id="btnGcSave" class="btn btn-primary">Lưu Giftcode</button>
                  <button type="button" id="btnGcReset" class="btn">Làm mới form</button>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-head"><h3>Danh sách Giftcode</h3></div>
              <div class="table-wrap">
                <table class="table">
                  <thead><tr><th>Mã</th><th>Quà tặng</th><th class="col-num">Lượt</th><th>Hết hạn</th><th>Thao tác</th></tr></thead>
                  <tbody id="giftcodesTableBody"><tr><td colspan="5" class="empty-row">Đang tải...</td></tr></tbody>
                </table>
              </div>
            </div>
          </div>
        </section>

        <!-- 7. TOPUPS & WEBHOOK -->
        <section id="view-topups" class="view-panel">
          <div id="topupStatsGrid" class="stats-grid"></div>

          <div class="grid-2">
            <div class="card">
              <div class="card-head">
                <h2>Cấu hình &amp; Hướng dẫn kết nối Webhook</h2>
                <span id="topupEnvBadge" class="badge badge-info">ENV: <?= strtoupper(e(APP_ENV)) ?></span>
              </div>
              <div class="card-body" style="display:flex;flex-direction:column;gap:10px;font-size:13px;">
                <div><strong>Webhook URL (SePay / Casso / MacroDroid / Gmail):</strong><br><code id="topupWebhookUrl" style="word-break:break-all;color:#fde68a;"></code></div>
                <div><strong>Header xác thực:</strong> <code>Authorization: Apikey &lt;TOPUP_WEBHOOK_SECRET&gt;</code> hoặc <code>X-Webhook-Secret: &lt;TOPUP_WEBHOOK_SECRET&gt;</code></div>
                <div style="color:var(--ink-muted);line-height:1.55;">
                  <strong>• SePay / Casso (VietQR Ngân hàng — Khuyên dùng):</strong> người chơi quét bằng <em>App MoMo hoặc bất kỳ App Ngân hàng nào</em>, hệ thống nhận JSON chuẩn tự bóc <code>NROBEAR&lt;id&gt;</code> và cộng tiền sau 2–5 giây.<br>
                  <strong>• MoMo cá nhân (MacroDroid Android / Google Apps Script):</strong> gửi JSON <code>{"channel":"momo_macrodroid","raw_text":"&lt;nội dung thông báo MoMo&gt;","secret":"..."}</code>. Server tự lọc tiền vào, tách số tiền &amp; lời nhắn.
                </div>
              </div>
            </div>

            <?php if (TOPUP_SANDBOX_ENABLED): ?>
            <div class="card">
              <div class="card-head">
                <h2>Sandbox Giả Lập Webhook (Chỉ bật ở Local)</h2>
                <span class="badge badge-warn">Local Test</span>
              </div>
              <div class="card-body" style="display:flex;flex-direction:column;gap:10px;">
                <div class="form-grid">
                  <div class="form-group">
                    <label for="simChannel">Kênh giả lập</label>
                    <select id="simChannel" class="select">
                      <option value="sepay">SePay / VietQR</option>
                      <option value="momo">MoMo (MacroDroid raw text)</option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label for="simTxId">Mã giao dịch (để trống tự sinh; nhập trùng để test chống cộng lặp)</label>
                    <input id="simTxId" class="input num" placeholder="vd: TEST_GD_001">
                  </div>
                </div>
                <div class="form-grid">
                  <div class="form-group">
                    <label for="simAmount">Số tiền (VNĐ)</label>
                    <input id="simAmount" class="input num" type="number" min="0" value="50000">
                  </div>
                  <div class="form-group">
                    <label for="simDesc">Nội dung CK / Thông báo MoMo</label>
                    <input id="simDesc" class="input" value="NROBEAR<?= $adminId ?>">
                  </div>
                </div>
                <div class="toolbar" style="justify-content:flex-end;">
                  <button type="button" id="btnSimTopup" class="btn btn-primary">Bắn Webhook Giả Lập</button>
                </div>
              </div>
            </div>
            <?php endif; ?>
          </div>

          <div class="card">
            <div class="card-head">
              <h2>Lịch sử giao dịch nạp tiền (<code>bank_transfers</code>)</h2>
              <div class="toolbar">
                <select id="topupStatusFilter" class="select" style="width:170px;">
                  <option value="">Tất cả trạng thái</option>
                  <option value="credited">Đã cộng tiền</option>
                  <option value="pending">Chờ duyệt tay</option>
                </select>
                <input id="topupSearchInput" class="input" style="width:220px;" placeholder="Tìm mã GD, username, ND...">
                <button type="button" id="btnTopupSearch" class="btn btn-primary btn-sm">Lọc</button>
              </div>
            </div>
            <div class="table-wrap">
              <table class="table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Mã giao dịch</th>
                    <th>Kênh</th>
                    <th>Tài khoản</th>
                    <th class="col-num">Số tiền</th>
                    <th>Nội dung</th>
                    <th>Trạng thái</th>
                    <th>Thời gian</th>
                    <th>Thao tác</th>
                  </tr>
                </thead>
                <tbody id="topupsTableBody"><tr><td colspan="9" class="empty-row">Đang tải...</td></tr></tbody>
              </table>
            </div>
          </div>
        </section>

        <!-- 8. AUDIT LOGS -->
        <section id="view-logs" class="view-panel">
          <div class="card">
            <div class="card-head">
              <h2>Nhật ký hoạt động Admin (Audit Log)</h2>
              <button type="button" id="btnReloadLogs" class="btn btn-sm">Tải lại</button>
            </div>
            <div class="card-body">
              <div id="auditLogList" class="log-list"></div>
            </div>
          </div>
        </section>

        <!-- MODULAR OPS VIEWS (mounted by admin_ops.js) -->
        <section id="view-bots" class="view-panel"></section>
        <section id="view-clans" class="view-panel"></section>
        <section id="view-market" class="view-panel"></section>
        <section id="view-ops" class="view-panel"></section>

        <!-- MODULAR DATA VIEWS (mounted by admin_data.js) -->
        <section id="view-shops" class="view-panel"></section>
        <section id="view-maps" class="view-panel"></section>
        <section id="view-items" class="view-panel"></section>
        <section id="view-radars" class="view-panel"></section>
      </main>
    </div>
  </div>

  <!-- Player Detail Modal -->
  <div id="playerModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Chi tiết nhân vật">
    <div class="modal">
      <div class="card-head">
        <h2 id="pmTitle">Chi tiết nhân vật</h2>
        <button type="button" id="pmClose" class="btn btn-sm">Đóng</button>
      </div>
      <div id="pmBody" class="card-body"></div>
    </div>
  </div>

  <!-- Account Edit Modal -->
  <div id="accModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Chỉnh sửa tài khoản">
    <div class="modal" style="max-width:500px;">
      <div class="card-head">
        <h2 id="amTitle">Chỉnh sửa tài khoản</h2>
        <button type="button" id="amClose" class="btn btn-sm">Đóng</button>
      </div>
      <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">
        <input type="hidden" id="amId">
        <div class="form-grid">
          <div class="form-group"><label for="amVnd">Số dư VNĐ</label><input id="amVnd" class="input num" type="number" min="0"></div>
          <div class="form-group"><label for="amTongnap">Tổng nạp</label><input id="amTongnap" class="input num" type="number" min="0"></div>
          <div class="form-group"><label for="amThoivang">Thỏi vàng web</label><input id="amThoivang" class="input num" type="number" min="0"></div>
          <div class="form-group"><label for="amVip">Cấp VIP</label><input id="amVip" class="input num" type="number" min="0" max="20"></div>
        </div>
        <div class="toolbar" style="gap:18px;">
          <label style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="checkbox" id="amAdmin"> Cấp quyền Admin (<code>is_admin=1</code>)</label>
          <label style="display:flex;align-items:center;gap:6px;cursor:pointer;"><input type="checkbox" id="amBan"> Khóa tài khoản (<code>ban=1</code>)</label>
        </div>
        <div class="toolbar" style="justify-content:flex-end;">
          <button type="button" id="amSave" class="btn btn-primary">Lưu thay đổi</button>
        </div>
      </div>
    </div>
  </div>

  <!-- Pull Player to Boss Modal -->
  <div id="pullBossModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Kéo người chơi tới Boss">
    <div class="modal" style="max-width:560px;">
      <div class="card-head">
        <h2 id="pullBossTitle">Kéo người chơi tới Boss</h2>
        <button type="button" id="pullBossClose" class="btn btn-sm">Đóng</button>
      </div>
      <div class="card-body" style="display:flex;flex-direction:column;gap:14px;">
        <input type="hidden" id="pullBossUid" value="0">
        <div id="pullBossSummary" class="pull-boss-banner"></div>

        <div id="pullSingleGroup" style="display:flex;flex-direction:column;gap:12px;">
          <div class="form-group">
            <label for="pullOnlineSelect">Chọn nhanh người chơi đang Online</label>
            <select id="pullOnlineSelect" class="select">
              <option value="">-- Chọn người chơi đang Online --</option>
            </select>
            <span id="pullOnlineHint" style="font-size:11.5px;color:var(--ink-muted);"></span>
          </div>

          <div class="form-group">
            <label for="pullPlayerTarget">Hoặc nhập Tên / ID nhân vật</label>
            <input id="pullPlayerTarget" class="input" placeholder="Nhập tên chính xác hoặc ID nhân vật đang online...">
          </div>
        </div>

        <label class="pull-all-box">
          <input type="checkbox" id="pullAllCheck">
          <div>
            <strong>Kéo tất cả người chơi đang Online tới Boss này</strong>
            <span>Dịch chuyển toàn bộ nhân vật đang online vào thẳng khu vực của Boss và gửi thông báo toàn server.</span>
          </div>
        </label>

        <div class="toolbar" style="justify-content:space-between;padding-top:8px;border-top:1px solid var(--border);">
          <button type="button" id="btnPullAll" class="btn btn-danger">Kéo tất cả Online tới Boss này</button>
          <button type="button" id="btnPullSingle" class="btn btn-primary">Kéo 1 người chơi đã chọn</button>
        </div>
      </div>
    </div>
  </div>

  <!-- Spawn Boss Modal -->
  <div id="spawnBossModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Triệu hồi Boss mới">
    <div class="modal" style="max-width:500px;">
      <div class="card-head">
        <h2>Triệu hồi Boss mới</h2>
        <button type="button" id="spawnBossClose" class="btn btn-sm">Đóng</button>
      </div>
      <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">
        <div class="form-group">
          <label for="spawnBossSelect">Chọn loại Boss từ danh mục</label>
          <select id="spawnBossSelect" class="select">
            <option value="">-- Đang tải danh mục Boss --</option>
          </select>
        </div>
        <div class="form-grid">
          <div class="form-group">
            <label for="spawnBossCount">Số lượng (1 - 10)</label>
            <input id="spawnBossCount" class="input num" type="number" min="1" max="10" value="1">
          </div>
          <div class="form-group">
            <label for="spawnBossMapId">Map ID tùy chọn (để trống = mặc định)</label>
            <input id="spawnBossMapId" class="input num" type="number" min="0" placeholder="VD: 5">
          </div>
        </div>
        <div class="form-group">
          <label for="spawnBossZoneId">Khu (Zone ID tùy chọn, mặc định 0)</label>
          <input id="spawnBossZoneId" class="input num" type="number" min="0" placeholder="VD: 0">
        </div>
        <div class="toolbar" style="justify-content:flex-end;padding-top:6px;border-top:1px solid var(--border);">
          <button type="button" id="btnSpawnBossSubmit" class="btn btn-primary">Triệu hồi ngay</button>
        </div>
      </div>
    </div>
  </div>

  <!-- Teleport Boss Modal -->
  <div id="teleportBossModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Chuyển Map Boss">
    <div class="modal" style="max-width:460px;">
      <div class="card-head">
        <h2 id="tpBossTitle">Chuyển Map Boss</h2>
        <button type="button" id="tpBossClose" class="btn btn-sm">Đóng</button>
      </div>
      <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">
        <input type="hidden" id="tpBossUid" value="0">
        <div class="form-grid">
          <div class="form-group">
            <label for="tpBossMapId">Map ID đích</label>
            <input id="tpBossMapId" class="input num" type="number" min="0" placeholder="VD: 5">
          </div>
          <div class="form-group">
            <label for="tpBossZoneId">Khu (Zone ID)</label>
            <input id="tpBossZoneId" class="input num" type="number" min="0" value="0">
          </div>
        </div>
        <label style="display:flex;align-items:center;gap:8px;cursor:pointer;font-size:13px;">
          <input type="checkbox" id="tpBossAnnounce" checked>
          <span>Thông báo toàn Server khi Boss giáng lâm</span>
        </label>
        <div class="toolbar" style="justify-content:flex-end;padding-top:6px;border-top:1px solid var(--border);">
          <button type="button" id="btnTpBossSubmit" class="btn btn-primary">Chuyển Map ngay</button>
        </div>
      </div>
    </div>
  </div>

  <!-- Badge Create / Edit Modal -->
  <div id="badgeModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Thêm / Sửa Danh Hiệu">
    <div class="modal" style="max-width:680px;">
      <div class="card-head">
        <h2 id="badgeModalTitle">Thêm Danh Hiệu Mới</h2>
        <button type="button" id="badgeModalClose" class="btn btn-sm">Đóng</button>
      </div>
      <div class="card-body" style="display:flex;flex-direction:column;gap:12px;">
        <input type="hidden" id="badgeId" value="0">
        <div class="form-grid">
          <div class="form-group">
            <label for="badgeName">Tên danh hiệu</label>
            <input id="badgeName" class="input" placeholder="VD: Chiến Thần Vũ Trụ">
          </div>
          <div class="form-group">
            <label for="badgeEffectId">Effect ID (<code>idEffect</code>)</label>
            <input id="badgeEffectId" class="input num" type="number" min="0" value="0">
          </div>
        </div>

        <div class="form-grid">
          <div class="form-group picker">
            <label for="badgeItemSearch">Item kích hoạt (tìm theo tên hoặc ID)</label>
            <input id="badgeItemSearch" class="input" placeholder="Gõ tên hoặc ID vật phẩm..." autocomplete="off">
            <div id="badgeItemList" class="picker-list"></div>
            <div id="badgeItemChip"></div>
          </div>
          <div class="form-group">
            <label for="badgeItemId">ID Item kích hoạt (<code>idItem</code>, -1 = không gắn)</label>
            <input id="badgeItemId" class="input num" type="number" value="-1">
          </div>
        </div>

        <div class="form-group">
          <label>Chỉ số Option của danh hiệu (<code>Options</code>)</label>
          <div class="opt-composer-grid">
            <div class="form-group picker">
              <label for="badgeOptSearch">Cột 1: Chọn chỉ số (Option)</label>
              <input id="badgeOptSearch" class="input" placeholder="Gõ tên hoặc ID option (vd: 50, sức đánh, HP)..." autocomplete="off">
              <div id="badgeOptList" class="picker-list"></div>
            </div>
            <div class="form-group">
              <label for="badgeOptParam">Cột 2: Giá trị Param (thay cho <code>#</code>)</label>
              <div class="toolbar">
                <input id="badgeOptParam" class="input num" type="number" value="0" style="flex:1;min-width:90px;">
                <button type="button" id="btnBadgeOptAdd" class="btn btn-ok">+ Thêm chỉ số</button>
              </div>
            </div>
          </div>
          <div id="badgeOptDraftPreview" class="opt-draft-preview" style="display:none;"></div>
          <div id="badgeOptRows" class="opt-list"></div>
        </div>

        <div class="toolbar" style="justify-content:flex-end;padding-top:8px;border-top:1px solid var(--border);">
          <button type="button" id="btnBadgeCancel" class="btn">Hủy</button>
          <button type="button" id="btnBadgeSave" class="btn btn-primary">Lưu Danh Hiệu</button>
        </div>
      </div>
    </div>
  </div>

  <!-- Reusable Generic Modal (for admin_ops.js & admin_data.js) -->
  <div id="dynModal" class="modal-backdrop" role="dialog" aria-modal="true" aria-label="Hộp thoại">
    <div id="dynModalBox" class="modal">
      <div class="card-head">
        <h2 id="dynModalTitle"></h2>
        <button type="button" id="dynModalClose" class="btn btn-sm">Đóng</button>
      </div>
      <div id="dynModalBody" class="card-body"></div>
    </div>
  </div>

  <div id="toastStack" class="toast-stack"></div>

  <script>
    window.NRO_ADMIN = {
      csrf: <?= json_encode($csrfToken, JSON_HEX_TAG | JSON_HEX_APOS | JSON_HEX_QUOT | JSON_HEX_AMP) ?>,
      adminId: <?= $adminId ?>,
      adminUser: <?= json_encode($adminUser, JSON_HEX_TAG | JSON_HEX_APOS | JSON_HEX_QUOT | JSON_HEX_AMP) ?>
    };
  </script>
  <script src="assets/admin.js"></script>
  <script src="assets/admin_ops.js"></script>
  <script src="assets/admin_data.js"></script>
</body>
</html>
