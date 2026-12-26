package services_dungeon;

import database.RewardInboxDAO;
import event.EventManager;
import player.Player;
import server.DBConnecter;
import services.ItemTimeService;
import services.Service;
import utils.Logger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Boss Bang Hội 7 Ngày (Multi-Bar {@code int}-safe {@code <= 2.0B/thanh}, tổng 47B qua 7 stage).
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_GUILD_BOSS} (mặc định {@code false}).
 *
 * <p>Hiệu chỉnh số liệu khớp {@code docs/research/prototypes/simulations/sim_guild_world_boss.json}
 * và {@code docs/research/17_SMART_BOTS_AND_NEXTGEN_BOSS_AI_SPEC.md} §7.
 * Bảng DB khớp {@code draft_sprint7_clanwar_codex.sql}:
 * {@code clan_boss_state}, {@code clan_boss_contrib}.</p>
 */
public class GuildBossService {

    private static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static GuildBossService instance;

    public static GuildBossService gI() {
        if (instance == null) {
            instance = new GuildBossService();
        }
        return instance;
    }

    // =========================================================================
    // Hằng số cấu hình (sim_guild_world_boss.json & Spec 01 §5.2)
    // =========================================================================
    public static final int MIN_STAGE = 1;
    public static final int MAX_STAGE = 7;
    public static final int MAX_SAFE_BAR_HP = 2_000_000_000;

    public static final int RUNS_PER_MEMBER_PER_DAY = 2;
    public static final int RUN_DURATION_SEC = 120;
    public static final long RUN_DURATION_MS = RUN_DURATION_SEC * 1000L;

    public static final int MIN_JOIN_DAYS = 2;
    public static final long ELIGIBILITY_FLAT_DMG = 50_000_000L;
    public static final int ELIGIBILITY_PCT_DMG = 1;

    public static final int FLUSH_INTERVAL_SEC = 15;
    public static final long SHIELD_BROKEN_WINDOW_MS = 9_000L;
    public static final int SHIELD_PASS_PCT = 25; // Khiên chặn 75%, lọt 25%

    public static final short ITEM_HONOR_COIN = 1911;
    public static final int BADGE_CLAN_CHAMPION = 29;

    /** Slot ItemTime text fallback không đụng dải 0..5 hiện hữu hay Tháp Vô Tận (11). */
    public static final byte TEXT_TIME_GUILD_BOSS_ID = 12;

    private static final long REWARD_EXPIRE_MS = 14L * 24L * 60L * 60L * 1000L;

    public static final class StageConfig {
        public final int stage;
        public final int bossId;
        public final String name;
        public final int bars;
        public final int barHp;
        public final long totalHp;
        public final int defMitPct;
        public final int rawCap; // 0 = không giới hạn
        public final int shieldHitsPerBar;
        public final int dodgePct;
        public final double brokenVulnMult;
        public final int rewardClanExp;
        public final int rewardHonorPerMem;
        public final int rewardGemPerMem;

        public StageConfig(int stage, int bossId, String name, int bars, int barHp,
                           int defMitPct, int rawCap, int shieldHitsPerBar, int dodgePct,
                           double brokenVulnMult, int rewardClanExp,
                           int rewardHonorPerMem, int rewardGemPerMem) {
            this.stage = stage;
            this.bossId = bossId;
            this.name = name;
            this.bars = bars;
            this.barHp = barHp;
            this.totalHp = (long) bars * (long) barHp;
            this.defMitPct = defMitPct;
            this.rawCap = rawCap;
            this.shieldHitsPerBar = shieldHitsPerBar;
            this.dodgePct = dodgePct;
            this.brokenVulnMult = brokenVulnMult;
            this.rewardClanExp = rewardClanExp;
            this.rewardHonorPerMem = rewardHonorPerMem;
            this.rewardGemPerMem = rewardGemPerMem;
        }
    }

    // 7 Stage khớp chính xác sim_guild_world_boss.json (tổng = 47.0B HP)
    private static final StageConfig[] STAGES = {
        new StageConfig(1, -980, "Vua Bạch Tuộc Biển Sâu", 1, 1_000_000_000, 10, 0,         15, 0,  1.0,  500,  100, 0),
        new StageConfig(2, -981, "Sơn Vương Thần Thú",     2, 1_000_000_000, 15, 0,         15, 0,  1.0,  750,  150, 0),
        new StageConfig(3, -982, "Gấu Tướng Thiết Pháo",   2, 1_500_000_000, 20, 6_000_000, 20, 0,  1.0,  1000, 200, 15),
        new StageConfig(4, -983, "Thánh Thành Cổ Hắc Ám",  3, 1_500_000_000, 25, 6_000_000, 20, 0,  1.75, 1400, 280, 25),
        new StageConfig(5, -984, "Bạo Chúa Hoàng Kim",     4, 1_500_000_000, 30, 6_000_000, 25, 0,  1.0,  1900, 360, 40),
        new StageConfig(6, -985, "Hợp Thể Bóng Đêm",       6, 1_750_000_000, 35, 6_000_000, 25, 20, 2.0,  2500, 500, 60),
        new StageConfig(7, -986, "Đại Ma Đế Hủy Diệt",    10, 2_000_000_000, 40, 6_000_000, 25, 25, 1.5,  3500, 800, 100)
    };

