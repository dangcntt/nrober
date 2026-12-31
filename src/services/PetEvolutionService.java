package services;

import consts.ConstItem;
import consts.ConstPlayer;
import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import player.Pet;
import player.Player;
import server.DBConnecter;
import skill.Skill;
import utils.Logger;
import utils.Util;

/**
 * Dịch vụ Đệ Tử 2.0 (Tiến Hóa, Duyên Phận/Bond, Slot 7–8 & Thức Tỉnh Chiêu 5) — Sprint 8 (S2b).
 * Được bảo vệ bởi cờ {@link EventManager#FEATURE_PET_2_0}.
 *
 * <p>Hiệu chỉnh chính thức theo {@code S2b Calibrated Target} (Spec 02 §7):
 * <ul>
 *   <li><b>Tiến hóa 3 bậc:</b> {@code 40 / 100 / 200 TV (item 457)} + Gem + Hồn BT ({@code 934}).</li>
 *   <li><b>Hợp thể Porata cấp 4:</b> luôn dùng {@link ConstPlayer#HOP_THE_PORATA4} ({@code 11}),
 *       tuyệt đối KHÔNG dùng literal {@code 10} (là {@link ConstPlayer#HOP_THE_GOGETA}).</li>
 *   <li><b>Option an toàn &le; 255:</b> {@code 39} (Duyên phận), {@code 188/189/190} (giữ nguyên AS-IS
 *       cho chiêu đệ tử) — KHÔNG dùng {@code 256–259} do trần {@code writeByte}.</li>
 *   <li><b>Duyên phận (Bond Lv1–10):</b> giới hạn {@code 500 EXP/ngày} chống auto/macro.</li>
 *   <li><b>Thức tỉnh chiêu 5 (Lv1–5):</b> {@code -6%} cooldown & {@code +5%} ST/cấp; thất bại
 *       KHÔNG xóa/roll lại kỹ năng.</li>
 * </ul>
 * Bảng DB: {@code pet_evolution}.
 */
public class PetEvolutionService {

    private static volatile PetEvolutionService instance;

    public static PetEvolutionService gI() {
        PetEvolutionService local = instance;
        if (local == null) {
            synchronized (PetEvolutionService.class) {
                local = instance;
                if (local == null) {
                    local = new PetEvolutionService();
                    instance = local;
                }
            }
        }
        return local;
    }

    public static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public static final int MAX_EVO_TIER = 5;
    public static final int MAX_BOND_LEVEL = 10;
    public static final int DAILY_BOND_EXP_CAP = 500;
    public static final int MAX_AWAKE_LEVEL = 5;
    public static final int AWAKE_SKILL_INDEX = 4; // Chiêu thứ 5 (0-indexed)
    public static final int PASSIVE_AURA_SLOT_INDEX = 5; // Slot index 5 sẵn có (Zero-Rebuild)
    public static final int FULL_PET_BODY_SLOTS = 9; // Slot 0..8 (gồm 7-8)
    public static final long SAFE_INT_STAT_CAP = 2_000_000_000L;

    // Trang bị slot 7-8 của Đệ Tử 2.0 (draft_sprint8_rebirth_pet2.sql)
    public static final int ITEM_PET_NECKLACE_T1 = 1924;
    public static final int ITEM_PET_NECKLACE_T2 = 1925;
    public static final int ITEM_PET_NECKLACE_T3 = 1926;
    public static final int ITEM_PET_RELIC_T1 = 1927;
    public static final int ITEM_PET_RELIC_T2 = 1928;
    public static final int ITEM_PET_RELIC_T3 = 1929;
    public static final int ITEM_CHEST_PET_SUPPLY = 1923;

    // Option an toàn <= 255 (KHÔNG dùng 256-259!)
    public static final int OPT_BOUND = 30;
    public static final int OPT_PET_BOND = 39;           // [DRAFT] Duyên phận đệ tử +#%
    public static final int OPT_PET_KAME_DMG = 188;      // AS-IS: Đệ tử chưởng kamejoko +#% ST
    public static final int OPT_PET_ANTOMIC_DMG = 189;   // AS-IS: Đệ tử chưởng antomic +#% ST
    public static final int OPT_PET_MASENKO_DMG = 190;   // AS-IS: Đệ tử chưởng masenko +#% ST

    // Hồi sinh tự động Bond Lv10 (1 lần / 5 phút trong PvE)
    public static final long BOND_LV10_REVIVE_COOLDOWN_MS = 300_000L;

