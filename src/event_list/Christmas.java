package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class Christmas extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.ONG_GIA_NOEL, 880, 408);
        createNpc(0, ConstNpc.CAY_THONG_NOEL, 320, 432);
        createNpc(7, ConstNpc.CAY_THONG_NOEL, 430, 432);
        createNpc(14, ConstNpc.CAY_THONG_NOEL, 520, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.ONG_GIA_NOEL, 30);
        createBoss(BossID.GOKU_SANTA, 3);
        createBoss(BossID.CHI_CHI_TUAN_LOC, 3);
    }
}
