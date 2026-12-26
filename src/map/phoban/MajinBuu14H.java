package map.phoban;
import utils.Functions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Data;
import map.Zone;
import map.MaBuHold;
import player.Player;
import server.Maintenance;
import map.service.MapService;
import map.service.ChangeMapService;
import utils.TimeUtil;

@Data
public final class MajinBuu14H implements Runnable {

    public static final int AVAILABLE = 7;
    public int id;
    public final List<Zone> zones;

    public MajinBuu14H(int id) {
        this.id = id;
        this.zones = new CopyOnWriteArrayList<>();
        this.init();
    }

    public void init() {
        Thread thread = new Thread(this, "MajinBuu 14H - Id : " + id);
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            try {
                long startTime = System.currentTimeMillis();
                update();
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - startTime), 10));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void update() {
        if (!TimeUtil.isMabu14HOpen()) {
            finish();
            return;
        }
        for (Zone zone : zones) {
            if (zone == null) {
                continue;
            }
            for (MaBuHold hold : zone.maBuHolds) {
                if (hold.player != null && hold.player.maBuHold == null && hold.player.zone != null) {
                    hold.player = null;
                }
            }
        }
    }

    public MaBuHold getMaBuHold() {
        for (Zone zone : this.zones) {
            if (zone != null && zone.map != null && zone.map.mapId == 128) {
                for (MaBuHold hold : zone.maBuHolds) {
                    if (hold.player == null) {
                        return hold;
                    }
                }
            }
        }
        return null;
    }

    public Zone getMapById(int mapId) {
        for (Zone zone : this.zones) {
            if (zone != null && zone.map != null && zone.map.mapId == mapId) {
                return zone;
            }
        }
        return null;
    }

    private void finish() {
        for (Zone zone : zones) {
            if (zone == null) {
                continue;
            }
            List<Player> playersSnapshot = new ArrayList<>(zone.getPlayers());
            for (int i = playersSnapshot.size() - 1; i >= 0; i--) {
                kickOut(playersSnapshot.get(i));
            }
        }
    }

    private void kickOut(Player player) {
        if (player == null || player.zone == null || player.zone.map == null) {
            return;
        }
        if (MapService.gI().isMapMabu2H(player.zone.map.mapId) && !player.isAdmin()) {
            ChangeMapService.gI().changeMapBySpaceShip(player, player.gender + 21, -1, 336);
        }
    }

}