    public static final class ClanBossSnapshot {
        public final int clanId;
        public final String weekKey;
        public final int stage;
        public final int phasesLeft;
        public final int currentBarHp;
        public final long totalDmgDealt;
        public final boolean allCleared;

        public ClanBossSnapshot(int clanId, String weekKey, int stage, int phasesLeft,
                                int currentBarHp, long totalDmgDealt, boolean allCleared) {
            this.clanId = clanId;
            this.weekKey = weekKey;
            this.stage = stage;
            this.phasesLeft = phasesLeft;
            this.currentBarHp = currentBarHp;
            this.totalDmgDealt = totalDmgDealt;
            this.allCleared = allCleared;
        }

        public long remainingStageHp() {
            if (allCleared) {
                return 0L;
            }
            StageConfig cfg = getStageConfig(stage);
            return Math.max(0L, (long) currentBarHp + (long) phasesLeft * (long) cfg.barHp);
        }
    }

    public static final class ContribRow {
        public final int playerId;
        public final long damageDealt;
        public final int hits;
        public final int dailyRuns;
        public final int claimedWeekly;

        public ContribRow(int playerId, long damageDealt, int hits, int dailyRuns, int claimedWeekly) {
            this.playerId = playerId;
            this.damageDealt = damageDealt;
            this.hits = hits;
            this.dailyRuns = dailyRuns;
            this.claimedWeekly = claimedWeekly;
        }
    }

    public static final class HitResult {
        public final int appliedDamage;
        public final boolean dodged;
        public final boolean shieldBroken;
        public final boolean stageCleared;
        public final boolean allCleared;
        public final int currentStage;
        public final int currentBarHp;
        public final int phasesLeft;

        public HitResult(int appliedDamage, boolean dodged, boolean shieldBroken,
                         boolean stageCleared, boolean allCleared,
                         int currentStage, int currentBarHp, int phasesLeft) {
            this.appliedDamage = appliedDamage;
            this.dodged = dodged;
            this.shieldBroken = shieldBroken;
            this.stageCleared = stageCleared;
            this.allCleared = allCleared;
            this.currentStage = currentStage;
            this.currentBarHp = currentBarHp;
            this.phasesLeft = phasesLeft;
        }
    }

    private static final class ClanLiveState {
        final int clanId;
        final String weekKey;
        final Object persistLock = new Object();
        int stage;
        int phasesLeft;
        int currentBarHp;
        long totalDmgDealt;
        long pendingDmgDelta;
        int shieldHitsLeft;
        long brokenUntilMs;
        boolean dirty;
        boolean allCleared;

        ClanLiveState(int clanId, String weekKey, int stage, int phasesLeft,
                      int currentBarHp, long totalDmgDealt, int shieldHitsLeft, boolean allCleared) {
            this.clanId = clanId;
            this.weekKey = weekKey;
            this.stage = stage;
            this.phasesLeft = phasesLeft;
            this.currentBarHp = currentBarHp;
            this.totalDmgDealt = totalDmgDealt;
            this.shieldHitsLeft = shieldHitsLeft;
            this.allCleared = allCleared;
        }
    }

    private static final class ActiveRun {
        final int playerId;
        final int clanId;
        final String weekKey;
        final long startMs;
        final long endMs;
        long pendingDamage;
        int pendingHits;

        ActiveRun(int playerId, int clanId, String weekKey, long startMs, long endMs) {
            this.playerId = playerId;
            this.clanId = clanId;
            this.weekKey = weekKey;
            this.startMs = startMs;
            this.endMs = endMs;
        }
    }

    private final ConcurrentHashMap<Integer, ActiveRun> activeRuns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ClanLiveState> liveStates = new ConcurrentHashMap<>();
    private volatile ScheduledExecutorService flusher;

    private GuildBossService() {
    }

    // =========================================================================
    // Helpers cấu hình & thời gian
    // =========================================================================
    public static boolean isEnabled() {
        return EventManager.FEATURE_GUILD_BOSS;
    }

    public static String currentWeekKey() {
        LocalDate today = LocalDate.now(SERVER_ZONE);
        WeekFields wf = WeekFields.of(Locale.FRANCE);
        int year = today.get(wf.weekBasedYear());
        int week = today.get(wf.weekOfWeekBasedYear());
        return String.format("%04d-W%02d", year, week);
    }

    public static StageConfig getStageConfig(int stage) {
        int idx = Math.max(0, Math.min(STAGES.length - 1, stage - 1));
        return STAGES[idx];
    }

    public static List<StageConfig> getAllStages() {
        List<StageConfig> list = new ArrayList<>(STAGES.length);
        Collections.addAll(list, STAGES);
        return list;
    }

