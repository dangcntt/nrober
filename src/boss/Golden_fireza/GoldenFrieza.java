package boss.Golden_fireza;

import services.SkillService;
import services.Service;
import services.EffectSkillService;
import utils.SkillUtil;
import utils.Util;
import utils.TimeUtil;
import boss.Boss;
import boss.BossID;
import boss.BossesData;
import consts.BossStatus;
import consts.ConstPlayer;
import item.Item;
import item.Item.ItemOption;
import map.ItemMap;
import map.Zone;
import map.service.ChangeMapService;
import map.service.MapService;
import mob.Mob;
import network.Message;
import player.Player;
import services.PlayerService;

import java.util.*;
import java.util.concurrent.*;

public class GoldenFrieza extends Boss {

    private static final ScheduledExecutorService bombScheduler = Executors.newScheduledThreadPool(1, r -> {
        Thread t = new Thread(r, "GoldenFrieza-Bomb");
        t.setDaemon(true);
        return t;
    });
    private static final int AURA_SPAWN = 287;  // Siêu Xayda Thần Long (Golden)
    private static final int AURA_PHASE2 = 289; // Phượng Hoàng Lửa

    private int status;
    private long lastStatusChange;
    private int timeChanges;
    private boolean callDeathBeam;
    private boolean phase2AuraTriggered;

    public GoldenFrieza() throws Exception {
        super(BossID.GOLDEN_FRIEZA, BossesData.GOLDEN_FRIEZA);
    }

