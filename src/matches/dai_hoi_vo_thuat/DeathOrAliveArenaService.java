package matches.dai_hoi_vo_thuat;
import matches.dai_hoi_vo_thuat.DeathOrAliveArena;
import matches.giai_dau.DeathOrAliveArenaManager;
import map.Zone;
import player.Player;
import network.Message;
import consts.ConstNpc;
import java.io.IOException;
import map.Map;
import npc.Npc;
import map.service.NpcManager;
import map.service.MapService;
import services.Service;
import map.service.ChangeMapService;
import static utils.Util.setTimeout;

public class DeathOrAliveArenaService {

    private static DeathOrAliveArenaService i;

    public static DeathOrAliveArenaService gI() {
        if (i == null) {
            i = new DeathOrAliveArenaService();
        }
        return i;
    }

    public void startChallenge(Player player) {
        if (player == null || player.inventory == null || player.location == null) {
            return;
        }
        Npc baHatMit = NpcManager.getNpc(ConstNpc.BA_HAT_MIT);
        if (baHatMit == null) {
            return;
        }
        final Zone zone;
        final DeathOrAliveArena vdst;
        synchronized (this) {
            zone = getMapChallenge(112);
            if (zone == null) {
                return;
            }
            synchronized (player.inventory) {
                long cost = Math.max(0L, player.thoiVangVoDaiSinhTu);
                if (player.inventory.gold < cost) {
                    Service.gI().sendThongBao(player, "Bạn không có đủ vàng!");
                    return;
                }
                player.inventory.gold -= cost;
                player.thoiVangVoDaiSinhTu += 10;
                player.lastTimePKVoDaiSinhTu = System.currentTimeMillis();
            }
            vdst = new DeathOrAliveArena();
            vdst.setPlayer(player);
            vdst.setNpc(baHatMit);
            vdst.setRound(0);
            vdst.setZone(zone);
            vdst.setTimeTotal(0);
            vdst.endChallenge = true;
            DeathOrAliveArenaManager.gI().add(vdst);
        }
        Service.gI().sendMoney(player);
        if (!zone.equals(player.zone)) {
            ChangeMapService.gI().changeMap(player, zone, player.location.x, 408);
        }
        setTimeout(() -> {
            synchronized (vdst) {
                try {
                    if (player.zone == null || !player.zone.equals(zone)) {
                        vdst.setZone(null);
                        DeathOrAliveArenaManager.gI().remove(vdst);
                        return;
                    }
                    vdst.endChallenge = false;
                    vdst.toTheNextRound();
                    if (vdst.endChallenge) {
                        return;
                    }
                    baHatMit.npcChat(player, "Số thứ tự của ngươi là 1 chuẩn bị thi đấu nhé.");
                    Service.gI().releaseCooldownSkill(player);
                    player.isPKDHVT = true;
                    player.lastTimePKDHVT23 = System.currentTimeMillis();
                } catch (Exception e) {
                    vdst.endChallenge();
                    DeathOrAliveArenaManager.gI().remove(vdst);
                }
            }
        }, 500);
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
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public Zone getMapChallenge(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        Zone zone = null;
        try {
            if (map != null) {
                int zoneId = 0;
                while (zoneId < map.zones.size()) {
                    Zone zonez = map.zones.get(zoneId);
                    if (DeathOrAliveArenaManager.gI().getVDST(zonez) == null) {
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
}
