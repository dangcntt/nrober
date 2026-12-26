package matches.dai_hoi_vo_thuat;
import consts.ConstPlayer;
import matches.giai_dau.DeathOrAliveArenaManager;
import boss.Boss;
import consts.BossStatus;
import boss.vo_dai_hat_mit.BongBang;
import boss.vo_dai_hat_mit.Dracula;
import boss.vo_dai_hat_mit.NguoiVoHinh;
import boss.vo_dai_hat_mit.ThoDauBac;
import boss.vo_dai_hat_mit.VuaQuySaTang;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import player.Inventory;
import player.Player;
import services.PlayerService;
import services.Service;
import lombok.Getter;
import lombok.Setter;
import map.Zone;
import matches.DHVT;
import npc.Npc;
import utils.Util;

public class DeathOrAliveArena {

    @Setter
    @Getter
    private Player player;

    private Boss boss;

    @Setter
    private Npc npc;

    @Setter
    private long timeTotal;

    private int time;
    @Setter
    private int round;
    private int timeWait;

    @Setter
    @Getter
    private int cuocBaHatMit;

    @Setter
    @Getter
    private int cuocPlayer;

    @Setter
    @Getter
    private Zone zone;

    private final CopyOnWriteArrayList<Player> binhChon = new CopyOnWriteArrayList<>();

    public volatile boolean endChallenge;

    private void disposeDHVT(Player p) {
        if (p != null && p.pvp instanceof DHVT dhvt) {
            dhvt.dispose();
        }
    }

    public void update() {
        if (endChallenge) {
            return;
        }
        if (player == null || player.zone == null) {
            this.endChallenge();
            return;
        }

        if (timeWait > 0) {
            switch (timeWait) {
                case 5 -> {
                    if (round > 1 && npc != null) {
                        npc.npcChat(player, "Khá lắm, chuẩn bị đánh tiếp nào");
                    }
                }
                case 3 -> {
                    if (boss != null) {
                        Service.gI().chat(boss, "Sẵn sàng chưa?");
                    }
                }
                case 1 -> {
                    ready();
                    if (npc != null) {
                        npc.npcChat(player, "Con tắc kè màu xanh màu đỏ...Em bắt về em nấu cà ri...Ồ là la ýe...");
                    }
                }
            }
            timeWait--;
            return;
        }

        if (time > 0) {
            time--;
            if (player.isDie()) {
                die();
                return;
            }
            if (player.location != null && !player.isDie() && player.zone != null) {
                if (boss != null && boss.isDie()) {
                    round++;
                    timeTotal += (180 - time);
                    traThuongHatMit(true);
                    Boss deadBoss = boss;
                    boss = null;
                    deadBoss.leaveMap();
                    disposeDHVT(deadBoss);
                    toTheNextRound();
                }
                if (player.location.y > 336 && !(player.location.x > 322 && player.location.x < 614)) {
                    leave();
                    return;
                }
                if (!player.isPKDHVT) {
                    leave();
                }
            } else {
                if (boss != null) {
                    Boss oldBoss = boss;
                    boss = null;
                    oldBoss.leaveMap();
                    disposeDHVT(oldBoss);
                }
                disposeDHVT(player);
                DeathOrAliveArenaManager.gI().remove(this);
            }

        } else {
            timeOut();
        }
    }

    public void ready() {
        if (player == null || boss == null) {
            endChallenge();
            return;
        }
        setTime(181);
        DeathOrAliveArenaService.gI().sendTypePK(player, boss);
        PlayerService.gI().changeAndSendTypePK(this.player, ConstPlayer.PK_PVP);
        boss.changeStatus(BossStatus.ACTIVE);
        new DHVT(player, boss);
    }

