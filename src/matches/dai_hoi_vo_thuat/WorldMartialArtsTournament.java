package matches.dai_hoi_vo_thuat;

import matches.giai_dau.WorldMartialArtsTournamentManager;
import java.util.concurrent.atomic.AtomicBoolean;
import player.Inventory;
import utils.Functions;
import consts.ConstPlayer;
import consts.ConstTournament;
import map.Zone;
import matches.DHVT;
import player.Player;
import server.Maintenance;
import services.PlayerService;
import services.Service;
import services.TaskService;
import map.service.ChangeMapService;
import utils.TimeUtil;
import utils.Util;

public final class WorldMartialArtsTournament implements Runnable {

    public Player player_1;
    public Player player_2;
    public Zone zone;
    public Player npc;
    public int timeUp;
    public int timeDown;
    public volatile boolean competing;
    private final Object matchLock = new Object();
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final AtomicBoolean started = new AtomicBoolean(false);
    public Player plWin;
    public Player plLose;
    public int typeEnd;

    private void disposeDHVT(Player p) {
        if (p != null && p.pvp instanceof DHVT dhvt) {
            dhvt.dispose();
        }
    }

    public WorldMartialArtsTournament(Player player_1, Player player_2, Zone zone) {
        this.player_1 = player_1;
        this.player_2 = player_2;
        this.zone = zone;
        this.timeUp = 0;
        this.timeDown = 180;
        this.competing = true;
        this.init();
    }

    private void init() {
        if (player_1 == null || player_2 == null || zone == null) {
            dispose();
            return;
        }
        player_1.totalDamageTaken = 0;
        player_2.totalDamageTaken = 0;
        ChangeMapService.gI().changeMap(player_1, zone, 328, 262);
        ChangeMapService.gI().changeMap(player_2, zone, 443, 262);
        npc = zone.getNpc();
        if (npc != null && npc.location != null) {
            Service.gI().setPos(npc, npc.location.x, 312);
        }
    }

    public boolean isFinished() {
        return finished.get();
    }

