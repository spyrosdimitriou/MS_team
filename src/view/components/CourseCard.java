package view.components;

import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * The colourful course tile of the dashboard: a coloured header with the course name, a grey line under it
 * (for example the teacher) and a row of status pills. Clicking anywhere on it runs the given action.
 */
public class CourseCard extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int HEADER = 62;

    private final Color colour;
    private boolean hover;

    /**
     * @param chips  status words shown as pills, e.g. "2 to grade" (colours from Theme.chipColors)
     * @param onClick what happens when the card is clicked
     */
    public CourseCard(String name, String line, Color colour, String[] chips, Runnable onClick) {
        super(new BorderLayout());
        this.colour = colour;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(220, 150));
        setToolTipText(name);

        JLabel title = new JLabel("<html><body style='width:170px'>" + name.replace("<", "&lt;") + "</body></html>");
        title.setFont(Theme.font(15, true));
        title.setForeground(Color.WHITE);
        title.setVerticalAlignment(JLabel.TOP);
        title.setBorder(BorderFactory.createEmptyBorder(14, 16, 0, 16));
        title.setPreferredSize(new Dimension(100, HEADER));

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(10, 16, 12 + Card.SHADOW, 16));
        JLabel sub = Theme.muted(line);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        body.add(sub);
        JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        pills.setOpaque(false);
        pills.setAlignmentX(LEFT_ALIGNMENT);
        for (String chip : chips) {
            pills.add(Chip.of(chip));
            pills.add(javax.swing.Box.createHorizontalStrut(6));
        }
        body.add(pills);

        add(title, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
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
        Theme.keyboardClick(this, onClick);          // Tab stops on the card, Enter opens it
        addMouseListener(mouse);
        title.addMouseListener(mouse);
        body.addMouseListener(mouse);
        pills.addMouseListener(mouse);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1 - Card.SHADOW;
        for (int i = 1; i <= Card.SHADOW; i++) {                       // soft shadow, as in Card
            g2.setColor(new Color(31, 41, 55, hover ? 18 : 10));
            g2.fillRoundRect(0, i, w, h, Card.ARC, Card.ARC);
        }
        Shape card = new RoundRectangle2D.Double(0, 0, w, h, Card.ARC, Card.ARC);
        g2.setColor(Color.WHITE);
        g2.fill(card);
        g2.clip(card);                                                // the header keeps the rounded corners
        g2.setColor(hover ? colour.darker() : colour);
        g2.fillRect(0, 0, w + 1, HEADER);
        g2.setColor(new Color(255, 255, 255, 30));                    // decoration circle in the header
        g2.fillOval(w - 70, -30, 110, 110);
        g2.setClip(null);
        g2.setColor(Theme.BORDER);
        g2.draw(card);
        Theme.paintFocusRing(g2, this, w, h, Card.ARC);
        g2.dispose();
        super.paintComponent(g);
    }
}