    private void applyBossAura(int auraId) {
        if (this.zone == null || auraId <= 0) {
            return;
        }
        Service.gI().removeActiveCustomAura(this);
        Service.gI().sendCustomAuraToAll(this, auraId);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.phase2AuraTriggered = false;
        this.activeRingEffId = -1;
        this.activeEquipAuraId = -1;
        this.activeFrontEffId = -1;
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || this.zone.map == null || plKill == null) {
            return;
        }
        int diem = 5;
        if (plKill.event != null) {
            plKill.event.addEventPoint(diem);
        }
        Service.gI().sendThongBao(plKill, "+5 Point");
        ItemMap CaiTrangFideVang = new ItemMap(zone, 629,1, this.location.x + Util.nextInt(-50, 50), this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24), plKill.id);
        CaiTrangFideVang.options.add(new Item.ItemOption(30, 1));
        CaiTrangFideVang.options.add(new Item.ItemOption(50, 20));
        CaiTrangFideVang.options.add(new Item.ItemOption(77, 20));
        CaiTrangFideVang.options.add(new Item.ItemOption(103, 20));
        CaiTrangFideVang.options.add(new Item.ItemOption(93, 20));
        Service.gI().dropItemMap(this.zone, CaiTrangFideVang);
    }

    @Override
    public void active() {
        super.active();
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) return 0;

        if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
            this.chat("Xí hụt");
            return 0;
        }
        if (isNrnmCapped(plAtt)) {
            return 1;
        }

        damage = this.nPoint.subDameInjureWithDeff(damage);

        if (!piercing && effectSkill.isShielding) {
            if (damage > nPoint.hpMax) {
                EffectSkillService.gI().breakShield(this);
            }
            damage = 1;
        }

        long progCap = Boss.calcProgressiveHpDamageCap(this.nPoint.hp, this.nPoint.hpMax);
        int finalDmg = applyDamageAndLeaderboard(plAtt, damage, progCap);

        if (!isDie() && !this.phase2AuraTriggered && this.nPoint != null && this.nPoint.hpMax > 0) {
            if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 50L) {
                this.phase2AuraTriggered = true;
                applyBossAura(AURA_PHASE2);
                this.chat("Cơn thịnh nộ của Hoàng Đế Vàng! Hỏa ngục thiêu rụi toàn bộ!");
            }
        }

        if (isDie()) {
            this.setDie(plAtt);
            die(plAtt);
        }

        return finalDmg;
    }

    @Override
    public void autoLeaveMap() {
        if (!TimeUtil.is21H()) {
            this.leaveMap();
        }
    }

    @Override
    public void joinMap() {
        if (TimeUtil.is21H()) {
            this.name = this.data[this.currentLevel].getName() + " " + Util.nextInt(1, 100);
            super.joinMap();
            if (this.zone != null) {
                for (Mob mob : this.zone.mobs) {
                    mob.injured(this, 99999999, true);
                }
                this.zone.isGoldenFriezaAlive = true;
                applyBossAura(this.phase2AuraTriggered ? AURA_PHASE2 : AURA_SPAWN);
            }
        } else {
            this.changeStatus(BossStatus.REST);
        }
    }

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();

            if (Util.canDoWithTime(lastStatusChange, timeChanges)) {
                callDeathBeam = false;
                timeChanges = Util.nextInt(5000, 10000);
                lastStatusChange = System.currentTimeMillis();
                status = Util.nextInt(3);
            }

            try {
                switch (status) {
                    case 0:
                        setBom();
                        timeChanges = 5000;
                        break;

                    case 1:
                        Boss[] minions = (this.bossAppearTogether != null && this.currentLevel >= 0 && this.currentLevel < this.bossAppearTogether.length)
                                ? this.bossAppearTogether[this.currentLevel] : null;
                        if (minions == null) {
                            status = 2;
                            lastStatusChange = System.currentTimeMillis();
                            timeChanges = 30000;
                            return;
                        }
                        if (callDeathBeam) {
                            boolean allResting = Arrays.stream(minions)
                                                       .allMatch(b -> b == null || b.bossStatus == BossStatus.REST);
                            if (allResting) {
                                status = 2;
                                lastStatusChange = System.currentTimeMillis();
                                timeChanges = 30000;
                            }
                            return;
                        }
                        callDeathBeam = true;
                        for (Boss boss : minions) {
                            if (boss != null && boss.bossStatus == BossStatus.REST) {
                                boss.changeStatus(BossStatus.RESPAWN);
                            }
                        }
                        timeChanges = 15000;
                        break;

                    default:
                        timeChanges = 30000;
                        Player pl = getPlayerAttack();
                        if (pl == null || pl.isDie()) return;

                        this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));

                        if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                            if (Util.isTrue(5, 20)) {
                                if (SkillUtil.isUseSkillChuong(this)) {
                                    this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(20, 200)),
                                            Util.nextInt(10) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(0, 70));
                                } else {
                                    this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(10, 40)),
                                            Util.nextInt(10) % 2 == 0 ? pl.location.y : pl.location.y - Util.nextInt(0, 50));
                                }
                            }
                            SkillService.gI().useSkill(this, pl, null, -1, null);
                            checkPlayerDie(pl);
                        } else {
                            if (Util.isTrue(1, 2)) {
                                this.moveToPlayer(pl);
                            }
                        }
                        break;
                }
            } catch (Exception ex) {
                ex.printStackTrace(); // Logging khi có lỗi
            }
        }
    }

    public void setBom() {
        if (this.playerSkill.prepareTuSat) return;

        this.playerSkill.prepareTuSat = true;
        this.playerSkill.lastTimePrepareTuSat = System.currentTimeMillis();

        try {
            Message msg = new Message(-45);
            msg.writer().writeByte(7);
            msg.writer().writeInt((int) this.id);
            msg.writer().writeShort(104);
            msg.writer().writeShort(2000);
            Service.gI().sendMessAllPlayerInMap(this, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }

        bombScheduler.schedule(() -> {
            this.playerSkill.prepareTuSat = false;
            Zone z = this.zone;
            if (this.isDie() || z == null || z.map == null) {
                return;
            }
            if (!MapService.gI().isMapOffline(z.map.mapId)) {
                List<Player> playersMap = new ArrayList<>(z.getNotBosses());
                for (Player pl : playersMap) {
                    if (pl != null && !pl.isDie() && !this.equals(pl)) {
                        pl.injured(this, 2_100_000_000, true, false);
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        Service.gI().Send_Info_NV(pl);
                    }
                }
            }
        }, 2500, TimeUnit.MILLISECONDS);
    }

    @Override
    public void die(Player plKill) {
        Service.gI().removeActiveCustomAura(this);
        super.die(plKill);
    }

    @Override
    public void leaveMap() {
        Service.gI().removeActiveCustomAura(this);
        if (this.zone != null) {
            this.zone.isGoldenFriezaAlive = false;
        }
        ChangeMapService.gI().exitMap(this);
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
    }

    @Override
    public void leaveMapNew() {
        Service.gI().removeActiveCustomAura(this);
        super.leaveMapNew();
    }
}
