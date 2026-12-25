package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class HungVuong extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.HUNG_VUONG, 520, 384);
        createNpc(5, ConstNpc.NOI_BANH, 660, 456);
        createNpc(0, ConstNpc.NOI_BANH, 880, 432);
        createNpc(7, ConstNpc.NOI_BANH, 940, 432);
        createNpc(14, ConstNpc.NOI_BANH, 850, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.THUY_TINH, 10);
    }
}
