package boss.expansion;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import combine.CombineSystem;
import consts.ConstTaskBadges;
import database.BossEndgameLogDAO;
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

    private static final int AURA_SPAWN = 288;  // Thần Kiếm Băng Giá (Blue)
    private static final int AURA_PHASE2 = 286; // Bản Năng Hủy Diệt (Ultra Ego)

    private long st;
    private boolean shieldTriggered;
    private int shieldHitsLeft;

    public VegitoUltraEgoBoss() throws Exception {
        super(BossID.VEGITO_ULTRA_EGO, false, true, BossesData.VEGITO_ULTRA_EGO);
    }

    private void applyBossAura(int auraId) {
        if (this.zone == null || auraId <= 0) {
            return;
        }
        Service.gI().removeActiveCustomAura(this);
        Service.gI().sendCustomAuraToAll(this, auraId);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.shieldTriggered = false;
        this.shieldHitsLeft = 0;
        this.activeRingEffId = -1;
        this.activeEquipAuraId = -1;
        this.activeFrontEffId = -1;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        long adjusted = Math.min(Math.max(0L, damage), MAX_RAW_DAMAGE);
        if (this.shieldHitsLeft > 0) {
            long shielded = Math.max(1L, adjusted * 30L / 100L);
            adjusted = Boss.applyThanHuyDietShieldBreak(plAtt, adjusted, shielded);
            this.shieldHitsLeft = Math.max(0, this.shieldHitsLeft - (Boss.hasFullThanHuyDiet(plAtt) ? 2 : 1));
            if (this.shieldHitsLeft == 0 && this.zone != null) {
                if (plAtt != null) {
                    Service.gI().sendThongBaoFromAdmin(plAtt, "Khiên Tím Ultra Ego của Vegito đã vỡ!");
                }
                this.chat("Khá lắm! Đã phá vỡ được Khiên Tím Bản Ngã của ta!");
            }
        }

        int dealt;
        if (Boss.hasFullThanHuyDiet(plAtt)) {
            adjusted = Math.min(adjusted, MAX_RAW_DAMAGE * 100L / 135L);
        }
        dealt = super.injured(plAtt, adjusted, piercing, isMobAttack);

        if (!this.isDie() && !this.shieldTriggered && this.nPoint != null && this.nPoint.hpMax > 0) {
            if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 35L) {
                this.shieldTriggered = true;
                this.shieldHitsLeft = EGO_SHIELD_HITS;
                applyBossAura(AURA_PHASE2);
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

        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, Util.nextInt(3, 5), x, y, ownerId));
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
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(40, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, CombineSystem.ITEM_DA_NANG_CAP_10, 1, x + 35, y, ownerId));
        }
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT4, plKill)) {
            if (Util.isTrue(40, 100)) {
                ItemMap mbt = new ItemMap(this.zone, 1931, Util.nextInt(5, 15), x - 35, y, ownerId);
                mbt.options.add(new Item.ItemOption(31, mbt.quantity));
                Service.gI().dropItemMap(this.zone, mbt);
            }
            if (Util.isTrue(15, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 1932, 1, x + 50, y, ownerId));
            }
        }
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT5, plKill)) {
            if (Util.isTrue(35, 100)) {
                ItemMap mbt5 = new ItemMap(this.zone, 1934, Util.nextInt(8, 18), x - 65, y, ownerId);
                mbt5.options.add(new Item.ItemOption(31, mbt5.quantity));
                Service.gI().dropItemMap(this.zone, mbt5);
            }
            if (Util.isTrue(12, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 1935, 1, x + 65, y, ownerId));
            }
        }
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_DAI_THIEN_SU, plKill) && Util.isTrue(35, 100)) {
            int manhId = Util.nextInt(1955, 1959);
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, manhId, Util.nextInt(1, 3), x - 50, y, ownerId));
        }
        if (services.DivineAscensionService.gI().canAccess(plKill)) {
            if (Util.isTrue(50, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.THAN_KHI_DAI_THIEN_SU, Util.nextInt(1, 2), x + 80, y, ownerId));
            }
            if (Util.isTrue(40, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.HOA_HON_HUY_DIET, Util.nextInt(1, 2), x - 80, y, ownerId));
            }
        }
        String rareDrop = "";
        if (roll <= 5) rareDrop = "CT Vegito #" + costumeId + " (VV)";
        else if (roll <= 20) rareDrop = "CT Vegito #" + costumeId + " (7d)";
        BossEndgameLogDAO.logKill(plKill, BossID.VEGITO_ULTRA_EGO, "Vegito Ultra Ego", 200, rareDrop);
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
        // Client readUnsignedByte() giới hạn iOptionTemplates tối đa 255 mục (ID 0..254)
        // it.options.add(new Item.ItemOption(255, 1));
        Service.gI().dropItemMap(this.zone, it);
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
        if (this.zone != null) {
            applyBossAura(this.shieldTriggered ? AURA_PHASE2 : AURA_SPAWN);
        }
    }

    @Override
    public void die(Player plKill) {
        Service.gI().removeActiveCustomAura(this);
        super.die(plKill);
    }

    @Override
    public void leaveMap() {
        Service.gI().removeActiveCustomAura(this);
        super.leaveMap();
    }

    @Override
    public void leaveMapNew() {
        Service.gI().removeActiveCustomAura(this);
        super.leaveMapNew();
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
