package server;

import com.google.gson.JsonObject;
import server.panel.AccountsView;
import server.panel.BadgesEventsView;
import server.panel.BossesView;
import server.panel.BotsView;
import server.panel.ClansView;
import server.panel.DashboardView;
import server.panel.GiftcodesView;
import server.panel.ItemsView;
import server.panel.MapsView;
import server.panel.MarketView;
import server.panel.OperationsView;
import server.panel.PanelBackend;
import server.panel.PanelTheme;
import server.panel.PanelView;
import server.panel.PlayersView;
import server.panel.RadarsView;
import server.panel.ShopsView;
import server.webadmin.WebAdminApiHandler;
import server.webadmin.WebAdminCodec;
import server.webadmin.WebAdminServer;
import utils.Logger;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * Cửa sổ Server Control Panel hợp nhất duy nhất chạy thuần Java Swing (Graphite Carbon Dark UI).
 * - Mang đầy đủ toàn bộ 15 phân hệ của Control Plane vào 1 cửa sổ duy nhất khi chạy Server.
 * - KHÔNG dùng Web Panel, KHÔNG mở HTTP Server/port, KHÔNG nạp OpenJFX WebView / Edge WebView2.
 * - Siêu nhẹ (~15-30 MB RAM), 0% CPU lúc nhàn rỗi, mượt 100% trên VPS Windows Server 2012 yếu.
 *
 * @author By beardev
 */
public final class PanelQuanLy extends JFrame {

    public static volatile boolean REQUEST_AUTO_RESTART = false;
    public static volatile boolean MAINTENANCE_SCHEDULE_ENABLED = false;

