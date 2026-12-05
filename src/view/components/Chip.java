package view.components;

import view.Theme;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A small coloured pill with a status word, for example "Graded" or "Overdue". */
public class Chip extends JLabel {
    private static final long serialVersionUID = 1L;

    private final Color background;

    public Chip(String text, Color foreground, Color background) {
        super(text, SwingConstants.CENTER);
        this.background = background;
        setForeground(foreground);
        setFont(Theme.font(12, true));
        setOpaque(false);
    }

    /** Picks the colours from the word itself (see Theme.chipColors). */
    public static Chip of(String text) {
        Color[] c = Theme.chipColors(text);
        return c == null ? new Chip(text, Theme.MUTED, new Color(0xEEF1F8)) : new Chip(text, c[0], c[1]);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 24, 24);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(background);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}