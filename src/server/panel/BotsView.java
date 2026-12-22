package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 05: Hệ Thống Bot Ảo (Thả Bot Up Quái / Thương Nhân / Săn Boss / PK, dịch chuyển & thu hồi Bot).
 */
public final class BotsView extends PanelView {

    private final PanelTheme.KpiCard kpiTotal = new PanelTheme.KpiCard("Tổng Bot Live", "BOT", false);
    private final PanelTheme.KpiCard kpiTrain = new PanelTheme.KpiCard("Bot Up Quái", "TYPE 0", false);
    private final PanelTheme.KpiCard kpiShop = new PanelTheme.KpiCard("Bot Thương Nhân", "TYPE 1", false);
    private final PanelTheme.KpiCard kpiBossPk = new PanelTheme.KpiCard("Bot Boss / PK", "TYPE 2-3", false);

    private final JTextField tfQuery = PanelTheme.textField("", 18);
    private final JComboBox<String> cbType = PanelTheme.comboBox(new String[]{"Tất cả loại Bot", "0 - Up Quái", "1 - Thương Nhân", "2 - Săn Boss", "3 - Bot PK"});
    private final DefaultTableModel model = PanelTheme.readOnlyModel(
            "Head", "Bot ID", "Tên Bot", "Loại", "Hành tinh", "Sức mạnh", "HP / Dame", "Bản đồ / Khu", "Giao dịch"
    );
    private final JTable table = PanelTheme.darkTable(model);
    private final List<JsonObject> rows = new ArrayList<>();

