package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class LunarNewYear extends Event {

    @Override
    public void npc() {
        createNpc(0, ConstNpc.DUONG_TANG, 1090, 432);
        createNpc(5, ConstNpc.DUONG_TANG, 1290, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.LAN_CON, 10);
    }
}
