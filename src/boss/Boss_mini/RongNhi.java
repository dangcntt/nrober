package boss.Boss_mini;

import boss.Boss;
import boss.BossData;
import boss.BossID;
import boss.BossesData;
import consts.BossStatus;
import consts.ConstPlayer;
import java.util.Random;
import map.ItemMap;
import map.service.ChangeMapService;
import map.service.MapService;
import map.Zone;
import player.Player;
import services.PlayerService;
import services.Service;
import services.SkillService;
import services.TaskService;
import skill.Skill;
import utils.Util;

/**
 *
 * @author By beardev
 */
public class RongNhi extends Boss {

    private long st;

    public RongNhi() throws Exception {
        super(BossID.RONG_NHI, true, true, BossesData.RONG_NHI);
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null) {
            return;
        }
        if (Util.isTrue(20, 100)) {
            int[] items = Util.isTrue(20, 100) ? new int[]{1821} : new int[]{18, 19, 20};
            int randomItem = items[new Random().nextInt(items.length)];
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, randomItem, 1,
                    this.location.x, this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24), plKill.id));
            if (plKill.event != null) {
                int diem = 5;
                plKill.event.addEventPoint(diem);
                Service.gI().sendThongBao(plKill, "+5 Point");
            }
        }
    }

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900000)) {
            this.changeStatus(BossStatus.LEAVE_MAP);
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }
}
