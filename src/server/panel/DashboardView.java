package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 01: Bảng Điều Khiển (Dashboard, Runtime Command Deck, Bảo trì, Top, Bài viết & Nhật ký).
 */
public final class DashboardView extends PanelView {

    private final PanelTheme.KpiCard kpiOnline = new PanelTheme.KpiCard("Trực Tuyến", "LIVE", false);
    private final PanelTheme.KpiCard kpiRam = new PanelTheme.KpiCard("JVM Heap RAM", "MEM", true);
    private final PanelTheme.KpiCard kpiCpu = new PanelTheme.KpiCard("CPU & Luồng", "CPU", true);
    private final PanelTheme.KpiCard kpiAccounts = new PanelTheme.KpiCard("Tài Khoản / Nhân Vật", "SQL", false);
    private final PanelTheme.KpiCard kpiEconomy = new PanelTheme.KpiCard("Tổng Nạp / VNĐ", "VND", false);
    private final PanelTheme.KpiCard kpiData = new PanelTheme.KpiCard("Dữ Liệu Game", "DATA", false);

    private final JTextField tfHour = PanelTheme.textField("4", 3);
    private final JTextField tfMinute = PanelTheme.textField("30", 3);
    private final JTextField tfSecond = PanelTheme.textField("0", 3);
    private final JCheckBox chkMaintEnabled = PanelTheme.checkBox("Bật hẹn giờ bảo trì", false);
    private final JCheckBox chkAutoRestart = PanelTheme.checkBox("Tự động khởi động lại sau bảo trì", false);
    private final JTextField tfNotifyText = PanelTheme.textField("", 28);
    private final JTextField tfMaintSec = PanelTheme.textField("60", 5);

    private final DefaultTableModel mTopPower = PanelTheme.readOnlyModel("Hạng", "Nhân vật", "Hành tinh", "Sức mạnh", "Đệ tử", "Tổng SM");
    private final DefaultTableModel mTopDonate = PanelTheme.readOnlyModel("Hạng", "Nhân vật", "Hành tinh", "Tổng nạp", "VNĐ hiện có");
    private final DefaultTableModel mRecentAcc = PanelTheme.readOnlyModel("ID", "Tài khoản", "Nhân vật", "VNĐ", "Tổng nạp", "Trạng thái", "Ngày tạo");
    private final DefaultTableModel mTrades = PanelTheme.readOnlyModel("ID", "Người chơi 1", "Người chơi 2", "Vật phẩm 1", "Vật phẩm 2", "Thời gian");
    private final DefaultTableModel mLogs = PanelTheme.readOnlyModel("Thời gian", "Quản trị viên", "Phân hệ", "Nội dung thao tác");
    private final DefaultTableModel mPosts = PanelTheme.readOnlyModel("ID", "Tiêu đề", "Tác giả", "Ghim", "Thời gian");
    private final List<JsonObject> postRows = new ArrayList<>();
    private final JTable tblPosts;

    public DashboardView() {
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);

        // 1. KPI Grid (2 rows x 3 cols)
        JPanel kpiGrid = new JPanel(new GridLayout(2, 3, 10, 10));
        kpiGrid.setOpaque(false);
        kpiGrid.add(kpiOnline);
        kpiGrid.add(kpiRam);
        kpiGrid.add(kpiCpu);
        kpiGrid.add(kpiAccounts);
        kpiGrid.add(kpiEconomy);
        kpiGrid.add(kpiData);

        // 2. Runtime Command Deck + Maintenance Config (side by side)
        JPanel midRow = new JPanel(new GridLayout(1, 2, 12, 0));
        midRow.setOpaque(false);

        // Left: Command Deck
        JPanel cmdInner = new JPanel(new BorderLayout(0, 10));
        cmdInner.setOpaque(false);
        JPanel btnGrid = new JPanel(new GridLayout(2, 3, 8, 8));
        btnGrid.setOpaque(false);
        JButton bReloadShop = PanelTheme.ghostBtn("Reload NPC Shop");
        JButton bReloadGift = PanelTheme.ghostBtn("Reload Giftcode");
        JButton bReloadNpc = PanelTheme.ghostBtn("Reload NPC");
        JButton bGcRam = PanelTheme.successBtn("Dọn RAM (GC)");
        JButton bRefresh = PanelTheme.primaryBtn("Làm mới dữ liệu");
        JButton bShutdown = PanelTheme.dangerBtn("Tắt Server an toàn");

