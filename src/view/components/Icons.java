package view.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Small line icons drawn with Java2D, so the app needs no image files. */
public final class Icons {
    private Icons() {
    }

    /** Draws the icon with the given name into a size x size square at (x, y). */
    public static void paint(Graphics2D g0, String name, int x, int y, int size, Color color) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        double s = size / 20.0;
        g.scale(s, s);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (name) {
            case "dashboard":
                g.draw(new RoundRectangle2D.Double(2.5, 2.5, 6, 6, 2, 2));
                g.draw(new RoundRectangle2D.Double(11.5, 2.5, 6, 6, 2, 2));
                g.draw(new RoundRectangle2D.Double(2.5, 11.5, 6, 6, 2, 2));
                g.draw(new RoundRectangle2D.Double(11.5, 11.5, 6, 6, 2, 2));
                break;
            case "users":
                g.draw(new Ellipse2D.Double(6.5, 2.5, 7, 7));
                g.draw(new Arc2D.Double(3, 11.5, 14, 12, 0, 180, Arc2D.OPEN));
                break;
            case "courses": {
                Path2D p = new Path2D.Double();
                p.moveTo(3, 4.5);
                p.lineTo(10, 6.5);
                p.lineTo(17, 4.5);
                p.lineTo(17, 15.5);
                p.lineTo(10, 17.5);
                p.lineTo(3, 15.5);
                p.closePath();
                g.draw(p);
                g.drawLine(10, 7, 10, 17);
                break;
            }
            case "announcements":
                g.draw(new RoundRectangle2D.Double(2.5, 3.5, 15, 10.5, 3, 3));
                g.drawLine(6, 14, 6, 17);
                g.drawLine(6, 17, 10, 14);
                g.drawLine(6, 7, 14, 7);
                g.drawLine(6, 10, 11, 10);
                break;
            case "assignments":
                g.draw(new RoundRectangle2D.Double(4, 3.5, 12, 14, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(7.5, 1.8, 5, 3.4, 1.5, 1.5));
                g.drawLine(7, 9, 13, 9);
                g.drawLine(7, 13, 11, 13);
                break;
            case "grades": {
                Path2D star = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double r = i % 2 == 0 ? 8 : 3.5;
                    double a = Math.PI / 2 + i * Math.PI / 5;
                    double px = 10 + r * Math.cos(a);
                    double py = 10.5 - r * Math.sin(a);
                    if (i == 0) {
                        star.moveTo(px, py);
                    } else {
                        star.lineTo(px, py);
                    }
                }
                star.closePath();
                g.draw(star);
                break;
            }
            case "logout": {
                Path2D door = new Path2D.Double();
                door.moveTo(8, 3);
                door.lineTo(4, 3);
                door.lineTo(4, 17);
                door.lineTo(8, 17);
                g.draw(door);
                g.drawLine(8, 10, 17, 10);
                g.drawLine(14, 7, 17, 10);
                g.drawLine(14, 13, 17, 10);
                break;
            }
            case "calendar":
                g.draw(new RoundRectangle2D.Double(2.5, 4, 15, 13.5, 3, 3));
                g.drawLine(3, 8, 17, 8);
                g.drawLine(7, 2, 7, 5);
                g.drawLine(13, 2, 13, 5);
                g.fill(new RoundRectangle2D.Double(6, 11, 2.5, 2.5, 1, 1));
                g.fill(new RoundRectangle2D.Double(11.5, 11, 2.5, 2.5, 1, 1));
                break;
            case "check": {
                Path2D c = new Path2D.Double();
                c.moveTo(4, 10.5);
                c.lineTo(8.5, 15);
                c.lineTo(16, 5.5);
                g.draw(c);
                break;
            }
            default:
                g.draw(new Ellipse2D.Double(4, 4, 12, 12));
        }
        g.dispose();
    }
}