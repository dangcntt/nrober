package services;

import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import player.Inventory;
import player.Player;
import server.DBConnecter;
import utils.Logger;
import utils.TimeUtil;

/**
 * Hộ Chiếu Chiến Binh (Battle Pass 30 ngày).
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_BATTLE_PASS}.
 *
 * <p>Khớp chính xác schema {@code scripts/sprint6_tower_battlepass.sql}:
 * {@code bp_season}, {@code bp_reward_config}, {@code bp_progress},
 * {@code bp_claim_ledger}, {@code bp_xp_log}, {@code player_reward_inbox}.
 */
public class BattlePassService {

    private static BattlePassService instance;

    public static BattlePassService gI() {
        if (instance == null) {
            instance = new BattlePassService();
        }
        return instance;
    }

    // Nguồn XP hợp lệ (khớp ENUM bp_xp_log.source)
    public static final String SRC_CHECKIN = "CHECKIN";
    public static final String SRC_MOB_DAILY = "MOB_DAILY";
    public static final String SRC_QUEST_DAILY = "QUEST_DAILY";
    public static final String SRC_QUEST_WEEKLY = "QUEST_WEEKLY";
    public static final String SRC_BOSS_ENDGAME = "BOSS_ENDGAME";
    public static final String SRC_KOL = "KOL";
    public static final String SRC_ITEM_XP = "ITEM_XP";
    public static final String SRC_ADMIN = "ADMIN";

    public static final String TRACK_FREE = "FREE";
    public static final String TRACK_VIP = "VIP";

    // Item XP & Vé VIP đã cấp phát
    public static final short ITEM_VIP_TICKET_DEFAULT = 1835;
    public static final short ITEM_XP_250 = 1997;
    public static final short ITEM_XP_1000 = 1905;

    public static final int DAILY_QUEST_XP_CAP = 300;
    public static final int DAILY_BOSS_XP_CAP = 500;
    private static final long SEASON_CACHE_TTL_MS = 30_000L;

    private static final Set<String> VALID_XP_SOURCES = Set.of(
            SRC_CHECKIN, SRC_MOB_DAILY, SRC_QUEST_DAILY, SRC_QUEST_WEEKLY,
            SRC_BOSS_ENDGAME, SRC_KOL, SRC_ITEM_XP, SRC_ADMIN
    );

