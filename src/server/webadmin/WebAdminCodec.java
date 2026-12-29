package server.webadmin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import event.EventManager;
import server.PanelQuanLy;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Codec chuyển đổi dữ liệu JSON của PlayerDAO / EventManager / Maintenance cho Web Admin.
 */
public final class WebAdminCodec {

    public static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Object LOG_LOCK = new Object();
    private static final String LOG_FILE = "panel/logs/admin_activity.jsonl";
    private static volatile long iconCacheEpoch = 1L;

    private WebAdminCodec() {
    }

    public static void bumpIconCacheEpoch() {
        iconCacheEpoch++;
    }

    public static long getIconCacheEpoch() {
        return iconCacheEpoch;
    }

    public static int readConfiguredGamePort() {
        File cfgFile = new File("Config.properties");
        if (cfgFile.isFile()) {
            Properties p = new Properties();
            try (FileInputStream fis = new FileInputStream(cfgFile)) {
                p.load(fis);
                String raw = p.getProperty("server.port");
                if (raw != null && !raw.trim().isEmpty()) {
                    return Integer.parseInt(raw.trim());
                }
            } catch (Exception ignored) {
            }
        }
        return 14445;
    }

    public static JsonElement parseAny(String raw) {
        if (raw == null) {
            return null;
        }
        String t = raw.trim();
        if (t.isEmpty() || "null".equalsIgnoreCase(t)) {
            return null;
        }
        try {
            return new JsonParser().parse(t);
        } catch (Exception e) {
            return null;
        }
    }

    public static JsonArray parseArray(String raw) {
        JsonElement el = parseAny(raw);
        return (el != null && el.isJsonArray()) ? el.getAsJsonArray() : new JsonArray();
    }

    public static JsonObject parseObject(String raw) {
        JsonElement el = parseAny(raw);
        return (el != null && el.isJsonObject()) ? el.getAsJsonObject() : new JsonObject();
    }

