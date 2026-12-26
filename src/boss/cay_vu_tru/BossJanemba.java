package boss.cay_vu_tru;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import java.time.LocalTime;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class BossJanemba extends Boss {

    private long st;

    public BossJanemba() throws Exception {
        super(BossID.JANEMBA_BOSS, false, true, BossesData.JANEMBA_BOSS);
    }

    private boolean isRiftPeakHour() {
        int hour = LocalTime.now().getHour();
        return hour == 0 || hour == 6 || hour == 12 || hour == 18;
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || this.zone.map == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        boolean peak = isRiftPeakHour();
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, peak ? 2 : 1, x, y, plKill.id));
        int[] buffs = {1150, 1151, 1152, 1153};
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, buffs[Util.nextInt(0, buffs.length - 1)], 1, x + 15, y, plKill.id));
        int pts = peak ? 2 : 1;
        plKill.point_sukien2 += pts;
        Service.gI().sendThongBao(plKill, (peak ? "[Khe nứt Địa ngục] " : "") + "Hạ Janemba! +" + pts + " điểm Hủy Diệt!");
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void autoLeaveMap() {
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
            return;
        }
        if (Util.canDoWithTime(st, 900_000L)) {
            this.leaveMapNew();
        }
    }
}