        bReloadShop.addActionListener(e -> runRuntimeCmd("reload_shop", null));
        bReloadGift.addActionListener(e -> runRuntimeCmd("reload_giftcode", null));
        bReloadNpc.addActionListener(e -> runRuntimeCmd("reload_npc", null));
        bGcRam.addActionListener(e -> runRuntimeCmd("gc_ram", null));
        bRefresh.addActionListener(e -> refreshData());
        bShutdown.addActionListener(e -> {
            if (PanelTheme.confirm(this, "Bạn có chắc muốn lưu dữ liệu và DỪNG SERVER ngay?")) {
                runRuntimeCmd("shutdown_server", null);
            }
        });
        btnGrid.add(bReloadShop);
        btnGrid.add(bReloadGift);
        btnGrid.add(bReloadNpc);
        btnGrid.add(bGcRam);
        btnGrid.add(bRefresh);
        btnGrid.add(bShutdown);

        JButton bSendNotify = PanelTheme.primaryBtn("Phát thông báo");
        bSendNotify.addActionListener(e -> {
            String txt = tfNotifyText.getText().trim();
            if (txt.isEmpty()) {
                toast("Vui lòng nhập nội dung thông báo toàn server.", false);
                return;
            }
            JsonObject p = new JsonObject();
            p.addProperty("text", txt);
            runRuntimeCmd("broadcast_notify", p);
            tfNotifyText.setText("");
        });
        JPanel notifyRow = new JPanel(new BorderLayout(6, 0));
        notifyRow.setOpaque(false);
        notifyRow.add(PanelTheme.label("Thông báo toàn SV:"), BorderLayout.WEST);
        notifyRow.add(tfNotifyText, BorderLayout.CENTER);
        notifyRow.add(bSendNotify, BorderLayout.EAST);

        cmdInner.add(btnGrid, BorderLayout.CENTER);
        cmdInner.add(notifyRow, BorderLayout.SOUTH);
        midRow.add(PanelTheme.card("Bàn Điều Khiển Runtime Trực Tiếp", null));
        ((JPanel) midRow.getComponent(0)).add(cmdInner, BorderLayout.CENTER);

        // Right: Maintenance Schedule & Instant Countdown
        JPanel maintInner = new JPanel(new BorderLayout(0, 10));
        maintInner.setOpaque(false);

