package boss.Broly;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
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

public class SSJBroly extends Boss {

    private long st;
    private int timeLeaveMap;

    public SSJBroly() throws Exception {
        super(BossID.SSJ_BROLY, false, true, BossesData.SSJ_BROLY, BossesData.SSJ_BROLY_2);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null) {
            return;
        }
        BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);

        // Rơi Mảnh khỉ Oozaru (1791, 1792, 1793)
        int[] oozaruPieces = {1791, 1792, 1793};
        if (this.currentLevel == 0) {
            int pieceId = oozaruPieces[Util.nextInt(0, oozaruPieces.length - 1)];
            ItemMap piece = new ItemMap(this.zone, pieceId, Util.nextInt(1, 2), x + Util.nextInt(-25, 25), y, plKill.id);
            Service.gI().dropItemMap(this.zone, piece);
        } else {
            for (int pieceId : oozaruPieces) {
                if (Util.isTrue(65, 100)) {
                    ItemMap piece = new ItemMap(this.zone, pieceId, Util.nextInt(1, 3), x + Util.nextInt(-40, 40), y, plKill.id);
                    Service.gI().dropItemMap(this.zone, piece);
                }
            }
        }

        // Rơi Thỏi vàng (457)
        int goldCount = this.currentLevel == 0 ? Util.nextInt(1, 2) : Util.nextInt(3, 5);
        ItemMap goldBar = new ItemMap(this.zone, 457, goldCount, x, y, plKill.id);
        Service.gI().dropItemMap(this.zone, goldBar);

        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
        Service.gI().sendThongBao(plKill, "Hạ gục " + this.name + "! Hãy nhặt Mảnh khỉ Oozaru và Thỏi vàng!");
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
            if (this.currentLevel != 0) {
                damage = (long) (damage * 0.7);
            }
            damage = this.nPoint.subDameInjureWithDeff(damage);
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = 1;
            }
            int finalDmg = applyDamageAndLeaderboard(plAtt, damage);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return finalDmg;
        }
        return 0;
    }

    @Override
    public void autoLeaveMap() {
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
