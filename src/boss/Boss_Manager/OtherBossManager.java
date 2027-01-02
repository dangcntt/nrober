package boss.Boss_Manager;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import boss.Boss;
import consts.BossStatus;
import server.Maintenance;
import server.ServerManager;
import utils.Functions;
import utils.Logger;

public class OtherBossManager extends BossManager {

    private static OtherBossManager instance;

    public static OtherBossManager gI() {
        if (instance == null) {
            instance = new OtherBossManager();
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
                    if (boss.nPoint == null) {
                        this.removeBoss(boss);
                        continue;
                    }
                    try {
                        boss.update();
                    } catch (Exception e) {
                        Logger.logException(OtherBossManager.class, e,
                                "OtherBossManager error on " + boss.getClass().getSimpleName()
                                + " id=" + boss.id + " status=" + boss.bossStatus);
                        if (boss.bossStatus == BossStatus.LEAVE_MAP || boss.nPoint == null) {
                            this.removeBoss(boss);
                        }
                    }
                }
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
                Logger.logException(OtherBossManager.class, e);
            }
        }
    }

}
