package map.phoban;
import utils.Functions;
import boss.Boss;
import boss.doanh_trai.NinjaAoTim;
import boss.doanh_trai.RobotVeSi;
import boss.doanh_trai.TrungUyThep;
import boss.doanh_trai.TrungUyTrang;
import boss.doanh_trai.TrungUyXanhLo;
import clan.Clan;
import map.Zone;
import mob.Mob;
import player.Player;
import map.service.ChangeMapService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Data;
import map.ItemMap;
import server.Maintenance;
import map.service.ItemMapService;
import services.ItemTimeService;
import map.service.MapService;
import services.Service;
import utils.Util;

@Data
public class RedRibbonHQ implements Runnable {

    //bang hội đủ số người mới đc mở
    public static final int N_PLAYER_CLAN = 5;
    //số người đứng cùng khu
    public static final int N_PLAYER_MAP = 1;
    public static final int AVAILABLE = 50;
    public static final int TIME_DOANH_TRAI = 1800000;
    public static final int TIME_PICK_DOANH_TRAI = 300000;

    public int id;
    public final List<Zone> zones;
    private volatile Clan clan;

    private long lastTimeOpen;
    public volatile boolean isOpened;
    public boolean isTimePicking;
    public long lastTimePick;
    public boolean winDT;
    public List<Boss> bosses = new CopyOnWriteArrayList<>();

    public RedRibbonHQ(int id) {
        this.id = id;
        this.zones = new ArrayList<>();
    }

    public void addZone(Zone zone) {
        this.zones.add(zone);
    }

