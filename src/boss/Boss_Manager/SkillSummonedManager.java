package boss.Boss_Manager;

import boss.Boss;
import server.Maintenance;
import server.ServerManager;
import utils.Functions;
import utils.Logger;

public class SkillSummonedManager extends BossManager {

    private static SkillSummonedManager instance;

    public static SkillSummonedManager gI() {
        if (instance == null) {
            instance = new SkillSummonedManager();
        }
        return instance;
    }

    @Override
    public void run() {
        while (ServerManager.isRunning && !Maintenance.isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (Boss boss : this.bosses) {
                    if (boss == null) {
                        continue;
                    }
                    try {
                        boss.update();
                    } catch (Exception e) {
                        Logger.logException(SkillSummonedManager.class, e);
                    }
                }
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
                Logger.logException(SkillSummonedManager.class, e);
            }
        }
    }
}