    private static final ExecutorService XP_ASYNC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "battlepass-xp-writer");
        t.setDaemon(true);
        return t;
    });

    private final ConcurrentHashMap<Integer, Object> accountLocks = new ConcurrentHashMap<>();
    private volatile SeasonInfo cachedSeason;
    private volatile long cachedSeasonAtMs;

    private BattlePassService() {
    }

    private Object lockForAccount(int accountId) {
        return accountLocks.computeIfAbsent(accountId, k -> new Object());
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_BATTLE_PASS;
    }

    // =========================================================================
    // DTOs
    // =========================================================================
    public static final class SeasonInfo {
        public final int id;
        public final String code;
        public final String name;
        public final int vipPriceVnd;
        public final int vipTicketItemId;
        public final int maxLevel;
        public final int xpPerLevel;
        public final int dailyMobXpCap;

        public SeasonInfo(int id, String code, String name, int vipPriceVnd,
                int vipTicketItemId, int maxLevel, int xpPerLevel, int dailyMobXpCap) {
            this.id = id;
            this.code = code;
            this.name = name;
            this.vipPriceVnd = vipPriceVnd;
            this.vipTicketItemId = vipTicketItemId;
            this.maxLevel = maxLevel;
            this.xpPerLevel = xpPerLevel;
            this.dailyMobXpCap = dailyMobXpCap;
        }
    }

    public static final class ProgressInfo {
        public final int seasonId;
        public final int accountId;
        public final long xp;
        public final int level;
        public final boolean vip;

        public ProgressInfo(int seasonId, int accountId, long xp, int level, boolean vip) {
            this.seasonId = seasonId;
            this.accountId = accountId;
            this.xp = xp;
            this.level = level;
            this.vip = vip;
        }
    }

    private static final class RewardRow {
        final String label;
        final int itemId;
        final int qty;
        final String optionsJson;
        final long rewardGold;
        final int rewardGem;
        final int rewardRuby;
        final int rewardSpin;

        RewardRow(String label, int itemId, int qty, String optionsJson,
                long rewardGold, int rewardGem, int rewardRuby, int rewardSpin) {
            this.label = label;
            this.itemId = itemId;
            this.qty = qty;
            this.optionsJson = optionsJson;
            this.rewardGold = rewardGold;
            this.rewardGem = rewardGem;
            this.rewardRuby = rewardRuby;
            this.rewardSpin = rewardSpin;
        }
    }

    // =========================================================================
    // Đọc mùa giải & tiến độ
    // =========================================================================
    public SeasonInfo getActiveSeason() {
        if (!isEnabled()) {
            return null;
        }
        long now = System.currentTimeMillis();
        SeasonInfo snap = cachedSeason;
        if (snap != null && (now - cachedSeasonAtMs) < SEASON_CACHE_TTL_MS) {
            return snap;
        }
        String sql = "SELECT id, code, name, vip_price_vnd, vip_ticket_item_id, max_level, xp_per_level, daily_mob_xp_cap "
                + "FROM bp_season WHERE is_active = 1 AND NOW() BETWEEN start_at AND end_at "
                + "ORDER BY id DESC LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                SeasonInfo info = new SeasonInfo(
                        rs.getInt("id"),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getInt("vip_price_vnd"),
                        rs.getInt("vip_ticket_item_id"),
                        rs.getInt("max_level"),
                        rs.getInt("xp_per_level"),
                        rs.getInt("daily_mob_xp_cap")
                );
                cachedSeason = info;
                cachedSeasonAtMs = now;
                return info;
            }
            cachedSeason = null;
            cachedSeasonAtMs = now;
        } catch (Exception e) {
            Logger.logException(BattlePassService.class, e, "getActiveSeason failed");
        }
        return null;
    }

    public void invalidateSeasonCache() {
        cachedSeason = null;
        cachedSeasonAtMs = 0L;
    }

    public ProgressInfo getProgress(Player player) {
        if (!isEnabled() || player == null || player.session == null || player.session.userId <= 0) {
            return null;
        }
        SeasonInfo season = getActiveSeason();
        if (season == null) {
            return null;
        }
        return getOrCreateProgress(season.id, player.session.userId, player.id);
    }

    private ProgressInfo getOrCreateProgress(int seasonId, int accountId, long playerId) {
        try (Connection con = DBConnecter.getConnectionServer()) {
            ensureProgressRow(con, seasonId, accountId, playerId);
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT xp, level, is_vip FROM bp_progress WHERE season_id = ? AND account_id = ?")) {
                ps.setInt(1, seasonId);
                ps.setInt(2, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new ProgressInfo(
                                seasonId,
                                accountId,
                                rs.getLong("xp"),
                                rs.getInt("level"),
                                rs.getInt("is_vip") == 1
                        );
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(BattlePassService.class, e, "getOrCreateProgress failed acc=" + accountId);
        }
        return null;
    }

    // =========================================================================
    // Cộng XP an toàn (chống trùng ref_key + trần ngày)
    // =========================================================================
    public void addXpAsync(Player player, String source, int xpDelta, String refKey) {
        if (!isEnabled() || player == null || player.session == null || player.session.userId <= 0 || xpDelta <= 0) {
            return;
        }
        final int accountId = player.session.userId;
        final long playerId = player.id;
        XP_ASYNC.submit(() -> addXpByAccount(accountId, playerId, source, xpDelta, refKey));
    }

    public boolean addXp(Player player, String source, int xpDelta, String refKey) {
        if (!isEnabled() || player == null || player.session == null || player.session.userId <= 0) {
            return false;
        }
        return addXpByAccount(player.session.userId, player.id, source, xpDelta, refKey);
    }

    public boolean addXpByAccount(int accountId, long playerId, String source, int xpDelta, String refKey) {
        if (!isEnabled() || accountId <= 0 || xpDelta <= 0 || refKey == null || refKey.isEmpty()) {
            return false;
        }
        if (source == null || !VALID_XP_SOURCES.contains(source)) {
            return false;
        }
        SeasonInfo season = getActiveSeason();
        if (season == null) {
            return false;
        }
        LocalDate today = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        Date sqlToday = Date.valueOf(today);

        synchronized (lockForAccount(accountId)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    ensureProgressRow(con, season.id, accountId, playerId);

                    int cap = getDailyCapForSource(season, source);
                    int granted = xpDelta;
                    if (cap > 0) {
                        int usedToday = getDailyXpUsed(con, season.id, accountId, source, sqlToday);
                        int remain = cap - usedToday;
                        if (remain <= 0) {
                            con.rollback();
                            return false;
                        }
                        granted = Math.min(xpDelta, remain);
                    }

                    // Ghi log idempotent (uq_bp_xp_ref chặn trùng)
                    try (PreparedStatement ins = con.prepareStatement(
                            "INSERT INTO bp_xp_log (season_id, account_id, source, xp_delta, ref_date, ref_key) "
                            + "VALUES (?, ?, ?, ?, ?, ?)")) {
                        ins.setInt(1, season.id);
                        ins.setInt(2, accountId);
                        ins.setString(3, source);
                        ins.setInt(4, granted);
                        ins.setDate(5, sqlToday);
                        ins.setString(6, refKey);
                        ins.executeUpdate();
                    } catch (SQLIntegrityConstraintViolationException dup) {
                        con.rollback();
                        return false;
                    }

                    long currentXp = 0L;
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT xp FROM bp_progress WHERE season_id = ? AND account_id = ? FOR UPDATE")) {
                        ps.setInt(1, season.id);
                        ps.setInt(2, accountId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                currentXp = rs.getLong("xp");
                            }
                        }
                    }

                    long maxXp = (long) season.maxLevel * (long) Math.max(1, season.xpPerLevel);
                    long newXp = Math.min(maxXp, Math.max(0L, currentXp + granted));
                    int oldLevel = (int) Math.min((long) season.maxLevel, currentXp / Math.max(1L, season.xpPerLevel));
                    int newLevel = (int) Math.min((long) season.maxLevel, newXp / Math.max(1L, season.xpPerLevel));

                    try (PreparedStatement up = con.prepareStatement(
                            "UPDATE bp_progress SET xp = ?, level = ?, player_id = ? WHERE season_id = ? AND account_id = ?")) {
                        up.setLong(1, newXp);
                        up.setInt(2, newLevel);
                        up.setLong(3, playerId);
                        up.setInt(4, season.id);
                        up.setInt(5, accountId);
                        up.executeUpdate();
                    }

                    con.commit();
                    if (newLevel > oldLevel && playerId > 0L) {
                        try {
                            Player onlinePl = server.Client.gI().getPlayer(playerId);
                            if (onlinePl != null && !onlinePl.isBot) {
                                server.ServerManager.sendBpQuestNotice(onlinePl, (byte) 1, 1, 1, 0,
                                        newLevel, (int) Math.min(Integer.MAX_VALUE, newXp), season.xpPerLevel,
                                        false, "Hộ Chiếu Cấp " + newLevel + "!",
                                        "Đã mở quà mới — bấm để nhận!", 0);
                                Service.gI().sendThongBao(onlinePl,
                                        "Chúc mừng Hộ Chiếu đạt Cấp " + newLevel + "! Gặp Santa hoặc mở Web để nhận quà.");
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    return true;
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
            } catch (Exception e) {
                Logger.logException(BattlePassService.class, e, "addXpByAccount failed acc=" + accountId);
                return false;
            }
        }
    }

    /**
     * Dùng Thẻ +250 XP (1997) hoặc +1000 XP (1905).
     */
    public boolean useXpCard(Player player, int itemId) {
        if (!isEnabled()) {
            Service.gI().sendThongBao(player, "Hộ Chiếu Chiến Binh hiện chưa mở!");
            return false;
        }
        int xpAmount;
        if (itemId == ITEM_XP_250) {
            xpAmount = 250;
        } else if (itemId == ITEM_XP_1000) {
            xpAmount = 1000;
        } else {
            return false;
        }

        if (player == null || player.session == null || player.session.userId <= 0 || player.inventory == null) {
            return false;
        }
        SeasonInfo season = getActiveSeason();
        if (season == null) {
            Service.gI().sendThongBao(player, "Hiện không có mùa Hộ Chiếu nào đang hoạt động!");
            return false;
        }
        int accountId = player.session.userId;

        synchronized (lockForAccount(accountId)) {
            long maxXp = (long) season.maxLevel * (long) Math.max(1, season.xpPerLevel);
            long currentXp = 0L;
            try (Connection con = DBConnecter.getConnectionServer();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT xp FROM bp_progress WHERE season_id = ? AND account_id = ?")) {
                ps.setInt(1, season.id);
                ps.setInt(2, accountId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        currentXp = rs.getLong("xp");
                    }
                }
            } catch (Exception e) {
                Logger.logException(BattlePassService.class, e, "useXpCard precheck failed acc=" + accountId);
                Service.gI().sendThongBao(player, "Không thể kiểm tra tiến độ Hộ Chiếu lúc này.");
                return false;
            }
            if (currentXp >= maxXp) {
                Service.gI().sendThongBao(player, "Bạn đã đạt cấp tối đa của Hộ Chiếu mùa này!");
                return false;
            }
            List<Item.ItemOption> savedOpts = new ArrayList<>();
            synchronized (player.inventory) {
                Item card = InventoryService.gI().findItemBag(player, itemId);
                if (card == null || card.quantity <= 0) {
                    return false;
                }
                if (card.itemOptions != null) {
                    for (Item.ItemOption opt : card.itemOptions) {
                        if (opt != null && opt.optionTemplate != null) {
                            savedOpts.add(new Item.ItemOption(opt.optionTemplate.id, opt.param));
                        }
                    }
                }
                InventoryService.gI().subQuantityItemsBag(player, card, 1);
            }

            String refKey = "BPITEM:" + player.id + ":" + itemId + ":" + System.nanoTime();
            boolean ok = addXp(player, SRC_ITEM_XP, xpAmount, refKey);
            if (!ok) {
                refundReservedItem(player, itemId, savedOpts, "Hoàn trả thẻ XP Hộ Chiếu");
                Service.gI().sendThongBao(player, "Không thể cộng XP lúc này (mùa chưa hoạt động hoặc đã đạt giới hạn).");
                return false;
            }
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Đã cộng +" + xpAmount + " XP Hộ Chiếu Chiến Binh!");
            return true;
        }
    }

    // =========================================================================
    // Kích hoạt nhánh VIP bằng item 1835
    // =========================================================================
    public boolean unlockVipWithTicket(Player player) {
        if (!isEnabled()) {
            Service.gI().sendThongBao(player, "Hộ Chiếu Chiến Binh hiện chưa mở!");
            return false;
        }
        if (player == null || player.session == null || player.session.userId <= 0) {
            return false;
        }
        SeasonInfo season = getActiveSeason();
        if (season == null) {
            Service.gI().sendThongBao(player, "Hiện không có mùa Hộ Chiếu nào đang diễn ra!");
            return false;
        }
        int accountId = player.session.userId;
        int ticketId = season.vipTicketItemId > 0 ? season.vipTicketItemId : ITEM_VIP_TICKET_DEFAULT;

        synchronized (lockForAccount(accountId)) {
            List<Item.ItemOption> savedOpts = new ArrayList<>();
            synchronized (player.inventory) {
                Item ticket = InventoryService.gI().findItemBag(player, ticketId);
                if (ticket == null || ticket.quantity <= 0) {
                    Service.gI().sendThongBao(player, "Bạn cần có Vé nhiệm vụ tháng Vip để mở nhánh VIP!");
                    return false;
                }
                if (ticket.itemOptions != null) {
                    for (Item.ItemOption opt : ticket.itemOptions) {
                        if (opt != null && opt.optionTemplate != null) {
                            savedOpts.add(new Item.ItemOption(opt.optionTemplate.id, opt.param));
                        }
                    }
                }
                InventoryService.gI().subQuantityItemsBag(player, ticket, 1);
            }

            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    ensureProgressRow(con, season.id, accountId, player.id);
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE bp_progress SET is_vip = 1, vip_unlocked_at = NOW(), vip_unlock_source = 'ITEM_1835', player_id = ? "
                            + "WHERE season_id = ? AND account_id = ? AND is_vip = 0")) {
                        ps.setLong(1, player.id);
                        ps.setInt(2, season.id);
                        ps.setInt(3, accountId);
                        if (ps.executeUpdate() != 1) {
                            con.rollback();
                            refundReservedItem(player, ticketId, savedOpts, "Hoàn trả Vé VIP Hộ Chiếu");
                            Service.gI().sendThongBao(player, "Bạn đã mở khóa nhánh VIP cho mùa này rồi!");
                            return false;
                        }
                    }
                    con.commit();
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
            } catch (Exception e) {
                refundReservedItem(player, ticketId, savedOpts, "Hoàn trả Vé VIP Hộ Chiếu");
                Logger.logException(BattlePassService.class, e, "unlockVipWithTicket failed acc=" + accountId);
                Service.gI().sendThongBao(player, "Lỗi hệ thống khi mở khóa VIP, vật phẩm chưa bị trừ.");
                return false;
            }

            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Chúc mừng! Bạn đã mở khóa nhánh VIP " + season.name + "!");
            return true;
        }
    }

    private void refundReservedItem(Player player, int itemId, List<Item.ItemOption> savedOpts, String title) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item refund = ItemService.gI().createNewItem((short) itemId, 1);
        boolean added = false;
        if (refund != null) {
            if (savedOpts != null && !savedOpts.isEmpty()) {
                refund.itemOptions.addAll(savedOpts);
            }
            synchronized (player.inventory) {
                added = InventoryService.gI().addItemBag(player, refund);
                if (added) {
                    InventoryService.gI().sendItemBags(player);
                }
            }
        }
        if (!added && player.session != null && player.session.userId > 0) {
            Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
            String optsJson = null;
            if (savedOpts != null && !savedOpts.isEmpty()) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < savedOpts.size(); i++) {
                    Item.ItemOption opt = savedOpts.get(i);
                    if (i > 0) {
                        sb.append(",");
                    }
                    sb.append("[").append(opt.optionTemplate.id).append(",").append(opt.param).append("]");
                }
                sb.append("]");
                optsJson = sb.toString();
            }
            Timestamp exp = new Timestamp(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L);
            boolean ok = RewardInboxDAO.enqueueReward(
                    player.session.userId, pid, "BATTLE_PASS",
                    "BP_REFUND:" + player.id + ":" + itemId + ":" + System.nanoTime(),
                    title, itemId, 1, optsJson, 0L, 0, 0, 0, exp);
            if (!ok) {
                Logger.error("[BattlePassService] CRITICAL: refund enqueue failed player="
                        + player.id + " itemId=" + itemId + "\n");
            }
        }
    }

    // =========================================================================
    // Nhận thưởng nguyên tử (chống double-claim tuyệt đối giữa Web & Game)
    // =========================================================================
    public boolean claimReward(Player player, int targetLevel, String track) {
        if (!isEnabled()) {
            Service.gI().sendThongBao(player, "Hộ Chiếu Chiến Binh hiện chưa mở!");
            return false;
        }
        if (player == null || player.session == null || player.session.userId <= 0) {
            return false;
        }
        if (!TRACK_FREE.equals(track) && !TRACK_VIP.equals(track)) {
            return false;
        }
        SeasonInfo season = getActiveSeason();
        if (season == null) {
            Service.gI().sendThongBao(player, "Hiện không có mùa Hộ Chiếu nào đang diễn ra!");
            return false;
        }
        if (targetLevel < 1 || targetLevel > season.maxLevel) {
            return false;
        }

        int accountId = player.session.userId;
        String idempotencyKey = "BP:" + season.id + ":" + accountId + ":" + targetLevel + ":" + track;

        synchronized (lockForAccount(accountId)) {
            try (Connection con = DBConnecter.getConnectionServer()) {
                boolean origAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    ensureProgressRow(con, season.id, accountId, player.id);

                    // 1. Khóa dòng tiến độ (InnoDB row lock)
                    int currentLevel = 0;
                    boolean isVip = false;
                    try (PreparedStatement ps = con.prepareStatement(
                            "SELECT level, is_vip FROM bp_progress WHERE season_id = ? AND account_id = ? FOR UPDATE")) {
                        ps.setInt(1, season.id);
                        ps.setInt(2, accountId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return false;
                            }
                            currentLevel = rs.getInt("level");
                            isVip = rs.getInt("is_vip") == 1;
                        }
                    }

                    if (currentLevel < targetLevel) {
                        con.rollback();
                        Service.gI().sendThongBao(player, "Bạn cần đạt cấp " + targetLevel + " Hộ Chiếu để nhận mốc này!");
                        return false;
                    }
                    if (TRACK_VIP.equals(track) && !isVip) {
                        con.rollback();
                        Service.gI().sendThongBao(player, "Mốc này yêu cầu mở khóa nhánh VIP!");
                        return false;
                    }

                    RewardRow reward = loadRewardRow(con, season.id, targetLevel, track);
                    if (reward == null) {
                        con.rollback();
                        Service.gI().sendThongBao(player, "Chưa có cấu hình phần thưởng cho mốc này.");
                        return false;
                    }

                    // 2. Chốt sổ chống double-claim (UNIQUE KEY uq_bp_claim & uq_bp_idem)
                    long ledgerId;
                    try (PreparedStatement ins = con.prepareStatement(
                            "INSERT INTO bp_claim_ledger "
                            + "(season_id, account_id, player_id, level, track, source, status, idempotency_key) "
                            + "VALUES (?, ?, ?, ?, ?, 'GAME', 'PENDING_MAIL', ?)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        ins.setInt(1, season.id);
                        ins.setInt(2, accountId);
                        ins.setLong(3, player.id);
                        ins.setInt(4, targetLevel);
                        ins.setString(5, track);
                        ins.setString(6, idempotencyKey);
                        ins.executeUpdate();
                        try (ResultSet keys = ins.getGeneratedKeys()) {
                            if (!keys.next()) {
                                con.rollback();
                                return false;
                            }
                            ledgerId = keys.getLong(1);
                        }
                    } catch (SQLIntegrityConstraintViolationException dup) {
                        con.rollback();
                        Service.gI().sendThongBao(player, "Bạn đã nhận phần thưởng mốc " + targetLevel + " (" + track + ") rồi!");
                        return false;
                    }

                    // 3. Đưa vào hộp thư hợp nhất player_reward_inbox
                    try (PreparedStatement inbox = con.prepareStatement(
                            "INSERT INTO player_reward_inbox "
                            + "(account_id, player_id, source, ref_key, title, item_id, qty, options_json, "
                            + "reward_gold, reward_gem, reward_ruby, reward_spin, status) "
                            + "VALUES (?, ?, 'BATTLE_PASS', ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')")) {
                        inbox.setInt(1, accountId);
                        inbox.setLong(2, player.id);
                        inbox.setString(3, "BP:" + ledgerId);
                        inbox.setString(4, "Hộ Chiếu Lv" + targetLevel + " (" + track + "): " + reward.label);
                        inbox.setInt(5, reward.itemId);
                        inbox.setInt(6, reward.qty);
                        inbox.setString(7, reward.optionsJson);
                        inbox.setLong(8, Math.min(Inventory.LIMIT_GOLD, Math.max(0L, reward.rewardGold)));
                        inbox.setInt(9, Math.max(0, reward.rewardGem));
                        inbox.setInt(10, Math.max(0, reward.rewardRuby));
                        inbox.setInt(11, Math.max(0, reward.rewardSpin));
                        inbox.executeUpdate();
                    }

                    con.commit();
                    Service.gI().sendThongBao(player, "Đã gửi quà mốc Lv" + targetLevel + " (" + track + ") vào Hộp Thư!");
                    return true;
                } catch (Exception ex) {
                    con.rollback();
                    throw ex;
                } finally {
                    con.setAutoCommit(origAuto);
                }
            } catch (Exception e) {
                Logger.logException(BattlePassService.class, e, "claimReward failed acc=" + accountId);
                return false;
            }
        }
    }

    public Set<String> getClaimedKeys(Player player) {
        Set<String> out = new HashSet<>();
        if (!isEnabled() || player == null || player.session == null || player.session.userId <= 0) {
            return out;
        }
        SeasonInfo season = getActiveSeason();
        if (season == null) {
            return out;
        }
        try (Connection con = DBConnecter.getConnectionServer();
                PreparedStatement ps = con.prepareStatement(
                        "SELECT level, track FROM bp_claim_ledger WHERE season_id = ? AND account_id = ?")) {
            ps.setInt(1, season.id);
            ps.setInt(2, player.session.userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(rs.getInt("level") + ":" + rs.getString("track"));
                }
            }
        } catch (Exception e) {
            Logger.logException(BattlePassService.class, e, "getClaimedKeys failed");
        }
        return out;
    }

    // =========================================================================
    // Helpers DB
    // =========================================================================
    private void ensureProgressRow(Connection con, int seasonId, int accountId, long playerId) throws Exception {
        try (PreparedStatement ins = con.prepareStatement(
                "INSERT IGNORE INTO bp_progress (season_id, account_id, player_id, xp, level, is_vip) "
                + "VALUES (?, ?, ?, 0, 0, 0)")) {
            ins.setInt(1, seasonId);
            ins.setInt(2, accountId);
            ins.setLong(3, playerId);
            ins.executeUpdate();
        }
    }

    private int getDailyCapForSource(SeasonInfo season, String source) {
        return switch (source) {
            case SRC_MOB_DAILY -> season.dailyMobXpCap;
            case SRC_QUEST_DAILY -> DAILY_QUEST_XP_CAP;
            case SRC_BOSS_ENDGAME -> DAILY_BOSS_XP_CAP;
            default -> 0; // không cap ngày
        };
    }

    private int getDailyXpUsed(Connection con, int seasonId, int accountId, String source, Date refDate) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COALESCE(SUM(xp_delta), 0) AS used_xp FROM bp_xp_log "
                + "WHERE season_id = ? AND account_id = ? AND source = ? AND ref_date = ?")) {
            ps.setInt(1, seasonId);
            ps.setInt(2, accountId);
            ps.setString(3, source);
            ps.setDate(4, refDate);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("used_xp");
                }
            }
        }
        return 0;
    }

    private RewardRow loadRewardRow(Connection con, int seasonId, int level, String track) throws Exception {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT label, item_id, qty, options_json, reward_gold, reward_gem, reward_ruby, reward_spin "
                + "FROM bp_reward_config WHERE season_id = ? AND level = ? AND track = ?")) {
            ps.setInt(1, seasonId);
            ps.setInt(2, level);
            ps.setString(3, track);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new RewardRow(
                            rs.getString("label"),
                            rs.getInt("item_id"),
                            rs.getInt("qty"),
                            rs.getString("options_json"),
                            rs.getLong("reward_gold"),
                            rs.getInt("reward_gem"),
                            rs.getInt("reward_ruby"),
                            rs.getInt("reward_spin")
                    );
                }
            }
        }
        return null;
    }
}