    public BotsView() {
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(kpiTotal);
        kpiGrid.add(kpiTrain);
        kpiGrid.add(kpiShop);
        kpiGrid.add(kpiBossPk);

        JButton bSearch = PanelTheme.primaryBtn("Lọc");
        JButton bSpawn = PanelTheme.successBtn("+ Thả Bot mới");
        JButton bTele = PanelTheme.ghostBtn("Dịch chuyển Bot");
        JButton bRemove = PanelTheme.warnBtn("Xóa Bot đang chọn");
        JButton bClearAll = PanelTheme.dangerBtn("Xóa toàn bộ Bot");

        JPanel tbCard = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQuery, cbType, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bSpawn, bTele, bRemove, bClearAll), BorderLayout.EAST);
        tbCard.add(bar, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(kpiGrid, BorderLayout.NORTH);
        north.add(tbCard, BorderLayout.CENTER);

        table.setRowHeight(32);
        PanelTheme.setColWidths(table, 44, 70, 140, 105, 80, 110, 140, 165, 160);

        bSearch.addActionListener(e -> refreshData());
        tfQuery.addActionListener(e -> refreshData());
        cbType.addActionListener(e -> refreshData());
        bSpawn.addActionListener(e -> openSpawnBotDialog());

        bTele.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 Bot trong bảng.", false); return; }
            String m = JOptionPane.showInputDialog(this, "Nhập Map ID đích:", String.valueOf(Math.max(0, WebAdminCodec.getInt(sel, "map_id", 0))));
            if (m == null) return;
            String z = JOptionPane.showInputDialog(this, "Nhập Zone ID:", "0");
            if (z == null) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "teleport");
            p.addProperty("id", WebAdminCodec.getLong(sel, "id", -1L));
            p.addProperty("map_id", PanelTheme.parseIntSafe(m, 0));
            p.addProperty("zone_id", PanelTheme.parseIntSafe(z, 0));
            apiPost("bot_action", p, res -> refreshData());
        });

        bRemove.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 Bot trong bảng.", false); return; }
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "remove");
            p.addProperty("id", WebAdminCodec.getLong(sel, "id", -1L));
            apiPost("bot_action", p, res -> refreshData());
        });

        bClearAll.addActionListener(e -> {
            int ti = cbType.getSelectedIndex();
            String desc = ti > 0 ? cbType.getSelectedItem().toString() : "TOÀN BỘ BOT";
            if (!PanelTheme.confirm(this, "Thu hồi và xóa " + desc + " đang hoạt động?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "clear_all");
            if (ti > 0) p.addProperty("bot_type", String.valueOf(ti - 1));
            apiPost("bot_action", p, res -> refreshData());
        });

        add(north, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
    }

    private JsonObject selectedRow() {
        int r = table.getSelectedRow();
        return (r >= 0 && r < rows.size()) ? rows.get(r) : null;
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        int ti = cbType.getSelectedIndex();
        if (ti > 0) q.addProperty("bot_type", String.valueOf(ti - 1));
        apiGet("bots_list", q, res -> {
            JsonObject st = res.has("stats") && res.get("stats").isJsonObject() ? res.getAsJsonObject("stats") : new JsonObject();
            kpiTotal.setData(String.valueOf(WebAdminCodec.getInt(st, "total", 0)), "Tổng Bot đang online", PanelTheme.TEXT);
            kpiTrain.setData(String.valueOf(WebAdminCodec.getInt(st, "train", 0)), "Đang farm quái", PanelTheme.SUCCESS);
            kpiShop.setData(String.valueOf(WebAdminCodec.getInt(st, "shop", 0)), "Giao dịch ở Siêu Thị", PanelTheme.WARNING);
            kpiBossPk.setData(WebAdminCodec.getInt(st, "boss", 0) + " / " + WebAdminCodec.getInt(st, "pk", 0), "Săn Boss / PK tự do", PanelTheme.PRIMARY);

            rows.clear();
            model.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                rows.add(r);
                model.addRow(new Object[]{
                        PanelBackend.loadIconByHead(WebAdminCodec.getInt(r, "head", 0), 24),
                        WebAdminCodec.getLong(r, "id", 0),
                        WebAdminCodec.getStr(r, "name", ""),
                        WebAdminCodec.getStr(r, "bot_type_label", ""),
                        PanelTheme.planetName(WebAdminCodec.getInt(r, "gender", 0)),
                        PanelTheme.fmtPower(WebAdminCodec.getLong(r, "power", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "hp", 0)) + " / " + PanelTheme.fmtNum(WebAdminCodec.getLong(r, "dame", 0)),
                        WebAdminCodec.getStr(r, "map_name", "") + " (K" + WebAdminCodec.getInt(r, "zone_id", 0) + ")",
                        WebAdminCodec.getStr(r, "trade_info", "")
                });
            }
        });
    }

    private void openSpawnBotDialog() {
        JDialog dlg = PanelTheme.createDialog(this, "Thả Bot Ảo Mới Vào Máy Chủ", 580, 420);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JComboBox<String> cbBotType = PanelTheme.comboBox(new String[]{"0 - Bot Up Quái", "1 - Bot Thương Nhân (Siêu Thị)", "2 - Bot Săn Boss", "3 - Bot PK"});
        JTextField tfCount = PanelTheme.textField("5", 8);
        JTextField tfPrefix = PanelTheme.textField("", 14);
        JTextField tfMapId = PanelTheme.textField("-1", 8);
        JTextField tfMinPow = PanelTheme.textField("5000000", 14);
        JTextField tfMaxPow = PanelTheme.textField("80000000", 14);
        JTextField tfSellId = PanelTheme.textField("457", 8);
        JLabel lblSell = PanelTheme.mutedLabel("Thỏi vàng");
        JButton bPickSell = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn..."));
        JTextField tfBuyId = PanelTheme.textField("16", 8);
        JLabel lblBuy = PanelTheme.mutedLabel("Ngọc rồng 3 sao");
        JButton bPickBuy = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn..."));
        JTextField tfRate = PanelTheme.textField("1", 8);

        bPickSell.addActionListener(e -> PanelTheme.openItemPicker(dlg, "", ch -> {
            tfSellId.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", 457)));
            lblSell.setText(WebAdminCodec.getStr(ch, "NAME", ""));
        }));
        bPickBuy.addActionListener(e -> PanelTheme.openItemPicker(dlg, "", ch -> {
            tfBuyId.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", 16)));
            lblBuy.setText(WebAdminCodec.getStr(ch, "NAME", ""));
        }));

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormPair(f, 0, "Loại Bot:", cbBotType, "Số lượng (1-100):", tfCount);
        PanelTheme.addFormPair(f, 1, "Tiền tố tên (trống=ngẫu nhiên):", tfPrefix, "Map ID (-1=ngẫu nhiên):", tfMapId);
        PanelTheme.addFormPair(f, 2, "Sức mạnh tối thiểu:", tfMinPow, "Sức mạnh tối đa:", tfMaxPow);
        PanelTheme.addFormRow(f, 3, "Thương nhân bán Item:", PanelTheme.flowLeft(tfSellId, bPickSell, lblSell));
        PanelTheme.addFormRow(f, 4, "Đổi lấy Item:", PanelTheme.flowLeft(tfBuyId, bPickBuy, lblBuy));
        PanelTheme.addFormRow(f, 5, "Tỉ lệ đổi (số lượng cần):", tfRate);

        JButton bOk = PanelTheme.successBtn("Thả Bot ngay");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "spawn");
            p.addProperty("bot_type", cbBotType.getSelectedIndex());
            p.addProperty("count", Math.max(1, Math.min(100, PanelTheme.parseIntSafe(tfCount.getText(), 5))));
            p.addProperty("name_prefix", tfPrefix.getText().trim());
            p.addProperty("map_id", PanelTheme.parseIntSafe(tfMapId.getText(), -1));
            p.addProperty("min_power", PanelTheme.parseLongSafe(tfMinPow.getText(), 5_000_000L));
            p.addProperty("max_power", PanelTheme.parseLongSafe(tfMaxPow.getText(), 80_000_000L));
            p.addProperty("sell_item_id", PanelTheme.parseIntSafe(tfSellId.getText(), 457));
            p.addProperty("buy_item_id", PanelTheme.parseIntSafe(tfBuyId.getText(), 16));
            p.addProperty("trade_rate", Math.max(1, PanelTheme.parseIntSafe(tfRate.getText(), 1)));
            apiPost("bot_action", p, res -> {
                dlg.dispose();
                refreshData();
            });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
