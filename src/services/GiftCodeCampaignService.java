package services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.RewardInboxDAO;
import database.SecurityAuditDAO;
import event.EventManager;
import player.Player;
import server.DBConnecter;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.regex.Pattern;

/**
 * Engine GiftCode Chien Dich (FEATURE_GIFTCODE_CAMPAIGN).
 * - Khac phuc MON-10..MON-13: kiem tra han dung theo System.currentTimeMillis(), giu nguyen -1/-2/-3,
 *   atomic transaction (FOR UPDATE + INSERT IGNORE uq_gcr_acc_seq + used_count guard).
 * - Phat thuong qua RewardInboxDAO (opt 30 bat buoc cho vat pham, chan 457 khong opt 30).
 * - Ho tro cohort ALL, NEWBIE, COMEBACK, EVENT, STREAMER, COMPENSATION.
 * - Tuong thich Gson 2.8.2 (new JsonParser().parse(...)).
 */
public final class GiftCodeCampaignService {

    private static final GiftCodeCampaignService INSTANCE = new GiftCodeCampaignService();

    public static GiftCodeCampaignService gI() {
        return INSTANCE;
    }

    public static final int ITEM_GOLD = -1;
    public static final int ITEM_GEM = -2;
    public static final int ITEM_RUBY = -3;
    public static final int ITEM_THOI_VANG = 457;
    public static final int OPT_KHONG_GIAO_DICH = 30;

    // S2b default caps
    public static final long S2B_MAX_GOLD_PER_CODE = 10_000_000L;
    public static final int S2B_MAX_GEM_PER_CODE = 500;
    public static final int S2B_MAX_RUBY_PER_CODE = 500;
    public static final int S2B_MAX_BOUND_TV_PER_CODE = 2;

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{4,32}$");
    private static final long INBOX_EXPIRE_MS = 30L * 24L * 3600L * 1000L;
    private static final long DAY_MS = 24L * 3600L * 1000L;

    private GiftCodeCampaignService() {
    }

    public static final class RedeemResult {
        public final boolean ok;
        public final String message;
        public final int campaignId;

        public RedeemResult(boolean ok, String message, int campaignId) {
            this.ok = ok;
            this.message = message;
            this.campaignId = campaignId;
        }
    }

    public static final class ValidationResult {
        public final boolean ok;
        public final boolean warnHighValue;
        public final String message;

        public ValidationResult(boolean ok, boolean warnHighValue, String message) {
            this.ok = ok;
            this.warnHighValue = warnHighValue;
            this.message = message;
        }
    }

    public String normalizeCode(String rawCode) {
        if (rawCode == null) {
            return "";
        }
        return rawCode.trim().toUpperCase();
    }

    /**
     * Kiem tra do an toan S2b cua rewards_json truoc khi Admin kich hoat chien dich.
     */
    public ValidationResult validateRewardsJson(String rewardsJson, String overrideReason) {
        if (rewardsJson == null || rewardsJson.trim().isEmpty()) {
            return new ValidationResult(false, false, "rewards_json rỗng.");
        }
        boolean hasOverride = overrideReason != null && !overrideReason.trim().isEmpty();
        boolean highValue = false;
        long totalGold = 0L;
        long totalGem = 0L;
        long totalRuby = 0L;
        long totalTv = 0L;

        try {
            JsonElement parsed = new JsonParser().parse(rewardsJson);
            if (parsed == null || !parsed.isJsonArray() || parsed.getAsJsonArray().size() == 0) {
                return new ValidationResult(false, false, "rewards_json phải là mảng JSON không rỗng.");
            }
            for (JsonElement el : parsed.getAsJsonArray()) {
                if (el == null || !el.isJsonObject()) {
                    return new ValidationResult(false, false, "Mỗi phần thưởng phải là JSON object.");
                }
                JsonObject obj = el.getAsJsonObject();
                int itemId = obj.has("id") ? obj.get("id").getAsInt() : 0;
                int qty = obj.has("qty") ? obj.get("qty").getAsInt() : 0;
                if (qty <= 0) {
                    return new ValidationResult(false, false, "Số lượng phần thưởng phải > 0.");
                }
                if (itemId == ITEM_GOLD) {
                    totalGold += qty;
                } else if (itemId == ITEM_GEM) {
                    totalGem += qty;
                } else if (itemId == ITEM_RUBY) {
                    totalRuby += qty;
                } else if (itemId == ITEM_THOI_VANG) {
                    totalTv += qty;
                    if (!hasOpt30(obj.has("opts") ? obj.get("opts") : null)) {
                        return new ValidationResult(false, true,
                                "Cấm phát Thỏi vàng (457) không gắn opt 30 (không thể giao dịch).");
                    }
                    if (totalTv > S2B_MAX_BOUND_TV_PER_CODE && !hasOverride) {
                        return new ValidationResult(false, true,
                                "Vượt trần 2 Thỏi vàng (457) khóa/mã — cần s2b_override_reason.");
                    }
                    highValue = true;
                }
            }
        } catch (Exception e) {
            return new ValidationResult(false, false, "JSON phần thưởng không hợp lệ: " + e.getMessage());
        }

        if (totalGold > S2B_MAX_GOLD_PER_CODE || totalGem > S2B_MAX_GEM_PER_CODE || totalRuby > S2B_MAX_RUBY_PER_CODE) {
            highValue = true;
            if (!hasOverride) {
                return new ValidationResult(false, true,
                        "Vượt trần S2b (gold<=10M, gem<=500, ruby<=500) — cần s2b_override_reason.");
            }
        }
        return new ValidationResult(true, highValue, highValue ? "WARN_HIGH_VALUE" : "OK");
    }

