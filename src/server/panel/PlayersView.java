package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Phân hệ 03: Danh Sách Người Chơi (Chỉnh sửa hồ sơ đầy đủ, hành trang/rương/trang bị, đệ tử, nhiệm vụ, danh hiệu, Buff & Thu hồi vật phẩm toàn server).
 */
public final class PlayersView extends PanelView {

    private final JTextField tfQuery = PanelTheme.textField("", 20);
    private final JComboBox<String> cbGender = PanelTheme.comboBox(new String[]{"Tất cả hành tinh", "Trái Đất (0)", "Namec (1)", "Xayda (2)"});
    private final DefaultTableModel model = PanelTheme.readOnlyModel(
            "Head", "ID", "Nhân vật", "Tài khoản", "Hành tinh", "Sức mạnh", "Vàng", "Ngọc / H.Ngọc", "Trạng thái"
    );
    private final JTable table = PanelTheme.darkTable(model);
    private final JButton btnPrev = PanelTheme.smallBtn(PanelTheme.ghostBtn("← Trước"));
    private final JButton btnNext = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sau →"));
    private final JLabel lblPage = PanelTheme.label("Trang 1 / 1");

    private final List<JsonObject> rows = new ArrayList<>();
    private int page = 1;
    private int total = 0;
    private static final int PER_PAGE = 25;

