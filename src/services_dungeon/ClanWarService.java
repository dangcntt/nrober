package services_dungeon;

import clan.Clan;
import clan.ClanMember;
import database.RewardInboxDAO;
import database.SecurityAuditDAO;
import event.EventManager;
import map.Map;
import map.Zone;
import map.service.ChangeMapService;
import map.service.MapService;
import player.Player;
import server.Client;
import server.DBConnecter;
import services.Service;
import utils.Logger;
import utils.Util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bang Chiến Liên Kênh (3 Lãnh Địa: Trái Đất 186, Namếc 187, Xayda 188).
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_CLAN_WAR} (mặc định {@code false}).
 *
 * <p><b>LƯU Ý MAP:</b> Bản nháp {@code draft_sprint7_clanwar_codex.sql} tạm tái dùng
 * {@code tile_id=42, bg_id=1}. KHÔNG bật {@code FEATURE_CLAN_WAR} cho tới khi có file
 * {@code data/map/tile_map_data/{186,187,188}} và {@code item_bg_map_data/{186,187,188}} thật trên đĩa.</p>
 *
 * <p>Bảng DB khớp {@code draft_sprint7_clanwar_codex.sql}:
 * {@code clan_territory}, {@code clan_war_log}, và cột mở rộng của {@code clan}:
 * {@code war_points}, {@code treasury_gold}, {@code last_war_territory}.</p>
 */
public class ClanWarService {

    private static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static ClanWarService instance;

    public static ClanWarService gI() {
        if (instance == null) {
            instance = new ClanWarService();
        }
        return instance;
    }

    // =========================================================================
    // Hằng số cấu hình (Spec 01 §5.1, §5.3, §5.4)
    // =========================================================================
    public static final int TERRITORY_TRAI_DAT = 0;
    public static final int TERRITORY_NAMEC = 1;
    public static final int TERRITORY_XAYDA = 2;

    public static final int MAP_TRAI_DAT = 186;
    public static final int MAP_NAMEC = 187;
    public static final int MAP_XAYDA = 188;

    public static final int[] TERRITORY_MAPS = {MAP_TRAI_DAT, MAP_NAMEC, MAP_XAYDA};
    public static final String[] TERRITORY_NAMES = {
        "Lãnh Địa Trái Đất",
        "Lãnh Địa Namếc",
        "Lãnh Địa Xayda"
    };

    /** Boss Hộ Vệ Lãnh Địa (dải -995..-997, không xung đột WorldBoss -988..-992 hay GuildBoss -980..-986). */
    public static final int BOSS_ID_WAR_GUARDIAN = -995;

    // Lịch thi đấu: Thứ 3 / Thứ 5 / Chủ Nhật 21:15 – 22:00 (né BlackBallWar 20:00–21:00)
    public static final LocalTime WAR_START_TIME = LocalTime.of(21, 15);
    public static final LocalTime WAR_END_TIME = LocalTime.of(22, 0);

    // Điểm số & chống gian lận
    public static final int SCORE_ALTAR_HOLD = 10;       // +10 / 5s giữ tế đàn
    public static final int SCORE_PK_KILL = 5;           // +5 / kill hợp lệ
    public static final int SCORE_GUARDIAN_TOTAL = 100;  // 60 top dmg + 40 last-hit
    public static final int SCORE_GUARDIAN_TOP_DMG = 60;
    public static final int SCORE_GUARDIAN_LAST_HIT = 40;

    public static final long KILL_COOLDOWN_MS = 30_000L;
    public static final int MAX_SCORED_KILLS_PER_PAIR = 3;
    public static final int MIN_JOIN_DAYS = 2;

    // Quyền lợi chiếm đóng (7 ngày, thành viên joinTime >= 48h)
    public static final int OWNERSHIP_EXP_BONUS_PCT = 5;
    public static final int OWNERSHIP_GOLD_BONUS_PCT = 5;
    public static final long DAILY_TERRITORY_TAX_GOLD = 25_000_000L; // kiểm soát lạm phát S2b

