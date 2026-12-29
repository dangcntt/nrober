package services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.RewardInboxDAO;
import database.SecurityAuditDAO;
import event.EventManager;
import player.Inventory;
import player.Player;
import server.DBConnecter;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dich vu Moc VIP Dao Duc phi-P2W (FEATURE_VIP_MILESTONES) & So cai wallet_ledger.
 * - Tuan thu kinh te S2b: 0 Thoi vang (457), 0 vang tho, 100% opt 30, qua gui qua RewardInboxDAO.
 * - Ho tro giao dich atomic VND kem wallet_ledger append-only (khac phuc MON-01/MON-02/SEC-04).
 * - Kiem tra chargeback_cases de dong bang giao dich / thu hoi moc VIP (khong reset am tien am tham).
 * - Tuong thich Gson 2.8.2 (new JsonParser().parse(...)).
 */
public final class VipMilestoneService {

    private static final VipMilestoneService INSTANCE = new VipMilestoneService();

    public static VipMilestoneService gI() {
        return INSTANCE;
    }

    // Items & Badges allocated in Sprint 9 (doc 16_ + draft_sprint9_perf_newbie_monetize.sql)
    public static final int ITEM_VIP_AURA_1 = 1984;
    public static final int ITEM_VIP_AURA_2 = 1985;
    public static final int ITEM_VIP_AURA_3 = 1986;
    public static final int ITEM_BAG_EXPAND_10 = 1987;
    public static final int ITEM_AUTO_PICKUP_30D = 1988;
    public static final int ITEM_THOI_VANG = 457;

    public static final int BADGE_SPONSOR_BRONZE = 37;
    public static final int BADGE_SPONSOR_SILVER = 38;
    public static final int BADGE_SPONSOR_GOLD = 39;
    public static final int BADGE_COSMIC_AURA = 40;
    public static final int OPT_KHONG_GIAO_DICH = 30;

    private static final long CONFIG_CACHE_TTL_MS = 60_000L;
    private static final long INBOX_EXPIRE_MS = 60L * 24L * 3600L * 1000L;
    private static final long DAY_MS = 24L * 3600L * 1000L;

    private volatile List<MilestoneConfig> configCache = Collections.emptyList();
    private volatile long configLoadedAt = 0L;

    // Server-side QoL auto-pickup state (Zero-Rebuild: no client packet changes), lazy-loaded from DB claims on cache miss
    private final ConcurrentHashMap<Integer, Long> autoPickupUntilMs = new ConcurrentHashMap<>();

    private VipMilestoneService() {
    }

    public static final class MilestoneConfig {
        public final int milestoneId;
        public final String tierCode;
        public final String title;
        public final long thresholdVnd;
        public final int rewardGem;
        public final int badgeId;
        public final int autoPickupDays;
        public final int bagExpandSlots;
        public final String itemsJson;
        public final int sortOrder;

        public MilestoneConfig(int milestoneId, String tierCode, String title, long thresholdVnd,
                int rewardGem, int badgeId, int autoPickupDays, int bagExpandSlots,
                String itemsJson, int sortOrder) {
            this.milestoneId = milestoneId;
            this.tierCode = tierCode;
            this.title = title;
            this.thresholdVnd = thresholdVnd;
            this.rewardGem = rewardGem;
            this.badgeId = badgeId;
            this.autoPickupDays = autoPickupDays;
            this.bagExpandSlots = bagExpandSlots;
            this.itemsJson = itemsJson == null ? "[]" : itemsJson;
            this.sortOrder = sortOrder;
        }
    }

    public static final class ServiceResult {
        public final boolean ok;
        public final String message;

