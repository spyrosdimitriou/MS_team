package view.components;

import view.Theme;

import javax.swing.JButton;
import javax.swing.KeyStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A flat button with rounded corners, a hover effect and a blue ring when it has the keyboard focus. */
public class RoundedButton extends JButton {
    private static final long serialVersionUID = 1L;

    public enum Kind { PRIMARY, SECONDARY, DANGER }

    private final Kind kind;
    private boolean compact = false;

    public RoundedButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setFont(Theme.font(13, true));
        setFocusPainted(false);
        setMargin(new java.awt.Insets(0, 0, 0, 0));
        setBorder(javax.swing.BorderFactory.createEmptyBorder());
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setForeground(kind == Kind.SECONDARY ? Theme.TEXT : Color.WHITE);
        enterPresses(this);
    }

    /** Enter presses the button that has the keyboard focus (Swing normally does this only with Space). */
    public static void enterPresses(JButton b) {
        b.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pressed");
        b.getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
    }

    /** A smaller version of the button, used for the quick-action buttons. */
    public RoundedButton compact() {
        this.compact = true;
        setFont(Theme.font(12, true));
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {                 // a size chosen with setPreferredSize wins (e.g. login button)
            return super.getPreferredSize();
        }
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + (compact ? 24 : 36), compact ? 28 : 36);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color base;
        switch (kind) {
            case DANGER:
                base = Theme.DANGER;
                break;
            case SECONDARY:
                base = Color.WHITE;
                break;
            default:
                base = Theme.ACCENT;
        }
        Color fill = base;
        if (!isEnabled()) {
            fill = new Color(0xEEF0F4);
        } else if (getModel().isPressed()) {
            fill = base.darker().darker();
        } else if (getModel().isRollover()) {
            fill = kind == Kind.SECONDARY ? new Color(0xEEF1F8) : base.darker();
        }
        int arc = compact ? 10 : 12;
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (kind == Kind.SECONDARY || !isEnabled()) {
            g2.setColor(isEnabled() ? Theme.BORDER : new Color(0xE3E6EC));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }
        if (isFocusOwner()) {               // ring that shows where the Tab key is
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.setColor(kind == Kind.SECONDARY ? Theme.ACCENT : new Color(255, 255, 255, 210));
            g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, arc - 2, arc - 2);
        }
        g2.dispose();
        setForeground(!isEnabled() ? new Color(0x9AA1AF) : (kind == Kind.SECONDARY ? Theme.TEXT : Color.WHITE));
        super.paintComponent(g);
    }
}