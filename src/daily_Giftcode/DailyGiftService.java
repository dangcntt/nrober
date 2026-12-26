package daily_Giftcode;

import java.util.ArrayList;
import player.Player;

public class DailyGiftService {

    public static boolean checkDailyGift(Player player, byte id) {
        if (player == null || player.dailyGiftData == null) {
            return false;
        }
        synchronized (player.dailyGiftData) {
            for (DailyGiftData data : player.dailyGiftData) {
                if (data != null && data.id == id && !data.daNhan) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void updateDailyGift(Player player, byte id) {
        if (player == null || player.dailyGiftData == null) {
            return;
        }
        synchronized (player.dailyGiftData) {
            for (DailyGiftData data : player.dailyGiftData) {
                if (data != null && data.id == id && !data.daNhan) {
                    data.daNhan = true;
                    break;
                }
            }
        }
    }

    public static void addAndReset(Player player) {
        if (player == null) {
            return;
        }
        if (player.dailyGiftData == null) {
            player.dailyGiftData = new ArrayList<>();
        }
        synchronized (player.dailyGiftData) {
            player.dailyGiftData.clear();
            for (byte i = 0; i < 2; i++) {
                DailyGiftData data = new DailyGiftData();
                data.id = i;
                data.daNhan = false;
                player.dailyGiftData.add(data);
            }
        }
    }

}
