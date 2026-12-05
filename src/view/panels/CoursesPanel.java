package view.panels;

import mockdb.IDataStore;
import model.Course;
import model.Student;
import model.Teacher;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/** Admin screen: create courses, assign the teacher of each course and enroll students. */
public class CoursesPanel extends BasePanel {
    private static final String NO_TEACHER = "- no teacher -";

    private final IDataStore store;
    private final ObjectTableModel<Course> model = new ObjectTableModel<Course>()
            .column("Course", c -> c)                   // the Course itself: shown with its colour dot
            .column("Teacher", this::teacherName)
            .column("Students", c -> c.getStudentIds().size());
    private final DataTable table = new DataTable(model);

    public CoursesPanel(IDataStore store) {
        super("Courses", "");
        this.store = store;

        var add = Theme.primary("New course");
        add.addActionListener(e -> addCourse());
        var edit = Theme.secondary("Edit");
        edit.addActionListener(e -> renameCourse());
        var assign = Theme.secondary("Assign teacher");
        assign.addActionListener(e -> assignTeacher());
        var students = Theme.secondary("Manage students");
        students.addActionListener(e -> manageStudents());
        var delete = Theme.danger("Delete");
        delete.addActionListener(e -> deleteCourse());
        toolbar.add(add);
        toolbar.add(edit);
        toolbar.add(assign);
        toolbar.add(students);
        toolbar.add(delete);
        Theme.enableOnSelection(table, edit, assign, students, delete);
        table.setEmptyText("No courses yet.\nUse New course to create the first one.");

        setContent(Theme.styleTable(table));
    }

    private String teacherName(Course c) {
        User t = c.getTeacherId() == null ? null : store.findUserById(c.getTeacherId());
        return t == null ? "Not assigned" : t.getFullName();
    }

    @Override
    public void refresh() {
        Theme.setCourses(store.getAllCourses());     // a new, renamed or deleted course moves the colours
        model.setItems(store.getAllCourses());
    }

    private Course selected() {
        Course c = model.getSelected(table);
        if (c == null) {
            Theme.error(this, "Select a course first.");
        }
        return c;
    }

    private JComboBox<Object> teacherCombo(String currentTeacherId) {
        List<Object> items = new ArrayList<>();
        items.add(NO_TEACHER);
        Object current = NO_TEACHER;
        for (Teacher t : store.getTeachers()) {
            items.add(t);
            if (t.getId().equals(currentTeacherId)) {
                current = t;
            }
        }
        JComboBox<Object> combo = new JComboBox<>(items.toArray());
        Theme.styleCombo(combo);
        combo.setSelectedItem(current);
        combo.setPreferredSize(new Dimension(260, 36));
        return combo;
    }

    private static String idOf(Object selected) {
        return selected instanceof Teacher ? ((Teacher) selected).getId() : null;
    }

    private void addCourse() {
        JTextField name = Theme.styleField(new JTextField());
        JComboBox<Object> teacher = teacherCombo(null);
        var form = Theme.form(new String[]{"Course name", "Teacher"},
                new JComponent[]{name, teacher});
        boolean ok = Theme.askForm(this, "New course", form,
                () -> name.getText().trim().isEmpty() ? "Please type a course name." : null);
        if (ok) {
            Course c = new Course(store.nextId("c"), name.getText().trim());
            c.setTeacherId(idOf(teacher.getSelectedItem()));
            store.addCourse(c);
            refresh();
        }
    }

    /** Corrects the name of the selected course (teacher and students are changed with their own buttons). */
    private void renameCourse() {
        Course c = selected();
        if (c == null) {
            return;
        }
        JTextField name = Theme.styleField(new JTextField(c.getName()));
        var form = Theme.form(new String[]{"Course name"}, new JComponent[]{name});
        if (Theme.askForm(this, "Edit course", form,
                () -> name.getText().trim().isEmpty() ? "Please type a course name." : null)) {
            store.renameCourse(c.getId(), name.getText().trim());
            refresh();
        }
    }

    private void assignTeacher() {
        Course c = selected();
        if (c == null) {
            return;
        }
        JComboBox<Object> teacher = teacherCombo(c.getTeacherId());
        var form = Theme.form(new String[]{"Teacher of " + c.getName()}, new JComponent[]{teacher});
        if (Theme.askForm(this, "Assign teacher", form, () -> null)) {
            store.assignTeacher(c.getId(), idOf(teacher.getSelectedItem()));
            refresh();
        }
    }

    private void manageStudents() {
        Course c = selected();
        if (c == null) {
            return;
        }
        List<Student> all = store.getStudents();
        if (all.isEmpty()) {
            Theme.error(this, "There are no students yet. Add some in the Users screen.");
            return;
        }
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(Color.WHITE);
        list.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        List<JCheckBox> boxes = new ArrayList<>();
        for (Student s : all) {
            JCheckBox box = new JCheckBox(s.getFullName() + "  (" + s.getUsername() + ")", c.isEnrolled(s.getId()));
            box.setBackground(Color.WHITE);
            box.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
            boxes.add(box);
            list.add(box);
        }
        JScrollPane scroll = Theme.scroll(list);
        scroll.setPreferredSize(new Dimension(380, 260));
        var form = Theme.form(new String[]{"Students of " + c.getName()}, new JComponent[]{scroll});
        if (Theme.askForm(this, "Manage students", form, () -> null)) {
            List<String> ids = new ArrayList<>();
            for (int i = 0; i < all.size(); i++) {
                if (boxes.get(i).isSelected()) {
                    ids.add(all.get(i).getId());
                }
            }
            store.setEnrollments(c.getId(), ids);
            refresh();
        }
    }

    private void deleteCourse() {
        Course c = selected();
        if (c != null && Theme.confirmDelete(this, "Delete " + c.getName() + "?",
                "All its announcements, assignments and grades are deleted too. This cannot be undone.")) {
            store.removeCourse(c.getId());
            refresh();
        }
    }
}