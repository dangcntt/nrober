package database;

import player.Player;
import server.DBConnecter;
import server.OpsAlertNotifier;
import utils.Logger;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ghi log kiểm toán bảo mật & điểm nghi ngờ (security_audit_logs, player_suspicion_scores)
 * bất đồng bộ trên daemon thread (không chặn game loop), theo mẫu BossEndgameLogDAO.
 */
public final class SecurityAuditDAO {

    private static final String DEFAULT_IP_SALT = "NRO_SEC_AUDIT_SALT_2026";
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "security-audit-writer");
        t.setDaemon(true);
        return t;
    });

    private SecurityAuditDAO() {
    }

    public static void logEvent(Integer accountId, Long playerId, String rawIp,
            String category, String severity, Integer cmdId, String detailJson) {
        final String safeIpHash = hashIp(rawIp);
        final String safeCat = normalizeCategory(category);
        final String safeSev = normalizeSeverity(severity);
        final String safeDetail = truncate(detailJson, 4000);

        EXEC.submit(() -> {
            insertAuditLog(accountId, playerId, safeIpHash, safeCat, safeSev, cmdId, safeDetail);
            if ("HIGH".equals(safeSev) || "CRITICAL".equals(safeSev)) {
                OpsAlertNotifier.notifySecurityAlert(safeCat, safeSev,
                        "playerId=" + playerId + " accId=" + accountId + " cmd=" + cmdId);
            }
        });
    }

    public static void recordStrike(Player player, String category, String strikeColumn,
            int scoreDelta, String reason, Integer cmdId, String detailJson) {
        if (player == null || !player.isPl()) {
            return;
        }
        final String safeCol = normalizeStrikeColumn(strikeColumn);
        final int accountId = player.session != null ? player.session.userId : 0;
        final long playerId = player.id;
        final String rawIp = player.session != null ? player.session.ipAddress : "";
        final String safeIpHash = hashIp(rawIp);
        final String safeCat = normalizeCategory(category);
        final int safeDelta = Math.max(0, Math.min(100, scoreDelta));
        final String safeReason = truncate(reason == null ? safeCat : reason, 120);
        final String safeDetail = truncate(detailJson, 4000);
        final String safeSev = safeDelta >= 20 ? "HIGH" : (safeDelta >= 5 ? "WARN" : "INFO");

        EXEC.submit(() -> {
            insertAuditLog(accountId > 0 ? accountId : null, playerId, safeIpHash,
                    safeCat, safeSev, cmdId, safeDetail);
            if (safeCol != null) {
                upsertSuspicionScore(playerId, accountId, safeCol, safeDelta, safeReason);
            }
            if ("HIGH".equals(safeSev) || "CRITICAL".equals(safeSev)) {
                OpsAlertNotifier.notifySecurityAlert(safeCat, safeSev,
                        "playerId=" + playerId + " reason=" + safeReason);
            }
        });
    }

    public static void recordSpeedStrike(Player player, double dist, double maxAllowedPx) {
        String detail = "{\"dist\":" + Math.round(dist) + ",\"max\":" + Math.round(maxAllowedPx) + "}";
        recordStrike(player, "SPEEDHACK", "speed_strikes", 5,
                "speed_exceeded:" + Math.round(dist) + ">" + Math.round(maxAllowedPx), -7, detail);
    }

    public static void recordPacketStrike(Player player, int cmdId, String reason) {
        String safeMsg = reason == null ? "rate_limit" : reason.replace("\"", "'");
        String detail = "{\"reason\":\"" + truncate(safeMsg, 200) + "\"}";
        recordStrike(player, "RATE_LIMIT", "packet_strikes", 2,
                "packet:" + cmdId + ":" + truncate(safeMsg, 80), cmdId, detail);
    }

    public static void recordEconStrike(Player player, String category, String reason, String detailJson) {
        recordStrike(player, category, "econ_strikes", 15, reason, null, detailJson);
    }

    public static void recordHeartbeatMiss(Player player, int seq) {
        String detail = "{\"seq\":" + seq + "}";
        recordStrike(player, "HEARTBEAT", "heartbeat_misses", 10,
                "heartbeat_miss_seq_" + seq, 120, detail);
    }

    /**
     * Dọn log bảo mật cũ bằng PreparedStatement tham số hóa (an toàn chống SQLi).
     */
    public static int cleanupOldLogs(int infoWarnDays, int highCriticalDays) {
        int safeInfoDays = Math.max(1, Math.min(365, infoWarnDays));
        int safeHighDays = Math.max(7, Math.min(730, highCriticalDays));
        int deleted = 0;
        final String sqlLow = "DELETE FROM security_audit_logs "
                + "WHERE severity IN ('INFO','WARN') AND created_at < DATE_SUB(NOW(), INTERVAL ? DAY)";
        final String sqlHigh = "DELETE FROM security_audit_logs "
                + "WHERE severity IN ('HIGH','CRITICAL') AND created_at < DATE_SUB(NOW(), INTERVAL ? DAY)";
        try (Connection con = DBConnecter.getConnectionServer()) {
            try (PreparedStatement ps = con.prepareStatement(sqlLow)) {
                ps.setInt(1, safeInfoDays);
                deleted += ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(sqlHigh)) {
                ps.setInt(1, safeHighDays);
                deleted += ps.executeUpdate();
            }
        } catch (Exception e) {
            Logger.error("SecurityAuditDAO.cleanupOldLogs error: " + e.getMessage() + "\n");
        }
        return deleted;
    }

    public static String hashIp(String rawIp) {
        String input = (rawIp == null ? "" : rawIp.trim());
        if (input.isEmpty()) {
            return "";
        }
        String salt = System.getenv("SECURITY_IP_HASH_SALT");
        if (salt == null || salt.isEmpty()) {
            salt = DEFAULT_IP_SALT;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((input + ":" + salt).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(64);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >>> 4) & 0x0F, 16));
                sb.append(Character.forDigit(b & 0x0F, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static void insertAuditLog(Integer accountId, Long playerId, String ipHash,
            String category, String severity, Integer cmdId, String detailJson) {
        final String sql = "INSERT INTO security_audit_logs "
                + "(account_id, player_id, ip_hash, category, severity, cmd_id, detail_json) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (accountId != null && accountId > 0) {
                ps.setInt(1, accountId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            if (playerId != null && playerId > 0L) {
                ps.setLong(2, playerId);
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setString(3, ipHash);
            ps.setString(4, category);
            ps.setString(5, severity);
            if (cmdId != null) {
                ps.setInt(6, cmdId);
            } else {
                ps.setNull(6, Types.SMALLINT);
            }
            if (detailJson != null && !detailJson.isEmpty()) {
                ps.setString(7, detailJson);
            } else {
                ps.setNull(7, Types.VARCHAR);
            }
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("SecurityAuditDAO.insertAuditLog error: " + e.getMessage() + "\n");
        }
    }

    private static void upsertSuspicionScore(long playerId, int accountId, String safeCol,
            int scoreDelta, String reason) {
        final String sql;
        switch (safeCol) {
            case "speed_strikes":
                sql = "INSERT INTO player_suspicion_scores "
                        + "(player_id, account_id, risk_score, speed_strikes, last_flag_reason, last_flagged_at) "
                        + "VALUES (?, ?, ?, 1, ?, NOW()) "
                        + "ON DUPLICATE KEY UPDATE account_id = VALUES(account_id), "
                        + "risk_score = LEAST(1000, risk_score + VALUES(risk_score)), "
                        + "speed_strikes = speed_strikes + 1, "
                        + "last_flag_reason = VALUES(last_flag_reason), last_flagged_at = NOW()";
                break;
            case "packet_strikes":
                sql = "INSERT INTO player_suspicion_scores "
                        + "(player_id, account_id, risk_score, packet_strikes, last_flag_reason, last_flagged_at) "
                        + "VALUES (?, ?, ?, 1, ?, NOW()) "
                        + "ON DUPLICATE KEY UPDATE account_id = VALUES(account_id), "
                        + "risk_score = LEAST(1000, risk_score + VALUES(risk_score)), "
                        + "packet_strikes = packet_strikes + 1, "
                        + "last_flag_reason = VALUES(last_flag_reason), last_flagged_at = NOW()";
                break;
            case "econ_strikes":
                sql = "INSERT INTO player_suspicion_scores "
                        + "(player_id, account_id, risk_score, econ_strikes, last_flag_reason, last_flagged_at) "
                        + "VALUES (?, ?, ?, 1, ?, NOW()) "
                        + "ON DUPLICATE KEY UPDATE account_id = VALUES(account_id), "
                        + "risk_score = LEAST(1000, risk_score + VALUES(risk_score)), "
                        + "econ_strikes = econ_strikes + 1, "
                        + "last_flag_reason = VALUES(last_flag_reason), last_flagged_at = NOW()";
                break;
            case "heartbeat_misses":
                sql = "INSERT INTO player_suspicion_scores "
                        + "(player_id, account_id, risk_score, heartbeat_misses, last_flag_reason, last_flagged_at) "
                        + "VALUES (?, ?, ?, 1, ?, NOW()) "
                        + "ON DUPLICATE KEY UPDATE account_id = VALUES(account_id), "
                        + "risk_score = LEAST(1000, risk_score + VALUES(risk_score)), "
                        + "heartbeat_misses = heartbeat_misses + 1, "
                        + "last_flag_reason = VALUES(last_flag_reason), last_flagged_at = NOW()";
                break;
            default:
                return;
        }
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, playerId);
            ps.setInt(2, Math.max(0, accountId));
            ps.setInt(3, scoreDelta);
            ps.setString(4, reason);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("SecurityAuditDAO.upsertSuspicionScore error: " + e.getMessage() + "\n");
        }
    }

    private static String normalizeStrikeColumn(String col) {
        if (col == null) {
            return null;
        }
        switch (col.trim()) {
            case "speed_strikes":
            case "packet_strikes":
            case "econ_strikes":
            case "heartbeat_misses":
                return col.trim();
            default:
                return null;
        }
    }

    private static String normalizeCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            return "GENERAL";
        }
        return truncate(category.trim().toUpperCase(), 32);
    }

    private static String normalizeSeverity(String severity) {
        if (severity == null) {
            return "INFO";
        }
        String up = severity.trim().toUpperCase();
        switch (up) {
            case "INFO":
            case "WARN":
            case "HIGH":
            case "CRITICAL":
                return up;
            default:
                return "INFO";
        }
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
