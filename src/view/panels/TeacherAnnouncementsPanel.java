package view.panels;

import mockdb.IDataStore;
import model.Announcement;
import model.Course;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;
import view.components.ReaderCard;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;

/** Teacher screen: post announcements for the selected course. Students see them straight away. */
public class TeacherAnnouncementsPanel extends CoursePickerPanel {
    private final ObjectTableModel<Announcement> model = new ObjectTableModel<Announcement>()
            .column("Posted", Announcement::getPostedAt)
            .column("Title", Announcement::getTitle);
    private final DataTable table = new DataTable(model);
    private final ReaderCard detail = new ReaderCard("Select an announcement to read it here.", 170);

    public TeacherAnnouncementsPanel(IDataStore store, User teacher) {
        super(store, teacher, "Announcements", "");

        var post = Theme.primary("Post announcement");
        post.addActionListener(e -> post());
        var edit = Theme.secondary("Edit");
        edit.addActionListener(e -> edit());
        var delete = Theme.danger("Delete");
        delete.addActionListener(e -> delete());
        toolbar.add(post);
        toolbar.add(edit);
        toolbar.add(delete);
        Theme.enableOnSelection(table, edit, delete);
        table.setEmptyText("No announcements yet.\nUse Post announcement to write the first one.");

        table.getSelectionModel().addListSelectionListener(e -> {
            Announcement a = model.getSelected(table);
            if (a == null) {
                detail.clear();
            } else {
                detail.show(a.getTitle(), "Posted " + a.getPostedAt().format(Theme.DATE_TIME), a.getMessage());
            }
        });
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(Theme.styleTable(table), BorderLayout.CENTER);
        body.add(detail, BorderLayout.SOUTH);
        setContent(body);
    }

    @Override
    protected void onCourseChanged() {
        Course c = selectedCourse();
        model.setItems(c == null ? new java.util.ArrayList<>() : store.getAnnouncementsByCourse(c.getId()));
        detail.clear();
    }

    private void post() {
        Course c = selectedCourse();
        if (c == null) {
            Theme.error(this, "You have no course yet. Ask the administrator to assign you one.");
            return;
        }
        JTextField title = Theme.styleField(new JTextField());
        JTextArea message = Theme.textArea(6, 28);
        var form = Theme.form(new String[]{"Title", "Message"}, new JComponent[]{title, message});
        boolean ok = Theme.askForm(this, "New announcement for " + c.getName(), form, () ->
                title.getText().trim().isEmpty() || message.getText().trim().isEmpty()
                        ? "Please fill in the title and the message." : null);
        if (ok) {
            store.addAnnouncement(new Announcement(store.nextId("n"), c.getId(),
                    title.getText().trim(), message.getText().trim()));
            onCourseChanged();
        }
    }

    /** Corrects the title or the message of the selected announcement. */
    private void edit() {
        Announcement a = model.getSelected(table);
        if (a == null) {
            Theme.error(this, "Select an announcement first.");
            return;
        }
        JTextField title = Theme.styleField(new JTextField(a.getTitle()));
        JTextArea message = Theme.textArea(6, 28);
        message.setText(a.getMessage());
        var form = Theme.form(new String[]{"Title", "Message"}, new JComponent[]{title, message});
        boolean ok = Theme.askForm(this, "Edit announcement", form, () ->
                title.getText().trim().isEmpty() || message.getText().trim().isEmpty()
                        ? "Please fill in the title and the message." : null);
        if (ok) {
            store.updateAnnouncement(a.getId(), title.getText().trim(), message.getText().trim());
            onCourseChanged();
        }
    }

    private void delete() {
        Announcement a = model.getSelected(table);
        if (a == null) {
            Theme.error(this, "Select an announcement first.");
        } else if (Theme.confirmDelete(this, "Delete announcement?", "\"" + a.getTitle() + "\" will disappear for all students.")) {
            store.removeAnnouncement(a.getId());
            onCourseChanged();
        }
    }
}