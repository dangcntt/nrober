package services_dungeon;

import map.phoban.SnakeWay;
import clan.Clan;
import clan.ClanMember;
import java.util.ArrayList;
import java.util.List;
import map.Zone;
import player.Player;
import services.Service;
import map.service.ChangeMapService;
import utils.TimeUtil;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class SnakeWayService {

    private static SnakeWayService instance;

    public static SnakeWayService gI() {
        if (instance == null) {
            instance = new SnakeWayService();
        }
        return instance;
    }

    public List<SnakeWay> conDuongRanDocs;

    private SnakeWayService() {
        this.conDuongRanDocs = new ArrayList<>();
        for (int i = 0; i < SnakeWay.AVAILABLE; i++) {
            this.conDuongRanDocs.add(new SnakeWay(i));
        }
    }

    public void addMapConDuongRanDoc(int id, Zone zone) {
        this.conDuongRanDocs.get(id).getZones().add(zone);
    }

    public void openConDuongRanDoc(Player player, byte level) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan != null) {
            ClanMember cm = clan.getClanMember((int) player.id);
            if (cm != null) {
                if (cm.getNumDateFromJoinTimeToToday() < 2) {
                    return;
                }
                if (!player.joinCDRD && !Util.isTimeDifferenceGreaterThanNDays(player.lastTimeJoinCDRD, 7)) {
                    Service.gI().sendThongBao(player, "Vui lòng đợi " + TimeUtil.getDateLeft(player.lastTimeJoinCDRD, 7 * 24 * 60 * 60) + " nữa");
                    return;
                } else if (!player.joinCDRD) {
                    player.talkToThuongDe = false;
                    player.talkToThanMeo = false;
                }
                boolean hasCDRD = false;
                long lastOpenCDRD = 0;
                synchronized (clan) {
                    if (clan.ConDuongRanDoc == null) {
                        if (level >= 1 && level <= 110) {
                            synchronized (this.conDuongRanDocs) {
                                SnakeWay conDuongRanDoc = null;
                                for (SnakeWay cdrd : this.conDuongRanDocs) {
                                    if (!cdrd.isOpened && cdrd.clan == null) {
                                        conDuongRanDoc = cdrd;
                                        break;
                                    }
                                }
                                if (conDuongRanDoc != null) {
                                    conDuongRanDoc.openConDuongRanDoc(player, clan, level);
                                } else {
                                    Service.gI().sendThongBao(player, "Con đường rắn độc đã đầy, hãy quay lại sau 30 phút");
                                    return;
                                }
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                    }
                    if (clan.ConDuongRanDoc != null) {
                        hasCDRD = true;
                        lastOpenCDRD = clan.lastTimeOpenConDuongRanDoc;
                    }
                }
                if (hasCDRD) {
                    player.joinCDRD = true;
                    player.lastTimeJoinCDRD = lastOpenCDRD;
                    ChangeMapService.gI().changeMap(player, 143, -1, 1055 + (Util.nextInt(-10, 10)), 0);
                }
            }
        }
    }
}
