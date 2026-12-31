package database;

import server.DBConnecter;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ghi lịch sử đập đồ nhân vật (history_combine) bất đồng bộ trên daemon thread
 * riêng, không chặn game loop. Tự động tạo bảng nếu chưa tồn tại.
 */
public final class HistoryCombineDAO {

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS history_combine ("
            + "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
            + "player_id BIGINT NOT NULL,"
            + "player_name VARCHAR(64) NOT NULL,"
            + "account_id INT NOT NULL DEFAULT 0,"
            + "combine_type INT NOT NULL,"
            + "combine_name VARCHAR(100) NOT NULL,"
            + "status VARCHAR(16) NOT NULL,"
            + "attempts INT NOT NULL DEFAULT 1,"
            + "item_id INT NOT NULL DEFAULT -1,"
            + "item_name VARCHAR(120) NOT NULL DEFAULT '',"
            + "before_summary TEXT,"
            + "after_summary TEXT,"
            + "gold_spent BIGINT NOT NULL DEFAULT 0,"
            + "gem_spent INT NOT NULL DEFAULT 0,"
            + "ruby_spent INT NOT NULL DEFAULT 0,"
            + "ratio FLOAT NOT NULL DEFAULT 0,"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "KEY idx_hc_player_time (player_id, created_at),"
            + "KEY idx_hc_name_time (player_name, created_at),"
            + "KEY idx_hc_type_status_time (combine_type, status, created_at),"
            + "KEY idx_hc_created (created_at)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

    private static final String INSERT_SQL =
            "INSERT INTO history_combine "
            + "(player_id, player_name, account_id, combine_type, combine_name, status, attempts, "
            + "item_id, item_name, before_summary, after_summary, gold_spent, gem_spent, ruby_spent, ratio) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "combine-history-writer");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean tableReady = false;

    private HistoryCombineDAO() {
    }

    public static void insertAsync(
            long playerId,
            String playerName,
            int accountId,
            int combineType,
            String combineName,
            String status,
            int attempts,
            int itemId,
            String itemName,
            String beforeSummary,
            String afterSummary,
            long goldSpent,
            int gemSpent,
            int rubySpent,
            float ratio) {

        final String safeName = truncate(playerName, 64);
        final String safeCombineName = truncate(combineName, 100);
        final String safeStatus = truncate(status, 16);
        final int safeAttempts = Math.max(1, attempts);
        final String safeItemName = truncate(itemName, 120);
        final String safeBefore = truncate(beforeSummary, 4000);
        final String safeAfter = truncate(afterSummary, 4000);
        final long safeGold = Math.max(0L, goldSpent);
        final int safeGem = Math.max(0, gemSpent);
        final int safeRuby = Math.max(0, rubySpent);
        final float safeRatio = Float.isFinite(ratio) ? Math.max(0f, ratio) : 0f;

        EXEC.submit(() -> {
            try (Connection con = DBConnecter.getConnectionServer()) {
                ensureTable(con);
                try (PreparedStatement ps = con.prepareStatement(INSERT_SQL)) {
                    ps.setLong(1, playerId);
                    ps.setString(2, safeName);
                    ps.setInt(3, Math.max(0, accountId));
                    ps.setInt(4, combineType);
                    ps.setString(5, safeCombineName);
                    ps.setString(6, safeStatus);
                    ps.setInt(7, safeAttempts);
                    ps.setInt(8, itemId);
                    ps.setString(9, safeItemName);
                    ps.setString(10, safeBefore);
                    ps.setString(11, safeAfter);
                    ps.setLong(12, safeGold);
                    ps.setInt(13, safeGem);
                    ps.setInt(14, safeRuby);
                    ps.setFloat(15, safeRatio);
                    ps.executeUpdate();
                }
            } catch (Exception e) {
                Logger.error("HistoryCombineDAO.insert error: " + e.getMessage() + "\n");
            }
        });
    }

    private static void ensureTable(Connection con) throws Exception {
        if (tableReady) {
            return;
        }
        synchronized (HistoryCombineDAO.class) {
            if (tableReady) {
                return;
            }
            try (Statement st = con.createStatement()) {
                st.executeUpdate(CREATE_TABLE_SQL);
                tableReady = true;
            }
        }
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
