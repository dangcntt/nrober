package database;

import data.LocalManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;
import player.Player;
import utils.Logger;

/**
 * Lưu trữ bền vững tùy chọn Hào Quang 3 lớp của người chơi (bảng player_aura_prefs).
 * Tự động tạo bảng nếu chưa tồn tại và bắt lỗi an toàn để không bao giờ làm crash login/save.
 */
public final class PlayerAuraPrefsDAO {

    private static final AtomicBoolean tableReady = new AtomicBoolean(false);

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS player_aura_prefs ("
            + "player_id BIGINT PRIMARY KEY, "
            + "override_aura_id INT NOT NULL DEFAULT -1, "
            + "override_ring_id INT NOT NULL DEFAULT -1, "
            + "override_front_id INT NOT NULL DEFAULT -1, "
            + "hide_aura TINYINT(1) NOT NULL DEFAULT 0, "
            + "dynamic_combat TINYINT(1) NOT NULL DEFAULT 0, "
            + "pet_aura_sync TINYINT(1) NOT NULL DEFAULT 0, "
            + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
            + ")";

    private static final String SELECT_SQL =
            "SELECT override_aura_id, override_ring_id, override_front_id, "
            + "hide_aura, dynamic_combat, pet_aura_sync "
            + "FROM player_aura_prefs WHERE player_id = ?";

    private static final String UPSERT_SQL =
            "INSERT INTO player_aura_prefs "
            + "(player_id, override_aura_id, override_ring_id, override_front_id, "
            + "hide_aura, dynamic_combat, pet_aura_sync) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "override_aura_id = VALUES(override_aura_id), "
            + "override_ring_id = VALUES(override_ring_id), "
            + "override_front_id = VALUES(override_front_id), "
            + "hide_aura = VALUES(hide_aura), "
            + "dynamic_combat = VALUES(dynamic_combat), "
            + "pet_aura_sync = VALUES(pet_aura_sync)";

    private PlayerAuraPrefsDAO() {
    }

    private static int sanitizeAuraId(int id) {
        return (id >= 285 && id <= 294) ? id : -1;
    }

    private static int sanitizeRingId(int id) {
        return (id >= 305 && id <= 314) ? id : -1;
    }

    private static int sanitizeFrontId(int id) {
        return (id >= 295 && id <= 304) ? id : -1;
    }

    private static synchronized void ensureTable(Connection con) {
        if (tableReady.get() || con == null) {
            return;
        }
        try (Statement st = con.createStatement()) {
            st.executeUpdate(CREATE_TABLE_SQL);
            tableReady.set(true);
        } catch (Exception e) {
            Logger.logException(PlayerAuraPrefsDAO.class, e, "Không thể tạo bảng player_aura_prefs");
        }
    }

    public static void load(Player player) {
        if (player == null || player.id <= 0 || player.isPet || player.isBot) {
            return;
        }
        try (Connection con = LocalManager.getConnection()) {
            ensureTable(con);
            if (!tableReady.get()) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(SELECT_SQL)) {
                ps.setLong(1, player.id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        player.customAuraOverrideId = sanitizeAuraId(rs.getInt("override_aura_id"));
                        player.customRingOverrideId = sanitizeRingId(rs.getInt("override_ring_id"));
                        player.customFrontOverrideId = sanitizeFrontId(rs.getInt("override_front_id"));
                        player.hideEquipAura = rs.getInt("hide_aura") != 0;
                        player.dynamicCombatAura = rs.getInt("dynamic_combat") != 0;
                        player.petAuraSync = rs.getInt("pet_aura_sync") != 0;
                    }
                    player.auraPrefsDirty = false;
                }
            }
        } catch (Exception e) {
            Logger.logException(PlayerAuraPrefsDAO.class, e, "Lỗi load player_aura_prefs cho " + player.id);
        }
    }

    public static void save(Player player) {
        if (player == null || !player.auraPrefsDirty) {
            return;
        }
        saveNow(player);
    }

    public static void saveNow(Player player) {
        if (player == null || player.id <= 0 || player.isPet || player.isBot) {
            return;
        }
        try (Connection con = LocalManager.getConnection()) {
            ensureTable(con);
            if (!tableReady.get()) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(UPSERT_SQL)) {
                ps.setLong(1, player.id);
                ps.setInt(2, sanitizeAuraId(player.customAuraOverrideId));
                ps.setInt(3, sanitizeRingId(player.customRingOverrideId));
                ps.setInt(4, sanitizeFrontId(player.customFrontOverrideId));
                ps.setInt(5, player.hideEquipAura ? 1 : 0);
                ps.setInt(6, player.dynamicCombatAura ? 1 : 0);
                ps.setInt(7, player.petAuraSync ? 1 : 0);
                ps.executeUpdate();
                player.auraPrefsDirty = false;
            }
        } catch (Exception e) {
            Logger.logException(PlayerAuraPrefsDAO.class, e, "Lỗi save player_aura_prefs cho " + player.id);
        }
    }
}
