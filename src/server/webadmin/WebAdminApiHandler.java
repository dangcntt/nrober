package server.webadmin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import data.LocalManager;
import database.PlayerDAO;
import database.ShopDAO;
import consts.ConstNpc;
import event.EventManager;
import item.Item;
import item.Item.ItemOption;
import managers.GiftCodeManager;
import map.WayPoint;
import map.Zone;
import map.service.MapService;
import network.SessionManager;
import npc.Npc;
import npc.NpcCoordOverrideManager;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import player.Player;
import player_system.GiftCode;
import player_system.Template.NpcTemplate;
import server.Client;
import server.DBConnecter;
import server.Maintenance;
import server.Manager;
import server.ServerManager;
import server.ServerNotify;
import services.InventoryService;
import services.ItemService;
import services.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Xử lý toàn bộ các API quản trị (/Api/Admin) tích hợp trực tiếp với DBConnecter & JVM Game Server.
 */
public final class WebAdminApiHandler {

    private static final Instant BOOT_INSTANT = Instant.now();

    private static final class ApiResponse {
        public final int httpStatus;
        public final JsonObject body;

        public ApiResponse(int httpStatus, JsonObject body) {
            this.httpStatus = httpStatus;
            this.body = body;
        }
    }

    private static ApiResponse ok(String message, JsonObject extra) {
        JsonObject res = extra != null ? extra : new JsonObject();
        res.addProperty("status", "success");
        res.addProperty("message", message);
        return new ApiResponse(200, res);
    }

    private static ApiResponse ok(String message) {
        return ok(message, null);
    }

    private static ApiResponse err(int code, String message) {
        JsonObject res = new JsonObject();
        res.addProperty("status", "error");
        res.addProperty("message", message);
        return new ApiResponse(code, res);
    }

