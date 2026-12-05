package view.components;

import view.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.function.Supplier;

/**
 * The pop-up windows of the app (confirmations, messages and forms). They use the same buttons and
 * colours as the rest of the app, and a form shows its error inside the window instead of opening a second one.
 */
public final class AppDialog {
    private AppDialog() {
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    private static JLabel text(String message, Color color, boolean bold) {
        JLabel l = new JLabel("<html><body style='width:300px'>" + escape(message) + "</body></html>");
        l.setFont(Theme.font(13, bold));
        l.setForeground(color);
        return l;
    }

    private static JLabel heading(String title) {
        JLabel l = new JLabel(title);
        l.setFont(Theme.font(18, true));
        l.setForeground(Theme.TEXT);
        return l;
    }

    private static void show(Component parent, String title, JComponent center, JComponent error,
                             JButton ok, JButton cancel) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setResizable(false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        if (cancel != null) {
            buttons.add(cancel);
            cancel.addActionListener(e -> d.dispose());
        }
        buttons.add(ok);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        if (error != null) {
            south.add(error, BorderLayout.NORTH);
        }
        south.add(buttons, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(24, 26, 20, 26));
        root.add(heading(title), BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.getRootPane().setDefaultButton(ok);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        ok.putClientProperty("dialog", d);
        d.pack();
        d.setLocationRelativeTo(owner);
        d.setVisible(true);
    }

    /** Asks a yes/no question. Returns true when the user pressed the main button. */
    public static boolean confirm(Component parent, String title, String message, String okText, boolean danger) {
        boolean[] result = {false};
        RoundedButton ok = danger ? Theme.danger(okText) : Theme.primary(okText);
        RoundedButton cancel = Theme.secondary("Cancel");
        ok.addActionListener(e -> {
            result[0] = true;
            ((JDialog) ok.getClientProperty("dialog")).dispose();
        });
        show(parent, title, text(message, Theme.MUTED, false), null, ok, cancel);
        return result[0];
    }

    /**
     * Shows a longer text with simple formatting (bold words, coloured names, lists), for example the Help.
     * The text is HTML written in the program itself, so it is not escaped like the other messages.
     */
    public static void page(Component parent, String title, String html) {
        JLabel body = new JLabel("<html><body style='width:440px'>" + html + "</body></html>");
        body.setFont(Theme.font(13, false));
        body.setForeground(Theme.TEXT);
        RoundedButton ok = Theme.primary("Got it");
        ok.addActionListener(e -> ((JDialog) ok.getClientProperty("dialog")).dispose());
        show(parent, title, body, null, ok, null);
    }

    /** Shows a message with one button. */
    public static void message(Component parent, String title, String message) {
        RoundedButton ok = Theme.primary("OK");
        ok.addActionListener(e -> ((JDialog) ok.getClientProperty("dialog")).dispose());
        show(parent, title, text(message, Theme.MUTED, false), null, ok, null);
    }

    /**
     * Shows a form. The validator returns an error text (shown inside the window, the form stays open
     * with everything still filled in) or null when the input is fine. Returns true when saved.
     */
    public static boolean form(Component parent, String title, String okText, JPanel form,
                               Supplier<String> validator) {
        boolean[] result = {false};
        JLabel error = new JLabel(" ");
        error.setFont(Theme.font(12, true));
        error.setForeground(Theme.DANGER);
        RoundedButton ok = Theme.primary(okText);
        RoundedButton cancel = Theme.secondary("Cancel");
        ok.addActionListener(e -> {
            String problem = validator.get();
            JDialog d = (JDialog) ok.getClientProperty("dialog");
            if (problem == null) {
                result[0] = true;
                d.dispose();
            } else {
                error.setText("<html><body style='width:300px'>" + escape(problem) + "</body></html>");
                d.pack();
            }
        });
        show(parent, title, form, error, ok, cancel);
        return result[0];
    }
}