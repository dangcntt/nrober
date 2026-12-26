package matches.dai_hoi_vo_thuat;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import map.Map;
import matches.giai_dau.The23rdMartialArtCongressManager;
import map.Zone;
import player.Player;
import matches.dai_hoi_vo_thuat.The23rdMartialArtCongress;
import network.Message;
import map.service.MapService;
import services.Service;
import map.service.ChangeMapService;

public class The23rdMartialArtCongressService {

    private static The23rdMartialArtCongressService i;
    private static final ScheduledExecutorService TIMEOUT_SCHED = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "DHVT23-Timeout");
        t.setDaemon(true);
        return t;
    });

    public static The23rdMartialArtCongressService gI() {
        if (i == null) {
            i = new The23rdMartialArtCongressService();
        }
        return i;
    }

    public boolean startChallenge(Player player) {
        if (player == null || player.location == null) {
            return false;
        }
        final Zone zone;
        final The23rdMartialArtCongress mc;
        synchronized (this) {
            if (The23rdMartialArtCongressManager.gI().plCheck(player)) {
                return false;
            }
            zone = getMapChallenge(129);
            if (zone == null) {
                return false;
            }
            mc = new The23rdMartialArtCongress();
            mc.setZone(zone);
            mc.setPlayer(player);
            mc.endChallenge = true;
            The23rdMartialArtCongressManager.gI().add(mc);
        }
        ChangeMapService.gI().changeMap(player, zone, player.location.x, 360);
        if (player.zone == null || !player.zone.equals(zone)) {
            mc.setZone(null);
            The23rdMartialArtCongressManager.gI().remove(mc);
            return false;
        }
        setTimeout(() -> {
            synchronized (mc) {
                try {
                    if (player.zone == null || !player.zone.equals(zone)) {
                        mc.setZone(null);
                        The23rdMartialArtCongressManager.gI().remove(mc);
                        return;
                    }
                    mc.setNpc(zone.getNpc());
                    mc.setRound(player.levelWoodChest);
                    mc.endChallenge = false;
                    mc.toTheNextRound();
                    if (mc.endChallenge) {
                        return;
                    }
                    Service.gI().sendThongBao(player, "Số thứ tự của ngươi là 1 chuẩn bị thi đấu nhé.");
                    Service.gI().releaseCooldownSkill(player);
                    player.isPKDHVT = true;
                    player.lastTimePKDHVT23 = System.currentTimeMillis();
                } catch (Exception e) {
                    mc.endChallenge();
                    The23rdMartialArtCongressManager.gI().remove(mc);
                }
            }
        }, 500);
        return true;
    }

    public static void setTimeout(Runnable runnable, int delay) {
        if (runnable == null) {
            return;
        }
        TIMEOUT_SCHED.schedule(() -> {
            try {
                runnable.run();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, Math.max(0, delay), TimeUnit.MILLISECONDS);
    }

    public void sendTypePK(Player player, Player boss) {
        if (player == null || boss == null) {
            return;
        }
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 35);
            msg.writer().writeInt((int) boss.id);
            msg.writer().writeByte(3);
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public Zone getMapChallenge(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.zones == null || map.zones.isEmpty()) {
            return null;
        }
        for (Zone z : map.zones) {
            if (z != null && z.getNumOfBosses() < 1 && The23rdMartialArtCongressManager.gI().getMC(z) == null) {
                return z;
            }
        }
        return null;
    }
}
