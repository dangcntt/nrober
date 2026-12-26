package mob_bigboss;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import map.service.MapService;
import mob.BigBoss;
import mob.Mob;
import network.Message;
import player.Player;
import server.Manager;
import services.Service;
import utils.Util;

/**
 *
 * @author By beardev
 */
public class MayDoSucManh extends BigBoss {

    private final Map<Long, Long> damageMap = new ConcurrentHashMap<>();
    private final Map<Long, Integer> milestoneMap = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1, r -> {
        Thread t = new Thread(r, "MayDoSucManh-Regen");
        t.setDaemon(true);
        return t;
    });
    private volatile ScheduledFuture<?> regenTask;

    public MayDoSucManh(Mob mob) {
        super(mob);
        startHealthRegeneration();
    }

    @Override
    public void update() {
        super.update();
        if (!isDie()) {
            ScheduledFuture<?> task = this.regenTask;
            if (task == null || task.isDone() || task.isCancelled()) {
                startHealthRegeneration();
            }
        }
    }

    @Override
    public void hoiSinh() {
        super.hoiSinh();
        startHealthRegeneration();
    }

    @Override
    public void hoiSinhMobPhoBan() {
        super.hoiSinhMobPhoBan();
        startHealthRegeneration();
    }

    @Override
    public void setDie() {
        super.setDie();
        cancelRegenTask();
        synchronized (this) {
            damageMap.clear();
            milestoneMap.clear();
        }
    }

    public void dispose() {
        cancelRegenTask();
    }

    private void cancelRegenTask() {
        ScheduledFuture<?> task = this.regenTask;
        this.regenTask = null;
        if (task != null) {
            task.cancel(false);
        }
    }

    public void moveTo(int x, int y) {
        this.location.x = x;
        this.location.y = y;
    }

    @Override
    public void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        if (plAtt == null || damage <= 0 || this.point == null) {
            return;
        }

        long realDamage;
        synchronized (this) {
            if (isDie()) {
                return;
            }
            long hpBefore = this.point.hp;
            super.injured(plAtt, damage, dieWhenHpFull);
            long hpAfter = Math.max(this.point.hp, 0);
            realDamage = hpBefore - hpAfter;
        }

        if (realDamage > 0) {
            updateMilestone(plAtt, realDamage);
        }
    }

    public void updateMilestone(Player pl, long realDamage) {
        if (pl == null) {
            return;
        }

        long playerId = pl.id;
        int pointsAwarded = 0;

        synchronized (this) {
            long totalDamage = damageMap.merge(playerId, realDamage, Long::sum);
            int prevMilestone = milestoneMap.getOrDefault(playerId, 0);
            int currentMilestone = (int) (totalDamage / 10_000_000L);

            if (currentMilestone > prevMilestone) {
                int milestonesPassed = currentMilestone - prevMilestone;
                pointsAwarded = milestonesPassed * 10;
                milestoneMap.put(playerId, currentMilestone);
            }
        }

        if (pointsAwarded > 0) {
            synchronized (pl) {
                pl.point_maydam += pointsAwarded;
            }
            if (!Manager.isTopMaydamChanged) {
                Manager.isTopMaydamChanged = true;
            }
            Service.gI().sendThongBao(pl, "Bạn đã nhận được " + pointsAwarded + " điểm Máy Đấm!");
            Service.gI().updatePlayerPointMayDam(pl);
        }

        synchronized (pl) {
            pl.total_damage_maydam += realDamage;
        }
        Service.gI().updatePlayerTotalDamage(pl);
    }

    private synchronized void startHealthRegeneration() {
        cancelRegenTask();
        this.regenTask = scheduler.scheduleAtFixedRate(() -> {
            synchronized (MayDoSucManh.this) {
                if (!isDie() && this.point != null) {
                    this.point.hp = this.point.maxHp;
                } else {
                    cancelRegenTask();
                }
            }
        }, 0, 1, TimeUnit.SECONDS);
    }
}
