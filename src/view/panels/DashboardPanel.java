package view.panels;

import mockdb.IDataStore;
import model.Announcement;
import model.Assignment;
import model.Course;
import model.Submission;
import model.User;
import model.enums.Role;
import view.Theme;
import view.components.Card;
import view.components.Chip;
import view.components.CourseCard;
import view.components.Icons;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * The home screen: a few numbers that fit the role of the logged in user, a list of things that need
 * attention (click one to jump to the right screen) and the latest announcements.
 */
public class DashboardPanel extends BasePanel {
    private final IDataStore store;
    private final User user;
    private final BiConsumer<String, String> navigate;
    private final JPanel stats = new JPanel(new GridLayout(1, 0, 16, 0));
    private final JPanel lower = new JPanel(new GridLayout(1, 0, 16, 0));

    /**
     * @param navigate opens a screen: called with its name (e.g. "Assignments") and what to select in that
     *                 screen (a course id, or a role name for Users), or null
     */
    public DashboardPanel(IDataStore store, User user, BiConsumer<String, String> navigate) {
        super("Welcome, " + firstName(user.getFullName()), "Today is " + LocalDate.now().format(Theme.LONG_DATE));
        this.store = store;
        this.user = user;
        this.navigate = navigate;

        stats.setOpaque(false);
        lower.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, 18));
        body.setOpaque(false);
        body.add(stats, BorderLayout.NORTH);
        JPanel lowerWrap = new JPanel(new BorderLayout());
        lowerWrap.setOpaque(false);
        lowerWrap.add(lower, BorderLayout.NORTH);
        body.add(lowerWrap, BorderLayout.CENTER);
        setContent(body);
    }

    /** "Dr. Maria Papadopoulou" -> "Maria": titles like Dr. and Prof. are skipped. */
    private static String firstName(String fullName) {
        for (String part : fullName.trim().split("\\s+")) {
            if (!part.endsWith(".")) {
                return part;
            }
        }
        return fullName;
    }

    @Override
    public void refresh() {
        stats.removeAll();
        lower.removeAll();
        List<Announcement> latest = new ArrayList<>();
        switch (user.getRole()) {
            case ADMIN:
                adminView();
                break;
            case TEACHER:
                teacherView(latest);
                break;
            default:
                studentView(latest);
        }
        for (Component c : new Component[]{stats, lower}) {
            ((JPanel) c).revalidate();
            ((JPanel) c).repaint();
        }
    }

    // ---------- admin ----------
    private void adminView() {
        long noTeacher = store.getAllCourses().stream().filter(c -> c.getTeacherId() == null).count();
        // the last value tells the Users screen which role to show ("ALL" = every user)
        stat("users", "Users", String.valueOf(store.getAllUsers().size()), "Users", "ALL");
        stat("users", "Teachers", String.valueOf(store.getTeachers().size()), "Users", Role.TEACHER.name());
        stat("users", "Students", String.valueOf(store.getStudents().size()), "Users", Role.STUDENT.name());
        stat("courses", "Courses", String.valueOf(store.getAllCourses().size()), "Courses", null);

        List<Row> rows = new ArrayList<>();
        for (User u : store.getPasswordResetRequests()) {           // "Forgot your password?" requests first
            rows.add(new Row(u.getFullName(), "Asked for a new password (username: " + u.getUsername() + ")",
                    "Reset requested", "Users"));
        }
        for (Course c : store.getAllCourses()) {
            if (c.getTeacherId() == null) {
                rows.add(new Row(c.getName(), "Has no teacher yet", "Not assigned", "Courses"));
            } else if (c.getStudentIds().isEmpty()) {
                rows.add(new Row(c.getName(), "No students enrolled yet", null, "Courses"));
            }
        }
        lower.add(listCard("Needs attention", rows, "Everything is set up. Nothing needs attention."));
    }

    // ---------- teacher ----------
    private void teacherView(List<Announcement> latest) {
        List<Course> courses = store.getCoursesByTeacher(user.getId());
        List<Row> rows = new ArrayList<>();
        List<CourseCard> tiles = new ArrayList<>();
        for (Course c : courses) {
            latest.addAll(store.getAnnouncementsByCourse(c.getId()));
            int waitingInCourse = 0;
            int handedInCourse = 0;
            for (Assignment a : store.getAssignmentsByCourse(c.getId())) {
                int waiting = 0;
                for (Submission s : store.getSubmissionsByAssignment(a.getId())) {
                    handedInCourse++;
                    if (!s.isGraded()) {
                        waiting++;
                    }
                }
                waitingInCourse += waiting;
                if (waiting > 0) {
                    rows.add(new Row(a.getTitle(), c.getName(), waiting + " to grade", "Assignments", c.getId()));
                }
            }
            // same words as the Courses list: nothing handed in yet, work waiting, or everything graded
            String chip = handedInCourse == 0 ? "No submissions"
                    : waitingInCourse > 0 ? waitingInCourse + " to grade" : "All graded";
            tiles.add(new CourseCard(c.getName(), c.getStudentIds().size() + " students",
                    Theme.courseColor(c.getId()), new String[]{chip},
                    () -> navigate.accept("Courses", c.getId())));
        }
        courseTiles(tiles, "You have no courses yet. The administrator assigns them.");
        lower.add(listCard("To grade", rows, "All caught up. There is no work waiting for a grade."));
        lower.add(deadlinesCard(courses));
        lower.add(newsCard(latest));
    }

    // ---------- student ----------
    private void studentView(List<Announcement> latest) {
        List<Course> courses = store.getCoursesByStudent(user.getId());
        List<Assignment> todo = new ArrayList<>();
        List<CourseCard> tiles = new ArrayList<>();
        for (Course c : courses) {
            latest.addAll(store.getAnnouncementsByCourse(c.getId()));
            int open = 0;
            int overdue = 0;
            double earned = 0;
            double possible = 0;
            for (Assignment a : store.getAssignmentsByCourse(c.getId())) {
                Submission s = store.findSubmission(a.getId(), user.getId());
                if (s == null) {
                    todo.add(a);
                    if (a.isOverdue()) {
                        overdue++;
                    } else {
                        open++;
                    }
                } else if (s.isGraded()) {
                    earned += s.getGrade();
                    possible += a.getMaxGrade();
                }
            }
            // the pills of the course card: what is still to do and the average grade in this course
            List<String> chips = new ArrayList<>();
            if (overdue > 0) {
                chips.add("Overdue");
            }
            if (open > 0) {
                chips.add(open + " to hand in");
            }
            if (possible > 0) {
                chips.add("Average " + Math.round(earned / possible * 100) + "%");
            }
            User t = c.getTeacherId() == null ? null : store.findUserById(c.getTeacherId());
            tiles.add(new CourseCard(c.getName(), t == null ? "No teacher yet" : t.getFullName(),
                    Theme.courseColor(c.getId()), chips.toArray(new String[0]),
                    () -> navigate.accept("My courses", c.getId())));
        }
        courseTiles(tiles, "You are not enrolled in any course yet.");

        todo.sort((x, y) -> x.getDueDate().compareTo(y.getDueDate()));
        List<Row> rows = new ArrayList<>();
        for (Assignment a : todo) {
            Course c = store.findCourseById(a.getCourseId());
            rows.add(new Row(a.getTitle(), c == null ? "" : c.getName(), Theme.dueText(a.getDueDate()), "Assignments",
                    a.getCourseId()));
        }
        lower.add(listCard("To hand in", rows, "Nothing to hand in right now."));
        lower.add(newsCard(latest));
    }

    // ---------- building blocks ----------

    /** Puts up to four course cards in the top row (empty places keep the cards the same width). */
    private void courseTiles(List<CourseCard> tiles, String emptyText) {
        if (tiles.isEmpty()) {
            stats.add(Theme.muted(emptyText));
            return;
        }
        for (int i = 0; i < 4; i++) {
            if (i < tiles.size()) {
                stats.add(tiles.get(i));
            } else {
                JPanel space = new JPanel();
                space.setOpaque(false);
                stats.add(space);
            }
        }
    }
    private static class Row {
        final String title;
        final String meta;
        final String chip;
        final String target;
        final String selection;      // what the target screen should select (e.g. the course), or null

        Row(String title, String meta, String chip, String target) {
            this(title, meta, chip, target, null);
        }

        Row(String title, String meta, String chip, String target, String selection) {
            this.selection = selection;
            this.title = title;
            this.meta = meta;
            this.chip = chip;
            this.target = target;
        }
    }

    private Card listCard(String heading, List<Row> rows, String emptyText) {
        Card card = new Card(new BorderLayout(0, 8));
        card.add(Theme.bold(heading), BorderLayout.NORTH);
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        if (rows.isEmpty()) {
            list.add(Box.createVerticalStrut(6));
            list.add(Theme.muted(emptyText));
        }
        for (int i = 0; i < Math.min(5, rows.size()); i++) {
            list.add(rowComponent(rows.get(i)));
        }
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel rowComponent(Row r) {
        JPanel p = new JPanel(new BorderLayout(10, 0)) {
            /** A light blue background and a ring while the row has the keyboard focus. */
            @Override
            protected void paintComponent(Graphics g) {
                if (isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(Theme.ACCENT_SOFT);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    Theme.paintFocusRing(g2, this, getWidth() - 1, getHeight() - 1, 10);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                javax.swing.BorderFactory.createEmptyBorder(9, 0, 9, 0)));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.bold(r.title));
        text.add(Theme.muted(r.meta));
        p.add(text, BorderLayout.CENTER);
        if (r.chip != null) {
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            right.setOpaque(false);
            right.add(Chip.of(r.chip));
            p.add(right, BorderLayout.EAST);
        }
        p.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 60));
        makeClickable(p, r.target, r.selection);
        return p;
    }

    private Card newsCard(List<Announcement> all) {
        all.sort((a, b) -> b.getPostedAt().compareTo(a.getPostedAt()));
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < Math.min(5, all.size()); i++) {
            Announcement a = all.get(i);
            Course c = store.findCourseById(a.getCourseId());
            rows.add(new Row(a.getTitle(),
                    (c == null ? "" : c.getName() + "  -  ") + a.getPostedAt().format(Theme.DATE_TIME),
                    null, "Announcements", a.getCourseId()));
        }
        return listCard("Latest announcements", rows, "No announcements yet.");
    }

    /** The deadlines of the next two weeks in the given courses. A click opens the calendar. */
    private Card deadlinesCard(List<Course> courses) {
        Set<String> ids = new HashSet<>();
        for (Course c : courses) {
            ids.add(c.getId());
        }
        LocalDate today = LocalDate.now();
        List<Row> rows = new ArrayList<>();
        for (Assignment a : store.getAssignmentsDueBetween(ids, today, today.plusDays(14))) {
            Course c = store.findCourseById(a.getCourseId());
            rows.add(new Row(a.getTitle(), a.getDueDate().format(Theme.DATE) + (c == null ? "" : "  -  " + c.getName()),
                    Theme.dueText(a.getDueDate()), "Calendar"));
        }
        return listCard("Upcoming deadlines (next 14 days)", rows, "No deadlines in the next two weeks.");
    }

    /** Colours of the small icon square of a number card: {icon colour, background}. */
    private static Color[] tone(String icon) {
        switch (icon) {
            case "courses":
                return new Color[]{new Color(0x6D28D9), new Color(0xEDE9FE)};
            case "assignments":
                return new Color[]{new Color(0xB45309), new Color(0xFEF3C7)};
            case "grades":
                return new Color[]{new Color(0x15803D), new Color(0xDCFCE7)};
            case "announcements":
                return new Color[]{new Color(0x0E7490), new Color(0xCFFAFE)};
            default:
                return new Color[]{Theme.ACCENT, Theme.ACCENT_SOFT};
        }
    }

    /** @param selection what the target screen should select (a role for Users), or null */
    private void stat(String icon, String caption, String value, String target, String selection) {
        Card card = new Card(new BorderLayout(14, 0));
        JLabel number = new JLabel(value);
        number.setFont(Theme.font(28, true));
        number.setForeground(Theme.TEXT);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(number);
        text.add(Theme.muted(caption));
        Color[] colours = tone(icon);
        JLabel badge = new JLabel(new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(colours[1]);
                g2.fillRoundRect(x, y, 44, 44, 14, 14);
                Icons.paint(g2, icon, x + 11, y + 11, 22, colours[0]);
                g2.dispose();
            }

            public int getIconWidth() {
                return 44;
            }

            public int getIconHeight() {
                return 44;
            }
        });
        card.add(badge, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        if (target != null) {
            makeClickable(card, target, selection);
        }
        stats.add(card);
    }

    private void makeClickable(JPanel p, String target, String selection) {
        p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Theme.keyboardClick(p, () -> navigate.accept(target, selection));   // Tab stops here, Enter opens
        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                navigate.accept(target, selection);
            }
        };
        p.addMouseListener(click);
        for (Component c : p.getComponents()) {
            c.addMouseListener(click);
            if (c instanceof JPanel) {
                for (Component cc : ((JPanel) c).getComponents()) {
                    cc.addMouseListener(click);
                }
            }
        }
    }
}