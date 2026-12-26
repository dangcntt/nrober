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
    public long result = 0;
    public long result_next = Util.nextInt((int) min, (int) max);
    public String result_name;

    private static final int MAX_HISTORY_RESULTS = 50;

    public List<ConSoMayManData> players = new ArrayList<>();
    public List<Long> dataKQ_CSMM = new CopyOnWriteArrayList<>();
    private final Object roundLock = new Object();
    private volatile List<ConSoMayManData> lastRoundSnapshot = new ArrayList<>();

    private static ConSoMayManGem instance;
    private volatile boolean inBettingPhase = true;

    private ConSoMayManGem() {
    }

    public static ConSoMayManGem gI() {
        if (instance == null) {
            instance = new ConSoMayManGem();
        }
        return instance;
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
                        data.id = (int) player.id;
                        data.point = point;
                        data.conSoMayManNgoc = 1;
                        data.conSoMayManVang = 0;
                        players.add(data);
                        chosenNumbers = strNumberUnlocked((int) player.id);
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
                        data.id = (int) player.id;
                        data.point = generatedPoint;
                        data.conSoMayManNgoc = 1;
                        data.conSoMayManVang = 0;
                        players.add(data);
                        chosenNumbers = strNumberUnlocked((int) player.id);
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
                        data.id = (int) player.id;
                        data.point = generatedPoint;
                        data.conSoMayManNgoc = 1;
                        data.conSoMayManVang = 0;
                        players.add(data);
                        chosenNumbers = strNumberUnlocked((int) player.id);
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

    private String strNumberUnlocked(int id) {
        String number = "";
        List<ConSoMayManData> pl = players.stream().filter(d -> d.id == id).collect(Collectors.toList());
        for (int i = 0; i < pl.size(); i++) {
            ConSoMayManData d = pl.get(i);
            number += d.point + (i >= pl.size() - 1 ? "" : ",");
        }
        return number;
    }

    public String strNumber(int id) {
        synchronized (roundLock) {
            return strNumberUnlocked(id);
        }
    }

    public String strFinish(int id) {
        String finish = "Con số trúng thưởng là " + result + " chúc bạn may mắn lần sau";
        Player currentPlayer = Client.gI().getPlayer(id);
        List<ConSoMayManData> snap = lastRoundSnapshot;
        for (ConSoMayManData g : snap) {
            if (id == g.id && g.point == result && g.conSoMayManNgoc == 1) {
                if (currentPlayer != null) {
                    finish = "Chúc mừng " + currentPlayer.name + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + result;
                } else {
                    finish = "Chúc mừng người chơi ID: " + g.id + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + result;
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

        Set<Integer> paidWinners = new HashSet<>();
        Map<Integer, String> finishMap = new HashMap<>();
        StringBuilder winnersBuilder = new StringBuilder();
        long roundTag = System.currentTimeMillis();

        for (ConSoMayManData g : snapshot) {
            Player player = Client.gI().getPlayer(g.id);
            if (g.point == result && g.conSoMayManNgoc == 1 && paidWinners.add(g.id)) {
                if (player != null) {
                    if (player.inventory != null) {
                        synchronized (player.inventory) {
                            player.inventory.gem = (int) Math.min((long) player.inventory.gem + this.rewardAmount, (long) Integer.MAX_VALUE);
                        }
                        Service.gI().sendMoney(player);
                    }
                    finishMap.put(g.id, "Chúc mừng " + player.name + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + result);
                    winnersBuilder.append(player.name).append(",");
                } else {
                    int accountId = lookupAccountId(g.id);
                    if (accountId > 0) {
                        int safeGem = (int) Math.min(this.rewardAmount, (long) Integer.MAX_VALUE);
                        String refKey = "CSMM_GEM:" + roundTag + ":" + g.id;
                        if (!RewardInboxDAO.enqueueReward(accountId, g.id, "EVENT", refKey,
                                "Thắng Con Số May Mắn Ngọc (#" + result + ")", -1, 0, null,
                                0L, safeGem, 0, 0, null)) {
                            Logger.error("CSMM Gem: failed to enqueue offline reward ref=" + refKey + "\n");
                        }
                    } else {
                        Logger.error("CSMM Gem: missing accountId for offline player id=" + g.id + "\n");
                    }
                    finishMap.put(g.id, "Chúc mừng người chơi ID: " + g.id + " đã thắng " + this.rewardAmount + " ngọc với con số may mắn " + result);
                    winnersBuilder.append("ID:").append(g.id).append(",");
                }
            }
        }

        if (winnersBuilder.length() > 0) {
            winnersBuilder.setLength(winnersBuilder.length() - 1);
        }
        this.result_name = winnersBuilder.toString();

        Set<Integer> notified = new HashSet<>();
        for (ConSoMayManData g : snapshot) {
            if (!notified.add(g.id)) {
                continue;
            }
            Player player = Client.gI().getPlayer(g.id);
            if (player != null) {
                String finishText = finishMap.getOrDefault(g.id, "Con số trúng thưởng là " + result + " chúc bạn may mắn lần sau");
                Service.gI().showYourNumber(player, "", result + "", finishText, 1);
                String msg = "Con số may mắn Ngọc vòng này là: " + result;
                if (!result_name.isEmpty()) {
                    msg += ". Người thắng cuộc: " + result_name;
                } else {
                    msg += ". Không có người thắng cuộc.";
                }
                Service.gI().sendThongBao(player, msg);
            }
        }
    }

    private int lookupAccountId(int playerId) {
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("SELECT account_id FROM player WHERE id = ? LIMIT 1")) {
            ps.setInt(1, playerId);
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