    private static boolean flushAndKickOnlinePlayer(int playerId) {
        Player onlinePl = findOnlinePlayer(playerId);
        if (onlinePl == null) {
            return false;
        }
        try {
            PlayerDAO.updatePlayer(onlinePl);
        } catch (Exception ignored) {
        }
        if (onlinePl.getSession() != null) {
            Client.gI().kickSession(onlinePl.getSession());
        }
        long deadline = System.currentTimeMillis() + 500L;
        while (System.currentTimeMillis() < deadline && findOnlinePlayer(playerId) != null) {
            try {
                Thread.sleep(25L);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return findOnlinePlayer(playerId) == null;
    }

    private static boolean isDigits(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static Integer tryParsePositiveInt(String s) {
        if (!isDigits(s)) {
            return null;
        }
        try {
            int val = Integer.parseInt(s);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isIntString(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        int start = (s.charAt(0) == '-') ? 1 : 0;
        if (start == s.length()) {
            return false;
        }
        for (int i = start; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static JsonObject rowToJson(ResultSet rs, ResultSetMetaData md) throws SQLException {
        JsonObject obj = new JsonObject();
        int cols = md.getColumnCount();
        SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (int i = 1; i <= cols; i++) {
            String label = md.getColumnLabel(i);
            int type = md.getColumnType(i);
            Object val = rs.getObject(i);
            if (val == null) {
                obj.add(label, JsonNull.INSTANCE);
            } else if (val instanceof Number) {
                if (type == Types.FLOAT || type == Types.DOUBLE || type == Types.DECIMAL || type == Types.NUMERIC) {
                    obj.addProperty(label, ((Number) val).doubleValue());
                } else {
                    obj.addProperty(label, ((Number) val).longValue());
                }
            } else if (val instanceof Boolean) {
                obj.addProperty(label, ((Boolean) val) ? 1 : 0);
            } else if (val instanceof Timestamp) {
                obj.addProperty(label, tsFmt.format((Timestamp) val));
            } else if (val instanceof java.util.Date) {
                obj.addProperty(label, tsFmt.format((java.util.Date) val));
            } else {
                obj.addProperty(label, String.valueOf(val));
            }
        }
        return obj;
    }

    private static JsonArray rsToArray(ResultSet rs) throws SQLException {
        JsonArray arr = new JsonArray();
        ResultSetMetaData md = rs.getMetaData();
        while (rs.next()) {
            arr.add(rowToJson(rs, md));
        }
        return arr;
    }

    private static long queryScalarLong(Connection con, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private static String queryScalarString(Connection con, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static JsonArray queryArray(Connection con, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rsToArray(rs);
            }
        }
    }

    private static Map<Integer, String> loadOptionMap(Connection con) throws SQLException {
        Map<Integer, String> map = new HashMap<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT id, NAME FROM item_option_template")) {
            while (rs.next()) {
                map.put(rs.getInt("id"), rs.getString("NAME"));
            }
        }
        return map;
    }

    private static Map<Integer, JsonObject> loadItemInfoBulk(Connection con, Set<Integer> ids) throws SQLException {
        Map<Integer, JsonObject> out = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return out;
        }
        List<Integer> clean = new ArrayList<>();
        for (Integer id : ids) {
            if (id != null && id >= 0) {
                clean.add(id);
            }
        }
        if (clean.isEmpty()) {
            return out;
        }
        StringBuilder sb = new StringBuilder("SELECT id, NAME, icon_id, TYPE, gender, description FROM item_template WHERE id IN (");
        for (int i = 0; i < clean.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append('?');
        }
        sb.append(')');
        try (PreparedStatement ps = con.prepareStatement(sb.toString())) {
            for (int i = 0; i < clean.size(); i++) {
                ps.setInt(i + 1, clean.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JsonObject info = new JsonObject();
                    int id = rs.getInt("id");
                    info.addProperty("id", id);
                    info.addProperty("name", rs.getString("NAME"));
                    info.addProperty("icon_id", rs.getInt("icon_id"));
                    info.addProperty("type", rs.getInt("TYPE"));
                    info.addProperty("gender", rs.getInt("gender"));
                    info.addProperty("description", rs.getString("description") != null ? rs.getString("description") : "");
                    out.put(id, info);
                }
            }
        }
        return out;
    }

    private static JsonArray enrichOptions(Map<Integer, String> optMap, JsonArray options) {
        JsonArray res = new JsonArray();
        if (options == null) {
            return res;
        }
        for (int i = 0; i < options.size(); i++) {
            JsonElement el = options.get(i);
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject o = el.getAsJsonObject();
            int oid = o.has("id") ? WebAdminCodec.getInt(o, "id", 0) : WebAdminCodec.getInt(o, "option_id", 0);
            int param = WebAdminCodec.getInt(o, "param", 0);
            String tpl = optMap.getOrDefault(oid, "Option #" + oid);
            JsonObject row = new JsonObject();
            row.addProperty("id", oid);
            row.addProperty("param", param);
            row.addProperty("tpl_name", tpl);
            row.addProperty("label", WebAdminCodec.formatOptionName(tpl, param));
            if (o.has("activeCard")) {
                row.addProperty("activeCard", WebAdminCodec.getInt(o, "activeCard", 0));
            }
            res.add(row);
        }
        return res;
    }

    private static void enrichSlots(JsonArray slots, Map<Integer, JsonObject> itemMap, Map<Integer, String> optMap) {
        if (slots == null) {
            return;
        }
        for (int i = 0; i < slots.size(); i++) {
            JsonObject s = slots.get(i).getAsJsonObject();
            int id = WebAdminCodec.getInt(s, "id", -1);
            JsonObject info = id >= 0 ? itemMap.get(id) : null;
            s.addProperty("name", info != null ? WebAdminCodec.getStr(info, "name", "Item #" + id) : (id >= 0 ? "Item #" + id : "Ô trống"));
            s.addProperty("icon_id", info != null ? WebAdminCodec.getInt(info, "icon_id", -1) : -1);
            s.add("options", enrichOptions(optMap, s.getAsJsonArray("options")));
        }
    }

    private static boolean isPlayerOnline(int playerId) {
        try {
            return ServerManager.isRunning && Client.gI().getPlayerByID(playerId) != null;
        } catch (Exception e) {
            return false;
        }
    }

    private static Player findOnlinePlayer(int playerId) {
        try {
            return ServerManager.isRunning ? Client.gI().getPlayerByID(playerId) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static JsonArray sanitizeItemOptions(JsonArray rawOptions) {
        JsonArray clean = new JsonArray();
        if (rawOptions == null) {
            return clean;
        }
        for (int i = 0; i < rawOptions.size(); i++) {
            JsonElement el = rawOptions.get(i);
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject o = el.getAsJsonObject();
            int oid = WebAdminCodec.getInt(o, "id", -1);
            int prm = WebAdminCodec.getInt(o, "param", 0);
            if (oid >= 0) {
                JsonObject cleanOpt = new JsonObject();
                cleanOpt.addProperty("id", oid);
                cleanOpt.addProperty("param", prm);
                clean.add(cleanOpt);
            }
        }
        return clean;
    }

    private static void reloadShopRuntimeSafe() {
        if (!ServerManager.isRunning) {
            return;
        }
        try {
            Manager.reloadShop();
        } catch (Exception e) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                Manager.SHOPS = ShopDAO.getShops(con);
            } catch (Exception ignored) {
            }
        }
    }

    private static int reloadGiftcodeRuntimeSafe() {
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM giftcode");
             ResultSet rs = ps.executeQuery()) {
            List<GiftCode> loaded = new ArrayList<>();
            while (rs.next()) {
                GiftCode gc = new GiftCode();
                gc.code = rs.getString("code");
                gc.id = rs.getInt("id");
                gc.countLeft = rs.getInt("count_left");
                gc.datecreate = rs.getTimestamp("datecreate");
                gc.dateexpired = rs.getTimestamp("expired");
                String detailJson = rs.getString("detail");
                if (detailJson != null && !detailJson.isEmpty()) {
                    Object parsed = JSONValue.parse(detailJson);
                    if (parsed instanceof JSONArray) {
                        JSONArray jar = (JSONArray) parsed;
                        for (Object itemObj : jar) {
                            if (!(itemObj instanceof JSONObject)) continue;
                            JSONObject jsonObj = (JSONObject) itemObj;
                            int itemId = jsonObj.get("id") != null ? Integer.parseInt(String.valueOf(jsonObj.get("id"))) : -1;
                            int quantity = jsonObj.get("quantity") != null ? Integer.parseInt(String.valueOf(jsonObj.get("quantity"))) : 1;
                            if (itemId < 0) continue;
                            ArrayList<ItemOption> optionList = new ArrayList<>();
                            Object optRaw = jsonObj.get("options");
                            if (optRaw instanceof JSONArray) {
                                for (Object oObj : (JSONArray) optRaw) {
                                    if (oObj instanceof JSONObject) {
                                        JSONObject oJson = (JSONObject) oObj;
                                        int oid = oJson.get("id") != null ? Integer.parseInt(String.valueOf(oJson.get("id"))) : 0;
                                        int prm = oJson.get("param") != null ? Integer.parseInt(String.valueOf(oJson.get("param"))) : 0;
                                        optionList.add(new ItemOption(oid, prm));
                                    }
                                }
                            }
                            gc.option.put(itemId, optionList);
                            gc.detail.put(itemId, quantity);
                        }
                    }
                }
                loaded.add(gc);
            }
            GiftCodeManager mgr = GiftCodeManager.gI();
            synchronized (mgr) {
                mgr.listGiftCode.clear();
                mgr.listGiftCode.addAll(loaded);
            }
            return loaded.size();
        } catch (Exception e) {
            return -1;
        }
    }

    private static int reloadNpcRuntimeSafe() {
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM npc_template");
             ResultSet rs = ps.executeQuery()) {
            List<NpcTemplate> loaded = new ArrayList<>();
            while (rs.next()) {
                NpcTemplate npcTemp = new NpcTemplate();
                npcTemp.id = rs.getByte("id");
                npcTemp.name = rs.getString("NAME");
                npcTemp.head = rs.getShort("head");
                npcTemp.body = rs.getShort("body");
                npcTemp.leg = rs.getShort("leg");
                npcTemp.avatar = rs.getInt("avatar");
                loaded.add(npcTemp);
            }
            Manager.NPC_TEMPLATES = new CopyOnWriteArrayList<>(loaded);
            return loaded.size();
        } catch (Exception e) {
            return -1;
        }
    }

    public static JsonObject collectServerAndJvmStatus() {
        int port = ServerManager.PORT > 0 ? ServerManager.PORT : WebAdminCodec.readConfiguredGamePort();
        boolean tcpOnline = ServerManager.isRunning;
        long latencyMs = tcpOnline ? 1L : 0L;
        if (!tcpOnline) {
            long t0 = System.nanoTime();
            try (Socket sock = new Socket()) {
                sock.connect(new InetSocketAddress("127.0.0.1", port), 120);
                tcpOnline = true;
                latencyMs = Math.max(1L, (System.nanoTime() - t0) / 1_000_000L);
            } catch (Exception ignored) {
            }
        }

        double cpu = 0.0;
        try {
            OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
            if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
                double load = ((com.sun.management.OperatingSystemMXBean) osBean).getProcessCpuLoad();
                if (!Double.isNaN(load) && load >= 0) {
                    cpu = Math.round(load * 1000.0) / 10.0;
                }
            }
        } catch (Exception ignored) {
        }

        long maxMem = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long totalMem = Runtime.getRuntime().totalMemory() / (1024 * 1024);
        long freeMem = Runtime.getRuntime().freeMemory() / (1024 * 1024);
        long usedMem = Math.max(0L, totalMem - freeMem);
        int threads = Thread.activeCount();

        int sessions = 0;
        int onlineCount = 0;
        JsonArray onlinePlayers = new JsonArray();
        try {
            if (ServerManager.isRunning) {
                if (SessionManager.gI() != null && SessionManager.gI().getSessions() != null) {
                    sessions = SessionManager.gI().getSessions().size();
                }
                if (Client.gI() != null && Client.gI().getPlayers() != null) {
                    List<Player> snapshot = new ArrayList<>(Client.gI().getPlayers());
                    onlineCount = snapshot.size();
                    for (int i = 0; i < Math.min(30, snapshot.size()); i++) {
                        Player pl = snapshot.get(i);
                        if (pl == null) continue;
                        JsonObject po = new JsonObject();
                        po.addProperty("id", pl.id);
                        po.addProperty("name", pl.name);
                        po.addProperty("head", pl.getHead());
                        po.addProperty("gender", pl.gender);
                        po.addProperty("map_name", (pl.zone != null && pl.zone.map != null) ? pl.zone.map.mapName : "—");
                        po.addProperty("zone_id", pl.zone != null ? pl.zone.zoneId : 0);
                        onlinePlayers.add(po);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        Duration up = Duration.between(BOOT_INSTANT, Instant.now());
        String uptime = String.format("%dd %02dh %02dm %02ds", up.toDays(), up.toHoursPart(), up.toMinutesPart(), up.toSecondsPart());

        JsonObject srv = new JsonObject();
        srv.addProperty("online", tcpOnline);
        srv.addProperty("host", "127.0.0.1");
        srv.addProperty("port", port);
        srv.addProperty("latency_ms", latencyMs);
        srv.addProperty("cpu_percent", cpu);
        srv.addProperty("ram_used_mb", usedMem);
        srv.addProperty("ram_max_mb", maxMem);
        srv.addProperty("threads", threads);
        srv.addProperty("sessions", sessions);
        srv.addProperty("online_players", onlineCount);
        srv.addProperty("uptime", uptime);
        srv.addProperty("time_start", ServerManager.timeStart != null ? ServerManager.timeStart : "");
        srv.add("online_list", onlinePlayers);
        return srv;
    }

    public static JsonObject execute(String method, String action, JsonObject in, int adminUserId, String adminUsername, int[] outHttpStatus) {
        String actor = (adminUsername != null && !adminUsername.isEmpty()) ? adminUsername : "Admin";
        JsonObject opsRes = WebAdminGameOps.tryExecute(method, action, in, adminUserId, actor, outHttpStatus);
        if (opsRes != null) {
            return opsRes;
        }
        ApiResponse res = handleInternal(method, action, in, adminUserId, actor);
        if (outHttpStatus != null && outHttpStatus.length > 0) {
            outHttpStatus[0] = res.httpStatus;
        }
        return res.body;
    }

    private static ApiResponse handleInternal(String method, String action, JsonObject in, int adminUserId, String actor) {
        try {
            // Actions that do not even need a DB connection
            if ("events_get".equals(action)) {
                JsonObject extra = new JsonObject();
                extra.add("config", WebAdminCodec.readEventConfig());
                extra.add("logs", WebAdminCodec.readLogs(40, "events"));
                return ok("OK", extra);
            }
            if ("events_save".equals(action)) {
                if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                JsonObject incoming = in.has("events") && in.get("events").isJsonObject() ? in.getAsJsonObject("events") : new JsonObject();
                List<String> changes = WebAdminCodec.applyAndSaveEventConfig(incoming);
                String summary = !changes.isEmpty()
                        ? "Đã lưu & áp dụng trực tiếp vào Runtime (" + String.join(", ", changes) + ")"
                        : "Đã lưu lại cấu hình sự kiện (giữ nguyên trạng thái).";
                WebAdminCodec.appendLog(actor, "events", summary);
                JsonObject extra = new JsonObject();
                extra.add("config", WebAdminCodec.readEventConfig());
                extra.add("logs", WebAdminCodec.readLogs(40, "events"));
                return ok(summary, extra);
            }
            if ("maintenance_save".equals(action)) {
                if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                int h = Math.max(0, Math.min(23, WebAdminCodec.getInt(in, "hour", 4)));
                int m = Math.max(0, Math.min(59, WebAdminCodec.getInt(in, "minute", 30)));
                int s = Math.max(0, Math.min(59, WebAdminCodec.getInt(in, "second", 0)));
                boolean auto = WebAdminCodec.getBool(in, "auto_restart", false);
                boolean enabled = WebAdminCodec.getBool(in, "enabled", false);
                if (!WebAdminCodec.writeMaintenanceConfig(h, m, s, auto, enabled)) {
                    return err(500, "Không thể ghi file maintenanceConfig.txt.");
                }
                String msg = String.format("Cập nhật lịch bảo trì: %02d:%02d:%02d (Lịch tự động: %s | AutoRestart: %s)", h, m, s, enabled ? "BẬT" : "TẮT", auto ? "BẬT" : "TẮT");
                WebAdminCodec.appendLog(actor, "dashboard", msg);
                JsonObject extra = new JsonObject();
                extra.add("maintenance", WebAdminCodec.readMaintenanceConfig());
                extra.add("logs", WebAdminCodec.readLogs(40, null));
                return ok(msg, extra);
            }
            if ("server_runtime_action".equals(action)) {
                if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                String cmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
                switch (cmd) {
                    case "reload_shop": {
                        reloadShopRuntimeSafe();
                        int cnt = Manager.SHOPS != null ? Manager.SHOPS.size() : 0;
                        String msg = "Đã tải lại trực tiếp dữ liệu Shop trong bộ nhớ Server (" + cnt + " cửa hàng).";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        return ok(msg);
                    }
                    case "reload_giftcode": {
                        int cnt = reloadGiftcodeRuntimeSafe();
                        if (cnt < 0) return err(500, "Lỗi khi tải lại Giftcode từ Database.");
                        String msg = "Đã tải lại trực tiếp " + cnt + " Giftcode vào bộ nhớ Server.";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        return ok(msg);
                    }
                    case "reload_npc": {
                        int cnt = reloadNpcRuntimeSafe();
                        if (cnt < 0) return err(500, "Lỗi khi tải lại NPC Template từ Database.");
                        String msg = "Đã tải lại trực tiếp " + cnt + " NPC Template vào bộ nhớ Server.";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        return ok(msg);
                    }
                    case "gc_ram": {
                        long before = Runtime.getRuntime().freeMemory();
                        System.gc();
                        long after = Runtime.getRuntime().freeMemory();
                        long freedMb = Math.max(0L, (after - before) / (1024 * 1024));
                        String msg = "Đã dọn dẹp JVM Heap RAM (Giải phóng ~" + freedMb + " MB).";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        JsonObject extra = new JsonObject();
                        extra.add("server", collectServerAndJvmStatus());
                        return ok(msg, extra);
                    }
                    case "broadcast_notify": {
                        String text = WebAdminCodec.getStr(in, "text", "").trim();
                        if (text.isEmpty()) return err(422, "Vui lòng nhập nội dung thông báo.");
                        ServerNotify.gI().notify(text);
                        String msg = "Đã phát thông báo toàn máy chủ: " + text;
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        return ok(msg);
                    }
                    case "start_maintenance": {
                        int seconds = Math.max(10, Math.min(3600, WebAdminCodec.getInt(in, "seconds", 60)));
                        Maintenance.gI().startSeconds(seconds);
                        String msg = "Đã kích hoạt đếm ngược bảo trì máy chủ (" + seconds + " giây)!";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        return ok(msg);
                    }
                    case "shutdown_server": {
                        String msg = "Đang lưu toàn bộ dữ liệu và dừng máy chủ...";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        new Thread(() -> {
                            try {
                                Thread.sleep(250);
                            } catch (InterruptedException ignored) {
                            }
                            ServerManager.gI().close();
                        }, "ControlPanel-Shutdown").start();
                        return ok(msg);
                    }
                    case "start_world_boss": {
                        int online = Math.max(1, Client.gI().getPlayers().size());
                        boolean started = services_dungeon.WorldBossCoopService.gI().startEvent(online);
                        String msg = started
                                ? "Đã khởi động Boss Thế Giới Co-Op (online=" + online + ")!"
                                : "Không thể khởi động (đang chạy hoặc cờ đang tắt).";
                        WebAdminCodec.appendLog(actor, "events", msg);
                        return ok(msg);
                    }
                    case "stop_world_boss": {
                        services_dungeon.WorldBossCoopService.gI().finishEvent("TIMEOUT");
                        String msg = "Đã kết thúc Boss Thế Giới Co-Op và chốt quà Hộp Thư.";
                        WebAdminCodec.appendLog(actor, "events", msg);
                        return ok(msg);
                    }
                    case "start_trivia_solo": {
                        boolean started = services.TriviaEventService.gI().startQuizSession("SOLO");
                        String msg = started ? "Đã mở phiên Đố Vui Cá Nhân!" : "Đang có phiên Đố Vui chạy sẵn hoặc cờ tắt.";
                        WebAdminCodec.appendLog(actor, "events", msg);
                        return ok(msg);
                    }
                    case "start_trivia_clan": {
                        boolean started = services.TriviaEventService.gI().startQuizSession("GUILD");
                        String msg = started ? "Đã mở phiên Đố Vui Bang Hội!" : "Đang có phiên Đố Vui chạy sẵn hoặc cờ tắt.";
                        WebAdminCodec.appendLog(actor, "events", msg);
                        return ok(msg);
                    }
                    case "start_clan_war": {
                        for (int t = 0; t < 3; t++) {
                            services_dungeon.ClanWarService.gI().startRoundIfNeeded(t);
                        }
                        String msg = "Đã mở Bang Chiến cả 3 Lãnh Địa (Map 186–188)!";
                        WebAdminCodec.appendLog(actor, "events", msg);
                        return ok(msg);
                    }
                    case "conclude_clan_war": {
                        StringBuilder res = new StringBuilder();
                        for (int t = 0; t < 3; t++) {
                            int w = services_dungeon.ClanWarService.gI().concludeWar(t);
                            res.append("LD").append(t + 1).append("=").append(w > 0 ? ("Bang#" + w) : "Không").append(" ");
                        }
                        String msg = "Đã chốt Bang Chiến: " + res.toString().trim();
                        WebAdminCodec.appendLog(actor, "events", msg);
                        return ok(msg);
                    }
                    case "flush_bi": {
                        server.TelemetryBiService.gI().flushAllNow();
                        String msg = "Đã flush Telemetry BI: " + server.TelemetryBiService.gI().getHealthStats();
                        WebAdminCodec.appendLog(actor, "bi", msg);
                        return ok(msg);
                    }
                    case "bi_test_alert": {
                        String metricKey = WebAdminCodec.getStr(in, "metric_key", "ECON_D90_D15_LIQ37M").trim();
                        String channel = WebAdminCodec.getStr(in, "channel", "BOTH").trim().toUpperCase();
                        String triggeredBy = WebAdminCodec.getStr(in, "triggered_by", actor).trim();
                        boolean dispatched = server.OpsAlertNotifier.sendTestAlert(
                                triggeredBy + " [" + metricKey + " / " + channel + "]");
                        String msg = dispatched
                                ? "Đã gửi cảnh báo thử nghiệm BI (" + metricKey + ", " + channel + ")."
                                : "OpsAlertNotifier chưa bật (dispatched=false): kiểm tra FEATURE_OPS_WEBHOOK, ops.alert.enable hoặc cấu hình webhook.";
                        WebAdminCodec.appendLog(actor, "bi_alert", msg);
                        JsonObject extra = new JsonObject();
                        extra.addProperty("ok", dispatched);
                        extra.addProperty("dispatched", dispatched);
                        extra.addProperty("metric_key", metricKey);
                        extra.addProperty("channel", channel);
                        extra.addProperty("message", msg);
                        return ok(msg, extra);
                    }
                    case "expire_inbox": {
                        int expired = database.RewardInboxDAO.expireOldEntries();
                        String msg = "Đã dọn " + expired + " bản ghi Hộp Thư quá hạn.";
                        WebAdminCodec.appendLog(actor, "dashboard", msg);
                        return ok(msg);
                    }
                    default:
                        return err(400, "Lệnh runtime không hợp lệ: " + cmd);
                }
            }
            if ("player_kick".equals(action)) {
                if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                int pid = WebAdminCodec.getInt(in, "id", 0);
                Player pl = findOnlinePlayer(pid);
                if (pl == null || pl.getSession() == null) {
                    return err(404, "Nhân vật hiện không online trong game.");
                }
                String pname = pl.name;
                Client.gI().kickSession(pl.getSession());
                String msg = "Đã lưu dữ liệu & kick nhân vật " + pname + " (#" + pid + ") khỏi máy chủ.";
                WebAdminCodec.appendLog(actor, "players", msg);
                return ok(msg);
            }

            try (Connection con = DBConnecter.getConnectionServer()) {
                switch (action) {
                    // =========================================================
                    // 0. SHARED LOOKUPS
                    // =========================================================
                    case "lookup_items": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        String typeStr = WebAdminCodec.getStr(in, "type", "").trim();
                        int limit = Math.max(1, Math.min(150, WebAdminCodec.getInt(in, "limit", 60)));
                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (!typeStr.isEmpty() && isIntString(typeStr)) {
                            where.add("TYPE = ?");
                            params.add(Integer.parseInt(typeStr));
                        }
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                where.add("(id = ? OR NAME LIKE ?)");
                                params.add(Integer.parseInt(q));
                                params.add("%" + q + "%");
                            } else {
                                where.add("(NAME LIKE ? OR description LIKE ?)");
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                            }
                        }
                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        String sql = "SELECT id, TYPE, gender, NAME, description, level, icon_id, part, head, body, leg, power_require FROM item_template "
                                + sqlWhere + " ORDER BY id ASC LIMIT " + limit;
                        JsonObject extra = new JsonObject();
                        extra.add("items", queryArray(con, sql, params.toArray()));
                        return ok("OK", extra);
                    }

                    case "lookup_options": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        int limit = Math.max(1, Math.min(300, WebAdminCodec.getInt(in, "limit", 250)));
                        JsonArray rows;
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                rows = queryArray(con, "SELECT id, NAME FROM item_option_template WHERE id = ? OR NAME LIKE ? ORDER BY id ASC LIMIT " + limit,
                                        Integer.parseInt(q), "%" + q + "%");
                            } else {
                                rows = queryArray(con, "SELECT id, NAME FROM item_option_template WHERE NAME LIKE ? ORDER BY id ASC LIMIT " + limit,
                                        "%" + q + "%");
                            }
                        } else {
                            rows = queryArray(con, "SELECT id, NAME FROM item_option_template ORDER BY id ASC LIMIT " + limit);
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("options", rows);
                        return ok("OK", extra);
                    }

                    case "lookup_templates": {
                        JsonObject extra = new JsonObject();
                        extra.add("npcs", queryArray(con, "SELECT id, NAME, head, body, leg, avatar FROM npc_template ORDER BY id ASC"));
                        extra.add("mobs", queryArray(con, "SELECT id, NAME, hp, TYPE FROM mob_template ORDER BY id ASC"));
                        extra.add("tasks", queryArray(con, "SELECT id, NAME, detail FROM task_main_template ORDER BY id ASC"));
                        extra.add("side_tasks", queryArray(con, "SELECT id, NAME, max_count_lv1, max_count_lv2, max_count_lv3, max_count_lv4, max_count_lv5 FROM side_task_template ORDER BY id ASC"));
                        extra.add("clan_tasks", queryArray(con, "SELECT id, NAME, max_count_lv1, max_count_lv2, max_count_lv3, max_count_lv4, max_count_lv5 FROM clan_task_template ORDER BY id ASC"));
                        extra.add("clans", queryArray(con, "SELECT id, NAME, LEVEL, power_point FROM clan ORDER BY id ASC"));
                        extra.add("badges", queryArray(con, "SELECT id, idEffect, idItem, NAME FROM data_badges ORDER BY id ASC"));
                        extra.add("options", queryArray(con, "SELECT id, NAME FROM item_option_template ORDER BY id ASC"));
                        return ok("OK", extra);
                    }

                    // =========================================================
                    // 1. DASHBOARD & FORUM POSTS
                    // =========================================================
                    case "dashboard_overview": {
                        JsonObject stats = new JsonObject();
                        stats.addProperty("accounts", queryScalarLong(con, "SELECT COUNT(*) FROM account"));
                        stats.addProperty("active_accounts", queryScalarLong(con, "SELECT COUNT(*) FROM account WHERE active = 1 AND ban = 0"));
                        stats.addProperty("banned_accounts", queryScalarLong(con, "SELECT COUNT(*) FROM account WHERE ban = 1"));
                        stats.addProperty("admin_accounts", queryScalarLong(con, "SELECT COUNT(*) FROM account WHERE is_admin = 1 OR admin >= 1"));
                        stats.addProperty("players", queryScalarLong(con, "SELECT COUNT(*) FROM player"));
                        stats.addProperty("clans", queryScalarLong(con, "SELECT COUNT(*) FROM clan"));
                        stats.addProperty("giftcodes", queryScalarLong(con, "SELECT COUNT(*) FROM giftcode"));
                        stats.addProperty("shop_ky_gui", queryScalarLong(con, "SELECT COUNT(*) FROM shop_ky_gui WHERE isBuy = 0"));
                        stats.addProperty("items", queryScalarLong(con, "SELECT COUNT(*) FROM item_template"));
                        stats.addProperty("maps", queryScalarLong(con, "SELECT COUNT(*) FROM map_template"));
                        stats.addProperty("radars", queryScalarLong(con, "SELECT COUNT(*) FROM radar"));
                        stats.addProperty("badges", queryScalarLong(con, "SELECT COUNT(*) FROM data_badges"));
                        stats.addProperty("posts", queryScalarLong(con, "SELECT COUNT(*) FROM posts"));
                        stats.addProperty("total_vnd", queryScalarLong(con, "SELECT COALESCE(SUM(vnd), 0) FROM account"));
                        stats.addProperty("total_tongnap", queryScalarLong(con, "SELECT COALESCE(SUM(tongnap), 0) FROM account"));

                        JsonArray recentAccounts = queryArray(con,
                                "SELECT a.id, a.username, a.vnd, a.tongnap, a.is_admin, a.admin, a.ban, a.active, a.create_time, p.name AS player_name, p.head "
                                        + "FROM account a LEFT JOIN player p ON p.account_id = a.id ORDER BY a.id DESC LIMIT 8");

                        // Top 5 Power
                        List<JsonObject> powerRows = new ArrayList<>();
                        try (PreparedStatement ps = con.prepareStatement("SELECT id, name, head, gender, data_point, pet FROM player");
                             ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                JsonObject pt = WebAdminCodec.decodePoint(rs.getString("data_point"));
                                JsonObject pet = WebAdminCodec.decodePet(rs.getString("pet"));
                                long pPower = WebAdminCodec.getLong(pt, "power", 0L);
                                long dPower = WebAdminCodec.getBool(pet, "has_pet", false) ? WebAdminCodec.getLong(pet, "power", 0L) : 0L;
                                JsonObject r = new JsonObject();
                                r.addProperty("id", rs.getInt("id"));
                                r.addProperty("name", rs.getString("name"));
                                r.addProperty("head", rs.getInt("head"));
                                r.addProperty("gender", rs.getInt("gender"));
                                r.addProperty("power", pPower);
                                r.addProperty("disciple_power", dPower);
                                r.addProperty("total", pPower + dPower);
                                powerRows.add(r);
                            }
                        }
                        powerRows.sort(Comparator.comparingLong((JsonObject o) -> WebAdminCodec.getLong(o, "total", 0L)).reversed());
                        JsonArray topPower = new JsonArray();
                        for (int i = 0; i < Math.min(5, powerRows.size()); i++) {
                            topPower.add(powerRows.get(i));
                        }

                        JsonArray topDonate = queryArray(con,
                                "SELECT p.id, p.name, p.head, p.gender, a.tongnap AS total_donate, a.vnd "
                                        + "FROM player p INNER JOIN account a ON a.id = p.account_id "
                                        + "WHERE a.ban = 0 ORDER BY a.tongnap DESC, a.vnd DESC, p.id ASC LIMIT 5");

                        JsonArray recentTrades = new JsonArray();
                        try {
                            recentTrades = queryArray(con, "SELECT id, player_1, player_2, item_player_1, item_player_2, time_tran FROM history_transaction ORDER BY id DESC LIMIT 6");
                        } catch (Exception ignored) {
                        }

                        JsonObject extra = new JsonObject();
                        extra.add("server", collectServerAndJvmStatus());
                        extra.addProperty("db_name", LocalManager.getDbName() != null ? LocalManager.getDbName() : "nro");
                        extra.addProperty("db_host", (LocalManager.getDbHost() != null ? LocalManager.getDbHost() : "localhost") + ":" + (LocalManager.getDbPort() != null ? LocalManager.getDbPort() : "3306"));
                        extra.addProperty("java_version", System.getProperty("java.version", ""));
                        extra.addProperty("mysql_version", queryScalarString(con, "SELECT VERSION()"));
                        extra.add("stats", stats);
                        extra.add("top_power", topPower);
                        extra.add("top_donate", topDonate);
                        extra.add("recent_accounts", recentAccounts);
                        extra.add("recent_trades", recentTrades);
                        extra.add("maintenance", WebAdminCodec.readMaintenanceConfig());
                        extra.add("events", WebAdminCodec.readEventConfig());
                        extra.add("boss_summary", WebAdminGameOps.collectBossSummary());
                        extra.add("logs", WebAdminCodec.readLogs(40, null));
                        return ok("OK", extra);
                    }

                    case "posts_list": {
                        JsonObject extra = new JsonObject();
                        extra.add("posts", queryArray(con,
                                "SELECT p.id, p.tieude, p.noidung, p.username, p.created_at, p.ghimbai, p.`like`, "
                                        + "(SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comments_count "
                                        + "FROM posts p ORDER BY p.ghimbai DESC, p.id DESC LIMIT 100"));
                        return ok("OK", extra);
                    }

                    case "post_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        String title = WebAdminCodec.getStr(in, "tieude", "").trim();
                        String body = WebAdminCodec.getStr(in, "noidung", "").trim();
                        String author = WebAdminCodec.getStr(in, "username", "Admin").trim();
                        if (author.isEmpty()) author = "Admin";
                        int pin = WebAdminCodec.getBool(in, "ghimbai", false) ? 1 : 0;
                        if (title.isEmpty() || title.length() > 75) return err(422, "Tiêu đề bài viết phải từ 1–75 ký tự.");
                        if (body.isEmpty()) return err(422, "Nội dung không được để trống.");

                        if (id > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE posts SET tieude = ?, noidung = ?, username = ?, ghimbai = ? WHERE id = ?")) {
                                ps.setString(1, title);
                                ps.setString(2, body);
                                ps.setString(3, author);
                                ps.setInt(4, pin);
                                ps.setInt(5, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "dashboard", "Sửa bài viết diễn đàn #" + id + ": " + title);
                        } else {
                            try (PreparedStatement ps = con.prepareStatement(
                                    "INSERT INTO posts (tieude, noidung, username, created_at, theloai, ghimbai, image, trangthai, tinhtrang, `like`) VALUES (?, ?, ?, NOW(), 0, ?, '', 0, 0, 0)",
                                    Statement.RETURN_GENERATED_KEYS)) {
                                ps.setString(1, title);
                                ps.setString(2, body);
                                ps.setString(3, author);
                                ps.setInt(4, pin);
                                ps.executeUpdate();
                                try (ResultSet gk = ps.getGeneratedKeys()) {
                                    if (gk.next()) id = gk.getInt(1);
                                }
                            }
                            WebAdminCodec.appendLog(actor, "dashboard", "Đăng thông báo diễn đàn mới #" + id + ": " + title);
                        }
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu bài viết diễn đàn.", extra);
                    }

                    case "post_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps1 = con.prepareStatement("DELETE FROM comments WHERE post_id = ?");
                             PreparedStatement ps2 = con.prepareStatement("DELETE FROM posts WHERE id = ?")) {
                            ps1.setInt(1, id);
                            ps1.executeUpdate();
                            ps2.setInt(1, id);
                            ps2.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "dashboard", "Xóa bài viết diễn đàn #" + id);
                        return ok("Đã xóa bài viết #" + id + ".");
                    }

                    // =========================================================
                    // 2. QUẢN LÝ TÀI KHOẢN (ACCOUNTS)
                    // =========================================================
                    case "accounts_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        String filter = WebAdminCodec.getStr(in, "filter", "all").trim().toLowerCase();
                        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
                        int perPage = Math.max(10, Math.min(100, WebAdminCodec.getInt(in, "per_page", 25)));
                        int offset = (page - 1) * perPage;

                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                where.add("(a.id = ? OR a.username LIKE ? OR p.name LIKE ?)");
                                params.add(Integer.parseInt(q));
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                            } else {
                                where.add("(a.username LIKE ? OR p.name LIKE ? OR a.ip_address LIKE ?)");
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                            }
                        }
                        if ("admin".equals(filter)) where.add("(a.is_admin = 1 OR a.admin >= 1)");
                        else if ("banned".equals(filter)) where.add("a.ban = 1");
                        else if ("inactive".equals(filter)) where.add("a.active = 0");
                        else if ("vip".equals(filter)) where.add("a.vip > 0");

                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        long total = queryScalarLong(con, "SELECT COUNT(DISTINCT a.id) FROM account a LEFT JOIN player p ON p.account_id = a.id " + sqlWhere, params.toArray());
                        String sql = "SELECT a.id, a.username, a.password, a.email, a.ban, a.is_admin, a.admin, a.active, "
                                + "a.vnd, a.tongnap, a.thoi_vang, a.vang, a.vip, a.luotquay, a.event_point, a.tichdiem, "
                                + "a.server_login, a.ip_address, a.last_time_login, a.create_time, "
                                + "p.id AS player_id, p.name AS player_name, p.head AS player_head, p.gender AS player_gender "
                                + "FROM account a LEFT JOIN player p ON p.account_id = a.id " + sqlWhere
                                + " ORDER BY a.id DESC LIMIT " + perPage + " OFFSET " + offset;

                        JsonObject extra = new JsonObject();
                        extra.add("rows", queryArray(con, sql, params.toArray()));
                        extra.addProperty("total", total);
                        extra.addProperty("page", page);
                        extra.addProperty("per_page", perPage);
                        return ok("OK", extra);
                    }

                    case "account_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        String username = WebAdminCodec.getStr(in, "username", "").trim();
                        String password = WebAdminCodec.getStr(in, "password", "");
                        String email = WebAdminCodec.getStr(in, "email", "");
                        int active = WebAdminCodec.getInt(in, "active", 1);
                        int ban = WebAdminCodec.getBool(in, "ban", false) ? 1 : 0;
                        int isAdmin = WebAdminCodec.getBool(in, "is_admin", false) ? 1 : 0;
                        int adminRole = WebAdminCodec.getInt(in, "admin", 0);
                        int vip = Math.max(0, WebAdminCodec.getInt(in, "vip", 0));
                        int vnd = WebAdminCodec.getInt(in, "vnd", 0);
                        int tongnap = WebAdminCodec.getInt(in, "tongnap", 0);
                        int thoiVang = WebAdminCodec.getInt(in, "thoi_vang", 0);
                        long vang = WebAdminCodec.getLong(in, "vang", 0L);
                        int luotquay = WebAdminCodec.getInt(in, "luotquay", 0);
                        int eventPoint = WebAdminCodec.getInt(in, "event_point", 0);
                        int tichdiem = WebAdminCodec.getInt(in, "tichdiem", 0);
                        int serverLogin = WebAdminCodec.getInt(in, "server_login", -1);

                        if (username.isEmpty() || username.length() > 20) {
                            return err(422, "Username phải từ 1 đến 20 ký tự.");
                        }

                        if (id > 0) {
                            if (id == adminUserId) {
                                if (ban == 1) return err(422, "Không thể tự khóa tài khoản Admin đang đăng nhập.");
                                if (isAdmin == 0 && adminRole <= 0) return err(422, "Không thể tự gỡ quyền Admin của chính tài khoản đang đăng nhập.");
                            }
                            if (queryScalarLong(con, "SELECT COUNT(*) FROM account WHERE username = ? AND id != ?", username, id) > 0) {
                                return err(422, "Tên đăng nhập này đã thuộc về tài khoản khác.");
                            }
                            int prevAdminRole = -1;
                            Player onlineAccPlayer = ServerManager.isRunning ? Client.gI().getPlayerByUser(id) : null;
                            if (onlineAccPlayer != null && onlineAccPlayer.getSession() != null) {
                                prevAdminRole = (int) queryScalarLong(con, "SELECT admin FROM account WHERE id = ? LIMIT 1", id);
                            }
                            if (!password.isEmpty()) {
                                try (PreparedStatement ps = con.prepareStatement(
                                        "UPDATE account SET username=?, password=?, email=?, active=?, ban=?, is_admin=?, admin=?, vip=?, vnd=?, tongnap=?, thoi_vang=?, vang=?, luotquay=?, event_point=?, tichdiem=?, server_login=?, update_time=NOW() WHERE id=?")) {
                                    ps.setString(1, username);
                                    ps.setString(2, password);
                                    ps.setString(3, email);
                                    ps.setInt(4, active);
                                    ps.setInt(5, ban);
                                    ps.setInt(6, isAdmin);
                                    ps.setInt(7, adminRole);
                                    ps.setInt(8, vip);
                                    ps.setInt(9, vnd);
                                    ps.setInt(10, tongnap);
                                    ps.setInt(11, thoiVang);
                                    ps.setLong(12, vang);
                                    ps.setInt(13, luotquay);
                                    ps.setInt(14, eventPoint);
                                    ps.setInt(15, tichdiem);
                                    ps.setInt(16, serverLogin);
                                    ps.setInt(17, id);
                                    ps.executeUpdate();
                                }
                            } else {
                                try (PreparedStatement ps = con.prepareStatement(
                                        "UPDATE account SET username=?, email=?, active=?, ban=?, is_admin=?, admin=?, vip=?, vnd=?, tongnap=?, thoi_vang=?, vang=?, luotquay=?, event_point=?, tichdiem=?, server_login=?, update_time=NOW() WHERE id=?")) {
                                    ps.setString(1, username);
                                    ps.setString(2, email);
                                    ps.setInt(3, active);
                                    ps.setInt(4, ban);
                                    ps.setInt(5, isAdmin);
                                    ps.setInt(6, adminRole);
                                    ps.setInt(7, vip);
                                    ps.setInt(8, vnd);
                                    ps.setInt(9, tongnap);
                                    ps.setInt(10, thoiVang);
                                    ps.setLong(11, vang);
                                    ps.setInt(12, luotquay);
                                    ps.setInt(13, eventPoint);
                                    ps.setInt(14, tichdiem);
                                    ps.setInt(15, serverLogin);
                                    ps.setInt(16, id);
                                    ps.executeUpdate();
                                }
                            }
                            if (ServerManager.isRunning) {
                                Player onl = Client.gI().getPlayerByUser(id);
                                if (onl != null && onl.getSession() != null) {
                                    network.MySession sess = onl.getSession();
                                    boolean adminChanged;
                                    synchronized (sess) {
                                        adminChanged = (sess.isAdmin != (isAdmin == 1))
                                                || (prevAdminRole >= 0 && prevAdminRole != adminRole);
                                        sess.actived = active == 1;
                                        sess.vnd = Math.max(0, vnd);
                                        sess.tongnap = Math.max(0, tongnap);
                                        sess.goldBar = Math.max(0, thoiVang);
                                        sess.gold = Math.max(0L, vang);
                                        sess.vip = Math.max(0, vip);
                                        sess.luotquay = Math.max(0, luotquay);
                                        sess.eventPoint = Math.max(0, eventPoint);
                                    }
                                    if (ban == 1 || adminChanged) {
                                        Client.gI().kickSession(sess);
                                    }
                                }
                            }
                            WebAdminCodec.appendLog(actor, "accounts", "Cập nhật tài khoản #" + id + " (" + username + ")");
                            JsonObject extra = new JsonObject();
                            extra.addProperty("id", id);
                            return ok("Đã cập nhật tài khoản #" + id + " (" + username + ").", extra);
                        } else {
                            if (password.isEmpty()) return err(422, "Vui lòng nhập mật khẩu cho tài khoản mới.");
                            if (queryScalarLong(con, "SELECT COUNT(*) FROM account WHERE username = ?", username) > 0) {
                                return err(422, "Tên đăng nhập đã tồn tại.");
                            }
                            int newId = 0;
                            try (PreparedStatement ps = con.prepareStatement(
                                    "INSERT INTO account (username, password, email, create_time, update_time, ban, is_admin, active, thoi_vang, server_login, vnd, tongnap, token, xsrf_token, newpass, luotquay, vang, event_point, vip, tichdiem, admin) "
                                            + "VALUES (?, ?, ?, NOW(), NOW(), ?, ?, ?, ?, ?, ?, ?, '', '', '', ?, ?, ?, ?, ?, ?)",
                                    Statement.RETURN_GENERATED_KEYS)) {
                                ps.setString(1, username);
                                ps.setString(2, password);
                                ps.setString(3, email);
                                ps.setInt(4, ban);
                                ps.setInt(5, isAdmin);
                                ps.setInt(6, active);
                                ps.setInt(7, thoiVang);
                                ps.setInt(8, serverLogin);
                                ps.setInt(9, vnd);
                                ps.setInt(10, tongnap);
                                ps.setInt(11, luotquay);
                                ps.setLong(12, vang);
                                ps.setInt(13, eventPoint);
                                ps.setInt(14, vip);
                                ps.setInt(15, tichdiem);
                                ps.setInt(16, adminRole);
                                ps.executeUpdate();
                                try (ResultSet gk = ps.getGeneratedKeys()) {
                                    if (gk.next()) newId = gk.getInt(1);
                                }
                            }
                            WebAdminCodec.appendLog(actor, "accounts", "Tạo tài khoản mới #" + newId + " (" + username + ")");
                            JsonObject extra = new JsonObject();
                            extra.addProperty("id", newId);
                            return ok("Đã tạo tài khoản #" + newId + " (" + username + ").", extra);
                        }
                    }

                    case "account_quick_balance": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        int addVnd = WebAdminCodec.getInt(in, "add_vnd", 0);
                        int addTongnap = WebAdminCodec.getInt(in, "add_tongnap", 0);
                        int addThoiVang = WebAdminCodec.getInt(in, "add_thoi_vang", 0);
                        if (id <= 0) return err(422, "Tài khoản không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement(
                                "UPDATE account SET vnd = LEAST(2147483647, GREATEST(0, CAST(vnd AS SIGNED) + ?)), "
                                        + "tongnap = LEAST(2147483647, GREATEST(0, CAST(tongnap AS SIGNED) + ?)), "
                                        + "thoi_vang = LEAST(2147483647, GREATEST(0, CAST(thoi_vang AS SIGNED) + ?)), "
                                        + "update_time = NOW() WHERE id = ?")) {
                            ps.setInt(1, addVnd);
                            ps.setInt(2, addTongnap);
                            ps.setInt(3, addThoiVang);
                            ps.setInt(4, id);
                            ps.executeUpdate();
                        }
                        boolean onlineSynced = false;
                        if (ServerManager.isRunning) {
                            Player onl = Client.gI().getPlayerByUser(id);
                            if (onl != null && onl.getSession() != null) {
                                long dbVnd = 0L;
                                long dbTongnap = 0L;
                                boolean foundAcc = false;
                                try (PreparedStatement ps = con.prepareStatement("SELECT vnd, tongnap FROM account WHERE id = ? LIMIT 1")) {
                                    ps.setInt(1, id);
                                    try (ResultSet rs = ps.executeQuery()) {
                                        if (rs.next()) {
                                            dbVnd = rs.getLong("vnd");
                                            dbTongnap = rs.getLong("tongnap");
                                            foundAcc = true;
                                        }
                                    }
                                }
                                if (foundAcc) {
                                    int authVnd = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, dbVnd));
                                    int authTongnap = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, dbTongnap));
                                    network.MySession sess = onl.getSession();
                                    synchronized (sess) {
                                        sess.vnd = authVnd;
                                        sess.tongnap = authTongnap;
                                    }
                                    if (addVnd > 0) {
                                        Service.gI().sendThongBao(onl, "Tài khoản của bạn vừa được cộng " + addVnd + " VNĐ!");
                                    }
                                    onlineSynced = true;
                                }
                            }
                        }
                        WebAdminCodec.appendLog(actor, "accounts", "Cộng/trừ số dư TK #" + id + ": VND=" + addVnd + ", TổngNạp=" + addTongnap + ", ThỏiVàng=" + addThoiVang + (onlineSynced ? " (Live RAM)" : ""));
                        return ok(onlineSynced ? "Đã cập nhật số dư tài khoản và đồng bộ trực tiếp vào game." : "Đã cập nhật số dư tài khoản.");
                    }

                    case "account_notify_topup": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        int addVnd = WebAdminCodec.getInt(in, "add_vnd", 0);
                        int addTongnap = WebAdminCodec.getInt(in, "add_tongnap", 0);
                        String message = WebAdminCodec.getStr(in, "message", "");
                        if (id <= 0) return err(422, "Tài khoản không hợp lệ.");
                        boolean isOnline = false;
                        if (ServerManager.isRunning) {
                            Player onl = Client.gI().getPlayerByUser(id);
                            if (onl != null && onl.getSession() != null) {
                                long dbVnd = 0L;
                                long dbTongnap = 0L;
                                boolean foundAcc = false;
                                try (PreparedStatement ps = con.prepareStatement("SELECT vnd, tongnap FROM account WHERE id = ? LIMIT 1")) {
                                    ps.setInt(1, id);
                                    try (ResultSet rs = ps.executeQuery()) {
                                        if (rs.next()) {
                                            dbVnd = rs.getLong("vnd");
                                            dbTongnap = rs.getLong("tongnap");
                                            foundAcc = true;
                                        }
                                    }
                                }
                                if (!foundAcc) {
                                    return err(404, "Không tìm thấy tài khoản #" + id + ".");
                                }
                                int authVnd = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, dbVnd));
                                int authTongnap = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, dbTongnap));
                                network.MySession sess = onl.getSession();
                                synchronized (sess) {
                                    sess.vnd = authVnd;
                                    sess.tongnap = authTongnap;
                                }
                                String notifyMsg;
                                if (message != null && !message.isEmpty()) {
                                    notifyMsg = message;
                                } else if (addVnd > 0 && addTongnap > 0) {
                                    notifyMsg = "Nạp tiền thành công! Bạn vừa nhận được +" + addVnd + " VNĐ (+" + addTongnap + " Tổng nạp).";
                                } else if (addVnd > 0) {
                                    notifyMsg = "Nạp tiền thành công! Bạn vừa nhận được +" + addVnd + " VNĐ.";
                                } else if (addTongnap > 0) {
                                    notifyMsg = "Cập nhật nạp tiền thành công! Bạn vừa nhận được +" + addTongnap + " Tổng nạp.";
                                } else {
                                    notifyMsg = "Số dư tài khoản của bạn vừa được Admin cập nhật.";
                                }
                                Service.gI().sendThongBao(onl, notifyMsg);
                                isOnline = true;
                            }
                        }
                        JsonObject resp = new JsonObject();
                        resp.addProperty("ok", true);
                        resp.addProperty("online", isOnline);
                        String respMsg = isOnline ? "Đã đồng bộ RAM từ DB & gửi thông báo trong game." : "Người chơi hiện đang offline.";
                        return ok(respMsg, resp);
                    }

                    case "account_toggle_ban": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        int ban = WebAdminCodec.getBool(in, "ban", false) ? 1 : 0;
                        if (id <= 0) return err(422, "ID không hợp lệ.");
                        if (id == adminUserId && ban == 1) return err(422, "Không thể tự khóa tài khoản của chính bạn.");
                        try (PreparedStatement ps = con.prepareStatement("UPDATE account SET ban = ?, update_time = NOW() WHERE id = ?")) {
                            ps.setInt(1, ban);
                            ps.setInt(2, id);
                            ps.executeUpdate();
                        }
                        if (ban == 1 && ServerManager.isRunning) {
                            Player onl = Client.gI().getPlayerByUser(id);
                            if (onl != null && onl.getSession() != null) {
                                Client.gI().kickSession(onl.getSession());
                            }
                        }
                        WebAdminCodec.appendLog(actor, "accounts", (ban == 1 ? "Khóa" : "Mở khóa") + " tài khoản #" + id);
                        return ok(ban == 1 ? "Đã khóa tài khoản #" + id + " (và kick nếu đang online)." : "Đã mở khóa tài khoản #" + id + ".");
                    }

                    case "account_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID không hợp lệ.");
                        if (id == adminUserId) return err(422, "Không thể xóa tài khoản Admin đang đăng nhập.");
                        if (ServerManager.isRunning) {
                            Player onl = Client.gI().getPlayerByUser(id);
                            if (onl != null && onl.getSession() != null) {
                                Client.gI().kickSession(onl.getSession());
                            }
                        }
                        if (WebAdminCodec.getBool(in, "delete_player", false)) {
                            try (PreparedStatement ps = con.prepareStatement("DELETE FROM player WHERE account_id = ?")) {
                                ps.setInt(1, id);
                                ps.executeUpdate();
                            }
                        }
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM account WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "accounts", "Xóa tài khoản #" + id);
                        return ok("Đã xóa tài khoản #" + id + ".");
                    }

                    // =========================================================
                    // 3. DANH SÁCH NGƯỜI CHƠI + FULL EDITOR + BUFF / SCAN / REVOKE
                    // =========================================================
                    case "players_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        String genderStr = WebAdminCodec.getStr(in, "gender", "").trim();
                        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
                        int perPage = Math.max(10, Math.min(100, WebAdminCodec.getInt(in, "per_page", 25)));
                        int offset = (page - 1) * perPage;

                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                where.add("(p.id = ? OR p.account_id = ? OR p.name LIKE ? OR a.username LIKE ?)");
                                int num = Integer.parseInt(q);
                                params.add(num);
                                params.add(num);
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                            } else {
                                where.add("(p.name LIKE ? OR a.username LIKE ?)");
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                            }
                        }
                        if (!genderStr.isEmpty() && isIntString(genderStr)) {
                            where.add("p.gender = ?");
                            params.add(Integer.parseInt(genderStr));
                        }
                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        long total = queryScalarLong(con, "SELECT COUNT(*) FROM player p LEFT JOIN account a ON a.id = p.account_id " + sqlWhere, params.toArray());

                        String sql = "SELECT p.id, p.account_id, p.name, p.head, p.gender, p.clan_id, "
                                + "p.data_inventory, p.data_point, p.pet, p.items_body, p.items_bag, p.items_box, p.create_time, "
                                + "a.username, a.ban, a.active, a.vnd, a.tongnap, c.NAME AS clan_name "
                                + "FROM player p LEFT JOIN account a ON a.id = p.account_id LEFT JOIN clan c ON c.id = p.clan_id "
                                + sqlWhere + " ORDER BY p.id DESC LIMIT " + perPage + " OFFSET " + offset;

                        JsonArray rows = new JsonArray();
                        SimpleDateFormat tsFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                        try (PreparedStatement ps = con.prepareStatement(sql)) {
                            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next()) {
                                    int pid = rs.getInt("id");
                                    JsonObject inv = WebAdminCodec.decodeInventory(rs.getString("data_inventory"));
                                    JsonObject pt = WebAdminCodec.decodePoint(rs.getString("data_point"));
                                    JsonObject pet = WebAdminCodec.decodePet(rs.getString("pet"));
                                    long tv = WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rs.getString("items_body")), 457)
                                            + WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rs.getString("items_bag")), 457)
                                            + WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rs.getString("items_box")), 457);

                                    JsonObject row = new JsonObject();
                                    row.addProperty("id", pid);
                                    row.addProperty("is_online", isPlayerOnline(pid));
                                    row.addProperty("account_id", rs.getInt("account_id"));
                                    row.addProperty("username", rs.getString("username") != null ? rs.getString("username") : "—");
                                    row.addProperty("name", rs.getString("name"));
                                    row.addProperty("head", rs.getInt("head"));
                                    row.addProperty("gender", rs.getInt("gender"));
                                    row.addProperty("clan_id", rs.getInt("clan_id"));
                                    row.addProperty("clan_name", rs.getString("clan_name") != null ? rs.getString("clan_name") : "");
                                    row.addProperty("ban", rs.getInt("ban"));
                                    row.addProperty("active", rs.getObject("active") != null ? rs.getInt("active") : 1);
                                    row.addProperty("vnd", rs.getInt("vnd"));
                                    row.addProperty("gold", WebAdminCodec.getLong(inv, "gold", 0L));
                                    row.addProperty("gem", WebAdminCodec.getInt(inv, "gem", 0));
                                    row.addProperty("ruby", WebAdminCodec.getInt(inv, "ruby", 0));
                                    row.addProperty("thoi_vang_item", tv);
                                    row.addProperty("power", WebAdminCodec.getLong(pt, "power", 0L));
                                    row.addProperty("tiem_nang", WebAdminCodec.getLong(pt, "tiem_nang", 0L));
                                    boolean hasPet = WebAdminCodec.getBool(pet, "has_pet", false);
                                    row.addProperty("has_pet", hasPet);
                                    row.addProperty("pet_name", hasPet ? WebAdminCodec.getStr(pet, "name", "") : "");
                                    row.addProperty("pet_power", hasPet ? WebAdminCodec.getLong(pet, "power", 0L) : 0L);
                                    Timestamp ct = rs.getTimestamp("create_time");
                                    row.addProperty("create_time", ct != null ? tsFmt.format(ct) : "");
                                    rows.add(row);
                                }
                            }
                        }

                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        extra.addProperty("total", total);
                        extra.addProperty("page", page);
                        extra.addProperty("per_page", perPage);
                        return ok("OK", extra);
                    }

                    case "player_quick_assets": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID người chơi không hợp lệ.");
                        long gold = WebAdminCodec.getLong(in, "gold", 0L);
                        int gem = WebAdminCodec.getInt(in, "gem", 0);
                        int ruby = WebAdminCodec.getInt(in, "ruby", 0);
                        if (gold < 0L || gem < 0 || ruby < 0) {
                            return err(422, "Vàng/Ngọc/Hồng ngọc phải >= 0.");
                        }
                        if (gold > player.Inventory.LIMIT_GOLD) {
                            gold = player.Inventory.LIMIT_GOLD;
                        }

                        Player onlinePl = findOnlinePlayer(id);
                        if (onlinePl != null && onlinePl.inventory != null) {
                            synchronized (onlinePl.inventory) {
                                onlinePl.inventory.gold = gold;
                                onlinePl.inventory.gem = gem;
                                onlinePl.inventory.ruby = ruby;
                            }
                            Service.gI().sendMoney(onlinePl);
                            PlayerDAO.updatePlayer(onlinePl);
                            WebAdminCodec.appendLog(actor, "players", "Cập nhật trực tiếp Vàng/Ngọc (Live Online) cho #" + id + " (" + onlinePl.name + ")");
                            return ok("Đã cập nhật trực tiếp Vàng / Ngọc ngay trong game cho " + onlinePl.name + "!");
                        }

                        try (PreparedStatement ps = con.prepareStatement("SELECT name, data_inventory FROM player WHERE id = ? LIMIT 1")) {
                            ps.setInt(1, id);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) return err(404, "Không tìm thấy người chơi.");
                                String pname = rs.getString("name");
                                JsonObject invObj = new JsonObject();
                                invObj.addProperty("gold", gold);
                                invObj.addProperty("gem", gem);
                                invObj.addProperty("ruby", ruby);
                                String newInv = WebAdminCodec.encodeInventory(invObj, rs.getString("data_inventory"));
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET data_inventory = ? WHERE id = ?")) {
                                    up.setString(1, newInv);
                                    up.setInt(2, id);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Sửa nhanh tài sản nhân vật #" + id + " (" + pname + ")");
                                return ok("Đã cập nhật Vàng / Ngọc cho nhân vật " + pname + ".");
                            }
                        }
                    }

                    case "player_get": {
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        try (PreparedStatement ps = con.prepareStatement(
                                "SELECT p.*, a.username, a.vnd, a.tongnap, a.ban, a.active FROM player p LEFT JOIN account a ON a.id = p.account_id WHERE p.id = ? LIMIT 1")) {
                            ps.setInt(1, id);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) return err(404, "Không tìm thấy nhân vật.");

                                JsonArray bodySlots = WebAdminCodec.decodeItems(rs.getString("items_body"));
                                JsonArray bagSlots = WebAdminCodec.decodeItems(rs.getString("items_bag"));
                                JsonArray boxSlots = WebAdminCodec.decodeItems(rs.getString("items_box"));

                                Set<Integer> itemIds = new LinkedHashSet<>();
                                for (JsonArray grp : new JsonArray[]{bodySlots, bagSlots, boxSlots}) {
                                    for (int i = 0; i < grp.size(); i++) {
                                        int iid = WebAdminCodec.getInt(grp.get(i).getAsJsonObject(), "id", -1);
                                        if (iid >= 0) itemIds.add(iid);
                                    }
                                }
                                Map<Integer, JsonObject> itemMap = loadItemInfoBulk(con, itemIds);
                                Map<Integer, String> optMap = loadOptionMap(con);
                                enrichSlots(bodySlots, itemMap, optMap);
                                enrichSlots(bagSlots, itemMap, optMap);
                                enrichSlots(boxSlots, itemMap, optMap);

                                JsonObject p = new JsonObject();
                                p.addProperty("id", rs.getInt("id"));
                                p.addProperty("is_online", isPlayerOnline(rs.getInt("id")));
                                p.addProperty("account_id", rs.getInt("account_id"));
                                p.addProperty("username", rs.getString("username") != null ? rs.getString("username") : "");
                                p.addProperty("name", rs.getString("name"));
                                p.addProperty("head", rs.getInt("head"));
                                p.addProperty("gender", rs.getInt("gender"));
                                p.addProperty("clan_id", rs.getInt("clan_id"));
                                p.addProperty("point_sukien", rs.getInt("point_sukien"));
                                p.addProperty("thachdauwhis", rs.getInt("thachdauwhis"));
                                p.addProperty("point_maydam", rs.getInt("point_maydam"));
                                p.add("inventory", WebAdminCodec.decodeInventory(rs.getString("data_inventory")));
                                p.add("point", WebAdminCodec.decodePoint(rs.getString("data_point")));
                                p.add("items_body", bodySlots);
                                p.add("items_bag", bagSlots);
                                p.add("items_box", boxSlots);
                                p.add("pet", WebAdminCodec.decodePet(rs.getString("pet")));
                                p.add("task", WebAdminCodec.decodeTask(rs.getString("data_task")));
                                p.add("side_task", WebAdminCodec.decodeDailyTask(rs.getString("data_side_task")));
                                p.add("clan_task", WebAdminCodec.decodeDailyTask(rs.getString("data_clan_task")));
                                p.add("badges", WebAdminCodec.decodePlayerBadges(rs.getString("dataBadges")));

                                JsonObject extra = new JsonObject();
                                extra.add("player", p);
                                return ok("OK", extra);
                            }
                        }
                    }

                    case "player_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        if (!in.has("player") || !in.get("player").isJsonObject()) {
                            return err(422, "Dữ liệu nhân vật không hợp lệ.");
                        }
                        JsonObject payload = in.getAsJsonObject("player");
                        int id = WebAdminCodec.getInt(payload, "id", 0);
                        if (id <= 0) return err(422, "ID nhân vật không hợp lệ.");

                        // Nếu nhân vật đang online trong game, flush đồng bộ & kick an toàn trước khi ghi hồ sơ mới để không bị ghi đè!
                        Player onlinePl = findOnlinePlayer(id);
                        boolean kickedOnline = false;
                        if (onlinePl != null) {
                            if (!flushAndKickOnlinePlayer(id)) {
                                return err(409, "Nhân vật đang online và chưa hoàn tất ngắt kết nối/lưu dữ liệu, vui lòng thử lại sau giây lát.");
                            }
                            kickedOnline = true;
                        }

                        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM player WHERE id = ? LIMIT 1")) {
                            ps.setInt(1, id);
                            try (ResultSet existing = ps.executeQuery()) {
                                if (!existing.next()) return err(404, "Không tìm thấy nhân vật.");

                                String name = WebAdminCodec.getStr(payload, "name", existing.getString("name")).trim();
                                if (name.isEmpty() || name.length() > 20) return err(422, "Tên nhân vật phải từ 1 đến 20 ký tự.");
                                int head = WebAdminCodec.getInt(payload, "head", existing.getInt("head"));
                                int gender = Math.max(0, Math.min(2, WebAdminCodec.getInt(payload, "gender", existing.getInt("gender"))));
                                int clanId = WebAdminCodec.getInt(payload, "clan_id", existing.getInt("clan_id"));
                                int ptSukien = WebAdminCodec.getInt(payload, "point_sukien", existing.getInt("point_sukien"));
                                int whis = WebAdminCodec.getInt(payload, "thachdauwhis", existing.getInt("thachdauwhis"));
                                int maydam = WebAdminCodec.getInt(payload, "point_maydam", existing.getInt("point_maydam"));

                                String invJson = payload.has("inventory") && payload.get("inventory").isJsonObject()
                                        ? WebAdminCodec.encodeInventory(payload.getAsJsonObject("inventory"), existing.getString("data_inventory"))
                                        : existing.getString("data_inventory");
                                String ptJson = payload.has("point") && payload.get("point").isJsonObject()
                                        ? WebAdminCodec.encodePoint(payload.getAsJsonObject("point"), existing.getString("data_point"))
                                        : existing.getString("data_point");
                                String bodyJson = payload.has("items_body") && payload.get("items_body").isJsonArray()
                                        ? WebAdminCodec.encodeItems(payload.getAsJsonArray("items_body"))
                                        : existing.getString("items_body");
                                String bagJson = payload.has("items_bag") && payload.get("items_bag").isJsonArray()
                                        ? WebAdminCodec.encodeItems(payload.getAsJsonArray("items_bag"))
                                        : existing.getString("items_bag");
                                String boxJson = payload.has("items_box") && payload.get("items_box").isJsonArray()
                                        ? WebAdminCodec.encodeItems(payload.getAsJsonArray("items_box"))
                                        : existing.getString("items_box");
                                String petJson = payload.has("pet")
                                        ? WebAdminCodec.encodePet(payload.get("pet").isJsonObject() ? payload.getAsJsonObject("pet") : null, existing.getString("pet"))
                                        : existing.getString("pet");
                                String taskJson = payload.has("task") && payload.get("task").isJsonObject()
                                        ? WebAdminCodec.encodeTask(payload.getAsJsonObject("task"), existing.getString("data_task"))
                                        : existing.getString("data_task");
                                String sideTaskJson = payload.has("side_task") && payload.get("side_task").isJsonObject()
                                        ? WebAdminCodec.encodeDailyTask(payload.getAsJsonObject("side_task"))
                                        : existing.getString("data_side_task");
                                String clanTaskJson = payload.has("clan_task") && payload.get("clan_task").isJsonObject()
                                        ? WebAdminCodec.encodeDailyTask(payload.getAsJsonObject("clan_task"))
                                        : existing.getString("data_clan_task");
                                String badgesJson = payload.has("badges") && payload.get("badges").isJsonArray()
                                        ? WebAdminCodec.encodePlayerBadges(payload.getAsJsonArray("badges"))
                                        : (existing.getString("dataBadges") != null ? existing.getString("dataBadges") : "[]");

                                try (PreparedStatement up = con.prepareStatement(
                                        "UPDATE player SET name=?, head=?, gender=?, clan_id=?, point_sukien=?, thachdauwhis=?, point_maydam=?, "
                                                + "data_inventory=?, data_point=?, items_body=?, items_bag=?, items_box=?, "
                                                + "pet=?, data_task=?, data_side_task=?, data_clan_task=?, dataBadges=? WHERE id=?")) {
                                    up.setString(1, name);
                                    up.setInt(2, head);
                                    up.setInt(3, gender);
                                    up.setInt(4, clanId);
                                    up.setInt(5, ptSukien);
                                    up.setInt(6, whis);
                                    up.setInt(7, maydam);
                                    up.setString(8, invJson);
                                    up.setString(9, ptJson);
                                    up.setString(10, bodyJson);
                                    up.setString(11, bagJson);
                                    up.setString(12, boxJson);
                                    up.setString(13, petJson);
                                    up.setString(14, taskJson);
                                    up.setString(15, sideTaskJson);
                                    up.setString(16, clanTaskJson);
                                    up.setString(17, badgesJson);
                                    up.setInt(18, id);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Lưu toàn bộ hồ sơ nhân vật #" + id + " (" + name + ")");
                                return ok("Đã lưu dữ liệu nhân vật " + name + " (#" + id + ") thành công!"
                                        + (kickedOnline ? " (Hệ thống đã tự động ngắt kết nối phiên đang online để bảo toàn dữ liệu mới)." : ""));
                            }
                        }
                    }

                    case "player_set_aura": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        if (!ServerManager.isRunning) return err(503, "Game server chưa sẵn sàng.");

                        int playerId = WebAdminCodec.getInt(in, "player_id", 0);
                        String playerName = WebAdminCodec.getStr(in, "player_name", "").trim();
                        String target = WebAdminCodec.getStr(in, "target", "").trim();
                        if (playerId <= 0 && playerName.isEmpty() && !target.isEmpty()) {
                            if (isDigits(target)) {
                                Integer parsedTarget = tryParsePositiveInt(target);
                                if (parsedTarget == null) {
                                    return err(422, "ID nhân vật không hợp lệ.");
                                }
                                playerId = parsedTarget;
                            } else {
                                playerName = target;
                            }
                        }

                        Player pl = null;
                        if (playerId > 0) {
                            pl = Client.gI().getPlayer((long) playerId);
                        }
                        if (pl == null && !playerName.isEmpty()) {
                            pl = Client.gI().getPlayer(playerName);
                        }
                        if (pl == null) {
                            return err(404, "Nhân vật không online hoặc không tồn tại.");
                        }

                        String mode = WebAdminCodec.getStr(in, "mode", "full").trim().toLowerCase();
                        int auraId = WebAdminCodec.getInt(in, "aura_id", -1);
                        int ringId = WebAdminCodec.getInt(in, "ring_id", -1);
                        int frontId = WebAdminCodec.getInt(in, "front_id", -1);
                        int layer = WebAdminCodec.getInt(in, "layer", 0);

                        switch (mode) {
                            case "off": {
                                pl.hideEquipAura = true;
                                pl.customAuraOverrideId = -1;
                                pl.customRingOverrideId = -1;
                                pl.customFrontOverrideId = -1;
                                Service.gI().removeActiveCustomAura(pl);
                                break;
                            }
                            case "auto": {
                                pl.hideEquipAura = false;
                                pl.customAuraOverrideId = -1;
                                pl.customRingOverrideId = -1;
                                pl.customFrontOverrideId = -1;
                                Service.gI().refreshEquipmentAura(pl, true);
                                break;
                            }
                            case "full": {
                                if (auraId < 285 || auraId > 294) {
                                    return err(422, "aura_id không hợp lệ (285..294).");
                                }
                                pl.hideEquipAura = false;
                                pl.customAuraOverrideId = auraId;
                                pl.customRingOverrideId = -1;
                                pl.customFrontOverrideId = -1;
                                Service.gI().refreshEquipmentAura(pl, true);
                                break;
                            }
                            case "mix": {
                                if (ringId == 0) {
                                    ringId = -1;
                                }
                                if (frontId == 0) {
                                    frontId = -1;
                                }
                                if (ringId != -1 && (ringId < 305 || ringId > 314)) {
                                    return err(422, "ring_id không hợp lệ (305..314 hoặc 0/-1).");
                                }
                                if (frontId != -1 && (frontId < 295 || frontId > 304)) {
                                    return err(422, "front_id không hợp lệ (295..304 hoặc 0/-1).");
                                }
                                int backEff = auraId;
                                if (backEff > 0 && (backEff < 285 || backEff > 294)) {
                                    return err(422, "aura_id không hợp lệ (285..294 hoặc 0/-1).");
                                }
                                if (backEff <= 0 && ringId == -1 && frontId == -1) {
                                    return err(422, "Chọn ít nhất 1 lớp (ring_id / aura_id / front_id) cho chế độ mix.");
                                }
                                if (backEff > 0) {
                                    pl.hideEquipAura = false;
                                    pl.customAuraOverrideId = backEff;
                                    pl.customRingOverrideId = ringId;
                                    pl.customFrontOverrideId = frontId;
                                    Service.gI().refreshEquipmentAura(pl, true);
                                    auraId = backEff;
                                } else {
                                    Service.gI().removeActiveCustomAura(pl);
                                    pl.hideEquipAura = true;
                                    pl.customAuraOverrideId = -1;
                                    pl.customRingOverrideId = ringId;
                                    pl.customFrontOverrideId = frontId;
                                    if (pl.zone != null) {
                                        if (ringId > 0) {
                                            Service.gI().sendEffAllPlayer(pl, ringId, 0, -1, 1);
                                        }
                                        if (frontId > 0) {
                                            Service.gI().sendEffAllPlayer(pl, frontId, 1, -1, 1);
                                        }
                                    }
                                    pl.activeRingEffId = ringId;
                                    pl.activeEquipAuraId = -1;
                                    pl.activeFrontEffId = frontId;
                                    auraId = 0;
                                }
                                break;
                            }
                            case "single": {
                                int singleEffId = auraId > 0 ? auraId : (frontId > 0 ? frontId : ringId);
                                boolean validRange = (singleEffId >= 285 && singleEffId <= 294)
                                        || (singleEffId >= 295 && singleEffId <= 304)
                                        || (singleEffId >= 305 && singleEffId <= 314);
                                if (!validRange) {
                                    return err(422, "ID hào quang single không hợp lệ (285..314).");
                                }
                                if (layer < 0 || layer > 2) {
                                    return err(422, "layer không hợp lệ (0|1|2).");
                                }
                                int sendLayer = (layer == 1) ? 1 : 0;
                                Service.gI().removeActiveCustomAura(pl);
                                pl.hideEquipAura = true;
                                pl.customAuraOverrideId = -1;
                                pl.customRingOverrideId = -1;
                                pl.customFrontOverrideId = -1;
                                if (pl.zone != null) {
                                    Service.gI().sendEffAllPlayer(pl, singleEffId, sendLayer, -1, 1);
                                }
                                if (singleEffId >= 305) {
                                    pl.activeRingEffId = singleEffId;
                                } else if (singleEffId >= 295) {
                                    pl.activeFrontEffId = singleEffId;
                                } else {
                                    pl.activeEquipAuraId = singleEffId;
                                }
                                auraId = singleEffId;
                                break;
                            }
                            default:
                                return err(422, "mode không hợp lệ (full|single|mix|auto|off).");
                        }

                        JsonObject extra = new JsonObject();
                        extra.addProperty("online", true);
                        extra.addProperty("player_id", (int) pl.id);
                        extra.addProperty("player_name", pl.name);
                        extra.addProperty("mode", mode);
                        extra.addProperty("aura_id", auraId);
                        extra.addProperty("ring_id", pl.activeRingEffId);
                        extra.addProperty("front_id", pl.activeFrontEffId);
                        extra.addProperty("layer", layer);
                        WebAdminCodec.appendLog(actor, "aura", "Đặt hào quang Live cho " + pl.name + " (#" + pl.id + "): mode=" + mode
                                + ", aura=" + auraId + ", ring=" + pl.activeRingEffId + ", front=" + pl.activeFrontEffId + ", layer=" + layer);
                        return ok("Đã cập nhật hào quang Live cho " + pl.name + " (mode: " + mode + ").", extra);
                    }

                    case "player_buff_item": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        String target = WebAdminCodec.getStr(in, "target", "").trim();
                        int itemId = WebAdminCodec.getInt(in, "item_id", -1);
                        int rawQty = WebAdminCodec.getInt(in, "quantity", 1);
                        if (rawQty < 1 || rawQty > 99999) return err(422, "Số lượng vật phẩm phải nằm trong khoảng 1..99999.");
                        int qty = rawQty;
                        boolean toBox = "box".equalsIgnoreCase(WebAdminCodec.getStr(in, "target_bag", "bag"));
                        String whereCol = toBox ? "items_box" : "items_bag";
                        JsonArray rawOptions = in.has("options") && in.get("options").isJsonArray() ? in.getAsJsonArray("options") : new JsonArray();
                        JsonArray options = sanitizeItemOptions(rawOptions);
                        if (options.size() == 0) {
                            player_badges.BagesTemplate badgeTpl = player_badges.BagesTemplate.fineBadgesbyIdItem(itemId);
                            if (badgeTpl != null && badgeTpl.options != null && !badgeTpl.options.isEmpty()) {
                                boolean hasLock30 = false;
                                for (ItemOption bo : badgeTpl.options) {
                                    if (bo != null && bo.optionTemplate != null) {
                                        JsonObject oObj = new JsonObject();
                                        oObj.addProperty("id", bo.optionTemplate.id);
                                        oObj.addProperty("param", bo.param);
                                        options.add(oObj);
                                        if (bo.optionTemplate.id == 30) {
                                            hasLock30 = true;
                                        }
                                    }
                                }
                                if (!hasLock30) {
                                    JsonObject lockObj = new JsonObject();
                                    lockObj.addProperty("id", 30);
                                    lockObj.addProperty("param", 0);
                                    options.add(lockObj);
                                }
                            }
                        }

                        if (target.isEmpty() || itemId < 0 || itemId > Short.MAX_VALUE) return err(422, "Vui lòng chọn nhân vật và vật phẩm hợp lệ (0..32767).");
                        String itemName = queryScalarString(con, "SELECT NAME FROM item_template WHERE id = ? LIMIT 1", itemId);
                        if (itemName == null) return err(422, "Không tồn tại vật phẩm ID #" + itemId + ".");

                        int pid;
                        String pname;
                        String rawBox;
                        boolean targetIsDigits = isDigits(target);
                        Integer parsedTargetId = null;
                        if (targetIsDigits) {
                            parsedTargetId = tryParsePositiveInt(target);
                            if (parsedTargetId == null) {
                                return err(422, "ID nhân vật không hợp lệ.");
                            }
                        }
                        try (PreparedStatement ps = targetIsDigits
                                ? con.prepareStatement("SELECT id, name, " + whereCol + " FROM player WHERE id = ? OR name = ? LIMIT 1")
                                : con.prepareStatement("SELECT id, name, " + whereCol + " FROM player WHERE name = ? LIMIT 1")) {
                            if (targetIsDigits) {
                                ps.setInt(1, parsedTargetId);
                                ps.setString(2, target);
                            } else {
                                ps.setString(1, target);
                            }
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) return err(404, "Không tìm thấy nhân vật '" + target + "'.");
                                pid = rs.getInt("id");
                                pname = rs.getString("name");
                                rawBox = rs.getString(whereCol);
                            }
                        }

                        String boxLabel = toBox ? "Rương đồ" : "Hành trang";

                        // Nếu nhân vật ĐANG ONLINE trong game, gửi vật phẩm TRỰC TIẾP vào túi đồ live!
                        Player onlinePl = findOnlinePlayer(pid);
                        if (onlinePl != null) {
                            try {
                                Item liveItem = ItemService.gI().createNewItem((short) itemId);
                                liveItem.quantity = qty;
                                liveItem.itemOptions.clear();
                                for (int i = 0; i < options.size(); i++) {
                                    JsonElement el = options.get(i);
                                    if (el == null || !el.isJsonObject()) {
                                        continue;
                                    }
                                    JsonObject o = el.getAsJsonObject();
                                    int oid = WebAdminCodec.getInt(o, "id", -1);
                                    int prm = WebAdminCodec.getInt(o, "param", 0);
                                    if (oid >= 0) {
                                        liveItem.itemOptions.add(new ItemOption(oid, prm));
                                    }
                                }
                                boolean added;
                                synchronized (onlinePl.inventory) {
                                    added = toBox
                                            ? InventoryService.gI().addItemBox(onlinePl, liveItem)
                                            : InventoryService.gI().addItemBag(onlinePl, liveItem);
                                }
                                if (!added) {
                                    return err(422, boxLabel + " của nhân vật " + pname + " (đang Online) đã đầy, không còn ô trống!");
                                }
                                if (toBox) {
                                    InventoryService.gI().sendItemBox(onlinePl);
                                } else {
                                    InventoryService.gI().sendItemBags(onlinePl);
                                }
                                Service.gI().sendThongBao(onlinePl, "Bạn nhận được x" + qty + " " + itemName + " từ Admin!");
                                PlayerDAO.updatePlayer(onlinePl);
                                WebAdminCodec.appendLog(actor, "players", "Buff Live Online x" + qty + " " + itemName + " (#" + itemId + ") vào " + boxLabel + " của " + pname + " (#" + pid + ")");
                                return ok("Đã trao trực tiếp x" + qty + " [" + itemName + "] vào " + boxLabel + " của " + pname + " ngay trong game!");
                            } catch (Exception liveEx) {
                                return err(500, "Lỗi trao vật phẩm Live Online (đã hủy để tránh ghi đè DB): " + liveEx.getMessage());
                            }
                        }

                        JsonArray slots = WebAdminCodec.decodeItems(rawBox);
                        boolean placed = false;
                        long now = System.currentTimeMillis();
                        for (int i = 0; i < slots.size(); i++) {
                            JsonObject slot = slots.get(i).getAsJsonObject();
                            if (WebAdminCodec.getInt(slot, "id", -1) < 0) {
                                slot.addProperty("id", itemId);
                                slot.addProperty("quantity", qty);
                                slot.add("options", options);
                                slot.addProperty("create_time", now);
                                placed = true;
                                break;
                            }
                        }
                        if (!placed) {
                            return err(422, boxLabel + " của nhân vật " + pname + " đã đầy, không còn ô trống!");
                        }
                        String encoded = WebAdminCodec.encodeItems(slots);
                        try (PreparedStatement up = con.prepareStatement("UPDATE player SET " + whereCol + " = ? WHERE id = ?")) {
                            up.setString(1, encoded);
                            up.setInt(2, pid);
                            up.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "players", "Buff x" + qty + " " + itemName + " (#" + itemId + ") vào " + boxLabel + " của " + pname + " (#" + pid + ")");
                        return ok("Đã gửi x" + qty + " [" + itemName + "] vào " + boxLabel + " của nhân vật " + pname + "!");
                    }

                    case "player_delete_item_slot": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int pid = WebAdminCodec.getInt(in, "player_id", 0);
                        String target = WebAdminCodec.getStr(in, "target", "bag").trim().toLowerCase(java.util.Locale.ROOT);
                        int slot = WebAdminCodec.getInt(in, "slot", -1);
                        int itemId = WebAdminCodec.getInt(in, "item_id", -1);
                        if (pid <= 0 || slot < 0 || itemId < 0
                                || (!"bag".equals(target) && !"box".equals(target) && !"body".equals(target))) {
                            return err(422, "Tham số xóa ô vật phẩm không hợp lệ.");
                        }

                        String whereCol;
                        String boxLabel;
                        if ("box".equals(target)) {
                            whereCol = "items_box";
                            boxLabel = "Rương đồ";
                        } else if ("body".equals(target)) {
                            whereCol = "items_body";
                            boxLabel = "Đang mặc";
                        } else {
                            whereCol = "items_bag";
                            boxLabel = "Hành trang";
                        }

                        String pname;
                        String rawCol;
                        try (PreparedStatement ps = con.prepareStatement("SELECT name, " + whereCol + " FROM player WHERE id = ? LIMIT 1")) {
                            ps.setInt(1, pid);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) return err(404, "Không tìm thấy nhân vật #" + pid + ".");
                                pname = rs.getString("name");
                                rawCol = rs.getString(whereCol);
                            }
                        }
                        String itemName = queryScalarString(con, "SELECT NAME FROM item_template WHERE id = ? LIMIT 1", itemId);
                        if (itemName == null || itemName.trim().isEmpty()) {
                            itemName = "Item #" + itemId;
                        }

                        Player onlinePl = findOnlinePlayer(pid);
                        if (onlinePl != null && onlinePl.inventory != null) {
                            try {
                                int removedQty;
                                synchronized (onlinePl.inventory) {
                                    List<Item> list = "box".equals(target)
                                            ? onlinePl.inventory.itemsBox
                                            : ("body".equals(target) ? onlinePl.inventory.itemsBody : onlinePl.inventory.itemsBag);
                                    if (list == null || slot >= list.size()) {
                                        return err(409, "Ô đồ #" + slot + " không tồn tại trong " + boxLabel + ".");
                                    }
                                    Item cur = list.get(slot);
                                    if (cur == null || !cur.isNotNullItem() || cur.template == null || cur.template.id != itemId) {
                                        return err(409, "Ô đồ #" + slot + " đã thay đổi hoặc không còn khớp vật phẩm #" + itemId + ".");
                                    }
                                    removedQty = Math.max(1, cur.quantity);
                                    list.set(slot, ItemService.gI().createItemNull());
                                }
                                if ("box".equals(target)) {
                                    InventoryService.gI().sendItemBox(onlinePl);
                                } else if ("body".equals(target)) {
                                    InventoryService.gI().sendItemBody(onlinePl);
                                    Service.gI().Send_Caitrang(onlinePl);
                                    if (onlinePl.nPoint != null) {
                                        onlinePl.nPoint.calPoint();
                                    }
                                    Service.gI().point(onlinePl);
                                } else {
                                    InventoryService.gI().sendItemBags(onlinePl);
                                }
                                PlayerDAO.updatePlayer(onlinePl);
                                WebAdminCodec.appendLog(actor, "players",
                                        "Xóa Live ô #" + slot + " (" + boxLabel + ") x" + removedQty + " " + itemName + " (#" + itemId + ") của " + pname + " (#" + pid + ")");
                                return ok("Đã xóa Live x" + removedQty + " [" + itemName + "] ở ô #" + slot + " (" + boxLabel + ") của " + pname + "!");
                            } catch (Exception liveEx) {
                                return err(500, "Lỗi xóa vật phẩm Live Online (đã hủy để tránh lệch RAM/DB): " + liveEx.getMessage());
                            }
                        }

                        JsonArray slots = WebAdminCodec.decodeItems(rawCol);
                        if (slot >= slots.size() || slots.get(slot) == null || !slots.get(slot).isJsonObject()) {
                            return err(409, "Ô đồ #" + slot + " không tồn tại trong " + boxLabel + ".");
                        }
                        JsonObject sObj = slots.get(slot).getAsJsonObject();
                        int curId = WebAdminCodec.getInt(sObj, "id", -1);
                        int curQty = WebAdminCodec.getInt(sObj, "quantity", 0);
                        if (curId != itemId || curQty <= 0) {
                            return err(409, "Ô đồ #" + slot + " đã thay đổi hoặc không còn khớp vật phẩm #" + itemId + ".");
                        }
                        sObj.addProperty("id", -1);
                        sObj.addProperty("quantity", 0);
                        sObj.add("options", new JsonArray());
                        sObj.addProperty("create_time", System.currentTimeMillis());

                        String encoded = WebAdminCodec.encodeItems(slots);
                        try (PreparedStatement up = con.prepareStatement("UPDATE player SET " + whereCol + " = ? WHERE id = ?")) {
                            up.setString(1, encoded);
                            up.setInt(2, pid);
                            up.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "players",
                                "Xóa ô #" + slot + " (" + boxLabel + ") x" + curQty + " " + itemName + " (#" + itemId + ") của " + pname + " (#" + pid + ")");
                        return ok("Đã xóa x" + curQty + " [" + itemName + "] ở ô #" + slot + " (" + boxLabel + ") của " + pname + "!");
                    }

                    case "player_control_action": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int pid = WebAdminCodec.getInt(in, "player_id", 0);
                        String op = WebAdminCodec.getStr(in, "op", "").trim().toLowerCase(java.util.Locale.ROOT);
                        if (pid <= 0 || op.isEmpty()) return err(422, "Thiếu player_id hoặc thao tác (op).");

                        String pname;
                        int pGender;
                        String rawPoint;
                        String rawSkills;
                        String rawPet;
                        try (PreparedStatement ps = con.prepareStatement(
                                "SELECT name, gender, data_point, skills, pet FROM player WHERE id = ? LIMIT 1")) {
                            ps.setInt(1, pid);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) return err(404, "Không tìm thấy nhân vật #" + pid + ".");
                                pname = rs.getString("name");
                                pGender = rs.getInt("gender");
                                rawPoint = rs.getString("data_point");
                                rawSkills = rs.getString("skills");
                                rawPet = rs.getString("pet");
                            }
                        }

                        Player onlinePl = findOnlinePlayer(pid);
                        switch (op) {
                            case "save_master_stats": {
                                int limitPower = Math.max(0, Math.min(15, WebAdminCodec.getInt(in, "limit_power", 0)));
                                long power = Math.max(0L, WebAdminCodec.getLong(in, "power", 2000L));
                                long tiemNang = Math.max(0L, WebAdminCodec.getLong(in, "tiem_nang", 2000L));
                                int hpg = (int) Math.max(1L, Math.min(2_000_000_000L, WebAdminCodec.getLong(in, "hpg", 2000L)));
                                int mpg = (int) Math.max(1L, Math.min(2_000_000_000L, WebAdminCodec.getLong(in, "mpg", 2000L)));
                                int dameg = (int) Math.max(1L, Math.min(2_000_000_000L, WebAdminCodec.getLong(in, "dameg", 100L)));
                                int defg = Math.max(0, Math.min(100_000, WebAdminCodec.getInt(in, "defg", 20)));
                                int critg = Math.max(0, Math.min(100, WebAdminCodec.getInt(in, "critg", 0)));

                                if (onlinePl != null && onlinePl.nPoint != null) {
                                    onlinePl.nPoint.limitPower = (byte) limitPower;
                                    onlinePl.nPoint.power = power;
                                    onlinePl.nPoint.tiemNang = tiemNang;
                                    onlinePl.nPoint.hpg = hpg;
                                    onlinePl.nPoint.mpg = mpg;
                                    onlinePl.nPoint.dameg = dameg;
                                    onlinePl.nPoint.defg = defg;
                                    onlinePl.nPoint.critg = (byte) critg;
                                    onlinePl.nPoint.calPoint();
                                    onlinePl.nPoint.setHp(onlinePl.nPoint.hpMax);
                                    onlinePl.nPoint.setMp(onlinePl.nPoint.mpMax);
                                    Service.gI().point(onlinePl);
                                    Service.gI().Send_Info_NV(onlinePl);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    WebAdminCodec.appendLog(actor, "players", "Sửa Live chỉ số SP " + pname + " (#" + pid + ")");
                                    return ok("Đã cập nhật Live chỉ số Sư Phụ cho " + pname + "!");
                                }
                                JsonObject pt = WebAdminCodec.decodePoint(rawPoint);
                                pt.addProperty("limit_power", limitPower);
                                pt.addProperty("power", power);
                                pt.addProperty("tiem_nang", tiemNang);
                                pt.addProperty("hpg", hpg);
                                pt.addProperty("mpg", mpg);
                                pt.addProperty("dameg", dameg);
                                pt.addProperty("defg", defg);
                                pt.addProperty("critg", critg);
                                String encodedPt = WebAdminCodec.encodePoint(pt, rawPoint);
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET data_point = ? WHERE id = ?")) {
                                    up.setString(1, encodedPt);
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Sửa chỉ số SP " + pname + " (#" + pid + ")");
                                return ok("Đã lưu chỉ số Sư Phụ cho " + pname + "!");
                            }

                            case "add_master_tnsm": {
                                long amount = WebAdminCodec.getLong(in, "amount", 0L);
                                if (amount < 1L || amount > 500_000_000_000L) {
                                    return err(422, "Số TNSM cộng thêm phải từ 1 đến 500 tỷ.");
                                }
                                if (onlinePl != null && onlinePl.nPoint != null) {
                                    Service.gI().addSMTN(onlinePl, (byte) 2, amount, false);
                                    Service.gI().point(onlinePl);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    WebAdminCodec.appendLog(actor, "players", "Cộng Live +" + amount + " TNSM SP cho " + pname + " (#" + pid + ")");
                                    return ok("Đã cộng Live +" + amount + " TNSM Sư Phụ cho " + pname + "!");
                                }
                                JsonObject pt = WebAdminCodec.decodePoint(rawPoint);
                                long curP = WebAdminCodec.getLong(pt, "power", 0L);
                                long curT = WebAdminCodec.getLong(pt, "tiem_nang", 0L);
                                long newP = (curP > Long.MAX_VALUE - amount) ? Long.MAX_VALUE : (curP + amount);
                                long newT = (curT > Long.MAX_VALUE - amount) ? Long.MAX_VALUE : (curT + amount);
                                pt.addProperty("power", newP);
                                pt.addProperty("tiem_nang", newT);
                                String encodedPt = WebAdminCodec.encodePoint(pt, rawPoint);
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET data_point = ? WHERE id = ?")) {
                                    up.setString(1, encodedPt);
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Cộng +" + amount + " TNSM SP cho " + pname + " (#" + pid + ")");
                                return ok("Đã cộng +" + amount + " TNSM Sư Phụ cho " + pname + "!");
                            }

                            case "max_master_skills": {
                                int[] planetSkills = pGender == 1
                                        ? new int[]{2, 3, 7, 11, 12, 17, 18, 19}
                                        : (pGender == 2 ? new int[]{4, 5, 8, 13, 14, 21, 23, 19}
                                        : new int[]{0, 1, 6, 9, 10, 20, 22, 19});
                                if (onlinePl != null && onlinePl.playerSkill != null) {
                                    int upgraded = 0;
                                    for (int tid : planetSkills) {
                                        player_system.Template.SkillTemplate tpl = utils.SkillUtil.findSkillTemplate(tid);
                                        if (tpl == null || tpl.skillss == null || tpl.skillss.isEmpty()) {
                                            continue;
                                        }
                                        int maxLv = Math.min(7, tpl.skillss.size());
                                        skill.Skill oldSk = onlinePl.playerSkill.getSkillbyId(tid);
                                        boolean wasLv0 = (oldSk == null || oldSk.point == 0);
                                        skill.Skill maxed = utils.SkillUtil.createSkill(tid, maxLv);
                                        if (maxed == null) {
                                            continue;
                                        }
                                        utils.SkillUtil.setSkill(onlinePl, maxed);
                                        network.Message skMsg = null;
                                        try {
                                            skMsg = Service.gI().messageSubCommand((byte) (wasLv0 ? 23 : 62));
                                            skMsg.writer().writeShort(maxed.skillId);
                                            onlinePl.sendMessage(skMsg);
                                        } catch (Exception ignored) {
                                        } finally {
                                            if (skMsg != null) {
                                                skMsg.cleanup();
                                            }
                                        }
                                        upgraded++;
                                    }
                                    // Max any extra learned skill beyond base planet list (e.g., Super Kame/Ma Phong Ba/Lien Hoan Chuong)
                                    if (onlinePl.playerSkill.skills != null) {
                                        for (skill.Skill sk : new ArrayList<>(onlinePl.playerSkill.skills)) {
                                            if (sk == null || sk.template == null || sk.template.id < 0 || sk.point <= 0) {
                                                continue;
                                            }
                                            player_system.Template.SkillTemplate tpl = utils.SkillUtil.findSkillTemplate(sk.template.id);
                                            if (tpl == null || tpl.skillss == null || tpl.skillss.isEmpty()) {
                                                continue;
                                            }
                                            int maxLv = Math.min(7, tpl.skillss.size());
                                            if (sk.point < maxLv) {
                                                skill.Skill maxed = utils.SkillUtil.createSkill(sk.template.id, maxLv);
                                                if (maxed != null) {
                                                    utils.SkillUtil.setSkill(onlinePl, maxed);
                                                    network.Message skMsg = null;
                                                    try {
                                                        skMsg = Service.gI().messageSubCommand((byte) 62);
                                                        skMsg.writer().writeShort(maxed.skillId);
                                                        onlinePl.sendMessage(skMsg);
                                                    } catch (Exception ignored) {
                                                    } finally {
                                                        if (skMsg != null) {
                                                            skMsg.cleanup();
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Service.gI().sendTimeSkill(onlinePl);
                                    Service.gI().point(onlinePl);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    WebAdminCodec.appendLog(actor, "players", "Max Live Full Skill SP cấp 7 cho " + pname + " (#" + pid + ")");
                                    return ok("Đã nâng Live full " + upgraded + " kỹ năng Sư Phụ lên cấp 7 cho " + pname + "!");
                                }
                                JsonArray skArr = WebAdminCodec.parseArray(rawSkills);
                                JsonArray newArr = new JsonArray();
                                Set<Integer> seen = new LinkedHashSet<>();
                                for (int i = 0; i < skArr.size(); i++) {
                                    JsonElement el = skArr.get(i);
                                    JsonArray row = (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isString())
                                            ? WebAdminCodec.parseArray(el.getAsString())
                                            : (el != null && el.isJsonArray() ? el.getAsJsonArray() : new JsonArray());
                                    if (row.size() < 2) {
                                        continue;
                                    }
                                    int tid = row.get(0).getAsInt();
                                    long lastTime = row.size() > 2 ? row.get(2).getAsLong() : 0L;
                                    int currLv = row.size() > 3 ? row.get(3).getAsInt() : 0;
                                    int maxLv = 7;
                                    try {
                                        player_system.Template.SkillTemplate tpl = utils.SkillUtil.findSkillTemplate(tid);
                                        if (tpl != null && tpl.skillss != null && !tpl.skillss.isEmpty()) {
                                            maxLv = Math.min(7, tpl.skillss.size());
                                        }
                                    } catch (Throwable ignored) {
                                    }
                                    seen.add(tid);
                                    newArr.add("[" + tid + "," + maxLv + "," + lastTime + "," + currLv + "]");
                                }
                                for (int tid : planetSkills) {
                                    if (!seen.contains(tid)) {
                                        int maxLv = 7;
                                        try {
                                            player_system.Template.SkillTemplate tpl = utils.SkillUtil.findSkillTemplate(tid);
                                            if (tpl != null && tpl.skillss != null && !tpl.skillss.isEmpty()) {
                                                maxLv = Math.min(7, tpl.skillss.size());
                                            }
                                        } catch (Throwable ignored) {
                                        }
                                        newArr.add("[" + tid + "," + maxLv + ",0,0]");
                                    }
                                }
                                String encodedSkills = new com.google.gson.Gson().toJson(newArr);
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET skills = ? WHERE id = ?")) {
                                    up.setString(1, encodedSkills);
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Max Full Skill SP cấp 7 cho " + pname + " (#" + pid + ")");
                                return ok("Đã nâng full kỹ năng Sư Phụ lên cấp 7 cho " + pname + "!");
                            }

                            case "save_pet_stats": {
                                String petName = WebAdminCodec.getStr(in, "name", "$Đệ tử").trim();
                                if (petName.isEmpty()) petName = "$Đệ tử";
                                int petType = Math.max(0, Math.min(5, WebAdminCodec.getInt(in, "type", 0)));
                                int limitPower = Math.max(0, Math.min(15, WebAdminCodec.getInt(in, "limit_power", 0)));
                                long power = Math.max(0L, WebAdminCodec.getLong(in, "power", 2000L));
                                long tiemNang = Math.max(0L, WebAdminCodec.getLong(in, "tiem_nang", 2000L));
                                int hpg = (int) Math.max(1L, Math.min(2_000_000_000L, WebAdminCodec.getLong(in, "hpg", 2000L)));
                                int mpg = (int) Math.max(1L, Math.min(2_000_000_000L, WebAdminCodec.getLong(in, "mpg", 2000L)));
                                int dameg = (int) Math.max(1L, Math.min(2_000_000_000L, WebAdminCodec.getLong(in, "dameg", 100L)));
                                int defg = Math.max(0, Math.min(100_000, WebAdminCodec.getInt(in, "defg", 20)));
                                int critg = Math.max(0, Math.min(100, WebAdminCodec.getInt(in, "critg", 0)));

                                if (onlinePl != null) {
                                    if (onlinePl.pet == null || onlinePl.pet.nPoint == null) {
                                        return err(422, "Nhân vật " + pname + " chưa có Đệ Tử.");
                                    }
                                    onlinePl.pet.name = petName;
                                    onlinePl.pet.typePet = (byte) petType;
                                    onlinePl.pet.nPoint.limitPower = (byte) limitPower;
                                    onlinePl.pet.nPoint.power = power;
                                    onlinePl.pet.nPoint.tiemNang = tiemNang;
                                    onlinePl.pet.nPoint.hpg = hpg;
                                    onlinePl.pet.nPoint.mpg = mpg;
                                    onlinePl.pet.nPoint.dameg = dameg;
                                    onlinePl.pet.nPoint.defg = defg;
                                    onlinePl.pet.nPoint.critg = (byte) critg;
                                    onlinePl.pet.nPoint.calPoint();
                                    onlinePl.pet.nPoint.setHp(onlinePl.pet.nPoint.hpMax);
                                    onlinePl.pet.nPoint.setMp(onlinePl.pet.nPoint.mpMax);
                                    Service.gI().showInfoPet(onlinePl);
                                    Service.gI().point(onlinePl);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    WebAdminCodec.appendLog(actor, "players", "Sửa Live chỉ số Đệ Tử của " + pname + " (#" + pid + ")");
                                    return ok("Đã cập nhật Live chỉ số Đệ Tử của " + pname + "!");
                                }
                                JsonObject petObj = WebAdminCodec.decodePet(rawPet);
                                if (!WebAdminCodec.getBool(petObj, "has_pet", false)) {
                                    return err(422, "Nhân vật " + pname + " chưa có Đệ Tử.");
                                }
                                petObj.addProperty("name", petName);
                                petObj.addProperty("type", petType);
                                petObj.addProperty("limit_power", limitPower);
                                petObj.addProperty("power", power);
                                petObj.addProperty("tiem_nang", tiemNang);
                                petObj.addProperty("hpg", hpg);
                                petObj.addProperty("mpg", mpg);
                                petObj.addProperty("dameg", dameg);
                                petObj.addProperty("defg", defg);
                                petObj.addProperty("critg", critg);
                                String encodedPet = WebAdminCodec.encodePet(petObj, rawPet);
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET pet = ? WHERE id = ?")) {
                                    up.setString(1, encodedPet);
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Sửa chỉ số Đệ Tử của " + pname + " (#" + pid + ")");
                                return ok("Đã lưu chỉ số Đệ Tử của " + pname + "!");
                            }

                            case "add_pet_tnsm": {
                                long amount = WebAdminCodec.getLong(in, "amount", 0L);
                                if (amount < 1L || amount > 500_000_000_000L) {
                                    return err(422, "Số TNSM đệ tử cộng thêm phải từ 1 đến 500 tỷ.");
                                }
                                if (onlinePl != null) {
                                    if (onlinePl.pet == null || onlinePl.pet.nPoint == null) {
                                        return err(422, "Nhân vật " + pname + " chưa có Đệ Tử.");
                                    }
                                    Service.gI().addSMTN(onlinePl.pet, (byte) 2, amount, false);
                                    Service.gI().showInfoPet(onlinePl);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    WebAdminCodec.appendLog(actor, "players", "Cộng Live +" + amount + " TNSM Đệ Tử cho " + pname + " (#" + pid + ")");
                                    return ok("Đã cộng Live +" + amount + " TNSM Đệ Tử cho " + pname + "!");
                                }
                                JsonObject petObj = WebAdminCodec.decodePet(rawPet);
                                if (!WebAdminCodec.getBool(petObj, "has_pet", false)) {
                                    return err(422, "Nhân vật " + pname + " chưa có Đệ Tử.");
                                }
                                long curP = WebAdminCodec.getLong(petObj, "power", 0L);
                                long curT = WebAdminCodec.getLong(petObj, "tiem_nang", 0L);
                                long newP = (curP > Long.MAX_VALUE - amount) ? Long.MAX_VALUE : (curP + amount);
                                long newT = (curT > Long.MAX_VALUE - amount) ? Long.MAX_VALUE : (curT + amount);
                                petObj.addProperty("power", newP);
                                petObj.addProperty("tiem_nang", newT);
                                String encodedPet = WebAdminCodec.encodePet(petObj, rawPet);
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET pet = ? WHERE id = ?")) {
                                    up.setString(1, encodedPet);
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Cộng +" + amount + " TNSM Đệ Tử cho " + pname + " (#" + pid + ")");
                                return ok("Đã cộng +" + amount + " TNSM Đệ Tử cho " + pname + "!");
                            }

                            case "max_pet_skills": {
                                if (onlinePl != null) {
                                    player.Pet pet = onlinePl.pet;
                                    if (pet == null || pet.playerSkill == null) {
                                        return err(422, "Nhân vật " + pname + " chưa có Đệ Tử.");
                                    }
                                    int maxSlots = (pet.typePet == 2 || pet.typePet == 3 || pet.typePet == 4) ? 6
                                            : (pet.typePet == 5 ? 5 : 4);
                                    while (pet.playerSkill.skills.size() < maxSlots) {
                                        pet.playerSkill.skills.add(utils.SkillUtil.createSkillLevel0(-1));
                                    }
                                    if (pet.playerSkill.skills.get(0) == null || pet.playerSkill.skills.get(0).skillId == -1) {
                                        int baseId = pet.gender == 1 ? 2 : (pet.gender == 2 ? 4 : 0);
                                        pet.playerSkill.skills.set(0, utils.SkillUtil.createSkill(baseId, 1));
                                    }
                                    if (maxSlots > 1 && (pet.playerSkill.skills.get(1) == null || pet.playerSkill.skills.get(1).skillId == -1)) {
                                        pet.openSkill2();
                                    }
                                    if (maxSlots > 2 && (pet.playerSkill.skills.get(2) == null || pet.playerSkill.skills.get(2).skillId == -1)) {
                                        pet.openSkill3();
                                    }
                                    if (maxSlots > 3 && (pet.playerSkill.skills.get(3) == null || pet.playerSkill.skills.get(3).skillId == -1)) {
                                        pet.openSkill4();
                                    }
                                    if (maxSlots > 4 && (pet.playerSkill.skills.get(4) == null || pet.playerSkill.skills.get(4).skillId == -1)) {
                                        pet.openSkill5();
                                    }
                                    if (maxSlots > 5 && (pet.playerSkill.skills.get(5) == null || pet.playerSkill.skills.get(5).skillId == -1)) {
                                        pet.openSkill6();
                                    }
                                    int upgraded = 0;
                                    for (int i = 0; i < pet.playerSkill.skills.size(); i++) {
                                        skill.Skill sk = pet.playerSkill.skills.get(i);
                                        if (sk == null || sk.template == null || sk.template.id < 0) {
                                            continue;
                                        }
                                        player_system.Template.SkillTemplate tpl = utils.SkillUtil.findSkillTemplate(sk.template.id);
                                        if (tpl == null || tpl.skillss == null || tpl.skillss.isEmpty()) {
                                            continue;
                                        }
                                        int maxLv = Math.min(7, tpl.skillss.size());
                                        skill.Skill maxed = utils.SkillUtil.createSkill(sk.template.id, maxLv);
                                        if (maxed != null) {
                                            if (maxed.template.id == skill.Skill.KAMEJOKO
                                                    || maxed.template.id == skill.Skill.MASENKO
                                                    || maxed.template.id == skill.Skill.ANTOMIC) {
                                                maxed.coolDown = 1000;
                                            }
                                            pet.playerSkill.skills.set(i, maxed);
                                            upgraded++;
                                        }
                                    }
                                    if (pet.nPoint != null) {
                                        pet.nPoint.calPoint();
                                    }
                                    Service.gI().showInfoPet(onlinePl);
                                    Service.gI().point(onlinePl);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    WebAdminCodec.appendLog(actor, "players", "Mở & Max Live " + upgraded + " Skill Đệ Tử cấp 7 cho " + pname + " (#" + pid + ")");
                                    return ok("Đã mở & nâng Live full " + upgraded + " kỹ năng Đệ Tử lên cấp 7 cho " + pname + "!");
                                }
                                JsonArray petRoot = WebAdminCodec.parseArray(rawPet);
                                if (petRoot.size() < 4) {
                                    return err(422, "Nhân vật " + pname + " chưa có Đệ Tử.");
                                }
                                JsonObject petObj = WebAdminCodec.decodePet(rawPet);
                                int petType = WebAdminCodec.getInt(petObj, "type", 0);
                                int petGender = WebAdminCodec.getInt(petObj, "gender", 0);
                                int maxSlots = (petType == 2 || petType == 3 || petType == 4) ? 6
                                        : (petType == 5 ? 5 : 4);
                                JsonArray skArr = WebAdminCodec.parseArray(petRoot.get(3).getAsString());
                                int[] defaults = new int[]{
                                        petGender == 1 ? 2 : (petGender == 2 ? 4 : 0),
                                        petGender == 1 ? 3 : (petGender == 2 ? 5 : 1),
                                        petGender == 1 ? 8 : (petGender == 2 ? 6 : 6),
                                        petGender == 1 ? 12 : (petGender == 2 ? 19 : 13),
                                        petGender == 1 ? 26 : (petGender == 2 ? 25 : 24),
                                        petGender == 1 ? 24 : 26
                                };
                                JsonArray newSk = new JsonArray();
                                int s5Id = -1;
                                for (int i = 0; i < maxSlots; i++) {
                                    int tid = -1;
                                    long lastTime = 0L;
                                    int currLv = 0;
                                    if (i < skArr.size()) {
                                        JsonElement el = skArr.get(i);
                                        JsonArray row = (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isString())
                                                ? WebAdminCodec.parseArray(el.getAsString())
                                                : (el != null && el.isJsonArray() ? el.getAsJsonArray() : new JsonArray());
                                        if (row.size() >= 2) {
                                            tid = row.get(0).getAsInt();
                                            lastTime = row.size() > 2 ? row.get(2).getAsLong() : 0L;
                                            currLv = row.size() > 3 ? row.get(3).getAsInt() : 0;
                                        }
                                    }
                                    if (tid < 0) {
                                        tid = defaults[i];
                                        if (i == 5 && tid == s5Id) {
                                            tid = (s5Id == 24) ? 26 : 24;
                                        }
                                    }
                                    if (i == 4) s5Id = tid;
                                    int maxLv = 7;
                                    try {
                                        player_system.Template.SkillTemplate tpl = utils.SkillUtil.findSkillTemplate(tid);
                                        if (tpl != null && tpl.skillss != null && !tpl.skillss.isEmpty()) {
                                            maxLv = Math.min(7, tpl.skillss.size());
                                        }
                                    } catch (Throwable ignored) {
                                    }
                                    newSk.add("[" + tid + "," + maxLv + "," + lastTime + "," + currLv + "]");
                                }
                                com.google.gson.Gson g = new com.google.gson.Gson();
                                petRoot.set(3, new com.google.gson.JsonPrimitive(g.toJson(newSk)));
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET pet = ? WHERE id = ?")) {
                                    up.setString(1, g.toJson(petRoot));
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Mở & Max " + maxSlots + " Skill Đệ Tử cấp 7 cho " + pname + " (#" + pid + ")");
                                return ok("Đã mở & nâng full " + maxSlots + " kỹ năng Đệ Tử lên cấp 7 cho " + pname + "!");
                            }

                            case "unstuck_home": {
                                int homeMapId = (pGender == 1) ? 7 : (pGender == 2 ? 14 : 0);
                                String villageName = (pGender == 1) ? "Làng Mori" : (pGender == 2 ? "Làng Kakarot" : "Làng Aru");
                                if (onlinePl != null) {
                                    if (services_func.TransactionService.gI().check(onlinePl)) {
                                        return err(409, "Nhân vật đang giao dịch, vui lòng hoàn tất hoặc hủy giao dịch trước khi kéo kẹt.");
                                    }
                                    if (onlinePl.isDie() && onlinePl.nPoint != null) {
                                        Service.gI().hsChar(onlinePl, onlinePl.nPoint.hpMax, onlinePl.nPoint.mpMax);
                                    }
                                    map.service.ChangeMapService.gI().changeMapInYard(onlinePl, homeMapId, -1, -1);
                                    PlayerDAO.updatePlayer(onlinePl);
                                    Service.gI().sendThongBao(onlinePl, "Bạn đã được kéo kẹt map về " + villageName + " từ Web!");
                                    WebAdminCodec.appendLog(actor, "players", "Kéo kẹt Live " + pname + " (#" + pid + ") -> " + villageName);
                                    return ok("Đã kéo kẹt trực tiếp nhân vật " + pname + " về " + villageName + " (Map " + homeMapId + ")!");
                                }
                                String homeLoc = "[" + homeMapId + ",300,336]";
                                try (PreparedStatement up = con.prepareStatement("UPDATE player SET data_location = ? WHERE id = ?")) {
                                    up.setString(1, homeLoc);
                                    up.setInt(2, pid);
                                    up.executeUpdate();
                                }
                                WebAdminCodec.appendLog(actor, "players", "Kéo kẹt Offline " + pname + " (#" + pid + ") -> " + villageName);
                                return ok("Đã kéo kẹt nhân vật " + pname + " về " + villageName + " (Map " + homeMapId + ")! Bạn có thể vào lại game ngay.");
                            }

                            default:
                                return err(422, "Thao tác điều khiển không hợp lệ: " + op);
                        }
                    }

                    case "server_scan_item": {
                        int itemId = WebAdminCodec.getInt(in, "item_id", -1);
                        if (itemId < 0) return err(422, "Vui lòng nhập ID vật phẩm cần quét.");
                        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
                        int perPage = Math.max(1, Math.min(200, WebAdminCodec.getInt(in, "per_page", 100)));

                        JsonObject itemInfo = new JsonObject();
                        itemInfo.addProperty("id", itemId);
                        itemInfo.addProperty("NAME", "Item #" + itemId);
                        itemInfo.addProperty("icon_id", -1);
                        try (PreparedStatement ps = con.prepareStatement("SELECT id, NAME, icon_id FROM item_template WHERE id = ? LIMIT 1")) {
                            ps.setInt(1, itemId);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    itemInfo.addProperty("id", rs.getInt("id"));
                                    itemInfo.addProperty("NAME", rs.getString("NAME"));
                                    itemInfo.addProperty("icon_id", rs.getInt("icon_id"));
                                }
                            }
                        }

                        List<JsonObject> matchesList = new ArrayList<>();
                        long grandTotal = 0;
                        int lastId = 0;
                        final int batchSize = 500;
                        while (true) {
                            int fetched = 0;
                            try (PreparedStatement ps = con.prepareStatement(
                                    "SELECT p.id, p.name, p.head, p.gender, p.items_body, p.items_bag, p.items_box, a.username, a.ban "
                                            + "FROM player p LEFT JOIN account a ON a.id = p.account_id "
                                            + "WHERE p.id > ? ORDER BY p.id ASC LIMIT ?")) {
                                ps.setInt(1, lastId);
                                ps.setInt(2, batchSize);
                                try (ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) {
                                        fetched++;
                                        int pid = rs.getInt("id");
                                        if (pid > lastId) {
                                            lastId = pid;
                                        }
                                        long cBody = WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rs.getString("items_body")), itemId);
                                        long cBag = WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rs.getString("items_bag")), itemId);
                                        long cBox = WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rs.getString("items_box")), itemId);
                                        long sum = cBody + cBag + cBox;
                                        if (sum > 0) {
                                            grandTotal += sum;
                                            JsonObject m = new JsonObject();
                                            m.addProperty("player_id", pid);
                                            m.addProperty("name", rs.getString("name"));
                                            m.addProperty("username", rs.getString("username") != null ? rs.getString("username") : "");
                                            m.addProperty("head", rs.getInt("head"));
                                            m.addProperty("ban", rs.getInt("ban"));
                                            m.addProperty("in_body", cBody);
                                            m.addProperty("in_bag", cBag);
                                            m.addProperty("in_box", cBox);
                                            m.addProperty("total", sum);
                                            matchesList.add(m);
                                        }
                                    }
                                }
                            }
                            if (fetched < batchSize) {
                                break;
                            }
                        }
                        matchesList.sort(Comparator.comparingLong((JsonObject o) -> WebAdminCodec.getLong(o, "total", 0L)).reversed());
                        int totalPlayers = matchesList.size();
                        int fromIdx = Math.min((page - 1) * perPage, totalPlayers);
                        int toIdx = Math.min(fromIdx + perPage, totalPlayers);
                        JsonArray matches = new JsonArray();
                        for (int i = fromIdx; i < toIdx; i++) {
                            matches.add(matchesList.get(i));
                        }

                        JsonObject extra = new JsonObject();
                        extra.add("item", itemInfo);
                        extra.addProperty("grand_total", grandTotal);
                        extra.addProperty("players_count", totalPlayers);
                        extra.addProperty("page", page);
                        extra.addProperty("per_page", perPage);
                        extra.addProperty("total_pages", Math.max(1, (totalPlayers + perPage - 1) / perPage));
                        extra.add("matches", matches);
                        return ok("OK", extra);
                    }

                    case "server_revoke_item": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int itemId = WebAdminCodec.getInt(in, "item_id", -1);
                        boolean allServer = WebAdminCodec.getBool(in, "all_server", false);
                        JsonArray playerIdsArr = in.has("player_ids") && in.get("player_ids").isJsonArray() ? in.getAsJsonArray("player_ids") : new JsonArray();
                        int scalarPlayerId = WebAdminCodec.getInt(in, "player_id", 0);
                        if (!allServer && playerIdsArr.size() == 0 && scalarPlayerId > 0) {
                            playerIdsArr = new JsonArray();
                            playerIdsArr.add(scalarPlayerId);
                        }
                        boolean inBody = WebAdminCodec.getBool(in, "in_body", true);
                        boolean inBag = WebAdminCodec.getBool(in, "in_bag", true);
                        boolean inBox = WebAdminCodec.getBool(in, "in_box", true);

                        if (itemId < 0) return err(422, "ID vật phẩm không hợp lệ.");
                        if (!allServer && playerIdsArr.size() == 0) {
                            return err(422, "Vui lòng chọn ít nhất 1 nhân vật hoặc chọn Thu hồi toàn server.");
                        }

                        final int maxRevokeIds = 500;
                        List<Integer> targetIds = new ArrayList<>();
                        if (!allServer) {
                            if (playerIdsArr.size() > maxRevokeIds) {
                                return err(422, "Chỉ hỗ trợ thu hồi tối đa " + maxRevokeIds + " nhân vật mỗi lượt.");
                            }
                            Set<Integer> uniq = new LinkedHashSet<>();
                            for (int i = 0; i < playerIdsArr.size(); i++) {
                                int tid = WebAdminCodec.asInt(playerIdsArr.get(i), -1);
                                if (tid > 0) {
                                    uniq.add(tid);
                                }
                            }
                            if (uniq.isEmpty()) {
                                return err(422, "Danh sách player_ids không hợp lệ.");
                            }
                            targetIds.addAll(uniq);
                        }

                        int affectedPlayers = 0;
                        int skippedOnline = 0;
                        long[] revokedQty = new long[]{0L};
                        int lastId = 0;
                        final int batchSize = 500;

                        while (true) {
                            // Phase 1: Read batch into memory and close ResultSet before any write/reload
                            List<Object[]> batchRows = new ArrayList<>();
                            String querySql;
                            if (allServer) {
                                querySql = "SELECT id, items_body, items_bag, items_box FROM player WHERE id > ? ORDER BY id ASC LIMIT ?";
                            } else {
                                StringBuilder sb = new StringBuilder("SELECT id, items_body, items_bag, items_box FROM player WHERE id IN (");
                                for (int i = 0; i < targetIds.size(); i++) {
                                    if (i > 0) sb.append(',');
                                    sb.append('?');
                                }
                                sb.append(')');
                                querySql = sb.toString();
                            }
                            try (PreparedStatement ps = con.prepareStatement(querySql)) {
                                if (allServer) {
                                    ps.setInt(1, lastId);
                                    ps.setInt(2, batchSize);
                                } else {
                                    for (int i = 0; i < targetIds.size(); i++) {
                                        ps.setInt(i + 1, targetIds.get(i));
                                    }
                                }
                                try (ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) {
                                        int pid = rs.getInt("id");
                                        if (pid > lastId) {
                                            lastId = pid;
                                        }
                                        batchRows.add(new Object[]{
                                                pid,
                                                rs.getString("items_body"),
                                                rs.getString("items_bag"),
                                                rs.getString("items_box")
                                        });
                                    }
                                }
                            }

                            // Phase 2: Flush online holders, reload cleanly (no outer ResultSet open), collect updates
                            List<Object[]> pendingUpdates = new ArrayList<>();
                            for (Object[] row : batchRows) {
                                int pid = (Integer) row[0];
                                String rawBody = (String) row[1];
                                String rawBag = (String) row[2];
                                String rawBox = (String) row[3];

                                Player onl = findOnlinePlayer(pid);
                                if (onl != null) {
                                    boolean hasLive = (inBody && WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rawBody), itemId) > 0)
                                            || (inBag && WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rawBag), itemId) > 0)
                                            || (inBox && WebAdminCodec.countItemInSlots(WebAdminCodec.decodeItems(rawBox), itemId) > 0);
                                    if (!hasLive && onl.inventory != null) {
                                        synchronized (onl.inventory) {
                                            hasLive = (inBody && onl.inventory.itemsBody != null && onl.inventory.itemsBody.stream().anyMatch(it -> it != null && it.isNotNullItem() && it.template != null && it.template.id == itemId))
                                                    || (inBag && onl.inventory.itemsBag != null && onl.inventory.itemsBag.stream().anyMatch(it -> it != null && it.isNotNullItem() && it.template != null && it.template.id == itemId))
                                                    || (inBox && onl.inventory.itemsBox != null && onl.inventory.itemsBox.stream().anyMatch(it -> it != null && it.isNotNullItem() && it.template != null && it.template.id == itemId));
                                        }
                                    }
                                    if (hasLive) {
                                        if (!flushAndKickOnlinePlayer(pid)) {
                                            skippedOnline++;
                                            continue;
                                        }
                                        try (PreparedStatement reload = con.prepareStatement("SELECT items_body, items_bag, items_box FROM player WHERE id = ?")) {
                                            reload.setInt(1, pid);
                                            try (ResultSet r2 = reload.executeQuery()) {
                                                if (r2.next()) {
                                                    rawBody = r2.getString("items_body");
                                                    rawBag = r2.getString("items_bag");
                                                    rawBox = r2.getString("items_box");
                                                }
                                            }
                                        }
                                    }
                                }

                                String[] b1 = stripItemFromRaw(rawBody, inBody, itemId, revokedQty);
                                String[] b2 = stripItemFromRaw(rawBag, inBag, itemId, revokedQty);
                                String[] b3 = stripItemFromRaw(rawBox, inBox, itemId, revokedQty);
                                if ("1".equals(b1[0]) || "1".equals(b2[0]) || "1".equals(b3[0])) {
                                    pendingUpdates.add(new Object[]{b1[1], b2[1], b3[1], pid});
                                }
                            }

                            // Phase 3: Apply collected updates with no ResultSet open on this Connection
                            if (!pendingUpdates.isEmpty()) {
                                try (PreparedStatement upSt = con.prepareStatement("UPDATE player SET items_body = ?, items_bag = ?, items_box = ? WHERE id = ?")) {
                                    for (Object[] upd : pendingUpdates) {
                                        upSt.setString(1, (String) upd[0]);
                                        upSt.setString(2, (String) upd[1]);
                                        upSt.setString(3, (String) upd[2]);
                                        upSt.setInt(4, (Integer) upd[3]);
                                        upSt.executeUpdate();
                                        affectedPlayers++;
                                    }
                                }
                            }

                            if (!allServer || batchRows.size() < batchSize) {
                                break;
                            }
                        }

                        String msg = "Đã thu hồi tổng cộng " + revokedQty[0] + " vật phẩm #" + itemId + " từ " + affectedPlayers + " nhân vật."
                                + (skippedOnline > 0 ? " (Bỏ qua " + skippedOnline + " nhân vật online chưa hoàn tất ngắt kết nối)." : "");
                        WebAdminCodec.appendLog(actor, "players", msg);
                        JsonObject extra = new JsonObject();
                        extra.addProperty("affected_players", affectedPlayers);
                        extra.addProperty("skipped_online", skippedOnline);
                        extra.addProperty("revoked_quantity", revokedQty[0]);
                        return ok(msg, extra);
                    }

                    // =========================================================
                    // 4. CỬA HÀNG (SHOP)
                    // =========================================================
                    case "shops_tree": {
                        JsonArray shops = queryArray(con,
                                "SELECT s.id, s.npc_id, s.tag_name, s.type_shop, n.NAME AS npc_name, n.avatar AS npc_avatar, n.head AS npc_head "
                                        + "FROM shop s LEFT JOIN npc_template n ON n.id = s.npc_id ORDER BY s.id ASC");
                        JsonArray tabs = queryArray(con,
                                "SELECT t.id, t.shop_id, t.NAME, (SELECT COUNT(*) FROM item_shop i WHERE i.tab_id = t.id) AS item_count "
                                        + "FROM tab_shop t ORDER BY t.shop_id ASC, t.id ASC");

                        Map<Integer, JsonArray> tabsByShop = new HashMap<>();
                        for (int i = 0; i < tabs.size(); i++) {
                            JsonObject t = tabs.get(i).getAsJsonObject();
                            int sid = WebAdminCodec.getInt(t, "shop_id", 0);
                            tabsByShop.computeIfAbsent(sid, k -> new JsonArray()).add(t);
                        }
                        for (int i = 0; i < shops.size(); i++) {
                            JsonObject s = shops.get(i).getAsJsonObject();
                            int sid = WebAdminCodec.getInt(s, "id", 0);
                            String npcName = WebAdminCodec.getStr(s, "npc_name", "NPC #" + WebAdminCodec.getInt(s, "npc_id", 0));
                            s.addProperty("NAME", npcName.replace("<>", " - "));
                            s.add("tabs", tabsByShop.getOrDefault(sid, new JsonArray()));
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("shops", shops);
                        extra.add("tabs", tabs);
                        return ok("OK", extra);
                    }

                    case "shop_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        int npcId = WebAdminCodec.getInt(in, "npc_id", 0);
                        String tagName = WebAdminCodec.getStr(in, "tag_name", "").trim();
                        int typeShop = WebAdminCodec.getInt(in, "type_shop", 0);
                        if (tagName.isEmpty()) return err(422, "Tag Name không được để trống.");
                        if (id > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE shop SET npc_id=?, tag_name=?, type_shop=? WHERE id=?")) {
                                ps.setInt(1, npcId);
                                ps.setString(2, tagName);
                                ps.setInt(3, typeShop);
                                ps.setInt(4, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "shops", "Cập nhật Shop #" + id + " (" + tagName + ")");
                        } else {
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO shop (npc_id, tag_name, type_shop) VALUES (?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                                ps.setInt(1, npcId);
                                ps.setString(2, tagName);
                                ps.setInt(3, typeShop);
                                ps.executeUpdate();
                                try (ResultSet gk = ps.getGeneratedKeys()) {
                                    if (gk.next()) id = gk.getInt(1);
                                }
                            }
                            WebAdminCodec.appendLog(actor, "shops", "Tạo Shop mới #" + id + " (" + tagName + ")");
                        }
                        reloadShopRuntimeSafe();
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu thông tin Cửa hàng (& cập nhật Runtime).", extra);
                    }

                    case "shop_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID Shop không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM tab_shop WHERE shop_id = ?")) {
                            ps.setInt(1, id);
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next()) {
                                    int tid = rs.getInt(1);
                                    try (PreparedStatement d1 = con.prepareStatement("DELETE FROM item_shop_option WHERE item_shop_id IN (SELECT id FROM item_shop WHERE tab_id = ?)");
                                         PreparedStatement d2 = con.prepareStatement("DELETE FROM item_shop WHERE tab_id = ?")) {
                                        d1.setInt(1, tid);
                                        d1.executeUpdate();
                                        d2.setInt(1, tid);
                                        d2.executeUpdate();
                                    }
                                }
                            }
                        }
                        try (PreparedStatement d3 = con.prepareStatement("DELETE FROM tab_shop WHERE shop_id = ?");
                             PreparedStatement d4 = con.prepareStatement("DELETE FROM shop WHERE id = ?")) {
                            d3.setInt(1, id);
                            d3.executeUpdate();
                            d4.setInt(1, id);
                            d4.executeUpdate();
                        }
                        reloadShopRuntimeSafe();
                        WebAdminCodec.appendLog(actor, "shops", "Xóa Shop #" + id + " và các tab liên quan");
                        return ok("Đã xóa Shop #" + id + ".");
                    }

                    case "tab_shop_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        int shopId = WebAdminCodec.getInt(in, "shop_id", 0);
                        String name = WebAdminCodec.getStr(in, "NAME", "").trim();
                        if (shopId <= 0 || name.isEmpty()) return err(422, "Vui lòng chọn Shop và nhập tên Tab.");
                        if (id > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE tab_shop SET shop_id=?, NAME=? WHERE id=?")) {
                                ps.setInt(1, shopId);
                                ps.setString(2, name);
                                ps.setInt(3, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "shops", "Cập nhật Tab Shop #" + id + " (" + name + ")");
                        } else {
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO tab_shop (shop_id, NAME) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                                ps.setInt(1, shopId);
                                ps.setString(2, name);
                                ps.executeUpdate();
                                try (ResultSet gk = ps.getGeneratedKeys()) {
                                    if (gk.next()) id = gk.getInt(1);
                                }
                            }
                            WebAdminCodec.appendLog(actor, "shops", "Tạo Tab Shop #" + id + " (" + name + ")");
                        }
                        reloadShopRuntimeSafe();
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu Tab cửa hàng (& cập nhật Runtime).", extra);
                    }

                    case "tab_shop_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID Tab không hợp lệ.");
                        try (PreparedStatement d1 = con.prepareStatement("DELETE FROM item_shop_option WHERE item_shop_id IN (SELECT id FROM item_shop WHERE tab_id = ?)");
                             PreparedStatement d2 = con.prepareStatement("DELETE FROM item_shop WHERE tab_id = ?");
                             PreparedStatement d3 = con.prepareStatement("DELETE FROM tab_shop WHERE id = ?")) {
                            d1.setInt(1, id);
                            d1.executeUpdate();
                            d2.setInt(1, id);
                            d2.executeUpdate();
                            d3.setInt(1, id);
                            d3.executeUpdate();
                        }
                        reloadShopRuntimeSafe();
                        WebAdminCodec.appendLog(actor, "shops", "Xóa Tab Shop #" + id);
                        return ok("Đã xóa Tab #" + id + ".");
                    }

                    case "item_shop_list": {
                        int tabId = WebAdminCodec.getInt(in, "tab_id", 0);
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (tabId > 0) {
                            where.add("i.tab_id = ?");
                            params.add(tabId);
                        }
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                where.add("(i.temp_id = ? OR it.NAME LIKE ?)");
                                params.add(Integer.parseInt(q));
                                params.add("%" + q + "%");
                            } else {
                                where.add("it.NAME LIKE ?");
                                params.add("%" + q + "%");
                            }
                        }
                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        String sql = "SELECT i.id, i.tab_id, i.temp_id, i.is_new, i.is_sell, i.type_sell, i.cost, i.icon_spec, "
                                + "it.NAME AS item_name, it.icon_id, it.TYPE AS item_type, t.NAME AS tab_name, s.tag_name AS shop_tag "
                                + "FROM item_shop i LEFT JOIN item_template it ON it.id = i.temp_id "
                                + "LEFT JOIN tab_shop t ON t.id = i.tab_id LEFT JOIN shop s ON s.id = t.shop_id "
                                + sqlWhere + " ORDER BY i.id ASC LIMIT 250";

                        JsonArray rows = queryArray(con, sql, params.toArray());
                        if (rows.size() > 0) {
                            Map<Integer, String> optMap = loadOptionMap(con);
                            StringBuilder sb = new StringBuilder("SELECT item_shop_id, option_id AS id, param FROM item_shop_option WHERE item_shop_id IN (");
                            for (int i = 0; i < rows.size(); i++) {
                                if (i > 0) sb.append(',');
                                sb.append('?');
                            }
                            sb.append(')');
                            Map<Integer, JsonArray> byItem = new HashMap<>();
                            try (PreparedStatement ps = con.prepareStatement(sb.toString())) {
                                for (int i = 0; i < rows.size(); i++) {
                                    ps.setInt(i + 1, WebAdminCodec.getInt(rows.get(i).getAsJsonObject(), "id", 0));
                                }
                                try (ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) {
                                        JsonObject o = new JsonObject();
                                        o.addProperty("id", rs.getInt("id"));
                                        o.addProperty("param", rs.getInt("param"));
                                        byItem.computeIfAbsent(rs.getInt("item_shop_id"), k -> new JsonArray()).add(o);
                                    }
                                }
                            }
                            for (int i = 0; i < rows.size(); i++) {
                                JsonObject r = rows.get(i).getAsJsonObject();
                                int iid = WebAdminCodec.getInt(r, "id", 0);
                                r.add("options", enrichOptions(optMap, byItem.getOrDefault(iid, new JsonArray())));
                            }
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("items", rows);
                        return ok("OK", extra);
                    }

                    case "item_shop_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        int tabId = WebAdminCodec.getInt(in, "tab_id", 0);
                        int tempId = WebAdminCodec.getInt(in, "temp_id", -1);
                        int isNew = WebAdminCodec.getBool(in, "is_new", true) ? 1 : 0;
                        int isSell = WebAdminCodec.getBool(in, "is_sell", true) ? 1 : 0;
                        int typeSell = WebAdminCodec.getInt(in, "type_sell", 0);
                        int cost = Math.max(0, WebAdminCodec.getInt(in, "cost", 0));
                        int iconSpec = WebAdminCodec.getInt(in, "icon_spec", 0);
                        JsonArray rawOptions = in.has("options") && in.get("options").isJsonArray() ? in.getAsJsonArray("options") : new JsonArray();
                        JsonArray options = sanitizeItemOptions(rawOptions);
                        if (options.size() == 0) {
                            player_badges.BagesTemplate badgeTpl = player_badges.BagesTemplate.fineBadgesbyIdItem(tempId);
                            if (badgeTpl != null && badgeTpl.options != null && !badgeTpl.options.isEmpty()) {
                                boolean hasLock30 = false;
                                for (ItemOption bo : badgeTpl.options) {
                                    if (bo != null && bo.optionTemplate != null) {
                                        JsonObject oObj = new JsonObject();
                                        oObj.addProperty("id", bo.optionTemplate.id);
                                        oObj.addProperty("param", bo.param);
                                        options.add(oObj);
                                        if (bo.optionTemplate.id == 30) {
                                            hasLock30 = true;
                                        }
                                    }
                                }
                                if (!hasLock30) {
                                    JsonObject lockObj = new JsonObject();
                                    lockObj.addProperty("id", 30);
                                    lockObj.addProperty("param", 0);
                                    options.add(lockObj);
                                }
                            }
                        }

                        if (tabId <= 0 || tempId < 0) return err(422, "Vui lòng chọn Tab cửa hàng và Vật phẩm hợp lệ.");

                        boolean oldAuto = con.getAutoCommit();
                        con.setAutoCommit(false);
                        try {
                            if (id > 0) {
                                try (PreparedStatement ps = con.prepareStatement("UPDATE item_shop SET tab_id=?, temp_id=?, is_new=?, is_sell=?, type_sell=?, cost=?, icon_spec=? WHERE id=?")) {
                                    ps.setInt(1, tabId);
                                    ps.setInt(2, tempId);
                                    ps.setInt(3, isNew);
                                    ps.setInt(4, isSell);
                                    ps.setInt(5, typeSell);
                                    ps.setInt(6, cost);
                                    ps.setInt(7, iconSpec);
                                    ps.setInt(8, id);
                                    ps.executeUpdate();
                                }
                                try (PreparedStatement del = con.prepareStatement("DELETE FROM item_shop_option WHERE item_shop_id = ?")) {
                                    del.setInt(1, id);
                                    del.executeUpdate();
                                }
                            } else {
                                try (PreparedStatement ps = con.prepareStatement(
                                        "INSERT INTO item_shop (tab_id, temp_id, is_new, is_sell, type_sell, cost, icon_spec, create_time) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())",
                                        Statement.RETURN_GENERATED_KEYS)) {
                                    ps.setInt(1, tabId);
                                    ps.setInt(2, tempId);
                                    ps.setInt(3, isNew);
                                    ps.setInt(4, isSell);
                                    ps.setInt(5, typeSell);
                                    ps.setInt(6, cost);
                                    ps.setInt(7, iconSpec);
                                    ps.executeUpdate();
                                    try (ResultSet gk = ps.getGeneratedKeys()) {
                                        if (gk.next()) id = gk.getInt(1);
                                    }
                                }
                            }
                            try (PreparedStatement insOpt = con.prepareStatement("INSERT INTO item_shop_option (item_shop_id, option_id, param) VALUES (?, ?, ?)")) {
                                for (int i = 0; i < options.size(); i++) {
                                    JsonElement oe = options.get(i);
                                    if (oe == null || !oe.isJsonObject()) continue;
                                    int oid = WebAdminCodec.getInt(oe.getAsJsonObject(), "id", -1);
                                    int prm = WebAdminCodec.getInt(oe.getAsJsonObject(), "param", 0);
                                    if (oid >= 0) {
                                        insOpt.setInt(1, id);
                                        insOpt.setInt(2, oid);
                                        insOpt.setInt(3, prm);
                                        insOpt.executeUpdate();
                                    }
                                }
                            }
                            con.commit();
                        } catch (Exception txEx) {
                            con.rollback();
                            throw txEx;
                        } finally {
                            con.setAutoCommit(oldAuto);
                        }
                        reloadShopRuntimeSafe();
                        WebAdminCodec.appendLog(actor, "shops", "Lưu vật phẩm cửa hàng #" + id + " (Item #" + tempId + ", Tab #" + tabId + ")");
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu vật phẩm bày bán trong Shop (& cập nhật Runtime).", extra);
                    }

                    case "item_shop_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement d1 = con.prepareStatement("DELETE FROM item_shop_option WHERE item_shop_id = ?");
                             PreparedStatement d2 = con.prepareStatement("DELETE FROM item_shop WHERE id = ?")) {
                            d1.setInt(1, id);
                            d1.executeUpdate();
                            d2.setInt(1, id);
                            d2.executeUpdate();
                        }
                        reloadShopRuntimeSafe();
                        WebAdminCodec.appendLog(actor, "shops", "Xóa vật phẩm cửa hàng #" + id);
                        return ok("Đã xóa vật phẩm bán #" + id + ".");
                    }

                    // =========================================================
                    // 5. QUẢN LÝ GIFTCODE
                    // =========================================================
                    case "giftcodes_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        JsonArray rows = !q.isEmpty()
                                ? queryArray(con, "SELECT id, code, count_left, detail, datecreate, expired FROM giftcode WHERE code LIKE ? OR id = ? ORDER BY id DESC LIMIT 200",
                                "%" + q + "%", isDigits(q) ? Integer.parseInt(q) : -1)
                                : queryArray(con, "SELECT id, code, count_left, detail, datecreate, expired FROM giftcode ORDER BY id DESC LIMIT 200");

                        Set<Integer> allItemIds = new LinkedHashSet<>();
                        List<JsonArray> parsedByRow = new ArrayList<>();
                        for (int i = 0; i < rows.size(); i++) {
                            JsonObject r = rows.get(i).getAsJsonObject();
                            JsonArray arr = WebAdminCodec.parseArray(WebAdminCodec.getStr(r, "detail", "[]"));
                            JsonArray items = new JsonArray();
                            for (int j = 0; j < arr.size(); j++) {
                                if (!arr.get(j).isJsonObject()) continue;
                                JsonObject it = arr.get(j).getAsJsonObject();
                                int iid = it.has("id") ? WebAdminCodec.getInt(it, "id", -1) : WebAdminCodec.getInt(it, "temp_id", -1);
                                if (iid < 0) continue;
                                allItemIds.add(iid);
                                JsonObject rowIt = new JsonObject();
                                rowIt.addProperty("id", iid);
                                rowIt.addProperty("quantity", Math.max(1, WebAdminCodec.getInt(it, "quantity", 1)));
                                rowIt.add("options", it.has("options") && it.get("options").isJsonArray() ? it.getAsJsonArray("options") : new JsonArray());
                                items.add(rowIt);
                            }
                            parsedByRow.add(items);
                        }
                        Map<Integer, JsonObject> itemMap = loadItemInfoBulk(con, allItemIds);
                        Map<Integer, String> optMap = loadOptionMap(con);
                        for (int i = 0; i < rows.size(); i++) {
                            JsonObject r = rows.get(i).getAsJsonObject();
                            JsonArray items = parsedByRow.get(i);
                            for (int j = 0; j < items.size(); j++) {
                                JsonObject it = items.get(j).getAsJsonObject();
                                int iid = WebAdminCodec.getInt(it, "id", -1);
                                JsonObject meta = itemMap.get(iid);
                                it.addProperty("name", meta != null ? WebAdminCodec.getStr(meta, "name", "Item #" + iid) : "Item #" + iid);
                                it.addProperty("icon_id", meta != null ? WebAdminCodec.getInt(meta, "icon_id", -1) : -1);
                                it.add("options", enrichOptions(optMap, it.getAsJsonArray("options")));
                            }
                            r.add("items", items);
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        return ok("OK", extra);
                    }

                    case "giftcode_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        String code = WebAdminCodec.getStr(in, "code", "").trim();
                        int countLeft = Math.max(0, WebAdminCodec.getInt(in, "count_left", 100));
                        String expired = WebAdminCodec.getStr(in, "expired", "2037-12-31 23:59:59").trim().replace('T', ' ');
                        if (code.isEmpty()) return err(422, "Mã Giftcode không được để trống.");
                        if (expired.isEmpty()) expired = "2037-12-31 23:59:59";
                        if (expired.length() == 16) expired += ":00";

                        JsonArray itemsIn = in.has("items") && in.get("items").isJsonArray() ? in.getAsJsonArray("items") : new JsonArray();
                        JsonArray detailArr = new JsonArray();
                        for (int i = 0; i < itemsIn.size(); i++) {
                            if (!itemsIn.get(i).isJsonObject()) continue;
                            JsonObject it = itemsIn.get(i).getAsJsonObject();
                            int iid = WebAdminCodec.getInt(it, "id", -1);
                            int qty = Math.max(1, WebAdminCodec.getInt(it, "quantity", 1));
                            if (iid < 0) continue;
                            JsonArray opts = new JsonArray();
                            if (it.has("options") && it.get("options").isJsonArray()) {
                                JsonArray oArr = it.getAsJsonArray("options");
                                for (int j = 0; j < oArr.size(); j++) {
                                    if (!oArr.get(j).isJsonObject()) continue;
                                    JsonObject o = oArr.get(j).getAsJsonObject();
                                    JsonObject pair = new JsonObject();
                                    pair.addProperty("id", WebAdminCodec.getInt(o, "id", 0));
                                    pair.addProperty("param", WebAdminCodec.getInt(o, "param", 0));
                                    opts.add(pair);
                                }
                            }
                            if (opts.size() == 0) {
                                JsonObject kgd = new JsonObject();
                                kgd.addProperty("id", 30);
                                kgd.addProperty("param", 0);
                                opts.add(kgd);
                            }
                            JsonObject row = new JsonObject();
                            row.addProperty("id", iid);
                            row.addProperty("quantity", qty);
                            row.add("options", opts);
                            detailArr.add(row);
                        }
                        String detailJson = WebAdminCodec.GSON.toJson(detailArr);

                        if (id > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE giftcode SET code=?, count_left=?, detail=?, expired=? WHERE id=?")) {
                                ps.setString(1, code);
                                ps.setInt(2, countLeft);
                                ps.setString(3, detailJson);
                                ps.setString(4, expired);
                                ps.setInt(5, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "giftcodes", "Cập nhật Giftcode #" + id + " (" + code + ")");
                        } else {
                            if (queryScalarLong(con, "SELECT COUNT(*) FROM giftcode WHERE code = ?", code) > 0) {
                                return err(422, "Mã Giftcode '" + code + "' đã tồn tại.");
                            }
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO giftcode (code, count_left, detail, datecreate, expired) VALUES (?, ?, ?, NOW(), ?)", Statement.RETURN_GENERATED_KEYS)) {
                                ps.setString(1, code);
                                ps.setInt(2, countLeft);
                                ps.setString(3, detailJson);
                                ps.setString(4, expired);
                                ps.executeUpdate();
                                try (ResultSet gk = ps.getGeneratedKeys()) {
                                    if (gk.next()) id = gk.getInt(1);
                                }
                            }
                            WebAdminCodec.appendLog(actor, "giftcodes", "Tạo Giftcode mới #" + id + " (" + code + ")");
                        }
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu Giftcode '" + code + "' (& đồng bộ bộ nhớ Server).", extra);
                    }

                    case "giftcode_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM giftcode WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "giftcodes", "Xóa Giftcode #" + id);
                        return ok("Đã xóa Giftcode #" + id + ".");
                    }

                    // =========================================================
                    // 6. DANH HIỆU (BADGES)
                    // =========================================================
                    case "badges_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        JsonArray rows;
                        if (!q.isEmpty()) {
                            int num = isDigits(q) ? Integer.parseInt(q) : -999;
                            rows = queryArray(con,
                                    "SELECT b.id, b.idEffect, b.idItem, b.NAME, b.Options, it.NAME AS item_name, it.icon_id "
                                            + "FROM data_badges b LEFT JOIN item_template it ON it.id = b.idItem "
                                            + "WHERE b.NAME LIKE ? OR b.id = ? OR b.idEffect = ? ORDER BY b.id ASC",
                                    "%" + q + "%", num, num);
                        } else {
                            rows = queryArray(con,
                                    "SELECT b.id, b.idEffect, b.idItem, b.NAME, b.Options, it.NAME AS item_name, it.icon_id "
                                            + "FROM data_badges b LEFT JOIN item_template it ON it.id = b.idItem ORDER BY b.id ASC");
                        }
                        Map<Integer, String> optMap = loadOptionMap(con);
                        for (int i = 0; i < rows.size(); i++) {
                            JsonObject r = rows.get(i).getAsJsonObject();
                            r.add("options_parsed", enrichOptions(optMap, WebAdminCodec.parseArray(WebAdminCodec.getStr(r, "Options", "[]"))));
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        return ok("OK", extra);
                    }

                    case "badge_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        String name = WebAdminCodec.getStr(in, "NAME", "").trim();
                        int idEffect = WebAdminCodec.getInt(in, "idEffect", 0);
                        int idItem = WebAdminCodec.getInt(in, "idItem", -1);
                        if (name.isEmpty()) return err(422, "Tên danh hiệu không được để trống.");

                        JsonArray optsIn = in.has("options") && in.get("options").isJsonArray() ? in.getAsJsonArray("options") : new JsonArray();
                        JsonArray cleanOpts = new JsonArray();
                        for (int i = 0; i < optsIn.size(); i++) {
                            if (!optsIn.get(i).isJsonObject()) continue;
                            JsonObject o = optsIn.get(i).getAsJsonObject();
                            JsonObject pair = new JsonObject();
                            pair.addProperty("id", WebAdminCodec.getInt(o, "id", 0));
                            pair.addProperty("param", WebAdminCodec.getInt(o, "param", 0));
                            cleanOpts.add(pair);
                        }
                        String optJson = WebAdminCodec.GSON.toJson(cleanOpts);

                        if (id > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE data_badges SET idEffect=?, idItem=?, NAME=?, Options=? WHERE id=?")) {
                                ps.setInt(1, idEffect);
                                ps.setInt(2, idItem);
                                ps.setString(3, name);
                                ps.setString(4, optJson);
                                ps.setInt(5, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "badges", "Cập nhật Danh hiệu #" + id + " (" + name + ")");
                        } else {
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO data_badges (idEffect, idItem, NAME, Options) VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                                ps.setInt(1, idEffect);
                                ps.setInt(2, idItem);
                                ps.setString(3, name);
                                ps.setString(4, optJson);
                                ps.executeUpdate();
                                try (ResultSet gk = ps.getGeneratedKeys()) {
                                    if (gk.next()) id = gk.getInt(1);
                                }
                            }
                            WebAdminCodec.appendLog(actor, "badges", "Thêm Danh hiệu mới #" + id + " (" + name + ")");
                        }
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu danh hiệu '" + name + "'.", extra);
                    }

                    case "badge_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", 0);
                        if (id <= 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM data_badges WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "badges", "Xóa Danh hiệu #" + id);
                        return ok("Đã xóa danh hiệu #" + id + ".");
                    }

                    // =========================================================
                    // 8. DỮ LIỆU BẢN ĐỒ (MAP_TEMPLATE)
                    // =========================================================
                    case "maps_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        String planetStr = WebAdminCodec.getStr(in, "planet_id", "").trim();
                        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
                        int perPage = Math.max(10, Math.min(100, WebAdminCodec.getInt(in, "per_page", 30)));
                        int offset = (page - 1) * perPage;

                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                where.add("(id = ? OR NAME LIKE ?)");
                                params.add(Integer.parseInt(q));
                                params.add("%" + q + "%");
                            } else {
                                where.add("NAME LIKE ?");
                                params.add("%" + q + "%");
                            }
                        }
                        if (!planetStr.isEmpty() && isIntString(planetStr)) {
                            where.add("planet_id = ?");
                            params.add(Integer.parseInt(planetStr));
                        }
                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        long total = queryScalarLong(con, "SELECT COUNT(*) FROM map_template " + sqlWhere, params.toArray());

                        String sql = "SELECT id, NAME, zones, max_player, type, planet_id, bg_type, tile_id, bg_id, is_map_double, waypoints, mobs, npcs "
                                + "FROM map_template " + sqlWhere + " ORDER BY id ASC LIMIT " + perPage + " OFFSET " + offset;

                        JsonArray rows = new JsonArray();
                        try (PreparedStatement ps = con.prepareStatement(sql)) {
                            for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
                            try (ResultSet rs = ps.executeQuery()) {
                                while (rs.next()) {
                                    JsonObject r = new JsonObject();
                                    int rowMapId = rs.getInt("id");
                                    r.addProperty("id", rowMapId);
                                    r.addProperty("NAME", rs.getString("NAME"));
                                    r.addProperty("zones", rs.getInt("zones"));
                                    r.addProperty("max_player", rs.getInt("max_player"));
                                    r.addProperty("type", rs.getInt("type"));
                                    r.addProperty("planet_id", rs.getInt("planet_id"));
                                    r.addProperty("bg_type", rs.getInt("bg_type"));
                                    r.addProperty("tile_id", rs.getInt("tile_id"));
                                    r.addProperty("bg_id", rs.getInt("bg_id"));
                                    r.addProperty("is_map_double", rs.getInt("is_map_double"));
                                    r.addProperty("mob_count", WebAdminMapRenderer.parseMobs(rs.getString("mobs")).size());
                                    r.addProperty("npc_count", WebAdminMapRenderer.parseNpcs(rs.getString("npcs")).size());
                                    WebAdminMapRenderer.enrichQuickMapSummary(r, rowMapId, rs.getString("waypoints"));
                                    rows.add(r);
                                }
                            }
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        extra.addProperty("total", total);
                        extra.addProperty("page", page);
                        extra.addProperty("per_page", perPage);
                        return ok("OK", extra);
                    }

                    case "map_get": {
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        JsonArray found = queryArray(con, "SELECT * FROM map_template WHERE id = ? LIMIT 1", id);
                        if (found.size() == 0) return err(404, "Không tìm thấy bản đồ.");
                        JsonObject r = found.get(0).getAsJsonObject();

                        r.add("mobs_parsed", WebAdminMapRenderer.parseMobs(WebAdminCodec.getStr(r, "mobs", "[]")));
                        r.add("npcs_parsed", WebAdminMapRenderer.parseNpcs(WebAdminCodec.getStr(r, "npcs", "[]")));
                        r.add("waypoints_parsed", WebAdminMapRenderer.parseWaypoints(WebAdminCodec.getStr(r, "waypoints", "[]")));
                        WebAdminMapRenderer.enrichQuickMapSummary(r, id, WebAdminCodec.getStr(r, "waypoints", "[]"));
                        JsonObject extra = new JsonObject();
                        extra.add("map", r);
                        return ok("OK", extra);
                    }

                    case "map_render_data": {
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID bản đồ không hợp lệ.");
                        Integer tileOv = in.has("tile_id") && !WebAdminCodec.getStr(in, "tile_id", "").trim().isEmpty()
                                ? Math.max(1, WebAdminCodec.getInt(in, "tile_id", 1)) : null;
                        Integer bgOv = in.has("bg_id") && !WebAdminCodec.getStr(in, "bg_id", "").trim().isEmpty()
                                ? WebAdminCodec.getInt(in, "bg_id", 0) : null;
                        Integer bgTypeOv = in.has("bg_type") && !WebAdminCodec.getStr(in, "bg_type", "").trim().isEmpty()
                                ? WebAdminCodec.getInt(in, "bg_type", 0) : null;
                        JsonObject bundle = WebAdminMapRenderer.buildMapRenderBundle(con, id, tileOv, bgOv, bgTypeOv);
                        if (bundle == null) return err(404, "Không tìm thấy bản đồ #" + id + ".");
                        return ok("OK", bundle);
                    }

                    case "map_save_bg_items": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID bản đồ không hợp lệ.");
                        JsonArray items = (in.has("bg_items") && in.get("bg_items").isJsonArray())
                                ? in.getAsJsonArray("bg_items") : new JsonArray();
                        int savedCount = WebAdminMapRenderer.saveMapBgItems(id, items);
                        WebAdminCodec.appendLog(actor, "maps", "Lưu " + savedCount + " Item BG cho Map #" + id + " (data/map/item_bg_map_data/" + id + ")");
                        JsonObject extra = new JsonObject();
                        extra.addProperty("saved_count", savedCount);
                        extra.addProperty("preview_ver", WebAdminMapRenderer.getPreviewEpoch());
                        return ok("Đã lưu " + savedCount + " vật thể nền (Item BG) vào data/map/item_bg_map_data/" + id + "!", extra);
                    }

                    case "map_save_eff_map": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID bản đồ không hợp lệ.");
                        JsonArray entries = (in.has("eff_map") && in.get("eff_map").isJsonArray())
                                ? in.getAsJsonArray("eff_map") : new JsonArray();
                        int savedCount = WebAdminMapRenderer.saveMapEffMap(id, entries);
                        WebAdminCodec.appendLog(actor, "maps", "Lưu " + savedCount + " hiệu ứng động cho Map #" + id + " (data/map/eff_map/" + id + ")");
                        JsonObject extra = new JsonObject();
                        extra.addProperty("saved_count", savedCount);
                        extra.addProperty("preview_ver", WebAdminMapRenderer.getPreviewEpoch());
                        return ok("Đã lưu " + savedCount + " hiệu ứng động vào data/map/eff_map/" + id + "!", extra);
                    }

                    case "map_clone_terrain": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int srcId = WebAdminCodec.getInt(in, "src_id", -1);
                        int dstId = WebAdminCodec.getInt(in, "dst_id", -1);
                        boolean copyBg = WebAdminCodec.getBool(in, "copy_bg", true);
                        boolean copyEff = WebAdminCodec.getBool(in, "copy_eff", false);
                        if (srcId < 0 || dstId < 0 || srcId == dstId) {
                            return err(422, "Map nguồn và Map đích không hợp lệ hoặc trùng nhau.");
                        }
                        JsonObject res = WebAdminMapRenderer.cloneMapFiles(srcId, dstId, copyBg, copyEff);
                        WebAdminCodec.appendLog(actor, "maps", "Clone địa hình Map #" + srcId + " -> #" + dstId);
                        res.addProperty("preview_ver", WebAdminMapRenderer.getPreviewEpoch());
                        return ok("Đã clone địa hình Map #" + srcId + " sang Map #" + dstId + "!", res);
                    }

                    case "map_asset": {
                        WebAdminMapRenderer.AssetPayload asset = WebAdminMapRenderer.resolveAsset(in);
                        if (asset == null || asset.bytes == null || asset.bytes.length == 0) {
                            return err(404, "Không tìm thấy tài nguyên bản đồ.");
                        }
                        JsonObject extra = new JsonObject();
                        extra.addProperty("content_type", asset.contentType);
                        extra.addProperty("cache_control", asset.cacheControl);
                        extra.addProperty("data_b64", java.util.Base64.getEncoder().encodeToString(asset.bytes));
                        return ok("OK", extra);
                    }

                    case "map_hot_reload": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID bản đồ không hợp lệ.");
                        utils.FileIO.clearReadCache();
                        map.Map liveMap = MapService.gI().getMapById(id);
                        if (liveMap == null) return err(404, "Map #" + id + " chưa được nạp trong RAM.");
                        try (PreparedStatement ps = con.prepareStatement("SELECT NAME, planet_id, tile_id, bg_id, bg_type, type, waypoints FROM map_template WHERE id = ? LIMIT 1")) {
                            ps.setInt(1, id);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (!rs.next()) return err(404, "Không tìm thấy Map #" + id + " trong DB.");
                                String mName = rs.getString("NAME");
                                byte pId = rs.getByte("planet_id");
                                byte tId = rs.getByte("tile_id");
                                byte bId = rs.getByte("bg_id");
                                byte bType = rs.getByte("bg_type");
                                byte mType = rs.getByte("type");
                                JsonArray wpsArr = WebAdminMapRenderer.parseWaypoints(rs.getString("waypoints"));
                                List<WayPoint> newWps = new ArrayList<>();
                                for (int i = 0; i < wpsArr.size(); i++) {
                                    JsonObject wo = wpsArr.get(i).getAsJsonObject();
                                    WayPoint wp = new WayPoint();
                                    wp.name = WebAdminCodec.getStr(wo, "name", "");
                                    wp.minX = (short) WebAdminCodec.getInt(wo, "min_x", 0);
                                    wp.minY = (short) WebAdminCodec.getInt(wo, "min_y", 0);
                                    wp.maxX = (short) WebAdminCodec.getInt(wo, "max_x", 24);
                                    wp.maxY = (short) WebAdminCodec.getInt(wo, "max_y", 24);
                                    wp.isEnter = WebAdminCodec.getBool(wo, "is_enter", false);
                                    wp.isOffline = WebAdminCodec.getBool(wo, "is_offline", false);
                                    wp.goMap = WebAdminCodec.getInt(wo, "go_map", 0);
                                    wp.goX = (short) WebAdminCodec.getInt(wo, "go_x", 100);
                                    wp.goY = (short) WebAdminCodec.getInt(wo, "go_y", 240);
                                    newWps.add(wp);
                                }
                                liveMap.mapName = mName;
                                liveMap.planetId = pId;
                                liveMap.tileId = tId;
                                liveMap.bgId = bId;
                                liveMap.bgType = bType;
                                liveMap.type = mType;
                                liveMap.wayPoints = newWps;
                            }
                        }
                        WebAdminMapRenderer.invalidateAllCaches();
                        int playersInMap = 0;
                        if (liveMap.zones != null) {
                            for (Zone z : liveMap.zones) {
                                if (z != null && z.getPlayers() != null) {
                                    playersInMap += z.getPlayers().size();
                                }
                            }
                        }
                        WebAdminCodec.appendLog(actor, "maps", "Hot-Reload RAM Map #" + id + " (" + liveMap.mapName + ", online=" + playersInMap + ")");
                        JsonObject extra = new JsonObject();
                        extra.addProperty("online_players_in_map", playersInMap);
                        extra.addProperty("preview_ver", WebAdminMapRenderer.getPreviewEpoch());
                        return ok("Đã áp dụng nóng Map #" + id + " (" + liveMap.mapName + ") vào RAM! Người chơi vào lại map sẽ thấy ngay.", extra);
                    }

                    case "map_quick_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        int zones = Math.max(1, Math.min(127, WebAdminCodec.getInt(in, "zones", 1)));
                        int maxPlayer = Math.max(1, Math.min(127, WebAdminCodec.getInt(in, "max_player", 15)));
                        if (id < 0) return err(422, "ID bản đồ không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("UPDATE map_template SET zones = ?, max_player = ? WHERE id = ?")) {
                            ps.setInt(1, zones);
                            ps.setInt(2, maxPlayer);
                            ps.setInt(3, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "maps", "Cập nhật nhanh Map #" + id + ": " + zones + " khu, tối đa " + maxPlayer + " người");
                        return ok("Đã cập nhật Map #" + id + " (" + zones + " khu, " + maxPlayer + " người/khu).");
                    }

                    case "map_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        if (!in.has("map") || !in.get("map").isJsonObject()) return err(422, "Dữ liệu bản đồ không hợp lệ.");
                        JsonObject m = in.getAsJsonObject("map");
                        boolean isEdit = WebAdminCodec.getBool(in, "is_edit", false);
                        int id = WebAdminCodec.getInt(m, "id", -1);
                        String name = WebAdminCodec.getStr(m, "NAME", "").trim();
                        if (id < 0 || name.isEmpty()) return err(422, "Vui lòng nhập ID và Tên bản đồ hợp lệ.");

                        int zones = Math.max(1, Math.min(127, WebAdminCodec.getInt(m, "zones", 1)));
                        int maxPlayer = Math.max(1, Math.min(127, WebAdminCodec.getInt(m, "max_player", 15)));
                        int type = WebAdminCodec.getInt(m, "type", 0);
                        int planetId = WebAdminCodec.getInt(m, "planet_id", 0);
                        int bgType = WebAdminCodec.getInt(m, "bg_type", 0);
                        int tileId = Math.max(1, WebAdminCodec.getInt(m, "tile_id", 1));
                        int bgId = WebAdminCodec.getInt(m, "bg_id", 0);
                        int isDouble = WebAdminCodec.getBool(m, "is_map_double", false) ? 1 : 0;
                        String dataStr = WebAdminCodec.getStr(m, "data", "[]").trim();
                        if (dataStr.isEmpty()) dataStr = "[]";
                        String waypointsStr = WebAdminCodec.getStr(m, "waypoints", "[]").trim();
                        if (m.has("waypoints_parsed") && m.get("waypoints_parsed").isJsonArray()) {
                            waypointsStr = WebAdminMapRenderer.serializeWaypoints(m.getAsJsonArray("waypoints_parsed"));
                        } else if (waypointsStr.isEmpty()) {
                            waypointsStr = "[]";
                        }

                        JsonArray mobStrings = new JsonArray();
                        if (m.has("mobs_parsed") && m.get("mobs_parsed").isJsonArray()) {
                            JsonArray mp = m.getAsJsonArray("mobs_parsed");
                            for (int i = 0; i < mp.size(); i++) {
                                if (!mp.get(i).isJsonObject()) continue;
                                JsonObject mob = mp.get(i).getAsJsonObject();
                                JsonArray row = new JsonArray();
                                row.add(WebAdminCodec.getInt(mob, "mob_id", 0));
                                row.add(Math.max(1, WebAdminCodec.getInt(mob, "level", 1)));
                                row.add(Math.max(1, WebAdminCodec.getInt(mob, "hp", 100)));
                                row.add(WebAdminCodec.getInt(mob, "x", 100));
                                row.add(WebAdminCodec.getInt(mob, "y", 300));
                                mobStrings.add(WebAdminCodec.GSON.toJson(row));
                            }
                        }
                        String mobsJson = WebAdminCodec.GSON.toJson(mobStrings);

                        JsonArray npcArrays = new JsonArray();
                        if (m.has("npcs_parsed") && m.get("npcs_parsed").isJsonArray()) {
                            JsonArray np = m.getAsJsonArray("npcs_parsed");
                            for (int i = 0; i < np.size(); i++) {
                                if (!np.get(i).isJsonObject()) continue;
                                JsonObject npc = np.get(i).getAsJsonObject();
                                JsonArray row = new JsonArray();
                                row.add(WebAdminCodec.getInt(npc, "npc_id", 0));
                                row.add(WebAdminCodec.getInt(npc, "x", 200));
                                row.add(WebAdminCodec.getInt(npc, "y", 300));
                                npcArrays.add(row);
                            }
                        }
                        String npcsJson = WebAdminCodec.GSON.toJson(npcArrays);

                        boolean exists = queryScalarLong(con, "SELECT COUNT(*) FROM map_template WHERE id = ?", id) > 0;
                        if (exists) {
                            if (!isEdit) return err(422, "Map ID #" + id + " đã tồn tại!");
                            try (PreparedStatement ps = con.prepareStatement(
                                    "UPDATE map_template SET NAME=?, zones=?, max_player=?, data=?, type=?, planet_id=?, bg_type=?, tile_id=?, bg_id=?, waypoints=?, mobs=?, npcs=?, is_map_double=? WHERE id=?")) {
                                ps.setString(1, name);
                                ps.setInt(2, zones);
                                ps.setInt(3, maxPlayer);
                                ps.setString(4, dataStr);
                                ps.setInt(5, type);
                                ps.setInt(6, planetId);
                                ps.setInt(7, bgType);
                                ps.setInt(8, tileId);
                                ps.setInt(9, bgId);
                                ps.setString(10, waypointsStr);
                                ps.setString(11, mobsJson);
                                ps.setString(12, npcsJson);
                                ps.setInt(13, isDouble);
                                ps.setInt(14, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "maps", "Cập nhật Map #" + id + " (" + name + ")");
                        } else {
                            try (PreparedStatement ps = con.prepareStatement(
                                    "INSERT INTO map_template (id, NAME, zones, max_player, data, type, planet_id, bg_type, tile_id, bg_id, waypoints, mobs, npcs, is_map_double) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                                ps.setInt(1, id);
                                ps.setString(2, name);
                                ps.setInt(3, zones);
                                ps.setInt(4, maxPlayer);
                                ps.setString(5, dataStr);
                                ps.setInt(6, type);
                                ps.setInt(7, planetId);
                                ps.setInt(8, bgType);
                                ps.setInt(9, tileId);
                                ps.setInt(10, bgId);
                                ps.setString(11, waypointsStr);
                                ps.setString(12, mobsJson);
                                ps.setString(13, npcsJson);
                                ps.setInt(14, isDouble);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "maps", "Thêm mới Map #" + id + " (" + name + ")");
                        }
                        WebAdminMapRenderer.invalidateMapPreview(id);
                        return ok("Đã lưu bản đồ #" + id + " (" + name + ").");
                    }

                    case "map_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM map_template WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminMapRenderer.invalidateMapPreview(id);
                        WebAdminCodec.appendLog(actor, "maps", "Xóa Map #" + id);
                        return ok("Đã xóa bản đồ #" + id + ".");
                    }

                    // =========================================================
                    // 8B. DANH SÁCH VỊ TRÍ NPC & CHỈNH NÓNG TỌA ĐỘ LIVE
                    // =========================================================
                    case "npcs_live_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim().toLowerCase();
                        String mapFilterStr = WebAdminCodec.getStr(in, "map_id", "").trim();
                        Integer mapFilter = (!mapFilterStr.isEmpty() && isIntString(mapFilterStr))
                                ? Integer.parseInt(mapFilterStr) : null;
                        boolean onlyWarnings = WebAdminCodec.getBool(in, "only_warnings", false);

                        Map<Integer, String> npcNames = new HashMap<>();
                        if (Manager.NPC_TEMPLATES != null) {
                            for (NpcTemplate nt : new ArrayList<>(Manager.NPC_TEMPLATES)) {
                                if (nt != null) {
                                    npcNames.put((int) nt.id, nt.name != null ? nt.name : ("NPC #" + nt.id));
                                }
                            }
                        }

                        JsonArray rows = new JsonArray();
                        JsonArray mapsLookup = new JsonArray();
                        int warningCount = 0;

                        if (Manager.MAPS != null) {
                            List<map.Map> mapSnap = new ArrayList<>(Manager.MAPS);
                            mapSnap.sort(Comparator.comparingInt(mm -> mm != null ? mm.mapId : Integer.MAX_VALUE));
                            for (map.Map m : mapSnap) {
                                if (m == null) continue;
                                JsonObject ml = new JsonObject();
                                ml.addProperty("id", m.mapId);
                                ml.addProperty("name", m.mapName != null ? m.mapName : ("Map #" + m.mapId));
                                ml.addProperty("pxw", m.mapWidth);
                                ml.addProperty("pxh", m.mapHeight);
                                mapsLookup.add(ml);

                                if (mapFilter != null && m.mapId != mapFilter) continue;

                                int playersInMap = 0;
                                if (m.zones != null) {
                                    for (Zone z : new ArrayList<>(m.zones)) {
                                        if (z != null && z.players != null) {
                                            playersInMap += z.players.size();
                                        }
                                    }
                                }

                                List<Npc> npcSnap = m.npcs != null ? new ArrayList<>(m.npcs) : new ArrayList<>();
                                List<WayPoint> wpSnap = m.wayPoints != null ? new ArrayList<>(m.wayPoints) : new ArrayList<>();
                                for (Npc npc : npcSnap) {
                                    if (npc == null) continue;
                                    int tempId = npc.tempId;
                                    String npcName = npcNames.getOrDefault(tempId, "NPC #" + tempId);
                                    String mapName = m.mapName != null ? m.mapName : ("Map #" + m.mapId);

                                    if (!q.isEmpty()) {
                                        boolean match = String.valueOf(tempId).equals(q)
                                                || String.valueOf(m.mapId).equals(q)
                                                || npcName.toLowerCase().contains(q)
                                                || mapName.toLowerCase().contains(q);
                                        if (!match) continue;
                                    }

                                    int groundY = npc.cy;
                                    try {
                                        groundY = m.yPhysicInTop(npc.cx, Math.max(0, npc.cy - 24));
                                    } catch (Exception ignored) {
                                    }

                                    String nearestWpName = "";
                                    int nearestWpDx = Integer.MAX_VALUE;
                                    for (WayPoint wp : wpSnap) {
                                        if (wp == null) continue;
                                        if (Math.abs(npc.cy - wp.maxY) < 120) {
                                            int dx;
                                            if (npc.cx >= wp.minX && npc.cx <= wp.maxX) {
                                                dx = 0;
                                            } else {
                                                dx = Math.min(Math.abs(npc.cx - wp.minX), Math.abs(npc.cx - wp.maxX));
                                            }
                                            if (dx < nearestWpDx) {
                                                nearestWpDx = dx;
                                                nearestWpName = wp.name != null ? wp.name : "";
                                            }
                                        }
                                    }

                                    boolean isEvent = isEventNpcId(tempId, m.mapId);
                                    boolean visibleNow = isEventNpcVisible(tempId, m.mapId);
                                    String warning = "";
                                    if (nearestWpDx < 75) {
                                        warning = "BLOCKING_WAYPOINT";
                                    } else if (groundY > 0 && Math.abs(npc.cy - groundY) >= 24) {
                                        warning = "FLOATING";
                                    }
                                    if (!warning.isEmpty()) {
                                        warningCount++;
                                    }
                                    if (onlyWarnings && warning.isEmpty()) {
                                        continue;
                                    }

                                    JsonObject row = new JsonObject();
                                    row.addProperty("map_id", m.mapId);
                                    row.addProperty("map_name", mapName);
                                    row.addProperty("pxw", m.mapWidth);
                                    row.addProperty("pxh", m.mapHeight);
                                    row.addProperty("players_in_map", playersInMap);
                                    row.addProperty("temp_id", tempId);
                                    row.addProperty("npc_name", npcName);
                                    row.addProperty("cx", npc.cx);
                                    row.addProperty("cy", npc.cy);
                                    row.addProperty("ground_y", groundY);
                                    row.addProperty("nearest_wp_name", nearestWpName);
                                    row.addProperty("nearest_wp_dx", nearestWpDx == Integer.MAX_VALUE ? -1 : nearestWpDx);
                                    row.addProperty("is_event", isEvent);
                                    row.addProperty("visible_now", visibleNow);
                                    row.addProperty("warning", warning);
                                    rows.add(row);
                                }
                            }
                        }

                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        extra.add("maps_lookup", mapsLookup);
                        extra.addProperty("total", rows.size());
                        extra.addProperty("warning_count", warningCount);
                        extra.addProperty("bridge_online", true);
                        extra.addProperty("source", "live_bridge");
                        return ok("OK", extra);
                    }

                    case "npc_move_live": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int mapId = WebAdminCodec.getInt(in, "map_id", -1);
                        int tempId = WebAdminCodec.getInt(in, "temp_id", -1);
                        int newMapId = WebAdminCodec.getInt(in, "new_map_id", mapId);
                        int cx = WebAdminCodec.getInt(in, "cx", 100);
                        int cy = WebAdminCodec.getInt(in, "cy", 300);
                        boolean snapGround = WebAdminCodec.getBool(in, "snap_ground", false);
                        boolean persistDb = WebAdminCodec.getBool(in, "persist_db", true);

                        map.Map oldMap = MapService.gI().getMapById(mapId);
                        map.Map targetMap = MapService.gI().getMapById(newMapId);
                        if (oldMap == null) return err(404, "Không tìm thấy Map nguồn #" + mapId + ".");
                        if (targetMap == null) return err(404, "Không tìm thấy Map đích #" + newMapId + ".");

                        Npc foundNpc = null;
                        if (oldMap.npcs != null) {
                            for (Npc n : new ArrayList<>(oldMap.npcs)) {
                                if (n != null && n.tempId == tempId) {
                                    foundNpc = n;
                                    break;
                                }
                            }
                        }
                        if (foundNpc == null) {
                            return err(404, "Không tìm thấy NPC #" + tempId + " trên Map #" + mapId + ".");
                        }

                        int maxX = Math.max(24, targetMap.mapWidth - 24);
                        int maxY = Math.max(24, targetMap.mapHeight - 24);
                        cx = Math.max(24, Math.min(maxX, cx));
                        cy = Math.max(24, Math.min(maxY, cy));

                        int groundY = cy;
                        try {
                            groundY = targetMap.yPhysicInTop(cx, Math.max(0, cy - 24));
                        } catch (Exception ignored) {
                        }
                        if (snapGround && groundY > 0) {
                            cy = Math.min(maxY, groundY);
                        }

                        foundNpc.cx = cx;
                        foundNpc.cy = cy;
                        if (newMapId != mapId) {
                            oldMap.npcs.remove(foundNpc);
                            foundNpc.mapId = newMapId;
                            foundNpc.map = targetMap;
                            boolean existsOnTarget = false;
                            for (Npc ex : new ArrayList<>(targetMap.npcs)) {
                                if (ex != null && ex.tempId == tempId) {
                                    ex.cx = cx;
                                    ex.cy = cy;
                                    existsOnTarget = true;
                                    break;
                                }
                            }
                            if (!existsOnTarget) {
                                targetMap.npcs.add(foundNpc);
                            }
                        }

                        int refreshed = 0;
                        Set<Integer> affectedMapIds = new LinkedHashSet<>();
                        affectedMapIds.add(mapId);
                        affectedMapIds.add(newMapId);
                        for (int mid : affectedMapIds) {
                            map.Map am = MapService.gI().getMapById(mid);
                            if (am == null || am.zones == null) continue;
                            for (Zone z : new ArrayList<>(am.zones)) {
                                if (z == null || z.players == null) continue;
                                for (Player pl : new ArrayList<>(z.players)) {
                                    if (pl != null && pl.isPl() && pl.session != null) {
                                        try {
                                            z.mapInfo(pl);
                                            refreshed++;
                                        } catch (Exception ignored) {
                                        }
                                    }
                                }
                            }
                        }

                        NpcCoordOverrideManager.saveOverride(mapId, tempId, newMapId, cx, cy);
                        boolean persistedDb = false;
                        if (persistDb) {
                            persistedDb = persistNpcCoordsToDb(con, mapId, tempId, newMapId, cx, cy);
                        }
                        WebAdminMapRenderer.invalidateMapPreview(mapId);
                        if (newMapId != mapId) {
                            WebAdminMapRenderer.invalidateMapPreview(newMapId);
                        }
                        String logMsg = "Chỉnh nóng NPC #" + tempId + ": Map #" + mapId + " -> Map #" + newMapId
                                + " (" + cx + ", " + cy + "), refresh=" + refreshed + " người chơi, db=" + persistedDb;
                        WebAdminCodec.appendLog(actor, "npcs", logMsg);

                        JsonObject extra = new JsonObject();
                        extra.addProperty("map_id", newMapId);
                        extra.addProperty("temp_id", tempId);
                        extra.addProperty("cx", cx);
                        extra.addProperty("cy", cy);
                        extra.addProperty("ground_y", groundY);
                        extra.addProperty("players_refreshed", refreshed);
                        extra.addProperty("persisted_db", persistedDb);
                        return ok("Đã dời nóng NPC #" + tempId + " đến Map #" + newMapId + " (" + cx + ", " + cy + ") — làm mới " + refreshed + " người chơi!", extra);
                    }

                    // =========================================================
                    // 9. DỮ LIỆU VẬT PHẨM (ITEM_TEMPLATE + PART + HEAD + FRAMES)
                    // =========================================================
                    case "items_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        String typeStr = WebAdminCodec.getStr(in, "type", "").trim();
                        String genderStr = WebAdminCodec.getStr(in, "gender", "").trim();
                        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
                        int perPage = Math.max(10, Math.min(100, WebAdminCodec.getInt(in, "per_page", 30)));
                        int offset = (page - 1) * perPage;

                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (!q.isEmpty()) {
                            if (isDigits(q)) {
                                int num = Integer.parseInt(q);
                                where.add("(id = ? OR icon_id = ? OR NAME LIKE ?)");
                                params.add(num);
                                params.add(num);
                                params.add("%" + q + "%");
                            } else {
                                where.add("(NAME LIKE ? OR description LIKE ?)");
                                params.add("%" + q + "%");
                                params.add("%" + q + "%");
                            }
                        }
                        if (!typeStr.isEmpty() && isIntString(typeStr)) {
                            where.add("TYPE = ?");
                            params.add(Integer.parseInt(typeStr));
                        }
                        if (!genderStr.isEmpty() && isIntString(genderStr)) {
                            where.add("gender = ?");
                            params.add(Integer.parseInt(genderStr));
                        }
                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        long total = queryScalarLong(con, "SELECT COUNT(*) FROM item_template " + sqlWhere, params.toArray());
                        long nextId = queryScalarLong(con, "SELECT COALESCE(MAX(id), 0) + 1 FROM item_template");
                        String sql = "SELECT id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, head, body, leg "
                                + "FROM item_template " + sqlWhere + " ORDER BY id DESC LIMIT " + perPage + " OFFSET " + offset;

                        JsonObject extra = new JsonObject();
                        extra.add("rows", queryArray(con, sql, params.toArray()));
                        extra.addProperty("total", total);
                        extra.addProperty("page", page);
                        extra.addProperty("per_page", perPage);
                        extra.addProperty("next_id", nextId);
                        return ok("OK", extra);
                    }

                    case "item_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        if (!in.has("item") || !in.get("item").isJsonObject()) return err(422, "Dữ liệu vật phẩm không hợp lệ.");
                        JsonObject it = in.getAsJsonObject("item");
                        boolean isEdit = WebAdminCodec.getBool(in, "is_edit", false);
                        int id = WebAdminCodec.getInt(it, "id", -1);
                        if (id < 0) {
                            id = (int) queryScalarLong(con, "SELECT COALESCE(MAX(id), 0) + 1 FROM item_template");
                        }
                        String name = WebAdminCodec.getStr(it, "NAME", "").trim();
                        if (name.isEmpty()) return err(422, "Tên vật phẩm không được để trống.");

                        int type = WebAdminCodec.getInt(it, "TYPE", 0);
                        int gender = WebAdminCodec.getInt(it, "gender", 3);
                        String desc = WebAdminCodec.getStr(it, "description", "").trim();
                        if (desc.length() > 75) desc = desc.substring(0, 75);
                        int level = WebAdminCodec.getInt(it, "level", 0);
                        int iconId = WebAdminCodec.getInt(it, "icon_id", 0);
                        int part = WebAdminCodec.getInt(it, "part", -1);
                        int upToUp = WebAdminCodec.getBool(it, "is_up_to_up", false) ? 1 : 0;
                        long powerReq = WebAdminCodec.getLong(it, "power_require", 0L);
                        int gold = WebAdminCodec.getInt(it, "gold", 0);
                        int gem = WebAdminCodec.getInt(it, "gem", 0);
                        int head = WebAdminCodec.getInt(it, "head", -1);
                        int body = WebAdminCodec.getInt(it, "body", -1);
                        int leg = WebAdminCodec.getInt(it, "leg", -1);

                        boolean exists = queryScalarLong(con, "SELECT COUNT(*) FROM item_template WHERE id = ?", id) > 0;
                        if (exists) {
                            if (!isEdit) return err(422, "Item ID #" + id + " đã tồn tại, hãy chọn ID khác.");
                            try (PreparedStatement ps = con.prepareStatement(
                                    "UPDATE item_template SET TYPE=?, gender=?, NAME=?, description=?, level=?, icon_id=?, part=?, is_up_to_up=?, power_require=?, gold=?, gem=?, head=?, body=?, leg=? WHERE id=?")) {
                                ps.setInt(1, type);
                                ps.setInt(2, gender);
                                ps.setString(3, name);
                                ps.setString(4, desc);
                                ps.setInt(5, level);
                                ps.setInt(6, iconId);
                                ps.setInt(7, part);
                                ps.setInt(8, upToUp);
                                ps.setLong(9, powerReq);
                                ps.setInt(10, gold);
                                ps.setInt(11, gem);
                                ps.setInt(12, head);
                                ps.setInt(13, body);
                                ps.setInt(14, leg);
                                ps.setInt(15, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "items", "Cập nhật Item #" + id + " (" + name + ")");
                        } else {
                            try (PreparedStatement ps = con.prepareStatement(
                                    "INSERT INTO item_template (id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, head, body, leg) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                                ps.setInt(1, id);
                                ps.setInt(2, type);
                                ps.setInt(3, gender);
                                ps.setString(4, name);
                                ps.setString(5, desc);
                                ps.setInt(6, level);
                                ps.setInt(7, iconId);
                                ps.setInt(8, part);
                                ps.setInt(9, upToUp);
                                ps.setLong(10, powerReq);
                                ps.setInt(11, gold);
                                ps.setInt(12, gem);
                                ps.setInt(13, head);
                                ps.setInt(14, body);
                                ps.setInt(15, leg);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "items", "Thêm mới Item #" + id + " (" + name + ")");
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu vật phẩm #" + id + " (" + name + ").", extra);
                    }

                    case "item_batch_create": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int startId = WebAdminCodec.getInt(in, "start_id", -1);
                        if (startId < 0) startId = (int) queryScalarLong(con, "SELECT COALESCE(MAX(id), 0) + 1 FROM item_template");
                        int count = Math.max(1, Math.min(100, WebAdminCodec.getInt(in, "count", 5)));
                        String prefix = WebAdminCodec.getStr(in, "name_prefix", "Vật phẩm mới").trim();
                        if (prefix.isEmpty()) prefix = "Vật phẩm mới";
                        int type = WebAdminCodec.getInt(in, "TYPE", 27);
                        int gender = WebAdminCodec.getInt(in, "gender", 3);
                        int startIcon = WebAdminCodec.getInt(in, "start_icon_id", 0);
                        boolean autoIncIcon = WebAdminCodec.getBool(in, "auto_inc_icon", false);
                        int upToUp = WebAdminCodec.getBool(in, "is_up_to_up", true) ? 1 : 0;

                        int created = 0;
                        boolean oldAuto = con.getAutoCommit();
                        con.setAutoCommit(false);
                        try (PreparedStatement ins = con.prepareStatement(
                                "INSERT INTO item_template (id, TYPE, gender, NAME, description, level, icon_id, part, is_up_to_up, power_require, gold, gem, head, body, leg) VALUES (?, ?, ?, ?, '', 0, ?, -1, ?, 0, 0, 0, -1, -1, -1)")) {
                            for (int i = 0; i < count; i++) {
                                int curId = startId + i;
                                if (queryScalarLong(con, "SELECT COUNT(*) FROM item_template WHERE id = ?", curId) > 0) continue;
                                int icon = autoIncIcon ? (startIcon + i) : startIcon;
                                ins.setInt(1, curId);
                                ins.setInt(2, type);
                                ins.setInt(3, gender);
                                ins.setString(4, prefix + " " + (i + 1));
                                ins.setInt(5, icon);
                                ins.setInt(6, upToUp);
                                ins.executeUpdate();
                                created++;
                            }
                            con.commit();
                        } catch (Exception txEx) {
                            con.rollback();
                            throw txEx;
                        } finally {
                            con.setAutoCommit(oldAuto);
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        WebAdminCodec.appendLog(actor, "items", "Tạo hàng loạt " + created + " vật phẩm từ ID #" + startId);
                        return ok("Đã tạo thành công " + created + " vật phẩm mới (từ ID #" + startId + ").");
                    }

                    case "item_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM item_template WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        WebAdminCodec.appendLog(actor, "items", "Xóa Item #" + id);
                        return ok("Đã xóa vật phẩm #" + id + ".");
                    }

                    case "parts_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        String typeStr = WebAdminCodec.getStr(in, "type", "").trim();
                        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
                        int perPage = 30;
                        int offset = (page - 1) * perPage;
                        List<String> where = new ArrayList<>();
                        List<Object> params = new ArrayList<>();
                        if (!q.isEmpty() && isDigits(q)) {
                            where.add("(id = ? OR DATA LIKE ?)");
                            params.add(Integer.parseInt(q));
                            params.add("%" + q + "%");
                        } else if (!q.isEmpty()) {
                            where.add("DATA LIKE ?");
                            params.add("%" + q + "%");
                        }
                        if (!typeStr.isEmpty() && isIntString(typeStr)) {
                            where.add("TYPE = ?");
                            params.add(Integer.parseInt(typeStr));
                        }
                        String sqlWhere = where.isEmpty() ? "" : "WHERE " + String.join(" AND ", where);
                        long total = queryScalarLong(con, "SELECT COUNT(*) FROM part " + sqlWhere, params.toArray());
                        long nextId = queryScalarLong(con, "SELECT COALESCE(MAX(id), 0) + 1 FROM part");
                        JsonObject extra = new JsonObject();
                        extra.add("rows", queryArray(con, "SELECT id, TYPE, DATA FROM part " + sqlWhere + " ORDER BY id DESC LIMIT " + perPage + " OFFSET " + offset, params.toArray()));
                        extra.addProperty("total", total);
                        extra.addProperty("page", page);
                        extra.addProperty("per_page", perPage);
                        extra.addProperty("next_id", nextId);
                        return ok("OK", extra);
                    }

                    case "part_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        int type = WebAdminCodec.getInt(in, "TYPE", 0);
                        String dataStr = WebAdminCodec.getStr(in, "DATA", "[]").trim();
                        boolean isEdit = WebAdminCodec.getBool(in, "is_edit", false);
                        if (id < 0 || WebAdminCodec.parseAny(dataStr) == null) {
                            return err(422, "ID hoặc chuỗi JSON DATA không hợp lệ.");
                        }
                        boolean exists = queryScalarLong(con, "SELECT COUNT(*) FROM part WHERE id = ?", id) > 0;
                        if (exists) {
                            if (!isEdit) return err(422, "Part ID #" + id + " đã tồn tại.");
                            try (PreparedStatement ps = con.prepareStatement("UPDATE part SET TYPE=?, DATA=? WHERE id=? LIMIT 1")) {
                                ps.setInt(1, type);
                                ps.setString(2, dataStr);
                                ps.setInt(3, id);
                                ps.executeUpdate();
                            }
                        } else {
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO part (id, TYPE, DATA) VALUES (?, ?, ?)")) {
                                ps.setInt(1, id);
                                ps.setInt(2, type);
                                ps.setString(3, dataStr);
                                ps.executeUpdate();
                            }
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        WebAdminCodec.appendLog(actor, "items", "Lưu Part #" + id + " (Type " + type + ")");
                        return ok("Đã lưu Part #" + id + ".");
                    }

                    case "part_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM part WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        WebAdminCodec.appendLog(actor, "items", "Xóa Part #" + id);
                        return ok("Đã xóa Part #" + id + ".");
                    }

                    case "heads_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        JsonArray rows = (!q.isEmpty() && isDigits(q))
                                ? queryArray(con, "SELECT head_id, avatar_id FROM head_avatar WHERE head_id = ? OR avatar_id = ? ORDER BY head_id DESC LIMIT 200",
                                Integer.parseInt(q), Integer.parseInt(q))
                                : queryArray(con, "SELECT head_id, avatar_id FROM head_avatar ORDER BY head_id DESC LIMIT 200");
                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        return ok("OK", extra);
                    }

                    case "head_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int headId = WebAdminCodec.getInt(in, "head_id", -1);
                        int avatarId = WebAdminCodec.getInt(in, "avatar_id", -1);
                        if (headId < 0 || avatarId < 0) return err(422, "Head ID và Avatar Icon ID phải >= 0.");
                        if (queryScalarLong(con, "SELECT COUNT(*) FROM head_avatar WHERE head_id = ?", headId) > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE head_avatar SET avatar_id = ? WHERE head_id = ?")) {
                                ps.setInt(1, avatarId);
                                ps.setInt(2, headId);
                                ps.executeUpdate();
                            }
                        } else {
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO head_avatar (head_id, avatar_id) VALUES (?, ?)")) {
                                ps.setInt(1, headId);
                                ps.setInt(2, avatarId);
                                ps.executeUpdate();
                            }
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        WebAdminCodec.appendLog(actor, "items", "Lưu Head Avatar (Head #" + headId + " -> Icon #" + avatarId + ")");
                        return ok("Đã lưu liên kết Head #" + headId + " → Icon #" + avatarId + ".");
                    }

                    case "head_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int headId = WebAdminCodec.getInt(in, "head_id", -1);
                        if (headId < 0) return err(422, "Head ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM head_avatar WHERE head_id = ?")) {
                            ps.setInt(1, headId);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.bumpIconCacheEpoch();
                        WebAdminCodec.appendLog(actor, "items", "Xóa Head Avatar #" + headId);
                        return ok("Đã xóa Head Avatar #" + headId + ".");
                    }

                    case "head_frames_list": {
                        JsonObject extra = new JsonObject();
                        extra.add("rows", queryArray(con, "SELECT id, data FROM array_head_2_frames ORDER BY id DESC LIMIT 200"));
                        return ok("OK", extra);
                    }

                    case "head_frame_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        String dataStr = WebAdminCodec.getStr(in, "data", "[]").trim();
                        if (id < 0 || WebAdminCodec.parseAny(dataStr) == null) {
                            return err(422, "ID hoặc chuỗi JSON data không hợp lệ.");
                        }
                        if (queryScalarLong(con, "SELECT COUNT(*) FROM array_head_2_frames WHERE id = ?", id) > 0) {
                            try (PreparedStatement ps = con.prepareStatement("UPDATE array_head_2_frames SET data = ? WHERE id = ?")) {
                                ps.setString(1, dataStr);
                                ps.setInt(2, id);
                                ps.executeUpdate();
                            }
                        } else {
                            try (PreparedStatement ps = con.prepareStatement("INSERT INTO array_head_2_frames (id, data) VALUES (?, ?)")) {
                                ps.setInt(1, id);
                                ps.setString(2, dataStr);
                                ps.executeUpdate();
                            }
                        }
                        WebAdminCodec.appendLog(actor, "items", "Lưu Head 2 Frames #" + id);
                        return ok("Đã lưu Head Frames #" + id + ".");
                    }

                    case "head_frame_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM array_head_2_frames WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "items", "Xóa Head 2 Frames #" + id);
                        return ok("Đã xóa Head Frames #" + id + ".");
                    }

                    // =========================================================
                    // 10. QUẢN LÝ RADAR
                    // =========================================================
                    case "radars_list": {
                        String q = WebAdminCodec.getStr(in, "q", "").trim();
                        JsonArray rows = !q.isEmpty()
                                ? queryArray(con, "SELECT r.*, m.NAME AS mob_name FROM radar r LEFT JOIN mob_template m ON m.id = r.mob_id WHERE r.name LIKE ? OR r.id = ? ORDER BY r.id ASC",
                                "%" + q + "%", isDigits(q) ? Integer.parseInt(q) : -999)
                                : queryArray(con, "SELECT r.*, m.NAME AS mob_name FROM radar r LEFT JOIN mob_template m ON m.id = r.mob_id ORDER BY r.id ASC");
                        long nextId = queryScalarLong(con, "SELECT COALESCE(MAX(id), 0) + 1 FROM radar");
                        Map<Integer, String> optMap = loadOptionMap(con);

                        for (int i = 0; i < rows.size(); i++) {
                            JsonObject r = rows.get(i).getAsJsonObject();
                            JsonArray bodyArr = WebAdminCodec.parseArray(WebAdminCodec.getStr(r, "body", "[]"));
                            JsonObject first = (bodyArr.size() > 0 && bodyArr.get(0).isJsonObject()) ? bodyArr.get(0).getAsJsonObject() : new JsonObject();
                            JsonObject bp = new JsonObject();
                            bp.addProperty("head", WebAdminCodec.getInt(first, "head", -1));
                            bp.addProperty("body", WebAdminCodec.getInt(first, "body", -1));
                            bp.addProperty("leg", WebAdminCodec.getInt(first, "leg", -1));
                            bp.addProperty("bag", WebAdminCodec.getInt(first, "bag", -1));
                            r.add("body_parsed", bp);
                            r.add("options_parsed", enrichOptions(optMap, WebAdminCodec.parseArray(WebAdminCodec.getStr(r, "options", "[]"))));
                        }
                        JsonObject extra = new JsonObject();
                        extra.add("rows", rows);
                        extra.addProperty("next_id", nextId);
                        return ok("OK", extra);
                    }

                    case "radar_save": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        if (!in.has("radar") || !in.get("radar").isJsonObject()) return err(422, "Dữ liệu Radar không hợp lệ.");
                        JsonObject rd = in.getAsJsonObject("radar");
                        boolean isEdit = WebAdminCodec.getBool(in, "is_edit", false);
                        int id = WebAdminCodec.getInt(rd, "id", -1);
                        if (id < 0) id = (int) queryScalarLong(con, "SELECT COALESCE(MAX(id), 0) + 1 FROM radar");
                        String name = WebAdminCodec.getStr(rd, "name", "").trim();
                        if (name.isEmpty()) return err(422, "Tên thẻ Radar không được để trống.");

                        int iconId = WebAdminCodec.getInt(rd, "iconId", 0);
                        int rank = Math.max(0, Math.min(6, WebAdminCodec.getInt(rd, "rank", 0)));
                        int max = Math.max(1, WebAdminCodec.getInt(rd, "max", 60));
                        int type = WebAdminCodec.getInt(rd, "type", 0);
                        int mobId = WebAdminCodec.getInt(rd, "mob_id", -1);
                        String info = WebAdminCodec.getStr(rd, "info", "").trim();
                        int require = WebAdminCodec.getInt(rd, "require", -1);
                        int reqLevel = WebAdminCodec.getInt(rd, "require_level", 0);
                        int auraId = WebAdminCodec.getInt(rd, "aura_id", -1);

                        JsonObject bp = rd.has("body_parsed") && rd.get("body_parsed").isJsonObject() ? rd.getAsJsonObject("body_parsed") : new JsonObject();
                        int h = WebAdminCodec.getInt(bp, "head", -1);
                        int b = WebAdminCodec.getInt(bp, "body", -1);
                        int l = WebAdminCodec.getInt(bp, "leg", -1);
                        int bag = WebAdminCodec.getInt(bp, "bag", -1);
                        String bodyJson = "[]";
                        if (type == 1 || h >= 0 || b >= 0 || l >= 0) {
                            JsonObject obj = new JsonObject();
                            obj.addProperty("head", h);
                            obj.addProperty("body", b);
                            obj.addProperty("leg", l);
                            obj.addProperty("bag", bag);
                            JsonArray arr = new JsonArray();
                            arr.add(obj);
                            bodyJson = WebAdminCodec.GSON.toJson(arr);
                        }

                        JsonArray cleanOpts = new JsonArray();
                        if (rd.has("options_parsed") && rd.get("options_parsed").isJsonArray()) {
                            JsonArray opArr = rd.getAsJsonArray("options_parsed");
                            for (int i = 0; i < opArr.size(); i++) {
                                if (!opArr.get(i).isJsonObject()) continue;
                                JsonObject o = opArr.get(i).getAsJsonObject();
                                JsonObject row = new JsonObject();
                                row.addProperty("id", WebAdminCodec.getInt(o, "id", 0));
                                row.addProperty("param", WebAdminCodec.getInt(o, "param", 0));
                                row.addProperty("activeCard", WebAdminCodec.getInt(o, "activeCard", 0));
                                cleanOpts.add(row);
                            }
                        }
                        String optJson = WebAdminCodec.GSON.toJson(cleanOpts);

                        boolean exists = queryScalarLong(con, "SELECT COUNT(*) FROM radar WHERE id = ?", id) > 0;
                        if (exists) {
                            if (!isEdit) return err(422, "Radar ID #" + id + " đã tồn tại.");
                            try (PreparedStatement ps = con.prepareStatement(
                                    "UPDATE radar SET iconId=?, rank=?, max=?, type=?, mob_id=?, body=?, name=?, info=?, options=?, `require`=?, require_level=?, aura_id=? WHERE id=? LIMIT 1")) {
                                ps.setInt(1, iconId);
                                ps.setInt(2, rank);
                                ps.setInt(3, max);
                                ps.setInt(4, type);
                                ps.setInt(5, mobId);
                                ps.setString(6, bodyJson);
                                ps.setString(7, name);
                                ps.setString(8, info);
                                ps.setString(9, optJson);
                                ps.setInt(10, require);
                                ps.setInt(11, reqLevel);
                                ps.setInt(12, auraId);
                                ps.setInt(13, id);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "radars", "Cập nhật Thẻ Radar #" + id + " (" + name + ")");
                        } else {
                            try (PreparedStatement ps = con.prepareStatement(
                                    "INSERT INTO radar (id, iconId, rank, max, type, mob_id, body, name, info, options, `require`, require_level, aura_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                                ps.setInt(1, id);
                                ps.setInt(2, iconId);
                                ps.setInt(3, rank);
                                ps.setInt(4, max);
                                ps.setInt(5, type);
                                ps.setInt(6, mobId);
                                ps.setString(7, bodyJson);
                                ps.setString(8, name);
                                ps.setString(9, info);
                                ps.setString(10, optJson);
                                ps.setInt(11, require);
                                ps.setInt(12, reqLevel);
                                ps.setInt(13, auraId);
                                ps.executeUpdate();
                            }
                            WebAdminCodec.appendLog(actor, "radars", "Thêm mới Thẻ Radar #" + id + " (" + name + ")");
                        }
                        JsonObject extra = new JsonObject();
                        extra.addProperty("id", id);
                        return ok("Đã lưu thẻ Radar #" + id + " (" + name + ").", extra);
                    }

                    case "radar_delete": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        int id = WebAdminCodec.getInt(in, "id", -1);
                        if (id < 0) return err(422, "ID không hợp lệ.");
                        try (PreparedStatement ps = con.prepareStatement("DELETE FROM radar WHERE id = ?")) {
                            ps.setInt(1, id);
                            ps.executeUpdate();
                        }
                        WebAdminCodec.appendLog(actor, "radars", "Xóa Thẻ Radar #" + id);
                        return ok("Đã xóa thẻ Radar #" + id + ".");
                    }

                    case "ddos_status": {
                        return ok("OK", network.AntiDdosGuard.gI().toStatusJson());
                    }

                    case "ddos_config": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        network.AntiDdosGuard.gI().updateConfig(in);
                        WebAdminCodec.appendLog(actor, "ddos", "Cập nhật cấu hình Anti-DDoS Game Server.");
                        return ok("Đã lưu cấu hình Anti-DDoS nóng.", network.AntiDdosGuard.gI().toStatusJson());
                    }

                    case "ddos_ban_ip": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        String ip = network.AntiDdosGuard.normalizeIp(WebAdminCodec.getStr(in, "ip", ""));
                        if (ip.isEmpty()) return err(422, "Địa chỉ IP không hợp lệ.");
                        if (network.AntiDdosGuard.gI().isWhitelisted(ip)) {
                            return err(422, "IP " + ip + " đang nằm trong Whitelist, hãy gỡ khỏi Whitelist trước khi Ban.");
                        }
                        int minutes = WebAdminCodec.getInt(in, "minutes", 10);
                        String reason = WebAdminCodec.getStr(in, "reason", "Ban thủ công từ Web Admin");
                        boolean banned = network.AntiDdosGuard.gI().banIp(ip, minutes, reason);
                        if (!banned) return err(422, "Không thể ban IP: " + ip);
                        WebAdminCodec.appendLog(actor, "ddos", "Ban IP " + ip + (minutes <= 0 ? " (vĩnh viễn)" : " (" + minutes + " phút)") + " - " + reason);
                        return ok("Đã ban IP " + ip + ".", network.AntiDdosGuard.gI().toStatusJson());
                    }

                    case "ddos_unban_ip": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        String ip = network.AntiDdosGuard.normalizeIp(WebAdminCodec.getStr(in, "ip", ""));
                        if (ip.isEmpty()) return err(422, "Địa chỉ IP không hợp lệ.");
                        network.AntiDdosGuard.gI().unbanIp(ip);
                        WebAdminCodec.appendLog(actor, "ddos", "Gỡ ban IP " + ip);
                        return ok("Đã gỡ ban IP " + ip + ".", network.AntiDdosGuard.gI().toStatusJson());
                    }

                    case "ddos_whitelist_add": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        String ip = network.AntiDdosGuard.normalizeIp(WebAdminCodec.getStr(in, "ip", ""));
                        if (ip.isEmpty()) return err(422, "Địa chỉ IP không hợp lệ.");
                        network.AntiDdosGuard.gI().addWhitelist(ip);
                        WebAdminCodec.appendLog(actor, "ddos", "Thêm Whitelist IP " + ip);
                        return ok("Đã thêm " + ip + " vào Whitelist.", network.AntiDdosGuard.gI().toStatusJson());
                    }

                    case "ddos_whitelist_remove": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        String ip = network.AntiDdosGuard.normalizeIp(WebAdminCodec.getStr(in, "ip", ""));
                        if (ip.isEmpty()) return err(422, "Địa chỉ IP không hợp lệ.");
                        boolean removed = network.AntiDdosGuard.gI().removeWhitelist(ip);
                        if (!removed) return err(422, "Không thể xóa IP mặc định (localhost) hoặc IP không có trong Whitelist.");
                        WebAdminCodec.appendLog(actor, "ddos", "Xóa Whitelist IP " + ip);
                        return ok("Đã xóa " + ip + " khỏi Whitelist.", network.AntiDdosGuard.gI().toStatusJson());
                    }

                    case "ddos_clear_bans": {
                        if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.");
                        boolean includePermanent = WebAdminCodec.getBool(in, "include_permanent", false);
                        int cleared = includePermanent
                                ? network.AntiDdosGuard.gI().clearAllBans()
                                : network.AntiDdosGuard.gI().clearTempBans();
                        String msg = includePermanent
                                ? ("Đã xóa tất cả " + cleared + " IP bị ban (kể cả vĩnh viễn).")
                                : ("Đã xóa " + cleared + " IP bị ban tạm.");
                        WebAdminCodec.appendLog(actor, "ddos", msg);
                        return ok(msg, network.AntiDdosGuard.gI().toStatusJson());
                    }

                    default:
                        return err(400, "Action không hợp lệ: " + action);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            return err(500, "Lỗi xử lý máy chủ: " + e.getMessage());
        }
    }

    private static String[] stripItemFromRaw(String raw, boolean enable, int itemId, long[] revokedQty) {
        if (!enable) {
            return new String[]{"0", raw};
        }
        JsonArray slots = WebAdminCodec.decodeItems(raw);
        boolean changed = false;
        long now = System.currentTimeMillis();
        for (int i = 0; i < slots.size(); i++) {
            JsonObject s = slots.get(i).getAsJsonObject();
            int sid = WebAdminCodec.getInt(s, "id", -1);
            int sqty = WebAdminCodec.getInt(s, "quantity", 0);
            if (sid == itemId && sqty > 0) {
                revokedQty[0] += sqty;
                s.addProperty("id", -1);
                s.addProperty("quantity", 0);
                s.add("options", new JsonArray());
                s.addProperty("create_time", now);
                changed = true;
            }
        }
        return new String[]{changed ? "1" : "0", changed ? WebAdminCodec.encodeItems(slots) : raw};
    }

    private static boolean isEventNpcId(int tempId, int mapId) {
        if (tempId == ConstNpc.DUONG_TANG) {
            return mapId == 0 || mapId == 5;
        }
        return tempId == ConstNpc.TRUNG_THU
                || tempId == ConstNpc.HUNG_VUONG
                || tempId == ConstNpc.NOI_BANH
                || tempId == ConstNpc.THO_DAI_CA
                || tempId == ConstNpc.EVENT
                || tempId == ConstNpc.ONG_GIA_NOEL
                || tempId == ConstNpc.CAY_THONG_NOEL
                || tempId == ConstNpc.XE_NUOC_MIA;
    }

    private static boolean isEventNpcVisible(int tempId, int mapId) {
        if (tempId == ConstNpc.HUNG_VUONG) return EventManager.HUNG_VUONG;
        if (tempId == ConstNpc.NOI_BANH) return EventManager.HUNG_VUONG || EventManager.TRUNG_THU;
        if (tempId == ConstNpc.TRUNG_THU || tempId == ConstNpc.THO_DAI_CA) return EventManager.TRUNG_THU;
        if (tempId == ConstNpc.XE_NUOC_MIA) return EventManager.SUMMER_EVENT;
        if (tempId == ConstNpc.DUONG_TANG && (mapId == 0 || mapId == 5)) return EventManager.LUNNAR_NEW_YEAR;
        if (tempId == ConstNpc.ONG_GIA_NOEL || tempId == ConstNpc.CAY_THONG_NOEL) return EventManager.CHRISTMAS;
        if (tempId == ConstNpc.EVENT) {
            return EventManager.HALLOWEEN || EventManager.INTERNATIONAL_WOMANS_DAY || EventManager.VALENTINE_EVENT;
        }
        return true;
    }

    private static boolean persistNpcCoordsToDb(Connection con, int oldMapId, int tempId, int newMapId, int cx, int cy) {
        try {
            if (oldMapId == newMapId) {
                JsonArray found = queryArray(con, "SELECT npcs FROM map_template WHERE id = ? LIMIT 1", oldMapId);
                if (found.size() == 0) return false;
                String raw = WebAdminCodec.getStr(found.get(0).getAsJsonObject(), "npcs", "[]");
                JsonArray parsed = WebAdminMapRenderer.parseNpcs(raw);
                boolean updated = false;
                JsonArray out = new JsonArray();
                for (int i = 0; i < parsed.size(); i++) {
                    JsonObject n = parsed.get(i).getAsJsonObject();
                    int nid = WebAdminCodec.getInt(n, "npc_id", -1);
                    int nx = WebAdminCodec.getInt(n, "x", 0);
                    int ny = WebAdminCodec.getInt(n, "y", 0);
                    if (nid == tempId && !updated) {
                        nx = cx;
                        ny = cy;
                        updated = true;
                    }
                    JsonArray row = new JsonArray();
                    row.add(nid);
                    row.add(nx);
                    row.add(ny);
                    out.add(row);
                }
                if (updated) {
                    try (PreparedStatement ps = con.prepareStatement("UPDATE map_template SET npcs = ? WHERE id = ?")) {
                        ps.setString(1, WebAdminCodec.GSON.toJson(out));
                        ps.setInt(2, oldMapId);
                        ps.executeUpdate();
                    }
                    return true;
                }
                return false;
            } else {
                boolean changedOld = false;
                JsonArray oldFound = queryArray(con, "SELECT npcs FROM map_template WHERE id = ? LIMIT 1", oldMapId);
                if (oldFound.size() > 0) {
                    JsonArray parsed = WebAdminMapRenderer.parseNpcs(WebAdminCodec.getStr(oldFound.get(0).getAsJsonObject(), "npcs", "[]"));
                    JsonArray out = new JsonArray();
                    for (int i = 0; i < parsed.size(); i++) {
                        JsonObject n = parsed.get(i).getAsJsonObject();
                        int nid = WebAdminCodec.getInt(n, "npc_id", -1);
                        if (nid == tempId && !changedOld) {
                            changedOld = true;
                            continue;
                        }
                        JsonArray row = new JsonArray();
                        row.add(nid);
                        row.add(WebAdminCodec.getInt(n, "x", 0));
                        row.add(WebAdminCodec.getInt(n, "y", 0));
                        out.add(row);
                    }
                    if (changedOld) {
                        try (PreparedStatement ps = con.prepareStatement("UPDATE map_template SET npcs = ? WHERE id = ?")) {
                            ps.setString(1, WebAdminCodec.GSON.toJson(out));
                            ps.setInt(2, oldMapId);
                            ps.executeUpdate();
                        }
                    }
                }
                JsonArray newFound = queryArray(con, "SELECT npcs FROM map_template WHERE id = ? LIMIT 1", newMapId);
                if (newFound.size() > 0) {
                    JsonArray parsed = WebAdminMapRenderer.parseNpcs(WebAdminCodec.getStr(newFound.get(0).getAsJsonObject(), "npcs", "[]"));
                    JsonArray out = new JsonArray();
                    boolean replaced = false;
                    for (int i = 0; i < parsed.size(); i++) {
                        JsonObject n = parsed.get(i).getAsJsonObject();
                        int nid = WebAdminCodec.getInt(n, "npc_id", -1);
                        int nx = WebAdminCodec.getInt(n, "x", 0);
                        int ny = WebAdminCodec.getInt(n, "y", 0);
                        if (nid == tempId && !replaced) {
                            nx = cx;
                            ny = cy;
                            replaced = true;
                        }
                        JsonArray row = new JsonArray();
                        row.add(nid);
                        row.add(nx);
                        row.add(ny);
                        out.add(row);
                    }
                    if (!replaced) {
                        JsonArray row = new JsonArray();
                        row.add(tempId);
                        row.add(cx);
                        row.add(cy);
                        out.add(row);
                    }
                    try (PreparedStatement ps = con.prepareStatement("UPDATE map_template SET npcs = ? WHERE id = ?")) {
                        ps.setString(1, WebAdminCodec.GSON.toJson(out));
                        ps.setInt(2, newMapId);
                        ps.executeUpdate();
                    }
                    return true;
                }
                return changedOld;
            }
        } catch (Exception e) {
            return false;
        }
    }
}
