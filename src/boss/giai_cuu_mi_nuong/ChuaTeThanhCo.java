package boss.giai_cuu_mi_nuong;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import boss.Boss_Manager.OtherBossManager;
import clan.Clan;
import consts.BossStatus;
import consts.BossType;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import map.ItemMap;
import map.Zone;
import map.phoban.GiaiCuuMiNuong;
import map.service.ChangeMapService;
import player.Player;
import server.ServerNotify;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

/**
 * Chúa tể Thành cổ - Boss cuối phó bản Giải cứu Mị Nương (map 185).
 * Võ đài trên cao của map 185 nằm tại y = 456 (x = 816..1128), sàn dưới tại y = 672.
 */
public class ChuaTeThanhCo extends Boss {

    public static final int ARENA_MAX_Y = 480;
    public static final int SPAWN_X = 972;
    public static final int SPAWN_Y = 456;

    private static final short ITEM_CAI_TRANG_MI_NUONG = 860;
    private static final short ITEM_MI_HOANG_KIM = 1761;
    private static final short[] BUFF_ITEMS_CAP_2 = new short[]{1150, 1151, 1152, 1153};
    private static final long WARN_COOLDOWN_MS = 3000L;

    private final Clan clan;
    private final int scaledDame;
    private final int scaledHp;
    private final ConcurrentHashMap<Long, Long> lastArenaWarnMap = new ConcurrentHashMap<>();
    private volatile boolean rewarded;
    private volatile boolean leftMap;

    public ChuaTeThanhCo(Zone zone, Clan clan, int dame, int hp) throws Exception {
        super(BossType.PHOBAN, BossID.CHUA_TE_THANH_CO, BossesData.CHUA_TE_THANH_CO);
        this.clan = clan;
        this.scaledDame = Math.max(dame, 2000);
        this.scaledHp = Math.max(hp, 5_000_000);
        this.zone = zone;
        this.zoneFinal = zone;
        this.changeStatus(BossStatus.RESPAWN);
    }

    @Override
    public void initBase() {
        super.initBase();
        if (this.scaledHp > 0) {
            this.nPoint.dameg = this.scaledDame;
            this.nPoint.hpg = this.scaledHp;
            this.nPoint.hp = this.scaledHp;
            this.nPoint.calPoint();
        }
    }

    @Override
    public void rest() {
        // Không tự hồi sinh sau khi bị hạ trong phó bản
    }

    @Override
    public void joinMap() {
        if (this.zone == null) {
            return;
        }
        int y = this.zone.map.yPhysicInTop(SPAWN_X, SPAWN_Y - 24);
        ChangeMapService.gI().changeMap(this, this.zone, SPAWN_X, y > 0 ? y : SPAWN_Y);
        Service.gI().sendFlagBag(this);
        this.changeStatus(BossStatus.CHAT_S);
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        if (plAtt != null && plAtt.isPl() && plAtt.location != null && plAtt.location.y > ARENA_MAX_Y) {
            long now = System.currentTimeMillis();
            Long lastWarn = this.lastArenaWarnMap.get(plAtt.id);
            if (lastWarn == null || now - lastWarn >= WARN_COOLDOWN_MS) {
                this.lastArenaWarnMap.put(plAtt.id, now);
                Service.gI().sendThongBao(plAtt, "Hãy đứng trên võ đài để tấn công Chúa tể Thành cổ!");
            }
            if (this.nPoint.hp > 1) {
                this.nPoint.subHP(1);
            }
            return 1;
        }
        if (rollDodgeWithThd(plAtt, piercing, this.nPoint.tlNeDon, 1000)) {
            this.chat("Xí hụt");
            return 0;
        }
        if (isNrnmCapped(plAtt)) {
            return 1;
        }
        long finalDame = this.nPoint.subDameInjureWithDeff(Math.min(Math.max(0L, damage), (long) Integer.MAX_VALUE + Math.max(0L, (long) this.nPoint.def)));
        if (finalDame < 1) {
            finalDame = 1;
        }
        int finalDamage = applyDamageAndLeaderboard(plAtt, finalDame, -1L);
        if (this.isDie()) {
            this.setDie(plAtt);
            die(plAtt);
        }
        return finalDamage;
    }

    /**
     * Sát thương hỗ trợ từ Sơn Tinh / Thủy Tinh - luôn chừa tối thiểu 1 HP để người chơi kết liễu.
     */
    public synchronized void applySupportDamage(long damage) {
        if (this.isDie() || damage <= 0 || this.nPoint == null) {
            return;
        }
        long safeDmg = Math.min(damage, Math.max(0L, this.nPoint.hp - 1L));
        if (safeDmg > 0) {
            this.nPoint.subHP(safeDmg);
            Service.gI().Send_Info_NV_do_Injure(this);
        }
    }