    // Phần thưởng kết trận
    public static final int WIN_CLAN_WAR_POINTS = 100;
    public static final long WIN_CLAN_TREASURY_GOLD = 50_000_000L;
    public static final short ITEM_HONOR_COIN = 1911;
    public static final int BADGE_CLAN_CHAMPION = 29;
    public static final int WIN_LEADER_HONOR = 300;
    public static final int WIN_MEMBER_HONOR = 120;

    private static final int TICK_INTERVAL_SEC = 5;
    private static final int FLUSH_EVERY_TICKS = 6; // 30s
    private static final long REWARD_EXPIRE_MS = 14L * 24L * 60L * 60L * 1000L;
    private static final long MANUAL_ROUND_DURATION_MS = 45L * 60L * 1000L;

    public static final class TerritoryInfo {
        public final int territoryId;
        public final int mapId;
        public final String name;
        public final int ownerClanId;
        public final long capturedAt;
        public final String seasonKey;

        public TerritoryInfo(int territoryId, int ownerClanId, long capturedAt, String seasonKey) {
            this.territoryId = territoryId;
            this.mapId = getMapIdByTerritory(territoryId);
            this.name = (territoryId >= 0 && territoryId < TERRITORY_NAMES.length)
                    ? TERRITORY_NAMES[territoryId] : "Lãnh Địa #" + territoryId;
            this.ownerClanId = ownerClanId;
            this.capturedAt = capturedAt;
            this.seasonKey = seasonKey != null ? seasonKey : "";
        }
    }

    public static final class WarScoreRow {
        public final int clanId;
        public final int score;
        public final int kills;

        public WarScoreRow(int clanId, int score, int kills) {
            this.clanId = clanId;
            this.score = score;
            this.kills = kills;
        }
    }

    private static final class ClanScoreAcc {
        final AtomicInteger score = new AtomicInteger(0);
        final AtomicInteger kills = new AtomicInteger(0);
        volatile boolean dirty;
    }

    private static final class KillPairRecord {
        volatile long lastScoredMs;
        final AtomicInteger count = new AtomicInteger(0);
    }

    private static final class TerritoryRound {
        final int territoryId;
        volatile boolean active;
        volatile boolean manualOpen;
        volatile long endsAtMs;
        volatile int altarHolderClanId = -1;
        final ConcurrentHashMap<Integer, ClanScoreAcc> scores = new ConcurrentHashMap<>();
        final ConcurrentHashMap<String, KillPairRecord> killPairs = new ConcurrentHashMap<>();
        volatile String seasonKey = "2027-S1";

        TerritoryRound(int territoryId) {
            this.territoryId = territoryId;
        }
    }

    private final TerritoryRound[] rounds = {
        new TerritoryRound(TERRITORY_TRAI_DAT),
        new TerritoryRound(TERRITORY_NAMEC),
        new TerritoryRound(TERRITORY_XAYDA)
    };
    private final ConcurrentHashMap<Integer, Integer> ownerCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Integer> clanFlagColors = new ConcurrentHashMap<>();
    private volatile long ownerCacheLoadedAtMs;
    private volatile ScheduledExecutorService scheduler;
    private int tickCounter;

    private ClanWarService() {
    }

    // =========================================================================
    // Helpers cờ, lịch & map
    // =========================================================================
    public static boolean isEnabled() {
        return EventManager.FEATURE_CLAN_WAR;
    }

    public static boolean isClanWarMap(int mapId) {
        return getTerritoryIdByMap(mapId) >= 0;
    }

    public static int getTerritoryIdByMap(int mapId) {
        if (mapId == MAP_TRAI_DAT) {
            return TERRITORY_TRAI_DAT;
        }
        if (mapId == MAP_NAMEC) {
            return TERRITORY_NAMEC;
        }
        if (mapId == MAP_XAYDA) {
            return TERRITORY_XAYDA;
        }
        return -1;
    }

