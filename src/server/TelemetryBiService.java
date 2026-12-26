package server;

import database.SecurityAuditDAO;
import event.EventManager;
import player.Player;
import utils.Logger;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.LongAdder;

/**
 * Dich vu Telemetry & BI Rollup zero-overhead (FEATURE_TELEMETRY_BI).
 * - ZERO ghi DB dong bo trong combat loop: moi bo dem dung LongAdder lock-free trong RAM.
 * - Daemon ScheduledExecutorService flush batch UPSERT moi 60s & danh gia canh bao moi 5 phut.
 * - Khop chinh xac 7 bang BI trong docs/research/20_PLAYER_TELEMETRY_AND_ADMIN_BI_SPEC.md:
 *   player_retention_daily, economy_daily_snapshot, boss_activity_hourly,
 *   feature_usage_daily, cohort_retention_summary, bi_alert_rules, bi_alert_history.
 * - Tich hop OpsAlertNotifier cho canh bao AMBER/RED co cooldown.
 */
public final class TelemetryBiService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long TV_GOLD_EQUIV = 37_000_000L;
    private static final long POWER_GATE_15B = 15_000_000_000L;
    private static final int MAX_BUFFERED_PLAYERS = 20_000;
    private static final int MAX_BUFFERED_BOSS_BUCKETS = 512;

    // Economy flow keys (zero-contention LongAdder)
    public static final String FLOW_GOLD_FAUCET_MOB = "gold_faucet_mob";
    public static final String FLOW_GOLD_FAUCET_QUEST = "gold_faucet_quest";
    public static final String FLOW_GOLD_FAUCET_OTHER = "gold_faucet_other";
    public static final String FLOW_TV_FAUCET_BOSS = "tv_faucet_boss";
    public static final String FLOW_TV_FAUCET_EVENT = "tv_faucet_event";
    public static final String FLOW_TV_FAUCET_SUSPICIOUS = "tv_faucet_suspicious";
    public static final String FLOW_GEM_FAUCET_TOTAL = "gem_faucet_total";
    public static final String FLOW_GOLD_SINK_COMBINE = "gold_sink_combine";
    public static final String FLOW_GOLD_SINK_ASCENSION = "gold_sink_ascension";
    public static final String FLOW_GOLD_SINK_CONSIGN_TAX = "gold_sink_consign_tax";
    public static final String FLOW_GOLD_SINK_BLACK_MARKET = "gold_sink_black_market";
    public static final String FLOW_TV_SINK_PET2 = "tv_sink_pet2";
    public static final String FLOW_TV_SINK_BLACK_MARKET = "tv_sink_black_market";
    public static final String FLOW_TV_SINK_CONSIGN_TAX = "tv_sink_consign_tax";
    public static final String FLOW_GEM_SINK_TOTAL = "gem_sink_total";
    public static final String FLOW_RUBY_SINK_BM = "ruby_sink_bm";

    // Must be declared AFTER VN_ZONE so currentDay = LocalDate.now(VN_ZONE) sees non-null VN_ZONE.
    private static final TelemetryBiService INSTANCE = new TelemetryBiService();

    public static TelemetryBiService gI() {
        return INSTANCE;
    }

    private final ConcurrentHashMap<String, LongAdder> econCounters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, BossHourAccumulator> bossBuckets = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<BossHourAccumulator> pendingBossFlushes = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<String, FeatureDayAccumulator> featureBuckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, PlayerRetentionAccumulator> retentionBuckets = new ConcurrentHashMap<>();
    private final LongAdder droppedSnapshots = new LongAdder();
    private final Object flushLock = new Object();
    private volatile LocalDate currentDay = LocalDate.now(VN_ZONE);

    private final ConcurrentHashMap<String, Long> alertCooldowns = new ConcurrentHashMap<>();
    private final AtomicBoolean schedulerStarted = new AtomicBoolean(false);
    private ScheduledExecutorService scheduler;

    private TelemetryBiService() {
    }

    private static final class BossHourAccumulator {
        final LocalDateTime bucketHour;
        final int bossId;
        volatile String bossName;
        volatile int mapId;
        final LongAdder spawns = new LongAdder();
        final LongAdder kills = new LongAdder();
        final LongAdder totalTtkSec = new LongAdder();
        final LongAdder killsClassicA = new LongAdder();
        final LongAdder killsMidlateB = new LongAdder();
        final LongAdder killsThd4p = new LongAdder();
        final LongAdder killsThd5p = new LongAdder();
        final LongAdder rareDrops = new LongAdder();
        final LongAdder tvDropped = new LongAdder();

        BossHourAccumulator(LocalDateTime bucketHour, int bossId, String bossName, int mapId) {
            this.bucketHour = bucketHour;
            this.bossId = bossId;
            this.bossName = truncate(bossName, 80);
            this.mapId = mapId;
        }
    }

    private static final class FeatureDayAccumulator {
        final Set<Integer> users = ConcurrentHashMap.newKeySet();
        final LongAdder txCount = new LongAdder();
        final LongAdder goldSunk = new LongAdder();
        final LongAdder tvSunk = new LongAdder();
        final LongAdder gemSunk = new LongAdder();
    }

    private static final class PlayerRetentionAccumulator {
        final int accountId;
        volatile LocalDate cohortDate;
        volatile String payerTier = "F2P";
        final LongAdder activeMinutes = new LongAdder();
        final LongAdder sessionCount = new LongAdder();
        volatile long maxPowerSnap;
        volatile int maxTaskId;
        volatile boolean inClan;
        volatile boolean reached15b;
        volatile int thdPieces;
        volatile int newbieDayMask;
        volatile String ipHash = "";

        PlayerRetentionAccumulator(int accountId, LocalDate cohortDate) {
            this.accountId = accountId;
            this.cohortDate = cohortDate;
        }
    }

    // =========================================================================
    // SCHEDULER LIFECYCLE (DAEMON THREADS)
    // =========================================================================

    public void startSchedulers() {
        if (!schedulerStarted.compareAndSet(false, true)) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "telemetry-bi-flusher");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::safeFlushTick, 60L, 60L, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::safeAlertTick, 300L, 300L, TimeUnit.SECONDS);
    }

    public void shutdown() {
        try {
            flushAllNow();
        } catch (Exception ignored) {
        }
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    private void safeFlushTick() {
        if (!EventManager.FEATURE_TELEMETRY_BI) {
            return;
        }
        try {
            flushAllNow();
        } catch (Exception e) {
            Logger.warning("[TelemetryBiService] flush tick error: " + e.getMessage() + "\n");
        }
    }

    private void safeAlertTick() {
        if (!EventManager.FEATURE_TELEMETRY_BI) {
            return;
        }
        try {
            evaluateAlerts();
        } catch (Exception e) {
            Logger.warning("[TelemetryBiService] alert tick error: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // LOCK-FREE HOT-PATH RECORDERS (~5ns, ZERO DB I/O)
    // =========================================================================

    public void addFlow(String metricKey, long delta) {
        if (!EventManager.FEATURE_TELEMETRY_BI || metricKey == null || delta <= 0L) {
            return;
        }
        econCounters.computeIfAbsent(metricKey, k -> new LongAdder()).add(delta);
    }

    public void recordBossSpawn(int bossId, String bossName, int mapId) {
        if (!EventManager.FEATURE_TELEMETRY_BI) {
            return;
        }
        BossHourAccumulator acc = getOrCreateBossBucket(bossId, bossName, mapId);
        if (acc != null) {
            acc.spawns.increment();
        }
    }

    public void recordBossKill(int bossId, String bossName, int mapId, long ttkSec,
            int killerThdPieces, int rareDrops, int tvDropped) {
        if (!EventManager.FEATURE_TELEMETRY_BI) {
            return;
        }
        BossHourAccumulator acc = getOrCreateBossBucket(bossId, bossName, mapId);
        if (acc == null) {
            return;
        }
        acc.kills.increment();
        if (ttkSec > 0L) {
            acc.totalTtkSec.add(ttkSec);
        }
        if (killerThdPieces >= 5) {
            acc.killsThd5p.increment();
        } else if (killerThdPieces == 4) {
            acc.killsThd4p.increment();
        } else if (killerThdPieces >= 1) {
            acc.killsMidlateB.increment();
        } else {
            acc.killsClassicA.increment();
        }
        if (rareDrops > 0) {
            acc.rareDrops.add(rareDrops);
        }
        if (tvDropped > 0) {
            acc.tvDropped.add(tvDropped);
        }
    }

    public void recordFeatureUsage(String featureKey, int accountId, long goldSunk, int tvSunk, int gemSunk) {
        if (!EventManager.FEATURE_TELEMETRY_BI || featureKey == null || accountId <= 0) {
            return;
        }
        FeatureDayAccumulator acc = featureBuckets.computeIfAbsent(featureKey, k -> new FeatureDayAccumulator());
        acc.users.add(accountId);
        acc.txCount.increment();
        if (goldSunk > 0L) {
            acc.goldSunk.add(goldSunk);
        }
        if (tvSunk > 0) {
            acc.tvSunk.add(tvSunk);
        }
        if (gemSunk > 0) {
            acc.gemSunk.add(gemSunk);
        }
    }

    public void recordPlayerSnapshot(Player player, LocalDate cohortDate, int addActiveMin,
            boolean isNewSession, int thdPieces, int newbieDayMask) {
        if (!EventManager.FEATURE_TELEMETRY_BI || player == null || !player.isPl()
                || player.isBot || player.session == null || player.session.userId <= 0) {
            return;
        }
        int accountId = player.session.userId;
        if (!retentionBuckets.containsKey(accountId) && retentionBuckets.size() >= MAX_BUFFERED_PLAYERS) {
            droppedSnapshots.increment();
            return;
        }
        LocalDate safeCohort = cohortDate != null ? cohortDate : LocalDate.now(VN_ZONE);
        PlayerRetentionAccumulator acc = retentionBuckets.computeIfAbsent(
                accountId, k -> new PlayerRetentionAccumulator(accountId, safeCohort));
        if (addActiveMin > 0) {
            acc.activeMinutes.add(addActiveMin);
        }
        if (isNewSession) {
            acc.sessionCount.increment();
        }
        long power = player.nPoint != null ? player.nPoint.power : 0L;
        if (power > acc.maxPowerSnap) {
            acc.maxPowerSnap = power;
        }
        if (power >= POWER_GATE_15B) {
            acc.reached15b = true;
        }
        int taskId = (player.playerTask != null && player.playerTask.taskMain != null)
                ? player.playerTask.taskMain.id : 0;
        if (taskId > acc.maxTaskId) {
            acc.maxTaskId = taskId;
        }
        if (player.clan != null) {
            acc.inClan = true;
        }
        if (thdPieces > acc.thdPieces) {
            acc.thdPieces = Math.min(5, thdPieces);
        }
        acc.newbieDayMask |= (newbieDayMask & 0x7F);
        acc.payerTier = classifyPayerTier(player.session.tongnap);
        if (acc.ipHash.isEmpty()) {
            acc.ipHash = SecurityAuditDAO.hashIp(player.session.ipAddress);
        }
    }

    public long getDroppedSnapshotCount() {
        return droppedSnapshots.sum();
    }

    public String getHealthStats() {
        return "TelemetryBI{enabled=" + EventManager.FEATURE_TELEMETRY_BI
                + ", econKeys=" + econCounters.size()
                + ", bossBuckets=" + bossBuckets.size()
                + ", featureKeys=" + featureBuckets.size()
                + ", retentionPlayers=" + retentionBuckets.size()
                + ", dropped=" + droppedSnapshots.sum() + "}";
    }

    // =========================================================================
    // BATCH ASYNC FLUSHERS (EXACT 7 BI TABLES)
    // =========================================================================

    public void flushAllNow() {
        synchronized (flushLock) {
            LocalDate today = LocalDate.now(VN_ZONE);
            LocalDate activeDay = currentDay;
            boolean dayRolled = !today.equals(activeDay);
            LocalDate targetDay = dayRolled ? activeDay : today;
            try (Connection con = DBConnecter.getConnectionServer()) {
                flushEconomyCounters(con, targetDay);
                flushBossActivityHourly(con);
                flushFeatureUsageDaily(con, targetDay);
                flushPlayerRetentionDaily(con, targetDay);
                if (dayRolled) {
                    retentionBuckets.clear();
                    for (FeatureDayAccumulator f : featureBuckets.values()) {
                        f.users.clear();
                    }
                    currentDay = today;
                }
            } catch (Exception e) {
                droppedSnapshots.increment();
                Logger.warning("[TelemetryBiService] flushAllNow error: " + e.getMessage() + "\n");
            }
        }
    }

    private void flushEconomyCounters(Connection con, LocalDate snapDate) throws Exception {
        if (econCounters.isEmpty()) {
            return;
        }
        Map<String, Long> drained = new HashMap<>();
        econCounters.forEach((k, adder) -> {
            long val = adder.sumThenReset();
            if (val > 0L) {
                drained.put(k, val);
            }
        });
        if (drained.isEmpty()) {
            return;
        }

        final String sql = "INSERT INTO economy_daily_snapshot "
                + "(snap_date, cohort, gold_faucet_mob, gold_faucet_quest, gold_faucet_other, "
                + "tv_faucet_boss, tv_faucet_event, tv_faucet_suspicious, gem_faucet_total, "
                + "gold_sink_combine, gold_sink_ascension, gold_sink_consign_tax, gold_sink_black_market, "
                + "tv_sink_pet2, tv_sink_black_market, tv_sink_consign_tax, gem_sink_total, ruby_sink_bm) "
                + "VALUES (?, 'ALL', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "gold_faucet_mob = gold_faucet_mob + VALUES(gold_faucet_mob), "
                + "gold_faucet_quest = gold_faucet_quest + VALUES(gold_faucet_quest), "
                + "gold_faucet_other = gold_faucet_other + VALUES(gold_faucet_other), "
                + "tv_faucet_boss = tv_faucet_boss + VALUES(tv_faucet_boss), "
                + "tv_faucet_event = tv_faucet_event + VALUES(tv_faucet_event), "
                + "tv_faucet_suspicious = tv_faucet_suspicious + VALUES(tv_faucet_suspicious), "
                + "gem_faucet_total = gem_faucet_total + VALUES(gem_faucet_total), "
                + "gold_sink_combine = gold_sink_combine + VALUES(gold_sink_combine), "
                + "gold_sink_ascension = gold_sink_ascension + VALUES(gold_sink_ascension), "
                + "gold_sink_consign_tax = gold_sink_consign_tax + VALUES(gold_sink_consign_tax), "
                + "gold_sink_black_market = gold_sink_black_market + VALUES(gold_sink_black_market), "
                + "tv_sink_pet2 = tv_sink_pet2 + VALUES(tv_sink_pet2), "
                + "tv_sink_black_market = tv_sink_black_market + VALUES(tv_sink_black_market), "
                + "tv_sink_consign_tax = tv_sink_consign_tax + VALUES(tv_sink_consign_tax), "
                + "gem_sink_total = gem_sink_total + VALUES(gem_sink_total), "
                + "ruby_sink_bm = ruby_sink_bm + VALUES(ruby_sink_bm)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(snapDate));
            ps.setLong(2, drained.getOrDefault(FLOW_GOLD_FAUCET_MOB, 0L));
            ps.setLong(3, drained.getOrDefault(FLOW_GOLD_FAUCET_QUEST, 0L));
            ps.setLong(4, drained.getOrDefault(FLOW_GOLD_FAUCET_OTHER, 0L));
            ps.setInt(5, safeInt(drained.getOrDefault(FLOW_TV_FAUCET_BOSS, 0L)));
            ps.setInt(6, safeInt(drained.getOrDefault(FLOW_TV_FAUCET_EVENT, 0L)));
            ps.setInt(7, safeInt(drained.getOrDefault(FLOW_TV_FAUCET_SUSPICIOUS, 0L)));
            ps.setInt(8, safeInt(drained.getOrDefault(FLOW_GEM_FAUCET_TOTAL, 0L)));
            ps.setLong(9, drained.getOrDefault(FLOW_GOLD_SINK_COMBINE, 0L));
            ps.setLong(10, drained.getOrDefault(FLOW_GOLD_SINK_ASCENSION, 0L));
            ps.setLong(11, drained.getOrDefault(FLOW_GOLD_SINK_CONSIGN_TAX, 0L));
            ps.setLong(12, drained.getOrDefault(FLOW_GOLD_SINK_BLACK_MARKET, 0L));
            ps.setInt(13, safeInt(drained.getOrDefault(FLOW_TV_SINK_PET2, 0L)));
            ps.setInt(14, safeInt(drained.getOrDefault(FLOW_TV_SINK_BLACK_MARKET, 0L)));
            ps.setInt(15, safeInt(drained.getOrDefault(FLOW_TV_SINK_CONSIGN_TAX, 0L)));
            ps.setInt(16, safeInt(drained.getOrDefault(FLOW_GEM_SINK_TOTAL, 0L)));
            ps.setInt(17, safeInt(drained.getOrDefault(FLOW_RUBY_SINK_BM, 0L)));
            ps.executeUpdate();
        } catch (Exception e) {
            // Restore drained metrics so transient SQL failures do not drop counters
            drained.forEach((k, v) -> econCounters.computeIfAbsent(k, ignored -> new LongAdder()).add(v));
            throw e;
        }
    }

    private void flushBossActivityHourly(Connection con) throws Exception {
        if (bossBuckets.isEmpty() && pendingBossFlushes.isEmpty()) {
            return;
        }
        final String sql = "INSERT INTO boss_activity_hourly "
                + "(bucket_hour, boss_id, boss_name, map_id, spawns, kills, avg_ttk_sec, p50_ttk_sec, "
                + "kills_classic_a, kills_midlate_b, kills_thd_4p, kills_thd_5p, rare_drops_count, tv_457_dropped) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "spawns = spawns + VALUES(spawns), "
                + "avg_ttk_sec = IF((kills + VALUES(kills)) > 0, "
                + "((avg_ttk_sec * kills) + (VALUES(avg_ttk_sec) * VALUES(kills))) / (kills + VALUES(kills)), 0), "
                + "kills = kills + VALUES(kills), "
                + "kills_classic_a = kills_classic_a + VALUES(kills_classic_a), "
                + "kills_midlate_b = kills_midlate_b + VALUES(kills_midlate_b), "
                + "kills_thd_4p = kills_thd_4p + VALUES(kills_thd_4p), "
                + "kills_thd_5p = kills_thd_5p + VALUES(kills_thd_5p), "
                + "rare_drops_count = rare_drops_count + VALUES(rare_drops_count), "
                + "tv_457_dropped = tv_457_dropped + VALUES(tv_457_dropped)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int count = 0;
            BossHourAccumulator prev;
            while ((prev = pendingBossFlushes.poll()) != null) {
                if (addBossBucketBatch(ps, prev)) {
                    count++;
                }
            }
            for (Map.Entry<Integer, BossHourAccumulator> e : bossBuckets.entrySet()) {
                if (addBossBucketBatch(ps, e.getValue())) {
                    count++;
                }
            }
            if (count > 0) {
                ps.executeBatch();
            }
        }
    }

    private static boolean addBossBucketBatch(PreparedStatement ps, BossHourAccumulator b) throws Exception {
        long sp = b.spawns.sumThenReset();
        long kl = b.kills.sumThenReset();
        long totTtk = b.totalTtkSec.sumThenReset();
        long cA = b.killsClassicA.sumThenReset();
        long cB = b.killsMidlateB.sumThenReset();
        long t4 = b.killsThd4p.sumThenReset();
        long t5 = b.killsThd5p.sumThenReset();
        long rd = b.rareDrops.sumThenReset();
        long tv = b.tvDropped.sumThenReset();
        if (sp == 0L && kl == 0L && rd == 0L && tv == 0L) {
            return false;
        }
        double avgTtk = kl > 0L ? (double) totTtk / (double) kl : 0.0;
        ps.setTimestamp(1, Timestamp.valueOf(b.bucketHour));
        ps.setInt(2, b.bossId);
        ps.setString(3, b.bossName);
        ps.setInt(4, b.mapId);
        ps.setInt(5, safeInt(sp));
        ps.setInt(6, safeInt(kl));
        ps.setBigDecimal(7, BigDecimal.valueOf(Math.round(avgTtk * 10.0) / 10.0));
        ps.setBigDecimal(8, BigDecimal.valueOf(Math.round(avgTtk * 10.0) / 10.0));
        ps.setInt(9, safeInt(cA));
        ps.setInt(10, safeInt(cB));
        ps.setInt(11, safeInt(t4));
        ps.setInt(12, safeInt(t5));
        ps.setInt(13, safeInt(rd));
        ps.setInt(14, safeInt(tv));
        ps.addBatch();
        return true;
    }

    private void flushFeatureUsageDaily(Connection con, LocalDate statDate) throws Exception {
        if (featureBuckets.isEmpty()) {
            return;
        }
        final String sql = "INSERT INTO feature_usage_daily "
                + "(stat_date, feature_key, is_enabled, dau_eligible, dau_users, adoption_pct, "
                + "tx_count, gold_sunk, tv_sunk, gem_sunk) "
                + "VALUES (?, ?, 1, 0, ?, 0.00, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "dau_users = GREATEST(dau_users, VALUES(dau_users)), "
                + "tx_count = tx_count + VALUES(tx_count), "
                + "gold_sunk = gold_sunk + VALUES(gold_sunk), "
                + "tv_sunk = tv_sunk + VALUES(tv_sunk), "
                + "gem_sunk = gem_sunk + VALUES(gem_sunk)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int count = 0;
            for (Map.Entry<String, FeatureDayAccumulator> e : featureBuckets.entrySet()) {
                FeatureDayAccumulator f = e.getValue();
                int dauUsers = f.users.size();
                long tx = f.txCount.sumThenReset();
                long g = f.goldSunk.sumThenReset();
                long tv = f.tvSunk.sumThenReset();
                long gem = f.gemSunk.sumThenReset();
                if (dauUsers == 0 && tx == 0L) {
                    continue;
                }
                ps.setDate(1, Date.valueOf(statDate));
                ps.setString(2, truncate(e.getKey(), 64));
                ps.setInt(3, dauUsers);
                ps.setInt(4, safeInt(tx));
                ps.setLong(5, g);
                ps.setInt(6, safeInt(tv));
                ps.setInt(7, safeInt(gem));
                ps.addBatch();
                count++;
            }
            if (count > 0) {
                ps.executeBatch();
            }
        }
    }

    private void flushPlayerRetentionDaily(Connection con, LocalDate activityDate) throws Exception {
        if (retentionBuckets.isEmpty()) {
            return;
        }
        final String sql = "INSERT INTO player_retention_daily "
                + "(activity_date, account_id, cohort_date, days_since_signup, payer_tier, "
                + "active_minutes, session_count, max_power_snap, max_task_id, in_clan, "
                + "reached_15b, skh_thd_pieces, newbie_day_mask, ip_hash) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "payer_tier = VALUES(payer_tier), "
                + "active_minutes = active_minutes + VALUES(active_minutes), "
                + "session_count = session_count + VALUES(session_count), "
                + "max_power_snap = GREATEST(max_power_snap, VALUES(max_power_snap)), "
                + "max_task_id = GREATEST(max_task_id, VALUES(max_task_id)), "
                + "in_clan = GREATEST(in_clan, VALUES(in_clan)), "
                + "reached_15b = GREATEST(reached_15b, VALUES(reached_15b)), "
                + "skh_thd_pieces = GREATEST(skh_thd_pieces, VALUES(skh_thd_pieces)), "
                + "newbie_day_mask = (newbie_day_mask | VALUES(newbie_day_mask))";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int count = 0;
            for (Map.Entry<Integer, PlayerRetentionAccumulator> e : retentionBuckets.entrySet()) {
                PlayerRetentionAccumulator r = e.getValue();
                long mins = r.activeMinutes.sumThenReset();
                long sess = r.sessionCount.sumThenReset();
                int daysSince = (int) Math.max(0L, ChronoUnit.DAYS.between(r.cohortDate, activityDate));
                ps.setDate(1, Date.valueOf(activityDate));
                ps.setInt(2, r.accountId);
                ps.setDate(3, Date.valueOf(r.cohortDate));
                ps.setInt(4, Math.min(65535, daysSince));
                ps.setString(5, r.payerTier);
                ps.setInt(6, safeInt(mins));
                ps.setInt(7, safeInt(sess));
                ps.setLong(8, r.maxPowerSnap);
                ps.setInt(9, r.maxTaskId);
                ps.setInt(10, r.inClan ? 1 : 0);
                ps.setInt(11, r.reached15b ? 1 : 0);
                ps.setInt(12, r.thdPieces);
                ps.setInt(13, r.newbieDayMask);
                ps.setString(14, r.ipHash);
                ps.addBatch();
                count++;
            }
            if (count > 0) {
                ps.executeBatch();
            }
        }
    }

    // =========================================================================
    // DAILY ROLLUP (cohort_retention_summary & economy_daily_snapshot health)
    // =========================================================================

    public void runDailyCohortRollup(LocalDate refDate) {
        if (!EventManager.FEATURE_TELEMETRY_BI) {
            return;
        }
        LocalDate safeRef = refDate != null ? refDate : LocalDate.now(VN_ZONE);
        final String sql = "INSERT INTO cohort_retention_summary "
                + "(cohort_date, payer_tier, cohort_size, d1_retained, d3_retained, d7_retained, "
                + "d14_retained, d30_retained, reached_15b_d7) "
                + "SELECT base.cohort_date, 'ALL', COUNT(*), "
                + "SUM(CASE WHEN EXISTS (SELECT 1 FROM player_retention_daily r "
                + "WHERE r.account_id = base.account_id AND r.days_since_signup = 1) THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN EXISTS (SELECT 1 FROM player_retention_daily r "
                + "WHERE r.account_id = base.account_id AND r.days_since_signup = 3) THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN EXISTS (SELECT 1 FROM player_retention_daily r "
                + "WHERE r.account_id = base.account_id AND r.days_since_signup = 7) THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN EXISTS (SELECT 1 FROM player_retention_daily r "
                + "WHERE r.account_id = base.account_id AND r.days_since_signup = 14) THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN EXISTS (SELECT 1 FROM player_retention_daily r "
                + "WHERE r.account_id = base.account_id AND r.days_since_signup = 30) THEN 1 ELSE 0 END), "
                + "SUM(CASE WHEN EXISTS (SELECT 1 FROM player_retention_daily r "
                + "WHERE r.account_id = base.account_id AND r.days_since_signup <= 7 AND r.reached_15b = 1) THEN 1 ELSE 0 END) "
                + "FROM (SELECT DISTINCT account_id, cohort_date FROM player_retention_daily "
                + "WHERE days_since_signup = 0 AND cohort_date BETWEEN DATE_SUB(?, INTERVAL 60 DAY) AND ?) base "
                + "GROUP BY base.cohort_date "
                + "ON DUPLICATE KEY UPDATE "
                + "cohort_size = VALUES(cohort_size), d1_retained = VALUES(d1_retained), "
                + "d3_retained = VALUES(d3_retained), d7_retained = VALUES(d7_retained), "
                + "d14_retained = VALUES(d14_retained), d30_retained = VALUES(d30_retained), "
                + "reached_15b_d7 = VALUES(reached_15b_d7)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(safeRef));
            ps.setDate(2, Date.valueOf(safeRef));
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.warning("[TelemetryBiService] runDailyCohortRollup error: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // ALERT EVALUATOR (bi_alert_rules -> bi_alert_history + OpsAlertNotifier)
    // =========================================================================

    public void evaluateAlerts() {
        if (!EventManager.FEATURE_TELEMETRY_BI) {
            return;
        }
        final String ruleSql = "SELECT metric_key, label_vi, comparator, amber_min, amber_max, "
                + "red_min, red_max, cooldown_sec, channel FROM bi_alert_rules WHERE enabled = 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(ruleSql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String key = rs.getString("metric_key");
                String label = rs.getString("label_vi");
                String comparator = rs.getString("comparator");
                Double amberMin = getNullableDouble(rs, "amber_min");
                Double amberMax = getNullableDouble(rs, "amber_max");
                Double redMin = getNullableDouble(rs, "red_min");
                Double redMax = getNullableDouble(rs, "red_max");
                int cooldownSec = Math.max(60, rs.getInt("cooldown_sec"));
                String channel = rs.getString("channel");

                Double observed = fetchLatestMetricValue(con, key);
                if (observed == null) {
                    continue;
                }
                String severity = classifySeverity(comparator, observed, amberMin, amberMax, redMin, redMax);
                if (!"AMBER".equals(severity) && !"RED".equals(severity)) {
                    continue;
                }
                if (!tryAcquireAlertCooldown(key, cooldownSec * 1000L)) {
                    continue;
                }
                String summary = label + ": " + observed;
                recordAlertHistory(con, key, severity, observed, comparator, summary,
                        "Kiểm tra tab BI Analytics & nhật ký vận hành", channel);
                if (channel != null && !"NONE".equalsIgnoreCase(channel)) {
                    OpsAlertNotifier.notifyAsync("BI:" + key, severity, "[" + severity + "] " + label,
                            summary, cooldownSec * 1000L);
                }
            }
        } catch (Exception e) {
            Logger.warning("[TelemetryBiService] evaluateAlerts error: " + e.getMessage() + "\n");
        }
    }

    private Double fetchLatestMetricValue(Connection con, String metricKey) throws Exception {
        if ("ECON_D90_D15_LIQ37M".equals(metricKey)) {
            final String sql = "SELECT ratio_vs_d15_liq37m FROM economy_daily_snapshot "
                    + "WHERE cohort = 'ALL' AND ratio_vs_d15_liq37m IS NOT NULL "
                    + "ORDER BY snap_date DESC LIMIT 1";
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : null;
            }
        }
        if ("ECON_TV_MINT_SPIKE_PCT".equals(metricKey)) {
            final String sql = "SELECT tv_faucet_suspicious FROM economy_daily_snapshot "
                    + "WHERE cohort = 'ALL' ORDER BY snap_date DESC LIMIT 1";
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : null;
            }
        }
        if ("BOSS_THD5P_SHARE_PCT".equals(metricKey)) {
            final String sql = "SELECT IF(SUM(kills) > 0, 100.0 * SUM(kills_thd_5p) / SUM(kills), 0) "
                    + "FROM boss_activity_hourly WHERE bucket_hour >= DATE_SUB(NOW(), INTERVAL 24 HOUR)";
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : null;
            }
        }
        if ("RETENTION_D1_PCT".equals(metricKey)) {
            final String sql = "SELECT IF(cohort_size > 0, 100.0 * d1_retained / cohort_size, NULL) "
                    + "FROM cohort_retention_summary WHERE payer_tier = 'ALL' "
                    + "ORDER BY cohort_date DESC LIMIT 1";
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                return rs.next() ? getNullableDouble(rs, 1) : null;
            }
        }
        if ("RETENTION_D7_PCT".equals(metricKey)) {
            final String sql = "SELECT IF(cohort_size > 0, 100.0 * d7_retained / cohort_size, NULL) "
                    + "FROM cohort_retention_summary WHERE payer_tier = 'ALL' "
                    + "ORDER BY cohort_date DESC LIMIT 1";
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                return rs.next() ? getNullableDouble(rs, 1) : null;
            }
        }
        return null;
    }

    private void recordAlertHistory(Connection con, String key, String severity, double observed,
            String thresholdDesc, String summary, String suggestedAction, String dispatchedTo) {
        final String sql = "INSERT INTO bi_alert_history "
                + "(metric_key, severity, observed_value, threshold_desc, summary_vi, suggested_action, dispatched_to) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, truncate(key, 64));
            ps.setString(2, severity);
            ps.setBigDecimal(3, BigDecimal.valueOf(observed));
            ps.setString(4, truncate(thresholdDesc, 120));
            ps.setString(5, truncate(summary, 255));
            ps.setString(6, truncate(suggestedAction, 255));
            ps.setString(7, truncate(dispatchedTo == null ? "NONE" : dispatchedTo, 24));
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.warning("[TelemetryBiService] recordAlertHistory error: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // INTERNAL HELPERS
    // =========================================================================

    private BossHourAccumulator getOrCreateBossBucket(int bossId, String bossName, int mapId) {
        if (!bossBuckets.containsKey(bossId) && bossBuckets.size() >= MAX_BUFFERED_BOSS_BUCKETS) {
            droppedSnapshots.increment();
            return null;
        }
        LocalDateTime hour = LocalDateTime.now(VN_ZONE).truncatedTo(ChronoUnit.HOURS);
        return bossBuckets.compute(bossId, (k, existing) -> {
            if (existing != null && existing.bucketHour.equals(hour)) {
                return existing;
            }
            if (existing != null) {
                if (pendingBossFlushes.size() < MAX_BUFFERED_BOSS_BUCKETS * 2) {
                    pendingBossFlushes.add(existing);
                } else {
                    droppedSnapshots.increment();
                }
            }
            return new BossHourAccumulator(hour, bossId, bossName, mapId);
        });
    }

    private boolean tryAcquireAlertCooldown(String key, long cooldownMs) {
        long now = System.currentTimeMillis();
        Long last = alertCooldowns.get(key);
        if (last != null && now - last < cooldownMs) {
            return false;
        }
        alertCooldowns.put(key, now);
        return true;
    }

    private static String classifySeverity(String comparator, double v,
            Double aMin, Double aMax, Double rMin, Double rMax) {
        if ("LT".equalsIgnoreCase(comparator)) {
            if (rMin != null && v < rMin) {
                return "RED";
            }
            if (aMin != null && v < aMin) {
                return "AMBER";
            }
            return "INFO";
        }
        if ("OUTSIDE_RANGE".equalsIgnoreCase(comparator)) {
            if ((rMin != null && v < rMin) || (rMax != null && v > rMax)) {
                return "RED";
            }
            if ((aMin != null && v < aMin) || (aMax != null && v > aMax)) {
                return "AMBER";
            }
            return "INFO";
        }
        // Default GT
        if (rMax != null && v > rMax) {
            return "RED";
        }
        if (aMax != null && v > aMax) {
            return "AMBER";
        }
        return "INFO";
    }

    public static long computeLiq37m(long goldSupply, long tv457Supply) {
        return Math.max(0L, goldSupply) + Math.max(0L, tv457Supply) * TV_GOLD_EQUIV;
    }

    private static String classifyPayerTier(long tongnap) {
        if (tongnap >= 1_000_000L) {
            return "WHALE";
        }
        if (tongnap >= 1L) {
            return "DOLPHIN";
        }
        return "F2P";
    }

    private static Double getNullableDouble(ResultSet rs, String col) throws Exception {
        double v = rs.getDouble(col);
        return rs.wasNull() ? null : v;
    }

    private static Double getNullableDouble(ResultSet rs, int idx) throws Exception {
        double v = rs.getDouble(idx);
        return rs.wasNull() ? null : v;
    }

    private static int safeInt(long v) {
        if (v < 0L) {
            return 0;
        }
        return v > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) v;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
