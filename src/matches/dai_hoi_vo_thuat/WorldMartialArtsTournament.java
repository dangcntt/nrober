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
import utils.Util;

public final class WorldMartialArtsTournament implements Runnable {

    public Player player_1;
    public Player player_2;
    public Zone zone;
    public Player npc;
    public int timeUp;
    public int timeDown;
    public volatile boolean competing;
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final AtomicBoolean started = new AtomicBoolean(false);
    public Player plWin;
    public Player plLose;
    public int typeEnd;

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
        if (timeUp < 23) {
            switch (timeUp) {
                case 6 -> {
                    Service.gI().chat(npc, "Trận đấu giữa " + player_1.name + " và " + player_2.name + " sắp diễn ra");
                    Service.gI().setPos0(player_1, 328, 312);
                    Service.gI().setPos0(player_2, 443, 312);
                    player_1.nPoint.setFullHpMp();
                    PlayerService.gI().sendInfoHpMp(player_1);
                    player_2.nPoint.setFullHpMp();
                    PlayerService.gI().sendInfoHpMp(player_2);
                }
                case 9 ->
                    Service.gI().chat(npc, "Xin quý vị khán giả cho 1 tràng pháo tay cổ vũ cho 2 đấu thủ nào");
                case 11 ->
                    Service.gI().chat(npc, "Mọi người hãy ổn định chỗ ngồi, trận đấu sẽ bắt đầu sau 3 giây nữa");
                case 13 ->
                    Service.gI().chat(npc, "3");
                case 15 ->
                    Service.gI().chat(npc, "2");
                case 17 ->
                    Service.gI().chat(npc, "1");
                case 19 ->
                    Service.gI().chat(npc, "Trận đấu bắt đầu");
                case 22 -> {
                    try {
                        Service.gI().setPos(npc, npc.location.x, 10000);
                        Service.gI().setPos0(player_1, 328, 312);
                        Service.gI().setPos0(player_2, 443, 312);
                        PlayerService.gI().changeAndSendTypePK(player_1, ConstPlayer.PK_PVP);
                        PlayerService.gI().changeAndSendTypePK(player_2, ConstPlayer.PK_PVP);
                        Service.gI().sendPVP(player_1, player_2);
                        Service.gI().sendPVP(player_2, player_1);
                        new DHVT(player_1, player_2);
                    } catch (Exception e) {
                        leaveMap();
                    }
                    timeDown = 181;
                }
            }
            timeUp++;
            leaveMap();
        } else if (timeDown > 0) {
            timeDown--;
            fallOut();
            die();
            leaveMap();
        } else {
            timeOut();
        }
    }

    private void timeOut() {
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
        finish();
    }

    private void die() {
        try {
            if (player_2.isDie()) {
                plWin = player_1;
                plLose = player_2;
                typeEnd = 2;
                finish();
            } else if (player_1.isDie()) {
                plWin = player_2;
                plLose = player_1;
                typeEnd = 2;
                finish();
            }
        } catch (Exception e) {
        }
    }

    private void leaveMap() {
        try {
            if (player_2 == null || player_2.zone == null || !player_2.zone.equals(zone) || player_2.zone.map.mapId != 51) {
                plWin = player_1;
                plLose = player_2;
                typeEnd = 3;
                finish();
            } else if (player_1 == null || player_1.zone == null || !player_1.zone.equals(zone) || player_1.zone.map.mapId != 51) {
                plWin = player_2;
                plLose = player_1;
                typeEnd = 3;
                finish();
            }
        } catch (Exception e) {
        }
    }

    private boolean fallOutCheck(Player pl) {
        return pl.location.x < 158 || pl.location.x > 610 || pl.location.y > 320;
    }

    private void fallOut() {
        if (player_1 != null && player_2 != null && player_1.zone != null && player_2.zone != null) {
            if (fallOutCheck(player_1)) {
                plWin = player_2;
                plLose = player_1;
                typeEnd = 1;
                finish();
            } else if (fallOutCheck(player_2)) {
                plWin = player_1;
                plLose = player_2;
                typeEnd = 1;
                finish();
            }
        }
    }

    public void finish() {
        if (!finished.compareAndSet(false, true)) {
            WorldMartialArtsTournamentManager.gI().removeWMAT(this);
            return;
        }
        try {
            Player winner = this.plWin;
            Player loser = this.plLose;
            Player matchNpc = this.npc;
            thongBao();
            if (winner != null) {
                if (WorldMartialArtsTournamentManager.gI().listWait.isEmpty() && WorldMartialArtsTournamentManager.gI().listTournaments.size() == 1) {
                    WorldMartialArtsTournamentManager.gI().reward(winner);
                } else {
                    WorldMartialArtsTournamentManager.gI().listWait.add(winner.id);
                }
                winner.martialArtsTournamentWins++;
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
            if (winner != null) {
                int gem = WorldMartialArtsTournamentManager.gI().gem;
                int gold = WorldMartialArtsTournamentManager.gI().gold;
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
            if (matchNpc != null) {
                Service.gI().setPos(matchNpc, matchNpc.location.x, 312);
                npcChat();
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
            if (loser != null && loser.zone != null && loser.zone.map.mapId != loser.gender + 21 && loser.thongBaoThua) {
                Zone pl1z = ChangeMapService.gI().getMapCanJoin(loser, loser.gender + 21);
                if (pl1z != null) {
                    ChangeMapService.gI().changeMap(loser, pl1z, Util.nextInt(200, 500), 1);
                }
                if (loser.isDie()) {
                    Service.gI().hsChar(loser, loser.nPoint.hpMax, loser.nPoint.mpMax);
                }
            }
            if (matchNpc != null) {
                Service.gI().setPos(matchNpc, matchNpc.location.x, 112);
            }
        } catch (Exception e) {
        } finally {
            this.dispose();
        }
    }

    private void thongBao() {
        switch (typeEnd) {
            case 0 -> {

            }
            case 1 -> {
            }
            case 2 -> {
                if (plWin != null) {
                    Service.gI().sendThongBao(plWin, ConstTournament.TEXT_DOI_THU_KIET_SUC);
                }
            }
            case 3 -> {
                if (plWin != null) {
                    Service.gI().sendThongBao(plWin, ConstTournament.TEXT_DOI_THU_BO_CUOC_ROI_MAP);
                }
                if (plLose != null) {
                    Service.gI().sendThongBao(plLose, ConstTournament.TEXT_XU_THUA_BO_CHAY);
                }
            }
        }
    }

    private void npcChat() {
        if (npc == null || plWin == null) {
            return;
        }
        switch (typeEnd) {
            case 0 -> {
                Service.gI().chat(npc, ConstTournament.TEXT_NPC_CHAT_HET_GIO.replaceAll("%1", plWin.name));
            }
            case 1 -> {
                Service.gI().chat(npc, ConstTournament.TEXT_NPC_CHAT_ROI_DAI.replaceAll("%1", plWin.name));
            }
            case 2 -> {
                Service.gI().chat(npc, ConstTournament.TEXT_NPC_CHAT_DOI_THU_KIET_SUC.replaceAll("%1", plWin.name));
            }
            case 3 -> {
                Service.gI().chat(npc, ConstTournament.TEXT_NPC_CHAT_DOI_THU_BO_CUOC_ROI_MAP.replaceAll("%1", plWin.name));
            }
        }
    }

    public void dispose() {
        competing = false;
        finished.set(true);
        if (player_1 != null && player_1.zone != null) {
            PlayerService.gI().changeAndSendTypePK(player_1, ConstPlayer.NON_PK);
        }
        if (player_2 != null && player_2.zone != null) {
            PlayerService.gI().changeAndSendTypePK(player_2, ConstPlayer.NON_PK);
        }
        player_1 = null;
        player_2 = null;
        plWin = null;
        plLose = null;
        npc = null;
        zone = null;
        WorldMartialArtsTournamentManager.gI().removeWMAT(this);
    }
}