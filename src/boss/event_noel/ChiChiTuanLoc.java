package boss.event_noel;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import static consts.BossType.CHRISTMAS_EVENT;
import item.Item;
import map.ItemMap;
import player.Player;
import services.EffectSkillService;
import services.Service;
import utils.Util;

public class ChiChiTuanLoc extends Boss {

    private long st;

    public ChiChiTuanLoc() throws Exception {
        super(CHRISTMAS_EVENT, BossID.CHI_CHI_TUAN_LOC, BossesData.CHI_CHI_TUAN_LOC);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || this.zone == null || this.zone.map == null) {
            return;
        }
        int yTop = this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24);
        ItemMap costume = new ItemMap(this.zone, 1436, 1, this.location.x, yTop, plKill.id);
        costume.options.add(new Item.ItemOption(50, Util.nextInt(18, 26)));
        costume.options.add(new Item.ItemOption(77, Util.nextInt(22, 30)));
        costume.options.add(new Item.ItemOption(103, Util.nextInt(22, 30)));
        costume.options.add(new Item.ItemOption(108, Util.nextInt(5, 10)));
        if (Util.isTrue(90, 100)) {
            costume.options.add(new Item.ItemOption(93, Util.nextInt(3, 15)));
        }
        Service.gI().dropItemMap(this.zone, costume);

        ItemMap sock = new ItemMap(this.zone, 649, 2, this.location.x + 25, yTop, plKill.id);
        Service.gI().dropItemMap(this.zone, sock);

        int matId = Util.nextInt(1444, 1447);
        ItemMap snowmanMat = new ItemMap(this.zone, matId, Util.nextInt(2, 4), this.location.x - 25, yTop, plKill.id);
        Service.gI().dropItemMap(this.zone, snowmanMat);

        if (Util.isTrue(40, 100)) {
            ItemMap goldBar = new ItemMap(this.zone, 457, Util.nextInt(1, 2), this.location.x + 45, yTop, plKill.id);
            Service.gI().dropItemMap(this.zone, goldBar);
        }
        plKill.point_sukien += 5;
        server.Manager.isTopSukienChanged = true;
        Service.gI().sendThongBao(plKill, "Hạ ChiChi Tuần Lộc! +5 điểm Đua Top Noel!");
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
                this.chat("Tuần lộc nhanh lắm nhé!");
                return 0;
            }
            if (isNrnmCapped(plAtt)) {
                return 1;
            }
            damage = this.nPoint.subDameInjureWithDeff(Math.min(Math.max(0L, damage), (long) Integer.MAX_VALUE + Math.max(0L, (long) this.nPoint.def)));
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = damage / 2;
            }
            long cap = !piercing ? Math.max(1L, this.nPoint.hpMax / 20L) : -1L;
            int finalDamage = applyDamageAndLeaderboard(plAtt, damage, cap);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return finalDamage;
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
