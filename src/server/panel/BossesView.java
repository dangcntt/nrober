package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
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
 * Phân hệ 04: Quản Lý Boss Live (Hồi sinh, hồi máu, dịch chuyển, thu hồi, triệu hồi Boss mới, chỉnh tỉ lệ rơi đồ).
 */
public final class BossesView extends PanelView {

    private final PanelTheme.KpiCard kpiTotal = new PanelTheme.KpiCard("Tổng Boss", "TOTAL", false);
    private final PanelTheme.KpiCard kpiAlive = new PanelTheme.KpiCard("Đang Trên Map", "ALIVE", false);
    private final PanelTheme.KpiCard kpiRest = new PanelTheme.KpiCard("Đang Nghỉ", "REST", false);
    private final PanelTheme.KpiCard kpiRatio = new PanelTheme.KpiCard("Tỉ Lệ Rơi Đồ", "DROP%", false);

    private final JTextField tfQuery = PanelTheme.textField("", 18);
    private final JComboBox<String> cbState = PanelTheme.comboBox(new String[]{"Tất cả trạng thái", "Đang xuất hiện (On Map)", "Đang nghỉ (Rest)"});
    private final JTextField tfRatio = PanelTheme.textField("10", 4);

    private final DefaultTableModel model = PanelTheme.readOnlyModel(
            "Head", "Tên Boss", "Nhóm", "Trạng thái", "HP / Max HP", "Sức đánh", "Bản đồ / Khu", "Mục tiêu"
    );
    private final JTable table = PanelTheme.darkTable(model);

    private final List<JsonObject> rows = new ArrayList<>();
    private final List<JsonObject> spawnable = new ArrayList<>();

