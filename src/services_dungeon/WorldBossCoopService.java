package services_dungeon;

import database.RewardInboxDAO;
import event.EventManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import player.Player;
import server.Client;
import server.DBConnecter;
import server.ServerNotify;
import services.ComebackBoostService;
import services.Service;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;

/**
 * Đại Chiến Liên Khu (Cross-Zone World Boss Co-Op).
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_WORLD_BOSS_COOP} (mặc định {@code false}).
 *
 * <p>Hiệu chuẩn BẮT BUỘC theo {@code docs/research/prototypes/simulations/sim_guild_world_boss.json}:
 * <ul>
 *   <li>Tổng HP: {@code 2.0B / online player} (KHÔNG kẹp 300 người! KHÔNG dùng typo 180M ở spec 05 thô!).</li>
 *   <li>Multi-Bar {@code <= 2,000,000,000} HP mỗi thanh (tuyệt đối int-safe cho Unity & J2ME).</li>
 *   <li>9 khiên phase toàn cục tại {@code 90%, 80%, ..., 10%} HP ({@code max(250, 25 * N_online)} đòn mỗi phase).</li>
 *   <li>Mục tiêu TTK: {@code 16.5-18.8 phút} ở 50/150/500 online, giới hạn tối đa {@code 30 phút} (20:30-21:00 T3/T5/CN).</li>
 *   <li>Chống AFK & chống cướp last-hit; toàn bộ phần thưởng đẩy qua {@link RewardInboxDAO#enqueueReward}.</li>
 * </ul>
 */
public class WorldBossCoopService {

    private static WorldBossCoopService instance;

    public static WorldBossCoopService gI() {
        if (instance == null) {
            instance = new WorldBossCoopService();
        }
        return instance;
    }

    // =========================================================================
    // Hằng số hiệu chuẩn (sim_guild_world_boss.json) & ID cấp phát (Spec 05)
    // =========================================================================
    public static final int BAR_HP = 2_000_000_000;                          // Strict int-safe
    public static final long HP_PER_ONLINE_PLAYER = 2_000_000_000L;          // Calibrated: 2.0B/online player
    public static final long MIN_TOTAL_POOL_HP = 20_000_000_000L;            // Tối thiểu 10 người * 2B
    public static final long MAX_TOTAL_POOL_HP = 1_500_000_000_000L;         // Bảo vệ trần 750 người (AtomicLong safe)
    public static final int MIN_EFFECTIVE_PLAYERS = 10;
    public static final int MAX_ZONES = 20;
    public static final int MAX_SPAWN_ZONES = 5;
    public static final int PLAYERS_PER_ZONE = 25;

    public static final int MAX_EVENT_DURATION_SEC = 1800;                   // 30 phút (20:30-21:00 UTC+7)
    public static final int RAW_DAMAGE_CAP = 4_500_000;                      // Trần 1 đòn giống Vegito/Gogeta
    public static final long HEROIC_POWER_THRESHOLD = 15_000_000_000L;       // < 15B SM hưởng Heroic Aura
    public static final long HEROIC_FLOOR_DAMAGE = 10_000L;                  // Sàn sát thương tân thủ/returnee
    public static final int HEROIC_MAX_HP_BONUS_PCT = 100;                   // +100% HP tối đa chống 1-hit

    public static final int[] PHASE_THRESHOLDS_PCT = {90, 80, 70, 60, 50, 40, 30, 20, 10};
    public static final int SHIELD_HITS_PER_PLAYER = 25;
    public static final int MIN_SHIELD_HITS = 250;
    public static final double SHIELD_DAMAGE_MULT = 0.25;

    // Anti-AFK thresholds (Spec 05 §3.3)
    public static final int MIN_VALID_HITS = 10;
    public static final long RECENT_HIT_WINDOW_MS = 180_000L;                // 3 phút
    public static final long MAX_DEAD_IDLE_MS = 120_000L;                    // 2 phút

    // Tier damage thresholds
    public static final long TIER1_MIN_DMG = 5_000_000L;
    public static final double TIER1_MIN_PCT = 0.002;                        // 0.2%
    public static final long TIER2_MIN_DMG = 30_000_000L;
    public static final double TIER2_MIN_PCT = 0.010;                        // 1.0%
    public static final int TIER2_MIN_ACTIVE_SEC = 180;
    public static final long TIER3_MIN_DMG = 100_000_000L;
    public static final double TIER3_MIN_PCT = 0.025;                        // 2.5%
    public static final int TIER3_MIN_PHASES_ALIVE = 2;
    public static final double TIER4_MIN_PCT = 0.050;                        // 5.0%
    public static final int TIER4_TOP_RANK = 10;
    public static final int LAST_HIT_BONUS_GEM = 20;

