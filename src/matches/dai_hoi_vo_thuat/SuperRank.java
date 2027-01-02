package matches.dai_hoi_vo_thuat;

import database.SuperRankDAO;
import managers.SuperRankManager;
import utils.Functions;
import boss.Boss;
import consts.BossStatus;
import boss.sieu_hang.Rival;
import consts.ConstPlayer;
import consts.ConstSuperRank;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lombok.Data;
import map.Zone;
import matches.DHVT;
import player.Player;
import server.Maintenance;
import server.ServerNotify;
import services.PlayerService;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;

@Data
public final class SuperRank implements Runnable {

    private Zone zone;
    private Player player;
    private Boss rival;
    private long playerId, rivalId;
    private volatile boolean isCompeting, win;
    private boolean rivalLeftOrDisposed;
    private boolean disposed;
    private int timeUp = 0, timeDown = 180, error = 0;
    private int rankWin, rankLose;
    private long matchStartMs;
    private long rivalInitialHp;
    private long playerInitialHp;
    private static final Object RANK_SWAP_LOCK = new Object();
    private static final ExecutorService threadPool = Executors.newFixedThreadPool(
            Math.max(4, Runtime.getRuntime().availableProcessors()),
            r -> {
                Thread t = new Thread(r, "SuperRank-Worker");
                t.setDaemon(true);
                return t;
            }
    );

    public SuperRank(Player player, long rivalId, Zone zone) {
        try {
            if (player == null || zone == null) {
                dispose();
                return;
            }
            this.player = player;
            this.zone = zone;
            this.playerId = player.id;
            this.rivalId = rivalId;
            this.player.isPKDHVT = true;

            Player rivalPlayer = SuperRankService.gI().loadPlayer(rivalId);
            if (rivalPlayer == null) {
                dispose();
                return;
            }
            rivalPlayer.nPoint.calPoint();
            this.rival = new Rival(player, rivalPlayer);

            this.rankLose = player.superRank.rank;
            this.rankWin = rivalPlayer.superRank.rank;

            updateZoneInfo(player, rivalPlayer);
            start();
        } catch (Exception e) {
            dispose();
        }
    }

    private void updateZoneInfo(Player p1, Player p2) {
        this.zone.isCompeting = true;
        this.zone.rank1 = p1.superRank.rank;
        this.zone.rank2 = p2.superRank.rank;
        this.zone.rankName1 = p1.name;
        this.zone.rankName2 = p2.name;
    }

