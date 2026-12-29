package services_dungeon;

import consts.ConstNpc;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import map.Map;
import map.Zone;
import map.service.ChangeMapService;
import map.service.MapService;
import player.Inventory;
import player.Player;
import server.Client;
import server.DBConnecter;
import services.InventoryService;
import services.ItemService;
import services.ItemTimeService;
import services.Service;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;

/**
 * Tháp Vô Tận 100 Tầng (Endless Tower) — Solo & Party (tối đa 4 người).
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_ENDLESS_TOWER}.
 *
 * <p>Tham chiếu đặc tả:
 * <ul>
 *   <li>Maps độc quyền: 167 (Sảnh), 169-172 (Tầng thường xoay vòng), 173 (Đài Boss F10..F100).</li>
 *   <li>BossIDs: -970 .. -979 (TOWER_BOSS_10 .. TOWER_BOSS_100).</li>
 *   <li>Timer: tầng thường 180s, tầng Boss 240s (hiệu chỉnh từ mô phỏng #125).</li>
 *   <li>DB: {@code tower_progress}, {@code tower_weekly_rank}.</li>
 * </ul>
 */
public class EndlessTowerService {

    private static EndlessTowerService instance;

    public static EndlessTowerService gI() {
        if (instance == null) {
            instance = new EndlessTowerService();
        }
        return instance;
    }

    // =========================================================================
    // Hằng số cấu hình & ID cấp phát (Zero Collision)
    // =========================================================================
    public static final int MIN_FLOOR = 1;
    public static final int MAX_FLOOR = 100;
    public static final int MAX_PARTY_SIZE = 4;

    public static final int MODE_SOLO = 0;
    public static final int MODE_PARTY = 1;

    public static final int MAP_LOBBY = 167;
    public static final int[] MAPS_NORMAL = {169, 170, 171, 172};
    public static final int MAP_BOSS = 173;

    public static final int BOSS_ID_BASE = -970; // -970 (F10) .. -979 (F100)

    public static final int TIMER_NORMAL_SEC = 180;
    public static final int TIMER_BOSS_SEC = 240; // Đã hiệu chỉnh từ 180s -> 240s theo sim #125

    public static final int DAILY_FREE_RUNS = 3;
    public static final int DAILY_MAX_EXTRA_RUNS = 2;

    public static final long MAX_MOB_HP_CAP = 400_000_000L;
    public static final long MAX_MOB_DAME_CAP = 25_000_000L;
    public static final long MAX_BOSS_HP_CAP = 2_100_000_000L;
    public static final long BOSS_RAW_HIT_CAP_F70_PLUS = 6_000_000L;
    public static final long BOSS_GOLD_CAP_PER_FLOOR = 30_000_000L;

    public static final short ITEM_SHARD_HD = 1909;
    public static final short ITEM_HONOR_COIN = 1911;
    public static final short ITEM_TOWER_TICKET = 1912;
    public static final short ITEM_BADGE_HUNTER = 1916;   // Mốc tầng 50
    public static final short ITEM_BADGE_OVERLORD = 1917; // Mốc tầng 100

    /** Slot ItemTime text fallback không đụng dải 0..5 hiện hữu trong ItemTime.java. */
    public static final byte TEXT_TIME_TOWER_ID = 11;

    // Weekly modifiers (Spec 01 §4.4)
    public static final int MOD_MAGNETIC_STORM = 1; // Bão từ: 15% hpMax mỗi 8s
    public static final int MOD_LIFE_DRAIN = 2;     // Hút máu: hồi 2% nếu đứng yên > 3s
    public static final int MOD_DIAMOND_ARMOR = 3;  // Vỏ giáp kim cương: -30% đòn không chí mạng
    public static final int MOD_SHADOW_VEIL = 4;    // Hắc hóa: +15% né đòn
    public static final int MOD_SPEED_RUN = 5;      // Chạy đua: -25% timer, +50% mảnh

    // Bảng chỉ số Boss tầng 10..100 (int-safe tuyệt đối <= 2,050,000,000)
    private static final long[] BOSS_HP_TABLE = {
        25_000_000L,    // F10
        60_000_000L,    // F20
        120_000_000L,   // F30
        220_000_000L,   // F40
        380_000_000L,   // F50
        600_000_000L,   // F60
        900_000_000L,   // F70
        1_250_000_000L, // F80
        1_650_000_000L, // F90
        2_050_000_000L  // F100
    };

    private static final int[] BOSS_DEF_PCT_TABLE = {9, 13, 17, 21, 25, 29, 33, 37, 41, 45};
    private static final int[] BOSS_DODGE_PCT_TABLE = {0, 0, 0, 0, 15, 15, 15, 25, 25, 25};
    private static final int[] BOSS_SHIELD_HITS_TABLE = {0, 0, 0, 0, 15, 20, 25, 50, 60, 70};

    private static final int[] MILESTONE_FLOORS = {10, 20, 30, 40, 50, 60, 70, 80, 90, 100};

    private static final long ZONE_ALLOC_TIMEOUT_MS = 1000L;

    // =========================================================================
    // Trạng thái runtime (Thread-safe)
    // =========================================================================
    private final ConcurrentHashMap<Long, TowerInstance> activeByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Object> playerLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Integer> prevSoloMaxByPlayer = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Integer> prevPartyMaxByPlayer = new ConcurrentHashMap<>();
    private final Object partyReserveLock = new Object();
    private final Object zoneAllocLock = new Object();
    private final Set<String> reservedZoneKeys = new HashSet<>();

    private EndlessTowerService() {
    }

    private Object lockForPlayer(long playerId) {
        return playerLocks.computeIfAbsent(playerId, k -> new Object());
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_ENDLESS_TOWER;
    }

    // =========================================================================
    // DTOs
    // =========================================================================
    public static final class TowerProgress {
        public final long playerId;
        public final String weekKey;
        public final int soloMaxFloor;
        public final int soloBestMs;
        public final int partyMaxFloor;
        public final int partyBestMs;
        public final int dailyRuns;
        public final LocalDate lastRunDate;
        public final Set<Integer> claimedMilestones;
        public final int prevWeekSoloMaxFloor;
        public final int prevWeekPartyMaxFloor;

        public TowerProgress(long playerId, String weekKey, int soloMaxFloor, int soloBestMs,
                int partyMaxFloor, int partyBestMs, int dailyRuns, LocalDate lastRunDate,
                Set<Integer> claimedMilestones) {
            this(playerId, weekKey, soloMaxFloor, soloBestMs, partyMaxFloor, partyBestMs,
                    dailyRuns, lastRunDate, claimedMilestones, 0, 0);
        }

        public TowerProgress(long playerId, String weekKey, int soloMaxFloor, int soloBestMs,
                int partyMaxFloor, int partyBestMs, int dailyRuns, LocalDate lastRunDate,
                Set<Integer> claimedMilestones, int prevWeekSoloMaxFloor, int prevWeekPartyMaxFloor) {
            this.playerId = playerId;
            this.weekKey = weekKey;
            this.soloMaxFloor = soloMaxFloor;
            this.soloBestMs = soloBestMs;
            this.partyMaxFloor = partyMaxFloor;
            this.partyBestMs = partyBestMs;
            this.dailyRuns = dailyRuns;
            this.lastRunDate = lastRunDate;
            this.claimedMilestones = claimedMilestones;
            this.prevWeekSoloMaxFloor = prevWeekSoloMaxFloor;
            this.prevWeekPartyMaxFloor = prevWeekPartyMaxFloor;
        }
    }

