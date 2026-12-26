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

public class GokuSanta extends Boss {

    private long st;

    public GokuSanta() throws Exception {
        super(CHRISTMAS_EVENT, BossID.GOKU_SANTA, BossesData.GOKU_SANTA);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || this.zone == null || this.zone.map == null) {
            return;
        }
        int yTop = this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24);
        ItemMap costume = new ItemMap(this.zone, 1424, 1, this.location.x, yTop, plKill.id);
        costume.options.add(new Item.ItemOption(50, Util.nextInt(20, 28)));
        costume.options.add(new Item.ItemOption(77, Util.nextInt(20, 28)));
        costume.options.add(new Item.ItemOption(103, Util.nextInt(20, 28)));
        costume.options.add(new Item.ItemOption(14, Util.nextInt(5, 10)));
        if (Util.isTrue(90, 100)) {
            costume.options.add(new Item.ItemOption(93, Util.nextInt(3, 15)));
        }
        Service.gI().dropItemMap(this.zone, costume);

        int boxQty = Util.nextInt(1, 2);
        ItemMap giftBox = new ItemMap(this.zone, 648, boxQty, this.location.x + 25, yTop, plKill.id);
        Service.gI().dropItemMap(this.zone, giftBox);

        int decorId = Util.nextInt(1459, 1463);
        ItemMap decor = new ItemMap(this.zone, decorId, Util.nextInt(1, 2), this.location.x - 25, yTop, plKill.id);
        Service.gI().dropItemMap(this.zone, decor);

        if (Util.isTrue(50, 100)) {
            ItemMap goldBar = new ItemMap(this.zone, 457, Util.nextInt(1, 3), this.location.x + 45, yTop, plKill.id);
            Service.gI().dropItemMap(this.zone, goldBar);
        }
        plKill.point_sukien += 5;
        server.Manager.isTopSukienChanged = true;
        Service.gI().sendThongBao(plKill, "Hạ Goku Santa! +5 điểm Đua Top Noel!");
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
                this.chat("Ho ho ho! Hụt rồi!");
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
