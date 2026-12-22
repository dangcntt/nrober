package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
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
 * Phân hệ 14: Dữ Liệu Vật Phẩm (Item Template + Tạo hàng loạt, Part, Head Avatar, Head 2 Frames).
 */
public final class ItemsView extends PanelView {

    private final JTabbedPane tabs = PanelTheme.darkTabs();

    // Sub 1: Items
    private final JTextField tfItemQ = PanelTheme.textField("", 18);
    private final JTextField tfItemType = PanelTheme.textField("", 5);
    private final JComboBox<String> cbItemGender = PanelTheme.comboBox(new String[]{"Tất cả hệ", "0 - Trái Đất", "1 - Namec", "2 - Xayda", "3 - Tất cả"});
    private final DefaultTableModel mItems = PanelTheme.readOnlyModel("Icon", "ID", "Tên vật phẩm", "Type", "Hệ", "Icon ID", "Part", "Head/Body/Leg", "Mô tả");
    private final JTable tItems = PanelTheme.darkTable(mItems);
    private final JButton bItPrev = PanelTheme.smallBtn(PanelTheme.ghostBtn("← Trước"));
    private final JButton bItNext = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sau →"));
    private final JLabel lblItPage = PanelTheme.label("Trang 1 / 1");
    private final List<JsonObject> itemRows = new ArrayList<>();
    private int itPage = 1, itTotal = 0, itNextId = 1;

    // Sub 2: Part
    private final JTextField tfPartQ = PanelTheme.textField("", 16);
    private final DefaultTableModel mParts = PanelTheme.readOnlyModel("Part ID", "Type", "DATA JSON");
    private final JTable tParts = PanelTheme.darkTable(mParts);
    private final List<JsonObject> partRows = new ArrayList<>();
    private int partNextId = 1;

    // Sub 3: Head Avatar
    private final JTextField tfHeadQ = PanelTheme.textField("", 16);
    private final DefaultTableModel mHeads = PanelTheme.readOnlyModel("Ảnh", "Head ID", "Avatar Icon ID");
    private final JTable tHeads = PanelTheme.darkTable(mHeads);
    private final List<JsonObject> headRows = new ArrayList<>();

    // Sub 4: Head 2 Frames
    private final DefaultTableModel mFrames = PanelTheme.readOnlyModel("ID", "Frames Data");
    private final JTable tFrames = PanelTheme.darkTable(mFrames);
    private final List<JsonObject> frameRows = new ArrayList<>();

