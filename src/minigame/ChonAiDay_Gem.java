package minigame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import player.Player;
import services.ChatGlobalService;
import services.Service;
import utils.Util;

/**
 *
 * @author beardev
 */
public class ChonAiDay_Gem implements Runnable {

    public int gemNormar;
    public int gemVip;
    public long lastTimeEnd;
    public static final int TIME_CHONAIDAY = 300000;
    public List<Player> PlayersNormar = new CopyOnWriteArrayList<>();
    public List<Player> PlayersVIP = new CopyOnWriteArrayList<>();
    private static ChonAiDay_Gem instance;

    public static ChonAiDay_Gem gI() {
        if (instance == null) {
            instance = new ChonAiDay_Gem();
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
        PlayersVIP.removeIf(player -> player != null && player.equals(pl));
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
                    int gemNormarSnap;
                    int gemVipSnap;
                    synchronized (this) {
                        gemNormarSnap = gemNormar;
                        gemVipSnap = gemVip;
                        for (Player p : PlayersNormar) {
                            if (p != null) {
                                if (p.gemNormar > 0) {
                                    normarBets.put(p, p.gemNormar);
                                }
                                p.gemNormar = 0;
                            }
                        }
                        for (Player p : PlayersVIP) {
                            if (p != null) {
                                if (p.gemVIP > 0) {
                                    vipBets.put(p, p.gemVIP);
                                }
                                p.gemVIP = 0;
                            }
                        }
                        PlayersNormar.clear();
                        PlayersVIP.clear();
                        gemNormar = 0;
                        gemVip = 0;
                        lastTimeEnd = System.currentTimeMillis() + TIME_CHONAIDAY;
                    }

                    List<Map.Entry<Player, Integer>> listN = new ArrayList<>();
                    if (gemNormarSnap > 0) {
                        normarBets.entrySet().stream()
                                .filter(e -> e.getKey() != null && e.getValue() > 0)
                                .sorted(Comparator.comparing(e -> Math.ceil(((double) e.getValue() / gemNormarSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        if (listN.size() == 1) {
                            Map.Entry<Player, Integer> winner = listN.get(0);
                            Player pl = winner.getKey();
                            if (pl != null && pl.inventory != null) {
                                long refund = (long) winner.getValue() * 90L / 100L;
                                int credited;
                                synchronized (pl.inventory) {
                                    long newGem = (long) pl.inventory.gem + refund;
                                    int capped = (int) Math.min(newGem, (long) Integer.MAX_VALUE);
                                    credited = Math.max(0, capped - pl.inventory.gem);
                                    pl.inventory.gem = capped;
                                }
                                Service.gI().sendThongBao(pl, "Bạn là người duy nhất tham gia và được hoàn lại 90% ngọc đã đặt (" + Util.mumberToBlue(credited) + ")");
                                Service.gI().sendMoney(pl);
                            }
                        } else {
                            int numWinners = Math.min(listN.size(), 5);
                            Player pl = listN.get(Util.nextInt(0, numWinners - 1)).getKey();
                            if (pl != null && pl.inventory != null) {
                                String chatMessage = pl.name + " đã chiến thắng Chọn ai đây giải thường";
                                long gemReward = (long) gemNormarSnap * 80L / 100L;
                                int credited;
                                synchronized (pl.inventory) {
                                    long newGem = (long) pl.inventory.gem + gemReward;
                                    int capped = (int) Math.min(newGem, (long) Integer.MAX_VALUE);
                                    credited = Math.max(0, capped - pl.inventory.gem);
                                    pl.inventory.gem = capped;
                                }
                                Service.gI().sendThongBao(pl, "Chúc mừng bạn đã giành chiến thắng và nhận được " + Util.mumberToBlue(credited) + " ngọc");
                                Service.gI().sendMoney(pl);
                                ChatGlobalService.gI().chatVip(pl, chatMessage);
                            }
                        }
                    }

                    listN.clear();
                    if (gemVipSnap > 0) {
                        vipBets.entrySet().stream()
                                .filter(e -> e.getKey() != null && e.getValue() > 0)
                                .sorted(Comparator.comparing(e -> Math.ceil(((double) e.getValue() / gemVipSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        if (listN.size() == 1) {
                            Map.Entry<Player, Integer> winner = listN.get(0);
                            Player pl = winner.getKey();
                            if (pl != null && pl.inventory != null) {
                                long refund = (long) winner.getValue() * 90L / 100L;
                                int credited;
                                synchronized (pl.inventory) {
                                    long newGem = (long) pl.inventory.gem + refund;
                                    int capped = (int) Math.min(newGem, (long) Integer.MAX_VALUE);
                                    credited = Math.max(0, capped - pl.inventory.gem);
                                    pl.inventory.gem = capped;
                                }
                                Service.gI().sendThongBao(pl, "Bạn là người duy nhất tham gia và được hoàn lại 90% ngọc đã đặt (" + Util.mumberToBlue(credited) + ")");
                                Service.gI().sendMoney(pl);
                            }
                        } else {
                            int numWinners = Math.min(listN.size(), 5);
                            Player pl = listN.get(Util.nextInt(0, numWinners - 1)).getKey();
                            if (pl != null && pl.inventory != null) {
                                String chatMessage = pl.name + " đã chiến thắng Chọn Ai Đây ngọc xanh giải VIP";
                                long gemReward = (long) gemVipSnap * 90L / 100L;
                                int credited;
                                synchronized (pl.inventory) {
                                    long newGem = (long) pl.inventory.gem + gemReward;
                                    int capped = (int) Math.min(newGem, (long) Integer.MAX_VALUE);
                                    credited = Math.max(0, capped - pl.inventory.gem);
                                    pl.inventory.gem = capped;
                                }
                                Service.gI().sendThongBao(pl, "Chúc mừng bạn đã giành chiến thắng và nhận được " + Util.mumberToBlue(credited) + " ngọc");
                                Service.gI().sendMoney(pl);
                                ChatGlobalService.gI().chatVip(pl, chatMessage);
                            }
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
