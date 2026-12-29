package event;

import boss.Boss;
import boss.BossID;
import boss.Boss_Manager.BossManager;
import boss.Boss_Manager.ChristmasEventManager;
import boss.Boss_Manager.HalloweenEventManager;
import boss.Boss_Manager.HungVuongEventManager;
import boss.Boss_Manager.LunarNewYearEventManager;
import boss.Boss_Manager.TrungThuEventManager;
import boss.Boss_mini.AnTrom;
import boss.Boss_mini.MatTroi;
import boss.Boss_mini.Odo;
import boss.Boss_mini.SoiHecQuyn;
import boss.event_noel.ChiChiTuanLoc;
import boss.event_noel.GokuSanta;
import boss.event_trung_thu.ThoDaiCa;
import boss.expansion.BrolySuperBoss;
import boss.expansion.GogetaUIEgoBoss;
import boss.expansion.UltimateHearts;
import boss.expansion.VegitoUltraEgoBoss;
import consts.BossStatus;
import event_list.Christmas;
import event_list.Default;
import event_list.Halloween;
import event_list.HungVuong;
import event_list.InternationalWomensDay;
import event_list.LunarNewYear;
import event_list.TopUp;
import event_list.TrungThu;
import map.service.ChangeMapService;
import server.Manager;
import server.ServerManager;
import services_dungeon.NgocRongNamecService;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Predicate;

public class EventManager {

    private static EventManager instance;

    /** File lưu trạng thái bật/tắt sự kiện, đọc lại được mỗi khi server khởi động. */
    public static final String CONFIG_FILE = "event_config.properties";

    // =========================================================================
    // NHÓM 1: SỰ KIỆN LỄ HỘI & THEO MÙA (Seasonal / Holiday Events - 12 cờ)
    // =========================================================================
    public static volatile boolean LUNNAR_NEW_YEAR = false;
    public static volatile boolean INTERNATIONAL_WOMANS_DAY = false;
    public static volatile boolean CHRISTMAS = false;
    public static volatile boolean HALLOWEEN = false;
    public static volatile boolean HUNG_VUONG = false;
    public static volatile boolean TRUNG_THU = false;
    public static volatile boolean TOP_UP = false;
    public static volatile boolean SUMMER_EVENT = false;
    public static volatile boolean VU_LAN_FOOD_EVENT = false;
    public static volatile boolean VALENTINE_EVENT = false;
    public static volatile boolean KOL_QUEST_EVENT = false;
    public static volatile boolean FREE_GEM_DAILY_EVENT = true;

    // =========================================================================
    // NHÓM 2: SỰ KIỆN KHUNG GIỜ & HOẠT ĐỘNG IN-GAME (Timed / Server Activities - 10 cờ)
    // =========================================================================
    public static volatile boolean BLACK_BALL_WAR = true;
    public static volatile boolean MABU_12H_EVENT = true;
    public static volatile boolean MABU_14H_EVENT = true;
    public static volatile boolean GOLDEN_FRIEZA_21H = true;
    public static volatile boolean HIRUDEGARN_EVENT = true;
    public static volatile boolean NGOC_RONG_NAMEC = true;
    public static volatile boolean SHENRON_EVENT = true;
    public static volatile boolean MARTIAL_ARTS_TOURNAMENT = true;
    public static volatile boolean MINIGAME_LUCKY = true;
    public static volatile boolean MINI_BOSS_EVENT = true;