    public ItemsView() {
        // ---- Tab 1: Item Templates ----
        JPanel pItems = new JPanel(new BorderLayout(0, 8));
        pItems.setBackground(PanelTheme.BG_APP);
        pItems.setBorder(new EmptyBorder(8, 6, 6, 6));

        JButton bSearchIt = PanelTheme.primaryBtn("Tìm");
        JButton bNewIt = PanelTheme.successBtn("+ Tạo Item");
        JButton bBatchIt = PanelTheme.warnBtn("Tạo hàng loạt");
        JButton bEditIt = PanelTheme.primaryBtn("Sửa");
        JButton bDelIt = PanelTheme.dangerBtn("Xóa");

        JPanel bar1 = new JPanel(new BorderLayout(8, 0));
        bar1.setOpaque(false);
        bar1.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfItemQ, PanelTheme.label("Type:"), tfItemType, cbItemGender, bSearchIt), BorderLayout.WEST);
        bar1.add(PanelTheme.flowRight(bNewIt, bBatchIt, bEditIt, bDelIt), BorderLayout.EAST);
        JPanel tb1 = PanelTheme.card(null);
        tb1.add(bar1, BorderLayout.CENTER);

        tItems.setRowHeight(32);
        PanelTheme.setColWidths(tItems, 44, 55, 190, 50, 75, 62, 55, 105, 220);
        tItems.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int r = tItems.getSelectedRow();
                    if (r >= 0 && r < itemRows.size()) openItemDialog(itemRows.get(r));
                }
            }
        });

        bSearchIt.addActionListener(e -> { itPage = 1; loadItems(); });
        tfItemQ.addActionListener(e -> { itPage = 1; loadItems(); });
        bNewIt.addActionListener(e -> openItemDialog(null));
        bBatchIt.addActionListener(e -> openBatchDialog());
        bEditIt.addActionListener(e -> {
            int r = tItems.getSelectedRow();
            if (r >= 0 && r < itemRows.size()) openItemDialog(itemRows.get(r));
            else toast("Chọn 1 vật phẩm trong bảng.", false);
        });
        bDelIt.addActionListener(e -> {
            int r = tItems.getSelectedRow();
            if (r < 0 || r >= itemRows.size()) return;
            int id = WebAdminCodec.getInt(itemRows.get(r), "id", -1);
            if (!PanelTheme.confirm(this, "Xóa Item Template #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("item_delete", p, res -> loadItems());
        });
        bItPrev.addActionListener(e -> { if (itPage > 1) { itPage--; loadItems(); } });
        bItNext.addActionListener(e -> {
            int maxP = Math.max(1, (int) Math.ceil(itTotal / 30.0));
            if (itPage < maxP) { itPage++; loadItems(); }
        });

        pItems.add(tb1, BorderLayout.NORTH);
        pItems.add(PanelTheme.scroll(tItems), BorderLayout.CENTER);
        pItems.add(buildPaginationBar(bItPrev, lblItPage, bItNext), BorderLayout.SOUTH);
        tabs.addTab("Vật Phẩm (item_template)", pItems);

        // ---- Tab 2: Part ----
        JPanel pPart = new JPanel(new BorderLayout(0, 8));
        pPart.setBackground(PanelTheme.BG_APP);
        pPart.setBorder(new EmptyBorder(8, 6, 6, 6));
        JButton bSearchP = PanelTheme.primaryBtn("Tìm Part");
        JButton bNewP = PanelTheme.successBtn("+ Thêm Part");
        JButton bEditP = PanelTheme.ghostBtn("Sửa");
        JButton bDelP = PanelTheme.dangerBtn("Xóa");
        bSearchP.addActionListener(e -> loadParts());
        tfPartQ.addActionListener(e -> loadParts());
        bNewP.addActionListener(e -> openPartDialog(null));
        bEditP.addActionListener(e -> {
            int r = tParts.getSelectedRow();
            if (r >= 0 && r < partRows.size()) openPartDialog(partRows.get(r));
        });
        bDelP.addActionListener(e -> {
            int r = tParts.getSelectedRow();
            if (r < 0 || r >= partRows.size()) return;
            int id = WebAdminCodec.getInt(partRows.get(r), "id", -1);
            if (!PanelTheme.confirm(this, "Xóa Part #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("part_delete", p, res -> loadParts());
        });
        PanelTheme.setColWidths(tParts, 75, 65, 700);
        pPart.add(PanelTheme.flowLeft(PanelTheme.label("ID:"), tfPartQ, bSearchP, bNewP, bEditP, bDelP), BorderLayout.NORTH);
        pPart.add(PanelTheme.scroll(tParts), BorderLayout.CENTER);
        tabs.addTab("Part (Ngoại trang)", pPart);

        // ---- Tab 3: Head Avatar ----
        JPanel pHead = new JPanel(new BorderLayout(0, 8));
        pHead.setBackground(PanelTheme.BG_APP);
        pHead.setBorder(new EmptyBorder(8, 6, 6, 6));
        JButton bSearchH = PanelTheme.primaryBtn("Tìm");
        JButton bNewH = PanelTheme.successBtn("+ Lưu Head Avatar");
        JButton bDelH = PanelTheme.dangerBtn("Xóa");
        bSearchH.addActionListener(e -> loadHeads());
        tfHeadQ.addActionListener(e -> loadHeads());
        bNewH.addActionListener(e -> openHeadDialog(null));
        bDelH.addActionListener(e -> {
            int r = tHeads.getSelectedRow();
            if (r < 0 || r >= headRows.size()) return;
            int hid = WebAdminCodec.getInt(headRows.get(r), "head_id", -1);
            if (!PanelTheme.confirm(this, "Xóa Head Avatar #" + hid + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("head_id", hid);
            apiPost("head_delete", p, res -> loadHeads());
        });
        tHeads.setRowHeight(32);
        PanelTheme.setColWidths(tHeads, 48, 120, 140);
        pHead.add(PanelTheme.flowLeft(PanelTheme.label("Tìm Head/Avatar ID:"), tfHeadQ, bSearchH, bNewH, bDelH), BorderLayout.NORTH);
        pHead.add(PanelTheme.scroll(tHeads), BorderLayout.CENTER);
        tabs.addTab("Head Avatar", pHead);

        // ---- Tab 4: Head 2 Frames ----
        JPanel pFr = new JPanel(new BorderLayout(0, 8));
        pFr.setBackground(PanelTheme.BG_APP);
        pFr.setBorder(new EmptyBorder(8, 6, 6, 6));
        JButton bNewFr = PanelTheme.successBtn("+ Lưu Head 2 Frames");
        JButton bEditFr = PanelTheme.ghostBtn("Sửa");
        JButton bDelFr = PanelTheme.dangerBtn("Xóa");
        bNewFr.addActionListener(e -> openFrameDialog(null));
        bEditFr.addActionListener(e -> {
            int r = tFrames.getSelectedRow();
            if (r >= 0 && r < frameRows.size()) openFrameDialog(frameRows.get(r));
        });
        bDelFr.addActionListener(e -> {
            int r = tFrames.getSelectedRow();
            if (r < 0 || r >= frameRows.size()) return;
            int id = WebAdminCodec.getInt(frameRows.get(r), "id", -1);
            if (!PanelTheme.confirm(this, "Xóa Head 2 Frames #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("head_frame_delete", p, res -> loadFrames());
        });
        PanelTheme.setColWidths(tFrames, 80, 680);
        pFr.add(PanelTheme.flowLeft(bNewFr, bEditFr, bDelFr), BorderLayout.NORTH);
        pFr.add(PanelTheme.scroll(tFrames), BorderLayout.CENTER);
        tabs.addTab("Head 2 Frames", pFr);

        tabs.addChangeListener(e -> refreshData());
        add(tabs, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        switch (tabs.getSelectedIndex()) {
            case 0: loadItems(); break;
            case 1: loadParts(); break;
            case 2: loadHeads(); break;
            case 3: loadFrames(); break;
        }
    }

    private void loadItems() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfItemQ.getText().trim());
        q.addProperty("type", tfItemType.getText().trim());
        int gi = cbItemGender.getSelectedIndex();
        if (gi > 0) q.addProperty("gender", String.valueOf(gi - 1));
        q.addProperty("page", itPage);
        q.addProperty("per_page", 30);

        apiGet("items_list", q, res -> {
            itemRows.clear();
            mItems.setRowCount(0);
            itTotal = WebAdminCodec.getInt(res, "total", 0);
            itNextId = WebAdminCodec.getInt(res, "next_id", 1);
            int maxP = Math.max(1, (int) Math.ceil(itTotal / 30.0));
            lblItPage.setText("Trang " + itPage + " / " + maxP + " (" + PanelTheme.fmtNum(itTotal) + " vật phẩm)");
            bItPrev.setEnabled(itPage > 1);
            bItNext.setEnabled(itPage < maxP);

            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                itemRows.add(r);
                int ic = WebAdminCodec.getInt(r, "icon_id", -1);
                mItems.addRow(new Object[]{
                        PanelBackend.loadIconById(ic, 24),
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "NAME", ""),
                        WebAdminCodec.getInt(r, "TYPE", 0),
                        PanelTheme.planetName(WebAdminCodec.getInt(r, "gender", 3)),
                        ic,
                        WebAdminCodec.getInt(r, "part", -1),
                        WebAdminCodec.getInt(r, "head", -1) + "/" + WebAdminCodec.getInt(r, "body", -1) + "/" + WebAdminCodec.getInt(r, "leg", -1),
                        WebAdminCodec.getStr(r, "description", "")
                });
            }
        });
    }

    private void loadParts() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfPartQ.getText().trim());
        apiGet("parts_list", q, res -> {
            partRows.clear();
            mParts.setRowCount(0);
            partNextId = WebAdminCodec.getInt(res, "next_id", 1);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                partRows.add(r);
                mParts.addRow(new Object[]{"#" + WebAdminCodec.getInt(r, "id", 0), WebAdminCodec.getInt(r, "TYPE", 0), WebAdminCodec.getStr(r, "DATA", "")});
            }
        });
    }

    private void loadHeads() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfHeadQ.getText().trim());
        apiGet("heads_list", q, res -> {
            headRows.clear();
            mHeads.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                headRows.add(r);
                int av = WebAdminCodec.getInt(r, "avatar_id", -1);
                mHeads.addRow(new Object[]{PanelBackend.loadIconById(av, 24), WebAdminCodec.getInt(r, "head_id", 0), av});
            }
        });
    }

    private void loadFrames() {
        apiGet("head_frames_list", new JsonObject(), res -> {
            frameRows.clear();
            mFrames.setRowCount(0);
            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                frameRows.add(r);
                mFrames.addRow(new Object[]{"#" + WebAdminCodec.getInt(r, "id", 0), WebAdminCodec.getStr(r, "data", "")});
            }
        });
    }

    private void openItemDialog(JsonObject existing) {
        boolean isEdit = existing != null;
        JDialog dlg = PanelTheme.createDialog(this, isEdit ? "Sửa Item Template #" + WebAdminCodec.getInt(existing, "id", 0) : "Thêm Item Template Mới", 640, 470);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfId = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "id", 0) : itNextId), 8);
        if (isEdit) tfId.setEditable(false);
        JTextField tfName = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(existing, "NAME", "") : "", 18);
        JTextField tfType = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "TYPE", 27) : 27), 8);
        JTextField tfGender = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "gender", 3) : 3), 8);
        JTextField tfDesc = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(existing, "description", "") : "", 24);
        JTextField tfIcon = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "icon_id", 0) : 0), 8);
        JTextField tfPart = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "part", -1) : -1), 8);
        JTextField tfLevel = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "level", 0) : 0), 8);
        JTextField tfPower = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getLong(existing, "power_require", 0) : 0), 12);
        JTextField tfGold = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "gold", 0) : 0), 8);
        JTextField tfGem = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "gem", 0) : 0), 8);
        JTextField tfHead = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "head", -1) : -1), 8);
        JTextField tfBody = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "body", -1) : -1), 8);
        JTextField tfLeg = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "leg", -1) : -1), 8);
        JCheckBox chkUp = PanelTheme.checkBox("Xếp chồng (is_up_to_up)", isEdit && WebAdminCodec.getInt(existing, "is_up_to_up", 0) != 0);

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormPair(f, 0, "Item ID:", tfId, "Tên vật phẩm:", tfName);
        PanelTheme.addFormPair(f, 1, "Type:", tfType, "Gender (0/1/2/3):", tfGender);
        PanelTheme.addFormRow(f, 2, "Mô tả (tối đa 75 ký tự):", tfDesc);
        PanelTheme.addFormPair(f, 3, "Icon ID:", tfIcon, "Part ID:", tfPart);
        PanelTheme.addFormPair(f, 4, "Level:", tfLevel, "Sức mạnh yêu cầu:", tfPower);
        PanelTheme.addFormPair(f, 5, "Giá Vàng:", tfGold, "Giá Ngọc:", tfGem);
        PanelTheme.addFormPair(f, 6, "Head (-1=ko):", tfHead, "Body (-1=ko):", tfBody);
        PanelTheme.addFormPair(f, 7, "Leg (-1=ko):", tfLeg, "Tùy chọn:", chkUp);

        JButton bSave = PanelTheme.primaryBtn("Lưu Item Template");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject it = new JsonObject();
            it.addProperty("id", PanelTheme.parseIntSafe(tfId.getText(), -1));
            it.addProperty("NAME", tfName.getText().trim());
            it.addProperty("TYPE", PanelTheme.parseIntSafe(tfType.getText(), 0));
            it.addProperty("gender", PanelTheme.parseIntSafe(tfGender.getText(), 3));
            it.addProperty("description", tfDesc.getText().trim());
            it.addProperty("icon_id", PanelTheme.parseIntSafe(tfIcon.getText(), 0));
            it.addProperty("part", PanelTheme.parseIntSafe(tfPart.getText(), -1));
            it.addProperty("level", PanelTheme.parseIntSafe(tfLevel.getText(), 0));
            it.addProperty("power_require", PanelTheme.parseLongSafe(tfPower.getText(), 0L));
            it.addProperty("gold", PanelTheme.parseIntSafe(tfGold.getText(), 0));
            it.addProperty("gem", PanelTheme.parseIntSafe(tfGem.getText(), 0));
            it.addProperty("head", PanelTheme.parseIntSafe(tfHead.getText(), -1));
            it.addProperty("body", PanelTheme.parseIntSafe(tfBody.getText(), -1));
            it.addProperty("leg", PanelTheme.parseIntSafe(tfLeg.getText(), -1));
            it.addProperty("is_up_to_up", chkUp.isSelected());

            JsonObject body = new JsonObject();
            body.add("item", it);
            body.addProperty("is_edit", isEdit);
            apiPost("item_save", body, res -> { dlg.dispose(); loadItems(); });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openBatchDialog() {
        JDialog dlg = PanelTheme.createDialog(this, "Tạo Vật Phẩm Hàng Loạt", 480, 320);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfStartId = PanelTheme.textField(String.valueOf(itNextId), 8);
        JTextField tfCount = PanelTheme.textField("5", 8);
        JTextField tfPrefix = PanelTheme.textField("Vật phẩm mới", 18);
        JTextField tfType = PanelTheme.textField("27", 8);
        JTextField tfGender = PanelTheme.textField("3", 8);
        JTextField tfStartIcon = PanelTheme.textField("0", 8);
        JCheckBox chkInc = PanelTheme.checkBox("Tự động tăng Icon ID", false);
        JCheckBox chkUp = PanelTheme.checkBox("Xếp chồng (is_up_to_up)", true);

        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormPair(f, 0, "ID bắt đầu:", tfStartId, "Số lượng (1-100):", tfCount);
        PanelTheme.addFormRow(f, 1, "Tiền tố tên:", tfPrefix);
        PanelTheme.addFormPair(f, 2, "Type:", tfType, "Gender (0-3):", tfGender);
        PanelTheme.addFormRow(f, 3, "Icon ID bắt đầu:", tfStartIcon);
        PanelTheme.addFormRow(f, 4, "Tùy chọn:", PanelTheme.flowLeft(chkInc, chkUp));

        JButton bOk = PanelTheme.primaryBtn("Tạo hàng loạt");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("start_id", PanelTheme.parseIntSafe(tfStartId.getText(), itNextId));
            p.addProperty("count", PanelTheme.parseIntSafe(tfCount.getText(), 5));
            p.addProperty("name_prefix", tfPrefix.getText().trim());
            p.addProperty("TYPE", PanelTheme.parseIntSafe(tfType.getText(), 27));
            p.addProperty("gender", PanelTheme.parseIntSafe(tfGender.getText(), 3));
            p.addProperty("start_icon_id", PanelTheme.parseIntSafe(tfStartIcon.getText(), 0));
            p.addProperty("auto_inc_icon", chkInc.isSelected());
            p.addProperty("is_up_to_up", chkUp.isSelected());
            apiPost("item_batch_create", p, res -> { dlg.dispose(); loadItems(); });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openPartDialog(JsonObject existing) {
        boolean isEdit = existing != null;
        JDialog dlg = PanelTheme.createDialog(this, isEdit ? "Sửa Part #" + WebAdminCodec.getInt(existing, "id", 0) : "Thêm Part", 520, 300);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfId = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "id", 0) : partNextId), 8);
        JTextField tfType = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "TYPE", 0) : 0), 8);
        javax.swing.JTextArea taData = PanelTheme.textArea(isEdit ? WebAdminCodec.getStr(existing, "DATA", "[]") : "[]", 5, 36);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormPair(f, 0, "Part ID:", tfId, "Type (0 Head/1 Body/2 Leg):", tfType);

        JButton bSave = PanelTheme.primaryBtn("Lưu Part");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("id", PanelTheme.parseIntSafe(tfId.getText(), -1));
            p.addProperty("TYPE", PanelTheme.parseIntSafe(tfType.getText(), 0));
            p.addProperty("DATA", taData.getText().trim());
            p.addProperty("is_edit", isEdit);
            apiPost("part_save", p, res -> { dlg.dispose(); loadParts(); });
        });

        root.add(f, BorderLayout.NORTH);
        root.add(PanelTheme.scroll(taData), BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openHeadDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, "Lưu Head Avatar", 400, 200);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));
        JTextField tfHead = PanelTheme.textField(existing != null ? String.valueOf(WebAdminCodec.getInt(existing, "head_id", 0)) : "", 10);
        JTextField tfAv = PanelTheme.textField(existing != null ? String.valueOf(WebAdminCodec.getInt(existing, "avatar_id", 0)) : "", 10);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Head ID:", tfHead);
        PanelTheme.addFormRow(f, 1, "Avatar Icon ID:", tfAv);
        JButton bSave = PanelTheme.primaryBtn("Lưu");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("head_id", PanelTheme.parseIntSafe(tfHead.getText(), -1));
            p.addProperty("avatar_id", PanelTheme.parseIntSafe(tfAv.getText(), -1));
            apiPost("head_save", p, res -> { dlg.dispose(); loadHeads(); });
        });
        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openFrameDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, "Lưu Head 2 Frames", 440, 220);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));
        JTextField tfId = PanelTheme.textField(existing != null ? String.valueOf(WebAdminCodec.getInt(existing, "id", 0)) : "", 10);
        JTextField tfData = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "data", "[]") : "[100,101]", 22);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "ID:", tfId);
        PanelTheme.addFormRow(f, 1, "Data JSON (VD: [542,543]):", tfData);
        JButton bSave = PanelTheme.primaryBtn("Lưu");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("id", PanelTheme.parseIntSafe(tfId.getText(), -1));
            p.addProperty("data", tfData.getText().trim());
            apiPost("head_frame_save", p, res -> { dlg.dispose(); loadFrames(); });
        });
        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
