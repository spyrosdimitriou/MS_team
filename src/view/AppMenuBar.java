package view;

import model.User;
import model.enums.Role;
import view.components.AppDialog;

import javax.swing.BorderFactory;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/**
 * The menu bar at the top of the main window: File (log out, exit) and Help (a short guide for the role of
 * the user, and About). It only calls actions that MainFrame gives it, so it contains no screen logic itself.
 */
public class AppMenuBar extends JMenuBar {
    private static final long serialVersionUID = 1L;

    // colours used in the help texts (the accent blue and the grey of Theme)
    private static final String BLUE = "#4F6BED";
    private static final String GREY = "#6B7280";

    /**
     * @param logOut logs the user out
     * @param parent the window, used to place the pop-ups
     */
    public AppMenuBar(User user, Runnable logOut, Component parent) {
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));

        // ---- File ----
        JMenu file = menu("File", KeyEvent.VK_F);
        file.add(item("Log out", KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK), logOut));
        file.addSeparator();
        file.add(item("Exit", KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK), () -> {
            if (Theme.confirm(parent, "Close MS Classroom? Everything is already saved.")) {
                System.exit(0);
            }
        }));
        add(file);

        // ---- Help ----
        JMenu help = menu("Help", KeyEvent.VK_H);
        help.add(item("How to use", KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0),
                () -> AppDialog.page(parent, "How to use MS Classroom", howTo(user.getRole()))));
        help.add(item("About MS Classroom", null, () -> AppDialog.page(parent, "About MS Classroom", about())));
        add(help);
    }

    /** A top-level menu; Alt + the mnemonic letter opens it from the keyboard. */
    private static JMenu menu(String text, int mnemonic) {
        JMenu m = new JMenu(text);
        m.setMnemonic(mnemonic);
        m.setFont(Theme.font(13, false));
        m.setForeground(Theme.TEXT);
        m.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        return m;
    }

    /** One menu entry with an optional keyboard shortcut. */
    private static JMenuItem item(String text, KeyStroke key, Runnable action) {
        JMenuItem i = new JMenuItem(text);
        i.setFont(Theme.font(13, false));
        i.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 12));
        if (key != null) {
            i.setAccelerator(key);
        }
        i.addActionListener(e -> action.run());
        return i;
    }

    // ---------- the texts (simple HTML: <b> bold, <ul><li> lists) ----------

    /** One menu entry of the guide: its name in blue, then what it is for. */
    private static String entry(String name, String text) {
        return "<p style='margin-top:10px'><b><font color='" + BLUE + "'>" + name + "</font></b><br>" + text + "</p>";
    }

    /** A short grey line, e.g. the introduction. */
    private static String note(String text) {
        return "<p style='margin-top:2px'><font color='" + GREY + "'>" + text + "</font></p>";
    }

    /** The keyboard shortcuts, the same for every role. */
    private static String keyboard() {
        return "<p style='margin-top:14px'><b>Keyboard</b><br><font color='" + GREY + "'>"
                + "Tab / Shift+Tab: move through the screen and the menu &nbsp;&middot;&nbsp; "
                + "Enter: press the selected button<br>"
                + "F1: this help &nbsp;&middot;&nbsp; Ctrl+L: log out &nbsp;&middot;&nbsp; Ctrl+Q: exit</font></p>";
    }

    /** A short guide that fits the role of the logged-in user. */
    private static String howTo(Role role) {
        switch (role) {
            case ADMIN:
                return "<b>Administrator</b>"
                        + note("You set up MS Classroom: the people who use it and the courses they work in.")
                        + entry("Dashboard", "The numbers at a glance and <b>Needs attention</b>: courses without "
                        + "a teacher or students, and users who asked for a new password. Click a card or a line "
                        + "to open it.")
                        + entry("Users", "Add people, <b>Edit</b> a name, username or role, <b>Reset password</b> "
                        + "(this also answers a \"Reset requested\"), or <b>Delete</b> an account. The search box "
                        + "and the role filter help you find someone.")
                        + entry("Courses", "Create a course, <b>Edit</b> its name, <b>Assign teacher</b>, "
                        + "<b>Manage students</b> to enrol them, or <b>Delete</b> it.")
                        + keyboard();
            case TEACHER:
                return "<b>Teacher</b>"
                        + note("Everything for one course is under Courses. Select a course once and every "
                        + "course screen opens with it.")
                        + entry("Dashboard", "Your courses, work waiting for a grade, the next deadlines and the "
                        + "latest announcements. Click anything to open it.")
                        + entry("Courses", "Select a course, then choose:"
                        + "<ul style='margin-top:2px'>"
                        + "<li><b>Course info</b> - what students should know about the course</li>"
                        + "<li><b>Students</b> - who is enrolled, work handed in and average grade</li>"
                        + "<li><b>Announcements</b> - post, edit or delete messages</li>"
                        + "<li><b>Assignments</b> - create and edit work; <b>Grade submissions</b> gives grades "
                        + "and feedback</li></ul>"
                        + "You can also change the course with the drop-down at the top of each screen.")
                        + entry("Calendar", "The deadlines of your courses by day. Drag a deadline to another "
                        + "day to move it (students see the new date). <b>+ Add note</b> or a double-click adds "
                        + "a private note.")
                        + keyboard();
            default:
                return "<b>Student</b>"
                        + note("Your courses, your work and your grades in one place.")
                        + entry("Dashboard", "Your courses, what you still have to hand in and the latest "
                        + "announcements. Click anything to open it.")
                        + entry("My courses", "Select a course to read its information, then choose:"
                        + "<ul style='margin-top:2px'>"
                        + "<li><b>Announcements</b> - messages from your teachers</li>"
                        + "<li><b>Assignments</b> - <b>Open / hand in</b> to read an assignment and send your "
                        + "answer</li>"
                        + "<li><b>Grades</b> - your grades, the feedback and your average</li></ul>"
                        + "<b>All courses</b> in the drop-down at the top shows everything together.")
                        + entry("Calendar", "Your deadlines, coloured by status. Add private notes and drag "
                        + "them to another day.")
                        + keyboard();
        }
    }

    /** The About text: the app, the team and the course. */
    private static String about() {
        return "<b><font size='5'>MS Classroom</font></b> &nbsp;<font color='" + GREY + "'>version 1.0</font>"
                + note("A course management system for administrators, teachers and students.")
                + entry("Team MS", "Spyridon Dimitriou &nbsp;&middot;&nbsp; Melina Rosca")
                + entry("Course", "ITC 2205 Software Engineering Practices, Fall 2026<br>"
                + "DEREE - The American College of Greece")
                + entry("Instructor", "Evgenia Vagianou");
    }
}
