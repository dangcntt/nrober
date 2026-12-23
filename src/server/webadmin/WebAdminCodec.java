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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

    public static int countItemInSlots(JsonArray slots, int targetItemId) {
        if (slots == null) {
            return 0;
        }
        int sum = 0;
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
        defs.put("LUNNAR_NEW_YEAR", new String[]{"Tết Nguyên Đán", "Sự kiện Tết cổ truyền, bánh chưng bánh tét & lì xì đầu năm", "Mùa Xuân"});
        defs.put("INTERNATIONAL_WOMANS_DAY", new String[]{"Quốc Tế Phụ Nữ (8/3)", "Sự kiện hoa hồng & hộp quà ngày Quốc tế Phụ nữ 8/3", "Tháng 3"});
        defs.put("CHRISTMAS", new String[]{"Giáng Sinh (Noel)", "Sự kiện Ông già Noel, tất Giáng sinh & người tuyết", "Tháng 12"});
        defs.put("HALLOWEEN", new String[]{"Halloween", "Sự kiện Bí ngô ma quái, kẹo Halloween & hóa trang", "Tháng 10"});
        defs.put("HUNG_VUONG", new String[]{"Giỗ Tổ Hùng Vương", "Sự kiện Dưa hấu Mai An Tiêm, bánh chưng bánh dày dâng lễ", "10/3 ÂL"});
        defs.put("TRUNG_THU", new String[]{"Trung Thu", "Sự kiện Lồng đèn, bánh Trung thu & Thỏ Ngọc", "Rằm T8"});
        defs.put("TOP_UP", new String[]{"Đua Top Nạp", "Sự kiện tích lũy nạp thẻ và bảng xếp hạng cống hiến máy chủ", "Đua Top"});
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

        JsonObject defsJson = new JsonObject();
        for (Map.Entry<String, String[]> e : eventDefinitions().entrySet()) {
            JsonObject meta = new JsonObject();
            meta.addProperty("label", e.getValue()[0]);
            meta.addProperty("desc", e.getValue()[1]);
            meta.addProperty("badge", e.getValue()[2]);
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

        boolean vLunar = getBool(incoming, "LUNNAR_NEW_YEAR", EventManager.LUNNAR_NEW_YEAR);
        boolean vWomen = getBool(incoming, "INTERNATIONAL_WOMANS_DAY", EventManager.INTERNATIONAL_WOMANS_DAY);
        boolean vNoel = getBool(incoming, "CHRISTMAS", EventManager.CHRISTMAS);
        boolean vHal = getBool(incoming, "HALLOWEEN", EventManager.HALLOWEEN);
        boolean vHung = getBool(incoming, "HUNG_VUONG", EventManager.HUNG_VUONG);
        boolean vMid = getBool(incoming, "TRUNG_THU", EventManager.TRUNG_THU);
        boolean vTop = getBool(incoming, "TOP_UP", EventManager.TOP_UP);

        // Chỉ cho phép bật tối đa 1 sự kiện chính tại 1 thời điểm (TOP_UP bật song song tự do)
        String[] mainKeys = {"LUNNAR_NEW_YEAR", "INTERNATIONAL_WOMANS_DAY", "CHRISTMAS", "HALLOWEEN", "HUNG_VUONG", "TRUNG_THU"};
        boolean[] mainVals = {vLunar, vWomen, vNoel, vHal, vHung, vMid};
        boolean[] oldMains = {
            EventManager.LUNNAR_NEW_YEAR, EventManager.INTERNATIONAL_WOMANS_DAY, EventManager.CHRISTMAS,
            EventManager.HALLOWEEN, EventManager.HUNG_VUONG, EventManager.TRUNG_THU
        };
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
        vLunar = mainVals[0];
        vWomen = mainVals[1];
        vNoel = mainVals[2];
        vHal = mainVals[3];
        vHung = mainVals[4];
        vMid = mainVals[5];

        if (vLunar != EventManager.LUNNAR_NEW_YEAR) changes.add(defs.get("LUNNAR_NEW_YEAR")[0] + ": " + (vLunar ? "BẬT" : "TẮT"));
        EventManager.LUNNAR_NEW_YEAR = vLunar;

        if (vWomen != EventManager.INTERNATIONAL_WOMANS_DAY) changes.add(defs.get("INTERNATIONAL_WOMANS_DAY")[0] + ": " + (vWomen ? "BẬT" : "TẮT"));
        EventManager.INTERNATIONAL_WOMANS_DAY = vWomen;

        if (vNoel != EventManager.CHRISTMAS) changes.add(defs.get("CHRISTMAS")[0] + ": " + (vNoel ? "BẬT" : "TẮT"));
        EventManager.CHRISTMAS = vNoel;

        if (vHal != EventManager.HALLOWEEN) changes.add(defs.get("HALLOWEEN")[0] + ": " + (vHal ? "BẬT" : "TẮT"));
        EventManager.HALLOWEEN = vHal;

        if (vHung != EventManager.HUNG_VUONG) changes.add(defs.get("HUNG_VUONG")[0] + ": " + (vHung ? "BẬT" : "TẮT"));
        EventManager.HUNG_VUONG = vHung;

        if (vMid != EventManager.TRUNG_THU) changes.add(defs.get("TRUNG_THU")[0] + ": " + (vMid ? "BẬT" : "TẮT"));
        EventManager.TRUNG_THU = vMid;

        if (vTop != EventManager.TOP_UP) changes.add(defs.get("TOP_UP")[0] + ": " + (vTop ? "BẬT" : "TẮT"));
        EventManager.TOP_UP = vTop;

        EventManager.save();
        EventManager.gI().ensureActiveEventsInitialized();
        return changes;
    }

    // =========================================================================
    // 7. MAINTENANCE CONFIG (maintenanceConfig.txt)
    // =========================================================================
    public static JsonObject readMaintenanceConfig() {
        File f = new File("maintenanceConfig.txt");
        int h = 4, m = 30, s = 0;
        boolean auto = PanelQuanLy.REQUEST_AUTO_RESTART;
        if (f.isFile()) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
                String l0 = br.readLine();
                String l1 = br.readLine();
                String l2 = br.readLine();
                String l3 = br.readLine();
                if (l0 != null) h = Math.max(0, Math.min(23, Integer.parseInt(l0.trim())));
                if (l1 != null) m = Math.max(0, Math.min(59, Integer.parseInt(l1.trim())));
                if (l2 != null) s = Math.max(0, Math.min(59, Integer.parseInt(l2.trim())));
                if (l3 != null) {
                    String v = l3.trim().toLowerCase();
                    auto = "true".equals(v) || "1".equals(v);
                }
            } catch (Exception ignored) {
            }
        }
        JsonObject out = new JsonObject();
        out.addProperty("hour", h);
        out.addProperty("minute", m);
        out.addProperty("second", s);
        out.addProperty("auto_restart", auto);
        out.addProperty("path", f.getAbsolutePath());
        out.addProperty("exists", f.isFile());
        return out;
    }

    public static boolean writeMaintenanceConfig(int hour, int minute, int second, boolean autoRestart) {
        int h = Math.max(0, Math.min(23, hour));
        int m = Math.max(0, Math.min(59, minute));
        int s = Math.max(0, Math.min(59, second));
        PanelQuanLy.REQUEST_AUTO_RESTART = autoRestart;
        File f = new File("maintenanceConfig.txt");
        try (BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f, false), StandardCharsets.UTF_8))) {
            bw.write(h + "\n" + m + "\n" + s + "\n" + autoRestart + "\n");
            PanelQuanLy.rescheduleMaintenance(h, m, s, autoRestart);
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

    public static JsonArray readLogs(int limit, String moduleFilter) {
        JsonArray out = new JsonArray();
        File f = new File(LOG_FILE);
        if (!f.isFile()) {
            return out;
        }
        synchronized (LOG_LOCK) {
            try {
                List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
                Collections.reverse(lines);
                for (String line : lines) {
                    if (line == null || line.trim().isEmpty()) {
                        continue;
                    }
                    JsonObject obj = parseObject(line);
                    if (!obj.has("message")) {
                        continue;
                    }
                    if (moduleFilter != null && !moduleFilter.isEmpty() && !moduleFilter.equals(getStr(obj, "module", ""))) {
                        continue;
                    }
                    out.add(obj);
                    if (out.size() >= limit) {
                        break;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }
}
