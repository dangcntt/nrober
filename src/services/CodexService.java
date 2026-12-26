package services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import player.NPoint;
import player.Player;
import player_badges.BadgesData;
import radar.Card;
import server.DBConnecter;
import utils.Logger;

/**
 * Sổ Sưu Tập (Collection Codex) — Horizontal progression với đường cong suy giảm Michaelis-Menten.
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_CODEX} (mặc định {@code false}).
 *
 * <p>Khớp chính xác schema {@code docs/research/sql_drafts/draft_sprint7_clanwar_codex.sql}:
 * <ul>
 *   <li>{@code codex_entry_template(id, entry_code, category, target_ref_id, title, description,
 *       target_count, points, bonus_opt_json, rarity, enabled)}</li>
 *   <li>{@code player_codex_progress(player_id, entry_id, progress, unlocked_at, reward_claimed_at, updated_at)}</li>
 * </ul>
 *
 * <p>ID cấp phát (disjoint, Spec 05):
 * <ul>
 *   <li>Items: {@code 1964} (Mảnh BH SKH), {@code 1965} (Mảnh BH BT4), {@code 1977} (Xu Codex), {@code 1979} (Vé Đổi Nội Tại)</li>
 *   <li>Icons: {@code 15652-15659, 14449-14456} (đã xác minh đủ x1+x4, không đụng S6/S8)</li>
 *   <li>Badge: {@code 30} (Nhà Sưu Tầm Vũ Trụ, idEffect=246; dải 30-34 dành riêng Spec 05)</li>
 * </ul>
 */
public class CodexService {

    private static CodexService instance;

    public static CodexService gI() {
        if (instance == null) {
            instance = new CodexService();
        }
        return instance;
    }

    // Categories khớp ENUM codex_entry_template.category
    public static final String CAT_MOB = "MOB";
    public static final String CAT_BOSS = "BOSS";
    public static final String CAT_COSTUME = "COSTUME";
    public static final String CAT_RADAR = "RADAR";
    public static final String CAT_MAP = "MAP";
    public static final String CAT_ACHIEVEMENT = "ACHIEVEMENT";

    // Items Spec 05 (icons 15652-15659, 14449-14456)
    public static final short ITEM_DA_PLUS_10 = 1960;
    public static final short ITEM_SHARD_BH_SKH = 1964;      // icon 15652
    public static final short ITEM_SHARD_BH_BT4 = 1965;      // icon 15653
    public static final short ITEM_CODEX_COIN = 1977;        // icon 14454
    public static final short ITEM_FREE_INTRINSIC = 1979;    // icon 14456

    // Badge Spec 05 (30-34)
    public static final int BADGE_CODEX_COLLECTOR = 30;      // idEffect=246

    // Aura mốc sưu tập (đủ x1+x4)
    public static final int AURA_100_PTS = 201;
    public static final int AURA_250_PTS = 204;
    public static final int AURA_400_PTS = 210;

    // Trần Michaelis-Menten (Spec 05 §1.3) — đảm bảo int-safe & PvP = 50%
    public static final int CAP_HP_MP_PVE = 150_000;
    public static final int CAP_HP_MP_PVP = 75_000;
    public static final int K_HP_MP = 120;

    public static final int CAP_DAME_PVE = 6_000;
    public static final int CAP_DAME_PVP = 3_000;
    public static final int K_DAME = 120;

    public static final int CAP_PCT_CORE_PVE = 12;
    public static final int CAP_PCT_CORE_PVP = 6;
    public static final int K_PCT_CORE = 150;

    public static final int CAP_SDCM_PVE = 10;
    public static final int CAP_SDCM_PVP = 5;
    public static final int K_SDCM = 180;

    public static final int CAP_CRIT_PVE = 5;
    public static final int CAP_CRIT_PVP = 2;
    public static final int K_CRIT = 200;

    public static final int CAP_DODGE_PVE = 5;
    public static final int CAP_DODGE_PVP = 2;
    public static final int K_DODGE = 200;

    private static final long TEMPLATE_CACHE_TTL_MS = 60_000L;

