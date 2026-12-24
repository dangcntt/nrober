package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class HungVuong extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.HUNG_VUONG, 680, 408);
        createNpc(5, ConstNpc.NOI_BANH, 720, 408);
        createNpc(0, ConstNpc.NOI_BANH, 860, 432);
        createNpc(7, ConstNpc.NOI_BANH, 790, 432);
        createNpc(14, ConstNpc.NOI_BANH, 820, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.THUY_TINH, 10);
    }
}
