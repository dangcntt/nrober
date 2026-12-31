package boss.Cell;

import services.DropRateBalanceService;
import services.EffectSkillService;
import services.Service;
import services.TaskService;
import services.ItemService;
import boss.Boss;
import boss.BossID;
import boss.BossesData;
import consts.BossStatus;
import consts.ConstPlayer;
import item.Item;
import item.Item.ItemOption;
import map.ItemMap;
import mob.Mob;
import player.Player;
import services.PlayerService;
import utils.Util;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import consts.ConstTaskBadges;
import task.BadgesTaskService;

public class SieuBoHung extends Boss {

    private static final ExecutorService executor = Executors.newFixedThreadPool(10, r -> {
        Thread t = new Thread(r, "SieuBoHung-CallCellCon");
        t.setDaemon(true);
        return t;
    });
    private static final int AURA_SPAWN_1 = 291;  // Long Hồn Ngọc Lục Bảo
    private static final int AURA_EVOLVE_1 = 287; // Siêu Xayda Thần Long
    private static final int AURA_EVOLVE_2 = 286; // Bản Năng Hủy Diệt

    private long st;
    public volatile boolean callCellCon;
    private int lastAuraPhaseLevel = -1;
    private long lastTimeChat;
    private long lastTimeMove;
    private int indexChat = 0;
    private final String[] text = {
        "Thưa quý vị và các bạn, đây đúng là trận đấu trời long đất lở",
        "Vượt xa mọi dự đoán của chúng tôi",
        "Eo ơi toàn thân lão Xên bốc cháy kìa"
    };

    public SieuBoHung() throws Exception {
        super(BossID.SIEU_BO_HUNG, BossesData.SIEU_BO_HUNG_1, BossesData.SIEU_BO_HUNG_2);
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
        this.callCellCon = false;
        this.lastAuraPhaseLevel = -1;
        this.activeRingEffId = -1;
        this.activeEquipAuraId = -1;
        this.activeFrontEffId = -1;
    }

