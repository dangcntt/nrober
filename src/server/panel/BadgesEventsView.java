package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phân hệ 11 (Danh Hiệu - Badges) & Phân hệ 12 (Sự Kiện Live - Events).
 */
public final class BadgesEventsView {

    private BadgesEventsView() {
    }

    // =========================================================================
    // MODULE 11: DANH HIỆU (BADGES)
    // =========================================================================
    public static final class BadgesView extends PanelView {
        private final JTextField tfQ = PanelTheme.textField("", 20);
        private final DefaultTableModel model = PanelTheme.readOnlyModel("Icon", "ID", "Tên Danh Hiệu", "Effect ID", "Item Kích Hoạt", "Chỉ số Option");
        private final JTable table = PanelTheme.darkTable(model);
        private final List<JsonObject> rows = new ArrayList<>();

        public BadgesView() {
            JButton bSearch = PanelTheme.primaryBtn("Tìm");
            JButton bNew = PanelTheme.successBtn("+ Thêm Danh Hiệu");
            JButton bEdit = PanelTheme.primaryBtn("Sửa");
            JButton bDel = PanelTheme.dangerBtn("Xóa");

            JPanel tb = PanelTheme.card(null);
            JPanel bar = new JPanel(new BorderLayout(8, 0));
            bar.setOpaque(false);
            bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQ, bSearch), BorderLayout.WEST);
            bar.add(PanelTheme.flowRight(bNew, bEdit, bDel), BorderLayout.EAST);
            tb.add(bar, BorderLayout.CENTER);

