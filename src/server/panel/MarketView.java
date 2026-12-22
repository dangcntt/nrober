package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 07: Chợ Ký Gửi & Nhật Ký Giao Dịch (Kiểm soát vật phẩm treo chợ, dọn đồ đã bán & tra cứu log chống dupe).
 */
public final class MarketView extends PanelView {

    // Sub-tab 1: Consign
    private final PanelTheme.KpiCard kpiTotal = new PanelTheme.KpiCard("Tổng Treo Chợ", "TOTAL", false);
    private final PanelTheme.KpiCard kpiSelling = new PanelTheme.KpiCard("Đang Bán", "LIVE", false);
    private final PanelTheme.KpiCard kpiSold = new PanelTheme.KpiCard("Đã Bán (Chờ nhận)", "SOLD", false);
    private final PanelTheme.KpiCard kpiGoldGem = new PanelTheme.KpiCard("Bán Vàng / Ngọc", "CUR", false);

    private final JTextField tfConsignQ = PanelTheme.textField("", 18);
    private final JComboBox<String> cbConsignState = PanelTheme.comboBox(new String[]{"Tất cả", "Đang bán", "Đã bán"});
    private final DefaultTableModel mConsign = PanelTheme.readOnlyModel(
            "Icon", "ID", "Vật phẩm", "SL", "Tab", "Người bán", "Giá Vàng", "Giá Ngọc", "Trạng thái"
    );
    private final JTable tConsign = PanelTheme.darkTable(mConsign);
    private final List<JsonObject> consignRows = new ArrayList<>();

    // Sub-tab 2: Trade Logs
    private final JTextField tfLogQ = PanelTheme.textField("", 24);
    private final DefaultTableModel mLogs = PanelTheme.readOnlyModel(
            "ID", "Người chơi 1", "Người chơi 2", "Vật phẩm bên 1", "Vật phẩm bên 2", "Thời gian"
    );
    private final JTable tLogs = PanelTheme.darkTable(mLogs);
    private final JButton btnLogPrev = PanelTheme.smallBtn(PanelTheme.ghostBtn("← Trước"));
    private final JButton btnLogNext = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sau →"));
    private final JLabel lblLogPage = PanelTheme.label("Trang 1 / 1");
    private int logPage = 1;
    private int logTotal = 0;

    private final JTabbedPane tabs = PanelTheme.darkTabs();