    public Zone getMapById(int mapId) {
        for (Zone zone : this.zones) {
            if (zone != null && zone.map != null && zone.map.mapId == mapId) {
                return zone;
            }
        }
        return null;
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning && isOpened) {
            try {
                long startTime = System.currentTimeMillis();
                update();
                Functions.sleep(Math.max(150 - (System.currentTimeMillis() - startTime), 10));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void openDoanhTrai(Player player) {
        if (player == null) {
            return;
        }
        Clan c = player.clan;
        if (c == null) {
            return;
        }
        List<Player> plJoinDT = new ArrayList<>();
        synchronized (this) {
            if (this.isOpened) {
                return;
            }
            try {
                this.lastTimeOpen = System.currentTimeMillis();
                this.clan = c;
                c.doanhTrai = this;
                c.playerOpenDoanhTrai = player;
                c.lastTimeOpenDoanhTrai = this.lastTimeOpen;
                c.haveGoneDoanhTrai = false;
                this.winDT = false;
                this.isTimePicking = false;
                sendTextDoanhTrai();
                //Khởi tạo quái, boss
                this.isOpened = true;
                this.init();
            } catch (Exception e) {
                e.printStackTrace();
                c.lastTimeOpenDoanhTrai = 0;
                c.haveGoneDoanhTrai = false;
                this.dispose();
                return;
            }
            //Đưa thành viên vào doanh trại
            if (player.zone != null) {
                for (Player pl : new ArrayList<>(player.zone.getPlayers())) {
                    if (pl != null && !pl.equals(player) && pl.clan != null
                            && pl.clan.equals(c) && pl.location != null
                            && pl.location.x >= 1285
                            && pl.location.x <= 1645) {
                        plJoinDT.add(pl);
                    }
                }
            }
        }
        for (Player pl : plJoinDT) {
            if (pl.clanMember == null || pl.clanMember.getNumDateFromJoinTimeToToday() < 1 || pl.isDie()) {
                continue;
            }
            pl.lastTimeJoinDT = System.currentTimeMillis();
            ChangeMapService.gI().changeMapInYard(pl, 53, -1, 60);
        }
        player.lastTimeJoinDT = System.currentTimeMillis();
        ChangeMapService.gI().changeMapInYard(player, 53, -1, 60);
    }

    private void init() {
        long totalDamage = 0;
        long totalHp = 0;

        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player player : new ArrayList<>(c.membersInGame)) {
            if (player != null && player.nPoint != null) {
                totalDamage += player.nPoint.dame;
                totalHp += player.nPoint.hpMax;
            }
        }

        // Hồi sinh quái
        for (Zone zone : this.zones) {
            if (zone == null || zone.map == null) {
                continue;
            }
            for (Mob mob : zone.mobs) {
                long mobTempId = mob.tempId;
                mob.point.dame = (int) ((mobTempId != 0) ? Math.min(totalHp / mobTempId, 2_147_483_647L) : 0);
                mob.point.maxHp = (int) ((mobTempId != 0) ? Math.min(totalDamage * mobTempId, 2_147_483_647) : 0);
                mob.lvMob = 0;
                mob.hoiSinh();
                mob.hoiSinhMobPhoBan();
            }

            long dame = totalHp / 20;
            long hp = totalDamage * 50;

            if (zone.map.mapId == 59) {
                try {
                    long bossDamage = Math.min(dame, 200_000_000L);
                    long bossMaxHealth = Math.min(hp, 2_147_483_647L);
                    bosses.add(new TrungUyTrang(
                            zone,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }
            if (zone.map.mapId == 62) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.1), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.1), 2_147_483_647);
                    bosses.add(new TrungUyXanhLo(
                            zone,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }
            if (zone.map.mapId == 55) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.15), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.15), 2_147_483_647L);
                    bosses.add(new TrungUyThep(
                            zone,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }
            if (zone.map.mapId == 54) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.2), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.2), 2_147_483_647);
                    bosses.add(new NinjaAoTim(
                            zone,
                            clan,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    ));
                } catch (Exception e) {
                }
            }

            if (zone.map.mapId == 57) {
                try {
                    long bossDamage = Math.min((long) (dame * 1.3), 200_000_000L);
                    long bossMaxHealth = Math.min((long) (hp * 1.3), 2_147_483_647);
                    for (int i = 0; i < 4; i++) {
                        bosses.add(new RobotVeSi(
                                zone,
                                i,
                                (int) bossDamage,
                                (int) bossMaxHealth
                        ));
                    }
                } catch (Exception e) {
                }
            }
        }
        Thread thread = new Thread(this, "Doanh Trại: " + c.name);
        thread.setDaemon(true);
        thread.start();
    }

    public void update() {
        if (isOpened) {
            if ((!isTimePicking && Util.canDoWithTime(lastTimeOpen, TIME_DOANH_TRAI)) || (isTimePicking && Util.canDoWithTime(lastTimePick, TIME_PICK_DOANH_TRAI))) {
                finish();
                dispose();
                return;
            }

            boolean allCharactersDead = true;
            for (Zone zone : zones) {
                if (zone == null) {
                    continue;
                }
                for (Mob mob : zone.mobs) {
                    if (!mob.isDie()) {
                        allCharactersDead = false;
                        break;
                    }
                }

                if (allCharactersDead) {
                    for (Player boss : new ArrayList<>(zone.getBosses())) {
                        if (boss != null && !boss.isDie()) {
                            allCharactersDead = false;
                            break;
                        }
                    }
                }
            }
            if (allCharactersDead && !winDT) {
                winDT = true;
                for (Zone zone : zones) {
                    if (zone == null) {
                        continue;
                    }
                    List<Player> players = new ArrayList<>(zone.getPlayers());
                    for (Player pl : players) {
                        if (pl != null) {
                            Service.gI().sendThongBao(pl, "Mau đi tìm Độc Nhãn");
                        }
                    }
                }
            }

        }
    }

    public ItemMap NR(Zone zone) {
        int x = Util.nextInt(100, zone.map.mapWidth - 100);
        int y = zone.map.yPhysicInTop(x, 100);
        int nr = Util.isTrue(1, 500) ? Util.nextInt(14, 18) : Util.nextInt(18, 20);
        ItemMap it = new ItemMap(zone, nr, 1, x, y, -1);
        return it;
    }

    public void randomNR() {
        for (Zone zone : zones) {
            Service.gI().dropItemMap(zone, NR(zone));
            Service.gI().dropItemMap(zone, NR(zone));
            Service.gI().dropItemMap(zone, NR(zone));
            if (Util.isTrue(1, 2)) {
                Service.gI().dropItemMap(zone, NR(zone));
            }
            if (Util.isTrue(1, 3)) {
                Service.gI().dropItemMap(zone, NR(zone));
            }
            if (Util.isTrue(1, 4)) {
                Service.gI().dropItemMap(zone, NR(zone));
            }
            if (Util.isTrue(1, 5)) {
                Service.gI().dropItemMap(zone, NR(zone));
            }
        }
    }

    public void finish() {
        for (Zone zone : zones) {
            if (zone == null) {
                continue;
            }
            List<Player> playersSnapshot = new ArrayList<>(zone.getPlayers());
            for (int i = playersSnapshot.size() - 1; i >= 0; i--) {
                kickOutOfDT(playersSnapshot.get(i));
            }
        }
    }

    private void kickOutOfDT(Player player) {
        if (player == null || player.zone == null || player.zone.map == null) {
            return;
        }
        if (MapService.gI().isMapDoanhTrai(player.zone.map.mapId)) {
            Service.gI().sendThongBao(player, "Đã hết thời gian, bạn sẽ được đưa về nhà");
            ChangeMapService.gI().changeMapBySpaceShip(player, 21 + player.gender, -1, -1);
        }
    }

    private void sendTextDoanhTrai() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().sendTextDoanhTrai(pl);
            }
        }
    }

    public void sendTextTimePickDoanhTrai() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().sendTextTimePickDoanhTrai(pl);
            }
        }
    }

    private void removeTextDoanhTrai() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().removeTextDoanhTrai(pl);
            }
        }
    }

    public void updateHPDame() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        long totalDame = 0;
        long totalHp = 0;
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null && pl.nPoint != null) {
                totalDame += pl.nPoint.dame;
                totalHp += pl.nPoint.hpMax;
            }
        }

        //update hp dame quái
        for (Zone zone : this.zones) {
            for (Mob mob : zone.mobs) {
                if (mob.isDie()) {
                    continue;
                }
                long rawMobDame = mob.tempId > 0 ? totalHp / mob.tempId : totalHp;
                long rawMobMaxHp = (mob.tempId > 0 && totalDame > Integer.MAX_VALUE / mob.tempId)
                        ? Integer.MAX_VALUE
                        : (totalDame * mob.tempId);
                mob.point.dame = (int) Math.max(1L, Math.min(rawMobDame, 2_147_483_647L));
                mob.point.maxHp = (int) Math.max(1L, Math.min(rawMobMaxHp, 2_147_483_647L));
                mob.point.hp = mob.point.maxHp;
                mob.setTiemNang();
            }
        }

        long dame = totalHp / 20;
        long hp = totalDame * 50;
        for (Boss boss : bosses) {
            if (boss == null || boss.isDie() || boss.zone == null || boss.zone.map == null) {
                continue;
            }
            if (boss.zone.map.mapId == 59) {
                try {
                    long bossDamage = (dame);
                    long bossMaxHealth = (hp);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
            if (boss.zone.map.mapId == 62) {
                try {
                    long bossDamage = (long) (dame * 1.1);
                    long bossMaxHealth = (long) (hp * 1.1);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
            if (boss.zone.map.mapId == 55) {
                try {
                    long bossDamage = (long) (dame * 1.15);
                    long bossMaxHealth = (long) (hp * 1.15);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
            if (boss.zone.map.mapId == 54) {
                try {
                    long bossDamage = (long) (dame * 1.2);
                    long bossMaxHealth = (long) (hp * 1.2);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    if (boss.id >= -14 && boss.id <= -9) {
                        bossDamage /= 10;
                        bossMaxHealth /= 10;
                    }
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }

            if (boss.zone.map.mapId == 57) {
                try {
                    long bossDamage = (long) (dame * 1.3);
                    long bossMaxHealth = (long) (hp * 1.3);
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss.nPoint.hpMax = (int) bossMaxHealth;
                    boss.nPoint.dame = (int) bossDamage;
                    boss.nPoint.hp = boss.nPoint.hpMax;
                } catch (Exception exception) {
                }
            }
        }

    }

    public synchronized void dispose() {
        if (!this.isOpened && this.clan == null && this.bosses.isEmpty()) {
            return;
        }
        this.removeTextDoanhTrai();
        // remove bosses
        List<Boss> bossSnapshot = new ArrayList<>(this.bosses);
        this.bosses.clear();
        for (Boss boss : bossSnapshot) {
            if (boss != null && !boss.isDie()) {
                boss.leaveMap();
            }
        }
        // remove itemmap
        for (Zone zone : zones) {
            if (zone == null) {
                continue;
            }
            for (int i = zone.items.size() - 1; i >= 0; i--) {
                if (i < zone.items.size()) {
                    ItemMapService.gI().removeItemMap(zone.items.get(i));
                }
            }
        }
        this.winDT = false;
        this.isOpened = false;
        Clan c = this.clan;
        if (c != null) {
            c.haveGoneDoanhTrai = true;
            if (c.doanhTrai == this) {
                c.doanhTrai = null;
            }
        }
        this.clan = null;
        this.isTimePicking = false;
    }
}
