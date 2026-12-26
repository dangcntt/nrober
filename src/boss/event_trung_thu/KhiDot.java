package boss.event_trung_thu;


import boss.Boss;
import boss.BossesData;
import boss.BossID;
import static consts.BossType.TRUNGTHU_EVENT;
import map.ItemMap;
import player.Player;
import services.EffectSkillService;
import services.Service;
import utils.Util;

public class KhiDot extends Boss {

    public KhiDot() throws Exception {
        super(TRUNGTHU_EVENT, BossID.KHIDOT, true, true, BossesData.KHIDOT);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || this.zone == null || this.zone.map == null) {
            return;
        }
        ItemMap it = new ItemMap(this.zone, 1045, 1, this.location.x, this.zone.map.yPhysicInTop(this.location.x,
                this.location.y - 24), plKill.id);
        Service.gI().dropItemMap(this.zone, it);
        plKill.point_sukien += 2;
        server.Manager.isTopSukienChanged = true;
        Service.gI().sendThongBao(plKill, "Hạ Khỉ Đột! +2 điểm Đua Top Trung Thu!");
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
            long scaled = Math.max(0L, damage) / 7L;
            damage = this.nPoint.subDameInjureWithDeff(Math.min(scaled, (long) Integer.MAX_VALUE + Math.max(0L, (long) this.nPoint.def)));
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = damage / 1;
            }
            int finalDamage = applyDamageAndLeaderboard(plAtt, damage, -1L);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return finalDamage;
        } else {
            return 0;
        }
    }

    @Override
    public void joinMap() {
        super.joinMap(); //To change body of generated methods, choose Tools | Templates.
        st = System.currentTimeMillis();
    }

    private long st;

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, 900000)) {
            this.leaveMapNew();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }
}
