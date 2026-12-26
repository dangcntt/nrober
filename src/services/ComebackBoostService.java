package services;

import database.RewardInboxDAO;
import event.EventManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.concurrent.ConcurrentHashMap;
import player.Player;
import server.DBConnecter;
import utils.Logger;
import utils.TimeUtil;

/**
 * Hệ thống Hỗ Trợ Người Quay Lại (Comeback Boost) & Tân Thủ Bắt Kịp (Rookie Catch-Up).
 * Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_COMEBACK_BOOST} (mặc định {@code false}).
 *
 * <p>Khớp đặc tả {@code docs/research/05_COMPETITIVE_RETENTION_AND_CODEX_SPEC.md} §4:
 * <ul>
 *   <li>Comeback: yêu cầu {@code power >= 1.5B} và cooldown {@code 30 ngày} giữa 2 lần kích hoạt.</li>
 *   <li>Tier 1 (offline 7–13 ngày): Hộp {@code 1972}, buff 7 ngày +150% TNSM (khi {@code power < 80B}), +20% vàng mob.</li>
 *   <li>Tier 2 (offline >= 14 ngày): Hộp {@code 1973}, buff 7 ngày +250% TNSM (khi {@code power < 80B}), +30% vàng mob, +1 lượt miễn phí minigame.</li>
 *   <li>Rookie Catch-Up (chỉ EXP/TNSM — KHÔNG tăng rơi Thỏi vàng 457/SKH!):
 *       {@code < 1.5B -> x3.0}, {@code 1.5B..15B -> x2.0}, {@code >= 15B -> x1.0}.</li>
 * </ul>
 */
public class ComebackBoostService {

    private static ComebackBoostService instance;

    public static ComebackBoostService gI() {
        if (instance == null) {
            instance = new ComebackBoostService();
        }
        return instance;
    }

    // Items Spec 05 (icons 14449-14450, 15652-15653, 15657)
    public static final short ITEM_SHARD_BH_SKH = 1964;
    public static final short ITEM_SHARD_BH_BT4 = 1965;
    public static final short ITEM_CHEST_SILVER = 1969;
    public static final short ITEM_COMEBACK_BOX_T1 = 1972;    // icon 14449
    public static final short ITEM_COMEBACK_BOX_T2 = 1973;    // icon 14450

    // Ngưỡng & chống lạm dụng
    public static final long MIN_COMEBACK_POWER = 1_500_000_000L;     // 1.5B SM
    public static final long COMEBACK_TNSM_POWER_CAP = 80_000_000_000L; // < 80B SM mới hưởng % TNSM
    public static final long ROOKIE_T1_POWER = 1_500_000_000L;        // < 1.5B: x3.0
    public static final long ROOKIE_T2_POWER = 15_000_000_000L;       // 1.5B..15B: x2.0

    public static final int TIER1_OFFLINE_DAYS = 7;
    public static final int TIER2_OFFLINE_DAYS = 14;
    public static final int COOLDOWN_DAYS = 30;
    public static final int BUFF_DURATION_DAYS = 7;
    public static final long DAILY_BONUS_GOLD_CAP = 50_000_000L;

    // Bitmask nhiệm vụ trở về D1-D7
    public static final int MISSION_D1_LOGIN = 1;         // bit 0
    public static final int MISSION_D3_WORLD_BOSS = 2;    // bit 1
    public static final int MISSION_D7_TOWER_5 = 4;       // bit 2
    public static final int MISSION_ALL_CLAIMED = 8;      // bit 3

    private final ConcurrentHashMap<Integer, ComebackState> stateCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, DailyGoldTracker> dailyGoldTrackers = new ConcurrentHashMap<>();

    private ComebackBoostService() {
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_COMEBACK_BOOST;
    }

    public static final class ComebackState {
        public final int accountId;
        public final int buffTier;         // 1 = 7d+, 2 = 14d+
        public final int offlineDays;
        public final long expiresAtMs;
        public volatile int missionMask;

        public ComebackState(int accountId, int buffTier, int offlineDays, long expiresAtMs, int missionMask) {
            this.accountId = accountId;
            this.buffTier = buffTier;
            this.offlineDays = offlineDays;
            this.expiresAtMs = expiresAtMs;
            this.missionMask = missionMask;
        }

        public boolean isActive(long nowMs) {
            return buffTier > 0 && nowMs < expiresAtMs;
        }
    }

    private static final class DailyGoldTracker {
        LocalDate date;
        long bonusGranted;

        DailyGoldTracker(LocalDate date) {
            this.date = date;
            this.bonusGranted = 0L;
        }
    }

