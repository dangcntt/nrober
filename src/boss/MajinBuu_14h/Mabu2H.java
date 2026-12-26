package boss.MajinBuu_14h;


import boss.Boss;
import boss.Boss_Manager.FinalBossManager;
import boss.BossID;
import consts.BossStatus;
import boss.BossesData;
import static consts.BossType.FINAL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import player.Player;
import services.EffectSkillService;
import services.Service;
import utils.Util;

import server.ServerNotify;
import services.ItemTimeService;
import services.SkillService;
import services.TaskService;
import map.service.ChangeMapService;
import skill.Skill;
import utils.SkillUtil;

public class Mabu2H extends Boss {

    private long lastTimeEat;

    private long lastTimeUseSkill;
    private long timeUseSkill;
    public List<Player> maBuEat = new CopyOnWriteArrayList<>();

    public Mabu2H() throws Exception {
        super(FINAL, BossID.MABU, BossesData.MABU, BossesData.SUPER_BU, BossesData.BU_TENK, BossesData.BU_HAN, BossesData.KID_BU);
    }

    @Override
    public void joinMap() {
        if (zoneFinal != null) {
            this.zone = zoneFinal;
        }
        ChangeMapService.gI().changeMap(this, this.zone, this.location.x, this.location.y);
        this.changeStatus(BossStatus.ACTIVE);
    }

    private void eatPlayersInTheMap() {
        if (this.zone == null) {
            return;
        }
        int numPlayers = 0;
        for (Player pl : this.zone.getPlayers()) {
            if (pl != null && !pl.isBoss && Util.isTrue(1, 5)) {
                pl.isMabuHold = true;
                Service.gI().sendMabuEat(this, pl);
                if (!this.maBuEat.contains(pl)) {
                    this.maBuEat.add(pl);
                }
                numPlayers++;
            }
        }
        if (numPlayers > 0) {
            this.chat("Măm măm");
        }
    }

    private void petrifyPlayersInTheMap() {
        if (this.zone == null) {
            return;
        }
        for (Player pl : this.zone.getNotBosses()) {
            if (pl != null && !pl.isBoss && Util.isTrue(1, 5)) {
                this.chat("Úm ba la xì bùa");
                EffectSkillService.gI().setSocola(pl, System.currentTimeMillis(), 30000);
                Service.gI().Send_Caitrang(pl);
                ItemTimeService.gI().sendItemTime(pl, 4133, 30);
            }
        }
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
                if (Util.canDoWithTime(lastTimeEat, 10000)) {
                    eatPlayersInTheMap();
                    if (this.currentLevel == 0) {
                        petrifyPlayersInTheMap();
                    }
                    this.lastTimeEat = System.currentTimeMillis();
                }
                if (this.currentLevel > 0) {
                    if (Util.canDoWithTime(lastTimeUseSkill, timeUseSkill)) {
                        Service.gI().sendMabuAttackSkill(this);
                        lastTimeUseSkill = System.currentTimeMillis();
                        timeUseSkill = Util.nextInt(5000, 10000);
                        return;
                    }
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
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, 10, 100)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (isNrnmCapped(plAtt)) {
                return 1;
            }

            if (plAtt != null && plAtt.isPl() && plAtt.fightMabu != null && Util.isTrue(1, 5)) {
                plAtt.fightMabu.changePercentPoint((byte) 1);
            }
            long progCap = Boss.calcProgressiveHpDamageCap(this.nPoint.hp, this.nPoint.hpMax);
            if (this.currentLevel == this.data.length - 1) {
                boolean isQCKK = plAtt != null && plAtt.playerSkill != null
                        && plAtt.playerSkill.skillSelect != null
                        && plAtt.playerSkill.skillSelect.template != null
                        && plAtt.playerSkill.skillSelect.template.id == Skill.QUA_CAU_KENH_KHI;
                if (!isQCKK) {
                    long projectedDmg = Math.min(progCap, Math.max(0L, damage));
                    if (hasFullThanHuyDiet(plAtt) && projectedDmg > 0) {
                        projectedDmg = Math.min(progCap, projectedDmg * 135L / 100L);
                    }
                    damage = projectedDmg >= this.nPoint.hp ? 0 : damage;
                }
            }

            int finalDmg = applyDamageAndLeaderboard(plAtt, damage, progCap);

            if (isDie()) {
                this.setDie(plAtt);
                if (this.zone != null) {
                    Boss boss = FinalBossManager.gI().getBossById(BossID.SUPERBU, 128, this.zone.zoneId);
                    if (boss != null) {
                        boss.changeStatus(BossStatus.DIE);
                    }
                }
                die(plAtt);
            }

            return finalDmg;
        } else {
            return 0;
        }
    }

    @Override
    public void die(Player plKill) {
        List<Player> pls = new ArrayList<>(this.maBuEat);
        this.maBuEat.clear();
        for (Player pl : pls) {
            if (pl != null && pl.zone != null && pl.zone.map != null && pl.zone.map.mapId == 128 && this.zone != null) {
                ChangeMapService.gI().changeMap(pl, 127, this.zone.zoneId, -1, 312);
            }
        }
        if (plKill != null && !plKill.isBot) {
            reward(plKill);
            ServerNotify.gI().notify(plKill.name + ": Đã tiêu diệt được " + this.name + " mọi người đều ngưỡng mộ.");
        }
        this.changeStatus(BossStatus.DIE);
    }

}
