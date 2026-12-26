package minigame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import player.Inventory;
import player.Player;
import services.ChatGlobalService;
import services.Service;
import utils.Util;

/**
 *
 * @author beardev
 */
public class ChonAiDay_Gold implements Runnable {

    public int goldNormar;
    public int goldVip;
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
                    int goldNormarSnap;
                    int goldVipSnap;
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
                        if (pl != null && pl.inventory != null) {
                            String chatMessage = pl.name + " đã chiến thắng Chọn ai đây giải thưởng";
                            long goldReward = (long) goldNormarSnap * 80L / 100L;
                            long credited;
                            synchronized (pl.inventory) {
                                long newGold = pl.inventory.gold + goldReward;
                                long capped = Math.min(newGold, Inventory.LIMIT_GOLD);
                                credited = Math.max(0L, capped - pl.inventory.gold);
                                pl.inventory.gold = capped;
                            }
                            Service.gI().sendThongBao(pl, "Chúc mừng bạn đã dành chiến thắng và nhận được " + Util.numberToMoney(credited) + " vàng");
                            Service.gI().sendMoney(pl);
                            ChatGlobalService.gI().chatVip(pl, chatMessage);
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
                        if (pl != null && pl.inventory != null) {
                            String chatMessage = pl.name + " đã chiến thắng Chọn ai đây giải VIP";
                            long goldReward = (long) goldVipSnap * 90L / 100L;
                            long credited;
                            synchronized (pl.inventory) {
                                long newGold = pl.inventory.gold + goldReward;
                                long capped = Math.min(newGold, Inventory.LIMIT_GOLD);
                                credited = Math.max(0L, capped - pl.inventory.gold);
                                pl.inventory.gold = capped;
                            }
                            Service.gI().sendThongBao(pl, "Chúc mừng bạn đã dành chiến thắng và nhận được " + Util.numberToMoney(credited) + " vàng");
                            Service.gI().sendMoney(pl);
                            ChatGlobalService.gI().chatVip(pl, chatMessage);
                        }
                    }
                }
                Thread.sleep(1000);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
