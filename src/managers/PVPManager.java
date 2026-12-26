package managers;

import matches.PVP;
import player.Player;
import utils.Functions;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PVPManager implements Runnable {

    private static PVPManager i;
    private final List<PVP> pvps;
    private volatile boolean isRunning;
    private ExecutorService executor = Executors.newSingleThreadExecutor();

    public static PVPManager gI() {
        if (i == null) {
            i = new PVPManager();
        }
        return i;
    }

    public PVPManager() {
        this.pvps = new CopyOnWriteArrayList<>();
        this.isRunning = true;
        executor.submit(this); 
    }

    public void removePVP(PVP pvp) {
        this.pvps.remove(pvp);
    }

    public void addPVP(PVP pvp) {
        if (pvp != null) {
            this.pvps.add(pvp);
        }
    }

    public PVP getPVP(Player player) {
        if (player == null) {
            return null;
        }
        for (PVP pvp : this.pvps) {
            if (pvp != null && ((pvp.p1 != null && pvp.p1.equals(player)) || (pvp.p2 != null && pvp.p2.equals(player)))) {
                return pvp;
            }
        }
        return null;
    }

    @Override
    public void run() {
        this.update();
    }

    private void update() {
        while (isRunning) {
            try {
                long st = System.currentTimeMillis();
                for (PVP pvp : pvps) {
                    if (pvp != null) {
                        pvp.update();
                    }
                }
                Functions.sleep(Math.max(1000 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void stop() {
        this.isRunning = false;
        executor.shutdownNow();
    }

}
