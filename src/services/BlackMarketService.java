package services;

import consts.ConstItem;
import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import player.Inventory;
import player.Player;
import player_system.Template;
import server.DBConnecter;
import utils.Logger;

/**
 * Dịch vụ Chợ Đen Cuối Tuần (Weekend Black Market) — Sprint 8 (cân bằng S2b).
 * Được bảo vệ bởi cờ {@link EventManager#FEATURE_BLACK_MARKET}.
 *
 * <p>Hiệu chỉnh theo Spec 02 §5 & {@code draft_sprint8_rebirth_pet2.sql}:
 * <ul>
 *   <li>Mở định kỳ Thứ 6 (18:00) → Chủ Nhật (23:59) UTC+7 (hỗ trợ ép mở qua scheduler/admin).</li>
 *   <li>Tiền tệ hỗ trợ: {@code 0=GOLD}, {@code 1=GEM}, {@code 2=TV_457}, {@code 3=RUBY} (sink Ruby đầu tiên).</li>
 *   <li>Trừ tồn kho nguyên tử ({@code FOR UPDATE} + {@code remaining >= ?}), giới hạn mua mỗi tài khoản.</li>
 *   <li>Toàn bộ vật phẩm cấp cao gắn {@code opt 30} (khóa giao dịch) chống đầu cơ/quay vòng tiền.</li>
 *   <li>Số học {@code long} an toàn dưới {@link Inventory#LIMIT_GOLD}.</li>
 * </ul>
 * Bảng DB: {@code black_market_stock}, {@code black_market_purchases}.
 */
public class BlackMarketService {

    private static volatile BlackMarketService instance;

    public static BlackMarketService gI() {
        BlackMarketService local = instance;
        if (local == null) {
            synchronized (BlackMarketService.class) {
                local = instance;
                if (local == null) {
                    local = new BlackMarketService();
                    instance = local;
                }
            }
        }
        return local;
    }

    public static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    // Tiền tệ hỗ trợ (khớp cột price_type của bảng black_market_stock)
    public static final int PRICE_GOLD = 0;
    public static final int PRICE_GEM = 1;
    public static final int PRICE_TV_457 = 2;
    public static final int PRICE_RUBY = 3;

    // Dải vật phẩm dành riêng cho Sprint 8 (không đụng 1930-1960 của Sprint 5)
    public static final int ITEM_BOX_DTS_WEEKEND = 1921;
    public static final int ITEM_BOX_SECRET_BM = 1922;
    public static final int ITEM_CHEST_PET_SUPPLY = 1923;
    public static final int ITEM_UPGRADE_STONE_10 = 1960;
    public static final int ITEM_SHARD_HD = 1909;

    // Option an toàn <= 255 (KHÔNG dùng >= 256 do trần writeByte)
    public static final int OPT_BOUND = 30;

    public static final int DEFAULT_CYCLE_ID = 1;
    public static final int MAX_BUY_QTY_PER_TX = 10;

    // Giới hạn thuế ký gửi động (Spec 02 §5.2)
    public static final int CONSIGN_BASE_TAX_PCT = 8;
    public static final int CONSIGN_MID_TAX_PCT = 12;
    public static final int CONSIGN_WHALE_TAX_PCT = 16;
    public static final int CONSIGN_EXTRA_LISTING_THRESHOLD = 5;
    public static final int CONSIGN_EXTRA_LISTING_PCT = 2;
    public static final int CONSIGN_MAX_TAX_PCT = 22;

    private final ConcurrentHashMap<Integer, Object> accountLocks = new ConcurrentHashMap<>();

    private BlackMarketService() {
    }

    private Object lockForAccount(int accountId) {
        return accountLocks.computeIfAbsent(accountId, k -> new Object());
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_BLACK_MARKET;
    }

    /**
     * Kiểm tra khung giờ mở Chợ Đen mặc định: Thứ 6 18:00 → Chủ Nhật 23:59 (UTC+7).
     */
    public static boolean isWeekendWindowOpen(ZonedDateTime nowGmt7) {
        if (nowGmt7 == null) {
            return false;
        }
        DayOfWeek dow = nowGmt7.getDayOfWeek();
        if (dow == DayOfWeek.FRIDAY) {
            return nowGmt7.getHour() >= 18;
        }
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }

    public boolean isOpenNow() {
        return isEnabled() && isWeekendWindowOpen(ZonedDateTime.now(SERVER_ZONE));
    }

    public boolean isOpenNow(boolean ignoreSchedule) {
        return isEnabled() && (ignoreSchedule || isWeekendWindowOpen(ZonedDateTime.now(SERVER_ZONE)));
    }

    // =========================================================================
    // DTOs
    // =========================================================================

    public static final class StockEntry {
        public final int cycleId;
        public final int slotId;
        public final int itemId;
        public final int itemQty;
        public final int priceType;
        public final long priceAmount;
        public final int remaining;
        public final int limitPerAccount;

        public StockEntry(int cycleId, int slotId, int itemId, int itemQty,
                int priceType, long priceAmount, int remaining, int limitPerAccount) {
            this.cycleId = cycleId;
            this.slotId = slotId;
            this.itemId = itemId;
            this.itemQty = itemQty;
            this.priceType = priceType;
            this.priceAmount = priceAmount;
            this.remaining = remaining;
            this.limitPerAccount = limitPerAccount;
        }
    }

    public static final class PurchaseResult {
        public final boolean success;
        public final String message;
        public final int remainingStock;
        public final int accountBought;

        public PurchaseResult(boolean success, String message, int remainingStock, int accountBought) {
            this.success = success;
            this.message = message;
            this.remainingStock = remainingStock;
            this.accountBought = accountBought;
        }
    }

    // Danh mục seed mặc định khớp 100% draft_sprint8_rebirth_pet2.sql (S2b calibrated)
    private static final StockEntry[] DEFAULT_S2B_SEED = new StockEntry[]{
        new StockEntry(DEFAULT_CYCLE_ID, 1, ITEM_BOX_DTS_WEEKEND, 5, PRICE_GOLD, 2_000_000_000L, 100, 2),
        new StockEntry(DEFAULT_CYCLE_ID, 2, ITEM_BOX_SECRET_BM, 1, PRICE_TV_457, 10L, 50, 2),
        new StockEntry(DEFAULT_CYCLE_ID, 3, ITEM_CHEST_PET_SUPPLY, 1, PRICE_GEM, 500L, 80, 2),
        new StockEntry(DEFAULT_CYCLE_ID, 4, ITEM_UPGRADE_STONE_10, 1, PRICE_RUBY, 200L, 30, 1),
        new StockEntry(DEFAULT_CYCLE_ID, 5, ITEM_SHARD_HD, 5, PRICE_GOLD, 1_500_000_000L, 80, 2)
    };

    // =========================================================================
    // Seed & Truy vấn tồn kho
    // =========================================================================