    public PlayersView() {
        JButton bSearch = PanelTheme.primaryBtn("Tìm");
        JButton bEdit = PanelTheme.primaryBtn("Hồ sơ chi tiết");
        JButton bAssets = PanelTheme.ghostBtn("Vàng / Ngọc");
        JButton bBuff = PanelTheme.successBtn("Buff Vật Phẩm");
        JButton bRevoke = PanelTheme.warnBtn("Quét & Thu hồi Đồ");
        JButton bKick = PanelTheme.dangerBtn("Kick Online");

        JPanel toolbar = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQuery, cbGender, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bEdit, bAssets, bBuff, bRevoke, bKick), BorderLayout.EAST);
        toolbar.add(bar, BorderLayout.CENTER);

        table.setRowHeight(32);
        PanelTheme.setColWidths(table, 44, 60, 150, 120, 85, 115, 115, 115, 90);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openSelectedPlayer();
            }
        });

        bSearch.addActionListener(e -> { page = 1; refreshData(); });
        tfQuery.addActionListener(e -> { page = 1; refreshData(); });
        cbGender.addActionListener(e -> { page = 1; refreshData(); });
        bEdit.addActionListener(e -> openSelectedPlayer());
        bAssets.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 nhân vật trong bảng.", false); return; }
            openQuickAssetsDialog(sel);
        });
        bBuff.addActionListener(e -> {
            JsonObject sel = selectedRow();
            openBuffDialog(sel != null ? WebAdminCodec.getStr(sel, "name", "") : "");
        });
        bRevoke.addActionListener(e -> openScanRevokeDialog());
        bKick.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 nhân vật trong bảng.", false); return; }
            int id = WebAdminCodec.getInt(sel, "id", 0);
            String name = WebAdminCodec.getStr(sel, "name", "");
            if (PanelTheme.confirm(this, "Kick nhân vật '" + name + "' (#" + id + ") khỏi máy chủ?")) {
                JsonObject p = new JsonObject();
                p.addProperty("id", id);
                apiPost("player_kick", p, res -> refreshData());
            }
        });

        btnPrev.addActionListener(e -> { if (page > 1) { page--; refreshData(); } });
        btnNext.addActionListener(e -> {
            int maxP = Math.max(1, (int) Math.ceil(total / (double) PER_PAGE));
            if (page < maxP) { page++; refreshData(); }
        });

        add(toolbar, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
        add(buildPaginationBar(btnPrev, lblPage, btnNext), BorderLayout.SOUTH);
    }

    private JsonObject selectedRow() {
        int r = table.getSelectedRow();
        return (r >= 0 && r < rows.size()) ? rows.get(r) : null;
    }

    private void openSelectedPlayer() {
        JsonObject sel = selectedRow();
        if (sel == null) {
            toast("Hãy chọn 1 nhân vật trong bảng.", false);
            return;
        }
        JsonObject q = new JsonObject();
        q.addProperty("id", WebAdminCodec.getInt(sel, "id", 0));
        apiGet("player_get", q, res -> {
            if (res.has("player") && res.get("player").isJsonObject()) {
                openPlayerEditorDialog(res.getAsJsonObject("player"));
            }
        });
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        int gi = cbGender.getSelectedIndex();
        if (gi > 0) q.addProperty("gender", String.valueOf(gi - 1));
        q.addProperty("page", page);
        q.addProperty("per_page", PER_PAGE);

        PanelBackend.callAsyncPrepared("GET", "players_list", q, res -> {
            int totalCount = WebAdminCodec.getInt(res, "total", 0);
            List<JsonObject> fetched = PanelBackend.toList(res.getAsJsonArray("rows"));
            List<Object[]> tableRows = new ArrayList<>(fetched.size());
            for (JsonObject r : fetched) {
                int head = WebAdminCodec.getInt(r, "head", 0);
                boolean online = WebAdminCodec.getBool(r, "is_online", false);
                tableRows.add(new Object[]{
                        PanelBackend.loadIconByHead(head, 24),
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "name", ""),
                        WebAdminCodec.getStr(r, "username", ""),
                        PanelTheme.planetName(WebAdminCodec.getInt(r, "gender", 0)),
                        PanelTheme.fmtPower(WebAdminCodec.getLong(r, "power", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "gold", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "gem", 0)) + " / " + PanelTheme.fmtNum(WebAdminCodec.getLong(r, "ruby", 0)),
                        online ? "ONLINE" : "Offline"
                });
            }
            return new Object[]{totalCount, fetched, tableRows};
        }, prepared -> {
            rows.clear();
            model.setRowCount(0);
            total = (Integer) prepared[0];
            int maxP = Math.max(1, (int) Math.ceil(total / (double) PER_PAGE));
            lblPage.setText("Trang " + page + " / " + maxP + " (" + PanelTheme.fmtNum(total) + " nhân vật)");
            btnPrev.setEnabled(page > 1);
            btnNext.setEnabled(page < maxP);

            @SuppressWarnings("unchecked")
            List<JsonObject> fetched = (List<JsonObject>) prepared[1];
            @SuppressWarnings("unchecked")
            List<Object[]> tableRows = (List<Object[]>) prepared[2];
            rows.addAll(fetched);
            for (Object[] tr : tableRows) {
                model.addRow(tr);
            }
        }, err -> toast(err, false));
    }

    private void openQuickAssetsDialog(JsonObject r) {
        int id = WebAdminCodec.getInt(r, "id", 0);
        String name = WebAdminCodec.getStr(r, "name", "");
        JDialog dlg = PanelTheme.createDialog(this, "Sửa nhanh tài sản: " + name + " (#" + id + ")", 430, 240);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfGold = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(r, "gold", 0)), 16);
        JTextField tfGem = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(r, "gem", 0)), 16);
        JTextField tfRuby = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(r, "ruby", 0)), 16);
        JPanel form = PanelTheme.formGrid();
        PanelTheme.addFormRow(form, 0, "Vàng (Gold):", tfGold);
        PanelTheme.addFormRow(form, 1, "Ngọc Xanh (Gem):", tfGem);
        PanelTheme.addFormRow(form, 2, "Hồng Ngọc (Ruby):", tfRuby);

        JButton btnOk = PanelTheme.primaryBtn("Lưu tài sản");
        JButton btnCancel = PanelTheme.ghostBtn("Hủy");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnOk.addActionListener(e -> {
            Long gold = PanelTheme.tryParseLong(tfGold.getText());
            if (gold == null || gold < 0) {
                PanelTheme.alertError(dlg, "Giá trị Vàng (Gold) không hợp lệ hoặc vượt giới hạn.");
                tfGold.requestFocusInWindow();
                return;
            }
            Integer gem = PanelTheme.tryParseInt(tfGem.getText());
            if (gem == null || gem < 0) {
                PanelTheme.alertError(dlg, "Giá trị Ngọc Xanh (Gem) không hợp lệ hoặc vượt giới hạn.");
                tfGem.requestFocusInWindow();
                return;
            }
            Integer ruby = PanelTheme.tryParseInt(tfRuby.getText());
            if (ruby == null || ruby < 0) {
                PanelTheme.alertError(dlg, "Giá trị Hồng Ngọc (Ruby) không hợp lệ hoặc vượt giới hạn.");
                tfRuby.requestFocusInWindow();
                return;
            }
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            p.addProperty("gold", gold);
            p.addProperty("gem", gem);
            p.addProperty("ruby", ruby);
            apiPost("player_quick_assets", p, res -> {
                dlg.dispose();
                refreshData();
            });
        });
        root.add(form, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(btnCancel, btnOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openBuffDialog(String defaultTarget) {
        JDialog dlg = PanelTheme.createDialog(this, "Buff Vật Phẩm trực tiếp cho Người Chơi", 620, 480);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfTarget = PanelTheme.textField(defaultTarget, 18);
        JTextField tfItemId = PanelTheme.textField("457", 8);
        JLabel lblItemName = PanelTheme.mutedLabel("(Thỏi vàng #457)");
        JButton btnPickItem = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn Item..."));
        JTextField tfQty = PanelTheme.textField("1", 8);
        JComboBox<String> cbDest = PanelTheme.comboBox(new String[]{"Hành trang (bag)", "Rương đồ (box)"});
        PanelTheme.OptionEditorPanel optEditor = new PanelTheme.OptionEditorPanel(false);

        btnPickItem.addActionListener(e -> PanelTheme.openItemPicker(dlg, "", chosen -> {
            int iid = WebAdminCodec.getInt(chosen, "id", 0);
            tfItemId.setText(String.valueOf(iid));
            lblItemName.setText(WebAdminCodec.getStr(chosen, "NAME", "") + " (#" + iid + ")");
        }));

        JPanel form = PanelTheme.formGrid();
        PanelTheme.addFormRow(form, 0, "Tên nhân vật / ID:", tfTarget);
        PanelTheme.addFormRow(form, 1, "Item ID:", PanelTheme.flowLeft(tfItemId, btnPickItem, lblItemName));
        PanelTheme.addFormPair(form, 2, "Số lượng:", tfQty, "Nơi nhận:", cbDest);

        JPanel optWrap = PanelTheme.card("Chỉ số Option đính kèm (để trống = Option mặc định)", null);
        optWrap.add(optEditor, BorderLayout.CENTER);

        JButton btnSend = PanelTheme.successBtn("Buff vật phẩm ngay");
        JButton btnCancel = PanelTheme.ghostBtn("Đóng");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSend.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("target", tfTarget.getText().trim());
            p.addProperty("item_id", PanelTheme.parseIntSafe(tfItemId.getText(), -1));
            p.addProperty("quantity", Math.max(1, PanelTheme.parseIntSafe(tfQty.getText(), 1)));
            p.addProperty("target_bag", cbDest.getSelectedIndex() == 1 ? "box" : "bag");
            p.add("options", optEditor.getOptionsJson());
            apiPost("player_buff_item", p, res -> {
                dlg.dispose();
                refreshData();
            });
        });

        root.add(form, BorderLayout.NORTH);
        root.add(optWrap, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(btnCancel, btnSend), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openScanRevokeDialog() {
        JDialog dlg = PanelTheme.createDialog(this, "Quét & Thu Hồi Vật Phẩm Toàn Server", 740, 520);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfItemId = PanelTheme.textField("", 8);
        JButton bPick = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn Item..."));
        JButton bScan = PanelTheme.primaryBtn("Quét toàn server");
        JCheckBox chkBody = PanelTheme.checkBox("Trang bị", true);
        JCheckBox chkBag = PanelTheme.checkBox("Hành trang", true);
        JCheckBox chkBox = PanelTheme.checkBox("Rương", true);
        JLabel lblSummary = PanelTheme.mutedLabel("Nhập ID vật phẩm rồi bấm Quét.");

        bPick.addActionListener(e -> PanelTheme.openItemPicker(dlg, "", ch -> tfItemId.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", 0)))));

        DefaultTableModel mScan = PanelTheme.readOnlyModel("Player ID", "Nhân vật", "Tài khoản", "Online", "Trang bị", "Hành trang", "Rương", "Tổng SL");
        JTable tScan = PanelTheme.darkTable(mScan);
        List<JsonObject> matches = new ArrayList<>();

        Runnable doScan = () -> {
            int iid = PanelTheme.parseIntSafe(tfItemId.getText(), -1);
            if (iid < 0) { toast("Nhập Item ID hợp lệ.", false); return; }
            JsonObject q = new JsonObject();
            q.addProperty("item_id", iid);
            apiGet("server_scan_item", q, res -> {
                matches.clear();
                mScan.setRowCount(0);
                int grand = WebAdminCodec.getInt(res, "grand_total", 0);
                int cnt = WebAdminCodec.getInt(res, "players_count", 0);
                lblSummary.setText("Tìm thấy tổng " + PanelTheme.fmtNum(grand) + " vật phẩm trên " + cnt + " nhân vật.");
                for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("matches"))) {
                    matches.add(r);
                    mScan.addRow(new Object[]{
                            "#" + WebAdminCodec.getInt(r, "player_id", 0),
                            WebAdminCodec.getStr(r, "name", ""),
                            WebAdminCodec.getStr(r, "username", ""),
                            WebAdminCodec.getBool(r, "is_online", false) ? "ONLINE" : "Off",
                            WebAdminCodec.getInt(r, "in_body", 0),
                            WebAdminCodec.getInt(r, "in_bag", 0),
                            WebAdminCodec.getInt(r, "in_box", 0),
                            WebAdminCodec.getInt(r, "total", 0)
                    });
                }
            });
        };
        bScan.addActionListener(e -> doScan.run());

        JButton bRevokeSel = PanelTheme.warnBtn("Thu hồi người đang chọn");
        JButton bRevokeAll = PanelTheme.dangerBtn("THU HỒI TOÀN SERVER");
        JButton bClose = PanelTheme.ghostBtn("Đóng");
        bClose.addActionListener(e -> dlg.dispose());

        bRevokeSel.addActionListener(e -> {
            int r = tScan.getSelectedRow();
            if (r < 0 || r >= matches.size()) { toast("Chọn 1 nhân vật trong danh sách.", false); return; }
            int pid = WebAdminCodec.getInt(matches.get(r), "player_id", 0);
            int iid = PanelTheme.parseIntSafe(tfItemId.getText(), -1);
            if (!PanelTheme.confirm(dlg, "Thu hồi toàn bộ Item #" + iid + " của nhân vật #" + pid + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("item_id", iid);
            p.addProperty("all_server", false);
            JsonArray pids = new JsonArray();
            pids.add(pid);
            p.add("player_ids", pids);
            p.addProperty("in_body", chkBody.isSelected());
            p.addProperty("in_bag", chkBag.isSelected());
            p.addProperty("in_box", chkBox.isSelected());
            apiPost("server_revoke_item", p, res -> doScan.run());
        });

        bRevokeAll.addActionListener(e -> {
            int iid = PanelTheme.parseIntSafe(tfItemId.getText(), -1);
            if (iid < 0) return;
            if (!PanelTheme.confirm(dlg, "CẢNH BÁO: Thu hồi TOÀN BỘ Item #" + iid + " của TẤT CẢ NGƯỜI CHƠI?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("item_id", iid);
            p.addProperty("all_server", true);
            p.addProperty("in_body", chkBody.isSelected());
            p.addProperty("in_bag", chkBag.isSelected());
            p.addProperty("in_box", chkBox.isSelected());
            apiPost("server_revoke_item", p, res -> doScan.run());
        });

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(PanelTheme.flowLeft(PanelTheme.label("Item ID:"), tfItemId, bPick, bScan, chkBody, chkBag, chkBox), BorderLayout.NORTH);
        top.add(lblSummary, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);
        root.add(PanelTheme.scroll(tScan), BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bRevokeSel, bRevokeAll, bClose), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openPlayerEditorDialog(JsonObject player) {
        int pid = WebAdminCodec.getInt(player, "id", 0);
        String pname = WebAdminCodec.getStr(player, "name", "");
        JDialog dlg = PanelTheme.createDialog(this, "Hồ Sơ Nhân Vật: " + pname + " (#" + pid + ")", 860, 640);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JsonObject inv = player.has("inventory") && player.get("inventory").isJsonObject() ? player.getAsJsonObject("inventory") : new JsonObject();
        JsonObject pt = player.has("point") && player.get("point").isJsonObject() ? player.getAsJsonObject("point") : new JsonObject();
        JsonObject pet = player.has("pet") && player.get("pet").isJsonObject() ? player.getAsJsonObject("pet") : new JsonObject();
        JsonObject task = player.has("task") && player.get("task").isJsonObject() ? player.getAsJsonObject("task") : new JsonObject();
        JsonObject sideTask = player.has("side_task") && player.get("side_task").isJsonObject() ? player.getAsJsonObject("side_task") : new JsonObject();
        JsonObject clanTask = player.has("clan_task") && player.get("clan_task").isJsonObject() ? player.getAsJsonObject("clan_task") : new JsonObject();
        JsonArray bodySlots = player.has("items_body") && player.get("items_body").isJsonArray() ? player.getAsJsonArray("items_body") : new JsonArray();
        JsonArray bagSlots = player.has("items_bag") && player.get("items_bag").isJsonArray() ? player.getAsJsonArray("items_bag") : new JsonArray();
        JsonArray boxSlots = player.has("items_box") && player.get("items_box").isJsonArray() ? player.getAsJsonArray("items_box") : new JsonArray();
        JsonArray badgesArr = player.has("badges") && player.get("badges").isJsonArray() ? player.getAsJsonArray("badges") : new JsonArray();

        JTabbedPane tabs = PanelTheme.darkTabs();

        // Tab 1: Basic + Inventory + Stats
        JTextField tfName = PanelTheme.textField(pname, 14);
        JTextField tfHead = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(player, "head", 0)), 8);
        JComboBox<String> cbPlGender = PanelTheme.comboBox(new String[]{"0 - Trái Đất", "1 - Namec", "2 - Xayda"});
        cbPlGender.setSelectedIndex(Math.max(0, Math.min(2, WebAdminCodec.getInt(player, "gender", 0))));
        JTextField tfClanId = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(player, "clan_id", -1)), 8);
        JTextField tfGold = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(inv, "gold", 0)), 14);
        JTextField tfGem = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(inv, "gem", 0)), 10);
        JTextField tfRuby = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(inv, "ruby", 0)), 10);
        JTextField tfCoupon = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(inv, "coupon", 0)), 10);
        JTextField tfPower = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pt, "power", 2000)), 14);
        JTextField tfTiemNang = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pt, "tiem_nang", 2000)), 14);
        JTextField tfHpg = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pt, "hpg", 200)), 10);
        JTextField tfMpg = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pt, "mpg", 200)), 10);
        JTextField tfDameg = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pt, "dameg", 15)), 10);
        JTextField tfDefg = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pt, "defg", 0)), 10);
        JTextField tfCritg = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pt, "critg", 0)), 10);
        JTextField tfLimit = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pt, "limit_power", 0)), 10);
        JTextField tfPtSuKien = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(player, "point_sukien", 0)), 10);
        JTextField tfWhis = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(player, "thachdauwhis", 0)), 10);
        JTextField tfMayDam = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(player, "point_maydam", 0)), 10);
        JTextField tfNangDong = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pt, "nang_dong", 0)), 10);

        JPanel f1 = PanelTheme.formGrid();
        PanelTheme.addFormPair(f1, 0, "Tên nhân vật:", tfName, "Head ID:", tfHead);
        PanelTheme.addFormPair(f1, 1, "Hành tinh:", cbPlGender, "Clan ID (-1=ko):", tfClanId);
        PanelTheme.addFormPair(f1, 2, "Vàng:", tfGold, "Ngọc xanh:", tfGem);
        PanelTheme.addFormPair(f1, 3, "Hồng ngọc:", tfRuby, "Coupon:", tfCoupon);
        PanelTheme.addFormPair(f1, 4, "Sức mạnh:", tfPower, "Tiềm năng:", tfTiemNang);
        PanelTheme.addFormPair(f1, 5, "HP gốc:", tfHpg, "KI gốc:", tfMpg);
        PanelTheme.addFormPair(f1, 6, "Sức đánh gốc:", tfDameg, "Giáp gốc:", tfDefg);
        PanelTheme.addFormPair(f1, 7, "Chí mạng gốc:", tfCritg, "Giới hạn SM:", tfLimit);
        PanelTheme.addFormPair(f1, 8, "Điểm sự kiện:", tfPtSuKien, "Thách đấu Whis:", tfWhis);
        PanelTheme.addFormPair(f1, 9, "Điểm máy đấm:", tfMayDam, "Năng động:", tfNangDong);
        tabs.addTab("Thông tin & Chỉ số", PanelTheme.borderlessScroll(f1));

        // Tab 2/3/4: Equipment / Bag / Box editors
        tabs.addTab("Trang bị (" + bodySlots.size() + ")", buildSlotEditorPanel(dlg, bodySlots));
        tabs.addTab("Hành trang (" + bagSlots.size() + ")", buildSlotEditorPanel(dlg, bagSlots));
        tabs.addTab("Rương đồ (" + boxSlots.size() + ")", buildSlotEditorPanel(dlg, boxSlots));

        // Tab 5: Pet
        JCheckBox chkHasPet = PanelTheme.checkBox("Nhân vật có Đệ tử", WebAdminCodec.getBool(pet, "has_pet", false));
        JTextField tfPetName = PanelTheme.textField(WebAdminCodec.getStr(pet, "name", "$Đệ tử"), 14);
        JTextField tfPetType = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pet, "type", 0)), 8);
        JTextField tfPetGender = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pet, "gender", 0)), 8);
        JTextField tfPetPower = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pet, "power", 2000)), 14);
        JTextField tfPetTn = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pet, "tiem_nang", 2000)), 14);
        JTextField tfPetHp = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pet, "hpg", 2000)), 10);
        JTextField tfPetMp = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pet, "mpg", 2000)), 10);
        JTextField tfPetDame = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(pet, "dameg", 100)), 10);
        JTextField tfPetDef = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pet, "defg", 20)), 10);
        JTextField tfPetCrit = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pet, "critg", 2)), 10);
        JTextField tfPetLimit = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(pet, "limit_power", 0)), 10);
        JPanel fPet = PanelTheme.formGrid();
        PanelTheme.addFormRow(fPet, 0, "Trạng thái:", chkHasPet);
        PanelTheme.addFormPair(fPet, 1, "Tên Đệ tử:", tfPetName, "Loại (0 thường/1 Mabu/2 Berus):", tfPetType);
        PanelTheme.addFormPair(fPet, 2, "Hành tinh (0/1/2):", tfPetGender, "Giới hạn SM:", tfPetLimit);
        PanelTheme.addFormPair(fPet, 3, "Sức mạnh Đệ:", tfPetPower, "Tiềm năng Đệ:", tfPetTn);
        PanelTheme.addFormPair(fPet, 4, "HP gốc Đệ:", tfPetHp, "KI gốc Đệ:", tfPetMp);
        PanelTheme.addFormPair(fPet, 5, "Sức đánh gốc:", tfPetDame, "Giáp gốc:", tfPetDef);
        PanelTheme.addFormRow(fPet, 6, "Chí mạng gốc:", tfPetCrit);
        tabs.addTab("Đệ tử", PanelTheme.borderlessScroll(fPet));

        // Tab 6: Tasks & Badges
        JTextField tfTaskId = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(task, "task_id", 0)), 8);
        JTextField tfTaskIdx = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(task, "index", 0)), 8);
        JTextField tfTaskCnt = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(task, "count", 0)), 8);
        JTextField tfSideTpl = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(sideTask, "template_id", -1)), 8);
        JTextField tfSideLeft = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(sideTask, "left_task", 20)), 8);
        JTextField tfClanTpl = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(clanTask, "template_id", -1)), 8);
        JTextField tfClanLeft = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(clanTask, "left_task", 20)), 8);
        JPanel fTask = PanelTheme.formGrid();
        PanelTheme.addFormPair(fTask, 0, "NV Chính ID:", tfTaskId, "Giai đoạn (index):", tfTaskIdx);
        PanelTheme.addFormRow(fTask, 1, "Tiến độ (count):", tfTaskCnt);
        PanelTheme.addFormPair(fTask, 2, "NV Hàng ngày ID (-1=ko):", tfSideTpl, "Lượt còn lại:", tfSideLeft);
        PanelTheme.addFormPair(fTask, 3, "NV Bang hội ID (-1=ko):", tfClanTpl, "Lượt còn lại:", tfClanLeft);

        // Badges list inside Tab 6
        DefaultTableModel mBadges = PanelTheme.readOnlyModel("Badge ID", "Đang dùng", "Hết hạn (Epoch ms)");
        JTable tBadges = PanelTheme.darkTable(mBadges);
        Runnable reloadBadges = () -> {
            mBadges.setRowCount(0);
            for (JsonObject b : PanelBackend.toList(badgesArr)) {
                mBadges.addRow(new Object[]{
                        WebAdminCodec.getInt(b, "idBadGes", 0),
                        WebAdminCodec.getBool(b, "isUse", false) ? "Đang đeo" : "Chưa đeo",
                        WebAdminCodec.getLong(b, "timeofUseBadges", 0L)
                });
            }
        };
        reloadBadges.run();
        JButton bAddBadge = PanelTheme.smallBtn(PanelTheme.primaryBtn("+ Thêm Danh hiệu"));
        JButton bDelBadge = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa Danh hiệu"));
        bAddBadge.addActionListener(e -> {
            String rawId = JOptionPane.showInputDialog(dlg, "Nhập ID Danh hiệu (data_badges.id):", "1");
            if (rawId == null) return;
            String days = JOptionPane.showInputDialog(dlg, "Số ngày sử dụng:", "30");
            if (days == null) return;
            JsonObject nb = new JsonObject();
            nb.addProperty("idBadGes", PanelTheme.parseIntSafe(rawId, 1));
            nb.addProperty("timeofUseBadges", System.currentTimeMillis() + Math.max(1L, PanelTheme.parseLongSafe(days, 30L)) * 86_400_000L);
            nb.addProperty("isUse", false);
            badgesArr.add(nb);
            reloadBadges.run();
        });
        bDelBadge.addActionListener(e -> {
            int r = tBadges.getSelectedRow();
            if (r >= 0 && r < badgesArr.size()) {
                badgesArr.remove(r);
                reloadBadges.run();
            }
        });
        JPanel tab6 = new JPanel(new BorderLayout(0, 10));
        tab6.setOpaque(false);
        tab6.add(fTask, BorderLayout.NORTH);
        JPanel badgeCard = PanelTheme.card("Danh hiệu nhân vật đang sở hữu", PanelTheme.flowRight(bAddBadge, bDelBadge));
        badgeCard.add(PanelTheme.scroll(tBadges), BorderLayout.CENTER);
        tab6.add(badgeCard, BorderLayout.CENTER);
        tabs.addTab("Nhiệm vụ & Danh hiệu", tab6);

        JButton btnSave = PanelTheme.primaryBtn("Lưu toàn bộ hồ sơ nhân vật");
        JButton btnCancel = PanelTheme.ghostBtn("Đóng");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> {
            JsonObject pl = new JsonObject();
            pl.addProperty("id", pid);
            pl.addProperty("name", tfName.getText().trim());
            pl.addProperty("head", PanelTheme.parseIntSafe(tfHead.getText(), 0));
            pl.addProperty("gender", cbPlGender.getSelectedIndex());
            pl.addProperty("clan_id", PanelTheme.parseIntSafe(tfClanId.getText(), -1));
            pl.addProperty("point_sukien", PanelTheme.parseIntSafe(tfPtSuKien.getText(), 0));
            pl.addProperty("thachdauwhis", PanelTheme.parseIntSafe(tfWhis.getText(), 0));
            pl.addProperty("point_maydam", PanelTheme.parseIntSafe(tfMayDam.getText(), 0));

            JsonObject invOut = new JsonObject();
            invOut.addProperty("gold", PanelTheme.parseLongSafe(tfGold.getText(), 0L));
            invOut.addProperty("gem", PanelTheme.parseIntSafe(tfGem.getText(), 0));
            invOut.addProperty("ruby", PanelTheme.parseIntSafe(tfRuby.getText(), 0));
            invOut.addProperty("coupon", PanelTheme.parseIntSafe(tfCoupon.getText(), 0));
            pl.add("inventory", invOut);

            JsonObject ptOut = new JsonObject();
            ptOut.addProperty("limit_power", PanelTheme.parseIntSafe(tfLimit.getText(), 0));
            ptOut.addProperty("power", PanelTheme.parseLongSafe(tfPower.getText(), 2000L));
            ptOut.addProperty("tiem_nang", PanelTheme.parseLongSafe(tfTiemNang.getText(), 2000L));
            ptOut.addProperty("hpg", PanelTheme.parseLongSafe(tfHpg.getText(), 200L));
            ptOut.addProperty("mpg", PanelTheme.parseLongSafe(tfMpg.getText(), 200L));
            ptOut.addProperty("dameg", PanelTheme.parseLongSafe(tfDameg.getText(), 15L));
            ptOut.addProperty("defg", PanelTheme.parseIntSafe(tfDefg.getText(), 0));
            ptOut.addProperty("critg", PanelTheme.parseIntSafe(tfCritg.getText(), 0));
            ptOut.addProperty("nang_dong", PanelTheme.parseIntSafe(tfNangDong.getText(), 0));
            if (pt.has("hp") && pt.get("hp").isJsonPrimitive() && pt.get("hp").getAsJsonPrimitive().isNumber()) {
                ptOut.addProperty("hp", pt.get("hp").getAsLong());
            }
            if (pt.has("mp") && pt.get("mp").isJsonPrimitive() && pt.get("mp").getAsJsonPrimitive().isNumber()) {
                ptOut.addProperty("mp", pt.get("mp").getAsLong());
            }
            pl.add("point", ptOut);

            pl.add("items_body", bodySlots);
            pl.add("items_bag", bagSlots);
            pl.add("items_box", boxSlots);

            JsonObject petOut = new JsonObject();
            petOut.addProperty("has_pet", chkHasPet.isSelected());
            petOut.addProperty("name", tfPetName.getText().trim());
            petOut.addProperty("type", PanelTheme.parseIntSafe(tfPetType.getText(), 0));
            petOut.addProperty("gender", PanelTheme.parseIntSafe(tfPetGender.getText(), 0));
            petOut.addProperty("limit_power", PanelTheme.parseIntSafe(tfPetLimit.getText(), 0));
            petOut.addProperty("power", PanelTheme.parseLongSafe(tfPetPower.getText(), 2000L));
            petOut.addProperty("tiem_nang", PanelTheme.parseLongSafe(tfPetTn.getText(), 2000L));
            petOut.addProperty("hpg", PanelTheme.parseLongSafe(tfPetHp.getText(), 2000L));
            petOut.addProperty("mpg", PanelTheme.parseLongSafe(tfPetMp.getText(), 2000L));
            petOut.addProperty("dameg", PanelTheme.parseLongSafe(tfPetDame.getText(), 100L));
            petOut.addProperty("defg", PanelTheme.parseIntSafe(tfPetDef.getText(), 20));
            petOut.addProperty("critg", PanelTheme.parseIntSafe(tfPetCrit.getText(), 2));
            pl.add("pet", petOut);

            JsonObject tOut = new JsonObject();
            tOut.addProperty("task_id", PanelTheme.parseIntSafe(tfTaskId.getText(), 0));
            tOut.addProperty("index", PanelTheme.parseIntSafe(tfTaskIdx.getText(), 0));
            tOut.addProperty("count", PanelTheme.parseIntSafe(tfTaskCnt.getText(), 0));
            pl.add("task", tOut);

            JsonObject stOut = new JsonObject();
            stOut.addProperty("template_id", PanelTheme.parseIntSafe(tfSideTpl.getText(), -1));
            stOut.addProperty("left_task", PanelTheme.parseIntSafe(tfSideLeft.getText(), 20));
            pl.add("side_task", stOut);

            JsonObject ctOut = new JsonObject();
            ctOut.addProperty("template_id", PanelTheme.parseIntSafe(tfClanTpl.getText(), -1));
            ctOut.addProperty("left_task", PanelTheme.parseIntSafe(tfClanLeft.getText(), 20));
            pl.add("clan_task", ctOut);
            pl.add("badges", badgesArr);

            JsonObject body = new JsonObject();
            body.add("player", pl);
            apiPost("player_save", body, res -> {
                dlg.dispose();
                refreshData();
            });
        });

        root.add(tabs, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(btnCancel, btnSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private JPanel buildSlotEditorPanel(JDialog owner, JsonArray slots) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(PanelTheme.BG_SURFACE);
        p.setBorder(new EmptyBorder(8, 8, 8, 8));

        DefaultTableModel m = PanelTheme.readOnlyModel("Slot", "Icon", "Item ID", "Tên vật phẩm", "SL", "Chỉ số Option");
        JTable t = PanelTheme.darkTable(m);
        t.setRowHeight(30);
        PanelTheme.setColWidths(t, 45, 42, 65, 200, 60, 340);

        Set<Integer> requestedIcons = new HashSet<>();
        Runnable[] reloadRef = new Runnable[1];
        Runnable reload = () -> {
            m.setRowCount(0);
            Set<Integer> missingIcons = new HashSet<>();
            for (int i = 0; i < slots.size(); i++) {
                if (slots.get(i) == null || !slots.get(i).isJsonObject()) {
                    continue;
                }
                JsonObject s = slots.get(i).getAsJsonObject();
                int iid = WebAdminCodec.getInt(s, "id", -1);
                int qty = WebAdminCodec.getInt(s, "quantity", 0);
                int ic = WebAdminCodec.getInt(s, "icon_id", -1);
                StringBuilder optStr = new StringBuilder();
                if (s.has("options") && s.get("options").isJsonArray()) {
                    for (JsonObject o : PanelBackend.toList(s.getAsJsonArray("options"))) {
                        if (optStr.length() > 0) optStr.append(" | ");
                        String lb = WebAdminCodec.getStr(o, "label", "");
                        optStr.append(!lb.isEmpty() ? lb : PanelBackend.formatOption(WebAdminCodec.getInt(o, "id", 0), WebAdminCodec.getInt(o, "param", 0)));
                    }
                }
                ImageIcon icon = null;
                if (iid >= 0) {
                    int iconId = ic > 0 ? ic : WebAdminCodec.getInt(s, "icon_id", -1);
                    icon = PanelBackend.getCachedIconById(iconId, 22);
                    if (icon == null && iconId > 0 && requestedIcons.add(iconId)) {
                        missingIcons.add(iconId);
                    }
                }
                m.addRow(new Object[]{
                        i,
                        icon,
                        iid >= 0 ? ("#" + iid) : "—",
                        iid >= 0 ? WebAdminCodec.getStr(s, "name", "Item #" + iid) : "(Ô trống)",
                        qty,
                        optStr.toString()
                });
            }
            if (!missingIcons.isEmpty()) {
                PanelBackend.preloadIconIds(missingIcons, 22, () -> {
                    if (reloadRef[0] != null) reloadRef[0].run();
                });
            }
        };
        reloadRef[0] = reload;
        reload.run();

        Runnable editSlot = () -> {
            int r = t.getSelectedRow();
            if (r < 0 || r >= slots.size() || slots.get(r) == null || !slots.get(r).isJsonObject()) return;
            JsonObject s = slots.get(r).getAsJsonObject();
            JDialog sd = PanelTheme.createDialog(owner, "Sửa ô #" + r, 560, 400);
            JPanel sr = new JPanel(new BorderLayout(0, 10));
            sr.setBackground(PanelTheme.BG_APP);
            sr.setBorder(new EmptyBorder(12, 14, 12, 14));

            JTextField tfId = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(s, "id", -1)), 8);
            JTextField tfQty = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(s, "quantity", 1)), 8);
            JLabel lblName = PanelTheme.mutedLabel(WebAdminCodec.getStr(s, "name", ""));
            JButton bPick = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chọn Item..."));
            final int[] chosenIcon = {WebAdminCodec.getInt(s, "icon_id", -1)};
            bPick.addActionListener(ev -> PanelTheme.openItemPicker(sd, "", ch -> {
                tfId.setText(String.valueOf(WebAdminCodec.getInt(ch, "id", -1)));
                lblName.setText(WebAdminCodec.getStr(ch, "NAME", ""));
                chosenIcon[0] = WebAdminCodec.getInt(ch, "icon_id", -1);
                Integer curQty = PanelTheme.tryParseInt(tfQty.getText());
                if (curQty == null || curQty <= 0) tfQty.setText("1");
            }));

            PanelTheme.OptionEditorPanel optEd = new PanelTheme.OptionEditorPanel(false);
            if (s.has("options") && s.get("options").isJsonArray()) {
                optEd.setOptions(s.getAsJsonArray("options"));
            }

            JPanel f = PanelTheme.formGrid();
            PanelTheme.addFormRow(f, 0, "Item ID (-1=trống):", PanelTheme.flowLeft(tfId, bPick, lblName));
            PanelTheme.addFormRow(f, 1, "Số lượng:", tfQty);

            JButton bOk = PanelTheme.primaryBtn("Cập nhật ô");
            JButton bCancel = PanelTheme.ghostBtn("Hủy");
            bCancel.addActionListener(ev -> sd.dispose());
            bOk.addActionListener(ev -> {
                Integer newId = PanelTheme.tryParseInt(tfId.getText());
                if (newId == null || newId < -1) {
                    PanelTheme.alertError(sd, "Item ID không hợp lệ (nhập -1 để để trống hoặc số nguyên >= 0).");
                    tfId.requestFocusInWindow();
                    return;
                }
                Integer newQty = PanelTheme.tryParseInt(tfQty.getText());
                if (newQty == null || (newId >= 0 && newQty < 1)) {
                    PanelTheme.alertError(sd, "Số lượng không hợp lệ (nhập số nguyên >= 1).");
                    tfQty.requestFocusInWindow();
                    return;
                }
                s.addProperty("id", newId);
                s.addProperty("quantity", newId >= 0 ? newQty : 0);
                s.addProperty("name", newId >= 0 ? lblName.getText() : "(Ô trống)");
                s.addProperty("icon_id", chosenIcon[0]);
                s.add("options", newId >= 0 ? optEd.getOptionsJson() : new JsonArray());
                sd.dispose();
                reload.run();
            });

            sr.add(f, BorderLayout.NORTH);
            sr.add(optEd, BorderLayout.CENTER);
            sr.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
            sd.add(sr);
            sd.setVisible(true);
        };

        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) editSlot.run();
            }
        });

        JButton bEdit = PanelTheme.smallBtn(PanelTheme.primaryBtn("Sửa ô đang chọn"));
        JButton bClear = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa trắng ô"));
        JButton bAddSlot = PanelTheme.smallBtn(PanelTheme.ghostBtn("+ Thêm 1 ô trống"));
        bEdit.addActionListener(e -> editSlot.run());
        bClear.addActionListener(e -> {
            int r = t.getSelectedRow();
            if (r >= 0 && r < slots.size() && slots.get(r) != null && slots.get(r).isJsonObject()) {
                int ans = JOptionPane.showConfirmDialog(
                        owner,
                        "Xóa trắng vật phẩm và toàn bộ chỉ số tại ô #" + r + "?",
                        "Xác nhận xóa ô",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );
                if (ans != JOptionPane.YES_OPTION) return;
                JsonObject s = slots.get(r).getAsJsonObject();
                s.addProperty("id", -1);
                s.addProperty("quantity", 0);
                s.addProperty("name", "(Ô trống)");
                s.add("options", new JsonArray());
                reload.run();
            }
        });
        bAddSlot.addActionListener(e -> {
            JsonObject s = new JsonObject();
            s.addProperty("slot", slots.size());
            s.addProperty("id", -1);
            s.addProperty("quantity", 0);
            s.addProperty("name", "(Ô trống)");
            s.add("options", new JsonArray());
            slots.add(s);
            reload.run();
        });

        p.add(PanelTheme.flowLeft(bEdit, bClear, bAddSlot), BorderLayout.NORTH);
        p.add(PanelTheme.scroll(t), BorderLayout.CENTER);
        return p;
    }
}