    public static int getMapIdByTerritory(int territoryId) {
        if (territoryId >= 0 && territoryId < TERRITORY_MAPS.length) {
            return TERRITORY_MAPS[territoryId];
        }
        return -1;
    }

    public static boolean isWarWindowActive() {
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        DayOfWeek dow = now.getDayOfWeek();
        boolean validDay = (dow == DayOfWeek.TUESDAY || dow == DayOfWeek.THURSDAY || dow == DayOfWeek.SUNDAY);
        if (!validDay) {
            return false;
        }
        LocalTime t = now.toLocalTime();
        return !t.isBefore(WAR_START_TIME) && t.isBefore(WAR_END_TIME);
    }

    public boolean isWarOpen(int territoryId) {
        if (!isEnabled() || !isValidTerritory(territoryId)) {
            return false;
        }
        return rounds[territoryId].active || isWarWindowActive();
    }

    public String getCurrentSeasonKey(int territoryId) {
        TerritoryInfo info = loadTerritoryFromDb(territoryId);
        if (info != null && !info.seasonKey.isEmpty()) {
            return info.seasonKey;
        }
        return "2027-S1";
    }

    // =========================================================================
    // Vào Lãnh Địa Liên Kênh (zoneId = 0 duy nhất cho mọi kênh)
    // =========================================================================
    public boolean joinTerritory(Player player, int territoryId) {
        if (!isEnabled()) {
            notifyPlayer(player, "Bang Chiến Liên Kênh hiện chưa mở.");
            return false;
        }
        if (!isValidTerritory(territoryId)) {
            notifyPlayer(player, "Lãnh địa không hợp lệ.");
            return false;
        }
        if (!isRealClanMember(player)) {
            notifyPlayer(player, "Bạn cần gia nhập bang hội để tham gia Bang Chiến.");
            return false;
        }
        if (player.clanMember.getNumDateFromJoinTimeToToday() < MIN_JOIN_DAYS) {
            notifyPlayer(player, "Cần ở trong bang tối thiểu " + MIN_JOIN_DAYS + " ngày để tham chiến.");
            return false;
        }
        if (!isWarOpen(territoryId)) {
            notifyPlayer(player, "Bang Chiến diễn ra vào Thứ 3 / Thứ 5 / Chủ Nhật lúc 21:15–22:00.");
            return false;
        }

        int mapId = getMapIdByTerritory(territoryId);
        Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.zones == null || map.zones.isEmpty()) {
            notifyPlayer(player, "Bản đồ Bang Chiến (" + mapId + ") chưa sẵn sàng trên server.");
            return false;
        }
        Zone warZone = map.zones.get(0); // Liên kênh: gom tất cả vào 1 zone chiến trường duy nhất
        if (warZone == null) {
            notifyPlayer(player, "Khu chiến trường chưa sẵn sàng.");
            return false;
        }

