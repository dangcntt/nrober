package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Phân hệ 02: Quản Lý Tài Khoản (Tra cứu, phân trang, thêm/sửa, cộng/trừ VNĐ & Thỏi vàng, khóa/mở khóa, xóa).
 */
public final class AccountsView extends PanelView {

    private final JTextField tfQuery = PanelTheme.textField("", 22);
    private final JComboBox<String> cbFilter = PanelTheme.comboBox(new String[]{"Tất cả", "Đang hoạt động", "Bị khóa (Ban)", "Quản trị viên"});
    private final DefaultTableModel model = PanelTheme.readOnlyModel(
            "ID", "Tài khoản", "Nhân vật", "VNĐ", "Tổng nạp", "Thỏi vàng", "VIP", "Quyền", "Trạng thái"
    );
    private final JTable table = PanelTheme.darkTable(model);
    private final JButton btnPrev = PanelTheme.smallBtn(PanelTheme.ghostBtn("← Trước"));
    private final JButton btnNext = PanelTheme.smallBtn(PanelTheme.ghostBtn("Sau →"));
    private final JLabel lblPage = PanelTheme.label("Trang 1 / 1 (0 bản ghi)");

    private final List<JsonObject> rows = new ArrayList<>();
    private int page = 1;
    private int total = 0;
    private static final int PER_PAGE = 25;

