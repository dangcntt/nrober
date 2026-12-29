package services;

import combine.CombineService;
import combine.CombineSystem;
import event.EventManager;
import item.Item;
import item.Item.ItemOption;
import player.Player;
import server.DBConnecter;
import utils.Logger;
import utils.Util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Dich vu Crafting UX 2.0 (FEATURE_CRAFTING_2_0).
 * - Tran cung protocol: item_option_template ID BAT BUOC trong khoang 0..255 (writeByte Zero-Rebuild!).
 * - Batch Pha Le Hoa (<= 100 lan, auto-stop, 1 nguon ty le CombineSystem.getRatioPhaLeHoa, 0 fake ratio).
 * - Cau hinh S2b calibrated +7..+10 kem Pity state (crafting_pity_state) & receipt log (crafting_receipt_log).
 * - Khoa dong thong minh cho BT4 (1932 chi tieu khi thanh cong, bao toan opt 30, chon dong theo trong so).
 * - Zero JDBC trong vong lap batch; ghi bien lai bat dong bo tren daemon thread.
 */
public final class CraftingBatchService {

    private static final CraftingBatchService INSTANCE = new CraftingBatchService();

    public static CraftingBatchService gI() {
        return INSTANCE;
    }

    // HARD PROTOCOL CEILING (writeByte in Service/Trade/ShopService/ConsignShopService)
    public static final int MIN_OPTION_TEMPLATE_ID = 0;
    public static final int MAX_OPTION_TEMPLATE_ID = 254;

    public static final int MAX_BATCH_ROLLS = 100;
    public static final long COOLDOWN_MS = 500L;

    public static final int OPT_SAO_PHA_LE = 107;
    public static final int OPT_KHONG_GIAO_DICH = 30;
    public static final int OPT_BT4_LEVEL = 72;

    public static final int ITEM_DA_BAO_VE = 987;
    public static final int ITEM_THOI_VANG = 457;
    public static final int ITEM_DA_NANG_CAP_10 = 1960;
    public static final int ITEM_KHOA_CHI_SO_BT4 = 1932;

    // BT4 reroll option pool (all <= 254!)
    private static final int[] BT4_OPTION_POOL = {77, 80, 81, 103, 50, 94, 5, 14};

    // Weighted priority for smart BT4 option locking (doc 18_ Section 3.3)
    private static final Map<Integer, Double> OPTION_PRIORITY;
    static {
        Map<Integer, Double> m = new HashMap<>();
        m.put(50, 1.5);   // SD %
        m.put(5, 1.5);    // ST chi mang %
        m.put(14, 1.4);   // Chi mang %
        m.put(77, 1.2);   // HP %
        m.put(103, 1.2);  // KI %
        m.put(94, 1.0);   // Giap %
        m.put(80, 0.6);   // Hoi HP
        m.put(81, 0.6);   // Hoi KI
        OPTION_PRIORITY = Collections.unmodifiableMap(m);
    }

    // Per-player re-entrancy lock (avoids double-click/replay races)
    private final ConcurrentHashMap<Long, AtomicBoolean> activeLocks = new ConcurrentHashMap<>();
    // Per-player pity lock (prevents concurrent rollUpgradeWithPity sharing pity guarantee)
    private final ConcurrentHashMap<Long, Object> pityLocks = new ConcurrentHashMap<>();

