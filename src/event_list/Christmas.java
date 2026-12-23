package event_list;

import boss.BossID;
import event.Event;

public class Christmas extends Event {

    @Override
    public void boss() {
        createBoss(BossID.ONG_GIA_NOEL, 30);
        createBoss(BossID.GOKU_SANTA, 3);
        createBoss(BossID.CHI_CHI_TUAN_LOC, 3);
    }
}