    public boolean isInRun(Player player) {
        if (player == null) {
            return false;
        }
        ActiveRun run = activeRuns.get((int) player.id);
        return run != null && System.currentTimeMillis() < run.endMs;
    }

    private synchronized void ensureFlusherStarted() {
        if (flusher != null && !flusher.isShutdown()) {
            return;
        }
        flusher = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "GuildBoss-Flusher");
            t.setDaemon(true);
            return t;
        });
        flusher.scheduleAtFixedRate(this::flushTick, FLUSH_INTERVAL_SEC, FLUSH_INTERVAL_SEC, TimeUnit.SECONDS);
    }

    private void flushTick() {
        try {
            long now = System.currentTimeMillis();
            for (ActiveRun run : new ArrayList<>(activeRuns.values())) {
                if (now >= run.endMs) {
                    finishRunInternal(run, "Hết thời gian lượt đánh (120s).");
                } else {
                    flushRunPending(run);
                }
            }
            for (ClanLiveState st : liveStates.values()) {
                boolean isDirty;
                synchronized (st) {
                    isDirty = st.dirty;
                }
                if (isDirty) {
                    persistClanState(st);
                }
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.flushTick error: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // Vào lượt đánh Boss Bang Hội (2 lượt/ngày, 120s/lượt, chống nhảy bang)
    // =========================================================================
    public boolean startRun(Player player) {
        if (!isEnabled()) {
            notifyPlayer(player, "Boss Bang Hội hiện chưa mở.");
            return false;
        }
        if (!isRealClanMember(player)) {
            notifyPlayer(player, "Bạn cần gia nhập bang hội để tham gia Boss Bang Hội.");
            return false;
        }
        if (player.clanMember.getNumDateFromJoinTimeToToday() < MIN_JOIN_DAYS) {
            notifyPlayer(player, "Cần ở trong bang tối thiểu " + MIN_JOIN_DAYS + " ngày để đánh Boss Bang Hội.");
            return false;
        }
        int playerId = (int) player.id;
        int clanId = player.clan.id;
        String weekKey = currentWeekKey();

        ClanLiveState state = getOrLoadLiveState(clanId, weekKey);
        if (state == null) {
            notifyPlayer(player, "Không thể tải trạng thái Boss Bang Hội.");
            return false;
        }
        int initialStage;
        synchronized (state) {
            if (state.allCleared) {
                notifyPlayer(player, "Bang bạn đã hạ hết 7 giai đoạn Boss tuần " + weekKey + "!");
                return false;
            }
            initialStage = state.stage;
        }

        long now = System.currentTimeMillis();
        ActiveRun run = new ActiveRun(playerId, clanId, weekKey, now, now + RUN_DURATION_MS);
        while (true) {
            ActiveRun existing = activeRuns.putIfAbsent(playerId, run);
            if (existing == null) {
                break;
            }
            if (System.currentTimeMillis() < existing.endMs) {
                notifyPlayer(player, "Bạn đang trong lượt đánh Boss Bang Hội.");
                return false;
            }
            finishRunInternal(existing, "Hết thời gian lượt đánh.");
        }

        boolean started = false;
        try {
            if (!consumeDailyRunAtomic(clanId, weekKey, playerId)) {
                notifyPlayer(player, "Bạn đã hết " + RUNS_PER_MEMBER_PER_DAY + " lượt đánh Boss Bang Hội hôm nay.");
                return false;
            }

            ensureFlusherStarted();
            StageConfig cfg = getStageConfig(initialStage);
            ensureGuildBossSpawned(player, clanId, cfg, weekKey);
            ItemTimeService.gI().sendTextTime(player, TEXT_TIME_GUILD_BOSS_ID,
                    "Boss Bang T" + cfg.stage + ": " + cfg.name, RUN_DURATION_SEC);
            notifyPlayer(player, "Bắt đầu lượt đánh " + cfg.name + " (Stage " + cfg.stage + "/" + MAX_STAGE + ", " + RUN_DURATION_SEC + "s).");
            started = true;
            return true;
        } finally {
            if (!started) {
                activeRuns.remove(playerId, run);
            }
        }
    }

    private final ConcurrentHashMap<Integer, boss.SprintEventBoss> activeClanBosses = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Integer> activeClanBossStages = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Object> clanSpawnLocks = new ConcurrentHashMap<>();

    private void ensureGuildBossSpawned(Player player, int clanId, StageConfig cfg) {
        ensureGuildBossSpawned(player, clanId, cfg, currentWeekKey());
    }

    private void ensureGuildBossSpawned(Player player, int clanId, StageConfig cfg, String weekKey) {
        Object clanLock = clanSpawnLocks.computeIfAbsent(clanId, k -> new Object());
        synchronized (clanLock) {
            try {
                ClanLiveState live = liveStates.get(stateKey(clanId, weekKey));
                if (live != null) {
                    int liveStage;
                    boolean cleared;
                    synchronized (live) {
                        liveStage = live.stage;
                        cleared = live.allCleared;
                    }
                    if (cleared || cfg.stage < liveStage) {
                        return;
                    }
                }
                boss.SprintEventBoss toDespawn = null;
                map.Zone existingZone = null;
                boolean reuseExisting = false;
                synchronized (activeClanBosses) {
                    boss.SprintEventBoss existing = activeClanBosses.get(clanId);
                    Integer existingStage = activeClanBossStages.get(clanId);
                    if (existing != null && !existing.isDespawned() && !existing.isDie()) {
                        if (existingStage != null && existingStage > cfg.stage) {
                            return;
                        }
                        if (existingStage != null && existingStage == cfg.stage && existing.id == cfg.bossId) {
                            existingZone = existing.zone;
                            reuseExisting = true;
                        } else {
                            toDespawn = existing;
                            activeClanBosses.remove(clanId, existing);
                            activeClanBossStages.remove(clanId);
                        }
                    } else if (existing != null) {
                        activeClanBosses.remove(clanId, existing);
                        activeClanBossStages.remove(clanId);
                    }
                }
                if (reuseExisting) {
                    if (player != null && player.zone != existingZone && existingZone != null) {
                        map.service.ChangeMapService.gI().changeMapYardrat(player, existingZone, 200, 336);
                    }
                    return;
                }
                if (toDespawn != null) {
                    toDespawn.despawnCleanly();
                }
                map.Zone targetZone = player != null ? player.zone : null;
                map.Map clanMap = map.service.MapService.gI().getMapById(153);
                if (clanMap != null && clanMap.zones != null && !clanMap.zones.isEmpty()) {
                    int zIdx = Math.floorMod(clanId, clanMap.zones.size());
                    targetZone = clanMap.zones.get(zIdx);
                    if (player != null && player.zone != targetZone) {
                        int sy = targetZone.map.yPhysicInTop(220, 280);
                        map.service.ChangeMapService.gI().changeMapYardrat(player, targetZone, 220, sy > 0 ? sy : 336);
                    }
                }
                if (targetZone == null) {
                    return;
                }
                boss.SprintEventBoss entity = new boss.SprintEventBoss(
                        boss.SprintEventBoss.Mode.GUILD_BOSS,
                        cfg.bossId,
                        cfg.name,
                        targetZone,
                        Math.max(1_000_000, cfg.barHp),
                        80_000 + cfg.stage * 20_000,
                        cfg.defMitPct,
                        cfg.dodgePct,
                        cfg.shieldHitsPerBar,
                        cfg.rawCap > 0 ? cfg.rawCap : 2_147_483_647L,
                        -1
                );
                synchronized (activeClanBosses) {
                    activeClanBosses.put(clanId, entity);
                    activeClanBossStages.put(clanId, cfg.stage);
                }
            } catch (Exception e) {
                Logger.error("GuildBossService.ensureGuildBossSpawned error: " + e.getMessage() + "\n");
            }
        }
    }

    public void endRun(Player player, String reason) {
        if (player == null) {
            return;
        }
        ActiveRun run = activeRuns.get((int) player.id);
        if (run != null) {
            finishRunInternal(run, reason != null ? reason : "Kết thúc lượt đánh.");
        }
        try {
            ItemTimeService.gI().removeTextTime(player, TEXT_TIME_GUILD_BOSS_ID);
        } catch (Exception ignored) {
        }
    }

    private void finishRunInternal(ActiveRun run, String reason) {
        if (!activeRuns.remove(run.playerId, run)) {
            return;
        }
        flushRunPending(run);
        ClanLiveState state = liveStates.get(stateKey(run.clanId, run.weekKey));
        if (state != null) {
            boolean isDirty;
            synchronized (state) {
                isDirty = state.dirty;
            }
            if (isDirty) {
                persistClanState(state);
            }
        }
        Player pl = server.Client.gI().getPlayer(run.playerId);
        if (pl != null && !pl.isBot) {
            try {
                ItemTimeService.gI().removeTextTime(pl, TEXT_TIME_GUILD_BOSS_ID);
            } catch (Exception ignored) {
            }
            Service.gI().sendThongBao(pl, reason);
        }
    }

    // =========================================================================
    // Xử lý đòn đánh Multi-Bar int-safe + THD 4p/5p + Khiên & Raw Cap
    // =========================================================================
    public HitResult recordHit(Player player, long rawDamage, boolean piercing) {
        if (!isEnabled() || !isRealClanMember(player)) {
            return new HitResult(0, false, false, false, false, 1, 0, 0);
        }
        ActiveRun run = activeRuns.get((int) player.id);
        if (run == null) {
            return new HitResult(0, false, false, false, false, 1, 0, 0);
        }
        long now = System.currentTimeMillis();
        if (now >= run.endMs) {
            finishRunInternal(run, "Hết thời gian lượt đánh (120s).");
            return new HitResult(0, false, false, false, false, 1, 0, 0);
        }
        ClanLiveState state = getOrLoadLiveState(run.clanId, run.weekKey);
        if (state == null) {
            return new HitResult(0, false, false, false, false, 1, 0, 0);
        }

        byte thdPieces = player.setClothes != null ? player.setClothes.thanHuyDiet : 0;
        boolean hasThd4 = thdPieces >= 4;
        boolean hasThd5 = thdPieces >= 5;

        int applied;
        boolean dodged = false;
        boolean shieldBroken = false;
        boolean stageCleared = false;
        boolean allCleared;
        int outStage;
        int outBarHp;
        int outPhasesLeft;

        synchronized (state) {
            if (state.allCleared) {
                return new HitResult(0, false, false, false, true, state.stage, 0, 0);
            }
            StageConfig cfg = getStageConfig(state.stage);

            // 1. Dodge (THD 4p xuyên né)
            if (!piercing && !hasThd4 && cfg.dodgePct > 0 && utils.Util.nextInt(100) < cfg.dodgePct) {
                dodged = true;
                applied = 0;
            } else {
                long dmg = Math.max(1L, rawDamage);

                // 2. Def mitigation
                if (!piercing && cfg.defMitPct > 0) {
                    dmg = Math.max(1L, dmg * (100L - cfg.defMitPct) / 100L);
                }

                // 3. Raw hit cap (trước bonus THD 5p theo Spec 01 §2 & §5.2)
                if (cfg.rawCap > 0) {
                    dmg = Math.min(dmg, cfg.rawCap);
                }

                // 4. Shield / Vulnerability window (THD 5p xuyên 50% phần bị chặn & trừ 2 hit)
                if (state.shieldHitsLeft > 0) {
                    long shielded = Math.max(1L, dmg * SHIELD_PASS_PCT / 100L);
                    if (hasThd5) {
                        long blocked = Math.max(0L, dmg - shielded);
                        dmg = Math.min(Integer.MAX_VALUE, shielded + blocked / 2L);
                    } else {
                        dmg = shielded;
                    }
                    int hitStep = hasThd5 ? 2 : 1;
                    state.shieldHitsLeft = Math.max(0, state.shieldHitsLeft - hitStep);
                    if (state.shieldHitsLeft == 0) {
                        shieldBroken = true;
                        state.brokenUntilMs = now + SHIELD_BROKEN_WINDOW_MS;
                    }
                } else if (now < state.brokenUntilMs && cfg.brokenVulnMult > 1.0) {
                    dmg = Math.min(Integer.MAX_VALUE, Math.round(dmg * cfg.brokenVulnMult));
                }

                // 5. THD 5p +35% sát thương lên Boss (kẹp int-safe)
                if (hasThd5) {
                    dmg = Math.min(Integer.MAX_VALUE, dmg * 135L / 100L);
                }

                applied = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, dmg));

                // 6. Trừ máu Multi-Bar (int-safe tuyệt đối <= 2.0B/thanh)
                state.currentBarHp -= applied;
                state.totalDmgDealt += applied;
                state.pendingDmgDelta += applied;
                state.dirty = true;

                if (state.currentBarHp <= 0) {
                    if (state.phasesLeft > 0) {
                        state.phasesLeft--;
                        state.currentBarHp = cfg.barHp;
                        state.shieldHitsLeft = cfg.shieldHitsPerBar;
                        state.brokenUntilMs = 0L;
                    } else {
                        stageCleared = true;
                        if (state.stage < MAX_STAGE) {
                            state.stage++;
                            StageConfig nextCfg = getStageConfig(state.stage);
                            state.phasesLeft = Math.max(0, nextCfg.bars - 1);
                            state.currentBarHp = nextCfg.barHp;
                            state.shieldHitsLeft = nextCfg.shieldHitsPerBar;
                            state.brokenUntilMs = 0L;
                        } else {
                            state.allCleared = true;
                            state.currentBarHp = 0;
                            state.phasesLeft = 0;
                        }
                    }
                }
            }
            allCleared = state.allCleared;
            outStage = state.stage;
            outBarHp = state.currentBarHp;
            outPhasesLeft = state.phasesLeft;
        }

        if (stageCleared) {
            persistClanState(state);
        }

        if (!dodged && applied > 0) {
            synchronized (run) {
                run.pendingDamage += applied;
                run.pendingHits++;
            }
        }
        if (stageCleared) {
            flushRunPending(run);
            if (allCleared) {
                boss.SprintEventBoss liveBoss;
                synchronized (activeClanBosses) {
                    liveBoss = activeClanBosses.remove(run.clanId);
                    activeClanBossStages.remove(run.clanId);
                }
                if (liveBoss != null) {
                    try {
                        liveBoss.despawnCleanly();
                    } catch (Exception ignored) {
                    }
                }
                finishRunInternal(run, "Chúc mừng! Bang bạn đã chinh phục toàn bộ 7 giai đoạn Boss tuần!");
            } else {
                StageConfig nextCfg = getStageConfig(outStage);
                ensureGuildBossSpawned(player, run.clanId, nextCfg, run.weekKey);
                int remainSec = (int) Math.max(1L, (run.endMs - System.currentTimeMillis()) / 1000L);
                try {
                    ItemTimeService.gI().sendTextTime(player, TEXT_TIME_GUILD_BOSS_ID,
                            "Boss Bang T" + nextCfg.stage + ": " + nextCfg.name, remainSec);
                } catch (Exception ignored) {
                }
                notifyPlayer(player, "Giai đoạn mới: " + nextCfg.name
                        + " (Stage " + nextCfg.stage + "/" + MAX_STAGE + ")!");
            }
        }
        return new HitResult(applied, dodged, shieldBroken, stageCleared, allCleared,
                outStage, outBarHp, outPhasesLeft);
    }

    // =========================================================================
    // Phần thưởng tuần (Kiểm tra >= 1% tổng dmg bang HOẶC >= 50M + >= 2 ngày bang)
    // =========================================================================
    public boolean claimWeeklyReward(Player player) {
        if (!isEnabled()) {
            notifyPlayer(player, "Boss Bang Hội hiện chưa mở.");
            return false;
        }
        if (!isRealClanMember(player)) {
            notifyPlayer(player, "Bạn cần gia nhập bang hội để nhận thưởng.");
            return false;
        }
        network.MySession s = player.session;
        if (s == null || s.userId <= 0) {
            notifyPlayer(player, "Bạn cần gia nhập bang hội để nhận thưởng.");
            return false;
        }
        if (player.clanMember.getNumDateFromJoinTimeToToday() < MIN_JOIN_DAYS) {
            notifyPlayer(player, "Cần ở trong bang tối thiểu " + MIN_JOIN_DAYS + " ngày để nhận thưởng.");
            return false;
        }

        int clanId = player.clan.id;
        int playerId = (int) player.id;
        int accountId = s.userId;
        String weekKey = currentWeekKey();

        // Chặn nhảy bang nhận lặp cùng tuần (player_id + week_key)
        if (hasClaimedAnyClanThisWeek(playerId, weekKey)) {
            notifyPlayer(player, "Bạn đã nhận thưởng Boss Bang Hội tuần " + weekKey + " rồi.");
            return false;
        }

        ClanBossSnapshot snap = getStatus(clanId, weekKey);
        if (snap == null || snap.totalDmgDealt <= 0L) {
            notifyPlayer(player, "Bang bạn chưa gây sát thương lên Boss tuần này.");
            return false;
        }

        long playerDmg = loadPlayerWeeklyDamage(clanId, weekKey, playerId);
        boolean meetsFlat = playerDmg >= ELIGIBILITY_FLAT_DMG;
        boolean meetsPct = snap.totalDmgDealt > 0L && (playerDmg * 100L >= snap.totalDmgDealt * ELIGIBILITY_PCT_DMG);
        if (!meetsFlat && !meetsPct) {
            notifyPlayer(player, "Cần đóng góp ít nhất 1% tổng sát thương bang hoặc 50M sát thương để nhận thưởng.");
            return false;
        }

        int clearedStages = snap.allCleared ? MAX_STAGE : Math.max(0, snap.stage - 1);
        if (clearedStages <= 0) {
            notifyPlayer(player, "Bang bạn chưa hạ xong giai đoạn Boss nào trong tuần " + weekKey + ".");
            return false;
        }

        final String claimSql = "UPDATE clan_boss_contrib SET claimed_weekly = 1 "
                + "WHERE clan_id = ? AND week_key = ? AND player_id = ? AND claimed_weekly = 0";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(claimSql)) {
            ps.setInt(1, clanId);
            ps.setString(2, weekKey);
            ps.setInt(3, playerId);
            if (ps.executeUpdate() != 1) {
                notifyPlayer(player, "Bạn đã nhận thưởng tuần " + weekKey + " rồi.");
                return false;
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.claimWeeklyReward error: " + e.getMessage() + "\n");
            return false;
        }

        int totalHonor = 0;
        int totalGem = 0;
        for (int st = 1; st <= clearedStages; st++) {
            StageConfig cfg = getStageConfig(st);
            totalHonor += cfg.rewardHonorPerMem;
            totalGem += cfg.rewardGemPerMem;
        }

        Timestamp exp = Timestamp.from(Instant.now().plusMillis(REWARD_EXPIRE_MS));
        String ref = "gb_wk:" + weekKey + ":" + playerId;
        String title = "Thưởng Boss Bang Hội Tuần " + weekKey + " (" + clearedStages + "/" + MAX_STAGE + " Stage)";
        boolean enqueued = RewardInboxDAO.enqueueReward(accountId, playerId, "EVENT", ref,
                title, ITEM_HONOR_COIN, totalHonor, null, 0L, totalGem, 0, 0, exp);
        if (!enqueued) {
            revertWeeklyClaim(clanId, weekKey, playerId);
            notifyPlayer(player, "Không thể gửi thưởng vào Hộp Thư lúc này. Vui lòng thử lại sau!");
            return false;
        }

        notifyPlayer(player, "Đã gửi thưởng Boss Bang Hội (" + totalHonor + " Xu, " + totalGem + " Ngọc) vào Hộp Thư.");
        return true;
    }

    private void revertWeeklyClaim(int clanId, String weekKey, int playerId) {
        final String revertSql = "UPDATE clan_boss_contrib SET claimed_weekly = 0 "
                + "WHERE clan_id = ? AND week_key = ? AND player_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(revertSql)) {
            ps.setInt(1, clanId);
            ps.setString(2, weekKey);
            ps.setInt(3, playerId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("GuildBossService.revertWeeklyClaim error: " + e.getMessage() + "\n");
        }
    }

    // =========================================================================
    // Đọc trạng thái & bảng đóng góp
    // =========================================================================
    public ClanBossSnapshot getStatus(int clanId, String weekKey) {
        ClanLiveState st = getOrLoadLiveState(clanId, weekKey);
        if (st == null) {
            return null;
        }
        synchronized (st) {
            return new ClanBossSnapshot(st.clanId, st.weekKey, st.stage,
                    st.phasesLeft, st.currentBarHp, st.totalDmgDealt, st.allCleared);
        }
    }

    public List<ContribRow> getClanContribLeaderboard(int clanId, String weekKey, int limit) {
        List<ContribRow> list = new ArrayList<>();
        if (clanId <= 0 || weekKey == null || weekKey.isEmpty()) {
            return list;
        }
        int safeLimit = Math.max(1, Math.min(100, limit));
        final String sql = "SELECT player_id, damage_dealt, hits, daily_runs, claimed_weekly "
                + "FROM clan_boss_contrib WHERE clan_id = ? AND week_key = ? "
                + "ORDER BY damage_dealt DESC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clanId);
            ps.setString(2, weekKey);
            ps.setInt(3, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ContribRow(
                            rs.getInt("player_id"),
                            rs.getLong("damage_dealt"),
                            rs.getInt("hits"),
                            rs.getInt("daily_runs"),
                            rs.getInt("claimed_weekly")
                    ));
                }
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.getClanContribLeaderboard error: " + e.getMessage() + "\n");
        }
        return list;
    }

    // =========================================================================
    // DB Persistence
    // =========================================================================
    private ClanLiveState getOrLoadLiveState(int clanId, String weekKey) {
        String key = stateKey(clanId, weekKey);
        ClanLiveState cached = liveStates.get(key);
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            cached = liveStates.get(key);
            if (cached != null) {
                return cached;
            }
            ClanLiveState loaded = loadOrInitClanState(clanId, weekKey);
            if (loaded != null) {
                liveStates.put(key, loaded);
            }
            return loaded;
        }
    }

    private ClanLiveState loadOrInitClanState(int clanId, String weekKey) {
        StageConfig first = getStageConfig(MIN_STAGE);
        final String insertSql = "INSERT IGNORE INTO clan_boss_state "
                + "(clan_id, week_key, stage, phases_left, current_bar_hp, total_dmg_dealt) "
                + "VALUES (?, ?, ?, ?, ?, 0)";
        final String selectSql = "SELECT stage, phases_left, current_bar_hp, total_dmg_dealt "
                + "FROM clan_boss_state WHERE clan_id = ? AND week_key = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer()) {
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setInt(1, clanId);
                ps.setString(2, weekKey);
                ps.setInt(3, first.stage);
                ps.setInt(4, Math.max(0, first.bars - 1));
                ps.setInt(5, Math.min(MAX_SAFE_BAR_HP, first.barHp));
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(selectSql)) {
                ps.setInt(1, clanId);
                ps.setString(2, weekKey);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int stage = Math.max(MIN_STAGE, Math.min(MAX_STAGE, rs.getInt("stage")));
                        int phasesLeft = Math.max(0, rs.getInt("phases_left"));
                        int curBarHp = Math.max(0, Math.min(MAX_SAFE_BAR_HP, rs.getInt("current_bar_hp")));
                        long totalDmg = Math.max(0L, rs.getLong("total_dmg_dealt"));
                        boolean allCleared = (stage == MAX_STAGE && phasesLeft == 0 && curBarHp == 0);
                        StageConfig cfg = getStageConfig(stage);
                        return new ClanLiveState(clanId, weekKey, stage, phasesLeft,
                                curBarHp, totalDmg, allCleared ? 0 : cfg.shieldHitsPerBar, allCleared);
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.loadOrInitClanState error: " + e.getMessage() + "\n");
        }
        return null;
    }

    private void persistClanState(ClanLiveState st) {
        synchronized (st.persistLock) {
            int snapStage;
            int snapPhasesLeft;
            int snapBarHp;
            long delta;
            int snapClanId;
            String snapWeekKey;
            synchronized (st) {
                if (!st.dirty && st.pendingDmgDelta <= 0L) {
                    return;
                }
                snapStage = st.stage;
                snapPhasesLeft = st.phasesLeft;
                snapBarHp = Math.max(0, Math.min(MAX_SAFE_BAR_HP, st.currentBarHp));
                delta = st.pendingDmgDelta;
                snapClanId = st.clanId;
                snapWeekKey = st.weekKey;
            }
            final String sql = "UPDATE clan_boss_state SET "
                    + "stage = ?, phases_left = ?, current_bar_hp = ?, total_dmg_dealt = total_dmg_dealt + ? "
                    + "WHERE clan_id = ? AND week_key = ?";
            try (Connection con = DBConnecter.getConnectionServer();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, snapStage);
                ps.setInt(2, snapPhasesLeft);
                ps.setInt(3, snapBarHp);
                ps.setLong(4, Math.max(0L, delta));
                ps.setInt(5, snapClanId);
                ps.setString(6, snapWeekKey);
                ps.executeUpdate();
                synchronized (st) {
                    st.pendingDmgDelta = Math.max(0L, st.pendingDmgDelta - delta);
                    st.dirty = st.pendingDmgDelta > 0L;
                }
            } catch (Exception e) {
                Logger.error("GuildBossService.persistClanState error: " + e.getMessage() + "\n");
            }
        }
    }

    private boolean consumeDailyRunAtomic(int clanId, String weekKey, int playerId) {
        LocalDate today = LocalDate.now(SERVER_ZONE);
        Date sqlToday = Date.valueOf(today);
        final String insertSql = "INSERT IGNORE INTO clan_boss_contrib "
                + "(clan_id, week_key, player_id, damage_dealt, hits, daily_runs, last_run_date, claimed_weekly) "
                + "VALUES (?, ?, ?, 0, 0, 0, NULL, 0)";
        final String updateSql = "UPDATE clan_boss_contrib "
                + "SET daily_runs = IF(last_run_date IS NULL OR last_run_date < ?, 1, daily_runs + 1), "
                + "last_run_date = ? "
                + "WHERE clan_id = ? AND week_key = ? AND player_id = ? "
                + "AND (last_run_date IS NULL OR last_run_date < ? OR daily_runs < ?)";
        try (Connection con = DBConnecter.getConnectionServer()) {
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setInt(1, clanId);
                ps.setString(2, weekKey);
                ps.setInt(3, playerId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setDate(1, sqlToday);
                ps.setDate(2, sqlToday);
                ps.setInt(3, clanId);
                ps.setString(4, weekKey);
                ps.setInt(5, playerId);
                ps.setDate(6, sqlToday);
                ps.setInt(7, RUNS_PER_MEMBER_PER_DAY);
                return ps.executeUpdate() == 1;
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.consumeDailyRunAtomic error: " + e.getMessage() + "\n");
            return false;
        }
    }

    private void flushRunPending(ActiveRun run) {
        long dmg;
        int hits;
        synchronized (run) {
            dmg = run.pendingDamage;
            hits = run.pendingHits;
            if (dmg <= 0L && hits <= 0) {
                return;
            }
            run.pendingDamage = 0L;
            run.pendingHits = 0;
        }
        final String sql = "UPDATE clan_boss_contrib "
                + "SET damage_dealt = damage_dealt + ?, hits = hits + ? "
                + "WHERE clan_id = ? AND week_key = ? AND player_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, dmg);
            ps.setInt(2, hits);
            ps.setInt(3, run.clanId);
            ps.setString(4, run.weekKey);
            ps.setInt(5, run.playerId);
            ps.executeUpdate();
        } catch (Exception e) {
            synchronized (run) {
                run.pendingDamage += dmg;
                run.pendingHits += hits;
            }
            Logger.error("GuildBossService.flushRunPending error: " + e.getMessage() + "\n");
        }
    }

    private boolean hasClaimedAnyClanThisWeek(int playerId, String weekKey) {
        final String sql = "SELECT 1 FROM clan_boss_contrib "
                + "WHERE player_id = ? AND week_key = ? AND claimed_weekly = 1 LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.setString(2, weekKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.hasClaimedAnyClanThisWeek error: " + e.getMessage() + "\n");
            return true; // fail-closed chống nhận lặp
        }
    }

    private long loadPlayerWeeklyDamage(int clanId, String weekKey, int playerId) {
        final String sql = "SELECT damage_dealt FROM clan_boss_contrib "
                + "WHERE clan_id = ? AND week_key = ? AND player_id = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clanId);
            ps.setString(2, weekKey);
            ps.setInt(3, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Math.max(0L, rs.getLong("damage_dealt")) : 0L;
            }
        } catch (Exception e) {
            Logger.error("GuildBossService.loadPlayerWeeklyDamage error: " + e.getMessage() + "\n");
            return 0L;
        }
    }

    // =========================================================================
    // Utilities
    // =========================================================================
    private static String stateKey(int clanId, String weekKey) {
        return clanId + ":" + weekKey;
    }

    private static boolean isRealClanMember(Player player) {
        return player != null && player.isPl() && !player.isBot && !player.isBoss
                && player.id > 0 && player.clan != null && player.clanMember != null;
    }

    private static void notifyPlayer(Player player, String msg) {
        if (player != null && !player.isBot && msg != null && !msg.isEmpty()) {
            Service.gI().sendThongBao(player, msg);
        }
    }
}
