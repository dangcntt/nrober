package database;

import data.LocalManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import player.Player;
import utils.Logger;

/**
 * Lưu trữ bền vững tùy chọn Hào Quang 3 lớp của người chơi (bảng player_aura_prefs).
 * Tự động tạo bảng nếu chưa tồn tại và bắt lỗi an toàn để không bao giờ làm crash login/save.
 */
public final class PlayerAuraPrefsDAO {

    private static final long ENSURE_RETRY_BACKOFF_MS = 60_000L;
    private static final long SAVE_COOLDOWN_MS = 2_000L;
    private static final int MAX_COOLDOWN_ENTRIES = 4096;

    private static final Object TABLE_LOCK = new Object();
    private static final AtomicBoolean tableReady = new AtomicBoolean(false);
    private static volatile long nextEnsureRetryMs = 0L;
    private static final ConcurrentHashMap<Long, Long> lastSaveMs = new ConcurrentHashMap<>();
    private static final ExecutorService SAVE_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AuraPrefs-DB-Save");
        t.setDaemon(true);
        return t;
    });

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

    private static void ensureTable(Connection con) {
        if (tableReady.get() || con == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextEnsureRetryMs) {
            return;
        }
        synchronized (TABLE_LOCK) {
            if (tableReady.get()) {
                return;
            }
            now = System.currentTimeMillis();
            if (now < nextEnsureRetryMs) {
                return;
            }
            try (Statement st = con.createStatement()) {
                st.executeUpdate(CREATE_TABLE_SQL);
                tableReady.set(true);
                nextEnsureRetryMs = 0L;
            } catch (Exception e) {
                nextEnsureRetryMs = now + ENSURE_RETRY_BACKOFF_MS;
                Logger.logException(PlayerAuraPrefsDAO.class, e, "Không thể tạo bảng player_aura_prefs (thử lại sau 60s)");
            }
        }
    }

    public static void load(Player player) {
        if (player == null || player.id <= 0 || player.isPet || player.isBot) {
            return;
        }
        if (!tableReady.get() && System.currentTimeMillis() < nextEnsureRetryMs) {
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
        if (player == null || !player.auraPrefsDirty || player.id <= 0 || player.isPet || player.isBot) {
            return;
        }
        if (!tableReady.get() && System.currentTimeMillis() < nextEnsureRetryMs) {
            return;
        }
        executeUpsert(player,
                player.id,
                sanitizeAuraId(player.customAuraOverrideId),
                sanitizeRingId(player.customRingOverrideId),
                sanitizeFrontId(player.customFrontOverrideId),
                player.hideEquipAura,
                player.dynamicCombatAura,
                player.petAuraSync);
    }

    public static void saveNow(Player player) {
        if (player == null || player.id <= 0 || player.isPet || player.isBot) {
            return;
        }
        long now = System.currentTimeMillis();
        if (!tableReady.get() && now < nextEnsureRetryMs) {
            player.auraPrefsDirty = true;
            return;
        }
        if (lastSaveMs.size() > MAX_COOLDOWN_ENTRIES) {
            lastSaveMs.entrySet().removeIf(e -> now - e.getValue() >= SAVE_COOLDOWN_MS);
        }
        Long prev = lastSaveMs.get(player.id);
        if (prev != null && now - prev < SAVE_COOLDOWN_MS) {
            player.auraPrefsDirty = true;
            return;
        }
        lastSaveMs.put(player.id, now);
        final long playerId = player.id;
        final int snapAura = sanitizeAuraId(player.customAuraOverrideId);
        final int snapRing = sanitizeRingId(player.customRingOverrideId);
        final int snapFront = sanitizeFrontId(player.customFrontOverrideId);
        final boolean snapHide = player.hideEquipAura;
        final boolean snapDynamic = player.dynamicCombatAura;
        final boolean snapPetSync = player.petAuraSync;
        player.auraPrefsDirty = true;
        SAVE_EXECUTOR.execute(() -> executeUpsert(player, playerId, snapAura, snapRing, snapFront,
                snapHide, snapDynamic, snapPetSync));
    }

    private static void executeUpsert(Player player, long playerId, int snapAura, int snapRing, int snapFront,
            boolean snapHide, boolean snapDynamic, boolean snapPetSync) {
        if (!tableReady.get() && System.currentTimeMillis() < nextEnsureRetryMs) {
            return;
        }
        try (Connection con = LocalManager.getConnection()) {
            ensureTable(con);
            if (!tableReady.get()) {
                return;
            }
            try (PreparedStatement ps = con.prepareStatement(UPSERT_SQL)) {
                ps.setLong(1, playerId);
                ps.setInt(2, snapAura);
                ps.setInt(3, snapRing);
                ps.setInt(4, snapFront);
                ps.setInt(5, snapHide ? 1 : 0);
                ps.setInt(6, snapDynamic ? 1 : 0);
                ps.setInt(7, snapPetSync ? 1 : 0);
                ps.executeUpdate();
                if (sanitizeAuraId(player.customAuraOverrideId) == snapAura
                        && sanitizeRingId(player.customRingOverrideId) == snapRing
                        && sanitizeFrontId(player.customFrontOverrideId) == snapFront
                        && player.hideEquipAura == snapHide
                        && player.dynamicCombatAura == snapDynamic
                        && player.petAuraSync == snapPetSync) {
                    player.auraPrefsDirty = false;
                }
            }
        } catch (Exception e) {
            player.auraPrefsDirty = true;
            Logger.logException(PlayerAuraPrefsDAO.class, e, "Lỗi save player_aura_prefs cho " + playerId);
        }
    }
}
