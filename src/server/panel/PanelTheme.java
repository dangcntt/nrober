package server.panel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import server.webadmin.WebAdminCodec;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Hệ thống giao diện Graphite / Carbon Dark Swing siêu nhẹ (0 hiệu ứng blur/GPU, dựng thuần Java2D/GDI).
 * Tái tạo trọn vẹn thẩm mỹ Control Plane gốc mà ăn rất ít RAM & mượt 100% trên VPS Windows Server 2012.
 */
public final class PanelTheme {

    // Graphite / Carbon Hardware Console Palette (khớp admin.css gốc)
    public static final Color BG_APP = new Color(0x090A0D);
    public static final Color BG_SIDEBAR = new Color(0x0C0E12);
    public static final Color BG_SURFACE = new Color(0x11141A);
    public static final Color BG_SURFACE_2 = new Color(0x161A22);
    public static final Color BG_HOVER = new Color(0x1C212B);
    public static final Color BG_INPUT = new Color(0x0B0D12);
    public static final Color BG_ROW_ALT = new Color(0x131720);
    public static final Color BG_SELECT = new Color(0x153047);

    public static final Color BORDER = new Color(0x252B38);
    public static final Color BORDER_SOFT = new Color(0x1B202B);
    public static final Color BORDER_STRONG = new Color(0x343C4E);

    public static final Color TEXT = new Color(0xECEFF4);
    public static final Color TEXT_SEC = new Color(0xB6BECA);
    public static final Color TEXT_MUTED = new Color(0x7C8596);

    public static final Color PRIMARY = new Color(0x0EA5E9);
    public static final Color PRIMARY_HOVER = new Color(0x0284C7);
    public static final Color PRIMARY_SOFT = new Color(0x102A3A);

    public static final Color SUCCESS = new Color(0x10B981);
    public static final Color SUCCESS_SOFT = new Color(0x0F2B24);

    public static final Color WARNING = new Color(0xF59E0B);
    public static final Color WARNING_SOFT = new Color(0x2E220E);

    public static final Color DANGER = new Color(0xEF4444);
    public static final Color DANGER_SOFT = new Color(0x2F1418);

