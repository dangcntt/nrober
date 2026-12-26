package map.phoban;

import boss.Boss;
import boss.giai_cuu_mi_nuong.ChuaTeThanhCo;
import boss.giai_cuu_mi_nuong.TuongGiuThanh;
import clan.Clan;
import clan.ClanMember;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import map.Zone;
import map.service.ChangeMapService;
import map.service.ItemMapService;
import mob.Mob;
import player.Player;
import server.Maintenance;
import services.PlayerService;
import services.Service;
import services_dungeon.GiaiCuuMiNuongService;
import utils.Functions;
import utils.Util;

/**
 * Phó bản Giải cứu Mị Nương (maps 183 -> 184 -> 185).
 */
public class GiaiCuuMiNuong implements Runnable {

    public static final int MAP_LANH_DIA_BANG_HOI = 153;
    public static final int MAP_THANH_CO_1 = 183;
    public static final int MAP_THANH_CO_2 = 184;
    public static final int MAP_THANH_CO_3 = 185;

    public static final int CAPSULE_COST = 50;
    public static final int MIN_MEMBERS_IN_ZONE = 5;
    public static final long EMPTY_AUTO_CLOSE_MS = 180_000L;
    public static final long MAX_DURATION_MS = 1_800_000L;
    public static final long WATER_DAMAGE_INTERVAL_MS = 30_000L;
    public static final long SUPPORT_INTERVAL_MS = 20_000L;
    public static final long COMPLETE_KICK_DELAY_MS = 60_000L;
    public static final int ARENA_MAX_Y = ChuaTeThanhCo.ARENA_MAX_Y;

    public final int slotIndex;
    public final Zone zone183;
    public final Zone zone184;
    public final Zone zone185;
    public final List<Zone> zones;
    public final List<Boss> bosses;

    public volatile Clan clan;
    public volatile boolean isOpened;
    public volatile boolean stage1Cleared;
    public volatile boolean stage2Cleared;
    public volatile boolean completed;

    private volatile boolean stage2BossesSpawned;
    private volatile int stage2BossDeadCount;
    private final Set<TuongGiuThanh> deadStage2Bosses = Collections.newSetFromMap(new IdentityHashMap<>());
    private volatile boolean stage3BossSpawned;
    private volatile ChuaTeThanhCo chuateBoss;

    private volatile long lastTimeHasPlayer;
    private long lastTimeOpen;
    private long lastTimeWaterTick;
    private long lastTimeSupportTick;
    private long timeCompleted;
    private boolean supportSonTinhTurn = true;
    private Thread workerThread;

    public GiaiCuuMiNuong(int slotIndex, Zone zone183, Zone zone184, Zone zone185) {
        this.slotIndex = slotIndex;
        this.zone183 = zone183;
        this.zone184 = zone184;
        this.zone185 = zone185;
        this.zones = new ArrayList<>(3);
        this.zones.add(zone183);
        this.zones.add(zone184);
        this.zones.add(zone185);
        this.bosses = new ArrayList<>();
    }

    public synchronized void open(Player plOpen, Clan clan) {
        if (clan == null || this.isOpened) {
            return;
        }
        long now = System.currentTimeMillis();
        this.clan = clan;
        this.lastTimeOpen = now;
        this.lastTimeHasPlayer = now;
        this.lastTimeWaterTick = now;
        this.lastTimeSupportTick = now;
        this.isOpened = true;
        this.stage1Cleared = false;
        this.stage2Cleared = false;
        this.completed = false;
        this.stage2BossesSpawned = false;
        this.stage2BossDeadCount = 0;
        this.deadStage2Bosses.clear();
        this.stage3BossSpawned = false;
        this.chuateBoss = null;

        clan.giaiCuuMiNuong = this;
        clan.lastTimeOpenGiaiCuuMiNuong = now;
        clan.playerOpenGiaiCuuMiNuong = plOpen;

        scaleAndRespawnMobs();

        this.workerThread = new Thread(this, "GiaiCuuMiNuong-" + clan.id + "-Slot" + slotIndex);
        this.workerThread.setDaemon(true);
        this.workerThread.start();
    }

    private long computeClanTotalPower() {
        long total = 0L;
        Clan c = this.clan;
        if (c != null) {
            for (ClanMember cm : new ArrayList<>(c.members)) {
                if (cm != null && cm.powerPoint > 0) {
                    total += cm.powerPoint;
                }
            }
        }
        return Math.max(total, 1_000_000_000L);
    }