    private void start() {
        if (player == null || zone == null || player.zone == null) {
            dispose();
            return;
        }
        isCompeting = true;
        if (player.zone.zoneId != zone.zoneId) {
            ChangeMapService.gI().changeZone(player, zone.zoneId);
        }
        threadPool.submit(this);
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning && isCompeting) {
            long start = System.currentTimeMillis();
            try {
                update();
            } catch (Exception e) {
                if (error++ < 5) {
                    e.printStackTrace();
                }
            }
            Functions.sleep(Math.max(1000 - (System.currentTimeMillis() - start), 10));
        }
    }

    private void update() {
        if (disposed || !isCompeting || win) {
            return;
        }

        if (timeUp < 5) {
            handleMatchStart();
            return;
        }

        if (timeDown-- > 0) {
            if (isPlayerAliveInZone()) {
                if (rival == null || rival.zone == null || rival.isDie()) {
                    handleWin();
                }
            } else {
                handleLose();
            }
        } else {
            handleLose();
        }
    }

    private void handleMatchStart() {
        switch (timeUp++) {
            case 0 -> {
                matchStartMs = System.currentTimeMillis();
                rivalInitialHp = (rival != null && rival.nPoint != null) ? rival.nPoint.hpMax : 0L;
                playerInitialHp = (player != null && player.nPoint != null) ? player.nPoint.hpMax : 0L;
                Service.gI().sendThongBao(player, "Trận đấu bắt đầu");
                Service.gI().setPos0(player, 334, 264);
                Service.gI().setPos0(rival, 434, 264);
            }
            case 2 ->
                Service.gI().chat(rival, ConstSuperRank.TEXT_SAN_SANG_CHUA);
            case 3 -> {
                Service.gI().chat(player, ConstSuperRank.TEXT_SAN_SANG);
                PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.PK_PVP);
                PlayerService.gI().changeAndSendTypePK(rival, ConstPlayer.PK_PVP);
                Service.gI().sendTypePK(player, rival);
                new DHVT(player, rival);
            }
            case 4 ->
                rival.changeStatus(BossStatus.ACTIVE);
        }
    }

    private boolean isPlayerAliveInZone() {
        return player != null && player.isPKDHVT && !player.lostByDeath && player.location != null
                && !player.isDie() && player.zone != null && player.zone.equals(zone);
    }

    private void handleWin() {
        win = true;
        try {
            finishCombat();
            updateResults(true);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            dispose();
        }
    }

    private void handleLose() {
        try {
            finishCombat();
            updateResults(false);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            dispose();
        }
    }

    private void disposeDHVT(Player p) {
        if (p != null && p.pvp instanceof DHVT dhvt) {
            dhvt.dispose();
        }
    }

    private void finishCombat() {
        Boss rivalToLeave = null;
        Player localPlayer = null;
        Zone localZone = null;
        synchronized (this) {
            if (rival != null && !rivalLeftOrDisposed) {
                rivalLeftOrDisposed = true;
                rivalToLeave = rival;
            }
            localPlayer = player;
            localZone = zone;
        }
        if (rivalToLeave != null) {
            disposeDHVT(rivalToLeave);
            rivalToLeave.leaveMap();
        }
        disposeDHVT(localPlayer);
        if (localPlayer != null && localPlayer.zone != null && localPlayer.zone.equals(localZone)) {
            if (localPlayer.isDie()) {
                Service.gI().hsChar(localPlayer, localPlayer.nPoint.hpMax, localPlayer.nPoint.mpMax);
            }
            PlayerService.gI().changeAndSendTypePK(localPlayer, ConstPlayer.NON_PK);
            Service.gI().sendPlayerVS(localPlayer, null, (byte) 0);
        }
    }

    private void updateResults(boolean playerWon) {
        long winnerId = playerWon ? playerId : rivalId;
        long loserId = playerWon ? rivalId : playerId;
        Player winner = server.Client.gI().getPlayer(winnerId);
        if (winner == null) {
            winner = SuperRankService.gI().loadPlayer(winnerId);
        }
        Player loser = server.Client.gI().getPlayer(loserId);
        if (loser == null) {
            loser = SuperRankService.gI().loadPlayer(loserId);
        }
        if (winner == null || loser == null) {
            return;
        }

        winner.superRank.win++;
        loser.superRank.lose++;

        Player challenger = playerWon ? winner : loser;

        synchronized (RANK_SWAP_LOCK) {
            int challengerLiveRank = challenger.superRank.rank;
            int rivalLiveRank = playerWon ? loser.superRank.rank : winner.superRank.rank;
            if (playerWon && rivalLiveRank < challengerLiveRank) {
                winner.superRank.rank = rivalLiveRank;
                loser.superRank.rank = challengerLiveRank;
                rankWin = rivalLiveRank;
                rankLose = challengerLiveRank;
            } else {
                rankWin = playerWon ? winner.superRank.rank : loser.superRank.rank;
                rankLose = playerWon ? loser.superRank.rank : winner.superRank.rank;
            }
        }

        winner.superRank.history("Hạ " + loser.name + "[" + rankLose + "]", System.currentTimeMillis());
        loser.superRank.history("Thua " + winner.name + "[" + rankWin + "]", System.currentTimeMillis());

        SuperRankDAO.updatePlayer(winner);
        SuperRankDAO.updatePlayer(loser);

        try {
            if (services.SeasonalPvpService.isEnabled()) {
                long durationMs = matchStartMs > 0L ? Math.max(1000L, System.currentTimeMillis() - matchStartMs) : 60_000L;
                long loserDmg;
                if (playerWon) {
                    loserDmg = (player != null && player.nPoint != null && playerInitialHp > 0L)
                            ? Math.max(1L, playerInitialHp - Math.max(0L, player.nPoint.hp))
                            : 1L;
                } else {
                    loserDmg = (rival != null && rival.nPoint != null && rivalInitialHp > 0L)
                            ? Math.max(1L, rivalInitialHp - Math.max(0L, rival.nPoint.hp))
                            : 1L;
                }
                services.SeasonalPvpService.gI().recordMatchResult(winner, loser, durationMs, loserDmg);
            }
            if (services.DailyRetentionService.gI().isAnyRetentionEnabled()) {
                if (winner.getSession() != null) {
                    services.DailyRetentionService.gI().incrementQuestProgressAsync(winner.getSession().userId, "W_PVP_5", 1);
                }
                if (loser.getSession() != null) {
                    services.DailyRetentionService.gI().incrementQuestProgressAsync(loser.getSession().userId, "W_PVP_5", 1);
                }
            }
        } catch (Exception ignored) {
        }

        if (playerWon) {
            if (rankWin <= 10) {
                ServerNotify.gI().notify(ConstSuperRank.TEXT_TOP_10.replaceAll("%1", winner.name).replaceAll("%2", rankWin + ""));
            }
            Service.gI().chat(player, ConstSuperRank.TEXT_THANG.replaceAll("%1", rankWin + ""));
        } else {
            Service.gI().chat(player, ConstSuperRank.TEXT_THUA);
        }
    }

    private void resetZoneInfo() {
        if (zone != null) {
            zone.isCompeting = false;
            zone.rank1 = -1;
            zone.rank2 = -1;
            zone.rankName1 = null;
            zone.rankName2 = null;
        }
    }

    public synchronized void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        isCompeting = false;
        if (player != null) {
            disposeDHVT(player);
            if (player.location != null) {
                Service.gI().setPos(player, Util.nextInt(250, 450), 360);
            }
            player.isPKDHVT = false;
        }
        resetZoneInfo();

        if (rival != null && !rivalLeftOrDisposed) {
            rivalLeftOrDisposed = true;
            disposeDHVT(rival);
            try {
                rival.leaveMap();
            } catch (Exception ignored) {
                try {
                    rival.dispose();
                } catch (Exception ignored2) {
                }
            } finally {
                boss.Boss_Manager.OtherBossManager.gI().removeBoss(rival);
            }
        }

        player = null;
        rival = null;
        zone = null;
        playerId = rivalId = -1;
        rankWin = rankLose = -1;
        SuperRankManager.gI().removeSPR(this);
    }

    public void shutdown() {
        // Không tắt static shared threadPool từ instance match để tránh làm hỏng các trận SuperRank khác.
    }
}
