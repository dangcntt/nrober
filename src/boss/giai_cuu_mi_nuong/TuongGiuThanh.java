package boss.giai_cuu_mi_nuong;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import boss.Boss_Manager.OtherBossManager;
import clan.Clan;
import consts.BossStatus;
import consts.BossType;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import map.ItemMap;
import map.Zone;
import map.phoban.GiaiCuuMiNuong;
import map.service.ChangeMapService;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

/**
 * Tướng Giữ Thành - Boss tầng 2 phó bản Giải cứu Mị Nương (map 184).
 */
public class TuongGiuThanh extends Boss {

    private static final short[] BUFF_ITEMS_CAP_2 = new short[]{1150, 1151, 1152, 1153};

    private final Clan clan;
    private final int scaledDame;
    private final int scaledHp;
    private final int spawnX;
    private final int spawnY;
    private final AtomicBoolean rewarded = new AtomicBoolean(false);
    private volatile boolean leftMap;

    public TuongGiuThanh(Zone zone, Clan clan, int dame, int hp, int spawnX, int spawnY) throws Exception {
        super(BossType.PHOBAN, BossID.TUONG_GIU_THANH, BossesData.TUONG_GIU_THANH);
        this.clan = clan;
        this.scaledDame = Math.max(dame, 1000);
        this.scaledHp = Math.max(hp, 1_000_000);
        this.spawnX = spawnX;
        this.spawnY = spawnY;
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
        int y = this.zone.map.yPhysicInTop(this.spawnX, this.spawnY - 24);
        ChangeMapService.gI().changeMap(this, this.zone, this.spawnX, y > 0 ? y : this.spawnY);
        Service.gI().sendFlagBag(this);
        this.changeStatus(BossStatus.CHAT_S);
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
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

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || !this.rewarded.compareAndSet(false, true)) {
            return;
        }
        List<Player> playersInZone = new ArrayList<>(this.zone.getPlayers());
        for (Player pl : playersInZone) {
            if (pl == null || !pl.isPl()) {
                continue;
            }
            if (this.clan != null && (pl.clan == null || pl.clan.id != this.clan.id)) {
                continue;
            }
            short itemId = BUFF_ITEMS_CAP_2[Util.nextInt(0, BUFF_ITEMS_CAP_2.length - 1)];
            Item rewardItem = ItemService.gI().createNewItem(itemId, 1);
            if (rewardItem == null || rewardItem.template == null) {
                continue;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) > 0
                    && InventoryService.gI().addItemBag(pl, rewardItem)) {
                InventoryService.gI().sendItemBags(pl);
                Service.gI().sendThongBao(pl, "Hạ Tướng Giữ Thành! Bạn nhận được " + rewardItem.template.name + ".");
            } else {
                int dropY = this.zone.map.yPhysicInTop(pl.location.x, pl.location.y - 24);
                ItemMap it = new ItemMap(this.zone, itemId, 1, pl.location.x, dropY > 0 ? dropY : pl.location.y, pl.id);
                Service.gI().dropItemMap(this.zone, it);
                Service.gI().sendThongBao(pl, "Hành trang đầy! " + rewardItem.template.name + " đã rơi xuống đất.");
            }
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
        if (this.clan != null) {
            GiaiCuuMiNuong dungeon = this.clan.giaiCuuMiNuong;
            if (dungeon != null) {
                dungeon.onTuongGiuThanhDead(this);
            }
        }
        ChangeMapService.gI().exitMap(this);
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        OtherBossManager.gI().removeBoss(this);
        this.dispose();
    }
}
