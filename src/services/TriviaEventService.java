package services;

import database.RewardInboxDAO;
import event.EventManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.DayOfWeek;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import map.Zone;
import player.Player;
import server.DBConnecter;
import server.ServerNotify;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;

/**
 * Minigame Xã Hội Phi Cờ Bạc (Zero-Gambling Social Events):
 * 1) Đố Vui Vũ Trụ (Solo Quiz — 19:30 T2/T4/T6),
 * 2) Guild Trivia (Đấu Trí Bang Hội — 20:00 T7, cap top 5 thành viên/bang),
 * 3) Câu Cá Nhóm tại Đảo Kamê (map 5, 18:00-19:00) & Săn Kho Báu Co-Op (2-5 người).
 *
 * <p>Toàn bộ điểm vào được bảo vệ bởi cờ {@link EventManager#FEATURE_TRIVIA_EVENT} (mặc định {@code false}).
 * Khớp schema {@code trivia_questions}, {@code trivia_session_results} (Spec 05 §5.3).
 */
public class TriviaEventService {

    private static TriviaEventService instance;

    public static TriviaEventService gI() {
        if (instance == null) {
            instance = new TriviaEventService();
        }
        return instance;
    }

    public static final String MODE_SOLO = "SOLO";
    public static final String MODE_GUILD = "GUILD";

    public static final int QUESTIONS_PER_SESSION = 10;
    public static final int SECONDS_PER_QUESTION = 20;
    public static final int GUILD_TOP_MEMBERS_CAP = 5;
    public static final int SOLO_TOP_BONUS_RANK = 5;

    // Map 5 (Đảo Kamê) cho Câu Cá Nhóm
    public static final int FISHING_MAP_ID = 5;
    public static final int FISHING_MAX_NEARBY_BONUS = 5; // tối đa +50% (6 người)
    public static final long FISHING_CONFIRM_WINDOW_MS = 10_000L;

    // Items Spec 05 (icons 14451-14454, 14456, 15656-15657)
    public static final short ITEM_CHEST_BRONZE = 1968;
    public static final short ITEM_CHEST_SILVER = 1969;
    public static final short ITEM_FISHING_BAIT = 1974;      // icon 14451
    public static final short ITEM_SCHOLAR_TICKET = 1975;    // icon 14452
    public static final short ITEM_TREASURE_MAP = 1976;      // icon 14453
    public static final short ITEM_CODEX_COIN = 1977;        // icon 14454
    public static final short ITEM_FREE_INTRINSIC = 1979;    // icon 14456

    // Badges Spec 05
    public static final int BADGE_SCHOLAR = 33;              // idEffect=252
    public static final int BADGE_FISHING_KING = 34;         // idEffect=254

    // Trạng thái quiz runtime
    private final AtomicBoolean sessionActive = new AtomicBoolean(false);
    private final AtomicLong currentSessionId = new AtomicLong(0L);
    private final AtomicInteger currentQuestionIdx = new AtomicInteger(-1);
    private volatile String activeMode = MODE_SOLO;
    private volatile List<TriviaQuestion> sessionQuestions = Collections.emptyList();
    private volatile long questionStartedAtMs = 0L;

    private final ConcurrentHashMap<Long, PlayerQuizScore> soloScores = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Integer> answeredCurrentQ = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, PendingBite> pendingBites = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Integer> fishingCompletions = new ConcurrentHashMap<>();

    private final ScheduledExecutorService scheduler;

