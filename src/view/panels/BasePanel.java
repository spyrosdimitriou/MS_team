package view.panels;

import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import view.TabOrder;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Common layout of every screen: a title with a subtitle on the left, a toolbar for buttons on
 * the right and the content below. Every screen can be refreshed, because the data may have been
 * changed by another user since the screen was last shown.
 */
public abstract class BasePanel extends JPanel {
    /** Buttons (and pickers) of the screen go here. */
    protected final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    /** An optional row under the title (used by the teacher screens for the course picker). */
    protected final JPanel belowTitle = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    protected BasePanel(String title, String subtitle) {
        super(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(Theme.title(title));
        if (subtitle != null && !subtitle.isEmpty()) {     // an empty subtitle means: show no text under the title
            titles.add(Box.createVerticalStrut(4));
            titles.add(Theme.muted(subtitle));
        }
        belowTitle.setOpaque(false);
        belowTitle.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(belowTitle);

        toolbar.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        header.add(titles, BorderLayout.WEST);
        header.add(toolbar, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
    }

    protected void setContent(JComponent content) {
        add(content, BorderLayout.CENTER);
        this.content = content;
    }

    private JComponent content;

    /**
     * The order of the Tab key inside this screen: first the fields under the title (search, filters,
     * course drop-down), then the content (the list: Tab goes row by row), then the buttons of the toolbar.
     * MainFrame adds the menu on the left after these (see view.TabOrder).
     */
    public List<Component> tabOrder() {
        List<Component> order = new ArrayList<>();
        TabOrder.collect(belowTitle, order);
        if (content != null) {
            TabOrder.collect(content, order);
        }
        TabOrder.collect(toolbar, order);
        return order;
    }

    /** Reloads the data from the store. Called every time the screen is shown. */
    public abstract void refresh();
}