package services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.RewardInboxDAO;
import database.SecurityAuditDAO;
import event.EventManager;
import player.Player;
import player_badges.BadgesData;
import player_badges.BagesTemplate;
import server.Client;
import server.DBConnecter;
import server.Manager;
import utils.Logger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Dich vu Tan Thu 7 Ngay (FEATURE_NEWBIE_7DAY) & He Thong Su Do (FEATURE_MENTOR_SYSTEM).
 * - Tuan thu kinh te S2b: 0 Thoi vang (457), 100% vat pham khoa opt 30, phat thuong qua RewardInboxDAO.
 * - Anti-alt Tan Thu: toi da 3 tai khoan/ip_hash/30 ngay + bo dem active chong AFK.
 * - Anti-self-mentoring: khac account, khac IP (lich su 7 ngay), khac device_hash, >=48h & >=2 Q tuan.
 * - Zero sync DB write trong combat loop (dem trong RAM, flush dinh ky 60s tren daemon thread).
 * - Tuong thich Gson 2.8.2 (new JsonParser().parse(...)).
 */
public final class NewbieMentorService {

    private static final NewbieMentorService INSTANCE = new NewbieMentorService();

    public static NewbieMentorService gI() {
        return INSTANCE;
    }

    // Items & Badges allocated in Sprint 9 (doc 12_ + draft_sprint9_perf_newbie_monetize.sql)
    public static final int ITEM_NEWBIE_DAY1_CHEST = 1980;
    public static final int ITEM_GRADUATION_15B_CHEST = 1981;
    public static final int ITEM_MENTOR_TOKEN = 1982;
    public static final int ITEM_APPRENTICE_GRAD_CHEST = 1983;
    public static final int ITEM_THOI_VANG = 457;
    public static final int ITEM_XU_CODEX = 1977;
    public static final int ITEM_MANH_HUY_DIET = 1909;
    public static final int ITEM_VE_VONG_QUAY = 1906;
    public static final int ITEM_VE_DOI_NOI_TAI = 1913;
    public static final int ITEM_BINH_OXY = 1993;
    public static final int ITEM_BUA_TRI_TUE = 213;
    public static final int ITEM_GOI_DAU_7 = 299;
    public static final int ITEM_RUONG_BP_1 = 1994;
    public static final int ITEM_XU_THAP = 1911;

    public static final int BADGE_TAN_THU_KIEN_TAO = 35;
    public static final int BADGE_AN_SU_VU_TRU = 36;
    public static final int OPT_KHONG_GIAO_DICH = 30;

    // Newbie 7-day tuning
    public static final int NEWBIE_WINDOW_DAYS = 14;
    public static final int MAX_NEWBIE_ACCOUNTS_PER_IP_30D = 3;
    public static final long ACTIVE_IDLE_GAP_SEC = 180L;
    public static final long POWER_GATE_15B = 15_000_000_000L;

    // Mentor system tuning
    public static final long MENTOR_MIN_POWER = 15_000_000_000L;
    public static final long APPRENTICE_MAX_POWER = 1_500_000_000L;
    public static final int MAX_ACTIVE_APPRENTICES = 3;
    public static final int MAX_GRADUATIONS_PER_MONTH = 6;
    public static final int MIN_MENTOR_ACCOUNT_AGE_DAYS = 7;
    public static final int MAX_MENTOR_RISK_SCORE = 50;
    public static final long MIN_GRADUATION_HOURS = 48L;
    public static final int MIN_WEEKLY_QUESTS_FOR_GRAD = 2;
    public static final long BREAK_COOLDOWN_HOURS = 24L;
    public static final int APPRENTICE_EXP_BONUS_PCT = 25;
    public static final int SAME_MAP_MAX_DISTANCE_PX = 500;

    // Weekly quest targets (Q1..Q4)
    public static final int TARGET_Q1_MOB = 500;
    public static final int TARGET_Q2_BOSS = 2;
    public static final int TARGET_Q3_SIDE_TASK = 5;
    public static final int TARGET_Q4_TOWER = 10;

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final long REWARD_CACHE_TTL_MS = 60_000L;
    private static final long INBOX_EXPIRE_MS = 30L * 24L * 3600L * 1000L;

    private volatile List<NewbieRewardDef> rewardCache = Collections.emptyList();
    private volatile long rewardCacheLoadedAt = 0L;

    // Anti-AFK in-memory trackers (accountId -> ActiveTracker)
    private final ConcurrentHashMap<Integer, ActiveTracker> activeTrackers = new ConcurrentHashMap<>();
    // Mentor weekly progress RAM buffer (relationId -> WeeklyDelta)
    private final ConcurrentHashMap<Long, WeeklyDelta> weeklyBuffer = new ConcurrentHashMap<>();
    // Cache extra milestone counts per account (e.g. BOSS_1, SIDE_TASK count)
    private final ConcurrentHashMap<Integer, ExtraFlags> extraFlagsCache = new ConcurrentHashMap<>();
    // In-memory active mentor relation caches (zero DB query in combat hot paths)
    // All mutations across the 4 maps below MUST hold CACHE_LOCK and bump affected player epochs.
    private static final Object CACHE_LOCK = new Object();
    private long epochSeq = 0L;
    private final Map<Long, Long> playerCacheEpochs = new HashMap<>();
    // activeRelByApprentice maps apprenticePid -> relationId (0L = cached none)
    private final ConcurrentHashMap<Long, Long> activeRelByApprentice = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Long> activeMentorByApprentice = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, ConcurrentHashMap<Long, Long>> activeRelByMentor = new ConcurrentHashMap<>();
    // relationId -> {mentorPid, apprenticePid}
    private final ConcurrentHashMap<Long, long[]> relationEndpointsById = new ConcurrentHashMap<>();

    // Per-player #1982 / status cooldowns & global flush throttle
    private static final long MENTOR_STATUS_COOLDOWN_MS = 5_000L;
    private static final long MENTOR_TOKEN_COOLDOWN_EXPIRE_MS = 60_000L;
    private static final long MENTOR_FLUSH_MIN_GAP_MS = 5_000L;
    private final ConcurrentHashMap<Long, Long> mentorStatusCooldownByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, String> mentorStatusCacheByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Long> mentorTokenCooldownByPlayer = new ConcurrentHashMap<>();
    private final AtomicLong lastFlushMs = new AtomicLong(0L);

    private final AtomicBoolean schedulerStarted = new AtomicBoolean(false);
    private ScheduledExecutorService flusher;

    private NewbieMentorService() {
    }

    public static final class NewbieRewardDef {
        public final int dayNo;
        public final String claimType;
        public final String title;
        public final int minOnlineSec;
        public final int reqTaskId;
        public final long reqPower;
        public final String reqExtraKey;
        public final long rewardGold;
        public final int rewardGem;
        public final String itemsJson;
        public final int badgeId;
        public final int badgeDays;

        public NewbieRewardDef(int dayNo, String claimType, String title, int minOnlineSec,
                int reqTaskId, long reqPower, String reqExtraKey, long rewardGold, int rewardGem,
                String itemsJson, int badgeId, int badgeDays) {
            this.dayNo = dayNo;
            this.claimType = claimType;
            this.title = title;
            this.minOnlineSec = minOnlineSec;
            this.reqTaskId = reqTaskId;
            this.reqPower = reqPower;
            this.reqExtraKey = reqExtraKey == null ? "" : reqExtraKey;
            this.rewardGold = rewardGold;
            this.rewardGem = rewardGem;
            this.itemsJson = itemsJson == null ? "[]" : itemsJson;
            this.badgeId = badgeId;
            this.badgeDays = badgeDays;
        }
    }

    public static final class ClaimResult {
        public final boolean ok;
        public final String message;

