package event_list;

import boss.BossID;
import consts.ConstNpc;
import event.Event;

public class Christmas extends Event {

    @Override
    public void npc() {
        createNpc(5, ConstNpc.ONG_GIA_NOEL, 1285, 408);
        createNpc(0, ConstNpc.CAY_THONG_NOEL, 510, 432);
        createNpc(7, ConstNpc.CAY_THONG_NOEL, 210, 432);
        createNpc(14, ConstNpc.CAY_THONG_NOEL, 155, 408);
    }

    @Override
    public void boss() {
        createBoss(BossID.ONG_GIA_NOEL, 30);
        createBoss(BossID.GOKU_SANTA, 3);
        createBoss(BossID.CHI_CHI_TUAN_LOC, 3);
    }
}
