package server.webadmin;

import com.google.gson.JsonArray;
import server.DBConnecter;

import java.io.File;
import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bộ cấu hình và tra cứu Icon nội bộ thuần bộ nhớ cho Desktop Control Panel (Java Swing).
 * Đã loại bỏ hoàn toàn HTTP Web Server / Web Panel / cổng mạng để tối ưu tuyệt đối RAM & CPU cho VPS.
 */
public final class WebAdminServer {

    private static WebAdminServer instance;

    private String serverName = "Vũ Trụ Ngọc Rồng";
    private String dbName = "nro";
    private int gamePort = 14445;

    private volatile long loadedIconEpoch = 0L;
    private final Map<Integer, Integer> headIconCache = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> itemIconCache = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> npcIconCache = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> flagIconCache = new ConcurrentHashMap<>();

    private WebAdminServer() {
        loadConfig();
    }

    public static synchronized WebAdminServer gI() {
        if (instance == null) {
            instance = new WebAdminServer();
        }
        return instance;
    }

    public int getGamePort() {
        return gamePort;
    }

    public String getServerName() {
        return serverName;
    }

    public String getDbName() {
        return dbName;
    }

    public void reloadConfig() {
        loadConfig();
    }

    private void loadConfig() {
        File cfgFile = new File("Config.properties");
        if (!cfgFile.isFile()) {
            return;
        }
        Properties p = new Properties();
        try (FileInputStream fis = new FileInputStream(cfgFile)) {
            p.load(fis);
            if (p.getProperty("server.name") != null && !p.getProperty("server.name").trim().isEmpty()) {
                serverName = p.getProperty("server.name").trim();
            }
            if (p.getProperty("server.port") != null && !p.getProperty("server.port").trim().isEmpty()) {
                gamePort = Integer.parseInt(p.getProperty("server.port").trim());
            }
            if (p.getProperty("database.name") != null && !p.getProperty("database.name").trim().isEmpty()) {
                dbName = p.getProperty("database.name").trim();
            }
        } catch (Exception ignored) {
        }
    }

    public synchronized void stop() {
        headIconCache.clear();
        itemIconCache.clear();
        npcIconCache.clear();
        flagIconCache.clear();
        loadedIconEpoch = 0L;
    }

    public void invalidateIconCache() {
        WebAdminCodec.bumpIconCacheEpoch();
        WebAdminMapRenderer.invalidateAllCaches();
        loadedIconEpoch = 0L;
        headIconCache.clear();
        itemIconCache.clear();
        npcIconCache.clear();
        flagIconCache.clear();
    }

    public File resolveIconFile(int iconId) {
        if (iconId <= 0) {
            return null;
        }
        int[] zooms = new int[]{2, 3, 4, 1};
        for (int z : zooms) {
            File f = new File("data/icon/x" + z + "/" + iconId + ".png");
            if (f.isFile()) {
                return f;
            }
        }
        return null;
    }

    public int resolveHeadIconId(int headId) {
        if (headId < 0) return -1;
        ensureIconCacheLoaded();
        return headIconCache.getOrDefault(headId, -1);
    }

    public int resolveItemIconId(int itemId) {
        if (itemId < 0) return -1;
        ensureIconCacheLoaded();
        return itemIconCache.getOrDefault(itemId, -1);
    }

    public int resolveNpcIconId(int npcId, int avatarFallback, int headFallback) {
        if (avatarFallback > 0 && resolveIconFile(avatarFallback) != null) {
            return avatarFallback;
        }
        ensureIconCacheLoaded();
        int cached = npcId >= 0 ? npcIconCache.getOrDefault(npcId, -1) : -1;
        if (cached > 0) return cached;
        if (headFallback >= 0) {
            int h = headIconCache.getOrDefault(headFallback, -1);
            if (h > 0) return h;
        }
        return avatarFallback;
    }

    public int resolveFlagIconId(int flagId) {
        if (flagId < 0) return -1;
        ensureIconCacheLoaded();
        return flagIconCache.getOrDefault(flagId, -1);
    }

    private void ensureIconCacheLoaded() {
        long targetEpoch = WebAdminCodec.getIconCacheEpoch();
        if (loadedIconEpoch == targetEpoch) {
            return;
        }
        synchronized (this) {
            targetEpoch = WebAdminCodec.getIconCacheEpoch();
            if (loadedIconEpoch == targetEpoch) {
                return;
            }
            headIconCache.clear();
            itemIconCache.clear();
            npcIconCache.clear();
            flagIconCache.clear();
            try (Connection con = DBConnecter.getConnectionServer(); Statement st = con.createStatement()) {
                try (ResultSet rs = st.executeQuery("SELECT id, DATA FROM part")) {
                    while (rs.next()) {
                        int partId = rs.getInt("id");
                        JsonArray arr = WebAdminCodec.parseArray(rs.getString("DATA"));
                        if (arr.size() > 0 && arr.get(0).isJsonArray() && arr.get(0).getAsJsonArray().size() > 0) {
                            int ic = WebAdminCodec.asInt(arr.get(0).getAsJsonArray().get(0), -1);
                            if (ic > 0) headIconCache.put(partId, ic);
                        }
                    }
                } catch (Exception ignored) {
                }
                try (ResultSet rs = st.executeQuery("SELECT head_id, avatar_id FROM head_avatar")) {
                    while (rs.next()) {
                        int hid = rs.getInt("head_id");
                        int aid = rs.getInt("avatar_id");
                        if (aid > 0) headIconCache.put(hid, aid);
                    }
                } catch (Exception ignored) {
                }
                try (ResultSet rs = st.executeQuery("SELECT id, icon_id FROM item_template")) {
                    while (rs.next()) {
                        itemIconCache.put(rs.getInt("id"), rs.getInt("icon_id"));
                    }
                } catch (Exception ignored) {
                }
                try (ResultSet rs = st.executeQuery("SELECT id, head, avatar FROM npc_template")) {
                    while (rs.next()) {
                        int nid = rs.getInt("id");
                        int head = rs.getInt("head");
                        int avatar = rs.getInt("avatar");
                        int resolved = -1;
                        if (avatar > 0 && resolveIconFile(avatar) != null) {
                            resolved = avatar;
                        } else if (head >= 0) {
                            resolved = headIconCache.getOrDefault(head, avatar > 0 ? avatar : -1);
                        }
                        if (resolved > 0) {
                            npcIconCache.put(nid, resolved);
                        }
                    }
                } catch (Exception ignored) {
                }
                try (ResultSet rs = st.executeQuery("SELECT id, icon_id FROM flag_bag")) {
                    while (rs.next()) {
                        int fid = rs.getInt("id");
                        int ic = rs.getInt("icon_id");
                        if (ic > 0) flagIconCache.put(fid, ic);
                    }
                } catch (Exception ignored) {
                }
                loadedIconEpoch = targetEpoch;
            } catch (Throwable ignored) {
            }
        }
    }
}
