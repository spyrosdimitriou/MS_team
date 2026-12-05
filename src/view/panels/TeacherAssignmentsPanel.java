package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Submission;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Teacher screen: create assignments for the selected course and grade what students hand in. */
public class TeacherAssignmentsPanel extends CoursePickerPanel {
    private final ObjectTableModel<Assignment> model = new ObjectTableModel<Assignment>()
            .column("Assignment", Assignment::getTitle)
            .column("Due", Assignment::getDueDate)
            .column("Deadline", a -> Theme.dueText(a.getDueDate()))
            .column("Max grade", Assignment::getMaxGrade)
            .column("Handed in", this::handedIn)
            .column("Grading", this::graded);
    private final DataTable table = new DataTable(model);

    public TeacherAssignmentsPanel(IDataStore store, User teacher) {
        super(store, teacher, "Assignments & grading", "");

        var add = Theme.secondary("New assignment");
        add.addActionListener(e -> addAssignment());
        var edit = Theme.secondary("Edit");
        edit.addActionListener(e -> editAssignment());
        var grade = Theme.primary("Grade submissions");
        grade.addActionListener(e -> openGrading());
        var delete = Theme.danger("Delete");
        delete.addActionListener(e -> delete());
        toolbar.add(add);
        toolbar.add(edit);
        toolbar.add(grade);
        toolbar.add(delete);
        Theme.enableOnSelection(table, edit, grade, delete);
        table.setEmptyText("No assignments yet.\nUse New assignment to create the first one.");
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openGrading();
                }
            }
        });

        setContent(Theme.styleTable(table));
    }

    private String handedIn(Assignment a) {
        Course c = selectedCourse();
        return store.getSubmissionsByAssignment(a.getId()).size() + " / " + c.getStudentIds().size();
    }

    private String graded(Assignment a) {
        var subs = store.getSubmissionsByAssignment(a.getId());
        long waiting = subs.stream().filter(x -> !x.isGraded()).count();
        if (subs.isEmpty()) {
            return "No submissions";
        }
        return waiting == 0 ? "All graded" : waiting + " to grade";
    }

    @Override
    protected void onCourseChanged() {
        Course c = selectedCourse();
        model.setItems(c == null ? new ArrayList<>() : store.getAssignmentsByCourse(c.getId()));
    }

    private void addAssignment() {
        Course c = selectedCourse();
        if (c == null) {
            Theme.error(this, "You have no course yet. Ask the administrator to assign you one.");
            return;
        }
        assignmentForm(c, null);
    }

    private void editAssignment() {
        Assignment a = model.getSelected(table);
        if (a == null) {
            Theme.error(this, "Select an assignment first.");
            return;
        }
        assignmentForm(selectedCourse(), a);
    }

    /**
     * The form for a new assignment (existing == null) or for correcting one. The same checks are used for
     * both; when editing, the maximum grade cannot be lower than a grade that was already given.
     */
    private void assignmentForm(Course c, Assignment existing) {
        boolean isNew = existing == null;
        JTextField title = Theme.styleField(new JTextField(isNew ? "" : existing.getTitle()));
        JTextArea description = Theme.textArea(6, 28);
        description.setText(isNew ? "" : existing.getDescription());
        JTextField due = Theme.styleField(new JTextField(
                (isNew ? LocalDate.now().plusDays(7) : existing.getDueDate()).toString()));
        JTextField max = Theme.styleField(new JTextField(isNew ? "10" : String.valueOf(existing.getMaxGrade())));
        double highestGiven = 0;
        if (!isNew) {
            for (Submission s : store.getSubmissionsByAssignment(existing.getId())) {
                if (s.isGraded()) {
                    highestGiven = Math.max(highestGiven, s.getGrade());
                }
            }
        }
        final double highest = highestGiven;
        var form = Theme.form(new String[]{"Title", "Description", "Due date (yyyy-mm-dd)", "Maximum grade"},
                new JComponent[]{title, description, due, max});
        String heading = isNew ? "New assignment for " + c.getName() : "Edit assignment";
        boolean ok = Theme.askForm(this, heading, form, () -> {
            if (title.getText().trim().isEmpty()) {
                return "Please type a title.";
            }
            try {
                LocalDate.parse(due.getText().trim());
            } catch (Exception e) {
                return "The due date must look like 2026-12-31.";
            }
            try {
                int m = Integer.parseInt(max.getText().trim());
                if (m < 1 || m > 1000) {
                    return "The maximum grade must be between 1 and 1000.";
                }
                if (m < highest) {
                    return "A student already has the grade " + highest + ". The maximum cannot be lower.";
                }
            } catch (NumberFormatException e) {
                return "The maximum grade must be a whole number.";
            }
            return null;
        });
        if (!ok) {
            return;
        }
        LocalDate dueDate = LocalDate.parse(due.getText().trim());
        int maxGrade = Integer.parseInt(max.getText().trim());
        if (isNew) {
            store.addAssignment(new Assignment(store.nextId("a"), c.getId(), title.getText().trim(),
                    description.getText().trim(), dueDate, maxGrade));
        } else {
            store.updateAssignment(existing.getId(), title.getText().trim(), description.getText().trim(),
                    dueDate, maxGrade);
        }
        onCourseChanged();
    }

    private void openGrading() {
        Assignment a = model.getSelected(table);
        if (a == null) {
            Theme.error(this, "Select an assignment first.");
            return;
        }
        new GradingDialog(SwingUtilities.getWindowAncestor(this), store, selectedCourse(), a).setVisible(true);
        onCourseChanged();
    }

    private void delete() {
        Assignment a = model.getSelected(table);
        if (a == null) {
            Theme.error(this, "Select an assignment first.");
        } else if (Theme.confirmDelete(this, "Delete assignment?", "\"" + a.getTitle() + "\" and all the work handed in for it will be deleted.")) {
            store.removeAssignment(a.getId());
            onCourseChanged();
        }
    }
}