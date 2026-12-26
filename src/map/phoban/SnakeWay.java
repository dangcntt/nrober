package map.phoban;

import utils.Functions;
import boss_con_duong_ran_doc.SAIBAMEN;
import boss_con_duong_ran_doc.NADIC;
import boss_con_duong_ran_doc.CADICH;
import boss.Boss;
import consts.BossStatus;
import clan.Clan;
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
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Data;
import server.Maintenance;
import map.service.ItemMapService;
import utils.TimeUtil;

@Data
public class SnakeWay implements Runnable {

    public static final long POWER_CAN_GO_TO_CDRD = 2000000000;
    public static final int AVAILABLE = 50;
    public static final int TIME_CON_DUONG_RAN_DOC = 1800000;

    public int id;
    public byte level;
    public final List<Zone> zones;

    public volatile Clan clan;
    public volatile boolean isOpened;
    private long lastTimeOpen;
    private long lastTimeUpdateMessage;
    private boolean kickoutcdrd;
    private long timeKickOutCDRD;
    public List<Boss> bosses = new CopyOnWriteArrayList<>();
    public boolean endCDRD;
    public boolean allMobsDead;

    public void addZone(Zone zone) {
        this.zones.add(zone);
    }

    public SnakeWay(int id) {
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
            if (Util.canDoWithTime(lastTimeOpen, TIME_CON_DUONG_RAN_DOC) || (kickoutcdrd && Util.canDoWithTime(timeKickOutCDRD, 60000))) {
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
            }
            if (allCharactersDead) {
                allMobsDead = true;
            }

            if (!kickoutcdrd && (endCDRD || Util.canDoWithTime(lastTimeOpen, TIME_CON_DUONG_RAN_DOC - 60000))) {
                kickoutcdrd = true;
                timeKickOutCDRD = System.currentTimeMillis();
            }
            if (kickoutcdrd && Util.canDoWithTime(lastTimeUpdateMessage, 10000)) {
                lastTimeUpdateMessage = System.currentTimeMillis();
                for (Zone zone : zones) {
                    if (zone == null) {
                        continue;
                    }
                    List<Player> players = new ArrayList<>(zone.getPlayers());
                    for (Player pl : players) {
                        if (pl != null) {
                            Service.gI().sendThongBao(pl, "Trận chiến với người Xayda sẽ kết thúc sau " + TimeUtil.getTimeLeft(timeKickOutCDRD, 60) + " nữa");
                        }
                    }

                }
            }

        }
    }

    public synchronized void openConDuongRanDoc(Player plOpen, Clan clan, byte level) {
        if (clan == null || this.isOpened) {
            return;
        }
        try {
            this.level = level;
            this.lastTimeOpen = System.currentTimeMillis();
            this.clan = clan;
            this.clan.lastTimeOpenConDuongRanDoc = this.lastTimeOpen;
            this.clan.playerOpenConDuongRanDoc = plOpen;
            this.clan.ConDuongRanDoc = this;
            this.kickoutcdrd = false;
            this.endCDRD = false;
            this.allMobsDead = false;
            this.isOpened = true;
            this.init();
            sendTextConDuongRanDoc();
        } catch (Exception e) {
            e.printStackTrace();
            clan.lastTimeOpenConDuongRanDoc = 0;
            this.dispose();
        }
    }

    public void sendThanhTichCDRD(Player pl) {
        if (pl == null || pl.clan == null || pl.clan.ConDuongRanDoc != this) {
            return;
        }
        long timeDoneCDRD = System.currentTimeMillis() - pl.clan.lastTimeOpenConDuongRanDoc;
        int levelDoneCDRD = pl.clan.ConDuongRanDoc.level;

        if (levelDoneCDRD > pl.clan.levelDoneCDRD) {
            pl.clan.levelDoneCDRD = levelDoneCDRD;
            pl.clan.thoiGianHoanThanhCDRD = timeDoneCDRD;
        } else if (levelDoneCDRD == pl.clan.levelDoneCDRD) {
            if (timeDoneCDRD < pl.clan.thoiGianHoanThanhCDRD) {
                pl.clan.thoiGianHoanThanhCDRD = timeDoneCDRD;
            }
        }

        pl.clan.updatethanhTichCDRDForLeader();
    }

    private void init() {
        //Hồi sinh quái
        for (Zone zone : this.zones) {
            if (zone == null || zone.map == null) {
                continue;
            }
            List<Mob> mobs = zone.mobs;
            for (int i = 0; i < mobs.size(); i++) {
                Mob mob = mobs.get(i);
                if (i == 5) {
                    mob.lvMob = 1;
                    mob.point.dame = (int) Math.max(1L, Math.min((long) level * 100L * mob.tempId * 12L, Integer.MAX_VALUE));
                    mob.point.maxHp = (int) Math.max(1L, Math.min((long) level * 1000L * mob.tempId * 12L, Integer.MAX_VALUE));
                    mob.hoiSinh();
                    mob.hoiSinhMobPhoBan();
                } else {
                    mob.lvMob = 0;
                    mob.point.dame = (int) Math.max(1L, Math.min((long) level * 10L * mob.tempId, Integer.MAX_VALUE));
                    mob.point.maxHp = (int) Math.max(1L, Math.min((long) level * 100L * mob.tempId, Integer.MAX_VALUE));
                    mob.hoiSinh();
                    mob.hoiSinhMobPhoBan();
                }
            }

            if (zone.map.mapId == 144) {
                try {
                    long baseBossDamage = 200_000L * level;
                    long baseBossMaxHealth = 2_000_000L * level;
                    long saibamenDamage = Math.min(baseBossDamage, 200_000_000L);
                    long saibamenHealth = Math.min(baseBossMaxHealth, 2_000_000_000L);
                    for (int i = 6; i > 0; i--) {
                        bosses.add(new SAIBAMEN(
                                zone,
                                clan,
                                i,
                                (int) saibamenDamage,
                                (int) saibamenHealth
                        ));
                    }
                    long nadicDamage = Math.min(baseBossDamage * 5L, 200_000_000L);
                    long nadicHealth = Math.min(baseBossMaxHealth * 5L, 2_000_000_000L);
                    bosses.add(new NADIC(
                            zone,
                            clan,
                            (int) nadicDamage,
                            (int) nadicHealth
                    ));
                    long cadichDamage = Math.min(baseBossDamage * 10L, 200_000_000L);
                    long cadichHealth = Math.min(baseBossMaxHealth * 10L, 2_000_000_000L);
                    bosses.add(new CADICH(
                            zone,
                            clan,
                            (int) cadichDamage,
                            (int) cadichHealth
                    ));
                } catch (Exception exception) {
                }
            }
        }
        Thread thread = new Thread(this, "Con Đường Rắn Độc: " + (this.clan != null ? this.clan.name : this.id));
        thread.setDaemon(true);
        thread.start();
    }

    public void finish() {
        for (Zone zone : zones) {
            if (zone == null) {
                continue;
            }
            List<Player> playersSnapshot = new ArrayList<>(zone.getPlayers());
            for (int i = playersSnapshot.size() - 1; i >= 0; i--) {
                Player pl = playersSnapshot.get(i);
                sendThanhTichCDRD(pl);
                kickOutOfCDRD(pl);
            }

        }
    }

    private void kickOutOfCDRD(Player player) {
        if (player == null || player.zone == null || player.zone.map == null) {
            return;
        }
        if (MapService.gI().isMapConDuongRanDoc(player.zone.map.mapId)) {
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

    private void sendTextConDuongRanDoc() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().sendTextConDuongRanDoc(pl);
            }
        }
    }

    private void removeTextConDuongRanDoc() {
        Clan c = this.clan;
        if (c == null) {
            return;
        }
        for (Player pl : new ArrayList<>(c.membersInGame)) {
            if (pl != null) {
                ItemTimeService.gI().removeTextConDuongRanDoc(pl);
            }
        }
    }

    public long getNumBossAlive() {
        return bosses.stream().filter(boss -> boss != null && boss.bossStatus != BossStatus.REST).count();
    }

    public synchronized void dispose() {
        if (!this.isOpened && this.clan == null && this.bosses.isEmpty()) {
            return;
        }
        // remove bosses
        List<Boss> bossSnapshot = new ArrayList<>(this.bosses);
        this.bosses.clear();
        for (Boss boss : bossSnapshot) {
            if (boss != null && !boss.isDie()) {
                boss.leaveMap();
            }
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
        this.removeTextConDuongRanDoc();
        this.allMobsDead = false;
        this.endCDRD = false;
        this.isOpened = false;
        Clan c = this.clan;
        if (c != null && c.ConDuongRanDoc == this) {
            c.ConDuongRanDoc = null;
        }
        this.clan = null;
        this.kickoutcdrd = false;
    }
}