    public static final class TowerRankEntry {
        public final int rank;
        public final long playerId;
        public final int clanId;
        public final int floor;
        public final int clearMs;

        public TowerRankEntry(int rank, long playerId, int clanId, int floor, int clearMs) {
            this.rank = rank;
            this.playerId = playerId;
            this.clanId = clanId;
            this.floor = floor;
            this.clearMs = clearMs;
        }
    }

    public static final class FloorConfig {
        public final int floor;
        public final boolean bossFloor;
        public final int mapId;
        public final int bossId;
        public final int timerSeconds;
        public final int modifierId;
        public final long mobHp;
        public final long mobDame;
        public final long bossHp;
        public final int bossDefPct;
        public final int bossDodgePct;
        public final int bossShieldHits;
        public final long bossRawHitCap;

        public FloorConfig(int floor, boolean bossFloor, int mapId, int bossId, int timerSeconds,
                int modifierId, long mobHp, long mobDame, long bossHp, int bossDefPct,
                int bossDodgePct, int bossShieldHits, long bossRawHitCap) {
            this.floor = floor;
            this.bossFloor = bossFloor;
            this.mapId = mapId;
            this.bossId = bossId;
            this.timerSeconds = timerSeconds;
            this.modifierId = modifierId;
            this.mobHp = mobHp;
            this.mobDame = mobDame;
            this.bossHp = bossHp;
            this.bossDefPct = bossDefPct;
            this.bossDodgePct = bossDodgePct;
            this.bossShieldHits = bossShieldHits;
            this.bossRawHitCap = bossRawHitCap;
        }
    }

    public static final class TowerInstance {
        public final long leaderId;
        public final int mode;
        public final String weekKey;
        public final List<Long> lockedPartyIds;
        public volatile int currentFloor;
        public volatile int currentMapId;
        public volatile int currentZoneId;
        public volatile int modifierId;
        public volatile long floorStartMs;
        public volatile long runStartMs;
        public volatile int floorTimerSec;
        public volatile boolean paused;
        public volatile boolean finished;

        public TowerInstance(long leaderId, int mode, String weekKey, List<Long> lockedPartyIds,
                int startFloor, int mapId, int zoneId, int modifierId, int floorTimerSec, long nowMs) {
            this.leaderId = leaderId;
            this.mode = mode;
            this.weekKey = weekKey;
            this.lockedPartyIds = Collections.unmodifiableList(new ArrayList<>(lockedPartyIds));
            this.currentFloor = startFloor;
            this.currentMapId = mapId;
            this.currentZoneId = zoneId;
            this.modifierId = modifierId;
            this.floorTimerSec = floorTimerSec;
            this.floorStartMs = nowMs;
            this.runStartMs = nowMs;
            this.paused = false;
            this.finished = false;
        }

        public int getRemainSeconds(long nowMs) {
            long elapsedSec = Math.max(0L, (nowMs - floorStartMs) / 1000L);
            return (int) Math.max(0L, (long) floorTimerSec - elapsedSec);
        }
    }

    // =========================================================================
    // Helper tính toán tuần, scaling int-safe & modifier xác định
    // =========================================================================
    public static String getCurrentWeekKey() {
        LocalDate today = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        WeekFields wf = WeekFields.ISO;
        int weekYear = today.get(wf.weekBasedYear());
        int weekNum = today.get(wf.weekOfWeekBasedYear());
        return String.format(Locale.ROOT, "%04d-W%02d", weekYear, weekNum);
    }

    public static boolean isBossFloor(int floor) {
        return floor >= MIN_FLOOR && floor <= MAX_FLOOR && floor % 10 == 0;
    }

    public static int getBossIdForFloor(int floor) {
        if (!isBossFloor(floor)) {
            return 0;
        }
        int idx = (floor / 10) - 1;
        return BOSS_ID_BASE - idx;
    }

    public static int getMapIdForFloor(int floor) {
        if (isBossFloor(floor)) {
            return MAP_BOSS;
        }
        int bracket = Math.max(0, (floor - 1) / 10);
        return MAPS_NORMAL[bracket % MAPS_NORMAL.length];
    }

    public static int getWeeklyModifier(String weekKey, int floor) {
        int bracket = Math.max(0, (floor - 1) / 10);
        String key = (weekKey != null ? weekKey : "") + ":" + bracket;
        int h = key.hashCode();
        int positive = (h == Integer.MIN_VALUE) ? 0 : Math.abs(h);
        return (positive % 5) + 1;
    }

    public static String getModifierName(int modId) {
        return switch (modId) {
            case MOD_MAGNETIC_STORM -> "Bão Từ";
            case MOD_LIFE_DRAIN -> "Hút Máu";
            case MOD_DIAMOND_ARMOR -> "Vỏ Giáp Kim Cương";
            case MOD_SHADOW_VEIL -> "Hắc Hóa";
            case MOD_SPEED_RUN -> "Chạy Đua";
            default -> "Tiêu chuẩn";
        };
    }

    public static int getCheckpointStartFloor(int prevWeekMaxFloor) {
        if (prevWeekMaxFloor < 20) {
            return 1;
        }
        return Math.max(1, ((prevWeekMaxFloor / 10) - 1) * 10);
    }

    public static FloorConfig buildFloorConfig(int floor, int partySize, String weekKey) {
        int safeFloor = Math.max(MIN_FLOOR, Math.min(MAX_FLOOR, floor));
        int safeParty = Math.max(1, Math.min(MAX_PARTY_SIZE, partySize));
        boolean boss = isBossFloor(safeFloor);
        int modId = getWeeklyModifier(weekKey, safeFloor);

        int baseTimer = boss ? TIMER_BOSS_SEC : TIMER_NORMAL_SEC;
        if (modId == MOD_SPEED_RUN) {
            baseTimer = (int) ((long) baseTimer * 75L / 100L);
        }

        // partyMult = 1.0 + 0.35 * (partySize - 1)
        long partyMultPct = 100L + 35L * (safeParty - 1L);
        long hpFactor = 1L + (safeFloor / 20L);
        long mobHp = (250_000L * safeFloor * hpFactor * partyMultPct) / 100L;
        mobHp = Math.min(Math.max(1L, mobHp), MAX_MOB_HP_CAP);

        long dameFactor = 1L + (safeFloor / 25L);
        long mobDame = 15_000L * safeFloor * dameFactor;
        mobDame = Math.min(Math.max(1L, mobDame), MAX_MOB_DAME_CAP);

        long bossHp = 0L;
        int bossDefPct = 0;
        int bossDodgePct = 0;
        int bossShieldHits = 0;
        long bossRawHitCap = 0L;
        int bossId = 0;

        if (boss) {
            int idx = (safeFloor / 10) - 1;
            bossHp = Math.min(BOSS_HP_TABLE[idx], MAX_BOSS_HP_CAP);
            bossDefPct = BOSS_DEF_PCT_TABLE[idx];
            bossDodgePct = BOSS_DODGE_PCT_TABLE[idx];
            if (modId == MOD_SHADOW_VEIL) {
                bossDodgePct = Math.min(60, bossDodgePct + 15);
            }
            bossShieldHits = BOSS_SHIELD_HITS_TABLE[idx];
            bossRawHitCap = (safeFloor >= 70) ? BOSS_RAW_HIT_CAP_F70_PLUS : 0L;
            bossId = BOSS_ID_BASE - idx;
        }

        return new FloorConfig(
                safeFloor,
                boss,
                getMapIdForFloor(safeFloor),
                bossId,
                baseTimer,
                modId,
                mobHp,
                mobDame,
                bossHp,
                bossDefPct,
                bossDodgePct,
                bossShieldHits,
                bossRawHitCap
        );
    }

