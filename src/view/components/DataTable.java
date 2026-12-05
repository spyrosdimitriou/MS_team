package view.components;

import view.Theme;

import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

/**
 * The table used on every screen. Compared with a normal JTable it highlights the row under the
 * mouse and shows a friendly message in the middle when there are no rows (an "empty state").
 */
public class DataTable extends JTable {
    private static final long serialVersionUID = 1L;

    private String emptyText = "";
    private int hoverRow = -1;

    public DataTable(TableModel model) {
        super(model);
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                if (row != hoverRow) {
                    hoverRow = row;
                    repaint();
                }
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                hoverRow = -1;
                repaint();
            }
        });
    }

    public int getHoverRow() {
        return hoverRow;
    }

    /** The message shown when the table has no rows. Use \n for a second line. */
    public void setEmptyText(String text) {
        this.emptyText = text == null ? "" : text;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getRowCount() == 0 && !emptyText.isEmpty()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Rectangle r = getVisibleRect();
            String[] lines = emptyText.split("\n");
            int lineHeight = 22;
            int y = r.y + Math.max(60, r.height / 3) - lines.length * lineHeight / 2;
            for (int i = 0; i < lines.length; i++) {
                g2.setFont(Theme.font(i == 0 ? 15 : 13, i == 0));
                g2.setColor(i == 0 ? Theme.TEXT : Theme.MUTED);
                int w = g2.getFontMetrics().stringWidth(lines[i]);
                g2.drawString(lines[i], r.x + (r.width - w) / 2, y + i * lineHeight);
            }
            g2.dispose();
        }
    }
}