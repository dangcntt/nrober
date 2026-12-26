import boss.Android.DrKore;
import boss.Boss;
import boss.BossData;
import boss.Boss_Manager.BossManager;
import boss.giai_cuu_mi_nuong.TuongGiuThanh;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import consts.ConstMap;
import consts.ConstPlayer;
import database.PlayerAuraPrefsDAO;
import database.RewardInboxDAO;
import database.SuperRankDAO;
import item.Item;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import map.Zone;
import matches.ThachDau;
import matches.dai_hoi_vo_thuat.DeathOrAliveArena;
import matches.dai_hoi_vo_thuat.WorldMartialArtsTournament;
import player.Inventory;
import player.Pet;
import player.Player;
import player.SetClothes;
import player_badges.BadgesData;
import player_system.Template;
import server.DBConnecter;
import server.Manager;
import server.webadmin.WebAdminCodec;
import server.webadmin.WebAdminGameOps;
import services.InventoryService;
import services.PlayerQoLService;
import services.Service;
import services.SkillService;
import services_func.LuckyRound;
import skill.Skill;
import task.BadgesTask;
import task.BadgesTaskService;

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
        runSuite("7. NPoint / SkillService Overflow Math Verification", RunCoreSelfTests::testNPointOverflowMath);
        runSuite("8. Boss Top-3 Leaderboard & SetClothes Null/Empty Safety", RunCoreSelfTests::testBossAndSetClothesSafety);
        runSuite("9. RewardInboxDAO Dual JSON Format Parser & VALID_SOURCES", RunCoreSelfTests::testRewardInboxParser);
        runSuite("10. DBConnecter.ensureVietnamTimezone", RunCoreSelfTests::testDbTimezoneHelper);
        runSuite("11. Matches & LuckyRound Safety", RunCoreSelfTests::testMatchesAndLuckyRoundSafety);
        runSuite("12. Boss Overrides & WebAdmin Safety", RunCoreSelfTests::testBossOverridesAndWebAdminSafety);
        runSuite("13. Combine & BT4 Invariants", RunCoreSelfTests::testCombineAndBt4Invariants);
        runSuite("14. Auth Guards & VIP Wipe Regression", RunCoreSelfTests::testAuthGuardsAndVipWipeRegression);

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

        Field retry = Service.class.getDeclaredField("nextTopRoyalRetryMs");
        retry.setAccessible(true);
        retry.setLong(null, Long.MAX_VALUE);

        Field loaded = Service.class.getDeclaredField("topRoyalCacheLoaded");
        loaded.setAccessible(true);
        loaded.setBoolean(null, true);

        Field cache = Service.class.getDeclaredField("topRoyalRankCache");
        cache.setAccessible(true);
        cache.set(null, Collections.emptyMap());
    }

    private static void setRoyalRankCache(Map<Long, Integer> map) throws Exception {
        Field ts = Service.class.getDeclaredField("lastTopRoyalRefreshMs");
        ts.setAccessible(true);
        ts.setLong(null, System.currentTimeMillis());

        Field retry = Service.class.getDeclaredField("nextTopRoyalRetryMs");
        retry.setAccessible(true);
        retry.setLong(null, Long.MAX_VALUE);

        Field loaded = Service.class.getDeclaredField("topRoyalCacheLoaded");
        loaded.setAccessible(true);
        loaded.setBoolean(null, true);

        Field cache = Service.class.getDeclaredField("topRoyalRankCache");
        cache.setAccessible(true);
        cache.set(null, map);
    }

    private static Zone newOfflineZone(int mapId, int zoneId, byte mapType) {
        map.Map m = new map.Map(mapId, "TestMap_" + mapId, (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                mapType, new int[][]{{0}}, new int[0], 1, 20, new ArrayList<>());
        Zone z = new Zone(m, zoneId, 20);
        return z;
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

        // Dynamic Combat Aura (<30% HP activates #293, >=35% clears, 30..35% hysteresis holds)
        svc.checkDynamicCombatAura(null);
        Player surgePl = newOfflinePlayer(3100L);
        surgePl.nPoint.hpMax = 1000;
        surgePl.nPoint.hp = 200;
        surgePl.dynamicCombatAura = true;
        surgePl.customAuraOverrideId = 285;
        svc.checkDynamicCombatAura(surgePl); // zone == null -> no-op
        assertFalse(surgePl.combatSurgeActive, "checkDynamicCombatAura zone==null is no-op");

        Zone zoneA = newOfflineZone(0, 0, ConstMap.MAP_NORMAL);
        Zone zoneB = newOfflineZone(0, 1, ConstMap.MAP_NORMAL);
        surgePl.zone = zoneA;
        surgePl.isBot = true;
        svc.checkDynamicCombatAura(surgePl);
        assertFalse(surgePl.combatSurgeActive, "checkDynamicCombatAura bot is no-op");
        surgePl.isBot = false;

        // Trigger surge at 20% HP
        svc.checkDynamicCombatAura(surgePl);
        assertTrue(surgePl.combatSurgeActive, "checkDynamicCombatAura activates surge at 20% HP");
        assertEq(293, surgePl.activeEquipAuraId, "surge sets activeEquipAuraId=293");
        assertEq(313, surgePl.activeRingEffId, "surge sets activeRingEffId=313");
        assertEq(303, surgePl.activeFrontEffId, "surge sets activeFrontEffId=303");

        // Hysteresis band: 32% HP keeps surge active
        surgePl.nPoint.hp = 320;
        svc.checkDynamicCombatAura(surgePl);
        assertTrue(surgePl.combatSurgeActive, "hysteresis keeps surge active at 32% HP");

        // Recovery: 35% HP deactivates surge & restores override aura #285
        surgePl.nPoint.hp = 350;
        svc.checkDynamicCombatAura(surgePl);
        assertFalse(surgePl.combatSurgeActive, "checkDynamicCombatAura clears surge at 35% HP");
        assertEq(285, surgePl.activeEquipAuraId, "after surge clears, override aura #285 restored");

        // Disabling dynamicCombatAura while surging clears surge immediately
        surgePl.nPoint.hp = 100;
        svc.checkDynamicCombatAura(surgePl);
        assertTrue(surgePl.combatSurgeActive, "surge re-triggered at 10% HP");
        surgePl.dynamicCombatAura = false;
        svc.checkDynamicCombatAura(surgePl);
        assertFalse(surgePl.combatSurgeActive, "dynamicCombatAura=false clears surge");
        assertEq(285, surgePl.activeEquipAuraId, "override #285 restored after dynamicCombatAura=false");

        // hideEquipAura while surging clears surge immediately
        surgePl.dynamicCombatAura = true;
        surgePl.nPoint.hp = 100;
        svc.checkDynamicCombatAura(surgePl);
        assertTrue(surgePl.combatSurgeActive, "surge active before hideEquipAura");
        surgePl.hideEquipAura = true;
        svc.checkDynamicCombatAura(surgePl);
        assertFalse(surgePl.combatSurgeActive, "hideEquipAura=true clears surge");
        assertEq(-1, surgePl.activeEquipAuraId, "hideEquipAura=true clears activeEquipAuraId");
        surgePl.hideEquipAura = false;

        // Verify Santa & FeatureTestCommands clear combatSurgeActive on override (source contract)
        String santaSrc = Files.readString(Path.of("src", "npc_list", "Santa.java"), StandardCharsets.UTF_8);
        String ftcSrc = Files.readString(Path.of("src", "server", "FeatureTestCommands.java"), StandardCharsets.UTF_8);
        assertTrue(santaSrc.contains("player.combatSurgeActive = false;"),
                "Santa.java clears combatSurgeActive on override");
        assertTrue(ftcSrc.contains("player.combatSurgeActive = false;"),
                "FeatureTestCommands.java clears combatSurgeActive on override");

        // Pet Aura Sync & clearPetAura (null/offline/same-zone/different-zone/sync-off)
        svc.clearPetAura(null);
        svc.syncPetAura(null, true);
        Player master = newOfflinePlayer(3200L);
        master.zone = zoneA;
        master.activeEquipAuraId = 287;
        master.activeRingEffId = 307;
        master.activeFrontEffId = 297;
        Pet pet = new Pet(master);
        pet.id = -3200L;
        pet.zone = zoneA;
        master.pet = pet;

        master.petAuraSync = false;
        svc.syncPetAura(master, true);
        assertEq(-1, master.activePetAuraId, "petAuraSync=false leaves activePetAuraId=-1");
        assertEq(-1, pet.activeEquipAuraId, "petAuraSync=false leaves pet aura=-1");

        master.petAuraSync = true;
        svc.syncPetAura(master, false);
        assertEq(287, master.activePetAuraId, "syncPetAura sets master.activePetAuraId=287");
        assertEq(287, pet.activeEquipAuraId, "syncPetAura sets pet.activeEquipAuraId=287");
        assertEq(307, pet.activeRingEffId, "syncPetAura sets pet.activeRingEffId=307");
        assertEq(297, pet.activeFrontEffId, "syncPetAura sets pet.activeFrontEffId=297");

        // Moving pet to a different zone clears pet aura
        pet.zone = zoneB;
        svc.syncPetAura(master, false);
        assertEq(-1, master.activePetAuraId, "different zone clears master.activePetAuraId");
        assertEq(-1, pet.activeEquipAuraId, "different zone clears pet.activeEquipAuraId");
        assertEq(-1, pet.activeRingEffId, "different zone clears pet.activeRingEffId");
        assertEq(-1, pet.activeFrontEffId, "different zone clears pet.activeFrontEffId");

        // Re-sync in same zone then explicit clearPetAura
        pet.zone = zoneA;
        svc.syncPetAura(master, true);
        assertEq(287, pet.activeEquipAuraId, "re-synced pet aura=287");
        svc.clearPetAura(master);
        assertEq(-1, master.activePetAuraId, "clearPetAura resets master.activePetAuraId=-1");
        assertEq(-1, pet.activeEquipAuraId, "clearPetAura resets pet.activeEquipAuraId=-1");
        assertEq(-1, pet.activeRingEffId, "clearPetAura resets pet.activeRingEffId=-1");
        assertEq(-1, pet.activeFrontEffId, "clearPetAura resets pet.activeFrontEffId=-1");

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

            boolean imgsOk = true;
            for (int i = 0; i < nImg; i++) {
                int imgId = b[off++] & 0xFF;
                int x0 = b[off++] & 0xFF;
                int y0 = b[off++] & 0xFF;
                int w = b[off++] & 0xFF;
                int h = b[off++] & 0xFF;
                if (imgId != i || x0 > 255 || y0 > 255 || w > 255 || h > 255 || x0 + w > 248 || y0 + h > 252) {
                    failed++;
                    failures.add(String.format(
                            "DataEffect_%d img[%d] invalid: id=%d x0=%d y0=%d w=%d h=%d",
                            id, i, imgId, x0, y0, w, h));
                    imgsOk = false;
                    break;
                }
            }
            if (imgsOk) {
                passed++;
            } else {
                continue;
            }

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
            boolean arrOk = true;
            for (int k = 0; k < arrLen; k++) {
                int entry = ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
                off += 2;
                if (entry != k) {
                    failed++;
                    failures.add("DataEffect_" + id + " arr[" + k + "]=" + entry);
                    arrOk = false;
                    break;
                }
            }
            if (arrOk) {
                passed++;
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

        // Verify isRestrictedMap blocks arenas, dungeon bosses, PvP & offline maps, allows starter villages
        Method mRestricted = PlayerQoLService.class.getDeclaredMethod("isRestrictedMap", int.class);
        mRestricted.setAccessible(true);
        int[] restrictedIds = {111, 112, 113, 129, 131, 132, 133, 146, 155, 165, 169, 170, 171, 173, 186, 187, 188, 85, 114};
        for (int mid : restrictedIds) {
            assertTrue((boolean) mRestricted.invoke(qol, mid), "isRestrictedMap(" + mid + ") == true");
        }
        for (int safeMid : new int[]{0, 7, 14}) {
            assertFalse((boolean) mRestricted.invoke(qol, safeMid), "isRestrictedMap(" + safeMid + ") == false");
        }
        map.Map tempOfflineMap = new map.Map(21999, "OfflineTest", (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                ConstMap.MAP_OFFLINE, new int[][]{{0}}, new int[0], 1, 1, new ArrayList<>());
        Manager.MAPS.add(tempOfflineMap);
        try {
            assertTrue((boolean) mRestricted.invoke(qol, 21999), "isRestrictedMap detects MAP_OFFLINE");
        } finally {
            Manager.MAPS.remove(tempOfflineMap);
        }

        // Verify unstuck blocks Flag-PK, CC states, NRNM, PK type, restricted map, and respects cooldown
        @SuppressWarnings("unchecked")
        Map<Long, Long> cdMap = (Map<Long, Long>) cdObj;
        long baseCdCheck = 6099L;
        cdMap.remove(baseCdCheck);

        // 1. Flag PK blocked
        Player uFlag = newOfflinePlayer(baseCdCheck);
        uFlag.nPoint.hpMax = 1000;
        uFlag.nPoint.hp = 1000;
        uFlag.cFlag = 1;
        assertTrue(qol.handleChat(uFlag, "unstuck"), "unstuck handled when cFlag != 0");
        assertFalse(cdMap.containsKey(baseCdCheck), "unstuck blocked by cFlag does not start cooldown");

        // 2. All CC states blocked
        String[] ccFields = {"isMabuHold", "useTroi", "anTroi", "isBlindDCTT", "isStone", "isSocola", "isThoiMien", "isStun"};
        for (String ccName : ccFields) {
            Player uCc = newOfflinePlayer(baseCdCheck);
            uCc.nPoint.hpMax = 1000;
            uCc.nPoint.hp = 1000;
            Field ccF = uCc.effectSkill.getClass().getDeclaredField(ccName);
            ccF.setAccessible(true);
            ccF.setBoolean(uCc.effectSkill, true);
            assertTrue(qol.handleChat(uCc, "unstuck"), "unstuck handled under CC " + ccName);
            assertFalse(cdMap.containsKey(baseCdCheck), "unstuck blocked by CC " + ccName);
        }

        // 3. NRNM & PvP PK blocked
        Player uNrnm = newOfflinePlayer(baseCdCheck);
        uNrnm.nPoint.hpMax = 1000;
        uNrnm.nPoint.hp = 1000;
        uNrnm.idNRNM = 1;
        assertTrue(qol.handleChat(uNrnm, "unstuck"), "unstuck handled holding NRNM");
        assertFalse(cdMap.containsKey(baseCdCheck), "unstuck blocked when holding NRNM");

        Player uPk = newOfflinePlayer(baseCdCheck);
        uPk.nPoint.hpMax = 1000;
        uPk.nPoint.hp = 1000;
        uPk.typePk = ConstPlayer.PK_PVP;
        assertTrue(qol.handleChat(uPk, "unstuck"), "unstuck handled in PK_PVP");
        assertFalse(cdMap.containsKey(baseCdCheck), "unstuck blocked in PK_PVP");

        // 4. Restricted map (112, 113, 129, 173) blocked
        for (int badMap : new int[]{112, 113, 129, 173}) {
            Player uMap = newOfflinePlayer(baseCdCheck);
            uMap.nPoint.hpMax = 1000;
            uMap.nPoint.hp = 1000;
            uMap.zone = newOfflineZone(badMap, 0, ConstMap.MAP_NORMAL);
            assertTrue(qol.handleChat(uMap, "unstuck"), "unstuck handled in restricted map " + badMap);
            assertFalse(cdMap.containsKey(baseCdCheck), "unstuck blocked in restricted map " + badMap);
        }

        // 5. Active cooldown does NOT overwrite timestamp
        long lockedTs = System.currentTimeMillis();
        cdMap.put(baseCdCheck, lockedTs);
        Player uCd = newOfflinePlayer(baseCdCheck);
        uCd.nPoint.hpMax = 1000;
        uCd.nPoint.hp = 1000;
        assertTrue(qol.handleChat(uCd, "unstuck"), "unstuck handled while on cooldown");
        assertEq(lockedTs, cdMap.get(baseCdCheck), "unstuck cooldown timestamp unchanged while active");
        cdMap.remove(baseCdCheck);

        // 6. Verify bosstime zoneId redaction contract (admin-only zone reveal)
        assertTrue(qol.handleChat(p, "bosstime"), "bosstime handled offline");
        String qolSrc = Files.readString(Path.of("src", "services", "PlayerQoLService.java"), StandardCharsets.UTF_8);
        assertTrue(qolSrc.contains("if (isAdmin)") && qolSrc.contains(" (Khu "),
                "PlayerQoLService gates bosstime zoneId behind isAdmin");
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

        // SkillService mana/reflect/heal long clamping overflow tests
        SkillService ss = SkillService.gI();
        Player skPl = newOfflinePlayer(7001L);
        Skill sk = new Skill();
        sk.template = new Template.SkillTemplate();
        sk.template.id = 0;
        sk.template.manaUseType = 1; // percentage of mpMax
        sk.manaUse = 200; // 200% of Integer.MAX_VALUE would overflow 32-bit int!
        skPl.playerSkill.skillSelect = sk;
        skPl.nPoint.mpMax = Integer.MAX_VALUE;
        skPl.nPoint.mp = Integer.MAX_VALUE;
        assertTrue(ss.canUseSkillWithMana(skPl), "canUseSkillWithMana clamps huge % mpUse to INT_MAX (mp==INT_MAX)");
        skPl.nPoint.mp = Integer.MAX_VALUE - 1;
        assertFalse(ss.canUseSkillWithMana(skPl), "canUseSkillWithMana rejects mp < clamped INT_MAX");

        // setMpAffterUseSkill with huge % manaUse must drain to 0 (no negative wrap)
        skPl.nPoint.mp = Integer.MAX_VALUE;
        Method mSetMp = SkillService.class.getDeclaredMethod("setMpAffterUseSkill", Player.class);
        mSetMp.setAccessible(true);
        mSetMp.invoke(ss, skPl);
        assertEq(0, skPl.nPoint.mp, "setMpAffterUseSkill drains to 0 without overflow wrap");

        // Negative manaUse % clamps to 0 -> allowed and mp unchanged
        sk.manaUse = -50;
        skPl.nPoint.mp = 100;
        assertTrue(ss.canUseSkillWithMana(skPl), "canUseSkillWithMana clamps negative % mpUse to 0");
        mSetMp.invoke(ss, skPl);
        assertEq(100, skPl.nPoint.mp, "setMpAffterUseSkill leaves mp=100 for clamped negative %");

        // phanSatThuong real reflection overflow clamping (10B * 500% -> clamped to INT_MAX -> hp - 1)
        Player refAtt = newOfflinePlayer(7002L);
        refAtt.zone = newOfflineZone(0, 0, ConstMap.MAP_NORMAL);
        refAtt.nPoint.hpMax = 1000;
        refAtt.nPoint.hp = 500;
        Player refTarget = newOfflinePlayer(7003L);
        refTarget.nPoint.tlPST = 500;
        Method mPst = SkillService.class.getDeclaredMethod("phanSatThuong", Player.class, Player.class, long.class);
        mPst.setAccessible(true);
        mPst.invoke(ss, refAtt, refTarget, 10_000_000_000L);
        assertEq(1, refAtt.nPoint.hp, "phanSatThuong clamps 50B reflect damage safely to hp-1 (no wrap)");

        // Verify SkillService hutHPMP uses long clamping (source contract + math bounds check)
        String ssSrc = Files.readString(Path.of("src", "services", "SkillService.java"), StandardCharsets.UTF_8);
        assertTrue(ssSrc.contains("long rawHpHoi = Math.max(0L, dame) * (long) Math.max(0, tiLeHutHp) / 100L;"),
                "SkillService.hutHPMP computes rawHpHoi in long");
        assertTrue(ssSrc.contains("int hpHoi = (int) Math.min((long) Integer.MAX_VALUE, Math.max(0L, rawHpHoi));"),
                "SkillService.hutHPMP clamps hpHoi to [0, INT_MAX]");
        assertTrue(ssSrc.contains("int mpHoi = (int) Math.min((long) Integer.MAX_VALUE, Math.max(0L, rawMpHoi));"),
                "SkillService.hutHPMP clamps mpHoi to [0, INT_MAX]");
        long hugeHeal = (long) Math.min((long) Integer.MAX_VALUE, Math.max(0L, Math.max(0L, 100_000_000_000L) * 100L / 100L));
        assertEq((long) Integer.MAX_VALUE, hugeHeal, "huge heal formula clamps to INT_MAX");
    }

    // =========================================================================
    // 8. Boss Top-3 Leaderboard & SetClothes Null/Empty Safety
    // =========================================================================
    private static void testBossAndSetClothesSafety() throws Exception {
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

        // Test REAL Boss leaderboard fields & logic (pet->master merge, bot/boss skip, hp clamp, clear)
        BossData bData = new BossData("SelfTestBoss", (byte) 0, new short[]{0, 0, 0, 0, 0, 0},
                100, new int[]{10_000}, new int[]{0}, new int[0][0],
                new String[0], new String[0], new String[0], 0);
        Boss testBoss = new Boss(-999991, true, true, bData) {
            @Override
            public void setDie(Player plAtt) {
                // Keep 100% offline in test (avoid NgocRongNamecService.gI() map lookup)
            }

            @Override
            public void die(Player plKill) {
                // Keep 100% offline in test
            }

            @Override
            public void reward(Player plKill) {
            }
        };
        try {
            testBoss.name = "SelfTestBoss";
            testBoss.nPoint.hpMax = 20_000;
            testBoss.nPoint.hp = 10_000;
            testBoss.nPoint.tlNeDon = 0;
            testBoss.zone = newOfflineZone(0, 0, ConstMap.MAP_NORMAL);

            Player p1 = newOfflinePlayer(8101L);
            Player p2 = newOfflinePlayer(8102L);
            Pet p2Pet = new Pet(p2);
            p2Pet.id = -8102L;
            Player pBot = newOfflinePlayer(8103L);
            pBot.isBot = true;

            Field fLb = Boss.class.getDeclaredField("dmgLeaderboard");
            Field fNames = Boss.class.getDeclaredField("dmgNames");
            fLb.setAccessible(true);
            fNames.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<Long, Long> lb = (Map<Long, Long>) fLb.get(testBoss);
            @SuppressWarnings("unchecked")
            Map<Long, String> names = (Map<Long, String>) fNames.get(testBoss);

            testBoss.injured(p1, 2_000L, true, false);
            testBoss.injured(p2, 1_500L, true, false);
            testBoss.injured(p2Pet, 3_000L, true, false); // should merge onto p2 (total 4500)
            testBoss.injured(pBot, 1_000L, true, false);  // should be excluded from leaderboard
            // remaining hp = 2500 -> hit for 9_000 must clamp actualDamage to 2500
            testBoss.injured(p1, 9_000L, true, false);

            assertEq(2, lb.size(), "Boss.dmgLeaderboard tracks only 2 real owners (bot excluded, pet merged)");
            assertEq(4_500L, lb.get(8101L), "Boss.dmgLeaderboard clamps lethal hit to hpBefore (2000+2500)");
            assertEq(4_500L, lb.get(8102L), "Boss.dmgLeaderboard merges Pet damage onto master");
            assertEq(null, lb.get(8103L), "Boss.dmgLeaderboard excludes bot");
            assertEq("SelfTest_8101", names.get(8101L), "Boss.dmgNames records p1 name");
            assertEq("SelfTest_8102", names.get(8102L), "Boss.dmgNames records master name");

            Method mBroadcast = Boss.class.getDeclaredMethod("broadcastTopDamageSummary");
            mBroadcast.setAccessible(true);
            mBroadcast.invoke(testBoss); // must run cleanly with empty/sessionless zone
            assertTrue(true, "Boss.broadcastTopDamageSummary executed safely offline");

            Method mClear = Boss.class.getDeclaredMethod("clearDamageLeaderboard");
            mClear.setAccessible(true);
            mClear.invoke(testBoss);
            assertTrue(lb.isEmpty(), "Boss.clearDamageLeaderboard clears dmgLeaderboard");
            assertTrue(names.isEmpty(), "Boss.clearDamageLeaderboard clears dmgNames");
        } finally {
            BossManager.gI().removeBoss(testBoss);
        }
    }

    // =========================================================================
    // 9. RewardInboxDAO Dual JSON Format Parser & VALID_SOURCES
    // =========================================================================
    private static void testRewardInboxParser() throws Exception {
        // Assert VALID_SOURCES contains all required retention/monetization sources
        String[] requiredSources = {"NEWBIE_7DAY", "MENTOR", "VIP_MILESTONE", "GIFTCODE",
            "BATTLE_PASS", "CHECKIN", "QUEST", "REFERRAL", "WHEEL", "TOWER", "EVENT", "ADMIN"};
        for (String src : requiredSources) {
            assertTrue(RewardInboxDAO.VALID_SOURCES.contains(src),
                    "RewardInboxDAO.VALID_SOURCES contains " + src);
        }

        // Snapshot & seed minimal in-memory templates for buildItemFromEntry
        List<Template.ItemTemplate> savedItems = new ArrayList<>(Manager.ITEM_TEMPLATES);
        List<Template.ItemOptionTemplate> savedOpts = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            Manager.ITEM_TEMPLATES.clear();
            Template.ItemTemplate t0 = new Template.ItemTemplate();
            t0.id = 0;
            t0.type = 0;
            t0.name = "TestGiftItem";
            t0.description = "Offline Test Gift";
            Manager.ITEM_TEMPLATES.add(t0);

            Manager.ITEM_OPTION_TEMPLATES.clear();
            for (int i = 0; i <= 77; i++) {
                Template.ItemOptionTemplate ot = new Template.ItemOptionTemplate();
                ot.id = i;
                ot.name = (i == 30) ? "Không thể giao dịch" : ("Opt_" + i + "_+#");
                Manager.ITEM_OPTION_TEMPLATES.add(ot);
            }

            Method mBuild = RewardInboxDAO.class.getDeclaredMethod("buildItemFromEntry", RewardInboxDAO.InboxEntry.class);
            mBuild.setAccessible(true);

            // 1. Nested array format: [[30,1],[50,10]]
            RewardInboxDAO.InboxEntry eArr = new RewardInboxDAO.InboxEntry(
                    1L, 1, 1, "NEWBIE_7DAY", "ref_arr", "Arr", 0, 1,
                    "[[30,1],[50,10]]", 0L, 0, 0, 0, "PENDING", null, null);
            Item iArr = (Item) mBuild.invoke(null, eArr);
            assertTrue(iArr != null && iArr.itemOptions.size() == 2, "pair JSON yields 2 options");
            assertEq(30, iArr.itemOptions.get(0).optionTemplate.id, "pair JSON opt[0].id == 30 (bound)");
            assertEq(1, iArr.itemOptions.get(0).param, "pair JSON opt[0].param == 1");
            assertEq(50, iArr.itemOptions.get(1).optionTemplate.id, "pair JSON opt[1].id == 50");
            assertEq(10, iArr.itemOptions.get(1).param, "pair JSON opt[1].param == 10");

            // 2. Object format: [{"id":30,"param":1},{"id":50,"param":10}]
            RewardInboxDAO.InboxEntry eObj = new RewardInboxDAO.InboxEntry(
                    2L, 1, 1, "MENTOR", "ref_obj", "Obj", 0, 2,
                    "[{\"id\":30,\"param\":1},{\"id\":50,\"param\":10}]", 0L, 0, 0, 0, "PENDING", null, null);
            Item iObj = (Item) mBuild.invoke(null, eObj);
            assertTrue(iObj != null && iObj.itemOptions.size() == 2, "object JSON yields 2 options");
            assertEq(30, iObj.itemOptions.get(0).optionTemplate.id, "object JSON opt[0].id == 30 (bound)");
            assertEq(1, iObj.itemOptions.get(0).param, "object JSON opt[0].param == 1");
            assertEq(50, iObj.itemOptions.get(1).optionTemplate.id, "object JSON opt[1].id == 50");
            assertEq(10, iObj.itemOptions.get(1).param, "object JSON opt[1].param == 10");

            // 3. Alternate option_id key
            RewardInboxDAO.InboxEntry eAlt = new RewardInboxDAO.InboxEntry(
                    3L, 1, 1, "VIP_MILESTONE", "ref_alt", "Alt", 0, 1,
                    "[{\"option_id\":30,\"param\":1},{\"option_id\":77,\"param\":15}]", 0L, 0, 0, 0, "PENDING", null, null);
            Item iAlt = (Item) mBuild.invoke(null, eAlt);
            assertTrue(iAlt != null && iAlt.itemOptions.size() == 2, "option_id JSON yields 2 options");
            assertEq(30, iAlt.itemOptions.get(0).optionTemplate.id, "option_id opt[0].id == 30");
            assertEq(77, iAlt.itemOptions.get(1).optionTemplate.id, "option_id opt[1].id == 77");
            assertEq(15, iAlt.itemOptions.get(1).param, "option_id opt[1].param == 15");

            // 4. Mixed format: [[30,1],{"id":50,"param":20}]
            RewardInboxDAO.InboxEntry eMix = new RewardInboxDAO.InboxEntry(
                    4L, 1, 1, "GIFTCODE", "ref_mix", "Mix", 0, 1,
                    "[[30,1],{\"id\":50,\"param\":20}]", 0L, 0, 0, 0, "PENDING", null, null);
            Item iMix = (Item) mBuild.invoke(null, eMix);
            assertTrue(iMix != null && iMix.itemOptions.size() == 2, "mixed JSON yields 2 options");
            assertEq(30, iMix.itemOptions.get(0).optionTemplate.id, "mixed JSON opt[0].id == 30");
            assertEq(50, iMix.itemOptions.get(1).optionTemplate.id, "mixed JSON opt[1].id == 50");
            assertEq(20, iMix.itemOptions.get(1).param, "mixed JSON opt[1].param == 20");

            // 5. Malformed / empty / null / degenerate JSON handled gracefully without exception
            for (String badJson : new String[]{null, "", "   ", "{bad", "not-json", "{}", "[null,[]]"}) {
                RewardInboxDAO.InboxEntry eBad = new RewardInboxDAO.InboxEntry(
                        5L, 1, 1, "EVENT", "ref_bad", "Bad", 0, 1,
                        badJson, 0L, 0, 0, 0, "PENDING", null, null);
                Item iBad = (Item) mBuild.invoke(null, eBad);
                assertTrue(iBad != null && iBad.itemOptions.isEmpty(),
                        "bad/empty options_json handled gracefully: " + badJson);
            }

            // 6. Invalid itemId or qty returns null
            RewardInboxDAO.InboxEntry eNegId = new RewardInboxDAO.InboxEntry(
                    6L, 1, 1, "EVENT", "ref_neg", "Neg", -1, 1, null, 0L, 0, 0, 0, "PENDING", null, null);
            RewardInboxDAO.InboxEntry eZeroQty = new RewardInboxDAO.InboxEntry(
                    7L, 1, 1, "EVENT", "ref_qty", "Qty", 0, 0, null, 0L, 0, 0, 0, "PENDING", null, null);
            RewardInboxDAO.InboxEntry eHugeId = new RewardInboxDAO.InboxEntry(
                    8L, 1, 1, "EVENT", "ref_big", "Big", Short.MAX_VALUE + 1, 1, null, 0L, 0, 0, 0, "PENDING", null, null);
            assertEq(null, mBuild.invoke(null, eNegId), "itemId=-1 -> null");
            assertEq(null, mBuild.invoke(null, eZeroQty), "qty=0 -> null");
            assertEq(null, mBuild.invoke(null, eHugeId), "itemId>Short.MAX_VALUE -> null");
        } finally {
            Manager.ITEM_TEMPLATES.clear();
            Manager.ITEM_TEMPLATES.addAll(savedItems);
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOpts);
        }
    }

    // =========================================================================
    // 10. DBConnecter.ensureVietnamTimezone
    // =========================================================================
    private static void testDbTimezoneHelper() {
        assertEq(null, DBConnecter.ensureVietnamTimezone(null), "null url -> null");
        assertEq("", DBConnecter.ensureVietnamTimezone(""), "empty url -> empty");
        assertEq("jdbc:mysql://localhost:3306/nro?serverTimezone=Asia/Ho_Chi_Minh",
                DBConnecter.ensureVietnamTimezone("jdbc:mysql://localhost:3306/nro"),
                "appends ?serverTimezone=Asia/Ho_Chi_Minh when no query");
        assertEq("jdbc:mysql://localhost:3306/nro?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh",
                DBConnecter.ensureVietnamTimezone("jdbc:mysql://localhost:3306/nro?useSSL=false"),
                "appends &serverTimezone=Asia/Ho_Chi_Minh when query exists");
        String withVn = "jdbc:mysql://localhost:3306/nro?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh";
        assertEq(withVn, DBConnecter.ensureVietnamTimezone(withVn),
                "does not duplicate existing Asia/Ho_Chi_Minh timezone");
        String withUtc = "jdbc:mysql://localhost:3306/nro?serverTimezone=UTC&useUnicode=true";
        assertEq(withUtc, DBConnecter.ensureVietnamTimezone(withUtc),
                "preserves existing serverTimezone=UTC without duplication");
    }

    // =========================================================================
    // Helper: extract a method/case snippet between two markers for static checks
    // =========================================================================
    private static String sliceBetween(String src, String startMarker, String endMarker, String label) {
        int s = src.indexOf(startMarker);
        assertTrue(s >= 0, label + " contains start marker: " + startMarker);
        if (s < 0) {
            return "";
        }
        if (endMarker == null) {
            return src.substring(s);
        }
        int e = src.indexOf(endMarker, s + startMarker.length());
        assertTrue(e > s, label + " contains end marker: " + endMarker);
        return e > s ? src.substring(s, e) : src.substring(s);
    }

    // =========================================================================
    // 11. Matches & LuckyRound Safety
    // =========================================================================
    private static void testMatchesAndLuckyRoundSafety() throws Exception {
        // --- LuckyRound count validation & long cost math ---
        LuckyRound lr = LuckyRound.gI();
        Method mGem = LuckyRound.class.getDeclaredMethod("openBallByGem", Player.class, byte.class);
        Method mGold = LuckyRound.class.getDeclaredMethod("openBallByGold", Player.class, byte.class);
        Method mTicket = LuckyRound.class.getDeclaredMethod("openBallByTicket", Player.class, byte.class);
        mGem.setAccessible(true);
        mGold.setAccessible(true);
        mTicket.setAccessible(true);

        Player lp = newOfflinePlayer(11001L);
        lp.inventory.itemsBag = new ArrayList<>();
        lp.inventory.itemsBoxCrackBall = new ArrayList<>();
        lp.inventory.gem = 1000;
        lp.inventory.gold = 2_000_000_000L;

        for (byte badCount : new byte[]{0, -1, -128, 101, 127}) {
            mGem.invoke(lr, lp, badCount);
            mGold.invoke(lr, lp, badCount);
            mTicket.invoke(lr, lp, badCount);
        }
        assertEq(1000, lp.inventory.gem, "LuckyRound rejects invalid counts without modifying gem");
        assertEq(2_000_000_000L, lp.inventory.gold, "LuckyRound rejects invalid counts without modifying gold");
        assertEq(0, lp.inventory.itemsBoxCrackBall.size(), "LuckyRound rejects invalid counts without adding rewards");

        // Overflow guard: 10 * 250_000_000 = 2_500_000_000L (> Integer.MAX_VALUE!)
        // If computed in 32-bit int it would wrap negative and bypass `gold < goldNeed`!
        mGold.invoke(lr, lp, (byte) 10);
        assertEq(2_000_000_000L, lp.inventory.gold, "LuckyRound long goldNeed prevents 32-bit overflow bypass (10 * 250M > 2B)");
        assertEq(0, lp.inventory.itemsBoxCrackBall.size(), "LuckyRound grants no items on insufficient long goldNeed");

        String lrSrc = Files.readString(Path.of("src", "services_func", "LuckyRound.java"), StandardCharsets.UTF_8);
        assertTrue(lrSrc.contains("long gemNeed = (long) count * PRICE_GEM;"),
                "LuckyRound uses long gemNeed");
        assertTrue(lrSrc.contains("long goldNeed = (long) count * PRICE_GOLD;"),
                "LuckyRound uses long goldNeed");
        assertTrue(lrSrc.contains("long ticketNeed = (long) count * PRICE_TICKET;"),
                "LuckyRound uses long ticketNeed");
        assertTrue(lrSrc.contains("if (count <= 0 || count > MAX_ITEM_IN_BOX)"),
                "LuckyRound validates count in (0, MAX_ITEM_IN_BOX]");

        // --- ThachDau constructor init & long goldReward math ---
        Field fTdGold = ThachDau.class.getDeclaredField("goldThachDau");
        Field fTdReward = ThachDau.class.getDeclaredField("goldReward");
        fTdGold.setAccessible(true);
        fTdReward.setAccessible(true);
        assertEq(long.class, fTdReward.getType(), "ThachDau.goldReward is long");

        Player t1 = newOfflinePlayer(11002L);
        Player t2 = newOfflinePlayer(11003L);
        t1.inventory.gold = 0L;
        t2.inventory.gold = 0L;
        ThachDau tdHuge = new ThachDau(t1, t2, 1_500_000_000);
        assertEq(1_500_000_000, fTdGold.getInt(tdHuge), "ThachDau initializes goldThachDau cleanly");
        assertEq(2_700_000_000L, fTdReward.getLong(tdHuge), "ThachDau computes goldReward in long (no int overflow)");
        assertFalse(tdHuge.started, "ThachDau does not start when players lack gold");
        assertEq(null, t1.pvp, "ThachDau clears p1.pvp on aborted start");
        assertEq(null, t2.pvp, "ThachDau clears p2.pvp on aborted start");

        ThachDau tdNeg = new ThachDau(t1, t2, -500_000);
        try {
            assertEq(0, fTdGold.getInt(tdNeg), "ThachDau clamps negative wager to 0");
            assertEq(0L, fTdReward.getLong(tdNeg), "ThachDau clamps negative wager reward to 0L");
        } finally {
            tdNeg.dispose();
        }

        // Atomic dual-inventory check: neither player charged if only one can pay
        t1.inventory.gold = 1_000_000L;
        t2.inventory.gold = 500_000L;
        ThachDau tdHalf = new ThachDau(t1, t2, 1_000_000);
        assertFalse(tdHalf.started, "ThachDau aborts if p2 cannot afford wager");
        assertEq(1_000_000L, t1.inventory.gold, "ThachDau does not deduct p1 gold when p2 cannot pay");
        assertEq(500_000L, t2.inventory.gold, "ThachDau does not deduct p2 gold when p2 cannot pay");

        String tdSrc = Files.readString(Path.of("src", "matches", "ThachDau.java"), StandardCharsets.UTF_8);
        assertTrue(tdSrc.contains("this.goldThachDau = Math.max(0, goldThachDau);"),
                "ThachDau source clamps goldThachDau >= 0");
        assertTrue(tdSrc.contains("this.goldReward = ((long) this.goldThachDau * 2L * 90L) / 100L;"),
                "ThachDau source computes goldReward using long math");
        assertTrue(tdSrc.contains("Math.min(Inventory.LIMIT_GOLD, plWin.inventory.gold + this.goldReward)"),
                "ThachDau caps reward to Inventory.LIMIT_GOLD");

        // --- WorldMartialArtsTournament AtomicBoolean finished ---
        Field fWmatFinished = WorldMartialArtsTournament.class.getDeclaredField("finished");
        assertEq(AtomicBoolean.class, fWmatFinished.getType(),
                "WorldMartialArtsTournament.finished is AtomicBoolean");
        String wmatSrc = Files.readString(
                Path.of("src", "matches", "dai_hoi_vo_thuat", "WorldMartialArtsTournament.java"),
                StandardCharsets.UTF_8);
        assertTrue(wmatSrc.contains("finished.compareAndSet(false, true)"),
                "WorldMartialArtsTournament.finish() uses compareAndSet(false, true)");

        // --- DeathOrAliveArena bet-pool long & zero-div safety ---
        Method mTraThuong = DeathOrAliveArena.class.getDeclaredMethod("traThuongHatMit", boolean.class);
        mTraThuong.setAccessible(true);

        DeathOrAliveArena arena = new DeathOrAliveArena();
        Zone arenaZone = newOfflineZone(112, 0, ConstMap.MAP_NORMAL);
        arena.setZone(arenaZone);

        // Zero-bet safety (must not throw ArithmeticException)
        arena.setCuocBaHatMit(0);
        arena.setCuocPlayer(0);
        mTraThuong.invoke(arena, true);
        mTraThuong.invoke(arena, false);
        assertEq(0, arena.getCuocBaHatMit(), "DeathOrAliveArena zero-bet safe & cleared");

        // Winning side has 0 bets while losing side has bets -> divisor == 0, must NOT throw
        arena.setCuocBaHatMit(5);
        arena.setCuocPlayer(0);
        mTraThuong.invoke(arena, true);
        assertEq(0, arena.getCuocBaHatMit(), "DeathOrAliveArena zero-divisor resets cuocBaHatMit");
        assertEq(0, arena.getCuocPlayer(), "DeathOrAliveArena zero-divisor resets cuocPlayer");

        // Huge bet pool: (2_000_000 + 2_000_000) * 900_000L = 3_600_000_000_000L (massive int overflow if not long!)
        Player bettor = newOfflinePlayer(11004L);
        bettor.zoneBinhChon = arenaZone;
        bettor.binhChonPlayer = 100;
        bettor.binhChonHatMit = 0;
        bettor.inventory.gold = 1000L;
        arena.addBinhChon(bettor);
        arena.setCuocBaHatMit(2_000_000);
        arena.setCuocPlayer(2_000_000);
        mTraThuong.invoke(arena, true);
        assertEq(180_001_000L, bettor.inventory.gold, "DeathOrAliveArena huge bet pool computes exact long payout");
        assertEq(0, bettor.binhChonPlayer, "DeathOrAliveArena resets winner binhChonPlayer");
        assertEq(0, bettor.binhChonHatMit, "DeathOrAliveArena resets winner binhChonHatMit");
        assertEq(0, arena.getCuocBaHatMit(), "DeathOrAliveArena resets cuocBaHatMit after payout");
        assertEq(0, arena.getCuocPlayer(), "DeathOrAliveArena resets cuocPlayer after payout");

        // Payout cap at Inventory.LIMIT_GOLD
        Player richBettor = newOfflinePlayer(11005L);
        richBettor.zoneBinhChon = arenaZone;
        richBettor.binhChonPlayer = 100;
        richBettor.inventory.gold = Inventory.LIMIT_GOLD - 500L;
        arena.addBinhChon(richBettor);
        arena.setCuocBaHatMit(2_000_000);
        arena.setCuocPlayer(2_000_000);
        mTraThuong.invoke(arena, true);
        assertEq(Inventory.LIMIT_GOLD, richBettor.inventory.gold,
                "DeathOrAliveArena caps payout at Inventory.LIMIT_GOLD");

        String doaSrc = Files.readString(
                Path.of("src", "matches", "dai_hoi_vo_thuat", "DeathOrAliveArena.java"),
                StandardCharsets.UTF_8);
        assertTrue(doaSrc.contains("long tongCuoc = ((long) cuocBaHatMit + (long) cuocPlayer) * 900_000L;"),
                "DeathOrAliveArena computes tongCuoc in long");
        assertTrue(doaSrc.contains("if (divisor > 0)"),
                "DeathOrAliveArena guards division by zero");
    }

    // =========================================================================
    // 12. Boss Overrides & WebAdmin Safety
    // =========================================================================
    private static void testBossOverridesAndWebAdminSafety() throws Exception {
        // --- DrKore.injured(Player, long, boolean, boolean) override guard ---
        Method drKoreInjured = DrKore.class.getDeclaredMethod("injured",
                Player.class, long.class, boolean.class, boolean.class);
        assertEq(int.class, drKoreInjured.getReturnType(), "DrKore.injured(Player,long,boolean,boolean) returns int");
        assertTrue(Modifier.isSynchronized(drKoreInjured.getModifiers()),
                "DrKore.injured(Player,long,boolean,boolean) is synchronized");

        boolean hasDeadIntOverload = false;
        try {
            DrKore.class.getDeclaredMethod("injured", Player.class, int.class, boolean.class, boolean.class);
            hasDeadIntOverload = true;
        } catch (NoSuchMethodException expected) {
            // Desired: dead int overload must NOT exist
        }
        assertFalse(hasDeadIntOverload, "DrKore must NOT have dead injured(Player,int,boolean,boolean) overload");

        String drKoreSrc = Files.readString(Path.of("src", "boss", "Android", "DrKore.java"), StandardCharsets.UTF_8);
        assertTrue(drKoreSrc.contains("long hpHoiLong = safeDamage >= 2_700_000_000L ? Integer.MAX_VALUE : (safeDamage * 80L) / 100L;"),
                "DrKore.injured computes ki absorption heal safely in long");

        // --- WebAdminCodec.countItemInSlots returns long & avoids int overflow ---
        Method mCount = WebAdminCodec.class.getDeclaredMethod("countItemInSlots", JsonArray.class, int.class);
        assertEq(long.class, mCount.getReturnType(), "WebAdminCodec.countItemInSlots returns long");
        assertEq(0L, WebAdminCodec.countItemInSlots(null, 457), "countItemInSlots(null) -> 0L");
        assertEq(0L, WebAdminCodec.countItemInSlots(new JsonArray(), 457), "countItemInSlots([]) -> 0L");

        JsonArray slots = new JsonArray();
        JsonObject s1 = new JsonObject();
        s1.addProperty("id", 457);
        s1.addProperty("quantity", 2_000_000_000);
        JsonObject s2 = new JsonObject();
        s2.addProperty("id", 457);
        s2.addProperty("quantity", 1_500_000_000);
        JsonObject sWrong = new JsonObject();
        sWrong.addProperty("id", 458);
        sWrong.addProperty("quantity", 999);
        JsonObject sZero = new JsonObject();
        sZero.addProperty("id", 457);
        sZero.addProperty("quantity", 0);
        JsonObject sNeg = new JsonObject();
        sNeg.addProperty("id", 457);
        sNeg.addProperty("quantity", -123);
        slots.add(s1);
        slots.add(s2);
        slots.add(sWrong);
        slots.add(sZero);
        slots.add(sNeg);
        slots.add("not-an-object");
        assertEq(3_500_000_000L, WebAdminCodec.countItemInSlots(slots, 457),
                "countItemInSlots sums huge quantities as long without overflow");

        // --- WebAdminGameOps.maskSecret leaves only last 4 chars ---
        Method mMask = WebAdminGameOps.class.getDeclaredMethod("maskSecret", String.class);
        mMask.setAccessible(true);
        assertEq("", (String) mMask.invoke(null, new Object[]{null}), "maskSecret(null) -> \"\"");
        assertEq("", (String) mMask.invoke(null, ""), "maskSecret(\"\") -> \"\"");
        assertEq("****", (String) mMask.invoke(null, "a"), "maskSecret(len=1) -> ****");
        assertEq("****", (String) mMask.invoke(null, "1234"), "maskSecret(len=4) -> ****");
        assertEq("*2345", (String) mMask.invoke(null, "12345"), "maskSecret(len=5) masks leading char");
        assertEq("********1012", (String) mMask.invoke(null, "987654321012"), "maskSecret(12-digit) keeps last 4");
        assertEq("**********1234", (String) mMask.invoke(null, "ABCD-EFGH-1234"), "maskSecret(alphanumeric) keeps last 4");

        String waSrc = Files.readString(Path.of("src", "server", "webadmin", "WebAdminGameOps.java"), StandardCharsets.UTF_8);
        assertTrue(waSrc.contains("maskSecret(cardObj.get(\"serial\").getAsString())"),
                "WebAdminGameOps masks card serial");
        assertTrue(waSrc.contains("maskSecret(cardObj.get(\"code\").getAsString())"),
                "WebAdminGameOps masks card code");

        // --- TuongGiuThanh AtomicBoolean rewarded & synchronized injured ---
        Field fTgtRewarded = TuongGiuThanh.class.getDeclaredField("rewarded");
        assertEq(AtomicBoolean.class, fTgtRewarded.getType(), "TuongGiuThanh.rewarded is AtomicBoolean");
        Method tgtInjured = TuongGiuThanh.class.getDeclaredMethod("injured",
                Player.class, long.class, boolean.class, boolean.class);
        assertTrue(Modifier.isSynchronized(tgtInjured.getModifiers()),
                "TuongGiuThanh.injured is synchronized");
        String tgtSrc = Files.readString(
                Path.of("src", "boss", "giai_cuu_mi_nuong", "TuongGiuThanh.java"),
                StandardCharsets.UTF_8);
        assertTrue(tgtSrc.contains("this.rewarded.compareAndSet(false, true)"),
                "TuongGiuThanh.reward() guards with rewarded.compareAndSet(false, true)");
    }

    // =========================================================================
    // 13. Combine & BT4 Invariants
    // =========================================================================
    private static void testCombineAndBt4Invariants() throws Exception {
        // Behavioral check of InventoryService.getParam & subParamItemsBag argument order
        Player bp = newOfflinePlayer(13001L);
        bp.inventory.itemsBag = new ArrayList<>();
        Item bt4Shard = makeItemWithId(1931, 31, 30_000);
        bp.inventory.itemsBag.add(bt4Shard);
        assertEq(30_000, InventoryService.gI().getParam(bp, 31, 1931),
                "InventoryService.getParam(player, optionId=31, itemId=1931) reads 30000");
        assertEq(0, InventoryService.gI().getParam(bp, 1931, 31),
                "InventoryService.getParam reversed args returns 0");
        InventoryService.gI().subParamItemsBag(bp, 1931, 31, 300);
        assertEq(29_700, InventoryService.gI().getParam(bp, 31, 1931),
                "InventoryService.subParamItemsBag(player, itemId=1931, optionId=31, 300) decrements to 29700");

        // NangCapBongTai4 arg-order & feature flag invariants
        String ncBt4Src = Files.readString(Path.of("src", "combine", "NangCapBongTai4.java"), StandardCharsets.UTF_8);
        assertTrue(ncBt4Src.contains("EventManager.FEATURE_BT4"), "NangCapBongTai4 checks EventManager.FEATURE_BT4");
        assertTrue(ncBt4Src.contains("getParam(player, ITEM_PARAM_INDEX, ITEM_ID_MANH_VO_BT4)"),
                "NangCapBongTai4 calls getParam(player, ITEM_PARAM_INDEX, ITEM_ID_MANH_VO_BT4)");
        assertFalse(ncBt4Src.contains("getParam(player, ITEM_ID_MANH_VO_BT4, ITEM_PARAM_INDEX)"),
                "NangCapBongTai4 does NOT swap getParam args");
        assertTrue(ncBt4Src.contains("subParamItemsBag(player, ITEM_ID_MANH_VO_BT4, ITEM_PARAM_INDEX, REQUIRED_MANH_VO_FULL)"),
                "NangCapBongTai4 calls subParamItemsBag with (player, ITEM_ID, ITEM_PARAM_INDEX, FULL)");
        assertTrue(ncBt4Src.contains("subParamItemsBag(player, ITEM_ID_MANH_VO_BT4, ITEM_PARAM_INDEX, REQUIRED_MANH_VO_FAIL)"),
                "NangCapBongTai4 calls subParamItemsBag with (player, ITEM_ID, ITEM_PARAM_INDEX, FAIL)");
        assertFalse(ncBt4Src.contains("subParamItemsBag(player, ITEM_PARAM_INDEX, ITEM_ID_MANH_VO_BT4"),
                "NangCapBongTai4 does NOT swap subParamItemsBag args");

        // NangChiSoBongTai4 arg-order & feature flag invariants
        String ncsBt4Src = Files.readString(Path.of("src", "combine", "NangChiSoBongTai4.java"), StandardCharsets.UTF_8);
        assertTrue(ncsBt4Src.contains("EventManager.FEATURE_BT4"), "NangChiSoBongTai4 checks EventManager.FEATURE_BT4");
        assertTrue(ncsBt4Src.contains("getParam(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID)"),
                "NangChiSoBongTai4 calls getParam(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID)");
        assertFalse(ncsBt4Src.contains("getParam(player, HON_BONG_TAI_ID, ITEM_PARAM_INDEX)"),
                "NangChiSoBongTai4 does NOT swap getParam args");
        assertTrue(ncsBt4Src.contains("subParamItemsBag(player, HON_BONG_TAI_ID, ITEM_PARAM_INDEX, REQUIRED_HON)"),
                "NangChiSoBongTai4 calls subParamItemsBag with (player, HON_BONG_TAI_ID, ITEM_PARAM_INDEX, REQUIRED_HON)");
        assertFalse(ncsBt4Src.contains("subParamItemsBag(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID"),
                "NangChiSoBongTai4 does NOT swap subParamItemsBag args");

        // CheTaoTrangBiThienSu.showInfoCombine() must NOT mutate gold or items
        String tsSrc = Files.readString(Path.of("src", "combine", "CheTaoTrangBiThienSu.java"), StandardCharsets.UTF_8);
        String tsShowBody = sliceBetween(tsSrc, "public static void showInfoCombine(", "public static void CheTaoTS(",
                "CheTaoTrangBiThienSu");
        assertFalse(tsShowBody.contains("gold -="), "CheTaoTrangBiThienSu.showInfoCombine must not deduct gold");
        assertFalse(tsShowBody.contains("gem -="), "CheTaoTrangBiThienSu.showInfoCombine must not deduct gem");
        assertFalse(tsShowBody.contains("ruby -="), "CheTaoTrangBiThienSu.showInfoCombine must not deduct ruby");
        assertFalse(tsShowBody.contains("subQuantityItemsBag"), "CheTaoTrangBiThienSu.showInfoCombine must not subtract items");
        assertFalse(tsShowBody.contains("subParamItemsBag"), "CheTaoTrangBiThienSu.showInfoCombine must not subtract item params");
        assertFalse(tsShowBody.contains("addItemBag"), "CheTaoTrangBiThienSu.showInfoCombine must not add items");
        assertFalse(tsShowBody.contains("removeItemBag"), "CheTaoTrangBiThienSu.showInfoCombine must not remove items");
        assertTrue(tsSrc.contains("private static final int GOLD_COST = 10_000_000;"),
                "CheTaoTrangBiThienSu defines GOLD_COST = 10_000_000");

        // PhanRaSach deducts 10_000_000 gold and checks empty bag before consuming
        String prsSrc = Files.readString(Path.of("src", "combine", "PhanRaSach.java"), StandardCharsets.UTF_8);
        String prsExecBody = sliceBetween(prsSrc, "public static void phanRaSach(", null, "PhanRaSach");
        assertTrue(prsExecBody.contains("player.inventory.gold < 10_000_000"),
                "PhanRaSach.phanRaSach checks gold < 10_000_000");
        assertTrue(prsExecBody.contains("player.inventory.gold -= 10_000_000;"),
                "PhanRaSach.phanRaSach deducts 10_000_000 gold");
        assertTrue(prsExecBody.contains("getCountEmptyBag(player) < 1"),
                "PhanRaSach.phanRaSach checks empty bag slot");
        assertTrue(prsExecBody.contains("!InventoryService.gI().addItemBag(player, cuonSachCu)"),
                "PhanRaSach.phanRaSach guards addItemBag before deducting gold/item");

        // CombineService validates bag items inside synchronized(player.inventory)
        String csSrc = Files.readString(Path.of("src", "combine", "CombineService.java"), StandardCharsets.UTF_8);
        assertTrue(csSrc.contains("private boolean validateItemsInBag(Player player)"),
                "CombineService defines validateItemsInBag");
        String csStart = sliceBetween(csSrc, "public void startCombine(Player player)", "public void startCombineVip(",
                "CombineService.startCombine");
        String csStartVip = sliceBetween(csSrc, "public void startCombineVip(Player player, int n)", "public void openTabCombine(",
                "CombineService.startCombineVip");
        assertTrue(csStart.contains("synchronized (player.inventory)"),
                "CombineService.startCombine synchronizes on player.inventory");
        assertTrue(csStart.contains("if (!validateItemsInBag(player))"),
                "CombineService.startCombine checks validateItemsInBag");
        assertTrue(csStartVip.contains("synchronized (player.inventory)"),
                "CombineService.startCombineVip synchronizes on player.inventory");
        assertTrue(csStartVip.contains("if (!validateItemsInBag(player))"),
                "CombineService.startCombineVip checks validateItemsInBag");
    }

    // =========================================================================
    // 14. Auth Guards & VIP Wipe Regression
    // =========================================================================
    private static void testAuthGuardsAndVipWipeRegression() throws Exception {
        // SubMenuService: BAN and BUFF_PET enforce isAdmin()
        String subSrc = Files.readString(Path.of("src", "services", "SubMenuService.java"), StandardCharsets.UTF_8);
        String subBan = sliceBetween(subSrc, "case BAN:", "break;", "SubMenuService.BAN");
        String subBuffPet = sliceBetween(subSrc, "case BUFF_PET:", "break;", "SubMenuService.BUFF_PET");
        assertTrue(subBan.contains("if (!player.isAdmin())"), "SubMenuService case BAN enforces isAdmin()");
        assertTrue(subBuffPet.contains("if (!player.isAdmin())"), "SubMenuService case BUFF_PET enforces isAdmin()");

        // NpcFactory: BAN_PLAYER, BUFF_PET, MENU_FIND_PLAYER enforce isAdmin()
        String npcSrc = Files.readString(Path.of("src", "npc", "NpcFactory.java"), StandardCharsets.UTF_8);
        String npcBan = sliceBetween(npcSrc, "case ConstNpc.BAN_PLAYER ->", "case ConstNpc.BUFF_PET ->",
                "NpcFactory.BAN_PLAYER");
        String npcBuffPet = sliceBetween(npcSrc, "case ConstNpc.BUFF_PET ->", "case ConstNpc.SUB_MENU ->",
                "NpcFactory.BUFF_PET");
        String npcFind = sliceBetween(npcSrc, "case ConstNpc.MENU_FIND_PLAYER ->", "switch (select)",
                "NpcFactory.MENU_FIND_PLAYER");
        assertTrue(npcBan.contains("if (!player.isAdmin())"), "NpcFactory BAN_PLAYER enforces isAdmin()");
        assertTrue(npcBuffPet.contains("if (!player.isAdmin())"), "NpcFactory BUFF_PET enforces isAdmin()");
        assertTrue(npcFind.contains("if (!player.isAdmin())"), "NpcFactory MENU_FIND_PLAYER enforces isAdmin()");

        // Input: FIND_PLAYER enforces isAdmin()
        String inputSrc = Files.readString(Path.of("src", "services_func", "Input.java"), StandardCharsets.UTF_8);
        String inputFind = sliceBetween(inputSrc, "case FIND_PLAYER ->", "case FIND_PLAYER_NAME ->",
                "Input.FIND_PLAYER");
        assertTrue(inputFind.contains("if (!player.isAdmin())"), "Input FIND_PLAYER enforces isAdmin()");

        // PlayerService: hardcoded July 5 VIP wipe must NEVER return
        String psSrc = Files.readString(Path.of("src", "services", "PlayerService.java"), StandardCharsets.UTF_8);
        assertFalse(psSrc.contains("Calendar.JULY"), "PlayerService has no Calendar.JULY VIP wipe");
        assertFalse(psSrc.contains("DAY_OF_MONTH) == 5"), "PlayerService has no DAY_OF_MONTH == 5 VIP wipe");
        assertFalse(psSrc.contains("getMonth() == 6"), "PlayerService has no getMonth() == 6 VIP wipe");
        assertFalse(psSrc.contains("session.vip = 0"), "PlayerService does not wipe session.vip = 0");
        assertFalse(psSrc.contains("vip = 0"), "PlayerService does not wipe vip = 0");

        // ClanService: pendingInvites anti-spoof guard
        String clanSrc = Files.readString(Path.of("src", "services", "ClanService.java"), StandardCharsets.UTF_8);
        assertTrue(clanSrc.contains("pendingInvites"), "ClanService declares and uses pendingInvites");
        assertTrue(clanSrc.contains("ConcurrentHashMap<Long, ConcurrentHashMap<Integer, Long>> pendingInvites"),
                "ClanService.pendingInvites is thread-safe nested ConcurrentHashMap");

        // BadgesTaskService: uses continue; instead of return; + offline behavioral proof
        String btsSrc = Files.readString(Path.of("src", "task", "BadgesTaskService.java"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        String btsUpdate = sliceBetween(btsSrc, "public static void updateDoneTask(", "public static void updateCountBagesTask(",
                "BadgesTaskService.updateDoneTask");
        assertTrue(btsUpdate.contains("if (alreadyOwned)") && btsUpdate.contains("continue;"),
                "BadgesTaskService.updateDoneTask uses continue; on alreadyOwned");
        assertFalse(btsUpdate.contains("return;"),
                "BadgesTaskService.updateDoneTask does NOT early-return out of loop");

        Player bp = newOfflinePlayer(14001L);
        bp.dataBadges = new ArrayList<>();
        bp.dataTaskBadges = new ArrayList<>();
        bp.dataBadges.add(new BadgesData(201, System.currentTimeMillis() + 86_400_000L, true));
        BadgesTask t1 = new BadgesTask();
        t1.id = 1;
        t1.count = 10;
        t1.countMax = 10;
        t1.idBadgesReward = 201; // already owned -> must skip via continue
        BadgesTask t2 = new BadgesTask();
        t2.id = 2;
        t2.count = 5;
        t2.countMax = 5;
        t2.idBadgesReward = 202; // NOT owned -> must still be granted!
        bp.dataTaskBadges.add(t1);
        bp.dataTaskBadges.add(t2);
        BadgesTaskService.updateDoneTask(bp);
        boolean got202 = false;
        for (BadgesData bd : bp.dataBadges) {
            if (bd.idBadGes == 202) {
                got202 = true;
                break;
            }
        }
        assertTrue(got202, "BadgesTaskService.updateDoneTask grants badge 202 even when 201 is already owned");
        assertEq(10, t1.count, "already-owned BadgesTask t1 skipped cleanly");
        assertEq(0, t2.count, "newly-granted BadgesTask t2 reset to 0");

        // OngGohan: must NOT set session.actived = true before DB update succeeds
        String ogSrc = Files.readString(Path.of("src", "npc_list", "OngGohan.java"), StandardCharsets.UTF_8);
        String ogCase2 = sliceBetween(ogSrc, "case 2:", "private boolean activateMembership(",
                "OngGohan.case2");
        int dbCallIdx = ogCase2.indexOf("if (activateMembership(player, session, cost))");
        int activedIdx = ogCase2.indexOf("session.actived = true;");
        assertTrue(dbCallIdx >= 0, "OngGohan calls activateMembership DB guard");
        assertTrue(activedIdx > dbCallIdx, "OngGohan sets session.actived = true ONLY after activateMembership returns true");

        // BaHatMit: handles NANG_CAP_BONG_TAI4 & NANG_CHI_SO_BONG_TAI4 in MENU_START_COMBINE
        String bhmSrc = Files.readString(Path.of("src", "npc_list", "BaHatMit.java"), StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        String bhmMenuStart = sliceBetween(bhmSrc,
                "else if (player.idMark.getIndexMenu() == ConstNpc.MENU_START_COMBINE) {\n                        switch (player.combineNew.typeCombine)",
                "case CombineService.NANG_CAP_VAT_PHAM ->",
                "BaHatMit.MENU_START_COMBINE");
        assertTrue(bhmMenuStart.contains("CombineService.NANG_CAP_BONG_TAI4"),
                "BaHatMit MENU_START_COMBINE handles NANG_CAP_BONG_TAI4");
        assertTrue(bhmMenuStart.contains("CombineService.NANG_CHI_SO_BONG_TAI4"),
                "BaHatMit MENU_START_COMBINE handles NANG_CHI_SO_BONG_TAI4");
    }
}