        JPanel schedRow = PanelTheme.flowLeft(
                PanelTheme.label("Giờ:"), tfHour,
                PanelTheme.label("Phút:"), tfMinute,
                PanelTheme.label("Giây:"), tfSecond
        );
        JButton bSaveMaint = PanelTheme.primaryBtn("Lưu lịch bảo trì");
        bSaveMaint.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("hour", PanelTheme.parseIntSafe(tfHour.getText(), 4));
            p.addProperty("minute", PanelTheme.parseIntSafe(tfMinute.getText(), 30));
            p.addProperty("second", PanelTheme.parseIntSafe(tfSecond.getText(), 0));
            p.addProperty("auto_restart", chkAutoRestart.isSelected());
            p.addProperty("enabled", chkMaintEnabled.isSelected());
            apiPost("maintenance_save", p, res -> refreshData());
        });

        JButton bStartMaint = PanelTheme.warnBtn("Kích hoạt bảo trì ngay");
        bStartMaint.addActionListener(e -> {
            int sec = Math.max(10, PanelTheme.parseIntSafe(tfMaintSec.getText(), 60));
            if (PanelTheme.confirm(this, "Kích hoạt đếm ngược bảo trì sau " + sec + " giây?")) {
                JsonObject p = new JsonObject();
                p.addProperty("seconds", sec);
                runRuntimeCmd("start_maintenance", p);
            }
        });

        JPanel maintForm = new JPanel(new GridLayout(3, 1, 0, 4));
        maintForm.setOpaque(false);
        maintForm.add(schedRow);
        maintForm.add(PanelTheme.flowLeft(chkMaintEnabled, chkAutoRestart, bSaveMaint));
        maintForm.add(PanelTheme.flowLeft(PanelTheme.label("Đếm ngược (giây):"), tfMaintSec, bStartMaint));
        maintInner.add(maintForm, BorderLayout.CENTER);

        JPanel maintCard = PanelTheme.card("Lịch Bảo Trì Tự Động & Bảo Trì Khẩn", null);
        maintCard.add(maintInner, BorderLayout.CENTER);
        midRow.add(maintCard);

        JPanel topStack = new JPanel(new BorderLayout(0, 12));
        topStack.setOpaque(false);
        topStack.add(kpiGrid, BorderLayout.NORTH);
        topStack.add(midRow, BorderLayout.CENTER);

        // 3. Bottom Tabbed Tables (Top Power, Top Donate, Recent Accounts, Trades, Posts, Logs)
        JTabbedPane tabs = PanelTheme.darkTabs();

        JTable tblPower = PanelTheme.darkTable(mTopPower);
        PanelTheme.setColWidths(tblPower, 55, 190, 95, 130, 130, 140);
        tabs.addTab("Top Sức Mạnh", PanelTheme.scroll(tblPower));

        JTable tblDonate = PanelTheme.darkTable(mTopDonate);
        PanelTheme.setColWidths(tblDonate, 55, 200, 100, 140, 140);
        tabs.addTab("Top Nạp", PanelTheme.scroll(tblDonate));

        JTable tblAcc = PanelTheme.darkTable(mRecentAcc);
        PanelTheme.setColWidths(tblAcc, 55, 140, 150, 100, 100, 100, 150);
        tabs.addTab("Tài Khoản Mới", PanelTheme.scroll(tblAcc));

        JTable tblTrades = PanelTheme.darkTable(mTrades);
        PanelTheme.setColWidths(tblTrades, 55, 130, 130, 210, 210, 140);
        tabs.addTab("Giao Dịch Gần Đây", PanelTheme.scroll(tblTrades));

        // Posts sub-tab
        tblPosts = PanelTheme.darkTable(mPosts);
        PanelTheme.setColWidths(tblPosts, 55, 360, 130, 75, 150);
        JPanel postsPane = new JPanel(new BorderLayout(0, 8));
        postsPane.setBackground(PanelTheme.BG_SURFACE);
        postsPane.setBorder(new EmptyBorder(8, 8, 8, 8));
        JButton bNewPost = PanelTheme.smallBtn(PanelTheme.primaryBtn("+ Viết bài mới"));
        JButton bEditPost = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sửa bài"));
        JButton bDelPost = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa bài"));
        JButton bReloadPost = PanelTheme.smallBtn(PanelTheme.ghostBtn("Tải lại"));
        bNewPost.addActionListener(e -> openPostDialog(null));
        bEditPost.addActionListener(e -> {
            int r = tblPosts.getSelectedRow();
            if (r >= 0 && r < postRows.size()) openPostDialog(postRows.get(r));
        });
        bDelPost.addActionListener(e -> {
            int r = tblPosts.getSelectedRow();
            if (r >= 0 && r < postRows.size()) {
                int id = WebAdminCodec.getInt(postRows.get(r), "id", 0);
                if (PanelTheme.confirm(this, "Xóa bài viết #" + id + "?")) {
                    JsonObject p = new JsonObject();
                    p.addProperty("id", id);
                    apiPost("post_delete", p, res -> loadPosts());
                }
            }
        });
        bReloadPost.addActionListener(e -> loadPosts());
        postsPane.add(PanelTheme.flowLeft(bNewPost, bEditPost, bDelPost, bReloadPost), BorderLayout.NORTH);
        postsPane.add(PanelTheme.scroll(tblPosts), BorderLayout.CENTER);
        tabs.addTab("Bài Viết / Thông Báo Web", postsPane);

        JTable tblLogs = PanelTheme.darkTable(mLogs);
        PanelTheme.setColWidths(tblLogs, 145, 115, 95, 480);
        tabs.addTab("Nhật Ký Quản Trị", PanelTheme.scroll(tblLogs));

        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 4) loadPosts();
        });

        body.add(topStack, BorderLayout.NORTH);
        body.add(tabs, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
    }

    private void runRuntimeCmd(String cmd, JsonObject extra) {
        JsonObject p = extra != null ? extra : new JsonObject();
        p.addProperty("cmd", cmd);
        apiPost("server_runtime_action", p, res -> {
            notifyTelemetryChanged();
            refreshData();
        });
    }

    @Override
    public void refreshData() {
        apiGet("dashboard_overview", new JsonObject(), res -> {
            JsonObject srv = res.has("server") && res.get("server").isJsonObject() ? res.getAsJsonObject("server") : new JsonObject();
            JsonObject st = res.has("stats") && res.get("stats").isJsonObject() ? res.getAsJsonObject("stats") : new JsonObject();

            boolean online = WebAdminCodec.getBool(srv, "online", false);
            int plrs = WebAdminCodec.getInt(srv, "online_players", 0);
            int sess = WebAdminCodec.getInt(srv, "sessions", 0);
            String up = WebAdminCodec.getStr(srv, "uptime", "—");
            kpiOnline.setData(
                    (online ? "ONLINE · " : "STANDBY · ") + plrs + " PLR",
                    "Session: " + sess + " | Port: " + WebAdminCodec.getInt(srv, "port", 14445) + " | Up: " + up,
                    online ? PanelTheme.SUCCESS : PanelTheme.WARNING
            );

            long usedRam = WebAdminCodec.getLong(srv, "ram_used_mb", 0);
            long maxRam = Math.max(1L, WebAdminCodec.getLong(srv, "ram_max_mb", 1));
            int ramPct = (int) Math.min(100, Math.round(usedRam * 100.0 / maxRam));
            kpiRam.setData(usedRam + " / " + maxRam + " MB", "Sử dụng " + ramPct + "% JVM Heap (Thuần Swing)", PanelTheme.PRIMARY);
            kpiRam.setMeter(ramPct);

            double cpu = (srv.has("cpu_percent")
                    && srv.get("cpu_percent").isJsonPrimitive()
                    && srv.getAsJsonPrimitive("cpu_percent").isNumber())
                    ? srv.get("cpu_percent").getAsDouble()
                    : 0.0;
            if (!Double.isFinite(cpu)) cpu = 0.0;
            int threads = WebAdminCodec.getInt(srv, "threads", 0);
            kpiCpu.setData(String.format("%.1f%%", cpu), "Threads: " + threads + " | Java " + WebAdminCodec.getStr(res, "java_version", ""), PanelTheme.TEXT);
            kpiCpu.setMeter((int) Math.round(cpu));

            kpiAccounts.setData(
                    PanelTheme.fmtNum(WebAdminCodec.getLong(st, "accounts", 0)) + " / " + PanelTheme.fmtNum(WebAdminCodec.getLong(st, "players", 0)),
                    "Active: " + WebAdminCodec.getLong(st, "active_accounts", 0) + " | Ban: " + WebAdminCodec.getLong(st, "banned_accounts", 0) + " | Admin: " + WebAdminCodec.getLong(st, "admin_accounts", 0),
                    PanelTheme.TEXT
            );
            kpiEconomy.setData(
                    PanelTheme.fmtNum(WebAdminCodec.getLong(st, "total_tongnap", 0)),
                    "Số dư VNĐ lưu hành: " + PanelTheme.fmtNum(WebAdminCodec.getLong(st, "total_vnd", 0)) + " | Ký gửi: " + WebAdminCodec.getLong(st, "shop_ky_gui", 0),
                    PanelTheme.WARNING
            );
            kpiData.setData(
                    WebAdminCodec.getLong(st, "items", 0) + " Item · " + WebAdminCodec.getLong(st, "maps", 0) + " Map",
                    "Clan: " + WebAdminCodec.getLong(st, "clans", 0) + " | Giftcode: " + WebAdminCodec.getLong(st, "giftcodes", 0) + " | Radar: " + WebAdminCodec.getLong(st, "radars", 0),
                    PanelTheme.TEXT
            );

            // Maintenance config
            if (res.has("maintenance") && res.get("maintenance").isJsonObject()) {
                JsonObject m = res.getAsJsonObject("maintenance");
                tfHour.setText(String.valueOf(WebAdminCodec.getInt(m, "hour", 4)));
                tfMinute.setText(String.valueOf(WebAdminCodec.getInt(m, "minute", 30)));
                tfSecond.setText(String.valueOf(WebAdminCodec.getInt(m, "second", 0)));
                chkAutoRestart.setSelected(WebAdminCodec.getBool(m, "auto_restart", false));
                chkMaintEnabled.setSelected(WebAdminCodec.getBool(m, "enabled", false));
            }

            // Tables
            mTopPower.setRowCount(0);
            int rank = 1;
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("top_power"))) {
                mTopPower.addRow(new Object[]{
                        "#" + (rank++),
                        WebAdminCodec.getStr(r, "name", "") + " (#" + WebAdminCodec.getInt(r, "id", 0) + ")",
                        PanelTheme.planetName(WebAdminCodec.getInt(r, "gender", 0)),
                        PanelTheme.fmtPower(WebAdminCodec.getLong(r, "power", 0)),
                        PanelTheme.fmtPower(WebAdminCodec.getLong(r, "disciple_power", 0)),
                        PanelTheme.fmtPower(WebAdminCodec.getLong(r, "total", 0))
                });
            }

            mTopDonate.setRowCount(0);
            rank = 1;
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("top_donate"))) {
                mTopDonate.addRow(new Object[]{
                        "#" + (rank++),
                        WebAdminCodec.getStr(r, "name", "") + " (#" + WebAdminCodec.getInt(r, "id", 0) + ")",
                        PanelTheme.planetName(WebAdminCodec.getInt(r, "gender", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "total_donate", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "vnd", 0))
                });
            }

            mRecentAcc.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("recent_accounts"))) {
                boolean banned = WebAdminCodec.getInt(r, "ban", 0) != 0;
                boolean act = WebAdminCodec.getInt(r, "active", 0) != 0;
                mRecentAcc.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "username", ""),
                        WebAdminCodec.getStr(r, "player_name", "—"),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "vnd", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "tongnap", 0)),
                        banned ? "BỊ KHÓA" : (act ? "Hoạt động" : "Chưa KH"),
                        WebAdminCodec.getStr(r, "create_time", "")
                });
            }

            mTrades.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("recent_trades"))) {
                mTrades.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "player_1", ""),
                        WebAdminCodec.getStr(r, "player_2", ""),
                        WebAdminCodec.getStr(r, "item_player_1", ""),
                        WebAdminCodec.getStr(r, "item_player_2", ""),
                        WebAdminCodec.getStr(r, "time_tran", "")
                });
            }

            mLogs.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("logs"))) {
                mLogs.addRow(new Object[]{
                        WebAdminCodec.getStr(r, "time", ""),
                        WebAdminCodec.getStr(r, "admin", ""),
                        WebAdminCodec.getStr(r, "module", ""),
                        WebAdminCodec.getStr(r, "detail", "")
                });
            }
            notifyTelemetryChanged();
        });
    }

    private void loadPosts() {
        apiGet("posts_list", new JsonObject(), res -> {
            postRows.clear();
            mPosts.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("posts"))) {
                postRows.add(r);
                mPosts.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "tieude", ""),
                        WebAdminCodec.getStr(r, "username", ""),
                        WebAdminCodec.getInt(r, "ghimbai", 0) != 0 ? "GHIM" : "—",
                        WebAdminCodec.getStr(r, "created_at", "")
                });
            }
        });
    }

    private void openPostDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Tạo bài viết mới" : "Sửa bài viết #" + WebAdminCodec.getInt(existing, "id", 0), 560, 400);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfTitle = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "tieude", "") : "", 30);
        JTextField tfAuthor = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "username", "Admin") : "Admin", 20);
        JCheckBox chkPin = PanelTheme.checkBox("Ghim bài viết lên đầu", existing != null && WebAdminCodec.getInt(existing, "ghimbai", 0) != 0);
        JTextArea taBody = PanelTheme.textArea(existing != null ? WebAdminCodec.getStr(existing, "noidung", "") : "", 8, 40);

        JPanel form = PanelTheme.formGrid();
        PanelTheme.addFormRow(form, 0, "Tiêu đề:", tfTitle);
        PanelTheme.addFormRow(form, 1, "Tác giả:", tfAuthor);
        PanelTheme.addFormRow(form, 2, "Tùy chọn:", chkPin);

        root.add(form, BorderLayout.NORTH);
        JScrollPane sp = PanelTheme.scroll(taBody);
        sp.setPreferredSize(new Dimension(500, 180));
        root.add(sp, BorderLayout.CENTER);

        JButton btnSave = PanelTheme.primaryBtn("Lưu bài viết");
        JButton btnCancel = PanelTheme.ghostBtn("Hủy");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
            p.addProperty("tieude", tfTitle.getText().trim());
            p.addProperty("username", tfAuthor.getText().trim());
            p.addProperty("noidung", taBody.getText().trim());
            p.addProperty("ghimbai", chkPin.isSelected());
            apiPost("post_save", p, res -> {
                dlg.dispose();
                loadPosts();
            });
        });
        root.add(PanelTheme.flowRight(btnCancel, btnSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
