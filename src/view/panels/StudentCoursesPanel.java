package view.panels;

import mockdb.IDataStore;
import model.Course;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;
import view.components.ReaderCard;

import javax.swing.JPanel;
import java.awt.BorderLayout;

/** Student screen: the courses the student is enrolled in. */
public class StudentCoursesPanel extends BasePanel {
    private final IDataStore store;
    private final User student;
    private static final String PLACEHOLDER = "Select a course to read its info.";
    private final ObjectTableModel<Course> model;
    private final ReaderCard info = new ReaderCard(PLACEHOLDER, 190);
    private final DataTable table;

    public StudentCoursesPanel(IDataStore store, User student) {
        super("My courses", "");
        this.store = store;
        this.student = student;
        this.model = new ObjectTableModel<Course>()
                .column("Course", c -> c)               // the Course itself: shown with its colour dot
                .column("Teacher", c -> {
                    User t = c.getTeacherId() == null ? null : store.findUserById(c.getTeacherId());
                    return t == null ? "Not assigned" : t.getFullName();
                })
                .column("Assignments", c -> store.getAssignmentsByCourse(c.getId()).size())
                .column("Announcements", c -> store.getAnnouncementsByCourse(c.getId()).size());
        table = new DataTable(model);
        table.setEmptyText("You are not enrolled in any course yet.\nThe administrator enrolls students.");

        table.getSelectionModel().addListSelectionListener(e -> {
            Course c = model.getSelected(table);
            if (c == null) {
                info.clear();
            } else {
                StudentCoursePanel.setCurrentCourse(c.getId());     // Announcements, Assignments, Grades follow
                User t = c.getTeacherId() == null ? null : store.findUserById(c.getTeacherId());
                info.show(c.getName(), "Course info" + (t == null ? "" : "  -  teacher: " + t.getFullName()),
                        c.getDescription().isEmpty() ? "Your teacher has not added info for this course yet."
                                : c.getDescription());
            }
        });
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(Theme.styleTable(table), BorderLayout.CENTER);
        body.add(info, BorderLayout.SOUTH);
        setContent(body);
    }

    @Override
    public void refresh() {
        model.setItems(store.getCoursesByStudent(student.getId()));
    }

    /** Selects the row of a course, so its info is shown below (used by the course cards of the dashboard). */
    public void selectCourse(String courseId) {
        for (int row = 0; row < table.getRowCount(); row++) {
            Course c = model.getItem(table.convertRowIndexToModel(row));
            if (c.getId().equals(courseId)) {
                table.changeSelection(row, 0, false, false);     // selects the row and scrolls to it
                return;
            }
        }
    }
}