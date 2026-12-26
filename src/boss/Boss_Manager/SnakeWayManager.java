package boss.Boss_Manager;

import boss.Boss;
import server.Maintenance;
import server.ServerManager;
import utils.Functions;
import utils.Logger;

public class SnakeWayManager extends BossManager {

    private static SnakeWayManager instance;

    public static SnakeWayManager gI() {
        if (instance == null) {
            instance = new SnakeWayManager();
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
                        Logger.logException(SnakeWayManager.class, e);
                    }
                }
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
                Logger.logException(SnakeWayManager.class, e);
            }
        }
    }
}
