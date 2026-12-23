package boss.heeters;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import map.ItemMap;
import player.Player;
import services.Service;

public class HeeterElec extends Boss {

    private long st;

    public HeeterElec() throws Exception {
        super(BossID.HEETER_ELEC, false, true, BossesData.HEETER_ELEC);
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 14, 1, x - 20, y, plKill.id));
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 15, 1, x, y, plKill.id));
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 2, x + 20, y, plKill.id));
        plKill.point_sukien1 += 2;
        Service.gI().sendThongBao(plKill, "Hạ thủ lĩnh Elec! +2 điểm Red Ribbon/Heeters!");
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
        if (utils.Util.canDoWithTime(st, 900_000L)) {
            this.leaveMapNew();
        }
    }
}
