package player_badges;

import java.util.ArrayList;
import player.Player;

/**
 *
 * @author By beardev
 * 
 */

public class BadgesData {

    public int idBadGes; // id danh hiệu
    public long timeofUseBadges; // hạn sử dụng danh hiệu
    public boolean isUse;

    public BadgesData() {
        idBadGes = -1;
        timeofUseBadges = -1;
        isUse = false;
    }

    public BadgesData(int id, long time, boolean isuse) {
        idBadGes = id;
        timeofUseBadges = time;
        isUse = isuse;
    }

    public BadgesData(Player player, int id, int days) {
        this(player, id, days, true);
    }

    public BadgesData(Player player, int id, int days, boolean autoEquip) {
        idBadGes = id;
        long safeDays = Math.max(0, days);
        timeofUseBadges = System.currentTimeMillis() + safeDays * 86_400_000L;
        java.util.List<BadgesData> list = player.dataBadges;
        if (list == null) {
            synchronized (player) {
                if (player.dataBadges == null) {
                    player.dataBadges = new ArrayList<>();
                }
                list = player.dataBadges;
            }
        }
        synchronized (list) {
            if (autoEquip) {
                for (BadgesData data2 : list) {
                    if (data2 != null) {
                        data2.isUse = false;
                    }
                }
                isUse = true;
            } else {
                boolean hasActive = false;
                for (BadgesData data2 : list) {
                    if (data2 != null && data2.isUse) {
                        hasActive = true;
                        break;
                    }
                }
                isUse = !hasActive;
            }
            list.add(this);
        }
    }

    @Override
    public String toString() {
        return "{\"idBadGes\":" + idBadGes + ",\"timeofUseBadges\":" + timeofUseBadges + ",\"isUse\":" + isUse + "}";
    }
}
