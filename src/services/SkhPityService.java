package services;

import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.concurrent.ConcurrentHashMap;
import player.Player;
import server.DBConnecter;
import utils.Logger;
import utils.Util;

/**
 * Dịch vụ Bảo Hiểm & Đổi Mảnh Set Thần Hủy Diệt (SKH Pity — Option 251).
 * Được bảo vệ bởi cờ {@link EventManager#FEATURE_RETENTION_HUB}.
 *
 * <p>Hiệu chỉnh (d2) theo Spec 05 §2.2 & mô phỏng Monte-Carlo #125:
 * <ul>
 *   <li>Tỷ lệ gốc: 12%</li>
 *   <li>Soft Pity: từ lượt trượt thứ 11 cộng +10% mỗi lượt</li>
 *   <li>Hard Pity: lượt thứ 15 đảm bảo 100% ra Option 251</li>
 *   <li>Tái chế: mỗi lần trượt +1 mảnh (tích 25 mảnh đổi 1 Rương Chọn SKH Hủy Diệt 1910 khóa opt 30)</li>
 * </ul>
 * Bảng DB: {@code skh_pity_tracker}.
 */
public class SkhPityService {

    private static SkhPityService instance;

    public static SkhPityService gI() {
        if (instance == null) {
            instance = new SkhPityService();
        }
        return instance;
    }

    public static final String SET_GROUP_THD = "THD_251";
    public static final int BASE_RATE_PCT = 12;
    public static final int SOFT_PITY_START_MISS = 10; // từ lượt thứ 11 (miss_count >= 10)
    public static final int SOFT_PITY_STEP_PCT = 10;
    public static final int HARD_PITY_MISSES = 15;     // lượt thứ 15 đảm bảo 100%
    public static final int SHARDS_PER_CHEST = 25;

    public static final short ITEM_SHARD_HD = 1909;
    public static final short ITEM_SKH_SELECT_CHEST = 1910;

    private final ConcurrentHashMap<Long, Object> playerLocks = new ConcurrentHashMap<>();

    private SkhPityService() {
    }

    public Object lockForPlayer(long playerId) {
        return playerLocks.computeIfAbsent(playerId, k -> new Object());
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_RETENTION_HUB;
    }

    public static final class PitySnapshot {
        public final long playerId;
        public final String setGroup;
        public final int missCount;
        public final int shardCount;
        public final int totalOpened;
        public final int nextChancePct;

        public PitySnapshot(long playerId, String setGroup, int missCount,
                int shardCount, int totalOpened, int nextChancePct) {
            this.playerId = playerId;
            this.setGroup = setGroup;
            this.missCount = missCount;
            this.shardCount = shardCount;
            this.totalOpened = totalOpened;
            this.nextChancePct = nextChancePct;
        }
    }

    /**
     * Tính tỷ lệ % thực tế cho lần mở tiếp theo dựa trên số lần trượt hiện tại.
     */
    public static int computeEffectiveChancePct(int currentMissCount) {
        int safeMiss = Math.max(0, currentMissCount);
        if (safeMiss + 1 >= HARD_PITY_MISSES) {
            return 100;
        }
        if (safeMiss < SOFT_PITY_START_MISS) {
            return BASE_RATE_PCT;
        }
        int bonusSteps = (safeMiss - SOFT_PITY_START_MISS) + 1;
        return Math.min(100, BASE_RATE_PCT + (bonusSteps * SOFT_PITY_STEP_PCT));
    }

