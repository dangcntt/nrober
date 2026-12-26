package services;

import database.RewardInboxDAO;
import database.SecurityAuditDAO;
import event.EventManager;
import player.Player;
import server.Client;
import server.DBConnecter;
import server.OpsAlertNotifier;
import utils.Logger;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Đấu Trường Rank Mùa Giải (Siêu Hạng 2.0) — hệ thống ELO theo mùa 30 ngày,
 * cân bằng PvP tách biệt PvE, chống win-trading và trao thưởng qua hộp thư.
 *
 * <p>Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_SEASONAL_PVP}
 * (mặc định {@code false}). Bảng DB khớp {@code draft_sprint7_clanwar_codex.sql}:
 * {@code pvp_season_stats}, {@code pvp_match_log}.</p>
 */
public class SeasonalPvpService {

    private static final ZoneId SERVER_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static SeasonalPvpService instance;

    public static SeasonalPvpService gI() {
        if (instance == null) {
            instance = new SeasonalPvpService();
        }
        return instance;
    }

    // =========================================================================
    // Hằng số cấu hình & cân bằng PvP (Spec 01 §6)
    // =========================================================================
    public static final int MAP_SUPER_RANK = 113;
    public static final int[] CLAN_WAR_MAPS = {186, 187, 188};

    public static final int STARTING_ELO = 1000;
    public static final int MATCHMAKING_ELO_WINDOW = 200;
    public static final int DECAY_ELO_THRESHOLD = 1800;
    public static final int DECAY_ELO_AMOUNT = 25;
    public static final int DECAY_INACTIVE_DAYS = 7;

    // PvP vs PvE balance rules (Spec 01 §6.4)
    public static final int PVP_MAX_HIT_HP_PCT = 25;           // Trần 25% hpMax / đòn
    public static final int PVP_THD_2P_CRIT_BONUS_PCT = 7;     // PvE 15% -> PvP 7%
    public static final int PVP_THD_4P_CRIT_BONUS_PCT = 12;    // PvE 25% -> PvP 12%
    public static final long PVP_EAT_PEA_COOLDOWN_MS = 10_000L;
    public static final int PVP_MAX_PEA_PER_MATCH = 3;

    // Anti-win-trading (Spec 01 §6.5)
    public static final long MIN_LEGIT_DURATION_MS = 8_000L;
    public static final int MAX_FLAGGED_PER_DAY = 3;

    // Reward item IDs (tái dùng chuẩn Sprint 6, S2b-safe, không bơm vàng thuần)
    public static final short ITEM_SHARD_HD = 1909;
    public static final short ITEM_HONOR_COIN = 1911;

    // Badges (data_badges #25–#27; #28 dành riêng cho CS5 Sprint 8)
    public static final int BADGE_DIAMOND = 25;
    public static final int BADGE_MASTER = 26;
    public static final int BADGE_CHAMPION = 27;

    private static final long REWARD_EXPIRE_MS = 14L * 24L * 60L * 60L * 1000L;

    public enum RankTier {
        BRONZE("Đồng", 0, -1, 120, 10, 2),
        SILVER("Bạc", 1200, -1, 180, 15, 3),
        GOLD("Vàng", 1400, -1, 260, 25, 4),
        PLATINUM("Bạch Kim", 1600, -1, 360, 40, 6),
        DIAMOND("Kim Cương", 1800, BADGE_DIAMOND, 500, 60, 8),
        MASTER("Cao Thủ", 2100, BADGE_MASTER, 700, 90, 12),
        CHAMPION("Vô Địch", 2100, BADGE_CHAMPION, 1000, 150, 18);

        public final String displayName;
        public final int minElo;
        public final int badgeId;
        public final int weeklyHonor;
        public final int weeklyGem;
        public final int weeklyShards;

        RankTier(String displayName, int minElo, int badgeId,
                 int weeklyHonor, int weeklyGem, int weeklyShards) {
            this.displayName = displayName;
            this.minElo = minElo;
            this.badgeId = badgeId;
            this.weeklyHonor = weeklyHonor;
            this.weeklyGem = weeklyGem;
            this.weeklyShards = weeklyShards;
        }
    }

    public static final class SeasonStats {
        public final String seasonKey;
        public final int playerId;
        public final int elo;
        public final int peakElo;
        public final int wins;
        public final int losses;
        public final int streak;
        public final int matchesToday;
        public final Date lastMatchDate;
        public final long lastRankedAt;
        public final String claimedWeeklyKey;
        public final int claimedSeason;