    private void scaleAndRespawnMobs() {
        long clanPower = computeClanTotalPower();
        // Tỉ lệ sức mạnh bang theo đơn vị tỷ sức mạnh (tối thiểu 1, tối đa 50)
        double scaleFactor = Math.max(1.0, Math.min(50.0, clanPower / 50_000_000_000.0 + 1.0));

        for (Zone z : new Zone[]{this.zone183, this.zone184}) {
            if (z == null || z.map == null) {
                continue;
            }
            double stageMult = (z.map.mapId == MAP_THANH_CO_2) ? 2.0 : 1.0;
            for (Mob mob : new ArrayList<>(z.mobs)) {
                if (mob == null) {
                    continue;
                }
                long baseHp = (z.map.mapId == MAP_THANH_CO_2) ? 4_000_000L : 500_000L;
                long newHp = (long) (baseHp * scaleFactor * stageMult);
                long newDame = (long) (25_000L * scaleFactor * stageMult);
                mob.point.maxHp = (int) Math.min(newHp, 1_500_000_000L);
                mob.point.dame = (int) Math.min(newDame, 500_000L);
                mob.hoiSinh();
                mob.hoiSinhMobPhoBan();
            }
        }
    }

    private boolean areAllMobsDead(Zone zone) {
        if (zone == null) {
            return true;
        }
        for (Mob mob : new ArrayList<>(zone.mobs)) {
            if (mob != null && !mob.isDie()) {
                return false;
            }
        }
        return true;
    }

    private boolean isAllEmpty() {
        for (Zone z : this.zones) {
            if (z != null && z.getNumOfPlayers() > 0) {
                return false;
            }
        }
        return true;
    }

    private void broadcastDungeon(String message) {
        for (Zone z : this.zones) {
            if (z == null) {
                continue;
            }
            for (Player pl : new ArrayList<>(z.getPlayers())) {
                if (pl != null && pl.isPl()) {
                    Service.gI().sendThongBao(pl, message);
                }
            }
        }
    }