        public ClaimResult(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    private static final class ActiveTracker {
        long lastActionMs;
        int bufferedSec;
        LocalDate date;
    }

    private static final class WeeklyDelta {
        int mobKill;
        int bossKill;
        int sideTask;
        int towerFloor;

        synchronized boolean isEmpty() {
            return mobKill == 0 && bossKill == 0 && sideTask == 0 && towerFloor == 0;
        }

        synchronized WeeklyDelta drain() {
            WeeklyDelta copy = new WeeklyDelta();
            copy.mobKill = this.mobKill;
            copy.bossKill = this.bossKill;
            copy.sideTask = this.sideTask;
            copy.towerFloor = this.towerFloor;
            this.mobKill = 0;
            this.bossKill = 0;
            this.sideTask = 0;
            this.towerFloor = 0;
            return copy;
        }

        synchronized void add(WeeklyDelta other) {
            if (other == null) {
                return;
            }
            this.mobKill += other.mobKill;
            this.bossKill += other.bossKill;
            this.sideTask += other.sideTask;
            this.towerFloor += other.towerFloor;
        }
    }

    private static final class ExtraFlags {
        int sideTasksDone;
        int bossKillsDone;
    }

    // =========================================================================
    // SCHEDULER (DAEMON THREAD - ZERO BLOCKING)
    // =========================================================================

    public void startSchedulers() {
        if (!schedulerStarted.compareAndSet(false, true)) {
            return;
        }
        flusher = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "newbie-mentor-flusher");
            t.setDaemon(true);
            return t;
        });
        flusher.scheduleAtFixedRate(this::safeFlushAll, 60L, 60L, TimeUnit.SECONDS);
    }

    public void shutdown() {
        try {
            if (EventManager.FEATURE_NEWBIE_7DAY) {
                flushActiveTimers();
            }
            if (EventManager.FEATURE_MENTOR_SYSTEM) {
                flushMentorWeeklyBuffer(true);
            }
        } catch (Exception ignored) {
        }
        if (flusher != null) {
            flusher.shutdownNow();
        }
    }

    private void safeFlushAll() {
        if (EventManager.FEATURE_NEWBIE_7DAY) {
            flushActiveTimers();
        }
        if (EventManager.FEATURE_MENTOR_SYSTEM) {
            flushMentorWeeklyBuffer(false);
            sweepOfflineMentorCache();
        }
    }

    public static boolean isRestrictedMentorMap(int mapId) {
        map.service.MapService ms = map.service.MapService.gI();
        return ms.isMapPhoBan(mapId)
                || ms.isMapBlackBallWar(mapId)
                || ms.isMapMaBu(mapId)
                || ms.isMapMabu2H(mapId)
                || ms.isMapBossFinal(mapId)
                || ms.isMapSieuThanhThuy(mapId)
                || ms.isMapNgucTu(mapId)
                || ms.isMapOffline(mapId)
                || ms.isMapYardart(mapId)
                || ms.isMapCadic(mapId)
                || ms.isMapHuyDiet(mapId)
                || mapId == services_dungeon.EndlessTowerService.MAP_BOSS
                || SeasonalPvpService.isSeasonalPvpMap(mapId)
                || services_dungeon.ClanWarService.isClanWarMap(mapId)
                || mapId == 112
                || mapId == 113
                || mapId == 129;
    }

    public static boolean tryAcquireMentorOpenCooldown(long playerId) {
        long pid = safePlayerId(playerId);
        if (pid <= 0L) {
            return false;
        }
        long now = System.currentTimeMillis();
        while (true) {
            Long prev = INSTANCE.mentorTokenCooldownByPlayer.get(pid);
            if (prev != null && now - prev < MENTOR_STATUS_COOLDOWN_MS) {
                return false;
            }
            if (prev == null) {
                if (INSTANCE.mentorTokenCooldownByPlayer.putIfAbsent(pid, now) == null) {
                    return true;
                }
            } else if (INSTANCE.mentorTokenCooldownByPlayer.replace(pid, prev, now)) {
                return true;
            }
        }
    }

    public static void onPlayerLogout(long playerId) {
        INSTANCE.evictPlayerOnLogout(playerId);
    }

    private void invalidateStatusCache(long... pids) {
        if (pids == null) {
            return;
        }
        for (long rawPid : pids) {
            long pid = safePlayerId(rawPid);
            if (pid > 0L) {
                mentorStatusCacheByPlayer.remove(pid);
                mentorStatusCooldownByPlayer.remove(pid);
            }
        }
    }

    private long getPlayerEpochLocked(long pid) {
        if (pid <= 0L) {
            return 0L;
        }
        Long e = playerCacheEpochs.get(pid);
        return e == null ? 0L : e;
    }

    private long getPlayerEpoch(long pid) {
        if (pid <= 0L) {
            return 0L;
        }
        synchronized (CACHE_LOCK) {
            return getPlayerEpochLocked(pid);
        }
    }

    private void bumpPlayerEpochLocked(long pid) {
        if (pid <= 0L) {
            return;
        }
        playerCacheEpochs.put(pid, ++epochSeq);
    }

    private void evictPlayerOnLogout(long playerId) {
        long pid = safePlayerId(playerId);
        if (pid <= 0L) {
            return;
        }
        mentorStatusCooldownByPlayer.remove(pid);
        mentorStatusCacheByPlayer.remove(pid);
        synchronized (CACHE_LOCK) {
            Long removedAppRel = activeRelByApprentice.remove(pid);
            if (removedAppRel != null && removedAppRel > 0L) {
                long[] pair = relationEndpointsById.get(removedAppRel);
                if (pair != null && !activeRelByMentor.containsKey(pair[0])) {
                    relationEndpointsById.remove(removedAppRel);
                }
            }
            activeMentorByApprentice.remove(pid);
            ConcurrentHashMap<Long, Long> mentorApps = activeRelByMentor.remove(pid);
            if (mentorApps != null) {
                for (Long relId : mentorApps.values()) {
                    if (relId != null && relId > 0L) {
                        long[] pair = relationEndpointsById.get(relId);
                        if (pair != null && !activeRelByApprentice.containsKey(pair[1])) {
                            relationEndpointsById.remove(relId);
                        }
                    }
                }
            }
            // Always bump pid's epoch so any in-flight DB load for pid aborts cleanly.
            bumpPlayerEpochLocked(pid);
        }
    }

    private void sweepOfflineMentorCache() {
        Set<Long> candidates = new HashSet<>();
        candidates.addAll(activeRelByApprentice.keySet());
        candidates.addAll(activeMentorByApprentice.keySet());
        candidates.addAll(activeRelByMentor.keySet());
        candidates.addAll(mentorStatusCooldownByPlayer.keySet());
        candidates.addAll(mentorStatusCacheByPlayer.keySet());
        Client client = Client.gI();
        for (Long pid : candidates) {
            if (pid == null || pid <= 0L) {
                continue;
            }
            if (client.getPlayer(pid) == null) {
                evictPlayerOnLogout(pid);
            }
        }
        long now = System.currentTimeMillis();
        mentorTokenCooldownByPlayer.entrySet().removeIf(e -> {
            Long ts = e.getValue();
            return ts == null || now - ts >= MENTOR_TOKEN_COOLDOWN_EXPIRE_MS;
        });
        synchronized (CACHE_LOCK) {
            relationEndpointsById.entrySet().removeIf(entry -> {
                long[] pair = entry.getValue();
                if (pair == null || pair.length < 2) {
                    return true;
                }
                return !activeRelByMentor.containsKey(pair[0])
                        && !activeRelByApprentice.containsKey(pair[1]);
            });
            playerCacheEpochs.entrySet().removeIf(entry -> {
                Long pid = entry.getKey();
                if (pid == null || pid <= 0L) {
                    return true;
                }
                return client.getPlayer(pid) == null
                        && !activeRelByApprentice.containsKey(pid)
                        && !activeMentorByApprentice.containsKey(pid)
                        && !activeRelByMentor.containsKey(pid);
            });
        }
    }

    // =========================================================================
    // FEATURE_NEWBIE_7DAY
    // =========================================================================

    public boolean ensureProgress(Player player) {
        checkPendingMentorBadge(player);
        if (!EventManager.FEATURE_NEWBIE_7DAY || !isValidRealPlayer(player)) {
            return false;
        }
        int accountId = player.session.userId;
        int playerId = safePlayerId(player.id);
        String ipHash = SecurityAuditDAO.hashIp(player.session.ipAddress);

        final String checkSql = "SELECT account_id FROM newbie_7day_progress WHERE account_id = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(checkSql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return true;
                }
            }

            // Anti-alt: max 3 new accounts per ip_hash per 30 days
            int ipCount = countIpSignups30d(con, ipHash);
            boolean blocked = !ipHash.isEmpty() && ipCount >= MAX_NEWBIE_ACCOUNTS_PER_IP_30D;
            String blockReason = blocked ? "IP_CAP_3_ACC_30D" : "";

            final String insertSql = "INSERT IGNORE INTO newbie_7day_progress "
                    + "(account_id, player_id, started_at, expires_at, unlocked_day, active_sec_today, "
                    + "last_active_date, login_claimed_mask, milestone_claimed_mask, ip_hash, "
                    + "reward_blocked, block_reason) "
                    + "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL ? DAY), 1, 0, CURDATE(), 0, 0, ?, ?, ?)";
            try (PreparedStatement ins = con.prepareStatement(insertSql)) {
                ins.setInt(1, accountId);
                ins.setInt(2, playerId);
                ins.setInt(3, NEWBIE_WINDOW_DAYS);
                ins.setString(4, ipHash);
                ins.setInt(5, blocked ? 1 : 0);
                ins.setString(6, blockReason);
                ins.executeUpdate();
            }

            if (blocked) {
                SecurityAuditDAO.logEvent(accountId, player.id, player.session.ipAddress,
                        "NEWBIE_ALT", "WARN", null,
                        "{\"reason\":\"IP_CAP_3_ACC_30D\",\"ip_count\":" + ipCount + "}");
            }
            return true;
        } catch (Exception e) {
            Logger.error("[NewbieMentorService] ensureProgress error: " + e.getMessage() + "\n");
            return false;
        }
    }

    /**
     * Goi tu action hop le (danh quai, doi map, tra NV, mo NPC) de cong giay active chong AFK.
     * Hoan toan lock-free tren RAM.
     */
    public void recordActiveAction(Player player) {
        if (!EventManager.FEATURE_NEWBIE_7DAY || !isValidRealPlayer(player)) {
            return;
        }
        int accountId = player.session.userId;
        long now = System.currentTimeMillis();
        LocalDate today = LocalDate.now(VN_ZONE);

        ActiveTracker tr = activeTrackers.computeIfAbsent(accountId, k -> {
            ActiveTracker created = new ActiveTracker();
            created.lastActionMs = now;
            created.date = today;
            return created;
        });
        synchronized (tr) {
            if (!today.equals(tr.date)) {
                tr.date = today;
                tr.bufferedSec = 0;
                tr.lastActionMs = now;
                return;
            }
            long gapSec = (now - tr.lastActionMs) / 1000L;
            if (gapSec > 0L && gapSec <= ACTIVE_IDLE_GAP_SEC) {
                tr.bufferedSec += (int) gapSec;
            }
            tr.lastActionMs = now;
        }
    }

    public void recordExtraSideTask(Player player) {
        if (!isValidRealPlayer(player)) {
            return;
        }
        if (EventManager.FEATURE_NEWBIE_7DAY) {
            ExtraFlags f = extraFlagsCache.computeIfAbsent(player.session.userId, k -> new ExtraFlags());
            synchronized (f) {
                f.sideTasksDone++;
            }
            recordActiveAction(player);
        }
        if (EventManager.FEATURE_MENTOR_SYSTEM) {
            Long relId = getOrLoadActiveRelationIdByApprentice(player.id);
            if (relId != null && relId > 0L) {
                WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
                synchronized (d) {
                    d.sideTask++;
                }
            }
        }
    }

    public void recordExtraBossKill(Player player) {
        if (!isValidRealPlayer(player)) {
            return;
        }
        if (EventManager.FEATURE_NEWBIE_7DAY) {
            ExtraFlags f = extraFlagsCache.computeIfAbsent(player.session.userId, k -> new ExtraFlags());
            synchronized (f) {
                f.bossKillsDone++;
            }
            recordActiveAction(player);
        }
    }

    public ClaimResult claimNewbieReward(Player player, int dayNo, String rawClaimType) {
        if (!EventManager.FEATURE_NEWBIE_7DAY) {
            return new ClaimResult(false, "Tính năng Tân Thủ 7 Ngày hiện chưa mở.");
        }
        if (!isValidRealPlayer(player)) {
            return new ClaimResult(false, "Không thể nhận thưởng.");
        }
        if (dayNo < 1 || dayNo > 7) {
            return new ClaimResult(false, "Ngày không hợp lệ (1-7).");
        }
        String claimType = rawClaimType == null ? "" : rawClaimType.trim().toUpperCase();
        if (!"LOGIN".equals(claimType) && !"MILESTONE".equals(claimType)) {
            return new ClaimResult(false, "Loại thưởng không hợp lệ.");
        }

        ensureProgress(player);
        flushSingleActiveTimer(player.session.userId);

        NewbieRewardDef def = findRewardDef(dayNo, claimType);
        if (def == null) {
            return new ClaimResult(false, "Chưa có cấu hình phần thưởng cho mốc này.");
        }

        int accountId = player.session.userId;
        int playerId = safePlayerId(player.id);
        int bit = 1 << (dayNo - 1);
        long nowMs = System.currentTimeMillis();

        Connection con = null;
        boolean committed = false;
        int newLoginMask = 0;
        int newMsMask = 0;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            final String lockSql = "SELECT unlocked_day, active_sec_today, last_active_date, "
                    + "login_claimed_mask, milestone_claimed_mask, reward_blocked, expires_at "
                    + "FROM newbie_7day_progress WHERE account_id = ? FOR UPDATE";
            int unlockedDay;
            int activeSecToday;
            Date lastActiveDate;
            int loginMask;
            int msMask;
            int rewardBlocked;
            Timestamp expiresAt;

            try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ClaimResult(false, "Chưa tìm thấy tiến độ Tân Thủ 7 Ngày.");
                    }
                    unlockedDay = rs.getInt("unlocked_day");
                    activeSecToday = rs.getInt("active_sec_today");
                    lastActiveDate = rs.getDate("last_active_date");
                    loginMask = rs.getInt("login_claimed_mask");
                    msMask = rs.getInt("milestone_claimed_mask");
                    rewardBlocked = rs.getInt("reward_blocked");
                    expiresAt = rs.getTimestamp("expires_at");
                }
            }

            if (expiresAt != null && expiresAt.getTime() < nowMs) {
                con.rollback();
                return new ClaimResult(false, "Hành trình Tân Thủ 7 Ngày đã hết hạn (14 ngày).");
            }
            if (rewardBlocked != 0) {
                con.rollback();
                return new ClaimResult(false, "Tài khoản vượt giới hạn IP (3 acc/30 ngày), không thể nhận quà tài nguyên.");
            }

            // Advance unlocked day on new active calendar date
            LocalDate today = LocalDate.now(VN_ZONE);
            if (lastActiveDate != null && !today.equals(lastActiveDate.toLocalDate()) && unlockedDay < 7) {
                unlockedDay++;
                activeSecToday = 0;
            }
            if (dayNo > unlockedDay) {
                con.rollback();
                return new ClaimResult(false, "Bạn cần đạt đến Ngày " + dayNo + " để mở khóa.");
            }

            boolean alreadyClaimed = "LOGIN".equals(claimType)
                    ? (loginMask & bit) != 0
                    : (msMask & bit) != 0;
            if (alreadyClaimed) {
                con.rollback();
                return new ClaimResult(false, "Bạn đã nhận phần thưởng này rồi.");
            }

            // Check requirements
            if (def.minOnlineSec > 0 && activeSecToday < def.minOnlineSec) {
                con.rollback();
                int remainMin = (int) Math.ceil((def.minOnlineSec - activeSecToday) / 60.0);
                return new ClaimResult(false, "Cần chơi tích cực thêm khoảng " + remainMin + " phút hôm nay.");
            }
            long power = player.nPoint != null ? player.nPoint.power : 0L;
            if (def.reqPower > 0L && power < def.reqPower) {
                con.rollback();
                return new ClaimResult(false, "Chưa đạt mốc sức mạnh yêu cầu.");
            }
            int taskId = (player.playerTask != null && player.playerTask.taskMain != null)
                    ? player.playerTask.taskMain.id : 0;
            if (def.reqTaskId >= 0 && taskId <= def.reqTaskId) {
                con.rollback();
                return new ClaimResult(false, "Cần hoàn thành nhiệm vụ chính tuyến #" + def.reqTaskId + ".");
            }
            String extraErr = checkExtraRequirement(player, def.reqExtraKey, msMask);
            if (extraErr != null) {
                con.rollback();
                return new ClaimResult(false, extraErr);
            }

            newLoginMask = "LOGIN".equals(claimType) ? (loginMask | bit) : loginMask;
            newMsMask = "MILESTONE".equals(claimType) ? (msMask | bit) : msMask;
            boolean allDone = (newLoginMask & 0x7F) == 0x7F && (newMsMask & 0x7F) == 0x7F;

            final String updSql = "UPDATE newbie_7day_progress "
                    + "SET unlocked_day = ?, active_sec_today = ?, last_active_date = CURDATE(), "
                    + "login_claimed_mask = ?, milestone_claimed_mask = ?, "
                    + "completed_at = IF(? = 1 AND completed_at IS NULL, NOW(), completed_at) "
                    + "WHERE account_id = ?";
            try (PreparedStatement upd = con.prepareStatement(updSql)) {
                upd.setInt(1, unlockedDay);
                upd.setInt(2, activeSecToday);
                upd.setInt(3, newLoginMask);
                upd.setInt(4, newMsMask);
                upd.setInt(5, allDone ? 1 : 0);
                upd.setInt(6, accountId);
                if (upd.executeUpdate() != 1) {
                    con.rollback();
                    return new ClaimResult(false, "Không thể cập nhật tiến độ, vui lòng thử lại.");
                }
            }

            con.commit();
            committed = true;
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[NewbieMentorService] claimNewbieReward error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Lỗi hệ thống khi nhận thưởng Tân Thủ.");
        } finally {
            safeClose(con);
        }

        if (committed) {
            enqueueNewbieRewards(accountId, playerId, def);
            if (def.badgeId > 0 && def.badgeDays > 0) {
                grantBadgeIfMissing(player, def.badgeId, def.badgeDays);
            }
            String badgeNote = def.badgeId > 0
                    ? " (Mở khóa danh hiệu #" + def.badgeId + " trong " + def.badgeDays + " ngày)"
                    : "";
            return new ClaimResult(true, "Đã gửi quà [" + def.title + "] vào Hộp Thư Thưởng!" + badgeNote);
        }
        return new ClaimResult(false, "Không thể nhận thưởng.");
    }

    private void enqueueNewbieRewards(int accountId, int playerId, NewbieRewardDef def) {
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + INBOX_EXPIRE_MS);
        String baseRef = "N7D:" + accountId + ":D" + def.dayNo + ":" + def.claimType;
        int partIdx = 0;

        if (def.rewardGold > 0L || def.rewardGem > 0) {
            RewardInboxDAO.enqueueReward(
                    accountId, playerId, "NEWBIE_7DAY", baseRef + ":C",
                    def.title, -1, 0, null,
                    Math.min(def.rewardGold, 10_000_000L), def.rewardGem, 0, 0, expiresAt);
        }

        try {
            JsonElement parsed = new JsonParser().parse(def.itemsJson);
            if (parsed != null && parsed.isJsonArray()) {
                JsonArray arr = parsed.getAsJsonArray();
                for (JsonElement el : arr) {
                    if (el == null || !el.isJsonObject()) {
                        continue;
                    }
                    JsonObject obj = el.getAsJsonObject();
                    int itemId = obj.has("id") ? obj.get("id").getAsInt() : -1;
                    int qty = obj.has("qty") ? obj.get("qty").getAsInt() : 1;
                    // S2b hard invariant: NEVER hand out Thoi Vang (457) in Newbie 7-day
                    if (itemId < 0 || itemId == ITEM_THOI_VANG || qty <= 0) {
                        continue;
                    }
                    String boundOpts = ensureOpt30Json(obj.has("opts") ? obj.get("opts") : null);
                    partIdx++;
                    RewardInboxDAO.enqueueReward(
                            accountId, playerId, "NEWBIE_7DAY", baseRef + ":I" + partIdx,
                            def.title, itemId, qty, boundOpts,
                            0L, 0, 0, 0, expiresAt);
                }
            }
        } catch (Exception e) {
            Logger.warning("[NewbieMentorService] parse items_json failed for D"
                    + def.dayNo + " " + def.claimType + ": " + e.getMessage() + "\n");
        }
    }

    private String checkExtraRequirement(Player player, String key, int msMask) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        String k = key.trim().toUpperCase();
        switch (k) {
            case "JOIN_CLAN":
                return player.clan != null ? null : "Bạn cần gia nhập một Bang hội.";
            case "SIDE_TASK_1": {
                ExtraFlags f = extraFlagsCache.get(player.session.userId);
                return (f != null && f.sideTasksDone >= 1) ? null : "Cần hoàn thành ít nhất 1 nhiệm vụ Bò Mộng.";
            }
            case "SIDE_TASK_3": {
                ExtraFlags f = extraFlagsCache.get(player.session.userId);
                return (f != null && f.sideTasksDone >= 3) ? null : "Cần hoàn thành ít nhất 3 nhiệm vụ Bò Mộng.";
            }
            case "BOSS_1": {
                ExtraFlags f = extraFlagsCache.get(player.session.userId);
                return (f != null && f.bossKillsDone >= 1) ? null : "Cần hạ ít nhất 1 Boss bất kỳ.";
            }
            case "MS_COUNT_5":
                return Integer.bitCount(msMask & 0x7F) >= 5 ? null : "Cần hoàn thành ít nhất 5/7 milestone ngày.";
            case "REACH_15B":
                return (player.nPoint != null && player.nPoint.power >= POWER_GATE_15B)
                        ? null : "Cần chạm mốc 15 Tỷ sức mạnh để tốt nghiệp!";
            default:
                return null;
        }
    }

    public String formatNewbieSummary(Player player) {
        if (!EventManager.FEATURE_NEWBIE_7DAY) {
            return "Tính năng Tân Thủ 7 Ngày đang tạm đóng.";
        }
        if (!isValidRealPlayer(player)) {
            return "Không khả dụng.";
        }
        ensureProgress(player);
        final String sql = "SELECT unlocked_day, active_sec_today, login_claimed_mask, milestone_claimed_mask, "
                + "reward_blocked, expires_at FROM newbie_7day_progress WHERE account_id = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, player.session.userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "Chưa có dữ liệu Tân Thủ 7 Ngày.";
                }
                int day = rs.getInt("unlocked_day");
                int sec = rs.getInt("active_sec_today");
                int lm = rs.getInt("login_claimed_mask");
                int mm = rs.getInt("milestone_claimed_mask");
                boolean blocked = rs.getInt("reward_blocked") != 0;
                return "Tân Thủ 7 Ngày | Ngày: " + day + "/7 | Active hôm nay: " + (sec / 60) + "p"
                        + " | Login: " + Integer.bitCount(lm & 0x7F) + "/7"
                        + " | Mốc: " + Integer.bitCount(mm & 0x7F) + "/7"
                        + (blocked ? " | [KHÓA QUÀ: vượt trần IP]" : " | 0 TV 457, 100% opt 30");
            }
        } catch (Exception e) {
            return "Không thể tải tiến độ Tân Thủ 7 Ngày.";
        }
    }

    // =========================================================================
    // FEATURE_MENTOR_SYSTEM
    // =========================================================================

    public ClaimResult requestMentorship(Player mentor, Player apprentice, String mentorDeviceHash,
            String apprenticeDeviceHash) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện chưa mở.");
        }
        if (!isValidRealPlayer(mentor) || !isValidRealPlayer(apprentice)) {
            return new ClaimResult(false, "Nhân vật không hợp lệ.");
        }
        int mentorAccId = mentor.session.userId;
        int apprenticeAccId = apprentice.session.userId;
        if (mentorAccId == apprenticeAccId || mentor.id == apprentice.id) {
            return new ClaimResult(false, "Không thể tự nhận chính mình làm đệ tử.");
        }
        long mentorPower = mentor.nPoint != null ? mentor.nPoint.power : 0L;
        long apprenticePower = apprentice.nPoint != null ? apprentice.nPoint.power : 0L;
        if (mentorPower < MENTOR_MIN_POWER) {
            return new ClaimResult(false, "Sư phụ cần đạt tối thiểu 15 Tỷ sức mạnh.");
        }
        if (!mentor.session.actived) {
            return new ClaimResult(false, "Sư phụ cần mở thành viên để nhận đệ tử.");
        }
        if (apprenticePower >= APPRENTICE_MAX_POWER) {
            return new ClaimResult(false, "Đệ tử phải dưới 1.5 Tỷ sức mạnh.");
        }

        String mIpHash = SecurityAuditDAO.hashIp(mentor.session.ipAddress);
        String aIpHash = SecurityAuditDAO.hashIp(apprentice.session.ipAddress);
        String mDev = mentorDeviceHash == null ? "" : mentorDeviceHash.trim();
        String aDev = apprenticeDeviceHash == null ? "" : apprenticeDeviceHash.trim();

        if (!mIpHash.isEmpty() && mIpHash.equals(aIpHash)) {
            SecurityAuditDAO.logEvent(mentorAccId, mentor.id, mentor.session.ipAddress,
                    "MENTOR_ABUSE", "WARN", null,
                    "{\"reason\":\"SAME_IP_PAIR\",\"apprentice_id\":" + apprentice.id + "}");
            return new ClaimResult(false, "Không thể bái sư giữa 2 tài khoản cùng địa chỉ IP.");
        }
        if (!mDev.isEmpty() && mDev.equals(aDev)) {
            SecurityAuditDAO.logEvent(mentorAccId, mentor.id, mentor.session.ipAddress,
                    "MENTOR_ABUSE", "WARN", null,
                    "{\"reason\":\"SAME_DEVICE_PAIR\",\"apprentice_id\":" + apprentice.id + "}");
            return new ClaimResult(false, "Không thể bái sư trên cùng thiết bị.");
        }

        Connection con = null;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            // Check mentor account age >= 7d & risk score < 50
            if (!isMentorAccountEligible(con, mentorAccId, mentor.id)) {
                con.rollback();
                return new ClaimResult(false, "Tài khoản sư phụ chưa đủ 7 ngày tuổi hoặc đang bị cảnh báo bảo mật.");
            }
            // Check 7-day IP history overlap
            if (hasSharedIpWithin7Days(con, mIpHash, aIpHash, mentor.id, apprentice.id)) {
                con.rollback();
                return new ClaimResult(false, "Phát hiện trùng lịch sử IP trong 7 ngày gần nhất, từ chối ghép đôi.");
            }
            // Check active slots < 3
            int activeCount = countMentorActive(con, safePlayerId(mentor.id));
            if (activeCount >= MAX_ACTIVE_APPRENTICES) {
                con.rollback();
                return new ClaimResult(false, "Sư phụ đã đạt tối đa 3 đệ tử đang học.");
            }
            // Check apprentice has no ACTIVE/GRADUATED relation & cooldown 24h after BROKEN
            String appErr = checkApprenticeEligibility(con, safePlayerId(apprentice.id));
            if (appErr != null) {
                con.rollback();
                return new ClaimResult(false, appErr);
            }

            final String insSql = "INSERT INTO mentor_relations "
                    + "(mentor_account_id, mentor_player_id, apprentice_account_id, apprentice_player_id, "
                    + "status, mentor_ip_hash, apprentice_ip_hash, mentor_device_hash, apprentice_device_hash, "
                    + "apprentice_start_power, requested_at) "
                    + "VALUES (?, ?, ?, ?, 'PENDING', ?, ?, ?, ?, ?, NOW())";
            try (PreparedStatement ps = con.prepareStatement(insSql)) {
                ps.setInt(1, mentorAccId);
                ps.setInt(2, safePlayerId(mentor.id));
                ps.setInt(3, apprenticeAccId);
                ps.setInt(4, safePlayerId(apprentice.id));
                ps.setString(5, mIpHash);
                ps.setString(6, aIpHash);
                ps.setString(7, truncate(mDev, 64));
                ps.setString(8, truncate(aDev, 64));
                ps.setLong(9, apprenticePower);
                ps.executeUpdate();
            }
            con.commit();
            return new ClaimResult(true, "Đã gửi lời mời bái sư thành công!");
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[NewbieMentorService] requestMentorship error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Lỗi hệ thống khi gửi lời mời Sư Đồ.");
        } finally {
            safeClose(con);
        }
    }

    public ClaimResult acceptLatestPendingMentorship(Player apprentice) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || !isValidRealPlayer(apprentice)) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện đang tạm đóng.");
        }
        int apprenticePid = safePlayerId(apprentice.id);
        long relId = 0L;
        final String sql = "SELECT id FROM mentor_relations "
                + "WHERE apprentice_player_id = ? AND status = 'PENDING' ORDER BY id DESC LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, apprenticePid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    relId = rs.getLong(1);
                }
            }
        } catch (Exception e) {
            Logger.error("[NewbieMentorService] acceptLatestPendingMentorship error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Không đọc được lời mời Sư Đồ lúc này.");
        }
        if (relId <= 0L) {
            return new ClaimResult(false, "Bạn chưa có lời mời nhận Sư Phụ nào đang chờ.");
        }
        return acceptMentorship(apprentice, relId);
    }

    public ClaimResult claimAllWeeklyQuests(Player player) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || !isValidRealPlayer(player)) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện đang tạm đóng.");
        }
        int pid = safePlayerId(player.id);
        List<Long> relIds = new ArrayList<>();
        final String sql = "SELECT id FROM mentor_relations "
                + "WHERE (mentor_player_id = ? OR apprentice_player_id = ?) AND status = 'ACTIVE'";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, pid);
            ps.setInt(2, pid);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    relIds.add(rs.getLong(1));
                }
            }
        } catch (Exception e) {
            Logger.error("[NewbieMentorService] claimAllWeeklyQuests error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Không tải được danh sách nhiệm vụ Sư Đồ.");
        }
        if (relIds.isEmpty()) {
            return new ClaimResult(false, "Bạn chưa có quan hệ Sư Đồ nào đang hoạt động.");
        }
        flushMentorWeeklyBuffer(true);
        int claimed = 0;
        String lastMsg = "Chưa có nhiệm vụ tuần Sư Đồ nào đủ điều kiện nhận.";
        for (Long relId : relIds) {
            for (int q = 1; q <= 4; q++) {
                ClaimResult cr = claimWeeklyQuestInternal(player, relId, q);
                if (cr.ok) {
                    claimed++;
                } else {
                    lastMsg = cr.message;
                }
            }
        }
        return claimed > 0
                ? new ClaimResult(true, "Đã nhận thành công " + claimed + " phần quà tuần Sư Đồ!")
                : new ClaimResult(false, lastMsg);
    }

    public ClaimResult acceptMentorship(Player apprentice, long relationId) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện chưa mở.");
        }
        if (!isValidRealPlayer(apprentice) || relationId <= 0L) {
            return new ClaimResult(false, "Yêu cầu không hợp lệ.");
        }
        String aIpHash = SecurityAuditDAO.hashIp(apprentice.session.ipAddress);

        Connection con = null;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            final String lockSql = "SELECT mentor_player_id, apprentice_player_id, status, mentor_ip_hash "
                    + "FROM mentor_relations WHERE id = ? FOR UPDATE";
            int mentorPid;
            int apprenticePid;
            String status;
            String mentorIpHash;
            try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                ps.setLong(1, relationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ClaimResult(false, "Không tìm thấy lời mời Sư Đồ.");
                    }
                    mentorPid = rs.getInt("mentor_player_id");
                    apprenticePid = rs.getInt("apprentice_player_id");
                    status = rs.getString("status");
                    mentorIpHash = rs.getString("mentor_ip_hash");
                }
            }

            if (apprenticePid != safePlayerId(apprentice.id) || !"PENDING".equals(status)) {
                con.rollback();
                return new ClaimResult(false, "Lời mời không hợp lệ hoặc đã được xử lý.");
            }
            if (!aIpHash.isEmpty() && aIpHash.equals(mentorIpHash)) {
                con.rollback();
                return new ClaimResult(false, "Không thể chấp nhận khi trùng địa chỉ IP với sư phụ.");
            }
            if (countMentorActive(con, mentorPid) >= MAX_ACTIVE_APPRENTICES) {
                con.rollback();
                return new ClaimResult(false, "Sư phụ hiện đã đủ 3 đệ tử.");
            }
            String appErr = checkApprenticeEligibility(con, apprenticePid);
            if (appErr != null) {
                con.rollback();
                return new ClaimResult(false, appErr);
            }

            final String updSql = "UPDATE mentor_relations SET status = 'ACTIVE', accepted_at = NOW(), "
                    + "apprentice_ip_hash = ? WHERE id = ? AND status = 'PENDING'";
            try (PreparedStatement upd = con.prepareStatement(updSql)) {
                upd.setString(1, aIpHash);
                upd.setLong(2, relationId);
                if (upd.executeUpdate() != 1) {
                    con.rollback();
                    return new ClaimResult(false, "Không thể kích hoạt quan hệ Sư Đồ.");
                }
            }
            con.commit();
            cacheActiveRelation(relationId, mentorPid, apprenticePid);
            invalidateStatusCache(mentorPid, apprenticePid);
            return new ClaimResult(true, "Bái sư thành công! Cùng nhau hoàn thành nhiệm vụ tuần nhé.");
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[NewbieMentorService] acceptMentorship error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Lỗi hệ thống khi chấp nhận Sư Đồ.");
        } finally {
            safeClose(con);
        }
    }

    public ClaimResult breakMentorship(Player actor, long relationId, String reason) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || !isValidRealPlayer(actor) || relationId <= 0L) {
            return new ClaimResult(false, "Không thể hủy quan hệ Sư Đồ.");
        }
        int actorPid = safePlayerId(actor.id);
        final String sql = "UPDATE mentor_relations SET status = 'BROKEN', ended_at = NOW(), end_reason = ? "
                + "WHERE id = ? AND status IN ('PENDING','ACTIVE') "
                + "AND (mentor_player_id = ? OR apprentice_player_id = ?)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, truncate(reason == null ? "PLAYER_LEAVE" : reason, 100));
            ps.setLong(2, relationId);
            ps.setInt(3, actorPid);
            ps.setInt(4, actorPid);
            int updated = ps.executeUpdate();
            if (updated == 1) {
                long[] pair = relationEndpointsById.get(relationId);
                uncacheRelationById(relationId);
                if (pair != null && pair.length >= 2) {
                    invalidateStatusCache(actorPid, pair[0], pair[1]);
                } else {
                    invalidateStatusCache(actorPid);
                }
                return new ClaimResult(true, "Đã kết thúc quan hệ Sư Đồ (cooldown 24 giờ trước khi bái sư mới).");
            }
            return new ClaimResult(false, "Không tìm thấy quan hệ Sư Đồ đang hoạt động.");
        } catch (Exception e) {
            Logger.error("[NewbieMentorService] breakMentorship error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Lỗi hệ thống.");
        }
    }

    public int getExpBonusPercent(Player apprentice) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || apprentice == null || !apprentice.isPl()
                || apprentice.isBot || apprentice.zone == null) {
            return 0;
        }
        long aPid = safePlayerId(apprentice.id);
        Long mentorPid = activeMentorByApprentice.get(aPid);
        if (mentorPid == null || mentorPid <= 0L) {
            return 0;
        }
        Player mentor = apprentice.zone.getPlayerInMap(mentorPid);
        if (mentor == null || !mentor.isPl() || mentor.isBot) {
            return 0;
        }
        return areSameZoneNearby(apprentice, mentor) ? APPRENTICE_EXP_BONUS_PCT : 0;
    }

    public int getExpBonusPercent(Player apprentice, Player mentor) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || apprentice == null || mentor == null) {
            return 0;
        }
        if (!areSameZoneNearby(apprentice, mentor)) {
            return 0;
        }
        long aPid = safePlayerId(apprentice.id);
        Long mentorPid = activeMentorByApprentice.get(aPid);
        if (mentorPid != null && mentorPid > 0L && mentorPid == safePlayerId(mentor.id)) {
            return APPRENTICE_EXP_BONUS_PCT;
        }
        return 0;
    }

    public void onMobKillTogether(Player killer, mob.Mob mob) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || killer == null || !killer.isPl()
                || killer.isBot || killer.zone == null || mob == null) {
            return;
        }
        try {
            long killerPid = safePlayerId(killer.id);
            Long mentorPid = activeMentorByApprentice.get(killerPid);
            if (mentorPid != null && mentorPid > 0L) {
                Player mentor = killer.zone.getPlayerInMap(mentorPid);
                if (mentor != null && mentor.isPl() && !mentor.isBot && areSameZoneNearby(mentor, killer)) {
                    Long relId = activeRelByApprentice.get(killerPid);
                    if (relId != null && relId > 0L) {
                        WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
                        synchronized (d) {
                            d.mobKill++;
                        }
                    }
                }
            }
            ConcurrentHashMap<Long, Long> apps = activeRelByMentor.get(killerPid);
            if (apps != null && !apps.isEmpty()) {
                for (Map.Entry<Long, Long> entry : apps.entrySet()) {
                    Long appPid = entry.getKey();
                    Long relId = entry.getValue();
                    if (appPid == null || relId == null || relId <= 0L) {
                        continue;
                    }
                    Player apprentice = killer.zone.getPlayerInMap(appPid);
                    if (apprentice != null && apprentice.isPl() && !apprentice.isBot
                            && areSameZoneNearby(killer, apprentice)) {
                        WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
                        synchronized (d) {
                            d.mobKill++;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void onMobKillTogether(Player mentor, Player apprentice) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || mentor == null || apprentice == null) {
            return;
        }
        if (!areSameZoneNearby(mentor, apprentice)) {
            return;
        }
        Long relId = getCachedActiveRelationId(mentor.id, apprentice.id);
        if (relId != null && relId > 0L) {
            WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
            synchronized (d) {
                d.mobKill++;
            }
        }
    }

    public void onBossKillTogether(Player killer, boss.Boss boss) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || killer == null || !killer.isPl() || killer.isBot) {
            return;
        }
        map.Zone z = killer.zone != null ? killer.zone : (boss != null ? boss.zone : null);
        if (z == null || killer.zone != z) {
            return;
        }
        try {
            long killerPid = safePlayerId(killer.id);
            Long mentorPid = activeMentorByApprentice.get(killerPid);
            if (mentorPid != null && mentorPid > 0L) {
                Player mentor = z.getPlayerInMap(mentorPid);
                if (mentor != null && mentor.isPl() && !mentor.isBot && mentor.zone == z) {
                    Long relId = activeRelByApprentice.get(killerPid);
                    if (relId != null && relId > 0L) {
                        WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
                        synchronized (d) {
                            d.bossKill++;
                        }
                    }
                }
            }
            ConcurrentHashMap<Long, Long> apps = activeRelByMentor.get(killerPid);
            if (apps != null && !apps.isEmpty()) {
                for (Map.Entry<Long, Long> entry : apps.entrySet()) {
                    Long appPid = entry.getKey();
                    Long relId = entry.getValue();
                    if (appPid == null || relId == null || relId <= 0L) {
                        continue;
                    }
                    Player apprentice = z.getPlayerInMap(appPid);
                    if (apprentice != null && apprentice.isPl() && !apprentice.isBot && apprentice.zone == z) {
                        WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
                        synchronized (d) {
                            d.bossKill++;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void onBossKillTogether(Player mentor, Player apprentice) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || mentor == null || apprentice == null) {
            return;
        }
        if (mentor.zone == null || mentor.zone != apprentice.zone) {
            return;
        }
        Long relId = getCachedActiveRelationId(mentor.id, apprentice.id);
        if (relId != null && relId > 0L) {
            WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
            synchronized (d) {
                d.bossKill++;
            }
        }
    }

    public void onTowerFloorCleared(Player apprentice, int floors) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || apprentice == null || floors <= 0) {
            return;
        }
        Long relId = getOrLoadActiveRelationIdByApprentice(apprentice.id);
        if (relId != null && relId > 0L) {
            WeeklyDelta d = weeklyBuffer.computeIfAbsent(relId, k -> new WeeklyDelta());
            synchronized (d) {
                d.towerFloor += floors;
            }
        }
    }

    public ClaimResult claimWeeklyQuest(Player player, long relationId, int questNo) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện chưa mở.");
        }
        if (!isValidRealPlayer(player) || relationId <= 0L || questNo < 1 || questNo > 4) {
            return new ClaimResult(false, "Tham số nhiệm vụ tuần không hợp lệ.");
        }
        flushMentorWeeklyBuffer(true);
        return claimWeeklyQuestInternal(player, relationId, questNo);
    }

    private ClaimResult claimWeeklyQuestInternal(Player player, long relationId, int questNo) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện chưa mở.");
        }
        if (!isValidRealPlayer(player) || relationId <= 0L || questNo < 1 || questNo > 4) {
            return new ClaimResult(false, "Tham số nhiệm vụ tuần không hợp lệ.");
        }

        String weekKey = currentIsoWeekKey();
        int pid = safePlayerId(player.id);
        int bit = 1 << (questNo - 1);
        String ipHash = SecurityAuditDAO.hashIp(player.session.ipAddress);

        Connection con = null;
        boolean committed = false;
        boolean isMentor = false;
        int accId = player.session.userId;
        int mPid = -1;
        int aPid = -1;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            final String relSql = "SELECT mentor_account_id, mentor_player_id, apprentice_account_id, "
                    + "apprentice_player_id, status, mentor_ip_hash, apprentice_ip_hash "
                    + "FROM mentor_relations WHERE id = ? FOR UPDATE";
            String status;
            String mIp;
            String aIp;
            try (PreparedStatement ps = con.prepareStatement(relSql)) {
                ps.setLong(1, relationId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ClaimResult(false, "Không tìm thấy quan hệ Sư Đồ.");
                    }
                    mPid = rs.getInt("mentor_player_id");
                    aPid = rs.getInt("apprentice_player_id");
                    status = rs.getString("status");
                    mIp = rs.getString("mentor_ip_hash");
                    aIp = rs.getString("apprentice_ip_hash");
                }
            }
            if (!"ACTIVE".equals(status)) {
                con.rollback();
                return new ClaimResult(false, "Quan hệ Sư Đồ không còn hoạt động.");
            }
            if (pid == mPid) {
                isMentor = true;
            } else if (pid != aPid) {
                con.rollback();
                return new ClaimResult(false, "Bạn không thuộc quan hệ Sư Đồ này.");
            }
            // Runtime IP switch anti-abuse check
            if (!ipHash.isEmpty() && ((isMentor && ipHash.equals(aIp)) || (!isMentor && ipHash.equals(mIp)))) {
                suspendRelation(con, relationId, "RUNTIME_IP_MATCH");
                con.commit();
                uncacheRelationById(relationId, mPid, aPid);
                invalidateStatusCache(mPid, aPid);
                SecurityAuditDAO.logEvent(accId, player.id, player.session.ipAddress,
                        "MENTOR_ABUSE", "HIGH", null,
                        "{\"reason\":\"RUNTIME_IP_MATCH\",\"relation_id\":" + relationId + "}");
                return new ClaimResult(false, "Phát hiện trùng IP bất thường, quan hệ đã bị tạm khóa.");
            }

            final String logSql = "SELECT q_mob_kill, q_boss_kill, q_side_task, q_tower_floor, "
                    + "claimed_mask, mentor_claimed_mask FROM mentor_weekly_log "
                    + "WHERE relation_id = ? AND week_key = ? FOR UPDATE";
            int qMob;
            int qBoss;
            int qSide;
            int qTower;
            int aMask;
            int mMask;
            try (PreparedStatement ps = con.prepareStatement(logSql)) {
                ps.setLong(1, relationId);
                ps.setString(2, weekKey);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ClaimResult(false, "Chưa có tiến độ nhiệm vụ tuần này.");
                    }
                    qMob = rs.getInt("q_mob_kill");
                    qBoss = rs.getInt("q_boss_kill");
                    qSide = rs.getInt("q_side_task");
                    qTower = rs.getInt("q_tower_floor");
                    aMask = rs.getInt("claimed_mask");
                    mMask = rs.getInt("mentor_claimed_mask");
                }
            }

            if ((isMentor ? (mMask & bit) : (aMask & bit)) != 0) {
                con.rollback();
                return new ClaimResult(false, "Bạn đã nhận thưởng nhiệm vụ tuần này rồi.");
            }

            boolean done;
            switch (questNo) {
                case 1: done = qMob >= TARGET_Q1_MOB; break;
                case 2: done = qBoss >= TARGET_Q2_BOSS; break;
                case 3: done = qSide >= TARGET_Q3_SIDE_TASK; break;
                case 4: done = qTower >= TARGET_Q4_TOWER; break;
                default: done = false;
            }
            if (!done) {
                con.rollback();
                return new ClaimResult(false, "Nhiệm vụ tuần #" + questNo + " chưa hoàn thành.");
            }

            boolean firstSideClaim = (aMask & bit) == 0 && (mMask & bit) == 0;
            String col = isMentor ? "mentor_claimed_mask" : "claimed_mask";
            final String updLog = "UPDATE mentor_weekly_log SET " + col + " = (" + col + " | ?) "
                    + "WHERE relation_id = ? AND week_key = ?";
            try (PreparedStatement upd = con.prepareStatement(updLog)) {
                upd.setInt(1, bit);
                upd.setLong(2, relationId);
                upd.setString(3, weekKey);
                upd.executeUpdate();
            }

            int pts = isMentor ? mentorPointsForQuest(questNo) : 0;
            if (firstSideClaim || pts > 0) {
                final String updRel = "UPDATE mentor_relations SET "
                        + "mentor_points_earned = mentor_points_earned + ?, "
                        + "weekly_quests_done_total = weekly_quests_done_total + ? "
                        + "WHERE id = ?";
                try (PreparedStatement updR = con.prepareStatement(updRel)) {
                    updR.setInt(1, pts);
                    updR.setInt(2, firstSideClaim ? 1 : 0);
                    updR.setLong(3, relationId);
                    updR.executeUpdate();
                }
            }

            con.commit();
            committed = true;
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[NewbieMentorService] claimWeeklyQuest error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Lỗi hệ thống khi nhận thưởng nhiệm vụ tuần.");
        } finally {
            safeClose(con);
        }

        if (committed) {
            invalidateStatusCache(mPid, aPid);
            boolean enqueued = enqueueWeeklyQuestReward(accId, pid, relationId, weekKey, questNo, isMentor);
            if (!enqueued) {
                Logger.error("[NewbieMentorService] CRITICAL: enqueueWeeklyQuestReward failed rel="
                        + relationId + " week=" + weekKey + " q=" + questNo + " acc=" + accId
                        + " isMentor=" + isMentor + "\n");
                return new ClaimResult(false, "Lỗi gửi quà nhiệm vụ tuần vào Hộp Thư, vui lòng báo Admin.");
            }
            return new ClaimResult(true, "Đã gửi quà Nhiệm vụ tuần Sư Đồ #" + questNo + " vào Hộp Thư Thưởng!");
        }
        return new ClaimResult(false, "Không thể nhận thưởng.");
    }

    public ClaimResult graduateApprentice(Player apprentice) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM) {
            return new ClaimResult(false, "Hệ thống Sư Đồ hiện chưa mở.");
        }
        if (!isValidRealPlayer(apprentice)) {
            return new ClaimResult(false, "Nhân vật không hợp lệ.");
        }
        long power = apprentice.nPoint != null ? apprentice.nPoint.power : 0L;
        if (power < MENTOR_MIN_POWER) {
            return new ClaimResult(false, "Đệ tử cần đạt tối thiểu 15 Tỷ sức mạnh để tốt nghiệp.");
        }
        int aPid = safePlayerId(apprentice.id);
        int aAccId = apprentice.session.userId;
        String aIpHash = SecurityAuditDAO.hashIp(apprentice.session.ipAddress);

        Connection con = null;
        long relationId = -1L;
        int mAccId = -1;
        int mPid = -1;
        boolean mentorCapReached = false;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            final String lockSql = "SELECT id, mentor_account_id, mentor_player_id, mentor_ip_hash, "
                    + "weekly_quests_done_total, accepted_at, grad_reward_sent "
                    + "FROM mentor_relations WHERE apprentice_player_id = ? AND status = 'ACTIVE' "
                    + "LIMIT 1 FOR UPDATE";
            String mIpHash;
            int qDone;
            Timestamp acceptedAt;
            int gradSent;
            try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                ps.setInt(1, aPid);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ClaimResult(false, "Bạn chưa có Sư phụ đang hoạt động.");
                    }
                    relationId = rs.getLong("id");
                    mAccId = rs.getInt("mentor_account_id");
                    mPid = rs.getInt("mentor_player_id");
                    mIpHash = rs.getString("mentor_ip_hash");
                    qDone = rs.getInt("weekly_quests_done_total");
                    acceptedAt = rs.getTimestamp("accepted_at");
                    gradSent = rs.getInt("grad_reward_sent");
                }
            }

            if (gradSent != 0) {
                con.rollback();
                return new ClaimResult(false, "Quan hệ này đã phát thưởng tốt nghiệp rồi.");
            }
            if (!aIpHash.isEmpty() && aIpHash.equals(mIpHash)) {
                suspendRelation(con, relationId, "GRAD_IP_MATCH");
                con.commit();
                uncacheRelationById(relationId, mPid, aPid);
                invalidateStatusCache(mPid, aPid);
                SecurityAuditDAO.logEvent(aAccId, apprentice.id, apprentice.session.ipAddress,
                        "MENTOR_ABUSE", "HIGH", null,
                        "{\"reason\":\"GRAD_IP_MATCH\",\"relation_id\":" + relationId + "}");
                return new ClaimResult(false, "Phát hiện trùng IP khi tốt nghiệp, quan hệ đã bị tạm khóa.");
            }
            long elapsedHours = acceptedAt == null ? 0L
                    : (System.currentTimeMillis() - acceptedAt.getTime()) / 3_600_000L;
            if (elapsedHours < MIN_GRADUATION_HOURS) {
                con.rollback();
                return new ClaimResult(false, "Quan hệ Sư Đồ cần kéo dài ít nhất 48 giờ mới được tốt nghiệp.");
            }
            if (qDone < MIN_WEEKLY_QUESTS_FOR_GRAD) {
                con.rollback();
                return new ClaimResult(false, "Cần hoàn thành ít nhất 2 nhiệm vụ tuần cùng Sư phụ.");
            }

            mentorCapReached = countMentorGraduationsThisMonth(con, mPid) >= MAX_GRADUATIONS_PER_MONTH;

            final String updSql = "UPDATE mentor_relations SET status = 'GRADUATED', ended_at = NOW(), "
                    + "grad_reward_sent = 1, end_reason = 'GRADUATED_15B', "
                    + "mentor_points_earned = mentor_points_earned + ? "
                    + "WHERE id = ? AND status = 'ACTIVE' AND grad_reward_sent = 0";
            try (PreparedStatement upd = con.prepareStatement(updSql)) {
                upd.setInt(1, mentorCapReached ? 0 : 100);
                upd.setLong(2, relationId);
                if (upd.executeUpdate() != 1) {
                    con.rollback();
                    return new ClaimResult(false, "Không thể hoàn tất tốt nghiệp.");
                }
            }
            con.commit();
            uncacheRelationById(relationId, mPid, aPid);
            invalidateStatusCache(mPid, aPid);
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[NewbieMentorService] graduateApprentice error: " + e.getMessage() + "\n");
            return new ClaimResult(false, "Lỗi hệ thống khi tốt nghiệp.");
        } finally {
            safeClose(con);
        }

        Timestamp exp = new Timestamp(System.currentTimeMillis() + INBOX_EXPIRE_MS);
        // Apprentice reward: 1983 (bound opt 30)
        RewardInboxDAO.enqueueReward(aAccId, aPid, "MENTOR", "MNT:GRAD:" + relationId + ":A",
                "Rương Đệ Tử Xuất Sư (15B)", ITEM_APPRENTICE_GRAD_CHEST, 1, "[[30,0]]",
                0L, 0, 0, 0, exp);

        if (!mentorCapReached && mAccId > 0) {
            RewardInboxDAO.enqueueReward(mAccId, mPid, "MENTOR", "MNT:GRAD:" + relationId + ":M1",
                    "Tốt nghiệp đệ tử (Lệnh Bài Ân Sư)", ITEM_MENTOR_TOKEN, 1, "[[30,0]]",
                    0L, 150, 0, 0, exp);
            RewardInboxDAO.enqueueReward(mAccId, mPid, "MENTOR", "MNT:GRAD:" + relationId + ":M2",
                    "Thưởng Sư Phụ tốt nghiệp", ITEM_VE_VONG_QUAY, 1, "[[30,0]]",
                    0L, 0, 0, 0, exp);
        }
        if (mPid > 0 && countMentorGraduationsTotal(mPid) >= 3) {
            Player mentor = Client.gI().getPlayer((long) mPid);
            if (mentor != null) {
                grantBadgeIfMissing(mentor, BADGE_AN_SU_VU_TRU, 365);
            }
            // If mentor is offline, checkPendingMentorBadge(player) grants BADGE_AN_SU_VU_TRU on next login.
        }
        return new ClaimResult(true, "Chúc mừng xuất sư! Quà đã gửi vào Hộp Thư Thưởng (huy hiệu #"
                + BADGE_AN_SU_VU_TRU + " mở sau 3 đệ tử tốt nghiệp).");
    }

    public void checkPendingMentorBadge(Player player) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM || player == null || !player.isPl() || player.isBot) {
            return;
        }
        int playerId = safePlayerId(player.id);
        if (playerId <= 0) {
            return;
        }
        loadActiveMentorRelationsForPlayer(playerId);
        if (hasBadge(player, BADGE_AN_SU_VU_TRU)) {
            return;
        }
        if (countMentorGraduationsTotal(playerId) >= 3) {
            if (grantBadgeIfMissing(player, BADGE_AN_SU_VU_TRU, 365) && player.session != null) {
                services.Service.gI().sendThongBao(player,
                        "Chúc mừng! Bạn đã nhận danh hiệu #" + BADGE_AN_SU_VU_TRU + " (Ân Sư Vũ Trụ)!");
            }
        }
    }

    public String formatMentorStatus(Player player) {
        if (!EventManager.FEATURE_MENTOR_SYSTEM) {
            return "Hệ thống Sư Đồ hiện đang tạm đóng.";
        }
        if (player == null || !player.isPl() || player.isBot) {
            return "Không khả dụng.";
        }
        int pid = safePlayerId(player.id);
        long pidKey = pid;
        long now = System.currentTimeMillis();
        while (true) {
            Long lastAt = mentorStatusCooldownByPlayer.get(pidKey);
            if (lastAt != null && now - lastAt < MENTOR_STATUS_COOLDOWN_MS) {
                String cached = mentorStatusCacheByPlayer.get(pidKey);
                if (cached != null) {
                    return cached;
                }
                return "Vui lòng chờ vài giây trước khi xem lại thông tin Sư Đồ.";
            }
            if (lastAt == null) {
                if (mentorStatusCooldownByPlayer.putIfAbsent(pidKey, now) == null) {
                    break;
                }
            } else if (mentorStatusCooldownByPlayer.replace(pidKey, lastAt, now)) {
                break;
            }
        }

        boolean loaded = loadActiveMentorRelationsForPlayer(pid);
        flushMentorWeeklyBuffer(false);

        long power = player.nPoint != null ? player.nPoint.power : 0L;
        String role;
        if (power >= MENTOR_MIN_POWER) {
            role = (player.session != null && player.session.actived)
                    ? "Đủ ĐK làm Sư Phụ (>= 15 tỷ SM)"
                    : "Cần mở thành viên để nhận đệ tử";
        } else if (power < APPRENTICE_MAX_POWER) {
            role = "Đủ ĐK nhận Sư Phụ (< 1.5 tỷ SM)";
        } else {
            role = "Đang tự luyện (1.5B–15B SM)";
        }

        Long asAppRel;
        Long mentorPid;
        TreeMap<Long, Long> sortedApps = null;
        synchronized (CACHE_LOCK) {
            asAppRel = activeRelByApprentice.get(pidKey);
            mentorPid = activeMentorByApprentice.get(pidKey);
            ConcurrentHashMap<Long, Long> appMap = activeRelByMentor.get(pidKey);
            if (appMap != null && !appMap.isEmpty()) {
                sortedApps = new TreeMap<>(appMap);
            }
        }
        int activeAppCount = sortedApps == null ? 0 : sortedApps.size();
        int gradTotal = countMentorGraduationsTotal(pid);
        boolean hasBadge36 = hasBadge(player, BADGE_AN_SU_VU_TRU);

        StringBuilder sb = new StringBuilder();
        sb.append("Vai trò: ").append(role);
        if (asAppRel != null && asAppRel > 0L && mentorPid != null && mentorPid > 0L) {
            sb.append("\nQuan hệ: Đang là Đệ Tử (Sư Phụ #").append(mentorPid).append(")");
            sb.append(formatWeeklyProgressLine(asAppRel));
        } else if (activeAppCount > 0) {
            sb.append("\nQuan hệ: Đang dạy ").append(activeAppCount).append("/").append(MAX_ACTIVE_APPRENTICES).append(" đệ tử");
            for (Map.Entry<Long, Long> entry : sortedApps.entrySet()) {
                Long appPid = entry.getKey();
                Long relId = entry.getValue();
                if (appPid != null && relId != null && relId > 0L) {
                    String line = formatWeeklyProgressLine(relId);
                    if (line.startsWith("\n")) {
                        line = line.substring(1);
                    }
                    sb.append("\n- Đệ tử #").append(appPid).append(": ").append(line);
                }
            }
        } else {
            sb.append("\nQuan hệ: Chưa có Sư Đồ đang hoạt động");
        }
        sb.append("\nTốt nghiệp đã dẫn dắt: ").append(gradTotal).append("/3")
                .append(hasBadge36 ? " [Đã có Danh hiệu #36]" : "");
        sb.append("\nHD: Cùng khu (<=500px) nhận +").append(APPRENTICE_EXP_BONUS_PCT)
                .append("% EXP & tính Q1-Q2 tuần. Đạt 15B SM + >=48h + >=2 Q tuần để Xuất Sư.");
        String result = sb.toString();
        if (loaded && Client.gI().getPlayer(pidKey) != null) {
            mentorStatusCacheByPlayer.put(pidKey, result);
        }
        return result;
    }

    private String formatWeeklyProgressLine(long relationId) {
        String weekKey = currentIsoWeekKey();
        final String sql = "SELECT q_mob_kill, q_boss_kill, q_side_task, q_tower_floor "
                + "FROM mentor_weekly_log WHERE relation_id = ? AND week_key = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, relationId);
            ps.setString(2, weekKey);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return "\nTuần " + weekKey + ": Q1 Quái " + rs.getInt("q_mob_kill") + "/" + TARGET_Q1_MOB
                            + " | Q2 Boss " + rs.getInt("q_boss_kill") + "/" + TARGET_Q2_BOSS
                            + " | Q3 BM " + rs.getInt("q_side_task") + "/" + TARGET_Q3_SIDE_TASK
                            + " | Q4 Tháp " + rs.getInt("q_tower_floor") + "/" + TARGET_Q4_TOWER;
                }
            }
        } catch (Exception ignored) {
        }
        return "\nTuần " + weekKey + ": Chưa có tiến độ Q1-Q4";
    }

    private int resolveBadgeEffectId(int badgeId) {
        int targetEffectId = badgeId;
        if (Manager.BAGES_TEMPLATES != null) {
            for (BagesTemplate tpl : Manager.BAGES_TEMPLATES) {
                if (tpl != null && tpl.id == badgeId) {
                    targetEffectId = tpl.idEffect;
                    break;
                }
            }
        }
        return targetEffectId;
    }

    private boolean hasBadge(Player player, int badgeId) {
        if (player == null || badgeId <= 0) {
            return false;
        }
        int targetEffectId = resolveBadgeEffectId(badgeId);
        List<BadgesData> list;
        synchronized (player) {
            list = player.dataBadges;
        }
        if (list == null) {
            return false;
        }
        synchronized (list) {
            for (BadgesData bd : list) {
                if (bd != null && (bd.idBadGes == targetEffectId || bd.idBadGes == badgeId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean grantBadgeIfMissing(Player player, int badgeId, int days) {
        if (player == null || badgeId <= 0 || days <= 0) {
            return false;
        }
        int targetEffectId = resolveBadgeEffectId(badgeId);
        List<BadgesData> list = player.dataBadges;
        if (list == null) {
            synchronized (player) {
                if (player.dataBadges == null) {
                    player.dataBadges = new ArrayList<>();
                }
                list = player.dataBadges;
            }
        }
        synchronized (list) {
            for (BadgesData bd : list) {
                if (bd != null && (bd.idBadGes == targetEffectId || bd.idBadGes == badgeId)) {
                    return false;
                }
            }
            new BadgesData(player, targetEffectId, days, false);
            return true;
        }
    }

    private int countMentorGraduationsTotal(int mentorPid) {
        final String sql = "SELECT COUNT(*) FROM mentor_relations "
                + "WHERE mentor_player_id = ? AND status = 'GRADUATED'";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, mentorPid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (Exception e) {
            Logger.warning("[NewbieMentorService] countMentorGraduationsTotal error: " + e.getMessage() + "\n");
            return 0;
        }
    }

    private boolean enqueueWeeklyQuestReward(int accId, int pid, long relId, String weekKey, int qNo, boolean isMentor) {
        Timestamp exp = new Timestamp(System.currentTimeMillis() + INBOX_EXPIRE_MS);
        String ref = "MNT:W:" + relId + ":" + weekKey + ":Q" + qNo + ":" + (isMentor ? "M" : "A");
        String title = (isMentor ? "Sư phụ" : "Đệ tử") + " - NV Tuần #" + qNo;
        if (isMentor) {
            switch (qNo) {
                case 1:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            ITEM_XU_CODEX, 5, "[[30,0]]", 0L, 0, 0, 0, exp);
                case 2:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            -1, 0, null, 0L, 30, 0, 0, exp);
                case 3:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            ITEM_RUONG_BP_1, 1, "[[30,0]]", 0L, 0, 0, 0, exp);
                case 4:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            ITEM_MANH_HUY_DIET, 1, "[[30,0]]", 0L, 0, 0, 0, exp);
                default:
                    return false;
            }
        } else {
            switch (qNo) {
                case 1:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            ITEM_BUA_TRI_TUE, 1, "[[30,0],[93,1]]", 0L, 30, 0, 0, exp);
                case 2:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            ITEM_GOI_DAU_7, 1, "[[30,0]]", 0L, 50, 0, 0, exp);
                case 3:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            -1, 0, null, 500_000L, 40, 0, 0, exp);
                case 4:
                    return RewardInboxDAO.enqueueReward(accId, pid, "MENTOR", ref, title,
                            ITEM_XU_THAP, 50, "[[30,0]]", 0L, 50, 0, 0, exp);
                default:
                    return false;
            }
        }
    }

    // =========================================================================
    // FLUSHERS & DB HELPERS
    // =========================================================================

    private void flushActiveTimers() {
        for (Map.Entry<Integer, ActiveTracker> entry : activeTrackers.entrySet()) {
            flushSingleActiveTimer(entry.getKey());
        }
    }

    private void flushSingleActiveTimer(int accountId) {
        ActiveTracker tr = activeTrackers.get(accountId);
        if (tr == null) {
            return;
        }
        int deltaSec;
        synchronized (tr) {
            deltaSec = tr.bufferedSec;
            if (deltaSec <= 0) {
                return;
            }
            tr.bufferedSec = 0;
        }
        final String sql = "UPDATE newbie_7day_progress "
                + "SET unlocked_day = IF(last_active_date IS NOT NULL AND last_active_date < CURDATE() AND unlocked_day < 7, unlocked_day + 1, unlocked_day), "
                + "active_sec_today = IF(last_active_date IS NOT NULL AND last_active_date < CURDATE(), ?, active_sec_today + ?), "
                + "last_active_date = CURDATE() "
                + "WHERE account_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, deltaSec);
            ps.setInt(2, deltaSec);
            ps.setInt(3, accountId);
            ps.executeUpdate();
        } catch (Exception e) {
            synchronized (tr) {
                tr.bufferedSec += deltaSec;
            }
            Logger.warning("[NewbieMentorService] flushSingleActiveTimer error: " + e.getMessage() + "\n");
        }
    }

    public void flushMentorWeeklyBuffer() {
        flushMentorWeeklyBuffer(false);
    }

    public void flushMentorWeeklyBuffer(boolean force) {
        if (weeklyBuffer.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!force) {
            while (true) {
                long prev = lastFlushMs.get();
                if (now - prev < MENTOR_FLUSH_MIN_GAP_MS) {
                    return;
                }
                if (lastFlushMs.compareAndSet(prev, now)) {
                    break;
                }
            }
        } else {
            lastFlushMs.set(now);
        }
        String weekKey = currentIsoWeekKey();
        final String sql = "INSERT INTO mentor_weekly_log "
                + "(relation_id, week_key, q_mob_kill, q_boss_kill, q_side_task, q_tower_floor) "
                + "VALUES (?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "q_mob_kill = q_mob_kill + VALUES(q_mob_kill), "
                + "q_boss_kill = q_boss_kill + VALUES(q_boss_kill), "
                + "q_side_task = q_side_task + VALUES(q_side_task), "
                + "q_tower_floor = q_tower_floor + VALUES(q_tower_floor)";
        List<Map.Entry<Long, WeeklyDelta>> drained = new ArrayList<>();
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            int batchCount = 0;
            for (Map.Entry<Long, WeeklyDelta> entry : weeklyBuffer.entrySet()) {
                WeeklyDelta d = entry.getValue().drain();
                if (d.isEmpty()) {
                    continue;
                }
                drained.add(new java.util.AbstractMap.SimpleEntry<>(entry.getKey(), d));
                ps.setLong(1, entry.getKey());
                ps.setString(2, weekKey);
                ps.setInt(3, d.mobKill);
                ps.setInt(4, d.bossKill);
                ps.setInt(5, d.sideTask);
                ps.setInt(6, d.towerFloor);
                ps.addBatch();
                batchCount++;
            }
            if (batchCount > 0) {
                ps.executeBatch();
            }
        } catch (Exception e) {
            for (Map.Entry<Long, WeeklyDelta> item : drained) {
                weeklyBuffer.computeIfAbsent(item.getKey(), k -> new WeeklyDelta()).add(item.getValue());
            }
            Logger.warning("[NewbieMentorService] flushMentorWeeklyBuffer error: " + e.getMessage() + "\n");
        }
    }

    private List<NewbieRewardDef> loadRewardsCached() {
        long now = System.currentTimeMillis();
        if (!rewardCache.isEmpty() && now - rewardCacheLoadedAt < REWARD_CACHE_TTL_MS) {
            return rewardCache;
        }
        List<NewbieRewardDef> list = new ArrayList<>();
        final String sql = "SELECT day_no, claim_type, title, min_online_sec, req_task_id, req_power, "
                + "req_extra_key, reward_gold, reward_gem, items_json, badge_id, badge_days "
                + "FROM newbie_7day_rewards WHERE enabled = 1 ORDER BY day_no ASC, claim_type ASC";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new NewbieRewardDef(
                        rs.getInt("day_no"),
                        rs.getString("claim_type"),
                        rs.getString("title"),
                        rs.getInt("min_online_sec"),
                        rs.getInt("req_task_id"),
                        rs.getLong("req_power"),
                        rs.getString("req_extra_key"),
                        rs.getLong("reward_gold"),
                        rs.getInt("reward_gem"),
                        rs.getString("items_json"),
                        rs.getInt("badge_id"),
                        rs.getInt("badge_days")
                ));
            }
            rewardCache = Collections.unmodifiableList(list);
            rewardCacheLoadedAt = now;
        } catch (Exception e) {
            Logger.warning("[NewbieMentorService] loadRewardsCached error: " + e.getMessage() + "\n");
        }
        return rewardCache;
    }

    private NewbieRewardDef findRewardDef(int dayNo, String claimType) {
        for (NewbieRewardDef def : loadRewardsCached()) {
            if (def.dayNo == dayNo && claimType.equalsIgnoreCase(def.claimType)) {
                return def;
            }
        }
        return null;
    }

    private int countIpSignups30d(Connection con, String ipHash) throws Exception {
        if (ipHash == null || ipHash.isEmpty()) {
            return 0;
        }
        final String sql = "SELECT COUNT(*) FROM newbie_7day_progress "
                + "WHERE ip_hash = ? AND started_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ipHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private boolean isMentorAccountEligible(Connection con, int accountId, long playerId) throws Exception {
        final String ageSql = "SELECT DATEDIFF(NOW(), create_time) AS age_days, ban FROM account WHERE id = ? LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(ageSql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                if (rs.getInt("ban") != 0 || rs.getInt("age_days") < MIN_MENTOR_ACCOUNT_AGE_DAYS) {
                    return false;
                }
            }
        }
        final String riskSql = "SELECT risk_score FROM player_suspicion_scores WHERE player_id = ? LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(riskSql)) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt("risk_score") >= MAX_MENTOR_RISK_SCORE) {
                    return false;
                }
            }
        } catch (Exception ignored) {
            // Table may not exist on older staging DB; fail open only for missing optional score table
        }
        return true;
    }

    private boolean hasSharedIpWithin7Days(Connection con, String mIpHash, String aIpHash,
            long mentorId, long apprenticeId) throws Exception {
        if (mIpHash.isEmpty() || aIpHash.isEmpty()) {
            return false;
        }
        final String sql = "SELECT 1 FROM mentor_relations "
                + "WHERE requested_at >= DATE_SUB(NOW(), INTERVAL 7 DAY) "
                + "AND ((mentor_player_id = ? AND apprentice_ip_hash = ?) "
                + "OR (apprentice_player_id = ? AND mentor_ip_hash = ?)) LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, safePlayerId(mentorId));
            ps.setString(2, aIpHash);
            ps.setInt(3, safePlayerId(apprenticeId));
            ps.setString(4, mIpHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int countMentorActive(Connection con, int mentorPid) throws Exception {
        final String sql = "SELECT COUNT(*) FROM mentor_relations WHERE mentor_player_id = ? AND status = 'ACTIVE'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, mentorPid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int countMentorGraduationsThisMonth(Connection con, int mentorPid) throws Exception {
        final String sql = "SELECT COUNT(*) FROM mentor_relations "
                + "WHERE mentor_player_id = ? AND status = 'GRADUATED' "
                + "AND ended_at >= DATE_FORMAT(NOW(), '%Y-%m-01 00:00:00')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, mentorPid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private String checkApprenticeEligibility(Connection con, int apprenticePid) throws Exception {
        final String sql = "SELECT status, ended_at FROM mentor_relations "
                + "WHERE apprentice_player_id = ? ORDER BY id DESC LIMIT 5";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, apprenticePid);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String st = rs.getString("status");
                    if ("ACTIVE".equals(st)) {
                        return "Đệ tử hiện đã có Sư phụ.";
                    }
                    if ("GRADUATED".equals(st)) {
                        return "Đệ tử đã từng tốt nghiệp Sư Đồ trước đó.";
                    }
                    if ("BROKEN".equals(st)) {
                        Timestamp ended = rs.getTimestamp("ended_at");
                        if (ended != null) {
                            long hours = (System.currentTimeMillis() - ended.getTime()) / 3_600_000L;
                            if (hours < BREAK_COOLDOWN_HOURS) {
                                return "Đệ tử đang trong cooldown 24 giờ sau khi rời Sư phụ cũ.";
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private void suspendRelation(Connection con, long relationId, String reason) throws Exception {
        final String sql = "UPDATE mentor_relations SET status = 'SUSPENDED', ended_at = NOW(), end_reason = ? "
                + "WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, truncate(reason, 100));
            ps.setLong(2, relationId);
            ps.executeUpdate();
        }
    }

    private void cacheActiveRelation(long relationId, long mentorPid, long apprenticePid) {
        if (relationId <= 0L || mentorPid <= 0L || apprenticePid <= 0L) {
            return;
        }
        synchronized (CACHE_LOCK) {
            relationEndpointsById.put(relationId, new long[]{mentorPid, apprenticePid});
            activeRelByApprentice.put(apprenticePid, relationId);
            activeMentorByApprentice.put(apprenticePid, mentorPid);
            activeRelByMentor.computeIfAbsent(mentorPid, k -> new ConcurrentHashMap<>()).put(apprenticePid, relationId);
            bumpPlayerEpochLocked(mentorPid);
            bumpPlayerEpochLocked(apprenticePid);
        }
    }

    private void uncacheRelationById(long relationId) {
        uncacheRelationById(relationId, 0L, 0L);
    }

    private void uncacheRelationById(long relationId, long mentorPid, long apprenticePid) {
        if (relationId <= 0L) {
            return;
        }
        synchronized (CACHE_LOCK) {
            Set<Long> affectedPids = new HashSet<>();
            long[] pair = relationEndpointsById.remove(relationId);
            long mPid = mentorPid > 0L ? mentorPid : (pair != null ? pair[0] : 0L);
            long aPid = apprenticePid > 0L ? apprenticePid : (pair != null ? pair[1] : 0L);
            if (mPid > 0L) {
                affectedPids.add(mPid);
            }
            if (aPid > 0L) {
                affectedPids.add(aPid);
            }
            if (aPid > 0L) {
                Long curRel = activeRelByApprentice.get(aPid);
                if (curRel != null && curRel.longValue() == relationId) {
                    activeRelByApprentice.put(aPid, 0L);
                    activeMentorByApprentice.remove(aPid);
                }
            } else {
                activeRelByApprentice.forEach((k, v) -> {
                    if (Long.valueOf(relationId).equals(v)) {
                        activeRelByApprentice.put(k, 0L);
                        activeMentorByApprentice.remove(k);
                        affectedPids.add(k);
                    }
                });
            }
            if (mPid > 0L) {
                ConcurrentHashMap<Long, Long> apps = activeRelByMentor.get(mPid);
                if (apps != null) {
                    if (aPid > 0L) {
                        apps.remove(aPid, relationId);
                    } else {
                        apps.entrySet().removeIf(e -> Long.valueOf(relationId).equals(e.getValue()));
                    }
                    if (apps.isEmpty()) {
                        activeRelByMentor.remove(mPid, apps);
                    }
                }
            } else {
                activeRelByMentor.entrySet().removeIf(entry -> {
                    ConcurrentHashMap<Long, Long> apps = entry.getValue();
                    boolean removed = apps.entrySet().removeIf(e -> Long.valueOf(relationId).equals(e.getValue()));
                    if (removed) {
                        affectedPids.add(entry.getKey());
                    }
                    return apps.isEmpty();
                });
            }
            for (Long pid : affectedPids) {
                bumpPlayerEpochLocked(pid);
            }
        }
    }

    private boolean loadActiveMentorRelationsForPlayer(long playerId) {
        long pid = safePlayerId(playerId);
        if (pid <= 0L) {
            return false;
        }
        long epoch = getPlayerEpoch(pid);
        final String sql = "SELECT id, mentor_player_id, apprentice_player_id FROM mentor_relations "
                + "WHERE status = 'ACTIVE' AND (mentor_player_id = ? OR apprentice_player_id = ?)";
        long foundAppRel = 0L;
        long foundAppMentor = 0L;
        List<long[]> loadedEndpoints = new ArrayList<>();
        Map<Long, Long> mentorApps = new HashMap<>();
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, (int) pid);
            ps.setInt(2, (int) pid);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long relId = rs.getLong("id");
                    long mPid = rs.getInt("mentor_player_id");
                    long aPid = rs.getInt("apprentice_player_id");
                    if (relId <= 0L || mPid <= 0L || aPid <= 0L) {
                        continue;
                    }
                    loadedEndpoints.add(new long[]{relId, mPid, aPid});
                    if (aPid == pid) {
                        foundAppRel = relId;
                        foundAppMentor = mPid;
                    }
                    if (mPid == pid) {
                        mentorApps.put(aPid, relId);
                    }
                }
            }
            if (Client.gI().getPlayer(pid) == null) {
                return false;
            }
            synchronized (CACHE_LOCK) {
                if (getPlayerEpochLocked(pid) != epoch || Client.gI().getPlayer(pid) == null) {
                    return false;
                }
                for (long[] ep : loadedEndpoints) {
                    relationEndpointsById.put(ep[0], new long[]{ep[1], ep[2]});
                }
                activeRelByApprentice.put(pid, foundAppRel);
                if (foundAppRel > 0L && foundAppMentor > 0L) {
                    activeMentorByApprentice.put(pid, foundAppMentor);
                } else {
                    activeMentorByApprentice.remove(pid);
                }
                if (mentorApps.isEmpty()) {
                    activeRelByMentor.remove(pid);
                } else {
                    ConcurrentHashMap<Long, Long> existing =
                            activeRelByMentor.computeIfAbsent(pid, k -> new ConcurrentHashMap<>());
                    existing.entrySet().removeIf(e -> !mentorApps.containsKey(e.getKey()));
                    existing.putAll(mentorApps);
                }
                bumpPlayerEpochLocked(pid);
            }
            return true;
        } catch (Exception e) {
            Logger.warning("[NewbieMentorService] loadActiveMentorRelationsForPlayer error: " + e.getMessage() + "\n");
            return false;
        }
    }

    private Long getCachedActiveRelationId(long mentorId, long apprenticeId) {
        long mPid = safePlayerId(mentorId);
        long aPid = safePlayerId(apprenticeId);
        Long cachedMentor = activeMentorByApprentice.get(aPid);
        if (cachedMentor != null && cachedMentor == mPid) {
            Long relId = activeRelByApprentice.get(aPid);
            if (relId != null && relId > 0L) {
                return relId;
            }
        }
        ConcurrentHashMap<Long, Long> apps = activeRelByMentor.get(mPid);
        if (apps != null) {
            Long relId = apps.get(aPid);
            if (relId != null && relId > 0L) {
                return relId;
            }
        }
        return null;
    }

    private Long getOrLoadActiveRelationIdByApprentice(long apprenticeId) {
        long aPid = safePlayerId(apprenticeId);
        Long cached = activeRelByApprentice.get(aPid);
        if (cached != null) {
            return cached > 0L ? cached : null;
        }
        return findActiveRelationIdByApprentice(aPid);
    }

    private Long findActiveRelationId(long mentorId, long apprenticeId) {
        long mPid = safePlayerId(mentorId);
        long aPid = safePlayerId(apprenticeId);
        Long cached = getCachedActiveRelationId(mPid, aPid);
        if (cached != null) {
            return cached;
        }
        long mEpoch;
        long aEpoch;
        synchronized (CACHE_LOCK) {
            mEpoch = getPlayerEpochLocked(mPid);
            aEpoch = getPlayerEpochLocked(aPid);
        }
        final String sql = "SELECT id FROM mentor_relations "
                + "WHERE mentor_player_id = ? AND apprentice_player_id = ? AND status = 'ACTIVE' LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, (int) mPid);
            ps.setInt(2, (int) aPid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long relId = rs.getLong("id");
                    synchronized (CACHE_LOCK) {
                        if (getPlayerEpochLocked(mPid) == mEpoch && getPlayerEpochLocked(aPid) == aEpoch) {
                            cacheActiveRelation(relId, mPid, aPid);
                        }
                    }
                    return relId;
                }
                return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private Long findActiveRelationIdByApprentice(long apprenticeId) {
        long aPid = safePlayerId(apprenticeId);
        long aEpoch = getPlayerEpoch(aPid);
        final String sql = "SELECT id, mentor_player_id FROM mentor_relations "
                + "WHERE apprentice_player_id = ? AND status = 'ACTIVE' LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, (int) aPid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long relId = rs.getLong("id");
                    long mPid = rs.getInt("mentor_player_id");
                    synchronized (CACHE_LOCK) {
                        if (getPlayerEpochLocked(aPid) == aEpoch) {
                            cacheActiveRelation(relId, mPid, aPid);
                        }
                    }
                    return relId;
                }
                synchronized (CACHE_LOCK) {
                    if (getPlayerEpochLocked(aPid) == aEpoch) {
                        activeRelByApprentice.put(aPid, 0L);
                        activeMentorByApprentice.remove(aPid);
                        bumpPlayerEpochLocked(aPid);
                    }
                }
                return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static int mentorPointsForQuest(int questNo) {
        switch (questNo) {
            case 1: return 15;
            case 2: return 25;
            case 3: return 20;
            case 4: return 30;
            default: return 0;
        }
    }

    private static String ensureOpt30Json(JsonElement optsEl) {
        JsonArray out = new JsonArray();
        boolean has30 = false;
        if (optsEl != null && optsEl.isJsonArray()) {
            for (JsonElement pairEl : optsEl.getAsJsonArray()) {
                if (pairEl != null && pairEl.isJsonArray()) {
                    JsonArray pair = pairEl.getAsJsonArray();
                    if (pair.size() >= 2) {
                        int optId = pair.get(0).getAsInt();
                        if (optId == OPT_KHONG_GIAO_DICH) {
                            has30 = true;
                        }
                        if (optId >= 0 && optId <= 254) {
                            JsonArray copy = new JsonArray();
                            copy.add(optId);
                            copy.add(pair.get(1).getAsInt());
                            out.add(copy);
                        }
                    }
                }
            }
        }
        if (!has30) {
            JsonArray lock = new JsonArray();
            lock.add(OPT_KHONG_GIAO_DICH);
            lock.add(0);
            out.add(lock);
        }
        return out.toString();
    }

    private static String currentIsoWeekKey() {
        LocalDate now = LocalDate.now(VN_ZONE);
        WeekFields wf = WeekFields.of(DayOfWeek.MONDAY, 4);
        int week = now.get(wf.weekOfWeekBasedYear());
        int year = now.get(wf.weekBasedYear());
        return String.format("%04d-W%02d", year, week);
    }

    private static boolean areSameZoneNearby(Player a, Player b) {
        if (a.zone == null || b.zone == null || a.zone != b.zone) {
            return false;
        }
        if (a.location == null || b.location == null) {
            return true;
        }
        int dx = a.location.x - b.location.x;
        int dy = a.location.y - b.location.y;
        return (long) dx * dx + (long) dy * dy <= (long) SAME_MAP_MAX_DISTANCE_PX * SAME_MAP_MAX_DISTANCE_PX;
    }

    private static boolean isValidRealPlayer(Player p) {
        return p != null && p.isPl() && !p.isBot && p.session != null && p.session.userId > 0;
    }

    private static int safePlayerId(long id) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, id));
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static void safeRollback(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (Exception ignored) {
            }
        }
    }

    private static void safeClose(Connection con) {
        if (con != null) {
            try {
                con.setAutoCommit(true);
            } catch (Exception ignored) {
            }
            try {
                con.close();
            } catch (Exception ignored) {
            }
        }
    }
}