        public SeasonStats(String seasonKey, int playerId, int elo, int peakElo,
                           int wins, int losses, int streak, int matchesToday,
                           Date lastMatchDate, long lastRankedAt,
                           String claimedWeeklyKey, int claimedSeason) {
            this.seasonKey = seasonKey;
            this.playerId = playerId;
            this.elo = elo;
            this.peakElo = peakElo;
            this.wins = wins;
            this.losses = losses;
            this.streak = streak;
            this.matchesToday = matchesToday;
            this.lastMatchDate = lastMatchDate;
            this.lastRankedAt = lastRankedAt;
            this.claimedWeeklyKey = claimedWeeklyKey != null ? claimedWeeklyKey : "";
            this.claimedSeason = claimedSeason;
        }
    }

    public static final class MatchOutcome {
        public final boolean recorded;
        public final boolean flagged;
        public final int winnerEloDelta;
        public final int loserEloDelta;
        public final int winnerNewElo;
        public final int loserNewElo;
        public final String note;

        public MatchOutcome(boolean recorded, boolean flagged,
                            int winnerEloDelta, int loserEloDelta,
                            int winnerNewElo, int loserNewElo, String note) {
            this.recorded = recorded;
            this.flagged = flagged;
            this.winnerEloDelta = winnerEloDelta;
            this.loserEloDelta = loserEloDelta;
            this.winnerNewElo = winnerNewElo;
            this.loserNewElo = loserNewElo;
            this.note = note;
        }
    }

    public static final class LeaderboardEntry {
        public final int rank;
        public final int playerId;
        public final int elo;
        public final int peakElo;
        public final int wins;
        public final int losses;
        public final RankTier tier;

        public LeaderboardEntry(int rank, int playerId, int elo, int peakElo,
                                int wins, int losses, RankTier tier) {
            this.rank = rank;
            this.playerId = playerId;
            this.elo = elo;
            this.peakElo = peakElo;
            this.wins = wins;
            this.losses = losses;
            this.tier = tier;
        }
    }

    private SeasonalPvpService() {
    }

    // =========================================================================
    // Helpers mùa giải, ELO & cân bằng PvP (Spec 01 §6.2, §6.4)
    // =========================================================================
    public static boolean isEnabled() {
        return EventManager.FEATURE_SEASONAL_PVP;
    }

    public static String currentSeasonKey() {
        return YearMonth.now(SERVER_ZONE).toString(); // YYYY-MM
    }

    public static String previousSeasonKey() {
        return YearMonth.now(SERVER_ZONE).minusMonths(1).toString();
    }

    public static String currentWeekKey() {
        LocalDate today = LocalDate.now(SERVER_ZONE);
        WeekFields wf = WeekFields.of(Locale.FRANCE);
        int year = today.get(wf.weekBasedYear());
        int week = today.get(wf.weekOfWeekBasedYear());
        return String.format("%04d-W%02d", year, week);
    }

    public static boolean isSeasonalPvpMap(int mapId) {
        if (mapId == MAP_SUPER_RANK) {
            return true;
        }
        for (int m : CLAN_WAR_MAPS) {
            if (m == mapId) {
                return true;
            }
        }
        return false;
    }

    private static final java.util.concurrent.ConcurrentHashMap<Long, Long> LAST_PVP_PEA_MS =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final long PVP_PEA_COOLDOWN_MS = 10_000L;

