package event_list;

import consts.ConstNpc;
import event.Event;

public class InternationalWomensDay extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.EVENT, 550, 384);
        createNpc(0, ConstNpc.EVENT, 1030, 432);
        createNpc(7, ConstNpc.EVENT, 690, 432);
        createNpc(14, ConstNpc.EVENT, 710, 408);
    }
}
