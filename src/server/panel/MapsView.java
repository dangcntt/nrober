package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;
import server.webadmin.WebAdminMapRenderer;

import javax.imageio.ImageIO;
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Image;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 13: Dữ Liệu Bản Đồ (Tra cứu, sửa nhanh Khu/Max, sửa chi tiết Quái/NPC/Waypoint & Mô phỏng hình ảnh Map In-Game bằng Java2D).
 */
public final class MapsView extends PanelView {

    private final JTextField tfQuery = PanelTheme.textField("", 18);
    private final JComboBox<String> cbPlanet = PanelTheme.comboBox(new String[]{"Tất cả hành tinh", "0 - Trái Đất", "1 - Namec", "2 - Xayda"});
    private final DefaultTableModel model = PanelTheme.readOnlyModel(
            "Map ID", "Tên Bản Đồ", "Hành tinh", "Số Khu", "Max Người", "Tile / BG", "Quái", "NPC", "Cổng WP"
    );
    private final JTable table = PanelTheme.darkTable(model);
    private final JButton btnPrev = PanelTheme.smallBtn(PanelTheme.ghostBtn("← Trước"));
    private final JButton btnNext = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sau →"));
    private final JLabel lblPage = PanelTheme.label("Trang 1 / 1");

    private final List<JsonObject> rows = new ArrayList<>();
    private int page = 1;
    private int total = 0;
    private static final int PER_PAGE = 30;

