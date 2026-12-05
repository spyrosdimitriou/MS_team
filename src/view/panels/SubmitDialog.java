package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Submission;
import model.User;
import view.Theme;
import view.components.AttachmentList;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Window;

/** Where a student reads an assignment and hands in (or updates) the answer and files from the computer. */
public class SubmitDialog extends JDialog {

    public SubmitDialog(Window owner, IDataStore store, User student, Assignment assignment) {
        super(owner, assignment.getTitle(), ModalityType.APPLICATION_MODAL);
        Course course = store.findCourseById(assignment.getCourseId());
        Submission existing = store.findSubmission(assignment.getId(), student.getId());
        boolean locked = existing != null && existing.isGraded();   // graded work can no longer be changed

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);
        top.add(Theme.title(assignment.getTitle()), BorderLayout.NORTH);
        top.add(Theme.muted(course.getName() + "  -  due " + assignment.getDueDate().format(Theme.DATE)
                + "  -  max grade " + assignment.getMaxGrade()), BorderLayout.CENTER);

        JTextArea description = Theme.textArea(4, 46);
        description.setText(assignment.getDescription().isEmpty() ? "(no description)" : assignment.getDescription());
        description.setEditable(false);
        description.setBackground(new Color(0xF9FAFD));

        JTextArea answer = Theme.textArea(8, 46);
        answer.setText(existing == null ? "" : existing.getAnswer());
        answer.setEditable(!locked);

        JPanel middle = new JPanel(new BorderLayout(0, 8));
        middle.setOpaque(false);
        JPanel texts = new JPanel(new BorderLayout(0, 6));
        texts.setOpaque(false);
        texts.add(Theme.scroll(description), BorderLayout.NORTH);
        JPanel answerBox = new JPanel(new BorderLayout(0, 6));
        answerBox.setOpaque(false);
        answerBox.add(Theme.bold("Your answer"), BorderLayout.NORTH);
        answerBox.add(Theme.scroll(answer), BorderLayout.CENTER);
        texts.add(answerBox, BorderLayout.CENTER);
        middle.add(texts, BorderLayout.CENTER);

        // files from the student's computer (Add files... / Remove / Open); after grading they can only be opened
        AttachmentList files = new AttachmentList(!locked, 3);
        files.setAttachments(existing == null ? java.util.List.of() : existing.getAttachments());
        JPanel filesBox = new JPanel(new BorderLayout(0, 6));
        filesBox.setOpaque(false);
        filesBox.add(Theme.bold("Files"), BorderLayout.NORTH);
        filesBox.add(files, BorderLayout.CENTER);
        middle.add(filesBox, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel result = new JLabel();
        if (locked) {
            result.setText("<html><b>Grade: " + existing.getGrade() + " / " + assignment.getMaxGrade() + "</b>"
                    + (existing.getFeedback() == null || existing.getFeedback().isEmpty()
                    ? "" : "<br>Feedback: " + existing.getFeedback().replace("<", "&lt;")) + "</html>");
            result.setForeground(Theme.SUCCESS);
        } else if (assignment.isOverdue()) {
            result.setText("This assignment is overdue - you can still hand it in.");
            result.setForeground(Theme.WARNING);
        }
        bottom.add(result, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        var close = Theme.secondary(locked ? "Close" : "Cancel");
        close.addActionListener(e -> dispose());
        buttons.add(close);
        if (!locked) {
            var submit = Theme.primary(existing == null ? "Hand in" : "Update answer");
            submit.addActionListener(e -> {
                String text = answer.getText().trim();
                if (text.isEmpty() && files.getAttachments().isEmpty()) {
                    Theme.error(this, "Please write your answer or add a file first.");
                    return;
                }
                Submission sub = existing;
                if (sub == null) {
                    sub = new Submission(store.nextId("s"), assignment.getId(), student.getId(), text);
                } else {
                    sub.resubmit(text);
                }
                sub.setAttachments(files.getAttachments());
                store.saveSubmission(sub);
                Theme.info(this, "Your answer was handed in successfully. Your teacher can see it now.");
                dispose();
            });
            buttons.add(submit);
        }
        bottom.add(buttons, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        content.add(top, BorderLayout.NORTH);
        content.add(middle, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);
    }
}