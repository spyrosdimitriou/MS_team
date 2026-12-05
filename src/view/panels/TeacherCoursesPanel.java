package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Submission;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;

import java.util.List;

/**
 * Teacher screen "Courses": the list of the teacher's courses. The course selected here becomes the current
 * course, so Course info, Students, Announcements and Assignments (under Courses in the menu) open with it.
 */
public class TeacherCoursesPanel extends BasePanel {
    private final IDataStore store;
    private final User teacher;
    private final ObjectTableModel<Course> model;
    private final DataTable table;

    public TeacherCoursesPanel(IDataStore store, User teacher) {
        super("Courses", "Select a course, then open Course info, Students, Announcements or Assignments in the menu.");
        this.store = store;
        this.teacher = teacher;
        this.model = new ObjectTableModel<Course>()
                .column("Course", c -> c)                                    // shown with its colour dot
                .column("Students", c -> c.getStudentIds().size())
                .column("Assignments", c -> store.getAssignmentsByCourse(c.getId()).size())
                .column("Grading", this::grading);
        this.table = new DataTable(model);
        table.setEmptyText("You have no courses yet.\nThe administrator assigns them.");
        table.getSelectionModel().addListSelectionListener(e -> {
            Course c = model.getSelected(table);
            if (c != null) {
                CoursePickerPanel.setCurrentCourse(c.getId());               // the course screens follow
            }
        });
        setContent(Theme.styleTable(table));
    }

    /** "2 to grade", "All graded" or "No submissions", like on the Assignments screen. */
    private String grading(Course c) {
        int waiting = 0;
        int handedIn = 0;
        for (Assignment a : store.getAssignmentsByCourse(c.getId())) {
            for (Submission s : store.getSubmissionsByAssignment(a.getId())) {
                handedIn++;
                if (!s.isGraded()) {
                    waiting++;
                }
            }
        }
        if (handedIn == 0) {
            return "No submissions";
        }
        return waiting == 0 ? "All graded" : waiting + " to grade";
    }

    /** Reloads the courses and selects the current course (or the first one). */
    @Override
    public void refresh() {
        List<Course> courses = store.getCoursesByTeacher(teacher.getId());
        model.setItems(courses);
        String current = CoursePickerPanel.currentCourse();
        if (!courses.isEmpty()) {
            selectCourse(current != null ? current : courses.get(0).getId());
        }
    }

    /** Selects the row of a course and makes it the current course (used by the dashboard course cards). */
    public void selectCourse(String courseId) {
        for (int row = 0; row < table.getRowCount(); row++) {
            if (model.getItem(table.convertRowIndexToModel(row)).getId().equals(courseId)) {
                table.changeSelection(row, 0, false, false);
                return;
            }
        }
        if (table.getRowCount() > 0) {
            table.changeSelection(0, 0, false, false);       // the remembered course is not the teacher's
        }
    }
}
