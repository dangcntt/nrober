package managers;

import models.ShenronEvent;
import utils.Functions;
import utils.Util;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import server.Maintenance;

public class ShenronEventManager implements Runnable {

    private static ShenronEventManager instance;
    private long lastUpdate;
    private static final List<ShenronEvent> list = new CopyOnWriteArrayList<>();
    private volatile boolean isRunning;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static ShenronEventManager gI() {
        if (instance == null) {
            instance = new ShenronEventManager();
        }
        return instance;
    }

    private ShenronEventManager() {
        isRunning = true;
        executor.submit(this);
    }

    @Override
    public void run() {
        while (isRunning && !Maintenance.isRunning) {
            try {
                long start = System.currentTimeMillis();
                update();
                long timeUpdate = System.currentTimeMillis() - start;
                Functions.sleep(Math.max(1000 - timeUpdate, 10));
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void update() {
        if (Util.canDoWithTime(lastUpdate, 1000)) {
            lastUpdate = System.currentTimeMillis();
            for (ShenronEvent se : list) {
                if (se == null) {
                    continue;
                }
                try {
                    se.update();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void add(ShenronEvent se) {
        if (se != null) {
            list.add(se);
        }
    }

    public void remove(ShenronEvent se) {
        list.remove(se);
    }

    public void stop() {
        isRunning = false;
        executor.shutdownNow();
    }
}
