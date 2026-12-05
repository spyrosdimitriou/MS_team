package view.components;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** A thin scroll bar with a rounded thumb and no arrow buttons. */
public class ModernScrollBarUI extends BasicScrollBarUI {

    private JButton nothing() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return nothing();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return nothing();
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
        // no track: the thumb floats on the background
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isThumbRollover() || isDragging ? new Color(0x9AA3B5) : new Color(0xC9CFDC));
        boolean vertical = scrollbar.getOrientation() == java.awt.Adjustable.VERTICAL;
        int inset = 3;
        if (vertical) {
            g2.fillRoundRect(r.x + inset, r.y + 2, r.width - 2 * inset, r.height - 4, 8, 8);
        } else {
            g2.fillRoundRect(r.x + 2, r.y + inset, r.width - 4, r.height - 2 * inset, 8, 8);
        }
        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return new Dimension(12, 12);
    }
}