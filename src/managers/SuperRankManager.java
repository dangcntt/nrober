package managers;

import matches.dai_hoi_vo_thuat.SuperRank;
import utils.Functions;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.NonNull;
import map.Zone;
import player_system.Template.WaitSuperRank;
import player.Player;
import server.Client;
import server.Maintenance;

public class SuperRankManager implements Runnable {

    private final List<WaitSuperRank> waitList;

    private final List<SuperRank> list;

    private static SuperRankManager instance;

    public static SuperRankManager gI() {
        if (instance == null) {
            instance = new SuperRankManager();
        }
        return instance;
    }

    public SuperRankManager() {
        waitList = new CopyOnWriteArrayList<>();
        list = new CopyOnWriteArrayList<>();
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            long startTime = System.currentTimeMillis();
            try {
                for (WaitSuperRank wsp : waitList) {
                    if (wsp == null) {
                        waitList.remove(wsp);
                        continue;
                    }
                    Player wPl = Client.gI().getPlayer(wsp.playerId);
                    if (wPl != null && wPl.zone != null && wPl.zone.map != null && wPl.zone.map.mapId == 113) {
                        if (!SPRCheck(wPl.zone)) {
                            list.add(new SuperRank(wPl, wsp.rivalId, wPl.zone));
                            waitList.remove(wsp);
                        }
                    } else {
                        waitList.remove(wsp);
                    }
                }

            } catch (Exception e) {
            e.printStackTrace();
            }

            long elapsedTime = System.currentTimeMillis() - startTime;
            long sleepTime = 500 - elapsedTime;
            Functions.sleep(Math.max(sleepTime, 10));
        }
    }

    public boolean canCompete(Player player) {
        return !currentlyCompeting(player.id) && !awaitingCompetition(player.id);
    }

    public boolean currentlyCompeting(long playerId) {
        for (SuperRank spr : list) {
            if (spr != null && (spr.getPlayerId() == playerId || spr.getRivalId() == playerId)) {
                return true;
            }
        }
        return false;
    }

    public boolean awaitingCompetition(long playerId) {
        for (WaitSuperRank wspr : waitList) {
            if (wspr != null && (wspr.playerId == playerId || wspr.rivalId == playerId)) {
                return true;
            }
        }
        return false;
    }

    public boolean awaiting(Player player) {
        if (player == null) {
            return false;
        }
        for (WaitSuperRank wspr : waitList) {
            if (wspr != null && wspr.playerId == player.id) {
                return true;
            }
        }
        return false;
    }

    public boolean SPRCheck(@NonNull Zone zone) {
        for (SuperRank spr : list) {
            if (spr != null && spr.getZone() != null && spr.getZone().equals(zone)) {
                return true;
            }
        }
        return false;
    }

    public int ordinal(long id) {
        int index = 0;
        for (WaitSuperRank wspr : waitList) {
            if (wspr != null && wspr.playerId == id) {
                return index + 1;
            }
            index++;
        }
        return -1;
    }

    public String getCompeting(long plId) {
        for (SuperRank spr : list) {
            if (spr == null) {
                continue;
            }
            if (spr.getPlayerId() == plId) {
                Player rival = spr.getRival();
                Zone zone = spr.getZone();
                if (rival != null && zone != null) {
                    return "VS " + rival.name + " kv: " + zone.zoneId;
                }
            } else if (spr.getRivalId() == plId) {
                Player player = spr.getPlayer();
                Zone zone = spr.getZone();
                if (player != null && zone != null) {
                    return "VS " + player.name + " kv: " + zone.zoneId;
                }
            }
        }
        return "";
    }

    public void addSPR(SuperRank spr) {
        if (spr != null) {
            list.add(spr);
        }
    }

    public void removeSPR(SuperRank spr) {
        list.remove(spr);
    }

    public void addWSPR(long playerId, long rivalId) {
        waitList.add(new WaitSuperRank(playerId, rivalId));
    }

}