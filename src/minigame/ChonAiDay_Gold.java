package minigame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
                    List<Player> normarSnap;
                    List<Player> vipSnap;
                    int goldNormarSnap;
                    int goldVipSnap;
                    synchronized (this) {
                        goldNormarSnap = goldNormar;
                        goldVipSnap = goldVip;
                        normarSnap = new ArrayList<>(PlayersNormar);
                        vipSnap = new ArrayList<>(PlayersVIP);
                        PlayersNormar.clear();
                        PlayersVIP.clear();
                        goldNormar = 0;
                        goldVip = 0;
                        lastTimeEnd = System.currentTimeMillis() + TIME_CHONAIDAY;
                    }

                    List<Player> listN = new ArrayList<>();
                    if (goldNormarSnap > 0) {
                        normarSnap.stream().filter(p -> p != null && p.goldNormar > 0)
                                .sorted(Comparator.comparing(p -> Math.ceil(((double) p.goldNormar / goldNormarSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        int numWinners = Math.min(listN.size(), 5);
                        Player pl = listN.get(Util.nextInt(0, numWinners - 1));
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
                        vipSnap.stream().filter(p -> p != null && p.goldVIP > 0)
                                .sorted(Comparator.comparing(p -> Math.ceil(((double) p.goldVIP / goldVipSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        int numWinners = Math.min(listN.size(), 5);
                        Player pl = listN.get(Util.nextInt(0, numWinners - 1));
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

                    resetPlayers(normarSnap, vipSnap);
                }
                Thread.sleep(1000);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void resetPlayers(List<Player> normarPlayers, List<Player> vipPlayers) {
        for (Player player : normarPlayers) {
            if (player != null) {
                player.goldNormar = 0;
            }
        }
        for (Player player : vipPlayers) {
            if (player != null) {
                player.goldVIP = 0;
            }
        }
    }
}
