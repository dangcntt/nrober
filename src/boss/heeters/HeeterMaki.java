package boss.heeters;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import consts.BossStatus;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class HeeterMaki extends Boss {

    private long st;

    public HeeterMaki() throws Exception {
        super(BossID.HEETER_MAKI, false, true, BossesData.HEETER_MAKI);
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, Util.isTrue(50, 100) ? 15 : 16, 1, x, y, plKill.id));
        if (Util.isTrue(70, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 1, x + 15, y, plKill.id));
        }
        plKill.point_sukien1 += 1;
        Service.gI().sendThongBao(plKill, "+1 điểm Red Ribbon/Heeters!");
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900_000L)) {
            this.leaveMapNew();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }

    @Override
    public void doneChatE() {
        if (this.parentBoss == null || this.parentBoss.bossAppearTogether == null
                || this.parentBoss.currentLevel < 0
                || this.parentBoss.currentLevel >= this.parentBoss.bossAppearTogether.length
                || this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel] == null) {
            return;
        }
        for (Boss boss : this.parentBoss.bossAppearTogether[this.parentBoss.currentLevel]) {
            if (boss != null && boss.id == BossID.HEETER_GAS && !boss.isDie()) {
                boss.changeStatus(BossStatus.ACTIVE);
                break;
            }
        }
    }
}