    // Items Spec 05 (icons 15652-15659, 14454) — 0 thỏi vàng 457!
    public static final short ITEM_SHARD_BH_SKH = 1964;
    public static final short ITEM_SHARD_BH_BT4 = 1965;
    public static final short ITEM_CHEST_BRONZE = 1968;
    public static final short ITEM_CHEST_SILVER = 1969;
    public static final short ITEM_CHEST_GOLD = 1970;
    public static final short ITEM_CHEST_LEGEND = 1971;
    public static final short ITEM_CODEX_COIN = 1977;

    // Badge Spec 05
    public static final int BADGE_WAR_GOD = 31;                              // idEffect=248

    // Open maps tái sử dụng (không bump vsMap)
    public static final int[] EVENT_MAPS = {105, 106, 107, 108, 109, 110};

    // Catalog 5 World Boss Liên Khu (-988..-992, khớp sim_guild_world_boss.json)
    private static final WorldBossTemplate[] CATALOG = {
        new WorldBossTemplate(-988, "Hắc Thần Broly", 25.0, 10.0),
        new WorldBossTemplate(-989, "Quỷ Vương Janemba Liên Khu", 28.0, 15.0),
        new WorldBossTemplate(-990, "Zamasu Hợp Thể", 30.0, 15.0),
        new WorldBossTemplate(-991, "Omega Shenron", 32.0, 15.0),
        new WorldBossTemplate(-992, "Cell Max Liên Khu", 35.0, 20.0)
    };

    // =========================================================================
    // Trạng thái runtime (Thread-safe, AtomicLong HP)
    // =========================================================================
    private final AtomicBoolean active = new AtomicBoolean(false);
    private final AtomicBoolean finishing = new AtomicBoolean(false);
    private final AtomicLong currentRunId = new AtomicLong(0L);
    private final AtomicLong totalPoolHp = new AtomicLong(0L);
    private final AtomicLong remainingGlobalHp = new AtomicLong(0L);
    private final AtomicInteger totalBars = new AtomicInteger(0);
    private final AtomicInteger lastBroadcastBar = new AtomicInteger(0);
    private final AtomicInteger nextPhaseIndex = new AtomicInteger(0);
    private final AtomicInteger shieldHitsRemaining = new AtomicInteger(0);
    private final AtomicInteger activeZones = new AtomicInteger(1);
    private final AtomicInteger rotationCursor = new AtomicInteger(0);

    private volatile WorldBossTemplate activeBoss;
    private volatile int activeMapId = EVENT_MAPS[0];
    private volatile int startOnlinePlayers = 0;
    private volatile int shieldHitsPerPhase = MIN_SHIELD_HITS;
    private volatile long startedAtMs = 0L;
    private volatile long lastHitPlayerId = -1L;
    private volatile long killingHitPlayerId = -1L;
    private final AtomicInteger inFlightHits = new AtomicInteger(0);
    private volatile LocalDate lastScheduledRunDate = null;

    private final ConcurrentHashMap<Long, DamageEntry> contributions = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler;
    private final ExecutorService finishExecutor;

