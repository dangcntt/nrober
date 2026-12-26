package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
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
 * Phân hệ 06: Quản Lý Bang Hội (Cờ bang, cấp độ, Capsule, quản lý thành viên & chức vụ, giải tán bang).
 */
public final class ClansView extends PanelView {

    private final JTextField tfQuery = PanelTheme.textField("", 22);
    private final DefaultTableModel model = PanelTheme.readOnlyModel(
            "Cờ", "ID", "Tên Bang", "Viết tắt", "Bang Chủ", "Thành viên", "Cấp độ", "Capsule", "Sức mạnh", "Khẩu hiệu"
    );
    private final JTable table = PanelTheme.darkTable(model);
    private final List<JsonObject> rows = new ArrayList<>();

    public ClansView() {
        JButton bSearch = PanelTheme.primaryBtn("Tìm kiếm");
        JButton bDetail = PanelTheme.primaryBtn("Chi tiết & Thành viên");
        JButton bDelete = PanelTheme.dangerBtn("Giải tán Bang");

        JPanel tb = PanelTheme.card(null);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(PanelTheme.flowLeft(PanelTheme.label("Tìm Bang:"), tfQuery, bSearch), BorderLayout.WEST);
        bar.add(PanelTheme.flowRight(bDetail, bDelete), BorderLayout.EAST);
        tb.add(bar, BorderLayout.CENTER);

        table.setRowHeight(32);
        PanelTheme.setColWidths(table, 44, 55, 160, 75, 130, 85, 60, 85, 115, 200);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openSelectedClan();
            }
        });

        bSearch.addActionListener(e -> refreshData());
        tfQuery.addActionListener(e -> refreshData());
        bDetail.addActionListener(e -> openSelectedClan());
        bDelete.addActionListener(e -> {
            JsonObject sel = selectedRow();
            if (sel == null) { toast("Hãy chọn 1 Bang hội.", false); return; }
            int id = WebAdminCodec.getInt(sel, "id", -1);
            String name = WebAdminCodec.getStr(sel, "NAME", "");
            if (PanelTheme.confirm(this, "GIẢI TÁN VĨNH VIỄN Bang hội '" + name + "' (#" + id + ")?")) {
                JsonObject p = new JsonObject();
                p.addProperty("id", id);
                apiPost("clan_delete", p, res -> refreshData());
            }
        });

        add(tb, BorderLayout.NORTH);
        add(PanelTheme.scroll(table), BorderLayout.CENTER);
    }

    private JsonObject selectedRow() {
        int r = table.getSelectedRow();
        return (r >= 0 && r < rows.size()) ? rows.get(r) : null;
    }

    @Override
    public void refreshData() {
        JsonObject q = new JsonObject();
        q.addProperty("q", tfQuery.getText().trim());
        PanelBackend.callAsyncPrepared("GET", "clans_list", q, res -> {
            List<JsonObject> fetched = PanelBackend.toList(res.getAsJsonArray("rows"));
            List<Object[]> tableRows = new ArrayList<>(fetched.size());
            for (JsonObject r : fetched) {
                tableRows.add(new Object[]{
                        PanelBackend.loadIconByFlag(WebAdminCodec.getInt(r, "img_id", -1), WebAdminCodec.getInt(r, "flag_icon_id", -1), 24),
                        "#" + WebAdminCodec.getInt(r, "id", 0),
                        WebAdminCodec.getStr(r, "NAME", ""),
                        WebAdminCodec.getStr(r, "NAME_2", ""),
                        WebAdminCodec.getStr(r, "leader_name", ""),
                        WebAdminCodec.getInt(r, "member_count", 0) + "/" + WebAdminCodec.getInt(r, "max_member", 10) + " (" + WebAdminCodec.getInt(r, "online_count", 0) + " onl)",
                        "Lv." + WebAdminCodec.getInt(r, "LEVEL", 1),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(r, "clan_point", 0)),
                        PanelTheme.fmtPower(WebAdminCodec.getLong(r, "power_point", 0)),
                        WebAdminCodec.getStr(r, "slogan", "")
                });
            }
            return new Object[]{fetched, tableRows};
        }, prepared -> {
            rows.clear();
            model.setRowCount(0);
            @SuppressWarnings("unchecked")
            List<JsonObject> fetched = (List<JsonObject>) prepared[0];
            @SuppressWarnings("unchecked")
            List<Object[]> tableRows = (List<Object[]>) prepared[1];
            rows.addAll(fetched);
            for (Object[] tr : tableRows) {
                model.addRow(tr);
            }
        }, err -> toast(err, false));
    }

    private void openSelectedClan() {
        JsonObject sel = selectedRow();
        if (sel == null) { toast("Hãy chọn 1 Bang hội.", false); return; }
        JsonObject q = new JsonObject();
        q.addProperty("id", WebAdminCodec.getInt(sel, "id", -1));
        apiGet("clan_detail", q, res -> {
            if (res.has("clan") && res.get("clan").isJsonObject()) {
                openClanDialog(res.getAsJsonObject("clan"));
            }
        });
    }

    private void openClanDialog(JsonObject clan) {
        int clanId = WebAdminCodec.getInt(clan, "id", -1);
        JDialog dlg = PanelTheme.createDialog(this, "Chi Tiết Bang Hội #" + clanId + " — " + WebAdminCodec.getStr(clan, "NAME", ""), 760, 560);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfName = PanelTheme.textField(WebAdminCodec.getStr(clan, "NAME", ""), 14);
        JTextField tfName2 = PanelTheme.textField(WebAdminCodec.getStr(clan, "NAME_2", ""), 10);
        JTextField tfSlogan = PanelTheme.textField(WebAdminCodec.getStr(clan, "slogan", ""), 20);
        JTextField tfImg = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(clan, "img_id", 0)), 8);
        JTextField tfLevel = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(clan, "LEVEL", 1)), 8);
        JTextField tfMaxMem = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(clan, "max_member", 10)), 8);
        JTextField tfPoint = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(clan, "clan_point", 0)), 10);
        JTextField tfPower = PanelTheme.textField(String.valueOf(WebAdminCodec.getLong(clan, "power_point", 0)), 14);

        JPanel form = PanelTheme.formGrid();
        PanelTheme.addFormPair(form, 0, "Tên Bang:", tfName, "Viết tắt (NAME_2):", tfName2);
        PanelTheme.addFormPair(form, 1, "Khẩu hiệu:", tfSlogan, "ID Cờ Bang:", tfImg);
        PanelTheme.addFormPair(form, 2, "Cấp độ (1-30):", tfLevel, "Max thành viên (10-50):", tfMaxMem);
        PanelTheme.addFormPair(form, 3, "Điểm Capsule:", tfPoint, "Tổng Sức mạnh:", tfPower);

        JButton bSaveClan = PanelTheme.primaryBtn("Lưu thông tin Bang");
        bSaveClan.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("id", clanId);
            p.addProperty("NAME", tfName.getText().trim());
            p.addProperty("NAME_2", tfName2.getText().trim());
            p.addProperty("slogan", tfSlogan.getText().trim());
            p.addProperty("img_id", PanelTheme.parseIntSafe(tfImg.getText(), 0));
            p.addProperty("LEVEL", PanelTheme.parseIntSafe(tfLevel.getText(), 1));
            p.addProperty("max_member", PanelTheme.parseIntSafe(tfMaxMem.getText(), 10));
            p.addProperty("clan_point", PanelTheme.parseIntSafe(tfPoint.getText(), 0));
            p.addProperty("power_point", PanelTheme.parseLongSafe(tfPower.getText(), 0L));
            apiPost("clan_save", p, res -> refreshData());
        });

        JPanel topCard = PanelTheme.card("Thông tin Bang hội", bSaveClan);
        topCard.add(form, BorderLayout.CENTER);

        // Members table
        DefaultTableModel mMem = PanelTheme.readOnlyModel("Member ID", "Tên nhân vật", "Chức vụ", "Sức mạnh", "Online", "Điểm cống hiến");
        JTable tMem = PanelTheme.darkTable(mMem);
        List<JsonObject> memRows = new ArrayList<>();
        Runnable populateMembers = () -> {
            JsonObject q = new JsonObject();
            q.addProperty("id", clanId);
            apiGet("clan_detail", q, res -> {
                memRows.clear();
                mMem.setRowCount(0);
                if (!res.has("clan") || !res.get("clan").isJsonObject()) return;
                JsonObject c = res.getAsJsonObject("clan");
                for (JsonObject m : PanelBackend.toList(c.getAsJsonArray("members"))) {
                    memRows.add(m);
                    int role = WebAdminCodec.getInt(m, "role", 2);
                    String roleStr = role == 0 ? "Bang Chủ" : (role == 1 ? "Phó Bang" : "Thành viên");
                    mMem.addRow(new Object[]{
                            "#" + WebAdminCodec.getInt(m, "id", 0),
                            WebAdminCodec.getStr(m, "name", ""),
                            roleStr,
                            PanelTheme.fmtPower(WebAdminCodec.getLong(m, "power", 0)),
                            WebAdminCodec.getBool(m, "is_online", false) ? "ONLINE" : "Off",
                            WebAdminCodec.getInt(m, "member_point", 0)
                    });
                }
            });
        };
        for (JsonObject m : PanelBackend.toList(clan.getAsJsonArray("members"))) {
            memRows.add(m);
            int role = WebAdminCodec.getInt(m, "role", 2);
            mMem.addRow(new Object[]{
                    "#" + WebAdminCodec.getInt(m, "id", 0),
                    WebAdminCodec.getStr(m, "name", ""),
                    role == 0 ? "Bang Chủ" : (role == 1 ? "Phó Bang" : "Thành viên"),
                    PanelTheme.fmtPower(WebAdminCodec.getLong(m, "power", 0)),
                    WebAdminCodec.getBool(m, "is_online", false) ? "ONLINE" : "Off",
                    WebAdminCodec.getInt(m, "member_point", 0)
            });
        }

        JButton bSetRole = PanelTheme.smallBtn(PanelTheme.ghostBtn("Đổi chức vụ"));
        JButton bKickMem = PanelTheme.smallBtn(PanelTheme.dangerBtn("Đuổi khỏi Bang"));
        bSetRole.addActionListener(e -> {
            int r = tMem.getSelectedRow();
            if (r < 0 || r >= memRows.size()) return;
            String[] roles = {"0 - Bang Chủ", "1 - Phó Bang", "2 - Thành viên"};
            String chosen = (String) JOptionPane.showInputDialog(dlg, "Chọn chức vụ mới:", "Đổi chức vụ", JOptionPane.PLAIN_MESSAGE, null, roles, roles[2]);
            if (chosen == null) return;
            int roleVal = chosen.startsWith("0") ? 0 : (chosen.startsWith("1") ? 1 : 2);
            JsonObject p = new JsonObject();
            p.addProperty("clan_id", clanId);
            p.addProperty("member_id", WebAdminCodec.getInt(memRows.get(r), "id", -1));
            p.addProperty("cmd", "set_role");
            p.addProperty("role", roleVal);
            apiPost("clan_member_action", p, res -> { populateMembers.run(); refreshData(); });
        });
        bKickMem.addActionListener(e -> {
            int r = tMem.getSelectedRow();
            if (r < 0 || r >= memRows.size()) return;
            int mid = WebAdminCodec.getInt(memRows.get(r), "id", -1);
            if (!PanelTheme.confirm(dlg, "Đuổi thành viên #" + mid + " khỏi Bang hội?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("clan_id", clanId);
            p.addProperty("member_id", mid);
            p.addProperty("cmd", "kick");
            apiPost("clan_member_action", p, res -> { populateMembers.run(); refreshData(); });
        });

        JPanel memCard = PanelTheme.card("Danh sách thành viên", PanelTheme.flowRight(bSetRole, bKickMem));
        memCard.add(PanelTheme.scroll(tMem), BorderLayout.CENTER);

        JButton bClose = PanelTheme.ghostBtn("Đóng");
        bClose.addActionListener(e -> dlg.dispose());

        root.add(topCard, BorderLayout.NORTH);
        root.add(memCard, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bClose), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
