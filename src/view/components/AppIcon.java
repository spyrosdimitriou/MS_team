package view.components;

import view.Theme;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * The icon of the app windows (top-left corner of the window and the taskbar). It is drawn with Java2D,
 * so no image file is needed. To change it: edit the colour, the letters or the shape below.
 */
public final class AppIcon {
    private static final String LETTERS = "MS";

    private AppIcon() {
    }

    /** One image of the given size in pixels. */
    public static Image create(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Theme.ACCENT);
        int arc = size / 4;
        g.fillRoundRect(0, 0, size, size, arc, arc);
        g.setColor(Color.WHITE);
        g.setFont(Theme.font(Math.round(size * 0.46f), true).deriveFont(Font.BOLD));
        FontMetrics fm = g.getFontMetrics();
        int x = (size - fm.stringWidth(LETTERS)) / 2;
        int y = (size - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(LETTERS, x, y);
        g.dispose();
        return img;
    }

    /** Several sizes, so Windows can pick the sharpest one for the title bar and the taskbar. */
    public static List<Image> all() {
        List<Image> images = new ArrayList<>();
        for (int size : new int[]{16, 24, 32, 48, 64, 128}) {
            images.add(create(size));
        }
        return images;
    }
}