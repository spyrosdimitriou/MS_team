package view;

import mockdb.IDataStore;
import view.components.AppIcon;
import model.User;
import model.enums.Role;
import view.components.Icons;
import view.components.RoundedButton;
import view.panels.BasePanel;
import view.panels.CalendarPanel;
import view.panels.CoursePickerPanel;
import view.panels.CoursesPanel;
import view.panels.DashboardPanel;
import view.panels.StudentAnnouncementsPanel;
import view.panels.StudentAssignmentsPanel;
import view.panels.StudentCoursePanel;
import view.panels.StudentCoursesPanel;
import view.panels.StudentGradesPanel;
import view.panels.TeacherAnnouncementsPanel;
import view.panels.TeacherAssignmentsPanel;
import view.panels.TeacherCourseInfoPanel;
import view.panels.TeacherCoursesPanel;
import view.panels.TeacherStudentsPanel;
import view.panels.UsersPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The window after login. It has a white sidebar with the menu of the role of the user and a content
 * area that shows one screen at a time. The menu is the only thing that differs between the roles.
 */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final IDataStore store;
    private final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, BasePanel> screens = new LinkedHashMap<>();
    private final Map<String, String> icons = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final JPanel sidebar = new JPanel();

    public MainFrame(IDataStore store, User user) {
        super("MS Classroom - " + user.getFullName());
        this.store = store;
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(AppIcon.all());

        buildScreens();
        buildSidebar();

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        root.setPreferredSize(new Dimension(1280, 735));   // with the menu bar it fits a laptop screen
        setContentPane(root);
        setJMenuBar(new AppMenuBar(user, this::logOut, this));
        setFocusTraversalPolicy(new TabOrder(this::tabOrder));
        pack();
        setMinimumSize(new Dimension(1000, 640));
        setLocationRelativeTo(null);
        show("Dashboard");
    }

    private void add(String name, String icon, BasePanel screen) {
        screens.put(name, screen);
        icons.put(name, icon);
    }

    /** Screens shown as sub-items of another menu entry (Courses / My courses): sub-item -> its parent. */
    private final Map<String, String> parentOf = new LinkedHashMap<>();
    private boolean groupOpen = false;          // are the sub-items of the group visible?

    private void addSub(String parent, String name, String icon, BasePanel screen) {
        add(name, icon, screen);
        parentOf.put(name, parent);
    }

    /** Which screens a user gets depends only on the role. */
    private void buildScreens() {
        add("Dashboard", "dashboard", new DashboardPanel(store, user, this::open));
        switch (user.getRole()) {
            case ADMIN:
                add("Users", "users", new UsersPanel(store, user));
                add("Courses", "courses", new CoursesPanel(store));
                break;
            case TEACHER:
                // Courses opens a list of the teacher's courses; its sub-items work on the selected course
                add("Courses", "courses", new TeacherCoursesPanel(store, user));
                addSub("Courses", "Course info", "courses", new TeacherCourseInfoPanel(store, user));
                addSub("Courses", "Students", "users", new TeacherStudentsPanel(store, user));
                addSub("Courses", "Announcements", "announcements", new TeacherAnnouncementsPanel(store, user));
                addSub("Courses", "Assignments", "assignments", new TeacherAssignmentsPanel(store, user));
                add("Calendar", "calendar", new CalendarPanel(store, user));
                break;
            default:
                // My courses opens the student's courses; its sub-items show the selected course (or all)
                add("My courses", "courses", new StudentCoursesPanel(store, user));
                addSub("My courses", "Announcements", "announcements", new StudentAnnouncementsPanel(store, user));
                addSub("My courses", "Assignments", "assignments", new StudentAssignmentsPanel(store, user));
                addSub("My courses", "Grades", "grades", new StudentGradesPanel(store, user));
                add("Calendar", "calendar", new CalendarPanel(store, user));
        }
        for (Map.Entry<String, BasePanel> e : screens.entrySet()) {
            content.add(e.getValue(), e.getKey());
        }
    }

    private void buildSidebar() {
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(260, 100));
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER),     // thin line next to the content
                BorderFactory.createEmptyBorder(28, 16, 20, 16)));

        JLabel brand = new JLabel("MS Classroom", new javax.swing.ImageIcon(AppIcon.create(32)), JLabel.LEFT);
        brand.setIconTextGap(12);
        brand.setFont(Theme.font(20, true));
        brand.setForeground(Theme.TEXT);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(30));

        JLabel menu = new JLabel("MENU");
        menu.setFont(Theme.font(11, true));
        menu.setForeground(Theme.MUTED);
        menu.setBorder(BorderFactory.createEmptyBorder(0, 16, 8, 0));
        sidebar.add(menu);

        for (String name : screens.keySet()) {
            boolean sub = parentOf.containsKey(name);
            boolean group = parentOf.containsValue(name);
            NavButton b = new NavButton(name, icons.get(name), sub, group);
            if (group) {
                b.addActionListener(e -> {
                    // a second click on the open group closes it; otherwise it opens and shows its list
                    if (groupOpen && current.equals(name)) {
                        setGroupOpen(false);
                    } else {
                        show(name);
                    }
                });
            } else {
                b.addActionListener(e -> show(name));
            }
            b.setVisible(!sub);                  // sub-items appear when their group is opened
            b.addFocusListener(leaveScreen);
            navButtons.put(name, b);
            sidebar.add(b);
        }
        sidebar.add(Box.createVerticalGlue());
        sidebar.add(userCard());
    }

    private JPanel userCard() {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setOpaque(false);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        card.add(new Avatar(user.getFullName()), BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        // HTML lets a long name continue on a second line instead of being cut with "..."
        JLabel name = new JLabel("<html><body style='width:140px'>" + user.getFullName() + "</body></html>");
        name.setToolTipText(user.getFullName());
        name.setForeground(Theme.TEXT);
        name.setFont(Theme.font(13, true));
        JLabel role = new JLabel(user.getRole().toString());
        role.setForeground(Theme.MUTED);
        role.setFont(Theme.font(12, false));
        text.add(name);
        text.add(role);
        card.add(text, BorderLayout.CENTER);

        JPanel wrap = new JPanel();
        wrap.setOpaque(false);
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setAlignmentX(LEFT_ALIGNMENT);
        wrap.add(card);
        wrap.add(Box.createVerticalStrut(14));
        logoutButton.addActionListener(e -> logOut());
        logoutButton.addFocusListener(leaveScreen);
        wrap.add(logoutButton);
        return wrap;
    }

    private final NavButton logoutButton = new NavButton("Log out", "logout");
    private String current = "Dashboard";     // the screen on show

    /** The Tab order of the window: the screen on show first, then the menu on the left (see TabOrder). */
    private List<java.awt.Component> tabOrder() {
        List<java.awt.Component> order = new ArrayList<>(screens.get(current).tabOrder());
        order.addAll(navButtons.values());
        order.add(logoutButton);
        return order;
    }

    /**
     * When the Tab key leaves the screen and reaches the menu on the left, the light blue row of the
     * screen's table is removed. (Inside the screen the row stays selected, because its Edit / Delete
     * buttons work on the selected row.)
     */
    private final FocusAdapter leaveScreen = new FocusAdapter() {
        @Override
        public void focusGained(FocusEvent e) {
            clearRows(screens.get(current));
        }
    };

    private static void clearRows(java.awt.Container c) {
        for (java.awt.Component k : c.getComponents()) {
            if (k instanceof javax.swing.JTable) {
                ((javax.swing.JTable) k).clearSelection();
            } else if (k instanceof java.awt.Container) {
                clearRows((java.awt.Container) k);
            }
        }
    }

    /** Shows or hides the sub-items of the group (Courses) and turns its arrow. */
    private void setGroupOpen(boolean open) {
        groupOpen = open;
        navButtons.forEach((n, b) -> {
            // the entries move when the group opens or closes, so Swing does not notice that the mouse left
            // the entry it was on; without this, that entry would stay grey ("mouse over") for good
            b.getModel().setRollover(false);
            if (parentOf.containsKey(n)) {
                b.setVisible(open);
            } else if (parentOf.containsValue(n)) {
                b.setOpen(open);
            }
        });
        sidebar.revalidate();
        sidebar.repaint();
    }

    /** Closes this window and shows the login window again (sidebar button and File > Log out). */
    private void logOut() {
        dispose();
        new LoginFrame(store).setVisible(true);
    }

    /** Shows one screen (after reloading its data) and highlights its menu entry. */
    private void show(String name) {
        BasePanel screen = screens.get(name);
        if (screen == null) {
            return;
        }
        Theme.setCourses(store.getAllCourses());      // course colours follow the course list (by name)
        screen.refresh();
        cards.show(content, name);
        current = name;
        navButtons.forEach((n, b) -> {
            b.setActive(n.equals(name));
            b.hideRing();                        // a click opened a screen: no Tab ring left in the menu
        });
        logoutButton.hideRing();
        if (parentOf.containsKey(name) || parentOf.containsValue(name)) {
            setGroupOpen(true);                  // showing Courses or one of its sub-items opens the group
        }
        // the keyboard starts inside the screen (its first field, list or button), not in the menu
        javax.swing.SwingUtilities.invokeLater(() -> {
            java.awt.Component first = getFocusTraversalPolicy().getFirstComponent(this);
            if (first != null && !navButtons.containsValue(first) && first != logoutButton) {
                first.requestFocusInWindow();
            }
        });
    }

    /**
     * Shows a screen and selects something in it (null = nothing): a course id for the teacher screens and
     * the student's My courses, or a role name ("TEACHER", "STUDENT", "ALL") for the Users screen.
     */
    private void open(String name, String selection) {
        show(name);
        BasePanel screen = screens.get(name);
        if (selection == null) {
            return;
        }
        if (screen instanceof CoursePickerPanel) {
            ((CoursePickerPanel) screen).selectCourse(selection);
        } else if (screen instanceof TeacherCoursesPanel) {
            ((TeacherCoursesPanel) screen).selectCourse(selection);
        } else if (screen instanceof StudentCoursesPanel) {
            ((StudentCoursesPanel) screen).selectCourse(selection);
        } else if (screen instanceof StudentCoursePanel) {
            ((StudentCoursePanel) screen).selectCourse(selection);
        } else if (screen instanceof UsersPanel) {
            ((UsersPanel) screen).showRole(selection.equals("ALL") ? null : Role.valueOf(selection));
        }
    }

    /**
     * A flat menu entry of the sidebar with an icon. A sub-item (under Courses) is indented and a little
     * smaller; a group entry (Courses) shows an arrow: right when closed, down when open.
     */
    private static class NavButton extends JButton {
        private static final long serialVersionUID = 1L;

        private final String icon;
        private final boolean sub;
        private final boolean group;
        private boolean active;
        private boolean open;
        private boolean tabbedTo;                // did the Tab key bring the focus here?

        NavButton(String text, String icon) {
            this(text, icon, false, false);
        }

        NavButton(String text, String icon, boolean sub, boolean group) {
            super(text);
            this.icon = icon;
            this.sub = sub;
            this.group = group;
            setFont(Theme.font(sub ? 13 : 14, true));
            setForeground(Theme.NAV_TEXT);
            setHorizontalAlignment(LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, sub ? 66 : 46, 0, 0));
            setFocusPainted(false);
            setRequestFocusEnabled(false);   // a mouse click does not take the focus, so the blue Tab ring
                                             // appears only when the Tab key reaches the entry
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            int height = sub ? 40 : 48;              // includes 2 px of space above and below the pill
            setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            setPreferredSize(new Dimension(220, height));
            RoundedButton.enterPresses(this);
            // the blue ring is shown only when the Tab key (or Shift+Tab) brought the focus here
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    FocusEvent.Cause cause = e.getCause();
                    tabbedTo = cause == FocusEvent.Cause.TRAVERSAL_FORWARD || cause == FocusEvent.Cause.TRAVERSAL_BACKWARD;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    hideRing();
                }
            });
        }

        /** Removes the blue Tab ring (MainFrame calls it on every entry when a screen is opened). */
        void hideRing() {
            tabbedTo = false;
            repaint();
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? Theme.ACCENT : Theme.NAV_TEXT);
            repaint();
        }

        void setOpen(boolean open) {
            this.open = open;
            repaint();
        }

        /** Active entry: light blue pill with blue text. Mouse over: light grey pill. */
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight() - 4;                 // the pill leaves 2 px free above and below
            if (active) {
                g2.setColor(Theme.ACCENT_SOFT);
                g2.fillRoundRect(0, 2, w, h, 12, 12);
            } else if (getModel().isRollover() && getMousePosition() != null) {   // the mouse is really on it
                g2.setColor(Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 2, w, h, 12, 12);
            }
            if (isFocusOwner() && tabbedTo) {    // ring that shows where the Tab key is
                g2.setColor(Theme.ACCENT);
                g2.setStroke(new java.awt.BasicStroke(2f));
                g2.drawRoundRect(1, 3, w - 3, h - 2, 12, 12);
            }
            int size = sub ? 16 : 20;
            Icons.paint(g2, icon, sub ? 38 : 16, (getHeight() - size) / 2, size, active ? Theme.ACCENT : Theme.MUTED);
            if (group) {                    // arrow: > when closed, v when open
                g2.setColor(Theme.MUTED);
                g2.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                int cx = w - 20;
                int cy = getHeight() / 2;
                if (open) {
                    g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                    g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                } else {
                    g2.drawLine(cx - 2, cy - 4, cx + 2, cy);
                    g2.drawLine(cx + 2, cy, cx - 2, cy + 4);
                }
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** A round badge with the initials of the user. */
    private static class Avatar extends JPanel {
        private static final long serialVersionUID = 1L;

        private final String initials;

        Avatar(String fullName) {
            List<String> parts = new ArrayList<>();
            for (String part : fullName.trim().split("\\s+")) {
                if (!part.endsWith(".")) {          // skip titles such as Dr. and Prof.
                    parts.add(part);
                }
            }
            if (parts.isEmpty()) {
                parts.add(fullName);
            }
            String a = parts.get(0).substring(0, 1);
            String b = parts.size() > 1 ? parts.get(parts.size() - 1).substring(0, 1) : "";
            this.initials = (a + b).toUpperCase();
            setOpaque(false);
            setPreferredSize(new Dimension(40, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Theme.ACCENT);
            g2.fillOval(0, 0, 38, 38);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(13, true));
            int w = g2.getFontMetrics().stringWidth(initials);
            g2.drawString(initials, (38 - w) / 2, 24);
            g2.dispose();
        }
    }
}