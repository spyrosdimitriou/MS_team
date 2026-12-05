package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Note;
import model.Submission;
import model.User;
import model.enums.Role;
import view.Theme;
import view.components.Card;
import view.components.Chip;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calendar screen - the extra functionality chosen by the team. It shows one month with the due dates
 * of the assignments of the user's courses. Students see the status of their own work, teachers see how
 * much work is waiting for a grade. (The administrator does not grade or hand in work, so has no calendar.)
 * Clicking a day lists its deadlines on the right; "Open" lets a student hand in and a teacher grade.
 */
public class CalendarPanel extends BasePanel {
    private static final String[] WEEKDAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private static final int MAX_IN_CELL = 3;            // deadlines drawn in one day box, the rest is "+N more"

    private final IDataStore store;
    private final User user;
    private YearMonth month = YearMonth.now();           // the month on screen
    private LocalDate selected = LocalDate.now();        // the day whose deadlines are listed on the right
    private Map<LocalDate, List<Assignment>> byDay = new HashMap<>();
    private Map<LocalDate, List<Note>> notesByDay = new HashMap<>();     // the user's own notes

    private final JLabel monthLabel = new JLabel();
    private final JPanel grid = new JPanel(new GridLayout(0, 7, 6, 6));
    private final JLabel dayTitle = new JLabel();
    private final JPanel dayList = new JPanel();
    private final JButton addNoteButton = Theme.quick("+ Add note");

    public CalendarPanel(IDataStore store, User user) {
        super("Calendar", "");
        this.store = store;
        this.user = user;

        var previous = Theme.secondary("‹  Previous");
        previous.addActionListener(e -> showMonth(month.minusMonths(1)));
        var today = Theme.secondary("Today");
        today.addActionListener(e -> showMonth(YearMonth.now()));
        var next = Theme.secondary("Next  ›");
        next.addActionListener(e -> showMonth(month.plusMonths(1)));
        toolbar.add(previous);
        toolbar.add(today);
        toolbar.add(next);

        monthLabel.setFont(Theme.font(18, true));
        monthLabel.setForeground(Theme.ACCENT);
        belowTitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        belowTitle.add(monthLabel);

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(monthCard(), BorderLayout.CENTER);
        body.add(dayCard(), BorderLayout.EAST);
        setContent(body);
    }

    // ---------- layout ----------

    /** The month: a row with the names of the days, the 6 x 7 day boxes and a colour legend. */
    private Card monthCard() {
        JPanel names = new JPanel(new GridLayout(1, 7, 6, 0));
        names.setOpaque(false);
        for (String d : WEEKDAYS) {
            JLabel l = Theme.muted(d);
            l.setFont(Theme.font(12, true));
            l.setHorizontalAlignment(SwingConstants.CENTER);
            names.add(l);
        }
        grid.setOpaque(false);
        gridKeys();

        Card card = new Card(new BorderLayout(0, 8));
        card.add(names, BorderLayout.NORTH);
        card.add(grid, BorderLayout.CENTER);
        card.add(legend(), BorderLayout.SOUTH);
        return card;
    }

