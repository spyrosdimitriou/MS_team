import mockdb.IDataStore;
import mockdb.impl.DataStoreImpl;
import model.Announcement;
import model.Assignment;
import model.Course;
import model.Note;
import model.Submission;
import model.User;
import model.enums.Role;
import view.LoginFrame;
import view.MainFrame;
import view.Theme;
import view.panels.GradingDialog;
import view.panels.SubmitDialog;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JRootPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Helper tool, NOT part of MS Classroom. It makes the screenshots TC01-TC18 for the report's testing proof
 * (Appendix B) from the sample data, drawing each screen at the screen scale.
 *
 * How to run it (from the project folder, after compiling the app into "out"):
 *   javac -d out -cp out tools/ReportShots.java
 *   java -cp out ReportShots docs/screenshots
 */
public class ReportShots {
    static File out;
    static final double SCALE = 1.25;      // the scale of the screen, so text is measured as on screen

    public static void main(String[] args) throws Exception {
        out = new File(args[0]);
        out.mkdirs();
        SwingUtilities.invokeAndWait(() -> {
            try {
                run();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        System.exit(0);
    }

    static void run() throws Exception {
        Theme.install();
        Path file = Files.createTempFile("msc-shots", ".ser");
        Files.delete(file);
        IDataStore s = new DataStoreImpl(file, true);

        User admin = s.findUserByUsername("admin");
        User teacher = s.getTeachers().get(0);
        User student = s.getStudents().get(0);
        User other = s.getStudents().get(1);

        // ---- the test story, as in Section 6 ----
        // TC03 admin adds a user
        s.addUser(new model.Student(s.nextId("u"), "Anna Papadopoulou", "anna", "anna1234"));
        // TC04 admin creates a course; TC05 assigns the teacher; TC06 enrolls students
        Course testing = new Course(s.nextId("c"), "Software Testing");
        s.addCourse(testing);
        s.assignTeacher(testing.getId(), teacher.getId());
        s.setEnrollments(testing.getId(), List.of(student.getId(), other.getId()));
        // TC08 course information
        s.updateCourseInfo(testing.getId(), "Software Testing covers test planning, unit and integration testing "
                + "and test-driven development.\nLectures: Monday and Wednesday 12:30, room B12.\n"
                + "Grading: two assignments (40%) and a final project (60%).");
        // TC09 announcement
        Announcement ann = new Announcement(s.nextId("n"), testing.getId(), "First lecture on Monday",
                "Welcome to Software Testing! The first lecture is on Monday at 12:30 in room B12. "
                        + "Please bring your laptop with Java installed.");
        s.addAnnouncement(ann);
        // TC10 assignment
        Assignment unitTests = new Assignment(s.nextId("a"), testing.getId(), "Unit tests for a calculator",
                "Write JUnit-style tests for the Calculator class: at least ten test cases, including edge cases.",
                LocalDate.now().plusDays(6), 20);
        s.addAssignment(unitTests);
        // TC14: the hand-in window with the answer typed, before pressing Hand in
        SubmitDialog hand = new SubmitDialog(null, s, student, unitTests);
        hand.pack();
        for (JTextArea area : all(hand.getContentPane(), JTextArea.class)) {
            if (area.isEditable()) {
                area.setText("I wrote twelve test cases: addition, subtraction, division by zero, large numbers ...");
            }
        }
        save(render(hand), "TC14");
        hand.dispose();
        // TC14 hand in; TC11 grade
        Submission sub = new Submission(s.nextId("s"), unitTests.getId(), student.getId(),
                "I wrote twelve test cases: addition, subtraction, division by zero, large numbers ...");
        s.saveSubmission(sub);
        Course se = s.getAllCourses().stream().filter(c -> c.getName().startsWith("Software Engineering")).findFirst().get();
        Assignment proposal = s.getAssignmentsByCourse(se.getId()).get(0);
        Submission graded = new Submission(s.nextId("s"), proposal.getId(), student.getId(),
                "MS Classroom: a course management system for administrators, teachers and students.");
        graded.grade(9, "Clear proposal. Add who the users are in more detail.");
        s.saveSubmission(graded);
        s.saveSubmission(new Submission(s.nextId("s"), proposal.getId(), other.getId(), "Our proposal ..."));
        // TC18 a note
        LocalDate noteDay = LocalDate.now().plusDays(2);
        s.addNote(new Note(s.nextId("m"), student.getId(), noteDay, "Study group for Software Testing at 18:00"));

        // ---- TC01: the start screen of each role ----
        BufferedImage a = frame(new MainFrame(s, admin), null, null);
        BufferedImage t = frame(new MainFrame(s, teacher), null, null);
        BufferedImage st = frame(new MainFrame(s, student), null, null);
        save(side(new String[]{"Administrator", "Teacher", "Student"}, a, t, st), "TC01");

        // ---- TC02: wrong password ----
        LoginFrame login = new LoginFrame(s);
        login.pack();
        field(login, "username", JTextField.class).setText("Evgenia");
        field(login, "password", JPasswordField.class).setText("wrongpass");
        Method signIn = LoginFrame.class.getDeclaredMethod("signIn");
        signIn.setAccessible(true);
        signIn.invoke(login);
        save(render(login), "TC02");
        login.dispose();

        // ---- admin ----
        save(frame(new MainFrame(s, admin), "Users", null, "Anna Papadopoulou"), "TC03");
        save(frame(new MainFrame(s, admin), "Courses", null, "Software Testing"), "TC04");
        // ---- teacher ----
        save(frame(new MainFrame(s, teacher), "Courses", testing.getId()), "TC05");
        save(frame(new MainFrame(s, student), "My courses", testing.getId()), "TC06");
        save(frame(new MainFrame(s, teacher), "Students", testing.getId()), "TC07");
        save(frame(new MainFrame(s, teacher), "Course info", testing.getId()), "TC08");
        save(frame(new MainFrame(s, teacher), "Announcements", testing.getId(), "First lecture on Monday"), "TC09");
        save(frame(new MainFrame(s, student), "Assignments", testing.getId(), "Unit tests for a calculator"), "TC10");
        GradingDialog grading = new GradingDialog(null, s, se, proposal);
        grading.pack();
        field(grading, "grade", JTextField.class).setText("8");               // the teacher types the grade
        List<JTextArea> areas = all(grading.getContentPane(), JTextArea.class);
        for (JTextArea area : areas) {
            if (area.isEditable()) {
                area.setText("Good start. Describe the three user roles in more detail.");   // and feedback
            }
        }
        save(render(grading), "TC11");
        grading.dispose();
        save(frame(new MainFrame(s, student), "My courses", testing.getId()), "TC12");
        save(frame(new MainFrame(s, student), "Announcements", null, "First lecture on Monday"), "TC13");
        save(frame(new MainFrame(s, student), "Grades", null), "TC15");

        // ---- TC16: start again from the saved file ----
        IDataStore again = new DataStoreImpl(file, true);
        save(frame(new MainFrame(again, again.findUserByUsername(student.getUsername())), null, null), "TC16");

        // ---- TC17: calendar of the teacher and of the student ----
        BufferedImage ct = frame(new MainFrame(s, teacher), "Calendar", null);
        BufferedImage cs = frame(new MainFrame(s, student), "Calendar", null);
        save(side(new String[]{"Teacher", "Student"}, ct, cs), "TC17");

        // ---- TC18: the note in the calendar ----
        MainFrame f18 = new MainFrame(s, student);
        f18.pack();
        open(f18, "Calendar", null);
        Object cal = screen(f18, "Calendar");
        Method showDay = cal.getClass().getDeclaredMethod("showDay", LocalDate.class);
        showDay.setAccessible(true);
        showDay.invoke(cal, noteDay);
        save(render(f18), "TC18");
        f18.dispose();
        Files.deleteIfExists(file);
    }

    // ---------- helpers ----------

    static BufferedImage frame(MainFrame f, String screen, String selection, String... selectRow) throws Exception {
        f.pack();
        if (screen != null) {
            open(f, screen, selection);
            if (selectRow.length > 0) {
                JTable table = find((Container) screen(f, screen), JTable.class);
                for (int r = 0; r < table.getRowCount(); r++) {
                    for (int c = 0; c < table.getColumnCount(); c++) {
                        if (String.valueOf(table.getValueAt(r, c)).equals(selectRow[0])) {
                            table.changeSelection(r, 0, false, false);
                        }
                    }
                }
            }
        }
        BufferedImage img = render(f);
        f.dispose();
        return img;
    }

    static void open(MainFrame f, String screen, String selection) throws Exception {
        Method open = MainFrame.class.getDeclaredMethod("open", String.class, String.class);
        open.setAccessible(true);
        open.invoke(f, screen, selection);
    }

    @SuppressWarnings("unchecked")
    static Object screen(MainFrame f, String name) throws Exception {
        Field sf = MainFrame.class.getDeclaredField("screens");
        sf.setAccessible(true);
        return ((Map<String, ?>) sf.get(f)).get(name);
    }

    static <T> T field(Object o, String name, Class<T> type) throws Exception {
        Field fl = o.getClass().getDeclaredField(name);
        fl.setAccessible(true);
        return type.cast(fl.get(o));
    }

    static <T extends Component> T find(Container c, Class<T> type) {
        for (Component k : c.getComponents()) {
            if (type.isInstance(k)) {
                return type.cast(k);
            }
            if (k instanceof Container) {
                T r = find((Container) k, type);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    static <T extends Component> List<T> all(Container c, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component k : c.getComponents()) {
            if (type.isInstance(k)) {
                found.add(type.cast(k));
            }
            if (k instanceof Container) {
                found.addAll(all((Container) k, type));
            }
        }
        return found;
    }

    /** Draws a window's content (with its menu bar) at the screen scale, like a screenshot. */
    static BufferedImage render(Window w) {
        JRootPane root = ((RootPaneContainer) w).getRootPane();
        root.validate();
        int width = root.getWidth();
        int height = root.getHeight();
        BufferedImage img = new BufferedImage((int) Math.round(width * SCALE), (int) Math.round(height * SCALE),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Object hints = java.awt.Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (hints instanceof Map) {
            g.addRenderingHints((Map<?, ?>) hints);
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.scale(SCALE, SCALE);
        root.printAll(g);
        g.dispose();
        return img;
    }

    /** Puts screenshots next to each other, each with a small title above it. */
    static BufferedImage side(String[] titles, BufferedImage... imgs) {
        int gap = 40;
        int label = 70;
        int w = gap * (imgs.length - 1);
        int h = 0;
        for (BufferedImage i : imgs) {
            w += i.getWidth();
            h = Math.max(h, i.getHeight());
        }
        BufferedImage all = new BufferedImage(w, h + label, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = all.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h + label);
        int x = 0;
        for (int n = 0; n < imgs.length; n++) {
            g.setColor(new Color(0x1F2937));
            g.setFont(Theme.font(44, true));
            g.drawString(titles[n], x + 6, 50);
            g.drawImage(imgs[n], x, label, null);
            g.setColor(new Color(0xD1D5DB));
            g.drawRect(x, label, imgs[n].getWidth() - 1, imgs[n].getHeight() - 1);
            x += imgs[n].getWidth() + gap;
        }
        g.dispose();
        return all;
    }

    static void save(BufferedImage img, String name) throws Exception {
        ImageIO.write(img, "png", new File(out, name + ".png"));
        System.out.println("saved " + name + " (" + img.getWidth() + " x " + img.getHeight() + ")");
    }
}