    public PitySnapshot getOrLoad(long playerId, String setGroup) {
        if (!isEnabled() || playerId <= 0) {
            return new PitySnapshot(playerId, safeGroup(setGroup), 0, 0, 0, BASE_RATE_PCT);
        }
        String group = safeGroup(setGroup);
        String sql = "SELECT miss_count, shard_count, total_opened FROM skh_pity_tracker "
                + "WHERE player_id = ? AND set_group = ?";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            ps.setString(2, group);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int miss = Math.max(0, rs.getInt("miss_count"));
                    int shards = Math.max(0, rs.getInt("shard_count"));
                    int opened = Math.max(0, rs.getInt("total_opened"));
                    return new PitySnapshot(playerId, group, miss, shards, opened, computeEffectiveChancePct(miss));
                }
            }
        } catch (Exception e) {
            Logger.logException(SkhPityService.class, e, "getOrLoad failed for player " + playerId);
        }
        return new PitySnapshot(playerId, group, 0, 0, 0, BASE_RATE_PCT);
    }

    /**
     * Quay xác suất trúng Option 251 (Set Thần Hủy Diệt) có áp dụng Soft/Hard Pity.
     * Khi cờ {@code FEATURE_RETENTION_HUB} tắt, fallback về tỷ lệ gốc 12% không ghi DB.
     */
    public boolean rollSkhOption251(Player player, String setGroup) {
        if (player == null) {
            return false;
        }
        if (!isEnabled()) {
            return Util.isTrue(BASE_RATE_PCT, 100);
        }
        String group = safeGroup(setGroup);
        synchronized (lockForPlayer(player.id)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    ensureRow(con, player.id, group);
                    int miss = 0;
                    int shards = 0;
                    int opened = 0;
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT miss_count, shard_count, total_opened FROM skh_pity_tracker "
                            + "WHERE player_id = ? AND set_group = ? FOR UPDATE")) {
                        ps.setLong(1, player.id);
                        ps.setString(2, group);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                miss = Math.max(0, rs.getInt("miss_count"));
                                shards = Math.max(0, rs.getInt("shard_count"));
                                opened = Math.max(0, rs.getInt("total_opened"));
                            }
                        }
                    }

                    int chance = computeEffectiveChancePct(miss);
                    boolean hit = (chance >= 100) || (Util.nextInt(100) < chance);

                    int nextMiss = hit ? 0 : (miss + 1);
                    int nextShards = hit ? shards : (shards + 1);
                    int nextOpened = opened + 1;

                    try (PreparedStatement up = con.prepareStatement(
                            "UPDATE skh_pity_tracker SET miss_count = ?, shard_count = ?, total_opened = ?, updated_at = ? "
                            + "WHERE player_id = ? AND set_group = ?")) {
                        up.setInt(1, nextMiss);
                        up.setInt(2, nextShards);
                        up.setInt(3, nextOpened);
                        up.setLong(4, System.currentTimeMillis());
                        up.setLong(5, player.id);
                        up.setString(6, group);
                        up.executeUpdate();
                    }

                    con.commit();
                    return hit;
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
            } catch (Exception e) {
                Logger.logException(SkhPityService.class, e, "rollSkhOption251 failed for player " + player.id);
                return Util.isTrue(BASE_RATE_PCT, 100);
            }
        }
    }

    /**
     * Đổi 25 mảnh bảo hiểm (trong {@code skh_pity_tracker.shard_count}) lấy 1 Rương Chọn SKH Hủy Diệt (1910, khóa opt 30).
     */
    public boolean exchangeShardsForChest(Player player, String setGroup) {
        if (player == null || player.inventory == null) {
            return false;
        }
        if (!isEnabled()) {
            Service.gI().sendThongBao(player, "Tính năng Bảo Hiểm SKH hiện chưa mở!");
            return false;
        }
        String group = safeGroup(setGroup);

        synchronized (lockForPlayer(player.id)) {
            synchronized (player.inventory) {
                if (InventoryService.gI().getCountEmptyBag(player) <= 0) {
                    Service.gI().sendThongBao(player, "Bạn cần chừa ít nhất 1 ô trống trong hành trang!");
                    return false;
                }
            }

            // Trừ mảnh nguyên tử trong DB NGOÀI synchronized (player.inventory)
            boolean shardsDeducted = false;
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    ensureRow(con, player.id, group);
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE skh_pity_tracker SET shard_count = shard_count - ?, updated_at = ? "
                            + "WHERE player_id = ? AND set_group = ? AND shard_count >= ?")) {
                        ps.setInt(1, SHARDS_PER_CHEST);
                        ps.setLong(2, System.currentTimeMillis());
                        ps.setLong(3, player.id);
                        ps.setString(4, group);
                        ps.setInt(5, SHARDS_PER_CHEST);
                        if (ps.executeUpdate() != 1) {
                            con.rollback();
                            Service.gI().sendThongBao(player, "Bạn cần đủ " + SHARDS_PER_CHEST + " mảnh bảo hiểm để đổi rương!");
                            return false;
                        }
                    }
                    con.commit();
                    shardsDeducted = true;
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
            } catch (Exception e) {
                Logger.logException(SkhPityService.class, e, "exchangeShardsForChest failed for player " + player.id);
                return false;
            }

            if (!shardsDeducted) {
                return false;
            }

            Item chest = ItemService.gI().createNewItem(ITEM_SKH_SELECT_CHEST, 1);
            boolean addedToBag = false;
            if (chest != null) {
                chest.itemOptions.add(new Item.ItemOption(30, 1)); // Khóa giao dịch
                synchronized (player.inventory) {
                    addedToBag = InventoryService.gI().addItemBag(player, chest);
                    if (addedToBag) {
                        InventoryService.gI().sendItemBags(player);
                    }
                }
            }
            if (addedToBag) {
                Service.gI().sendThongBao(player, "Đã đổi " + SHARDS_PER_CHEST + " mảnh lấy 1 Rương Chọn SKH Hủy Diệt (khóa)!");
                return true;
            }

            // Túi đầy đột xuất hoặc không tạo được rương: gửi qua Hộp Thư, lỗi thì hoàn mảnh
            if (player.session != null && player.session.userId > 0) {
                Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
                String refKey = "SKH_CHEST:" + player.id + ":" + System.nanoTime();
                Timestamp exp = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
                boolean enqueued = RewardInboxDAO.enqueueReward(
                        player.session.userId, pid, "EVENT", refKey,
                        "Rương Chọn SKH Hủy Diệt (đổi mảnh)",
                        ITEM_SKH_SELECT_CHEST, 1, "[[30,1]]",
                        0L, 0, 0, 0, exp
                );
                if (enqueued) {
                    Service.gI().sendThongBao(player, "Hành trang đầy! Rương Chọn SKH Hủy Diệt (khóa) đã được gửi vào Hộp Thư!");
                    return true;
                }
            }

            boolean refunded = grantShards(player.id, group, SHARDS_PER_CHEST);
            Logger.error("[SkhPityService] CRITICAL: chest grant & inbox failed player=" + player.id
                    + " refunded=" + refunded + "\n");
            Service.gI().sendThongBao(player, refunded
                    ? "Không thể trao rương lúc này, đã hoàn lại " + SHARDS_PER_CHEST + " mảnh bảo hiểm!"
                    : "Lỗi trao rương bảo hiểm, vui lòng liên hệ Admin!");
            return false;
        }
    }

    /**
     * Cộng mảnh bảo hiểm trực tiếp (an toàn nguyên tử).
     */
    public boolean grantShards(long playerId, String setGroup, int amount) {
        if (!isEnabled() || playerId <= 0 || amount <= 0) {
            return false;
        }
        String group = safeGroup(setGroup);
        String sql = "INSERT INTO skh_pity_tracker (player_id, set_group, miss_count, shard_count, total_opened, updated_at) "
                + "VALUES (?, ?, 0, ?, 0, ?) "
                + "ON DUPLICATE KEY UPDATE shard_count = shard_count + VALUES(shard_count), updated_at = VALUES(updated_at)";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            ps.setString(2, group);
            ps.setInt(3, amount);
            ps.setLong(4, System.currentTimeMillis());
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            Logger.logException(SkhPityService.class, e, "grantShards failed for player " + playerId);
            return false;
        }
    }

    public String formatStatus(Player player, String setGroup) {
        if (player == null) {
            return "";
        }
        PitySnapshot snap = getOrLoad(player.id, setGroup);
        return "Bảo hiểm SKH (" + snap.setGroup + "): Gốc " + BASE_RATE_PCT + "%"
                + " | Trượt: " + snap.missCount + "/" + HARD_PITY_MISSES
                + " | Tỷ lệ kế tiếp: " + snap.nextChancePct + "%"
                + " | Mảnh tích lũy: " + snap.shardCount + "/" + SHARDS_PER_CHEST;
    }

    private void ensureRow(Connection con, long playerId, String group) throws Exception {
        try (PreparedStatement ins = con.prepareStatement(
                "INSERT IGNORE INTO skh_pity_tracker (player_id, set_group, miss_count, shard_count, total_opened, updated_at) "
                + "VALUES (?, ?, 0, 0, 0, ?)")) {
            ins.setLong(1, playerId);
            ins.setString(2, group);
            ins.setLong(3, System.currentTimeMillis());
            ins.executeUpdate();
        }
    }

    private static String safeGroup(String setGroup) {
        if (setGroup == null || setGroup.trim().isEmpty()) {
            return SET_GROUP_THD;
        }
        String trimmed = setGroup.trim();
        return trimmed.length() > 16 ? trimmed.substring(0, 16) : trimmed;
    }
}
