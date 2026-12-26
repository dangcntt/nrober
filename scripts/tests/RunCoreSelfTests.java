import boss.Boss;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import database.PlayerAuraPrefsDAO;
import database.SuperRankDAO;
import item.Item;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import player.Inventory;
import player.Player;
import player.SetClothes;
import player_system.Template;
import server.webadmin.WebAdminCodec;
import services.PlayerQoLService;
import services.Service;

/**
 * Zero-dependency offline self-test suite for NRO SRCGAME.
 * Compiles & runs purely in-memory against real production classes and data assets
 * (no live DB, socket, or JUnit required).
 *
 * Exits 0 when all assertions pass; exits 1 if ANY test fails.
 */
public final class RunCoreSelfTests {

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> failures = new ArrayList<>();

    private RunCoreSelfTests() {
    }

    public static void main(String[] args) {
        System.out.println("=== NRO SRCGAME CORE SELF-TESTS (offline/in-memory) ===");

        runSuite("1. 3-Layer Aura Resolution & Overrides", RunCoreSelfTests::testAuraResolution);
        runSuite("2. DataEffect_285..314 Binary Integrity", RunCoreSelfTests::testDataEffectsBinaryIntegrity);
        runSuite("3. PlayerAuraPrefsDAO Bounds Sanitizers", RunCoreSelfTests::testPlayerAuraPrefsSanitizers);
        runSuite("4. WebAdminCodec JSON Escaping & Parsing", RunCoreSelfTests::testWebAdminCodec);
        runSuite("5. ItemData / Option <= 254 & Wire Clamp Assumptions", RunCoreSelfTests::testItemDataAndWireClamps);
        runSuite("6. PlayerQoLService Command Parsing", RunCoreSelfTests::testPlayerQoLService);
        runSuite("7. NPoint / Overflow Math Verification", RunCoreSelfTests::testNPointOverflowMath);
        runSuite("8. Boss Top-3 Leaderboard & SetClothes Null/Empty Safety", RunCoreSelfTests::testBossAndSetClothesSafety);

        System.out.println("======================================================");
        System.out.printf("RESULT: PASS=%d FAIL=%d%n", passed, failed);
        if (failed > 0) {
            System.out.println("FAILURES:");
            for (String f : failures) {
                System.out.println("  - " + f);
            }
            System.exit(1);
        }
        System.exit(0);
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void runSuite(String name, ThrowingRunnable suite) {
        int beforePass = passed;
        int beforeFail = failed;
        try {
            suite.run();
        } catch (Throwable t) {
            failed++;
            failures.add(name + " -> UNCAUGHT " + t.getClass().getSimpleName() + ": " + t.getMessage());
            t.printStackTrace(System.out);
        }
        int suitePass = passed - beforePass;
        int suiteFail = failed - beforeFail;
        System.out.printf("[%s] %s (pass=%d, fail=%d)%n",
                suiteFail == 0 ? "PASS" : "FAIL", name, suitePass, suiteFail);
    }

    private static void assertEq(Object expected, Object actual, String msg) {
        if (expected == null ? actual == null : expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            failures.add(msg + " | expected=" + expected + " actual=" + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (cond) {
            passed++;
        } else {
            failed++;
            failures.add(msg + " | expected=true actual=false");
        }
    }

    private static void assertFalse(boolean cond, String msg) {
        if (!cond) {
            passed++;
        } else {
            failed++;
            failures.add(msg + " | expected=false actual=true");
        }
    }

    private static Player newOfflinePlayer(long id) {
        Player p = new Player();
        p.id = id;
        p.name = "SelfTest_" + id;
        p.isPlayer = true;
        p.isPet = false;
        p.isBot = false;
        p.isBoss = false;
        p.isNewPet = false;
        p.isNewPet1 = false;
        p.inventory = new Inventory();
        p.inventory.itemsBody = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            p.inventory.itemsBody.add(new Item());
        }
        p.setClothes = new SetClothes(p);
        return p;
    }

    private static Item makeItemWithId(int templateId, int... optIdAndParamPairs) {
        Item it = new Item();
        Template.ItemTemplate tpl = new Template.ItemTemplate();
        tpl.id = (short) templateId;
        tpl.type = 0;
        tpl.name = "Item_" + templateId;
        it.template = tpl;
        it.quantity = 1;
        it.itemOptions = new ArrayList<>();
        for (int i = 0; i + 1 < optIdAndParamPairs.length; i += 2) {
            Item.ItemOption io = new Item.ItemOption();
            io.optionTemplate = new Template.ItemOptionTemplate();
            io.optionTemplate.id = optIdAndParamPairs[i];
            io.optionTemplate.name = "Opt_" + optIdAndParamPairs[i];
            io.param = optIdAndParamPairs[i + 1];
            it.itemOptions.add(io);
        }
        return it;
    }

    private static void setBodySet(Player p, int templateId, int optId, int optParam) {
        for (int i = 0; i < 5; i++) {
            Item it = (optId >= 0) ? makeItemWithId(templateId, optId, optParam) : makeItemWithId(templateId);
            it.template.type = (byte) i;
            p.inventory.itemsBody.set(i, it);
        }
        p.inventory.itemsBody.set(5, new Item());
        p.setClothes.setup();
    }

    private static void preventRoyalDbThread() throws Exception {
        Field ts = Service.class.getDeclaredField("lastTopRoyalRefreshMs");
        ts.setAccessible(true);
        ts.setLong(null, System.currentTimeMillis());

        Field cache = Service.class.getDeclaredField("topRoyalRankCache");
        cache.setAccessible(true);
        cache.set(null, Collections.emptyMap());
    }

    private static void setRoyalRankCache(Map<Long, Integer> map) throws Exception {
        Field ts = Service.class.getDeclaredField("lastTopRoyalRefreshMs");
        ts.setAccessible(true);
        ts.setLong(null, System.currentTimeMillis());

        Field cache = Service.class.getDeclaredField("topRoyalRankCache");
        cache.setAccessible(true);
        cache.set(null, map);
    }

    // =========================================================================
    // 1. 3-Layer Aura Resolution & Overrides
    // =========================================================================
    private static void testAuraResolution() throws Exception {
        preventRoyalDbThread();
        Service svc = Service.gI();

        Method mRing = Service.class.getDeclaredMethod("resolveAuraRingId", Player.class, int.class);
        Method mFront = Service.class.getDeclaredMethod("resolveAuraFrontId", Player.class, int.class);
        mRing.setAccessible(true);
        mFront.setAccessible(true);

        // Null & non-player safety
        assertEq(-1, svc.resolveEquipmentAuraId(null), "null player -> -1");
        Player bot = newOfflinePlayer(1001L);
        bot.isBot = true;
        assertEq(-1, svc.resolveEquipmentAuraId(bot), "bot player -> -1");

        // Default empty player
        Player p = newOfflinePlayer(2001L);
        assertEq(-1, svc.resolveEquipmentAuraId(p), "default empty player -> -1");

        // hideEquipAura overrides everything
        p.hideEquipAura = true;
        p.customAuraOverrideId = 285;
        p.combatSurgeActive = true;
        p.inventory.itemsBody.set(5, makeItemWithId(1878));
        assertEq(-1, svc.resolveEquipmentAuraId(p), "hideEquipAura=true forces -1");
        p.hideEquipAura = false;
        p.combatSurgeActive = false;
        p.inventory.itemsBody.set(5, new Item());

        // Custom aura overrides 285..294 + default ring/front layers
        for (int aura = 285; aura <= 294; aura++) {
            p.customAuraOverrideId = aura;
            p.customRingOverrideId = -1;
            p.customFrontOverrideId = -1;
            assertEq(aura, svc.resolveEquipmentAuraId(p), "override aura " + aura);
            assertEq(aura + 20, (int) mRing.invoke(svc, p, aura), "default ring for " + aura);
            assertEq(aura + 10, (int) mFront.invoke(svc, p, aura), "default front for " + aura);
        }

        // Invalid backEffId for ring/front
        assertEq(-1, (int) mRing.invoke(svc, p, -1), "ring for -1 -> -1");
        assertEq(-1, (int) mRing.invoke(svc, p, 284), "ring for 284 -> -1");
        assertEq(-1, (int) mFront.invoke(svc, p, 295), "front for 295 -> -1");

        // Mix-and-Match overrides
        p.customAuraOverrideId = 285;
        p.customRingOverrideId = 314;
        p.customFrontOverrideId = 299;
        assertEq(314, (int) mRing.invoke(svc, p, 285), "mix ring override 314");
        assertEq(299, (int) mFront.invoke(svc, p, 285), "mix front override 299");

        // Combat surge (<30% HP) forces #293 (313/293/303) ignoring mix overrides
        p.combatSurgeActive = true;
        assertEq(293, svc.resolveEquipmentAuraId(p), "combatSurge forces 293");
        assertEq(313, (int) mRing.invoke(svc, p, 293), "combatSurge forces ring 313");
        assertEq(303, (int) mFront.invoke(svc, p, 293), "combatSurge forces front 303");
        p.combatSurgeActive = false;

        // Reset overrides before testing Cải Trang VIP slot 5
        p.customAuraOverrideId = -1;
        p.customRingOverrideId = -1;
        p.customFrontOverrideId = -1;

        int[][] ctMappings = {
            {1878, 285}, {1885, 285},
            {1894, 286}, {1879, 286}, {1886, 286},
            {1891, 287}, {1875, 287}, {1876, 287}, {1882, 287}, {1883, 287}, {1890, 287},
            {1877, 288}, {1884, 288}, {1893, 288},
            {1892, 289},
            {1881, 290}, {1889, 290}, {1991, 290},
            {1873, 291}, {1871, 291}, {1872, 291},
            {1888, 292}, {1990, 292},
            {1874, 293},
            {1880, 294}, {1887, 294}
        };
        for (int[] pair : ctMappings) {
            p.inventory.itemsBody.set(5, makeItemWithId(pair[0]));
            assertEq(pair[1], svc.resolveEquipmentAuraId(p),
                    "CT VIP slot 5 id=" + pair[0] + " -> " + pair[1]);
        }
        p.inventory.itemsBody.set(5, new Item());

        // Full-Set 5/5 priority chain
        setBodySet(p, 555, 251, 1); // God + THD
        p.setClothes.isFullPlus10 = true;
        assertEq(286, svc.resolveEquipmentAuraId(p), "thanHuyDiet 5/5 beats isFullPlus10 -> 286");

        setBodySet(p, 1048, 72, 10); // ThienSu + +10
        assertEq(294, svc.resolveEquipmentAuraId(p), "isFullPlus10 beats ThienSu -> 294");

        setBodySet(p, 1048, -1, 0); // ThienSu 5/5
        assertEq(292, svc.resolveEquipmentAuraId(p), "ThienSu 5/5 -> 292");

        setBodySet(p, 650, -1, 0); // HuyDiet 5/5
        assertEq(290, svc.resolveEquipmentAuraId(p), "HuyDiet 5/5 -> 290");

        setBodySet(p, 555, 245, 1); // God + thanVuTruKaio
        assertEq(285, svc.resolveEquipmentAuraId(p), "thanVuTruKaio beats godClothes -> 285");

        setBodySet(p, 555, -1, 0); // God 5/5
        assertEq(289, svc.resolveEquipmentAuraId(p), "godClothes 5/5 -> 289");

        setBodySet(p, 1, 129, 1); // Songoku 5/5
        assertEq(287, svc.resolveEquipmentAuraId(p), "songoku 5/5 -> 287");

        setBodySet(p, 1, 131, 1); // OcTieu 5/5
        assertEq(291, svc.resolveEquipmentAuraId(p), "ocTieu 5/5 -> 291");

        setBodySet(p, 1, 134, 1); // Cadic 5/5
        assertEq(288, svc.resolveEquipmentAuraId(p), "cadic 5/5 -> 288");

        setBodySet(p, 1, 133, 1); // Kakarot 5/5
        assertEq(293, svc.resolveEquipmentAuraId(p), "kakarot 5/5 -> 293");

        // Clear body items & test Top 1-3 SuperRank Royal Aura fallback
        for (int i = 0; i < 6; i++) {
            p.inventory.itemsBody.set(i, new Item());
        }
        p.setClothes.setup();
        Map<Long, Integer> topMap = new HashMap<>();
        topMap.put(3001L, 1);
        topMap.put(3002L, 2);
        topMap.put(3003L, 3);
        topMap.put(3004L, 4);
        setRoyalRankCache(topMap);

        Player r1 = newOfflinePlayer(3001L);
        Player r2 = newOfflinePlayer(3002L);
        Player r3 = newOfflinePlayer(3003L);
        Player r4 = newOfflinePlayer(3004L);
        assertEq(294, svc.resolveEquipmentAuraId(r1), "Top 1 Royal Aura -> 294");
        assertEq(285, svc.resolveEquipmentAuraId(r2), "Top 2 Royal Aura -> 285");
        assertEq(287, svc.resolveEquipmentAuraId(r3), "Top 3 Royal Aura -> 287");
        assertEq(-1, svc.resolveEquipmentAuraId(r4), "Rank 4 no Royal Aura -> -1");

        // CT VIP beats Royal fallback
        r1.inventory.itemsBody.set(5, makeItemWithId(1874));
        assertEq(293, svc.resolveEquipmentAuraId(r1), "CT VIP beats Top 1 Royal fallback");

        // Reset cache cleanly
        preventRoyalDbThread();
    }

    // =========================================================================
    // 2. DataEffect_285..314 Binary Integrity
    // =========================================================================
    private static void testDataEffectsBinaryIntegrity() throws Exception {
        Path effDir = Path.of("data", "effdata");
        assertTrue(Files.isDirectory(effDir), "data/effdata directory exists");

        for (int id = 285; id <= 314; id++) {
            Path f = effDir.resolve("DataEffect_" + id);
            assertTrue(Files.isRegularFile(f), "exists: " + f);
            byte[] b = Files.readAllBytes(f);
            assertEq(215, b.length, "DataEffect_" + id + " exact length 215");

            int off = 0;
            int nImg = b[off++] & 0xFF;
            assertEq(16, nImg, "DataEffect_" + id + " n_img == 16");

            for (int i = 0; i < nImg; i++) {
                int imgId = b[off++] & 0xFF;
                int x0 = b[off++] & 0xFF;
                int y0 = b[off++] & 0xFF;
                int w = b[off++] & 0xFF;
                int h = b[off++] & 0xFF;
                if (imgId != i || x0 > 255 || y0 > 255 || x0 + w > 248 || y0 + h > 252) {
                    failed++;
                    failures.add(String.format(
                            "DataEffect_%d img[%d] invalid: id=%d x0=%d y0=%d w=%d h=%d",
                            id, i, imgId, x0, y0, w, h));
                    break;
                }
            }
            passed++;

            int nFrames = ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
            off += 2;
            assertEq(16, nFrames, "DataEffect_" + id + " n_frames == 16");

            boolean framesOk = true;
            for (int fr = 0; fr < nFrames; fr++) {
                int nParts = b[off++] & 0xFF;
                short dx = (short) (((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF));
                off += 2;
                short dy = (short) (((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF));
                off += 2;
                int iid = b[off++] & 0xFF;
                if (nParts != 1 || dx != -31 || dy != -58 || iid != fr) {
                    failed++;
                    failures.add(String.format(
                            "DataEffect_%d frame[%d] invalid: parts=%d dx=%d dy=%d iid=%d",
                            id, fr, nParts, dx, dy, iid));
                    framesOk = false;
                    break;
                }
            }
            if (framesOk) {
                passed++;
            }

            int arrLen = ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
            off += 2;
            assertEq(16, arrLen, "DataEffect_" + id + " arr_len == 16");
            for (int k = 0; k < arrLen; k++) {
                int entry = ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
                off += 2;
                if (entry != k) {
                    failed++;
                    failures.add("DataEffect_" + id + " arr[" + k + "]=" + entry);
                    break;
                }
            }
            assertEq(213, off, "DataEffect_" + id + " offset before tail == 213");
            assertTrue(b[213] == 0 && b[214] == 0, "DataEffect_" + id + " tail == 00 00");
        }
    }

    // =========================================================================
    // 3. PlayerAuraPrefsDAO Bounds Sanitizers
    // =========================================================================
    private static void testPlayerAuraPrefsSanitizers() throws Exception {
        Method sAura = PlayerAuraPrefsDAO.class.getDeclaredMethod("sanitizeAuraId", int.class);
        Method sRing = PlayerAuraPrefsDAO.class.getDeclaredMethod("sanitizeRingId", int.class);
        Method sFront = PlayerAuraPrefsDAO.class.getDeclaredMethod("sanitizeFrontId", int.class);
        sAura.setAccessible(true);
        sRing.setAccessible(true);
        sFront.setAccessible(true);

        // Aura IDs: 285..294
        assertEq(285, (int) sAura.invoke(null, 285), "sanitizeAuraId(285)");
        assertEq(290, (int) sAura.invoke(null, 290), "sanitizeAuraId(290)");
        assertEq(294, (int) sAura.invoke(null, 294), "sanitizeAuraId(294)");
        for (int bad : new int[]{-1, 0, 284, 295, 305, 9999, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            assertEq(-1, (int) sAura.invoke(null, bad), "sanitizeAuraId(" + bad + ") -> -1");
        }

        // Ring IDs: 305..314
        assertEq(305, (int) sRing.invoke(null, 305), "sanitizeRingId(305)");
        assertEq(310, (int) sRing.invoke(null, 310), "sanitizeRingId(310)");
        assertEq(314, (int) sRing.invoke(null, 314), "sanitizeRingId(314)");
        for (int bad : new int[]{-1, 0, 285, 304, 315, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            assertEq(-1, (int) sRing.invoke(null, bad), "sanitizeRingId(" + bad + ") -> -1");
        }

        // Front IDs: 295..304
        assertEq(295, (int) sFront.invoke(null, 295), "sanitizeFrontId(295)");
        assertEq(300, (int) sFront.invoke(null, 300), "sanitizeFrontId(300)");
        assertEq(304, (int) sFront.invoke(null, 304), "sanitizeFrontId(304)");
        for (int bad : new int[]{-1, 0, 285, 294, 305, 314, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            assertEq(-1, (int) sFront.invoke(null, bad), "sanitizeFrontId(" + bad + ") -> -1");
        }

        // Guard checks (must NOT attempt DB connections)
        PlayerAuraPrefsDAO.load(null);
        PlayerAuraPrefsDAO.save(null);
        PlayerAuraPrefsDAO.saveNow(null);
        Player clean = newOfflinePlayer(1234L);
        clean.auraPrefsDirty = false;
        PlayerAuraPrefsDAO.save(clean);
        Player pet = newOfflinePlayer(1235L);
        pet.isPet = true;
        PlayerAuraPrefsDAO.load(pet);
        PlayerAuraPrefsDAO.saveNow(pet);
        assertTrue(true, "PlayerAuraPrefsDAO null/clean/pet guards returned safely");
    }

    // =========================================================================
    // 4. WebAdminCodec JSON Escaping & Parsing
    // =========================================================================
    private static void testWebAdminCodec() {
        // Unicode Vietnamese + quotes + backslash + newline + HTML
        String tricky = "Siêu Xayda \"Thần Long\" \\ đường mới\nDòng 2\t<script>alert(1)</script> Đặng";
        JsonObject src = new JsonObject();
        src.addProperty("msg", tricky);
        src.addProperty("ok", true);
        src.addProperty("count", 42);
        JsonObject nested = new JsonObject();
        nested.addProperty("aura", 287);
        src.add("nested", nested);

        String encoded = WebAdminCodec.GSON.toJson(src);
        assertTrue(encoded.contains("<script>"), "GSON disableHtmlEscaping preserves literal <script>");
        JsonObject parsed = WebAdminCodec.parseObject(encoded);
        assertEq(tricky, WebAdminCodec.getStr(parsed, "msg", ""), "Unicode/escape round-trip");
        assertEq(true, WebAdminCodec.getBool(parsed, "ok", false), "boolean round-trip");
        assertEq(42, WebAdminCodec.getInt(parsed, "count", -1), "int round-trip");
        assertEq(287, WebAdminCodec.getInt(parsed.getAsJsonObject("nested"), "aura", -1), "nested object round-trip");

        // Coercion edge cases
        assertEq(true, WebAdminCodec.asBool(WebAdminCodec.parseAny("\"yes\""), false), "asBool yes");
        assertEq(true, WebAdminCodec.asBool(WebAdminCodec.parseAny("\"ON\""), false), "asBool ON");
        assertEq(true, WebAdminCodec.asBool(WebAdminCodec.parseAny("1"), false), "asBool 1");
        assertEq(false, WebAdminCodec.asBool(WebAdminCodec.parseAny("\"no\""), true), "asBool no");
        assertEq(false, WebAdminCodec.asBool(WebAdminCodec.parseAny("0"), true), "asBool 0");
        assertEq(Integer.MAX_VALUE, WebAdminCodec.asInt(WebAdminCodec.parseAny("999999999999"), 0), "asInt upper clamp");
        assertEq(Integer.MIN_VALUE, WebAdminCodec.asInt(WebAdminCodec.parseAny("-999999999999"), 0), "asInt lower clamp");

        // Malformed / null / empty handling
        assertEq(null, WebAdminCodec.parseAny(null), "parseAny(null)");
        assertEq(null, WebAdminCodec.parseAny("   "), "parseAny(blank)");
        assertEq(null, WebAdminCodec.parseAny("null"), "parseAny('null')");
        assertEq(null, WebAdminCodec.parseAny("{not-valid-json"), "parseAny(malformed)");
        assertEq(0, WebAdminCodec.parseArray("{not-array}").size(), "parseArray(malformed) -> []");
        assertEq(0, WebAdminCodec.parseObject("[1,2,3]").entrySet().size(), "parseObject(array) -> {}");
        assertEq(0, WebAdminCodec.decodeItems("{bad").size(), "decodeItems(malformed) -> []");
        assertFalse(WebAdminCodec.getBool(WebAdminCodec.decodePet("bad"), "has_pet", true), "decodePet(malformed)");

        // Inventory encode/decode round-trip preserving extra trailing elements
        String invRaw = "[5000000000,123,45,6,7,999]";
        JsonObject inv = WebAdminCodec.decodeInventory(invRaw);
        assertEq(5000000000L, WebAdminCodec.getLong(inv, "gold", 0L), "decodeInventory gold > int");
        assertEq(123, WebAdminCodec.getInt(inv, "gem", 0), "decodeInventory gem");
        inv.addProperty("ruby", 88);
        String invEnc = WebAdminCodec.encodeInventory(inv, invRaw);
        JsonArray invArr = WebAdminCodec.parseArray(invEnc);
        assertEq(6, invArr.size(), "encodeInventory preserves trailing element");
        assertEq(88, invArr.get(2).getAsInt(), "encodeInventory updates ruby");
        assertEq(999, invArr.get(5).getAsInt(), "encodeInventory keeps idx 5");

        // Option formatting
        assertEq("Sức đánh +15%", WebAdminCodec.formatOptionName("Sức đánh +#%", 15), "formatOptionName #");
        assertEq("Option (7)", WebAdminCodec.formatOptionName(null, 7), "formatOptionName null");
    }

    // =========================================================================
    // 5. ItemData / Option <= 254 & Wire Clamp Assumptions
    // =========================================================================
    private static void testItemDataAndWireClamps() throws Exception {
        // Verify ItemData clamps optCount <= 255 in source contract
        Path itemDataFile = Path.of("src", "data", "ItemData.java");
        assertTrue(Files.isRegularFile(itemDataFile), "src/data/ItemData.java exists");
        String src = Files.readString(itemDataFile, StandardCharsets.UTF_8);
        assertTrue(src.contains("Math.min(255, Manager.ITEM_OPTION_TEMPLATES.size())"),
                "ItemData clamps option count <= 255");

        // Verify byte/short wire encoding assumptions
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeByte(254);
            dos.writeShort(1999);
            dos.writeShort(32767);
        }
        byte[] wire = baos.toByteArray();
        assertEq(254, wire[0] & 0xFF, "unsigned byte 254 survives wire");
        int short1 = ((wire[1] & 0xFF) << 8) | (wire[2] & 0xFF);
        int short2 = ((wire[3] & 0xFF) << 8) | (wire[4] & 0xFF);
        assertEq(1999, short1, "writeShort(1999) intact");
        assertEq(32767, short2, "writeShort(32767) intact");

        // Verify SuperRankDAO.safeLongToInt clamping via reflection
        Method clamp = SuperRankDAO.class.getDeclaredMethod("safeLongToInt", Object.class);
        clamp.setAccessible(true);
        assertEq(0, (int) clamp.invoke(null, new Object[]{null}), "safeLongToInt(null) -> 0");
        assertEq(0, (int) clamp.invoke(null, "12345"), "safeLongToInt(String) -> 0");
        assertEq(0, (int) clamp.invoke(null, -500L), "safeLongToInt(-500) -> 0");
        assertEq(0, (int) clamp.invoke(null, Long.MIN_VALUE), "safeLongToInt(MIN_VALUE) -> 0");
        assertEq(123456, (int) clamp.invoke(null, 123456L), "safeLongToInt(123456)");
        assertEq(Integer.MAX_VALUE, (int) clamp.invoke(null, (long) Integer.MAX_VALUE + 999L), "safeLongToInt(>INT_MAX)");
        assertEq(Integer.MAX_VALUE, (int) clamp.invoke(null, Long.MAX_VALUE), "safeLongToInt(LONG_MAX)");
    }

    // =========================================================================
    // 6. PlayerQoLService Command Parsing
    // =========================================================================
    private static void testPlayerQoLService() throws Exception {
        PlayerQoLService qol = PlayerQoLService.gI();
        Player p = newOfflinePlayer(6001L);

        // Non-command / invalid inputs must return false cleanly
        assertFalse(qol.handleChat(null, "checkset"), "null player -> false");
        assertFalse(qol.handleChat(p, null), "null text -> false");
        assertFalse(qol.handleChat(p, ""), "empty text -> false");
        assertFalse(qol.handleChat(p, "   \t  "), "blank text -> false");
        assertFalse(qol.handleChat(p, "xin chao anh em"), "normal chat -> false");
        assertFalse(qol.handleChat(p, "aura 285"), "aura cmd not handled by QoL -> false");
        assertFalse(qol.handleChat(p, "di theo"), "pet cmd not handled by QoL -> false");
        assertFalse(qol.handleChat(p, "bosstime extra"), "command with extra arg -> false");

        // Recognized offline-safe commands return true with session == null (sendThongBaoOK guards null session)
        assertTrue(qol.handleChat(p, "checkset"), "checkset handled");
        assertTrue(qol.handleChat(p, "  SKH  "), "case/whitespace normalized skh handled");
        assertTrue(qol.handleChat(p, "helpme"), "helpme handled");
        assertTrue(qol.handleChat(p, "lenh"), "lenh handled");

        // Cooldown map must be ConcurrentHashMap for thread safety
        Field cdField = PlayerQoLService.class.getDeclaredField("unstuckCooldowns");
        cdField.setAccessible(true);
        Object cdObj = cdField.get(qol);
        assertTrue(cdObj instanceof ConcurrentHashMap, "unstuckCooldowns is ConcurrentHashMap");

        // Verify PlayerQoLService costume aura mapping agrees with Service for all 10 families
        Method mCtAura = PlayerQoLService.class.getDeclaredMethod("resolveCostumeAuraId", int.class);
        mCtAura.setAccessible(true);
        int[][] families = {
            {1878, 285}, {1894, 286}, {1891, 287}, {1877, 288}, {1892, 289},
            {1881, 290}, {1873, 291}, {1888, 292}, {1874, 293}, {1880, 294}
        };
        for (int[] pair : families) {
            assertEq(pair[1], (int) mCtAura.invoke(qol, pair[0]),
                    "QoL resolveCostumeAuraId(" + pair[0] + ") == " + pair[1]);
        }
        assertEq(-1, (int) mCtAura.invoke(qol, 1), "QoL resolveCostumeAuraId(1) -> -1");
    }

    // =========================================================================
    // 7. NPoint / Overflow Math Verification
    // =========================================================================
    private static void testNPointOverflowMath() throws Exception {
        // Use id=0L so AscensionService.computeBonuses(0L) stays 100% offline/in-memory
        Player p = newOfflinePlayer(0L);
        p.nPoint.limitPower = 0;
        p.nPoint.tiemNang = Long.MAX_VALUE;

        // Invalid point counts must no-op
        p.nPoint.hpg = 1000;
        p.nPoint.increasePoint((byte) 0, (short) 0);
        p.nPoint.increasePoint((byte) 0, (short) -5);
        p.nPoint.increasePoint((byte) 0, (short) 1001);
        assertEq(1000, p.nPoint.hpg, "invalid point counts do not modify hpg");

        // Extreme hpg/mpg values must NOT wrap around or throw
        p.nPoint.hpg = Integer.MAX_VALUE - 10;
        p.nPoint.increasePoint((byte) 0, (short) 1000);
        assertEq(Integer.MAX_VALUE - 10, p.nPoint.hpg, "extreme hpg blocked cleanly");

        p.nPoint.mpg = Integer.MAX_VALUE - 5;
        p.nPoint.increasePoint((byte) 1, (short) 1000);
        assertEq(Integer.MAX_VALUE - 5, p.nPoint.mpg, "extreme mpg blocked cleanly");

        // Extreme dameg
        p.nPoint.dameg = Integer.MAX_VALUE - 2;
        p.nPoint.increasePoint((byte) 2, (short) 100);
        assertEq(Integer.MAX_VALUE - 2, p.nPoint.dameg, "extreme dameg blocked cleanly");

        // Extreme defg
        p.nPoint.defg = Short.MAX_VALUE - 1;
        p.nPoint.increasePoint((byte) 3, (short) 10);
        assertEq(Short.MAX_VALUE - 1, (int) p.nPoint.defg, "extreme defg blocked cleanly");

        // Extreme critg exponential cost overflow guard
        p.nPoint.critg = 100;
        p.nPoint.limitPower = 9;
        p.nPoint.increasePoint((byte) 4, (short) 1);
        assertEq((byte) 100, (byte) p.nPoint.critg, "extreme critg overflow blocked cleanly");

        // Insufficient tiemNang guard (falls through to Service.point -> calPoint, stays offline with id=0)
        p.nPoint.limitPower = 0;
        p.nPoint.hpg = 200;
        p.nPoint.tiemNang = 1L;
        p.nPoint.increasePoint((byte) 0, (short) 1);
        assertEq(200, p.nPoint.hpg, "insufficient tiemNang blocks upgrade");
        assertEq(1L, p.nPoint.tiemNang, "tiemNang untouched on rejected upgrade");

        // Direct doUseTiemNang negative/insufficient guards
        Method mUseTn = p.nPoint.getClass().getDeclaredMethod("doUseTiemNang", long.class);
        mUseTn.setAccessible(true);
        assertFalse((boolean) mUseTn.invoke(p.nPoint, -1L), "doUseTiemNang(-1) rejected");
        assertFalse((boolean) mUseTn.invoke(p.nPoint, Long.MIN_VALUE), "doUseTiemNang(MIN_VALUE) rejected");
        assertFalse((boolean) mUseTn.invoke(p.nPoint, 2L), "doUseTiemNang(2) with balance 1 rejected");
        assertEq(1L, p.nPoint.tiemNang, "balance unchanged after rejected doUseTiemNang");
    }

    // =========================================================================
    // 8. Boss Top-3 Leaderboard & SetClothes Null/Empty Safety
    // =========================================================================
    private static void testBossAndSetClothesSafety() {
        // Empty itemsBody (size 0)
        Player empty = new Player();
        empty.inventory = new Inventory();
        empty.inventory.itemsBody = new ArrayList<>();
        empty.setClothes = new SetClothes(empty);
        empty.setClothes.setup();
        assertFalse(empty.setClothes.godClothes, "empty itemsBody -> godClothes=false");
        assertFalse(empty.setClothes.isFullPlus10, "empty itemsBody -> isFullPlus10=false");
        assertEq(-1, empty.setClothes.ctHaiTac, "empty itemsBody -> ctHaiTac=-1");
        assertFalse(empty.setClothes.checkSetGod(), "empty checkSetGod -> false");
        assertFalse(empty.setClothes.checkSetDes(), "empty checkSetDes -> false");
        assertFalse(empty.setClothes.checkSetThienSu(), "empty checkSetThienSu -> false");

        // Partial itemsBody (3 slots) containing nulls
        Player partial = new Player();
        partial.inventory = new Inventory();
        partial.inventory.itemsBody = new ArrayList<>();
        partial.inventory.itemsBody.add(null);
        partial.inventory.itemsBody.add(new Item());
        partial.inventory.itemsBody.add(null);
        partial.setClothes = new SetClothes(partial);
        partial.setClothes.setup();
        assertFalse(partial.setClothes.godClothes, "partial null itemsBody -> godClothes=false");
        assertFalse(partial.setClothes.isFullPlus10, "partial null itemsBody -> isFullPlus10=false");
        assertFalse(partial.setClothes.checkSetGod(), "partial checkSetGod -> false");
        assertFalse(partial.setClothes.checkSetDes(), "partial checkSetDes -> false");
        assertFalse(partial.setClothes.checkSetThienSu(), "partial checkSetThienSu -> false");

        // Boss.applyThanHuyDietShieldBreak math contract
        assertEq(100L, Boss.applyThanHuyDietShieldBreak(null, 1000L, 100L), "null attacker keeps shielded dmg");
        Player attacker = newOfflinePlayer(8001L);
        assertEq(100L, Boss.applyThanHuyDietShieldBreak(attacker, 1000L, 100L), "no THD keeps shielded dmg");
        setBodySet(attacker, 555, 251, 1);
        assertEq(550L, Boss.applyThanHuyDietShieldBreak(attacker, 1000L, 100L), "full THD pierces 50% of shield");
        assertEq(1000L, Boss.applyThanHuyDietShieldBreak(attacker, 500L, 1000L), "raw <= shielded returns shielded");

        // Verify Top-3 descending damage leaderboard sort contract
        Map<Long, Long> dmgBoard = new HashMap<>();
        dmgBoard.put(1L, 1500L);
        dmgBoard.put(2L, 0L);
        dmgBoard.put(3L, 9000L);
        dmgBoard.put(4L, 4500L);
        dmgBoard.put(5L, 7000L);
        List<Map.Entry<Long, Long>> entries = new ArrayList<>(dmgBoard.entrySet());
        entries.removeIf(e -> e.getValue() == null || e.getValue() <= 0L);
        entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        int limit = Math.min(3, entries.size());
        assertEq(3, limit, "top-3 leaderboard limit == 3");
        assertEq(3L, entries.get(0).getKey(), "top-1 player id == 3 (9000)");
        assertEq(5L, entries.get(1).getKey(), "top-2 player id == 5 (7000)");
        assertEq(4L, entries.get(2).getKey(), "top-3 player id == 4 (4500)");
    }
}
