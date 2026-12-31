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

public class BrolySuperBoss extends Boss {

    private static final long MAX_RAW_DAMAGE = 3_500_000L;
    private static final int ITEM_TUI_NGOC_RONG_BANG = 1895;
    private static final int[] COSTUME_DROPS = {1871, 1872, 1873};

    private static final int AURA_SPAWN_BASE = 291;     // Long Hồn Ngọc Lục Bảo
    private static final int AURA_SPAWN_SSJ1 = 287;     // Siêu Xayda Thần Long
    private static final int AURA_SPAWN_SSJ3 = 291;     // Long Hồn Ngọc Lục Bảo
    private static final int AURA_EVOLVE_SSJ3 = 286;    // Bản Năng Hủy Diệt

    private long st;
    private int lastBlizzardLevel = -1;

    public BrolySuperBoss() throws Exception {
        super(BossID.BROLY_SUPER_BOSS, BossesData.BROLY_SUPER_BASE, BossesData.BROLY_SUPER_SSJ1, BossesData.BROLY_SUPER_SSJ3);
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
        this.lastBlizzardLevel = -1;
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
        if (Boss.hasFullThanHuyDiet(plAtt)) {
            adjusted = Math.min(adjusted, MAX_RAW_DAMAGE * 100L / 135L);
        }
        int dealt = super.injured(plAtt, adjusted, piercing, isMobAttack);

        if (!this.isDie() && this.lastBlizzardLevel != this.currentLevel && this.nPoint != null && this.nPoint.hpMax > 0) {
            if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 40L) {
                this.lastBlizzardLevel = this.currentLevel;
                switch (this.currentLevel) {
                    case 0 -> {
                        applyBossAura(AURA_SPAWN_SSJ1);
                        this.chat("Gió tuyết cuộn trào! Ta sắp bùng nổ rồi!");
                    }
                    case 1 -> {
                        applyBossAura(AURA_SPAWN_SSJ3);
                        this.chat("Bão tuyết SSJ1 quét sạch mọi kẻ yếu đuối!");
                    }
                    default -> {
                        applyBossAura(AURA_EVOLVE_SSJ3);
                        this.chat("Cuồng phong băng giá SSJ3! Không ai thoát được!");
                    }
                }
            }
        }
        return dealt;
    }

    @Override
    public void reward(Player plKill) {
        if (this.currentLevel != 2 || this.zone == null) {
            return;
        }
        if (plKill != null) {
            BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        long ownerId = plKill != null ? plKill.id : -1L;

        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, Util.nextInt(2, 4), x, y, ownerId));
        if (Util.isTrue(50, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, ITEM_TUI_NGOC_RONG_BANG, 1, x - 20, y, ownerId));
        }
        int roll = Util.nextInt(1, 100);
        int costumeId = COSTUME_DROPS[Util.nextInt(0, COSTUME_DROPS.length - 1)];
        if (roll <= 6) {
            dropCostume(costumeId, x + 20, y, ownerId, false);
        } else if (roll <= 24) {
            dropCostume(costumeId, x + 20, y, ownerId, true);
        }
        if (EventManager.FEATURE_UPGRADE_PLUS_10 && Util.isTrue(35, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, CombineSystem.ITEM_DA_NANG_CAP_10, 1, x + 35, y, ownerId));
        }
        if (services.DivineAscensionService.gI().canAccess(plKill)) {
            if (Util.isTrue(40, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.THAN_KHI_DAI_THIEN_SU, Util.nextInt(1, 2), x + 55, y, ownerId));
            }
            if (Util.isTrue(35, 100)) {
                Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, consts.ConstItem.HOA_HON_HUY_DIET, 1, x - 55, y, ownerId));
            }
        }
        String rareDrop = "";
        if (roll <= 6) rareDrop = "CT Broly Super #" + costumeId + " (VV)";
        else if (roll <= 24) rareDrop = "CT Broly Super #" + costumeId + " (7d)";
        else if (Util.isTrue(8, 100)) {
            dropCostume(1991, x - 45, y, ownerId, true);
            rareDrop = "CT Vegeta Giáp Đen (7d)";
        }
        BossEndgameLogDAO.logKill(plKill, BossID.BROLY_SUPER_BOSS, "Broly Super SSJ3", 197, rareDrop);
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
        // it.options.add(new Item.ItemOption(255, 3));
        Service.gI().dropItemMap(this.zone, it);
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
        if (this.zone != null) {
            int spawnAura = switch (this.currentLevel) {
                case 1 -> AURA_SPAWN_SSJ1;
                case 2 -> AURA_SPAWN_SSJ3;
                default -> AURA_SPAWN_BASE;
            };
            applyBossAura(spawnAura);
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
