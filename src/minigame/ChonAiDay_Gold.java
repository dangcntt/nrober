package minigame;

import database.RewardInboxDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import player.Inventory;
import player.Player;
import server.Client;
import server.DBConnecter;
import services.ChatGlobalService;
import services.Service;
import utils.Logger;
import utils.Util;

/**
 *
 * @author beardev
 */
public class ChonAiDay_Gold implements Runnable {

    public long goldNormar;
    public long goldVip;
    public long lastTimeEnd;
    public static final int TIME_CHONAIDAY = 300000;
    public List<Player> PlayersNormar = new CopyOnWriteArrayList<>();
    public List<Player> PlayersVIP = new CopyOnWriteArrayList<>();
    private static ChonAiDay_Gold instance;

    public static ChonAiDay_Gold gI() {
        if (instance == null) {
            instance = new ChonAiDay_Gold();
        }
        return instance;
    }

    public synchronized void addPlayerVIP(Player pl) {
        if (pl != null && !PlayersVIP.contains(pl)) {
            PlayersVIP.add(pl);
        }
    }

    public synchronized void addPlayerNormar(Player pl) {
        if (pl != null && !PlayersNormar.contains(pl)) {
            PlayersNormar.add(pl);
        }
    }

    public synchronized void removePlayerVIP(Player pl) {
        PlayersVIP.removeIf(player -> player == pl);
    }

    public synchronized void removePlayerNormar(Player pl) {
        PlayersNormar.removeIf(player -> player == pl);
    }

    @Override
    public void run() {
        while (true) {
            try {
                if ((lastTimeEnd - System.currentTimeMillis()) / 1000 <= 0) {
                    Map<Player, Integer> normarBets = new LinkedHashMap<>();
                    Map<Player, Integer> vipBets = new LinkedHashMap<>();
                    long goldNormarSnap;
                    long goldVipSnap;
                    long roundTag = System.currentTimeMillis();
                    synchronized (this) {
                        goldNormarSnap = goldNormar;
                        goldVipSnap = goldVip;
                        for (Player p : PlayersNormar) {
                            if (p != null) {
                                if (p.goldNormar > 0) {
                                    normarBets.put(p, p.goldNormar);
                                }
                                p.goldNormar = 0;
                            }
                        }
                        for (Player p : PlayersVIP) {
                            if (p != null) {
                                if (p.goldVIP > 0) {
                                    vipBets.put(p, p.goldVIP);
                                }
                                p.goldVIP = 0;
                            }
                        }
                        PlayersNormar.clear();
                        PlayersVIP.clear();
                        goldNormar = 0;
                        goldVip = 0;
                        lastTimeEnd = System.currentTimeMillis() + TIME_CHONAIDAY;
                    }

                    List<Map.Entry<Player, Integer>> listN = new ArrayList<>();
                    if (goldNormarSnap > 0) {
                        normarBets.entrySet().stream()
                                .filter(e -> e.getKey() != null && e.getValue() > 0)
                                .sorted(Comparator.comparing(e -> Math.ceil(((double) e.getValue() / goldNormarSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        int numWinners = Math.min(listN.size(), 5);
                        Player pl = listN.get(Util.nextInt(0, numWinners - 1)).getKey();
                        if (pl != null) {
                            String chatMessage = pl.name + " đã chiến thắng Chọn ai đây giải thưởng";
                            long goldReward = goldNormarSnap * 80L / 100L;
                            payoutGold(pl, goldReward, "CAD_GOLD_N:" + roundTag + ":" + pl.id,
                                    "Thắng Chọn Ai Đây Vàng (Thường)", chatMessage);
                        }
                    }

                    listN.clear();
                    if (goldVipSnap > 0) {
                        vipBets.entrySet().stream()
                                .filter(e -> e.getKey() != null && e.getValue() > 0)
                                .sorted(Comparator.comparing(e -> Math.ceil(((double) e.getValue() / goldVipSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        int numWinners = Math.min(listN.size(), 5);
                        Player pl = listN.get(Util.nextInt(0, numWinners - 1)).getKey();
                        if (pl != null) {
                            String chatMessage = pl.name + " đã chiến thắng Chọn ai đây giải VIP";
                            long goldReward = goldVipSnap * 90L / 100L;
                            payoutGold(pl, goldReward, "CAD_GOLD_V:" + roundTag + ":" + pl.id,
                                    "Thắng Chọn Ai Đây Vàng (VIP)", chatMessage);
                        }
                    }
                }
                Thread.sleep(1000);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void payoutGold(Player pl, long amount, String refKey, String title, String chatMessage) {
        if (pl == null || amount <= 0L) {
            return;
        }
        Player live = Client.gI().getPlayer(pl.id);
        if (live != null && live.inventory != null) {
            long credited;
            synchronized (live.inventory) {
                long newGold = live.inventory.gold + amount;
                long capped = Math.min(newGold, Inventory.LIMIT_GOLD);
                credited = Math.max(0L, capped - live.inventory.gold);
                live.inventory.gold = capped;
            }
            Service.gI().sendThongBao(live, "Chúc mừng bạn đã dành chiến thắng và nhận được " + Util.numberToMoney(credited) + " vàng");
            Service.gI().sendMoney(live);
            ChatGlobalService.gI().chatVip(live, chatMessage);
            return;
        }
        int accountId = (pl.session != null && pl.session.userId > 0) ? pl.session.userId : lookupAccountId(pl.id);
        if (accountId > 0) {
            Integer pid = (pl.id > 0L && pl.id <= Integer.MAX_VALUE) ? (int) pl.id : null;
            if (!RewardInboxDAO.enqueueReward(accountId, pid, "EVENT", refKey, title, -1, 0, null, amount, 0, 0, 0, null)) {
                Logger.error("ChonAiDay_Gold: failed to enqueue offline reward ref=" + refKey + "\n");
            }
        } else {
            Logger.error("ChonAiDay_Gold: missing accountId for offline player id=" + pl.id + "\n");
        }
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
            Logger.error("ChonAiDay_Gold.lookupAccountId error: " + e.getMessage() + "\n");
        }
        return -1;
    }
}