    // Mốc tiến hóa tinh gọn 5 bậc (thành công tuyệt đối, tự nâng cấp Chiêu 5 tương ứng bậc)
    private static final EvoTierSpec[] EVO_SPECS = new EvoTierSpec[]{
        new EvoTierSpec(1,  40_000_000_000L,  50, 1000,  60,  6,  0, 1),
        new EvoTierSpec(2,  60_000_000_000L, 100, 2000, 120, 12, 10, 2),
        new EvoTierSpec(3,  80_000_000_000L, 180, 3500, 220, 18, 15, 3),
        new EvoTierSpec(4, 100_000_000_000L, 300, 5500, 350, 25, 20, 4),
        new EvoTierSpec(5, 120_000_000_000L, 500, 8000, 500, 35, 25, 5)
    };

    // Ngưỡng tổng EXP Duyên phận cho từng cấp 1..10
    private static final int[] BOND_LEVEL_THRESHOLDS = new int[]{
        0, 200, 500, 900, 1400, 2000, 2700, 3500, 4400, 5500
    };

    // Chi phí & tỉ lệ thức tỉnh chiêu 5 (Lv1..Lv5)
    private static final int[] AWAKE_TV_COSTS = new int[]{5, 10, 15, 20, 25};
    private static final int[] AWAKE_HON_BT_COSTS = new int[]{20, 40, 60, 80, 100};
    private static final int[] AWAKE_SUCCESS_RATES = new int[]{100, 80, 60, 45, 30};