        public ServiceResult(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    // =========================================================================
    // VIP MILESTONE CLAIMS
    // =========================================================================

    public ServiceResult claimMilestone(Player player, int milestoneId) {
        if (!EventManager.FEATURE_VIP_MILESTONES) {
            return new ServiceResult(false, "Tính năng Mốc VIP Hào Quang hiện chưa mở.");
        }
        if (!isValidRealPlayer(player) || milestoneId <= 0) {
            return new ServiceResult(false, "Yêu cầu không hợp lệ.");
        }
        MilestoneConfig cfg = findMilestoneConfig(milestoneId);
        if (cfg == null) {
            return new ServiceResult(false, "Mốc VIP không tồn tại hoặc đang tạm khóa.");
        }

        int accountId = player.session.userId;
        int playerId = safePlayerId(player.id);
        String refKey = "VIPM:" + accountId + ":T" + milestoneId;

        Connection con = null;
        long authoritativeTongnap;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            if (hasActiveChargebackFreeze(con, accountId)) {
                con.rollback();
                return new ServiceResult(false, "Tài khoản đang bị đóng băng do khiếu nại hoàn tiền.");
            }

            // Read authoritative lifetime tongnap from account (bonus excluded by wallet_ledger rules)
            final String accSql = "SELECT tongnap, ban FROM account WHERE id = ? FOR UPDATE";
            try (PreparedStatement ps = con.prepareStatement(accSql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ServiceResult(false, "Không tìm thấy tài khoản.");
                    }
                    if (rs.getInt("ban") != 0) {
                        con.rollback();
                        return new ServiceResult(false, "Tài khoản đang bị khóa.");
                    }
                    authoritativeTongnap = rs.getLong("tongnap");
                }
            }

            if (authoritativeTongnap < cfg.thresholdVnd) {
                con.rollback();
                return new ServiceResult(false, "Cần tích lũy nạp tối thiểu "
                        + cfg.thresholdVnd + "đ để mở mốc [" + cfg.title + "].");
            }

            final String insClaim = "INSERT IGNORE INTO vip_milestone_claims "
                    + "(account_id, player_id, milestone_id, tongnap_snapshot, inbox_ref_key, status) "
                    + "VALUES (?, ?, ?, ?, ?, 'CLAIMED')";
            try (PreparedStatement ins = con.prepareStatement(insClaim)) {
                ins.setInt(1, accountId);
                ins.setInt(2, playerId);
                ins.setInt(3, milestoneId);
                ins.setLong(4, authoritativeTongnap);
                ins.setString(5, refKey);
                if (ins.executeUpdate() != 1) {
                    con.rollback();
                    return new ServiceResult(false, "Bạn đã nhận mốc VIP [" + cfg.title + "] rồi.");
                }
            }

            con.commit();
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[VipMilestoneService] claimMilestone error: " + e.getMessage() + "\n");
            return new ServiceResult(false, "Lỗi hệ thống khi nhận mốc VIP.");
        } finally {
            safeClose(con);
        }

        // Enqueue rewards into unified inbox (strictly 0 TV 457 & 100% opt 30)
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + INBOX_EXPIRE_MS);
        int enqueuedOk = 0;
        int enqueueFailed = 0;
        if (cfg.rewardGem > 0) {
            String gemRef = refKey + ":GEM";
            if (RewardInboxDAO.enqueueReward(accountId, playerId, "VIP_MILESTONE", gemRef,
                    "Mốc VIP: " + cfg.title, -1, 0, null,
                    0L, cfg.rewardGem, 0, 0, expiresAt)) {
                enqueuedOk++;
            } else {
                enqueueFailed++;
                Logger.error("[VipMilestoneService] CRITICAL: enqueueReward gem failed acc=" + accountId
                        + " milestone=" + milestoneId + " ref=" + gemRef + "\n");
            }
        }
        int partIdx = 0;
        try {
            JsonElement parsed = new JsonParser().parse(cfg.itemsJson);
            if (parsed != null && parsed.isJsonArray()) {
                JsonArray arr = parsed.getAsJsonArray();
                for (JsonElement el : arr) {
                    if (el == null || !el.isJsonObject()) {
                        continue;
                    }
                    JsonObject obj = el.getAsJsonObject();
                    int itemId = obj.has("id") ? obj.get("id").getAsInt() : -1;
                    int qty = obj.has("qty") ? obj.get("qty").getAsInt() : 1;
                    // Ethical S2b rule: strictly ZERO Thoi Vang (457) in VIP milestones
                    if (itemId < 0 || itemId == ITEM_THOI_VANG || qty <= 0) {
                        continue;
                    }
                    String boundOpts = ensureOpt30Json(obj.has("opts") ? obj.get("opts") : null);
                    partIdx++;
                    String itemRef = refKey + ":I" + partIdx;
                    if (RewardInboxDAO.enqueueReward(accountId, playerId, "VIP_MILESTONE", itemRef,
                            "Mốc VIP: " + cfg.title, itemId, qty, boundOpts,
                            0L, 0, 0, 0, expiresAt)) {
                        enqueuedOk++;
                    } else {
                        enqueueFailed++;
                        Logger.error("[VipMilestoneService] CRITICAL: enqueueReward item failed acc=" + accountId
                                + " milestone=" + milestoneId + " itemId=" + itemId + " ref=" + itemRef + "\n");
                    }
                }
            }
        } catch (Exception e) {
            Logger.warning("[VipMilestoneService] parse items_json failed for tier "
                    + milestoneId + ": " + e.getMessage() + "\n");
        }

