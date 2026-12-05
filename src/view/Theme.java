package view;

import model.Course;
import view.components.AppDialog;
import view.components.Chip;
import view.components.DataTable;
import view.components.ModernComboUI;
import view.components.ModernScrollBarUI;
import view.components.RoundedBorder;
import view.components.RoundedButton;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/** Colours, fonts and small helpers so that every screen looks the same. */
public final class Theme {
    private Theme() {
    }

    // ---------- palette ----------
    // "Light & airy" look: white sidebar and top bar, very light grey page, white cards with a soft shadow
    public static final Color SIDEBAR = Color.WHITE;
    public static final Color SIDEBAR_HOVER = new Color(0xF1F4FB);
    public static final Color NAV_TEXT = new Color(0x4B5563);
    public static final Color ACCENT = new Color(0x4F6BED);
    public static final Color ACCENT_SOFT = new Color(0xEAEEFF);
    public static final Color BG = new Color(0xF5F7FB);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE6E9F2);
    public static final Color ROW_HOVER = new Color(0xF5F7FD);

    /**
     * Colours of the courses, in the order the courses are listed (by name): the first is purple, the second
     * red, the third blue, the fourth orange, then teal, green, pink and indigo (and again after that).
     */
    private static final Color[] COURSE_COLOURS = {
            new Color(0x8B3FC9),    // purple
            new Color(0xDC2F3A),    // red
            new Color(0x2F6FDE),    // blue
            new Color(0xE8710C),    // orange
            new Color(0x0E9F9D),    // teal
            new Color(0x2F9E44),    // green
            new Color(0xD6336C),    // pink
            new Color(0x4C51BF)};   // indigo

    /** The ids of all courses in the order they are listed, by name (set with setCourses). */
    private static final List<String> COURSE_ORDER = new ArrayList<>();

    /**
     * Remembers all courses of the system in list order (IDataStore.getAllCourses sorts them by name), so
     * every user sees the same colour for the same course. MainFrame calls it each time a screen is shown.
     */
    public static void setCourses(Collection<Course> courses) {
        COURSE_ORDER.clear();
        for (Course c : courses) {
            COURSE_ORDER.add(c.getId());
        }
    }

    /** The colour of a course: its place in the list picks the colour, the same on every screen. */
    public static Color courseColor(String courseId) {
        if (!COURSE_ORDER.contains(courseId)) {          // just created: it gets its place at the next refresh
            COURSE_ORDER.add(courseId);
        }
        return COURSE_COLOURS[COURSE_ORDER.indexOf(courseId) % COURSE_COLOURS.length];
    }

    /** A small dot in the colour of the course, shown before the course name in tables and drop-downs. */
    public static Icon courseDot(String courseId) {
        Color colour = courseColor(courseId);
        return new Icon() {
            @Override
            public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(colour);
                g2.fillOval(x, y + 1, 10, 10);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 10;
            }

            @Override
            public int getIconHeight() {
                return 12;
            }
        };
    }
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color MUTED = new Color(0x6B7280);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color SUCCESS = new Color(0x15803D);
    public static final Color WARNING = new Color(0xB45309);

    // status pill colours: {text colour, background colour}
    private static final Color[] GREEN = {new Color(0x166534), new Color(0xDCFCE7)};
    private static final Color[] BLUE = {new Color(0x1D4ED8), new Color(0xDBEAFE)};
    private static final Color[] PURPLE = {new Color(0x6D28D9), new Color(0xEDE9FE)};
    private static final Color[] AMBER = {new Color(0x92400E), new Color(0xFEF3C7)};
    private static final Color[] RED = {new Color(0x991B1B), new Color(0xFEE2E2)};
    private static final Color[] GREY = {new Color(0x475569), new Color(0xEEF1F8)};

    // Locale.ENGLISH: month and day names stay in English even when Windows is set to Greek
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
    public static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    private static final String FAMILY = pickFamily();

    private static String pickFamily() {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Segoe UI", "SF Pro Text", "Helvetica Neue", "Inter", "Ubuntu", "Noto Sans"}) {
            if (available.contains(f)) {
                return f;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int size, boolean bold) {
        return new Font(FAMILY, bold ? Font.BOLD : Font.PLAIN, size);
    }

    /** Call once before any window is created. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel is fine too
        }
        Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            if (key.toString().endsWith(".font")) {
                UIManager.put(key, new FontUIResource(font(13, false)));
            }
        }
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("CheckBox.background", Color.WHITE);
        UIManager.put("TextField.selectionBackground", ACCENT_SOFT);
        UIManager.put("TextField.selectionForeground", TEXT);
        UIManager.put("TextArea.selectionBackground", ACCENT_SOFT);
        UIManager.put("TextArea.selectionForeground", TEXT);
        UIManager.put("ToolTip.background", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER));
    }

    // ---------- status pills ----------
    /** {text colour, background} for words that are shown as pills, or null for ordinary text. */
    public static Color[] chipColors(String text) {
        if (text == null) {
            return null;
        }
        switch (text) {
            case "Graded":
            case "Teacher":
            case "All graded":
                return GREEN;
            case "Submitted":
            case "Student":
                return BLUE;
            case "Administrator":
            case "My note":
                return PURPLE;
            case "Not submitted":
            case "Reset requested":
            case "Late":
            case "Due today":
            case "Due tomorrow":
                return AMBER;
            case "Overdue":
            case "Missing":
            case "Not assigned":
                return RED;
            case "No submissions":
                return GREY;
            default:
                break;
        }
        if (text.endsWith("to grade")) {
            return AMBER;
        }
        if (text.startsWith("Overdue")) {
            return RED;
        }
        if (text.startsWith("Due in")) {
            return GREY;
        }
        return null;
    }

    /** "Due today", "Due in 3 days", "Overdue by 2 days" ... */
    public static String dueText(LocalDate due) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), due);
        if (days < 0) {
            return "Overdue by " + (-days) + (days == -1 ? " day" : " days");
        }
        if (days == 0) {
            return "Due today";
        }
        if (days == 1) {
            return "Due tomorrow";
        }
        return "Due in " + days + " days";
    }

    // ---------- labels ----------
    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(24, true));
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(13, false));
        l.setForeground(MUTED);
        return l;
    }

    public static JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(13, true));
        l.setForeground(TEXT);
        return l;
    }

    // ---------- buttons ----------
    public static RoundedButton primary(String text) {
        return new RoundedButton(text, RoundedButton.Kind.PRIMARY);
    }

    public static RoundedButton secondary(String text) {
        return new RoundedButton(text, RoundedButton.Kind.SECONDARY);
    }

    public static RoundedButton danger(String text) {
        return new RoundedButton(text, RoundedButton.Kind.DANGER);
    }

    /** Buttons that work on a selected row are greyed out until a row is selected. */
    public static void enableOnSelection(JTable table, JComponent... buttons) {
        Runnable update = () -> {
            boolean selected = table.getSelectedRow() >= 0;
            for (JComponent b : buttons) {
                b.setEnabled(selected);
            }
        };
        table.getSelectionModel().addListSelectionListener(e -> update.run());
        update.run();
    }

    // ---------- inputs ----------
    private static Border fieldBorder(boolean focused) {
        // RoundedBorder (not a plain line) so the right edge is not cut when Windows scales the screen to 125%
        return BorderFactory.createCompoundBorder(
                new RoundedBorder(focused ? ACCENT : BORDER, 8, false),
                BorderFactory.createEmptyBorder(4, 7, 4, 7));
    }

    /** Border, font, size and a blue outline while the field has the keyboard focus. */
    public static <T extends JComponent> T styleField(T field) {
        field.setBorder(fieldBorder(false));
        field.setFont(font(13, false));
        field.setPreferredSize(new Dimension(260, 36));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(fieldBorder(true));
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(fieldBorder(false));
            }
        });
        return field;
    }

    public static void styleCombo(JComboBox<?> combo) {
        ModernComboUI.apply(combo);
    }

    public static JTextArea textArea(int rows, int cols) {
        JTextArea area = new JTextArea(rows, cols);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font(13, false));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        leaveOnTab(area);
        return area;
    }

    /**
     * Makes Tab / Shift+Tab move to the next / previous button or field. Tables and text areas normally keep
     * Tab for themselves (a table moves from cell to cell in a loop, a text area types a tab), so the
     * keyboard user got stuck inside them. null = use the normal Tab keys of the window.
     */
    public static void leaveOnTab(JComponent c) {
        c.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        c.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
    }

    /** Marks a panel that the Tab key stops on (see view.TabOrder). */
    public static final String TAB_STOP = "tabStop";

    /**
     * Makes a clickable panel (a dashboard card, a row, the calendar month) usable with the keyboard:
     * the Tab key stops on it and Enter or Space runs the same action as a mouse click.
     */
    public static void keyboardClick(JComponent c, Runnable action) {
        c.setFocusable(true);
        c.putClientProperty(TAB_STOP, Boolean.TRUE);
        c.getInputMap(JComponent.WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "open");
        c.getInputMap(JComponent.WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("SPACE"), "open");
        c.getActionMap().put("open", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
        c.addFocusListener(new FocusAdapter() {             // redraw so the focus ring appears / disappears
            @Override
            public void focusGained(FocusEvent e) {
                c.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                c.repaint();
            }
        });
    }

    /** The blue ring around a card or row that has the keyboard focus (same idea as on the buttons). */
    public static void paintFocusRing(java.awt.Graphics2D g2, JComponent c, int width, int height, int arc) {
        if (c.isFocusOwner()) {
            g2.setColor(ACCENT);
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.drawRoundRect(1, 1, width - 2, height - 2, arc, arc);
        }
    }

    /**
     * Tab inside a table goes from row to row (one assignment, user, course ... to the next) and Shift+Tab
     * back. After the last row Tab goes on to the next part of the window (the buttons of the screen, see
     * view.TabOrder); before the first row Shift+Tab goes back to the previous field.
     * JTable already sends Tab to the actions "selectNextColumnCell" / "selectPreviousColumnCell";
     * they are replaced here (normally they move from cell to cell in a loop).
     */
    private static void tabThroughRows(JTable table) {
        table.getActionMap().put("selectNextColumnCell", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                int next = table.getSelectedRow() + 1;
                if (next < table.getRowCount()) {
                    table.changeSelection(next, 0, false, false);       // selects the row and scrolls to it
                } else {
                    table.transferFocus();
                }
            }
        });
        table.getActionMap().put("selectPreviousColumnCell", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                int previous = table.getSelectedRow() - 1;
                if (previous >= 0) {
                    table.changeSelection(previous, 0, false, false);
                } else {
                    table.transferFocusBackward();
                }
            }
        });
        // arriving in a table with the keyboard selects its first row, so Tab can continue from there
        table.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (table.getSelectedRow() < 0 && table.getRowCount() > 0) {
                    table.changeSelection(0, 0, false, false);
                }
            }
        });
    }

    public static JScrollPane scroll(JComponent view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setOpaque(false);                       // the rounded border paints the white background itself
        sp.setBorder(new RoundedBorder(BORDER, 14));
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        sp.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 12));
        return sp;
    }

    // ---------- tables ----------
    private static String format(Object value) {
        if (value instanceof LocalDate) {
            return ((LocalDate) value).format(DATE);
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(DATE_TIME);
        }
        return value == null ? "" : value.toString();
    }

    public static JScrollPane styleTable(JTable table) {
        table.setRowHeight(46);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setSelectionBackground(ACCENT_SOFT);
        table.setSelectionForeground(TEXT);
        tabThroughRows(table);

        TableCellRenderer cell = new TableCellRenderer() {
            private final JLabel label = new JLabel();
            private final JPanel chipHolder = new JPanel(new GridBagLayout());

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                Color bg = selected ? ACCENT_SOFT
                        : (t instanceof DataTable && ((DataTable) t).getHoverRow() == row ? ROW_HOVER : Color.WHITE);
                Border border = BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xEEF1F6)),
                        BorderFactory.createEmptyBorder(0, 14, 0, 14));
                String text = format(value);
                Color[] colours = value instanceof String ? chipColors(text) : null;
                if (colours != null) {
                    chipHolder.removeAll();
                    chipHolder.setBackground(bg);
                    chipHolder.setBorder(border);
                    GridBagConstraints gc = new GridBagConstraints();
                    gc.anchor = GridBagConstraints.WEST;
                    gc.weightx = 1;
                    chipHolder.add(new Chip(text, colours[0], colours[1]), gc);
                    return chipHolder;
                }
                label.setText(text);
                // a Course in a cell is shown with the dot of its colour, the same colour as on the dashboard
                label.setIcon(value instanceof Course ? courseDot(((Course) value).getId()) : null);
                label.setIconTextGap(8);
                label.setOpaque(true);
                label.setBackground(bg);
                label.setForeground(TEXT);
                label.setFont(font(13, false));
                label.setBorder(border);
                return label;
            }
        };
        for (Class<?> c : new Class<?>[]{Object.class, String.class, Integer.class, Number.class,
                Double.class, LocalDate.class, LocalDateTime.class}) {
            table.setDefaultRenderer(c, cell);
        }

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(100, 40));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, value, false, false, row, col);
                setBackground(Color.WHITE);
                setForeground(MUTED);
                setFont(font(12, true));
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                        BorderFactory.createEmptyBorder(0, 14, 0, 14)));
                return this;
            }
        });
        return scroll(table);
    }

    // ---------- dialogs ----------
    public static void info(Component parent, String message) {
        AppDialog.message(parent, "MS Classroom", message);
    }

    public static void error(Component parent, String message) {
        AppDialog.message(parent, "Please check", message);
    }

    public static boolean confirm(Component parent, String message) {
        return AppDialog.confirm(parent, "Please confirm", message, "Yes", false);
    }

    /** A confirmation with a red button, for things that cannot be undone. */
    public static boolean confirmDelete(Component parent, String title, String message) {
        return AppDialog.confirm(parent, title, message, "Delete", true);
    }

    /** Builds a form: labels on the left, input components on the right. */
    public static JPanel form(String[] labels, JComponent[] inputs) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        for (int i = 0; i < labels.length; i++) {
            GridBagConstraints lc = new GridBagConstraints();
            lc.gridx = 0;
            lc.gridy = i;
            lc.anchor = GridBagConstraints.NORTHWEST;
            lc.insets = new Insets(i == 0 ? 0 : 14, 0, 0, 16);
            p.add(bold(labels[i]), lc);

            GridBagConstraints ic = new GridBagConstraints();
            ic.gridx = 1;
            ic.gridy = i;
            ic.weightx = 1;
            ic.fill = GridBagConstraints.HORIZONTAL;
            ic.insets = new Insets(i == 0 ? 0 : 14, 0, 0, 0);
            JComponent in = inputs[i];
            p.add(in instanceof JTextArea ? scroll(in) : in, ic);
        }
        return p;
    }

    /**
     * Shows a form in a dialog. The validator returns an error text (shown inside the dialog, which stays
     * open with the values still filled in) or null when everything is fine.
     * Returns true when the user pressed the main button and the input is valid.
     */
    public static boolean askForm(Component parent, String title, JPanel form, Supplier<String> validator) {
        return AppDialog.form(parent, title, "Save", form, validator);
    }

    public static boolean askForm(Component parent, String title, String okText, JPanel form,
                                  Supplier<String> validator) {
        return AppDialog.form(parent, title, okText, form, validator);
    }

    /** Small helper for the quick buttons. */
    public static RoundedButton quick(String text) {
        return secondary(text).compact();
    }
}