    public static long asLong(JsonElement el, long def) {
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            if (el.isJsonPrimitive()) {
                if (el.getAsJsonPrimitive().isNumber()) {
                    return el.getAsLong();
                }
                if (el.getAsJsonPrimitive().isBoolean()) {
                    return el.getAsBoolean() ? 1L : 0L;
                }
                String s = el.getAsString().trim();
                if (s.isEmpty()) {
                    return def;
                }
                if (s.contains(".")) {
                    return (long) Double.parseDouble(s);
                }
                return Long.parseLong(s);
            }
        } catch (Exception ignored) {
        }
        return def;
    }

    public static int asInt(JsonElement el, int def) {
        long v = asLong(el, def);
        if (v > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        if (v < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return (int) v;
    }

    public static String asString(JsonElement el, String def) {
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            if (el.isJsonPrimitive()) {
                return el.getAsString();
            }
            return GSON.toJson(el);
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean asBool(JsonElement el, boolean def) {
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            if (el.isJsonPrimitive()) {
                if (el.getAsJsonPrimitive().isBoolean()) {
                    return el.getAsBoolean();
                }
                if (el.getAsJsonPrimitive().isNumber()) {
                    return el.getAsLong() != 0;
                }
                String s = el.getAsString().trim().toLowerCase();
                if ("true".equals(s) || "1".equals(s) || "yes".equals(s) || "on".equals(s)) {
                    return true;
                }
                if ("false".equals(s) || "0".equals(s) || "no".equals(s) || "off".equals(s) || s.isEmpty()) {
                    return false;
                }
            }
        } catch (Exception ignored) {
        }
        return def;
    }

    public static long getLong(JsonObject obj, String key, long def) {
        return (obj != null && obj.has(key)) ? asLong(obj.get(key), def) : def;
    }

    public static int getInt(JsonObject obj, String key, int def) {
        return (obj != null && obj.has(key)) ? asInt(obj.get(key), def) : def;
    }

    public static String getStr(JsonObject obj, String key, String def) {
        return (obj != null && obj.has(key)) ? asString(obj.get(key), def) : def;
    }

    public static boolean getBool(JsonObject obj, String key, boolean def) {
        return (obj != null && obj.has(key)) ? asBool(obj.get(key), def) : def;
    }

    private static JsonElement arrElem(JsonArray arr, int index) {
        return (arr != null && index >= 0 && index < arr.size()) ? arr.get(index) : null;
    }

    // =========================================================================
    // 1. INVENTORY: [gold, gem, ruby, coupon, event]
    // =========================================================================
    public static JsonObject decodeInventory(String raw) {
        JsonArray arr = parseArray(raw);
        JsonObject out = new JsonObject();
        out.addProperty("gold", asLong(arrElem(arr, 0), 0L));
        out.addProperty("gem", asInt(arrElem(arr, 1), 0));
        out.addProperty("ruby", asInt(arrElem(arr, 2), 0));
        out.addProperty("coupon", asInt(arrElem(arr, 3), 0));
        out.addProperty("event", asInt(arrElem(arr, 4), 0));
        return out;
    }

    public static String encodeInventory(JsonObject inv, String existingRaw) {
        JsonArray base = parseArray(existingRaw);
        JsonArray out = new JsonArray();
        out.add(getLong(inv, "gold", asLong(arrElem(base, 0), 0L)));
        out.add(getInt(inv, "gem", asInt(arrElem(base, 1), 0)));
        out.add(getInt(inv, "ruby", asInt(arrElem(base, 2), 0)));
        out.add(getInt(inv, "coupon", asInt(arrElem(base, 3), 0)));
        out.add(getInt(inv, "event", asInt(arrElem(base, 4), 0)));
        for (int i = 5; i < base.size(); i++) {
            out.add(base.get(i));
        }
        return GSON.toJson(out);
    }

    // =========================================================================
    // 2. POINT: [0:limitPower, 1:power, 2:tiemNang, 3:stamina, 4:maxStamina,
    //            5:hpg, 6:mpg, 7:dameg, 8:defg, 9:critg, 10:critDragon, 11:nangDong, 12:hp, 13:mp]
    // =========================================================================
    public static JsonObject decodePoint(String raw) {
        JsonArray arr = parseArray(raw);
        long hpg = asLong(arrElem(arr, 5), 200L);
        long mpg = asLong(arrElem(arr, 6), 200L);
        JsonObject out = new JsonObject();
        out.addProperty("limit_power", asInt(arrElem(arr, 0), 0));
        out.addProperty("power", asLong(arrElem(arr, 1), 2000L));
        out.addProperty("tiem_nang", asLong(arrElem(arr, 2), 2000L));
        out.addProperty("stamina", asInt(arrElem(arr, 3), 1000));
        out.addProperty("max_stamina", asInt(arrElem(arr, 4), 1000));
        out.addProperty("hpg", hpg);
        out.addProperty("mpg", mpg);
        out.addProperty("dameg", asLong(arrElem(arr, 7), 15L));
        out.addProperty("defg", asInt(arrElem(arr, 8), 0));
        out.addProperty("critg", asInt(arrElem(arr, 9), 0));
        out.addProperty("crit_dragon", asInt(arrElem(arr, 10), 0));
        out.addProperty("nang_dong", asInt(arrElem(arr, 11), 0));
        out.addProperty("hp", asLong(arrElem(arr, 12), hpg));
        out.addProperty("mp", asLong(arrElem(arr, 13), mpg));
        return out;
    }

    public static String encodePoint(JsonObject pt, String existingRaw) {
        JsonArray base = parseArray(existingRaw);
        long hpg = getLong(pt, "hpg", asLong(arrElem(base, 5), 200L));
        long mpg = getLong(pt, "mpg", asLong(arrElem(base, 6), 200L));
        JsonArray out = new JsonArray();
        out.add(getInt(pt, "limit_power", asInt(arrElem(base, 0), 0)));
        out.add(getLong(pt, "power", asLong(arrElem(base, 1), 2000L)));
        out.add(getLong(pt, "tiem_nang", asLong(arrElem(base, 2), 2000L)));
        out.add(getInt(pt, "stamina", asInt(arrElem(base, 3), 1000)));
        out.add(getInt(pt, "max_stamina", asInt(arrElem(base, 4), 1000)));
        out.add(hpg);
        out.add(mpg);
        out.add(getLong(pt, "dameg", asLong(arrElem(base, 7), 15L)));
        out.add(getInt(pt, "defg", asInt(arrElem(base, 8), 0)));
        out.add(getInt(pt, "critg", asInt(arrElem(base, 9), 0)));
        out.add(getInt(pt, "crit_dragon", asInt(arrElem(base, 10), 0)));
        out.add(getInt(pt, "nang_dong", asInt(arrElem(base, 11), 0)));
        out.add(getLong(pt, "hp", hpg));
        out.add(getLong(pt, "mp", mpg));
        for (int i = 14; i < base.size(); i++) {
            out.add(base.get(i));
        }
        return GSON.toJson(out);
    }

    // =========================================================================
    // 3. ITEMS: items_body / items_bag / items_box
    // =========================================================================
    public static JsonArray decodeItems(String raw) {
        JsonArray outer = parseArray(raw);
        JsonArray slots = new JsonArray();
        long now = System.currentTimeMillis();

        for (int idx = 0; idx < outer.size(); idx++) {
            JsonElement entry = outer.get(idx);
            JsonArray itemArr;
            if (entry != null && entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
                itemArr = parseArray(entry.getAsString());
            } else if (entry != null && entry.isJsonArray()) {
                itemArr = entry.getAsJsonArray();
            } else {
                itemArr = new JsonArray();
            }

            int tempId = asInt(arrElem(itemArr, 0), -1);
            int qty = asInt(arrElem(itemArr, 1), 0);
            JsonElement optsRaw = arrElem(itemArr, 2);
            long createTime = asLong(arrElem(itemArr, 3), now);

            JsonArray optList;
            if (optsRaw != null && optsRaw.isJsonPrimitive() && optsRaw.getAsJsonPrimitive().isString()) {
                optList = parseArray(optsRaw.getAsString());
            } else if (optsRaw != null && optsRaw.isJsonArray()) {
                optList = optsRaw.getAsJsonArray();
            } else {
                optList = new JsonArray();
            }

            JsonArray options = new JsonArray();
            for (int j = 0; j < optList.size(); j++) {
                JsonElement o = optList.get(j);
                JsonElement parsed = (o != null && o.isJsonPrimitive() && o.getAsJsonPrimitive().isString())
                        ? parseAny(o.getAsString()) : o;
                if (parsed != null && parsed.isJsonObject()) {
                    JsonObject po = parsed.getAsJsonObject();
                    JsonObject pair = new JsonObject();
                    pair.addProperty("id", getInt(po, "id", 0));
                    pair.addProperty("param", getInt(po, "param", 0));
                    options.add(pair);
                } else if (parsed != null && parsed.isJsonArray()) {
                    JsonArray pa = parsed.getAsJsonArray();
                    if (pa.size() > 0) {
                        JsonObject pair = new JsonObject();
                        pair.addProperty("id", asInt(arrElem(pa, 0), 0));
                        pair.addProperty("param", asInt(arrElem(pa, 1), 0));
                        options.add(pair);
                    }
                }
            }

            if (tempId < 0 || qty <= 0) {
                tempId = -1;
                qty = 0;
                options = new JsonArray();
            }

            JsonObject slotObj = new JsonObject();
            slotObj.addProperty("slot", idx);
            slotObj.addProperty("id", tempId);
            slotObj.addProperty("quantity", qty);
            slotObj.add("options", options);
            slotObj.addProperty("create_time", createTime > 0 ? createTime : now);
            slots.add(slotObj);
        }
        return slots;
    }

    public static String encodeItems(JsonArray slots) {
        long now = System.currentTimeMillis();
        JsonArray outer = new JsonArray();
        if (slots != null) {
            for (int i = 0; i < slots.size(); i++) {
                JsonElement el = slots.get(i);
                JsonObject slot = (el != null && el.isJsonObject()) ? el.getAsJsonObject() : new JsonObject();
                int id = getInt(slot, "id", -1);
                int qty = getInt(slot, "quantity", 0);
                long ts = getLong(slot, "create_time", now);
                if (ts <= 0) {
                    ts = now;
                }

                JsonArray optEncoded = new JsonArray();
                if (id >= 0 && qty > 0 && slot.has("options") && slot.get("options").isJsonArray()) {
                    JsonArray opts = slot.getAsJsonArray("options");
                    for (int j = 0; j < opts.size(); j++) {
                        JsonElement oe = opts.get(j);
                        int oid = -1;
                        int param = 0;
                        if (oe != null && oe.isJsonObject()) {
                            oid = getInt(oe.getAsJsonObject(), "id", -1);
                            param = getInt(oe.getAsJsonObject(), "param", 0);
                        } else if (oe != null && oe.isJsonArray()) {
                            oid = asInt(arrElem(oe.getAsJsonArray(), 0), -1);
                            param = asInt(arrElem(oe.getAsJsonArray(), 1), 0);
                        }
                        if (oid >= 0) {
                            JsonArray p = new JsonArray();
                            p.add(oid);
                            p.add(param);
                            optEncoded.add(GSON.toJson(p));
                        }
                    }
                } else {
                    id = -1;
                    qty = 0;
                }

                JsonArray itemRow = new JsonArray();
                itemRow.add(id);
                itemRow.add(qty);
                itemRow.add(GSON.toJson(optEncoded));
                itemRow.add(ts);
                outer.add(GSON.toJson(itemRow));
            }
        }
        return GSON.toJson(outer);
    }

    public static long countItemInSlots(JsonArray slots, int targetItemId) {
        if (slots == null) {
            return 0L;
        }
        long sum = 0L;
        for (int i = 0; i < slots.size(); i++) {
            JsonElement el = slots.get(i);
            if (el != null && el.isJsonObject()) {
                JsonObject s = el.getAsJsonObject();
                int id = getInt(s, "id", -1);
                int qty = getInt(s, "quantity", 0);
                if (id == targetItemId && qty > 0) {
                    sum += qty;
                }
            }
        }
        return sum;
    }

    // =========================================================================
    // 4. PET: [infoStr, pointStr, bodyStr, skillStr]
    // =========================================================================
    public static JsonObject decodePet(String raw) {
        JsonArray petArr = parseArray(raw);
        JsonObject out = new JsonObject();
        if (petArr.size() < 2) {
            out.addProperty("has_pet", false);
            out.addProperty("type", 0);
            out.addProperty("gender", 0);
            out.addProperty("name", "$Đệ tử");
            out.addProperty("fusion_type", 0);
            out.addProperty("fusion_time", 0L);
            out.addProperty("status", 0);
            out.addProperty("limit_power", 0);
            out.addProperty("power", 2000L);
            out.addProperty("tiem_nang", 2000L);
            out.addProperty("stamina", 1000);
            out.addProperty("max_stamina", 1000);
            out.addProperty("hpg", 2000L);
            out.addProperty("mpg", 2000L);
            out.addProperty("dameg", 100L);
            out.addProperty("defg", 20);
            out.addProperty("critg", 2);
            return out;
        }

        JsonElement e0 = petArr.get(0);
        JsonElement e1 = petArr.get(1);
        JsonArray info = (e0 != null && e0.isJsonPrimitive() && e0.getAsJsonPrimitive().isString())
                ? parseArray(e0.getAsString()) : (e0 != null && e0.isJsonArray() ? e0.getAsJsonArray() : new JsonArray());
        JsonArray pt = (e1 != null && e1.isJsonPrimitive() && e1.getAsJsonPrimitive().isString())
                ? parseArray(e1.getAsString()) : (e1 != null && e1.isJsonArray() ? e1.getAsJsonArray() : new JsonArray());

        long hpg = asLong(arrElem(pt, 5), 2000L);
        long mpg = asLong(arrElem(pt, 6), 2000L);

        out.addProperty("has_pet", true);
        out.addProperty("type", asInt(arrElem(info, 0), 0));
        out.addProperty("gender", asInt(arrElem(info, 1), 0));
        out.addProperty("name", asString(arrElem(info, 2), "$Đệ tử"));
        out.addProperty("fusion_type", asInt(arrElem(info, 3), 0));
        out.addProperty("fusion_time", asLong(arrElem(info, 4), 0L));
        out.addProperty("status", asInt(arrElem(info, 5), 0));

        out.addProperty("limit_power", asInt(arrElem(pt, 0), 0));
        out.addProperty("power", asLong(arrElem(pt, 1), 2000L));
        out.addProperty("tiem_nang", asLong(arrElem(pt, 2), 2000L));
        out.addProperty("stamina", asInt(arrElem(pt, 3), 1000));
        out.addProperty("max_stamina", asInt(arrElem(pt, 4), 1000));
        out.addProperty("hpg", hpg);
        out.addProperty("mpg", mpg);
        out.addProperty("dameg", asLong(arrElem(pt, 7), 100L));
        out.addProperty("defg", asInt(arrElem(pt, 8), 20));
        out.addProperty("critg", asInt(arrElem(pt, 9), 0));
        out.addProperty("hp", asLong(arrElem(pt, 10), hpg));
        out.addProperty("mp", asLong(arrElem(pt, 11), mpg));
        return out;
    }

    public static String encodePet(JsonObject pet, String existingRaw) {
        if (pet == null || !getBool(pet, "has_pet", false)) {
            return "[]";
        }
        JsonArray existing = parseArray(existingRaw);
        int gender = Math.max(0, Math.min(2, getInt(pet, "gender", 0)));
        String petName = getStr(pet, "name", "$Đệ tử").trim();
        if (petName.isEmpty()) {
            petName = "$Đệ tử";
        }

        JsonArray info = new JsonArray();
        info.add(getInt(pet, "type", 0));
        info.add(gender);
        info.add(petName);
        info.add(getInt(pet, "fusion_type", 0));
        info.add(getLong(pet, "fusion_time", 0L));
        info.add(getInt(pet, "status", 0));

        long hpg = Math.max(1L, getLong(pet, "hpg", 2000L));
        long mpg = Math.max(1L, getLong(pet, "mpg", 2000L));
        JsonArray pt = new JsonArray();
        pt.add(getInt(pet, "limit_power", 0));
        pt.add(Math.max(0L, getLong(pet, "power", 2000L)));
        pt.add(Math.max(0L, getLong(pet, "tiem_nang", 2000L)));
        pt.add(Math.max(0, getInt(pet, "stamina", 1000)));
        pt.add(Math.max(1, getInt(pet, "max_stamina", 1000)));
        pt.add(hpg);
        pt.add(mpg);
        pt.add(Math.max(1L, getLong(pet, "dameg", 100L)));
        pt.add(Math.max(0, getInt(pet, "defg", 20)));
        pt.add(Math.max(0, getInt(pet, "critg", 0)));
        pt.add(Math.max(1L, getLong(pet, "hp", hpg)));
        pt.add(Math.max(1L, getLong(pet, "mp", mpg)));

        String petBody;
        JsonElement exBody = arrElem(existing, 2);
        if (exBody != null && exBody.isJsonPrimitive() && !exBody.getAsString().isEmpty()) {
            petBody = exBody.getAsString();
        } else {
            JsonArray emptySlots = new JsonArray();
            for (int i = 0; i < 8; i++) {
                JsonObject s = new JsonObject();
                s.addProperty("id", -1);
                s.addProperty("quantity", 0);
                s.add("options", new JsonArray());
                emptySlots.add(s);
            }
            petBody = encodeItems(emptySlots);
        }

        String petSkills;
        JsonElement exSkills = arrElem(existing, 3);
        if (exSkills != null && exSkills.isJsonPrimitive() && !exSkills.getAsString().isEmpty()) {
            petSkills = exSkills.getAsString();
        } else {
            int baseSkillId = (gender == 1) ? 2 : (gender == 2 ? 4 : 0);
            JsonArray skArr = new JsonArray();
            skArr.add("[" + baseSkillId + ",1,0,0]");
            skArr.add("[-1,0,0,0]");
            skArr.add("[-1,0,0,0]");
            skArr.add("[-1,0,0,0]");
            skArr.add("[-1,0,0,0]");
            petSkills = GSON.toJson(skArr);
        }

        JsonArray root = new JsonArray();
        root.add(GSON.toJson(info));
        root.add(GSON.toJson(pt));
        root.add(petBody);
        root.add(petSkills);
        return GSON.toJson(root);
    }

    // =========================================================================
    // 5. TASKS & PLAYER BADGES
    // =========================================================================
    public static JsonObject decodeTask(String raw) {
        JsonArray arr = parseArray(raw);
        JsonObject out = new JsonObject();
        out.addProperty("task_id", asInt(arrElem(arr, 0), 0));
        out.addProperty("index", asInt(arrElem(arr, 1), 0));
        out.addProperty("count", asInt(arrElem(arr, 2), 0));
        out.addProperty("last_time", asLong(arrElem(arr, 3), System.currentTimeMillis()));
        return out;
    }

    public static String encodeTask(JsonObject task, String existingRaw) {
        JsonArray base = parseArray(existingRaw);
        JsonArray out = new JsonArray();
        out.add(getInt(task, "task_id", asInt(arrElem(base, 0), 0)));
        out.add(getInt(task, "index", asInt(arrElem(base, 1), 0)));
        out.add(getInt(task, "count", asInt(arrElem(base, 2), 0)));
        out.add(getLong(task, "last_time", asLong(arrElem(base, 3), System.currentTimeMillis())));
        return GSON.toJson(out);
    }

    public static JsonObject decodeDailyTask(String raw) {
        JsonArray arr = parseArray(raw);
        JsonObject out = new JsonObject();
        out.addProperty("template_id", asInt(arrElem(arr, 0), -1));
        out.addProperty("received_time", asLong(arrElem(arr, 1), System.currentTimeMillis()));
        out.addProperty("count", asInt(arrElem(arr, 2), 0));
        out.addProperty("max_count", asInt(arrElem(arr, 3), 0));
        out.addProperty("left_task", asInt(arrElem(arr, 4), 20));
        out.addProperty("level", asInt(arrElem(arr, 5), 0));
        return out;
    }

    public static String encodeDailyTask(JsonObject t) {
        int tplId = getInt(t, "template_id", -1);
        JsonArray out = new JsonArray();
        if (tplId < 0) {
            out.add(-1);
            out.add(System.currentTimeMillis());
            out.add(0);
            out.add(0);
            out.add(Math.max(0, getInt(t, "left_task", 20)));
            out.add(0);
            return GSON.toJson(out);
        }
        out.add(tplId);
        out.add(System.currentTimeMillis());
        out.add(Math.max(0, getInt(t, "count", 0)));
        out.add(Math.max(1, getInt(t, "max_count", 10)));
        out.add(Math.max(0, getInt(t, "left_task", 20)));
        out.add(Math.max(0, Math.min(4, getInt(t, "level", 0))));
        return GSON.toJson(out);
    }

    public static JsonArray decodePlayerBadges(String raw) {
        JsonArray arr = parseArray(raw);
        JsonArray out = new JsonArray();
        long defExp = System.currentTimeMillis() + 30L * 86400_000L;
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject b = el.getAsJsonObject();
            int id = b.has("idBadGes") ? getInt(b, "idBadGes", -1) : getInt(b, "id", -1);
            if (id < 0) {
                continue;
            }
            JsonObject item = new JsonObject();
            item.addProperty("idBadGes", id);
            item.addProperty("timeofUseBadges", getLong(b, "timeofUseBadges", defExp));
            item.addProperty("isUse", getBool(b, "isUse", false));
            out.add(item);
        }
        return out;
    }

    public static String encodePlayerBadges(JsonArray badges) {
        JsonArray out = new JsonArray();
        long defExp = System.currentTimeMillis() + 30L * 86400_000L;
        if (badges != null) {
            for (int i = 0; i < badges.size(); i++) {
                JsonElement el = badges.get(i);
                if (el == null || !el.isJsonObject()) {
                    continue;
                }
                JsonObject b = el.getAsJsonObject();
                int id = b.has("idBadGes") ? getInt(b, "idBadGes", -1) : getInt(b, "id", -1);
                if (id < 0) {
                    continue;
                }
                JsonObject item = new JsonObject();
                item.addProperty("idBadGes", id);
                item.addProperty("timeofUseBadges", getLong(b, "timeofUseBadges", defExp));
                item.addProperty("isUse", getBool(b, "isUse", false));
                out.add(item);
            }
        }
        return GSON.toJson(out);
    }

    public static String formatOptionName(String templateName, int param) {
        if (templateName == null) {
            return "Option (" + param + ")";
        }
        if (templateName.contains("#")) {
            return templateName.replace("#", String.valueOf(param));
        }
        return templateName + " (" + param + ")";
    }

    // =========================================================================
    // 6. EVENT CONFIG (LIVE RUNTIME EventManager + event_config.properties)
    // =========================================================================
    public static Map<String, String[]> eventDefinitions() {
        Map<String, String[]> defs = new LinkedHashMap<>();
        // Nhóm 1: Lễ hội & Sự kiện mùa (12: 9 chính + 3 song song)
        defs.put("LUNNAR_NEW_YEAR", new String[]{
                "Tết Nguyên Đán",
                "Spawn NPC Đường Tăng (map 0) & 10 Boss Lân Con, đổi thưởng Lân Con tại Quy Lão Kame",
                "Mùa Xuân", "SEASONAL"});
        defs.put("INTERNATIONAL_WOMANS_DAY", new String[]{
                "Quốc Tế Phụ Nữ (8/3)",
                "Kích hoạt nạp dữ liệu & buff chỉ số sự kiện 8/3 từ bảng event (EventDAO)",
                "Tháng 3", "SEASONAL"});
        defs.put("HUNG_VUONG", new String[]{
                "Giỗ Tổ Hùng Vương",
                "10 Boss Thủy Tinh + Sơn Tinh, NPC Vua Hùng & Nồi Bánh (nấu bánh chưng/dầy, trồng dưa hấu)",
                "10/3 ÂL", "SEASONAL"});
        defs.put("SUMMER_EVENT", new String[]{
                "Sự Kiện Hè & Thiếu Nhi",
                "20 Boss Mặt Trời, NPC Xe Nước Mía & ChiChi, rơi Khúc mía (1612) & đua top Hè",
                "Mùa Hè", "SEASONAL"});
        defs.put("VU_LAN_FOOD_EVENT", new String[]{
                "Sự Kiện Vu Lan / Thức Ăn Thần Bill",
                "Rơi 5 món thức ăn (1798–1802) toàn map, đổi Phiếu ăn (1805) & Shop SHOP_SU_KIEN_VL tại Bill",
                "Vu Lan", "SEASONAL"});
        defs.put("TRUNG_THU", new String[]{
                "Trung Thu",
                "Boss Khỉ Đột, Nhật/Nguyệt Thần, Thỏ Đại Ca, Nồi Bánh Trung Thu & đổi quà VIP",
                "Rằm T8", "SEASONAL"});
        defs.put("HALLOWEEN", new String[]{
                "Halloween",
                "Spawn 10 Bí Ma, 10 Ma Trơi & 10 Dơi rơi Bí ngô Halloween (585)",
                "Tháng 10", "SEASONAL"});
        defs.put("CHRISTMAS", new String[]{
                "Giáng Sinh (Noel)",
                "Ông Già Noel, Goku Santa, ChiChi Tuần Lộc, Cây Thông Noel & phát Hộp quà (648)",
                "Tháng 12", "SEASONAL"});
        defs.put("VALENTINE_EVENT", new String[]{
                "Valentine / Gói Quà Socola & Hoa Hồng",
                "Cho phép gói Giấy màu (1505) -> Hộp đựng quà (1506), Socola & Hoa hồng -> Hộp quà 1510/1511",
                "14/02", "SEASONAL"});
        defs.put("KOL_QUEST_EVENT", new String[]{
                "Nhiệm Vụ KOL & Đổi Điểm Sự Kiện",
                "Menu KOL / KOL VIP & Shop Đổi Điểm tại Quy Lão Kame + rơi Cuốn chả giò (1778) ở Doanh Trại",
                "KOL", "SEASONAL"});
        defs.put("FREE_GEM_DAILY_EVENT", new String[]{
                "Đánh Quái Nhận Ngọc Xanh Hằng Ngày",
                "Rơi 2 Ngọc xanh khi hạ quái đầu tiên mỗi ngày + thông báo phúc lợi lúc đăng nhập",
                "Hằng Ngày", "SEASONAL"});
        defs.put("TOP_UP", new String[]{
                "Đua Top Nạp",
                "Sự kiện tích lũy nạp thẻ và bảng xếp hạng cống hiến máy chủ (bật song song)",
                "Đua Top", "SEASONAL"});

        // Nhóm 2: Sự kiện khung giờ & Hoạt động In-Game (10)
        defs.put("BLACK_BALL_WAR", new String[]{
                "Ngọc Rồng Sao Đen (20h–21h)",
                "Mở/đóng đại chiến Ngọc Rồng Sao Đen tại Rồng Omega",
                "20h–21h", "ACTIVITY"});
        defs.put("MABU_12H_EVENT", new String[]{
                "Đại Chiến Ma Bư 12h (12h–13h)",
                "Mở/đóng sự kiện đuổi theo Babiday & Ma Bư khung 12h tại NPC Osin",
                "12h–13h", "ACTIVITY"});
        defs.put("MABU_14H_EVENT", new String[]{
                "Ma Bư 14h / Lãnh Địa Ma Bư 2H (14h–15h)",
                "Mở/đóng sự kiện Ma Bư thoát vỏ bọc khung 14h tại NPC Osin",
                "14h–15h", "ACTIVITY"});
        defs.put("GOLDEN_FRIEZA_21H", new String[]{
                "Fide Vàng 21h (21h–22h)",
                "Mở/đóng Boss Golden Frieza khung 21h",
                "21h–22h", "ACTIVITY"});
        defs.put("HIRUDEGARN_EVENT", new String[]{
                "Ác Quỷ Hirudegarn (Tapion)",
                "Mở/đóng dịch chuyển tới map 126 săn BigBoss Hirudegarn (15h & 22h)",
                "15h / 22h", "ACTIVITY"});
        defs.put("NGOC_RONG_NAMEC", new String[]{
                "Ngọc Rồng Namek",
                "Bật/tắt săn 7 viên Ngọc Rồng Namek (tắt sẽ thu hồi ngọc ngay)",
                "Namek", "ACTIVITY"});
        defs.put("SHENRON_EVENT", new String[]{
                "Triệu Hồi Rồng Băng / Rồng Sự Kiện",
                "Cho phép triệu hồi Rồng Băng từ bộ Ngọc Rồng Băng 1–7 Sao (925–931)",
                "Rồng Thần", "ACTIVITY"});
        defs.put("MARTIAL_ARTS_TOURNAMENT", new String[]{
                "Đại Hội Võ Thuật Thế Giới",
                "Bật/tắt đăng ký & mở các giải đấu tại Ghi Danh",
                "ĐHVT", "ACTIVITY"});
        defs.put("MINIGAME_LUCKY", new String[]{
                "Mini-Game Lý Tiểu Nương",
                "Bật/tắt Kéo Búa Bao, Con Số May Mắn & Chọn Ai Đây tại Lý Tiểu Nương (map 5)",
                "Mini-Game", "ACTIVITY"});
        defs.put("MINI_BOSS_EVENT", new String[]{
                "Boss Mini Sự Kiện (Ăn Trộm / Ở Dơ / Sói)",
                "Bật/tắt 5 Boss Ăn Trộm, 5 Boss Ở Dơ & 2 Boss Sói Hẹc Quyn",
                "Boss Mini", "ACTIVITY"});
        defs.put("FEATURE_NEW_FEATURES_ADMIN_ONLY", new String[]{
                "Khóa Tất Cả Tính Năng Mới (Chỉ Admin Thấy)",
                "Công tắc tổng: BẬT = chỉ Admin thấy/dùng toàn bộ tính năng Sprint 5–9, map mới, lệnh test & bài viết hướng dẫn (#123,#131,#133–135). Riêng Tủ Hào Quang luôn mở cho mọi người.",
                "Khóa Tổng", "FEATURE"});
        defs.put("FEATURE_NEW_MAPS_ADMIN_ONLY", new String[]{
                "Khóa 5 Bản Đồ Mới (193/195/196/197/200) — Chỉ Admin",
                "Chỉ cho phép Admin vào Vũ Trụ 6 (193/197/200) và Địa Ngục / Lâu Đài Ma Vương (195/196) để kiểm thử",
                "Admin Test", "FEATURE"});
        defs.put("FEATURE_UPGRADE_PLUS_10", new String[]{
                "Nâng Cấp Trang Bị +10 (Đá Cấp 10)",
                "Mở khóa ép trang bị +9 lên +10 bằng 5 Đá nâng cấp +10 (1960) + 2 Đá bảo vệ và bật rơi Đá +10 ở Boss endgame / map cao",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_NEW_MAPS_193_200", new String[]{
                "3 Bản Đồ Mới (193/197/200) & 4 Siêu Boss",
                "Mở khóa cổng Vũ Trụ 6 (map 193/197/200) tại Goku SSJ/Whis (yêu cầu 15 tỷ SM) và spawn 4 Siêu Boss (bài #123)",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_MAP_197_OXY", new String[]{
                "Cơ Chế Oxy Map 197 (Vực Băng Ma Giới)",
                "Trừ Oxy mỗi 3s dưới vực, hồi khi bay lên bệ cao hoặc dùng Bình Oxy Ma Giới (1993)",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_MAPS_195_196", new String[]{
                "2 Bản Đồ Mở Rộng (195/196) — Địa Ngục & Lâu Đài Ma Vương",
                "Mở cổng Goku SSJ / Whis sang Map 195 (Toppo, Janemba, Frostbite, Snowy) và Map 196 (Thây ma, MEZ, GOZ)",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_BT4", new String[]{
                "Bông Tai Porata Cấp 4 (1930) & Khóa Chỉ Số (1932)",
                "Mở nâng cấp BT3->BT4 tại Bà Hạt Mít và bật rơi Mảnh vỡ BT4 / Khóa chỉ số tại Song Boss Map 200",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_BT5", new String[]{
                "Bông Tai Porata Cấp 5 Mẫu C (1933) & Khóa 2 Dòng (1935)",
                "Mở nâng cấp BT4->BT5 Bạch Kim Thánh Quang (+15% hợp thể, Aura Thiên Sứ 3 lớp) & rơi Mảnh vỡ BT5 / Khóa 2 dòng tại Map 200",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_DAI_THIEN_SU", new String[]{
                "Trang Bị Đại Thiên Sứ (1940–1954)",
                "Mở chế tạo 15 món ĐTS (+15% chỉ số Thiên Sứ) tại Whis và bật rơi Mảnh ĐTS (1955–1959) tại Map 200",
                "Tính năng", "FEATURE"});
        defs.put("FEATURE_BATTLE_PASS", new String[]{
                "Hộ Chiếu Chiến Binh (Battle Pass 30 Ngày)",
                "Mở mùa Battle Pass 30 mốc (FREE/VIP bằng vé 1835) và đồng bộ XP/phần thưởng qua hộp thư hợp nhất",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_BOSS_RADAR", new String[]{
                "Radar Săn Boss Trực Tuyến",
                "Mở trang Web/API theo dõi trạng thái Boss theo thời gian thực",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_CMD120_EXT", new String[]{
                "Mở Rộng Giao Thức CMD 120 (Sub 4–6)",
                "Bật các gói mở rộng cmd 120 sub 4–6 cho tính năng mới (tắt khi client chưa đồng bộ)",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_DAILY_CHECKIN", new String[]{
                "Điểm Danh 30 Ngày",
                "Bật điểm danh hàng ngày/chuỗi thưởng 7–30 ngày đồng bộ Web & Game",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_ENDLESS_TOWER", new String[]{
                "Tháp Vô Tận 100 Tầng (Solo/Party)",
                "Mở sảnh chờ map 167, tầng thường 169–172 và đài Boss 173 (BXH tuần & huy hiệu #20/#21)",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_FLAG_SCHEDULER", new String[]{
                "Lập Lịch Bật/Tắt Cờ Tự Động",
                "Cho phép scheduler tự động đổi cờ từ bảng feature_flag_schedule theo thời gian thực",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_LUCKY_WHEEL", new String[]{
                "Vòng Quay May Mắn Minh Bạch",
                "Mở vòng quay CSPRNG trên Web Portal kèm bảo hiểm Pity lượt 50",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_OPS_WEBHOOK", new String[]{
                "Cảnh Báo Vận Hành (Ops Webhook)",
                "Bật gửi cảnh báo bất thường/bảo mật qua webhook nền (daemon)",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_RETENTION_HUB", new String[]{
                "Trung Tâm Retention & Bảo Hiểm SKH",
                "Bật Hub nhiệm vụ ngày/tuần, mời bạn bè và theo dõi Pity rương SKH",
                "Sprint 6", "FEATURE"});
        defs.put("FEATURE_CLAN_WAR", new String[]{
                "Bang Chiến Liên Kênh (Maps 186–188)",
                "Tranh đoạt 3 lãnh địa Trái Đất/Namếc/Xayda và Thủ Vệ Lãnh Địa (-987); cần đủ tile_map_data trước khi bật",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_CODEX", new String[]{
                "Sổ Tay Sưu Tầm (Codex)",
                "Mở khóa theo dõi sưu tầm quái/boss/cải trang/radar và đổi thưởng mốc Xu Sưu Tập (1977)",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_GUILD_BOSS", new String[]{
                "Boss Bang Hội 7 Ngày",
                "Mở Boss Bang 7 giai đoạn (BossID -980..-986) máu nhiều thanh BIGINT và thưởng đóng góp tuần",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_SEASONAL_PVP", new String[]{
                "Siêu Hạng 2.0 (PvP ELO Mùa Giải)",
                "Bật tính điểm ELO mùa giải, cân bằng PvP riêng (giảm 50% crit SKH, trần 25% HP) và huy hiệu #25–#27",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_WORLD_BOSS_COOP", new String[]{
                "Đại Chiến World Boss Liên Khu",
                "Mở sự kiện World Boss Co-Op scale theo số người online (2.0B/player, 9 khiên pha) thưởng rương 1968–1971",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_COMEBACK_BOOST", new String[]{
                "Phúc Lợi Chiến Binh Trở Về (Comeback)",
                "Tự động tặng Hộp Trở Về (1972/1973, khóa opt 30) cho người chơi nghỉ >= 7 hoặc >= 14 ngày",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_TRIVIA_EVENT", new String[]{
                "Đố Vui Vũ Trụ (Trivia Event)",
                "Mở minigame câu hỏi kiến thức Dragon Ball phi lạm phát, thưởng Vé Học Giả (1975) và huy hiệu #33",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_EVENT_ENGINE_V2", new String[]{
                "Event Engine 2.0 (Config-Driven DB)",
                "Chuyển đọc sự kiện, luật rơi đồ basis-point, NPC override, cửa hàng & mốc thưởng sang 8 bảng động",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_WEEKLY_MINI_EVENTS", new String[]{
                "Mini-Event Xoay Vòng Hàng Tuần",
                "Bật lịch xoay vòng 7 mini-event (x2 TNSM, Đua Tháp, Bang Chiến, Chợ Đen, World Boss, Trivia, Co-Op)",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_EVENT_AUTO_POSTS", new String[]{
                "Tự Động Đồng Bộ Bài Viết Sự Kiện",
                "Cho phép EventEngineV2 tự ẩn/hiện & ghim bài hướng dẫn từ event_definitions.forum_post_id (bảo vệ #123–#128)",
                "Sprint 7", "FEATURE"});
        defs.put("FEATURE_BLACK_MARKET", new String[]{
                "Chợ Đen Cuối Tuần (Black Market)",
                "Mở cửa Thứ 6 (18:00) → Chủ Nhật (23:59) với tồn kho giới hạn, hỗ trợ Vàng thô, Thỏi vàng, Ngọc xanh & Hồng ngọc (opt 30)",
                "Sprint 8", "FEATURE"});
        defs.put("FEATURE_ASCENSION", new String[]{
                "Chuyển Sinh CS1–CS5 & Bảng Thiên Phú",
                "Cho phép người chơi đạt 120B SM chuyển sinh CS1–CS5 theo lịch S2b (5/12/25/45/75B vàng thô), nhận 20 điểm Thiên Phú & huy hiệu #28",
                "Sprint 8", "FEATURE"});
        defs.put("FEATURE_PET_2_0", new String[]{
                "Đệ Tử 2.0 (Tiến Hóa, Duyên Phận & Ô 7–8)",
                "Mở 3 bậc tiến hóa (40/100/200 TV), mở ô trang bị 7–8 (1924–1929), duyên phận Lv1–10 (cap 500/ngày) & thức tỉnh chiêu 5",
                "Sprint 8", "FEATURE"});
        defs.put("FEATURE_NEWBIE_7DAY", new String[]{
                "Hành Trình Tân Thủ 7 Ngày",
                "Mở chuỗi điểm danh & mốc sức mạnh D1–D7 đến 15B SM (0 TV 457, khóa opt 30, giới hạn 3 acc/IP/30 ngày, huy hiệu #35)",
                "Sprint 9", "FEATURE"});
        defs.put("FEATURE_MENTOR_SYSTEM", new String[]{
                "Hệ Thống Sư Đồ",
                "Sư phụ >= 15B SM dẫn dắt đệ tử < 1.5B SM, nhiệm vụ tuần & thưởng tốt nghiệp (1982–1983, huy hiệu #36, chống tự nhận đệ tử)",
                "Sprint 9", "FEATURE"});
        defs.put("FEATURE_VIP_MILESTONES", new String[]{
                "Mốc VIP Hào Quang Phi-P2W",
                "Mở 6 mốc tích lũy 100K → 5M VND tập trung ngoại trang, mở túi (<=120 ô) & tự nhặt (1984–1988, huy hiệu #37–#40, 0 TV)",
                "Sprint 9", "FEATURE"});
        defs.put("FEATURE_GIFTCODE_CAMPAIGN", new String[]{
                "GiftCode Chiến Dịch & Cohort",
                "Kích hoạt hệ thống giftcode theo chiến dịch, nhóm đối tượng (NEWBIE/COMEBACK/EVENT/KOL), giới hạn IP & kiểm duyệt S2b",
                "Sprint 9", "FEATURE"});
        defs.put("FEATURE_CRAFTING_2_0", new String[]{
                "Chế Tạo 2.0 (Bảo Hiểm & Nâng Cấp)",
                "Mở tính năng chế tạo nâng cao có bảo hiểm pity & công thức kiểm soát nguyên liệu endgame cân bằng S2b",
                "Sprint 9", "FEATURE"});
        defs.put("FEATURE_TELEMETRY_BI", new String[]{
                "Telemetry & Admin BI Rollup",
                "Bật thu thập snapshot rollup bất đồng bộ vào 7 bảng BI (kinh tế, giữ chân, Boss theo giờ, adoption tính năng & cảnh báo)",
                "Sprint 9", "FEATURE"});
        return defs;
    }

    public static JsonObject readEventConfig() {
        EventManager.load();
        File f = new File(EventManager.CONFIG_FILE);
        JsonObject events = new JsonObject();
        events.addProperty("LUNNAR_NEW_YEAR", EventManager.LUNNAR_NEW_YEAR);
        events.addProperty("INTERNATIONAL_WOMANS_DAY", EventManager.INTERNATIONAL_WOMANS_DAY);
        events.addProperty("CHRISTMAS", EventManager.CHRISTMAS);
        events.addProperty("HALLOWEEN", EventManager.HALLOWEEN);
        events.addProperty("HUNG_VUONG", EventManager.HUNG_VUONG);
        events.addProperty("TRUNG_THU", EventManager.TRUNG_THU);
        events.addProperty("TOP_UP", EventManager.TOP_UP);
        events.addProperty("SUMMER_EVENT", EventManager.SUMMER_EVENT);
        events.addProperty("VU_LAN_FOOD_EVENT", EventManager.VU_LAN_FOOD_EVENT);
        events.addProperty("VALENTINE_EVENT", EventManager.VALENTINE_EVENT);
        events.addProperty("KOL_QUEST_EVENT", EventManager.KOL_QUEST_EVENT);
        events.addProperty("FREE_GEM_DAILY_EVENT", EventManager.FREE_GEM_DAILY_EVENT);

        events.addProperty("BLACK_BALL_WAR", EventManager.BLACK_BALL_WAR);
        events.addProperty("MABU_12H_EVENT", EventManager.MABU_12H_EVENT);
        events.addProperty("MABU_14H_EVENT", EventManager.MABU_14H_EVENT);
        events.addProperty("GOLDEN_FRIEZA_21H", EventManager.GOLDEN_FRIEZA_21H);
        events.addProperty("HIRUDEGARN_EVENT", EventManager.HIRUDEGARN_EVENT);
        events.addProperty("NGOC_RONG_NAMEC", EventManager.NGOC_RONG_NAMEC);
        events.addProperty("SHENRON_EVENT", EventManager.SHENRON_EVENT);
        events.addProperty("MARTIAL_ARTS_TOURNAMENT", EventManager.MARTIAL_ARTS_TOURNAMENT);
        events.addProperty("MINIGAME_LUCKY", EventManager.MINIGAME_LUCKY);
        events.addProperty("MINI_BOSS_EVENT", EventManager.MINI_BOSS_EVENT);

        events.addProperty("FEATURE_NEW_FEATURES_ADMIN_ONLY", EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY);
        events.addProperty("FEATURE_NEW_MAPS_ADMIN_ONLY", EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY);
        events.addProperty("FEATURE_UPGRADE_PLUS_10", EventManager.FEATURE_UPGRADE_PLUS_10);
        events.addProperty("FEATURE_NEW_MAPS_193_200", EventManager.FEATURE_NEW_MAPS_193_200);
        events.addProperty("FEATURE_MAP_197_OXY", EventManager.FEATURE_MAP_197_OXY);
        events.addProperty("FEATURE_MAPS_195_196", EventManager.FEATURE_MAPS_195_196);
        events.addProperty("FEATURE_BT4", EventManager.FEATURE_BT4);
        events.addProperty("FEATURE_BT5", EventManager.FEATURE_BT5);
        events.addProperty("FEATURE_DAI_THIEN_SU", EventManager.FEATURE_DAI_THIEN_SU);
        events.addProperty("FEATURE_BATTLE_PASS", EventManager.FEATURE_BATTLE_PASS);
        events.addProperty("FEATURE_BOSS_RADAR", EventManager.FEATURE_BOSS_RADAR);
        events.addProperty("FEATURE_CMD120_EXT", EventManager.FEATURE_CMD120_EXT);
        events.addProperty("FEATURE_DAILY_CHECKIN", EventManager.FEATURE_DAILY_CHECKIN);
        events.addProperty("FEATURE_ENDLESS_TOWER", EventManager.FEATURE_ENDLESS_TOWER);
        events.addProperty("FEATURE_FLAG_SCHEDULER", EventManager.FEATURE_FLAG_SCHEDULER);
        events.addProperty("FEATURE_LUCKY_WHEEL", EventManager.FEATURE_LUCKY_WHEEL);
        events.addProperty("FEATURE_OPS_WEBHOOK", EventManager.FEATURE_OPS_WEBHOOK);
        events.addProperty("FEATURE_RETENTION_HUB", EventManager.FEATURE_RETENTION_HUB);
        events.addProperty("FEATURE_CLAN_WAR", EventManager.FEATURE_CLAN_WAR);
        events.addProperty("FEATURE_CODEX", EventManager.FEATURE_CODEX);
        events.addProperty("FEATURE_GUILD_BOSS", EventManager.FEATURE_GUILD_BOSS);
        events.addProperty("FEATURE_SEASONAL_PVP", EventManager.FEATURE_SEASONAL_PVP);
        events.addProperty("FEATURE_WORLD_BOSS_COOP", EventManager.FEATURE_WORLD_BOSS_COOP);
        events.addProperty("FEATURE_COMEBACK_BOOST", EventManager.FEATURE_COMEBACK_BOOST);
        events.addProperty("FEATURE_TRIVIA_EVENT", EventManager.FEATURE_TRIVIA_EVENT);
        events.addProperty("FEATURE_EVENT_ENGINE_V2", EventManager.FEATURE_EVENT_ENGINE_V2);
        events.addProperty("FEATURE_WEEKLY_MINI_EVENTS", EventManager.FEATURE_WEEKLY_MINI_EVENTS);
        events.addProperty("FEATURE_EVENT_AUTO_POSTS", EventManager.FEATURE_EVENT_AUTO_POSTS);
        events.addProperty("FEATURE_BLACK_MARKET", EventManager.FEATURE_BLACK_MARKET);
        events.addProperty("FEATURE_ASCENSION", EventManager.FEATURE_ASCENSION);
        events.addProperty("FEATURE_PET_2_0", EventManager.FEATURE_PET_2_0);
        events.addProperty("FEATURE_NEWBIE_7DAY", EventManager.FEATURE_NEWBIE_7DAY);
        events.addProperty("FEATURE_MENTOR_SYSTEM", EventManager.FEATURE_MENTOR_SYSTEM);
        events.addProperty("FEATURE_VIP_MILESTONES", EventManager.FEATURE_VIP_MILESTONES);
        events.addProperty("FEATURE_GIFTCODE_CAMPAIGN", EventManager.FEATURE_GIFTCODE_CAMPAIGN);
        events.addProperty("FEATURE_CRAFTING_2_0", EventManager.FEATURE_CRAFTING_2_0);
        events.addProperty("FEATURE_TELEMETRY_BI", EventManager.FEATURE_TELEMETRY_BI);
        events.addProperty("MAX_ACTIVE_MAIN_TASK", EventManager.MAX_ACTIVE_MAIN_TASK);

        JsonObject defsJson = new JsonObject();
        for (Map.Entry<String, String[]> e : eventDefinitions().entrySet()) {
            JsonObject meta = new JsonObject();
            meta.addProperty("label", e.getValue()[0]);
            meta.addProperty("desc", e.getValue()[1]);
            meta.addProperty("badge", e.getValue()[2]);
            meta.addProperty("group", e.getValue().length > 3 ? e.getValue()[3] : "SEASONAL");
            defsJson.add(e.getKey(), meta);
        }

        JsonObject out = new JsonObject();
        out.addProperty("path", f.getAbsolutePath());
        out.addProperty("exists", f.isFile());
        out.addProperty("updated_at", f.isFile() ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(f.lastModified())) : null);
        out.add("events", events);
        out.add("definitions", defsJson);
        return out;
    }

    public static List<String> applyAndSaveEventConfig(JsonObject incoming) {
        EventManager.load();
        List<String> changes = new ArrayList<>();
        Map<String, String[]> defs = eventDefinitions();

        // Chỉ cho phép bật tối đa 1 sự kiện lễ hội chính (9 lễ hội), các cờ còn lại bật/tắt tự do
        String[] mainKeys = {
            "LUNNAR_NEW_YEAR", "INTERNATIONAL_WOMANS_DAY", "CHRISTMAS",
            "HALLOWEEN", "HUNG_VUONG", "TRUNG_THU",
            "SUMMER_EVENT", "VU_LAN_FOOD_EVENT", "VALENTINE_EVENT"
        };
        boolean[] oldMains = {
            EventManager.LUNNAR_NEW_YEAR, EventManager.INTERNATIONAL_WOMANS_DAY, EventManager.CHRISTMAS,
            EventManager.HALLOWEEN, EventManager.HUNG_VUONG, EventManager.TRUNG_THU,
            EventManager.SUMMER_EVENT, EventManager.VU_LAN_FOOD_EVENT, EventManager.VALENTINE_EVENT
        };
        boolean[] mainVals = new boolean[mainKeys.length];
        for (int i = 0; i < mainKeys.length; i++) {
            mainVals[i] = getBool(incoming, mainKeys[i], oldMains[i]);
        }
        int chosenIdx = -1;
        for (int i = 0; i < mainKeys.length; i++) {
            if (mainVals[i] && !oldMains[i]) {
                chosenIdx = i;
                break;
            }
        }
        if (chosenIdx < 0) {
            for (int i = 0; i < mainKeys.length; i++) {
                if (mainVals[i]) {
                    chosenIdx = i;
                    break;
                }
            }
        }
        if (chosenIdx >= 0) {
            for (int i = 0; i < mainKeys.length; i++) {
                mainVals[i] = (i == chosenIdx);
            }
        }

        EventManager.LUNNAR_NEW_YEAR = applyFlagDirect(defs, changes, "LUNNAR_NEW_YEAR", EventManager.LUNNAR_NEW_YEAR, mainVals[0]);
        EventManager.INTERNATIONAL_WOMANS_DAY = applyFlagDirect(defs, changes, "INTERNATIONAL_WOMANS_DAY", EventManager.INTERNATIONAL_WOMANS_DAY, mainVals[1]);
        EventManager.CHRISTMAS = applyFlagDirect(defs, changes, "CHRISTMAS", EventManager.CHRISTMAS, mainVals[2]);
        EventManager.HALLOWEEN = applyFlagDirect(defs, changes, "HALLOWEEN", EventManager.HALLOWEEN, mainVals[3]);
        EventManager.HUNG_VUONG = applyFlagDirect(defs, changes, "HUNG_VUONG", EventManager.HUNG_VUONG, mainVals[4]);
        EventManager.TRUNG_THU = applyFlagDirect(defs, changes, "TRUNG_THU", EventManager.TRUNG_THU, mainVals[5]);
        EventManager.SUMMER_EVENT = applyFlagDirect(defs, changes, "SUMMER_EVENT", EventManager.SUMMER_EVENT, mainVals[6]);
        EventManager.VU_LAN_FOOD_EVENT = applyFlagDirect(defs, changes, "VU_LAN_FOOD_EVENT", EventManager.VU_LAN_FOOD_EVENT, mainVals[7]);
        EventManager.VALENTINE_EVENT = applyFlagDirect(defs, changes, "VALENTINE_EVENT", EventManager.VALENTINE_EVENT, mainVals[8]);

        EventManager.TOP_UP = applyFlag(incoming, defs, changes, "TOP_UP", EventManager.TOP_UP);
        EventManager.KOL_QUEST_EVENT = applyFlag(incoming, defs, changes, "KOL_QUEST_EVENT", EventManager.KOL_QUEST_EVENT);
        EventManager.FREE_GEM_DAILY_EVENT = applyFlag(incoming, defs, changes, "FREE_GEM_DAILY_EVENT", EventManager.FREE_GEM_DAILY_EVENT);

        EventManager.BLACK_BALL_WAR = applyFlag(incoming, defs, changes, "BLACK_BALL_WAR", EventManager.BLACK_BALL_WAR);
        EventManager.MABU_12H_EVENT = applyFlag(incoming, defs, changes, "MABU_12H_EVENT", EventManager.MABU_12H_EVENT);
        EventManager.MABU_14H_EVENT = applyFlag(incoming, defs, changes, "MABU_14H_EVENT", EventManager.MABU_14H_EVENT);
        EventManager.GOLDEN_FRIEZA_21H = applyFlag(incoming, defs, changes, "GOLDEN_FRIEZA_21H", EventManager.GOLDEN_FRIEZA_21H);
        EventManager.HIRUDEGARN_EVENT = applyFlag(incoming, defs, changes, "HIRUDEGARN_EVENT", EventManager.HIRUDEGARN_EVENT);
        EventManager.NGOC_RONG_NAMEC = applyFlag(incoming, defs, changes, "NGOC_RONG_NAMEC", EventManager.NGOC_RONG_NAMEC);
        EventManager.SHENRON_EVENT = applyFlag(incoming, defs, changes, "SHENRON_EVENT", EventManager.SHENRON_EVENT);
        EventManager.MARTIAL_ARTS_TOURNAMENT = applyFlag(incoming, defs, changes, "MARTIAL_ARTS_TOURNAMENT", EventManager.MARTIAL_ARTS_TOURNAMENT);
        EventManager.MINIGAME_LUCKY = applyFlag(incoming, defs, changes, "MINIGAME_LUCKY", EventManager.MINIGAME_LUCKY);
        EventManager.MINI_BOSS_EVENT = applyFlag(incoming, defs, changes, "MINI_BOSS_EVENT", EventManager.MINI_BOSS_EVENT);

        EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = applyFlag(incoming, defs, changes, "FEATURE_NEW_FEATURES_ADMIN_ONLY", EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY);
        EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY = applyFlag(incoming, defs, changes, "FEATURE_NEW_MAPS_ADMIN_ONLY", EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY);
        EventManager.FEATURE_UPGRADE_PLUS_10 = applyFlag(incoming, defs, changes, "FEATURE_UPGRADE_PLUS_10", EventManager.FEATURE_UPGRADE_PLUS_10);
        EventManager.FEATURE_NEW_MAPS_193_200 = applyFlag(incoming, defs, changes, "FEATURE_NEW_MAPS_193_200", EventManager.FEATURE_NEW_MAPS_193_200);
        EventManager.FEATURE_MAP_197_OXY = applyFlag(incoming, defs, changes, "FEATURE_MAP_197_OXY", EventManager.FEATURE_MAP_197_OXY);
        EventManager.FEATURE_MAPS_195_196 = applyFlag(incoming, defs, changes, "FEATURE_MAPS_195_196", EventManager.FEATURE_MAPS_195_196);
        EventManager.FEATURE_BT4 = applyFlag(incoming, defs, changes, "FEATURE_BT4", EventManager.FEATURE_BT4);
        EventManager.FEATURE_BT5 = applyFlag(incoming, defs, changes, "FEATURE_BT5", EventManager.FEATURE_BT5);
        EventManager.FEATURE_DAI_THIEN_SU = applyFlag(incoming, defs, changes, "FEATURE_DAI_THIEN_SU", EventManager.FEATURE_DAI_THIEN_SU);
        EventManager.FEATURE_BATTLE_PASS = applyFlag(incoming, defs, changes, "FEATURE_BATTLE_PASS", EventManager.FEATURE_BATTLE_PASS);
        EventManager.FEATURE_BOSS_RADAR = applyFlag(incoming, defs, changes, "FEATURE_BOSS_RADAR", EventManager.FEATURE_BOSS_RADAR);
        EventManager.FEATURE_CMD120_EXT = applyFlag(incoming, defs, changes, "FEATURE_CMD120_EXT", EventManager.FEATURE_CMD120_EXT);
        EventManager.FEATURE_DAILY_CHECKIN = applyFlag(incoming, defs, changes, "FEATURE_DAILY_CHECKIN", EventManager.FEATURE_DAILY_CHECKIN);
        EventManager.FEATURE_ENDLESS_TOWER = applyFlag(incoming, defs, changes, "FEATURE_ENDLESS_TOWER", EventManager.FEATURE_ENDLESS_TOWER);
        EventManager.FEATURE_FLAG_SCHEDULER = applyFlag(incoming, defs, changes, "FEATURE_FLAG_SCHEDULER", EventManager.FEATURE_FLAG_SCHEDULER);
        EventManager.FEATURE_LUCKY_WHEEL = applyFlag(incoming, defs, changes, "FEATURE_LUCKY_WHEEL", EventManager.FEATURE_LUCKY_WHEEL);
        EventManager.FEATURE_OPS_WEBHOOK = applyFlag(incoming, defs, changes, "FEATURE_OPS_WEBHOOK", EventManager.FEATURE_OPS_WEBHOOK);
        EventManager.FEATURE_RETENTION_HUB = applyFlag(incoming, defs, changes, "FEATURE_RETENTION_HUB", EventManager.FEATURE_RETENTION_HUB);
        EventManager.FEATURE_CLAN_WAR = applyFlag(incoming, defs, changes, "FEATURE_CLAN_WAR", EventManager.FEATURE_CLAN_WAR);
        EventManager.FEATURE_CODEX = applyFlag(incoming, defs, changes, "FEATURE_CODEX", EventManager.FEATURE_CODEX);
        EventManager.FEATURE_GUILD_BOSS = applyFlag(incoming, defs, changes, "FEATURE_GUILD_BOSS", EventManager.FEATURE_GUILD_BOSS);
        EventManager.FEATURE_SEASONAL_PVP = applyFlag(incoming, defs, changes, "FEATURE_SEASONAL_PVP", EventManager.FEATURE_SEASONAL_PVP);
        EventManager.FEATURE_WORLD_BOSS_COOP = applyFlag(incoming, defs, changes, "FEATURE_WORLD_BOSS_COOP", EventManager.FEATURE_WORLD_BOSS_COOP);
        EventManager.FEATURE_COMEBACK_BOOST = applyFlag(incoming, defs, changes, "FEATURE_COMEBACK_BOOST", EventManager.FEATURE_COMEBACK_BOOST);
        EventManager.FEATURE_TRIVIA_EVENT = applyFlag(incoming, defs, changes, "FEATURE_TRIVIA_EVENT", EventManager.FEATURE_TRIVIA_EVENT);
        EventManager.FEATURE_EVENT_ENGINE_V2 = applyFlag(incoming, defs, changes, "FEATURE_EVENT_ENGINE_V2", EventManager.FEATURE_EVENT_ENGINE_V2);
        EventManager.FEATURE_WEEKLY_MINI_EVENTS = applyFlag(incoming, defs, changes, "FEATURE_WEEKLY_MINI_EVENTS", EventManager.FEATURE_WEEKLY_MINI_EVENTS);
        EventManager.FEATURE_EVENT_AUTO_POSTS = applyFlag(incoming, defs, changes, "FEATURE_EVENT_AUTO_POSTS", EventManager.FEATURE_EVENT_AUTO_POSTS);
        EventManager.FEATURE_BLACK_MARKET = applyFlag(incoming, defs, changes, "FEATURE_BLACK_MARKET", EventManager.FEATURE_BLACK_MARKET);
        EventManager.FEATURE_ASCENSION = applyFlag(incoming, defs, changes, "FEATURE_ASCENSION", EventManager.FEATURE_ASCENSION);
        EventManager.FEATURE_PET_2_0 = applyFlag(incoming, defs, changes, "FEATURE_PET_2_0", EventManager.FEATURE_PET_2_0);
        EventManager.FEATURE_NEWBIE_7DAY = applyFlag(incoming, defs, changes, "FEATURE_NEWBIE_7DAY", EventManager.FEATURE_NEWBIE_7DAY);
        EventManager.FEATURE_MENTOR_SYSTEM = applyFlag(incoming, defs, changes, "FEATURE_MENTOR_SYSTEM", EventManager.FEATURE_MENTOR_SYSTEM);
        EventManager.FEATURE_VIP_MILESTONES = applyFlag(incoming, defs, changes, "FEATURE_VIP_MILESTONES", EventManager.FEATURE_VIP_MILESTONES);
        EventManager.FEATURE_GIFTCODE_CAMPAIGN = applyFlag(incoming, defs, changes, "FEATURE_GIFTCODE_CAMPAIGN", EventManager.FEATURE_GIFTCODE_CAMPAIGN);
        EventManager.FEATURE_CRAFTING_2_0 = applyFlag(incoming, defs, changes, "FEATURE_CRAFTING_2_0", EventManager.FEATURE_CRAFTING_2_0);
        EventManager.FEATURE_TELEMETRY_BI = applyFlag(incoming, defs, changes, "FEATURE_TELEMETRY_BI", EventManager.FEATURE_TELEMETRY_BI);
        if (incoming != null && incoming.has("MAX_ACTIVE_MAIN_TASK")) {
            int nextTaskCap = Math.max(28, Math.min(45, getInt(incoming, "MAX_ACTIVE_MAIN_TASK", EventManager.MAX_ACTIVE_MAIN_TASK)));
            if (nextTaskCap != EventManager.MAX_ACTIVE_MAIN_TASK) {
                changes.add("MAX_ACTIVE_MAIN_TASK: " + EventManager.MAX_ACTIVE_MAIN_TASK + " -> " + nextTaskCap);
                EventManager.MAX_ACTIVE_MAIN_TASK = nextTaskCap;
            }
        }

        EventManager.save();
        EventManager.syncRuntime();
        return changes;
    }

    private static boolean applyFlag(JsonObject incoming, Map<String, String[]> defs, List<String> changes,
            String key, boolean current) {
        return applyFlagDirect(defs, changes, key, current, getBool(incoming, key, current));
    }

    private static boolean applyFlagDirect(Map<String, String[]> defs, List<String> changes,
            String key, boolean current, boolean next) {
        if (next != current) {
            String[] meta = defs.get(key);
            String label = (meta != null && meta.length > 0) ? meta[0] : key;
            changes.add(label + ": " + (next ? "BẬT" : "TẮT"));
        }
        return next;
    }

    // =========================================================================
    // 7. MAINTENANCE CONFIG (maintenanceConfig.txt)
    // =========================================================================
    public static JsonObject readMaintenanceConfig() {
        File f = new File("maintenanceConfig.txt");
        int h = 4, m = 30, s = 0;
        boolean auto = PanelQuanLy.REQUEST_AUTO_RESTART;
        boolean enabled = false;
        if (f.isFile()) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
                String l0 = br.readLine();
                String l1 = br.readLine();
                String l2 = br.readLine();
                String l3 = br.readLine();
                String l4 = br.readLine();
                if (l0 != null) h = Math.max(0, Math.min(23, Integer.parseInt(l0.trim())));
                if (l1 != null) m = Math.max(0, Math.min(59, Integer.parseInt(l1.trim())));
                if (l2 != null) s = Math.max(0, Math.min(59, Integer.parseInt(l2.trim())));
                if (l3 != null) {
                    String v = l3.trim().toLowerCase();
                    auto = "true".equals(v) || "1".equals(v);
                }
                if (l4 != null) {
                    String v = l4.trim().toLowerCase();
                    enabled = "true".equals(v) || "1".equals(v);
                }
            } catch (Exception ignored) {
            }
        }
        JsonObject out = new JsonObject();
        out.addProperty("hour", h);
        out.addProperty("minute", m);
        out.addProperty("second", s);
        out.addProperty("auto_restart", auto);
        out.addProperty("enabled", enabled);
        out.addProperty("path", f.getAbsolutePath());
        out.addProperty("exists", f.isFile());
        return out;
    }

    public static boolean writeMaintenanceConfig(int hour, int minute, int second, boolean autoRestart) {
        return writeMaintenanceConfig(hour, minute, second, autoRestart, false);
    }

    public static boolean writeMaintenanceConfig(int hour, int minute, int second, boolean autoRestart, boolean enabled) {
        int h = Math.max(0, Math.min(23, hour));
        int m = Math.max(0, Math.min(59, minute));
        int s = Math.max(0, Math.min(59, second));
        PanelQuanLy.REQUEST_AUTO_RESTART = autoRestart;
        PanelQuanLy.MAINTENANCE_SCHEDULE_ENABLED = enabled;
        File f = new File("maintenanceConfig.txt");
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f, false), StandardCharsets.UTF_8))) {
            bw.write(h + "\n" + m + "\n" + s + "\n" + autoRestart + "\n" + enabled + "\n");
            PanelQuanLy.rescheduleMaintenance(h, m, s, autoRestart, enabled);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // =========================================================================
    // 8. ADMIN ACTIVITY LOGS
    // =========================================================================
    public static void appendLog(String actor, String module, String message) {
        synchronized (LOG_LOCK) {
            try {
                File f = new File(LOG_FILE);
                if (f.getParentFile() != null && !f.getParentFile().exists()) {
                    f.getParentFile().mkdirs();
                }
                JsonObject row = new JsonObject();
                row.addProperty("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
                row.addProperty("actor", actor);
                row.addProperty("module", module);
                row.addProperty("message", message);
                try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f, true), StandardCharsets.UTF_8))) {
                    bw.write(GSON.toJson(row));
                    bw.newLine();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static String decodeLogLine(byte[] chunk, int offset, int len, byte[] carry) {
        int carryLen = carry != null ? carry.length : 0;
        int total = len + carryLen;
        if (total <= 0) {
            return "";
        }
        byte[] full;
        if (carryLen == 0) {
            int end = offset + len;
            while (end > offset && chunk[end - 1] == '\r') {
                end--;
            }
            return new String(chunk, offset, end - offset, StandardCharsets.UTF_8);
        }
        full = new byte[total];
        if (len > 0) {
            System.arraycopy(chunk, offset, full, 0, len);
        }
        System.arraycopy(carry, 0, full, len, carryLen);
        int end = full.length;
        while (end > 0 && full[end - 1] == '\r') {
            end--;
        }
        return new String(full, 0, end, StandardCharsets.UTF_8);
    }

    private static boolean appendMatchingLogLine(JsonArray out, String line, String moduleFilter, int limit) {
        if (line == null || line.trim().isEmpty()) {
            return false;
        }
        JsonObject obj = parseObject(line);
        if (!obj.has("message")) {
            return false;
        }
        if (moduleFilter != null && !moduleFilter.isEmpty() && !moduleFilter.equals(getStr(obj, "module", ""))) {
            return false;
        }
        out.add(obj);
        return out.size() >= limit;
    }

    public static JsonArray readLogs(int limit, String moduleFilter) {
        JsonArray out = new JsonArray();
        if (limit <= 0) {
            return out;
        }
        File f = new File(LOG_FILE);
        if (!f.isFile()) {
            return out;
        }
        final int chunkSize = 8192;
        final long maxScanBytes = 8L * 1024L * 1024L;
        final int maxLineBytes = 256 * 1024;
        synchronized (LOG_LOCK) {
            try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
                long fileLength = raf.length();
                if (fileLength == 0L) {
                    return out;
                }
                long pos = fileLength;
                long scanned = 0L;
                byte[] chunk = new byte[chunkSize];
                byte[] carry = new byte[0];
                boolean carryOverflow = false;
                while (pos > 0L && scanned < maxScanBytes && out.size() < limit) {
                    int toRead = (int) Math.min(chunkSize, pos);
                    pos -= toRead;
                    raf.seek(pos);
                    raf.readFully(chunk, 0, toRead);
                    scanned += toRead;

                    int lineEnd = toRead;
                    for (int i = toRead - 1; i >= 0; i--) {
                        if (chunk[i] == '\n') {
                            int segLen = lineEnd - (i + 1);
                            if (!carryOverflow && segLen + carry.length <= maxLineBytes) {
                                String line = decodeLogLine(chunk, i + 1, segLen, carry);
                                if (appendMatchingLogLine(out, line, moduleFilter, limit)) {
                                    return out;
                                }
                            }
                            carry = new byte[0];
                            carryOverflow = false;
                            lineEnd = i;
                        }
                    }
                    if (!carryOverflow) {
                        int prefixLen = lineEnd;
                        if (prefixLen + carry.length > maxLineBytes) {
                            carry = new byte[0];
                            carryOverflow = true;
                        } else if (prefixLen > 0) {
                            byte[] merged = new byte[prefixLen + carry.length];
                            System.arraycopy(chunk, 0, merged, 0, prefixLen);
                            System.arraycopy(carry, 0, merged, prefixLen, carry.length);
                            carry = merged;
                        }
                    }
                }
                if (pos == 0L && !carryOverflow && carry.length > 0 && out.size() < limit) {
                    String line = decodeLogLine(carry, 0, carry.length, null);
                    appendMatchingLogLine(out, line, moduleFilter, limit);
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }
}