    public MarketView() {
        // ---- Tab 1: Consign ----
        JPanel pConsign = new JPanel(new BorderLayout(0, 10));
        pConsign.setBackground(PanelTheme.BG_APP);
        pConsign.setBorder(new EmptyBorder(10, 8, 8, 8));

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(kpiTotal);
        kpiGrid.add(kpiSelling);
        kpiGrid.add(kpiSold);
        kpiGrid.add(kpiGoldGem);

        JButton bSearchC = PanelTheme.primaryBtn("Lọc");
        JButton bDelItem = PanelTheme.dangerBtn("Gỡ / Xóa món chọn");
        JButton bClearSold = PanelTheme.warnBtn("Dọn món đã bán");
        JButton bSaveSnap = PanelTheme.successBtn("Lưu Snapshot DB");

        JPanel tbC = PanelTheme.card(null);
        JPanel barC = new JPanel(new BorderLayout(8, 0));
        barC.setOpaque(false);
        barC.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfConsignQ, cbConsignState, bSearchC), BorderLayout.WEST);
        barC.add(PanelTheme.flowRight(bDelItem, bClearSold, bSaveSnap), BorderLayout.EAST);
        tbC.add(barC, BorderLayout.CENTER);

        JPanel northC = new JPanel(new BorderLayout(0, 10));
        northC.setOpaque(false);
        northC.add(kpiGrid, BorderLayout.NORTH);
        northC.add(tbC, BorderLayout.CENTER);

        tConsign.setRowHeight(32);
        PanelTheme.setColWidths(tConsign, 44, 55, 190, 50, 85, 140, 105, 95, 95);

        bSearchC.addActionListener(e -> loadConsign());
        tfConsignQ.addActionListener(e -> loadConsign());
        cbConsignState.addActionListener(e -> loadConsign());

        bDelItem.addActionListener(e -> {
            int r = tConsign.getSelectedRow();
            if (r < 0 || r >= consignRows.size()) { toast("Chọn 1 vật phẩm ký gửi trong bảng.", false); return; }
            int id = WebAdminCodec.getInt(consignRows.get(r), "id", -1);
            if (!PanelTheme.confirm(this, "Xóa vật phẩm ký gửi #" + id + " khỏi Chợ?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "delete_item");
            p.addProperty("id", id);
            apiPost("consign_action", p, res -> loadConsign());
        });

        bClearSold.addActionListener(e -> {
            if (!PanelTheme.confirm(this, "Dọn sạch toàn bộ vật phẩm đã bán khỏi Chợ Ký Gửi?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "clear_sold");
            apiPost("consign_action", p, res -> loadConsign());
        });

        bSaveSnap.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "save_snapshot");
            apiPost("consign_action", p, res -> loadConsign());
        });

        pConsign.add(northC, BorderLayout.NORTH);
        pConsign.add(PanelTheme.scroll(tConsign), BorderLayout.CENTER);

        // ---- Tab 2: Trade Logs ----
        JPanel pLogs = new JPanel(new BorderLayout(0, 10));
        pLogs.setBackground(PanelTheme.BG_APP);
        pLogs.setBorder(new EmptyBorder(10, 8, 8, 8));

        JButton bSearchL = PanelTheme.primaryBtn("Tra cứu");
        JButton bCleanupL = PanelTheme.dangerBtn("Dọn log cũ...");
        JPanel tbL = PanelTheme.card(null);
        JPanel barL = new JPanel(new BorderLayout(8, 0));
        barL.setOpaque(false);
        barL.add(PanelTheme.flowLeft(PanelTheme.label("Tên nhân vật / Vật phẩm:"), tfLogQ, bSearchL), BorderLayout.WEST);
        barL.add(PanelTheme.flowRight(bCleanupL), BorderLayout.EAST);
        tbL.add(barL, BorderLayout.CENTER);

        PanelTheme.setColWidths(tLogs, 60, 140, 140, 260, 260, 150);

        bSearchL.addActionListener(e -> { logPage = 1; loadTradeLogs(); });
        tfLogQ.addActionListener(e -> { logPage = 1; loadTradeLogs(); });
        bCleanupL.addActionListener(e -> {
            String days = JOptionPane.showInputDialog(this, "Xóa nhật ký giao dịch cũ hơn bao nhiêu ngày? (0 = xóa hết):", "7");
            if (days == null) return;
            JsonObject p = new JsonObject();
            p.addProperty("days", Math.max(0, PanelTheme.parseIntSafe(days, 7)));
            apiPost("trade_logs_cleanup", p, res -> { logPage = 1; loadTradeLogs(); });
        });

        btnLogPrev.addActionListener(e -> { if (logPage > 1) { logPage--; loadTradeLogs(); } });
        btnLogNext.addActionListener(e -> {
            int maxP = Math.max(1, (int) Math.ceil(logTotal / 30.0));
            if (logPage < maxP) { logPage++; loadTradeLogs(); }
        });

        pLogs.add(tbL, BorderLayout.NORTH);
        pLogs.add(PanelTheme.scroll(tLogs), BorderLayout.CENTER);
        pLogs.add(buildPaginationBar(btnLogPrev, lblLogPage, btnLogNext), BorderLayout.SOUTH);

        tabs.addTab("Chợ Ký Gửi (Consign Shop)", pConsign);
        tabs.addTab("Nhật Ký Giao Dịch (Chống Dupe)", pLogs);
        tabs.addChangeListener(e -> refreshData());

        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        if (tabs.getSelectedIndex() == 0) {
            loadConsign();
        } else {
            loadTradeLogs();
        }
    }

    private void loadConsign() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfConsignQ.getText().trim());
        String st = cbConsignState.getSelectedIndex() == 1 ? "selling" : (cbConsignState.getSelectedIndex() == 2 ? "sold" : "all");
        q.addProperty("state", st);
        apiGet("consign_list", q, res -> {
            JsonObject s = res.has("stats") && res.get("stats").isJsonObject() ? res.getAsJsonObject("stats") : new JsonObject();
            kpiTotal.setData(String.valueOf(WebAdminCodec.getInt(s, "total", 0)), "Tổng mục trong Chợ", PanelTheme.TEXT);
            kpiSelling.setData(String.valueOf(WebAdminCodec.getInt(s, "selling", 0)), "Đang bày bán", PanelTheme.SUCCESS);
            kpiSold.setData(String.valueOf(WebAdminCodec.getInt(s, "sold", 0)), "Đã mua, chờ nhận tiền", PanelTheme.WARNING);
            kpiGoldGem.setData(WebAdminCodec.getInt(s, "gold_items", 0) + " / " + WebAdminCodec.getInt(s, "gem_items", 0), "Bán bằng Vàng / Ngọc", PanelTheme.PRIMARY);

            consignRows.clear();
            mConsign.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                consignRows.add(r);
                int gold = WebAdminCodec.getInt(r, "gold", -1);
                int gem = WebAdminCodec.getInt(r, "gem", -1);
                boolean sold = WebAdminCodec.getInt(r, "is_buy", 0) == 1;
                mConsign.addRow(new Object[]{
                        PanelBackend.loadIconById(WebAdminCodec.getInt(r, "icon_id", -1), 24),
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "item_name", "") + " (#" + WebAdminCodec.getInt(r, "item_id", 0) + ")",
                        WebAdminCodec.getInt(r, "quantity", 1),
                        WebAdminCodec.getStr(r, "tab_label", ""),
                        WebAdminCodec.getStr(r, "seller_name", "") + " (#" + WebAdminCodec.getInt(r, "player_id", 0) + ")",
                        gold > 0 ? PanelTheme.fmtNum(gold) : "—",
                        gem > 0 ? PanelTheme.fmtNum(gem) : "—",
                        sold ? "ĐÃ BÁN" : "Đang bán"
                });
            }
        });
    }

    private void loadTradeLogs() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfLogQ.getText().trim());
        q.addProperty("page", logPage);
        apiGet("trade_logs_list", q, res -> {
            logTotal = WebAdminCodec.getInt(res, "total", 0);
            int per = Math.max(1, WebAdminCodec.getInt(res, "per_page", 30));
            int maxP = Math.max(1, (int) Math.ceil(logTotal / (double) per));
            lblLogPage.setText("Trang " + logPage + " / " + maxP + " (" + PanelTheme.fmtNum(logTotal) + " giao dịch)");
            btnLogPrev.setEnabled(logPage > 1);
            btnLogNext.setEnabled(logPage < maxP);

            mLogs.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                mLogs.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "player_1", ""),
                        WebAdminCodec.getStr(r, "player_2", ""),
                        WebAdminCodec.getStr(r, "item_player_1", ""),
                        WebAdminCodec.getStr(r, "item_player_2", ""),
                        WebAdminCodec.getStr(r, "time_tran", "")
                });
            }
        });
    }
}
