package view.components;

import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** A flat drop-down: white box, thin border, small chevron. Use ModernComboUI.apply(combo). */
public class ModernComboUI extends BasicComboBoxUI {

    public static void apply(JComboBox<?> combo) {
        combo.setUI(new ModernComboUI());
        combo.setBackground(Color.WHITE);
        combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        combo.setFont(Theme.font(13, false));
        combo.setPreferredSize(new Dimension(Math.max(combo.getPreferredSize().width, 150), 36));
        combo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, false);
                setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                setBackground(selected && index >= 0 ? Theme.ACCENT_SOFT : Color.WHITE);
                setForeground(Theme.TEXT);
                // courses get the dot of their colour (the teacher's "Course" drop-down)
                setIcon(value instanceof model.Course ? Theme.courseDot(((model.Course) value).getId()) : null);
                setIconTextGap(8);
                return this;
            }
        });
    }

    @Override
    protected JButton createArrowButton() {
        JButton b = new JButton() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.MUTED);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.drawLine(cx - 4, cy - 2, cx, cy + 2);
                g2.drawLine(cx, cy + 2, cx + 4, cy - 2);
                g2.dispose();
            }
        };
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setContentAreaFilled(false);
        b.setFocusable(false);
        b.setPreferredSize(new Dimension(30, 30));
        return b;
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        g.setColor(Color.WHITE);
        g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
    }

    @Override
    protected ComboPopup createPopup() {
        BasicComboPopup popup = new BasicComboPopup(comboBox);
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return popup;
    }
}