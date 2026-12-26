package services_dungeon;

import map.phoban.DestronGas;
import clan.Clan;
import clan.ClanMember;
import java.util.ArrayList;
import java.util.List;
import map.Zone;
import player.Player;
import services.Service;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class DestronGasService {

    private static DestronGasService instance;

    public static DestronGasService gI() {
        if (instance == null) {
            instance = new DestronGasService();
        }
        return instance;
    }

    public List<DestronGas> khiGasHuyDiets;

    private DestronGasService() {
        this.khiGasHuyDiets = new ArrayList<>();
        for (int i = 0; i < DestronGas.AVAILABLE; i++) {
            this.khiGasHuyDiets.add(new DestronGas(i));
        }
    }

    public void addMapKhiGasHuyDiet(int id, Zone zone) {
        this.khiGasHuyDiets.get(id).getZones().add(zone);
    }

    public void openKhiGasHuyDiet(Player player, byte level) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan != null) {
            ClanMember cm = clan.getClanMember((int) player.id);
            if (cm != null) {
                if (cm.getNumDateFromJoinTimeToToday() < 2) {
                    Service.gI().sendThongBao(player, "Bạn cần ở trong bang tối thiểu 2 ngày mới có thể tham gia");
                    return;
                }
                if (clan.members.size() < DestronGas.N_PLAYER_CLAN) {
                    Service.gI().sendThongBao(player, "Bang hội phải có ít nhất " + DestronGas.N_PLAYER_CLAN + " thành viên mới có thể tham gia");
                    return;
                }
                boolean hasGas = false;
                synchronized (clan) {
                    if (clan.KhiGasHuyDiet == null) {
                        if (level >= 1 && level <= 110) {
                            if (clan.isLeader(player)) {
                                synchronized (this.khiGasHuyDiets) {
                                    DestronGas khiGasHuyDiet = null;
                                    for (DestronGas kghd : this.khiGasHuyDiets) {
                                        if (!kghd.isOpened && kghd.clan == null) {
                                            khiGasHuyDiet = kghd;
                                            break;
                                        }
                                    }
                                    if (khiGasHuyDiet != null) {
                                        boolean isNewDay = Util.isAfterMidnight(clan.lastTimeOpenKhiGasHuyDiet);
                                        if (!isNewDay && clan.timesPerDayKGHD >= 3) {
                                            Service.gI().sendThongBao(player, "Hãy chờ đến ngày mai");
                                            return;
                                        }
                                        khiGasHuyDiet.openKhiGasHuyDiet(player, clan, level);
                                        if (clan.KhiGasHuyDiet != null) {
                                            if (isNewDay) {
                                                clan.timesPerDayKGHD = 1;
                                            } else {
                                                clan.timesPerDayKGHD++;
                                            }
                                        }
                                    } else {
                                        Service.gI().sendThongBao(player, "Destron Gas đã đầy, hãy quay lại sau 30 phút");
                                        return;
                                    }
                                }
                            } else {
                                Service.gI().sendThongBao(player, "Chỉ bang chủ mới có thể mở Destron Gas");
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                    }
                    hasGas = clan.KhiGasHuyDiet != null;
                }
                if (hasGas && !player.idMark.isGoToKGHD()) {
                    player.idMark.setLastTimeGoToKGHD(System.currentTimeMillis());
                    player.idMark.setGoToKGHD(true);
                    player.type = 4;
                    player.maxTime = 5;
                    Service.gI().Transport(player, 1);
                }
            }
        }
    }
}