    @Override
    public void reward(Player plKill) {
        if (this.rewarded || this.zone == null) {
            return;
        }
        this.rewarded = true;

        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(30, 100)) {
            int dy = this.zone.map.yPhysicInTop(this.location.x, this.location.y - 24);
            long dropOwner = plKill != null ? plKill.id : -1;
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, this.location.x, dy, dropOwner));
        }

        List<Player> playersInZone = new ArrayList<>(this.zone.getPlayers());
        for (Player pl : playersInZone) {
            if (pl == null || !pl.isPl()) {
                continue;
            }
            if (this.clan != null && (pl.clan == null || pl.clan.id != this.clan.id)) {
                continue;
            }
            grantCostumeReward(pl);
            grantBuffCap2Reward(pl);
            Service.gI().sendThongBao(pl, "Chúc mừng! Bang hội của bạn đã giải cứu Mị Nương thành công!");
        }

        if (this.clan != null) {
            ServerNotify.gI().notify("Bang hội " + this.clan.name + " đã hạ gục Chúa tể Thành cổ và giải cứu Mị Nương thành công!");
            GiaiCuuMiNuong dungeon = this.clan.giaiCuuMiNuong;
            if (dungeon != null) {
                dungeon.onChuaTeThanhCoDead();
            }
        }
    }

    private void grantCostumeReward(Player pl) {
        boolean isGolden = Util.isTrue(20, 100);
        short itemId = isGolden ? ITEM_MI_HOANG_KIM : ITEM_CAI_TRANG_MI_NUONG;
        Item ct = ItemService.gI().createNewItem(itemId, 1);
        if (ct == null || ct.template == null) {
            return;
        }
        ct.itemOptions.clear();
        if (isGolden) {
            ct.itemOptions.add(new Item.ItemOption(50, Util.nextInt(25, 35)));
            ct.itemOptions.add(new Item.ItemOption(77, Util.nextInt(25, 35)));
            ct.itemOptions.add(new Item.ItemOption(103, Util.nextInt(25, 35)));
            ct.itemOptions.add(new Item.ItemOption(117, 20));
            ct.itemOptions.add(new Item.ItemOption(30, 0));
            ct.itemOptions.add(new Item.ItemOption(93, Util.nextInt(7, 15)));
        } else {
            ct.itemOptions.add(new Item.ItemOption(50, Util.nextInt(15, 24)));
            ct.itemOptions.add(new Item.ItemOption(77, Util.nextInt(15, 24)));
            ct.itemOptions.add(new Item.ItemOption(103, Util.nextInt(15, 24)));
            ct.itemOptions.add(new Item.ItemOption(117, 15));
            ct.itemOptions.add(new Item.ItemOption(154, 0));
            ct.itemOptions.add(new Item.ItemOption(93, Util.nextInt(3, 15)));
        }
        giveOrDrop(pl, ct);
    }

    private void grantBuffCap2Reward(Player pl) {
        short buffId = BUFF_ITEMS_CAP_2[Util.nextInt(0, BUFF_ITEMS_CAP_2.length - 1)];
        Item buff = ItemService.gI().createNewItem(buffId, 1);
        if (buff == null || buff.template == null) {
            return;
        }
        giveOrDrop(pl, buff);
    }

    private void giveOrDrop(Player pl, Item item) {
        if (InventoryService.gI().getCountEmptyBag(pl) > 0
                && InventoryService.gI().addItemBag(pl, item)) {
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendThongBao(pl, "Bạn nhận được " + item.template.name + "!");
        } else {
            int dropY = this.zone.map.yPhysicInTop(pl.location.x, pl.location.y - 24);
            ItemMap it = new ItemMap(this.zone, item.template.id, item.quantity, pl.location.x, dropY > 0 ? dropY : pl.location.y, pl.id);
            it.options.addAll(item.itemOptions);
            Service.gI().dropItemMap(this.zone, it);
            Service.gI().sendThongBao(pl, "Hành trang đầy! " + item.template.name + " đã rơi xuống đất.");
        }
    }

    @Override
    public void die(Player plKill) {
        if (plKill != null && !plKill.isBot) {
            reward(plKill);
        } else {
            reward(null);
        }
        this.changeStatus(BossStatus.DIE);
    }

    @Override
    public void leaveMap() {
        if (this.leftMap) {
            return;
        }
        this.leftMap = true;
        if (this.clan != null && this.clan.giaiCuuMiNuong != null && !this.rewarded) {
            this.clan.giaiCuuMiNuong.onChuaTeThanhCoDead();
        }
        this.lastArenaWarnMap.clear();
        ChangeMapService.gI().exitMap(this);
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        OtherBossManager.gI().removeBoss(this);
        this.dispose();
    }
}
