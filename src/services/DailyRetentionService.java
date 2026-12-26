package services;

import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import player.Inventory;
import player.Player;
import server.DBConnecter;
import utils.Logger;
import utils.TimeUtil;

/**
 * Hệ sinh thái Giữ chân: Điểm danh 30 ngày, Nhiệm vụ Ngày/Tuần, Vòng Quay Minh Bạch & Mời Bạn Bè.
 * Mọi điểm vào đều được bảo vệ bởi các cờ {@link EventManager}:
 * {@code FEATURE_DAILY_CHECKIN}, {@code FEATURE_LUCKY_WHEEL}, {@code FEATURE_RETENTION_HUB}.
 *
 * <p>Khớp chính xác schema {@code scripts/sprint6_tower_battlepass.sql}:
 * {@code daily_checkin_log}, {@code daily_quest_progress}, {@code wheel_spin_log},
 * {@code referral_log}, {@code player_reward_inbox}, và các cột cũ trên {@code account}:
 * {@code luotquay}, {@code gioithieu}, {@code xacnhan_gioitheu}.
 */
public class DailyRetentionService {

    private static DailyRetentionService instance;

    public static DailyRetentionService gI() {
        if (instance == null) {
            instance = new DailyRetentionService();
        }
        return instance;
    }

    // =========================================================================
    // Hằng số & cấu hình
    // =========================================================================
    public static final String POOL_MAIN = "MAIN";
    public static final int WHEEL_WEIGHT_SUM = 10_000;
    public static final int WHEEL_HARD_PITY = 50;
    public static final int WHEEL_MAX_SPINS_PER_DAY = 100;
    public static final long WHEEL_COOLDOWN_MS = 2000L;

    public static final int CHECKIN_MAX_PER_IP_PER_DAY = 3;
    public static final int REFERRAL_MAX_QUALIFIED_PER_IP_MONTH = 5;
    public static final long REFERRAL_MIN_POWER = 100_000_000L;
    public static final int REFERRAL_MIN_CHECKIN_DAYS = 3;

    public static final short ITEM_GOLD_BAR_457 = 457;
    public static final short ITEM_PROTECTION_STONE = 987;
    public static final short ITEM_BP_CHEST_1 = 1994;
    public static final short ITEM_CHECKIN_7D = 1907;
    public static final short ITEM_CHECKIN_30D = 1908;
    public static final short ITEM_SHARD_HD = 1909;
    public static final short ITEM_SKH_SELECT_CHEST = 1910;
    public static final short ITEM_HONOR_COIN = 1911;
    public static final short ITEM_WHEEL_TICKET = 1906;

    private static final SecureRandom CSPRNG = new SecureRandom();
    private static final Object WHEEL_STOCK_LOCK = new Object();