        if (enqueueFailed > 0) {
            if (enqueuedOk == 0) {
                try (Connection revCon = DBConnecter.getConnectionServer();
                        PreparedStatement del = revCon.prepareStatement(
                                "DELETE FROM vip_milestone_claims WHERE account_id = ? AND milestone_id = ? AND inbox_ref_key = ?")) {
                    del.setInt(1, accountId);
                    del.setInt(2, milestoneId);
                    del.setString(3, refKey);
                    del.executeUpdate();
                } catch (Exception revEx) {
                    Logger.error("[VipMilestoneService] CRITICAL: revert claim failed acc=" + accountId
                            + " milestone=" + milestoneId + ": " + revEx.getMessage() + "\n");
                }
                return new ServiceResult(false, "Lỗi gửi quà mốc VIP vào Hộp Thư, vui lòng thử lại!");
            }
            Logger.error("[VipMilestoneService] CRITICAL: partial enqueue failure acc=" + accountId
                    + " milestone=" + milestoneId + " ref=" + refKey
                    + " ok=" + enqueuedOk + " failed=" + enqueueFailed + "\n");
            return new ServiceResult(false, "Gửi quà mốc [" + cfg.title + "] bị lỗi một phần ("
                    + enqueuedOk + " thành công, " + enqueueFailed
                    + " thất bại). Vui lòng liên hệ Admin kèm mã: " + refKey);
        }

        if (cfg.autoPickupDays > 0) {
            grantAutoPickupDays(accountId, cfg.autoPickupDays);
        }

