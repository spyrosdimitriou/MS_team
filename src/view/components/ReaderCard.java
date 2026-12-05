package view.components;

import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * A white card that shows one text to read: a title, a grey line under it (course, date ...) and the text.
 * Used below the tables of announcements and courses. When nothing is selected it shows a short hint.
 */
public class ReaderCard extends Card {
    private static final long serialVersionUID = 1L;

    private final String placeholder;
    private final JLabel title = new JLabel();
    private final JLabel meta = Theme.muted(" ");
    private final JTextArea body = new JTextArea();
    private final JPanel head = new JPanel();

    /** @param placeholder the hint shown while nothing is selected, e.g. "Select an announcement to read it." */
    public ReaderCard(String placeholder, int height) {
        super(new BorderLayout(0, 10));
        this.placeholder = placeholder;
        setPreferredSize(new Dimension(100, height));

        title.setFont(Theme.font(16, true));
        title.setForeground(Theme.TEXT);
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(title);
        head.add(meta);

        body.setEditable(false);
        body.setFocusable(false);                  // only for reading: the Tab key skips it
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setOpaque(false);
        body.setFont(Theme.font(13, false));
        body.setForeground(Theme.TEXT);
        body.setBorder(null);
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());

        add(head, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        clear();
    }

    /** Shows a text. */
    public void show(String heading, String info, String text) {
        head.setVisible(true);
        title.setText(heading);
        meta.setText(info == null || info.isEmpty() ? " " : info);
        body.setForeground(Theme.TEXT);
        body.setText(text);
        body.setCaretPosition(0);
    }

    /** Shows the hint again (nothing selected). */
    public void clear() {
        head.setVisible(false);                     // no empty title lines above the hint
        body.setForeground(Theme.MUTED);
        body.setText(placeholder);
    }
}