    private WorldBossCoopService() {
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "world-boss-coop-tick");
            t.setDaemon(true);
            return t;
        });
        this.finishExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "world-boss-coop-finish");
            t.setDaemon(true);
            return t;
        });
        this.scheduler.scheduleAtFixedRate(this::onTickSafe, 1000L, 1000L, TimeUnit.MILLISECONDS);
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_WORLD_BOSS_COOP;
    }

    public boolean isActive() {
        return active.get() && isEnabled();
    }

    // =========================================================================
    // DTOs
    // =========================================================================
    public static final class WorldBossTemplate {
        public final int bossId;
        public final String name;
        public final double defMitPct;
        public final double dodgePct;

        WorldBossTemplate(int bossId, String name, double defMitPct, double dodgePct) {
            this.bossId = bossId;
            this.name = name;
            this.defMitPct = defMitPct;
            this.dodgePct = dodgePct;
        }
    }

    public static final class DamageEntry {
        public final long playerId;
        public final int accountId;
        public final String playerName;
        public final AtomicLong totalDamage = new AtomicLong(0L);
        public final AtomicInteger validHits = new AtomicInteger(0);
        public final AtomicInteger lastPhaseSeen = new AtomicInteger(-1);
        public final AtomicInteger phasesAlive = new AtomicInteger(0);
        public volatile long firstHitAtMs;
        public volatile long lastHitAtMs;
        public volatile long lastDeadAtMs;

        DamageEntry(long playerId, int accountId, String playerName, long nowMs, int currentPhase) {
            this.playerId = playerId;
            this.accountId = accountId;
            this.playerName = playerName != null ? playerName : "Unknown";
            this.firstHitAtMs = nowMs;
            this.lastHitAtMs = nowMs;
            this.lastPhaseSeen.set(currentPhase);
            this.phasesAlive.set(1);
        }
    }

    // =========================================================================
    // Công thức HP hiệu chuẩn (2.0B / online player, KHÔNG kẹp 300 người)
    // =========================================================================
    public static long computeCalibratedPoolHp(int onlinePlayers) {
        long effPlayers = Math.max(MIN_EFFECTIVE_PLAYERS, onlinePlayers);
        long raw;
        if (effPlayers > Long.MAX_VALUE / HP_PER_ONLINE_PLAYER) {
            raw = MAX_TOTAL_POOL_HP;
        } else {
            raw = effPlayers * HP_PER_ONLINE_PLAYER;
        }
        return Math.max(MIN_TOTAL_POOL_HP, Math.min(MAX_TOTAL_POOL_HP, raw));
    }

    public static int computeTotalBars(long poolHp) {
        if (poolHp <= 0L) {
            return 1;
        }
        return (int) Math.max(1L, Math.ceil(poolHp / (double) BAR_HP));
    }

    public static int computeZoneCount(int onlinePlayers) {
        return Math.max(1, Math.min(MAX_ZONES, (int) Math.ceil(Math.max(1, onlinePlayers) / (double) PLAYERS_PER_ZONE)));
    }

    public static int computeShieldHitsPerPhase(int onlinePlayers) {
        long scaled = Math.max(MIN_EFFECTIVE_PLAYERS, onlinePlayers) * (long) SHIELD_HITS_PER_PLAYER;
        return (int) Math.max(MIN_SHIELD_HITS, Math.min(Integer.MAX_VALUE, scaled));
    }

    // =========================================================================
    // Khởi tạo / kết thúc sự kiện
    // =========================================================================
    public boolean isScheduledWindowNow() {
        ZonedDateTime now = ZonedDateTime.now(TimeUtil.VIETNAM_ZONE);
        DayOfWeek dow = now.getDayOfWeek();
        boolean validDay = dow == DayOfWeek.TUESDAY || dow == DayOfWeek.THURSDAY || dow == DayOfWeek.SUNDAY;
        if (!validDay) {
            return false;
        }
        int minuteOfDay = now.getHour() * 60 + now.getMinute();
        return minuteOfDay >= (20 * 60 + 30) && minuteOfDay < (21 * 60);
    }

    public synchronized boolean startEvent(int onlinePlayersOverride) {
        if (!isEnabled()) {
            return false;
        }
        if (active.get()) {
            return false;
        }
        LocalDate todayVn = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        boolean inScheduledWindow = isScheduledWindowNow();
        if (inScheduledWindow && todayVn.equals(lastScheduledRunDate)) {
            return false;
        }
        int online = onlinePlayersOverride > 0
                ? onlinePlayersOverride
                : (Client.gI() != null && Client.gI().getPlayers() != null ? Client.gI().getPlayers().size() : MIN_EFFECTIVE_PLAYERS);
        int idx = Math.floorMod(rotationCursor.getAndIncrement(), CATALOG.length);
        WorldBossTemplate boss = CATALOG[idx];
        int mapId = EVENT_MAPS[idx % EVENT_MAPS.length];

        long poolHp = computeCalibratedPoolHp(online);
        int bars = computeTotalBars(poolHp);
        int zones = Math.min(computeZoneCount(online), MAX_SPAWN_ZONES);
        int shieldHits = computeShieldHitsPerPhase(online);

        this.activeBoss = boss;
        this.activeMapId = mapId;
        this.startOnlinePlayers = Math.max(1, online);
        this.totalPoolHp.set(poolHp);
        this.remainingGlobalHp.set(poolHp);
        this.totalBars.set(bars);
        this.lastBroadcastBar.set(bars);
        this.nextPhaseIndex.set(0);
        this.shieldHitsRemaining.set(0);
        this.shieldHitsPerPhase = shieldHits;
        this.activeZones.set(zones);
        this.startedAtMs = System.currentTimeMillis();
        this.lastHitPlayerId = -1L;
        this.killingHitPlayerId = -1L;
        this.contributions.clear();
        this.finishing.set(false);

        long runId = insertRunRecord(boss, mapId, this.startOnlinePlayers, bars, poolHp);
        this.currentRunId.set(runId);
        if (inScheduledWindow) {
            this.lastScheduledRunDate = todayVn;
        }
        this.active.set(true);

        int spawnedZones = spawnWorldBossEntities(boss, mapId, zones);
        int announcedZones = spawnedZones > 0 ? spawnedZones : zones;
        this.activeZones.set(announcedZones);

        ServerNotify.gI().notify("[ĐẠI CHIẾN LIÊN KHU] " + boss.name + " đã xuất hiện tại Map " + mapId
                + " (" + bars + " thanh máu, " + announcedZones + " khu)! Thời gian: 30 phút.");
        return true;
    }

    public boolean isShieldActive() {
        return shieldHitsRemaining.get() > 0;
    }

    public int getSyncedBarHp() {
        long rem = remainingGlobalHp.get();
        if (rem <= 0L) {
            return 0;
        }
        long mod = rem % BAR_HP;
        return mod == 0L ? BAR_HP : (int) Math.min(BAR_HP, mod);
    }

    public int getRemainingBars() {
        long rem = remainingGlobalHp.get();
        if (rem <= 0L) {
            return 0;
        }
        return (int) Math.ceil(rem / (double) BAR_HP);
    }

    public boolean isHeroicAuraActive(Player player) {
        if (player == null || player.nPoint == null) {
            return false;
        }
        return player.nPoint.power < HEROIC_POWER_THRESHOLD
                || ComebackBoostService.gI().hasActiveBuff(player);
    }

    public int getHeroicMaxHpBonusPct(Player player) {
        return isHeroicAuraActive(player) ? HEROIC_MAX_HP_BONUS_PCT : 0;
    }

    /**
     * Ghi nhận 1 đòn đánh hợp lệ lên World Boss Liên Khu.
     *
     * @param attacker    người chơi tấn công
     * @param rawDamage   sát thương gốc trước giảm trừ
     * @param hasThd5p    true nếu người chơi mặc đủ 5 món Set Thần Hủy Diệt (+35% sát thương, 50% xuyên khiên, x2 phá khiên)
     * @return sát thương thực tế đã trừ vào {@link #remainingGlobalHp}
     */
    public long recordDamage(Player attacker, long rawDamage, boolean hasThd5p) {
        if (!isActive() || attacker == null || !attacker.isPl() || rawDamage <= 0L) {
            return 0L;
        }
        network.MySession s = attacker.session;
        if (s == null) {
            return 0L;
        }
        final int accountId = s.userId;
        WorldBossTemplate boss = activeBoss;
        if (boss == null) {
            return 0L;
        }

        // Né đòn cơ bản (THD 4p trở lên có thể xử lý trước khi gọi nếu muốn)
        if (boss.dodgePct > 0.0 && Util.isTrue((int) Math.round(boss.dodgePct * 10), 1000)) {
            return 0L;
        }

        // Step 1: Giảm trừ phòng thủ & trần RAW_DAMAGE_CAP
        double afterDef = rawDamage * (1.0 - boss.defMitPct / 100.0);
        long dmg = Math.min(RAW_DAMAGE_CAP, Math.max(1L, (long) afterDef));

        long applied = 0L;
        boolean defeated = false;
        inFlightHits.incrementAndGet();
        try {
            if (!isActive()) {
                return 0L;
            }

            // Step 2: Khiên phase toàn cục (9 khiên tại 90..10% HP)
            int breakHits = hasThd5p ? 2 : 1;
            boolean shieldWasActive = false;
            boolean brokeShield = false;
            while (true) {
                int prev = shieldHitsRemaining.get();
                if (prev <= 0) {
                    break;
                }
                int next = Math.max(0, prev - breakHits);
                if (shieldHitsRemaining.compareAndSet(prev, next)) {
                    shieldWasActive = true;
                    brokeShield = (prev > 0 && next <= 0);
                    break;
                }
            }
            if (shieldWasActive) {
                long shielded = Math.max(1L, (long) (dmg * SHIELD_DAMAGE_MULT));
                if (hasThd5p && dmg > shielded) {
                    dmg = shielded + (dmg - shielded) / 2L;
                } else {
                    dmg = shielded;
                }
                if (brokeShield) {
                    ServerNotify.gI().notify("[ĐẠI CHIẾN LIÊN KHU] Toàn server đã PHÁ VỠ KHIÊN năng lượng của " + boss.name + "!");
                }
            }

            if (hasThd5p && dmg > 0L) {
                dmg = Math.min(RAW_DAMAGE_CAP, dmg * 135L / 100L);
            }

            // Step 3: Heroic Scaling Aura sàn sát thương tối thiểu 10,000 cho tân thủ/returnee
            if (isHeroicAuraActive(attacker) && dmg < HEROIC_FLOOR_DAMAGE) {
                dmg = HEROIC_FLOOR_DAMAGE;
            }

            long nowMs = System.currentTimeMillis();
            long afterHp;
            while (true) {
                long prevHp = remainingGlobalHp.get();
                if (prevHp <= 0L) {
                    return 0L;
                }
                applied = Math.min(prevHp, dmg);
                afterHp = prevHp - applied;
                if (remainingGlobalHp.compareAndSet(prevHp, afterHp)) {
                    break;
                }
            }
            if (afterHp <= 0L) {
                this.killingHitPlayerId = attacker.id;
            }
            this.lastHitPlayerId = attacker.id;

            int phaseNow = nextPhaseIndex.get();
            DamageEntry entry = contributions.computeIfAbsent(
                    attacker.id,
                    id -> new DamageEntry(id, accountId, attacker.name, nowMs, phaseNow)
            );
            entry.totalDamage.addAndGet(applied);
            entry.validHits.incrementAndGet();
            entry.lastHitAtMs = nowMs;
            if (!attacker.isDie()) {
                entry.lastDeadAtMs = 0L;
            } else if (entry.lastDeadAtMs == 0L) {
                entry.lastDeadAtMs = nowMs;
            }
            int prevPhase = entry.lastPhaseSeen.getAndSet(phaseNow);
            if (prevPhase != phaseNow && !attacker.isDie()) {
                entry.phasesAlive.incrementAndGet();
            }

            checkPhaseShieldTrigger(afterHp);
            checkBarBroadcast(afterHp);
            defeated = (afterHp <= 0L);
        } finally {
            inFlightHits.decrementAndGet();
        }

        if (defeated) {
            finishEvent("DEFEATED");
        }
        return applied;
    }

    private void checkPhaseShieldTrigger(long afterHp) {
        long pool = totalPoolHp.get();
        if (pool <= 0L || afterHp <= 0L || shieldHitsRemaining.get() > 0) {
            return;
        }
        int pIdx = nextPhaseIndex.get();
        if (pIdx >= PHASE_THRESHOLDS_PCT.length) {
            return;
        }
        double pctLeft = (afterHp * 100.0) / pool;
        if (pctLeft <= PHASE_THRESHOLDS_PCT[pIdx]
                && shieldHitsRemaining.get() == 0
                && nextPhaseIndex.compareAndSet(pIdx, pIdx + 1)) {
            if (!shieldHitsRemaining.compareAndSet(0, shieldHitsPerPhase)) {
                return;
            }
            WorldBossTemplate boss = activeBoss;
            String bossName = boss != null ? boss.name : "World Boss";
            ServerNotify.gI().notify("[ĐẠI CHIẾN LIÊN KHU] " + bossName + " bật KHIÊN PHASE "
                    + (pIdx + 1) + "/" + PHASE_THRESHOLDS_PCT.length
                    + " tại mốc " + PHASE_THRESHOLDS_PCT[pIdx] + "% HP! Cần " + shieldHitsPerPhase + " đòn đánh để phá!");
        }
    }

    private void checkBarBroadcast(long afterHp) {
        int currentBarsLeft = afterHp <= 0L ? 0 : (int) Math.ceil(afterHp / (double) BAR_HP);
        int prevBar = lastBroadcastBar.get();
        if (currentBarsLeft < prevBar && lastBroadcastBar.compareAndSet(prevBar, currentBarsLeft)) {
            long pool = totalPoolHp.get();
            int pct = pool > 0L ? (int) Math.max(0L, Math.round(afterHp * 100.0 / pool)) : 0;
            int total = totalBars.get();
            int broken = Math.max(0, total - currentBarsLeft);
            if (broken > 0 && broken % Math.max(1, total / 10) == 0) {
                ServerNotify.gI().notify("[ĐẠI CHIẾN LIÊN KHU] Toàn server đã phá vỡ Thanh "
                        + broken + "/" + total + " — còn " + pct + "% HP!");
            }
        }
    }

    private void onTickSafe() {
        try {
            if (!isEnabled()) {
                return;
            }
            if (!active.get()) {
                if (isScheduledWindowNow() && !LocalDate.now(TimeUtil.VIETNAM_ZONE).equals(lastScheduledRunDate)) {
                    startEvent(0);
                }
                return;
            }
            long elapsedSec = (System.currentTimeMillis() - startedAtMs) / 1000L;
            if (elapsedSec >= MAX_EVENT_DURATION_SEC) {
                finishEvent("TIMEOUT");
            } else if (remainingGlobalHp.get() <= 0L) {
                finishEvent("DEFEATED");
            }
        } catch (Exception e) {
            Logger.error("WorldBossCoopService.onTickSafe error: " + e.getMessage() + "\n");
        }
    }

    public synchronized void finishEvent(String status) {
        if (!active.getAndSet(false)) {
            return;
        }
        if (!finishing.compareAndSet(false, true)) {
            return;
        }
        long drainDeadlineNs = System.nanoTime() + 200_000_000L;
        while (inFlightHits.get() > 0 && System.nanoTime() < drainDeadlineNs) {
            java.util.concurrent.locks.LockSupport.parkNanos(1_000_000L);
        }
        final long runId = currentRunId.get();
        final long pool = totalPoolHp.get();
        final long rem = remainingGlobalHp.get();
        final String safeStatus = "DEFEATED".equals(status) ? "DEFEATED" : "TIMEOUT";
        final long winnerLastHit = "DEFEATED".equals(safeStatus) && this.killingHitPlayerId > 0L
                ? this.killingHitPlayerId
                : this.lastHitPlayerId;
        final long endNowMs = System.currentTimeMillis();
        final WorldBossTemplate boss = activeBoss;
        final List<DamageEntry> snapshot = new ArrayList<>(contributions.values());

        final String bossName = boss != null ? boss.name : "World Boss";
        despawnWorldBossEntities();

        // Đẩy toàn bộ DB insert + RewardInbox enqueue sang thread nền để không chặn luồng combat người đánh đòn cuối
        finishExecutor.execute(() -> {
            try {
                snapshot.sort(Comparator.comparingLong((DamageEntry e) -> e.totalDamage.get()).reversed());

                // Xác định Top 10 cho Tier 4
                int lastHitTier = 0;
                for (int i = 0; i < snapshot.size(); i++) {
                    DamageEntry e = snapshot.get(i);
                    int rank = i + 1;
                    int tier = evaluateTier(e, pool, rank, endNowMs);
                    if (e.playerId == winnerLastHit) {
                        lastHitTier = tier;
                    }
                    if (runId > 0L) {
                        persistContribution(runId, e, tier);
                    }
                    if (tier > 0) {
                        enqueueTierReward(runId, e, tier, "DEFEATED".equals(safeStatus) && e.playerId == winnerLastHit);
                    }
                }
                if (runId > 0L) {
                    updateRunFinished(runId, rem, safeStatus,
                            "DEFEATED".equals(safeStatus) && lastHitTier > 0 ? winnerLastHit : -1L);
                }
                if ("DEFEATED".equals(safeStatus)) {
                    ServerNotify.gI().notify("[ĐẠI CHIẾN LIÊN KHU] Đã hạ gục " + bossName
                            + "! Phần thưởng đóng góp đã gửi vào Hộp Thư của các chiến binh đạt Tier.");
                } else {
                    ServerNotify.gI().notify("[ĐẠI CHIẾN LIÊN KHU] Hết giờ! " + bossName
                            + " đã rút lui. Phần thưởng đóng góp vẫn được gửi vào Hộp Thư!");
                }
            } catch (Exception ex) {
                Logger.error("WorldBossCoopService.finishEvent async error: " + ex.getMessage() + "\n");
            }
        });
    }

    private int evaluateTier(DamageEntry e, long poolHp, int rank, long endNowMs) {
        if (e == null || e.validHits.get() < MIN_VALID_HITS) {
            return 0;
        }
        // Chống AFK: không hoạt động trong cửa sổ cuối hoặc chết treo > 2 phút
        if ((endNowMs - e.lastHitAtMs) > RECENT_HIT_WINDOW_MS) {
            return 0;
        }
        if (e.lastDeadAtMs > 0L && (endNowMs - e.lastDeadAtMs) > MAX_DEAD_IDLE_MS) {
            return 0;
        }
        long dmg = e.totalDamage.get();
        double pct = poolHp > 0L ? (double) dmg / (double) poolHp : 0.0;
        long activeSec = Math.max(0L, (e.lastHitAtMs - e.firstHitAtMs) / 1000L);

        if (rank <= TIER4_TOP_RANK || pct >= TIER4_MIN_PCT) {
            return 4;
        }
        if ((dmg >= TIER3_MIN_DMG || pct >= TIER3_MIN_PCT) && e.phasesAlive.get() >= TIER3_MIN_PHASES_ALIVE) {
            return 3;
        }
        if ((dmg >= TIER2_MIN_DMG || pct >= TIER2_MIN_PCT) && activeSec >= TIER2_MIN_ACTIVE_SEC) {
            return 2;
        }
        if (dmg >= TIER1_MIN_DMG || pct >= TIER1_MIN_PCT) {
            return 1;
        }
        return 0;
    }

    private void enqueueTierReward(long runId, DamageEntry e, int tier, boolean lastHitBonus) {
        int chestId;
        long gold;
        int gem = 0;
        int skhShard = 0;
        int bt4Shard = 0;
        switch (tier) {
            case 4:
                chestId = ITEM_CHEST_LEGEND;
                gold = 50_000_000L;
                gem = 250;
                skhShard = 2;
                bt4Shard = 1;
                break;
            case 3:
                chestId = ITEM_CHEST_GOLD;
                gold = 50_000_000L;
                gem = 100;
                skhShard = 2;
                break;
            case 2:
                chestId = ITEM_CHEST_SILVER;
                gold = 50_000_000L;
                skhShard = 1;
                break;
            default:
                chestId = ITEM_CHEST_BRONZE;
                gold = 20_000_000L;
                break;
        }
        if (lastHitBonus) {
            gem += LAST_HIT_BONUS_GEM;
        }
        Integer pid = (e.playerId > 0L && e.playerId <= Integer.MAX_VALUE) ? (int) e.playerId : null;
        String baseRef = "WB_" + runId + "_" + e.playerId;

        RewardInboxDAO.enqueueReward(
                e.accountId, pid, "EVENT", baseRef + "_CHEST",
                "Đại Chiến Liên Khu Tier " + tier,
                chestId, 1, "[[30,1]]",
                gold, gem, 0, 0, null
        );
        RewardInboxDAO.enqueueReward(
                e.accountId, pid, "EVENT", baseRef + "_CODEX",
                "Đại Chiến Liên Khu — Xu Codex",
                ITEM_CODEX_COIN, 50, "[[30,1]]",
                0L, 0, 0, 0, null
        );
        if (skhShard > 0) {
            RewardInboxDAO.enqueueReward(
                    e.accountId, pid, "EVENT", baseRef + "_SKH",
                    "Đại Chiến Liên Khu — Mảnh BH SKH",
                    ITEM_SHARD_BH_SKH, skhShard, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
        }
        if (bt4Shard > 0) {
            RewardInboxDAO.enqueueReward(
                    e.accountId, pid, "EVENT", baseRef + "_BT4",
                    "Đại Chiến Liên Khu — Mảnh BH BT4",
                    ITEM_SHARD_BH_BT4, bt4Shard, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
        }
        Player onlinePl = Client.gI().getPlayer(e.playerId);
        if (onlinePl != null) {
            Service.gI().sendThongBao(onlinePl, "Đại Chiến Liên Khu kết thúc! Bạn đạt Tier " + tier
                    + (lastHitBonus ? " (+20 Ngọc Last-Hit)" : "") + ". Quà đã vào Hộp Thư!");
        }
    }

    public String formatStatus() {
        if (!isEnabled()) {
            return "Đại Chiến Liên Khu hiện đang tạm tắt.";
        }
        if (!active.get() || activeBoss == null) {
            return "Hiện không có Đại Chiến Liên Khu. Lịch mở: Thứ 3, Thứ 5, Chủ Nhật (20:30–21:00).";
        }
        long pool = totalPoolHp.get();
        long rem = remainingGlobalHp.get();
        int pct = pool > 0L ? (int) Math.round(rem * 100.0 / pool) : 0;
        return "Đại Chiến Liên Khu: " + activeBoss.name + " (Map " + activeMapId + ", " + activeZones.get() + " khu)\n"
                + "- HP còn: " + pct + "% (" + getRemainingBars() + "/" + totalBars.get() + " thanh, mỗi thanh <= 2B)\n"
                + "- Khiên Phase: " + (isShieldActive() ? ("ĐANG BẬT (" + shieldHitsRemaining.get() + " đòn còn lại)") : "Đang mở")
                + " | Đã phá: " + nextPhaseIndex.get() + "/" + PHASE_THRESHOLDS_PCT.length + "\n"
                + "- Người tham gia: " + contributions.size();
    }

    // =========================================================================
    // DB Persistence (world_boss_runs, world_boss_contributions)
    // =========================================================================
    private long insertRunRecord(WorldBossTemplate boss, int mapId, int online, int bars, long poolHp) {
        final String sql = "INSERT INTO world_boss_runs "
                + "(boss_id, boss_name, map_id, online_players, total_bars, bar_hp, total_hp_target, remaining_hp, status, started_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', ?)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, boss.bossId);
            ps.setString(2, boss.name);
            ps.setInt(3, mapId);
            ps.setInt(4, online);
            ps.setInt(5, Math.min(255, Math.max(1, bars)));
            ps.setInt(6, BAR_HP);
            ps.setLong(7, poolHp);
            ps.setLong(8, poolHp);
            ps.setTimestamp(9, new Timestamp(System.currentTimeMillis()));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        } catch (Exception e) {
            Logger.error("WorldBossCoopService.insertRunRecord error: " + e.getMessage() + "\n");
        }
        return -1L;
    }

    private void updateRunFinished(long runId, long remainingHp, String status, long lastHitPid) {
        final String sql = "UPDATE world_boss_runs "
                + "SET remaining_hp = ?, status = ?, last_hit_player_id = ?, ended_at = NOW() "
                + "WHERE run_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, Math.max(0L, remainingHp));
            ps.setString(2, status);
            if (lastHitPid > 0L) {
                ps.setLong(3, lastHitPid);
            } else {
                ps.setNull(3, java.sql.Types.BIGINT);
            }
            ps.setLong(4, runId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("WorldBossCoopService.updateRunFinished error: " + e.getMessage() + "\n");
        }
    }

    private void persistContribution(long runId, DamageEntry e, int tier) {
        final String sql = "INSERT INTO world_boss_contributions "
                + "(run_id, player_id, player_name, total_damage, valid_hits, active_seconds, tier, reward_sent) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE total_damage = VALUES(total_damage), valid_hits = VALUES(valid_hits), "
                + "active_seconds = VALUES(active_seconds), tier = VALUES(tier), reward_sent = VALUES(reward_sent)";
        int activeSec = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (e.lastHitAtMs - e.firstHitAtMs) / 1000L));
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, runId);
            ps.setLong(2, e.playerId);
            ps.setString(3, e.playerName.length() > 64 ? e.playerName.substring(0, 64) : e.playerName);
            ps.setLong(4, Math.max(0L, e.totalDamage.get()));
            ps.setInt(5, Math.max(0, e.validHits.get()));
            ps.setInt(6, activeSec);
            ps.setInt(7, Math.max(0, Math.min(4, tier)));
            ps.setInt(8, tier > 0 ? 1 : 0);
            ps.executeUpdate();
        } catch (Exception ex) {
            Logger.error("WorldBossCoopService.persistContribution error: " + ex.getMessage() + "\n");
        }
    }

    private final java.util.List<boss.SprintEventBoss> spawnedEntities = new java.util.concurrent.CopyOnWriteArrayList<>();

    private int spawnWorldBossEntities(WorldBossTemplate tpl, int mapId, int zoneCount) {
        despawnWorldBossEntities();
        try {
            map.Map m = map.service.MapService.gI().getMapById(mapId);
            if (m == null || m.zones == null || m.zones.isEmpty()) {
                return 0;
            }
            int limit = Math.max(1, Math.min(zoneCount, Math.min(m.zones.size(), MAX_SPAWN_ZONES)));
            for (int i = 0; i < limit; i++) {
                map.Zone z = m.zones.get(i);
                boss.SprintEventBoss entity = new boss.SprintEventBoss(
                        boss.SprintEventBoss.Mode.WORLD_BOSS,
                        tpl.bossId,
                        tpl.name,
                        z,
                        BAR_HP,
                        150_000,
                        (int) Math.round(tpl.defMitPct),
                        (int) Math.round(tpl.dodgePct),
                        0,
                        RAW_DAMAGE_CAP,
                        -1
                );
                spawnedEntities.add(entity);
            }
            return limit;
        } catch (Exception e) {
            Logger.error("WorldBossCoopService.spawnWorldBossEntities error: " + e.getMessage() + "\n");
            return 0;
        }
    }

    private void despawnWorldBossEntities() {
        for (boss.SprintEventBoss e : spawnedEntities) {
            try {
                if (e != null) {
                    e.despawnCleanly();
                }
            } catch (Exception ignored) {
            }
        }
        spawnedEntities.clear();
    }

    public void shutdown() {
        despawnWorldBossEntities();
        scheduler.shutdownNow();
        finishExecutor.shutdown();
    }
}