            table.setRowHeight(32);
            PanelTheme.setColWidths(table, 44, 55, 190, 80, 170, 320);
            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        int r = table.getSelectedRow();
                        if (r >= 0 && r < rows.size()) openBadgeDialog(rows.get(r));
                    }
                }
            });

            bSearch.addActionListener(e -> refreshData());
            tfQ.addActionListener(e -> refreshData());
            bNew.addActionListener(e -> openBadgeDialog(null));
            bEdit.addActionListener(e -> {
                int r = table.getSelectedRow();
                if (r >= 0 && r < rows.size()) openBadgeDialog(rows.get(r));
                else toast("Chọn 1 danh hiệu trong bảng.", false);
            });
            bDel.addActionListener(e -> {
                int r = table.getSelectedRow();
                if (r < 0 || r >= rows.size()) return;
                int id = WebAdminCodec.getInt(rows.get(r), "id", 0);
                if (!PanelTheme.confirm(this, "Xóa Danh hiệu #" + id + "?")) return;
                JsonObject p = new JsonObject();
                p.addProperty("id", id);
                apiPost("badge_delete", p, res -> refreshData());
            });

            add(tb, BorderLayout.NORTH);
            add(PanelTheme.scroll(table), BorderLayout.CENTER);
        }

        @Override
        public void refreshData() {
            JsonObject q = new JsonObject();
            q.addProperty("q", tfQ.getText().trim());
            apiGet("badges_list", q, res -> {
                rows.clear();
                model.setRowCount(0);
                for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                    rows.add(r);
                    StringBuilder os = new StringBuilder();
                    if (r.has("options_parsed") && r.get("options_parsed").isJsonArray()) {
                        for (JsonObject o : PanelBackend.toList(r.getAsJsonArray("options_parsed"))) {
                            if (os.length() > 0) os.append(" | ");
                            os.append(WebAdminCodec.getStr(o, "label", ""));
                        }
                    }
                    int iid = WebAdminCodec.getInt(r, "idItem", -1);
                    model.addRow(new Object[]{
                            PanelBackend.loadIconById(WebAdminCodec.getInt(r, "icon_id", -1), 24),
                            "#" + WebAdminCodec.getInt(r, "id", 0),
                            WebAdminCodec.getStr(r, "NAME", ""),
                            WebAdminCodec.getInt(r, "idEffect", 0),
                            iid >= 0 ? (WebAdminCodec.getStr(r, "item_name", "Item #" + iid) + " (#" + iid + ")") : "—",
                            os.toString()
                    });
                }
            });
        }

        private void openBadgeDialog(JsonObject existing) {
            JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Thêm Danh Hiệu" : "Sửa Danh Hiệu #" + WebAdminCodec.getInt(existing, "id", 0), 580, 460);
            JPanel root = new JPanel(new BorderLayout(0, 10));
            root.setBackground(PanelTheme.BG_APP);
            root.setBorder(new EmptyBorder(12, 14, 12, 14));

            JTextField tfName = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "NAME", "") : "", 22);
            JTextField tfEff = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "idEffect", 0) : 0), 10);
            JTextField tfItem = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "idItem", -1) : -1), 8);
            JLabel lblIt = PanelTheme.mutedLabel(existing != null ? WebAdminCodec.getStr(existing, "item_name", "") : "");
            JButton bPick = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn Item..."));
            bPick.addActionListener(e -> PanelTheme.openItemPicker(dlg, "", ch -> {
                tfItem.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", -1)));
                lblIt.setText(WebAdminCodec.getStr(ch, "NAME", ""));
            }));

            PanelTheme.OptionEditorPanel optEd = new PanelTheme.OptionEditorPanel(false);
            if (existing != null && existing.has("options_parsed") && existing.get("options_parsed").isJsonArray()) {
                optEd.setOptions(existing.getAsJsonArray("options_parsed"));
            }

            JPanel f = PanelTheme.formGrid();
            PanelTheme.addFormRow(f, 0, "Tên Danh hiệu:", tfName);
            PanelTheme.addFormRow(f, 1, "Effect ID:", tfEff);
            PanelTheme.addFormRow(f, 2, "Item kích hoạt:", PanelTheme.flowLeft(tfItem, bPick, lblIt));

            JButton bSave = PanelTheme.primaryBtn("Lưu Danh Hiệu");
            JButton bCancel = PanelTheme.ghostBtn("Hủy");
            bCancel.addActionListener(e -> dlg.dispose());
            bSave.addActionListener(e -> {
                JsonObject p = new JsonObject();
                if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
                p.addProperty("NAME", tfName.getText().trim());
                p.addProperty("idEffect", PanelTheme.parseIntSafe(tfEff.getText(), 0));
                p.addProperty("idItem", PanelTheme.parseIntSafe(tfItem.getText(), -1));
                p.add("options", optEd.getOptionsJson());
                apiPost("badge_save", p, res -> { dlg.dispose(); refreshData(); });
            });

            root.add(f, BorderLayout.NORTH);
            root.add(optEd, BorderLayout.CENTER);
            root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
            dlg.add(root);
            dlg.setVisible(true);
        }
    }

    // =========================================================================
    // MODULE 12: SỰ KIỆN LIVE (EVENTS)
    // =========================================================================
    public static final class EventsView extends PanelView {
        private final Map<String, JCheckBox> toggles = new LinkedHashMap<>();
        private final JLabel lblPath = PanelTheme.mutedLabel("event_config.properties");
        private final DefaultTableModel mLogs = PanelTheme.readOnlyModel("Thời gian", "Quản trị viên", "Nội dung thay đổi");

        public EventsView() {
            JButton bSave = PanelTheme.primaryBtn("Lưu & Áp dụng ngay vào Runtime");
            JButton bAllOff = PanelTheme.dangerBtn("Tắt tất cả");

            JPanel grid = new JPanel(new GridLayout(0, 2, 10, 10));
            grid.setOpaque(false);
            for (Map.Entry<String, String[]> def : WebAdminCodec.eventDefinitions().entrySet()) {
                JPanel item = new JPanel(new BorderLayout(0, 4));
                item.setBackground(PanelTheme.BG_SURFACE_2);
                item.setBorder(new CompoundBorder(new LineBorder(PanelTheme.BORDER, 1), new EmptyBorder(10, 12, 10, 12)));

                JCheckBox cb = PanelTheme.checkBox(def.getValue()[0] + "  [" + def.getValue()[2] + "]", false);
                cb.setFont(PanelTheme.FONT_UI_BOLD);
                toggles.put(def.getKey(), cb);

                JLabel desc = PanelTheme.mutedLabel(def.getValue()[1]);
                item.add(cb, BorderLayout.NORTH);
                item.add(desc, BorderLayout.CENTER);
                grid.add(item);
            }

            bSave.addActionListener(e -> {
                JsonObject evs = new JsonObject();
                for (Map.Entry<String, JCheckBox> en : toggles.entrySet()) {
                    evs.addProperty(en.getKey(), en.getValue().isSelected());
                }
                JsonObject body = new JsonObject();
                body.add("events", evs);
                apiPost("events_save", body, this::applyResponse);
            });

            bAllOff.addActionListener(e -> {
                for (JCheckBox cb : toggles.values()) cb.setSelected(false);
            });

            JPanel topCard = PanelTheme.card("Bật / Tắt Sự Kiện Server (Đồng bộ trực tiếp EventManager + event_config.properties)",
                    PanelTheme.flowRight(bAllOff, bSave));
            topCard.add(grid, BorderLayout.CENTER);
            topCard.add(lblPath, BorderLayout.SOUTH);

            JTable tLogs = PanelTheme.darkTable(mLogs);
            PanelTheme.setColWidths(tLogs, 150, 130, 560);
            JPanel logCard = PanelTheme.card("Nhật ký bật / tắt sự kiện", null);
            logCard.add(PanelTheme.scroll(tLogs), BorderLayout.CENTER);

            add(topCard, BorderLayout.NORTH);
            add(logCard, BorderLayout.CENTER);
        }

        @Override
        public void refreshData() {
            apiGet("events_get", new JsonObject(), this::applyResponse);
        }

        private void applyResponse(JsonObject res) {
            if (res.has("config") && res.get("config").isJsonObject()) {
                JsonObject cfg = res.getAsJsonObject("config");
                lblPath.setText("File: " + WebAdminCodec.getStr(cfg, "path", "event_config.properties")
                        + "  |  Cập nhật: " + WebAdminCodec.getStr(cfg, "updated_at", "—"));
                if (cfg.has("events") && cfg.get("events").isJsonObject()) {
                    JsonObject evs = cfg.getAsJsonObject("events");
                    for (Map.Entry<String, JCheckBox> en : toggles.entrySet()) {
                        en.getValue().setSelected(WebAdminCodec.getBool(evs, en.getKey(), false));
                    }
                }
            }
            mLogs.setRowCount(0);
            for (JsonObject l : PanelBackend.toList(res.getAsJsonArray("logs"))) {
                mLogs.addRow(new Object[]{
                        WebAdminCodec.getStr(l, "time", ""),
                        WebAdminCodec.getStr(l, "admin", ""),
                        WebAdminCodec.getStr(l, "detail", "")
                });
            }
        }
    }
}
