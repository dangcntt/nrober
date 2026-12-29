package boss.cumber;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import consts.ConstPlayer;
import consts.ConstTaskBadges;
import map.ItemMap;
import player.Player;
import services.EffectSkillService;
import services.Service;
import services.SkillService;
import services.TaskService;
import task.BadgesTaskService;
import utils.Util;

public class FuNgucTu extends Boss {

    private static final long SHIELD_DURATION_MS = 15_000L;
    private long st;
    private int timeLeaveMap;
    private boolean shieldTriggered;
    private long shieldEndTime;

    public FuNgucTu() throws Exception {
        super(BossID.FU_NGUC_TU, false, true, BossesData.FU_NGUC_TU);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null) {
            return;
        }
        BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        plKill.point_sukien2 += 1;

        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        ItemMap goldBar = new ItemMap(this.zone, 457, Util.nextInt(3, 5), x, y, plKill.id);
        Service.gI().dropItemMap(this.zone, goldBar);
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(25, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x + 15, y, plKill.id));
        }

        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
        Service.gI().sendThongBao(plKill,
                "Hạ gục Fu Ngục Tù! +1 điểm Ngục Tù (" + plKill.point_sukien2
                + "/10). Hãy đến gặp Whis để đổi Danh hiệu Kẻ phá Ngục Tù!");
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (isNrnmCapped(plAtt)) {
                return 1;
            }
            if (shieldTriggered && this.effectSkill.isShielding && System.currentTimeMillis() >= shieldEndTime) {
                EffectSkillService.gI().removeShield(this);
                this.chat("Khiên năng lượng đã tan rã!");
            }
            damage = this.nPoint.subDameInjureWithDeff(damage);
            if (!piercing && this.effectSkill.isShielding) {
                damage = Math.max(1L, (long) (damage * 0.3));
            }
            int finalDmg = applyDamageAndLeaderboard(plAtt, damage);

            if (!this.isDie() && !shieldTriggered && this.nPoint.hp < this.nPoint.hpMax / 2) {
                activatePrisonShield();
            }

            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return finalDmg;
        }
        return 0;
    }

    private void activatePrisonShield() {
        shieldTriggered = true;
        shieldEndTime = System.currentTimeMillis() + SHIELD_DURATION_MS;
        this.effectSkill.timeShield = (int) SHIELD_DURATION_MS;
        EffectSkillService.gI().setStartShield(this);
        this.chat("Bóng tối Ngục Tù trỗi dậy! Khiên năng lượng kích hoạt!");
        if (this.zone != null) {
            for (Player pl : this.zone.getPlayers()) {
                if (pl != null && pl.isPl()) {
                    Service.gI().sendThongBao(pl,
                            "Fu Ngục Tù đã triệu hồi bóng tối Ngục Tù và bật khiên năng lượng trong 15 giây (giảm 70% sát thương)!");
                }
            }
        }
    }

    @Override
    public void autoLeaveMap() {
        if (shieldTriggered && this.effectSkill.isShielding && System.currentTimeMillis() >= shieldEndTime) {
            EffectSkillService.gI().removeShield(this);
        }
        if (Util.canDoWithTime(st, timeLeaveMap)) {
            if (Util.isTrue(1, 2)) {
                this.leaveMap();
            } else {
                this.leaveMapNew();
            }
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
            timeLeaveMap = Util.nextInt(300000, 900000);
        }
    }

    @Override
    public void joinMap() {
        this.name = this.data[this.currentLevel].getName() + " " + Util.nextInt(1, 100);
        this.shieldTriggered = false;
        this.shieldEndTime = 0;
        super.joinMap();
        st = System.currentTimeMillis();
        timeLeaveMap = Util.nextInt(600000, 900000);
    }

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = getPlayerAttack();
                if (pl == null || pl.isDie()) {
                    return;
                }
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                int dis = Util.getDistance(this, pl);
                if (dis > 450) {
                    move(pl.location.x - 24, pl.location.y);
                } else if (dis > 100) {
                    int dir = (this.location.x - pl.location.x < 0 ? 1 : -1);
                    int move = Util.nextInt(50, 100);
                    move(this.location.x + (dir == 1 ? move : -move), pl.location.y);
                } else {
                    if (Util.isTrue(30, 100)) {
                        int move = Util.nextInt(50);
                        move(pl.location.x + (Util.nextInt(0, 1) == 1 ? move : -move), this.location.y);
                    }
                    SkillService.gI().useSkill(this, pl, null, -1, null);
                    checkPlayerDie(pl);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
