package services;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import consts.ConstItem;
import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import player.Inventory;
import player.NPoint;
import player.Player;
import player_badges.BadgesData;
import server.DBConnecter;
import utils.Logger;

/**
 * Dịch vụ Chuyển Sinh / Đột Phá Cảnh Giới CS1–CS5 & Thiên Phú Nội Tại — Sprint 8 (S2b).
 * Được bảo vệ bởi cờ {@link EventManager#FEATURE_ASCENSION}.
 *
 * <p>Hiệu chỉnh chính thức theo {@code S2b Calibrated Target} (Spec 02 §6):
 * <ul>
 *   <li>CS1 Phá Kén: {@code 5B} vàng + {@code 500} gem → {@code +2%} trần, {@code +2} điểm.</li>
 *   <li>CS2 Thức Tỉnh: {@code 12B} vàng + {@code 1,000} gem + {@code 20} NL Boss → {@code +4%} trần, {@code +3} điểm.</li>
 *   <li>CS3 Thần Cảnh: {@code 25B} vàng + {@code 2,000} gem + {@code 50} NL Boss → {@code +6%} trần, {@code +1%} crit, {@code +4} điểm.</li>
 *   <li>CS4 Hủy Diệt: {@code 45B} vàng + {@code 4,000} gem + {@code 80} NL Boss → {@code +8%} trần, {@code +2%} crit, {@code +5} điểm.</li>
 *   <li>CS5 Siêu Việt: {@code 75B} vàng + {@code 6,000} gem + {@code 120} NL Boss → {@code +10%} trần, {@code +3%} crit,
 *       {@code +6} điểm (tổng {@code 20}), giữ nguyên {@code 120B} SM & trao Danh hiệu {@code #28}.</li>
 * </ul>
 * Bảo toàn 100% trang bị, kỹ năng, đệ tử, bang hội và <b>tiến độ nhiệm vụ chính</b>.
 * Mọi phép tính chỉ số dùng {@code long} và kẹp trần {@code 2_000_000_000L} trước khi ép {@code int}.
 * Bảng DB: {@code player_ascension}.
 */
public class AscensionService {

    private static volatile AscensionService instance;

    public static AscensionService gI() {
        AscensionService local = instance;
        if (local == null) {
            synchronized (AscensionService.class) {
                local = instance;
                if (local == null) {
                    local = new AscensionService();
                    instance = local;
                }
            }
        }
        return local;
    }

    public static final int MAX_REBIRTH_LEVEL = 5;
    public static final int MAX_TOTAL_TALENT_POINTS = 20;
    public static final long REBIRTH_POWER_REQ = 120_000_000_000L;
    public static final long POST_REBIRTH_POWER = 1_500_000_000L;
    public static final long SAFE_INT_STAT_CAP = 2_000_000_000L;

    // Danh hiệu CS5 (KHÔNG đụng #25-27 PvP và #29 Bang hội)
    public static final int BADGE_CS5_ID = 28;
    public static final int BADGE_CS5_DAYS = 3650;

    // Option an toàn <= 255 (former 258 bị chặn bởi trần writeByte)
    public static final int OPT_ASCENSION_TIER = 172;
    public static final int OPT_BOUND = 30;

    // Vật phẩm thưởng hộp thư mốc CS5
    public static final int ITEM_CS5_MILESTONE_BOX = 1922;

    // Nguyên liệu Boss mặc định (có thể truyền override khi gọi overload)
    public static final int DEFAULT_BOSS_MAT_ITEM_ID = ConstItem.MANH_HON_BONG_TAI;

    // Phí tẩy điểm Thiên Phú (Spec 02 §6.3)
    public static final int RESPEC_GEM_COST = 500;
    public static final int RESPEC_TV_COST = 5;
    public static final long RESPEC_COOLDOWN_MS = 24L * 60L * 60L * 1000L;

    // Khóa Thiên Phú (3 nhánh × 4 tầng)
    public static final String TALENT_WAR_BOSS_DMG = "war_boss_dmg";
    public static final String TALENT_WAR_ARMOR_PEN = "war_armor_pen";
    public static final String TALENT_WAR_CRIT_DMG = "war_crit_dmg";
    public static final String TALENT_WAR_EXEC_T4 = "war_exec_t4";

    public static final String TALENT_DEF_HP_PCT = "def_hp_pct";
    public static final String TALENT_DEF_DMG_RED = "def_dmg_red";
    public static final String TALENT_DEF_REGEN_PCT = "def_regen_pct";
    public static final String TALENT_DEF_CHEAT_DEATH_T4 = "def_cheat_death_t4";

    public static final String TALENT_ECO_TLGOLD = "eco_tlgold";
    public static final String TALENT_ECO_TNSM = "eco_tnsm";
    public static final String TALENT_ECO_OXY_SAVE = "eco_oxy_save";
    public static final String TALENT_ECO_BEAN_SAVE_T4 = "eco_bean_save_t4";

