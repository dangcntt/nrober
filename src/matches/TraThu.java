package matches;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import matches.PVP;
import matches.TYPE_LOSE_PVP;
import matches.TYPE_PVP;
import player.Enemy;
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
        super(TYPE_PVP.TRA_THU, p1, p2);
    }

    @Override
    public void start() {
        if (p1 == null || p2 == null || p1.zone == null || p2.zone == null) {
            this.dispose();
            return;
        }
        if (!p1.zone.equals(p2.zone)) {
            p1.changeMapVIP = true;
            ChangeMapService.gI().changeMap(p1,
                    p2.zone,
                    p2.location.x + Util.nextInt(-5, 5), p2.location.y);
        }
        Service.gI().sendThongBao(p2, "Có người đang đến tìm bạn để trả thù");
        Service.gI().chat(p1, "Mày tới số rồi con ạ!");
        TRATHU_SCHED.schedule(() -> {
            try {
                if (p1 == null || p2 == null || p1.pvp != this || p2.pvp != this || p1.zone == null || p2.zone == null) {
                    this.dispose();
                    return;
                }
                super.start();
            } catch (Exception e) {
                e.printStackTrace();
                this.dispose();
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
