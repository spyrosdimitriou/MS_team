package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Submission;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;

import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Student screen: the assignments of the chosen course (or all courses); open one to hand in an answer. */
public class StudentAssignmentsPanel extends StudentCoursePanel {
    private final ObjectTableModel<Assignment> model;
    private final DataTable table;

    public StudentAssignmentsPanel(IDataStore store, User student) {
        super(store, student, "Assignments");
        this.model = new ObjectTableModel<Assignment>()
                .column("Course", a -> store.findCourseById(a.getCourseId()))     // shown with its colour dot
                .column("Assignment", Assignment::getTitle)
                .column("Due", Assignment::getDueDate)
                .column("Deadline", a -> store.findSubmission(a.getId(), student.getId()) == null ? Theme.dueText(a.getDueDate()) : "")
                .column("Status", this::status);
        this.table = new DataTable(model);
        table.setEmptyText("No assignments yet.\nAssignments from your teachers appear here.");

        var open = Theme.primary("Open / hand in");
        open.addActionListener(e -> open());
        toolbar.add(open);
        Theme.enableOnSelection(table, open);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    open();
                }
            }
        });
        setContent(Theme.styleTable(table));
    }

    private String status(Assignment a) {
        Submission s = store.findSubmission(a.getId(), student.getId());
        if (s != null) {
            return s.isGraded() ? "Graded" : "Submitted";
        }
        return a.isOverdue() ? "Overdue" : "Not submitted";
    }

    @Override
    protected void showCourses() {
        List<Assignment> all = new ArrayList<>();
        for (Course c : shownCourses()) {
            all.addAll(store.getAssignmentsByCourse(c.getId()));
        }
        all.sort(Comparator.comparing(Assignment::getDueDate));
        model.setItems(all);
    }

    private void open() {
        Assignment a = model.getSelected(table);
        if (a == null) {
            Theme.error(this, "Select an assignment first.");
            return;
        }
        new SubmitDialog(SwingUtilities.getWindowAncestor(this), store, student, a).setVisible(true);
        refresh();
    }
}