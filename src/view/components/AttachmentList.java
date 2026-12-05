package view.components;

import model.Attachment;
import view.Theme;

import javax.swing.DefaultListModel;
import javax.swing.JFileChooser;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The files of a submission.
 * - For the student (editable): a dashed "drop area". Files dragged from the computer (File Explorer, the
 *   Desktop) and dropped on it are added; a click on it (or Enter) opens the file picker. Each added file
 *   is a row with an "x" that removes it (the Delete key removes the selected row).
 * - For the teacher (read only): the rows; the round arrow at the end of a row saves a copy of that file.
 * A double-click (or Enter) on a row opens the file with the program Windows uses for it.
 */
public class AttachmentList extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int ROW = 46;                 // height of one file row

    private final boolean editable;
    private final DefaultListModel<Attachment> model = new DefaultListModel<>();
    private final JList<Attachment> list = new JList<>(model);
    private final JScrollPane rows;

    /**
     * @param editable true for the student before grading, false for the teacher (and after grading)
     * @param visibleRows how many file rows fit without scrolling
     */
    public AttachmentList(boolean editable, int visibleRows) {
        super(new BorderLayout(0, 10));
        this.editable = editable;
        setOpaque(false);

        // ---- the rows of files ----
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(ROW);
        list.setCellRenderer(new FileRow());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int i = rowAt(e);
                if (i >= 0 && onRowButton(e, i)) {       // the round button at the end of the row
                    if (editable) {
                        removeFile(i);
                    } else {
                        saveAs(model.get(i));
                    }
                } else if (e.getClickCount() == 2 && i >= 0) {
                    open();
                }
            }
        });
        list.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {       // a hand and a tip over the round button
                int i = rowAt(e);
                boolean onButton = i >= 0 && onRowButton(e, i);
                list.setCursor(Cursor.getPredefinedCursor(onButton ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                list.setToolTipText(i < 0 ? null : onButton ? (editable ? "Remove this file" : "Save a copy of this file")
                        : "Double-click to open");
            }
        });
        list.registerKeyboardAction(e -> open(), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), WHEN_FOCUSED);
        if (editable) {
            list.registerKeyboardAction(e -> {
                if (list.getSelectedIndex() >= 0) {
                    removeFile(list.getSelectedIndex());
                }
            }, KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), WHEN_FOCUSED);
        }
        rows = Theme.scroll(list);
        rows.setPreferredSize(new Dimension(100, visibleRows * ROW + 10));

        if (editable) {
            DropZone zone = new DropZone();
            add(zone, BorderLayout.NORTH);
            add(rows, BorderLayout.CENTER);
            new DropTarget(list, DnDConstants.ACTION_COPY, zone.dropListener, true);   // dropping on the rows works too
        } else {
            add(none, BorderLayout.NORTH);
            add(rows, BorderLayout.CENTER);
        }
        this.visibleRows = visibleRows;
        filesChanged();
    }

    private final javax.swing.JLabel none = Theme.muted("No files were added.");     // read only, no files
    private int visibleRows;

    /** Shows these files. */
    public void setAttachments(List<Attachment> files) {
        model.clear();
        files.forEach(model::addElement);
        filesChanged();
    }

    /** The files now in the list (what the student will hand in). */
    public List<Attachment> getAttachments() {
        List<Attachment> files = new ArrayList<>();
        for (int i = 0; i < model.size(); i++) {
            files.add(model.get(i));
        }
        return files;
    }

    /** The JList of the rows (used by the checks). */
    public JList<Attachment> getList() {
        return list;
    }

    /** Adds files as if they were dropped on the drop area (used by the checks). */
    public void addDroppedFiles(List<File> files) {
        addFiles(files);
    }

    // ------------------------------------------------------------------ adding, removing, opening, saving

    /** Opens the file picker; the chosen files are added. */
    private void browse() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Add files");
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            addFiles(List.of(chooser.getSelectedFiles()));
        }
    }

    /** Reads each file and adds it (used by the file picker and by drag and drop). */
    private void addFiles(List<File> chosen) {
        List<String> notAdded = new ArrayList<>();
        for (File f : chosen) {
            if (f.isDirectory()) {                     // a folder cannot be handed in, only files
                notAdded.add(f.getName() + " (a folder)");
                continue;
            }
            if (f.length() > Attachment.MAX_SIZE) {
                notAdded.add(f.getName());
                continue;
            }
            try {
                model.addElement(new Attachment(f.getName(), Files.readAllBytes(f.toPath())));
            } catch (IOException ex) {
                Theme.error(this, "Could not read the file " + f.getName() + ".");
            }
        }
        filesChanged();
        if (!notAdded.isEmpty()) {
            Theme.error(this, "These were not added (only files of up to 10 MB can be added): " + String.join(", ", notAdded));
        }
    }

    private void removeFile(int index) {
        model.remove(index);
        filesChanged();
    }

    /** The rows are shown only when there are files; the student's window grows or shrinks to fit. */
    private void filesChanged() {
        boolean any = !model.isEmpty();
        none.setVisible(!editable && !any);              // teacher: a short line instead of an empty box
        // the box is as tall as the files in it, up to visibleRows; after that it scrolls
        int shown = Math.max(1, Math.min(model.size(), visibleRows));
        rows.setPreferredSize(new Dimension(100, shown * ROW + 10));
        rows.setVisible(any);
        Window window = SwingUtilities.getWindowAncestor(this);
        if (editable && window != null && window.isShowing()) {
            window.pack();                               // the student's window grows or shrinks to fit
        }
        revalidate();
        repaint();
    }

    /** Writes the selected file to a temporary folder and opens it with the program Windows uses for it. */
    private void open() {
        Attachment a = selected();
        if (a == null) {
            return;
        }
        try {
            Path folder = Files.createTempDirectory("ms-classroom");
            Path file = folder.resolve(Path.of(a.getFileName()).getFileName().toString());   // name only, no folders
            Files.write(file, a.getContent());
            file.toFile().deleteOnExit();
            folder.toFile().deleteOnExit();
            Desktop.getDesktop().open(file.toFile());
        } catch (IOException | UnsupportedOperationException ex) {
            Theme.error(this, "This file could not be opened.");
        }
    }

    /** Saves a copy of a file where the user chooses. */
    private void saveAs(Attachment a) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save a copy of the file");
        chooser.setSelectedFile(new File(Path.of(a.getFileName()).getFileName().toString()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (target.exists() && !Theme.confirm(this, target.getName() + " already exists. Replace it?")) {
            return;
        }
        try {
            Files.write(target.toPath(), a.getContent());
            Theme.info(this, "Saved: " + target.getAbsolutePath());
        } catch (IOException ex) {
            Theme.error(this, "The file could not be saved there.");
        }
    }

    /** The selected file, or the only file when there is just one; null (with a message) otherwise. */
    private Attachment selected() {
        if (list.getSelectedValue() != null) {
            return list.getSelectedValue();
        }
        if (model.size() == 1) {
            return model.get(0);
        }
        if (!model.isEmpty()) {
            Theme.error(this, "Select a file first.");
        }
        return null;
    }

    private int rowAt(MouseEvent e) {
        int i = list.locationToIndex(e.getPoint());
        return i >= 0 && list.getCellBounds(i, i).contains(e.getPoint()) ? i : -1;
    }

    /** Is the mouse on the round button at the right end of row i ("x" or download)? */
    private boolean onRowButton(MouseEvent e, int i) {
        Rectangle r = list.getCellBounds(i, i);
        return e.getX() >= r.x + r.width - 44;
    }

    // ------------------------------------------------------------------ how it looks

    /** The colour of the small badge of a file, by its type (the letters after the last dot). */
    private static Color badgeColor(String type) {
        switch (type) {
            case "PDF":
                return new Color(0xDC2F3A);
            case "DOC": case "DOCX": case "TXT": case "RTF":
                return new Color(0x2F6FDE);
            case "XLS": case "XLSX": case "CSV":
                return new Color(0x1E9E5A);
            case "PPT": case "PPTX":
                return new Color(0xE8710C);
            case "PNG": case "JPG": case "JPEG": case "GIF": case "BMP":
                return new Color(0x8B3FC9);
            case "ZIP": case "RAR": case "7Z":
                return new Color(0x6B7280);
            default:
                return Theme.ACCENT;
        }
    }

    private static String typeOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String t = dot < 0 || dot == fileName.length() - 1 ? "FILE" : fileName.substring(dot + 1).toUpperCase(Locale.ROOT);
        return t.length() > 4 ? t.substring(0, 4) : t;
    }

    /** One file: a coloured badge with its type, the name, the size and (for the student) an "x". */
    private class FileRow extends JPanel implements ListCellRenderer<Attachment> {
        private static final long serialVersionUID = 1L;

        private Attachment file;
        private boolean selected;
        private boolean last;

        @Override
        public Component getListCellRendererComponent(JList<? extends Attachment> l, Attachment value, int index,
                                                      boolean isSelected, boolean hasFocus) {
            file = value;
            selected = isSelected;
            last = index == model.size() - 1;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(selected ? Theme.ACCENT_SOFT : Color.WHITE);
            g2.fillRect(0, 0, w, h);
            if (!last) {
                g2.setColor(Theme.BORDER);
                g2.drawLine(12, h - 1, w - 12, h - 1);
            }
            // badge with the type of the file
            String type = typeOf(file.getFileName());
            g2.setColor(badgeColor(type));
            g2.fillRoundRect(12, (h - 30) / 2, 38, 30, 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(10, true));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(type, 12 + (38 - fm.stringWidth(type)) / 2, h / 2 + fm.getAscent() / 2 - 2);
            // name and size
            int textRight = w - 50;
            g2.setFont(Theme.font(13, true));
            g2.setColor(Theme.TEXT);
            g2.drawString(fit(g2, file.getFileName(), textRight - 62), 62, h / 2 - 3);
            g2.setFont(Theme.font(12, false));
            g2.setColor(Theme.MUTED);
            g2.drawString(file.getSizeText(), 62, h / 2 + 14);
            // the round button at the end: "x" removes the file (student), an arrow saves a copy (teacher)
            int cx = w - 26;
            int cy = h / 2;
            g2.setColor(editable ? new Color(0xF1F3F8) : Theme.ACCENT_SOFT);
            g2.fillOval(cx - 13, cy - 13, 26, 26);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (editable) {
                g2.setColor(Theme.MUTED);
                g2.drawLine(cx - 4, cy - 4, cx + 4, cy + 4);
                g2.drawLine(cx + 4, cy - 4, cx - 4, cy + 4);
            } else {
                g2.setColor(Theme.ACCENT);
                g2.drawLine(cx, cy - 6, cx, cy + 3);          // arrow down into a tray
                g2.drawLine(cx - 4, cy - 1, cx, cy + 3);
                g2.drawLine(cx + 4, cy - 1, cx, cy + 3);
                g2.drawLine(cx - 6, cy + 6, cx + 6, cy + 6);
            }
            g2.dispose();
        }

        /** Shortens a long name with "..." so it never runs into the size or the "x". */
        private String fit(Graphics2D g2, String text, int width) {
            FontMetrics fm = g2.getFontMetrics();
            if (fm.stringWidth(text) <= width) {
                return text;
            }
            String s = text;
            while (!s.isEmpty() && fm.stringWidth(s + "...") > width) {
                s = s.substring(0, s.length() - 1);
            }
            return s + "...";
        }
    }

    /**
     * The dashed area of the student: files can be dropped on it, a click (or Enter / Space) opens the file
     * picker. It turns blue while files are dragged over it or the mouse is on it.
     */
    private class DropZone extends JPanel {
        private static final long serialVersionUID = 1L;

        private boolean active;

        /** Takes the files dropped on the area (or on the rows below it). */
        final DropTargetAdapter dropListener = new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent e) {
                if (e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    e.acceptDrag(DnDConstants.ACTION_COPY);
                    setActive(true);
                } else {
                    e.rejectDrag();
                }
            }

            @Override
            public void dragExit(DropTargetEvent e) {
                setActive(false);
            }

            @Override
            @SuppressWarnings("unchecked")
            public void drop(DropTargetDropEvent e) {
                setActive(false);
                if (!e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    e.rejectDrop();
                    return;
                }
                e.acceptDrop(DnDConstants.ACTION_COPY);
                try {
                    addFiles((List<File>) e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor));
                    e.dropComplete(true);
                } catch (Exception ex) {
                    e.dropComplete(false);
                }
            }
        };

        DropZone() {
            setOpaque(false);
            setPreferredSize(new Dimension(100, 92));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText("Drag files here from your computer, or click to choose them");
            new DropTarget(this, DnDConstants.ACTION_COPY, dropListener, true);
            Theme.keyboardClick(this, AttachmentList.this::browse);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    browse();
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    setActive(true);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setActive(false);
                }
            });
        }

        void setActive(boolean a) {
            active = a;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            // light background and a dashed rounded outline
            g2.setColor(active ? Theme.ACCENT_SOFT : new Color(0xF8FAFF));
            g2.fillRoundRect(1, 1, w - 3, h - 3, 16, 16);
            g2.setColor(active ? Theme.ACCENT : new Color(0xB9C3DD));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{6f, 5f}, 0f));
            g2.drawRoundRect(1, 1, w - 3, h - 3, 16, 16);
            if (isFocusOwner()) {
                Theme.paintFocusRing(g2, this, w - 1, h - 1, 16);
            }

            // the texts, centred together with the upload icon on their left
            String start = "Drag files here or ";
            String link = "browse";
            String hint = "Any type of file, up to 10 MB each";
            g2.setFont(Theme.font(14, true));
            FontMetrics big = g2.getFontMetrics();
            int titleWidth = big.stringWidth(start + link);
            g2.setFont(Theme.font(12, false));
            int hintWidth = g2.getFontMetrics().stringWidth(hint);
            int icon = 40;
            int groupWidth = icon + 14 + Math.max(titleWidth, hintWidth);
            int x = (w - groupWidth) / 2;
            int cy = h / 2;

            // upload icon: a soft blue circle with an arrow pointing up into a tray
            g2.setColor(active ? Color.WHITE : Theme.ACCENT_SOFT);
            g2.fillOval(x, cy - icon / 2, icon, icon);
            g2.setColor(Theme.ACCENT);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int ix = x + icon / 2;
            g2.drawLine(ix, cy - 8, ix, cy + 4);
            g2.drawLine(ix - 5, cy - 3, ix, cy - 8);
            g2.drawLine(ix + 5, cy - 3, ix, cy - 8);
            g2.drawLine(ix - 9, cy + 3, ix - 9, cy + 8);
            g2.drawLine(ix - 9, cy + 8, ix + 9, cy + 8);
            g2.drawLine(ix + 9, cy + 8, ix + 9, cy + 3);

            int tx = x + icon + 14;
            g2.setFont(Theme.font(14, true));
            g2.setColor(Theme.TEXT);
            g2.drawString(start, tx, cy - 3);
            g2.setColor(Theme.ACCENT);
            int linkX = tx + big.stringWidth(start);
            g2.drawString(link, linkX, cy - 3);
            g2.drawLine(linkX, cy, linkX + big.stringWidth(link), cy);        // underlined like a link
            g2.setFont(Theme.font(12, false));
            g2.setColor(Theme.MUTED);
            g2.drawString(hint, tx, cy + 15);
            g2.dispose();
        }
    }
}