    public void toTheNextRound() {
        this.boss = null;
        if (player == null) {
            endChallenge();
            return;
        }
        disposeDHVT(player);
        try {
            PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.NON_PK);
            Boss bss;
            switch (round) {
                case 0 ->
                    bss = new Dracula(player);
                case 1 ->
                    bss = new NguoiVoHinh(player);
                case 2 ->
                    bss = new BongBang(player);
                case 3 ->
                    bss = new VuaQuySaTang(player);
                case 4 ->
                    bss = new ThoDauBac(player);
                case 5 -> {
                    champion();
                    return;
                }
                default -> {
                    endChallenge();
                    return;
                }
            }
            Service.gI().setPos(player, 401, 336);
            setTimeWait(5);
            setBoss(bss);
        } catch (Exception e) {
            endChallenge();
        }
    }

    public void setBoss(Boss boss) {
        this.boss = boss;
    }

    public void setTime(int time) {
        this.time = time;
    }

    public void setTimeWait(int timeWait) {
        this.timeWait = timeWait;
    }

    private void die() {
        traThuongHatMit(false);
        if (player != null) {
            Service.gI().sendThongBao(player, "Bạn đã thua, hẹn gặp lại ở giải sau");
            if (npc != null && player.zone != null) {
                npc.npcChat(player.zone, "Người tiếp theo chuẩn bị.");
            }
            if (player.zone != null) {
                endChallenge();
            }
        }
    }

    private void timeOut() {
        if (round < 5) {
            traThuongHatMit(false);
            if (player != null) {
                Service.gI().sendThongBao(player, "Bạn đã thua, hẹn gặp lại ở giải sau");
                if (npc != null && player.zone != null) {
                    npc.npcChat(player.zone, "Người tiếp theo chuẩn bị.");
                }
            }
            endChallenge();
        }
    }

    private void champion() {
        if (player != null && (player.timePKVDST == 0 || player.timePKVDST > timeTotal)) {
            player.timePKVDST = timeTotal;
        }
        endChallenge();
        if (npc != null && player != null) {
            npc.npcChat(player, "Đây là phần thưởng cho con.");
        }
        reward();
    }

    public void leave() {
        if (round < 5) {
            traThuongHatMit(false);
            if (player != null) {
                Service.gI().sendThongBao(player, "Bạn đã thua, hẹn gặp lại ở giải sau");
                if (npc != null && player.zone != null) {
                    npc.npcChat(player.zone, "Người tiếp theo chuẩn bị.");
                }
            }
            setTime(0);
            endChallenge();
        }
    }

    private void reward() {
        if (player != null) {
            player.haveRewardVDST = true;
        }
    }

    private synchronized void traThuongHatMit(boolean playerWin) {
        try {
            long tongCuoc = ((long) cuocBaHatMit + (long) cuocPlayer) * 900_000L;
            if ((cuocBaHatMit > 0 && !playerWin) || (cuocPlayer > 0 && playerWin)) {
                long divisor = playerWin ? cuocPlayer : cuocBaHatMit;
                if (divisor > 0) {
                    tongCuoc /= divisor;
                    for (Player pl : binhChon) {
                        try {
                            if (pl == null || pl.inventory == null || pl.zoneBinhChon == null || zone == null || !pl.zoneBinhChon.equals(zone)) {
                                continue;
                            }
                            int cuoc = playerWin ? pl.binhChonPlayer : pl.binhChonHatMit;
                            if (cuoc > 0) {
                                long vangNhan = (long) cuoc * tongCuoc;
                                synchronized (pl.inventory) {
                                    pl.inventory.gold = Math.min(Inventory.LIMIT_GOLD, pl.inventory.gold + Math.max(0L, vangNhan));
                                    pl.binhChonPlayer = 0;
                                    pl.binhChonHatMit = 0;
                                }
                                Service.gI().sendMoney(pl);
                                Service.gI().sendThongBao(pl, "Chúc mừng bạn đã thắng " + cuoc + " bình chọn đúng và được thưởng " + Util.numberToMoney(vangNhan) + " vàng");
                            }
                        } catch (Exception e) {
                        }
                    }
                }
            }
        } catch (Exception e) {
        } finally {
            for (Player pl : binhChon) {
                if (pl == null) {
                    continue;
                }
                if (pl.inventory != null) {
                    synchronized (pl.inventory) {
                        pl.binhChonPlayer = 0;
                        pl.binhChonHatMit = 0;
                        pl.zoneBinhChon = null;
                    }
                } else {
                    pl.binhChonPlayer = 0;
                    pl.binhChonHatMit = 0;
                    pl.zoneBinhChon = null;
                }
            }
            cuocBaHatMit = 0;
            cuocPlayer = 0;
            binhChon.clear();
        }
    }

    public synchronized void endChallenge() {
        if (!endChallenge) {
            endChallenge = true;
            if (player != null) {
                disposeDHVT(player);
                Service.gI().sendPlayerVS(player, null, (byte) 0);
                if (player.zone != null) {
                    PlayerService.gI().hoiSinh(player);
                }
                PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.NON_PK);
                if (player.zone != null && player.zone.map != null && player.zone.map.mapId == 112) {
                    Service.gI().setPos(player, Util.nextInt(100, 200), 408);
                }
                player.isPKDHVT = false;
            }
            if (boss != null) {
                Boss oldBoss = boss;
                boss = null;
                oldBoss.leaveMap();
                disposeDHVT(oldBoss);
            }
            zone = null;
            DeathOrAliveArenaManager.gI().remove(this);
        }
    }

    public synchronized void addBinhChon(Player pl) {
        if (pl != null && !endChallenge) {
            binhChon.addIfAbsent(pl);
        }
    }
}