    public void callCellCon() {
        synchronized (this) {
            if (this.callCellCon) {
                return;
            }
            this.callCellCon = true;
        }
        executor.submit(() -> {
            try {
                if (this.isDie() || this.zone == null) {
                    return;
                }
                this.changeStatus(BossStatus.AFK);
                this.changeToTypeNonPK();
                this.recoverHP();
                this.chat("Hãy đấu với 7 đứa con của ta, chúng đều là siêu cao thủ");
                Thread.sleep(2000);
                if (this.isDie() || this.zone == null) {
                    return;
                }
                this.chat("Cứ chưởng tiếp đi haha");
                Thread.sleep(2000);
                if (this.isDie() || this.zone == null) {
                    return;
                }
                this.chat("Liệu mà giữ mạng đấy");
                Thread.sleep(2000);
                if (this.isDie() || this.zone == null) {
                    return;
                }
                if (this.bossAppearTogether != null && this.currentLevel >= 0 && this.currentLevel < this.bossAppearTogether.length
                        && this.bossAppearTogether[this.currentLevel] != null) {
                    for (Boss boss : this.bossAppearTogether[this.currentLevel]) {
                        if (boss == null) {
                            continue;
                        }
                        switch ((int) boss.id) {
                            case BossID.XEN_CON_1, BossID.XEN_CON_2, BossID.XEN_CON_3, BossID.XEN_CON_4, BossID.XEN_CON_5, BossID.XEN_CON_6, BossID.XEN_CON_7 ->
                                boss.changeStatus(BossStatus.RESPAWN);
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        });
    }

    public void recoverHP() {
        PlayerService.gI().hoiPhuc(this, this.nPoint.hpMax, 0);
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || this.zone.map == null || plKill == null) {
            return;
        }
        long bossMaxHp = this.nPoint != null ? this.nPoint.hpMax : DropRateBalanceService.BOSS_BASE_HP;
        BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.TRUM_SAN_BOSS, 1);
        int x = this.location.x; // đâyyyy
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        int drop = 190; // 100% rơi item ID 190
        int quantity = Util.nextInt(20000, 30000);
        // Tạo itemMap cho item ID 190
        if (DropRateBalanceService.rollBossGearDrop(plKill, bossMaxHp)) {
            ItemMap it = ItemService.gI().randDoTLBoss(this.zone, 1, x, y, plKill.id);
            if (it != null) {
                Service.gI().dropItemMap(zone, it);
            }
        }
        ItemMap itemMap = new ItemMap(this.zone, drop, quantity, x, y, plKill.id);
        Item item = ItemService.gI().createNewItem((short) drop);
        Service.gI().dropItemMap(zone, itemMap);
        // 30% xác suất để rơi đồ
        if (DropRateBalanceService.rollBossGearDrop(plKill, bossMaxHp)) {
            int group = Util.nextInt(1, 100) <= 70 ? 0 : 1;  // 70% chọn Áo Quần Giày (group = 0), 30% chọn Găng Rada (group = 1)

            // Các vật phẩm rơi từ nhóm Áo Quần Giày và Găng Rada
            int[][] drops = {
                {230, 231, 232, 234, 235, 236, 238, 239, 240, 242, 243, 244, 246, 247, 248, 250, 251, 252, 266, 267, 268, 270, 271, 272, 274, 275, 276}, // Áo Quần Giày
                {254, 255, 256, 258, 259, 260, 262, 263, 264, 278, 279, 280} // Găng Rada
            };
            // Chọn vật phẩm ngẫu nhiên từ nhóm đã chọn
            int dropOptional = drops[group][Util.nextInt(0, drops[group].length - 1)];
            // Tạo vật phẩm và thêm chỉ số shop
            ItemMap optionalItemMap = new ItemMap(this.zone, dropOptional, 1, x, y, plKill.id);
            Item optionalItem = ItemService.gI().createNewItem((short) dropOptional);
            List<Item.ItemOption> optionalOps = ItemService.gI().getListOptionItemShop((short) dropOptional);
            optionalOps.forEach(option -> option.param = (int) (option.param * Util.nextInt(100, 115) / 100.0));
            optionalItemMap.options.addAll(optionalOps);
            // Thêm chỉ số sao pha lê (80% từ 1-3 sao, 17% từ 4-5 sao, 3% sao 6)
            int rand = Util.nextInt(1, 100);
            int value = 0;
            if (rand <= 80) {
                value = Util.nextInt(1, 3); // 80% xác suất: sao từ 1 đến 3
            } else if (rand <= 97) {
                value = Util.nextInt(4, 5); // 17% xác suất: sao từ 4 đến 5
            } else {
                value = 6; // 3% xác suất: sao 6
            }
            optionalItemMap.options.add(new Item.ItemOption(107, value));
            // Drop vật phẩm tùy chọn xuống bản đồ
            Service.gI().dropItemMap(zone, optionalItemMap);
        }
        // 80% xác suất rơi ngọc rồng
        if (Util.isTrue(80, 100)) {
            int[] dropItems = {15, 16, 17, 18, 19, 20};
            int dropOptional = dropItems[Util.nextInt(0, dropItems.length - 1)];
            // Tạo và rơi vật phẩm ngọc rồng hoặc item cấp 2
            ItemMap optionalItemMap = new ItemMap(this.zone, dropOptional, Util.nextInt(1, 3), x, y, plKill.id);
            Item optionalItem = ItemService.gI().createNewItem((short) dropOptional);
            Service.gI().dropItemMap(zone, optionalItemMap);
            int diem = 5;
            if (plKill.event != null) {
                plKill.event.addEventPoint(diem);
            }
            Service.gI().sendThongBao(plKill, "+5 Point");
        }

        TaskService.gI().checkDoneTaskKillBoss(plKill, this);
    }

    @Override
    public void active() {
        if (this.typePk == ConstPlayer.NON_PK) {
            this.changeToTypePK();
        }
        this.attack();
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (prepareBom) {
            return 0;
        }

        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (isNrnmCapped(plAtt)) {
                return 1;
            }
            damage = this.nPoint.subDameInjureWithDeff(damage / 3);

            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage /= 4;
            }

            long effectiveDamage = Math.max(0L, damage);
            if (hasFullThanHuyDiet(plAtt) && effectiveDamage > 0) {
                effectiveDamage = Math.min(Integer.MAX_VALUE, effectiveDamage * 135L / 100L);
            }
            if (!callCellCon && effectiveDamage >= this.nPoint.hp) {
                callCellCon();
                return 0;
            }

            int finalDmg = applyDamageAndLeaderboard(plAtt, damage);

            if (!isDie() && this.lastAuraPhaseLevel != this.currentLevel && this.nPoint != null && this.nPoint.hpMax > 0) {
                if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 50L) {
                    this.lastAuraPhaseLevel = this.currentLevel;
                    applyBossAura(this.currentLevel >= 1 ? AURA_EVOLVE_2 : AURA_EVOLVE_1);
                    this.chat("Năng lượng Hoàn Hảo vượt giới hạn! Hãy chiêm ngưỡng hào quang tối thượng!");
                }
            }

            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }

            return finalDmg;
        }
        return 0;
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
        if (this.zone != null) {
            applyBossAura(this.currentLevel >= 1 ? AURA_EVOLVE_1 : AURA_SPAWN_1);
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
        this.mc();
        if (this.currentLevel > 0 && this.bossStatus == BossStatus.AFK) {
            this.changeStatus(BossStatus.ACTIVE);
        }
        if (Util.canDoWithTime(st, 900000)) {
            this.leaveMapNew();
        }
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
        }
    }

    public void mc() {
        if (this.zone == null) {
            return;
        }
        Player mc = zone.getNpc();
        if (mc != null) {
            if (Util.canDoWithTime(lastTimeChat, 3000)) {
                Service.gI().chat(mc, text[indexChat]);
                indexChat = (indexChat + 1) % text.length;
                lastTimeChat = System.currentTimeMillis() + (indexChat == 0 ? 7000 : 0);
            }

            if (Util.canDoWithTime(lastTimeMove, 15000) && Util.isTrue(2, 3)) {
                int x = this.location.x + Util.nextInt(-100, 100);
                int y = (x > 156 && x < 611) ? 288 : 312;
                PlayerService.gI().playerMove(mc, x, y);
                lastTimeMove = System.currentTimeMillis();
            }
        }
    }
}
