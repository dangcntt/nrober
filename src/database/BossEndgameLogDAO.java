package database;

import player.Player;
import server.DBConnecter;
import utils.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ghi log hạ Siêu Boss Endgame bất đồng bộ (không chặn game loop) để hiển thị BXH & rơi đồ hiếm trên web.
 */
public final class BossEndgameLogDAO {

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "boss-endgame-log-writer");
        t.setDaemon(true);
        return t;
    });

    private BossEndgameLogDAO() {
    }

    public static void logKill(Player killer, int bossId, String bossName, int mapId, String rareDropSummary) {
        if (killer == null || !killer.isPl()) {
            return;
        }
        final long playerId = killer.id;
        final String playerName = killer.name != null ? killer.name : "Unknown";
        final String safeBossName = bossName != null ? bossName : ("Boss " + bossId);
        final String safeDrop = rareDropSummary != null ? rareDropSummary : "";
        EXEC.submit(() -> {
            try (Connection con = DBConnecter.getConnectionServer();
                 PreparedStatement ps = con.prepareStatement(
                         "INSERT INTO boss_endgame_logs (player_id, player_name, boss_id, boss_name, map_id, rare_drop) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setLong(1, playerId);
                ps.setString(2, playerName);
                ps.setInt(3, bossId);
                ps.setString(4, safeBossName);
                ps.setInt(5, mapId);
                ps.setString(6, safeDrop);
                ps.executeUpdate();
            } catch (Exception e) {
                Logger.error("BossEndgameLogDAO error: " + e.getMessage() + "\n");
            }
        });
    }
}
