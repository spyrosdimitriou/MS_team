package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Submission;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** Student screen: the graded work of the chosen course (or all courses) with feedback, and the average. */
public class StudentGradesPanel extends StudentCoursePanel {

    private static class Row {
        final Course course;
        final Assignment assignment;
        final Submission submission;

        Row(Course course, Assignment assignment, Submission submission) {
            this.course = course;
            this.assignment = assignment;
            this.submission = submission;
        }
    }

    private final ObjectTableModel<Row> model = new ObjectTableModel<Row>()
            .column("Course", r -> r.course)                 // shown with its colour dot
            .column("Assignment", r -> r.assignment.getTitle())
            .column("Grade", r -> trim(r.submission.getGrade()) + " / " + r.assignment.getMaxGrade())
            .column("Percent", r -> Math.round(r.submission.getGrade() / r.assignment.getMaxGrade() * 100) + "%")
            .column("Feedback", r -> r.submission.getFeedback() == null ? "" : r.submission.getFeedback());
    private final JLabel average = new JLabel();

    public StudentGradesPanel(IDataStore store, User student) {
        super(store, student, "My grades");

        average.setFont(Theme.font(15, true));
        average.setForeground(Theme.ACCENT);
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        DataTable table = new DataTable(model);
        table.setEmptyText("No grades yet.\nGraded work appears here with the feedback.");
        body.add(Theme.styleTable(table), BorderLayout.CENTER);
        body.add(average, BorderLayout.SOUTH);
        setContent(body);
    }

    private static String trim(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    @Override
    protected void showCourses() {
        List<Row> rows = new ArrayList<>();
        double earned = 0;
        double possible = 0;
        List<Course> courses = shownCourses();
        for (Course c : courses) {
            for (Assignment a : store.getAssignmentsByCourse(c.getId())) {
                Submission s = store.findSubmission(a.getId(), student.getId());
                if (s != null && s.isGraded()) {
                    rows.add(new Row(c, a, s));
                    earned += s.getGrade();
                    possible += a.getMaxGrade();
                }
            }
        }
        model.setItems(rows);
        String label = courses.size() == 1 ? "Average in " + courses.get(0).getName() : "Overall average";
        average.setText(possible == 0 ? "No grades yet." : label + ": " + Math.round(earned / possible * 100) + "%");
    }
}