package view.panels;

import mockdb.IDataStore;
import model.Course;
import model.User;
import view.Theme;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import java.awt.Dimension;
import java.util.List;

/**
 * Base class of the teacher screens under "Courses" (Course info, Students, Announcements, Assignments):
 * they all work on "the current course" of the teacher, shown in a drop-down at the top. The current course
 * is shared: the course chosen in the Courses list or in any of these drop-downs is the one every other
 * course screen opens with.
 */
public abstract class CoursePickerPanel extends BasePanel {
    /** Id of the current course, shared by all teacher course screens (null = none chosen yet). */
    private static String currentCourseId;

    protected final IDataStore store;
    protected final User teacher;
    private final JComboBox<Course> picker = new JComboBox<>();
    private boolean loading = false;

    protected CoursePickerPanel(IDataStore store, User teacher, String title, String subtitle) {
        super(title, subtitle);
        this.store = store;
        this.teacher = teacher;
        Theme.styleCombo(picker);
        picker.setPreferredSize(new Dimension(260, 36));
        picker.addActionListener(e -> {
            if (!loading) {
                Course c = selectedCourse();
                currentCourseId = c == null ? null : c.getId();    // the other course screens follow
                onCourseChanged();
            }
        });
        belowTitle.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        belowTitle.add(Theme.bold("Course"));
        belowTitle.add(picker);
    }

    /** The course currently selected in the drop-down, or null if the teacher has no courses. */
    protected Course selectedCourse() {
        return (Course) picker.getSelectedItem();
    }

    /** Makes a course the current course (used by the Courses list of the teacher). */
    public static void setCurrentCourse(String courseId) {
        currentCourseId = courseId;
    }

    /** The id of the current course, or null. */
    public static String currentCourse() {
        return currentCourseId;
    }

    /** Selects the course with this id in the drop-down (used by the dashboard). */
    public void selectCourse(String courseId) {
        for (int i = 0; i < picker.getItemCount(); i++) {
            if (picker.getItemAt(i).getId().equals(courseId)) {
                picker.setSelectedIndex(i);           // the listener then calls onCourseChanged()
                return;
            }
        }
    }

    /** Called when the selected course (or the data of the course) changed. */
    protected abstract void onCourseChanged();

    /** Reloads the teacher's courses and selects the current course (or the first one if there is none). */
    @Override
    public void refresh() {
        List<Course> courses = store.getCoursesByTeacher(teacher.getId());
        loading = true;
        picker.setModel(new DefaultComboBoxModel<>(courses.toArray(new Course[0])));   // selects the first
        for (Course c : courses) {
            if (c.getId().equals(currentCourseId)) {
                picker.setSelectedItem(c);
            }
        }
        loading = false;
        Course shown = selectedCourse();
        currentCourseId = shown == null ? null : shown.getId();
        onCourseChanged();
    }
}