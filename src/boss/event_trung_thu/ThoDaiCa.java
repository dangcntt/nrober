package boss.event_trung_thu;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import static consts.BossType.TRUNGTHU_EVENT;
import map.ItemMap;
import player.Player;
import services.EffectSkillService;
import services.Service;
import utils.Util;

public class ThoDaiCa extends Boss {

    private long st;

    public ThoDaiCa() throws Exception {
        super(TRUNGTHU_EVENT, BossID.THO_DAI_CA_BOSS, true, true, BossesData.THO_DAI_CA_BOSS);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || this.zone == null) {
            return;
        }
        int yTop = this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24);
        int carrotQty = Util.nextInt(3, 5);
        ItemMap carrots = new ItemMap(this.zone, 462, carrotQty, this.location.x, yTop, plKill.id);
        Service.gI().dropItemMap(this.zone, carrots);

        ItemMap capsule = new ItemMap(this.zone, 737, 1, this.location.x + 25, yTop, plKill.id);
        Service.gI().dropItemMap(this.zone, capsule);

        if (Util.isTrue(30, 100)) {
            int rabbitId = Util.isTrue(50, 100) ? 892 : 893;
            ItemMap rabbit = new ItemMap(this.zone, rabbitId, 1, this.location.x - 25, yTop, plKill.id);
            Service.gI().dropItemMap(this.zone, rabbit);
        }

        if (Util.isTrue(20, 100)) {
            ItemMap woodenSword = new ItemMap(this.zone, 1304, 1, this.location.x + 45, yTop, plKill.id);
            Service.gI().dropItemMap(this.zone, woodenSword);
        }
        plKill.point_sukien += 3;
        server.Manager.isTopSukienChanged = true;
        Service.gI().sendThongBao(plKill, "Hạ Thỏ Đại Ca! +3 điểm Đua Top Trung Thu!");
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (!piercing && Util.isTrue(this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt! Ta sẽ biến ngươi thành củ cà rốt!");
                return 0;
            }
            damage = this.nPoint.subDameInjureWithDeff(damage / 5);
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = damage / 1;
            }
            long cap = Math.max(1L, this.nPoint.hpMax / 25);
            if (!piercing && damage > cap) {
                damage = cap;
            }
            this.nPoint.subHP(damage);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return (int) damage;
        }
        return 0;
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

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