    private void broadcastZone(Zone zone, String message) {
        if (zone == null) {
            return;
        }
        for (Player pl : new ArrayList<>(zone.getPlayers())) {
            if (pl != null && pl.isPl()) {
                Service.gI().sendThongBao(pl, message);
            }
        }
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning && this.isOpened) {
            try {
                long start = System.currentTimeMillis();
                update();
                long elapsed = System.currentTimeMillis() - start;
                Functions.sleep(Math.max(500L - elapsed, 100L));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (this.isOpened) {
            finish();
            dispose();
        }
    }

    public void update() {
        if (!this.isOpened) {
            return;
        }
        long now = System.currentTimeMillis();

        if (!isAllEmpty()) {
            this.lastTimeHasPlayer = now;
        } else if (now - this.lastTimeHasPlayer > EMPTY_AUTO_CLOSE_MS) {
            finish();
            dispose();
            return;
        }

        if (Util.canDoWithTime(this.lastTimeOpen, MAX_DURATION_MS)) {
            broadcastDungeon("Phó bản Giải cứu Mị Nương đã hết thời gian!");
            finish();
            dispose();
            return;
        }

        if (this.completed && Util.canDoWithTime(this.timeCompleted, COMPLETE_KICK_DELAY_MS)) {
            finish();
            dispose();
            return;
        }

        // Stage 1: Thành cổ 1 (map 183)
        if (!this.stage1Cleared && areAllMobsDead(this.zone183)) {
            this.stage1Cleared = true;
            broadcastDungeon("Cổng sang Thành cổ 2 đã mở!");
        }

        // Stage 2: Thành cổ 2 (map 184) -> hạ hết quái thì gọi 2 Tướng Giữ Thành
        if (this.stage1Cleared && !this.stage2BossesSpawned && areAllMobsDead(this.zone184)) {
            spawnTuongGiuThanhPair();
            if (!this.isOpened) {
                return;
            }
        }

        // Stage 3: Đấu trường Thành cổ (map 185)
        if (this.stage2Cleared && !this.stage3BossSpawned) {
            spawnChuaTeThanhCo();
            if (!this.isOpened) {
                return;
            }
        }

        // Cơ chế nước dâng & hỗ trợ Sơn Tinh / Thủy Tinh ở map 185
        if (this.stage3BossSpawned && !this.completed && this.zone185 != null && this.zone185.getNumOfPlayers() > 0) {
            if (Util.canDoWithTime(this.lastTimeWaterTick, WATER_DAMAGE_INTERVAL_MS)) {
                this.lastTimeWaterTick = now;
                applyRisingWaterDamage();
            }
            if (this.chuateBoss != null && !this.chuateBoss.isDie()
                    && Util.canDoWithTime(this.lastTimeSupportTick, SUPPORT_INTERVAL_MS)) {
                this.lastTimeSupportTick = now;
                triggerDeitySupport();
            }
        }
    }

    private void spawnTuongGiuThanhPair() {
        Clan c = this.clan;
        int memberScale = Math.max(5, c != null ? Math.min(c.members.size(), 50) : 5);
        int bossHp = (int) Math.min(100_000_000L * memberScale / 5L, 1_500_000_000L);
        int bossDame = (int) Math.min(40_000L * memberScale / 5L, 2_000_000L);
        TuongGiuThanh b1 = null;
        TuongGiuThanh b2 = null;
        boolean registered = false;
        try {
            b1 = new TuongGiuThanh(this.zone184, c, bossDame, bossHp, 360, 624);
            b2 = new TuongGiuThanh(this.zone184, c, bossDame, bossHp, 680, 624);
            synchronized (this) {
                if (this.isOpened) {
                    synchronized (this.bosses) {
                        this.bosses.add(b1);
                        this.bosses.add(b2);
                    }
                    this.stage2BossesSpawned = true;
                    registered = true;
                }
            }
            if (!registered) {
                try {
                    b1.leaveMap();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                try {
                    b2.leaveMap();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                return;
            }
            broadcastDungeon("2 Tướng Giữ Thành đã xuất hiện tại Thành cổ 2!");
        } catch (Exception e) {
            e.printStackTrace();
            if (!registered) {
                if (b1 != null) {
                    try {
                        b1.leaveMap();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                if (b2 != null) {
                    try {
                        b2.leaveMap();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            }
            broadcastDungeon("Không thể triệu hồi Tướng Giữ Thành, phó bản sẽ đóng lại.");
            finish();
            dispose();
        }
    }

    private void spawnChuaTeThanhCo() {
        Clan c = this.clan;
        int memberScale = Math.max(5, c != null ? Math.min(c.members.size(), 50) : 5);
        long clanPowerFactor = Math.max(1L, Math.min(20L, computeClanTotalPower() / 100_000_000_000L + 1L));
        int bossHp = (int) Math.min(250_000_000L * memberScale / 5L + clanPowerFactor * 20_000_000L, 1_900_000_000L);
        int bossDame = (int) Math.min(80_000L * memberScale / 5L, 3_000_000L);
        ChuaTeThanhCo boss = null;
        boolean registered = false;
        try {
            boss = new ChuaTeThanhCo(this.zone185, c, bossDame, bossHp);
            long now = System.currentTimeMillis();
            synchronized (this) {
                if (this.isOpened) {
                    this.chuateBoss = boss;
                    synchronized (this.bosses) {
                        this.bosses.add(boss);
                    }
                    this.lastTimeWaterTick = now;
                    this.lastTimeSupportTick = now;
                    this.stage3BossSpawned = true;
                    registered = true;
                }
            }
            if (!registered) {
                try {
                    boss.leaveMap();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
                return;
            }
            broadcastDungeon("Chúa tể Thành cổ đã xuất hiện trên võ đài! Hãy đứng trên võ đài để tránh nước dâng!");
        } catch (Exception e) {
            e.printStackTrace();
            if (!registered && boss != null) {
                try {
                    boss.leaveMap();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            broadcastDungeon("Không thể triệu hồi Chúa tể Thành cổ, phó bản sẽ đóng lại.");
            finish();
            dispose();
        }
    }

    private void applyRisingWaterDamage() {
        broadcastZone(this.zone185, "CẢNH BÁO: Nước lũ đang dâng lên! Hãy đứng trên võ đài trên cao!");
        for (Player pl : new ArrayList<>(this.zone185.getPlayers())) {
            if (pl == null || !pl.isPl() || pl.isDie() || pl.location == null) {
                continue;
            }
            if (pl.location.y > ARENA_MAX_Y) {
                long dmg = Math.max((long) pl.nPoint.hpMax * 6L / 10L, 1_000_000L);
                pl.nPoint.subHP(dmg);
                if (pl.nPoint.hp <= 0 || pl.isDie()) {
                    pl.setDie();
                }
                PlayerService.gI().sendInfoHp(pl);
                Service.gI().Send_Info_NV_do_Injure(pl);
                Service.gI().sendThongBao(pl, "Bạn bị nước lũ nhấn chìm vì đứng dưới võ đài!");
            }
        }
    }

    private void triggerDeitySupport() {
        if (this.chuateBoss == null || this.chuateBoss.isDie()) {
            return;
        }
        long supportDmg = Math.max((long) this.chuateBoss.nPoint.hpMax / 40L, 10_000L);
        if (this.supportSonTinhTurn) {
            broadcastZone(this.zone185, "Sơn Tinh nâng núi đá giáng đòn hỗ trợ, gây " + Util.numberToMoney(supportDmg) + " sát thương lên Chúa tể Thành cổ!");
        } else {
            broadcastZone(this.zone185, "Thủy Tinh dẹp sóng dữ tung đòn hỗ trợ, gây " + Util.numberToMoney(supportDmg) + " sát thương lên Chúa tể Thành cổ!");
        }
        this.supportSonTinhTurn = !this.supportSonTinhTurn;
        this.chuateBoss.applySupportDamage(supportDmg);
    }

    public synchronized void onTuongGiuThanhDead(TuongGiuThanh boss) {
        if (boss == null || !this.isOpened) {
            return;
        }
        if (!this.deadStage2Bosses.add(boss)) {
            return;
        }
        this.stage2BossDeadCount = this.deadStage2Bosses.size();
        if (!this.stage2Cleared && this.stage2BossDeadCount >= 2) {
            this.stage2Cleared = true;
            broadcastDungeon("Cổng sang Đấu trường Thành cổ đã mở!");
        }
    }

    public synchronized void onChuaTeThanhCoDead() {
        if (this.completed) {
            return;
        }
        this.completed = true;
        this.timeCompleted = System.currentTimeMillis();
        broadcastDungeon("Đã giải cứu Mị Nương! Bạn sẽ trở về Lãnh địa Bang Hội sau 60 giây.");
    }

    public Zone getMapById(int mapId) {
        for (Zone z : this.zones) {
            if (z != null && z.map != null && z.map.mapId == mapId) {
                return z;
            }
        }
        return null;
    }

    public void finish() {
        for (Zone z : this.zones) {
            if (z == null) {
                continue;
            }
            for (Player pl : new ArrayList<>(z.getPlayers())) {
                if (pl != null && pl.isPl()) {
                    ChangeMapService.gI().changeMapBySpaceShip(pl, MAP_LANH_DIA_BANG_HOI, -1, 369);
                }
            }
        }
    }

    public synchronized void dispose() {
        if (!this.isOpened && this.clan == null) {
            return;
        }
        this.isOpened = false;

        for (Zone z : this.zones) {
            if (z == null) {
                continue;
            }
            for (int i = z.items.size() - 1; i >= 0; i--) {
                if (i < z.items.size()) {
                    ItemMapService.gI().removeItemMap(z.items.get(i));
                }
            }
        }

        List<Boss> bossSnapshot;
        synchronized (this.bosses) {
            bossSnapshot = new ArrayList<>(this.bosses);
            this.bosses.clear();
        }
        for (Boss boss : bossSnapshot) {
            if (boss != null && !boss.isDie()) {
                try {
                    boss.leaveMap();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        Clan c = this.clan;
        if (c != null) {
            if (c.giaiCuuMiNuong == this) {
                c.giaiCuuMiNuong = null;
            }
            this.clan = null;
        }
        this.deadStage2Bosses.clear();
        this.stage2BossDeadCount = 0;
        this.stage1Cleared = false;
        this.stage2Cleared = false;
        this.stage2BossesSpawned = false;
        this.stage3BossSpawned = false;
        this.completed = false;
        this.chuateBoss = null;
        GiaiCuuMiNuongService.gI().releaseSlot(this);
    }
}
