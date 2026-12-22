package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 15: Quản Lý Thẻ Sưu Tầm Radar (Cấp bậc, ngoại trang, chỉ số kích hoạt activeCard).
 */
public final class RadarsView extends PanelView {

    private final JTextField tfQuery = PanelTheme.textField("", 20);
    private final DefaultTableModel model = PanelTheme.readOnlyModel("Icon", "ID", "Tên thẻ Radar", "Rank", "Max", "Loại", "Mob / Ngoại trang", "Chỉ số Option");
    private final JTable table = PanelTheme.darkTable(model);
    private final List<JsonObject> rows = new ArrayList<>();
    private int nextId = 1;

    public RadarsView() {
        JButton bSearch = PanelTheme.primaryBtn("Tìm");
        JButton bNew = PanelTheme.successBtn("+ Thêm Thẻ Radar");
        JButton bEdit = PanelTheme.primaryBtn("Sửa");
        JButton bDel = PanelTheme.dangerBtn("Xóa");

        JPanel tb = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQuery, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bNew, bEdit, bDel), BorderLayout.EAST);
        tb.add(bar, BorderLayout.CENTER);

        table.setRowHeight(32);
        PanelTheme.setColWidths(table, 44, 52, 180, 55, 50, 75, 160, 280);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int r = table.getSelectedRow();
                    if (r >= 0 && r < rows.size()) openRadarDialog(rows.get(r));
                }
            }
        });

        bSearch.addActionListener(e -> refreshData());
        tfQuery.addActionListener(e -> refreshData());
        bNew.addActionListener(e -> openRadarDialog(null));
        bEdit.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r >= 0 && r < rows.size()) openRadarDialog(rows.get(r));
            else toast("Chọn 1 thẻ Radar trong bảng.", false);
        });
        bDel.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0 || r >= rows.size()) return;
            int id = WebAdminCodec.getInt(rows.get(r), "id", -1);
            if (!PanelTheme.confirm(this, "Xóa Thẻ Radar #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("radar_delete", p, res -> refreshData());
        });

        add(tb, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        apiGet("radars_list", q, res -> {
            rows.clear();
            model.setRowCount(0);
            nextId = WebAdminCodec.getInt(res, "next_id", 1);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                rows.add(r);
                int type = WebAdminCodec.getInt(r, "type", 0);
                JsonObject bp = r.has("body_parsed") && r.get("body_parsed").isJsonObject() ? r.getAsJsonObject("body_parsed") : new JsonObject();
                String targetStr = type == 0
                        ? (WebAdminCodec.getStr(r, "mob_name", "Mob #" + WebAdminCodec.getInt(r, "mob_id", -1)))
                        : ("H" + WebAdminCodec.getInt(bp, "head", -1) + "/B" + WebAdminCodec.getInt(bp, "body", -1) + "/L" + WebAdminCodec.getInt(bp, "leg", -1));
                StringBuilder os = new StringBuilder();
                if (r.has("options_parsed") && r.get("options_parsed").isJsonArray()) {
                    for (JsonObject o : PanelBackend.toList(r.getAsJsonArray("options_parsed"))) {
                        if (os.length() > 0) os.append(" | ");
                        os.append(WebAdminCodec.getStr(o, "label", ""));
                    }
                }
                model.addRow(new Object[]{
                        PanelBackend.loadIconById(WebAdminCodec.getInt(r, "iconId", -1), 24),
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "name", ""),
                        "Rank " + WebAdminCodec.getInt(r, "rank", 0),
                        WebAdminCodec.getInt(r, "max", 60),
                        type == 0 ? "Quái" : "Nhân vật",
                        targetStr,
                        os.toString()
                });
            }
        });
    }

    private void openRadarDialog(JsonObject existing) {
        boolean isEdit = existing != null;
        JDialog dlg = PanelTheme.createDialog(this, isEdit ? "Sửa Thẻ Radar #" + WebAdminCodec.getInt(existing, "id", 0) : "Thêm Thẻ Radar Mới", 680, 580);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JsonObject bp = (isEdit && existing.has("body_parsed") && existing.get("body_parsed").isJsonObject())
                ? existing.getAsJsonObject("body_parsed") : new JsonObject();

        JTextField tfId = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "id", 0) : nextId), 8);
        if (isEdit) tfId.setEditable(false);
        JTextField tfName = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(existing, "name", "") : "", 18);
        JTextField tfIcon = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "iconId", 0) : 0), 8);
        JTextField tfRank = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "rank", 0) : 0), 8);
        JTextField tfMax = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "max", 60) : 60), 8);
        JComboBox<String> cbType = PanelTheme.comboBox(new String[]{"0 - Quái vật (Mob)", "1 - Nhân vật (Char Part)"});
        cbType.setSelectedIndex(Math.max(0, Math.min(1, isEdit ? WebAdminCodec.getInt(existing, "type", 0) : 0)));
        JTextField tfMob = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "mob_id", -1) : -1), 8);
        JTextField tfInfo = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(existing, "info", "") : "", 24);
        JTextField tfReq = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "require", -1) : -1), 8);
        JTextField tfReqLv = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "require_level", 0) : 0), 8);
        JTextField tfAura = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "aura_id", -1) : -1), 8);

        JTextField tfH = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(bp, "head", -1)), 6);
        JTextField tfB = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(bp, "body", -1)), 6);
        JTextField tfL = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(bp, "leg", -1)), 6);
        JTextField tfBag = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(bp, "bag", -1)), 6);

        PanelTheme.OptionEditorPanel optEd = new PanelTheme.OptionEditorPanel(true);
        if (isEdit && existing.has("options_parsed") && existing.get("options_parsed").isJsonArray()) {
            optEd.setOptions(existing.getAsJsonArray("options_parsed"));
        }

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormPair(f, 0, "Radar ID:", tfId, "Tên Thẻ:", tfName);
        PanelTheme.addFormPair(f, 1, "Icon ID:", tfIcon, "Rank (0-6):", tfRank);
        PanelTheme.addFormPair(f, 2, "Max mảnh:", tfMax, "Loại hiển thị:", cbType);
        PanelTheme.addFormPair(f, 3, "Mob ID (nếu type=0):", tfMob, "Aura ID (-1=ko):", tfAura);
        PanelTheme.addFormPair(f, 4, "Yêu cầu thẻ ID:", tfReq, "Yêu cầu Level:", tfReqLv);
        PanelTheme.addFormRow(f, 5, "Ngoại trang (Head / Body / Leg / Bag):", PanelTheme.flowLeft(tfH, tfB, tfL, tfBag));
        PanelTheme.addFormRow(f, 6, "Mô tả thẻ (info):", tfInfo);

        JButton bSave = PanelTheme.primaryBtn("Lưu Thẻ Radar");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject rd = new JsonObject();
            rd.addProperty("id", PanelTheme.parseIntSafe(tfId.getText(), -1));
            rd.addProperty("name", tfName.getText().trim());
            rd.addProperty("iconId", PanelTheme.parseIntSafe(tfIcon.getText(), 0));
            rd.addProperty("rank", PanelTheme.parseIntSafe(tfRank.getText(), 0));
            rd.addProperty("max", PanelTheme.parseIntSafe(tfMax.getText(), 60));
            rd.addProperty("type", cbType.getSelectedIndex());
            rd.addProperty("mob_id", PanelTheme.parseIntSafe(tfMob.getText(), -1));
            rd.addProperty("info", tfInfo.getText().trim());
            rd.addProperty("require", PanelTheme.parseIntSafe(tfReq.getText(), -1));
            rd.addProperty("require_level", PanelTheme.parseIntSafe(tfReqLv.getText(), 0));
            rd.addProperty("aura_id", PanelTheme.parseIntSafe(tfAura.getText(), -1));

            JsonObject bpOut = new JsonObject();
            bpOut.addProperty("head", PanelTheme.parseIntSafe(tfH.getText(), -1));
            bpOut.addProperty("body", PanelTheme.parseIntSafe(tfB.getText(), -1));
            bpOut.addProperty("leg", PanelTheme.parseIntSafe(tfL.getText(), -1));
            bpOut.addProperty("bag", PanelTheme.parseIntSafe(tfBag.getText(), -1));
            rd.add("body_parsed", bpOut);
            rd.add("options_parsed", optEd.getOptionsJson());

            JsonObject body = new JsonObject();
            body.add("radar", rd);
            body.addProperty("is_edit", isEdit);
            apiPost("radar_save", body, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(f, BorderLayout.NORTH);
        root.add(optEd, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
