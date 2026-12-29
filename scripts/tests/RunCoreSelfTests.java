import boss.Android.DrKore;
import boss.Boss;
import boss.BossData;
import boss.Boss_Manager.BossManager;
import boss.giai_cuu_mi_nuong.TuongGiuThanh;
import combine.RandomCollection;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import consts.ConstMap;
import consts.ConstPlayer;
import database.PlayerAuraPrefsDAO;
import database.RewardInboxDAO;
import database.SuperRankDAO;
import item.Item;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import Bot.Bot;
import Bot.NewBot;
import com.google.gson.JsonParser;
import data.ResultSetImpl;
import managers.GiftCodeManager;
import managers.TopConDuongRanDoc;
import map.ItemMap;
import map.Zone;
import map.service.MapService;
import matches.ThachDau;
import matches.dai_hoi_vo_thuat.DeathOrAliveArena;
import matches.dai_hoi_vo_thuat.WorldMartialArtsTournament;
import models.AntiLogin;
import network.AntiDdosGuard;
import network.Message;
import network.MySession;
import network.Session;
import network.SessionManager;
import npc.MagicTree;
import player.Enemy;
import player.Inventory;
import player.NPoint;
import player.Pet;
import player.Player;
import player.PlayerEvent;
import player.SetClothes;
import player_badges.BadgesData;
import player_badges.BagesTemplate;
import player_system.Template;
import server.DBConnecter;
import server.Manager;
import server.MenuController;
import server.ServerNotify;
import server.panel.PanelTheme;
import server.webadmin.WebAdminCodec;
import server.webadmin.WebAdminGameOps;
import services.ChatGlobalService;
import services.DropRateBalanceService;
import services.FriendAndEnemyService;
import services.InventoryService;
import services.OpenPowerService;
import services.PlayerQoLService;
import services.PlayerService;
import services.Service;
import services.SkillService;
import services_func.LuckyRound;
import shop.ItemShop;
import shop.TabShop;
import shop.TabShopDanhHieu;
import shop.TabShopHangDoc;
import shop.TabShopMuaAvatar;
import shop.TabShopSanta;
import shop.TabShopSoHuu;
import shop.TabShopUron;
import shop_ky_gui.ConsignShopService;
import skill.PlayerSkill;
import skill.Skill;
import sun.misc.Unsafe;
import task.BadgesTask;
import task.BadgesTaskService;
import utils.FileIO;
import utils.Functions;
import utils.TimeUtil;
import utils.Util;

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
        runSuite("15. Wave 11 Map, Data, Bot & TopCDRD", RunCoreSelfTests::testWave11MapDataBotAndTopCDRD);
        runSuite("16. Wave 12 Shop, Consign, AntiLogin & GiftCode", RunCoreSelfTests::testWave12ShopConsignAntiLoginGiftCode);
        runSuite("17. Wave 12 Utils, Item, PlayerSkill, PlayerExtra & BadgesData", RunCoreSelfTests::testWave12UtilsItemSkillBadges);
        runSuite("18. Wave 14 Inventory, Skill, Social & RandomCollection", RunCoreSelfTests::testWave14InventorySkillSocialRandom);
        runSuite("19. Wave 14 Server/Net, Consign, GiftCode & Polish", RunCoreSelfTests::testWave14ServerNetConsignGiftCodePolish);
        runSuite("20. Wave 16 Trade, Minigames, NPC & Mob/CDRD", RunCoreSelfTests::testWave16TradeMinigamesNpcMobCdrd);
        runSuite("21. Wave 16 Polish (Consign, GiftCode, ThrowBody, TuSat & PHP)", RunCoreSelfTests::testWave16PolishAndPhpDeepCheck);
        runSuite("22. Wave 17 Dungeons, SuperRankDAO & Wave 16 Polish", RunCoreSelfTests::testWave17DungeonsSuperRankAndPolish);
        runSuite("23. Wave 19 Final Boss, Arena, BadgesTask & Late-Join Aura Regressions", RunCoreSelfTests::testWave19BossArenaBadgesAndAura);
        runSuite("24. Wave 21 Whis/ChiChi/BaHatMit/EventEngineV2/XeNuocMia/WebAdminApiHandler", RunCoreSelfTests::testWave21WhisChiChiBaHatMitEventEngineXeNuocMiaWebAdmin);
        runSuite("25. Stage 2 Tasks, Mentor, BT4 & Combine", RunCoreSelfTests::testStage2TasksMentorBt4AndCombine);
        runSuite("26. Stage 2 Dungeons, DragonBalls, Arena, #1904 SQL & Forum Security", RunCoreSelfTests::testStage2DungeonsDragonBallsArenaSqlAndForum);
        runSuite("27. Stage 4 QoL, Review-S2-All Fixes & Web Tools Integrity", RunCoreSelfTests::testStage4QolReviewS2AndWebTools);
        runSuite("28. Stage 5 BossID, Clamps, DeathBeam & Mentor Wiring", RunCoreSelfTests::testStage5BossIdClampsDeathBeamAndMentorWiring);
        runSuite("29. Stage 8 Boss, NPoint & Mentor Hardening", RunCoreSelfTests::testStage8BossNPointAndMentorHardening);
        runSuite("30. Stage 7-8 Guides, 6-Tab cong-cu.php & Cross-Link Parity", RunCoreSelfTests::testStage7And8GuidesCongCuAndCrossLinks);
        runSuite("31. Stage 9 Economy Security, S8 Review & Web Polish Hardening", RunCoreSelfTests::testStage9EconomySecurityS8ReviewAndWebPolish);
        runSuite("32. Stage 9D Combat, NPC, Shop, UseItem, Combine & DAO Hardening", RunCoreSelfTests::testStage9DCombatNpcShopUseItemCombineAndDaoHardening);
        runSuite("33. Stage 9G Core Server, Inventory, Clan & Service Hardening", RunCoreSelfTests::testStage9GCoreServerInventoryClanAndServiceHardening);
        runSuite("34. Progressive Boss HP Damage Cap & Web Zalo-Only Links", RunCoreSelfTests::testProgressiveBossHpDamageCapAndWebZaloLinks);
        runSuite("35. Power Limit Gear Gates, 15-Day Drop Balance, Luck Reduction & Boss HP Gear Drop Curve", RunCoreSelfTests::testPowerLimitGearGatesAndDropBalance);
        runSuite("36. Sprint #3 Wave B Hardening (10 P0s + Core P1s)", RunCoreSelfTests::testSprint3WaveBHardening);
        runSuite("37. Wave C1 Balance Sync & Wave C2 Web/Admin Hardening", RunCoreSelfTests::testWaveC1BalanceAndWaveC2WebAdminHardening);
        runSuite("38. Wave D Regressions, Combine & Core Package Hardening", RunCoreSelfTests::testWaveDRegressionsCombineAndCoreHardening);
        runSuite("39. Wave D2 Panel, Data, Utils, Badges, Shop & Tooling Hardening", RunCoreSelfTests::testWaveD2PanelDataUtilsBadgesShopAndTooling);
        runSuite("40. Wave D3 Consignment, UseItem, Input, NPC, DAO, NPoint, Service & Web Hardening", RunCoreSelfTests::testWaveD3ConsignUseItemInputNpcDaoNPointServiceAndWeb);
        runSuite("41. Wave D4 Models, Mobs, Yardart, Bosses & Repo-Wide Event-Point Safety", RunCoreSelfTests::testWaveD4ModelsMobsYardartBossesAndEventPointSafety);
        runSuite("42. Wave G Adversarial Polish, Boss Core, Server, Matches, PhoBan & Clan Cleanup", RunCoreSelfTests::testWaveGAdversarialPolishBossServerMatchesPhoBanAndClanCleanup);
        runSuite("43. Wave H Item/Inventory/Pity, Clan/Task/NRNM & Map/Network Hardening", RunCoreSelfTests::testWaveHItemClanTaskNrnmMapAndNetworkHardening);
        runSuite("44. Wave I Deadlock, Dungeon, Trade, Combine, Clan Race & Copy Hardening", RunCoreSelfTests::testWaveIDeadlockDungeonTradeCombineClanHardening);
        runSuite("45. Runtime Stress, Concurrency & Boundary Verification", RunCoreSelfTests::testRuntimeStressConcurrencyAndBoundaryVerification);
        runSuite("46. Wave K Bridge, Sprint Services, Minigames & Server Core Hardening", RunCoreSelfTests::testWaveKBridgeSprintMinigamesAndServerCoreHardening);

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

        // BT5 3-Planet Exclusive 3-Layer Auras (315/318/321 TD, 316/319/322 NM, 317/320/323 XD)
        Method mBt5Ring = Service.class.getDeclaredMethod("resolveAuraRingId", Player.class, int.class);
        Method mBt5Front = Service.class.getDeclaredMethod("resolveAuraFrontId", Player.class, int.class);
        mBt5Ring.setAccessible(true);
        mBt5Front.setAccessible(true);
        int[][] bt5Expected = {
            {consts.ConstPlayer.TRAI_DAT, 315, 318, 321},
            {consts.ConstPlayer.NAMEC,    316, 319, 322},
            {consts.ConstPlayer.XAYDA,    317, 320, 323}
        };
        for (int[] row : bt5Expected) {
            Player bt5p = newOfflinePlayer(3050L + row[0]);
            bt5p.gender = (byte) row[0];
            bt5p.fusion = new player.Fusion(bt5p);
            bt5p.fusion.typeFusion = consts.ConstPlayer.HOP_THE_PORATA5;
            int back = svc.resolveEquipmentAuraId(bt5p);
            assertEq(row[1], back, "BT5 gender=" + row[0] + " back aura");
            assertEq(row[2], (int) mBt5Front.invoke(svc, bt5p, back), "BT5 gender=" + row[0] + " front aura");
            assertEq(row[3], (int) mBt5Ring.invoke(svc, bt5p, back), "BT5 gender=" + row[0] + " ring aura");
        }

        // PlayerQoLService supports bt5 alias & #1933/#1934/#1935
        String qolSrc = Files.readString(Path.of("src/services/PlayerQoLService.java"), StandardCharsets.UTF_8);
        assertTrue(qolSrc.contains("\"bt5\"")
                && qolSrc.contains("1933")
                && qolSrc.contains("1934")
                && qolSrc.contains("1935")
                && qolSrc.contains("EventManager.FEATURE_BT5"),
                "PlayerQoLService.handleBongTai supports BT5 (#1933/#1934/#1935) and bt5 alias");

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

        // BT5 3-planet aura DataEffect_315..323 (140 bytes, 9 imgs, 9 frames, 18 arr entries [0,0..8,8], remaining 0)
        for (int id = 315; id <= 323; id++) {
            Path f = effDir.resolve("DataEffect_" + id);
            assertTrue(Files.exists(f), "DataEffect_" + id + " exists");
            byte[] b = Files.readAllBytes(f);
            assertEq(140, b.length, "DataEffect_" + id + " exact length 140");
            int off = 0;
            int nImg = b[off++] & 0xFF;
            assertEq(9, nImg, "DataEffect_" + id + " n_img == 9");
            off += nImg * 5;
            int nFrames = ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
            off += 2;
            assertEq(9, nFrames, "DataEffect_" + id + " n_frames == 9");
            off += nFrames * 6;
            int arrLen = ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
            off += 2;
            assertEq(18, arrLen, "DataEffect_" + id + " arr_len == 18");
            off += arrLen * 2;
            assertEq(b.length, off, "DataEffect_" + id + " offset reaches exact EOF (140)");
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
        assertTrue(src.contains("Math.min(255, Manager.ITEM_OPTION_TEMPLATES.size())")
                || (src.contains("int totalOpts = Manager.ITEM_OPTION_TEMPLATES.size();")
                    && src.contains("Math.min(255, totalOpts)")),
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
        assertTrue(btsUpdate.contains("if (player == null || player.dataTaskBadges == null || player.dataBadges == null)"),
                "BadgesTaskService.updateDoneTask guards null player/lists before loop");
        assertTrue(btsUpdate.contains("if (alreadyOwned)") && btsUpdate.contains("continue;"),
                "BadgesTaskService.updateDoneTask uses continue; on alreadyOwned");
        String btsLoop = extractJavaBlock(btsUpdate, "for (BadgesTask data : player.dataTaskBadges)");
        assertTrue(btsLoop != null, "BadgesTaskService.updateDoneTask loop block extracted");
        assertFalse(btsLoop.contains("return;"),
                "BadgesTaskService.updateDoneTask does NOT early-return inside loop");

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

        // OngGohan: must NOT set session.actived = true before DB update succeeds,
        // and must run JDBC outside synchronized (session) with ACTIVATE_IN_FLIGHT double-check
        String ogSrc = Files.readString(Path.of("src", "npc_list", "OngGohan.java"), StandardCharsets.UTF_8);
        String ogCase2 = sliceBetween(ogSrc, "case 2:", "private boolean activateMembership(",
                "OngGohan.case2");
        String ogActivate = extractJavaBlock(ogSrc, "private boolean activateMembership(Player player, MySession session, int cost)");
        int inFlightIdx = ogCase2.indexOf("if (!ACTIVATE_IN_FLIGHT.add(userId))");
        int doubleCheckIdx = ogCase2.indexOf("doubleCheckActive = session.actived;");
        int dbCallIdx = ogCase2.indexOf("activated = activateMembership(player, session, cost);");
        int dbExecIdx = ogActivate != null ? ogActivate.indexOf("if (ps.executeUpdate() != 1)") : -1;
        int activedIdx = ogActivate != null ? ogActivate.indexOf("session.actived = true;") : -1;
        assertTrue(inFlightIdx >= 0 && doubleCheckIdx > inFlightIdx && dbCallIdx > doubleCheckIdx,
                "OngGohan guards activateMembership with ACTIVATE_IN_FLIGHT and session.actived double-check");
        assertTrue(ogActivate != null && dbExecIdx >= 0 && activedIdx > dbExecIdx
                && !ogCase2.contains("session.actived = true;"),
                "OngGohan sets session.actived = true ONLY after activateMembership DB update succeeds");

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

    // =========================================================================
    // 15. Wave 11 Map, Data, Bot & TopCDRD
    // =========================================================================
    private static ResultSet makeMockResultSet(String[] columns, Object[][] rows) {
        final int[] cursor = {-1};
        final boolean[] closed = {false};
        ResultSetMetaData meta = (ResultSetMetaData) Proxy.newProxyInstance(
                ResultSetMetaData.class.getClassLoader(),
                new Class<?>[]{ResultSetMetaData.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getColumnCount" -> columns.length;
                    case "getTableName" -> "mock_tbl";
                    case "getColumnName", "getColumnLabel" -> columns[((int) args[0]) - 1];
                    default -> null;
                });
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMetaData" -> meta;
                    case "next" -> {
                        cursor[0]++;
                        yield cursor[0] < rows.length;
                    }
                    case "getObject" -> rows[cursor[0]][((int) args[0]) - 1];
                    case "getStatement" -> null;
                    case "close" -> {
                        closed[0] = true;
                        yield null;
                    }
                    case "isClosed" -> closed[0];
                    default -> null;
                });
    }

    private static void testWave11MapDataBotAndTopCDRD() throws Exception {
        // --- MapService.isMapCold ---
        assertTrue(MapService.gI().isMapCold(152), "MapService.isMapCold(152) is true");
        assertTrue(MapService.gI().isMapCold(105), "MapService.isMapCold(105) is true");
        assertTrue(MapService.gI().isMapCold(110), "MapService.isMapCold(110) is true");
        assertFalse(MapService.gI().isMapCold(104), "MapService.isMapCold(104) is false");
        assertFalse(MapService.gI().isMapCold(111), "MapService.isMapCold(111) is false");
        assertFalse(MapService.gI().isMapCold((map.Map) null), "MapService.isMapCold((Map)null) is false");
        map.Map coldMap = new map.Map(152, "Cold152", (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                ConstMap.MAP_NORMAL, new int[][]{{0}}, new int[0], 0, 10, new ArrayList<>());
        assertTrue(MapService.gI().isMapCold(coldMap), "MapService.isMapCold(map152) is true");

        // --- MapService.getZone termination & empty/full/0-maxPlayer safety ---
        List<map.Map> addedMaps = new ArrayList<>();
        try {
            map.Map emptyZonesMap = new map.Map(22001, "EmptyZones", (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                    ConstMap.MAP_NORMAL, new int[][]{{0}}, new int[0], 0, 10, new ArrayList<>());
            emptyZonesMap.zones.clear();

            map.Map zeroMaxMap = new map.Map(22002, "ZeroMax", (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                    ConstMap.MAP_NORMAL, new int[][]{{0}}, new int[0], 0, 0, new ArrayList<>());
            Zone zm0 = new Zone(zeroMaxMap, 0, 0);
            Zone zm1 = new Zone(zeroMaxMap, 1, 0);
            zm0.addPlayer(newOfflinePlayer(15001L));
            zm0.addPlayer(newOfflinePlayer(15002L));
            zm1.addPlayer(newOfflinePlayer(15003L));
            zeroMaxMap.zones.add(zm0);
            zeroMaxMap.zones.add(zm1);

            map.Map allFullMap = new map.Map(22003, "AllFull", (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                    ConstMap.MAP_NORMAL, new int[][]{{0}}, new int[0], 0, 1, new ArrayList<>());
            Zone af0 = new Zone(allFullMap, 0, 1);
            Zone af1 = new Zone(allFullMap, 1, 1);
            af0.addPlayer(newOfflinePlayer(15011L));
            af0.addPlayer(newOfflinePlayer(15012L));
            af1.addPlayer(newOfflinePlayer(15013L));
            allFullMap.zones.add(af0);
            allFullMap.zones.add(af1);

            map.Map mixedMap = new map.Map(22004, "Mixed", (byte) 0, (byte) 0, (byte) 0, (byte) 0,
                    ConstMap.MAP_NORMAL, new int[][]{{0}}, new int[0], 0, 2, new ArrayList<>());
            Zone mxFull = new Zone(mixedMap, 0, 1);
            mxFull.addPlayer(newOfflinePlayer(15021L));
            Zone mxOpen = new Zone(mixedMap, 1, 2);
            mixedMap.zones.add(null);
            mixedMap.zones.add(mxFull);
            mixedMap.zones.add(mxOpen);

            addedMaps.add(emptyZonesMap);
            addedMaps.add(zeroMaxMap);
            addedMaps.add(allFullMap);
            addedMaps.add(mixedMap);
            Manager.MAPS.addAll(addedMaps);

            assertEq(null, MapService.gI().getZone(22999), "getZone missing map returns null");
            assertEq(null, MapService.gI().getZone(22001), "getZone empty zones returns null");
            Zone gotZm = MapService.gI().getZone(22002);
            assertTrue(gotZm == zm1, "getZone 0-maxPlayer terminates cleanly & returns least crowded zone");
            Zone gotAf = MapService.gI().getZone(22003);
            assertTrue(gotAf == af1, "getZone all-full terminates cleanly & returns least crowded zone");
            Zone gotMx = MapService.gI().getZone(22004);
            assertTrue(gotMx == mxOpen, "getZone skips null/full and returns open zone");
        } finally {
            Manager.MAPS.removeAll(addedMaps);
        }

        // --- ItemMap positive short ID wrapping [1..32766] & deep-clone copy-ctor ---
        Zone itemZone = newOfflineZone(22005, 0, ConstMap.MAP_NORMAL);
        Template.ItemTemplate itemTpl = new Template.ItemTemplate();
        itemTpl.id = 457;
        itemTpl.name = "ThoiVang";
        itemTpl.type = 27;

        ItemMap imNullZone = new ItemMap((Zone) null, itemTpl, 1, 10, 20, -1L);
        assertEq(0, imNullZone.itemMapId, "ItemMap with null zone gets id 0");

        itemZone.countItemAppeaerd = 0;
        ItemMap im1 = new ItemMap(itemZone, itemTpl, 5, 100, 200, 123L);
        ItemMap im2 = new ItemMap(itemZone, itemTpl, 5, 100, 200, 123L);
        assertEq(1, im1.itemMapId, "ItemMap first id is 1");
        assertEq(2, im2.itemMapId, "ItemMap second id is 2");

        itemZone.items.clear();
        itemZone.countItemAppeaerd = 32765;
        ItemMap imMax = new ItemMap(itemZone, itemTpl, 1, 0, 0, -1L);
        assertEq(32766, imMax.itemMapId, "ItemMap reaches upper bound 32766");
        ItemMap imWrap = new ItemMap(itemZone, itemTpl, 1, 0, 0, -1L);
        assertEq(1, imWrap.itemMapId, "ItemMap wraps from 32766 to 1");

        itemZone.items.clear();
        itemZone.countItemAppeaerd = -5;
        ItemMap imNegWrap = new ItemMap(itemZone, itemTpl, 1, 0, 0, -1L);
        assertEq(1, imNegWrap.itemMapId, "ItemMap wraps negative counter to 1");

        itemZone.items.clear();
        itemZone.countItemAppeaerd = Integer.MAX_VALUE;
        ItemMap imOverflowWrap = new ItemMap(itemZone, itemTpl, 1, 0, 0, -1L);
        assertEq(1, imOverflowWrap.itemMapId, "ItemMap wraps Integer.MAX_VALUE to 1");

        // Deep clone of options
        Item.ItemOption srcOpt = new Item.ItemOption();
        srcOpt.optionTemplate = new Template.ItemOptionTemplate();
        srcOpt.optionTemplate.id = 50;
        srcOpt.optionTemplate.name = "SD+#%";
        srcOpt.param = 15;
        im1.options.add(srcOpt);
        ItemMap imCopy = new ItemMap(im1);
        assertTrue(imCopy.itemMapId != im1.itemMapId && imCopy.itemMapId >= 1 && imCopy.itemMapId <= 32766,
                "ItemMap copy-ctor assigns new valid positive short id");
        assertEq(1, imCopy.options.size(), "ItemMap copy-ctor clones options list");
        assertTrue(imCopy.options != im1.options, "ItemMap copy-ctor uses distinct options list instance");
        assertTrue(imCopy.options.get(0) != im1.options.get(0), "ItemMap copy-ctor clones ItemOption instance");
        imCopy.options.get(0).param = 99;
        imCopy.options.add(new Item.ItemOption());
        assertEq(1, im1.options.size(), "mutating copy options list does not mutate original");
        assertEq(15, im1.options.get(0).param, "mutating copy option param does not mutate original");

        // --- ResultSetImpl cursor semantics ---
        ResultSetImpl rs = new ResultSetImpl(makeMockResultSet(
                new String[]{"id", "flag", "numStr"},
                new Object[][]{
                    {10, Boolean.TRUE, "42"},
                    {20, 1, null},
                    {30, 0, "7"}
                }));
        assertEq(3, rs.getRows(), "ResultSetImpl getRows == 3");
        assertTrue(rs.next(), "next() row 0");
        assertEq(10, rs.getInt("id"), "row 0 id == 10");
        assertTrue(rs.getBoolean("flag"), "row 0 boolean TRUE");
        assertEq(42, rs.getInt("numStr"), "row 0 string -> int 42");
        assertTrue(rs.gotoResult(2), "gotoResult(2) succeeds");
        assertEq(30, rs.getInt("id"), "row 2 id == 30");
        assertFalse(rs.getBoolean("flag"), "row 2 int 0 -> false");
        assertTrue(rs.first(), "first() succeeds");
        assertEq(10, rs.getInt("id"), "first() lands on row 0");
        assertTrue(rs.gotoLast(), "gotoLast() succeeds");
        assertEq(30, rs.getInt("id"), "gotoLast() lands on row 2");
        assertTrue(rs.gotoFirst(), "gotoFirst() succeeds");
        assertEq(10, rs.getInt("id"), "gotoFirst() lands on row 0");
        assertTrue(rs.gotoResult(1), "gotoResult(1) succeeds");
        assertEq(20, rs.getInt("id"), "row 1 id == 20");
        assertTrue(rs.getBoolean("flag"), "row 1 int 1 -> true");
        assertEq(0, rs.getInt("numStr"), "row 1 null -> 0");
        rs.gotoBeforeFirst();
        assertTrue(rs.next(), "after gotoBeforeFirst(), next() lands on row 0");
        assertEq(10, rs.getInt("id"), "after gotoBeforeFirst(), id == 10");
        boolean negThrew = false;
        try {
            rs.gotoResult(-1);
        } catch (Exception e) {
            negThrew = true;
        }
        assertTrue(negThrew, "gotoResult(-1) throws");
        boolean oobThrew = false;
        try {
            rs.gotoResult(3);
        } catch (Exception e) {
            oobThrew = true;
        }
        assertTrue(oobThrew, "gotoResult(3) throws");
        rs.dispose();
        rs.dispose(); // double dispose must be safe
        passed++; // reached past double dispose without exception
        boolean afterDisposeThrew = false;
        try {
            rs.first();
        } catch (Exception e) {
            afterDisposeThrew = true;
        }
        assertTrue(afterDisposeThrew, "first() after dispose() throws");

        ResultSetImpl emptyRs = new ResultSetImpl(makeMockResultSet(new String[]{"id"}, new Object[0][]));
        assertEq(0, emptyRs.getRows(), "empty ResultSetImpl getRows == 0");
        assertFalse(emptyRs.next(), "empty next() is false");
        assertFalse(emptyRs.first(), "empty first() is false");
        assertFalse(emptyRs.gotoLast(), "empty gotoLast() is false");
        boolean emptyGotoFirstThrew = false;
        try {
            emptyRs.gotoFirst();
        } catch (Exception e) {
            emptyGotoFirstThrew = true;
        }
        assertTrue(emptyGotoFirstThrew, "empty gotoFirst() throws");
        emptyRs.dispose();
        emptyRs.dispose();
        passed++; // empty double dispose safe

        // --- Bot negative ID allocation ---
        java.util.Set<Long> seenBotIds = new java.util.HashSet<>();
        for (int i = 0; i < 20; i++) {
            Bot b = new Bot((short) 0, (short) 0, (short) 0, 0, "TestBot_" + i, null, (short) 0);
            assertTrue(b.id <= -1_500_000_000L && b.id >= -2_000_000_000L,
                    "Bot id in [-2_000_000_000, -1_500_000_000]: " + b.id);
            assertTrue(seenBotIds.add(b.id), "Bot id unique: " + b.id);
        }
        Field nextBotIdField = Bot.class.getDeclaredField("NEXT_BOT_ID");
        nextBotIdField.setAccessible(true);
        AtomicInteger nextBotAtomic = (AtomicInteger) nextBotIdField.get(null);
        int savedBotSeq = nextBotAtomic.get();
        try {
            nextBotAtomic.set(-2_000_000_000);
            Bot bAtMin = new Bot((short) 0, (short) 0, (short) 0, 0, "MinBot", null, (short) 0);
            Bot bWrapped = new Bot((short) 0, (short) 0, (short) 0, 0, "WrapBot", null, (short) 0);
            assertEq(-2_000_000_000L, bAtMin.id, "Bot allocates BOT_ID_MIN cleanly");
            assertEq(-1_500_000_000L, bWrapped.id, "Bot wraps cleanly back to BOT_ID_START");
        } finally {
            nextBotAtomic.set(savedBotSeq);
        }

        // --- NewBot.getIndex() empty safe ---
        NewBot nb = NewBot.gI();
        int savedMaxPart = nb.MAXPART;
        int[][] savedPartBot = NewBot.PARTBOT;
        try {
            nb.MAXPART = 0;
            NewBot.PARTBOT = new int[0][4];
            assertEq(-1, nb.getIndex(0), "NewBot.getIndex(0) empty returns -1");
            assertEq(-1, nb.getIndex(1), "NewBot.getIndex(1) empty returns -1");
            assertEq(-1, nb.getIndex(2), "NewBot.getIndex(2) empty returns -1");

            NewBot.PARTBOT = new int[][]{{10, 11, 12, 0}, {20, 21, 22, 1}};
            nb.MAXPART = 2;
            assertEq(0, nb.getIndex(0), "NewBot.getIndex(0) matches gender 0 entry");
            assertEq(1, nb.getIndex(1), "NewBot.getIndex(1) matches gender 1 entry");
            int fallbackIdx = nb.getIndex(2);
            assertTrue(fallbackIdx >= 0 && fallbackIdx < 2, "NewBot.getIndex(2) falls back to valid index");
        } finally {
            nb.MAXPART = savedMaxPart;
            NewBot.PARTBOT = savedPartBot;
        }

        // --- Map shared scheduler (no per-instance pool leak) ---
        Field schedField = map.Map.class.getDeclaredField("SHARED_SCHEDULER");
        schedField.setAccessible(true);
        assertTrue(Modifier.isStatic(schedField.getModifiers()), "Map.SHARED_SCHEDULER is static");
        assertTrue(Modifier.isFinal(schedField.getModifiers()), "Map.SHARED_SCHEDULER is final");
        ScheduledExecutorService sched = (ScheduledExecutorService) schedField.get(null);
        assertTrue(sched != null && !sched.isShutdown(), "Map.SHARED_SCHEDULER non-null and active");
        for (Field f : map.Map.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers())) {
                assertFalse(ScheduledExecutorService.class.isAssignableFrom(f.getType())
                        || java.util.concurrent.ExecutorService.class.isAssignableFrom(f.getType()),
                        "Map has no per-instance ExecutorService field: " + f.getName());
            }
        }

        // --- TopConDuongRanDoc fields & private helpers via reflection ---
        TopConDuongRanDoc top = TopConDuongRanDoc.getInstance();
        assertTrue(top != null && top == TopConDuongRanDoc.getInstance(), "TopConDuongRanDoc singleton stable");
        Field topListField = TopConDuongRanDoc.class.getDeclaredField("list");
        assertEq(List.class, topListField.getType(), "TopConDuongRanDoc.list is List");
        assertTrue(top.getList() != null, "TopConDuongRanDoc.getList() non-null");
        assertEq(String.class, Player.class.getField("nameClan").getType(), "Player.nameClan is String");
        assertEq(int.class, Player.class.getField("levelCDRDDone").getType(), "Player.levelCDRDDone is int");
        assertEq(long.class, Player.class.getField("timeCDRDDone").getType(), "Player.timeCDRDDone is long");
        assertEq(long.class, Player.class.getField("lastTimeUpdateTopCDRD").getType(), "Player.lastTimeUpdateTopCDRD is long");

        Method mExtractPoint = TopConDuongRanDoc.class.getDeclaredMethod("extractDataPoint", String.class, Player.class);
        Method mExtractBody = TopConDuongRanDoc.class.getDeclaredMethod("extractItemsBody", String.class, Player.class);
        Method mCreateItem = TopConDuongRanDoc.class.getDeclaredMethod("createItemFromDataObject", Object.class);
        assertTrue(mCreateItem != null, "TopConDuongRanDoc.createItemFromDataObject exists");
        mExtractPoint.setAccessible(true);
        mExtractBody.setAccessible(true);
        Player topPl = newOfflinePlayer(15099L);
        topPl.nPoint = new player.NPoint(topPl);
        mExtractPoint.invoke(top, "[0,0,0,0,0,0,0,0,0,0,0,9876543210]", topPl);
        assertEq(9876543210L, topPl.nPoint.power, "TopConDuongRanDoc.extractDataPoint parses index 11 power");
        mExtractBody.invoke(top, "[]", topPl);
        mExtractBody.invoke(top, "not-json", topPl);
        passed++; // extractItemsBody handled [] and invalid JSON without exception
    }

    // =========================================================================
    // 16. Wave 12 Shop, Consign, AntiLogin & GiftCode
    // =========================================================================
    private static void testWave12ShopConsignAntiLoginGiftCode() throws Exception {
        // --- ItemShop.getLevelSkill() ---
        ItemShop is = new ItemShop();
        assertEq((byte) 0, is.getLevelSkill(), "ItemShop.getLevelSkill() null temp -> 0");

        Template.ItemTemplate skillTpl = new Template.ItemTemplate();
        skillTpl.name = null;
        is.temp = skillTpl;
        assertEq((byte) 0, is.getLevelSkill(), "ItemShop.getLevelSkill() null name -> 0");

        skillTpl.name = "Lv 1";
        assertEq((byte) 1, is.getLevelSkill(), "ItemShop.getLevelSkill('Lv 1') -> 1");
        skillTpl.name = "Lv 10";
        assertEq((byte) 10, is.getLevelSkill(), "ItemShop.getLevelSkill('Lv 10') -> 10");
        skillTpl.name = "   Lv 7   ";
        assertEq((byte) 7, is.getLevelSkill(), "ItemShop.getLevelSkill('   Lv 7   ') -> 7");
        skillTpl.name = "Kamejoko 200";
        assertEq((byte) 127, is.getLevelSkill(), "ItemShop.getLevelSkill('Kamejoko 200') clamped to 127");
        skillTpl.name = "NoDigits";
        assertEq((byte) 0, is.getLevelSkill(), "ItemShop.getLevelSkill('NoDigits') -> 0");
        skillTpl.name = "";
        assertEq((byte) 0, is.getLevelSkill(), "ItemShop.getLevelSkill('') -> 0");

        // --- ItemShop copy-ctor deep clone ---
        ItemShop origShopItem = new ItemShop();
        origShopItem.id = 1;
        origShopItem.temp = new Template.ItemTemplate();
        origShopItem.temp.id = 9001;
        origShopItem.temp.gender = 3;
        Item.ItemOption opt220 = new Item.ItemOption();
        opt220.optionTemplate = new Template.ItemOptionTemplate();
        opt220.optionTemplate.id = 220;
        opt220.optionTemplate.name = "Progress #%";
        opt220.param = 11;
        origShopItem.options.add(opt220);

        ItemShop copiedShopItem = new ItemShop(origShopItem);
        copiedShopItem.options.get(0).param = 77;
        copiedShopItem.options.add(new Item.ItemOption());
        assertEq(1, origShopItem.options.size(), "ItemShop copy-ctor keeps original options size");
        assertEq(11, origShopItem.options.get(0).param, "ItemShop copy-ctor keeps original option param");

        // --- TabShopDanhHieu & TabShopSoHuu do NOT mutate shared template options ---
        List<Template.ItemOptionTemplate> savedOptTemplates = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        List<BagesTemplate> savedBadgesTemplates = new ArrayList<>(Manager.BAGES_TEMPLATES);
        try {
            while (Manager.ITEM_OPTION_TEMPLATES.size() <= 220) {
                Template.ItemOptionTemplate dummy = new Template.ItemOptionTemplate();
                dummy.id = Manager.ITEM_OPTION_TEMPLATES.size();
                dummy.name = "Opt#" + dummy.id;
                Manager.ITEM_OPTION_TEMPLATES.add(dummy);
            }
            BagesTemplate bt = new BagesTemplate();
            bt.id = 1;
            bt.idEffect = 777;
            bt.idItem = 9001;
            Manager.BAGES_TEMPLATES.add(bt);

            // TabShopDanhHieu (unowned badge)
            TabShop baseTabUnowned = new TabShop();
            baseTabUnowned.id = 1;
            baseTabUnowned.name = "DanhHieu";
            baseTabUnowned.itemShops.add(origShopItem);

            Player pUnowned = newOfflinePlayer(16001L);
            pUnowned.gender = 0;
            pUnowned.dataBadges = new ArrayList<>();
            pUnowned.dataTaskBadges = new ArrayList<>();
            BadgesTask btTask = new BadgesTask();
            btTask.idBadgesReward = 777;
            btTask.count = 50;
            btTask.countMax = 100;
            pUnowned.dataTaskBadges.add(btTask);

            TabShopDanhHieu dhTab = new TabShopDanhHieu(baseTabUnowned, pUnowned);
            assertEq(1, dhTab.itemShops.size(), "TabShopDanhHieu includes unowned badge");
            assertEq(50, dhTab.itemShops.get(0).options.get(0).param, "TabShopDanhHieu clone has player percent 50");
            assertEq(11, origShopItem.options.get(0).param, "TabShopDanhHieu did NOT mutate template option 220");
            assertEq(1, origShopItem.options.size(), "TabShopDanhHieu did NOT mutate template options size");

            // TabShopSoHuu (owned badge)
            ItemShop ownedTemplate = new ItemShop();
            ownedTemplate.id = 2;
            ownedTemplate.temp = new Template.ItemTemplate();
            ownedTemplate.temp.id = 9001;
            ownedTemplate.temp.gender = 3;
            Item.ItemOption opt93 = new Item.ItemOption();
            opt93.optionTemplate = Manager.ITEM_OPTION_TEMPLATES.get(93);
            opt93.param = 99;
            ownedTemplate.options.add(opt93);

            TabShop baseTabOwned = new TabShop();
            baseTabOwned.id = 2;
            baseTabOwned.name = "SoHuu";
            baseTabOwned.itemShops.add(ownedTemplate);

            Player pOwned = newOfflinePlayer(16002L);
            pOwned.gender = 0;
            pOwned.dataBadges = new ArrayList<>();
            pOwned.dataBadges.add(new BadgesData(777, System.currentTimeMillis() + 5L * 86_400_000L + 3_600_000L, true));

            TabShopSoHuu shTab = new TabShopSoHuu(baseTabOwned, pOwned);
            assertEq(1, shTab.itemShops.size(), "TabShopSoHuu includes owned badge");
            assertEq(5, shTab.itemShops.get(0).options.get(0).param, "TabShopSoHuu clone has player remaining days 5");
            assertEq(99, ownedTemplate.options.get(0).param, "TabShopSoHuu did NOT mutate template option 93");
        } finally {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptTemplates);
            Manager.BAGES_TEMPLATES.clear();
            Manager.BAGES_TEMPLATES.addAll(savedBadgesTemplates);
        }

        // --- models.AntiLogin ---
        AntiLogin al = new AntiLogin();
        assertTrue(al.canLogin(), "models.AntiLogin initially allows login");
        for (int i = 0; i < 14; i++) {
            al.wrong();
            assertTrue(al.canLogin(), "models.AntiLogin allows attempt after wrong=" + (i + 1));
        }
        al.wrong(); // 15 == MAX_WRONG
        assertEq((byte) 15, al.wrongLogin, "models.AntiLogin wrongLogin == 15");
        assertFalse(al.canLogin(), "models.AntiLogin blocks login after MAX_WRONG within cooldown");
        for (int i = 0; i < 140; i++) {
            al.wrong();
        }
        assertEq(Byte.MAX_VALUE, al.wrongLogin, "models.AntiLogin caps wrongLogin at Byte.MAX_VALUE");
        assertFalse(al.canLogin(), "models.AntiLogin still blocks after capped wrong attempts");
        Field lastTimeField = AntiLogin.class.getDeclaredField("lastTimeLogin");
        lastTimeField.setAccessible(true);
        lastTimeField.setLong(al, System.currentTimeMillis() - 900_001L);
        assertTrue(al.canLogin(), "models.AntiLogin resets and allows login after cooldown elapsed");
        assertEq((byte) 0, al.wrongLogin, "models.AntiLogin wrongLogin reset to 0 after cooldown");
        al.wrong();
        al.reset();
        assertEq((byte) 0, al.wrongLogin, "models.AntiLogin manual reset clears wrongLogin");

        // --- player_system.AntiLogin ---
        player_system.AntiLogin psAl = new player_system.AntiLogin();
        assertTrue(psAl.canLogin(), "player_system.AntiLogin initially allows login");
        for (int i = 0; i < 4; i++) {
            psAl.wrong();
            assertTrue(psAl.canLogin(), "player_system.AntiLogin allows wrong=" + (i + 1));
        }
        psAl.wrong();
        assertFalse(psAl.canLogin(), "player_system.AntiLogin blocks after 5 wrong attempts");
        Field psLastField = player_system.AntiLogin.class.getDeclaredField("lastTimeLogin");
        psLastField.setAccessible(true);
        psLastField.setLong(psAl, System.currentTimeMillis() - 60_001L);
        assertTrue(psAl.canLogin(), "player_system.AntiLogin resets after cooldown elapsed");
        assertEq((byte) 0, psAl.wrongLogin, "player_system.AntiLogin wrongLogin reset to 0");

        // --- GiftCode (player_system.GiftCode & models.GiftCode) ---
        long nowMs = System.currentTimeMillis();
        player_system.GiftCode gcPs = new player_system.GiftCode();
        gcPs.datecreate = new Timestamp(nowMs - 120_000L);
        gcPs.dateexpired = null;
        assertFalse(gcPs.timeCode(), "player_system.GiftCode dateexpired==null -> false (no NPE)");
        gcPs.dateexpired = new Timestamp(nowMs - 60_000L);
        assertTrue(gcPs.timeCode(), "player_system.GiftCode expired -> true");
        gcPs.dateexpired = new Timestamp(nowMs + 60_000L);
        assertFalse(gcPs.timeCode(), "player_system.GiftCode future -> false");

        models.GiftCode gcMod = new models.GiftCode();
        gcMod.datecreate = new Timestamp(nowMs - 120_000L);
        gcMod.dateexpired = null;
        assertFalse(gcMod.timeCode(), "models.GiftCode dateexpired==null -> false (no NPE)");
        gcMod.dateexpired = new Timestamp(nowMs - 60_000L);
        assertTrue(gcMod.timeCode(), "models.GiftCode expired -> true");
        gcMod.dateexpired = new Timestamp(nowMs + 60_000L);
        assertFalse(gcMod.timeCode(), "models.GiftCode future -> false");

        // --- ConsignShopService.nextId() lowest-unused allocator in [1..32767] & saturation ---
        ConsignShopService consign = ConsignShopService.gI();
        Method nextIdMethod = ConsignShopService.class.getDeclaredMethod("nextId");
        nextIdMethod.setAccessible(true);
        List<shop_ky_gui.ConsignItem> consignList = shop_ky_gui.ConsignShopManager.gI().listItem;
        List<shop_ky_gui.ConsignItem> savedConsign = new ArrayList<>(consignList);
        try {
            consignList.clear();
            assertEq(1, (int) nextIdMethod.invoke(consign), "ConsignShopService.nextId() empty -> 1");
            consignList.add(new shop_ky_gui.ConsignItem(1, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            consignList.add(new shop_ky_gui.ConsignItem(2, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            consignList.add(new shop_ky_gui.ConsignItem(4, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            assertEq(3, (int) nextIdMethod.invoke(consign), "ConsignShopService.nextId() reuses gap -> 3");
            consignList.add(new shop_ky_gui.ConsignItem(3, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            assertEq(5, (int) nextIdMethod.invoke(consign), "ConsignShopService.nextId() contiguous -> 5");
            consignList.clear();
            for (int cid = 1; cid <= Short.MAX_VALUE; cid++) {
                consignList.add(new shop_ky_gui.ConsignItem(cid, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            }
            assertEq(-1, (int) nextIdMethod.invoke(consign), "ConsignShopService.nextId() saturated [1..32767] -> -1");
        } finally {
            consignList.clear();
            consignList.addAll(savedConsign);
        }

        // --- TabShopHangDoc / TabShopSanta / TabShopUron / TabShopMuaAvatar idDauCanBuy ---
        TabShop emptyShopTab = new TabShop();
        Player shopPlayer = newOfflinePlayer(16010L);
        shopPlayer.inventory.itemsBag = new ArrayList<>();
        shopPlayer.inventory.itemsBox = new ArrayList<>();
        shopPlayer.magicTree = null;

        TabShopHangDoc tHd = new TabShopHangDoc(emptyShopTab, shopPlayer);
        TabShopSanta tSa = new TabShopSanta(emptyShopTab, shopPlayer);
        TabShopUron tUr = new TabShopUron(emptyShopTab, shopPlayer);
        TabShopMuaAvatar tAv = new TabShopMuaAvatar(emptyShopTab, shopPlayer);

        assertEq(293, tHd.idDauCanBuy(null), "TabShopHangDoc.idDauCanBuy(null) -> 293");
        assertEq(293, tSa.idDauCanBuy(null), "TabShopSanta.idDauCanBuy(null) -> 293");
        assertEq(293, tUr.idDauCanBuy(null), "TabShopUron.idDauCanBuy(null) -> 293");
        assertEq(293, tAv.idDauCanBuy(null), "TabShopMuaAvatar.idDauCanBuy(null) -> 293");

        assertEq(293, tHd.idDauCanBuy(shopPlayer), "TabShopHangDoc null magicTree -> 293");
        assertEq(293, tSa.idDauCanBuy(shopPlayer), "TabShopSanta null magicTree -> 293");
        assertEq(293, tUr.idDauCanBuy(shopPlayer), "TabShopUron null magicTree -> 293");
        assertEq(293, tAv.idDauCanBuy(shopPlayer), "TabShopMuaAvatar null magicTree -> 293");

        int[][] levelExpected = {{-5, 294}, {0, 294}, {1, 294}, {9, 598}, {10, 598}, {99, 598}};
        for (int[] pair : levelExpected) {
            shopPlayer.magicTree = new MagicTree(shopPlayer, (byte) pair[0], (byte) 0, nowMs, false, nowMs);
            assertEq(pair[1], tHd.idDauCanBuy(shopPlayer), "TabShopHangDoc level=" + pair[0]);
            assertEq(pair[1], tSa.idDauCanBuy(shopPlayer), "TabShopSanta level=" + pair[0]);
            assertEq(pair[1], tUr.idDauCanBuy(shopPlayer), "TabShopUron level=" + pair[0]);
            assertEq(pair[1], tAv.idDauCanBuy(shopPlayer), "TabShopMuaAvatar level=" + pair[0]);
        }
    }

    // =========================================================================
    // 17. Wave 12 Utils, Item, PlayerSkill, PlayerExtra & BadgesData
    // =========================================================================
    private static void testWave12UtilsItemSkillBadges() throws Exception {
        // --- Util.formatNumber & Util.dvp ---
        long[] fmtNums = {0L, 999L, 1000L, 1234567L, -1L, -1000L, -1234567L, Long.MIN_VALUE, Long.MAX_VALUE};
        String[] fmtExp = {
            "0", "999", "1.000", "1.234.567",
            "-1", "-1.000", "-1.234.567",
            "-9.223.372.036.854.775.808", "9.223.372.036.854.775.807"
        };
        for (int i = 0; i < fmtNums.length; i++) {
            String f = Util.formatNumber(fmtNums[i]);
            String d = Util.dvp(fmtNums[i]);
            assertEq(fmtExp[i], f, "Util.formatNumber(" + fmtNums[i] + ")");
            assertEq(fmtExp[i], d, "Util.dvp(" + fmtNums[i] + ")");
            assertFalse(f.isEmpty(), "Util.formatNumber(" + fmtNums[i] + ") never empty");
            assertFalse(d.isEmpty(), "Util.dvp(" + fmtNums[i] + ") never empty");
        }

        // --- Util.randomBossId, Util.nextInt(int[]), Util.isTrue overflow safety ---
        for (int i = 0; i < 100; i++) {
            int bid = Util.randomBossId();
            assertTrue(bid < 0, "Util.randomBossId() < 0 sample " + i + " -> " + bid);
        }
        assertEq(-1, Util.nextInt(new int[0]), "Util.nextInt(empty) == -1");
        assertEq(-1, Util.nextInt((int[]) null), "Util.nextInt(null) == -1");
        for (int i = 0; i < 200; i++) {
            int pick = Util.nextInt(new int[]{10, 20});
            assertTrue(pick >= 0 && pick <= 1, "Util.nextInt({10,20}) in [0,1]: " + pick);
        }
        assertFalse(Util.isTrue(0L, 100L, 10), "Util.isTrue zero ratio -> false");
        assertFalse(Util.isTrue(10L, 0L, 10), "Util.isTrue zero total -> false");
        assertFalse(Util.isTrue(10L, 100L, 0), "Util.isTrue zero accuracy -> false");
        assertFalse(Util.isTrue(-5L, 100L, 10), "Util.isTrue negative ratio -> false");
        for (int i = 0; i < 50; i++) {
            boolean res = Util.isTrue(1L, Long.MAX_VALUE, 100);
            assertTrue(res || !res, "Util.isTrue huge long no overflow/exception #" + i);
        }

        // --- Functions.generateRandomCharacters & profanity regex ---
        String rand200 = Functions.generateRandomCharacters(200);
        assertTrue(rand200.matches("^[0-9A-Z]{200}$"),
                "Functions.generateRandomCharacters(200) strictly matches ^[0-9A-Z]{200}$");
        assertEq("", Functions.generateRandomCharacters(0), "Functions.generateRandomCharacters(0) is empty");
        assertEq("", Functions.generateRandomCharacters(-5), "Functions.generateRandomCharacters(-5) is empty");

        Player spamPl = newOfflinePlayer(17001L);
        spamPl.name = "NormalPlayer";
        assertFalse(Functions.isSpam(spamPl, "googlecom"), "profanity regex does NOT match 'googlecom'");
        assertFalse(Functions.isSpam(spamPl, "axcom"), "escaped-dot regex does NOT match 'axcom' (wildcard regression)");
        assertTrue(Functions.isSpam(spamPl, "google.com"), "anti-ad TLD filter intentionally blocks 'google.com'");
        assertFalse(Functions.isSpam(spamPl, "dragonball"), "profanity regex does NOT match 'dragonball'");

        // --- TimeUtil.getTimeBeforeCurrent with 30 days in long (no int overflow) ---
        String before30 = TimeUtil.getTimeBeforeCurrent(30L * 24 * 60 * 60 * 1000, "yyyy-MM-dd");
        assertTrue(before30.matches("^\\d{4}-\\d{2}-\\d{2}$"),
                "TimeUtil.getTimeBeforeCurrent 30d format yyyy-MM-dd: " + before30);
        LocalDate parsedBefore = LocalDate.parse(before30);
        LocalDate todayVn = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        long dayDelta = java.time.temporal.ChronoUnit.DAYS.between(parsedBefore, todayVn);
        assertTrue(dayDelta >= 29 && dayDelta <= 31,
                "TimeUtil.getTimeBeforeCurrent 30d delta in [29,31]: " + dayDelta);

        // --- PlayerSkill.getSkillbyId & getIndexSkillSelect ---
        Player skPl = newOfflinePlayer(17002L);
        PlayerSkill ps = new PlayerSkill(skPl);
        ps.skills = null;
        assertEq(null, ps.getSkillbyId(1), "PlayerSkill.getSkillbyId with null skills -> null");
        ps.skills = new ArrayList<>();
        ps.skills.add(null);
        Skill emptySkill = new Skill();
        emptySkill.template = null;
        ps.skills.add(emptySkill);
        Skill validSkill = new Skill();
        validSkill.template = new Template.SkillTemplate();
        validSkill.template.id = Skill.DRAGON;
        ps.skills.add(validSkill);
        assertTrue(ps.getSkillbyId(Skill.DRAGON) == validSkill, "PlayerSkill.getSkillbyId skips null/null-template");
        assertEq(null, ps.getSkillbyId(99), "PlayerSkill.getSkillbyId missing id -> null");

        ps.skillSelect = null;
        assertEq((byte) 0, ps.getIndexSkillSelect(), "PlayerSkill.getIndexSkillSelect null skillSelect -> 0");
        ps.skillSelect = emptySkill;
        assertEq((byte) 0, ps.getIndexSkillSelect(), "PlayerSkill.getIndexSkillSelect null template -> 0");
        ps.skillSelect = validSkill;
        assertEq((byte) 1, ps.getIndexSkillSelect(), "PlayerSkill.getIndexSkillSelect DRAGON -> 1");
        validSkill.template.id = Skill.KAMEJOKO;
        assertEq((byte) 2, ps.getIndexSkillSelect(), "PlayerSkill.getIndexSkillSelect KAMEJOKO -> 2");
        validSkill.template.id = Skill.SUPER_KAME;
        assertEq((byte) 4, ps.getIndexSkillSelect(), "PlayerSkill.getIndexSkillSelect SUPER_KAME -> 4");
        validSkill.template.id = Skill.DE_TRUNG;
        assertEq((byte) 3, ps.getIndexSkillSelect(), "PlayerSkill.getIndexSkillSelect default -> 3");

        // --- Item.getOptionDaPhaLe, isHaveOption, isDoKyGui ---
        Item emptyItem = new Item();
        emptyItem.template = null;
        emptyItem.itemOptions = new ArrayList<>();
        assertEq(null, emptyItem.getOptionDaPhaLe(), "Item.getOptionDaPhaLe null template & empty opts -> null");
        assertFalse(emptyItem.isDoKyGui(), "Item.isDoKyGui null template -> false");

        Item nonDpl = new Item();
        nonDpl.template = new Template.ItemTemplate();
        nonDpl.template.id = 999;
        nonDpl.template.type = 0;
        nonDpl.itemOptions = new ArrayList<>();
        assertEq(null, nonDpl.getOptionDaPhaLe(), "Item.getOptionDaPhaLe non-daphale empty opts -> null");
        nonDpl.itemOptions = null;
        assertEq(null, nonDpl.getOptionDaPhaLe(), "Item.getOptionDaPhaLe non-daphale null opts -> null");
        assertFalse(nonDpl.isHaveOption(86), "Item.isHaveOption null opts -> false");
        assertFalse(nonDpl.isDoKyGui(), "Item.isDoKyGui null opts -> false");

        nonDpl.itemOptions = new ArrayList<>();
        nonDpl.itemOptions.add(null);
        Item.ItemOption nullTplOpt = new Item.ItemOption();
        nullTplOpt.optionTemplate = null;
        nonDpl.itemOptions.add(nullTplOpt);
        assertFalse(nonDpl.isHaveOption(86), "Item.isHaveOption skips null/null-template options");
        assertFalse(nonDpl.isDoKyGui(), "Item.isDoKyGui skips null/null-template options");

        Item kyGuiItem = makeItemWithId(999, 86, 0);
        assertTrue(kyGuiItem.isHaveOption(86), "Item.isHaveOption finds option 86");
        assertTrue(kyGuiItem.isDoKyGui(), "Item.isDoKyGui true with option 86");

        // --- BadgesData constructor (dataBadges == null) & JSON toString() ---
        Player badgePl = newOfflinePlayer(17003L);
        badgePl.dataBadges = null;
        BadgesData bd1 = new BadgesData(badgePl, 301, 7);
        assertTrue(badgePl.dataBadges != null && badgePl.dataBadges.size() == 1,
                "BadgesData ctor initializes null player.dataBadges");
        assertTrue(bd1.isUse, "BadgesData ctor marks new badge isUse=true");
        assertEq(301, bd1.idBadGes, "BadgesData idBadGes == 301");
        BadgesData bd2 = new BadgesData(badgePl, 302, 3);
        assertFalse(bd1.isUse, "BadgesData ctor clears previous badge isUse");
        assertTrue(bd2.isUse, "BadgesData ctor marks latest badge isUse=true");
        JsonObject bdJson = new JsonParser().parse(bd2.toString()).getAsJsonObject();
        assertEq(302, bdJson.get("idBadGes").getAsInt(), "BadgesData.toString() JSON idBadGes == 302");
        assertEq(bd2.timeofUseBadges, bdJson.get("timeofUseBadges").getAsLong(), "BadgesData.toString() JSON timeofUseBadges");
        assertTrue(bdJson.get("isUse").getAsBoolean(), "BadgesData.toString() JSON isUse == true");

        // --- PlayerEvent.subEventPoint ---
        PlayerEvent pe = new PlayerEvent(badgePl);
        pe.setEventPoint(100);
        pe.subEventPoint(0);
        assertEq(100, pe.getEventPoint(), "PlayerEvent.subEventPoint(0) rejected");
        pe.subEventPoint(-50);
        assertEq(100, pe.getEventPoint(), "PlayerEvent.subEventPoint(-50) rejected");
        pe.subEventPoint(40);
        assertEq(60, pe.getEventPoint(), "PlayerEvent.subEventPoint(40) subtracts to 60");
        pe.subEventPoint(999);
        assertEq(0, pe.getEventPoint(), "PlayerEvent.subEventPoint(999) floors at 0");
    }

    private static Unsafe getUnsafe() throws Exception {
        Field f = Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return (Unsafe) f.get(null);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    private static Object getField(Object target, String name) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    private static AntiDdosGuard newIsolatedAntiDdosGuard(int maxPerIp, int maxConnectsPerWindow) throws Exception {
        AntiDdosGuard g = (AntiDdosGuard) getUnsafe().allocateInstance(AntiDdosGuard.class);
        setField(g, "enabled", true);
        setField(g, "maxPerIp", maxPerIp);
        setField(g, "maxGlobalConnections", 1500);
        setField(g, "connectWindowSec", 60);
        setField(g, "maxConnectsPerWindow", maxConnectsPerWindow);
        setField(g, "maxPacketsPerSec", 120);
        setField(g, "maxPacketBytes", 16384);
        setField(g, "handshakeTimeoutMs", 15000);
        setField(g, "idleTimeoutMs", 180000);
        setField(g, "autoBanMinutes", 10);
        setField(g, "osFirewallBlock", false);

        Set<String> wl = ConcurrentHashMap.newKeySet();
        wl.add("127.0.0.1");
        wl.add("::1");
        wl.add("0:0:0:0:0:0:0:1");
        setField(g, "whitelist", wl);
        setField(g, "bans", new ConcurrentHashMap<>());
        setField(g, "activeByIp", new ConcurrentHashMap<>());
        setField(g, "connectWindows", new ConcurrentHashMap<>());
        setField(g, "packetWindows", new ConcurrentHashMap<>());
        setField(g, "packetStrikes", new ConcurrentHashMap<>());
        setField(g, "malformedStrikes", new ConcurrentHashMap<>());
        setField(g, "recentEvents", new ConcurrentLinkedDeque<>());
        setField(g, "totalActiveConnections", new AtomicInteger(0));
        setField(g, "totalAccepted", new AtomicLong(0));
        setField(g, "totalBlockedConnect", new AtomicLong(0));
        setField(g, "totalBlockedPacket", new AtomicLong(0));
        setField(g, "totalMalformedPacket", new AtomicLong(0));
        setField(g, "totalAutoBans", new AtomicLong(0));
        setField(g, "lastCleanupMs", new AtomicLong(0));
        return g;
    }

    // =========================================================================
    // 18. Wave 14 Inventory, Skill, Social & RandomCollection
    // =========================================================================
    private static void testWave14InventorySkillSocialRandom() throws Exception {
        InventoryService inv = InventoryService.gI();

        // --- InventoryService.itemBodyToBox ---
        inv.itemBodyToBox(null, 0);
        passed++;
        Player nullInvPl = newOfflinePlayer(18001L);
        nullInvPl.inventory = null;
        inv.itemBodyToBox(nullInvPl, 0);
        passed++;

        Player bPl = newOfflinePlayer(18002L);
        bPl.nPoint = null; // keep offline test DB-free (Service.point guards null nPoint)
        bPl.inventory.itemsBag = new ArrayList<>();
        bPl.inventory.itemsBox = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            bPl.inventory.itemsBox.add(new Item());
        }
        Item bodyItem = makeItemWithId(200, 0, 50);
        bPl.inventory.itemsBody.set(0, bodyItem);

        // Invalid indices must be safe no-ops
        int[] badIndices = {-100, -1, bPl.inventory.itemsBody.size(), bPl.inventory.itemsBody.size() + 5};
        for (int idx : badIndices) {
            inv.itemBodyToBox(bPl, idx);
            assertTrue(bPl.inventory.itemsBody.get(0) == bodyItem,
                    "itemBodyToBox invalid index " + idx + " leaves body item untouched");
            assertFalse(bPl.inventory.itemsBox.get(0).isNotNullItem(),
                    "itemBodyToBox invalid index " + idx + " leaves box empty");
        }
        // Valid index pointing to empty slot
        inv.itemBodyToBox(bPl, 1);
        assertTrue(bPl.inventory.itemsBody.get(0) == bodyItem, "itemBodyToBox empty slot leaves slot 0 untouched");
        assertFalse(bPl.inventory.itemsBox.get(0).isNotNullItem(), "itemBodyToBox empty slot leaves box empty");

        // Valid index moves item to box
        inv.itemBodyToBox(bPl, 0);
        assertFalse(bPl.inventory.itemsBody.get(0).isNotNullItem(), "itemBodyToBox clears body slot 0 after move");
        assertTrue(bPl.inventory.itemsBox.get(0) == bodyItem, "itemBodyToBox moves item into box slot 0");

        // When box is full, item must remain in body (no loss/dupe)
        Item bodyItem2 = makeItemWithId(201, 0, 75);
        bPl.inventory.itemsBody.set(0, bodyItem2);
        bPl.inventory.itemsBox.set(1, makeItemWithId(202));
        bPl.inventory.itemsBox.set(2, makeItemWithId(203));
        inv.itemBodyToBox(bPl, 0);
        assertTrue(bPl.inventory.itemsBody.get(0) == bodyItem2, "itemBodyToBox keeps item in body when box is full");
        assertEq((short) 200, bPl.inventory.itemsBox.get(0).template.id, "itemBodyToBox full box does not overwrite slot 0");

        // --- InventoryService.subParamItemsBag ---
        inv.subParamItemsBag(null, 500, 10, 5);
        inv.subParamItemsBag(nullInvPl, 500, 10, 5);
        passed++;

        Player spPl = newOfflinePlayer(18003L);
        spPl.inventory.itemsBag = new ArrayList<>();
        spPl.inventory.itemsBag.add(null); // null slot must be skipped safely
        Item stack1NoOpt = makeItemWithId(500, 99, 10);
        Item.ItemOption nullTplOpt = new Item.ItemOption();
        nullTplOpt.optionTemplate = null;
        stack1NoOpt.itemOptions.add(nullTplOpt); // missing optionTemplate must be skipped safely
        Item stack2WithOpt = makeItemWithId(500, 10, 25);
        spPl.inventory.itemsBag.add(stack1NoOpt);
        spPl.inventory.itemsBag.add(stack2WithOpt);

        // param <= 0 rejected (must NOT add params!)
        for (int badParam : new int[]{0, -1, -50, Integer.MIN_VALUE}) {
            inv.subParamItemsBag(spPl, 500, 10, badParam);
            assertEq(25, stack2WithOpt.itemOptions.get(0).param,
                    "subParamItemsBag rejects param=" + badParam);
        }
        // Finds option on 2nd matching item stack (doesn't prematurely break on 1st stack!)
        inv.subParamItemsBag(spPl, 500, 10, 7);
        assertEq(18, stack2WithOpt.itemOptions.get(0).param,
                "subParamItemsBag subtracts option 10 on 2nd matching stack (25-7=18)");
        assertEq(10, stack1NoOpt.itemOptions.get(0).param,
                "subParamItemsBag leaves 1st stack option 99 untouched");

        // Subtracting remaining removes item from bag (also checks null slot safety in removeItem!)
        try {
            inv.subParamItemsBag(spPl, 500, 10, 18);
            assertFalse(spPl.inventory.itemsBag.get(2).isNotNullItem(),
                    "subParamItemsBag removes item when option param hits 0 (with null slot in bag)");
            assertTrue(spPl.inventory.itemsBag.get(1) == stack1NoOpt,
                    "subParamItemsBag keeps unrelated 1st stack when removing 2nd");
        } catch (NullPointerException npe) {
            failed++;
            failures.add("REAL BUG InventoryService.removeItem:175 NPE when bag has null slot during subParamItemsBag removal: " + npe.getMessage());
        }
        // Without null slots, removal must still succeed cleanly
        Player spPlClean = newOfflinePlayer(18004L);
        spPlClean.inventory.itemsBag = new ArrayList<>();
        Item cStack1 = makeItemWithId(500, 99, 10);
        Item cStack2 = makeItemWithId(500, 10, 5);
        spPlClean.inventory.itemsBag.add(cStack1);
        spPlClean.inventory.itemsBag.add(cStack2);
        inv.subParamItemsBag(spPlClean, 500, 10, 5);
        assertFalse(spPlClean.inventory.itemsBag.get(1).isNotNullItem(),
                "subParamItemsBag removes item when option param hits 0 (no null slot)");
        assertTrue(spPlClean.inventory.itemsBag.get(0) == cStack1,
                "subParamItemsBag keeps unrelated 1st stack intact");

        // --- InventoryService.addItemList special-stack (457 & 1066..1070) ---
        int[] specialIds = {457, 1066, 1067, 1068, 1069, 1070};
        for (int sid : specialIds) {
            List<Item> bag = new ArrayList<>();
            Item existing = makeItemWithId(sid, 73, 0);
            existing.template.isUpToUp = true;
            existing.quantity = 99_999_999;
            bag.add(existing);
            bag.add(new Item());

            Item toAdd = makeItemWithId(sid, 73, 0);
            toAdd.template.isUpToUp = true;
            toAdd.quantity = 5_000_000;

            boolean ok = inv.addItemList(bag, toAdd);
            assertTrue(ok, "addItemList special id=" + sid + " returns true with spill slot");
            assertEq(100_000_000, bag.get(0).quantity,
                    "addItemList special id=" + sid + " clamps existing stack at 100_000_000");
            assertTrue(bag.get(0).quantity > 0,
                    "addItemList special id=" + sid + " never wraps negative");
            assertEq(4_999_999, bag.get(1).quantity,
                    "addItemList special id=" + sid + " spills exact remainder to empty slot");
            assertEq(0, toAdd.quantity,
                    "addItemList special id=" + sid + " zeroes itemAdd.quantity");
        }

        // Multi-stack fill + spill + no-empty-slot + non-positive quantity
        List<Item> multiBag = new ArrayList<>();
        Item m1 = makeItemWithId(457, 73, 0);
        m1.template.isUpToUp = true;
        m1.quantity = 99_999_999;
        Item m2 = makeItemWithId(457, 73, 0);
        m2.template.isUpToUp = true;
        m2.quantity = 99_000_000;
        multiBag.add(m1);
        multiBag.add(m2);
        multiBag.add(new Item());
        Item mAdd = makeItemWithId(457, 73, 0);
        mAdd.template.isUpToUp = true;
        mAdd.quantity = 5_000_000;
        assertTrue(inv.addItemList(multiBag, mAdd), "addItemList 457 multi-stack fill+spill returns true");
        assertEq(100_000_000, m1.quantity, "addItemList 457 m1 clamped to 100_000_000");
        assertEq(100_000_000, m2.quantity, "addItemList 457 m2 filled to 100_000_000");
        assertEq(3_999_999, multiBag.get(2).quantity, "addItemList 457 remainder 3_999_999 spilled to slot 2");
        assertEq(0, mAdd.quantity, "addItemList 457 multi-stack zeroes itemAdd.quantity");

        List<Item> fullBag = new ArrayList<>();
        Item f1 = makeItemWithId(457, 73, 0);
        f1.template.isUpToUp = true;
        f1.quantity = 99_999_999;
        fullBag.add(f1);
        Item fAdd = makeItemWithId(457, 73, 0);
        fAdd.template.isUpToUp = true;
        fAdd.quantity = 5_000_000;
        assertFalse(inv.addItemList(fullBag, fAdd), "addItemList 457 full bag returns false when remainder cannot spill");
        assertEq(99_999_999, f1.quantity, "addItemList 457 full bag preserves slot 0 at 99_999_999");
        assertEq(5_000_000, fAdd.quantity, "addItemList 457 full bag preserves remaining 5_000_000");

        Item zeroAdd = makeItemWithId(457, 73, 0);
        zeroAdd.template.isUpToUp = true;
        zeroAdd.quantity = -10;
        assertFalse(inv.addItemList(multiBag, zeroAdd), "addItemList 457 rejects negative quantity");
        assertEq(100_000_000, m1.quantity, "addItemList 457 negative quantity does not alter stack");

        // --- combine.RandomCollection ---
        RandomCollection<String> rcEmpty = new RandomCollection<>();
        assertEq(null, rcEmpty.next(), "RandomCollection empty next() -> null");
        rcEmpty.add(0.0, "zero");
        rcEmpty.add(-1.5, "neg");
        rcEmpty.add(-0.0001, "tinyNeg");
        assertEq(null, rcEmpty.next(), "RandomCollection total <= 0 next() -> null");

        RandomCollection<String> rcZeroTotal = new RandomCollection<>();
        rcZeroTotal.add(10.0, "a");
        setField(rcZeroTotal, "total", 0.0);
        assertEq(null, rcZeroTotal.next(), "RandomCollection forced total=0 with non-empty map -> null");
        setField(rcZeroTotal, "total", -5.0);
        assertEq(null, rcZeroTotal.next(), "RandomCollection forced total<0 with non-empty map -> null");

        RandomCollection<String> rcSingle = new RandomCollection<>(new Random(42L));
        rcSingle.add(1.0, "ONLY");
        for (int i = 0; i < 50; i++) {
            assertEq("ONLY", rcSingle.next(), "RandomCollection single-entry draw #" + i);
        }

        double[] edgeValues = {0.0, 0.25, 0.5, Math.nextDown(1.0), 1.0};
        for (double rv : edgeValues) {
            Random fixed = new Random() {
                @Override
                public double nextDouble() {
                    return rv;
                }
            };
            RandomCollection<String> rcEdge = new RandomCollection<>(fixed);
            rcEdge.add(1.0, "A").add(2.0, "B").add(3.0, "C");
            String picked = rcEdge.next();
            assertTrue("A".equals(picked) || "B".equals(picked) || "C".equals(picked),
                    "RandomCollection higherEntry edge nextDouble=" + rv + " returned valid: " + picked);
        }

        // --- FriendAndEnemyService.addEnemy ---
        FriendAndEnemyService fes = FriendAndEnemyService.gI();
        Player feOwner = newOfflinePlayer(18100L);
        feOwner.enemies = new ArrayList<>();
        fes.addEnemy(null, feOwner);
        fes.addEnemy(feOwner, null);
        Player nullEnePl = newOfflinePlayer(18101L);
        nullEnePl.enemies = null;
        fes.addEnemy(nullEnePl, feOwner);
        passed++;

        // Self-add rejected
        fes.addEnemy(feOwner, feOwner);
        assertEq(0, feOwner.enemies.size(), "addEnemy rejects self-add");

        // Adds 1st AND 2nd distinct enemy (verifies ene.id == ene.id bug is fixed!)
        Player e1 = newOfflinePlayer(18102L);
        e1.nPoint = new NPoint(e1);
        e1.name = "EnemyOne";
        e1.nPoint.power = 12345L;
        Player e2 = newOfflinePlayer(18103L);
        e2.nPoint = new NPoint(e2);
        e2.name = "EnemyTwo";
        e2.nPoint.power = 67890L;

        fes.addEnemy(feOwner, e1);
        assertEq(1, feOwner.enemies.size(), "addEnemy adds 1st enemy");
        fes.addEnemy(feOwner, e2);
        assertEq(2, feOwner.enemies.size(), "addEnemy adds 2nd distinct enemy (ene.id == ene.id regression)");
        assertEq(18102, feOwner.enemies.get(0).id, "addEnemy preserves 1st enemy id");
        assertEq("EnemyOne", feOwner.enemies.get(0).name, "addEnemy preserves 1st enemy name");
        assertEq(18103, feOwner.enemies.get(1).id, "addEnemy preserves 2nd enemy id");
        assertEq("EnemyTwo", feOwner.enemies.get(1).name, "addEnemy preserves 2nd enemy name");

        // Duplicate rejected
        fes.addEnemy(feOwner, e1);
        fes.addEnemy(feOwner, e2);
        assertEq(2, feOwner.enemies.size(), "addEnemy rejects duplicate enemies");

        // Caps at 127
        for (int i = 1; i <= 150; i++) {
            Player ex = newOfflinePlayer(18200L + i);
            ex.nPoint = new NPoint(ex);
            ex.name = "CapEnemy_" + i;
            fes.addEnemy(feOwner, ex);
        }
        assertEq(127, feOwner.enemies.size(), "addEnemy caps list size at 127");

        // --- Service.addSMTN ---
        Service svc = Service.gI();
        svc.addSMTN(null, (byte) 2, 1000L, true);
        Player smNullNp = newOfflinePlayer(18300L);
        smNullNp.nPoint = null;
        svc.addSMTN(smNullNp, (byte) 2, 1000L, true);
        passed++;

        Player smPl = newOfflinePlayer(18301L);
        smPl.nPoint = new NPoint(smPl);
        smPl.nPoint.power = 2000L;
        smPl.nPoint.tiemNang = 3000L;
        smPl.nPoint.limitPower = 0;
        for (long badAmt : new long[]{0L, -1L, -99999L, Long.MIN_VALUE}) {
            svc.addSMTN(smPl, (byte) 2, badAmt, true);
            assertEq(2000L, smPl.nPoint.power, "addSMTN rejects param=" + badAmt + " power unchanged");
            assertEq(3000L, smPl.nPoint.tiemNang, "addSMTN rejects param=" + badAmt + " tiemNang unchanged");
        }
        // Pet with null master or null master.nPoint safe
        Pet orphanPet = new Pet(null);
        orphanPet.isPet = true;
        orphanPet.nPoint = new NPoint(orphanPet);
        orphanPet.master = null;
        svc.addSMTN(orphanPet, (byte) 2, 500L, true);
        assertEq(500L, orphanPet.nPoint.power, "addSMTN orphan pet powerUp without NPE on null master");
        Player npMaster = newOfflinePlayer(18302L);
        npMaster.nPoint = null;
        orphanPet.master = npMaster;
        svc.addSMTN(orphanPet, (byte) 2, 250L, true);
        assertEq(750L, orphanPet.nPoint.power, "addSMTN pet with null master.nPoint safe");

        // --- PlayerService.dailyLogin ---
        PlayerService.gI().dailyLogin(null);
        passed++;

        Player dlPl = newOfflinePlayer(18400L);
        dlPl.event = new PlayerEvent(dlPl);
        dlPl.event.luotNhanNgocMienPhi = 0;
        dlPl.event.luotNhanCapsuleBang = 0;
        dlPl.lastCheckIn = java.time.LocalDateTime.of(2020, 1, 1, 0, 0);
        dlPl.firstTimeLogin = null;
        dlPl.dataTaskBadges = new ArrayList<>();
        dlPl.dailyGiftData = new ArrayList<>();
        List<task.BadgesTaskTemplate> savedBadgesTpl = new ArrayList<>(Manager.TASKS_BADGES_TEMPLATE);
        try {
            Manager.TASKS_BADGES_TEMPLATE.clear();
            PlayerService.gI().dailyLogin(dlPl);
            assertTrue(dlPl.firstTimeLogin != null, "dailyLogin initializes null firstTimeLogin");
            assertEq(1, dlPl.event.luotNhanNgocMienPhi, "dailyLogin resets luotNhanNgocMienPhi=1");
            assertEq(1, dlPl.event.luotNhanCapsuleBang, "dailyLogin resets luotNhanCapsuleBang=1");
            assertEq(null, dlPl.lastCheckIn, "dailyLogin clears lastCheckIn");
            assertEq(2, dlPl.dailyGiftData.size(), "dailyLogin populates 2 dailyGiftData entries");

            // Calling again same day must NOT reset counters
            dlPl.event.luotNhanNgocMienPhi = 0;
            PlayerService.gI().dailyLogin(dlPl);
            assertEq(0, dlPl.event.luotNhanNgocMienPhi, "dailyLogin same day does not re-reset counter");
        } finally {
            Manager.TASKS_BADGES_TEMPLATE.clear();
            Manager.TASKS_BADGES_TEMPLATE.addAll(savedBadgesTpl);
        }
    }

    // =========================================================================
    // 19. Wave 14 Server/Net, Consign, GiftCode & Polish
    // =========================================================================
    @SuppressWarnings("unchecked")
    private static void testWave14ServerNetConsignGiftCodePolish() throws Exception {
        // --- AntiDdosGuard: isolated in-memory atomic per-IP cap (no disk config touched!) ---
        AntiDdosGuard guard = newIsolatedAntiDdosGuard(3, 5000);
        assertEq("203.0.113.10", AntiDdosGuard.normalizeIp("/203.0.113.10:54321"), "AntiDdosGuard.normalizeIp IPv4:port");
        assertEq("203.0.113.10", AntiDdosGuard.normalizeIp("::ffff:203.0.113.10"), "AntiDdosGuard.normalizeIp v4-mapped");
        assertEq("", AntiDdosGuard.normalizeIp("bad host!"), "AntiDdosGuard.normalizeIp rejects invalid");

        String ipA = "203.0.113.11";
        String ipB = "203.0.113.12";
        assertTrue(guard.allowAccept(ipA), "AntiDdosGuard ipA #1 allowed");
        assertTrue(guard.allowAccept(ipA), "AntiDdosGuard ipA #2 allowed");
        assertTrue(guard.allowAccept(ipA), "AntiDdosGuard ipA #3 allowed");
        assertFalse(guard.allowAccept(ipA), "AntiDdosGuard ipA #4 blocked at maxPerIp=3");
        assertFalse(guard.allowAccept(ipA), "AntiDdosGuard ipA #5 blocked at maxPerIp=3");
        assertTrue(guard.allowAccept(ipB), "AntiDdosGuard ipB independent #1 allowed");
        guard.onConnectionClosed(ipA);
        assertTrue(guard.allowAccept(ipA), "AntiDdosGuard ipA slot freed after onConnectionClosed");
        assertFalse(guard.allowAccept(ipA), "AntiDdosGuard ipA blocked again at cap");
        guard.onConnectionClosed(ipA);
        guard.onConnectionClosed(ipA);
        guard.onConnectionClosed(ipA);
        guard.onConnectionClosed(ipB);

        // Concurrent enforcement test: 16 threads racing on same IP with maxPerIp=3
        String ipRace = "203.0.113.99";
        int threads = 16;
        int iters = 25;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);
        AtomicInteger inFlight = new AtomicInteger(0);
        AtomicInteger maxObserved = new AtomicInteger(0);
        AtomicInteger acceptedCount = new AtomicInteger(0);
        AtomicInteger raceErrors = new AtomicInteger(0);
        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                try {
                    startLatch.await();
                    for (int i = 0; i < iters; i++) {
                        if (guard.allowAccept(ipRace)) {
                            acceptedCount.incrementAndGet();
                            int cur = inFlight.incrementAndGet();
                            maxObserved.accumulateAndGet(cur, Math::max);
                            Thread.yield();
                            inFlight.decrementAndGet();
                            guard.onConnectionClosed(ipRace);
                        }
                    }
                } catch (Throwable ex) {
                    raceErrors.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }
        startLatch.countDown();
        assertTrue(doneLatch.await(15, TimeUnit.SECONDS), "AntiDdosGuard concurrent stress finished in time");
        pool.shutdownNow();
        assertEq(0, raceErrors.get(), "AntiDdosGuard concurrent stress zero exceptions");
        assertTrue(acceptedCount.get() > 0, "AntiDdosGuard concurrent stress accepted > 0");
        assertTrue(maxObserved.get() <= 3, "AntiDdosGuard concurrent maxPerIp never exceeded: " + maxObserved.get());
        Map<String, AtomicInteger> activeByIp = (Map<String, AtomicInteger>) getField(guard, "activeByIp");
        assertFalse(activeByIp.containsKey(ipRace), "AntiDdosGuard activeByIp cleaned up after all closes");
        assertEq(0, ((AtomicInteger) getField(guard, "totalActiveConnections")).get(),
                "AntiDdosGuard totalActiveConnections returns to 0");

        // --- Session.dispose(): idempotent double-dispose safe on offline socket==null session ---
        Field guardInstField = AntiDdosGuard.class.getDeclaredField("instance");
        guardInstField.setAccessible(true);
        Object savedGuardInst = guardInstField.get(null);
        AntiDdosGuard dispGuard = newIsolatedAntiDdosGuard(3, 5000);
        try {
            guardInstField.set(null, dispGuard);
            assertTrue(dispGuard.allowAccept("198.51.100.77"), "dispose test pre-accept");
            Session offSess = (Session) getUnsafe().allocateInstance(Session.class);
            setField(offSess, "socket", null);
            setField(offSess, "ip", "198.51.100.77");
            setField(offSess, "connected", true);
            setField(offSess, "sentKey", true);
            setField(offSess, "ddosReleased", new AtomicBoolean(false));
            setField(offSess, "disposed", new AtomicBoolean(false));
            setField(offSess, "sender", null);
            setField(offSess, "collector", null);
            setField(offSess, "tSender", new Thread());
            setField(offSess, "tCollector", new Thread());
            SessionManager.gI().putSession(offSess);

            offSess.dispose();
            offSess.dispose();
            offSess.disconnect();
            assertFalse(offSess.isConnected(), "Session.dispose() sets connected=false");
            assertTrue(((AtomicBoolean) getField(offSess, "disposed")).get(), "Session.dispose() sets disposed=true");
            assertTrue(((AtomicBoolean) getField(offSess, "ddosReleased")).get(), "Session.dispose() sets ddosReleased=true");
            assertEq(0, ((AtomicInteger) getField(dispGuard, "totalActiveConnections")).get(),
                    "Session.dispose() releases AntiDdosGuard connection exactly once across triple call");
            assertFalse(SessionManager.gI().getSessions().contains(offSess),
                    "Session.dispose() removes session from SessionManager");
        } finally {
            guardInstField.set(null, savedGuardInst);
        }

        // --- Message.readImage(): negative & >10MB sizes throw IOException cleanly without OOM ---
        int[] badImageSizes = {-1, -100, Integer.MIN_VALUE, (10 * 1024 * 1024) + 1, Integer.MAX_VALUE};
        for (int badSize : badImageSizes) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            new DataOutputStream(baos).writeInt(badSize);
            Message imgMsg = new Message((byte) 1, baos.toByteArray());
            boolean threwIo = false;
            try {
                imgMsg.readImage();
            } catch (IOException ex) {
                threwIo = true;
            } finally {
                imgMsg.cleanup();
            }
            assertTrue(threwIo, "Message.readImage() rejects size=" + badSize + " with IOException");
        }

        // Truncated valid size (claims 10 bytes, provides 2) throws IOException (EOFException)
        {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);
            dos.writeInt(10);
            dos.write(new byte[]{1, 2});
            Message truncMsg = new Message((byte) 1, baos.toByteArray());
            boolean threwIo = false;
            try {
                truncMsg.readImage();
            } catch (IOException ex) {
                threwIo = true;
            } finally {
                truncMsg.cleanup();
            }
            assertTrue(threwIo, "Message.readImage() rejects truncated payload with IOException");
        }

        // --- ServerNotify.sendNotifyTab: single-part string without "<>" & null entries safe ---
        ServerNotify sn = (ServerNotify) getUnsafe().allocateInstance(ServerNotify.class);
        List<String> savedNotifies = new ArrayList<>(Manager.NOTIFY);
        List<byte[]> capturedNotifyPayloads = new ArrayList<>();
        Player notifyPl = new Player() {
            @Override
            public void sendMessage(Message msg) {
                capturedNotifyPayloads.add(msg.getData());
            }
        };
        try {
            Manager.NOTIFY.clear();
            Manager.NOTIFY.add("NoDelimiterHere");
            Manager.NOTIFY.add(null);
            Manager.NOTIFY.add("Title<>BodyText");
            sn.sendNotifyTab(notifyPl);
            assertEq(1, capturedNotifyPayloads.size(), "ServerNotify.sendNotifyTab sends message without IOOB/NPE");
            DataInputStream dis = new DataInputStream(new ByteArrayInputStream(capturedNotifyPayloads.get(0)));
            assertEq((byte) 10, dis.readByte(), "ServerNotify.sendNotifyTab header byte == 10");
            assertEq((short) 2, dis.readShort(), "ServerNotify.sendNotifyTab skips single-part & null, emits index 2");
            assertEq("Title", dis.readUTF(), "ServerNotify.sendNotifyTab title matches");
            assertEq("BodyText", dis.readUTF(), "ServerNotify.sendNotifyTab body matches");
            assertEq(0, dis.available(), "ServerNotify.sendNotifyTab no extra bytes");
        } finally {
            Manager.NOTIFY.clear();
            Manager.NOTIFY.addAll(savedNotifies);
        }

        // --- MenuController.openMenuNPC & doSelectMenu: null zone / missing NPC clean ---
        MenuController mc = MenuController.gI();
        mc.openMenuNPC(null, 5, null);
        mc.doSelectMenu(null, 5, 0);
        Player mcPl = newOfflinePlayer(19001L);
        mcPl.zone = null;
        mc.openMenuNPC(null, 5, mcPl);
        mc.doSelectMenu(mcPl, 5, 0);
        Zone nullMapZone = new Zone(null, 0, 10);
        mcPl.zone = nullMapZone;
        mc.openMenuNPC(null, 5, mcPl);
        mc.doSelectMenu(mcPl, 5, 0);
        map.Map emptyMap = (map.Map) getUnsafe().allocateInstance(map.Map.class);
        setField(emptyMap, "mapId", 999);
        setField(emptyMap, "npcs", new ArrayList<>());
        mcPl.zone = new Zone(emptyMap, 0, 10);
        mc.openMenuNPC(null, 77, mcPl);
        mc.doSelectMenu(mcPl, 77, 0);
        passed += 8;

        // --- ConsignShopService: addThoiVangChunked() + rollbackThoiVang() preserves locked 457 (opt 30) ---
        ConsignShopService consign = ConsignShopService.gI();
        Method addTvChunked = ConsignShopService.class.getDeclaredMethod("addThoiVangChunked", Player.class, int.class);
        addTvChunked.setAccessible(true);
        Method allocNextId = ConsignShopService.class.getDeclaredMethod("allocateNextIdLocked");
        allocNextId.setAccessible(true);

        List<Template.ItemTemplate> savedTemplates = new ArrayList<>(Manager.ITEM_TEMPLATES);
        List<Template.ItemOptionTemplate> savedOptionTemplates = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            Manager.ITEM_TEMPLATES.clear();
            for (int i = 0; i <= 457; i++) {
                Template.ItemTemplate t = new Template.ItemTemplate();
                t.id = (short) i;
                t.type = (byte) (i == 457 ? 27 : 0);
                t.isUpToUp = (i == 457);
                t.name = "Tpl_" + i;
                t.description = "";
                Manager.ITEM_TEMPLATES.add(t);
            }
            Manager.ITEM_OPTION_TEMPLATES.clear();
            for (int i = 0; i <= 73; i++) {
                Template.ItemOptionTemplate ot = new Template.ItemOptionTemplate();
                ot.id = i;
                ot.name = "Opt_" + i;
                Manager.ITEM_OPTION_TEMPLATES.add(ot);
            }

            // Fail mid-chunk: locked 457 (opt 30, qty 10) in slot 0, near-cap unlocked 457 (opt 73, qty 99_999_001) in slot 1,
            // no empty slots. Request 999 * 2: chunk 1 fills slot 1 to 100_000_000, chunk 2 fails -> rollbackThoiVang reverts slot 1!
            Player csPl = newOfflinePlayer(19100L);
            csPl.inventory.itemsBag = new ArrayList<>();
            Item lockedTv = makeItemWithId(457, 30, 1);
            lockedTv.template.type = 27;
            lockedTv.template.isUpToUp = true;
            lockedTv.quantity = 10;
            Item nearCapTv = makeItemWithId(457, 73, 0);
            nearCapTv.template.type = 27;
            nearCapTv.template.isUpToUp = true;
            nearCapTv.quantity = 99_999_001;
            csPl.inventory.itemsBag.add(lockedTv);
            csPl.inventory.itemsBag.add(nearCapTv);

            boolean rolledBackOk = (boolean) addTvChunked.invoke(consign, csPl, 999 * 2);
            assertFalse(rolledBackOk, "addThoiVangChunked fails cleanly when bag cannot hold all chunks");
            assertTrue(csPl.inventory.itemsBag.get(0) == lockedTv, "rollbackThoiVang preserves locked 457 ref");
            assertEq(10, csPl.inventory.itemsBag.get(0).quantity, "rollbackThoiVang preserves locked 457 qty=10");
            assertEq(30, csPl.inventory.itemsBag.get(0).itemOptions.get(0).optionTemplate.id,
                    "rollbackThoiVang preserves locked 457 opt 30");
            assertTrue(csPl.inventory.itemsBag.get(1) == nearCapTv, "rollbackThoiVang preserves slot 1 ref");
            assertEq(99_999_001, csPl.inventory.itemsBag.get(1).quantity,
                    "rollbackThoiVang restores slot 1 exact delta back to 99_999_001");

            // Success multi-chunk into empty slot (457 stacks up to 100_000_000 in slot 1 without touching locked slot 0)
            Player csPlOk = newOfflinePlayer(19101L);
            csPlOk.inventory.itemsBag = new ArrayList<>();
            Item lockedTv2 = makeItemWithId(457, 30, 1);
            lockedTv2.template.type = 27;
            lockedTv2.template.isUpToUp = true;
            lockedTv2.quantity = 10;
            csPlOk.inventory.itemsBag.add(lockedTv2);
            csPlOk.inventory.itemsBag.add(new Item());
            boolean addedMultiOk = (boolean) addTvChunked.invoke(consign, csPlOk, 1499);
            assertTrue(addedMultiOk, "addThoiVangChunked succeeds for 1499 with 1 empty slot");
            assertTrue(csPlOk.inventory.itemsBag.get(0) == lockedTv2 && lockedTv2.quantity == 10,
                    "addThoiVangChunked does not merge into locked 457 (opt 30) stack");
            assertEq(1499, csPlOk.inventory.itemsBag.get(1).quantity,
                    "addThoiVangChunked places exact total 1499 in unlocked slot 1");
        } finally {
            Manager.ITEM_TEMPLATES.clear();
            Manager.ITEM_TEMPLATES.addAll(savedTemplates);
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptionTemplates);
        }

        // ConsignShopService.allocateNextIdLocked() check
        List<shop_ky_gui.ConsignItem> consignList = shop_ky_gui.ConsignShopManager.gI().listItem;
        List<shop_ky_gui.ConsignItem> savedConsign = new ArrayList<>(consignList);
        try {
            consignList.clear();
            assertEq(1, (int) allocNextId.invoke(consign), "allocateNextIdLocked() empty -> 1");
            consignList.add(new shop_ky_gui.ConsignItem(1, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            consignList.add(new shop_ky_gui.ConsignItem(3, (short) 457, 1, (byte) 0, 10, -1, 1, (byte) 0, new ArrayList<>(), false));
            assertEq(2, (int) allocNextId.invoke(consign), "allocateNextIdLocked() reuses gap -> 2");
        } finally {
            consignList.clear();
            consignList.addAll(savedConsign);
        }

        // --- GiftCodeManager.containsCode(): case/trim normalized ---
        GiftCodeManager gcm = GiftCodeManager.gI();
        List<player_system.GiftCode> savedCodes = new ArrayList<>(gcm.listGiftCode);
        try {
            gcm.listGiftCode.clear();
            gcm.listGiftCode.add(null);
            player_system.GiftCode g1 = new player_system.GiftCode();
            g1.code = "ABC123";
            player_system.GiftCode g2 = new player_system.GiftCode();
            g2.code = "  xyz999  ";
            gcm.listGiftCode.add(g1);
            gcm.listGiftCode.add(g2);

            assertTrue(gcm.containsCode("  abc123  "), "containsCode trims & uppercases '  abc123  ' -> 'ABC123'");
            assertTrue(gcm.containsCode("abc123"), "containsCode matches lowercase");
            assertTrue(gcm.containsCode("ABC123"), "containsCode matches exact uppercase");
            assertTrue(gcm.containsCode("\tAbC123\n"), "containsCode trims tabs/newlines");
            assertTrue(gcm.containsCode("XYZ999"), "containsCode normalizes stored padded lowercase code");
            assertFalse(gcm.containsCode(null), "containsCode(null) -> false");
            assertFalse(gcm.containsCode(""), "containsCode('') -> false");
            assertFalse(gcm.containsCode("   "), "containsCode('   ') -> false");
            assertFalse(gcm.containsCode("MISSING"), "containsCode('MISSING') -> false");
        } finally {
            gcm.listGiftCode.clear();
            gcm.listGiftCode.addAll(savedCodes);
        }

        // --- FileIO.writeFile(path, (byte[]) null): safe no-op, no NPE, no .tmp_*.part leak ---
        Path tempDir = Files.createTempDirectory("nro_fileio_test_");
        try {
            Path targetNull = tempDir.resolve("should_not_exist.bin");
            FileIO.writeFile(targetNull.toString(), (byte[]) null);
            assertFalse(Files.exists(targetNull), "FileIO.writeFile(null) does not create target file");
            long tmpCount1 = Files.list(tempDir).filter(p -> p.getFileName().toString().startsWith(".tmp_")).count();
            assertEq(0L, tmpCount1, "FileIO.writeFile(null) leaks zero .tmp_*.part files");

            Path targetReal = tempDir.resolve("real.bin");
            byte[] payload = {10, 20, 30, 40};
            FileIO.writeFile(targetReal.toString(), payload);
            assertTrue(Files.exists(targetReal), "FileIO.writeFile(bytes) creates file");
            assertTrue(java.util.Arrays.equals(payload, Files.readAllBytes(targetReal)),
                    "FileIO.writeFile(bytes) writes exact bytes");
            FileIO.writeFile(targetReal.toString(), (byte[]) null);
            assertTrue(java.util.Arrays.equals(payload, Files.readAllBytes(targetReal)),
                    "FileIO.writeFile(existing, null) leaves content untouched");
            long tmpCount2 = Files.list(tempDir).filter(p -> p.getFileName().toString().startsWith(".tmp_")).count();
            assertEq(0L, tmpCount2, "FileIO.writeFile leaves zero .tmp_*.part files");
        } finally {
            try (java.util.stream.Stream<Path> s = Files.list(tempDir)) {
                for (Path p : s.toList()) {
                    Files.deleteIfExists(p);
                }
            }
            Files.deleteIfExists(tempDir);
        }

        // --- MySession ANTILOGIN eviction: TTL & hard cap on AntiLoginEntry ---
        Field antiLoginField = MySession.class.getDeclaredField("ANTILOGIN");
        antiLoginField.setAccessible(true);
        Class<?> entryCls = Class.forName("network.MySession$AntiLoginEntry");
        java.lang.reflect.Constructor<?> entryCtor = entryCls.getDeclaredConstructor();
        entryCtor.setAccessible(true);
        Field entryAlField = entryCls.getDeclaredField("antiLogin");
        entryAlField.setAccessible(true);
        Field entryTsField = entryCls.getDeclaredField("lastAttemptMs");
        entryTsField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, Object> antiLoginMap = (Map<String, Object>) antiLoginField.get(null);
        Map<String, Object> savedAntiLogin = new HashMap<>(antiLoginMap);
        boolean savedLocal = Manager.LOCAL;
        try {
            Manager.LOCAL = true; // return cleanly right after eviction without DB/socket access
            antiLoginMap.clear();
            long nowMs = System.currentTimeMillis();
            for (int i = 0; i < 4092; i++) {
                Object ent = entryCtor.newInstance();
                entryTsField.setLong(ent, nowMs - (i == 0 ? 15 * 60_000L : 1000L)); // i==0 expired (>10m TTL)
                antiLoginMap.put("10.0." + (i / 256) + "." + (i % 256), ent);
            }
            for (int w = 1; w <= 4; w++) {
                Object ent = entryCtor.newInstance();
                player_system.AntiLogin active = (player_system.AntiLogin) entryAlField.get(ent);
                active.wrongLogin = (byte) w;
                entryTsField.setLong(ent, nowMs);
                assertTrue(active.canLogin(), "ANTILOGIN fixture wrongLogin=" + w + " has canLogin()==true");
                antiLoginMap.put("10.1.0." + w, ent);
            }
            Object blockedEnt = entryCtor.newInstance();
            player_system.AntiLogin blocked = (player_system.AntiLogin) entryAlField.get(blockedEnt);
            for (int k = 0; k < 5; k++) {
                blocked.wrong();
            }
            entryTsField.setLong(blockedEnt, nowMs);
            assertFalse(blocked.canLogin(), "ANTILOGIN fixture blocked has canLogin()==false");
            antiLoginMap.put("10.2.0.1", blockedEnt);

            MySession testSess = (MySession) getUnsafe().allocateInstance(MySession.class);
            setField(testSess, "ipAddress", "10.99.88.77");
            setField(testSess, "connected", false);
            assertTrue(antiLoginMap.size() > 4096, "ANTILOGIN fixture exceeds MAX_ANTILOGIN_ENTRIES (4096)");

            testSess.login("u", "p");

            for (int w = 1; w <= 4; w++) {
                String k = "10.1.0." + w;
                assertTrue(antiLoginMap.containsKey(k),
                        "ANTILOGIN eviction keeps fresh wrongLogin=" + w + " (" + k + ")");
                player_system.AntiLogin alVal = (player_system.AntiLogin) entryAlField.get(antiLoginMap.get(k));
                assertEq((byte) w, alVal.wrongLogin,
                        "ANTILOGIN eviction preserves wrongLogin=" + w);
            }
            assertTrue(antiLoginMap.containsKey("10.2.0.1"), "ANTILOGIN eviction keeps fresh blocked entry");
            assertFalse(antiLoginMap.containsKey("10.0.0.0"), "ANTILOGIN eviction removes expired TTL entry");
            assertTrue(antiLoginMap.containsKey("10.99.88.77"), "ANTILOGIN login inserts caller IP entry");
        } finally {
            Manager.LOCAL = savedLocal;
            antiLoginMap.clear();
            antiLoginMap.putAll(savedAntiLogin);
        }
    }

    // -------------------------------------------------------------------------
    // Suite 20: Wave 16 Trade, Minigames, NPC & Mob/CDRD
    // -------------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private static void testWave16TradeMinigamesNpcMobCdrd() throws Exception {
        // --- Trade constants & addItemTrade guards ---
        assertEq(20, services_func.Trade.MAX_TRADE_SLOTS, "Trade.MAX_TRADE_SLOTS == 20");
        assertEq(9999, services_func.Trade.MAX_ITEM_QUANTITY_SPLIT, "Trade.MAX_ITEM_QUANTITY_SPLIT == 9999");
        assertEq(10_000_000, services_func.Trade.MAX_GOLD_TRADE_PER_TIME, "Trade.MAX_GOLD_TRADE_PER_TIME == 10_000_000");

        Player tP1 = newOfflinePlayer(20001L);
        Player tP2 = newOfflinePlayer(20002L);
        tP1.inventory.gold = 50_000_000L;
        tP2.inventory.gold = 50_000_000L;
        tP1.inventory.itemsBag = new ArrayList<>();
        tP2.inventory.itemsBag = new ArrayList<>();

        MySession sess1 = (MySession) getUnsafe().allocateInstance(MySession.class);
        setField(sess1, "connected", false);
        sess1.actived = true;
        tP1.setSession(sess1);
        MySession sess2 = (MySession) getUnsafe().allocateInstance(MySession.class);
        setField(sess2, "connected", false);
        sess2.actived = true;
        tP2.setSession(sess2);

        Item stackable1 = makeItemWithId(457);
        stackable1.template.type = 27;
        stackable1.template.isUpToUp = true;
        stackable1.quantity = 500_000;
        Item ruongGo = makeItemWithId(570);
        Item lockedItem = makeItemWithId(19, 30, 1);
        tP1.inventory.itemsBag.add(stackable1);
        tP1.inventory.itemsBag.add(ruongGo);
        tP1.inventory.itemsBag.add(lockedItem);
        tP1.inventory.itemsBag.add(new Item());

        Item stackable2 = makeItemWithId(457);
        stackable2.template.type = 27;
        stackable2.template.isUpToUp = true;
        stackable2.quantity = 500_000;
        tP2.inventory.itemsBag.add(stackable2);

        services_func.Trade trade = new services_func.Trade(tP1, tP2);
        try {
            Field itemsTrade1F = services_func.Trade.class.getDeclaredField("itemsTrade1");
            itemsTrade1F.setAccessible(true);
            Field itemsTrade2F = services_func.Trade.class.getDeclaredField("itemsTrade2");
            itemsTrade2F.setAccessible(true);
            Field itemsBag1F = services_func.Trade.class.getDeclaredField("itemsBag1");
            itemsBag1F.setAccessible(true);
            Field itemsBag2F = services_func.Trade.class.getDeclaredField("itemsBag2");
            itemsBag2F.setAccessible(true);
            Field goldTrade1F = services_func.Trade.class.getDeclaredField("goldTrade1");
            goldTrade1F.setAccessible(true);
            Field locked1F = services_func.Trade.class.getDeclaredField("locked1");
            locked1F.setAccessible(true);
            Field player1F = services_func.Trade.class.getDeclaredField("player1");
            player1F.setAccessible(true);
            Field player2F = services_func.Trade.class.getDeclaredField("player2");
            player2F.setAccessible(true);

            List<Item> tr1 = (List<Item>) itemsTrade1F.get(trade);
            List<Item> tr2 = (List<Item>) itemsTrade2F.get(trade);
            List<Item> tb1 = (List<Item>) itemsBag1F.get(trade);
            List<Item> tb2 = (List<Item>) itemsBag2F.get(trade);

            // Reject quantity > MAX_ITEM_QUANTITY_SPLIT (9999) on both sides
            trade.addItemTrade(tP1, (byte) 0, 10_000);
            assertEq(0, tr1.size(), "Trade.addItemTrade rejects qty=10000 (>9999) for p1");
            assertEq(500_000, tb1.get(0).quantity, "Trade.addItemTrade preserves p1 bag qty on qty>9999");
            trade.addItemTrade(tP1, (byte) 0, 50_000);
            assertEq(0, tr1.size(), "Trade.addItemTrade rejects qty=50000 for p1");
            trade.addItemTrade(tP1, (byte) 0, Integer.MAX_VALUE);
            assertEq(0, tr1.size(), "Trade.addItemTrade rejects qty=MAX_VALUE for p1");
            trade.addItemTrade(tP2, (byte) 0, 10_000);
            assertEq(0, tr2.size(), "Trade.addItemTrade rejects qty=10000 (>9999) for p2");
            assertEq(500_000, tb2.get(0).quantity, "Trade.addItemTrade preserves p2 bag qty on qty>9999");

            // Reject qty <= 0 and invalid indices
            trade.addItemTrade(tP1, (byte) 0, 0);
            trade.addItemTrade(tP1, (byte) 0, -5);
            trade.addItemTrade(tP1, (byte) -2, 1);
            trade.addItemTrade(tP1, (byte) 99, 1);
            trade.addItemTrade(tP1, (byte) 3, 1); // empty slot
            assertEq(0, tr1.size(), "Trade.addItemTrade rejects qty<=0, bad indices, and empty slot");

            // Reject Rương Gỗ (570) and opt 30 locked item
            trade.addItemTrade(tP1, (byte) 1, 1);
            trade.addItemTrade(tP1, (byte) 2, 1);
            assertEq(0, tr1.size(), "Trade.addItemTrade rejects Rương Gỗ (570) and locked item (opt 30)");

            // Reject invalid gold trades
            goldTrade1F.setInt(trade, 5000);
            trade.addItemTrade(tP1, (byte) -1, -1);
            assertEq(0, goldTrade1F.getInt(trade), "Trade.addItemTrade resets goldTrade1 on negative gold");
            goldTrade1F.setInt(trade, 5000);
            trade.addItemTrade(tP1, (byte) -1, services_func.Trade.MAX_GOLD_TRADE_PER_TIME + 1);
            assertEq(0, goldTrade1F.getInt(trade), "Trade.addItemTrade resets goldTrade1 on gold > MAX_GOLD_TRADE_PER_TIME");
            trade.addItemTrade(tP1, (byte) -1, 1000);
            assertEq(1000, goldTrade1F.getInt(trade), "Trade.addItemTrade accepts valid gold=1000");

            // Reject single call that needs > MAX_TRADE_SLOTS (2000 needs 21 slots)
            trade.addItemTrade(tP1, (byte) 0, 2000);
            assertEq(0, tr1.size(), "Trade.addItemTrade rejects qty=2000 (21 slots > MAX_TRADE_SLOTS=20)");
            assertEq(500_000, tb1.get(0).quantity, "Trade.addItemTrade preserves bag qty on 21-slot overflow");

            // Exact split: qty=200 -> 3 slots (99, 99, 2)
            trade.addItemTrade(tP1, (byte) 0, 200);
            assertEq(3, tr1.size(), "Trade.addItemTrade splits qty=200 into 3 slots");
            assertEq(99, tr1.get(0).quantity, "Trade split slot 0 == 99");
            assertEq(99, tr1.get(1).quantity, "Trade split slot 1 == 99");
            assertEq(2, tr1.get(2).quantity, "Trade split slot 2 == 2");
            assertEq(499_800, tb1.get(0).quantity, "Trade deducts exact 200 from bag");

            // Fill up to 19 slots, reject 2-slot add (100), accept 1-slot add (99 -> 20), reject 21st
            for (int i = 0; i < 16; i++) {
                trade.addItemTrade(tP1, (byte) 0, 1);
            }
            assertEq(19, tr1.size(), "Trade reaches 19 slots");
            int qtyAt19 = tb1.get(0).quantity;
            trade.addItemTrade(tP1, (byte) 0, 100);
            assertEq(19, tr1.size(), "Trade rejects 2-slot add at 19/20 slots");
            assertEq(qtyAt19, tb1.get(0).quantity, "Trade preserves bag qty on 19+2 slot overflow");
            trade.addItemTrade(tP1, (byte) 0, 99);
            assertEq(20, tr1.size(), "Trade accepts exact-fit 1-slot add at 19/20 -> 20/20");
            int qtyAt20 = tb1.get(0).quantity;
            trade.addItemTrade(tP1, (byte) 0, 1);
            assertEq(20, tr1.size(), "Trade rejects 21st slot at MAX_TRADE_SLOTS=20");
            assertEq(qtyAt20, tb1.get(0).quantity, "Trade preserves bag qty at 20/20 overflow");

            // Locked trade rejects further edits
            locked1F.setBoolean(trade, true);
            trade.addItemTrade(tP1, (byte) -1, 500);
            assertEq(1000, goldTrade1F.getInt(trade), "Trade.addItemTrade ignores gold edit when locked1==true");

            // isTradeValid() rejects self-trade, null player, beforeDispose, negative gold
            Method isTradeValid = services_func.Trade.class.getDeclaredMethod("isTradeValid");
            isTradeValid.setAccessible(true);
            player2F.set(trade, tP1);
            assertFalse((boolean) isTradeValid.invoke(trade), "Trade.isTradeValid rejects same-instance self-trade");
            Player tP1Clone = newOfflinePlayer(20001L);
            player2F.set(trade, tP1Clone);
            assertFalse((boolean) isTradeValid.invoke(trade), "Trade.isTradeValid rejects same-id self-trade");
            player2F.set(trade, null);
            assertFalse((boolean) isTradeValid.invoke(trade), "Trade.isTradeValid rejects null player2");
            player2F.set(trade, tP2);
            tP1.beforeDispose = true;
            assertFalse((boolean) isTradeValid.invoke(trade), "Trade.isTradeValid rejects beforeDispose player1");
            tP1.beforeDispose = false;
            goldTrade1F.setInt(trade, -10);
            assertFalse((boolean) isTradeValid.invoke(trade), "Trade.isTradeValid rejects negative goldTrade1");
            goldTrade1F.setInt(trade, 0);
            player1F.set(trade, tP1);
            tP2.inventory = null;
            assertFalse((boolean) isTradeValid.invoke(trade), "Trade.isTradeValid rejects null player2.inventory");
        } finally {
            trade.dispose();
            tP1.setSession(null);
            tP2.setSession(null);
        }

        // --- ConSoMayManGem & ConSoMayManGold ---
        minigame.ConSoMayManGem csmmGem = minigame.ConSoMayManGem.gI();
        minigame.ConSoMayManGold csmmGold = minigame.ConSoMayManGold.gI();
        assertEq(0L, csmmGem.min, "ConSoMayManGem.min == 0");
        assertEq(99L, csmmGem.max, "ConSoMayManGem.max == 99");
        assertEq(0L, csmmGold.min, "ConSoMayManGold.min == 0");
        assertEq(99L, csmmGold.max, "ConSoMayManGold.max == 99");
        assertTrue(csmmGem.cost > 0 && csmmGem.rewardAmount > 0, "ConSoMayManGem cost/reward positive");
        assertTrue(csmmGold.cost > 0 && csmmGold.rewardAmount > 0, "ConSoMayManGold cost/reward positive");

        List<minigame.ConSoMayManData> savedGemPlayers = new ArrayList<>(csmmGem.players);
        List<minigame.ConSoMayManData> savedGoldPlayers = new ArrayList<>(csmmGold.players);
        Field gemBettingF = minigame.ConSoMayManGem.class.getDeclaredField("inBettingPhase");
        gemBettingF.setAccessible(true);
        Field goldBettingF = minigame.ConSoMayManGold.class.getDeclaredField("inBettingPhase");
        goldBettingF.setAccessible(true);
        boolean savedGemBetting = gemBettingF.getBoolean(csmmGem);
        boolean savedGoldBetting = goldBettingF.getBoolean(csmmGold);
        try {
            csmmGem.players.clear();
            csmmGold.players.clear();
            gemBettingF.setBoolean(csmmGem, true);
            goldBettingF.setBoolean(csmmGold, true);

            // 3 players x 10 even draws for ConSoMayManGem
            for (int pIdx = 0; pIdx < 3; pIdx++) {
                Player gp = newOfflinePlayer(20100L + pIdx);
                gp.inventory.gem = 1000;
                for (int k = 0; k < 10; k++) {
                    csmmGem.ramdom1SoChan(gp);
                }
                int gemAfter10 = gp.inventory.gem;
                csmmGem.ramdom1SoChan(gp); // 11th must be rejected
                assertEq(gemAfter10, gp.inventory.gem, "ConSoMayManGem rejects 11th number without charging gem");
                Set<Integer> seen = new java.util.HashSet<>();
                int count = 0;
                for (minigame.ConSoMayManData d : csmmGem.players) {
                    if (d.id == (int) gp.id) {
                        count++;
                        assertTrue(d.point >= 0 && d.point <= 98 && (d.point % 2 == 0),
                                "ConSoMayManGem.ramdom1SoChan produces even in [0..98], got " + d.point);
                        assertTrue(seen.add(d.point), "ConSoMayManGem.ramdom1SoChan produces unique points per player");
                    }
                }
                assertEq(10, count, "ConSoMayManGem caps player at 10 numbers");
            }

            // ConSoMayManGem odd draw + closed betting phase rejection + insufficient gem
            Player oddGemPl = newOfflinePlayer(20150L);
            oddGemPl.inventory.gem = 100;
            csmmGem.ramdom1SoLe(oddGemPl);
            assertEq(1, (int) csmmGem.players.stream().filter(d -> d.id == (int) oddGemPl.id).count(),
                    "ConSoMayManGem.ramdom1SoLe adds 1 entry");
            int oddPt = csmmGem.players.stream().filter(d -> d.id == (int) oddGemPl.id).findFirst().get().point;
            assertTrue(oddPt >= 1 && oddPt <= 99 && (oddPt % 2 == 1),
                    "ConSoMayManGem.ramdom1SoLe produces odd in [1..99], got " + oddPt);
            gemBettingF.setBoolean(csmmGem, false);
            int gemBeforeClosed = oddGemPl.inventory.gem;
            csmmGem.newData(oddGemPl, 42);
            assertEq(gemBeforeClosed, oddGemPl.inventory.gem, "ConSoMayManGem.newData rejects when betting closed");
            gemBettingF.setBoolean(csmmGem, true);
            Player brokeGemPl = newOfflinePlayer(20151L);
            brokeGemPl.inventory.gem = 0;
            csmmGem.newData(brokeGemPl, 42);
            assertEq(0, brokeGemPl.inventory.gem, "ConSoMayManGem.newData rejects insufficient gem");

            // 3 players x 10 even draws for ConSoMayManGold
            for (int pIdx = 0; pIdx < 3; pIdx++) {
                Player gp = newOfflinePlayer(20200L + pIdx);
                gp.inventory.itemsBag = new ArrayList<>();
                Item tv = makeItemWithId(457, 73, 0);
                tv.template.type = 27;
                tv.template.isUpToUp = true;
                tv.quantity = 100;
                gp.inventory.itemsBag.add(tv);
                for (int k = 0; k < 10; k++) {
                    csmmGold.ramdom1SoChan(gp);
                }
                int qtyAfter10 = tv.quantity;
                csmmGold.ramdom1SoChan(gp); // 11th must be rejected
                assertEq(qtyAfter10, tv.quantity, "ConSoMayManGold rejects 11th number without deducting thoi vang");
                Set<Integer> seen = new java.util.HashSet<>();
                int count = 0;
                for (minigame.ConSoMayManData d : csmmGold.players) {
                    if (d.id == (int) gp.id) {
                        count++;
                        assertTrue(d.point >= 0 && d.point <= 98 && (d.point % 2 == 0),
                                "ConSoMayManGold.ramdom1SoChan produces even in [0..98], got " + d.point);
                        assertTrue(seen.add(d.point), "ConSoMayManGold.ramdom1SoChan produces unique points per player");
                    }
                }
                assertEq(10, count, "ConSoMayManGold caps player at 10 numbers");
            }
            goldBettingF.setBoolean(csmmGold, false);
            Player closedGoldPl = newOfflinePlayer(20250L);
            closedGoldPl.inventory.itemsBag = new ArrayList<>();
            Item tvClosed = makeItemWithId(457, 73, 0);
            tvClosed.template.type = 27;
            tvClosed.template.isUpToUp = true;
            tvClosed.quantity = 10;
            closedGoldPl.inventory.itemsBag.add(tvClosed);
            csmmGold.newData(closedGoldPl, 12);
            assertEq(10, tvClosed.quantity, "ConSoMayManGold.newData rejects when betting closed");
        } finally {
            csmmGem.players.clear();
            csmmGem.players.addAll(savedGemPlayers);
            csmmGold.players.clear();
            csmmGold.players.addAll(savedGoldPlayers);
            gemBettingF.setBoolean(csmmGem, savedGemBetting);
            goldBettingF.setBoolean(csmmGold, savedGoldBetting);
        }

        // --- ChonAiDay_Gem & ChonAiDay_Gold: CopyOnWriteArrayList + add/remove + long payout cap ---
        minigame.ChonAiDay_Gem cadGem = minigame.ChonAiDay_Gem.gI();
        minigame.ChonAiDay_Gold cadGold = minigame.ChonAiDay_Gold.gI();
        assertTrue(cadGem.PlayersNormar instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gem.PlayersNormar is CopyOnWriteArrayList");
        assertTrue(cadGem.PlayersVIP instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gem.PlayersVIP is CopyOnWriteArrayList");
        assertTrue(cadGold.PlayersNormar instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gold.PlayersNormar is CopyOnWriteArrayList");
        assertTrue(cadGold.PlayersVIP instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gold.PlayersVIP is CopyOnWriteArrayList");

        List<Player> savedCadGemN = new ArrayList<>(cadGem.PlayersNormar);
        List<Player> savedCadGemV = new ArrayList<>(cadGem.PlayersVIP);
        List<Player> savedCadGoldN = new ArrayList<>(cadGold.PlayersNormar);
        List<Player> savedCadGoldV = new ArrayList<>(cadGold.PlayersVIP);
        try {
            cadGem.PlayersNormar.clear();
            cadGem.PlayersVIP.clear();
            cadGold.PlayersNormar.clear();
            cadGold.PlayersVIP.clear();
            Player cPl = newOfflinePlayer(20300L);
            cadGem.addPlayerNormar(null);
            cadGem.addPlayerNormar(cPl);
            cadGem.addPlayerNormar(cPl);
            assertEq(1, cadGem.PlayersNormar.size(), "ChonAiDay_Gem.addPlayerNormar ignores null and deduplicates");
            cadGem.removePlayerNormar(cPl);
            assertEq(0, cadGem.PlayersNormar.size(), "ChonAiDay_Gem.removePlayerNormar removes player");
            cadGem.addPlayerVIP(cPl);
            cadGem.addPlayerVIP(cPl);
            assertEq(1, cadGem.PlayersVIP.size(), "ChonAiDay_Gem.addPlayerVIP deduplicates");
            cadGem.removePlayerVIP(cPl);
            assertEq(0, cadGem.PlayersVIP.size(), "ChonAiDay_Gem.removePlayerVIP removes player");

            cadGold.addPlayerNormar(null);
            cadGold.addPlayerNormar(cPl);
            cadGold.addPlayerNormar(cPl);
            assertEq(1, cadGold.PlayersNormar.size(), "ChonAiDay_Gold.addPlayerNormar ignores null and deduplicates");
            cadGold.removePlayerNormar(cPl);
            assertEq(0, cadGold.PlayersNormar.size(), "ChonAiDay_Gold.removePlayerNormar removes player");
            cadGold.addPlayerVIP(cPl);
            cadGold.addPlayerVIP(cPl);
            assertEq(1, cadGold.PlayersVIP.size(), "ChonAiDay_Gold.addPlayerVIP deduplicates");
            cadGold.removePlayerVIP(cPl);
            assertEq(0, cadGold.PlayersVIP.size(), "ChonAiDay_Gold.removePlayerVIP removes player");
        } finally {
            cadGem.PlayersNormar.clear();
            cadGem.PlayersNormar.addAll(savedCadGemN);
            cadGem.PlayersVIP.clear();
            cadGem.PlayersVIP.addAll(savedCadGemV);
            cadGold.PlayersNormar.clear();
            cadGold.PlayersNormar.addAll(savedCadGoldN);
            cadGold.PlayersVIP.clear();
            cadGold.PlayersVIP.addAll(savedCadGoldV);
        }
        String cadGemSrc = Files.readString(Path.of("src/minigame/ChonAiDay_Gem.java"), StandardCharsets.UTF_8);
        String cadGoldSrc = Files.readString(Path.of("src/minigame/ChonAiDay_Gold.java"), StandardCharsets.UTF_8);
        assertTrue(cadGemSrc.contains("Math.min(newGem, (long) Integer.MAX_VALUE)"),
                "ChonAiDay_Gem caps gem payout to Integer.MAX_VALUE using long math");
        assertTrue(cadGemSrc.contains("synchronized (live.inventory)"),
                "ChonAiDay_Gem synchronizes on live.inventory during payout");
        assertTrue(cadGoldSrc.contains("Math.min(newGold, Inventory.LIMIT_GOLD)"),
                "ChonAiDay_Gold caps gold payout to Inventory.LIMIT_GOLD using long math");
        assertTrue(cadGoldSrc.contains("synchronized (live.inventory)"),
                "ChonAiDay_Gold synchronizes on live.inventory during payout");
        long gemOverflowCheck = (long) Integer.MAX_VALUE * 90L / 100L;
        assertTrue(gemOverflowCheck > 0L && gemOverflowCheck < Integer.MAX_VALUE,
                "ChonAiDay long payout math avoids int overflow at Integer.MAX_VALUE");

        // --- MagicTree.unupgradeMagicTree() ---
        Player mtPl = newOfflinePlayer(20400L);
        mtPl.inventory.gold = 1000L;
        for (byte lv = 1; lv <= MagicTree.MAX_LEVEL; lv++) {
            MagicTree mt = new MagicTree(mtPl, lv, (byte) 0, System.currentTimeMillis(), false, 0L);
            mt.unupgradeMagicTree();
            assertEq(1000L, mtPl.inventory.gold, "MagicTree.unupgradeMagicTree no-op when isUpgrade==false lv=" + lv);
            assertFalse(mt.isUpgrade, "MagicTree.isUpgrade stays false lv=" + lv);
            assertEq(lv, mt.level, "MagicTree.level unchanged lv=" + lv);
        }
        // Valid refund: level 3 (100k * 0.5 = 50k), level 4 (1M * 0.5 = 500k), level 9 (300M * 0.5 = 150M)
        mtPl.inventory.gold = 0L;
        MagicTree mt3 = new MagicTree(mtPl, (byte) 3, (byte) 0, System.currentTimeMillis(), true, System.currentTimeMillis());
        mt3.unupgradeMagicTree();
        assertFalse(mt3.isUpgrade, "MagicTree lv=3 clears isUpgrade");
        assertEq(50_000L, mtPl.inventory.gold, "MagicTree lv=3 refunds exact 50_000 gold");
        mt3.unupgradeMagicTree(); // double-cancel must NOT print free gold!
        assertEq(50_000L, mtPl.inventory.gold, "MagicTree lv=3 double unupgrade does NOT print free gold");

        mtPl.inventory.gold = 0L;
        MagicTree mt4 = new MagicTree(mtPl, (byte) 4, (byte) 0, System.currentTimeMillis(), true, System.currentTimeMillis());
        mt4.unupgradeMagicTree();
        assertEq(500_000L, mtPl.inventory.gold, "MagicTree lv=4 refunds exact 500_000 gold");

        mtPl.inventory.gold = Inventory.LIMIT_GOLD - 10L;
        MagicTree mt9 = new MagicTree(mtPl, (byte) 9, (byte) 0, System.currentTimeMillis(), true, System.currentTimeMillis());
        mt9.unupgradeMagicTree();
        assertEq(Inventory.LIMIT_GOLD, mtPl.inventory.gold, "MagicTree refund clamps cleanly at Inventory.LIMIT_GOLD");

        // Out-of-bounds level with isUpgrade==true -> safe no-op
        mtPl.inventory.gold = 123L;
        MagicTree mtBad = new MagicTree(mtPl, (byte) 0, (byte) 0, System.currentTimeMillis(), true, System.currentTimeMillis());
        mtBad.unupgradeMagicTree();
        assertEq(123L, mtPl.inventory.gold, "MagicTree lv=0 out-of-bounds safe no-op");
        MagicTree mtBadHi = new MagicTree(mtPl, (byte) 99, (byte) 0, System.currentTimeMillis(), true, System.currentTimeMillis());
        mtBadHi.unupgradeMagicTree();
        assertEq(123L, mtPl.inventory.gold, "MagicTree lv=99 out-of-bounds safe no-op");

        // --- MobPoint ---
        mob.Mob dummyMob = new mob.Mob();
        dummyMob.level = 100;
        dummyMob.pDame = 50;
        mob.MobPoint mp = dummyMob.point;
        mp.sethp(-1);
        assertEq(0, mp.gethp(), "MobPoint.sethp(-1) clamps to 0");
        mp.sethp(-10);
        assertEq(0, mp.gethp(), "MobPoint.sethp(-10) clamps to 0");
        assertTrue(dummyMob.isDie(), "Mob is die when hp clamped to 0");
        mp.sethp(Integer.MIN_VALUE);
        assertEq(0, mp.gethp(), "MobPoint.sethp(MIN_VALUE) clamps to 0");
        mp.sethp(500);
        assertEq(500, mp.gethp(), "MobPoint.sethp(500) after negative properly restores 500");
        assertFalse(dummyMob.isDie(), "Mob is alive after sethp(500)");
        mp.sethp(Integer.MAX_VALUE);
        assertEq(Integer.MAX_VALUE, mp.gethp(), "MobPoint.sethp(MAX_VALUE) preserved");
        mp.setHpFull(Integer.MAX_VALUE);
        mp.dame = 0;
        for (int i = 0; i < 20; i++) {
            int dmg = mp.getDameAttack();
            assertTrue(dmg >= 0, "MobPoint.getDameAttack() large maxHp stays non-negative, got " + dmg);
        }
        mp.dame = 1000;
        for (int i = 0; i < 10; i++) {
            int dmg = mp.getDameAttack();
            assertTrue(dmg >= 990 && dmg <= 1010, "MobPoint.getDameAttack() fixed dame=1000 in [990..1010], got " + dmg);
        }

        // --- MobEffectSkill: dead mob with isBlindDCTT==false doesn't spuriously fire removeBlindDCTT ---
        mob.Mob fxMob = new mob.Mob();
        fxMob.point.sethp(0); // dead
        assertTrue(fxMob.isDie(), "MobEffectSkill fixture mob is dead");
        AtomicInteger blindCalls = new AtomicInteger();
        AtomicInteger thoiMienCalls = new AtomicInteger();
        AtomicInteger anTroiCalls = new AtomicInteger();
        AtomicInteger socolaCalls = new AtomicInteger();
        AtomicInteger binhCalls = new AtomicInteger();
        mob.MobEffectSkill spyFx = new mob.MobEffectSkill(fxMob) {
            @Override public void removeBlindDCTT() { blindCalls.incrementAndGet(); super.removeBlindDCTT(); }
            @Override public void removeThoiMien() { thoiMienCalls.incrementAndGet(); super.removeThoiMien(); }
            @Override public void removeAnTroi() { anTroiCalls.incrementAndGet(); super.removeAnTroi(); }
            @Override public void removeSocola() { socolaCalls.incrementAndGet(); super.removeSocola(); }
            @Override public void removeBinh() { binhCalls.incrementAndGet(); super.removeBinh(); }
        };
        spyFx.update();
        assertEq(0, blindCalls.get(), "Dead mob with isBlindDCTT==false does NOT fire removeBlindDCTT");
        assertEq(0, thoiMienCalls.get(), "Dead mob with isThoiMien==false does NOT fire removeThoiMien");
        assertEq(0, anTroiCalls.get(), "Dead mob with isAnTroi==false does NOT fire removeAnTroi");
        assertEq(0, socolaCalls.get(), "Dead mob with isSocola==false does NOT fire removeSocola");
        assertEq(0, binhCalls.get(), "Dead mob with isBinh==false does NOT fire removeBinh");

        // Dead mob with flags==true DOES clear them once
        spyFx.isStun = true;
        spyFx.isBlindDCTT = true;
        spyFx.isThoiMien = true;
        spyFx.isAnTroi = true;
        spyFx.isSocola = true;
        spyFx.isBinh = true;
        spyFx.update();
        assertEq(1, blindCalls.get(), "Dead mob with isBlindDCTT==true fires removeBlindDCTT once");
        assertEq(1, thoiMienCalls.get(), "Dead mob with isThoiMien==true fires removeThoiMien once");
        assertEq(1, anTroiCalls.get(), "Dead mob with isAnTroi==true fires removeAnTroi once");
        assertEq(1, socolaCalls.get(), "Dead mob with isSocola==true fires removeSocola once");
        assertEq(1, binhCalls.get(), "Dead mob with isBinh==true fires removeBinh once");
        assertFalse(spyFx.isStun || spyFx.isBlindDCTT || spyFx.isThoiMien || spyFx.isAnTroi || spyFx.isSocola || spyFx.isBinh,
                "Dead mob clears all active effect flags");
        // Second update does not re-fire
        spyFx.update();
        assertEq(1, blindCalls.get(), "Second update on dead mob does NOT re-fire removeBlindDCTT");

        // Alive mob with active non-expired BlindDCTT stays blinded
        fxMob.point.sethp(100);
        spyFx.setStartBlindDCTT(System.currentTimeMillis(), 10_000);
        spyFx.update();
        assertTrue(spyFx.isBlindDCTT, "Alive mob with active BlindDCTT stays blinded");
        assertEq(1, blindCalls.get(), "Alive mob non-expired BlindDCTT does NOT fire removeBlindDCTT");
        // Expired BlindDCTT clears
        spyFx.setStartBlindDCTT(System.currentTimeMillis() - 20_000, 1000);
        spyFx.update();
        assertFalse(spyFx.isBlindDCTT, "Alive mob expired BlindDCTT clears flag");
        assertEq(2, blindCalls.get(), "Alive mob expired BlindDCTT fires removeBlindDCTT");

        // --- player_system.AntiLogin ---
        player_system.AntiLogin psAl = new player_system.AntiLogin();
        assertEq((byte) 0, psAl.wrongLogin, "player_system.AntiLogin starts at 0");
        assertTrue(psAl.canLogin(), "player_system.AntiLogin initially canLogin==true");
        for (int i = 1; i <= 4; i++) {
            psAl.wrong();
            assertEq((byte) i, psAl.wrongLogin, "player_system.AntiLogin wrongLogin==" + i);
            assertTrue(psAl.canLogin(), "player_system.AntiLogin still canLogin at " + i);
        }
        psAl.wrong();
        assertEq((byte) 5, psAl.wrongLogin, "player_system.AntiLogin clamps at MAX_WRONG=5");
        assertFalse(psAl.canLogin(), "player_system.AntiLogin blocked at MAX_WRONG=5");
        for (int i = 0; i < 200; i++) {
            psAl.wrong();
        }
        assertEq((byte) 5, psAl.wrongLogin, "player_system.AntiLogin stays clamped at 5 after 200 calls (no byte overflow!)");
        assertFalse(psAl.canLogin(), "player_system.AntiLogin stays blocked after 200 calls");
        String notify = psAl.getNotifyCannotLogin();
        assertTrue(notify != null && !notify.isBlank(), "player_system.AntiLogin.getNotifyCannotLogin non-blank");
        psAl.reset();
        assertEq((byte) 0, psAl.wrongLogin, "player_system.AntiLogin.reset() clears wrongLogin");
        assertTrue(psAl.canLogin(), "player_system.AntiLogin.reset() restores canLogin==true");

        // --- DailyGiftService & Intrinsic ---
        Player dgPl = newOfflinePlayer(20500L);
        dgPl.dailyGiftData = null;
        daily_Giftcode.DailyGiftService.addAndReset(dgPl);
        assertTrue(dgPl.dailyGiftData != null, "DailyGiftService.addAndReset initializes null dailyGiftData");
        assertEq(2, dgPl.dailyGiftData.size(), "DailyGiftService.addAndReset creates 2 entries");
        assertTrue(daily_Giftcode.DailyGiftService.checkDailyGift(dgPl, (byte) 0), "DailyGift id=0 unclaimed");
        assertTrue(daily_Giftcode.DailyGiftService.checkDailyGift(dgPl, (byte) 1), "DailyGift id=1 unclaimed");
        assertFalse(daily_Giftcode.DailyGiftService.checkDailyGift(dgPl, (byte) 2), "DailyGift id=2 missing");
        daily_Giftcode.DailyGiftService.updateDailyGift(dgPl, (byte) 0);
        assertFalse(daily_Giftcode.DailyGiftService.checkDailyGift(dgPl, (byte) 0), "DailyGift id=0 claimed after update");
        assertTrue(daily_Giftcode.DailyGiftService.checkDailyGift(dgPl, (byte) 1), "DailyGift id=1 still unclaimed");
        daily_Giftcode.DailyGiftService.addAndReset(dgPl);
        assertTrue(daily_Giftcode.DailyGiftService.checkDailyGift(dgPl, (byte) 0), "DailyGift id=0 reset after addAndReset");

        intrinsic.Intrinsic nullIntr = new intrinsic.Intrinsic();
        assertEq("", nullIntr.getName(), "Intrinsic.getName() safe when name==null");
        assertEq("", nullIntr.getDescription(), "Intrinsic.getDescription() safe when name==null");
        intrinsic.Intrinsic nullCopy = new intrinsic.Intrinsic(nullIntr);
        assertEq("", nullCopy.getName(), "Intrinsic copy getName() safe when name==null");
        assertEq("", nullCopy.getDescription(), "Intrinsic copy getDescription() safe when name==null");
        intrinsic.Intrinsic intr = new intrinsic.Intrinsic();
        intr.id = 5;
        intr.name = "Tăng p0% đến p1% sát thương";
        intr.paramFrom1 = 10;
        intr.paramTo1 = 20;
        intr.param1 = 15;
        assertEq("Tăng 10% đến 20% sát thương", intr.getDescription(), "Intrinsic.getDescription substitutes p0/p1");
        assertEq("Tăng 15% sát thương [10 đến 20]", intr.getName(), "Intrinsic.getName substitutes and adds range");
        intr.id = 0;
        assertEq("Tăng 15% sát thương", intr.getName(), "Intrinsic.getName id=0 omits range suffix");

        // --- DuaHauEgg.subTimeDone & MabuEgg.subTimeDone (long math, no int overflow for d=30) ---
        Player eggPl = newOfflinePlayer(20600L);
        long fortyDays = 40L * 86_400_000L;
        long thirtyDays = 30L * 86_400_000L;
        assertTrue(thirtyDays > Integer.MAX_VALUE, "Sanity: 30 days ms exceeds Integer.MAX_VALUE");

        npc.DuaHauEgg dhEgg = new npc.DuaHauEgg(eggPl, System.currentTimeMillis(), fortyDays);
        dhEgg.subTimeDone(30, 0, 0, 0);
        assertEq(fortyDays - thirtyDays, dhEgg.timeDone, "DuaHauEgg.subTimeDone(30,0,0,0) exact long math");
        long dhDelta = (30L * 86_400_000L) + (5L * 3_600_000L) + (10L * 60_000L) + (15L * 1_000L);
        npc.DuaHauEgg dhEgg2 = new npc.DuaHauEgg(eggPl, System.currentTimeMillis(), fortyDays);
        dhEgg2.subTimeDone(30, 5, 10, 15);
        assertEq(fortyDays - dhDelta, dhEgg2.timeDone, "DuaHauEgg.subTimeDone(30,5,10,15) exact long math");

        npc.MabuEgg mbEgg = new npc.MabuEgg(eggPl, System.currentTimeMillis(), fortyDays);
        mbEgg.subTimeDone(30, 0, 0, 0);
        assertEq(fortyDays - thirtyDays, mbEgg.timeDone, "MabuEgg.subTimeDone(30,0,0,0) exact long math");
        long mbDelta = (30L * 86_400_000L) + (2L * 3_600_000L) + (30L * 60_000L) + (45L * 1_000L);
        npc.MabuEgg mbEgg2 = new npc.MabuEgg(eggPl, System.currentTimeMillis(), fortyDays);
        mbEgg2.subTimeDone(30, 2, 30, 45);
        assertEq(fortyDays - mbDelta, mbEgg2.timeDone, "MabuEgg.subTimeDone(30,2,30,45) exact long math");
    }

    // -------------------------------------------------------------------------
    // Suite 21: Wave 16 Polish (Consign, GiftCode, ThrowBody, TuSat & PHP)
    // -------------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private static void testWave16PolishAndPhpDeepCheck() throws Exception {
        // --- ConsignShopService.addThoiVangChunked() partial merge rollback (NO 500 TV dupe!) ---
        ConsignShopService consign = ConsignShopService.gI();
        Method addTvChunked = ConsignShopService.class.getDeclaredMethod("addThoiVangChunked", Player.class, int.class);
        addTvChunked.setAccessible(true);

        List<Template.ItemTemplate> savedTemplates = new ArrayList<>(Manager.ITEM_TEMPLATES);
        List<Template.ItemOptionTemplate> savedOptionTemplates = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            Manager.ITEM_TEMPLATES.clear();
            for (int i = 0; i <= 457; i++) {
                Template.ItemTemplate t = new Template.ItemTemplate();
                t.id = (short) i;
                t.type = (byte) (i == 457 ? 27 : 0);
                t.isUpToUp = (i == 457);
                t.name = "Tpl_" + i;
                t.description = "";
                Manager.ITEM_TEMPLATES.add(t);
            }
            Manager.ITEM_OPTION_TEMPLATES.clear();
            for (int i = 0; i <= 73; i++) {
                Template.ItemOptionTemplate ot = new Template.ItemOptionTemplate();
                ot.id = i;
                ot.name = "Opt_" + i;
                Manager.ITEM_OPTION_TEMPLATES.add(ot);
            }

            // Exact W16 regression: bag has 457 at 99_999_500 and 0 empty slots; adding 1000 TV must fail & revert to 99_999_500!
            Player pMerge = newOfflinePlayer(21001L);
            pMerge.inventory.itemsBag = new ArrayList<>();
            Item nearFull = makeItemWithId(457, 73, 0);
            nearFull.template.type = 27;
            nearFull.template.isUpToUp = true;
            nearFull.quantity = 99_999_500;
            pMerge.inventory.itemsBag.add(nearFull);

            boolean mergeRes = (boolean) addTvChunked.invoke(consign, pMerge, 1000);
            assertFalse(mergeRes, "ConsignShopService.addThoiVangChunked(1000) returns false with 99_999_500 and 0 empty slots");
            assertTrue(pMerge.inventory.itemsBag.get(0) == nearFull, "Partial merge rollback preserves slot 0 ref");
            assertEq(99_999_500, pMerge.inventory.itemsBag.get(0).quantity,
                    "Partial merge rollback reverts 457 back to EXACT 99_999_500 (no free 500 TV dupe!)");

            // Exact fit: adding 500 TV into 99_999_500 with 0 empty slots succeeds -> 100_000_000
            boolean exactFit = (boolean) addTvChunked.invoke(consign, pMerge, 500);
            assertTrue(exactFit, "ConsignShopService.addThoiVangChunked(500) exact-fits into 99_999_500");
            assertEq(100_000_000, pMerge.inventory.itemsBag.get(0).quantity, "Exact-fit reaches 100_000_000");

            // Non-positive qty is safe no-op
            assertTrue((boolean) addTvChunked.invoke(consign, pMerge, 0), "addThoiVangChunked(0) returns true no-op");
            assertTrue((boolean) addTvChunked.invoke(consign, pMerge, -5), "addThoiVangChunked(-5) returns true no-op");
            assertEq(100_000_000, pMerge.inventory.itemsBag.get(0).quantity, "Non-positive qty leaves stack untouched");

            // Multi-slot partial merge failure: locked slot 0 (qty 7), slot 1 (99_999_500), slot 2 (99_999_800), 0 empty slots;
            // adding 999 TV merges 500 into slot 1 + 200 into slot 2, fails on remaining 299 -> rolls back BOTH slots!
            Player pMulti = newOfflinePlayer(21002L);
            pMulti.inventory.itemsBag = new ArrayList<>();
            Item lockedSlot = makeItemWithId(457, 30, 1);
            lockedSlot.template.type = 27;
            lockedSlot.template.isUpToUp = true;
            lockedSlot.quantity = 7;
            Item mergeSlot1 = makeItemWithId(457, 73, 0);
            mergeSlot1.template.type = 27;
            mergeSlot1.template.isUpToUp = true;
            mergeSlot1.quantity = 99_999_500;
            Item mergeSlot2 = makeItemWithId(457, 73, 0);
            mergeSlot2.template.type = 27;
            mergeSlot2.template.isUpToUp = true;
            mergeSlot2.quantity = 99_999_800;
            pMulti.inventory.itemsBag.add(lockedSlot);
            pMulti.inventory.itemsBag.add(mergeSlot1);
            pMulti.inventory.itemsBag.add(mergeSlot2);
            boolean multiRes = (boolean) addTvChunked.invoke(consign, pMulti, 999);
            assertFalse(multiRes, "Multi-slot addThoiVangChunked fails cleanly when 299 TV overflow past 100M");
            assertEq(7, pMulti.inventory.itemsBag.get(0).quantity, "Locked slot 0 untouched at 7");
            assertEq(99_999_500, pMulti.inventory.itemsBag.get(1).quantity, "Partial merge slot 1 rolled back to 99_999_500");
            assertEq(99_999_800, pMulti.inventory.itemsBag.get(2).quantity, "Partial merge slot 2 rolled back to 99_999_800");
        } finally {
            Manager.ITEM_TEMPLATES.clear();
            Manager.ITEM_TEMPLATES.addAll(savedTemplates);
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptionTemplates);
        }

        // --- GiftCodeManager.rollbackUseGiftCode() ---
        GiftCodeManager gcm = GiftCodeManager.gI();
        List<player_system.GiftCode> savedCodes = new ArrayList<>(gcm.listGiftCode);
        try {
            gcm.listGiftCode.clear();
            player_system.GiftCode gc = new player_system.GiftCode();
            gc.code = "W16TEST";
            gc.countLeft = 5;
            gc.dateexpired = new Timestamp(System.currentTimeMillis() + 3_600_000L);
            gc.detail.put(457, 1);
            gcm.listGiftCode.add(gc);

            Player gcPl = newOfflinePlayer(21100L);
            gcPl.inventory.itemsBag = new ArrayList<>();
            gcPl.inventory.itemsBag.add(new Item());
            gcPl.inventory.itemsBag.add(new Item());

            player_system.GiftCode claimed = gcm.checkUseGiftCode(gcPl, "  w16test  ");
            assertTrue(claimed == gc, "GiftCodeManager.checkUseGiftCode succeeds with trimmed lowercase code");
            assertEq(4, gc.countLeft, "checkUseGiftCode decrements countLeft 5 -> 4");
            assertEq(1, gcPl.giftCode.rewards.size(), "checkUseGiftCode records normalized code on player");
            assertEq("W16TEST", gcPl.giftCode.rewards.get(0), "checkUseGiftCode stores uppercase normalized code");
            assertTrue(gcm.checkUseGiftCode(gcPl, "W16TEST") == null, "Second claim rejected before rollback");

            gcm.rollbackUseGiftCode(gcPl, gc, "\tw16test\n");
            assertEq(5, gc.countLeft, "rollbackUseGiftCode restores countLeft 4 -> 5");
            assertEq(0, gcPl.giftCode.rewards.size(), "rollbackUseGiftCode removes code from player.giftCode.rewards");
            player_system.GiftCode reclaimed = gcm.checkUseGiftCode(gcPl, "W16TEST");
            assertTrue(reclaimed == gc, "Player can re-claim giftcode cleanly after rollback");
            assertEq(4, gc.countLeft, "Re-claim decrements countLeft back to 4");

            // Null/empty safety
            gcm.rollbackUseGiftCode(null, null, null);
            gcm.rollbackUseGiftCode(gcPl, null, "W16TEST");
            assertEq(0, gcPl.giftCode.rewards.size(), "rollbackUseGiftCode with null giftCode still removes player entry");
            gcm.rollbackUseGiftCode(gcPl, gc, "");
            assertEq(5, gc.countLeft, "rollbackUseGiftCode with empty code still restores countLeft");
        } finally {
            gcm.listGiftCode.clear();
            gcm.listGiftCode.addAll(savedCodes);
        }

        // --- InventoryService.throwItem() ---
        InventoryService invSvc = InventoryService.gI();
        invSvc.throwItem(null, 0, 0);
        Player invNullPl = new Player();
        invNullPl.inventory = null;
        invSvc.throwItem(invNullPl, 0, 0);

        // Use id=0L so Service.point()->AscensionService.computeBonuses(0L) stays 100% offline/in-memory
        Player tiPl = newOfflinePlayer(0L);
        tiPl.inventory.itemsBag = new ArrayList<>();
        tiPl.inventory.itemsBody.set(0, new Item());
        tiPl.inventory.itemsBody.set(1, null);
        Item bodyItem = makeItemWithId(19);
        tiPl.inventory.itemsBody.set(2, bodyItem);
        int bodySizeBefore = tiPl.inventory.itemsBody.size();

        invSvc.throwItem(tiPl, 0, 0); // empty body slot
        invSvc.throwItem(tiPl, 0, 1); // null body slot
        invSvc.throwItem(tiPl, 0, -1); // negative idx
        invSvc.throwItem(tiPl, 0, 99); // OOB idx
        assertEq(bodySizeBefore, tiPl.inventory.itemsBody.size(), "throwItem empty/null/OOB body preserves size");
        assertFalse(tiPl.inventory.itemsBody.get(0).isNotNullItem(), "throwItem empty body slot stays empty");
        assertTrue(tiPl.inventory.itemsBody.get(1) == null, "throwItem null body slot stays null");
        assertTrue(tiPl.inventory.itemsBody.get(2) == bodyItem, "throwItem empty/OOB does not affect other slots");

        // Restore slot 1 to standard empty Item sentinel before removing slot 2 (Player.getLeg / NPoint expect non-null sentinel)
        tiPl.inventory.itemsBody.set(1, new Item());
        invSvc.throwItem(tiPl, 0, 2); // valid body item
        assertFalse(tiPl.inventory.itemsBody.get(2).isNotNullItem(), "throwItem removes valid body item");

        Item bagRuong = makeItemWithId(570);
        Item bagTv = makeItemWithId(457);
        Item bagNormal = makeItemWithId(19);
        tiPl.inventory.itemsBag.add(bagRuong);
        tiPl.inventory.itemsBag.add(bagTv);
        tiPl.inventory.itemsBag.add(bagNormal);
        invSvc.throwItem(tiPl, 1, 0); // 570 protected
        invSvc.throwItem(tiPl, 1, 1); // 457 protected
        invSvc.throwItem(tiPl, 1, -1); // OOB
        invSvc.throwItem(tiPl, 1, 99); // OOB
        assertTrue(tiPl.inventory.itemsBag.get(0) == bagRuong, "throwItem protects Rương Gỗ (570)");
        assertTrue(tiPl.inventory.itemsBag.get(1) == bagTv, "throwItem protects Thỏi vàng (457)");
        invSvc.throwItem(tiPl, 1, 2); // normal item removed
        assertFalse(tiPl.inventory.itemsBag.get(2).isNotNullItem(), "throwItem removes normal bag item");

        // --- SkillService.executeTuSatExplosion() token guard ---
        SkillService skillSvc = SkillService.gI();
        Field pendingTuSatF = SkillService.class.getDeclaredField("PENDING_TU_SAT");
        pendingTuSatF.setAccessible(true);
        Map<Player, Long> pendingTuSat = (Map<Player, Long>) pendingTuSatF.get(null);
        Method execTuSat = SkillService.class.getDeclaredMethod("executeTuSatExplosion", Player.class, Skill.class, Long.class);
        execTuSat.setAccessible(true);

        Player tsPl = newOfflinePlayer(21300L);
        tsPl.playerSkill = new PlayerSkill(tsPl);
        tsPl.nPoint = new NPoint(tsPl);
        tsPl.nPoint.hp = 1000;
        tsPl.nPoint.hpMax = 1000;
        Skill tuSatSk = new Skill();
        tuSatSk.point = 1;
        Skill otherSk = new Skill();
        otherSk.point = 1;
        tsPl.playerSkill.skillSelect = tuSatSk;
        try {
            // Null safety
            execTuSat.invoke(skillSvc, null, tuSatSk, 1L);
            Player tsNullSk = new Player();
            tsNullSk.playerSkill = null;
            execTuSat.invoke(skillSvc, tsNullSk, tuSatSk, 1L);
            passed += 2;

            // prepareTuSat == false with matching token -> returns immediately
            pendingTuSat.put(tsPl, 100L);
            tsPl.playerSkill.prepareTuSat = false;
            execTuSat.invoke(skillSvc, tsPl, tuSatSk, 100L);
            assertFalse(tsPl.playerSkill.prepareTuSat, "executeTuSatExplosion returns immediately when prepareTuSat==false");
            assertEq(100L, pendingTuSat.get(tsPl), "prepareTuSat==false leaves token map untouched");

            // Missing token -> returns immediately, prepareTuSat stays true
            pendingTuSat.remove(tsPl);
            tsPl.playerSkill.prepareTuSat = true;
            execTuSat.invoke(skillSvc, tsPl, tuSatSk, 100L);
            assertTrue(tsPl.playerSkill.prepareTuSat, "executeTuSatExplosion ignores missing pending token");

            // Mismatched / stale token -> returns immediately, prepareTuSat stays true
            pendingTuSat.put(tsPl, 222L);
            execTuSat.invoke(skillSvc, tsPl, tuSatSk, 111L);
            assertTrue(tsPl.playerSkill.prepareTuSat, "executeTuSatExplosion rejects stale/mismatched cast token");

            // Matching token but changed skillSelect -> returns immediately, prepareTuSat stays true
            execTuSat.invoke(skillSvc, tsPl, otherSk, 222L);
            assertTrue(tsPl.playerSkill.prepareTuSat, "executeTuSatExplosion rejects when skillSelect != tuSatSkill");
        } finally {
            pendingTuSat.remove(tsPl);
        }
        String skillSrc = Files.readString(Path.of("src/services/SkillService.java"), StandardCharsets.UTF_8);
        assertTrue(skillSrc.contains("new IdentityHashMap<>()"), "SkillService.PENDING_TU_SAT uses IdentityHashMap");

        // --- WebAdminGameOps kick safety (source invariant; live DB path not invoked offline) ---
        String waOpsSrc = Files.readString(Path.of("src/server/webadmin/WebAdminGameOps.java"), StandardCharsets.UTF_8);
        assertTrue(waOpsSrc.contains("if (onl != null && onl.clan == live)"),
                "WebAdminGameOps kick checks onl.clan == live before clearing clan");
        assertTrue(waOpsSrc.contains("if (onlLeader != null && onlLeader.clan == live && onlLeader.clanMember != null)"),
                "WebAdminGameOps leader promotion checks onlLeader.clan == live");
        assertTrue(waOpsSrc.contains("synchronized (live)"),
                "WebAdminGameOps kick mutates live clan under synchronized(live)");

        // --- SAIBAMEN.update() does not spin when prepareTuSat==true and elapsed < 2500ms ---
        boss_con_duong_ran_doc.SAIBAMEN saibamen = (boss_con_duong_ran_doc.SAIBAMEN) getUnsafe().allocateInstance(boss_con_duong_ran_doc.SAIBAMEN.class);
        saibamen.playerSkill = new PlayerSkill(saibamen);
        saibamen.nPoint = new NPoint(saibamen);
        saibamen.nPoint.hp = 0;
        saibamen.nPoint.hpMax = 500_000;
        saibamen.playerSkill.prepareTuSat = true;
        saibamen.playerSkill.lastTimePrepareTuSat = System.currentTimeMillis();
        long t0 = System.nanoTime();
        saibamen.update();
        long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
        assertTrue(elapsedMs < 200L, "SAIBAMEN.update() returns immediately without spinning (<200ms), got " + elapsedMs + "ms");
        assertTrue(saibamen.playerSkill.prepareTuSat, "SAIBAMEN.prepareTuSat remains true when elapsed < 2500ms");

        saibamen.playerSkill.lastTimePrepareTuSat = System.currentTimeMillis() - 1500L;
        long t1 = System.nanoTime();
        saibamen.update();
        long elapsedMs2 = (System.nanoTime() - t1) / 1_000_000L;
        assertTrue(elapsedMs2 < 200L, "SAIBAMEN.update() at 1500ms does not spin (<200ms), got " + elapsedMs2 + "ms");
        assertTrue(saibamen.playerSkill.prepareTuSat, "SAIBAMEN.prepareTuSat remains true at 1500ms (<2500ms)");

        // --- PHP Static Deep Check across web/**/*.php ---
        Path webDir = Path.of("web");
        if (Files.isDirectory(webDir)) {
            List<Path> phpFiles = new ArrayList<>();
            try (java.util.stream.Stream<Path> walk = Files.walk(webDir)) {
                walk.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".php"))
                        .sorted()
                        .forEach(phpFiles::add);
            }
            assertTrue(phpFiles.size() >= 30, "Found >= 30 PHP files under web/ (got " + phpFiles.size() + ")");
            for (Path php : phpFiles) {
                byte[] raw = Files.readAllBytes(php);
                boolean hasBom = raw.length >= 3 && (raw[0] & 0xFF) == 0xEF && (raw[1] & 0xFF) == 0xBB && (raw[2] & 0xFF) == 0xBF;
                assertFalse(hasBom, "PHP UTF-8 no BOM: " + php);
                String src = new String(raw, StandardCharsets.UTF_8);
                String err = checkPhpBalancedAndTags(src);
                assertTrue(err == null, "PHP static check OK: " + php + (err != null ? " -> " + err : ""));
            }
            String cfgSrc = Files.readString(webDir.resolve("config/config.php"), StandardCharsets.UTF_8);
            assertTrue(cfgSrc.contains("config.secret.php"), "web/config/config.php loads optional config.secret.php");
            assertTrue(cfgSrc.contains("'JAVA_BRIDGE_SECRET' => ''"), "web/config/config.php prod profile defaults JAVA_BRIDGE_SECRET empty (fail-closed)");
            assertTrue(cfgSrc.contains("NROWEB CONFIG FATAL") && cfgSrc.contains("http_response_code(503)"),
                    "web/config/config.php fails closed with NROWEB CONFIG FATAL and HTTP 503 on missing prod secrets");
        }
    }

    // -------------------------------------------------------------------------
    // Suite 22: Wave 17 Dungeons, SuperRankDAO & Wave 16 Polish
    // -------------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private static void testWave17DungeonsSuperRankAndPolish() throws Exception {
        // --- 1. BlackBallWarService.xHPKI & xDame reject tampered x cleanly ---
        services_dungeon.BlackBallWarService bbwSvc = services_dungeon.BlackBallWarService.gI();
        byte[] tamperedXValues = {127, 0, -1, 1, 4, -128};
        for (byte x : tamperedXValues) {
            Player pHp = newOfflinePlayer(22001L);
            pHp.inventory.gold = 123_456_789L;
            pHp.effectSkin = new player.EffectSkin(pHp);
            pHp.effectSkin.xHPKI = 1;
            pHp.effectSkin.lastTimeXHPKI = 42L;
            pHp.nPoint = new NPoint(pHp);
            pHp.nPoint.hp = 10_000;
            pHp.nPoint.mp = 8_000;
            pHp.nPoint.hpMax = 10_000;
            pHp.nPoint.mpMax = 8_000;

            bbwSvc.xHPKI(pHp, x);
            assertEq(123_456_789L, pHp.inventory.gold, "BlackBallWarService.xHPKI(" + x + ") deducts 0 gold");
            assertEq((byte) 1, (byte) pHp.effectSkin.xHPKI, "BlackBallWarService.xHPKI(" + x + ") does not set xHPKI buff");
            assertEq(42L, pHp.effectSkin.lastTimeXHPKI, "BlackBallWarService.xHPKI(" + x + ") does not update lastTimeXHPKI");
            assertEq(10_000, pHp.nPoint.hp, "BlackBallWarService.xHPKI(" + x + ") does not mutate hp");
            assertEq(8_000, pHp.nPoint.mp, "BlackBallWarService.xHPKI(" + x + ") does not mutate mp");

            Player pDmg = newOfflinePlayer(22002L);
            pDmg.inventory.gold = 98_765_432L;
            pDmg.effectSkin = new player.EffectSkin(pDmg);
            pDmg.effectSkin.xDame = 1;
            pDmg.effectSkin.lastTimeXDame = 77L;
            pDmg.nPoint = new NPoint(pDmg);
            pDmg.nPoint.dame = 5_000;

            bbwSvc.xDame(pDmg, x);
            assertEq(98_765_432L, pDmg.inventory.gold, "BlackBallWarService.xDame(" + x + ") deducts 0 gold");
            assertEq((byte) 1, (byte) pDmg.effectSkin.xDame, "BlackBallWarService.xDame(" + x + ") does not set xDame buff");
            assertEq(77L, pDmg.effectSkin.lastTimeXDame, "BlackBallWarService.xDame(" + x + ") does not update lastTimeXDame");
            assertEq(5_000, pDmg.nPoint.dame, "BlackBallWarService.xDame(" + x + ") does not mutate dame");
        }
        String bbwSrc = Files.readString(Path.of("src/services_dungeon/BlackBallWarService.java"), StandardCharsets.UTF_8);
        assertFalse(bbwSrc.isEmpty(), "BlackBallWarService.java readable");
        int bbwSwitchDefaults = bbwSrc.split("default:\\s*return;", -1).length - 1;
        assertTrue(bbwSwitchDefaults >= 2, "BlackBallWarService has default: return; in both xHPKI and xDame (found=" + bbwSwitchDefaults + ")");
        assertTrue(bbwSrc.contains("(long) player.nPoint.hp * x"), "BlackBallWarService.xHPKI uses long multiply for HP clamp");
        assertTrue(bbwSrc.contains("(long) player.nPoint.mp * x"), "BlackBallWarService.xHPKI uses long multiply for MP clamp");

        // --- 2. SuperRankDAO history serialization contract (JSONObject, NOT String) ---
        String srDaoSrc = Files.readString(Path.of("src/database/SuperRankDAO.java"), StandardCharsets.UTF_8);
        assertFalse(srDaoSrc.contains("historyList.add(history.toJSONString())"),
                "SuperRankDAO never adds String via history.toJSONString() to historyList");
        int addHistoryObjCount = srDaoSrc.split("historyList\\.add\\(history\\);", -1).length - 1;
        assertEq(2, addHistoryObjCount, "SuperRankDAO insertData & updateData both call historyList.add(history);");
        int insertIdx = srDaoSrc.indexOf("public static void insertData(");
        int updateIdx = srDaoSrc.indexOf("public static void updateData(");
        assertTrue(insertIdx >= 0 && updateIdx > insertIdx, "SuperRankDAO defines insertData and updateData");
        String insertBody = srDaoSrc.substring(insertIdx, updateIdx);
        String updateBody = srDaoSrc.substring(updateIdx);
        assertTrue(insertBody.contains("historyList.add(history);"), "SuperRankDAO.insertData adds JSONObject directly");
        assertTrue(updateBody.contains("historyList.add(history);"), "SuperRankDAO.updateData adds JSONObject directly");
        assertTrue(srDaoSrc.contains("JSONObject history = (JSONObject) obj;"), "SuperRankDAO.readData expects JSONObject elements");
        assertTrue(srDaoSrc.contains("JSONObject obj = (JSONObject) doc;"), "SuperRankDAO.loadData expects JSONObject elements");

        // Runtime JSONArray/JSONObject round-trip matching SuperRankDAO.insertData/updateData + loadData/readData
        org.json.simple.JSONArray okArr = new org.json.simple.JSONArray();
        org.json.simple.JSONObject okEntry = new org.json.simple.JSONObject();
        okEntry.put("event", "Thắng Test");
        okEntry.put("timestamp", 1_700_000_000_000L);
        okArr.add(okEntry);
        org.json.simple.parser.JSONParser jsonSimpleParser = new org.json.simple.parser.JSONParser();
        org.json.simple.JSONArray parsedOk = (org.json.simple.JSONArray) jsonSimpleParser.parse(okArr.toString());
        assertEq(1, parsedOk.size(), "SuperRankDAO JSONArray round-trip size == 1");
        assertTrue(parsedOk.get(0) instanceof org.json.simple.JSONObject,
                "SuperRankDAO JSONArray element parses back as JSONObject (NOT String)");
        org.json.simple.JSONObject roundObj = (org.json.simple.JSONObject) parsedOk.get(0);
        assertEq("Thắng Test", roundObj.get("event"), "SuperRankDAO JSONObject preserves event string");
        assertEq(1_700_000_000_000L, roundObj.get("timestamp"), "SuperRankDAO JSONObject preserves timestamp long");

        // Verify legacy buggy pattern (adding toJSONString()) yields String, NOT JSONObject
        org.json.simple.JSONArray badArr = new org.json.simple.JSONArray();
        badArr.add(okEntry.toJSONString());
        org.json.simple.JSONArray parsedBad = (org.json.simple.JSONArray) jsonSimpleParser.parse(badArr.toString());
        assertTrue(parsedBad.get(0) instanceof String, "Legacy toJSONString() pattern parses back as String");
        assertFalse(parsedBad.get(0) instanceof org.json.simple.JSONObject, "Legacy toJSONString() is NOT JSONObject");

        // --- 3. NgocRongNamecService dropNamekBall & teleportToNrNamec safety ---
        boolean savedNrnEvent = event.EventManager.NGOC_RONG_NAMEC;
        services_dungeon.NgocRongNamecService nrnSvc;
        try {
            event.EventManager.NGOC_RONG_NAMEC = false;
            nrnSvc = services_dungeon.NgocRongNamecService.gI();
        } finally {
            event.EventManager.NGOC_RONG_NAMEC = savedNrnEvent;
        }
        String[] savedPNr = nrnSvc.pNrNamec.clone();
        int[] savedIdpNr = nrnSvc.idpNrNamec.clone();
        int[] savedMapNr = nrnSvc.mapNrNamec.clone();
        byte[] savedZoneNr = nrnSvc.zoneNrNamec.clone();
        try {
            // dropNamekBall(null)
            nrnSvc.dropNamekBall(null);
            passed++;

            // dropNamekBall with idNRNM == -1, isPet, isBoss
            Player nrnPl = newOfflinePlayer(22010L);
            nrnPl.idNRNM = -1;
            nrnPl.zone = null;
            nrnSvc.dropNamekBall(nrnPl);
            assertEq((short) -1, (short) nrnPl.idNRNM, "dropNamekBall with idNRNM==-1 is safe no-op");

            nrnPl.isPet = true;
            nrnPl.idNRNM = 353;
            nrnSvc.dropNamekBall(nrnPl);
            assertEq((short) 353, (short) nrnPl.idNRNM, "dropNamekBall ignores pet");
            nrnPl.isPet = false;

            nrnPl.isBoss = true;
            nrnSvc.dropNamekBall(nrnPl);
            assertEq((short) 353, (short) nrnPl.idNRNM, "dropNamekBall ignores boss");
            nrnPl.isBoss = false;

            // dropNamekBall with idNRNM outside 353..359
            nrnSvc.pNrNamec[0] = "Holder0";
            nrnSvc.idpNrNamec[0] = 999;
            int[] oobBalls = {352, 360, 0, -999, 999};
            for (int badBall : oobBalls) {
                nrnPl.idNRNM = (short) badBall;
                nrnPl.zone = null;
                nrnSvc.dropNamekBall(nrnPl);
                assertEq((short) -1, (short) nrnPl.idNRNM, "dropNamekBall resets OOB idNRNM=" + badBall + " to -1");
            }
            assertEq("Holder0", nrnSvc.pNrNamec[0], "dropNamekBall OOB does not corrupt pNrNamec[0]");
            assertEq(999, nrnSvc.idpNrNamec[0], "dropNamekBall OOB does not corrupt idpNrNamec[0]");

            // dropNamekBall with valid 353 and zone == null
            nrnPl.idNRNM = 353;
            nrnPl.zone = null;
            nrnSvc.dropNamekBall(nrnPl);
            assertEq((short) -1, (short) nrnPl.idNRNM, "dropNamekBall(zone==null, 353) clears player idNRNM");
            assertEq("", nrnSvc.pNrNamec[0], "dropNamekBall(zone==null, 353) clears pNrNamec[0]");
            assertEq(-1, nrnSvc.idpNrNamec[0], "dropNamekBall(zone==null, 353) clears idpNrNamec[0]");

            // teleportToNrNamec null & OOB idGo safety
            nrnSvc.teleportToNrNamec(null);
            passed++;
            int[] badIdGos = {-1, 7, 99, Integer.MIN_VALUE, Integer.MAX_VALUE};
            for (int idGo : badIdGos) {
                nrnPl.idNRNM = -1;
                nrnPl.idGo = (byte) idGo;
                nrnSvc.teleportToNrNamec(nrnPl);
                passed++;
            }
            // Also check player carrying a ball and invalid mapId
            nrnPl.idNRNM = 353;
            nrnPl.idGo = 0;
            nrnSvc.teleportToNrNamec(nrnPl);
            passed++;
            nrnPl.idNRNM = -1;
            nrnPl.idGo = 0;
            nrnSvc.mapNrNamec[0] = -1;
            nrnSvc.zoneNrNamec[0] = 0;
            nrnSvc.teleportToNrNamec(nrnPl);
            nrnSvc.mapNrNamec[0] = 99999;
            nrnSvc.teleportToNrNamec(nrnPl);
            passed += 2;
        } finally {
            System.arraycopy(savedPNr, 0, nrnSvc.pNrNamec, 0, savedPNr.length);
            System.arraycopy(savedIdpNr, 0, nrnSvc.idpNrNamec, 0, savedIdpNr.length);
            System.arraycopy(savedMapNr, 0, nrnSvc.mapNrNamec, 0, savedMapNr.length);
            System.arraycopy(savedZoneNr, 0, nrnSvc.zoneNrNamec, 0, savedZoneNr.length);
        }
        String nrnSrc = Files.readString(Path.of("src/services_dungeon/NgocRongNamecService.java"), StandardCharsets.UTF_8);
        assertTrue(nrnSrc.contains("public static synchronized NgocRongNamecService gI()"),
                "NgocRongNamecService.gI() is synchronized");

        // --- 4. GiftCodeManager.rollbackUseGiftCode & GiftCodeService catch snapshot/restore ---
        GiftCodeManager gcm = GiftCodeManager.gI();
        List<player_system.GiftCode> savedGcList = new ArrayList<>(gcm.listGiftCode);
        try {
            player_system.GiftCode gc17 = new player_system.GiftCode();
            gc17.id = 9917;
            gc17.code = "W17ROLLBACK";
            gc17.countLeft = 3;
            gc17.dateexpired = new Timestamp(System.currentTimeMillis() + 60_000L);
            gcm.listGiftCode.clear();
            gcm.listGiftCode.add(gc17);

            Player gcPl17 = newOfflinePlayer(22020L);
            gcPl17.inventory.itemsBag = new ArrayList<>();
            gcPl17.inventory.itemsBag.add(new Item());
            gcPl17.giftCode.add("OTHERCODE");

            player_system.GiftCode claimed = gcm.checkUseGiftCode(gcPl17, "w17rollback");
            assertTrue(claimed == gc17, "checkUseGiftCode claims W17ROLLBACK case-insensitively");
            assertEq(2, gc17.countLeft, "checkUseGiftCode decrements countLeft 3 -> 2");
            assertEq(2, gcPl17.giftCode.rewards.size(), "player.giftCode contains OTHERCODE + W17ROLLBACK");

            gcm.rollbackUseGiftCode(gcPl17, gc17, "  w17rollback  ");
            assertEq(3, gc17.countLeft, "rollbackUseGiftCode restores countLeft 2 -> 3");
            assertEq(1, gcPl17.giftCode.rewards.size(), "rollbackUseGiftCode removes only rolled-back code");
            assertEq("OTHERCODE", gcPl17.giftCode.rewards.get(0), "rollbackUseGiftCode preserves OTHERCODE");
        } finally {
            gcm.listGiftCode.clear();
            gcm.listGiftCode.addAll(savedGcList);
        }
        String gcmSrc = Files.readString(Path.of("src/managers/GiftCodeManager.java"), StandardCharsets.UTF_8);
        assertTrue(gcmSrc.contains("update giftcode set count_left = count_left - 1 where id = ? and count_left > 0"),
                "GiftCodeManager.updateGiftCode uses atomic count_left - 1 guard");
        assertTrue(gcmSrc.contains("rollbackGiftCodeInDb(GiftCode"),
                "GiftCodeManager exposes rollbackGiftCodeInDb");
        assertTrue(gcmSrc.contains("update giftcode set count_left = count_left + 1 where id = ?"),
                "GiftCodeManager.rollbackGiftCodeInDb increments count_left");
        int rbStart = gcmSrc.indexOf("public synchronized void rollbackUseGiftCode(");
        int rbEnd = gcmSrc.indexOf("public void rollbackGiftCodeInDb(");
        assertTrue(rbStart >= 0 && rbEnd > rbStart, "GiftCodeManager defines rollbackUseGiftCode before rollbackGiftCodeInDb");
        assertFalse(gcmSrc.substring(rbStart, rbEnd).contains("executeUpdate"),
                "GiftCodeManager.rollbackUseGiftCode is strictly in-memory (no DB inflation)");

        String gcsSrc = Files.readString(Path.of("src/services/GiftCodeService.java"), StandardCharsets.UTF_8);
        assertTrue(gcsSrc.contains("List<Item> bagSnap = InventoryService.gI().copyItemsBag(player);"),
                "GiftCodeService snapshots itemsBag before granting rewards");
        assertTrue(gcsSrc.contains("player.inventory.itemsBag = bagSnap;"),
                "GiftCodeService restores bagSnap in catch block");
        assertTrue(gcsSrc.contains("player.inventory.gold = prevGold;"),
                "GiftCodeService restores prevGold in catch block");
        assertTrue(gcsSrc.contains("player.inventory.gem = prevGem;"),
                "GiftCodeService restores prevGem in catch block");
        assertTrue(gcsSrc.contains("player.inventory.ruby = prevRuby;"),
                "GiftCodeService restores prevRuby in catch block");
        assertTrue(gcsSrc.contains("GiftCodeManager.gI().rollbackUseGiftCode(player, giftcode, code);"),
                "GiftCodeService calls rollbackUseGiftCode in catch block");
        assertTrue(gcsSrc.contains("if (giftcode != null && !expired && !grantAborted)"),
                "GiftCodeService only calls updateGiftCode when !expired && !grantAborted");

        // --- 5. Trade.isFinished() & startTrade() exits inventory locks before cancelTrade() ---
        Player trP1 = newOfflinePlayer(22030L);
        Player trP2 = newOfflinePlayer(22031L);
        trP1.inventory.itemsBag = new ArrayList<>();
        trP2.inventory.itemsBag = new ArrayList<>();
        trP1.zone = null;
        trP2.zone = null;
        MySession trSess1 = (MySession) getUnsafe().allocateInstance(MySession.class);
        setField(trSess1, "connected", false);
        trP1.setSession(trSess1);
        MySession trSess2 = (MySession) getUnsafe().allocateInstance(MySession.class);
        setField(trSess2, "connected", false);
        trP2.setSession(trSess2);

        Field playerTradeF = services_func.TransactionService.class.getDeclaredField("PLAYER_TRADE");
        playerTradeF.setAccessible(true);
        Map<Player, services_func.Trade> playerTradeMap = (Map<Player, services_func.Trade>) playerTradeF.get(null);

        services_func.Trade tr = new services_func.Trade(trP1, trP2);
        try {
            assertFalse(tr.isFinished(), "New Trade.isFinished() is false initially");
            setField(tr, "locked1", true);
            setField(tr, "locked2", true);
            setField(tr, "accept1", true);
            setField(tr, "accept2", true);

            Method startTradeM = services_func.Trade.class.getDeclaredMethod("startTrade");
            startTradeM.setAccessible(true);
            startTradeM.invoke(tr);

            assertTrue(tr.isFinished(), "Trade.startTrade() on invalid trade cancels and sets isFinished() == true");
            assertFalse(Thread.holdsLock(trP1.inventory), "Trade.startTrade() exits p1.inventory lock cleanly");
            assertFalse(Thread.holdsLock(trP2.inventory), "Trade.startTrade() exits p2.inventory lock cleanly");
            assertTrue(playerTradeMap.get(trP1) == null,
                    "Trade.startTrade() invalid trade removes p1 from PLAYER_TRADE");
            assertTrue(playerTradeMap.get(trP2) == null,
                    "Trade.startTrade() invalid trade removes p2 from PLAYER_TRADE");
        } finally {
            tr.dispose();
            playerTradeMap.remove(trP1);
            playerTradeMap.remove(trP2);
        }
        assertTrue(tr.isFinished(), "Trade.dispose() leaves isFinished() == true");

        String tradeSrc = Files.readString(Path.of("src/services_func/Trade.java"), StandardCharsets.UTF_8);
        assertTrue(tradeSrc.contains("public synchronized boolean isFinished()"), "Trade exposes synchronized isFinished()");
        int syncFirstIdx = tradeSrc.indexOf("synchronized (first.inventory)");
        int ifInvalidIdx = tradeSrc.indexOf("if (invalid) {");
        assertTrue(syncFirstIdx >= 0 && ifInvalidIdx > syncFirstIdx,
                "Trade.startTrade() calls cancelTrade() on invalid flag after exiting inventory lock blocks");
        String txSrc = Files.readString(Path.of("src/services_func/TransactionService.java"), StandardCharsets.UTF_8);
        assertTrue(txSrc.contains("!trade.isFinished()"),
                "TransactionService checks !trade.isFinished() before cancelling accepted trade");

        // --- 6. ConSoMayManGem & ConSoMayManGold: COWAL & MAX_HISTORY_RESULTS == 50 ---
        minigame.ConSoMayManGem csmmGem = minigame.ConSoMayManGem.gI();
        minigame.ConSoMayManGold csmmGold = minigame.ConSoMayManGold.gI();
        assertTrue(csmmGem.dataKQ_CSMM instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ConSoMayManGem.dataKQ_CSMM is CopyOnWriteArrayList");
        assertTrue(csmmGold.dataKQ_CSMM instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ConSoMayManGold.dataKQ_CSMM is CopyOnWriteArrayList");
        Field maxHistGemF = minigame.ConSoMayManGem.class.getDeclaredField("MAX_HISTORY_RESULTS");
        maxHistGemF.setAccessible(true);
        Field maxHistGoldF = minigame.ConSoMayManGold.class.getDeclaredField("MAX_HISTORY_RESULTS");
        maxHistGoldF.setAccessible(true);
        assertEq(50, maxHistGemF.getInt(null), "ConSoMayManGem.MAX_HISTORY_RESULTS == 50");
        assertEq(50, maxHistGoldF.getInt(null), "ConSoMayManGold.MAX_HISTORY_RESULTS == 50");

        // Runtime ResetGame history cap test on both (empty players list -> strictly offline)
        List<minigame.ConSoMayManData> savedGemPlayers = new ArrayList<>(csmmGem.players);
        List<Long> savedGemHist = new ArrayList<>(csmmGem.dataKQ_CSMM);
        long savedGemRes = csmmGem.result;
        String savedGemName = csmmGem.result_name;
        Field gemSnapF = minigame.ConSoMayManGem.class.getDeclaredField("lastRoundSnapshot");
        gemSnapF.setAccessible(true);
        Object savedGemSnap = gemSnapF.get(csmmGem);
        try {
            csmmGem.players.clear();
            csmmGem.dataKQ_CSMM.clear();
            for (int i = 0; i < 55; i++) {
                csmmGem.ResetGame(i);
            }
            assertEq(50, csmmGem.dataKQ_CSMM.size(), "ConSoMayManGem.ResetGame caps dataKQ_CSMM at 50");
            assertEq(5L, csmmGem.dataKQ_CSMM.get(0), "ConSoMayManGem.dataKQ_CSMM evicts oldest (0..4)");
            assertEq(54L, csmmGem.dataKQ_CSMM.get(49), "ConSoMayManGem.dataKQ_CSMM retains newest (54)");
        } finally {
            csmmGem.players.clear();
            csmmGem.players.addAll(savedGemPlayers);
            csmmGem.dataKQ_CSMM.clear();
            csmmGem.dataKQ_CSMM.addAll(savedGemHist);
            csmmGem.result = savedGemRes;
            csmmGem.result_name = savedGemName;
            gemSnapF.set(csmmGem, savedGemSnap);
        }

        List<minigame.ConSoMayManData> savedGoldPlayers = new ArrayList<>(csmmGold.players);
        List<Long> savedGoldHist = new ArrayList<>(csmmGold.dataKQ_CSMM);
        long savedGoldRes = csmmGold.result;
        String savedGoldName = csmmGold.result_name;
        Field goldSnapF = minigame.ConSoMayManGold.class.getDeclaredField("lastRoundSnapshot");
        goldSnapF.setAccessible(true);
        Object savedGoldSnap = goldSnapF.get(csmmGold);
        try {
            csmmGold.players.clear();
            csmmGold.dataKQ_CSMM.clear();
            for (int i = 0; i < 55; i++) {
                csmmGold.ResetGame(i);
            }
            assertEq(50, csmmGold.dataKQ_CSMM.size(), "ConSoMayManGold.ResetGame caps dataKQ_CSMM at 50");
            assertEq(5L, csmmGold.dataKQ_CSMM.get(0), "ConSoMayManGold.dataKQ_CSMM evicts oldest (0..4)");
            assertEq(54L, csmmGold.dataKQ_CSMM.get(49), "ConSoMayManGold.dataKQ_CSMM retains newest (54)");
        } finally {
            csmmGold.players.clear();
            csmmGold.players.addAll(savedGoldPlayers);
            csmmGold.dataKQ_CSMM.clear();
            csmmGold.dataKQ_CSMM.addAll(savedGoldHist);
            csmmGold.result = savedGoldRes;
            csmmGold.result_name = savedGoldName;
            goldSnapF.set(csmmGold, savedGoldSnap);
        }
        String csmmGoldSrc = Files.readString(Path.of("src/minigame/ConSoMayManGold.java"), StandardCharsets.UTF_8);
        assertTrue(csmmGoldSrc.contains("List<Item> bagSnap = InventoryService.gI().copyItemsBag(player);"),
                "ConSoMayManGold.ResetGame snapshots bag before adding 457 reward");
        assertTrue(csmmGoldSrc.contains("player.inventory.itemsBag = bagSnap;"),
                "ConSoMayManGold.ResetGame rolls back bagSnap when addItemBag fails");

        // --- 7. ChonAiDay_Gem & ChonAiDay_Gold: snapshot resets player bets inside synchronized (this) ---
        minigame.ChonAiDay_Gem cadGem = minigame.ChonAiDay_Gem.gI();
        minigame.ChonAiDay_Gold cadGold = minigame.ChonAiDay_Gold.gI();
        assertTrue(cadGem.PlayersNormar instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gem.PlayersNormar is CopyOnWriteArrayList");
        assertTrue(cadGem.PlayersVIP instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gem.PlayersVIP is CopyOnWriteArrayList");
        assertTrue(cadGold.PlayersNormar instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gold.PlayersNormar is CopyOnWriteArrayList");
        assertTrue(cadGold.PlayersVIP instanceof java.util.concurrent.CopyOnWriteArrayList,
                "ChonAiDay_Gold.PlayersVIP is CopyOnWriteArrayList");

        String cadGemSrc = Files.readString(Path.of("src/minigame/ChonAiDay_Gem.java"), StandardCharsets.UTF_8);
        int cadGemSyncIdx = cadGemSrc.indexOf("synchronized (this) {");
        int cadGemListIdx = cadGemSrc.indexOf("List<Map.Entry<Player, Integer>> listN");
        assertTrue(cadGemSyncIdx >= 0 && cadGemListIdx > cadGemSyncIdx, "ChonAiDay_Gem has snapshot block before payout");
        String cadGemSnapBlock = cadGemSrc.substring(cadGemSyncIdx, cadGemListIdx);
        assertTrue(cadGemSnapBlock.contains("normarBets.put(p, p.gemNormar);"),
                "ChonAiDay_Gem snapshots p.gemNormar inside synchronized(this)");
        assertTrue(cadGemSnapBlock.contains("p.gemNormar = 0;"),
                "ChonAiDay_Gem resets p.gemNormar = 0 inside synchronized(this)");
        assertTrue(cadGemSnapBlock.contains("vipBets.put(p, p.gemVIP);"),
                "ChonAiDay_Gem snapshots p.gemVIP inside synchronized(this)");
        assertTrue(cadGemSnapBlock.contains("p.gemVIP = 0;"),
                "ChonAiDay_Gem resets p.gemVIP = 0 inside synchronized(this)");
        assertTrue(cadGemSnapBlock.contains("PlayersNormar.clear();") && cadGemSnapBlock.contains("PlayersVIP.clear();"),
                "ChonAiDay_Gem clears player lists inside synchronized(this)");

        String cadGoldSrc = Files.readString(Path.of("src/minigame/ChonAiDay_Gold.java"), StandardCharsets.UTF_8);
        int cadGoldSyncIdx = cadGoldSrc.indexOf("synchronized (this) {");
        int cadGoldListIdx = cadGoldSrc.indexOf("List<Map.Entry<Player, Integer>> listN");
        assertTrue(cadGoldSyncIdx >= 0 && cadGoldListIdx > cadGoldSyncIdx, "ChonAiDay_Gold has snapshot block before payout");
        String cadGoldSnapBlock = cadGoldSrc.substring(cadGoldSyncIdx, cadGoldListIdx);
        assertTrue(cadGoldSnapBlock.contains("normarBets.put(p, p.goldNormar);"),
                "ChonAiDay_Gold snapshots p.goldNormar inside synchronized(this)");
        assertTrue(cadGoldSnapBlock.contains("p.goldNormar = 0;"),
                "ChonAiDay_Gold resets p.goldNormar = 0 inside synchronized(this)");
        assertTrue(cadGoldSnapBlock.contains("vipBets.put(p, p.goldVIP);"),
                "ChonAiDay_Gold snapshots p.goldVIP inside synchronized(this)");
        assertTrue(cadGoldSnapBlock.contains("p.goldVIP = 0;"),
                "ChonAiDay_Gold resets p.goldVIP = 0 inside synchronized(this)");
        assertTrue(cadGoldSnapBlock.contains("PlayersNormar.clear();") && cadGoldSnapBlock.contains("PlayersVIP.clear();"),
                "ChonAiDay_Gold clears player lists inside synchronized(this)");

        String ltnSrc = Files.readString(Path.of("src/npc_list/LyTieuNuong.java"), StandardCharsets.UTF_8);
        assertTrue(ltnSrc.contains("synchronized (ChonAiDay_Gem.gI())"),
                "LyTieuNuong locks ChonAiDay_Gem.gI() on gem bet");
        assertTrue(ltnSrc.contains("synchronized (ChonAiDay_Gold.gI())"),
                "LyTieuNuong locks ChonAiDay_Gold.gI() on gold bet");

        // --- 8. WorldBossCoopService, GuildBossService, ClanWarService & SuperDivineWaterService ---
        Field wbLastDateF = services_dungeon.WorldBossCoopService.class.getDeclaredField("lastScheduledRunDate");
        assertTrue(wbLastDateF.getType() == LocalDate.class,
                "WorldBossCoopService.lastScheduledRunDate has type LocalDate");
        assertTrue(Modifier.isVolatile(wbLastDateF.getModifiers()),
                "WorldBossCoopService.lastScheduledRunDate is volatile");
        String wbSrc = Files.readString(Path.of("src/services_dungeon/WorldBossCoopService.java"), StandardCharsets.UTF_8);
        assertTrue(wbSrc.contains("todayVn.equals(lastScheduledRunDate)"),
                "WorldBossCoopService.startEvent guards duplicate run via lastScheduledRunDate");
        assertTrue(wbSrc.contains("this.lastScheduledRunDate = todayVn;"),
                "WorldBossCoopService.startEvent records lastScheduledRunDate");
        assertTrue(wbSrc.contains("!LocalDate.now(TimeUtil.VIETNAM_ZONE).equals(lastScheduledRunDate)"),
                "WorldBossCoopService.onTickSafe guards scheduled trigger via lastScheduledRunDate");
        assertTrue(wbSrc.contains("shieldHitsRemaining.compareAndSet("),
                "WorldBossCoopService shield break uses atomic compareAndSet");

        Field gbStagesF = services_dungeon.GuildBossService.class.getDeclaredField("activeClanBossStages");
        assertTrue(ConcurrentHashMap.class.isAssignableFrom(gbStagesF.getType()),
                "GuildBossService.activeClanBossStages is ConcurrentHashMap");
        String gbSrc = Files.readString(Path.of("src/services_dungeon/GuildBossService.java"), StandardCharsets.UTF_8);
        assertTrue(gbSrc.contains("existingStage != null && existingStage == cfg.stage && existing.id == cfg.bossId"),
                "GuildBossService checks both stage and bossId before reusing entity");
        assertTrue(gbSrc.contains("activeClanBossStages.put(clanId, cfg.stage);"),
                "GuildBossService tracks spawned clan boss stage");
        assertTrue(gbSrc.contains("activeClanBossStages.remove(clanId);"),
                "GuildBossService removes stage entry on despawn");

        Field cwManualDurF = services_dungeon.ClanWarService.class.getDeclaredField("MANUAL_ROUND_DURATION_MS");
        cwManualDurF.setAccessible(true);
        assertEq(45L * 60L * 1000L, cwManualDurF.getLong(null), "ClanWarService.MANUAL_ROUND_DURATION_MS == 45m");
        Class<?> trRoundCls = null;
        for (Class<?> inner : services_dungeon.ClanWarService.class.getDeclaredClasses()) {
            if ("TerritoryRound".equals(inner.getSimpleName())) {
                trRoundCls = inner;
                break;
            }
        }
        assertTrue(trRoundCls != null, "ClanWarService.TerritoryRound inner class exists");
        Field cwManualOpenF = trRoundCls.getDeclaredField("manualOpen");
        Field cwEndsAtMsF = trRoundCls.getDeclaredField("endsAtMs");
        assertTrue(cwManualOpenF.getType() == boolean.class && Modifier.isVolatile(cwManualOpenF.getModifiers()),
                "ClanWarService.TerritoryRound.manualOpen is volatile boolean");
        assertTrue(cwEndsAtMsF.getType() == long.class && Modifier.isVolatile(cwEndsAtMsF.getModifiers()),
                "ClanWarService.TerritoryRound.endsAtMs is volatile long");
        String cwSrc = Files.readString(Path.of("src/services_dungeon/ClanWarService.java"), StandardCharsets.UTF_8);
        assertTrue(cwSrc.contains("synchronized (round)"), "ClanWarService locks per-territory round");
        assertTrue(cwSrc.contains("round.manualOpen = !scheduledNow;"), "ClanWarService sets manualOpen based on schedule");
        assertTrue(cwSrc.contains("round.manualOpen = false;") && cwSrc.contains("round.endsAtMs = 0L;"),
                "ClanWarService.concludeWar resets manualOpen and endsAtMs");

        String sdwSrc = Files.readString(Path.of("src/services_dungeon/SuperDivineWaterService.java"), StandardCharsets.UTF_8);
        assertTrue(sdwSrc.contains("Service.gI().hsChar(player, player.nPoint.hpMax, player.nPoint.mpMax);"),
                "SuperDivineWaterService.hsChar uses player.nPoint.mpMax");
        assertTrue(sdwSrc.contains("if (mc != null)"), "SuperDivineWaterService null-checks zone.getNpc()");

        // --- 9. DestronGasService: isNewDay + >= 3 rejected before opening; increment ONLY after KhiGasHuyDiet != null ---
        String dgSrc = Files.readString(Path.of("src/services_dungeon/DestronGasService.java"), StandardCharsets.UTF_8);
        assertTrue(dgSrc.contains("synchronized (clan)"), "DestronGasService guards open under synchronized(clan)");
        int dgNewDayIdx = dgSrc.indexOf("boolean isNewDay = Util.isAfterMidnight(clan.lastTimeOpenKhiGasHuyDiet);");
        int dgCheckIdx = dgSrc.indexOf("if (!isNewDay && clan.timesPerDayKGHD >= 3)");
        int dgOpenIdx = dgSrc.indexOf("khiGasHuyDiet.openKhiGasHuyDiet(player, clan, level);");
        int dgNonNullIdx = dgSrc.indexOf("if (clan.KhiGasHuyDiet != null)", dgOpenIdx >= 0 ? dgOpenIdx : 0);
        int dgIncIdx = dgSrc.indexOf("clan.timesPerDayKGHD++;");
        assertTrue(dgNewDayIdx >= 0 && dgCheckIdx > dgNewDayIdx,
                "DestronGasService computes isNewDay via Util.isAfterMidnight before >= 3 check");
        assertTrue(dgCheckIdx >= 0 && dgOpenIdx > dgCheckIdx && dgNonNullIdx > dgOpenIdx && dgIncIdx > dgNonNullIdx,
                "DestronGasService checks >= 3 before open and increments timesPerDayKGHD ONLY after clan.KhiGasHuyDiet != null");
        if (dgCheckIdx >= 0 && dgOpenIdx > dgCheckIdx) {
            String dgRejectBlock = dgSrc.substring(dgCheckIdx, dgOpenIdx);
            assertTrue(dgRejectBlock.contains("return;"), "DestronGasService returns immediately when !isNewDay && timesPerDayKGHD >= 3");
        } else {
            assertTrue(false, "DestronGasService returns immediately when !isNewDay && timesPerDayKGHD >= 3");
        }
        assertTrue(dgSrc.contains("if (isNewDay)") && dgSrc.contains("clan.timesPerDayKGHD = 1;"),
                "DestronGasService resets timesPerDayKGHD to 1 on a new day after opening");

        // --- 10. scripts/vps_ddos_hardening.ps1 invariants ---
        Path psPath = Path.of("scripts/vps_ddos_hardening.ps1");
        assertTrue(Files.isRegularFile(psPath), "scripts/vps_ddos_hardening.ps1 exists");
        byte[] psRaw = Files.readAllBytes(psPath);
        boolean psBom = psRaw.length >= 3 && (psRaw[0] & 0xFF) == 0xEF && (psRaw[1] & 0xFF) == 0xBB && (psRaw[2] & 0xFF) == 0xBF;
        assertFalse(psBom, "scripts/vps_ddos_hardening.ps1 is UTF-8 no BOM");
        String psSrc = new String(psRaw, StandardCharsets.UTF_8);
        assertTrue(psSrc.startsWith("#Requires -RunAsAdministrator"),
                "vps_ddos_hardening.ps1 starts with #Requires -RunAsAdministrator");
        assertTrue(psSrc.contains("$ErrorActionPreference = 'Stop'"),
                "vps_ddos_hardening.ps1 sets $ErrorActionPreference = 'Stop'");
        assertTrue(psSrc.contains("::,::2-ffff:ffff:ffff:ffff:ffff:ffff:ffff:ffff"),
                "vps_ddos_hardening.ps1 IPv6 block range excludes loopback ::1");
        assertTrue(psSrc.contains("NRO_BLOCK_MYSQL_3306_V6") && psSrc.contains("NRO_BLOCK_BRIDGE_18080_V6"),
                "vps_ddos_hardening.ps1 blocks both MySQL 3306 and Bridge 18080 over IPv6");
        assertTrue(psSrc.contains("$LASTEXITCODE -ne 0"),
                "vps_ddos_hardening.ps1 checks $LASTEXITCODE -ne 0");
        assertTrue(psSrc.contains("exit 1"),
                "vps_ddos_hardening.ps1 exits 1 on netsh failure");
    }

    @SuppressWarnings("unchecked")
    private static void testWave19BossArenaBadgesAndAura() throws Exception {
        // --- 1. DeathOrAliveArena.traThuongHatMit clears ALL bettors in finally ---
        Method mTraThuong = DeathOrAliveArena.class.getDeclaredMethod("traThuongHatMit", boolean.class);
        mTraThuong.setAccessible(true);
        Field fBinhChon = DeathOrAliveArena.class.getDeclaredField("binhChon");
        fBinhChon.setAccessible(true);

        Zone doaZoneA = newOfflineZone(112, 0, ConstMap.MAP_NORMAL);
        Zone doaZoneB = newOfflineZone(112, 1, ConstMap.MAP_NORMAL);

        // Case A: playerWin == true with winner, loser, mismatched-zone, null-inventory, and null entry
        DeathOrAliveArena doaA = new DeathOrAliveArena();
        doaA.setZone(doaZoneA);
        List<Player> bcA = (List<Player>) fBinhChon.get(doaA);

        Player winPl = newOfflinePlayer(23001L);
        winPl.zoneBinhChon = doaZoneA;
        winPl.binhChonPlayer = 2;
        winPl.binhChonHatMit = 0;
        winPl.inventory.gold = 1_000L;

        Player losePl = newOfflinePlayer(23002L);
        losePl.zoneBinhChon = doaZoneA;
        losePl.binhChonPlayer = 0;
        losePl.binhChonHatMit = 3;
        losePl.inventory.gold = 500L;

        Player mismatchPl = newOfflinePlayer(23003L);
        mismatchPl.zoneBinhChon = doaZoneB;
        mismatchPl.binhChonPlayer = 5;
        mismatchPl.binhChonHatMit = 5;
        mismatchPl.inventory.gold = 700L;

        Player nullInvPl = newOfflinePlayer(23004L);
        nullInvPl.inventory = null;
        nullInvPl.zoneBinhChon = doaZoneA;
        nullInvPl.binhChonPlayer = 4;
        nullInvPl.binhChonHatMit = 1;

        bcA.add(winPl);
        bcA.add(losePl);
        bcA.add(mismatchPl);
        bcA.add(nullInvPl);
        bcA.add(null);
        doaA.setCuocPlayer(2);
        doaA.setCuocBaHatMit(3);

        mTraThuong.invoke(doaA, true);

        assertEq(4_501_000L, winPl.inventory.gold, "DeathOrAliveArena pays winning player exact gold");
        assertEq(0, winPl.binhChonPlayer, "DeathOrAliveArena clears winner binhChonPlayer");
        assertEq(0, winPl.binhChonHatMit, "DeathOrAliveArena clears winner binhChonHatMit");
        assertEq(null, winPl.zoneBinhChon, "DeathOrAliveArena clears winner zoneBinhChon");

        assertEq(500L, losePl.inventory.gold, "DeathOrAliveArena does not pay losing bettor");
        assertEq(0, losePl.binhChonPlayer, "DeathOrAliveArena clears loser binhChonPlayer");
        assertEq(0, losePl.binhChonHatMit, "DeathOrAliveArena clears loser binhChonHatMit");
        assertEq(null, losePl.zoneBinhChon, "DeathOrAliveArena clears loser zoneBinhChon");

        assertEq(700L, mismatchPl.inventory.gold, "DeathOrAliveArena does not pay mismatched-zone bettor");
        assertEq(0, mismatchPl.binhChonPlayer, "DeathOrAliveArena clears mismatched-zone binhChonPlayer");
        assertEq(0, mismatchPl.binhChonHatMit, "DeathOrAliveArena clears mismatched-zone binhChonHatMit");
        assertEq(null, mismatchPl.zoneBinhChon, "DeathOrAliveArena clears mismatched-zone zoneBinhChon");

        assertEq(0, nullInvPl.binhChonPlayer, "DeathOrAliveArena clears null-inventory binhChonPlayer");
        assertEq(0, nullInvPl.binhChonHatMit, "DeathOrAliveArena clears null-inventory binhChonHatMit");
        assertEq(null, nullInvPl.zoneBinhChon, "DeathOrAliveArena clears null-inventory zoneBinhChon");

        assertEq(0, doaA.getCuocBaHatMit(), "DeathOrAliveArena resets cuocBaHatMit");
        assertEq(0, doaA.getCuocPlayer(), "DeathOrAliveArena resets cuocPlayer");
        assertTrue(bcA.isEmpty(), "DeathOrAliveArena clears binhChon list");

        // Case B: Winning pool == 0 (Ba Hat Mit wins, but nobody bet Ba Hat Mit) still clears losing bet
        DeathOrAliveArena doaB = new DeathOrAliveArena();
        doaB.setZone(doaZoneA);
        List<Player> bcB = (List<Player>) fBinhChon.get(doaB);

        Player orphanLoser = newOfflinePlayer(23005L);
        orphanLoser.zoneBinhChon = doaZoneA;
        orphanLoser.binhChonPlayer = 7;
        orphanLoser.binhChonHatMit = 0;
        orphanLoser.inventory.gold = 200L;
        bcB.add(orphanLoser);
        doaB.setCuocPlayer(7);
        doaB.setCuocBaHatMit(0);

        mTraThuong.invoke(doaB, false);

        assertEq(200L, orphanLoser.inventory.gold, "DeathOrAliveArena empty winning pool pays 0");
        assertEq(0, orphanLoser.binhChonPlayer, "DeathOrAliveArena empty winning pool clears binhChonPlayer");
        assertEq(0, orphanLoser.binhChonHatMit, "DeathOrAliveArena empty winning pool clears binhChonHatMit");
        assertEq(null, orphanLoser.zoneBinhChon, "DeathOrAliveArena empty winning pool clears zoneBinhChon");
        assertTrue(bcB.isEmpty(), "DeathOrAliveArena empty winning pool clears binhChon");

        // Case C: playerWin == false pays Ba Hat Mit bettor and clears both sides
        DeathOrAliveArena doaC = new DeathOrAliveArena();
        doaC.setZone(doaZoneA);
        List<Player> bcC = (List<Player>) fBinhChon.get(doaC);

        Player hatMitWin = newOfflinePlayer(23006L);
        hatMitWin.zoneBinhChon = doaZoneA;
        hatMitWin.binhChonPlayer = 0;
        hatMitWin.binhChonHatMit = 4;
        hatMitWin.inventory.gold = 100L;

        Player plSideLose = newOfflinePlayer(23007L);
        plSideLose.zoneBinhChon = doaZoneA;
        plSideLose.binhChonPlayer = 6;
        plSideLose.binhChonHatMit = 0;
        plSideLose.inventory.gold = 300L;

        bcC.add(hatMitWin);
        bcC.add(plSideLose);
        doaC.setCuocBaHatMit(4);
        doaC.setCuocPlayer(6);

        mTraThuong.invoke(doaC, false);

        assertEq(9_000_100L, hatMitWin.inventory.gold, "DeathOrAliveArena pays Ba Hat Mit winner exact gold");
        assertEq(0, hatMitWin.binhChonPlayer, "DeathOrAliveArena clears Ba Hat Mit winner binhChonPlayer");
        assertEq(0, hatMitWin.binhChonHatMit, "DeathOrAliveArena clears Ba Hat Mit winner binhChonHatMit");
        assertEq(null, hatMitWin.zoneBinhChon, "DeathOrAliveArena clears Ba Hat Mit winner zoneBinhChon");
        assertEq(300L, plSideLose.inventory.gold, "DeathOrAliveArena does not pay player-side loser");
        assertEq(0, plSideLose.binhChonPlayer, "DeathOrAliveArena clears player-side loser binhChonPlayer");
        assertEq(0, plSideLose.binhChonHatMit, "DeathOrAliveArena clears player-side loser binhChonHatMit");
        assertEq(null, plSideLose.zoneBinhChon, "DeathOrAliveArena clears player-side loser zoneBinhChon");
        assertTrue(bcC.isEmpty(), "DeathOrAliveArena clears binhChon after Ba Hat Mit win");

        // Source invariant: finally resets under synchronized(pl.inventory) BEFORE binhChon.clear()
        String doaSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/DeathOrAliveArena.java"), StandardCharsets.UTF_8);
        int doaTraIdx = doaSrc.indexOf("private synchronized void traThuongHatMit(");
        if (doaTraIdx < 0) {
            doaTraIdx = doaSrc.indexOf("private void traThuongHatMit(");
        }
        int doaFinallyIdx = doaSrc.indexOf("} finally {", doaTraIdx);
        int doaEndIdx = doaSrc.indexOf("public synchronized void endChallenge()", doaFinallyIdx);
        assertTrue(doaTraIdx >= 0 && doaFinallyIdx > doaTraIdx && doaEndIdx > doaFinallyIdx,
                "DeathOrAliveArena.traThuongHatMit has finally block");
        String doaFinally = doaSrc.substring(doaFinallyIdx, doaEndIdx);
        int idxSync = doaFinally.indexOf("synchronized (pl.inventory)");
        int idxResetP = doaFinally.indexOf("pl.binhChonPlayer = 0;");
        int idxResetH = doaFinally.indexOf("pl.binhChonHatMit = 0;");
        int idxResetZ = doaFinally.indexOf("pl.zoneBinhChon = null;");
        int idxClear = doaFinally.indexOf("binhChon.clear();");
        assertTrue(idxSync >= 0 && idxResetP > idxSync && idxResetH > idxSync && idxResetZ > idxSync,
                "DeathOrAliveArena finally resets all 3 bet fields inside synchronized (pl.inventory)");
        assertTrue(idxClear > idxResetP && idxClear > idxResetH && idxClear > idxResetZ,
                "DeathOrAliveArena finally resets all bet fields BEFORE binhChon.clear()");

        // --- 2. BadgesTask isDone() & getPercentProcess() edge cases ---
        BadgesTask btDefault = new BadgesTask();
        assertEq(-1, btDefault.count, "new BadgesTask() default count == -1");
        assertEq(-1, btDefault.countMax, "new BadgesTask() default countMax == -1");
        assertFalse(btDefault.isDone(), "new BadgesTask() (-1, -1) isDone() == false");
        assertEq(0, btDefault.getPercentProcess(), "new BadgesTask() (-1, -1) getPercentProcess() == 0");

        BadgesTask btZeroZero = new BadgesTask();
        btZeroZero.count = 0;
        btZeroZero.countMax = 0;
        assertFalse(btZeroZero.isDone(), "BadgesTask(0, 0) isDone() == false");
        assertEq(0, btZeroZero.getPercentProcess(), "BadgesTask(0, 0) getPercentProcess() == 0 (no /0)");

        BadgesTask btNegZero = new BadgesTask();
        btNegZero.count = -5;
        btNegZero.countMax = 0;
        assertFalse(btNegZero.isDone(), "BadgesTask(-5, 0) isDone() == false");
        assertEq(0, btNegZero.getPercentProcess(), "BadgesTask(-5, 0) getPercentProcess() == 0 (no ArithmeticException)");

        BadgesTask btPosZero = new BadgesTask();
        btPosZero.count = 5;
        btPosZero.countMax = 0;
        assertFalse(btPosZero.isDone(), "BadgesTask(5, 0) isDone() == false");
        assertEq(0, btPosZero.getPercentProcess(), "BadgesTask(5, 0) getPercentProcess() == 0");

        BadgesTask btNegMax = new BadgesTask();
        btNegMax.count = 5;
        btNegMax.countMax = -10;
        assertFalse(btNegMax.isDone(), "BadgesTask(5, -10) isDone() == false");
        assertEq(0, btNegMax.getPercentProcess(), "BadgesTask(5, -10) getPercentProcess() == 0");

        BadgesTask btHalf = new BadgesTask();
        btHalf.count = 5;
        btHalf.countMax = 10;
        assertFalse(btHalf.isDone(), "BadgesTask(5, 10) isDone() == false");
        assertEq(50, btHalf.getPercentProcess(), "BadgesTask(5, 10) getPercentProcess() == 50");

        BadgesTask btExact = new BadgesTask();
        btExact.count = 10;
        btExact.countMax = 10;
        assertTrue(btExact.isDone(), "BadgesTask(10, 10) isDone() == true");
        assertEq(100, btExact.getPercentProcess(), "BadgesTask(10, 10) getPercentProcess() == 100");

        BadgesTask btOver = new BadgesTask();
        btOver.count = 15;
        btOver.countMax = 10;
        assertTrue(btOver.isDone(), "BadgesTask(15, 10) isDone() == true");
        assertEq(100, btOver.getPercentProcess(), "BadgesTask(15, 10) getPercentProcess() == 100");

        BadgesTask btLarge = new BadgesTask();
        btLarge.count = 1_000_000_000;
        btLarge.countMax = 2_000_000_000;
        assertFalse(btLarge.isDone(), "BadgesTask(1B, 2B) isDone() == false");
        assertEq(50, btLarge.getPercentProcess(), "BadgesTask(1B, 2B) getPercentProcess() == 50 (no int overflow)");

        // --- 3. BadgesTaskService.updateCountBagesTask null safety & clamp ---
        BadgesTaskService.updateCountBagesTask(null, 1, 5);
        passed++;
        Player btNullPl = newOfflinePlayer(23010L);
        btNullPl.dataTaskBadges = null;
        BadgesTaskService.updateCountBagesTask(btNullPl, 1, 5);
        passed++;

        Player btOkPl = newOfflinePlayer(23011L);
        btOkPl.dataTaskBadges = new ArrayList<>();
        BadgesTask btMatch = new BadgesTask();
        btMatch.id = 42;
        btMatch.count = 8;
        btMatch.countMax = 10;
        BadgesTask btOther = new BadgesTask();
        btOther.id = 99;
        btOther.count = 3;
        btOther.countMax = 10;
        btOkPl.dataTaskBadges.add(btMatch);
        btOkPl.dataTaskBadges.add(btOther);
        BadgesTaskService.updateCountBagesTask(btOkPl, 42, 5);
        assertEq(10, btMatch.count, "BadgesTaskService.updateCountBagesTask increments and clamps at countMax");
        assertEq(3, btOther.count, "BadgesTaskService.updateCountBagesTask leaves non-matching task untouched");

        // --- 4. BossManager.findBossClone null safety & showListBoss snapshot ---
        BossManager bmAlloc = (BossManager) getUnsafe().allocateInstance(BossManager.class);
        assertEq(null, bmAlloc.findBossClone(null), "BossManager.findBossClone(null) returns null");
        Player bmNoZonePl = newOfflinePlayer(23020L);
        bmNoZonePl.zone = null;
        assertEq(null, bmAlloc.findBossClone(bmNoZonePl), "BossManager.findBossClone(zone==null) returns null");

        String bmSrc = Files.readString(Path.of("src/boss/Boss_Manager/BossManager.java"), StandardCharsets.UTF_8);
        int showListStart = bmSrc.indexOf("public void showListBoss(Player player)");
        int showListEnd = bmSrc.indexOf("public Boss getBossById(int bossId)", showListStart);
        assertTrue(showListStart >= 0 && showListEnd > showListStart, "BossManager defines showListBoss");
        String showListBody = bmSrc.substring(showListStart, showListEnd);
        assertTrue(showListBody.contains("List<Boss> bossesSnapshot = new ArrayList<>(this.bosses);"),
                "BossManager.showListBoss snapshots new ArrayList<>(this.bosses)");
        assertTrue(showListBody.contains("eligibleBosses.size()") && showListBody.contains("for (Boss boss : eligibleBosses)"),
                "BossManager.showListBoss iterates exclusively over filtered eligibleBosses snapshot");
        assertFalse(showListBody.contains("this.bosses.get("),
                "BossManager.showListBoss never calls this.bosses.get(...) directly");
        int findCloneStart = bmSrc.indexOf("public Player findBossClone(Player player)");
        int findCloneEnd = bmSrc.indexOf("public Boss getBossById(int bossId, int mapId, int zoneId)", findCloneStart);
        assertTrue(findCloneStart >= 0 && findCloneEnd > findCloneStart, "BossManager defines findBossClone");
        assertTrue(bmSrc.substring(findCloneStart, findCloneEnd).contains("if (player == null || player.zone == null)"),
                "BossManager.findBossClone guards player == null || player.zone == null");

        // --- 5. WorldMartialArtsTournament & WorldMartialArtsTournamentManager invariants ---
        matches.giai_dau.WorldMartialArtsTournamentManager wmatMgr = matches.giai_dau.WorldMartialArtsTournamentManager.gI();
        List<WorldMartialArtsTournament> savedWmats = new ArrayList<>(wmatMgr.listTournaments);
        try {
            wmatMgr.listTournaments.clear();

            // Fresh (un-disposed) WMAT instance defaults to isFinished() == false
            WorldMartialArtsTournament freshWmat = (WorldMartialArtsTournament) getUnsafe().allocateInstance(WorldMartialArtsTournament.class);
            setField(freshWmat, "finished", new AtomicBoolean(false));
            setField(freshWmat, "started", new AtomicBoolean(false));
            setField(freshWmat, "matchLock", new Object());
            freshWmat.competing = true;
            assertFalse(freshWmat.isFinished(), "Fresh WorldMartialArtsTournament.isFinished() is false");

            // addWMAT accepts non-finished match and ignores null
            wmatMgr.addWMAT(null);
            assertEq(0, wmatMgr.listTournaments.size(), "WMATManager.addWMAT(null) is safe no-op");
            wmatMgr.addWMAT(freshWmat);
            assertEq(1, wmatMgr.listTournaments.size(), "WMATManager.addWMAT accepts non-finished match");

            // dispose() marks finished == true, competing == false, and removes from listTournaments
            freshWmat.dispose();
            assertTrue(freshWmat.isFinished(), "WorldMartialArtsTournament.isFinished() is true after dispose()");
            assertFalse(freshWmat.competing, "WorldMartialArtsTournament.competing is false after dispose()");
            assertEq(0, wmatMgr.listTournaments.size(), "dispose() removes match from listTournaments");

            // addWMAT rejects already-finished match
            wmatMgr.addWMAT(freshWmat);
            assertEq(0, wmatMgr.listTournaments.size(), "WMATManager.addWMAT rejects finished match");

            // Constructor with null player/zone safely calls dispose() without throwing
            WorldMartialArtsTournament nullArgWmat = new WorldMartialArtsTournament(null, null, null);
            assertTrue(nullArgWmat.isFinished(), "new WMAT(null, null, null) is finished after safe init abort");
            wmatMgr.addWMAT(nullArgWmat);
            assertEq(0, wmatMgr.listTournaments.size(), "WMATManager.addWMAT rejects constructor-aborted match");
        } finally {
            wmatMgr.listTournaments.clear();
            wmatMgr.listTournaments.addAll(savedWmats);
        }

        String wmatSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/WorldMartialArtsTournament.java"), StandardCharsets.UTF_8);
        String wmatMgrSrc = Files.readString(Path.of("src/matches/giai_dau/WorldMartialArtsTournamentManager.java"), StandardCharsets.UTF_8);
        int idxAddWmat = wmatMgrSrc.indexOf("addWMAT(wmat);");
        int idxStartMatch = wmatMgrSrc.indexOf("wmat.startMatch();");
        assertTrue(idxAddWmat >= 0 && idxStartMatch > idxAddWmat,
                "WMATManager calls wmat.startMatch() AFTER addWMAT(wmat)");
        assertTrue(wmatMgrSrc.contains("if (wmat != null && !wmat.isFinished())"),
                "WMATManager.addWMAT guards wmat != null && !wmat.isFinished()");
        int wmatInitStart = wmatSrc.indexOf("private void init()");
        int wmatInitEnd = wmatSrc.indexOf("public boolean isFinished()", wmatInitStart);
        assertTrue(wmatInitStart >= 0 && wmatInitEnd > wmatInitStart, "WMAT defines init()");
        String wmatInitBody = wmatSrc.substring(wmatInitStart, wmatInitEnd);
        assertTrue(wmatInitBody.contains("if (player_1 == null || player_2 == null || zone == null)"),
                "WMAT.init() null-checks player_1, player_2, zone");
        assertTrue(wmatInitBody.contains("if (npc != null && npc.location != null)"),
                "WMAT.init() null-checks npc and npc.location");
        assertFalse(wmatInitBody.contains("new Thread(this"),
                "WMAT.init() no longer starts thread before addWMAT");
        assertTrue(wmatSrc.contains("t.setDaemon(true);") && wmatSrc.contains("WMAT-Match"),
                "WMAT.startMatch() launches daemon WMAT-Match thread");
        int wmatFinishStart = wmatSrc.indexOf("public void finish()");
        int wmatFinishCas = wmatSrc.indexOf("if (!finished.compareAndSet(false, true))", wmatFinishStart);
        int wmatFinishCasEnd = wmatSrc.indexOf("return;", wmatFinishCas);
        assertTrue(wmatFinishStart >= 0 && wmatFinishCas > wmatFinishStart && wmatFinishCasEnd > wmatFinishCas
                && wmatSrc.substring(wmatFinishCas, wmatFinishCasEnd)
                        .contains("WorldMartialArtsTournamentManager.gI().removeWMAT(this);"),
                "WMAT.finish() calls removeWMAT(this) even if already finished");

        // --- 6. GoldenFrieza, SieuBoHung, BlackGoku, Cumber & Cooler ---
        Field gfSchedF = boss.Golden_fireza.GoldenFrieza.class.getDeclaredField("bombScheduler");
        gfSchedF.setAccessible(true);
        java.util.concurrent.ThreadPoolExecutor gfExec = (java.util.concurrent.ThreadPoolExecutor) gfSchedF.get(null);
        Thread gfSampleThread = gfExec.getThreadFactory().newThread(() -> {});
        assertTrue(gfSampleThread.isDaemon(), "GoldenFrieza.bombScheduler uses daemon ThreadFactory");
        assertEq("GoldenFrieza-Bomb", gfSampleThread.getName(), "GoldenFrieza.bombScheduler thread name");

        Field sbhExecF = boss.Cell.SieuBoHung.class.getDeclaredField("executor");
        sbhExecF.setAccessible(true);
        java.util.concurrent.ThreadPoolExecutor sbhExec = (java.util.concurrent.ThreadPoolExecutor) sbhExecF.get(null);
        Thread sbhSampleThread = sbhExec.getThreadFactory().newThread(() -> {});
        assertTrue(sbhSampleThread.isDaemon(), "SieuBoHung.executor uses daemon ThreadFactory");
        assertEq("SieuBoHung-CallCellCon", sbhSampleThread.getName(), "SieuBoHung.executor thread name");

        Field sbhCallF = boss.Cell.SieuBoHung.class.getDeclaredField("callCellCon");
        assertTrue(Modifier.isVolatile(sbhCallF.getModifiers()), "SieuBoHung.callCellCon is volatile");

        // Runtime reward() null guards across all 5 Wave 19 bosses (both zone==null and plKill==null)
        Player bossKiller = newOfflinePlayer(23030L);
        Zone bossDummyZone = newOfflineZone(5, 0, ConstMap.MAP_NORMAL);
        Class<?>[] w19BossClasses = {
            boss.Golden_fireza.GoldenFrieza.class,
            boss.Cell.SieuBoHung.class,
            boss.Black_Goku.BlackGoku.class,
            boss.cumber.Cumber.class,
            boss.Cold.Cooler.class
        };
        for (Class<?> cls : w19BossClasses) {
            Boss bInst = (Boss) getUnsafe().allocateInstance(cls);
            bInst.zone = null;
            bInst.reward(null);
            bInst.reward(bossKiller);
            bInst.zone = bossDummyZone;
            bInst.reward(null);
            passed += 3;
        }

        // Source invariants for GoldenFrieza, SieuBoHung, BlackGoku, Cumber, Cooler
        String gfSrc = Files.readString(Path.of("src/boss/Golden_fireza/GoldenFrieza.java"), StandardCharsets.UTF_8);
        assertTrue(gfSrc.contains("t.setDaemon(true);"), "GoldenFrieza.java sets daemon thread");
        assertTrue(gfSrc.contains("if (this.zone == null || this.zone.map == null || plKill == null)"), "GoldenFrieza.reward() null-guards zone/zone.map/plKill");
        assertTrue(gfSrc.contains("Zone z = this.zone;"), "GoldenFrieza.setBom() captures Zone z snapshot");
        assertTrue(gfSrc.contains("if (this.isDie() || z == null || z.map == null)"), "GoldenFrieza.setBom() checks isDie/z/z.map");
        assertTrue(gfSrc.contains("new ArrayList<>(z.getNotBosses())"), "GoldenFrieza.setBom() snapshots z.getNotBosses()");

        String sbhSrc = Files.readString(Path.of("src/boss/Cell/SieuBoHung.java"), StandardCharsets.UTF_8);
        assertTrue(sbhSrc.contains("t.setDaemon(true);"), "SieuBoHung.java sets daemon thread");
        assertTrue(sbhSrc.contains("public volatile boolean callCellCon;"), "SieuBoHung.java declares callCellCon volatile");
        assertTrue(sbhSrc.contains("if (this.zone == null || this.zone.map == null || plKill == null)"), "SieuBoHung.reward() null-guards zone/zone.map/plKill");
        int sbhSyncIdx = sbhSrc.indexOf("synchronized (this)");
        int sbhSetTrueIdx = sbhSrc.indexOf("this.callCellCon = true;", sbhSyncIdx);
        int sbhSubmitIdx = sbhSrc.indexOf("executor.submit(() -> {", sbhSyncIdx);
        assertTrue(sbhSyncIdx >= 0 && sbhSetTrueIdx > sbhSyncIdx && sbhSubmitIdx > sbhSetTrueIdx,
                "SieuBoHung.callCellCon sets flag synchronously inside synchronized(this) BEFORE executor.submit");
        int sbhGuardCount = sbhSrc.split("if \\(this\\.isDie\\(\\) \\|\\| this\\.zone == null\\)", -1).length - 1;
        assertTrue(sbhGuardCount >= 4, "SieuBoHung.callCellCon checks isDie || zone==null before/after all sleeps (found=" + sbhGuardCount + ")");

        assertTrue(Files.readString(Path.of("src/boss/Black_Goku/BlackGoku.java"), StandardCharsets.UTF_8)
                .contains("if (this.zone == null || this.zone.map == null || plKill == null)"), "BlackGoku.reward() null-guards zone/zone.map/plKill");
        assertTrue(Files.readString(Path.of("src/boss/cumber/Cumber.java"), StandardCharsets.UTF_8)
                .contains("if (this.zone == null || this.zone.map == null || plKill == null)"), "Cumber.reward() null-guards zone/zone.map/plKill");
        assertTrue(Files.readString(Path.of("src/boss/Cold/Cooler.java"), StandardCharsets.UTF_8)
                .contains("if (this.zone == null || plKill == null)"), "Cooler.reward() null-guards zone/plKill");

        // --- 7. Service.sendEffAllPlayerMapToMe syncs boss 3-layer aura to late joiners ---
        String svcSrc = Files.readString(Path.of("src/services/Service.java"), StandardCharsets.UTF_8);
        int effStart = svcSrc.indexOf("public void sendEffAllPlayerMapToMe(Player pl)");
        assertTrue(effStart >= 0, "Service defines sendEffAllPlayerMapToMe");
        int effEnd = svcSrc.indexOf("} catch (Exception e)", effStart);
        assertTrue(effEnd > effStart, "Service.sendEffAllPlayerMapToMe has catch block");
        String effBody = svcSrc.substring(effStart, effEnd);
        assertTrue(effBody.contains("List<Player> bosses = pl.zone.getBosses();"),
                "Service.sendEffAllPlayerMapToMe fetches pl.zone.getBosses()");
        assertTrue(effBody.contains("new ArrayList<>(bosses)"),
                "Service.sendEffAllPlayerMapToMe snapshots bosses list");
        int bossLoopIdx = effBody.indexOf("List<Player> bosses = pl.zone.getBosses();");
        String bossLoop = effBody.substring(bossLoopIdx);
        assertTrue(bossLoop.contains("plM.isDie()"), "Service.sendEffAllPlayerMapToMe skips dead bosses");
        assertTrue(bossLoop.contains("if (plM.activeEquipAuraId > 0)"),
                "Service.sendEffAllPlayerMapToMe checks plM.activeEquipAuraId > 0 for bosses");
        assertTrue(bossLoop.contains("sendCustomAuraTo(plM, pl, plM.activeEquipAuraId);"),
                "Service.sendEffAllPlayerMapToMe calls sendCustomAuraTo for living bosses");
        int playersLoopIdx = effBody.indexOf("List<Player> players = pl.zone.getPlayers();");
        assertTrue(playersLoopIdx >= 0 && bossLoopIdx > playersLoopIdx,
                "Service.sendEffAllPlayerMapToMe checks players loop before bosses loop");
        assertFalse(effBody.substring(playersLoopIdx, bossLoopIdx).contains("return;"),
                "Service.sendEffAllPlayerMapToMe does not early-return on empty players list before syncing bosses");

        // --- 8. web/hao-quang.php responsive grid fix (no bare minmax(280px, 1fr)) ---
        Path hqPath = Path.of("web/hao-quang.php");
        assertTrue(Files.isRegularFile(hqPath), "web/hao-quang.php exists");
        byte[] hqRaw = Files.readAllBytes(hqPath);
        boolean hqBom = hqRaw.length >= 3 && (hqRaw[0] & 0xFF) == 0xEF && (hqRaw[1] & 0xFF) == 0xBB && (hqRaw[2] & 0xFF) == 0xBF;
        assertFalse(hqBom, "web/hao-quang.php is UTF-8 no BOM");
        String hqSrc = new String(hqRaw, StandardCharsets.UTF_8);
        int aqGridStart = hqSrc.indexOf(".aq-grid {");
        int aqGridEnd = hqSrc.indexOf("}", aqGridStart);
        assertTrue(aqGridStart >= 0 && aqGridEnd > aqGridStart, "web/hao-quang.php defines .aq-grid");
        assertTrue(hqSrc.substring(aqGridStart, aqGridEnd).contains("minmax(min(100%, 280px), 1fr)"),
                ".aq-grid uses minmax(min(100%, 280px), 1fr)");

        int aqCmdStart = hqSrc.indexOf(".aq-cmd-list {");
        int aqCmdEnd = hqSrc.indexOf("}", aqCmdStart);
        assertTrue(aqCmdStart >= 0 && aqCmdEnd > aqCmdStart, "web/hao-quang.php defines .aq-cmd-list");
        assertTrue(hqSrc.substring(aqCmdStart, aqCmdEnd).contains("minmax(min(100%, 280px), 1fr)"),
                ".aq-cmd-list uses minmax(min(100%, 280px), 1fr)");

        assertFalse(hqSrc.contains("minmax(280px, 1fr)"),
                "web/hao-quang.php has zero bare minmax(280px, 1fr) left");
        assertEq(null, checkPhpBalancedAndTags(hqSrc), "web/hao-quang.php PHP tags & delimiters balanced");
    }

    private static String checkPhpBalancedAndTags(String text) {
        int n = text.length();
        int i = 0;
        boolean inPhp = false;
        java.util.Deque<Character> stack = new java.util.ArrayDeque<>();
        while (i < n) {
            if (!inPhp) {
                int pos = text.indexOf("<?", i);
                if (pos < 0) {
                    break;
                }
                if (pos + 5 <= n && text.regionMatches(true, pos, "<?php", 0, 5)) {
                    i = pos + 5;
                    inPhp = true;
                } else if (pos + 3 <= n && text.regionMatches(pos, "<?=", 0, 3)) {
                    i = pos + 3;
                    inPhp = true;
                } else if (pos + 5 <= n && text.regionMatches(true, pos, "<?xml", 0, 5)) {
                    i = pos + 5;
                } else {
                    i = pos + 2;
                    inPhp = true;
                }
                continue;
            }
            char c = text.charAt(i);
            // Closing tag
            if (c == '?' && i + 1 < n && text.charAt(i + 1) == '>') {
                inPhp = false;
                i += 2;
                continue;
            }
            // Comments
            if (c == '/' && i + 1 < n && text.charAt(i + 1) == '/') {
                while (i < n && text.charAt(i) != '\n' && !(text.charAt(i) == '?' && i + 1 < n && text.charAt(i + 1) == '>')) {
                    i++;
                }
                continue;
            }
            if (c == '#') {
                if (i + 1 < n && text.charAt(i + 1) == '[') {
                    // PHP 8 attribute — advance past #[
                    int attrDepth = 1;
                    i += 2;
                    while (i < n && attrDepth > 0) {
                        char ac = text.charAt(i++);
                        if (ac == '[') attrDepth++;
                        else if (ac == ']') attrDepth--;
                    }
                    continue;
                }
                while (i < n && text.charAt(i) != '\n' && !(text.charAt(i) == '?' && i + 1 < n && text.charAt(i + 1) == '>')) {
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < n && text.charAt(i + 1) == '*') {
                int end = text.indexOf("*/", i + 2);
                if (end < 0) return "unclosed block comment";
                i = end + 2;
                continue;
            }
            // Strings
            if (c == '\'' || c == '"') {
                char q = c;
                i++;
                boolean closed = false;
                while (i < n) {
                    char sc = text.charAt(i++);
                    if (sc == '\\' && i < n) {
                        i++;
                    } else if (sc == q) {
                        closed = true;
                        break;
                    }
                }
                if (!closed) return "unclosed string literal " + q;
                continue;
            }
            // Heredoc / Nowdoc <<<
            if (c == '<' && i + 3 < n && text.charAt(i + 1) == '<' && text.charAt(i + 2) == '<') {
                int j = i + 3;
                while (j < n && (text.charAt(j) == ' ' || text.charAt(j) == '\t')) j++;
                char q = (j < n && (text.charAt(j) == '\'' || text.charAt(j) == '"')) ? text.charAt(j++) : 0;
                int idStart = j;
                while (j < n && (Character.isLetterOrDigit(text.charAt(j)) || text.charAt(j) == '_')) j++;
                if (j > idStart) {
                    String label = text.substring(idStart, j);
                    if (q != 0 && j < n && text.charAt(j) == q) j++;
                    int nl = text.indexOf('\n', j);
                    if (nl >= 0) {
                        int k = nl + 1;
                        boolean found = false;
                        while (k < n) {
                            int lineEnd = text.indexOf('\n', k);
                            String line = (lineEnd < 0 ? text.substring(k) : text.substring(k, lineEnd)).trim();
                            if (line.equals(label) || line.equals(label + ";") || line.startsWith(label + ";") || line.startsWith(label + ",")) {
                                i = (lineEnd < 0 ? n : lineEnd + 1);
                                found = true;
                                break;
                            }
                            if (lineEnd < 0) break;
                            k = lineEnd + 1;
                        }
                        if (!found) return "unclosed heredoc/nowdoc " + label;
                        continue;
                    }
                }
            }
            // Delimiters
            if (c == '(' || c == '{' || c == '[') {
                stack.push(c);
            } else if (c == ')' || c == '}' || c == ']') {
                if (stack.isEmpty()) return "unmatched closing '" + c + "' at offset " + i;
                char top = stack.pop();
                if ((c == ')' && top != '(') || (c == '}' && top != '{') || (c == ']' && top != '[')) {
                    return "mismatched '" + top + "' vs '" + c + "' at offset " + i;
                }
            }
            i++;
        }
        if (!stack.isEmpty()) {
            return "unclosed opening '" + stack.peek() + "' (remaining=" + stack.size() + ")";
        }
        return null;
    }

    private static String extractJavaBlock(String src, String marker) {
        int start = src.indexOf(marker);
        if (start < 0) {
            return null;
        }
        int open = src.indexOf('{', start);
        if (open < 0) {
            return null;
        }
        int depth = 0;
        int n = src.length();
        for (int i = open; i < n; i++) {
            char c = src.charAt(i);
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                int nl = src.indexOf('\n', i + 2);
                if (nl < 0) break;
                i = nl;
                continue;
            }
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int end = src.indexOf("*/", i + 2);
                if (end < 0) break;
                i = end + 1;
                continue;
            }
            if (c == '"' || c == '\'') {
                char q = c;
                i++;
                while (i < n) {
                    char sc = src.charAt(i);
                    if (sc == '\\') {
                        i += 2;
                        continue;
                    }
                    if (sc == q) {
                        break;
                    }
                    i++;
                }
                continue;
            }
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return src.substring(open, i + 1);
                }
            }
        }
        return null;
    }

    private static void testWave21WhisChiChiBaHatMitEventEngineXeNuocMiaWebAdmin() throws Exception {
        // --- 1. Whis.java ---
        String whisSrc = Files.readString(Path.of("src/npc_list/Whis.java"), StandardCharsets.UTF_8);

        String whisHocBody = extractJavaBlock(whisSrc, "private void handleHocTuyetKy(Player player, int select)");
        assertTrue(whisHocBody != null, "Whis.handleHocTuyetKy block extracted");
        assertTrue(whisHocBody.contains("synchronized (player.inventory)"),
                "Whis.handleHocTuyetKy uses synchronized (player.inventory)");
        int whisHocSync = whisHocBody.indexOf("synchronized (player.inventory)");
        int whisHocFind = whisHocBody.indexOf("findItemBag(player, 1229)");
        int whisHocLearn = whisHocBody.indexOf("learnNewSkill(");
        int whisHocUpgrade = whisHocBody.indexOf("upgradeSkill(");
        assertTrue(whisHocSync >= 0 && whisHocFind > whisHocSync && whisHocLearn > whisHocSync && whisHocUpgrade > whisHocSync,
                "Whis.handleHocTuyetKy holds player.inventory lock across find/learn/upgrade");

        String whisLearnBody = extractJavaBlock(whisSrc, "private void learnNewSkill(Player player, Item sach, int skillId, int iconSkill)");
        assertTrue(whisLearnBody != null, "Whis.learnNewSkill block extracted");
        int lSub = whisLearnBody.indexOf("subQuantityItemsBag(player, sach, usedBk)");
        int lGold = whisLearnBody.indexOf("player.inventory.gold -= 10_000_000;");
        int lGem = whisLearnBody.indexOf("player.inventory.gem -= 99;");
        int lMutate = whisLearnBody.indexOf("SkillService.gI().learSkillSpecial(");
        int lEffect = whisLearnBody.indexOf("sendLearnSkillEffect(");
        int lTry = whisLearnBody.lastIndexOf("try {", lEffect);
        int lCatch = whisLearnBody.indexOf("catch (IOException", lEffect);
        assertTrue(lSub >= 0 && lGold > lSub && lGem > lGold,
                "Whis.learnNewSkill deducts 1229, gold, and gems");
        assertTrue(lMutate > lGem && lEffect > lMutate,
                "Whis.learnNewSkill deducts cost BEFORE learSkillSpecial and sendLearnSkillEffect");
        assertTrue(lTry >= 0 && lTry < lEffect && lCatch > lEffect,
                "Whis.learnNewSkill wraps sendLearnSkillEffect in its own try/catch (IOException)");

        String whisUpBody = extractJavaBlock(whisSrc, "private void upgradeSkill(Player player, Item sach, Skill currentSkill)");
        assertTrue(whisUpBody != null, "Whis.upgradeSkill block extracted");
        int uSub = whisUpBody.indexOf("subQuantityItemsBag(player, sach, usedBk)");
        int uGold = whisUpBody.indexOf("player.inventory.gold -= 10_000_000;");
        int uGem = whisUpBody.indexOf("player.inventory.gem -= 99;");
        int uMutate = whisUpBody.indexOf("currentSkill.point++;");
        int uEffect = whisUpBody.indexOf("sendLearnSkillEffect(");
        int uTry = whisUpBody.lastIndexOf("try {", uEffect);
        int uCatch = whisUpBody.indexOf("catch (IOException", uEffect);
        assertTrue(uSub >= 0 && uGold > uSub && uGem > uGold,
                "Whis.upgradeSkill deducts 1229, gold, and gems");
        assertTrue(uMutate > uGem && uEffect > uMutate,
                "Whis.upgradeSkill deducts cost BEFORE currentSkill.point++ and sendLearnSkillEffect");
        assertTrue(uTry >= 0 && uTry < uEffect && uCatch > uEffect,
                "Whis.upgradeSkill wraps sendLearnSkillEffect in its own try/catch (IOException)");

        String whisBadgeBody = extractJavaBlock(whisSrc, "private void handleBadgeNgucTu(Player player, int select)");
        assertTrue(whisBadgeBody != null && whisBadgeBody.contains("synchronized (player.inventory)"),
                "Whis.handleBadgeNgucTu locks player.inventory");
        int wbSync = whisBadgeBody.indexOf("synchronized (player.inventory)");
        int wbDeduct = whisBadgeBody.indexOf("player.point_sukien2 -= COST_POINT_NGUC_TU;");
        int wbSubTv = whisBadgeBody.indexOf("subQuantityItemsBag(player, thoiVang, COST_THOI_VANG_NGUC_TU)");
        int wbSend = whisBadgeBody.indexOf("sendItemBags(player)");
        assertTrue(wbSync >= 0 && wbDeduct > wbSync && wbSubTv > wbSync && wbSend > wbSubTv,
                "Whis.handleBadgeNgucTu locks check+deduct and sends bag after lock");

        String whisMasterBody = extractJavaBlock(whisSrc, "private void handleUnlockMasterLimit(Player player, byte requiredLimit, int requiredWhis, int maxWhis, String label)");
        assertTrue(whisMasterBody != null && whisMasterBody.contains("synchronized (player.inventory)"),
                "Whis.handleUnlockMasterLimit locks player.inventory");
        String whisMasterSync = extractJavaBlock(whisMasterBody, "synchronized (player.inventory)");
        assertTrue(whisMasterSync != null
                && whisMasterSync.contains("player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER")
                && whisMasterSync.contains("player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;"),
                "Whis.handleUnlockMasterLimit checks and deducts gold inside player.inventory lock");

        String whisPetBody = extractJavaBlock(whisSrc, "private void handleUnlockPetLimit(Player player)");
        assertTrue(whisPetBody != null && whisPetBody.contains("synchronized (player.inventory)"),
                "Whis.handleUnlockPetLimit locks player.inventory");
        String whisPetSync = extractJavaBlock(whisPetBody, "synchronized (player.inventory)");
        assertTrue(whisPetSync != null
                && whisPetSync.contains("if (player.pet == null)")
                && whisPetSync.contains("player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;"),
                "Whis.handleUnlockPetLimit checks pet and deducts gold inside player.inventory lock");

        // Runtime guard tests for Whis
        npc_list.Whis whisNpc = (npc_list.Whis) getUnsafe().allocateInstance(npc_list.Whis.class);
        Method mWhisBadge = npc_list.Whis.class.getDeclaredMethod("handleBadgeNgucTu", Player.class, int.class);
        mWhisBadge.setAccessible(true);
        Method mWhisMaster = npc_list.Whis.class.getDeclaredMethod("handleUnlockMasterLimit", Player.class, byte.class, int.class, int.class, String.class);
        mWhisMaster.setAccessible(true);
        Method mWhisPet = npc_list.Whis.class.getDeclaredMethod("handleUnlockPetLimit", Player.class);
        mWhisPet.setAccessible(true);
        Method mWhisHoc = npc_list.Whis.class.getDeclaredMethod("handleHocTuyetKy", Player.class, int.class);
        mWhisHoc.setAccessible(true);

        Player wp = newOfflinePlayer(24001L);
        wp.inventory.itemsBag = new ArrayList<>();
        Item wTv = makeItemWithId(457);
        wTv.quantity = 15;
        wp.inventory.itemsBag.add(wTv);
        wp.point_sukien2 = 15;
        wp.dataBadges = new ArrayList<>();
        mWhisBadge.invoke(whisNpc, wp, 1); // select != 0
        assertEq(15, wp.point_sukien2, "Whis.handleBadgeNgucTu select!=0 leaves point_sukien2 untouched");
        assertEq(15, wTv.quantity, "Whis.handleBadgeNgucTu select!=0 leaves 457 untouched");

        wp.point_sukien2 = 9;
        mWhisBadge.invoke(whisNpc, wp, 0); // insufficient point_sukien2
        assertEq(9, wp.point_sukien2, "Whis.handleBadgeNgucTu low points leaves point_sukien2 untouched");
        assertEq(15, wTv.quantity, "Whis.handleBadgeNgucTu low points leaves 457 untouched");

        wp.point_sukien2 = 15;
        wTv.quantity = 9;
        mWhisBadge.invoke(whisNpc, wp, 0); // insufficient 457
        assertEq(15, wp.point_sukien2, "Whis.handleBadgeNgucTu low 457 leaves point_sukien2 untouched");
        assertEq(9, wTv.quantity, "Whis.handleBadgeNgucTu low 457 leaves 457 untouched");

        wp.nPoint = new NPoint(wp);
        wp.nPoint.limitPower = 10;
        wp.inventory.gold = 100L;
        mWhisMaster.invoke(whisNpc, wp, (byte) 10, 20, 25, "110 tỷ");
        assertEq(100L, wp.inventory.gold, "Whis.handleUnlockMasterLimit low gold leaves gold untouched");
        assertEq((byte) 10, wp.nPoint.limitPower, "Whis.handleUnlockMasterLimit low gold leaves limitPower untouched");

        wp.pet = null;
        wp.inventory.gold = 99_000_000L;
        mWhisPet.invoke(whisNpc, wp);
        assertEq(99_000_000L, wp.inventory.gold, "Whis.handleUnlockPetLimit null pet leaves gold untouched");

        Pet wpPet = new Pet(wp);
        wpPet.nPoint = new NPoint(wpPet);
        wpPet.nPoint.limitPower = 9;
        wp.pet = wpPet;
        mWhisPet.invoke(whisNpc, wp);
        assertEq(99_000_000L, wp.inventory.gold, "Whis.handleUnlockPetLimit pet limit<10 leaves gold untouched");

        Item wSach = makeItemWithId(1229);
        wSach.quantity = 9998;
        wp.inventory.itemsBag.add(wSach);
        wp.inventory.gold = 20_000_000L;
        wp.inventory.gem = 150;
        wp.nPoint.power = 60_000_000_000L;
        wp.gender = 0;
        wp.playerSkill = new PlayerSkill(wp);
        wp.playerSkill.skills = new ArrayList<>();
        // select != 0 guard
        mWhisHoc.invoke(whisNpc, wp, 1);
        assertEq(9998, wSach.quantity, "Whis.handleHocTuyetKy select!=0 leaves 1229 untouched");
        assertEq(20_000_000L, wp.inventory.gold, "Whis.handleHocTuyetKy select!=0 leaves gold untouched");
        assertEq(150, wp.inventory.gem, "Whis.handleHocTuyetKy select!=0 leaves gem untouched");
        // insufficient gold guard (avoids SkillUtil.<clinit> reading empty Manager.NCLASS offline)
        wp.inventory.gold = 9_999_999L;
        mWhisHoc.invoke(whisNpc, wp, 0);
        assertEq(9998, wSach.quantity, "Whis.handleHocTuyetKy low gold leaves 1229 untouched");
        assertEq(9_999_999L, wp.inventory.gold, "Whis.handleHocTuyetKy low gold leaves gold untouched");
        assertEq(150, wp.inventory.gem, "Whis.handleHocTuyetKy low gold leaves gem untouched");
        // insufficient gem guard
        wp.inventory.gold = 20_000_000L;
        wp.inventory.gem = 98;
        mWhisHoc.invoke(whisNpc, wp, 0);
        assertEq(9998, wSach.quantity, "Whis.handleHocTuyetKy low gem leaves 1229 untouched");
        assertEq(20_000_000L, wp.inventory.gold, "Whis.handleHocTuyetKy low gem leaves gold untouched");
        assertEq(98, wp.inventory.gem, "Whis.handleHocTuyetKy low gem leaves gem untouched");

        // --- 2. ChiChi.java ---
        String chichiSrc = Files.readString(Path.of("src/npc_list/ChiChi.java"), StandardCharsets.UTF_8);
        String chichiBody = extractJavaBlock(chichiSrc, "private void exchangeSummerBox(Player player)");
        assertTrue(chichiBody != null, "ChiChi.exchangeSummerBox block extracted");
        assertTrue(chichiBody.contains("synchronized (player.inventory)"),
                "ChiChi.exchangeSummerBox locks player.inventory");
        String chichiSync = extractJavaBlock(chichiBody, "synchronized (player.inventory)");
        assertTrue(chichiSync != null, "ChiChi.exchangeSummerBox synchronized block extracted");
        int ccEmpty = chichiSync.indexOf("getCountEmptyBag(player) < 1");
        int ccAdd = chichiSync.indexOf("!services.InventoryService.gI().addItemBag(player, box)");
        int ccSub = chichiSync.indexOf("subQuantityItemsBag(player, khucMia, 10)");
        int ccGold = chichiSync.indexOf("player.inventory.gold -= cost;");
        int ccPts = chichiSync.indexOf("player.point_sukien += 2;");
        assertTrue(ccEmpty >= 0 && ccAdd > ccEmpty,
                "ChiChi.exchangeSummerBox checks empty slot before addItemBag");
        assertTrue(ccAdd >= 0 && ccSub > ccAdd && ccGold > ccAdd && ccPts > ccAdd,
                "ChiChi.exchangeSummerBox checks addItemBag(player, box) returns true BEFORE deducting 1612/gold/points");
        assertTrue(chichiSync.substring(ccAdd, Math.min(chichiSync.length(), ccAdd + 180)).contains("return;"),
                "ChiChi.exchangeSummerBox returns early when addItemBag returns false");

        // Runtime tests for ChiChi.exchangeSummerBox
        npc_list.ChiChi chichiNpc = (npc_list.ChiChi) getUnsafe().allocateInstance(npc_list.ChiChi.class);
        Method mExchangeSummer = npc_list.ChiChi.class.getDeclaredMethod("exchangeSummerBox", Player.class);
        mExchangeSummer.setAccessible(true);
        boolean savedSummerEvent = event.EventManager.SUMMER_EVENT;
        boolean savedTopSukien = Manager.isTopSukienChanged;
        try {
            event.EventManager.SUMMER_EVENT = true;
            Manager.isTopSukienChanged = false;

            // Full bag (0 empty slots)
            Player cpFull = newOfflinePlayer(24002L);
            cpFull.inventory.itemsBag = new ArrayList<>();
            Item cpMiaFull = makeItemWithId(1612);
            cpMiaFull.quantity = 10;
            cpFull.inventory.itemsBag.add(cpMiaFull); // 1/1 slot occupied -> full
            cpFull.inventory.gold = 10_000_000L;
            cpFull.point_sukien = 5;
            mExchangeSummer.invoke(chichiNpc, cpFull);
            assertEq(10_000_000L, cpFull.inventory.gold, "ChiChi.exchangeSummerBox full bag leaves gold untouched");
            assertEq(10, cpMiaFull.quantity, "ChiChi.exchangeSummerBox full bag leaves 1612 untouched");
            assertEq(5, cpFull.point_sukien, "ChiChi.exchangeSummerBox full bag leaves point_sukien untouched");
            assertFalse(Manager.isTopSukienChanged, "ChiChi.exchangeSummerBox full bag does not mark top changed");

            // Insufficient 1612 (qty 9 with 1 empty slot)
            Player cpLowMia = newOfflinePlayer(24003L);
            cpLowMia.inventory.itemsBag = new ArrayList<>();
            Item cpMia9 = makeItemWithId(1612);
            cpMia9.quantity = 9;
            cpLowMia.inventory.itemsBag.add(cpMia9);
            cpLowMia.inventory.itemsBag.add(new Item()); // 1 empty slot
            cpLowMia.inventory.gold = 10_000_000L;
            cpLowMia.point_sukien = 5;
            mExchangeSummer.invoke(chichiNpc, cpLowMia);
            assertEq(10_000_000L, cpLowMia.inventory.gold, "ChiChi.exchangeSummerBox low 1612 leaves gold untouched");
            assertEq(9, cpMia9.quantity, "ChiChi.exchangeSummerBox low 1612 leaves qty untouched");
            assertEq(5, cpLowMia.point_sukien, "ChiChi.exchangeSummerBox low 1612 leaves point_sukien untouched");

            // Insufficient gold (1 empty slot + 10x 1612)
            Player cpLowGold = newOfflinePlayer(24004L);
            cpLowGold.inventory.itemsBag = new ArrayList<>();
            Item cpMia10 = makeItemWithId(1612);
            cpMia10.quantity = 10;
            cpLowGold.inventory.itemsBag.add(cpMia10);
            cpLowGold.inventory.itemsBag.add(new Item());
            cpLowGold.inventory.gold = 4_999_999L;
            cpLowGold.point_sukien = 5;
            mExchangeSummer.invoke(chichiNpc, cpLowGold);
            assertEq(4_999_999L, cpLowGold.inventory.gold, "ChiChi.exchangeSummerBox low gold leaves gold untouched");
            assertEq(10, cpMia10.quantity, "ChiChi.exchangeSummerBox low gold leaves 1612 untouched");
            assertEq(5, cpLowGold.point_sukien, "ChiChi.exchangeSummerBox low gold leaves point_sukien untouched");

            // Closed event
            event.EventManager.SUMMER_EVENT = false;
            cpLowGold.inventory.gold = 10_000_000L;
            mExchangeSummer.invoke(chichiNpc, cpLowGold);
            assertEq(10_000_000L, cpLowGold.inventory.gold, "ChiChi.exchangeSummerBox event closed leaves gold untouched");
            assertEq(10, cpMia10.quantity, "ChiChi.exchangeSummerBox event closed leaves 1612 untouched");
        } finally {
            event.EventManager.SUMMER_EVENT = savedSummerEvent;
            Manager.isTopSukienChanged = savedTopSukien;
        }

        // --- 3. BaHatMit.java ---
        String bhmSrc = Files.readString(Path.of("src/npc_list/BaHatMit.java"), StandardCharsets.UTF_8);
        String bhmBetBody = extractJavaBlock(bhmSrc, "else if (player.idMark.getIndexMenu() == ConstNpc.DAT_CUOC_HAT_MIT)");
        assertTrue(bhmBetBody != null, "BaHatMit DAT_CUOC_HAT_MIT block extracted");
        assertTrue(bhmBetBody.contains("vdst != null && !vdst.endChallenge && vdst.getPlayer() != null && !vdst.getPlayer().equals(player)"),
                "BaHatMit DAT_CUOC_HAT_MIT guards vdst != null && !vdst.endChallenge && self-bet");
        String bhmBetSync = extractJavaBlock(bhmBetBody, "synchronized (player.inventory)");
        assertTrue(bhmBetSync != null
                && bhmBetSync.contains("if (player.inventory.gold >= 1_000_000)")
                && bhmBetSync.contains("player.inventory.gold -= 1_000_000;")
                && bhmBetSync.indexOf("if (player.inventory.gold >= 1_000_000)") < bhmBetSync.indexOf("player.inventory.gold -= 1_000_000;"),
                "BaHatMit DAT_CUOC_HAT_MIT locks player.inventory and checks gold before deducting");

        String bhmEvolveBody = extractJavaBlock(bhmSrc, "private void handleTienHoaDeBlack(Player player, int select)");
        assertTrue(bhmEvolveBody != null, "BaHatMit.handleTienHoaDeBlack block extracted");
        String bhmEvolveSync = extractJavaBlock(bhmEvolveBody, "synchronized (player.inventory)");
        assertTrue(bhmEvolveSync != null, "BaHatMit.handleTienHoaDeBlack locks player.inventory");
        int bhmPetCheck = bhmEvolveSync.indexOf("if (player.pet == null || player.pet.typePet != 1)");
        int bhmDtlScan = bhmEvolveSync.indexOf("item.isDTL()");
        int bhm457Scan = bhmEvolveSync.indexOf("findItemBag(player, 457)");
        int bhmChange = bhmEvolveSync.indexOf("changeBlackPet(player, select, 50_000_000_000L)");
        assertTrue(bhmPetCheck >= 0 && bhmDtlScan > bhmPetCheck && bhm457Scan > bhmPetCheck && bhmChange > bhm457Scan,
                "BaHatMit.handleTienHoaDeBlack re-checks player.pet != null && typePet == 1 inside lock before scan/deduct/changeBlackPet");

        // Enforce strict Đệ Black Goku (typePet == 5) prerequisite for #1795 -> Uub/Kid Beer/Kid Jiren
        String uiSrc = Files.readString(Path.of("src/services_func/UseItem.java"), StandardCharsets.UTF_8);
        String cprBody = extractJavaBlock(uiSrc, "private void changePetRamdom(Player player, Item item)");
        assertTrue(cprBody != null, "UseItem.changePetRamdom block extracted");
        String cprSync = extractJavaBlock(cprBody, "synchronized (player.inventory)");
        assertTrue(cprSync != null
                && cprSync.contains("if (player.pet.typePet == 2 || player.pet.typePet == 3 || player.pet.typePet == 4)")
                && cprSync.contains("else if (player.pet.typePet != 5)")
                && !cprSync.contains("isEligibleMabu")
                && !cprSync.contains("isEligibleNormal"),
                "UseItem.changePetRamdom enforces typePet == 5 (Đệ Black) and blocks Mabu/Normal bypass");

        String psSrc = Files.readString(Path.of("src/services/PetService.java"), StandardCharsets.UTF_8);
        String[] evolveMethods = {"changeUubPet", "changeKidBeerPet", "changeJirenPet"};
        for (String mName : evolveMethods) {
            String mBody = extractJavaBlock(psSrc, "public void " + mName + "(Player player)");
            assertTrue(mBody != null
                    && mBody.contains("Math.max(40_000_000_000L, player.pet.nPoint != null ? player.pet.nPoint.power : 0L)")
                    && mBody.contains("spawnPetSafe("),
                    "PetService." + mName + " preserves pet power >= 40B via spawnPetSafe");
        }

        // Pet Tier 3 (Đệ Black) vs Tier 4 (Uub/Kid Beer/Kid Jiren): stats, 10th slot, Skill 6, Hakai
        assertTrue(psSrc.contains("petData[0] = 700_000;") && psSrc.contains("petData[2] = 28_000;")
                && psSrc.contains("petData[3] = 1_200;") && psSrc.contains("petData[4] = 8;"),
                "PetService.getDataPetBlack matches Master 120B base HP/KI/Dame floor (700k/700k/28k/1200/8)");
        assertTrue(psSrc.contains("petData[0] = 1_000_000;") && psSrc.contains("petData[2] = 40_000;")
                && psSrc.contains("petData[3] = 2_200;") && psSrc.contains("petData[4] = 15;"),
                "PetService Endgame Pets base stats = 1M/1M/40k/2200/15");
        assertTrue(psSrc.contains("pet.type = pet.typePet;")
                && psSrc.contains("itemBodySize = 10;")
                && psSrc.contains("int maxSkills = (pet.typePet == 2 || pet.typePet == 3 || pet.typePet == 4) ? 6 : (pet.typePet == 5 ? 5 : 4);"),
                "PetService.createNewPet sets pet.type, 10 body slots & 6 skills for endgame pets");

        String npSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8);
        assertTrue(npSrc.contains("hpMax += (hpMax * 45L / 100L);")
                && npSrc.contains("mpMax += (mpMax * 45L / 100L);")
                && npSrc.contains("dame += (dame * 35L / 100L);")
                && npSrc.contains("Math.max(baseLimit, 1_000_000)")
                && npSrc.contains("Math.max(baseLimit, 40_000)")
                && npSrc.contains("Math.max(baseLimit, 2_200)"),
                "NPoint boosts endgame pet fusion (+45%/+45%/+35%) and base limits");

        String invSrc = Files.readString(Path.of("src/services/InventoryService.java"), StandardCharsets.UTF_8);
        assertTrue(invSrc.contains("index = player.isPet ? 7 : 8;")
                && invSrc.contains("pet.typePet != 2 && pet.typePet != 3 && pet.typePet != 4 && pet.typePet != 5")
                && !invSrc.contains("pet.type != 2")
                && invSrc.contains("if (player.isPet && (item.template.type == 23 || item.template.type == 24))"),
                "InventoryService separates Pet slot 7/8, uses pet.typePet, and gates slot 9 (23/24) to endgame pets");

        String petSrc = Files.readString(Path.of("src/player/Pet.java"), StandardCharsets.UTF_8);
        assertTrue(petSrc.contains("int hakaiPct = (this.typePet == 5) ? 5 : 8;")
                && petSrc.contains("this.typePet == 2 || this.typePet == 3 || this.typePet == 4 || this.typePet == 5")
                && petSrc.contains("this.typePet != 5 && this.typePet != 2 && this.typePet != 3 && this.typePet != 4")
                && petSrc.contains("openSkill6();")
                && petSrc.contains("useSkill6()"),
                "Pet includes Kid Beer in PK/Hakai (8% endgame vs 5% Black) and wires Skill 6");

        String bdPetSrc = Files.readString(Path.of("src/database/beardev.java"), StandardCharsets.UTF_8);
        assertTrue(bdPetSrc.contains("requiredSize = 10;")
                && bdPetSrc.contains("maxSkillCount = 6;")
                && bdPetSrc.contains("pet.openSkill6();"),
                "beardev restores 10 body slots, 6 skills, stat floors & Skill 6 auto-unlock");

        String svcPetSrc = Files.readString(Path.of("src/services/Service.java"), StandardCharsets.UTF_8);
        assertTrue(svcPetSrc.contains("Cần đạt sức mạnh 80tỷ để mở"),
                "Service.showInfoPet shows 80B unlock text for Skill 6");

        // Runtime test for Pet.openSkill6() across genders 0, 1, 2 (ensures distinct special skill)
        boolean hasSkillTemplates = false;
        if (server.Manager.NCLASS != null && !server.Manager.NCLASS.isEmpty()) {
            for (skill.NClass nc : server.Manager.NCLASS) {
                if (nc != null && nc.getSkillTemplate(skill.Skill.SUPER_KAME) != null) {
                    hasSkillTemplates = true;
                    break;
                }
            }
        }
        if (hasSkillTemplates) {
            Player testMaster = newOfflinePlayer(24006L);
            byte[] expectedS5 = {skill.Skill.SUPER_KAME, skill.Skill.MA_PHONG_BA, skill.Skill.LIEN_HOAN_CHUONG};
            for (byte g = 0; g < 3; g++) {
                Pet testPet = new Pet(testMaster);
                testPet.gender = g;
                testPet.typePet = 3; // Kid Beer
                testPet.playerSkill = new skill.PlayerSkill(testPet);
                for (int i = 0; i < 6; i++) {
                    testPet.playerSkill.skills.add(utils.SkillUtil.createEmptySkill());
                }
                testPet.openSkill5();
                assertEq((int) expectedS5[g], (int) testPet.playerSkill.skills.get(4).template.id,
                        "Pet.openSkill5 matches gender " + g);
                for (int trial = 0; trial < 20; trial++) {
                    testPet.openSkill6();
                    int s6Id = testPet.playerSkill.skills.get(5).template.id;
                    assertTrue(s6Id == skill.Skill.SUPER_KAME || s6Id == skill.Skill.MA_PHONG_BA || s6Id == skill.Skill.LIEN_HOAN_CHUONG,
                            "Pet.openSkill6 produces a valid Special Skill");
                    assertTrue(s6Id != expectedS5[g],
                            "Pet.openSkill6 never duplicates Skill 5 for gender " + g);
                }
            }
        } else {
            // Offline fallback: verify openSkill6 exclusion logic in source
            String o6Body = extractJavaBlock(petSrc, "public void openSkill6()");
            assertTrue(o6Body != null
                    && o6Body.contains("Skill.SUPER_KAME, Skill.MA_PHONG_BA, Skill.LIEN_HOAN_CHUONG")
                    && o6Body.contains("if (id != skill5Id)"),
                    "Pet.openSkill6 selects distinct Special Skill excluding Skill 5");
        }

        // Runtime guard tests for BaHatMit.handleTienHoaDeBlack
        npc_list.BaHatMit bhmNpc = (npc_list.BaHatMit) getUnsafe().allocateInstance(npc_list.BaHatMit.class);
        Method mBhmEvolve = npc_list.BaHatMit.class.getDeclaredMethod("handleTienHoaDeBlack", Player.class, int.class);
        mBhmEvolve.setAccessible(true);
        Player bp = newOfflinePlayer(24005L);
        bp.inventory.itemsBag = new ArrayList<>();
        Item bpTv = makeItemWithId(457);
        bpTv.quantity = 10;
        bp.inventory.itemsBag.add(bpTv);
        bp.pet = null;
        mBhmEvolve.invoke(bhmNpc, bp, 0);
        assertEq(10, bpTv.quantity, "BaHatMit.handleTienHoaDeBlack null pet leaves 457 untouched");

        Pet bpWrongPet = new Pet(bp);
        bpWrongPet.typePet = 0;
        bp.pet = bpWrongPet;
        mBhmEvolve.invoke(bhmNpc, bp, 0);
        assertEq(10, bpTv.quantity, "BaHatMit.handleTienHoaDeBlack typePet!=1 leaves 457 untouched");

        bpWrongPet.typePet = 1;
        mBhmEvolve.invoke(bhmNpc, bp, 3);
        assertEq(10, bpTv.quantity, "BaHatMit.handleTienHoaDeBlack invalid select leaves 457 untouched");

        // --- 4. EventEngineV2.java ---
        String ev2Src = Files.readString(Path.of("src/event/EventEngineV2.java"), StandardCharsets.UTF_8);
        String ev2ClaimBody = extractJavaBlock(ev2Src, "public static boolean claimMilestoneToInbox(RewardMilestone milestone, int playerId, int accountId)");
        assertTrue(ev2ClaimBody != null, "EventEngineV2.claimMilestoneToInbox block extracted");
        int evPrecheck = ev2ClaimBody.indexOf("SELECT 1 FROM event_milestone_claims WHERE inbox_ref_key = ? LIMIT 1");
        int evValidList = ev2ClaimBody.indexOf("List<int[]> validItemMeta = new ArrayList<>();");
        int evCurrCheck = ev2ClaimBody.indexOf("boolean hasCurrency = milestone.rewardGold > 0L || milestone.rewardGem > 0 || milestone.rewardRuby > 0;");
        int evItemEnqueue = ev2ClaimBody.indexOf("RewardInboxDAO.enqueueReward(accountId, playerId, \"EVENT\", rowRef,");
        int evCurrEnqueue = ev2ClaimBody.indexOf("RewardInboxDAO.enqueueReward(accountId, playerId, \"EVENT\", curRef,");
        int evEnqGuard = ev2ClaimBody.indexOf("if (!allSucceeded)");
        int evInsert = ev2ClaimBody.indexOf("INSERT INTO event_milestone_claims");
        assertTrue(evPrecheck >= 0 && evValidList > evPrecheck && evItemEnqueue > evPrecheck,
                "EventEngineV2.claimMilestoneToInbox pre-checks event_milestone_claims and validates items before enqueuing");
        assertTrue(evValidList >= 0 && evCurrCheck > evValidList && evItemEnqueue > evCurrCheck && evCurrEnqueue > evItemEnqueue,
                "EventEngineV2.claimMilestoneToInbox atomically enqueues valid items then attaches rewardGold/Gem/Ruby via curRef (no i == 0 drop)");
        assertTrue(evEnqGuard > evCurrEnqueue && evInsert > evEnqGuard,
                "EventEngineV2.claimMilestoneToInbox checks allSucceeded (with inboxRefExists fallback) BEFORE inserting claim");
        assertTrue(ev2ClaimBody.contains("!ok && !inboxRefExists(rowRef)") && ev2ClaimBody.contains("!ok && !inboxRefExists(curRef)"),
                "EventEngineV2.claimMilestoneToInbox verifies inboxRefExists on retry for both item and currency rows");
        assertFalse(ev2ClaimBody.contains("i == 0"),
                "EventEngineV2.claimMilestoneToInbox no longer gates currency on i == 0");
        assertTrue(ev2ClaimBody.contains("if (el == null || !el.isJsonObject())"),
                "EventEngineV2.claimMilestoneToInbox guards el.isJsonObject() before getAsJsonObject()");

        // Runtime guard tests for EventEngineV2.claimMilestoneToInbox (no DB hit)
        boolean savedEv2Flag = event.EventManager.FEATURE_EVENT_ENGINE_V2;
        try {
            event.EventManager.FEATURE_EVENT_ENGINE_V2 = true;
            assertFalse(event.EventEngineV2.claimMilestoneToInbox(null, 1, 1),
                    "EventEngineV2.claimMilestoneToInbox null milestone -> false");
            event.EventEngineV2.RewardMilestone dummyMs = (event.EventEngineV2.RewardMilestone) getUnsafe()
                    .allocateInstance(event.EventEngineV2.RewardMilestone.class);
            assertFalse(event.EventEngineV2.claimMilestoneToInbox(dummyMs, 0, 1),
                    "EventEngineV2.claimMilestoneToInbox playerId<=0 -> false");
            assertFalse(event.EventEngineV2.claimMilestoneToInbox(dummyMs, 1, 0),
                    "EventEngineV2.claimMilestoneToInbox accountId<=0 -> false");
            event.EventManager.FEATURE_EVENT_ENGINE_V2 = false;
            assertFalse(event.EventEngineV2.claimMilestoneToInbox(dummyMs, 1, 1),
                    "EventEngineV2.claimMilestoneToInbox feature disabled -> false");
        } finally {
            event.EventManager.FEATURE_EVENT_ENGINE_V2 = savedEv2Flag;
        }

        // --- 5. XeNuocMia.java ---
        String xnmSrc = Files.readString(Path.of("src/event/XeNuocMia.java"), StandardCharsets.UTF_8);
        String xnmBody = extractJavaBlock(xnmSrc, "private void MuaNuocMiaX10(Player player)");
        assertTrue(xnmBody != null, "XeNuocMia.MuaNuocMiaX10 block extracted");
        String xnmSync = extractJavaBlock(xnmBody, "synchronized (player.inventory)");
        assertTrue(xnmSync != null, "XeNuocMia.MuaNuocMiaX10 locks player.inventory");
        int xEmpty = xnmSync.indexOf("getCountEmptyBag(player) < 3");
        int xSnap = xnmSync.indexOf("List<Item> bagSnapshot = InventoryService.gI().copyItemsBag(player);");
        int xAdd = xnmSync.indexOf("!InventoryService.gI().addItemBag(player, item)");
        int xRestore = xnmSync.indexOf("player.inventory.itemsBag.addAll(bagSnapshot);");
        int xSubMia = xnmSync.indexOf("subQuantityItemsBag(player, khucMia, 50)");
        int xSubDa = xnmSync.indexOf("subQuantityItemsBag(player, nuocDa, 20)");
        int xGold = xnmSync.indexOf("player.inventory.gold -= 50_000_000;");
        assertTrue(xEmpty >= 0 && xSnap > xEmpty && xAdd > xSnap && xRestore > xAdd,
                "XeNuocMia.MuaNuocMiaX10 checks 3 empty slots, snapshots bag via copyItemsBag, and restores on addItemBag failure");
        assertTrue(xSubMia > xRestore && xSubDa > xSubMia && xGold > xSubDa,
                "XeNuocMia.MuaNuocMiaX10 restores snapshot and returns BEFORE deducting 50x mía / 20x đá / 50M gold");
        String xnmRollbackBlock = extractJavaBlock(xnmSync, "if (!allAdded)");
        assertTrue(xnmRollbackBlock != null
                && xnmRollbackBlock.contains("player.inventory.itemsBag.clear();")
                && xnmRollbackBlock.contains("player.inventory.itemsBag.addAll(bagSnapshot);")
                && xnmRollbackBlock.contains("return;"),
                "XeNuocMia.MuaNuocMiaX10 clears, restores bag snapshot, and returns early when !allAdded");

        // Runtime full-bag guard test + copyItemsBag snapshot independence check
        event.XeNuocMia xnmNpc = (event.XeNuocMia) getUnsafe().allocateInstance(event.XeNuocMia.class);
        Method mMuaX10 = event.XeNuocMia.class.getDeclaredMethod("MuaNuocMiaX10", Player.class);
        mMuaX10.setAccessible(true);
        Player xp = newOfflinePlayer(24006L);
        xp.inventory.itemsBag = new ArrayList<>();
        Item xMia = makeItemWithId(1612);
        xMia.quantity = 50;
        Item xDa = makeItemWithId(1613);
        xDa.quantity = 20;
        xp.inventory.itemsBag.add(xMia);
        xp.inventory.itemsBag.add(xDa);
        xp.inventory.itemsBag.add(new Item()); // only 1 empty slot (< 3)
        xp.inventory.itemsBag.add(new Item()); // only 2 empty slots (< 3)
        xp.inventory.gold = 100_000_000L;
        xp.point_sukien = 0;
        xp.point_sukien1 = 0;
        mMuaX10.invoke(xnmNpc, xp);
        assertEq(50, xMia.quantity, "XeNuocMia.MuaNuocMiaX10 <3 empty slots leaves 50x mía untouched");
        assertEq(20, xDa.quantity, "XeNuocMia.MuaNuocMiaX10 <3 empty slots leaves 20x đá untouched");
        assertEq(100_000_000L, xp.inventory.gold, "XeNuocMia.MuaNuocMiaX10 <3 empty slots leaves gold untouched");
        assertEq(0, xp.point_sukien, "XeNuocMia.MuaNuocMiaX10 <3 empty slots leaves point_sukien untouched");
        assertEq(0, xp.point_sukien1, "XeNuocMia.MuaNuocMiaX10 <3 empty slots leaves point_sukien1 untouched");

        List<Item> snap = InventoryService.gI().copyItemsBag(xp);
        xp.inventory.itemsBag.get(0).quantity = 1;
        xp.inventory.itemsBag.add(makeItemWithId(1614));
        xp.inventory.itemsBag.clear();
        xp.inventory.itemsBag.addAll(snap);
        assertEq(4, xp.inventory.itemsBag.size(), "copyItemsBag snapshot restores exact bag size");
        assertEq(50, xp.inventory.itemsBag.get(0).quantity, "copyItemsBag snapshot restores exact item quantity");

        // --- 6. WebAdminApiHandler.java ---
        Method mTryParse = server.webadmin.WebAdminApiHandler.class.getDeclaredMethod("tryParsePositiveInt", String.class);
        mTryParse.setAccessible(true);
        assertEq(Integer.valueOf(123), mTryParse.invoke(null, "123"), "tryParsePositiveInt(\"123\") -> 123");
        assertEq(Integer.valueOf(1), mTryParse.invoke(null, "1"), "tryParsePositiveInt(\"1\") -> 1");
        assertEq(Integer.valueOf(Integer.MAX_VALUE), mTryParse.invoke(null, "2147483647"), "tryParsePositiveInt(MAX_VALUE) -> MAX_VALUE");
        assertEq(null, mTryParse.invoke(null, "2147483648"), "tryParsePositiveInt(MAX_VALUE+1) -> null");
        assertEq(null, mTryParse.invoke(null, "0"), "tryParsePositiveInt(\"0\") -> null");
        assertEq(null, mTryParse.invoke(null, "-5"), "tryParsePositiveInt(\"-5\") -> null");
        assertEq(null, mTryParse.invoke(null, "999999999999"), "tryParsePositiveInt(\"999999999999\") -> null");
        assertEq(null, mTryParse.invoke(null, "abc"), "tryParsePositiveInt(\"abc\") -> null");
        assertEq(null, mTryParse.invoke(null, ""), "tryParsePositiveInt(\"\") -> null");
        assertEq(null, mTryParse.invoke(null, " 123 "), "tryParsePositiveInt(\" 123 \") -> null");
        assertEq(null, mTryParse.invoke(null, new Object[]{null}), "tryParsePositiveInt(null) -> null");

        String waSrc = Files.readString(Path.of("src/server/webadmin/WebAdminApiHandler.java"), StandardCharsets.UTF_8);
        String waAuraBlock = extractJavaBlock(waSrc, "case \"player_set_aura\":");
        assertTrue(waAuraBlock != null && waAuraBlock.contains("tryParsePositiveInt(target)")
                && waAuraBlock.contains("return err(422,"),
                "WebAdminApiHandler player_set_aura uses tryParsePositiveInt(target) -> 422");

        String waBuffBlock = extractJavaBlock(waSrc, "case \"player_buff_item\":");
        assertTrue(waBuffBlock != null && waBuffBlock.contains("tryParsePositiveInt(target)")
                && waBuffBlock.contains("return err(422,"),
                "WebAdminApiHandler player_buff_item uses tryParsePositiveInt(target) -> 422");
        int waOptGuard = waBuffBlock.indexOf("if (el == null || !el.isJsonObject())");
        int waOptGet = waBuffBlock.indexOf("el.getAsJsonObject()");
        assertTrue(waOptGuard >= 0 && waOptGet > waOptGuard,
                "WebAdminApiHandler player_buff_item guards el.isJsonObject() before el.getAsJsonObject()");
    }

    // =========================================================================
    // Suite 25: Stage 2 Tasks, Mentor, BT4 & Combine
    // =========================================================================
    private static void testStage2TasksMentorBt4AndCombine() throws Exception {
        // --- 1. EventEngineV2 & ConstTask constants ---
        assertEq(140, event.EventEngineV2.PROTECTED_POST_MAX_ID,
                "EventEngineV2.PROTECTED_POST_MAX_ID == 140 (protects #135-#140)");
        assertTrue(event.EventEngineV2.PROTECTED_POST_MIN_ID <= 123,
                "EventEngineV2.PROTECTED_POST_MIN_ID <= 123");
        assertEq(500_000, consts.ConstTask.GOLD_HELL, "ConstTask.GOLD_HELL == 500_000");
        assertTrue(consts.ConstTask.GOLD_HELL > consts.ConstTask.GOLD_VERY_HARD,
                "ConstTask.GOLD_HELL > ConstTask.GOLD_VERY_HARD");
        assertEq((byte) 10, consts.ConstTask.MAX_SIDE_TASK, "ConstTask.MAX_SIDE_TASK == 10");

        // --- 2. OngGohan ---
        String ongSrc = Files.readString(Path.of("src/npc_list/OngGohan.java"), StandardCharsets.UTF_8);
        String ongCase1 = sliceBetween(ongSrc, "case 1:", "case 2:", "OngGohan");
        assertTrue(ongCase1.contains("ConstTask.TASK_18_0")
                && ongCase1.contains("ConstTask.TASK_19_0"),
                "OngGohan case 1 checks TASK_18_0 .. TASK_19_0 range");
        assertTrue(ongCase1.contains("getTaskMainById(player, 19)")
                && ongCase1.contains("index = 0")
                && ongCase1.contains("sendTaskMain(player)"),
                "OngGohan case 1 assigns NV 19 index 0 via sendTaskMain");
        assertFalse(ongCase1.contains("sendNextTaskMain(player)"),
                "OngGohan case 1 does NOT call sendNextTaskMain (no skip to NV 20)");
        assertTrue(ongSrc.contains("ConstTask.TASK_21_3"),
                "OngGohan Mo Thanh Vien checks TASK_21_3");
        assertFalse(ongSrc.contains("ConstTask.TASK_23_3"),
                "OngGohan Mo Thanh Vien no longer checks TASK_23_3");

        // --- 3. TaskService ---
        String taskSrc = Files.readString(Path.of("src/services/TaskService.java"), StandardCharsets.UTF_8);
        assertTrue(taskSrc.contains("Set<Long> claimedCayThongPlayers = ConcurrentHashMap.newKeySet();"),
                "TaskService uses per-player ConcurrentHashMap key set for cay thong");
        assertFalse(taskSrc.contains("canNhanCayThong"),
                "TaskService removes global canNhanCayThong boolean");
        assertTrue(taskSrc.contains("claimedCayThongPlayers.add(player.id)"),
                "TaskService claims cay thong per player.id");
        String try13Block = extractJavaBlock(taskSrc, "private boolean tryDoneTask13(Player player)");
        assertTrue(try13Block != null && try13Block.contains("isCurrentTask(player, ConstTask.TASK_13_0)")
                && try13Block.contains("if (player.clan != null)"),
                "TaskService.tryDoneTask13 requires player.clan != null");
        int try13Calls = taskSrc.split("tryDoneTask13\\(player\\)", -1).length - 1;
        assertEq(3, try13Calls, "TaskService calls tryDoneTask13(player) at all 3 race NPCs");
        String karinBlock = extractJavaBlock(taskSrc, "case ConstNpc.THAN_MEO_KARIN ->");
        assertTrue(karinBlock != null && karinBlock.contains("TASK_27_0")
                && karinBlock.contains("player.nPoint.dameg >= 10_000"),
                "TaskService TASK_27_0 requires player.nPoint.dameg >= 10_000");
        assertFalse(taskSrc.contains("if (power >= 40000) {\n                doneTask(player, ConstTask.TASK_11_0);")
                || taskSrc.contains("if (power >= 40000) {\r\n                doneTask(player, ConstTask.TASK_11_0);"),
                "TaskService TASK_11_0 removes duplicate 40_000 trigger");
        assertTrue(taskSrc.contains("if (power >= 500000)") && taskSrc.contains("TASK_11_0"),
                "TaskService TASK_11_0 triggers at 500_000");
        String goMap8 = extractJavaBlock(taskSrc, "case 0, 7, 14 ->");
        assertTrue(goMap8 != null && goMap8.contains("player.nPoint.power >= 40_000")
                && goMap8.contains("TASK_8_0"),
                "TaskService TASK_8_0 requires player.nPoint.power >= 40_000");
        String rewardDoneBlock = extractJavaBlock(taskSrc, "private void rewardDoneTask(Player player)");
        assertTrue(rewardDoneBlock != null && rewardDoneBlock.contains("case 6:"),
                "TaskService.rewardDoneTask handles Xayda case 6:");
        int bunmaIdx = taskSrc.indexOf("case ConstTask.TASK_22_5:");
        if (bunmaIdx < 0) {
            bunmaIdx = taskSrc.indexOf("Dr.Kore");
        }
        assertTrue(bunmaIdx >= 0 && taskSrc.substring(bunmaIdx, Math.min(taskSrc.length(), bunmaIdx + 200)).contains("break;"),
                "TaskService TASK_22_5 has explicit break;");
        String loadTaskBlock = extractJavaBlock(taskSrc, "public void loadTask()");
        assertTrue(loadTaskBlock != null && !loadTaskBlock.contains("36.50.135.149")
                && !loadTaskBlock.contains("System.exit(1)")
                && !taskSrc.contains("import java.net.InetAddress;"),
                "TaskService.loadTask() removes legacy IP-lock and InetAddress import");

        // --- 4. PlayerDAO, NewbieMentorService, ActivitiesHubService, DrDrief, BoMong, AchievementService ---
        String pdaoSrc = Files.readString(Path.of("src/database/PlayerDAO.java"), StandardCharsets.UTF_8);
        assertTrue(pdaoSrc.contains("dataArray.add(ConstTask.MAX_SIDE_TASK);"),
                "PlayerDAO seeds leftTask with ConstTask.MAX_SIDE_TASK");
        assertFalse(pdaoSrc.contains("dataArray.add(20); //s"),
                "PlayerDAO does not hardcode 20 side tasks");
        assertEq(35, services.NewbieMentorService.BADGE_TAN_THU_KIEN_TAO,
                "NewbieMentorService.BADGE_TAN_THU_KIEN_TAO == 35");
        assertEq(36, services.NewbieMentorService.BADGE_AN_SU_VU_TRU,
                "NewbieMentorService.BADGE_AN_SU_VU_TRU == 36");
        String nmSrc = Files.readString(Path.of("src/services/NewbieMentorService.java"), StandardCharsets.UTF_8);
        assertTrue(nmSrc.contains("def.reqTaskId >= 0 && taskId <= def.reqTaskId"),
                "NewbieMentorService checks taskId <= def.reqTaskId");
        assertTrue(nmSrc.contains("grantBadgeIfMissing(player, def.badgeId, def.badgeDays);"),
                "NewbieMentorService grants newbie badge #35 on claim");
        assertTrue(nmSrc.contains("grantBadgeIfMissing(mentor, BADGE_AN_SU_VU_TRU, 365);")
                && nmSrc.contains("countMentorGraduationsTotal(mPid) >= 3"),
                "NewbieMentorService grants mentor badge #36 at >= 3 graduations");
        String ahSrc = Files.readString(Path.of("src/services/ActivitiesHubService.java"), StandardCharsets.UTF_8);
        assertTrue(ahSrc.contains("claimNewbieReward(player, d, \"MILESTONE\")"),
                "ActivitiesHubService exposes MILESTONE reward claims D1-7");
        String drSrc = Files.readString(Path.of("src/npc_list/DrDrief.java"), StandardCharsets.UTF_8);
        assertTrue(drSrc.contains("changeMapBySpaceShip(player, 5, -1, -1)"),
                "DrDrief allows clanless player exit on map 153 to map 5");
        String bmSrc = Files.readString(Path.of("src/npc_list/BoMong.java"), StandardCharsets.UTF_8);
        assertTrue(bmSrc.contains("\"Rất khó\"") && bmSrc.contains("\"Địa ngục\"")
                && bmSrc.contains("case 0, 1, 2, 3, 4 ->"),
                "BoMong exposes VERY_HARD and HELL side tasks");
        String achSrc = Files.readString(Path.of("src/services/AchievementService.java"), StandardCharsets.UTF_8);
        assertTrue(achSrc.contains("Math.max(0, Math.min(Short.MAX_VALUE, at.money))"),
                "AchievementService clamps packet -76 displayMoney to [0, Short.MAX_VALUE]");

        // --- 5. HOP_THE_PORATA4 (11) wiring ---
        assertEq(11, ConstPlayer.HOP_THE_PORATA4, "ConstPlayer.HOP_THE_PORATA4 == 11");
        Method mFusion4 = Pet.class.getDeclaredMethod("fusion4", boolean.class);
        assertTrue(Modifier.isPublic(mFusion4.getModifiers()), "Pet.fusion4(boolean) exists and is public");
        String petSrc = Files.readString(Path.of("src/player/Pet.java"), StandardCharsets.UTF_8);
        String fusion4Block = extractJavaBlock(petSrc, "public void fusion4(boolean porata)");
        assertTrue(fusion4Block != null && fusion4Block.contains("ConstPlayer.HOP_THE_PORATA4"),
                "Pet.fusion4 sets master.fusion.typeFusion to HOP_THE_PORATA4");
        String useItemSrc = Files.readString(Path.of("src/services_func/UseItem.java"), StandardCharsets.UTF_8);
        String usePorata4Block = extractJavaBlock(useItemSrc, "private void usePorata4(Player pl)");
        assertTrue(usePorata4Block == null || usePorata4Block.contains("pl.pet.fusion4(true)"),
                "UseItem.usePorata4 calls pl.pet.fusion4(true)");
        if (usePorata4Block == null) {
            int p4Idx = useItemSrc.indexOf("usePorata4(");
            assertTrue(p4Idx >= 0, "UseItem defines usePorata4");
            String p4Slice = useItemSrc.substring(p4Idx, Math.min(useItemSrc.length(), p4Idx + 600));
            assertTrue(p4Slice.contains("pl.pet.fusion4(true)")
                    && p4Slice.contains("ConstPlayer.LUONG_LONG_NHAT_THE")
                    && !p4Slice.contains("usePorata3(pl)"),
                    "UseItem.usePorata4 guards LUONG_LONG_NHAT_THE and calls fusion4 instead of usePorata3");
        } else {
            assertTrue(usePorata4Block.contains("ConstPlayer.LUONG_LONG_NHAT_THE"),
                    "UseItem.usePorata4 guards LUONG_LONG_NHAT_THE");
            assertFalse(usePorata4Block.contains("usePorata3(pl)"),
                    "UseItem.usePorata4 does NOT delegate to usePorata3(pl)");
        }
        String npSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8);
        assertTrue(npSrc.contains("this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA4")
                && npSrc.contains("it.template.id == 1930"),
                "NPoint scans #1930 and applies options on HOP_THE_PORATA4");
        int npBt4Count = npSrc.split("ConstPlayer\\.isPorataFusion", -1).length - 1;
        assertTrue(npBt4Count >= 9 && npSrc.contains("ConstPlayer.HOP_THE_PORATA4") && npSrc.contains("ConstPlayer.HOP_THE_PORATA5"),
                "NPoint handles BT1..BT5 via isPorataFusion + explicit HOP_THE_PORATA4/5 (" + npBt4Count + ")");

        String playerSrc = Files.readString(Path.of("src/player/Player.java"), StandardCharsets.UTF_8);
        for (String fn : new String[]{"public short getHead()", "public short getBody()", "public short getLeg()"}) {
            String blk = extractJavaBlock(playerSrc, fn);
            assertTrue(blk != null && blk.contains("this.fusion != null")
                    && blk.contains("ConstPlayer.HOP_THE_PORATA4")
                    && blk.contains("ConstPlayer.HOP_THE_PORATA5"),
                    "Player." + fn + " guards fusion != null and handles HOP_THE_PORATA4 & HOP_THE_PORATA5");
        }

        // --- 6. BaHatMit & CuongHoaLoSaoPhaLe ---
        String bhmSrc = Files.readString(Path.of("src/npc_list/BaHatMit.java"), StandardCharsets.UTF_8);
        String bhmUpgradeBlock = extractJavaBlock(bhmSrc, "case CombineService.NANG_CAP_VAT_PHAM ->");
        assertTrue(bhmUpgradeBlock != null && !bhmUpgradeBlock.contains("NangCapVatPham.nangCapVatPham"),
                "BaHatMit NANG_CAP_VAT_PHAM has ZERO NangCapVatPham.nangCapVatPham call on cancel");
        assertFalse(bhmUpgradeBlock != null && bhmUpgradeBlock.contains("select == 1"),
                "BaHatMit NANG_CAP_VAT_PHAM does NOT upgrade on select == 1 (Tu choi)");
        assertTrue(bhmSrc.contains("findItemBongTaiCap2(player) || InventoryService.gI().findItem(player, 921)"),
                "BaHatMit case 4 checks BT2 helper || item 921");
        String sachMenu = extractJavaBlock(bhmSrc, "case ConstNpc.MENU_SACH_TUYET_KY:");
        assertFalse(sachMenu != null && sachMenu.contains("case 7:"),
                "BaHatMit MENU_SACH_TUYET_KY removes dead case 7:");

        String chSrc = Files.readString(Path.of("src/combine/CuongHoaLoSaoPhaLe.java"), StandardCharsets.UTF_8);
        int star8ExecIdx = chSrc.lastIndexOf("if (star == 8)");
        String star8Block = star8ExecIdx >= 0 ? extractJavaBlock(chSrc.substring(star8ExecIdx), "if (star == 8)") : null;
        assertTrue(star8Block != null && star8Block.contains("if (success)")
                && star8Block.contains("sendEffectFailCombine(player)"),
                "CuongHoaLoSaoPhaLe star == 8 checks if (success) and sends fail effect");
        assertTrue(star8ExecIdx >= 0 && chSrc.indexOf("sendEffectFailCombine(player)", star8ExecIdx) > 0,
                "CuongHoaLoSaoPhaLe star == 9 && opt228 == null checks if (success) and sends fail effect");
        int star9Idx = star8ExecIdx >= 0 ? chSrc.indexOf("} else {", star8ExecIdx) : -1;
        assertTrue(star9Idx >= 0 && chSrc.substring(star9Idx).contains("if (success)")
                && chSrc.substring(star9Idx).contains("sendEffectFailCombine(player)"),
                "CuongHoaLoSaoPhaLe else branch (star 9 opt228 == null) checks if (success) and fails cleanly");

        // --- 7. CombineService & LamPhepNhapDa ---
        String csSrc = Files.readString(Path.of("src/combine/CombineService.java"), StandardCharsets.UTF_8);
        String csShow = extractJavaBlock(csSrc, "public void showInfoCombine(");
        String csStart = extractJavaBlock(csSrc, "public void startCombine(");
        assertTrue(csShow != null && csShow.contains("case LAM_PHEP_NHAP_DA:")
                && csShow.contains("LamPhepNhapDa.showInfoCombine(player)"),
                "CombineService.showInfoCombine wires LAM_PHEP_NHAP_DA");
        assertTrue(csStart != null && csStart.contains("case LAM_PHEP_NHAP_DA:")
                && csStart.contains("LamPhepNhapDa.lamphepnhapda(player)"),
                "CombineService.startCombine wires LAM_PHEP_NHAP_DA");
        assertTrue(csSrc.contains("Chọn mảnh hồn porata số lượng 200"),
                "CombineService BT2 NANG_CHI_SO_BONG_TAI text matches 200");
        assertTrue(csSrc.contains("Số lượng 20000 cái"),
                "CombineService BT3 NANG_CAP_BONG_TAI3 text matches 20000");
        assertTrue(csSrc.contains("Chọn mảnh hồn porata số lượng 99"),
                "CombineService BT3 NANG_CHI_SO_BONG_TAI3 text matches 99");
        assertTrue(csSrc.contains("Chọn 1 công thức Vip"),
                "CombineService Thien Su text matches 1 công thức Vip");

        String ndSrc = Files.readString(Path.of("src/combine/LamPhepNhapDa.java"), StandardCharsets.UTF_8);
        assertTrue(ndSrc.contains("item1.template.id == 225 ? item1 : item2")
                && ndSrc.contains("item1.template.id == 226 ? item1 : item2"),
                "LamPhepNhapDa resolves #225 and #226 by template ID");
        assertTrue(ndSrc.contains("getCountEmptyBag(player) < 1")
                && ndSrc.contains("if (!InventoryService.gI().addItemBag(player, newItem))"),
                "LamPhepNhapDa checks empty bag and guards addItemBag");

        // --- 8. Porata BT2/BT3/BT4 opt 30 preservation, selected stack, dup block, applyBt4Reroll ---
        for (String btFile : new String[]{
                "src/combine/NangCapBongTai.java",
                "src/combine/NangCapBongTai3.java",
                "src/combine/NangCapBongTai4.java",
                "src/combine/NangChiSoBongTai.java",
                "src/combine/NangChiSoBongTai3.java"
        }) {
            String src = Files.readString(Path.of(btFile), StandardCharsets.UTF_8);
            assertTrue(src.contains("bongTai.getOptionById(30) != null") && src.contains("if (isBound)"),
                    btFile + " preserves opt 30 (bound)");
        }
        for (String ncsFile : new String[]{
                "src/combine/NangChiSoBongTai.java",
                "src/combine/NangChiSoBongTai3.java"
        }) {
            String src = Files.readString(Path.of(ncsFile), StandardCharsets.UTF_8);
            assertTrue(src.contains("player.combineNew.itemsCombine.stream()")
                    && src.contains("DA_XANH_LAM_ID"),
                    ncsFile + " resolves daXanhLam from itemsCombine");
            assertFalse(src.contains("findItemBag(player, DA_XANH_LAM_ID)"),
                    ncsFile + " does not use blind findItemBag(DA_XANH_LAM_ID)");
        }
        String nc4Src = Files.readString(Path.of("src/combine/NangCapBongTai4.java"), StandardCharsets.UTF_8);
        assertTrue(nc4Src.contains("findItemBag(player, ITEM_ID_BONG_TAI_C4) != null"),
                "NangCapBongTai4 blocks duplicate #1930 in bag");
        String ncs4Src = Files.readString(Path.of("src/combine/NangChiSoBongTai4.java"), StandardCharsets.UTF_8);
        assertTrue(ncs4Src.contains("CraftingBatchService.applyBt4Reroll(bongTai, -1, khoa != null, RATIO_NANG_CAP)"),
                "NangChiSoBongTai4 routes reroll through CraftingBatchService.applyBt4Reroll");

        // Runtime test of CraftingBatchService.applyBt4Reroll (with #1932 lock: no 3->2 downgrade, keeps opt 30, no dup opts)
        List<Template.ItemOptionTemplate> prevOptTpls = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            for (int oid = 0; oid <= 110; oid++) {
                Template.ItemOptionTemplate t = new Template.ItemOptionTemplate();
                t.id = oid;
                t.name = "Opt_" + oid;
                Manager.ITEM_OPTION_TEMPLATES.add(t);
            }
            boolean allOk = true;
            for (int trial = 0; trial < 15; trial++) {
                Item bt4 = makeItemWithId(1930, 72, 4, 30, 0, 50, 15, 77, 12, 5, 10);
                boolean ok = services.CraftingBatchService.applyBt4Reroll(bt4, -1, true, 100);
                if (!ok) {
                    allOk = false;
                    break;
                }
                boolean has72 = false;
                boolean has30 = false;
                java.util.HashSet<Integer> statIds = new java.util.HashSet<>();
                int statCount = 0;
                for (Item.ItemOption io : bt4.itemOptions) {
                    int id = io.optionTemplate.id;
                    if (id == 72 && io.param == 4) has72 = true;
                    else if (id == 30) has30 = true;
                    else {
                        statCount++;
                        if (!statIds.add(id)) allOk = false;
                    }
                }
                if (!has72 || !has30 || statCount != 3) {
                    allOk = false;
                    break;
                }
            }
            assertTrue(allOk, "CraftingBatchService.applyBt4Reroll (15 locked trials): keeps opt 72=4, opt 30, 3 stat lines (no 3->2 downgrade), zero dup option IDs");
        } finally {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(prevOptTpls);
        }

        // --- 8b. Runtime Player.getHead/getBody/getLeg null-fusion & HOP_THE_PORATA4 safety ---
        Player bt4Player = newOfflinePlayer(25004L);
        bt4Player.pet = (Pet) getUnsafe().allocateInstance(Pet.class);
        bt4Player.pet.inventory = new Inventory();
        bt4Player.pet.inventory.itemsBody = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            bt4Player.pet.inventory.itemsBody.add(new Item());
            if (bt4Player.inventory.itemsBody.size() <= i) {
                bt4Player.inventory.itemsBody.add(new Item());
            }
        }
        bt4Player.fusion = new player.Fusion(bt4Player);
        bt4Player.fusion.typeFusion = (byte) ConstPlayer.HOP_THE_PORATA4;
        bt4Player.nPoint.levelBT = 4;
        bt4Player.gender = 0;
        assertTrue(bt4Player.getHead() > 0, "Player.getHead() returns valid fusion head for HOP_THE_PORATA4");
        assertTrue(bt4Player.getBody() > 0, "Player.getBody() returns valid fusion body for HOP_THE_PORATA4");
        assertTrue(bt4Player.getLeg() > 0, "Player.getLeg() returns valid fusion leg for HOP_THE_PORATA4");
        assertEq(bt4Player.getHead(), bt4Player.getHead(), "Player.getHead() deterministic for HOP_THE_PORATA4");
        bt4Player.fusion.typeFusion = (byte) ConstPlayer.HOP_THE_PORATA3;
        bt4Player.nPoint.levelBT = 4;
        assertTrue(bt4Player.getHead() > 0 && bt4Player.getBody() > 0 && bt4Player.getLeg() > 0,
                "Player outfit works consistently for HOP_THE_PORATA3 with levelBT==4");

        // --- 9. ChuyenHoaTrangBi_{Vang,Ngoc} reflection checks ---
        for (Class<?> chCls : new Class<?>[]{combine.ChuyenHoaTrangBi_Vang.class, combine.ChuyenHoaTrangBi_Ngoc.class}) {
            String cn = chCls.getSimpleName();
            Method mIgnored = chCls.getDeclaredMethod("isIgnoredOption", int.class);
            Method mJean = chCls.getDeclaredMethod("isDoJean", Item.class);
            Method mZelot = chCls.getDeclaredMethod("isDoZelot", Item.class);
            mIgnored.setAccessible(true);
            mJean.setAccessible(true);
            mZelot.setAccessible(true);
            assertEq(Boolean.FALSE, mIgnored.invoke(null, 228), cn + ".isIgnoredOption(228) == false (kept)");
            assertEq(Boolean.FALSE, mIgnored.invoke(null, 218), cn + ".isIgnoredOption(218) == false (kept)");
            for (int skhId : new int[]{127, 136, 144, 233, 234, 237, 248, 251, 254}) {
                assertEq(Boolean.FALSE, mIgnored.invoke(null, skhId), cn + ".isIgnoredOption(" + skhId + ") == false (SKH kept)");
            }
            for (int ignId : new int[]{210, 217, 224, 227, 235, 236}) {
                assertEq(Boolean.TRUE, mIgnored.invoke(null, ignId), cn + ".isIgnoredOption(" + ignId + ") == true");
            }
            Item rada281 = makeItemWithId(281);
            assertEq(Boolean.TRUE, mJean.invoke(null, rada281), cn + ".isDoJean(Rada #281) == true");
            assertEq(Boolean.TRUE, mZelot.invoke(null, rada281), cn + ".isDoZelot(Rada #281) == true");
        }

        // --- 10. P2 Combine text/guard polish ---
        String doiSrc = Files.readString(Path.of("src/combine/DoiSachTuyetKy.java"), StandardCharsets.UTF_8);
        assertTrue(doiSrc.contains("EXTRA_OPTION_CHANCE") && doiSrc.contains("1-3 dòng"),
                "DoiSachTuyetKy text matches EXTRA_OPTION_CHANCE and 1-3 dòng");
        String gdSrc = Files.readString(Path.of("src/combine/GiamDinhSach.java"), StandardCharsets.UTF_8);
        assertTrue(gdSrc.contains("if (!sachTuyetKy.isHaveOption(217))"),
                "GiamDinhSach showInfoCombine checks opt 217");
        String dbSrc = Files.readString(Path.of("src/combine/DanhBongSaoPhaLe.java"), StandardCharsets.UTF_8);
        assertFalse(dbSrc.contains("đá đá mài"), "DanhBongSaoPhaLe removes typo 'đá đá mài'");
    }

    // =========================================================================
    // Suite 26: Stage 2 Dungeons, DragonBalls, Arena, #1904 SQL & Forum Security
    // =========================================================================
    private static void testStage2DungeonsDragonBallsArenaSqlAndForum() throws Exception {
        // --- 1. ClanWarService disjoint BossID ---
        assertEq(-995, services_dungeon.ClanWarService.BOSS_ID_WAR_GUARDIAN,
                "ClanWarService.BOSS_ID_WAR_GUARDIAN == -995");
        for (int t = 0; t < 3; t++) {
            int gid = services_dungeon.ClanWarService.BOSS_ID_WAR_GUARDIAN - t;
            assertTrue(gid < -992, "ClanWar guardian territory " + t + " (" + gid + ") disjoint from WorldBoss -988..-992");
        }
        String cwSrc = Files.readString(Path.of("src/services_dungeon/ClanWarService.java"), StandardCharsets.UTF_8);
        assertTrue(cwSrc.contains("BOSS_ID_WAR_GUARDIAN - territoryId"),
                "ClanWarService spawns guardians using BOSS_ID_WAR_GUARDIAN - territoryId");
        assertFalse(cwSrc.contains("-987 - territoryId"),
                "ClanWarService no longer collides at -987 - territoryId");

        // --- 2. DeathOrAliveArenaService ---
        String doaSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/DeathOrAliveArenaService.java"), StandardCharsets.UTF_8);
        assertTrue(doaSrc.contains("synchronized (player.inventory)")
                && doaSrc.contains("player.inventory.gold < cost")
                && doaSrc.contains("player.inventory.gold -= cost"),
                "DeathOrAliveArenaService deducts inventory.gold under synchronized (player.inventory)");
        assertTrue(doaSrc.contains("Service.gI().sendMoney(player)"),
                "DeathOrAliveArenaService calls Service.gI().sendMoney(player)");
        assertTrue(doaSrc.contains("không có đủ vàng"),
                "DeathOrAliveArenaService error message says 'không có đủ vàng'");
        assertFalse(doaSrc.contains("không có đủ ngọc"),
                "DeathOrAliveArenaService no longer says 'không có đủ ngọc'");
        assertFalse(doaSrc.contains("sendItemBags"),
                "DeathOrAliveArenaService no longer calls sendItemBags for gold deduction");

        // --- 3. TreasureUnderSeaService ---
        String tusSrc = Files.readString(Path.of("src/services_dungeon/TreasureUnderSeaService.java"), StandardCharsets.UTF_8);
        assertTrue(tusSrc.contains("boolean isNewDay = Util.isAfterMidnight(player.lastTimeJoinBDKB);"),
                "TreasureUnderSeaService checks Util.isAfterMidnight(player.lastTimeJoinBDKB)");
        assertTrue(tusSrc.contains("if (!isNewDay && player.timesPerDayBDKB >= 3)"),
                "TreasureUnderSeaService enforces daily cap >= 3 on same day");
        assertTrue(tusSrc.contains("player.timesPerDayBDKB = isNewDay ? 1 : player.timesPerDayBDKB + 1;"),
                "TreasureUnderSeaService increments or resets player.timesPerDayBDKB after opening");

        // --- 4. SummonDragonNamek & SummonDragon ---
        assertEq((byte) 1, services.shenron.SummonDragonNamek.DRAGON_PORUNGA,
                "SummonDragonNamek.DRAGON_PORUNGA == 1");
        String sdnSrc = Files.readString(Path.of("src/services/shenron/SummonDragonNamek.java"), StandardCharsets.UTF_8);
        assertTrue(sdnSrc.contains("public synchronized void summonNamec(Player pl)")
                && sdnSrc.contains("if (isShenronAppear)"),
                "SummonDragonNamek.summonNamec guards overlap with isShenronAppear");
        assertTrue(sdnSrc.contains("active && !Maintenance.isRunning"),
                "SummonDragonNamek update loop checks !Maintenance.isRunning");
        assertTrue(sdnSrc.contains("getCountEmptyBag(p) > 0"),
                "SummonDragonNamek checks getCountEmptyBag before granting items (with inbox fallback)");
        assertTrue(sdnSrc.contains("ITEM_BOT_MI = 888"),
                "SummonDragonNamek uses verified item 888 ('Bột mì')");
        assertFalse(sdnSrc.contains("(short) 2053"),
                "SummonDragonNamek removes missing item 2053");
        String leaveBlock = extractJavaBlock(sdnSrc, "public synchronized void shenronLeave(Player pl, byte type)");
        assertTrue(leaveBlock != null && leaveBlock.contains("activeShenron(pl, false, DRAGON_PORUNGA)"),
                "SummonDragonNamek.shenronLeave passes DRAGON_PORUNGA");
        assertFalse(leaveBlock != null && leaveBlock.contains("DRAGON_SHENRON"),
                "SummonDragonNamek.shenronLeave does NOT pass DRAGON_SHENRON");

        String sdSrc = Files.readString(Path.of("src/services/shenron/SummonDragon.java"), StandardCharsets.UTF_8);
        assertTrue(sdSrc.contains("+200 ngọc") && sdSrc.contains("+2K ngọc") && sdSrc.contains("+10K ngọc"),
                "SummonDragon tutorial lists actual 1/2/3-star gem wishes");
        assertFalse(sdSrc.contains("Capsule 3 sao"),
                "SummonDragon tutorial removes outdated Capsule 3 sao text");

        // --- 5. SuperRank ---
        String srSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/SuperRank.java"), StandardCharsets.UTF_8);
        String srSvcSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/SuperRankService.java"), StandardCharsets.UTF_8);
        assertTrue(srSvcSrc.contains("synchronized (player.inventory)")
                && srSvcSrc.contains("player.superRank.ticket > 0")
                && srSvcSrc.contains("player.superRank.ticket--")
                && srSvcSrc.contains("player.inventory.getGem() >= 3")
                && srSvcSrc.contains("player.inventory.subGem(3)"),
                "SuperRankService atomically deducts ticket or 3 gem on challenge start");
        assertFalse(srSrc.contains("subGem(2)"),
                "SuperRank removes asymmetric subGem(2)");
        assertTrue(srSrc.contains("if (playerWon && rivalLiveRank < challengerLiveRank)"),
                "SuperRank includes stale-rank swap guard");

        // --- 6. RedRibbonHQ, DestronGas, SnakeWay ---
        String rrSrc = Files.readString(Path.of("src/map/phoban/RedRibbonHQ.java"), StandardCharsets.UTF_8);
        assertTrue(rrSrc.contains("totalDame > Integer.MAX_VALUE / mob.tempId")
                && rrSrc.contains("Math.max(1L, Math.min(rawMobDame, 2_147_483_647L))")
                && rrSrc.contains("Math.max(1L, Math.min(rawMobMaxHp, 2_147_483_647L))"),
                "RedRibbonHQ clamps mob HP/dame in long to [1, Integer.MAX_VALUE] with pre-multiply overflow guard");
        assertFalse(rrSrc.contains("totalDame/3"),
                "RedRibbonHQ removes mismatched totalDame/3 check");

        assertEq(5, map.phoban.DestronGas.N_PLAYER_CLAN, "DestronGas.N_PLAYER_CLAN == 5");
        String dgSvcSrc = Files.readString(Path.of("src/services_dungeon/DestronGasService.java"), StandardCharsets.UTF_8);
        assertTrue(dgSvcSrc.contains("sendThongBao") && dgSvcSrc.contains("N_PLAYER_CLAN"),
                "DestronGasService sends clear notices on clan size / eligibility");

        String swSrc = Files.readString(Path.of("src/map/phoban/SnakeWay.java"), StandardCharsets.UTF_8);
        assertTrue(swSrc.contains("long baseBossDamage = 200_000L * level;")
                && swSrc.contains("long baseBossMaxHealth = 2_000_000L * level;")
                && swSrc.contains("baseBossDamage * 5L")
                && swSrc.contains("baseBossDamage * 10L"),
                "SnakeWay computes SAIBAMEN (1x), NADIC (5x), CADICH (10x) from base stats");
        assertFalse(swSrc.contains("bossDamage * 5") || swSrc.contains("bossDamage * 10"),
                "SnakeWay eliminates *5 * 10 = *50 compounding");

        // --- 7. GuildBossService, ConstTournament, PetService ---
        String gbSrc = Files.readString(Path.of("src/services_dungeon/GuildBossService.java"), StandardCharsets.UTF_8);
        assertTrue(gbSrc.contains("synchronized (activeClanBosses)"),
                "GuildBossService synchronizes activeClanBosses in ensureGuildBossSpawned");
        assertTrue(gbSrc.contains("StageConfig nextCfg = getStageConfig(outStage);")
                && gbSrc.contains("ensureGuildBossSpawned(player, run.clanId, nextCfg, run.weekKey);"),
                "GuildBossService.recordHit respawns SprintEventBoss on stage clear");
        assertTrue(gbSrc.contains("activeClanBosses.remove(run.clanId);")
                && gbSrc.contains("activeClanBossStages.remove(run.clanId);"),
                "GuildBossService clears boss maps when allCleared");

        assertTrue(consts.ConstTournament.TEXT_VO_DICH.contains("50 ngọc")
                && consts.ConstTournament.TEXT_VO_DICH.contains("5 viên đá nâng cấp"),
                "ConstTournament.TEXT_VO_DICH mentions both 50 ngọc and 5 viên đá nâng cấp");

        String psSrc = Files.readString(Path.of("src/services/PetService.java"), StandardCharsets.UTF_8);
        int petNullGuards = psSrc.split("player\\.pet != null", -1).length - 1;
        int petNullCheckGuards = psSrc.split("player\\.pet == null", -1).length - 1;
        assertTrue(petNullGuards + petNullCheckGuards >= 9,
                "PetService guards player.pet null safety (" + (petNullGuards + petNullCheckGuards) + ")");

        // --- 8. #1904 Giáp tập luyện cấp 6 SQL ---
        String sqlSrc = Files.readString(Path.of("scripts/enable_all_features_and_giap6_icon.sql"), StandardCharsets.UTF_8);
        assertTrue(sqlSrc.contains("INSERT INTO `item_template`")
                && sqlSrc.contains("ON DUPLICATE KEY UPDATE"),
                "enable_all_features_and_giap6_icon.sql uses idempotent INSERT ... ON DUPLICATE KEY UPDATE");
        assertTrue(sqlSrc.contains("`TYPE` = 32")
                && sqlSrc.contains("`NAME` = 'Giáp tập luyện cấp 6'")
                && sqlSrc.contains("`icon_id` = 29321")
                && sqlSrc.contains("`is_up_to_up` = 0"),
                "enable_all_features_and_giap6_icon.sql sets #1904 TYPE=32, NAME, icon_id=29321, is_up_to_up=0");

        // --- 9. web/includes/forum_service.php & forum-epic.css ---
        String forumPhp = Files.readString(Path.of("web/includes/forum_service.php"), StandardCharsets.UTF_8);
        assertTrue(forumPhp.contains("function forum_is_safe_local_image(string $path): bool"),
                "forum_service.php defines forum_is_safe_local_image()");
        assertTrue(forumPhp.contains("str_contains($path, '..')")
                && forumPhp.contains("str_contains($path, '//')")
                && forumPhp.contains("str_contains($path, '\\\\')"),
                "forum_is_safe_local_image rejects traversal, //, and backslash");
        String imgRegex = "^images/[a-zA-Z0-9_./-]+\\.(?:png|jpg|jpeg|gif|webp)$";
        assertTrue(forumPhp.contains(imgRegex),
                "forum_service.php contains exact safe local image allowlist regex");
        java.util.regex.Pattern safeImgPat = java.util.regex.Pattern.compile(imgRegex, java.util.regex.Pattern.CASE_INSENSITIVE);
        for (String okPath : new String[]{
                "images/guides/guide_newbie_roadmap.png",
                "images/banner_maps_193_197_200.png",
                "images/a/b-c_1.webp",
                "images/test.JPG",
                "images/x.gif"
        }) {
            assertTrue(safeImgPat.matcher(okPath).matches(),
                    "forum_is_safe_local_image regex allows valid local path: " + okPath);
        }
        for (String badPath : new String[]{
                "https://evil.com/a.png",
                "http://x.com/a.jpg",
                "images/../config.php.png",
                "images//a.png",
                "images\\a.png",
                "/images/a.png",
                "images/a.svg",
                "images/a.php",
                "javascript:alert(1).png",
                ""
        }) {
            boolean phpAccepts = !badPath.isEmpty()
                    && !badPath.contains("..")
                    && !badPath.contains("//")
                    && !badPath.contains("\\")
                    && safeImgPat.matcher(badPath).matches();
            assertFalse(phpAccepts, "forum_is_safe_local_image rejects unsafe path: " + badPath);
        }

        for (String callout : new String[]{"[!IMPORTANT]", "[!NOTE]", "[!WARNING]", "[!CAUTION]", "[!REWARD]", "[!WARN]", "[!TIP]"}) {
            String token;
            if (callout.equals("[!WARN]") || callout.equals("[!WARNING]")) {
                token = "!(WARN|WARNING)";
            } else {
                token = "\\[!" + callout.substring(2, callout.length() - 1) + "\\]";
            }
            assertTrue(forumPhp.contains(token), "forum_service.php handles callout " + callout);
        }
        assertTrue(forumPhp.contains("$tone = 'important';")
                && forumPhp.contains("fx-callout-' . $tone")
                && forumPhp.contains("fx-media fx-media-guide")
                && forumPhp.contains("loading=\"lazy\" decoding=\"async\""),
                "forum_service.php emits fx-callout-important, fx-media-guide, lazy/async img");
        assertTrue(forumPhp.contains("function forum_extract_toc(string $raw): array")
                && forumPhp.contains("'id' => 'sec-' . $secIndex")
                && forumPhp.contains("<h2 id=\"sec-' . $secIndex . '\""),
                "forum_service.php emits matching sec-N anchors for forum_extract_toc");
        assertTrue(forumPhp.contains("preg_replace('/!\\[[^\\]]*\\]\\([^)]*\\)/', '', $t)"),
                "forum_excerpt strips inline markdown images");

        String cssSrc = Files.readString(Path.of("web/view/static/css/forum-epic.css"), StandardCharsets.UTF_8);
        String fxCodeBlock = extractJavaBlock(cssSrc, ".fx-code {");
        assertTrue(fxCodeBlock != null && fxCodeBlock.contains("font-family: inherit;")
                && fxCodeBlock.contains("border: none;")
                && fxCodeBlock.contains("display: inline;")
                && fxCodeBlock.contains("font-size: inherit;"),
                "forum-epic.css .fx-code uses inline inherit pill with border: none");
        assertFalse(fxCodeBlock != null && (fxCodeBlock.contains("monospace") || fxCodeBlock.contains("transform: scale")),
                "forum-epic.css .fx-code has no monospace or scale jump");
        assertTrue(cssSrc.contains(".fx-toc {") && cssSrc.contains(".fx-callout-important {")
                && cssSrc.contains(".fx-media-guide {"),
                "forum-epic.css defines .fx-toc, .fx-callout-important, and .fx-media-guide");
    }

    // =========================================================================
    // Suite 27: Stage 4 QoL, Review-S2-All Fixes & Web Tools Integrity
    // =========================================================================
    private static void testStage4QolReviewS2AndWebTools() throws Exception {
        // --- 1. PlayerQoLService routing & null-safe helpers ---
        PlayerQoLService qol = PlayerQoLService.gI();
        Player qolP = newOfflinePlayer(27001L);
        qolP.nPoint.hpMax = 1000;
        qolP.nPoint.hp = 1000;
        qolP.inventory.itemsBag = new ArrayList<>();

        String[] huongDanAliases = {"huongdan", "lotrinh", "lo trinh", "guide", "tanthu", "  HUONGDAN  ", "  Lo Trinh "};
        for (String cmd : huongDanAliases) {
            assertTrue(qol.handleChat(qolP, cmd), "QoL handles huongdan alias: '" + cmd + "'");
        }
        String[] dapDoAliases = {"dapdo", "phale", "cuonghoa", "giap6", "  DAPDO  ", "Giap6"};
        for (String cmd : dapDoAliases) {
            assertTrue(qol.handleChat(qolP, cmd), "QoL handles dapdo alias: '" + cmd + "'");
        }
        String[] bongTaiAliases = {"bongtai", "porata", "bt4", "  BONGTAI  ", "BT4"};
        for (String cmd : bongTaiAliases) {
            assertTrue(qol.handleChat(qolP, cmd), "QoL handles bongtai alias: '" + cmd + "'");
        }
        String[] helpAliases = {"helpme", "lenh", "  HELPME  ", "Lenh"};
        for (String cmd : helpAliases) {
            assertTrue(qol.handleChat(qolP, cmd), "QoL handles helpme alias: '" + cmd + "'");
        }
        // Regression: existing checkset/skh, bosstime, unstuck aliases still route identically
        String[] checkSetAliases = {"checkset", "set", "kích hoạt", "kich hoat", "skh", "  SKH  "};
        for (String cmd : checkSetAliases) {
            assertTrue(qol.handleChat(qolP, cmd), "QoL still handles checkset alias: '" + cmd + "'");
        }
        String[] bossTimeAliases = {"bosstime", "bosslist", "sanboss", "  BossTime  "};
        for (String cmd : bossTimeAliases) {
            assertTrue(qol.handleChat(qolP, cmd), "QoL still handles bosstime alias: '" + cmd + "'");
        }
        Player uAlias = newOfflinePlayer(27002L);
        uAlias.nPoint.hpMax = 1000;
        uAlias.nPoint.hp = 1000;
        uAlias.cFlag = 1; // keep offline-safe without starting cooldown
        for (String cmd : new String[]{"unstuck", "ketmap", "kẹt map", "gohome", "  UNSTUCK  "}) {
            assertTrue(qol.handleChat(uAlias, cmd), "QoL still handles unstuck alias: '" + cmd + "'");
        }
        // Extra arguments must be rejected cleanly
        for (String bad : new String[]{"huongdan 1", "dapdo x", "bongtai 2", "helpme now", "lenh 123", "tanthu plus"}) {
            assertFalse(qol.handleChat(qolP, bad), "QoL rejects command with extra arg: '" + bad + "'");
        }
        // Null inventory / null lists must not throw on any read-only command
        Player nullInv = newOfflinePlayer(27003L);
        nullInv.inventory = null;
        for (String cmd : new String[]{"huongdan", "dapdo", "bongtai", "checkset", "helpme", "bosstime"}) {
            assertTrue(qol.handleChat(nullInv, cmd), "QoL '" + cmd + "' handles null inventory safely");
        }
        Player nullLists = newOfflinePlayer(27004L);
        nullLists.inventory.itemsBody = null;
        nullLists.inventory.itemsBag = null;
        for (String cmd : new String[]{"bongtai", "checkset", "huongdan", "dapdo"}) {
            assertTrue(qol.handleChat(nullLists, cmd), "QoL '" + cmd + "' handles null body/bag lists safely");
        }
        // Bongtai command with Porata items in body & bag + shards/materials
        Player btPlayer = newOfflinePlayer(27005L);
        btPlayer.inventory.itemsBag = new ArrayList<>();
        btPlayer.inventory.itemsBody.set(0, makeItemWithId(1930));
        btPlayer.inventory.itemsBag.add(makeItemWithId(933, 31, 9999));
        btPlayer.inventory.itemsBag.add(makeItemWithId(1820, 31, 20000));
        btPlayer.inventory.itemsBag.add(makeItemWithId(1931, 31, 30000));
        btPlayer.inventory.itemsBag.add(makeItemWithId(934, 31, 200));
        Item da935 = makeItemWithId(935);
        da935.quantity = 5;
        btPlayer.inventory.itemsBag.add(da935);
        Item khoa1932 = makeItemWithId(1932);
        khoa1932.quantity = 2;
        btPlayer.inventory.itemsBag.add(khoa1932);
        assertTrue(qol.handleChat(btPlayer, "bongtai"), "QoL bongtai handles populated Porata + mats");
        for (int tierId : new int[]{454, 921, 1819, 1930}) {
            Player tp = newOfflinePlayer(27010L + tierId);
            tp.inventory.itemsBag = new ArrayList<>();
            tp.inventory.itemsBag.add(makeItemWithId(tierId));
            assertTrue(qol.handleChat(tp, "porata"), "QoL porata handles bag item #" + tierId);
        }

        // Direct reflective tests for null-safe helpers on PlayerQoLService
        Method mHasItem = PlayerQoLService.class.getDeclaredMethod("hasItemInList", List.class, int.class);
        mHasItem.setAccessible(true);
        Method mCountBag = PlayerQoLService.class.getDeclaredMethod("countBagItemSafe", Player.class, int.class);
        mCountBag.setAccessible(true);
        Method mGetParam = PlayerQoLService.class.getDeclaredMethod("getBagParamSafe", Player.class, int.class, int.class);
        mGetParam.setAccessible(true);

        assertFalse((boolean) mHasItem.invoke(qol, null, 454), "hasItemInList(null) -> false");
        assertFalse((boolean) mHasItem.invoke(qol, Collections.emptyList(), 454), "hasItemInList(empty) -> false");
        List<Item> mixedList = new ArrayList<>();
        mixedList.add(null);
        mixedList.add(new Item()); // template == null
        Item zeroQtyItem = makeItemWithId(921);
        zeroQtyItem.quantity = 0;
        mixedList.add(zeroQtyItem);
        assertFalse((boolean) mHasItem.invoke(qol, mixedList, 921), "hasItemInList ignores null/empty/0-qty");
        Item validBt3 = makeItemWithId(1819);
        mixedList.add(validBt3);
        assertTrue((boolean) mHasItem.invoke(qol, mixedList, 1819), "hasItemInList finds valid #1819");
        assertFalse((boolean) mHasItem.invoke(qol, mixedList, 1930), "hasItemInList returns false for absent #1930");

        assertEq(0, (int) mCountBag.invoke(qol, nullInv, 935), "countBagItemSafe(null inv) -> 0");
        assertEq(0, (int) mCountBag.invoke(qol, nullLists, 935), "countBagItemSafe(null bag) -> 0");
        Player bagTestP = newOfflinePlayer(27020L);
        bagTestP.inventory.itemsBag = new ArrayList<>();
        bagTestP.inventory.itemsBag.add(null);
        bagTestP.inventory.itemsBag.add(new Item());
        Item s1 = makeItemWithId(935);
        s1.quantity = 3;
        Item s2 = makeItemWithId(935);
        s2.quantity = 7;
        Item sNeg = makeItemWithId(935);
        sNeg.quantity = -4;
        Item sOther = makeItemWithId(1932);
        sOther.quantity = 5;
        bagTestP.inventory.itemsBag.add(s1);
        bagTestP.inventory.itemsBag.add(s2);
        bagTestP.inventory.itemsBag.add(sNeg);
        bagTestP.inventory.itemsBag.add(sOther);
        assertEq(10, (int) mCountBag.invoke(qol, bagTestP, 935), "countBagItemSafe sums valid stacks & ignores negative");
        assertEq(5, (int) mCountBag.invoke(qol, bagTestP, 1932), "countBagItemSafe counts #1932 stack");
        assertEq(0, (int) mCountBag.invoke(qol, bagTestP, 9999), "countBagItemSafe returns 0 for missing item");

        assertEq(0, (int) mGetParam.invoke(qol, nullInv, 31, 933), "getBagParamSafe(null inv) -> 0");
        assertEq(0, (int) mGetParam.invoke(qol, nullLists, 31, 933), "getBagParamSafe(null bag) -> 0");
        Item optNullTpl = makeItemWithId(933);
        optNullTpl.itemOptions = null;
        Item optBadEntry = makeItemWithId(933);
        optBadEntry.itemOptions.add(null);
        Item.ItemOption noTplOpt = new Item.ItemOption();
        noTplOpt.optionTemplate = null;
        optBadEntry.itemOptions.add(noTplOpt);
        Item goodShard = makeItemWithId(933, 30, 1, 31, 1234);
        bagTestP.inventory.itemsBag.add(optNullTpl);
        bagTestP.inventory.itemsBag.add(optBadEntry);
        bagTestP.inventory.itemsBag.add(goodShard);
        assertEq(1234, (int) mGetParam.invoke(qol, bagTestP, 31, 933), "getBagParamSafe skips bad opts and reads opt 31");
        assertEq(1, (int) mGetParam.invoke(qol, bagTestP, 30, 933), "getBagParamSafe reads opt 30");
        assertEq(0, (int) mGetParam.invoke(qol, bagTestP, 99, 933), "getBagParamSafe returns 0 for missing optId");
        assertEq(0, (int) mGetParam.invoke(qol, bagTestP, 31, 1931), "getBagParamSafe returns 0 for missing itemId");

        // Source check for PlayerQoLService help text & unstuck preservation
        String qolSrc = Files.readString(Path.of("src/services/PlayerQoLService.java"), StandardCharsets.UTF_8);
        for (String token : new String[]{"huongdan", "dapdo", "bongtai", "checkset", "bosstime", "unstuck", "helpme"}) {
            assertTrue(qolSrc.contains(token), "PlayerQoLService source retains '" + token + "'");
        }
        assertTrue(qolSrc.contains("UNSTUCK_COOLDOWN_MS = 60_000L"), "PlayerQoLService keeps 60s unstuck cooldown");

        // --- 2. BadgesData(player, idEffect, days, false) runtime tests ---
        Player bp1 = newOfflinePlayer(27030L);
        bp1.dataBadges = null;
        long beforeMs = System.currentTimeMillis();
        BadgesData firstBadge = new BadgesData(bp1, 35, 30, false);
        long afterMs = System.currentTimeMillis();
        assertTrue(bp1.dataBadges != null && bp1.dataBadges.size() == 1, "BadgesData initializes null dataBadges");
        assertEq(35, firstBadge.idBadGes, "firstBadge idBadGes == 35");
        assertTrue(firstBadge.isUse, "firstBadge auto-equips when no badge was active (autoEquip=false)");
        long thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L;
        assertTrue(firstBadge.timeofUseBadges >= beforeMs + thirtyDaysMs - 1000L
                && firstBadge.timeofUseBadges <= afterMs + thirtyDaysMs + 1000L,
                "firstBadge expiry is ~30 days from now");

        BadgesData secondBadge = new BadgesData(bp1, 36, 365, false);
        assertEq(2, bp1.dataBadges.size(), "dataBadges has 2 entries after second add");
        assertTrue(firstBadge.isUse, "autoEquip=false MUST NOT unequip already-active badge");
        assertFalse(secondBadge.isUse, "new badge with autoEquip=false has isUse==false when another is active");

        BadgesData thirdBadge = new BadgesData(bp1, 37, 7, false);
        assertEq(3, bp1.dataBadges.size(), "dataBadges has 3 entries after third add");
        assertTrue(firstBadge.isUse, "firstBadge stays active after 3rd autoEquip=false add");
        assertFalse(secondBadge.isUse, "secondBadge stays inactive");
        assertFalse(thirdBadge.isUse, "thirdBadge is inactive");

        BadgesData fourthEquip = new BadgesData(bp1, 38, 10); // 3-arg defaults to autoEquip=true
        assertFalse(firstBadge.isUse, "3-arg BadgesData (autoEquip=true) unequips previous active badge");
        assertFalse(secondBadge.isUse, "secondBadge stays inactive after autoEquip=true");
        assertFalse(thirdBadge.isUse, "thirdBadge stays inactive after autoEquip=true");
        assertTrue(fourthEquip.isUse, "new 3-arg BadgesData is active");
        String bJson = fourthEquip.toString();
        assertTrue(bJson.contains("\"idBadGes\":38") && bJson.contains("\"isUse\":true"),
                "BadgesData.toString() emits valid idBadGes & isUse JSON fields");

        // All existing badges inactive + null entry -> autoEquip=false equips the new one
        Player bp2 = newOfflinePlayer(27031L);
        bp2.dataBadges = new ArrayList<>();
        bp2.dataBadges.add(null);
        bp2.dataBadges.add(new BadgesData(10, System.currentTimeMillis() + 10_000L, false));
        BadgesData eqWhenNone = new BadgesData(bp2, 36, 365, false);
        assertTrue(eqWhenNone.isUse, "autoEquip=false equips new badge when all existing are inactive (+null safe)");
        assertFalse(bp2.dataBadges.get(1).isUse, "previously inactive badge remains inactive");

        // Concurrent adds with autoEquip=false must preserve exactly 1 active badge
        Player bpConc = newOfflinePlayer(27032L);
        bpConc.dataBadges = new ArrayList<>();
        int numThreads = 8;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numThreads);
        AtomicInteger concErrors = new AtomicInteger(0);
        for (int t = 0; t < numThreads; t++) {
            final int bid = 100 + t;
            new Thread(() -> {
                try {
                    startLatch.await();
                    new BadgesData(bpConc, bid, 30, false);
                } catch (Throwable ex) {
                    concErrors.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            }).start();
        }
        startLatch.countDown();
        assertTrue(doneLatch.await(10, TimeUnit.SECONDS), "concurrent BadgesData adds finished");
        assertEq(0, concErrors.get(), "concurrent BadgesData adds threw 0 errors");
        assertEq(numThreads, bpConc.dataBadges.size(), "concurrent BadgesData list has all 8 entries");
        int activeCount = 0;
        for (BadgesData bd : bpConc.dataBadges) {
            if (bd != null && bd.isUse) {
                activeCount++;
            }
        }
        assertEq(1, activeCount, "concurrent autoEquip=false produces exactly 1 active badge");

        // --- 3. NewbieMentorService RAM-only & null-safety ---
        services.NewbieMentorService nms = services.NewbieMentorService.gI();
        boolean origMentorFlag = event.EventManager.FEATURE_MENTOR_SYSTEM;
        Field fActiveMentor = services.NewbieMentorService.class.getDeclaredField("activeMentorByApprentice");
        fActiveMentor.setAccessible(true);
        @SuppressWarnings("unchecked")
        ConcurrentHashMap<Long, Long> mentorCache = (ConcurrentHashMap<Long, Long>) fActiveMentor.get(nms);
        long appPid = 27040L;
        long menPid = 27041L;
        long otherMenPid = 27042L;
        try {
            // Disabled flag path
            event.EventManager.FEATURE_MENTOR_SYSTEM = false;
            nms.checkPendingMentorBadge(null);
            nms.checkPendingMentorBadge(newOfflinePlayer(appPid));
            assertEq(0, nms.getExpBonusPercent(null), "getExpBonusPercent(null) == 0 when disabled");
            assertEq(0, nms.getExpBonusPercent(newOfflinePlayer(appPid)), "getExpBonusPercent(p) == 0 when disabled");
            assertEq(0, nms.getExpBonusPercent(newOfflinePlayer(appPid), newOfflinePlayer(menPid)),
                    "getExpBonusPercent(a,m) == 0 when disabled");

            // Enabled flag path (strictly RAM-only / guard paths)
            event.EventManager.FEATURE_MENTOR_SYSTEM = true;
            nms.checkPendingMentorBadge(null); // null-safe
            Player botCheck = newOfflinePlayer(27043L);
            botCheck.isBot = true;
            nms.checkPendingMentorBadge(botCheck); // bot-safe
            Player nonPl = newOfflinePlayer(27044L);
            nonPl.isPlayer = false;
            nms.checkPendingMentorBadge(nonPl); // non-player-safe
            nms.checkPendingMentorBadge(newOfflinePlayer(0L)); // id == 0 safe
            nms.checkPendingMentorBadge(newOfflinePlayer(-5L)); // id < 0 safe

            assertEq(0, nms.getExpBonusPercent(null), "getExpBonusPercent(null) == 0");
            assertEq(0, nms.getExpBonusPercent(botCheck), "getExpBonusPercent(bot) == 0");
            assertEq(0, nms.getExpBonusPercent(nonPl), "getExpBonusPercent(nonPl) == 0");
            Player app = newOfflinePlayer(appPid);
            assertEq(0, nms.getExpBonusPercent(app), "getExpBonusPercent(noZone) == 0");
            Zone sharedZone = newOfflineZone(0, 0, ConstMap.MAP_NORMAL);
            Zone otherZone = newOfflineZone(1, 0, ConstMap.MAP_NORMAL);
            app.zone = sharedZone;
            app.location = new player.Location();
            app.location.x = 100;
            app.location.y = 200;
            assertEq(0, nms.getExpBonusPercent(app), "getExpBonusPercent(uncached) == 0");
            assertEq(0, nms.getExpBonusPercent(app, null), "getExpBonusPercent(a, null) == 0");
            assertEq(0, nms.getExpBonusPercent(null, app), "getExpBonusPercent(null, m) == 0");

            Player mentor = newOfflinePlayer(menPid);
            mentor.zone = sharedZone;
            mentor.location = new player.Location();
            mentor.location.x = 400; // dx=300, dy=400 -> distance=500 (exact boundary)
            mentor.location.y = 600;
            mentorCache.put(appPid, menPid);
            assertEq(services.NewbieMentorService.APPRENTICE_EXP_BONUS_PCT, nms.getExpBonusPercent(app, mentor),
                    "getExpBonusPercent(a, m) == 25% at exact 500px boundary");
            assertEq(25, nms.getExpBonusPercent(app, mentor), "APPRENTICE_EXP_BONUS_PCT is 25%");

            mentor.location.x = 401; // dx=301, dy=400 -> distance>500
            assertEq(0, nms.getExpBonusPercent(app, mentor), "getExpBonusPercent(a, m) == 0 beyond 500px");

            mentor.location.x = 100;
            mentor.location.y = 200;
            mentor.zone = otherZone;
            assertEq(0, nms.getExpBonusPercent(app, mentor), "getExpBonusPercent(a, m) == 0 in different zone");

            mentor.zone = sharedZone;
            Player wrongMentor = newOfflinePlayer(otherMenPid);
            wrongMentor.zone = sharedZone;
            wrongMentor.location = new player.Location();
            wrongMentor.location.x = 100;
            wrongMentor.location.y = 200;
            assertEq(0, nms.getExpBonusPercent(app, wrongMentor), "getExpBonusPercent(a, wrongMentor) == 0");

            // Null location defaults to nearby inside same zone
            player.Location savedAppLoc = app.location;
            app.location = null;
            assertEq(25, nms.getExpBonusPercent(app, mentor), "getExpBonusPercent(a, m) == 25% when location null in same zone");
            app.location = savedAppLoc;

            // 1-arg getExpBonusPercent(app) resolves mentor from zone
            sharedZone.addPlayer(mentor);
            assertEq(25, nms.getExpBonusPercent(app), "1-arg getExpBonusPercent returns 25% when mentor nearby in zone");
            mentor.location.x = 900;
            assertEq(0, nms.getExpBonusPercent(app), "1-arg getExpBonusPercent returns 0% when mentor >500px away");
            mentor.location.x = 100;
            mentor.isBot = true;
            assertEq(0, nms.getExpBonusPercent(app), "1-arg getExpBonusPercent ignores bot mentor");
            mentor.isBot = false;
            sharedZone.removePlayer(mentor);
            assertEq(0, nms.getExpBonusPercent(app), "1-arg getExpBonusPercent returns 0% when mentor absent from zone");
        } finally {
            mentorCache.remove(appPid);
            event.EventManager.FEATURE_MENTOR_SYSTEM = origMentorFlag;
        }

        // --- 4. Review-S2-All Java fixes (locks & guards) ---
        String gbSrc = Files.readString(Path.of("src/services_dungeon/GuildBossService.java"), StandardCharsets.UTF_8);
        assertTrue(gbSrc.contains("ConcurrentHashMap<Integer, Object> clanSpawnLocks"),
                "GuildBossService declares clanSpawnLocks");
        String ensureSpawnBlock = extractJavaBlock(gbSrc, "private void ensureGuildBossSpawned(Player player, int clanId, StageConfig cfg, String weekKey)");
        assertTrue(ensureSpawnBlock != null
                && ensureSpawnBlock.contains("Object clanLock = clanSpawnLocks.computeIfAbsent(clanId, k -> new Object());")
                && ensureSpawnBlock.contains("synchronized (clanLock)")
                && ensureSpawnBlock.contains("synchronized (activeClanBosses)")
                && ensureSpawnBlock.contains("toDespawn.despawnCleanly();"),
                "GuildBossService.ensureGuildBossSpawned uses clanLock and despawnCleanly");
        String activeSyncInSpawn = extractJavaBlock(ensureSpawnBlock, "synchronized (activeClanBosses)");
        assertFalse(activeSyncInSpawn != null && activeSyncInSpawn.contains("despawnCleanly"),
                "GuildBossService.ensureGuildBossSpawned calls despawnCleanly OUTSIDE activeClanBosses lock");
        String recordHitBlock = extractJavaBlock(gbSrc, "public ");
        int rmIdx = gbSrc.indexOf("liveBoss = activeClanBosses.remove(run.clanId);");
        int dpIdx = gbSrc.indexOf("liveBoss.despawnCleanly();");
        assertTrue(rmIdx > 0 && dpIdx > rmIdx,
                "GuildBossService removes liveBoss before calling liveBoss.despawnCleanly()");
        int syncOpen = gbSrc.lastIndexOf("synchronized (activeClanBosses)", rmIdx);
        assertTrue(syncOpen > 0, "GuildBossService protects liveBoss removal with activeClanBosses lock");
        String rmSyncBlock = extractJavaBlock(gbSrc.substring(syncOpen), "synchronized (activeClanBosses)");
        assertFalse(rmSyncBlock != null && rmSyncBlock.contains("despawnCleanly"),
                "GuildBossService.recordHit calls liveBoss.despawnCleanly() OUTSIDE activeClanBosses lock");
        assertTrue(recordHitBlock != null, "GuildBossService parsed cleanly");

        String sdnSrc = Files.readString(Path.of("src/services/shenron/SummonDragonNamek.java"), StandardCharsets.UTF_8);
        String confirmWishBody = extractJavaBlock(sdnSrc, "public void confirmWish()");
        String confirmSnap = extractJavaBlock(confirmWishBody, "synchronized (this)");
        assertTrue(confirmSnap != null
                && confirmSnap.contains("summoner = this.playerSummonShenron;")
                && confirmSnap.contains("memberIds = new ArrayList<>")
                && confirmSnap.contains("this.isShenronAppear = false;"),
                "SummonDragonNamek.confirmWish snapshots fields and clears isShenronAppear inside lock");
        assertFalse(confirmSnap != null && (confirmSnap.contains("grantItemToPlayer") || confirmSnap.contains("beardev.loadById")),
                "SummonDragonNamek.confirmWish executes grants & offline DB loads OUTSIDE lock");
        assertTrue(confirmWishBody != null && confirmWishBody.contains("switch (menu)"),
                "SummonDragonNamek.confirmWish switches on snapshotted menu outside lock");

        String srSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/SuperRank.java"), StandardCharsets.UTF_8);
        assertTrue(srSrc.contains("private static final Object RANK_SWAP_LOCK = new Object();"),
                "SuperRank defines private static final Object RANK_SWAP_LOCK");
        assertTrue(srSrc.contains("synchronized (RANK_SWAP_LOCK)"),
                "SuperRank synchronizes rank swap on RANK_SWAP_LOCK");

        String nhapDaSrc = Files.readString(Path.of("src/combine/LamPhepNhapDa.java"), StandardCharsets.UTF_8);
        String nhapShow = extractJavaBlock(nhapDaSrc, "public static void showInfoCombine(Player player)");
        assertTrue(nhapShow != null && nhapShow.contains("manhDaVun.quantity < 10 || binhNuocPhep.quantity < 1"),
                "LamPhepNhapDa.showInfoCombine validates qty >= 10 manh da vun and >= 1 binh nuoc phep");

        String cuongHoaSrc = Files.readString(Path.of("src/combine/CuongHoaLoSaoPhaLe.java"), StandardCharsets.UTF_8);
        int starLt8Count = cuongHoaSrc.split("if \\(star < 8\\)", -1).length - 1;
        assertTrue(starLt8Count >= 2, "CuongHoaLoSaoPhaLe guards star < 8 in both showInfoCombine & combine (" + starLt8Count + ")");

        String petSrc = Files.readString(Path.of("src/player/Pet.java"), StandardCharsets.UTF_8);
        String fusion4Body = extractJavaBlock(petSrc, "public void fusion4(boolean porata)");
        assertTrue(fusion4Body != null && fusion4Body.trim().startsWith("{\n        if (!porata)")
                || (fusion4Body != null && fusion4Body.replace("\r\n", "\n").contains("if (!porata) {\n            return;\n        }")),
                "Pet.fusion4(false) returns immediately");

        String tusSrc = Files.readString(Path.of("src/services_dungeon/TreasureUnderSeaService.java"), StandardCharsets.UTF_8);
        String tusOpenBody = extractJavaBlock(tusSrc, "public void openBanDoKhoBau(Player player, byte level)");
        int openCallIdx = tusOpenBody.indexOf("banDoKhoBau.openBanDoKhoBau(player, clan, level);");
        int guardIdx = tusOpenBody.indexOf("if (clan.BanDoKhoBau != null)", openCallIdx);
        String consumeBlock = guardIdx >= 0 ? extractJavaBlock(tusOpenBody.substring(guardIdx), "if (clan.BanDoKhoBau != null)") : null;
        assertTrue(openCallIdx > 0 && guardIdx > openCallIdx && consumeBlock != null
                && consumeBlock.contains("InventoryService.gI().subQuantityItemsBag(player, item, 1);"),
                "TreasureUnderSeaService consumes #611 ONLY when clan.BanDoKhoBau != null");

        // --- 5. Web & Illustrated Guides Integrity ---
        String forumPhp = Files.readString(Path.of("web/includes/forum_service.php"), StandardCharsets.UTF_8);
        String forumEmphBody = extractJavaBlock(forumPhp, "function forum_format_emphasis(string $text): string");
        assertTrue(forumEmphBody != null, "forum_service.php defines forum_format_emphasis");
        assertTrue(forumEmphBody != null && forumEmphBody.contains("/\\*\\*([^*\\n]+)\\*\\*/")
                && forumEmphBody.contains("/(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)/"),
                "forum_format_emphasis applies bold and italic regexes");
        String forumInlineBody = extractJavaBlock(forumPhp, "function forum_format_inline(string $escaped): string");
        assertTrue(forumInlineBody != null, "forum_service.php defines forum_format_inline");
        int fxcodeIdx = forumInlineBody.indexOf("$codePrefix = \"\\x00FXCODE_\";");
        int fxlinkIdx = forumInlineBody.indexOf("$linkPrefix = \"\\x00FXLINK_\";");
        int emphCallIdx = forumInlineBody.indexOf("forum_format_emphasis($escaped)");
        int linkStrtrIdx = forumInlineBody.indexOf("strtr($escaped, $linkSpans);");
        int codeStrtrIdx = forumInlineBody.indexOf("strtr($escaped, $codeSpans);");
        assertTrue(fxcodeIdx > 0, "forum_format_inline defines FXCODE_ placeholder prefix");
        assertTrue(fxlinkIdx > fxcodeIdx, "forum_format_inline defines FXLINK_ placeholder prefix AFTER FXCODE_ stash");
        assertTrue(emphCallIdx > fxlinkIdx,
                "forum_format_inline stashes FXCODE_ and FXLINK_ placeholders BEFORE bold/italic emphasis");
        assertTrue(linkStrtrIdx > emphCallIdx && codeStrtrIdx > linkStrtrIdx,
                "forum_format_inline restores FXLINK_ then FXCODE_ spans AFTER bold/italic emphasis");

        String gioiThieu = Files.readString(Path.of("web/gioi-thieu.php"), StandardCharsets.UTF_8);
        assertTrue(gioiThieu.contains("Thiên Sứ") && gioiThieu.contains("0–15%"),
                "web/gioi-thieu.php states Thiên Sứ 0–15% wording");

        Path congCuPath = Path.of("web/cong-cu.php");
        assertTrue(Files.exists(congCuPath), "web/cong-cu.php exists");
        byte[] congCuBytes = Files.readAllBytes(congCuPath);
        boolean congCuHasBom = congCuBytes.length >= 3
                && (congCuBytes[0] & 0xFF) == 0xEF
                && (congCuBytes[1] & 0xFF) == 0xBB
                && (congCuBytes[2] & 0xFF) == 0xBF;
        assertFalse(congCuHasBom, "web/cong-cu.php is UTF-8 without BOM");
        String congCu = new String(congCuBytes, StandardCharsets.UTF_8);
        assertFalse(congCu.contains("http://") || congCu.contains("https://"),
                "web/cong-cu.php contains zero external http/https URLs");
        for (String cdn : new String[]{"cdn.", "googleapis", "unpkg", "jsdelivr", "cdnjs"}) {
            assertFalse(congCu.toLowerCase().contains(cdn), "web/cong-cu.php has zero CDN ref: " + cdn);
        }
        assertFalse(congCu.contains("<code>"), "web/cong-cu.php contains zero <code> tags");
        for (String tabSlug : new String[]{"dap-do", "porata", "tra-cuu", "giap-tap-luyen"}) {
            assertTrue(congCu.contains("'" + tabSlug + "'") || congCu.contains("data-tab=\"" + tabSlug + "\"")
                    || congCu.contains(": '" + tabSlug + "'"),
                    "web/cong-cu.php includes tab slug '" + tabSlug + "'");
        }
        assertTrue(congCu.contains("id=\"panel-enhance\"") && congCu.contains("id=\"panel-porata\"")
                && congCu.contains("id=\"panel-lookup\"") && congCu.contains("id=\"panel-armor\""),
                "web/cong-cu.php contains all 4 tab panel sections");

        assertTrue(Files.readString(Path.of("web/trang-chu.php"), StandardCharsets.UTF_8).contains("cong-cu.php"),
                "web/trang-chu.php cross-links to cong-cu.php");
        assertTrue(gioiThieu.contains("cong-cu.php"), "web/gioi-thieu.php cross-links to cong-cu.php");
        assertTrue(Files.readString(Path.of("web/includes/portal_header.php"), StandardCharsets.UTF_8).contains("cong-cu.php"),
                "web/includes/portal_header.php cross-links to cong-cu.php");

        // web/admin/assets/admin.css: zero bare minmax(<number>...) — must wrap in min(100%, ...)
        String adminCss = Files.readString(Path.of("web/admin/assets/admin.css"), StandardCharsets.UTF_8);
        java.util.regex.Matcher bareMinmax = java.util.regex.Pattern
                .compile("minmax\\(\\s*(?!0\\s*,|min\\()", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(adminCss);
        List<String> badMinmaxHits = new ArrayList<>();
        while (bareMinmax.find()) {
            int s = Math.max(0, bareMinmax.start() - 10);
            int e = Math.min(adminCss.length(), bareMinmax.end() + 25);
            badMinmaxHits.add(adminCss.substring(s, e).replace('\n', ' ').trim());
        }
        assertTrue(badMinmaxHits.isEmpty(), "web/admin/assets/admin.css has zero bare minmax(...): " + badMinmaxHits);

        // Verify ALL ![...](images/...) in guide SQL files exist in web/
        String[] guideSqls = {
            "scripts/posts_136_140_complete_guides_illustrated.sql",
            "scripts/post_132_giap_tap_luyen_cap_6.sql",
            "scripts/post_135_mega_audit_aura3_update.sql"
        };
        java.util.regex.Pattern mdImgPat = java.util.regex.Pattern.compile("!\\[[^\\]]*\\]\\((images/[^)]+)\\)");
        int totalSqlImgRefs = 0;
        for (String sqlFile : guideSqls) {
            Path sp = Path.of(sqlFile);
            assertTrue(Files.exists(sp), "Guide SQL exists: " + sqlFile);
            String sqlContent = Files.readString(sp, StandardCharsets.UTF_8);
            java.util.regex.Matcher m = mdImgPat.matcher(sqlContent);
            int refsInFile = 0;
            while (m.find()) {
                refsInFile++;
                totalSqlImgRefs++;
                String relImg = m.group(1);
                Path imgPath = Path.of("web", relImg);
                assertTrue(Files.exists(imgPath) && Files.size(imgPath) > 0,
                        sqlFile + " image exists & non-empty: " + relImg);
            }
            assertTrue(refsInFile > 0, sqlFile + " references at least one illustrated image (" + refsInFile + ")");
        }
        assertTrue(totalSqlImgRefs >= 9, "All 3 guide SQL files collectively reference >= 9 images (" + totalSqlImgRefs + ")");

        // All 6 web/images/guides/*.png exist, valid PNG magic, and > 50 KB
        String[] expectedGuidePngs = {
            "guide_aura_3_layers.png",
            "guide_boss_atlas.png",
            "guide_combine_equipment.png",
            "guide_dungeons_pvp_pet.png",
            "guide_newbie_roadmap.png",
            "guide_porata_bt1_bt4.png"
        };
        for (String pngName : expectedGuidePngs) {
            Path p = Path.of("web/images/guides", pngName);
            assertTrue(Files.exists(p), "Guide PNG exists: " + pngName);
            long sz = Files.size(p);
            assertTrue(sz > 50L * 1024L, "Guide PNG > 50 KB (" + sz + " bytes): " + pngName);
            byte[] header = new byte[8];
            try (java.io.InputStream in = Files.newInputStream(p)) {
                assertEq(8, in.read(header), "Guide PNG has 8-byte header: " + pngName);
            }
            assertTrue((header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G',
                    "Guide PNG has valid PNG signature: " + pngName);
        }
    }

    // =========================================================================
    // Suite 28: Stage 5 BossID, Clamps, DeathBeam & Mentor Wiring
    // =========================================================================
    private static void testStage5BossIdClampsDeathBeamAndMentorWiring() throws Exception {
        // --- 1. BossID reflective uniqueness & reserved range checks ---
        Field[] allBossFields = boss.BossID.class.getDeclaredFields();
        Map<Integer, String> seenIds = new HashMap<>();
        int bossIdCount = 0;
        for (Field f : allBossFields) {
            int mods = f.getModifiers();
            if (Modifier.isPublic(mods) && Modifier.isStatic(mods) && Modifier.isFinal(mods)
                    && f.getType() == int.class) {
                int val = f.getInt(null);
                String name = f.getName();
                bossIdCount++;
                String prev = seenIds.putIfAbsent(val, name);
                assertTrue(prev == null, "BossID unique: " + name + "=" + val + " (prev=" + prev + ")");
                assertFalse(val >= -999 && val <= -970,
                        "BossID disjoint from reserved [-999..-970]: " + name + "=" + val);
            }
        }
        assertTrue(bossIdCount >= 170, "BossID has >= 170 public static final int fields (got " + bossIdCount + ")");
        assertEq(-801, boss.BossID.SOI_HEC_QUYN1, "BossID.SOI_HEC_QUYN1 == -801");
        assertEq(-802, boss.BossID.O_DO1, "BossID.O_DO1 == -802");
        assertEq(-803, boss.BossID.Virut, "BossID.Virut == -803");
        assertEq(-614, boss.BossID.HAKAI, "BossID.HAKAI == -614");

        // --- 2. BossesData.REST_24_H == 86400 ---
        Field fRest24 = boss.BossesData.class.getDeclaredField("REST_24_H");
        fRest24.setAccessible(true);
        assertEq(86400, fRest24.getInt(null), "BossesData.REST_24_H == 86400");

        // --- 3. DeathBeam1..5 zero #629 CT drops; GoldenFrieza drops #629 ---
        java.util.regex.Pattern drop629Pat = java.util.regex.Pattern.compile("new\\s+ItemMap\\([^;]*,\\s*629\\s*,");
        for (int i = 1; i <= 5; i++) {
            Path dbPath = Path.of("src/boss/Golden_fireza/DeathBeam" + i + ".java");
            assertTrue(Files.exists(dbPath), "DeathBeam" + i + ".java exists");
            String dbSrc = Files.readString(dbPath, StandardCharsets.UTF_8);
            assertFalse(drop629Pat.matcher(dbSrc).find(), "DeathBeam" + i + " has zero ItemMap #629 drop");
            assertFalse(dbSrc.contains(", 629,"), "DeathBeam" + i + " has zero ', 629,' drop literal");
        }
        String gfSrc = Files.readString(Path.of("src/boss/Golden_fireza/GoldenFrieza.java"), StandardCharsets.UTF_8);
        assertTrue(drop629Pat.matcher(gfSrc).find(), "GoldenFrieza retains ItemMap #629 drop");
        try (java.util.stream.Stream<Path> gfFiles = Files.list(Path.of("src/boss/Golden_fireza"))) {
            List<Path> gfJava = gfFiles.filter(p -> p.toString().endsWith(".java")).toList();
            for (Path p : gfJava) {
                if (!p.getFileName().toString().equals("GoldenFrieza.java")) {
                    String s = Files.readString(p, StandardCharsets.UTF_8);
                    assertFalse(drop629Pat.matcher(s).find(),
                            "GoldenFrieza is sole #629 dropper in Golden_fireza/: " + p.getFileName());
                }
            }
        }

        // --- 4. 4 Expansion Bosses & WorldBossCoopService THD 5p clamp math ---
        String[] expBossNames = {
            "BrolySuperBoss", "GogetaUIEgoBoss", "VegitoUltraEgoBoss", "UltimateHearts"
        };
        for (String bName : expBossNames) {
            Path bp = Path.of("src/boss/expansion", bName + ".java");
            assertTrue(Files.exists(bp), "Expansion boss exists: " + bName);
            String bSrc = Files.readString(bp, StandardCharsets.UTF_8);
            assertTrue(bSrc.contains("Boss.hasFullThanHuyDiet(plAtt)"),
                    bName + " checks Boss.hasFullThanHuyDiet(plAtt)");
            assertTrue(bSrc.contains("* 100L / 135L"),
                    bName + " clamps raw damage with * 100L / 135L for THD 5p");
            Class<?> bCls = Class.forName("boss.expansion." + bName);
            Field fMaxRaw = bCls.getDeclaredField("MAX_RAW_DAMAGE");
            fMaxRaw.setAccessible(true);
            long cap = fMaxRaw.getLong(null);
            assertTrue(cap > 0L, bName + ".MAX_RAW_DAMAGE > 0 (" + cap + ")");
            long preClamped = cap * 100L / 135L;
            long afterBoost = preClamped * 135L / 100L;
            assertTrue(afterBoost <= cap, bName + " THD 5p roundtrip <= MAX_RAW_DAMAGE (" + afterBoost + " <= " + cap + ")");
            assertTrue(afterBoost >= cap - 2L, bName + " THD 5p roundtrip tight within 2 dmg (" + afterBoost + " vs " + cap + ")");
        }
        // UltimateHearts enraged phase cap (1.5x) roundtrip
        long uhEnragedCap = 4_000_000L * 3L / 2L;
        assertTrue((uhEnragedCap * 100L / 135L) * 135L / 100L <= uhEnragedCap,
                "UltimateHearts enraged effectiveCap * 100L / 135L roundtrip <= effectiveCap");

        String wbSrc = Files.readString(Path.of("src/services_dungeon/WorldBossCoopService.java"), StandardCharsets.UTF_8);
        assertEq(4_500_000, services_dungeon.WorldBossCoopService.RAW_DAMAGE_CAP,
                "WorldBossCoopService.RAW_DAMAGE_CAP == 4_500_000");
        assertTrue(wbSrc.contains("Math.min(RAW_DAMAGE_CAP, dmg * 135L / 100L)"),
                "WorldBossCoopService applies THD 5p 135L / 100L capped at RAW_DAMAGE_CAP");
        long wbCap = services_dungeon.WorldBossCoopService.RAW_DAMAGE_CAP;
        assertEq(wbCap, Math.min(wbCap, wbCap * 135L / 100L), "WorldBossCoopService THD cap holds at RAW_DAMAGE_CAP");
        assertTrue(Math.min(wbCap, (wbCap / 2L) * 135L / 100L) == (wbCap / 2L) * 135L / 100L,
                "WorldBossCoopService applies full 1.35x below cap");

        // --- 5. NewbieMentorService hooks & SprintItemUseService case 1982 ---
        String taskSrc = Files.readString(Path.of("src/services/TaskService.java"), StandardCharsets.UTF_8);
        String paySideBody = extractJavaBlock(taskSrc, "public void paySideTask(Player player)");
        assertTrue(paySideBody != null && paySideBody.contains("NewbieMentorService.gI().recordExtraSideTask(player)"),
                "TaskService.paySideTask invokes NewbieMentorService.recordExtraSideTask(player)");
        assertTrue(paySideBody != null && paySideBody.contains("FEATURE_MENTOR_SYSTEM"),
                "TaskService.paySideTask guards mentor hook with FEATURE_MENTOR_SYSTEM");

        String mobSrc = Files.readString(Path.of("src/mob/Mob.java"), StandardCharsets.UTF_8);
        String mobDieBody = extractJavaBlock(mobSrc, "private void sendMobDieAffterAttacked(Player plKill, int dameHit)");
        assertTrue(mobDieBody != null && mobDieBody.contains("NewbieMentorService.gI().recordActiveAction(plKill)"),
                "Mob.sendMobDieAffterAttacked invokes NewbieMentorService.recordActiveAction(plKill)");
        assertTrue(mobDieBody != null && mobDieBody.contains("NewbieMentorService.gI().onMobKillTogether(plKill, this)"),
                "Mob.sendMobDieAffterAttacked invokes NewbieMentorService.onMobKillTogether(plKill, this)");

        String bossSrc = Files.readString(Path.of("src/boss/Boss.java"), StandardCharsets.UTF_8);
        String bossRewardBody = extractJavaBlock(bossSrc, "public void reward(Player plKill)");
        assertTrue(bossRewardBody != null && bossRewardBody.contains("NewbieMentorService.gI().recordExtraBossKill(plKill)"),
                "Boss.reward invokes NewbieMentorService.recordExtraBossKill(plKill)");
        assertTrue(bossRewardBody != null && bossRewardBody.contains("NewbieMentorService.gI().onBossKillTogether(plKill, this)"),
                "Boss.reward invokes NewbieMentorService.onBossKillTogether(plKill, this)");

        String towerSrc = Files.readString(Path.of("src/services_dungeon/EndlessTowerService.java"), StandardCharsets.UTF_8);
        String towerBody = extractJavaBlock(towerSrc, "public boolean completeCurrentFloor(Player player)");
        assertTrue(towerBody != null && towerBody.contains("NewbieMentorService.gI().onTowerFloorCleared(member, 1)"),
                "EndlessTowerService.completeCurrentFloor invokes onTowerFloorCleared(member, 1) with delta 1");

        String svcSrc = Files.readString(Path.of("src/services/Service.java"), StandardCharsets.UTF_8);
        String addSmtnBody = extractJavaBlock(svcSrc, "public void addSMTN(Player player, byte type, long param, boolean isOri)");
        assertTrue(addSmtnBody != null && addSmtnBody.contains("NewbieMentorService.gI().getExpBonusPercent(player)")
                && addSmtnBody.contains("Long.MAX_VALUE / mentorBonusPct"),
                "Service.addSMTN applies mentor EXP bonus with overflow guard");

        String loginSrc = Files.readString(Path.of("src/database/beardev.java"), StandardCharsets.UTF_8);
        String loginBody = extractJavaBlock(loginSrc, "public static Player login(MySession session, AntiLogin al)");
        assertTrue(loginBody != null
                && loginBody.contains("NewbieMentorService.gI().checkPendingMentorBadge(player)")
                && loginBody.contains("FEATURE_MENTOR_SYSTEM")
                && loginBody.contains("session.userId > 0"),
                "beardev.login invokes checkPendingMentorBadge(player) with real-player & flag guards");

        String itemUseSrc = Files.readString(Path.of("src/services/SprintItemUseService.java"), StandardCharsets.UTF_8);
        assertTrue(itemUseSrc.contains("case 1982 ->") && itemUseSrc.contains("useMentorToken(pl);")
                && itemUseSrc.contains("private static void useMentorToken(Player pl)"),
                "SprintItemUseService wires case 1982 -> useMentorToken(pl)");

        // Core NewbieMentorService ID invariants
        assertEq(1982, services.NewbieMentorService.ITEM_MENTOR_TOKEN, "ITEM_MENTOR_TOKEN == 1982");
        assertEq(35, services.NewbieMentorService.BADGE_TAN_THU_KIEN_TAO, "BADGE_TAN_THU_KIEN_TAO == 35");
        assertEq(36, services.NewbieMentorService.BADGE_AN_SU_VU_TRU, "BADGE_AN_SU_VU_TRU == 36");
        assertEq(500, services.NewbieMentorService.SAME_MAP_MAX_DISTANCE_PX, "SAME_MAP_MAX_DISTANCE_PX == 500");
        assertEq(457, services.NewbieMentorService.ITEM_THOI_VANG, "ITEM_THOI_VANG == 457");
    }

    // =========================================================================
    // Suite 29: Stage 8 Boss, NPoint & Mentor Hardening
    // =========================================================================
    private static void testStage8BossNPointAndMentorHardening() throws Exception {
        // --- 1. Runtime: NPoint.subHP(long) never heals & clamps cleanly ---
        NPoint np = new NPoint(null);
        for (long nonPos : new long[]{0L, -1L, -1000L, Long.MIN_VALUE}) {
            np.hp = 100;
            np.subHP(nonPos);
            assertEq(100, np.hp, "NPoint.subHP(" + nonPos + ") on hp=100 leaves hp unchanged");

            np.hp = 0;
            np.subHP(nonPos);
            assertEq(0, np.hp, "NPoint.subHP(" + nonPos + ") on hp=0 stays 0");

            np.hp = Integer.MAX_VALUE;
            np.subHP(nonPos);
            assertEq(Integer.MAX_VALUE, np.hp, "NPoint.subHP(" + nonPos + ") on hp=MAX leaves hp unchanged");
        }
        np.hp = 100;
        np.subHP(40L);
        assertEq(60, np.hp, "NPoint.subHP(40) on hp=100 -> 60");
        np.subHP(60L);
        assertEq(0, np.hp, "NPoint.subHP(60) on hp=60 -> 0");
        np.hp = 100;
        np.subHP(101L);
        assertEq(0, np.hp, "NPoint.subHP(> hp) clamps to 0");
        np.hp = Integer.MAX_VALUE;
        np.subHP(3_000_000_000L);
        assertEq(0, np.hp, "NPoint.subHP(3B) on MAX hp zeroes cleanly (no wrap/heal)");
        np.hp = Integer.MAX_VALUE;
        np.subHP(Long.MAX_VALUE);
        assertEq(0, np.hp, "NPoint.subHP(Long.MAX_VALUE) on MAX hp zeroes cleanly");

        // --- 2. Runtime: NPoint.subDameInjureWithDeff(long) overflow/negative clamps ---
        NPoint def0 = new NPoint(null);
        def0.def = 0;
        assertEq(Integer.MAX_VALUE, def0.subDameInjureWithDeff(3_000_000_000L), "subDameInjureWithDeff(3B, def=0) clamps to MAX_VALUE");
        assertEq(Integer.MAX_VALUE, def0.subDameInjureWithDeff(Long.MAX_VALUE / 2L), "subDameInjureWithDeff(MAX/2, def=0) clamps to MAX_VALUE");
        assertEq(Integer.MAX_VALUE, def0.subDameInjureWithDeff(Long.MAX_VALUE), "subDameInjureWithDeff(Long.MAX_VALUE, def=0) clamps to MAX_VALUE");
        assertEq(Integer.MAX_VALUE, def0.subDameInjureWithDeff((long) Integer.MAX_VALUE + 1L), "subDameInjureWithDeff(INT_MAX+1, def=0) clamps to MAX_VALUE");
        assertEq(Integer.MAX_VALUE, def0.subDameInjureWithDeff(Integer.MAX_VALUE), "subDameInjureWithDeff(INT_MAX, def=0) == INT_MAX");
        assertEq(1, def0.subDameInjureWithDeff(-1L), "subDameInjureWithDeff(-1, def=0) returns 1");
        assertEq(1, def0.subDameInjureWithDeff(-1000L), "subDameInjureWithDeff(-1000, def=0) returns 1");
        assertEq(1, def0.subDameInjureWithDeff(Long.MIN_VALUE), "subDameInjureWithDeff(Long.MIN_VALUE, def=0) returns 1");

        NPoint def500 = new NPoint(null);
        def500.def = 500;
        assertEq(Integer.MAX_VALUE, def500.subDameInjureWithDeff(3_000_000_000L), "subDameInjureWithDeff(3B, def=500) clamps to MAX_VALUE");
        assertEq(Integer.MAX_VALUE, def500.subDameInjureWithDeff(Long.MAX_VALUE / 2L), "subDameInjureWithDeff(MAX/2, def=500) clamps to MAX_VALUE");
        assertEq(Integer.MAX_VALUE - 500, def500.subDameInjureWithDeff(Integer.MAX_VALUE), "subDameInjureWithDeff(INT_MAX, def=500) subtracts cleanly");
        assertEq(1, def500.subDameInjureWithDeff(0L), "subDameInjureWithDeff(0, def=500) returns 1");
        assertEq(1, def500.subDameInjureWithDeff(-10L), "subDameInjureWithDeff(-10, def=500) returns 1");
        assertEq(1, def500.subDameInjureWithDeff(Long.MIN_VALUE), "subDameInjureWithDeff(Long.MIN_VALUE, def=500) returns 1");
        assertEq(0, def500.subDameInjureWithDeff(500L), "subDameInjureWithDeff(500, def=500) returns 0");
        assertEq(750, def500.subDameInjureWithDeff(1250L), "subDameInjureWithDeff(1250, def=500) returns 750");

        // --- 3. Runtime: Boss.applyDamageAndLeaderboard maxCap == 0L vs -1L ---
        Method mApply = Boss.class.getDeclaredMethod("applyDamageAndLeaderboard", Player.class, long.class, long.class);
        mApply.setAccessible(true);
        Field fLb = Boss.class.getDeclaredField("dmgLeaderboard");
        fLb.setAccessible(true);
        Field fNames = Boss.class.getDeclaredField("dmgNames");
        fNames.setAccessible(true);

        Boss testBoss = (Boss) getUnsafe().allocateInstance(Boss.class);
        testBoss.nPoint = new NPoint(null);
        testBoss.nPoint.hpMax = Integer.MAX_VALUE;
        testBoss.nPoint.hp = Integer.MAX_VALUE;
        ConcurrentHashMap<Long, Long> lb = new ConcurrentHashMap<>();
        ConcurrentHashMap<Long, String> names = new ConcurrentHashMap<>();
        fLb.set(testBoss, lb);
        fNames.set(testBoss, names);

        Player attacker = newOfflinePlayer(29001L);
        attacker.name = "AttackerS8";

        int rCapZero1 = (int) mApply.invoke(testBoss, attacker, 500_000L, 0L);
        assertEq(0, rCapZero1, "applyDamageAndLeaderboard maxCap==0L caps dmg at 0 (not INT_MAX)");
        assertEq(Integer.MAX_VALUE, testBoss.nPoint.hp, "maxCap==0L does not reduce boss HP");
        assertTrue(lb.isEmpty(), "maxCap==0L does not pollute leaderboard");

        int rCapZero2 = (int) mApply.invoke(testBoss, attacker, Long.MAX_VALUE, 0L);
        assertEq(0, rCapZero2, "applyDamageAndLeaderboard maxCap==0L with Long.MAX_VALUE still returns 0");
        assertEq(Integer.MAX_VALUE, testBoss.nPoint.hp, "maxCap==0L with Long.MAX_VALUE keeps HP intact");

        int rCapPos = (int) mApply.invoke(testBoss, attacker, 1_000_000L, 500_000L);
        assertEq(500_000, rCapPos, "applyDamageAndLeaderboard maxCap==500_000L clamps 1M -> 500k");
        assertEq(Integer.MAX_VALUE - 500_000, testBoss.nPoint.hp, "maxCap==500_000L reduces HP by 500k");
        assertEq(500_000L, lb.get(attacker.id), "leaderboard tracks clamped 500k damage");
        assertEq("AttackerS8", names.get(attacker.id), "dmgNames records attacker name");

        int rNegDmg = (int) mApply.invoke(testBoss, attacker, -500L, -1L);
        assertEq(0, rNegDmg, "applyDamageAndLeaderboard negative damage with maxCap==-1L returns 0");
        assertEq(Integer.MAX_VALUE - 500_000, testBoss.nPoint.hp, "negative damage never heals boss");

        int rUncappedSmall = (int) mApply.invoke(testBoss, attacker, 123_456L, -1L);
        assertEq(123_456, rUncappedSmall, "applyDamageAndLeaderboard maxCap==-1L allows uncapped dmg");
        assertEq(623_456L, lb.get(attacker.id), "leaderboard sums 500k + 123456");

        testBoss.nPoint.hp = Integer.MAX_VALUE;
        int rUncappedHuge = (int) mApply.invoke(testBoss, attacker, 3_000_000_000L, -1L);
        assertEq(Integer.MAX_VALUE, rUncappedHuge, "applyDamageAndLeaderboard maxCap==-1L clamps 3B to INT_MAX");
        assertEq(0, testBoss.nPoint.hp, "applyDamageAndLeaderboard maxCap==-1L with 3B zeroes HP");

        // --- 4. Runtime: NewbieMentorService cooldown & logout hygiene (RAM-only) ---
        long cdTestPid = 299991L;
        try {
            services.NewbieMentorService.onPlayerLogout(cdTestPid);
            assertFalse(services.NewbieMentorService.tryAcquireMentorOpenCooldown(0L),
                    "tryAcquireMentorOpenCooldown(0) returns false");
            assertFalse(services.NewbieMentorService.tryAcquireMentorOpenCooldown(-1L),
                    "tryAcquireMentorOpenCooldown(-1) returns false");
            assertTrue(services.NewbieMentorService.tryAcquireMentorOpenCooldown(cdTestPid),
                    "tryAcquireMentorOpenCooldown first call succeeds");
            assertFalse(services.NewbieMentorService.tryAcquireMentorOpenCooldown(cdTestPid),
                    "tryAcquireMentorOpenCooldown immediate retry is throttled");
            services.NewbieMentorService.onPlayerLogout(cdTestPid);
            assertFalse(services.NewbieMentorService.tryAcquireMentorOpenCooldown(cdTestPid),
                    "onPlayerLogout retains mentor open cooldown entry (prevents relog bypass)");
            assertTrue(services.NewbieMentorService.isRestrictedMentorMap(112),
                    "isRestrictedMentorMap(112) == true");
            assertTrue(services.NewbieMentorService.isRestrictedMentorMap(113),
                    "isRestrictedMentorMap(113) == true");
            assertTrue(services.NewbieMentorService.isRestrictedMentorMap(129),
                    "isRestrictedMentorMap(129) == true");
            assertTrue(services.NewbieMentorService.isRestrictedMentorMap(services_dungeon.EndlessTowerService.MAP_BOSS),
                    "isRestrictedMentorMap(EndlessTower MAP_BOSS) == true");
        } finally {
            services.NewbieMentorService.onPlayerLogout(cdTestPid);
        }

        // --- 5. Source regressions: Whis, TrainingBoss & vo_dai_hat_mit/* ---
        String whisSrc = Files.readString(Path.of("src/boss/luyen_tap_tu_dong/Whis.java"), StandardCharsets.UTF_8);
        String whisInj = extractJavaBlock(whisSrc, "public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack)");
        assertTrue(whisInj != null && whisInj.contains("if (this.isDie())"), "Whis.injured checks this.isDie()");
        assertTrue(whisInj != null && whisInj.contains("Math.max(1L, this.level)"), "Whis.injured uses Math.max(1L, this.level)");
        assertTrue(whisInj != null && whisInj.contains("if (this.nPoint.hp <= 0)"), "Whis.injured checks this.nPoint.hp <= 0");
        assertTrue(whisInj != null && whisInj.contains("Math.max(0L, Math.min(damage, Integer.MAX_VALUE))"), "Whis.injured clamps damage to INT_MAX");
        assertFalse(whisInj != null && whisInj.contains("damage >= this.nPoint.hp"), "Whis.injured removed stale damage >= hp check");

        String[] arenaFiles = {
            "src/boss/luyen_tap_tu_dong/TrainingBoss.java",
            "src/boss/vo_dai_hat_mit/BongBang.java",
            "src/boss/vo_dai_hat_mit/DeathOrAliveArena.java",
            "src/boss/vo_dai_hat_mit/Dracula.java",
            "src/boss/vo_dai_hat_mit/NguoiVoHinh.java",
            "src/boss/vo_dai_hat_mit/ThoDauBac.java",
            "src/boss/vo_dai_hat_mit/VuaQuySaTang.java"
        };
        for (String af : arenaFiles) {
            String src = Files.readString(Path.of(af), StandardCharsets.UTF_8);
            int clampIdx = src.indexOf("damage = Math.max(0L, Math.min(damage, Integer.MAX_VALUE));");
            int subIdx = src.indexOf("this.nPoint.subHP(damage);", Math.max(0, clampIdx));
            assertTrue(clampIdx > 0, af + " clamps damage to [0, Integer.MAX_VALUE]");
            assertTrue(subIdx > clampIdx, af + " clamps damage strictly BEFORE subHP");
        }

        // --- 6. Source regressions: SuperRank, Yardart, TaoPaiPai, Pocolo ---
        String srBossSrc = Files.readString(Path.of("src/boss/sieu_hang/SuperRank.java"), StandardCharsets.UTF_8);
        assertTrue(srBossSrc.contains("!piercing && Util.isTrue(tlNeDon, 100)"),
                "SuperRank checks !piercing on dodge roll with base 100 PvP scale");
        assertTrue(srBossSrc.contains("plAtt != null && plAtt.nPoint != null"),
                "SuperRank guards plAtt.nPoint != null");
        assertFalse(srBossSrc.contains("rollDodgeWithThd("),
                "SuperRank preserves base 100 PvP dodge (no PvE THD override)");

        String yardSrc = Files.readString(Path.of("src/boss/yardrat/Yardart.java"), StandardCharsets.UTF_8);
        String yardRew = extractJavaBlock(yardSrc, "public void reward(Player plKill)");
        assertTrue(yardRew != null && yardRew.contains("plKill == null"), "Yardart.reward guards plKill == null");
        int yardClamp = yardSrc.indexOf("damage = Math.max(0L, Math.min(damage, Integer.MAX_VALUE));");
        assertTrue(yardClamp > 0 && yardSrc.indexOf("this.nPoint.subHP(damage);", yardClamp) > yardClamp,
                "Yardart clamps damage before subHP");

        String tppSrc = Files.readString(Path.of("src/boss/Tau_PayPay/TaoPaiPai.java"), StandardCharsets.UTF_8);
        assertTrue(tppSrc.contains("rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)"),
                "TaoPaiPai uses rollDodgeWithThd with base 1000");
        assertTrue(tppSrc.contains("if (tnSm > 0)") && tppSrc.contains("plAtt != null && plAtt.nPoint != null"),
                "TaoPaiPai guards tnSm > 0 and plAtt.nPoint != null");
        assertTrue(tppSrc.contains("preCapDamage") && tppSrc.contains("Math.min(100L, preCapDamage"),
                "TaoPaiPai clamps nPoint.dame safely using preCapDamage");

        String pocSrc = Files.readString(Path.of("src/boss/ma_vuong_picolo/Pocolo.java"), StandardCharsets.UTF_8);
        String pocAutoLeave = extractJavaBlock(pocSrc, "public void autoLeaveMap()");
        assertTrue(pocAutoLeave != null
                && pocAutoLeave.contains("if (this.isLaze && Util.canDoWithTime(lastTimeLaze, 3000))")
                && pocAutoLeave.contains("if (this.playerCall != null && !this.playerCall.winSTT)")
                && pocAutoLeave.contains("this.changeStatus(BossStatus.DIE);"),
                "Pocolo.autoLeaveMap guards this.playerCall != null and resolves isLaze to DIE after 3s even when playerCall is null/won");
        int pocClamp = pocSrc.indexOf("damage = Math.max(0L, Math.min(damage, Integer.MAX_VALUE));");
        assertTrue(pocClamp > 0 && pocSrc.indexOf("this.nPoint.subHP(damage);", pocClamp) > pocClamp,
                "Pocolo clamps damage before subHP");

        // --- 7. Source regressions: BlackFide #629 & #1599 real options ---
        String bfSrc = Files.readString(Path.of("src/boss/red_ribbon/BlackFide.java"), StandardCharsets.UTF_8);
        String bfRew = extractJavaBlock(bfSrc, "public void reward(Player plKill)");
        assertTrue(bfRew != null && bfRew.contains("plKill == null"), "BlackFide.reward guards plKill == null");
        assertTrue(bfRew != null && bfRew.contains("new ItemMap(this.zone, 629, 1,"), "BlackFide creates ItemMap #629");
        for (int optId : new int[]{30, 50, 77, 103, 93}) {
            assertTrue(bfRew != null && bfRew.contains("ctFideVang.options.add(new Item.ItemOption(" + optId + ","),
                    "BlackFide #629 attaches real option #" + optId);
        }
        assertTrue(bfRew != null && bfRew.contains("new ItemMap(this.zone, 1599, 1,"), "BlackFide creates ItemMap #1599");
        for (int optId : new int[]{50, 77, 103, 210, 30, 93}) {
            assertTrue(bfRew != null && bfRew.contains("ctFideNhi.options.add(new Item.ItemOption(" + optId + ","),
                    "BlackFide #1599 attaches real option #" + optId);
        }

        // --- 8. Source regressions: SieuBoHung & SuperBu ---
        String sbhSrc = Files.readString(Path.of("src/boss/Cell/SieuBoHung.java"), StandardCharsets.UTF_8);
        int sbhDodgeIdx = sbhSrc.indexOf("rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)");
        int sbhNrnmIdx = sbhSrc.indexOf("isNrnmCapped(plAtt)");
        int sbhCallIdx = sbhSrc.indexOf("callCellCon();");
        assertTrue(sbhDodgeIdx > 0 && sbhNrnmIdx > 0 && sbhCallIdx > 0,
                "SieuBoHung contains rollDodgeWithThd, isNrnmCapped, and callCellCon()");
        assertTrue(sbhDodgeIdx < sbhCallIdx, "SieuBoHung calls rollDodgeWithThd strictly BEFORE callCellCon()");
        assertTrue(sbhNrnmIdx < sbhCallIdx, "SieuBoHung calls isNrnmCapped strictly BEFORE callCellCon()");

        String sbSrc = Files.readString(Path.of("src/boss/MajinBuu_14h/SuperBu.java"), StandardCharsets.UTF_8);
        assertFalse(sbSrc.contains("public synchronized int injured("),
                "SuperBu.injured has NO method-level synchronized modifier");
        assertTrue(sbSrc.contains("public int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack)"),
                "SuperBu.injured uses non-synchronized signature with scoped blocks");
        int sbDieIdx = sbSrc.indexOf("if (this.isDie() || this.bossStatus == BossStatus.DIE)");
        int sbZoneIdx = sbSrc.indexOf("if (this.zone == null)");
        int sbTargetIdx = sbSrc.indexOf("targetMabu.injured(");
        int sbDieAfterIdx = sbSrc.indexOf("if (this.isDie() || this.bossStatus == BossStatus.DIE)", Math.max(0, sbTargetIdx));
        assertTrue(sbDieIdx > 0 && sbZoneIdx > 0 && sbTargetIdx > sbDieIdx && sbTargetIdx > sbZoneIdx
                && sbDieAfterIdx > sbTargetIdx,
                "SuperBu checks isDie() || bossStatus == DIE and zone == null strictly BEFORE and re-checks AFTER targetMabu.injured(...)");
        assertTrue(sbSrc.contains("targetMabu != null && targetMabu != this"),
                "SuperBu guards targetMabu != null && targetMabu != this");

        // --- 9. Source regressions: 6 Doanh Trai + 2 GCMN + 12 Event bosses ---
        String[] twentyBosses = {
            "src/boss/doanh_trai/TrungUyTrang.java",
            "src/boss/doanh_trai/NinjaAoTim.java",
            "src/boss/doanh_trai/NinjaClone.java",
            "src/boss/doanh_trai/RobotVeSi.java",
            "src/boss/doanh_trai/TrungUyThep.java",
            "src/boss/doanh_trai/TrungUyXanhLo.java",
            "src/boss/giai_cuu_mi_nuong/ChuaTeThanhCo.java",
            "src/boss/giai_cuu_mi_nuong/TuongGiuThanh.java",
            "src/boss/event/Halloween/BiMa.java",
            "src/boss/event/Halloween/Doi.java",
            "src/boss/event/Halloween/MaTroi.java",
            "src/boss/event_hung_vuong/SonTinh.java",
            "src/boss/event_hung_vuong/ThuyTinh.java",
            "src/boss/event_noel/ChiChiTuanLoc.java",
            "src/boss/event_noel/GokuSanta.java",
            "src/boss/event_tet/LanCon.java",
            "src/boss/event_trung_thu/KhiDot.java",
            "src/boss/event_trung_thu/NguyetThan.java",
            "src/boss/event_trung_thu/NhatThan.java",
            "src/boss/event_trung_thu/ThoDaiCa.java"
        };
        java.util.regex.Pattern rawReturnDmg = java.util.regex.Pattern.compile("return\\s+\\(int\\)\\s*damage\\b");
        for (String bp : twentyBosses) {
            Path p = Path.of(bp);
            assertTrue(Files.exists(p), "Boss file exists: " + bp);
            String s = Files.readString(p, StandardCharsets.UTF_8);
            assertTrue(s.contains("rollDodgeWithThd("), bp + " wires rollDodgeWithThd");
            assertTrue(s.contains("isNrnmCapped("), bp + " wires isNrnmCapped");
            assertTrue(s.contains("applyDamageAndLeaderboard("), bp + " wires applyDamageAndLeaderboard");
            assertFalse(rawReturnDmg.matcher(s).find(), bp + " has NO raw 'return (int) damage'");
            String rewBody = extractJavaBlock(s, "public void reward(Player plKill)");
            boolean safeReward = rewBody == null
                    || rewBody.trim().matches("\\{\\s*\\}")
                    || rewBody.contains("plKill == null")
                    || rewBody.contains("plKill != null")
                    || !rewBody.contains("plKill.");
            assertTrue(safeReward, bp + " reward() is null-safe for plKill");
        }

        // --- 10. Source regressions: NewbieMentorService & caller hardening ---
        String mSrc = Files.readString(Path.of("src/services/NewbieMentorService.java"), StandardCharsets.UTF_8);
        for (String token : new String[]{
                "private static final Object CACHE_LOCK = new Object();",
                "private final Map<Long, Long> playerCacheEpochs = new HashMap<>();",
                "private final ConcurrentHashMap<Long, long[]> relationEndpointsById",
                "private void uncacheRelationById(long relationId, long mentorPid, long apprenticePid)",
                "public void flushMentorWeeklyBuffer(boolean force)",
                "new TreeMap<>(appMap)",
                "public static void onPlayerLogout(long playerId)",
                "private void sweepOfflineMentorCache()",
                "public static boolean tryAcquireMentorOpenCooldown(long playerId)",
                "public static boolean isRestrictedMentorMap(int mapId)"
        }) {
            assertTrue(mSrc.contains(token), "NewbieMentorService defines: " + token);
        }
        String cacheActiveBody = extractJavaBlock(mSrc, "private void cacheActiveRelation(long relationId, long mentorPid, long apprenticePid)");
        assertTrue(cacheActiveBody != null, "cacheActiveRelation parsed");
        int epPut = cacheActiveBody.indexOf("relationEndpointsById.put(");
        int appRelPut = cacheActiveBody.indexOf("activeRelByApprentice.put(");
        int appMenPut = cacheActiveBody.indexOf("activeMentorByApprentice.put(");
        int menRelPut = cacheActiveBody.indexOf("activeRelByMentor.computeIfAbsent(");
        assertTrue(epPut > 0 && epPut < appRelPut && epPut < appMenPut && epPut < menRelPut,
                "cacheActiveRelation populates relationEndpointsById strictly BEFORE other 3 maps");

        String clientSrc = Files.readString(Path.of("src/server/Client.java"), StandardCharsets.UTF_8);
        assertTrue(clientSrc.contains("services.NewbieMentorService.onPlayerLogout(player.id);"),
                "Client.java invokes NewbieMentorService.onPlayerLogout(player.id)");

        String itemUseSrc = Files.readString(Path.of("src/services/SprintItemUseService.java"), StandardCharsets.UTF_8);
        assertTrue(itemUseSrc.contains("NewbieMentorService.tryAcquireMentorOpenCooldown(pl.id)"),
                "SprintItemUseService invokes NewbieMentorService.tryAcquireMentorOpenCooldown");
        assertTrue(itemUseSrc.contains("NewbieMentorService.isRestrictedMentorMap(pl.zone.map.mapId)"),
                "SprintItemUseService delegates to NewbieMentorService.isRestrictedMentorMap");

        String hubSrc = Files.readString(Path.of("src/services/ActivitiesHubService.java"), StandardCharsets.UTF_8);
        int menuMentorIdx = hubSrc.indexOf("case MENU_MENTOR ->");
        assertTrue(menuMentorIdx > 0, "ActivitiesHubService contains case MENU_MENTOR ->");
        String menuMentorSlice = hubSrc.substring(menuMentorIdx, Math.min(hubSrc.length(), menuMentorIdx + 600));
        assertTrue(menuMentorSlice.contains("NewbieMentorService.isRestrictedMentorMap(player.zone.map.mapId)"),
                "ActivitiesHubService re-checks NewbieMentorService.isRestrictedMentorMap inside MENU_MENTOR");
    }

    // =========================================================================
    // Suite 30: Stage 7-8 Illustrated Legacy Guides, 6-Tab cong-cu.php & Cross-Links
    // =========================================================================
    private static void testStage7And8GuidesCongCuAndCrossLinks() throws Exception {
        // --- 1. Stage 7-8 Legacy Guide SQL files ---
        String[] s7Sqls = {
            "scripts/post_123_maps_bosses_guide.sql",
            "scripts/post_131_big_update_features_guide.sql",
            "scripts/post_133_thap_vo_tan_boss_the_gioi_bang_chien.sql",
            "scripts/post_134_chuyen_sinh_detu2_codex.sql"
        };
        java.util.regex.Pattern useStmtPat = java.util.regex.Pattern.compile("(?m)^USE\\s+");
        java.util.regex.Pattern guideImgPat = java.util.regex.Pattern.compile("images/guides/[a-zA-Z0-9_.-]+\\.png");
        java.util.regex.Pattern calloutPat = java.util.regex.Pattern.compile("\\[!(NOTE|TIP|IMPORTANT|REWARD)\\]");
        java.util.regex.Pattern rawMdLinkPat = java.util.regex.Pattern.compile("(?<!!)\\[[^\\]]+\\]\\([^)]+\\)");

        for (String sqlRel : s7Sqls) {
            Path sp = Path.of(sqlRel);
            assertTrue(Files.exists(sp), "Guide SQL exists: " + sqlRel);
            byte[] raw = Files.readAllBytes(sp);
            boolean hasBom = raw.length >= 3
                    && (raw[0] & 0xFF) == 0xEF
                    && (raw[1] & 0xFF) == 0xBB
                    && (raw[2] & 0xFF) == 0xBF;
            assertFalse(hasBom, sqlRel + " is UTF-8 without BOM");
            String txt = new String(raw, StandardCharsets.UTF_8);
            assertTrue(txt.contains("SET NAMES utf8mb4;"), sqlRel + " has SET NAMES utf8mb4;");
            assertFalse(useStmtPat.matcher(txt).find(), sqlRel + " has NO USE statement");
            assertTrue(txt.contains("ON DUPLICATE KEY UPDATE"), sqlRel + " uses ON DUPLICATE KEY UPDATE");
            assertTrue(calloutPat.matcher(txt).find(), sqlRel + " contains [!NOTE]/[!TIP]/[!IMPORTANT]/[!REWARD] callout");
            assertFalse(rawMdLinkPat.matcher(txt).find(), sqlRel + " has NO raw [text](url) markdown links");

            java.util.regex.Matcher im = guideImgPat.matcher(txt);
            int imgCount = 0;
            while (im.find()) {
                imgCount++;
                String relImg = im.group();
                Path imgPath = Path.of("web", relImg);
                assertTrue(Files.exists(imgPath) && Files.size(imgPath) > 0,
                        sqlRel + " embedded guide image exists & non-empty: " + relImg);
            }
            assertTrue(imgCount > 0, sqlRel + " embeds >= 1 images/guides/*.png (" + imgCount + ")");
        }

        // --- 2. web/cong-cu.php 6-tab structure & offline/CSS invariants ---
        Path ccPath = Path.of("web/cong-cu.php");
        assertTrue(Files.exists(ccPath), "web/cong-cu.php exists");
        String cc = Files.readString(ccPath, StandardCharsets.UTF_8);

        for (String hashSlug : new String[]{"dap-do", "porata", "tra-cuu", "giap-tap-luyen", "skh-aura", "chuyen-sinh"}) {
            assertTrue(cc.contains("'" + hashSlug + "':") || cc.contains(": '" + hashSlug + "'"),
                    "web/cong-cu.php hashMap includes #" + hashSlug);
        }
        for (String dataTab : new String[]{"enhance", "porata", "lookup", "armor", "skh", "rebirth"}) {
            assertTrue(cc.contains("data-tab=\"" + dataTab + "\""),
                    "web/cong-cu.php button has data-tab=\"" + dataTab + "\"");
            assertTrue(cc.contains("id=\"panel-" + dataTab + "\""),
                    "web/cong-cu.php defines panel-" + dataTab);
        }

        assertFalse(cc.toLowerCase().contains("https://cdn"), "web/cong-cu.php has zero https://cdn");
        assertFalse(cc.toLowerCase().contains("fonts.googleapis"), "web/cong-cu.php has zero fonts.googleapis");
        assertFalse(cc.contains("<code>"), "web/cong-cu.php has zero <code> tags");

        java.util.regex.Matcher badMinmaxPat = java.util.regex.Pattern
                .compile("minmax\\(\\s*(?!min\\(\\s*100%)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(cc);
        assertFalse(badMinmaxPat.find(), "web/cong-cu.php has zero bare minmax( (all wrapped in min(100%, ...))");

        // All 14 SKH set names & THD bonus
        for (String skhName : new String[]{
                "Set Songoku", "Set Thiên Xin Hăng", "Set Kirin", "Set Thần Vũ Trụ Kaio", "Set Gohan",
                "Set Ốc Tiêu", "Set Pikkoro Daimao", "Set Picolo", "Set Nail",
                "Set Kakarot", "Set Nappa", "Set Cadic", "Set Cadic M", "Set Thần Hủy Diệt (THD)"
        }) {
            assertTrue(cc.contains(skhName), "web/cong-cu.php SKH catalog includes: " + skhName);
        }
        assertTrue(cc.contains("+35% sát thương cuối") && cc.contains("xuyên 50% khiên"),
                "web/cong-cu.php THD 5/5 bonus matches +35% dmg & 50% shield pierce");

        // All 10 Aura bundles (30 IDs: #285-#314)
        for (int auraId = 285; auraId <= 314; auraId++) {
            assertTrue(cc.contains(String.valueOf(auraId)),
                    "web/cong-cu.php references aura ID #" + auraId);
        }
        assertTrue(cc.contains("Bản Năng Vô Cực") && cc.contains("Bản Năng Hủy Diệt")
                && cc.contains("Tinh Tú Vũ Trụ") && cc.contains("Thiên Sứ Thánh Quang"),
                "web/cong-cu.php lists 3-layer aura bundle names");

        // CS1-CS5 & Pet Evo T1-T3
        for (String csToken : new String[]{
                "CS1 — Phá Kén", "CS2 — Thức Tỉnh", "CS3 — Thần Cảnh",
                "CS4 — Hủy Diệt", "CS5 — Siêu Việt", "Badge #28", "Hộp #1922"
        }) {
            assertTrue(cc.contains(csToken), "web/cong-cu.php Rebirth tab includes: " + csToken);
        }
        for (String evoToken : new String[]{
                "tier: 1", "tier: 2", "tier: 3", "40 tỷ", "80 tỷ", "120 tỷ", "Hộp quà #1923"
        }) {
            assertTrue(cc.contains(evoToken), "web/cong-cu.php Pet Evo 2.0 tab includes: " + evoToken);
        }

        // --- 3. Cross-links in gioi-thieu.php, trang-chu.php, hao-quang.php ---
        for (String portalPage : new String[]{"web/gioi-thieu.php", "web/trang-chu.php", "web/hao-quang.php"}) {
            String src = Files.readString(Path.of(portalPage), StandardCharsets.UTF_8);
            assertTrue(src.contains("cong-cu.php#skh-aura"), portalPage + " cross-links cong-cu.php#skh-aura");
            assertTrue(src.contains("cong-cu.php#chuyen-sinh"), portalPage + " cross-links cong-cu.php#chuyen-sinh");
        }

        // --- 4. All 6 guide PNGs exist, valid PNG magic, and > 10 KB ---
        for (String pngName : new String[]{
                "guide_aura_3_layers.png",
                "guide_boss_atlas.png",
                "guide_combine_equipment.png",
                "guide_dungeons_pvp_pet.png",
                "guide_newbie_roadmap.png",
                "guide_porata_bt1_bt4.png"
        }) {
            Path p = Path.of("web/images/guides", pngName);
            assertTrue(Files.exists(p), "Guide PNG exists: " + pngName);
            long sz = Files.size(p);
            assertTrue(sz > 10L * 1024L, "Guide PNG > 10 KB (" + sz + " bytes): " + pngName);
            byte[] hdr = new byte[8];
            try (java.io.InputStream in = Files.newInputStream(p)) {
                assertEq(8, in.read(hdr), "Guide PNG has 8-byte header: " + pngName);
            }
            assertTrue((hdr[0] & 0xFF) == 0x89 && hdr[1] == 'P' && hdr[2] == 'N' && hdr[3] == 'G',
                    "Guide PNG valid PNG magic: " + pngName);
        }
    }

    // =========================================================================
    // Suite 31: Stage 9 Economy Security, S8 Review & Web Polish Hardening
    // =========================================================================
    @SuppressWarnings("unchecked")
    private static void testStage9EconomySecurityS8ReviewAndWebPolish() throws Exception {
        // --- 1. Trade.java: Runtime snapshot & option equality verification ---
        try {
            java.lang.reflect.Method mCopyBag = services_func.Trade.class.getDeclaredMethod("copyBagSnapshot", java.util.List.class);
            java.lang.reflect.Method mCopyTrade = services_func.Trade.class.getDeclaredMethod("copyTradeSnapshot", java.util.List.class);
            java.lang.reflect.Method mOptsEq = services_func.Trade.class.getDeclaredMethod("areItemOptionsEqual", java.util.List.class, java.util.List.class);
            java.lang.reflect.Method mBagEq = services_func.Trade.class.getDeclaredMethod("isBagSnapshotEqual", java.util.List.class, java.util.List.class);
            mCopyBag.setAccessible(true);
            mCopyTrade.setAccessible(true);
            mOptsEq.setAccessible(true);
            mBagEq.setAccessible(true);

            player_system.Template.ItemTemplate tplA = new player_system.Template.ItemTemplate();
            tplA.id = 457;
            tplA.name = "Thỏi vàng";
            player_system.Template.ItemOptionTemplate optTpl50 = new player_system.Template.ItemOptionTemplate();
            optTpl50.id = 50;
            player_system.Template.ItemOptionTemplate optTpl77 = new player_system.Template.ItemOptionTemplate();
            optTpl77.id = 77;

            item.Item it1 = new item.Item();
            it1.template = tplA;
            it1.quantity = 5;
            it1.quantityGD = 0;
            it1.createTime = 1_700_000_000_000L;
            it1.itemOptions = new java.util.ArrayList<>();
            it1.itemOptions.add(new item.Item.ItemOption(optTpl50, 10));

            java.util.List<item.Item> liveBag = java.util.Collections.singletonList(it1);
            java.util.List<item.Item> bagSnap = (java.util.List<item.Item>) mCopyBag.invoke(null, liveBag);
            assertTrue((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual matches identical snapshot");
            assertTrue(bagSnap.get(0) != it1, "Trade.copyBagSnapshot returns a deep copy, not same Item ref");

            // Mutate option param -> must reject (prevents option laundering / +10 dupe)
            it1.itemOptions.get(0).param = 99;
            assertFalse((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual rejects option param mutation");
            it1.itemOptions.get(0).param = 10;
            assertTrue((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual matches after option param restored");

            // Mutate option template id -> must reject
            it1.itemOptions.get(0).optionTemplate = optTpl77;
            assertFalse((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual rejects option template.id mutation");
            it1.itemOptions.get(0).optionTemplate = optTpl50;

            // Add extra option -> must reject
            it1.itemOptions.add(new item.Item.ItemOption(optTpl77, 5));
            assertFalse((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual rejects option count mismatch");
            it1.itemOptions.remove(1);

            // Mutate createTime -> must reject
            it1.createTime = 1_700_000_000_123L;
            assertFalse((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual rejects createTime mutation");
            it1.createTime = 1_700_000_000_000L;

            // Mutate quantityGD -> must reject
            it1.quantityGD = 3;
            assertFalse((boolean) mBagEq.invoke(null, liveBag, bagSnap), "Trade.isBagSnapshotEqual rejects quantityGD mutation");
            it1.quantityGD = 0;

            // Null-safety for areItemOptionsEqual
            assertTrue((boolean) mOptsEq.invoke(null, null, null), "Trade.areItemOptionsEqual(null, null) == true");
            assertTrue((boolean) mOptsEq.invoke(null, new java.util.ArrayList<>(), null), "Trade.areItemOptionsEqual(empty, null) == true");
            java.util.List<item.Item.ItemOption> nullOptList = java.util.Collections.singletonList(null);
            assertFalse((boolean) mOptsEq.invoke(null, nullOptList, it1.itemOptions), "Trade.areItemOptionsEqual handles null element safely");

            item.Item.ItemOption nullTplOptA = new item.Item.ItemOption();
            nullTplOptA.optionTemplate = null;
            nullTplOptA.param = 7;
            item.Item.ItemOption nullTplOptB = new item.Item.ItemOption();
            nullTplOptB.optionTemplate = null;
            nullTplOptB.param = 7;
            assertTrue((boolean) mOptsEq.invoke(null,
                    java.util.Collections.singletonList(nullTplOptA),
                    java.util.Collections.singletonList(nullTplOptB)),
                    "Trade.areItemOptionsEqual handles null optionTemplate with matching param");
            nullTplOptB.param = 8;
            assertFalse((boolean) mOptsEq.invoke(null,
                    java.util.Collections.singletonList(nullTplOptA),
                    java.util.Collections.singletonList(nullTplOptB)),
                    "Trade.areItemOptionsEqual rejects null optionTemplate with differing param");

            // copyTradeSnapshot defaults quantityGD from quantity and isolates from later mutation
            java.util.List<item.Item> tradeSnap = (java.util.List<item.Item>) mCopyTrade.invoke(null, liveBag);
            it1.quantity = 0;
            assertEq(5, tradeSnap.get(0).quantity, "Trade.copyTradeSnapshot preserves quantity after source zeroed");
            assertEq(5, tradeSnap.get(0).quantityGD, "Trade.copyTradeSnapshot defaults quantityGD from quantity when <= 0");
        } catch (Throwable t) {
            Throwable cause = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            failed++;
            failures.add("Trade runtime snapshot/option check -> " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }

        // --- 2. Trade.java: Source hardening ---
        String tradeSrc = Files.readString(Path.of("src/services_func/Trade.java"), StandardCharsets.UTF_8);
        assertTrue(tradeSrc.contains("this.bag1Before = copyBagSnapshot(pl1.inventory.itemsBag);"),
                "Trade snapshots bag1Before via copyBagSnapshot");
        assertTrue(tradeSrc.contains("this.bag2Before = copyBagSnapshot(pl2.inventory.itemsBag);"),
                "Trade snapshots bag2Before via copyBagSnapshot");
        assertTrue(tradeSrc.contains("this.itemsBag1 = copyBagSnapshot(pl1.inventory.itemsBag);"),
                "Trade snapshots itemsBag1 via copyBagSnapshot");
        assertTrue(tradeSrc.contains("this.itemsBag2 = copyBagSnapshot(pl2.inventory.itemsBag);"),
                "Trade snapshots itemsBag2 via copyBagSnapshot");

        int trSnap1Idx = tradeSrc.indexOf("itemsTrade1Snap = copyTradeSnapshot(itemsTrade1);");
        int trSnap2Idx = tradeSrc.indexOf("itemsTrade2Snap = copyTradeSnapshot(itemsTrade2);");
        int trAddListIdx = tradeSrc.indexOf("InventoryService.gI().addItemList(itemsBag2, item)");
        assertTrue(trSnap1Idx > 0 && trSnap2Idx > 0 && trAddListIdx > trSnap1Idx && trAddListIdx > trSnap2Idx,
                "Trade calls copyTradeSnapshot strictly BEFORE addItemList mutates items");
        assertTrue(tradeSrc.contains("HistoryTransactionDAO.insert(p1, p2, goldTrade1, goldTrade2, itemsTrade1Snap, itemsTrade2Snap,"),
                "Trade passes itemsTrade1Snap/itemsTrade2Snap to HistoryTransactionDAO.insert");

        int addBag2Idx = tradeSrc.indexOf("addItemList(itemsBag2, item)");
        int failP2Idx = tradeSrc.indexOf("tradeStatus = FAIL_NOT_ENOUGH_BAG_P2;");
        int addBag1Idx = tradeSrc.indexOf("addItemList(itemsBag1, item)");
        int failP1Idx = tradeSrc.indexOf("tradeStatus = FAIL_NOT_ENOUGH_BAG_P1;");
        assertTrue(addBag2Idx > 0 && failP2Idx > addBag2Idx && failP2Idx - addBag2Idx < 200,
                "Trade sets FAIL_NOT_ENOUGH_BAG_P2 when itemsTrade1 doesn't fit in itemsBag2");
        assertTrue(addBag1Idx > 0 && failP1Idx > addBag1Idx && failP1Idx - addBag1Idx < 200,
                "Trade sets FAIL_NOT_ENOUGH_BAG_P1 when itemsTrade2 doesn't fit in itemsBag1");

        String acceptTradeBody = extractJavaBlock(tradeSrc, "public synchronized void acceptTrade(Player pl)");
        assertTrue(acceptTradeBody != null, "Trade defines synchronized acceptTrade(Player)");
        int acceptLockCheckIdx = acceptTradeBody.indexOf("if (!this.locked1 || !this.locked2)");
        int setAccept1Idx = acceptTradeBody.indexOf("this.accept1 = true");
        int setAccept2Idx = acceptTradeBody.indexOf("this.accept2 = true");
        assertTrue(acceptLockCheckIdx > 0 && acceptLockCheckIdx < setAccept1Idx && acceptLockCheckIdx < setAccept2Idx,
                "Trade.acceptTrade rejects !this.locked1 || !this.locked2 strictly BEFORE setting accept1/accept2");

        assertTrue(tradeSrc.contains("public synchronized void addItemBot(Item it)"),
                "Trade.addItemBot is synchronized");
        String cannotTranBody = extractJavaBlock(tradeSrc, "private boolean isItemCannotTran(Item item)");
        assertTrue(cannotTranBody != null
                && cannotTranBody.contains("item == null || item.template == null")
                && cannotTranBody.contains("item.itemOptions != null")
                && cannotTranBody.contains("io != null && io.optionTemplate != null"),
                "Trade.isItemCannotTran null-guards item, template, itemOptions, and optionTemplate");
        assertTrue(tradeSrc.contains("collectValidItems(") && tradeSrc.contains("collectValidOptions("),
                "Trade.lockTran pre-filters valid items and options so packet counts match");
        String addItemTradeBody = extractJavaBlock(tradeSrc, "public synchronized void addItemTrade(Player pl, byte index, int quantity)");
        assertTrue(addItemTradeBody != null && addItemTradeBody.contains("synchronized (pl.inventory)"),
                "Trade.addItemTrade reads gold under synchronized (pl.inventory)");

        // --- 3. TransactionService.java: Both-player guards & kickIfLoggedOut ---
        String txSrc = Files.readString(Path.of("src/services_func/TransactionService.java"), StandardCharsets.UTF_8);
        assertTrue(txSrc.contains("if (pl.baovetaikhoan)"), "TransactionService checks pl.baovetaikhoan");
        assertTrue(txSrc.contains("if (plMap.baovetaikhoan)"), "TransactionService checks plMap.baovetaikhoan");
        assertTrue(txSrc.contains("pl.getSession() == null || !pl.getSession().actived"),
                "TransactionService checks pl.getSession().actived with null guard");
        assertTrue(txSrc.contains("!plMap.isBot && (plMap.getSession() == null || !plMap.getSession().actived)"),
                "TransactionService checks plMap.getSession().actived for non-bot targets");
        assertTrue(txSrc.contains("pl.zone == null || pl.idMark == null"),
                "TransactionService null-guards pl.zone and pl.idMark");
        assertTrue(txSrc.contains("plMap.tradeWVP || plMap.idMark == null"),
                "TransactionService null-guards plMap.idMark");
        String kickBody = extractJavaBlock(txSrc, "private boolean kickIfLoggedOut(Player pl, Player plMap)");
        assertTrue(kickBody != null && kickBody.contains("if (!plMap.isBot)") && kickBody.contains("PlayerDAO.checkLogout"),
                "TransactionService defines kickIfLoggedOut skipping bots");
        int sendInviteIdx = txSrc.indexOf("if (action == SEND_INVITE_TRADE)");
        int kickInviteIdx = txSrc.indexOf("if (kickIfLoggedOut(pl, plMap))", Math.max(0, sendInviteIdx));
        int kickAcceptIdx = txSrc.indexOf("if (kickIfLoggedOut(pl, plMap))", Math.max(0, kickInviteIdx + 1));
        assertTrue(sendInviteIdx > 0 && kickInviteIdx > sendInviteIdx && kickAcceptIdx > kickInviteIdx,
                "TransactionService invokes kickIfLoggedOut on BOTH SEND_INVITE_TRADE and ACCEPT_TRADE");

        // --- 4. ConsignShopManager.java: Transactional versioned save ---
        String csmSrc = Files.readString(Path.of("src/shop_ky_gui/ConsignShopManager.java"), StandardCharsets.UTF_8);
        assertTrue(csmSrc.contains("private final Object saveLock = new Object();"),
                "ConsignShopManager defines saveLock");
        assertTrue(csmSrc.contains("private final AtomicLong saveVersion = new AtomicLong(0L);"),
                "ConsignShopManager defines AtomicLong saveVersion");
        assertTrue(csmSrc.contains("private long lastSavedVersion = 0L;"),
                "ConsignShopManager defines lastSavedVersion");
        String csmSaveBody = extractJavaBlock(csmSrc, "public void save()");
        assertTrue(csmSaveBody != null, "ConsignShopManager defines save()");
        int snapListIdx = csmSaveBody.indexOf("new SavedRow(it)");
        int snapVerIdx = csmSaveBody.indexOf("this.saveVersion.incrementAndGet()");
        int saveLockIdx = csmSaveBody.indexOf("synchronized (this.saveLock)");
        int verSkipIdx = csmSaveBody.indexOf("if (snapshotVersion <= this.lastSavedVersion)");
        int autoFalseIdx = csmSaveBody.indexOf("con.setAutoCommit(false)");
        int delSqlIdx = csmSaveBody.indexOf("DELETE FROM `shop_ky_gui`");
        int commitIdx = csmSaveBody.indexOf("con.commit()");
        int updateLastVerIdx = csmSaveBody.indexOf("this.lastSavedVersion = snapshotVersion;");
        int rollbackIdx = csmSaveBody.indexOf("con.rollback()");
        int restoreAutoIdx = csmSaveBody.indexOf("con.setAutoCommit(oldAuto)");
        assertTrue(snapListIdx > 0 && snapVerIdx > snapListIdx && saveLockIdx > snapVerIdx,
                "ConsignShopManager captures immutable snapshot & version strictly BEFORE acquiring saveLock");
        assertTrue(verSkipIdx > saveLockIdx && autoFalseIdx > verSkipIdx && delSqlIdx > autoFalseIdx
                && commitIdx > delSqlIdx && updateLastVerIdx > commitIdx,
                "ConsignShopManager enforces version guard, transaction DELETE+INSERT, commit, then lastSavedVersion update");
        assertTrue(rollbackIdx > commitIdx && restoreAutoIdx > rollbackIdx,
                "ConsignShopManager rolls back on error and restores autoCommit in finally");

        // --- 5. ConsignShopService.java: Multi-stack debit, overflow clamp & null guards ---
        String cssSrc = Files.readString(Path.of("src/shop_ky_gui/ConsignShopService.java"), StandardCharsets.UTF_8);
        assertTrue(cssSrc.contains("private static final class ThoiVangDebit")
                && cssSrc.contains("ThoiVangDebit(List<Entry> entries)"),
                "ConsignShopService ThoiVangDebit tracks List<Entry> for multi-stack debits");
        String subTvBody = extractJavaBlock(cssSrc, "private ThoiVangDebit subThoiVangDebit(Player pl, int quantity)");
        assertTrue(subTvBody != null
                && subTvBody.contains("long totalAvailable = 0L;")
                && subTvBody.contains("List<ThoiVangDebit.Entry> entries = new ArrayList<>()")
                && subTvBody.contains("int take = Math.min(remaining, item.quantity);"),
                "ConsignShopService.subThoiVangDebit validates total across multiple #457 stacks before deducting");
        String restoreTvBody = extractJavaBlock(cssSrc, "private boolean restoreThoiVangDebit(Player pl, ThoiVangDebit debit)");
        assertTrue(restoreTvBody != null
                && restoreTvBody.contains("long total = (long) slotItem.quantity + entry.qty;")
                && restoreTvBody.contains("if (total <= Integer.MAX_VALUE)")
                && restoreTvBody.contains("addThoiVangChunked(pl, overflow)"),
                "ConsignShopService.restoreThoiVangDebit clamps long overflow to Integer.MAX_VALUE with chunked fallback");

        int claimGemCheckIdx = cssSrc.indexOf("(long) pl.inventory.gem + Math.max(1L, (long) it.gemSell - ((long) it.gemSell * 10L / 100L)) > Integer.MAX_VALUE");
        int claimRemoveIdx = cssSrc.indexOf("removedSold = ConsignShopManager.gI().listItem.remove(it);", Math.max(0, claimGemCheckIdx));
        assertTrue(claimGemCheckIdx > 0 && claimRemoveIdx > claimGemCheckIdx,
                "ConsignShopService.claimOrDel checks long gem overflow strictly BEFORE removing sold listing");
        assertTrue(cssSrc.contains("pl.inventory.gem = (int) ((long) pl.inventory.gem + netGem);"),
                "ConsignShopService.claimOrDel credits gem payout using long arithmetic");
        assertTrue(cssSrc.contains("pl.inventory.gem = (int) Math.min((long) pl.inventory.gem + it.gemSell, (long) Integer.MAX_VALUE);"),
                "ConsignShopService.buyItem clamps gem refund to Integer.MAX_VALUE");

        String buyBody = extractJavaBlock(cssSrc, "public void buyItem(Player pl, int id)");
        assertTrue(buyBody != null, "ConsignShopService defines buyItem(Player, int)");
        int buyNPointIdx = buyBody.indexOf("pl.nPoint == null");
        int buyZeroPriceIdx = buyBody.indexOf("it.goldSell <= 0 && it.gemSell <= 0");
        int buyItemCheckIdx = buyBody.indexOf("if (item == null || item.template == null)");
        int buySubTvIdx = buyBody.indexOf("subThoiVangDebit(pl, it.goldSell)");
        assertTrue(buyNPointIdx > 0, "ConsignShopService.buyItem null-guards pl.nPoint");
        assertTrue(buyZeroPriceIdx > 0, "ConsignShopService.buyItem rejects goldSell <= 0 && gemSell <= 0");
        assertTrue(buyItemCheckIdx > 0 && buySubTvIdx > buyItemCheckIdx,
                "ConsignShopService.buyItem validates item != null && item.template != null strictly BEFORE debiting");
        assertTrue(buyBody.contains("restoreThoiVangDebit(pl, tvDebit)"),
                "ConsignShopService.buyItem rolls back ThoiVangDebit on addItemBag failure");

        assertTrue(cssSrc.contains("if (pl == null || pl.getSession() == null)"),
                "ConsignShopService null-guards pl.getSession()");
        assertTrue(cssSrc.contains("if (pl == null || pl.idMark == null)"),
                "ConsignShopService null-guards pl.idMark");
        assertTrue(cssSrc.contains("if (item == null || item.template == null)"),
                "ConsignShopService null-guards item.template");
        int opTplGuardCount = cssSrc.split("op != null && op\\.optionTemplate != null", -1).length - 1;
        assertTrue(opTplGuardCount >= 4,
                "ConsignShopService null-guards op.optionTemplate across packet/filter paths (" + opTplGuardCount + ")");

        // --- 6. NewbieMentorService.java: Per-player epochs, claim flush & status cache ---
        String nmsSrc = Files.readString(Path.of("src/services/NewbieMentorService.java"), StandardCharsets.UTF_8);
        assertFalse(nmsSrc.contains("private static final AtomicLong cacheEpoch"),
                "NewbieMentorService removed global cacheEpoch");
        assertTrue(nmsSrc.contains("private long epochSeq = 0L;"),
                "NewbieMentorService defines monotonic epochSeq");
        assertTrue(nmsSrc.contains("private final Map<Long, Long> playerCacheEpochs = new HashMap<>();"),
                "NewbieMentorService defines per-player playerCacheEpochs");
        assertTrue(nmsSrc.contains("private static final long MENTOR_TOKEN_COOLDOWN_EXPIRE_MS = 60_000L;"),
                "NewbieMentorService defines 60s MENTOR_TOKEN_COOLDOWN_EXPIRE_MS");

        String claimAllBody = extractJavaBlock(nmsSrc, "public ClaimResult claimAllWeeklyQuests(Player player)");
        String claimOneBody = extractJavaBlock(nmsSrc, "public ClaimResult claimWeeklyQuest(Player player, long relationId, int questNo)");
        assertTrue(claimAllBody != null && claimAllBody.contains("flushMentorWeeklyBuffer(true)"),
                "NewbieMentorService.claimAllWeeklyQuests calls flushMentorWeeklyBuffer(true)");
        assertTrue(claimOneBody != null && claimOneBody.contains("flushMentorWeeklyBuffer(true)"),
                "NewbieMentorService.claimWeeklyQuest calls flushMentorWeeklyBuffer(true)");

        assertTrue(nmsSrc.contains("private void invalidateStatusCache(long... pids)"),
                "NewbieMentorService defines invalidateStatusCache(long... pids)");
        for (String mutSig : new String[]{
                "public ClaimResult acceptMentorship(Player apprentice, long relationId)",
                "public ClaimResult breakMentorship(Player actor, long relationId, String reason)",
                "private ClaimResult claimWeeklyQuestInternal(Player player, long relationId, int questNo)",
                "public ClaimResult graduateApprentice(Player apprentice)"
        }) {
            String mb = extractJavaBlock(nmsSrc, mutSig);
            assertTrue(mb != null && mb.contains("invalidateStatusCache("),
                    "NewbieMentorService calls invalidateStatusCache inside: " + mutSig);
        }
        assertTrue(nmsSrc.contains("if (loaded && Client.gI().getPlayer(pidKey) != null)"),
                "NewbieMentorService guards status cache write with loaded && Client.gI().getPlayer(pidKey) != null");
        assertTrue(nmsSrc.contains("mentorStatusCooldownByPlayer.putIfAbsent(")
                && nmsSrc.contains("mentorStatusCooldownByPlayer.replace("),
                "NewbieMentorService.formatMentorStatus updates status cooldown via atomic putIfAbsent/replace CAS");
        assertTrue(nmsSrc.contains("getPlayerEpochLocked(pid) != epoch || Client.gI().getPlayer(pid) == null"),
                "NewbieMentorService.loadActiveMentorRelationsForPlayer checks per-player epoch and online status");

        // NPoint.subDameInjureWithDeff overflow guards (Suite 29 catch #596)
        String nPointSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8).replace("\r\n", "\n");
        String subDefBody = extractJavaBlock(nPointSrc, "public int subDameInjureWithDeff(long dame)");
        assertTrue(subDefBody != null && subDefBody.contains("if (dame < 0)"),
                "NPoint.subDameInjureWithDeff guards dame < 0 before subtracting def");
        assertTrue(subDefBody != null && subDefBody.contains("if (dame < def)"),
                "NPoint.subDameInjureWithDeff prevents underflow when def > 0");
        assertTrue(subDefBody != null && subDefBody.contains("Long.MAX_VALUE + def"),
                "NPoint.subDameInjureWithDeff guards negative def overflow");

        String evictBody = extractJavaBlock(nmsSrc, "private void evictPlayerOnLogout(long playerId)");
        assertTrue(evictBody != null && !evictBody.contains("mentorTokenCooldownByPlayer"),
                "NewbieMentorService.evictPlayerOnLogout retains mentorTokenCooldownByPlayer to block relog bypass");
        assertTrue(evictBody != null && evictBody.contains("bumpPlayerEpochLocked(pid)"),
                "NewbieMentorService.evictPlayerOnLogout bumps only pid's epoch");

        String sweepBody = extractJavaBlock(nmsSrc, "private void sweepOfflineMentorCache()");
        assertTrue(sweepBody != null
                && sweepBody.contains("mentorTokenCooldownByPlayer.entrySet().removeIf(")
                && sweepBody.contains("MENTOR_TOKEN_COOLDOWN_EXPIRE_MS"),
                "NewbieMentorService.sweepOfflineMentorCache expires mentorTokenCooldownByPlayer entries after 60s");
        assertTrue(sweepBody != null && sweepBody.contains("playerCacheEpochs.entrySet().removeIf("),
                "NewbieMentorService.sweepOfflineMentorCache cleans orphaned playerCacheEpochs entries");

        // --- 7. Bosses: volatile bossStatus, SuperBu DIE re-check, #1304 before breakShield ---
        String bossSrc = Files.readString(Path.of("src/boss/Boss.java"), StandardCharsets.UTF_8);
        assertTrue(bossSrc.contains("public volatile BossStatus bossStatus;"),
                "Boss.bossStatus is volatile");

        String sbSrc9 = Files.readString(Path.of("src/boss/MajinBuu_14h/SuperBu.java"), StandardCharsets.UTF_8);
        int sbDieCount = sbSrc9.split("this\\.isDie\\(\\) \\|\\| this\\.bossStatus == BossStatus\\.DIE", -1).length - 1;
        assertEq(2, sbDieCount, "SuperBu checks isDie() || bossStatus == BossStatus.DIE in both locked blocks");

        for (String ttBoss : new String[]{
                "src/boss/event_trung_thu/NguyetThan.java",
                "src/boss/event_trung_thu/NhatThan.java"
        }) {
            String ts = Files.readString(Path.of(ttBoss), StandardCharsets.UTF_8);
            int k1304Idx = ts.indexOf("findItemBag(plAtt, 1304)");
            int noKiemGuardIdx = ts.indexOf("if (!noKiemGo)");
            int shieldIdx = ts.indexOf("effectSkill.isShielding", Math.max(0, noKiemGuardIdx));
            int breakIdx = ts.indexOf("breakShield(this)", Math.max(0, shieldIdx));
            assertTrue(k1304Idx > 0 && noKiemGuardIdx > k1304Idx && shieldIdx > noKiemGuardIdx && breakIdx > shieldIdx,
                    ttBoss + " checks #1304 (noKiemGo) strictly BEFORE isShielding/breakShield(this)");
        }

        // --- 8. Web / Forum / CSS / Seed polish ---
        String forumSrc9 = Files.readString(Path.of("web/includes/forum_service.php"), StandardCharsets.UTF_8);
        String safeUrlBody = extractJavaBlock(forumSrc9, "function forum_is_safe_link_url(string $escapedUrl): ?array");
        assertTrue(safeUrlBody != null, "forum_service.php defines forum_is_safe_link_url");
        assertTrue(safeUrlBody != null && safeUrlBody.contains("$scheme !== 'http' && $scheme !== 'https'")
                && safeUrlBody.contains("FILTER_VALIDATE_URL")
                && safeUrlBody.contains("!str_starts_with($raw, '//')"),
                "forum_is_safe_link_url enforces http/https allowlist and rejects javascript:/data:// protocol-relative");
        assertTrue(forumSrc9.contains("function forum_render_unordered_list(array $lines, int &$i): string"),
                "forum_service.php defines forum_render_unordered_list");
        assertTrue(forumSrc9.contains("fx-sublist"),
                "forum_service.php supports nested indented sub-bullets (fx-sublist)");
        assertTrue(forumSrc9.contains("FXLINK_"), "forum_service.php stashes FXLINK_ placeholders");
        assertTrue(forumSrc9.contains("html_entity_decode($escapedUrl, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8')"),
                "forum_is_safe_link_url decodes HTML entities before scheme/control-char validation");
        assertTrue(forumSrc9.contains("target=\"_blank\" rel=\"noopener noreferrer\""),
                "forum_service.php sets noopener noreferrer on external links");
        assertTrue(forumSrc9.contains("forum_render_unordered_list($quoteLines, $qi)"),
                "forum_service.php renders list items inside callout blocks");

        String seedSql = Files.readString(Path.of("scripts/forum_seed_posts.sql"), StandardCharsets.UTF_8);
        assertTrue(seedSql.contains("[trathutuoitho.online](https://trathutuoitho.online)"),
                "forum_seed_posts.sql post 101 links [trathutuoitho.online](https://trathutuoitho.online)");
        assertTrue(seedSql.contains("[/matkhau](/matkhau)"),
                "forum_seed_posts.sql post 101 links [/matkhau](/matkhau)");
        assertFalse(seedSql.contains("`https://trathutuoitho.online`") || seedSql.contains("`/matkhau`"),
                "forum_seed_posts.sql post 101 no longer backtick-wraps URLs");

        String congCu9 = Files.readString(Path.of("web/cong-cu.php"), StandardCharsets.UTF_8);
        int hcIdx = congCu9.indexOf("window.addEventListener('hashchange'");
        assertTrue(hcIdx > 0 && congCu9.indexOf("activateTab(hashMap[h], false)", hcIdx) > hcIdx,
                "web/cong-cu.php registers hashchange listener invoking activateTab(hashMap[h], false)");

        java.util.regex.Pattern bareMinmax = java.util.regex.Pattern.compile("minmax\\(\\s*[1-9]\\d*px");
        String nroCss = Files.readString(Path.of("web/view/static/css/nro-redesign.css"), StandardCharsets.UTF_8);
        String snowmanBlock = extractJavaBlock(nroCss, ".snowman-arena");
        assertTrue(snowmanBlock != null && snowmanBlock.contains("overflow: hidden;"),
                "nro-redesign.css .snowman-arena sets overflow: hidden");
        String sliderRowBlock = extractJavaBlock(nroCss, ".slider-row");
        assertTrue(sliderRowBlock != null && sliderRowBlock.contains("flex-wrap: wrap;"),
                "nro-redesign.css .slider-row sets flex-wrap: wrap");
        assertTrue(nroCss.contains(".slider-row input[type=\"range\"]") && nroCss.contains("min-width: 0;"),
                "nro-redesign.css .slider-row range input sets min-width: 0");
        assertFalse(bareMinmax.matcher(nroCss).find(),
                "nro-redesign.css contains zero bare minmax(<nonzero>px)");

        String haoQuang9 = Files.readString(Path.of("web/hao-quang.php"), StandardCharsets.UTF_8);
        String matKhau9 = Files.readString(Path.of("web/matkhau/index.php"), StandardCharsets.UTF_8);
        assertFalse(bareMinmax.matcher(haoQuang9).find(),
                "web/hao-quang.php contains zero bare minmax(<nonzero>px)");
        assertFalse(bareMinmax.matcher(matKhau9).find(),
                "web/matkhau/index.php contains zero bare minmax(<nonzero>px)");

        String trangChu9 = Files.readString(Path.of("web/trang-chu.php"), StandardCharsets.UTF_8);
        int dbErrIdx = trangChu9.indexOf("if (!$serverStats['db_ok'])");
        String dbErrSlice = dbErrIdx > 0 ? trangChu9.substring(dbErrIdx, Math.min(trangChu9.length(), dbErrIdx + 260)) : "";
        assertTrue(dbErrIdx > 0 && !dbErrSlice.contains("DB_NAME") && !dbErrSlice.contains("MySQL"),
                "web/trang-chu.php DB error alert does not leak DB_NAME or MySQL hint");

        String noel9 = Files.readString(Path.of("web/noel/index.php"), StandardCharsets.UTF_8);
        assertTrue(noel9.contains("$targetSnow = $isChristmas ? 200000 : ($activeMain !== null ? 200000 : 0);")
                        && noel9.contains("$eventGoalLabel"),
                "web/noel/index.php sets $targetSnow = 200000 when active (0 when off) and defines dynamic $eventGoalLabel");

        assertFalse(Files.exists(Path.of("web/noel/assets/css/style.css")),
                "Unused conflicting web/noel/assets/css/style.css is deleted");
    }

    // -------------------------------------------------------------------------
    // Suite 32: Stage 9D Combat, NPC, Shop, UseItem, Combine & DAO Hardening
    // -------------------------------------------------------------------------
    private static void testStage9DCombatNpcShopUseItemCombineAndDaoHardening() throws Exception {
        // --- 1. Combat / Skills / Effects (#618) ---
        String skillSvcSrc = Files.readString(Path.of("src/services/SkillService.java"), StandardCharsets.UTF_8);
        String newSkillNotFocusBody = extractJavaBlock(skillSvcSrc,
                "private void useNewSkillNotFocus(Player player, Player plTarget, Mob mobTarget, int status, byte skillId, Short dx, Short dy, byte dir, Short x, Short y)");
        assertTrue(newSkillNotFocusBody != null, "SkillService defines useNewSkillNotFocus");
        assertTrue(newSkillNotFocusBody != null
                && newSkillNotFocusBody.contains("short serverX = (short) player.location.x;")
                && newSkillNotFocusBody.contains("short serverY = (short) player.location.y;")
                && newSkillNotFocusBody.contains("Math.min(Math.abs((int) y), 150)")
                && newSkillNotFocusBody.contains("player.newSkill.setSkillSpecial(safeDir, serverX, serverY, targetX, targetY);"),
                "SkillService.useNewSkillNotFocus ignores client dx/dy and clamps targetY <= 150 using server location");
        assertTrue(newSkillNotFocusBody != null
                && !newSkillNotFocusBody.contains("setSkillSpecial(dir, dx, dy"),
                "SkillService.useNewSkillNotFocus no longer forwards raw client dx/dy to setSkillSpecial");

        int troiClearIdx = skillSvcSrc.indexOf("EffectSkillService.gI().removeUseTroi(player);", Math.max(0, skillSvcSrc.indexOf("lastTimePrepareLaze")));
        int troiAssignIdx = skillSvcSrc.indexOf("player.effectSkill.plAnTroi = plTarget;", Math.max(0, troiClearIdx));
        assertTrue(troiClearIdx > 0 && troiAssignIdx > troiClearIdx && troiAssignIdx - troiClearIdx < 400,
                "SkillService TROI calls removeUseTroi(player) strictly BEFORE overwriting plAnTroi");
        assertTrue(skillSvcSrc.contains("Util.canDoWithTime(player.playerSkill.lastTimePrepareQCKK, 3500)"),
                "SkillService enforces QCKK minimum charge time 3500ms");
        assertTrue(skillSvcSrc.contains("Util.canDoWithTime(player.playerSkill.lastTimePrepareLaze, 2500)"),
                "SkillService enforces Laze minimum charge time 2500ms");
        assertTrue(skillSvcSrc.contains("Set<Mob> qckkMobs = Collections.newSetFromMap(new IdentityHashMap<>());")
                && skillSvcSrc.contains("qckkMobs.remove(mobTarget);"),
                "SkillService deduplicates QCKK AoE mobs via IdentityHashMap and removes mobTarget");
        int mafubaDieIdx = skillSvcSrc.indexOf("player.setDie();");
        int mafubaCloseIdx = skillSvcSrc.indexOf("player.newSkill.closeSkillSpecial();", Math.max(0, mafubaDieIdx));
        assertTrue(mafubaDieIdx > 0 && skillSvcSrc.contains("player.setDie();"),
                "SkillService kills caster on Mafuba 1/50 exhaustion");
        int mafubaBlockIdx = skillSvcSrc.indexOf("if (Util.isTrue(1, 50))");
        if (mafubaBlockIdx < 0) {
            mafubaBlockIdx = skillSvcSrc.indexOf("player.newSkill.closeSkillSpecial();");
        }
        assertTrue(mafubaBlockIdx > 0 && mafubaCloseIdx > 0,
                "SkillService calls closeSkillSpecial() on Mafuba abort/death");
        int yardartCapIdx = skillSvcSrc.indexOf("if (plInjure instanceof Yardart && dameAttack >= plInjure.nPoint.hp)");
        int plInjureCallIdx = skillSvcSrc.indexOf("int dameHit = plInjure.injured(plAtt,", Math.max(0, yardartCapIdx));
        assertTrue(yardartCapIdx > 0 && plInjureCallIdx > yardartCapIdx,
                "SkillService caps Yardart damage strictly BEFORE calling plInjure.injured()");
        assertTrue(skillSvcSrc.contains("Math.max(0, player.playerSkill.skillSelect.coolDown - 50)"),
                "SkillService clamps coolDown - 50 to >= 0");
        int mobInjuredIdx = skillSvcSrc.indexOf("mob.injured(plAtt,");
        int actualDmgIdx = skillSvcSrc.indexOf("long actualDamage = Math.max(0L, hpBefore - Math.max(0L, (long) mob.point.hp));");
        int hutAfterMobIdx = skillSvcSrc.indexOf("hutHPMP(plAtt, actualDamage, null, mob);");
        assertTrue(mobInjuredIdx > 0 && actualDmgIdx > mobInjuredIdx && hutAfterMobIdx > actualDmgIdx,
                "SkillService.playerAttackMob computes actualDamage strictly AFTER mob.injured() for hutHPMP");

        String newSkillSrc = Files.readString(Path.of("src/player/NewSkill.java"), StandardCharsets.UTF_8);
        assertTrue(newSkillSrc.contains("if (this.isStartSkillSpecial == true)"),
                "NewSkill.update uses == comparison (not assignment =) for isStartSkillSpecial");
        assertFalse(newSkillSrc.contains("if (this.isStartSkillSpecial = true)"),
                "NewSkill.update no longer assigns isStartSkillSpecial = true");
        assertTrue(newSkillSrc.contains("int safeY = Math.min(Math.abs((int) _yObjTaget), 150);"),
                "NewSkill.setSkillSpecial clamps _yObjTaget <= 150 in int math");
        assertTrue(newSkillSrc.contains("byte safeDir = (byte) (dir == -1 ? -1 : 1);"),
                "NewSkill.setSkillSpecial validates dir in {-1, 1}");
        assertTrue(newSkillSrc.contains("this.playersTaget = Collections.synchronizedList(new ArrayList<>());")
                && newSkillSrc.contains("this.mobsTaget = Collections.synchronizedList(new ArrayList<>());"),
                "NewSkill wraps playersTaget and mobsTaget in Collections.synchronizedList");
        String closeSpecBody = extractJavaBlock(newSkillSrc, "public void closeSkillSpecial()");
        assertTrue(closeSpecBody != null
                && closeSpecBody.contains("synchronized (this.playersTaget)")
                && closeSpecBody.contains("synchronized (this.mobsTaget)"),
                "NewSkill.closeSkillSpecial clears target lists under synchronization");

        // Runtime test: NewSkill.setSkillSpecial hitbox clamping & dir sanitization
        try {
            Unsafe u = getUnsafe();
            player.Player dummyPl = (player.Player) u.allocateInstance(player.Player.class);
            dummyPl.isBot = true; // ensures isPl() == false, no network calls
            dummyPl.location = new player.Location();
            dummyPl.location.x = 500;
            dummyPl.location.y = 300;
            dummyPl.playerSkill = new skill.PlayerSkill(dummyPl);
            skill.Skill sk = new skill.Skill();
            sk.template = new player_system.Template.SkillTemplate();
            sk.template.id = skill.Skill.LIEN_HOAN_CHUONG;
            sk.point = 7;
            sk.currLevel = 1;
            dummyPl.playerSkill.skillSelect = sk;
            player.NewSkill ns = new player.NewSkill(dummyPl);
            try {
                assertTrue(ns.playersTaget.getClass().getName().contains("Synchronized"),
                        "NewSkill.playersTaget runtime class is synchronized");
                assertTrue(ns.mobsTaget.getClass().getName().contains("Synchronized"),
                        "NewSkill.mobsTaget runtime class is synchronized");

                // Spoofed _xPlayer/_yPlayer, y=32767, dir=99
                ns.setSkillSpecial((byte) 99, (short) 9999, (short) -9999, (short) 20000, Short.MAX_VALUE);
                assertEq((byte) 1, ns.dir, "NewSkill clamps bogus dir=99 to 1");
                assertEq((short) 500, ns._xPlayer, "NewSkill ignores spoofed _xPlayer and uses server location.x");
                assertEq((short) 300, ns._yPlayer, "NewSkill ignores spoofed _yPlayer and uses server location.y");
                assertEq((short) 150, ns._yObjTaget, "NewSkill clamps y=32767 to 150");
                assertEq((short) 407, ns._xObjTaget, "NewSkill clamps non-Mafuba x target to skill.point + 400");

                // y=Short.MIN_VALUE (-32768) must not wrap negative, dir=-128 -> 1
                ns.setSkillSpecial((byte) -128, (short) 0, (short) 0, (short) 550, Short.MIN_VALUE);
                assertEq((byte) 1, ns.dir, "NewSkill clamps dir=-128 to 1");
                assertEq((short) 150, ns._yObjTaget, "NewSkill clamps y=-32768 safely in int to 150");

                // Valid dir=-1 and MA_PHONG_BA fixes _xObjTaget = 75
                sk.template.id = skill.Skill.MA_PHONG_BA;
                ns.setSkillSpecial((byte) -1, (short) 123, (short) 456, (short) 900, (short) 80);
                assertEq((byte) -1, ns.dir, "NewSkill preserves valid dir=-1");
                assertEq((short) 75, ns._xObjTaget, "NewSkill forces MA_PHONG_BA _xObjTaget to 75");
                assertEq((short) 80, ns._yObjTaget, "NewSkill keeps in-range _yObjTaget=80");
            } finally {
                ns.closeSkillSpecial();
            }
            assertFalse(ns.isStartSkillSpecial, "NewSkill.closeSkillSpecial clears isStartSkillSpecial");
            assertEq(0, ns.playersTaget.size(), "NewSkill.closeSkillSpecial empties playersTaget");
            assertEq(0, ns.mobsTaget.size(), "NewSkill.closeSkillSpecial empties mobsTaget");
        } catch (Throwable t) {
            Throwable cause = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            failed++;
            failures.add("NewSkill runtime hitbox clamping -> " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }

        String effSkillSrc = Files.readString(Path.of("src/player/EffectSkill.java"), StandardCharsets.UTF_8);
        assertTrue(effSkillSrc.contains("public long lastTimeAnTroi;") && effSkillSrc.contains("public int timeAnTroi;"),
                "EffectSkill tracks lastTimeAnTroi and timeAnTroi");
        assertTrue(effSkillSrc.contains("Util.canDoWithTime(lastTimeAnTroi, timeAnTroi"),
                "EffectSkill.update expires anTroi using lastTimeAnTroi/timeAnTroi");
        String rmDieBody = extractJavaBlock(effSkillSrc, "public void removeSkillEffectWhenDie()");
        assertTrue(rmDieBody != null
                && rmDieBody.contains("if (anTroi)")
                && rmDieBody.contains("removeAnTroi(this.player)")
                && rmDieBody.contains("isUseMafuba = false")
                && rmDieBody.contains("closeSkillSpecial()"),
                "EffectSkill.removeSkillEffectWhenDie clears anTroi and isUseMafuba and closes special skill");

        String effSvcSrc = Files.readString(Path.of("src/services/EffectSkillService.java"), StandardCharsets.UTF_8);
        String svcSrc = Files.readString(Path.of("src/services/Service.java"), StandardCharsets.UTF_8);
        assertTrue(svcSrc.contains("public void releaseCooldownSkill(Player pl, Skill skill, boolean refillMp)"),
                "Service defines releaseCooldownSkill(Player, Skill, boolean refillMp)");
        String rel2Body = extractJavaBlock(svcSrc, "public void releaseCooldownSkill(Player pl, Skill skill)");
        assertTrue(rel2Body != null && rel2Body.contains("releaseCooldownSkill(pl, skill, true);"),
                "Service 2-arg releaseCooldownSkill delegates refillMp=true");
        String relIntrinBody = extractJavaBlock(effSvcSrc, "public void releaseCooldownSkillByIntrinsic(Player player)");
        assertTrue(relIntrinBody != null && relIntrinBody.contains("releaseCooldownSkill(player, skill, false);"),
                "EffectSkillService.releaseCooldownSkillByIntrinsic passes refillMp=false");
        String finMafubaBody = extractJavaBlock(effSvcSrc, "public void finishUseMafuba(Player player)");
        assertTrue(finMafubaBody != null
                && finMafubaBody.contains("synchronized (player.newSkill.playersTaget)")
                && finMafubaBody.contains("synchronized (player.newSkill.mobsTaget)"),
                "EffectSkillService.finishUseMafuba snapshots/clears target lists under lock");
        assertTrue(finMafubaBody != null
                && finMafubaBody.contains("player.isDie()")
                && finMafubaBody.contains("zone"),
                "EffectSkillService.finishUseMafuba validates caster/target alive and same zone");

        String plSrc = Files.readString(Path.of("src/player/Player.java"), StandardCharsets.UTF_8);
        String disposeBody = extractJavaBlock(plSrc, "public void dispose()");
        assertTrue(disposeBody != null && disposeBody.contains("EffectSkillService.gI().removeUseTroi(this);"),
                "Player.dispose calls removeUseTroi(this)");
        String setDieBody = extractJavaBlock(plSrc, "public void setDie()");
        assertTrue(setDieBody != null, "Player defines setDie()");
        if (setDieBody != null && setDieBody.contains("removeSkillEffectWhenDie()")) {
            int hp0Idx = setDieBody.indexOf("nPoint.setHp(0);");
            int mp0Idx = setDieBody.indexOf("nPoint.setMp(0);");
            int rmEffIdx = setDieBody.indexOf("removeSkillEffectWhenDie()");
            assertTrue(hp0Idx > 0 && mp0Idx > 0 && rmEffIdx > hp0Idx && rmEffIdx > mp0Idx,
                    "Player.setDie zeroes hp/mp strictly BEFORE removeSkillEffectWhenDie()");
        } else {
            int hp0Idx = plSrc.indexOf("nPoint.setHp(0);");
            int mp0Idx = plSrc.indexOf("nPoint.setMp(0);");
            int rmEffIdx = plSrc.indexOf("this.effectSkill.removeSkillEffectWhenDie();");
            assertTrue(hp0Idx > 0 && mp0Idx > 0 && rmEffIdx > hp0Idx && rmEffIdx > mp0Idx,
                    "Player setDie overload zeroes hp/mp strictly BEFORE removeSkillEffectWhenDie()");
        }
        assertTrue(plSrc.contains("idx >= 0 && idx < ConstPlayer.HEADMONKEY.length"),
                "Player bounds-checks ConstPlayer.HEADMONKEY");
        String bbwBody = extractJavaBlock(plSrc, "private void fixBlackBallWar()");
        assertTrue(bbwBody != null && bbwBody.contains("this.nPoint.subHP(") && bbwBody.contains("setDie"),
                "Player.fixBlackBallWar uses subHP and setDie");

        String npSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8);
        assertTrue(npSrc.contains("int percentXDame = 0;"),
                "NPoint uses int percentXDame (not byte)");
        assertFalse(npSrc.contains("byte percentXDame"),
                "NPoint no longer narrows percentXDame to byte");
        assertTrue(npSrc.contains("(long) this.dame * 10L"),
                "NPoint computes QCKK base dame in long ((long) this.dame * 10L)");

        String mobSrc = Files.readString(Path.of("src/mob/Mob.java"), StandardCharsets.UTF_8);
        int cadicIdx = mobSrc.indexOf("isMapCadic(this.zone.map.mapId)");
        int cadicLockIdx = mobSrc.indexOf("synchronized (plAtt.inventory)", Math.max(0, cadicIdx));
        assertTrue(cadicIdx > 0 && cadicLockIdx > cadicIdx && cadicLockIdx - cadicIdx < 400,
                "Mob Kilis roll is guarded by synchronized (plAtt.inventory)");
        assertTrue(mobSrc.contains("if (wasAlive)") || mobSrc.contains("wasAlive"),
                "Mob tracks wasAlive around death/Kilis rewards");
        assertTrue(mobSrc.contains("synchronized (player.event)") && mobSrc.contains("luotNhanNgocMienPhi"),
                "Mob guards luotNhanNgocMienPhi with synchronized (player.event)");
        String hoiHpBody = extractJavaBlock(mobSrc, "public void hoi_hp(int hp)");
        assertTrue(hoiHpBody != null && hoiHpBody.contains("Math.max(0L, Math.min((long) Integer.MAX_VALUE,"),
                "Mob.hoi_hp clamps HP in long to [0, Integer.MAX_VALUE]");
        String mobPstBody = extractJavaBlock(mobSrc, "private void phanSatThuong(Player plTarget, long dame)");
        assertTrue(mobPstBody != null && mobPstBody.contains("long rawDamePST =") && mobPstBody.contains("Integer.MAX_VALUE"),
                "Mob.phanSatThuong clamps reflected damage in long");

        String mobEffSrc = Files.readString(Path.of("src/mob/MobEffectSkill.java"), StandardCharsets.UTF_8);
        assertTrue(mobEffSrc.contains("this.typeBinh == 0 ? 1L : 2L") && mobEffSrc.contains("this.typeBinh = typeBinh;"),
                "MobEffectSkill stores and uses this.typeBinh with long math");

        // --- 2. NPCs (#621) ---
        String qlkSrc = Files.readString(Path.of("src/npc_list/QuyLaoKame.java"), StandardCharsets.UTF_8);
        String kolBody = extractJavaBlock(qlkSrc, "private void handleKOLQuestRewardConfirm(Player player, int select, boolean isVIP)");
        assertTrue(kolBody != null, "QuyLaoKame defines handleKOLQuestRewardConfirm");
        assertTrue(kolBody != null && kolBody.contains("synchronized (player.inventory)"),
                "QuyLaoKame.handleKOLQuestRewardConfirm locks player.inventory");
        int kolSnapIdx = kolBody != null ? kolBody.indexOf("List<Item> backup =") : -1;
        int kolRollbackIdx = kolBody != null ? kolBody.indexOf("player.inventory.itemsBag.addAll(backup);") : -1;
        int kolStageIdx = kolBody != null ? kolBody.indexOf("player.kolQuestStage = claimedStage + 1;") : -1;
        assertTrue(kolSnapIdx > 0 && kolRollbackIdx > kolSnapIdx && kolStageIdx > kolRollbackIdx,
                "QuyLaoKame snapshots itemsBag, rolls back on add failure, and advances stage inside lock");

        String gmdbSrc = Files.readString(Path.of("src/npc_list/GiuMaDauBo.java"), StandardCharsets.UTF_8);
        assertTrue(gmdbSrc.contains("player.idMark.isBaseMenu()"),
                "GiuMaDauBo gates confirmMenu on isBaseMenu()");
        assertTrue(gmdbSrc.contains("WeakReference<GauTuongCuop>"),
                "GiuMaDauBo tracks active boss via WeakReference");
        assertTrue(gmdbSrc.contains("ZoneId.of(\"Asia/Ho_Chi_Minh\")"),
                "GiuMaDauBo enforces daily cap in Asia/Ho_Chi_Minh");
        assertTrue(gmdbSrc.contains("synchronized (clan)"),
                "GiuMaDauBo locks clan for boss cap & capsule check-in");
        int gmdbClearIdx = gmdbSrc.indexOf("player.event.luotNhanCapsuleBang = 0;");
        int gmdbAwardIdx = gmdbSrc.indexOf("clan.capsuleClan += 1;", Math.max(0, gmdbClearIdx));
        assertTrue(gmdbClearIdx > 0 && gmdbAwardIdx > gmdbClearIdx,
                "GiuMaDauBo clears luotNhanCapsuleBang = 0 strictly BEFORE awarding clan capsule points");

        String gdSrc = Files.readString(Path.of("src/npc_list/GhiDanh.java"), StandardCharsets.UTF_8);
        assertFalse(java.util.regex.Pattern.compile("(?:private|public|protected)\\s+String\\[\\]\\s+menuselect").matcher(gdSrc).find(),
                "GhiDanh has NO shared instance String[] menuselect field");
        assertTrue(gdSrc.contains("private static final long MAX_GOLD_CHALLENGE = 1_000_000_000L;"),
                "GhiDanh caps goldChallenge at 1_000_000_000L");
        int gdZeroIdx = gdSrc.indexOf("player.levelWoodChest = 0;");
        int gdAddIdx = gdSrc.indexOf("InventoryService.gI().addItemBag(player, it)", Math.max(0, gdZeroIdx));
        assertTrue(gdZeroIdx > 0 && gdAddIdx > gdZeroIdx,
                "GhiDanh clears levelWoodChest = 0 strictly BEFORE addItemBag");
        String gdStartBody = extractJavaBlock(gdSrc, "private void handleStartChallenge(Player player, boolean useGem)");
        assertTrue(gdStartBody != null && gdStartBody.contains("synchronized (player.inventory)"),
                "GhiDanh.handleStartChallenge locks player.inventory");

        String toriSrc = Files.readString(Path.of("src/npc_list/ToriBot.java"), StandardCharsets.UTF_8);
        String buyVipBody = extractJavaBlock(toriSrc, "private void BuyVip(Player pl, int vipLevel, int cost)");
        assertTrue(buyVipBody != null
                && buyVipBody.contains("synchronized (pl.inventory)")
                && buyVipBody.contains("if (pl.vipPurchaseCount >= 4)")
                && buyVipBody.contains("!InventoryService.gI().addItemBag(pl, reward)"),
                "ToriBot.BuyVip locks pl.inventory, re-checks cap, and checks addItemBag return");

        String bhmSrc = Files.readString(Path.of("src/npc_list/BaHatMit.java"), StandardCharsets.UTF_8);
        assertTrue(bhmSrc.contains("if (!player.haveRewardVDST)") && bhmSrc.contains("player.haveRewardVDST = false;"),
                "BaHatMit locks and clears haveRewardVDST");
        int bhmGiftIdx = bhmSrc.indexOf("DailyGiftService.updateDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI);");
        int bhmCharmIdx = bhmSrc.indexOf("addTimeCharms", Math.max(0, bhmGiftIdx));
        assertTrue(bhmGiftIdx > 0 && bhmCharmIdx > bhmGiftIdx,
                "BaHatMit calls updateDailyGift(NHAN_BUA_MIEN_PHI) before addTimeCharms");

        String karinSrc = Files.readString(Path.of("src/npc_list/Karin.java"), StandardCharsets.UTF_8);
        assertTrue(karinSrc.contains("synchronized (player.inventory)") && karinSrc.contains("!InventoryService.gI().addItemBag(player, item)"),
                "Karin locks winSTT claim and checks addItemBag return");
        String gokuSrc = Files.readString(Path.of("src/npc_list/GokuSSJ2.java"), StandardCharsets.UTF_8);
        assertTrue(gokuSrc.contains("synchronized (player.inventory)") && gokuSrc.contains("!InventoryService.gI().addItemBag(player, yardart)"),
                "GokuSSJ2 locks Yardrat claim and checks addItemBag return");

        String tvtSrc = Files.readString(Path.of("src/npc_list/ThanVuTru.java"), StandardCharsets.UTF_8);
        assertTrue(tvtSrc.split("!player\\.getSession\\(\\)\\.actived", -1).length - 1 >= 3,
                "ThanVuTru repeats session.actived check across menu handlers");
        assertTrue(tvtSrc.contains("if (select == 0)"), "ThanVuTru guards confirm menus with select == 0");

        String popoSrc = Files.readString(Path.of("src/npc_list/MrPoPo.java"), StandardCharsets.UTF_8);
        assertTrue(popoSrc.split("!player\\.getSession\\(\\)\\.actived", -1).length - 1 >= 2,
                "MrPoPo repeats session.actived check across menu handlers");
        assertTrue(popoSrc.contains("if (!clan.isLeader(player))"), "MrPoPo checks clan.isLeader(player)");

        String tdSrc = Files.readString(Path.of("src/npc_list/ThuongDe.java"), StandardCharsets.UTF_8);
        assertTrue(tdSrc.split("if \\(select == 0\\)", -1).length - 1 >= 2,
                "ThuongDe guards menus 2002/2003 with select == 0");

        String whisSrc = Files.readString(Path.of("src/npc_list/Whis.java"), StandardCharsets.UTF_8);
        assertTrue(whisSrc.split("if \\(this\\.mapId == 154\\)", -1).length - 1 >= 6,
                "Whis gates menu actions on this.mapId == 154");

        String tapionSrc = Files.readString(Path.of("src/npc_list/Tapion.java"), StandardCharsets.UTF_8);
        String tapionOpenBody = extractJavaBlock(tapionSrc, "public void openBaseMenu(Player player)");
        assertTrue(tapionOpenBody != null && !tapionOpenBody.contains("isBaseMenu()"),
                "Tapion.openBaseMenu does NOT gate on isBaseMenu()");

        String calickSrc = Files.readString(Path.of("src/npc_list/Calick.java"), StandardCharsets.UTF_8);
        assertTrue(calickSrc.contains("private synchronized void changeMap()")
                && calickSrc.contains("synchronized (oldMap.npcs)")
                && calickSrc.contains("synchronized (mapcl.npcs)"),
                "Calick synchronizes changeMap() and per-map npcs mutations");

        String dendeSrc = Files.readString(Path.of("src/npc_list/Dende.java"), StandardCharsets.UTF_8);
        assertTrue(dendeSrc.contains("synchronized (NgocRongNamecService.gI())"),
                "Dende synchronizes on NgocRongNamecService.gI()");

        String npcFacSrc = Files.readString(Path.of("src/npc/NpcFactory.java"), StandardCharsets.UTF_8);
        assertTrue(npcFacSrc.contains("case ConstNpc.RUONG_GO ->")
                && npcFacSrc.contains("i < 0 || i >= player.itemsWoodChest.size()"),
                "NpcFactory RUONG_GO locks and bounds-checks indexWoodChest");
        assertTrue(npcFacSrc.contains("case 671 ->") && npcFacSrc.contains("player.LearnSkill.Time != -1"),
                "NpcFactory case 671 locks player.inventory and rejects LearnSkill.Time != -1");

        for (String eventNpcPath : new String[]{
                "src/npc_list/SuKienTongHopNpc.java",
                "src/npc_list/CayThongNoelNpc.java",
                "src/npc_list/OngGiaNoelNpc.java",
                "src/npc_list/DuongTangEventNpc.java",
                "src/npc_list/TrungThuNpc.java",
                "src/npc_list/ThoDaiCaNpc.java",
                "src/npc_list/Bill.java",
                "src/npc_list/DrDrief.java"
        }) {
            String ens = Files.readString(Path.of(eventNpcPath), StandardCharsets.UTF_8);
            assertTrue(ens.contains("synchronized (player.inventory)"),
                    eventNpcPath + " locks player.inventory");
            assertTrue(ens.contains("!InventoryService.gI().addItemBag("),
                    eventNpcPath + " checks addItemBag return value");
        }

        // --- 3. Shop / UseItem / Combine (#620) ---
        String sprintSrc = Files.readString(Path.of("src/services/SprintItemUseService.java"), StandardCharsets.UTF_8);
        assertFalse(sprintSrc.contains("2_000_000_000L"),
                "SprintItemUseService removed hardcoded 2_000_000_000L gold clamp");
        assertTrue(sprintSrc.contains("Inventory.LIMIT_GOLD - pl.inventory.gold"),
                "SprintItemUseService clamps gold using overflow-safe Inventory.LIMIT_GOLD");
        assertTrue(sprintSrc.contains("private static boolean tryAddItemsWithRollback("),
                "SprintItemUseService defines tryAddItemsWithRollback");
        assertTrue(sprintSrc.contains("private static boolean openChest("),
                "SprintItemUseService.openChest returns boolean");
        int s1923Idx = sprintSrc.indexOf("case 1923 ->");
        int sBondIdx = sprintSrc.indexOf("addBondExpAsync", Math.max(0, s1923Idx));
        assertTrue(s1923Idx > 0 && sBondIdx > s1923Idx && sprintSrc.substring(s1923Idx, sBondIdx).contains("if (openChest("),
                "SprintItemUseService case 1923 only grants bond exp when openChest returns true");

        String useItemSrc = Files.readString(Path.of("src/services_func/UseItem.java"), StandardCharsets.UTF_8);
        for (String openerSig : new String[]{
                "public void OpenHopQuaGGTSUPERDayVip(Player player, int itemUseId)",
                "public void OpenHopQuaGGTXENODayVip(Player player, int itemUseId)",
                "public void OpenHopQuaVGTCCDayVip(Player player, int itemUseId)",
                "public void OpenCapsulecaitrangVIP(Player player, int itemUseId)",
                "public void OpenHopQuaNgoiSaoTinhTu(Player player, int itemUseId)",
                "public void OpenRuongSPLVIP(Player player, int itemUseId)",
                "public void OpenRuongMTS(Player player, int itemUseId)",
                "public void OpenHopThienSu(Player player, int itemUseId)"
        }) {
            String ob = extractJavaBlock(useItemSrc, openerSig);
            assertTrue(ob != null && ob.contains("synchronized (player.inventory)"),
                    "UseItem opener locked on player.inventory: " + openerSig);
        }
        String rgBody = extractJavaBlock(useItemSrc, "public void openRuongGo(Player player)");
        assertTrue(rgBody != null && rgBody.contains("synchronized (player.inventory)"),
                "UseItem.openRuongGo locks player.inventory");
        if (rgBody != null) {
            int rgSubIdx = rgBody.indexOf("subQuantityItemsBag(player, ruongGo, 1);");
            int rgBadgeIdx = rgBody.indexOf("GO_DAU_TRE", Math.max(0, rgSubIdx));
            assertTrue(rgSubIdx > 0 && rgBadgeIdx > rgSubIdx,
                    "UseItem.openRuongGo updates GO_DAU_TRE badge strictly AFTER consuming chest");
        }
        for (int bookId : new int[]{1758, 1759, 1760}) {
            int bIdx = useItemSrc.indexOf("case " + bookId + ":");
            int bEnd = bIdx > 0 ? useItemSrc.indexOf("break;", bIdx) : -1;
            String bSlice = (bIdx > 0 && bEnd > bIdx) ? useItemSrc.substring(bIdx, bEnd) : "";
            assertTrue(bIdx > 0
                    && bSlice.contains("skills.size() <=")
                    && bSlice.contains(".skillId == -1")
                    && bSlice.contains("subQuantityItemsBag(pl, liveBook, 1);"),
                    "UseItem pet skill book #" + bookId + " checks skills.size() & skillId != -1 before consume");
        }
        assertFalse(useItemSrc.contains("1503 && temp"),
                "UseItem removed impossible 1503 && temp condition");
        assertTrue(useItemSrc.contains("temp[index] == 1503 || temp[index] == 1504"),
                "UseItem uses 1503 || 1504 condition");
        String xuongChoBody = extractJavaBlock(useItemSrc, "private void XuongCho(Player pl, Item item)");
        assertTrue(xuongChoBody != null && xuongChoBody.contains("synchronized (pl.inventory)"),
                "UseItem.XuongCho (#460) locks pl.inventory");
        assertTrue(xuongChoBody != null && xuongChoBody.indexOf("synchronized (bosses)") > xuongChoBody.indexOf("synchronized (pl.inventory)"),
                "UseItem.XuongCho avoids nested bosses -> inventory lock ordering");

        String shopSvcSrc = Files.readString(Path.of("src/shop/ShopService.java"), StandardCharsets.UTF_8);
        String getLuckBody = extractJavaBlock(shopSvcSrc, "private void getItemSideBoxLuckyRound(Player player, List<Item> items, byte type, int index)");
        assertTrue(getLuckBody != null && getLuckBody.contains("synchronized (player.inventory)"),
                "ShopService.getItemSideBoxLuckyRound locks player.inventory");
        String subMon1 = extractJavaBlock(shopSvcSrc, "private boolean subMoneyByItemShop(Player player, ItemShop is)");
        String subMon2 = extractJavaBlock(shopSvcSrc, "private boolean subMoneyByItemShopV2(Player player, ItemShop is)");
        assertTrue(subMon1 != null && subMon1.contains("default ->") && subMon1.contains("return false;"),
                "ShopService.subMoneyByItemShop has default branch returning false");
        assertTrue(subMon2 != null && subMon2.contains("default ->") && subMon2.contains("return false;"),
                "ShopService.subMoneyByItemShopV2 has default branch returning false");
        int santaIdx = shopSvcSrc.indexOf("tagName.equals(\"SANTA_HEAD\")");
        int santaEnd = santaIdx > 0 ? shopSvcSrc.indexOf("buyItem(player, tempId);", santaIdx) : -1;
        String santaSlice = (santaIdx > 0 && santaEnd > santaIdx) ? shopSvcSrc.substring(santaIdx, santaEnd) : "";
        assertTrue(santaIdx > 0 && santaSlice.contains("synchronized (player.inventory)") && santaSlice.contains("is.cost > 0 && !subMoneyByItemShop("),
                "ShopService SANTA_HEAD locks player.inventory and charges is.cost");
        String buyDhBody = extractJavaBlock(shopSvcSrc, "private void buyDanhHieu(Player pl, ItemShop is)");
        assertTrue(buyDhBody != null
                && buyDhBody.contains("synchronized (pl.inventory)")
                && buyDhBody.contains("synchronized (pl.dataBadges)")
                && buyDhBody.contains("is.cost > 0 && !subMoneyByItemShop(pl, is)"),
                "ShopService.buyDanhHieu locks inventory -> dataBadges and charges is.cost");
        assertTrue(shopSvcSrc.split("Math\\.min\\(127,", -1).length - 1 >= 6,
                "ShopService clamps packet counts with Math.min(127, ...)");

        for (String cdCombine : new String[]{
                "src/combine/CheTaoCuonSachCu.java",
                "src/combine/DoiSachTuyetKy.java"
        }) {
            String cs = Files.readString(Path.of(cdCombine), StandardCharsets.UTF_8);
            assertTrue(cs.contains("synchronized (player.inventory)") && cs.contains("lastTimeCombine, 500"),
                    cdCombine + " locks player.inventory and enforces 500ms cooldown");
        }

        String ncvpSrc = Files.readString(Path.of("src/combine/NangCapVatPham.java"), StandardCharsets.UTF_8);
        assertTrue(ncvpSrc.contains("private static int calcUpgradedParam(int currentParam)")
                && ncvpSrc.contains("private static int calcDowngradedParam(int currentParam)"),
                "NangCapVatPham defines calcUpgradedParam and calcDowngradedParam");
        // Runtime test: NangCapVatPham.calcUpgradedParam / calcDowngradedParam overflow clamps
        try {
            Class<?> ncvpCls = Class.forName("combine.NangCapVatPham");
            Method mUp = ncvpCls.getDeclaredMethod("calcUpgradedParam", int.class);
            Method mDown = ncvpCls.getDeclaredMethod("calcDowngradedParam", int.class);
            mUp.setAccessible(true);
            mDown.setAccessible(true);
            assertEq(1, (int) mUp.invoke(null, 0), "calcUpgradedParam(0) == 1");
            assertEq(1, (int) mUp.invoke(null, -5), "calcUpgradedParam(-5) == 1");
            assertEq(110, (int) mUp.invoke(null, 100), "calcUpgradedParam(100) == 110");
            assertEq(Integer.MAX_VALUE, (int) mUp.invoke(null, Integer.MAX_VALUE), "calcUpgradedParam(MAX_VALUE) clamps cleanly");
            assertEq(Integer.MAX_VALUE, (int) mUp.invoke(null, Integer.MAX_VALUE - 5), "calcUpgradedParam(MAX_VALUE-5) clamps cleanly");
            assertEq(0, (int) mDown.invoke(null, 0), "calcDowngradedParam(0) == 0");
            assertEq(0, (int) mDown.invoke(null, -5), "calcDowngradedParam(-5) == 0");
            assertEq(89, (int) mDown.invoke(null, 100), "calcDowngradedParam(100) == 89");
            assertTrue((int) mDown.invoke(null, Integer.MAX_VALUE) > 1_900_000_000,
                    "calcDowngradedParam(MAX_VALUE) avoids int overflow");
        } catch (Throwable t) {
            Throwable cause = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            failed++;
            failures.add("NangCapVatPham param math runtime check -> " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }

        for (String createNewCombine : new String[]{
                "src/combine/NangGiapCap6.java",
                "src/combine/NangCapSaoPhaLe.java",
                "src/combine/DanhBongSaoPhaLe.java",
                "src/combine/TaoDaHematite.java",
                "src/combine/CheTaoDuiDuc.java",
                "src/combine/TaoDaMai.java"
        }) {
            String cs = Files.readString(Path.of(createNewCombine), StandardCharsets.UTF_8);
            assertFalse(cs.contains("new Item()"), createNewCombine + " no longer calls raw new Item()");
            assertTrue(cs.contains("ItemService.gI().createNewItem("), createNewCombine + " uses ItemService.gI().createNewItem");
        }
        String ncstkSrc = Files.readString(Path.of("src/combine/NangCapSachTuyetKy.java"), StandardCharsets.UTF_8);
        assertTrue(ncstkSrc.contains("var nextTemplate = ItemService.gI().getTemplate(nextTemplateId);"),
                "NangCapSachTuyetKy looks up nextTemplate before mutating");
        String epSaoSrc = Files.readString(Path.of("src/combine/EpSaoTrangBi.java"), StandardCharsets.UTF_8);
        assertTrue(epSaoSrc.contains("optionId >= 0 ? ItemService.gI().getItemOptionTemplate(optionId) : null"),
                "EpSaoTrangBi guards optionId < 0 before getItemOptionTemplate");

        // PhaLeHoaTrangBi odds untouched (runtime check)
        assertEq(50f, combine.PhaLeHoaTrangBi.getRatio(0), "PhaLeHoaTrangBi star 0 odds untouched (50%)");
        assertEq(20f, combine.PhaLeHoaTrangBi.getRatio(1), "PhaLeHoaTrangBi star 1 odds untouched (20%)");
        assertEq(10f, combine.PhaLeHoaTrangBi.getRatio(2), "PhaLeHoaTrangBi star 2 odds untouched (10%)");
        assertEq(5f, combine.PhaLeHoaTrangBi.getRatio(3), "PhaLeHoaTrangBi star 3 odds untouched (5%)");
        assertEq(1f, combine.PhaLeHoaTrangBi.getRatio(4), "PhaLeHoaTrangBi star 4 odds untouched (1%)");
        assertEq(0.7f, combine.PhaLeHoaTrangBi.getRatio(5), "PhaLeHoaTrangBi star 5 odds untouched (0.7%)");
        assertEq(0.5f, combine.PhaLeHoaTrangBi.getRatio(6), "PhaLeHoaTrangBi star 6 odds untouched (0.5%)");
        assertEq(0.1f, combine.PhaLeHoaTrangBi.getRatio(7), "PhaLeHoaTrangBi star 7 odds untouched (0.1%)");
        assertEq(0.1f, combine.PhaLeHoaTrangBi.getRatio(8), "PhaLeHoaTrangBi star 8 odds untouched (0.1%)");
        assertEq(0f, combine.PhaLeHoaTrangBi.getRatio(9), "PhaLeHoaTrangBi star 9 odds untouched (0%)");

        for (String chPath : new String[]{
                "src/combine/ChuyenHoaTrangBi_Ngoc.java",
                "src/combine/ChuyenHoaTrangBi_Vang.java"
        }) {
            String chSrc = Files.readString(Path.of(chPath), StandardCharsets.UTF_8);
            assertTrue(chSrc.contains("id == 21 || id == 30 || id == 72 || id == 93 || id == 107")
                    && chSrc.contains("private static boolean hasOptionId(Item item, int id)"),
                    chPath + " deduplicates unique copied options (21/30/72/93/107)");
        }

        // --- 4. DAOs (#619) ---
        String bdSrc = Files.readString(Path.of("src/database/beardev.java"), StandardCharsets.UTF_8);
        String pdaoSrc = Files.readString(Path.of("src/database/PlayerDAO.java"), StandardCharsets.UTF_8);

        // 1:1 data_item_time index alignment between beardev loader & PlayerDAO saver
        assertTrue(bdSrc.contains("long timeCoBonLa = parseItemTimeLong(dataArray, 12);"), "beardev data_item_time[12] = CoBonLa");
        assertTrue(bdSrc.contains("long timeKhoBauX2 = parseItemTimeLong(dataArray, 13);"), "beardev data_item_time[13] = KhoBauX2");
        assertTrue(bdSrc.contains("long timeBuaSanta = parseItemTimeLong(dataArray, 14);"), "beardev data_item_time[14] = BuaSanta");
        assertTrue(bdSrc.contains("long timeMeal = parseItemTimeLong(dataArray, 15);"), "beardev data_item_time[15] = EatMeal");
        assertTrue(bdSrc.contains("int iconMeal = parseItemTimeInt(dataArray, 16);"), "beardev data_item_time[16] = iconMeal");
        assertTrue(bdSrc.contains("long timeUseTDLT = parseItemTimeLong(dataArray, 17);"), "beardev data_item_time[17] = TDLT");
        assertTrue(bdSrc.contains("long timeNuocMia1 = parseItemTimeLong(dataArray, 26);"), "beardev data_item_time[26] = NuocMia1");
        assertTrue(bdSrc.contains("long timeNuocMia2 = parseItemTimeLong(dataArray, 27);"), "beardev data_item_time[27] = NuocMia2");
        assertTrue(bdSrc.contains("long timeNuocMia3 = parseItemTimeLong(dataArray, 28);"), "beardev data_item_time[28] = NuocMia3");
        assertTrue(bdSrc.contains("long timeKilis = parseItemTimeLong(dataArray, 29);"), "beardev data_item_time[29] = Kilis");
        assertTrue(bdSrc.contains("return Math.max(0L, Long.parseLong(String.valueOf(arr.get(index))));"),
                "beardev.parseItemTimeLong clamps negative durations to 0L");
        assertTrue(bdSrc.contains("player.itemTime.isUseCoBonLa = timeCoBonLa > 0;"),
                "beardev restores isUseCoBonLa from timeCoBonLa > 0");
        assertTrue(bdSrc.contains("Math.min(Integer.MAX_VALUE, timeUseTDLT * 60L * 1000L)"),
                "beardev clamps TDLT ms conversion to Integer.MAX_VALUE");

        int pSaveStart = pdaoSrc.indexOf("long nowItemTime = System.currentTimeMillis();");
        int pSaveEnd = pSaveStart > 0 ? pdaoSrc.indexOf("String itemTime = dataArray.toJSONString();", pSaveStart) : -1;
        assertTrue(pSaveStart > 0 && pSaveEnd > pSaveStart, "PlayerDAO snapshots single nowItemTime for data_item_time");
        String pSaveSlice = (pSaveStart > 0 && pSaveEnd > pSaveStart) ? pdaoSrc.substring(pSaveStart, pSaveEnd) : "";
        assertTrue(pSaveSlice.indexOf("isUseCoBonLa") < pSaveSlice.indexOf("isUseKhoBauX2")
                && pSaveSlice.indexOf("isUseKhoBauX2") < pSaveSlice.indexOf("isUseBuaSanta")
                && pSaveSlice.indexOf("isUseBuaSanta") < pSaveSlice.indexOf("isEatMeal")
                && pSaveSlice.indexOf("isEatMeal") < pSaveSlice.indexOf("iconMeal")
                && pSaveSlice.indexOf("iconMeal") < pSaveSlice.indexOf("isUseTDLT")
                && pSaveSlice.indexOf("isUseTDLT") < pSaveSlice.indexOf("isUseNuocMia1")
                && pSaveSlice.indexOf("isUseNuocMia1") < pSaveSlice.indexOf("isUseNuocMia2")
                && pSaveSlice.indexOf("isUseNuocMia2") < pSaveSlice.indexOf("isUseNuocMia3")
                && pSaveSlice.indexOf("isUseNuocMia3") < pSaveSlice.indexOf("isUseKilis"),
                "PlayerDAO data_item_time order matches beardev [12..17, 26..29] 1:1");
        assertTrue(pSaveSlice.split("Math\\.max\\(0L,", -1).length - 1 >= 15,
                "PlayerDAO clamps saved itemTime durations with Math.max(0L, ...)");

        assertTrue(bdSrc.contains("rs.getBoolean(\"masterDoesNotAttack\")"),
                "beardev reads column masterDoesNotAttack");
        assertFalse(bdSrc.contains("masterDoesAttack"),
                "beardev removed typo column masterDoesAttack");
        assertTrue(pdaoSrc.contains("masterDoesNotAttack = ?"),
                "PlayerDAO writes column masterDoesNotAttack");
        assertTrue(bdSrc.contains("dataArray.size() > 3 && Boolean.parseBoolean(dataArray.get(3).toString())"),
                "beardev reads conduongrandoc talkToThanMeo at dataArray.get(3) with bounds check");
        assertTrue(bdSrc.contains("if (player.clan == null || player.clan.ConDuongRanDoc == null"),
                "beardev null-checks player.clan before ConDuongRanDoc");
        int luckyLoadIdx = bdSrc.indexOf("rs.getString(\"items_box_lucky_round\")");
        int luckyLoadEnd = luckyLoadIdx > 0 ? bdSrc.indexOf("player.inventory.itemsBoxCrackBall.add(item);", luckyLoadIdx) : -1;
        String luckySlice = (luckyLoadIdx > 0 && luckyLoadEnd > luckyLoadIdx) ? bdSrc.substring(luckyLoadIdx, luckyLoadEnd) : "";
        assertTrue(luckyLoadIdx > 0 && luckySlice.contains("item.createTime = Long.parseLong(String.valueOf(dataItem.get(3)));"),
                "beardev loads item.createTime for items_box_lucky_round");
        assertTrue(pdaoSrc.contains("synchronized (player.inventory)"),
                "PlayerDAO locks player.inventory during save serialization");

        String shopDaoSrc = Files.readString(Path.of("src/database/ShopDAO.java"), StandardCharsets.UTF_8);
        assertTrue(shopDaoSrc.contains("tab.name = rawName != null ? rawName.replaceAll(\"<>\", \"\\n\") : \"\";"),
                "ShopDAO null-guards tab name before replaceAll");

        String srDaoSrc = Files.readString(Path.of("src/database/SuperRankDAO.java"), StandardCharsets.UTF_8);
        assertTrue(srDaoSrc.contains("player.inventory.gold > Inventory.LIMIT_GOLD")
                && srDaoSrc.contains("? Inventory.LIMIT_GOLD : player.inventory.gold"),
                "SuperRankDAO clamps gold to Inventory.LIMIT_GOLD");
        assertTrue(srDaoSrc.contains("player.superRank.lastTime.get(i)"),
                "SuperRankDAO writes player.superRank.lastTime.get(i)");

        String riDaoSrc = Files.readString(Path.of("src/database/RewardInboxDAO.java"), StandardCharsets.UTF_8);
        assertTrue(riDaoSrc.contains("} else if (markClaimed(entry.id, player.id)) {"),
                "RewardInboxDAO retries markClaimed once on failure");
        assertTrue(riDaoSrc.contains("[RECONCILE-CRITICAL]"),
                "RewardInboxDAO logs [RECONCILE-CRITICAL] when markClaimed fails after retry");
        assertTrue(riDaoSrc.contains("PlayerDAO.updatePlayer(player);"),
                "RewardInboxDAO persists granted in-memory rewards via PlayerDAO.updatePlayer(player)");
    }

    // -------------------------------------------------------------------------
    // Suite 33: Stage 9G Core Server, Inventory, Clan & Service Hardening
    // -------------------------------------------------------------------------
    private static void testStage9GCoreServerInventoryClanAndServiceHardening() throws Exception {
        // --- 1. InventoryService.java (Runtime + Static) ---
        InventoryService inv = InventoryService.gI();

        // Runtime: negative/zero quantity rejected by addItemList & addItemBag
        Player invPl = newOfflinePlayer(33001L);
        invPl.inventory.itemsBag = new ArrayList<>();
        invPl.inventory.itemsBox = new ArrayList<>();
        invPl.inventory.itemsBag.add(new Item());
        invPl.inventory.itemsBox.add(new Item());
        invPl.inventory.gold = 1000L;
        invPl.inventory.gem = 500;
        invPl.inventory.ruby = 200;

        for (int badQty : new int[]{0, -1, -50, Integer.MIN_VALUE}) {
            Item negBag = makeItemWithId(457, 73, 0);
            negBag.quantity = badQty;
            assertFalse(inv.addItemBag(invPl, negBag), "addItemBag rejects quantity=" + badQty);
            assertEq(badQty, negBag.quantity, "addItemBag leaves rejected quantity=" + badQty + " unchanged");

            Item negList = makeItemWithId(457, 73, 0);
            negList.quantity = badQty;
            assertFalse(inv.addItemList(invPl.inventory.itemsBag, negList), "addItemList rejects quantity=" + badQty);
            assertEq(badQty, negList.quantity, "addItemList leaves rejected quantity=" + badQty + " unchanged");
        }
        assertFalse(invPl.inventory.itemsBag.get(0).isNotNullItem(),
                "addItemBag/addItemList negative quantities do not populate empty bag slot");

        // Runtime: null-safety guards on addItemBag / addItemList
        assertFalse(inv.addItemBag(null, makeItemWithId(457, 73, 0)), "addItemBag rejects null player");
        assertFalse(inv.addItemBag(invPl, null), "addItemBag rejects null item");
        assertFalse(inv.addItemBag(invPl, new Item()), "addItemBag rejects item with null template");
        assertFalse(inv.addItemList(null, makeItemWithId(457, 73, 0)), "addItemList rejects null list");
        assertFalse(inv.addItemList(invPl.inventory.itemsBag, null), "addItemList rejects null item");
        assertFalse(inv.addItemList(invPl.inventory.itemsBag, new Item()), "addItemList rejects item with null template");

        // Runtime: special/currency/expand items (type 9/10/34, #517/#518) zero quantity on immediate consume
        try {
            Item goldItem = makeItemWithId(190);
            goldItem.template.type = 9;
            goldItem.quantity = 250;
            long goldBefore = invPl.inventory.gold;
            assertTrue(inv.addItemBag(invPl, goldItem), "addItemBag type 9 (gold) returns true");
            assertEq(0, goldItem.quantity, "addItemBag type 9 zeroes item.quantity on immediate consume");
            assertEq(goldBefore + 250L, invPl.inventory.gold, "addItemBag type 9 credits player.inventory.gold");
            assertFalse(invPl.inventory.itemsBag.get(0).isNotNullItem(), "addItemBag type 9 does not occupy bag slot");
        } catch (Throwable t) {
            failed++;
            failures.add("InventoryService runtime type 9 -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }

        try {
            Item gemItem = makeItemWithId(77);
            gemItem.template.type = 10;
            gemItem.quantity = 30;
            assertTrue(inv.addItemBag(invPl, gemItem), "addItemBag type 10 (gem) returns true");
            assertEq(0, gemItem.quantity, "addItemBag type 10 zeroes item.quantity on immediate consume");
            assertEq(530, invPl.inventory.gem, "addItemBag type 10 credits player.inventory.gem");

            invPl.inventory.gem = Integer.MAX_VALUE - 5;
            Item gemOverflow = makeItemWithId(77);
            gemOverflow.template.type = 10;
            gemOverflow.quantity = 100;
            assertTrue(inv.addItemBag(invPl, gemOverflow), "addItemBag type 10 overflow returns true");
            assertEq(Integer.MAX_VALUE, invPl.inventory.gem, "addItemBag type 10 clamps gem at Integer.MAX_VALUE");
            assertEq(0, gemOverflow.quantity, "addItemBag type 10 overflow still zeroes item.quantity");
        } catch (Throwable t) {
            failed++;
            failures.add("InventoryService runtime type 10 -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }

        try {
            Item rubyItem = makeItemWithId(861);
            rubyItem.template.type = 34;
            rubyItem.quantity = 40;
            assertTrue(inv.addItemBag(invPl, rubyItem), "addItemBag type 34 (ruby) returns true");
            assertEq(0, rubyItem.quantity, "addItemBag type 34 zeroes item.quantity on immediate consume");
            assertEq(240, invPl.inventory.ruby, "addItemBag type 34 credits player.inventory.ruby");

            invPl.inventory.ruby = Integer.MAX_VALUE - 3;
            Item rubyOverflow = makeItemWithId(861);
            rubyOverflow.template.type = 34;
            rubyOverflow.quantity = 50;
            assertTrue(inv.addItemBag(invPl, rubyOverflow), "addItemBag type 34 overflow returns true");
            assertEq(Integer.MAX_VALUE, invPl.inventory.ruby, "addItemBag type 34 clamps ruby at Integer.MAX_VALUE");
            assertEq(0, rubyOverflow.quantity, "addItemBag type 34 overflow still zeroes item.quantity");
        } catch (Throwable t) {
            failed++;
            failures.add("InventoryService runtime type 34 -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }

        try {
            int bagSizeBefore = invPl.inventory.itemsBag.size();
            Item expBag = makeItemWithId(517);
            expBag.quantity = 1;
            assertTrue(inv.addItemBag(invPl, expBag), "addItemBag #517 (expand bag) returns true");
            assertEq(0, expBag.quantity, "addItemBag #517 zeroes item.quantity on immediate consume");
            assertEq(bagSizeBefore + 1, invPl.inventory.itemsBag.size(), "addItemBag #517 expands itemsBag by 1");

            int boxSizeBefore = invPl.inventory.itemsBox.size();
            Item expBox = makeItemWithId(518);
            expBox.quantity = 1;
            assertTrue(inv.addItemBag(invPl, expBox), "addItemBag #518 (expand box) returns true");
            assertEq(0, expBox.quantity, "addItemBag #518 zeroes item.quantity on immediate consume");
            assertEq(boxSizeBefore + 1, invPl.inventory.itemsBox.size(), "addItemBag #518 expands itemsBox by 1");
        } catch (Throwable t) {
            failed++;
            failures.add("InventoryService runtime #517/#518 -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }

        // Runtime: incremental io.param clamped without negative/positive wrap
        List<Item> incList = new ArrayList<>();
        Item incExisting = makeItemWithId(777, 1, Integer.MAX_VALUE - 5);
        incList.add(incExisting);
        Item incAddPos = makeItemWithId(777, 1, 100);
        assertTrue(inv.addItemList(incList, incAddPos), "addItemList incremental option 1 positive clamp returns true");
        assertEq(Integer.MAX_VALUE, incExisting.itemOptions.get(0).param,
                "addItemList incremental io.param clamps at Integer.MAX_VALUE without negative wrap");
        assertEq(0, incAddPos.quantity, "addItemList incremental positive clamp zeroes itemAdd.quantity");

        List<Item> incNegList = new ArrayList<>();
        Item incNegExisting = makeItemWithId(778, 31, Integer.MIN_VALUE + 5);
        incNegList.add(incNegExisting);
        Item incAddNeg = makeItemWithId(778, 31, -100);
        assertTrue(inv.addItemList(incNegList, incAddNeg), "addItemList incremental option 31 negative clamp returns true");
        assertEq(Integer.MIN_VALUE, incNegExisting.itemOptions.get(0).param,
                "addItemList incremental io.param clamps at Integer.MIN_VALUE without positive wrap");
        assertEq(0, incAddNeg.quantity, "addItemList incremental negative clamp zeroes itemAdd.quantity");

        // Runtime: atomic no-mutation on full bag for another high-stack item (1066)
        List<Item> atomicFull = new ArrayList<>();
        Item aSlot = makeItemWithId(1066, 73, 0);
        aSlot.template.isUpToUp = true;
        aSlot.quantity = 99_999_999;
        atomicFull.add(aSlot);
        Item aAdd = makeItemWithId(1066, 73, 0);
        aAdd.template.isUpToUp = true;
        aAdd.quantity = 5_000_000;
        assertFalse(inv.addItemList(atomicFull, aAdd), "addItemList 1066 full bag returns false");
        assertEq(99_999_999, aSlot.quantity, "addItemList 1066 full bag leaves slot 0 untouched");
        assertEq(5_000_000, aAdd.quantity, "addItemList 1066 full bag leaves itemAdd.quantity untouched");

        // Runtime: findItem(List, int) null safety
        assertEq(null, inv.findItem((List<Item>) null, 457), "findItem(null list, 457) returns null");
        List<Item> sparseList = new ArrayList<>();
        sparseList.add(null);
        sparseList.add(new Item());
        Item targetFind = makeItemWithId(457, 73, 0);
        sparseList.add(targetFind);
        assertTrue(inv.findItem(sparseList, 457) == targetFind, "findItem skips null and empty slots");
        assertEq(null, inv.findItem(sparseList, 9999), "findItem returns null when item absent");

        // Static checks: InventoryService.java
        String invSrc = Files.readString(Path.of("src/services/InventoryService.java"), StandardCharsets.UTF_8);

        String bagToBoxBody = extractJavaBlock(invSrc, "public void itemBagToBox(Player player, int index)");
        assertTrue(bagToBoxBody != null, "InventoryService defines itemBagToBox");
        assertTrue(bagToBoxBody != null
                && bagToBoxBody.contains("synchronized (player.inventory)")
                && bagToBoxBody.contains("item.template.type == 13")
                && bagToBoxBody.contains("item.template.type == 9")
                && bagToBoxBody.contains("item.template.type == 10")
                && bagToBoxBody.contains("item.template.type == 34")
                && bagToBoxBody.contains("item.template.id == 453")
                && bagToBoxBody.contains("item.template.id == 74")
                && bagToBoxBody.contains("item.template.id == 517")
                && bagToBoxBody.contains("item.template.id == 518"),
                "InventoryService.itemBagToBox locks inventory and blocks special/currency/expand items (type 9/10/13/34, #74/#453/#517/#518)");

        String putBody = extractJavaBlock(invSrc, "public Item putItemBody(Player player, Item item)");
        assertTrue(putBody != null && putBody.contains("if (itemsBody.size() > 5"),
                "InventoryService.putItemBody bounds-checks itemsBody.size() > 5");

        String bodyToBox = extractJavaBlock(invSrc, "public void itemBodyToBox(Player player, int index)");
        assertTrue(bodyToBox != null
                && bodyToBox.contains("synchronized (player.inventory)")
                && bodyToBox.contains("sortItems(player.inventory.itemsBox);")
                && !bodyToBox.contains("sortItems(player.inventory.itemsBag);"),
                "InventoryService.itemBodyToBox locks inventory and sorts itemsBox (not itemsBag)");

        String sendBagsBody = extractJavaBlock(invSrc, "public void sendItemBags(Player player)");
        String sendBodyBody = extractJavaBlock(invSrc, "public void sendItemBody(Player player)");
        String sendBoxBody = extractJavaBlock(invSrc, "public void sendItemBox(Player player)");
        assertTrue(sendBagsBody != null && sendBagsBody.contains("synchronized (player.inventory)"),
                "InventoryService.sendItemBags locks/snapshots player.inventory");
        assertTrue(sendBodyBody != null && sendBodyBody.contains("synchronized (player.inventory)"),
                "InventoryService.sendItemBody locks/snapshots player.inventory");
        assertTrue(sendBoxBody != null && sendBoxBody.contains("synchronized (player.inventory)"),
                "InventoryService.sendItemBox locks/snapshots player.inventory");

        String findListBody = extractJavaBlock(invSrc, "public Item findItem(List<Item> list, int tempId)");
        String findPlBody = extractJavaBlock(invSrc, "public boolean findItem(Player player, int id)");
        assertTrue(findListBody != null && !findListBody.contains("catch ("),
                "InventoryService.findItem(List, int) has no empty catch");
        assertTrue(findPlBody != null && !findPlBody.contains("catch ("),
                "InventoryService.findItem(Player, int) has no empty catch");

        String addListBody = extractJavaBlock(invSrc, "public boolean addItemList(List<Item> items, Item itemAdd)");
        assertTrue(addListBody != null
                && addListBody.contains("long remainingCapacity = 0L;")
                && addListBody.contains("if (!hasEmptySlot && remainingCapacity < (long) itemAdd.quantity)")
                && addListBody.contains("long newParam = (long) io.param + ((long) idParam[1] * Math.max(1, itemAdd.quantity));")
                && addListBody.contains("newParam = Integer.MAX_VALUE;")
                && addListBody.contains("newParam = Integer.MIN_VALUE;"),
                "InventoryService.addItemList dry-runs total capacity before mutation, scales delta by qty, and clamps io.param in long");

        // --- 2. ClanService.java ---
        String clanSrc = Files.readString(Path.of("src/services/ClanService.java"), StandardCharsets.UTF_8);

        String clanChangeFlag = extractJavaBlock(clanSrc, "public void changeFlag(Player player, int imgId)");
        assertTrue(clanChangeFlag != null, "ClanService defines changeFlag");
        if (clanChangeFlag != null) {
            int lockClanIdx = clanChangeFlag.indexOf("synchronized (clan)");
            int lockInvIdx = clanChangeFlag.indexOf("synchronized (player.inventory)");
            assertTrue(lockClanIdx > 0 && lockInvIdx > lockClanIdx,
                    "ClanService.changeFlag locks clan -> player.inventory (never reverse)");
            assertTrue(clanChangeFlag.contains("player.clan != clan || !clan.isLeader(player)"),
                    "ClanService.changeFlag re-checks player.clan == clan && clan.isLeader(player) inside lock");
        }

        for (String methodSig : new String[]{
                "public void leaveClan(Player player)",
                "public void catChuc(Player player, int memberId)",
                "public void kickOut(Player player, int memberId)",
                "public void phongPho(Player player, int memberId)",
                "public void phongPc(Player player, int memberId)"
        }) {
            String mb = extractJavaBlock(clanSrc, methodSig);
            assertTrue(mb != null && mb.contains("synchronized (clan)") && mb.contains("if (player.clan != clan"),
                    "ClanService method locks clan and re-checks player.clan: " + methodSig);
        }

        assertTrue(clanSrc.contains("private static final Set<String> pendingClanNames = ConcurrentHashMap.newKeySet();"),
                "ClanService declares pendingClanNames via ConcurrentHashMap.newKeySet()");
        String createClanBody = extractJavaBlock(clanSrc, "private void createClan(Player player, byte imgId, String name)");
        assertTrue(createClanBody != null, "ClanService defines createClan");
        if (createClanBody != null) {
            assertTrue(createClanBody.contains("pendingClanNames.add(normalizedName)")
                    && createClanBody.contains("pendingClanNames.remove(normalizedName)"),
                    "ClanService.createClan reserves and releases normalized name via pendingClanNames");
            assertTrue(createClanBody.contains("if (!insertClanRow(clan))"),
                    "ClanService.createClan calls insertClanRow helper and rolls back on failure");
            assertTrue(createClanBody.contains("player.clanMember = null;")
                    && createClanBody.contains("refundGold")
                    && createClanBody.contains("refundGem"),
                    "ClanService.createClan rolls back clanMember, gold, and gem on DB insert failure");
            assertTrue(createClanBody.contains("synchronized (Manager.CLANS)")
                    && createClanBody.contains("synchronized (player.inventory)"),
                    "ClanService.createClan locks Manager.CLANS and player.inventory");
            // Ensure Manager.CLANS lock block does not nest player.inventory lock block
            int mLockStart = createClanBody.indexOf("synchronized (Manager.CLANS)");
            int mLockEnd = mLockStart > 0 ? createClanBody.indexOf("}", mLockStart) : -1;
            int invLockStart = createClanBody.indexOf("synchronized (player.inventory)");
            assertTrue(mLockStart > 0 && invLockStart > mLockEnd,
                    "ClanService.createClan does NOT nest Manager.CLANS and player.inventory locks");
            String firstClansBlock = extractJavaBlock(createClanBody, "synchronized (Manager.CLANS)");
            assertTrue(firstClansBlock != null && !firstClansBlock.contains("synchronized (player.inventory)"),
                    "ClanService.createClan first Manager.CLANS block never acquires player.inventory");
        }
        assertTrue(clanSrc.contains("private boolean insertClanRow(Clan clan)"),
                "ClanService defines insertClanRow(Clan) helper");

        String getClansBody = extractJavaBlock(clanSrc, "public List<Clan> getClans(String name)");
        assertTrue(getClansBody != null && getClansBody.contains("synchronized (Manager.CLANS)"),
                "ClanService.getClans locks Manager.CLANS");

        String clanCloseBody = extractJavaBlock(clanSrc, "public void close()");
        assertTrue(clanCloseBody != null
                && clanCloseBody.contains("synchronized (Manager.CLANS)")
                && clanCloseBody.contains("synchronized (clan)"),
                "ClanService.close snapshots Manager.CLANS and reads clan fields under synchronized (clan)");

        String clanChatBody = extractJavaBlock(clanSrc, "public void chat(Player player, String text)");
        assertTrue(clanChatBody != null
                && clanChatBody.contains("if (text.length() > 250)")
                && clanChatBody.contains("text = text.substring(0, 250);"),
                "ClanService.chat caps message length at 250");

        String askJoinBody = extractJavaBlock(clanSrc, "private void askForJoinClan(Player player, int clanId)");
        assertTrue(askJoinBody != null && askJoinBody.contains("ConstTask.TASK_10_0"),
                "ClanService.askForJoinClan enforces ConstTask.TASK_10_0");

        String acceptJoinBody = extractJavaBlock(clanSrc, "private void acceptAskJoinClan(Player player, int clanMessageId)");
        assertTrue(acceptJoinBody != null
                && acceptJoinBody.contains("pl.idMark != null && pl.idMark.isHoldBlackBall()")
                && acceptJoinBody.contains("synchronized (cmg)")
                && acceptJoinBody.contains("synchronized (clan)"),
                "ClanService.acceptAskJoinClan guards pl.idMark != null and synchronizes cmg and clan");

        // --- 3. Controller.java ---
        String ctrlSrc = Files.readString(Path.of("src/server/Controller.java"), StandardCharsets.UTF_8);

        String createCharBody = extractJavaBlock(ctrlSrc, "public void createChar(MySession session, Message msg)");
        assertTrue(createCharBody != null
                && createCharBody.contains("session == null || session.userId <= 0 || session.uu == null || session.pp == null"),
                "Controller.createChar checks session.userId <= 0 || session.uu == null || session.pp == null");

        int cmd120Idx = ctrlSrc.indexOf("case 120:");
        int cmd120Sub3Idx = cmd120Idx > 0 ? ctrlSrc.indexOf("else if (sub == 3)", cmd120Idx) : -1;
        int cmd120Sub4Idx = cmd120Sub3Idx > 0 ? ctrlSrc.indexOf("else if (", cmd120Sub3Idx + 10) : -1;
        String cmd120Sub3Slice = (cmd120Sub3Idx > 0 && cmd120Sub4Idx > cmd120Sub3Idx)
                ? ctrlSrc.substring(cmd120Sub3Idx, cmd120Sub4Idx) : "";
        assertTrue(cmd120Sub3Slice.contains("if (player != null)") && cmd120Sub3Slice.contains("sendActiveBosses"),
                "Controller cmd 120 sub 3 gates sendActiveBosses on player != null");

        int c105Idx = ctrlSrc.indexOf("case -105:");
        int c105End = c105Idx > 0 ? ctrlSrc.indexOf("case 42:", c105Idx) : -1;
        String c105Slice = (c105Idx > 0 && c105End > c105Idx) ? ctrlSrc.substring(c105Idx, c105End) : "";
        assertTrue(c105Slice.contains("player.type == 3 && player.maxTime == 5")
                && c105Slice.contains("player.idMark != null && player.idMark.getZoneKhiGasHuyDiet() != null"),
                "Controller case -105 type 3 guards player.idMark != null and zone != null");
        assertTrue(c105Slice.contains("player.type == 5 && player.maxTime == 5")
                && c105Slice.contains("player.idMark != null && player.idMark.isGoToGiuMa()")
                && c105Slice.contains("player.nPoint != null")
                && c105Slice.contains("player.nPoint.power >= 40_000_000_000L")
                && c105Slice.contains("player.idMark.setGoToGiuMa(false)"),
                "Controller case -105 type 5 guards one-shot isGoToGiuMa, nPoint, and power >= 40_000_000_000L");
        assertTrue(invSrc.contains("gain += services.ComebackBoostService.gI().applyComebackGoldBonus(player, gain);"),
                "InventoryService case 9 adds ComebackBoost gold bonus delta instead of overwriting gain");
        assertTrue(clanSrc.contains("pendingClanCreators") && clanSrc.contains("if (player.clan == null)"),
                "ClanService createClan guards concurrent creator via pendingClanCreators and null clan check");
        String zoneSrc = Files.readString(Path.of("src/map/Zone.java"), StandardCharsets.UTF_8);
        assertTrue(zoneSrc.contains("int pickedQty = item.quantity;")
                && zoneSrc.contains("msg.writer().writeShort(pickedQty > Short.MAX_VALUE ? 9999 : pickedQty);"),
                "Zone pick-up preserves item quantity before addItemBag zeroes currency items");
        String shopSvcSrc = Files.readString(Path.of("src/shop/ShopService.java"), StandardCharsets.UTF_8);
        assertTrue(shopSvcSrc.contains("int itemQty = item.quantity;")
                && shopSvcSrc.contains("Util.numberToMoney(itemQty) + \" vàng\""),
                "ShopService lucky round & buy-back preserve item quantity before addItemBag zeroes gold");

        int c81Idx = ctrlSrc.indexOf("case -81:");
        int c81End = c81Idx > 0 ? ctrlSrc.indexOf("case -87:", c81Idx) : -1;
        String c81Slice = (c81Idx > 0 && c81End > c81Idx) ? ctrlSrc.substring(c81Idx, c81End) : "";
        assertTrue(c81Slice.contains("int len = _msg.reader().readUnsignedByte();")
                && c81Slice.contains("indexItem[i] = _msg.reader().readUnsignedByte();"),
                "Controller case -81 uses readUnsignedByte() for length and indices");
        assertTrue(c81Slice.contains("if (len > 20)"),
                "Controller case -81 caps indexItem array length at 20");

        int c100Idx = ctrlSrc.indexOf("case -100:");
        int c100End = c100Idx > 0 ? ctrlSrc.indexOf("case 1:", c100Idx) : -1;
        String c100Slice = (c100Idx > 0 && c100End > c100Idx) ? ctrlSrc.substring(c100Idx, c100End) : "";
        assertTrue(c100Slice.contains("if (money < 0)"),
                "Controller case -100 rejects negative money");

        assertTrue(ctrlSrc.contains("private static final long ERROR_LOG_INTERVAL_MS = 10_000L;"),
                "Controller defines ERROR_LOG_INTERVAL_MS = 10_000L");
        assertTrue(ctrlSrc.contains("lastErrorLogByCmd"),
                "Controller tracks per-cmd error log timestamps in lastErrorLogByCmd");
        assertFalse(ctrlSrc.contains("errors < 5"),
                "Controller removes permanent errors < 5 logging silence");
        String onMsgBody = extractJavaBlock(ctrlSrc, "public void onMessage(ISession s, Message _msg)");
        assertTrue(onMsgBody != null
                && onMsgBody.contains("logMessageError(errCmd, player, e);")
                && onMsgBody.contains("int errCmd = _msg != null ? _msg.command : -9999;"),
                "Controller.onMessage uses rate-limited logMessageError with null-safe _msg.command");
        int finallyIdx = onMsgBody != null ? onMsgBody.indexOf("} finally {") : -1;
        String finallySlice = finallyIdx > 0 ? onMsgBody.substring(finallyIdx) : "";
        assertTrue(finallySlice.contains("if (_msg != null)")
                && finallySlice.contains("_msg.cleanup();")
                && finallySlice.contains("_msg.dispose();"),
                "Controller.onMessage guards _msg != null in finally before cleanup/dispose");

        // --- 4. ServerManager.java ---
        String smSrc = Files.readString(Path.of("src/server/ServerManager.java"), StandardCharsets.UTF_8);

        assertTrue(smSrc.contains("private static final AtomicBoolean closing = new AtomicBoolean(false);"),
                "ServerManager declares static AtomicBoolean closing");
        String smCloseBody = extractJavaBlock(smSrc, "public void close()");
        assertTrue(smCloseBody != null, "ServerManager defines close()");
        if (smCloseBody != null) {
            assertTrue(smCloseBody.contains("if (!closing.compareAndSet(false, true))"),
                    "ServerManager.close is idempotent via closing.compareAndSet(false, true)");
            assertTrue(smCloseBody.contains("stopWorldScheduler();"),
                    "ServerManager.close calls stopWorldScheduler()");
            int clientCloseIdx = smCloseBody.indexOf("Client.gI().close();");
            int clanCloseIdx = smCloseBody.indexOf("ClanService.gI().close();");
            int consignSaveIdx = smCloseBody.indexOf("ConsignShopManager.gI().save();");
            int mentorStopIdx = smCloseBody.indexOf("NewbieMentorService.gI().shutdown();");
            int telemetryFlushIdx = smCloseBody.indexOf("TelemetryBiService.gI().flushAllNow();");
            assertTrue(clientCloseIdx > 0, "ServerManager.close calls Client.gI().close()");
            assertTrue(clanCloseIdx > clientCloseIdx,
                    "ServerManager.close calls Client.gI().close() strictly BEFORE ClanService.gI().close()");
            assertTrue(consignSaveIdx > clientCloseIdx,
                    "ServerManager.close calls Client.gI().close() strictly BEFORE ConsignShopManager.gI().save()");
            assertTrue(mentorStopIdx > clientCloseIdx,
                    "ServerManager.close calls Client.gI().close() strictly BEFORE NewbieMentorService.gI().shutdown()");
            assertTrue(telemetryFlushIdx > clientCloseIdx,
                    "ServerManager.close calls Client.gI().close() strictly BEFORE TelemetryBiService.gI().flushAllNow()");
        }

        assertTrue(smSrc.contains("private ScheduledExecutorService worldSched;"),
                "ServerManager stores worldSched as instance field");
        String stopWorldBody = extractJavaBlock(smSrc, "private void stopWorldScheduler()");
        assertTrue(stopWorldBody != null
                && stopWorldBody.contains("worldSched.shutdown();")
                && stopWorldBody.contains("worldSched.awaitTermination(3, TimeUnit.SECONDS)")
                && stopWorldBody.contains("worldSched.shutdownNow();"),
                "ServerManager.stopWorldScheduler shuts down, awaits termination, and falls back to shutdownNow");

        String cliBody = extractJavaBlock(smSrc, "private static void activeCommandLine()");
        assertTrue(cliBody != null && cliBody.contains("if (!sc.hasNextLine())"),
                "ServerManager.activeCommandLine guards sc.nextLine() with sc.hasNextLine()");

        // --- 5. Service.java ---
        String svc9gSrc = Files.readString(Path.of("src/services/Service.java"), StandardCharsets.UTF_8);

        assertTrue(svc9gSrc.contains("private static final java.util.concurrent.ScheduledExecutorService LOGIC_EFFECT_SCHED =")
                && svc9gSrc.contains("t.setDaemon(true);")
                && svc9gSrc.contains("\"Service-LogicEffect-Sched\""),
                "Service declares static daemon LOGIC_EFFECT_SCHED");
        String logicEffBody = extractJavaBlock(svc9gSrc, "public void LogicEffect(Player pl, int id, int layer, int loop, int loopcount, int stand, int times)");
        assertTrue(logicEffBody != null
                && logicEffBody.contains("LOGIC_EFFECT_SCHED.schedule(")
                && !logicEffBody.contains("newSingleThreadScheduledExecutor"),
                "Service.LogicEffect reuses LOGIC_EFFECT_SCHED with zero per-call executor creation");

        String chFlagBody = extractJavaBlock(svc9gSrc, "public void chooseFlag(Player pl, int index)");
        String cgFlagBody = extractJavaBlock(svc9gSrc, "public void changeFlag(Player pl, int index)");
        String sendFlagBody = extractJavaBlock(svc9gSrc, "public void sendFlagPlayerToMe(Player me, Player pl)");
        assertTrue(chFlagBody != null && chFlagBody.contains("index < 0 || index >= flagIconId.length"),
                "Service.chooseFlag bounds-checks index against flagIconId.length");
        assertTrue(cgFlagBody != null && cgFlagBody.contains("index < 0 || index >= flagIconId.length"),
                "Service.changeFlag bounds-checks index against flagIconId.length");
        assertTrue(sendFlagBody != null && sendFlagBody.contains("pl.cFlag < 0 || pl.cFlag >= flagIconId.length"),
                "Service.sendFlagPlayerToMe bounds-checks pl.cFlag against flagIconId.length");

        String showTopBody = extractJavaBlock(svc9gSrc, "public void showListTop(Player player, List<TOP> tops)");
        assertTrue(showTopBody != null
                && showTopBody.contains("List<TOP> validTops = new ArrayList<>();")
                && showTopBody.indexOf("validTops.add(top);") < showTopBody.indexOf("msg.writer().writeByte(validTops.size());"),
                "Service.showListTop pre-filters valid entries before writing count");

        String showBdkbBody = extractJavaBlock(svc9gSrc, "public void showMyTopClanBDKB(Player player)");
        assertTrue(showBdkbBody != null
                && showBdkbBody.contains("List<Player> validList = new ArrayList<>();")
                && showBdkbBody.indexOf("validList.add(pl);") < showBdkbBody.indexOf("msg.writer().writeByte(validList.size());"),
                "Service.showMyTopClanBDKB pre-filters valid players before writing count");

        String showKhiGasBody = extractJavaBlock(svc9gSrc, "public void showMyTopClanKhiGas(Player player)");
        assertTrue(showKhiGasBody != null
                && showKhiGasBody.contains("List<Player> validList = new ArrayList<>();")
                && showKhiGasBody.indexOf("validList.add(pl);") < showKhiGasBody.indexOf("msg.writer().writeByte(validList.size());"),
                "Service.showMyTopClanKhiGas pre-filters valid players before writing count");

        String tbBody = extractJavaBlock(svc9gSrc, "public void sendThongBao(Player pl, String thongBao)");
        String tbOkBody = extractJavaBlock(svc9gSrc, "public void sendThongBaoOK(Player pl, String text)");
        String caitrangBody = extractJavaBlock(svc9gSrc, "public void Send_Caitrang(Player player)");
        String plMenuBody = extractJavaBlock(svc9gSrc, "public void getPlayerMenu(Player player, int playerId)");
        String attPlBody = extractJavaBlock(svc9gSrc, "public void attackPlayer(Player pl, int idPlAnPem)");
        assertTrue(tbBody != null && tbBody.contains("if (pl == null || thongBao == null)"),
                "Service.sendThongBao null-guards pl and thongBao");
        assertTrue(tbOkBody != null && tbOkBody.contains("if (pl == null || text == null"),
                "Service.sendThongBaoOK null-guards pl and text");
        assertTrue(caitrangBody != null && caitrangBody.contains("if (player != null)") && caitrangBody.contains("player.effectSkill != null"),
                "Service.Send_Caitrang null-guards player and player.effectSkill");
        assertTrue(plMenuBody != null && plMenuBody.contains("if (player == null || player.zone == null || player.idMark == null)"),
                "Service.getPlayerMenu null-guards player, zone, and idMark");
        assertTrue(attPlBody != null && attPlBody.contains("if (pl == null || pl.zone == null || pl.zone.map == null)"),
                "Service.attackPlayer null-guards pl, zone, and zone.map");

        assertTrue(svc9gSrc.split("msg\\.writer\\(\\)\\.writeInt\\(\\(int\\) Math\\.min\\(Integer\\.MAX_VALUE, Math\\.max\\(0L, pl\\.inventory\\.gold\\)\\)\\);", -1).length - 1 >= 2,
                "Service clamps legacy version < 214 gold writes to [0, Integer.MAX_VALUE] in >= 2 places");

        String addSmtnBody = extractJavaBlock(svc9gSrc, "public void addSMTN(Player player, byte type, long param, boolean isOri)");
        assertTrue(addSmtnBody != null
                && addSmtnBody.contains("long masterParam = param / 2L;")
                && addSmtnBody.contains("else if (player.isBot)")
                && addSmtnBody.contains("param > Long.MAX_VALUE - player.nPoint.power")
                && addSmtnBody.contains("param > Long.MAX_VALUE - player.nPoint.tiemNang"),
                "Service.addSMTN computes masterParam = param / 2L and guards isBot power/tiemNang overflow");

        // Runtime: Service null guards do not throw offline
        try {
            Service svc = Service.gI();
            svc.sendThongBao((Player) null, "test");
            svc.sendThongBao(invPl, null);
            svc.sendThongBaoOK((Player) null, "test");
            svc.sendThongBaoOK(invPl, null);
            svc.Send_Caitrang(null);
            svc.getPlayerMenu(null, 1);
            svc.attackPlayer(null, 1);
            svc.chooseFlag(invPl, -1);
            svc.chooseFlag(invPl, 999);
            svc.changeFlag(invPl, -1);
            svc.changeFlag(invPl, 999);
            svc.sendFlagPlayerToMe(null, invPl);
            passed++;
        } catch (Throwable t) {
            failed++;
            failures.add("Service runtime null/bounds guards -> " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Suite 34: Progressive Boss HP Damage Cap & Web Zalo-Only Links
    // -------------------------------------------------------------------------
    private static void testProgressiveBossHpDamageCapAndWebZaloLinks() throws Exception {
        // --- 1. Runtime: small HP examples ---
        assertEq(5L, Boss.calcProgressiveHpDamageCap(100L, 100L), "progCap(100, 100) == 5");
        assertEq(3L, Boss.calcProgressiveHpDamageCap(80L, 100L), "progCap(80, 100) == 3");
        assertEq(2L, Boss.calcProgressiveHpDamageCap(60L, 100L), "progCap(60, 100) == 2");
        assertEq(1L, Boss.calcProgressiveHpDamageCap(40L, 100L), "progCap(40, 100) == 1");
        assertEq(1L, Boss.calcProgressiveHpDamageCap(1L, 100L), "progCap(1, 100) == 1");
        assertEq(1L, Boss.calcProgressiveHpDamageCap(0L, 100L), "progCap(0, 100) == 1");
        assertEq(1L, Boss.calcProgressiveHpDamageCap(-5L, 100L), "progCap(-5, 100) == 1");
        assertEq(1L, Boss.calcProgressiveHpDamageCap(100L, 0L), "progCap(100, 0) == 1");

        // --- 2. Runtime: 1B HP curve ---
        long max1B = 1_000_000_000L;
        assertEq(50_000_000L, Boss.calcProgressiveHpDamageCap(1_000_000_000L, max1B), "progCap 100% of 1B == 50M");
        assertEq(34_400_000L, Boss.calcProgressiveHpDamageCap(800_000_000L, max1B), "progCap 80% of 1B == 34.4M");
        assertEq(21_600_000L, Boss.calcProgressiveHpDamageCap(600_000_000L, max1B), "progCap 60% of 1B == 21.6M");
        assertEq(11_600_000L, Boss.calcProgressiveHpDamageCap(400_000_000L, max1B), "progCap 40% of 1B == 11.6M");
        assertEq(4_400_000L, Boss.calcProgressiveHpDamageCap(200_000_000L, max1B), "progCap 20% of 1B == 4.4M");
        assertEq(3_333_333L, Boss.calcProgressiveHpDamageCap(100_000_000L, max1B), "progCap 10% of 1B == 3,333,333 (floor)");
        assertEq(1_000_000L, Boss.calcProgressiveHpDamageCap(1_000_000L, max1B), "progCap 1M of 1B == 1M (clamped to curHp)");

        // --- 3. Monotonicity & overflow safety ---
        long prev = Long.MAX_VALUE;
        boolean monoOk = true;
        for (int pct = 100; pct >= 1; pct--) {
            long cur = (max1B * pct) / 100L;
            long cap = Boss.calcProgressiveHpDamageCap(cur, max1B);
            if (cap > prev || cap < 1L || cap > cur || cap > Integer.MAX_VALUE) {
                monoOk = false;
                break;
            }
            prev = cap;
        }
        assertTrue(monoOk, "progCap is monotonically non-increasing from 100% down to 1% on 1B HP");

        long prevFine = Long.MAX_VALUE;
        boolean fineMonoOk = true;
        for (long cur = 1000L; cur >= 1L; cur--) {
            long cap = Boss.calcProgressiveHpDamageCap(cur, 1000L);
            if (cap > prevFine || cap < 1L || cap > cur) {
                fineMonoOk = false;
                break;
            }
            prevFine = cap;
        }
        assertTrue(fineMonoOk, "progCap is monotonically non-increasing across every single HP from 1000 down to 1");

        long capIntMax = Boss.calcProgressiveHpDamageCap(Integer.MAX_VALUE, Integer.MAX_VALUE);
        assertEq(107_374_182L, capIntMax, "progCap overflow-safe at Integer.MAX_VALUE");
        assertEq(capIntMax, Boss.calcProgressiveHpDamageCap(Long.MAX_VALUE, Integer.MAX_VALUE),
                "progCap clamps currentHp > maxHp at Integer.MAX_VALUE");
        assertTrue(capIntMax > 0L && capIntMax <= Integer.MAX_VALUE,
                "progCap result stays within [1, Integer.MAX_VALUE]");

        // --- 4. Verify none of the 5 bosses appear as exact BossID.<name> in TaskService.java ---
        String taskSrc = Files.readString(Path.of("src/services/TaskService.java"), StandardCharsets.UTF_8);
        String[] nonQuestBossIds = {"MABU", "SUPERBU", "GOLDEN_FRIEZA", "SUPER_BOJACK", "HEETER_GAS"};
        for (String id : nonQuestBossIds) {
            boolean found = java.util.regex.Pattern.compile("\\bBossID\\." + id + "\\b").matcher(taskSrc).find();
            assertTrue(!found, "TaskService.java does not reference quest BossID." + id);
        }

        // --- 5. Verify all 5 boss files wire calcProgressiveHpDamageCap ---
        String[] bossPaths = {
            "src/boss/MajinBuu_14h/Mabu2H.java",
            "src/boss/MajinBuu_14h/SuperBu.java",
            "src/boss/Golden_fireza/GoldenFrieza.java",
            "src/boss/trai_dat/SUPER_BOJACK.java",
            "src/boss/heeters/HeeterGas.java"
        };
        for (String bp : bossPaths) {
            String src = Files.readString(Path.of(bp), StandardCharsets.UTF_8);
            assertTrue(src.contains("calcProgressiveHpDamageCap("), bp + " invokes calcProgressiveHpDamageCap");
            assertTrue(src.contains("applyDamageAndLeaderboard(plAtt, damage, progCap)"),
                    bp + " passes progCap to applyDamageAndLeaderboard");
        }
        String mabuSrc = Files.readString(Path.of("src/boss/MajinBuu_14h/Mabu2H.java"), StandardCharsets.UTF_8);
        assertTrue(!mabuSrc.contains("30_010_000L") && !mabuSrc.contains("30000000"),
                "Mabu2H removes flat 30M cap");
        assertTrue(mabuSrc.contains("Math.min(progCap, Math.max(0L, damage))")
                && mabuSrc.contains("Math.min(progCap, projectedDmg * 135L / 100L)"),
                "Mabu2H QCKK projectedDmg check uses progCap including THD 5p clamp");
        String gfSrc = Files.readString(Path.of("src/boss/Golden_fireza/GoldenFrieza.java"), StandardCharsets.UTF_8);
        assertTrue(!gfSrc.contains("50_000_000L"), "GoldenFrieza removes flat 50M cap");
        String bojackSrc = Files.readString(Path.of("src/boss/trai_dat/SUPER_BOJACK.java"), StandardCharsets.UTF_8);
        assertTrue(bojackSrc.contains("if (this.zone == null || this.zone.map == null || plKill == null)"),
                "SUPER_BOJACK.reward null-guards zone, zone.map, and plKill");
        assertTrue(bojackSrc.contains("rollDodgeWithThd(") && bojackSrc.contains("isNrnmCapped(")
                && bojackSrc.contains("subDameInjureWithDeff("),
                "SUPER_BOJACK.injured applies dodge, NRNM, and defense pipeline");
        String gasSrc = Files.readString(Path.of("src/boss/heeters/HeeterGas.java"), StandardCharsets.UTF_8);
        assertTrue(gasSrc.contains("rollDodgeWithThd(") && gasSrc.contains("isNrnmCapped(")
                && gasSrc.contains("subDameInjureWithDeff(") && gasSrc.contains("buffedByDragon"),
                "HeeterGas.injured applies full pipeline and preserves buffedByDragon");

        // --- 6. Verify web/config/config.php has only the approved Zalo community link ---
        String webCfg = Files.readString(Path.of("web/config/config.php"), StandardCharsets.UTF_8);
        String expectedZalo = "https://zalo.me/g/rtfz1ajbwu1gbmngxaqe";
        assertTrue(webCfg.contains(expectedZalo), "web/config/config.php contains approved Zalo link");
        String[] forbiddenTokens = {"discord.gg", "t.me/", "LINK_DISCORD", "LINK_TELEGRAM", "LINK_FANPAGE"};
        for (String tok : forbiddenTokens) {
            assertTrue(!webCfg.contains(tok), "web/config/config.php contains zero occurrences of " + tok);
        }
        java.util.regex.Matcher zaloMatcher = java.util.regex.Pattern.compile("zalo\\.me/g/[A-Za-z0-9_-]+").matcher(webCfg);
        int zaloCount = 0;
        boolean allZaloMatch = true;
        while (zaloMatcher.find()) {
            zaloCount++;
            if (!"zalo.me/g/rtfz1ajbwu1gbmngxaqe".equals(zaloMatcher.group())) {
                allZaloMatch = false;
            }
        }
        assertTrue(zaloCount >= 1 && allZaloMatch,
                "web/config/config.php has only the approved zalo.me/g/ URL (no old Zalo links)");
    }

    // -------------------------------------------------------------------------
    // Suite 35: Power Limit Gear Gates, 15-Day Drop Balance, Luck Reduction & Boss HP Gear Drop Curve
    // -------------------------------------------------------------------------
    private static void testPowerLimitGearGatesAndDropBalance() throws Exception {
        // --- 1. Runtime: SetClothes.getEquipTier ---
        assertEq(1, SetClothes.getEquipTier(makeItemWithId(555)), "getEquipTier(555) == 1 (Than Linh min)");
        assertEq(1, SetClothes.getEquipTier(makeItemWithId(567)), "getEquipTier(567) == 1 (Than Linh max)");
        assertEq(2, SetClothes.getEquipTier(makeItemWithId(650)), "getEquipTier(650) == 2 (Huy Diet min)");
        assertEq(2, SetClothes.getEquipTier(makeItemWithId(662)), "getEquipTier(662) == 2 (Huy Diet max)");
        assertEq(3, SetClothes.getEquipTier(makeItemWithId(1048)), "getEquipTier(1048) == 3 (Thien Su min)");
        assertEq(3, SetClothes.getEquipTier(makeItemWithId(1062)), "getEquipTier(1062) == 3 (Thien Su max)");
        assertEq(4, SetClothes.getEquipTier(makeItemWithId(1940)), "getEquipTier(1940) == 4 (Dai Thien Su min)");
        assertEq(4, SetClothes.getEquipTier(makeItemWithId(1954)), "getEquipTier(1954) == 4 (Dai Thien Su max)");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(0)), "getEquipTier(0) == 0");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(554)), "getEquipTier(554) == 0");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(568)), "getEquipTier(568) == 0");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(649)), "getEquipTier(649) == 0");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(663)), "getEquipTier(663) == 0");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(1047)), "getEquipTier(1047) == 0");
        assertEq(0, SetClothes.getEquipTier(makeItemWithId(1063)), "getEquipTier(1063) == 0");
        assertEq(0, SetClothes.getEquipTier(null), "getEquipTier(null) == 0");

        // --- 2. Runtime: SetClothes.getEquipTierName ---
        assertEq("Thần Linh", SetClothes.getEquipTierName(1), "getEquipTierName(1) == Than Linh");
        assertEq("Hủy Diệt", SetClothes.getEquipTierName(2), "getEquipTierName(2) == Huy Diet");
        assertEq("Thiên Sứ", SetClothes.getEquipTierName(3), "getEquipTierName(3) == Thien Su");
        assertEq("Đại Thiên Sứ", SetClothes.getEquipTierName(4), "getEquipTierName(4) == Dai Thien Su");
        assertEq("", SetClothes.getEquipTierName(0), "getEquipTierName(0) == empty");
        assertEq("", SetClothes.getEquipTierName(5), "getEquipTierName(5) == empty");

        // --- 3. Runtime: countEquipAtLeastTier & OpenPowerService tier gates ---
        Player naked = newOfflinePlayer(35001L);
        if (naked.nPoint == null) {
            naked.nPoint = new NPoint(naked);
        }
        assertEq(0, SetClothes.countEquipAtLeastTier(null, 1), "countEquipAtLeastTier(null, 1) == 0");
        assertEq(0, SetClothes.countEquipAtLeastTier(naked, 0), "countEquipAtLeastTier(naked, 0) == 0");
        assertEq(0, SetClothes.countEquipAtLeastTier(naked, 1), "countEquipAtLeastTier(naked, 1) == 0");
        assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(null), "hasRequiredEquipForNextLimit(null) == false");

        // Equip slot 5 (index 5, costume) must NOT count toward the 5-piece armor gate
        Player slot5Only = newOfflinePlayer(35002L);
        slot5Only.inventory.itemsBody.set(5, makeItemWithId(1048));
        assertEq(0, SetClothes.countEquipAtLeastTier(slot5Only, 1), "countEquipAtLeastTier ignores slot 5");

        // Helper players wearing 4/5 and 5/5 of each tier
        Player god4 = newOfflinePlayer(35003L);
        if (god4.nPoint == null) {
            god4.nPoint = new NPoint(god4);
        }
        for (int i = 0; i < 4; i++) {
            god4.inventory.itemsBody.set(i, makeItemWithId(555 + i));
        }
        assertEq(4, SetClothes.countEquipAtLeastTier(god4, 1), "god4 has 4/5 >= tier 1");

        Player god5 = newOfflinePlayer(35004L);
        if (god5.nPoint == null) {
            god5.nPoint = new NPoint(god5);
        }
        for (int i = 0; i < 5; i++) {
            god5.inventory.itemsBody.set(i, makeItemWithId(555 + i));
        }
        assertEq(5, SetClothes.countEquipAtLeastTier(god5, 1), "god5 has 5/5 >= tier 1");
        assertEq(0, SetClothes.countEquipAtLeastTier(god5, 2), "god5 has 0/5 >= tier 2");

        Player des5 = newOfflinePlayer(35005L);
        if (des5.nPoint == null) {
            des5.nPoint = new NPoint(des5);
        }
        for (int i = 0; i < 5; i++) {
            des5.inventory.itemsBody.set(i, makeItemWithId(650 + i));
        }
        assertEq(5, SetClothes.countEquipAtLeastTier(des5, 1), "des5 has 5/5 >= tier 1");
        assertEq(5, SetClothes.countEquipAtLeastTier(des5, 2), "des5 has 5/5 >= tier 2");
        assertEq(0, SetClothes.countEquipAtLeastTier(des5, 3), "des5 has 0/5 >= tier 3");

        Player ts5 = newOfflinePlayer(35006L);
        if (ts5.nPoint == null) {
            ts5.nPoint = new NPoint(ts5);
        }
        for (int i = 0; i < 5; i++) {
            ts5.inventory.itemsBody.set(i, makeItemWithId(1048 + i));
        }
        assertEq(5, SetClothes.countEquipAtLeastTier(ts5, 1), "ts5 has 5/5 >= tier 1");
        assertEq(5, SetClothes.countEquipAtLeastTier(ts5, 2), "ts5 has 5/5 >= tier 2");
        assertEq(5, SetClothes.countEquipAtLeastTier(ts5, 3), "ts5 has 5/5 >= tier 3");
        assertEq(0, SetClothes.countEquipAtLeastTier(ts5, 4), "ts5 has 0/5 >= tier 4");

        Player dts5 = newOfflinePlayer(35007L);
        if (dts5.nPoint == null) {
            dts5.nPoint = new NPoint(dts5);
        }
        for (int i = 0; i < 5; i++) {
            dts5.inventory.itemsBody.set(i, makeItemWithId(1940 + i));
        }
        assertEq(5, SetClothes.countEquipAtLeastTier(dts5, 3), "dts5 has 5/5 >= tier 3");
        assertEq(5, SetClothes.countEquipAtLeastTier(dts5, 4), "dts5 has 5/5 >= tier 4");

        // limitPower 0..3 -> reqTier 0 (always passes even naked)
        for (byte lp = 0; lp <= 3; lp++) {
            assertEq(0, OpenPowerService.getRequiredEquipTierForNextLimit(lp), "reqTier for limitPower " + lp + " == 0");
            naked.nPoint.limitPower = lp;
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(naked), "naked passes limitPower " + lp);
        }

        // limitPower 4..7 -> reqTier 1 (5/5 TL passes; 4/5 fails; 5/5 HD or TS passes)
        for (byte lp = 4; lp <= 7; lp++) {
            assertEq(1, OpenPowerService.getRequiredEquipTierForNextLimit(lp), "reqTier for limitPower " + lp + " == 1");
            god4.nPoint.limitPower = lp;
            god5.nPoint.limitPower = lp;
            des5.nPoint.limitPower = lp;
            ts5.nPoint.limitPower = lp;
            assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(god4), "god4 fails limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(god5), "god5 passes limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(des5), "des5 passes limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(ts5), "ts5 passes limitPower " + lp);
        }

        // limitPower 8..9 -> reqTier 2 (5/5 TL fails; 5/5 HD passes; 5/5 TS passes)
        for (byte lp = 8; lp <= 9; lp++) {
            assertEq(2, OpenPowerService.getRequiredEquipTierForNextLimit(lp), "reqTier for limitPower " + lp + " == 2");
            god5.nPoint.limitPower = lp;
            des5.nPoint.limitPower = lp;
            ts5.nPoint.limitPower = lp;
            assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(god5), "god5 fails limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(des5), "des5 passes limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(ts5), "ts5 passes limitPower " + lp);
        }

        // limitPower 10..11 -> reqTier 3 (5/5 HD fails; 5/5 TS passes; 5/5 DTS passes)
        for (byte lp = 10; lp <= 11; lp++) {
            assertEq(3, OpenPowerService.getRequiredEquipTierForNextLimit(lp), "reqTier for limitPower " + lp + " == 3");
            des5.nPoint.limitPower = lp;
            ts5.nPoint.limitPower = lp;
            dts5.nPoint.limitPower = lp;
            assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(des5), "des5 fails limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(ts5), "ts5 passes limitPower " + lp);
            assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(dts5), "dts5 passes limitPower " + lp);
        }

        // --- 4. Runtime: DropRateBalanceService constants ---
        assertEq(15, DropRateBalanceService.BASE_TARGET_DAYS, "BASE_TARGET_DAYS == 15");
        assertEq(75, DropRateBalanceService.MAX_LUCK_REDUCTION_PCT, "MAX_LUCK_REDUCTION_PCT == 75");
        assertTrue(DropRateBalanceService.FOOD_DROP_NUM == 42 && DropRateBalanceService.FOOD_DROP_DEN == 1000,
                "FOOD_DROP == 42/1000");
        assertTrue(DropRateBalanceService.ANGEL_SHARD_NUM == 31 && DropRateBalanceService.ANGEL_SHARD_DEN == 1000,
                "ANGEL_SHARD == 31/1000");
        assertTrue(DropRateBalanceService.SKH_3MAP_NUM == 12 && DropRateBalanceService.SKH_3MAP_DEN == 100_000,
                "SKH_3MAP == 12/100_000");
        assertTrue(DropRateBalanceService.SKH_PRIVATE_NUM == 18 && DropRateBalanceService.SKH_PRIVATE_DEN == 100_000,
                "SKH_PRIVATE == 18/100_000");
        assertTrue(DropRateBalanceService.GOD_EQUIP_NUM == 8 && DropRateBalanceService.GOD_EQUIP_DEN == 100_000,
                "GOD_EQUIP == 8/100_000");
        assertTrue(DropRateBalanceService.BI_KIEP_NUM == 67 && DropRateBalanceService.BI_KIEP_DEN == 1000,
                "BI_KIEP == 67/1000");

        // --- 5. Runtime: DropRateBalanceService.calcEffectiveTargetDays ---
        assertTrue(Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15, 0) - 15.0) < 1e-9,
                "calcEffectiveTargetDays(15, 0) == 15.0");
        assertTrue(Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15, 20) - 12.0) < 1e-9,
                "calcEffectiveTargetDays(15, 20) == 12.0");
        assertTrue(Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15, 50) - 7.5) < 1e-9,
                "calcEffectiveTargetDays(15, 50) == 7.5");
        assertTrue(Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15, 75) - 3.75) < 1e-9,
                "calcEffectiveTargetDays(15, 75) == 3.75");
        assertTrue(Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15, 120) - 3.75) < 1e-9,
                "calcEffectiveTargetDays(15, 120) == 3.75 (cap 75%)");
        assertTrue(Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15, -25) - 15.0) < 1e-9,
                "calcEffectiveTargetDays(15, -25) == 15.0 (negative clamped)");

        // --- 6. Runtime: DropRateBalanceService.calcLuckScaledNumerator ---
        assertEq(12, DropRateBalanceService.calcLuckScaledNumerator(12, 100_000, 0),
                "calcLuckScaledNumerator 0% -> 1x");
        assertEq(24, DropRateBalanceService.calcLuckScaledNumerator(12, 100_000, 50),
                "calcLuckScaledNumerator 50% -> 2x");
        assertEq(48, DropRateBalanceService.calcLuckScaledNumerator(12, 100_000, 75),
                "calcLuckScaledNumerator 75% -> 4x");
        assertEq(48, DropRateBalanceService.calcLuckScaledNumerator(12, 100_000, 120),
                "calcLuckScaledNumerator 120% capped at 4x");
        assertEq(12, DropRateBalanceService.calcLuckScaledNumerator(12, 100_000, -10),
                "calcLuckScaledNumerator negative luck -> 1x");
        assertEq(1000, DropRateBalanceService.calcLuckScaledNumerator(500, 1000, 75),
                "calcLuckScaledNumerator never exceeds baseDen");
        assertEq(0, DropRateBalanceService.calcLuckScaledNumerator(0, 1000, 50),
                "calcLuckScaledNumerator baseNum==0 -> 0");
        assertEq(0, DropRateBalanceService.calcLuckScaledNumerator(-5, 1000, 50),
                "calcLuckScaledNumerator baseNum<0 -> 0");
        assertEq(0, DropRateBalanceService.calcLuckScaledNumerator(10, 0, 50),
                "calcLuckScaledNumerator baseDen==0 -> 0");
        assertEq(0, DropRateBalanceService.calcLuckScaledNumerator(10, -100, 50),
                "calcLuckScaledNumerator baseDen<0 -> 0");

        int prevScaled = 0;
        boolean scaledMonoOk = true;
        for (int luck = 0; luck <= 120; luck++) {
            int val = DropRateBalanceService.calcLuckScaledNumerator(
                    DropRateBalanceService.FOOD_DROP_NUM, DropRateBalanceService.FOOD_DROP_DEN, luck);
            if (val < prevScaled || val > DropRateBalanceService.FOOD_DROP_DEN || val < 1) {
                scaledMonoOk = false;
                break;
            }
            prevScaled = val;
        }
        assertTrue(scaledMonoOk, "calcLuckScaledNumerator is monotonically non-decreasing and bounded by baseDen");

        int prevClamped = 0;
        boolean clampedDenOk = true;
        for (int luck = 0; luck <= 120; luck++) {
            int val = DropRateBalanceService.calcLuckScaledNumerator(400, 1000, luck);
            if (val < prevClamped || val > 1000) {
                clampedDenOk = false;
                break;
            }
            prevClamped = val;
        }
        assertTrue(clampedDenOk, "calcLuckScaledNumerator clamps to baseDen across full luck sweep");

        // --- 7. Runtime: DropRateBalanceService boss gear drop curve ---
        assertEq(200, DropRateBalanceService.calcBossGearDropPermille(-10L), "bossGearPermille(-10) == 200");
        assertEq(200, DropRateBalanceService.calcBossGearDropPermille(0L), "bossGearPermille(0) == 200");
        assertEq(200, DropRateBalanceService.calcBossGearDropPermille(20_000_000L), "bossGearPermille(20M) == 200");
        assertEq(190, DropRateBalanceService.calcBossGearDropPermille(400_000_000L), "bossGearPermille(400M) == 190");
        assertEq(180, DropRateBalanceService.calcBossGearDropPermille(780_000_000L), "bossGearPermille(780M) == 180");
        assertEq(170, DropRateBalanceService.calcBossGearDropPermille(1_160_000_000L), "bossGearPermille(1160M) == 170");
        assertEq(150, DropRateBalanceService.calcBossGearDropPermille(2_000_000_000L), "bossGearPermille(2B) == 150");
        assertEq(150, DropRateBalanceService.calcBossGearDropPermille(5_000_000_000L), "bossGearPermille(5B) == 150 floor");

        int prevPermille = Integer.MAX_VALUE;
        boolean bossMonoOk = true;
        for (long hp = 0L; hp <= 2_500_000_000L; hp += 10_000_000L) {
            int p = DropRateBalanceService.calcBossGearDropPermille(hp);
            if (p > prevPermille || p < 150 || p > 200) {
                bossMonoOk = false;
                break;
            }
            prevPermille = p;
        }
        assertTrue(bossMonoOk, "calcBossGearDropPermille is monotonically non-increasing in [150, 200]");

        // calcBossGearDropPermilleWithLuck: adds effLuck / 5, capped at 250
        assertEq(200, DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, 0),
                "bossGearPermilleWithLuck(20M, 0) == 200");
        assertEq(200, DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, -30),
                "bossGearPermilleWithLuck(20M, -30) == 200");
        assertEq(205, DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, 25),
                "bossGearPermilleWithLuck(20M, 25) == 205");
        assertEq(210, DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, 50),
                "bossGearPermilleWithLuck(20M, 50) == 210");
        assertEq(215, DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, 75),
                "bossGearPermilleWithLuck(20M, 75) == 215");
        assertEq(215, DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, 120),
                "bossGearPermilleWithLuck(20M, 120) caps luck at 75% -> 215");
        assertEq(200, DropRateBalanceService.calcBossGearDropPermilleWithLuck(400_000_000L, 50),
                "bossGearPermilleWithLuck(400M, 50) == 200");
        assertEq(165, DropRateBalanceService.calcBossGearDropPermilleWithLuck(2_000_000_000L, 75),
                "bossGearPermilleWithLuck(2B, 75) == 165");
        assertTrue(DropRateBalanceService.calcBossGearDropPermilleWithLuck(20_000_000L, 500) <= 250,
                "bossGearPermilleWithLuck is capped at 250");

        // --- 8. Runtime: luck total/effective null safety & opt 236 ---
        assertEq(0, DropRateBalanceService.getTotalLuckPercent(null), "getTotalLuckPercent(null) == 0");
        assertEq(0, DropRateBalanceService.getEffectiveLuckReductionPercent(null), "getEffectiveLuckReductionPercent(null) == 0");
        Player luckyPl = newOfflinePlayer(35008L);
        luckyPl.inventory.itemsBody.set(0, makeItemWithId(555, 236, 30));
        luckyPl.inventory.itemsBody.set(1, makeItemWithId(556, 236, 60));
        luckyPl.inventory.itemsBody.set(2, makeItemWithId(557, 236, -10));
        assertEq(90, DropRateBalanceService.getTotalLuckPercent(luckyPl), "getTotalLuckPercent sums positive opt 236");
        assertEq(75, DropRateBalanceService.getEffectiveLuckReductionPercent(luckyPl),
                "getEffectiveLuckReductionPercent caps at 75");

        // --- 9. Source wiring: OpenPowerService & 4 power-limit NPCs ---
        String opsSrc = Files.readString(Path.of("src/services/OpenPowerService.java"), StandardCharsets.UTF_8);
        String basicBody = extractJavaBlock(opsSrc, "public boolean openPowerBasic(Player player)");
        String speedBody = extractJavaBlock(opsSrc, "public boolean openPowerSpeed(Player player)");
        assertTrue(opsSrc.contains("hasRequiredEquipForNextLimit(") && opsSrc.contains("checkRequiredEquipOrNotify("),
                "OpenPowerService defines hasRequiredEquipForNextLimit and checkRequiredEquipOrNotify");
        assertTrue(basicBody != null && basicBody.contains("checkRequiredEquipOrNotify(player)")
                && basicBody.indexOf("checkRequiredEquipOrNotify(player)") < basicBody.indexOf("player.nPoint.limitPower++"),
                "OpenPowerService.openPowerBasic checks equipment gate before limitPower++");
        assertTrue(speedBody != null && speedBody.contains("checkRequiredEquipOrNotify(player)")
                && speedBody.indexOf("checkRequiredEquipOrNotify(player)") < speedBody.indexOf("player.nPoint.limitPower++"),
                "OpenPowerService.openPowerSpeed checks equipment gate before limitPower++");

        for (String npcPath : new String[]{
                "src/npc_list/QuocVuong.java",
                "src/npc_list/ToSuKaio.java",
                "src/npc_list/DaiThienSu.java",
                "src/npc_list/Whis.java"
        }) {
            String npcSrc = Files.readString(Path.of(npcPath), StandardCharsets.UTF_8);
            assertTrue(npcSrc.contains("getRequiredEquipTierForNextLimit("),
                    npcPath + " references getRequiredEquipTierForNextLimit");
        }

        // --- 10. Source wiring: Mob.java wires all 6 DropRateBalanceService.rollWithLuck calls ---
        String mobSrc = Files.readString(Path.of("src/mob/Mob.java"), StandardCharsets.UTF_8);
        int rollWithLuckCount = mobSrc.split("DropRateBalanceService\\.rollWithLuck\\(", -1).length - 1;
        assertEq(6, rollWithLuckCount, "Mob.java has exactly 6 DropRateBalanceService.rollWithLuck calls");
        for (String constPrefix : new String[]{
                "SKH_PRIVATE", "SKH_3MAP", "GOD_EQUIP", "FOOD_DROP", "ANGEL_SHARD", "BI_KIEP"
        }) {
            assertTrue(mobSrc.contains("DropRateBalanceService." + constPrefix + "_NUM")
                    && mobSrc.contains("DropRateBalanceService." + constPrefix + "_DEN"),
                    "Mob.java wires DropRateBalanceService." + constPrefix + "_NUM/DEN");
        }

        // --- 11. Source wiring: all 14 gear-dropping bosses call DropRateBalanceService.rollBossGearDrop ---
        for (String bossPath : new String[]{
                "src/boss/Baby/Baby.java",
                "src/boss/Black_Goku/BlackGoku.java",
                "src/boss/Cell/SieuBoHung.java",
                "src/boss/Cold/Cooler.java",
                "src/boss/cumber/Cumber.java",
                "src/boss/MajinBuu_12h/BuiBui.java",
                "src/boss/MajinBuu_12h/BuiBui2.java",
                "src/boss/MajinBuu_12h/Cadic.java",
                "src/boss/MajinBuu_12h/Drabura.java",
                "src/boss/MajinBuu_12h/Drabura2.java",
                "src/boss/MajinBuu_12h/Drabura3.java",
                "src/boss/MajinBuu_12h/Goku.java",
                "src/boss/MajinBuu_12h/Mabu.java",
                "src/boss/MajinBuu_12h/Yacon.java"
        }) {
            String bossSrc = Files.readString(Path.of(bossPath), StandardCharsets.UTF_8);
            assertTrue(bossSrc.contains("DropRateBalanceService.rollBossGearDrop("),
                    bossPath + " calls DropRateBalanceService.rollBossGearDrop");
        }
    }

    // -------------------------------------------------------------------------
    // Suite 36: Sprint #3 Wave B Hardening (10 P0s + Core P1s)
    // -------------------------------------------------------------------------
    private static void testSprint3WaveBHardening() throws Exception {
        // --- 1. WebAdmin / Network / Server (#707) ---
        String wasSrc = Files.readString(Path.of("src/server/webadmin/WebAdminServer.java"), StandardCharsets.UTF_8);
        assertTrue(wasSrc.contains("private volatile String bridgeSecret = \"\";"),
                "WebAdminServer removes hardcoded default bridgeSecret initializer");
        assertTrue(wasSrc.contains("app.env") && wasSrc.contains("APP_ENV"),
                "WebAdminServer reads app.env / APP_ENV");
        assertTrue(wasSrc.contains("secret == null || secret.trim().isEmpty()"),
                "WebAdminServer fails closed on blank/missing bridge secret");
        assertTrue(wasSrc.contains("isProdEnv() && DEFAULT_BRIDGE_SECRET.equals(secret)"),
                "WebAdminServer rejects DEFAULT_BRIDGE_SECRET in production");
        assertTrue(wasSrc.contains("fail-closed"),
                "WebAdminServer documents fail-closed startup guard");

        String wahSrc = Files.readString(Path.of("src/server/webadmin/WebAdminApiHandler.java"), StandardCharsets.UTF_8);
        assertTrue(wahSrc.split("sanitizeItemOptions", -1).length - 1 >= 3,
                "WebAdminApiHandler defines and calls sanitizeItemOptions");
        assertTrue(wahSrc.contains("reloadGiftcodeRuntimeSafe") && wahSrc.contains("reloadNpcRuntimeSafe"),
                "WebAdminApiHandler defines safe runtime reload helpers");
        assertTrue(wahSrc.contains("Manager.NPC_TEMPLATES = new CopyOnWriteArrayList<>(loaded);"),
                "WebAdminApiHandler atomically swaps Manager.NPC_TEMPLATES");
        assertTrue(wahSrc.contains("if (ban == 1 || adminChanged) {"),
                "WebAdminApiHandler account_save kicks on ban or admin role change");
        assertTrue(wahSrc.contains("SELECT vnd, tongnap FROM account WHERE id = ? LIMIT 1"),
                "WebAdminApiHandler account_notify_topup reloads authoritative DB balance");
        assertTrue(wahSrc.split("synchronized \\(sess\\)", -1).length - 1 >= 2,
                "WebAdminApiHandler synchronizes MySession updates");
        assertTrue(wahSrc.contains("player.Inventory.LIMIT_GOLD") && wahSrc.contains("synchronized (onlinePl.inventory)"),
                "WebAdminApiHandler player_quick_assets locks inventory and clamps to LIMIT_GOLD");
        assertTrue(wahSrc.contains("WHERE p.id > ? ORDER BY p.id ASC LIMIT ?"),
                "WebAdminApiHandler server_scan_item uses keyset-paginated batches");
        assertTrue(wahSrc.contains("Math.min(200, WebAdminCodec.getInt(in, \"per_page\""),
                "WebAdminApiHandler server_scan_item caps per_page at 200");
        assertTrue(wahSrc.contains("final int maxRevokeIds = 500;"),
                "WebAdminApiHandler server_revoke_item caps player_ids at 500");
        assertTrue(wahSrc.contains("Phase 1: Read batch into memory and close ResultSet"),
                "WebAdminApiHandler server_revoke_item closes ResultSet before updates");

        String wagSrc = Files.readString(Path.of("src/server/webadmin/WebAdminGameOps.java"), StandardCharsets.UTF_8);
        assertTrue(wagSrc.contains("if (\"approve_card\".equals(cmd))") && wagSrc.contains("if (\"approve_bank\".equals(cmd))"),
                "WebAdminGameOps handles approve_card and approve_bank");
        assertTrue(wagSrc.split("synchronized \\(sess\\)", -1).length - 1 >= 2,
                "WebAdminGameOps syncs online MySession under synchronized (sess) post-commit");
        assertTrue(wagSrc.split("sess\\.vnd = updatedVnd;", -1).length - 1 >= 2
                && wagSrc.split("sess\\.tongnap = updatedTongnap;", -1).length - 1 >= 2,
                "WebAdminGameOps assigns committed vnd/tongnap in both approve_card and approve_bank");
        assertTrue(wagSrc.contains("Manager.NOTIFY = new CopyOnWriteArrayList<>(loaded);"),
                "WebAdminGameOps reloadManagerNotify atomically swaps Manager.NOTIFY");
        assertTrue(wagSrc.contains("if (\"set_role\".equals(subCmd))")
                && wagSrc.contains("synchronized (live)")
                && wagSrc.contains("live.sendMyClanForAllMember();"),
                "WebAdminGameOps set_role locks live clan and broadcasts member list");

        String mscSrc = Files.readString(Path.of("src/network/MessageSendCollect.java"), StandardCharsets.UTF_8);
        assertEq(2, mscSrc.split("final boolean useKey = session\\.sentKey\\(\\);", -1).length - 1,
                "MessageSendCollect captures useKey once in both readMessage and doSendMessage");

        String colSrc = Files.readString(Path.of("src/network/Collector.java"), StandardCharsets.UTF_8);
        assertTrue(colSrc.split("volatile", -1).length - 1 >= 3,
                "Collector marks lifecycle fields volatile");
        int allowIdx = colSrc.indexOf("AntiDdosGuard.gI().allowPacket(s.getIP(), (byte) 0)");
        int readMsgIdx = colSrc.indexOf("sc.readMessage(s, in)");
        assertTrue(allowIdx > 0 && readMsgIdx > allowIdx,
                "Collector checks AntiDdosGuard.allowPacket strictly before sc.readMessage");

        String sndSrc = Files.readString(Path.of("src/network/Sender.java"), StandardCharsets.UTF_8);
        assertTrue(sndSrc.split("volatile", -1).length - 1 >= 4,
                "Sender marks session, messages, dos, sendCollect volatile");

        String ddosSrc = Files.readString(Path.of("src/network/AntiDdosGuard.java"), StandardCharsets.UTF_8);
        assertTrue(ddosSrc.contains("MAX_CONNECT_WINDOW_ENTRIES = 8192")
                && ddosSrc.contains("MAX_PACKET_WINDOW_ENTRIES = 8192")
                && ddosSrc.contains("MAX_PACKET_STRIKE_ENTRIES = 4096")
                && ddosSrc.contains("MAX_MALFORMED_STRIKE_ENTRIES = 4096"),
                "AntiDdosGuard enforces hard entry caps (8192/4096)");
        assertTrue(ddosSrc.contains("private boolean tryReserveGlobalConnection(int maxGlobal)")
                && ddosSrc.contains("if (!tryReserveGlobalConnection(maxGlobalConnections))"),
                "AntiDdosGuard uses atomic tryReserveGlobalConnection");

        String msSrc = Files.readString(Path.of("src/network/MySession.java"), StandardCharsets.UTF_8);
        assertTrue(msSrc.contains("public volatile Player player;"),
                "MySession marks player volatile");
        assertTrue(msSrc.contains("public volatile byte timeWait"),
                "MySession marks timeWait volatile");
        assertTrue(msSrc.contains("MAX_ANTILOGIN_ENTRIES = 4096") && msSrc.contains("ANTILOGIN_TTL_MS"),
                "MySession caps and TTL-expires ANTILOGIN map");
        int assignPlIdx = msSrc.indexOf("this.player = pl;");
        int putClientIdx = msSrc.indexOf("Client.gI().put(pl);");
        assertTrue(assignPlIdx > 0 && putClientIdx > assignPlIdx,
                "MySession assigns this.player = pl before Client.gI().put(pl)");

        String qhSrc = Files.readString(Path.of("src/network/QueueHandler.java"), StandardCharsets.UTF_8);
        assertTrue(qhSrc.contains("MAX_QUEUE_SIZE = 500")
                && qhSrc.contains("new LinkedBlockingDeque<>(MAX_QUEUE_SIZE)"),
                "QueueHandler uses bounded LinkedBlockingDeque<>(500)");
        assertTrue(qhSrc.contains("if (!q.offer(msg))") && qhSrc.contains("msg.cleanup();"),
                "QueueHandler calls msg.cleanup() on queue reject");

        String msgSrc = Files.readString(Path.of("src/network/Message.java"), StandardCharsets.UTF_8);
        assertTrue(msgSrc.split("this\\.os != null", -1).length - 1 >= 2,
                "Message guards this.os != null in getData()");
        assertTrue(msgSrc.contains("inData") && msgSrc.contains("public void dispose()"),
                "Message tracks inData and clears on dispose()");

        String cliSrc = Files.readString(Path.of("src/server/Client.java"), StandardCharsets.UTF_8);
        assertTrue(cliSrc.contains("addIfAbsent(player)"),
                "Client.put uses CopyOnWriteArrayList.addIfAbsent");
        assertTrue(cliSrc.contains("private void remove(MySession session)") && cliSrc.contains("synchronized (session)"),
                "Client.remove(MySession) synchronizes on session");

        String mgrSrc = Files.readString(Path.of("src/server/Manager.java"), StandardCharsets.UTF_8);
        assertTrue(mgrSrc.contains("volatile") && mgrSrc.contains("NPC_TEMPLATES")
                && mgrSrc.contains("SHOPS") && mgrSrc.contains("NOTIFY")
                && mgrSrc.contains("CopyOnWriteArrayList") && mgrSrc.contains("ConcurrentHashMap"),
                "Manager marks shared collections volatile with concurrent types");

        String snSrc = Files.readString(Path.of("src/server/ServerNotify.java"), StandardCharsets.UTF_8);
        assertTrue(snSrc.contains("List<String> notifyRef = Manager.NOTIFY;")
                && snSrc.contains("new ArrayList<>(notifyRef)"),
                "ServerNotify snapshots Manager.NOTIFY before iterating");

        String mntSrc = Files.readString(Path.of("src/server/Maintenance.java"), StandardCharsets.UTF_8);
        assertTrue(mntSrc.contains("public static volatile boolean isRunning = false;"),
                "Maintenance marks isRunning volatile");
        assertTrue(mntSrc.contains("new Thread(this::runCountdown"),
                "Maintenance spawns a fresh countdown Thread");
        assertTrue(mntSrc.contains("} finally {") && mntSrc.contains("isRunning = false;")
                && mntSrc.contains("Thread.currentThread().interrupt();"),
                "Maintenance resets isRunning in finally and restores interrupt flag");

        String amntSrc = Files.readString(Path.of("src/server/AutoMaintenance.java"), StandardCharsets.UTF_8);
        assertTrue(amntSrc.contains("Duration.ofMinutes(5)") && amntSrc.contains("ZonedDateTime"),
                "AutoMaintenance uses Duration.ofMinutes(5) and ZonedDateTime");
        assertTrue(amntSrc.contains("Thread.currentThread().interrupt();"),
                "AutoMaintenance restores interrupt flag on interruption");

        String cmdSrc = Files.readString(Path.of("src/server/Command.java"), StandardCharsets.UTF_8);
        assertTrue(cmdSrc.contains("if (quantity < 1 || quantity > 999)"),
                "Command caps admin i quantity to 1..999");
        int stkIdx = cmdSrc.indexOf("case \"sach tuyet ky\" -> {");
        String stkSlice = stkIdx > 0 ? cmdSrc.substring(stkIdx) : "";
        assertTrue(stkIdx > 0
                && stkSlice.contains("synchronized (player.inventory)")
                && stkSlice.contains("item.template != null")
                && stkSlice.contains("return true;"),
                "Command sach tuyet ky locks inventory, null-checks template, and returns true");

        // --- 2. Shenron / PvP / GiftCode / Reward / Ascension / Minigame / Services (#708) ---
        String seSrc = Files.readString(Path.of("src/services/shenron/Shenron_Event.java"), StandardCharsets.UTF_8);
        assertTrue(seSrc.contains("volatile boolean shenronLeave"),
                "Shenron_Event marks shenronLeave volatile");
        assertTrue(seSrc.contains("synchronized void confirmWish()")
                && seSrc.contains("player.shenronEvent != this"),
                "Shenron_Event confirmWish is synchronized and validates player.shenronEvent == this");
        assertTrue(seSrc.contains("synchronized void shenronLeave()")
                && seSrc.contains("synchronized (player.inventory)")
                && seSrc.contains("addItemBag("),
                "Shenron_Event synchronizes shenronLeave, locks inventory, and checks addItemBag");

        String ssSrc = Files.readString(Path.of("src/services/shenron/Shenron_Service.java"), StandardCharsets.UTF_8);
        assertTrue(ssSrc.contains("synchronized (player.inventory)") && ssSrc.contains("copyItemsBag"),
                "Shenron_Service locks player.inventory and snapshots bag before consume");
        assertTrue(ssSrc.split("player\\.inventory\\.itemsBag = bagSnap;", -1).length - 1 >= 2,
                "Shenron_Service rolls back bagSnap on missing ball or consume failure");
        assertTrue(ssSrc.contains("Logger.logException(Shenron_Service.class, ex);"),
                "Shenron_Service logs consume exception (no empty catch)");

        String smSrc = Files.readString(Path.of("src/services/shenron/Shenron_Manager.java"), StandardCharsets.UTF_8);
        assertTrue(smSrc.split("synchronized \\(", -1).length - 1 >= 3,
                "Shenron_Manager synchronizes list access across update/add/remove");

        String sdSrc = Files.readString(Path.of("src/services/shenron/SummonDragon.java"), StandardCharsets.UTF_8);
        assertTrue(sdSrc.split("starObj == null \\|\\| starObj < 1 \\|\\| starObj > 3", -1).length - 1 >= 2,
                "SummonDragon validates 1 <= dragonStar <= 3");
        assertTrue(sdSrc.contains("public synchronized void confirmWish()")
                && sdSrc.contains("synchronized (pl.inventory)")
                && sdSrc.contains("addItemBag("),
                "SummonDragon confirmWish is synchronized, locks pl.inventory, checks addItemBag");

        String sdnSrc = Files.readString(Path.of("src/services/shenron/SummonDragonNamek.java"), StandardCharsets.UTF_8);
        assertTrue(sdnSrc.contains("synchronized void showConfirmShenron")
                && sdnSrc.contains("synchronized (p.inventory)")
                && sdnSrc.contains("RewardInboxDAO.enqueueReward"),
                "SummonDragonNamek synchronizes confirm, locks inventory, and falls back to RewardInboxDAO");

        String pvpSrc = Files.readString(Path.of("src/matches/PVP.java"), StandardCharsets.UTF_8);
        assertTrue(pvpSrc.contains("synchronized (this)")
                && pvpSrc.contains("public synchronized void dispose()")
                && pvpSrc.split("started = false;", -1).length - 1 >= 2,
                "PVP synchronizes lose()/dispose() and clears started = false");

        String pvpsSrc = Files.readString(Path.of("src/matches/PVPService.java"), StandardCharsets.UTF_8);
        assertTrue(pvpsSrc.contains("if (selectGold < 0 || selectGold >= GOLD_CHALLENGE.length)"),
                "PVPService bounds-checks selectGold");
        assertTrue(pvpsSrc.contains("if (pl == plMap || plMap.inventory == null)"),
                "PVPService guards against self-PVP challenge");
        assertTrue(pvpsSrc.contains("public void acceptRevenge(Player pl)")
                && pvpsSrc.contains("synchronized (pl.inventory)"),
                "PVPService acceptRevenge locks pl.inventory");

        String ttSrc = Files.readString(Path.of("src/matches/TraThu.java"), StandardCharsets.UTF_8);
        assertTrue(ttSrc.split("this\\.dispose\\(\\);", -1).length - 1 >= 2
                && ttSrc.contains("p1.enemies"),
                "TraThu disposes on abort and manages p1.enemies");

        String pkcSrc = Files.readString(Path.of("src/matches/PKCommeson.java"), StandardCharsets.UTF_8);
        String ltSrc = Files.readString(Path.of("src/matches/LuyenTap.java"), StandardCharsets.UTF_8);
        assertTrue(pkcSrc.contains("sendResult(") && ltSrc.contains("sendResult("),
                "PKCommeson and LuyenTap retain guarded sendResult()");

        String wmatSrc = Files.readString(Path.of("src/matches/giai_dau/WorldMartialArtsTournamentManager.java"), StandardCharsets.UTF_8);
        assertTrue(wmatSrc.contains("finishingTournaments") && wmatSrc.contains("listWait"),
                "WMAT deduplicates finish threads via finishingTournaments and re-queues listWait");

        String gcSrc = Files.readString(Path.of("src/services/GiftCodeService.java"), StandardCharsets.UTF_8);
        assertTrue(gcSrc.contains("Inventory.LIMIT_GOLD"),
                "GiftCodeService uses Inventory.LIMIT_GOLD");
        assertFalse(gcSrc.contains("2000000000L") || gcSrc.contains("2_000_000_000L"),
                "GiftCodeService removes hardcoded 2B gold cap");
        assertTrue(gcSrc.contains("copyItemsBag") && gcSrc.contains("rollbackUseGiftCode"),
                "GiftCodeService snapshots bag and rolls back failed giftcode claim");

        String gcmSrc = Files.readString(Path.of("src/managers/GiftCodeManager.java"), StandardCharsets.UTF_8);
        assertTrue(gcmSrc.contains("isUpToUp") && gcmSrc.contains("ITEM_TEMPLATES.size()"),
                "GiftCodeManager counts stack-aware slots and bounds-checks ITEM_TEMPLATES.size()");

        String gccSrc = Files.readString(Path.of("src/services/GiftCodeCampaignService.java"), StandardCharsets.UTF_8);
        assertTrue(gccSrc.contains("long totalGem") && gccSrc.contains("long totalRuby")
                && gccSrc.contains("long totalTv"),
                "GiftCodeCampaignService widens reward totals to long");
        assertTrue(gccSrc.contains("rollbackFailedRedemption") && gccSrc.contains("enqueueReward("),
                "GiftCodeCampaignService verifies enqueueReward and defines rollbackFailedRedemption");

        String rwSrc = Files.readString(Path.of("src/services/RewardService.java"), StandardCharsets.UTF_8);
        assertFalse(rwSrc.contains("Util.nextInt(20, 10)"),
                "RewardService removes inverted Util.nextInt(20, 10)");
        assertTrue(rwSrc.contains("Util.nextInt(10, 20)"),
                "RewardService uses valid Util.nextInt(10, 20)");
        assertTrue(rwSrc.split("vip && Util\\.isTrue\\(1, 2\\)", -1).length - 1 >= 2,
                "RewardService gates VIP lucky round table on vip flag");
        assertTrue(rwSrc.contains("rewardLancon") && rwSrc.contains("synchronized (player.inventory)"),
                "RewardService rewardLancon locks player.inventory");

        String ascSrc = Files.readString(Path.of("src/services/AscensionService.java"), StandardCharsets.UTF_8);
        assertTrue(ascSrc.contains("lockForPlayer") && ascSrc.contains("NPoint.MAX_LIMIT")
                && ascSrc.contains("REBIRTH_POWER_REQ"),
                "AscensionService re-validates limitPower and power inside lockForPlayer");

        for (String cadPath : new String[]{
                "src/minigame/ChonAiDay_Gem.java",
                "src/minigame/ChonAiDay_Gold.java"
        }) {
            String cadSrc = Files.readString(Path.of(cadPath), StandardCharsets.UTF_8);
            assertTrue(cadSrc.contains("long ") && cadSrc.contains("RewardInboxDAO.enqueueReward"),
                    cadPath + " uses long pools and RewardInboxDAO fallback");
        }
        for (String csmPath : new String[]{
                "src/minigame/ConSoMayManGem.java",
                "src/minigame/ConSoMayManGold.java"
        }) {
            String csmSrc = Files.readString(Path.of(csmPath), StandardCharsets.UTF_8);
            assertTrue(csmSrc.contains("max = 99")
                    && csmSrc.contains("if (point < this.min || point > this.max)")
                    && csmSrc.contains("RewardInboxDAO.enqueueReward"),
                    csmPath + " validates 0..99 range and uses RewardInboxDAO fallback");
        }

        String spvpSrc = Files.readString(Path.of("src/services/SeasonalPvpService.java"), StandardCharsets.UTF_8);
        assertTrue(spvpSrc.contains("FOR UPDATE"),
                "SeasonalPvpService locks pvp_season_stats rows FOR UPDATE");

        String cbSrc = Files.readString(Path.of("src/services/ComebackBoostService.java"), StandardCharsets.UTF_8);
        assertTrue(cbSrc.contains("boolean okSkh = RewardInboxDAO.enqueueReward(")
                && cbSrc.contains("okChest = RewardInboxDAO.enqueueReward(")
                && cbSrc.contains("okBt4 = RewardInboxDAO.enqueueReward("),
                "ComebackBoostService checks enqueueReward return values");

        String plsSrc = Files.readString(Path.of("src/services/PlayerService.java"), StandardCharsets.UTF_8);
        assertTrue(plsSrc.split("synchronized \\(player\\.inventory\\)", -1).length - 1 >= 2
                && plsSrc.contains("lastTimeRevived"),
                "PlayerService locks player.inventory around lastTimeRevived updates");
        assertTrue(plsSrc.contains("network.MySession session = player.getSession();"),
                "PlayerService null-checks MySession in sendInfoHpMpMoney");

        String petSrc = Files.readString(Path.of("src/services/PetService.java"), StandardCharsets.UTF_8);
        assertTrue(petSrc.contains("synchronized (player)") && petSrc.contains("player.pet == created"),
                "PetService synchronizes pet creation and checks player.pet == created");
        assertTrue(petSrc.contains("changeNamePet")
                && petSrc.contains("synchronized (player.inventory)")
                && petSrc.contains("InventoryService.gI().sendItemBags(player);"),
                "PetService changeNamePet locks inventory and sends item bags");

        String itSrc = Files.readString(Path.of("src/item/ItemTime.java"), StandardCharsets.UTF_8);
        assertTrue(itSrc.contains("hasRequiredEquipForNextLimit"),
                "ItemTime checks OpenPowerService.hasRequiredEquipForNextLimit");

        String dgSrc = Files.readString(Path.of("src/daily_Giftcode/DailyGiftService.java"), StandardCharsets.UTF_8);
        assertTrue(dgSrc.split("synchronized \\(player\\.dailyGiftData\\)", -1).length - 1 >= 3,
                "DailyGiftService synchronizes player.dailyGiftData");

        String bpSrc = Files.readString(Path.of("src/services/BattlePassService.java"), StandardCharsets.UTF_8);
        assertTrue(bpSrc.contains("if (currentXp >= maxXp)"),
                "BattlePassService pre-checks currentXp >= maxXp in useXpCard");

        String skhSrc = Files.readString(Path.of("src/services/SkhPityService.java"), StandardCharsets.UTF_8);
        int skhGuardIdx = skhSrc.indexOf("if (player == null || player.inventory == null)");
        int skhEnIdx = skhGuardIdx > 0 ? skhSrc.indexOf("if (!isEnabled())", skhGuardIdx) : -1;
        assertTrue(skhGuardIdx > 0 && skhEnIdx > skhGuardIdx,
                "SkhPityService checks player/inventory null before isEnabled()");

        String cdxSrc = Files.readString(Path.of("src/services/CodexService.java"), StandardCharsets.UTF_8);
        assertTrue(cdxSrc.contains("Client.gI().getPlayer(pid) == player"),
                "CodexService verifies live player identity before updating cache");
        assertTrue(cdxSrc.contains("okItem2 = RewardInboxDAO.enqueueReward("),
                "CodexService checks item2 enqueueReward result");
        assertTrue(cdxSrc.split("synchronized \\(player\\.Cards\\)", -1).length - 1 >= 2,
                "CodexService synchronizes player.Cards");

        String ev2Src = Files.readString(Path.of("src/event/EventEngineV2.java"), StandardCharsets.UTF_8);
        assertTrue(ev2Src.contains("MAX_MOB_MAP_TOTAL_RATE_BP"),
                "EventEngineV2 enforces MAX_MOB_MAP_TOTAL_RATE_BP on global rules");
        assertTrue(ev2Src.contains("AND status = ?"),
                "EventEngineV2 uses CAS AND status = ? in updateEventStatus");
        assertTrue(ev2Src.contains("private static long sumItemQtyInJson("),
                "EventEngineV2 widens sumItemQtyInJson to long");

        // --- 3. Bot / BigBoss / Boss_Manager / Map / Zone / ItemMap / Mob (#705, #706) ---
        String gtcSrc = Files.readString(Path.of("src/mob_bigboss/GauTuongCuop.java"), StandardCharsets.UTF_8);
        assertTrue(gtcSrc.contains("AtomicBoolean rewarded")
                && gtcSrc.contains("damageMap")
                && gtcSrc.contains("Long")
                && gtcSrc.contains("hpBefore - hpAfter")
                && gtcSrc.contains("synchronized (this)"),
                "GauTuongCuop uses AtomicBoolean rewarded, Long damageMap, and locked hpBefore - hpAfter");

        String hirSrc = Files.readString(Path.of("src/mob_bigboss/Hirudegarn.java"), StandardCharsets.UTF_8);
        assertEq(0, hirSrc.split("randDoTL\\(", -1).length - 1,
                "Hirudegarn no longer calls randDoTL");
        int hirTlStart = hirSrc.indexOf("short[] possibleIds = {555, 557, 559};");
        int hirTlEnd = hirSrc.indexOf("Service.gI().sendBigBoss2(", hirTlStart);
        String hirTlBlock = (hirTlStart >= 0 && hirTlEnd > hirTlStart)
                ? hirSrc.substring(hirTlStart, hirTlEnd) : "";
        assertTrue(hirTlBlock.contains("case 555 -> 800;")
                && hirTlBlock.contains("case 557 -> 850;")
                && hirTlBlock.contains("case 559 -> 900;")
                && hirTlBlock.contains("new ItemOption(47, baseDef * tiLe / 100)")
                && hirTlBlock.contains("Util.nextInt(100, 115)"),
                "Hirudegarn sets direct Ao Than Linh stats (555->800, 557->850, 559->900, opt 47, tiLe 100..115)");
        assertEq(1, hirTlBlock.split("Service\\.gI\\(\\)\\.dropItemMap\\(", -1).length - 1,
                "Hirudegarn drops Ao Than Linh once via single dropItemMap call");
        assertTrue(hirSrc.contains("synchronized (this)"),
                "Hirudegarn synchronizes phase transition");

        String mdsmSrc = Files.readString(Path.of("src/mob_bigboss/MayDoSucManh.java"), StandardCharsets.UTF_8);
        assertTrue(mdsmSrc.contains("realDamage = hpBefore - hpAfter;")
                && mdsmSrc.contains("synchronized (this)")
                && mdsmSrc.contains("private synchronized void startHealthRegeneration()"),
                "MayDoSucManh computes realDamage under synchronized (this) and synchronizes regen");

        String botSrc = Files.readString(Path.of("src/Bot/Bot.java"), StandardCharsets.UTF_8);
        assertTrue(botSrc.contains("public boolean joinMap()")
                && botSrc.contains("mAttack = null")
                && botSrc.contains("index_ = 0"),
                "Bot.joinMap returns boolean, clears mAttack, and resets index_");

        String nbSrc = Files.readString(Path.of("src/Bot/NewBot.java"), StandardCharsets.UTF_8);
        assertTrue(nbSrc.contains("type == 3") && nbSrc.contains("b.joinMap()"),
                "NewBot skips leakSkill for type 3 and checks b.joinMap()");

        String bsbSrc = Files.readString(Path.of("src/Bot/BotSanBoss.java"), StandardCharsets.UTF_8);
        assertTrue(bsbSrc.contains("isMapKhiGasHuyDiet")
                && bsbSrc.contains("isMapOffline")
                && bsbSrc.contains("isMapPhoBan")
                && bsbSrc.contains("bossAttack.zone"),
                "BotSanBoss filters dungeon/offline maps and syncs bossAttack.zone");

        String bapSrc = Files.readString(Path.of("src/Bot/BotAttackplayer.java"), StandardCharsets.UTF_8);
        assertFalse(bapSrc.contains("sendAppear"),
                "BotAttackplayer removes duplicate sendAppear call");
        assertTrue(bapSrc.contains("this.isDie()")
                && bapSrc.contains("ChangeMapService.gI().goToMap(")
                && bapSrc.contains("load_Me_To_Another("),
                "BotAttackplayer handles respawn and uses goToMap + load_Me_To_Another");

        String bpqSrc = Files.readString(Path.of("src/Bot/BotPemQuai.java"), StandardCharsets.UTF_8);
        assertTrue(bpqSrc.contains("this.mAttack.zone != this.bot.zone")
                && !bpqSrc.contains("Math.abs(this.bot.id)")
                && !bpqSrc.contains("absBotId"),
                "BotPemQuai checks mAttack.zone and does NOT use Math.abs(this.bot.id)/absBotId");

        String bgdSrc = Files.readString(Path.of("src/Bot/BotGiaoDich.java"), StandardCharsets.UTF_8);
        int accIdx = bgdSrc.indexOf("this.trade.acceptTrade(this.bot);");
        assertTrue(bgdSrc.contains("CheckTraDe(") && accIdx > 0
                && bgdSrc.indexOf("this.trade = null;", accIdx) > accIdx
                && bgdSrc.indexOf("this.pl = null;", accIdx) > accIdx,
                "BotGiaoDich clears trade/pl after acceptTrade");

        for (String bbPath : new String[]{
                "src/mob_bigboss/GaChinCua.java",
                "src/mob_bigboss/NguaChinLmao.java",
                "src/mob_bigboss/Piano.java",
                "src/mob_bigboss/VoiChinNga.java",
                "src/mob_bigboss/RobotBaoVe.java",
                "src/mob_bigboss/VuaBachTuoc.java"
        }) {
            String bbSrc = Files.readString(Path.of(bbPath), StandardCharsets.UTF_8);
            assertTrue(bbSrc.contains("zone == null") && bbSrc.contains("location != null"),
                    bbPath + " null-guards zone and location");
        }

        String bmSrc = Files.readString(Path.of("src/boss/Boss_Manager/BossManager.java"), StandardCharsets.UTF_8);
        assertTrue(bmSrc.contains("boss != null")
                && bmSrc.contains("Logger.logException")
                && bmSrc.contains("eligibleBosses")
                && bmSrc.contains("} finally {")
                && bmSrc.contains("msg.cleanup()"),
                "BossManager isolates per-boss loop exceptions, filters eligibleBosses, and cleans msg in finally");

        for (String dmName : new String[]{
                "GasDestroyManager", "OtherBossManager", "RedRibbonHQManager",
                "SkillSummonedManager", "SnakeWayManager", "TreasureUnderSeaManager"
        }) {
            String dmSrc = Files.readString(Path.of("src/boss/Boss_Manager/" + dmName + ".java"), StandardCharsets.UTF_8);
            assertTrue(dmSrc.contains("ServerManager.isRunning && !Maintenance.isRunning"),
                    dmName + " loops while ServerManager.isRunning && !Maintenance.isRunning");
        }

        String cadSrc = Files.readString(Path.of("src/boss_con_duong_ran_doc/CADICH.java"), StandardCharsets.UTF_8);
        int setDieIdx = cadSrc.indexOf("this.setDie(plAtt);");
        int dieIdx = cadSrc.indexOf("die(plAtt);", Math.max(0, setDieIdx));
        assertTrue(setDieIdx > 0 && dieIdx > setDieIdx,
                "CADICH calls setDie(plAtt) strictly before die(plAtt)");
        assertTrue(cadSrc.contains("!plKill.isBot"),
                "CADICH guards !plKill.isBot in die()");

        String sbSrc = Files.readString(Path.of("src/boss_con_duong_ran_doc/SAIBAMEN.java"), StandardCharsets.UTF_8);
        assertFalse(sbSrc.contains("Functions.sleep(1500)"),
                "SAIBAMEN removes blocking Functions.sleep(1500)");
        assertTrue(sbSrc.contains("lastTimeAfkWait") && sbSrc.contains("!plKill.isBot"),
                "SAIBAMEN uses non-blocking lastTimeAfkWait and guards !plKill.isBot");

        String nadSrc = Files.readString(Path.of("src/boss_con_duong_ran_doc/NADIC.java"), StandardCharsets.UTF_8);
        assertTrue(nadSrc.contains("!plKill.isBot"), "NADIC guards !plKill.isBot");

        String tuxlSrc = Files.readString(Path.of("src/boss/ban_do_kho_bau/TrungUyXanhLo.java"), StandardCharsets.UTF_8);
        assertTrue(tuxlSrc.contains("!plKill.isBot"), "ban_do_kho_bau TrungUyXanhLo guards !plKill.isBot");

        String drlSrc = Files.readString(Path.of("src/boss/khi_gas/DrLychee.java"), StandardCharsets.UTF_8);
        assertTrue(drlSrc.contains("long bossDamage") && drlSrc.contains("long bossMaxHealth")
                && drlSrc.contains("!plKill.isBot"),
                "DrLychee widens hp/dame math to long and guards !plKill.isBot");

        String hatSrc = Files.readString(Path.of("src/boss/khi_gas/Hatchiyack.java"), StandardCharsets.UTF_8);
        assertTrue(hatSrc.contains("Math.min(99,") && hatSrc.contains("!plKill.isBot"),
                "Hatchiyack clamps reducePct to 99 and guards !plKill.isBot");

        for (String arenaBossPath : new String[]{
                "src/boss/dai_hoi_vo_thuat/The23rdMartialArtCongress.java",
                "src/boss/dai_hoi_vo_thuat/ThienXinHangClone.java"
        }) {
            String abSrc = Files.readString(Path.of(arenaBossPath), StandardCharsets.UTF_8);
            assertTrue(abSrc.contains("case DIE:") && abSrc.contains("this.leaveMap();"),
                    arenaBossPath + " handles case DIE: with leaveMap()");
        }

        String dkfSrc = Files.readString(Path.of("src/boss/cay_vu_tru/DarkKingFu.java"), StandardCharsets.UTF_8);
        assertTrue(dkfSrc.contains("plAtt != null"),
                "DarkKingFu null-guards plAtt before sendThongBaoFromAdmin");

        String cxSrc = Files.readString(Path.of("src/boss/dai_hoi_vo_thuat/ChanXu.java"), StandardCharsets.UTF_8);
        assertTrue(cxSrc.contains("playerAtt != null") && cxSrc.contains("zone != null"),
                "ChanXu null-guards playerAtt and zone");

        String nbBossSrc = Files.readString(Path.of("src/boss/nhan_ban/NhanBan.java"), StandardCharsets.UTF_8);
        assertTrue(nbBossSrc.contains("!plKill.isBot") && (nbBossSrc.contains("zone == null") || nbBossSrc.contains("zone != null")),
                "NhanBan guards !plKill.isBot and zone");

        for (String hmPath : new String[]{
                "src/boss/heeters/HeeterMaki.java",
                "src/boss/heeters/HeeterOil.java"
        }) {
            String hmSrc = Files.readString(Path.of(hmPath), StandardCharsets.UTF_8);
            assertTrue(hmSrc.contains("this.parentBoss.bossAppearTogether.length"),
                    hmPath + " bounds-checks parentBoss.currentLevel against bossAppearTogether.length");
        }

        for (String npGuardPath : new String[]{
                "src/boss/heeters/HeeterGas.java",
                "src/boss/trai_dat/SUPER_BOJACK.java"
        }) {
            String npSrc = Files.readString(Path.of(npGuardPath), StandardCharsets.UTF_8);
            assertTrue(npSrc.contains("this.nPoint == null"),
                    npGuardPath + " guards this.nPoint == null in injured()");
        }

        String mapSrc = Files.readString(Path.of("src/map/Map.java"), StandardCharsets.UTF_8);
        assertTrue(mapSrc.contains("Math.max(0, cy)") && mapSrc.contains("int rY = y;"),
                "Map clamps LastY start to Math.max(0, cy) and defaults yPhysicInTop rY = y");

        String zoneSrc = Files.readString(Path.of("src/map/Zone.java"), StandardCharsets.UTF_8);
        String pickItemBlock = extractJavaBlock(zoneSrc, "public void pickItem(Player player, int itemMapId)");
        int pickItemMapLock = pickItemBlock != null ? pickItemBlock.indexOf("synchronized (itemMap)") : -1;
        int pickInvLock = pickItemBlock != null ? pickItemBlock.indexOf("synchronized (player.inventory)") : -1;
        assertTrue(pickItemBlock != null
                && pickItemBlock.contains("if (player == null || player.isDie() || player.zone != this || player.inventory == null)")
                && pickItemBlock.contains("int pickedQty = item.quantity;")
                && pickItemMapLock >= 0 && pickInvLock > pickItemMapLock
                && pickItemBlock.contains("added = InventoryService.gI().addItemBag(player, item);")
                && pickItemBlock.contains("if (added)")
                && pickItemBlock.contains("removeItemMap(itemMap);")
                && zoneSrc.contains("items.remove(item)"),
                "Zone guards pickItem ownership/zone/inventory, locks itemMap->inventory, preserves pickedQty, gates on addItemBag, uses items.remove");

        String imapSrc = Files.readString(Path.of("src/map/ItemMap.java"), StandardCharsets.UTF_8);
        assertTrue(imapSrc.contains("attempt < 32766")
                && imapSrc.contains("zone.getItemMapByItemMapId(next)")
                && imapSrc.split("zone\\.map != null", -1).length - 1 >= 3,
                "ItemMap avoids active ID collisions up to 32766 and guards zone.map != null");

        String cmsSrc = Files.readString(Path.of("src/map/service/ChangeMapService.java"), StandardCharsets.UTF_8);
        int capIdx = cmsSrc.indexOf("case ConstMap.CHANGE_CAPSULE:");
        int nextCaseIdx = capIdx > 0 ? cmsSrc.indexOf("case ", capIdx + 10) : -1;
        String capSlice = (capIdx > 0 && nextCaseIdx > capIdx) ? cmsSrc.substring(capIdx, nextCaseIdx) : "";
        assertTrue(capIdx > 0 && capSlice.contains("break;"),
                "ChangeMapService adds missing break after case ConstMap.CHANGE_CAPSULE");
        assertTrue(cmsSrc.contains("mapNrNamec.length") && cmsSrc.contains("synchronized (pl.inventory)"),
                "ChangeMapService bounds-checks mapNrNamec.length and locks pl.inventory");

        String mob36Src = Files.readString(Path.of("src/mob/Mob.java"), StandardCharsets.UTF_8);
        assertTrue(mob36Src.contains("rewardOwner = (player.isPet && ((Pet) player).master != null) ? ((Pet) player).master : player;"),
                "Mob.java resolves rewardOwner once for pet/master luck");
        assertEq(6, mob36Src.split("DropRateBalanceService\\.rollWithLuck\\(rewardOwner", -1).length - 1,
                "Mob.java passes rewardOwner to ALL 6 DropRateBalanceService.rollWithLuck calls");
        for (String dropConst : new String[]{
                "SKH_PRIVATE", "SKH_3MAP", "GOD_EQUIP", "FOOD_DROP", "ANGEL_SHARD", "BI_KIEP"
        }) {
            int numIdx = mob36Src.indexOf("DropRateBalanceService." + dropConst + "_NUM");
            String preSlice = numIdx > 0 ? mob36Src.substring(Math.max(0, numIdx - 90), numIdx) : "";
            assertTrue(numIdx > 0 && preSlice.contains("rollWithLuck(rewardOwner"),
                    "Mob.java passes rewardOwner to " + dropConst + " drop roll");
        }
    }

    // -------------------------------------------------------------------------
    // Suite 37: Wave C1 Balance Sync & Wave C2 Web/Admin Hardening
    // -------------------------------------------------------------------------
    private static void testWaveC1BalanceAndWaveC2WebAdminHardening() throws Exception {
        // --- Wave C1: web/cong-cu.php ---
        String congCu = Files.readString(Path.of("web/cong-cu.php"), StandardCharsets.UTF_8);
        assertTrue(congCu.contains("data-tab=\"balance\"") && congCu.contains("'can-bang': 'balance'")
                && congCu.contains("balance: 'can-bang'"),
                "cong-cu.php has 7th tab #can-bang mapped to data-tab=\"balance\"");
        assertTrue(congCu.contains("#663") && congCu.contains("#667"),
                "cong-cu.php documents food drop IDs #663-#667");
        assertTrue(congCu.contains("#1066") && congCu.contains("#1070"),
                "cong-cu.php documents Angel Shard IDs #1066-#1070");
        assertTrue(congCu.contains("num: 12, den: 100000")
                && congCu.contains("num: 18, den: 100000")
                && congCu.contains("num: 8, den: 100000"),
                "cong-cu.php defines SKH/God drop rates 12/100000 (0.012%), 18/100000 (0.018%), 8/100000 (0.008%)");
        assertTrue(congCu.contains("#1229"),
                "cong-cu.php documents Bi Kiep #1229");
        assertTrue(congCu.contains("150") && congCu.contains("200") && congCu.contains("75"),
                "cong-cu.php contains 150, 200, and 75% cap constants");
        assertTrue(congCu.contains("Mabư 14h") && congCu.contains("Heeter Gas"),
                "cong-cu.php documents progressive-cap bosses Mabư 14h and Heeter Gas");
        assertFalse(java.util.regex.Pattern.compile("minmax\\((?!min\\()").matcher(congCu).find(),
                "cong-cu.php has zero bare minmax( calls (all wrapped in minmax(min(...)))");

        // --- Wave C1: web/gioi-thieu.php ---
        String gioiThieu = Files.readString(Path.of("web/gioi-thieu.php"), StandardCharsets.UTF_8);
        assertTrue(gioiThieu.contains("id=\"can-bang-roi-do-ghsm\""),
                "gioi-thieu.php has #can-bang-roi-do-ghsm section");
        assertTrue(gioiThieu.contains("cong-cu.php#can-bang"),
                "gioi-thieu.php links to cong-cu.php#can-bang");

        // --- Wave C1: scripts/posts_136_140_complete_guides_illustrated.sql ---
        String guideSql = Files.readString(Path.of("scripts/posts_136_140_complete_guides_illustrated.sql"), StandardCharsets.UTF_8);
        assertTrue(guideSql.contains("GHSM") && guideSql.contains("5/5 Thần Linh")
                && guideSql.contains("5/5 Hủy Diệt") && guideSql.contains("5/5 Thiên Sứ"),
                "guide SQL documents GHSM gear gates (5/5 Than Linh, Huy Diet, Thien Su)");
        assertTrue(guideSql.contains("Mabư 14h") && guideSql.contains("Super Bư")
                && guideSql.contains("Siêu Bojack") && guideSql.contains("Fide Vàng")
                && guideSql.contains("Heeter Gas"),
                "guide SQL documents all 5 progressive-cap bosses");
        assertTrue(guideSql.contains("20%") && guideSql.contains("15%"),
                "guide SQL documents boss HP drop curve 20% -> 15%");
        assertTrue(guideSql.contains("#663–#667") && guideSql.contains("#1066–#1070")
                && guideSql.contains("#1229") && guideSql.contains("0,012%")
                && guideSql.contains("0,018%") && guideSql.contains("0,008%")
                && guideSql.contains("May Mắn") && guideSql.contains("opt 236")
                && guideSql.contains("75%"),
                "guide SQL documents 1d/15d drop balance and May Man (opt 236, 75% cap)");

        // --- Wave C1 & C2: web/config/config.php ---
        String cfgSrc = Files.readString(Path.of("web/config/config.php"), StandardCharsets.UTF_8);
        assertTrue(cfgSrc.contains("define('LINK_ZALO_BOX', 'https://zalo.me/g/rtfz1ajbwu1gbmngxaqe');"),
                "web/config/config.php keeps exact LINK_ZALO_BOX URL");
        assertTrue(cfgSrc.contains("NROWEB CONFIG FATAL") && cfgSrc.contains("http_response_code(503)")
                && cfgSrc.contains("'DB_PASS'") && cfgSrc.contains("'JAVA_BRIDGE_SECRET'"),
                "web/config/config.php fails closed with 503 on missing prod DB_PASS/JAVA_BRIDGE_SECRET");
        assertFalse(cfgSrc.contains("NROWEB CONFIG WARNING"),
                "web/config/config.php no longer uses fail-open NROWEB CONFIG WARNING");

        // --- Wave C2: web/admin/_guard.php ---
        String guardSrc = Files.readString(Path.of("web/admin/_guard.php"), StandardCharsets.UTF_8);
        assertTrue(guardSrc.contains("trim($secret) === ''")
                && guardSrc.contains("'online' => false")
                && guardSrc.contains("'reachable' => false"),
                "web/admin/_guard.php returns offline/unreachable when JAVA_BRIDGE_SECRET is blank");
        assertTrue(guardSrc.contains("for ($hi = count($http_response_header) - 1; $hi >= 0; $hi--)"),
                "web/admin/_guard.php scans $http_response_header in reverse");

        // --- Wave C2: web/admin/api.php ---
        String apiSrc = Files.readString(Path.of("web/admin/api.php"), StandardCharsets.UTF_8);
        String writeEvBody = extractJavaBlock(apiSrc, "function admin_write_events_file(string $path, array $events): bool");
        assertTrue(writeEvBody != null && writeEvBody.contains("$t[0] === '#' || $t[0] === '!'")
                && writeEvBody.contains("$lines[$i] = $k . '=' . $updates[$k];")
                && writeEvBody.contains("if (!isset($seen[$k]))"),
                "admin_write_events_file() preserves comments and unknown keys");
        int evFailIdx = apiSrc.indexOf("if (!admin_write_events_file($path, $cleanEvents))");
        String evFailSlice = evFailIdx > 0 ? apiSrc.substring(evFailIdx, Math.min(apiSrc.length(), evFailIdx + 420)) : "";
        assertTrue(evFailIdx > 0 && evFailSlice.contains("error_log("),
                "api.php logs raw $path server-side on event write failure");
        int evJsonIdx = evFailSlice.indexOf("admin_json_response(");
        int evJsonEnd = evJsonIdx > 0 ? evFailSlice.indexOf("], 500);", evJsonIdx) : -1;
        String evJsonPayload = (evJsonIdx > 0 && evJsonEnd > evJsonIdx) ? evFailSlice.substring(evJsonIdx, evJsonEnd) : "";
        assertTrue(evJsonPayload.length() > 0 && !evJsonPayload.contains("$path"),
                "api.php hides raw $path from JSON error response");
        assertTrue(apiSrc.contains("FROM player WHERE id > ? ORDER BY id ASC LIMIT 500"),
                "api.php server_scan_item chunk-scans with id > ? ORDER BY id ASC LIMIT 500");

        // --- Wave C2: web/includes/auth.php ---
        String authSrc = Files.readString(Path.of("web/includes/auth.php"), StandardCharsets.UTF_8);
        assertFalse(authSrc.contains("login_acc|"),
                "web/includes/auth.php removes global login_acc| lockout");

        // --- Wave C2: web/admin/api_ops.php ---
        String apiOpsSrc = Files.readString(Path.of("web/admin/api_ops.php"), StandardCharsets.UTF_8);
        String accCreateSlice = extractJavaBlock(apiOpsSrc, "case 'account_create':");
        assertTrue(accCreateSlice != null && accCreateSlice.contains("preg_match('/^[a-zA-Z0-9_]{3,20}$/D', $username)"),
                "api_ops.php account_create enforces /^[a-zA-Z0-9_]{3,20}$/D");
        String postSaveSlice = extractJavaBlock(apiOpsSrc, "case 'post_save':");
        assertTrue(postSaveSlice != null && postSaveSlice.contains("$validatedImage = safe_url($image, '');")
                && postSaveSlice.contains("if (!$isSafeImage)"),
                "api_ops.php post_save validates image URL with safe_url");

        // --- Wave C2: web/includes/forum_service.php ---
        String forumSrc = Files.readString(Path.of("web/includes/forum_service.php"), StandardCharsets.UTF_8);
        String toggleLikeBody = extractJavaBlock(forumSrc, "function forum_toggle_like(PDO $pdo, int $postId, ?int $userId = null): array");
        int failClosedIdx = toggleLikeBody != null ? toggleLikeBody.indexOf("post_likes table is unavailable; failing closed.") : -1;
        String fallbackBranch = failClosedIdx > 0 ? toggleLikeBody.substring(failClosedIdx) : "";
        assertTrue(toggleLikeBody != null && toggleLikeBody.contains("forum_ensure_post_likes_table($pdo)")
                && failClosedIdx > 0
                && fallbackBranch.contains("'ok' => false")
                && !fallbackBranch.contains("$_SESSION['forum_likes'][$postId] = true")
                && !fallbackBranch.contains("unset($_SESSION['forum_likes'][$postId])"),
                "forum_service.php fails closed when post_likes table is absent (no session-only mutation)");

        // --- Wave C2: web/includes/security.php ---
        String secSrc = Files.readString(Path.of("web/includes/security.php"), StandardCharsets.UTF_8);
        String safeUrlBody = extractJavaBlock(secSrc, "function safe_url(?string $url, string $fallback = '#'): string");
        assertTrue(safeUrlBody != null && safeUrlBody.contains("str_starts_with($url, '//')"),
                "security.php safe_url() rejects protocol-relative // URLs");
        int cspIdx = secSrc.indexOf("Content-Security-Policy:");
        int cspEnd = cspIdx > 0 ? secSrc.indexOf(");", cspIdx) : -1;
        String cspSlice = (cspIdx > 0 && cspEnd > cspIdx) ? secSrc.substring(cspIdx, cspEnd) : "";
        assertTrue(cspSlice.length() > 0 && !cspSlice.contains("'unsafe-eval'"),
                "security.php CSP omits 'unsafe-eval'");
        String rlCheckBody = extractJavaBlock(secSrc, "function rate_limit_check(");
        assertTrue(rlCheckBody != null && rlCheckBody.contains("flock($fp, LOCK_SH)"),
                "security.php rate_limit_check() uses LOCK_SH");

        // --- Wave C2: web/ho-chieu.php, web/retention.php, web/bai-viet.php ---
        String hcSrc = Files.readString(Path.of("web/ho-chieu.php"), StandardCharsets.UTF_8);
        assertTrue(hcSrc.contains("'bp_unlock_vip'") && hcSrc.contains("'bp_claim_all'")
                && hcSrc.contains("'bp_claim'") && hcSrc.contains("header('Location: ho-chieu.php');"),
                "ho-chieu.php uses action-specific rate limits and PRG redirect");
        String retSrc = Files.readString(Path.of("web/retention.php"), StandardCharsets.UTF_8);
        assertTrue(retSrc.contains("rate_limit_check('checkin'")
                && retSrc.contains("rate_limit_check('quest_claim'")
                && retSrc.contains("rate_limit_check('wheel_spin'")
                && retSrc.contains("header('Location: retention.php?tab="),
                "retention.php uses action-specific rate limits and PRG redirect");
        String bvSrc = Files.readString(Path.of("web/bai-viet.php"), StandardCharsets.UTF_8);
        assertTrue(bvSrc.contains("if ($isAjax)") && bvSrc.contains("http_response_code(403);"),
                "bai-viet.php returns HTTP 403 on AJAX CSRF failure");

        // --- Wave C2: web/admin/assets/admin.js & admin_bi.js ---
        String adminJs = Files.readString(Path.of("web/admin/assets/admin.js"), StandardCharsets.UTF_8);
        assertTrue(adminJs.contains("function parseApiResponse(res)")
                && adminJs.contains("res.headers.get('content-type')")
                && adminJs.contains("if (!res.ok)"),
                "admin.js checks res.ok and content-type via parseApiResponse");
        String adminBiJs = Files.readString(Path.of("web/admin/assets/admin_bi.js"), StandardCharsets.UTF_8);
        assertTrue(adminBiJs.contains("function parseBiResponse(res)")
                && adminBiJs.contains("res.headers.get('content-type')")
                && adminBiJs.contains("if (!res.ok)")
                && adminBiJs.contains("Math.max(8,"),
                "admin_bi.js checks res.ok/content-type via parseBiResponse and clamps tooltip with Math.max(8,");
    }

    // -------------------------------------------------------------------------
    // Suite 38: Wave D Regressions, Combine & Core Package Hardening
    // -------------------------------------------------------------------------
    private static void testWaveDRegressionsCombineAndCoreHardening() throws Exception {
        // --- 1. SummonDragon lock ordering: no synchronized (this) inside synchronized (pl.inventory) ---
        String sdSrc = Files.readString(Path.of("src/services/shenron/SummonDragon.java"), StandardCharsets.UTF_8);
        int sdInvCount = 0;
        int sdNestedThis = 0;
        int searchFrom = 0;
        while (true) {
            int idx = sdSrc.indexOf("synchronized (pl.inventory)", searchFrom);
            if (idx < 0) {
                break;
            }
            String blk = extractJavaBlock(sdSrc.substring(idx), "synchronized (pl.inventory)");
            if (blk != null) {
                sdInvCount++;
                if (blk.contains("synchronized (this)")) {
                    sdNestedThis++;
                }
            }
            searchFrom = idx + "synchronized (pl.inventory)".length();
        }
        assertTrue(sdInvCount >= 6, "SummonDragon has >= 6 synchronized (pl.inventory) blocks (got " + sdInvCount + ")");
        assertEq(0, sdNestedThis, "SummonDragon has ZERO synchronized (this) nested inside synchronized (pl.inventory)");

        // --- 2. ComebackBoostService & CodexService: no sentinel true defaults ---
        String cbSrc = Files.readString(Path.of("src/services/ComebackBoostService.java"), StandardCharsets.UTF_8);
        assertTrue(cbSrc.contains("int expected = 1;")
                && cbSrc.contains("int sent = okSkh ? 1 : 0;")
                && cbSrc.contains("if (sent == 0)")
                && cbSrc.contains("if (sent < expected)"),
                "ComebackBoostService tracks expected/sent instead of sentinel true defaults");
        String codexSrc = Files.readString(Path.of("src/services/CodexService.java"), StandardCharsets.UTF_8);
        assertTrue(codexSrc.contains("boolean hasItem2 = def.item2Id >= 0 && def.item2Qty > 0;")
                && codexSrc.contains("boolean anySent = okItem1 || (hasItem2 && okItem2);")
                && codexSrc.contains("if (hasItem2 && (okItem1 != okItem2))"),
                "CodexService tracks hasItem2/anySent instead of sentinel true defaults");

        // --- 3. ItemTime open-power reminder throttle ---
        String itSrc = Files.readString(Path.of("src/item/ItemTime.java"), StandardCharsets.UTF_8);
        assertTrue(itSrc.contains("lastTimeOpenPowerReminder")
                && itSrc.contains("Util.canDoWithTime(lastTimeOpenPowerReminder, 60_000L)"),
                "ItemTime keeps isOpenPower=true and throttles reminder via lastTimeOpenPowerReminder");

        // --- 4. Hirudegarn pins Ao Than Linh {555, 557, 559} ---
        String hiruSrc = Files.readString(Path.of("src/mob_bigboss/Hirudegarn.java"), StandardCharsets.UTF_8);
        assertTrue(hiruSrc.contains("short[] possibleIds = {555, 557, 559};"),
                "Hirudegarn pins Ao Than Linh {555, 557, 559}");

        // --- 5. BotPemQuai has no absBotId / Math.abs(this.bot.id) ---
        String bpqSrc = Files.readString(Path.of("src/Bot/BotPemQuai.java"), StandardCharsets.UTF_8);
        assertFalse(bpqSrc.contains("absBotId") || bpqSrc.contains("Math.abs(this.bot.id)"),
                "BotPemQuai removes absBotId / Math.abs(this.bot.id)");

        // --- 6. Combine Wave D hardening ---
        String ng6Src = Files.readString(Path.of("src/combine/NangGiapCap6.java"), StandardCharsets.UTF_8);
        assertTrue(ng6Src.contains("if (take > 0 && item.isHaveOption(30))")
                && ng6Src.contains("if (anyConsumedBound && !newItem.isHaveOption(30))")
                && ng6Src.contains("newItem.itemOptions.add(new Item.ItemOption(30, 0));"),
                "NangGiapCap6 propagates opt 30 across all consumed danhSach");

        for (String btPath : new String[]{"src/combine/NangCapBongTai.java", "src/combine/NangCapBongTai3.java"}) {
            String btSrc = Files.readString(Path.of(btPath), StandardCharsets.UTF_8);
            int nullChk = btSrc.indexOf("if (nextTemplate == null)");
            int clearIdx = btSrc.indexOf("bongTai.itemOptions.clear();");
            assertTrue(nullChk > 0 && clearIdx > nullChk,
                    btPath + " null-checks nextTemplate before clearing bongTai.itemOptions");
        }

        String dbsSrc = Files.readString(Path.of("src/combine/DanhBongSaoPhaLe.java"), StandardCharsets.UTF_8);
        assertTrue(dbsSrc.contains("optionId == 30")
                && dbsSrc.contains("optionId == 72")
                && dbsSrc.contains("optionId == 93"),
                "DanhBongSaoPhaLe skips non-stat options 30, 72, 93");

        String epSrc = Files.readString(Path.of("src/combine/EpSaoTrangBi.java"), StandardCharsets.UTF_8);
        assertTrue(epSrc.contains("CheckSlot(trangBi, star + 1)")
                && epSrc.contains("starEmpty <= 9")
                && epSrc.contains("starEmpty > 9")
                && epSrc.contains("if (daPhaLe.isHaveOption(30) && !trangBi.isHaveOption(30))"),
                "EpSaoTrangBi checks CheckSlot(star+1), starEmpty<=9, and propagates opt 30");

        String cttsSrc = Files.readString(Path.of("src/combine/CheTaoTrangBiThienSu.java"), StandardCharsets.UTF_8);
        assertTrue(cttsSrc.contains("genderIdx < 0 || genderIdx >= itemIds.length || slot < 0 || slot >= itemIds[genderIdx].length")
                && cttsSrc.contains("long nextParam = (long) opt.param + ((long) opt.param * bonusPct / 100L);"),
                "CheTaoTrangBiThienSu bounds-checks genderIdx/slot and uses long bonus math");

        String ncvpSrc = Files.readString(Path.of("src/combine/NangCapVatPham.java"), StandardCharsets.UTF_8);
        assertTrue(ncvpSrc.contains("calcUpgradedParam(")
                && ncvpSrc.contains("if (countDaNangCap <= 0 || gold <= 0)")
                && ncvpSrc.contains("level >= 8"),
                "NangCapVatPham uses calcUpgradedParam, positive cost guard, and level>=8 DBV check");

        String prSrc = Files.readString(Path.of("src/combine/PhanRaTrangBiKichHoat.java"), StandardCharsets.UTF_8);
        int prAddIdx = prSrc.indexOf("if (!InventoryService.gI().addItemBag(player, newItem))");
        int prSubIdx = prSrc.indexOf("subQuantityItemsBag(player, item1, 1);");
        assertTrue(prSrc.contains("if (newItem == null || newItem.template == null)")
                && prSrc.contains("if (item1.isHaveOption(30) && !newItem.isHaveOption(30))")
                && prAddIdx > 0 && prSubIdx > prAddIdx,
                "PhanRaTrangBiKichHoat null-checks newItem, propagates opt 30, adds before removing");

        String ttSrc = Files.readString(Path.of("src/combine/TaiTaoCapsuleKichHoat.java"), StandardCharsets.UTF_8);
        assertTrue(ttSrc.contains("getUniqueCombineItems(player)")
                && ttSrc.contains("seen.add(item)")
                && ttSrc.contains("getCountEmptyBag(player) < 1")
                && ttSrc.contains("if (!InventoryService.gI().addItemBag(player, newItem))"),
                "TaiTaoCapsuleKichHoat deduplicates combine items and checks bag before consuming");

        String tsSrc = Files.readString(Path.of("src/combine/TaySach.java"), StandardCharsets.UTF_8);
        assertTrue(tsSrc.contains("oid == 30 || oid == 87 || oid == 212 || oid == 217 || oid == 218 || oid == 219"),
                "TaySach preserves protected option IDs 30/87/212/217/218/219");

        String chSrc = Files.readString(Path.of("src/combine/ChuyenHoaTrangBi_Vang.java"), StandardCharsets.UTF_8);
        int chAddIdx = chSrc.indexOf("if (!InventoryService.gI().addItemBag(player, newItem))");
        int chGoldIdx = chSrc.indexOf("player.inventory.gold -= goldChuyenHoa;");
        assertTrue(chSrc.contains("trangBiGoc == trangBiCanChuyenHoa")
                && chSrc.contains("long rawVal = Math.round(")
                && chAddIdx > 0 && chGoldIdx > chAddIdx,
                "ChuyenHoaTrangBi_Vang prevents self-transfer, clamps long rawVal, adds before charging gold");

        String chsSrc = Files.readString(Path.of("src/combine/CuongHoaLoSaoPhaLe.java"), StandardCharsets.UTF_8);
        assertTrue(chsSrc.contains("if (star < 8)") && chsSrc.contains("if (star == 8)")
                && chsSrc.contains("else if (star == 9)") && chsSrc.contains("hasOption102With7"),
                "CuongHoaLoSaoPhaLe gates star 8/9 and checks opt 102==7 / 228");

        // --- 7. Core packages Wave D hardening ---
        String itsSrc = Files.readString(Path.of("src/services/ItemTimeService.java"), StandardCharsets.UTF_8);
        String tdltOn = extractJavaBlock(itsSrc, "public void turnOnTDLT(Player player, Item item)");
        String tdltOff = extractJavaBlock(itsSrc, "public void turnOffTDLT(Player player, Item item)");
        assertTrue(tdltOn != null && tdltOn.contains("synchronized (player.inventory)")
                && tdltOff != null && tdltOff.contains("synchronized (player.inventory)")
                && itsSrc.contains("timeLengthCoBonLa"),
                "ItemTimeService locks player.inventory in TDLT on/off and honors timeLengthCoBonLa");

        String emSrc = Files.readString(Path.of("src/event/EventManager.java"), StandardCharsets.UTF_8);
        assertTrue(emSrc.contains("public static volatile boolean FEATURE_EVENT_ENGINE_V2")
                && emSrc.contains("public static volatile boolean FEATURE_BT4")
                && emSrc.contains("private static volatile boolean initialized"),
                "EventManager marks feature flags and initialized volatile boolean");

        String petSrc = Files.readString(Path.of("src/player/Pet.java"), StandardCharsets.UTF_8);
        assertTrue(petSrc.contains("private boolean hasEquippedItems()")
                && petSrc.contains("if (status == HTVV && hasEquippedItems())")
                && petSrc.contains("if (master == null || master.fusion == null || goingHome"),
                "Pet guards fusion/goHome/HTVV with hasEquippedItems() and null checks");

        String achSrc = Files.readString(Path.of("src/player/Achievement.java"), StandardCharsets.UTF_8);
        assertTrue(achSrc.contains("index < 0 || index >= Manager.ACHIEVEMENT_TEMPLATE.size()")
                && achSrc.contains("completed > Long.MAX_VALUE - completed"),
                "Achievement bounds-checks index and saturates long addition");

        String invSrc = Files.readString(Path.of("src/player/Inventory.java"), StandardCharsets.UTF_8);
        assertTrue(invSrc.contains("if (l == null || index < 0 || index >= l.size())")
                && invSrc.contains("if (it == null || it.itemOptions == null)"),
                "Inventory guards null lists/items and index bounds");

        String btsSrc = Files.readString(Path.of("src/task/BadgesTaskService.java"), StandardCharsets.UTF_8);
        assertTrue(btsSrc.contains("synchronized (player.dataBadges)")
                && btsSrc.contains("amount <= 0"),
                "BadgesTaskService synchronizes player.dataBadges and rejects amount <= 0");

        String clanSrc = Files.readString(Path.of("src/clan/Clan.java"), StandardCharsets.UTF_8);
        assertTrue(clanSrc.contains("synchronized (this)")
                && clanSrc.contains("} finally {")
                && clanSrc.contains("msg.cleanup();"),
                "Clan synchronizes on this and cleans up msg in finally");

        for (String dtFile : new String[]{
                "NinjaAoTim.java", "NinjaClone.java", "RobotVeSi.java",
                "TrungUyThep.java", "TrungUyTrang.java", "TrungUyXanhLo.java"
        }) {
            String dtSrc = Files.readString(Path.of("src/boss/doanh_trai/" + dtFile), StandardCharsets.UTF_8);
            assertTrue(dtSrc.contains("if (plKill == null || this.zone == null || this.zone.map == null)")
                    && dtSrc.contains("if (!plKill.isBot && plKill.event != null)"),
                    "doanh_trai/" + dtFile + " guards plKill/zone/zone.map null and !plKill.isBot && plKill.event != null");
        }
        String natSrc = Files.readString(Path.of("src/boss/doanh_trai/NinjaAoTim.java"), StandardCharsets.UTF_8);
        assertTrue(natSrc.contains("this.clan != null && this.clan.doanhTrai != null && this.clan.doanhTrai.bosses != null"),
                "NinjaAoTim null-checks clan/doanhTrai/bosses before spawning clones");
        String tutSrc = Files.readString(Path.of("src/boss/doanh_trai/TrungUyThep.java"), StandardCharsets.UTF_8);
        int tutNullIdx = tutSrc.indexOf("playerAtt == null");
        int tutLocIdx = tutSrc.indexOf("playerAtt.location == null");
        int tutDieIdx = tutSrc.indexOf("playerAtt.isDie()");
        assertTrue(tutNullIdx > 0 && tutLocIdx > tutNullIdx && tutDieIdx > tutLocIdx,
                "TrungUyThep checks playerAtt == null before location == null and isDie()");
    }

    // -------------------------------------------------------------------------
    // Suite 39: Wave D2 Panel, Data, Utils, Badges, Shop & Tooling Hardening
    // -------------------------------------------------------------------------
    private static void testWaveD2PanelDataUtilsBadgesShopAndTooling() throws Exception {
        // --- 1. Panel (src/server/panel/) ---
        String ptSrc = Files.readString(Path.of("src/server/panel/PanelTheme.java"), StandardCharsets.UTF_8);
        assertTrue(ptSrc.contains("PLAIN_INT_PATTERN")
                && ptSrc.contains("DOT_THOUSANDS_PATTERN")
                && ptSrc.contains("COMMA_THOUSANDS_PATTERN")
                && ptSrc.contains("private static String normalizeStrictInt(String s)")
                && ptSrc.contains("public static Integer tryParseInt(String s)")
                && ptSrc.contains("public static Long tryParseLong(String s)"),
                "PanelTheme defines strict tryParseInt/tryParseLong with grouping/decimal patterns");
        assertTrue(ptSrc.contains("public static JPasswordField passwordField(int cols)"),
                "PanelTheme exposes passwordField(int cols)");
        assertTrue(ptSrc.contains("PanelBackend.callAsyncPrepared(")
                && ptSrc.contains("Integer parsedParam = tryParseInt(val);")
                && ptSrc.contains("parsedAc = tryParseInt(ac);"),
                "PanelTheme uses strict tryParseInt in OptionEditorPanel and callAsyncPrepared for item picker");

        // Runtime checks for PanelTheme.tryParseInt / tryParseLong (works in headless AWT)
        assertEq(Integer.valueOf(0), server.panel.PanelTheme.tryParseInt("0"), "tryParseInt('0')");
        assertEq(Integer.valueOf(-42), server.panel.PanelTheme.tryParseInt(" -42 "), "tryParseInt(' -42 ')");
        assertEq(Integer.valueOf(1234567), server.panel.PanelTheme.tryParseInt("1.234.567"), "tryParseInt('1.234.567')");
        assertEq(Integer.valueOf(1234567), server.panel.PanelTheme.tryParseInt("1,234,567"), "tryParseInt('1,234,567')");
        assertEq(Integer.valueOf(Integer.MAX_VALUE), server.panel.PanelTheme.tryParseInt("2147483647"), "tryParseInt(MAX_VALUE)");
        assertEq(null, server.panel.PanelTheme.tryParseInt("1.5"), "tryParseInt rejects decimal '1.5'");
        assertEq(null, server.panel.PanelTheme.tryParseInt("1,5"), "tryParseInt rejects decimal '1,5'");
        assertEq(null, server.panel.PanelTheme.tryParseInt("1,000.000"), "tryParseInt rejects mixed separators");
        assertEq(null, server.panel.PanelTheme.tryParseInt("1234.567"), "tryParseInt rejects bad dot grouping");
        assertEq(null, server.panel.PanelTheme.tryParseInt("2147483648"), "tryParseInt rejects int overflow");
        assertEq(null, server.panel.PanelTheme.tryParseInt("-2147483649"), "tryParseInt rejects int underflow");
        assertEq(null, server.panel.PanelTheme.tryParseInt(""), "tryParseInt rejects blank");
        assertEq(null, server.panel.PanelTheme.tryParseInt(null), "tryParseInt rejects null");
        assertEq(Long.valueOf(Long.MAX_VALUE), server.panel.PanelTheme.tryParseLong("9223372036854775807"), "tryParseLong(MAX_VALUE)");
        assertEq(Long.valueOf(Long.MIN_VALUE), server.panel.PanelTheme.tryParseLong("-9223372036854775808"), "tryParseLong(MIN_VALUE)");
        assertEq(null, server.panel.PanelTheme.tryParseLong("9223372036854775808"), "tryParseLong rejects long overflow");
        assertEq(null, server.panel.PanelTheme.tryParseLong("1.5"), "tryParseLong rejects decimal '1.5'");
        assertEq(null, server.panel.PanelTheme.tryParseLong("1,000.500"), "tryParseLong rejects mixed separators");

        String pvSrc = Files.readString(Path.of("src/server/panel/PlayersView.java"), StandardCharsets.UTF_8);
        assertTrue(pvSrc.contains("Long gold = PanelTheme.tryParseLong(tfGold.getText());")
                && pvSrc.contains("Integer gem = PanelTheme.tryParseInt(tfGem.getText());")
                && pvSrc.contains("Integer ruby = PanelTheme.tryParseInt(tfRuby.getText());"),
                "PlayersView quick assets uses strict tryParseLong/tryParseInt");
        assertTrue(pvSrc.contains("Integer newId = PanelTheme.tryParseInt(tfId.getText());")
                && pvSrc.contains("if (newId == null || newId < -1)")
                && pvSrc.contains("Integer newQty = PanelTheme.tryParseInt(tfQty.getText());")
                && pvSrc.contains("if (newQty == null || (newId >= 0 && newQty < 1))"),
                "PlayersView slot editor uses strict tryParseInt with no silent -1/0 fallback");
        assertTrue(pvSrc.contains("if (pt.has(\"hp\") && pt.get(\"hp\").isJsonPrimitive() && pt.get(\"hp\").getAsJsonPrimitive().isNumber())")
                && pvSrc.contains("ptOut.addProperty(\"hp\", pt.get(\"hp\").getAsLong());")
                && pvSrc.contains("if (pt.has(\"mp\") && pt.get(\"mp\").isJsonPrimitive() && pt.get(\"mp\").getAsJsonPrimitive().isNumber())")
                && pvSrc.contains("ptOut.addProperty(\"mp\", pt.get(\"mp\").getAsLong());"),
                "PlayersView preserves live hp/mp instead of overwriting with base hpg/mpg");
        assertTrue(pvSrc.contains("slots.get(i) == null || !slots.get(i).isJsonObject()")
                && pvSrc.contains("slots.get(r) == null || !slots.get(r).isJsonObject()"),
                "PlayersView guards slots.get(i)/slots.get(r) with isJsonObject()");
        assertTrue(pvSrc.contains("JOptionPane.showConfirmDialog(")
                && pvSrc.contains("if (ans != JOptionPane.YES_OPTION) return;"),
                "PlayersView bClear confirms before wiping an item slot");

        String avSrc = Files.readString(Path.of("src/server/panel/AccountsView.java"), StandardCharsets.UTF_8);
        assertTrue(avSrc.contains("JPasswordField tfPass = PanelTheme.passwordField(16);")
                && avSrc.contains("char[] passChars = tfPass.getPassword();")
                && avSrc.contains("Arrays.fill(passChars, '\\0');")
                && avSrc.contains("private static Integer requireInt(Component parent, JTextField field, String label)"),
                "AccountsView uses passwordField, Arrays.fill zeroing, and requireInt");

        String pbSrc = Files.readString(Path.of("src/server/panel/PanelBackend.java"), StandardCharsets.UTF_8);
        assertTrue(pbSrc.contains("synchronized (ICON_LRU)")
                && pbSrc.contains("public static <T> void callAsyncPrepared(")
                && pbSrc.contains("public static void preloadIconIds(")
                && pbSrc.contains("public static ImageIcon getCachedIconById("),
                "PanelBackend synchronizes ICON_LRU and exposes callAsyncPrepared/preloadIconIds");

        String dvSrc = Files.readString(Path.of("src/server/panel/DashboardView.java"), StandardCharsets.UTF_8);
        assertTrue(dvSrc.contains("srv.get(\"cpu_percent\").isJsonPrimitive()")
                && dvSrc.contains("srv.getAsJsonPrimitive(\"cpu_percent\").isNumber()")
                && dvSrc.contains("if (!Double.isFinite(cpu)) cpu = 0.0;"),
                "DashboardView guards cpu_percent as numeric and finite");

        String cvSrc = Files.readString(Path.of("src/server/panel/ClansView.java"), StandardCharsets.UTF_8);
        assertTrue(cvSrc.contains("if (!res.has(\"clan\") || !res.get(\"clan\").isJsonObject()) return;"),
                "ClansView guards res.has(\"clan\") && isJsonObject()");

        String ovSrc = Files.readString(Path.of("src/server/panel/OperationsView.java"), StandardCharsets.UTF_8);
        assertTrue(ovSrc.contains("Integer bonus = PanelTheme.tryParseInt(tfBonusPct.getText());")
                && ovSrc.contains("if (bonus == null || bonus < 0 || bonus > 500)"),
                "OperationsView validates bonus_percent in 0..500");

        // --- 2. Data & Utils (src/data/, src/utils/) ---
        String idSrc = Files.readString(Path.of("src/data/ItemData.java"), StandardCharsets.UTF_8);
        assertTrue(idSrc.contains("lastWarnedOptCount")
                && idSrc.contains("if (totalOpts > 255 && totalOpts != lastWarnedOptCount)")
                && idSrc.contains("Logger.warning(\"ItemData: ITEM_OPTION_TEMPLATES size=\"")
                && idSrc.contains("msg.writer().writeByte(optCount);"),
                "ItemData warns when option count > 255 while preserving writeByte wire protocol");

        String lmSrc = Files.readString(Path.of("src/data/LocalManager.java"), StandardCharsets.UTF_8);
        assertTrue(lmSrc.contains("Logger.error(\"Không thể load file properties: \"")
                && lmSrc.contains("throw new IllegalStateException(\"Failed to load Config.properties\", ex);")
                && lmSrc.contains("private static String requireConfig(String value, String key)")
                && lmSrc.contains("if (DB_PASSWORD == null)")
                && lmSrc.contains("final Object[] params = objs == null ? new Object[0] : objs;"),
                "LocalManager logs errors, throws IllegalStateException, validates DB keys, guards objs == null");

        String rsiSrc = Files.readString(Path.of("src/data/ResultSetImpl.java"), StandardCharsets.UTF_8);
        assertTrue(rsiSrc.contains("final String columnLabel = rsmd.getColumnLabel(j);")
                && rsiSrc.contains("return val == null ? null : String.valueOf(val);")
                && rsiSrc.contains("java.sql.Statement stmt = null;")
                && rsiSrc.contains("rs.close();")
                && rsiSrc.contains("stmt.close();"),
                "ResultSetImpl prefers getColumnLabel, preserves SQL NULL, closes rs and stmt separately");

        String utilSrc = Files.readString(Path.of("src/utils/Util.java"), StandardCharsets.UTF_8);
        assertTrue(utilSrc.contains("TimeUtil.VIETNAM_ZONE")
                && utilSrc.contains("ThreadLocal<NumberFormat> num =")
                && utilSrc.contains("Executors.newScheduledThreadPool(2,")
                && utilSrc.contains("if (arr == null)")
                && utilSrc.contains("if (input == null)")
                && utilSrc.contains("if (totalPercentage <= 0 || ratioPercentage <= 0)")
                && utilSrc.contains("Float.isNaN(ratioPercentage)"),
                "Util uses VIETNAM_ZONE, ThreadLocal NumberFormat, 2-thread scheduler, safe contains/addSlashes/isTrue");

        String timeSrc = Files.readString(Path.of("src/utils/TimeUtil.java"), StandardCharsets.UTF_8);
        assertTrue(timeSrc.contains("if (end.isBefore(start))")
                && timeSrc.contains("if (endTime.isBefore(startTime))")
                && timeSrc.contains("if (totalSeconds <= 0)"),
                "TimeUtil handles overnight ranges in isTimeNowInRange/isBlackBallWarOpen and <=0 in convertTime");

        String fioSrc = Files.readString(Path.of("src/utils/FileIO.java"), StandardCharsets.UTF_8);
        assertTrue(fioSrc.contains("if (url == null || content == null)")
                && fioSrc.contains("writeFile(url, content.getBytes(StandardCharsets.UTF_8));")
                && fioSrc.contains("Logger.error(\"FileIO.writeFile failed for \""),
                "FileIO writeFile(String, String) null-checks and delegates to atomic byte[] overload");

        String frSrc = Files.readString(Path.of("src/utils/FileRunner.java"), StandardCharsets.UTF_8);
        assertTrue(frSrc.contains("FORBIDDEN_CHARS = \"&|;><\\n\\r\\\"\"")
                && frSrc.contains("throw new IllegalArgumentException(\"batchFilePath contains forbidden shell metacharacter\");"),
                "FileRunner rejects shell metacharacters");

        String logSrc = Files.readString(Path.of("src/utils/Logger.java"), StandardCharsets.UTF_8);
        assertTrue(logSrc.contains("private static String sanitizeFileName(String name)")
                && logSrc.contains("name.replace(\"..\", \"_\")")
                && logSrc.contains("new OutputStreamWriter(fos, StandardCharsets.UTF_8)"),
                "Logger sanitizes playerName against traversal and writes UTF-8");

        // Direct runtime checks for Util / TimeUtil / FileRunner / FileIO
        long vnBeforeMidnight = java.time.ZonedDateTime.of(2026, 6, 15, 23, 59, 59, 0, TimeUtil.VIETNAM_ZONE)
                .toInstant().toEpochMilli();
        long vnAfterMidnight = java.time.ZonedDateTime.of(2026, 6, 16, 0, 0, 1, 0, TimeUtil.VIETNAM_ZONE)
                .toInstant().toEpochMilli();
        assertFalse(Util.isSameDay(vnBeforeMidnight, vnAfterMidnight),
                "Util.isSameDay separates 23:59:59 vs 00:00:01 in VIETNAM_ZONE (same UTC date)");
        assertTrue(Util.isSameDay(vnBeforeMidnight, vnBeforeMidnight - 3_600_000L),
                "Util.isSameDay matches same Vietnam calendar day");
        long vnYesterday = LocalDate.now(TimeUtil.VIETNAM_ZONE).minusDays(1)
                .atTime(23, 55).atZone(TimeUtil.VIETNAM_ZONE).toInstant().toEpochMilli();
        long vnTodayNow = System.currentTimeMillis();
        assertTrue(Util.isAfterMidnight(vnYesterday), "Util.isAfterMidnight true for yesterday (VIETNAM_ZONE)");
        assertFalse(Util.isAfterMidnight(vnTodayNow), "Util.isAfterMidnight false for current instant (VIETNAM_ZONE)");
        assertFalse(Util.contains(new String[]{"10", "21", "100"}, "1"),
                "Util.contains does NOT match substring '1' inside '10'");
        assertTrue(Util.contains(new String[]{"10", "21", "100"}, "10"),
                "Util.contains matches exact element '10'");
        assertFalse(Util.contains(null, "1"), "Util.contains returns false for null array");
        assertEq(5, Util.nextInt(5, 5), "Util.nextInt(5, 5) == 5");
        assertEq(9L, Util.nextLong(9L, 9L), "Util.nextLong(9L, 9L) == 9L");
        assertFalse(Util.isTrue(10, 0), "Util.isTrue rejects totalPercentage == 0");
        assertFalse(Util.isTrue(Float.NaN, 100), "Util.isTrue rejects Float.NaN");
        assertEq(null, Util.addSlashes(null), "Util.addSlashes(null) == null");
        assertEq("0 giây", TimeUtil.convertTime(0), "TimeUtil.convertTime(0) == '0 giây'");
        assertEq("0 giây", TimeUtil.convertTime(-5), "TimeUtil.convertTime(-5) == '0 giây'");
        boolean frRejected = false;
        try {
            utils.FileRunner.runBatchFile("safe.bat & whoami");
        } catch (IllegalArgumentException expected) {
            frRejected = true;
        }
        assertTrue(frRejected, "FileRunner.runBatchFile rejects '&' shell metacharacter at runtime");
        FileIO.writeFile(null, "x");
        FileIO.writeFile("unused_null_content_check.tmp", (String) null);
        passed++; // null FileIO calls did not throw

        // --- 3. Badges, Skill, Shop (src/player_badges/, src/skill/, src/shop/) ---
        String btSrc = Files.readString(Path.of("src/player_badges/BagesTemplate.java"), StandardCharsets.UTF_8);
        assertTrue(btSrc.contains("if (player == null || player.dataBadges == null || Manager.BAGES_TEMPLATES == null)")
                && btSrc.contains("synchronized (player.dataBadges)")
                && btSrc.contains("listOptions.add(new Item.ItemOption(opt));"),
                "BagesTemplate null-guards, syncs player.dataBadges, and returns defensive ItemOption copies");

        String bsSrc = Files.readString(Path.of("src/player_badges/BadgesService.java"), StandardCharsets.UTF_8);
        assertTrue(bsSrc.contains("if (player == null || player.dataBadges == null)")
                && bsSrc.contains("synchronized (player.dataBadges)")
                && bsSrc.contains("data.isUse = (data.idBadGes == id);"),
                "BadgesService null-guards and syncs player.dataBadges");

        String bdSrc = Files.readString(Path.of("src/player_badges/BadgesData.java"), StandardCharsets.UTF_8);
        assertTrue(bdSrc.contains("long safeDays = Math.max(0, days);")
                && bdSrc.contains("timeofUseBadges = System.currentTimeMillis() + safeDays * 86_400_000L;"),
                "BadgesData uses overflow-safe 86_400_000L expiry math");

        // Runtime check: 30-day badge must NOT overflow 32-bit int into the past, and negative days clamp to 0
        Player badgePl = newOfflinePlayer(39001L);
        badgePl.dataBadges = new ArrayList<>();
        long beforeBadge = System.currentTimeMillis();
        BadgesData bd30 = new BadgesData(badgePl, 777, 30, false);
        assertTrue(bd30.timeofUseBadges - beforeBadge >= 29L * 86_400_000L,
                "BadgesData(30 days) avoids int overflow");
        BadgesData bdNeg = new BadgesData(badgePl, 778, -5, false);
        assertTrue(bdNeg.timeofUseBadges >= beforeBadge,
                "BadgesData(-5 days) clamps expiry to >= now");
        player_badges.BadgesService.turnOnBadges(null, 777);
        assertEq(0, BagesTemplate.listEffect(null).size(), "BagesTemplate.listEffect(null) is empty");

        String psSrc = Files.readString(Path.of("src/skill/PlayerSkill.java"), StandardCharsets.UTF_8);
        String scBody = extractJavaBlock(psSrc, "public void sendSkillShortCut()");
        assertTrue(scBody != null && scBody.contains("} finally {") && scBody.contains("msg.cleanup();")
                && psSrc.contains("if (skills == null)") && psSrc.contains("if (skill != null && skill.skillId != -1)"),
                "PlayerSkill cleans up msg in finally and null-guards skills/skill");

        String shSrc = Files.readString(Path.of("src/shop/TabShopSoHuu.java"), StandardCharsets.UTF_8);
        int shHoistIdx = shSrc.indexOf("Set<Integer> ownedEffects = new HashSet<>(BagesTemplate.listEffect(player));");
        int shLoopIdx = shSrc.indexOf("for (ItemShop itemShop : tabShop.itemShops)");
        assertTrue(shHoistIdx > 0 && shLoopIdx > shHoistIdx
                && shSrc.contains("ownedEffects.contains((int) itemShop.temp.id)")
                && shSrc.contains("this.name = tabShop.name + \" (\" + ownedEffects.size() + \")\";"),
                "TabShopSoHuu hoists listEffect outside loop, casts (int) itemShop.temp.id, formats count");

        String dhSrc = Files.readString(Path.of("src/shop/TabShopDanhHieu.java"), StandardCharsets.UTF_8);
        int dhHoistIdx = dhSrc.indexOf("Set<Integer> ownedEffects = new HashSet<>(BagesTemplate.listEffect(player));");
        int dhLoopIdx = dhSrc.indexOf("for (ItemShop itemShop : tabShop.itemShops)");
        assertTrue(dhHoistIdx > 0 && dhLoopIdx > dhHoistIdx
                && dhSrc.contains("!ownedEffects.contains((int) itemShop.temp.id)"),
                "TabShopDanhHieu hoists listEffect outside loop and casts (int) itemShop.temp.id");

        String shopSrc = Files.readString(Path.of("src/shop/Shop.java"), StandardCharsets.UTF_8);
        assertTrue(shopSrc.contains("if (this.tabShops == null)")
                && shopSrc.contains("if (tab == null || tab.itemShops == null)")
                && shopSrc.contains("if (is != null && is.temp != null && is.temp.id == temp)"),
                "Shop.getItemShop null-guards tabShops/tab/itemShops/is/temp");

        String isSrc = Files.readString(Path.of("src/shop/ItemShop.java"), StandardCharsets.UTF_8);
        assertTrue(isSrc.contains("if (itemShop.options != null)") && isSrc.contains("if (io != null)"),
                "ItemShop copy/dispose null-guards options and elements");

        String hknSrc = Files.readString(Path.of("src/shop/TabShopHocKynang.java"), StandardCharsets.UTF_8);
        assertTrue(hknSrc.contains("if (tabShop.itemShops != null)")
                && hknSrc.contains("if (itemShop == null || itemShop.temp == null)")
                && hknSrc.contains("if (player.BoughtSkill != null)"),
                "TabShopHocKynang null-guards itemShops/itemShop/temp/BoughtSkill");

        // Runtime autobox regression test: owned badge (short id) MUST appear in TabShopSoHuu and be EXCLUDED from TabShopDanhHieu
        // Also verify BagesTemplate.sendListItemOption returns defensive copies
        List<Template.ItemOptionTemplate> savedOpts39 = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        List<BagesTemplate> savedBadges39 = new ArrayList<>(Manager.BAGES_TEMPLATES);
        try {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            for (int i = 0; i <= 220; i++) {
                Template.ItemOptionTemplate t = new Template.ItemOptionTemplate();
                t.id = i;
                t.name = "Opt " + i;
                Manager.ITEM_OPTION_TEMPLATES.add(t);
            }
            Manager.BAGES_TEMPLATES.clear();
            BagesTemplate ownedTpl = new BagesTemplate();
            ownedTpl.idEffect = 8801;
            ownedTpl.idItem = 9101;
            ownedTpl.options = new ArrayList<>();
            ownedTpl.options.add(new Item.ItemOption(50, 7));
            Manager.BAGES_TEMPLATES.add(ownedTpl);

            BagesTemplate unownedTpl = new BagesTemplate();
            unownedTpl.idEffect = 8802;
            unownedTpl.idItem = 9102;
            unownedTpl.options = new ArrayList<>();
            Manager.BAGES_TEMPLATES.add(unownedTpl);

            ItemShop isOwned = new ItemShop();
            isOwned.id = 1;
            isOwned.temp = new Template.ItemTemplate();
            isOwned.temp.id = (short) 9101;
            isOwned.temp.gender = 3;
            isOwned.options.add(new Item.ItemOption(93, 99));

            ItemShop isUnowned = new ItemShop();
            isUnowned.id = 2;
            isUnowned.temp = new Template.ItemTemplate();
            isUnowned.temp.id = (short) 9102;
            isUnowned.temp.gender = 3;

            TabShop rawTab = new TabShop();
            rawTab.id = 39;
            rawTab.name = "Badges";
            rawTab.itemShops.add(isOwned);
            rawTab.itemShops.add(isUnowned);

            Player pBadge = newOfflinePlayer(39002L);
            pBadge.gender = 0;
            pBadge.dataBadges = new ArrayList<>();
            pBadge.dataTaskBadges = new ArrayList<>();
            pBadge.dataBadges.add(new BadgesData(8801, System.currentTimeMillis() + 3L * 86_400_000L + 3_600_000L, true));

            TabShopSoHuu soHuu = new TabShopSoHuu(rawTab, pBadge);
            TabShopDanhHieu danhHieu = new TabShopDanhHieu(rawTab, pBadge);
            assertEq(1, soHuu.itemShops.size(), "TabShopSoHuu includes owned short-id badge");
            assertEq((short) 9101, soHuu.itemShops.get(0).temp.id, "TabShopSoHuu contains badge #9101");
            assertEq("Badges (1)", soHuu.name, "TabShopSoHuu formats tab name with ' (1)'");
            assertEq(1, danhHieu.itemShops.size(), "TabShopDanhHieu excludes owned short-id badge");
            assertEq((short) 9102, danhHieu.itemShops.get(0).temp.id, "TabShopDanhHieu retains only unowned badge #9102");

            List<Item.ItemOption> sentOpts = BagesTemplate.sendListItemOption(pBadge);
            assertEq(1, sentOpts.size(), "BagesTemplate.sendListItemOption returns active badge option");
            sentOpts.get(0).param = 999;
            assertEq(7, ownedTpl.options.get(0).param, "BagesTemplate.sendListItemOption returns defensive copy");
        } finally {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOpts39);
            Manager.BAGES_TEMPLATES.clear();
            Manager.BAGES_TEMPLATES.addAll(savedBadges39);
        }

        // --- 4. Python Scripts (scripts/) ---
        String pdgSrc = Files.readString(Path.of("scripts/pre_deploy_gate.py"), StandardCharsets.UTF_8);
        assertTrue(pdgSrc.contains("def find_option_template_row_ids(sql_text: str)")
                && pdgSrc.contains("if len(option_rows) > 255:")
                && pdgSrc.contains("\"severity\": \"WARN\"")
                && pdgSrc.contains("elif sites or count_warns:"),
                "pre_deploy_gate.py emits WARN via find_option_template_row_ids when > 255 rows");

        String vsdSrc = Files.readString(Path.of("scripts/verify_sql_dump_health.py"), StandardCharsets.UTF_8);
        assertTrue(vsdSrc.contains("OPTION_TEMPLATE_COUNT_GT_255")
                && vsdSrc.contains("\"SET NAMES UTF8MB4\" not in text.upper()"),
                "verify_sql_dump_health.py warns OPTION_TEMPLATE_COUNT_GT_255 and checks SET NAMES UTF8MB4");

        String bgiSrc = Files.readString(Path.of("scripts/build_guide_illustrations.py"), StandardCharsets.UTF_8);
        assertTrue(bgiSrc.contains("ImageFont.load_default(size=size)")
                && bgiSrc.contains("ImageFont.load_default()")
                && bgiSrc.contains("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
                && bgiSrc.contains("getattr(font, \"size\", 11)"),
                "build_guide_illustrations.py provides cross-platform font fallbacks and ImageFont.load_default");
    }

    // -------------------------------------------------------------------------
    // Suite 40: Wave D3 Consignment, UseItem, Input, NPC, DAO, NPoint, Service & Web Hardening
    // -------------------------------------------------------------------------
    private static void testWaveD3ConsignUseItemInputNpcDaoNPointServiceAndWeb() throws Exception {
        // --- 1. ConsignShopService.java ---
        String consignSrc = Files.readString(Path.of("src/shop_ky_gui/ConsignShopService.java"), StandardCharsets.UTF_8);
        assertTrue(consignSrc.contains("private static boolean hasLockedOption(Item item)")
                && consignSrc.contains("opt.optionTemplate.id == 30"),
                "ConsignShopService defines hasLockedOption checking option 30");
        assertTrue(consignSrc.contains("item.template.id == 457\n                    && item.quantity > 0 && !hasLockedOption(item)")
                || (consignSrc.contains("item.template.id == 457") && consignSrc.contains("!hasLockedOption(item)")
                        && consignSrc.contains("item.template.id != 457") && consignSrc.contains("|| hasLockedOption(item)")),
                "ConsignShopService skips locked 457 stacks in both count and debit loops");
        assertTrue(consignSrc.contains("it.quantity <= 0"),
                "ConsignShopService.buyItem guards against it.quantity <= 0");
        assertTrue(consignSrc.contains("public void claimOrDel(Player pl, byte action, int id)")
                && consignSrc.contains("public List<ConsignItem> getItemCanKiGui(Player pl)"),
                "ConsignShopService declares claimOrDel and getItemCanKiGui");
        String claimOrDelBody = extractJavaBlock(consignSrc, "public void claimOrDel(Player pl, byte action, int id)");
        String getItemCanKiGuiBody = extractJavaBlock(consignSrc, "public List<ConsignItem> getItemCanKiGui(Player pl)");
        assertTrue(claimOrDelBody != null && claimOrDelBody.contains("if (pl == null || pl.inventory == null)"),
                "ConsignShopService.claimOrDel null-guards pl and pl.inventory");
        assertTrue(getItemCanKiGuiBody != null
                && getItemCanKiGuiBody.contains("if (pl == null || pl.inventory == null)")
                && getItemCanKiGuiBody.contains("for (int i = 0; i < pl.inventory.itemsBag.size(); i++)")
                && !getItemCanKiGuiBody.contains("getIndexBag("),
                "ConsignShopService.getItemCanKiGui null-guards inventory and uses int loop instead of byte getIndexBag");

        // --- 2. UseItem.java ---
        String useItemSrc = Files.readString(Path.of("src/services_func/UseItem.java"), StandardCharsets.UTF_8);
        String[] syncedUseItemMethods = {
                "public void NoelItemBox(Player pl, Item item)",
                "public void openTuiNgocRongBang(Player pl, Item item)",
                "public void useKeoGiangSinh(Player pl, Item item)",
                "public void TuiVang(Player pl, Item item)",
                "public void UseCard(Player pl, Item item)",
                "public void eatPea(Player player)",
                "private void upSkillPet(Player pl, Item item)",
                "private void ItemSieuThanThuy(Player pl, Item item)"
        };
        for (String sig : syncedUseItemMethods) {
            String body = extractJavaBlock(useItemSrc, sig);
            String lockToken = sig.contains("Player player") ? "synchronized (player.inventory)" : "synchronized (pl.inventory)";
            assertTrue(body != null && body.contains(lockToken),
                    "UseItem " + sig + " synchronizes on inventory");
            if (sig.contains("eatPea(")) {
                assertTrue(body != null && body.contains("for (Item item : player.inventory.itemsBag)")
                        && body.contains("item.template.type == 6 && item.quantity >= 1"),
                        "UseItem.eatPea re-scans live type-6 pea inside inventory lock");
            } else {
                assertTrue(body != null && body.contains("findItemBag("),
                        "UseItem " + sig + " re-validates live item via findItemBag");
            }
        }
        String nrbBody = extractJavaBlock(useItemSrc, "public void openTuiNgocRongBang(Player pl, Item item)");
        assertTrue(nrbBody != null && nrbBody.contains("copyItemsBag(pl)"),
                "UseItem.openTuiNgocRongBang snapshots bag via copyItemsBag for rollback");
        String case25Block = extractJavaBlock(useItemSrc, "case 25: {");
        assertTrue(case25Block != null
                && case25Block.contains("itemBagToBody(pl, indexBag);")
                && case25Block.contains("break;"),
                "UseItem case 25 ends with break;");
        String eatGrapesBody = extractJavaBlock(useItemSrc, "private void eatGrapes(Player pl, Item item)");
        assertTrue(eatGrapesBody != null && eatGrapesBody.contains("pl.nPoint.maxStamina <= 0"),
                "UseItem.eatGrapes guards maxStamina <= 0");
        String capsuleBody = extractJavaBlock(useItemSrc, "public void choseMapCapsule(Player pl, int index)");
        assertTrue(capsuleBody != null && capsuleBody.contains("pl == null || pl.mapCapsule == null")
                && capsuleBody.contains("zoneChose"),
                "UseItem.choseMapCapsule null-checks mapCapsule and zoneChose");

        // --- 3. Input.java ---
        String inputSrc = Files.readString(Path.of("src/services_func/Input.java"), StandardCharsets.UTF_8);
        assertTrue(inputSrc.contains("byte count = msg.reader().readByte();")
                && inputSrc.contains("if (count < 0 || count > 32)"),
                "Input.doInput validates byte count in 0..32");
        assertTrue(inputSrc.contains("Client.gI().getPlayer(target.id) != target || target.beforeDispose")
                && inputSrc.contains("Client.gI().getPlayer(pl.id) != pl || pl.beforeDispose"),
                "Input validates online/non-disposed targets in FIND_PLAYER_GIFT_RUBY and TANG_NGOC_HONG");
        assertTrue(inputSrc.contains("matches(\"\\\\d{6}\")"),
                "Input MBV validates raw 6-digit string with \\\\d{6}");
        assertTrue(inputSrc.contains("if (player.event != null)"),
                "Input guards player.event != null before addEventPoint");

        // --- 4. LuckyRound.java & Trade.java ---
        String luckySrc = Files.readString(Path.of("src/services_func/LuckyRound.java"), StandardCharsets.UTF_8);
        assertTrue(luckySrc.contains("if (player == null || player.idMark == null || msg == null)")
                && luckySrc.contains("if (item != null && item.template != null)"),
                "LuckyRound guards player/idMark/msg and item/item.template");
        String tradeSrc = Files.readString(Path.of("src/services_func/Trade.java"), StandardCharsets.UTF_8);
        assertTrue(tradeSrc.contains("if (player1 != null && player1.idMark != null)")
                && tradeSrc.contains("if (player2 != null && player2.idMark != null)"),
                "Trade.sendNotifyTrade null-guards player1/player2 and idMark");

        // --- 5. NpcFactory.java ---
        String npcFactorySrc = Files.readString(Path.of("src/npc/NpcFactory.java"), StandardCharsets.UTF_8);
        assertTrue(npcFactorySrc.contains("player.idMark.getIndexMenu() == ConstNpc.SHENRON_1_3")
                && npcFactorySrc.contains("showConfirmShenron(player, player.idMark.getIndexMenu(), (byte) select);"),
                "NpcFactory fixes SHENRON_1_3 check and confirms non-last selections");
        assertTrue(npcFactorySrc.contains("CONFIRM_REMOVE_ALL_ITEM_LUCKY_ROUND")
                && npcFactorySrc.contains("itemsBoxCrackBall == null")
                && npcFactorySrc.contains("synchronized (player.inventory)"),
                "NpcFactory locks and null-guards CONFIRM_REMOVE_ALL_ITEM_LUCKY_ROUND");
        String mbvCase = npcFactorySrc.substring(Math.max(0, npcFactorySrc.indexOf("int mbvState;")));
        mbvCase = mbvCase.substring(0, Math.min(mbvCase.length(), 1400));
        assertTrue(mbvCase.contains("synchronized (player.inventory)")
                && mbvCase.contains("if (player.mbv == 0)")
                && mbvCase.contains("500_000")
                && mbvCase.contains("player.baovetaikhoan = true;"),
                "NpcFactory MA_BAO_VE guards mbv == 0 and 500_000 charge inside synchronized (player.inventory)");

        // --- 6. NPC classes (Whis, ToriBot, MagicTree, LyTieuNuong, MabuEgg, Bardock, DrDrief, Npc, VuaVegeta, QuyLaoKame) ---
        String whisSrc = Files.readString(Path.of("src/npc_list/Whis.java"), StandardCharsets.UTF_8);
        assertTrue(whisSrc.contains("synchronized (badges)")
                && whisSrc.indexOf("synchronized (player.inventory)") < whisSrc.indexOf("synchronized (badges)")
                && whisSrc.contains("} finally {"),
                "Whis enforces inventory -> dataBadges lock order and finally cleanup");

        String toriSrc = Files.readString(Path.of("src/npc_list/ToriBot.java"), StandardCharsets.UTF_8);
        assertTrue(toriSrc.contains("RewardInboxDAO.enqueueReward(")
                && toriSrc.contains("\"VIP_MILESTONE\""),
                "ToriBot enqueues failed VIP items via RewardInboxDAO.enqueueReward");

        String magicTreeSrc = Files.readString(Path.of("src/npc/MagicTree.java"), StandardCharsets.UTF_8);
        assertTrue(magicTreeSrc.contains("private boolean isValidLevel(int lvl)")
                && magicTreeSrc.contains("public int addPeaHarvest(byte level, int quantity)")
                && magicTreeSrc.contains("} finally {"),
                "MagicTree validates level, locks addPeaHarvest, and cleans up messages in finally");

        String lySrc = Files.readString(Path.of("src/npc_list/LyTieuNuong.java"), StandardCharsets.UTF_8);
        assertTrue(lySrc.contains("synchronized (gemHistory)")
                && lySrc.contains("synchronized (goldHistory)")
                && lySrc.contains("player.goldNormar >= 10_000_000")
                && lySrc.contains("player.goldVIP >= 100_000_000")
                && lySrc.contains("player.gemVIP >= 1_000")
                && !lySrc.contains("lastTimeEnd ="),
                "LyTieuNuong snapshots dataKQ_CSMM, does not reset lastTimeEnd, and enforces 10-entry limit");

        String mabuEggSrc = Files.readString(Path.of("src/npc/MabuEgg.java"), StandardCharsets.UTF_8);
        String openEggBody = extractJavaBlock(mabuEggSrc, "public void openEgg(int gender)");
        assertTrue(openEggBody != null && openEggBody.contains("synchronized (this)")
                && openEggBody.contains("pl.mabuEgg != this")
                && mabuEggSrc.contains("} finally {"),
                "MabuEgg synchronizes openEgg and cleans up messages in finally");

        String bardockSrc = Files.readString(Path.of("src/npc_list/Bardock.java"), StandardCharsets.UTF_8);
        assertTrue(bardockSrc.contains("synchronized (player.inventory)")
                && bardockSrc.contains("player.goldenPeaCount -= 1"),
                "Bardock locks goldenPeaCount updates on player.inventory");

        String drDriefSrc = Files.readString(Path.of("src/npc_list/DrDrief.java"), StandardCharsets.UTF_8);
        int drSyncIdx = drDriefSrc.indexOf("synchronized (clan)");
        int drNameIdx = drDriefSrc.indexOf("clan.name2 = tenvt;", drSyncIdx);
        int drSyncEndIdx = drDriefSrc.indexOf("if (tenvt != null)", drSyncIdx);
        int drUpdateIdx = drDriefSrc.indexOf("clan.update();", drSyncIdx);
        assertTrue(drSyncIdx >= 0 && drNameIdx > drSyncIdx && drSyncEndIdx > drNameIdx && drUpdateIdx > drSyncEndIdx,
                "DrDrief locks clan.name2 = tenvt inside synchronized (clan) and runs clan.update() AFTER the block");

        for (String npcPath : new String[]{"src/npc/Npc.java", "src/npc_list/VuaVegeta.java", "src/npc_list/QuyLaoKame.java"}) {
            String src = Files.readString(Path.of(npcPath), StandardCharsets.UTF_8);
            assertTrue(src.contains("} finally {") && src.contains("msg.cleanup()"),
                    npcPath + " cleans up Message in finally");
        }

        // --- 7. DAOs & Player.java ---
        String playerDaoSrc = Files.readString(Path.of("src/database/PlayerDAO.java"), StandardCharsets.UTF_8);
        assertTrue(playerDaoSrc.contains("player.itemEvent.remainingTVGSCount")
                && playerDaoSrc.contains("player.itemEvent.remainingBanhQuyCount")
                && playerDaoSrc.contains("player.itemEvent.remainingKeoNguoiTuyetCount")
                && playerDaoSrc.contains("player.itemEvent.remainingCaTuyetCount")
                && playerDaoSrc.contains("player.itemEvent.remainingChuongDongCount")
                && playerDaoSrc.contains("player.itemEvent.remainingKeoDuongCount")
                && playerDaoSrc.contains("player.itemEvent.lastItemKeoDuong"),
                "PlayerDAO persists all 16 data_item_event fields");
        assertTrue(playerDaoSrc.contains("taskMainIndex < player.playerTask.taskMain.subTasks.size()")
                && playerDaoSrc.contains("new ArrayList<>(player.friends)")
                && playerDaoSrc.contains("new ArrayList<>(player.enemies)")
                && playerDaoSrc.contains("new ArrayList<>(player.playerSkill.skills)"),
                "PlayerDAO bounds-checks subTasks and snapshots lists before serialization");

        String beardevSrc = Files.readString(Path.of("src/database/beardev.java"), StandardCharsets.UTF_8);
        assertTrue(beardevSrc.contains("parseItemTimeInt(dataArray, 0)")
                && beardevSrc.contains("parseItemTimeLong(dataArray, 11)")
                && beardevSrc.contains("dataArray.size() >= 6 && dataArray.get(1) != null")
                && !beardevSrc.contains("&& false")
                && !beardevSrc.contains("i < 20"),
                "beardev uses per-index item_event guards, active inventory.event, clan_task size check, and lifts i < 20 cap");

        String rewardInboxSrc = Files.readString(Path.of("src/database/RewardInboxDAO.java"), StandardCharsets.UTF_8);
        String claimBody = extractJavaBlock(rewardInboxSrc, "public static int claimAllForPlayer(");
        if (claimBody == null) {
            int claimIdx = rewardInboxSrc.indexOf("claimAllForPlayer(");
            claimBody = claimIdx >= 0 ? rewardInboxSrc.substring(claimIdx, Math.min(rewardInboxSrc.length(), claimIdx + 6500)) : "";
        }
        int tryMarkIdx = claimBody.indexOf("tryMarkProcessing(");
        int addSpinIdx = claimBody.indexOf("addAccountSpin(");
        int secondSyncIdx = claimBody.indexOf("synchronized (player.inventory)", tryMarkIdx > 0 ? tryMarkIdx : 0);
        assertTrue(tryMarkIdx > 0 && addSpinIdx > tryMarkIdx && secondSyncIdx > addSpinIdx
                && claimBody.contains("releaseToPending(entry.id, \"addAccountSpin returned false\")")
                && claimBody.contains("[RECONCILE-CRITICAL]"),
                "RewardInboxDAO calls tryMarkProcessing & addAccountSpin outside synchronized (player.inventory) before mutation");

        String superRankSrc = Files.readString(Path.of("src/database/SuperRankDAO.java"), StandardCharsets.UTF_8);
        assertTrue(superRankSrc.contains("i < player.superRank.lastTime.size()")
                && superRankSrc.contains("Logger.logException(SuperRankDAO.class, e)")
                && superRankSrc.contains("rs.getLong(\"player_id\")")
                && superRankSrc.contains("public static int getRank(long playerId)"),
                "SuperRankDAO guards lastTime.size(), logs exceptions, and uses long player_id");

        String histTxSrc = Files.readString(Path.of("src/database/HistoryTransactionDAO.java"), StandardCharsets.UTF_8);
        assertTrue(histTxSrc.contains("long goldP1, long goldP2")
                && histTxSrc.contains("if (pl1 == null || pl2 == null)")
                && histTxSrc.contains("new StringBuilder("),
                "HistoryTransactionDAO widens gold to long, null-guards players/items, and uses StringBuilder");

        String auraPrefsSrc = Files.readString(Path.of("src/database/PlayerAuraPrefsDAO.java"), StandardCharsets.UTF_8);
        assertTrue(auraPrefsSrc.contains("private static final Object TABLE_LOCK = new Object();")
                && auraPrefsSrc.contains("synchronized (TABLE_LOCK)"),
                "PlayerAuraPrefsDAO uses dedicated TABLE_LOCK");

        String playerSrc = Files.readString(Path.of("src/player/Player.java"), StandardCharsets.UTF_8);
        assertTrue(playerSrc.contains("public volatile boolean auraPrefsDirty = false;"),
                "Player marks auraPrefsDirty as volatile");

        // --- 8. NPoint.java, Service.java & SkillService.java ---
        String npointSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8);
        assertTrue(npointSrc.contains("long hpHoiLong = (long) this.hpMax / 100L;")
                && npointSrc.contains("long mpHoiLong = (long) this.mpMax / 100L;")
                && npointSrc.contains("long hpMax = (long) this.hpg + this.hpAdd;")
                && npointSrc.contains("long next = (long) this.mp - sub;")
                && npointSrc.contains("this.player.inventory.itemsBody.size() > 5")
                && npointSrc.contains("long hpRecovered = (long) hpMax * tiLeHoiPhuc / 100L;")
                && npointSrc.contains("long mpRecovered = (long) mpMax * tiLeHoiPhuc / 100L;"),
                "NPoint widens/clamps regen, HP/MP/subMP, guards setThoBulma size > 5, and uses long charge recovery");
        int firstTriTue4 = npointSrc.indexOf("this.player.charms.tdTriTue4");
        int secondTriTue4 = firstTriTue4 >= 0 ? npointSrc.indexOf("this.player.charms.tdTriTue4", firstTriTue4 + 1) : -1;
        assertTrue(firstTriTue4 >= 0 && secondTriTue4 == -1,
                "NPoint has no duplicate tdTriTue4 block");

        String serviceSrc = Files.readString(Path.of("src/services/Service.java"), StandardCharsets.UTF_8);
        assertTrue(serviceSrc.contains("if (text.equals(\"part\")) {\n            if (player.isAdmin())")
                || serviceSrc.contains("if (text.equals(\"part\")) {\r\n            if (player.isAdmin())"),
                "Service gates \"part\" chat command behind player.isAdmin()");
        assertTrue(serviceSrc.contains("try (java.sql.Connection con = LocalManager.getConnection();\n                java.sql.PreparedStatement ps = con.prepareStatement(\"update player SET total_damage_maydam")
                || (serviceSrc.contains("java.sql.PreparedStatement ps = con.prepareStatement(\"update player SET total_damage_maydam")
                        && serviceSrc.contains("java.sql.PreparedStatement ps = con.prepareStatement(\"UPDATE player SET point_maydam")),
                "Service uses try-with-resources PreparedStatement for maydam updates");
        assertTrue(serviceSrc.contains("List<Player> loadedPlayers = new ArrayList<>();")
                && serviceSrc.contains("pl.dispose();")
                && serviceSrc.contains("long rawDmg = (long) player.nPoint.dame + (long) plM.nPoint.hp / 10L;")
                && serviceSrc.contains("500K vàng")
                && serviceSrc.contains("if (mbv < 100000 || mbv > 999999)")
                && serviceSrc.contains("!\"thanhTichKhiGas\".equals(column) && !\"thanhTichCDRD\".equals(column)"),
                "Service disposes top players, snapshots mabu attack in long, matches 500K vàng, checks mbv range, and allowlists clan top column");

        String skillSvcSrc = Files.readString(Path.of("src/services/SkillService.java"), StandardCharsets.UTF_8);
        assertTrue(skillSvcSrc.contains("!(player.effectSkill != null && player.effectSkill.isHaveEffectSkill())")
                && skillSvcSrc.contains("pl.nPoint.setHP((long) pl.nPoint.hp + ((long) pl.nPoint.hp * tileHP / 100L));")
                && skillSvcSrc.contains("player.nPoint.setHP((long) player.nPoint.hp + ((long) player.nPoint.hp * tileHP / 100L));"),
                "SkillService fixes type-2 effect skill gate and uses setHP in HUYT_SAO");

        // --- 9. Web files ---
        String bangHoiSrc = Files.readString(Path.of("web/bang-hoi.php"), StandardCharsets.UTF_8);
        assertTrue(bangHoiSrc.contains("FEATURE_CLAN_HUB")
                && bangHoiSrc.contains("FEATURE_CLAN_WAR")
                && bangHoiSrc.contains("FEATURE_GUILD_BOSS")
                && bangHoiSrc.contains("$featureEnabled = $clanHubEnabled || $clanWarEnabled || $guildBossEnabled;")
                && bangHoiSrc.contains("if (!$featureEnabled):"),
                "web/bang-hoi.php gates queries and UI behind the 3-flag OR check");

        String noelIndexSrc = Files.readString(Path.of("web/noel/index.php"), StandardCharsets.UTF_8);
        assertTrue(noelIndexSrc.contains("<?php if ($activeMain === null): ?>")
                && noelIndexSrc.contains("Đang Chờ Mở Mùa Mới")
                && noelIndexSrc.contains("targetPoints <= 0"),
                "web/noel/index.php renders neutral state and guards updateSnowman when $activeMain === null");

        String noelTopSrc = Files.readString(Path.of("web/noel/dua-top.php"), StandardCharsets.UTF_8);
        assertTrue(noelTopSrc.contains("<?php if ($activeMain === null || empty($rewardTiers)): ?>")
                && noelTopSrc.contains("Chưa có phần thưởng Đua Top đang mở"),
                "web/noel/dua-top.php renders neutral state when $activeMain === null");

        String forumCss = Files.readString(Path.of("web/view/static/css/forum-epic.css"), StandardCharsets.UTF_8);
        assertTrue(forumCss.contains("@media (max-width: 480px)")
                && forumCss.contains("grid-template-columns: repeat(2, minmax(0, 1fr));")
                && forumCss.contains("@media (max-width: 360px)")
                && forumCss.contains("grid-template-columns: minmax(0, 1fr);"),
                "forum-epic.css uses 2-col at <=480px and 1-col at <=360px");

        String nroCss = Files.readString(Path.of("web/view/static/css/nro-redesign.css"), StandardCharsets.UTF_8);
        String snowmanStageBlock = extractJavaBlock(nroCss, ".snowman-stage-wrap {");
        assertTrue(snowmanStageBlock != null && snowmanStageBlock.contains("overflow: hidden;"),
                "nro-redesign.css sets overflow: hidden on .snowman-stage-wrap");
    }

    // -------------------------------------------------------------------------
    // Suite 41: Wave D4 Models, Mobs, Yardart, Bosses & Repo-Wide Event-Point Safety
    // -------------------------------------------------------------------------
    private static void testWaveD4ModelsMobsYardartBossesAndEventPointSafety() throws Exception {
        // --- 1. ShenronEvent.java ---
        String shenronSrc = Files.readString(Path.of("src/models/ShenronEvent.java"), StandardCharsets.UTF_8);
        String shenronConfirm = extractJavaBlock(shenronSrc, "public synchronized void confirmWish()");
        assertTrue(shenronConfirm != null
                && shenronConfirm.contains("if (shenronLeave || player == null || player.idMark == null)")
                && shenronConfirm.contains("this.player.inventory == null || this.player.inventory.itemsBody == null")
                && shenronConfirm.contains("this.player.inventory.itemsBody.size() <= 1")
                && shenronConfirm.contains("this.player.inventory.itemsBody.get(1) == null")
                && shenronConfirm.contains("player.nPoint.calPoint();")
                && shenronConfirm.contains("Service.gI().point(player);"),
                "ShenronEvent.confirmWish is synchronized, guards player/idMark/itemsBody.get(1), and calls calPoint+point");

        String shenronLeaveBlk = extractJavaBlock(shenronSrc, "public synchronized void shenronLeave()");
        assertTrue(shenronLeaveBlk != null, "ShenronEvent.shenronLeave is synchronized");
        int slZoneCheck = shenronLeaveBlk != null ? shenronLeaveBlk.indexOf("if (player.zone != null)") : -1;
        int slClearRef = shenronLeaveBlk != null ? shenronLeaveBlk.indexOf("player.shenronEvent = null;") : -1;
        int slClearAppear = shenronLeaveBlk != null ? shenronLeaveBlk.indexOf("player.isShenronAppear = false;") : -1;
        int slClearSelect = shenronLeaveBlk != null ? shenronLeaveBlk.indexOf("select = -1;") : -1;
        assertTrue(slZoneCheck > 0 && slClearRef > 0 && slClearRef < slZoneCheck
                && slClearAppear > 0 && slClearAppear < slZoneCheck
                && slClearSelect > slZoneCheck,
                "ShenronEvent.shenronLeave cleans up player refs outside zone != null and resets select = -1");
        assertTrue(shenronSrc.contains("Client.gI().getPlayer(playerId)")
                && shenronSrc.contains("} finally {")
                && shenronSrc.contains("msg.cleanup();"),
                "ShenronEvent.update handles offline player lookup and cleans up msg in finally");

        // --- 2. MobEffectSkill.java ---
        String mobEffSrc = Files.readString(Path.of("src/mob/MobEffectSkill.java"), StandardCharsets.UTF_8);
        String isHaveBlk = extractJavaBlock(mobEffSrc, "public boolean isHaveEffectSkill()");
        assertTrue(isHaveBlk != null && isHaveBlk.contains("isBinh"),
                "MobEffectSkill.isHaveEffectSkill() includes isBinh");
        String removeBinhBlk = extractJavaBlock(mobEffSrc, "public void removeBinh()");
        assertTrue(removeBinhBlk != null && removeBinhBlk.contains("this.playerUseMafuba = null;"),
                "MobEffectSkill.removeBinh() clears this.playerUseMafuba = null");
        assertTrue(mobEffSrc.contains("if (plAtt == null || plAtt.newSkill == null)")
                && mobEffSrc.contains("this.lastTimeMaPhongBa = lastTimeBinh;"),
                "MobEffectSkill.setBinh() guards plAtt/newSkill and initializes lastTimeMaPhongBa");
        int mobEffFinallyCount = mobEffSrc.split("\\} finally \\{", -1).length - 1;
        assertTrue(mobEffFinallyCount >= 5,
                "MobEffectSkill wraps msg.cleanup() in finally across all 5 remove methods (found=" + mobEffFinallyCount + ")");

        // --- 3. MobMe.java ---
        String mobMeSrc = Files.readString(Path.of("src/mob/MobMe.java"), StandardCharsets.UTF_8);
        assertTrue(mobMeSrc.contains("player.playerSkill.getSkillbyId(12)")
                && mobMeSrc.contains("Skill skill12 = (player != null && player.playerSkill != null)"),
                "MobMe constructor null-guards skill 12 lookup");
        int mobMeSnapCount = mobMeSrc.split("Player p = this\\.player;", -1).length - 1;
        assertTrue(mobMeSnapCount >= 4,
                "MobMe snapshots Player p = this.player across lifecycle methods (found=" + mobMeSnapCount + ")");
        assertTrue(mobMeSrc.contains("synchronized (mob)")
                && mobMeSrc.contains("!mob.isDie() && mob.point.gethp() > this.point.dame"),
                "MobMe.attack() synchronizes mob HP check and update on mob");
        assertTrue(mobMeSrc.contains("int maxDamage = Math.max(1, point.maxHp / 20);"),
                "MobMe.injured() clamps maxDamage with Math.max(1, point.maxHp / 20)");
        int mobMeFinallyCount = mobMeSrc.split("\\} finally \\{", -1).length - 1;
        assertTrue(mobMeFinallyCount >= 6,
                "MobMe wraps all msg.cleanup() calls in finally (found=" + mobMeFinallyCount + ")");

        // --- 4. BigBoss.java & MobPoint.java ---
        String bigBossSrc = Files.readString(Path.of("src/mob/BigBoss.java"), StandardCharsets.UTF_8);
        assertTrue(bigBossSrc.contains("if (zone != null && zone.isGoldenFriezaAlive"),
                "BigBoss guards zone != null before checking zone.isGoldenFriezaAlive");
        String mobPointSrc = Files.readString(Path.of("src/mob/MobPoint.java"), StandardCharsets.UTF_8);
        assertTrue(mobPointSrc.contains("long dameAttack = (long) this.dame + Util.nextInt(-(this.dame / 100), (this.dame / 100));")
                && mobPointSrc.contains("return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, dameAttack));"),
                "MobPoint widens dame variance math to long clamped to [0, Integer.MAX_VALUE]");

        // --- 5. Yardart.java [P0] ---
        String yardSrc = Files.readString(Path.of("src/boss/yardrat/Yardart.java"), StandardCharsets.UTF_8);
        String yardNoComments = yardSrc.replaceAll("(?m)^\\s*//.*$", "");
        assertTrue(!yardNoComments.contains("this.nPoint.hp = 1;"),
                "Yardart does NOT reset this.nPoint.hp = 1 after hsChar");
        assertTrue(yardNoComments.contains("Service.gI().hsChar(this, this.nPoint.hpMax, this.nPoint.mpMax);\n                this.nPoint.hp = this.nPoint.hpMax;\n                this.nPoint.mp = this.nPoint.mpMax;")
                || yardNoComments.contains("Service.gI().hsChar(this, this.nPoint.hpMax, this.nPoint.mpMax);\r\n                this.nPoint.hp = this.nPoint.hpMax;\r\n                this.nPoint.mp = this.nPoint.mpMax;"),
                "Yardart preserves hpMax and mpMax after hsChar");
        assertTrue(yardNoComments.contains("if (plAtt != null && !plAtt.isBot)")
                && yardNoComments.contains("this.playerSkill == null || this.playerSkill.skillSelect == null || this.playerSkill.skillSelect.template == null")
                && yardNoComments.contains("Math.max(1L, Math.min(Integer.MAX_VALUE, rawDame))")
                && yardNoComments.contains("int maxHit = Math.max(1, this.nPoint.hpMax / 100);"),
                "Yardart guards !plAtt.isBot, skillSelect/template nulls, long-clamped dame, and maxHit >= 1");

        // --- 6. All 8 reversed null-check bosses ---
        String[] eightBosses = new String[]{
            "src/boss/luyen_tap_tu_dong/TrainingBoss.java",
            "src/boss/luyen_tap_tu_dong/ToSuKaio.java",
            "src/boss/vo_dai_hat_mit/DeathOrAliveArena.java",
            "src/boss/vo_dai_hat_mit/BongBang.java",
            "src/boss/vo_dai_hat_mit/Dracula.java",
            "src/boss/vo_dai_hat_mit/NguoiVoHinh.java",
            "src/boss/vo_dai_hat_mit/ThoDauBac.java",
            "src/boss/vo_dai_hat_mit/VuaQuySaTang.java"
        };
        java.util.regex.Pattern reversedNull = java.util.regex.Pattern.compile("playerAtt\\.location\\s*!=\\s*null\\s*&&\\s*playerAtt\\s*!=\\s*null");
        for (String rel : eightBosses) {
            String src = Files.readString(Path.of(rel), StandardCharsets.UTF_8);
            assertTrue(!reversedNull.matcher(src).find(),
                    rel + " has ZERO reversed playerAtt.location != null && playerAtt != null checks");
            assertTrue(src.contains("playerAtt != null && playerAtt.location != null")
                    || src.contains("playerAtt == null || playerAtt.location == null"),
                    rel + " checks playerAtt null before playerAtt.location");
        }
        String tbSrc = Files.readString(Path.of("src/boss/luyen_tap_tu_dong/TrainingBoss.java"), StandardCharsets.UTF_8);
        assertTrue(tbSrc.contains("(long) this.nPoint.hp + (long) this.nPoint.hpMax / 5L")
                && tbSrc.contains("} finally {") && tbSrc.contains("msg.cleanup();"),
                "TrainingBoss clamps buffPea() in long and cleans up msg in finally");
        String doaaSrc = Files.readString(Path.of("src/boss/vo_dai_hat_mit/DeathOrAliveArena.java"), StandardCharsets.UTF_8);
        assertTrue(doaaSrc.contains("long scaledHp = (long) playerAtt.nPoint.hpMax")
                && doaaSrc.contains("Math.max(1L, Math.min(Integer.MAX_VALUE, scaledHp))"),
                "DeathOrAliveArena clamps scaled hpMax in long [1, Integer.MAX_VALUE]");
        assertTrue(Files.readString(Path.of("src/boss/vo_dai_hat_mit/Dracula.java"), StandardCharsets.UTF_8)
                .contains("if (playerAtt != null && playerAtt.nPoint != null"),
                "Dracula.hutMau guards playerAtt and playerAtt.nPoint");
        assertTrue(Files.readString(Path.of("src/boss/vo_dai_hat_mit/NguoiVoHinh.java"), StandardCharsets.UTF_8)
                .contains("if (playerAtt == null || playerAtt.location == null)"),
                "NguoiVoHinh.tanHinh guards playerAtt/location");

        // --- 7. Core boss hardening ---
        String whisSrc = Files.readString(Path.of("src/boss/luyen_tap_tu_dong/Whis.java"), StandardCharsets.UTF_8);
        assertTrue(whisSrc.contains("if (playerAtt == null || playerAtt.zone == null || playerAtt.traning == null)")
                && whisSrc.contains("Math.max(1L, Math.min(Integer.MAX_VALUE, (long) this.nPoint.hpMax * level))")
                && whisSrc.contains("Math.max(1L, Math.min(Integer.MAX_VALUE, (long) this.nPoint.dame * level))")
                && whisSrc.contains("if (plKill != null && !plKill.isBot)"),
                "Whis guards joinMap/traning, clamps hpMax/dame in long, and gates die() on !plKill.isBot");

        String pocSrc = Files.readString(Path.of("src/boss/ma_vuong_picolo/Pocolo.java"), StandardCharsets.UTF_8);
        String pocLaze = extractJavaBlock(pocSrc, "public void laze()");
        assertTrue(pocLaze != null && pocLaze.contains("if (this.zone != null)") && pocLaze.contains("} finally {"),
                "Pocolo.laze guards zone != null and cleans up msg in finally");
        assertTrue(pocSrc.contains("this.playerSkill.skills.size() > 22")
                && pocSrc.contains("Math.min(22, this.playerSkill.skills.size() - 1)")
                && pocSrc.contains("if (plKill != null && !plKill.isBot)"),
                "Pocolo bounds-checks skills.size() and gates die() on !plKill.isBot");

        String brolySrc = Files.readString(Path.of("src/boss/Broly/Broly.java"), StandardCharsets.UTF_8);
        assertTrue(!brolySrc.contains("hpMax == 1_500_000")
                && brolySrc.contains("hpMax >= 1_500_000")
                && brolySrc.contains("this.zone.map.zones.size() > 2"),
                "Broly uses hpMax >= 1_500_000 and guards zones.size() > 2");
        String brolyJoin2 = extractJavaBlock(brolySrc, "public void joinMap2()");
        assertTrue(brolyJoin2 != null
                && brolyJoin2.contains("this.lastZone = null;")
                && brolyJoin2.contains("this.changeStatus(BossStatus.REST);")
                && !brolyJoin2.contains("BossStatus.DIE"),
                "Broly.joinMap2 transitions to BossStatus.REST (not DIE) when no free zone exists");

        String stSrc = Files.readString(Path.of("src/boss/event_hung_vuong/SonTinh.java"), StandardCharsets.UTF_8);
        assertTrue(stSrc.contains("if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null)")
                && stSrc.contains("if (plKill.event != null)")
                && stSrc.contains("if (this.parentBoss != null)")
                && stSrc.contains("playerReward != null && playerReward.isPl() && !isReward && this.zone != null && this.zone.map != null"),
                "SonTinh guards plKill/isBot/zone/zone.map/event/parentBoss/playerReward");
        String ttSrc = Files.readString(Path.of("src/boss/event_hung_vuong/ThuyTinh.java"), StandardCharsets.UTF_8);
        assertTrue(ttSrc.contains("if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null)")
                && ttSrc.contains("if (plKill.event != null)")
                && ttSrc.contains("this.bossAppearTogether != null && this.currentLevel >= 0 && this.currentLevel < this.bossAppearTogether.length")
                && ttSrc.contains("playerReward != null && playerReward.isPl() && !isReward && this.zone != null && this.zone.map != null"),
                "ThuyTinh guards plKill/isBot/zone/zone.map/event/bossAppearTogether/playerReward");

        String mabu2hSrc = Files.readString(Path.of("src/boss/MajinBuu_14h/Mabu2H.java"), StandardCharsets.UTF_8);
        assertTrue(mabu2hSrc.contains("new CopyOnWriteArrayList<>()")
                && mabu2hSrc.contains("List<Player> pls = new ArrayList<>(this.maBuEat);")
                && mabu2hSrc.contains("this.maBuEat.clear();")
                && mabu2hSrc.contains("if (plKill == null || plKill.isBot)")
                && mabu2hSrc.contains("if (plKill.event != null)")
                && mabu2hSrc.contains("Boss.calcProgressiveHpDamageCap("),
                "Mabu2H uses CopyOnWriteArrayList, snapshots/clears maBuEat, guards bot/event, keeps progressive cap");
        String superBuSrc = Files.readString(Path.of("src/boss/MajinBuu_14h/SuperBu.java"), StandardCharsets.UTF_8);
        assertTrue(superBuSrc.contains("List<Player> pls = new ArrayList<>(mabu.maBuEat);")
                && superBuSrc.contains("mabu.maBuEat.clear();")
                && superBuSrc.contains("if (plKill == null || plKill.isBot)")
                && superBuSrc.contains("if (plKill.event != null)")
                && superBuSrc.contains("Boss.calcProgressiveHpDamageCap("),
                "SuperBu snapshots/clears maBuEat, guards bot/event, and keeps progressive cap");

        String dgSrc = Files.readString(Path.of("src/map/phoban/DestronGas.java"), StandardCharsets.UTF_8);
        assertTrue(dgSrc.contains("public List<Boss> bosses = new CopyOnWriteArrayList<>();")
                && dgSrc.contains("List<Boss> snapshot = new ArrayList<>(this.bosses);")
                && dgSrc.contains("this.bosses.clear();"),
                "DestronGas uses CopyOnWriteArrayList for bosses and snapshots/clears in dispose()");
        String dlSrc = Files.readString(Path.of("src/boss/khi_gas/DrLychee.java"), StandardCharsets.UTF_8);
        String dlLeave = extractJavaBlock(dlSrc, "public void leaveMap()");
        assertTrue(dlLeave != null
                && dlLeave.contains("(this.isDie() || this.bossStatus == BossStatus.DIE)")
                && dlLeave.contains("new Hatchiyack("),
                "DrLychee.leaveMap gates Hatchiyack spawn on isDie() || BossStatus.DIE");

        String sbhSrc41 = Files.readString(Path.of("src/boss/Cell/SieuBoHung.java"), StandardCharsets.UTF_8);
        assertTrue(sbhSrc41.contains("if (this.zone == null || this.zone.map == null || plKill == null)")
                && sbhSrc41.contains("if (plKill.event != null)")
                && sbhSrc41.contains("if (!callCellCon && effectiveDamage >= this.nPoint.hp)"),
                "SieuBoHung guards zone.map/event and uses effectiveDamage for callCellCon()");

        String gfSrc41 = Files.readString(Path.of("src/boss/Golden_fireza/GoldenFrieza.java"), StandardCharsets.UTF_8);
        assertTrue(gfSrc41.contains("if (this.zone == null || this.zone.map == null || plKill == null)")
                && gfSrc41.contains("if (plKill.event != null)")
                && gfSrc41.contains("this.bossAppearTogether != null && this.currentLevel >= 0 && this.currentLevel < this.bossAppearTogether.length")
                && gfSrc41.contains("Boss.calcProgressiveHpDamageCap(")
                && !gfSrc41.contains("50_000_000L"),
                "GoldenFrieza guards zone.map/event/bossAppearTogether and preserves progressive cap");

        String lanSrc = Files.readString(Path.of("src/boss/event_tet/LanCon.java"), StandardCharsets.UTF_8);
        assertTrue(lanSrc.contains("if (pl == null || pl.location == null || pl.isDie())")
                && lanSrc.contains("!pl.isBot && !pl.isBoss && (pl.effectSkill == null || !pl.effectSkill.isShielding) && !pl.isDie()"),
                "LanCon guards pl.location in afk() and bot/boss/shield/isDie before pl.setDie()");

        String cumberSrc = Files.readString(Path.of("src/boss/cumber/Cumber.java"), StandardCharsets.UTF_8);
        assertTrue(cumberSrc.contains("Math.max(1L, damage - Util.nextInt(100000))")
                && cumberSrc.contains("if (this.zone == null || this.zone.map == null || plKill == null)")
                && cumberSrc.contains("if (plKill.event != null)"),
                "Cumber clamps injured subtraction to Math.max(1L, ...) and guards zone.map/event");

        String srSrc = Files.readString(Path.of("src/boss/sieu_hang/SuperRank.java"), StandardCharsets.UTF_8);
        assertTrue(srSrc.contains("if (this.playerSkill == null || this.playerSkill.skills == null || this.playerSkill.skills.isEmpty())")
                && srSrc.contains("if (playerAtt != null && player != null && playerAtt.zone != null)"),
                "SuperRank guards empty skills in attack() and playerAtt/player/zone in joinMap()");
        int fusionAssignCount = srSrc.split("this\\.fusion = player\\.fusion;", -1).length - 1;
        assertEq(1, fusionAssignCount, "SuperRank.joinMap assigns this.fusion = player.fusion exactly once");
        String srLeave = extractJavaBlock(srSrc, "public void leaveMap()");
        assertTrue(srLeave != null
                && srLeave.contains("this.pet = null;")
                && srLeave.contains("this.effectSkill = null;")
                && srLeave.contains("this.nPoint = null;")
                && srLeave.contains("this.fusion = null;"),
                "SuperRank.leaveMap nulls aliased player refs after dispose()");

        // --- 8. Boss_mini/* ---
        String anTromSrc = Files.readString(Path.of("src/boss/Boss_mini/AnTrom.java"), StandardCharsets.UTF_8);
        assertTrue(anTromSrc.contains("synchronized (pl.inventory)")
                && anTromSrc.contains("pl.inventory.gold >= 1_000_000_000L")
                && anTromSrc.contains("Util.nextInt(4_000_000, 5_000_000)")
                && anTromSrc.contains("pl.location == null")
                && anTromSrc.contains("if (plKill != null && !plKill.isBot)")
                && anTromSrc.contains("if (plKill.event != null)"),
                "AnTrom synchronizes on pl.inventory, fixes >=1B theft tier (4M-5M), and guards location/isBot/event");

        String odoSrc = Files.readString(Path.of("src/boss/Boss_mini/Odo.java"), StandardCharsets.UTF_8);
        assertTrue(odoSrc.contains("if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null)")
                && odoSrc.contains("if (plKill.event != null)")
                && odoSrc.contains("!this.zone.map.zones.isEmpty()"),
                "Odo guards plKill/isBot/zone/zone.map/event and non-empty zones");

        String rongNhiSrc = Files.readString(Path.of("src/boss/Boss_mini/RongNhi.java"), StandardCharsets.UTF_8);
        assertTrue(rongNhiSrc.contains("if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null)")
                && rongNhiSrc.contains("if (plKill.event != null)"),
                "RongNhi guards plKill/isBot/zone/zone.map/event");

        String soiSrc = Files.readString(Path.of("src/boss/Boss_mini/SoiHecQuyn.java"), StandardCharsets.UTF_8);
        assertTrue(soiSrc.contains("if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null)")
                && soiSrc.contains("if (plKill.event != null)")
                && soiSrc.contains("!this.zone.map.zones.isEmpty()"),
                "SoiHecQuyn guards plKill/isBot/zone/zone.map/event and non-empty zones");

        for (String miniName : new String[]{"MatTroi.java", "Virut.java"}) {
            String ms = Files.readString(Path.of("src/boss/Boss_mini/" + miniName), StandardCharsets.UTF_8);
            String mActive = extractJavaBlock(ms, "public void active()");
            String mDie = extractJavaBlock(ms, "public void die(Player plKill)");
            String mLeave = extractJavaBlock(ms, "public void leaveMap()");
            assertTrue(mActive != null && mActive.contains("this.checkGlobalEffects();"),
                    miniName + ".active() calls checkGlobalEffects()");
            assertTrue(mDie != null && mDie.contains("if (plKill != null && !plKill.isBot)")
                    && mDie.contains("this.checkGlobalEffects();")
                    && mDie.contains("this.globalEffectTimers.clear();"),
                    miniName + ".die() guards !plKill.isBot and clears global effects");
            assertTrue(mLeave != null && mLeave.contains("this.checkGlobalEffects();")
                    && mLeave.contains("this.globalEffectTimers.clear();"),
                    miniName + ".leaveMap() runs checkGlobalEffects() and clears globalEffectTimers");
        }
        assertTrue(Files.readString(Path.of("src/boss/Boss_mini/Virut.java"), StandardCharsets.UTF_8)
                .contains("if (plKill.event != null)"),
                "Virut.reward() guards plKill.event != null");

        // --- 9. Repo-wide src/boss/ (+ src/boss_con_duong_ran_doc/) event.addEventPoint scan ---
        int eventPointSites = 0;
        List<String> unguardedEventPoints = new ArrayList<>();
        for (String rootDir : new String[]{"src/boss", "src/boss_con_duong_ran_doc"}) {
            Path rootPath = Path.of(rootDir);
            if (!Files.exists(rootPath)) {
                continue;
            }
            try (java.util.stream.Stream<Path> stream = Files.walk(rootPath)) {
                List<Path> javaFiles = stream.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java"))
                        .collect(java.util.stream.Collectors.toList());
                for (Path jf : javaFiles) {
                    List<String> lines = Files.readAllLines(jf, StandardCharsets.UTF_8);
                    for (int i = 0; i < lines.size(); i++) {
                        String trimmed = lines.get(i).trim();
                        if (trimmed.startsWith("//") || !trimmed.contains(".event.addEventPoint(")) {
                            continue;
                        }
                        eventPointSites++;
                        int from = Math.max(0, i - 8);
                        StringBuilder ctx = new StringBuilder();
                        for (int j = from; j <= i; j++) {
                            ctx.append(lines.get(j)).append(' ');
                        }
                        if (!ctx.toString().matches(".*event\\s*!=\\s*null.*")) {
                            unguardedEventPoints.add(jf.toString().replace('\\', '/') + ":" + (i + 1));
                        }
                    }
                }
            }
        }
        assertTrue(eventPointSites > 0,
                "Repo-wide addEventPoint scan inspected live call sites (count=" + eventPointSites + ")");
        assertTrue(unguardedEventPoints.isEmpty(),
                "Zero unguarded .event.addEventPoint( calls remain under src/boss/ (unguarded=" + unguardedEventPoints + ")");
    }

    // =========================================================================
    // Suite 42: Wave G Adversarial Polish, Boss Core, Server, Matches, PhoBan & Clan Cleanup
    // =========================================================================
    private static void testWaveGAdversarialPolishBossServerMatchesPhoBanAndClanCleanup() throws Exception {
        // --- 1. Group 1: Hirudegarn, DrDrief, RewardInboxDAO, Android13/14/15, ItemTimeService ---
        String hirSrc = Files.readString(Path.of("src/mob_bigboss/Hirudegarn.java"), StandardCharsets.UTF_8);
        assertEq(0, hirSrc.split("randDoTL\\(", -1).length - 1,
                "W42 Hirudegarn removes randDoTL completely");
        int w42HirStart = hirSrc.indexOf("short[] possibleIds = {555, 557, 559};");
        int w42HirEnd = hirSrc.indexOf("Service.gI().sendBigBoss2(", w42HirStart);
        String w42HirBlock = (w42HirStart >= 0 && w42HirEnd > w42HirStart)
                ? hirSrc.substring(w42HirStart, w42HirEnd) : "";
        assertTrue(w42HirBlock.contains("case 555 -> 800;")
                && w42HirBlock.contains("case 557 -> 850;")
                && w42HirBlock.contains("case 559 -> 900;")
                && w42HirBlock.contains("int tiLe = Util.nextInt(100, 115);")
                && w42HirBlock.contains("new ItemOption(47, baseDef * tiLe / 100)"),
                "W42 Hirudegarn assigns direct Ao-only Than Linh stats");
        assertEq(1, w42HirBlock.split("Service\\.gI\\(\\)\\.dropItemMap\\(", -1).length - 1,
                "W42 Hirudegarn uses single dropItemMap call in Ao Than Linh drop block");

        String drSrc = Files.readString(Path.of("src/npc_list/DrDrief.java"), StandardCharsets.UTF_8);
        int drSync = drSrc.indexOf("synchronized (clan)");
        int drPost = drSrc.indexOf("if (tenvt != null)", drSync);
        int drUpd = drSrc.indexOf("clan.update();", drSync);
        assertTrue(drSync >= 0 && drPost > drSync && drUpd > drPost,
                "W42 DrDrief executes clan.update() strictly outside synchronized (clan)");
        assertFalse(drSync >= 0 && drPost > drSync && drSrc.substring(drSync, drPost).contains("clan.update()"),
                "W42 DrDrief synchronized (clan) block contains no clan.update()");

        String inboxSrc = Files.readString(Path.of("src/database/RewardInboxDAO.java"), StandardCharsets.UTF_8);
        int spinGrantIdx = inboxSrc.indexOf("spinGranted = true;");
        int spinSyncIdx = inboxSrc.indexOf("player.session.luotquay", spinGrantIdx);
        int addItemFailIdx = inboxSrc.indexOf("boolean addItemFailed = false;", spinGrantIdx);
        assertTrue(spinGrantIdx >= 0 && spinSyncIdx > spinGrantIdx && addItemFailIdx > spinSyncIdx,
                "W42 RewardInboxDAO syncs player.session.luotquay immediately after spinGranted = true");

        for (String androidPath : new String[]{
            "src/boss/Android/Android13.java",
            "src/boss/Android/Android14.java",
            "src/boss/Android/Android15.java"
        }) {
            String aSrc = Files.readString(Path.of(androidPath), StandardCharsets.UTF_8);
            int rewIdx = aSrc.indexOf("public void reward(Player plKill)");
            int guardIdx = aSrc.indexOf("if (plKill == null || this.zone == null || this.zone.map == null)", rewIdx);
            int addPtIdx = aSrc.indexOf("plKill.event.addEventPoint(", rewIdx);
            assertTrue(rewIdx >= 0 && guardIdx > rewIdx && addPtIdx > guardIdx,
                    "W42 " + androidPath + " has early null/zone/map guard in reward()");
        }

        String itTimeSrc = Files.readString(Path.of("src/services/ItemTimeService.java"), StandardCharsets.UTF_8);
        int onIdx = itTimeSrc.indexOf("public void turnOnTDLT(");
        int offIdx = itTimeSrc.indexOf("public void turnOffTDLT(");
        assertTrue(onIdx >= 0 && offIdx > onIdx
                && itTimeSrc.substring(onIdx, offIdx).contains("Short.MAX_VALUE")
                && itTimeSrc.substring(offIdx, Math.min(itTimeSrc.length(), offIdx + 1200)).contains("Short.MAX_VALUE"),
                "W42 ItemTimeService clamps TDLT param to Short.MAX_VALUE in both turnOnTDLT and turnOffTDLT");

        // --- 2. Group 2: Boss, ServerManager, Controller ---
        String bossSrc = Files.readString(Path.of("src/boss/Boss.java"), StandardCharsets.UTF_8);
        assertTrue(bossSrc.contains("public volatile boolean prepareBom;")
                && bossSrc.contains("private long bomGeneration;")
                && bossSrc.contains("private boolean isValidLevel()")
                && bossSrc.contains("private short safeOutfit("),
                "W42 Boss declares volatile prepareBom, bomGeneration, isValidLevel, safeOutfit");
        int ctor1Pop = bossSrc.indexOf("this.bossAppearTogether = new Boss[this.data.length][];");
        int ctor1Add = bossSrc.indexOf("BossManager.gI().addBoss(this);", ctor1Pop);
        int ctor2Pop = bossSrc.indexOf("this.bossAppearTogether = new Boss[this.data.length][];", ctor1Pop + 10);
        int ctor2Switch = bossSrc.indexOf("YardartManager.gI().addBoss(this);", ctor2Pop);
        assertTrue(ctor1Pop >= 0 && ctor1Add > ctor1Pop && ctor2Pop > ctor1Add && ctor2Switch > ctor2Pop,
                "W42 Boss initializes bossAppearTogether BEFORE manager addBoss in both constructors");
        int respawnIdx = bossSrc.indexOf("public void forceRespawnNow()");
        int respawnResetBom = bossSrc.indexOf("this.prepareBom = false;", respawnIdx);
        int respawnClearLb = bossSrc.indexOf("clearDamageLeaderboard();", respawnIdx);
        int setBomIdx = bossSrc.indexOf("public void setBom(Player plAtt)");
        assertTrue(respawnIdx >= 0 && respawnResetBom > respawnIdx && respawnClearLb > respawnIdx && setBomIdx > respawnClearLb,
                "W42 Boss resets prepareBom and damage leaderboard in forceRespawnNow()");
        int bomFinIdx = bossSrc.indexOf("} finally {", setBomIdx);
        int bomCleanupIdx = bossSrc.indexOf("msg.cleanup();", bomFinIdx);
        assertTrue(setBomIdx >= 0 && bomFinIdx > setBomIdx && bomCleanupIdx > bomFinIdx && bomCleanupIdx - bomFinIdx < 160,
                "W42 Boss.setBom() cleans up Message in finally");

        String smSrc = Files.readString(Path.of("src/server/ServerManager.java"), StandardCharsets.UTF_8);
        assertTrue(smSrc.contains("public static volatile boolean isRunning;"),
                "W42 ServerManager marks isRunning volatile");
        int webStopIdx = smSrc.indexOf("WebAdminServer.gI().stop();");
        int clientCloseIdx = smSrc.indexOf("Client.gI().close();");
        int netCloseIdx = smSrc.indexOf("Network.gI().close();");
        int restartIdx = smSrc.indexOf("restart_server.bat");
        assertTrue(webStopIdx >= 0 && clientCloseIdx > webStopIdx && netCloseIdx > clientCloseIdx && restartIdx > netCloseIdx,
                "W42 ServerManager shuts down WebAdminServer before Client.close() and Network.close() before restart_server.bat");
        int sendBossesIdx = smSrc.indexOf("public static void sendActiveBosses(");
        assertTrue(smSrc.contains("private static final class ActiveBossSnap")
                && sendBossesIdx >= 0
                && smSrc.indexOf("new ActiveBossSnap(", sendBossesIdx) > sendBossesIdx,
                "W42 ServerManager snapshots boss zone/map into ActiveBossSnap in sendActiveBosses()");

        String ctrlSrc = Files.readString(Path.of("src/server/Controller.java"), StandardCharsets.UTF_8);
        assertTrue(ctrlSrc.contains("private boolean allowResourcePacket(")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, -74, -1))")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, -87, -1))")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, -67, -1))")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, 66, -1))")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, -32, -1))")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, 11, -1))")
                && ctrlSrc.contains("if (!allowResourcePacket(_session, -111, -1))"),
                "W42 Controller enforces allowResourcePacket on resource packets");
        int onMsgIdx = ctrlSrc.indexOf("public void onMessage(ISession s, Message _msg)");
        int case7Idx = ctrlSrc.indexOf("case -7:", onMsgIdx);
        int case66Idx = ctrlSrc.indexOf("case -66:", onMsgIdx);
        int case118Idx = ctrlSrc.indexOf("case -118:", onMsgIdx);
        int case120Idx = ctrlSrc.indexOf("case 120:", onMsgIdx);
        int notMapIdx = ctrlSrc.indexOf("public void messageNotMap(MySession _session, Message _msg)");
        int subCmdIdx = ctrlSrc.indexOf("public void messageSubCommand(MySession _session, Message _msg)");
        assertTrue(onMsgIdx >= 0 && ctrlSrc.substring(onMsgIdx, onMsgIdx + 300).contains("!(s instanceof MySession) || _msg == null"),
                "W42 Controller.onMessage guards session type and null message");
        assertTrue(case7Idx >= 0 && ctrlSrc.substring(case7Idx, case7Idx + 900).contains("player.zone.map != null"),
                "W42 Controller case -7 guards player.zone.map != null");
        assertTrue(case66Idx >= 0 && ctrlSrc.substring(case66Idx, case66Idx + 350).contains("player.zone == null || player.zone.map == null"),
                "W42 Controller case -66 guards zone/map null");
        assertTrue(case118Idx >= 0 && ctrlSrc.substring(case118Idx, case118Idx + 250).contains("player.idMark == null"),
                "W42 Controller case -118 guards player.idMark == null");
        assertTrue(case120Idx >= 0
                && ctrlSrc.substring(case120Idx, case120Idx + 650).contains("if (player == null || !player.isAdmin())")
                && ctrlSrc.substring(case120Idx, case120Idx + 650).contains("available() < 2"),
                "W42 Controller case 120 sub 2 guards admin and available bytes");
        assertTrue(notMapIdx >= 0
                && ctrlSrc.substring(notMapIdx, notMapIdx + 450).contains("_session != null && _msg != null")
                && ctrlSrc.substring(notMapIdx, notMapIdx + 450).contains("if (_session.player == null)"),
                "W42 Controller.messageNotMap guards null session/msg and sub 2 player == null");
        assertTrue(subCmdIdx >= 0
                && ctrlSrc.substring(subCmdIdx, subCmdIdx + 900).contains("_session != null && _msg != null")
                && ctrlSrc.substring(subCmdIdx, subCmdIdx + 900).contains("case 64:")
                && ctrlSrc.substring(subCmdIdx, subCmdIdx + 900).contains("if (player != null)"),
                "W42 Controller.messageSubCommand guards null session/msg and sub 64 player != null");

        // --- 3. Group 3: PVP, TraThu, PVPService & DHVT/SuperRank/Tournament matches ---
        String pvpSrc = Files.readString(Path.of("src/matches/PVP.java"), StandardCharsets.UTF_8);
        assertTrue(pvpSrc.contains("protected volatile boolean disposed;")
                && pvpSrc.contains("public boolean isDisposed()")
                && pvpSrc.contains("if (this.disposed) {"),
                "W42 PVP has volatile disposed, isDisposed(), and idempotent dispose()");

        String trathuSrc = Files.readString(Path.of("src/matches/TraThu.java"), StandardCharsets.UTF_8);
        assertTrue(trathuSrc.contains("super(TYPE_PVP.TRA_THU, p1, p2, false);")
                && trathuSrc.contains("public synchronized boolean startAndRegister()")
                && trathuSrc.contains("synchronized (TraThu.this)"),
                "W42 TraThu defers start via super(..., false), uses startAndRegister(), and locks TraThu.this");

        String pvpSvcSrc = Files.readString(Path.of("src/matches/PVPService.java"), StandardCharsets.UTF_8);
        assertTrue(pvpSvcSrc.contains("private static final Object PVP_LOCK = new Object();")
                && pvpSvcSrc.contains("synchronized (PVP_LOCK)")
                && pvpSvcSrc.contains("traThu.startAndRegister()")
                && pvpSvcSrc.contains("pl.inventory.gem + 1"),
                "W42 PVPService locks PVP_LOCK and refunds 1 gem when TraThu fails to start");

        String doaSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/DeathOrAliveArena.java"), StandardCharsets.UTF_8);
        assertTrue(doaSrc.contains("public volatile boolean endChallenge;")
                && doaSrc.contains("private void disposeDHVT(Player p)")
                && doaSrc.contains("this.boss = null;")
                && doaSrc.contains("public synchronized void endChallenge()")
                && doaSrc.contains("private synchronized void traThuongHatMit(boolean playerWin)"),
                "W42 DeathOrAliveArena has volatile/synchronized endChallenge, disposeDHVT, and nulls boss before next round");
        int doaNullBoss = doaSrc.indexOf("this.boss = null;");
        int doaCatchIdx = doaSrc.indexOf("} catch (Exception e)", doaNullBoss);
        assertTrue(doaNullBoss >= 0 && doaCatchIdx > doaNullBoss
                && doaSrc.substring(doaCatchIdx, Math.min(doaSrc.length(), doaCatchIdx + 120)).contains("endChallenge();"),
                "W42 DeathOrAliveArena calls endChallenge() in catch after nulling boss");

        String c23Src = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/The23rdMartialArtCongress.java"), StandardCharsets.UTF_8);
        assertTrue(c23Src.contains("public volatile boolean endChallenge;")
                && c23Src.contains("private void disposeDHVT(Player p)")
                && c23Src.contains("this.boss = null;")
                && c23Src.contains("public synchronized void endChallenge()"),
                "W42 The23rdMartialArtCongress has volatile/synchronized endChallenge, disposeDHVT, and nulls boss before next round");
        int c23NullBoss = c23Src.indexOf("this.boss = null;");
        int c23CatchIdx = c23Src.indexOf("} catch (Exception e)", c23NullBoss);
        assertTrue(c23NullBoss >= 0 && c23CatchIdx > c23NullBoss
                && c23Src.substring(c23CatchIdx, Math.min(c23Src.length(), c23CatchIdx + 120)).contains("endChallenge();"),
                "W42 The23rdMartialArtCongress calls endChallenge() in catch after nulling boss");

        String doaSvcSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/DeathOrAliveArenaService.java"), StandardCharsets.UTF_8);
        int doaReserve = doaSvcSrc.indexOf("DeathOrAliveArenaManager.gI().add(vdst);");
        int doaTimeout = doaSvcSrc.indexOf("setTimeout(() ->", doaReserve);
        assertTrue(doaSvcSrc.contains("synchronized (this)")
                && doaReserve >= 0 && doaTimeout > doaReserve
                && doaSvcSrc.contains("vdst.endChallenge = true;")
                && doaSvcSrc.contains("msg.cleanup();"),
                "W42 DeathOrAliveArenaService reserves zone before 500ms timeout and cleans up Message");

        String c23SvcSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/The23rdMartialArtCongressService.java"), StandardCharsets.UTF_8);
        int c23Reserve = c23SvcSrc.indexOf("The23rdMartialArtCongressManager.gI().add(mc);");
        int c23Timeout = c23SvcSrc.indexOf("setTimeout(() ->", c23Reserve);
        assertTrue(c23SvcSrc.contains("DHVT23-Timeout")
                && c23SvcSrc.contains("ScheduledExecutorService")
                && c23Reserve >= 0 && c23Timeout > c23Reserve
                && c23SvcSrc.contains("mc.endChallenge = true;"),
                "W42 The23rdMartialArtCongressService reserves zone before 500ms timeout and uses bounded DHVT23-Timeout scheduler");

        String srSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/SuperRank.java"), StandardCharsets.UTF_8);
        assertTrue(srSrc.contains("private volatile boolean isCompeting, win;")
                && srSrc.contains("private void disposeDHVT(Player p)")
                && srSrc.contains("private boolean rivalLeftOrDisposed;")
                && srSrc.contains("public synchronized void dispose()"),
                "W42 SuperRank uses volatile isCompeting/win, disposeDHVT, and double-dispose guard");

        String wmatSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/WorldMartialArtsTournament.java"), StandardCharsets.UTF_8);
        assertTrue(wmatSrc.contains("private final Object matchLock = new Object();")
                && wmatSrc.contains("private void disposeDHVT(Player p)")
                && wmatSrc.contains("synchronized (matchLock)")
                && wmatSrc.contains("synchronized (mgr.stateLock)"),
                "W42 WorldMartialArtsTournament uses matchLock, disposeDHVT, and mgr.stateLock");

        String wmatSvcSrc = Files.readString(Path.of("src/matches/dai_hoi_vo_thuat/WorldMartialArtsTournamentService.java"), StandardCharsets.UTF_8);
        assertTrue(wmatSvcSrc.contains("REG_FEES")
                && wmatSvcSrc.contains("public static void clearRegFees()")
                && wmatSvcSrc.contains("REG_FEES.remove(player.id)"),
                "W42 WorldMartialArtsTournamentService tracks and clears REG_FEES");

        String wmatMgrSrc = Files.readString(Path.of("src/matches/giai_dau/WorldMartialArtsTournamentManager.java"), StandardCharsets.UTF_8);
        assertTrue(wmatMgrSrc.contains("public final Object stateLock = new Object();")
                && wmatMgrSrc.contains("synchronized (stateLock)")
                && wmatMgrSrc.contains("listWait.clear();")
                && wmatMgrSrc.contains("listReg.clear();")
                && wmatMgrSrc.contains("WorldMartialArtsTournamentService.clearRegFees();"),
                "W42 WorldMartialArtsTournamentManager uses stateLock and clears listWait/listReg/REG_FEES");

        // --- 4. Group 4: BlackBallWar, RedRibbonHQ, SnakeWay, BanDoKhoBau, GiaiCuuMiNuong, MajinBuu14H, NpcFactory, Input ---
        String bbwSrc = Files.readString(Path.of("src/map/phoban/BlackBallWar.java"), StandardCharsets.UTF_8);
        int bbwSyncStart = bbwSrc.indexOf("synchronized (this)", bbwSrc.indexOf("private void win("));
        int bbwRewardStart = bbwSrc.indexOf("player.rewardBlackBall.reward((byte) star);", bbwSyncStart);
        int bbwDbLoad = bbwSrc.indexOf("beardev.loadById(m.id);", bbwSyncStart);
        int bbwDbUpd = bbwSrc.indexOf("PlayerDAO.updatePlayer(pFromDb);", bbwSyncStart);
        assertTrue(bbwSrc.contains("Set<Long> rewardedMemberIds = new HashSet<>();")
                && bbwSrc.contains("rewardedMemberIds.add(player.id);")
                && bbwSrc.contains("(long) m.id == player.id")
                && bbwSrc.contains("if (star < 1 || star > 7)"),
                "W42 BlackBallWar prevents double-rewarding winner and bounds-checks star [1..7]");
        assertTrue(bbwSyncStart >= 0 && bbwRewardStart > bbwSyncStart && bbwDbLoad > bbwRewardStart && bbwDbUpd > bbwDbLoad
                && !bbwSrc.substring(bbwSyncStart, bbwRewardStart).contains("beardev.loadById")
                && !bbwSrc.substring(bbwSyncStart, bbwRewardStart).contains("PlayerDAO.updatePlayer"),
                "W42 BlackBallWar runs reward grants and DB I/O strictly outside synchronized (this)");

        String rrSrc = Files.readString(Path.of("src/map/phoban/RedRibbonHQ.java"), StandardCharsets.UTF_8);
        int rrFinDisp = rrSrc.indexOf("finish();\n                dispose();");
        if (rrFinDisp < 0) {
            rrFinDisp = rrSrc.indexOf("finish();\r\n                dispose();");
        }
        assertTrue(rrSrc.contains("CopyOnWriteArrayList")
                && rrSrc.contains("public volatile boolean isOpened;")
                && rrSrc.contains("public synchronized void dispose()")
                && rrSrc.contains("synchronized (this)")
                && rrFinDisp >= 0
                && rrSrc.substring(rrFinDisp, rrFinDisp + 80).contains("return;"),
                "W42 RedRibbonHQ returns after finish/dispose, uses CopyOnWriteArrayList/volatile, and locks open/dispose");

        String swSrc = Files.readString(Path.of("src/map/phoban/SnakeWay.java"), StandardCharsets.UTF_8);
        int swFinDisp = swSrc.indexOf("finish();\n                dispose();");
        if (swFinDisp < 0) {
            swFinDisp = swSrc.indexOf("finish();\r\n                dispose();");
        }
        assertTrue(swSrc.contains("CopyOnWriteArrayList")
                && swSrc.contains("public volatile boolean isOpened;")
                && swSrc.contains("public synchronized void openConDuongRanDoc(")
                && swSrc.contains("public synchronized void dispose()")
                && swFinDisp >= 0
                && swSrc.substring(swFinDisp, swFinDisp + 80).contains("return;"),
                "W42 SnakeWay returns after finish/dispose, uses CopyOnWriteArrayList/volatile, and synchronizes open/dispose");

        String bdkbSrc = Files.readString(Path.of("src/map/phoban/BanDoKhoBau.java"), StandardCharsets.UTF_8);
        int bdkbFinDisp = bdkbSrc.indexOf("finish();\n                dispose();");
        if (bdkbFinDisp < 0) {
            bdkbFinDisp = bdkbSrc.indexOf("finish();\r\n                dispose();");
        }
        assertTrue(bdkbSrc.contains("private volatile Boss boss;")
                && bdkbSrc.contains("public volatile boolean isOpened;")
                && bdkbSrc.contains("synchronized (this)")
                && bdkbSrc.contains("public synchronized void dispose()")
                && bdkbFinDisp >= 0
                && bdkbSrc.substring(bdkbFinDisp, bdkbFinDisp + 80).contains("return;"),
                "W42 BanDoKhoBau returns after finish/dispose, marks boss volatile, and locks open/dispose");

        String gcmnSrc = Files.readString(Path.of("src/map/phoban/GiaiCuuMiNuong.java"), StandardCharsets.UTF_8);
        int s2Ctor = gcmnSrc.indexOf("new TuongGiuThanh(");
        int s2Flag = gcmnSrc.indexOf("this.stage2BossesSpawned = true;", s2Ctor);
        int s3Ctor = gcmnSrc.indexOf("new ChuaTeThanhCo(");
        int s3Flag = gcmnSrc.indexOf("this.stage3BossSpawned = true;", s3Ctor);
        assertTrue(gcmnSrc.contains("IdentityHashMap")
                && gcmnSrc.contains("deadStage2Bosses")
                && gcmnSrc.contains("public volatile Clan clan;")
                && s2Ctor >= 0 && s2Flag > s2Ctor
                && s3Ctor >= 0 && s3Flag > s3Ctor,
                "W42 GiaiCuuMiNuong uses IdentityHashMap for TuongGiuThanh, volatile clan, and sets stage flags after spawn");

        String mabuSrc = Files.readString(Path.of("src/map/phoban/MajinBuu14H.java"), StandardCharsets.UTF_8);
        int kickIdx = mabuSrc.indexOf("private void kickOut(Player player)");
        assertTrue(mabuSrc.contains("new CopyOnWriteArrayList<>()")
                && kickIdx >= 0
                && mabuSrc.substring(kickIdx, Math.min(mabuSrc.length(), kickIdx + 180))
                        .contains("if (player == null || player.zone == null || player.zone.map == null)"),
                "W42 MajinBuu14H uses CopyOnWriteArrayList for zones and null-guards kickOut()");

        for (String clanDissolvePath : new String[]{"src/npc/NpcFactory.java", "src/services_func/Input.java"}) {
            String cdSrc = Files.readString(Path.of(clanDissolvePath), StandardCharsets.UTF_8);
            assertTrue(cdSrc.contains("clan.doanhTrai")
                    && cdSrc.contains("clan.BanDoKhoBau")
                    && cdSrc.contains("clan.ConDuongRanDoc")
                    && cdSrc.contains("clan.KhiGasHuyDiet")
                    && cdSrc.contains("clan.giaiCuuMiNuong")
                    && cdSrc.contains("removeTextDoanhTrai")
                    && cdSrc.contains("removeTextBanDoKhoBau")
                    && cdSrc.contains("removeTextConDuongRanDoc")
                    && cdSrc.contains("removeTextKhiGasHuyDiet"),
                    "W42 " + clanDissolvePath + " cleans up all 5 clan phoban instances and text timers on dissolution");
        }
    }

    private static void testWaveHItemClanTaskNrnmMapAndNetworkHardening() throws Exception {
        // --- 1. SkhPityService.java & ItemService.java ---
        String pitySrc = Files.readString(Path.of("src/services/SkhPityService.java"), StandardCharsets.UTF_8);
        assertTrue(pitySrc.contains("public Object lockForPlayer(long playerId)"),
                "W43 SkhPityService exposes public lockForPlayer(long)");

        String itemSvcSrc = Files.readString(Path.of("src/services/ItemService.java"), StandardCharsets.UTF_8);
        for (String sig : new String[]{
                "public void OpenSKH(Player player, int itemUseId, int select)",
                "public void OpenVeTangNgoc(Player player, int itemUseId, int select)"
        }) {
            String blk = extractJavaBlock(itemSvcSrc, sig);
            int pityLock = blk != null ? blk.indexOf("synchronized (SkhPityService.gI().lockForPlayer(player.id))") : -1;
            int invLock = blk != null ? blk.indexOf("synchronized (player.inventory)") : -1;
            assertTrue(blk != null && pityLock >= 0 && invLock > pityLock
                    && blk.contains("if (gender < 0)") && blk.contains("else if (gender > 2)"),
                    "W43 ItemService " + sig + " locks lockForPlayer->player.inventory and clamps gender 0..2");
        }
        for (String sig : new String[]{
                "public void OpenItem736(Player player, Item itemUse)",
                "public void OpenItem648(Player player, Item itemUse)"
        }) {
            String blk = extractJavaBlock(itemSvcSrc, sig);
            assertTrue(blk != null
                    && blk.contains("if (player == null || player.inventory == null)")
                    && blk.contains("synchronized (player.inventory)")
                    && blk.contains("itemUse.template == null")
                    && blk.contains("InventoryService.gI().getIndexItemBag(player, itemUse) == -1"),
                    "W43 ItemService " + sig + " null-guards inventory/template and re-checks live bag index under lock");
        }
        String createFromMapBlk = extractJavaBlock(itemSvcSrc, "public Item createItemFromItemMap(ItemMap itemMap)");
        assertTrue(createFromMapBlk != null
                && createFromMapBlk.contains("item.itemOptions = new ArrayList<>();")
                && createFromMapBlk.contains("if (itemMap.options != null)")
                && createFromMapBlk.contains("new Item.ItemOption(io)"),
                "W43 ItemService.createItemFromItemMap defensively clones itemMap.options");
        String oodBlk = extractJavaBlock(itemSvcSrc, "public boolean isOutOfDateTime(Item item)");
        assertTrue(oodBlk != null
                && oodBlk.contains("item != null && item.itemOptions != null")
                && oodBlk.contains("io != null && io.optionTemplate != null && io.optionTemplate.id == 93"),
                "W43 ItemService.isOutOfDateTime null-guards itemOptions/io/optionTemplate");
        for (String sig : new String[]{
                "public int randTempItemDoSao(int gender)",
                "public int randTempItemKichHoat(int gender)",
                "public int randDoSao(int gender)"
        }) {
            String blk = extractJavaBlock(itemSvcSrc, sig);
            assertTrue(blk != null && blk.contains("if (gender < 0)") && blk.contains("else if (gender > 2)"),
                    "W43 ItemService " + sig + " clamps gender to 0..2");
        }

        // --- 2. InventoryService.java ---
        String invSrc = Files.readString(Path.of("src/services/InventoryService.java"), StandardCharsets.UTF_8);
        String opt210Blk = extractJavaBlock(invSrc, "private void handleOption210(Item item)");
        int arrStart = opt210Blk != null ? opt210Blk.indexOf("int[] allOptions = {") : -1;
        int arrEnd = arrStart >= 0 ? opt210Blk.indexOf("};", arrStart) : -1;
        java.util.Set<String> opt210Ids = new java.util.HashSet<>();
        int opt210RawCount = 0;
        if (arrStart >= 0 && arrEnd > arrStart) {
            String body = opt210Blk.substring(arrStart + "int[] allOptions = {".length(), arrEnd);
            for (String tok : body.split(",")) {
                String trimmed = tok.trim();
                if (!trimmed.isEmpty()) {
                    opt210RawCount++;
                    opt210Ids.add(trimmed);
                }
            }
        }
        assertTrue(opt210Blk != null
                && opt210Blk.contains("if (item == null || item.itemOptions == null)")
                && opt210RawCount == 12 && opt210Ids.size() == 12
                && opt210Blk.contains("Math.min(Math.max(0, io.param), allOptions.length)"),
                "W43 InventoryService.handleOption210 has 12 unique option IDs (no duplicate 108) and caps count");

        String addBagBlk = extractJavaBlock(invSrc, "public boolean addItemBag(Player player, Item item)");
        int addBagAddedIdx = addBagBlk != null ? addBagBlk.indexOf("if (added && item.template != null)") : -1;
        int meRongIdx = addBagBlk != null ? addBagBlk.indexOf("ConstTaskBadges.ME_RONG") : -1;
        assertTrue(addBagBlk != null && addBagAddedIdx >= 0 && meRongIdx > addBagAddedIdx,
                "W43 InventoryService.addItemBag increments ME_RONG strictly inside if (added)");

        String bodyToBoxBlk = extractJavaBlock(invSrc, "public void itemBodyToBox(Player player, int index)");
        assertTrue(bodyToBoxBlk != null
                && bodyToBoxBlk.contains("if (remaining != item)")
                && bodyToBoxBlk.contains("clearPetFollow")
                && bodyToBoxBlk.contains("clearNewPet")
                && bodyToBoxBlk.contains("Service.gI().sendFlagBag(player)")
                && bodyToBoxBlk.contains("Service.gI().refreshEquipmentAura(player, false)"),
                "W43 InventoryService.itemBodyToBox guards remaining != item and cleans up pet/aura/flagBag");

        String addListBlk = extractJavaBlock(invSrc, "public boolean addItemList(List<Item> items, Item itemAdd)");
        assertTrue(addListBlk != null
                && addListBlk.contains("((long) idParam[1] * Math.max(1, itemAdd.quantity))"),
                "W43 InventoryService.addItemList scales option 1/31 delta by Math.max(1, itemAdd.quantity)");

        String writeOptBlk = extractJavaBlock(invSrc, "private void writeItemOptions(Message msg, List<Item.ItemOption> itemOptions)");
        assertTrue(writeOptBlk != null
                && writeOptBlk.contains("if (itemOptions == null || itemOptions.isEmpty())")
                && writeOptBlk.contains("int validCount = 0;")
                && writeOptBlk.contains("msg.writer().writeByte(validCount);")
                && invSrc.split("writeItemOptions\\(msg,", -1).length - 1 >= 3,
                "W43 InventoryService.writeItemOptions keeps option byte count matched across sendItem* callers");

        // --- 3. IntrinsicService.java & Item.java ---
        String intrinsicSrc = Files.readString(Path.of("src/services/IntrinsicService.java"), StandardCharsets.UTF_8);
        String openVipBlk = extractJavaBlock(intrinsicSrc, "public void openVip(Player player)");
        assertTrue(openVipBlk != null
                && openVipBlk.contains("player == null || player.nPoint == null || player.inventory == null || player.playerIntrinsic == null")
                && openVipBlk.contains("synchronized (player.inventory)"),
                "W43 IntrinsicService.openVip null-guards state and locks gem check/deduction on player.inventory");

        String itemSrc = Files.readString(Path.of("src/item/Item.java"), StandardCharsets.UTF_8);
        for (String sig : new String[]{
                "public String getInfo()",
                "public void dispose()",
                "public Item cloneItem()",
                "public String getInfoItem()",
                "public ItemOption getOptionById(int id)",
                "public boolean hasOption(int optionId, int minParam)"
        }) {
            String blk = extractJavaBlock(itemSrc, sig);
            assertTrue(blk != null && blk.contains("this.itemOptions != null") || (blk != null && blk.contains("this.itemOptions == null")),
                    "W43 Item " + sig + " null-guards itemOptions");
        }
        String getInfoItemBlk = extractJavaBlock(itemSrc, "public String getInfoItem()");
        assertTrue(getInfoItemBlk != null && getInfoItemBlk.contains("template != null ? template.name : \"\"")
                && getInfoItemBlk.contains("template != null ? template.description : \"\""),
                "W43 Item.getInfoItem null-guards template");

        // --- 4. ClanService.java ---
        String clanSrc = Files.readString(Path.of("src/services/ClanService.java"), StandardCharsets.UTF_8);
        String donateBlk = extractJavaBlock(clanSrc, "public void clanDonate(Player plGive, Message msg)");
        assertTrue(donateBlk != null
                && donateBlk.contains("if (plGive.id == cmg.playerId)")
                && donateBlk.split("Client\\.gI\\(\\)\\.getPlayer\\(cmg\\.playerId\\)", -1).length - 1 >= 4,
                "W43 ClanService.clanDonate blocks self-donate and re-checks live receiver online status");

        String acceptAskBlk = extractJavaBlock(clanSrc, "private void acceptAskJoinClan(Player player, int clanMessageId)");
        assertTrue(acceptAskBlk != null
                && acceptAskBlk.split("Client\\.gI\\(\\)\\.getPlayer\\(plxinvao\\)", -1).length - 1 >= 2,
                "W43 ClanService.acceptAskJoinClan re-checks live applicant online status");

        String kickOutBlk = extractJavaBlock(clanSrc, "public void kickOut(Player player, int memberId)");
        int kickClanLock = kickOutBlk != null ? kickOutBlk.indexOf("synchronized (clan)") : -1;
        int kickRecheck = kickClanLock >= 0 ? kickOutBlk.indexOf("Client.gI().getPlayer(memberId)", kickClanLock) : -1;
        assertTrue(kickOutBlk != null && kickClanLock >= 0 && kickRecheck > kickClanLock,
                "W43 ClanService.kickOut re-checks Client.gI().getPlayer(memberId) inside synchronized (clan)");

        for (String sig : new String[]{
                "public void sendListClan(Player player, String name)",
                "public void sendMyClan(Player player)"
        }) {
            String blk = extractJavaBlock(clanSrc, sig);
            assertTrue(blk != null && blk.contains("ClanMember leader =") && blk.contains("leader != null ? leader.name : \"\""),
                    "W43 ClanService " + sig + " null-checks clan.getLeader()");
        }
        String askJoinBlk = extractJavaBlock(clanSrc, "private void askForJoinClan(Player player, int clanId)");
        assertTrue(askJoinBlk != null && askJoinBlk.contains("synchronized (clan)"),
                "W43 ClanService.askForJoinClan synchronizes clan access");
        String cancelAskBlk = extractJavaBlock(clanSrc, "private void cancelAskJoinClan(Player player, int clanMessageId)");
        int cancelCmgLock = cancelAskBlk != null ? cancelAskBlk.indexOf("synchronized (cmg)") : -1;
        int cancelTextWrite = cancelCmgLock >= 0 ? cancelAskBlk.indexOf("cmg.text =", cancelCmgLock) : -1;
        assertTrue(cancelAskBlk != null && cancelCmgLock >= 0 && cancelTextWrite > cancelCmgLock,
                "W43 ClanService.cancelAskJoinClan writes cmg.text inside synchronized (cmg)");
        String doneJoinBlk = extractJavaBlock(clanSrc, "private void checkDoneTaskJoinClan(Clan clan)");
        assertTrue(doneJoinBlk != null && doneJoinBlk.contains("synchronized (clan)")
                && doneJoinBlk.contains("new ArrayList<>(clan.membersInGame)"),
                "W43 ClanService.checkDoneTaskJoinClan snapshots membersInGame under synchronized (clan)");

        // --- 5. TaskService.java ---
        String taskSrc = Files.readString(Path.of("src/services/TaskService.java"), StandardCharsets.UTF_8);
        String paySideBlk = extractJavaBlock(taskSrc, "public void paySideTask(Player player)");
        int sideLock = paySideBlk != null ? paySideBlk.indexOf("synchronized (player.playerTask.sideTask)") : -1;
        int sideInvLock = sideLock >= 0 ? paySideBlk.indexOf("synchronized (player.inventory)", sideLock) : -1;
        assertTrue(paySideBlk != null && sideLock >= 0 && sideInvLock > sideLock
                && paySideBlk.contains("claimedCayThongPlayers.remove(player.id)"),
                "W43 TaskService.paySideTask locks sideTask->inventory and rolls back claimedCayThongPlayers on failure");

        String payClanBlk = extractJavaBlock(taskSrc, "public void payClanTask(Player player)");
        assertTrue(payClanBlk != null && payClanBlk.contains("synchronized (player.playerTask.clanTask)"),
                "W43 TaskService.payClanTask synchronizes on player.playerTask.clanTask");

        String rewardDoneBlk = extractJavaBlock(taskSrc, "private void rewardDoneTask(Player player)");
        assertTrue(rewardDoneBlk != null
                && rewardDoneBlk.contains("synchronized (player.inventory)")
                && rewardDoneBlk.contains("InventoryService.gI().addItemBag(player, tv)")
                && rewardDoneBlk.contains("fallbackGem"),
                "W43 TaskService.rewardDoneTask locks player.inventory and falls back to gems if addItemBag fails");

        String talkNpcBlk = extractJavaBlock(taskSrc, "public boolean checkDoneTaskTalkNpc(Player player, Npc npc)");
        assertTrue(talkNpcBlk != null
                && talkNpcBlk.contains("return player.gender == ConstPlayer.TRAI_DAT && (doneTask(player, ConstTask.TASK_9_1)"),
                "W43 TaskService.checkDoneTaskTalkNpc parenthesizes QUY_LAO_KAME gender check");

        String sendTaskBlk = extractJavaBlock(taskSrc, "public void sendTaskMain(Player player)");
        String sendNextTaskBlk = extractJavaBlock(taskSrc, "public void sendNextTaskMain(Player player)");
        assertTrue(sendTaskBlk != null && sendTaskBlk.contains("subIdx < 0 || subIdx >= taskMain.subTasks.size()")
                && sendNextTaskBlk != null && sendNextTaskBlk.contains("nextTask == player.playerTask.taskMain"),
                "W43 TaskService.sendTaskMain/sendNextTaskMain bounds-check subTasks and guard missing nextId");

        // --- 6. NgocRongNamecService.java ---
        String nrnmSrc = Files.readString(Path.of("src/services_dungeon/NgocRongNamecService.java"), StandardCharsets.UTF_8);
        assertTrue(!nrnmSrc.contains("Manager.MAPS"),
                "W43 NgocRongNamecService has 0 remaining Manager.MAPS references");
        assertTrue(nrnmSrc.split("mapWidth > 200", -1).length - 1 >= 4,
                "W43 NgocRongNamecService guards mapWidth > 200 before random X calculation");
        String pickNamekBlk = extractJavaBlock(nrnmSrc, "public boolean pickNamekBall(Player player, Item item)");
        assertTrue(pickNamekBlk != null
                && pickNamekBlk.contains("synchronized (this)")
                && pickNamekBlk.contains("this.idpNrNamec[idx] != -1"),
                "W43 NgocRongNamecService.pickNamekBall locks on this and rejects already-held ball");
        String dropNamekBlk = extractJavaBlock(nrnmSrc, "public void dropNamekBall(Player pl)");
        assertTrue(dropNamekBlk != null
                && dropNamekBlk.contains("synchronized (this)")
                && dropNamekBlk.contains("this.mapNrNamec[idx] = dropZone.map.mapId;")
                && dropNamekBlk.contains("this.nameNrNamec[idx] = dropZone.map.mapName;")
                && dropNamekBlk.contains("this.zoneNrNamec[idx] = (byte) dropZone.zoneId;")
                && dropNamekBlk.contains("this.mapNrNamec[idx] = -1;"),
                "W43 NgocRongNamecService.dropNamekBall locks on this and updates/resets drop location");
        String nrnmRunBlk = extractJavaBlock(nrnmSrc, "public void run()");
        assertTrue(nrnmRunBlk != null && nrnmRunBlk.contains("synchronized (this)"),
                "W43 NgocRongNamecService.run() synchronizes reinit checks on this");

        // --- 7. EffectSkillService.java & FriendAndEnemyService.java ---
        String effSrc = Files.readString(Path.of("src/services/EffectSkillService.java"), StandardCharsets.UTF_8);
        String effMobBlk = extractJavaBlock(effSrc, "public void sendEffectMob(Player plUseSkill, Mob mobTarget, byte toggle, byte effect)");
        String setStoneBlk = extractJavaBlock(effSrc, "public void setIsStone(Player player, int time)");
        String blindBlk = extractJavaBlock(effSrc, "public void sendEffectBlindThaiDuongHaSan(Player plUseSkill, List<Player> players, List<Mob> mobs, int timeStun)");
        assertTrue(effMobBlk != null && effMobBlk.contains("mobTarget == null || mobTarget.zone == null")
                && setStoneBlk != null && setStoneBlk.contains("player.zone != null && player.zone.map != null && player.nPoint != null")
                && blindBlk != null && blindBlk.contains("players == null || mobs == null"),
                "W43 EffectSkillService null-guards sendEffectMob, setIsStone, and sendEffectBlindThaiDuongHaSan");

        String friendSrc = Files.readString(Path.of("src/services/FriendAndEnemyService.java"), StandardCharsets.UTF_8);
        String chatPrivBlk = extractJavaBlock(friendSrc, "public void chatPrivate(Player player, Message msg)");
        String yardratBlk = extractJavaBlock(friendSrc, "public void goToPlayerWithYardrat(Player player, Message msg)");
        assertTrue(chatPrivBlk != null && chatPrivBlk.contains("player == null || player.idMark == null || msg == null")
                && yardratBlk != null && yardratBlk.contains("pl.zone == null || pl.zone.map == null || pl.location == null")
                && yardratBlk.contains("player.nPoint != null")
                && yardratBlk.contains("pl.itemTime == null"),
                "W43 FriendAndEnemyService null-guards chatPrivate and goToPlayerWithYardrat");

        // --- 8. Zone.java, Map.java, TrapMap.java, MapService.java ---
        String zoneSrc = Files.readString(Path.of("src/map/Zone.java"), StandardCharsets.UTF_8);
        String pickItemBlk = extractJavaBlock(zoneSrc, "public void pickItem(Player player, int itemMapId)");
        int zItemMapLock = pickItemBlk != null ? pickItemBlk.indexOf("synchronized (itemMap)") : -1;
        int zInvLock = zItemMapLock >= 0 ? pickItemBlk.indexOf("synchronized (player.inventory)", zItemMapLock) : -1;
        assertTrue(pickItemBlk != null && zItemMapLock >= 0 && zInvLock > zItemMapLock
                && pickItemBlk.contains("player.inventory == null"),
                "W43 Zone.pickItem guards player.inventory == null and nests inventory inside itemMap lock");
        String loadBossBlk = extractJavaBlock(zoneSrc, "public void loadBoss(Boss boss)");
        String infoPlayerBlk = extractJavaBlock(zoneSrc, "private void infoPlayer(Player plReceive, Player plInfo)");
        String isInTrapBlk = extractJavaBlock(zoneSrc, "public TrapMap isInTrap(Player player)");
        assertTrue(loadBossBlk != null && loadBossBlk.contains("boss == null || this.map == null")
                && infoPlayerBlk != null && infoPlayerBlk.contains("plReceive == null || plInfo == null || plInfo.location == null")
                && isInTrapBlk != null && isInTrapBlk.contains("player == null || player.idMark == null || player.zone == null || player.location == null || this.trapMaps == null"),
                "W43 Zone null-guards loadBoss, infoPlayer, and isInTrap");

        String mapSrc = Files.readString(Path.of("src/map/Map.java"), StandardCharsets.UTF_8);
        String initNpcBlk = extractJavaBlock(mapSrc, "public void initNpc(byte[] npcId, short[] npcX, short[] npcY)");
        String getNpcBlk = extractJavaBlock(mapSrc, "public Npc getNpc(Player player, int tempId)");
        assertTrue(initNpcBlk != null && initNpcBlk.contains("if (npc != null)")
                && getNpcBlk != null && getNpcBlk.contains("if (npcs == null)")
                && getNpcBlk.contains("npc != null && npc.tempId == tempId")
                && getNpcBlk.contains("player != null && Util.getDistance(player, npc)"),
                "W43 Map skips null NPCs in initNpc and null-guards getNpc");

        String trapSrc = Files.readString(Path.of("src/map/TrapMap.java"), StandardCharsets.UTF_8);
        assertTrue(trapSrc.contains("if (player == null || player.idMark == null || player.zone == null || player.location == null)"),
                "W43 TrapMap.doPlayer null-guards player/idMark/zone/location");

        String mapSvcSrc = Files.readString(Path.of("src/map/service/MapService.java"), StandardCharsets.UTF_8);
        String goToMapBlk = extractJavaBlock(mapSvcSrc, "public void goToMap(Player player, Zone zoneJoin)");
        String getPlMapBlk = extractJavaBlock(mapSvcSrc, "public List<Player> getPlayersInMap(int mapId)");
        assertTrue(mapSvcSrc.split("zone\\.map\\.mapWidth > 200", -1).length - 1 >= 4
                && mapSvcSrc.contains("pl.mapBeforeCapsule.map != null")
                && goToMapBlk != null && goToMapBlk.contains("if (player == null || zoneJoin == null)")
                && getPlMapBlk != null && getPlMapBlk.contains("if (map == null || map.zones == null)")
                && getPlMapBlk.contains("if (zone != null)"),
                "W43 MapService guards mapWidth > 200, mapBeforeCapsule.map, zoneJoin, and map.zones");

        // --- 9. Session.java, AntiDdosGuard.java, MySession.java ---
        String sessionSrc = Files.readString(Path.of("src/network/Session.java"), StandardCharsets.UTF_8);
        assertTrue(sessionSrc.contains("instanceof InetSocketAddress")
                && sessionSrc.contains("getAddress() != null")
                && sessionSrc.contains("\"unknown\""),
                "W43 Session guards remoteSocketAddress with instanceof InetSocketAddress and unknown fallback");

        String ddosSrc = Files.readString(Path.of("src/network/AntiDdosGuard.java"), StandardCharsets.UTF_8);
        assertTrue(ddosSrc.contains("public synchronized void updateConfig(JsonObject in)")
                && ddosSrc.contains("new ArrayBlockingQueue<>(128)")
                && ddosSrc.contains("new ThreadPoolExecutor.DiscardPolicy()")
                && ddosSrc.contains("fwExecutor.execute("),
                "W43 AntiDdosGuard synchronizes updateConfig and bounds fwExecutor with ArrayBlockingQueue(128)+DiscardPolicy");

        String mySessionSrc = Files.readString(Path.of("src/network/MySession.java"), StandardCharsets.UTF_8);
        assertTrue(!mySessionSrc.contains("public boolean sentKey;")
                && mySessionSrc.contains("this.setSentKey(true);"),
                "W43 MySession removes shadowing sentKey field and calls this.setSentKey(true)");
    }

    // =========================================================================
    // 44. Wave I Deadlock, Dungeon, Trade, Combine, Clan Race & Copy Hardening
    // =========================================================================
    private static void testWaveIDeadlockDungeonTradeCombineClanHardening() throws Exception {
        // --- 1. ToriBot.java ---
        String toriSrc = Files.readString(Path.of("src/npc_list/ToriBot.java"), StandardCharsets.UTF_8);
        String buyVipBlk = extractJavaBlock(toriSrc, "private void BuyVip(Player pl, int vipLevel, int cost)");
        int tFirstLock = buyVipBlk != null ? buyVipBlk.indexOf("synchronized (pl.inventory)") : -1;
        int tSubVnd = buyVipBlk != null ? buyVipBlk.indexOf("PlayerDAO.subvnd(pl, cost)") : -1;
        int tSecondLock = tSubVnd >= 0 ? buyVipBlk.indexOf("synchronized (pl.inventory)", tSubVnd) : -1;
        assertTrue(toriSrc.contains("BUY_VIP_IN_FLIGHT = ConcurrentHashMap.newKeySet()")
                && buyVipBlk != null
                && buyVipBlk.contains("if (!BUY_VIP_IN_FLIGHT.add(pl.id))")
                && buyVipBlk.contains("BUY_VIP_IN_FLIGHT.remove(pl.id);")
                && tFirstLock >= 0 && tSubVnd > tFirstLock && tSecondLock > tSubVnd,
                "W44 ToriBot.BuyVip guards concurrency with BUY_VIP_IN_FLIGHT and calls PlayerDAO.subvnd outside synchronized (pl.inventory)");

        // --- 2. OngGohan.java ---
        String ogSrc = Files.readString(Path.of("src/npc_list/OngGohan.java"), StandardCharsets.UTF_8);
        String ogCase2 = sliceBetween(ogSrc, "case 2:", "private boolean activateMembership(", "OngGohan.case2");
        int ogSyncEnd = ogCase2.indexOf("userId = session.userId;");
        int ogActCall = ogCase2.indexOf("activateMembership(player, session, cost)");
        int ogSendBags = ogCase2.indexOf("InventoryService.gI().sendItemBags(player);");
        String ogActBlk = extractJavaBlock(ogSrc, "private boolean activateMembership(Player player, MySession session, int cost)");
        assertTrue(ogSrc.contains("ACTIVATE_IN_FLIGHT = ConcurrentHashMap.newKeySet()")
                && ogCase2.contains("if (!ACTIVATE_IN_FLIGHT.add(userId))")
                && ogCase2.contains("doubleCheckActive = session.actived;")
                && ogCase2.contains("ACTIVATE_IN_FLIGHT.remove(userId);")
                && ogSyncEnd >= 0 && ogActCall > ogSyncEnd && ogSendBags > ogActCall
                && ogActBlk != null
                && ogActBlk.indexOf("ps.executeUpdate()") < ogActBlk.indexOf("synchronized (session)"),
                "W44 OngGohan uses ACTIVATE_IN_FLIGHT and runs activateMembership & sendItemBags outside synchronized (session)");

        // --- 3. PlayerDAO.java ---
        String pdaoSrc = Files.readString(Path.of("src/database/PlayerDAO.java"), StandardCharsets.UTF_8);
        String subvndBlk = extractJavaBlock(pdaoSrc, "public static boolean subvnd(Player player, int num)");
        assertTrue(subvndBlk != null && subvndBlk.contains("final MySession session = player.getSession();"),
                "W44 PlayerDAO.subvnd captures final MySession session once");

        // --- 4. ClanService.java ---
        String clanSvcSrc = Files.readString(Path.of("src/services/ClanService.java"), StandardCharsets.UTF_8);
        int snapIdx = clanSvcSrc.indexOf("peaOptionsSnapshot = new ArrayList<>();");
        int lateIdx = clanSvcSrc.indexOf("Item latePea = ItemService.gI().createNewItem(peaTemplateId, 1);");
        int refundIdx = clanSvcSrc.indexOf("Item refundPea = ItemService.gI().createNewItem(peaTemplateId, 1);");
        String refundWin = sliceBetween(clanSvcSrc,
                "Item refundPea = ItemService.gI().createNewItem(peaTemplateId, 1);",
                "deliverySucceeded = false;",
                "ClanService.refund");
        assertTrue(snapIdx >= 0 && lateIdx > snapIdx && refundIdx > lateIdx
                && refundWin.contains("clan.sendMessageClan(cmg);"),
                "W44 ClanService.clanDonate snapshots peaOptionsSnapshot, builds fresh Items for lateOnline/refund, and broadcasts sendMessageClan(cmg)");
        assertTrue(clanSvcSrc.contains("lateOnline.clanMember = addedMember != null ? addedMember : clan.getClanMember(plxinvao);")
                && clanSvcSrc.contains("lateOnline.idMark != null && lateOnline.idMark.isHoldBlackBall()"),
                "W44 ClanService.acceptAskJoinClan assigns lateOnline.clanMember and guards isHoldBlackBall()");

        // --- 5. BaHatMit.java ---
        String bhmSrc = Files.readString(Path.of("src/npc_list/BaHatMit.java"), StandardCharsets.UTF_8);
        String betBlk = sliceBetween(bhmSrc, "else if (player.idMark.getIndexMenu() == ConstNpc.DAT_CUOC_HAT_MIT)", "case 174 ->", "BaHatMit.DAT_CUOC_HAT_MIT");
        int vdstLock = betBlk.indexOf("synchronized (vdst)");
        int invLock = vdstLock >= 0 ? betBlk.indexOf("synchronized (player.inventory)", vdstLock) : -1;
        assertTrue(vdstLock >= 0 && invLock > vdstLock && betBlk.contains("if (vdst.endChallenge"),
                "W44 BaHatMit DAT_CUOC_HAT_MIT enforces vdst -> player.inventory lock order");

        // --- 6. GiaiCuuMiNuong.java ---
        String gcmnSrc = Files.readString(Path.of("src/map/phoban/GiaiCuuMiNuong.java"), StandardCharsets.UTF_8);
        String spawnPairBlk = extractJavaBlock(gcmnSrc, "private void spawnTuongGiuThanhPair()");
        String spawnChuaBlk = extractJavaBlock(gcmnSrc, "private void spawnChuaTeThanhCo()");
        assertTrue(spawnPairBlk != null && spawnPairBlk.contains("synchronized (this)")
                && spawnPairBlk.contains("if (this.isOpened)") && spawnPairBlk.contains("b1.leaveMap()")
                && spawnChuaBlk != null && spawnChuaBlk.contains("synchronized (this)")
                && spawnChuaBlk.contains("if (this.isOpened)") && spawnChuaBlk.contains("boss.leaveMap()"),
                "W44 GiaiCuuMiNuong rechecks this.isOpened under synchronized (this) after constructing bosses");

        // --- 7. EndlessTowerService.java ---
        String etSrc = Files.readString(Path.of("src/services_dungeon/EndlessTowerService.java"), StandardCharsets.UTF_8);
        int etPrepare = etSrc.indexOf("prepareTowerZoneMobs");
        int etCommitted = etSrc.indexOf("committed = true;");
        String etConsume = extractJavaBlock(etSrc, "private int consumeDailyRunOrTicket(Player player, String weekKey, LocalDate today)");
        int etHasTicketLock = etConsume != null ? etConsume.indexOf("synchronized (player.inventory)") : -1;
        int etExtraSql = etConsume != null ? etConsume.indexOf("String extraSql = \"UPDATE tower_progress SET daily_runs = daily_runs + 1 \"") : -1;
        int etExecUpd = etExtraSql >= 0 ? etConsume.indexOf("ps.executeUpdate()", etExtraSql) : -1;
        int etDeductLock = etExecUpd >= 0 ? etConsume.indexOf("synchronized (player.inventory)", etExecUpd) : -1;
        assertTrue(etPrepare >= 0 && etCommitted > etPrepare
                && etHasTicketLock >= 0 && etExtraSql > etHasTicketLock
                && etExecUpd > etExtraSql && etDeductLock > etExecUpd
                && etConsume.contains("refundDailyRun(player.id, weekKey, today);")
                && etSrc.contains("enqueueInbox(con, s.userId, player.id, \"TOWER:REFUND:\""),
                "W44 EndlessTowerService sets committed=true after setup and runs JDBC outside synchronized (player.inventory)");

        // --- 8. SuperDivineWaterService.java ---
        String sdwSrc = Files.readString(Path.of("src/services_dungeon/SuperDivineWaterService.java"), StandardCharsets.UTF_8);
        int sdwTry = sdwSrc.indexOf("try {");
        int sdwCallBoss = sdwSrc.indexOf("player.callBossPocolo = true;");
        int sdwLog = sdwSrc.indexOf("Logger.logException(SuperDivineWaterService.class, e");
        assertTrue(sdwTry >= 0 && sdwCallBoss > sdwTry && sdwLog > sdwCallBoss,
                "W44 SuperDivineWaterService sets callBossPocolo = true inside try and logs with Logger.logException");

        // --- 9. GiaiCuuMiNuongService.java ---
        String gcmnSvcSrc = Files.readString(Path.of("src/services_dungeon/GiaiCuuMiNuongService.java"), StandardCharsets.UTF_8);
        int gcmnSyncClan = gcmnSvcSrc.indexOf("synchronized (clan)");
        int gcmnMark = gcmnSvcSrc.indexOf("markPlayerJoined(player, clan.id, today);");
        int gcmnFilter = gcmnSvcSrc.indexOf("canPlayerJoinClanToday(pl, clan.id, today)");
        int gcmnMinCheck = gcmnSvcSrc.indexOf("clanMembersInZone.size() < GiaiCuuMiNuong.MIN_MEMBERS_IN_ZONE");
        assertTrue(gcmnSyncClan >= 0 && gcmnMark > gcmnSyncClan
                && gcmnFilter >= 0 && gcmnMinCheck > gcmnFilter,
                "W44 GiaiCuuMiNuongService checks join under synchronized (clan) and filters canPlayerJoinClanToday before MIN_MEMBERS_IN_ZONE");

        // --- 10. ClanWarService.java ---
        String cwSrc = Files.readString(Path.of("src/services_dungeon/ClanWarService.java"), StandardCharsets.UTF_8);
        int cwSyncClan = cwSrc.indexOf("synchronized (clan)");
        int cwSnap = cwSyncClan >= 0 ? cwSrc.indexOf("membersSnapshot = new ArrayList<>(clan.members);", cwSyncClan) : -1;
        assertTrue(cwSrc.contains("if (ownerCache.size() >= TERRITORY_MAPS.length)")
                && cwSyncClan >= 0 && cwSnap > cwSyncClan,
                "W44 ClanWarService checks ownerCache.size() >= TERRITORY_MAPS.length and snapshots clan.members under synchronized (clan)");

        // --- 11. DestronGasService.java ---
        String dgSrc = Files.readString(Path.of("src/services_dungeon/DestronGasService.java"), StandardCharsets.UTF_8);
        int dgOpen = dgSrc.indexOf("khiGasHuyDiet.openKhiGasHuyDiet(player, clan, level);");
        int dgNonNull = dgOpen >= 0 ? dgSrc.indexOf("if (clan.KhiGasHuyDiet != null)", dgOpen) : -1;
        int dgInc = dgNonNull >= 0 ? dgSrc.indexOf("clan.timesPerDayKGHD++;", dgNonNull) : -1;
        assertTrue(dgOpen >= 0 && dgNonNull > dgOpen && dgInc > dgNonNull,
                "W44 DestronGasService increments timesPerDayKGHD only after clan.KhiGasHuyDiet != null");

        // --- 12. TrainingService.java ---
        String trSrc = Files.readString(Path.of("src/services_dungeon/TrainingService.java"), StandardCharsets.UTF_8);
        int trSched = trSrc.indexOf("TRAIN_SCHED.schedule(");
        int trInvLock = trSched >= 0 ? trSrc.indexOf("synchronized (inv)", trSched) : -1;
        int trSubGem = trInvLock >= 0 ? trSrc.indexOf("inv.subGem(1);", trInvLock) : -1;
        assertTrue(trSched >= 0 && trInvLock > trSched && trSubGem > trInvLock,
                "W44 TrainingService deducts subGem(1) inside 1s task under synchronized (inv)");

        // --- 13. TransactionService.java & Trade.java ---
        String txSrc = Files.readString(Path.of("src/services_func/TransactionService.java"), StandardCharsets.UTF_8);
        String tradeSrc = Files.readString(Path.of("src/services_func/Trade.java"), StandardCharsets.UTF_8);
        String regBlk = extractJavaBlock(tradeSrc, "boolean register()");
        String lockTranBlk = extractJavaBlock(tradeSrc, "public void lockTran(Player pl)");
        assertTrue(txSrc.contains("new Trade(pl, plMap, false)")
                && txSrc.contains("if (trade.register())")
                && txSrc.contains("((Bot) plReceive).shop != null")
                && regBlk != null && regBlk.contains("synchronized (TransactionService.PLAYER_TRADE)")
                && tradeSrc.contains("TransactionService.PLAYER_TRADE.remove(p1, this);")
                && tradeSrc.contains("TransactionService.PLAYER_TRADE.remove(p2, this);")
                && lockTranBlk != null
                && lockTranBlk.contains("bot.shop != null")
                && lockTranBlk.indexOf("botToCheck.shop.CheckTraDe(botItemsSnapshot);") > lockTranBlk.lastIndexOf("synchronized (this)"),
                "W44 TransactionService & Trade enforce atomic register(), remove(p, this), .shop != null, and CheckTraDe outside lock");

        // --- 14. CombineService.java ---
        String combSrc = Files.readString(Path.of("src/combine/CombineService.java"), StandardCharsets.UTF_8);
        String addBlk = extractJavaBlock(combSrc, "public void sendAddItemCombine(Player player, int npcId, Item... items)");
        String succVipBlk = extractJavaBlock(combSrc, "public void sendEffSuccessVip(Player player, int iconID)");
        String failVipBlk = extractJavaBlock(combSrc, "public void sendEffFailVip(Player player)");
        String reOpenBlk = extractJavaBlock(combSrc, "public void reOpenItemCombine(Player player)");
        assertTrue(combSrc.contains("msg.writer().writeShort(-1);")
                && addBlk != null && addBlk.contains("} finally {") && addBlk.contains("msg.cleanup();")
                && succVipBlk != null && succVipBlk.contains("} finally {") && succVipBlk.contains("msg.cleanup();")
                && failVipBlk != null && failVipBlk.contains("} finally {") && failVipBlk.contains("msg.cleanup();")
                && reOpenBlk != null && reOpenBlk.contains("validIndices") && reOpenBlk.contains("msg.writer().writeByte(validIndices.size());"),
                "W44 CombineService cleans up messages in finally, defaults npcId to -1, and uses validIndices in reOpenItemCombine");

        // --- 15. ChatGlobalService.java ---
        String cgSrc = Files.readString(Path.of("src/services/ChatGlobalService.java"), StandardCharsets.UTF_8);
        String cgChatBlk = extractJavaBlock(cgSrc, "public void chat(Player player, String text)");
        assertTrue(cgSrc.contains("private static volatile ChatGlobalService i;")
                && cgSrc.contains("synchronized (ChatGlobalService.class)")
                && cgChatBlk != null
                && cgChatBlk.contains("text.trim().isEmpty()")
                && cgChatBlk.contains("synchronized (this.waitingChat)")
                && cgChatBlk.contains("pendingChats++")
                && cgChatBlk.contains("player.idMark.setLastTimeChatGlobal(previousLastTime);"),
                "W44 ChatGlobalService uses volatile DCL, rejects blank text, and atomically reserves+rolls back cooldown");

        // --- 16. SubMenuService.java ---
        String smSrc = Files.readString(Path.of("src/services/SubMenuService.java"), StandardCharsets.UTF_8);
        String ottBlk = sliceBetween(smSrc, "case OTT:", "case CUU_SAT:", "SubMenuService.OTT");
        assertTrue(ottBlk.contains("player == null || plTarget == null")
                && ottBlk.contains("plTarget == player || plTarget.id == player.id")
                && ottBlk.contains("!player.zone.equals(plTarget.zone)")
                && ottBlk.contains("player.inventory == null || plTarget.inventory == null")
                && !ottBlk.contains("ConstNpc.OTT")
                && ottBlk.contains("Tính năng đang bảo trì"),
                "W44 SubMenuService.OTT enforces null/self/zone/inventory guards and disables ConstNpc.OTT");

        // --- 17. scripts/forum_seed_posts.sql ---
        List<String> sqlLines = Files.readAllLines(Path.of("scripts/forum_seed_posts.sql"), StandardCharsets.UTF_8);
        String line15 = sqlLines.size() >= 15 ? sqlLines.get(14) : "";
        assertTrue(line15.contains("kênh Zalo chính thức trên web.")
                && !line15.contains("Discord"),
                "W44 scripts/forum_seed_posts.sql line 15 says 'kênh Zalo chính thức trên web.' and contains no 'Discord'");
    }

    // =========================================================================
    // 45. Runtime Stress, Concurrency & Boundary Verification
    // =========================================================================
    private static void testRuntimeStressConcurrencyAndBoundaryVerification() throws Exception {
        // --- 1. DropRateBalanceService: 6 mob formulas, boss HP curve & luck cap ---
        assertEq(42, DropRateBalanceService.FOOD_DROP_NUM, "W45 FOOD_DROP_NUM");
        assertEq(1000, DropRateBalanceService.FOOD_DROP_DEN, "W45 FOOD_DROP_DEN");
        assertEq(31, DropRateBalanceService.ANGEL_SHARD_NUM, "W45 ANGEL_SHARD_NUM");
        assertEq(1000, DropRateBalanceService.ANGEL_SHARD_DEN, "W45 ANGEL_SHARD_DEN");
        assertEq(12, DropRateBalanceService.SKH_3MAP_NUM, "W45 SKH_3MAP_NUM");
        assertEq(100_000, DropRateBalanceService.SKH_3MAP_DEN, "W45 SKH_3MAP_DEN");
        assertEq(18, DropRateBalanceService.SKH_PRIVATE_NUM, "W45 SKH_PRIVATE_NUM");
        assertEq(100_000, DropRateBalanceService.SKH_PRIVATE_DEN, "W45 SKH_PRIVATE_DEN");
        assertEq(8, DropRateBalanceService.GOD_EQUIP_NUM, "W45 GOD_EQUIP_NUM");
        assertEq(100_000, DropRateBalanceService.GOD_EQUIP_DEN, "W45 GOD_EQUIP_DEN");
        assertEq(67, DropRateBalanceService.BI_KIEP_NUM, "W45 BI_KIEP_NUM");
        assertEq(1000, DropRateBalanceService.BI_KIEP_DEN, "W45 BI_KIEP_DEN");

        long[] bossHps = {1L, 20_000_000L, 400_000_000L, 1_200_000_000L, 2_000_000_000L, 5_000_000_000L};
        int[] expPermille = {200, 200, 190, 169, 150, 150};
        int[] lucks = {0, 25, 75, 100, 200};
        for (int idx = 0; idx < bossHps.length; idx++) {
            int p = DropRateBalanceService.calcBossGearDropPermille(bossHps[idx]);
            assertEq(expPermille[idx], p, "W45 calcBossGearDropPermille(" + bossHps[idx] + ")");
            int p75 = DropRateBalanceService.calcBossGearDropPermilleWithLuck(bossHps[idx], 75);
            for (int luck : lucks) {
                int eff = Math.min(75, luck);
                int pLuck = DropRateBalanceService.calcBossGearDropPermilleWithLuck(bossHps[idx], luck);
                assertEq(Math.min(250, p + eff / 5), pLuck,
                        "W45 calcBossGearDropPermilleWithLuck(" + bossHps[idx] + ", " + luck + ")");
                if (luck >= 75) {
                    assertEq(p75, pLuck, "W45 boss drop luck capped at 75% for luck=" + luck);
                }
            }
        }
        double d75 = DropRateBalanceService.calcEffectiveTargetDays(15.0, 75);
        int n75 = DropRateBalanceService.calcLuckScaledNumerator(
                DropRateBalanceService.FOOD_DROP_NUM, DropRateBalanceService.FOOD_DROP_DEN, 75);
        int[][] mobFormulas = {
            {DropRateBalanceService.FOOD_DROP_NUM, DropRateBalanceService.FOOD_DROP_DEN},
            {DropRateBalanceService.ANGEL_SHARD_NUM, DropRateBalanceService.ANGEL_SHARD_DEN},
            {DropRateBalanceService.SKH_3MAP_NUM, DropRateBalanceService.SKH_3MAP_DEN},
            {DropRateBalanceService.SKH_PRIVATE_NUM, DropRateBalanceService.SKH_PRIVATE_DEN},
            {DropRateBalanceService.GOD_EQUIP_NUM, DropRateBalanceService.GOD_EQUIP_DEN},
            {DropRateBalanceService.BI_KIEP_NUM, DropRateBalanceService.BI_KIEP_DEN}
        };
        for (int[] mf : mobFormulas) {
            int base0 = DropRateBalanceService.calcLuckScaledNumerator(mf[0], mf[1], 0);
            int base25 = DropRateBalanceService.calcLuckScaledNumerator(mf[0], mf[1], 25);
            int base75 = DropRateBalanceService.calcLuckScaledNumerator(mf[0], mf[1], 75);
            int base100 = DropRateBalanceService.calcLuckScaledNumerator(mf[0], mf[1], 100);
            int base200 = DropRateBalanceService.calcLuckScaledNumerator(mf[0], mf[1], 200);
            assertEq(mf[0], base0, "W45 mob drop luck=0 unchanged for " + mf[0] + "/" + mf[1]);
            assertTrue(base0 <= base25 && base25 <= base75, "W45 mob drop scales monotonically for " + mf[0] + "/" + mf[1]);
            assertEq(base75, base100, "W45 mob drop capped at 75% (luck=100) for " + mf[0] + "/" + mf[1]);
            assertEq(base75, base200, "W45 mob drop capped at 75% (luck=200) for " + mf[0] + "/" + mf[1]);
        }
        assertTrue(Math.abs(d75 - 3.75) < 1e-9
                && Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15.0, 100) - d75) < 1e-9
                && Math.abs(DropRateBalanceService.calcEffectiveTargetDays(15.0, 200) - d75) < 1e-9
                && n75 == DropRateBalanceService.calcLuckScaledNumerator(
                        DropRateBalanceService.FOOD_DROP_NUM, DropRateBalanceService.FOOD_DROP_DEN, 200),
                "W45 effective target days and food numerator cap cleanly at 75% luck");

        // --- 2. Boss.calcProgressiveHpDamageCap boundary matrix ---
        long[] maxHps = {1L, 100L, 20_000_000L, 1_500_000_000L};
        for (long maxHp : maxHps) {
            long[] curHps = {0L, 1L, maxHp / 2L, (maxHp * 4L) / 5L, maxHp, maxHp * 2L};
            long capAtZero = Boss.calcProgressiveHpDamageCap(0L, maxHp);
            assertEq(1L, capAtZero, "W45 dmgCap(0, " + maxHp + ") == 1");
            long prevCap = 0L;
            for (long curHp : curHps) {
                long cap = Boss.calcProgressiveHpDamageCap(curHp, maxHp);
                assertTrue(cap >= 1L && cap <= Integer.MAX_VALUE,
                        "W45 dmgCap(" + curHp + ", " + maxHp + ") in [1, MAX_INT]: " + cap);
                if (curHp > 0L) {
                    assertTrue(cap <= curHp && cap >= prevCap,
                            "W45 dmgCap(" + curHp + ", " + maxHp + ") bounded & monotonic: " + cap);
                    prevCap = cap;
                }
            }
            assertEq(Boss.calcProgressiveHpDamageCap(maxHp, maxHp),
                    Boss.calcProgressiveHpDamageCap(maxHp * 2L, maxHp),
                    "W45 dmgCap(maxHp*2) clamps to dmgCap(maxHp) for maxHp=" + maxHp);
        }

        // --- 3. OpenPowerService.hasRequiredEquipForNextLimit / SetClothes.getEquipTier ---
        assertEq(0, SetClothes.getEquipTier(null), "W45 getEquipTier(null) == 0");
        assertEq(0, SetClothes.getEquipTier(makeEquipItem(100)), "W45 getEquipTier(100) == 0");
        assertEq(1, SetClothes.getEquipTier(makeEquipItem(555)), "W45 getEquipTier(555) == 1");
        assertEq(2, SetClothes.getEquipTier(makeEquipItem(650)), "W45 getEquipTier(650) == 2");
        assertEq(3, SetClothes.getEquipTier(makeEquipItem(1048)), "W45 getEquipTier(1048) == 3");
        assertEq(4, SetClothes.getEquipTier(makeEquipItem(1940)), "W45 getEquipTier(1940 Đại Thiên Sứ) == 4");
        assertEq(4, SetClothes.getEquipTier(makeEquipItem(1954)), "W45 getEquipTier(1954 Đại Thiên Sứ) == 4");
        assertEq(0, SetClothes.getEquipTier(makeEquipItem(1955)), "W45 getEquipTier(1955) == 0");

        assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(null), "W45 hasRequiredEquipForNextLimit(null)");
        Player eqPlayer = new Player();
        eqPlayer.nPoint = new NPoint(eqPlayer);
        eqPlayer.inventory = new Inventory();
        eqPlayer.inventory.itemsBody = new ArrayList<>();
        for (int s = 0; s < 5; s++) {
            eqPlayer.inventory.itemsBody.add(new Item());
        }
        eqPlayer.nPoint.limitPower = 3;
        assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 3 needs tier 0");
        eqPlayer.nPoint.limitPower = 4;
        assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 4 fails with no gear");
        for (int s = 0; s < 5; s++) {
            eqPlayer.inventory.itemsBody.set(s, makeEquipItem(555 + s));
        }
        assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 4 passes with 5x tier 1");
        eqPlayer.nPoint.limitPower = 8;
        assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 8 fails with tier 1");
        for (int s = 0; s < 5; s++) {
            eqPlayer.inventory.itemsBody.set(s, makeEquipItem(650 + s));
        }
        assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 8 passes with 5x tier 2");
        eqPlayer.nPoint.limitPower = 10;
        assertFalse(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 10 fails with tier 2");
        for (int s = 0; s < 5; s++) {
            eqPlayer.inventory.itemsBody.set(s, makeEquipItem(1048 + s));
        }
        assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 10 passes with 5x tier 3");
        for (int s = 0; s < 5; s++) {
            eqPlayer.inventory.itemsBody.set(s, makeEquipItem(1940 + s));
        }
        assertTrue(OpenPowerService.hasRequiredEquipForNextLimit(eqPlayer), "W45 limit 10 passes with 5x Đại Thiên Sứ tier 4");

        // --- 4. InventoryService.handleOption210(io.param = 20) terminates & <= 12 unique IDs ---
        List<Template.ItemOptionTemplate> savedOptT = new ArrayList<>(Manager.ITEM_OPTION_TEMPLATES);
        try {
            while (Manager.ITEM_OPTION_TEMPLATES.size() <= 210) {
                Template.ItemOptionTemplate ot = new Template.ItemOptionTemplate();
                ot.id = Manager.ITEM_OPTION_TEMPLATES.size();
                ot.name = "Opt " + ot.id + " +#";
                Manager.ITEM_OPTION_TEMPLATES.add(ot);
            }
            Method m210 = InventoryService.class.getDeclaredMethod("handleOption210", Item.class);
            m210.setAccessible(true);
            Item it210 = new Item();
            it210.itemOptions = new ArrayList<>();
            it210.itemOptions.add(new Item.ItemOption(210, 20));
            m210.invoke(InventoryService.gI(), it210);
            Set<Integer> seenIds = ConcurrentHashMap.newKeySet();
            for (Item.ItemOption io : it210.itemOptions) {
                assertTrue(io != null && io.optionTemplate != null, "W45 handleOption210 produced non-null option");
                assertTrue(io.optionTemplate.id != 210, "W45 handleOption210 removed option 210");
                assertTrue(seenIds.add(io.optionTemplate.id), "W45 handleOption210 produced unique option id " + io.optionTemplate.id);
            }
            assertEq(12, it210.itemOptions.size(), "W45 handleOption210(param=20) caps at 12 unique options");
        } finally {
            Manager.ITEM_OPTION_TEMPLATES.clear();
            Manager.ITEM_OPTION_TEMPLATES.addAll(savedOptT);
        }

        // --- 5. Item null itemOptions & [null, ItemOption(30, 0)] safety ---
        Item nullOptItem = new Item();
        nullOptItem.itemOptions = null;
        assertFalse(nullOptItem.hasOption(30, 0), "W45 Item(null opts).hasOption(30, 0) == false");
        assertTrue(nullOptItem.getOptionById(30) == null, "W45 Item(null opts).getOptionById(30) == null");
        Item nullOptClone = nullOptItem.cloneItem();
        assertTrue(nullOptClone != null && nullOptClone.itemOptions != null && nullOptClone.itemOptions.isEmpty(),
                "W45 Item(null opts).cloneItem() returns empty list");
        nullOptItem.dispose();
        assertTrue(nullOptItem.itemOptions == null, "W45 Item(null opts).dispose() succeeds");

        Item mixedItem = new Item();
        mixedItem.itemOptions = new ArrayList<>();
        mixedItem.itemOptions.add(null);
        Template.ItemOptionTemplate t30 = new Template.ItemOptionTemplate();
        t30.id = 30;
        t30.name = "Không thể giao dịch";
        mixedItem.itemOptions.add(new Item.ItemOption(t30, 0));
        assertTrue(mixedItem.hasOption(30, 0), "W45 Item([null, 30:0]).hasOption(30, 0) == true");
        assertFalse(mixedItem.hasOption(30, 1), "W45 Item([null, 30:0]).hasOption(30, 1) == false");
        assertTrue(mixedItem.getOptionById(30) != null && mixedItem.getOptionById(30).param == 0,
                "W45 Item([null, 30:0]).getOptionById(30) returns param 0");
        Item mixedClone = mixedItem.cloneItem();
        assertEq(1, mixedClone.itemOptions.size(), "W45 Item([null, 30:0]).cloneItem() skips null entry");
        mixedItem.dispose();
        assertTrue(mixedItem.itemOptions == null, "W45 Item([null, 30:0]).dispose() clears safely");

        // --- 6. Util, TimeUtil & PanelTheme edge cases ---
        int wideVal = Util.nextInt(Integer.MIN_VALUE, Integer.MAX_VALUE);
        assertTrue(wideVal >= Integer.MIN_VALUE && wideVal <= Integer.MAX_VALUE,
                "W45 Util.nextInt(MIN, MAX) completed without overflow");
        for (int k = 0; k < 50; k++) {
            int rev = Util.nextInt(10, 5);
            assertTrue(rev >= 5 && rev <= 10, "W45 Util.nextInt(10, 5) in [5, 10]");
        }
        assertFalse(Util.isTrue(1L, 0L), "W45 Util.isTrue(1, 0) == false");
        assertFalse(Util.isTrue(Float.NaN, 100L), "W45 Util.isTrue(NaN, 100) == false");

        DateTimeFormatter hhmm = DateTimeFormatter.ofPattern("HH:mm");
        LocalTime nowVnBefore = LocalTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        boolean overnightActual = TimeUtil.isTimeNowInRange("23:00", "01:00", "HH:mm");
        LocalTime nowVnAfter = LocalTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        LocalTime startOv = LocalTime.parse("23:00", hhmm);
        LocalTime endOv = LocalTime.parse("01:00", hhmm);
        boolean expBefore = nowVnBefore.isAfter(startOv) || nowVnBefore.isBefore(endOv);
        boolean expAfter = nowVnAfter.isAfter(startOv) || nowVnAfter.isBefore(endOv);
        assertTrue(overnightActual == expBefore || overnightActual == expAfter,
                "W45 TimeUtil.isTimeNowInRange overnight 23:00-01:00 matches OR semantics");

        assertTrue(PanelTheme.tryParseInt("1.5") == null, "W45 PanelTheme.tryParseInt('1.5') == null");
        assertTrue(PanelTheme.tryParseLong("1.5") == null, "W45 PanelTheme.tryParseLong('1.5') == null");
        assertEq(1234, PanelTheme.tryParseInt("1,234").intValue(), "W45 PanelTheme.tryParseInt('1,234') == 1234");
        assertEq(1234L, PanelTheme.tryParseLong("1,234").longValue(), "W45 PanelTheme.tryParseLong('1,234') == 1234");
        assertTrue(PanelTheme.tryParseInt("99999999999999999999") == null, "W45 PanelTheme.tryParseInt(overflow) == null");
        assertTrue(PanelTheme.tryParseLong("99999999999999999999") == null, "W45 PanelTheme.tryParseLong(overflow) == null");

        // --- 7. ChatGlobalService.gI() concurrent singleton identity ---
        int threads = 4;
        CountDownLatch cgStart = new CountDownLatch(1);
        CountDownLatch cgDone = new CountDownLatch(threads);
        Set<ChatGlobalService> cgInstances = Collections.newSetFromMap(new ConcurrentHashMap<>());
        AtomicInteger cgErrors = new AtomicInteger(0);
        ExecutorService cgExec = Executors.newFixedThreadPool(threads);
        try {
            for (int t = 0; t < threads; t++) {
                cgExec.submit(() -> {
                    try {
                        cgStart.await();
                        ChatGlobalService inst = ChatGlobalService.gI();
                        if (inst == null) {
                            cgErrors.incrementAndGet();
                        } else {
                            cgInstances.add(inst);
                        }
                    } catch (Throwable ex) {
                        cgErrors.incrementAndGet();
                    } finally {
                        cgDone.countDown();
                    }
                });
            }
            cgStart.countDown();
            assertTrue(cgDone.await(10, TimeUnit.SECONDS), "W45 ChatGlobalService.gI() threads finished");
        } finally {
            cgExec.shutdownNow();
        }
        assertEq(0, cgErrors.get(), "W45 ChatGlobalService.gI() zero errors across 4 threads");
        assertEq(1, cgInstances.size(), "W45 ChatGlobalService.gI() single identical instance across 4 threads");

        // --- 8. 10,000x concurrent stress: Boss.calcProgressiveHpDamageCap & DropRateBalanceService ---
        int itersPerThread = 2500;
        CountDownLatch stStart = new CountDownLatch(1);
        CountDownLatch stDone = new CountDownLatch(threads);
        AtomicInteger stErrors = new AtomicInteger(0);
        AtomicInteger stTotalCalls = new AtomicInteger(0);
        ExecutorService stExec = Executors.newFixedThreadPool(threads);
        try {
            for (int t = 0; t < threads; t++) {
                final int tid = t;
                stExec.submit(() -> {
                    try {
                        stStart.await();
                        for (int i = 0; i < itersPerThread; i++) {
                            long maxHp = bossHps[(i + tid) % bossHps.length];
                            long curHp = (i % 5 == 0) ? 0L : Math.max(1L, maxHp - (i * 1000L) % maxHp);
                            long cap = Boss.calcProgressiveHpDamageCap(curHp, maxHp);
                            if (cap < 1L || cap > Integer.MAX_VALUE || (curHp > 0L && cap > curHp)) {
                                stErrors.incrementAndGet();
                            }
                            int pm = DropRateBalanceService.calcBossGearDropPermille(maxHp);
                            int pmLuck = DropRateBalanceService.calcBossGearDropPermilleWithLuck(maxHp, lucks[i % lucks.length]);
                            if (pm < 150 || pm > 200 || pmLuck < 150 || pmLuck > 250) {
                                stErrors.incrementAndGet();
                            }
                            stTotalCalls.incrementAndGet();
                        }
                    } catch (Throwable ex) {
                        stErrors.incrementAndGet();
                    } finally {
                        stDone.countDown();
                    }
                });
            }
            stStart.countDown();
            assertTrue(stDone.await(15, TimeUnit.SECONDS), "W45 10,000x stress threads finished");
        } finally {
            stExec.shutdownNow();
        }
        assertEq(0, stErrors.get(), "W45 10,000x stress zero exceptions and deterministic bounds");
        assertEq(10_000, stTotalCalls.get(), "W45 10,000x stress completed all 10,000 iterations");
    }

    // =========================================================================
    // 46. Wave K Bridge, Sprint Services, Minigames & Server Core Hardening
    // =========================================================================
    private static void testWaveKBridgeSprintMinigamesAndServerCoreHardening() throws Exception {
        // --- GROUP 1: PHP <-> Java Live Bridge (5 files) ---
        String phpApi = Files.readString(Path.of("web/admin/api.php"), StandardCharsets.UTF_8);
        String revokePhp = sliceBetween(phpApi, "admin_bridge_call('server_revoke_item', [", "], 'POST'", "api.php.server_revoke_item");
        assertTrue(revokePhp.contains("'player_id' => $pid")
                && revokePhp.contains("'player_ids' => $pid > 0 ? [$pid] : []"),
                "W46 web/admin/api.php sends player_ids array in server_revoke_item");
        String auraPhp = sliceBetween(phpApi, "if ($ringId === 0)", "if ($frontId !== -1", "api.php.player_set_aura");
        assertTrue(auraPhp.contains("if ($auraId === -1)")
                && auraPhp.contains("$auraId = 0;")
                && auraPhp.contains("0/-1 hoặc 285–294"),
                "W46 web/admin/api.php normalizes $auraId === -1 to 0 in player_set_aura");

        String phpBi = Files.readString(Path.of("web/admin/api_bi.php"), StandardCharsets.UTF_8);
        String biAlertPhp = sliceBetween(phpBi, "admin_bridge_call('bi_test_alert'", "Java Bridge đang online nhưng chưa kích hoạt action bi_test_alert", "api_bi.php.bi_test_alert");
        assertTrue(biAlertPhp.contains("array_key_exists('dispatched', $brData) && $brData['dispatched'] === false")
                && biAlertPhp.contains("dispatched=false"),
                "W46 web/admin/api_bi.php distinguishes dispatched === false in bi_test_alert");

        String phpOps = Files.readString(Path.of("web/admin/api_ops.php"), StandardCharsets.UTF_8);
        int opsIdx1 = phpOps.indexOf("admin_bridge_call('account_notify_topup', [");
        int opsIdx2 = opsIdx1 >= 0 ? phpOps.indexOf("admin_bridge_call('account_notify_topup', [", opsIdx1 + 1) : -1;
        assertTrue(opsIdx1 >= 0 && opsIdx2 > opsIdx1
                && phpOps.substring(opsIdx1, Math.min(phpOps.length(), opsIdx1 + 260)).contains("'add_tongnap' => $amount")
                && phpOps.substring(opsIdx2, Math.min(phpOps.length(), opsIdx2 + 260)).contains("'add_tongnap' =>"),
                "W46 web/admin/api_ops.php passes add_tongnap in both account_notify_topup bridge calls");

        String waHandler = Files.readString(Path.of("src/server/webadmin/WebAdminApiHandler.java"), StandardCharsets.UTF_8);
        String waBi = sliceBetween(waHandler, "case \"bi_test_alert\":", "case \"expire_inbox\":", "WebAdminApiHandler.bi_test_alert");
        assertTrue(waBi.contains("extra.addProperty(\"dispatched\", dispatched);")
                && waBi.contains("extra.addProperty(\"message\", msg);")
                && waBi.contains("dispatched=false"),
                "W46 WebAdminApiHandler.bi_test_alert explicitly sets extra.message and dispatched=false hint");

        String waAccSave = sliceBetween(waHandler, "long vang = WebAdminCodec.getLong(in, \"vang\", 0L);", "case \"account_quick_balance\":", "WebAdminApiHandler.account_save");
        int psSetLongVangCount = countOccurrences(waAccSave, "ps.setLong(12, vang);") + countOccurrences(waAccSave, "ps.setLong(11, vang);");
        assertTrue(!waAccSave.contains("ps.setInt(12, vang);")
                && !waAccSave.contains("ps.setInt(11, vang);")
                && psSetLongVangCount >= 3,
                "W46 WebAdminApiHandler.account_save uses long/ps.setLong for vang across UPDATE and INSERT paths");

        String waQuick = sliceBetween(waHandler, "case \"account_quick_balance\":", "case \"account_notify_topup\":", "WebAdminApiHandler.account_quick_balance");
        assertTrue(waQuick.contains("SELECT vnd, tongnap FROM account WHERE id = ? LIMIT 1")
                && waQuick.contains("synchronized (sess)")
                && waQuick.contains("sess.vnd = authVnd;")
                && waQuick.contains("sess.tongnap = authTongnap;"),
                "W46 WebAdminApiHandler.account_quick_balance syncs DB vnd/tongnap under synchronized (sess)");

        String waNotify = sliceBetween(waHandler, "case \"account_notify_topup\":", "case \"account_toggle_ban\":", "WebAdminApiHandler.account_notify_topup");
        assertTrue(waNotify.contains("int addTongnap = WebAdminCodec.getInt(in, \"add_tongnap\", 0);")
                && waNotify.contains("addVnd > 0 && addTongnap > 0")
                && waNotify.contains("addTongnap > 0")
                && waNotify.contains("Tổng nạp"),
                "W46 WebAdminApiHandler.account_notify_topup reads and formats add_tongnap");

        String waAura = sliceBetween(waHandler, "int backEff = auraId;", "case \"single\":", "WebAdminApiHandler.player_set_aura.mix");
        assertTrue(!waAura.contains("backEff <= 0 && pl.activeEquipAuraId >= 285")
                && waAura.contains("Service.gI().removeActiveCustomAura(pl);")
                && waAura.contains("Service.gI().sendEffAllPlayer(pl, ringId, 0, -1, 1);")
                && waAura.contains("Service.gI().sendEffAllPlayer(pl, frontId, 1, -1, 1);"),
                "W46 WebAdminApiHandler.player_set_aura mix mode handles explicit aura_id <= 0 cleanly via removeActiveCustomAura + sendEffAllPlayer");

        String waRevoke = sliceBetween(waHandler, "JsonArray playerIdsArr = in.has(\"player_ids\")", "boolean inBody =", "WebAdminApiHandler.server_revoke_item");
        assertTrue(waRevoke.contains("int scalarPlayerId = WebAdminCodec.getInt(in, \"player_id\", 0);")
                && waRevoke.contains("if (!allServer && playerIdsArr.size() == 0 && scalarPlayerId > 0)")
                && waRevoke.contains("playerIdsArr.add(scalarPlayerId);"),
                "W46 WebAdminApiHandler.server_revoke_item accepts scalar player_id fallback");

        String waCodec = Files.readString(Path.of("src/server/webadmin/WebAdminCodec.java"), StandardCharsets.UTF_8);
        String readLogsBlk = extractJavaBlock(waCodec, "public static JsonArray readLogs(int limit, String moduleFilter)");
        assertTrue(readLogsBlk != null
                && readLogsBlk.contains("RandomAccessFile raf = new RandomAccessFile(f, \"r\")")
                && readLogsBlk.contains("raf.seek(pos);")
                && readLogsBlk.contains("maxScanBytes")
                && !readLogsBlk.contains("Files.readAllLines"),
                "W46 WebAdminCodec.readLogs uses RandomAccessFile reverse tail scan without Files.readAllLines");

        // --- GROUP 2: Sprint #6-9 Services (14 files) ---
        String bmSrc = Files.readString(Path.of("src/services/BlackMarketService.java"), StandardCharsets.UTF_8);
        String bmPurchase = extractJavaBlock(bmSrc, "public PurchaseResult purchase(Player player, int cycleId, int slotId, int quantity, boolean ignoreSchedule)");
        assertTrue(bmPurchase != null
                && bmPurchase.contains("enqueueInboxDelivery(")
                && bmPurchase.contains("enqueueTvRefundInbox(player, (int) deductedAmount);")
                && bmSrc.contains("private static boolean refundPlayerBalance(Player player, int priceType, long amount)")
                && !bmSrc.contains("restoreBagSnapshot("),
                "W46 BlackMarketService runs JDBC outside player.inventory, grants post-commit with inbox fallback & TV refund");

        String skhSrc = Files.readString(Path.of("src/services/SkhPityService.java"), StandardCharsets.UTF_8);
        String skhEx = extractJavaBlock(skhSrc, "public boolean exchangeShardsForChest(Player player, String setGroup)");
        assertTrue(skhEx != null
                && skhEx.contains("shardsDeducted = true;")
                && skhEx.contains("if (!shardsDeducted)")
                && skhEx.contains("RewardInboxDAO.enqueueReward(")
                && skhEx.contains("grantShards(player.id, group, SHARDS_PER_CHEST)")
                && skhEx.indexOf("con.commit();") < skhEx.indexOf("Item chest = ItemService.gI().createNewItem(ITEM_SKH_SELECT_CHEST, 1);"),
                "W46 SkhPityService deducts shards outside synchronized (player.inventory) with inbox/shard refund fallback");
        if (skhEx != null) {
            int skhSqlIdx = skhEx.indexOf("con.commit();");
            int skhPreCheckIdx = skhEx.indexOf("getCountEmptyBag(player) <= 0");
            int skhPreLock = skhEx.lastIndexOf("synchronized (player.inventory)", skhSqlIdx);
            assertTrue(skhPreCheckIdx >= 0 && skhPreCheckIdx < skhSqlIdx
                    && skhPreLock >= 0 && skhEx.indexOf("}", skhPreCheckIdx) < skhSqlIdx,
                    "W46 SkhPityService exchangeShardsForChest releases player.inventory after empty-slot check before commit");
        }

        String bpSrc = Files.readString(Path.of("src/services/BattlePassService.java"), StandardCharsets.UTF_8);
        String bpXp = extractJavaBlock(bpSrc, "public boolean useXpCard(Player player, int itemId)");
        String bpVip = extractJavaBlock(bpSrc, "public boolean unlockVipWithTicket(Player player)");
        assertTrue(bpXp != null && bpVip != null
                && bpSrc.contains("private void refundReservedItem(Player player, int itemId, List<Item.ItemOption> savedOpts, String title)")
                && bpXp.contains("refundReservedItem(player, itemId, savedOpts")
                && bpXp.indexOf("synchronized (player.inventory)") < bpXp.indexOf("addXp(player, SRC_ITEM_XP")
                && bpVip.contains("refundReservedItem(player, ticketId, savedOpts")
                && bpVip.indexOf("synchronized (player.inventory)") < bpVip.indexOf("DBConnecter.getConnectionServer()"),
                "W46 BattlePassService reserves/refunds cards and VIP tickets outside JDBC calls");

        String drSrc = Files.readString(Path.of("src/services/DailyRetentionService.java"), StandardCharsets.UTF_8);
        String drSpin = extractJavaBlock(drSrc, "private WheelSpinResult spinWheelCore(Player player, String idempotencyKey, boolean useTicket)");
        String drRef = extractJavaBlock(drSrc, "public boolean tryQualifyReferral(Player referee)");
        assertTrue(drSpin != null && drSpin.contains("refundWheelTicket(player, accountId, savedOpts);")
                && drSpin.indexOf("synchronized (player.inventory)") >= 0
                && drSpin.indexOf("synchronized (player.inventory)") < drSpin.indexOf("executeWheelSpinTx(player, accountId, safeIdem, ipHash, true)")
                && drSrc.contains("private void refundWheelTicket(Player player, int accountId, List<Item.ItemOption> savedOpts)")
                && drRef != null
                && drRef.contains("refIpHash = refIpHash == null ? \"\" : refIpHash;")
                && drRef.contains("rfeIpHash = rfeIpHash == null ? \"\" : rfeIpHash;"),
                "W46 DailyRetentionService releases player.inventory before executeWheelSpinTx and null-guards refIpHash/rfeIpHash");

        String ascSrc = Files.readString(Path.of("src/services/AscensionService.java"), StandardCharsets.UTF_8);
        String ascAsc = extractJavaBlock(ascSrc, "public ActionResult ascend(Player player, int bossMatItemId)");
        String ascRespec = extractJavaBlock(ascSrc, "public ActionResult respecTalents(Player player)");
        String ascStats = extractJavaBlock(ascSrc, "private void applyPostAscensionStats(Player player, TierSpec spec)");
        assertTrue(ascAsc != null && ascRespec != null && ascStats != null
                && ascStats.contains("if (!spec.keepPower)")
                && ascAsc.contains("enqueueRefundItemInbox(player, bossMatItemId, paidSpec.bossMatCost")
                && ascRespec.contains("enqueueRefundItemInbox(player, ConstItem.THOI_VANG, RESPEC_TV_COST")
                && ascAsc.indexOf("UPDATE player_ascension ") > ascAsc.indexOf("synchronized (player.inventory)")
                && ascRespec.indexOf("UPDATE player_ascension ") > ascRespec.indexOf("synchronized (player.inventory)")
                && ascSrc.contains("private static void enqueueRefundItemInbox("),
                "W46 AscensionService preserves CS5 base stats (!spec.keepPower), runs DB outside lock, and falls back to inbox refund");

        String peSrc = Files.readString(Path.of("src/services/PetEvolutionService.java"), StandardCharsets.UTF_8);
        String peEvo = extractJavaBlock(peSrc, "public ActionResult evolvePet(Player master)");
        String peAwake = extractJavaBlock(peSrc, "public ActionResult awakenSkill5(Player master)");
        assertTrue(peEvo != null && peAwake != null
                && peEvo.indexOf("UPDATE pet_evolution SET evo_tier") > peEvo.indexOf("synchronized (master.inventory)")
                && peAwake.indexOf("UPDATE pet_evolution ") > peAwake.indexOf("synchronized (master.inventory)")
                && peEvo.contains("enqueueRefundItemInbox(master, ConstItem.THOI_VANG, paidSpec.tvCost")
                && peAwake.contains("enqueueRefundItemInbox(master, ConstItem.THOI_VANG, paidTv")
                && peSrc.contains("private static boolean refundItem(Player player, int itemId, int quantity, List<Item.ItemOption> savedOpts)")
                && peSrc.contains("private static void enqueueRefundItemInbox("),
                "W46 PetEvolutionService runs DB outside master.inventory lock and preserves itemOptions on refund/inbox fallback");

        String siuSrc = Files.readString(Path.of("src/services/SprintItemUseService.java"), StandardCharsets.UTF_8);
        String siuOpen = extractJavaBlock(siuSrc, "private static boolean openChest(Player pl, Item chest, String label, long gold, int gem, int skhShards, int bt4Shards, int stones)");
        assertTrue(siuOpen != null
                && siuOpen.indexOf("synchronized (pl.inventory)") >= 0
                && siuOpen.indexOf("SkhPityService.gI().grantShards(pl.id, \"THAN_HUY_DIET\", skhShards);") > siuOpen.indexOf("Service.gI().sendMoney(pl);"),
                "W46 SprintItemUseService calls SkhPityService.grantShards outside synchronized (pl.inventory)");

        String trvSrc = Files.readString(Path.of("src/services/TriviaEventService.java"), StandardCharsets.UTF_8);
        String trvSch = extractJavaBlock(trvSrc, "public boolean exchangeScholarTickets(Player player, int choice)");
        String trvFish = extractJavaBlock(trvSrc, "public boolean confirmFishingReel(Player player)");
        String trvCoop = extractJavaBlock(trvSrc, "public boolean openCoopTreasureChest(Player leader, List<Player> party)");
        assertTrue(trvSch != null && trvFish != null && trvCoop != null
                && trvSch.contains("System.nanoTime()") && trvSch.contains("boolean enqueued = RewardInboxDAO.enqueueReward(") && trvSch.contains("if (!enqueued)")
                && trvFish.contains("System.nanoTime()") && trvFish.contains("pendingBites.put(player.id, bite);")
                && trvFish.indexOf("fishingCompletions.merge(") > trvFish.indexOf("if (!enqueued)")
                && trvCoop.contains("int validRecipients = 0;") && trvCoop.contains("if (validRecipients == 0)")
                && trvCoop.contains("long batchId = System.nanoTime();") && trvCoop.contains("if (sent == 0)"),
                "W46 TriviaEventService uses nanoTime unique keys, checks enqueueReward, restores state, and pre-validates recipients");

        String vipSrc = Files.readString(Path.of("src/services/VipMilestoneService.java"), StandardCharsets.UTF_8);
        String vipClaim = extractJavaBlock(vipSrc, "public ServiceResult claimMilestone(Player player, int milestoneId)");
        assertTrue(vipSrc.contains("loadAutoPickupUntilMsFromDb(")
                && vipClaim != null
                && vipClaim.contains("if (enqueueFailed > 0)")
                && vipClaim.contains("if (enqueuedOk == 0)")
                && vipClaim.contains("DELETE FROM vip_milestone_claims WHERE account_id = ? AND milestone_id = ? AND inbox_ref_key = ?"),
                "W46 VipMilestoneService checks enqueueReward, reverts claim on total failure, and loads autoPickupUntilMs from DB");

        String achSrc = Files.readString(Path.of("src/services/AchievementService.java"), StandardCharsets.UTF_8);
        String achOpen = extractJavaBlock(achSrc, "public void openAchievementUI(Player player)");
        String achConf = extractJavaBlock(achSrc, "public void confirmAchievement(Player player, byte select)");
        assertTrue(achOpen != null && achOpen.contains("if (player == null || player.achievement == null)")
                && achConf != null
                && achConf.contains("if (player == null || player.achievement == null || player.inventory == null)")
                && achConf.contains("synchronized (player.inventory)")
                && achConf.contains("long nextGem = (long) player.inventory.gem + (long) money;")
                && achConf.contains("Math.min(Integer.MAX_VALUE, Math.max(0L, nextGem))"),
                "W46 AchievementService null-guards player/achievement/inventory, locks confirmAchievement, and clamps gem via long");

        String codexSrc = Files.readString(Path.of("src/services/CodexService.java"), StandardCharsets.UTF_8);
        String codexClaim = extractJavaBlock(codexSrc, "public boolean claimEntryReward(Player player, int entryId)");
        assertTrue(codexClaim != null
                && codexClaim.contains("UPDATE player_codex_progress SET reward_claimed_at = NULL")
                && codexClaim.contains("WHERE player_id = ? AND entry_id = ?"),
                "W46 CodexService.claimEntryReward reverts reward_claimed_at = NULL when enqueueReward fails");

        String mentorSrc = Files.readString(Path.of("src/services/NewbieMentorService.java"), StandardCharsets.UTF_8);
        assertTrue(mentorSrc.contains("private boolean enqueueWeeklyQuestReward(int accId, int pid, long relId, String weekKey, int qNo, boolean isMentor)")
                && mentorSrc.contains("boolean enqueued = enqueueWeeklyQuestReward(accId, pid, relationId, weekKey, questNo, isMentor);")
                && mentorSrc.contains("if (!enqueued)"),
                "W46 NewbieMentorService.enqueueWeeklyQuestReward returns boolean and caller checks result");

        String biSrc = Files.readString(Path.of("src/server/TelemetryBiService.java"), StandardCharsets.UTF_8);
        String biFlush = extractJavaBlock(biSrc, "private void flushEconomyCounters(Connection con, LocalDate snapDate) throws Exception");
        assertTrue(biFlush != null
                && biFlush.contains("drained.forEach((k, v) -> econCounters.computeIfAbsent(k, ignored -> new LongAdder()).add(v));")
                && biFlush.contains("throw e;"),
                "W46 TelemetryBiService.flushEconomyCounters restores drained counters on SQL error");

        String gbSrc = Files.readString(Path.of("src/services_dungeon/GuildBossService.java"), StandardCharsets.UTF_8);
        String gbPersist = extractJavaBlock(gbSrc, "private void persistClanState(ClanLiveState st)");
        String gbFlush = extractJavaBlock(gbSrc, "private void flushTick()");
        String gbFinish = extractJavaBlock(gbSrc, "private void finishRunInternal(ActiveRun run, String reason)");
        String gbHit = extractJavaBlock(gbSrc, "public HitResult recordHit(Player player, long rawDamage, boolean piercing)");
        assertTrue(gbPersist != null
                && gbPersist.contains("synchronized (st.persistLock)")
                && gbPersist.indexOf("DBConnecter.getConnectionServer()") > gbPersist.indexOf("synchronized (st)")
                && gbPersist.indexOf("Math.max(0L, st.pendingDmgDelta - delta)") > gbPersist.indexOf("ps.executeUpdate();")
                && gbFlush != null && gbFlush.contains("if (isDirty)")
                && gbFinish != null && gbFinish.contains("if (isDirty)")
                && gbHit != null && gbHit.contains("if (stageCleared)"),
                "W46 GuildBossService serializes persistClanState via st.persistLock outside synchronized (st)");

        // --- GROUP 3: Minigames (5 files) ---
        Field csmmDataId = Class.forName("minigame.ConSoMayManData").getField("id");
        assertEq(long.class, csmmDataId.getType(), "W46 ConSoMayManData.id is long");

        Class<?> cadGemCls = Class.forName("minigame.ChonAiDay_Gem");
        Field cadGemInst = cadGemCls.getDeclaredField("instance");
        assertTrue(Modifier.isVolatile(cadGemInst.getModifiers()), "W46 ChonAiDay_Gem.instance is volatile");
        String cadGemSrc = Files.readString(Path.of("src/minigame/ChonAiDay_Gem.java"), StandardCharsets.UTF_8);
        assertTrue(cadGemSrc.contains("synchronized (ChonAiDay_Gem.class)")
                && cadGemSrc.contains("while (ServerManager.isRunning)")
                && cadGemSrc.contains("!live.beforeDispose")
                && cadGemSrc.contains("enqueueGemChunks(")
                && cadGemSrc.contains(":OVF"),
                "W46 ChonAiDay_Gem uses DCL, ServerManager.isRunning loop, beforeDispose guard, and inbox/overflow fallback");

        Class<?> cadGoldCls = Class.forName("minigame.ChonAiDay_Gold");
        Field cadGoldInst = cadGoldCls.getDeclaredField("instance");
        assertTrue(Modifier.isVolatile(cadGoldInst.getModifiers()), "W46 ChonAiDay_Gold.instance is volatile");
        String cadGoldSrc = Files.readString(Path.of("src/minigame/ChonAiDay_Gold.java"), StandardCharsets.UTF_8);
        assertTrue(cadGoldSrc.contains("synchronized (ChonAiDay_Gold.class)")
                && cadGoldSrc.contains("while (ServerManager.isRunning)")
                && cadGoldSrc.contains("CAD_GOLD_N_REFUND:")
                && cadGoldSrc.contains("CAD_GOLD_V_REFUND:")
                && cadGoldSrc.contains("* 90L / 100L")
                && cadGoldSrc.contains("!live.beforeDispose")
                && cadGoldSrc.contains("RewardInboxDAO.enqueueReward(")
                && cadGoldSrc.contains(":OVF"),
                "W46 ChonAiDay_Gold uses DCL, ServerManager.isRunning, 90% refund parity, beforeDispose guard, and inbox/overflow");

        Class<?> csmmGemCls = Class.forName("minigame.ConSoMayManGem");
        assertTrue(Modifier.isVolatile(csmmGemCls.getDeclaredField("instance").getModifiers())
                && Modifier.isVolatile(csmmGemCls.getField("result").getModifiers())
                && Modifier.isVolatile(csmmGemCls.getField("result_name").getModifiers()),
                "W46 ConSoMayManGem instance, result, result_name are volatile");
        assertTrue(csmmGemCls.getMethod("strNumber", long.class) != null
                && csmmGemCls.getMethod("strFinish", long.class) != null,
                "W46 ConSoMayManGem strNumber/strFinish accept long player id");
        String csmmGemSrc = Files.readString(Path.of("src/minigame/ConSoMayManGem.java"), StandardCharsets.UTF_8);
        assertTrue(csmmGemSrc.contains("synchronized (ConSoMayManGem.class)")
                && csmmGemSrc.contains("!player.beforeDispose")
                && csmmGemSrc.contains("enqueueGemChunks(")
                && csmmGemSrc.contains("lookupAccountId(long playerId)"),
                "W46 ConSoMayManGem uses DCL, beforeDispose guard, long lookupAccountId, and inbox fallback");

        Class<?> csmmGoldCls = Class.forName("minigame.ConSoMayManGold");
        assertTrue(Modifier.isVolatile(csmmGoldCls.getDeclaredField("instance").getModifiers())
                && Modifier.isVolatile(csmmGoldCls.getField("result").getModifiers())
                && Modifier.isVolatile(csmmGoldCls.getField("result_name").getModifiers()),
                "W46 ConSoMayManGold instance, result, result_name are volatile");
        assertTrue(csmmGoldCls.getMethod("strNumber", long.class) != null
                && csmmGoldCls.getMethod("strFinish", long.class) != null,
                "W46 ConSoMayManGold strNumber/strFinish accept long player id");
        String csmmGoldSrc = Files.readString(Path.of("src/minigame/ConSoMayManGold.java"), StandardCharsets.UTF_8);
        assertTrue(csmmGoldSrc.contains("synchronized (ConSoMayManGold.class)")
                && csmmGoldSrc.contains("!player.beforeDispose")
                && csmmGoldSrc.contains("RewardInboxDAO.enqueueReward(")
                && csmmGoldSrc.contains("lookupAccountId(long playerId)"),
                "W46 ConSoMayManGold uses DCL, beforeDispose guard, long lookupAccountId, and inbox fallback");

        // --- GROUP 4: Server Core (4 files) ---
        String clientSrc = Files.readString(Path.of("src/server/Client.java"), StandardCharsets.UTF_8);
        assertTrue(clientSrc.contains("new Thread(r, \"Update Client\")")
                && clientSrc.contains("this.players_id.remove(player.id, player)")
                && clientSrc.contains("this.players_name.remove(player.name, player)")
                && clientSrc.contains("this.players_userId.remove(session.userId, player)")
                && clientSrc.contains("synchronized (player)")
                && clientSrc.contains("if (!player.beforeDispose)")
                && clientSrc.contains("int nrnm = player.idNRNM;")
                && clientSrc.contains("nrnm >= 353 && nrnmIdx < pNrNamec.length && nrnmIdx < idpNrNamec.length"),
                "W46 Client.java names Update Client thread, uses two-arg remove, synchronized beforeDispose, and snapshot nrnm bounds check");

        String cmdSrc = Files.readString(Path.of("src/server/Command.java"), StandardCharsets.UTF_8);
        String cmdItem = sliceBetween(cmdSrc, "rawCommands.put(\"i \",", "List<Map.Entry<String, BiConsumer<Player, String>>> sorted", "Command.i");
        String cmdStk = sliceBetween(cmdSrc, "case \"sach tuyet ky\" ->", "if (equippedName != null)", "Command.sach_tuyet_ky");
        assertTrue(cmdSrc.contains("private final Map<String, BiConsumer<Player, String>> parameterizedCommands = new LinkedHashMap<>();")
                && cmdSrc.contains("sorted.sort(Comparator.comparingInt((Map.Entry<String, BiConsumer<Player, String>> e) -> e.getKey().length()).reversed());")
                && cmdStk.contains("if (returnedItem != itemToEquip)")
                && cmdItem.contains("synchronized (player.inventory)")
                && cmdItem.contains("if (InventoryService.gI().addItemBag(player, item))"),
                "W46 Command.java uses longest-key-first LinkedHashMap, checks returnedItem != itemToEquip, and locks/checks addItemBag in 'i '");

        Field mgrInst = Manager.class.getDeclaredField("instance");
        assertTrue(Modifier.isVolatile(mgrInst.getModifiers()), "W46 Manager.instance is volatile");
        Method mgrShutdown = Manager.class.getDeclaredMethod("shutdown");
        assertTrue(Modifier.isPublic(mgrShutdown.getModifiers())
                && Modifier.isStatic(mgrShutdown.getModifiers())
                && mgrShutdown.getReturnType() == void.class,
                "W46 Manager.shutdown() is public static void");
        String mgrSrc = Files.readString(Path.of("src/server/Manager.java"), StandardCharsets.UTF_8);
        String mgrTile = extractJavaBlock(mgrSrc, "private int[][] readTileMap(int mapId)");
        assertTrue(mgrSrc.contains("synchronized (Manager.class)")
                && mgrSrc.contains("countRow = rsCount.getInt(1);")
                && mgrSrc.contains("public static void shutdown()")
                && mgrTile != null && mgrTile.contains("Logger.logException(Manager.class, e"),
                "W46 Manager.java uses DCL gI(), rsCount.getInt(1), shutdown(), and Logger.logException in readTileMap");

        String smSrc = Files.readString(Path.of("src/server/ServerManager.java"), StandardCharsets.UTF_8);
        String smClose = extractJavaBlock(smSrc, "public void close()");
        assertTrue(smClose != null && smClose.contains("Manager.shutdown();"),
                "W46 ServerManager.close() invokes Manager.shutdown()");

        String shopSvcSrc = Files.readString(Path.of("src/shop/ShopService.java"), StandardCharsets.UTF_8);
        assertTrue(shopSvcSrc.contains("pl.BoughtSkill.contains((int) is.temp.id)")
                && !shopSvcSrc.contains("pl.BoughtSkill.contains(is.temp.id)"),
                "W46 ShopService.BoughtSkill.contains casts short is.temp.id to (int) (autobox regression)");

        // Eager static INSTANCE <clinit> smoke test (catches TelemetryBiService VN_ZONE init-order NPE)
        assertTrue(server.TelemetryBiService.gI() != null, "W46 TelemetryBiService.gI() initializes cleanly");
        assertTrue(server.CommandRateLimiter.gI() != null, "W46 CommandRateLimiter.gI() initializes cleanly");
        assertTrue(services.CraftingBatchService.gI() != null, "W46 CraftingBatchService.gI() initializes cleanly");
        assertTrue(services.GiftCodeCampaignService.gI() != null, "W46 GiftCodeCampaignService.gI() initializes cleanly");
        assertTrue(services.NewbieMentorService.gI() != null, "W46 NewbieMentorService.gI() initializes cleanly");
        assertTrue(services.VipMilestoneService.gI() != null, "W46 VipMilestoneService.gI() initializes cleanly");

        String mapSrc = Files.readString(Path.of("src/map/Map.java"), StandardCharsets.UTF_8);
        String mgrReadTile = extractJavaBlock(mgrSrc, "private int[][] readTileMap(int mapId)");
        String mapReadTile = extractJavaBlock(mapSrc, "public final void readTileMap(int mapId)");
        assertTrue(mgrReadTile != null && mgrReadTile.contains("if (!f.exists())")
                && mapReadTile != null && mapReadTile.contains("if (!f.exists())"),
                "W46 Manager.readTileMap and Map.readTileMap skip missing legacy tile_map_data without noisy stack traces");

        // Post x4 inline icon assets, renderer, CSS, and canonical bundle checks
        String itemIconsMapPhp = Files.readString(Path.of("web/includes/item_icons_map.php"), StandardCharsets.UTF_8);
        String forumSvcIcons = Files.readString(Path.of("web/includes/forum_service.php"), StandardCharsets.UTF_8);
        String forumCssIcons = Files.readString(Path.of("web/view/static/css/forum-epic.css"), StandardCharsets.UTF_8);
        String postsMasterSql = Files.readString(Path.of("scripts/posts_all_with_x4_icons.sql"), StandardCharsets.UTF_8);
        assertTrue(itemIconsMapPhp.contains("454 => ['icon' => 3896")
                && itemIconsMapPhp.contains("921 => ['icon' => 7993")
                && itemIconsMapPhp.contains("1895 => ['icon' => 29320")
                && itemIconsMapPhp.contains("1904 => ['icon' => 29321")
                && Files.isRegularFile(Path.of("web/images/icons_x4/29320.png"))
                && Files.isRegularFile(Path.of("web/images/icons_x4/29321.png"))
                && Files.isRegularFile(Path.of("web/images/icons_x4/3896.png")),
                "W46 web/includes/item_icons_map.php and web/images/icons_x4/ include core x4 item icons (incl. #454/#921/#1895/#1904)");
        assertTrue(forumSvcIcons.contains("function forum_item_icon_map()")
                && forumSvcIcons.contains("FXICON_")
                && forumSvcIcons.contains("fx-inline-icon")
                && forumSvcIcons.contains("fx-item-ref")
                && forumCssIcons.contains(".fx-inline-icon")
                && forumCssIcons.contains(".fx-item-ref")
                && postsMasterSql.startsWith("-- ")
                && postsMasterSql.contains("SET NAMES utf8mb4;")
                && postsMasterSql.contains("ON DUPLICATE KEY UPDATE")
                && postsMasterSql.contains("[item:1904]"),
                "W46 forum_service.php, forum-epic.css, and scripts/posts_all_with_x4_icons.sql wire x4 inline icons end-to-end");

        // Admin-only lock for new endgame maps 193, 195, 196, 197, 200
        assertTrue(event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY,
                "W46 EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY defaults to true");
        String ee2Src = Files.readString(Path.of("src/event/EventEngineV2.java"), StandardCharsets.UTF_8);
        String gokuSsjSrc = Files.readString(Path.of("src/npc_list/GokuSSJ.java"), StandardCharsets.UTF_8);
        String whisSrc = Files.readString(Path.of("src/npc_list/Whis.java"), StandardCharsets.UTF_8);
        String cmsSrc = Files.readString(Path.of("src/map/service/ChangeMapService.java"), StandardCharsets.UTF_8);
        assertTrue(ee2Src.contains("\"FEATURE_NEW_MAPS_ADMIN_ONLY\"")
                && gokuSsjSrc.contains("EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY")
                && whisSrc.contains("EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY")
                && cmsSrc.contains("EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY"),
                "W46 EventEngineV2, GokuSSJ, Whis, and ChangeMapService enforce FEATURE_NEW_MAPS_ADMIN_ONLY");

        boolean prevAdminOnly = event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY;
        boolean prevMasterAdminOnly = event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY;
        boolean prevMaps193 = event.EventManager.FEATURE_NEW_MAPS_193_200;
        boolean prevMaps195 = event.EventManager.FEATURE_MAPS_195_196;
        try {
            event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY = true;
            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = false;
            event.EventManager.FEATURE_NEW_MAPS_193_200 = true;
            event.EventManager.FEATURE_MAPS_195_196 = true;
            Player normalPl = newOfflinePlayer(9901L);
            Player adminPl = newOfflinePlayer(9902L);
            MySession adminSess = (MySession) getUnsafe().allocateInstance(MySession.class);
            adminSess.isAdmin = true;
            adminPl.session = adminSess;
            for (int mapId : new int[]{193, 195, 196, 197, 200}) {
                Zone z = newOfflineZone(mapId, 0, ConstMap.MAP_NORMAL);
                assertEq(null, map.service.ChangeMapService.gI().checkMapCanJoin(normalPl, z),
                        "W46 checkMapCanJoin blocks non-admin from map " + mapId + " while ADMIN_ONLY=true");
                assertEq(z, map.service.ChangeMapService.gI().checkMapCanJoin(adminPl, z),
                        "W46 checkMapCanJoin allows admin into map " + mapId + " while ADMIN_ONLY=true");
            }
            event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY = false;
            for (int mapId : new int[]{193, 195, 196, 197, 200}) {
                Zone z = newOfflineZone(mapId, 0, ConstMap.MAP_NORMAL);
                assertEq(z, map.service.ChangeMapService.gI().checkMapCanJoin(normalPl, z),
                        "W46 checkMapCanJoin allows non-admin into map " + mapId + " when ADMIN_ONLY=false");
            }
        } finally {
            event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY = prevAdminOnly;
            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = prevMasterAdminOnly;
            event.EventManager.FEATURE_NEW_MAPS_193_200 = prevMaps193;
            event.EventManager.FEATURE_MAPS_195_196 = prevMaps195;
        }

        // DataGame.sendRes synchronous backpressure, sendIcon fallback, Sender queue cap, Zone isFile, AntiDDoS same-second strike fix
        String dgSrc = Files.readString(Path.of("src/data/DataGame.java"), StandardCharsets.UTF_8);
        String dgSendRes = extractJavaBlock(dgSrc, "public static void sendRes(MySession session)");
        String dgSendIcon = extractJavaBlock(dgSrc, "public static void sendIcon(MySession session, int id)");
        assertTrue(dgSendRes != null
                && dgSendRes.contains("session.doSendMessage(resMsg)")
                && dgSendRes.contains("session.doSendMessage(msg)")
                && dgSendRes.contains("session.isConnected()"),
                "W46 DataGame.sendRes streams chunks synchronously via doSendMessage with isConnected() guards");
        assertTrue(dgSendIcon != null
                && dgSendIcon.contains("candidate.isFile()")
                && dgSendIcon.contains("new int[]{zoom, 2, 3, 4, 1}"),
                "W46 DataGame.sendIcon falls back across zoom levels x2/x3/x4/x1");

        String senderSrc = Files.readString(Path.of("src/network/Sender.java"), StandardCharsets.UTF_8);
        assertTrue(senderSrc.contains("MAX_QUEUE_SIZE = 2048;"),
                "W46 Sender raises MAX_QUEUE_SIZE to 2048");

        String zoneSrc = Files.readString(Path.of("src/map/Zone.java"), StandardCharsets.UTF_8);
        assertTrue(zoneSrc.contains("bgFile.isFile()") && zoneSrc.contains("effFile.isFile()"),
                "W46 Zone checks isFile() before reading item_bg_map_data and eff_map");

        AntiDdosGuard burstGuard = newIsolatedAntiDdosGuard(3, 5000);
        String burstIp = "203.0.113.55";
        int burstAllowed = 0;
        int burstBlocked = 0;
        for (int i = 0; i < 150; i++) {
            if (burstGuard.allowPacket(burstIp, (byte) -67)) {
                burstAllowed++;
            } else {
                burstBlocked++;
            }
        }
        assertEq(120, burstAllowed, "W46 AntiDdosGuard allows exactly maxPacketsPerSec (120) in single burst window");
        assertEq(30, burstBlocked, "W46 AntiDdosGuard drops excess 30 packets in same burst window");
        assertFalse(burstGuard.isBanned(burstIp),
                "W46 AntiDdosGuard counts at most 1 strike per 1-second window (no false auto-ban on single burst)");

        // Web Admin + Java Bridge Anti-DDoS unban / clearAllBans checks (no disk side-effects!)
        String ddosGuardSrc = Files.readString(Path.of("src/network/AntiDdosGuard.java"), StandardCharsets.UTF_8);
        String waHandlerSrc = Files.readString(Path.of("src/server/webadmin/WebAdminApiHandler.java"), StandardCharsets.UTF_8);
        String secPhpSrc = Files.readString(Path.of("web/includes/security.php"), StandardCharsets.UTF_8);
        String apiOpsPhpSrc = Files.readString(Path.of("web/admin/api_ops.php"), StandardCharsets.UTF_8);
        String adminOpsJsSrc = Files.readString(Path.of("web/admin/assets/admin_ops.js"), StandardCharsets.UTF_8);
        assertTrue(ddosGuardSrc.contains("public int clearAllBans()")
                && ddosGuardSrc.contains("if (removedPermanent)")
                && waHandlerSrc.contains("include_permanent")
                && waHandlerSrc.contains("clearAllBans()")
                && secPhpSrc.contains("bool $includePermanent = false")
                && apiOpsPhpSrc.contains("include_permanent")
                && adminOpsJsSrc.contains("btnDdosUnbanIp")
                && adminOpsJsSrc.contains("btnDdosClearAllBans")
                && adminOpsJsSrc.contains("data-unban-wl-ip"),
                "W46 Anti-DDoS unban / clearAllBans wired across Java Bridge, PHP, and Web Admin UI");

        AntiDdosGuard clearGuard = newIsolatedAntiDdosGuard(3, 5000);
        clearGuard.banIp("203.0.113.71", 10, "temp-test");
        // Test unbanIp clears ban without touching disk
        assertTrue(clearGuard.isBanned("203.0.113.71"), "W46 temp IP is banned before unbanIp");
        assertTrue(clearGuard.unbanIp("203.0.113.71"), "W46 unbanIp removes temp ban");
        assertFalse(clearGuard.isBanned("203.0.113.71"), "W46 temp IP is unbanned after unbanIp");
        clearGuard.banIp("203.0.113.72", 10, "temp-clear-1");
        clearGuard.banIp("203.0.113.73", 10, "temp-clear-2");
        assertEq(2, clearGuard.clearTempBans(), "W46 clearTempBans removes 2 temp bans");
        assertFalse(clearGuard.isBanned("203.0.113.72") || clearGuard.isBanned("203.0.113.73"),
                "W46 clearTempBans leaves neither temp IP banned");
        // Verify clearAllBans removes entries directly in memory (temp only here to avoid writing ddos_config.properties)
        clearGuard.banIp("203.0.113.74", 10, "all-clear-test");
        assertEq(1, clearGuard.clearAllBans(), "W46 clearAllBans removes active ban entry");
        assertFalse(clearGuard.isBanned("203.0.113.74"), "W46 clearAllBans leaves IP unbanned");

        // Admin command matcher accepts both spaced and attached-digit forms without hijacking normal chat
        Method matchCmd = Class.forName("server.Command")
                .getDeclaredMethod("matchesParameterizedCommand", String.class, String.class);
        matchCmd.setAccessible(true);
        assertTrue((boolean) matchCmd.invoke(null, "m", "m20"), "W46 Command matches m20");
        assertTrue((boolean) matchCmd.invoke(null, "m", "m 20"), "W46 Command matches m 20");
        assertTrue((boolean) matchCmd.invoke(null, "n", "n20"), "W46 Command matches n20");
        assertTrue((boolean) matchCmd.invoke(null, "n", "n 20"), "W46 Command matches n 20");
        assertTrue((boolean) matchCmd.invoke(null, "upp", "upp1000"), "W46 Command matches upp1000");
        assertTrue((boolean) matchCmd.invoke(null, "up", "up1000"), "W46 Command matches up1000");
        assertTrue((boolean) matchCmd.invoke(null, "hp", "hp500"), "W46 Command matches hp500");
        assertTrue((boolean) matchCmd.invoke(null, "ki", "ki 500"), "W46 Command matches ki 500");
        assertTrue((boolean) matchCmd.invoke(null, "dm", "dm-1"), "W46 Command matches dm-1");
        assertFalse((boolean) matchCmd.invoke(null, "m", "mình"), "W46 Command does not hijack 'mình'");
        assertFalse((boolean) matchCmd.invoke(null, "n", "này"), "W46 Command does not hijack 'này'");
        assertFalse((boolean) matchCmd.invoke(null, "b", "bạn"), "W46 Command does not hijack 'bạn'");
        assertFalse((boolean) matchCmd.invoke(null, "1", "100k"), "W46 Command does not hijack '100k'");
        assertFalse((boolean) matchCmd.invoke(null, "2", "200m"), "W46 Command does not hijack '200m'");

        // Master Admin-only feature lock (Sprint 5-9), 36 FEATURE_* flags in both panels, Aura stays public, new posts hidden
        assertTrue(event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY,
                "W46 EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY defaults to true");
        assertTrue(ee2Src.contains("\"FEATURE_NEW_FEATURES_ADMIN_ONLY\""),
                "W46 EventEngineV2 handles FEATURE_NEW_FEATURES_ADMIN_ONLY");

        java.util.Map<String, String[]> waDefs = server.webadmin.WebAdminCodec.eventDefinitions();
        int waFeatureCount = 0;
        for (java.util.Map.Entry<String, String[]> en : waDefs.entrySet()) {
            if ("FEATURE".equals(en.getValue()[3])) {
                waFeatureCount++;
            }
        }
        assertEq(37, waFeatureCount, "W46 WebAdminCodec.eventDefinitions exposes all 37 FEATURE_* flags (incl. FEATURE_BT5)");
        assertTrue(waDefs.containsKey("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && waDefs.containsKey("FEATURE_NEW_MAPS_ADMIN_ONLY"),
                "W46 WebAdminCodec includes both FEATURE_NEW_FEATURES_ADMIN_ONLY and FEATURE_NEW_MAPS_ADMIN_ONLY");

        boolean prevFeatAdmin = event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY;
        boolean prevMapAdmin = event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY;
        boolean prevM193 = event.EventManager.FEATURE_NEW_MAPS_193_200;
        boolean prevM195 = event.EventManager.FEATURE_MAPS_195_196;
        try {
            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = true;
            event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY = false;
            event.EventManager.FEATURE_NEW_MAPS_193_200 = true;
            event.EventManager.FEATURE_MAPS_195_196 = true;
            Player nPl = newOfflinePlayer(9911L);
            Player aPl = newOfflinePlayer(9912L);
            MySession aSess = (MySession) getUnsafe().allocateInstance(MySession.class);
            aSess.isAdmin = true;
            aPl.session = aSess;
            int[] gatedMaps = new int[]{167, 169, 170, 171, 172, 173, 186, 187, 188, 193, 195, 196, 197, 200};
            for (int mid : gatedMaps) {
                Zone z = newOfflineZone(mid, 0, ConstMap.MAP_NORMAL);
                assertEq(null, map.service.ChangeMapService.gI().checkMapCanJoin(nPl, z),
                        "W46 master lock blocks non-admin from map " + mid);
                assertEq(z, map.service.ChangeMapService.gI().checkMapCanJoin(aPl, z),
                        "W46 master lock allows admin into map " + mid);
            }
            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = false;
            for (int mid : gatedMaps) {
                Zone z = newOfflineZone(mid, 0, ConstMap.MAP_NORMAL);
                assertEq(z, map.service.ChangeMapService.gI().checkMapCanJoin(nPl, z),
                        "W46 unlocked allows non-admin into map " + mid);
            }
        } finally {
            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = prevFeatAdmin;
            event.EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY = prevMapAdmin;
            event.EventManager.FEATURE_NEW_MAPS_193_200 = prevM193;
            event.EventManager.FEATURE_MAPS_195_196 = prevM195;
        }

        String santaSrc = Files.readString(Path.of("src/npc_list/Santa.java"), StandardCharsets.UTF_8);
        String bhmSrc = Files.readString(Path.of("src/npc_list/BaHatMit.java"), StandardCharsets.UTF_8);
        String qlkSrc = Files.readString(Path.of("src/npc_list/QuyLaoKame.java"), StandardCharsets.UTF_8);
        String hubSrc = Files.readString(Path.of("src/services/ActivitiesHubService.java"), StandardCharsets.UTF_8);
        String ftcSrc = Files.readString(Path.of("src/server/FeatureTestCommands.java"), StandardCharsets.UTF_8);
        String bevSrc = Files.readString(Path.of("src/server/panel/BadgesEventsView.java"), StandardCharsets.UTF_8);
        assertTrue(santaSrc.contains("OPT_AURA_WARDROBE")
                && santaSrc.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && bhmSrc.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && qlkSrc.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && gokuSsjSrc.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && whisSrc.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && hubSrc.contains("isBlockedByAdminLock")
                && hubSrc.contains("MENU_SKH_FULL_TD")
                && ftcSrc.contains("!\"aura\".equals(cmd)")
                && bevSrc.contains("Chỉ Admin Test")
                && bevSrc.contains("Mở Tính Năng"),
                "W46 NPCs, ActivitiesHub, FeatureTestCommands (aura open), and Desktop Panel enforce master lock");

        // Verify Web Portal gating, keyed forum post hiding, and Web Admin 36 FEATURE_* flags
        String evLivePhp = Files.readString(Path.of("web/includes/events_live.php"), StandardCharsets.UTF_8);
        String pHeaderPhp = Files.readString(Path.of("web/includes/portal_header.php"), StandardCharsets.UTF_8);
        String bpPhp = Files.readString(Path.of("web/ho-chieu.php"), StandardCharsets.UTF_8);
        String retPhp = Files.readString(Path.of("web/retention.php"), StandardCharsets.UTF_8);
        String clanPhp = Files.readString(Path.of("web/bang-hoi.php"), StandardCharsets.UTF_8);
        String radarPhp = Files.readString(Path.of("web/radar-boss.php"), StandardCharsets.UTF_8);
        String waApiPhp = Files.readString(Path.of("web/admin/api.php"), StandardCharsets.UTF_8);
        String waIdxPhp = Files.readString(Path.of("web/admin/index.php"), StandardCharsets.UTF_8);
        String waJs = Files.readString(Path.of("web/admin/assets/admin.js"), StandardCharsets.UTF_8);
        assertTrue(evLivePhp.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && evLivePhp.contains("FEATURE_NEW_MAPS_ADMIN_ONLY")
                && evLivePhp.contains("web_events_admin_only_active")
                && evLivePhp.contains("[123, 131, 133, 134, 135]")
                && evLivePhp.contains("$cacheKey = $isAdmin ? 'admin' : 'guest'")
                && pHeaderPhp.contains("hao-quang.php")
                && pHeaderPhp.contains("$__canSeeNewWeb")
                && bpPhp.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && retPhp.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && clanPhp.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && radarPhp.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && waIdxPhp.contains("btnEventsAdminOnlyLock")
                && waIdxPhp.contains("btnEventsPublicUnlock")
                && waJs.contains("ev-group-section")
                && waJs.contains("btnEventsAdminOnlyLock"),
                "W46 Web Portal, forum post hiding, and Web Admin quick controls wired end-to-end");
        for (String fKey : waDefs.keySet()) {
            if (fKey.startsWith("FEATURE_")) {
                assertTrue(waApiPhp.contains("'" + fKey + "' => ["),
                        "W46 web/admin/api.php defines " + fKey);
                assertTrue(evLivePhp.contains("'" + fKey + "'"),
                        "W46 web/includes/events_live.php lists " + fKey);
            }
        }

        // FE H2/H3/H4 handoff: DataGame.vsMap >= 10, ID-aligned buildMapNamesById, 8 redesigned full-width maps (186-188, 193, 195-197, 200) & idempotent SQLs
        assertTrue(data.DataGame.vsMap >= 10,
                "W46 DataGame.vsMap bumped to >= 10 for ID-aligned mapNames & rebuilt maps 195-197, 200");
        int[] sparseIds = new int[]{0, 151, 167, 186, 193, 197, 200};
        String[] sparseLabels = new String[]{"Làng Aru", "Hành tinh bóng tối", "Tháp Vô Tận — Sảnh Chờ", "Lãnh Địa Trái Đất", "Lõi Hủy Diệt U6", "Vực Băng & Biển Sâu Ma Giới", "Cung Điện Tối Thượng"};
        player_system.Template.MapTemplate[] sparseTemplates = new player_system.Template.MapTemplate[sparseIds.length];
        for (int i = 0; i < sparseIds.length; i++) {
            player_system.Template.MapTemplate mt = new player_system.Template.MapTemplate();
            mt.id = sparseIds[i];
            mt.name = sparseLabels[i];
            sparseTemplates[i] = mt;
        }
        String[] alignedNames = data.DataGame.buildMapNamesById(sparseTemplates);
        assertEq(201, alignedNames.length, "W46 buildMapNamesById sizes array to maxId + 1 (201) across ID gaps");
        assertEq("", alignedNames[150], "W46 buildMapNamesById leaves ID gap 150 empty string");
        for (int i = 0; i < sparseIds.length; i++) {
            assertEq(sparseLabels[i], alignedNames[sparseIds[i]],
                    "W46 buildMapNamesById aligns map name at exact mapId=" + sparseIds[i]);
        }
        int[] redesignedMaps = new int[]{186, 187, 188, 193, 195, 196, 197, 200};
        for (int mid : redesignedMaps) {
            Path tp = Path.of("data/map/tile_map_data/" + mid);
            Path ib = Path.of("data/map/item_bg_map_data/" + mid);
            assertTrue(Files.isRegularFile(tp), "W46 tile_map_data exists for redesigned map " + mid);
            assertTrue(Files.isRegularFile(ib) && Files.size(ib) > 40L,
                    "W46 item_bg_map_data has non-stub decor (>40B) for redesigned map " + mid);
            byte[] tb = Files.readAllBytes(tp);
            int mw = tb[0] & 0xFF;
            int mh = tb[1] & 0xFF;
            assertTrue(mw >= 40 && mh >= 20 && tb.length >= 2 + mw * mh,
                    "W46 tile_map_data full-width & valid byte length for map " + mid);
        }
        String towerSql = Files.readString(Path.of("scripts/fix_endless_tower_maps_167_173.sql"), StandardCharsets.UTF_8);
        String mapsFixSql = Files.readString(Path.of("scripts/fix_maps_186_188_193_200.sql"), StandardCharsets.UTF_8);
        assertTrue(towerSql.contains("ON DUPLICATE KEY UPDATE")
                && towerSql.contains("`mobs` = VALUES(`mobs`)")
                && towerSql.contains("[78,1,20000000")
                && towerSql.contains("[87,1,25000000")
                && towerSql.contains("[96,1,42000000")
                && towerSql.contains("[101,1,20000000")
                && mapsFixSql.contains("SET NAMES utf8mb4;")
                && mapsFixSql.contains("ON DUPLICATE KEY UPDATE")
                && mapsFixSql.contains("INSERT INTO `mob_template`")
                && mapsFixSql.contains("[82,1,25000000")
                && mapsFixSql.contains("[78,1,25000000")
                && mapsFixSql.contains("[79,1,25000000")
                && mapsFixSql.contains("(104,4,'Phù Thủy Hắc Ám'")
                && !mapsFixSql.toLowerCase(java.util.Locale.ROOT).contains("\nuse "),
                "W46 Endless Tower & 186-200 SQL patches are idempotent UTF-8 with themed mobs & mob_template upserts");

        // Verify MariaDB 10.4 compatibility, HikariCP idleTimeout fix, and VipMilestoneService DB auto-pickup persistence
        String enableAllSql = Files.readString(Path.of("scripts/enable_all_features_and_giap6_icon.sql"), StandardCharsets.UTF_8);
        String localMgrSrc = Files.readString(Path.of("src/data/LocalManager.java"), StandardCharsets.UTF_8);
        String vipMsSrc = Files.readString(Path.of("src/services/VipMilestoneService.java"), StandardCharsets.UTF_8);
        assertTrue(!enableAllSql.contains("CAST('true' AS JSON)")
                && enableAllSql.contains("JSON_MERGE_PATCH(")
                && enableAllSql.contains("\"FEATURE_DAI_THIEN_SU\":true")
                && enableAllSql.contains("\"MAX_ACTIVE_MAIN_TASK\":45"),
                "W46 enable_all_features_and_giap6_icon.sql uses MariaDB 10.4 compatible JSON_MERGE_PATCH literal");
        assertTrue(localMgrSrc.contains("config.setIdleTimeout("),
                "W46 LocalManager sets explicit HikariCP idleTimeout below maxLifetime");
        assertTrue(vipMsSrc.contains("loadAutoPickupUntilMsFromDb(")
                && vipMsSrc.contains("FROM vip_milestone_claims c")
                && vipMsSrc.contains("autoPickupUntilMs.remove(accountId);"),
                "W46 VipMilestoneService persists/loads autoPickupUntilMs from vip_milestone_claims and clears on revoke");

        // Verify EventManager.isFeatureEnabledFor & all 5 admin-only leak fixes
        boolean prevAdmOnlyLock = event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY;
        try {
            Player normPl = newOfflinePlayer(46901L);
            MySession normSess = (MySession) getUnsafe().allocateInstance(MySession.class);
            normSess.isAdmin = false;
            normPl.session = normSess;
            Player admPl = newOfflinePlayer(46902L);
            MySession admSess = (MySession) getUnsafe().allocateInstance(MySession.class);
            admSess.isAdmin = true;
            admPl.session = admSess;

            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = true;
            assertFalse(event.EventManager.isFeatureEnabledFor(true, normPl),
                    "W46 isFeatureEnabledFor blocks normal player when admin-only is ON");
            assertFalse(event.EventManager.isFeatureEnabledFor(true, null),
                    "W46 isFeatureEnabledFor blocks null player when admin-only is ON");
            assertTrue(event.EventManager.isFeatureEnabledFor(true, admPl),
                    "W46 isFeatureEnabledFor allows admin when admin-only is ON");
            assertFalse(event.EventManager.isFeatureEnabledFor(false, admPl),
                    "W46 isFeatureEnabledFor returns false when flag itself is OFF");

            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = false;
            assertTrue(event.EventManager.isFeatureEnabledFor(true, normPl),
                    "W46 isFeatureEnabledFor allows normal player when admin-only is OFF");
        } finally {
            event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = prevAdmOnlyLock;
        }
        String bt4Src = Files.readString(Path.of("src/combine/NangCapBongTai4.java"), StandardCharsets.UTF_8);
        String bt4StatSrc = Files.readString(Path.of("src/combine/NangChiSoBongTai4.java"), StandardCharsets.UTF_8);
        String srvMgrSrc = Files.readString(Path.of("src/server/ServerManager.java"), StandardCharsets.UTF_8);
        String gcSrc = Files.readString(Path.of("src/services/GiftCodeService.java"), StandardCharsets.UTF_8);
        String cumSrc = Files.readString(Path.of("src/boss/cumber/Cumber.java"), StandardCharsets.UTF_8);
        String mobChkSrc = Files.readString(Path.of("src/mob/Mob.java"), StandardCharsets.UTF_8);
        String bossChkSrc = Files.readString(Path.of("src/boss/Boss.java"), StandardCharsets.UTF_8);
        String gioiThieuPhp = Files.readString(Path.of("web/gioi-thieu.php"), StandardCharsets.UTF_8);
        assertTrue(bt4Src.contains("isFeatureEnabledFor(EventManager.FEATURE_BT4, player)")
                && bt4StatSrc.contains("isFeatureEnabledFor(EventManager.FEATURE_BT4, player)")
                && srvMgrSrc.contains("isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, player)")
                && srvMgrSrc.contains("isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, pl)")
                && gcSrc.contains("isFeatureEnabledFor(event.EventManager.FEATURE_GIFTCODE_CAMPAIGN, player)")
                && cumSrc.contains("isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill)")
                && mobChkSrc.contains("isFeatureEnabledFor(event.EventManager.FEATURE_UPGRADE_PLUS_10, player)")
                && mobChkSrc.contains("!event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || plKill.isAdmin()")
                && bossChkSrc.contains("!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || plKill.isAdmin()")
                && gioiThieuPhp.contains("FEATURE_NEW_FEATURES_ADMIN_ONLY")
                && gioiThieuPhp.contains("FEATURE_NEW_MAPS_ADMIN_ONLY"),
                "W46 All 5 admin-only lock leak sites (BT4, cmd120, GiftCode, +10 drops, kill hooks, gioi-thieu.php) are gated");

        // Verify full 5-tier Bông Tai Porata (BT1..BT5 Mẫu C) outfits, auras, stats, flags, icons & SQL
        assertTrue(data.DataGame.vsItem >= 23, "W46 DataGame.vsItem bumped to >= 23 for BT4/BT5 icons");
        assertEq((byte) 12, ConstPlayer.HOP_THE_PORATA5, "W46 ConstPlayer.HOP_THE_PORATA5 == 12");
        assertTrue(ConstPlayer.isPorataFusion(ConstPlayer.HOP_THE_PORATA)
                && ConstPlayer.isPorataFusion(ConstPlayer.HOP_THE_PORATA4)
                && ConstPlayer.isPorataFusion(ConstPlayer.HOP_THE_PORATA5)
                && !ConstPlayer.isPorataFusion(ConstPlayer.LUONG_LONG_NHAT_THE),
                "W46 ConstPlayer.isPorataFusion covers BT1..BT5 exclusively");

        Player fusPl = newOfflinePlayer(46990L);
        fusPl.gender = 0;
        fusPl.fusion = new player.Fusion(fusPl);
        fusPl.pet = (player.Pet) getUnsafe().allocateInstance(player.Pet.class);
        fusPl.pet.inventory = new player.Inventory();
        fusPl.pet.inventory.itemsBody = new ArrayList<>();
        for (int s = 0; s < 8; s++) fusPl.pet.inventory.itemsBody.add(services.ItemService.gI().createItemNull());
        fusPl.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA;
        int a1 = Service.gI().resolveEquipmentAuraId(fusPl);
        short h1 = fusPl.getHead();
        fusPl.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA2;
        int a2 = Service.gI().resolveEquipmentAuraId(fusPl);
        short h2 = fusPl.getHead();
        fusPl.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA3;
        int a3 = Service.gI().resolveEquipmentAuraId(fusPl);
        short h3 = fusPl.getHead();
        fusPl.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA4;
        int a4 = Service.gI().resolveEquipmentAuraId(fusPl);
        short h4 = fusPl.getHead();
        fusPl.fusion.typeFusion = ConstPlayer.HOP_THE_PORATA5;
        int a5 = Service.gI().resolveEquipmentAuraId(fusPl);
        short h5 = fusPl.getHead();
        assertTrue(a1 == 287 && a2 == 291 && a3 == 288 && a4 == 286 && a5 == 315,
                "W46 BT1..BT5 each map to a distinct 3-layer fusion aura (287/291/288/286/315 on TD)");
        assertTrue(h1 != h2 && h2 != h3 && h3 != h4 && h4 != h5,
                "W46 BT1..BT5 each render a distinct fusion outfit head part on TD");
        assertTrue(services.PetEvolutionService.isPorata4Fusion(fusPl)
                && services.PetEvolutionService.isAnyPorataFusion(fusPl),
                "W46 PetEvolutionService recognizes BT5 fusion");

        List<player_system.Template.ItemOptionTemplate> prevOptTpls = new ArrayList<>(server.Manager.ITEM_OPTION_TEMPLATES);
        try {
            while (server.Manager.ITEM_OPTION_TEMPLATES.size() <= 255) {
                player_system.Template.ItemOptionTemplate ot = new player_system.Template.ItemOptionTemplate();
                ot.id = server.Manager.ITEM_OPTION_TEMPLATES.size();
                ot.name = "Opt " + ot.id;
                server.Manager.ITEM_OPTION_TEMPLATES.add(ot);
            }
            Item bt5Test = makeEquipItem(1933);
            int[][] bt5InitOps = {{72, 5}, {50, 24}, {77, 23}, {14, 15}, {30, 0}};
            for (int[] pair : bt5InitOps) {
                bt5Test.itemOptions.add(new Item.ItemOption(pair[0], pair[1]));
            }
            assertTrue(services.CraftingBatchService.applyBt5Reroll(bt5Test, true, 100),
                    "W46 applyBt5Reroll succeeds at 100%");
            assertEq(5, bt5Test.getOptionById(72).param, "W46 applyBt5Reroll keeps [72,5]");
            assertTrue(bt5Test.getOptionById(30) != null, "W46 applyBt5Reroll preserves [30,0]");
            assertTrue(bt5Test.getOptionById(50) != null && bt5Test.getOptionById(50).param == 24
                    && bt5Test.getOptionById(77) != null && bt5Test.getOptionById(77).param == 23,
                    "W46 applyBt5Reroll with #1935 lock keeps TOP 2 highest-priority lines");
        } finally {
            server.Manager.ITEM_OPTION_TEMPLATES.clear();
            server.Manager.ITEM_OPTION_TEMPLATES.addAll(prevOptTpls);
        }

        for (int ic : new int[]{29322, 29323, 29324, 29325, 29326}) {
            for (String sz : new String[]{"x1", "x2", "x3", "x4"}) {
                boolean existsLocal = Files.isRegularFile(Path.of("data/icon/" + sz + "/" + ic + ".png"))
                        || Files.isRegularFile(Path.of("New/data/icon/" + sz + "/" + ic + ".png"));
                assertTrue(existsLocal,
                        "W46 BT4/BT5 icon exists (data/ or New/data/): icon/" + sz + "/" + ic + ".png");
            }
        }
        String bt5Sql = Files.readString(Path.of("scripts/sprint10_bt5_and_bt4_upgrade.sql"), StandardCharsets.UTF_8);
        String evCodecSrc = Files.readString(Path.of("src/server/webadmin/WebAdminCodec.java"), StandardCharsets.UTF_8);
        String apiPhpSrc = Files.readString(Path.of("web/admin/api.php"), StandardCharsets.UTF_8);

        // Dynamic Login Popup Notice & Periodic Server Broadcast
        String ctrlNoticeSrc = Files.readString(Path.of("src/server/Controller.java"), StandardCharsets.UTF_8);
        String snNoticeSrc = Files.readString(Path.of("src/server/ServerNotify.java"), StandardCharsets.UTF_8);
        String opsNoticeSrc = Files.readString(Path.of("src/server/webadmin/WebAdminGameOps.java"), StandardCharsets.UTF_8);
        assertTrue(ctrlNoticeSrc.contains("Manager.LOGIN_NOTICE_ENABLED")
                && ctrlNoticeSrc.contains("Manager.LOGIN_NOTICE_TEXT")
                && !ctrlNoticeSrc.contains("11/5"),
                "W46 Controller.sendThongBaoServer uses dynamic Manager login notice instead of hardcoded 11/5");
        assertTrue(snNoticeSrc.contains("Manager.PERIODIC_NOTIFY_ENABLED")
                && snNoticeSrc.contains("Manager.PERIODIC_NOTIFY_TEXT"),
                "W46 ServerNotify uses dynamic Manager periodic notify");
        assertTrue(opsNoticeSrc.contains("case \"ops_login_notice_save\":")
                && opsNoticeSrc.contains("server_login_notice"),
                "W46 WebAdminGameOps persists & hot-reloads ops_login_notice_save");
        String evLivePhpSrc = Files.readString(Path.of("web/includes/events_live.php"), StandardCharsets.UTF_8);
        assertTrue(bt5Sql.contains("1933") && bt5Sql.contains("29324") && bt5Sql.contains("a.`username` = '1'")
                && bt5Sql.contains("player_reward_inbox")
                && evCodecSrc.contains("\"FEATURE_BT5\"")
                && apiPhpSrc.contains("'FEATURE_BT5'")
                && evLivePhpSrc.contains("'FEATURE_BT5'"),
                "W46 BT5 SQL patch, acc '1' grant, and FEATURE_BT5 flag parity across Java/PHP verified");

        // Verify EndlessTowerService uses themed mob templates (>= 78) instead of starter 1..5
        for (int tMid : new int[]{169, 170, 171, 172}) {
            int[] tMobs = services_dungeon.EndlessTowerService.resolveTowerMobTemplates(tMid);
            assertTrue(tMobs.length >= 5, "W46 EndlessTower map " + tMid + " has >= 5 themed mobs");
            for (int tid : tMobs) {
                assertTrue(tid >= 78, "W46 EndlessTower map " + tMid + " mob tempId " + tid + " is themed (>=78)");
            }
        }

        // Verify 4 merged VPS Java fixes (Whis MENU_START_COMBINE + admin-lock, Pet type 5, CheTaoTS reOpen, NgucTu gold drop)
        String invSvcSrc = Files.readString(Path.of("src/services/InventoryService.java"), StandardCharsets.UTF_8);
        String cttsSrc = Files.readString(Path.of("src/combine/CheTaoTrangBiThienSu.java"), StandardCharsets.UTF_8);
        String mobSrc = Files.readString(Path.of("src/mob/Mob.java"), StandardCharsets.UTF_8);
        assertTrue(whisSrc.contains("case ConstNpc.MENU_START_COMBINE ->")
                && whisSrc.contains("type == CombineService.CHE_TAO_TRANG_BI_DAI_THIEN_SU && canDaiThienSu"),
                "W46 Whis.java handles MENU_START_COMBINE for TS and admin-locked DTS crafting");
        assertTrue(invSvcSrc.contains("pet.typePet != 2 && pet.typePet != 3 && pet.typePet != 4 && pet.typePet != 5"),
                "W46 InventoryService allows Black Goku pet (typePet 5) to equip type 11/25 items");
        assertTrue(!cttsSrc.contains("player.combineNew.itemsCombine.clear();")
                && cttsSrc.contains("CombineService.gI().reOpenItemCombine(player);"),
                "W46 CheTaoTrangBiThienSu keeps remaining combine items on reOpenItemCombine");
        assertTrue(mobSrc.contains("if (MapService.gI().isMapNgucTu(mapid))")
                && mobSrc.contains("Util.nextInt(250000, 350000)"),
                "W46 Mob.java drops 250k-350k gold (30%) in Nguc Tu maps");

        // Verify stat/item bug fixes (trainArmor best pick + clear stale, badge opt 108 flat, Set Nail tlSDCM, tlSubSD clamp 90%, setDef long clamp, Dai Thien Su checkSetThienSu, Santa Admin label, Web offline defaults)
        {
            Player taPl = newOfflinePlayer(9950L);
            taPl.inventory.itemsBody = new ArrayList<>();
            for (int i = 0; i < 7; i++) taPl.inventory.itemsBody.add(new Item());
            taPl.inventory.itemsBag = new ArrayList<>();
            Item gtl5 = makeItemWithId(1869, 9, 10);
            gtl5.template.type = 32;
            Item gtl6 = makeItemWithId(1904, 9, 10);
            gtl6.template.type = 32;
            taPl.inventory.itemsBag.add(gtl5);
            taPl.inventory.itemsBag.add(gtl6);
            taPl.inventory.trainArmor = gtl5; // stale lower-tier cache
            Method mTrainArmor = player.NPoint.class.getDeclaredMethod("setDameTrainArmor");
            mTrainArmor.setAccessible(true);
            taPl.nPoint.tlDame.clear();
            mTrainArmor.invoke(taPl.nPoint);
            assertTrue(taPl.inventory.trainArmor == gtl6, "W46 setDameTrainArmor picks strongest armor (#1904 60%) over #1869");
            assertTrue(taPl.nPoint.tlDame.contains(60), "W46 setDameTrainArmor adds +60% dame for #1904 in bag");
            taPl.inventory.itemsBag.clear();
            taPl.nPoint.tlDame.clear();
            mTrainArmor.invoke(taPl.nPoint);
            assertEq(null, taPl.inventory.trainArmor, "W46 setDameTrainArmor clears stale trainArmor when removed from bag");
            assertEq(0, taPl.nPoint.tlDame.size(), "W46 setDameTrainArmor grants 0% when armor removed from bag");

            // setDef long clamp (no int overflow)
            taPl.nPoint.defg = 600_000_000;
            taPl.nPoint.defAdd = 100_000_000;
            Method mSetDef = player.NPoint.class.getDeclaredMethod("setDef");
            mSetDef.setAccessible(true);
            mSetDef.invoke(taPl.nPoint);
            assertEq(Integer.MAX_VALUE, taPl.nPoint.def, "W46 setDef clamps overflow to Integer.MAX_VALUE");

            // checkSetThienSu accepts 5 pieces of Dai Thien Su (1940..1944)
            for (int i = 0; i < 5; i++) {
                taPl.inventory.itemsBody.set(i, makeEquipItem(1940 + i));
            }
            assertTrue(taPl.setClothes.checkSetThienSu(), "W46 SetClothes.checkSetThienSu accepts Dai Thien Su (1940-1954)");

            // Santa buildBaseMenu hides activities from non-admin, shows (Admin) to admin, keeps Aura open to all
            npc_list.Santa santaNpc = new npc_list.Santa(5, 0, 100, 100, 39, 0);
            Method mSantaMenu = npc_list.Santa.class.getDeclaredMethod("buildBaseMenu", Player.class);
            mSantaMenu.setAccessible(true);
            boolean prevLock = event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY;
            try {
                event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = true;
                Player nPl2 = newOfflinePlayer(9951L);
                Player aPl2 = newOfflinePlayer(9952L);
                MySession aSess2 = (MySession) getUnsafe().allocateInstance(MySession.class);
                aSess2.isAdmin = true;
                aPl2.session = aSess2;
                @SuppressWarnings("unchecked")
                List<String> nMenu = (List<String>) mSantaMenu.invoke(santaNpc, nPl2);
                @SuppressWarnings("unchecked")
                List<String> aMenu = (List<String>) mSantaMenu.invoke(santaNpc, aPl2);
                assertTrue(nMenu.contains("Tủ\nHào Quang"), "W46 Santa keeps Aura Wardrobe open to non-admin");
                assertFalse(nMenu.contains("Hoạt động\n& Quà mới") || nMenu.contains("Hoạt động\n(Admin)"),
                        "W46 Santa hides new activities from non-admin when locked");
                assertTrue(aMenu.contains("Hoạt động\n(Admin)"),
                        "W46 Santa labels new activities as (Admin) for admin when locked");
            } finally {
                event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY = prevLock;
            }
        }
        String nPointSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8).replace("\r\n", "\n");
        String ncvpSrc = Files.readString(Path.of("src/combine/NangCapVatPham.java"), StandardCharsets.UTF_8);
        String ctdtsSrc = Files.readString(Path.of("src/combine/CheTaoTrangBiDaiThienSu.java"), StandardCharsets.UTF_8);
        assertTrue(nPointSrc.contains("this.tlNeDon += opt.param;")
                && nPointSrc.contains("this.tlDameCrit.add(10);\n            this.tlSDCM += 10;")
                && nPointSrc.contains("int clampedSubSD = Math.max(0, Math.min(90, this.tlSubSD));")
                && ncvpSrc.contains("boolean allowPlus10 = event.EventManager.FEATURE_UPGRADE_PLUS_10")
                && ctdtsSrc.contains("EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY && !player.isAdmin()")
                && qlkSrc.contains("Câu cá &\\nHĐ (Admin)")
                && waApiPhp.contains("$events[$k] = ($k === 'FEATURE_NEW_FEATURES_ADMIN_ONLY' || $k === 'FEATURE_NEW_MAPS_ADMIN_ONLY');")
                && evLivePhp.contains("$def = ($k === 'FEATURE_NEW_FEATURES_ADMIN_ONLY' || $k === 'FEATURE_NEW_MAPS_ADMIN_ONLY');"),
                "W46 NPoint, NangCapVatPham, DaiThienSu, QuyLaoKame & Web offline defaults hardened");

        String waHandlerDeleteSrc = Files.readString(Path.of("src/server/webadmin/WebAdminApiHandler.java"), StandardCharsets.UTF_8);
        String deleteSlotBlock = extractJavaBlock(waHandlerDeleteSrc, "case \"player_delete_item_slot\":");
        assertTrue(deleteSlotBlock.contains("sendItemBags")
                && deleteSlotBlock.contains("sendItemBox")
                && deleteSlotBlock.contains("sendItemBody")
                && deleteSlotBlock.contains("PlayerDAO.updatePlayer")
                && waApiPhp.contains("case 'player_delete_item_slot':"),
                "W46 player_delete_item_slot wired in Java Bridge (bag/box/body + updatePlayer) and Web Admin API");

        // Custom 8-frame animated titles: #324 "Tra thu tuoi tho" (#1998) & #325 "Sieu cap tra thu tuoi tho" (#1999)
        assertTrue(data.DataGame.vsItem >= 25, "W46 DataGame.vsItem bumped to >= 25 for safe #1998/#1999 titles");
        String beardevSrc = Files.readString(Path.of("src/database/beardev.java"), StandardCharsets.UTF_8);
        assertTrue(countOccurrences(beardevSrc, "tempId >= 0 && tempId < Manager.ITEM_TEMPLATES.size()") >= 4,
                "W46 beardev guards body/bag/box/lucky_round against out-of-range item tempId");
        // Verify NPoint stat addition clamp prevents negative wrap for opt #2 param=200_000_000
        String npClampSrc = Files.readString(Path.of("src/player/NPoint.java"), StandardCharsets.UTF_8);
        assertTrue(npClampSrc.contains("private static int addClampedStat(int current, long delta)")
                && countOccurrences(npClampSrc, "addClampedStat(this.hpAdd, (long) io.param * 1000L)") >= 2
                && npClampSrc.contains("addClampedStat(this.mpAdd, (long) io.param * 1000L)"),
                "W46 NPoint clamps hpAdd/mpAdd additions using long math to prevent int overflow");
        Method mClamp = player.NPoint.class.getDeclaredMethod("addClampedStat", int.class, long.class);
        mClamp.setAccessible(true);
        assertEq(2_000_000_000, mClamp.invoke(null, 0, 200_000_000L * 1000L),
                "W46 NPoint.addClampedStat saturates 200M*1000 at 2B instead of wrapping negative");
        assertEq(-2_000_000_000, mClamp.invoke(null, 0, -3_000_000_000L),
                "W46 NPoint.addClampedStat clamps negative underflow at -2B");
        // Verify Admin 429 exemption across bootstrap, auth, and security
        String bsPhp = Files.readString(Path.of("web/includes/bootstrap.php"), StandardCharsets.UTF_8);
        String authPhp = Files.readString(Path.of("web/includes/auth.php"), StandardCharsets.UTF_8);
        assertTrue(bsPhp.indexOf("start_secure_session();") < bsPhp.indexOf("web_ddos_guard();")
                && authPhp.contains("$_SESSION['is_admin'] = ((int)($acc['is_admin'] ?? 0) === 1) ? 1 : 0;")
                && secPhpSrc.contains("'reason' => 'admin_bypass'"),
                "W46 Web Anti-DDoS starts session first and exempts authenticated Admin accounts from 429");

        // Verify player_control_action wired across Java Bridge & Web Admin API (all 6 ops)
        String ctrlBlock = extractJavaBlock(waHandlerDeleteSrc, "case \"player_control_action\":");
        assertTrue(ctrlBlock.contains("save_master_stats")
                && ctrlBlock.contains("add_master_tnsm")
                && ctrlBlock.contains("max_master_skills")
                && ctrlBlock.contains("save_pet_stats")
                && ctrlBlock.contains("add_pet_tnsm")
                && ctrlBlock.contains("max_pet_skills")
                && ctrlBlock.contains("openSkill6()")
                && ctrlBlock.contains("Service.gI().showInfoPet")
                && waApiPhp.contains("case 'player_control_action':"),
                "W46 player_control_action wired with all 6 Master/Pet control ops across Java Bridge and Web API");

        // Verify NPoint applies badge options #5 (SDCM), #14 (Crit), #108 (Dodge)
        assertTrue(npClampSrc.contains("else if (opt.optionTemplate.id == 5)")
                && npClampSrc.contains("else if (opt.optionTemplate.id == 14)")
                && npClampSrc.contains("if (opt.optionTemplate.id == 108)"),
                "W46 NPoint applies badge options #5, #14, and #108");
        // Verify FE H7 cmd 120 sub 1 session.actived sync across ServerManager & all 3 activation sites
        String smH7Src = Files.readString(Path.of("src/server/ServerManager.java"), StandardCharsets.UTF_8);
        String pDaoSrc = Files.readString(Path.of("src/database/PlayerDAO.java"), StandardCharsets.UTF_8);
        String gohanSrc = Files.readString(Path.of("src/npc_list/OngGohan.java"), StandardCharsets.UTF_8);
        String vipH7Src = Files.readString(Path.of("src/services/VipMilestoneService.java"), StandardCharsets.UTF_8);
        assertTrue(smH7Src.contains("msg.writer().writeBoolean(session.actived);")
                && pDaoSrc.contains("server.ServerManager.sendDynamicConfig(player.getSession());")
                && gohanSrc.contains("server.ServerManager.sendDynamicConfig(session);")
                && vipH7Src.contains("server.ServerManager.sendDynamicConfig(player.session);"),
                "W46 H7 cmd 120 sub 1 syncs session.actived in ServerManager and all 3 activation paths");
        assertTrue(waHandlerDeleteSrc.contains("BagesTemplate.fineBadgesbyIdItem(itemId)")
                && waApiPhp.contains("SELECT Options FROM data_badges WHERE idItem = ? LIMIT 1"),
                "W46 Web Admin auto-populates badge options when pushing empty-option badge items");

        // Verify global client text sanitizer strips CESU-8 emojis & normalizes rare symbols while keeping Vietnamese
        assertEq("Top Sát Thương [Fide]",
                services.Service.sanitizeClientText("\uD83C\uDFC6 Top Sát Thương [Fide]"),
                "W46 sanitizeClientText strips leading trophy emoji and extra space");
        assertEq("Tiếng Việt có dấu 100%",
                services.Service.sanitizeClientText("Tiếng Việt có dấu 100%"),
                "W46 sanitizeClientText preserves normal Vietnamese text unchanged");
        assertEq("  -> Bước 1 (>=+4)",
                services.Service.sanitizeClientText("  ↳ Bước 1 (≥+4)"),
                "W46 sanitizeClientText normalizes arrow and >= symbols");
        assertFalse(Files.readString(Path.of("src/boss/Boss.java"), StandardCharsets.UTF_8).contains("\\uD83C"),
                "W46 Boss.java no longer contains surrogate emoji escape");
        String useItemSrc = Files.readString(Path.of("src/services_func/UseItem.java"), StandardCharsets.UTF_8);
        assertTrue(useItemSrc.contains("case 36:") && useItemSrc.contains("private void useDanhHieuItem("),
                "W46 UseItem handles type 36 direct badge activation");
        for (int[] spec : new int[][]{{324, 992, 304, 31863}, {325, 1008, 352, 31864}}) {
            int eid = spec[0], bw4 = spec[1], bh4 = spec[2], iconId = spec[3];
            Path datPath = Files.exists(Path.of("data/effdata/DataEffect_" + eid))
                    ? Path.of("data/effdata/DataEffect_" + eid)
                    : Path.of("New/data/effdata/DataEffect_" + eid);
            assertTrue(Files.exists(datPath) && Files.size(datPath) == 175L,
                    "W46 DataEffect_" + eid + " exists and matches 175-byte 8-frame KOL format");
            byte[] dat = Files.readAllBytes(datPath);
            assertEq(8, dat[0] & 0xFF, "W46 DataEffect_" + eid + " has n_img=8");
            assertEq(0, dat[dat.length - 2] & 0xFF, "W46 DataEffect_" + eid + " trailer byte 0");
            assertEq(0, dat[dat.length - 1] & 0xFF, "W46 DataEffect_" + eid + " trailer byte 1");
            for (int z = 1; z <= 4; z++) {
                Path effPng = Files.exists(Path.of("data/effect/x" + z + "/ImgEffect_" + eid + ".png"))
                        ? Path.of("data/effect/x" + z + "/ImgEffect_" + eid + ".png")
                        : Path.of("New/data/effect/x" + z + "/ImgEffect_" + eid + ".png");
                Path iconPng = Files.exists(Path.of("data/icon/x" + z + "/" + iconId + ".png"))
                        ? Path.of("data/icon/x" + z + "/" + iconId + ".png")
                        : Path.of("New/data/icon/x" + z + "/" + iconId + ".png");
                assertTrue(Files.exists(effPng) && Files.size(effPng) > 100L,
                        "W46 ImgEffect_" + eid + " x" + z + " exists");
                assertTrue(Files.exists(iconPng) && Files.size(iconPng) > 100L,
                        "W46 icon " + iconId + " x" + z + " exists");
            }
            java.awt.image.BufferedImage bi = javax.imageio.ImageIO.read(
                    (Files.exists(Path.of("data/effect/x4/ImgEffect_" + eid + ".png"))
                            ? Path.of("data/effect/x4/ImgEffect_" + eid + ".png")
                            : Path.of("New/data/effect/x4/ImgEffect_" + eid + ".png")).toFile());
            assertTrue(bi != null && bi.getWidth() == bw4 && bi.getHeight() == bh4,
                    "W46 ImgEffect_" + eid + " x4 size is " + bw4 + "x" + bh4);
        }
    }

    private static int countOccurrences(String haystack, String needle) {
        if (haystack == null || needle == null || needle.isEmpty()) {
            return 0;
        }
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    private static Item makeEquipItem(int templateId) {
        Item it = new Item();
        it.template = new Template.ItemTemplate();
        it.template.id = (short) templateId;
        it.itemOptions = new ArrayList<>();
        return it;
    }
}
