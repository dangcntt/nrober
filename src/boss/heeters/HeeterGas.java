package boss.heeters;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import consts.BossStatus;
import map.ItemMap;
import player.Player;
import services.EffectSkillService;
import services.PlayerService;
import services.Service;
import utils.Util;

public class HeeterGas extends Boss {

    private long st;
    private boolean buffedByDragon;

    public HeeterGas() throws Exception {
        super(BossID.HEETER_GAS, false, true, BossesData.HEETER_GAS);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.buffedByDragon = false;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie() || this.nPoint == null) {
            return 0;
        }
        if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
            this.chat("Xí hụt");
            return 0;
        }
        if (isNrnmCapped(plAtt)) {
            return 1;
        }
        damage = this.nPoint.subDameInjureWithDeff(damage);
        if (!piercing && effectSkill != null && effectSkill.isShielding) {
            if (damage > nPoint.hpMax) {
                EffectSkillService.gI().breakShield(this);
            }
            damage = 1;
        }
        long progCap = Boss.calcProgressiveHpDamageCap(this.nPoint.hp, this.nPoint.hpMax);
        int dealt = applyDamageAndLeaderboard(plAtt, damage, progCap);
        if (isDie()) {
            this.setDie(plAtt);
            die(plAtt);
            return dealt;
        }
        if (!this.buffedByDragon && this.nPoint != null
                && this.nPoint.hp > 0 && this.nPoint.hp <= this.nPoint.hpMax / 2) {
            this.buffedByDragon = true;
            long heal = (long) this.nPoint.hpMax * 30L / 100L;
            this.nPoint.setHp(Math.min((long) this.nPoint.hpMax, this.nPoint.hp + heal));
            this.nPoint.dame = (int) Math.min(2_147_483_647L, (long) this.nPoint.dame * 130L / 100L);
            this.chat("Ước Rồng Cereal — Sức mạnh tối thượng!");
            PlayerService.gI().sendInfoHpMp(this);
        }
        return dealt;
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, Util.isTrue(40, 100) ? 14 : 15, 1, x, y, plKill.id));
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 1, x + 15, y, plKill.id));
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(15, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x - 15, y, plKill.id));
        }
        plKill.point_sukien1 += 1;
        Service.gI().sendThongBao(plKill, "+1 điểm Red Ribbon/Heeters!");
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900_000L)) {
            this.leaveMapNew();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }

    @Override
    public void doneChatE() {
        if (this.parentBoss != null && !this.parentBoss.isDie()) {
            this.parentBoss.changeStatus(BossStatus.ACTIVE);
        }
    }
}