    /**
     * Khởi tạo idempotent các slot mặc định (S2b) cho chu kỳ {@code cycleId} nếu chưa tồn tại.
     */
    public boolean ensureCycleSeeded(int cycleId) {
        if (cycleId <= 0) {
            return false;
        }
        final String sql = "INSERT IGNORE INTO black_market_stock "
                + "(cycle_id, slot_id, item_id, item_qty, price_type, price_amount, remaining, limit_per_account) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            for (StockEntry entry : DEFAULT_S2B_SEED) {
                ps.setInt(1, cycleId);
                ps.setInt(2, entry.slotId);
                ps.setInt(3, entry.itemId);
                ps.setInt(4, entry.itemQty);
                ps.setInt(5, entry.priceType);
                ps.setLong(6, entry.priceAmount);
                ps.setInt(7, entry.remaining);
                ps.setInt(8, entry.limitPerAccount);
                ps.addBatch();
            }
            ps.executeBatch();
            return true;
        } catch (Exception e) {
            Logger.logException(BlackMarketService.class, e, "ensureCycleSeeded failed for cycle " + cycleId);
            return false;
        }
    }

    public List<StockEntry> getStockList(int cycleId) {
        if (!isEnabled() || cycleId <= 0) {
            return Collections.emptyList();
        }
        final String sql = "SELECT cycle_id, slot_id, item_id, item_qty, price_type, "
                + "price_amount, remaining, limit_per_account "
                + "FROM black_market_stock WHERE cycle_id = ? ORDER BY slot_id ASC";
        List<StockEntry> list = new ArrayList<>();
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cycleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new StockEntry(
                            rs.getInt("cycle_id"),
                            rs.getInt("slot_id"),
                            rs.getInt("item_id"),
                            rs.getInt("item_qty"),
                            rs.getInt("price_type"),
                            rs.getLong("price_amount"),
                            Math.max(0, rs.getInt("remaining")),
                            Math.max(0, rs.getInt("limit_per_account"))
                    ));
                }
            }
        } catch (Exception e) {
            Logger.logException(BlackMarketService.class, e, "getStockList failed for cycle " + cycleId);
        }
        return list;
    }

    public int getPurchasedQty(int cycleId, int slotId, int accountId) {
        if (cycleId <= 0 || slotId <= 0 || accountId <= 0) {
            return 0;
        }
        final String sql = "SELECT qty_bought FROM black_market_purchases "
                + "WHERE cycle_id = ? AND slot_id = ? AND account_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cycleId);
            ps.setInt(2, slotId);
            ps.setInt(3, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Math.max(0, rs.getInt("qty_bought")) : 0;
            }
        } catch (Exception e) {
            Logger.logException(BlackMarketService.class, e, "getPurchasedQty failed");
            return 0;
        }
    }

    // =========================================================================
    // Mua hàng nguyên tử (Atomic Transaction + FOR UPDATE)
    // =========================================================================

    public PurchaseResult purchase(Player player, int cycleId, int slotId) {
        return purchase(player, cycleId, slotId, 1, false);
    }

    public PurchaseResult purchase(Player player, int cycleId, int slotId, int quantity, boolean ignoreSchedule) {
        if (!isEnabled()) {
            return failNotify(player, "Chợ Đen Cuối Tuần hiện đang tạm đóng.");
        }
        if (!ignoreSchedule && !isWeekendWindowOpen(ZonedDateTime.now(SERVER_ZONE))) {
            return failNotify(player, "Chợ Đen chỉ mở từ Thứ 6 (18:00) đến Chủ Nhật (23:59).");
        }
        if (!isRealPlayer(player) || player.session == null || player.session.userId <= 0) {
            return new PurchaseResult(false, "Người chơi không hợp lệ.", 0, 0);
        }
        if (cycleId <= 0 || slotId <= 0 || quantity <= 0 || quantity > MAX_BUY_QTY_PER_TX) {
            return failNotify(player, "Số lượng hoặc ô vật phẩm không hợp lệ.");
        }
        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            return failNotify(player, "Hành trang cần ít nhất 1 ô trống.");
        }

        final int accountId = player.session.userId;
        synchronized (lockForAccount(accountId)) {
            Connection con = null;
            boolean deducted = false;
            int deductedPriceType = -1;
            long deductedAmount = 0L;
            try {
                con = DBConnecter.getConnectionServer();
                con.setAutoCommit(false);

                // 1) Khóa dòng tồn kho toàn server
                final String lockStockSql = "SELECT item_id, item_qty, price_type, price_amount, "
                        + "remaining, limit_per_account FROM black_market_stock "
                        + "WHERE cycle_id = ? AND slot_id = ? FOR UPDATE";
                int itemId;
                int itemQty;
                int priceType;
                long priceAmount;
                int remaining;
                int limitPerAccount;
                try (PreparedStatement ps = con.prepareStatement(lockStockSql)) {
                    ps.setInt(1, cycleId);
                    ps.setInt(2, slotId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            safeRollback(con);
                            return failNotify(player, "Vật phẩm không tồn tại trong phiên Chợ Đen này.");
                        }
                        itemId = rs.getInt("item_id");
                        itemQty = rs.getInt("item_qty");
                        priceType = rs.getInt("price_type");
                        priceAmount = rs.getLong("price_amount");
                        remaining = rs.getInt("remaining");
                        limitPerAccount = rs.getInt("limit_per_account");
                    }
                }

                if (itemQty <= 0 || priceAmount <= 0L) {
                    safeRollback(con);
                    return failNotify(player, "Cấu hình giá hoặc số lượng ô hàng không hợp lệ.");
                }
                if (remaining < quantity) {
                    safeRollback(con);
                    return failNotify(player, "Hết hàng hoặc tồn kho toàn server không đủ (" + remaining + ").");
                }

                // 2) Khóa và kiểm tra giới hạn mua theo tài khoản
                int alreadyBought = 0;
                final String lockBuySql = "SELECT qty_bought FROM black_market_purchases "
                        + "WHERE cycle_id = ? AND slot_id = ? AND account_id = ? FOR UPDATE";
                try (PreparedStatement ps = con.prepareStatement(lockBuySql)) {
                    ps.setInt(1, cycleId);
                    ps.setInt(2, slotId);
                    ps.setInt(3, accountId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            alreadyBought = Math.max(0, rs.getInt("qty_bought"));
                        }
                    }
                }
                long nextBought = (long) alreadyBought + (long) quantity;
                if (limitPerAccount > 0 && nextBought > limitPerAccount) {
                    safeRollback(con);
                    return failNotify(player, "Bạn đã đạt giới hạn mua ô này (" + alreadyBought + "/" + limitPerAccount + ").");
                }

                // 3) Tính tổng chi phí & số lượng vật phẩm bằng long chống tràn
                long totalCost;
                long totalItemQtyLong;
                try {
                    totalCost = Math.multiplyExact(priceAmount, (long) quantity);
                    totalItemQtyLong = Math.multiplyExact((long) itemQty, (long) quantity);
                } catch (ArithmeticException overflow) {
                    safeRollback(con);
                    return failNotify(player, "Giá trị giao dịch vượt giới hạn an toàn.");
                }
                if (totalCost <= 0L || totalItemQtyLong <= 0L || totalItemQtyLong > Integer.MAX_VALUE) {
                    safeRollback(con);
                    return failNotify(player, "Giá trị giao dịch không hợp lệ.");
                }

                // 4) Tạo vật phẩm (khóa giao dịch opt 30) ngoài khóa player.inventory
                Item rewardItem = buildBoundItem(itemId, (int) totalItemQtyLong);
                if (rewardItem == null) {
                    safeRollback(con);
                    return failNotify(player, "Không tìm thấy mẫu vật phẩm #" + itemId + ".");
                }

                // 5) Kiểm tra số dư, ô trống & tạm giữ tiền trong khóa player.inventory (KHÔNG gọi JDBC trong khóa!)
                String preCheckErr = null;
                synchronized (player.inventory) {
                    String balanceErr = checkPlayerBalance(player, priceType, totalCost);
                    if (balanceErr != null) {
                        preCheckErr = balanceErr;
                    } else if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                        preCheckErr = "Hành trang cần ít nhất 1 ô trống.";
                    } else if (!deductPlayerBalance(player, priceType, totalCost)) {
                        preCheckErr = "Không đủ số dư để hoàn tất giao dịch.";
                    } else {
                        deducted = true;
                        deductedPriceType = priceType;
                        deductedAmount = totalCost;
                    }
                }
                if (preCheckErr != null) {
                    safeRollback(con);
                    return failNotify(player, preCheckErr);
                }

                // 6) Trừ tồn kho nguyên tử (bảo vệ remaining >= ?) NGOÀI khóa player.inventory
                final String decStockSql = "UPDATE black_market_stock SET remaining = remaining - ? "
                        + "WHERE cycle_id = ? AND slot_id = ? AND remaining >= ?";
                int updatedStock;
                try (PreparedStatement ps = con.prepareStatement(decStockSql)) {
                    ps.setInt(1, quantity);
                    ps.setInt(2, cycleId);
                    ps.setInt(3, slotId);
                    ps.setInt(4, quantity);
                    updatedStock = ps.executeUpdate();
                }
                if (updatedStock != 1) {
                    safeRollback(con);
                    boolean needTvInboxRefund = false;
                    synchronized (player.inventory) {
                        boolean refunded = refundPlayerBalance(player, deductedPriceType, deductedAmount);
                        deducted = false;
                        if (!refunded && deductedPriceType == PRICE_TV_457 && deductedAmount > 0L && deductedAmount <= Integer.MAX_VALUE) {
                            needTvInboxRefund = true;
                        }
                    }
                    if (needTvInboxRefund) {
                        enqueueTvRefundInbox(player, (int) deductedAmount);
                    }
                    return failNotify(player, "Tồn kho vừa được người chơi khác mua hết.");
                }

                // 7) Ghi nhận số lượng đã mua theo tài khoản
                final String upsertBuySql = "INSERT INTO black_market_purchases "
                        + "(cycle_id, slot_id, account_id, qty_bought) VALUES (?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE qty_bought = qty_bought + VALUES(qty_bought)";
                try (PreparedStatement ps = con.prepareStatement(upsertBuySql)) {
                    ps.setInt(1, cycleId);
                    ps.setInt(2, slotId);
                    ps.setInt(3, accountId);
                    ps.setInt(4, quantity);
                    ps.executeUpdate();
                }

                // 8) Commit giao dịch DB trước khi chạm túi đồ (tránh mutate io.param khi commit fail)
                con.commit();
                deducted = false;

                // 9) Tái chiếm khóa player.inventory để trao vật phẩm; nếu túi vừa bị lấp đầy -> gửi Hộp Thư Thưởng
                boolean granted;
                synchronized (player.inventory) {
                    granted = InventoryService.gI().addItemBag(player, rewardItem);
                }

                Service.gI().sendMoney(player);
                int finalRemaining = Math.max(0, remaining - quantity);
                int finalBought = (int) Math.min(Integer.MAX_VALUE, nextBought);
                if (!granted) {
                    Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
                    String deliveryRef = "BM_DELIVER:" + cycleId + ":" + slotId + ":" + player.id + ":" + System.nanoTime();
                    boolean enqueued = enqueueInboxDelivery(
                            accountId, pid, deliveryRef,
                            "Quà Chợ Đen: " + rewardItem.template.name,
                            itemId, (int) totalItemQtyLong, 0L, 0, 0
                    );
                    if (enqueued) {
                        String inboxMsg = "Mua thành công x" + totalItemQtyLong + " "
                                + rewardItem.template.name + " (túi đầy — đã gửi Hộp Thư Thưởng).";
                        Service.gI().sendThongBao(player, inboxMsg);
                        return new PurchaseResult(true, inboxMsg, finalRemaining, finalBought);
                    }
                    Logger.error("[BlackMarketService] CRITICAL: post-commit bag full & inbox enqueue failed player="
                            + player.id + " cycle=" + cycleId + " slot=" + slotId
                            + " item=" + itemId + " qty=" + totalItemQtyLong + " ref=" + deliveryRef + "\n");
                    String warnMsg = "Giao dịch đã trừ tiền nhưng túi đầy và lỗi Hộp Thư. Liên hệ Admin kèm mã: " + deliveryRef;
                    Service.gI().sendThongBao(player, warnMsg);
                    return new PurchaseResult(false, warnMsg, finalRemaining, finalBought);
                }

                InventoryService.gI().sendItemBags(player);
                String okMsg = "Mua thành công x" + totalItemQtyLong + " "
                        + rewardItem.template.name + " (đã khóa giao dịch).";
                Service.gI().sendThongBao(player, okMsg);
                return new PurchaseResult(true, okMsg, finalRemaining, finalBought);
            } catch (Exception e) {
                safeRollback(con);
                boolean needTvInboxRefundCatch = false;
                if (deducted) {
                    synchronized (player.inventory) {
                        boolean refunded = refundPlayerBalance(player, deductedPriceType, deductedAmount);
                        if (!refunded && deductedPriceType == PRICE_TV_457 && deductedAmount > 0L && deductedAmount <= Integer.MAX_VALUE) {
                            needTvInboxRefundCatch = true;
                        }
                    }
                }
                if (needTvInboxRefundCatch) {
                    enqueueTvRefundInbox(player, (int) deductedAmount);
                }
                Logger.logException(BlackMarketService.class, e,
                        "purchase failed player=" + player.id + " cycle=" + cycleId + " slot=" + slotId);
                return failNotify(player, "Lỗi giao dịch Chợ Đen, vui lòng thử lại.");
            } finally {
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
    }

    /**
     * Gửi vật phẩm/tiền bù qua hộp thư hợp nhất (13 tham số RewardInboxDAO).
     */
    public boolean enqueueInboxDelivery(int accountId, Integer playerId, String refKey,
            String title, int itemId, int qty, long gold, int gem, int ruby) {
        if (accountId <= 0 || refKey == null || refKey.trim().isEmpty()) {
            return false;
        }
        String optionsJson = itemId > 0 ? "[{\"id\":" + OPT_BOUND + ",\"param\":0}]" : null;
        long safeGold = Math.max(0L, Math.min(Inventory.LIMIT_GOLD, gold));
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
        return RewardInboxDAO.enqueueReward(
                accountId,
                playerId,
                "EVENT",
                refKey,
                title,
                itemId,
                qty,
                optionsJson,
                safeGold,
                Math.max(0, gem),
                Math.max(0, ruby),
                0,
                expiresAt
        );
    }

    // =========================================================================
    // Tiện ích thuế ký gửi động & phí đăng bán (Spec 02 §5.2 — long-safe)
    // =========================================================================

    public static long computeListingFee(int priceType, long grossAmount) {
        if (grossAmount <= 0L) {
            return 0L;
        }
        switch (priceType) {
            case PRICE_TV_457:
                return Math.max(1L, (grossAmount + 49L) / 50L);
            case PRICE_GOLD:
                return Math.max(1_000_000L, (Math.min(grossAmount, Inventory.LIMIT_GOLD) * 2L + 99L) / 100L);
            case PRICE_GEM:
            case PRICE_RUBY:
                return Math.max(10L, (grossAmount * 2L + 99L) / 100L);
            default:
                return 0L;
        }
    }

    public static int computeProgressiveTaxPct(int priceType, long grossAmount, int activeListingCount) {
        int base;
        switch (priceType) {
            case PRICE_TV_457:
                base = grossAmount > 500L ? CONSIGN_WHALE_TAX_PCT
                        : grossAmount > 50L ? CONSIGN_MID_TAX_PCT : CONSIGN_BASE_TAX_PCT;
                break;
            case PRICE_GOLD:
                base = grossAmount > 20_000_000_000L ? CONSIGN_WHALE_TAX_PCT
                        : grossAmount > 2_000_000_000L ? CONSIGN_MID_TAX_PCT : CONSIGN_BASE_TAX_PCT;
                break;
            case PRICE_GEM:
            case PRICE_RUBY:
                base = grossAmount > 10_000L ? CONSIGN_WHALE_TAX_PCT
                        : grossAmount > 1_000L ? CONSIGN_MID_TAX_PCT : CONSIGN_BASE_TAX_PCT;
                break;
            default:
                base = CONSIGN_BASE_TAX_PCT;
                break;
        }
        int extraListings = Math.max(0, activeListingCount - CONSIGN_EXTRA_LISTING_THRESHOLD);
        int totalPct = base + extraListings * CONSIGN_EXTRA_LISTING_PCT;
        return Math.min(CONSIGN_MAX_TAX_PCT, Math.max(CONSIGN_BASE_TAX_PCT, totalPct));
    }

    public static long computeNetProceeds(long grossAmount, int taxPct) {
        if (grossAmount <= 0L) {
            return 0L;
        }
        int clampedPct = Math.max(0, Math.min(CONSIGN_MAX_TAX_PCT, taxPct));
        long tax = (grossAmount * (long) clampedPct + 99L) / 100L; // ceiling chống lách thuế chia nhỏ
        return Math.max(0L, grossAmount - tax);
    }

    // =========================================================================
    // Balance & Item helpers (100% long-safe, 0 narrowing casts)
    // =========================================================================

    private static String checkPlayerBalance(Player player, int priceType, long totalCost) {
        switch (priceType) {
            case PRICE_GOLD:
                if (totalCost > Inventory.LIMIT_GOLD || player.inventory.gold < totalCost) {
                    return "Không đủ vàng (cần " + totalCost + " vàng).";
                }
                return null;
            case PRICE_GEM:
                if (totalCost > Integer.MAX_VALUE || player.inventory.gem < totalCost) {
                    return "Không đủ ngọc xanh (cần " + totalCost + ").";
                }
                return null;
            case PRICE_TV_457: {
                if (totalCost > Integer.MAX_VALUE) {
                    return "Số lượng thỏi vàng yêu cầu không hợp lệ.";
                }
                Item tv = InventoryService.gI().findItemBag(player, ConstItem.THOI_VANG);
                if (tv == null || tv.quantity < totalCost) {
                    return "Không đủ Thỏi vàng (cần " + totalCost + " thỏi).";
                }
                return null;
            }
            case PRICE_RUBY:
                if (totalCost > Integer.MAX_VALUE || player.inventory.ruby < totalCost) {
                    return "Không đủ hồng ngọc (cần " + totalCost + ").";
                }
                return null;
            default:
                return "Loại tiền tệ không được hỗ trợ.";
        }
    }

    private static boolean deductPlayerBalance(Player player, int priceType, long totalCost) {
        switch (priceType) {
            case PRICE_GOLD:
                if (totalCost <= 0L || totalCost > Inventory.LIMIT_GOLD || player.inventory.gold < totalCost) {
                    return false;
                }
                player.inventory.gold = Math.max(0L, player.inventory.gold - totalCost);
                return true;
            case PRICE_GEM:
                if (totalCost <= 0L || totalCost > Integer.MAX_VALUE || player.inventory.gem < totalCost) {
                    return false;
                }
                player.inventory.subGem((int) totalCost);
                return true;
            case PRICE_TV_457: {
                if (totalCost <= 0L || totalCost > Integer.MAX_VALUE) {
                    return false;
                }
                Item tv = InventoryService.gI().findItemBag(player, ConstItem.THOI_VANG);
                if (tv == null || tv.quantity < totalCost) {
                    return false;
                }
                InventoryService.gI().subQuantityItemsBag(player, tv, (int) totalCost);
                return true;
            }
            case PRICE_RUBY:
                if (totalCost <= 0L || totalCost > Integer.MAX_VALUE || player.inventory.ruby < totalCost) {
                    return false;
                }
                player.inventory.subRuby((int) totalCost);
                return true;
            default:
                return false;
        }
    }

    private static boolean refundPlayerBalance(Player player, int priceType, long amount) {
        if (player == null || player.inventory == null || amount <= 0L) {
            return true;
        }
        switch (priceType) {
            case PRICE_GOLD: {
                long next = player.inventory.gold + amount;
                player.inventory.gold = (next < 0L || next > Inventory.LIMIT_GOLD) ? Inventory.LIMIT_GOLD : next;
                return true;
            }
            case PRICE_GEM: {
                long next = (long) player.inventory.gem + amount;
                player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, next));
                return true;
            }
            case PRICE_TV_457: {
                if (amount <= Integer.MAX_VALUE) {
                    Item refundTv = buildPlainItem(ConstItem.THOI_VANG, (int) amount);
                    if (refundTv != null) {
                        return InventoryService.gI().addItemBag(player, refundTv);
                    }
                }
                return false;
            }
            case PRICE_RUBY: {
                long next = (long) player.inventory.ruby + amount;
                player.inventory.ruby = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, next));
                return true;
            }
            default:
                return true;
        }
    }

    private static void enqueueTvRefundInbox(Player player, int qty) {
        if (player == null || player.session == null || player.session.userId <= 0 || qty <= 0) {
            Logger.warning("[BlackMarketService] TV refund bag full and no valid session for player="
                    + (player != null ? player.id : -1) + " qty=" + qty + "\n");
            return;
        }
        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
        String refKey = "BM_REFUND:" + player.id + ":" + System.nanoTime();
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
        boolean ok = RewardInboxDAO.enqueueReward(
                player.session.userId, pid, "EVENT", refKey,
                "Hoàn trả Thỏi Vàng (Chợ Đen)",
                ConstItem.THOI_VANG, qty, null,
                0L, 0, 0, 0, expiresAt
        );
        if (!ok) {
            Logger.error("[BlackMarketService] CRITICAL: TV refund enqueue failed player="
                    + player.id + " qty=" + qty + " ref=" + refKey + "\n");
        } else {
            Logger.warning("[BlackMarketService] TV refund bag full -> queued inbox player="
                    + player.id + " qty=" + qty + "\n");
        }
    }

    private static Item buildPlainItem(int itemId, int quantity) {
        Template.ItemTemplate tpl = ItemService.gI().getTemplate(itemId);
        if (tpl == null) {
            return null;
        }
        Item item = new Item();
        item.template = tpl;
        item.quantity = Math.max(1, quantity);
        item.createTime = System.currentTimeMillis();
        item.content = item.getContent();
        item.info = item.getInfo();
        return item;
    }

    private static Item buildBoundItem(int itemId, int quantity) {
        Item item = buildPlainItem(itemId, quantity);
        if (item == null) {
            return null;
        }
        item.itemOptions.add(new Item.ItemOption(OPT_BOUND, 0));
        item.content = item.getContent();
        item.info = item.getInfo();
        return item;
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

    private static PurchaseResult failNotify(Player player, String msg) {
        if (player != null && !player.isBot && msg != null) {
            Service.gI().sendThongBao(player, msg);
        }
        return new PurchaseResult(false, msg, 0, 0);
    }
}