    // Bảng mốc S2b Calibrated: CS1 5B / CS2 12B / CS3 25B / CS4 45B / CS5 75B
    private static final TierSpec[] TIER_SPECS = new TierSpec[]{
        new TierSpec(1, "CS1 — Phá Kén",   5_000_000_000L,  500,   0,  2, 0, 2, false),
        new TierSpec(2, "CS2 — Thức Tỉnh", 12_000_000_000L, 1000,  20,  4, 0, 3, false),
        new TierSpec(3, "CS3 — Thần Cảnh", 25_000_000_000L, 2000,  50,  6, 1, 4, false),
        new TierSpec(4, "CS4 — Hủy Diệt",  45_000_000_000L, 4000,  80,  8, 2, 5, false),
        new TierSpec(5, "CS5 — Siêu Việt", 75_000_000_000L, 6000, 120, 10, 3, 6, true)
    };

    private static final Map<String, TalentDef> TALENT_DEFS;

    static {
        Map<String, TalentDef> defs = new LinkedHashMap<>();
        defs.put(TALENT_WAR_BOSS_DMG, new TalentDef(TALENT_WAR_BOSS_DMG, "WAR", 5, false));
        defs.put(TALENT_WAR_ARMOR_PEN, new TalentDef(TALENT_WAR_ARMOR_PEN, "WAR", 5, false));
        defs.put(TALENT_WAR_CRIT_DMG, new TalentDef(TALENT_WAR_CRIT_DMG, "WAR", 5, false));
        defs.put(TALENT_WAR_EXEC_T4, new TalentDef(TALENT_WAR_EXEC_T4, "WAR", 1, true));

        defs.put(TALENT_DEF_HP_PCT, new TalentDef(TALENT_DEF_HP_PCT, "DEF", 5, false));
        defs.put(TALENT_DEF_DMG_RED, new TalentDef(TALENT_DEF_DMG_RED, "DEF", 5, false));
        defs.put(TALENT_DEF_REGEN_PCT, new TalentDef(TALENT_DEF_REGEN_PCT, "DEF", 5, false));
        defs.put(TALENT_DEF_CHEAT_DEATH_T4, new TalentDef(TALENT_DEF_CHEAT_DEATH_T4, "DEF", 1, true));

        defs.put(TALENT_ECO_TLGOLD, new TalentDef(TALENT_ECO_TLGOLD, "ECO", 5, false));
        defs.put(TALENT_ECO_TNSM, new TalentDef(TALENT_ECO_TNSM, "ECO", 5, false));
        defs.put(TALENT_ECO_OXY_SAVE, new TalentDef(TALENT_ECO_OXY_SAVE, "ECO", 5, false));
        defs.put(TALENT_ECO_BEAN_SAVE_T4, new TalentDef(TALENT_ECO_BEAN_SAVE_T4, "ECO", 1, true));
        TALENT_DEFS = Collections.unmodifiableMap(defs);
    }

    private final ConcurrentHashMap<Long, Object> playerLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, AscensionState> stateCache = new ConcurrentHashMap<>();

    private AscensionService() {
    }

    public void evictCache(long playerId) {
        stateCache.remove(playerId);
    }

    private Object lockForPlayer(long playerId) {
        return playerLocks.computeIfAbsent(playerId, k -> new Object());
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_ASCENSION;
    }

    // =========================================================================
    // DTOs
    // =========================================================================

    public static final class TierSpec {
        public final int level;
        public final String title;
        public final long goldCost;
        public final int gemCost;
        public final int bossMatCost;
        public final int baseCapBonusPct;
        public final int critBonus;
        public final int talentPointsGain;
        public final boolean keepPower;

        public TierSpec(int level, String title, long goldCost, int gemCost, int bossMatCost,
                int baseCapBonusPct, int critBonus, int talentPointsGain, boolean keepPower) {
            this.level = level;
            this.title = title;
            this.goldCost = goldCost;
            this.gemCost = gemCost;
            this.bossMatCost = bossMatCost;
            this.baseCapBonusPct = baseCapBonusPct;
            this.critBonus = critBonus;
            this.talentPointsGain = talentPointsGain;
            this.keepPower = keepPower;
        }
    }

    public static final class TalentDef {
        public final String key;
        public final String branch;
        public final int maxRank;
        public final boolean isTier4;

        public TalentDef(String key, String branch, int maxRank, boolean isTier4) {
            this.key = key;
            this.branch = branch;
            this.maxRank = maxRank;
            this.isTier4 = isTier4;
        }
    }

    public static final class AscensionState {
        public final long playerId;
        public final int rebirthLevel;
        public final int talentPoints;
        public final Map<String, Integer> talents;
        public final long lastRebirthAt;
        public final long lastRespecAt;

