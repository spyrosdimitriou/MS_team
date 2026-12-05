package view.components;

import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** A white rounded panel with a thin border and a soft shadow - the building block of the look of the app. */
public class Card extends JPanel {
    private static final long serialVersionUID = 1L;

    /** Roundness of the corners. */
    static final int ARC = 18;
    /** Pixels at the bottom used by the shadow. */
    static final int SHADOW = 3;

    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16 + SHADOW, 18));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1 - SHADOW;
        // shadow: three see-through layers, each a little lower, look like a soft blur
        for (int i = 1; i <= SHADOW; i++) {
            g2.setColor(new Color(31, 41, 55, 10));
            g2.fillRoundRect(0, i, w, h, ARC, ARC);
        }
        g2.setColor(Theme.CARD);
        g2.fillRoundRect(0, 0, w, h, ARC, ARC);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, w, h, ARC, ARC);
        Theme.paintFocusRing(g2, this, w, h, ARC);       // only when a clickable card has the keyboard focus
        g2.dispose();
        super.paintComponent(g);
    }
}
