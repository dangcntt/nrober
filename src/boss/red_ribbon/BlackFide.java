package boss.red_ribbon;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class BlackFide extends Boss {

    private long st;

    public BlackFide() throws Exception {
        super(BossID.BLACK_FIDE, false, true, BossesData.BLACK_FIDE);
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 2, x, y, plKill.id));
        if (Util.isTrue(8, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 629, 1, x - 15, y, plKill.id));
        }
        if (Util.isTrue(8, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 1599, 1, x + 15, y, plKill.id));
        }
        if (EventManager.FEATURE_UPGRADE_PLUS_10 && Util.isTrue(25, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x, y, plKill.id));
        }
        plKill.point_sukien1 += 2;
        Service.gI().sendThongBao(plKill, "Hạ Black Fide! +2 điểm Red Ribbon!");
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