        startRoundIfNeeded(territoryId);
        int spawnX = 350;
        ChangeMapService.gI().changeMapInYard(player, warZone, spawnX);
        assignClanFlag(player, warZone);
        notifyPlayer(player, "Đã vào " + TERRITORY_NAMES[territoryId] + " (Liên Kênh)!");
        return true;
    }

    /** Tự động gán cùng màu cờ cho thành viên cùng bang (mẫu BlackBallWarService). */
    private void assignClanFlag(Player player, Zone warZone) {
        if (player == null || player.clan == null || player.isBoss) {
            return;
        }
        int flag = clanFlagColors.computeIfAbsent(player.clan.id, k -> Util.nextInt(1, 7));
        if (warZone != null) {
            List<Player> players = warZone.getPlayers();
            for (Player pl : players) {
                if (pl != null && pl.clan != null && !pl.equals(player) && pl.clan.id == player.clan.id && pl.cFlag > 0) {
                    flag = pl.cFlag;
                    clanFlagColors.put(player.clan.id, flag);
                    break;
                }
            }
        }
        Service.gI().changeFlag(player, flag);
    }

    // =========================================================================
    // Điều khiển vòng đấu & Tick điểm Tế Đàn (5s/tick)
    // =========================================================================
    private final java.util.concurrent.ConcurrentHashMap<Integer, boss.SprintEventBoss> guardians = new java.util.concurrent.ConcurrentHashMap<>();

    private static long computeCurrentWindowEndMs() {
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        ZonedDateTime end = now.toLocalDate().atTime(WAR_END_TIME).atZone(SERVER_ZONE);
        long endMs = end.toInstant().toEpochMilli();
        return endMs > System.currentTimeMillis()
                ? endMs
                : System.currentTimeMillis() + MANUAL_ROUND_DURATION_MS;
    }

    public void startRoundIfNeeded(int territoryId) {
        if (!isEnabled() || !isValidTerritory(territoryId)) {
            return;
        }
        TerritoryRound round = rounds[territoryId];
        synchronized (round) {
            if (!round.active) {
                round.scores.clear();
                round.killPairs.clear();
                round.altarHolderClanId = -1;
                round.seasonKey = getCurrentSeasonKey(territoryId);
                boolean scheduledNow = isWarWindowActive();
                round.manualOpen = !scheduledNow;
                round.endsAtMs = scheduledNow
                        ? computeCurrentWindowEndMs()
                        : System.currentTimeMillis() + MANUAL_ROUND_DURATION_MS;
                round.active = true;
                ensureSchedulerStarted();
                spawnGuardian(territoryId);
                Logger.log("ClanWarService: opened territory " + territoryId + " (" + round.seasonKey
                        + (round.manualOpen ? ", manual" : ", scheduled") + ")\n");
            }
        }
    }

    private void spawnGuardian(int territoryId) {
        try {
            boss.SprintEventBoss old = guardians.remove(territoryId);
            if (old != null) {
                old.despawnCleanly();
            }
            int mapId = getMapIdByTerritory(territoryId);
            map.Map m = map.service.MapService.gI().getMapById(mapId);
            if (m == null || m.zones == null || m.zones.isEmpty()) {
                return;
            }
            boss.SprintEventBoss g = new boss.SprintEventBoss(
                    boss.SprintEventBoss.Mode.CLAN_WAR_GUARDIAN,
                    BOSS_ID_WAR_GUARDIAN - territoryId,
                    "Hộ Vệ Lãnh Địa " + (territoryId + 1),
                    m.zones.get(0),
                    500_000_000,
                    120_000,
                    20,
                    5,
                    0,
                    5_000_000L,
                    territoryId
            );
            guardians.put(territoryId, g);
        } catch (Exception e) {
            Logger.error("ClanWarService.spawnGuardian error: " + e.getMessage() + "\n");
        }
    }

    public void setAltarHolder(int territoryId, Player holder) {
        if (!isEnabled() || !isValidTerritory(territoryId)) {
            return;
        }
        TerritoryRound round = rounds[territoryId];
        if (!round.active) {
            return;
        }
        round.altarHolderClanId = isRealClanMember(holder) ? holder.clan.id : -1;
    }

    private synchronized void ensureSchedulerStarted() {
        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ClanWar-Tick");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::onTick, TICK_INTERVAL_SEC, TICK_INTERVAL_SEC, TimeUnit.SECONDS);
    }

    private void onTick() {
        try {
            tickCounter++;
            boolean anyActive = false;
            long nowMs = System.currentTimeMillis();
            boolean windowActive = isWarWindowActive();
            for (TerritoryRound round : rounds) {
                if (!round.active) {
                    continue;
                }
                boolean expired = round.endsAtMs > 0L
                        ? nowMs >= round.endsAtMs
                        : (!round.manualOpen && !windowActive);
                if (expired) {
                    concludeWar(round.territoryId);
                    continue;
                }
                anyActive = true;
                int holderClanId = round.altarHolderClanId;
                if (holderClanId > 0) {
                    addClanScore(round, holderClanId, SCORE_ALTAR_HOLD, 0);
                }
                if (tickCounter % FLUSH_EVERY_TICKS == 0) {
                    flushRoundScores(round);
                }
            }
            if (!anyActive) {
                tickCounter = 0;
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.onTick error: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // Ghi điểm PK (chống alt-feeding 30s / max 3 / chặn cùng IP hoặc /24)
    // =========================================================================
    public boolean recordKill(int territoryId, Player attacker, Player victim) {
        if (!isEnabled() || !isValidTerritory(territoryId)) {
            return false;
        }
        if (!isRealClanMember(attacker) || !isRealClanMember(victim)) {
            return false;
        }
        if (attacker.id == victim.id || attacker.clan.id == victim.clan.id) {
            return false;
        }
        TerritoryRound round = rounds[territoryId];
        if (!round.active) {
            return false;
        }

        network.MySession attSession = attacker.session;
        String attIp = extractIp(attSession);
        String vicIp = extractIp(victim != null ? victim.session : null);
        if (!attIp.isEmpty() && !vicIp.isEmpty() && isSameIpOrSubnet24(attIp, vicIp)) {
            SecurityAuditDAO.logEvent(
                    attSession != null ? attSession.userId : null,
                    attacker.id,
                    attIp,
                    "CLANWAR_ALT_FEED",
                    "WARN",
                    null,
                    "{\"territoryId\":" + territoryId + ",\"victimId\":" + victim.id + "}"
            );
            return false;
        }

        long now = System.currentTimeMillis();
        String pairKey = attacker.id + ":" + victim.id;
        KillPairRecord rec = round.killPairs.computeIfAbsent(pairKey, k -> new KillPairRecord());
        synchronized (rec) {
            if (rec.count.get() >= MAX_SCORED_KILLS_PER_PAIR) {
                return false;
            }
            if (now - rec.lastScoredMs < KILL_COOLDOWN_MS) {
                return false;
            }
            rec.lastScoredMs = now;
            rec.count.incrementAndGet();
        }

        return addClanScore(round, attacker.clan.id, SCORE_PK_KILL, 1);
    }

    // =========================================================================
    // Ghi điểm Boss Hộ Vệ (-995..-997): 60 top sát thương + 40 last-hit
    // =========================================================================
    public void recordGuardianDefeated(int territoryId, int topDamageClanId, int lastHitClanId) {
        if (!isEnabled() || !isValidTerritory(territoryId)) {
            return;
        }
        TerritoryRound round = rounds[territoryId];
        synchronized (round) {
            if (!round.active) {
                return;
            }
            if (topDamageClanId > 0) {
                addClanScore(round, topDamageClanId, SCORE_GUARDIAN_TOP_DMG, 0);
            }
            if (lastHitClanId > 0) {
                addClanScore(round, lastHitClanId, SCORE_GUARDIAN_LAST_HIT, 0);
            }
            flushRoundScores(round);
        }
        Service.gI().sendThongBaoAllPlayer(
                "Boss Hộ Vệ " + TERRITORY_NAMES[territoryId] + " đã bị hạ gục! +" + SCORE_GUARDIAN_TOTAL + " điểm chiến trường.");
    }

    private boolean addClanScore(TerritoryRound round, int clanId, int scoreDelta, int killDelta) {
        if (clanId <= 0) {
            return false;
        }
        synchronized (round) {
            if (!round.active) {
                return false;
            }
            ClanScoreAcc acc = round.scores.computeIfAbsent(clanId, k -> new ClanScoreAcc());
            if (scoreDelta > 0) {
                acc.score.addAndGet(scoreDelta);
            }
            if (killDelta > 0) {
                acc.kills.addAndGet(killDelta);
            }
            acc.dirty = true;
            return true;
        }
    }

    // =========================================================================
    // Kết thúc trận & cập nhật chủ sở hữu Lãnh Địa
    // =========================================================================
    public int concludeWar(int territoryId) {
        if (!isEnabled() || !isValidTerritory(territoryId)) {
            return -1;
        }
        TerritoryRound round = rounds[territoryId];
        synchronized (round) {
            round.active = false;
            round.manualOpen = false;
            round.endsAtMs = 0L;
            round.altarHolderClanId = -1;
            flushRoundScores(round);
            int winnerClanId = -1;
            int bestScore = 0;
            for (java.util.Map.Entry<Integer, ClanScoreAcc> e : round.scores.entrySet()) {
                int sc = e.getValue().score.get();
                if (sc > bestScore) {
                    bestScore = sc;
                    winnerClanId = e.getKey();
                }
            }

            long now = System.currentTimeMillis();
            if (winnerClanId > 0) {
                persistTerritoryOwner(territoryId, winnerClanId, now, round.seasonKey);
                updateClanVictoryStats(winnerClanId, territoryId);
                ownerCache.put(territoryId, winnerClanId);
                if (ownerCache.size() >= TERRITORY_MAPS.length) {
                    ownerCacheLoadedAtMs = now;
                }
                enqueueWinnerRewards(winnerClanId, territoryId, round.seasonKey);
                Service.gI().sendThongBaoAllPlayer(
                        "Bang ID #" + winnerClanId + " đã chiếm giữ " + TERRITORY_NAMES[territoryId]
                                + " với " + bestScore + " điểm!");
            }

            boss.SprintEventBoss g = guardians.remove(territoryId);
            if (g != null) {
                g.despawnCleanly();
            }
            round.scores.clear();
            round.killPairs.clear();
            return winnerClanId;
        }
    }

    private void enqueueWinnerRewards(int winnerClanId, int territoryId, String seasonKey) {
        Timestamp exp = Timestamp.from(Instant.now().plusMillis(REWARD_EXPIRE_MS));
        Clan clan = null;
        try {
            clan = services.ClanService.gI().getClanById(winnerClanId);
        } catch (Exception ignored) {
        }
        if (clan == null) {
            return;
        }
        List<ClanMember> membersSnapshot;
        synchronized (clan) {
            if (clan.members == null) {
                return;
            }
            membersSnapshot = new ArrayList<>(clan.members);
        }
        String dayTag = ZonedDateTime.now(SERVER_ZONE).toLocalDate().toString();
        for (ClanMember cm : membersSnapshot) {
            if (cm == null || cm.id <= 0 || cm.getNumDateFromJoinTimeToToday() < MIN_JOIN_DAYS) {
                continue;
            }
            int accountId = lookupAccountId(cm.id);
            if (accountId <= 0) {
                continue;
            }
            boolean isLeader = cm.role == Clan.LEADER;
            int honor = isLeader ? WIN_LEADER_HONOR : WIN_MEMBER_HONOR;
            String ref = "cw:" + seasonKey + ":" + dayTag + ":" + territoryId + ":" + cm.id;
            String title = "Thưởng Chiếm Đóng " + TERRITORY_NAMES[territoryId]
                    + (isLeader ? " [Huy hiệu #" + BADGE_CLAN_CHAMPION + "]" : "");
            RewardInboxDAO.enqueueReward(accountId, cm.id, "EVENT", ref,
                    title, ITEM_HONOR_COIN, honor, null, 0L, 0, 0, 0, exp);
        }
    }

    // =========================================================================
    // Quyền lợi chiếm đóng (+5% TNSM, +5% vàng rơi nếu joinTime >= 48h)
    // =========================================================================
    public boolean hasTerritoryBuff(Player player) {
        if (!isEnabled() || !isRealClanMember(player)) {
            return false;
        }
        if (player.clanMember.getNumDateFromJoinTimeToToday() < MIN_JOIN_DAYS) {
            return false;
        }
        refreshOwnerCacheIfStale();
        int myClanId = player.clan.id;
        for (int ownerId : ownerCache.values()) {
            if (ownerId == myClanId) {
                return true;
            }
        }
        return false;
    }

    public int getTerritoryExpBonusPct(Player player) {
        return hasTerritoryBuff(player) ? OWNERSHIP_EXP_BONUS_PCT : 0;
    }

    public int getTerritoryGoldBonusPct(Player player) {
        return hasTerritoryBuff(player) ? OWNERSHIP_GOLD_BONUS_PCT : 0;
    }

    /** Cộng thuế lãnh địa hàng ngày vào quỹ {@code clan.treasury_gold} (S2b-safe, không TV 457). */
    public int accrueDailyTerritoryTax() {
        if (!isEnabled()) {
            return 0;
        }
        refreshOwnerCacheIfStale();
        int updated = 0;
        final String sql = "UPDATE clan SET treasury_gold = treasury_gold + ? WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int ownerClanId : ownerCache.values()) {
                if (ownerClanId <= 0) {
                    continue;
                }
                ps.setLong(1, DAILY_TERRITORY_TAX_GOLD);
                ps.setInt(2, ownerClanId);
                updated += ps.executeUpdate();
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.accrueDailyTerritoryTax error: " + e.getMessage() + "\n");
        }
        return updated;
    }

    // =========================================================================
    // Truy vấn DB (lãnh địa & bảng điểm)
    // =========================================================================
    public List<TerritoryInfo> listTerritories() {
        List<TerritoryInfo> list = new ArrayList<>(3);
        final String sql = "SELECT territory_id, owner_clan_id, captured_at, season_key "
                + "FROM clan_territory ORDER BY territory_id ASC";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new TerritoryInfo(
                        rs.getInt("territory_id"),
                        rs.getInt("owner_clan_id"),
                        rs.getLong("captured_at"),
                        rs.getString("season_key")
                ));
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.listTerritories error: " + e.getMessage() + "\n");
        }
        return list;
    }

    public List<WarScoreRow> getWarLeaderboard(String seasonKey, int territoryId, int limit) {
        if (seasonKey == null || seasonKey.isEmpty() || !isValidTerritory(territoryId)) {
            return Collections.emptyList();
        }
        int safeLimit = Math.max(1, Math.min(50, limit));
        List<WarScoreRow> list = new ArrayList<>();
        final String sql = "SELECT clan_id, score, kills FROM clan_war_log "
                + "WHERE season_key = ? AND territory_id = ? ORDER BY score DESC, kills DESC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, territoryId);
            ps.setInt(3, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new WarScoreRow(
                            rs.getInt("clan_id"),
                            rs.getInt("score"),
                            rs.getInt("kills")
                    ));
                }
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.getWarLeaderboard error: " + e.getMessage() + "\n");
        }
        return list;
    }

    private void flushRoundScores(TerritoryRound round) {
        long now = System.currentTimeMillis();
        final String sql = "INSERT INTO clan_war_log "
                + "(season_key, territory_id, clan_id, score, kills, updated_at) "
                + "VALUES (?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE score = VALUES(score), kills = VALUES(kills), updated_at = VALUES(updated_at)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (java.util.Map.Entry<Integer, ClanScoreAcc> e : round.scores.entrySet()) {
                ClanScoreAcc acc = e.getValue();
                if (!acc.dirty) {
                    continue;
                }
                acc.dirty = false;
                try {
                    ps.setString(1, round.seasonKey);
                    ps.setInt(2, round.territoryId);
                    ps.setInt(3, e.getKey());
                    ps.setInt(4, acc.score.get());
                    ps.setInt(5, acc.kills.get());
                    ps.setLong(6, now);
                    ps.executeUpdate();
                } catch (Exception rowEx) {
                    acc.dirty = true;
                    throw rowEx;
                }
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.flushRoundScores error: " + e.getMessage() + "\n");
        }
    }

    private void persistTerritoryOwner(int territoryId, int ownerClanId, long capturedAt, String seasonKey) {
        final String sql = "UPDATE clan_territory SET owner_clan_id = ?, captured_at = ?, season_key = ? "
                + "WHERE territory_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, ownerClanId);
            ps.setLong(2, capturedAt);
            ps.setString(3, seasonKey);
            ps.setInt(4, territoryId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("ClanWarService.persistTerritoryOwner error: " + e.getMessage() + "\n");
        }
    }

    private void updateClanVictoryStats(int clanId, int territoryId) {
        final String sql = "UPDATE clan SET war_points = war_points + ?, "
                + "treasury_gold = treasury_gold + ?, last_war_territory = ? WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, WIN_CLAN_WAR_POINTS);
            ps.setLong(2, WIN_CLAN_TREASURY_GOLD);
            ps.setInt(3, territoryId);
            ps.setInt(4, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("ClanWarService.updateClanVictoryStats error: " + e.getMessage() + "\n");
        }
    }

    private TerritoryInfo loadTerritoryFromDb(int territoryId) {
        final String sql = "SELECT territory_id, owner_clan_id, captured_at, season_key "
                + "FROM clan_territory WHERE territory_id = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, territoryId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new TerritoryInfo(
                            rs.getInt("territory_id"),
                            rs.getInt("owner_clan_id"),
                            rs.getLong("captured_at"),
                            rs.getString("season_key")
                    );
                }
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.loadTerritoryFromDb error: " + e.getMessage() + "\n");
        }
        return null;
    }

    private void refreshOwnerCacheIfStale() {
        long now = System.currentTimeMillis();
        if (ownerCacheLoadedAtMs > 0L && now - ownerCacheLoadedAtMs < 60_000L) {
            return;
        }
        List<TerritoryInfo> list = listTerritories();
        for (TerritoryInfo info : list) {
            ownerCache.put(info.territoryId, info.ownerClanId);
        }
        ownerCacheLoadedAtMs = now;
    }

    private int lookupAccountId(int playerId) {
        Player online = Client.gI().getPlayer(playerId);
        if (online != null) {
            network.MySession s = online.session;
            if (s != null && s.userId > 0) {
                return s.userId;
            }
        }
        final String sql = "SELECT account_id FROM player WHERE id = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("account_id") : -1;
            }
        } catch (Exception e) {
            Logger.error("ClanWarService.lookupAccountId error: " + e.getMessage() + "\n");
            return -1;
        }
    }

    // =========================================================================
    // Utilities
    // =========================================================================
    private static boolean isValidTerritory(int territoryId) {
        return territoryId >= 0 && territoryId < TERRITORY_MAPS.length;
    }

    private static boolean isRealClanMember(Player player) {
        return player != null && player.isPl() && !player.isBot && !player.isBoss
                && player.id > 0 && player.clan != null && player.clanMember != null;
    }

    private static String extractIp(network.MySession session) {
        if (session == null || session.ipAddress == null) {
            return "";
        }
        return session.ipAddress.trim();
    }

    private static boolean isSameIpOrSubnet24(String ip1, String ip2) {
        if (ip1.equals(ip2)) {
            return true;
        }
        int d1 = ip1.lastIndexOf('.');
        int d2 = ip2.lastIndexOf('.');
        if (d1 > 0 && d2 > 0 && d1 == d2) {
            return ip1.substring(0, d1).equals(ip2.substring(0, d2));
        }
        return false;
    }

    private static void notifyPlayer(Player player, String msg) {
        if (player != null && !player.isBot && msg != null && !msg.isEmpty()) {
            Service.gI().sendThongBao(player, msg);
        }
    }
}