    private static final TriviaQuestion[] FALLBACK_QUESTIONS = {
        new TriviaQuestion(1, "LORE", "Bảy Viên Ngọc Rồng Trái Đất gọi ra vị rồng thần nào?", "Shenron", "Porunga", "Toronbo", "Super Shenron", 0),
        new TriviaQuestion(2, "LORE", "Hành tinh quê hương của tộc Xayda tên là gì?", "Namek", "Vegeta", "Yardrat", "Cereal", 1),
        new TriviaQuestion(3, "GAME_MECH", "Vật phẩm giúp hồi phục Oxy ở Map 197 là gì?", "Bình Oxy", "Đậu thần", "Bùa bảo vệ", "Cỏ 4 lá", 0),
        new TriviaQuestion(4, "GAME_MECH", "Tối đa mỗi bang được tính điểm bởi bao nhiêu thành viên ở Guild Trivia?", "3", "5", "10", "Không giới hạn", 1),
        new TriviaQuestion(5, "LORE", "Ai là sư phụ dạy chiêu Kamehameha cho Son Goku?", "Thần Mèo Karin", "Quy Lão Kamê", "Vũ Trụ Bắc", "Whis", 1),
        new TriviaQuestion(6, "GAME_MECH", "Đảo Kamê thuộc Map ID bao nhiêu?", "0", "5", "7", "14", 1),
        new TriviaQuestion(7, "LORE", "Tên hợp thể dùng bông tai Porata của Goku và Vegeta?", "Gogeta", "Vegito", "Gotenks", "Kefla", 1),
        new TriviaQuestion(8, "GAME_MECH", "Đại Chiến Liên Khu mở vào khung giờ nào (UTC+7)?", "12:00-12:30", "18:00-18:30", "20:30-21:00", "22:00-22:30", 2),
        new TriviaQuestion(9, "LORE", "Cấp độ biến hình có tóc màu bạc của Son Goku là gì?", "SSJ Blue", "Ultra Instinct", "SSJ4", "Kaioken", 1),
        new TriviaQuestion(10, "GAME_MECH", "Mỗi người đứng gần khi Câu Cá Nhóm cộng thêm bao nhiêu % tỷ lệ cá hiếm?", "5%", "10%", "15%", "20%", 1)
    };

