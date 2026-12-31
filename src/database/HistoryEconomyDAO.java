package database;

import server.DBConnecter;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ghi log truy vết Chợ Ký Gửi & Giftcode (history_economy) bất đồng bộ trên
 * daemon thread riêng, không chặn game loop. Tự động tạo bảng nếu chưa có.
 */
public final class HistoryEconomyDAO {

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS history_economy ("
            + "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
            + "action_type VARCHAR(32) NOT NULL,"
            + "player_id BIGINT NOT NULL,"
            + "player_name VARCHAR(64) NOT NULL,"
            + "account_id INT NOT NULL DEFAULT 0,"
            + "counterparty_id BIGINT NOT NULL DEFAULT 0,"
            + "ref_code VARCHAR(64) NOT NULL DEFAULT '',"
            + "item_id INT NOT NULL DEFAULT -1,"
            + "item_name VARCHAR(120) NOT NULL DEFAULT '',"
            + "quantity INT NOT NULL DEFAULT 1,"
            + "currency VARCHAR(24) NOT NULL DEFAULT '',"
            + "amount BIGINT NOT NULL DEFAULT 0,"
            + "detail TEXT,"
            + "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "KEY idx_he_player_time (player_id, created_at),"
            + "KEY idx_he_action_time (action_type, created_at),"
            + "KEY idx_he_ref (ref_code),"
            + "KEY idx_he_created (created_at)"
            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

    private static final String INSERT_SQL =
            "INSERT INTO history_economy "
            + "(action_type, player_id, player_name, account_id, counterparty_id, "
            + "ref_code, item_id, item_name, quantity, currency, amount, detail) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "economy-history-writer");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean tableReady = false;

    private HistoryEconomyDAO() {
    }

    public static void insertAsync(
            String actionType,
            long playerId,
            String playerName,
            int accountId,
            long counterpartyId,
            String refCode,
            int itemId,
            String itemName,
            int quantity,
            String currency,
            long amount,
            String detail) {

        final String safeAction = truncate(actionType, 32);
        final String safeName = truncate(playerName, 64);
        final String safeRef = truncate(refCode, 64);
        final String safeItemName = truncate(itemName, 120);
        final int safeQty = Math.max(0, quantity);
        final String safeCurrency = truncate(currency, 24);
        final long safeAmount = Math.max(0L, amount);
        final String safeDetail = truncate(detail, 2000);

        EXEC.submit(() -> {
            try (Connection con = DBConnecter.getConnectionServer()) {
                ensureTable(con);
                try (PreparedStatement ps = con.prepareStatement(INSERT_SQL)) {
                    ps.setString(1, safeAction);
                    ps.setLong(2, playerId);
                    ps.setString(3, safeName);
                    ps.setInt(4, Math.max(0, accountId));
                    ps.setLong(5, counterpartyId);
                    ps.setString(6, safeRef);
                    ps.setInt(7, itemId);
                    ps.setString(8, safeItemName);
                    ps.setInt(9, safeQty);
                    ps.setString(10, safeCurrency);
                    ps.setLong(11, safeAmount);
                    ps.setString(12, safeDetail);
                    ps.executeUpdate();
                }
            } catch (Exception e) {
                Logger.error("HistoryEconomyDAO.insert error: " + e.getMessage() + "\n");
            }
        });
    }

    private static void ensureTable(Connection con) throws Exception {
        if (tableReady) {
            return;
        }
        synchronized (HistoryEconomyDAO.class) {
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
