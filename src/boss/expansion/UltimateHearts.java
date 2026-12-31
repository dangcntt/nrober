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

public class UltimateHearts extends Boss {

    private static final long MAX_RAW_DAMAGE = 4_000_000L;
    private static final int CUBE_SHIELD_HITS = 40;
    private static final int ITEM_TUI_NGOC_RONG_BANG = 1895;
    private static final int ITEM_CT_ULTIMATE_HEARTS = 1888;

    private static final int AURA_SPAWN = 290;  // Lôi Thần Hắc Ám
    private static final int AURA_PHASE2 = 292; // Thiên Sứ Thánh Quang

    private long st;
    private boolean shieldTriggered;
    private int shieldHitsLeft;
    private long brokenUntil;

    public UltimateHearts() throws Exception {
        super(BossID.ULTIMATE_HEARTS, false, true, BossesData.ULTIMATE_HEARTS);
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
        this.brokenUntil = 0;
        this.activeRingEffId = -1;
        this.activeEquipAuraId = -1;
        this.activeFrontEffId = -1;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        long now = System.currentTimeMillis();
        long adjusted = Math.min(Math.max(0L, damage), MAX_RAW_DAMAGE);
        long effectiveCap = MAX_RAW_DAMAGE;
        if (this.shieldHitsLeft > 0) {
            long shielded = Math.max(1L, adjusted * 25L / 100L);
            adjusted = Boss.applyThanHuyDietShieldBreak(plAtt, adjusted, shielded);
            this.shieldHitsLeft = Math.max(0, this.shieldHitsLeft - (Boss.hasFullThanHuyDiet(plAtt) ? 2 : 1));
            if (this.shieldHitsLeft == 0) {
                this.brokenUntil = now + 10_000L;
                if (this.zone != null) {
                    if (plAtt != null) {
                        Service.gI().sendThongBaoFromAdmin(plAtt, "Khiên Lập Phương của Ultimate Hearts đã vỡ! Sát thương x1.5 trong 10 giây!");
                    }
                    this.chat("Không thể nào! Khối Lập Phương bảo hộ của ta vỡ rồi!");
                }
            }
        } else if (now < this.brokenUntil) {
            effectiveCap = MAX_RAW_DAMAGE * 3L / 2L;
            adjusted = Math.min(effectiveCap, adjusted * 3L / 2L);
        }
        if (Boss.hasFullThanHuyDiet(plAtt)) {
            adjusted = Math.min(adjusted, effectiveCap * 100L / 135L);
        }

        int dealt = super.injured(plAtt, adjusted, piercing, isMobAttack);

        if (!this.isDie() && !this.shieldTriggered && this.nPoint != null && this.nPoint.hpMax > 0) {
            if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 30L) {
                this.shieldTriggered = true;
                this.shieldHitsLeft = CUBE_SHIELD_HITS;
                this.brokenUntil = 0;
                applyBossAura(AURA_PHASE2);
                this.chat("Khiên Lập Phương Trọng Lực! 40 đòn đánh để phá vỡ!");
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

        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, Util.nextInt(2, 3), x, y, ownerId));
        if (Util.isTrue(35, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, ITEM_TUI_NGOC_RONG_BANG, 1, x - 20, y, ownerId));
        }
        int roll = Util.nextInt(1, 100);
        if (roll <= 5) {
            dropCostume(ITEM_CT_ULTIMATE_HEARTS, x + 20, y, ownerId, false);
        } else if (roll <= 20) {
            dropCostume(ITEM_CT_ULTIMATE_HEARTS, x + 20, y, ownerId, true);
        }
        if (Util.isTrue(50, 100)) {
            int db = Util.nextInt(15, 18);
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, db, 1, x - 35, y, ownerId));
        }
        if (EventManager.FEATURE_UPGRADE_PLUS_10 && Util.isTrue(30, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, CombineSystem.ITEM_DA_NANG_CAP_10, 1, x + 35, y, ownerId));
        }
        if (services.DivineAscensionService.gI().canAccess(plKill)) {
            if (Util.isTrue(35, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.THAN_KHI_DAI_THIEN_SU, Util.nextInt(1, 2), x + 55, y, ownerId));
            }
            if (Util.isTrue(25, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.MANH_QUYEN_TRUONG_THIEN_SU, 1, x - 55, y, ownerId));
            }
            if (Util.isTrue(25, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.HOA_HON_HUY_DIET, 1, x + 75, y, ownerId));
            }
        }
        String rareDrop = "";
        if (roll <= 5) rareDrop = "CT Ultimate Hearts (VV)";
        else if (roll <= 20) rareDrop = "CT Ultimate Hearts (7d)";
        else if (Util.isTrue(8, 100)) {
            dropCostume(1990, x - 45, y, ownerId, true);
            rareDrop = "CT Future Gohan SSJ2 (7d)";
        }
        BossEndgameLogDAO.logKill(plKill, BossID.ULTIMATE_HEARTS, "Ultimate Hearts", 193, rareDrop);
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
        // it.options.add(new Item.ItemOption(255, 0));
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