    public static final Font FONT_UI = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_UI_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_HUGE = new Font("Consolas", Font.BOLD, 20);
    public static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);
    public static final Font FONT_MONO_BOLD = new Font("Consolas", Font.BOLD, 12);
    public static final Font FONT_SECTION = new Font("Consolas", Font.BOLD, 10);

    private static final NumberFormat NUM_FMT = NumberFormat.getNumberInstance(Locale.GERMANY);
    private static final Pattern PLAIN_INT_PATTERN = Pattern.compile("^[+-]?\\d+$");
    private static final Pattern DOT_THOUSANDS_PATTERN = Pattern.compile("^[+-]?\\d{1,3}(\\.\\d{3})+$");
    private static final Pattern COMMA_THOUSANDS_PATTERN = Pattern.compile("^[+-]?\\d{1,3}(,\\d{3})+$");

    private PanelTheme() {
    }

    public static void installGlobalUiDefaults() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Panel.background", BG_APP);
        UIManager.put("Panel.foreground", TEXT);
        UIManager.put("OptionPane.background", BG_SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", FONT_UI);
        UIManager.put("OptionPane.buttonFont", FONT_SMALL_BOLD);
        UIManager.put("Button.background", BG_SURFACE_2);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("Button.select", BG_HOVER);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Label.font", FONT_UI);
        UIManager.put("TextField.background", BG_INPUT);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", PRIMARY);
        UIManager.put("TextArea.background", BG_INPUT);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("TextArea.caretForeground", PRIMARY);
        UIManager.put("ComboBox.background", BG_INPUT);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", PRIMARY_SOFT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("CheckBox.background", BG_SURFACE);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("ScrollPane.background", BG_SURFACE);
        UIManager.put("Viewport.background", BG_SURFACE);
        UIManager.put("TabbedPane.background", BG_SURFACE);
        UIManager.put("TabbedPane.foreground", TEXT_SEC);
        UIManager.put("TabbedPane.selected", BG_SURFACE_2);
        UIManager.put("TabbedPane.contentAreaColor", BG_APP);
        UIManager.put("TabbedPane.darkShadow", BORDER);
        UIManager.put("TabbedPane.light", BORDER);
        UIManager.put("TabbedPane.highlight", BORDER);
        UIManager.put("TabbedPane.focus", PRIMARY);
        UIManager.put("SplitPane.background", BG_APP);
        UIManager.put("SplitPaneDivider.border", BorderFactory.createEmptyBorder());
        UIManager.put("ToolTip.background", BG_SURFACE_2);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", new LineBorder(BORDER_STRONG));
    }

    // =========================================================================
    // FORMATTING HELPERS
    // =========================================================================
    public static synchronized String fmtNum(long n) {
        return NUM_FMT.format(n);
    }

    public static String fmtPower(long v) {
        if (v >= 1_000_000_000_000L) return String.format(Locale.US, "%.2f nghìn tỉ", v / 1e12);
        if (v >= 1_000_000_000L) return String.format(Locale.US, "%.2f tỉ", v / 1e9);
        if (v >= 1_000_000L) return String.format(Locale.US, "%.1f tr", v / 1e6);
        return fmtNum(v);
    }

    public static String planetName(int g) {
        switch (g) {
            case 0: return "Trái Đất";
            case 1: return "Namec";
            case 2: return "Xayda";
            case 3: return "Tất cả";
            default: return "Hệ " + g;
        }
    }

    private static String normalizeStrictInt(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        if (PLAIN_INT_PATTERN.matcher(t).matches()) {
            return t;
        }
        if (DOT_THOUSANDS_PATTERN.matcher(t).matches()) {
            return t.replace(".", "");
        }
        if (COMMA_THOUSANDS_PATTERN.matcher(t).matches()) {
            return t.replace(",", "");
        }
        return null;
    }

    public static Integer tryParseInt(String s) {
        String norm = normalizeStrictInt(s);
        if (norm == null) return null;
        try {
            return Integer.parseInt(norm);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long tryParseLong(String s) {
        String norm = normalizeStrictInt(s);
        if (norm == null) return null;
        try {
            return Long.parseLong(norm);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int parseIntSafe(String s, int def) {
        if (s == null) return def;
        try {
            return Integer.parseInt(s.trim().replace(",", "").replace(".", ""));
        } catch (Exception e) {
            return def;
        }
    }

    public static long parseLongSafe(String s, long def) {
        if (s == null) return def;
        try {
            return Long.parseLong(s.trim().replace(",", "").replace(".", ""));
        } catch (Exception e) {
            return def;
        }
    }

    // =========================================================================
    // GRAPHITE DARK COMPONENTS
    // =========================================================================
    public static JPanel card(String title) {
        return card(title, null);
    }

    public static JPanel card(String title, JComponent rightHeader) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(BG_SURFACE);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER_SOFT, 1), new EmptyBorder(12, 14, 12, 14)));
        if (title != null && !title.isEmpty()) {
            JPanel head = new JPanel(new BorderLayout(8, 0));
            head.setOpaque(false);
            head.setBorder(new CompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SOFT), new EmptyBorder(0, 0, 8, 0)));
            JLabel lbl = new JLabel(title);
            lbl.setFont(FONT_UI_BOLD);
            lbl.setForeground(TEXT);
            head.add(lbl, BorderLayout.WEST);
            if (rightHeader != null) {
                head.add(rightHeader, BorderLayout.EAST);
            }
            p.add(head, BorderLayout.NORTH);
        }
        return p;
    }

    public static final class KpiCard extends JPanel {
        private final JLabel lblTitle;
        private final JLabel lblCode;
        private final JLabel lblValue;
        private final JLabel lblSub;
        private final JProgressBar bar;

        public KpiCard(String title, String code, boolean withMeter) {
            super(new BorderLayout(0, 4));
            setBackground(BG_SURFACE);
            setBorder(new CompoundBorder(new LineBorder(BORDER_SOFT, 1), new EmptyBorder(10, 12, 10, 12)));

            JPanel top = new JPanel(new BorderLayout(6, 0));
            top.setOpaque(false);
            lblTitle = new JLabel(title.toUpperCase());
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 10));
            lblTitle.setForeground(TEXT_MUTED);
            lblCode = new JLabel(code);
            lblCode.setFont(FONT_SECTION);
            lblCode.setForeground(TEXT_MUTED);
            lblCode.setOpaque(true);
            lblCode.setBackground(BG_SURFACE_2);
            lblCode.setBorder(new CompoundBorder(new LineBorder(BORDER_SOFT, 1), new EmptyBorder(1, 5, 1, 5)));
            top.add(lblTitle, BorderLayout.WEST);
            top.add(lblCode, BorderLayout.EAST);

            lblValue = new JLabel("—");
            lblValue.setFont(FONT_HUGE);
            lblValue.setForeground(TEXT);

            JPanel bottom = new JPanel(new BorderLayout(0, 4));
            bottom.setOpaque(false);
            lblSub = new JLabel(" ");
            lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblSub.setForeground(TEXT_MUTED);
            bottom.add(lblSub, BorderLayout.NORTH);

            if (withMeter) {
                bar = new JProgressBar(0, 100);
                bar.setPreferredSize(new Dimension(100, 5));
                bar.setBackground(BG_SURFACE_2);
                bar.setForeground(PRIMARY);
                bar.setBorderPainted(false);
                bar.setStringPainted(false);
                bottom.add(bar, BorderLayout.SOUTH);
            } else {
                bar = null;
            }

            add(top, BorderLayout.NORTH);
            add(lblValue, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);
        }

        public void setData(String value, String sub, Color valueColor) {
            lblValue.setText(value != null ? value : "—");
            if (valueColor != null) lblValue.setForeground(valueColor);
            lblSub.setText(sub != null && !sub.isEmpty() ? sub : " ");
        }

        public void setMeter(int pct) {
            if (bar == null) return;
            int v = Math.max(0, Math.min(100, pct));
            bar.setValue(v);
            bar.setForeground(v >= 85 ? DANGER : (v >= 65 ? WARNING : SUCCESS));
        }
    }

    public static JButton button(String text, Color bg, Color fg, Color border) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Color c = getModel().isPressed() ? bg.darker()
                        : (getModel().isRollover() ? brighten(bg, 14) : bg);
                if (!isEnabled()) c = BG_SURFACE_2;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.setColor(isEnabled() ? border : BORDER_SOFT);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(FONT_SMALL_BOLD);
        b.setForeground(fg);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(6, 12, 6, 12));
        return b;
    }

    private static Color brighten(Color c, int delta) {
        return new Color(
                Math.min(255, c.getRed() + delta),
                Math.min(255, c.getGreen() + delta),
                Math.min(255, c.getBlue() + delta)
        );
    }

    public static JButton primaryBtn(String text) {
        return button(text, PRIMARY, Color.WHITE, PRIMARY);
    }

    public static JButton successBtn(String text) {
        return button(text, SUCCESS_SOFT, SUCCESS, new Color(0x1A6B52));
    }

    public static JButton warnBtn(String text) {
        return button(text, WARNING_SOFT, WARNING, new Color(0x7C5414));
    }

    public static JButton dangerBtn(String text) {
        return button(text, DANGER_SOFT, DANGER, new Color(0x7A272D));
    }

    public static JButton ghostBtn(String text) {
        return button(text, BG_SURFACE_2, TEXT, BORDER);
    }

    public static JButton smallBtn(JButton btn) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setBorder(new EmptyBorder(4, 9, 4, 9));
        return btn;
    }

    public static JTextField textField(String initial, int cols) {
        JTextField tf = new JTextField(initial != null ? initial : "", cols);
        styleTextField(tf);
        return tf;
    }

    public static JTextField textField(String placeholderOrText) {
        return textField(placeholderOrText, 16);
    }

    public static JPasswordField passwordField(int cols) {
        JPasswordField pf = new JPasswordField(cols);
        styleTextField(pf);
        return pf;
    }

    public static void styleTextField(JTextField tf) {
        tf.setBackground(BG_INPUT);
        tf.setForeground(TEXT);
        tf.setCaretColor(PRIMARY);
        tf.setFont(FONT_UI);
        tf.setSelectionColor(PRIMARY_SOFT);
        tf.setSelectedTextColor(TEXT);
        tf.setBorder(new CompoundBorder(new LineBorder(BORDER, 1), new EmptyBorder(5, 8, 5, 8)));
    }

    public static JTextArea textArea(String text, int rows, int cols) {
        JTextArea ta = new JTextArea(text != null ? text : "", rows, cols);
        ta.setBackground(BG_INPUT);
        ta.setForeground(TEXT);
        ta.setCaretColor(PRIMARY);
        ta.setFont(FONT_MONO);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setBorder(new EmptyBorder(6, 8, 6, 8));
        return ta;
    }

    public static <T> JComboBox<T> comboBox(T[] items) {
        JComboBox<T> cb = new JComboBox<>(items);
        styleComboBox(cb);
        return cb;
    }

    public static void styleComboBox(JComboBox<?> cb) {
        cb.setBackground(BG_INPUT);
        cb.setForeground(TEXT);
        cb.setFont(FONT_UI);
        cb.setBorder(new LineBorder(BORDER, 1));
        cb.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setBackground(isSelected ? PRIMARY_SOFT : BG_INPUT);
                lbl.setForeground(TEXT);
                lbl.setBorder(new EmptyBorder(4, 8, 4, 8));
                return lbl;
            }
        });
    }

    public static JCheckBox checkBox(String label, boolean selected) {
        JCheckBox cb = new JCheckBox(label, selected);
        cb.setOpaque(false);
        cb.setForeground(TEXT);
        cb.setFont(FONT_UI);
        cb.setFocusPainted(false);
        return cb;
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_SEC);
        l.setFont(FONT_SMALL);
        return l;
    }

    public static JLabel mutedLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(TEXT_MUTED);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        return l;
    }

    public static JLabel badge(String text, Color bg, Color fg) {
        JLabel l = new JLabel(text);
        l.setOpaque(true);
        l.setBackground(bg);
        l.setForeground(fg);
        l.setFont(new Font("Consolas", Font.BOLD, 11));
        l.setBorder(new CompoundBorder(new LineBorder(fg.darker(), 1), new EmptyBorder(2, 7, 2, 7)));
        return l;
    }

    public static JTabbedPane darkTabs() {
        JTabbedPane tp = new JTabbedPane();
        tp.setBackground(BG_SURFACE);
        tp.setForeground(TEXT);
        tp.setFont(FONT_SMALL_BOLD);
        tp.setFocusable(false);
        return tp;
    }

    // =========================================================================
    // DARK TABLE + SCROLL PANE
    // =========================================================================
    public static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (getRowCount() > 0) {
                    Object v = getValueAt(0, columnIndex);
                    if (v instanceof Icon) return Icon.class;
                }
                return Object.class;
            }
        };
    }

    public static JTable darkTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(BG_SURFACE);
        t.setForeground(TEXT);
        t.setSelectionBackground(BG_SELECT);
        t.setSelectionForeground(TEXT);
        t.setGridColor(BORDER_SOFT);
        t.setRowHeight(30);
        t.setFont(FONT_SMALL);
        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(false);

        JTableHeader h = t.getTableHeader();
        h.setBackground(BG_SURFACE_2);
        h.setForeground(TEXT_MUTED);
        h.setFont(new Font("Segoe UI", Font.BOLD, 11));
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(100, 32));
        h.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                l.setBackground(BG_SURFACE_2);
                l.setForeground(TEXT_MUTED);
                l.setFont(new Font("Segoe UI", Font.BOLD, 11));
                l.setBorder(new EmptyBorder(0, 8, 0, 8));
                l.setHorizontalAlignment(SwingConstants.LEFT);
                return l;
            }
        });

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                l.setBackground(isSelected ? BG_SELECT : (row % 2 == 0 ? BG_SURFACE : BG_ROW_ALT));
                l.setForeground(TEXT);
                l.setBorder(new EmptyBorder(0, 8, 0, 8));
                if (value instanceof Icon) {
                    l.setIcon((Icon) value);
                    l.setText("");
                    l.setHorizontalAlignment(SwingConstants.CENTER);
                } else {
                    l.setIcon(null);
                    l.setHorizontalAlignment(SwingConstants.LEFT);
                }
                return l;
            }
        };
        t.setDefaultRenderer(Object.class, cellRenderer);
        t.setDefaultRenderer(Icon.class, cellRenderer);
        return t;
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBackground(BG_SURFACE);
        sp.getViewport().setBackground(view instanceof JPanel ? view.getBackground() : BG_SURFACE);
        sp.setBorder(new LineBorder(BORDER_SOFT, 1));
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.getHorizontalScrollBar().setUnitIncrement(18);
        styleScrollBar(sp.getVerticalScrollBar());
        styleScrollBar(sp.getHorizontalScrollBar());
        return sp;
    }

    public static JScrollPane borderlessScroll(Component view) {
        JScrollPane sp = scroll(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        return sp;
    }

    public static void styleScrollBar(JScrollBar sb) {
        sb.setPreferredSize(new Dimension(8, 8));
        sb.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = BORDER_STRONG;
                trackColor = BG_APP;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return zeroBtn();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return zeroBtn();
            }

            private JButton zeroBtn() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                return b;
            }
        });
    }

    public static void setColWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            if (widths[i] > 0) {
                table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
                if (widths[i] <= 60) {
                    table.getColumnModel().getColumn(i).setMaxWidth(widths[i] + 20);
                }
            }
        }
    }

    public static JPanel flowLeft(Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        p.setOpaque(false);
        for (Component c : comps) p.add(c);
        return p;
    }

    public static JPanel flowRight(Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        p.setOpaque(false);
        for (Component c : comps) p.add(c);
        return p;
    }

    public static JPanel formGrid() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        return p;
    }

    public static void addFormRow(JPanel form, int row, String labelText, Component field) {
        GridBagConstraints c1 = new GridBagConstraints();
        c1.gridx = 0; c1.gridy = row; c1.anchor = GridBagConstraints.WEST;
        c1.insets = new Insets(4, 4, 4, 10);
        JLabel l = label(labelText);
        form.add(l, c1);

        GridBagConstraints c2 = new GridBagConstraints();
        c2.gridx = 1; c2.gridy = row; c2.weightx = 1.0; c2.fill = GridBagConstraints.HORIZONTAL;
        c2.insets = new Insets(4, 0, 4, 4);
        form.add(field, c2);
    }

    public static void addFormPair(JPanel form, int row, String l1, Component f1, String l2, Component f2) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = row; g.insets = new Insets(4, 4, 4, 8); g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.weightx = 0; g.fill = GridBagConstraints.NONE;
        form.add(label(l1), g);
        g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        form.add(f1, g);
        g.gridx = 2; g.weightx = 0; g.fill = GridBagConstraints.NONE; g.insets = new Insets(4, 14, 4, 8);
        form.add(label(l2), g);
        g.gridx = 3; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(4, 0, 4, 4);
        form.add(f2, g);
    }

    public static JDialog createDialog(Component parent, String title, int w, int h) {
        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dlg = owner instanceof Frame
                ? new JDialog((Frame) owner, title, true)
                : (owner instanceof JDialog ? new JDialog((JDialog) owner, title, true) : new JDialog((Frame) null, title, true));
        dlg.getContentPane().setBackground(BG_APP);
        dlg.setLayout(new BorderLayout());
        dlg.setSize(w, h);
        dlg.setLocationRelativeTo(owner);
        return dlg;
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Xác nhận thao tác", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void alertInfo(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void alertError(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }

    // =========================================================================
    // REUSABLE ITEM PICKER DIALOG
    // =========================================================================
    public static void openItemPicker(Component parent, String filterType, Consumer<JsonObject> onSelect) {
        JDialog dlg = createDialog(parent, "Tìm & Chọn Vật Phẩm (Item Template)", 700, 520);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfQ = textField("", 28);
        JButton btnSearch = primaryBtn("Tìm kiếm");
        JPanel top = flowLeft(label("Từ khóa / ID:"), tfQ, btnSearch);
        root.add(top, BorderLayout.NORTH);

        DefaultTableModel model = readOnlyModel("Icon", "ID", "Tên vật phẩm", "Type", "Mô tả");
        JTable tbl = darkTable(model);
        tbl.setRowHeight(32);
        setColWidths(tbl, 44, 58, 220, 55, 260);
        root.add(scroll(tbl), BorderLayout.CENTER);

        List<JsonObject> rows = new ArrayList<>();
        JButton btnPick = primaryBtn("Chọn vật phẩm này");
        JButton btnCancel = ghostBtn("Đóng");
        root.add(flowRight(btnCancel, btnPick), BorderLayout.SOUTH);

        Runnable doSearch = () -> {
            btnSearch.setEnabled(false);
            JsonObject q = new JsonObject();
            q.addProperty("q", tfQ.getText().trim());
            if (filterType != null && !filterType.isEmpty()) q.addProperty("type", filterType);
            q.addProperty("limit", 80);
            PanelBackend.callAsyncPrepared("GET", "lookup_items", q, res -> {
                List<JsonObject> fetched = PanelBackend.toList(res.getAsJsonArray("items"));
                List<Object[]> tableRows = new ArrayList<>(fetched.size());
                for (JsonObject it : fetched) {
                    int ic = WebAdminCodec.getInt(it, "icon_id", -1);
                    tableRows.add(new Object[]{
                            PanelBackend.loadIconById(ic, 24),
                            "#" + WebAdminCodec.getInt(it, "id", 0),
                            WebAdminCodec.getStr(it, "NAME", ""),
                            WebAdminCodec.getInt(it, "TYPE", 0),
                            WebAdminCodec.getStr(it, "description", "")
                    });
                }
                return new Object[]{fetched, tableRows};
            }, prepared -> {
                btnSearch.setEnabled(true);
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
            }, err -> {
                btnSearch.setEnabled(true);
                alertError(dlg, err);
            });
        };

        Runnable pickSelected = () -> {
            int r = tbl.getSelectedRow();
            if (r >= 0 && r < rows.size()) {
                JsonObject chosen = rows.get(r);
                dlg.dispose();
                if (onSelect != null) onSelect.accept(chosen);
            }
        };

        btnSearch.addActionListener(e -> doSearch.run());
        tfQ.addActionListener(e -> doSearch.run());
        btnPick.addActionListener(e -> pickSelected.run());
        btnCancel.addActionListener(e -> dlg.dispose());
        tbl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) pickSelected.run();
            }
        });

        dlg.add(root, BorderLayout.CENTER);
        doSearch.run();
        dlg.setVisible(true);
    }

    // =========================================================================
    // REUSABLE OPTION PICKER DIALOG
    // =========================================================================
    public static void openOptionPicker(Component parent, Consumer<JsonObject> onSelect) {
        JDialog dlg = createDialog(parent, "Tìm & Chọn Chỉ Số (Item Option Template)", 620, 480);
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(BG_APP);
        root.setBorder(new EmptyBorder(12, 14, 12, 14));

        JTextField tfQ = textField("", 28);
        JButton btnSearch = primaryBtn("Lọc");
        root.add(flowLeft(label("ID / Tên Option:"), tfQ, btnSearch), BorderLayout.NORTH);

        DefaultTableModel model = readOnlyModel("ID", "Mẫu hiển thị");
        JTable tbl = darkTable(model);
        setColWidths(tbl, 70, 480);
        root.add(scroll(tbl), BorderLayout.CENTER);

        List<JsonObject> filtered = new ArrayList<>();
        Runnable applyFilter = () -> {
            String kw = tfQ.getText().trim().toLowerCase();
            filtered.clear();
            model.setRowCount(0);
            int count = 0;
            for (JsonObject o : PanelBackend.getOptions()) {
                int id = WebAdminCodec.getInt(o, "id", 0);
                String name = WebAdminCodec.getStr(o, "NAME", "");
                if (!kw.isEmpty() && !String.valueOf(id).equals(kw) && !name.toLowerCase().contains(kw)) {
                    continue;
                }
                filtered.add(o);
                model.addRow(new Object[]{"#" + id, name});
                if (++count >= 150) break;
            }
        };

        JButton btnPick = primaryBtn("Chọn Option");
        JButton btnClose = ghostBtn("Đóng");
        root.add(flowRight(btnClose, btnPick), BorderLayout.SOUTH);

        Runnable pick = () -> {
            int r = tbl.getSelectedRow();
            if (r >= 0 && r < filtered.size()) {
                JsonObject chosen = filtered.get(r);
                dlg.dispose();
                if (onSelect != null) onSelect.accept(chosen);
            }
        };

        btnSearch.addActionListener(e -> applyFilter.run());
        tfQ.addActionListener(e -> applyFilter.run());
        btnPick.addActionListener(e -> pick.run());
        btnClose.addActionListener(e -> dlg.dispose());
        tbl.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) pick.run();
            }
        });

        dlg.add(root, BorderLayout.CENTER);
        PanelBackend.runAsync(() -> {
            PanelBackend.ensureTemplatesLoaded();
            SwingUtilities.invokeLater(applyFilter);
        });
        dlg.setVisible(true);
    }

    // =========================================================================
    // REUSABLE OPTION LIST EDITOR COMPONENT
    // =========================================================================
    public static final class OptionEditorPanel extends JPanel {
        private final boolean withActiveCard;
        private final List<JsonObject> options = new ArrayList<>();
        private final DefaultTableModel model;
        private final JTable table;

        public OptionEditorPanel(boolean withActiveCard) {
            super(new BorderLayout(0, 6));
            this.withActiveCard = withActiveCard;
            setOpaque(false);

            model = withActiveCard
                    ? readOnlyModel("ID", "Hiển thị", "Param", "ActiveCard")
                    : readOnlyModel("ID", "Hiển thị", "Param");
            table = darkTable(model);
            table.setRowHeight(26);
            if (withActiveCard) {
                setColWidths(table, 55, 280, 75, 75);
            } else {
                setColWidths(table, 55, 320, 85);
            }
            JScrollPane sp = scroll(table);
            sp.setPreferredSize(new Dimension(460, 150));

            JButton btnAdd = smallBtn(primaryBtn("+ Thêm Option"));
            JButton btnKgd = smallBtn(ghostBtn("+ KGD (#30)"));
            JButton btnEdit = smallBtn(ghostBtn("Sửa Param"));
            JButton btnDel = smallBtn(dangerBtn("Xóa"));

            btnAdd.addActionListener(e -> openOptionPicker(this, chosen -> {
                int oid = WebAdminCodec.getInt(chosen, "id", 0);
                String val = JOptionPane.showInputDialog(this, "Nhập giá trị Param cho [" + WebAdminCodec.getStr(chosen, "NAME", "") + "]:", "10");
                if (val == null) return;
                Integer parsedParam = tryParseInt(val);
                if (parsedParam == null) {
                    alertError(this, "Giá trị Param không hợp lệ hoặc vượt giới hạn số nguyên 32-bit.");
                    return;
                }
                JsonObject o = new JsonObject();
                o.addProperty("id", oid);
                o.addProperty("param", parsedParam);
                if (withActiveCard) {
                    String ac = JOptionPane.showInputDialog(this, "ActiveCard (0/1/2):", "0");
                    if (ac == null) return;
                    Integer parsedAc = tryParseInt(ac);
                    if (parsedAc == null) {
                        alertError(this, "Giá trị ActiveCard không hợp lệ.");
                        return;
                    }
                    o.addProperty("activeCard", parsedAc);
                }
                options.add(o);
                reloadRows();
            }));

            btnKgd.addActionListener(e -> {
                JsonObject o = new JsonObject();
                o.addProperty("id", 30);
                o.addProperty("param", 0);
                if (withActiveCard) o.addProperty("activeCard", 0);
                options.add(o);
                reloadRows();
            });

            btnEdit.addActionListener(e -> editSelected());
            table.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) editSelected();
                }
            });

            btnDel.addActionListener(e -> {
                int r = table.getSelectedRow();
                if (r >= 0 && r < options.size()) {
                    options.remove(r);
                    reloadRows();
                }
            });

            add(sp, BorderLayout.CENTER);
            add(flowLeft(btnAdd, btnKgd, btnEdit, btnDel), BorderLayout.SOUTH);
        }

        private void editSelected() {
            int r = table.getSelectedRow();
            if (r < 0 || r >= options.size()) return;
            JsonObject o = options.get(r);
            int curP = WebAdminCodec.getInt(o, "param", 0);
            String val = JOptionPane.showInputDialog(this, "Sửa Param cho Option #" + WebAdminCodec.getInt(o, "id", 0) + ":", String.valueOf(curP));
            if (val != null) {
                Integer parsedParam = tryParseInt(val);
                if (parsedParam == null) {
                    alertError(this, "Giá trị Param không hợp lệ hoặc vượt giới hạn số nguyên 32-bit.");
                    return;
                }
                Integer parsedAc = null;
                if (withActiveCard) {
                    int curAc = WebAdminCodec.getInt(o, "activeCard", 0);
                    String ac = JOptionPane.showInputDialog(this, "ActiveCard (0/1/2):", String.valueOf(curAc));
                    if (ac != null) {
                        parsedAc = tryParseInt(ac);
                        if (parsedAc == null) {
                            alertError(this, "Giá trị ActiveCard không hợp lệ.");
                            return;
                        }
                    }
                }
                o.addProperty("param", parsedParam);
                if (parsedAc != null) {
                    o.addProperty("activeCard", parsedAc);
                }
                reloadRows();
            }
        }

        public void setOptions(JsonArray arr) {
            options.clear();
            if (arr != null) {
                for (JsonObject o : PanelBackend.toList(arr)) {
                    JsonObject copy = new JsonObject();
                    int oid = o.has("id") ? WebAdminCodec.getInt(o, "id", 0) : WebAdminCodec.getInt(o, "option_id", 0);
                    copy.addProperty("id", oid);
                    copy.addProperty("param", WebAdminCodec.getInt(o, "param", 0));
                    if (withActiveCard) copy.addProperty("activeCard", WebAdminCodec.getInt(o, "activeCard", 0));
                    options.add(copy);
                }
            }
            reloadRows();
        }

        public JsonArray getOptionsJson() {
            JsonArray arr = new JsonArray();
            for (JsonObject o : options) {
                JsonObject row = new JsonObject();
                row.addProperty("id", WebAdminCodec.getInt(o, "id", 0));
                row.addProperty("param", WebAdminCodec.getInt(o, "param", 0));
                if (withActiveCard) row.addProperty("activeCard", WebAdminCodec.getInt(o, "activeCard", 0));
                arr.add(row);
            }
            return arr;
        }

        private void reloadRows() {
            model.setRowCount(0);
            for (JsonObject o : options) {
                int id = WebAdminCodec.getInt(o, "id", 0);
                int param = WebAdminCodec.getInt(o, "param", 0);
                String label = PanelBackend.formatOption(id, param);
                if (withActiveCard) {
                    model.addRow(new Object[]{"#" + id, label, param, WebAdminCodec.getInt(o, "activeCard", 0)});
                } else {
                    model.addRow(new Object[]{"#" + id, label, param});
                }
            }
        }
    }
}
