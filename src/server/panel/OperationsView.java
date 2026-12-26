package server.panel;

import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Phân hệ 08: Tỉ Giá, Thông Báo Đầu Game, Duyệt Nạp Thẻ/Bank & Giải Đấu Siêu Hạng.
 */
public final class OperationsView extends PanelView {

    // Sub-tab 1: Rates
    private final JTextField tfExp = PanelTheme.textField("1", 8);
    private final JTextField tfMaxIp = PanelTheme.textField("10", 8);
    private final JTextField tfMaxPl = PanelTheme.textField("500", 8);
    private final JTextField tfWaitSec = PanelTheme.textField("5", 8);
    private final JCheckBox chkTest = PanelTheme.checkBox("Chế độ Test (Manager.TEST)", false);
    private final JCheckBox chkAnnounceExp = PanelTheme.checkBox("Phát thông báo giờ vàng cho toàn server", true);

    // Sub-tab 2: Notify
    private final DefaultTableModel mNotify = PanelTheme.readOnlyModel("ID", "Tiêu đề thông báo", "Nội dung chi tiết");
    private final JTable tNotify = PanelTheme.darkTable(mNotify);
    private final List<JsonObject> notifyRows = new ArrayList<>();

    // Sub-tab 3: Payments
    private final PanelTheme.KpiCard kpiCardPay = new PanelTheme.KpiCard("Tổng Nạp Thẻ", "CARD", false);
    private final PanelTheme.KpiCard kpiBankPay = new PanelTheme.KpiCard("Tổng Chuyển Khoản", "BANK", false);
    private final JTextField tfBonusPct = PanelTheme.textField("0", 5);
    private final DefaultTableModel mCards = PanelTheme.readOnlyModel("ID", "Tài khoản", "Nhà mạng", "Mệnh giá", "Serial / Mã thẻ", "Trạng thái", "Thời gian");
    private final JTable tCards = PanelTheme.darkTable(mCards);
    private final List<JsonObject> cardRows = new ArrayList<>();
    private final DefaultTableModel mBanks = PanelTheme.readOnlyModel("ID", "Tài khoản", "Ngân hàng", "Số tiền", "Nội dung CK", "Trạng thái", "Thời gian");
    private final JTable tBanks = PanelTheme.darkTable(mBanks);
    private final List<JsonObject> bankRows = new ArrayList<>();

    // Sub-tab 4: Super Rank & Top Events
    private final DefaultTableModel mRanks = PanelTheme.readOnlyModel("Hạng", "ID", "Nhân vật", "Vé còn", "Thắng", "Thua");
    private final JTable tRanks = PanelTheme.darkTable(mRanks);
    private final List<JsonObject> rankRows = new ArrayList<>();
    private final DefaultTableModel mTopEv = PanelTheme.readOnlyModel("ID", "Nhân vật", "Thách đấu Whis", "Điểm Sự kiện", "Điểm Máy đấm");
    private final JTable tTopEv = PanelTheme.darkTable(mTopEv);

