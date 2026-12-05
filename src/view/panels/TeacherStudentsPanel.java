package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Student;
import model.Submission;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;

import javax.swing.JTable;
import java.util.ArrayList;
import java.util.List;

/** Teacher screen: the students of the selected course with their progress. */
public class TeacherStudentsPanel extends CoursePickerPanel {
    private final ObjectTableModel<Student> model = new ObjectTableModel<Student>()
            .column("Name", Student::getFullName)
            .column("Username", Student::getUsername)
            .column("Work handed in", this::handedIn)
            .column("Average grade", this::average);
    private final DataTable table = new DataTable(model);

    public TeacherStudentsPanel(IDataStore store, User teacher) {
        super(store, teacher, "Students", "");
        table.setEmptyText("No students are enrolled in this course yet.\nThe administrator enrolls students.");
        setContent(Theme.styleTable(table));
    }

    private String handedIn(Student s) {
        Course c = selectedCourse();
        int total = 0;
        int done = 0;
        for (Assignment a : store.getAssignmentsByCourse(c.getId())) {
            total++;
            if (store.findSubmission(a.getId(), s.getId()) != null) {
                done++;
            }
        }
        return done + " / " + total;
    }

    private String average(Student s) {
        Course c = selectedCourse();
        double earned = 0;
        double possible = 0;
        for (Assignment a : store.getAssignmentsByCourse(c.getId())) {
            Submission sub = store.findSubmission(a.getId(), s.getId());
            if (sub != null && sub.isGraded()) {
                earned += sub.getGrade();
                possible += a.getMaxGrade();
            }
        }
        return possible == 0 ? "-" : Math.round(earned / possible * 100) + "%";
    }

    @Override
    protected void onCourseChanged() {
        Course c = selectedCourse();
        List<Student> students = new ArrayList<>();
        if (c != null) {
            for (String id : c.getStudentIds()) {
                User u = store.findUserById(id);
                if (u instanceof Student) {
                    students.add((Student) u);
                }
            }
        }
        model.setItems(students);
    }
}