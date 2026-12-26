package services_dungeon;

import boss.ma_vuong_picolo.Pocolo;
import consts.ConstNpc;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import map.Zone;
import mob.Mob;
import player.Player;
import server.Client;
import services.EffectSkillService;
import map.service.MapService;
import map.service.NpcService;
import services.PlayerService;
import services.Service;
import map.service.ChangeMapService;
import utils.Logger;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class SuperDivineWaterService {

    private static final long ZONE_RESERVATION_TTL_MS = 10_000L;

    private static final class ZoneReservation {
        final long playerId;
        final long reservedAt;

        ZoneReservation(long playerId, long reservedAt) {
            this.playerId = playerId;
            this.reservedAt = reservedAt;
        }
    }

    private static SuperDivineWaterService instance;
    private final List<Zone> zones = new ArrayList<>();
    private final Object zoneAllocLock = new Object();
    private final Map<Zone, ZoneReservation> zoneReservations = new HashMap<>();

    public static SuperDivineWaterService gI() {
        if (instance == null) {
            instance = new SuperDivineWaterService();
        }
        return instance;
    }

    public void addZone(Zone zone) {
        synchronized (this.zoneAllocLock) {
            this.zones.add(zone);
        }
    }

    public void joinMapThanhThuy(Player player) {
        if (player == null) {
            return;
        }
        if (player.winSTT && !Util.isAfterMidnight(player.lastTimeWinSTT)) {
            Service.gI().sendThongBao(player, "Hãy gặp thần mèo Karin để sử dụng");
            return;
        } else if (player.winSTT && Util.isAfterMidnight(player.lastTimeWinSTT)) {
            player.winSTT = false;
            player.callBossPocolo = false;
            player.zoneSieuThanhThuy = null;
        }
        Zone zoneJoin = null;
        synchronized (this.zoneAllocLock) {
            long now = System.currentTimeMillis();
            if (player.zoneSieuThanhThuy != null) {
                zoneJoin = player.zoneSieuThanhThuy;
            } else {
                for (Zone zone : this.zones) {
                    if (zone == null || zone.getNumOfPlayers() + zone.getNumOfBosses() != 0) {
                        continue;
                    }
                    ZoneReservation res = this.zoneReservations.get(zone);
                    if (res != null && res.playerId != player.id) {
                        Player owner = Client.gI().getPlayer(res.playerId);
                        if (owner != null && owner.zoneSieuThanhThuy == zone
                                && now - res.reservedAt < ZONE_RESERVATION_TTL_MS) {
                            continue;
                        }
                    }
                    zoneJoin = zone;
                    break;
                }
            }
            if (zoneJoin != null) {
                player.zoneSieuThanhThuy = zoneJoin;
                this.zoneReservations.put(zoneJoin, new ZoneReservation(player.id, now));
            }
        }
        if (zoneJoin != null) {
            init(zoneJoin, player);
            EffectSkillService.gI().setPKSTT(player, 900000);
            ChangeMapService.gI().changeMap(player, zoneJoin, 70, 336);
        } else {
            Service.gI().sendThongBao(player, "Vui lòng thử lại sau ít phút!");
        }
    }

    public void init(Zone zone, Player player) {
        Player mc = zone.getNpc();
        if (mc != null) {
            Service.gI().setPos(mc, 100, 336);
        }
        player.zoneSieuThanhThuy = zone;
        long totalDamage = 0;
        long totalHp = 0;

        totalDamage += player.nPoint.dame / 2;
        totalHp += player.nPoint.hpMax / 2;

        for (Mob mob : zone.mobs) {
            switch (mob.tempId) {
                case 26:
                    mob.point.dame = (int) Math.min(totalHp * 150 / 100, 2_147_483_647L);
                    mob.point.maxHp = (int) Math.min(totalDamage * 150 / 100, 2_147_483_647L);
                    break;
                case 25:
                    mob.point.dame = (int) Math.min(totalHp * 2, 2_147_483_647L);
                    mob.point.maxHp = (int) Math.min(totalDamage * 2, 2_147_483_647L);
                    break;
                default:
                    mob.point.dame = (int) Math.min(totalHp, 2_147_483_647L);
                    mob.point.maxHp = (int) Math.min(totalDamage, 2_147_483_647L);
                    break;
            }
            mob.lvMob = 0;
            mob.hoiSinh();
            mob.hoiSinhMobTayKarin();
        }
    }

    public void update(Player player) {
        try {
            if (player != null && player.zone != null && player.zone.map != null
                    && player.isPl() && MapService.gI().isMapSieuThanhThuy(player.zone.map.mapId)
                    && player.zone == player.zoneSieuThanhThuy) {
                if (!player.callBossPocolo) {
                    boolean allCharactersDead = true;
                    for (Mob mob : player.zone.mobs) {
                        if (!mob.isDie()) {
                            allCharactersDead = false;
                            break;
                        }
                    }
                    if (allCharactersDead) {
                        try {
                            long bossDamage = Math.min((long) (player.nPoint.dame), 200_000_000L);
                            long bossMaxHealth = Math.min(((long) player.nPoint.hpMax * 5), 2_147_483_647L);
                            new Pocolo(
                                    player.zone,
                                    player,
                                    (int) bossDamage,
                                    (int) bossMaxHealth
                            );
                            player.callBossPocolo = true;
                        } catch (Exception e) {
                            Logger.logException(SuperDivineWaterService.class, e, "spawn Pocolo failed for player " + player.id);
                        }
                    }
                } else if (player.winSTT && Util.canDoWithTime(player.lastTimeWinSTT, 3500)) {
                    if (Util.canDoWithTime(player.lastTimeUpdateSTT, 10000)) {
                        Player mc = player.zone.getNpc();
                        if (mc != null) {
                            int x = player.location.x + Util.nextInt(-50, 50);
                            int y = 336;
                            PlayerService.gI().playerMove(mc, x, y);
                        }
                        if (player.isDie()) {
                            Service.gI().hsChar(player, player.nPoint.hpMax, player.nPoint.mpMax);
                        }
                        NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_SIEU_THAN_THUY, 2119, "Để tôi đưa cậu về", "Đồng ý", "Từ chối");
                        player.lastTimeUpdateSTT = System.currentTimeMillis();
                    }
                }
                if (!player.effectSkill.isPKSTT) {
                    ChangeMapService.gI().changeMap(player, player.gender + 21, -1, -1, 1);
                }
            }
        } catch (Exception e) {
        }
    }
}