    /**
     * Gọi khi người chơi đăng nhập xong. Tự phát hiện offline >= 7 ngày, kiểm tra cooldown 30 ngày
     * & phát Hộp Trở Về qua {@link RewardInboxDAO#enqueueReward}.
     */
    public void onPlayerLogin(Player player) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null || player.nPoint == null) {
            return;
        }
        int accountId = player.session.userId;
        if (accountId <= 0) {
            return;
        }

        // Luôn nạp trạng thái buff hiện tại (nếu đang còn hạn)
        ComebackState existing = loadState(accountId);
        long nowMs = System.currentTimeMillis();
        if (existing != null && existing.isActive(nowMs)) {
            stateCache.put(accountId, existing);
            markMissionBit(player, MISSION_D1_LOGIN);
            return;
        }

        // Chống lạm dụng acc clone
        if (player.nPoint.power < MIN_COMEBACK_POWER) {
            return;
        }
        long lastLogoutMs = player.session.lastTimeLogout;
        if (lastLogoutMs <= 0L || lastLogoutMs >= nowMs) {
            return;
        }
        long offlineDays = (nowMs - lastLogoutMs) / (24L * 60L * 60L * 1000L);
        if (offlineDays < TIER1_OFFLINE_DAYS) {
            return;
        }
        int tier = offlineDays >= TIER2_OFFLINE_DAYS ? 2 : 1;

        // Kiểm tra cooldown 30 ngày
        if (!canTriggerCooldown(accountId, nowMs)) {
            return;
        }

        long expiresAtMs = nowMs + (BUFF_DURATION_DAYS * 24L * 60L * 60L * 1000L);
        int safeOfflineDays = (int) Math.min(Short.MAX_VALUE, offlineDays);
        if (saveTriggeredState(accountId, safeOfflineDays, tier, expiresAtMs)) {
            ComebackState state = new ComebackState(accountId, tier, safeOfflineDays, expiresAtMs, MISSION_D1_LOGIN);
            stateCache.put(accountId, state);

            short boxId = tier == 2 ? ITEM_COMEBACK_BOX_T2 : ITEM_COMEBACK_BOX_T1;
            String dateKey = LocalDate.now(TimeUtil.VIETNAM_ZONE).toString();
            Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
            RewardInboxDAO.enqueueReward(
                    accountId, pid, "EVENT",
                    "COMEBACK_" + accountId + "_" + dateKey,
                    tier == 2 ? "Hộp Huyền Thoại Tái Xuất" : "Hộp Trở Về Chiến Binh",
                    boxId, 1, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
            Service.gI().sendThongBao(player, "Chào mừng trở lại sau " + safeOfflineDays
                    + " ngày! Đã kích hoạt buff Khí Phách Tái Xuất Tier " + tier
                    + " (7 ngày) và gửi quà vào Hộp Thư.");
        }
    }

    public boolean hasActiveBuff(Player player) {
        if (!isEnabled() || player == null || player.session == null) {
            return false;
        }
        ComebackState state = stateCache.get(player.session.userId);
        return state != null && state.isActive(System.currentTimeMillis());
    }

    public int getActiveBuffTier(Player player) {
        if (!isEnabled() || player == null || player.session == null) {
            return 0;
        }
        ComebackState state = stateCache.get(player.session.userId);
        if (state == null || !state.isActive(System.currentTimeMillis())) {
            return 0;
        }
        return state.buffTier;
    }

    /**
     * Tính TNSM sau khi áp Rookie Catch-Up Boost (<15B SM) & Comeback Boost (<80B SM).
     * Chỉ tác động EXP/TNSM, tuyệt đối không nhân tỷ lệ rơi vàng/SKH/457.
     */
    public long applyTnsmBoost(Player player, long baseTiemNang) {
        if (!isEnabled() || player == null || player.nPoint == null || baseTiemNang <= 0L) {
            return baseTiemNang;
        }
        long power = player.nPoint.power;
        long result = baseTiemNang;

        // 1. Rookie Catch-Up Boost (0 DB query)
        if (power < ROOKIE_T1_POWER) {
            result = safeMultiplyLong(result, 3L);
        } else if (power < ROOKIE_T2_POWER) {
            result = safeMultiplyLong(result, 2L);
        }

        // 2. Comeback Boost (+150% Tier 1 / +250% Tier 2 khi power < 80B)
        if (power < COMEBACK_TNSM_POWER_CAP) {
            int tier = getActiveBuffTier(player);
            if (tier == 1) {
                result = safeAddLong(result, (baseTiemNang * 150L) / 100L);
            } else if (tier == 2) {
                result = safeAddLong(result, (baseTiemNang * 250L) / 100L);
            }
        }
        return Math.max(0L, result);
    }

    /**
     * Cộng thêm vàng mob (+20% Tier 1 / +30% Tier 2), có trần {@link #DAILY_BONUS_GOLD_CAP}/ngày chống lạm phát.
     */
    public long applyComebackGoldBonus(Player player, long baseMobGold) {
        if (!isEnabled() || player == null || player.session == null || baseMobGold <= 0L) {
            return 0L;
        }
        int tier = getActiveBuffTier(player);
        if (tier <= 0) {
            return 0L;
        }
        int pct = tier == 2 ? 30 : 20;
        long bonus = (baseMobGold * pct) / 100L;
        if (bonus <= 0L) {
            return 0L;
        }
        int accountId = player.session.userId;
        LocalDate today = LocalDate.now(TimeUtil.VIETNAM_ZONE);
        DailyGoldTracker tracker = dailyGoldTrackers.computeIfAbsent(accountId, k -> new DailyGoldTracker(today));
        synchronized (tracker) {
            if (!today.equals(tracker.date)) {
                tracker.date = today;
                tracker.bonusGranted = 0L;
            }
            long room = DAILY_BONUS_GOLD_CAP - tracker.bonusGranted;
            if (room <= 0L) {
                return 0L;
            }
            long granted = Math.min(room, bonus);
            tracker.bonusGranted += granted;
            return granted;
        }
    }

    public void markMissionBit(Player player, int bitMask) {
        if (!isEnabled() || player == null || player.session == null) {
            return;
        }
        int accountId = player.session.userId;
        ComebackState state = stateCache.get(accountId);
        if (state == null || !state.isActive(System.currentTimeMillis())) {
            return;
        }
        int updated = state.missionMask | bitMask;
        if (updated == state.missionMask) {
            return;
        }
        state.missionMask = updated;
        final String sql = "UPDATE player_comeback_state SET mission_mask = mission_mask | ? WHERE account_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bitMask);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("ComebackBoostService.markMissionBit error: " + e.getMessage() + "\n");
        }
    }

    public boolean claimMissionBundle(Player player) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null) {
            return false;
        }
        int accountId = player.session.userId;
        ComebackState state = stateCache.get(accountId);
        if (state == null || !state.isActive(System.currentTimeMillis())) {
            Service.gI().sendThongBao(player, "Bạn không có sự kiện Trở Về đang hoạt động.");
            return false;
        }
        int requiredMask = MISSION_D1_LOGIN | MISSION_D3_WORLD_BOSS | MISSION_D7_TOWER_5;
        if ((state.missionMask & requiredMask) != requiredMask) {
            Service.gI().sendThongBao(player, "Chưa hoàn thành đủ 3 nhiệm vụ Trở Về (D1 Login, D3 World Boss, D7 Tháp 5 tầng).");
            return false;
        }
        if ((state.missionMask & MISSION_ALL_CLAIMED) != 0) {
            Service.gI().sendThongBao(player, "Bạn đã nhận trọn gói quà nhiệm vụ Trở Về rồi.");
            return false;
        }

        final String sql = "UPDATE player_comeback_state SET mission_mask = mission_mask | ? "
                + "WHERE account_id = ? AND (mission_mask & ?) = 0";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, MISSION_ALL_CLAIMED);
            ps.setInt(2, accountId);
            ps.setInt(3, MISSION_ALL_CLAIMED);
            if (ps.executeUpdate() != 1) {
                return false;
            }
        } catch (Exception e) {
            Logger.error("ComebackBoostService.claimMissionBundle error: " + e.getMessage() + "\n");
            return false;
        }
        state.missionMask |= MISSION_ALL_CLAIMED;

        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
        String baseRef = "CB_MISS_" + accountId + "_" + (state.expiresAtMs / 1000L);
        boolean okSkh = RewardInboxDAO.enqueueReward(
                accountId, pid, "EVENT", baseRef + "_SKH",
                "Quà Nhiệm Vụ Trở Về",
                ITEM_SHARD_BH_SKH, 1, "[[30,1]]",
                0L, 100, 0, 0, null
        );
        int expected = 1;
        int sent = okSkh ? 1 : 0;
        boolean okChest = false;
        boolean okBt4 = false;
        if (state.buffTier == 2) {
            expected += 2;
            okChest = RewardInboxDAO.enqueueReward(
                    accountId, pid, "EVENT", baseRef + "_T2_CHEST",
                    "Quà Trở Về Tier 2 — Rương Bạc",
                    ITEM_CHEST_SILVER, 1, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
            okBt4 = RewardInboxDAO.enqueueReward(
                    accountId, pid, "EVENT", baseRef + "_T2_BT4",
                    "Quà Trở Về Tier 2 — Mảnh BH BT4",
                    ITEM_SHARD_BH_BT4, 1, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
            if (okChest) {
                sent++;
            }
            if (okBt4) {
                sent++;
            }
        }
        if (sent == 0) {
            revertMissionClaimed(accountId);
            state.missionMask &= ~MISSION_ALL_CLAIMED;
            Logger.error("ComebackBoostService.claimMissionBundle CRITICAL: all enqueues failed ref=" + baseRef + "\n");
            Service.gI().sendThongBao(player, "Lỗi gửi quà vào Hộp Thư, vui lòng thử lại sau!");
            return false;
        }
        if (sent < expected) {
            Logger.error("ComebackBoostService.claimMissionBundle CRITICAL: partial enqueue ref=" + baseRef
                    + " sent=" + sent + "/" + expected
                    + " skh=" + okSkh + " chest=" + okChest + " bt4=" + okBt4 + "\n");
        }
        Service.gI().sendThongBao(player, "Đã gửi phần thưởng Nhiệm Vụ Trở Về vào Hộp Thư!");
        return true;
    }

    private void revertMissionClaimed(int accountId) {
        final String sql = "UPDATE player_comeback_state SET mission_mask = mission_mask & ~? WHERE account_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, MISSION_ALL_CLAIMED);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("ComebackBoostService.revertMissionClaimed error: " + e.getMessage() + "\n");
        }
    }

    public void evictCache(int accountId) {
        stateCache.remove(accountId);
        dailyGoldTrackers.remove(accountId);
    }

    // =========================================================================
    // DB Helpers (player_comeback_state)
    // =========================================================================
    private ComebackState loadState(int accountId) {
        final String sql = "SELECT offline_days, buff_tier, buff_expires_at, mission_mask "
                + "FROM player_comeback_state WHERE account_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp exp = rs.getTimestamp("buff_expires_at");
                    long expMs = exp != null ? exp.getTime() : 0L;
                    return new ComebackState(
                            accountId,
                            rs.getInt("buff_tier"),
                            rs.getInt("offline_days"),
                            expMs,
                            rs.getInt("mission_mask")
                    );
                }
            }
        } catch (Exception e) {
            Logger.error("ComebackBoostService.loadState error: " + e.getMessage() + "\n");
        }
        return null;
    }

    private boolean canTriggerCooldown(int accountId, long nowMs) {
        final String sql = "SELECT last_triggered_at FROM player_comeback_state WHERE account_id = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp last = rs.getTimestamp("last_triggered_at");
                    if (last != null) {
                        long daysPassed = (nowMs - last.getTime()) / (24L * 60L * 60L * 1000L);
                        return daysPassed >= COOLDOWN_DAYS;
                    }
                }
            }
        } catch (Exception e) {
            Logger.error("ComebackBoostService.canTriggerCooldown error: " + e.getMessage() + "\n");
            return false;
        }
        return true;
    }

    private boolean saveTriggeredState(int accountId, int offlineDays, int tier, long expiresAtMs) {
        final String sql = "INSERT INTO player_comeback_state "
                + "(account_id, last_triggered_at, offline_days, buff_tier, buff_expires_at, mission_mask) "
                + "VALUES (?, NOW(), ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE last_triggered_at = NOW(), offline_days = VALUES(offline_days), "
                + "buff_tier = VALUES(buff_tier), buff_expires_at = VALUES(buff_expires_at), mission_mask = VALUES(mission_mask)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setInt(2, Math.max(0, offlineDays));
            ps.setInt(3, tier);
            ps.setTimestamp(4, new Timestamp(expiresAtMs));
            ps.setInt(5, MISSION_D1_LOGIN);
            return ps.executeUpdate() >= 1;
        } catch (Exception e) {
            Logger.error("ComebackBoostService.saveTriggeredState error: " + e.getMessage() + "\n");
            return false;
        }
    }

    private static long safeMultiplyLong(long a, long b) {
        if (a <= 0L || b <= 0L) {
            return 0L;
        }
        if (a > Long.MAX_VALUE / b) {
            return Long.MAX_VALUE;
        }
        return a * b;
    }

    private static long safeAddLong(long a, long b) {
        if (b > 0L && a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        return a + b;
    }
}
