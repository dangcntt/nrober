package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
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
 * Phân hệ 10: Quản Lý Giftcode (Tạo/Sửa mã quà, danh sách vật phẩm thưởng + Option, Reload trực tiếp).
 */
public final class GiftcodesView extends PanelView {

    private final JTextField tfQuery = PanelTheme.textField("", 20);
    private final DefaultTableModel model = PanelTheme.readOnlyModel("ID", "Mã Giftcode", "Lượt còn lại", "Hết hạn", "Vật phẩm thưởng");
    private final JTable table = PanelTheme.darkTable(model);
    private final List<JsonObject> rows = new ArrayList<>();

    public GiftcodesView() {
        JButton bSearch = PanelTheme.primaryBtn("Tìm");
        JButton bNew = PanelTheme.successBtn("+ Tạo Giftcode");
        JButton bEdit = PanelTheme.primaryBtn("Sửa");
        JButton bDel = PanelTheme.dangerBtn("Xóa");
        JButton bReload = PanelTheme.warnBtn("Reload Giftcode Live");

        JPanel tb = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm mã:"), tfQuery, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bNew, bEdit, bDel, bReload), BorderLayout.EAST);
        tb.add(bar, BorderLayout.CENTER);

        PanelTheme.setColWidths(table, 55, 165, 95, 155, 420);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int r = table.getSelectedRow();
                    if (r >= 0 && r < rows.size()) openGiftDialog(rows.get(r));
                }
            }
        });

        bSearch.addActionListener(e -> refreshData());
        tfQuery.addActionListener(e -> refreshData());
        bNew.addActionListener(e -> openGiftDialog(null));
        bEdit.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0 || r >= rows.size()) { toast("Chọn 1 Giftcode trong bảng.", false); return; }
            openGiftDialog(rows.get(r));
        });
        bDel.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0 || r >= rows.size()) return;
            int id = WebAdminCodec.getInt(rows.get(r), "id", 0);
            if (!PanelTheme.confirm(this, "Xóa Giftcode #" + id + " (" + WebAdminCodec.getStr(rows.get(r), "code", "") + ")?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("giftcode_delete", p, res -> refreshData());
        });
        bReload.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "reload_giftcode");
            apiPost("server_runtime_action", p, null);
        });

        add(tb, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        apiGet("giftcodes_list", q, res -> {
            rows.clear();
            model.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                rows.add(r);
                StringBuilder sb = new StringBuilder();
                if (r.has("items") && r.get("items").isJsonArray()) {
                    for (JsonObject it : PanelBackend.toList(r.getAsJsonArray("items"))) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(WebAdminCodec.getStr(it, "name", "Item #" + WebAdminCodec.getInt(it, "id", 0)))
                                .append(" x").append(WebAdminCodec.getInt(it, "quantity", 1));
                    }
                }
                model.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "code", ""),
                        PanelTheme.fmtNum(WebAdminCodec.getInt(r, "count_left", 0)),
                        WebAdminCodec.getStr(r, "expired", ""),
                        sb.toString()
                });
            }
        });
    }

    private void openGiftDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Tạo Giftcode Mới" : "Sửa Giftcode #" + WebAdminCodec.getInt(existing, "id", 0), 700, 540);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfCode = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "code", "") : "", 18);
        JTextField tfCount = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "count_left", 100) : 100), 10);
        JTextField tfExpired = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "expired", "2037-12-31 23:59:59") : "2037-12-31 23:59:59", 20);

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormPair(f, 0, "Mã Giftcode:", tfCode, "Số lượt nhập:", tfCount);
        PanelTheme.addFormRow(f, 1, "Hạn sử dụng (yyyy-MM-dd HH:mm:ss):", tfExpired);

        List<JsonObject> rewardItems = new ArrayList<>();
        if (existing != null && existing.has("items") && existing.get("items").isJsonArray()) {
            for (JsonObject it : PanelBackend.toList(existing.getAsJsonArray("items"))) {
                rewardItems.add(it.deepCopy());
            }
        }

        DefaultTableModel mIt = PanelTheme.readOnlyModel("Item ID", "Tên vật phẩm", "Số lượng", "Options");
        JTable tIt = PanelTheme.darkTable(mIt);
        Runnable reloadIt = () -> {
            mIt.setRowCount(0);
            for (JsonObject it : rewardItems) {
                StringBuilder os = new StringBuilder();
                if (it.has("options") && it.get("options").isJsonArray()) {
                    for (JsonObject o : PanelBackend.toList(it.getAsJsonArray("options"))) {
                        if (os.length() > 0) os.append(" | ");
                        os.append(PanelBackend.formatOption(WebAdminCodec.getInt(o, "id", 0), WebAdminCodec.getInt(o, "param", 0)));
                    }
                }
                mIt.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(it, "id", 0),
                        WebAdminCodec.getStr(it, "name", "Item #" + WebAdminCodec.getInt(it, "id", 0)),
                        WebAdminCodec.getInt(it, "quantity", 1),
                        os.toString()
                });
            }
        };
        reloadIt.run();

        JButton bAddIt = PanelTheme.smallBtn(PanelTheme.successBtn("+ Thêm vật phẩm thưởng"));
        JButton bEditIt = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sửa món"));
        JButton bDelIt = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa món"));

        bAddIt.addActionListener(e -> openRewardItemDialog(dlg, null, item -> { rewardItems.add(item); reloadIt.run(); }));
        bEditIt.addActionListener(e -> {
            int r = tIt.getSelectedRow();
            if (r >= 0 && r < rewardItems.size()) {
                openRewardItemDialog(dlg, rewardItems.get(r), item -> { rewardItems.set(r, item); reloadIt.run(); });
            }
        });
        bDelIt.addActionListener(e -> {
            int r = tIt.getSelectedRow();
            if (r >= 0 && r < rewardItems.size()) { rewardItems.remove(r); reloadIt.run(); }
        });

        JPanel itCard = PanelTheme.card("Danh sách vật phẩm thưởng", PanelTheme.flowRight(bAddIt, bEditIt, bDelIt));
        itCard.add(PanelTheme.scroll(tIt), BorderLayout.CENTER);

        JButton bSave = PanelTheme.primaryBtn("Lưu Giftcode");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
            p.addProperty("code", tfCode.getText().trim());
            p.addProperty("count_left", PanelTheme.parseIntSafe(tfCount.getText(), 100));
            p.addProperty("expired", tfExpired.getText().trim());
            JsonArray arr = new JsonArray();
            for (JsonObject it : rewardItems) arr.add(it);
            p.add("items", arr);
            apiPost("giftcode_save", p, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(f, BorderLayout.NORTH);
        root.add(itCard, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openRewardItemDialog(JDialog owner, JsonObject existing, java.util.function.Consumer<JsonObject> onOk) {
        JDialog d = PanelTheme.createDialog(owner, "Vật phẩm thưởng Giftcode", 560, 420);
        JPanel r = new JPanel(new BorderLayout(0, 10));
        r.setBackground(PanelTheme.BG_APP);
        r.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfId = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "id", 457) : 457), 8);
        JLabel lblName = PanelTheme.mutedLabel(existing != null ? WebAdminCodec.getStr(existing, "name", "") : "Thỏi vàng");
        JButton bPick = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn Item..."));
        bPick.addActionListener(e -> PanelTheme.openItemPicker(d, "", ch -> {
            tfId.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", 0)));
            lblName.setText(WebAdminCodec.getStr(ch, "NAME", ""));
        }));
        JTextField tfQty = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "quantity", 1) : 1), 8);
        PanelTheme.OptionEditorPanel optEd = new PanelTheme.OptionEditorPanel(false);
        if (existing != null && existing.has("options") && existing.get("options").isJsonArray()) {
            optEd.setOptions(existing.getAsJsonArray("options"));
        }

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Item ID:", PanelTheme.flowLeft(tfId, bPick, lblName));
        PanelTheme.addFormRow(f, 1, "Số lượng:", tfQty);

        JButton bOk = PanelTheme.primaryBtn("Xác nhận");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> d.dispose());
        bOk.addActionListener(e -> {
            JsonObject obj = new JsonObject();
            obj.addProperty("id", PanelTheme.parseIntSafe(tfId.getText(), 0));
            obj.addProperty("name", lblName.getText());
            obj.addProperty("quantity", Math.max(1, PanelTheme.parseIntSafe(tfQty.getText(), 1)));
            obj.add("options", optEd.getOptionsJson());
            d.dispose();
            onOk.accept(obj);
        });

        r.add(f, BorderLayout.NORTH);
        r.add(optEd, BorderLayout.CENTER);
        r.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        d.add(r);
        d.setVisible(true);
    }
}