    public MapsView() {
        JButton bSearch = PanelTheme.primaryBtn("Tìm");
        JButton bPreview = PanelTheme.successBtn("Mô phỏng Map In-Game");
        JButton bQuick = PanelTheme.ghostBtn("Sửa nhanh Khu/Max");
        JButton bEdit = PanelTheme.primaryBtn("Sửa chi tiết Map");
        JButton bNew = PanelTheme.ghostBtn("+ Thêm Map");
        JButton bDel = PanelTheme.dangerBtn("Xóa");

        JPanel tb = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQuery, cbPlanet, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bPreview, bQuick, bEdit, bNew, bDel), BorderLayout.EAST);
        tb.add(bar, BorderLayout.CENTER);

        PanelTheme.setColWidths(table, 60, 210, 90, 65, 80, 90, 60, 60, 75);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openSelectedMapDetail();
            }
        });

        bSearch.addActionListener(e -> { page = 1; refreshData(); });
        tfQuery.addActionListener(e -> { page = 1; refreshData(); });
        cbPlanet.addActionListener(e -> { page = 1; refreshData(); });
        bPreview.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 bản đồ trong bảng.", false); return; }
            openMapPreviewDialog(WebAdminCodec.getInt(sel, "id", 0), WebAdminCodec.getStr(sel, "NAME", ""));
        });
        bQuick.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 bản đồ.", false); return; }
            int id = WebAdminCodec.getInt(sel, "id", 0);
            String z = JOptionPane.showInputDialog(this, "Số khu (zones 1-127) cho Map #" + id + ":", String.valueOf(WebAdminCodec.getInt(sel, "zones", 1)));
            if (z == null) return;
            String mp = JOptionPane.showInputDialog(this, "Max người / khu (1-127):", String.valueOf(WebAdminCodec.getInt(sel, "max_player", 15)));
            if (mp == null) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            p.addProperty("zones", PanelTheme.parseIntSafe(z, 1));
            p.addProperty("max_player", PanelTheme.parseIntSafe(mp, 15));
            apiPost("map_quick_save", p, res -> refreshData());
        });
        bEdit.addActionListener(e -> openSelectedMapDetail());
        bNew.addActionListener(e -> openMapEditorDialog(null));
        bDel.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) return;
            int id = WebAdminCodec.getInt(sel, "id", -1);
            if (!PanelTheme.confirm(this, "Xóa Bản đồ #" + id + " (" + WebAdminCodec.getStr(sel, "NAME", "") + ")?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("map_delete", p, res -> refreshData());
        });

        btnPrev.addActionListener(e -> { if (page > 1) { page--; refreshData(); } });
        btnNext.addActionListener(e -> {
            int maxP = Math.max(1, (int) Math.ceil(total / (double) PER_PAGE));
            if (page < maxP) { page++; refreshData(); }
        });

        add(tb, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
        add(buildPaginationBar(btnPrev, lblPage, btnNext), BorderLayout.SOUTH);
    }

    private JsonObject selectedRow() {
        int r = table.getSelectedRow();
        return (r >= 0 && r < rows.size()) ? rows.get(r) : null;
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        int pi = cbPlanet.getSelectedIndex();
        if (pi > 0) q.addProperty("planet_id", String.valueOf(pi - 1));
        q.addProperty("page", page);
        q.addProperty("per_page", PER_PAGE);

        apiGet("maps_list", q, res -> {
            rows.clear();
            model.setRowCount(0);
            total = WebAdminCodec.getInt(res, "total", 0);
            int maxP = Math.max(1, (int) Math.ceil(total / (double) PER_PAGE));
            lblPage.setText("Trang " + page + " / " + maxP + " (" + total + " bản đồ)");
            btnPrev.setEnabled(page > 1);
            btnNext.setEnabled(page < maxP);

            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                rows.add(r);
                model.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "NAME", ""),
                        PanelTheme.planetName(WebAdminCodec.getInt(r, "planet_id", 0)),
                        WebAdminCodec.getInt(r, "zones", 1),
                        WebAdminCodec.getInt(r, "max_player", 15),
                        "T" + WebAdminCodec.getInt(r, "tile_id", 1) + " / BG" + WebAdminCodec.getInt(r, "bg_id", 0),
                        WebAdminCodec.getInt(r, "mob_count", 0),
                        WebAdminCodec.getInt(r, "npc_count", 0),
                        WebAdminCodec.getInt(r, "waypoint_count", 0)
                });
            }
        });
    }

    private void openSelectedMapDetail() {
        JsonObject sel = selectedRow();
        if (sel == null) { toast("Hãy chọn 1 bản đồ trong bảng.", false); return; }
        JsonObject q = new JsonObject();
        q.addProperty("id", WebAdminCodec.getInt(sel, "id", -1));
        apiGet("map_get", q, res -> {
            if (res.has("map") && res.get("map").isJsonObject()) {
                openMapEditorDialog(res.getAsJsonObject("map"));
            }
        });
    }

    private void openMapPreviewDialog(int mapId, String mapName) {
        JDialog dlg = PanelTheme.createDialog(this, "Mô Phỏng Bản Đồ In-Game: #" + mapId + " — " + mapName, 980, 620);
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(10, 12, 10, 12));

        JLabel imgLbl = new JLabel("Đang kết xuất hình ảnh bản đồ từ data/map...", SwingConstants.CENTER);
        imgLbl.setForeground(PanelTheme.TEXT_MUTED);
        JButton bZoomIn = PanelTheme.smallBtn(PanelTheme.ghostBtn("Phóng to 1600px"));
        JButton bZoomNorm = PanelTheme.smallBtn(PanelTheme.ghostBtn("Chuẩn 1024px"));
        JButton bClose = PanelTheme.smallBtn(PanelTheme.primaryBtn("Đóng"));

        final java.util.function.IntConsumer renderAt = width -> {
            imgLbl.setIcon(null);
            imgLbl.setText("Đang render bản đồ #" + mapId + " (" + width + "px)...");
            PanelBackend.runAsync(() -> {
                try {
                    byte[] png = WebAdminMapRenderer.renderMapScenePng(mapId, width);
                    if (png == null || png.length == 0) {
                        SwingUtilities.invokeLater(() -> imgLbl.setText("Không có dữ liệu tile_map_data cho Map #" + mapId));
                        return;
                    }
                    BufferedImage bi = ImageIO.read(new ByteArrayInputStream(png));
                    SwingUtilities.invokeLater(() -> {
                        if (bi != null) {
                            imgLbl.setText("");
                            imgLbl.setIcon(new ImageIcon(bi));
                        }
                    });
                } catch (Throwable t) {
                    SwingUtilities.invokeLater(() -> imgLbl.setText("Lỗi kết xuất bản đồ: " + t.getMessage()));
                }
            });
        };

        bZoomNorm.addActionListener(e -> renderAt.accept(1024));
        bZoomIn.addActionListener(e -> renderAt.accept(1600));
        bClose.addActionListener(e -> dlg.dispose());

        root.add(PanelTheme.flowRight(bZoomNorm, bZoomIn, bClose), BorderLayout.NORTH);
        root.add(PanelTheme.scroll(imgLbl), BorderLayout.CENTER);
        dlg.add(root);
        renderAt.accept(1024);
        dlg.setVisible(true);
    }

    private void openMapEditorDialog(JsonObject existing) {
        boolean isEdit = existing != null;
        JDialog dlg = PanelTheme.createDialog(this, isEdit ? "Sửa Bản Đồ #" + WebAdminCodec.getInt(existing, "id", 0) : "Thêm Bản Đồ Mới", 820, 600);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTabbedPane tabs = PanelTheme.darkTabs();

        JTextField tfId = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "id", 0) : 200), 8);
        if (isEdit) tfId.setEditable(false);
        JTextField tfName = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(existing, "NAME", "") : "", 20);
        JTextField tfZones = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "zones", 5) : 5), 8);
        JTextField tfMaxPl = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "max_player", 15) : 15), 8);
        JTextField tfType = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "type", 0) : 0), 8);
        JTextField tfPlanet = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "planet_id", 0) : 0), 8);
        JTextField tfTile = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "tile_id", 1) : 1), 8);
        JTextField tfBg = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "bg_id", 0) : 0), 8);
        JTextField tfBgType = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(existing, "bg_type", 0) : 0), 8);
        JCheckBox chkDouble = PanelTheme.checkBox("Map đôi (is_map_double)", isEdit && WebAdminCodec.getInt(existing, "is_map_double", 0) != 0);

        JPanel f1 = PanelTheme.formGrid();
        PanelTheme.addFormPair(f1, 0, "Map ID:", tfId, "Tên Bản Đồ:", tfName);
        PanelTheme.addFormPair(f1, 1, "Số khu (zones):", tfZones, "Max người / khu:", tfMaxPl);
        PanelTheme.addFormPair(f1, 2, "Hành tinh (0/1/2):", tfPlanet, "Loại Map (type):", tfType);
        PanelTheme.addFormPair(f1, 3, "Tile ID:", tfTile, "Background ID:", tfBg);
        PanelTheme.addFormPair(f1, 4, "BG Type:", tfBgType, "Tùy chọn:", chkDouble);
        tabs.addTab("Thông số chung", PanelTheme.borderlessScroll(f1));

        // Mobs Tab
        List<JsonObject> mobList = new ArrayList<>();
        if (isEdit && existing.has("mobs_parsed") && existing.get("mobs_parsed").isJsonArray()) {
            for (JsonObject m : PanelBackend.toList(existing.getAsJsonArray("mobs_parsed"))) mobList.add(m.deepCopy());
        }
        DefaultTableModel mMob = PanelTheme.readOnlyModel("Mob ID", "Level", "HP", "X", "Y");
        JTable tMob = PanelTheme.darkTable(mMob);
        Runnable reloadMobs = () -> {
            mMob.setRowCount(0);
            for (JsonObject m : mobList) {
                mMob.addRow(new Object[]{
                        WebAdminCodec.getInt(m, "mob_id", 0), WebAdminCodec.getInt(m, "level", 1),
                        WebAdminCodec.getInt(m, "hp", 100), WebAdminCodec.getInt(m, "x", 100), WebAdminCodec.getInt(m, "y", 300)
                });
            }
        };
        reloadMobs.run();
        JButton bAddMob = PanelTheme.smallBtn(PanelTheme.successBtn("+ Thêm Quái"));
        JButton bDelMob = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa Quái"));
        bAddMob.addActionListener(e -> {
            String raw = JOptionPane.showInputDialog(dlg, "Nhập: mobId,level,hp,x,y (VD: 1,2,200,400,336)", "1,2,200,400,336");
            if (raw == null) return;
            String[] ps = raw.split(",");
            if (ps.length >= 5) {
                JsonObject m = new JsonObject();
                m.addProperty("mob_id", PanelTheme.parseIntSafe(ps[0], 0));
                m.addProperty("level", PanelTheme.parseIntSafe(ps[1], 1));
                m.addProperty("hp", PanelTheme.parseIntSafe(ps[2], 100));
                m.addProperty("x", PanelTheme.parseIntSafe(ps[3], 100));
                m.addProperty("y", PanelTheme.parseIntSafe(ps[4], 300));
                mobList.add(m);
                reloadMobs.run();
            }
        });
        bDelMob.addActionListener(e -> {
            int r = tMob.getSelectedRow();
            if (r >= 0 && r < mobList.size()) { mobList.remove(r); reloadMobs.run(); }
        });
        JPanel pMobs = new JPanel(new BorderLayout(0, 6));
        pMobs.setBackground(PanelTheme.BG_SURFACE);
        pMobs.setBorder(new EmptyBorder(6, 6, 6, 6));
        pMobs.add(PanelTheme.flowLeft(bAddMob, bDelMob), BorderLayout.NORTH);
        pMobs.add(PanelTheme.scroll(tMob), BorderLayout.CENTER);
        tabs.addTab("Quái vật (" + mobList.size() + ")", pMobs);

        // NPCs Tab
        List<JsonObject> npcList = new ArrayList<>();
        if (isEdit && existing.has("npcs_parsed") && existing.get("npcs_parsed").isJsonArray()) {
            for (JsonObject n : PanelBackend.toList(existing.getAsJsonArray("npcs_parsed"))) npcList.add(n.deepCopy());
        }
        DefaultTableModel mNpc = PanelTheme.readOnlyModel("NPC ID", "X", "Y");
        JTable tNpc = PanelTheme.darkTable(mNpc);
        Runnable reloadNpcs = () -> {
            mNpc.setRowCount(0);
            for (JsonObject n : npcList) {
                mNpc.addRow(new Object[]{WebAdminCodec.getInt(n, "npc_id", 0), WebAdminCodec.getInt(n, "x", 200), WebAdminCodec.getInt(n, "y", 300)});
            }
        };
        reloadNpcs.run();
        JButton bAddNpc = PanelTheme.smallBtn(PanelTheme.successBtn("+ Thêm NPC"));
        JButton bDelNpc = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa NPC"));
        bAddNpc.addActionListener(e -> {
            String raw = JOptionPane.showInputDialog(dlg, "Nhập: npcId,x,y (VD: 13,250,336)", "13,250,336");
            if (raw == null) return;
            String[] ps = raw.split(",");
            if (ps.length >= 3) {
                JsonObject n = new JsonObject();
                n.addProperty("npc_id", PanelTheme.parseIntSafe(ps[0], 0));
                n.addProperty("x", PanelTheme.parseIntSafe(ps[1], 200));
                n.addProperty("y", PanelTheme.parseIntSafe(ps[2], 300));
                npcList.add(n);
                reloadNpcs.run();
            }
        });
        bDelNpc.addActionListener(e -> {
            int r = tNpc.getSelectedRow();
            if (r >= 0 && r < npcList.size()) { npcList.remove(r); reloadNpcs.run(); }
        });
        JPanel pNpcs = new JPanel(new BorderLayout(0, 6));
        pNpcs.setBackground(PanelTheme.BG_SURFACE);
        pNpcs.setBorder(new EmptyBorder(6, 6, 6, 6));
        pNpcs.add(PanelTheme.flowLeft(bAddNpc, bDelNpc), BorderLayout.NORTH);
        pNpcs.add(PanelTheme.scroll(tNpc), BorderLayout.CENTER);
        tabs.addTab("NPC (" + npcList.size() + ")", pNpcs);

        // Waypoints Tab (preserved raw or parsed)
        JsonArray wpArr = (isEdit && existing.has("waypoints_parsed") && existing.get("waypoints_parsed").isJsonArray())
                ? existing.getAsJsonArray("waypoints_parsed").deepCopy() : new JsonArray();
        DefaultTableModel mWp = PanelTheme.readOnlyModel("Tên cổng", "MinX/MinY", "MaxX/MaxY", "Go Map", "Go X/Y");
        JTable tWp = PanelTheme.darkTable(mWp);
        Runnable reloadWp = () -> {
            mWp.setRowCount(0);
            for (JsonObject w : PanelBackend.toList(wpArr)) {
                mWp.addRow(new Object[]{
                        WebAdminCodec.getStr(w, "name", ""),
                        WebAdminCodec.getInt(w, "min_x", 0) + "," + WebAdminCodec.getInt(w, "min_y", 0),
                        WebAdminCodec.getInt(w, "max_x", 0) + "," + WebAdminCodec.getInt(w, "max_y", 0),
                        "Map #" + WebAdminCodec.getInt(w, "go_map", 0),
                        WebAdminCodec.getInt(w, "go_x", 0) + "," + WebAdminCodec.getInt(w, "go_y", 0)
                });
            }
        };
        reloadWp.run();
        JButton bDelWp = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa Waypoint chọn"));
        bDelWp.addActionListener(e -> {
            int r = tWp.getSelectedRow();
            if (r >= 0 && r < wpArr.size()) { wpArr.remove(r); reloadWp.run(); }
        });
        JPanel pWp = new JPanel(new BorderLayout(0, 6));
        pWp.setBackground(PanelTheme.BG_SURFACE);
        pWp.setBorder(new EmptyBorder(6, 6, 6, 6));
        pWp.add(PanelTheme.flowLeft(bDelWp), BorderLayout.NORTH);
        pWp.add(PanelTheme.scroll(tWp), BorderLayout.CENTER);
        tabs.addTab("Cổng chuyển map (" + wpArr.size() + ")", pWp);

        JButton bSave = PanelTheme.primaryBtn("Lưu Bản Đồ");
        JButton bCancel = PanelTheme.ghostBtn("Đóng");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject m = new JsonObject();
            m.addProperty("id", PanelTheme.parseIntSafe(tfId.getText(), -1));
            m.addProperty("NAME", tfName.getText().trim());
            m.addProperty("zones", PanelTheme.parseIntSafe(tfZones.getText(), 1));
            m.addProperty("max_player", PanelTheme.parseIntSafe(tfMaxPl.getText(), 15));
            m.addProperty("type", PanelTheme.parseIntSafe(tfType.getText(), 0));
            m.addProperty("planet_id", PanelTheme.parseIntSafe(tfPlanet.getText(), 0));
            m.addProperty("tile_id", PanelTheme.parseIntSafe(tfTile.getText(), 1));
            m.addProperty("bg_id", PanelTheme.parseIntSafe(tfBg.getText(), 0));
            m.addProperty("bg_type", PanelTheme.parseIntSafe(tfBgType.getText(), 0));
            m.addProperty("is_map_double", chkDouble.isSelected());
            m.addProperty("data", isEdit ? WebAdminCodec.getStr(existing, "data", "[]") : "[]");
            m.add("waypoints_parsed", wpArr);
            JsonArray ma = new JsonArray();
            for (JsonObject o : mobList) ma.add(o);
            m.add("mobs_parsed", ma);
            JsonArray na = new JsonArray();
            for (JsonObject o : npcList) na.add(o);
            m.add("npcs_parsed", na);

            JsonObject body = new JsonObject();
            body.add("map", m);
            body.addProperty("is_edit", isEdit);
            apiPost("map_save", body, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(tabs, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