    /** Giới hạn hồi chiêu Đậu thần 10s trong các map Đấu Trường Mùa Giải / Bang Chiến. */
    public static boolean tryConsumePvpPeaCooldown(Player player) {
        if (!isEnabled() || player == null || player.isBot || player.isPet
                || player.zone == null || player.zone.map == null
                || !isSeasonalPvpMap(player.zone.map.mapId)) {
            return true;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_PVP_PEA_MS.get(player.id);
        if (last != null && now - last < PVP_PEA_COOLDOWN_MS) {
            long remainSec = Math.max(1L, (PVP_PEA_COOLDOWN_MS - (now - last) + 999L) / 1000L);
            Service.gI().sendThongBao(player, "Đậu thần trong Đấu Trường đang hồi chiêu (" + remainSec + "s)!");
            return false;
        }
        LAST_PVP_PEA_MS.put(player.id, now);
        return true;
    }

    /** Giảm 50% hiệu quả crit bonus Set Thần Hủy Diệt trong môi trường PvP. */
    public static int getPvpAdjustedThdCritBonusPct(byte thanHuyDietPieces) {
        if (thanHuyDietPieces >= 4) {
            return PVP_THD_4P_CRIT_BONUS_PCT;
        }
        if (thanHuyDietPieces >= 2) {
            return PVP_THD_2P_CRIT_BONUS_PCT;
        }
        return 0;
    }

    /** Chặn one-shot: sát thương 1 đòn PvP tối đa 25% hpMax mục tiêu (int-safe). */
    public static int clampPvpHitDamage(long rawDamage, long defenderHpMax) {
        if (rawDamage <= 0L) {
            return 1;
        }
        long safeHpMax = Math.max(1L, defenderHpMax);
        long cap = Math.max(1L, safeHpMax * PVP_MAX_HIT_HP_PCT / 100L);
        long clamped = Math.min(rawDamage, cap);
        if (clamped > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) Math.max(1L, clamped);
    }

    public static int getKFactor(int elo) {
        if (elo < 1400) {
            return 32;
        }
        if (elo < 1800) {
            return 24;
        }
        return 16;
    }

    public static int calculateSoftResetElo(int oldElo) {
        return STARTING_ELO + (oldElo - STARTING_ELO) / 2;
    }

    public static int calculateEloDelta(int winnerElo, int loserElo, double dampening) {
        if (dampening <= 0.0) {
            return 0;
        }
        double expectedWin = 1.0 / (1.0 + Math.pow(10.0, (loserElo - winnerElo) / 400.0));
        int k = getKFactor(winnerElo);
        long raw = Math.round(k * (1.0 - expectedWin) * dampening);
        return (int) Math.max(1L, Math.min(64L, raw));
    }

    public static RankTier resolveTier(int elo, int serverRank) {
        if (serverRank >= 1 && serverRank <= 3 && elo >= 2100) {
            return RankTier.CHAMPION;
        }
        if (elo >= 2100 && (serverRank <= 0 || serverRank <= 50)) {
            return RankTier.MASTER;
        }
        if (elo >= 1800) {
            return RankTier.DIAMOND;
        }
        if (elo >= 1600) {
            return RankTier.PLATINUM;
        }
        if (elo >= 1400) {
            return RankTier.GOLD;
        }
        if (elo >= 1200) {
            return RankTier.SILVER;
        }
        return RankTier.BRONZE;
    }

    // =========================================================================
    // Đọc / Khởi tạo chỉ số mùa giải (có Soft Reset đầu mùa)
    // =========================================================================
    public SeasonStats getOrInitPlayerStats(Player player) {
        if (!isEnabled() || !isRealPlayer(player)) {
            return null;
        }
        return getOrInitPlayerStatsById(currentSeasonKey(), (int) player.id);
    }

    public SeasonStats getOrInitPlayerStatsById(String seasonKey, int playerId) {
        if (playerId <= 0 || seasonKey == null || seasonKey.isEmpty()) {
            return null;
        }
        try (Connection con = DBConnecter.getConnectionServer()) {
            return getOrInitStatsTx(con, seasonKey, playerId);
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.getOrInitPlayerStatsById error: " + e.getMessage() + "\n");
            return null;
        }
    }

    private SeasonStats getOrInitStatsTx(Connection con, String seasonKey, int playerId) throws Exception {
        return getOrInitStatsTx(con, seasonKey, playerId, false);
    }

    private SeasonStats getOrInitStatsTx(Connection con, String seasonKey, int playerId, boolean forUpdate) throws Exception {
        SeasonStats existing = selectStats(con, seasonKey, playerId, forUpdate);
        if (existing != null) {
            return existing;
        }
        int initElo = STARTING_ELO;
        String prevSeason = previousSeasonKey();
        if (!prevSeason.equals(seasonKey)) {
            SeasonStats prev = selectStats(con, prevSeason, playerId, false);
            if (prev != null) {
                initElo = Math.max(STARTING_ELO / 2, calculateSoftResetElo(prev.elo));
            }
        }
        final String insertSql = "INSERT IGNORE INTO pvp_season_stats "
                + "(season_key, player_id, elo, peak_elo, wins, losses, streak, matches_today, "
                + "last_match_date, last_ranked_at, claimed_weekly_key, claimed_season) "
                + "VALUES (?, ?, ?, ?, 0, 0, 0, 0, NULL, 0, '', 0)";
        try (PreparedStatement ps = con.prepareStatement(insertSql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, playerId);
            ps.setInt(3, initElo);
            ps.setInt(4, initElo);
            ps.executeUpdate();
        }
        return selectStats(con, seasonKey, playerId, forUpdate);
    }

    private SeasonStats selectStats(Connection con, String seasonKey, int playerId, boolean forUpdate) throws Exception {
        final String sql = "SELECT season_key, player_id, elo, peak_elo, wins, losses, streak, "
                + "matches_today, last_match_date, last_ranked_at, claimed_weekly_key, claimed_season "
                + "FROM pvp_season_stats WHERE season_key = ? AND player_id = ? LIMIT 1"
                + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SeasonStats(
                            rs.getString("season_key"),
                            rs.getInt("player_id"),
                            rs.getInt("elo"),
                            rs.getInt("peak_elo"),
                            rs.getInt("wins"),
                            rs.getInt("losses"),
                            rs.getInt("streak"),
                            rs.getInt("matches_today"),
                            rs.getDate("last_match_date"),
                            rs.getLong("last_ranked_at"),
                            rs.getString("claimed_weekly_key"),
                            rs.getInt("claimed_season")
                    );
                }
            }
        }
        return null;
    }

    // =========================================================================
    // Ghép trận server-side (±200 ELO)
    // =========================================================================
    public List<Integer> findMatchedOpponentIds(Player player, int limit) {
        if (!isEnabled() || !isRealPlayer(player)) {
            return Collections.emptyList();
        }
        int safeLimit = Math.max(1, Math.min(20, limit));
        String seasonKey = currentSeasonKey();
        SeasonStats mine = getOrInitPlayerStats(player);
        int myElo = mine != null ? mine.elo : STARTING_ELO;

        List<Integer> candidates = new ArrayList<>();
        final String sql = "SELECT player_id FROM pvp_season_stats "
                + "WHERE season_key = ? AND player_id <> ? AND player_id > 0 "
                + "AND elo BETWEEN ? AND ? "
                + "ORDER BY ABS(elo - ?) ASC, last_ranked_at DESC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, (int) player.id);
            ps.setInt(3, myElo - MATCHMAKING_ELO_WINDOW);
            ps.setInt(4, myElo + MATCHMAKING_ELO_WINDOW);
            ps.setInt(5, myElo);
            ps.setInt(6, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    candidates.add(rs.getInt("player_id"));
                }
            }
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.findMatchedOpponentIds error: " + e.getMessage() + "\n");
        }
        return candidates;
    }

    // =========================================================================
    // Ghi nhận kết quả trận đấu Ranked (Atomic MySQL TX + Anti-Win-Trading)
    // =========================================================================
    public MatchOutcome recordMatchResult(Player winner, Player loser,
                                          long durationMs, long loserDamageDealt) {
        if (!isEnabled()) {
            return new MatchOutcome(false, false, 0, 0, 0, 0, "Tính năng Đấu Trường Mùa Giải đang tạm đóng.");
        }
        if (!isRealPlayer(winner) || !isRealPlayer(loser) || winner.id == loser.id) {
            return new MatchOutcome(false, false, 0, 0, 0, 0, "Dữ liệu người chơi không hợp lệ.");
        }
        String winnerIp = extractIp(winner);
        String loserIp = extractIp(loser);
        return recordMatchResultInternal((int) winner.id, (int) loser.id,
                winnerIp, loserIp, durationMs, loserDamageDealt, winner, loser);
    }

    private MatchOutcome recordMatchResultInternal(int winnerId, int loserId,
                                                   String winnerIp, String loserIp,
                                                   long durationMs, long loserDamageDealt,
                                                   Player winnerObj, Player loserObj) {
        String seasonKey = currentSeasonKey();
        long nowMs = System.currentTimeMillis();
        LocalDate today = LocalDate.now(SERVER_ZONE);
        long startOfDayMs = today.atStartOfDay(SERVER_ZONE).toInstant().toEpochMilli();
        int safeDurationMs = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, durationMs));

        boolean sameIp = !winnerIp.isEmpty() && winnerIp.equals(loserIp);
        boolean suspicious = sameIp || durationMs < MIN_LEGIT_DURATION_MS || loserDamageDealt <= 0L;

        try (Connection con = DBConnecter.getConnectionServer()) {
            boolean oldAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                int firstId = Math.min(winnerId, loserId);
                int secondId = Math.max(winnerId, loserId);
                SeasonStats firstStats = getOrInitStatsTx(con, seasonKey, firstId, true);
                SeasonStats secondStats = getOrInitStatsTx(con, seasonKey, secondId, true);
                SeasonStats winStats = (winnerId == firstId) ? firstStats : secondStats;
                SeasonStats loseStats = (loserId == firstId) ? firstStats : secondStats;
                if (winStats == null || loseStats == null) {
                    con.rollback();
                    return new MatchOutcome(false, false, 0, 0, 0, 0, "Không thể tải chỉ số ELO.");
                }

                int pairToday = countPairMatchesSince(con, winnerId, loserId, startOfDayMs);
                int flaggedToday = countFlaggedMatchesSince(con, winnerId, startOfDayMs);

                double dampening;
                if (sameIp || flaggedToday >= MAX_FLAGGED_PER_DAY) {
                    dampening = 0.0;
                } else if (pairToday == 0) {
                    dampening = 1.0;
                } else if (pairToday == 1) {
                    dampening = 0.5;
                } else {
                    dampening = 0.0;
                }

                int winDelta = calculateEloDelta(winStats.elo, loseStats.elo, dampening);
                int loseDelta = winDelta > 0 ? -Math.min(loseStats.elo, winDelta) : 0;

                int winNewElo = Math.max(0, winStats.elo + winDelta);
                int winNewPeak = Math.max(winStats.peakElo, winNewElo);
                int loseNewElo = Math.max(0, loseStats.elo + loseDelta);

                int winMatchesToday = isSameDay(winStats.lastMatchDate, today) ? winStats.matchesToday + 1 : 1;
                int loseMatchesToday = isSameDay(loseStats.lastMatchDate, today) ? loseStats.matchesToday + 1 : 1;
                int winNewStreak = winStats.streak >= 0 ? winStats.streak + 1 : 1;

                Date sqlToday = Date.valueOf(today);

                final String updateSql = "UPDATE pvp_season_stats SET "
                        + "elo = ?, peak_elo = ?, wins = ?, losses = ?, streak = ?, "
                        + "matches_today = ?, last_match_date = ?, last_ranked_at = ? "
                        + "WHERE season_key = ? AND player_id = ?";
                try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                    ps.setInt(1, winNewElo);
                    ps.setInt(2, winNewPeak);
                    ps.setInt(3, winStats.wins + 1);
                    ps.setInt(4, winStats.losses);
                    ps.setInt(5, winNewStreak);
                    ps.setInt(6, Math.min(127, winMatchesToday));
                    ps.setDate(7, sqlToday);
                    ps.setLong(8, nowMs);
                    ps.setString(9, seasonKey);
                    ps.setInt(10, winnerId);
                    ps.executeUpdate();

                    ps.setInt(1, loseNewElo);
                    ps.setInt(2, loseStats.peakElo);
                    ps.setInt(3, loseStats.wins);
                    ps.setInt(4, loseStats.losses + 1);
                    ps.setInt(5, 0);
                    ps.setInt(6, Math.min(127, loseMatchesToday));
                    ps.setDate(7, sqlToday);
                    ps.setLong(8, nowMs);
                    ps.setString(9, seasonKey);
                    ps.setInt(10, loserId);
                    ps.executeUpdate();
                }

                final String logSql = "INSERT INTO pvp_match_log "
                        + "(season_key, winner_id, loser_id, winner_elo_delta, loser_elo_delta, "
                        + "duration_ms, winner_ip, loser_ip, flagged, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(logSql)) {
                    ps.setString(1, seasonKey);
                    ps.setInt(2, winnerId);
                    ps.setInt(3, loserId);
                    ps.setInt(4, winDelta);
                    ps.setInt(5, loseDelta);
                    ps.setInt(6, safeDurationMs);
                    ps.setString(7, truncate(winnerIp, 45));
                    ps.setString(8, truncate(loserIp, 45));
                    ps.setInt(9, suspicious ? 1 : 0);
                    ps.setLong(10, nowMs);
                    ps.executeUpdate();
                }

                con.commit();

                if (suspicious) {
                    String reason = sameIp ? "same_ip" : (durationMs < MIN_LEGIT_DURATION_MS ? "short_match" : "zero_loser_dmg");
                    SecurityAuditDAO.logEvent(
                            winnerObj != null && winnerObj.session != null ? winnerObj.session.userId : null,
                            (long) winnerId,
                            winnerIp,
                            "PVP_WINTRADE",
                            flaggedToday + 1 >= MAX_FLAGGED_PER_DAY ? "HIGH" : "WARN",
                            null,
                            "{\"reason\":\"" + reason + "\",\"loserId\":" + loserId + ",\"durationMs\":" + safeDurationMs + "}"
                    );
                    if (flaggedToday + 1 >= MAX_FLAGGED_PER_DAY) {
                        OpsAlertNotifier.notifySecurityAlert(
                                "PVP_WINTRADE",
                                "HIGH",
                                "Player #" + winnerId + " flagged " + (flaggedToday + 1) + " times today (" + reason + ")"
                        );
                    }
                }

                String note = sameIp ? "Trận cùng IP: +0 ELO."
                        : (flaggedToday >= MAX_FLAGGED_PER_DAY ? "Tạm khóa cộng ELO do nghi vấn dàn xếp."
                        : (pairToday >= 2 ? "Trận thứ " + (pairToday + 1) + " với cùng đối thủ: +0 ELO."
                        : (pairToday == 1 ? "Trận thứ 2 với cùng đối thủ: 50% ELO." : "OK")));

                notifyPlayer(winnerObj, "Đấu Trường Rank: Thắng (+" + winDelta + " ELO, hiện tại " + winNewElo + "). " + note);
                notifyPlayer(loserObj, "Đấu Trường Rank: Thua (" + loseDelta + " ELO, hiện tại " + loseNewElo + ").");

                return new MatchOutcome(true, suspicious, winDelta, loseDelta, winNewElo, loseNewElo, note);
            } catch (Exception txEx) {
                con.rollback();
                throw txEx;
            } finally {
                con.setAutoCommit(oldAutoCommit);
            }
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.recordMatchResultInternal error: " + e.getMessage() + "\n");
            return new MatchOutcome(false, false, 0, 0, 0, 0, "Lỗi hệ thống khi ghi nhận kết quả.");
        }
    }

    private int countPairMatchesSince(Connection con, int p1, int p2, long sinceMs) throws Exception {
        final String sql = "SELECT COUNT(*) FROM pvp_match_log "
                + "WHERE ((winner_id = ? AND loser_id = ?) OR (winner_id = ? AND loser_id = ?)) "
                + "AND created_at >= ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, p1);
            ps.setInt(2, p2);
            ps.setInt(3, p2);
            ps.setInt(4, p1);
            ps.setLong(5, sinceMs);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int countFlaggedMatchesSince(Connection con, int winnerId, long sinceMs) throws Exception {
        final String sql = "SELECT COUNT(*) FROM pvp_match_log "
                + "WHERE winner_id = ? AND flagged = 1 AND created_at >= ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, winnerId);
            ps.setLong(2, sinceMs);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // =========================================================================
    // Inactivity Decay (>= 1800 ELO, nghỉ > 7 ngày: -25 ELO / tuần)
    // =========================================================================
    public int applyInactivityDecay() {
        if (!isEnabled()) {
            return 0;
        }
        String seasonKey = currentSeasonKey();
        long cutoffMs = System.currentTimeMillis() - (DECAY_INACTIVE_DAYS * 24L * 60L * 60L * 1000L);
        final String sql = "UPDATE pvp_season_stats "
                + "SET elo = GREATEST(?, elo - ?), last_ranked_at = ? "
                + "WHERE season_key = ? AND elo >= ? AND last_ranked_at > 0 AND last_ranked_at < ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, DECAY_ELO_THRESHOLD);
            ps.setInt(2, DECAY_ELO_AMOUNT);
            ps.setLong(3, System.currentTimeMillis());
            ps.setString(4, seasonKey);
            ps.setInt(5, DECAY_ELO_THRESHOLD);
            ps.setLong(6, cutoffMs);
            return ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.applyInactivityDecay error: " + e.getMessage() + "\n");
            return 0;
        }
    }

    // =========================================================================
    // Thưởng Tuần & Tổng kết Mùa Giải qua RewardInboxDAO (S2b-safe)
    // =========================================================================
    public boolean claimWeeklyReward(Player player) {
        if (!isEnabled() || !isRealPlayer(player) || player.session == null) {
            return false;
        }
        int playerId = (int) player.id;
        int accountId = player.session.userId;
        if (accountId <= 0) {
            return false;
        }
        String seasonKey = currentSeasonKey();
        String weekKey = currentWeekKey();

        SeasonStats stats = getOrInitPlayerStatsById(seasonKey, playerId);
        if (stats == null) {
            return false;
        }
        if (stats.wins + stats.losses <= 0) {
            notifyPlayer(player, "Bạn cần đánh ít nhất 1 trận Ranked trong mùa để nhận thưởng tuần.");
            return false;
        }

        final String claimSql = "UPDATE pvp_season_stats SET claimed_weekly_key = ? "
                + "WHERE season_key = ? AND player_id = ? AND claimed_weekly_key <> ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(claimSql)) {
            ps.setString(1, weekKey);
            ps.setString(2, seasonKey);
            ps.setInt(3, playerId);
            ps.setString(4, weekKey);
            if (ps.executeUpdate() != 1) {
                notifyPlayer(player, "Bạn đã nhận thưởng tuần " + weekKey + " rồi.");
                return false;
            }
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.claimWeeklyReward error: " + e.getMessage() + "\n");
            return false;
        }

        int serverRank = getPlayerRank(seasonKey, playerId);
        RankTier tier = resolveTier(stats.elo, serverRank);
        Timestamp exp = Timestamp.from(Instant.now().plusMillis(REWARD_EXPIRE_MS));
        String refBase = "pvp_wk:" + weekKey + ":" + playerId;

        boolean okHonor = RewardInboxDAO.enqueueReward(accountId, playerId, "EVENT", refBase + ":honor",
                "Thưởng Rank Tuần " + weekKey + " (" + tier.displayName + " - Xu)",
                ITEM_HONOR_COIN, tier.weeklyHonor, null, 0L, tier.weeklyGem, 0, 0, exp);
        boolean okShard = RewardInboxDAO.enqueueReward(accountId, playerId, "EVENT", refBase + ":shard",
                "Thưởng Rank Tuần " + weekKey + " (" + tier.displayName + " - Mảnh)",
                ITEM_SHARD_HD, tier.weeklyShards, "[[30,0]]", 0L, 0, 0, 0, exp);
        if (!okHonor && !okShard) {
            revertWeeklyClaim(seasonKey, playerId, weekKey, stats.claimedWeeklyKey);
            Logger.error("SeasonalPvpService.claimWeeklyReward CRITICAL: both enqueues failed ref=" + refBase + "\n");
            notifyPlayer(player, "Lỗi gửi thưởng vào Hộp Thư, vui lòng thử lại sau!");
            return false;
        }
        if (!okHonor || !okShard) {
            Logger.error("SeasonalPvpService.claimWeeklyReward CRITICAL: partial enqueue ref=" + refBase
                    + " honor=" + okHonor + " shard=" + okShard + "\n");
        }

        notifyPlayer(player, "Đã gửi thưởng Rank tuần " + weekKey + " (" + tier.displayName + ") vào Hộp Thư.");
        return true;
    }

    private void revertWeeklyClaim(String seasonKey, int playerId, String currentWeekKey, String prevWeekKey) {
        final String sql = "UPDATE pvp_season_stats SET claimed_weekly_key = ? "
                + "WHERE season_key = ? AND player_id = ? AND claimed_weekly_key = ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, prevWeekKey != null ? prevWeekKey : "");
            ps.setString(2, seasonKey);
            ps.setInt(3, playerId);
            ps.setString(4, currentWeekKey);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.revertWeeklyClaim error: " + e.getMessage() + "\n");
        }
    }

    /**
     * Phát thưởng cuối mùa cho Top 100 người chơi chưa nhận ({@code claimed_season = 0}).
     * Chỉ dùng cho job đóng mùa / lệnh admin.
     */
    public int distributeSeasonRewards(String seasonKey) {
        if (!isEnabled() || seasonKey == null || seasonKey.trim().isEmpty()) {
            return 0;
        }
        String safeSeason = seasonKey.trim();
        int distributed = 0;
        Timestamp exp = Timestamp.from(Instant.now().plusMillis(REWARD_EXPIRE_MS));

        List<LeaderboardEntry> top = getTopLeaderboard(safeSeason, 100);
        for (LeaderboardEntry entry : top) {
            int accountId = lookupAccountId(entry.playerId);
            if (accountId <= 0) {
                continue;
            }
            if (!markSeasonClaimed(safeSeason, entry.playerId)) {
                continue;
            }
            int bonusGem = entry.rank <= 3 ? 500 : (entry.rank <= 10 ? 300 : (entry.rank <= 50 ? 150 : 80));
            String ref = "pvp_s:" + safeSeason + ":" + entry.playerId;
            String title = "Thưởng Mùa Giải PvP " + safeSeason + " (Hạng #" + entry.rank + " - " + entry.tier.displayName + ")";
            if (entry.tier.badgeId > 0) {
                title += " [Huy hiệu #" + entry.tier.badgeId + "]";
            }
            boolean ok = RewardInboxDAO.enqueueReward(accountId, entry.playerId, "EVENT", ref,
                    title, ITEM_HONOR_COIN, entry.tier.weeklyHonor * 2, null, 0L, bonusGem, 0, 0, exp);
            if (!ok) {
                revertSeasonClaimed(safeSeason, entry.playerId);
                Logger.error("SeasonalPvpService.distributeSeasonRewards CRITICAL: enqueue failed ref=" + ref + "\n");
                continue;
            }
            distributed++;
        }
        return distributed;
    }

    private void revertSeasonClaimed(String seasonKey, int playerId) {
        final String sql = "UPDATE pvp_season_stats SET claimed_season = 0 "
                + "WHERE season_key = ? AND player_id = ? AND claimed_season = 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, playerId);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.revertSeasonClaimed error: " + e.getMessage() + "\n");
        }
    }

    private boolean markSeasonClaimed(String seasonKey, int playerId) {
        final String sql = "UPDATE pvp_season_stats SET claimed_season = 1 "
                + "WHERE season_key = ? AND player_id = ? AND claimed_season = 0";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, playerId);
            return ps.executeUpdate() == 1;
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.markSeasonClaimed error: " + e.getMessage() + "\n");
            return false;
        }
    }

    // =========================================================================
    // Bảng xếp hạng
    // =========================================================================
    public List<LeaderboardEntry> getTopLeaderboard(String seasonKey, int limit) {
        List<LeaderboardEntry> list = new ArrayList<>();
        if (seasonKey == null || seasonKey.isEmpty()) {
            return list;
        }
        int safeLimit = Math.max(1, Math.min(100, limit));
        final String sql = "SELECT player_id, elo, peak_elo, wins, losses "
                + "FROM pvp_season_stats WHERE season_key = ? AND player_id > 0 "
                + "ORDER BY elo DESC, wins DESC, last_ranked_at ASC LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, seasonKey);
            ps.setInt(2, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    int elo = rs.getInt("elo");
                    list.add(new LeaderboardEntry(
                            rank,
                            rs.getInt("player_id"),
                            elo,
                            rs.getInt("peak_elo"),
                            rs.getInt("wins"),
                            rs.getInt("losses"),
                            resolveTier(elo, rank)
                    ));
                    rank++;
                }
            }
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.getTopLeaderboard error: " + e.getMessage() + "\n");
        }
        return list;
    }

    public int getPlayerRank(String seasonKey, int playerId) {
        final String sql = "SELECT COUNT(*) + 1 FROM pvp_season_stats s "
                + "JOIN pvp_season_stats me ON me.season_key = s.season_key AND me.player_id = ? "
                + "WHERE s.season_key = ? AND s.player_id > 0 AND s.elo > me.elo";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            ps.setString(2, seasonKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.getPlayerRank error: " + e.getMessage() + "\n");
            return 0;
        }
    }

    // =========================================================================
    // Utilities
    // =========================================================================
    private int lookupAccountId(int playerId) {
        Player online = Client.gI().getPlayer(playerId);
        if (online != null && online.session != null && online.session.userId > 0) {
            return online.session.userId;
        }
        final String sql = "SELECT account_id FROM player WHERE id = ? LIMIT 1";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("account_id") : -1;
            }
        } catch (Exception e) {
            Logger.error("SeasonalPvpService.lookupAccountId error: " + e.getMessage() + "\n");
            return -1;
        }
    }

    private static boolean isRealPlayer(Player player) {
        return player != null && player.isPl() && !player.isBot && !player.isBoss && player.id > 0;
    }

    private static String extractIp(Player player) {
        if (player == null || player.session == null || player.session.ipAddress == null) {
            return "";
        }
        return player.session.ipAddress.trim();
    }

    private static boolean isSameDay(Date sqlDate, LocalDate today) {
        return sqlDate != null && sqlDate.toLocalDate().equals(today);
    }

    private static void notifyPlayer(Player player, String msg) {
        if (player != null && !player.isBot && msg != null && !msg.isEmpty()) {
            Service.gI().sendThongBao(player, msg);
        }
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