    public void startMatch() {
        if (!finished.get() && competing && started.compareAndSet(false, true)) {
            Thread t = new Thread(this, "WMAT-Match");
            t.setDaemon(true);
            t.start();
        }
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning && competing) {
            try {
                long startTime = System.currentTimeMillis();
                update();
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - startTime), 10));
            } catch (Exception e) {
                e.printStackTrace();
                dispose();
                break;
            }
        }
    }

    private void update() {
        boolean shouldFinish = false;
        synchronized (matchLock) {
            if (finished.get() || !competing) {
                return;
            }
            if (timeUp < 23) {
                switch (timeUp) {
                    case 6 -> {
                        if (npc != null && player_1 != null && player_2 != null) {
                            Service.gI().chat(npc, "Trận đấu giữa " + player_1.name + " và " + player_2.name + " sắp diễn ra");
                        }
                        if (player_1 != null && player_2 != null) {
                            Service.gI().setPos0(player_1, 328, 312);
                            Service.gI().setPos0(player_2, 443, 312);
                            player_1.nPoint.setFullHpMp();
                            PlayerService.gI().sendInfoHpMp(player_1);
                            player_2.nPoint.setFullHpMp();
                            PlayerService.gI().sendInfoHpMp(player_2);
                        }
                    }
                    case 9 -> {
                        if (npc != null) {
                            Service.gI().chat(npc, "Xin quý vị khán giả cho 1 tràng pháo tay cổ vũ cho 2 đấu thủ nào");
                        }
                    }
                    case 11 -> {
                        if (npc != null) {
                            Service.gI().chat(npc, "Mọi người hãy ổn định chỗ ngồi, trận đấu sẽ bắt đầu sau 3 giây nữa");
                        }
                    }
                    case 13 -> {
                        if (npc != null) {
                            Service.gI().chat(npc, "3");
                        }
                    }
                    case 15 -> {
                        if (npc != null) {
                            Service.gI().chat(npc, "2");
                        }
                    }
                    case 17 -> {
                        if (npc != null) {
                            Service.gI().chat(npc, "1");
                        }
                    }
                    case 19 -> {
                        if (npc != null) {
                            Service.gI().chat(npc, "Trận đấu bắt đầu");
                        }
                    }
                    case 22 -> {
                        try {
                            if (npc != null && npc.location != null) {
                                Service.gI().setPos(npc, npc.location.x, 10000);
                            }
                            Service.gI().setPos0(player_1, 328, 312);
                            Service.gI().setPos0(player_2, 443, 312);
                            PlayerService.gI().changeAndSendTypePK(player_1, ConstPlayer.PK_PVP);
                            PlayerService.gI().changeAndSendTypePK(player_2, ConstPlayer.PK_PVP);
                            Service.gI().sendPVP(player_1, player_2);
                            Service.gI().sendPVP(player_2, player_1);
                            new DHVT(player_1, player_2);
                        } catch (Exception e) {
                            shouldFinish = checkLeaveMap();
                        }
                        timeDown = 181;
                    }
                }
                timeUp++;
                if (!shouldFinish) {
                    shouldFinish = checkLeaveMap();
                }
            } else if (timeDown > 0) {
                timeDown--;
                shouldFinish = checkFallOut() || checkDie() || checkLeaveMap();
            } else {
                prepareTimeOut();
                shouldFinish = true;
            }
        }
        if (shouldFinish) {
            finish();
        }
    }

    private void prepareTimeOut() {
        if (player_1 != null && player_2 != null && player_1.zone != null && player_2.zone != null) {
            if (player_1.totalDamageTaken < player_2.totalDamageTaken) {
                plWin = player_1;
                plLose = player_2;
            } else {
                plWin = player_2;
                plLose = player_1;
            }
        } else if (player_1 != null && player_1.zone == null) {
            plWin = player_2;
            plLose = player_1;
        } else if (player_2 != null && player_2.zone == null) {
            plWin = player_1;
            plLose = player_2;
        }
        typeEnd = 0;
    }

    private boolean checkDie() {
        try {
            if (player_2 != null && player_2.isDie()) {
                plWin = player_1;
                plLose = player_2;
                typeEnd = 2;
                return true;
            } else if (player_1 != null && player_1.isDie()) {
                plWin = player_2;
                plLose = player_1;
                typeEnd = 2;
                return true;
            }
        } catch (Exception e) {
        }
        return false;
    }

    private boolean checkLeaveMap() {
        try {
            if (player_2 == null || player_2.zone == null || !player_2.zone.equals(zone) || player_2.zone.map == null || player_2.zone.map.mapId != 51) {
                plWin = player_1;
                plLose = player_2;
                typeEnd = 3;
                return true;
            } else if (player_1 == null || player_1.zone == null || !player_1.zone.equals(zone) || player_1.zone.map == null || player_1.zone.map.mapId != 51) {
                plWin = player_2;
                plLose = player_1;
                typeEnd = 3;
                return true;
            }
        } catch (Exception e) {
        }
        return false;
    }

    private boolean fallOutCheck(Player pl) {
        return pl != null && pl.location != null && (pl.location.x < 158 || pl.location.x > 610 || pl.location.y > 320);
    }

    private boolean checkFallOut() {
        if (player_1 != null && player_2 != null && player_1.zone != null && player_2.zone != null) {
            if (fallOutCheck(player_1)) {
                plWin = player_2;
                plLose = player_1;
                typeEnd = 1;
                return true;
            } else if (fallOutCheck(player_2)) {
                plWin = player_1;
                plLose = player_2;
                typeEnd = 1;
                return true;
            }
        }
        return false;
    }

    public void finish() {
        final Player winner;
        final Player loser;
        final Player matchNpc;
        final int endType;
        synchronized (matchLock) {
            if (!finished.compareAndSet(false, true)) {
                WorldMartialArtsTournamentManager.gI().removeWMAT(this);
                return;
            }
            competing = false;
            winner = this.plWin;
            loser = this.plLose;
            matchNpc = this.npc;
            endType = this.typeEnd;
        }
        try {
            disposeDHVT(winner);
            disposeDHVT(loser);
            thongBao(winner, loser, endType);
            WorldMartialArtsTournamentManager mgr = WorldMartialArtsTournamentManager.gI();
            if (winner != null) {
                boolean isChampion = false;
                synchronized (mgr.stateLock) {
                    boolean isLastMatch = mgr.listWait.isEmpty()
                            && mgr.listTournaments.size() == 1
                            && mgr.listTournaments.contains(this);
                    mgr.removeWMAT(this);
                    if (TimeUtil.getCurrMin() <= ConstTournament.MINS_END) {
                        if (isLastMatch) {
                            isChampion = true;
                        } else if (!mgr.listWait.contains(winner.id)) {
                            mgr.listWait.add(winner.id);
                        }
                    }
                }
                if (isChampion) {
                    mgr.reward(winner);
                }
                winner.martialArtsTournamentWins++;
            } else {
                mgr.removeWMAT(this);
            }
            if (winner != null && winner.zone != null) {
                winner.thongBaoChangeMap = true;
                winner.textThongBaoChangeMap = ConstTournament.TEXT_THANG_VONG_NAY;
                PlayerService.gI().changeAndSendTypePK(winner, ConstPlayer.NON_PK);
                Service.gI().sendPlayerVS(winner, loser, (byte) 0);
            }
            if (loser != null && loser.zone != null) {
                loser.thongBaoThua = true;
                loser.textThongBaoThua = ConstTournament.TEXT_CHIA_BUON;
                PlayerService.gI().changeAndSendTypePK(loser, ConstPlayer.NON_PK);
                Service.gI().sendPlayerVS(loser, winner, (byte) 0);
            }
            Functions.sleep(250);
            if (winner != null && winner.inventory != null) {
                int gem = mgr.gem;
                int gold = mgr.gold;
                synchronized (winner.inventory) {
                    if (gold > 0) {
                        winner.inventory.gold = Math.min(Inventory.LIMIT_GOLD, winner.inventory.gold + gold);
                        Service.gI().sendThongBao(winner, "Bạn vừa nhận thưởng " + gold + " vàng");
                    } else if (gem > 0) {
                        winner.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) winner.inventory.gem + gem);
                        Service.gI().sendThongBao(winner, "Bạn vừa nhận thưởng " + gem + " ngọc");
                    }
                }
                Service.gI().sendMoney(winner);
                Service.gI().dropAndPickItem(winner, 190, Util.nextInt(10000, 1000000));
            }
            if (matchNpc != null && matchNpc.location != null) {
                Service.gI().setPos(matchNpc, matchNpc.location.x, 312);
                npcChat(matchNpc, winner, endType);
            }
            Functions.sleep(4750);

            if (winner != null && winner.zone != null) {
                winner.nPoint.setFullHpMp();
                PlayerService.gI().sendInfoHpMp(winner);
                Zone pl2z = ChangeMapService.gI().getMapCanJoin(winner, 52);
                if (pl2z != null) {
                    ChangeMapService.gI().changeMap(winner, pl2z, Util.nextInt(200, 500), 336);
                }
            }
            if (loser != null && loser.zone != null && loser.zone.map != null && loser.zone.map.mapId != loser.gender + 21 && loser.thongBaoThua) {
                Zone pl1z = ChangeMapService.gI().getMapCanJoin(loser, loser.gender + 21);
                if (pl1z != null) {
                    ChangeMapService.gI().changeMap(loser, pl1z, Util.nextInt(200, 500), 1);
                }
                if (loser.isDie()) {
                    Service.gI().hsChar(loser, loser.nPoint.hpMax, loser.nPoint.mpMax);
                }
            }
            if (matchNpc != null && matchNpc.location != null) {
                Service.gI().setPos(matchNpc, matchNpc.location.x, 112);
            }
        } catch (Exception e) {
        } finally {
            this.dispose();
        }
    }

    private void thongBao(Player winner, Player loser, int endType) {
        switch (endType) {
            case 0 -> {

            }
            case 1 -> {
            }
            case 2 -> {
                if (winner != null) {
                    Service.gI().sendThongBao(winner, ConstTournament.TEXT_DOI_THU_KIET_SUC);
                }
            }
            case 3 -> {
                if (winner != null) {
                    Service.gI().sendThongBao(winner, ConstTournament.TEXT_DOI_THU_BO_CUOC_ROI_MAP);
                }
                if (loser != null) {
                    Service.gI().sendThongBao(loser, ConstTournament.TEXT_XU_THUA_BO_CHAY);
                }
            }
        }
    }

    private void npcChat(Player matchNpc, Player winner, int endType) {
        if (matchNpc == null || winner == null) {
            return;
        }
        switch (endType) {
            case 0 -> {
                Service.gI().chat(matchNpc, ConstTournament.TEXT_NPC_CHAT_HET_GIO.replaceAll("%1", winner.name));
            }
            case 1 -> {
                Service.gI().chat(matchNpc, ConstTournament.TEXT_NPC_CHAT_ROI_DAI.replaceAll("%1", winner.name));
            }
            case 2 -> {
                Service.gI().chat(matchNpc, ConstTournament.TEXT_NPC_CHAT_DOI_THU_KIET_SUC.replaceAll("%1", winner.name));
            }
            case 3 -> {
                Service.gI().chat(matchNpc, ConstTournament.TEXT_NPC_CHAT_DOI_THU_BO_CUOC_ROI_MAP.replaceAll("%1", winner.name));
            }
        }
    }

    public void dispose() {
        final Player p1;
        final Player p2;
        final Player w;
        final Player l;
        synchronized (matchLock) {
            competing = false;
            finished.set(true);
            p1 = this.player_1;
            p2 = this.player_2;
            w = this.plWin;
            l = this.plLose;
            this.player_1 = null;
            this.player_2 = null;
            this.plWin = null;
            this.plLose = null;
            this.npc = null;
            this.zone = null;
        }
        disposeDHVT(p1);
        disposeDHVT(p2);
        disposeDHVT(w);
        disposeDHVT(l);
        if (p1 != null && p1.zone != null) {
            PlayerService.gI().changeAndSendTypePK(p1, ConstPlayer.NON_PK);
        }
        if (p2 != null && p2.zone != null) {
            PlayerService.gI().changeAndSendTypePK(p2, ConstPlayer.NON_PK);
        }
        WorldMartialArtsTournamentManager.gI().removeWMAT(this);
    }
}