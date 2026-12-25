package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class TrungThu extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.NOI_BANH, 660, 456);
        createNpc(0, ConstNpc.NOI_BANH, 880, 432);
        createNpc(7, ConstNpc.NOI_BANH, 940, 432);
        createNpc(14, ConstNpc.NOI_BANH, 850, 408);
        createNpc(5, ConstNpc.TRUNG_THU, 1530, 408);
        createNpc(0, ConstNpc.THO_DAI_CA, 820, 432);
        createNpc(7, ConstNpc.THO_DAI_CA, 750, 432);
        createNpc(14, ConstNpc.THO_DAI_CA, 780, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.KHIDOT, 10);
        createBoss(BossID.NGUYETTHAN, 10);
        createBoss(BossID.THO_DAI_CA_BOSS, 5);
    }
}