        public AscensionState(long playerId, int rebirthLevel, int talentPoints,
                Map<String, Integer> talents, long lastRebirthAt, long lastRespecAt) {
            this.playerId = playerId;
            this.rebirthLevel = Math.max(0, Math.min(MAX_REBIRTH_LEVEL, rebirthLevel));
            this.talentPoints = Math.max(0, talentPoints);
            this.talents = talents == null ? Collections.emptyMap() : Collections.unmodifiableMap(new HashMap<>(talents));
            this.lastRebirthAt = lastRebirthAt;
            this.lastRespecAt = lastRespecAt;
        }
    }

    public static final class AscensionBonuses {
        public final int rebirthLevel;
        public final int baseCapBonusPct;
        public final int critBonus;
        public final int bossDmgPct;
        public final int armorPenPct;
        public final int critDmgPct;
        public final boolean hasExecT4;
        public final int hpPct;
        public final int dmgRedPct;
        public final int regenPct;
        public final boolean hasCheatDeathT4;
        public final int tlGoldBonus;
        public final int tnsmBonusPct;
        public final int oxySavePct;
        public final boolean hasBeanSaveT4;

        public AscensionBonuses(int rebirthLevel, int baseCapBonusPct, int critBonus,
                int bossDmgPct, int armorPenPct, int critDmgPct, boolean hasExecT4,
                int hpPct, int dmgRedPct, int regenPct, boolean hasCheatDeathT4,
                int tlGoldBonus, int tnsmBonusPct, int oxySavePct, boolean hasBeanSaveT4) {
            this.rebirthLevel = rebirthLevel;
            this.baseCapBonusPct = baseCapBonusPct;
            this.critBonus = critBonus;
            this.bossDmgPct = bossDmgPct;
            this.armorPenPct = armorPenPct;
            this.critDmgPct = critDmgPct;
            this.hasExecT4 = hasExecT4;
            this.hpPct = hpPct;
            this.dmgRedPct = dmgRedPct;
            this.regenPct = regenPct;
            this.hasCheatDeathT4 = hasCheatDeathT4;
            this.tlGoldBonus = tlGoldBonus;
            this.tnsmBonusPct = tnsmBonusPct;
            this.oxySavePct = oxySavePct;
            this.hasBeanSaveT4 = hasBeanSaveT4;
        }

        public static AscensionBonuses empty() {
            return new AscensionBonuses(0, 0, 0, 0, 0, 0, false, 0, 0, 0, false, 0, 0, 0, false);
        }
    }

    public static final class ActionResult {
        public final boolean success;
        public final String message;
        public final AscensionState state;

        public ActionResult(boolean success, String message, AscensionState state) {
            this.success = success;
            this.message = message;
            this.state = state;
        }
    }

    public static TierSpec getTierSpec(int targetLevel) {
        if (targetLevel < 1 || targetLevel > MAX_REBIRTH_LEVEL) {
            return null;
        }
        return TIER_SPECS[targetLevel - 1];
    }

    public static int getTotalPointsForLevel(int level) {
        int clamped = Math.max(0, Math.min(MAX_REBIRTH_LEVEL, level));
        int total = 0;
        for (int i = 0; i < clamped; i++) {
            total += TIER_SPECS[i].talentPointsGain;
        }
        return Math.min(MAX_TOTAL_TALENT_POINTS, total);
    }

    /**
     * Kẹp chỉ số cuối bằng {@code long} trước khi chuyển về {@code int} (chặn tràn 2.14B).
     */
    public static int clampStatToInt(long value) {
        return (int) Math.max(0L, Math.min(SAFE_INT_STAT_CAP, value));
    }

    // =========================================================================
    // Tải trạng thái & tính bonus
    // =========================================================================

