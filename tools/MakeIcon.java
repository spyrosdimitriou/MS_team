import view.components.AppIcon;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * Helper tool, NOT part of MS Classroom. It saves the app's own "MS" icon (view.components.AppIcon) as a
 * Windows .ico file, so the Windows version (build-windows.ps1) shows the same icon as the windows.
 * An .ico file is a small table of contents followed by one PNG picture per size.
 *
 * How to run it (after compiling the app into "out"):
 *   javac -d out -cp out tools/MakeIcon.java
 *   java -cp out MakeIcon build/MS_Classroom.ico
 */
public class MakeIcon {
    public static void main(String[] args) throws IOException {
        int[] sizes = {16, 24, 32, 48, 64, 128, 256};
        List<byte[]> pictures = new ArrayList<>();
        for (int size : sizes) {
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            ImageIO.write((BufferedImage) AppIcon.create(size), "png", png);
            pictures.add(png.toByteArray());
        }
        int headerSize = 6 + 16 * sizes.length;
        int total = headerSize + pictures.stream().mapToInt(p -> p.length).sum();
        ByteBuffer ico = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        ico.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);   // "this is an icon with N sizes"
        int offset = headerSize;
        for (int i = 0; i < sizes.length; i++) {
            int s = sizes[i] == 256 ? 0 : sizes[i];                                   // 0 means 256 in the format
            ico.put((byte) s).put((byte) s).put((byte) 0).put((byte) 0);
            ico.putShort((short) 1).putShort((short) 32);
            ico.putInt(pictures.get(i).length).putInt(offset);
            offset += pictures.get(i).length;
        }
        for (byte[] p : pictures) {
            ico.put(p);
        }
        try (FileOutputStream out = new FileOutputStream(args[0])) {
            out.write(ico.array());
        }
        System.out.println("Wrote " + args[0]);
    }
}