    /**
     * The month can be used with the keyboard, like a list: Tab / Shift+Tab go to the next / previous day
     * and, after the last day of the month, on to the panel on the right and the buttons. The arrow keys
     * move one day (left, right) or one week (up, down) and may change the month. Enter adds a note.
     */
    private void gridKeys() {
        Theme.keyboardClick(grid, this::addNote);                    // Tab stops on the month, Enter = note
        grid.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, java.util.Collections.emptySet());
        grid.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, java.util.Collections.emptySet());
        bindKey("TAB", () -> step(1, true));
        bindKey("shift TAB", () -> step(-1, true));
        bindKey("RIGHT", () -> step(1, false));
        bindKey("LEFT", () -> step(-1, false));
        bindKey("DOWN", () -> step(7, false));
        bindKey("UP", () -> step(-7, false));
        grid.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (!YearMonth.from(selected).equals(month)) {
                    showDay(month.atDay(1));                         // start at the 1st of the month on show
                }
            }
        });
    }

    private void bindKey(String key, Runnable action) {
        grid.getInputMap(JComponent.WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke(key), key);
        grid.getActionMap().put(key, new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                action.run();
            }
        });
    }

    /**
     * Moves the selected day. With leaveAtEnd (the Tab key) the focus leaves the month after its last
     * (or before its first) day; without it (the arrow keys) the calendar shows the next / previous month.
     */
    private void step(int days, boolean leaveAtEnd) {
        LocalDate next = selected.plusDays(days);
        if (YearMonth.from(next).equals(month)) {
            showDay(next);
        } else if (leaveAtEnd) {
            if (days > 0) {
                grid.transferFocus();
            } else {
                grid.transferFocusBackward();
            }
        } else {
            month = YearMonth.from(next);
            selected = next;
            refresh();
        }
    }

    /** The panel on the right with the deadlines of the selected day. */
    private Card dayCard() {
        dayTitle.setFont(Theme.font(16, true));
        dayTitle.setForeground(Theme.TEXT);
        dayList.setOpaque(false);
        dayList.setLayout(new BoxLayout(dayList, BoxLayout.Y_AXIS));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(dayList, BorderLayout.NORTH);         // NORTH: items keep their height instead of stretching
        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUI(new view.components.ModernScrollBarUI());

        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        addNoteButton.addActionListener(e -> addNote());

        Card card = new Card(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(340, 100));
        card.add(dayTitle, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        JLabel tip = Theme.muted("<html><body style='width:270px'>Tip: drag a note"
                + (user.getRole() == Role.TEACHER ? " or a deadline" : "") + " to another day.</body></html>");
        tip.setFont(Theme.font(12, false));
        card.add(tip, BorderLayout.SOUTH);
        return card;
    }

    /** Shows what the colours mean for this role. */
    private JPanel legend() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.add(Theme.muted("Colours:"));
        String[] words = user.getRole() == Role.STUDENT
                ? new String[]{"Not submitted", "Due today", "Overdue", "Submitted", "Graded"}
                : new String[]{"Waiting to grade", "All graded", "No submissions"};
        for (String w : words) {
            p.add(Chip.of(w));
        }
        p.add(Chip.of("My note"));
        return p;
    }

    // ---------- data ----------

    /** The courses whose deadlines this user sees. */
    private List<Course> courses() {
        return user.getRole() == Role.TEACHER ? store.getCoursesByTeacher(user.getId())
                : store.getCoursesByStudent(user.getId());
    }

    /** The word shown on a deadline. It also decides the colour (see Theme.chipColors). */
    private String status(Assignment a) {
        if (user.getRole() == Role.STUDENT) {
            Submission s = store.findSubmission(a.getId(), user.getId());
            if (s != null) {
                return s.isGraded() ? "Graded" : "Submitted";
            }
            if (a.isOverdue()) {
                return "Overdue";
            }
            return a.getDueDate().equals(LocalDate.now()) ? "Due today" : "Not submitted";
        }
        List<Submission> subs = store.getSubmissionsByAssignment(a.getId());     // teacher
        long waiting = subs.stream().filter(s -> !s.isGraded()).count();
        if (subs.isEmpty()) {
            return "No submissions";
        }
        return waiting == 0 ? "All graded" : waiting + " to grade";
    }

    private String courseName(Assignment a) {
        Course c = store.findCourseById(a.getCourseId());
        return c == null ? "" : c.getName();
    }

    private void showMonth(YearMonth m) {
        month = m;
        selected = m.equals(YearMonth.now()) ? LocalDate.now() : m.atDay(1);
        refresh();
    }

    @Override
    public void refresh() {
        Set<String> ids = courses().stream().map(Course::getId).collect(Collectors.toSet());
        LocalDate first = month.atDay(1);
        LocalDate start = first.minusDays(first.getDayOfWeek().getValue() - 1);   // the Monday before
        LocalDate end = start.plusDays(41);                                       // 6 weeks are shown

        byDay = new HashMap<>();
        for (Assignment a : store.getAssignmentsDueBetween(ids, start, end)) {
            byDay.computeIfAbsent(a.getDueDate(), d -> new ArrayList<>()).add(a);
        }
        notesByDay = new HashMap<>();
        for (Note n : store.getNotesBetween(user.getId(), start, end)) {
            notesByDay.computeIfAbsent(n.getDate(), d -> new ArrayList<>()).add(n);
        }

        monthLabel.setText(month.format(Theme.MONTH));
        grid.removeAll();
        for (int i = 0; i < 42; i++) {
            grid.add(new DayCell(start.plusDays(i)));
        }
        grid.revalidate();
        grid.repaint();
        showDay(selected);
    }

    /** Fills the panel on the right with the deadlines and the notes of one day. */
    private void showDay(LocalDate day) {
        selected = day;
        dayTitle.setText(day.format(Theme.LONG_DATE));
        dayList.removeAll();
        List<Assignment> list = byDay.getOrDefault(day, List.of());
        if (list.isEmpty()) {
            dayList.add(Theme.muted("No deadlines on this day."));
        }
        for (Assignment a : list) {
            dayList.add(dayItem(a));
            dayList.add(Box.createVerticalStrut(10));
        }

        dayList.add(Box.createVerticalStrut(14));
        JPanel notesHead = new JPanel(new BorderLayout());          // "My notes" on the left, button on the right
        notesHead.setOpaque(false);
        notesHead.setAlignmentX(LEFT_ALIGNMENT);
        notesHead.add(Theme.bold("My notes"), BorderLayout.WEST);
        notesHead.add(addNoteButton, BorderLayout.EAST);
        notesHead.setMaximumSize(new Dimension(Integer.MAX_VALUE, notesHead.getPreferredSize().height));
        dayList.add(notesHead);
        dayList.add(Box.createVerticalStrut(8));
        List<Note> notes = notesByDay.getOrDefault(day, List.of());
        if (notes.isEmpty()) {
            dayList.add(Theme.muted("No notes. Use + Add note to write one."));
        }
        for (Note n : notes) {
            dayList.add(noteItem(n));
            dayList.add(Box.createVerticalStrut(8));
        }
        dayList.revalidate();
        dayList.repaint();
        grid.repaint();
    }

    /** One deadline in the list on the right: title, course, status and an Open button. */
    private JPanel dayItem(Assignment a) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(new Color(0xF8FAFC));
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        p.setAlignmentX(LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Theme.bold(a.getTitle()));
        JLabel course = Theme.muted(courseName(a) + "  -  max grade " + a.getMaxGrade());
        course.setIcon(Theme.courseDot(a.getCourseId()));          // the colour of the course
        course.setIconTextGap(6);
        text.add(course);
        p.add(text, BorderLayout.NORTH);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JPanel chipRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chipRow.setOpaque(false);
        chipRow.add(Chip.of(status(a)));
        bottom.add(chipRow, BorderLayout.WEST);
        var open = Theme.quick(user.getRole() == Role.STUDENT ? "Open" : "Grade");
        open.addActionListener(e -> open(a));
        bottom.add(open, BorderLayout.EAST);
        p.add(bottom, BorderLayout.SOUTH);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    /** One note in the list on the right: the text and a Delete button. */
    private JPanel noteItem(Note n) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBackground(new Color(0xF5F3FF));                  // light purple, the colour of notes
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xDDD6FE)),
                BorderFactory.createEmptyBorder(8, 12, 8, 8)));
        p.setAlignmentX(LEFT_ALIGNMENT);
        // HTML with a width lets a long note wrap onto several lines
        JLabel text = new JLabel("<html><body style='width:150px'>"
                + n.getText().replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>") + "</body></html>");
        text.setFont(Theme.font(13, false));
        text.setForeground(Theme.TEXT);
        p.add(text, BorderLayout.CENTER);
        var edit = Theme.quick("Edit");
        edit.addActionListener(e -> editNote(n));
        var delete = Theme.quick("Delete");
        delete.addActionListener(e -> {
            if (Theme.confirmDelete(this, "Delete note?", "This note will be deleted.")) {
                store.removeNote(n.getId());
                refresh();
            }
        });
        JPanel right = new JPanel(new GridLayout(2, 1, 0, 4));    // Edit above Delete
        right.setOpaque(false);
        right.add(edit);
        right.add(delete);
        p.add(right, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    /** Asks for the text of a new note for the selected day. Only this user will see it. */
    private void addNote() {
        JTextArea text = Theme.textArea(5, 28);
        var form = Theme.form(new String[]{"Note"}, new JComponent[]{text});
        boolean ok = Theme.askForm(this, "Note for " + selected.format(Theme.LONG_DATE), form, () -> {
            if (text.getText().trim().isEmpty()) {
                return "Please write something.";
            }
            return text.getText().trim().length() > 500 ? "A note can have at most 500 characters." : null;
        });
        if (ok) {
            store.addNote(new Note(store.nextId("m"), user.getId(), selected, text.getText().trim()));
            refresh();
        }
    }

    /** Changes the text or the day of a note (the day can also be changed by dragging the note). */
    private void editNote(Note n) {
        JTextArea text = Theme.textArea(5, 28);
        text.setText(n.getText());
        JTextField date = Theme.styleField(new JTextField(n.getDate().toString()));
        var form = Theme.form(new String[]{"Note", "Day (yyyy-mm-dd)"}, new JComponent[]{text, date});
        boolean ok = Theme.askForm(this, "Edit note", form, () -> {
            if (text.getText().trim().isEmpty()) {
                return "Please write something.";
            }
            if (text.getText().trim().length() > 500) {
                return "A note can have at most 500 characters.";
            }
            try {
                LocalDate.parse(date.getText().trim());
            } catch (Exception e) {
                return "The day must look like 2026-12-31.";
            }
            return null;
        });
        if (ok) {
            store.updateNote(n.getId(), text.getText().trim(), LocalDate.parse(date.getText().trim()));
            refresh();
        }
    }

    /** Students open the hand-in window, teachers the grading window. */
    private void open(Assignment a) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        if (user.getRole() == Role.STUDENT) {
            new SubmitDialog(owner, store, user, a).setVisible(true);
        } else {
            new GradingDialog(owner, store, store.findCourseById(a.getCourseId()), a).setVisible(true);
        }
        refresh();
    }

    // ---------- one day box ----------

    // ---------- drag and drop ----------

    /** What a day box shows, in drawing order: first the deadlines, then the user's own notes. */
    private List<Object> itemsOf(LocalDate day) {
        List<Object> items = new ArrayList<>(byDay.getOrDefault(day, List.of()));
        items.addAll(notesByDay.getOrDefault(day, List.of()));
        return items;
    }

    /** Everyone can move their own notes; only the teacher can move a deadline. */
    private boolean canMove(Object item) {
        return item instanceof Note || (item instanceof Assignment && user.getRole() == Role.TEACHER);
    }

    /** Puts a dragged note or deadline on another day. A deadline is moved only after a confirmation. */
    private void moveTo(Object item, LocalDate day) {
        if (item instanceof Note) {
            Note n = (Note) item;
            store.updateNote(n.getId(), n.getText(), day);
        } else {
            Assignment a = (Assignment) item;
            if (!Theme.confirm(this, "Move \"" + a.getTitle() + "\" to " + day.format(Theme.LONG_DATE)
                    + "? Students will see the new due date.")) {
                return;
            }
            store.updateAssignment(a.getId(), a.getTitle(), a.getDescription(), day, a.getMaxGrade());
        }
        selected = day;
    }

    private Object dragged;           // the note or deadline being dragged, or null
    private LocalDate dropTarget;     // the day under the mouse while dragging

    // ---------- one day box ----------

    /**
     * One day of the month grid. It draws the day number and up to three bars (deadlines and notes).
     * A bar can be dragged to another day (see canMove); the day under the mouse is highlighted.
     */
    private class DayCell extends JPanel {
        private final LocalDate date;
        private boolean hover;

        DayCell(LocalDate date) {
            this.date = date;
            setOpaque(false);
            setPreferredSize(new Dimension(96, 78));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            List<String> tips = new ArrayList<>();
            for (Assignment a : byDay.getOrDefault(date, List.of())) {
                tips.add(a.getTitle().replace("<", "&lt;") + " (" + courseName(a).replace("<", "&lt;") + ")");
            }
            for (Note n : notesByDay.getOrDefault(date, List.of())) {
                tips.add("Note: " + n.getText().replace("<", "&lt;"));
            }
            setToolTipText(tips.isEmpty() ? null : "<html>" + String.join("<br>", tips) + "</html>");
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (YearMonth.from(date).equals(month)) {
                        showDay(date);
                        if (e.getClickCount() == 2) {       // double-click a day: write a note on it
                            addNote();
                        }
                    } else {                                // a grey day of the previous / next month
                        month = YearMonth.from(date);
                        selected = date;
                        refresh();
                    }
                }

                /** Pressing on a bar that may be moved starts a drag. */
                @Override
                public void mousePressed(MouseEvent e) {
                    Object item = itemAt(e.getY());
                    if (item != null && canMove(item)) {
                        dragged = item;
                    }
                }

                /** While dragging: find the day box under the mouse and highlight it. */
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (dragged == null) {
                        return;
                    }
                    java.awt.Point p = SwingUtilities.convertPoint(DayCell.this, e.getPoint(), grid);
                    java.awt.Component under = grid.getComponentAt(p);
                    dropTarget = under instanceof DayCell ? ((DayCell) under).date : null;
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    grid.repaint();
                }

                /** Letting go on another day moves the item there. */
                @Override
                public void mouseReleased(MouseEvent e) {
                    Object item = dragged;
                    LocalDate target = dropTarget;
                    dragged = null;
                    dropTarget = null;
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    if (item != null && target != null && !target.equals(date)) {
                        moveTo(item, target);
                        refresh();
                    } else {
                        grid.repaint();
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        /** The note or deadline drawn at this height of the box, or null (bars start at y = 33, 17 px apart). */
        private Object itemAt(int y) {
            List<Object> items = itemsOf(date);
            int index = (y - 33) / 17;
            if (y < 33 || index >= Math.min(MAX_IN_CELL, items.size()) || 33 + index * 17 + 15 > getHeight()) {
                return null;
            }
            return items.get(index);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            boolean inMonth = YearMonth.from(date).equals(month);
            boolean isSelected = date.equals(selected);
            boolean isToday = date.equals(LocalDate.now());

            // background and border
            Color bg = !inMonth ? new Color(0xF8FAFC) : (hover ? Theme.ROW_HOVER : Color.WHITE);
            if (isSelected && grid.isFocusOwner()) {
                bg = Theme.ACCENT_SOFT;                  // the keyboard is on this day
            }
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            g2.setColor(isSelected ? Theme.ACCENT : Theme.BORDER);
            g2.setStroke(new java.awt.BasicStroke(isSelected ? 2f : 1f));
            g2.drawRoundRect(isSelected ? 1 : 0, isSelected ? 1 : 0, w - (isSelected ? 3 : 1), h - (isSelected ? 3 : 1), 10, 10);
            if (dragged != null && date.equals(dropTarget)) {      // the day a dragged item would land on
                g2.setColor(Theme.ACCENT_SOFT);
                g2.fillRoundRect(2, 2, w - 5, h - 5, 10, 10);
                g2.setColor(Theme.ACCENT);
                g2.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND,
                        1f, new float[]{5f, 4f}, 0f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
            }

            // day number; today gets a blue circle
            String day = String.valueOf(date.getDayOfMonth());
            g2.setFont(Theme.font(12, true));
            FontMetrics fm = g2.getFontMetrics();
            if (isToday) {
                g2.setColor(Theme.ACCENT);
                g2.fillOval(5, 5, 24, 24);
                g2.setColor(Color.WHITE);
            } else {
                g2.setColor(inMonth ? Theme.TEXT : new Color(0xA0A8B8));
            }
            g2.drawString(day, 17 - fm.stringWidth(day) / 2, 22);

            // the bars of the day: first the deadlines (status colour, left edge in the course colour),
            // then the user's notes (purple)
            List<Object> items = itemsOf(date);
            g2.setFont(Theme.font(11, true));
            fm = g2.getFontMetrics();
            int y = 33;
            for (int i = 0; i < Math.min(MAX_IN_CELL, items.size()); i++) {
                if (y + 15 > h) {
                    break;
                }
                Object item = items.get(i);
                Color[] c;
                Color edge;
                String text;
                if (item instanceof Assignment) {
                    Assignment a = (Assignment) item;
                    c = Theme.chipColors(status(a));
                    if (c == null) {
                        c = new Color[]{Theme.ACCENT, Theme.ACCENT_SOFT};
                    }
                    edge = Theme.courseColor(a.getCourseId());
                    text = a.getTitle();
                } else {
                    c = Theme.chipColors("My note");
                    edge = c[0];
                    text = ((Note) item).getText();
                }
                boolean beingDragged = item == dragged && dropTarget != null && !dropTarget.equals(date);
                g2.setColor(beingDragged ? new Color(0xF1F5F9) : c[1]);     // faded while it is dragged away
                g2.fillRoundRect(4, y, w - 8, 15, 6, 6);
                g2.setColor(edge);
                g2.fillRoundRect(4, y, 4, 15, 3, 3);            // coloured edge on the left
                g2.setColor(beingDragged ? Theme.MUTED : c[0]);
                g2.drawString(fit(text, fm, w - 18), 12, y + 11);
                y += 17;
            }
            if (items.size() > MAX_IN_CELL) {
                g2.setColor(Theme.MUTED);
                g2.drawString("+" + (items.size() - MAX_IN_CELL) + " more", 6, Math.min(y + 11, h - 4));
            }
            g2.dispose();
        }
    }

    /** Shortens a text with "..." so that it fits into the given width in pixels. */
    private static String fit(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) {
            return text;
        }
        String s = text;
        while (s.length() > 1 && fm.stringWidth(s + "…") > width) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }
}
