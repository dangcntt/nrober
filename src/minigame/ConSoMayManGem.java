package minigame;

import database.RewardInboxDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import player.Player;
import server.Client;
import server.DBConnecter;
import services.Service;
import utils.Logger;
import utils.Util;

/**
 *
 * @author By beardev
 */
public class ConSoMayManGem implements Runnable {

    public long second = 50;
    public long currlast = System.currentTimeMillis();
    public long rewardAmount = 450;
    public long cost = 5;
    public long min = 0;
    public long max = 99;
    public volatile long result = 0;
    public long result_next = Util.nextInt((int) min, (int) max);
    public volatile String result_name;

    private static final int MAX_HISTORY_RESULTS = 50;

    public List<ConSoMayManData> players = new ArrayList<>();
    public List<Long> dataKQ_CSMM = new CopyOnWriteArrayList<>();
    private final Object roundLock = new Object();
    private volatile List<ConSoMayManData> lastRoundSnapshot = new ArrayList<>();

    private static volatile ConSoMayManGem instance;
    private volatile boolean inBettingPhase = true;

    private ConSoMayManGem() {
    }

    public static ConSoMayManGem gI() {
        ConSoMayManGem local = instance;
        if (local == null) {
            synchronized (ConSoMayManGem.class) {
                local = instance;
                if (local == null) {
                    local = new ConSoMayManGem();
                    instance = local;
                }
            }
        }
        return local;
    }