    public BossesView() {
        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 10, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(kpiTotal);
        kpiGrid.add(kpiAlive);
        kpiGrid.add(kpiRest);
        kpiGrid.add(kpiRatio);

        JButton bSearch = PanelTheme.primaryBtn("Lọc");
        JButton bRespawnAll = PanelTheme.successBtn("Hồi sinh tất cả đang nghỉ");
        JButton bSpawnNew = PanelTheme.primaryBtn("+ Triệu hồi Boss mới");
        JButton bSetRatio = PanelTheme.ghostBtn("Lưu Drop%");

        JButton bRespawn = PanelTheme.smallBtn(PanelTheme.successBtn("Hồi sinh"));
        JButton bHeal = PanelTheme.smallBtn(PanelTheme.ghostBtn("Hồi Full HP"));
        JButton bTeleport = PanelTheme.smallBtn(PanelTheme.primaryBtn("Dịch chuyển"));
        JButton bLeave = PanelTheme.smallBtn(PanelTheme.dangerBtn("Thu hồi / Rời map"));

        JPanel tbCard = PanelTheme.card(null);
        JPanel tbStack = new JPanel(new GridLayout(2, 1, 0, 6));
        tbStack.setOpaque(false);
        tbStack.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQuery, cbState, bSearch,
                PanelTheme.label("  Drop%:"), tfRatio, bSetRatio, bRespawnAll, bSpawnNew));
        tbStack.add(PanelTheme.flowLeft(PanelTheme.mutedLabel("Thao tác Boss đang chọn:"), bRespawn, bHeal, bTeleport, bLeave));
        tbCard.add(tbStack, BorderLayout.CENTER);

        JPanel north = new JPanel(new BorderLayout(0, 10));
        north.setOpaque(false);
        north.add(kpiGrid, BorderLayout.NORTH);
        north.add(tbCard, BorderLayout.CENTER);

        table.setRowHeight(32);
        PanelTheme.setColWidths(table, 44, 175, 110, 105, 165, 100, 175, 115);

        bSearch.addActionListener(e -> refreshData());
        tfQuery.addActionListener(e -> refreshData());
        cbState.addActionListener(e -> refreshData());

        bSetRatio.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "set_ratio");
            p.addProperty("ratio_reward", PanelTheme.parseIntSafe(tfRatio.getText(), 10));
            apiPost("boss_action", p, res -> refreshData());
        });

        bRespawnAll.addActionListener(e -> {
            if (!PanelTheme.confirm(this, "Hồi sinh toàn bộ Boss đang nghỉ và thông báo toàn server?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "respawn_all_rest");
            p.addProperty("announce", true);
            apiPost("boss_action", p, res -> refreshData());
        });

        bSpawnNew.addActionListener(e -> openSpawnDialog());

        bRespawn.addActionListener(e -> runSelectedCmd("respawn"));
        bHeal.addActionListener(e -> runSelectedCmd("heal"));
        bLeave.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 Boss trong bảng.", false); return; }
            if (PanelTheme.confirm(this, "Thu hồi Boss '" + WebAdminCodec.getStr(sel, "name", "") + "' rời khỏi map?")) {
                runSelectedCmd("leave");
            }
        });
        bTeleport.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 Boss trong bảng.", false); return; }
            openTeleportDialog(sel);
        });

        add(north, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
    }

    private JsonObject selectedRow() {
        int r = table.getSelectedRow();
        return (r >= 0 && r < rows.size()) ? rows.get(r) : null;
    }

    private void runSelectedCmd(String cmd) {
        JsonObject sel = selectedRow();
        if (sel == null) {
            toast("Hãy chọn 1 Boss trong bảng.", false);
            return;
        }
        JsonObject p = new JsonObject();
        p.addProperty("cmd", cmd);
        p.addProperty("uid", WebAdminCodec.getInt(sel, "uid", 0));
        apiPost("boss_action", p, res -> refreshData());
    }

    private String stateKey() {
        switch (cbState.getSelectedIndex()) {
            case 1: return "alive";
            case 2: return "rest";
            default: return "all";
        }
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        q.addProperty("state", stateKey());
        apiGet("bosses_list", q, res -> {
            JsonObject st = res.has("stats") && res.get("stats").isJsonObject() ? res.getAsJsonObject("stats") : new JsonObject();
            int total = WebAdminCodec.getInt(st, "total", 0);
            int alive = WebAdminCodec.getInt(st, "alive_on_map", 0);
            int rest = WebAdminCodec.getInt(st, "resting", 0);
            int ratio = WebAdminCodec.getInt(st, "ratio_reward", 10);
            kpiTotal.setData(String.valueOf(total), "Tổng Boss đang quản lý", PanelTheme.TEXT);
            kpiAlive.setData(String.valueOf(alive), "Đang xuất hiện trên bản đồ", PanelTheme.SUCCESS);
            kpiRest.setData(String.valueOf(rest), "Đang đếm ngược hồi sinh", PanelTheme.WARNING);
            kpiRatio.setData(ratio + "%", "BossManager.ratioReward", PanelTheme.PRIMARY);
            tfRatio.setText(String.valueOf(ratio));

            spawnable.clear();
            spawnable.addAll(PanelBackend.toList(res.getAsJsonArray("spawnable")));

            rows.clear();
            model.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                rows.add(r);
                int head = WebAdminCodec.getInt(r, "head", 0);
                boolean onMap = WebAdminCodec.getBool(r, "is_on_map", false);
                int restSec = WebAdminCodec.getInt(r, "rest_left_sec", 0);
                String stText = onMap ? WebAdminCodec.getStr(r, "status", "ALIVE") : ("REST (" + restSec + "s)");
                String mapInfo = onMap
                        ? (WebAdminCodec.getStr(r, "map_name", "") + " (#" + WebAdminCodec.getInt(r, "map_id", -1) + ") K" + WebAdminCodec.getInt(r, "zone_id", 0))
                        : WebAdminCodec.getStr(r, "default_maps", "—");
                model.addRow(new Object[]{
                        PanelBackend.loadIconByHead(head, 24),
                        WebAdminCodec.getStr(r, "name", "") + " [" + WebAdminCodec.getInt(r, "level", 1) + "/" + WebAdminCodec.getInt(r, "max_level", 1) + "]",
                        WebAdminCodec.getStr(r, "group", ""),
                        stText,
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "hp", 0)) + " / " + PanelTheme.fmtNum(WebAdminCodec.getLong(r, "hp_max", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "dame", 0)),
                        mapInfo,
                        WebAdminCodec.getStr(r, "target_name", "—")
                });
            }
        });
    }

    private void openTeleportDialog(JsonObject boss) {
        JDialog dlg = PanelTheme.createDialog(this, "Dịch chuyển Boss: " + WebAdminCodec.getStr(boss, "name", ""), 420, 230);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfMap = PanelTheme.textField(String.valueOf(Math.max(0, WebAdminCodec.getInt(boss, "map_id", 0))), 10);
        JTextField tfZone = PanelTheme.textField(String.valueOf(Math.max(0, WebAdminCodec.getInt(boss, "zone_id", 0))), 10);
        JCheckBox chkAnn = PanelTheme.checkBox("Thông báo toàn server", true);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Map ID đích:", tfMap);
        PanelTheme.addFormRow(f, 1, "Khu vực (Zone ID):", tfZone);
        PanelTheme.addFormRow(f, 2, "Thông báo:", chkAnn);

        JButton bOk = PanelTheme.primaryBtn("Dịch chuyển ngay");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "teleport");
            p.addProperty("uid", WebAdminCodec.getInt(boss, "uid", 0));
            p.addProperty("map_id", PanelTheme.parseIntSafe(tfMap.getText(), 0));
            p.addProperty("zone_id", PanelTheme.parseIntSafe(tfZone.getText(), 0));
            p.addProperty("announce", chkAnn.isSelected());
            apiPost("boss_action", p, res -> {
                dlg.dispose();
                refreshData();
            });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openSpawnDialog() {
        if (spawnable.isEmpty()) {
            toast("Danh sách Boss có thể triệu hồi trống (Server chưa chạy hoặc chưa tải xong).", false);
            return;
        }
        String[] labels = new String[spawnable.size()];
        for (int i = 0; i < spawnable.size(); i++) {
            JsonObject b = spawnable.get(i);
            labels[i] = "[" + WebAdminCodec.getStr(b, "group", "") + "] " + WebAdminCodec.getStr(b, "name", "") + " (ID " + WebAdminCodec.getInt(b, "id", 0) + ")";
        }
        JDialog dlg = PanelTheme.createDialog(this, "Triệu Hồi Boss Mới", 480, 220);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JComboBox<String> cbBoss = PanelTheme.comboBox(labels);
        JTextField tfCount = PanelTheme.textField("1", 6);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Chọn loại Boss:", cbBoss);
        PanelTheme.addFormRow(f, 1, "Số lượng (1-10):", tfCount);

        JButton bOk = PanelTheme.primaryBtn("Triệu hồi ngay");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            int idx = cbBoss.getSelectedIndex();
            if (idx < 0 || idx >= spawnable.size()) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "spawn_new");
            p.addProperty("boss_id", WebAdminCodec.getInt(spawnable.get(idx), "id", 0));
            p.addProperty("count", Math.max(1, Math.min(10, PanelTheme.parseIntSafe(tfCount.getText(), 1))));
            apiPost("boss_action", p, res -> {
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
