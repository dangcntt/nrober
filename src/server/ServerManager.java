package server;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import database.HistoryTransactionDAO;
import boss.Boss;
import boss.Boss_Manager.BossManager;
import map.service.MapService;
import boss.Boss_Manager.OtherBossManager;
import boss.Boss_Manager.TreasureUnderSeaManager;
import boss.Boss_Manager.SnakeWayManager;
import boss.Boss_Manager.RedRibbonHQManager;
import boss.Boss_Manager.GasDestroyManager;
import boss.Boss_Manager.YardartManager;
import boss.Boss_Manager.SkillSummonedManager;
import interfaces.ISession;
import network.Network;
import network.MyKeyHandler;
import network.MySession;
import services_dungeon.NgocRongNamecService;
import utils.Logger;
import utils.TimeUtil;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import matches.giai_dau.The23rdMartialArtCongressManager;
import matches.giai_dau.DeathOrAliveArenaManager;
import matches.giai_dau.WorldMartialArtsTournamentManager;
import network.Message;
import network.MessageSendCollect;
import player.Player;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import managers.SuperRankManager;
import interfaces.ISessionAcceptHandler;
import boss.Boss_Manager.BrolyManager;
import boss.Boss_Manager.ChristmasEventManager;
import boss.Boss_Manager.HalloweenEventManager;
import boss.Boss_Manager.HungVuongEventManager;
import boss.Boss_Manager.LunarNewYearEventManager;
import boss.Boss_Manager.TrungThuEventManager;
import event.EventManager;
import Bot.BotManager;
import boss.Boss_Manager.FinalBossManager;
import data.LocalManager;
import managers.PVPManager;
import managers.ShenronEventManager;
import minigame.ChonAiDay_Gem;
import minigame.ChonAiDay_Gold;
import minigame.ConSoMayManGem;
import minigame.ConSoMayManGold;
import services.ClanService;
import services.TaskService;
import shop.ShopTab;
import shop_ky_gui.ConsignShopManager;
import server.webadmin.WebAdminServer;

/**
 *
 * @author By beardev
 *
 */
public class ServerManager {

    public static String timeStart;
    public static final Map<Object, Object> CLIENTS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<Long, Integer> CMD120_CAP_BITS = new java.util.concurrent.ConcurrentHashMap<>();
    public static String NAME_SERVER = "Ngọc Rồng Onlime";
    public static volatile String LINK_WEB = "https://trathutuoitho.online";
    public static String DOMAIN = LINK_WEB;
    public static String NAME = "Ngọc Rồng Online";
    public static String IP = "36.50.135.149";
    public static int PORT = 14445;
    public static int EVENT_SEVER = 0;
    private static ServerManager instance;
    private static final AtomicBoolean closing = new AtomicBoolean(false);
    public static volatile boolean isRunning;
    private ScheduledExecutorService topUpdater;
    private ScheduledExecutorService worldSched;

    public void init() {
        Manager.gI();
        //TaskService.gI().loadTask();
        HistoryTransactionDAO.deleteHistory();
    }

    public static ServerManager gI() {
        if (instance == null) {
            instance = new ServerManager();
            instance.init();
        }
        return instance;
    }

    public static void main(String[] args) {
        try {
            timeStart = TimeUtil.getTimeNow("dd/MM/yyyy HH:mm:ss");
            //ShopTab.loadItem();
            new Thread(() -> {
                try {
                    ServerManager.gI().run();
                } catch (Exception e) {
                    Logger.logException(ServerManager.class, e);
                }
            }, "ServerMain").start();

            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                PanelQuanLy.launch();
            }

            activeCommandLine();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
    }

    public static void logException(Class<?> clazz, Exception e) {
        System.err.println("Lỗi tại " + clazz.getSimpleName() + ": " + e.getMessage());
        e.printStackTrace();
    }

