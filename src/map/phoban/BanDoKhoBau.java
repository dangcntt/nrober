package map.phoban;

import utils.Functions;
import boss.Boss;
import boss.ban_do_kho_bau.TrungUyXanhLo;
import clan.Clan;
import map.TrapMap;
import map.Zone;
import mob.Mob;
import player.Player;
import services.ItemTimeService;
import map.service.MapService;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import server.Maintenance;
import map.service.ItemMapService;
import utils.TimeUtil;

@Data
public class BanDoKhoBau implements Runnable {

    public static final long POWER_CAN_GO_TO_DBKB = 2000000000;
    public static final int AVAILABLE = 50;
    public static final int TIME_BAN_DO_KHO_BAU = 1800000;
    public int id;
    public byte level;
    public final List<Zone> zones;
    public volatile Clan clan;
    public volatile boolean isOpened;
    private long lastTimeOpen;
    private boolean kickoutbdkb;
    private long timeKickOutBDKB;
    private volatile Boss boss;
    private long lastTimeSendNotify;
    private boolean allCharactersDead;

    public void addZone(Zone zone) {
        this.zones.add(zone);
    }

    public BanDoKhoBau(int id) {
        this.id = id;
        this.zones = new ArrayList<>();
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

    public void update() {
        if (isOpened) {
            if (Util.canDoWithTime(lastTimeOpen, TIME_BAN_DO_KHO_BAU) || (kickoutbdkb && Util.canDoWithTime(timeKickOutBDKB, 60000))) {
                finish();
                dispose();
                return;
            }

            allCharactersDead = true;
            for (Zone zone : zones) {
                if (zone == null || zone.map == null) {
                    continue;
                }

                if (zone.map.mapId == 135) {
                    for (Player pl : zone.getNotBosses()) {
                        if (pl != null) {
                            TrapMap trap = zone.isInTrap(pl);
                            if (trap != null) {
                                trap.doPlayer(pl);
                            }
                        }
                    }
                }

                for (Mob mob : zone.mobs) {
                    if (!mob.isDie()) {
                        allCharactersDead = false;
                        break;
                    }
                }

                if (allCharactersDead) {
                    for (Player cBoss : zone.getBosses()) {
                        if (!cBoss.isDie()) {
                            allCharactersDead = false;
                            break;
                        }
                    }
                }
            }

            if (!kickoutbdkb && (allCharactersDead || Util.canDoWithTime(lastTimeOpen, TIME_BAN_DO_KHO_BAU - 60000))) {
                kickoutbdkb = true;
                timeKickOutBDKB = System.currentTimeMillis();
            }

            if (kickoutbdkb && Util.canDoWithTime(lastTimeSendNotify, 10000)) {
                lastTimeSendNotify = System.currentTimeMillis();
                for (Zone zone : zones) {
                    if (zone == null) {
                        continue;
                    }
                    List<Player> players = new ArrayList<>(zone.getPlayers());
                    for (Player pl : players) {
                        if (pl != null) {
                            Service.gI().sendThongBao(pl, "Cái hang này sắp sập rồi, chúng ta phải rời khỏi đây ngay " + TimeUtil.getTimeLeft(timeKickOutBDKB, 60) + " nữa");
                        }
                    }
                }
            }

        }
    }

    public void openBanDoKhoBau(Player plOpen, Clan clan, byte level) {
        if (clan == null) {
            return;
        }
        boolean opened = false;
        synchronized (this) {
            if (this.isOpened) {
                return;
            }
            try {
                this.level = level;
                this.lastTimeOpen = System.currentTimeMillis();
                this.clan = clan;
                this.clan.lastTimeOpenBanDoKhoBau = this.lastTimeOpen;
                this.clan.playerOpenBanDoKhoBau = plOpen;
                this.clan.BanDoKhoBau = this;
                this.kickoutbdkb = false;
                this.isOpened = true;
                this.allCharactersDead = false;
                this.init();
                sendTextBanDoKhoBau();
                opened = true;
            } catch (Exception e) {
                e.printStackTrace();
                clan.lastTimeOpenBanDoKhoBau = 0;
                this.dispose();
            }
        }
        if (opened) {
            ChangeMapService.gI().goToDBKB(plOpen);
        }
    }

    public void sendThanhTichBanDoKhoBau(Player pl) {
        if (pl == null) {
            return;
        }
        Clan c = pl.clan;
        if (c == null || c.BanDoKhoBau != this) {
            return;
        }

        long timeDone = System.currentTimeMillis() - c.lastTimeOpenBanDoKhoBau;
        if (timeDone < 0) {
            timeDone = 0;
        }
        int levelDone = c.BanDoKhoBau.level;
        if (levelDone > c.levelDoneBanDoKhoBau) {
            c.levelDoneBanDoKhoBau = levelDone;
            c.thoiGianHoanThanhBDKB = timeDone;
        } else if (levelDone == c.levelDoneBanDoKhoBau
                && timeDone < c.thoiGianHoanThanhBDKB) {
            c.thoiGianHoanThanhBDKB = timeDone;
        }

        c.updatethanhTichBDKBForLeader();
        c.updateThongTinLeader(c.id);
    }

    private void init() {
        //Hồi sinh quái
        for (Zone zone : this.zones) {
            if (zone == null || zone.map == null) {
                continue;
            }
            for (TrapMap trap : zone.trapMaps) {
                trap.dame = this.level * 100000;
            }

            if (zone.map.mapId == 135 || zone.map.mapId == 136 || zone.map.mapId == 137) {
                List<Mob> mobs = zone.mobs;
                for (int i = 0; i < mobs.size(); i++) {
                    Mob mob = mobs.get(i);
                    if (((i == 5 || i == 10) && zone.map.mapId == 135) || (i == 5 && zone.map.mapId == 136) || (i == 5 && zone.map.mapId == 137)) {
                        mob.lvMob = 1;
                        mob.point.dame = (int) Math.min((long) level * 600 * mob.tempId * 10, 2_147_483_647);
                        mob.point.maxHp = (int) Math.min((long) level * 469799 * mob.tempId, 2_147_483_647);
                        mob.hoiSinh();
                        mob.hoiSinhMobPhoBan();
                    } else {
                        mob.lvMob = 0;
                        mob.point.dame = (int) Math.min((long) level * 200 * mob.tempId, 2_147_483_647);
                        mob.point.maxHp = (int) Math.min((long) level * 469799 * mob.tempId, 2_147_483_647);
                        mob.hoiSinh();
                        mob.hoiSinhMobPhoBan();
                    }
                }
            } else {
                for (Mob mob : zone.mobs) {
                    mob.point.dame = (int) Math.min((long) level * 31 * 50 * mob.tempId, 2_147_483_647);
                    mob.point.maxHp = (int) Math.min((long) level * 310799 * 50 * mob.tempId, 2_147_483_647);
                    mob.hoiSinh();
                    mob.hoiSinhMobPhoBan();
                }
            }

            if (zone.map.mapId == 137) {
                try {
                    long bossDamage = 200000L * level;
                    long bossMaxHealth = 20000000L * level;
                    bossDamage = Math.min(bossDamage, 200000000L);
                    bossMaxHealth = Math.min(bossMaxHealth, 2000000000L);
                    boss = new TrungUyXanhLo(
                            zone,
                            level,
                            (int) bossDamage,
                            (int) bossMaxHealth
                    );
                } catch (Exception exception) {
                }
            }
        }
        Thread thread = new Thread(this, "Bản Đồ Kho Báu: " + (this.clan != null ? this.clan.name : this.id));
        thread.setDaemon(true);
        thread.start();
    }

    public void finish() {
        for (Zone zone : zones) {
            if (zone == null) {
                continue;
            }
            List<Player> playersSnapshot = new ArrayList<>(zone.getPlayers());
            for (Player pl : playersSnapshot) {
                if (pl != null && pl.clan != null && pl.clan.BanDoKhoBau == this) {
                    sendThanhTichBanDoKhoBau(pl);
                }
                kickOutOfBDKB(pl);
            }
        }
    }

    private void kickOutOfBDKB(Player player) {
        if (player == null || player.zone == null || player.zone.map == null) {
            return;
        }
        if (MapService.gI().isMapBanDoKhoBau(player.zone.map.mapId)) {
            ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 1038);
        }
    }

    public Zone getMapById(int mapId) {
        for (Zone zone : this.zones) {
            if (zone != null && zone.map != null && zone.map.mapId == mapId) {
                return zone;
            }
        }
        return null;
    }

    private void sendTextBanDoKhoBau() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().sendTextBanDoKhoBau(pl);
            }
        }
    }

    private void removeTextBanDoKhoBau() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().removeTextBanDoKhoBau(pl);
            }
        }
    }

    public synchronized void dispose() {
        if (!this.isOpened && this.clan == null && this.boss == null) {
            return;
        }
        Boss b = this.boss;
        this.boss = null;
        if (b != null) {
            b.leaveMap();
        }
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
        this.removeTextBanDoKhoBau();
        this.allCharactersDead = false;
        this.isOpened = false;
        Clan c = this.clan;
        if (c != null && c.BanDoKhoBau == this) {
            c.BanDoKhoBau = null;
        }
        this.clan = null;
        this.kickoutbdkb = false;
    }
}