    // Daemon async writer for crafting receipts (zero game-thread blocking)
    private final ExecutorService receiptWriter = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "crafting-receipt-writer");
        t.setDaemon(true);
        return t;
    });

    private CraftingBatchService() {
    }

    public static final class BatchResult {
        public final boolean ok;
        public final int attempts;
        public final int startStar;
        public final int endStar;
        public final long goldSpent;
        public final int gemSpent;
        public final String message;

        public BatchResult(boolean ok, int attempts, int startStar, int endStar,
                long goldSpent, int gemSpent, String message) {
            this.ok = ok;
            this.attempts = attempts;
            this.startStar = startStar;
            this.endStar = endStar;
            this.goldSpent = goldSpent;
            this.gemSpent = gemSpent;
            this.message = message;
        }
    }

    public static final class UpgradeSpec {
        public final int fromLevel;
        public final int stoneItemId;
        public final int stoneCount;
        public final int protectStoneCount;
        public final boolean protectMandatory;
        public final int tvCost;
        public final long goldCost;
        public final float realRatioPct;
        public final int hardPity;

        public UpgradeSpec(int fromLevel, int stoneItemId, int stoneCount,
                int protectStoneCount, boolean protectMandatory, int tvCost,
                long goldCost, float realRatioPct, int hardPity) {
            this.fromLevel = fromLevel;
            this.stoneItemId = stoneItemId;
            this.stoneCount = stoneCount;
            this.protectStoneCount = protectStoneCount;
            this.protectMandatory = protectMandatory;
            this.tvCost = tvCost;
            this.goldCost = goldCost;
            this.realRatioPct = realRatioPct;
            this.hardPity = hardPity;
        }
    }

    // =========================================================================
    // HARD 0..255 PROTOCOL GUARD
    // =========================================================================

    public static boolean isValidOptionId(int optId) {
        return optId >= MIN_OPTION_TEMPLATE_ID && optId <= MAX_OPTION_TEMPLATE_ID;
    }

    public static ItemOption safeCreateOption(int optId, int param) {
        if (!isValidOptionId(optId)) {
            Logger.warning("[CraftingBatchService] Rejected optionId outside 0..255 ceiling: " + optId + "\n");
            return null;
        }
        return new ItemOption(optId, param);
    }

    /**
     * Overflow-safe +10% stat calculation (fixes TD-13 integer overflow).
     */
    public static int calcUpgradedOptionParam(int currentParam) {
        if (currentParam <= 0) {
            return 1;
        }
        long delta = Math.max(1L, (long) currentParam * 10L / 100L);
        return (int) Math.min(Integer.MAX_VALUE, (long) currentParam + delta);
    }

    /**
     * Exact empty-bag-slot calculation (doc 18_ Section 4.2).
     * A slot is freed ONLY if an input stack is completely consumed to 0.
     */
    public static int calcRequiredEmptySlots(List<Item> inputs, int[] consumeQtys, int outputCount) {
        int freed = 0;
        if (inputs != null && consumeQtys != null) {
            int n = Math.min(inputs.size(), consumeQtys.length);
            for (int i = 0; i < n; i++) {
                Item it = inputs.get(i);
                if (it != null && it.isNotNullItem() && consumeQtys[i] > 0 && it.quantity <= consumeQtys[i]) {
                    freed++;
                }
            }
        }
        return Math.max(0, outputCount - freed);
    }

    // =========================================================================
    // BATCH PHA LE HOA (SINGLE SOURCE OF TRUTH, ZERO FAKE RATIO)
    // =========================================================================

    public BatchResult batchPhaLeHoa(Player player, Item targetItem, int requestedRolls, int requestedTargetStar) {
        if (!EventManager.FEATURE_CRAFTING_2_0) {
            return new BatchResult(false, 0, 0, 0, 0L, 0, "Tính năng Crafting 2.0 hiện chưa mở.");
        }
        if (player == null || !player.isPl() || player.isBot || player.inventory == null || player.combineNew == null) {
            return new BatchResult(false, 0, 0, 0, 0L, 0, "Nhân vật không hợp lệ.");
        }
        if (targetItem == null || !targetItem.isNotNullItem()) {
            return new BatchResult(false, 0, 0, 0, 0L, 0, "Vật phẩm không hợp lệ.");
        }
        if (!tryAcquireLock(player)) {
            return new BatchResult(false, 0, 0, 0, 0L, 0, "Thao tác quá nhanh, vui lòng chờ 0.5 giây.");
        }

        try {
            if (!isItemInPlayerBag(player, targetItem)) {
                return new BatchResult(false, 0, 0, 0, 0L, 0, "Vật phẩm không còn trong hành trang.");
            }

            int maxRolls = Math.max(1, Math.min(MAX_BATCH_ROLLS, requestedRolls));
            int startStar = getStarCount(targetItem);
            int maxStarCap = CombineService.MAX_STAR_ITEM;
            int targetStar = requestedTargetStar > startStar
                    ? Math.min(requestedTargetStar, maxStarCap)
                    : Math.min(startStar + 1, maxStarCap);

            if (startStar >= maxStarCap) {
                return new BatchResult(false, 0, startStar, startStar, 0L, 0,
                        "Trang bị đã đạt tối đa " + maxStarCap + " sao pha lê.");
            }

            int curStar = startStar;
            int attempts = 0;
            long goldSpent = 0L;
            int gemSpent = 0;
            String stopReason = "Đã đạt giới hạn " + maxRolls + " lần thử";

            // Pure CPU loop — ZERO Thread.sleep, ZERO JDBC inside loop
            synchronized (player.inventory) {
                for (int i = 0; i < maxRolls; i++) {
                    if (curStar >= targetStar) {
                        stopReason = "Đã đạt mục tiêu " + curStar + " sao";
                        break;
                    }
                    if (!isItemInPlayerBag(player, targetItem)) {
                        stopReason = "Vật phẩm không còn trong hành trang";
                        break;
                    }

                    long goldCost = CombineSystem.getGoldPhaLeHoa(curStar);
                    int gemCost = CombineSystem.getGemPhaLeHoa(curStar);
                    if (goldCost < 0L || gemCost < 0) {
                        stopReason = "Cấu hình chi phí pha lê hóa không hợp lệ";
                        break;
                    }
                    if (goldCost == 0L && gemCost == 0) {
                        stopReason = "Đã đạt mốc sao tối đa hỗ trợ";
                        break;
                    }
                    if (player.inventory.gold < goldCost || player.inventory.getGem() < gemCost) {
                        stopReason = "Không đủ vàng hoặc ngọc";
                        break;
                    }

                    // Deduct safely with long guard (avoids Inventory.subGold(int) overflow)
                    player.inventory.gold -= goldCost;
                    if (gemCost > 0) {
                        player.inventory.subGem(gemCost);
                    }
                    goldSpent += goldCost;
                    gemSpent += gemCost;
                    attempts++;

                    // Single source of truth real ratio (ZERO getFakeRatio!)
                    // NOTE: Uses CombineSystem.getRatioPhaLeHoa (50/20/10/5/2/1/1.5% for star 0..6);
                    // classic PhaLeHoaTrangBi.getRatio uses 50/20/10/5/1/0.7/0.5% (outside this patch scope).
                    float realRatio = CombineSystem.getRatioPhaLeHoa(curStar);
                    if (Util.isTrue(realRatio, 100L)) {
                        curStar++;
                        setStarCount(targetItem, curStar);
                        if (curStar >= targetStar) {
                            stopReason = "Thành công đạt " + curStar + " sao!";
                            break;
                        }
                    }
                }
            }

            // Single packet batch refresh
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendMoney(player);

            String summary = "Đã thử " + attempts + "/" + maxRolls + " lần | Tiêu: "
                    + goldSpent + " vàng, " + gemSpent + " ngọc | Sao: "
                    + startStar + " -> " + curStar + " (" + stopReason + ")";
            Service.gI().sendThongBao(player, summary);

            String idem = player.id + ":501:" + System.currentTimeMillis();
            String status = curStar > startStar ? "SUCCESS" : "FAIL";
            enqueueReceiptAsync(idem, player.id, 501, attempts, goldSpent, gemSpent, 0,
                    "{\"item_id\":" + (targetItem.template != null ? targetItem.template.id : -1)
                            + ",\"start_star\":" + startStar + "}",
                    "{\"end_star\":" + curStar + "}", status);

            return new BatchResult(curStar > startStar, attempts, startStar, curStar,
                    goldSpent, gemSpent, summary);
        } finally {
            releaseLock(player);
        }
    }

    // =========================================================================
    // S2B CALIBRATED +7..+10 UPGRADE & PITY
    // =========================================================================

    public static UpgradeSpec getCalibratedUpgradeSpec(int fromLevel) {
        switch (fromLevel) {
            case 6:
                return new UpgradeSpec(6, -1, 50, 1, false, 0, 100_000_000L, 3.0f, 45);
            case 7:
                return new UpgradeSpec(7, -1, 70, 1, false, 0, 200_000_000L, 2.0f, 65);
            case 8:
                return new UpgradeSpec(8, -1, 100, 1, true, 0, 350_000_000L, 1.5f, 90);
            case 9:
                return new UpgradeSpec(9, ITEM_DA_NANG_CAP_10, 5, 2, true, 1, 500_000_000L, 1.0f, 120);
            default:
                return null;
        }
    }

    /**
     * Roll upgrade +7..+10 with persistent pity counter in crafting_pity_state.
     * Guarantees success when miss_count + 1 >= spec.hardPity.
     */
    public boolean rollUpgradeWithPity(Player player, int fromLevel) {
        if (!EventManager.FEATURE_CRAFTING_2_0 || player == null) {
            return false;
        }
        UpgradeSpec spec = getCalibratedUpgradeSpec(fromLevel);
        if (spec == null) {
            return false;
        }
        String systemKey = "UPG_" + (fromLevel + 1);
        Object lock = pityLocks.computeIfAbsent(player.id, k -> new Object());
        synchronized (lock) {
            int missCount = readPityMissCount(player.id, systemKey);
            boolean guaranteed = (missCount + 1) >= spec.hardPity;
            boolean success = guaranteed || Util.isTrue(spec.realRatioPct, 100L);
            updatePityState(player.id, systemKey, success);
            return success;
        }
    }

    // =========================================================================
    // BT4 SMART OPTION LOCK & REROLL PROTECTION (1932 ONLY ON SUCCESS)
    // =========================================================================

    /**
     * Selects the option to lock on BT4: prefers explicit player choice if valid,
     * otherwise chooses the highest weighted-priority option (never raw param!).
     */
    public static ItemOption selectSmartLockOption(Item bongTai, int chosenOptionId) {
        if (bongTai == null || bongTai.itemOptions == null) {
            return null;
        }
        ItemOption best = null;
        double bestScore = -1.0;
        for (ItemOption op : bongTai.itemOptions) {
            if (op == null || op.optionTemplate == null) {
                continue;
            }
            int optId = op.optionTemplate.id;
            if (!isValidOptionId(optId) || optId == OPT_BT4_LEVEL || optId == OPT_KHONG_GIAO_DICH) {
                continue;
            }
            if (chosenOptionId >= 0 && optId == chosenOptionId) {
                return safeCreateOption(optId, op.param);
            }
            double weight = OPTION_PRIORITY.containsKey(optId) ? OPTION_PRIORITY.get(optId) : 0.8;
            double score = weight * Math.max(1, op.param);
            if (score > bestScore) {
                bestScore = score;
                best = op;
            }
        }
        return best != null ? safeCreateOption(best.optionTemplate.id, best.param) : null;
    }

    /**
     * Applies a BT4 reroll result safely:
     * - Preserves opt 30 (bound) across clear()
     * - Samples without replacement (zero duplicate optionIds)
     * - Enforces 0..255 option ceiling
     * Returns true if roll succeeded (caller consumes 1932 lock item ONLY when true!).
     */
    public static boolean applyBt4Reroll(Item bongTai, int chosenLockOptionId, boolean useLockItem,
            int successRatioPct) {
        if (bongTai == null || bongTai.itemOptions == null) {
            return false;
        }
        boolean success = Util.isTrue((float) Math.max(1, Math.min(100, successRatioPct)), 100L);
        if (!success) {
            // Do NOT clear options and caller does NOT consume 1932 on fail!
            return false;
        }

        boolean hadOpt30 = bongTai.getOptionById(OPT_KHONG_GIAO_DICH) != null;
        int existingStatLines = 0;
        for (ItemOption op : bongTai.itemOptions) {
            if (op == null || op.optionTemplate == null) {
                continue;
            }
            int optId = op.optionTemplate.id;
            if (optId != OPT_BT4_LEVEL && optId != OPT_KHONG_GIAO_DICH) {
                existingStatLines++;
            }
        }
        ItemOption locked = useLockItem ? selectSmartLockOption(bongTai, chosenLockOptionId) : null;

        bongTai.itemOptions.clear();
        ItemOption lvlOpt = safeCreateOption(OPT_BT4_LEVEL, 4);
        if (lvlOpt != null) {
            bongTai.itemOptions.add(lvlOpt);
        }

        List<Integer> pool = new ArrayList<>();
        for (int id : BT4_OPTION_POOL) {
            if (isValidOptionId(id) && (locked == null || locked.optionTemplate.id != id)) {
                pool.add(id);
            }
        }

        int targetCount = Util.isTrue(30L, 100L) ? 3 : 2;
        if (useLockItem && existingStatLines >= 3) {
            // Never downgrade 3 lines -> 2 lines when using Khóa Chỉ Số BT4 (#1932)
            targetCount = 3;
        }
        if (locked != null) {
            bongTai.itemOptions.add(locked);
            targetCount = Math.max(0, targetCount - 1);
        }
        for (int i = 0; i < targetCount && !pool.isEmpty(); i++) {
            int pickIdx = Util.nextInt(pool.size());
            int optId = pool.remove(pickIdx);
            int val = Util.nextInt(8, 18);
            ItemOption rolled = safeCreateOption(optId, val);
            if (rolled != null) {
                bongTai.itemOptions.add(rolled);
            }
        }
        if (hadOpt30) {
            ItemOption bound = safeCreateOption(OPT_KHONG_GIAO_DICH, 0);
            if (bound != null) {
                bongTai.itemOptions.add(bound);
            }
        }
        return true;
    }

    /**
     * Applies a BT5 reroll result safely:
     * - Sets level option [72, 5] and preserves opt 30 (bound) across clear()
     * - Rolls 3 lines (40% chance for 4 lines, never downgrades existing count)
     * - Boosted stat ranges (+1 tier above BT4)
     * - When useLockItem (#1935) is true, preserves TOP 2 highest-priority existing stat lines
     * Returns true ONLY if roll succeeded (caller consumes #1935 only on true).
     */
    public static boolean applyBt5Reroll(Item bongTai, boolean useLockItem, int successRatioPct) {
        if (bongTai == null || bongTai.itemOptions == null) {
            return false;
        }
        boolean success = Util.isTrue((float) Math.max(1, Math.min(100, successRatioPct)), 100L);
        if (!success) {
            return false;
        }

        boolean hadOpt30 = bongTai.getOptionById(OPT_KHONG_GIAO_DICH) != null;
        List<ItemOption> candidates = new ArrayList<>();
        for (ItemOption op : bongTai.itemOptions) {
            if (op == null || op.optionTemplate == null) {
                continue;
            }
            int optId = op.optionTemplate.id;
            if (!isValidOptionId(optId) || optId == OPT_BT4_LEVEL || optId == OPT_KHONG_GIAO_DICH) {
                continue;
            }
            candidates.add(op);
        }
        int existingStatLines = candidates.size();

        List<ItemOption> lockedList = new ArrayList<>();
        if (useLockItem && !candidates.isEmpty()) {
            candidates.sort((a, b) -> {
                double wa = OPTION_PRIORITY.containsKey(a.optionTemplate.id) ? OPTION_PRIORITY.get(a.optionTemplate.id) : 0.8;
                double wb = OPTION_PRIORITY.containsKey(b.optionTemplate.id) ? OPTION_PRIORITY.get(b.optionTemplate.id) : 0.8;
                double sa = wa * Math.max(1, a.param);
                double sb = wb * Math.max(1, b.param);
                return Double.compare(sb, sa);
            });
            for (ItemOption op : candidates) {
                if (lockedList.size() >= 2) {
                    break;
                }
                int oid = op.optionTemplate.id;
                boolean dup = false;
                for (ItemOption ex : lockedList) {
                    if (ex.optionTemplate.id == oid) {
                        dup = true;
                        break;
                    }
                }
                if (!dup) {
                    ItemOption copy = safeCreateOption(oid, op.param);
                    if (copy != null) {
                        lockedList.add(copy);
                    }
                }
            }
        }

        bongTai.itemOptions.clear();
        ItemOption lvlOpt = safeCreateOption(OPT_BT4_LEVEL, 5);
        if (lvlOpt != null) {
            bongTai.itemOptions.add(lvlOpt);
        }

        List<Integer> pool = new ArrayList<>();
        for (int id : BT4_OPTION_POOL) {
            if (!isValidOptionId(id)) {
                continue;
            }
            boolean isLocked = false;
            for (ItemOption lk : lockedList) {
                if (lk.optionTemplate.id == id) {
                    isLocked = true;
                    break;
                }
            }
            if (!isLocked) {
                pool.add(id);
            }
        }

        int targetCount = Util.isTrue(40L, 100L) ? 4 : 3;
        if (useLockItem && existingStatLines >= 4) {
            targetCount = 4;
        }
        for (ItemOption lk : lockedList) {
            bongTai.itemOptions.add(lk);
        }
        int remaining = Math.max(0, targetCount - lockedList.size());
        for (int i = 0; i < remaining && !pool.isEmpty(); i++) {
            int pickIdx = Util.nextInt(pool.size());
            int optId = pool.remove(pickIdx);
            int val;
            if (optId == 50 || optId == 77 || optId == 103) {
                val = Util.nextInt(18, 25);
            } else if (optId == 14 || optId == 5) {
                val = Util.nextInt(15, 20);
            } else if (optId == 94) {
                val = Util.nextInt(14, 20);
            } else if (optId == 108) {
                val = Util.nextInt(10, 15);
            } else {
                val = Util.nextInt(15, 22);
            }
            ItemOption rolled = safeCreateOption(optId, val);
            if (rolled != null) {
                bongTai.itemOptions.add(rolled);
            }
        }
        if (hadOpt30) {
            ItemOption bound = safeCreateOption(OPT_KHONG_GIAO_DICH, 0);
            if (bound != null) {
                bongTai.itemOptions.add(bound);
            }
        }
        return true;
    }

    // =========================================================================
    // PITY & RECEIPT DB HELPERS
    // =========================================================================

    private int readPityMissCount(long playerId, String systemKey) {
        final String sql = "SELECT miss_count FROM crafting_pity_state WHERE player_id = ? AND system_key = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            ps.setString(2, systemKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("miss_count") : 0;
            }
        } catch (Exception e) {
            return 0;
        }
    }

    private void updatePityState(long playerId, String systemKey, boolean success) {
        final String sql = "INSERT INTO crafting_pity_state "
                + "(player_id, system_key, miss_count, total_attempts, updated_at) "
                + "VALUES (?, ?, ?, 1, ?) "
                + "ON DUPLICATE KEY UPDATE "
                + "miss_count = IF(? = 1, 0, miss_count + 1), "
                + "total_attempts = total_attempts + 1, "
                + "updated_at = VALUES(updated_at)";
        long now = System.currentTimeMillis();
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            ps.setString(2, systemKey);
            ps.setInt(3, success ? 0 : 1);
            ps.setLong(4, now);
            ps.setInt(5, success ? 1 : 0);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.warning("[CraftingBatchService] updatePityState error: " + e.getMessage() + "\n");
        }
    }

    public void enqueueReceiptAsync(String idempotencyKey, long playerId, int combineType,
            int batchCount, long goldSpent, int gemSpent, int tvSpent,
            String inputSnapshot, String outputSnapshot, String resultStatus) {
        final String safeKey = idempotencyKey.length() > 64 ? idempotencyKey.substring(0, 64) : idempotencyKey;
        final String safeStatus = ("SUCCESS".equals(resultStatus) || "ROLLBACK".equals(resultStatus))
                ? resultStatus : "FAIL";
        final long now = System.currentTimeMillis();
        receiptWriter.submit(() -> {
            final String sql = "INSERT IGNORE INTO crafting_receipt_log "
                    + "(idempotency_key, player_id, combine_type, batch_count, gold_spent, gem_spent, "
                    + "tv_spent, input_snapshot, output_snapshot, result_status, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection con = DBConnecter.getConnectionServer();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, safeKey);
                ps.setLong(2, playerId);
                ps.setInt(3, combineType);
                ps.setInt(4, Math.max(1, batchCount));
                ps.setLong(5, Math.max(0L, goldSpent));
                ps.setInt(6, Math.max(0, gemSpent));
                ps.setInt(7, Math.max(0, tvSpent));
                ps.setString(8, inputSnapshot == null ? "{}" : inputSnapshot);
                ps.setString(9, outputSnapshot);
                ps.setString(10, safeStatus);
                ps.setLong(11, now);
                ps.executeUpdate();
            } catch (Exception e) {
                Logger.warning("[CraftingBatchService] receipt write skipped: " + e.getMessage() + "\n");
            }
        });
    }

    // =========================================================================
    // INTERNAL HELPERS
    // =========================================================================

    private boolean tryAcquireLock(Player player) {
        long now = System.currentTimeMillis();
        if (now - player.combineNew.lastTimeCombine < COOLDOWN_MS) {
            return false;
        }
        AtomicBoolean flag = activeLocks.computeIfAbsent(player.id, k -> new AtomicBoolean(false));
        if (!flag.compareAndSet(false, true)) {
            return false;
        }
        player.combineNew.lastTimeCombine = now;
        return true;
    }

    private void releaseLock(Player player) {
        AtomicBoolean flag = activeLocks.get(player.id);
        if (flag != null) {
            flag.set(false);
        }
    }

    private boolean isItemInPlayerBag(Player player, Item target) {
        for (Item it : player.inventory.itemsBag) {
            if (it == target && it.isNotNullItem()) {
                return true;
            }
        }
        return false;
    }

    private int getStarCount(Item item) {
        ItemOption opt = item.getOptionById(OPT_SAO_PHA_LE);
        return opt != null ? Math.max(0, opt.param) : 0;
    }

    private void setStarCount(Item item, int newStar) {
        ItemOption opt = item.getOptionById(OPT_SAO_PHA_LE);
        if (opt != null) {
            opt.param = newStar;
        } else {
            ItemOption created = safeCreateOption(OPT_SAO_PHA_LE, newStar);
            if (created != null) {
                item.itemOptions.add(created);
            }
        }
    }
}
