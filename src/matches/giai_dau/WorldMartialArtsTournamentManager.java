package matches.giai_dau;

import matches.dai_hoi_vo_thuat.WorldMartialArtsTournamentService;
import matches.dai_hoi_vo_thuat.WorldMartialArtsTournament;
import utils.Functions;
import consts.ConstTournament;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.NonNull;
import map.Map;
import map.Zone;
import player.Player;
import server.Client;
import server.Maintenance;
import map.service.MapService;
import services.Service;
import services.TaskService;
import utils.TimeUtil;
import utils.Util;

public class WorldMartialArtsTournamentManager implements Runnable {

    public List<Long> listReg = new CopyOnWriteArrayList<>();
    public List<Long> listWait = new CopyOnWriteArrayList<>();
    public List<String> listChamp = new CopyOnWriteArrayList<>();

    public String cupName;
    public String[] time;
    public int gem;
    public int gold;
    public int round;

    public long lastUpdateTime;
    public boolean canReg;
    public int nextTime;

    public int lastMins;

    public long lastWaitTime;
    public int waitTime;
    public long lastTime;

    public List<String> chatText;

    public final Object stateLock = new Object();
    public List<WorldMartialArtsTournament> listTournaments;
    private final Set<WorldMartialArtsTournament> finishingTournaments = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean endFinishTriggered = new AtomicBoolean(false);

    private static WorldMartialArtsTournamentManager instance;

    public static WorldMartialArtsTournamentManager gI() {
        if (instance == null) {
            instance = new WorldMartialArtsTournamentManager();
        }
        return instance;
    }

