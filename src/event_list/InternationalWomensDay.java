package event_list;

import consts.ConstNpc;
import event.Event;

public class InternationalWomensDay extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.EVENT, 760, 408);
        createNpc(0, ConstNpc.EVENT, 740, 432);
        createNpc(7, ConstNpc.EVENT, 670, 432);
        createNpc(14, ConstNpc.EVENT, 700, 408);
    }
}