    private static final ExecutorService QUEST_ASYNC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "daily-retention-quest-writer");
        t.setDaemon(true);
        return t;
    });

    // Bảng tỷ lệ công khai Vòng Quay May Mắn (tổng weight = 10000 = 100.00%, khớp Spec 04 §4.4)
    private static final WheelSlot[] MAIN_WHEEL_SLOTS = {
        new WheelSlot(1, "10M Vàng", -1, 0, null, 10_000_000L, 0, 2800, false, -1),
        new WheelSlot(2, "15 Ngọc xanh", -1, 0, null, 0L, 15, 2400, false, -1),
        new WheelSlot(3, "Rương Hộ Chiếu I x1", ITEM_BP_CHEST_1, 1, "[[30,1]]", 0L, 0, 1800, false, -1),
        new WheelSlot(4, "Xu Danh Dự Tháp x50", ITEM_HONOR_COIN, 50, "[[30,1]]", 0L, 0, 1200, false, -1),
        new WheelSlot(5, "Đá bảo vệ x1 (khóa)", ITEM_PROTECTION_STONE, 1, "[[30,1]]", 0L, 0, 800, false, 200),
        new WheelSlot(6, "Mảnh Set Hủy Diệt x1", ITEM_SHARD_HD, 1, "[[30,1]]", 0L, 0, 650, false, 150),
        new WheelSlot(7, "Thỏi vàng khóa x1", ITEM_GOLD_BAR_457, 1, "[[30,1]]", 0L, 0, 250, false, 50),
        new WheelSlot(8, "Rương Chọn SKH Hủy Diệt", ITEM_SKH_SELECT_CHEST, 1, "[[30,1]]", 0L, 0, 100, true, 10)
    };

    // Catalog nhiệm vụ Ngày / Tuần chuẩn (khớp Spec 04 §4.2)
    private static final Map<String, QuestDef> QUEST_DEFS;

    static {
        Map<String, QuestDef> m = new HashMap<>();
        m.put("D_CHECKIN", new QuestDef("D_CHECKIN", "DAILY", 1, 100, -1, 0, null, 10_000_000L, 10, 0));
        m.put("D_MOB_500", new QuestDef("D_MOB_500", "DAILY", 500, 100, -1, 0, null, 20_000_000L, 15, 0));
        m.put("D_DUNGEON_1", new QuestDef("D_DUNGEON_1", "DAILY", 1, 100, ITEM_SHARD_HD, 1, "[[30,1]]", 0L, 15, 0));
        m.put("W_BOSS_1", new QuestDef("W_BOSS_1", "WEEKLY", 1, 500, ITEM_SHARD_HD, 3, "[[30,1]]", 0L, 50, 1));
        m.put("W_PVP_5", new QuestDef("W_PVP_5", "WEEKLY", 5, 500, ITEM_BP_CHEST_1, 1, "[[30,1]]", 0L, 40, 1));
        m.put("W_CHECKIN_3", new QuestDef("W_CHECKIN_3", "WEEKLY", 3, 500, ITEM_HONOR_COIN, 100, "[[30,1]]", 0L, 30, 1));
        QUEST_DEFS = Collections.unmodifiableMap(m);
    }

    private final ConcurrentHashMap<Integer, Object> accountLocks = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Long> lastSpinTimeMs = new ConcurrentHashMap<>();

    private DailyRetentionService() {
    }

    private Object lockForAccount(int accountId) {
        return accountLocks.computeIfAbsent(accountId, k -> new Object());
    }

    public boolean isAnyRetentionEnabled() {
        return EventManager.FEATURE_DAILY_CHECKIN
                || EventManager.FEATURE_LUCKY_WHEEL
                || EventManager.FEATURE_RETENTION_HUB;
    }

    // =========================================================================
    // DTOs
    // =========================================================================
    public static final class WheelSlot {
        public final int slotOrder;
        public final String label;
        public final int itemId;
        public final int qty;
        public final String optionsJson;
        public final long rewardGold;
        public final int rewardGem;
        public final int weight;
        public final boolean grandPrize;
        public final int maxDailyStock; // -1 = unlimited

        WheelSlot(int slotOrder, String label, int itemId, int qty, String optionsJson,
                long rewardGold, int rewardGem, int weight, boolean grandPrize, int maxDailyStock) {
            this.slotOrder = slotOrder;
            this.label = label;
            this.itemId = itemId;
            this.qty = qty;
            this.optionsJson = optionsJson;
            this.rewardGold = rewardGold;
            this.rewardGem = rewardGem;
            this.weight = weight;
            this.grandPrize = grandPrize;
            this.maxDailyStock = maxDailyStock;
        }
    }

    public static final class WheelSpinResult {
        public final boolean success;
        public final int slotOrder;
        public final String rewardLabel;
        public final int pityAfter;
        public final boolean pityTriggered;
        public final String message;

        WheelSpinResult(boolean success, int slotOrder, String rewardLabel,
                int pityAfter, boolean pityTriggered, String message) {
            this.success = success;
            this.slotOrder = slotOrder;
            this.rewardLabel = rewardLabel;
            this.pityAfter = pityAfter;
            this.pityTriggered = pityTriggered;
            this.message = message;
        }
    }

    private static final class QuestDef {
        final String code;
        final String scope;
        final int target;
        final int bpXp;
        final int itemId;
        final int qty;
        final String optionsJson;
        final long rewardGold;
        final int rewardGem;
        final int rewardSpin;

        QuestDef(String code, String scope, int target, int bpXp, int itemId, int qty,
                String optionsJson, long rewardGold, int rewardGem, int rewardSpin) {
            this.code = code;
            this.scope = scope;
            this.target = target;
            this.bpXp = bpXp;
            this.itemId = itemId;
            this.qty = qty;
            this.optionsJson = optionsJson;
            this.rewardGold = rewardGold;
            this.rewardGem = rewardGem;
            this.rewardSpin = rewardSpin;
        }
    }

    // =========================================================================
    // 1. ĐIỂM DANH 30 NGÀY (daily_checkin_log)
    // =========================================================================
    public boolean doCheckin(Player player) {
        if (!EventManager.FEATURE_DAILY_CHECKIN) {
            Service.gI().sendThongBao(player, "Tính năng Điểm Danh hiện chưa mở!");
            return false;
        }
        if (player == null || player.session == null || player.session.userId <= 0) {
            return false;
        }

        int accountId = player.session.userId;
        LocalDate today = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        String monthKey = YearMonth.from(today).toString(); // YYYY-MM
        int dayNum = today.getDayOfMonth();
        String ipHash = sha256Hex(player.session.ipAddress != null ? player.session.ipAddress : "");

        synchronized (lockForAccount(accountId)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    // Đếm số tài khoản khác cùng IP điểm danh trong ngày (audit, không auto-ban quán net)
                    int ipCountToday = countCheckinsByIp(con, ipHash, monthKey, dayNum, accountId);
                    if (ipCountToday >= CHECKIN_MAX_PER_IP_PER_DAY) {
                        Logger.warning("DailyRetentionService: IP check-in threshold hit count=" + ipCountToday + " acc=" + accountId + "\n");
                        con.rollback();
                        Service.gI().sendThongBao(player, "Địa chỉ mạng này đã đạt giới hạn điểm danh trong ngày!");
                        return false;
                    }

                    int streak = computeNextStreak(con, accountId, today);

                    try (PreparedStatement ins = con.prepareStatement(
                            "INSERT INTO daily_checkin_log (account_id, month_key, day_num, streak, ip_hash, ua_hash) "
                            + "VALUES (?, ?, ?, ?, ?, '')")) {
                        ins.setInt(1, accountId);
                        ins.setString(2, monthKey);
                        ins.setInt(3, dayNum);
                        ins.setInt(4, streak);
                        ins.setString(5, ipHash);
                        ins.executeUpdate();
                    } catch (SQLIntegrityConstraintViolationException dup) {
                        con.rollback();
                        Service.gI().sendThongBao(player, "Hôm nay bạn đã điểm danh rồi!");
                        return false;
                    }

                    int totalDaysThisMonth = countCheckinsInMonth(con, accountId, monthKey);
                    String baseRef = "CHK:" + monthKey + ":" + dayNum + ":" + accountId;

                    // Quà thường hàng ngày
                    long dailyGold = (dayNum % 2 == 1) ? 15_000_000L : 0L;
                    int dailyGem = (dayNum % 2 == 0) ? 15 : 5;
                    enqueueInbox(con, accountId, player.id, "CHECKIN", baseRef,
                            "Điểm danh ngày " + dayNum + "/" + monthKey, -1, 0, null,
                            dailyGold, dailyGem, 0, 0);

                    // Mốc tích lũy 7 / 14 / 21 / 30
                    if (totalDaysThisMonth == 7 || totalDaysThisMonth == 14 || totalDaysThisMonth == 21) {
                        enqueueInbox(con, accountId, player.id, "CHECKIN", baseRef + ":M" + totalDaysThisMonth,
                                "Thưởng mốc Điểm danh " + totalDaysThisMonth + " ngày",
                                ITEM_CHECKIN_7D, 1, "[[30,1]]", 0L, 25, 0, 1);
                    } else if (totalDaysThisMonth == 30) {
                        enqueueInbox(con, accountId, player.id, "CHECKIN", baseRef + ":M30",
                                "Thưởng mốc Điểm danh 30 ngày",
                                ITEM_CHECKIN_30D, 1, "[[30,1]]", 0L, 100, 0, 2);
                    }

                    con.commit();
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }

                // Tích hợp nhiệm vụ & Battle Pass XP
                if (EventManager.FEATURE_RETENTION_HUB) {
                    incrementQuestProgressAsync(accountId, "D_CHECKIN", 1);
                    incrementQuestProgressAsync(accountId, "W_CHECKIN_3", 1);
                }
                if (EventManager.FEATURE_BATTLE_PASS) {
                    BattlePassService.gI().addXpAsync(player, BattlePassService.SRC_CHECKIN, 150,
                            "CHK:BP:" + accountId + ":" + today);
                }
                Service.gI().sendThongBao(player, "Điểm danh thành công! Quà đã được gửi vào Hộp Thư.");
                return true;
            } catch (Exception e) {
                Logger.logException(DailyRetentionService.class, e, "doCheckin failed acc=" + accountId);
                return false;
            }
        }
    }

    // =========================================================================
    // 2. NHIỆM VỤ NGÀY / TUẦN (daily_quest_progress)
    // =========================================================================
    public void incrementQuestProgressAsync(int accountId, String questCode, int delta) {
        if (!EventManager.FEATURE_RETENTION_HUB || accountId <= 0 || delta <= 0) {
            return;
        }
        QuestDef def = QUEST_DEFS.get(questCode);
        if (def == null) {
            return;
        }
        QUEST_ASYNC.submit(() -> incrementQuestProgress(accountId, def, delta));
    }

    private void incrementQuestProgress(int accountId, QuestDef def, int delta) {
        String periodKey = getPeriodKey(def.scope);
        String sql = "INSERT INTO daily_quest_progress (account_id, quest_code, scope, period_key, progress, target) "
                + "VALUES (?, ?, ?, ?, LEAST(?, ?), ?) "
                + "ON DUPLICATE KEY UPDATE progress = LEAST(target, progress + ?)";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, def.code);
            ps.setString(3, def.scope);
            ps.setString(4, periodKey);
            ps.setInt(5, def.target);
            ps.setInt(6, delta);
            ps.setInt(7, def.target);
            ps.setInt(8, delta);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(DailyRetentionService.class, e, "incrementQuestProgress failed code=" + def.code);
        }
    }

    public boolean claimQuest(Player player, String questCode) {
        if (!EventManager.FEATURE_RETENTION_HUB) {
            Service.gI().sendThongBao(player, "Trung tâm Nhiệm Vụ hiện chưa mở!");
            return false;
        }
        if (player == null || player.session == null || player.session.userId <= 0 || questCode == null) {
            return false;
        }
        QuestDef def = QUEST_DEFS.get(questCode);
        if (def == null) {
            return false;
        }
        int accountId = player.session.userId;
        String periodKey = getPeriodKey(def.scope);
        String refKey = "QUEST:" + periodKey + ":" + def.code + ":" + accountId;

        synchronized (lockForAccount(accountId)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    try (PreparedStatement up = con.prepareStatement(
                            "UPDATE daily_quest_progress SET claimed_at = NOW() "
                            + "WHERE account_id = ? AND quest_code = ? AND period_key = ? "
                            + "AND progress >= target AND claimed_at IS NULL")) {
                        up.setInt(1, accountId);
                        up.setString(2, def.code);
                        up.setString(3, periodKey);
                        if (up.executeUpdate() != 1) {
                            con.rollback();
                            Service.gI().sendThongBao(player, "Nhiệm vụ chưa hoàn thành hoặc đã nhận thưởng rồi!");
                            return false;
                        }
                    }

                    enqueueInbox(con, accountId, player.id, "QUEST", refKey,
                            "Thưởng nhiệm vụ " + def.code, def.itemId, def.qty, def.optionsJson,
                            def.rewardGold, def.rewardGem, 0, def.rewardSpin);

                    con.commit();
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }

                if (EventManager.FEATURE_BATTLE_PASS && def.bpXp > 0) {
                    String xpSrc = "WEEKLY".equals(def.scope)
                            ? BattlePassService.SRC_QUEST_WEEKLY
                            : BattlePassService.SRC_QUEST_DAILY;
                    BattlePassService.gI().addXpAsync(player, xpSrc, def.bpXp, "BP:" + refKey);
                }
                Service.gI().sendThongBao(player, "Đã nhận thưởng nhiệm vụ " + def.code + " vào Hộp Thư!");
                return true;
            } catch (Exception e) {
                Logger.logException(DailyRetentionService.class, e, "claimQuest failed code=" + questCode);
                return false;
            }
        }
    }

    // =========================================================================
    // 3. VÒNG QUAY MAY MẮN MINH BẠCH (wheel_spin_log, account.luotquay, Pity 50)
    // =========================================================================
    public WheelSpinResult spinWheel(Player player, String idempotencyKey) {
        return spinWheelCore(player, idempotencyKey, false);
    }

    public WheelSpinResult spinWheelWithTicket(Player player) {
        if (player == null) {
            return new WheelSpinResult(false, 0, "", 0, false, "Người chơi không hợp lệ!");
        }
        return spinWheelCore(player, "item1906-" + player.id + "-" + System.currentTimeMillis(), true);
    }

    private WheelSpinResult spinWheelCore(Player player, String idempotencyKey, boolean useTicket) {
        if (!EventManager.FEATURE_LUCKY_WHEEL) {
            return new WheelSpinResult(false, 0, "", 0, false, "Vòng Quay May Mắn hiện chưa mở!");
        }
        if (player == null || player.session == null || player.session.userId <= 0) {
            return new WheelSpinResult(false, 0, "", 0, false, "Tài khoản không hợp lệ!");
        }
        if (useTicket && player.inventory == null) {
            return new WheelSpinResult(false, 0, "", 0, false, "Hành trang không hợp lệ!");
        }

        int accountId = player.session.userId;
        long now = System.currentTimeMillis();
        Long lastSpin = lastSpinTimeMs.get(accountId);
        if (lastSpin != null && (now - lastSpin) < WHEEL_COOLDOWN_MS) {
            return new WheelSpinResult(false, 0, "", 0, false, "Vui lòng chờ 2 giây giữa mỗi lượt quay!");
        }
        String safeIdem = (idempotencyKey != null && !idempotencyKey.trim().isEmpty())
                ? idempotencyKey.trim()
                : ("WHL:" + accountId + ":" + System.nanoTime());
        String ipHash = sha256Hex(player.session.ipAddress != null ? player.session.ipAddress : "");

        synchronized (lockForAccount(accountId)) {
            if (useTicket) {
                List<Item.ItemOption> savedOpts = new ArrayList<>();
                synchronized (player.inventory) {
                    Item ticket = InventoryService.gI().findItemBag(player, ITEM_WHEEL_TICKET);
                    if (ticket == null || ticket.quantity <= 0) {
                        return new WheelSpinResult(false, 0, "", 0, false, "Bạn không có Vé Vòng Quay (1906)!");
                    }
                    if (ticket.itemOptions != null) {
                        for (Item.ItemOption opt : ticket.itemOptions) {
                            if (opt != null && opt.optionTemplate != null) {
                                savedOpts.add(new Item.ItemOption(opt.optionTemplate.id, opt.param));
                            }
                        }
                    }
                    InventoryService.gI().subQuantityItemsBag(player, ticket, 1);
                }
                lastSpinTimeMs.put(accountId, now);
                WheelSpinResult res = executeWheelSpinTx(player, accountId, safeIdem, ipHash, true);
                if (res.success) {
                    InventoryService.gI().sendItemBags(player);
                } else {
                    refundWheelTicket(player, accountId, savedOpts);
                }
                return res;
            }
            lastSpinTimeMs.put(accountId, now);
            return executeWheelSpinTx(player, accountId, safeIdem, ipHash, false);
        }
    }

    private void refundWheelTicket(Player player, int accountId, List<Item.ItemOption> savedOpts) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item refund = ItemService.gI().createNewItem((short) ITEM_WHEEL_TICKET, 1);
        boolean added = false;
        if (refund != null) {
            if (savedOpts != null && !savedOpts.isEmpty()) {
                refund.itemOptions.addAll(savedOpts);
            }
            synchronized (player.inventory) {
                added = InventoryService.gI().addItemBag(player, refund);
                if (added) {
                    InventoryService.gI().sendItemBags(player);
                }
            }
        }
        if (!added) {
            Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
            String optsJson = null;
            if (savedOpts != null && !savedOpts.isEmpty()) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < savedOpts.size(); i++) {
                    Item.ItemOption opt = savedOpts.get(i);
                    if (i > 0) {
                        sb.append(",");
                    }
                    sb.append("[").append(opt.optionTemplate.id).append(",").append(opt.param).append("]");
                }
                sb.append("]");
                optsJson = sb.toString();
            }
            Timestamp exp = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
            boolean ok = RewardInboxDAO.enqueueReward(
                    accountId, pid, "WHEEL",
                    "WHL_REFUND:" + player.id + ":" + System.nanoTime(),
                    "Hoàn trả Vé Vòng Quay (1906)", ITEM_WHEEL_TICKET, 1, optsJson,
                    0L, 0, 0, 0, exp);
            if (!ok) {
                Logger.error("[DailyRetentionService] CRITICAL: wheel ticket refund enqueue failed acc="
                        + accountId + " player=" + player.id + "\n");
            }
        }
    }

    private WheelSpinResult executeWheelSpinTx(Player player, int accountId, String safeIdem,
            String ipHash, boolean useTicket) {
        try (Connection con = DBConnecter.getConnectionServer()) {
            boolean origAuto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                // Giới hạn 100 lượt/ngày
                if (countSpinsToday(con, accountId) >= WHEEL_MAX_SPINS_PER_DAY) {
                    con.rollback();
                    return new WheelSpinResult(false, 0, "", 0, false, "Bạn đã đạt giới hạn 100 lượt quay hôm nay!");
                }

                // Khấu trừ lượt quay nguyên tử trên bảng account (bỏ qua nếu dùng Vé 1906)
                if (!useTicket) {
                    try (PreparedStatement sub = con.prepareStatement(
                            "UPDATE account SET luotquay = luotquay - 1 WHERE id = ? AND luotquay > 0")) {
                        sub.setInt(1, accountId);
                        if (sub.executeUpdate() != 1) {
                            con.rollback();
                            return new WheelSpinResult(false, 0, "", 0, false, "Bạn đã hết lượt quay!");
                        }
                    }
                }

                int prevPity = getLatestWheelPity(con, accountId);
                int nextPityCount = prevPity + 1;
                boolean pityTriggered = false;
                int rngRoll = 0;
                WheelSlot chosen = null;

                synchronized (WHEEL_STOCK_LOCK) {
                    if (prevPity >= (WHEEL_HARD_PITY - 1)) {
                        WheelSlot grand = MAIN_WHEEL_SLOTS[MAIN_WHEEL_SLOTS.length - 1];
                        WheelSlot fallback = MAIN_WHEEL_SLOTS[5];
                        if (isSlotStockAvailable(con, grand)) {
                            chosen = grand;
                            pityTriggered = true;
                            nextPityCount = 0;
                        } else if (isSlotStockAvailable(con, fallback)) {
                            // Nếu giải đặc biệt hết trần ngày -> trả ô #6 (nếu còn trần) và giữ 50% pity
                            chosen = fallback;
                            nextPityCount = WHEEL_HARD_PITY / 2;
                        } else {
                            nextPityCount = WHEEL_HARD_PITY / 2;
                        }
                    }
                    if (chosen == null) {
                        int totalWeight = 0;
                        boolean[] available = new boolean[MAIN_WHEEL_SLOTS.length];
                        for (int i = 0; i < MAIN_WHEEL_SLOTS.length; i++) {
                            boolean ok = isSlotStockAvailable(con, MAIN_WHEEL_SLOTS[i]);
                            available[i] = ok;
                            if (ok) {
                                totalWeight += MAIN_WHEEL_SLOTS[i].weight;
                            }
                        }
                        if (totalWeight <= 0) {
                            con.rollback();
                            return new WheelSpinResult(false, 0, "", prevPity, false, "Vòng quay đang làm mới kho thưởng!");
                        }
                        rngRoll = CSPRNG.nextInt(totalWeight) + 1;
                        int acc = 0;
                        for (int i = 0; i < MAIN_WHEEL_SLOTS.length; i++) {
                            if (!available[i]) {
                                continue;
                            }
                            acc += MAIN_WHEEL_SLOTS[i].weight;
                            if (rngRoll <= acc) {
                                chosen = MAIN_WHEEL_SLOTS[i];
                                break;
                            }
                        }
                        if (chosen == null) {
                            for (int i = 0; i < MAIN_WHEEL_SLOTS.length; i++) {
                                if (available[i]) {
                                    chosen = MAIN_WHEEL_SLOTS[i];
                                    break;
                                }
                            }
                        }
                        if (chosen == null) {
                            con.rollback();
                            return new WheelSpinResult(false, 0, "", prevPity, false, "Vòng quay đang làm mới kho thưởng!");
                        }
                        if (chosen.grandPrize) {
                            nextPityCount = 0;
                        }
                    }

                    try (PreparedStatement log = con.prepareStatement(
                            "INSERT INTO wheel_spin_log "
                            + "(account_id, pool_code, slot_order, reward_label, pity_counter_after, pity_triggered, "
                            + "rng_roll, weight_sum, ip_hash, idempotency_key) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                        log.setInt(1, accountId);
                        log.setString(2, POOL_MAIN);
                        log.setInt(3, chosen.slotOrder);
                        log.setString(4, chosen.label);
                        log.setInt(5, nextPityCount);
                        log.setInt(6, pityTriggered ? 1 : 0);
                        log.setInt(7, rngRoll);
                        log.setInt(8, WHEEL_WEIGHT_SUM);
                        log.setString(9, ipHash);
                        log.setString(10, safeIdem);
                        log.executeUpdate();
                    } catch (SQLIntegrityConstraintViolationException dup) {
                        con.rollback();
                        return new WheelSpinResult(false, 0, "", prevPity, false, "Lượt quay này đã được xử lý!");
                    }

                    enqueueInbox(con, accountId, player.id, "WHEEL", "WHL:" + safeIdem,
                            "Vòng Quay: " + chosen.label, chosen.itemId, chosen.qty, chosen.optionsJson,
                            chosen.rewardGold, chosen.rewardGem, 0, 0);

                    con.commit();
                }

                if (!useTicket && player.session.luotquay > 0) {
                    player.session.luotquay -= 1;
                }
                String msg = "Chúc mừng bạn trúng: " + chosen.label
                        + (pityTriggered ? " [BẢO HIỂM LƯỢT 50]" : "")
                        + " (đã gửi Hộp Thư).";
                Service.gI().sendThongBao(player, msg);
                return new WheelSpinResult(true, chosen.slotOrder, chosen.label, nextPityCount, pityTriggered, msg);
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(origAuto);
            }
        } catch (Exception e) {
            Logger.logException(DailyRetentionService.class, e, "spinWheel failed acc=" + accountId);
            return new WheelSpinResult(false, 0, "", 0, false,
                    useTicket ? "Lỗi hệ thống khi quay, vé chưa bị trừ." : "Lỗi hệ thống khi quay, lượt quay chưa bị trừ.");
        }
    }

    // =========================================================================
    // 4. MỜI BẠN BÈ (referral_log + account.gioithieu / xacnhan_gioitheu)
    // =========================================================================
    public boolean tryQualifyReferral(Player referee) {
        if (!EventManager.FEATURE_RETENTION_HUB) {
            return false;
        }
        if (referee == null || referee.session == null || referee.session.userId <= 0 || referee.nPoint == null) {
            return false;
        }
        if (referee.nPoint.power < REFERRAL_MIN_POWER) {
            return false;
        }
        int refereeAccId = referee.session.userId;

        synchronized (lockForAccount(refereeAccId)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    int referrerAccId = 0;
                    int confirmed = 0;
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT gioithieu, xacnhan_gioitheu FROM account WHERE id = ? FOR UPDATE")) {
                        ps.setInt(1, refereeAccId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return false;
                            }
                            referrerAccId = rs.getInt("gioithieu");
                            confirmed = rs.getInt("xacnhan_gioitheu");
                        }
                    }

                    if (referrerAccId <= 0 || referrerAccId == refereeAccId || confirmed != 0) {
                        con.rollback();
                        return false;
                    }

                    // Yêu cầu >= 3 ngày điểm danh khác nhau
                    int distinctCheckins = countTotalCheckinDays(con, refereeAccId);
                    if (distinctCheckins < REFERRAL_MIN_CHECKIN_DAYS) {
                        con.rollback();
                        return false;
                    }

                    String refIpHash = "";
                    String rfeIpHash = "";
                    String status = "PENDING";
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT referrer_ip_hash, referee_ip_hash, status FROM referral_log WHERE referee_account_id = ? FOR UPDATE")) {
                        ps.setInt(1, refereeAccId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                refIpHash = rs.getString("referrer_ip_hash");
                                rfeIpHash = rs.getString("referee_ip_hash");
                                status = rs.getString("status");
                            }
                        }
                    }
                    refIpHash = refIpHash == null ? "" : refIpHash;
                    rfeIpHash = rfeIpHash == null ? "" : rfeIpHash;

                    if ("QUALIFIED".equals(status) || "REJECTED_ABUSE".equals(status)) {
                        con.rollback();
                        return false;
                    }
                    if (!refIpHash.isEmpty() && refIpHash.equals(rfeIpHash)) {
                        try (PreparedStatement rej = con.prepareStatement(
                                "UPDATE referral_log SET status = 'REJECTED_ABUSE' WHERE referee_account_id = ?")) {
                            rej.setInt(1, refereeAccId);
                            rej.executeUpdate();
                        }
                        con.commit();
                        return false;
                    }

                    if (!refIpHash.isEmpty() && countQualifiedReferralsByIpMonth(con, refIpHash) >= REFERRAL_MAX_QUALIFIED_PER_IP_MONTH) {
                        con.rollback();
                        return false;
                    }

                    try (PreparedStatement upAcc = con.prepareStatement(
                            "UPDATE account SET xacnhan_gioitheu = 1 WHERE id = ? AND xacnhan_gioitheu = 0")) {
                        upAcc.setInt(1, refereeAccId);
                        if (upAcc.executeUpdate() != 1) {
                            con.rollback();
                            return false;
                        }
                    }

                    try (PreparedStatement upLog = con.prepareStatement(
                            "UPDATE referral_log SET status = 'QUALIFIED', qualified_at = NOW(), reward_claimed_at = NOW() "
                            + "WHERE referee_account_id = ?")) {
                        upLog.setInt(1, refereeAccId);
                        upLog.executeUpdate();
                    }

                    // Phát thưởng cho cả người mời và người được mời
                    enqueueInbox(con, referrerAccId, 0L, "REFERRAL", "REF:R:" + refereeAccId,
                            "Thưởng mời bạn thành công (người mời)", ITEM_SHARD_HD, 2, "[[30,1]]", 0L, 50, 0, 2);
                    enqueueInbox(con, refereeAccId, referee.id, "REFERRAL", "REF:E:" + refereeAccId,
                            "Thưởng tân thủ hoàn thành mốc mời bạn", ITEM_BP_CHEST_1, 1, "[[30,1]]", 0L, 30, 0, 1);

                    con.commit();
                    Service.gI().sendThongBao(referee, "Chúc mừng! Bạn đã hoàn thành mốc Mời Bạn Bè và nhận quà Hộp Thư!");
                    return true;
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
            } catch (Exception e) {
                Logger.logException(DailyRetentionService.class, e, "tryQualifyReferral failed acc=" + refereeAccId);
                return false;
            }
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================
    public static WheelSlot[] getPublicWheelSlots() {
        return MAIN_WHEEL_SLOTS.clone();
    }

    public static String getPeriodKey(String scope) {
        LocalDate today = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        if ("WEEKLY".equals(scope)) {
            WeekFields wf = WeekFields.ISO;
            return String.format(Locale.ROOT, "%04d-W%02d",
                    today.get(wf.weekBasedYear()), today.get(wf.weekOfWeekBasedYear()));
        }
        return today.toString(); // YYYY-MM-DD
    }

    private static String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((raw != null ? raw : "").getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private int countCheckinsByIp(Connection con, String ipHash, String monthKey, int dayNum, int excludeAccountId) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(DISTINCT account_id) AS cnt FROM daily_checkin_log "
                + "WHERE ip_hash = ? AND month_key = ? AND day_num = ? AND account_id <> ?")) {
            ps.setString(1, ipHash);
            ps.setString(2, monthKey);
            ps.setInt(3, dayNum);
            ps.setInt(4, excludeAccountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("cnt") : 0;
            }
        }
    }

    private int computeNextStreak(Connection con, int accountId, LocalDate today) throws Exception {
        LocalDate yesterday = today.minusDays(1);
        String yMonth = YearMonth.from(yesterday).toString();
        int yDay = yesterday.getDayOfMonth();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT streak FROM daily_checkin_log WHERE account_id = ? AND month_key = ? AND day_num = ?")) {
            ps.setInt(1, accountId);
            ps.setString(2, yMonth);
            ps.setInt(3, yDay);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Math.min(365, rs.getInt("streak") + 1);
                }
            }
        }
        return 1;
    }

    private int countCheckinsInMonth(Connection con, int accountId, String monthKey) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) AS cnt FROM daily_checkin_log WHERE account_id = ? AND month_key = ?")) {
            ps.setInt(1, accountId);
            ps.setString(2, monthKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("cnt") : 0;
            }
        }
    }

    private int countTotalCheckinDays(Connection con, int accountId) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) AS cnt FROM daily_checkin_log WHERE account_id = ?")) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("cnt") : 0;
            }
        }
    }

    private int countSpinsToday(Connection con, int accountId) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) AS cnt FROM wheel_spin_log WHERE account_id = ? AND DATE(created_at) = CURDATE()")) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("cnt") : 0;
            }
        }
    }

    private int getLatestWheelPity(Connection con, int accountId) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT pity_counter_after FROM wheel_spin_log WHERE account_id = ? AND pool_code = ? "
                + "ORDER BY id DESC LIMIT 1 FOR UPDATE")) {
            ps.setInt(1, accountId);
            ps.setString(2, POOL_MAIN);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("pity_counter_after") : 0;
            }
        }
    }

    private boolean isSlotStockAvailable(Connection con, WheelSlot slot) throws Exception {
        if (slot.maxDailyStock < 0) {
            return true;
        }
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) AS cnt FROM wheel_spin_log "
                + "WHERE pool_code = ? AND slot_order = ? AND DATE(created_at) = CURDATE()")) {
            ps.setString(1, POOL_MAIN);
            ps.setInt(2, slot.slotOrder);
            try (ResultSet rs = ps.executeQuery()) {
                int used = rs.next() ? rs.getInt("cnt") : 0;
                return used < slot.maxDailyStock;
            }
        }
    }

    private int countQualifiedReferralsByIpMonth(Connection con, String referrerIpHash) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) AS cnt FROM referral_log "
                + "WHERE referrer_ip_hash = ? AND status = 'QUALIFIED' "
                + "AND DATE_FORMAT(qualified_at, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m')")) {
            ps.setString(1, referrerIpHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("cnt") : 0;
            }
        }
    }

    private void enqueueInbox(Connection con, int accountId, long playerId, String source,
            String refKey, String title, int itemId, int qty, String optionsJson,
            long rewardGold, int rewardGem, int rewardRuby, int rewardSpin) throws Exception {
        String sql = "INSERT IGNORE INTO player_reward_inbox "
                + "(account_id, player_id, source, ref_key, title, item_id, qty, options_json, "
                + "reward_gold, reward_gem, reward_ruby, reward_spin, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            if (playerId > 0) {
                ps.setLong(2, playerId);
            } else {
                ps.setNull(2, java.sql.Types.INTEGER);
            }
            ps.setString(3, source);
            ps.setString(4, refKey);
            ps.setString(5, title);
            ps.setInt(6, itemId);
            ps.setInt(7, qty);
            ps.setString(8, optionsJson);
            ps.setLong(9, Math.min(Inventory.LIMIT_GOLD, Math.max(0L, rewardGold)));
            ps.setInt(10, Math.max(0, rewardGem));
            ps.setInt(11, Math.max(0, rewardRuby));
            ps.setInt(12, Math.max(0, rewardSpin));
            ps.executeUpdate();
        }
    }
}
