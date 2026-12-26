package matches;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import managers.PVPManager;
import map.Zone;
import matches.PVP;
import matches.TYPE_LOSE_PVP;
import matches.TYPE_PVP;
import player.Enemy;
import player.Location;
import player.Player;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;

public class TraThu extends PVP {

    private static final ScheduledExecutorService TRATHU_SCHED = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "TraThu-Sched");
        t.setDaemon(true);
        return t;
    });

    public TraThu(Player p1, Player p2) {
        this(p1, p2, true);
    }

    public TraThu(Player p1, Player p2, boolean autoStart) {
        super(TYPE_PVP.TRA_THU, p1, p2, false);
        if (autoStart) {
            startAndRegister();
        }
    }

    public synchronized boolean startAndRegister() {
        if (disposed) {
            return false;
        }
        this.start();
        if (!this.disposed) {
            PVPManager.gI().addPVP(this);
            return true;
        }
        return false;
    }

    @Override
    public synchronized void start() {
        if (disposed || p1 == null || p2 == null || p1.zone == null || p2.zone == null || p2.location == null) {
            this.dispose();
            return;
        }
        final Player localP1 = this.p1;
        final Player localP2 = this.p2;
        final Zone targetZone = localP2.zone;
        final Location targetLocation = localP2.location;
        if (!localP1.zone.equals(targetZone)) {
            localP1.changeMapVIP = true;
            ChangeMapService.gI().changeMap(localP1,
                    targetZone,
                    targetLocation.x + Util.nextInt(-5, 5), targetLocation.y);
            if (localP1.zone == null || localP2.zone == null || !localP1.zone.equals(localP2.zone)) {
                this.dispose();
                return;
            }
        }
        Service.gI().sendThongBao(localP2, "Có người đang đến tìm bạn để trả thù");
        Service.gI().chat(localP1, "Mày tới số rồi con ạ!");
        TRATHU_SCHED.schedule(() -> {
            synchronized (TraThu.this) {
                try {
                    if (disposed || p1 == null || p2 == null || p1.pvp != TraThu.this || p2.pvp != TraThu.this
                            || p1.zone == null || p2.zone == null || p2.location == null) {
                        this.dispose();
                        return;
                    }
                    super.start();
                } catch (Exception e) {
                    e.printStackTrace();
                    this.dispose();
                }
            }
        }, 3, TimeUnit.SECONDS);
    }

    @Override
    public void finish() {

    }

    @Override
    public void update() {

    }

    @Override
    public void reward(Player plWin) {

    }

    @Override
    public void sendResult(Player plLose, TYPE_LOSE_PVP typeLose) {
        if (plLose == null || p1 == null || p2 == null) {
            return;
        }
        if (typeLose == TYPE_LOSE_PVP.RUNS_AWAY) {
            Service.gI().sendThongBao(p1.equals(plLose) ? p1 : p2, "Bạn bị xử thua vì đã bỏ chạy");
        }
        if (typeLose == TYPE_LOSE_PVP.DEAD) {
            if (p2.equals(plLose) && p1.enemies != null) {
                synchronized (p1.enemies) {
                    for (Enemy pl : p1.enemies) {
                        if (pl != null && pl.id == p2.id) {
                            p1.enemies.remove(pl);
                            break;
                        }
                    }
                }
            }
        }
    }

}
