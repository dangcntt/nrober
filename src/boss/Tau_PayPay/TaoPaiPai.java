package boss.Tau_PayPay;


import boss.Boss;
import boss.BossID;
import boss.BossesData;
import static consts.BossType.FINAL;
import player.Player;
import services.EffectSkillService;
import services.Service;
import utils.Util;

public class TaoPaiPai extends Boss {

    public TaoPaiPai() throws Exception {
        super(FINAL, Util.randomBossId(), BossesData.TAU_PAY_PAY_DONG_NAM_KARIN);
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }
            damage = this.nPoint.subDameInjureWithDeff(damage);
            long preCapDamage = damage;
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = 1;
                preCapDamage = 1;
            }
            if (damage >= 100) {
                damage = 100;
            }
            this.nPoint.dame = (int) Math.max(1L, Math.min(100L, preCapDamage / Util.nextInt(500, 1000)));
            this.nPoint.subHP(damage);
            if (plAtt != null && plAtt.nPoint != null) {
                long tnSm = damage * Util.nextInt(20, 50);
                if (tnSm > 10000000) {
                    tnSm = 10000000 - Util.nextInt(1000000);
                }
                if (plAtt.nPoint.power >= 1_500_000) {
                    tnSm = 0;
                }
                if (tnSm > 0) {
                    Service.gI().addSMTN(plAtt, (byte) 2, tnSm, true);
                }
            }
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return (int) Math.max(0L, Math.min(damage, Integer.MAX_VALUE));
        } else {
            return 0;
        }
    }
}
