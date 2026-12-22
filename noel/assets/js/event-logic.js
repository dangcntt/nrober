window.EventLogic = (function () {
  const SERVER_LIST = [
    {
      id: 'all',
      name: 'Toàn Máy Chủ (Liên Vũ Trụ)',
      collectedSnowflakes: point,
      targetSnowflakes: 200000,
      activePlayers: 0,
      npcLocation: 'Quy Lão',
    }
  ];

  const SNOWMAN_MILESTONES = [
    {
      id: 'm1',
      threshold: 20000,
      percentage: 10,
      title: 'Mốc 1: Khởi Tạo Khung Tuyết',
      rewardSummary: '<span class="gift-item"><img src="assets/aistudio/HopGokuDayVIP.png" alt="" class="">1 Hộp Gokuday Vip 2025</span> <span class="gift-item"><img src="assets/aistudio/HopCadic.png" alt="" class="">5 Hộp Cadic</span>',
      inGameBuff: Code1,
    },
    {
      id: 'm2',
      threshold: 50000,
      percentage: 25,
      title: 'Mốc 2: Choàng Khăn Đỏ & Mũ Noel',
      rewardSummary: '<span class="gift-item"><img src="assets/aistudio/HopGokuDayVIP.png" alt="" class="">4 Hộp Gokuday Vip 2025</span> <span class="gift-item"><img src="assets/aistudio/HopCadic.png" alt="" class="">10 Hộp Cadic</span> <span class="gift-item"><img src="assets/aistudio/TrungRong.png" alt="" class="">10 Trứng Rồng</span>',
      inGameBuff: Code2,
    },
    {
      id: 'm3',
      threshold: 100000,
      percentage: 50,
      title: 'Mốc 3: Quyền Trượng Ngọc Rồng Băng',
      rewardSummary: '<span class="gift-item"><img src="assets/aistudio/HopGokuDayVIP.png" alt="" class="">6 Hộp Gokuday Vip 2025</span> <span class="gift-item"><img src="assets/aistudio/HopCadic.png" alt="" class="">20 Hộp Cadic</span> <span class="gift-item"><img src="assets/aistudio/TrungRong.png" alt="" class="">15 Trứng Rồng</span>',
      inGameBuff: Code3,
    },
    {
      id: 'm4',
      threshold: 200000,
      percentage: 100,
      title: 'Mốc 4: Người Tuyết Thần Long Hoàn Mỹ (Full Màu)',
      rewardSummary: '<span class="gift-item"><img src="assets/aistudio/CoCayThong3.png" alt="" class="">Cờ Cây Thông Mới 365 ngày</span> <span class="gift-item"><img src="assets/aistudio/HopGokuDayVIP.png" alt="" class="">6 Hộp Gokuday Vip 2025</span> <span class="gift-item"><img src="assets/aistudio/HopCadic.png" alt="" class="">20 Hộp Cadic</span>',
      inGameBuff: Code4,
    },
  ];

  const SNOWFLAKE_QUESTS = [
    {
      id: 'q1',
      code: 'NV-01',
      title: 'Tuần Tra Cánh Đồng Tuyết & Hang Băng',
      category: 'monster',
      categoryLabel: 'Săn Quái Bản Đồ',
      location: 'Hang Băng, Thung Lũng Đá, Cánh Đồng Tuyết (Cold)',
      npcOrRequirement: 'Sức mạnh từ 1,5 tỷ trở lên · Có mặt trong bản đồ Lạnh',
      dropDetail: 'Hạ quái vật có chữ [Tuyết] trên đầu có 35% tỷ lệ rơi Bông Tuyết Tinh Khiết',
      snowflakesPerRun: 40,
      maxDailyRuns: 10,
      difficulty: 'Dễ',
      tip: 'Mang theo Cải Trang chống lạnh hoặc đi cùng tổ đội 3 người để tăng 20% tốc độ rơi Bông Tuyết.',
    },
    {
      id: 'q2',
      code: 'NV-02',
      title: 'Giải Cứu Xe Tuần Lộc Tại Doanh Trại Độc Nhãn',
      category: 'dungeon',
      categoryLabel: 'Phó Bản & Hoạt Động',
      location: 'Doanh Trại Độc Nhãn — Rừng Bamboo',
      npcOrRequirement: 'Gặp Lính Canh Rừng Bamboo · Yêu cầu Bang Hội từ 5 thành viên',
      dropDetail: 'Hoàn thành vượt ải trước 15 phút nhận rương Bông Tuyết tại Tầng Thượng',
      snowflakesPerRun: 120,
      maxDailyRuns: 3,
      difficulty: 'Trung bình',
      tip: 'Dùng kỹ năng Thái Dương Hạ San khi đối đầu Trung Úy Trắng để mở khóa sớm Rương Tuyết.',
    },
    {
      id: 'q3',
      code: 'NV-03',
      title: 'Khiêu Chiến Boss Hiệp Sĩ Tuyết & Cooler Băng Giá',
      category: 'boss',
      categoryLabel: 'Săn Boss Sự Kiện',
      location: 'Xuất hiện ngẫu nhiên tại Đảo Kame, Núi Khỉ Đỏ, Thành Phố Phía Đông',
      npcOrRequirement: 'Thông báo kênh thế giới lúc 10:00, 14:00, 19:00 và 21:30 hàng ngày',
      dropDetail: 'Người kết liễu nhận 250 Bông Tuyết; toàn bộ người gây sát thương trên 5% nhận 80 Bông Tuyết',
      snowflakesPerRun: 250,
      maxDailyRuns: 4,
      difficulty: 'Khó',
      tip: 'Boss Hiệp Sĩ Tuyết miễn nhiễm sát thương thường khi bật Khiên Băng, hãy dùng đòn Đặc Cầu hoặc Kamejoko để phá khiên.',
    },
    {
      id: 'q4',
      code: 'NV-04',
      title: 'Chinh Phục Bản Đồ Kho Báu Mùa Đông',
      category: 'dungeon',
      categoryLabel: 'Phó Bản & Hoạt Động',
      location: 'Đảo Kame — Gặp NPC Quy Lão Tiên Sinh',
      npcOrRequirement: 'Sử dụng 1 Bản Đồ Kho Báu cấp độ 50 trở lên',
      dropDetail: 'Đánh bại Thuyền Trưởng Băng Hải Tặc cuối phó bản rơi 100% Túi Bông Tuyết Lớn',
      snowflakesPerRun: 150,
      maxDailyRuns: 2,
      difficulty: 'Trung bình',
      tip: 'Đặt cấp độ Kho Báu từ 80 trở lên để có cơ hội nhận thêm Mảnh Tuyết Hoàng Kim (đổi = 5 Bông Tuyết thường).',
    },
    {
      id: 'q5',
      code: 'NV-05',
      title: 'Giao Quà Cùng Ông Già Noel Liên Hành Tinh',
      category: 'monster',
      categoryLabel: 'Săn Quái Bản Đồ',
      location: 'Đảo Kame -> Làng Mori -> Làng Kakarot',
      npcOrRequirement: 'Nhận túi quà tại Ông Già Noel và hộ tống an toàn qua 3 trạm',
      dropDetail: 'Mỗi chuyến hộ tống thành công không bị cướp quà nhận ngay 90 Bông Tuyết',
      snowflakesPerRun: 90,
      maxDailyRuns: 5,
      difficulty: 'Dễ',
      tip: 'Hộ tống trong khung giờ 18:00 - 20:00 sẽ được nhân đôi điểm cống hiến khi nộp cho Người Tuyết Server.',
    },
  ];

  const RANK_REWARD_TIERS = [
    {
      id: '1',
      rankRangeLabel: 'TOP 1 Toàn Server',
      minRank: 1,
      maxRank: 1,
      badgeTitle: '',
      primaryReward: '',
      statsBonus: '',
      extraItems: [
        '<span class="gift-item">• <img src="assets/aistudio/gltc5.png" alt="" class="">Giáp Luyện Tập Cấp 5</span>',
        '<span class="gift-item">• <img src="assets/aistudio/splak.png" alt="" class="">5 Sao Pha Lên Ánh Kim</span>',
        '<span class="gift-item">• <img src="assets/aistudio/splll.png" alt="" class="">5 Sao Lê Vàng Lắp Lánh 10%</span>',
      ],
      gemAmount: "Giáp Luyện Tập Cấp 5",
      dragonBallSet: '5 Sao Pha Lên Ánh Kim',
      dragonBallSet2: '5 Sao Lê Vàng Lắp Lánh 10%',
      visualType: 'broly-ice',
    },
    {
      id: '2',
      rankRangeLabel: 'TOP 2',
      minRank: 2,
      maxRank: 2,
      badgeTitle: '',
      primaryReward: '',
      statsBonus: '',
      extraItems: [
        '<span class="gift-item">• <img src="assets/aistudio/gltc5.png" alt="" class="">Giáp Luyện Tập Cấp 5</span>',
        '<span class="gift-item">• <img src="assets/aistudio/splak.png" alt="" class="">3 Sao Pha Lên Ánh Kim</span>',
        '<span class="gift-item">• <img src="assets/aistudio/splll.png" alt="" class="">3 Sao Lê Vàng Lắp Lánh 10%</span>',
      ],
      gemAmount: "Giáp Luyện Tập Cấp 5",
      dragonBallSet: '3 Sao Pha Lên Ánh Kim',
      dragonBallSet2: '3 Sao Lê Vàng Lắp Lánh 10%',
      visualType: 'sleigh-legend',
    },
    {
      id: '3',
      rankRangeLabel: 'TOP 3',
      minRank: 3,
      maxRank: 3,
      badgeTitle: '',
      primaryReward: '',
      statsBonus: '',
      extraItems: [
        '<span class="gift-item">• <img src="assets/aistudio/gltc5.png" alt="" class="">Giáp Luyện Tập Cấp 5</span>',
        '<span class="gift-item">• <img src="assets/aistudio/splak.png" alt="" class="">1 Sao Pha Lên Ánh Kim</span>',
        '<span class="gift-item">• <img src="assets/aistudio/splll.png" alt="" class="">1 Sao Lê Vàng Lắp Lánh 10%</span>',
      ],
      gemAmount: "Giáp Luyện Tập Cấp 5",
      dragonBallSet: '1 Sao Pha Lên Ánh Kim',
      dragonBallSet2: '1 Sao Lê Vàng Lắp Lánh 10%',
      visualType: 'snowman-supreme',
    },
  ];


  function formatVN(num) {
    return Number(num || 0).toLocaleString('vi-VN');
  }

  function calculateSnowmanFillPercent(collected, target) {
    if (target <= 0 || collected <= 0) return 0;
    const raw = (collected / target) * 100;
    return Math.min(100, Math.max(0, Number(raw.toFixed(1))));
  }

  function evaluateSnowmanMilestones(fillPercent) {
    return SNOWMAN_MILESTONES.map((m) => ({ ...m, unlocked: fillPercent >= m.percentage }));
  }

  function getRewardTierForRank(rank) {
    const safeRank = Math.max(1, Math.floor(rank));
    return RANK_REWARD_TIERS.find((t) => safeRank >= t.minRank && safeRank <= t.maxRank) || RANK_REWARD_TIERS[RANK_REWARD_TIERS.length - 1];
  }

  function rankContributors(players) {
    const sorted = [...players].sort((a, b) => {
      if (b.snowflakes !== a.snowflakes) return b.snowflakes - a.snowflakes;
      return a.name.localeCompare(b.name, 'vi');
    });
    return sorted.map((player, index) => {
      const rank = index + 1;
      const tier = getRewardTierForRank(rank);
      return {
        ...player,
        rank,
        rewardTierId: tier.id,
        rewardShortTitle: `${tier.primaryReward} + ${formatVN(tier.gemAmount)} Hồng Ngọc`,
      };
    });
  }

  function filterContributors(rankedPlayers, options) {
    const planet = options.planet || 'ALL';
    const serverId = options.serverId || 'all';
    const query = (options.searchQuery || '').trim().toLowerCase();
    return rankedPlayers.filter((p) => {
      if (planet !== 'ALL' && p.planet !== planet) return false;
      if (serverId !== 'all' && p.serverId !== serverId) return false;
      if (query) {
        if (!p.name.toLowerCase().includes(query) && !p.guild.toLowerCase().includes(query)) return false;
      }
      return true;
    });
  }

  function applyLiveContributionTick(players, targetPlayerId, addedSnowflakes = 180) {
    if (!players.length) return { updatedPlayers: [], updatedPlayerId: '', delta: 0 };
    const chosenId = targetPlayerId || players[0].id;
    const safeDelta = Math.max(10, Math.floor(addedSnowflakes));
    const updatedPlayers = players.map((p) =>
      p.id === chosenId ? { ...p, snowflakes: p.snowflakes + safeDelta, lastUpdatedLabel: 'Vừa nộp tại Đảo Kame' } : p
    );
    return { updatedPlayers, updatedPlayerId: chosenId, delta: safeDelta };
  }

  function calculateDailySnowflakeYield(selectedQuestIds, hasPartyBonus, hasCostumeBonus) {
    const baseDailySnowflakes = SNOWFLAKE_QUESTS
      .filter((q) => selectedQuestIds.includes(q.id))
      .reduce((sum, q) => sum + q.snowflakesPerRun * q.maxDailyRuns, 0);
    let bonusMultiplier = 1;
    if (hasPartyBonus) bonusMultiplier += 0.2;
    if (hasCostumeBonus) bonusMultiplier += 0.15;
    const totalDailySnowflakes = Math.round(baseDailySnowflakes * bonusMultiplier);
    const daysToReachQualification = totalDailySnowflakes > 0 ? Math.ceil(5000 / totalDailySnowflakes) : 0;
    return {
      baseDailySnowflakes,
      bonusMultiplier: Number(bonusMultiplier.toFixed(2)),
      totalDailySnowflakes,
      daysToReachQualification,
    };
  }

  function generateCaptchaCode(indexSeed = 0) {
    const safeIndex = Math.abs(Math.floor(indexSeed)) % CAPTCHA_POOL.length;
    return CAPTCHA_POOL[safeIndex];
  }

  function validateLoginForm(input) {
    const errors = {};
    const trimmedUser = (input.username || '').trim();
    const trimmedPass = (input.password || '').trim();
    const trimmedCaptcha = (input.captchaInput || '').trim().toUpperCase();
    const expected = (input.expectedCaptcha || '').trim().toUpperCase();

    if (!['sv1', 'sv2', 'sv3'].includes(input.serverId)) {
      errors.serverId = 'Vui lòng chọn máy chủ Vũ Trụ đang chơi.';
    }
    if (!trimmedUser) errors.username = 'Vui lòng nhập tên tài khoản.';
    else if (trimmedUser.length < 3) errors.username = 'Tên tài khoản phải có ít nhất 3 ký tự.';

    if (!trimmedPass) errors.password = 'Vui lòng nhập mật khẩu.';
    else if (trimmedPass.length < 4) errors.password = 'Mật khẩu phải có ít nhất 4 ký tự.';

    if (!trimmedCaptcha) errors.captcha = 'Vui lòng nhập mã xác nhận Captcha.';
    else if (trimmedCaptcha !== expected) errors.captcha = 'Mã Captcha không chính xác, vui lòng kiểm tra lại.';

    if (Object.keys(errors).length > 0) return { valid: false, errors };

    const matchedServer = SERVER_LIST.find((s) => s.id === input.serverId) || SERVER_LIST[1];
    const planets = ['Xayda', 'Namek', 'Trái Đất'];
    const planet = planets[trimmedUser.length % planets.length];

    return {
      valid: true,
      errors: {},
      sessionUser: {
        username: trimmedUser,
        serverId: matchedServer.id,
        serverName: matchedServer.name,
        personalSnowflakes: 6450 + trimmedUser.length * 120,
        planet,
        loginTime: 'Vừa đăng nhập',
      },
    };
  }

  function renderWarriorAvatarSVG(variant, rank, size = 'md') {
    const dimensions = size === 'lg' ? 'w-24 h-24' : size === 'md' ? 'w-14 h-14' : 'w-10 h-10';
    const borderStyle =
      rank === 1 ? 'border-2 border-amber-300 shadow-[0_0_20px_rgba(253,224,71,0.35)]'
        : rank === 2 ? 'border-2 border-sky-300 shadow-[0_0_15px_rgba(125,211,252,0.25)]'
          : rank === 3 ? 'border-2 border-amber-500/80'
            : 'border border-sky-300/30';
    const avatar =
      rank === 1 ? '../external/forum.ngocrongonline.com/avatar/6101.gif'
        : rank === 2 ? '../external/forum.ngocrongonline.com/avatar/5211.gif'
          : rank === 3 ? '../external/forum.ngocrongonline.com/avatar/192532.gif'
            : 'border border-sky-300/30';
    return `
      <div class="relative rounded-full overflow-hidden shrink-0 bg-[#071536] ${dimensions} ${borderStyle}">
        <img alt="User" class="w-full h-full object-cover" referrerpolicy="no-referrer" src="${variant}">
      </div>`;
  }

  function renderRewardItemSVG(visualType) {
    let inner = '';
    if (visualType === 'broly-ice') {
      inner = `<img src="assets/aistudio/gltc5.png" alt="" class="">`;
    } else if (visualType === 'sleigh-legend') {
      inner = `<img src="assets/aistudio/splak.png" alt="" class="">`;
    } else {
      inner = `<img src="assets/aistudio/splll.png" alt="" class="">`;
    }
    return `<div class="w-16 h-16 rounded-xl border border-sky-300/25 bg-[#040e27] p-2 shrink-0 flex items-center justify-center">${inner}</div>`;
  }

  return {
    SERVER_LIST,
    SNOWMAN_MILESTONES,
    SNOWFLAKE_QUESTS,
    RANK_REWARD_TIERS,
    INITIAL_CONTRIBUTORS,
    formatVN,
    calculateSnowmanFillPercent,
    evaluateSnowmanMilestones,
    getRewardTierForRank,
    rankContributors,
    filterContributors,
    applyLiveContributionTick,
    calculateDailySnowflakeYield,
    generateCaptchaCode,
    validateLoginForm,
    renderWarriorAvatarSVG,
    renderRewardItemSVG,
  };
})();