        StringBuilder msg = new StringBuilder("Đã gửi quà mốc [")
                .append(cfg.title).append("] vào Hộp Thư Thưởng!");
        if (cfg.badgeId > 0) {
            msg.append(" (Danh hiệu cosmetic #").append(cfg.badgeId).append(")");
        }
        if (cfg.bagExpandSlots > 0) {
            msg.append(" (Thẻ mở rộng tối đa ").append(Inventory.MAX_ITEMS_BAG).append(" ô túi)");
        }
        if (cfg.autoPickupDays > 0) {
            msg.append(" (+").append(cfg.autoPickupDays).append(" ngày tự động nhặt)");
        }
        return new ServiceResult(true, msg.toString());
    }

    // =========================================================================
    // ATOMIC WALLET LEDGER (FIXES MON-01 / MON-02 / SEC-04)
    // =========================================================================

    public ServiceResult debitVndWithLedger(Player player, long amount, String sourceType,
            String idempotencyKey, String refTable, Long refId, String reason,
            boolean activateMembership) {
        if (!isValidRealPlayer(player) || amount <= 0L) {
            return new ServiceResult(false, "Số tiền hoặc người chơi không hợp lệ.");
        }
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) {
            return new ServiceResult(false, "Thiếu khóa idempotency giao dịch.");
        }

        int accountId = player.session.userId;
        int playerId = safePlayerId(player.id);
        String safeSource = normalizeLedgerSource(sourceType, "PURCHASE_GAME");
        String safeIdem = truncate(idempotencyKey.trim(), 128);

        Connection con = null;
        long newVnd;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            if (hasActiveChargebackFreeze(con, accountId)) {
                con.rollback();
                return new ServiceResult(false, "Tài khoản đang bị đóng băng do khiếu nại hoàn tiền.");
            }

            final String lockSql = "SELECT vnd, tongnap, active FROM account WHERE id = ? FOR UPDATE";
            long vndBefore;
            long tongnapBefore;
            int activeBefore;
            try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ServiceResult(false, "Không tìm thấy tài khoản.");
                    }
                    vndBefore = rs.getLong("vnd");
                    tongnapBefore = rs.getLong("tongnap");
                    activeBefore = rs.getInt("active");
                }
            }

            if (vndBefore < amount) {
                con.rollback();
                return new ServiceResult(false, "Số dư VND không đủ.");
            }
            if (activateMembership && activeBefore != 0) {
                con.rollback();
                return new ServiceResult(false, "Tài khoản đã mở thành viên trước đó.");
            }

            final String updSql = activateMembership
                    ? "UPDATE account SET vnd = vnd - ?, active = 1 WHERE id = ? AND vnd >= ? AND active = 0"
                    : "UPDATE account SET vnd = vnd - ? WHERE id = ? AND vnd >= ?";
            try (PreparedStatement upd = con.prepareStatement(updSql)) {
                upd.setLong(1, amount);
                upd.setInt(2, accountId);
                upd.setLong(3, amount);
                if (upd.executeUpdate() != 1) {
                    con.rollback();
                    return new ServiceResult(false, "Giao dịch bị từ chối do xung đột số dư.");
                }
            }

            newVnd = vndBefore - amount;
            insertLedgerEntry(con, safeIdem, accountId, playerId, "DEBIT", safeSource,
                    vndBefore, -amount, newVnd, tongnapBefore, 0L, tongnapBefore,
                    refTable, refId, "player:" + playerId, reason, null);

            con.commit();
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[VipMilestoneService] debitVndWithLedger error: " + e.getMessage() + "\n");
            return new ServiceResult(false, "Lỗi hệ thống khi xử lý giao dịch VND.");
        } finally {
            safeClose(con);
        }

        // Update RAM session ONLY after DB commit succeeded (fixes MON-02)
        player.session.vnd = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, newVnd));
        if (activateMembership) {
            player.session.actived = true;
            server.ServerManager.sendDynamicConfig(player.session);
        }
        return new ServiceResult(true, "Giao dịch thành công.");
    }

    /**
     * Cong VND tu don nap da doi soat: tongnap_delta CHI cong tien nap goc (KHONG cong bonusAmount).
     */
    public ServiceResult creditVndWithLedger(int accountId, long baseAmount, long bonusAmount,
            String sourceType, String idempotencyKey, String refTable, Long refId,
            String actor, String reason) {
        if (accountId <= 0 || baseAmount < 0L || bonusAmount < 0L || (baseAmount + bonusAmount) <= 0L) {
            return new ServiceResult(false, "Tham số cộng tiền không hợp lệ.");
        }
        if (idempotencyKey == null || idempotencyKey.trim().isEmpty()) {
            return new ServiceResult(false, "Thiếu khóa idempotency.");
        }
        long totalDelta = baseAmount + bonusAmount;
        String safeSource = normalizeLedgerSource(sourceType, "TOPUP_BANK");
        String safeIdem = truncate(idempotencyKey.trim(), 128);

        Connection con = null;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            final String lockSql = "SELECT vnd, tongnap FROM account WHERE id = ? FOR UPDATE";
            long vndBefore;
            long tongnapBefore;
            try (PreparedStatement ps = con.prepareStatement(lockSql)) {
                ps.setInt(1, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new ServiceResult(false, "Không tìm thấy tài khoản.");
                    }
                    vndBefore = rs.getLong("vnd");
                    tongnapBefore = rs.getLong("tongnap");
                }
            }

            final String updSql = "UPDATE account SET vnd = vnd + ?, tongnap = tongnap + ? WHERE id = ?";
            try (PreparedStatement upd = con.prepareStatement(updSql)) {
                upd.setLong(1, totalDelta);
                upd.setLong(2, baseAmount);
                upd.setInt(3, accountId);
                if (upd.executeUpdate() != 1) {
                    con.rollback();
                    return new ServiceResult(false, "Không thể cập nhật số dư.");
                }
            }

            insertLedgerEntry(con, safeIdem, accountId, null, "CREDIT", safeSource,
                    vndBefore, totalDelta, vndBefore + totalDelta,
                    tongnapBefore, baseAmount, tongnapBefore + baseAmount,
                    refTable, refId, actor, reason, null);

            con.commit();
            return new ServiceResult(true, "Đã cộng tiền và ghi sổ cái wallet_ledger.");
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[VipMilestoneService] creditVndWithLedger error: " + e.getMessage() + "\n");
            return new ServiceResult(false, "Lỗi hệ thống hoặc giao dịch đã được xử lý trước đó.");
        } finally {
            safeClose(con);
        }
    }

    // =========================================================================
    // CHARGEBACK FREEZE & REVOKE HELPERS
    // =========================================================================

    public boolean isAccountFrozen(int accountId) {
        if (accountId <= 0) {
            return false;
        }
        try (Connection con = DBConnecter.getConnectionServer()) {
            return hasActiveChargebackFreeze(con, accountId);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasActiveChargebackFreeze(Connection con, int accountId) throws Exception {
        final String sql = "SELECT 1 FROM chargeback_cases "
                + "WHERE account_id = ? AND status IN ('OPEN','FROZEN') AND freeze_trade_consign = 1 LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Thu hoi cac moc VIP vuot qua tongnap moi sau khi chargeback/clawback.
     * Khong tu dong reset account.vnd am (khac phuc MON-08).
     */
    public int revokeMilestonesOnClawback(int accountId, long newTongnap, String caseCode) {
        if (accountId <= 0) {
            return 0;
        }
        int revoked = 0;
        final String sql = "SELECT c.id, c.milestone_id, c.inbox_ref_key, m.threshold_vnd "
                + "FROM vip_milestone_claims c "
                + "JOIN vip_milestone_config m ON m.milestone_id = c.milestone_id "
                + "WHERE c.account_id = ? AND c.status = 'CLAIMED' AND m.threshold_vnd > ?";
        Connection con = null;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, accountId);
                ps.setLong(2, Math.max(0L, newTongnap));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        long claimId = rs.getLong("id");
                        String inboxRef = rs.getString("inbox_ref_key");
                        try (PreparedStatement upd = con.prepareStatement(
                                "UPDATE vip_milestone_claims SET status = 'REVOKED', revoked_at = NOW() "
                                        + "WHERE id = ? AND status = 'CLAIMED'")) {
                            upd.setLong(1, claimId);
                            revoked += upd.executeUpdate();
                        }
                        try (PreparedStatement exp = con.prepareStatement(
                                "UPDATE player_reward_inbox SET status = 'EXPIRED' "
                                        + "WHERE account_id = ? AND status = 'PENDING' AND ref_key LIKE ?")) {
                            exp.setInt(1, accountId);
                            exp.setString(2, inboxRef + "%");
                            exp.executeUpdate();
                        }
                    }
                }
            }
            con.commit();
            if (revoked > 0) {
                autoPickupUntilMs.remove(accountId);
                SecurityAuditDAO.logEvent(accountId, null, "", "CHARGEBACK_VIP_REVOKE", "HIGH", null,
                        "{\"case\":\"" + truncate(caseCode, 32) + "\",\"revoked\":" + revoked + "}");
            }
        } catch (Exception e) {
            safeRollback(con);
            revoked = 0;
            Logger.error("[VipMilestoneService] revokeMilestonesOnClawback error: " + e.getMessage() + "\n");
        } finally {
            safeClose(con);
        }
        return revoked;
    }

    // =========================================================================
    // QOL AUTO-PICKUP (ZERO-REBUILD SERVER-SIDE FLAG)
    // =========================================================================

    public boolean hasAutoPickup(int accountId) {
        if (!EventManager.FEATURE_VIP_MILESTONES || accountId <= 0) {
            return false;
        }
        Long until = autoPickupUntilMs.get(accountId);
        if (until == null) {
            long loaded = loadAutoPickupUntilMsFromDb(accountId);
            Long prev = autoPickupUntilMs.putIfAbsent(accountId, loaded);
            until = prev != null ? prev : loaded;
        }
        return until != null && System.currentTimeMillis() < until;
    }

    private long loadAutoPickupUntilMsFromDb(int accountId) {
        final String sql = "SELECT c.claimed_at, cfg.auto_pickup_days "
                + "FROM vip_milestone_claims c "
                + "INNER JOIN vip_milestone_config cfg ON cfg.milestone_id = c.milestone_id "
                + "WHERE c.account_id = ? AND c.status = 'CLAIMED' AND cfg.auto_pickup_days > 0 "
                + "ORDER BY c.claimed_at ASC";
        long computed = 0L;
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("claimed_at");
                    int days = rs.getInt("auto_pickup_days");
                    if (ts != null && days > 0) {
                        computed = Math.max(computed, ts.getTime()) + (long) days * DAY_MS;
                    }
                }
            }
        } catch (Throwable ignored) {
            return 0L;
        }
        return computed;
    }

    public void grantAutoPickupDays(int accountId, int days) {
        if (accountId <= 0 || days <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        long addMs = (long) days * DAY_MS;
        autoPickupUntilMs.merge(accountId, now + addMs,
                (existing, incoming) -> Math.max(existing, now) + addMs);
    }

    public String formatMilestonesSummary(Player player) {
        if (!EventManager.FEATURE_VIP_MILESTONES) {
            return "Tính năng Mốc VIP Hào Quang đang tạm đóng.";
        }
        if (!isValidRealPlayer(player)) {
            return "Không khả dụng.";
        }
        List<MilestoneConfig> list = getMilestonesCached();
        StringBuilder sb = new StringBuilder("Mốc VIP Hào Quang (Phi-P2W, 0 TV 457, 100% opt 30):\n");
        for (MilestoneConfig c : list) {
            sb.append("- Mốc ").append(c.milestoneId).append(" [").append(c.title).append("]: ")
                    .append(c.thresholdVnd).append("đ | ").append(c.rewardGem).append(" Ngọc");
            if (c.badgeId > 0) {
                sb.append(" | Danh hiệu #").append(c.badgeId);
            }
            if (c.bagExpandSlots > 0) {
                sb.append(" | +").append(c.bagExpandSlots).append(" ô túi");
            }
            if (c.autoPickupDays > 0) {
                sb.append(" | Tự nhặt ").append(c.autoPickupDays).append("d");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    public List<MilestoneConfig> getMilestonesCached() {
        long now = System.currentTimeMillis();
        if (!configCache.isEmpty() && now - configLoadedAt < CONFIG_CACHE_TTL_MS) {
            return configCache;
        }
        List<MilestoneConfig> loaded = new ArrayList<>();
        final String sql = "SELECT milestone_id, tier_code, title, threshold_vnd, reward_gem, "
                + "badge_id, auto_pickup_days, bag_expand_slots, items_json, sort_order "
                + "FROM vip_milestone_config WHERE enabled = 1 ORDER BY sort_order ASC, milestone_id ASC";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                loaded.add(new MilestoneConfig(
                        rs.getInt("milestone_id"),
                        rs.getString("tier_code"),
                        rs.getString("title"),
                        rs.getLong("threshold_vnd"),
                        rs.getInt("reward_gem"),
                        rs.getInt("badge_id"),
                        rs.getInt("auto_pickup_days"),
                        rs.getInt("bag_expand_slots"),
                        rs.getString("items_json"),
                        rs.getInt("sort_order")
                ));
            }
            configCache = Collections.unmodifiableList(loaded);
            configLoadedAt = now;
        } catch (Exception e) {
            Logger.warning("[VipMilestoneService] getMilestonesCached error: " + e.getMessage() + "\n");
        }
        return configCache;
    }

    // =========================================================================
    // INTERNAL HELPERS
    // =========================================================================

    private void insertLedgerEntry(Connection con, String idempotencyKey, int accountId, Integer playerId,
            String direction, String sourceType, long vndBefore, long vndDelta, long vndAfter,
            long tongnapBefore, long tongnapDelta, long tongnapAfter,
            String refTable, Long refId, String actor, String reason, String metadataJson) throws Exception {
        final String sql = "INSERT INTO wallet_ledger "
                + "(idempotency_key, account_id, player_id, direction, source_type, "
                + "vnd_before, vnd_delta, vnd_after, tongnap_before, tongnap_delta, tongnap_after, "
                + "ref_table, ref_id, actor, reason, metadata_json) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idempotencyKey);
            ps.setInt(2, accountId);
            if (playerId != null && playerId > 0) {
                ps.setInt(3, playerId);
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, "CREDIT".equalsIgnoreCase(direction) ? "CREDIT" : "DEBIT");
            ps.setString(5, sourceType);
            ps.setLong(6, vndBefore);
            ps.setLong(7, vndDelta);
            ps.setLong(8, vndAfter);
            ps.setLong(9, tongnapBefore);
            ps.setLong(10, tongnapDelta);
            ps.setLong(11, tongnapAfter);
            ps.setString(12, truncate(refTable, 48));
            if (refId != null) {
                ps.setLong(13, refId);
            } else {
                ps.setNull(13, Types.BIGINT);
            }
            ps.setString(14, truncate(actor == null ? "system" : actor, 64));
            ps.setString(15, truncate(reason, 255));
            if (metadataJson != null && !metadataJson.trim().isEmpty()) {
                ps.setString(16, metadataJson);
            } else {
                ps.setNull(16, Types.VARCHAR);
            }
            ps.executeUpdate();
        }
    }

    private MilestoneConfig findMilestoneConfig(int milestoneId) {
        for (MilestoneConfig c : getMilestonesCached()) {
            if (c.milestoneId == milestoneId) {
                return c;
            }
        }
        return null;
    }

    private static String ensureOpt30Json(JsonElement optsEl) {
        JsonArray out = new JsonArray();
        boolean has30 = false;
        if (optsEl != null && optsEl.isJsonArray()) {
            for (JsonElement pairEl : optsEl.getAsJsonArray()) {
                if (pairEl != null && pairEl.isJsonArray()) {
                    JsonArray pair = pairEl.getAsJsonArray();
                    if (pair.size() >= 2) {
                        int optId = pair.get(0).getAsInt();
                        if (optId == OPT_KHONG_GIAO_DICH) {
                            has30 = true;
                        }
                        if (optId >= 0 && optId <= 254) {
                            JsonArray copy = new JsonArray();
                            copy.add(optId);
                            copy.add(pair.get(1).getAsInt());
                            out.add(copy);
                        }
                    }
                }
            }
        }
        if (!has30) {
            JsonArray lock = new JsonArray();
            lock.add(OPT_KHONG_GIAO_DICH);
            lock.add(0);
            out.add(lock);
        }
        return out.toString();
    }

    private static String normalizeLedgerSource(String source, String fallback) {
        if (source == null || source.trim().isEmpty()) {
            return fallback;
        }
        String up = source.trim().toUpperCase();
        switch (up) {
            case "OPENING_BALANCE":
            case "TOPUP_CARD":
            case "TOPUP_BANK":
            case "PROMO_BONUS":
            case "PURCHASE_GAME":
            case "PURCHASE_WEB":
            case "MEMBERSHIP_ACTIVE":
            case "ADMIN_ADJUST":
            case "REFUND_CLAWBACK":
            case "CHARGEBACK_FREEZE":
            case "EVENT_REWARD":
                return up;
            default:
                return fallback;
        }
    }

    private static boolean isValidRealPlayer(Player p) {
        return p != null && p.isPl() && !p.isBot && p.session != null && p.session.userId > 0;
    }

    private static int safePlayerId(long id) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, id));
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static void safeRollback(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (Exception ignored) {
            }
        }
    }

    private static void safeClose(Connection con) {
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
