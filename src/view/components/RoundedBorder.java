package view.components;

import javax.swing.border.AbstractBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/**
 * A thin rounded outline with a white inside, used around tables and text boxes so that they look like
 * the rounded cards of the dashboard. The 4 pixel inset keeps the square content inside the rounded corners.
 */
public class RoundedBorder extends AbstractBorder {
    private static final long serialVersionUID = 1L;

    private final Color line;
    private final int arc;

    private final boolean fill;

    public RoundedBorder(Color line, int arc) {
        this(line, arc, true);
    }

    /** fill = false only draws the outline (for text boxes: a border is painted after the text, so a white
     *  fill would hide what the user typed). */
    public RoundedBorder(Color line, int arc, boolean fill) {
        this.line = line;
        this.arc = arc;
        this.fill = fill;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // The outline is drawn half a pixel further inside than usual. With a screen scale of 125% Windows
        // would otherwise round the last pixel away and the right and bottom lines would be cut off.
        RoundRectangle2D shape = new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 2, height - 2, arc, arc);
        if (fill) {
            g2.setColor(Color.WHITE);
            g2.fill(shape);
        }
        g2.setColor(line);
        g2.draw(shape);
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(4, 4, 4, 4);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.set(4, 4, 4, 4);
        return insets;
    }
}
