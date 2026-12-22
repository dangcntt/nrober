package event_list;


import boss.BossID;
import event.Event;

public class Default extends Event {

    @Override
    public void boss() {
        createBoss(BossID.BROLY, 30);
    }

}
