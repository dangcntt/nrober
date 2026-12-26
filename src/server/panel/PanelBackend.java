package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminApiHandler;
import server.webadmin.WebAdminCodec;
import server.webadmin.WebAdminServer;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Cầu nối trực tiếp trong bộ nhớ giữa giao diện Java Swing và Backend API (WebAdminApiHandler / WebAdminGameOps).
 * - Không mở HTTP server, không mở cổng mạng, không nạp WebKit/JavaFX.
 * - Quản lý 1 luồng nền duy nhất + bộ đệm Icon LRU giới hạn tối đa 220 icon (< 1.5 MB RAM).
 */
public final class PanelBackend {

    private static final int MAX_ICON_CACHE = 220;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ControlPanel-SwingWorker");
        t.setDaemon(true);
        return t;
    });

    private static final Map<String, ImageIcon> ICON_LRU = Collections.synchronizedMap(
            new LinkedHashMap<String, ImageIcon>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ImageIcon> eldest) {
                    return size() > MAX_ICON_CACHE;
                }
            }
    );

    private static volatile boolean templatesLoaded = false;
    private static volatile List<JsonObject> cachedOptions = Collections.emptyList();
    private static volatile Map<Integer, String> cachedOptionMap = Collections.emptyMap();
    private static volatile List<JsonObject> cachedNpcs = Collections.emptyList();
    private static volatile List<JsonObject> cachedMobs = Collections.emptyList();
    private static volatile List<JsonObject> cachedTasks = Collections.emptyList();
    private static volatile List<JsonObject> cachedSideTasks = Collections.emptyList();
    private static volatile List<JsonObject> cachedClanTasks = Collections.emptyList();
    private static volatile List<JsonObject> cachedClans = Collections.emptyList();
    private static volatile List<JsonObject> cachedBadges = Collections.emptyList();

    private PanelBackend() {
    }

    public static JsonObject get(String action, JsonObject params) {
        return WebAdminApiHandler.execute("GET", action, params != null ? params : new JsonObject(), -1, "Console Admin", new int[1]);
    }

    public static JsonObject get(String action) {
        return get(action, new JsonObject());
    }

    public static JsonObject post(String action, JsonObject body) {
        return WebAdminApiHandler.execute("POST", action, body != null ? body : new JsonObject(), -1, "Console Admin", new int[1]);
    }

    public static boolean isOk(JsonObject res) {
        return res != null && "success".equalsIgnoreCase(WebAdminCodec.getStr(res, "status", ""));
    }

    public static String msg(JsonObject res, String fallback) {
        if (res == null) return fallback;
        String m = WebAdminCodec.getStr(res, "message", "");
        return m.isEmpty() ? fallback : m;
    }

    public static void runAsync(Runnable backgroundTask) {
        WORKER.submit(() -> {
            try {
                backgroundTask.run();
            } catch (Throwable t) {
                t.printStackTrace();
            }
        });
    }

    public static void callAsync(String method, String action, JsonObject params,
                                 Consumer<JsonObject> onSuccess, Consumer<String> onError) {
        runAsync(() -> {
            try {
                JsonObject res = "POST".equalsIgnoreCase(method) ? post(action, params) : get(action, params);
                if (isOk(res)) {
                    if (onSuccess != null) {
                        SwingUtilities.invokeLater(() -> onSuccess.accept(res));
                    }
                } else {
                    String err = msg(res, "Thao tác không thành công.");
                    if (onError != null) {
                        SwingUtilities.invokeLater(() -> onError.accept(err));
                    }
                }
            } catch (Throwable t) {
                String err = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                if (onError != null) {
                    SwingUtilities.invokeLater(() -> onError.accept(err));
                }
            }
        });
    }

    public static <T> void callAsyncPrepared(String method, String action, JsonObject params,
                                             Function<JsonObject, T> prepareOnWorker,
                                             Consumer<T> onSuccess, Consumer<String> onError) {
        runAsync(() -> {
            try {
                JsonObject res = "POST".equalsIgnoreCase(method) ? post(action, params) : get(action, params);
                if (isOk(res)) {
                    T prepared = prepareOnWorker != null ? prepareOnWorker.apply(res) : null;
                    if (onSuccess != null) {
                        SwingUtilities.invokeLater(() -> onSuccess.accept(prepared));
                    }
                } else {
                    String err = msg(res, "Thao tác không thành công.");
                    if (onError != null) {
                        SwingUtilities.invokeLater(() -> onError.accept(err));
                    }
                }
            } catch (Throwable t) {
                String err = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                if (onError != null) {
                    SwingUtilities.invokeLater(() -> onError.accept(err));
                }
            }
        });
    }

    public static void preloadIconIds(Iterable<Integer> iconIds, int size, Runnable onDoneEdt) {
        if (iconIds == null) return;
        List<Integer> snapshot = new ArrayList<>();
        for (Integer id : iconIds) {
            if (id != null && id > 0) snapshot.add(id);
        }
        if (snapshot.isEmpty()) return;
        runAsync(() -> {
            for (Integer id : snapshot) {
                loadIconById(id, size);
            }
            if (onDoneEdt != null) {
                SwingUtilities.invokeLater(onDoneEdt);
            }
        });
    }

    public static synchronized void ensureTemplatesLoaded() {
        if (templatesLoaded) return;
        try {
            JsonObject res = get("lookup_templates");
            if (!isOk(res)) return;
            cachedOptions = toList(res.getAsJsonArray("options"));
            Map<Integer, String> om = new HashMap<>();
            for (JsonObject o : cachedOptions) {
                om.put(WebAdminCodec.getInt(o, "id", 0), WebAdminCodec.getStr(o, "NAME", ""));
            }
            cachedOptionMap = om;
            cachedNpcs = toList(res.getAsJsonArray("npcs"));
            cachedMobs = toList(res.getAsJsonArray("mobs"));
            cachedTasks = toList(res.getAsJsonArray("tasks"));
            cachedSideTasks = toList(res.getAsJsonArray("side_tasks"));
            cachedClanTasks = toList(res.getAsJsonArray("clan_tasks"));
            cachedClans = toList(res.getAsJsonArray("clans"));
            cachedBadges = toList(res.getAsJsonArray("badges"));
            templatesLoaded = true;
        } catch (Throwable ignored) {
        }
    }

    public static void invalidateTemplates() {
        templatesLoaded = false;
    }

    public static List<JsonObject> getOptions() {
        ensureTemplatesLoaded();
        return cachedOptions;
    }

    public static Map<Integer, String> getOptionMap() {
        ensureTemplatesLoaded();
        return cachedOptionMap;
    }

    public static String formatOption(int optId, int param) {
        String tpl = getOptionMap().getOrDefault(optId, "Option #" + optId);
        return WebAdminCodec.formatOptionName(tpl, param);
    }

    public static List<JsonObject> getNpcs() { ensureTemplatesLoaded(); return cachedNpcs; }
    public static List<JsonObject> getMobs() { ensureTemplatesLoaded(); return cachedMobs; }
    public static List<JsonObject> getTasks() { ensureTemplatesLoaded(); return cachedTasks; }
    public static List<JsonObject> getSideTasks() { ensureTemplatesLoaded(); return cachedSideTasks; }
    public static List<JsonObject> getClanTasks() { ensureTemplatesLoaded(); return cachedClanTasks; }
    public static List<JsonObject> getClans() { ensureTemplatesLoaded(); return cachedClans; }
    public static List<JsonObject> getBadges() { ensureTemplatesLoaded(); return cachedBadges; }

    public static List<JsonObject> toList(JsonArray arr) {
        List<JsonObject> out = new ArrayList<>();
        if (arr != null) {
            for (int i = 0; i < arr.size(); i++) {
                JsonElement el = arr.get(i);
                if (el != null && el.isJsonObject()) {
                    out.add(el.getAsJsonObject());
                }
            }
        }
        return out;
    }

    // =========================================================================
    // BOUNDED LRU GAME ICON LOADER (< 1.5 MB RAM)
    // =========================================================================
    public static ImageIcon getCachedIconById(int iconId, int size) {
        if (iconId <= 0) {
            return placeholderIcon(iconId >= 0 ? String.valueOf(iconId) : "?", size);
        }
        String key = "id:" + iconId + ":" + size;
        synchronized (ICON_LRU) {
            return ICON_LRU.get(key);
        }
    }

    public static ImageIcon loadIconById(int iconId, int size) {
        if (iconId <= 0) {
            return placeholderIcon(iconId >= 0 ? String.valueOf(iconId) : "?", size);
        }
        String key = "id:" + iconId + ":" + size;
        synchronized (ICON_LRU) {
            ImageIcon cached = ICON_LRU.get(key);
            if (cached != null) return cached;
        }

        File f = WebAdminServer.gI().resolveIconFile(iconId);
        ImageIcon icon = loadScaledPng(f, size, String.valueOf(iconId));
        synchronized (ICON_LRU) {
            ImageIcon existing = ICON_LRU.get(key);
            if (existing != null) return existing;
            ICON_LRU.put(key, icon);
            return icon;
        }
    }

    public static ImageIcon loadIconByHead(int headId, int size) {
        int ic = WebAdminServer.gI().resolveHeadIconId(headId);
        return ic > 0 ? loadIconById(ic, size) : placeholderIcon("H" + headId, size);
    }

    public static ImageIcon loadIconByItem(int itemId, int size) {
        int ic = WebAdminServer.gI().resolveItemIconId(itemId);
        return ic > 0 ? loadIconById(ic, size) : placeholderIcon("#" + itemId, size);
    }

    public static ImageIcon loadIconByNpc(int npcId, int avatar, int head, int size) {
        int ic = WebAdminServer.gI().resolveNpcIconId(npcId, avatar, head);
        return ic > 0 ? loadIconById(ic, size) : placeholderIcon("N" + npcId, size);
    }

    public static ImageIcon loadIconByFlag(int flagId, int flagIconId, int size) {
        int ic = flagIconId > 0 ? flagIconId : WebAdminServer.gI().resolveFlagIconId(flagId);
        return ic > 0 ? loadIconById(ic, size) : placeholderIcon("F" + flagId, size);
    }

    public static void clearIconMemory() {
        synchronized (ICON_LRU) {
            ICON_LRU.clear();
        }
    }

    private static ImageIcon loadScaledPng(File file, int size, String fallbackLabel) {
        if (file != null && file.isFile()) {
            try {
                BufferedImage src = ImageIO.read(file);
                if (src != null && src.getWidth() > 0 && src.getHeight() > 0) {
                    int w = src.getWidth();
                    int h = src.getHeight();
                    double scale = Math.min((double) size / w, (double) size / h);
                    int dw = Math.max(1, (int) Math.round(w * scale));
                    int dh = Math.max(1, (int) Math.round(h * scale));
                    BufferedImage dst = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = dst.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(src, (size - dw) / 2, (size - dh) / 2, dw, dh, null);
                    g.dispose();
                    return new ImageIcon(dst);
                }
            } catch (Exception ignored) {
            }
        }
        return placeholderIcon(fallbackLabel, size);
    }

    private static ImageIcon placeholderIcon(String text, int size) {
        String key = "ph:" + text + ":" + size;
        synchronized (ICON_LRU) {
            ImageIcon cached = ICON_LRU.get(key);
            if (cached != null) return cached;
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x1E2430));
        g.fillRoundRect(0, 0, size - 1, size - 1, 6, 6);
        g.setColor(new Color(0x343C4E));
        g.drawRoundRect(0, 0, size - 1, size - 1, 6, 6);
        g.setColor(new Color(0x8C96AA));
        g.setFont(new Font("Consolas", Font.BOLD, Math.max(8, size / 3)));
        String s = text != null ? text : "?";
        if (s.length() > 4) s = s.substring(0, 4);
        int sw = g.getFontMetrics().stringWidth(s);
        int sh = g.getFontMetrics().getAscent();
        g.drawString(s, (size - sw) / 2, (size + sh) / 2 - 2);
        g.dispose();
        ImageIcon icon = new ImageIcon(img);
        synchronized (ICON_LRU) {
            ImageIcon existing = ICON_LRU.get(key);
            if (existing != null) return existing;
            ICON_LRU.put(key, icon);
            return icon;
        }
    }

    public static Image loadBearLogoImage() {
        File[] candidates = {
                new File("bearlogo.png"),
                new File("src/icon/bearlogo.png"),
                new File("icon/bearlogo.png")
        };
        for (File f : candidates) {
            if (f.isFile()) {
                try {
                    BufferedImage img = ImageIO.read(f);
                    if (img != null) return img;
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }
}
