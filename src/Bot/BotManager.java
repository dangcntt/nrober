package Bot;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import server.ServerManager;
import utils.Logger;

public class BotManager implements Runnable {

    public static BotManager i;

    public List<Bot> bot = new CopyOnWriteArrayList<>();

    public static BotManager gI() {
        if (i == null) {
            i = new BotManager();
        }
        return i;
    }

    public void reload() {
        // UI hook; the existing runtime bot lifecycle remains unchanged.
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                long st = System.currentTimeMillis();

                for (Bot b : this.bot) {
                    if (b != null) {
                        try {
                            b.update();
                        } catch (Exception e) {
                            Logger.logException(BotManager.class, e);
                        }
                    }
                }

                long timeLeft = 150 - (System.currentTimeMillis() - st);
                if (timeLeft > 0) {
                    Thread.sleep(timeLeft);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

}