    public void run() {
        try {
            isRunning = true;
            activeServerSocket();
            WebAdminServer.gI().startLocalBridge();

            // Gửi các nhiệm vụ cập nhật theo từng dịch vụ
            new Thread(NgocRongNamecService.gI(), "Update NRNM").start();
            new Thread(SuperRankManager.gI(), "Update Super Rank").start();
            new Thread(The23rdMartialArtCongressManager.gI(), "Update DHVT23").start();
            new Thread(DeathOrAliveArenaManager.gI(), "Update Võ Đài Sinh Tử").start();
            new Thread(WorldMartialArtsTournamentManager.gI(), "Update WMAT").start();
            AutoMaintenance.AutoMaintenance = true;
            AutoMaintenance.gI().setName("Update Bảo Trì Tự Động");
            PanelQuanLy.initMaintenanceFromConfigOnce();
            AutoMaintenance.gI().start();
            ActivityBroadcastScheduler.gI().start();
            new Thread(ShenronEventManager.gI(), "Update Shenron").start();

            BossManager.gI().loadBoss();
            Manager.MAPS.forEach(map.Map::initBoss);
            EventManager.gI().init();
            try {
                if (EventManager.FEATURE_FLAG_SCHEDULER) {
                    FeatureFlagScheduler.startScheduler();
                }
            } catch (Exception ex) {
                Logger.logException(ServerManager.class, ex);
            }
            try {
                if (EventManager.FEATURE_NEWBIE_7DAY || EventManager.FEATURE_MENTOR_SYSTEM) {
                    services.NewbieMentorService.gI().startSchedulers();
                }
            } catch (Exception ex) {
                Logger.logException(ServerManager.class, ex);
            }
            try {
                if (EventManager.FEATURE_TELEMETRY_BI) {
                    TelemetryBiService.gI().startSchedulers();
                }
            } catch (Exception ex) {
                Logger.logException(ServerManager.class, ex);
            }
            try {
                worldSched =
                        java.util.concurrent.Executors.newScheduledThreadPool(2, r -> {
                            Thread t = new Thread(r, "sprint-events-scheduler");
                            t.setDaemon(true);
                            return t;
                        });
                final java.util.concurrent.atomic.AtomicReference<String> lastTriviaKey =
                        new java.util.concurrent.atomic.AtomicReference<>("");
                final java.util.concurrent.atomic.AtomicReference<String> lastDailyMaintDate =
                        new java.util.concurrent.atomic.AtomicReference<>("");
                worldSched.scheduleAtFixedRate(() -> {
                    java.time.ZonedDateTime now = java.time.ZonedDateTime.now(utils.TimeUtil.VIETNAM_ZONE);
                    try {
                        services_dungeon.WorldBossCoopService wb = services_dungeon.WorldBossCoopService.gI();
                        if (wb.isEnabled() && wb.isScheduledWindowNow() && !wb.isActive()) {
                            wb.startEvent(Math.max(1, Client.gI().getPlayers().size()));
                        }
                    } catch (Exception ex) {
                        Logger.logException(ServerManager.class, ex);
                    }
                    try {
                        if (services_dungeon.ClanWarService.isEnabled()
                                && services_dungeon.ClanWarService.isWarWindowActive()) {
                            for (int t = 0; t < 3; t++) {
                                services_dungeon.ClanWarService.gI().startRoundIfNeeded(t);
                            }
                        }
                        // Round expiry (scheduled & manual endsAtMs) is handled by ClanWarService.onTick().
                    } catch (Exception ex) {
                        Logger.logException(ServerManager.class, ex);
                    }
                    try {
                        services.TriviaEventService tv = services.TriviaEventService.gI();
                        if (tv.isEnabled() && !tv.isSessionActive()) {
                            java.time.DayOfWeek dow = now.getDayOfWeek();
                            int h = now.getHour();
                            int m = now.getMinute();
                            String mode = null;
                            if ((dow == java.time.DayOfWeek.MONDAY
                                    || dow == java.time.DayOfWeek.WEDNESDAY
                                    || dow == java.time.DayOfWeek.FRIDAY) && h == 19 && m == 30) {
                                mode = "SOLO";
                            } else if (dow == java.time.DayOfWeek.SATURDAY && h == 20 && m == 0) {
                                mode = "CLAN";
                            }
                            if (mode != null) {
                                String key = now.toLocalDate() + "-" + h + "-" + m + "-" + mode;
                                if (!key.equals(lastTriviaKey.get())) {
                                    lastTriviaKey.set(key);
                                    tv.startQuizSession(mode);
                                }
                            }
                        }
                    } catch (Exception ex) {
                        Logger.logException(ServerManager.class, ex);
                    }
                    try {
                        if (now.getHour() == 0 && now.getMinute() >= 5) {
                            String todayKey = now.toLocalDate().toString();
                            if (!todayKey.equals(lastDailyMaintDate.get())) {
                                lastDailyMaintDate.set(todayKey);
                                if (services_dungeon.ClanWarService.isEnabled()) {
                                    services_dungeon.ClanWarService.gI().accrueDailyTerritoryTax();
                                }
                                database.RewardInboxDAO.expireOldEntries();
                            }
                        }
                    } catch (Exception ex) {
                        Logger.logException(ServerManager.class, ex);
                    }
                }, 30L, 60L, java.util.concurrent.TimeUnit.SECONDS);
                worldSched.scheduleAtFixedRate(() -> {
                    try {
                        services_dungeon.EndlessTowerService.gI().tickActiveTowers();
                    } catch (Exception ex) {
                        Logger.logException(ServerManager.class, ex);
                    }
                }, 10L, 5L, java.util.concurrent.TimeUnit.SECONDS);
            } catch (Exception ex) {
                Logger.logException(ServerManager.class, ex);
            }

            new Thread(BossManager.gI(), "Update boss").start();
            new Thread(YardartManager.gI(), "Update yardart boss").start();
            new Thread(FinalBossManager.gI(), "Update final boss").start();
            new Thread(SkillSummonedManager.gI(), "Update skill-summoned boss").start();
            new Thread(BrolyManager.gI(), "Update broly boss").start();
            new Thread(OtherBossManager.gI(), "Update other boss").start();
            new Thread(RedRibbonHQManager.gI(), "Update red ribbon hq boss").start();
            new Thread(TreasureUnderSeaManager.gI(), "Update treasure under sea boss").start();
            new Thread(SnakeWayManager.gI(), "Update snake way boss").start();
            new Thread(GasDestroyManager.gI(), "Update gas destroy boss").start();
            new Thread(LunarNewYearEventManager.gI(), "Update lunar new year boss").start();
            new Thread(TrungThuEventManager.gI(), "Update trung thu boss").start();
            new Thread(HalloweenEventManager.gI(), "Update halloween boss").start();
            new Thread(ChristmasEventManager.gI(), "Update christmas boss").start();
            new Thread(HungVuongEventManager.gI(), "Update hung vuong boss").start();

            new Thread(BotManager.gI(), "Thread Bot Game").start();
            new Thread(ChonAiDay_Gem.gI(), "Thread MiniGame").start();
            new Thread(ChonAiDay_Gold.gI(), "Thread MiniGame").start();
            new Thread(ConSoMayManGold.gI(), "ConSoMayManGoldThread").start();
            new Thread(ConSoMayManGem.gI(), "ConSoMayManGemThread").start();

            startTopUpdater();
        } catch (Exception e) {
            Logger.logException(this.getClass(), e);
        }
    }