    private final ConcurrentHashMap<Long, Object> playerLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, PetEvolutionState> stateCache = new ConcurrentHashMap<>();
    private static final java.util.concurrent.ExecutorService BOND_ASYNC =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "pet2-bond-writer");
                t.setDaemon(true);
                return t;
            });

    private PetEvolutionService() {
    }

    public void evictCache(long playerId) {
        stateCache.remove(playerId);
    }

    public void addBondExpAsync(Player master, int rawAmount) {
        if (!isEnabled() || !isRealPlayer(master) || master.pet == null || rawAmount <= 0) {
            return;
        }
        PetEvolutionState cached = stateCache.get(master.id);
        if (cached != null && cached.dailyResetYmd == todayYmd() && cached.dailyBondExp >= DAILY_BOND_EXP_CAP) {
            return;
        }
        BOND_ASYNC.submit(() -> {
            try {
                addBondExp(master, rawAmount);
            } catch (Exception ignored) {
            }
        });
    }

    private Object lockForPlayer(long playerId) {
        return playerLocks.computeIfAbsent(playerId, k -> new Object());
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_PET_2_0;
    }

    // =========================================================================
    // Porata 4 Fusion Check — LUÔN dùng ConstPlayer.HOP_THE_PORATA4 (11)
    // =========================================================================

    public static boolean isPorata4Fusion(Player player) {
        return player != null
                && player.fusion != null
                && (player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA4
                    || player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5);
    }

    public static boolean isAnyPorataFusion(Player player) {
        return player != null
                && player.fusion != null
                && ConstPlayer.isPorataFusion(player.fusion.typeFusion);
    }

    // =========================================================================
    // DTOs
    // =========================================================================

    public static final class EvoTierSpec {
        public final int tier;
        public final long requiredPetPower;
        public final int tvCost;
        public final int gemCost;
        public final int honBtCost;
        public final int statBonusPct;
        public final int staminaDrainReducePct;
        public final int maxAwakeLevel;

        public EvoTierSpec(int tier, long requiredPetPower, int tvCost, int gemCost, int honBtCost,
                int statBonusPct, int staminaDrainReducePct, int maxAwakeLevel) {
            this.tier = tier;
            this.requiredPetPower = requiredPetPower;
            this.tvCost = tvCost;
            this.gemCost = gemCost;
            this.honBtCost = honBtCost;
            this.statBonusPct = statBonusPct;
            this.staminaDrainReducePct = staminaDrainReducePct;
            this.maxAwakeLevel = maxAwakeLevel;
        }
    }

    public static final class PetEvolutionState {
        public final long playerId;
        public final int evoTier;
        public final int bondExp;
        public final int bondLevel;
        public final int awakeSkillIdx;
        public final int awakeLevel;
        public final int dailyBondExp;
        public final int dailyResetYmd;

        public PetEvolutionState(long playerId, int evoTier, int bondExp, int bondLevel,
                int awakeSkillIdx, int awakeLevel, int dailyBondExp, int dailyResetYmd) {
            this.playerId = playerId;
            this.evoTier = Math.max(0, Math.min(MAX_EVO_TIER, evoTier));
            this.bondExp = Math.max(0, bondExp);
            this.bondLevel = Math.max(1, Math.min(MAX_BOND_LEVEL, bondLevel));
            this.awakeSkillIdx = awakeSkillIdx;
            this.awakeLevel = Math.max(0, Math.min(MAX_AWAKE_LEVEL, awakeLevel));
            this.dailyBondExp = Math.max(0, dailyBondExp);
            this.dailyResetYmd = dailyResetYmd;
        }
    }

    public static final class ActionResult {
        public final boolean success;
        public final String message;
        public final PetEvolutionState state;

        public ActionResult(boolean success, String message, PetEvolutionState state) {
            this.success = success;
            this.message = message;
            this.state = state;
        }
    }

    public static EvoTierSpec getEvoSpec(int tier) {
        if (tier < 1 || tier > MAX_EVO_TIER) {
            return null;
        }
        return EVO_SPECS[tier - 1];
    }

    public static int computeBondLevelFromExp(int totalBondExp) {
        int safeExp = Math.max(0, totalBondExp);
        int level = 1;
        for (int i = 1; i < BOND_LEVEL_THRESHOLDS.length; i++) {
            if (safeExp >= BOND_LEVEL_THRESHOLDS[i]) {
                level = i + 1;
            } else {
                break;
            }
        }
        return Math.min(MAX_BOND_LEVEL, level);
    }

    public static int todayYmd() {
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        return now.getYear() * 10000 + now.getMonthValue() * 100 + now.getDayOfMonth();
    }

    public static int clampStatToInt(long value) {
        return (int) Math.max(0L, Math.min(SAFE_INT_STAT_CAP, value));
    }

    /**
     * Tính chỉ số đệ tử/hợp thể an toàn với {@code long}, kẹp trần {@code 2_000_000_000L}.
     */
    public static int applyEvolutionAndBondBonus(long baseStat, PetEvolutionState state, boolean isFusion) {
        if (baseStat <= 0L) {
            return 0;
        }
        if (state == null) {
            return clampStatToInt(baseStat);
        }
        long bonusPct = 0L;
        EvoTierSpec spec = getEvoSpec(state.evoTier);
        if (spec != null) {
            bonusPct += spec.statBonusPct;
        }
        if (isFusion) {
            if (state.bondLevel >= 10) {
                bonusPct += 10L;
            } else if (state.bondLevel >= 5) {
                bonusPct += 5L;
            }
        }
        long scaled = (baseStat * (100L + bonusPct)) / 100L;
        return clampStatToInt(scaled);
    }

    public static int getStaminaDrainReducePct(PetEvolutionState state) {
        if (state == null) {
            return 0;
        }
        int reduce = 0;
        EvoTierSpec spec = getEvoSpec(state.evoTier);
        if (spec != null) {
            reduce += spec.staminaDrainReducePct;
        }
        if (state.bondLevel >= 3) {
            reduce += 10;
        }
        return Math.min(50, reduce);
    }

    public static int getEffectiveAwakeLevel(PetEvolutionState state) {
        if (state == null) {
            return 0;
        }
        return Math.min(MAX_AWAKE_LEVEL, Math.max(state.awakeLevel, state.evoTier));
    }

    public static int getSkill5CooldownReducePct(PetEvolutionState state) {
        return Math.min(30, getEffectiveAwakeLevel(state) * 6);
    }

    public static int getSkill5DamageBonusPct(PetEvolutionState state) {
        return Math.min(25, getEffectiveAwakeLevel(state) * 5);
    }

    public static boolean isMasterTlGoldShared(PetEvolutionState state) {
        return state != null && state.bondLevel >= 8;
    }

    public static boolean hasAutoRevivePerk(PetEvolutionState state) {
        return state != null && (state.evoTier >= MAX_EVO_TIER || state.bondLevel >= 10);
    }

    public static boolean isPassiveAuraSlotUnlocked(PetEvolutionState state) {
        return state != null && state.evoTier >= 1;
    }

    public static boolean isPetGearItem(int itemId) {
        return itemId >= ITEM_PET_NECKLACE_T1 && itemId <= ITEM_PET_RELIC_T3;
    }

    /**
     * Trả về option sát thương chiêu đệ tử an toàn (&le; 255, giữ nguyên 188/189/190 AS-IS).
     */
    public static int getSkillOptionIdForTemplate(int skillTemplateId) {
        switch (skillTemplateId) {
            case Skill.KAMEJOKO:
                return OPT_PET_KAME_DMG;
            case Skill.ANTOMIC:
                return OPT_PET_ANTOMIC_DMG;
            case Skill.MASENKO:
                return OPT_PET_MASENKO_DMG;
            default:
                return OPT_PET_BOND;
        }
    }

    // =========================================================================
    // Đọc DB
    // =========================================================================

    public PetEvolutionState getOrLoad(long playerId) {
        if (playerId <= 0) {
            return new PetEvolutionState(playerId, 0, 0, 1, AWAKE_SKILL_INDEX, 0, 0, todayYmd());
        }
        PetEvolutionState cached = stateCache.get(playerId);
        if (cached != null) {
            return cached;
        }
        final String sql = "SELECT evo_tier, bond_exp, bond_level, awake_skill_idx, awake_level, "
                + "daily_bond_exp, daily_reset_ymd FROM pet_evolution WHERE player_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PetEvolutionState loaded = new PetEvolutionState(
                            playerId,
                            rs.getInt("evo_tier"),
                            rs.getInt("bond_exp"),
                            rs.getInt("bond_level"),
                            rs.getInt("awake_skill_idx"),
                            rs.getInt("awake_level"),
                            rs.getInt("daily_bond_exp"),
                            rs.getInt("daily_reset_ymd")
                    );
                    stateCache.put(playerId, loaded);
                    return loaded;
                }
            }
        } catch (Exception e) {
            Logger.logException(PetEvolutionService.class, e, "getOrLoad failed for player " + playerId);
        }
        PetEvolutionState empty = new PetEvolutionState(playerId, 0, 0, 1, AWAKE_SKILL_INDEX, 0, 0, todayYmd());
        stateCache.put(playerId, empty);
        return empty;
    }

    // =========================================================================
    // Tiến hóa Đệ Tử (S2b: 40 / 100 / 200 TV)
    // =========================================================================

    public ActionResult evolvePet(Player master) {
        if (!isEnabled()) {
            return fail(master, "Tính năng Đệ Tử 2.0 hiện đang tạm đóng.", null);
        }
        if (!isRealPlayer(master) || master.inventory == null) {
            return new ActionResult(false, "Người chơi không hợp lệ.", null);
        }
        if (master.pet == null || master.pet.nPoint == null) {
            return fail(master, "Bạn cần có đệ tử để tiến hóa.", null);
        }

        synchronized (lockForPlayer(master.id)) {
            Connection con = null;
            boolean paid = false;
            EvoTierSpec paidSpec = null;
            List<Item.ItemOption> savedTvOpts = null;
            List<Item.ItemOption> savedHonOpts = null;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                PetEvolutionState current = loadOrInitForUpdate(con, master.id);
                if (current.evoTier >= MAX_EVO_TIER) {
                    safeRollback(con);
                    return fail(master, "Đệ tử đã đạt bậc tiến hóa tối đa.", current);
                }

                EvoTierSpec nextSpec = getEvoSpec(current.evoTier + 1);
                if (nextSpec == null) {
                    safeRollback(con);
                    return fail(master, "Bậc tiến hóa tiếp theo không hợp lệ.", current);
                }
                if (master.pet.nPoint.power < nextSpec.requiredPetPower) {
                    safeRollback(con);
                    return fail(master, "Đệ tử cần tối thiểu " + (nextSpec.requiredPetPower / 1_000_000_000L)
                            + " tỷ sức mạnh.", current);
                }

                // Kiểm tra chi phí: Thỏi Vàng + Ngọc Xanh + Hồn Bông Tai trong khóa master.inventory
                synchronized (master.inventory) {
                    Item tv = InventoryService.gI().findItemBag(master, ConstItem.THOI_VANG);
                    if (tv == null || tv.quantity < nextSpec.tvCost) {
                        safeRollback(con);
                        return fail(master, "Cần " + nextSpec.tvCost + " Thỏi Vàng để tiến hóa.", current);
                    }
                    if (master.inventory.gem < nextSpec.gemCost) {
                        safeRollback(con);
                        return fail(master, "Cần " + nextSpec.gemCost + " Ngọc Xanh để tiến hóa.", current);
                    }
                    Item honBt = InventoryService.gI().findItemBag(master, ConstItem.MANH_HON_BONG_TAI);
                    if (honBt == null || honBt.quantity < nextSpec.honBtCost) {
                        safeRollback(con);
                        return fail(master, "Cần " + nextSpec.honBtCost + " Hồn Bông Tai để tiến hóa.", current);
                    }

                    // Trừ tài nguyên
                    savedTvOpts = snapshotItemOptions(tv);
                    savedHonOpts = snapshotItemOptions(honBt);
                    InventoryService.gI().subQuantityItemsBag(master, tv, nextSpec.tvCost);
                    master.inventory.subGem(nextSpec.gemCost);
                    InventoryService.gI().subQuantityItemsBag(master, honBt, nextSpec.honBtCost);
                    paid = true;
                    paidSpec = nextSpec;
                }

                int nextAwake = Math.min(MAX_AWAKE_LEVEL, Math.max(current.awakeLevel, nextSpec.tier));

                // Cập nhật DB NGOÀI synchronized (master.inventory)
                final String updateSql = "UPDATE pet_evolution SET evo_tier = ?, awake_level = ? WHERE player_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, nextSpec.tier);
                    ps.setInt(2, nextAwake);
                    ps.setLong(3, master.id);
                    ps.executeUpdate();
                }

                con.commit();
                paid = false;

                // Mở khóa ô trang bị 7-8 cho cả pet cũ (typePet 0/1) từ Bậc 1
                ensurePetGearSlotsUnlocked(master.pet, nextSpec.tier);

                if (nextSpec.tier == 3) {
                    enqueueTier3MilestoneReward(master);
                }

                PetEvolutionState updated = new PetEvolutionState(
                        master.id, nextSpec.tier, current.bondExp, current.bondLevel,
                        current.awakeSkillIdx, nextAwake, current.dailyBondExp, current.dailyResetYmd);
                stateCache.put(master.id, updated);

                Service.gI().sendMoney(master);
                InventoryService.gI().sendItemBags(master);
                master.pet.nPoint.calPoint();
                master.nPoint.calPoint();
                Service.gI().point(master);

                String okMsg = "Tiến hóa Đệ Tử lên bậc " + nextSpec.tier
                        + " thành công. Tăng " + nextSpec.statBonusPct
                        + " phần trăm HP, KI, Sức đánh và tự nâng Chiêu 5 lên cấp " + nextAwake + ".";
                Service.gI().sendThongBao(master, okMsg);
                return new ActionResult(true, okMsg, updated);
            } catch (Exception e) {
                safeRollback(con);
                boolean needTvInbox = false;
                boolean needHonInbox = false;
                if (paid && paidSpec != null) {
                    synchronized (master.inventory) {
                        long nextGem = (long) master.inventory.gem + paidSpec.gemCost;
                        master.inventory.gem = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, nextGem));
                        needTvInbox = !refundItem(master, ConstItem.THOI_VANG, paidSpec.tvCost, savedTvOpts);
                        needHonInbox = !refundItem(master, ConstItem.MANH_HON_BONG_TAI, paidSpec.honBtCost, savedHonOpts);
                    }
                }
                if (needTvInbox && paidSpec != null) {
                    enqueueRefundItemInbox(master, ConstItem.THOI_VANG, paidSpec.tvCost, savedTvOpts,
                            "Hoàn trả Thỏi Vàng (Tiến hóa Đệ Tử)");
                }
                if (needHonInbox && paidSpec != null) {
                    enqueueRefundItemInbox(master, ConstItem.MANH_HON_BONG_TAI, paidSpec.honBtCost, savedHonOpts,
                            "Hoàn trả Hồn Bông Tai (Tiến hóa Đệ Tử)");
                }
                Logger.logException(PetEvolutionService.class, e, "evolvePet failed for player " + master.id);
                return fail(master, "Tiến hóa thất bại do lỗi hệ thống.", null);
            } finally {
                closeQuietly(con);
            }
        }
    }

    // =========================================================================
    // Duyên phận / Bond (Lv1..10, giới hạn 500 EXP/ngày)
    // =========================================================================

    public ActionResult addBondExp(Player master, int rawAmount) {
        if (!isEnabled() || !isRealPlayer(master) || master.pet == null || rawAmount <= 0) {
            return new ActionResult(false, "Không thể cộng điểm Duyên phận lúc này.", null);
        }

        synchronized (lockForPlayer(master.id)) {
            Connection con = null;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                PetEvolutionState current = loadOrInitForUpdate(con, master.id);
                int today = todayYmd();
                int usedToday = (current.dailyResetYmd == today) ? current.dailyBondExp : 0;
                int remainingCap = Math.max(0, DAILY_BOND_EXP_CAP - usedToday);
                if (remainingCap <= 0) {
                    safeRollback(con);
                    return new ActionResult(false, "Đã đạt giới hạn 500 EXP Duyên phận hôm nay.", current);
                }

                int gained = Math.min(rawAmount, remainingCap);
                int nextDaily = usedToday + gained;
                int nextExp = (int) Math.min(Integer.MAX_VALUE, (long) current.bondExp + gained);
                int nextLevel = computeBondLevelFromExp(nextExp);

                final String updateSql = "UPDATE pet_evolution "
                        + "SET bond_exp = ?, bond_level = ?, daily_bond_exp = ?, daily_reset_ymd = ? "
                        + "WHERE player_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, nextExp);
                    ps.setInt(2, nextLevel);
                    ps.setInt(3, nextDaily);
                    ps.setInt(4, today);
                    ps.setLong(5, master.id);
                    ps.executeUpdate();
                }

                con.commit();
                PetEvolutionState updated = new PetEvolutionState(
                        master.id, current.evoTier, nextExp, nextLevel,
                        current.awakeSkillIdx, current.awakeLevel, nextDaily, today);
                if (nextLevel > current.bondLevel) {
                    Service.gI().sendThongBao(master, "Duyên phận Đệ Tử tăng lên cấp " + nextLevel + "!");
                }
                stateCache.put(master.id, updated);
                return new ActionResult(true, "+" + gained + " EXP Duyên phận.", updated);
            } catch (Exception e) {
                safeRollback(con);
                Logger.logException(PetEvolutionService.class, e, "addBondExp failed for player " + master.id);
                return new ActionResult(false, "Lỗi cập nhật Duyên phận.", null);
            } finally {
                closeQuietly(con);
            }
        }
    }

    // =========================================================================
    // Thức tỉnh chiêu 5 (Lv1..5; thất bại KHÔNG xóa/roll lại kỹ năng!)
    // =========================================================================

    public ActionResult awakenSkill5(Player master) {
        if (!isEnabled()) {
            return fail(master, "Tính năng Đệ Tử 2.0 hiện đang tạm đóng.", null);
        }
        if (!isRealPlayer(master) || master.inventory == null) {
            return new ActionResult(false, "Người chơi không hợp lệ.", null);
        }
        if (master.pet == null || master.pet.playerSkill == null || master.pet.playerSkill.skills == null) {
            return fail(master, "Bạn cần có đệ tử đã mở chiêu thứ 5.", null);
        }
        if (master.pet.playerSkill.skills.size() <= AWAKE_SKILL_INDEX) {
            return fail(master, "Đệ tử chưa mở ô kỹ năng thứ 5.", null);
        }
        Skill skill5 = master.pet.playerSkill.skills.get(AWAKE_SKILL_INDEX);
        if (skill5 == null || skill5.skillId == -1 || !isAwakeableSkill5(skill5)) {
            return fail(master, "Chiêu 5 phải là Super Kame, Ma Phong Ba hoặc Liên Hoàn Chưởng.", null);
        }

        synchronized (lockForPlayer(master.id)) {
            Connection con = null;
            int paidTv = 0;
            int paidHonBt = 0;
            List<Item.ItemOption> savedAwakeTvOpts = null;
            List<Item.ItemOption> savedAwakeHonOpts = null;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                PetEvolutionState current = loadOrInitForUpdate(con, master.id);
                if (current.evoTier < 1) {
                    safeRollback(con);
                    return fail(master, "Cần tiến hóa Đệ Tử tối thiểu bậc 1 để thức tỉnh chiêu 5.", current);
                }
                EvoTierSpec spec = getEvoSpec(current.evoTier);
                int maxAllowed = spec != null ? spec.maxAwakeLevel : 0;
                if (current.awakeLevel >= MAX_AWAKE_LEVEL) {
                    safeRollback(con);
                    return fail(master, "Chiêu 5 đã thức tỉnh tối đa.", current);
                }
                if (current.awakeLevel >= maxAllowed) {
                    safeRollback(con);
                    return fail(master, "Hãy tiến hóa Đệ Tử lên bậc cao hơn để tăng thêm cấp thức tỉnh.", current);
                }

                int stepIdx = current.awakeLevel; // 0..4
                int tvCost = AWAKE_TV_COSTS[stepIdx];
                int honBtCost = AWAKE_HON_BT_COSTS[stepIdx];
                int rate = AWAKE_SUCCESS_RATES[stepIdx];

                boolean success;
                int nextAwakeLevel;
                synchronized (master.inventory) {
                    Item tv = InventoryService.gI().findItemBag(master, ConstItem.THOI_VANG);
                    if (tv == null || tv.quantity < tvCost) {
                        safeRollback(con);
                        return fail(master, "Cần " + tvCost + " Thỏi Vàng để thức tỉnh chiêu 5.", current);
                    }
                    Item honBt = InventoryService.gI().findItemBag(master, ConstItem.MANH_HON_BONG_TAI);
                    if (honBt == null || honBt.quantity < honBtCost) {
                        safeRollback(con);
                        return fail(master, "Cần " + honBtCost + " Hồn Bông Tai để thức tỉnh chiêu 5.", current);
                    }

                    // Trừ phí nâng cấp
                    savedAwakeTvOpts = snapshotItemOptions(tv);
                    savedAwakeHonOpts = snapshotItemOptions(honBt);
                    InventoryService.gI().subQuantityItemsBag(master, tv, tvCost);
                    InventoryService.gI().subQuantityItemsBag(master, honBt, honBtCost);
                    paidTv = tvCost;
                    paidHonBt = honBtCost;
                }

                // Roll & cập nhật DB NGOÀI synchronized (master.inventory)
                success = Util.isTrue(rate, 100);
                nextAwakeLevel = success ? current.awakeLevel + 1 : current.awakeLevel;
                // QUAN TRỌNG: Thất bại giữ nguyên 100% kỹ năng & cấp thức tỉnh hiện tại!

                if (success) {
                    final String updateSql = "UPDATE pet_evolution "
                            + "SET awake_skill_idx = ?, awake_level = ? WHERE player_id = ?";
                    try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                        ps.setInt(1, AWAKE_SKILL_INDEX);
                        ps.setInt(2, nextAwakeLevel);
                        ps.setLong(3, master.id);
                        ps.executeUpdate();
                    }
                }

                con.commit();
                paidTv = 0;
                paidHonBt = 0;
                InventoryService.gI().sendItemBags(master);

                PetEvolutionState updated = new PetEvolutionState(
                        master.id, current.evoTier, current.bondExp, current.bondLevel,
                        AWAKE_SKILL_INDEX, nextAwakeLevel, current.dailyBondExp, current.dailyResetYmd);
                if (success) {
                    String msg = "Thức tỉnh chiêu 5 thành công lên Lv" + nextAwakeLevel
                            + "! (-" + (nextAwakeLevel * 6) + "% hồi chiêu, +" + (nextAwakeLevel * 5) + "% ST)";
                    Service.gI().sendThongBao(master, msg);
                    stateCache.put(master.id, updated);
                    return new ActionResult(true, msg, updated);
                }
                String failMsg = "Thức tỉnh thất bại (tỉ lệ " + rate + "%), kỹ năng chiêu 5 được bảo toàn nguyên vẹn.";
                Service.gI().sendThongBao(master, failMsg);
                return new ActionResult(false, failMsg, updated);
            } catch (Exception e) {
                safeRollback(con);
                boolean needTvInbox = false;
                boolean needHonInbox = false;
                if (paidTv > 0 || paidHonBt > 0) {
                    synchronized (master.inventory) {
                        if (paidTv > 0) {
                            needTvInbox = !refundItem(master, ConstItem.THOI_VANG, paidTv, savedAwakeTvOpts);
                        }
                        if (paidHonBt > 0) {
                            needHonInbox = !refundItem(master, ConstItem.MANH_HON_BONG_TAI, paidHonBt, savedAwakeHonOpts);
                        }
                    }
                }
                if (needTvInbox) {
                    enqueueRefundItemInbox(master, ConstItem.THOI_VANG, paidTv, savedAwakeTvOpts,
                            "Hoàn trả Thỏi Vàng (Thức tỉnh chiêu 5)");
                }
                if (needHonInbox) {
                    enqueueRefundItemInbox(master, ConstItem.MANH_HON_BONG_TAI, paidHonBt, savedAwakeHonOpts,
                            "Hoàn trả Hồn Bông Tai (Thức tỉnh chiêu 5)");
                }
                Logger.logException(PetEvolutionService.class, e, "awakenSkill5 failed for player " + master.id);
                return fail(master, "Lỗi thức tỉnh chiêu 5.", null);
            } finally {
                closeQuietly(con);
            }
        }
    }

    /**
     * Đảm bảo đệ tử có đủ 9 ô trang bị (0..8) khi đạt tối thiểu Tier 1.
     */
    public void ensurePetGearSlotsUnlocked(Pet pet, int evoTier) {
        if (pet == null || evoTier < 1 || pet.inventory == null || pet.inventory.itemsBody == null) {
            return;
        }
        while (pet.inventory.itemsBody.size() < FULL_PET_BODY_SLOTS) {
            pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static boolean isAwakeableSkill5(Skill skill) {
        if (skill == null || skill.template == null) {
            return false;
        }
        int id = skill.template.id;
        return id == Skill.SUPER_KAME || id == Skill.LIEN_HOAN_CHUONG || id == Skill.MA_PHONG_BA;
    }

    private PetEvolutionState loadOrInitForUpdate(Connection con, long playerId) throws Exception {
        int today = todayYmd();
        final String ensureSql = "INSERT IGNORE INTO pet_evolution "
                + "(player_id, evo_tier, bond_exp, bond_level, awake_skill_idx, awake_level, "
                + "daily_bond_exp, daily_reset_ymd) VALUES (?, 0, 0, 1, ?, 0, 0, ?)";
        try (PreparedStatement ps = con.prepareStatement(ensureSql)) {
            ps.setLong(1, playerId);
            ps.setInt(2, AWAKE_SKILL_INDEX);
            ps.setInt(3, today);
            ps.executeUpdate();
        }
        final String lockSql = "SELECT evo_tier, bond_exp, bond_level, awake_skill_idx, awake_level, "
                + "daily_bond_exp, daily_reset_ymd FROM pet_evolution WHERE player_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(lockSql)) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new PetEvolutionState(
                            playerId,
                            rs.getInt("evo_tier"),
                            rs.getInt("bond_exp"),
                            rs.getInt("bond_level"),
                            rs.getInt("awake_skill_idx"),
                            rs.getInt("awake_level"),
                            rs.getInt("daily_bond_exp"),
                            rs.getInt("daily_reset_ymd")
                    );
                }
            }
        }
        return new PetEvolutionState(playerId, 0, 0, 1, AWAKE_SKILL_INDEX, 0, 0, today);
    }

    private void enqueueTier3MilestoneReward(Player master) {
        if (master == null || master.session == null || master.session.userId <= 0) {
            return;
        }
        String refKey = "pet_evo_t3:" + master.id;
        String optsJson = "[{\"id\":" + OPT_BOUND + ",\"param\":0},{\"id\":" + OPT_PET_BOND + ",\"param\":10}]";
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
        RewardInboxDAO.enqueueReward(
                master.session.userId,
                master.id <= Integer.MAX_VALUE ? Integer.valueOf((int) master.id) : null,
                "EVENT",
                refKey,
                "Quà mốc Tiến Hóa Đệ Tử bậc 3",
                ITEM_CHEST_PET_SUPPLY,
                1,
                optsJson,
                0L,
                0,
                0,
                0,
                expiresAt
        );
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
            Logger.warning("[PetEvolutionService] refund bag full and no valid session player="
                    + (player != null ? player.id : -1) + " item=" + itemId + " qty=" + quantity + "\n");
            return;
        }
        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
        String refKey = "PET_REFUND:" + player.id + ":" + itemId + ":" + System.nanoTime();
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
        boolean ok = RewardInboxDAO.enqueueReward(
                player.session.userId, pid, "EVENT", refKey,
                title, itemId, quantity, toOptionsJson(savedOpts),
                0L, 0, 0, 0, expiresAt
        );
        if (!ok) {
            Logger.error("[PetEvolutionService] CRITICAL: refund enqueue failed player="
                    + player.id + " item=" + itemId + " qty=" + quantity + "\n");
        } else {
            Logger.warning("[PetEvolutionService] refund bag full -> queued inbox player="
                    + player.id + " item=" + itemId + " qty=" + quantity + "\n");
        }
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

    private static ActionResult fail(Player player, String msg, PetEvolutionState state) {
        if (player != null && !player.isBot && msg != null) {
            Service.gI().sendThongBao(player, msg);
        }
        return new ActionResult(false, msg, state);
    }
}
