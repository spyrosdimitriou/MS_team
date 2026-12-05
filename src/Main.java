import mockdb.IDataStore;
import mockdb.impl.DataStoreImpl;
import view.LoginFrame;
import view.Theme;

import javax.swing.SwingUtilities;
import java.nio.file.Files;
import java.nio.file.Path;

/** Starts MS Classroom. The data is saved in the file ms-classroom-data.ser. */
public class Main {
    public static void main(String[] args) {
        // The file is looked for in the folder the program was started from. In the Windows version
        // (MS Classroom.exe, made by build-windows.ps1) it is always the folder of the .exe, so the data
        // file next to the .exe is found however the program is started (e.g. from a shortcut).
        String exe = System.getProperty("jpackage.app-path");          // set only when started as the .exe
        Path file = exe != null
                ? Path.of(exe).toAbsolutePath().getParent().resolve("ms-classroom-data.ser")
                : Path.of("ms-classroom-data.ser").toAbsolutePath();
        System.out.println("Data file: " + file
                + (Files.exists(file) ? "  (already exists - delete it to start with the data from DataStoreImpl)"
                : "  (does not exist yet - it will be created now from DataStoreImpl)"));

        SwingUtilities.invokeLater(() -> {
            Theme.install();
            IDataStore store = new DataStoreImpl(file);
            new LoginFrame(store).setVisible(true);
        });
    }
}