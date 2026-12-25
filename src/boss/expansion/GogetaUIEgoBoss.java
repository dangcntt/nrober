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

public class GogetaUIEgoBoss extends Boss {

    private static final long MAX_RAW_DAMAGE = 4_500_000L;
    private static final int ITEM_TUI_NGOC_RONG_BANG = 1895;
    private static final int[] COSTUME_DROPS = {1879, 1880};

    private long st;
    private long lastStanceChatTime;

    public GogetaUIEgoBoss() throws Exception {
        super(BossID.GOGETA_UI_EGO, false, true, BossesData.GOGETA_UI_EGO);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.lastStanceChatTime = 0;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        long now = System.currentTimeMillis();
        boolean uiStance = (now / 20_000L) % 2 == 0;
        if (uiStance) {
            if (Util.isTrue(25, 100)) {
                if (now - this.lastStanceChatTime >= 4_000L) {
                    this.lastStanceChatTime = now;
                    this.chat("Bản Năng Vô Cực! Đòn đó không chạm tới ta đâu!");
                }
                return 0;
            }
        } else if (now - this.lastStanceChatTime >= 6_000L && Util.isTrue(10, 100)) {
            this.lastStanceChatTime = now;
            this.chat("Bản Ngã Tối Thượng! Hãy tiếp tục tấn công đi!");
        }

        long adjusted = Math.min(Math.max(0L, damage), MAX_RAW_DAMAGE);
        return super.injured(plAtt, adjusted, piercing, isMobAttack);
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
