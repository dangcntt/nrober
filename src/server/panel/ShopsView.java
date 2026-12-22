package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JSplitPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 09: Cửa Hàng NPC Shop (Quản lý Shop, Tab cửa hàng, vật phẩm bày bán & Option, Reload nóng).
 */
public final class ShopsView extends PanelView {

    private final DefaultTableModel mShops = PanelTheme.readOnlyModel("NPC", "ID", "Tag Shop", "NPC", "Loại");
    private final JTable tShops = PanelTheme.darkTable(mShops);
    private final DefaultTableModel mTabs = PanelTheme.readOnlyModel("Tab ID", "Tên Tab");
    private final JTable tTabs = PanelTheme.darkTable(mTabs);
    private final DefaultTableModel mItems = PanelTheme.readOnlyModel("Icon", "ID", "Vật phẩm", "Giá bán", "Loại tiền", "Bán/Mới", "Chỉ số Option");
    private final JTable tItems = PanelTheme.darkTable(mItems);
    private final JTextField tfItemQ = PanelTheme.textField("", 16);

    private final List<JsonObject> shopRows = new ArrayList<>();
    private final List<JsonObject> allTabs = new ArrayList<>();
    private final List<JsonObject> filteredTabs = new ArrayList<>();
    private final List<JsonObject> itemRows = new ArrayList<>();
    private int selectedShopId = 0;
    private int selectedTabId = 0;