    // =========================================================================
    // Dịch chuyển sảnh & Bắt đầu / Vượt tầng / Thoát Tháp
    // =========================================================================
    public void enterLobby(Player player) {
        if (!ensureEnabled(player)) {
            return;
        }
        if (player.isDie() || player.zone == null) {
            return;
        }
        if (player.idNRNM != -1) {
            Service.gI().sendThongBao(player, "Không thể vào Tháp Vô Tận khi đang mang Ngọc Rồng Namek!");
            return;
        }
        Map lobbyMap = MapService.gI().getMapById(MAP_LOBBY);
        if (lobbyMap == null || lobbyMap.zones == null || lobbyMap.zones.isEmpty()) {
            Service.gI().sendThongBao(player, "Bản đồ sảnh Tháp Vô Tận (167) chưa được kích hoạt!");
            return;
        }
        Zone lobbyZone = lobbyMap.zones.get(0);
        int spawnY = lobbyMap.yPhysicInTop(180, 300);
        ChangeMapService.gI().changeMapYardrat(player, lobbyZone, 180, spawnY > 0 ? spawnY : 336);
    }

    public boolean startRun(Player leader, List<Player> partyMembers, int requestedStartFloor) {
        if (!ensureEnabled(leader)) {
            return false;
        }
        if (leader.zone == null || leader.isDie()) {
            return false;
        }
        if (leader.idNRNM != -1) {
            Service.gI().sendThongBao(leader, "Không thể vào Tháp khi đang mang Ngọc Rồng Namek!");
            return false;
        }

        List<Player> validated = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        validated.add(leader);
        seenIds.add(leader.id);

        if (partyMembers != null) {
            for (Player member : partyMembers) {
                if (member == null || !member.isPl() || member.isDie() || member.zone == null) {
                    continue;
                }
                if (seenIds.contains(member.id)) {
                    continue;
                }
                if (member.idNRNM != -1) {
                    Service.gI().sendThongBao(leader, member.name + " đang mang Ngọc Rồng Namek, không thể tham gia!");
                    return false;
                }
                if (validated.size() >= MAX_PARTY_SIZE) {
                    break;
                }
                validated.add(member);
                seenIds.add(member.id);
            }
        }

        int mode = validated.size() > 1 ? MODE_PARTY : MODE_SOLO;
        String weekKey = getCurrentWeekKey();
        LocalDate today = LocalDate.now(TimeUtil.VIETNAM_ZONE);

        synchronized (lockForPlayer(leader.id)) {
            List<Long> lockedIds = new ArrayList<>(validated.size());
            for (Player p : validated) {
                lockedIds.add(p.id);
            }
            // Đặt giữ chỗ nguyên tử cho TẤT CẢ thành viên tổ đội trước khi kiểm tra/trừ lượt
            TowerInstance reservation = new TowerInstance(
                    leader.id, mode, weekKey, lockedIds, 0, -1, -1, 0, 0, System.currentTimeMillis());
            reservation.finished = true;
            synchronized (partyReserveLock) {
                for (Player p : validated) {
                    if (activeByPlayer.containsKey(p.id)) {
                        Service.gI().sendThongBao(leader, p.id == leader.id
                                ? "Bạn đang ở trong một lượt Tháp Vô Tận khác!"
                                : p.name + " đang tham gia một lượt Tháp khác!");
                        return false;
                    }
                }
                for (Player p : validated) {
                    activeByPlayer.put(p.id, reservation);
                }
            }

            boolean committed = false;
            int reservedMapId = -1;
            int reservedZoneId = -1;
            Zone targetZone = null;
            TowerInstance inst = null;
            List<Player> chargedFreePlayers = new ArrayList<>();
            List<Player> chargedTicketPlayers = new ArrayList<>();
            List<Player> teleportedPlayers = new ArrayList<>();
            try {
                TowerProgress leaderProg = loadOrCreateProgress(leader.id, weekKey);
                int maxAllowedStart = 1;
                if (leaderProg != null) {
                    int prevBest = mode == MODE_PARTY
                            ? Math.max(leaderProg.partyMaxFloor, leaderProg.prevWeekPartyMaxFloor)
                            : Math.max(leaderProg.soloMaxFloor, leaderProg.prevWeekSoloMaxFloor);
                    maxAllowedStart = getCheckpointStartFloor(prevBest);
                }
                int startFloor = Math.max(MIN_FLOOR, Math.min(requestedStartFloor, maxAllowedStart));
                if (startFloor <= 0) {
                    startFloor = 1;
                }

                // Tiêu thụ lượt ngày nguyên tử (có hỗ trợ vé 1912 khi hết lượt miễn phí)
                for (Player p : validated) {
                    int chargeResult = consumeDailyRunOrTicket(p, weekKey, today);
                    if (chargeResult == 0) {
                        Service.gI().sendThongBao(leader, p.name + " đã hết lượt Tháp Vô Tận hôm nay!");
                        return false;
                    }
                    if (chargeResult == 2) {
                        chargedTicketPlayers.add(p);
                    } else {
                        chargedFreePlayers.add(p);
                    }
                }

                FloorConfig cfg = buildFloorConfig(startFloor, validated.size(), weekKey);
                targetZone = allocateTowerZone(cfg.mapId);
                if (targetZone == null) {
                    Service.gI().sendThongBao(leader, "Tất cả khu vực Tháp Vô Tận hiện đã đầy, vui lòng thử lại sau!");
                    return false;
                }
                reservedMapId = cfg.mapId;
                reservedZoneId = targetZone.zoneId;

                inst = new TowerInstance(
                        leader.id,
                        mode,
                        weekKey,
                        lockedIds,
                        cfg.floor,
                        cfg.mapId,
                        targetZone.zoneId,
                        cfg.modifierId,
                        cfg.timerSeconds,
                        System.currentTimeMillis()
                );

                for (Player p : validated) {
                    activeByPlayer.put(p.id, inst);
                }

                int spawnY = targetZone.map.yPhysicInTop(200, 300);
                int finalY = spawnY > 0 ? spawnY : 336;
                String intro = "Tháp Vô Tận Tầng " + cfg.floor
                        + (cfg.bossFloor ? " [BOSS]" : "")
                        + " | Biến số: " + getModifierName(cfg.modifierId)
                        + " | Thời gian: " + cfg.timerSeconds + "s";

                prepareTowerZoneMobs(targetZone, cfg);
                for (Player p : validated) {
                    teleportedPlayers.add(p);
                    ChangeMapService.gI().changeMapYardrat(p, targetZone, 200, finalY);
                    sendTimerFallback(p, cfg.floor, cfg.timerSeconds);
                    Service.gI().sendThongBao(p, intro);
                }
                spawnTowerBossIfNeeded(targetZone, cfg);
                pushTowerHud(inst);
                committed = true;
                return true;
            } finally {
                try {
                    if (!committed) {
                        for (Player p : teleportedPlayers) {
                            if (p == null) {
                                continue;
                            }
                            try {
                                ItemTimeService.gI().removeTextTime(p, TEXT_TIME_TOWER_ID);
                            } catch (Exception ignored) {
                            }
                            if (targetZone != null && targetZone.map != null
                                    && p.zone != null && p.zone.map != null
                                    && p.zone.map.mapId == targetZone.map.mapId
                                    && p.zone.zoneId == targetZone.zoneId) {
                                try {
                                    Map lobbyMap = MapService.gI().getMapById(MAP_LOBBY);
                                    if (lobbyMap != null && lobbyMap.zones != null && !lobbyMap.zones.isEmpty()) {
                                        Zone lobbyZone = lobbyMap.zones.get(0);
                                        int lobbyY = lobbyMap.yPhysicInTop(180, 300);
                                        ChangeMapService.gI().changeMapYardrat(p, lobbyZone, 180, lobbyY > 0 ? lobbyY : 336);
                                    } else {
                                        ChangeMapService.gI().changeMapBySpaceShip(p, p.gender + 21, -1, 250);
                                    }
                                } catch (Exception e) {
                                    try {
                                        ChangeMapService.gI().changeMapBySpaceShip(p, p.gender + 21, -1, 250);
                                    } catch (Exception ignored) {
                                    }
                                }
                            }
                        }
                        if (targetZone != null) {
                            try {
                                targetZone.mobs.clear();
                            } catch (Exception ignored) {
                            }
                            clearTowerBossesInZone(targetZone);
                        }
                        synchronized (partyReserveLock) {
                            for (Player p : validated) {
                                activeByPlayer.remove(p.id, reservation);
                                if (inst != null) {
                                    activeByPlayer.remove(p.id, inst);
                                }
                            }
                        }
                        for (Player p : chargedFreePlayers) {
                            refundDailyRun(p.id, weekKey, today);
                        }
                        for (Player p : chargedTicketPlayers) {
                            refundDailyRun(p.id, weekKey, today);
                            refundTowerTicket(p);
                        }
                    }
                } finally {
                    if (reservedZoneId >= 0) {
                        releaseReservedZone(reservedMapId, reservedZoneId);
                    }
                }
            }
        }
    }