    private TriviaEventService() {
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "trivia-event-scheduler");
            t.setDaemon(true);
            return t;
        });
        this.scheduler.scheduleAtFixedRate(this::onTickSafe, 1000L, 1000L, TimeUnit.MILLISECONDS);
    }

    public boolean isEnabled() {
        return EventManager.FEATURE_TRIVIA_EVENT;
    }

    public boolean isSessionActive() {
        return sessionActive.get() && isEnabled();
    }

    // =========================================================================
    // DTOs
    // =========================================================================
    public static final class TriviaQuestion {
        public final int id;
        public final String category;
        public final String question;
        public final String[] options;
        public final int correctOpt; // 0..3

        TriviaQuestion(int id, String category, String question,
                String optA, String optB, String optC, String optD, int correctOpt) {
            this.id = id;
            this.category = category;
            this.question = question;
            this.options = new String[]{optA, optB, optC, optD};
            this.correctOpt = Math.max(0, Math.min(3, correctOpt));
        }
    }

    private static final class PlayerQuizScore {
        final long playerId;
        final int accountId;
        final int clanId;
        int correctCount;
        int score;
        long totalAnswerMs;

        PlayerQuizScore(long playerId, int accountId, int clanId) {
            this.playerId = playerId;
            this.accountId = accountId;
            this.clanId = clanId;
        }
    }

    private static final class PendingBite {
        final long playerId;
        final int nearbyPlayers;
        final long expiresAtMs;

        PendingBite(long playerId, int nearbyPlayers, long expiresAtMs) {
            this.playerId = playerId;
            this.nearbyPlayers = nearbyPlayers;
            this.expiresAtMs = expiresAtMs;
        }
    }

    // =========================================================================
    // 1. Đố Vui Vũ Trụ (SOLO) & Guild Trivia (GUILD)
    // =========================================================================
    public synchronized boolean startQuizSession(String mode) {
        if (!isEnabled() || sessionActive.get()) {
            return false;
        }
        String safeMode = MODE_GUILD.equalsIgnoreCase(mode) ? MODE_GUILD : MODE_SOLO;
        List<TriviaQuestion> loaded = loadQuestions(safeMode, QUESTIONS_PER_SESSION);
        if (loaded.isEmpty()) {
            Collections.addAll(loaded, FALLBACK_QUESTIONS);
        }
        Collections.shuffle(loaded);
        if (loaded.size() > QUESTIONS_PER_SESSION) {
            loaded = new ArrayList<>(loaded.subList(0, QUESTIONS_PER_SESSION));
        }

        this.activeMode = safeMode;
        this.sessionQuestions = loaded;
        this.currentSessionId.set(System.currentTimeMillis());
        this.soloScores.clear();
        this.answeredCurrentQ.clear();
        this.currentQuestionIdx.set(-1);
        this.sessionActive.set(true);

        advanceQuestion();
        return true;
    }

    private void advanceQuestion() {
        int next = currentQuestionIdx.incrementAndGet();
        List<TriviaQuestion> qs = sessionQuestions;
        if (next >= qs.size()) {
            finishQuizSession();
            return;
        }
        answeredCurrentQ.clear();
        questionStartedAtMs = System.currentTimeMillis();
        TriviaQuestion q = qs.get(next);
        String label = MODE_GUILD.equals(activeMode) ? "[GUILD TRIVIA]" : "[ĐỐ VUI VŨ TRỤ]";
        ServerNotify.gI().notify(label + " Câu " + (next + 1) + "/" + qs.size() + ": " + q.question
                + " | A: " + q.options[0] + " | B: " + q.options[1]
                + " | C: " + q.options[2] + " | D: " + q.options[3]
                + " (20s)");
    }

    /**
     * Nộp đáp án cho câu hỏi hiện tại.
     *
     * @param optionIndex 0=A, 1=B, 2=C, 3=D (hoặc gọi helper từ chat 1..4 truyền optionIndex-1)
     */
    public boolean submitAnswer(Player player, int optionIndex) {
        if (!isSessionActive() || player == null || !player.isPl() || player.session == null) {
            return false;
        }
        if (optionIndex < 0 || optionIndex > 3) {
            return false;
        }
        int idx = currentQuestionIdx.get();
        List<TriviaQuestion> qs = sessionQuestions;
        if (idx < 0 || idx >= qs.size()) {
            return false;
        }
        if (answeredCurrentQ.putIfAbsent(player.id, optionIndex) != null) {
            Service.gI().sendThongBao(player, "Bạn đã trả lời câu hỏi này rồi.");
            return false;
        }

        TriviaQuestion q = qs.get(idx);
        long elapsedMs = Math.max(0L, System.currentTimeMillis() - questionStartedAtMs);
        int clanId = player.clan != null ? player.clan.id : -1;
        PlayerQuizScore st = soloScores.computeIfAbsent(
                player.id,
                id -> new PlayerQuizScore(id, player.session.userId, clanId)
        );

        if (optionIndex == q.correctOpt) {
            int speedBonus = (int) Math.max(10L, (SECONDS_PER_QUESTION * 1000L - elapsedMs) / 200L);
            st.correctCount++;
            st.score += 100 + speedBonus;
            st.totalAnswerMs += elapsedMs;

            Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
            RewardInboxDAO.enqueueReward(
                    player.session.userId, pid, "EVENT",
                    "TRIVIA_Q_" + currentSessionId.get() + "_" + idx + "_" + player.id,
                    "Đúng câu hỏi Đố Vui Vũ Trụ",
                    ITEM_SCHOLAR_TICKET, 1, "[[30,1]]",
                    0L, 0, 0, 0, null
            );
            Service.gI().sendThongBao(player, "Chính xác! +1 Vé Học Giả Vũ Trụ (đã gửi Hộp Thư).");
            return true;
        }
        Service.gI().sendThongBao(player, "Tiếc quá! Đáp án đúng là: " + (char) ('A' + q.correctOpt));
        return false;
    }

    private synchronized void finishQuizSession() {
        if (!sessionActive.getAndSet(false)) {
            return;
        }
        long sessionId = currentSessionId.get();
        String mode = activeMode;
        List<PlayerQuizScore> all = new ArrayList<>(soloScores.values());
        all.sort(Comparator.comparingInt((PlayerQuizScore s) -> s.score).reversed()
                .thenComparingLong(s -> s.totalAnswerMs));

        if (MODE_GUILD.equals(mode)) {
            settleGuildTrivia(sessionId, all);
        } else {
            settleSoloTrivia(sessionId, all);
        }
    }

    private void settleSoloTrivia(long sessionId, List<PlayerQuizScore> ranked) {
        for (int i = 0; i < ranked.size(); i++) {
            PlayerQuizScore s = ranked.get(i);
            persistSessionResult(sessionId, MODE_SOLO, s.playerId, s.correctCount, s.score);
            if (i < SOLO_TOP_BONUS_RANK && s.correctCount > 0) {
                Integer pid = (s.playerId > 0L && s.playerId <= Integer.MAX_VALUE) ? (int) s.playerId : null;
                RewardInboxDAO.enqueueReward(
                        s.accountId, pid, "EVENT",
                        "TRIVIA_TOP_" + sessionId + "_" + s.playerId,
                        "Top " + (i + 1) + " Đố Vui Vũ Trụ",
                        ITEM_SCHOLAR_TICKET, 3, "[[30,1]]",
                        0L, 0, 0, 0, null
                );
            }
        }
        ServerNotify.gI().notify("[ĐỐ VUI VŨ TRỤ] Kết thúc! Top 5 học giả nhanh nhất nhận thêm +3 Vé Học Giả Vũ Trụ.");
    }

    private void settleGuildTrivia(long sessionId, List<PlayerQuizScore> ranked) {
        Map<Integer, List<PlayerQuizScore>> byClan = new HashMap<>();
        for (PlayerQuizScore s : ranked) {
            if (s.clanId > 0 && s.score > 0) {
                byClan.computeIfAbsent(s.clanId, k -> new ArrayList<>()).add(s);
            }
        }
        List<int[]> clanTotals = new ArrayList<>();
        for (Map.Entry<Integer, List<PlayerQuizScore>> e : byClan.entrySet()) {
            List<PlayerQuizScore> members = e.getValue();
            members.sort(Comparator.comparingInt((PlayerQuizScore s) -> s.score).reversed());
            int cap = Math.min(GUILD_TOP_MEMBERS_CAP, members.size());
            int totalScore = 0;
            int totalCorrect = 0;
            for (int i = 0; i < cap; i++) {
                totalScore += members.get(i).score;
                totalCorrect += members.get(i).correctCount;
            }
            clanTotals.add(new int[]{e.getKey(), totalCorrect, totalScore});
        }
        clanTotals.sort((a, b) -> Integer.compare(b[2], a[2]));

        int topLimit = Math.min(3, clanTotals.size());
        for (int i = 0; i < clanTotals.size(); i++) {
            int[] row = clanTotals.get(i);
            persistSessionResult(sessionId, MODE_GUILD, row[0], row[1], row[2]);
            if (i < topLimit) {
                short chestId = i == 0 ? ITEM_CHEST_SILVER : ITEM_CHEST_BRONZE;
                List<PlayerQuizScore> members = byClan.get(row[0]);
                if (members != null) {
                    int cap = Math.min(GUILD_TOP_MEMBERS_CAP, members.size());
                    for (int m = 0; m < cap; m++) {
                        PlayerQuizScore ms = members.get(m);
                        Integer pid = (ms.playerId > 0L && ms.playerId <= Integer.MAX_VALUE) ? (int) ms.playerId : null;
                        RewardInboxDAO.enqueueReward(
                                ms.accountId, pid, "EVENT",
                                "GTRIVIA_" + sessionId + "_" + row[0] + "_" + ms.playerId,
                                "Top " + (i + 1) + " Guild Trivia",
                                chestId, 1, "[[30,1]]",
                                0L, 0, 0, 0, null
                        );
                    }
                }
            }
        }
        ServerNotify.gI().notify("[GUILD TRIVIA] Kết thúc! Top 3 Bang Hội (tính top 5 thành viên/bang) đã nhận quà Hộp Thư.");
    }

    /**
     * Đổi Vé Học Giả Vũ Trụ (1975) lấy quà lành mạnh.
     *
     * @param choice 1 = 5 Vé -> 10 Xu Codex (1977), 2 = 10 Vé -> 1 Vé Đổi Nội Tại (1979), 3 = 3 Vé -> 30 Ngọc khóa
     */
    public boolean exchangeScholarTickets(Player player, int choice) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null || player.inventory == null) {
            return false;
        }
        int cost;
        int rewardItem;
        int rewardQty;
        int rewardGem = 0;
        String label;
        switch (choice) {
            case 1:
                cost = 5;
                rewardItem = ITEM_CODEX_COIN;
                rewardQty = 10;
                label = "10 Xu Sưu Tập Codex";
                break;
            case 2:
                cost = 10;
                rewardItem = ITEM_FREE_INTRINSIC;
                rewardQty = 1;
                label = "1 Vé Đổi Nội Tại Miễn Phí";
                break;
            case 3:
                cost = 3;
                rewardItem = -1;
                rewardQty = 0;
                rewardGem = 30;
                label = "30 Ngọc";
                break;
            default:
                return false;
        }
        List<Item.ItemOption> savedTicketOpts;
        synchronized (player.inventory) {
            Item ticket = InventoryService.gI().findItemBag(player, ITEM_SCHOLAR_TICKET);
            if (ticket == null || ticket.quantity < cost) {
                Service.gI().sendThongBao(player, "Cần " + cost + " Vé Học Giả Vũ Trụ (1975).");
                return false;
            }
            savedTicketOpts = snapshotItemOptions(ticket);
            InventoryService.gI().subQuantityItemsBag(player, ticket, cost);
            InventoryService.gI().sendItemBags(player);
        }
        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
        String refKey = "SCHOLAR_EX_" + player.id + "_" + choice + "_" + System.nanoTime();
        boolean enqueued = RewardInboxDAO.enqueueReward(
                player.session.userId, pid, "EVENT", refKey,
                "Đổi Vé Học Giả: " + label,
                rewardItem, rewardQty, rewardItem >= 0 ? "[[30,1]]" : null,
                0L, rewardGem, 0, 0, null
        );
        if (!enqueued) {
            boolean refunded = refundItemWithFallback(player, ITEM_SCHOLAR_TICKET, cost, savedTicketOpts,
                    "Hoàn trả Vé Học Giả Vũ Trụ", "SCHOLAR_REFUND:" + player.id + ":" + System.nanoTime());
            Service.gI().sendThongBao(player, refunded
                    ? "Lỗi gửi quà vào Hộp Thư, đã hoàn lại " + cost + " Vé Học Giả (túi hoặc Hộp Thư)."
                    : "Lỗi gửi quà đổi Vé Học Giả, vui lòng liên hệ Admin!");
            return false;
        }
        Service.gI().sendThongBao(player, "Đã đổi thành công " + label + " (vào Hộp Thư)!");
        return true;
    }

    // =========================================================================
    // 2. Câu Cá Nhóm (map 5, 18:00-19:00) & Săn Kho Báu Co-Op (2-5 người)
    // =========================================================================
    public boolean startFishingCast(Player player) {
        if (!isEnabled() || player == null || !player.isPl() || player.zone == null || player.inventory == null) {
            return false;
        }
        if (player.zone.map == null || player.zone.map.mapId != FISHING_MAP_ID) {
            Service.gI().sendThongBao(player, "Hãy ra bờ biển Đảo Kamê (Map 5) để câu cá nhóm!");
            return false;
        }
        synchronized (player.inventory) {
            Item bait = InventoryService.gI().findItemBag(player, ITEM_FISHING_BAIT);
            if (bait == null || bait.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn cần 1 Mồi Câu Vũ Trụ (1974).");
                return false;
            }
            InventoryService.gI().subQuantityItemsBag(player, bait, 1);
            InventoryService.gI().sendItemBags(player);
        }
        int nearby = countNearbyPlayers(player.zone, player.id);
        long nowMs = System.currentTimeMillis();
        pendingBites.put(player.id, new PendingBite(player.id, nearby, nowMs + FISHING_CONFIRM_WINDOW_MS));
        int bonusPct = Math.min(FISHING_MAX_NEARBY_BONUS, nearby) * 10;
        Service.gI().sendThongBao(player, "Cá đang cắn câu! Bấm xác nhận trong 10s (buff nhóm: +" + bonusPct + "% cá hiếm).");
        return true;
    }

    public boolean confirmFishingReel(Player player) {
        if (!isEnabled() || player == null || !player.isPl() || player.session == null) {
            return false;
        }
        PendingBite bite = pendingBites.remove(player.id);
        if (bite == null) {
            Service.gI().sendThongBao(player, "Chưa có cá cắn câu.");
            return false;
        }
        if (System.currentTimeMillis() > bite.expiresAtMs) {
            Service.gI().sendThongBao(player, "Quá 10s — cá đã thoát! (Chống AFK)");
            return false;
        }
        int bonusPct = Math.min(FISHING_MAX_NEARBY_BONUS, bite.nearbyPlayers) * 10;
        int rareChance = 15 + bonusPct; // base 15% + max 50% = 65%
        boolean isRare = Util.isTrue(rareChance, 100);
        int coinQty = isRare ? 5 : 2;
        int gem = isRare ? 15 : 0;

        Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
        String fishRef = "FISH_" + player.id + "_" + System.nanoTime();
        boolean enqueued = RewardInboxDAO.enqueueReward(
                player.session.userId, pid, "EVENT",
                fishRef,
                isRare ? "Câu được Cá Vũ Trụ Hiếm!" : "Câu được Cá Biển Đảo Kamê",
                ITEM_CODEX_COIN, coinQty, "[[30,1]]",
                0L, gem, 0, 0, null
        );
        if (!enqueued) {
            pendingBites.put(player.id, bite);
            Logger.error("[TriviaEventService] enqueue fishing reward failed player=" + player.id
                    + " ref=" + fishRef + "\n");
            Service.gI().sendThongBao(player, "Lỗi gửi quà câu cá vào Hộp Thư, vui lòng thử lại!");
            return false;
        }
        int total = fishingCompletions.merge(player.id, 1, Integer::sum);
        Service.gI().sendThongBao(player, (isRare ? "Cá hiếm! " : "Trúng cá! ")
                + "+" + coinQty + " Xu Codex" + (gem > 0 ? " + " + gem + " Ngọc" : "")
                + " (phiên thứ " + total + ").");
        return true;
    }

    public boolean openCoopTreasureChest(Player leader, List<Player> party) {
        if (!isEnabled() || leader == null || !leader.isPl() || leader.inventory == null || party == null) {
            return false;
        }
        if (party.size() < 2 || party.size() > 5) {
            Service.gI().sendThongBao(leader, "Săn Kho Báu Co-Op yêu cầu nhóm 2–5 người!");
            return false;
        }
        int validRecipients = 0;
        for (Player m : party) {
            if (m != null && m.isPl() && m.session != null) {
                validRecipients++;
            }
        }
        if (validRecipients == 0) {
            Service.gI().sendThongBao(leader, "Không có thành viên hợp lệ trong nhóm để nhận thưởng!");
            return false;
        }
        List<Item.ItemOption> savedMapOpts;
        synchronized (leader.inventory) {
            Item mapItem = InventoryService.gI().findItemBag(leader, ITEM_TREASURE_MAP);
            if (mapItem == null || mapItem.quantity < 1) {
                Service.gI().sendThongBao(leader, "Cần 1 Bản Đồ Kho Báu Co-Op (1976).");
                return false;
            }
            savedMapOpts = snapshotItemOptions(mapItem);
            InventoryService.gI().subQuantityItemsBag(leader, mapItem, 1);
            InventoryService.gI().sendItemBags(leader);
        }
        long batchId = System.nanoTime();
        int sent = 0;
        List<Player> failedMembers = new ArrayList<>();
        for (Player m : party) {
            if (m == null || !m.isPl() || m.session == null) {
                continue;
            }
            Integer pid = (m.id > 0L && m.id <= Integer.MAX_VALUE) ? (int) m.id : null;
            String refKey = "COOP_TR_" + batchId + "_" + m.id;
            boolean ok = RewardInboxDAO.enqueueReward(
                    m.session.userId, pid, "EVENT",
                    refKey,
                    "Kho Báu Co-Op (" + party.size() + " người)",
                    ITEM_CODEX_COIN, 8, "[[30,1]]",
                    10_000_000L, 10, 0, 0, null
            );
            if (ok) {
                Service.gI().sendThongBao(m, "Mở Rương Kho Báu Co-Op thành công! Quà đã vào Hộp Thư.");
                sent++;
            } else {
                failedMembers.add(m);
                Logger.error("[TriviaEventService] enqueue coop treasure failed member=" + m.id
                        + " ref=" + refKey + "\n");
            }
        }
        if (sent == 0) {
            boolean refunded = refundItemWithFallback(leader, ITEM_TREASURE_MAP, 1, savedMapOpts,
                    "Hoàn trả Bản Đồ Kho Báu Co-Op", "COOP_TR_REFUND:" + batchId + ":" + leader.id);
            Service.gI().sendThongBao(leader, refunded
                    ? "Lỗi gửi quà Kho Báu Co-Op vào Hộp Thư, đã hoàn lại Bản Đồ (túi hoặc Hộp Thư)."
                    : "Lỗi gửi quà Kho Báu Co-Op, vui lòng liên hệ Admin!");
        } else if (sent < validRecipients) {
            for (Player m : failedMembers) {
                String refKey = "COOP_TR_" + batchId + "_" + m.id;
                Service.gI().sendThongBao(m, "Lỗi gửi quà Kho Báu Co-Op vào Hộp Thư, vui lòng liên hệ Admin (mã: " + refKey + ").");
            }
            Service.gI().sendThongBao(leader, "Kho Báu Co-Op hoàn tất một phần (" + sent + "/" + validRecipients
                    + " thành viên). Các thành viên bị lỗi đã được thông báo mã hỗ trợ.");
        }
        return sent > 0;
    }

    private static List<Item.ItemOption> snapshotItemOptions(Item item) {
        List<Item.ItemOption> saved = new ArrayList<>();
        if (item != null && item.itemOptions != null) {
            for (Item.ItemOption opt : item.itemOptions) {
                if (opt != null && opt.optionTemplate != null) {
                    saved.add(new Item.ItemOption(opt.optionTemplate.id, opt.param));
                }
            }
        }
        return saved;
    }

    private static String toOptionsJson(List<Item.ItemOption> opts) {
        if (opts == null || opts.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Item.ItemOption opt : opts) {
            if (opt == null || opt.optionTemplate == null) {
                continue;
            }
            if (!first) {
                sb.append(",");
            }
            sb.append("[").append(opt.optionTemplate.id).append(",").append(opt.param).append("]");
            first = false;
        }
        sb.append("]");
        return first ? null : sb.toString();
    }

    private static boolean refundItemWithFallback(Player player, int itemId, int qty,
            List<Item.ItemOption> savedOpts, String inboxTitle, String refKey) {
        if (player == null || qty <= 0) {
            return true;
        }
        boolean refunded = false;
        Item refund = ItemService.gI().createNewItem((short) itemId, qty);
        if (refund != null) {
            if (savedOpts != null && !savedOpts.isEmpty()) {
                refund.itemOptions.addAll(savedOpts);
                refund.content = refund.getContent();
                refund.info = refund.getInfo();
            }
            synchronized (player.inventory) {
                refunded = InventoryService.gI().addItemBag(player, refund);
                if (refunded) {
                    InventoryService.gI().sendItemBags(player);
                }
            }
        }
        if (!refunded && player.session != null && player.session.userId > 0) {
            Integer pid = (player.id > 0L && player.id <= Integer.MAX_VALUE) ? (int) player.id : null;
            refunded = RewardInboxDAO.enqueueReward(
                    player.session.userId, pid, "EVENT", refKey,
                    inboxTitle, itemId, qty, toOptionsJson(savedOpts),
                    0L, 0, 0, 0, null);
            if (refunded) {
                Logger.warning("[TriviaEventService] refund bag full -> queued inbox player="
                        + player.id + " itemId=" + itemId + " qty=" + qty + " ref=" + refKey + "\n");
            }
        }
        if (!refunded) {
            Logger.error("[TriviaEventService] CRITICAL: refund & inbox fallback failed player="
                    + player.id + " itemId=" + itemId + " qty=" + qty + " ref=" + refKey + "\n");
        }
        return refunded;
    }

    // =========================================================================
    // Scheduler & DB Helpers
    // =========================================================================
    private void onTickSafe() {
        try {
            if (!isEnabled()) {
                return;
            }
            long nowMs = System.currentTimeMillis();
            if (sessionActive.get()) {
                if ((nowMs - questionStartedAtMs) >= (SECONDS_PER_QUESTION * 1000L)) {
                    advanceQuestion();
                }
                return;
            }
            // Kiểm tra lịch mở tự động (UTC+7): T2/T4/T6 19:30 SOLO; T7 20:00 GUILD
            ZonedDateTime now = ZonedDateTime.now(TimeUtil.VIETNAM_ZONE);
            DayOfWeek dow = now.getDayOfWeek();
            if (now.getSecond() == 0) {
                if ((dow == DayOfWeek.MONDAY || dow == DayOfWeek.WEDNESDAY || dow == DayOfWeek.FRIDAY)
                        && now.getHour() == 19 && now.getMinute() == 30) {
                    startQuizSession(MODE_SOLO);
                } else if (dow == DayOfWeek.SATURDAY && now.getHour() == 20 && now.getMinute() == 0) {
                    startQuizSession(MODE_GUILD);
                }
            }
        } catch (Exception e) {
            Logger.error("TriviaEventService.onTickSafe error: " + e.getMessage() + "\n");
        }
    }

    private List<TriviaQuestion> loadQuestions(String mode, int limit) {
        List<TriviaQuestion> list = new ArrayList<>();
        final String sql = MODE_GUILD.equals(mode)
                ? "SELECT id, category, question, opt_a, opt_b, opt_c, opt_d, correct_opt FROM trivia_questions WHERE enabled = 1 ORDER BY RAND() LIMIT ?"
                : "SELECT id, category, question, opt_a, opt_b, opt_c, opt_d, correct_opt FROM trivia_questions WHERE enabled = 1 AND category IN ('LORE','GAME_MECH') ORDER BY RAND() LIMIT ?";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new TriviaQuestion(
                            rs.getInt("id"),
                            rs.getString("category"),
                            rs.getString("question"),
                            rs.getString("opt_a"),
                            rs.getString("opt_b"),
                            rs.getString("opt_c"),
                            rs.getString("opt_d"),
                            rs.getInt("correct_opt")
                    ));
                }
            }
        } catch (Exception e) {
            Logger.warning("TriviaEventService.loadQuestions fallback: " + e.getMessage() + "\n");
        }
        return list;
    }

    private void persistSessionResult(long sessionId, String mode, long participantId, int correctCount, int score) {
        final String sql = "INSERT INTO trivia_session_results "
                + "(session_id, mode, participant_id, correct_count, score) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE correct_count = VALUES(correct_count), score = VALUES(score)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, sessionId);
            ps.setString(2, MODE_GUILD.equals(mode) ? MODE_GUILD : MODE_SOLO);
            ps.setLong(3, participantId);
            ps.setInt(4, Math.max(0, Math.min(Short.MAX_VALUE, correctCount)));
            ps.setInt(5, Math.max(0, score));
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.error("TriviaEventService.persistSessionResult error: " + e.getMessage() + "\n");
        }
    }

    private static int countNearbyPlayers(Zone zone, long excludePlayerId) {
        if (zone == null || zone.players == null) {
            return 0;
        }
        int count = 0;
        for (Player p : new ArrayList<>(zone.players)) {
            if (p != null && p.isPl() && p.id != excludePlayerId) {
                count++;
            }
        }
        return count;
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