    // =========================================================================
    // NHÓM 3: TÍNH NĂNG MỞ RỘNG — CẬP NHẬT TỪNG ĐỢT (Feature Rollout Flags)
    // =========================================================================
    public static volatile boolean FEATURE_NEW_FEATURES_ADMIN_ONLY = true;
    public static volatile boolean FEATURE_UPGRADE_PLUS_10 = true;
    public static volatile boolean FEATURE_NEW_MAPS_193_200 = true;
    public static volatile boolean FEATURE_MAP_197_OXY = true;
    public static volatile boolean FEATURE_MAPS_195_196 = true;
    public static volatile boolean FEATURE_NEW_MAPS_ADMIN_ONLY = true;
    public static volatile boolean FEATURE_BT4 = true;
    public static volatile boolean FEATURE_BT5 = true;
    public static volatile boolean FEATURE_DAI_THIEN_SU = true;
    // Sprint 6 Feature Rollout Flags (all enabled for live testing)
    public static volatile boolean FEATURE_BATTLE_PASS = true;
    public static volatile boolean FEATURE_BOSS_RADAR = true;
    public static volatile boolean FEATURE_CMD120_EXT = true;
    public static volatile boolean FEATURE_DAILY_CHECKIN = true;
    public static volatile boolean FEATURE_ENDLESS_TOWER = true;
    public static volatile boolean FEATURE_FLAG_SCHEDULER = true;
    public static volatile boolean FEATURE_LUCKY_WHEEL = true;
    public static volatile boolean FEATURE_OPS_WEBHOOK = true;
    public static volatile boolean FEATURE_RETENTION_HUB = true;
    // Sprint 7 Feature Rollout Flags (all enabled for live testing)
    public static volatile boolean FEATURE_CLAN_WAR = true;
    public static volatile boolean FEATURE_CODEX = true;
    public static volatile boolean FEATURE_GUILD_BOSS = true;
    public static volatile boolean FEATURE_SEASONAL_PVP = true;
    public static volatile boolean FEATURE_WORLD_BOSS_COOP = true;
    public static volatile boolean FEATURE_COMEBACK_BOOST = true;
    public static volatile boolean FEATURE_TRIVIA_EVENT = true;
    public static volatile boolean FEATURE_EVENT_ENGINE_V2 = true;
    public static volatile boolean FEATURE_WEEKLY_MINI_EVENTS = true;
    public static volatile boolean FEATURE_EVENT_AUTO_POSTS = true;
    // Sprint 8 Feature Rollout Flags (all enabled for live testing)
    public static volatile boolean FEATURE_BLACK_MARKET = true;
    public static volatile boolean FEATURE_ASCENSION = true;
    public static volatile boolean FEATURE_PET_2_0 = true;
    // Sprint 9 Feature Rollout Flags (all enabled for live testing)
    public static volatile boolean FEATURE_NEWBIE_7DAY = true;
    public static volatile boolean FEATURE_MENTOR_SYSTEM = true;
    public static volatile boolean FEATURE_VIP_MILESTONES = true;
    public static volatile boolean FEATURE_GIFTCODE_CAMPAIGN = true;
    public static volatile boolean FEATURE_CRAFTING_2_0 = true;
    public static volatile boolean FEATURE_TELEMETRY_BI = true;
    public static int MAX_ACTIVE_MAIN_TASK = 45;

    public static boolean isFeatureEnabledFor(boolean flag, player.Player player) {
        return flag && (!FEATURE_NEW_FEATURES_ADMIN_ONLY || (player != null && player.isAdmin()));
    }

    private static volatile boolean initialized = false;

    public static EventManager gI() {
        if (instance == null) {
            instance = new EventManager();
        }
        return instance;
    }

    public void init() {
        load();
        new Default().init();
        initialized = true;
        syncRuntime();
    }

    /** Giữ lại wrapper để tương thích ngược với các caller cũ. */
    public synchronized void ensureActiveEventsInitialized() {
        syncRuntime();
    }

    /**
     * Đảm bảo luôn chỉ bật tối đa 1 sự kiện lễ hội chính tại một thời điểm.
     * Nếu file config hoặc admin bật nhiều cờ cùng lúc, giữ lại cờ đầu tiên theo thứ tự ưu tiên.
     */
    public static synchronized void enforceSingleMainSeasonalEvent() {
        boolean found = false;
        if (TRUNG_THU) { found = true; }
        if (CHRISTMAS) { if (found) CHRISTMAS = false; else found = true; }
        if (LUNNAR_NEW_YEAR) { if (found) LUNNAR_NEW_YEAR = false; else found = true; }
        if (HALLOWEEN) { if (found) HALLOWEEN = false; else found = true; }
        if (HUNG_VUONG) { if (found) HUNG_VUONG = false; else found = true; }
        if (INTERNATIONAL_WOMANS_DAY) { if (found) INTERNATIONAL_WOMANS_DAY = false; else found = true; }
        if (SUMMER_EVENT) { if (found) SUMMER_EVENT = false; else found = true; }
        if (VU_LAN_FOOD_EVENT) { if (found) VU_LAN_FOOD_EVENT = false; else found = true; }
        if (VALENTINE_EVENT) { if (found) VALENTINE_EVENT = false; else found = true; }
    }

