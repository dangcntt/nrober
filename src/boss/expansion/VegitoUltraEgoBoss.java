package boss.expansion;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import combine.CombineSystem;
import consts.ConstTaskBadges;
import event.EventManager;
import item.Item;
import java.util.List;
import map.ItemMap;
import player.Player;
import services.ItemService;
import services.Service;
import task.BadgesTaskService;
import utils.Util;

public class VegitoUltraEgoBoss extends Boss {

    private static final long MAX_RAW_DAMAGE = 4_500_000L;
    private static final int EGO_SHIELD_HITS = 35;
    private static final int ITEM_TUI_NGOC_RONG_BANG = 1895;
    private static final int[] COSTUME_DROPS = {1893, 1894};

    private long st;
    private boolean shieldTriggered;
    private int shieldHitsLeft;

    public VegitoUltraEgoBoss() throws Exception {
        super(BossID.VEGITO_ULTRA_EGO, false, true, BossesData.VEGITO_ULTRA_EGO);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.shieldTriggered = false;
        this.shieldHitsLeft = 0;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        long adjusted = Math.min(Math.max(0L, damage), MAX_RAW_DAMAGE);
        if (this.shieldHitsLeft > 0) {
            adjusted = Math.max(1L, adjusted * 30L / 100L);
            this.shieldHitsLeft--;
            if (this.shieldHitsLeft == 0 && this.zone != null) {
                if (plAtt != null) {
                    Service.gI().sendThongBaoFromAdmin(plAtt, "Khiên Tím Ultra Ego của Vegito đã vỡ!");
                }
                this.chat("Khá lắm! Đã phá vỡ được Khiên Tím Bản Ngã của ta!");
            }
        }

        int dealt = super.injured(plAtt, adjusted, piercing, isMobAttack);

        if (!this.isDie() && !this.shieldTriggered && this.nPoint != null && this.nPoint.hpMax > 0) {
            if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 35L) {
                this.shieldTriggered = true;
                this.shieldHitsLeft = EGO_SHIELD_HITS;
                this.chat("Khiên Tím Ultra Ego! 35 đòn đánh để khuất phục ta!");
            }
        }
        return dealt;
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null) {
            return;
        }
        if (plKill != null) {
            BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        long ownerId = plKill != null ? plKill.id : -1L;

        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, Util.nextInt(5, 8), x, y, ownerId));
        if (Util.isTrue(50, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, ITEM_TUI_NGOC_RONG_BANG, 1, x - 20, y, ownerId));
        }
        int roll = Util.nextInt(1, 100);
        int costumeId = COSTUME_DROPS[Util.nextInt(0, COSTUME_DROPS.length - 1)];
        if (roll <= 5) {
            dropCostume(costumeId, x + 20, y, ownerId, false);
        } else if (roll <= 20) {
            dropCostume(costumeId, x + 20, y, ownerId, true);
        }
        if (EventManager.FEATURE_UPGRADE_PLUS_10 && Util.isTrue(40, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, CombineSystem.ITEM_DA_NANG_CAP_10, 1, x + 35, y, ownerId));
        }
    }

    private void dropCostume(int itemId, int x, int y, long ownerId, boolean temporary) {
        ItemMap it = new ItemMap(this.zone, itemId, 1, x, y, ownerId);
        List<Item.ItemOption> shopOps = ItemService.gI().getListOptionItemShop((short) itemId);
        if (shopOps != null && !shopOps.isEmpty()) {
            for (Item.ItemOption op : shopOps) {
                it.options.add(new Item.ItemOption(op));
            }
        } else {
            it.options.add(new Item.ItemOption(50, 35));
            it.options.add(new Item.ItemOption(77, 35));
            it.options.add(new Item.ItemOption(103, 35));
            it.options.add(new Item.ItemOption(5, 20));
        }
        if (temporary) {
            it.options.add(new Item.ItemOption(93, 7));
        }
        Service.gI().dropItemMap(this.zone, it);
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void autoLeaveMap() {
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
            return;
        }
        if (Util.canDoWithTime(st, 900_000L)) {
            this.leaveMapNew();
        }
    }
}