    public ShopsView() {
        // Left: Shops + Tabs
        tShops.setRowHeight(30);
        PanelTheme.setColWidths(tShops, 40, 48, 120, 120, 50);
        tShops.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int r = tShops.getSelectedRow();
            if (r >= 0 && r < shopRows.size()) {
                selectedShopId = WebAdminCodec.getInt(shopRows.get(r), "id", 0);
                reloadTabsForShop();
            }
        });

        tTabs.setRowHeight(28);
        PanelTheme.setColWidths(tTabs, 65, 220);
        tTabs.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int r = tTabs.getSelectedRow();
            if (r >= 0 && r < filteredTabs.size()) {
                selectedTabId = WebAdminCodec.getInt(filteredTabs.get(r), "id", 0);
                loadItems();
            }
        });

        JButton bNewShop = PanelTheme.smallBtn(PanelTheme.primaryBtn("+ Shop"));
        JButton bEditShop = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sửa"));
        JButton bDelShop = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa"));
        bNewShop.addActionListener(e -> openShopDialog(null));
        bEditShop.addActionListener(e -> {
            int r = tShops.getSelectedRow();
            if (r >= 0 && r < shopRows.size()) openShopDialog(shopRows.get(r));
        });
        bDelShop.addActionListener(e -> {
            int r = tShops.getSelectedRow();
            if (r < 0 || r >= shopRows.size()) return;
            int id = WebAdminCodec.getInt(shopRows.get(r), "id", 0);
            if (!PanelTheme.confirm(this, "Xóa NPC Shop #" + id + " và các Tab/Item bên trong?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("shop_delete", p, res -> refreshData());
        });

        JButton bNewTab = PanelTheme.smallBtn(PanelTheme.primaryBtn("+ Tab"));
        JButton bEditTab = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sửa"));
        JButton bDelTab = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa"));
        bNewTab.addActionListener(e -> {
            if (selectedShopId <= 0) { toast("Hãy chọn 1 Shop trước.", false); return; }
            openTabDialog(null);
        });
        bEditTab.addActionListener(e -> {
            int r = tTabs.getSelectedRow();
            if (r >= 0 && r < filteredTabs.size()) openTabDialog(filteredTabs.get(r));
        });
        bDelTab.addActionListener(e -> {
            int r = tTabs.getSelectedRow();
            if (r < 0 || r >= filteredTabs.size()) return;
            int id = WebAdminCodec.getInt(filteredTabs.get(r), "id", 0);
            if (!PanelTheme.confirm(this, "Xóa Tab #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("tab_shop_delete", p, res -> refreshData());
        });

        JPanel shopCard = PanelTheme.card("Danh sách NPC Shop", PanelTheme.flowRight(bNewShop, bEditShop, bDelShop));
        shopCard.add(PanelTheme.scroll(tShops), BorderLayout.CENTER);
        JPanel tabCard = PanelTheme.card("Tab của Shop đang chọn", PanelTheme.flowRight(bNewTab, bEditTab, bDelTab));
        tabCard.add(PanelTheme.scroll(tTabs), BorderLayout.CENTER);

        JSplitPane leftSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, shopCard, tabCard);
        leftSplit.setDividerLocation(340);
        leftSplit.setDividerSize(5);
        leftSplit.setBackground(PanelTheme.BG_APP);
        leftSplit.setPreferredSize(new Dimension(370, 500));

        // Right: Items in Tab
        JButton bSearchIt = PanelTheme.smallBtn(PanelTheme.ghostBtn("Lọc"));
        JButton bNewIt = PanelTheme.smallBtn(PanelTheme.successBtn("+ Thêm vật phẩm"));
        JButton bEditIt = PanelTheme.smallBtn(PanelTheme.primaryBtn("Sửa"));
        JButton bDelIt = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa"));
        JButton bReloadRuntime = PanelTheme.smallBtn(PanelTheme.warnBtn("Reload Shop Live"));

        bSearchIt.addActionListener(e -> loadItems());
        tfItemQ.addActionListener(e -> loadItems());
        bNewIt.addActionListener(e -> {
            if (selectedTabId <= 0) { toast("Hãy chọn 1 Tab trước khi thêm vật phẩm.", false); return; }
            openItemShopDialog(null);
        });
        bEditIt.addActionListener(e -> {
            int r = tItems.getSelectedRow();
            if (r >= 0 && r < itemRows.size()) openItemShopDialog(itemRows.get(r));
        });
        bDelIt.addActionListener(e -> {
            int r = tItems.getSelectedRow();
            if (r < 0 || r >= itemRows.size()) return;
            int id = WebAdminCodec.getInt(itemRows.get(r), "id", 0);
            if (!PanelTheme.confirm(this, "Xóa vật phẩm bán #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("item_shop_delete", p, res -> loadItems());
        });
        bReloadRuntime.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "reload_shop");
            apiPost("server_runtime_action", p, null);
        });

        tItems.setRowHeight(32);
        PanelTheme.setColWidths(tItems, 44, 52, 185, 85, 80, 75, 250);
        tItems.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int r = tItems.getSelectedRow();
                    if (r >= 0 && r < itemRows.size()) openItemShopDialog(itemRows.get(r));
                }
            }
        });

        JPanel rightCard = PanelTheme.card("Vật phẩm bày bán trong Tab",
                PanelTheme.flowRight(tfItemQ, bSearchIt, bNewIt, bEditIt, bDelIt, bReloadRuntime));
        rightCard.add(PanelTheme.scroll(tItems), BorderLayout.CENTER);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftSplit, rightCard);
        mainSplit.setDividerLocation(380);
        mainSplit.setDividerSize(6);
        mainSplit.setBackground(PanelTheme.BG_APP);
        add(mainSplit, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        apiGet("shops_tree", new JsonObject(), res -> {
            shopRows.clear();
            allTabs.clear();
            mShops.setRowCount(0);
            shopRows.addAll(PanelBackend.toList(res.getAsJsonArray("shops")));
            allTabs.addAll(PanelBackend.toList(res.getAsJsonArray("tabs")));

            for (JsonObject s : shopRows) {
                int npcId = WebAdminCodec.getInt(s, "npc_id", -1);
                int av = WebAdminCodec.getInt(s, "npc_avatar", -1);
                int hd = WebAdminCodec.getInt(s, "npc_head", -1);
                mShops.addRow(new Object[]{
                        PanelBackend.loadIconByNpc(npcId, av, hd, 24),
                        "#" + WebAdminCodec.getInt(s, "id", 0),
                        WebAdminCodec.getStr(s, "tag_name", ""),
                        WebAdminCodec.getStr(s, "npc_name", "NPC #" + npcId),
                        WebAdminCodec.getInt(s, "type_shop", 0)
                });
            }
            if (!shopRows.isEmpty()) {
                int selectIdx = 0;
                for (int i = 0; i < shopRows.size(); i++) {
                    if (WebAdminCodec.getInt(shopRows.get(i), "id", 0) == selectedShopId) {
                        selectIdx = i;
                        break;
                    }
                }
                tShops.setRowSelectionInterval(selectIdx, selectIdx);
            } else {
                reloadTabsForShop();
            }
        });
    }

    private void reloadTabsForShop() {
        filteredTabs.clear();
        mTabs.setRowCount(0);
        for (JsonObject t : allTabs) {
            if (WebAdminCodec.getInt(t, "shop_id", 0) == selectedShopId) {
                filteredTabs.add(t);
                mTabs.addRow(new Object[]{"#" + WebAdminCodec.getInt(t, "id", 0), WebAdminCodec.getStr(t, "NAME", "")});
            }
        }
        if (!filteredTabs.isEmpty()) {
            int idx = 0;
            for (int i = 0; i < filteredTabs.size(); i++) {
                if (WebAdminCodec.getInt(filteredTabs.get(i), "id", 0) == selectedTabId) {
                    idx = i;
                    break;
                }
            }
            tTabs.setRowSelectionInterval(idx, idx);
        } else {
            selectedTabId = 0;
            itemRows.clear();
            mItems.setRowCount(0);
        }
    }

    private void loadItems() {
        JsonObject q = new JsonObject();
        if (selectedTabId > 0) q.addProperty("tab_id", selectedTabId);
        q.addProperty("q", tfItemQ.getText().trim());
        apiGet("item_shop_list", q, res -> {
            itemRows.clear();
            mItems.setRowCount(0);
            for (JsonObject it : PanelBackend.toList(res.getAsJsonArray("items"))) {
                itemRows.add(it);
                int typeSell = WebAdminCodec.getInt(it, "type_sell", 0);
                String cur = typeSell == 0 ? "Vàng" : (typeSell == 1 ? "Ngọc xanh" : (typeSell == 2 ? "Item Spec" : "Hồng ngọc"));
                StringBuilder optSb = new StringBuilder();
                if (it.has("options") && it.get("options").isJsonArray()) {
                    for (JsonObject o : PanelBackend.toList(it.getAsJsonArray("options"))) {
                        if (optSb.length() > 0) optSb.append(" | ");
                        optSb.append(WebAdminCodec.getStr(o, "label", ""));
                    }
                }
                mItems.addRow(new Object[]{
                        PanelBackend.loadIconById(WebAdminCodec.getInt(it, "icon_id", -1), 24),
                        "#" + WebAdminCodec.getInt(it, "id", 0),
                        WebAdminCodec.getStr(it, "item_name", "Item #" + WebAdminCodec.getInt(it, "temp_id", 0)) + " (#" + WebAdminCodec.getInt(it, "temp_id", 0) + ")",
                        PanelTheme.fmtNum(WebAdminCodec.getInt(it, "cost", 0)),
                        cur,
                        (WebAdminCodec.getInt(it, "is_sell", 1) != 0 ? "Bán" : "Ẩn") + (WebAdminCodec.getInt(it, "is_new", 0) != 0 ? "/Mới" : ""),
                        optSb.toString()
                });
            }
        });
    }

    private void openShopDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Thêm NPC Shop" : "Sửa NPC Shop #" + WebAdminCodec.getInt(existing, "id", 0), 440, 240);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfNpc = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "npc_id", 0) : 0), 10);
        JTextField tfTag = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "tag_name", "") : "", 18);
        JTextField tfType = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "type_shop", 0) : 0), 10);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "NPC ID:", tfNpc);
        PanelTheme.addFormRow(f, 1, "Tag Name (mã shop):", tfTag);
        PanelTheme.addFormRow(f, 2, "Type Shop (0/1/2/3/4):", tfType);

        JButton bOk = PanelTheme.primaryBtn("Lưu Shop");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            JsonObject p = new JsonObject();
            if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
            p.addProperty("npc_id", PanelTheme.parseIntSafe(tfNpc.getText(), 0));
            p.addProperty("tag_name", tfTag.getText().trim());
            p.addProperty("type_shop", PanelTheme.parseIntSafe(tfType.getText(), 0));
            apiPost("shop_save", p, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openTabDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Thêm Tab Cửa Hàng" : "Sửa Tab #" + WebAdminCodec.getInt(existing, "id", 0), 420, 190);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfName = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "NAME", "") : "", 20);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Tên Tab (dùng <> để xuống dòng):", tfName);

        JButton bOk = PanelTheme.primaryBtn("Lưu Tab");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            JsonObject p = new JsonObject();
            if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
            p.addProperty("shop_id", selectedShopId);
            p.addProperty("NAME", tfName.getText().trim());
            apiPost("tab_shop_save", p, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openItemShopDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Thêm vật phẩm vào Shop" : "Sửa Item Shop #" + WebAdminCodec.getInt(existing, "id", 0), 620, 500);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfTempId = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "temp_id", 0) : 0), 8);
        JLabel lblName = PanelTheme.mutedLabel(existing != null ? WebAdminCodec.getStr(existing, "item_name", "") : "");
        JButton bPick = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn Item..."));
        bPick.addActionListener(e -> PanelTheme.openItemPicker(dlg, "", ch -> {
            tfTempId.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", 0)));
            lblName.setText(WebAdminCodec.getStr(ch, "NAME", ""));
        }));

        JTextField tfCost = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "cost", 100) : 100), 10);
        JComboBox<String> cbTypeSell = PanelTheme.comboBox(new String[]{"0 - Vàng", "1 - Ngọc Xanh", "2 - Vật phẩm đổi (Spec)", "3 - Hồng Ngọc"});
        cbTypeSell.setSelectedIndex(Math.max(0, Math.min(3, existing != null ? WebAdminCodec.getInt(existing, "type_sell", 0) : 0)));
        JTextField tfIconSpec = PanelTheme.textField(String.valueOf(existing != null ? WebAdminCodec.getInt(existing, "icon_spec", 0) : 0), 8);
        JCheckBox chkSell = PanelTheme.checkBox("Đang bán (is_sell)", existing == null || WebAdminCodec.getInt(existing, "is_sell", 1) != 0);
        JCheckBox chkNew = PanelTheme.checkBox("Gắn nhãn MỚI (is_new)", existing == null || WebAdminCodec.getInt(existing, "is_new", 1) != 0);

        PanelTheme.OptionEditorPanel optEd = new PanelTheme.OptionEditorPanel(false);
        if (existing != null && existing.has("options") && existing.get("options").isJsonArray()) {
            optEd.setOptions(existing.getAsJsonArray("options"));
        }

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Vật phẩm (temp_id):", PanelTheme.flowLeft(tfTempId, bPick, lblName));
        PanelTheme.addFormPair(f, 1, "Giá bán:", tfCost, "Loại tiền:", cbTypeSell);
        PanelTheme.addFormPair(f, 2, "Icon Spec (nếu đổi đồ):", tfIconSpec, "Trạng thái:", PanelTheme.flowLeft(chkSell, chkNew));

        JButton bSave = PanelTheme.primaryBtn("Lưu Item Shop");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
            p.addProperty("tab_id", existing != null ? WebAdminCodec.getInt(existing, "tab_id", selectedTabId) : selectedTabId);
            p.addProperty("temp_id", PanelTheme.parseIntSafe(tfTempId.getText(), -1));
            p.addProperty("cost", PanelTheme.parseIntSafe(tfCost.getText(), 0));
            p.addProperty("type_sell", cbTypeSell.getSelectedIndex());
            p.addProperty("icon_spec", PanelTheme.parseIntSafe(tfIconSpec.getText(), 0));
            p.addProperty("is_sell", chkSell.isSelected());
            p.addProperty("is_new", chkNew.isSelected());
            p.add("options", optEd.getOptionsJson());
            apiPost("item_shop_save", p, res -> { dlg.dispose(); loadItems(); });
        });

        root.add(f, BorderLayout.NORTH);
        root.add(optEd, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
