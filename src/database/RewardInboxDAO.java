package database;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import item.Item;
import player.Inventory;
import player.Player;
import server.DBConnecter;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Hàng đợi hộp thư trao thưởng hợp nhất (Web <-> Game) trên bảng player_reward_inbox.
 * Mọi thao tác claim sử dụng atomic CAS PENDING -> PROCESSING -> CLAIMED và kiểm tra
 * chỗ trống hành trang trước khi trao vật phẩm để chống race-condition / mất quà / dupe.
 */
public final class RewardInboxDAO {

    public static final Set<String> VALID_SOURCES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "BATTLE_PASS", "CHECKIN", "QUEST", "REFERRAL", "WHEEL", "TOWER", "EVENT", "ADMIN",
            "NEWBIE_7DAY", "MENTOR", "VIP_MILESTONE", "GIFTCODE"
    )));

    private RewardInboxDAO() {
    }

    public static final class InboxEntry {
        public final long id;
        public final int accountId;
        public final Integer playerId;
        public final String source;
        public final String refKey;
        public final String title;
        public final int itemId;
        public final int qty;
        public final String optionsJson;
        public final long rewardGold;
        public final int rewardGem;
        public final int rewardRuby;
        public final int rewardSpin;
        public final String status;
        public final Timestamp createdAt;
        public final Timestamp expiresAt;

        public InboxEntry(long id, int accountId, Integer playerId, String source, String refKey,
                String title, int itemId, int qty, String optionsJson,
                long rewardGold, int rewardGem, int rewardRuby, int rewardSpin,
                String status, Timestamp createdAt, Timestamp expiresAt) {
            this.id = id;
            this.accountId = accountId;
            this.playerId = playerId;
            this.source = source;
            this.refKey = refKey;
            this.title = title;
            this.itemId = itemId;
            this.qty = qty;
            this.optionsJson = optionsJson;
            this.rewardGold = rewardGold;
            this.rewardGem = rewardGem;
            this.rewardRuby = rewardRuby;
            this.rewardSpin = rewardSpin;
            this.status = status;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
        }
    }

    public static boolean enqueueReward(int accountId, Integer playerId, String source, String refKey,
            String title, int itemId, int qty, String optionsJson,
            long rewardGold, int rewardGem, int rewardRuby, int rewardSpin, Timestamp expiresAt) {
        if (accountId <= 0 || refKey == null) {
            return false;
        }
        String safeRef = refKey.trim();
        if (safeRef.isEmpty() || safeRef.length() > 96) {
            return false;
        }
        String safeSource = (source != null && VALID_SOURCES.contains(source.trim().toUpperCase()))
                ? source.trim().toUpperCase()
                : "EVENT";
        String safeTitle = truncate(title != null && !title.trim().isEmpty() ? title.trim() : "Phần thưởng", 120);
        int safeItemId = itemId >= 0 ? itemId : -1;
        int safeQty = (safeItemId >= 0 && qty > 0) ? qty : 0;
        long safeGold = Math.max(0L, rewardGold);
        int safeGem = Math.max(0, rewardGem);
        int safeRuby = Math.max(0, rewardRuby);
        int safeSpin = Math.max(0, rewardSpin);

        final String sql = "INSERT IGNORE INTO player_reward_inbox "
                + "(account_id, player_id, source, ref_key, title, item_id, qty, options_json, "
                + "reward_gold, reward_gem, reward_ruby, reward_spin, status, expires_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            if (playerId != null && playerId > 0) {
                ps.setInt(2, playerId);
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, safeSource);
            ps.setString(4, safeRef);
            ps.setString(5, safeTitle);
            ps.setInt(6, safeItemId);
            ps.setInt(7, safeQty);
            if (optionsJson != null && !optionsJson.trim().isEmpty()) {
                ps.setString(8, optionsJson.trim());
            } else {
                ps.setNull(8, Types.VARCHAR);
            }
            ps.setLong(9, safeGold);
            ps.setInt(10, safeGem);
            ps.setInt(11, safeRuby);
            ps.setInt(12, safeSpin);
            if (expiresAt != null) {
                ps.setTimestamp(13, expiresAt);
            } else {
                ps.setNull(13, Types.TIMESTAMP);
            }
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.enqueueReward error: " + e.getMessage() + "\n");
            return false;
        }
    }

    public static List<InboxEntry> listPendingByAccount(int accountId, long playerId, int limit) {
        List<InboxEntry> result = new ArrayList<>();
        if (accountId <= 0) {
            return result;
        }
        int safeLimit = Math.max(1, Math.min(100, limit));
        final String sql = "SELECT id, account_id, player_id, source, ref_key, title, item_id, qty, options_json, "
                + "reward_gold, reward_gem, reward_ruby, reward_spin, status, created_at, expires_at "
                + "FROM player_reward_inbox "
                + "WHERE account_id = ? AND (player_id IS NULL OR player_id = ?) "
                + "AND status = 'PENDING' AND (expires_at IS NULL OR expires_at > NOW()) "
                + "ORDER BY id ASC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setLong(2, playerId);
            ps.setInt(3, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int pidRaw = rs.getInt("player_id");
                    Integer pid = rs.wasNull() ? null : pidRaw;
                    result.add(new InboxEntry(
                            rs.getLong("id"),
                            rs.getInt("account_id"),
                            pid,
                            rs.getString("source"),
                            rs.getString("ref_key"),
                            rs.getString("title"),
                            rs.getInt("item_id"),
                            rs.getInt("qty"),
                            rs.getString("options_json"),
                            rs.getLong("reward_gold"),
                            rs.getInt("reward_gem"),
                            rs.getInt("reward_ruby"),
                            rs.getInt("reward_spin"),
                            rs.getString("status"),
                            rs.getTimestamp("created_at"),
                            rs.getTimestamp("expires_at")
                    ));
                }
            }
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.listPendingByAccount error: " + e.getMessage() + "\n");
        }
        return result;
    }

    public static int countPending(int accountId, long playerId) {
        if (accountId <= 0) {
            return 0;
        }
        final String sql = "SELECT COUNT(*) FROM player_reward_inbox "
                + "WHERE account_id = ? AND (player_id IS NULL OR player_id = ?) "
                + "AND status = 'PENDING' AND (expires_at IS NULL OR expires_at > NOW())";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setLong(2, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.countPending error: " + e.getMessage() + "\n");
        }
        return 0;
    }

    public static boolean tryMarkProcessing(long inboxId, int accountId) {
        if (inboxId <= 0 || accountId <= 0) {
            return false;
        }
        final String sql = "UPDATE player_reward_inbox SET status = 'PROCESSING' "
                + "WHERE id = ? AND account_id = ? AND status = 'PENDING' "
                + "AND (expires_at IS NULL OR expires_at > NOW())";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, inboxId);
            ps.setInt(2, accountId);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.tryMarkProcessing error: " + e.getMessage() + "\n");
            return false;
        }
    }

    public static boolean markClaimed(long inboxId, long playerId) {
        if (inboxId <= 0) {
            return false;
        }
        final String sql = "UPDATE player_reward_inbox "
                + "SET status = 'CLAIMED', player_id = ?, claimed_at = NOW(), error_msg = NULL "
                + "WHERE id = ? AND status = 'PROCESSING'";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            ps.setLong(2, inboxId);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.markClaimed error: " + e.getMessage() + "\n");
            return false;
        }
    }

    public static boolean releaseToPending(long inboxId, String errorMsg) {
        if (inboxId <= 0) {
            return false;
        }
        final String sql = "UPDATE player_reward_inbox SET status = 'PENDING', error_msg = ? "
                + "WHERE id = ? AND status = 'PROCESSING'";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (errorMsg != null && !errorMsg.isEmpty()) {
                ps.setString(1, truncate(errorMsg, 255));
            } else {
                ps.setNull(1, Types.VARCHAR);
            }
            ps.setLong(2, inboxId);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.releaseToPending error: " + e.getMessage() + "\n");
            return false;
        }
    }

    public static int expireOldEntries() {
        final String sql = "UPDATE player_reward_inbox SET status = 'EXPIRED' "
                + "WHERE status = 'PENDING' AND expires_at IS NOT NULL AND expires_at <= NOW()";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.expireOldEntries error: " + e.getMessage() + "\n");
            return 0;
        }
    }

    /**
     * Trả thưởng an toàn từ player_reward_inbox cho người chơi đang online.
     * Đồng bộ trên player.inventory (khớp WebAdminApiHandler.player_buff_item).
     */
    public static int claimAllForPlayer(Player player, int maxItems) {
        if (player == null || !player.isPl() || player.session == null || player.inventory == null) {
            return 0;
        }
        final int accountId = player.session.userId;
        if (accountId <= 0) {
            return 0;
        }
        int safeMax = Math.max(1, Math.min(50, maxItems));
        List<InboxEntry> entries = listPendingByAccount(accountId, player.id, safeMax);
        if (entries.isEmpty()) {
            return 0;
        }

        int claimedCount = 0;
        boolean bagChanged = false;
        boolean moneyChanged = false;
        boolean bagFullNotified = false;
        boolean goldFullNotified = false;

        for (InboxEntry entry : entries) {
            boolean hasItem = entry.itemId >= 0 && entry.qty > 0;
            boolean skipBagFull = false;
            boolean skipGoldFull = false;
            synchronized (player.inventory) {
                if (hasItem && InventoryService.gI().getCountEmptyBag(player) < 1) {
                    skipBagFull = true;
                } else if (entry.rewardGold > 0L && (Inventory.LIMIT_GOLD - player.inventory.gold) < entry.rewardGold) {
                    skipGoldFull = true;
                }
            }
            if (skipBagFull) {
                if (!bagFullNotified) {
                    Service.gI().sendThongBao(player, "Hành trang đầy, vui lòng chừa chỗ rồi mở lại Hộp Quà.");
                    bagFullNotified = true;
                }
                continue;
            }
            if (skipGoldFull) {
                if (!goldFullNotified) {
                    Service.gI().sendThongBao(player, "Vàng đã gần đạt giới hạn, vui lòng tiêu bớt rồi mở lại Hộp Quà.");
                    goldFullNotified = true;
                }
                continue;
            }

            if (!tryMarkProcessing(entry.id, accountId)) {
                continue;
            }
            boolean spinGranted = false;
            boolean inMemoryGranted = false;
            try {
                Item item = null;
                if (hasItem) {
                    item = buildItemFromEntry(entry);
                    if (item == null || !item.isNotNullItem()) {
                        releaseToPending(entry.id, "Invalid item template: " + entry.itemId);
                        continue;
                    }
                }

                // Grant spin FIRST (DB call outside inventory lock) so failure leaves inventory untouched.
                if (entry.rewardSpin > 0) {
                    if (!addAccountSpin(accountId, entry.rewardSpin)) {
                        releaseToPending(entry.id, "addAccountSpin returned false");
                        continue;
                    }
                    spinGranted = true;
                }

                boolean addItemFailed = false;
                boolean goldFullAfterLock = false;
                synchronized (player.inventory) {
                    if (entry.rewardGold > 0L && (Inventory.LIMIT_GOLD - player.inventory.gold) < entry.rewardGold) {
                        goldFullAfterLock = true;
                    } else if (hasItem) {
                        if (!InventoryService.gI().addItemBag(player, item)) {
                            addItemFailed = true;
                        } else {
                            bagChanged = true;
                            inMemoryGranted = true;
                        }
                    }

                    if (!goldFullAfterLock && !addItemFailed) {
                        if (entry.rewardGold > 0L) {
                            long room = Inventory.LIMIT_GOLD - player.inventory.gold;
                            if (room > 0L) {
                                player.inventory.gold += Math.min(room, entry.rewardGold);
                                moneyChanged = true;
                                inMemoryGranted = true;
                            }
                        }
                        if (entry.rewardGem > 0) {
                            player.inventory.gem = (int) Math.min(Integer.MAX_VALUE,
                                    (long) player.inventory.gem + entry.rewardGem);
                            moneyChanged = true;
                            inMemoryGranted = true;
                        }
                        if (entry.rewardRuby > 0) {
                            player.inventory.ruby = (int) Math.min(Integer.MAX_VALUE,
                                    (long) player.inventory.ruby + entry.rewardRuby);
                            moneyChanged = true;
                            inMemoryGranted = true;
                        }
                    }
                }

                if (goldFullAfterLock) {
                    if (spinGranted) {
                        Logger.error("[RECONCILE-CRITICAL] RewardInboxDAO: spin granted before gold-limit race!"
                                + " playerId=" + player.id + " accountId=" + accountId + " rewardId=" + entry.id
                                + " spin=" + entry.rewardSpin + "\n");
                    } else {
                        releaseToPending(entry.id, "gold limit reached");
                    }
                    if (!goldFullNotified) {
                        Service.gI().sendThongBao(player, "Vàng đã gần đạt giới hạn, vui lòng tiêu bớt rồi mở lại Hộp Quà.");
                        goldFullNotified = true;
                    }
                    continue;
                }
                if (addItemFailed) {
                    if (spinGranted) {
                        Logger.error("[RECONCILE-CRITICAL] RewardInboxDAO: spin granted before addItemBag failed!"
                                + " playerId=" + player.id + " accountId=" + accountId + " rewardId=" + entry.id
                                + " spin=" + entry.rewardSpin + " itemId=" + entry.itemId + "\n");
                    } else {
                        releaseToPending(entry.id, "addItemBag returned false");
                    }
                    if (!bagFullNotified) {
                        Service.gI().sendThongBao(player, "Hành trang đầy, vui lòng chừa chỗ rồi mở lại Hộp Quà.");
                        bagFullNotified = true;
                    }
                    continue;
                }

                if (spinGranted && player.session != null) {
                    player.session.luotquay = (int) Math.min(Integer.MAX_VALUE,
                            (long) player.session.luotquay + entry.rewardSpin);
                }

                if (markClaimed(entry.id, player.id)) {
                    claimedCount++;
                } else if (markClaimed(entry.id, player.id)) {
                    Logger.warning("RewardInboxDAO: markClaimed succeeded on retry for id=" + entry.id
                            + " playerId=" + player.id + "\n");
                    claimedCount++;
                } else {
                    Logger.error("[RECONCILE-CRITICAL] RewardInboxDAO: failed to mark CLAIMED after retry & grant!"
                            + " playerId=" + player.id
                            + " accountId=" + accountId
                            + " rewardId=" + entry.id
                            + " source=" + entry.source
                            + " refKey=" + entry.refKey
                            + " itemId=" + entry.itemId
                            + " qty=" + entry.qty
                            + " gold=" + entry.rewardGold
                            + " gem=" + entry.rewardGem
                            + " ruby=" + entry.rewardRuby
                            + " spin=" + entry.rewardSpin
                            + " options=" + entry.optionsJson + "\n");
                }
            } catch (Exception ex) {
                Logger.error("RewardInboxDAO.claimAllForPlayer id=" + entry.id + " error: " + ex.getMessage() + "\n");
                if (!spinGranted && !inMemoryGranted) {
                    releaseToPending(entry.id, ex.getMessage());
                } else {
                    Logger.error("[RECONCILE-CRITICAL] RewardInboxDAO: exception after partial grant for id="
                            + entry.id + " playerId=" + player.id + " spinGranted=" + spinGranted
                            + " inMemoryGranted=" + inMemoryGranted + "\n");
                }
            }
        }

        if (bagChanged) {
            InventoryService.gI().sendItemBags(player);
        }
        if (moneyChanged) {
            Service.gI().sendMoney(player);
        }
        if (claimedCount > 0 || bagChanged || moneyChanged) {
            PlayerDAO.updatePlayer(player);
        }
        if (claimedCount > 0) {
            Service.gI().sendThongBao(player, "Bạn đã nhận " + claimedCount + " phần quà từ Hộp Thư.");
        }
        return claimedCount;
    }

    private static Item buildItemFromEntry(InboxEntry entry) {
        if (entry.itemId < 0 || entry.itemId > Short.MAX_VALUE || entry.qty <= 0) {
            return null;
        }
        Item item = ItemService.gI().createNewItem((short) entry.itemId, entry.qty);
        if (item == null || item.template == null) {
            return null;
        }
        if (entry.optionsJson != null && !entry.optionsJson.trim().isEmpty()) {
            try {
                JsonElement root = new JsonParser().parse(entry.optionsJson);
                if (root.isJsonArray()) {
                    JsonArray arr = root.getAsJsonArray();
                    for (JsonElement el : arr) {
                        if (el == null) {
                            continue;
                        }
                        if (el.isJsonArray()) {
                            JsonArray pair = el.getAsJsonArray();
                            if (pair.size() >= 2) {
                                int optId = pair.get(0).getAsInt();
                                int param = pair.get(1).getAsInt();
                                Item.ItemOption opt = new Item.ItemOption(optId, param);
                                if (opt.optionTemplate != null) {
                                    item.itemOptions.add(opt);
                                }
                            }
                        } else if (el.isJsonObject()) {
                            JsonObject obj = el.getAsJsonObject();
                            int optId = obj.has("id") ? obj.get("id").getAsInt()
                                    : (obj.has("option_id") ? obj.get("option_id").getAsInt() : -1);
                            int param = obj.has("param") ? obj.get("param").getAsInt() : 0;
                            if (optId >= 0) {
                                Item.ItemOption opt = new Item.ItemOption(optId, param);
                                if (opt.optionTemplate != null) {
                                    item.itemOptions.add(opt);
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Logger.warning("RewardInboxDAO invalid options_json for id=" + entry.id + ": " + e.getMessage() + "\n");
            }
        }
        return item;
    }

    private static boolean addAccountSpin(int accountId, int delta) {
        if (accountId <= 0 || delta <= 0) {
            return false;
        }
        final String sql = "UPDATE account SET luotquay = luotquay + ? WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, accountId);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("RewardInboxDAO.addAccountSpin error: " + e.getMessage() + "\n");
            return false;
        }
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
