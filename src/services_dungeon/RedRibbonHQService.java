package services_dungeon;

import map.phoban.RedRibbonHQ;
import map.Zone;
import player.Player;
import services.Service;
import map.service.ChangeMapService;
import java.util.ArrayList;
import java.util.List;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class RedRibbonHQService {

    private static RedRibbonHQService instance;

    public static RedRibbonHQService gI() {
        if (RedRibbonHQService.instance == null) {
            RedRibbonHQService.instance = new RedRibbonHQService();
        }
        return RedRibbonHQService.instance;
    }

    public List<RedRibbonHQ> doanhTrais;

    private RedRibbonHQService() {
        this.doanhTrais = new ArrayList<>();
        for (int i = 0; i < RedRibbonHQ.AVAILABLE; i++) {
            this.doanhTrais.add(new RedRibbonHQ(i));
        }
    }

    public void addMapDoanhTrai(int id, Zone zone) {
        this.doanhTrais.get(id).getZones().add(zone);
    }

    public void joinDoanhTrai(Player pl) {
        if (pl.clan == null) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        if (pl.clan.haveGoneDoanhTrai && !Util.isAfterMidnight(pl.clan.lastTimeOpenDoanhTrai)) {
            Service.gI().sendThongBao(pl, "Vui lòng chờ đến ngày mai");
            return;
        }
        if (pl.clanMember.getNumDateFromJoinTimeToToday() < 1) {
            return;
        }
        boolean alreadyOpen = false;
        synchronized (pl.clan) {
            if (pl.clan.haveGoneDoanhTrai && !Util.isAfterMidnight(pl.clan.lastTimeOpenDoanhTrai)) {
                Service.gI().sendThongBao(pl, "Vui lòng chờ đến ngày mai");
                return;
            }
            if (pl.clan.doanhTrai != null) {
                alreadyOpen = true;
            } else {
                RedRibbonHQ doanhTrai = null;
                for (RedRibbonHQ dt : this.doanhTrais) {
                    if (dt.getClan() == null) {
                        doanhTrai = dt;
                        break;
                    }
                }
                if (doanhTrai == null) {
                    Service.gI().sendThongBao(pl, "Doanh trại đã đầy, hãy quay lại vào lúc khác!");
                    return;
                }
                doanhTrai.openDoanhTrai(pl);
            }
        }
        if (alreadyOpen) {
            pl.lastTimeJoinDT = System.currentTimeMillis();
            if (pl.clan.doanhTrai != null) {
                pl.clan.doanhTrai.updateHPDame();
            }
            ChangeMapService.gI().changeMapInYard(pl, 53, -1, 60);
        }
    }
}
