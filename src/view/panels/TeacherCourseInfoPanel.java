package view.panels;

import mockdb.IDataStore;
import model.Course;
import model.User;
import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;

/**
 * Teacher screen: write the info of the selected course (what it is about, schedule, grading rules,
 * contact hours ...). Students read it in "My courses".
 */
public class TeacherCourseInfoPanel extends CoursePickerPanel {
    private final JTextArea text = Theme.textArea(12, 60);
    private final JLabel hint = Theme.muted("Students see this text when they select the course in My courses.");

    public TeacherCourseInfoPanel(IDataStore store, User teacher) {
        super(store, teacher, "Course info", "");

        var save = Theme.primary("Save course info");
        save.addActionListener(e -> save());
        toolbar.add(save);

        JPanel box = new JPanel(new BorderLayout(0, 10));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(18, 20, 16, 20)));
        box.add(Theme.bold("What students should know about this course"), BorderLayout.NORTH);
        box.add(Theme.scroll(text), BorderLayout.CENTER);
        box.add(hint, BorderLayout.SOUTH);
        setContent(box);
    }

    @Override
    protected void onCourseChanged() {
        Course c = selectedCourse();
        text.setText(c == null ? "" : c.getDescription());
        text.setEnabled(c != null);
        text.setCaretPosition(0);
    }

    private void save() {
        Course c = selectedCourse();
        if (c == null) {
            Theme.error(this, "You have no course yet. Ask the administrator to assign you one.");
            return;
        }
        store.updateCourseInfo(c.getId(), text.getText().trim());
        Theme.info(this, "The info of " + c.getName() + " was saved. Students can read it now.");
    }
}