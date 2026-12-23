package boss.red_ribbon;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class Gamma1 extends Boss {

    private long st;

    public Gamma1() throws Exception {
        super(BossID.GAMMA_1, false, true, BossesData.GAMMA_1);
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 1, x, y, plKill.id));
        int[] buffs = {1150, 1151, 1152, 1153};
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, buffs[Util.nextInt(0, buffs.length - 1)], 1, x + 15, y, plKill.id));
        if (Util.isTrue(5, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 1602, 1, x - 15, y, plKill.id));
        }
        plKill.point_sukien1 += 1;
        Service.gI().sendThongBao(plKill, "Hạ Gamma 1! +1 điểm Red Ribbon!");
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