    // Chỉ số index trong mảng cache bonus của từng player
    private static final int IDX_POINTS = 0;
    private static final int IDX_UNLOCKED_COUNT = 1;
    private static final int IDX_EXTRA_HP = 2;
    private static final int IDX_EXTRA_MP = 3;
    private static final int IDX_EXTRA_DAME = 4;
    private static final int IDX_EXTRA_PCT_HP = 5;
    private static final int IDX_EXTRA_PCT_MP = 6;
    private static final int IDX_EXTRA_PCT_DAME = 7;
    private static final int IDX_EXTRA_SDCM = 8;
    private static final int IDX_EXTRA_CRIT = 9;
    private static final int IDX_EXTRA_DODGE = 10;
    private static final int CACHE_LEN = 11;

    private static final MilestoneDef[] MILESTONES = {
        new MilestoneDef(50, 100, ITEM_CODEX_COIN, 20, ITEM_FREE_INTRINSIC, 2, -1, -1),
        new MilestoneDef(100, 200, ITEM_SHARD_BH_SKH, 5, -1, 0, AURA_100_PTS, -1),
        new MilestoneDef(150, 0, ITEM_CODEX_COIN, 50, -1, 0, -1, BADGE_CODEX_COLLECTOR),
        new MilestoneDef(250, 500, ITEM_SHARD_BH_BT4, 3, -1, 0, AURA_250_PTS, -1),
        new MilestoneDef(400, 1000, ITEM_DA_PLUS_10, 1, -1, 0, AURA_400_PTS, -1)
    };