    /**
     * Đồng bộ ngay trạng thái tất cả 22 sự kiện + tính năng vào runtime (spawn/thu hồi Boss sự kiện,
     * kích hoạt/tắt Ngọc Rồng Namek, nạp NPC sự kiện...). An toàn gọi nhiều lần.
     */
    public static synchronized void syncRuntime() {
        if (!initialized || !ServerManager.isRunning || Manager.MAPS == null || Manager.MAPS.isEmpty()) {
            return;
        }
        enforceSingleMainSeasonalEvent();

        // 1. Tết Nguyên Đán (NPC 49 map 0 + 10 Boss Lân Con)
        if (LUNNAR_NEW_YEAR) {
            if (LunarNewYearEventManager.gI().getBosses().isEmpty()) {
                new LunarNewYear().init();
            } else {
                new LunarNewYear().npc();
            }
        } else {
            dismissManagerBosses(LunarNewYearEventManager.gI());
        }

        // 2. Quốc Tế Phụ Nữ 8/3 & 20/10 (NPC 75 tại Đảo Kamê & 3 Làng)
        if (INTERNATIONAL_WOMANS_DAY) {
            new InternationalWomensDay().init();
        }

        // 3. Halloween (NPC 75 + 10 Bí Ma, 10 Ma Trơi, 10 Dơi)
        if (HALLOWEEN) {
            if (HalloweenEventManager.gI().getBosses().isEmpty()) {
                new Halloween().init();
            } else {
                new Halloween().npc();
            }
        } else {
            dismissManagerBosses(HalloweenEventManager.gI());
        }

        // 4. Giáng Sinh / Noel (Ông Già Noel, Cây Thông Noel, Goku Santa, ChiChi Tuần Lộc)
        if (CHRISTMAS) {
            if (ChristmasEventManager.gI().getBosses().isEmpty()) {
                new Christmas().init();
            } else {
                new Christmas().npc();
            }
        } else {
            dismissManagerBosses(ChristmasEventManager.gI());
            dismissMatchingBosses(BossManager.gI(),
                    b -> b instanceof GokuSanta || b instanceof ChiChiTuanLoc);
        }

        // 5. Giỗ Tổ Hùng Vương (10 Thủy Tinh + Sơn Tinh, NPC Vua Hùng & Nồi Bánh)
        if (HUNG_VUONG) {
            if (HungVuongEventManager.gI().getBosses().isEmpty()) {
                new HungVuong().init();
            } else {
                new HungVuong().npc();
            }
        } else {
            dismissManagerBosses(HungVuongEventManager.gI());
        }

        // 6. Trung Thu (Nồi Bánh, Khỉ Đột, Nguyệt Thần, Nhật Thần, Thỏ Đại Ca)
        if (TRUNG_THU) {
            if (TrungThuEventManager.gI().getBosses().isEmpty()) {
                new TrungThu().init();
            } else {
                new TrungThu().npc();
            }
        } else {
            dismissManagerBosses(TrungThuEventManager.gI());
            dismissMatchingBosses(BossManager.gI(), b -> b instanceof ThoDaiCa);
        }

        // 6b. Valentine (NPC 75 tại Đảo Kamê & 3 Làng)
        if (VALENTINE_EVENT) {
            new InternationalWomensDay().npc();
        }

        // 7. Đua Top Nạp
        if (TOP_UP) {
            new TopUp().init();
        }

        // 8. Sự Kiện Hè & Thiếu Nhi (20 Boss Mặt Trời + Xe Nước Mía + ChiChi + rơi Khúc mía 1612)
        if (SUMMER_EVENT) {
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof MatTroi)) {
                BossManager.gI().createBoss(BossID.MAT_TROI, 20);
            }
        } else {
            dismissMatchingBosses(BossManager.gI(), b -> b instanceof MatTroi);
        }

        // 9. Boss Mini Sự Kiện (5 Ăn Trộm, 5 Ở Dơ, 2 Sói Hẹc Quyn)
        if (MINI_BOSS_EVENT) {
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof AnTrom)) {
                BossManager.gI().createBoss(BossID.AN_TROM, 5);
            }
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof Odo)) {
                BossManager.gI().createBoss(BossID.O_DO1, 5);
            }
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof SoiHecQuyn)) {
                BossManager.gI().createBoss(BossID.SOI_HEC_QUYN1, 2);
            }
        } else {
            dismissMatchingBosses(BossManager.gI(),
                    b -> b instanceof AnTrom || b instanceof Odo || b instanceof SoiHecQuyn);
        }

        // 10. Ngọc Rồng Namek
        try {
            NgocRongNamecService.gI().syncEventState(NGOC_RONG_NAMEC);
        } catch (Exception ignored) {
        }

        // 11. 3 Bản Đồ Endgame Mới (193 / 197 / 200) & 4 Siêu Boss
        if (FEATURE_NEW_MAPS_193_200) {
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof UltimateHearts)) {
                BossManager.gI().createBoss(BossID.ULTIMATE_HEARTS, 1);
            }
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof BrolySuperBoss)) {
                BossManager.gI().createBoss(BossID.BROLY_SUPER_BOSS, 1);
            }
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof GogetaUIEgoBoss)) {
                BossManager.gI().createBoss(BossID.GOGETA_UI_EGO, 1);
            }
            if (!hasBossMatching(BossManager.gI(), b -> b instanceof VegitoUltraEgoBoss)) {
                BossManager.gI().createBoss(BossID.VEGITO_ULTRA_EGO, 1);
            }
        } else {
            dismissMatchingBosses(BossManager.gI(),
                    b -> b instanceof UltimateHearts || b instanceof BrolySuperBoss
                            || b instanceof GogetaUIEgoBoss || b instanceof VegitoUltraEgoBoss);
        }
    }

    private static boolean hasBossMatching(BossManager manager, Predicate<Boss> predicate) {
        List<Boss> bosses = manager.getBosses();
        List<Boss> snapshot;
        synchronized (bosses) {
            snapshot = new ArrayList<>(bosses);
        }
        for (Boss b : snapshot) {
            if (b != null && predicate.test(b)) {
                return true;
            }
        }
        return false;
    }

    private static void dismissManagerBosses(BossManager manager) {
        dismissMatchingBosses(manager, b -> true);
    }

    private static void dismissMatchingBosses(BossManager manager, Predicate<Boss> predicate) {
        List<Boss> bosses = manager.getBosses();
        List<Boss> snapshot;
        synchronized (bosses) {
            snapshot = new ArrayList<>(bosses);
        }
        for (Boss b : snapshot) {
            if (b == null || !predicate.test(b)) {
                continue;
            }
            dismissSingleBoss(manager, b);
        }
    }

    private static void dismissSingleBoss(BossManager manager, Boss boss) {
        if (boss == null) {
            return;
        }
        if (boss.bossAppearTogether != null) {
            for (Boss[] group : boss.bossAppearTogether) {
                if (group == null) {
                    continue;
                }
                for (Boss child : group) {
                    if (child != null) {
                        exitAndRemoveBoss(manager, child);
                    }
                }
            }
        }
        exitAndRemoveBoss(manager, boss);
    }

    private static void exitAndRemoveBoss(BossManager manager, Boss boss) {
        try {
            if (boss.zone != null) {
                ChangeMapService.gI().exitMap(boss);
            }
        } catch (Exception ignored) {
        }
        boss.zone = null;
        boss.changeStatus(BossStatus.LEAVE_MAP);
        manager.removeBoss(boss);
    }

    /** Đọc trạng thái bật/tắt sự kiện từ {@link #CONFIG_FILE} (nếu có). */
    public static synchronized void load() {
        File f = new File(CONFIG_FILE);
        if (!f.exists()) {
            return;
        }
        Properties p = new Properties();
        try (FileInputStream fis = new FileInputStream(f)) {
            p.load(fis);
            LUNNAR_NEW_YEAR = readBool(p, "LUNNAR_NEW_YEAR", LUNNAR_NEW_YEAR);
            INTERNATIONAL_WOMANS_DAY = readBool(p, "INTERNATIONAL_WOMANS_DAY", INTERNATIONAL_WOMANS_DAY);
            CHRISTMAS = readBool(p, "CHRISTMAS", CHRISTMAS);
            HALLOWEEN = readBool(p, "HALLOWEEN", HALLOWEEN);
            HUNG_VUONG = readBool(p, "HUNG_VUONG", HUNG_VUONG);
            TRUNG_THU = readBool(p, "TRUNG_THU", TRUNG_THU);
            TOP_UP = readBool(p, "TOP_UP", TOP_UP);
            SUMMER_EVENT = readBool(p, "SUMMER_EVENT", SUMMER_EVENT);
            VU_LAN_FOOD_EVENT = readBool(p, "VU_LAN_FOOD_EVENT", VU_LAN_FOOD_EVENT);
            VALENTINE_EVENT = readBool(p, "VALENTINE_EVENT", VALENTINE_EVENT);
            KOL_QUEST_EVENT = readBool(p, "KOL_QUEST_EVENT", KOL_QUEST_EVENT);
            FREE_GEM_DAILY_EVENT = readBool(p, "FREE_GEM_DAILY_EVENT", FREE_GEM_DAILY_EVENT);

            BLACK_BALL_WAR = readBool(p, "BLACK_BALL_WAR", BLACK_BALL_WAR);
            MABU_12H_EVENT = readBool(p, "MABU_12H_EVENT", MABU_12H_EVENT);
            MABU_14H_EVENT = readBool(p, "MABU_14H_EVENT", MABU_14H_EVENT);
            GOLDEN_FRIEZA_21H = readBool(p, "GOLDEN_FRIEZA_21H", GOLDEN_FRIEZA_21H);
            HIRUDEGARN_EVENT = readBool(p, "HIRUDEGARN_EVENT", HIRUDEGARN_EVENT);
            NGOC_RONG_NAMEC = readBool(p, "NGOC_RONG_NAMEC", NGOC_RONG_NAMEC);
            SHENRON_EVENT = readBool(p, "SHENRON_EVENT", SHENRON_EVENT);
            MARTIAL_ARTS_TOURNAMENT = readBool(p, "MARTIAL_ARTS_TOURNAMENT", MARTIAL_ARTS_TOURNAMENT);
            MINIGAME_LUCKY = readBool(p, "MINIGAME_LUCKY", MINIGAME_LUCKY);
            MINI_BOSS_EVENT = readBool(p, "MINI_BOSS_EVENT", MINI_BOSS_EVENT);

            FEATURE_NEW_FEATURES_ADMIN_ONLY = readBool(p, "FEATURE_NEW_FEATURES_ADMIN_ONLY", FEATURE_NEW_FEATURES_ADMIN_ONLY);
            FEATURE_UPGRADE_PLUS_10 = readBool(p, "FEATURE_UPGRADE_PLUS_10", FEATURE_UPGRADE_PLUS_10);
            FEATURE_NEW_MAPS_193_200 = readBool(p, "FEATURE_NEW_MAPS_193_200", FEATURE_NEW_MAPS_193_200);
            FEATURE_MAP_197_OXY = readBool(p, "FEATURE_MAP_197_OXY", FEATURE_MAP_197_OXY);
            FEATURE_MAPS_195_196 = readBool(p, "FEATURE_MAPS_195_196", FEATURE_MAPS_195_196);
            FEATURE_NEW_MAPS_ADMIN_ONLY = readBool(p, "FEATURE_NEW_MAPS_ADMIN_ONLY", FEATURE_NEW_MAPS_ADMIN_ONLY);
            FEATURE_BT4 = readBool(p, "FEATURE_BT4", FEATURE_BT4);
            FEATURE_BT5 = readBool(p, "FEATURE_BT5", FEATURE_BT5);
            FEATURE_DAI_THIEN_SU = readBool(p, "FEATURE_DAI_THIEN_SU", FEATURE_DAI_THIEN_SU);
            FEATURE_BATTLE_PASS = readBool(p, "FEATURE_BATTLE_PASS", FEATURE_BATTLE_PASS);
            FEATURE_BOSS_RADAR = readBool(p, "FEATURE_BOSS_RADAR", FEATURE_BOSS_RADAR);
            FEATURE_CMD120_EXT = readBool(p, "FEATURE_CMD120_EXT", FEATURE_CMD120_EXT);
            FEATURE_DAILY_CHECKIN = readBool(p, "FEATURE_DAILY_CHECKIN", FEATURE_DAILY_CHECKIN);
            FEATURE_ENDLESS_TOWER = readBool(p, "FEATURE_ENDLESS_TOWER", FEATURE_ENDLESS_TOWER);
            FEATURE_FLAG_SCHEDULER = readBool(p, "FEATURE_FLAG_SCHEDULER", FEATURE_FLAG_SCHEDULER);
            FEATURE_LUCKY_WHEEL = readBool(p, "FEATURE_LUCKY_WHEEL", FEATURE_LUCKY_WHEEL);
            FEATURE_OPS_WEBHOOK = readBool(p, "FEATURE_OPS_WEBHOOK", FEATURE_OPS_WEBHOOK);
            FEATURE_RETENTION_HUB = readBool(p, "FEATURE_RETENTION_HUB", FEATURE_RETENTION_HUB);
            FEATURE_CLAN_WAR = readBool(p, "FEATURE_CLAN_WAR", FEATURE_CLAN_WAR);
            FEATURE_CODEX = readBool(p, "FEATURE_CODEX", FEATURE_CODEX);
            FEATURE_GUILD_BOSS = readBool(p, "FEATURE_GUILD_BOSS", FEATURE_GUILD_BOSS);
            FEATURE_SEASONAL_PVP = readBool(p, "FEATURE_SEASONAL_PVP", FEATURE_SEASONAL_PVP);
            FEATURE_WORLD_BOSS_COOP = readBool(p, "FEATURE_WORLD_BOSS_COOP", FEATURE_WORLD_BOSS_COOP);
            FEATURE_COMEBACK_BOOST = readBool(p, "FEATURE_COMEBACK_BOOST", FEATURE_COMEBACK_BOOST);
            FEATURE_TRIVIA_EVENT = readBool(p, "FEATURE_TRIVIA_EVENT", FEATURE_TRIVIA_EVENT);
            FEATURE_EVENT_ENGINE_V2 = readBool(p, "FEATURE_EVENT_ENGINE_V2", FEATURE_EVENT_ENGINE_V2);
            FEATURE_WEEKLY_MINI_EVENTS = readBool(p, "FEATURE_WEEKLY_MINI_EVENTS", FEATURE_WEEKLY_MINI_EVENTS);
            FEATURE_EVENT_AUTO_POSTS = readBool(p, "FEATURE_EVENT_AUTO_POSTS", FEATURE_EVENT_AUTO_POSTS);
            FEATURE_BLACK_MARKET = readBool(p, "FEATURE_BLACK_MARKET", FEATURE_BLACK_MARKET);
            FEATURE_ASCENSION = readBool(p, "FEATURE_ASCENSION", FEATURE_ASCENSION);
            FEATURE_PET_2_0 = readBool(p, "FEATURE_PET_2_0", FEATURE_PET_2_0);
            FEATURE_NEWBIE_7DAY = readBool(p, "FEATURE_NEWBIE_7DAY", FEATURE_NEWBIE_7DAY);
            FEATURE_MENTOR_SYSTEM = readBool(p, "FEATURE_MENTOR_SYSTEM", FEATURE_MENTOR_SYSTEM);
            FEATURE_VIP_MILESTONES = readBool(p, "FEATURE_VIP_MILESTONES", FEATURE_VIP_MILESTONES);
            FEATURE_GIFTCODE_CAMPAIGN = readBool(p, "FEATURE_GIFTCODE_CAMPAIGN", FEATURE_GIFTCODE_CAMPAIGN);
            FEATURE_CRAFTING_2_0 = readBool(p, "FEATURE_CRAFTING_2_0", FEATURE_CRAFTING_2_0);
            FEATURE_TELEMETRY_BI = readBool(p, "FEATURE_TELEMETRY_BI", FEATURE_TELEMETRY_BI);
            MAX_ACTIVE_MAIN_TASK = Math.max(28, Math.min(45, readInt(p, "MAX_ACTIVE_MAIN_TASK", MAX_ACTIVE_MAIN_TASK)));
            enforceSingleMainSeasonalEvent();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Ghi trạng thái bật/tắt sự kiện hiện tại xuống {@link #CONFIG_FILE}. */
    public static synchronized void save() {
        Properties p = new Properties();
        p.setProperty("LUNNAR_NEW_YEAR", String.valueOf(LUNNAR_NEW_YEAR));
        p.setProperty("INTERNATIONAL_WOMANS_DAY", String.valueOf(INTERNATIONAL_WOMANS_DAY));
        p.setProperty("CHRISTMAS", String.valueOf(CHRISTMAS));
        p.setProperty("HALLOWEEN", String.valueOf(HALLOWEEN));
        p.setProperty("HUNG_VUONG", String.valueOf(HUNG_VUONG));
        p.setProperty("TRUNG_THU", String.valueOf(TRUNG_THU));
        p.setProperty("TOP_UP", String.valueOf(TOP_UP));
        p.setProperty("SUMMER_EVENT", String.valueOf(SUMMER_EVENT));
        p.setProperty("VU_LAN_FOOD_EVENT", String.valueOf(VU_LAN_FOOD_EVENT));
        p.setProperty("VALENTINE_EVENT", String.valueOf(VALENTINE_EVENT));
        p.setProperty("KOL_QUEST_EVENT", String.valueOf(KOL_QUEST_EVENT));
        p.setProperty("FREE_GEM_DAILY_EVENT", String.valueOf(FREE_GEM_DAILY_EVENT));

        p.setProperty("BLACK_BALL_WAR", String.valueOf(BLACK_BALL_WAR));
        p.setProperty("MABU_12H_EVENT", String.valueOf(MABU_12H_EVENT));
        p.setProperty("MABU_14H_EVENT", String.valueOf(MABU_14H_EVENT));
        p.setProperty("GOLDEN_FRIEZA_21H", String.valueOf(GOLDEN_FRIEZA_21H));
        p.setProperty("HIRUDEGARN_EVENT", String.valueOf(HIRUDEGARN_EVENT));
        p.setProperty("NGOC_RONG_NAMEC", String.valueOf(NGOC_RONG_NAMEC));
        p.setProperty("SHENRON_EVENT", String.valueOf(SHENRON_EVENT));
        p.setProperty("MARTIAL_ARTS_TOURNAMENT", String.valueOf(MARTIAL_ARTS_TOURNAMENT));
        p.setProperty("MINIGAME_LUCKY", String.valueOf(MINIGAME_LUCKY));
        p.setProperty("MINI_BOSS_EVENT", String.valueOf(MINI_BOSS_EVENT));

        p.setProperty("FEATURE_NEW_FEATURES_ADMIN_ONLY", String.valueOf(FEATURE_NEW_FEATURES_ADMIN_ONLY));
        p.setProperty("FEATURE_UPGRADE_PLUS_10", String.valueOf(FEATURE_UPGRADE_PLUS_10));
        p.setProperty("FEATURE_NEW_MAPS_193_200", String.valueOf(FEATURE_NEW_MAPS_193_200));
        p.setProperty("FEATURE_MAP_197_OXY", String.valueOf(FEATURE_MAP_197_OXY));
        p.setProperty("FEATURE_MAPS_195_196", String.valueOf(FEATURE_MAPS_195_196));
        p.setProperty("FEATURE_NEW_MAPS_ADMIN_ONLY", String.valueOf(FEATURE_NEW_MAPS_ADMIN_ONLY));
        p.setProperty("FEATURE_BT4", String.valueOf(FEATURE_BT4));
        p.setProperty("FEATURE_BT5", String.valueOf(FEATURE_BT5));
        p.setProperty("FEATURE_DAI_THIEN_SU", String.valueOf(FEATURE_DAI_THIEN_SU));
        p.setProperty("FEATURE_BATTLE_PASS", String.valueOf(FEATURE_BATTLE_PASS));
        p.setProperty("FEATURE_BOSS_RADAR", String.valueOf(FEATURE_BOSS_RADAR));
        p.setProperty("FEATURE_CMD120_EXT", String.valueOf(FEATURE_CMD120_EXT));
        p.setProperty("FEATURE_DAILY_CHECKIN", String.valueOf(FEATURE_DAILY_CHECKIN));
        p.setProperty("FEATURE_ENDLESS_TOWER", String.valueOf(FEATURE_ENDLESS_TOWER));
        p.setProperty("FEATURE_FLAG_SCHEDULER", String.valueOf(FEATURE_FLAG_SCHEDULER));
        p.setProperty("FEATURE_LUCKY_WHEEL", String.valueOf(FEATURE_LUCKY_WHEEL));
        p.setProperty("FEATURE_OPS_WEBHOOK", String.valueOf(FEATURE_OPS_WEBHOOK));
        p.setProperty("FEATURE_RETENTION_HUB", String.valueOf(FEATURE_RETENTION_HUB));
        p.setProperty("FEATURE_CLAN_WAR", String.valueOf(FEATURE_CLAN_WAR));
        p.setProperty("FEATURE_CODEX", String.valueOf(FEATURE_CODEX));
        p.setProperty("FEATURE_GUILD_BOSS", String.valueOf(FEATURE_GUILD_BOSS));
        p.setProperty("FEATURE_SEASONAL_PVP", String.valueOf(FEATURE_SEASONAL_PVP));
        p.setProperty("FEATURE_WORLD_BOSS_COOP", String.valueOf(FEATURE_WORLD_BOSS_COOP));
        p.setProperty("FEATURE_COMEBACK_BOOST", String.valueOf(FEATURE_COMEBACK_BOOST));
        p.setProperty("FEATURE_TRIVIA_EVENT", String.valueOf(FEATURE_TRIVIA_EVENT));
        p.setProperty("FEATURE_EVENT_ENGINE_V2", String.valueOf(FEATURE_EVENT_ENGINE_V2));
        p.setProperty("FEATURE_WEEKLY_MINI_EVENTS", String.valueOf(FEATURE_WEEKLY_MINI_EVENTS));
        p.setProperty("FEATURE_EVENT_AUTO_POSTS", String.valueOf(FEATURE_EVENT_AUTO_POSTS));
        p.setProperty("FEATURE_BLACK_MARKET", String.valueOf(FEATURE_BLACK_MARKET));
        p.setProperty("FEATURE_ASCENSION", String.valueOf(FEATURE_ASCENSION));
        p.setProperty("FEATURE_PET_2_0", String.valueOf(FEATURE_PET_2_0));
        p.setProperty("FEATURE_NEWBIE_7DAY", String.valueOf(FEATURE_NEWBIE_7DAY));
        p.setProperty("FEATURE_MENTOR_SYSTEM", String.valueOf(FEATURE_MENTOR_SYSTEM));
        p.setProperty("FEATURE_VIP_MILESTONES", String.valueOf(FEATURE_VIP_MILESTONES));
        p.setProperty("FEATURE_GIFTCODE_CAMPAIGN", String.valueOf(FEATURE_GIFTCODE_CAMPAIGN));
        p.setProperty("FEATURE_CRAFTING_2_0", String.valueOf(FEATURE_CRAFTING_2_0));
        p.setProperty("FEATURE_TELEMETRY_BI", String.valueOf(FEATURE_TELEMETRY_BI));
        p.setProperty("MAX_ACTIVE_MAIN_TASK", String.valueOf(Math.max(28, Math.min(45, MAX_ACTIVE_MAIN_TASK))));
        File target = new File(CONFIG_FILE);
        File tmp = new File(CONFIG_FILE + ".tmp");
        try {
            try (FileOutputStream fos = new FileOutputStream(tmp)) {
                p.store(fos, "Cau hinh bat/tat su kien (Event on/off config)");
                fos.flush();
                fos.getFD().sync();
            }
            try {
                Files.move(tmp.toPath(), target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            if (tmp.exists()) {
                tmp.delete();
            }
            e.printStackTrace();
        }
    }

    private static boolean readBool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static int readInt(Properties p, String key, int def) {
        String v = p.getProperty(key);
        if (v == null || v.trim().isEmpty()) {
            return def;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
