package matches.dai_hoi_vo_thuat;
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

    public static The23rdMartialArtCongressService gI() {
        if (i == null) {
            i = new The23rdMartialArtCongressService();
        }
        return i;
    }

    public boolean startChallenge(Player player) {
        if (player == null || player.location == null || The23rdMartialArtCongressManager.gI().plCheck(player)) {
            return false;
        }
        Zone zone = getMapChallenge(129);
        if (zone == null) {
            return false;
        }
        ChangeMapService.gI().changeMap(player, zone, player.location.x, 360);
        if (player.zone == null || !player.zone.equals(zone)) {
            return false;
        }
        setTimeout(() -> {
            if (player == null || player.zone == null || !player.zone.equals(zone) || The23rdMartialArtCongressManager.gI().plCheck(player)) {
                return;
            }
            The23rdMartialArtCongress mc = new The23rdMartialArtCongress();
            mc.setZone(zone);
            mc.setPlayer(player);
            mc.setNpc(zone.getNpc());
            mc.setRound(player.levelWoodChest);
            mc.toTheNextRound();
            The23rdMartialArtCongressManager.gI().add(mc);
            Service.gI().sendThongBao(player, "Số thứ tự của ngươi là 1 chuẩn bị thi đấu nhé.");
            Service.gI().releaseCooldownSkill(player);
            player.isPKDHVT = true;
            player.lastTimePKDHVT23 = System.currentTimeMillis();
            mc.endChallenge = false;
        }, 500);
        return true;
    }

    public static void setTimeout(Runnable runnable, int delay) {
        new Thread(() -> {
            try {
                Thread.sleep(delay);
                runnable.run();
            } catch (Exception e) {
            }
        }).start();
    }

    public void sendTypePK(Player player, Player boss) {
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
        Zone map = MapService.gI().getMapWithRandZone(mapId);
        if (map != null && map.getNumOfBosses() < 1) {
            return map;
        }
        return null;
    }
}
