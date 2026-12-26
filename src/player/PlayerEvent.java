package player;

import lombok.Getter;
import lombok.Setter;
import player.Player;

/**
 * @author By beardev
 */
@Setter
@Getter
public class PlayerEvent {
    private int eventPoint;
    private Player player;
    public int luotNhanNgocMienPhi = 1;
    public int luotNhanCapsuleBang = 1;

    public PlayerEvent(Player player) {
        this.player = player;
    }
    
    public void addEventPoint(int num) {
        eventPoint += num;
    }
    
    public void subEventPoint(int num) {
        if (num <= 0) {
            return;
        }
        eventPoint = Math.max(0, eventPoint - num);
    }

    public void update() {
       
    }

}