    @Override
    public void run() {
        while (true) {
            try {
                if (inBettingPhase) {
                    if (second > 0) {
                        second--;
                    } else {
                        inBettingPhase = false;
                        currlast = System.currentTimeMillis();
                    }
                } else {
                    if ((System.currentTimeMillis() - currlast) >= 10000) {
                        ResetGame((int) result_next);
                        result_next = Util.nextInt((int) min, (int) max);
                        second = 50;
                        currlast = System.currentTimeMillis();
                        inBettingPhase = true;
                    }
                }
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void newData(Player player, int point) {
        if (player == null || player.inventory == null) {
            return;
        }
        if (point < this.min || point > this.max) {
            Service.gI().sendThongBao(player, "Vui lòng chọn số từ " + this.min + " đến " + this.max + ".");
            return;
        }
        String error = null;
        String chosenNumbers = null;
        synchronized (roundLock) {
            if (!inBettingPhase) {
                error = "Đã hết thời gian đặt cược cho vòng này. Vui lòng chờ vòng mới.";
            } else if (players.stream().filter(d -> d.id == player.id).count() >= 10) {
                error = "Bạn đã chọn 10 số rồi không thể chọn thêm";
            } else if (players.stream().anyMatch(d -> d.id == player.id && d.point == point)) {
                error = "Số này bạn đã chọn rồi vui lòng chọn số khác.";
            } else {
                synchronized (player.inventory) {
                    if (player.inventory.gem < this.cost) {
                        error = "Bạn không đủ " + this.cost + " ngọc để thực hiện";
                    } else {
                        player.inventory.gem -= (int) this.cost;
                        ConSoMayManData data = new ConSoMayManData();
                        data.id = player.id;
                        data.point = point;
                        data.conSoMayManNgoc = 1;
                        data.conSoMayManVang = 0;
                        players.add(data);
                        chosenNumbers = strNumberUnlocked(player.id);
                    }
                }
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            return;
        }
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Bạn đã chọn số " + point + " bằng " + this.cost + " ngọc.");
        Service.gI().showYourNumber(player, chosenNumbers, null, null, 0);
    }

    public void ramdom1SoLe(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        String error = null;
        int generatedPoint = -1;
        String chosenNumbers = null;
        Random random = new Random();
        synchronized (roundLock) {
            if (!inBettingPhase) {
                error = "Đã hết thời gian đặt cược cho vòng này. Vui lòng chờ vòng mới.";
            } else if (players.stream().filter(d -> d.id == player.id).count() >= 10) {
                error = "Bạn đã chọn 10 số rồi không thể chọn thêm";
            } else {
                do {
                    int candidate = random.nextInt(50) * 2 + 1;
                    if (players.stream().noneMatch(d -> d.id == player.id && d.point == candidate)) {
                        generatedPoint = candidate;
                        break;
                    }
                } while (true);
                synchronized (player.inventory) {
                    if (player.inventory.gem < this.cost) {
                        error = "Bạn không đủ " + this.cost + " ngọc để thực hiện";
                    } else {
                        player.inventory.gem -= (int) this.cost;
                        ConSoMayManData data = new ConSoMayManData();
                        data.id = player.id;
                        data.point = generatedPoint;
                        data.conSoMayManNgoc = 1;
                        data.conSoMayManVang = 0;
                        players.add(data);
                        chosenNumbers = strNumberUnlocked(player.id);
                    }
                }
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            return;
        }
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Bạn đã chọn ngẫu nhiên số lẻ " + generatedPoint + " bằng " + this.cost + " ngọc.");
        Service.gI().showYourNumber(player, chosenNumbers, null, null, 0);
    }

    public void ramdom1SoChan(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        String error = null;
        int generatedPoint = -1;
        String chosenNumbers = null;
        Random random = new Random();
        synchronized (roundLock) {
            if (!inBettingPhase) {
                error = "Đã hết thời gian đặt cược cho vòng này. Vui lòng chờ vòng mới.";
            } else if (players.stream().filter(d -> d.id == player.id).count() >= 10) {
                error = "Bạn đã chọn 10 số rồi không thể chọn thêm";
            } else {
                do {
                    int candidate = random.nextInt(50) * 2;
                    if (players.stream().noneMatch(d -> d.id == player.id && d.point == candidate)) {
                        generatedPoint = candidate;
                        break;
                    }
                } while (true);
                synchronized (player.inventory) {
                    if (player.inventory.gem < this.cost) {
                        error = "Bạn không đủ " + this.cost + " ngọc để thực hiện";
                    } else {
                        player.inventory.gem -= (int) this.cost;
                        ConSoMayManData data = new ConSoMayManData();
                        data.id = player.id;
                        data.point = generatedPoint;
                        data.conSoMayManNgoc = 1;
                        data.conSoMayManVang = 0;
                        players.add(data);
                        chosenNumbers = strNumberUnlocked(player.id);
                    }
                }
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            return;
        }
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Bạn đã chọn ngẫu nhiên số chẵn " + generatedPoint + " bằng " + this.cost + " ngọc.");
        Service.gI().showYourNumber(player, chosenNumbers, null, null, 0);
    }

    private String strNumberUnlocked(long id) {
        String number = "";
        List<ConSoMayManData> pl = players.stream().filter(d -> d.id == id).collect(Collectors.toList());
        for (int i = 0; i < pl.size(); i++) {
            ConSoMayManData d = pl.get(i);
            number += d.point + (i >= pl.size() - 1 ? "" : ",");
        }
        return number;
    }

    public String strNumber(long id) {
        synchronized (roundLock) {
            return strNumberUnlocked(id);
        }
    }

    public String strFinish(long id) {
        long roundResult = this.result;
        String finish = "Con số trúng thưởng là " + roundResult + " chúc bạn may mắn lần sau";
        Player currentPlayer = Client.gI().getPlayer(id);
        List<ConSoMayManData> snap = lastRoundSnapshot;
        for (ConSoMayManData g : snap) {
            if (id == g.id && g.point == roundResult && g.conSoMayManNgoc == 1) {
                if (currentPlayer != null) {
                    finish = "Chúc mừng " + currentPlayer.name + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + roundResult;
                } else {
                    finish = "Chúc mừng người chơi ID: " + g.id + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + roundResult;
                }
                break;
            }
        }
        return finish;
    }

    public void ResetGame(int result) {
        List<ConSoMayManData> snapshot;
        synchronized (roundLock) {
            this.result = result;
            dataKQ_CSMM.add(this.result);
            while (dataKQ_CSMM.size() > MAX_HISTORY_RESULTS) {
                dataKQ_CSMM.remove(0);
            }
            this.result_name = "";
            snapshot = new ArrayList<>(players);
            lastRoundSnapshot = snapshot;
            players.clear();
        }

        Set<Long> paidWinners = new HashSet<>();
        Map<Long, String> finishMap = new HashMap<>();
        StringBuilder winnersBuilder = new StringBuilder();
        long roundTag = System.currentTimeMillis();

        for (ConSoMayManData g : snapshot) {
            if (g.point == result && g.conSoMayManNgoc == 1 && paidWinners.add(g.id)) {
                int credited = 0;
                long remainder = this.rewardAmount;
                boolean paidOnline = false;
                Player player = Client.gI().getPlayer(g.id);
                if (player != null && player.inventory != null && !player.beforeDispose) {
                    synchronized (player.inventory) {
                        if (!player.beforeDispose) {
                            int beforeGem = player.inventory.gem;
                            int capped = (int) Math.min((long) beforeGem + this.rewardAmount, (long) Integer.MAX_VALUE);
                            credited = Math.max(0, capped - beforeGem);
                            player.inventory.gem = capped;
                            remainder = Math.max(0L, this.rewardAmount - credited);
                            paidOnline = true;
                        }
                    }
                }
                if (paidOnline) {
                    Service.gI().sendMoney(player);
                    if (remainder > 0L) {
                        int accountId = (player.session != null && player.session.userId > 0)
                                ? player.session.userId : lookupAccountId(g.id);
                        String refKey = "CSMM_GEM:" + roundTag + ":" + g.id + ":OVF";
                        boolean enqueued = enqueueGemChunks(accountId, g.id, refKey,
                                "Thắng Con Số May Mắn Ngọc (#" + result + ") (Vượt giới hạn)", remainder);
                        if (credited > 0) {
                            finishMap.put(g.id, "Chúc mừng " + player.name + " đã thắng " + credited + " ngọc"
                                    + (enqueued ? " (+" + remainder + " ngọc vào Hộp Thư)" : " (phần dư " + remainder + " ngọc vượt giới hạn, vui lòng liên hệ Admin)")
                                    + " với con số may mắn " + result);
                        } else if (enqueued) {
                            finishMap.put(g.id, "Chúc mừng " + player.name + " đã thắng " + remainder
                                    + " ngọc (đã gửi vào Hộp Thư do túi ngọc đầy) với con số may mắn " + result);
                        } else {
                            finishMap.put(g.id, "Chúc mừng " + player.name + " đã thắng " + this.rewardAmount
                                    + " ngọc nhưng túi ngọc đầy! Vui lòng liên hệ Admin.");
                        }
                    } else {
                        finishMap.put(g.id, "Chúc mừng " + player.name + " đã thắng " + credited + " ngọc với con số may mắn " + result);
                    }
                    winnersBuilder.append(player.name).append(",");
                } else {
                    int accountId = (player != null && player.session != null && player.session.userId > 0)
                            ? player.session.userId : lookupAccountId(g.id);
                    String refKey = "CSMM_GEM:" + roundTag + ":" + g.id;
                    enqueueGemChunks(accountId, g.id, refKey,
                            "Thắng Con Số May Mắn Ngọc (#" + result + ")", this.rewardAmount);
                    finishMap.put(g.id, "Chúc mừng người chơi ID: " + g.id + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + result);
                    winnersBuilder.append("ID:").append(g.id).append(",");
                }
            }
        }

        if (winnersBuilder.length() > 0) {
            winnersBuilder.setLength(winnersBuilder.length() - 1);
        }
        String winnerNames = winnersBuilder.toString();
        this.result_name = winnerNames;

        Set<Long> notified = new HashSet<>();
        for (ConSoMayManData g : snapshot) {
            if (!notified.add(g.id)) {
                continue;
            }
            Player player = Client.gI().getPlayer(g.id);
            if (player != null && !player.beforeDispose) {
                String finishText = finishMap.getOrDefault(g.id, "Con số trúng thưởng là " + result + " chúc bạn may mắn lần sau");
                Service.gI().showYourNumber(player, "", result + "", finishText, 1);
                String msg = "Con số may mắn Ngọc vòng này là: " + result;
                if (!winnerNames.isEmpty()) {
                    msg += ". Người thắng cuộc: " + winnerNames;
                } else {
                    msg += ". Không có người thắng cuộc.";
                }
                Service.gI().sendThongBao(player, msg);
            }
        }
    }

    private boolean enqueueGemChunks(int accountId, long playerId, String baseRefKey, String title, long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (accountId <= 0) {
            Logger.error("CSMM Gem: missing accountId for player id=" + playerId + " ref=" + baseRefKey + "\n");
            return false;
        }
        Integer pid = (playerId > 0L && playerId <= Integer.MAX_VALUE) ? (int) playerId : null;
        long remaining = amount;
        int chunkIdx = 0;
        boolean allOk = true;
        while (remaining > 0L) {
            int chunk = (int) Math.min(remaining, (long) Integer.MAX_VALUE);
            String refKey = (chunkIdx == 0) ? baseRefKey : baseRefKey + ":" + chunkIdx;
            if (!RewardInboxDAO.enqueueReward(accountId, pid, "EVENT", refKey, title, -1, 0, null,
                    0L, chunk, 0, 0, null)) {
                Logger.error("CSMM Gem: failed to enqueue reward ref=" + refKey + " gem=" + chunk + "\n");
                allOk = false;
            }
            remaining -= chunk;
            chunkIdx++;
        }
        return allOk;
    }

    private int lookupAccountId(long playerId) {
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("SELECT account_id FROM player WHERE id = ? LIMIT 1")) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            Logger.error("ConSoMayManGem.lookupAccountId error: " + e.getMessage() + "\n");
        }
        return -1;
    }

}
