package model;

import java.io.Serializable;

/**
 * A file that a student added to a submission (a document, a picture, a zip ...). The whole content of the
 * file is kept, so it is saved in the data file together with the submission and the teacher can open it
 * on any computer.
 */
public class Attachment implements Serializable {
    private static final long serialVersionUID = 1L;

    /** The largest file a student may add: 10 MB (everything is kept in the one data file). */
    public static final long MAX_SIZE = 10L * 1024 * 1024;

    private final String fileName;
    private final byte[] content;

    public Attachment(String fileName, byte[] content) {
        this.fileName = fileName;
        this.content = content;
    }

    public String getFileName() {
        return fileName;
    }

    public byte[] getContent() {
        return content;
    }

    /** The size in a form people read, e.g. "240 KB" or "1.3 MB". */
    public String getSizeText() {
        long bytes = content.length;
        if (bytes < 1024) {
            return bytes + " bytes";
        }
        if (bytes < 1024 * 1024) {
            return (bytes / 1024) + " KB";
        }
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