    /**
     * Gọi khi toàn bộ quái/boss tầng hiện tại đã bị hạ gục.
     */
    public boolean completeCurrentFloor(Player player) {
        if (!isEnabled() || player == null) {
            return false;
        }
        TowerInstance inst = activeByPlayer.get(player.id);
        if (inst == null || inst.finished) {
            return false;
        }

        synchronized (inst) {
            if (inst.finished) {
                return false;
            }
            long now = System.currentTimeMillis();
            if (inst.getRemainSeconds(now) <= 0) {
                failAndExitInstance(inst, "Hết thời gian vượt tầng " + inst.currentFloor + "!");
                return false;
            }

            int clearedFloor = inst.currentFloor;
            int totalClearMs = (int) Math.min(Integer.MAX_VALUE, Math.max(1L, now - inst.runStartMs));
            int modId = inst.modifierId;
            boolean speedBonus = (modId == MOD_SPEED_RUN);

            // Ghi kỷ lục & phát thưởng mốc tuần cho toàn bộ thành viên đã khóa danh sách
            for (Long memberId : inst.lockedPartyIds) {
                recordFloorClear(memberId, inst.mode, inst.weekKey, clearedFloor, totalClearMs);
                Player member = Client.gI().getPlayer(memberId);
                if (member != null && member.isPl()) {
                    tryGrantFloorMilestoneReward(member, inst.weekKey, clearedFloor, speedBonus);
                    if (event.EventManager.FEATURE_MENTOR_SYSTEM) {
                        try {
                            services.NewbieMentorService.gI().onTowerFloorCleared(member, 1);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }

            if (clearedFloor >= MAX_FLOOR) {
                inst.finished = true;
                for (Long memberId : inst.lockedPartyIds) {
                    if (activeByPlayer.remove(memberId, inst)) {
                        Player member = Client.gI().getPlayer(memberId);
                        if (member != null && member.isPl()) {
                            ItemTimeService.gI().removeTextTime(member, TEXT_TIME_TOWER_ID);
                            Service.gI().sendThongBao(member, "Chúc mừng! Bạn đã chinh phục ĐỈNH Tháp Vô Tận tầng 100!");
                            enterLobby(member);
                        }
                    }
                }
                return true;
            }

            // Chuyển sang tầng kế tiếp
            int nextFloor = clearedFloor + 1;
            FloorConfig nextCfg = buildFloorConfig(nextFloor, inst.lockedPartyIds.size(), inst.weekKey);
            Zone nextZone = allocateTowerZone(nextCfg.mapId);
            if (nextZone == null) {
                failAndExitInstance(inst, "Không tìm thấy khu vực trống cho tầng " + nextFloor + ", lượt chơi đã được lưu!");
                return false;
            }

            try {
                inst.currentFloor = nextCfg.floor;
                inst.currentMapId = nextCfg.mapId;
                inst.currentZoneId = nextZone.zoneId;
                inst.modifierId = nextCfg.modifierId;
                inst.floorTimerSec = nextCfg.timerSeconds;
                inst.floorStartMs = now;
            } finally {
                releaseReservedZone(nextCfg.mapId, nextZone.zoneId);
            }

            int spawnY = nextZone.map.yPhysicInTop(200, 300);
            int finalY = spawnY > 0 ? spawnY : 336;
            String msg = "Vượt tầng " + clearedFloor + "! Tiến lên Tầng " + nextCfg.floor
                    + (nextCfg.bossFloor ? " [BOSS]" : "")
                    + " | Biến số: " + getModifierName(nextCfg.modifierId)
                    + " (" + nextCfg.timerSeconds + "s)";

            prepareTowerZoneMobs(nextZone, nextCfg);
            for (Long memberId : inst.lockedPartyIds) {
                if (activeByPlayer.get(memberId) != inst) {
                    continue;
                }
                Player member = Client.gI().getPlayer(memberId);
                if (member != null && member.isPl() && !member.isDie()) {
                    ChangeMapService.gI().changeMapYardrat(member, nextZone, 200, finalY);
                    sendTimerFallback(member, nextCfg.floor, nextCfg.timerSeconds);
                    Service.gI().sendThongBao(member, msg);
                }
            }
            spawnTowerBossIfNeeded(nextZone, nextCfg);
            pushTowerHud(inst);
            return true;
        }
    }

    public void leaveTower(Player player, String reason) {
        if (player == null) {
            return;
        }
        TowerInstance inst = activeByPlayer.get(player.id);
        if (inst != null && !activeByPlayer.remove(player.id, inst)) {
            inst = null;
        }
        ItemTimeService.gI().removeTextTime(player, TEXT_TIME_TOWER_ID);
        if (reason != null && !reason.isEmpty()) {
            Service.gI().sendThongBao(player, reason);
        }
        if (inst != null) {
            synchronized (inst) {
                boolean anyRemaining = false;
                for (Long memberId : inst.lockedPartyIds) {
                    if (memberId != null && activeByPlayer.get(memberId) == inst) {
                        anyRemaining = true;
                        break;
                    }
                }
                if (!anyRemaining && !inst.finished) {
                    inst.finished = true;
                    clearTowerBossesForInstance(inst);
                }
            }
        }
        if (isEnabled() && player.zone != null && player.zone.map != null && isTowerArenaMap(player.zone.map.mapId)) {
            enterLobby(player);
        }
    }

    /**
     * Chống nhảy khu/carry giữa tầng: chỉ thành viên trong danh sách party khóa lúc vào mới được ở trong zone.
     */
    public boolean canEnterTowerZone(Player player, Zone targetZone) {
        if (player == null || targetZone == null || targetZone.map == null) {
            return false;
        }
        if (!isTowerArenaMap(targetZone.map.mapId)) {
            return true;
        }
        if (!isEnabled()) {
            return false;
        }
        if (player.isAdmin()) {
            return true;
        }
        TowerInstance inst = activeByPlayer.get(player.id);
        if (inst == null || inst.finished) {
            return false;
        }
        return inst.currentMapId == targetZone.map.mapId
                && inst.currentZoneId == targetZone.zoneId
                && inst.lockedPartyIds.contains(player.id);
    }

    public TowerInstance getActiveInstance(long playerId) {
        return activeByPlayer.get(playerId);
    }

    public static boolean isTowerArenaMap(int mapId) {
        if (mapId == MAP_BOSS) {
            return true;
        }
        for (int id : MAPS_NORMAL) {
            if (id == mapId) {
                return true;
            }
        }
        return false;
    }

    public static int[] resolveTowerMobTemplates(int mapId) {
        return switch (mapId) {
            case 169 -> new int[]{78, 79, 80, 81, 86};
            case 170 -> new int[]{87, 92, 94, 99, 104};
            case 171 -> new int[]{96, 97, 98, 102, 104};
            case 172 -> new int[]{101, 105, 106, 107, 108};
            default -> new int[]{88, 89, 92, 96, 104};
        };
    }

    private static byte resolveMobType(int tempId) {
        if (server.Manager.MOB_TEMPLATES != null) {
            for (player_system.Template.MobTemplate tpl : server.Manager.MOB_TEMPLATES) {
                if (tpl != null && tpl.id == tempId) {
                    return tpl.type;
                }
            }
        }
        return 1;
    }

    private void prepareTowerZoneMobs(Zone zone, FloorConfig cfg) {
        if (zone == null || cfg == null) {
            return;
        }
        try {
            zone.mobs.clear();
            if (!cfg.bossFloor) {
                int mapId = zone.map != null ? zone.map.mapId : 169;
                int[] mobTemps = resolveTowerMobTemplates(mapId);
                int hp = (int) Math.max(5_000L, Math.min(Integer.MAX_VALUE, cfg.mobHp));
                int mobCount = 6;
                int mapWidth = zone.map != null ? zone.map.mapWidth : 1248;
                int startX = 180;
                int span = Math.max(400, mapWidth - 360);
                for (int i = 0; i < mobCount; i++) {
                    mob.Mob m = new mob.Mob();
                    m.id = i;
                    m.tempId = mobTemps[i % mobTemps.length];
                    m.level = (byte) Math.min(100, 10 + cfg.floor);
                    m.point.setHpFull(hp);
                    m.point.sethp(hp);
                    m.pDame = 5;
                    m.pTiemNang = 5;
                    m.type = resolveMobType(m.tempId);
                    m.status = 5;
                    m.zone = zone;
                    int mx = startX + (span * i) / Math.max(1, mobCount - 1);
                    mx = Math.min(Math.max(120, mapWidth - 120), mx);
                    int my = zone.map != null ? zone.map.yPhysicInTop(mx, 280) : 336;
                    m.location.x = mx;
                    m.location.y = my > 0 ? my : 336;
                    m.setTiemNang();
                    zone.mobs.add(m);
                }
            }
        } catch (Exception e) {
            Logger.error("EndlessTowerService.prepareTowerZoneMobs error: " + e.getMessage() + "\n");
        }
    }

    private void clearTowerBossesInZone(Zone zone) {
        if (zone == null) {
            return;
        }
        try {
            for (Player p : new ArrayList<>(zone.getBosses())) {
                if (p instanceof boss.SprintEventBoss seb) {
                    seb.despawnCleanly();
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void clearTowerBossesForInstance(TowerInstance inst) {
        if (inst == null) {
            return;
        }
        try {
            Map m = MapService.gI().getMapById(inst.currentMapId);
            if (m != null && inst.currentZoneId >= 0 && inst.currentZoneId < m.zones.size()) {
                clearTowerBossesInZone(m.zones.get(inst.currentZoneId));
            }
        } catch (Exception ignored) {
        }
    }

    private void spawnTowerBossIfNeeded(Zone zone, FloorConfig cfg) {
        if (zone == null || cfg == null || !cfg.bossFloor) {
            return;
        }
        clearTowerBossesInZone(zone);
        try {
            int hp = (int) Math.max(50_000L, Math.min(Integer.MAX_VALUE, cfg.bossHp));
            int dame = (int) Math.max(1_000L, Math.min(Integer.MAX_VALUE, cfg.mobDame * 3L));
            new boss.SprintEventBoss(
                    boss.SprintEventBoss.Mode.ENDLESS_TOWER,
                    cfg.bossId,
                    "Hộ Vệ Tháp T" + cfg.floor,
                    zone,
                    hp,
                    dame,
                    cfg.bossDefPct,
                    cfg.bossDodgePct,
                    cfg.bossShieldHits,
                    cfg.bossRawHitCap,
                    -1
            );
        } catch (Exception e) {
            Logger.error("EndlessTowerService.spawnTowerBossIfNeeded error: " + e.getMessage() + "\n");
        }
    }

    public void tickActiveTowers() {
        if (!isEnabled() || activeByPlayer.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Set<TowerInstance> seen = new HashSet<>(activeByPlayer.values());
        for (TowerInstance inst : seen) {
            if (inst == null || inst.finished) {
                continue;
            }
            if (inst.getRemainSeconds(now) <= 0) {
                failAndExitInstance(inst, "Hết thời gian vượt tầng " + inst.currentFloor + "!");
            } else {
                pushTowerHud(inst);
            }
        }
    }

    private void pushTowerHud(TowerInstance inst) {
        if (inst == null || inst.finished) {
            return;
        }
        int remain = inst.getRemainSeconds(System.currentTimeMillis());
        boolean isBoss = isBossFloor(inst.currentFloor);
        int bossHpPct = -1;
        if (isBoss) {
            try {
                Map m = MapService.gI().getMapById(inst.currentMapId);
                if (m != null && inst.currentZoneId >= 0 && inst.currentZoneId < m.zones.size()) {
                    for (Player p : m.zones.get(inst.currentZoneId).getBosses()) {
                        if (p instanceof boss.SprintEventBoss seb) {
                            bossHpPct = seb.getHpPercent();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        byte flags = 0;
        if (inst.lockedPartyIds.size() > 1) {
            flags |= 0x01;
        }
        if (isBoss) {
            flags |= 0x04;
        }
        int[] modIds = inst.modifierId > 0 ? new int[]{inst.modifierId} : null;
        int[] modParams = inst.modifierId > 0 ? new int[]{0} : null;
        for (Long memberId : inst.lockedPartyIds) {
            Player member = Client.gI().getPlayer(memberId);
            if (member != null && member.isPl()) {
                server.ServerManager.sendEndlessTowerHud(member, true, inst.currentFloor, remain, bossHpPct, modIds, modParams, flags);
            }
        }
    }

    // =========================================================================
    // DB Persistence (tower_progress & tower_weekly_rank)
    // =========================================================================
    public TowerProgress loadOrCreateProgress(long playerId, String weekKey) {
        if (!isEnabled() || playerId <= 0) {
            return null;
        }
        String selectSql = "SELECT week_key, solo_max_floor, solo_best_ms, party_max_floor, party_best_ms, "
                + "daily_runs, last_run_date, claimed_milestones FROM tower_progress WHERE player_id = ?";
        try (Connection con = DBConnecter.getConnectionServer()) {
            try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                ps.setLong(1, playerId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String dbWeek = rs.getString("week_key");
                        int soloFloor = rs.getInt("solo_max_floor");
                        int soloMs = rs.getInt("solo_best_ms");
                        int partyFloor = rs.getInt("party_max_floor");
                        int partyMs = rs.getInt("party_best_ms");
                        int dailyRuns = rs.getInt("daily_runs");
                        Date sqlDate = rs.getDate("last_run_date");
                        LocalDate lastRunDate = sqlDate != null ? sqlDate.toLocalDate() : null;
                        String claimedCsv = rs.getString("claimed_milestones");

                        if (!weekKey.equals(dbWeek)) {
                            // Lưu lại kỷ lục tuần trước TRƯỚC khi reset để checkpoint tầng hoạt động chính xác
                            int prevSoloBest = soloFloor;
                            int prevPartyBest = partyFloor;
                            prevSoloMaxByPlayer.put(playerId, prevSoloBest);
                            prevPartyMaxByPlayer.put(playerId, prevPartyBest);
                            try (PreparedStatement up = con.prepareStatement(
                                    "UPDATE tower_progress SET week_key = ?, claimed_milestones = '', solo_max_floor = 0, "
                                    + "solo_best_ms = 0, party_max_floor = 0, party_best_ms = 0 WHERE player_id = ?")) {
                                up.setString(1, weekKey);
                                up.setLong(2, playerId);
                                up.executeUpdate();
                            }
                            return new TowerProgress(playerId, weekKey, 0, 0, 0, 0, dailyRuns, lastRunDate,
                                    new HashSet<>(), prevSoloBest, prevPartyBest);
                        }
                        int cachedPrevSolo = prevSoloMaxByPlayer.getOrDefault(playerId, 0);
                        int cachedPrevParty = prevPartyMaxByPlayer.getOrDefault(playerId, 0);
                        return new TowerProgress(playerId, dbWeek, soloFloor, soloMs, partyFloor, partyMs,
                                dailyRuns, lastRunDate, parseCsvInts(claimedCsv), cachedPrevSolo, cachedPrevParty);
                    }
                }
            }
            try (PreparedStatement ins = con.prepareStatement(
                    "INSERT IGNORE INTO tower_progress (player_id, week_key, solo_max_floor, solo_best_ms, "
                    + "party_max_floor, party_best_ms, daily_runs, last_run_date, claimed_milestones) "
                    + "VALUES (?, ?, 0, 0, 0, 0, 0, NULL, '')")) {
                ins.setLong(1, playerId);
                ins.setString(2, weekKey);
                ins.executeUpdate();
            }
            return new TowerProgress(playerId, weekKey, 0, 0, 0, 0, 0, null, new HashSet<>());
        } catch (Exception e) {
            Logger.logException(EndlessTowerService.class, e, "loadOrCreateProgress failed for player " + playerId);
            return null;
        }
    }

    /**
     * @return 0 = thất bại, 1 = trừ lượt miễn phí, 2 = trừ 1 Vé Vào Tháp (1912).
     */
    private int consumeDailyRunOrTicket(Player player, String weekKey, LocalDate today) {
        if (player == null) {
            return 0;
        }
        loadOrCreateProgress(player.id, weekKey);
        Date sqlToday = Date.valueOf(today);

        // Thử tiêu thụ lượt miễn phí trước (atomic UPDATE)
        String sql = "UPDATE tower_progress SET "
                + "daily_runs = IF(last_run_date IS NULL OR last_run_date < ?, 1, daily_runs + 1), "
                + "last_run_date = ? "
                + "WHERE player_id = ? AND (last_run_date IS NULL OR last_run_date < ? OR daily_runs < ?)";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, sqlToday);
            ps.setDate(2, sqlToday);
            ps.setLong(3, player.id);
            ps.setDate(4, sqlToday);
            ps.setInt(5, DAILY_FREE_RUNS);
            if (ps.executeUpdate() == 1) {
                return 1;
            }
        } catch (Exception e) {
            Logger.logException(EndlessTowerService.class, e, "consumeDailyRun failed for player " + player.id);
            return 0;
        }

        // Hết 3 lượt miễn phí -> kiểm tra Vé Vào Tháp Vô Tận (1912), tối đa thêm 2 lượt/ngày
        boolean hasTicket = false;
        if (player.inventory != null) {
            synchronized (player.inventory) {
                Item ticket = InventoryService.gI().findItemBag(player, ITEM_TOWER_TICKET);
                hasTicket = (ticket != null && ticket.quantity > 0);
            }
        }
        if (!hasTicket) {
            return 0;
        }
        String extraSql = "UPDATE tower_progress SET daily_runs = daily_runs + 1 "
                + "WHERE player_id = ? AND last_run_date = ? AND daily_runs < ?";
        boolean reservedRun = false;
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(extraSql)) {
            ps.setLong(1, player.id);
            ps.setDate(2, sqlToday);
            ps.setInt(3, DAILY_FREE_RUNS + DAILY_MAX_EXTRA_RUNS);
            reservedRun = (ps.executeUpdate() == 1);
        } catch (Exception e) {
            Logger.logException(EndlessTowerService.class, e, "consumeTicket failed for player " + player.id);
            return 0;
        }
        if (!reservedRun) {
            return 0;
        }
        boolean deducted = false;
        if (player.inventory != null) {
            synchronized (player.inventory) {
                Item ticket = InventoryService.gI().findItemBag(player, ITEM_TOWER_TICKET);
                if (ticket != null && ticket.quantity > 0) {
                    InventoryService.gI().subQuantityItemsBag(player, ticket, 1);
                    deducted = true;
                }
            }
        }
        if (deducted) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Đã dùng 1 Vé Vào Tháp Vô Tận.");
            return 2;
        }
        refundDailyRun(player.id, weekKey, today);
        return 0;
    }

    private void refundTowerTicket(Player player) {
        if (player == null) {
            return;
        }
        Item ticket = ItemService.gI().createNewItem(ITEM_TOWER_TICKET, 1);
        boolean added = false;
        if (ticket != null && player.inventory != null) {
            synchronized (player.inventory) {
                added = InventoryService.gI().addItemBag(player, ticket);
            }
        }
        if (added) {
            InventoryService.gI().sendItemBags(player);
        } else {
            network.MySession s = player.session;
            if (s != null && s.userId > 0) {
                try (Connection con = DBConnecter.getConnectionServer()) {
                    enqueueInbox(con, s.userId, player.id, "TOWER:REFUND:" + player.id + ":" + System.nanoTime(),
                            "Hoàn Vé Vào Tháp Vô Tận", ITEM_TOWER_TICKET, 1, null, 0L, 0, 0, 0);
                } catch (Exception e) {
                    Logger.logException(EndlessTowerService.class, e, "refundTowerTicket inbox failed for player " + player.id);
                }
            }
        }
    }

    private void refundDailyRun(long playerId, String weekKey, LocalDate today) {
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(
                        "UPDATE tower_progress SET daily_runs = GREATEST(0, daily_runs - 1) "
                        + "WHERE player_id = ? AND week_key = ? AND last_run_date = ?")) {
            ps.setLong(1, playerId);
            ps.setString(2, weekKey);
            ps.setDate(3, Date.valueOf(today));
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(EndlessTowerService.class, e, "refundDailyRun failed for player " + playerId);
        }
    }

    public void recordFloorClear(long playerId, int mode, String weekKey, int floor, int clearMs) {
        if (!isEnabled() || playerId <= 0 || floor < MIN_FLOOR) {
            return;
        }
        int safeMode = (mode == MODE_PARTY) ? MODE_PARTY : MODE_SOLO;
        int safeFloor = Math.min(MAX_FLOOR, floor);
        int safeClearMs = Math.max(1, clearMs);

        Player online = Client.gI().getPlayer(playerId);
        int clanId = (online != null && online.clan != null) ? online.clan.id : -1;

        try (Connection con = DBConnecter.getConnectionServer()) {
            boolean origAuto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                // Cập nhật tower_progress
                String progSql = (safeMode == MODE_PARTY)
                        ? "UPDATE tower_progress SET "
                        + "party_best_ms = IF(? > party_max_floor, ?, IF(? = party_max_floor AND (party_best_ms = 0 OR ? < party_best_ms), ?, party_best_ms)), "
                        + "party_max_floor = GREATEST(party_max_floor, ?) "
                        + "WHERE player_id = ? AND week_key = ?"
                        : "UPDATE tower_progress SET "
                        + "solo_best_ms = IF(? > solo_max_floor, ?, IF(? = solo_max_floor AND (solo_best_ms = 0 OR ? < solo_best_ms), ?, solo_best_ms)), "
                        + "solo_max_floor = GREATEST(solo_max_floor, ?) "
                        + "WHERE player_id = ? AND week_key = ?";
                try (PreparedStatement ps = con.prepareStatement(progSql)) {
                    ps.setInt(1, safeFloor);
                    ps.setInt(2, safeClearMs);
                    ps.setInt(3, safeFloor);
                    ps.setInt(4, safeClearMs);
                    ps.setInt(5, safeClearMs);
                    ps.setInt(6, safeFloor);
                    ps.setLong(7, playerId);
                    ps.setString(8, weekKey);
                    ps.executeUpdate();
                }

                // Upsert bảng xếp hạng tuần tower_weekly_rank
                String rankSql = "INSERT INTO tower_weekly_rank (week_key, mode, player_id, clan_id, floor, clear_ms, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE "
                        + "clan_id = VALUES(clan_id), "
                        + "clear_ms = IF(VALUES(floor) > floor, VALUES(clear_ms), IF(VALUES(floor) = floor AND VALUES(clear_ms) < clear_ms, VALUES(clear_ms), clear_ms)), "
                        + "floor = GREATEST(floor, VALUES(floor)), "
                        + "updated_at = VALUES(updated_at)";
                try (PreparedStatement ps = con.prepareStatement(rankSql)) {
                    ps.setString(1, weekKey);
                    ps.setInt(2, safeMode);
                    ps.setLong(3, playerId);
                    ps.setInt(4, clanId);
                    ps.setInt(5, safeFloor);
                    ps.setInt(6, safeClearMs);
                    ps.setLong(7, System.currentTimeMillis());
                    ps.executeUpdate();
                }
                con.commit();
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(origAuto);
            }
        } catch (Exception e) {
            Logger.logException(EndlessTowerService.class, e, "recordFloorClear failed for player " + playerId);
        }
    }

    /**
     * Phát thưởng mốc tầng Boss (10, 20, ..., 100) tối đa 1 lần/tuần bằng khóa dòng DB FOR UPDATE.
     */
    public boolean tryGrantFloorMilestoneReward(Player player, String weekKey, int floor, boolean speedRunBonus) {
        if (!isEnabled() || player == null || !isBossFloor(floor)) {
            return false;
        }
        network.MySession s = player.session;
        if (s == null || s.userId <= 0) {
            return false;
        }
        final int accountId = s.userId;
        synchronized (lockForPlayer(player.id)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                boolean claimedNow = false;
                try {
                    String claimedCsv = "";
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT claimed_milestones FROM tower_progress WHERE player_id = ? AND week_key = ? FOR UPDATE")) {
                        ps.setLong(1, player.id);
                        ps.setString(2, weekKey);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return false;
                            }
                            claimedCsv = rs.getString("claimed_milestones");
                        }
                    }

                    Set<Integer> claimed = parseCsvInts(claimedCsv);
                    if (claimed.contains(floor)) {
                        con.rollback();
                        return false;
                    }
                    claimed.add(floor);
                    String updatedCsv = toCsvInts(claimed);

                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE tower_progress SET claimed_milestones = ? WHERE player_id = ? AND week_key = ?")) {
                        ps.setString(1, updatedCsv);
                        ps.setLong(2, player.id);
                        ps.setString(3, weekKey);
                        ps.executeUpdate();
                    }

                    // Ghi toàn bộ phần thưởng qua player_reward_inbox để an toàn tuyệt đối khi đầy túi
                    int bracketIdx = floor / 10; // 1..10
                    long rewardGold = Math.min(BOSS_GOLD_CAP_PER_FLOOR, 5_000_000L * bracketIdx);
                    int rewardGem = 40 + (bracketIdx * 15);
                    int honorCoins = 500 + (bracketIdx * 130);
                    int shards = 8 + (bracketIdx * 4);
                    if (speedRunBonus) {
                        shards = (int) ((long) shards * 150L / 100L);
                    }

                    enqueueInbox(con, accountId, player.id, "TOWER:" + weekKey + ":" + player.id + ":F" + floor + ":COIN",
                            "Thưởng Tháp Vô Tận Tầng " + floor + " (Xu)", ITEM_HONOR_COIN, honorCoins,
                            "[[30,1]]", rewardGold, rewardGem, 0, 0);
                    enqueueInbox(con, accountId, player.id, "TOWER:" + weekKey + ":" + player.id + ":F" + floor + ":SHARD",
                            "Thưởng Tháp Vô Tận Tầng " + floor + " (Mảnh SKH)", ITEM_SHARD_HD, shards,
                            "[[30,1]]", 0L, 0, 0, 0);

                    if (floor == 50) {
                        enqueueInbox(con, accountId, player.id, "TOWER:" + weekKey + ":" + player.id + ":BADGE50",
                                "Danh hiệu Thợ Săn Tháp (#20)", ITEM_BADGE_HUNTER, 1,
                                "[[30,1],[93,30]]", 0L, 0, 0, 0);
                    } else if (floor == 100) {
                        enqueueInbox(con, accountId, player.id, "TOWER:" + weekKey + ":" + player.id + ":BADGE100",
                                "Danh hiệu Bá Chủ Tháp (#21)", ITEM_BADGE_OVERLORD, 1,
                                "[[30,1],[93,30]]", 0L, 0, 0, 0);
                    }

                    con.commit();
                    claimedNow = true;
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
                if (claimedNow) {
                    Service.gI().sendThongBao(player, "Đã gửi phần thưởng mốc Tháp Tầng " + floor + " vào Hộp Thư!");
                }
                return claimedNow;
            } catch (Exception e) {
                Logger.logException(EndlessTowerService.class, e, "tryGrantFloorMilestoneReward failed for player " + player.id);
                return false;
            }
        }
    }

    public List<TowerRankEntry> getWeeklyTop(int mode, int limit) {
        List<TowerRankEntry> result = new ArrayList<>();
        if (!isEnabled()) {
            return result;
        }
        int safeMode = (mode == MODE_PARTY) ? MODE_PARTY : MODE_SOLO;
        int safeLimit = Math.max(1, Math.min(50, limit));
        String weekKey = getCurrentWeekKey();

        String sql = "SELECT player_id, clan_id, floor, clear_ms FROM tower_weekly_rank "
                + "WHERE week_key = ? AND mode = ? ORDER BY floor DESC, clear_ms ASC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, weekKey);
            ps.setInt(2, safeMode);
            ps.setInt(3, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    result.add(new TowerRankEntry(
                            rank++,
                            rs.getLong("player_id"),
                            rs.getInt("clan_id"),
                            rs.getInt("floor"),
                            rs.getInt("clear_ms")
                    ));
                }
            }
        } catch (Exception e) {
            Logger.logException(EndlessTowerService.class, e, "getWeeklyTop failed");
        }
        return result;
    }

    /**
     * Cấp trực tiếp phần thưởng nhỏ an toàn vào hành trang nếu còn ô trống (tùy chọn tiện ích).
     */
    public boolean giveDirectHonorCoinsIfSpace(Player player, int amount, long goldBonus) {
        if (!isEnabled() || player == null || amount <= 0) {
            return false;
        }
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) <= 0) {
                return false;
            }
            Item coin = ItemService.gI().createNewItem(ITEM_HONOR_COIN, amount);
            if (coin == null) {
                return false;
            }
            coin.itemOptions.add(new Item.ItemOption(30, 1));
            if (!InventoryService.gI().addItemBag(player, coin)) {
                return false;
            }
            if (goldBonus > 0L) {
                long cappedGold = Math.min(BOSS_GOLD_CAP_PER_FLOOR, goldBonus);
                long newGold = Math.min(Inventory.LIMIT_GOLD, player.inventory.gold + cappedGold);
                player.inventory.gold = Math.max(0L, newGold);
                Service.gI().sendMoney(player);
            }
            InventoryService.gI().sendItemBags(player);
            return true;
        }
    }

    // =========================================================================
    // Nội bộ: cấp phát zone, fallback timer, inbox, CSV helpers
    // =========================================================================
    private static String zoneKey(int mapId, int zoneId) {
        return mapId + ":" + zoneId;
    }

    private void releaseReservedZone(int mapId, int zoneId) {
        synchronized (zoneAllocLock) {
            reservedZoneKeys.remove(zoneKey(mapId, zoneId));
        }
    }

    private Zone allocateTowerZone(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.zones == null || map.zones.isEmpty()) {
            return null;
        }
        long startWait = System.currentTimeMillis();
        synchronized (zoneAllocLock) {
            Set<Integer> busyZoneIds = new HashSet<>();
            for (TowerInstance inst : activeByPlayer.values()) {
                if (!inst.finished && inst.currentMapId == mapId) {
                    busyZoneIds.add(inst.currentZoneId);
                }
            }
            for (Zone z : map.zones) {
                if (z != null && !busyZoneIds.contains(z.zoneId)
                        && !reservedZoneKeys.contains(zoneKey(mapId, z.zoneId))
                        && z.getNumOfPlayers() == 0) {
                    reservedZoneKeys.add(zoneKey(mapId, z.zoneId));
                    return z;
                }
            }
            if (System.currentTimeMillis() - startWait > ZONE_ALLOC_TIMEOUT_MS) {
                return null;
            }
        }
        return null;
    }

    private void failAndExitInstance(TowerInstance inst, String message) {
        if (inst == null) {
            return;
        }
        synchronized (inst) {
            if (inst.finished) {
                return;
            }
            inst.finished = true;
            clearTowerBossesForInstance(inst);
            for (Long memberId : inst.lockedPartyIds) {
                if (activeByPlayer.remove(memberId, inst)) {
                    Player member = Client.gI().getPlayer(memberId);
                    if (member != null && member.isPl()) {
                        ItemTimeService.gI().removeTextTime(member, TEXT_TIME_TOWER_ID);
                        Service.gI().sendThongBao(member, message);
                        enterLobby(member);
                    }
                }
            }
        }
    }

    private void sendTimerFallback(Player player, int floor, int seconds) {
        if (player == null || seconds <= 0) {
            return;
        }
        ItemTimeService.gI().sendTextTime(player, TEXT_TIME_TOWER_ID, "Tháp T" + floor, seconds);
    }

    private void enqueueInbox(Connection con, int accountId, long playerId, String refKey, String title,
            int itemId, int qty, String optionsJson, long rewardGold, int rewardGem,
            int rewardRuby, int rewardSpin) throws Exception {
        if (accountId <= 0) {
            Logger.warning("EndlessTowerService: missing accountId for player " + playerId + " ref=" + refKey + "\n");
            return;
        }
        String sql = "INSERT IGNORE INTO player_reward_inbox "
                + "(account_id, player_id, source, ref_key, title, item_id, qty, options_json, "
                + "reward_gold, reward_gem, reward_ruby, reward_spin, status) "
                + "VALUES (?, ?, 'TOWER', ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setLong(2, playerId);
            ps.setString(3, refKey);
            ps.setString(4, title);
            ps.setInt(5, itemId);
            ps.setInt(6, qty);
            ps.setString(7, optionsJson);
            ps.setLong(8, Math.min(Inventory.LIMIT_GOLD, Math.max(0L, rewardGold)));
            ps.setInt(9, Math.max(0, rewardGem));
            ps.setInt(10, Math.max(0, rewardRuby));
            ps.setInt(11, Math.max(0, rewardSpin));
            ps.executeUpdate();
        }
    }

    private static Set<Integer> parseCsvInts(String csv) {
        Set<Integer> out = new HashSet<>();
        if (csv == null || csv.trim().isEmpty()) {
            return out;
        }
        for (String part : csv.split(",")) {
            try {
                int v = Integer.parseInt(part.trim());
                if (v > 0) {
                    out.add(v);
                }
            } catch (NumberFormatException ignored) {
                // bỏ qua phần tử lỗi
            }
        }
        return out;
    }

    private static String toCsvInts(Set<Integer> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        List<Integer> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(sorted.get(i));
        }
        return sb.toString();
    }

    private boolean ensureEnabled(Player player) {
        if (player == null) {
            return false;
        }
        if (!isEnabled()) {
            Service.gI().sendThongBao(player, "Tháp Vô Tận hiện đang bảo trì hoặc chưa mở!");
            return false;
        }
        return true;
    }

    public static List<Integer> getMilestoneFloors() {
        Integer[] copy = new Integer[MILESTONE_FLOORS.length];
        for (int i = 0; i < MILESTONE_FLOORS.length; i++) {
            copy[i] = MILESTONE_FLOORS[i];
        }
        return Collections.unmodifiableList(Arrays.asList(copy));
    }

    public static int getMenuNpcIdHint() {
        return ConstNpc.WHIS;
    }

    public static String formatFloorPreview(int floor, int partySize) {
        String weekKey = getCurrentWeekKey();
        FloorConfig cfg = buildFloorConfig(floor, partySize, weekKey);
        if (cfg.bossFloor) {
            return "Tầng " + cfg.floor + " [BOSS] HP: " + Util.numberToMoney(cfg.bossHp)
                    + " | Def: " + cfg.bossDefPct + "% | Né: " + cfg.bossDodgePct
                    + "% | Khiên: " + cfg.bossShieldHits + " hit | Timer: " + cfg.timerSeconds
                    + "s | Mod: " + getModifierName(cfg.modifierId);
        }
        return "Tầng " + cfg.floor + " HP quái: " + Util.numberToMoney(cfg.mobHp)
                + " | Timer: " + cfg.timerSeconds + "s | Mod: " + getModifierName(cfg.modifierId);
    }
}
