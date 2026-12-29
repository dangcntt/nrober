package event;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import database.RewardInboxDAO;
import server.DBConnecter;
import server.OpsAlertNotifier;
import utils.Logger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Event Engine 2.0 (Config-Driven Dynamic Event Framework).
 * <p>
 * Thiết kế Strangler-Fig an toàn theo {@code docs/research/07_EVENT_ENGINE_2_AND_6MONTH_CALENDAR.md}:
 * <ul>
 *   <li>Khi {@link EventManager#FEATURE_EVENT_ENGINE_V2} == {@code false}:
 *       mọi kiểm tra {@link #isActive(String)} fallback 100% về {@link EventManager} truyền thống.</li>
 *   <li>Khi bật: đọc từ immutable {@link EventRuntimeSnapshot} nạp từ 8 bảng MySQL
 *       ({@code event_definitions}, {@code event_drop_rules}, {@code event_npc_overrides},
 *       {@code event_shop_offers}, {@code event_reward_milestones}, {@code event_milestone_claims},
 *       {@code event_mini_schedule}, {@code event_audit_logs}) — zero-lock read trên hot path.</li>
 *   <li>Xác suất rơi đồ dùng basis points nguyên ({@code 1..10000} = {@code 0.01%..100.00%})
 *       và nhân hệ số Cỏ 4 lá bằng {@code double} để loại bỏ lỗi cắt phần nguyên {@code (int)}.</li>
 *   <li>Tương thích Gson 2.8.2 ({@code new JsonParser().parse(...)} — tránh API Gson 2.8.6+).</li>
 *   <li>Tự động ẩn/hiện bài viết forum tuân thủ nghiêm quy ước codebase:
 *       {@code posts.trangthai = 0} (HIỂN THỊ), {@code 1} (ẨN / DRAFT),
 *       bảo vệ tuyệt đối các ID {@code #123–#140}.</li>
 * </ul>
 */
public final class EventEngineV2 {

    public static final int BASIS_POINTS_MAX = 10_000;
    public static final int MAX_MOB_RULE_RATE_BP = 500;
    public static final int WARN_MOB_RULE_RATE_BP = 400;
    public static final int MAX_MOB_MAP_TOTAL_RATE_BP = 1_500;
    public static final int MAX_BOSS_RULE_RATE_BP = 4_500;
    public static final int WARN_BOSS_RULE_RATE_BP = 3_500;
    public static final int ITEM_GOLD_BAR = 457;
    public static final long MIN_GOLD_BAR_SHOP_PRICE = 37_000_000L;
    public static final double MAX_MINI_TNSM_MULT = 3.0;
    public static final double WARN_MINI_TNSM_MULT = 2.0;
    public static final double MAX_MINI_DROP_MULT = 1.5;
    public static final double MAX_MINI_GOLD_MULT = 1.5;
    public static final int MAX_QTY_PER_DROP = 999;
    public static final int MAX_BOX_GOLD_BAR_QTY = 5;
    public static final int MAX_TOP_GOLD_BAR_QTY = 25;
    public static final int PROTECTED_POST_MIN_ID = 123;
    public static final int PROTECTED_POST_MAX_ID = 140;

    private static final long SCHEDULER_POLL_SEC = 30L;
    private static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private static final Set<String> VALID_AUDIT_ACTIONS;
    static {
        Set<String> s = new HashSet<>();
        Collections.addAll(s, "DRAFT_SAVE", "VALIDATE_FAIL", "PUBLISH", "ROLLBACK",
                "PAUSE", "AUTO_START", "AUTO_END", "MINI_TRIGGER");
        VALID_AUDIT_ACTIONS = Collections.unmodifiableSet(s);
    }

    /** Danh sách 7 loại mini-event xoay vòng chuẩn lịch LiveOps 6 tháng (H1/2027, 26 tuần). */
    public static final List<WeeklyMiniTemplate> WEEKLY_MINI_CALENDAR_H1_2027;
    static {
        List<WeeklyMiniTemplate> list = new ArrayList<>();
        list.add(new WeeklyMiniTemplate(1, "MINI_X2_TNSM_WKND", "x2 TNSM Cuối Tuần", 65, "18:00:00", "23:59:59", 2.0, 1.0, 1.0));
        list.add(new WeeklyMiniTemplate(2, "MINI_TOWER_RACE", "Đua Top Tháp Vô Tận", 65, "00:00:00", "23:59:59", 1.0, 1.0, 1.0));
        list.add(new WeeklyMiniTemplate(3, "MINI_CLAN_WAR", "Bang Chiến Liên Kênh", 21, "21:15:00", "22:00:00", 1.0, 1.0, 1.0));
        list.add(new WeeklyMiniTemplate(4, "MINI_BLACK_MARKET", "Chợ Đen Cuối Tuần", 65, "00:00:00", "23:59:59", 1.0, 1.0, 1.0));
        list.add(new WeeklyMiniTemplate(5, "MINI_WORLD_BOSS", "Đại Chiến World Boss", 65, "20:00:00", "21:30:00", 1.0, 1.2, 1.0));
        list.add(new WeeklyMiniTemplate(6, "MINI_TRIVIA", "Đố Vui Vũ Trụ", 65, "19:30:00", "20:30:00", 1.0, 1.0, 1.0));
        list.add(new WeeklyMiniTemplate(7, "MINI_COOP_TREASURE", "Săn Kho Báu Co-Op", 65, "18:00:00", "23:59:59", 1.2, 1.2, 1.0));
        WEEKLY_MINI_CALENDAR_H1_2027 = Collections.unmodifiableList(list);
    }

    private static volatile EventRuntimeSnapshot snapshot = EventRuntimeSnapshot.EMPTY;
    private static volatile long lastReloadAtMs = 0L;
    private static final AtomicBoolean SCHEDULER_RUNNING = new AtomicBoolean(false);
    private static final Object SCHEDULER_LOCK = new Object();
    private static volatile ScheduledExecutorService scheduler;

    private EventEngineV2() {
    }

    // =========================================================================
    // DATA MODELS (IMMUTABLE SNAPSHOT)
    // =========================================================================

    public static final class WeeklyMiniTemplate {
        public final int weekSlot;
        public final String eventKey;
        public final String label;
        public final int dayMask;
        public final String startTime;
        public final String endTime;
        public final double tnsmMult;
        public final double dropBpMult;
        public final double goldCapMult;

        public WeeklyMiniTemplate(int weekSlot, String eventKey, String label, int dayMask,
                String startTime, String endTime, double tnsmMult, double dropBpMult, double goldCapMult) {
            this.weekSlot = weekSlot;
            this.eventKey = eventKey;
            this.label = label;
            this.dayMask = dayMask;
            this.startTime = startTime;
            this.endTime = endTime;
            this.tnsmMult = tnsmMult;
            this.dropBpMult = dropBpMult;
            this.goldCapMult = goldCapMult;
        }
    }

    public static final class EventDefinition {
        public final int id;
        public final String eventKey;
        public final String legacyFlagKey;
        public final String eventType;
        public final String title;
        public final String shortLabel;
        public final String subtitle;
        public final String badgeLabel;
        public final String bannerPath;
        public final Integer forumPostId;
        public final String status;
        public final int priority;
        public final long startAtMs;
        public final long endAtMs;
        public final long serverTargetPoints;
        public final int configVersion;
        public final String uiMetaJson;
        public final String bossSpawnJson;

        public EventDefinition(int id, String eventKey, String legacyFlagKey, String eventType,
                String title, String shortLabel, String subtitle, String badgeLabel, String bannerPath,
                Integer forumPostId, String status, int priority, long startAtMs, long endAtMs,
                long serverTargetPoints, int configVersion, String uiMetaJson, String bossSpawnJson) {
            this.id = id;
            this.eventKey = eventKey;
            this.legacyFlagKey = legacyFlagKey;
            this.eventType = eventType;
            this.title = title;
            this.shortLabel = shortLabel;
            this.subtitle = subtitle;
            this.badgeLabel = badgeLabel;
            this.bannerPath = bannerPath;
            this.forumPostId = forumPostId;
            this.status = status;
            this.priority = priority;
            this.startAtMs = startAtMs;
            this.endAtMs = endAtMs;
            this.serverTargetPoints = serverTargetPoints;
            this.configVersion = configVersion;
            this.uiMetaJson = uiMetaJson;
            this.bossSpawnJson = bossSpawnJson;
        }

        public boolean isWithinWindow(long nowMs) {
            if (startAtMs > 0L && nowMs < startAtMs) {
                return false;
            }
            if (endAtMs > 0L && nowMs > endAtMs) {
                return false;
            }
            return true;
        }

        public boolean isActiveAt(long nowMs) {
            return "ACTIVE".equalsIgnoreCase(status) && isWithinWindow(nowMs);
        }
    }

    public static final class DropPoolEntry {
        public final int itemId;
        public final int qtyMin;
        public final int qtyMax;
        public final int weight;
        public final String optionsJson;

        public DropPoolEntry(int itemId, int qtyMin, int qtyMax, int weight, String optionsJson) {
            this.itemId = itemId;
            this.qtyMin = qtyMin;
            this.qtyMax = qtyMax;
            this.weight = weight;
            this.optionsJson = optionsJson;
        }
    }

    public static final class DropRule {
        public final int id;
        public final int eventId;
        public final String eventKey;
        public final String sourceType;
        public final Set<Integer> mapIds;
        public final Set<Integer> excludeMaps;
        public final Set<Integer> bossIds;
        public final long minPower;
        public final List<DropPoolEntry> pool;
        public final int totalWeight;
        public final int rateBp;
        public final boolean applyCloverBonus;
        public final int dailyPlayerCap;
        public final int priority;
        public final boolean enabled;
        public final String note;

        public DropRule(int id, int eventId, String eventKey, String sourceType,
                Set<Integer> mapIds, Set<Integer> excludeMaps, Set<Integer> bossIds, long minPower,
                List<DropPoolEntry> pool, int rateBp, boolean applyCloverBonus,
                int dailyPlayerCap, int priority, boolean enabled, String note) {
            this.id = id;
            this.eventId = eventId;
            this.eventKey = eventKey;
            this.sourceType = sourceType;
            this.mapIds = mapIds;
            this.excludeMaps = excludeMaps;
            this.bossIds = bossIds;
            this.minPower = minPower;
            this.pool = pool;
            int wSum = 0;
            for (DropPoolEntry entry : pool) {
                wSum += Math.max(0, entry.weight);
            }
            this.totalWeight = wSum;
            this.rateBp = rateBp;
            this.applyCloverBonus = applyCloverBonus;
            this.dailyPlayerCap = dailyPlayerCap;
            this.priority = priority;
            this.enabled = enabled;
            this.note = note;
        }

        public boolean matches(String reqSourceType, int mapId, int bossId, long playerPower) {
            if (!enabled || !sourceType.equalsIgnoreCase(reqSourceType)) {
                return false;
            }
            if (!excludeMaps.isEmpty() && excludeMaps.contains(mapId)) {
                return false;
            }
            if (!mapIds.isEmpty() && !mapIds.contains(mapId)) {
                return false;
            }
            if (!bossIds.isEmpty() && !bossIds.contains(bossId)) {
                return false;
            }
            if (minPower > 0L && playerPower < minPower) {
                return false;
            }
            return totalWeight > 0;
        }
    }

    public static final class RolledDrop {
        public final int ruleId;
        public final String eventKey;
        public final int itemId;
        public final int qty;
        public final String optionsJson;

        public RolledDrop(int ruleId, String eventKey, int itemId, int qty, String optionsJson) {
            this.ruleId = ruleId;
            this.eventKey = eventKey;
            this.itemId = itemId;
            this.qty = qty;
            this.optionsJson = optionsJson;
        }
    }

    public static final class NpcOverride {
        public final int id;
        public final int eventId;
        public final String eventKey;
        public final int npcTempId;
        public final int mapId;
        public final int posX;
        public final int posY;
        public final String overrideMode;
        public final String menuTitle;
        public final String menuOptionsJson;
        public final boolean enabled;

        public NpcOverride(int id, int eventId, String eventKey, int npcTempId, int mapId,
                int posX, int posY, String overrideMode, String menuTitle, String menuOptionsJson, boolean enabled) {
            this.id = id;
            this.eventId = eventId;
            this.eventKey = eventKey;
            this.npcTempId = npcTempId;
            this.mapId = mapId;
            this.posX = posX;
            this.posY = posY;
            this.overrideMode = overrideMode;
            this.menuTitle = menuTitle;
            this.menuOptionsJson = menuOptionsJson;
            this.enabled = enabled;
        }
    }

    public static final class ShopOffer {
        public final int id;
        public final int eventId;
        public final String eventKey;
        public final String offerCode;
        public final int npcTempId;
        public final String offerType;
        public final long costGold;
        public final int costGem;
        public final int costRuby;
        public final String costItemsJson;
        public final String rewardItemsJson;
        public final int minEmptyBagSlots;
        public final int eventPoints;
        public final int limitPerPlayer;
        public final int limitPerDay;
        public final int limitServerStock;
        public final int soldCount;
        public final boolean enabled;

        public ShopOffer(int id, int eventId, String eventKey, String offerCode, int npcTempId,
                String offerType, long costGold, int costGem, int costRuby, String costItemsJson,
                String rewardItemsJson, int minEmptyBagSlots, int eventPoints,
                int limitPerPlayer, int limitPerDay, int limitServerStock, int soldCount, boolean enabled) {
            this.id = id;
            this.eventId = eventId;
            this.eventKey = eventKey;
            this.offerCode = offerCode;
            this.npcTempId = npcTempId;
            this.offerType = offerType;
            this.costGold = costGold;
            this.costGem = costGem;
            this.costRuby = costRuby;
            this.costItemsJson = costItemsJson;
            this.rewardItemsJson = rewardItemsJson;
            this.minEmptyBagSlots = minEmptyBagSlots;
            this.eventPoints = eventPoints;
            this.limitPerPlayer = limitPerPlayer;
            this.limitPerDay = limitPerDay;
            this.limitServerStock = limitServerStock;
            this.soldCount = soldCount;
            this.enabled = enabled;
        }
    }

    public static final class RewardMilestone {
        public final int id;
        public final int eventId;
        public final String eventKey;
        public final String scope;
        public final String milestoneCode;
        public final int thresholdValue;
        public final String title;
        public final Integer displayPct;
        public final String giftcodeHint;
        public final String rewardItemsJson;
        public final long rewardGold;
        public final int rewardGem;
        public final int rewardRuby;
        public final boolean enabled;

        public RewardMilestone(int id, int eventId, String eventKey, String scope, String milestoneCode,
                int thresholdValue, String title, Integer displayPct, String giftcodeHint,
                String rewardItemsJson, long rewardGold, int rewardGem, int rewardRuby, boolean enabled) {
            this.id = id;
            this.eventId = eventId;
            this.eventKey = eventKey;
            this.scope = scope;
            this.milestoneCode = milestoneCode;
            this.thresholdValue = thresholdValue;
            this.title = title;
            this.displayPct = displayPct;
            this.giftcodeHint = giftcodeHint;
            this.rewardItemsJson = rewardItemsJson;
            this.rewardGold = rewardGold;
            this.rewardGem = rewardGem;
            this.rewardRuby = rewardRuby;
            this.enabled = enabled;
        }
    }

    public static final class MiniSchedule {
        public final int id;
        public final int eventId;
        public final String eventKey;
        public final String scheduleName;
        public final int dayOfWeekMask;
        public final LocalTime startTime;
        public final LocalTime endTime;
        public final double tnsmMult;
        public final double dropBpMult;
        public final double goldCapMult;
        public final Integer autoPostId;
        public final LocalDate validFrom;
        public final LocalDate validTo;
        public final boolean enabled;

        public MiniSchedule(int id, int eventId, String eventKey, String scheduleName, int dayOfWeekMask,
                LocalTime startTime, LocalTime endTime, double tnsmMult, double dropBpMult, double goldCapMult,
                Integer autoPostId, LocalDate validFrom, LocalDate validTo, boolean enabled) {
            this.id = id;
            this.eventId = eventId;
            this.eventKey = eventKey;
            this.scheduleName = scheduleName;
            this.dayOfWeekMask = dayOfWeekMask;
            this.startTime = startTime;
            this.endTime = endTime;
            this.tnsmMult = tnsmMult;
            this.dropBpMult = dropBpMult;
            this.goldCapMult = goldCapMult;
            this.autoPostId = autoPostId;
            this.validFrom = validFrom;
            this.validTo = validTo;
            this.enabled = enabled;
        }

        public boolean isActiveAt(ZonedDateTime now) {
            if (!enabled || now == null) {
                return false;
            }
            LocalDate today = now.toLocalDate();
            if (validFrom != null && today.isBefore(validFrom)) {
                return false;
            }
            if (validTo != null && today.isAfter(validTo)) {
                return false;
            }
            int bit = dayMaskBit(now.getDayOfWeek());
            if ((dayOfWeekMask & bit) == 0) {
                return false;
            }
            LocalTime t = now.toLocalTime();
            if (startTime != null && endTime != null) {
                if (!endTime.isBefore(startTime)) {
                    return !t.isBefore(startTime) && !t.isAfter(endTime);
                } else {
                    return !t.isBefore(startTime) || !t.isAfter(endTime);
                }
            }
            return true;
        }
    }

    public static final class EventRuntimeSnapshot {
        public static final EventRuntimeSnapshot EMPTY = new EventRuntimeSnapshot(
                0L,
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyList(),
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyMap(),
                Collections.emptyList()
        );

        public final long loadedAtMs;
        public final Map<String, EventDefinition> defsByKey;
        public final Map<String, EventDefinition> defsByLegacyKey;
        public final List<DropRule> dropRules;
        public final Map<Integer, List<NpcOverride>> npcOverridesByMap;
        public final Map<String, List<ShopOffer>> shopOffersByEvent;
        public final Map<String, List<RewardMilestone>> milestonesByEvent;
        public final List<MiniSchedule> miniSchedules;

        public EventRuntimeSnapshot(long loadedAtMs,
                Map<String, EventDefinition> defsByKey,
                Map<String, EventDefinition> defsByLegacyKey,
                List<DropRule> dropRules,
                Map<Integer, List<NpcOverride>> npcOverridesByMap,
                Map<String, List<ShopOffer>> shopOffersByEvent,
                Map<String, List<RewardMilestone>> milestonesByEvent,
                List<MiniSchedule> miniSchedules) {
            this.loadedAtMs = loadedAtMs;
            this.defsByKey = Collections.unmodifiableMap(defsByKey);
            this.defsByLegacyKey = Collections.unmodifiableMap(defsByLegacyKey);
            this.dropRules = Collections.unmodifiableList(dropRules);
            this.npcOverridesByMap = Collections.unmodifiableMap(npcOverridesByMap);
            this.shopOffersByEvent = Collections.unmodifiableMap(shopOffersByEvent);
            this.milestonesByEvent = Collections.unmodifiableMap(milestonesByEvent);
            this.miniSchedules = Collections.unmodifiableList(miniSchedules);
        }

        public boolean isActiveNow(String eventKey, long nowMs) {
            if (eventKey == null || eventKey.trim().isEmpty()) {
                return false;
            }
            String k = eventKey.trim().toUpperCase();
            EventDefinition def = defsByKey.get(k);
            if (def == null) {
                def = defsByLegacyKey.get(k);
            }
            return def != null && def.isActiveAt(nowMs);
        }

        public String getActiveMainEventKey(long nowMs) {
            for (EventDefinition def : defsByKey.values()) {
                if ("SEASONAL_MAIN".equalsIgnoreCase(def.eventType) && def.isActiveAt(nowMs)) {
                    return def.eventKey;
                }
            }
            return null;
        }
    }

    public static final class ValidationResult {
        public final boolean ok;
        public final String primaryErrorCode;
        public final List<String> blockers;
        public final List<String> warnings;

        public ValidationResult(String primaryErrorCode, List<String> blockers, List<String> warnings) {
            this.ok = blockers.isEmpty();
            this.primaryErrorCode = primaryErrorCode;
            this.blockers = Collections.unmodifiableList(blockers);
            this.warnings = Collections.unmodifiableList(warnings);
        }
    }

    // =========================================================================
    // PUBLIC FACADE API (STRANGLER-FIG)
    // =========================================================================

    public static EventRuntimeSnapshot getSnapshot() {
        return snapshot;
    }

    public static long getLastReloadAtMs() {
        return lastReloadAtMs;
    }

    public static boolean isEngineEnabled() {
        return EventManager.FEATURE_EVENT_ENGINE_V2;
    }

    /**
     * Cổng kiểm tra thống nhất thay dần cho {@code EventManager.X}.
     * Fallback 100% về {@link EventManager} khi {@code FEATURE_EVENT_ENGINE_V2 == false}.
     */
    public static boolean isActive(String eventKey) {
        if (eventKey == null || eventKey.trim().isEmpty()) {
            return false;
        }
        String key = eventKey.trim().toUpperCase();
        if (!EventManager.FEATURE_EVENT_ENGINE_V2) {
            return legacyFlagLookup(key);
        }
        long nowMs = System.currentTimeMillis();
        EventRuntimeSnapshot snap = snapshot;
        if (snap.defsByKey.containsKey(key) || snap.defsByLegacyKey.containsKey(key)) {
            return snap.isActiveNow(key, nowMs);
        }
        if (EventManager.FEATURE_WEEKLY_MINI_EVENTS) {
            ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
            for (MiniSchedule ms : snap.miniSchedules) {
                if (key.equalsIgnoreCase(ms.eventKey) && ms.isActiveAt(now)) {
                    return true;
                }
            }
        }
        return legacyFlagLookup(key);
    }

    public static String getActiveMainEventKey() {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2) {
            return legacyActiveMainEventKey();
        }
        String key = snapshot.getActiveMainEventKey(System.currentTimeMillis());
        return key != null ? key : legacyActiveMainEventKey();
    }

    public static List<NpcOverride> getNpcOverridesForMap(int mapId) {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2) {
            return Collections.emptyList();
        }
        List<NpcOverride> list = snapshot.npcOverridesByMap.get(mapId);
        return list != null ? list : Collections.emptyList();
    }

    public static List<ShopOffer> getShopOffers(String eventKey, int npcTempId) {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || eventKey == null) {
            return Collections.emptyList();
        }
        List<ShopOffer> all = snapshot.shopOffersByEvent.get(eventKey.trim().toUpperCase());
        if (all == null || all.isEmpty()) {
            return Collections.emptyList();
        }
        List<ShopOffer> out = new ArrayList<>();
        for (ShopOffer o : all) {
            if (o.enabled && o.npcTempId == npcTempId) {
                out.add(o);
            }
        }
        return out;
    }

    public static List<RewardMilestone> getMilestones(String eventKey, String scope) {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || eventKey == null) {
            return Collections.emptyList();
        }
        List<RewardMilestone> all = snapshot.milestonesByEvent.get(eventKey.trim().toUpperCase());
        if (all == null || all.isEmpty()) {
            return Collections.emptyList();
        }
        if (scope == null || scope.trim().isEmpty()) {
            return all;
        }
        List<RewardMilestone> out = new ArrayList<>();
        for (RewardMilestone m : all) {
            if (m.enabled && m.scope.equalsIgnoreCase(scope.trim())) {
                out.add(m);
            }
        }
        return out;
    }

    // =========================================================================
    // MINI-EVENT MULTIPLIERS (DOUBLE PRECISION, CAPPED)
    // =========================================================================

    public static double getTnsmMultiplier() {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || !EventManager.FEATURE_WEEKLY_MINI_EVENTS) {
            return 1.0;
        }
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        double mult = 1.0;
        for (MiniSchedule ms : snapshot.miniSchedules) {
            if (ms.isActiveAt(now) && ms.tnsmMult > mult) {
                mult = ms.tnsmMult;
            }
        }
        return Math.max(1.0, Math.min(MAX_MINI_TNSM_MULT, mult));
    }

    public static double getEventDropBpMultiplier() {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || !EventManager.FEATURE_WEEKLY_MINI_EVENTS) {
            return 1.0;
        }
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        double mult = 1.0;
        for (MiniSchedule ms : snapshot.miniSchedules) {
            if (ms.isActiveAt(now) && ms.dropBpMult > mult) {
                mult = ms.dropBpMult;
            }
        }
        return Math.max(1.0, Math.min(MAX_MINI_DROP_MULT, mult));
    }

    public static double getGoldCapMultiplier() {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || !EventManager.FEATURE_WEEKLY_MINI_EVENTS) {
            return 1.0;
        }
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        double mult = 1.0;
        for (MiniSchedule ms : snapshot.miniSchedules) {
            if (ms.isActiveAt(now) && ms.goldCapMult > mult) {
                mult = ms.goldCapMult;
            }
        }
        return Math.max(1.0, Math.min(MAX_MINI_GOLD_MULT, mult));
    }

    // =========================================================================
    // BASIS-POINT DROP ENGINE (ZERO (int) TRUNCATION BUG)
    // =========================================================================

    /**
     * Quay bảng rơi đồ động theo basis points ({@code 1..10000}).
     * Cấm cứng item {@code 457} (Thỏi vàng) rơi trực tiếp từ {@code MOB}.
     */
    public static List<RolledDrop> rollDrops(String sourceType, int mapId, int bossId,
            long playerPower, double cloverMultiplier) {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || sourceType == null) {
            return Collections.emptyList();
        }
        long nowMs = System.currentTimeMillis();
        EventRuntimeSnapshot snap = snapshot;
        if (snap.dropRules.isEmpty()) {
            return Collections.emptyList();
        }
        double miniDropMult = getEventDropBpMultiplier();
        double safeClover = Math.max(1.0, Math.min(3.0, cloverMultiplier));
        List<RolledDrop> out = null;

        for (DropRule rule : snap.dropRules) {
            if (!rule.matches(sourceType, mapId, bossId, playerPower)) {
                continue;
            }
            if (!snap.isActiveNow(rule.eventKey, nowMs)) {
                continue;
            }
            double eff = rule.rateBp * miniDropMult;
            if (rule.applyCloverBonus && safeClover > 1.0) {
                eff *= safeClover;
            }
            int effBp = (int) Math.round(Math.max(0.0, Math.min(BASIS_POINTS_MAX, eff)));
            if ("MOB".equalsIgnoreCase(rule.sourceType) && effBp > MAX_MOB_RULE_RATE_BP) {
                effBp = MAX_MOB_RULE_RATE_BP;
            }
            if (effBp <= 0) {
                continue;
            }
            if (ThreadLocalRandom.current().nextInt(BASIS_POINTS_MAX) >= effBp) {
                continue;
            }
            DropPoolEntry picked = pickWeightedEntry(rule);
            if (picked == null) {
                continue;
            }
            // Hard guard: tuyệt đối không rơi Thỏi vàng (457) trực tiếp từ MOB
            if ("MOB".equalsIgnoreCase(rule.sourceType) && picked.itemId == ITEM_GOLD_BAR) {
                continue;
            }
            int qty = picked.qtyMin;
            if (picked.qtyMax > picked.qtyMin) {
                qty = picked.qtyMin + ThreadLocalRandom.current().nextInt(picked.qtyMax - picked.qtyMin + 1);
            }
            if (out == null) {
                out = new ArrayList<>(2);
            }
            out.add(new RolledDrop(rule.id, rule.eventKey, picked.itemId, qty, picked.optionsJson));
        }
        return out != null ? out : Collections.emptyList();
    }

    private static DropPoolEntry pickWeightedEntry(DropRule rule) {
        if (rule.pool.isEmpty() || rule.totalWeight <= 0) {
            return null;
        }
        int r = ThreadLocalRandom.current().nextInt(rule.totalWeight);
        int acc = 0;
        for (DropPoolEntry entry : rule.pool) {
            acc += Math.max(0, entry.weight);
            if (r < acc) {
                return entry;
            }
        }
        return rule.pool.get(rule.pool.size() - 1);
    }

    // =========================================================================
    // SERVER-SIDE VALIDATOR (DOC 07 §4.2 RATE-CAP & ANTI-EXPLOIT GUARDS)
    // =========================================================================

    public static ValidationResult validateConfig(EventDefinition def, List<DropRule> rules,
            List<ShopOffer> offers, List<RewardMilestone> milestones, List<MiniSchedule> minis,
            boolean forceReplaceActive, String actor) {
        List<String> blockers = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        String errCode = null;

        if (def == null || def.eventKey == null || def.eventKey.trim().isEmpty()) {
            blockers.add("Thiếu event_key hợp lệ.");
            return new ValidationResult("ERR_INVALID_EVENT_KEY", blockers, warnings);
        }

        // 1. Single-Active-Seasonal-Event guard
        if ("SEASONAL_MAIN".equalsIgnoreCase(def.eventType)
                && ("ACTIVE".equalsIgnoreCase(def.status) || "SCHEDULED".equalsIgnoreCase(def.status))) {
            for (EventDefinition other : snapshot.defsByKey.values()) {
                if (other.eventKey.equalsIgnoreCase(def.eventKey)) {
                    continue;
                }
                if (!"SEASONAL_MAIN".equalsIgnoreCase(other.eventType)) {
                    continue;
                }
                if (!"ACTIVE".equalsIgnoreCase(other.status) && !"SCHEDULED".equalsIgnoreCase(other.status)) {
                    continue;
                }
                if (windowsOverlap(def.startAtMs, def.endAtMs, other.startAtMs, other.endAtMs)) {
                    if (!forceReplaceActive) {
                        blockers.add("Xung đột sự kiện chính đang mở/lên lịch: " + other.eventKey);
                        if (errCode == null) {
                            errCode = "ERR_CONFLICT_MAIN_EVENT";
                        }
                    } else {
                        warnings.add("Sẽ thay thế sự kiện chính đang hoạt động: " + other.eventKey);
                    }
                }
            }
        }

        // 2. Drop rules rate-cap & item 457 hard ban
        Map<Integer, Integer> mapRateSum = new HashMap<>();
        int globalMobRateSum = 0;
        if (rules != null) {
            for (DropRule r : rules) {
                if (r == null || !r.enabled) {
                    continue;
                }
                if (r.rateBp < 1 || r.rateBp > BASIS_POINTS_MAX) {
                    blockers.add("Rule #" + r.id + " rate_bp ngoài khoảng 1..10000.");
                    if (errCode == null) {
                        errCode = "ERR_RATE_CAP_VIOLATION";
                    }
                    continue;
                }
                if ("MOB".equalsIgnoreCase(r.sourceType)) {
                    if (r.rateBp > MAX_MOB_RULE_RATE_BP) {
                        blockers.add("Rule MOB #" + r.id + " vượt trần rate_bp <= " + MAX_MOB_RULE_RATE_BP);
                        if (errCode == null) {
                            errCode = "ERR_RATE_CAP_VIOLATION";
                        }
                    } else if (r.rateBp > WARN_MOB_RULE_RATE_BP) {
                        warnings.add("Rule MOB #" + r.id + " có tỷ lệ cao (" + r.rateBp + " bp).");
                    }
                    if (r.mapIds == null || r.mapIds.isEmpty()) {
                        globalMobRateSum += r.rateBp;
                        if (globalMobRateSum > MAX_MOB_MAP_TOTAL_RATE_BP) {
                            blockers.add("Rule MOB toàn map tổng cộng dồn rate_bp=" + globalMobRateSum
                                    + " vượt trần " + MAX_MOB_MAP_TOTAL_RATE_BP);
                            if (errCode == null) {
                                errCode = "ERR_RATE_CAP_VIOLATION";
                            }
                        }
                    } else {
                        for (Integer mapId : r.mapIds) {
                            int sum = mapRateSum.getOrDefault(mapId, 0) + r.rateBp;
                            mapRateSum.put(mapId, sum);
                            if (sum > MAX_MOB_MAP_TOTAL_RATE_BP) {
                                blockers.add("Map " + mapId + " tổng cộng dồn rate_bp=" + sum
                                        + " vượt trần " + MAX_MOB_MAP_TOTAL_RATE_BP);
                                if (errCode == null) {
                                    errCode = "ERR_RATE_CAP_VIOLATION";
                                }
                            }
                        }
                    }
                } else if ("BOSS".equalsIgnoreCase(r.sourceType)) {
                    if (r.rateBp > MAX_BOSS_RULE_RATE_BP) {
                        blockers.add("Rule BOSS #" + r.id + " vượt trần rate_bp <= " + MAX_BOSS_RULE_RATE_BP);
                        if (errCode == null) {
                            errCode = "ERR_RATE_CAP_VIOLATION";
                        }
                    } else if (r.rateBp > WARN_BOSS_RULE_RATE_BP) {
                        warnings.add("Rule BOSS #" + r.id + " có tỷ lệ cao (" + r.rateBp + " bp).");
                    }
                }
                for (DropPoolEntry entry : r.pool) {
                    if (entry.qtyMin < 1 || entry.qtyMax < entry.qtyMin || entry.qtyMax > MAX_QTY_PER_DROP) {
                        blockers.add("Rule #" + r.id + " item " + entry.itemId + " số lượng không hợp lệ.");
                        if (errCode == null) {
                            errCode = "ERR_INVALID_QTY";
                        }
                    }
                    if (entry.weight < 1 || entry.weight > BASIS_POINTS_MAX) {
                        blockers.add("Rule #" + r.id + " item " + entry.itemId + " weight phải trong 1..10000.");
                        if (errCode == null) {
                            errCode = "ERR_INVALID_WEIGHT";
                        }
                    }
                    if ("MOB".equalsIgnoreCase(r.sourceType) && entry.itemId == ITEM_GOLD_BAR) {
                        blockers.add("Cấm tuyệt đối Thỏi vàng (457) rơi trực tiếp từ MOB (rule #" + r.id + ").");
                        if (errCode == null) {
                            errCode = "ERR_MOB_457_FORBIDDEN";
                        }
                    }
                    if ("BOX".equalsIgnoreCase(r.sourceType) && entry.itemId == ITEM_GOLD_BAR) {
                        if (entry.qtyMax > MAX_BOX_GOLD_BAR_QTY) {
                            blockers.add("Hộp quà chứa tối đa " + MAX_BOX_GOLD_BAR_QTY + " Thỏi vàng (457).");
                            if (errCode == null) {
                                errCode = "ERR_RATE_CAP_VIOLATION";
                            }
                        } else if (entry.qtyMax >= 3) {
                            warnings.add("Hộp quà có Thỏi vàng (457) qty_max=" + entry.qtyMax + ".");
                        }
                    }
                }
            }
        }

        // 3. Shop offer validation (prevent 457 gold arbitrage & empty exchange)
        if (offers != null) {
            for (ShopOffer o : offers) {
                if (o == null || !o.enabled) {
                    continue;
                }
                if ("EXCHANGE".equalsIgnoreCase(o.offerType) && isEmptyJsonArray(o.costItemsJson)) {
                    blockers.add("Offer " + o.offerCode + " kiểu EXCHANGE nhưng cost_items_json trống.");
                    if (errCode == null) {
                        errCode = "ERR_EMPTY_EXCHANGE_COST";
                    }
                }
                if ("SHOP_GOLD".equalsIgnoreCase(o.offerType) && jsonArrayContainsItem(o.rewardItemsJson, ITEM_GOLD_BAR)) {
                    if (o.costGold < MIN_GOLD_BAR_SHOP_PRICE) {
                        blockers.add("Offer SHOP_GOLD " + o.offerCode + " bán 457 giá " + o.costGold
                                + " < " + MIN_GOLD_BAR_SHOP_PRICE + " (chống arbitrage).");
                        if (errCode == null) {
                            errCode = "ERR_GOLD_BAR_PRICE_FLOOR";
                        }
                    }
                }
            }
        }

        // 4. Milestones cap for TOP_RANK Gold Bars
        if (milestones != null) {
            for (RewardMilestone m : milestones) {
                if (m == null || !m.enabled) {
                    continue;
                }
                if ("TOP_RANK".equalsIgnoreCase(m.scope)) {
                    long qty457 = sumItemQtyInJson(m.rewardItemsJson, ITEM_GOLD_BAR);
                    if (qty457 > MAX_TOP_GOLD_BAR_QTY) {
                        blockers.add("Mốc TOP_RANK " + m.milestoneCode + " vượt trần 457 (" + qty457
                                + " > " + MAX_TOP_GOLD_BAR_QTY + ").");
                        if (errCode == null) {
                            errCode = "ERR_RATE_CAP_VIOLATION";
                        }
                    }
                }
            }
        }

        // 5. Mini-event multiplier caps
        if (minis != null) {
            for (MiniSchedule ms : minis) {
                if (ms == null || !ms.enabled) {
                    continue;
                }
                if (ms.tnsmMult > MAX_MINI_TNSM_MULT) {
                    blockers.add("Mini " + ms.scheduleName + " tnsm=" + ms.tnsmMult + " > " + MAX_MINI_TNSM_MULT);
                    if (errCode == null) {
                        errCode = "ERR_MINI_MULT_CAP";
                    }
                } else if (ms.tnsmMult > WARN_MINI_TNSM_MULT) {
                    warnings.add("Mini " + ms.scheduleName + " tnsm=" + ms.tnsmMult + " > " + WARN_MINI_TNSM_MULT);
                }
                if (ms.dropBpMult > MAX_MINI_DROP_MULT) {
                    blockers.add("Mini " + ms.scheduleName + " drop_mult=" + ms.dropBpMult + " > " + MAX_MINI_DROP_MULT);
                    if (errCode == null) {
                        errCode = "ERR_MINI_MULT_CAP";
                    }
                }
                if (ms.goldCapMult > MAX_MINI_GOLD_MULT) {
                    blockers.add("Mini " + ms.scheduleName + " gold_cap_mult=" + ms.goldCapMult + " > " + MAX_MINI_GOLD_MULT);
                    if (errCode == null) {
                        errCode = "ERR_MINI_MULT_CAP";
                    }
                }
            }
        }

        ValidationResult result = new ValidationResult(errCode, blockers, warnings);
        if (!result.ok) {
            String safeActor = (actor == null || actor.trim().isEmpty()) ? "system" : actor.trim();
            recordAuditLog(def.eventKey, "VALIDATE_FAIL", safeActor, def.configVersion,
                    GSON.toJson(blockers), errCode);
            OpsAlertNotifier.notifyAsync("EVENT_VALIDATION_BLOCKED:" + def.eventKey, "HIGH",
                    "EventEngineV2 Validation Blocked",
                    "event=" + def.eventKey + " actor=" + safeActor + " code=" + errCode + " issues=" + blockers.size());
        }
        return result;
    }

    // =========================================================================
    // DB SNAPSHOT LOADER (ALL 8 TABLES, ZERO-LOCK SWAP)
    // =========================================================================

    public static synchronized boolean reloadFromDb() {
        Map<String, EventDefinition> defsByKey = new LinkedHashMap<>();
        Map<String, EventDefinition> defsByLegacy = new HashMap<>();
        Map<Integer, String> eventKeyById = new HashMap<>();
        List<DropRule> dropRules = new ArrayList<>();
        Map<Integer, List<NpcOverride>> npcByMap = new HashMap<>();
        Map<String, List<ShopOffer>> shopByEvent = new HashMap<>();
        Map<String, List<RewardMilestone>> msByEvent = new HashMap<>();
        List<MiniSchedule> minis = new ArrayList<>();

        try (Connection con = DBConnecter.getConnectionServer()) {
            // 1. event_definitions
            final String qDef = "SELECT id, event_key, legacy_flag_key, event_type, title, short_label, "
                    + "subtitle, badge_label, banner_path, forum_post_id, status, priority, "
                    + "start_at, end_at, server_target_points, config_version, ui_meta_json, boss_spawn_json "
                    + "FROM event_definitions ORDER BY priority ASC, id ASC";
            try (PreparedStatement ps = con.prepareStatement(qDef);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String key = safeUpper(rs.getString("event_key"));
                    String legacyKey = safeUpper(rs.getString("legacy_flag_key"));
                    Integer forumPostId = getNullableInt(rs, "forum_post_id");
                    Timestamp startTs = rs.getTimestamp("start_at");
                    Timestamp endTs = rs.getTimestamp("end_at");
                    EventDefinition def = new EventDefinition(
                            id, key, legacyKey,
                            safeStr(rs.getString("event_type"), "SEASONAL_MAIN"),
                            safeStr(rs.getString("title"), key),
                            safeStr(rs.getString("short_label"), ""),
                            safeStr(rs.getString("subtitle"), ""),
                            safeStr(rs.getString("badge_label"), ""),
                            safeStr(rs.getString("banner_path"), "images/banner_default.png"),
                            forumPostId,
                            safeStr(rs.getString("status"), "DRAFT"),
                            rs.getInt("priority"),
                            startTs != null ? startTs.getTime() : 0L,
                            endTs != null ? endTs.getTime() : 0L,
                            rs.getLong("server_target_points"),
                            rs.getInt("config_version"),
                            safeStr(rs.getString("ui_meta_json"), "{}"),
                            safeStr(rs.getString("boss_spawn_json"), "[]")
                    );
                    defsByKey.put(key, def);
                    eventKeyById.put(id, key);
                    if (legacyKey != null && !legacyKey.isEmpty()) {
                        defsByLegacy.put(legacyKey, def);
                    }
                }
            }

            // 2. event_drop_rules
            final String qDrop = "SELECT id, event_id, source_type, source_filter_json, drop_pool_json, "
                    + "rate_bp, apply_clover_bonus, daily_player_cap, priority, enabled, note "
                    + "FROM event_drop_rules WHERE enabled = 1 ORDER BY priority ASC, id ASC";
            try (PreparedStatement ps = con.prepareStatement(qDrop);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int evId = rs.getInt("event_id");
                    String evKey = eventKeyById.get(evId);
                    if (evKey == null) {
                        continue;
                    }
                    JsonObject filter = parseObj(rs.getString("source_filter_json"));
                    Set<Integer> mapIds = parseIntSet(filter, "map_ids");
                    Set<Integer> excludeMaps = parseIntSet(filter, "exclude_maps");
                    Set<Integer> bossIds = parseIntSet(filter, "boss_ids");
                    long minPower = filter.has("min_power") ? asLongSafe(filter.get("min_power"), 0L) : 0L;
                    List<DropPoolEntry> pool = parseDropPool(rs.getString("drop_pool_json"));
                    dropRules.add(new DropRule(
                            rs.getInt("id"), evId, evKey,
                            safeStr(rs.getString("source_type"), "MOB"),
                            mapIds, excludeMaps, bossIds, minPower,
                            pool,
                            rs.getInt("rate_bp"),
                            rs.getInt("apply_clover_bonus") != 0,
                            rs.getInt("daily_player_cap"),
                            rs.getInt("priority"),
                            rs.getInt("enabled") != 0,
                            safeStr(rs.getString("note"), "")
                    ));
                }
            }

            // 3. event_npc_overrides
            final String qNpc = "SELECT id, event_id, npc_temp_id, map_id, pos_x, pos_y, override_mode, "
                    + "menu_title, menu_options_json, enabled FROM event_npc_overrides WHERE enabled = 1";
            try (PreparedStatement ps = con.prepareStatement(qNpc);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int evId = rs.getInt("event_id");
                    String evKey = eventKeyById.get(evId);
                    if (evKey == null) {
                        continue;
                    }
                    int mapId = rs.getInt("map_id");
                    NpcOverride ov = new NpcOverride(
                            rs.getInt("id"), evId, evKey,
                            rs.getInt("npc_temp_id"), mapId,
                            rs.getInt("pos_x"), rs.getInt("pos_y"),
                            safeStr(rs.getString("override_mode"), "SPAWN"),
                            safeStr(rs.getString("menu_title"), ""),
                            safeStr(rs.getString("menu_options_json"), "[]"),
                            rs.getInt("enabled") != 0
                    );
                    npcByMap.computeIfAbsent(mapId, k -> new ArrayList<>()).add(ov);
                }
            }

            // 4. event_shop_offers
            final String qShop = "SELECT id, event_id, offer_code, npc_temp_id, offer_type, cost_gold, cost_gem, "
                    + "cost_ruby, cost_items_json, reward_items_json, min_empty_bag_slots, event_points, "
                    + "limit_per_player, limit_per_day, limit_server_stock, sold_count, enabled "
                    + "FROM event_shop_offers WHERE enabled = 1";
            try (PreparedStatement ps = con.prepareStatement(qShop);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int evId = rs.getInt("event_id");
                    String evKey = eventKeyById.get(evId);
                    if (evKey == null) {
                        continue;
                    }
                    ShopOffer offer = new ShopOffer(
                            rs.getInt("id"), evId, evKey,
                            safeStr(rs.getString("offer_code"), ""),
                            rs.getInt("npc_temp_id"),
                            safeStr(rs.getString("offer_type"), "EXCHANGE"),
                            rs.getLong("cost_gold"),
                            rs.getInt("cost_gem"),
                            rs.getInt("cost_ruby"),
                            safeStr(rs.getString("cost_items_json"), "[]"),
                            safeStr(rs.getString("reward_items_json"), "[]"),
                            rs.getInt("min_empty_bag_slots"),
                            rs.getInt("event_points"),
                            rs.getInt("limit_per_player"),
                            rs.getInt("limit_per_day"),
                            rs.getInt("limit_server_stock"),
                            rs.getInt("sold_count"),
                            rs.getInt("enabled") != 0
                    );
                    shopByEvent.computeIfAbsent(evKey, k -> new ArrayList<>()).add(offer);
                }
            }

            // 5. event_reward_milestones
            final String qMs = "SELECT id, event_id, scope, milestone_code, threshold_value, title, "
                    + "display_pct, giftcode_hint, reward_items_json, reward_gold, reward_gem, reward_ruby, enabled "
                    + "FROM event_reward_milestones WHERE enabled = 1 ORDER BY threshold_value ASC";
            try (PreparedStatement ps = con.prepareStatement(qMs);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int evId = rs.getInt("event_id");
                    String evKey = eventKeyById.get(evId);
                    if (evKey == null) {
                        continue;
                    }
                    Integer displayPct = getNullableInt(rs, "display_pct");
                    RewardMilestone ms = new RewardMilestone(
                            rs.getInt("id"), evId, evKey,
                            safeStr(rs.getString("scope"), "SERVER"),
                            safeStr(rs.getString("milestone_code"), ""),
                            rs.getInt("threshold_value"),
                            safeStr(rs.getString("title"), ""),
                            displayPct,
                            rs.getString("giftcode_hint"),
                            safeStr(rs.getString("reward_items_json"), "[]"),
                            rs.getLong("reward_gold"),
                            rs.getInt("reward_gem"),
                            rs.getInt("reward_ruby"),
                            rs.getInt("enabled") != 0
                    );
                    msByEvent.computeIfAbsent(evKey, k -> new ArrayList<>()).add(ms);
                }
            }

            // 6. event_mini_schedule
            final String qMini = "SELECT id, event_id, schedule_name, day_of_week_mask, start_time, end_time, "
                    + "multiplier_json, auto_post_id, valid_from, valid_to, enabled "
                    + "FROM event_mini_schedule WHERE enabled = 1";
            try (PreparedStatement ps = con.prepareStatement(qMini);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int evId = rs.getInt("event_id");
                    String evKey = eventKeyById.get(evId);
                    if (evKey == null) {
                        continue;
                    }
                    JsonObject multObj = parseObj(rs.getString("multiplier_json"));
                    double tnsm = multObj.has("tnsm") ? asDoubleSafe(multObj.get("tnsm"), 1.0) : 1.0;
                    double dropMult = multObj.has("event_drop_bp_mult") ? asDoubleSafe(multObj.get("event_drop_bp_mult"), 1.0) : 1.0;
                    double goldMult = multObj.has("gold_cap_mult") ? asDoubleSafe(multObj.get("gold_cap_mult"), 1.0) : 1.0;
                    Time st = rs.getTime("start_time");
                    Time et = rs.getTime("end_time");
                    Date vf = rs.getDate("valid_from");
                    Date vt = rs.getDate("valid_to");
                    Integer autoPostId = getNullableInt(rs, "auto_post_id");
                    minis.add(new MiniSchedule(
                            rs.getInt("id"), evId, evKey,
                            safeStr(rs.getString("schedule_name"), evKey),
                            rs.getInt("day_of_week_mask"),
                            st != null ? st.toLocalTime() : null,
                            et != null ? et.toLocalTime() : null,
                            Math.max(1.0, Math.min(MAX_MINI_TNSM_MULT, tnsm)),
                            Math.max(1.0, Math.min(MAX_MINI_DROP_MULT, dropMult)),
                            Math.max(1.0, Math.min(MAX_MINI_GOLD_MULT, goldMult)),
                            autoPostId,
                            vf != null ? vf.toLocalDate() : null,
                            vt != null ? vt.toLocalDate() : null,
                            rs.getInt("enabled") != 0
                    ));
                }
            }

            long now = System.currentTimeMillis();
            snapshot = new EventRuntimeSnapshot(now, defsByKey, defsByLegacy, dropRules,
                    npcByMap, shopByEvent, msByEvent, minis);
            lastReloadAtMs = now;
            Logger.successln("[EventEngineV2] Loaded snapshot: defs=" + defsByKey.size()
                    + " drops=" + dropRules.size() + " minis=" + minis.size());
            return true;
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] reloadFromDb skipped/failed: " + e.getMessage());
            return false;
        }
    }

    // =========================================================================
    // ATOMIC MILESTONE CLAIM (event_milestone_claims -> player_reward_inbox)
    // =========================================================================

    public static boolean claimMilestoneToInbox(RewardMilestone milestone, int playerId, int accountId) {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 || milestone == null || playerId <= 0 || accountId <= 0) {
            return false;
        }
        String refKey = "EV2_MS_" + milestone.eventId + "_" + milestone.id + "_" + playerId;

        // Pre-check existing claim to skip redundant inbox inserts on repeat calls
        final String existsSql = "SELECT 1 FROM event_milestone_claims WHERE inbox_ref_key = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(existsSql)) {
            ps.setString(1, refKey);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return false;
                }
            }
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] claimMilestoneToInbox pre-check failed: " + e.getMessage());
            return false;
        }

        // Validate all reward JSON entries BEFORE enqueuing (skip invalid itemId < 0 or qty <= 0)
        JsonArray items = parseArr(milestone.rewardItemsJson);
        List<int[]> validItemMeta = new ArrayList<>(); // [itemId, qty, originalIndex]
        List<String> validItemOpts = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            JsonElement el = items.get(i);
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject it = el.getAsJsonObject();
            int itemId = it.has("item_id") ? (int) asLongSafe(it.get("item_id"), -1L) : -1;
            int qty = it.has("qty") ? (int) asLongSafe(it.get("qty"), 1L) : 1;
            if (itemId < 0 || qty <= 0) {
                Logger.warningln("[EventEngineV2] Skipping invalid milestone reward item at index "
                        + i + " (item_id=" + itemId + ", qty=" + qty + ") for milestone #" + milestone.id);
                continue;
            }
            String optJson = it.has("options") ? GSON.toJson(it.get("options")) : null;
            if (it.has("bind_opt30") && asLongSafe(it.get("bind_opt30"), 0L) != 0L && (optJson == null || optJson.isEmpty())) {
                optJson = "[[30,1]]";
            }
            validItemMeta.add(new int[]{itemId, qty, i});
            validItemOpts.add(optJson);
        }
        boolean hasCurrency = milestone.rewardGold > 0L || milestone.rewardGem > 0 || milestone.rewardRuby > 0;
        if (validItemMeta.isEmpty() && !hasCurrency) {
            return false;
        }

        // Enqueue ALL required reward rows before committing event_milestone_claims.
        // Note: RewardInboxDAO.enqueueReward uses its own connection with INSERT IGNORE, so we never
        // hold two DB connections open at once; if it returns false on retry because the row already
        // exists in player_reward_inbox, verify presence before treating it as a failure.
        boolean allSucceeded = true;
        for (int k = 0; k < validItemMeta.size(); k++) {
            int[] meta = validItemMeta.get(k);
            String rowRef = truncate(refKey + "_I" + meta[2], 96);
            boolean ok = RewardInboxDAO.enqueueReward(accountId, playerId, "EVENT", rowRef,
                    milestone.title, meta[0], meta[1], validItemOpts.get(k), 0L, 0, 0, 0, null);
            if (!ok && !inboxRefExists(rowRef)) {
                allSucceeded = false;
                break;
            }
        }
        if (allSucceeded && hasCurrency) {
            String curRef = truncate(refKey, 96);
            boolean ok = RewardInboxDAO.enqueueReward(accountId, playerId, "EVENT", curRef,
                    milestone.title, -1, 0, null,
                    milestone.rewardGold, milestone.rewardGem, milestone.rewardRuby, 0, null);
            if (!ok && !inboxRefExists(curRef)) {
                allSucceeded = false;
            }
        }
        if (!allSucceeded) {
            return false;
        }

        final String insertSql = "INSERT INTO event_milestone_claims "
                + "(milestone_id, event_id, player_id, account_id, inbox_ref_key) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnecter.getConnectionServer()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(insertSql)) {
                ps.setInt(1, milestone.id);
                ps.setInt(2, milestone.eventId);
                ps.setInt(3, playerId);
                ps.setInt(4, accountId);
                ps.setString(5, refKey);
                ps.executeUpdate();
                con.commit();
            } catch (Exception e) {
                try {
                    con.rollback();
                } catch (Exception rbEx) {
                    Logger.warningln("[EventEngineV2] claimMilestoneToInbox rollback failed: " + rbEx.getMessage());
                }
                return false;
            } finally {
                try {
                    con.setAutoCommit(true);
                } catch (Exception acEx) {
                    Logger.warningln("[EventEngineV2] claimMilestoneToInbox setAutoCommit(true) failed: " + acEx.getMessage());
                }
            }
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] claimMilestoneToInbox failed: " + e.getMessage());
            return false;
        }
        return true;
    }

    private static boolean inboxRefExists(String refKey) {
        final String sql = "SELECT 1 FROM player_reward_inbox WHERE ref_key = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, refKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] inboxRefExists check failed: " + e.getMessage());
            return false;
        }
    }

    // =========================================================================
    // AUTO-POST SYNC & AUDIT LOGGING
    // =========================================================================

    /**
     * Đồng bộ ẩn/hiện bài viết forum theo sự kiện.
     * Quy ước verified từ {@code events_live.php}: {@code trangthai = 0} (HIỂN THỊ), {@code 1} (ẨN/DRAFT).
     * Chặn cứng không bao giờ đụng {@code posts #123–#140}.
     */
    public static boolean syncAutoPostVisibility(Integer forumPostId, boolean visible, boolean pinned) {
        if (!EventManager.FEATURE_EVENT_AUTO_POSTS || forumPostId == null || forumPostId <= 0) {
            return false;
        }
        if (forumPostId >= PROTECTED_POST_MIN_ID && forumPostId <= PROTECTED_POST_MAX_ID) {
            Logger.warningln("[EventEngineV2] Blocked auto-post touch on protected post #" + forumPostId);
            return false;
        }
        int trangthai = visible ? 0 : 1;
        int ghimbai = (visible && pinned) ? 1 : 0;
        final String sql = "UPDATE posts SET trangthai = ?, ghimbai = ? WHERE id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, trangthai);
            ps.setInt(2, ghimbai);
            ps.setInt(3, forumPostId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] syncAutoPostVisibility failed: " + e.getMessage());
            return false;
        }
    }

    public static void recordAuditLog(String eventKey, String action, String actor,
            int configVersion, String diffJson, String errorCode) {
        if (eventKey == null || eventKey.trim().isEmpty()) {
            return;
        }
        String safeAction = (action != null && VALID_AUDIT_ACTIONS.contains(action.trim().toUpperCase()))
                ? action.trim().toUpperCase() : "DRAFT_SAVE";
        String safeActor = truncate((actor == null || actor.trim().isEmpty()) ? "system" : actor.trim(), 50);
        final String sql = "INSERT INTO event_audit_logs "
                + "(event_key, action, actor, config_version, diff_json, error_code) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, truncate(eventKey.trim().toUpperCase(), 64));
            ps.setString(2, safeAction);
            ps.setString(3, safeActor);
            ps.setInt(4, Math.max(0, configVersion));
            if (diffJson != null && !diffJson.trim().isEmpty()) {
                ps.setString(5, diffJson);
            } else {
                ps.setNull(5, Types.VARCHAR);
            }
            if (errorCode != null && !errorCode.trim().isEmpty()) {
                ps.setString(6, truncate(errorCode.trim(), 64));
            } else {
                ps.setNull(6, Types.VARCHAR);
            }
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] recordAuditLog failed: " + e.getMessage());
        }
    }

    // =========================================================================
    // DAEMON SCHEDULER (30s TICK, ASIA/HO_CHI_MINH)
    // =========================================================================

    public static void startScheduler() {
        synchronized (SCHEDULER_LOCK) {
            if (SCHEDULER_RUNNING.get()) {
                return;
            }
            ScheduledExecutorService exec = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "event-engine-v2-scheduler");
                t.setDaemon(true);
                return t;
            });
            scheduler = exec;
            SCHEDULER_RUNNING.set(true);
            exec.scheduleAtFixedRate(EventEngineV2::tickSchedulerSafely,
                    SCHEDULER_POLL_SEC, SCHEDULER_POLL_SEC, TimeUnit.SECONDS);
            Logger.successln("[EventEngineV2] Scheduler started (interval=" + SCHEDULER_POLL_SEC + "s)");
        }
    }

    public static void stopScheduler() {
        synchronized (SCHEDULER_LOCK) {
            SCHEDULER_RUNNING.set(false);
            ScheduledExecutorService exec = scheduler;
            scheduler = null;
            if (exec != null) {
                exec.shutdownNow();
            }
        }
    }

    public static boolean isSchedulerRunning() {
        return SCHEDULER_RUNNING.get();
    }

    private static void tickSchedulerSafely() {
        try {
            tickScheduler();
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] tickScheduler error: " + e.getMessage());
        }
    }

    public static void tickScheduler() {
        if (!EventManager.FEATURE_EVENT_ENGINE_V2 && !EventManager.FEATURE_WEEKLY_MINI_EVENTS) {
            return;
        }
        long nowMs = System.currentTimeMillis();
        boolean changed = false;
        String activeMain = snapshot.getActiveMainEventKey(nowMs);

        for (EventDefinition def : snapshot.defsByKey.values()) {
            if ("SCHEDULED".equalsIgnoreCase(def.status) && def.startAtMs > 0L && nowMs >= def.startAtMs
                    && (def.endAtMs <= 0L || nowMs <= def.endAtMs)) {
                if ("SEASONAL_MAIN".equalsIgnoreCase(def.eventType) && activeMain != null
                        && !activeMain.equalsIgnoreCase(def.eventKey)) {
                    recordAuditLog(def.eventKey, "VALIDATE_FAIL", "scheduler", def.configVersion,
                            "{\"conflict\":\"" + activeMain + "\"}", "ERR_CONFLICT_MAIN_EVENT");
                    continue;
                }
                if (updateEventStatus(def.id, "SCHEDULED", "ACTIVE")) {
                    recordAuditLog(def.eventKey, "AUTO_START", "scheduler", def.configVersion, null, null);
                    syncAutoPostVisibility(def.forumPostId, true, "SEASONAL_MAIN".equalsIgnoreCase(def.eventType));
                    OpsAlertNotifier.notifyAsync("EVENT_AUTO_START:" + def.eventKey, "INFO",
                            "Event Auto-Started", "event=" + def.eventKey + " v=" + def.configVersion);
                    if ("SEASONAL_MAIN".equalsIgnoreCase(def.eventType)) {
                        activeMain = def.eventKey;
                    }
                    changed = true;
                }
            } else if ("ACTIVE".equalsIgnoreCase(def.status) && def.endAtMs > 0L && nowMs > def.endAtMs) {
                if (updateEventStatus(def.id, "ACTIVE", "ENDED")) {
                    recordAuditLog(def.eventKey, "AUTO_END", "scheduler", def.configVersion, null, null);
                    syncAutoPostVisibility(def.forumPostId, false, false);
                    OpsAlertNotifier.notifyAsync("EVENT_AUTO_END:" + def.eventKey, "INFO",
                            "Event Auto-Ended", "event=" + def.eventKey + " v=" + def.configVersion);
                    changed = true;
                }
            }
        }
        if (changed) {
            reloadFromDb();
        }
    }

    private static boolean updateEventStatus(int eventId, String expectedStatus, String nextStatus) {
        final String sql = "UPDATE event_definitions SET status = ?, updated_by = 'scheduler' WHERE id = ? AND status = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nextStatus);
            ps.setInt(2, eventId);
            ps.setString(3, expectedStatus);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.warningln("[EventEngineV2] updateEventStatus failed: " + e.getMessage());
            return false;
        }
    }

    // =========================================================================
    // SHADOW DIFF & PUBLIC SNAPSHOT JSON (GSON 2.8.2 SAFE)
    // =========================================================================

    public static Map<String, String> shadowDiffWithLegacy() {
        Map<String, String> diffs = new LinkedHashMap<>();
        long nowMs = System.currentTimeMillis();
        EventRuntimeSnapshot snap = snapshot;
        for (EventDefinition def : snap.defsByKey.values()) {
            if (def.legacyFlagKey == null || def.legacyFlagKey.isEmpty()) {
                continue;
            }
            boolean v2Active = def.isActiveAt(nowMs);
            boolean legacyActive = legacyFlagLookup(def.legacyFlagKey);
            if (v2Active != legacyActive) {
                diffs.put(def.eventKey, "v2=" + v2Active + " legacy(" + def.legacyFlagKey + ")=" + legacyActive);
            }
        }
        return diffs;
    }

    public static JsonObject getPublicSnapshotJson() {
        JsonObject out = new JsonObject();
        long nowMs = System.currentTimeMillis();
        ZonedDateTime now = ZonedDateTime.now(SERVER_ZONE);
        out.addProperty("engine_v2_enabled", EventManager.FEATURE_EVENT_ENGINE_V2);
        out.addProperty("weekly_mini_enabled", EventManager.FEATURE_WEEKLY_MINI_EVENTS);
        out.addProperty("auto_posts_enabled", EventManager.FEATURE_EVENT_AUTO_POSTS);
        out.addProperty("loaded_at_ms", lastReloadAtMs);
        String activeMain = getActiveMainEventKey();
        if (activeMain != null) {
            out.addProperty("active_main", activeMain);
        }
        JsonArray activeMinis = new JsonArray();
        if (EventManager.FEATURE_EVENT_ENGINE_V2 && EventManager.FEATURE_WEEKLY_MINI_EVENTS) {
            for (MiniSchedule ms : snapshot.miniSchedules) {
                if (!ms.isActiveAt(now)) {
                    continue;
                }
                JsonObject mo = new JsonObject();
                mo.addProperty("event_key", ms.eventKey);
                mo.addProperty("name", ms.scheduleName);
                mo.addProperty("tnsm_mult", ms.tnsmMult);
                mo.addProperty("drop_bp_mult", ms.dropBpMult);
                mo.addProperty("gold_cap_mult", ms.goldCapMult);
                activeMinis.add(mo);
            }
        }
        out.add("active_minis", activeMinis);
        JsonArray defs = new JsonArray();
        for (EventDefinition def : snapshot.defsByKey.values()) {
            if (!def.isActiveAt(nowMs)) {
                continue;
            }
            JsonObject d = new JsonObject();
            d.addProperty("event_key", def.eventKey);
            d.addProperty("event_type", def.eventType);
            d.addProperty("title", def.title);
            d.addProperty("badge_label", def.badgeLabel);
            d.addProperty("banner_path", def.bannerPath);
            d.addProperty("server_target_points", def.serverTargetPoints);
            d.addProperty("config_version", def.configVersion);
            if (def.forumPostId != null) {
                d.addProperty("forum_post_id", def.forumPostId);
            }
            defs.add(d);
        }
        out.add("active_definitions", defs);
        return out;
    }

    // =========================================================================
    // LEGACY EVENTMANAGER LOOKUP (NO SHADOWING)
    // =========================================================================

    private static boolean legacyFlagLookup(String key) {
        switch (key) {
            case "LUNNAR_NEW_YEAR": return EventManager.LUNNAR_NEW_YEAR;
            case "INTERNATIONAL_WOMANS_DAY": return EventManager.INTERNATIONAL_WOMANS_DAY;
            case "CHRISTMAS": return EventManager.CHRISTMAS;
            case "HALLOWEEN": return EventManager.HALLOWEEN;
            case "HUNG_VUONG": return EventManager.HUNG_VUONG;
            case "TRUNG_THU": return EventManager.TRUNG_THU;
            case "TOP_UP": return EventManager.TOP_UP;
            case "SUMMER_EVENT": return EventManager.SUMMER_EVENT;
            case "VU_LAN_FOOD_EVENT": return EventManager.VU_LAN_FOOD_EVENT;
            case "VALENTINE_EVENT": return EventManager.VALENTINE_EVENT;
            case "KOL_QUEST_EVENT": return EventManager.KOL_QUEST_EVENT;
            case "FREE_GEM_DAILY_EVENT": return EventManager.FREE_GEM_DAILY_EVENT;
            case "BLACK_BALL_WAR": return EventManager.BLACK_BALL_WAR;
            case "MABU_12H_EVENT": return EventManager.MABU_12H_EVENT;
            case "MABU_14H_EVENT": return EventManager.MABU_14H_EVENT;
            case "GOLDEN_FRIEZA_21H": return EventManager.GOLDEN_FRIEZA_21H;
            case "HIRUDEGARN_EVENT": return EventManager.HIRUDEGARN_EVENT;
            case "NGOC_RONG_NAMEC": return EventManager.NGOC_RONG_NAMEC;
            case "SHENRON_EVENT": return EventManager.SHENRON_EVENT;
            case "MARTIAL_ARTS_TOURNAMENT": return EventManager.MARTIAL_ARTS_TOURNAMENT;
            case "MINIGAME_LUCKY": return EventManager.MINIGAME_LUCKY;
            case "MINI_BOSS_EVENT": return EventManager.MINI_BOSS_EVENT;
            case "FEATURE_NEW_FEATURES_ADMIN_ONLY": return EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY;
            case "FEATURE_UPGRADE_PLUS_10": return EventManager.FEATURE_UPGRADE_PLUS_10;
            case "FEATURE_NEW_MAPS_193_200": return EventManager.FEATURE_NEW_MAPS_193_200;
            case "FEATURE_MAP_197_OXY": return EventManager.FEATURE_MAP_197_OXY;
            case "FEATURE_MAPS_195_196": return EventManager.FEATURE_MAPS_195_196;
            case "FEATURE_NEW_MAPS_ADMIN_ONLY": return EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY;
            case "FEATURE_BT4": return EventManager.FEATURE_BT4;
            case "FEATURE_BT5": return EventManager.FEATURE_BT5;
            case "FEATURE_DAI_THIEN_SU": return EventManager.FEATURE_DAI_THIEN_SU;
            case "FEATURE_BATTLE_PASS": return EventManager.FEATURE_BATTLE_PASS;
            case "FEATURE_BOSS_RADAR": return EventManager.FEATURE_BOSS_RADAR;
            case "FEATURE_CMD120_EXT": return EventManager.FEATURE_CMD120_EXT;
            case "FEATURE_DAILY_CHECKIN": return EventManager.FEATURE_DAILY_CHECKIN;
            case "FEATURE_ENDLESS_TOWER": return EventManager.FEATURE_ENDLESS_TOWER;
            case "FEATURE_FLAG_SCHEDULER": return EventManager.FEATURE_FLAG_SCHEDULER;
            case "FEATURE_LUCKY_WHEEL": return EventManager.FEATURE_LUCKY_WHEEL;
            case "FEATURE_OPS_WEBHOOK": return EventManager.FEATURE_OPS_WEBHOOK;
            case "FEATURE_RETENTION_HUB": return EventManager.FEATURE_RETENTION_HUB;
            case "FEATURE_CLAN_WAR": return EventManager.FEATURE_CLAN_WAR;
            case "FEATURE_CODEX": return EventManager.FEATURE_CODEX;
            case "FEATURE_GUILD_BOSS": return EventManager.FEATURE_GUILD_BOSS;
            case "FEATURE_SEASONAL_PVP": return EventManager.FEATURE_SEASONAL_PVP;
            case "FEATURE_WORLD_BOSS_COOP": return EventManager.FEATURE_WORLD_BOSS_COOP;
            case "FEATURE_COMEBACK_BOOST": return EventManager.FEATURE_COMEBACK_BOOST;
            case "FEATURE_TRIVIA_EVENT": return EventManager.FEATURE_TRIVIA_EVENT;
            case "FEATURE_EVENT_ENGINE_V2": return EventManager.FEATURE_EVENT_ENGINE_V2;
            case "FEATURE_WEEKLY_MINI_EVENTS": return EventManager.FEATURE_WEEKLY_MINI_EVENTS;
            case "FEATURE_EVENT_AUTO_POSTS": return EventManager.FEATURE_EVENT_AUTO_POSTS;
            case "FEATURE_BLACK_MARKET": return EventManager.FEATURE_BLACK_MARKET;
            case "FEATURE_ASCENSION": return EventManager.FEATURE_ASCENSION;
            case "FEATURE_PET_2_0": return EventManager.FEATURE_PET_2_0;
            case "FEATURE_NEWBIE_7DAY": return EventManager.FEATURE_NEWBIE_7DAY;
            case "FEATURE_MENTOR_SYSTEM": return EventManager.FEATURE_MENTOR_SYSTEM;
            case "FEATURE_VIP_MILESTONES": return EventManager.FEATURE_VIP_MILESTONES;
            case "FEATURE_GIFTCODE_CAMPAIGN": return EventManager.FEATURE_GIFTCODE_CAMPAIGN;
            case "FEATURE_CRAFTING_2_0": return EventManager.FEATURE_CRAFTING_2_0;
            case "FEATURE_TELEMETRY_BI": return EventManager.FEATURE_TELEMETRY_BI;
            default: return false;
        }
    }

    private static String legacyActiveMainEventKey() {
        if (EventManager.TRUNG_THU) return "TRUNG_THU";
        if (EventManager.CHRISTMAS) return "CHRISTMAS";
        if (EventManager.LUNNAR_NEW_YEAR) return "LUNNAR_NEW_YEAR";
        if (EventManager.HALLOWEEN) return "HALLOWEEN";
        if (EventManager.HUNG_VUONG) return "HUNG_VUONG";
        if (EventManager.INTERNATIONAL_WOMANS_DAY) return "INTERNATIONAL_WOMANS_DAY";
        if (EventManager.SUMMER_EVENT) return "SUMMER_EVENT";
        if (EventManager.VU_LAN_FOOD_EVENT) return "VU_LAN_FOOD_EVENT";
        if (EventManager.VALENTINE_EVENT) return "VALENTINE_EVENT";
        return null;
    }

    // =========================================================================
    // HELPERS (GSON 2.8.2 COMPATIBLE)
    // =========================================================================

    private static int dayMaskBit(DayOfWeek dow) {
        switch (dow) {
            case SUNDAY: return 1;
            case MONDAY: return 2;
            case TUESDAY: return 4;
            case WEDNESDAY: return 8;
            case THURSDAY: return 16;
            case FRIDAY: return 32;
            case SATURDAY: return 64;
            default: return 0;
        }
    }

    private static boolean windowsOverlap(long aStart, long aEnd, long bStart, long bEnd) {
        long effAStart = aStart > 0L ? aStart : Long.MIN_VALUE;
        long effAEnd = aEnd > 0L ? aEnd : Long.MAX_VALUE;
        long effBStart = bStart > 0L ? bStart : Long.MIN_VALUE;
        long effBEnd = bEnd > 0L ? bEnd : Long.MAX_VALUE;
        return effAStart <= effBEnd && effBStart <= effAEnd;
    }

    private static JsonElement parseAny(String raw) {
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

    private static JsonObject parseObj(String raw) {
        JsonElement el = parseAny(raw);
        return (el != null && el.isJsonObject()) ? el.getAsJsonObject() : new JsonObject();
    }

    private static JsonArray parseArr(String raw) {
        JsonElement el = parseAny(raw);
        return (el != null && el.isJsonArray()) ? el.getAsJsonArray() : new JsonArray();
    }

    private static Set<Integer> parseIntSet(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || !obj.get(key).isJsonArray()) {
            return Collections.emptySet();
        }
        JsonArray arr = obj.getAsJsonArray(key);
        if (arr.size() == 0) {
            return Collections.emptySet();
        }
        Set<Integer> out = new HashSet<>();
        for (int i = 0; i < arr.size(); i++) {
            out.add((int) asLongSafe(arr.get(i), Integer.MIN_VALUE));
        }
        out.remove(Integer.MIN_VALUE);
        return Collections.unmodifiableSet(out);
    }

    private static List<DropPoolEntry> parseDropPool(String raw) {
        JsonArray arr = parseArr(raw);
        if (arr.size() == 0) {
            return Collections.emptyList();
        }
        List<DropPoolEntry> out = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject o = el.getAsJsonObject();
            int itemId = o.has("item_id") ? (int) asLongSafe(o.get("item_id"), -1L) : -1;
            if (itemId < 0) {
                continue;
            }
            int qtyMin = Math.max(1, o.has("qty_min") ? (int) asLongSafe(o.get("qty_min"), 1L) : 1);
            int qtyMax = Math.max(qtyMin, o.has("qty_max") ? (int) asLongSafe(o.get("qty_max"), qtyMin) : qtyMin);
            int weight = Math.max(1, o.has("weight") ? (int) asLongSafe(o.get("weight"), 100L) : 100);
            String optJson = (o.has("options") && o.get("options").isJsonArray()) ? GSON.toJson(o.get("options")) : "[]";
            out.add(new DropPoolEntry(itemId, qtyMin, qtyMax, weight, optJson));
        }
        return Collections.unmodifiableList(out);
    }

    private static boolean isEmptyJsonArray(String raw) {
        return parseArr(raw).size() == 0;
    }

    private static boolean jsonArrayContainsItem(String raw, int targetItemId) {
        JsonArray arr = parseArr(raw);
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            if (el != null && el.isJsonObject()) {
                JsonObject o = el.getAsJsonObject();
                if (o.has("item_id") && (int) asLongSafe(o.get("item_id"), -1L) == targetItemId) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long sumItemQtyInJson(String raw, int targetItemId) {
        long sum = 0L;
        JsonArray arr = parseArr(raw);
        for (int i = 0; i < arr.size(); i++) {
            JsonElement el = arr.get(i);
            if (el != null && el.isJsonObject()) {
                JsonObject o = el.getAsJsonObject();
                if (o.has("item_id") && (int) asLongSafe(o.get("item_id"), -1L) == targetItemId) {
                    long q = o.has("qty") ? asLongSafe(o.get("qty"), 1L)
                            : (o.has("qty_max") ? asLongSafe(o.get("qty_max"), 1L) : 1L);
                    if (q > 0L) {
                        sum = (sum > Long.MAX_VALUE - q) ? Long.MAX_VALUE : sum + q;
                    }
                }
            }
        }
        return sum;
    }

    private static long asLongSafe(JsonElement el, long def) {
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            if (el.isJsonPrimitive()) {
                return el.getAsLong();
            }
        } catch (Exception ignored) {
        }
        return def;
    }

    private static double asDoubleSafe(JsonElement el, double def) {
        if (el == null || el.isJsonNull()) {
            return def;
        }
        try {
            if (el.isJsonPrimitive()) {
                return el.getAsDouble();
            }
        } catch (Exception ignored) {
        }
        return def;
    }

    private static Integer getNullableInt(ResultSet rs, String col) throws Exception {
        int val = rs.getInt(col);
        return rs.wasNull() ? null : Integer.valueOf(val);
    }

    private static String safeStr(String s, String def) {
        return s == null ? def : s;
    }

    private static String safeUpper(String s) {
        return s == null ? "" : s.trim().toUpperCase();
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