    public AccountsView() {
        JButton bSearch = PanelTheme.primaryBtn("Tìm kiếm");
        JButton bNew = PanelTheme.successBtn("+ Tạo TK mới");
        JButton bEdit = PanelTheme.ghostBtn("Sửa chi tiết");
        JButton bBalance = PanelTheme.warnBtn("Cộng/Trừ VNĐ & TV");
        JButton bBan = PanelTheme.dangerBtn("Khóa / Mở khóa");
        JButton bDel = PanelTheme.dangerBtn("Xóa TK");

        JPanel toolbar = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm:"), tfQuery, cbFilter, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bNew, bEdit, bBalance, bBan, bDel), BorderLayout.EAST);
        toolbar.add(bar, BorderLayout.CENTER);

        PanelTheme.setColWidths(table, 55, 145, 145, 105, 105, 85, 50, 85, 100);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    JsonObject sel = selectedRow();
                    if (sel != null) openAccountDialog(sel);
                }
            }
        });

        bSearch.addActionListener(e -> { page = 1; refreshData(); });
        tfQuery.addActionListener(e -> { page = 1; refreshData(); });
        cbFilter.addActionListener(e -> { page = 1; refreshData(); });
        bNew.addActionListener(e -> openAccountDialog(null));
        bEdit.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 tài khoản trong bảng.", false); return; }
            openAccountDialog(sel);
        });
        bBalance.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 tài khoản trong bảng.", false); return; }
            openBalanceDialog(sel);
        });
        bBan.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 tài khoản trong bảng.", false); return; }
            int id = WebAdminCodec.getInt(sel, "id", 0);
            boolean curBan = WebAdminCodec.getInt(sel, "ban", 0) != 0;
            String user = WebAdminCodec.getStr(sel, "username", "");
            if (PanelTheme.confirm(this, (curBan ? "MỞ KHÓA" : "KHÓA (BAN)") + " tài khoản '" + user + "' (#" + id + ")?")) {
                JsonObject p = new JsonObject();
                p.addProperty("id", id);
                p.addProperty("ban", !curBan);
                apiPost("account_toggle_ban", p, res -> refreshData());
            }
        });
        bDel.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 tài khoản trong bảng.", false); return; }
            int id = WebAdminCodec.getInt(sel, "id", 0);
            String user = WebAdminCodec.getStr(sel, "username", "");
            if (!PanelTheme.confirm(this, "XÓA VĨNH VIỄN tài khoản '" + user + "' (#" + id + ")?")) return;
            boolean delPl = PanelTheme.confirm(this, "Có xóa luôn Nhân vật liên kết với tài khoản '" + user + "' không?");
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            p.addProperty("delete_player", delPl);
            apiPost("account_delete", p, res -> refreshData());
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

    private String filterKey() {
        switch (cbFilter.getSelectedIndex()) {
            case 1: return "active";
            case 2: return "banned";
            case 3: return "admin";
            default: return "all";
        }
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        q.addProperty("filter", filterKey());
        q.addProperty("page", page);
        q.addProperty("per_page", PER_PAGE);
        apiGet("accounts_list", q, res -> {
            rows.clear();
            model.setRowCount(0);
            total = WebAdminCodec.getInt(res, "total", 0);
            int maxP = Math.max(1, (int) Math.ceil(total / (double) PER_PAGE));
            lblPage.setText("Trang " + page + " / " + maxP + " (" + PanelTheme.fmtNum(total) + " tài khoản)");
            btnPrev.setEnabled(page > 1);
            btnNext.setEnabled(page < maxP);

            for (JsonObject r : PanelBackend.toList(res.getAsJsonArray("rows"))) {
                rows.add(r);
                boolean isAdm = WebAdminCodec.getInt(r, "is_admin", 0) != 0 || WebAdminCodec.getInt(r, "admin", 0) > 0;
                boolean banned = WebAdminCodec.getInt(r, "ban", 0) != 0;
                boolean act = WebAdminCodec.getInt(r, "active", 0) != 0;
                model.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "username", ""),
                        WebAdminCodec.getStr(r, "player_name", "—"),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "vnd", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "tongnap", 0)),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "thoi_vang", 0)),
                        WebAdminCodec.getInt(r, "vip", 0),
                        isAdm ? "ADMIN" : "Member",
                        banned ? "BỊ KHÓA" : (act ? "Hoạt động" : "Chưa KH")
                });
            }
        });
    }

    private void openAccountDialog(JsonObject acc) {
        boolean isEdit = acc != null;
        JDialog dlg = PanelTheme.createDialog(this, isEdit ? "Chỉnh sửa tài khoản #" + WebAdminCodec.getInt(acc, "id", 0) : "Tạo tài khoản mới", 640, 470);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfUser = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(acc, "username", "") : "", 16);
        JPasswordField tfPass = PanelTheme.passwordField(16);
        JTextField tfEmail = PanelTheme.textField(isEdit ? WebAdminCodec.getStr(acc, "email", "") : "", 16);
        JTextField tfVip = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "vip", 0) : 0), 10);
        JTextField tfVnd = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "vnd", 0) : 0), 10);
        JTextField tfTongNap = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "tongnap", 0) : 0), 10);
        JTextField tfThoiVang = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "thoi_vang", 0) : 0), 10);
        JTextField tfVang = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "vang", 0) : 0), 10);
        JTextField tfLuotQuay = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "luotquay", 0) : 0), 10);
        JTextField tfEventPt = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "event_point", 0) : 0), 10);
        JTextField tfTichDiem = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "tichdiem", 0) : 0), 10);
        JTextField tfAdminLv = PanelTheme.textField(String.valueOf(isEdit ? WebAdminCodec.getInt(acc, "admin", 0) : 0), 10);
        JCheckBox chkActive = PanelTheme.checkBox("Đã kích hoạt (active=1)", !isEdit || WebAdminCodec.getInt(acc, "active", 1) != 0);
        JCheckBox chkBan = PanelTheme.checkBox("Đang khóa (ban=1)", isEdit && WebAdminCodec.getInt(acc, "ban", 0) != 0);
        JCheckBox chkAdmin = PanelTheme.checkBox("Quyền Admin (is_admin=1)", isEdit && WebAdminCodec.getInt(acc, "is_admin", 0) != 0);

        JPanel form = PanelTheme.formGrid();
        PanelTheme.addFormPair(form, 0, "Tên đăng nhập:", tfUser, isEdit ? "Mật khẩu mới (trống=giữ):" : "Mật khẩu:", tfPass);
        PanelTheme.addFormPair(form, 1, "Email:", tfEmail, "Cấp VIP:", tfVip);
        PanelTheme.addFormPair(form, 2, "VNĐ:", tfVnd, "Tổng nạp:", tfTongNap);
        PanelTheme.addFormPair(form, 3, "Thỏi vàng (Web):", tfThoiVang, "Vàng (Web):", tfVang);
        PanelTheme.addFormPair(form, 4, "Lượt quay:", tfLuotQuay, "Điểm sự kiện:", tfEventPt);
        PanelTheme.addFormPair(form, 5, "Tích điểm:", tfTichDiem, "Cấp Admin (0/1/2):", tfAdminLv);

        JPanel checks = PanelTheme.flowLeft(chkActive, chkBan, chkAdmin);
        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(form, BorderLayout.CENTER);
        center.add(checks, BorderLayout.SOUTH);

        JButton btnSave = PanelTheme.primaryBtn("Lưu tài khoản");
        JButton btnCancel = PanelTheme.ghostBtn("Hủy");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnSave.addActionListener(e -> {
            Integer adminLv = requireInt(dlg, tfAdminLv, "Cấp Admin");
            if (adminLv == null) return;
            Integer vip = requireInt(dlg, tfVip, "Cấp VIP");
            if (vip == null) return;
            Integer vnd = requireInt(dlg, tfVnd, "VNĐ");
            if (vnd == null) return;
            Integer tongnap = requireInt(dlg, tfTongNap, "Tổng nạp");
            if (tongnap == null) return;
            Integer thoiVang = requireInt(dlg, tfThoiVang, "Thỏi vàng (Web)");
            if (thoiVang == null) return;
            Integer vang = requireInt(dlg, tfVang, "Vàng (Web)");
            if (vang == null) return;
            Integer luotquay = requireInt(dlg, tfLuotQuay, "Lượt quay");
            if (luotquay == null) return;
            Integer eventPt = requireInt(dlg, tfEventPt, "Điểm sự kiện");
            if (eventPt == null) return;
            Integer tichdiem = requireInt(dlg, tfTichDiem, "Tích điểm");
            if (tichdiem == null) return;

            char[] passChars = tfPass.getPassword();
            String password = new String(passChars);
            Arrays.fill(passChars, '\0');

            JsonObject p = new JsonObject();
            if (isEdit) p.addProperty("id", WebAdminCodec.getInt(acc, "id", 0));
            p.addProperty("username", tfUser.getText().trim());
            p.addProperty("password", password);
            p.addProperty("email", tfEmail.getText().trim());
            p.addProperty("active", chkActive.isSelected() ? 1 : 0);
            p.addProperty("ban", chkBan.isSelected());
            p.addProperty("is_admin", chkAdmin.isSelected());
            p.addProperty("admin", adminLv);
            p.addProperty("vip", vip);
            p.addProperty("vnd", vnd);
            p.addProperty("tongnap", tongnap);
            p.addProperty("thoi_vang", thoiVang);
            p.addProperty("vang", vang);
            p.addProperty("luotquay", luotquay);
            p.addProperty("event_point", eventPt);
            p.addProperty("tichdiem", tichdiem);
            apiPost("account_save", p, res -> {
                dlg.dispose();
                refreshData();
            });
        });

        root.add(center, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(btnCancel, btnSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openBalanceDialog(JsonObject acc) {
        int id = WebAdminCodec.getInt(acc, "id", 0);
        String user = WebAdminCodec.getStr(acc, "username", "");
        JDialog dlg = PanelTheme.createDialog(this, "Cộng / Trừ nhanh tài khoản '" + user + "'", 440, 250);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfVnd = PanelTheme.textField("0", 14);
        JTextField tfTong = PanelTheme.textField("0", 14);
        JTextField tfTv = PanelTheme.textField("0", 14);
        JPanel form = PanelTheme.formGrid();
        PanelTheme.addFormRow(form, 0, "Cộng/Trừ VNĐ (số âm để trừ):", tfVnd);
        PanelTheme.addFormRow(form, 1, "Cộng/Trừ Tổng nạp:", tfTong);
        PanelTheme.addFormRow(form, 2, "Cộng/Trừ Thỏi vàng:", tfTv);

        JButton btnOk = PanelTheme.primaryBtn("Áp dụng ngay");
        JButton btnCancel = PanelTheme.ghostBtn("Hủy");
        btnCancel.addActionListener(e -> dlg.dispose());
        btnOk.addActionListener(e -> {
            Integer addVnd = requireInt(dlg, tfVnd, "Cộng/Trừ VNĐ");
            if (addVnd == null) return;
            Integer addTong = requireInt(dlg, tfTong, "Cộng/Trừ Tổng nạp");
            if (addTong == null) return;
            Integer addTv = requireInt(dlg, tfTv, "Cộng/Trừ Thỏi vàng");
            if (addTv == null) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            p.addProperty("add_vnd", addVnd);
            p.addProperty("add_tongnap", addTong);
            p.addProperty("add_thoi_vang", addTv);
            apiPost("account_quick_balance", p, res -> {
                dlg.dispose();
                refreshData();
            });
        });

        root.add(form, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(btnCancel, btnOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private static Integer requireInt(Component parent, JTextField field, String label) {
        Integer v = PanelTheme.tryParseInt(field.getText());
        if (v == null) {
            PanelTheme.alertError(parent, "Giá trị '" + label + "' không hợp lệ hoặc vượt giới hạn số nguyên 32-bit.");
            field.requestFocusInWindow();
        }
        return v;
    }
}
