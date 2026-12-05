package view.panels;

import mockdb.IDataStore;
import model.Course;
import model.User;
import view.Theme;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * Base class of the student screens under "My courses" (Announcements, Assignments, Grades). A drop-down at
 * the top chooses one course or "All courses". The choice is shared: the course selected in My courses or in
 * any of these drop-downs is the one the other screens open with.
 */
public abstract class StudentCoursePanel extends BasePanel {
    private static final String ALL = "All courses";
    /** Id of the chosen course, shared by the student screens (null = all courses). */
    private static String currentCourseId;

    protected final IDataStore store;
    protected final User student;
    private final JComboBox<Object> picker = new JComboBox<>();
    private boolean loading = false;

    protected StudentCoursePanel(IDataStore store, User student, String title) {
        super(title, "");
        this.store = store;
        this.student = student;
        Theme.styleCombo(picker);
        picker.setPreferredSize(new Dimension(260, 36));
        picker.addActionListener(e -> {
            if (!loading) {
                Object chosen = picker.getSelectedItem();
                currentCourseId = chosen instanceof Course ? ((Course) chosen).getId() : null;
                showCourses();
            }
        });
        belowTitle.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        belowTitle.add(Theme.bold("Course"));
        belowTitle.add(picker);
    }

    /** Makes a course the chosen course (null = all courses); used by the My courses screen. */
    public static void setCurrentCourse(String courseId) {
        currentCourseId = courseId;
    }

    /** Chooses a course and shows it (used by the dashboard). */
    public void selectCourse(String courseId) {
        currentCourseId = courseId;
        refresh();
    }

    /** The courses to show: the chosen course, or all the student's courses. */
    protected List<Course> shownCourses() {
        Object chosen = picker.getSelectedItem();
        if (chosen instanceof Course) {
            return List.of((Course) chosen);
        }
        return store.getCoursesByStudent(student.getId());
    }

    /** Fills the screen with the data of shownCourses(). */
    protected abstract void showCourses();

    /** Reloads the student's courses into the drop-down, selects the chosen course and shows the data. */
    @Override
    public void refresh() {
        List<Object> items = new ArrayList<>();
        items.add(ALL);
        items.addAll(store.getCoursesByStudent(student.getId()));
        loading = true;
        picker.setModel(new DefaultComboBoxModel<>(items.toArray()));       // "All courses" is selected
        for (Object item : items) {
            if (item instanceof Course && ((Course) item).getId().equals(currentCourseId)) {
                picker.setSelectedItem(item);
            }
        }
        loading = false;
        showCourses();
    }
}
