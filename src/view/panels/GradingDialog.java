package view.panels;

import mockdb.IDataStore;
import model.Assignment;
import model.Course;
import model.Student;
import model.Submission;
import model.User;
import view.Theme;
import view.components.AttachmentList;
import view.components.Chip;
import view.components.RoundedButton;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The grading screen. On the left are the students of the course (with a filter and the progress), on
 * the right the answer of the selected student and the grade and feedback fields. "Save & next" saves
 * and jumps to the next student who still needs a grade, so a whole class can be graded from the keyboard.
 */
public class GradingDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private enum Filter { ALL, TO_GRADE, GRADED }

    private final IDataStore store;
    private final Course course;
    private final Assignment assignment;
    private final List<Student> students = new ArrayList<>();

    // left side
    private final DefaultListModel<Student> listModel = new DefaultListModel<>();
    private final JList<Student> list;
    private final JToggleButton allPill = new Pill("All");
    private final JToggleButton toGradePill = new Pill("To grade");
    private final JToggleButton gradedPill = new Pill("Graded");
    private final JLabel progressText = Theme.bold("");
    private final ProgressBar progress = new ProgressBar();
    private Filter filter = Filter.ALL;
    private boolean adjusting = false;

    // right side
    private final JLabel nameLabel = new JLabel();
    private final JLabel metaLabel = new JLabel();
    private final JPanel chipHolder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
    private final JTextArea answer = Theme.textArea(8, 30);
    private final AttachmentList files = new AttachmentList(false, 2);     // read only for the teacher
    private final JPanel filesBox = new JPanel(new BorderLayout(0, 6));
    private final JTextField grade = Theme.styleField(new JTextField());
    private final JTextArea feedback = Theme.textArea(3, 30);
    private final JLabel message = new JLabel(" ");
    private final RoundedButton save = Theme.secondary("Save");
    private final RoundedButton saveNext = Theme.primary("Save & next");
    private final List<JComponent> editors = new ArrayList<>();
    private Student current;
    private Timer messageTimer;

    public GradingDialog(Window owner, IDataStore store, Course course, Assignment assignment) {
        super(owner, "Grade: " + assignment.getTitle(), ModalityType.APPLICATION_MODAL);
        this.store = store;
        this.course = course;
        this.assignment = assignment;

        for (String id : course.getStudentIds()) {
            User u = store.findUserById(id);
            if (u instanceof Student) {
                students.add((Student) u);
            }
        }

        list = new JList<Student>(listModel) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (listModel.isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(Theme.font(13, false));
                    g2.setColor(Theme.MUTED);
                    String t = students.isEmpty() ? "No students are enrolled in this course." : "No students in this view.";
                    g2.drawString(t, (getWidth() - g2.getFontMetrics().stringWidth(t)) / 2, 60);
                    g2.dispose();
                }
            }
        };
        list.setCellRenderer(new StudentCell());
        list.setFixedCellHeight(62);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !adjusting) {
                showSelected();
            }
        });

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBackground(Theme.BG);
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));
        content.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(buildLeft(), BorderLayout.WEST);
        body.add(buildRight(), BorderLayout.CENTER);
        content.add(body, BorderLayout.CENTER);
        setContentPane(content);

        getRootPane().setDefaultButton(saveNext);
        getRootPane().registerKeyboardAction(e -> saveAndGo(true),
                KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, java.awt.event.InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        setSize(1040, 780);                              // room for the answer and the student's files
        setMinimumSize(new Dimension(920, 700));
        setLocationRelativeTo(owner);

        updateProgress();
        rebuildList(firstToGrade());
        if (list.getSelectedValue() == null && !listModel.isEmpty()) {
            list.setSelectedIndex(0);
        }
        showSelected();
    }

    // ------------------------------------------------------------------ layout

    private JPanel buildHeader() {
        JLabel title = new JLabel(assignment.getTitle());
        title.setFont(Theme.font(22, true));
        title.setForeground(Theme.TEXT);
        JLabel meta = Theme.muted(course.getName() + "   |   Due " + assignment.getDueDate().format(Theme.DATE)
                + "   |   Maximum grade " + assignment.getMaxGrade());
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(meta);

        JPanel progressBox = new JPanel();
        progressBox.setOpaque(false);
        progressBox.setLayout(new BoxLayout(progressBox, BoxLayout.Y_AXIS));
        progressText.setAlignmentX(RIGHT_ALIGNMENT);
        progress.setAlignmentX(RIGHT_ALIGNMENT);
        progress.setPreferredSize(new Dimension(260, 8));
        progress.setMaximumSize(new Dimension(260, 8));
        progressBox.add(progressText);
        progressBox.add(Box.createVerticalStrut(8));
        progressBox.add(progress);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(titles, BorderLayout.WEST);
        header.add(progressBox, BorderLayout.EAST);
        return header;
    }

    private JPanel buildLeft() {
        ButtonGroup group = new ButtonGroup();
        JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pills.setOpaque(false);
        pills.setBorder(BorderFactory.createEmptyBorder(14, 14, 12, 14));
        for (JToggleButton p : new JToggleButton[]{allPill, toGradePill, gradedPill}) {
            group.add(p);
            pills.add(p);
        }
        allPill.setSelected(true);
        allPill.addActionListener(e -> setFilter(Filter.ALL));
        toGradePill.addActionListener(e -> setFilter(Filter.TO_GRADE));
        gradedPill.addActionListener(e -> setFilter(Filter.GRADED));

        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(Color.WHITE);
        left.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        left.setPreferredSize(new Dimension(340, 100));
        left.add(pills, BorderLayout.NORTH);
        var scroll = Theme.scroll(list);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER));
        left.add(scroll, BorderLayout.CENTER);
        return left;
    }

    private JPanel buildRight() {
        nameLabel.setFont(Theme.font(20, true));
        nameLabel.setForeground(Theme.TEXT);
        metaLabel.setFont(Theme.font(13, false));
        metaLabel.setForeground(Theme.MUTED);
        chipHolder.setOpaque(false);

        JPanel who = new JPanel();
        who.setOpaque(false);
        who.setLayout(new BoxLayout(who, BoxLayout.Y_AXIS));
        who.add(nameLabel);
        who.add(Box.createVerticalStrut(4));
        who.add(metaLabel);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(who, BorderLayout.WEST);
        top.add(chipHolder, BorderLayout.EAST);

        answer.setEditable(false);
        JPanel answerBox = new JPanel(new BorderLayout(0, 8));
        answerBox.setOpaque(false);
        answerBox.add(Theme.bold("Answer"), BorderLayout.NORTH);
        answerBox.add(Theme.scroll(answer), BorderLayout.CENTER);
        filesBox.setOpaque(false);                                // the files the student added (Open / Save as...)
        filesBox.add(Theme.bold("Files"), BorderLayout.NORTH);
        filesBox.add(files, BorderLayout.CENTER);
        answerBox.add(filesBox, BorderLayout.SOUTH);

        JPanel right = new JPanel(new BorderLayout(0, 16));
        right.setBackground(Color.WHITE);
        right.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(20, 24, 18, 24)));
        right.add(top, BorderLayout.NORTH);
        right.add(answerBox, BorderLayout.CENTER);
        right.add(buildGradeControls(), BorderLayout.SOUTH);
        return right;
    }

    private JPanel buildGradeControls() {
        grade.setFont(Theme.font(22, true));
        grade.setHorizontalAlignment(SwingConstants.CENTER);
        grade.setPreferredSize(new Dimension(96, 48));
        JLabel max = new JLabel("/ " + assignment.getMaxGrade());
        max.setFont(Theme.font(18, false));
        max.setForeground(Theme.MUTED);

        JPanel gradeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        gradeRow.setOpaque(false);
        gradeRow.add(grade);
        gradeRow.add(max);
        gradeRow.add(Box.createHorizontalStrut(10));
        gradeRow.add(quickGrade("Full marks", 1.0));
        gradeRow.add(quickGrade("75%", 0.75));
        gradeRow.add(quickGrade("50%", 0.5));
        gradeRow.add(quickGrade("0", 0.0));

        JPanel phrases = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        phrases.setOpaque(false);
        for (String p : new String[]{"Excellent work.", "Needs more detail.",
                "Please come and see me.", "Parts are missing."}) {
            RoundedButton b = Theme.quick(p);
            b.addActionListener(e -> {
                String t = feedback.getText().trim();
                feedback.setText(t.isEmpty() ? p : t + " " + p);
                feedback.requestFocusInWindow();
            });
            editors.add(b);
            phrases.add(b);
        }
        editors.add(grade);
        editors.add(feedback);
        editors.add(save);
        editors.add(saveNext);

        message.setFont(Theme.font(13, true));
        save.addActionListener(e -> saveAndGo(false));
        saveNext.addActionListener(e -> saveAndGo(true));
        saveNext.setToolTipText("Ctrl+Enter");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(save);
        buttons.add(saveNext);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(message, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.EAST);

        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(left(Theme.bold("Grade")));
        p.add(Box.createVerticalStrut(8));
        p.add(left(gradeRow));
        p.add(Box.createVerticalStrut(16));
        p.add(left(Theme.bold("Feedback for the student")));
        p.add(Box.createVerticalStrut(8));
        p.add(left(phrases));
        p.add(Box.createVerticalStrut(8));
        var fb = Theme.scroll(feedback);
        fb.setPreferredSize(new Dimension(100, 84));
        p.add(left(fb));
        p.add(Box.createVerticalStrut(14));
        p.add(left(bottom));
        return p;
    }

    private static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private RoundedButton quickGrade(String text, double fraction) {
        RoundedButton b = Theme.quick(text);
        b.addActionListener(e -> {
            grade.setText(trim(Math.round(assignment.getMaxGrade() * fraction * 10) / 10.0));
            grade.requestFocusInWindow();
        });
        editors.add(b);
        return b;
    }

    // ------------------------------------------------------------------ data helpers

    private Submission sub(Student s) {
        return store.findSubmission(assignment.getId(), s.getId());
    }

    private String statusOf(Student s) {
        Submission sub = sub(s);
        if (sub == null) {
            return assignment.isOverdue() ? "Missing" : "Not submitted";
        }
        return sub.isGraded() ? "Graded" : "Submitted";
    }

    private boolean needsGrade(Student s) {
        Submission sub = sub(s);
        return sub != null && !sub.isGraded();
    }

    private static String trim(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    private Student firstToGrade() {
        for (Student s : students) {
            if (needsGrade(s)) {
                return s;
            }
        }
        return students.isEmpty() ? null : students.get(0);
    }

    /** The next student after "from" (wrapping around) who handed in work that has no grade yet. */
    private Student nextToGrade(Student from) {
        int start = students.indexOf(from);
        for (int i = 1; i < students.size(); i++) {
            Student s = students.get((start + i) % students.size());
            if (needsGrade(s)) {
                return s;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ list and filter

    private void setFilter(Filter f) {
        this.filter = f;
        rebuildList(current);
    }

    private boolean visible(Student s) {
        switch (filter) {
            case TO_GRADE:
                return needsGrade(s);
            case GRADED:
                Submission sub = sub(s);
                return sub != null && sub.isGraded();
            default:
                return true;
        }
    }

    /** Refills the list for the current filter and selects "keep" if it is still in the list. */
    private void rebuildList(Student keep) {
        adjusting = true;
        listModel.clear();
        int toGrade = 0;
        int graded = 0;
        for (Student s : students) {
            if (needsGrade(s)) {
                toGrade++;
            }
            Submission sub = sub(s);
            if (sub != null && sub.isGraded()) {
                graded++;
            }
            if (visible(s)) {
                listModel.addElement(s);
            }
        }
        allPill.setText("All " + students.size());
        toGradePill.setText("To grade " + toGrade);
        gradedPill.setText("Graded " + graded);
        int index = keep == null ? -1 : listModel.indexOf(keep);
        if (index < 0 && !listModel.isEmpty()) {
            index = 0;
        }
        if (index >= 0) {
            list.setSelectedIndex(index);
            list.ensureIndexIsVisible(index);
        } else {
            list.clearSelection();
        }
        adjusting = false;
        showSelected();
    }

    private void updateProgress() {
        int submitted = 0;
        int graded = 0;
        for (Student s : students) {
            Submission sub = sub(s);
            if (sub != null) {
                submitted++;
                if (sub.isGraded()) {
                    graded++;
                }
            }
        }
        int missing = students.size() - submitted;
        progressText.setText(graded + " of " + submitted + " submissions graded"
                + (missing > 0 ? "   -   " + missing + " not handed in" : ""));
        progress.setFraction(submitted == 0 ? 0 : (double) graded / submitted);
    }

    // ------------------------------------------------------------------ right side

    private void showSelected() {
        Student s = list.getSelectedValue();
        current = s;
        Submission sub = s == null ? null : sub(s);

        nameLabel.setText(s == null ? "No student selected" : s.getFullName());
        chipHolder.removeAll();
        if (s != null) {
            chipHolder.add(Chip.of(statusOf(s)));
        }
        chipHolder.revalidate();
        chipHolder.repaint();

        if (sub == null) {
            metaLabel.setText(s == null ? " " : "Nothing has been handed in yet");
            metaLabel.setForeground(Theme.MUTED);
            answer.setForeground(Theme.MUTED);
            answer.setText(s == null ? "" : "There is no answer to grade yet.");
        } else {
            boolean late = sub.getSubmittedAt().toLocalDate().isAfter(assignment.getDueDate());
            metaLabel.setText("Handed in " + sub.getSubmittedAt().format(Theme.DATE_TIME)
                    + (late ? "  -  after the due date" : ""));
            metaLabel.setForeground(late ? Theme.WARNING : Theme.MUTED);
            boolean onlyFiles = sub.getAnswer().isEmpty();          // the student handed in files only
            answer.setForeground(onlyFiles ? Theme.MUTED : Theme.TEXT);
            answer.setText(onlyFiles ? "No written answer - see the files below." : sub.getAnswer());
        }
        answer.setCaretPosition(0);
        files.setAttachments(sub == null ? List.of() : sub.getAttachments());
        filesBox.setVisible(sub != null && !sub.getAttachments().isEmpty());   // only when there are files
        grade.setText(sub != null && sub.isGraded() ? trim(sub.getGrade()) : "");
        feedback.setText(sub != null && sub.getFeedback() != null ? sub.getFeedback() : "");
        for (JComponent c : editors) {
            c.setEnabled(sub != null);
        }
        showMessage(" ", Theme.MUTED, false);
        if (sub != null) {
            SwingUtilities.invokeLater(() -> {
                grade.requestFocusInWindow();
                grade.selectAll();
            });
        }
    }

    private void showMessage(String text, Color colour, boolean fade) {
        if (messageTimer != null) {
            messageTimer.stop();
        }
        message.setText(text);
        message.setForeground(colour);
        if (fade) {
            messageTimer = new Timer(3000, e -> message.setText(" "));
            messageTimer.setRepeats(false);
            messageTimer.start();
        }
    }

    private void saveAndGo(boolean next) {
        Submission sub = current == null ? null : sub(current);
        if (sub == null) {
            return;
        }
        double value;
        try {
            value = Double.parseDouble(grade.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            showMessage("Type the grade as a number, for example 8.5", Theme.DANGER, false);
            grade.requestFocusInWindow();
            return;
        }
        if (value < 0 || value > assignment.getMaxGrade()) {
            showMessage("The grade must be between 0 and " + assignment.getMaxGrade(), Theme.DANGER, false);
            grade.requestFocusInWindow();
            return;
        }
        sub.grade(value, feedback.getText().trim());
        store.saveSubmission(sub);

        Student saved = current;
        String shown = value == Math.floor(value) ? String.valueOf((int) value) : String.valueOf(value);
        Theme.info(this, "Grade saved: " + saved.getFullName() + " got " + shown + " / "
                + assignment.getMaxGrade() + ". The student can see it now.");
        Student target = next ? nextToGrade(saved) : saved;
        updateProgress();
        rebuildList(target == null ? saved : target);
        if (next && target == null) {
            showMessage("Saved. Every submission has a grade now.", Theme.SUCCESS, true);
        } else if (next) {
            showMessage("Saved " + saved.getFullName().split(" ")[0] + "'s grade", Theme.SUCCESS, true);
        } else {
            showMessage("Saved", Theme.SUCCESS, true);
        }
    }

    // ------------------------------------------------------------------ small custom components

    /** The row of one student in the list: initials badge, name, and grade or status. */
    private class StudentCell extends JPanel implements ListCellRenderer<Student> {
        private static final long serialVersionUID = 1L;

        private Student student;
        private boolean selected;

        @Override
        public Component getListCellRendererComponent(JList<? extends Student> l, Student value, int index,
                                                      boolean isSelected, boolean hasFocus) {
            this.student = value;
            this.selected = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(selected ? Theme.ACCENT_SOFT : Color.WHITE);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(new Color(0xEEF1F6));
            g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            if (selected) {
                g2.setColor(Theme.ACCENT);
                g2.fillRect(0, 0, 3, getHeight() - 1);
            }

            String status = statusOf(student);
            Color[] colours = Theme.chipColors(status);
            Color badgeBg = colours == null ? new Color(0xEEF1F8) : colours[1];
            Color badgeFg = colours == null ? Theme.MUTED : colours[0];
            int cy = getHeight() / 2;
            g2.setColor(badgeBg);
            g2.fillOval(16, cy - 18, 36, 36);
            g2.setColor(badgeFg);
            g2.setFont(Theme.font(13, true));
            String initials = initials(student.getFullName());
            g2.drawString(initials, 34 - g2.getFontMetrics().stringWidth(initials) / 2, cy + 5);

            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.font(14, true));
            g2.drawString(student.getFullName(), 66, cy - 2);

            Submission sub = sub(student);
            String right;
            Color rightColour;
            if (sub != null && sub.isGraded()) {
                right = trim(sub.getGrade()) + " / " + assignment.getMaxGrade();
                rightColour = Theme.SUCCESS;
            } else if (sub != null) {
                right = "To grade";
                rightColour = Theme.WARNING;
            } else {
                right = status;
                rightColour = status.equals("Missing") ? Theme.DANGER : Theme.MUTED;
            }
            g2.setColor(rightColour);
            g2.setFont(Theme.font(12, true));
            g2.drawString(right, 66, cy + 16);
            g2.dispose();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(100, 62);
        }
    }

    private static String initials(String fullName) {
        List<String> parts = new ArrayList<>();
        for (String p : fullName.trim().split("\\s+")) {
            if (!p.endsWith(".")) {
                parts.add(p);
            }
        }
        if (parts.isEmpty()) {
            return "?";
        }
        String a = parts.get(0).substring(0, 1);
        String b = parts.size() > 1 ? parts.get(parts.size() - 1).substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    /** A filter button that looks like a pill. */
    private static class Pill extends JToggleButton {
        private static final long serialVersionUID = 1L;

        Pill(String text) {
            super(text);
            setFont(Theme.font(12, true));
            setFocusPainted(false);
            setMargin(new java.awt.Insets(0, 0, 0, 0));
            setBorder(javax.swing.BorderFactory.createEmptyBorder());
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(getFontMetrics(getFont()).stringWidth(getText()) + 28, 30);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isSelected() ? Theme.ACCENT : (getModel().isRollover() ? new Color(0xEEF1F8) : Color.WHITE));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 30, 30);
            if (!isSelected()) {
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 30, 30);
            }
            g2.dispose();
            setForeground(isSelected() ? Color.WHITE : Theme.TEXT);
            super.paintComponent(g);
        }
    }

    /** The thin bar that shows how many of the handed-in submissions are graded. */
    private static class ProgressBar extends JPanel {
        private static final long serialVersionUID = 1L;

        private double fraction;

        ProgressBar() {
            setOpaque(false);
        }

        void setFraction(double f) {
            this.fraction = f;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xE2E6EF));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            if (fraction > 0) {
                g2.setColor(Theme.SUCCESS);
                g2.fillRoundRect(0, 0, (int) Math.max(getHeight(), getWidth() * fraction), getHeight(),
                        getHeight(), getHeight());
            }
            g2.dispose();
        }
    }
}