    private void startTopUpdater() {
        topUpdater = Executors.newSingleThreadScheduledExecutor();
        topUpdater.scheduleAtFixedRate(() -> {
            if (shouldUpdateTop()) {
                updateTop();
                Manager.resetTopFlags();
            }
        }, 0, 3000, TimeUnit.MILLISECONDS);
    }

    private boolean shouldUpdateTop() {
        return Manager.isTopMaydamChanged
                || Manager.isTopSukienChanged
                || Manager.isTopSukien1Changed
                || Manager.isTopSukien2Changed
                || Manager.isTopWhisChanged;
    }

    private void stopTopUpdater() {
        if (topUpdater != null && !topUpdater.isShutdown()) {
            topUpdater.shutdown();
            try {
                if (!topUpdater.awaitTermination(3, TimeUnit.SECONDS)) {
                    topUpdater.shutdownNow();
                }
            } catch (InterruptedException ie) {
                topUpdater.shutdownNow();
                Thread.currentThread().interrupt();
            }
            System.out.println("Top updater stopped.");
        }
    }

    private void stopWorldScheduler() {
        if (worldSched != null && !worldSched.isShutdown()) {
            worldSched.shutdown();
            try {
                if (!worldSched.awaitTermination(3, TimeUnit.SECONDS)) {
                    worldSched.shutdownNow();
                }
            } catch (InterruptedException ie) {
                worldSched.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void updateTop() {
        try (Connection con = LocalManager.gI().getConnection()) {
            if (Manager.isTopMaydamChanged) {
                Manager.Topmaydam = Manager.realTop(Manager.queryTopmaydam, con);
            }
            if (Manager.isTopSukienChanged) {
                Manager.Topsukien = Manager.realTop(Manager.queryTopsukien, con);
            }
            if (Manager.isTopSukien1Changed) {
                Manager.Topsukien1 = Manager.realTop(Manager.queryTopsukien1, con);
            }
            if (Manager.isTopSukien2Changed) {
                Manager.Topsukien2 = Manager.realTop(Manager.queryTopsukien2, con);
            }
            if (Manager.isTopWhisChanged) {
                Manager.Topwhis = Manager.realTop(Manager.queryTopwhis, con);
            }

            Manager.resetTopFlags();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void activeServerSocket() {
        try {
            Network.gI().init().setAcceptHandler(new ISessionAcceptHandler() {
                @Override
                public void sessionInit(ISession is) {
                    if (!canConnectWithIp(is.getIP())) {
                        is.disconnect();
                        return;
                    }
                    is.setMessageHandler(Controller.gI())
                            .setSendCollect(new MessageSendCollect())
                            .setKeyHandler(new MyKeyHandler())
                            .startCollect();
                }

                @Override
                public void sessionDisconnect(ISession session) {
                    Client.gI().kickSession((MySession) session);
                    disconnect((MySession) session);
                }
            }).setTypeSessioClone(MySession.class)
                    .setDoSomeThingWhenClose(() -> {
                        Logger.error("SERVER CLOSE\n");
                        System.exit(0);
                    })
                    .start(PORT);
        } catch (Exception e) {
            Logger.error("Lỗi khi khởi động máy chủ: " + e.getMessage());
        }
    }

    private boolean canConnectWithIp(String ipAddress) {
        return !network.AntiDdosGuard.gI().isBanned(ipAddress);
    }

    public void disconnect(MySession session) {
        if (session != null) {
            clearCmd120CapBits(session);
            CommandRateLimiter.gI().clearSession(session.getID());
            if (session.getIP() != null) {
                CLIENTS.remove(session.getIP());
            }
        }
    }

    public void resetNhanQuaHangNgay() {
        String resetJson = "[1,1,\"1970-01-01T00:00:00\"]";

        try (Connection conn = LocalManager.getConnection();
             PreparedStatement statement = conn.prepareStatement("UPDATE player SET checkNhanQua = ? WHERE checkNhanQua != ?")) {
            statement.setString(1, resetJson);
            statement.setString(2, resetJson);

            int rowsUpdated = statement.executeUpdate();
            Logger.success("Đã reset nhận quà hằng ngày cho " + rowsUpdated + " người chơi với dữ liệu: " + resetJson);
        } catch (SQLException e) {
            System.err.println("Lỗi reset nhận quà hằng ngày: " + e.getMessage());
        }
    }

    public void close() {
        if (!closing.compareAndSet(false, true)) {
            return;
        }
        Maintenance.isRunning = true;
        isRunning = false;
        try {
            Network.gI().stopConnect();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        // Stop admin interfaces FIRST so no WebAdmin/panel request can mutate state mid-save.
        try {
            WebAdminServer.gI().stop();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            PanelQuanLy.closeHost();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        // Stop active schedulers & managers before persisting players/clans/shop state.
        try {
            PVPManager.gI().stop();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            ShenronEventManager.gI().stop();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            stopTopUpdater();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            stopWorldScheduler();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            services_dungeon.WorldBossCoopService.gI().shutdown();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        // Kick & save all online players BEFORE flushing clan / consign / mentor / telemetry state.
        try {
            Client.gI().close();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            ClanService.gI().close();
        } catch (Exception e) {
            Logger.error("Lỗi save clan!\n");
        }
        try {
            ConsignShopManager.gI().save();
        } catch (Exception e) {
            Logger.error("Lỗi save shop ký gửi!\n");
        }
        try {
            services.NewbieMentorService.gI().shutdown();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        try {
            TelemetryBiService.gI().flushAllNow();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        Logger.success("SUCCESSFULLY MAINTENANCE!\n");

        try {
            Manager.shutdown();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        // Close listening socket BEFORE spawning restart script to avoid port 14445 bind collision.
        try {
            Network.gI().close();
        } catch (Exception e) {
            Logger.logException(ServerManager.class, e);
        }
        if (PanelQuanLy.REQUEST_AUTO_RESTART || AutoMaintenance.isRunning) {
            try {
                new ProcessBuilder("cmd", "/c", "start", "NRO-Restart", "restart_server.bat").start();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        System.exit(0);
    }

    public static void sendDynamicConfig(MySession session) {
        if (session == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(1);
            msg.writer().writeUTF(LINK_WEB == null ? "https://trathutuoitho.online" : LINK_WEB);
            msg.writer().writeBoolean(session.isAdmin);
            msg.writer().writeBoolean(session.actived);
            session.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private static final class ActiveBossSnap {
        final String name;
        final String mapName;
        final short mapId;
        final byte zoneId;

        ActiveBossSnap(String name, String mapName, short mapId, byte zoneId) {
            this.name = name;
            this.mapName = mapName;
            this.mapId = mapId;
            this.zoneId = zoneId;
        }
    }

    public static void sendActiveBosses(MySession session) {
        if (session == null) {
            return;
        }
        List<ActiveBossSnap> alive = new ArrayList<>();
        BossManager[] managers = {
            BossManager.gI(),
            BrolyManager.gI(),
            OtherBossManager.gI(),
            FinalBossManager.gI()
        };
        for (BossManager mgr : managers) {
            if (alive.size() >= 100) {
                break;
            }
            if (mgr == null || mgr.getBosses() == null) {
                continue;
            }
            List<Boss> snapshot;
            try {
                snapshot = new ArrayList<>(mgr.getBosses());
            } catch (Exception e) {
                continue;
            }
            for (Boss b : snapshot) {
                if (b == null || b.isDie()) {
                    continue;
                }
                map.Zone z = b.zone;
                map.Map m = (z != null) ? z.map : null;
                if (z == null || m == null) {
                    continue;
                }
                int mapId = m.mapId;
                if (mapId == 140 || mapId == 111
                        || MapService.gI().isMapPhoBan(mapId)
                        || MapService.gI().isMapMaBu(mapId)
                        || MapService.gI().isMapBlackBallWar(mapId)) {
                    continue;
                }
                alive.add(new ActiveBossSnap(
                        b.name == null ? "Boss" : b.name,
                        m.mapName == null ? "" : m.mapName,
                        (short) mapId,
                        (byte) (session.isAdmin ? z.zoneId : -1)));
                if (alive.size() >= 100) {
                    break;
                }
            }
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(3);
            int count = alive.size();
            msg.writer().writeShort(count);
            for (int i = 0; i < count; i++) {
                ActiveBossSnap snap = alive.get(i);
                msg.writer().writeUTF(snap.name);
                msg.writer().writeUTF(snap.mapName);
                msg.writer().writeShort(snap.mapId);
                msg.writer().writeByte(snap.zoneId);
            }
            session.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void setCmd120CapBits(MySession session, int capBits) {
        if (session == null) {
            return;
        }
        CMD120_CAP_BITS.put(session.getID(), capBits & 0x1F);
    }

    public static int getCmd120CapBits(MySession session) {
        if (session == null) {
            return 0;
        }
        Integer bits = CMD120_CAP_BITS.get(session.getID());
        return bits == null ? 0 : bits;
    }

    public static void clearCmd120CapBits(MySession session) {
        if (session == null) {
            return;
        }
        CMD120_CAP_BITS.remove(session.getID());
    }

    public static void handleCmd120Sub4(MySession session, Player player, Message msg) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, player) || session == null || player == null) {
            return;
        }
        try {
            int bits = getCmd120CapBits(session);
            if (msg != null && msg.reader().available() >= 4) {
                bits |= (msg.reader().readInt() & 0x1F);
            }
            bits |= 0x01;
            setCmd120CapBits(session, bits);

            boolean active = EventManager.FEATURE_MAP_197_OXY
                    && player.zone != null && player.zone.map != null && player.zone.map.mapId == 197;
            long now = System.currentTimeMillis();
            int buffTtlSec = (player.oxyBuffUntil > now)
                    ? (int) Math.min(Integer.MAX_VALUE, (player.oxyBuffUntil - now) / 1000L)
                    : 0;
            byte flags = 0;
            if (player.location != null && player.location.y <= 384) {
                flags |= 0x01;
            }
            if (player.oxyLevel <= 25) {
                flags |= 0x02;
            }
            if (buffTtlSec > 0) {
                flags |= 0x04;
            }
            sendOxyHud(player, active, player.oxyLevel, buffTtlSec, flags);
        } catch (Exception ignored) {
        }
    }

    public static void handleCmd120Sub5(MySession session, Player player, Message msg) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, player) || session == null || player == null) {
            return;
        }
        try {
            int bits = getCmd120CapBits(session);
            if (msg != null && msg.reader().available() >= 4) {
                bits |= (msg.reader().readInt() & 0x1F);
            }
            bits |= 0x02;
            setCmd120CapBits(session, bits);
            // Gửi snapshot mặc định an toàn; BattlePass/Quest service đẩy dữ liệu thực qua sendBpQuestNotice().
            sendBpQuestNotice(player, (byte) 0, 0, 0, 0, 0, 0, 1000, false, "", "", -1);
        } catch (Exception ignored) {
        }
    }

    public static void handleCmd120Sub6(MySession session, Player player, Message msg) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, player) || session == null || player == null) {
            return;
        }
        try {
            int bits = getCmd120CapBits(session);
            if (msg != null && msg.reader().available() >= 4) {
                bits |= (msg.reader().readInt() & 0x1F);
            }
            bits |= 0x04;
            setCmd120CapBits(session, bits);
            // Gửi snapshot mặc định an toàn; EndlessTowerService đẩy trạng thái chạy thực qua sendEndlessTowerHud().
            sendEndlessTowerHud(player, false, 0, 0, -1, null, null, (byte) 0);
        } catch (Exception ignored) {
        }
    }

    /**
     * cmd 120 sub 4 (S->C): Đồng bộ Thanh Oxy Map 197.
     * Yêu cầu EventManager.FEATURE_CMD120_EXT == true và capBits bit0 (0x01).
     */
    public static void sendOxyHud(Player pl, boolean active, int oxyPct, int buffTtlSec, byte flags) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, pl) || pl == null || pl.session == null
                || (getCmd120CapBits(pl.session) & 0x01) == 0) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(4);
            msg.writer().writeByte(1); // schemaVer
            msg.writer().writeBoolean(active);
            msg.writer().writeByte(Math.max(0, Math.min(100, oxyPct)));
            msg.writer().writeInt(Math.max(0, buffTtlSec));
            msg.writer().writeByte(flags & 0xFF);
            pl.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * cmd 120 sub 5 (S->C): Battle Pass / Daily Quest Toast & Badge Counter.
     * Yêu cầu EventManager.FEATURE_CMD120_EXT == true và capBits bit1 (0x02).
     */
    public static void sendBpQuestNotice(Player pl, byte eventType, int claimableTotal, int bpUnclaimed,
            int dailyUnclaimed, int bpLevel, int bpXp, int bpXpNext, boolean vipActive,
            String toastTitle, String toastBody, int iconId) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, pl) || pl == null || pl.session == null
                || (getCmd120CapBits(pl.session) & 0x02) == 0) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(5);
            msg.writer().writeByte(1); // schemaVer
            msg.writer().writeByte(eventType & 0xFF);
            msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, claimableTotal)));
            msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, bpUnclaimed)));
            msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, dailyUnclaimed)));
            msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, bpLevel)));
            msg.writer().writeInt(Math.max(0, bpXp));
            msg.writer().writeInt(Math.max(0, bpXpNext));
            msg.writer().writeBoolean(vipActive);
            boolean isToast = (eventType == 1);
            msg.writer().writeUTF(isToast && toastTitle != null ? toastTitle : "");
            msg.writer().writeUTF(isToast && toastBody != null ? toastBody : "");
            msg.writer().writeShort(isToast ? Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, iconId)) : -1);
            pl.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * cmd 120 sub 6 (S->C): Endless Tower Floor / Modifier / Timer HUD.
     * Yêu cầu EventManager.FEATURE_CMD120_EXT == true và capBits bit2 (0x04).
     */
    public static void sendEndlessTowerHud(Player pl, boolean active, int floor, int timerRemainSec,
            int bossHpPct, int[] modIds, int[] modParams, byte flags) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_CMD120_EXT, pl) || pl == null || pl.session == null
                || (getCmd120CapBits(pl.session) & 0x04) == 0) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(6);
            msg.writer().writeByte(1); // schemaVer
            msg.writer().writeBoolean(active);
            msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, floor)));
            msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, timerRemainSec)));
            msg.writer().writeShort(Math.max(-1, Math.min(100, bossHpPct)));
            int modCount = 0;
            if (modIds != null && modParams != null) {
                modCount = Math.min(5, Math.min(modIds.length, modParams.length));
            }
            msg.writer().writeByte(modCount);
            for (int i = 0; i < modCount; i++) {
                msg.writer().writeByte(modIds[i] & 0xFF);
                msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, modParams[i])));
            }
            msg.writer().writeByte(flags & 0xFF);
            pl.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static synchronized boolean updateLinkWeb(String rawUrl) {
        if (rawUrl == null) {
            return false;
        }
        String url = rawUrl.trim();
        if (url.isEmpty() || url.length() > 200 || url.contains(" ") || url.contains("\n") || url.contains("\r") || url.contains("\t")) {
            return false;
        }
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            url = "https://" + url;
        }
        if (url.length() > 200) {
            return false;
        }
        LINK_WEB = url;
        DOMAIN = url;
        try {
            Path cfgPath = Paths.get("Config.properties");
            if (Files.exists(cfgPath)) {
                List<String> lines = Files.readAllLines(cfgPath, StandardCharsets.UTF_8);
                boolean replaced = false;
                for (int i = 0; i < lines.size(); i++) {
                    if (lines.get(i).trim().startsWith("server.linkweb=")) {
                        lines.set(i, "server.linkweb=" + url);
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) {
                    lines.add("server.linkweb=" + url);
                }
                Files.write(cfgPath, lines, StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            Logger.error("Lỗi lưu server.linkweb vào Config.properties: " + e.getMessage());
        }
        try {
            for (Player p : Client.gI().getPlayers()) {
                if (p != null && p.getSession() != null) {
                    sendDynamicConfig(p.getSession());
                }
            }
        } catch (Exception ignored) {
        }
        return true;
    }

    private static void activeCommandLine() {
        Scanner sc = new Scanner(System.in);
        while (true) {
            if (!sc.hasNextLine()) {
                break;
            }
            String line = sc.nextLine();
            switch (line) {
                case "bt":
                    Maintenance.gI().startSeconds(5);
                    break;
                case "bat":
                    AutoMaintenance.AutoMaintenance = true;
                    System.out.println("Đã bật chế độ bảo trì tự động.");
                    break;
                case "tat":
                    AutoMaintenance.AutoMaintenance = false;
                    System.out.println("Đã tắt chế độ bảo trì tự động.");
                    break;
                case "baotrinhanh":
                    Maintenance.gI().start(0);
                    break;
                case "panel":
                case "web":
                    System.out.println("Web Admin đã được hợp nhất vào cửa sổ Desktop Control Panel. Đang mở/hiển thị cửa sổ Panel...");
                    PanelQuanLy.focusOrLaunch();
                    break;
                case "run":
                try {
                    ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "run.bat");
                    pb.inheritIO();
                    pb.start();
                    System.out.println("Đã chạy run.bat");
                } catch (IOException e) {
                    System.out.println("Lỗi khi chạy run.bat: " + e.getMessage());
                }
                break;
                default:
                    System.out.println("Lệnh không hợp lệ.");
                    break;
            }
        }
    }

}