    public OperationsView() {
        JTabbedPane tabs = PanelTheme.darkTabs();

        // ---- Tab 1: Rates ----
        JPanel pRates = new JPanel(new BorderLayout(0, 12));
        pRates.setBackground(PanelTheme.BG_APP);
        pRates.setBorder(new EmptyBorder(12, 10, 10, 10));
        JPanel fRate = PanelTheme.formGrid();
        PanelTheme.addFormPair(fRate, 0, "Hệ số EXP (RATE_EXP_SERVER 1-127):", tfExp, "Tối đa kết nối / IP:", tfMaxIp);
        PanelTheme.addFormPair(fRate, 1, "Tối đa người chơi Online:", tfMaxPl, "Giây chờ đăng nhập:", tfWaitSec);
        PanelTheme.addFormRow(fRate, 2, "Tùy chọn:", PanelTheme.flowLeft(chkTest, chkAnnounceExp));
        JButton bSaveRates = PanelTheme.primaryBtn("Áp dụng nóng vào Server Runtime");
        bSaveRates.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("rate_exp", PanelTheme.parseIntSafe(tfExp.getText(), 1));
            p.addProperty("max_per_ip", PanelTheme.parseIntSafe(tfMaxIp.getText(), 10));
            p.addProperty("max_player", PanelTheme.parseIntSafe(tfMaxPl.getText(), 500));
            p.addProperty("wait_login_sec", PanelTheme.parseIntSafe(tfWaitSec.getText(), 5));
            p.addProperty("test_mode", chkTest.isSelected());
            p.addProperty("announce", chkAnnounceExp.isSelected());
            apiPost("ops_update_rates", p, res -> refreshData());
        });
        JPanel rateCard = PanelTheme.card("Cấu hình Tỉ Giá EXP & Giới Hạn Server (Áp dụng ngay không cần khởi động lại)", bSaveRates);
        rateCard.add(fRate, BorderLayout.CENTER);
        pRates.add(rateCard, BorderLayout.NORTH);
        tabs.addTab("Tỉ Giá & Giới Hạn", pRates);

        // ---- Tab 2: Notify ----
        JPanel pNoti = new JPanel(new BorderLayout(0, 10));
        pNoti.setBackground(PanelTheme.BG_APP);
        pNoti.setBorder(new EmptyBorder(10, 8, 8, 8));
        JButton bNewNoti = PanelTheme.primaryBtn("+ Thêm thông báo");
        JButton bEditNoti = PanelTheme.ghostBtn("Sửa");
        JButton bDelNoti = PanelTheme.dangerBtn("Xóa");
        bNewNoti.addActionListener(e -> openNotifyDialog(null));
        bEditNoti.addActionListener(e -> {
            int r = tNotify.getSelectedRow();
            if (r >= 0 && r < notifyRows.size()) openNotifyDialog(notifyRows.get(r));
        });
        bDelNoti.addActionListener(e -> {
            int r = tNotify.getSelectedRow();
            if (r < 0 || r >= notifyRows.size()) return;
            int id = WebAdminCodec.getInt(notifyRows.get(r), "id", 0);
            if (!PanelTheme.confirm(this, "Xóa bảng thông báo #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("id", id);
            apiPost("ops_notify_delete", p, res -> refreshData());
        });
        PanelTheme.setColWidths(tNotify, 60, 220, 560);
        pNoti.add(PanelTheme.flowLeft(bNewNoti, bEditNoti, bDelNoti), BorderLayout.NORTH);
        pNoti.add(PanelTheme.scroll(tNotify), BorderLayout.CENTER);
        tabs.addTab("Bảng Thông Báo Đầu Game", pNoti);

        // ---- Tab 3: Payments (Cards + Bank) ----
        JPanel pPay = new JPanel(new BorderLayout(0, 10));
        pPay.setBackground(PanelTheme.BG_APP);
        pPay.setBorder(new EmptyBorder(10, 8, 8, 8));

        JPanel payKpi = new JPanel(new GridLayout(1, 2, 10, 0));
        payKpi.setOpaque(false);
        payKpi.add(kpiCardPay);
        payKpi.add(kpiBankPay);

        JTabbedPane paySub = PanelTheme.darkTabs();
        JButton bAppCard = PanelTheme.smallBtn(PanelTheme.successBtn("Duyệt & Cộng tiền Thẻ"));
        JButton bRejCard = PanelTheme.smallBtn(PanelTheme.dangerBtn("Từ chối Thẻ"));
        bAppCard.addActionListener(e -> runPayAction("approve_card", tCards, cardRows));
        bRejCard.addActionListener(e -> runPayAction("reject_card", tCards, cardRows));
        JPanel cardWrap = new JPanel(new BorderLayout(0, 6));
        cardWrap.setBackground(PanelTheme.BG_SURFACE);
        cardWrap.setBorder(new EmptyBorder(6, 6, 6, 6));
        cardWrap.add(PanelTheme.flowLeft(PanelTheme.label("Khuyến mãi nạp (%):"), tfBonusPct, bAppCard, bRejCard), BorderLayout.NORTH);
        cardWrap.add(PanelTheme.scroll(tCards), BorderLayout.CENTER);
        paySub.addTab("Đơn Nạp Thẻ Cào (napthe)", cardWrap);

        JButton bAppBank = PanelTheme.smallBtn(PanelTheme.successBtn("Duyệt & Cộng tiền Bank"));
        JButton bRejBank = PanelTheme.smallBtn(PanelTheme.dangerBtn("Từ chối Bank"));
        bAppBank.addActionListener(e -> runPayAction("approve_bank", tBanks, bankRows));
        bRejBank.addActionListener(e -> runPayAction("reject_bank", tBanks, bankRows));
        JPanel bankWrap = new JPanel(new BorderLayout(0, 6));
        bankWrap.setBackground(PanelTheme.BG_SURFACE);
        bankWrap.setBorder(new EmptyBorder(6, 6, 6, 6));
        bankWrap.add(PanelTheme.flowLeft(bAppBank, bRejBank, PanelTheme.mutedLabel("(Áp dụng chung % khuyến mãi ở tab Thẻ cào)")), BorderLayout.NORTH);
        bankWrap.add(PanelTheme.scroll(tBanks), BorderLayout.CENTER);
        paySub.addTab("Chuyển Khoản Ngân Hàng (bank_transfers)", bankWrap);

        pPay.add(payKpi, BorderLayout.NORTH);
        pPay.add(paySub, BorderLayout.CENTER);
        tabs.addTab("Duyệt Nạp Thẻ / Bank", pPay);

        // ---- Tab 4: Super Rank & Top Event ----
        JPanel pRank = new JPanel(new BorderLayout(0, 10));
        pRank.setBackground(PanelTheme.BG_APP);
        pRank.setBorder(new EmptyBorder(10, 8, 8, 8));

        JButton bEditRank = PanelTheme.smallBtn(PanelTheme.primaryBtn("Sửa Hạng / Vé"));
        JButton bGiftAll = PanelTheme.smallBtn(PanelTheme.successBtn("Tặng vé Siêu Hạng toàn SV"));
        JButton bRefreshTops = PanelTheme.smallBtn(PanelTheme.ghostBtn("Làm mới BXH Server"));
        JButton bDelRank = PanelTheme.smallBtn(PanelTheme.dangerBtn("Xóa khỏi BXH"));

        bEditRank.addActionListener(e -> {
            int r = tRanks.getSelectedRow();
            if (r < 0 || r >= rankRows.size()) { toast("Chọn 1 đấu thủ trong bảng.", false); return; }
            openRankDialog(rankRows.get(r));
        });
        bGiftAll.addActionListener(e -> {
            String s = JOptionPane.showInputDialog(this, "Số vé tặng thêm cho toàn bộ người chơi Siêu Hạng:", "3");
            if (s == null) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "gift_tickets_all");
            p.addProperty("tickets", Math.max(1, PanelTheme.parseIntSafe(s, 3)));
            apiPost("ops_super_rank_action", p, res -> refreshData());
        });
        bRefreshTops.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "refresh_tops");
            apiPost("ops_super_rank_action", p, res -> refreshData());
        });
        bDelRank.addActionListener(e -> {
            int r = tRanks.getSelectedRow();
            if (r < 0 || r >= rankRows.size()) return;
            int id = WebAdminCodec.getInt(rankRows.get(r), "id", 0);
            if (!PanelTheme.confirm(this, "Xóa mục Siêu Hạng #" + id + "?")) return;
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "delete");
            p.addProperty("id", id);
            apiPost("ops_super_rank_action", p, res -> refreshData());
        });

        JTabbedPane rankTabs = PanelTheme.darkTabs();
        JPanel srPane = new JPanel(new BorderLayout(0, 6));
        srPane.setBackground(PanelTheme.BG_SURFACE);
        srPane.setBorder(new EmptyBorder(6, 6, 6, 6));
        srPane.add(PanelTheme.flowLeft(bEditRank, bGiftAll, bRefreshTops, bDelRank), BorderLayout.NORTH);
        srPane.add(PanelTheme.scroll(tRanks), BorderLayout.CENTER);
        rankTabs.addTab("Giải Đấu Siêu Hạng", srPane);
        rankTabs.addTab("Top Thách Đấu Whis & Sự Kiện", PanelTheme.scroll(tTopEv));

        pRank.add(rankTabs, BorderLayout.CENTER);
        tabs.addTab("Siêu Hạng & BXH Sự Kiện", pRank);

        add(tabs, BorderLayout.CENTER);
    }

    private void runPayAction(String cmd, JTable tbl, List<JsonObject> src) {
        int r = tbl.getSelectedRow();
        if (r < 0 || r >= src.size()) { toast("Hãy chọn 1 giao dịch trong bảng.", false); return; }
        int id = WebAdminCodec.getInt(src.get(r), "id", 0);
        Integer bonus = PanelTheme.tryParseInt(tfBonusPct.getText());
        if (bonus == null || bonus < 0 || bonus > 500) {
            PanelTheme.alertError(this, "Tỉ lệ khuyến mãi (bonus_percent) không hợp lệ (chỉ nhập số nguyên từ 0 đến 500%).");
            tfBonusPct.requestFocusInWindow();
            return;
        }
        if (!PanelTheme.confirm(this, "Thực hiện [" + cmd + "] cho giao dịch #" + id + " (KM +" + bonus + "%)?")) return;
        JsonObject p = new JsonObject();
        p.addProperty("cmd", cmd);
        p.addProperty("id", id);
        p.addProperty("bonus_percent", bonus);
        apiPost("ops_payment_action", p, res -> refreshData());
    }

    @Override
    public void refreshData() {
        apiGet("ops_overview", new JsonObject(), res -> {
            if (res.has("rates") && res.get("rates").isJsonObject()) {
                JsonObject rt = res.getAsJsonObject("rates");
                tfExp.setText(String.valueOf(WebAdminCodec.getInt(rt, "rate_exp", 1)));
                tfMaxIp.setText(String.valueOf(WebAdminCodec.getInt(rt, "max_per_ip", 10)));
                tfMaxPl.setText(String.valueOf(WebAdminCodec.getInt(rt, "max_player", 500)));
                tfWaitSec.setText(String.valueOf(WebAdminCodec.getInt(rt, "wait_login_sec", 5)));
                chkTest.setSelected(WebAdminCodec.getBool(rt, "test_mode", false));
            }

            notifyRows.clear();
            mNotify.setRowCount(0);
            for (JsonObject n : PanelBackend.toList(res.getAsJsonArray("notifies"))) {
                notifyRows.add(n);
                mNotify.addRow(new Object[]{"#" + WebAdminCodec.getInt(n, "id", 0), WebAdminCodec.getStr(n, "name", ""), WebAdminCodec.getStr(n, "text", "")});
            }

            if (res.has("pay_stats") && res.get("pay_stats").isJsonObject()) {
                JsonObject ps = res.getAsJsonObject("pay_stats");
                kpiCardPay.setData(PanelTheme.fmtNum(WebAdminCodec.getLong(ps, "total_card_vnd", 0)) + " đ",
                        "Chờ duyệt: " + WebAdminCodec.getLong(ps, "pending_cards", 0) + " đơn", PanelTheme.WARNING);
                kpiBankPay.setData(PanelTheme.fmtNum(WebAdminCodec.getLong(ps, "total_bank_vnd", 0)) + " đ",
                        "Chờ duyệt: " + WebAdminCodec.getLong(ps, "pending_banks", 0) + " giao dịch", PanelTheme.SUCCESS);
            }

            cardRows.clear();
            mCards.setRowCount(0);
            for (JsonObject c : PanelBackend.toList(res.getAsJsonArray("cards"))) {
                cardRows.add(c);
                int st = WebAdminCodec.getInt(c, "status", 0);
                mCards.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(c, "id", 0),
                        WebAdminCodec.getStr(c, "user_nap", ""),
                        WebAdminCodec.getStr(c, "telco", ""),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(c, "amount", 0)),
                        WebAdminCodec.getStr(c, "serial", "") + " / " + WebAdminCodec.getStr(c, "code", ""),
                        st == 1 ? "ĐÃ DUYỆT" : (st == 2 ? "TỪ CHỐI" : "CHỜ DUYỆT"),
                        WebAdminCodec.getStr(c, "created_at", "")
                });
            }

            bankRows.clear();
            mBanks.setRowCount(0);
            for (JsonObject b : PanelBackend.toList(res.getAsJsonArray("banks"))) {
                bankRows.add(b);
                int cr = WebAdminCodec.getInt(b, "is_credited", 0);
                mBanks.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(b, "id", 0),
                        WebAdminCodec.getStr(b, "username", ""),
                        WebAdminCodec.getStr(b, "sender_bank_name", ""),
                        PanelTheme.fmtNum(WebAdminCodec.getLong(b, "amount", 0)),
                        WebAdminCodec.getStr(b, "description", ""),
                        cr == 1 ? "ĐÃ CỘNG" : (cr == 2 ? "TỪ CHỐI" : "CHỜ DUYỆT"),
                        WebAdminCodec.getStr(b, "created_at", "")
                });
            }

            rankRows.clear();
            mRanks.setRowCount(0);
            for (JsonObject sr : PanelBackend.toList(res.getAsJsonArray("super_ranks"))) {
                rankRows.add(sr);
                mRanks.addRow(new Object[]{
                        "TOP " + WebAdminCodec.getInt(sr, "rank", 0),
                        "#" + WebAdminCodec.getInt(sr, "id", 0),
                        WebAdminCodec.getStr(sr, "name", "") + " (PL #" + WebAdminCodec.getInt(sr, "player_id", 0) + ")",
                        WebAdminCodec.getInt(sr, "ticket", 0),
                        WebAdminCodec.getInt(sr, "win", 0),
                        WebAdminCodec.getInt(sr, "lose", 0)
                });
            }

            mTopEv.setRowCount(0);
            for (JsonObject te : PanelBackend.toList(res.getAsJsonArray("top_events"))) {
                mTopEv.addRow(new Object[]{
                        "#" + WebAdminCodec.getInt(te, "id", 0),
                        WebAdminCodec.getStr(te, "name", ""),
                        WebAdminCodec.getInt(te, "thachdauwhis", 0),
                        WebAdminCodec.getInt(te, "point_sukien", 0),
                        WebAdminCodec.getInt(te, "point_maydam", 0)
                });
            }
        });
    }

    private void openNotifyDialog(JsonObject existing) {
        JDialog dlg = PanelTheme.createDialog(this, existing == null ? "Thêm thông báo đầu game" : "Sửa thông báo #" + WebAdminCodec.getInt(existing, "id", 0), 520, 340);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfName = PanelTheme.textField(existing != null ? WebAdminCodec.getStr(existing, "name", "") : "", 24);
        JTextArea taText = PanelTheme.textArea(existing != null ? WebAdminCodec.getStr(existing, "text", "") : "", 7, 36);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Tiêu đề:", tfName);

        JButton bSave = PanelTheme.primaryBtn("Lưu & Nạp vào Server");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bSave.addActionListener(e -> {
            JsonObject p = new JsonObject();
            if (existing != null) p.addProperty("id", WebAdminCodec.getInt(existing, "id", 0));
            p.addProperty("name", tfName.getText().trim());
            p.addProperty("text", taText.getText().trim());
            apiPost("ops_notify_save", p, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(f, BorderLayout.NORTH);
        root.add(PanelTheme.scroll(taText), BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bSave), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }

    private void openRankDialog(JsonObject sr) {
        int id = WebAdminCodec.getInt(sr, "id", 0);
        JDialog dlg = PanelTheme.createDialog(this, "Sửa Siêu Hạng: " + WebAdminCodec.getStr(sr, "name", ""), 420, 260);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(PanelTheme.BG_APP);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JTextField tfRank = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(sr, "rank", 1)), 10);
        JTextField tfTicket = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(sr, "ticket", 3)), 10);
        JTextField tfWin = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(sr, "win", 0)), 10);
        JTextField tfLose = PanelTheme.textField(String.valueOf(WebAdminCodec.getInt(sr, "lose", 0)), 10);
        JPanel f = PanelTheme.formGrid();
        PanelTheme.addFormRow(f, 0, "Thứ hạng (Rank):", tfRank);
        PanelTheme.addFormRow(f, 1, "Số vé thi đấu:", tfTicket);
        PanelTheme.addFormRow(f, 2, "Số trận Thắng:", tfWin);
        PanelTheme.addFormRow(f, 3, "Số trận Thua:", tfLose);

        JButton bOk = PanelTheme.primaryBtn("Lưu");
        JButton bCancel = PanelTheme.ghostBtn("Hủy");
        bCancel.addActionListener(e -> dlg.dispose());
        bOk.addActionListener(e -> {
            JsonObject p = new JsonObject();
            p.addProperty("cmd", "save");
            p.addProperty("id", id);
            p.addProperty("rank", PanelTheme.parseIntSafe(tfRank.getText(), 1));
            p.addProperty("ticket", PanelTheme.parseIntSafe(tfTicket.getText(), 3));
            p.addProperty("win", PanelTheme.parseIntSafe(tfWin.getText(), 0));
            p.addProperty("lose", PanelTheme.parseIntSafe(tfLose.getText(), 0));
            apiPost("ops_super_rank_action", p, res -> { dlg.dispose(); refreshData(); });
        });

        root.add(f, BorderLayout.CENTER);
        root.add(PanelTheme.flowRight(bCancel, bOk), BorderLayout.SOUTH);
        dlg.add(root);
        dlg.setVisible(true);
    }
}
