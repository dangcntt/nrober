package player;

import consts.ConstAchievement;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import player_system.Template.AchievementQuest;
import player_system.Template.AchievementTemplate;
import server.Manager;

/**
 *
 * @author By beardev
 * 
 */

public class Achievement {

    private Player player;

    @Getter
    private List<AchievementQuest> achievementList;

    public Achievement(Player player) {
        this.player = player;
        this.achievementList = new ArrayList<>();
    }

    public void add(AchievementQuest achievement) {
        this.achievementList.add(achievement);
    }

    public AchievementQuest get(int index) {
        return index >= 0 && index < achievementList.size() ? achievementList.get(index) : null;
    }

    public long getCompleted(int index) {
        AchievementQuest aq = get(index);
        if (aq != null) {
            switch (index) {
                case 0, 1, 16 -> {
                    if (player != null && player.nPoint != null) {
                        aq.completed = player.nPoint.power;
                    }
                }
                case 2 -> {
                    if (player != null && player.magicTree != null) {
                        aq.completed = player.magicTree.level;
                    }
                }
                case ConstAchievement.HOAT_DONG_CHAM_CHI -> {
                    return aq.completed / (60 * 60 * 1000);
                }
            }
            return aq.completed;
        }
        return 0;
    }

    public boolean isFinish(int index, long maxCount) {
        AchievementQuest aq = get(index);
        return aq != null && (aq.isRecieve || getCompleted(index) >= maxCount);
    }

    public boolean isRecieve(int index) {
        AchievementQuest aq = get(index);
        return aq != null && aq.isRecieve;
    }

    public boolean canReward(int index) {
        if (Manager.ACHIEVEMENT_TEMPLATE == null || index < 0 || index >= Manager.ACHIEVEMENT_TEMPLATE.size()) {
            return false;
        }
        AchievementQuest aq = get(index);
        AchievementTemplate at = Manager.ACHIEVEMENT_TEMPLATE.get(index);
        return aq != null && at != null && !aq.isRecieve && getCompleted(index) >= at.maxCount;
    }

    public void done(int index, long completed) {
        if (index >= 0 && index < achievementList.size()) {
            AchievementQuest aq = get(index);
            if (aq == null) {
                return;
            }
            long updated;
            if (completed > 0 && aq.completed > Long.MAX_VALUE - completed) {
                updated = Long.MAX_VALUE;
            } else if (completed < 0 && aq.completed < Long.MIN_VALUE - completed) {
                updated = Long.MIN_VALUE;
            } else {
                updated = aq.completed + completed;
            }
            achievementList.set(index, new AchievementQuest(updated, aq.isRecieve));
        }
    }

    public void doneNotAdd(int index, long completed) {
        if (index >= 0 && index < achievementList.size()) {
            achievementList.set(index, new AchievementQuest(completed, get(index).isRecieve));
        }
    }

    public void reward(int index) {
        if (index >= 0 && index < achievementList.size()) {
            achievementList.set(index, new AchievementQuest(get(index).completed, true));
        }
    }

    public void dispose() {
        if (achievementList != null) {
            achievementList.clear();
            achievementList = null;
        }
        player = null;
    }

}