    private static final Object LOCK = new Object();
    private static final AtomicBoolean SHUTDOWN_HOOK_ADDED = new AtomicBoolean(false);
    private static final AtomicBoolean MAINTENANCE_LOADED = new AtomicBoolean(false);
    private static final ScheduledExecutorService MAINTENANCE_SCHEDULER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "Panel-MaintenanceScheduler");
                t.setDaemon(true);
                return t;
            });

    private static ScheduledFuture<?> activeMaintenanceJob;
    private static PanelQuanLy activeFrame;
    private static Image cachedLogoImage;

    private static final class ModuleMeta {
        final String key;
        final String group;
        final String label;
        final String subtitle;
        final Supplier<PanelView> factory;

        ModuleMeta(String key, String group, String label, String subtitle, Supplier<PanelView> factory) {
            this.key = key;
            this.group = group;
            this.label = label;
            this.subtitle = subtitle;
            this.factory = factory;
        }
    }

    private final List<ModuleMeta> modules = new ArrayList<>();
    private final Map<String, ModuleMeta> moduleMap = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final Map<String, PanelView> loadedViews = new LinkedHashMap<>();

    private final CardLayout contentCards = new CardLayout();
    private final JPanel contentHost = new JPanel(contentCards);

    private final JLabel lblBreadcrumb = new JLabel("01 // TRUNG TÂM");
    private final JLabel lblPageTitle = new JLabel("Bảng Điều Khiển");
    private final JLabel lblPageSub = new JLabel("Tổng quan tiến trình, JVM Heap, cơ sở dữ liệu & lịch bảo trì");
    private final JLabel lblTelemetry = new JLabel("SYNC...");
    private final JLabel lblToast = new JLabel("Sẵn sàng · Thuần Java Swing (Chế độ tối ưu VPS yếu)");
    private final JPanel toastBar = new JPanel(new BorderLayout());

    private Timer telemetryTimer;
    private Timer toastResetTimer;
    private String currentKey = "dashboard";
    private volatile boolean shuttingDown = false;

    private final class NavButton extends JButton {
        private boolean active = false;

        NavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(PanelTheme.FONT_SMALL);
            setForeground(PanelTheme.TEXT_SEC);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(7, 14, 7, 10));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 33));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        void setActive(boolean a) {
            this.active = a;
            setFont(a ? PanelTheme.FONT_SMALL_BOLD : PanelTheme.FONT_SMALL);
            setForeground(a ? PanelTheme.TEXT : PanelTheme.TEXT_SEC);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            if (active) {
                g2.setColor(PanelTheme.PRIMARY_SOFT);
                g2.fillRoundRect(4, 1, getWidth() - 8, getHeight() - 2, 6, 6);
                g2.setColor(PanelTheme.PRIMARY);
                g2.fillRect(4, 5, 3, getHeight() - 10);
            } else if (getModel().isRollover()) {
                g2.setColor(PanelTheme.BG_HOVER);
                g2.fillRoundRect(4, 1, getWidth() - 8, getHeight() - 2, 6, 6);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public PanelQuanLy() {
        super(buildWindowTitle());
        initMaintenanceFromConfigOnce();
        PanelTheme.installGlobalUiDefaults();
        registerModules();
        buildUi();
        bindShortcuts();
        startTelemetryTimer();
        switchModule("dashboard");
    }

    private static String buildWindowTitle() {
        String serverName = WebAdminServer.gI().getServerName();
        return "Server Control Panel - "
                + (serverName != null && !serverName.isEmpty() ? serverName : "vutrunrobear")
                + " (Pure Swing · beardev)";
    }

    private void registerModules() {
        addMod("dashboard", "01 // TRUNG TÂM", "Bảng Điều Khiển", "Tổng quan tiến trình, tài nguyên JVM, cơ sở dữ liệu & lịch bảo trì", DashboardView::new);
        addMod("accounts", "01 // TRUNG TÂM", "Quản Lý Tài Khoản", "Tra cứu, thêm/sửa, phân quyền Admin, khóa/mở khóa & VNĐ / Thỏi vàng", AccountsView::new);
        addMod("players", "01 // TRUNG TÂM", "Danh Sách Người Chơi", "Hồ sơ nhân vật, chỉ số, hành trang/rương, đệ tử, nhiệm vụ, Buff & Thu hồi đồ", PlayersView::new);

        addMod("bosses", "02 // VẬN HÀNH LIVE", "Quản Lý Boss Live", "Theo dõi Boss theo thời gian thực; hồi sinh, hồi máu, dịch chuyển & triệu hồi", BossesView::new);
        addMod("bots", "02 // VẬN HÀNH LIVE", "Hệ Thống Bot Ảo", "Thả & điều khiển Bot Up Quái, Bot Thương Nhân Siêu Thị, Bot Săn Boss & Bot PK", BotsView::new);
        addMod("clans", "02 // VẬN HÀNH LIVE", "Quản Lý Bang Hội", "Quản lý Bang hội, Cờ Bang, Cấp độ, Capsule, thành viên, chức vụ & giải tán", ClansView::new);
        addMod("market", "02 // VẬN HÀNH LIVE", "Ký Gửi & Giao Dịch", "Kiểm soát Chợ Ký Gửi & tra cứu nhật ký giao dịch chống dupe đồ", MarketView::new);
        addMod("operations", "02 // VẬN HÀNH LIVE", "Tỉ Giá, Nạp & Siêu Hạng", "Hệ số EXP giờ vàng, thông báo đầu game, duyệt đơn Thẻ/Bank & Siêu Hạng", OperationsView::new);

        addMod("shops", "03 // DỮ LIỆU GỐC", "Cửa Hàng (NPC Shop)", "Quản lý NPC Shop, Tab cửa hàng, vật phẩm bày bán & chỉ số Option", ShopsView::new);
        addMod("giftcodes", "03 // DỮ LIỆU GỐC", "Quản Lý Giftcode", "Tạo mã quà tặng, lượt nhập, hạn sử dụng & danh sách vật phẩm thưởng", GiftcodesView::new);
        addMod("badges", "03 // DỮ LIỆU GỐC", "Danh Hiệu (Badges)", "Cấu hình danh hiệu, ID hiệu ứng, vật phẩm kích hoạt & chỉ số Option", BadgesEventsView.BadgesView::new);
        addMod("events", "03 // DỮ LIỆU GỐC", "Sự Kiện (Events)", "Bật / tắt trực tiếp 7 sự kiện đồng bộ EventManager & event_config.properties", BadgesEventsView.EventsView::new);
        addMod("maps", "03 // DỮ LIỆU GỐC", "Dữ Liệu Bản Đồ", "Quản lý Map Template, Quái/NPC/Waypoint & Mô phỏng bản đồ In-Game", MapsView::new);
        addMod("items", "03 // DỮ LIỆU GỐC", "Dữ Liệu Vật Phẩm", "Item Template, tạo hàng loạt, Part ngoại trang, Head Avatar & Head 2 Frames", ItemsView::new);
        addMod("radars", "03 // DỮ LIỆU GỐC", "Quản Lý Radar", "Quản lý thẻ sưu tầm Radar, cấp bậc, ngoại trang & chỉ số kích hoạt", RadarsView::new);
    }

    private void addMod(String key, String group, String label, String sub, Supplier<PanelView> factory) {
        ModuleMeta m = new ModuleMeta(key, group, label, sub, factory);
        modules.add(m);
        moduleMap.put(key, m);
    }

    private void buildUi() {
        List<Image> appIcons = createAppIconImages();
        if (!appIcons.isEmpty()) {
            setIconImages(appIcons);
            setIconImage(appIcons.get(0));
        }

        getContentPane().setBackground(PanelTheme.BG_APP);
        setLayout(new BorderLayout());

        // 1. Left Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(PanelTheme.BG_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(232, 800));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, PanelTheme.BORDER_SOFT));

        // Brand Header
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setBackground(PanelTheme.BG_SIDEBAR);
        brand.setBorder(new CompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, PanelTheme.BORDER_SOFT), new EmptyBorder(12, 12, 12, 12)));

        JLabel logoLbl = new JLabel();
        Image logo = getLogoImage();
        if (logo != null) {
            logoLbl.setIcon(new ImageIcon(scaleImage(logo, 32)));
        } else {
            logoLbl.setText("NRO");
            logoLbl.setForeground(PanelTheme.PRIMARY);
            logoLbl.setFont(PanelTheme.FONT_MONO_BOLD);
        }
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel bTitle = new JLabel(WebAdminServer.gI().getServerName());
        bTitle.setFont(PanelTheme.FONT_UI_BOLD);
        bTitle.setForeground(PanelTheme.TEXT);
        JLabel bSub = new JLabel("ENGINE // CONTROL PLANE");
        bSub.setFont(PanelTheme.FONT_SECTION);
        bSub.setForeground(PanelTheme.TEXT_MUTED);
        brandText.add(bTitle);
        brandText.add(bSub);
        brand.add(logoLbl, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand, BorderLayout.NORTH);

        // Navigation Items
        JPanel navList = new JPanel();
        navList.setBackground(PanelTheme.BG_SIDEBAR);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(8, 4, 8, 4));
        String lastGroup = "";
        for (ModuleMeta m : modules) {
            if (!m.group.equals(lastGroup)) {
                lastGroup = m.group;
                if (navList.getComponentCount() > 0) {
                    navList.add(Box.createVerticalStrut(6));
                }
                JLabel sec = new JLabel(m.group);
                sec.setFont(PanelTheme.FONT_SECTION);
                sec.setForeground(PanelTheme.TEXT_MUTED);
                sec.setBorder(new EmptyBorder(6, 12, 4, 8));
                sec.setAlignmentX(Component.LEFT_ALIGNMENT);
                navList.add(sec);
            }
            NavButton nb = new NavButton(m.label);
            nb.addActionListener(e -> switchModule(m.key));
            navButtons.put(m.key, nb);
            navList.add(nb);
        }
        navList.add(Box.createVerticalGlue());
        sidebar.add(PanelTheme.borderlessScroll(navList), BorderLayout.CENTER);

        // Sidebar Footer Spec
        JPanel sbFooter = new JPanel(new BorderLayout(0, 5));
        sbFooter.setBackground(PanelTheme.BG_SIDEBAR);
        sbFooter.setBorder(new CompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, PanelTheme.BORDER_SOFT), new EmptyBorder(10, 10, 10, 10)));

        JPanel specBox = new JPanel();
        specBox.setBackground(PanelTheme.BG_SURFACE);
        specBox.setBorder(new CompoundBorder(new LineBorder(PanelTheme.BORDER_SOFT, 1), new EmptyBorder(7, 9, 7, 9)));
        specBox.setLayout(new BoxLayout(specBox, BoxLayout.Y_AXIS));
        specBox.add(specRow("MYSQL", WebAdminServer.gI().getDbName()));
        specBox.add(Box.createVerticalStrut(3));
        specBox.add(specRow("TCP ENGINE", ":" + WebAdminServer.gI().getGamePort()));
        JLabel credit = new JLabel("PURE SWING · LOW RAM MODE", SwingConstants.CENTER);
        credit.setFont(new Font("Consolas", Font.PLAIN, 9));
        credit.setForeground(PanelTheme.TEXT_MUTED);
        sbFooter.add(specBox, BorderLayout.CENTER);
        sbFooter.add(credit, BorderLayout.SOUTH);
        sidebar.add(sbFooter, BorderLayout.SOUTH);

        // 2. Main Area (Topbar + Content + Status Toast Bar)
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(PanelTheme.BG_APP);

        // Topbar
        JPanel topbar = new JPanel(new BorderLayout(12, 0));
        topbar.setBackground(PanelTheme.BG_SURFACE);
        topbar.setBorder(new CompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, PanelTheme.BORDER_SOFT), new EmptyBorder(8, 16, 8, 16)));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        lblBreadcrumb.setFont(PanelTheme.FONT_SECTION);
        lblBreadcrumb.setForeground(PanelTheme.PRIMARY);
        lblPageTitle.setFont(PanelTheme.FONT_TITLE);
        lblPageTitle.setForeground(PanelTheme.TEXT);
        lblPageSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblPageSub.setForeground(PanelTheme.TEXT_MUTED);
        titleBox.add(lblBreadcrumb);
        titleBox.add(lblPageTitle);
        titleBox.add(lblPageSub);

        lblTelemetry.setFont(PanelTheme.FONT_MONO_BOLD);
        lblTelemetry.setForeground(PanelTheme.TEXT_SEC);
        lblTelemetry.setOpaque(true);
        lblTelemetry.setBackground(PanelTheme.BG_SURFACE_2);
        lblTelemetry.setBorder(new CompoundBorder(new LineBorder(PanelTheme.BORDER, 1), new EmptyBorder(5, 10, 5, 10)));

        JButton bQuickJump = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chuyển nhanh (Ctrl+K)"));
        JButton bRefresh = PanelTheme.smallBtn(PanelTheme.ghostBtn("Làm mới (F5)"));
        JButton bShutdown = PanelTheme.smallBtn(PanelTheme.dangerBtn("Tắt Server"));
        bQuickJump.addActionListener(e -> openQuickJumpDialog());
        bRefresh.addActionListener(e -> refreshCurrent());
        bShutdown.addActionListener(e -> promptAndShutdownServer());

        topbar.add(titleBox, BorderLayout.WEST);
        topbar.add(PanelTheme.flowRight(bQuickJump, lblTelemetry, bRefresh, bShutdown), BorderLayout.EAST);

        // Content Host
        contentHost.setBackground(PanelTheme.BG_APP);

        // Bottom Status / Toast Bar
        toastBar.setBackground(PanelTheme.BG_SURFACE);
        toastBar.setBorder(new CompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, PanelTheme.BORDER_SOFT), new EmptyBorder(5, 14, 5, 14)));
        lblToast.setFont(PanelTheme.FONT_SMALL);
        lblToast.setForeground(PanelTheme.TEXT_MUTED);
        toastBar.add(lblToast, BorderLayout.WEST);

        mainArea.add(topbar, BorderLayout.NORTH);
        mainArea.add(contentHost, BorderLayout.CENTER);
        mainArea.add(toastBar, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);
        add(mainArea, BorderLayout.CENTER);

        setSize(1340, 820);
        setMinimumSize(new Dimension(1024, 640));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                promptAndShutdownServer();
            }
        });
    }

    private JPanel specRow(String k, String v) {
        JPanel r = new JPanel(new BorderLayout());
        r.setOpaque(false);
        JLabel lk = new JLabel(k);
        lk.setFont(new Font("Consolas", Font.PLAIN, 10));
        lk.setForeground(PanelTheme.TEXT_MUTED);
        JLabel lv = new JLabel(v != null ? v : "—");
        lv.setFont(new Font("Consolas", Font.BOLD, 10));
        lv.setForeground(PanelTheme.TEXT);
        r.add(lk, BorderLayout.WEST);
        r.add(lv, BorderLayout.EAST);
        return r;
    }

    private void bindShortcuts() {
        JComponent rp = getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "panelRefresh");
        rp.getActionMap().put("panelRefresh", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                refreshCurrent();
            }
        });
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_K, KeyEvent.CTRL_DOWN_MASK), "panelQuickJump");
        rp.getActionMap().put("panelQuickJump", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                openQuickJumpDialog();
            }
        });
    }

    private void switchModule(String key) {
        ModuleMeta meta = moduleMap.get(key);
        if (meta == null) return;
        currentKey = key;

        for (Map.Entry<String, NavButton> en : navButtons.entrySet()) {
            en.getValue().setActive(en.getKey().equals(key));
        }

        lblBreadcrumb.setText(meta.group);
        lblPageTitle.setText(meta.label);
        lblPageSub.setText(meta.subtitle);

        PanelView view = loadedViews.get(key);
        if (view == null) {
            view = meta.factory.get();
            view.attachHost(this::showToast, this::updateTopTelemetryAsync);
            loadedViews.put(key, view);
            contentHost.add(view, key);
        }
        contentCards.show(contentHost, key);
        view.onActivate();
    }

    private void refreshCurrent() {
        PanelView view = loadedViews.get(currentKey);
        if (view != null) {
            view.refreshData();
        }
        updateTopTelemetryAsync();
    }

    private void showToast(String message, boolean ok) {
        SwingUtilities.invokeLater(() -> {
            lblToast.setText((ok ? "[OK] " : "[LỖI] ") + message);
            lblToast.setForeground(ok ? PanelTheme.SUCCESS : PanelTheme.DANGER);
            toastBar.setBackground(ok ? PanelTheme.SUCCESS_SOFT : PanelTheme.DANGER_SOFT);
            if (toastResetTimer != null) toastResetTimer.stop();
            toastResetTimer = new Timer(4500, e -> {
                toastBar.setBackground(PanelTheme.BG_SURFACE);
                lblToast.setForeground(PanelTheme.TEXT_MUTED);
            });
            toastResetTimer.setRepeats(false);
            toastResetTimer.start();
        });
    }

    private void startTelemetryTimer() {
        updateTopTelemetryAsync();
        telemetryTimer = new Timer(15000, e -> {
            if (isVisible() && (getExtendedState() & Frame.ICONIFIED) == 0) {
                updateTopTelemetryAsync();
            }
        });
        telemetryTimer.setRepeats(true);
        telemetryTimer.start();
    }

    private void updateTopTelemetryAsync() {
        PanelBackend.runAsync(() -> {
            try {
                JsonObject srv = WebAdminApiHandler.collectServerAndJvmStatus();
                boolean online = WebAdminCodec.getBool(srv, "online", false);
                int port = WebAdminCodec.getInt(srv, "port", WebAdminServer.gI().getGamePort());
                int plrs = WebAdminCodec.getInt(srv, "online_players", 0);
                long used = WebAdminCodec.getLong(srv, "ram_used_mb", 0);
                long max = WebAdminCodec.getLong(srv, "ram_max_mb", 0);
                String text = (online ? "ONLINE" : "STANDBY") + "  ·  :" + port + "  ·  " + plrs + " PLR  ·  " + used + "/" + max + " MB";
                SwingUtilities.invokeLater(() -> {
                    lblTelemetry.setText(text);
                    lblTelemetry.setForeground(online ? PanelTheme.SUCCESS : PanelTheme.WARNING);
                    lblTelemetry.setBorder(new CompoundBorder(
                            new LineBorder(online ? new Color(0x16654E) : new Color(0x7C5414), 1),
                            new EmptyBorder(5, 10, 5, 10)
                    ));
                });
            } catch (Throwable ignored) {
            }
        });
    }

    private void openQuickJumpDialog() {
        JDialog dlg = PanelTheme.createDialog(this, "Chuyển Nhanh Phân Hệ (Ctrl+K)", 460, 380);
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        JTextField tfQ = PanelTheme.textField("", 24);
        javax.swing.DefaultListModel<String> lm = new javax.swing.DefaultListModel<>();
        List<ModuleMeta> filtered = new ArrayList<>();
        JList<String> list = new JList<>(lm);
        list.setBackground(PanelTheme.BG_SURFACE);
        list.setForeground(PanelTheme.TEXT);
        list.setSelectionBackground(PanelTheme.BG_SELECT);
        list.setSelectionForeground(PanelTheme.TEXT);
        list.setFont(PanelTheme.FONT_UI);

        Runnable filter = () -> {
            String kw = tfQ.getText().trim().toLowerCase();
            filtered.clear();
            lm.clear();
            for (ModuleMeta m : modules) {
                if (kw.isEmpty() || m.label.toLowerCase().contains(kw) || m.subtitle.toLowerCase().contains(kw) || m.key.contains(kw)) {
                    filtered.add(m);
                    lm.addElement("[" + m.group + "]  " + m.label);
                }
            }
            if (!filtered.isEmpty()) list.setSelectedIndex(0);
        };
        filter.run();

        Runnable go = () -> {
            int idx = list.getSelectedIndex();
            if (idx >= 0 && idx < filtered.size()) {
                String target = filtered.get(idx).key;
                dlg.dispose();
                switchModule(target);
            }
        };

        tfQ.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter.run(); }
        });
        tfQ.addActionListener(e -> go.run());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) go.run();
            }
        });

        root.add(tfQ, BorderLayout.NORTH);
        root.add(PanelTheme.scroll(list), BorderLayout.CENTER);
        JButton bGo = PanelTheme.primaryBtn("Mở phân hệ");
        bGo.addActionListener(e -> go.run());
        root.add(PanelTheme.flowRight(bGo), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void promptAndShutdownServer() {
        if (shuttingDown) return;
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc muốn lưu dữ liệu, dừng Server và thoát chương trình?",
                "Xác nhận tắt Server",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm == JOptionPane.YES_OPTION) {
            shuttingDown = true;
            new Thread(() -> {
                ServerManager.gI().close();
                System.out.println(">> Server shutting down... Bye!");
            }, "ControlPanel-ShutdownTrigger").start();
        }
    }

    @Override
    public void dispose() {
        if (telemetryTimer != null) telemetryTimer.stop();
        if (toastResetTimer != null) toastResetTimer.stop();
        super.dispose();
    }

    // =========================================================================
    // STATIC LIFECYCLE API (GỌI TỪ ServerManager / WebAdminCodec)
    // =========================================================================
    public static void launch() {
        initMaintenanceFromConfigOnce();
        if (!isPanelEnabled()) {
            Logger.log(Logger.YELLOW, "[ControlPanel] Đang tắt theo cấu hình panel.enable=false.\n");
            return;
        }
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        registerShutdownHookOnce();
        focusOrLaunch();
    }

    public static void focusOrLaunch() {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        synchronized (LOCK) {
            if (activeFrame != null && activeFrame.isDisplayable()) {
                PanelQuanLy frame = activeFrame;
                SwingUtilities.invokeLater(() -> {
                    if ((frame.getExtendedState() & Frame.ICONIFIED) != 0) {
                        frame.setExtendedState(Frame.NORMAL);
                    }
                    frame.setVisible(true);
                    frame.toFront();
                    frame.requestFocus();
                });
                return;
            }
            SwingUtilities.invokeLater(() -> {
                synchronized (LOCK) {
                    if (activeFrame != null && activeFrame.isDisplayable()) {
                        activeFrame.setVisible(true);
                        activeFrame.toFront();
                        return;
                    }
                    PanelQuanLy frame = new PanelQuanLy();
                    activeFrame = frame;
                    frame.setVisible(true);
                    Logger.success("[ControlPanel] Đã mở cửa sổ Server Control Panel (Thuần Java Swing - Tối ưu VPS).\n");
                }
            });
        }
    }

    public static void closeHost() {
        PanelQuanLy frame;
        synchronized (LOCK) {
            frame = activeFrame;
            activeFrame = null;
        }
        if (frame != null) {
            frame.shuttingDown = true;
            SwingUtilities.invokeLater(() -> {
                try {
                    frame.setVisible(false);
                    frame.dispose();
                } catch (Exception ignored) {
                }
            });
        }
        PanelBackend.clearIconMemory();
    }

    private static boolean isPanelEnabled() {
        File cfgFile = new File("Config.properties");
        if (!cfgFile.isFile()) return true;
        Properties p = new Properties();
        try (FileInputStream fis = new FileInputStream(cfgFile)) {
            p.load(fis);
            String val = p.getProperty("panel.enable");
            if (val != null && !val.trim().isEmpty()) {
                return Boolean.parseBoolean(val.trim());
            }
        } catch (Exception ignored) {
        }
        return true;
    }

    private static void registerShutdownHookOnce() {
        if (!SHUTDOWN_HOOK_ADDED.compareAndSet(false, true)) return;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                closeHost();
                WebAdminServer.gI().stop();
            } catch (Exception ignored) {
            }
        }, "ControlPanel-ShutdownHook"));
    }

    // =========================================================================
    // ICON & MAINTENANCE SCHEDULER
    // =========================================================================
    private static Image getLogoImage() {
        if (cachedLogoImage != null) return cachedLogoImage;
        cachedLogoImage = PanelBackend.loadBearLogoImage();
        return cachedLogoImage;
    }

    private static List<Image> createAppIconImages() {
        List<Image> list = new ArrayList<>();
        Image src = getLogoImage();
        if (src == null) return list;
        for (int sz : new int[]{64, 48, 32, 24, 16}) {
            list.add(scaleImage(src, sz));
        }
        return list;
    }

    private static BufferedImage scaleImage(Image src, int size) {
        BufferedImage dst = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(src, 0, 0, size, size, null);
        g2.dispose();
        return dst;
    }

    public static void initMaintenanceFromConfigOnce() {
        if (!MAINTENANCE_LOADED.compareAndSet(false, true)) return;
        File cfg = new File("maintenanceConfig.txt");
        if (!cfg.isFile()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(cfg))) {
            String l0 = br.readLine();
            String l1 = br.readLine();
            String l2 = br.readLine();
            String l3 = br.readLine();
            String l4 = br.readLine();
            if (l0 == null || l1 == null || l2 == null) return;
            int h = Math.max(0, Math.min(23, Integer.parseInt(l0.trim())));
            int m = Math.max(0, Math.min(59, Integer.parseInt(l1.trim())));
            int s = Math.max(0, Math.min(59, Integer.parseInt(l2.trim())));
            boolean auto = l3 != null && ("true".equalsIgnoreCase(l3.trim()) || "1".equals(l3.trim()));
            boolean enabled = l4 != null && ("true".equalsIgnoreCase(l4.trim()) || "1".equals(l4.trim()));
            rescheduleMaintenance(h, m, s, auto, enabled);
        } catch (Exception ignored) {
        }
    }

    public static synchronized void rescheduleMaintenance(int h, int m, int s, boolean autoRestart) {
        rescheduleMaintenance(h, m, s, autoRestart, false);
    }

    public static synchronized void rescheduleMaintenance(int h, int m, int s, boolean autoRestart, boolean enabled) {
        REQUEST_AUTO_RESTART = autoRestart;
        MAINTENANCE_SCHEDULE_ENABLED = enabled;
        if (activeMaintenanceJob != null) {
            activeMaintenanceJob.cancel(false);
            activeMaintenanceJob = null;
        }
        if (!enabled) {
            Logger.log(Logger.YELLOW, "[Maintenance] Lịch bảo trì tự động đang TẮT.\n");
            return;
        }
        long delaySec = computeDelaySeconds(h, m, s);
        activeMaintenanceJob = MAINTENANCE_SCHEDULER.schedule(() -> {
            try {
                Logger.log(Logger.YELLOW, String.format("[Maintenance] Đến giờ hẹn %02d:%02d:%02d — bắt đầu đếm ngược bảo trì!\n", h, m, s));
                Maintenance.gI().startSeconds(60);
            } catch (Exception e) {
                Logger.error("[Maintenance] Lỗi kích hoạt lịch bảo trì: " + e.getMessage() + "\n");
            }
        }, delaySec, TimeUnit.SECONDS);
    }

    private static long computeDelaySeconds(int h, int m, int s) {
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        long nowSec = now.toSecondOfDay();
        long targetSec = h * 3600L + m * 60L + s;
        long diff = targetSec - nowSec;
        if (diff <= 5) diff += 86400L;
        return diff;
    }
}