    public WorldMartialArtsTournamentManager() {
        listTournaments = new CopyOnWriteArrayList<>();
        chatText = new CopyOnWriteArrayList<>();
        lastTime = System.currentTimeMillis();
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            try {
                long start = System.currentTimeMillis();
                if (Util.isAfterMidnight(lastTime)) {
                    listChamp.clear();
                    lastTime = System.currentTimeMillis();
                }
                if (Util.canDoWithTime(lastUpdateTime, 1000)) {
                    lastUpdateTime = System.currentTimeMillis();
                    int tour = WorldMartialArtsTournamentService.getTournament();
                    canReg = TimeUtil.getCurrMin() < ConstTournament.MINS_MAX_CAN_REG && tour != -1;
                    if (tour != -1) {
                        gem = ConstTournament.tournamentGems[tour];
                        gold = ConstTournament.tournamentGolds[tour];
                        cupName = ConstTournament.tournamentNames[tour];
                        update();
                    }
                    nextTime = WorldMartialArtsTournamentService.getNextTournamentTime();
                }
                updateChatText();
                Functions.sleep(Math.max(1000 - (System.currentTimeMillis() - start), 10));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void updateChatText() {
        chatText.clear();
        chatText.add("Đại hội võ thuật thế giới là một giải đấu uy tín bậc nhất");

        if (listChamp.isEmpty()) {
            chatText.add("Với những đấu thủ huyền thoại như Sôn Gô Ku, Thiên Xin Hăng ... đã từng đạt chức vô địch");
        } else {
            chatText.add("Với những nhà vô địch giải trước là " + String.join(",", listChamp) + " ...");
        }

        if (canReg) {
            chatText.add("Bạn hãy nhanh chân đăng ký ngay bây giờ, giải đấu sẽ bắt đầu vào lúc " + TimeUtil.getCurrHour() + "h30");
        } else if (TimeUtil.getCurrMin() < ConstTournament.MINS_START) {
            chatText.add("Giải đấu tiếp theo sẽ diễn ra vào lúc " + WorldMartialArtsTournamentService.getNextTournamentTime() + "h");
        } else {
            chatText.add("Đang trong thời gian thi đấu, xin chờ đến " + WorldMartialArtsTournamentService.getNextTournamentTime() + "h để đăng ký");
        }
    }

    public void update() {
        if (TimeUtil.getCurrMin() > ConstTournament.MINS_END) {
            round = 0;
            synchronized (listReg) {
                listReg.clear();
                WorldMartialArtsTournamentService.clearRegFees();
            }
            synchronized (stateLock) {
                listWait.clear();
            }
            for (WorldMartialArtsTournament wmat : listTournaments) {
                if (wmat != null && !wmat.isFinished() && finishingTournaments.add(wmat)) {
                    Thread t = new Thread(wmat::finish, "WMAT-Finish");
                    t.setDaemon(true);
                    t.start();
                }
            }
            finishingTournaments.removeIf(w -> w == null || w.isFinished() || !listTournaments.contains(w));
        } else if (TimeUtil.getCurrMin() >= ConstTournament.MINS_START) {
            endFinishTriggered.set(false);
            Player plRw = null;
            boolean resolveLoneFinalist = false;
            synchronized (stateLock) {
                if (listWait.size() == 1 && listReg.isEmpty() && listTournaments.isEmpty()) {
                    Long winnerId = listWait.remove(0);
                    listWait.clear();
                    plRw = winnerId != null ? getPlayerById(winnerId) : null;
                    resolveLoneFinalist = true;
                }
            }
            if (resolveLoneFinalist) {
                if (plRw != null) {
                    reward(plRw);
                }
                return;
            }
            if (round > 0) {
                if (listWait.size() > 1 && listTournaments.isEmpty() && waitTime - (System.currentTimeMillis() - lastWaitTime) > 30000) {
                    lastWaitTime = System.currentTimeMillis();
                    waitTime = 30000;
                    sendWaitNotify();
                }
                synchronized (stateLock) {
                    if (listWait.size() > 1 && listReg.isEmpty() && listTournaments.isEmpty() && Util.canDoWithTime(lastWaitTime, waitTime)) {
                        listReg.addAll(listWait);
                        listWait.clear();
                    }
                }
                if (lastMins != TimeUtil.getCurrMin()) {
                    lastMins = TimeUtil.getCurrMin();
                    sendWaitNotify();
                }
            }
            if (!listReg.isEmpty() && listTournaments.isEmpty()) {
                round++;
                for (int i = listReg.size() - 1; i >= 0; i--) {
                    Player pl = getPlayerById(listReg.get(i));
                    if (pl != null && pl.zone != null) {
                        if (pl.zone.map.mapId != 52) {
                            Service.gI().sendThongBao(pl, ConstTournament.TEXT_TRUAT_QUYEN);
                            listReg.remove(i);
                        }
                    } else {
                        listReg.remove(i);
                    }
                }

                if (listReg.size() % 2 != 0) {
                    Player plHup = getPlayerById(listReg.remove(listReg.size() - 1));
                    if (plHup != null) {
                        listWait.add(plHup.id);
                        Service.gI().sendThongBao(plHup, ConstTournament.TEXT_DOI_THU_BO_CUOC);                        
                    
                    }
                }

                for (int i = 0; i < listReg.size() - 1; i += 2) {
                    Player p1 = getPlayerById(listReg.get(i));
                    Player p2 = getPlayerById(listReg.get(i + 1));
                    Zone z = getZoneTournament();
                    if (p1 == null || p2 == null || z == null) {
                        if (p1 != null && p1.zone != null && p1.zone.map.mapId == 52 && !listWait.contains(p1.id)) {
                            listWait.add(p1.id);
                            Service.gI().sendThongBao(p1, "Đang chờ ghép cặp đấu tiếp theo, vui lòng đợi...");
                        }
                        if (p2 != null && p2.zone != null && p2.zone.map.mapId == 52 && !listWait.contains(p2.id)) {
                            listWait.add(p2.id);
                            Service.gI().sendThongBao(p2, "Đang chờ ghép cặp đấu tiếp theo, vui lòng đợi...");
                        }
                        continue;
                    }
                    WorldMartialArtsTournament wmat = new WorldMartialArtsTournament(p1, p2, z);
                    addWMAT(wmat);
                    wmat.startMatch();
                }
                lastWaitTime = System.currentTimeMillis();
                waitTime = 240000;
                synchronized (listReg) {
                    listReg.clear();
                    WorldMartialArtsTournamentService.clearRegFees();
                }
            }
        } else {
            round = 0;
            if (lastMins != TimeUtil.getCurrMin()) {
                lastMins = TimeUtil.getCurrMin();
                for (int i = listReg.size() - 1; i >= 0; i--) {
                    try {
                        Player pl = getPlayerById(listReg.get(i));
                        if (pl != null && pl.zone != null) {
                            Service.gI().sendThongBao(pl, "Trận đấu của bạn sẽ diễn ra trong vòng " + (ConstTournament.MINS_START - TimeUtil.getCurrMin()) + " phút nữa");
                        }
                    } catch (Exception e) {
                    }
                }
            }
        }
    }

    public void sendWaitNotify() {
        if (!listWait.isEmpty()) {
            for (int i = listWait.size() - 1; i >= 0; i--) {
                try {
                    Player pl = getPlayerById(listWait.get(i));
                    if (pl != null && pl.zone != null) {
                        Service.gI().sendThongBao(pl, "Trận đấu của bạn sẽ diễn ra trong vòng " + TimeUtil.getTimeLeft(lastWaitTime, waitTime / 1000) + " nữa");
                    }
                } catch (Exception e) {
                }
            }
        }
    }

    public void reward(Player pl) {
        if (pl == null) {
            return;
        }
        listChamp.add(pl.name);
        synchronized (listReg) {
            listReg.clear();
            WorldMartialArtsTournamentService.clearRegFees();
        }
        synchronized (stateLock) {
            listWait.clear();
        }
        Service.gI().dropAndPickItem(pl, 77, 50);
        Service.gI().sendThongBao(pl, ConstTournament.TEXT_VO_DICH);
        for (int i = 220; i < 225; i++) {
            Service.gI().dropAndPickItemDNC(pl, i);
        }
        int tour = WorldMartialArtsTournamentService.getTournament();
        String tourName = (tour >= 0 && tour < ConstTournament.tournamentNames.length)
                ? ConstTournament.tournamentNames[tour]
                : "Đại hội võ thuật";
        String msg = ConstTournament.TEXT_KHOE_VO_DICH.replaceAll("%1", pl.name).replaceAll("%2", tourName);
        Service.gI().sendThongBaoToAnotherNotMe(pl, msg);
    }

    public void addWMAT(WorldMartialArtsTournament wmat) {
        if (wmat != null && !wmat.isFinished()) {
            listTournaments.add(wmat);
        }
    }

    public void removeWMAT(WorldMartialArtsTournament wmat) {
        listTournaments.remove(wmat);
    }

    public boolean checkPlayer(long id) {
        return listWait.contains(id);
    }

    public Zone getZoneTournament() {
        Map map = MapService.gI().getMapById(51);
        Zone zone = null;
        try {
            if (map != null) {
                int zoneId = 0;
                while (zoneId < map.zones.size()) {
                    Zone zonez = map.zones.get(zoneId);
                    if (getWMAT(zonez) == null) {
                        zone = zonez;
                        break;
                    }
                    zoneId++;
                }
            }
        } catch (Exception e) {
        }
        return zone;
    }

    public WorldMartialArtsTournament getWMAT(@NonNull Zone zone) {
        for (WorldMartialArtsTournament wmat : listTournaments) {
            if (wmat != null && wmat.zone != null && wmat.zone.equals(zone)) {
                return wmat;
            }
        }
        return null;
    }

    public Player getPlayerById(long id) {
        try {
            return Client.gI().getPlayer(id);
        } catch (Exception e) {
        }
        return null;
    }
}
