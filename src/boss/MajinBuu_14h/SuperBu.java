package boss.MajinBuu_14h;


import boss.Boss;
import boss.Boss_Manager.FinalBossManager;
import boss.BossID;
import consts.BossStatus;
import boss.BossesData;
import static consts.BossType.FINAL;
import java.util.ArrayList;
import java.util.List;
import player.Player;
import services.EffectSkillService;
import services.Service;
import utils.Util;
import server.ServerNotify;
import services.SkillService;
import services.TaskService;
import map.service.ChangeMapService;
import utils.SkillUtil;

public class SuperBu extends Boss {

    private long lastTimeUseSkill;
    private long timeUseSkill;

    public SuperBu() throws Exception {
        super(FINAL, BossID.SUPERBU, BossesData.SUPER_BU_BUNG);
    }

    @Override
    public void joinMap() {
        if (zoneFinal != null) {
            this.zone = zoneFinal;
        }
        ChangeMapService.gI().changeMap(this, this.zone, -1, -1);
        this.changeStatus(BossStatus.ACTIVE);
    }

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100)) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = getPlayerAttack();
                if (pl == null || pl.isDie()) {
                    return;
                }
                if (Util.canDoWithTime(lastTimeUseSkill, timeUseSkill)) {
                    Service.gI().sendMabuAttackSkill(this);
                    lastTimeUseSkill = System.currentTimeMillis();
                    timeUseSkill = Util.nextInt(5000, 10000);
                    return;
                }
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                    if (Util.isTrue(5, 20)) {
                        if (SkillUtil.isUseSkillChuong(this)) {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(20, 200)), pl.location.y);
                        } else {
                            this.moveTo(pl.location.x + (Util.getOne(-1, 1) * Util.nextInt(10, 40)), pl.location.y);
                        }
                    }
                    SkillService.gI().useSkill(this, pl, null, -1, null);
                    checkPlayerDie(pl);
                } else {
                    if (Util.isTrue(1, 2)) {
                        this.moveToPlayer(pl);
                    }
                }
            } catch (Exception ex) {
            }
        }
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || plKill.isBot) {
            return;
        }
        int diem = 5;
        if (plKill.event != null) {
            plKill.event.addEventPoint(diem);
        }
        Service.gI().sendThongBao(plKill, "+5 Point");
        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
    }

    @Override
    public int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        Boss targetMabu;
        synchronized (this) {
            if (this.isDie() || this.bossStatus == BossStatus.DIE) {
                return 0;
            }
            if (this.zone == null) {
                return 0;
            }
            targetMabu = FinalBossManager.gI().getBossById(BossID.MABU, 127, this.zone.zoneId);
        }
        if (targetMabu != null && targetMabu != this) {
            targetMabu.injured(plAtt, damage, piercing, isMobAttack);
        }
        synchronized (this) {
            if (this.isDie() || this.bossStatus == BossStatus.DIE) {
                return 0;
            }
            if (rollDodgeWithThd(plAtt, piercing, 10, 100)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (isNrnmCapped(plAtt)) {
                return 1;
            }
            long progCap = Boss.calcProgressiveHpDamageCap(this.nPoint.hp, this.nPoint.hpMax);
            int finalDmg = applyDamageAndLeaderboard(plAtt, damage, progCap);

            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }

            return finalDmg;
        }
    }

    @Override
    public void die(Player plKill) {
        if (this.zone != null) {
            Boss boss = FinalBossManager.gI().getBossById(BossID.MABU, 127, this.zone.zoneId);
            if (boss instanceof Mabu2H mabu) {
                List<Player> pls = new ArrayList<>(mabu.maBuEat);
                mabu.maBuEat.clear();
                for (Player pl : pls) {
                    if (pl != null && pl.zone != null && pl.zone.map != null && pl.zone.map.mapId == 128) {
                        ChangeMapService.gI().changeMap(pl, 127, this.zone.zoneId, -1, 312);
                    }
                }
            }
        }
        if (plKill != null && !plKill.isBot) {
            reward(plKill);
            ServerNotify.gI().notify(plKill.name + ": Đã tiêu diệt được " + this.name + " mọi người đều ngưỡng mộ.");
        }
        this.changeStatus(BossStatus.DIE);
    }

}