    private static final ExecutorService DB_WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "codex-db-writer");
        t.setDaemon(true);
        return t;
    });

    private volatile Map<Integer, CodexTemplate> templatesById = Collections.emptyMap();
    private volatile Map<String, List<CodexTemplate>> templatesByKey = Collections.emptyMap();
    private volatile long templatesLoadedAtMs = 0L;
    private final Object templateLoadLock = new Object();

    private final ConcurrentHashMap<Long, int[]> playerStatCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Object> playerLocks = new ConcurrentHashMap<>();
    private final Set<Long> dirtyPointPlayers = ConcurrentHashMap.newKeySet();

    private CodexService() {
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_CODEX;
    }

    private Object lockForPlayer(long playerId) {
        return playerLocks.computeIfAbsent(playerId, k -> new Object());
    }

    // =========================================================================
    // DTOs
    // =========================================================================
    public static final class CodexTemplate {
        public final int id;
        public final String entryCode;
        public final String category;
        public final int targetRefId;
        public final String title;
        public final String description;
        public final int targetCount;
        public final int points;
        public final String bonusOptJson;
        public final String rarity;

        public CodexTemplate(int id, String entryCode, String category, int targetRefId,
                String title, String description, int targetCount, int points,
                String bonusOptJson, String rarity) {
            this.id = id;
            this.entryCode = entryCode;
            this.category = category;
            this.targetRefId = targetRefId;
            this.title = title;
            this.description = description;
            this.targetCount = Math.max(1, targetCount);
            this.points = Math.max(0, points);
            this.bonusOptJson = bonusOptJson;
            this.rarity = rarity != null ? rarity : "COMMON";
        }
    }

    public static final class MilestoneDef {
        public final int requiredPoints;
        public final int gem;
        public final int item1Id;
        public final int item1Qty;
        public final int item2Id;
        public final int item2Qty;
        public final int auraId;
        public final int badgeId;

        MilestoneDef(int requiredPoints, int gem, int item1Id, int item1Qty,
                int item2Id, int item2Qty, int auraId, int badgeId) {
            this.requiredPoints = requiredPoints;
            this.gem = gem;
            this.item1Id = item1Id;
            this.item1Qty = item1Qty;
            this.item2Id = item2Id;
            this.item2Qty = item2Qty;
            this.auraId = auraId;
            this.badgeId = badgeId;
        }
    }

    // =========================================================================
    // Toán học Michaelis-Menten (int-safe, 0 DB query)
    // =========================================================================
    public static int computeDiminishingBonus(int points, int hardCap, int halfPoint) {
        if (points <= 0 || hardCap <= 0 || halfPoint <= 0) {
            return 0;
        }
        double val = (double) hardCap * (double) points / ((double) points + (double) halfPoint);
        int floored = (int) Math.floor(val);
        return Math.max(0, Math.min(hardCap, floored));
    }

    /**
     * Áp chỉ số bị động Codex vào {@link NPoint}.
     * Tuyệt đối 0 truy vấn DB — chỉ đọc mảng int[] đã cache sẵn trong RAM.
     */
    public void applyPassiveBonus(Player player, NPoint nPoint, boolean isPvp) {
        if (!isEnabled() || player == null || nPoint == null || !player.isPl()) {
            return;
        }
        int[] cached = playerStatCache.get(player.id);
        if (cached == null || cached[IDX_POINTS] <= 0) {
            return;
        }
        int pts = cached[IDX_POINTS];

        int hpMpBase = computeDiminishingBonus(pts, isPvp ? CAP_HP_MP_PVP : CAP_HP_MP_PVE, K_HP_MP);
        int dameBase = computeDiminishingBonus(pts, isPvp ? CAP_DAME_PVP : CAP_DAME_PVE, K_DAME);
        int pctCore = computeDiminishingBonus(pts, isPvp ? CAP_PCT_CORE_PVP : CAP_PCT_CORE_PVE, K_PCT_CORE);
        int sdcm = computeDiminishingBonus(pts, isPvp ? CAP_SDCM_PVP : CAP_SDCM_PVE, K_SDCM);
        int crit = computeDiminishingBonus(pts, isPvp ? CAP_CRIT_PVP : CAP_CRIT_PVE, K_CRIT);
        int dodge = computeDiminishingBonus(pts, isPvp ? CAP_DODGE_PVP : CAP_DODGE_PVE, K_DODGE);

        // Cộng thêm bonus_opt_json từ entry template (trong PvP giảm 50%)
        int div = isPvp ? 2 : 1;
        int extraHp = cached[IDX_EXTRA_HP] / div;
        int extraMp = cached[IDX_EXTRA_MP] / div;
        int extraDame = cached[IDX_EXTRA_DAME] / div;
        int extraPctHp = cached[IDX_EXTRA_PCT_HP] / div;
        int extraPctMp = cached[IDX_EXTRA_PCT_MP] / div;
        int extraPctDame = cached[IDX_EXTRA_PCT_DAME] / div;
        int extraSdcm = cached[IDX_EXTRA_SDCM] / div;
        int extraCrit = cached[IDX_EXTRA_CRIT] / div;
        int extraDodge = cached[IDX_EXTRA_DODGE] / div;

        nPoint.hpAdd = safeAddInt(nPoint.hpAdd, hpMpBase + extraHp);
        nPoint.mpAdd = safeAddInt(nPoint.mpAdd, hpMpBase + extraMp);
        nPoint.dameAdd = safeAddInt(nPoint.dameAdd, dameBase + extraDame);

        int totalPctHp = clamp(pctCore + extraPctHp, 0, isPvp ? CAP_PCT_CORE_PVP + 5 : CAP_PCT_CORE_PVE + 10);
        int totalPctMp = clamp(pctCore + extraPctMp, 0, isPvp ? CAP_PCT_CORE_PVP + 5 : CAP_PCT_CORE_PVE + 10);
        int totalPctDame = clamp(pctCore + extraPctDame, 0, isPvp ? CAP_PCT_CORE_PVP + 5 : CAP_PCT_CORE_PVE + 10);

        if (totalPctHp > 0 && nPoint.tlHp != null) {
            nPoint.tlHp.add(totalPctHp);
        }
        if (totalPctMp > 0 && nPoint.tlMp != null) {
            nPoint.tlMp.add(totalPctMp);
        }
        if (totalPctDame > 0 && nPoint.tlDame != null) {
            nPoint.tlDame.add(totalPctDame);
        }
        int totalSdcm = clamp(sdcm + extraSdcm, 0, isPvp ? CAP_SDCM_PVP + 3 : CAP_SDCM_PVE + 5);
        if (totalSdcm > 0) {
            if (nPoint.tlDameCrit != null) {
                nPoint.tlDameCrit.add(totalSdcm);
            }
            nPoint.tlSDCM = safeAddInt(nPoint.tlSDCM, totalSdcm);
        }
        int totalCrit = clamp(crit + extraCrit, 0, isPvp ? CAP_CRIT_PVP + 2 : CAP_CRIT_PVE + 3);
        if (totalCrit > 0) {
            nPoint.critAdd = safeAddInt(nPoint.critAdd, totalCrit);
        }
        int totalDodge = clamp(dodge + extraDodge, 0, isPvp ? CAP_DODGE_PVP + 2 : CAP_DODGE_PVE + 3);
        if (totalDodge > 0) {
            long merged = (long) nPoint.tlNeDon + totalDodge;
            nPoint.tlNeDon = (short) Math.min(Short.MAX_VALUE, merged);
        }
    }

    // =========================================================================
    // Nạp template & cache người chơi
    // =========================================================================
    public void reloadTemplates() {
        synchronized (templateLoadLock) {
            Map<Integer, CodexTemplate> byId = new ConcurrentHashMap<>();
            Map<String, List<CodexTemplate>> byKey = new ConcurrentHashMap<>();
            final String sql = "SELECT id, entry_code, category, target_ref_id, title, description, "
                    + "target_count, points, bonus_opt_json, rarity "
                    + "FROM codex_entry_template WHERE enabled = 1";
            try (Connection con = DBConnecter.getConnectionServer();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CodexTemplate tpl = new CodexTemplate(
                            rs.getInt("id"),
                            rs.getString("entry_code"),
                            rs.getString("category"),
                            rs.getInt("target_ref_id"),
                            rs.getString("title"),
                            rs.getString("description"),
                            rs.getInt("target_count"),
                            rs.getInt("points"),
                            rs.getString("bonus_opt_json"),
                            rs.getString("rarity")
                    );
                    byId.put(tpl.id, tpl);
                    String key = makeLookupKey(tpl.category, tpl.targetRefId);
                    byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(tpl);
                }
            } catch (Exception e) {
                Logger.error("CodexService.reloadTemplates error: " + e.getMessage() + "\n");
            }
            templatesById = byId;
            templatesByKey = byKey;
            templatesLoadedAtMs = System.currentTimeMillis();
        }
    }

    private void ensureTemplatesLoaded() {
        if (System.currentTimeMillis() - templatesLoadedAtMs > TEMPLATE_CACHE_TTL_MS || templatesById.isEmpty()) {
            reloadTemplates();
        }
    }

    public void loadPlayerCache(Player player) {
        if (!isEnabled() || player == null || !player.isPl() || !isValidIntPlayerId(player.id)) {
            return;
        }
        ensureTemplatesLoaded();
        int pid = (int) player.id;
        int[] stats = new int[CACHE_LEN];
        final String sql = "SELECT p.entry_id FROM player_codex_progress p "
                + "WHERE p.player_id = ? AND p.unlocked_at IS NOT NULL";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, pid);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int entryId = rs.getInt("entry_id");
                    CodexTemplate tpl = templatesById.get(entryId);
                    if (tpl == null) {
                        continue;
                    }
                    stats[IDX_POINTS] = safeAddInt(stats[IDX_POINTS], tpl.points);
                    stats[IDX_UNLOCKED_COUNT]++;
                    accumulateTemplateBonus(stats, tpl.bonusOptJson);
                }
            }
        } catch (Exception e) {
            Logger.error("CodexService.loadPlayerCache error: " + e.getMessage() + "\n");
        }
        playerStatCache.put(player.id, stats);
    }

    public void evictPlayerCache(long playerId) {
        playerStatCache.remove(playerId);
        playerLocks.remove(playerId);
        dirtyPointPlayers.remove(playerId);
    }

    public void flushPendingPointRefresh(Player player) {
        if (player == null || !player.isPl() || !dirtyPointPlayers.remove(player.id)) {
            return;
        }
        if (player.session != null && player.nPoint != null) {
            player.nPoint.calPoint();
            Service.gI().point(player);
        }
    }

    public int getTotalPoints(Player player) {
        if (!isEnabled() || player == null) {
            return 0;
        }
        int[] cached = playerStatCache.get(player.id);
        if (cached == null) {
            loadPlayerCache(player);
            cached = playerStatCache.get(player.id);
        }
        return cached != null ? cached[IDX_POINTS] : 0;
    }

    // =========================================================================
    // Hook ghi nhận tiến độ bất đồng bộ
    // =========================================================================
    public void onMobKill(Player player, int mobTemplateId) {
        incrementProgress(player, CAT_MOB, mobTemplateId, 1);
    }

    public void onBossKill(Player player, int bossId) {
        incrementProgress(player, CAT_BOSS, bossId, 1);
    }

    public void onCostumeAcquired(Player player, int itemTemplateId) {
        incrementProgress(player, CAT_COSTUME, itemTemplateId, 1);
    }

    public void onRadarCardUpdated(Player player, short cardId, int level) {
        if (level < 0) {
            return;
        }
        incrementProgress(player, CAT_RADAR, cardId, 1);
    }

    public void onMapVisited(Player player, int mapId) {
        incrementProgress(player, CAT_MAP, mapId, 1);
    }

    public void onAchievement(Player player, int achievementRefId) {
        incrementProgress(player, CAT_ACHIEVEMENT, achievementRefId, 1);
    }

    public void incrementProgress(Player player, String category, int targetRefId, int delta) {
        if (!isEnabled() || player == null || !player.isPl() || delta <= 0 || !isValidIntPlayerId(player.id)) {
            return;
        }
        ensureTemplatesLoaded();
        // Áp dụng refresh chỉ số đang chờ trên caller thread (tránh gọi calPoint/point trên DB_WRITER)
        flushPendingPointRefresh(player);
        List<CodexTemplate> matched = templatesByKey.get(makeLookupKey(category, targetRefId));
        if (matched == null || matched.isEmpty()) {
            return;
        }
        final int pid = (int) player.id;
        final List<CodexTemplate> snapshot = new ArrayList<>(matched);
        DB_WRITER.submit(() -> {
            boolean anyUnlocked = false;
            for (CodexTemplate tpl : snapshot) {
                if (upsertProgress(pid, tpl, delta)) {
                    anyUnlocked = true;
                    Service.gI().sendThongBao(player, "Sổ Sưu Tập: Đã mở khóa [" + tpl.title + "] (+" + tpl.points + " điểm)!");
                }
            }
            if (anyUnlocked && server.Client.gI().getPlayer(pid) == player) {
                loadPlayerCache(player);
                dirtyPointPlayers.add(pid > 0 ? (long) pid : player.id);
            }
        });
    }

    private boolean upsertProgress(int playerId, CodexTemplate tpl, int delta) {
        final String sqlUpsert = "INSERT INTO player_codex_progress (player_id, entry_id, progress, unlocked_at) "
                + "VALUES (?, ?, ?, IF(? >= ?, NOW(), NULL)) "
                + "ON DUPLICATE KEY UPDATE "
                + "unlocked_at = IF(unlocked_at IS NULL AND (progress + ?) >= ?, NOW(), unlocked_at), "
                + "progress = LEAST(?, progress + ?)";
        final String sqlCheck = "SELECT progress, unlocked_at FROM player_codex_progress WHERE player_id = ? AND entry_id = ?";
        try (Connection con = DBConnecter.getConnectionServer()) {
            boolean wasUnlocked = false;
            try (PreparedStatement ps = con.prepareStatement(sqlCheck)) {
                ps.setInt(1, playerId);
                ps.setInt(2, tpl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        wasUnlocked = rs.getTimestamp("unlocked_at") != null;
                    }
                }
            }
            if (wasUnlocked) {
                return false;
            }
            int cappedDelta = Math.max(1, Math.min(tpl.targetCount, delta));
            try (PreparedStatement ps = con.prepareStatement(sqlUpsert)) {
                ps.setInt(1, playerId);
                ps.setInt(2, tpl.id);
                ps.setInt(3, cappedDelta);
                ps.setInt(4, cappedDelta);
                ps.setInt(5, tpl.targetCount);
                ps.setInt(6, cappedDelta);
                ps.setInt(7, tpl.targetCount);
                ps.setInt(8, tpl.targetCount);
                ps.setInt(9, cappedDelta);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = con.prepareStatement(sqlCheck)) {
                ps.setInt(1, playerId);
                ps.setInt(2, tpl.id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getTimestamp("unlocked_at") != null;
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("CodexService.upsertProgress error: " + e.getMessage() + "\n");
        }
        return false;
    }

    /**
     * Quét ngược tài sản đang sở hữu (Thẻ Radar, Cải trang type=5) để đồng bộ Sổ Sưu Tập.
     */
    public void syncOwnedAssets(Player player) {
        if (!isEnabled() || player == null || !player.isPl() || !isValidIntPlayerId(player.id)) {
            return;
        }
        if (player.Cards != null) {
            for (Card card : player.Cards) {
                if (card != null && card.Id >= 0 && card.Level >= 0 && card.Amount > 0) {
                    onRadarCardUpdated(player, card.Id, card.Level);
                }
            }
        }
        Set<Integer> seenCostumes = new HashSet<>();
        if (player.inventory != null) {
            collectCostumeIds(player.inventory.itemsBag, seenCostumes);
            collectCostumeIds(player.inventory.itemsBody, seenCostumes);
            collectCostumeIds(player.inventory.itemsBox, seenCostumes);
        }
        for (Integer itemId : seenCostumes) {
            onCostumeAcquired(player, itemId);
        }
    }

    private void collectCostumeIds(List<Item> items, Set<Integer> out) {
        if (items == null) {
            return;
        }
        for (Item item : items) {
            if (item != null && item.isNotNullItem() && item.template != null && item.template.type == 5) {
                out.add((int) item.template.id);
            }
        }
    }

    // =========================================================================
    // Nhận thưởng mục & Mốc sưu tập (qua RewardInboxDAO — chống full túi/dupe)
    // =========================================================================
    public boolean claimEntryReward(Player player, int entryId) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null || !isValidIntPlayerId(player.id)) {
            return false;
        }
        ensureTemplatesLoaded();
        CodexTemplate tpl = templatesById.get(entryId);
        if (tpl == null) {
            Service.gI().sendThongBao(player, "Mục Sổ Sưu Tập không tồn tại hoặc đã tắt.");
            return false;
        }
        final int pid = (int) player.id;
        synchronized (lockForPlayer(player.id)) {
            final String sqlClaim = "UPDATE player_codex_progress SET reward_claimed_at = NOW() "
                    + "WHERE player_id = ? AND entry_id = ? AND unlocked_at IS NOT NULL AND reward_claimed_at IS NULL";
            try (Connection con = DBConnecter.getConnectionServer();
                 PreparedStatement ps = con.prepareStatement(sqlClaim)) {
                ps.setInt(1, pid);
                ps.setInt(2, entryId);
                if (ps.executeUpdate() != 1) {
                    Service.gI().sendThongBao(player, "Mục này chưa mở khóa hoặc đã nhận thưởng.");
                    return false;
                }
            } catch (Exception e) {
                Logger.error("CodexService.claimEntryReward error: " + e.getMessage() + "\n");
                return false;
            }

            int coinQty = Math.max(1, tpl.points / 5);
            String refKey = "CODEX_ENT_" + pid + "_" + entryId;
            boolean ok = RewardInboxDAO.enqueueReward(
                    player.session.userId, pid, "EVENT", refKey,
                    "Codex: " + tpl.title,
                    ITEM_CODEX_COIN, coinQty, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
            if (ok) {
                Service.gI().sendThongBao(player, "Đã gửi " + coinQty + " Xu Sưu Tập Codex vào Hộp Thư!");
            } else {
                final String sqlRevert = "UPDATE player_codex_progress SET reward_claimed_at = NULL "
                        + "WHERE player_id = ? AND entry_id = ?";
                try (Connection con = DBConnecter.getConnectionServer();
                     PreparedStatement ps = con.prepareStatement(sqlRevert)) {
                    ps.setInt(1, pid);
                    ps.setInt(2, entryId);
                    ps.executeUpdate();
                } catch (Exception e) {
                    Logger.error("CodexService.claimEntryReward revert error player=" + pid
                            + " entry=" + entryId + ": " + e.getMessage() + "\n");
                }
                Service.gI().sendThongBao(player, "Lỗi gửi quà vào Hộp Thư, vui lòng thử lại!");
            }
            return ok;
        }
    }

    public boolean claimMilestone(Player player, int milestonePts) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null || !isValidIntPlayerId(player.id)) {
            return false;
        }
        MilestoneDef def = null;
        for (MilestoneDef m : MILESTONES) {
            if (m.requiredPoints == milestonePts) {
                def = m;
                break;
            }
        }
        if (def == null) {
            Service.gI().sendThongBao(player, "Mốc sưu tập không hợp lệ.");
            return false;
        }
        int totalPts = getTotalPoints(player);
        if (totalPts < def.requiredPoints) {
            Service.gI().sendThongBao(player, "Cần " + def.requiredPoints + " điểm Sổ Sưu Tập (hiện có: " + totalPts + ").");
            return false;
        }

        final int pid = (int) player.id;
        final int accountId = player.session.userId;
        synchronized (lockForPlayer(player.id)) {
            String baseRef = "CODEX_MS_" + pid + "_" + def.requiredPoints;
            boolean okItem1 = RewardInboxDAO.enqueueReward(
                    accountId, pid, "EVENT", baseRef + "_1",
                    "Mốc Codex " + def.requiredPoints + " điểm",
                    def.item1Id, def.item1Qty, "[[30,1]]",
                    0L, def.gem, 0, 0, null
            );
            boolean hasItem2 = def.item2Id >= 0 && def.item2Qty > 0;
            boolean okItem2 = false;
            if (hasItem2) {
                okItem2 = RewardInboxDAO.enqueueReward(
                        accountId, pid, "EVENT", baseRef + "_2",
                        "Mốc Codex " + def.requiredPoints + " điểm (Bonus)",
                        def.item2Id, def.item2Qty, "[[30,1]]",
                        0L, 0, 0, 0, null
                );
            }
            boolean anySent = okItem1 || (hasItem2 && okItem2);
            if (!anySent) {
                Service.gI().sendThongBao(player, "Bạn đã nhận mốc " + def.requiredPoints + " điểm này rồi.");
                return false;
            }
            if (hasItem2 && (okItem1 != okItem2)) {
                Logger.error("CodexService.claimMilestone CRITICAL: partial enqueue ref=" + baseRef
                        + " item1=" + okItem1 + " item2=" + okItem2 + "\n");
            }
            if (def.auraId > 0) {
                RadarService.gI().sendAura(player, def.auraId, 0);
            }
            if (def.badgeId > 0 && !hasBadge(player, def.badgeId) && player.dataBadges != null) {
                new BadgesData(player, def.badgeId, 30);
                Service.gI().sendThongBao(player, "Chúc mừng nhận Danh Hiệu Nhà Sưu Tầm Vũ Trụ (#" + def.badgeId + ")!");
            }
            Service.gI().sendThongBao(player, "Đã gửi quà mốc Codex " + def.requiredPoints + " điểm vào Hộp Thư!");
            return true;
        }
    }

    /**
     * Tái chế thẻ Radar trùng khi đã đạt Level 3 và Amount >= MaxAmount.
     */
    public boolean recycleExcessRadarCard(Player player, short cardId, int level, int amount, int maxAmount) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null
                || !isValidIntPlayerId(player.id) || player.Cards == null) {
            return false;
        }
        synchronized (lockForPlayer(player.id)) {
            final Card owned;
            final int oldAmount;
            final int coinQty;
            final int newAmount;
            synchronized (player.Cards) {
                Card found = null;
                for (Card c : player.Cards) {
                    if (c != null && c.Id == cardId) {
                        found = c;
                        break;
                    }
                }
                if (found == null || found.Level < 3 || found.MaxAmount <= 0
                        || found.Amount <= 1 || found.Amount <= found.MaxAmount) {
                    return false;
                }
                owned = found;
                oldAmount = owned.Amount;
                int excess = oldAmount - owned.MaxAmount;
                coinQty = clamp(excess, 1, 3);
                newAmount = Math.max(1, Math.max(owned.MaxAmount, oldAmount - coinQty));
                if (newAmount >= oldAmount) {
                    return false;
                }
                // Giảm số lượng thẻ nguyên tử trước khi gửi thư để chặn dupe / infinite-mint
                owned.Amount = (byte) Math.min(Byte.MAX_VALUE, newAmount);
            }
            String refKey = "CODEX_RC_" + player.id + "_" + cardId + "_" + oldAmount + "_" + newAmount + "_" + System.nanoTime();
            boolean ok = RewardInboxDAO.enqueueReward(
                    player.session.userId, (int) player.id, "EVENT", refKey,
                    "Tái chế thẻ Radar #" + cardId,
                    ITEM_CODEX_COIN, coinQty, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
            if (!ok) {
                synchronized (player.Cards) {
                    owned.Amount = (byte) Math.min(Byte.MAX_VALUE, oldAmount);
                }
                return false;
            }
            Service.gI().sendThongBao(player, "Thẻ Radar #" + cardId + " dư -> quy đổi " + coinQty + " Xu Codex!");
            return true;
        }
    }

    public String formatSummary(Player player) {
        if (!isEnabled()) {
            return "Tính năng Sổ Sưu Tập Codex hiện đang tạm tắt.";
        }
        if (player == null) {
            return "Không xác định được nhân vật.";
        }
        int[] stats = playerStatCache.get(player.id);
        if (stats == null) {
            loadPlayerCache(player);
            stats = playerStatCache.get(player.id);
        }
        int pts = stats != null ? stats[IDX_POINTS] : 0;
        int unlocked = stats != null ? stats[IDX_UNLOCKED_COUNT] : 0;
        int hp = computeDiminishingBonus(pts, CAP_HP_MP_PVE, K_HP_MP);
        int dame = computeDiminishingBonus(pts, CAP_DAME_PVE, K_DAME);
        int pct = computeDiminishingBonus(pts, CAP_PCT_CORE_PVE, K_PCT_CORE);
        int sdcm = computeDiminishingBonus(pts, CAP_SDCM_PVE, K_SDCM);
        int crit = computeDiminishingBonus(pts, CAP_CRIT_PVE, K_CRIT);
        int dodge = computeDiminishingBonus(pts, CAP_DODGE_PVE, K_DODGE);
        return "Sổ Sưu Tập Codex\n"
                + "- Đã mở khóa: " + unlocked + " mục | Tổng điểm: " + pts + "\n"
                + "- Chỉ số PvE (PvP giảm 50%): +" + hp + " HP/KI, +" + dame + " SĐ\n"
                + "- Phần trăm: +" + pct + "% HP/KI/SĐ, +" + sdcm + "% SĐCM, +" + crit + "% CM, +" + dodge + "% Né";
    }

    // =========================================================================
    // Helpers
    // =========================================================================
    private static void accumulateTemplateBonus(int[] stats, String bonusOptJson) {
        if (bonusOptJson == null || bonusOptJson.trim().isEmpty()) {
            return;
        }
        try {
            // Gson 2.8.2 compatible
            JsonElement root = new JsonParser().parse(bonusOptJson);
            if (!root.isJsonArray()) {
                return;
            }
            JsonArray arr = root.getAsJsonArray();
            for (JsonElement el : arr) {
                if (el == null || !el.isJsonArray()) {
                    continue;
                }
                JsonArray pair = el.getAsJsonArray();
                if (pair.size() < 2) {
                    continue;
                }
                int optId = pair.get(0).getAsInt();
                int param = clamp(pair.get(1).getAsInt(), 0, 100_000);
                switch (optId) {
                    case 0:
                        stats[IDX_EXTRA_DAME] = safeAddInt(stats[IDX_EXTRA_DAME], param);
                        break;
                    case 5:
                        stats[IDX_EXTRA_SDCM] = safeAddInt(stats[IDX_EXTRA_SDCM], param);
                        break;
                    case 6:
                        stats[IDX_EXTRA_HP] = safeAddInt(stats[IDX_EXTRA_HP], param);
                        break;
                    case 7:
                        stats[IDX_EXTRA_MP] = safeAddInt(stats[IDX_EXTRA_MP], param);
                        break;
                    case 14:
                        stats[IDX_EXTRA_CRIT] = safeAddInt(stats[IDX_EXTRA_CRIT], param);
                        break;
                    case 50:
                        stats[IDX_EXTRA_PCT_DAME] = safeAddInt(stats[IDX_EXTRA_PCT_DAME], param);
                        break;
                    case 77:
                        stats[IDX_EXTRA_PCT_HP] = safeAddInt(stats[IDX_EXTRA_PCT_HP], param);
                        break;
                    case 103:
                        stats[IDX_EXTRA_PCT_MP] = safeAddInt(stats[IDX_EXTRA_PCT_MP], param);
                        break;
                    case 108:
                        stats[IDX_EXTRA_DODGE] = safeAddInt(stats[IDX_EXTRA_DODGE], param);
                        break;
                    default:
                        break;
                }
            }
        } catch (Exception e) {
            Logger.warning("CodexService invalid bonus_opt_json: " + e.getMessage() + "\n");
        }
    }

    private static boolean hasBadge(Player player, int badgeId) {
        if (player == null || player.dataBadges == null) {
            return false;
        }
        for (BadgesData b : player.dataBadges) {
            if (b != null && b.idBadGes == badgeId) {
                return true;
            }
        }
        return false;
    }

    private static String makeLookupKey(String category, int targetRefId) {
        String cat = category == null ? "" : category.trim().toUpperCase(Locale.ROOT);
        return cat + ":" + targetRefId;
    }

    private static boolean isValidIntPlayerId(long id) {
        return id > 0L && id <= Integer.MAX_VALUE;
    }

    private static int safeAddInt(int a, int b) {
        long sum = (long) a + (long) b;
        if (sum > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        if (sum < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return (int) sum;
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}
