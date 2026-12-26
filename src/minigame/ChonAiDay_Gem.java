package minigame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
                    List<Player> normarSnap;
                    List<Player> vipSnap;
                    int gemNormarSnap;
                    int gemVipSnap;
                    synchronized (this) {
                        gemNormarSnap = gemNormar;
                        gemVipSnap = gemVip;
                        normarSnap = new ArrayList<>(PlayersNormar);
                        vipSnap = new ArrayList<>(PlayersVIP);
                        PlayersNormar.clear();
                        PlayersVIP.clear();
                        gemNormar = 0;
                        gemVip = 0;
                        lastTimeEnd = System.currentTimeMillis() + TIME_CHONAIDAY;
                    }

                    List<Player> listN = new ArrayList<>();
                    if (gemNormarSnap > 0) {
                        normarSnap.stream().filter(p -> p != null && p.gemNormar > 0)
                                .sorted(Comparator.comparing(p -> Math.ceil(((double) p.gemNormar / gemNormarSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        if (listN.size() == 1) {
                            Player pl = listN.get(0);
                            if (pl != null && pl.inventory != null) {
                                long refund = (long) pl.gemNormar * 90L / 100L;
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
                            Player pl = listN.get(Util.nextInt(0, numWinners - 1));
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
                        vipSnap.stream().filter(p -> p != null && p.gemVIP > 0)
                                .sorted(Comparator.comparing(p -> Math.ceil(((double) p.gemVIP / gemVipSnap) * 100), Comparator.reverseOrder()))
                                .forEach(listN::add);
                    }

                    if (!listN.isEmpty()) {
                        if (listN.size() == 1) {
                            Player pl = listN.get(0);
                            if (pl != null && pl.inventory != null) {
                                long refund = (long) pl.gemVIP * 90L / 100L;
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
                            Player pl = listN.get(Util.nextInt(0, numWinners - 1));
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
                player.gemNormar = 0;
            }
        }
        for (Player player : vipPlayers) {
            if (player != null) {
                player.gemVIP = 0;
            }
        }
    }
}
