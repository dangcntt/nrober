package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class TrungThu extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.NOI_BANH, 720, 408);
        createNpc(0, ConstNpc.NOI_BANH, 860, 432);
        createNpc(7, ConstNpc.NOI_BANH, 790, 432);
        createNpc(14, ConstNpc.NOI_BANH, 820, 408);
        createNpc(5, ConstNpc.TRUNG_THU, 780, 408);
        createNpc(0, ConstNpc.THO_DAI_CA, 800, 432);
        createNpc(7, ConstNpc.THO_DAI_CA, 730, 432);
        createNpc(14, ConstNpc.THO_DAI_CA, 760, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.KHIDOT, 10);
        createBoss(BossID.NGUYETTHAN, 10);
        createBoss(BossID.THO_DAI_CA_BOSS, 5);
    }
}
