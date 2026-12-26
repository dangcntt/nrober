package player;

import consts.ConstPlayer;
import lombok.Setter;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class Fusion {

    public static final int TIME_FUSION = 600000;

    @Setter
    private Player player;
    public byte typeFusion;
    public long lastTimeFusion;
    public Fusion(Player player) {
        this.player = player;
    }

    public void update() {
        if (typeFusion == ConstPlayer.LUONG_LONG_NHAT_THE && Util.canDoWithTime(lastTimeFusion, TIME_FUSION)) {
            if (this.player != null && this.player.pet != null) {
                this.player.pet.unFusion();
            } else {
                this.typeFusion = ConstPlayer.NON_FUSION;
            }
        }
    }
    
    public void dispose(){
        this.player = null;
    }

}
