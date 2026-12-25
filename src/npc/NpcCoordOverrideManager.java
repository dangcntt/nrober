package npc;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import utils.Logger;

/**
 * Lưu đè tọa độ NPC chỉnh nóng từ Web Admin để giữ nguyên sau khi restart server.
 * Định dạng file properties: origMapId:tempId=targetMapId,cx,cy
 */
public final class NpcCoordOverrideManager {

    public static final String CONFIG_FILE = "npc_coords_override.properties";
    private static final Map<String, int[]> OVERRIDES = new ConcurrentHashMap<>();
    private static volatile boolean loaded = false;

    private NpcCoordOverrideManager() {
    }

    private static String makeKey(int origMapId, int tempId) {
        return origMapId + ":" + tempId;
    }

    private static void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    public static synchronized void load() {
        OVERRIDES.clear();
        File f = new File(CONFIG_FILE);
        if (!f.exists()) {
            loaded = true;
            return;
        }
        Properties p = new Properties();
        try (FileInputStream fis = new FileInputStream(f)) {
            p.load(fis);
            for (String key : p.stringPropertyNames()) {
                String raw = p.getProperty(key, "").trim();
                if (raw.isEmpty()) {
                    continue;
                }
                String[] parts = raw.split(",");
                if (parts.length == 3) {
                    int targetMapId = Integer.parseInt(parts[0].trim());
                    int cx = Integer.parseInt(parts[1].trim());
                    int cy = Integer.parseInt(parts[2].trim());
                    OVERRIDES.put(key.trim(), new int[]{targetMapId, cx, cy});
                }
            }
        } catch (Exception e) {
            Logger.error("Lỗi đọc " + CONFIG_FILE + ": " + e.getMessage() + "\n");
        }
        loaded = true;
    }

    public static int[] getOverride(int origMapId, int tempId) {
        ensureLoaded();
        int[] val = OVERRIDES.get(makeKey(origMapId, tempId));
        return val != null ? new int[]{val[0], val[1], val[2]} : null;
    }

    public static synchronized void saveOverride(int origMapId, int tempId, int targetMapId, int cx, int cy) {
        ensureLoaded();
        OVERRIDES.put(makeKey(origMapId, tempId), new int[]{targetMapId, cx, cy});
        persist();
    }

    public static synchronized void clearOverride(int origMapId, int tempId) {
        ensureLoaded();
        if (OVERRIDES.remove(makeKey(origMapId, tempId)) != null) {
            persist();
        }
    }

    private static void persist() {
        Properties p = new Properties();
        for (Map.Entry<String, int[]> e : OVERRIDES.entrySet()) {
            int[] v = e.getValue();
            p.setProperty(e.getKey(), v[0] + "," + v[1] + "," + v[2]);
        }
        try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
            p.store(fos, "NPC coordinate overrides (origMapId:tempId=targetMapId,cx,cy)");
        } catch (Exception e) {
            Logger.error("Lỗi ghi " + CONFIG_FILE + ": " + e.getMessage() + "\n");
        }
    }
}
