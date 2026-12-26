package player_badges;

import player.Player;

/**
 *
 * @author By beardev
 * 
 */

public class BadgesService {

    public static void turnOnBadges(Player player, int id) {
        if (player == null || player.dataBadges == null) {
            return;
        }
        synchronized (player.dataBadges) {
            for (BadgesData data : player.dataBadges) {
                if (data == null) {
                    continue;
                }
                data.isUse = (data.idBadGes == id);
            }
        }
    }

}
