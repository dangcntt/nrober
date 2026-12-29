package boss.cumber;

import boss.Boss;
import boss.BossesData;
import boss.BossID;
import event.EventManager;
import consts.ConstPlayer;
import consts.ConstTask;
import item.Item;
import java.util.List;
import consts.ConstTaskBadges;
import map.ItemMap;
import player.Player;
import services.DropRateBalanceService;
import services.EffectSkillService;
import services.ItemService;
import services.Service;
import utils.Util;
import services.SkillService;
import services.TaskService;
import task.BadgesTaskService;

public class Cumber extends Boss {

    private static final int AURA_SPAWN = 290;  // Lôi Thần Hắc Ám
    private static final int AURA_PHASE2 = 293; // Huyết Ma Chiến Thần

    private long st;
    private int timeLeaveMap;
    private int lastAuraPhaseLevel = -1;

    public Cumber() throws Exception {
        super(BossID.CUMBER, false, true, BossesData.CUMBER, BossesData.CUMBER_OOZARU, BossesData.SUPER_CUMBER);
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
        this.lastAuraPhaseLevel = -1;
        this.activeRingEffId = -1;
        this.activeEquipAuraId = -1;
        this.activeFrontEffId = -1;
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || this.zone.map == null || plKill == null) {
            return;
        }
        long bossMaxHp = this.nPoint != null ? this.nPoint.hpMax : DropRateBalanceService.BOSS_BASE_HP;
        BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        int drop = 190;
        int quantity = Util.nextInt(20000, 30000);
        if (DropRateBalanceService.rollBossGearDrop(plKill, bossMaxHp)) {
        ItemMap it = ItemService.gI().randDoTLBoss(this.zone, 1, x, y, plKill.id);
        if (it != null) {
        Service.gI().dropItemMap(zone, it);
        }
        }
        ItemMap itemMap = new ItemMap(this.zone, drop, quantity, x, y, plKill.id);
        Item item = ItemService.gI().createNewItem((short) drop);
        Service.gI().dropItemMap(zone, itemMap);
        if (DropRateBalanceService.rollBossGearDrop(plKill, bossMaxHp)) {
            int group = Util.nextInt(1, 100) <= 70 ? 0 : 1;

            int[][] drops = {
                {230, 231, 232, 234, 235, 236, 238, 239, 240, 242, 243, 244, 246, 247, 248, 250, 251, 252, 266, 267, 268, 270, 271, 272, 274, 275, 276}, // Áo Quần Giày
                {254, 255, 256, 258, 259, 260, 262, 263, 264, 278, 279, 280}
            };
            int dropOptional = drops[group][Util.nextInt(0, drops[group].length - 1)];
            ItemMap optionalItemMap = new ItemMap(this.zone, dropOptional, 1, x, y, plKill.id);
            Item optionalItem = ItemService.gI().createNewItem((short) dropOptional);
            List<Item.ItemOption> optionalOps = ItemService.gI().getListOptionItemShop((short) dropOptional);
            optionalOps.forEach(option -> option.param = (int) (option.param * Util.nextInt(100, 115) / 100.0));
            optionalItemMap.options.addAll(optionalOps);
            int rand = Util.nextInt(1, 100);
            int value = 0;
            if (rand <= 80) {
                value = Util.nextInt(1, 3);
            } else if (rand <= 97) {
                value = Util.nextInt(4, 5);
            } else {
                value = 6;
            }
            optionalItemMap.options.add(new Item.ItemOption(107, value));
            Service.gI().dropItemMap(zone, optionalItemMap);
        }
        if (Util.isTrue(10, 100)) {
            int[] dropItems = {15,16,17,18,19,20,992};
            int dropOptional = dropItems[Util.nextInt(0, dropItems.length - 1)];
            ItemMap optionalItemMap = new ItemMap(this.zone, dropOptional, Util.nextInt(1, 3), x, y, plKill.id);
            Item optionalItem = ItemService.gI().createNewItem((short) dropOptional);
            Service.gI().dropItemMap(zone, optionalItemMap);
        }
        if (this.currentLevel == 2 && EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(15, 100)) {
            Service.gI().dropItemMap(zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x + 15, y, plKill.id));
        }
        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
        int diem = 5;
        if (plKill.event != null) {
            plKill.event.addEventPoint(diem);
        }
        Service.gI().sendThongBao(plKill, "+5 Point");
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
            if (this.currentLevel != 0) {
                damage /= 2;
            }
            damage = this.nPoint.subDameInjureWithDeff(Math.max(1L, damage - Util.nextInt(100000)));
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = 1;
            }
            int finalDmg = applyDamageAndLeaderboard(plAtt, damage);
            if (!isDie() && this.lastAuraPhaseLevel != this.currentLevel && this.nPoint != null && this.nPoint.hpMax > 0) {
                if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 50L) {
                    this.lastAuraPhaseLevel = this.currentLevel;
                    applyBossAura(AURA_PHASE2);
                    this.chat("Khí tức Tà Ác Saiyan bùng cháy! Ta sẽ nghiền nát tất cả!");
                }
            }
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return finalDmg;
        } else {
            return 0;
        }
    }

    @Override
    public void autoLeaveMap() {
        if (Util.canDoWithTime(st, timeLeaveMap)) {
            if (Util.isTrue(1, 2)) {
                this.leaveMap();
            } else {
                this.leaveMapNew();
            }
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
            timeLeaveMap = Util.nextInt(300000, 900000);
        }
    }

    @Override
    public void joinMap() {
        this.name = this.data[this.currentLevel].getName() + " " + Util.nextInt(1, 100);
        super.joinMap();
        st = System.currentTimeMillis();
        timeLeaveMap = Util.nextInt(600000, 900000);
        if (this.zone != null) {
            applyBossAura(this.currentLevel >= 2 ? AURA_PHASE2 : AURA_SPAWN);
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
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = getPlayerAttack();
                if (pl == null || pl.isDie()) {
                    return;
                }
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                int dis = Util.getDistance(this, pl);
                if (dis > 450) {
                    move(pl.location.x - 24, pl.location.y);
                } else if (dis > 100) {
                    int dir = (this.location.x - pl.location.x < 0 ? 1 : -1);
                    int move = Util.nextInt(50, 100);
                    move(this.location.x + (dir == 1 ? move : -move), pl.location.y);
                } else {
                    if (Util.isTrue(30, 100)) {
                        int move = Util.nextInt(50);
                        move(pl.location.x + (Util.nextInt(0, 1) == 1 ? move : -move), this.location.y);
                    }
                    SkillService.gI().useSkill(this, pl, null, -1, null);
                    checkPlayerDie(pl);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}

