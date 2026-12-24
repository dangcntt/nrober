package boss.red_ribbon;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class CellMax extends Boss {

    private long st;

    public CellMax() throws Exception {
        super(BossID.CELL_MAX, false, true, BossesData.CELL_MAX);
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 2, x, y, plKill.id));
        int[] buffs = {1150, 1151, 1152, 1153};
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, buffs[Util.nextInt(0, buffs.length - 1)], 1, x + 15, y, plKill.id));
        if (Util.isTrue(8, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 1600, 1, x - 15, y, plKill.id));
        }
        if (EventManager.FEATURE_UPGRADE_PLUS_10 && Util.isTrue(20, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x, y, plKill.id));
        }
        plKill.point_sukien1 += 2;
        Service.gI().sendThongBao(plKill, "Hạ Cell Max! +2 điểm Red Ribbon!");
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
