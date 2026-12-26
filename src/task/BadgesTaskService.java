package task;

import task.BadgesTask;
import player.Player;
import player_badges.BadgesData;
import server.Manager;
import task.BadgesTaskTemplate;

/**
 *
 * @author By beardev
 * 
 */

public class BadgesTaskService {

    public static void createAndResetTask(Player player) {
        player.dataTaskBadges.clear();
        for (BadgesTaskTemplate BTT : Manager.TASKS_BADGES_TEMPLATE) {
            BadgesTask data = new BadgesTask();
            data.id = BTT.id;
            data.count = 0;
            data.countMax = BTT.count;
            data.idBadgesReward = BTT.idbadgesReward;
            player.dataTaskBadges.add(data);
        }
    }

    public static void updateDoneTask(Player player) {
        if (player == null || player.dataTaskBadges == null || player.dataBadges == null) {
            return;
        }
        synchronized (player.dataBadges) {
            for (BadgesTask data : player.dataTaskBadges) {
                if (data == null || !data.isDone()) {
                    continue;
                }
                boolean alreadyOwned = false;
                for (BadgesData bg : player.dataBadges) {
                    if (bg != null && bg.idBadGes == data.idBadgesReward) {
                        alreadyOwned = true;
                        break;
                    }
                }
                if (alreadyOwned) {
                    continue;
                }
                BadgesData danhHieu = new BadgesData(player, data.idBadgesReward, 30);
                player.dataBadges.add(danhHieu);
                data.count = 0;
            }
        }
    }

    public static void updateCountBagesTask(Player player, int id, int amount) {
        if (player == null || player.dataTaskBadges == null || amount <= 0) {
            return;
        }
        for (BadgesTask data : player.dataTaskBadges) {
            if (data != null && data.id == id) {
                long updated = (long) data.count + amount;
                data.count = (int) Math.min(updated, data.countMax);
                break;
            }
        }
    }

    public static int sendPercenBadgesTask(Player player, int idBadgesReward) {
        for (BadgesTask data : player.dataTaskBadges) {
            if (data.idBadgesReward == idBadgesReward) {
                if (data.getPercentProcess() > 0) {
                    return data.getPercentProcess();
                } else {
                    return 0;
                }
            }
        }
        return 0;
    }

    public static int sendDay(Player player, int id) {
        if (player == null || player.dataBadges == null) {
            return 0;
        }
        synchronized (player.dataBadges) {
            for (BadgesData data : player.dataBadges) {
                if (data != null && data.idBadGes == id) {
                    long timeDifference = data.timeofUseBadges - System.currentTimeMillis();
                    return (int) (timeDifference / (24 * 60 * 60 * 1000L));
                }
            }
        }
        return 0;
    }

}
