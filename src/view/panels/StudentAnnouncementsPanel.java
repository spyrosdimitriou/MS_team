package view.panels;

import mockdb.IDataStore;
import model.Announcement;
import model.Course;
import model.User;
import view.Theme;
import view.components.DataTable;
import view.components.ObjectTableModel;
import view.components.ReaderCard;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Student screen: announcements of the chosen course (or of all the student's courses), newest first. */
public class StudentAnnouncementsPanel extends StudentCoursePanel {
    private final ObjectTableModel<Announcement> model;
    private final DataTable table;
    private final ReaderCard detail = new ReaderCard("Select an announcement to read it here.", 170);

    public StudentAnnouncementsPanel(IDataStore store, User student) {
        super(store, student, "Announcements");
        this.model = new ObjectTableModel<Announcement>()
                .column("Posted", Announcement::getPostedAt)
                .column("Course", a -> {
                    Course c = store.findCourseById(a.getCourseId());
                    return c == null ? "" : c;          // the Course itself: shown with its colour dot
                })
                .column("Title", Announcement::getTitle);
        this.table = new DataTable(model);
        table.setEmptyText("No announcements yet.\nNew messages from your teachers appear here.");

        table.getSelectionModel().addListSelectionListener(e -> {
            Announcement a = model.getSelected(table);
            if (a == null) {
                detail.clear();
            } else {
                Course c = store.findCourseById(a.getCourseId());
                detail.show(a.getTitle(), (c == null ? "" : c.getName() + "  -  ")
                        + a.getPostedAt().format(Theme.DATE_TIME), a.getMessage());
            }
        });
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(Theme.styleTable(table), BorderLayout.CENTER);
        body.add(detail, BorderLayout.SOUTH);
        setContent(body);
    }

    @Override
    protected void showCourses() {
        List<Announcement> all = new ArrayList<>();
        for (Course c : shownCourses()) {
            all.addAll(store.getAnnouncementsByCourse(c.getId()));
        }
        all.sort(Comparator.comparing(Announcement::getPostedAt).reversed());
        model.setItems(all);
        detail.clear();
    }
}