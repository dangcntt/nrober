(function () {
  const L = window.EventLogic;
  const PAGE = document.body.dataset.page || 'quests';

  // --- Session & Snowfall State ---
  let isSnowing = localStorage.getItem('nro_snowing') !== 'false';
  function getSessionUser() {
    try {
      return JSON.parse(localStorage.getItem('nro_user') || 'null');
    } catch {
      return null;
    }
  }
  function setSessionUser(user) {
    if (user) localStorage.setItem('nro_user', JSON.stringify(user));
    else localStorage.removeItem('nro_user');
    renderHeader();
  }

  // --- 1. Snowfall Overlay ---
  function renderSnowfall() {
    let overlay = document.getElementById('snowfall-overlay');
    if (!overlay) return;
    if (!isSnowing) {
      overlay.innerHTML = '';
      overlay.classList.add('hidden');
      return;
    }
    overlay.classList.remove('hidden');
    let html = '';
    for (let i = 0; i < 24; i++) {
      const left = `${(i * 4.2) % 100}%`;
      const size = i % 4 === 0 ? 13 : i % 2 === 0 ? 8 : 5;
      const duration = `${10 + (i % 7) * 2.2}s`;
      const delay = `-${(i * 1.3) % 14}s`;
      const isCrystal = i % 4 === 0;
      const inner = isCrystal
        ? `<svg viewBox="0 0 24 24" class="w-full h-full text-sky-200/80" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="12" y1="2" x2="12" y2="22" /><line x1="2" y1="12" x2="22" y2="12" /><line x1="4.93" y1="4.93" x2="19.07" y2="19.07" /><line x1="19.07" y1="4.93" x2="4.93" y2="19.07" /></svg>`
        : `<span class="block w-full h-full rounded-full bg-white/75 shadow-[0_0_6px_rgba(186,230,253,0.8)]"></span>`;
      html += `<div class="absolute top-0 animate-snowfall-screen" style="left:${left};width:${size}px;height:${size}px;--snow-duration:${duration};--snow-delay:${delay};">${inner}</div>`;
    }
    overlay.innerHTML = html;
  }

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, function (c) {
      return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c];
    });
  }

  // --- 2. Header & Footer ---
  function renderHeader(username) {
    const header = document.getElementById('site-header');
    if (!header) return;
    var user = username ? escapeHtml(username) : '';
    var csrf = window.CSRF_TOKEN ? escapeHtml(window.CSRF_TOKEN) : '';
    const activeClass = 'text-amber-300 border-b-2 border-amber-300 font-semibold';
    const inactiveClass = 'hover:text-white';

    header.innerHTML = `
      <div class="max-w-7xl mx-auto flex flex-wrap items-center justify-between gap-x-6 gap-y-2.5 px-4 sm:px-6 lg:px-8 py-3">
        <a href="../index.php" class="flex items-center gap-2.5 text-base sm:text-lg font-bold tracking-tight text-amber-300 whitespace-nowrap shrink-0">
         <img src="../images/logoNoel.png" alt="" style="width: 150px;"
            class="w-full h-full object-cover object-center opacity-95" />
          
        </a>

        <nav class="order-3 md:order-2 w-full md:w-auto flex flex-wrap items-center justify-between sm:justify-start md:justify-center gap-x-3 sm:gap-x-6 gap-y-1.5 pt-1.5 md:pt-0 border-t md:border-t-0 border-sky-400/15 text-[11px] sm:text-sm font-medium text-sky-100/85">
          <a href="../trang-chu.php" class="transition-colors whitespace-nowrap shrink-0 pb-1 ${inactiveClass}">Trang Chủ</a>
          <a href="index.php" class="transition-colors whitespace-nowrap shrink-0 pb-1 ${PAGE === 'quests' ? activeClass : inactiveClass}">Nhiệm Vụ Bông Tuyết</a>
          <a href="dua-top.php" class="transition-colors whitespace-nowrap shrink-0 pb-1 ${PAGE === 'leaderboard' ? activeClass : inactiveClass}">Đua Top Cống Hiến</a>
          <a href="../bang-xep-hang.php" class="transition-colors whitespace-nowrap shrink-0 pb-1 ${inactiveClass}">BXH Máy Chủ</a>
        </nav>

        <div class="order-2 md:order-3 flex items-center gap-2.5 shrink-0">
          <button id="btn-toggle-snow" type="button" class="px-3 py-1.5 text-xs font-medium text-sky-100 bg-[#0b1f47]/90 border border-sky-300/30 rounded-lg hover:bg-[#122e66] transition-colors whitespace-nowrap shrink-0 cursor-pointer">
            ${isSnowing ? 'Tuyết rơi: Bật' : 'Tuyết rơi: Tắt'}
          </button>
          ${user ? `<a href="../tai-khoan.php" class="text-xs font-semibold text-amber-200 hover:underline">${user}</a><form method="post" action="../logout.php" style="display:inline;margin:0;"><input type="hidden" name="csrf_token" value="${csrf}"><input type="hidden" name="redirect" value="noel/index.php"><button type="submit" class="px-3.5 py-1.5 text-xs font-semibold text-slate-950 bg-amber-300 rounded-lg hover:bg-amber-200 transition-colors whitespace-nowrap shrink-0 cursor-pointer">Đăng Xuất</button></form>` : `<a href="dang-nhap.php" class="px-3.5 py-1.5 text-xs font-semibold text-slate-950 bg-amber-300 rounded-lg hover:bg-amber-200 transition-colors whitespace-nowrap shrink-0">Đăng Nhập</a>`}
          
        </div>
      </div>`;

    document.getElementById('btn-toggle-snow').addEventListener('click', () => {
      isSnowing = !isSnowing;
      localStorage.setItem('nro_snowing', String(isSnowing));
      renderSnowfall();
      renderHeader(username);
    });
  }

  function renderFooter() {
    const footer = document.getElementById('site-footer');
    if (!footer) return;
    footer.innerHTML = `
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-400">
        <div>
          <strong class="text-sky-200">Ngọc Rồng Online — Sự Kiện Giáng Sinh Mùa Đông Kỳ Diệu</strong>
          <span class="mx-2">·</span>
          
        </div>
        <div class="flex flex-wrap items-center gap-4">
          <a href="../trang-chu.php" class="hover:text-sky-200 transition-colors whitespace-nowrap">Trang Chủ</a>
          <span>·</span>
          <a href="index.php" class="hover:text-sky-200 transition-colors whitespace-nowrap">Trang Nhiệm Vụ</a>
          <span>·</span>
          <a href="dua-top.php" class="hover:text-sky-200 transition-colors whitespace-nowrap">Trang Đua Top</a>
          <span>·</span>
          <a href="dang-nhap.php" class="hover:text-sky-200 transition-colors whitespace-nowrap">Trang Đăng Nhập</a>
        </div>
      </div>`;
  }

  function renderHeroBanner(containerId, activePage, totalSnowflakes, fillPercent, topPlayerName) {
    const el = document.getElementById(containerId);
    if (!el) return;
    const btnActive = 'bg-amber-300 text-slate-950 shadow-md';
    const btnInactive = 'bg-[#081b42]/85 text-sky-100 border border-sky-300/30 hover:bg-[#102a5e] hover:border-sky-300/50';

    el.innerHTML = `
      <section class="relative w-full overflow-hidden border-b border-sky-300/25 bg-[#040d24] shadow-2xl">
        <div class="absolute inset-0 pointer-events-none">
          <img src="assets/aistudio/image_34b0e8bd.png" alt="" class="h-full w-full object-cover object-center opacity-40" />
          <img src="../images/bannerNoelQ.png" alt="Banner Giáng Sinh " class="h-full w-full object-cover object-right lg:object-center opacity-95" />
          <div class="absolute inset-0 bg-gradient-to-r from-[#020716]/95 via-[#04102c]/80 to-transparent"></div>
          <div class="absolute inset-0 bg-gradient-to-t from-[#03091c] via-transparent to-[#020716]/45"></div>
        </div>
        <div class="relative z-10 w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10 lg:py-12">
          <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-center">
            <div class="lg:col-span-7 space-y-4">
              <div class="flex flex-wrap items-center gap-2 text-xs sm:text-sm font-medium text-sky-200">
                <span>Sự Kiện Giáng Sinh Ngọc Rồng Online</span><span class="text-amber-300">19/12/2026 -> 23:59:00 17/01/2027</span>
              </div>
              <h1 class="text-2xl sm:text-4xl lg:text-[44px] font-bold tracking-tight text-white leading-[1.15]">
                Giáng Sinh Cùng <span class="text-amber-300">Ngọc Rồng Online</span> &amp; Đại Hội <span class="text-sky-300">Bông Tuyết Toàn Server</span>
              </h1>
              <p class="text-sm sm:text-base text-slate-200/95 leading-relaxed max-w-2xl">
                Cùng Ngọc Rồng Online thu thập Bông Tuyết Tinh Khiết tại các bản đồ trong game để lấp đầy hình ảnh Người Tuyết full màu và tranh tài trên bảng xếp hạng Đua Top Cống Hiến thời gian.
              </p>
              <div class="pt-2 flex flex-wrap items-center gap-x-5 gap-y-2 text-xs sm:text-sm text-sky-100 border-t border-sky-400/20">
                <div><span class="text-slate-300">Bông tuyết toàn server: </span><strong class="font-mono tabular-nums text-amber-300">${L.formatVN(totalSnowflakes)}</strong></div>
                <span class="text-sky-400/40">·</span>
                <div><span class="text-slate-300">Lấp đầy Người Tuyết: </span><strong class="font-mono tabular-nums text-sky-300">${fillPercent}%</strong></div>
                <span class="text-sky-400/40">·</span>
                <div><span class="text-slate-300">Dẫn đầu Top 1: </span><strong class="text-white">${topPlayerName}</strong></div>
              </div>
              <div class="pt-2 flex flex-wrap items-center gap-3">
                <a href="index.php" class="px-5 py-2.5 rounded-xl text-xs sm:text-sm font-semibold transition-all duration-150 whitespace-nowrap shrink-0 ${activePage === 'quests' ? btnActive : btnInactive}">1. Nhiệm Vụ Bông Tuyết &amp; Người Tuyết</a>
                <a href="dua-top.php" class="px-5 py-2.5 rounded-xl text-xs sm:text-sm font-semibold transition-all duration-150 whitespace-nowrap shrink-0 ${activePage === 'leaderboard' ? btnActive : btnInactive}">2. Đua Top Cống Hiến &amp; Phần Quà</a>
              </div>
            </div>
            <div class="lg:col-span-5 flex justify-center lg:justify-end">
              <div class="w-full max-w-[460px] lg:max-w-none rounded-2xl border border-sky-300/25 bg-[#030b1f]/65 p-2.5 backdrop-blur-sm shadow-lg">
                <img src="../images/bannerNoelQ.png" alt="Son Goku Giáng Sinh" class="w-full h-44 sm:h-52 lg:h-56 object-cover object-right rounded-xl" />
              </div>
            </div>
          </div>
        </div>
      </section>`;
  }

  // =========================================================================
  // PAGE 1: QUESTS & SNOWMAN (index.html)
  // =========================================================================
  function initQuestsPage() {
    let state = {
      selectedServerId: 'all',
      previewOverridePercent: null,
      bonusAddedSnowflakes: 0,
      selectedCategory: 'all',
      activeQuestId: L.SNOWFLAKE_QUESTS[0].id,
      plannedQuestIds: ['q1', 'q2', 'q3'],
      hasPartyBonus: true,
      hasCostumeBonus: false,
    };

    function renderAll() {
      const globalServer = L.SERVER_LIST[0];
      const totalGlobal = globalServer.collectedSnowflakes + state.bonusAddedSnowflakes;
      const globalPercent = state.previewOverridePercent !== null
        ? state.previewOverridePercent
        : L.calculateSnowmanFillPercent(totalGlobal, globalServer.targetSnowflakes);

      renderHeroBanner('hero-banner-root', 'quests', totalGlobal, globalPercent, topPlayerName);
      renderSnowmanStage();
      renderQuestsSection();
    }

    function renderSnowmanStage() {
      const root = document.getElementById('snowman-stage-root');
      if (!root) return;
      const currentServer = L.SERVER_LIST.find((s) => s.id === state.selectedServerId) || L.SERVER_LIST[0];
      const liveCollected = currentServer.collectedSnowflakes + state.bonusAddedSnowflakes;
      const livePercent = L.calculateSnowmanFillPercent(liveCollected, currentServer.targetSnowflakes);
      const effectivePercent = state.previewOverridePercent !== null ? state.previewOverridePercent : livePercent;
      const unfilledTop = Number((100 - effectivePercent).toFixed(1));
      const milestones = L.evaluateSnowmanMilestones(effectivePercent);

      const serverTabsHtml = L.SERVER_LIST.map((srv) => {
        const active = srv.id === state.selectedServerId;
        return `<button data-server="${srv.id}" type="button" class="px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${active ? 'bg-sky-400 text-slate-950 font-semibold' : 'text-sky-100/80 hover:text-white hover:bg-sky-400/10'}">${srv.id === 'all' ? 'Toàn Server' : srv.name.split('—')[0].trim()}</button>`;
      }).join('');

      const presetsHtml = [
        { label: 'Thực tế', value: 'null' },
        { label: '10%', value: '10' },
        { label: '25%', value: '25' },
        { label: '50%', value: '50' },
        { label: '100% Full Màu', value: '100' },
      ].map((p) => {
        const isActive = (p.value === 'null' && state.previewOverridePercent === null) || Number(p.value) === state.previewOverridePercent;
        return `<button data-preset="${p.value}" type="button" class="px-2.5 py-1 rounded-md text-xs font-medium transition-colors cursor-pointer whitespace-nowrap shrink-0 ${isActive ? 'bg-amber-300 text-slate-950 font-semibold' : 'bg-[#091b3e] text-sky-200 hover:bg-sky-400/20 border border-sky-400/20'}">${p.label}</button>`;
      }).join('');

      const milestonesHtml = milestones.map((m) => `
        <div class="rounded-xl border p-4 transition-colors ${m.unlocked ? 'border-amber-300/40 bg-[#091d42]/90' : 'border-sky-300/15 bg-[#040c20]/75 opacity-80'}">
          <div class="flex items-center justify-between gap-2 text-xs mb-1.5">
            <span class="font-mono tabular-nums font-semibold text-sky-300">Mốc ${m.percentage}% · ${L.formatVN(m.threshold)} Tuyết</span>
            <span class="font-medium ${m.unlocked ? 'text-amber-300' : 'text-slate-400'}">${m.unlocked ? '' : ''}</span>
          </div>
          <h4 class="text-sm font-semibold text-white">${m.title}</h4>
          <p class="text-xs text-slate-300 mt-1">${m.rewardSummary}</p>
          <p class="text-base font-bold text-amber-300 mt-1.5 pt-1.5 border-t border-sky-400/15">GIFTCODE: ${m.inGameBuff}</p>
        </div>`).join('');

      const progressLine = effectivePercent > 0 && effectivePercent < 100
        ? `<div class="pointer-events-none absolute -left-8 -right-8 flex items-center justify-center transition-[bottom] duration-300 ease-out" style="bottom:${effectivePercent}%">
            <div class="w-full border-t-2 border-dashed border-amber-300/90"></div>
            <span class="absolute px-2.5 py-0.5 rounded-full bg-[#041028]/95 border border-amber-300/80 text-[11px] font-mono font-bold text-amber-300 whitespace-nowrap shadow-md">Lấp đầy ${effectivePercent}%</span>
          </div>`
        : '';

      root.innerHTML = `
        <section aria-labelledby="snowman-stage-heading" class="rounded-2xl border border-sky-300/20 bg-[#05102a]/85 p-6 sm:p-8 backdrop-blur-md">
          <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4 pb-6 border-b border-sky-400/15">
            <div>
              <p class="text-xs font-medium text-sky-300">Sự Kiện Toàn Máy Chủ · Tự động cập nhật theo lượng Bông Tuyết nộp tại NPC Ông Già Noel</p>
              <h2 id="snowman-stage-heading" class="text-2xl sm:text-3xl font-bold text-white mt-1">Hoạt Ảnh Đắp Người Tuyết Full Màu</h2>
            </div>
            <div class="flex flex-wrap items-center gap-1.5 p-1.5 rounded-xl bg-[#03091c]/90 border border-sky-400/20"><button data-server="all" type="button" class="px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer bg-sky-400 text-slate-950 font-semibold">Toàn Server</button></div>
          </div>

          <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 pt-6 items-stretch">
            <div class="lg:col-span-6 flex flex-col justify-between rounded-xl border border-sky-300/20 bg-[#030b1f]/90 p-5 relative overflow-hidden">
              <div class="flex items-center justify-between gap-4 z-10">
                <div>
                  <span class="text-xs text-slate-400 block">${currentServer.name}</span>
                  <span class="text-2xl sm:text-3xl font-bold font-mono tabular-nums text-amber-300">${effectivePercent}% Full Màu</span>
                </div>
                <div class="text-right">
                  <span class="text-xs text-slate-400 block">Số lượng Bông Tuyết đã thu thập</span>
                  <span class="text-base sm:text-lg font-mono tabular-nums font-semibold text-sky-200">${L.formatVN(liveCollected)} / ${L.formatVN(currentServer.targetSnowflakes)}</span>
                </div>
              </div>

              <div class="relative my-5 flex flex-col items-center justify-center py-4 select-none">
                <div class="pointer-events-none absolute w-56 h-56 rounded-full bg-sky-400/15 blur-2xl transition-opacity duration-300" style="opacity:${0.25 + (effectivePercent / 100) * 0.6}"></div>
                <div style="width: 320px;" class="relative w-[196px] sm:w-[215px] aspect-[86/112] flex items-center justify-center animate-gentle-float">
                  <img src="assets/aistudio/Small16436_320x4201.png?v2" alt="" class="absolute inset-0 w-full h-full object-contain grayscale brightness-[0.35] contrast-125 opacity-55" />
                  <img src="assets/aistudio/Small16436_320x4201.png?v2" alt="Người Tuyết Ngọc Rồng" class="absolute inset-0 w-full h-full object-contain transition-[clip-path] duration-300 ease-out" style="clip-path: inset(${unfilledTop}% 0% 0% 0%);" />
                  ${progressLine}
                </div>
                <div class="mt-2 w-52 h-5 rounded-full bg-gradient-to-r from-sky-500/10 via-sky-200/45 to-sky-500/10 border border-sky-200/25 shadow-[0_0_24px_rgba(125,211,252,0.25)]"></div>
              </div>

              <div class="space-y-3 pt-3 border-t border-sky-400/15 z-10">
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <span class="text-xs font-medium text-sky-200">Xem thử hiệu ứng lấp đầy màu sắc theo mốc:</span>
                  <div class="flex flex-wrap items-center gap-1.5">${presetsHtml}</div>
                </div>
                <div class="flex items-center gap-3">
                  <label for="snowman-fill-slider" class="text-xs text-slate-400 whitespace-nowrap shrink-0">Kéo thanh màu:</label>
                  <input id="snowman-fill-slider" type="range" min="0" max="100" step="1" value="${Math.round(effectivePercent)}" class="w-full accent-amber-300 cursor-pointer" />
                  <button id="btn-demo-snow" type="button" class="px-3 py-1.5 rounded-lg text-xs font-semibold bg-sky-400/20 text-sky-200 border border-sky-300/30 hover:bg-sky-400/30 transition-colors whitespace-nowrap shrink-0 cursor-pointer">+5.000 Bông Tuyết</button>
                </div>
              </div>
            </div>

            <div class="lg:col-span-6 flex flex-col justify-between space-y-5">
              <div class="rounded-xl border border-sky-300/20 bg-[#040d24]/85 p-5 space-y-3">
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <h3 class="text-lg font-semibold text-white">Tiến Độ Chung Tay Đắp Tuyết · ${currentServer.name}</h3>
                  <span class="text-xs text-sky-300 font-mono tabular-nums">${L.formatVN(currentServer.activePlayers)} chiến binh đang tham gia</span>
                </div>
                <p class="text-sm text-slate-300 leading-relaxed">
                  Mỗi Bông Tuyết người chơi thu thập trong game và giao nộp tại <strong class="text-amber-200">${currentServer.npcLocation}</strong> sẽ trực tiếp cộng vào quỹ tuyết chung của máy chủ. Khi Người Tuyết được tô đầy 100% màu sắc, toàn bộ người chơi trên server sẽ nhận được những GiftCode hấp dẫn.
                </p>
                <div class="space-y-1.5 pt-1">
                  <div class="flex justify-between text-xs">
                    <span class="text-slate-300">Mức độ hoàn thiện hình ảnh Full Màu</span>
                    <span class="font-mono tabular-nums font-semibold text-amber-300">${effectivePercent}% (${L.formatVN(liveCollected)} Bông Tuyết)</span>
                  </div>
                  <div class="h-3 w-full rounded-full bg-[#020714] border border-sky-400/25 overflow-hidden">
                    <div class="h-full rounded-full bg-gradient-to-r from-sky-400 via-sky-300 to-amber-300 transition-all duration-200" style="width:${effectivePercent}%"></div>
                  </div>
                </div>
              </div>
              <div class="space-y-3">
                <h3 class="text-sm font-semibold text-sky-200">Các Mốc Mở Khóa Quà Toàn Server Theo Tiến Độ Màu Sắc</h3>
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">${milestonesHtml}</div>
              </div>
            </div>
          </div>
        </section>`;

      root.querySelectorAll('[data-server]').forEach((btn) => {
        btn.addEventListener('click', () => {
          state.selectedServerId = btn.dataset.server;
          state.previewOverridePercent = null;
          renderAll();
        });
      });
      root.querySelectorAll('[data-preset]').forEach((btn) => {
        btn.addEventListener('click', () => {
          state.previewOverridePercent = btn.dataset.preset === 'null' ? null : Number(btn.dataset.preset);
          renderAll();
        });
      });
      document.getElementById('snowman-fill-slider').addEventListener('input', (e) => {
        state.previewOverridePercent = Number(e.target.value);
        renderAll();
      });
      document.getElementById('btn-demo-snow').addEventListener('click', () => {
        state.previewOverridePercent = null;
        state.bonusAddedSnowflakes += 5000;
        renderAll();
      });
    }

    function renderQuestsSection() {
      const root = document.getElementById('quests-list-root');
      if (!root) return;
      const filtered = state.selectedCategory === 'all'
        ? L.SNOWFLAKE_QUESTS
        : L.SNOWFLAKE_QUESTS.filter((q) => q.category === state.selectedCategory);
      const activeQuest = L.SNOWFLAKE_QUESTS.find((q) => q.id === state.activeQuestId) || L.SNOWFLAKE_QUESTS[0];
      const plan = L.calculateDailySnowflakeYield(state.plannedQuestIds, state.hasPartyBonus, state.hasCostumeBonus);

      const catTabs = [
        { id: 'all', label: 'Tất cả' },
        { id: 'monster', label: 'Săn Quái' },
        { id: 'dungeon', label: 'Phó Bản' },
        { id: 'boss', label: 'Săn Boss' },
      ].map((t) => `<button data-cat="${t.id}" type="button" class="px-3 py-1.5 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${state.selectedCategory === t.id ? 'bg-sky-400 text-slate-950 font-semibold' : 'text-sky-100/80 hover:text-white'}">${t.label}</button>`).join('');

      const questsHtml = filtered.map((q) => {
        const isSel = activeQuest.id === q.id;
        const isPlanned = state.plannedQuestIds.includes(q.id);
        return `
          <article class="rounded-xl border p-5 transition-colors ${isSel ? 'border-amber-300/45 bg-[#081c44]/90' : 'border-sky-300/15 bg-[#030b1f]/80 hover:border-sky-300/35'}">
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
              <div class="flex flex-wrap items-center gap-2 text-xs text-sky-300">
                <span class="font-mono font-semibold text-amber-300">${q.code}</span><span>·</span>
                <span>${q.categoryLabel}</span><span>·</span><span>Độ khó: ${q.difficulty}</span>
              </div>
              <div class="text-xs font-mono tabular-nums text-amber-300 font-semibold">+${q.snowflakesPerRun} Tuyết/lượt · Tối đa ${q.snowflakesPerRun * q.maxDailyRuns} Tuyết/ngày</div>
            </div>
            <h3 class="text-base sm:text-lg font-bold text-white mt-2">${q.title}</h3>
            <div class="text-xs sm:text-sm text-slate-300 mt-2 space-y-1">
              <p><span class="text-slate-400">Bản đồ trong game: </span><strong class="text-sky-100">${q.location}</strong></p>
              <p><span class="text-slate-400">Điều kiện &amp; Cơ chế rơi: </span><span>${q.dropDetail}</span></p>
            </div>
            <div class="pt-4 mt-4 border-t border-sky-400/15 flex flex-wrap items-center justify-between gap-3">
              <button data-tip="${q.id}" type="button" class="text-xs font-semibold text-sky-300 hover:text-amber-300 transition-colors cursor-pointer">${isSel ? 'Đang xem mẹo vượt ải bên phải' : 'Xem mẹo hoàn thành nhanh'}</button>
              <button data-plan="${q.id}" type="button" class="px-3 py-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer ${isPlanned ? 'bg-amber-300/20 text-amber-200 border border-amber-300/40' : 'bg-[#0b1f47] text-slate-200 border border-sky-300/20 hover:border-sky-300/40'}">${isPlanned ? 'Đã chọn trong lịch cày hôm nay' : 'Thêm vào lịch tính Bông Tuyết'}</button>
            </div>
          </article>`;
      }).join('');



      root.querySelectorAll('[data-cat]').forEach((b) => b.addEventListener('click', () => { state.selectedCategory = b.dataset.cat; renderQuestsSection(); }));
      root.querySelectorAll('[data-tip]').forEach((b) => b.addEventListener('click', () => { state.activeQuestId = b.dataset.tip; renderQuestsSection(); }));
      root.querySelectorAll('[data-plan]').forEach((b) => b.addEventListener('click', () => {
        const id = b.dataset.plan;
        state.plannedQuestIds = state.plannedQuestIds.includes(id) ? state.plannedQuestIds.filter((x) => x !== id) : [...state.plannedQuestIds, id];
        renderQuestsSection();
      }));

    }

    renderAll();
  }

  // =========================================================================
  // PAGE 2: LEADERBOARD (dua-top.html)
  // =========================================================================
  function initLeaderboardPage() {
    let players = [...L.INITIAL_CONTRIBUTORS];
    let state = {
      isAutoLive: true,
      lastUpdatedPlayerId: null,
      lastUpdateTimestamp: new Date().toLocaleTimeString('vi-VN'),
      selectedPlanet: 'ALL',
      selectedServerId: 'all',
      searchQuery: '',
      showAllRows: false,
      inspectedPlayerId: 'p1',
    };

    function triggerUpdate(playerId) {
      const target = playerId || players[Math.floor(Math.random() * Math.min(5, players.length))].id;
      const delta = playerId ? 350 : 120 + Math.floor(Math.random() * 280);
      const res = L.applyLiveContributionTick(players, target, delta);
      players = res.updatedPlayers;
      state.lastUpdatedPlayerId = res.updatedPlayerId;
      state.lastUpdateTimestamp = new Date().toLocaleTimeString('vi-VN');
      renderAll();
    }

    // setInterval(() => {
    //   if (state.isAutoLive) triggerUpdate();
    // }, 5000);

    function renderAll() {
      const ranked = L.rankContributors(players);
      const top1 = ranked[0];
      const globalServer = L.SERVER_LIST[0];
      const fillPercent = L.calculateSnowmanFillPercent(globalServer.collectedSnowflakes, globalServer.targetSnowflakes);

      renderHeroBanner('hero-banner-root', 'leaderboard', globalServer.collectedSnowflakes, fillPercent, topPlayerName);

      const root = document.getElementById('leaderboard-root');
      if (!root) return;

      const topThree = ranked.slice(0, 3);
      const podiumOrder = [topThree[1], topThree[0], topThree[2]].filter(Boolean);
      const inspected = ranked.find((p) => p.id === state.inspectedPlayerId) || ranked[0];
      const inspectedTier = L.getRewardTierForRank(inspected.rank);

      const filtered = L.filterContributors(ranked, {
        planet: state.selectedPlanet,
        serverId: state.selectedServerId,
        searchQuery: state.searchQuery,
      });
      const visible = state.showAllRows ? filtered : filtered.slice(0, 10);

      const podiumHtml = podiumOrder.map((p) => {
        const isTop1 = p.rank === 1;
        const isSel = inspected.id === p.id;
        const tier = L.getRewardTierForRank(p.rank);
        const title = p.rank === 1 ? 'TOP 1 ' : p.rank === 2 ? 'TOP 2 ' : 'TOP 3 ';
        return `
          <article data-inspect="${p.id}" class="rounded-2xl border p-5 flex flex-col items-center text-center transition-all duration-150 cursor-pointer ${isTop1 ? 'md:-translate-y-2 border-amber-300/60 bg-gradient-to-b from-[#0d275c]/95 to-[#05122e]/95 shadow-lg' : 'border-sky-300/25 bg-[#040e27]/90 hover:border-sky-300/45'} ${isSel ? 'ring-2 ring-amber-300/70' : ''}">
            <div class="text-xs font-bold tracking-wide text-amber-300 mb-3">${title}</div>
            ${L.renderWarriorAvatarSVG(p.avatarVariant, p.rank, 'lg')}
            <h3 class="text-lg font-bold text-white mt-3">${p.name}</h3>
            <div class="flex flex-wrap items-center justify-center gap-1.5 text-xs text-sky-200/90 mt-1"><span>Server: ${p.server}</span><span>·</span></div>
            <div class="w-full rounded-xl bg-[#020818]/90 border border-sky-300/20 py-2.5 px-3 mt-4">
              <span class="text-[11px] text-slate-400 block">Tổng Điểm Cống Hiến Ngọc</span>
              <strong class="text-xl font-mono tabular-nums font-bold ${state.lastUpdatedPlayerId === p.id ? 'text-amber-200' : 'text-amber-300'}">${L.formatVN(p.snowflakes)}</strong>
            </div>
            <div class="w-full text-left mt-3 pt-3 border-t border-sky-400/15 space-y-1">
              <span class="text-[11px] text-sky-300 block font-medium">Phần quà Hạng ${p.rank}:</span>
              <p class="text-xs text-amber-300 font-mono tabular-nums">+${tier.gemAmount}</p>
              <p class="text-xs text-amber-300 font-mono tabular-nums">+${tier.dragonBallSet}</p>
              <p class="text-xs text-amber-300 font-mono tabular-nums">+${tier.dragonBallSet2}</p>
              </div>
          </article>`;
      }).join('');
      const rowsHtml = visible.length === 0
        ? `<tr><td colSpan="6" class="py-8 text-center text-slate-400">Không tìm thấy chiến binh nào khớp với bộ lọc hiện tại.</td></tr>`
        : visible.map((p) => {
          const tier = L.getRewardTierForRank(p.rank);
          const hl = state.lastUpdatedPlayerId === p.id;
          return `
              <tr data-inspect="${p.id}" class="transition-colors cursor-pointer ${hl ? 'bg-amber-300/15' : 'hover:bg-sky-400/10'}">
                <td class="py-3.5 px-3 font-mono tabular-nums font-bold"><span class="${p.rank === 1 ? 'text-amber-300 text-base' : p.rank <= 3 ? 'text-sky-300 text-base' : 'text-slate-300'}">#${p.rank}</span></td>
                <td class="py-3.5 px-3"><div class="flex items-center gap-3">${L.renderWarriorAvatarSVG(p.avatarVariant, p.rank, 'sm')}<div><div class="font-semibold text-white">${p.name}</div></div></div></td>
                <td class="py-3.5 px-3 text-xs text-slate-300"><div class="font-medium text-sky-200">${p.server}</div></td>
                <td class="py-3.5 px-3 text-right font-mono tabular-nums"><span class="font-bold text-amber-300">${L.formatVN(p.snowflakes)}</span><span class="text-xs text-slate-400 block">Điểm</span></td>
                </td>
              </tr>`;
        }).join('');

      const rewardsHtml = L.RANK_REWARD_TIERS.map((t, idx) => `
        <article class="rounded-xl border p-5 flex gap-4 items-start ${idx === 0 ? 'md:col-span-2 border-amber-300/45 bg-gradient-to-r from-[#091f4e]/90 to-[#05122e]/90' : 'border-sky-300/20 bg-[#030b1f]/85'}">
          ${L.renderRewardItemSVG(t.visualType)}
          <div class="space-y-2 flex-1">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <span class="text-xs font-bold text-amber-300 tracking-wide">${t.rankRangeLabel} </span>
            </div>
            <h3 class="text-base sm:text-lg font-bold text-white">${t.primaryReward}</h3>
            <ul class="pt-2 border-t border-sky-400/15 text-xs text-slate-300 space-y-1">${t.extraItems.map((i) => `<li>${i}</li>`).join('')}</ul>
          </div>
        </article>`).join('');

      root.innerHTML = `
        <div class="space-y-10">
          <section class="rounded-2xl border border-sky-300/20 bg-[#05102a]/85 p-6 sm:p-8 backdrop-blur-md space-y-6">
            <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-sky-400/15 pb-5">
              <div>
                <p class="text-xs font-medium text-sky-300">Vinh Danh Chiến Binh Xuất Sắc · Cập Nhật Liên Tục Theo Thời Gian Thực</p>
                <h2 class="text-2xl sm:text-3xl font-bold text-white mt-1">Bục Vinh Danh Top 3 Cao Thủ Cống Hiến</h2>
              </div>
              <div class="flex flex-wrap items-center gap-2.5">
                <span class="text-xs text-slate-300 font-mono tabular-nums"></span>

              </div>
            </div>

            <div class="grid grid-cols-1 lg:grid-cols-12 gap-8 items-stretch">
              <div class="lg:col-span-8 grid grid-cols-1 md:grid-cols-3 gap-5 items-end">${podiumHtml}</div>
              <aside class="lg:col-span-4 rounded-2xl border border-sky-300/25 bg-[#030b1f]/95 p-6 flex flex-col justify-between space-y-5">
                <div class="space-y-4">
                  <div class="flex items-center justify-between gap-2 border-b border-sky-400/15 pb-3">
                    <span class="text-xs font-semibold text-sky-300">Hồ Sơ Vinh Danh Chiến Binh</span>
                    <span class="text-xs font-mono font-bold text-amber-300">${uServer ? uServer : ''}</span>
                  </div>
                  <div class="flex items-center gap-4">
                    <div class="relative rounded-full overflow-hidden shrink-0 bg-[#071536] w-24 h-24 border-2 border-amber-300 shadow-[0_0_20px_rgba(253,224,71,0.35)]">
                      <img alt="User" class="w-full h-full object-cover" referrerpolicy="no-referrer" src="https://forum.ngocrongonline.com/avatar/${avtUser}">
                    </div>
                    <div>
                      <h3 class="text-xl font-bold text-white">${username ? username : ''}</h3>
                     
                      <p class="text-xs text-sky-200/90 mt-0.5">${uServer ? uServer : ''}</p>
                    </div>
                  </div>
                  <div class="grid grid-cols-2 gap-3 text-xs">
                    <div class="rounded-xl bg-[#061433] p-3 border border-sky-300/15"><span class="text-slate-400 block">Cống hiến Ngọc</span><strong class="text-sky-300 font-mono mt-0.5 block">${uPoint1 ? L.formatVN(uPoint1) : ''} Điểm</strong></div>
                    <div class="rounded-xl bg-[#061433] p-3 border border-sky-300/15"><span class="text-slate-400 block">Cống hiến Bông </span><strong class="text-amber-300 font-mono tabular-nums mt-0.5 block">${uPoint2 ? L.formatVN(uPoint2) : ''} Điểm</strong></div>
                  </div>
                 
                </div>
              </aside>
            </div>
          </section>

          <section class="rounded-2xl border border-sky-300/20 bg-[#05102a]/85 p-6 sm:p-8 backdrop-blur-md space-y-6">
            <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-4 border-b border-sky-400/15 pb-5">
              <div>
                <p class="text-xs font-medium text-sky-300">Bảng Xếp Hạng Trực Tuyến · Tự Động Ghép Phần Quà Theo Từng Thứ Hạng</p>
                <h2 class="text-2xl font-bold text-white mt-1">Bảng Xếp Hạng Đua Top Cống Hiến</h2>
              </div>
              
            </div>
            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse">
                <thead>
                  <tr class="border-b border-sky-400/20 text-xs text-slate-400">
                    <th class="py-3 px-3 font-medium">Hạng</th><th class="py-3 px-3 font-medium">Chiến Binh Vinh Danh</th>
                    <th class="py-3 px-3 font-medium">Server</th><th class="py-3 px-3 font-medium text-right">Cống Hiến Ngọc</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-sky-400/10 text-sm">${rowsHtml}</tbody>
              </table>
            </div>

          </section>

          <section class="rounded-2xl border border-sky-300/20 bg-[#05102a]/85 p-6 sm:p-8 backdrop-blur-md space-y-6">
            <div class="border-b border-sky-400/15 pb-5">
              <p class="text-xs font-medium text-sky-300">Cơ Cấu Giải Thưởng Đua Top Cống Hiến Toàn Máy Chủ</p>
              <h2 class="text-2xl font-bold text-white mt-1">Chi Tiết Phần Quà Tương Ứng Cho Từng Thứ Hạng</h2>
            </div>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-5">${rewardsHtml}</div>
          </section>
        </div>`;

      document.getElementById('btn-manual-tick').addEventListener('click', () => triggerUpdate());
      document.getElementById('btn-toggle-live').addEventListener('click', () => { state.isAutoLive = !state.isAutoLive; renderAll(); });
      document.getElementById('btn-boost-inspected').addEventListener('click', () => triggerUpdate(inspected.id));
      root.querySelectorAll('[data-inspect]').forEach((el) => el.addEventListener('click', (e) => {
        e.stopPropagation();
        state.inspectedPlayerId = el.dataset.inspect;
        renderAll();
      }));
      root.querySelectorAll('[data-planet]').forEach((el) => el.addEventListener('click', () => { state.selectedPlanet = el.dataset.planet; renderAll(); }));
      document.getElementById('lb-server').addEventListener('change', (e) => { state.selectedServerId = e.target.value; renderAll(); });
      const searchEl = document.getElementById('lb-search');
      searchEl.addEventListener('input', (e) => {
        state.searchQuery = e.target.value;
        renderAll();
        const restored = document.getElementById('lb-search');
        if (restored) { restored.focus(); restored.setSelectionRange(restored.value.length, restored.value.length); }
      });
      const toggleRowsBtn = document.getElementById('btn-toggle-rows');
      if (toggleRowsBtn) toggleRowsBtn.addEventListener('click', () => { state.showAllRows = !state.showAllRows; renderAll(); });
    }

    renderAll();
  }



  // --- Boot ---
  renderSnowfall();
  renderHeader(username);
  renderFooter();
  if (PAGE === 'quests') initQuestsPage();
  else if (PAGE === 'leaderboard') initLeaderboardPage();
  else if (PAGE === 'login') initLoginPage();
})();