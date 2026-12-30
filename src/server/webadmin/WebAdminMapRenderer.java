package server.webadmin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import server.DBConnecter;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Bộ giải mã tài nguyên bản đồ (Tile, Parallax BG, Item BG, Mob Frame, NPC Stand, Waypoints)
 * và kết xuất hình ảnh mô phỏng y hệt Client Ngọc Rồng Online cho Web Admin.
 *
 * Lưu ý kiến trúc: Class này độc lập, KHÔNG tham chiếu ngược về WebAdminServer hay WebAdminApiHandler.
 */
public final class WebAdminMapRenderer {

    public static final int TILE_SIZE = 24;

    // Bitmask va chạm từ ConstMap / tile_set_info
    public static final int T_TOP = 2;
    public static final int T_LEFT = 4;
    public static final int T_RIGHT = 8;
    public static final int T_TREE = 16;
    public static final int T_WATERFALL = 32;
    public static final int T_WATERFLOW = 64;
    public static final int T_TOPFALL = 128;
    public static final int T_OUTSIDE = 256;
    public static final int T_BRIDGE = 1024;
    public static final int T_UNDERWATER = 2048;
    public static final int T_BOTTOM = 8192;
    public static final int T_DIE = 16384;

    private static final Pattern SAFE_RES_NAME = Pattern.compile("^(b[0-9a-zA-Z_-]+|wtsN2?|wtf|twtf|uwtN2?|Big[0-9]+)$");

    public static final class AssetPayload {
        public final String contentType;
        public final String cacheControl;
        public final byte[] bytes;

        public AssetPayload(String contentType, String cacheControl, byte[] bytes) {
            this.contentType = contentType;
            this.cacheControl = cacheControl;
            this.bytes = bytes;
        }
    }

    private static final class BgItemTpl {
        final int id;
        final int imageId;
        final int layer;
        final int dx;
        final int dy;
        int w1 = -1;
        int h1 = -1;

        BgItemTpl(int id, int imageId, int layer, int dx, int dy) {
            this.id = id;
            this.imageId = imageId;
            this.layer = layer;
            this.dx = dx;
            this.dy = dy;
        }
    }

    private static final class PartPi {
        final int iconId;
        final int dx;
        final int dy;

        PartPi(int iconId, int dx, int dy) {
            this.iconId = iconId;
            this.dx = dx;
            this.dy = dy;
        }
    }

    private static final class NpcTpl {
        final int id;
        final String name;
        final int head;
        final int body;
        final int leg;
        final int avatar;

        NpcTpl(int id, String name, int head, int body, int leg, int avatar) {
            this.id = id;
            this.name = name != null ? name : ("NPC #" + id);
            this.head = head;
            this.body = body;
            this.leg = leg;
            this.avatar = avatar;
        }
    }

    private static final class MobTpl {
        final int id;
        final String name;
        final int type;
        final int hp;
        final int rangeMove;

        MobTpl(int id, String name, int type, int hp, int rangeMove) {
            this.id = id;
            this.name = name != null ? name : ("Mob #" + id);
            this.type = type;
            this.hp = hp;
            this.rangeMove = rangeMove;
        }
    }

    private static final class AssembledSprite {
        final BufferedImage image;
        final byte[] pngBytes;
        final int w2;
        final int h2;
        final int anchorX2;
        final int anchorY2;

        AssembledSprite(BufferedImage image, byte[] pngBytes, int w2, int h2, int anchorX2, int anchorY2) {
            this.image = image;
            this.pngBytes = pngBytes;
            this.w2 = w2;
            this.h2 = h2;
            this.anchorX2 = anchorX2;
            this.anchorY2 = anchorY2;
        }

        double w1() { return w2 / 2.0; }
        double h1() { return h2 / 2.0; }
        double ax1() { return anchorX2 / 2.0; }
        double ay1() { return anchorY2 / 2.0; }
    }

    private static final class BgLayerComputed {
        final int layerIdx;
        final String name;
        final BufferedImage imgX2;
        final int w1;
        final int h1;
        int y1;
        final Color topColor;
        final Color bottomColor;
        final int topAlpha;
        final int bottomAlpha;
        final double parallax;

        BgLayerComputed(int layerIdx, String name, BufferedImage imgX2, int w1, int h1,
                        Color topColor, Color bottomColor, int topAlpha, int bottomAlpha, double parallax) {
            this.layerIdx = layerIdx;
            this.name = name;
            this.imgX2 = imgX2;
            this.w1 = w1;
            this.h1 = h1;
            this.topColor = topColor;
            this.bottomColor = bottomColor;
            this.topAlpha = topAlpha;
            this.bottomAlpha = bottomAlpha;
            this.parallax = parallax;
        }
    }

    private static final class BgSceneComputed {
        final boolean isCave;
        final Color skyColor;
        final Color groundFillColor;
        final List<BgLayerComputed> layers; // index 0..L_max

        BgSceneComputed(boolean isCave, Color skyColor, Color groundFillColor, List<BgLayerComputed> layers) {
            this.isCave = isCave;
            this.skyColor = skyColor;
            this.groundFillColor = groundFillColor;
            this.layers = layers;
        }
    }

    // Caches
    private static volatile boolean tileSetInfoLoaded = false;
    private static final Map<Integer, Map<Integer, Integer>> tileSetInfoMap = new ConcurrentHashMap<>();

    private static volatile long loadedDbEpoch = 0L;
    private static volatile long previewEpoch = 1L;

    private static final Map<Integer, BgItemTpl> bgItemTplCache = new ConcurrentHashMap<>();
    private static final Map<Integer, List<PartPi>> partPiCache = new ConcurrentHashMap<>();
    private static final Map<Integer, NpcTpl> npcTplCache = new ConcurrentHashMap<>();
    private static final Map<Integer, MobTpl> mobTplCache = new ConcurrentHashMap<>();
    private static final Map<Integer, String> mapNameCache = new ConcurrentHashMap<>();

    private static final Map<String, BufferedImage> rawImageCache = new ConcurrentHashMap<>();
    private static final Map<Integer, AssembledSprite> mobSpriteCache = new ConcurrentHashMap<>();
    private static final Map<Integer, AssembledSprite> npcSpriteCache = new ConcurrentHashMap<>();
    private static final Map<Integer, int[]> quickFileSummaryCache = new ConcurrentHashMap<>(); // [tmw, tmh, bgItemCount]

