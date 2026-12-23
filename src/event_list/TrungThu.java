package event_list;

import boss.BossID;
import event.Event;

public class TrungThu extends Event {

    @Override
    public void boss() {
        createBoss(BossID.KHIDOT, 10);
        createBoss(BossID.NGUYETTHAN, 10);
        createBoss(BossID.THO_DAI_CA_BOSS, 5);
    }
}
