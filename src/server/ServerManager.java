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
    public static String NAME_SERVER = "Ngọc Rồng Onlime";
    public static volatile String LINK_WEB = "https://trathutuoitho.online";
    public static String DOMAIN = LINK_WEB;
    public static String NAME = "Ngọc Rồng Online";
    public static String IP = "36.50.135.149";
    public static int PORT = 14445;
    public static int EVENT_SEVER = 0;
    private static ServerManager instance;
    public static boolean isRunning;
    private ScheduledExecutorService topUpdater;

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
            new Thread(AutoMaintenance.gI(), "Update Bảo Trì Tự Động").start();
            AutoMaintenance.AutoMaintenance = true;
            AutoMaintenance.gI().start();
            new Thread(ShenronEventManager.gI(), "Update Shenron").start();

            BossManager.gI().loadBoss();
            Manager.MAPS.forEach(map.Map::initBoss);
            EventManager.gI().init();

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
            System.out.println("Top updater stopped.");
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
        if (session != null && session.getIP() != null) {
            CLIENTS.remove(session.getIP());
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
        isRunning = false;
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
        Client.gI().close();
        PanelQuanLy.closeHost();
        WebAdminServer.gI().stop();
        Logger.success("SUCCESSFULLY MAINTENANCE!\n");

        try {
            Runtime.getRuntime().exec("cmd /c start restart_server.bat");
        } catch (IOException e) {
            e.printStackTrace();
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
            session.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public static void sendActiveBosses(MySession session) {
        if (session == null) {
            return;
        }
        List<Boss> alive = new ArrayList<>();
        BossManager[] managers = {
            BossManager.gI(),
            BrolyManager.gI(),
            OtherBossManager.gI(),
            FinalBossManager.gI()
        };
        for (BossManager mgr : managers) {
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
                if (b == null || b.isDie() || b.zone == null || b.zone.map == null) {
                    continue;
                }
                int mapId = b.zone.map.mapId;
                if (mapId == 140 || mapId == 111
                        || MapService.gI().isMapPhoBan(mapId)
                        || MapService.gI().isMapMaBu(mapId)
                        || MapService.gI().isMapBlackBallWar(mapId)) {
                    continue;
                }
                alive.add(b);
            }
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(3);
            int count = Math.min(alive.size(), 100);
            msg.writer().writeShort(count);
            for (int i = 0; i < count; i++) {
                Boss b = alive.get(i);
                msg.writer().writeUTF(b.name == null ? "Boss" : b.name);
                msg.writer().writeUTF(b.zone.map.mapName == null ? "" : b.zone.map.mapName);
                msg.writer().writeShort((short) b.zone.map.mapId);
                msg.writer().writeByte((byte) (session.isAdmin ? b.zone.zoneId : -1));
            }
            session.sendMessage(msg);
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
