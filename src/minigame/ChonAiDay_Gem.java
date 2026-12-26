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
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import player.Player;
import server.Client;
import server.DBConnecter;
import server.ServerManager;
import services.ChatGlobalService;
import services.Service;
import utils.Logger;
import utils.Util;

/**
 *
 * @author beardev
 */
public class ChonAiDay_Gem implements Runnable {

    public long gemNormar;
    public long gemVip;
    public long lastTimeEnd;
    public static final int TIME_CHONAIDAY = 300000;
    public List<Player> PlayersNormar = new CopyOnWriteArrayList<>();
    public List<Player> PlayersVIP = new CopyOnWriteArrayList<>();
    private static volatile ChonAiDay_Gem instance;

    public static ChonAiDay_Gem gI() {
        ChonAiDay_Gem local = instance;
        if (local == null) {
            synchronized (ChonAiDay_Gem.class) {
                local = instance;
                if (local == null) {
                    local = new ChonAiDay_Gem();
                    instance = local;
                }
            }
        }
        return local;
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
        if (pl == null) {
            return;
        }
        PlayersVIP.removeIf(player -> Objects.equals(player, pl));
    }

    public synchronized void removePlayerNormar(Player pl) {
        if (pl == null) {
            return;
        }
        PlayersNormar.removeIf(player -> Objects.equals(player, pl));
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                if ((lastTimeEnd - System.currentTimeMillis()) / 1000 <= 0) {
                    Map<Player, Integer> normarBets = new LinkedHashMap<>();
                    Map<Player, Integer> vipBets = new LinkedHashMap<>();
                    long gemNormarSnap;
                    long gemVipSnap;
                    long roundTag = System.currentTimeMillis();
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
                            if (pl != null) {
                                long refund = (long) winner.getValue() * 90L / 100L;
                                payoutGem(pl, refund, "CAD_GEM_N_REFUND:" + roundTag + ":" + pl.id,
                                        "Hoàn tiền Chọn Ai Đây Ngọc (Thường)",
                                        "Bạn là người duy nhất tham gia và được hoàn lại 90% ngọc đã đặt (%s)", false, null);
                            }
                        } else {
                            int numWinners = Math.min(listN.size(), 5);
                            Player pl = listN.get(Util.nextInt(0, numWinners - 1)).getKey();
                            if (pl != null) {
                                String chatMessage = pl.name + " đã chiến thắng Chọn ai đây giải thường";
                                long gemReward = gemNormarSnap * 80L / 100L;
                                payoutGem(pl, gemReward, "CAD_GEM_N:" + roundTag + ":" + pl.id,
                                        "Thắng Chọn Ai Đây Ngọc (Thường)",
                                        "Chúc mừng bạn đã giành chiến thắng và nhận được %s ngọc", true, chatMessage);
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
                            if (pl != null) {
                                long refund = (long) winner.getValue() * 90L / 100L;
                                payoutGem(pl, refund, "CAD_GEM_V_REFUND:" + roundTag + ":" + pl.id,
                                        "Hoàn tiền Chọn Ai Đây Ngọc (VIP)",
                                        "Bạn là người duy nhất tham gia và được hoàn lại 90% ngọc đã đặt (%s)", false, null);
                            }
                        } else {
                            int numWinners = Math.min(listN.size(), 5);
                            Player pl = listN.get(Util.nextInt(0, numWinners - 1)).getKey();
                            if (pl != null) {
                                String chatMessage = pl.name + " đã chiến thắng Chọn Ai Đây ngọc xanh giải VIP";
                                long gemReward = gemVipSnap * 90L / 100L;
                                payoutGem(pl, gemReward, "CAD_GEM_V:" + roundTag + ":" + pl.id,
                                        "Thắng Chọn Ai Đây Ngọc (VIP)",
                                        "Chúc mừng bạn đã giành chiến thắng và nhận được %s ngọc", true, chatMessage);
                            }
                        }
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

    private void payoutGem(Player pl, long amount, String refKey, String title, String msgFmt, boolean vipChat, String chatMessage) {
        if (pl == null || amount <= 0L) {
            return;
        }
        int credited = 0;
        long remainder = amount;
        boolean paidOnline = false;
        Player live = Client.gI().getPlayer(pl.id);
        if (live != null && live.inventory != null && !live.beforeDispose) {
            synchronized (live.inventory) {
                if (!live.beforeDispose) {
                    int beforeGem = live.inventory.gem;
                    long newGem = (long) beforeGem + amount;
                    int capped = (int) Math.min(newGem, (long) Integer.MAX_VALUE);
                    credited = Math.max(0, capped - beforeGem);
                    live.inventory.gem = capped;
                    remainder = Math.max(0L, amount - credited);
                    paidOnline = true;
                }
            }
        }
        if (paidOnline) {
            if (remainder > 0L) {
                int accountId = (live.session != null && live.session.userId > 0) ? live.session.userId : lookupAccountId(live.id);
                boolean enqueued = enqueueGemChunks(accountId, live.id, refKey + ":OVF", title + " (Vượt giới hạn)", remainder);
                if (credited > 0) {
                    Service.gI().sendThongBao(live, String.format(msgFmt, Util.mumberToBlue(credited))
                            + (enqueued
                                    ? ". Phần dư " + Util.mumberToBlue(remainder) + " ngọc đã được gửi vào Hộp Thư."
                                    : ". Phần dư " + Util.mumberToBlue(remainder) + " ngọc vượt giới hạn! Vui lòng liên hệ Admin."));
                } else if (enqueued) {
                    Service.gI().sendThongBao(live, String.format(msgFmt, Util.mumberToBlue(remainder))
                            + " (đã gửi vào Hộp Thư do túi ngọc đã đầy).");
                } else {
                    Service.gI().sendThongBao(live, "Bạn nhận được " + Util.mumberToBlue(amount)
                            + " ngọc nhưng túi ngọc đã đầy! Vui lòng liên hệ Admin.");
                }
            } else if (credited > 0) {
                Service.gI().sendThongBao(live, String.format(msgFmt, Util.mumberToBlue(credited)));
            }
            Service.gI().sendMoney(live);
            if (vipChat && chatMessage != null) {
                ChatGlobalService.gI().chatVip(live, chatMessage);
            }
            return;
        }
        int accountId = (pl.session != null && pl.session.userId > 0) ? pl.session.userId : lookupAccountId(pl.id);
        enqueueGemChunks(accountId, pl.id, refKey, title, amount);
    }

    private boolean enqueueGemChunks(int accountId, long playerId, String baseRefKey, String title, long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (accountId <= 0) {
            Logger.error("ChonAiDay_Gem: missing accountId for player id=" + playerId + " ref=" + baseRefKey + "\n");
            return false;
        }
        Integer pid = (playerId > 0L && playerId <= Integer.MAX_VALUE) ? (int) playerId : null;
        long remaining = amount;
        int chunkIdx = 0;
        boolean allOk = true;
        while (remaining > 0L) {
            int chunk = (int) Math.min(remaining, (long) Integer.MAX_VALUE);
            String refKey = (chunkIdx == 0) ? baseRefKey : baseRefKey + ":" + chunkIdx;
            if (!RewardInboxDAO.enqueueReward(accountId, pid, "EVENT", refKey, title, -1, 0, null, 0L, chunk, 0, 0, null)) {
                Logger.error("ChonAiDay_Gem: failed to enqueue reward ref=" + refKey + " gem=" + chunk + "\n");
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
            Logger.error("ChonAiDay_Gem.lookupAccountId error: " + e.getMessage() + "\n");
        }
        return -1;
    }
}