    public RedeemResult redeemCode(Player player, String rawCode, String rawChannel) {
        if (!EventManager.FEATURE_GIFTCODE_CAMPAIGN) {
            return new RedeemResult(false, "Tính năng GiftCode Chiến Dịch hiện chưa mở.", -1);
        }
        if (player == null || !player.isPl() || player.isBot || player.session == null || player.session.userId <= 0) {
            return new RedeemResult(false, "Không thể sử dụng GiftCode.", -1);
        }
        String code = normalizeCode(rawCode);
        if (!CODE_PATTERN.matcher(code).matches()) {
            return new RedeemResult(false, "Mã GiftCode không đúng định dạng (4-32 ký tự A-Z, 0-9, _, -).", -1);
        }

        String channel = "WEB".equalsIgnoreCase(rawChannel) ? "WEB" : "GAME";
        int accountId = player.session.userId;
        int playerId = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, player.id));
        String ipHash = SecurityAuditDAO.hashIp(player.session.ipAddress);
        long power = player.nPoint != null ? player.nPoint.power : 0L;
        long nowMs = System.currentTimeMillis();

        int campaignId = -1;
        int seqNo = 1;
        String title = code;
        String rewardsJson = "[]";
        String inboxBaseRef = "";
        boolean overrideApproved = false;

        Connection con = null;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);

            // 1. Lock campaign row
            final String campSql = "SELECT id, title, cohort_type, start_at, end_at, max_total_uses, used_count, "
                    + "max_per_account, max_per_ip, min_power, min_account_age_days, comeback_inactive_days, "
                    + "require_active, target_account_ids_json, rewards_json, s2b_audit_flag, s2b_override_reason, status "
                    + "FROM giftcode_campaigns WHERE campaign_code = ? LIMIT 1 FOR UPDATE";

            String cohortType;
            Timestamp startAt;
            Timestamp endAt;
            int maxTotal;
            int usedCount;
            int maxPerAcc;
            int maxPerIp;
            long minPower;
            int minAccAgeDays;
            int comebackDays;
            int requireActive;
            String targetAccJson;
            String s2bAuditFlag;
            String s2bOverrideReason;
            String status;

            try (PreparedStatement ps = con.prepareStatement(campSql)) {
                ps.setString(1, code);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return new RedeemResult(false, "Mã GiftCode không tồn tại.", -1);
                    }
                    campaignId = rs.getInt("id");
                    title = rs.getString("title");
                    cohortType = rs.getString("cohort_type");
                    startAt = rs.getTimestamp("start_at");
                    endAt = rs.getTimestamp("end_at");
                    maxTotal = rs.getInt("max_total_uses");
                    usedCount = rs.getInt("used_count");
                    maxPerAcc = Math.max(1, rs.getInt("max_per_account"));
                    maxPerIp = rs.getInt("max_per_ip");
                    minPower = rs.getLong("min_power");
                    minAccAgeDays = rs.getInt("min_account_age_days");
                    comebackDays = rs.getInt("comeback_inactive_days");
                    requireActive = rs.getInt("require_active");
                    targetAccJson = rs.getString("target_account_ids_json");
                    rewardsJson = rs.getString("rewards_json");
                    s2bAuditFlag = rs.getString("s2b_audit_flag");
                    s2bOverrideReason = rs.getString("s2b_override_reason");
                    status = rs.getString("status");
                    overrideApproved = "OVERRIDE_APPROVED".equalsIgnoreCase(s2bAuditFlag)
                            && s2bOverrideReason != null && !s2bOverrideReason.trim().isEmpty();
                }
            }

            if (!"ACTIVE".equals(status)) {
                con.rollback();
                return new RedeemResult(false, "Mã GiftCode này hiện chưa mở hoặc đã tạm dừng.", campaignId);
            }
            // Fix MON-10: always compare against System.currentTimeMillis()
            if (startAt != null && nowMs < startAt.getTime()) {
                con.rollback();
                return new RedeemResult(false, "Mã GiftCode chưa đến thời gian sử dụng.", campaignId);
            }
            if (endAt != null && nowMs > endAt.getTime()) {
                con.rollback();
                return new RedeemResult(false, "Mã GiftCode đã hết hạn sử dụng.", campaignId);
            }
            if (maxTotal > 0 && usedCount >= maxTotal) {
                con.rollback();
                return new RedeemResult(false, "Mã GiftCode đã hết lượt sử dụng.", campaignId);
            }
            if (minPower > 0L && power < minPower) {
                con.rollback();
                return new RedeemResult(false, "Chưa đạt mốc sức mạnh tối thiểu để nhập mã này.", campaignId);
            }

            // 2. Verify authoritative account eligibility & cohort rules
            String cohortErr = checkAccountCohort(con, accountId, power, cohortType, startAt,
                    minAccAgeDays, comebackDays, requireActive, targetAccJson);
            if (cohortErr != null) {
                con.rollback();
                return new RedeemResult(false, cohortErr, campaignId);
            }

            // 3. Check IP cap
            if (maxPerIp > 0 && !ipHash.isEmpty()) {
                int ipUses = countIpRedemptions(con, campaignId, ipHash);
                if (ipUses >= maxPerIp) {
                    con.rollback();
                    SecurityAuditDAO.logEvent(accountId, player.id, player.session.ipAddress,
                            "GIFTCODE_IP_CAP", "WARN", null,
                            "{\"campaign_id\":" + campaignId + ",\"ip_uses\":" + ipUses + "}");
                    return new RedeemResult(false, "Địa chỉ IP đã đạt giới hạn sử dụng mã này.", campaignId);
                }
            }

            // 4. Determine next seq_no & atomically reserve via UNIQUE (campaign_id, account_id, seq_no)
            int accUsed = countAccountRedemptions(con, campaignId, accountId);
            if (accUsed >= maxPerAcc) {
                con.rollback();
                return new RedeemResult(false, "Tài khoản của bạn đã sử dụng hết lượt mã này.", campaignId);
            }
            seqNo = accUsed + 1;
            inboxBaseRef = "GC:" + campaignId + ":" + accountId + ":" + seqNo;

            final String insRedeem = "INSERT IGNORE INTO giftcode_redemptions "
                    + "(campaign_id, account_id, player_id, seq_no, ip_hash, channel, inbox_ref_key, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING_INBOX')";
            try (PreparedStatement ins = con.prepareStatement(insRedeem)) {
                ins.setInt(1, campaignId);
                ins.setInt(2, accountId);
                ins.setInt(3, playerId);
                ins.setInt(4, seqNo);
                ins.setString(5, ipHash);
                ins.setString(6, channel);
                ins.setString(7, inboxBaseRef);
                if (ins.executeUpdate() != 1) {
                    con.rollback();
                    return new RedeemResult(false, "Bạn đã sử dụng mã GiftCode này rồi.", campaignId);
                }
            }

            // 5. Atomic global usage increment
            final String updCamp = "UPDATE giftcode_campaigns SET used_count = used_count + 1 "
                    + "WHERE id = ? AND (max_total_uses = 0 OR used_count < max_total_uses)";
            try (PreparedStatement upd = con.prepareStatement(updCamp)) {
                upd.setInt(1, campaignId);
                if (upd.executeUpdate() != 1) {
                    con.rollback();
                    return new RedeemResult(false, "Mã GiftCode vừa hết lượt sử dụng.", campaignId);
                }
            }

            con.commit();
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[GiftCodeCampaignService] redeemCode error: " + e.getMessage() + "\n");
            return new RedeemResult(false, "Lỗi hệ thống khi đổi GiftCode.", campaignId);
        } finally {
            safeClose(con);
        }

        // 6. Dispatch rewards into unified inbox (keeps -1/-2/-3 currencies & enforces opt 30)
        int[] enqueueRes = enqueueCampaignRewards(accountId, playerId, inboxBaseRef, title, rewardsJson, overrideApproved);
        int expectedParts = enqueueRes[0];
        int sentParts = enqueueRes[1];
        if (expectedParts > 0 && sentParts == expectedParts) {
            return new RedeemResult(true, "Đổi mã [" + code + "] thành công! Quà đã gửi vào Hộp Thư Thưởng.", campaignId);
        }
        if (sentParts == 0) {
            rollbackFailedRedemption(campaignId, accountId, seqNo, inboxBaseRef);
            Logger.error("[GiftCodeCampaignService] enqueue failed completely for ref=" + inboxBaseRef + " -> rolled back\n");
            return new RedeemResult(false, "Lỗi gửi quà vào Hộp Thư, lượt đổi mã đã được hoàn lại. Vui lòng thử lại!", campaignId);
        }
        Logger.error("[GiftCodeCampaignService] CRITICAL partial enqueue for ref=" + inboxBaseRef
                + " sent=" + sentParts + "/" + expectedParts + "\n");
        return new RedeemResult(false, "Đã gửi " + sentParts + "/" + expectedParts
                + " phần quà vào Hộp Thư. Vui lòng liên hệ Admin với mã tham chiếu [" + inboxBaseRef + "].", campaignId);
    }

    private void rollbackFailedRedemption(int campaignId, int accountId, int seqNo, String inboxBaseRef) {
        Connection con = null;
        try {
            con = DBConnecter.getConnectionServer();
            con.setAutoCommit(false);
            try (PreparedStatement del = con.prepareStatement(
                    "DELETE FROM giftcode_redemptions WHERE campaign_id = ? AND account_id = ? AND seq_no = ? AND inbox_ref_key = ?")) {
                del.setInt(1, campaignId);
                del.setInt(2, accountId);
                del.setInt(3, seqNo);
                del.setString(4, inboxBaseRef);
                if (del.executeUpdate() == 1) {
                    try (PreparedStatement dec = con.prepareStatement(
                            "UPDATE giftcode_campaigns SET used_count = GREATEST(0, used_count - 1) WHERE id = ?")) {
                        dec.setInt(1, campaignId);
                        dec.executeUpdate();
                    }
                }
            }
            con.commit();
        } catch (Exception e) {
            safeRollback(con);
            Logger.error("[GiftCodeCampaignService] rollbackFailedRedemption error: " + e.getMessage() + "\n");
        } finally {
            safeClose(con);
        }
    }

    private int[] enqueueCampaignRewards(int accountId, int playerId, String baseRef,
            String title, String rewardsJson, boolean overrideApproved) {
        Timestamp expiresAt = new Timestamp(System.currentTimeMillis() + INBOX_EXPIRE_MS);
        long totalGold = 0L;
        long totalGem = 0L;
        long totalRuby = 0L;
        int partIdx = 0;
        int expected = 0;
        int sent = 0;

        try {
            JsonElement parsed = new JsonParser().parse(rewardsJson);
            if (parsed != null && parsed.isJsonArray()) {
                JsonArray arr = parsed.getAsJsonArray();
                for (JsonElement el : arr) {
                    if (el == null || !el.isJsonObject()) {
                        continue;
                    }
                    JsonObject obj = el.getAsJsonObject();
                    int itemId = obj.has("id") ? obj.get("id").getAsInt() : 0;
                    int qty = obj.has("qty") ? obj.get("qty").getAsInt() : 0;
                    if (qty <= 0) {
                        continue;
                    }
                    if (itemId == ITEM_GOLD) {
                        totalGold += qty;
                    } else if (itemId == ITEM_GEM) {
                        totalGem += qty;
                    } else if (itemId == ITEM_RUBY) {
                        totalRuby += qty;
                    } else if (itemId >= 0) {
                        // Safety: reject unbound Thoi Vang (457); honor admin-approved s2b_override_reason
                        String optsJson = ensureOpt30Json(obj.has("opts") ? obj.get("opts") : null);
                        if (itemId == ITEM_THOI_VANG && !overrideApproved && qty > S2B_MAX_BOUND_TV_PER_CODE) {
                            qty = S2B_MAX_BOUND_TV_PER_CODE;
                        }
                        partIdx++;
                        expected++;
                        if (RewardInboxDAO.enqueueReward(accountId, playerId, "GIFTCODE",
                                baseRef + ":I" + partIdx, title, itemId, qty, optsJson,
                                0L, 0, 0, 0, expiresAt)) {
                            sent++;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.warning("[GiftCodeCampaignService] enqueueCampaignRewards parse error: "
                    + e.getMessage() + "\n");
        }

        if (totalGold > 0L || totalGem > 0L || totalRuby > 0L) {
            expected++;
            int safeGem = (int) Math.min(Integer.MAX_VALUE, totalGem);
            int safeRuby = (int) Math.min(Integer.MAX_VALUE, totalRuby);
            if (RewardInboxDAO.enqueueReward(accountId, playerId, "GIFTCODE",
                    baseRef + ":C", title, -1, 0, null,
                    totalGold, safeGem, safeRuby, 0, expiresAt)) {
                sent++;
            }
        }
        return new int[]{expected, sent};
    }

    private String checkAccountCohort(Connection con, int accountId, long power, String cohortType,
            Timestamp campaignStart, int minAccAgeDays, int comebackDays, int requireActive,
            String targetAccJson) throws Exception {
        final String sql = "SELECT ban, active, create_time, last_time_logout, "
                + "DATEDIFF(NOW(), create_time) AS age_days, "
                + "DATEDIFF(NOW(), last_time_logout) AS inactive_days "
                + "FROM account WHERE id = ? LIMIT 1";
        int ban;
        int active;
        Timestamp createTime;
        int ageDays;
        int inactiveDays;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return "Không tìm thấy tài khoản.";
                }
                ban = rs.getInt("ban");
                active = rs.getInt("active");
                createTime = rs.getTimestamp("create_time");
                ageDays = rs.getInt("age_days");
                inactiveDays = rs.getInt("inactive_days");
            }
        }

        if (ban != 0) {
            return "Tài khoản đang bị khóa, không thể đổi GiftCode.";
        }
        if (requireActive != 0 && active == 0) {
            return "Mã này yêu cầu tài khoản đã mở thành viên.";
        }
        if (minAccAgeDays > 0 && ageDays < minAccAgeDays) {
            return "Tài khoản cần đạt tối thiểu " + minAccAgeDays + " ngày tuổi.";
        }

        String cohort = cohortType == null ? "ALL" : cohortType.trim().toUpperCase();
        switch (cohort) {
            case "NEWBIE": {
                if (power > 1_500_000_000L) {
                    return "Mã Tân Thủ chỉ áp dụng cho nhân vật dưới 1.5 Tỷ sức mạnh.";
                }
                if (campaignStart != null && createTime != null
                        && createTime.getTime() < (campaignStart.getTime() - 7L * DAY_MS)) {
                    return "Mã Tân Thủ chỉ dành cho tài khoản mới.";
                }
                return null;
            }
            case "COMEBACK": {
                int reqInactive = Math.max(14, comebackDays);
                if (ageDays < 30 || inactiveDays < reqInactive) {
                    return "Mã Trở Lại chỉ dành cho tài khoản nghỉ game từ " + reqInactive + " ngày trở lên.";
                }
                return null;
            }
            case "COMPENSATION": {
                if (targetAccJson != null && !targetAccJson.trim().isEmpty()) {
                    if (!isAccountInAllowlist(targetAccJson, accountId)) {
                        return "Tài khoản không nằm trong danh sách đền bù đợt này.";
                    }
                }
                return null;
            }
            case "ALL":
            case "EVENT":
            case "STREAMER":
            default:
                return null;
        }
    }

    private boolean isAccountInAllowlist(String targetAccJson, int accountId) {
        try {
            JsonElement el = new JsonParser().parse(targetAccJson);
            if (el != null && el.isJsonArray()) {
                for (JsonElement item : el.getAsJsonArray()) {
                    if (item != null && item.isJsonPrimitive() && item.getAsInt() == accountId) {
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private int countIpRedemptions(Connection con, int campaignId, String ipHash) throws Exception {
        final String sql = "SELECT COUNT(*) FROM giftcode_redemptions "
                + "WHERE campaign_id = ? AND ip_hash = ? AND status IN ('PENDING_INBOX','DELIVERED')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, campaignId);
            ps.setString(2, ipHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int countAccountRedemptions(Connection con, int campaignId, int accountId) throws Exception {
        final String sql = "SELECT COUNT(*) FROM giftcode_redemptions "
                + "WHERE campaign_id = ? AND account_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, campaignId);
            ps.setInt(2, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private static boolean hasOpt30(JsonElement optsEl) {
        if (optsEl == null || !optsEl.isJsonArray()) {
            return false;
        }
        for (JsonElement pairEl : optsEl.getAsJsonArray()) {
            if (pairEl != null && pairEl.isJsonArray() && pairEl.getAsJsonArray().size() >= 1) {
                if (pairEl.getAsJsonArray().get(0).getAsInt() == OPT_KHONG_GIAO_DICH) {
                    return true;
                }
            }
        }
        return false;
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
