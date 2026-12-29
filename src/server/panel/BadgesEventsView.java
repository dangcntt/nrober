package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phân hệ 11 (Danh Hiệu - Badges) & Phân hệ 12 (Sự Kiện Live - Events, 22 cờ phân nhóm).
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
    // MODULE 12: SỰ KIỆN LIVE (EVENTS - 22 cờ phân nhóm)
    // =========================================================================
    public static final class EventsView extends PanelView {
        private static final java.util.Set<String> MAIN_SEASONAL_KEYS = new java.util.HashSet<>(java.util.Arrays.asList(
                "LUNNAR_NEW_YEAR", "INTERNATIONAL_WOMANS_DAY", "CHRISTMAS",
                "HALLOWEEN", "HUNG_VUONG", "TRUNG_THU",
                "SUMMER_EVENT", "VU_LAN_FOOD_EVENT", "VALENTINE_EVENT"
        ));
        private final Map<String, JCheckBox> toggles = new LinkedHashMap<>();
        private final Map<String, String> groupByKey = new LinkedHashMap<>();
        private final JLabel lblCount = PanelTheme.mutedLabel("Đang bật: 0 / 0");
        private final JLabel lblPath = PanelTheme.mutedLabel("event_config.properties");
        private final DefaultTableModel mLogs = PanelTheme.readOnlyModel("Thời gian", "Quản trị viên", "Nội dung thay đổi");

        public EventsView() {
            JButton bSave = PanelTheme.primaryBtn("Lưu & Áp dụng ngay");
            JButton bAdminLock = PanelTheme.ghostBtn("Chỉ Admin Test");
            JButton bPublicUnlock = PanelTheme.successBtn("Mở Tính Năng");
            JButton bAllOn = PanelTheme.ghostBtn("Bật tất cả");
            JButton bOffSeasonal = PanelTheme.ghostBtn("Tắt lễ hội");
            JButton bAllOff = PanelTheme.dangerBtn("Tắt tất cả");

            JPanel seasonalGrid = new JPanel(new GridLayout(0, 2, 10, 8));
            seasonalGrid.setOpaque(false);
            JPanel activityGrid = new JPanel(new GridLayout(0, 2, 10, 8));
            activityGrid.setOpaque(false);
            JPanel featureGrid = new JPanel(new GridLayout(0, 2, 10, 8));
            featureGrid.setOpaque(false);

            int seasonalCount = 0;
            int activityCount = 0;
            int featureCount = 0;
            for (Map.Entry<String, String[]> def : WebAdminCodec.eventDefinitions().entrySet()) {
                String key = def.getKey();
                String[] meta = def.getValue();
                String group = meta.length > 3 ? meta[3] : "SEASONAL";
                groupByKey.put(key, group);

                JPanel item = new JPanel(new BorderLayout(0, 4));
                item.setBackground(PanelTheme.BG_SURFACE_2);
                item.setBorder(new CompoundBorder(new LineBorder(PanelTheme.BORDER, 1), new EmptyBorder(8, 10, 8, 10)));

                JCheckBox cb = PanelTheme.checkBox(meta[0] + "  [" + meta[2] + "]", false);
                cb.setFont(PanelTheme.FONT_UI_BOLD);
                cb.addActionListener(ev -> {
                    if (cb.isSelected() && MAIN_SEASONAL_KEYS.contains(key)) {
                        for (String otherKey : MAIN_SEASONAL_KEYS) {
                            if (!otherKey.equals(key) && toggles.containsKey(otherKey)) {
                                toggles.get(otherKey).setSelected(false);
                            }
                        }
                    }
                    updateActiveCounter();
                });
                toggles.put(key, cb);

                JLabel desc = new JLabel("<html><body style='width:360px'>" + escapeHtml(meta[1]) + "</body></html>");
                desc.setFont(PanelTheme.FONT_SMALL);
                desc.setForeground(PanelTheme.TEXT_MUTED);

                item.add(cb, BorderLayout.NORTH);
                item.add(desc, BorderLayout.CENTER);
                if ("ACTIVITY".equals(group)) {
                    activityGrid.add(item);
                    activityCount++;
                } else if ("FEATURE".equals(group)) {
                    featureGrid.add(item);
                    featureCount++;
                } else {
                    seasonalGrid.add(item);
                    seasonalCount++;
                }
            }

            JPanel sections = new JPanel();
            sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
            sections.setOpaque(false);
            sections.setBorder(new EmptyBorder(4, 2, 6, 6));

            sections.add(sectionHeader("SỰ KIỆN LỄ HỘI & THEO MÙA (" + seasonalCount + ")"));
            sections.add(Box.createVerticalStrut(6));
            seasonalGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
            sections.add(seasonalGrid);
            sections.add(Box.createVerticalStrut(14));

            sections.add(sectionHeader("HOẠT ĐỘNG & SỰ KIỆN KHUNG GIỜ IN-GAME (" + activityCount + ")"));
            sections.add(Box.createVerticalStrut(6));
            activityGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
            sections.add(activityGrid);
            if (featureCount > 0) {
                sections.add(Box.createVerticalStrut(14));
                sections.add(sectionHeader("TÍNH NĂNG MỞ RỘNG — CẬP NHẬT TỪNG ĐỢT (" + featureCount + ")"));
                sections.add(Box.createVerticalStrut(6));
                featureGrid.setAlignmentX(Component.LEFT_ALIGNMENT);
                sections.add(featureGrid);
            }

            JPanel scrollWrap = new JPanel(new BorderLayout());
            scrollWrap.setBackground(PanelTheme.BG_SURFACE);
            scrollWrap.add(sections, BorderLayout.NORTH);

            JScrollPane eventScroll = PanelTheme.scroll(scrollWrap);
            eventScroll.setBorder(BorderFactory.createEmptyBorder());
            eventScroll.getVerticalScrollBar().setUnitIncrement(20);

            bSave.addActionListener(e -> {
                JsonObject evs = new JsonObject();
                for (Map.Entry<String, JCheckBox> en : toggles.entrySet()) {
                    evs.addProperty(en.getKey(), en.getValue().isSelected());
                }
                JsonObject body = new JsonObject();
                body.add("events", evs);
                apiPost("events_save", body, this::applyResponse);
            });

            bAdminLock.addActionListener(e -> {
                if (toggles.containsKey("FEATURE_NEW_FEATURES_ADMIN_ONLY")) {
                    toggles.get("FEATURE_NEW_FEATURES_ADMIN_ONLY").setSelected(true);
                }
                if (toggles.containsKey("FEATURE_NEW_MAPS_ADMIN_ONLY")) {
                    toggles.get("FEATURE_NEW_MAPS_ADMIN_ONLY").setSelected(true);
                }
                updateActiveCounter();
                bSave.doClick();
            });
            bPublicUnlock.addActionListener(e -> {
                if (toggles.containsKey("FEATURE_NEW_FEATURES_ADMIN_ONLY")) {
                    toggles.get("FEATURE_NEW_FEATURES_ADMIN_ONLY").setSelected(false);
                }
                if (toggles.containsKey("FEATURE_NEW_MAPS_ADMIN_ONLY")) {
                    toggles.get("FEATURE_NEW_MAPS_ADMIN_ONLY").setSelected(false);
                }
                updateActiveCounter();
                bSave.doClick();
            });
            bAllOn.addActionListener(e -> {
                String keepMain = null;
                for (String mk : MAIN_SEASONAL_KEYS) {
                    if (toggles.containsKey(mk) && toggles.get(mk).isSelected()) {
                        keepMain = mk;
                        break;
                    }
                }
                if (keepMain == null) keepMain = "TRUNG_THU";
                for (Map.Entry<String, JCheckBox> en : toggles.entrySet()) {
                    if (MAIN_SEASONAL_KEYS.contains(en.getKey())) {
                        en.getValue().setSelected(en.getKey().equals(keepMain));
                    } else if (!"FEATURE".equals(groupByKey.get(en.getKey()))) {
                        en.getValue().setSelected(true);
                    }
                }
                updateActiveCounter();
            });
            bOffSeasonal.addActionListener(e -> {
                for (Map.Entry<String, JCheckBox> en : toggles.entrySet()) {
                    if ("SEASONAL".equals(groupByKey.get(en.getKey()))) {
                        en.getValue().setSelected(false);
                    }
                }
                updateActiveCounter();
            });
            bAllOff.addActionListener(e -> {
                for (JCheckBox cb : toggles.values()) cb.setSelected(false);
                updateActiveCounter();
            });

            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            footer.setBorder(new EmptyBorder(6, 0, 0, 0));
            footer.add(lblPath, BorderLayout.WEST);
            footer.add(lblCount, BorderLayout.EAST);

            JPanel topCard = PanelTheme.card("Bật / Tắt Sự Kiện & Tính Năng (" + toggles.size() + " cờ — Live Runtime)",
                    PanelTheme.flowRight(bAdminLock, bPublicUnlock, bAllOn, bOffSeasonal, bAllOff, bSave));
            topCard.add(eventScroll, BorderLayout.CENTER);
            topCard.add(footer, BorderLayout.SOUTH);

            JTable tLogs = PanelTheme.darkTable(mLogs);
            PanelTheme.setColWidths(tLogs, 150, 120, 620);
            JPanel logCard = PanelTheme.card("Nhật ký bật / tắt sự kiện", null);
            logCard.add(PanelTheme.scroll(tLogs), BorderLayout.CENTER);
            logCard.setPreferredSize(new java.awt.Dimension(0, 165));

            add(topCard, BorderLayout.CENTER);
            add(logCard, BorderLayout.SOUTH);
            updateActiveCounter();
        }

        private static JPanel sectionHeader(String text) {
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel lbl = new JLabel(text);
            lbl.setFont(PanelTheme.FONT_UI_BOLD);
            lbl.setForeground(PanelTheme.PRIMARY);
            wrap.add(lbl, BorderLayout.WEST);
            return wrap;
        }

        private static String escapeHtml(String s) {
            if (s == null) return "";
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }

        private void updateActiveCounter() {
            int on = 0;
            for (JCheckBox cb : toggles.values()) {
                if (cb.isSelected()) on++;
            }
            lblCount.setText("Đang bật: " + on + " / " + toggles.size() + " sự kiện");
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
            updateActiveCounter();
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