    private static final Map<String, byte[]> previewPngCache = Collections.synchronizedMap(
            new LinkedHashMap<String, byte[]>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, byte[]> eldest) {
                    return size() > 120;
                }
            }
    );

    private WebAdminMapRenderer() {
    }

    public static void invalidateMapPreview(int mapId) {
        previewEpoch++;
        quickFileSummaryCache.remove(mapId);
        synchronized (previewPngCache) {
            String prefix = mapId + ":";
            previewPngCache.keySet().removeIf(k -> k.startsWith(prefix));
        }
    }

    public static void invalidateAllCaches() {
        previewEpoch++;
        loadedDbEpoch = 0L;
        npcSpriteCache.clear();
        quickFileSummaryCache.clear();
        synchronized (previewPngCache) {
            previewPngCache.clear();
        }
    }

    public static long getPreviewEpoch() {
        return previewEpoch;
    }

    // =========================================================================
    // 1. LOAD TILE_SET_INFO & DB METADATA
    // =========================================================================
    private static void ensureTileSetInfoLoaded() {
        if (tileSetInfoLoaded) return;
        synchronized (WebAdminMapRenderer.class) {
            if (tileSetInfoLoaded) return;
            File f = new File("data/map/tile_set_info");
            if (f.isFile()) {
                try (DataInputStream dis = new DataInputStream(new FileInputStream(f))) {
                    int numTileSet = dis.readUnsignedByte();
                    for (int i = 0; i < numTileSet; i++) {
                        int tileId = i + 1;
                        int numRule = dis.readUnsignedByte();
                        Map<Integer, Integer> map = tileSetInfoMap.computeIfAbsent(tileId, k -> new ConcurrentHashMap<>());
                        for (int r = 0; r < numRule; r++) {
                            int tileType = dis.readInt();
                            int count = dis.readUnsignedByte();
                            for (int c = 0; c < count; c++) {
                                int tileIdx = dis.readUnsignedByte();
                                map.merge(tileIdx, tileType, (a, b) -> a | b);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            tileSetInfoLoaded = true;
        }
    }

    private static void ensureDbMetadataLoaded() {
        long target = WebAdminCodec.getIconCacheEpoch();
        if (loadedDbEpoch == target && !bgItemTplCache.isEmpty()) {
            return;
        }
        synchronized (WebAdminMapRenderer.class) {
            target = WebAdminCodec.getIconCacheEpoch();
            if (loadedDbEpoch == target && !bgItemTplCache.isEmpty()) {
                return;
            }
            try (Connection con = DBConnecter.getConnectionServer(); Statement st = con.createStatement()) {
                Map<Integer, BgItemTpl> nextBg = new LinkedHashMap<>();
                try (ResultSet rs = st.executeQuery("SELECT id, image_id, layer, dx, dy FROM bg_item_template ORDER BY id ASC")) {
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        nextBg.put(id, new BgItemTpl(
                                id,
                                rs.getInt("image_id"),
                                rs.getInt("layer"),
                                rs.getInt("dx"),
                                rs.getInt("dy")
                        ));
                    }
                } catch (Exception ignored) {
                }

                Map<Integer, List<PartPi>> nextPart = new ConcurrentHashMap<>();
                try (ResultSet rs = st.executeQuery("SELECT id, DATA FROM part")) {
                    while (rs.next()) {
                        int pid = rs.getInt("id");
                        String raw = rs.getString("DATA");
                        List<PartPi> list = parsePartPiList(raw);
                        if (!list.isEmpty()) {
                            nextPart.put(pid, list);
                        }
                    }
                } catch (Exception ignored) {
                }

                Map<Integer, NpcTpl> nextNpc = new ConcurrentHashMap<>();
                try (ResultSet rs = st.executeQuery("SELECT id, NAME, head, body, leg, avatar FROM npc_template")) {
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        nextNpc.put(id, new NpcTpl(
                                id,
                                rs.getString("NAME"),
                                rs.getInt("head"),
                                rs.getInt("body"),
                                rs.getInt("leg"),
                                rs.getInt("avatar")
                        ));
                    }
                } catch (Exception ignored) {
                }

                Map<Integer, MobTpl> nextMob = new ConcurrentHashMap<>();
                try (ResultSet rs = st.executeQuery("SELECT id, NAME, TYPE, hp, range_move FROM mob_template")) {
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        nextMob.put(id, new MobTpl(
                                id,
                                rs.getString("NAME"),
                                rs.getInt("TYPE"),
                                rs.getInt("hp"),
                                rs.getInt("range_move")
                        ));
                    }
                } catch (Exception ignored) {
                }

                Map<Integer, String> nextMapNames = new ConcurrentHashMap<>();
                try (ResultSet rs = st.executeQuery("SELECT id, NAME FROM map_template")) {
                    while (rs.next()) {
                        nextMapNames.put(rs.getInt("id"), rs.getString("NAME"));
                    }
                } catch (Exception ignored) {
                }

                bgItemTplCache.clear();
                bgItemTplCache.putAll(nextBg);
                partPiCache.clear();
                partPiCache.putAll(nextPart);
                npcTplCache.clear();
                npcTplCache.putAll(nextNpc);
                mobTplCache.clear();
                mobTplCache.putAll(nextMob);
                mapNameCache.clear();
                mapNameCache.putAll(nextMapNames);
                npcSpriteCache.clear();

                loadedDbEpoch = target;
            } catch (Exception ignored) {
            }
        }
    }

    private static List<PartPi> parsePartPiList(String raw) {
        List<PartPi> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        String cleaned = raw.replace("\\\"", "").replace("\"[", "[").replace("]\"", "]");
        JsonArray arr = WebAdminCodec.parseArray(cleaned);
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            JsonArray sub = el.isJsonArray() ? el.getAsJsonArray()
                    : (el.isJsonPrimitive() ? WebAdminCodec.parseArray(el.getAsString()) : null);
            if (sub != null && sub.size() >= 3) {
                out.add(new PartPi(
                        WebAdminCodec.asInt(sub.get(0), 0),
                        WebAdminCodec.asInt(sub.get(1), 0),
                        WebAdminCodec.asInt(sub.get(2), 0)
                ));
            }
        }
        return out;
    }

    private static void ensureBgItemDimensions(BgItemTpl tpl) {
        if (tpl == null || tpl.w1 >= 0) return;
        BufferedImage img = loadBgItemImageX2(tpl.imageId);
        if (img != null) {
            tpl.w1 = Math.max(1, img.getWidth() / 2);
            tpl.h1 = Math.max(1, img.getHeight() / 2);
        } else {
            tpl.w1 = 0;
            tpl.h1 = 0;
        }
    }

    // =========================================================================
    // 2. WAYPOINTS, MOBS, NPCS PARSERS (TƯƠNG THÍCH 100% MANAGER.JAVA)
    // =========================================================================
    public static JsonArray parseWaypoints(String rawWaypoints) {
        ensureDbMetadataLoaded();
        JsonArray out = new JsonArray();
        if (rawWaypoints == null) return out;
        String t = rawWaypoints.trim();
        if (t.isEmpty() || "[]".equals(t) || "null".equalsIgnoreCase(t)) return out;

        String normalized = t
                .replace("[\"[", "[[")
                .replace("]\"]", "]]")
                .replace("\",\"", ",");

        JsonArray outer = WebAdminCodec.parseArray(normalized);
        for (int i = 0; i < outer.size(); i++) {
            JsonElement el = outer.get(i);
            if (el.isJsonObject()) {
                JsonObject o = el.getAsJsonObject();
                JsonObject wp = new JsonObject();
                String name = WebAdminCodec.getStr(o, "name", "Cổng #" + (i + 1));
                int goMap = WebAdminCodec.getInt(o, "go_map", 0);
                wp.addProperty("name", name);
                wp.addProperty("min_x", WebAdminCodec.getInt(o, "min_x", 0));
                wp.addProperty("min_y", WebAdminCodec.getInt(o, "min_y", 0));
                wp.addProperty("max_x", WebAdminCodec.getInt(o, "max_x", 24));
                wp.addProperty("max_y", WebAdminCodec.getInt(o, "max_y", 24));
                wp.addProperty("is_enter", WebAdminCodec.getBool(o, "is_enter", false) ? 1 : 0);
                wp.addProperty("is_offline", WebAdminCodec.getBool(o, "is_offline", false) ? 1 : 0);
                wp.addProperty("go_map", goMap);
                wp.addProperty("go_map_name", mapNameCache.getOrDefault(goMap, "Map #" + goMap));
                wp.addProperty("go_x", WebAdminCodec.getInt(o, "go_x", 60));
                wp.addProperty("go_y", WebAdminCodec.getInt(o, "go_y", 336));
                out.add(wp);
                continue;
            }
            JsonArray arr = null;
            if (el.isJsonArray()) {
                arr = el.getAsJsonArray();
            } else if (el.isJsonPrimitive()) {
                arr = WebAdminCodec.parseArray(el.getAsString());
            }
            if (arr != null && arr.size() >= 10) {
                JsonObject wp = new JsonObject();
                String name = WebAdminCodec.asString(arr.get(0), "Cổng");
                int goMap = WebAdminCodec.asInt(arr.get(7), 0);
                wp.addProperty("name", name);
                wp.addProperty("min_x", WebAdminCodec.asInt(arr.get(1), 0));
                wp.addProperty("min_y", WebAdminCodec.asInt(arr.get(2), 0));
                wp.addProperty("max_x", WebAdminCodec.asInt(arr.get(3), 24));
                wp.addProperty("max_y", WebAdminCodec.asInt(arr.get(4), 24));
                wp.addProperty("is_enter", WebAdminCodec.asInt(arr.get(5), 0) != 0 ? 1 : 0);
                wp.addProperty("is_offline", WebAdminCodec.asInt(arr.get(6), 0) != 0 ? 1 : 0);
                wp.addProperty("go_map", goMap);
                wp.addProperty("go_map_name", mapNameCache.getOrDefault(goMap, "Map #" + goMap));
                wp.addProperty("go_x", WebAdminCodec.asInt(arr.get(8), 60));
                wp.addProperty("go_y", WebAdminCodec.asInt(arr.get(9), 336));
                out.add(wp);
            }
        }
        return out;
    }

    public static String serializeWaypoints(JsonArray wpList) {
        if (wpList == null || wpList.size() == 0) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        int written = 0;
        for (int i = 0; i < wpList.size(); i++) {
            if (!wpList.get(i).isJsonObject()) continue;
            JsonObject w = wpList.get(i).getAsJsonObject();
            String rawName = WebAdminCodec.getStr(w, "name", "Cổng").trim();
            rawName = rawName.replace("\"", "").replace("[", "(").replace("]", ")").replace(",", " ");
            if (rawName.isEmpty()) rawName = "Cổng";
            int minX = WebAdminCodec.getInt(w, "min_x", 0);
            int minY = WebAdminCodec.getInt(w, "min_y", 0);
            int maxX = WebAdminCodec.getInt(w, "max_x", minX + 24);
            int maxY = WebAdminCodec.getInt(w, "max_y", minY + 24);
            int isEnter = WebAdminCodec.getBool(w, "is_enter", false) ? 1 : 0;
            int isOffline = WebAdminCodec.getBool(w, "is_offline", false) ? 1 : 0;
            int goMap = WebAdminCodec.getInt(w, "go_map", 0);
            int goX = WebAdminCodec.getInt(w, "go_x", 60);
            int goY = WebAdminCodec.getInt(w, "go_y", 336);

            if (written > 0) sb.append(",");
            sb.append("\"[\"").append(rawName).append("\",")
                    .append(minX).append(",")
                    .append(minY).append(",")
                    .append(maxX).append(",")
                    .append(maxY).append(",")
                    .append(isEnter).append(",")
                    .append(isOffline).append(",")
                    .append(goMap).append(",")
                    .append(goX).append(",")
                    .append(goY).append("]\"");
            written++;
        }
        sb.append("]");
        return written == 0 ? "[]" : sb.toString();
    }

    public static JsonArray parseMobs(String rawMobs) {
        ensureDbMetadataLoaded();
        JsonArray out = new JsonArray();
        if (rawMobs == null || rawMobs.trim().isEmpty()) return out;
        JsonArray rawArr = WebAdminCodec.parseArray(rawMobs);
        if (rawArr.size() == 0 && rawMobs.contains("\"")) {
            rawArr = WebAdminCodec.parseArray(rawMobs.replace("\\\"", ""));
        }
        for (int i = 0; i < rawArr.size(); i++) {
            JsonElement el = rawArr.get(i);
            JsonArray arr = (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString())
                    ? WebAdminCodec.parseArray(el.getAsString())
                    : (el.isJsonArray() ? el.getAsJsonArray() : null);
            if (arr != null && arr.size() >= 5) {
                int mobId = WebAdminCodec.asInt(arr.get(0), 0);
                MobTpl tpl = mobTplCache.get(mobId);
                AssembledSprite sp = getMobSprite(mobId);
                JsonObject m = new JsonObject();
                m.addProperty("mob_id", mobId);
                m.addProperty("name", tpl != null ? tpl.name : ("Quái #" + mobId));
                m.addProperty("level", WebAdminCodec.asInt(arr.get(1), 1));
                m.addProperty("hp", WebAdminCodec.asInt(arr.get(2), tpl != null ? tpl.hp : 100));
                m.addProperty("x", WebAdminCodec.asInt(arr.get(3), 100));
                m.addProperty("y", WebAdminCodec.asInt(arr.get(4), 300));
                if (sp != null) {
                    m.addProperty("w1", sp.w1());
                    m.addProperty("h1", sp.h1());
                    m.addProperty("ax1", sp.ax1());
                    m.addProperty("ay1", sp.ay1());
                }
                out.add(m);
            }
        }
        return out;
    }

    public static JsonArray parseNpcs(String rawNpcs) {
        ensureDbMetadataLoaded();
        JsonArray out = new JsonArray();
        if (rawNpcs == null || rawNpcs.trim().isEmpty()) return out;
        JsonArray rawArr = WebAdminCodec.parseArray(rawNpcs);
        if (rawArr.size() == 0 && rawNpcs.contains("\"")) {
            rawArr = WebAdminCodec.parseArray(rawNpcs.replace("\\\"", ""));
        }
        for (int i = 0; i < rawArr.size(); i++) {
            JsonElement el = rawArr.get(i);
            JsonArray arr = (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString())
                    ? WebAdminCodec.parseArray(el.getAsString())
                    : (el.isJsonArray() ? el.getAsJsonArray() : null);
            if (arr != null && arr.size() >= 3) {
                int npcId = WebAdminCodec.asInt(arr.get(0), 0);
                NpcTpl tpl = npcTplCache.get(npcId);
                AssembledSprite sp = getNpcSprite(npcId);
                JsonObject n = new JsonObject();
                n.addProperty("npc_id", npcId);
                n.addProperty("name", tpl != null ? tpl.name : ("NPC #" + npcId));
                n.addProperty("head", tpl != null ? tpl.head : -1);
                n.addProperty("body", tpl != null ? tpl.body : -1);
                n.addProperty("leg", tpl != null ? tpl.leg : -1);
                n.addProperty("avatar", tpl != null ? tpl.avatar : 0);
                n.addProperty("x", WebAdminCodec.asInt(arr.get(1), 200));
                n.addProperty("y", WebAdminCodec.asInt(arr.get(2), 300));
                if (sp != null) {
                    n.addProperty("w1", sp.w1());
                    n.addProperty("h1", sp.h1());
                    n.addProperty("ax1", sp.ax1());
                    n.addProperty("ay1", sp.ay1());
                }
                out.add(n);
            }
        }
        return out;
    }

    public static void enrichQuickMapSummary(JsonObject row, int mapId, String rawWaypoints) {
        int[] dims = quickFileSummaryCache.computeIfAbsent(mapId, id -> {
            int tmw = 0;
            int tmh = 0;
            int bgCount = 0;
            File tf = new File("data/map/tile_map_data/" + id);
            if (tf.isFile() && tf.length() >= 2) {
                try (FileInputStream fis = new FileInputStream(tf)) {
                    tmw = fis.read();
                    tmh = fis.read();
                    if (tmw < 0) tmw = 0;
                    if (tmh < 0) tmh = 0;
                } catch (Exception ignored) {
                }
            }
            File bf = new File("data/map/item_bg_map_data/" + id);
            if (bf.isFile() && bf.length() >= 2) {
                try (DataInputStream dis = new DataInputStream(new FileInputStream(bf))) {
                    bgCount = dis.readUnsignedShort();
                } catch (Exception ignored) {
                }
            }
            return new int[]{tmw, tmh, bgCount};
        });
        row.addProperty("tmw", dims[0]);
        row.addProperty("tmh", dims[1]);
        row.addProperty("pxw", dims[0] * TILE_SIZE);
        row.addProperty("pxh", dims[1] * TILE_SIZE);
        row.addProperty("bg_item_count", dims[2]);
        row.addProperty("wp_count", parseWaypoints(rawWaypoints).size());
        row.addProperty("preview_ver", previewEpoch);
    }

    // =========================================================================
    // 3. IMAGE & SPRITE DECODERS (TILES, BG, ITEM_BG, MOBS, NPCS)
    // =========================================================================
    private static BufferedImage loadTileImageX2(int tileId, int idx) {
        if (tileId <= 0 || idx <= 0) return null;
        String key = "tile:" + tileId + "$" + idx;
        BufferedImage cached = rawImageCache.get(key);
        if (cached != null) return cached;
        File f = new File("data/res/x2/" + tileId + "$" + idx);
        if (!f.isFile()) return null;
        try {
            BufferedImage img = ImageIO.read(f);
            if (img != null && rawImageCache.size() < 4000) {
                rawImageCache.put(key, img);
            }
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private static BufferedImage loadResImageX2(String name) {
        if (name == null || !SAFE_RES_NAME.matcher(name).matches()) return null;
        String key = "res:" + name;
        BufferedImage cached = rawImageCache.get(key);
        if (cached != null) return cached;
        File f = new File("data/res/x2/" + name);
        if (!f.isFile()) return null;
        try {
            BufferedImage img = ImageIO.read(f);
            if (img != null && rawImageCache.size() < 4000) {
                rawImageCache.put(key, img);
            }
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private static File resolveBgItemFile(int imageId) {
        int[] zooms = new int[]{2, 1, 3, 4};
        for (int z : zooms) {
            File f = new File("data/item_bg_temp/x" + z + "/" + imageId + ".png");
            if (f.isFile()) return f;
        }
        return null;
    }

    private static BufferedImage loadBgItemImageX2(int imageId) {
        if (imageId < 0) return null;
        String key = "bgitem:" + imageId;
        BufferedImage cached = rawImageCache.get(key);
        if (cached != null) return cached;
        File f2 = new File("data/item_bg_temp/x2/" + imageId + ".png");
        try {
            if (f2.isFile()) {
                BufferedImage img = ImageIO.read(f2);
                if (img != null && rawImageCache.size() < 4000) {
                    rawImageCache.put(key, img);
                }
                return img;
            }
            File f1 = new File("data/item_bg_temp/x1/" + imageId + ".png");
            if (f1.isFile()) {
                BufferedImage b1 = ImageIO.read(f1);
                if (b1 != null) {
                    BufferedImage b2 = new BufferedImage(b1.getWidth() * 2, b1.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = b2.createGraphics();
                    g.drawImage(b1, 0, 0, b2.getWidth(), b2.getHeight(), null);
                    g.dispose();
                    if (rawImageCache.size() < 4000) rawImageCache.put(key, b2);
                    return b2;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static BufferedImage loadIconX2(int iconId) {
        if (iconId <= 0) return null;
        String key = "icon2:" + iconId;
        BufferedImage cached = rawImageCache.get(key);
        if (cached != null) return cached;
        try {
            File f2 = new File("data/icon/x2/" + iconId + ".png");
            if (f2.isFile()) {
                BufferedImage img = ImageIO.read(f2);
                if (img != null && rawImageCache.size() < 4000) rawImageCache.put(key, img);
                return img;
            }
            int[] fallbacks = new int[]{1, 3, 4};
            for (int z : fallbacks) {
                File fz = new File("data/icon/x" + z + "/" + iconId + ".png");
                if (fz.isFile()) {
                    BufferedImage bz = ImageIO.read(fz);
                    if (bz != null) {
                        int w2 = Math.max(2, Math.round(bz.getWidth() * 2f / z));
                        int h2 = Math.max(2, Math.round(bz.getHeight() * 2f / z));
                        BufferedImage b2 = new BufferedImage(w2, h2, BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g = b2.createGraphics();
                        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g.drawImage(bz, 0, 0, w2, h2, null);
                        g.dispose();
                        if (rawImageCache.size() < 4000) rawImageCache.put(key, b2);
                        return b2;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static int readIntBE(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24)
                | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8)
                | (b[off + 3] & 0xFF);
    }

    private static byte[] encodePng(BufferedImage img) {
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", bos);
            return bos.toByteArray();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    private static AssembledSprite getMobSprite(int mobId) {
        if (mobId < 0) return null;
        AssembledSprite cached = mobSpriteCache.get(mobId);
        if (cached != null) return cached;

        File f = new File("data/mob/x2/" + mobId);
        if (!f.isFile()) return null;

        try {
            byte[] raw = Files.readAllBytes(f.toPath());
            if (raw.length < 12) return null;

            int pos = 0;
            int readType = raw[0];
            int effLen = readIntBE(raw, 1);
            if (readType < 0 || readType > 4 || effLen <= 0 || 5 + effLen + 4 > raw.length) {
                // Xử lý mob/92 và mob/93 có 1 byte mobId đứng đầu
                if (raw.length >= 13 && (raw[0] & 0xFF) == mobId) {
                    pos = 1;
                    readType = raw[1];
                    effLen = readIntBE(raw, 2);
                }
            }
            if (readType < 0 || readType > 4 || effLen <= 0 || pos + 5 + effLen + 4 > raw.length) {
                return null;
            }

            byte[] effBytes = new byte[effLen];
            System.arraycopy(raw, pos + 5, effBytes, 0, effLen);
            int imgLenPos = pos + 5 + effLen;
            int imgLen = readIntBE(raw, imgLenPos);
            if (imgLen <= 0 || imgLenPos + 4 + imgLen > raw.length) {
                return null;
            }
            BufferedImage sheet = ImageIO.read(new ByteArrayInputStream(raw, imgLenPos + 4, imgLen));
            if (sheet == null) return null;

            try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(effBytes))) {
                int nImg = dis.readUnsignedByte();
                Map<Integer, int[]> subRects = new LinkedHashMap<>();
                for (int i = 0; i < nImg; i++) {
                    int id = dis.readUnsignedByte();
                    int x0, y0, w, h;
                    if (readType <= 1) {
                        x0 = dis.readUnsignedByte() * 2;
                        y0 = dis.readUnsignedByte() * 2;
                        w = dis.readUnsignedByte() * 2;
                        h = dis.readUnsignedByte() * 2;
                    } else {
                        x0 = dis.readShort() * 2;
                        y0 = dis.readShort() * 2;
                        w = dis.readUnsignedByte() * 2;
                        h = dis.readUnsignedByte() * 2;
                    }
                    subRects.put(id, new int[]{x0, y0, w, h});
                }

                int nFrame = dis.readShort();
                if (nFrame > 0) {
                    int nPart = dis.readUnsignedByte();
                    List<int[]> drawParts = new ArrayList<>();
                    int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
                    int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;

                    for (int p = 0; p < nPart; p++) {
                        int dx = dis.readShort() * 2;
                        int dy = dis.readShort() * 2;
                        int idImg = dis.readUnsignedByte();
                        int[] rc = subRects.get(idImg);
                        if (rc == null || rc[2] <= 0 || rc[3] <= 0) continue;
                        drawParts.add(new int[]{dx, dy, rc[0], rc[1], rc[2], rc[3]});
                        minX = Math.min(minX, dx);
                        minY = Math.min(minY, dy);
                        maxX = Math.max(maxX, dx + rc[2]);
                        maxY = Math.max(maxY, dy + rc[3]);
                    }

                    if (!drawParts.isEmpty() && maxX > minX && maxY > minY) {
                        int outW = Math.min(512, maxX - minX);
                        int outH = Math.min(512, maxY - minY);
                        int anchorX2 = -minX;
                        int anchorY2 = -minY;

                        BufferedImage assembled = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g = assembled.createGraphics();
                        for (int[] dp : drawParts) {
                            int sx = Math.max(0, dp[2]);
                            int sy = Math.max(0, dp[3]);
                            int sw = Math.min(dp[4], sheet.getWidth() - sx);
                            int sh = Math.min(dp[5], sheet.getHeight() - sy);
                            if (sw > 0 && sh > 0) {
                                int dx = dp[0] + anchorX2;
                                int dy = dp[1] + anchorY2;
                                g.drawImage(sheet, dx, dy, dx + sw, dy + sh, sx, sy, sx + sw, sy + sh, null);
                            }
                        }
                        g.dispose();
                        AssembledSprite res = new AssembledSprite(assembled, encodePng(assembled), outW, outH, anchorX2, anchorY2);
                        mobSpriteCache.put(mobId, res);
                        return res;
                    }
                }
            } catch (Exception ignored) {
                // Nếu định dạng frame BigBoss đặc biệt khác chuẩn, dùng fallback sheet bên dưới
            }

            // Fallback dùng trực tiếp sprite sheet nếu frame rỗng
            AssembledSprite fallback = new AssembledSprite(sheet, encodePng(sheet), sheet.getWidth(), sheet.getHeight(),
                    sheet.getWidth() / 2, sheet.getHeight());
            mobSpriteCache.put(mobId, fallback);
            return fallback;
        } catch (Exception e) {
            return null;
        }
    }

    private static PartPi pickStandingPi(int partId, int preferredIdx) {
        if (partId < 0) return null;
        List<PartPi> list = partPiCache.get(partId);
        if (list == null || list.isEmpty()) return null;
        if (preferredIdx >= 0 && preferredIdx < list.size() && list.get(preferredIdx).iconId > 0) {
            return list.get(preferredIdx);
        }
        for (PartPi pi : list) {
            if (pi.iconId > 0) return pi;
        }
        return null;
    }

    private static AssembledSprite getNpcSprite(int npcId) {
        ensureDbMetadataLoaded();
        if (npcId < 0) return null;
        AssembledSprite cached = npcSpriteCache.get(npcId);
        if (cached != null) return cached;

        NpcTpl tpl = npcTplCache.get(npcId);
        // Cột mốc khu vực (NPC #6) hoặc NPC ẩn không có part/avatar
        if (tpl == null || (tpl.head < 0 && tpl.body < 0 && tpl.leg < 0 && tpl.avatar <= 0)) {
            BufferedImage sign = new BufferedImage(40, 56, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sign.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(120, 72, 32));
            g.fillRoundRect(17, 22, 6, 32, 3, 3);
            g.setColor(new Color(245, 185, 45));
            g.fillRoundRect(3, 6, 34, 22, 8, 8);
            g.setColor(new Color(140, 82, 20));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(3, 6, 34, 22, 8, 8);
            g.setColor(new Color(45, 25, 10));
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            String lbl = npcId == 6 ? "KHU" : ("#" + npcId);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(lbl, (40 - fm.stringWidth(lbl)) / 2, 21);
            g.dispose();
            AssembledSprite sp = new AssembledSprite(sign, encodePng(sign), 40, 56, 20, 54);
            npcSpriteCache.put(npcId, sp);
            return sp;
        }

        boolean singlePartObject = (tpl.body < 0 && tpl.leg < 0)
                || (tpl.head >= 0 && tpl.head == tpl.body && tpl.body == tpl.leg);

        if (!singlePartObject) {
            PartPi headPi = pickStandingPi(tpl.head, 0);
            PartPi bodyPi = pickStandingPi(tpl.body, 1);
            PartPi legPi = pickStandingPi(tpl.leg, 1);

            BufferedImage headImg = headPi != null ? loadIconX2(headPi.iconId) : null;
            BufferedImage bodyImg = bodyPi != null ? loadIconX2(bodyPi.iconId) : null;
            BufferedImage legImg = legPi != null ? loadIconX2(legPi.iconId) : null;

            if (headImg != null || bodyImg != null || legImg != null) {
                List<Object[]> layers = new ArrayList<>();
                // Thứ tự vẽ chuẩn NRO CharInfo đứng yên (x2): Leg (-18,-24), Body (-20,-36), Head (-28,-80)
                if (legImg != null && legPi != null) {
                    layers.add(new Object[]{legImg, -18 + legPi.dx * 2, -24 + legPi.dy * 2});
                }
                if (bodyImg != null && bodyPi != null) {
                    layers.add(new Object[]{bodyImg, -20 + bodyPi.dx * 2, -36 + bodyPi.dy * 2});
                }
                if (headImg != null && headPi != null) {
                    layers.add(new Object[]{headImg, -28 + headPi.dx * 2, -80 + headPi.dy * 2});
                }

                int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
                int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
                for (Object[] ly : layers) {
                    BufferedImage im = (BufferedImage) ly[0];
                    int x = (Integer) ly[1];
                    int y = (Integer) ly[2];
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x + im.getWidth());
                    maxY = Math.max(maxY, y + im.getHeight());
                }
                int outW = Math.max(4, maxX - minX);
                int outH = Math.max(4, maxY - minY);
                int ax2 = -minX;
                int ay2 = -minY;

                BufferedImage out = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = out.createGraphics();
                for (Object[] ly : layers) {
                    BufferedImage im = (BufferedImage) ly[0];
                    int x = (Integer) ly[1] + ax2;
                    int y = (Integer) ly[2] + ay2;
                    g.drawImage(im, x, y, null);
                }
                g.dispose();
                AssembledSprite sp = new AssembledSprite(out, encodePng(out), outW, outH, ax2, ay2);
                npcSpriteCache.put(npcId, sp);
                return sp;
            }
        }

        // Fallback dùng 1 sprite đơn (cây đậu thần, rương đồ, dưa hấu, con mèo, hoặc avatar)
        PartPi singlePi = pickStandingPi(tpl.head, 0);
        BufferedImage singleImg = singlePi != null ? loadIconX2(singlePi.iconId) : null;
        if (singleImg == null && tpl.avatar > 0) {
            singleImg = loadIconX2(tpl.avatar);
        }
        if (singleImg != null) {
            int w2 = singleImg.getWidth();
            int h2 = singleImg.getHeight();
            AssembledSprite sp = new AssembledSprite(singleImg, encodePng(singleImg), w2, h2, w2 / 2, h2);
            npcSpriteCache.put(npcId, sp);
            return sp;
        }
        return null;
    }

    // =========================================================================
    // 4. MULTI-LAYER PARALLAX BACKGROUND COMPUTATION (CHUẨN CLIENT NRO)
    // =========================================================================
    private static String toHexColor(Color c) {
        if (c == null) return "#1e293b";
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static int[] sampleRowColorAndAlpha(BufferedImage img, int y) {
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
            return new int[]{30, 144, 220, 0};
        }
        int sy = Math.max(0, Math.min(img.getHeight() - 1, y));
        long rSum = 0, gSum = 0, bSum = 0, aSum = 0, opaqueCnt = 0;
        int w = img.getWidth();
        int step = Math.max(1, w / 32);
        int samples = 0;
        for (int x = 0; x < w; x += step) {
            int argb = img.getRGB(x, sy);
            int a = (argb >>> 24) & 0xFF;
            aSum += a;
            samples++;
            if (a > 32) {
                rSum += (argb >> 16) & 0xFF;
                gSum += (argb >> 8) & 0xFF;
                bSum += argb & 0xFF;
                opaqueCnt++;
            }
        }
        int avgAlpha = samples > 0 ? (int) (aSum / samples) : 0;
        if (opaqueCnt == 0) {
            return new int[]{36, 178, 247, avgAlpha};
        }
        return new int[]{
                (int) (rSum / opaqueCnt),
                (int) (gSum / opaqueCnt),
                (int) (bSum / opaqueCnt),
                avgAlpha
        };
    }

    private static BgSceneComputed computeBgScene(int bgId, int bgType, int pxh, int groundY) {
        if (bgId < 0) {
            return new BgSceneComputed(true, new Color(13, 18, 32), new Color(9, 12, 22), Collections.emptyList());
        }

        List<BgLayerComputed> rawLayers = new ArrayList<>();
        for (int l = 0; l <= 4; l++) {
            String resolvedName = null;
            BufferedImage img = null;
            if (bgType > 0) {
                String variant = "b" + bgId + l + "-" + bgType;
                img = loadResImageX2(variant);
                if (img != null) resolvedName = variant;
            }
            if (img == null) {
                String base = "b" + bgId + l;
                img = loadResImageX2(base);
                if (img != null) resolvedName = base;
            }
            if (img != null && resolvedName != null) {
                int w1 = Math.max(1, img.getWidth() / 2);
                int h1 = Math.max(1, img.getHeight() / 2);
                int[] topSample = sampleRowColorAndAlpha(img, 1);
                int[] botSample = sampleRowColorAndAlpha(img, img.getHeight() - 2);
                Color topCol = new Color(topSample[0], topSample[1], topSample[2]);
                Color botCol = new Color(botSample[0], botSample[1], botSample[2]);
                double parallax = Math.max(0.08, 0.72 - l * 0.16);
                rawLayers.add(new BgLayerComputed(l, resolvedName, img, w1, h1, topCol, botCol, topSample[3], botSample[3], parallax));
            }
        }

        if (rawLayers.isEmpty()) {
            return new BgSceneComputed(false, new Color(36, 178, 247), new Color(24, 92, 38), Collections.emptyList());
        }

        int baseY = Math.min(pxh, Math.max(120, groundY + 24));
        for (int i = 0; i < rawLayers.size(); i++) {
            BgLayerComputed cur = rawLayers.get(i);
            if (i == 0) {
                cur.y1 = baseY - cur.h1;
            } else {
                BgLayerComputed prev = rawLayers.get(i - 1);
                boolean floatingCloud = (cur.topAlpha < 30 && cur.bottomAlpha < 30);
                if (floatingCloud) {
                    cur.y1 = Math.max(12, prev.y1 - cur.h1 - 10);
                } else if (prev.topAlpha > 200) {
                    // Dải nước biển / chân trời đặc (VD: Đảo Kamê b20..b23) -> xếp khít liền mạch
                    cur.y1 = prev.y1 - cur.h1 + 1;
                } else {
                    // Lớp núi / rừng có viền trong suốt -> lồng nhẹ ra phía sau lớp trước
                    int overlap = Math.min(22, Math.max(8, prev.h1 / 4));
                    cur.y1 = prev.y1 - cur.h1 + overlap;
                }
            }
        }

        Color skyColor = new Color(36, 178, 247);
        for (int i = rawLayers.size() - 1; i >= 0; i--) {
            BgLayerComputed ly = rawLayers.get(i);
            if (ly.topAlpha >= 140) {
                skyColor = ly.topColor;
                break;
            }
        }
        BgLayerComputed first = rawLayers.get(0);
        Color groundFill = first.bottomAlpha >= 80 ? first.bottomColor : new Color(21, 94, 29);

        return new BgSceneComputed(false, skyColor, groundFill, rawLayers);
    }

    // =========================================================================
    // 5. ĐỌC TÀI NGUYÊN FILE NHỊ PHÂN CỦA BẢN ĐỒ & LƯU ITEM BG
    // =========================================================================
    private static int[][] readTileGrid(int mapId) {
        File f = new File("data/map/tile_map_data/" + mapId);
        if (!f.isFile()) return new int[0][0];
        try {
            byte[] raw = Files.readAllBytes(f.toPath());
            if (raw.length < 2) return new int[0][0];
            int tmw = raw[0] & 0xFF;
            int tmh = raw[1] & 0xFF;
            if (tmw <= 0 || tmh <= 0) return new int[0][0];
            int[][] grid = new int[tmh][tmw];
            int idx = 2;
            for (int r = 0; r < tmh; r++) {
                for (int c = 0; c < tmw; c++) {
                    grid[r][c] = (idx < raw.length) ? (raw[idx++] & 0xFF) : 0;
                }
            }
            return grid;
        } catch (Exception e) {
            return new int[0][0];
        }
    }

    private static List<int[]> readMapBgItemEntries(int mapId) {
        List<int[]> list = new ArrayList<>();
        File f = new File("data/map/item_bg_map_data/" + mapId);
        if (!f.isFile() || f.length() < 2) return list;
        try (DataInputStream dis = new DataInputStream(new FileInputStream(f))) {
            int count = dis.readUnsignedShort();
            for (int i = 0; i < count; i++) {
                if (dis.available() < 6) break;
                int tplId = dis.readShort();
                int x = dis.readShort();
                int y = dis.readShort();
                list.add(new int[]{tplId, x, y});
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public static int saveMapBgItems(int mapId, JsonArray items) throws Exception {
        if (mapId < 0) throw new IllegalArgumentException("Map ID không hợp lệ.");
        File dir = new File("data/map/item_bg_map_data");
        if (!dir.exists()) dir.mkdirs();
        File target = new File(dir, String.valueOf(mapId));
        File tmp = new File(dir, mapId + ".tmp");

        List<int[]> valid = new ArrayList<>();
        if (items != null) {
            for (int i = 0; i < items.size() && valid.size() < 65000; i++) {
                if (!items.get(i).isJsonObject()) continue;
                JsonObject o = items.get(i).getAsJsonObject();
                int tplId = WebAdminCodec.getInt(o, "tpl_id", -1);
                if (tplId < 0) continue;
                int x = Math.max(-32000, Math.min(32000, WebAdminCodec.getInt(o, "x", 0)));
                int y = Math.max(-32000, Math.min(32000, WebAdminCodec.getInt(o, "y", 0)));
                valid.add(new int[]{tplId, x, y});
            }
        }

        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream(tmp))) {
            dos.writeShort(valid.size());
            for (int[] row : valid) {
                dos.writeShort((short) row[0]);
                dos.writeShort((short) row[1]);
                dos.writeShort((short) row[2]);
            }
            dos.flush();
        }
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        invalidateMapPreview(mapId);
        return valid.size();
    }

    public static JsonArray readEffMap(int mapId) {
        JsonArray arr = new JsonArray();
        if (mapId < 0) return arr;
        File f = new File("data/map/eff_map/" + mapId);
        if (!f.isFile() || f.length() < 2) return arr;
        try (DataInputStream dis = new DataInputStream(new FileInputStream(f))) {
            int cnt = dis.readUnsignedShort();
            for (int i = 0; i < cnt && i < 2000; i++) {
                String k = dis.readUTF();
                String v = dis.readUTF();
                JsonObject obj = new JsonObject();
                obj.addProperty("key", k);
                obj.addProperty("value", v);
                arr.add(obj);
            }
        } catch (Exception ignored) {
        }
        return arr;
    }

    private static final Pattern SAFE_EFF_VAL = Pattern.compile("^[0-9a-zA-Z._\\-]{1,128}$");

    public static int saveMapEffMap(int mapId, JsonArray entries) throws Exception {
        if (mapId < 0) throw new IllegalArgumentException("Map ID không hợp lệ.");
        File dir = new File("data/map/eff_map");
        if (!dir.exists()) dir.mkdirs();
        File target = new File(dir, String.valueOf(mapId));
        File tmp = new File(dir, mapId + ".tmp");

        List<String[]> valid = new ArrayList<>();
        if (entries != null) {
            for (int i = 0; i < entries.size() && valid.size() < 2000; i++) {
                if (!entries.get(i).isJsonObject()) continue;
                JsonObject o = entries.get(i).getAsJsonObject();
                String k = WebAdminCodec.getStr(o, "key", "").trim().toLowerCase();
                String v = WebAdminCodec.getStr(o, "value", "").trim();
                if (!"eff".equals(k) && !"beff".equals(k)) continue;
                if (!SAFE_EFF_VAL.matcher(v).matches()) continue;
                valid.add(new String[]{k, v});
            }
        }

        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream(tmp))) {
            dos.writeShort(valid.size());
            for (String[] row : valid) {
                dos.writeUTF(row[0]);
                dos.writeUTF(row[1]);
            }
            dos.flush();
        }
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        invalidateMapPreview(mapId);
        return valid.size();
    }

    public static JsonObject cloneMapFiles(int srcMapId, int dstMapId, boolean copyBg, boolean copyEff) throws Exception {
        if (srcMapId < 0 || dstMapId < 0) throw new IllegalArgumentException("Map ID không hợp lệ.");
        if (srcMapId == dstMapId) throw new IllegalArgumentException("Map nguồn và Map đích không được trùng nhau.");
        File srcTile = new File("data/map/tile_map_data/" + srcMapId);
        if (!srcTile.isFile()) throw new IllegalArgumentException("Map nguồn #" + srcMapId + " thiếu tile_map_data!");

        File tileDir = new File("data/map/tile_map_data");
        if (!tileDir.exists()) tileDir.mkdirs();
        File dstTile = new File(tileDir, String.valueOf(dstMapId));
        File tmpTile = new File(tileDir, dstMapId + ".tmp");
        Files.copy(srcTile.toPath(), tmpTile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        Files.move(tmpTile.toPath(), dstTile.toPath(), StandardCopyOption.REPLACE_EXISTING);

        boolean bgCopied = false;
        if (copyBg) {
            File srcBg = new File("data/map/item_bg_map_data/" + srcMapId);
            if (srcBg.isFile()) {
                File bgDir = new File("data/map/item_bg_map_data");
                if (!bgDir.exists()) bgDir.mkdirs();
                File dstBg = new File(bgDir, String.valueOf(dstMapId));
                File tmpBg = new File(bgDir, dstMapId + ".tmp");
                Files.copy(srcBg.toPath(), tmpBg.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.move(tmpBg.toPath(), dstBg.toPath(), StandardCopyOption.REPLACE_EXISTING);
                bgCopied = true;
            }
        }

        boolean effCopied = false;
        if (copyEff) {
            File srcEff = new File("data/map/eff_map/" + srcMapId);
            if (srcEff.isFile()) {
                File effDir = new File("data/map/eff_map");
                if (!effDir.exists()) effDir.mkdirs();
                File dstEff = new File(effDir, String.valueOf(dstMapId));
                File tmpEff = new File(effDir, dstMapId + ".tmp");
                Files.copy(srcEff.toPath(), tmpEff.toPath(), StandardCopyOption.REPLACE_EXISTING);
                Files.move(tmpEff.toPath(), dstEff.toPath(), StandardCopyOption.REPLACE_EXISTING);
                effCopied = true;
            }
        }

        invalidateMapPreview(dstMapId);
        JsonObject out = new JsonObject();
        out.addProperty("tile_bytes", dstTile.length());
        out.addProperty("bg_copied", bgCopied);
        out.addProperty("eff_copied", effCopied);
        return out;
    }

    // =========================================================================
    // 6. FULL MAP RENDER DATA BUNDLE CHO CLIENT CANVAS SIMULATOR
    // =========================================================================
    public static JsonObject buildMapRenderBundle(Connection con, int mapId,
                                                  Integer tileOverride, Integer bgOverride, Integer bgTypeOverride) throws Exception {
        ensureTileSetInfoLoaded();
        ensureDbMetadataLoaded();

        JsonObject mapRow = null;
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM map_template WHERE id = ? LIMIT 1")) {
            ps.setInt(1, mapId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    mapRow = new JsonObject();
                    mapRow.addProperty("id", rs.getInt("id"));
                    mapRow.addProperty("NAME", rs.getString("NAME"));
                    mapRow.addProperty("zones", rs.getInt("zones"));
                    mapRow.addProperty("max_player", rs.getInt("max_player"));
                    mapRow.addProperty("data", rs.getString("data"));
                    mapRow.addProperty("type", rs.getInt("type"));
                    mapRow.addProperty("planet_id", rs.getInt("planet_id"));
                    mapRow.addProperty("bg_type", rs.getInt("bg_type"));
                    mapRow.addProperty("tile_id", rs.getInt("tile_id"));
                    mapRow.addProperty("bg_id", rs.getInt("bg_id"));
                    mapRow.addProperty("waypoints", rs.getString("waypoints"));
                    mapRow.addProperty("mobs", rs.getString("mobs"));
                    mapRow.addProperty("npcs", rs.getString("npcs"));
                    mapRow.addProperty("is_map_double", rs.getInt("is_map_double"));
                }
            }
        }
        if (mapRow == null) {
            return null;
        }

        int tileId = tileOverride != null ? tileOverride : Math.max(1, WebAdminCodec.getInt(mapRow, "tile_id", 1));
        int bgId = bgOverride != null ? bgOverride : WebAdminCodec.getInt(mapRow, "bg_id", 0);
        int bgType = bgTypeOverride != null ? bgTypeOverride : WebAdminCodec.getInt(mapRow, "bg_type", 0);
        int planetId = WebAdminCodec.getInt(mapRow, "planet_id", 0);

        JsonArray mobsParsed = parseMobs(WebAdminCodec.getStr(mapRow, "mobs", "[]"));
        JsonArray npcsParsed = parseNpcs(WebAdminCodec.getStr(mapRow, "npcs", "[]"));
        JsonArray wpsParsed = parseWaypoints(WebAdminCodec.getStr(mapRow, "waypoints", "[]"));
        mapRow.add("mobs_parsed", mobsParsed);
        mapRow.add("npcs_parsed", npcsParsed);
        mapRow.add("waypoints_parsed", wpsParsed);

        int[][] grid = readTileGrid(mapId);
        int tmh = grid.length;
        int tmw = tmh > 0 ? grid[0].length : 0;
        int pxw = Math.max(480, tmw * TILE_SIZE);
        int pxh = Math.max(288, tmh * TILE_SIZE);

        Map<Integer, Integer> maskByIdx = tileSetInfoMap.getOrDefault(tileId, Collections.emptyMap());
        Map<Integer, Integer> usedTileCounts = new TreeMap<>();
        int groundY = pxh - 96;
        int maxTopRow = -1;

        JsonArray flatTiles = new JsonArray();
        for (int r = 0; r < tmh; r++) {
            for (int c = 0; c < tmw; c++) {
                int tidx = grid[r][c];
                flatTiles.add(tidx);
                if (tidx > 0) {
                    usedTileCounts.merge(tidx, 1, Integer::sum);
                    int mask = maskByIdx.getOrDefault(tidx, 0);
                    if ((mask & T_TOP) != 0 && r < tmh - 1) {
                        maxTopRow = Math.max(maxTopRow, r);
                    }
                }
            }
        }
        if (maxTopRow > 0) {
            groundY = maxTopRow * TILE_SIZE;
        }

        // Quét toàn bộ bộ Tileset #tileId trên đĩa để hiển thị Palette đầy đủ
        JsonObject tileTypesJson = new JsonObject();
        JsonArray tilesetPalette = new JsonArray();
        int maxPaletteIdx = 0;
        for (int idx = 1; idx <= 200; idx++) {
            File tf = new File("data/res/x2/" + tileId + "$" + idx);
            if (tf.isFile()) {
                maxPaletteIdx = idx;
            } else if (idx > maxPaletteIdx + 10 && !usedTileCounts.containsKey(idx)) {
                if (idx > 60) break;
            }
        }
        int scanLimit = Math.max(maxPaletteIdx, usedTileCounts.isEmpty() ? 0 : ((TreeMap<Integer, Integer>) usedTileCounts).lastKey());
        for (int idx = 1; idx <= scanLimit; idx++) {
            File tf = new File("data/res/x2/" + tileId + "$" + idx);
            int used = usedTileCounts.getOrDefault(idx, 0);
            int mask = maskByIdx.getOrDefault(idx, 0);
            if (!tf.isFile() && used == 0 && mask == 0) continue;

            if (mask != 0) {
                tileTypesJson.addProperty(String.valueOf(idx), mask);
            }
            JsonObject tp = new JsonObject();
            tp.addProperty("idx", idx);
            tp.addProperty("exists", tf.isFile());
            tp.addProperty("bytes", tf.isFile() ? tf.length() : 0L);
            tp.addProperty("used_count", used);
            tp.addProperty("mask", mask);
            tp.add("flags", describeTileMask(mask));
            tilesetPalette.add(tp);
        }

        // Multi-layer Parallax BG
        BgSceneComputed bgScene = computeBgScene(bgId, bgType, pxh, groundY);
        JsonObject bgRenderJson = new JsonObject();
        bgRenderJson.addProperty("bg_id", bgId);
        bgRenderJson.addProperty("bg_type", bgType);
        bgRenderJson.addProperty("is_cave", bgScene.isCave);
        bgRenderJson.addProperty("sky_color", toHexColor(bgScene.skyColor));
        bgRenderJson.addProperty("ground_color", toHexColor(bgScene.groundFillColor));
        JsonArray bgLayersArr = new JsonArray();
        for (BgLayerComputed ly : bgScene.layers) {
            JsonObject lo = new JsonObject();
            lo.addProperty("layer_idx", ly.layerIdx);
            lo.addProperty("name", ly.name);
            lo.addProperty("w1", ly.w1);
            lo.addProperty("h1", ly.h1);
            lo.addProperty("y1", ly.y1);
            lo.addProperty("top_color", toHexColor(ly.topColor));
            lo.addProperty("bottom_color", toHexColor(ly.bottomColor));
            lo.addProperty("top_alpha", ly.topAlpha);
            lo.addProperty("bottom_alpha", ly.bottomAlpha);
            lo.addProperty("parallax", ly.parallax);
            bgLayersArr.add(lo);
        }
        bgRenderJson.add("layers", bgLayersArr);

        // Item BG đặt trên bản đồ
        List<int[]> bgEntries = readMapBgItemEntries(mapId);
        JsonArray bgItemsArr = new JsonArray();
        for (int i = 0; i < bgEntries.size(); i++) {
            int[] e = bgEntries.get(i);
            int tplId = e[0];
            int tx = e[1];
            int ty = e[2];
            BgItemTpl tpl = bgItemTplCache.get(tplId);
            ensureBgItemDimensions(tpl);
            int imgId = tpl != null ? tpl.imageId : -1;
            int layer = tpl != null ? tpl.layer : 1;
            int dx = tpl != null ? tpl.dx : 0;
            int dy = tpl != null ? tpl.dy : 0;
            int w1 = tpl != null ? tpl.w1 : 0;
            int h1 = tpl != null ? tpl.h1 : 0;

            JsonObject bi = new JsonObject();
            bi.addProperty("seq", i);
            bi.addProperty("tpl_id", tplId);
            bi.addProperty("image_id", imgId);
            bi.addProperty("layer", layer);
            bi.addProperty("x", tx);
            bi.addProperty("y", ty);
            bi.addProperty("dx", dx);
            bi.addProperty("dy", dy);
            bi.addProperty("draw_x", tx * TILE_SIZE + dx);
            bi.addProperty("draw_y", ty * TILE_SIZE + dy);
            bi.addProperty("w1", w1);
            bi.addProperty("h1", h1);
            bgItemsArr.add(bi);
        }

        // Catalog toàn bộ bg_item_template để Admin tra cứu / thêm mới Item BG
        JsonArray bgCatalogArr = new JsonArray();
        for (BgItemTpl tpl : bgItemTplCache.values()) {
            ensureBgItemDimensions(tpl);
            JsonObject c = new JsonObject();
            c.addProperty("id", tpl.id);
            c.addProperty("image_id", tpl.imageId);
            c.addProperty("layer", tpl.layer);
            c.addProperty("dx", tpl.dx);
            c.addProperty("dy", tpl.dy);
            c.addProperty("w1", tpl.w1);
            c.addProperty("h1", tpl.h1);
            bgCatalogArr.add(c);
        }

        // Tổng hợp tài nguyên vật lý trên đĩa
        File tileFile = new File("data/map/tile_map_data/" + mapId);
        File itemBgFile = new File("data/map/item_bg_map_data/" + mapId);
        File effFile = new File("data/map/eff_map/" + mapId);
        String wtsName = (planetId == 1 || (tileId >= 5 && tileId <= 8)) ? "wtsN" : "wts";
        String uwtName = (planetId == 1 || (tileId >= 5 && tileId <= 8)) ? "uwtN" : "uwt";

        JsonObject resInfo = new JsonObject();
        resInfo.addProperty("tile_map_path", "data/map/tile_map_data/" + mapId);
        resInfo.addProperty("tile_map_exists", tileFile.isFile());
        resInfo.addProperty("tile_map_bytes", tileFile.isFile() ? tileFile.length() : 0L);
        resInfo.addProperty("item_bg_path", "data/map/item_bg_map_data/" + mapId);
        resInfo.addProperty("item_bg_exists", itemBgFile.isFile());
        resInfo.addProperty("item_bg_bytes", itemBgFile.isFile() ? itemBgFile.length() : 0L);
        resInfo.addProperty("eff_map_path", "data/map/eff_map/" + mapId);
        resInfo.addProperty("eff_map_exists", effFile.isFile());
        resInfo.addProperty("eff_map_bytes", effFile.isFile() ? effFile.length() : 0L);
        resInfo.addProperty("water_surface_res", wtsName);
        resInfo.addProperty("underwater_res", uwtName);
        resInfo.addProperty("waterfall_res", "wtf");
        resInfo.addProperty("topfall_res", "twtf");

        JsonObject out = new JsonObject();
        out.add("map", mapRow);
        out.addProperty("tmw", tmw);
        out.addProperty("tmh", tmh);
        out.addProperty("pxw", pxw);
        out.addProperty("pxh", pxh);
        out.addProperty("ground_y", groundY);
        out.addProperty("tile_id", tileId);
        out.addProperty("bg_id", bgId);
        out.addProperty("bg_type", bgType);
        out.add("tiles", flatTiles);
        out.add("tile_types", tileTypesJson);
        out.add("tileset_palette", tilesetPalette);
        out.add("bg_render", bgRenderJson);
        out.add("bg_items", bgItemsArr);
        out.add("bg_catalog", bgCatalogArr);
        out.add("eff_map", readEffMap(mapId));
        out.add("resources", resInfo);
        out.addProperty("preview_ver", previewEpoch);
        return out;
    }

    private static JsonArray describeTileMask(int mask) {
        JsonArray arr = new JsonArray();
        if ((mask & T_TOP) != 0) arr.add("T_TOP (Đất đứng)");
        if ((mask & T_LEFT) != 0) arr.add("T_LEFT (Tường trái)");
        if ((mask & T_RIGHT) != 0) arr.add("T_RIGHT (Tường phải)");
        if ((mask & T_BOTTOM) != 0) arr.add("T_BOTTOM (Trần/Đáy)");
        if ((mask & T_WATERFLOW) != 0) arr.add("Mặt nước");
        if ((mask & T_WATERFALL) != 0) arr.add("Thác nước");
        if ((mask & T_TOPFALL) != 0) arr.add("Đỉnh thác");
        if ((mask & T_UNDERWATER) != 0) arr.add("Dưới nước");
        if ((mask & T_BRIDGE) != 0) arr.add("Cầu");
        if ((mask & T_TREE) != 0) arr.add("Cây");
        if ((mask & T_DIE) != 0) arr.add("Vực sâu");
        return arr;
    }

    // =========================================================================
    // 7. JAVA2D SERVER-SIDE IN-GAME SCENE RENDERER (CHO PREVIEW & FULL PNG)
    // =========================================================================
    public static byte[] renderMapScenePng(int mapId, int targetWidth) {
        ensureTileSetInfoLoaded();
        ensureDbMetadataLoaded();

        boolean useCache = targetWidth > 0 && targetWidth <= 480;
        String cacheKey = mapId + ":" + targetWidth + ":" + previewEpoch;
        if (useCache) {
            byte[] hit = previewPngCache.get(cacheKey);
            if (hit != null) return hit;
        }

        int tileId = 1, bgId = 0, bgType = 0, planetId = 0;
        String mapName = "Map #" + mapId;
        String rawMobs = "[]", rawNpcs = "[]", rawWps = "[]";

        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT NAME, tile_id, bg_id, bg_type, planet_id, mobs, npcs, waypoints FROM map_template WHERE id = ? LIMIT 1")) {
            ps.setInt(1, mapId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    mapName = rs.getString("NAME");
                    tileId = Math.max(1, rs.getInt("tile_id"));
                    bgId = rs.getInt("bg_id");
                    bgType = rs.getInt("bg_type");
                    planetId = rs.getInt("planet_id");
                    rawMobs = rs.getString("mobs");
                    rawNpcs = rs.getString("npcs");
                    rawWps = rs.getString("waypoints");
                }
            }
        } catch (Exception ignored) {
        }

        int[][] grid = readTileGrid(mapId);
        int tmh = grid.length;
        int tmw = tmh > 0 ? grid[0].length : 0;
        int pxw = Math.max(480, tmw * TILE_SIZE);
        int pxh = Math.max(288, tmh * TILE_SIZE);

        Map<Integer, Integer> maskByIdx = tileSetInfoMap.getOrDefault(tileId, Collections.emptyMap());
        int maxTopRow = -1;
        for (int r = 0; r < tmh; r++) {
            for (int c = 0; c < tmw; c++) {
                int tidx = grid[r][c];
                if (tidx > 0 && (maskByIdx.getOrDefault(tidx, 0) & T_TOP) != 0 && r < tmh - 1) {
                    maxTopRow = Math.max(maxTopRow, r);
                }
            }
        }
        int groundY = maxTopRow > 0 ? maxTopRow * TILE_SIZE : (pxh - 96);

        BufferedImage world = new BufferedImage(pxw, pxh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = world.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1) Bầu trời + Multi-layer Background (từ xa đến gần: L_max -> 0)
        BgSceneComputed bgScene = computeBgScene(bgId, bgType, pxh, groundY);
        g.setColor(bgScene.skyColor);
        g.fillRect(0, 0, pxw, pxh);
        if (!bgScene.isCave) {
            g.setPaint(new GradientPaint(0, 0, bgScene.skyColor.darker(), 0, Math.min(pxh, 180), bgScene.skyColor));
            g.fillRect(0, 0, pxw, Math.min(pxh, 180));
        }

        for (int i = bgScene.layers.size() - 1; i >= 0; i--) {
            BgLayerComputed ly = bgScene.layers.get(i);
            if (ly.bottomAlpha > 190 && ly.y1 + ly.h1 < pxh) {
                g.setColor(ly.bottomColor);
                g.fillRect(0, Math.max(0, ly.y1 + ly.h1 - 1), pxw, pxh - (ly.y1 + ly.h1 - 1));
            }
            for (int x = 0; x < pxw; x += ly.w1) {
                g.drawImage(ly.imgX2, x, ly.y1, ly.w1, ly.h1, null);
            }
        }
        if (groundY + 24 < pxh) {
            g.setColor(bgScene.groundFillColor);
            g.fillRect(0, groundY + 24, pxw, pxh - (groundY + 24));
        }

        // 2) Item BG lớp sau (layer <= 2: 0, 1, 2)
        List<int[]> bgEntries = readMapBgItemEntries(mapId);
        drawBgItemPass(g, bgEntries, false);

        // 3) Địa hình Tile Map + Nước / Thác nước
        BufferedImage wtsImg = loadResImageX2((planetId == 1 || (tileId >= 5 && tileId <= 8)) ? "wtsN" : "wts");
        BufferedImage uwtImg = loadResImageX2((planetId == 1 || (tileId >= 5 && tileId <= 8)) ? "uwtN" : "uwt");
        BufferedImage wtfImg = loadResImageX2("wtf");
        BufferedImage twtfImg = loadResImageX2("twtf");

        for (int r = 0; r < tmh; r++) {
            for (int c = 0; c < tmw; c++) {
                int tidx = grid[r][c];
                int dx = c * TILE_SIZE;
                int dy = r * TILE_SIZE;
                if (tidx > 0) {
                    BufferedImage tileImg = loadTileImageX2(tileId, tidx);
                    if (tileImg != null) {
                        g.drawImage(tileImg, dx, dy, TILE_SIZE, TILE_SIZE, null);
                    }
                    int mask = maskByIdx.getOrDefault(tidx, 0);
                    if ((mask & T_UNDERWATER) != 0 && uwtImg != null) {
                        drawTileFrame0(g, uwtImg, dx, dy);
                    }
                    if ((mask & T_WATERFLOW) != 0 && wtsImg != null) {
                        drawTileFrame0(g, wtsImg, dx, dy);
                    }
                    if ((mask & T_WATERFALL) != 0 && wtfImg != null) {
                        drawTileFrame0(g, wtfImg, dx, dy);
                    }
                    if ((mask & T_TOPFALL) != 0 && twtfImg != null) {
                        drawTileFrame0(g, twtfImg, dx, dy);
                    }
                }
            }
        }

        // 4) Item BG lớp trước (layer >= 3: 3, 4)
        drawBgItemPass(g, bgEntries, true);

        // 5) Waypoints (Cổng chuyển map)
        JsonArray wps = parseWaypoints(rawWps);
        for (int i = 0; i < wps.size(); i++) {
            JsonObject wp = wps.get(i).getAsJsonObject();
            int minX = WebAdminCodec.getInt(wp, "min_x", 0);
            int minY = WebAdminCodec.getInt(wp, "min_y", 0);
            int maxX = WebAdminCodec.getInt(wp, "max_x", minX + 24);
            int maxY = WebAdminCodec.getInt(wp, "max_y", minY + 24);
            int ww = Math.max(18, maxX - minX);
            int wh = Math.max(20, maxY - minY);
            g.setColor(new Color(56, 189, 248, 85));
            g.fillRoundRect(minX, minY - 6, ww, wh + 6, 8, 8);
            g.setColor(new Color(125, 211, 252, 210));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(minX, minY - 6, ww, wh + 6, 8, 8);
        }

        // 6) Quái vật (Mobs)
        JsonArray mobs = parseMobs(rawMobs);
        for (int i = 0; i < mobs.size(); i++) {
            JsonObject mb = mobs.get(i).getAsJsonObject();
            int mid = WebAdminCodec.getInt(mb, "mob_id", 0);
            int mx = WebAdminCodec.getInt(mb, "x", 0);
            int my = WebAdminCodec.getInt(mb, "y", 0);
            AssembledSprite sp = getMobSprite(mid);
            if (sp != null && sp.image != null) {
                int dw = Math.max(8, (int) Math.round(sp.w1()));
                int dh = Math.max(8, (int) Math.round(sp.h1()));
                int dx = (int) Math.round(mx - sp.ax1());
                int dy = (int) Math.round(my - sp.ay1());
                g.drawImage(sp.image, dx, dy, dw, dh, null);
            }
        }

        // 7) NPC + Bảng tên vàng đặc trưng Ngọc Rồng
        JsonArray npcs = parseNpcs(rawNpcs);
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        for (int i = 0; i < npcs.size(); i++) {
            JsonObject np = npcs.get(i).getAsJsonObject();
            int nid = WebAdminCodec.getInt(np, "npc_id", 0);
            int nx = WebAdminCodec.getInt(np, "x", 0);
            int ny = WebAdminCodec.getInt(np, "y", 0);
            String nName = WebAdminCodec.getStr(np, "name", "NPC #" + nid);
            AssembledSprite sp = getNpcSprite(nid);
            int topY = ny - 36;
            if (sp != null && sp.image != null) {
                int dw = Math.max(8, (int) Math.round(sp.w1()));
                int dh = Math.max(8, (int) Math.round(sp.h1()));
                int dx = (int) Math.round(nx - sp.ax1());
                int dy = (int) Math.round(ny - sp.ay1());
                g.drawImage(sp.image, dx, dy, dw, dh, null);
                topY = dy - 4;
            }
            if (targetWidth <= 0 || targetWidth >= 360) {
                FontMetrics fm = g.getFontMetrics();
                int tw = fm.stringWidth(nName);
                int tx = Math.max(2, Math.min(pxw - tw - 4, nx - tw / 2));
                int ty = Math.max(12, topY);
                g.setColor(new Color(0, 0, 0, 175));
                g.fill(new RoundRectangle2D.Float(tx - 4, ty - 10, tw + 8, 13, 5, 5));
                g.setColor(new Color(253, 224, 71));
                g.drawString(nName, tx, ty);
            }
        }

        if (tmw == 0 || tmh == 0) {
            g.setColor(new Color(15, 23, 42, 200));
            g.fillRoundRect(pxw / 2 - 140, pxh / 2 - 24, 280, 48, 12, 12);
            g.setColor(new Color(226, 232, 240));
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            String msg = mapName + " (Chưa có tile_map_data)";
            FontMetrics fm = g.getFontMetrics();
            g.drawString(msg, (pxw - fm.stringWidth(msg)) / 2, pxh / 2 + 5);
        }

        g.dispose();

        BufferedImage output = world;
        if (targetWidth > 0 && targetWidth < pxw) {
            int outW = targetWidth;
            int outH = Math.max(54, Math.round(pxh * (outW / (float) pxw)));
            BufferedImage scaled = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_RGB);
            Graphics2D gs = scaled.createGraphics();
            gs.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            gs.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            gs.drawImage(world, 0, 0, outW, outH, null);
            gs.dispose();
            output = scaled;
        }

        byte[] png = encodePng(output);
        if (useCache && png.length > 0) {
            previewPngCache.put(cacheKey, png);
        }
        return png;
    }

    private static void drawTileFrame0(Graphics2D g, BufferedImage stripX2, int dx, int dy) {
        int fw = Math.min(48, stripX2.getWidth());
        int fh = Math.min(48, stripX2.getHeight());
        g.drawImage(stripX2, dx, dy, dx + TILE_SIZE, dy + TILE_SIZE, 0, 0, fw, fh, null);
    }

    private static void drawBgItemPass(Graphics2D g, List<int[]> entries, boolean foreground) {
        for (int passLayer = (foreground ? 3 : 0); passLayer <= (foreground ? 6 : 2); passLayer++) {
            for (int[] e : entries) {
                BgItemTpl tpl = bgItemTplCache.get(e[0]);
                if (tpl == null || tpl.layer != passLayer) continue;
                BufferedImage img = loadBgItemImageX2(tpl.imageId);
                if (img == null) continue;
                int w1 = Math.max(1, img.getWidth() / 2);
                int h1 = Math.max(1, img.getHeight() / 2);
                int drawX = e[1] * TILE_SIZE + tpl.dx;
                int drawY = e[2] * TILE_SIZE + tpl.dy;
                g.drawImage(img, drawX, drawY, w1, h1, null);
            }
        }
    }

    // =========================================================================
    // 8. HTTP ASSET DISPATCHER CHO /Api/MapAsset
    // =========================================================================
    public static AssetPayload resolveAsset(JsonObject q) {
        String type = WebAdminCodec.getStr(q, "type", "").trim().toLowerCase();
        switch (type) {
            case "tile": {
                int tileId = WebAdminCodec.getInt(q, "tile_id", -1);
                int idx = WebAdminCodec.getInt(q, "idx", -1);
                if (tileId <= 0 || tileId > 200 || idx <= 0 || idx > 255) return null;
                File f = new File("data/res/x2/" + tileId + "$" + idx);
                if (!f.isFile()) return null;
                try {
                    return new AssetPayload("image/png", "public, max-age=86400", Files.readAllBytes(f.toPath()));
                } catch (Exception e) {
                    return null;
                }
            }
            case "bg_layer": {
                String name = WebAdminCodec.getStr(q, "name", "").trim();
                if (!SAFE_RES_NAME.matcher(name).matches()) return null;
                File f = new File("data/res/x2/" + name);
                if (!f.isFile()) return null;
                try {
                    return new AssetPayload("image/png", "public, max-age=86400", Files.readAllBytes(f.toPath()));
                } catch (Exception e) {
                    return null;
                }
            }
            case "bg_item": {
                int imgId = WebAdminCodec.getInt(q, "img", -1);
                if (imgId < 0) return null;
                File f = resolveBgItemFile(imgId);
                if (f == null) return null;
                try {
                    return new AssetPayload("image/png", "public, max-age=86400", Files.readAllBytes(f.toPath()));
                } catch (Exception e) {
                    return null;
                }
            }
            case "mob": {
                int mobId = WebAdminCodec.getInt(q, "id", -1);
                AssembledSprite sp = getMobSprite(mobId);
                if (sp == null || sp.pngBytes.length == 0) return null;
                return new AssetPayload("image/png", "public, max-age=86400", sp.pngBytes);
            }
            case "npc_stand": {
                int npcId = WebAdminCodec.getInt(q, "id", -1);
                AssembledSprite sp = getNpcSprite(npcId);
                if (sp == null || sp.pngBytes.length == 0) return null;
                return new AssetPayload("image/png", "public, max-age=3600", sp.pngBytes);
            }
            case "preview": {
                int mapId = WebAdminCodec.getInt(q, "id", -1);
                if (mapId < 0) return null;
                boolean full = WebAdminCodec.getBool(q, "full", false);
                int w = full ? 0 : Math.max(120, Math.min(1280, WebAdminCodec.getInt(q, "w", 320)));
                byte[] png = renderMapScenePng(mapId, w);
                if (png == null || png.length == 0) return null;
                return new AssetPayload("image/png", "public, max-age=120", png);
            }
            default:
                return null;
        }
    }
}
