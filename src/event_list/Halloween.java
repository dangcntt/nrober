package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class Halloween extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.EVENT, 550, 384);
        createNpc(0, ConstNpc.EVENT, 1030, 432);
        createNpc(7, ConstNpc.EVENT, 690, 432);
        createNpc(14, ConstNpc.EVENT, 710, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.BIMA, 10);
        createBoss(BossID.MATROI, 10);
        createBoss(BossID.DOI, 10);
    }
}
