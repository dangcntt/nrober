package server.webadmin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import server.DBConnecter;
import utils.Logger;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Bộ cấu hình và tra cứu Icon nội bộ thuần bộ nhớ cho Desktop Control Panel (Java Swing).
 * Đã loại bỏ hoàn toàn HTTP Web Server / Web Panel / cổng mạng để tối ưu tuyệt đối RAM & CPU cho VPS.
 */
public final class WebAdminServer {

    private static WebAdminServer instance;

    private String serverName = "Vũ Trụ Ngọc Rồng";
    private String dbName = "nro";
    private int gamePort = 14445;

    private boolean bridgeEnable = true;
    private String bridgeHost = "127.0.0.1";
    private int bridgePort = 18080;
    private static final String DEFAULT_BRIDGE_SECRET = "NROBEAR_LIVE_BRIDGE_2026_K9X7Q2M4";
    private volatile String bridgeSecret = "";
    private volatile String appEnv = "";
    private HttpServer bridgeServer;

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
        bridgeSecret = "";
        String envApp = System.getenv("APP_ENV");
        appEnv = envApp != null ? envApp.trim() : "";

        File cfgFile = new File("Config.properties");
        if (cfgFile.isFile()) {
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
                if (p.getProperty("webadmin.bridge.enable") != null) {
                    bridgeEnable = Boolean.parseBoolean(p.getProperty("webadmin.bridge.enable").trim());
                }
                if (p.getProperty("webadmin.bridge.host") != null && !p.getProperty("webadmin.bridge.host").trim().isEmpty()) {
                    bridgeHost = p.getProperty("webadmin.bridge.host").trim();
                }
                if (p.getProperty("webadmin.bridge.port") != null && !p.getProperty("webadmin.bridge.port").trim().isEmpty()) {
                    bridgePort = Integer.parseInt(p.getProperty("webadmin.bridge.port").trim());
                }
                if (appEnv.isEmpty()) {
                    String propEnv = p.getProperty("app.env");
                    if (propEnv == null || propEnv.trim().isEmpty()) {
                        propEnv = p.getProperty("APP_ENV");
                    }
                    if (propEnv != null && !propEnv.trim().isEmpty()) {
                        appEnv = propEnv.trim();
                    }
                }
                String propSecret = p.getProperty("webadmin.bridge.secret");
                if (propSecret == null || propSecret.trim().isEmpty()) {
                    propSecret = p.getProperty("JAVA_BRIDGE_SECRET");
                }
                if (propSecret != null && !propSecret.trim().isEmpty()) {
                    bridgeSecret = propSecret.trim();
                }
            } catch (Exception ignored) {
            }
        }
        if (bridgeSecret == null || bridgeSecret.isEmpty()) {
            String envSecret = System.getenv("JAVA_BRIDGE_SECRET");
            if (envSecret != null && !envSecret.trim().isEmpty()) {
                bridgeSecret = envSecret.trim();
            }
        }
        boolean isProd = isProdEnv();
        if (bridgeSecret == null || bridgeSecret.isEmpty()) {
            bridgeSecret = "";
            Logger.error("[WebAdminServer] webadmin.bridge.secret / JAVA_BRIDGE_SECRET is missing or blank; bridge will NOT start (fail-closed).\n");
        } else if (DEFAULT_BRIDGE_SECRET.equals(bridgeSecret)) {
            if (isProd) {
                bridgeSecret = "";
                Logger.error("[WebAdminServer] Refusing default placeholder JAVA_BRIDGE_SECRET in prod (APP_ENV=" + appEnv + "); bridge will NOT start (fail-closed).\n");
            } else {
                Logger.warning("[WebAdminServer] Using default placeholder JAVA_BRIDGE_SECRET in non-prod environment; set a strong unique webadmin.bridge.secret or env JAVA_BRIDGE_SECRET (rejected when APP_ENV=prod).\n");
            }
        }
    }

    private boolean isProdEnv() {
        return "prod".equalsIgnoreCase(appEnv) || "production".equalsIgnoreCase(appEnv);
    }

    /**
     * Khởi chạy HTTP Live Bridge nội bộ để Web Admin Panel PHP gọi trực tiếp WebAdminApiHandler
     * (Buff đồ Live Online không cần reload server hay out game).
     */
    public synchronized boolean startLocalBridge() {
        if (bridgeServer != null) {
            return true;
        }
        loadConfig();
        String secret = bridgeSecret;
        if (!bridgeEnable || bridgePort <= 0) {
            return false;
        }
        if (secret == null || secret.trim().isEmpty()) {
            Logger.error("[WebAdminBridge] Bridge disabled (fail-closed): missing/blank JAVA_BRIDGE_SECRET.\n");
            return false;
        }
        if (isProdEnv() && DEFAULT_BRIDGE_SECRET.equals(secret)) {
            Logger.error("[WebAdminBridge] Bridge disabled (fail-closed): default placeholder secret is forbidden when APP_ENV=prod.\n");
            return false;
        }
        try {
            bridgeServer = HttpServer.create(new InetSocketAddress(bridgeHost, bridgePort), 32);
            bridgeServer.setExecutor(new ThreadPoolExecutor(
                    2,
                    16,
                    60L,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(64),
                    r -> {
                        Thread t = new Thread(r, "WebAdmin-Bridge");
                        t.setDaemon(true);
                        return t;
                    },
                    new ThreadPoolExecutor.CallerRunsPolicy()
            ));
            bridgeServer.createContext("/health", this::handleBridgeHealth);
            bridgeServer.createContext("/api", this::handleBridgeApi);
            bridgeServer.start();
            Logger.success("[WebAdminBridge] Live Bridge sẵn sàng tại http://" + bridgeHost + ":" + bridgePort + "\n");
            return true;
        } catch (IOException ex) {
            Logger.error("[WebAdminBridge] Không thể mở Live Bridge trên " + bridgeHost + ":" + bridgePort + ": " + ex.getMessage() + "\n");
            bridgeServer = null;
            return false;
        }
    }

    private boolean isBridgeAuthorized(HttpExchange ex) {
        String provided = ex.getRequestHeaders().getFirst("X-Bridge-Secret");
        if (provided == null || provided.isEmpty() || bridgeSecret == null || bridgeSecret.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                bridgeSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void handleBridgeHealth(HttpExchange ex) throws IOException {
        if (!isBridgeAuthorized(ex)) {
            sendJson(ex, 403, "{\"ok\":false,\"message\":\"Unauthorized bridge secret\"}");
            return;
        }
        JsonObject res = new JsonObject();
        res.addProperty("ok", true);
        res.addProperty("bridge", "online");
        res.addProperty("server_name", serverName);
        res.addProperty("game_port", gamePort);
        boolean srvOn = server.ServerManager.isRunning;
        int onlineCount = 0;
        try {
            if (srvOn && server.Client.gI() != null && server.Client.gI().getPlayers() != null) {
                onlineCount = server.Client.gI().getPlayers().size();
            }
        } catch (Exception ignored) {
        }
        res.addProperty("server_online", srvOn);
        res.addProperty("online_players", onlineCount);
        sendJson(ex, 200, res.toString());
    }

    private void handleBridgeApi(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"ok\":false,\"message\":\"Method not allowed\"}");
            return;
        }
        if (!isBridgeAuthorized(ex)) {
            sendJson(ex, 403, "{\"ok\":false,\"message\":\"Unauthorized bridge secret\"}");
            return;
        }
        try {
            String raw = readBodyUtf8(ex.getRequestBody());
            JsonElement parsed = new JsonParser().parse(raw == null || raw.isEmpty() ? "{}" : raw);
            JsonObject req = parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject();
            String reqMethod = WebAdminCodec.getStr(req, "method", "POST");
            String action = WebAdminCodec.getStr(req, "action", "");
            int adminId = WebAdminCodec.getInt(req, "admin_id", -1);
            String adminUser = WebAdminCodec.getStr(req, "admin_user", "WebAdmin");
            JsonObject payload = (req.has("payload") && req.get("payload").isJsonObject())
                    ? req.getAsJsonObject("payload") : new JsonObject();

            int[] status = new int[]{200};
            JsonObject out = WebAdminApiHandler.execute(reqMethod, action, payload, adminId, adminUser, status);
            sendJson(ex, status[0], out != null ? out.toString() : "{\"ok\":false,\"message\":\"Empty response\"}");
        } catch (Exception e) {
            JsonObject err = new JsonObject();
            err.addProperty("ok", false);
            err.addProperty("message", "Bridge error: " + e.getMessage());
            sendJson(ex, 500, err.toString());
        }
    }

    private static String readBodyUtf8(InputStream is) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            baos.write(buf, 0, n);
            if (baos.size() > 2 * 1024 * 1024) {
                throw new IOException("Payload too large");
            }
        }
        return baos.toString(StandardCharsets.UTF_8);
    }

    private static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    public synchronized void stop() {
        if (bridgeServer != null) {
            try {
                bridgeServer.stop(0);
            } catch (Exception ignored) {
            }
            bridgeServer = null;
        }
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