    public AscensionState getOrLoad(long playerId) {
        if (playerId <= 0) {
            return new AscensionState(playerId, 0, 0, Collections.emptyMap(), 0L, 0L);
        }
        AscensionState cached = stateCache.get(playerId);
        if (cached != null) {
            return cached;
        }
        final String sql = "SELECT rebirth_level, talent_points, talent_json, last_rebirth_at, last_respec_at "
                + "FROM player_ascension WHERE player_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    AscensionState loaded = new AscensionState(
                            playerId,
                            rs.getInt("rebirth_level"),
                            rs.getInt("talent_points"),
                            parseTalentsJson(rs.getString("talent_json")),
                            rs.getLong("last_rebirth_at"),
                            rs.getLong("last_respec_at")
                    );
                    stateCache.put(playerId, loaded);
                    return loaded;
                }
            }
        } catch (Exception e) {
            Logger.logException(AscensionService.class, e, "getOrLoad failed for player " + playerId);
        }
        AscensionState empty = new AscensionState(playerId, 0, 0, Collections.emptyMap(), 0L, 0L);
        stateCache.put(playerId, empty);
        return empty;
    }

    public AscensionBonuses computeBonuses(long playerId) {
        if (!isEnabled() || playerId <= 0) {
            return AscensionBonuses.empty();
        }
        return computeBonuses(getOrLoad(playerId));
    }

    public static AscensionBonuses computeBonuses(AscensionState state) {
        if (state == null || state.rebirthLevel <= 0) {
            return AscensionBonuses.empty();
        }
        TierSpec spec = getTierSpec(state.rebirthLevel);
        int capBonus = spec != null ? spec.baseCapBonusPct : 0;
        int critBonus = spec != null ? spec.critBonus : 0;
        Map<String, Integer> t = state.talents;

        return new AscensionBonuses(
                state.rebirthLevel,
                capBonus,
                critBonus,
                getRank(t, TALENT_WAR_BOSS_DMG) * 2,
                getRank(t, TALENT_WAR_ARMOR_PEN),
                getRank(t, TALENT_WAR_CRIT_DMG) * 2,
                getRank(t, TALENT_WAR_EXEC_T4) >= 1,
                getRank(t, TALENT_DEF_HP_PCT) * 2,
                getRank(t, TALENT_DEF_DMG_RED),
                getRank(t, TALENT_DEF_REGEN_PCT) * 3,
                getRank(t, TALENT_DEF_CHEAT_DEATH_T4) >= 1,
                Math.min(50, getRank(t, TALENT_ECO_TLGOLD) * 10),
                getRank(t, TALENT_ECO_TNSM) * 5,
                getRank(t, TALENT_ECO_OXY_SAVE) * 2,
                getRank(t, TALENT_ECO_BEAN_SAVE_T4) >= 1
        );
    }

    // =========================================================================
    // Đột phá Chuyển Sinh CS1–CS5 (S2b calibrated)
    // =========================================================================

    public ActionResult ascend(Player player) {
        return ascend(player, DEFAULT_BOSS_MAT_ITEM_ID);
    }

    public ActionResult ascend(Player player, int bossMatItemId) {
        if (!isEnabled()) {
            return fail(player, "Tính năng Chuyển Sinh / Cảnh Giới hiện đang tạm đóng.", null);
        }
        if (!isRealPlayer(player) || player.nPoint == null || player.inventory == null) {
            return new ActionResult(false, "Người chơi không hợp lệ.", null);
        }
        if (player.nPoint.limitPower < NPoint.MAX_LIMIT) {
            return fail(player, "Cần đạt giới hạn sức mạnh tối đa (" + NPoint.MAX_LIMIT + ").", null);
        }
        if (player.nPoint.power < REBIRTH_POWER_REQ) {
            return fail(player, "Cần đạt tối thiểu 120 tỷ sức mạnh để đột phá.", null);
        }

        synchronized (lockForPlayer(player.id)) {
            if (player.nPoint.limitPower < NPoint.MAX_LIMIT) {
                return fail(player, "Cần đạt giới hạn sức mạnh tối đa (" + NPoint.MAX_LIMIT + ").", null);
            }
            if (player.nPoint.power < REBIRTH_POWER_REQ) {
                return fail(player, "Cần đạt tối thiểu 120 tỷ sức mạnh để đột phá.", null);
            }
            Connection con = null;
            boolean paid = false;
            TierSpec paidSpec = null;
            List<Item.ItemOption> savedBossMatOpts = null;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                AscensionState current = loadOrInitForUpdate(con, player.id);
                if (current.rebirthLevel >= MAX_REBIRTH_LEVEL) {
                    safeRollback(con);
                    return fail(player, "Bạn đã đạt cảnh giới tối đa CS5 — Siêu Việt.", current);
                }

                TierSpec nextSpec = getTierSpec(current.rebirthLevel + 1);
                if (nextSpec == null) {
                    safeRollback(con);
                    return fail(player, "Mốc chuyển sinh không hợp lệ.", current);
                }

                // Kiểm tra chi phí S2b (long gold an toàn dưới LIMIT_GOLD) & trừ tiền trong khóa player.inventory
                int nextLevel = nextSpec.level;
                int nextPoints = Math.min(MAX_TOTAL_TALENT_POINTS, current.talentPoints + nextSpec.talentPointsGain);
                long now = System.currentTimeMillis();
                synchronized (player.inventory) {
                    if (nextSpec.goldCost > Inventory.LIMIT_GOLD || player.inventory.gold < nextSpec.goldCost) {
                        safeRollback(con);
                        return fail(player, "Cần " + (nextSpec.goldCost / 1_000_000_000L) + " tỷ vàng thô.", current);
                    }
                    if (player.inventory.gem < nextSpec.gemCost) {
                        safeRollback(con);
                        return fail(player, "Cần " + nextSpec.gemCost + " ngọc xanh.", current);
                    }
                    Item bossMat = null;
                    if (nextSpec.bossMatCost > 0) {
                        bossMat = InventoryService.gI().findItemBag(player, bossMatItemId);
                        if (bossMat == null || bossMat.quantity < nextSpec.bossMatCost) {
                            safeRollback(con);
                            return fail(player, "Cần " + nextSpec.bossMatCost + " nguyên liệu Boss (ID " + bossMatItemId + ").", current);
                        }
                    }

                    // Trừ tài nguyên
                    player.inventory.gold = Math.max(0L, player.inventory.gold - nextSpec.goldCost);
                    player.inventory.subGem(nextSpec.gemCost);
                    if (nextSpec.bossMatCost > 0 && bossMat != null) {
                        savedBossMatOpts = snapshotItemOptions(bossMat);
                        InventoryService.gI().subQuantityItemsBag(player, bossMat, nextSpec.bossMatCost);
                    }
                    paid = true;
                    paidSpec = nextSpec;
                }

                // Cập nhật DB NGOÀI synchronized (player.inventory)
                final String updateSql = "UPDATE player_ascension "
                        + "SET rebirth_level = ?, talent_points = ?, last_rebirth_at = ? "
                        + "WHERE player_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, nextLevel);
                    ps.setInt(2, nextPoints);
                    ps.setLong(3, now);
                    ps.setLong(4, player.id);
                    ps.executeUpdate();
                }

                con.commit();
                paid = false;

                // Áp dụng đặt lại SM (CS1-CS4) hoặc giữ nguyên 120B (CS5); KHÔNG chạm playerTask!
                applyPostAscensionStats(player, nextSpec);

                if (nextLevel == MAX_REBIRTH_LEVEL) {
                    grantCs5BadgeAndMilestoneReward(player);
                }

                Service.gI().sendMoney(player);
                InventoryService.gI().sendItemBags(player);
                Service.gI().point(player);
                Service.gI().Send_Info_NV(player);

                AscensionState updated = new AscensionState(
                        player.id, nextLevel, nextPoints, current.talents, now, current.lastRespecAt);
                String okMsg = "Đột phá thành công " + nextSpec.title
                        + "! Nhận +" + nextSpec.talentPointsGain + " điểm Thiên Phú.";
                Service.gI().sendThongBao(player, okMsg);
                stateCache.put(player.id, updated);
                return new ActionResult(true, okMsg, updated);
            } catch (Exception e) {
                safeRollback(con);
                boolean needBossMatInbox = false;
                if (paid && paidSpec != null) {
                    synchronized (player.inventory) {
                        needBossMatInbox = !refundAscensionCost(player, paidSpec, bossMatItemId, savedBossMatOpts);
                    }
                }
                if (needBossMatInbox && paidSpec != null && paidSpec.bossMatCost > 0) {
                    enqueueRefundItemInbox(player, bossMatItemId, paidSpec.bossMatCost, savedBossMatOpts,
                            "Hoàn trả nguyên liệu Boss (Chuyển Sinh)");
                }
                Logger.logException(AscensionService.class, e, "ascend failed for player " + player.id);
                return fail(player, "Đột phá thất bại do lỗi hệ thống, đã hoàn trả tài nguyên.", null);
            } finally {
                closeQuietly(con);
            }
        }
    }

    // =========================================================================
    // Cộng điểm Thiên Phú & Tẩy điểm (Respec)
    // =========================================================================

    public ActionResult allocateTalent(Player player, String talentKey, int pointsToAdd) {
        if (!isEnabled()) {
            return fail(player, "Tính năng Chuyển Sinh hiện đang tạm đóng.", null);
        }
        if (!isRealPlayer(player) || talentKey == null || pointsToAdd <= 0) {
            return new ActionResult(false, "Tham số Thiên Phú không hợp lệ.", null);
        }
        TalentDef def = TALENT_DEFS.get(talentKey.trim());
        if (def == null) {
            return fail(player, "Nhánh Thiên Phú không tồn tại.", null);
        }

        synchronized (lockForPlayer(player.id)) {
            Connection con = null;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                AscensionState current = loadOrInitForUpdate(con, player.id);
                if (current.rebirthLevel <= 0) {
                    safeRollback(con);
                    return fail(player, "Cần đạt tối thiểu CS1 để dùng điểm Thiên Phú.", current);
                }
                if (current.talentPoints < pointsToAdd) {
                    safeRollback(con);
                    return fail(player, "Không đủ điểm Thiên Phú (còn " + current.talentPoints + ").", current);
                }

                Map<String, Integer> nextTalents = new HashMap<>(current.talents);
                int currentRank = getRank(nextTalents, def.key);
                if (currentRank + pointsToAdd > def.maxRank) {
                    safeRollback(con);
                    return fail(player, "Vượt cấp tối đa của kỹ năng Thiên Phú này (" + def.maxRank + ").", current);
                }
                if (def.isTier4 && countBranchPoints(nextTalents, def.branch) < 6) {
                    safeRollback(con);
                    return fail(player, "Cần tối thiểu 6 điểm trong nhánh " + def.branch + " để mở tầng 4.", current);
                }

                nextTalents.put(def.key, currentRank + pointsToAdd);
                int remainingPts = current.talentPoints - pointsToAdd;
                String json = serializeTalentsJson(nextTalents);

                final String updateSql = "UPDATE player_ascension SET talent_points = ?, talent_json = ? "
                        + "WHERE player_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, remainingPts);
                    ps.setString(2, json);
                    ps.setLong(3, player.id);
                    ps.executeUpdate();
                }

                con.commit();
                AscensionState updated = new AscensionState(
                        player.id, current.rebirthLevel, remainingPts, nextTalents,
                        current.lastRebirthAt, current.lastRespecAt);
                String okMsg = "Đã cộng +" + pointsToAdd + " điểm vào " + def.key
                        + " (còn " + remainingPts + " điểm).";
                Service.gI().sendThongBao(player, okMsg);
                stateCache.put(player.id, updated);
                return new ActionResult(true, okMsg, updated);
            } catch (Exception e) {
                safeRollback(con);
                Logger.logException(AscensionService.class, e, "allocateTalent failed for player " + player.id);
                return fail(player, "Không thể cộng điểm Thiên Phú lúc này.", null);
            } finally {
                closeQuietly(con);
            }
        }
    }

    public ActionResult respecTalents(Player player) {
        if (!isEnabled()) {
            return fail(player, "Tính năng Chuyển Sinh hiện đang tạm đóng.", null);
        }
        if (!isRealPlayer(player) || player.inventory == null) {
            return new ActionResult(false, "Người chơi không hợp lệ.", null);
        }

        synchronized (lockForPlayer(player.id)) {
            Connection con = null;
            boolean paid = false;
            List<Item.ItemOption> savedTvOpts = null;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                AscensionState current = loadOrInitForUpdate(con, player.id);
                if (current.rebirthLevel <= 0) {
                    safeRollback(con);
                    return fail(player, "Bạn chưa chuyển sinh nên không cần tẩy điểm.", current);
                }
                long now = System.currentTimeMillis();
                if (current.lastRespecAt > 0L && now - current.lastRespecAt < RESPEC_COOLDOWN_MS) {
                    safeRollback(con);
                    long hoursLeft = Math.max(1L, (RESPEC_COOLDOWN_MS - (now - current.lastRespecAt)) / 3_600_000L);
                    return fail(player, "Cần chờ khoảng " + hoursLeft + " giờ nữa để tẩy điểm.", current);
                }
                int refundedPts = getTotalPointsForLevel(current.rebirthLevel);
                synchronized (player.inventory) {
                    if (player.inventory.gem < RESPEC_GEM_COST) {
                        safeRollback(con);
                        return fail(player, "Cần " + RESPEC_GEM_COST + " ngọc xanh để tẩy điểm.", current);
                    }
                    Item tv = InventoryService.gI().findItemBag(player, ConstItem.THOI_VANG);
                    if (tv == null || tv.quantity < RESPEC_TV_COST) {
                        safeRollback(con);
                        return fail(player, "Cần " + RESPEC_TV_COST + " Thỏi vàng để tẩy điểm.", current);
                    }

                    player.inventory.subGem(RESPEC_GEM_COST);
                    savedTvOpts = snapshotItemOptions(tv);
                    InventoryService.gI().subQuantityItemsBag(player, tv, RESPEC_TV_COST);
                    paid = true;
                }

                // Cập nhật DB NGOÀI synchronized (player.inventory)
                final String updateSql = "UPDATE player_ascension "
                        + "SET talent_points = ?, talent_json = '{}', last_respec_at = ? "
                        + "WHERE player_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, refundedPts);
                    ps.setLong(2, now);
                    ps.setLong(3, player.id);
                    ps.executeUpdate();
                }

                con.commit();
                paid = false;

                Service.gI().sendMoney(player);
                InventoryService.gI().sendItemBags(player);

                AscensionState updated = new AscensionState(
                        player.id, current.rebirthLevel, refundedPts, Collections.emptyMap(),
                        current.lastRebirthAt, now);
                String okMsg = "Tẩy điểm Thiên Phú thành công! Hoàn lại " + refundedPts + " điểm.";
                Service.gI().sendThongBao(player, okMsg);
                stateCache.put(player.id, updated);
                return new ActionResult(true, okMsg, updated);
            } catch (Exception e) {
                safeRollback(con);
                boolean needTvInbox = false;
                if (paid) {
                    synchronized (player.inventory) {
                        long nextGem = (long) player.inventory.gem + RESPEC_GEM_COST;
                        player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, nextGem));
                        needTvInbox = !refundItem(player, ConstItem.THOI_VANG, RESPEC_TV_COST, savedTvOpts);
                    }
                }
                if (needTvInbox) {
                    enqueueRefundItemInbox(player, ConstItem.THOI_VANG, RESPEC_TV_COST, savedTvOpts,
                            "Hoàn trả Thỏi Vàng (Tẩy điểm Thiên Phú)");
                }
                Logger.logException(AscensionService.class, e, "respecTalents failed for player " + player.id);
                return fail(player, "Tẩy điểm thất bại do lỗi hệ thống.", null);
            } finally {
                closeQuietly(con);
            }
        }
    }

    // =========================================================================
    // Helpers: DB Lock, Stats, Badge #28 + RewardInboxDAO (13 args), Gson 2.8.2
    // =========================================================================

    private AscensionState loadOrInitForUpdate(Connection con, long playerId) throws Exception {
        final String ensureSql = "INSERT IGNORE INTO player_ascension "
                + "(player_id, rebirth_level, talent_points, talent_json, last_rebirth_at, last_respec_at) "
                + "VALUES (?, 0, 0, '{}', 0, 0)";
        try (PreparedStatement ps = con.prepareStatement(ensureSql)) {
            ps.setLong(1, playerId);
            ps.executeUpdate();
        }
        final String lockSql = "SELECT rebirth_level, talent_points, talent_json, last_rebirth_at, last_respec_at "
                + "FROM player_ascension WHERE player_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(lockSql)) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new AscensionState(
                            playerId,
                            rs.getInt("rebirth_level"),
                            rs.getInt("talent_points"),
                            parseTalentsJson(rs.getString("talent_json")),
                            rs.getLong("last_rebirth_at"),
                            rs.getLong("last_respec_at")
                    );
                }
            }
        }
        return new AscensionState(playerId, 0, 0, Collections.emptyMap(), 0L, 0L);
    }

    private void applyPostAscensionStats(Player player, TierSpec spec) {
        if (player == null || player.nPoint == null || spec == null) {
            return;
        }
        if (spec.keepPower) {
            // CS5 giữ nguyên 120 tỷ SM
            player.nPoint.power = Math.max(player.nPoint.power, REBIRTH_POWER_REQ);
        } else {
            player.nPoint.power = POST_REBIRTH_POWER;
            player.nPoint.tiemNang = POST_REBIRTH_POWER;
        }

        if (!spec.keepPower) {
            // Đặt lại chỉ số gốc cộng thưởng % Chuyển Sinh, kẹp an toàn 2_000_000_000L
            long mult = 100L + spec.baseCapBonusPct;
            player.nPoint.hpg = clampStatToInt((200L * mult) / 100L);
            player.nPoint.mpg = clampStatToInt((200L * mult) / 100L);
            player.nPoint.dameg = clampStatToInt((20L * mult) / 100L);
        }
        player.nPoint.defg = Math.max(0, Math.min(1000, player.nPoint.defg));
        player.nPoint.critg = Math.max(0, Math.min(100, Math.max(player.nPoint.critg, spec.critBonus)));
        player.nPoint.calPoint();
        player.nPoint.setFullHpMp();
    }

    private void grantCs5BadgeAndMilestoneReward(Player player) {
        if (player == null) {
            return;
        }
        // Trao trực tiếp Danh hiệu #28 (Siêu Việt CS5) nếu chưa sở hữu
        if (player.dataBadges != null) {
            boolean alreadyOwned = false;
            for (BadgesData bd : player.dataBadges) {
                if (bd != null && bd.idBadGes == BADGE_CS5_ID) {
                    alreadyOwned = true;
                    break;
                }
            }
            if (!alreadyOwned) {
                new BadgesData(player, BADGE_CS5_ID, BADGE_CS5_DAYS);
            }
        }
        // Ghi nhận quà mốc CS5 idempotent qua RewardInboxDAO (đúng 13 tham số)
        if (player.session != null && player.session.userId > 0) {
            String refKey = "asc_cs5:" + player.id;
            String optsJson = "[{\"id\":" + OPT_BOUND + ",\"param\":0},{\"id\":" + OPT_ASCENSION_TIER + ",\"param\":5}]";
            Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
            RewardInboxDAO.enqueueReward(
                    player.session.userId,
                    player.id <= Integer.MAX_VALUE ? Integer.valueOf((int) player.id) : null,
                    "EVENT",
                    refKey,
                    "Quà Mốc CS5 — Siêu Việt (#" + BADGE_CS5_ID + ")",
                    ITEM_CS5_MILESTONE_BOX,
                    1,
                    optsJson,
                    0L,
                    0,
                    0,
                    0,
                    expiresAt
            );
        }
    }

    private static boolean refundAscensionCost(Player player, TierSpec spec, int bossMatItemId,
            List<Item.ItemOption> savedBossMatOpts) {
        if (player == null || player.inventory == null || spec == null) {
            return true;
        }
        long nextGold = player.inventory.gold + spec.goldCost;
        player.inventory.gold = (nextGold < 0L || nextGold > Inventory.LIMIT_GOLD) ? Inventory.LIMIT_GOLD : nextGold;
        long nextGem = (long) player.inventory.gem + spec.gemCost;
        player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, nextGem));
        if (spec.bossMatCost > 0) {
            return refundItem(player, bossMatItemId, spec.bossMatCost, savedBossMatOpts);
        }
        return true;
    }

    private static List<Item.ItemOption> snapshotItemOptions(Item item) {
        List<Item.ItemOption> saved = new ArrayList<>();
        if (item != null && item.itemOptions != null) {
            for (Item.ItemOption opt : item.itemOptions) {
                if (opt != null && opt.optionTemplate != null) {
                    saved.add(new Item.ItemOption(opt.optionTemplate.id, opt.param));
                }
            }
        }
        return saved;
    }

    private static String toOptionsJson(List<Item.ItemOption> opts) {
        if (opts == null || opts.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Item.ItemOption opt : opts) {
            if (opt == null || opt.optionTemplate == null) {
                continue;
            }
            if (!first) {
                sb.append(",");
            }
            sb.append("[").append(opt.optionTemplate.id).append(",").append(opt.param).append("]");
            first = false;
        }
        sb.append("]");
        return first ? null : sb.toString();
    }

    private static boolean refundItem(Player player, int itemId, int quantity, List<Item.ItemOption> savedOpts) {
        if (player == null || quantity <= 0) {
            return true;
        }
        player_system.Template.ItemTemplate tpl = ItemService.gI().getTemplate(itemId);
        if (tpl == null) {
            return false;
        }
        Item item = new Item();
        item.template = tpl;
        item.quantity = quantity;
        item.createTime = System.currentTimeMillis();
        if (savedOpts != null && !savedOpts.isEmpty()) {
            item.itemOptions.addAll(savedOpts);
        }
        item.content = item.getContent();
        item.info = item.getInfo();
        return InventoryService.gI().addItemBag(player, item);
    }

    private static void enqueueRefundItemInbox(Player player, int itemId, int quantity,
            List<Item.ItemOption> savedOpts, String title) {
        if (player == null || quantity <= 0 || player.session == null || player.session.userId <= 0) {
            Logger.warning("[AscensionService] refund bag full and no valid session player="
                    + (player != null ? player.id : -1) + " item=" + itemId + " qty=" + quantity + "\n");
            return;
        }
        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
        String refKey = "ASC_REFUND:" + player.id + ":" + itemId + ":" + System.nanoTime();
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
        boolean ok = RewardInboxDAO.enqueueReward(
                player.session.userId, pid, "EVENT", refKey,
                title, itemId, quantity, toOptionsJson(savedOpts),
                0L, 0, 0, 0, expiresAt
        );
        if (!ok) {
            Logger.error("[AscensionService] CRITICAL: refund enqueue failed player="
                    + player.id + " item=" + itemId + " qty=" + quantity + "\n");
        } else {
            Logger.warning("[AscensionService] refund bag full -> queued inbox player="
                    + player.id + " item=" + itemId + " qty=" + quantity + "\n");
        }
    }

    private static Map<String, Integer> parseTalentsJson(String json) {
        Map<String, Integer> result = new HashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        try {
            // Gson 2.8.2 compatible: new JsonParser().parse(...)
            JsonElement parsed = new JsonParser().parse(json);
            if (parsed != null && parsed.isJsonObject()) {
                JsonObject obj = parsed.getAsJsonObject();
                for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                    TalentDef def = TALENT_DEFS.get(entry.getKey());
                    if (def != null && entry.getValue() != null && entry.getValue().isJsonPrimitive()) {
                        int rank = Math.max(0, Math.min(def.maxRank, entry.getValue().getAsInt()));
                        if (rank > 0) {
                            result.put(def.key, rank);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("AscensionService.parseTalentsJson warning: " + e.getMessage() + "\n");
        }
        return result;
    }

    private static String serializeTalentsJson(Map<String, Integer> talents) {
        JsonObject obj = new JsonObject();
        for (Map.Entry<String, Integer> entry : talents.entrySet()) {
            if (TALENT_DEFS.containsKey(entry.getKey()) && entry.getValue() != null && entry.getValue() > 0) {
                obj.addProperty(entry.getKey(), entry.getValue());
            }
        }
        String out = obj.toString();
        return out.length() <= 500 ? out : "{}";
    }

    private static int getRank(Map<String, Integer> talents, String key) {
        if (talents == null || key == null) {
            return 0;
        }
        Integer val = talents.get(key);
        return val == null ? 0 : Math.max(0, val);
    }

    private static int countBranchPoints(Map<String, Integer> talents, String branch) {
        int sum = 0;
        for (TalentDef def : TALENT_DEFS.values()) {
            if (def.branch.equals(branch) && !def.isTier4) {
                sum += getRank(talents, def.key);
            }
        }
        return sum;
    }

    private static boolean isRealPlayer(Player player) {
        return player != null && player.isPl() && !player.isBot && !player.isBoss && player.id > 0;
    }

    private static void safeRollback(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (Exception ignored) {
            }
        }
    }

    private static void closeQuietly(Connection con) {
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

    private static ActionResult fail(Player player, String msg, AscensionState state) {
        if (player != null && !player.isBot && msg != null) {
            Service.gI().sendThongBao(player, msg);
        }
        return new ActionResult(false, msg, state);
    }
}
