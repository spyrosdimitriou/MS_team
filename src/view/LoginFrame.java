package view;

import mockdb.IDataStore;
import model.User;
import view.components.AppIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/** The first window: brand panel on the left, sign-in form on the right. */
public class LoginFrame extends JFrame {

    // ---- The texts of the blue panel on the left. Change them here. ----
    private static final String APP_NAME = "MS Classroom";
    private static final String TAGLINE = "A unified academic platform for managing courses, "
            + "communicating with students and recording assessment results.";
    private static final String CREDIT = "Made by the MS team  -  ITC 2205, Fall 2026";

    private final IDataStore store;
    private final JTextField username = Theme.styleField(new JTextField());
    private final JPasswordField password = Theme.styleField(new JPasswordField());
    private final JLabel message = new JLabel(" ");

    public LoginFrame(IDataStore store) {
        super("MS Classroom - Sign in");
        this.store = store;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(AppIcon.all());
        setResizable(false);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel());
        root.add(formPanel());
        root.setPreferredSize(new Dimension(960, 580));
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    /** The blue panel with the name, the tagline and what the system offers. */
    private JPanel brandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x1B2340), getWidth(), getHeight(), Theme.ACCENT));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 18));        // soft circles for decoration
                g2.fillOval(-90, getHeight() - 220, 330, 330);
                g2.fillOval(getWidth() - 160, -110, 280, 280);
                g2.dispose();
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(56, 50, 36, 44));

        JLabel logo = new JLabel(APP_NAME, new ImageIcon(AppIcon.create(44)), JLabel.LEFT);
        logo.setIconTextGap(14);
        logo.setFont(Theme.font(32, true));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(LEFT_ALIGNMENT);

        // HTML with a width makes the long text wrap onto several lines instead of being cut
        JLabel tagline = new JLabel("<html><body style='width:330px'>" + TAGLINE + "</body></html>");
        tagline.setFont(Theme.font(15, false));
        tagline.setForeground(new Color(0xD6DCFF));
        tagline.setAlignmentX(LEFT_ALIGNMENT);

        p.add(logo);
        p.add(Box.createVerticalStrut(22));
        p.add(tagline);
        p.add(Box.createVerticalGlue());
        JLabel credit = new JLabel(CREDIT);
        credit.setFont(Theme.font(12, false));
        credit.setForeground(new Color(0xB5BEEF));
        credit.setAlignmentX(LEFT_ALIGNMENT);
        p.add(credit);
        return p;
    }

    /** The white half with the form, centred vertically. */
    private JPanel formPanel() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        JLabel title = Theme.title("Sign in");
        title.setFont(Theme.font(28, true));
        JLabel sub = Theme.muted("Use the account the administrator gave you.");
        p.add(left(title));
        p.add(Box.createVerticalStrut(6));
        p.add(left(sub));
        p.add(Box.createVerticalStrut(30));

        username.setPreferredSize(new Dimension(320, 42));
        password.setPreferredSize(new Dimension(320, 42));
        p.add(left(Theme.bold("Username")));
        p.add(Box.createVerticalStrut(6));
        p.add(left(username));
        p.add(Box.createVerticalStrut(16));
        p.add(left(Theme.bold("Password")));
        p.add(Box.createVerticalStrut(6));
        p.add(left(password));
        p.add(Box.createVerticalStrut(8));

        message.setForeground(Theme.DANGER);
        message.setFont(Theme.font(12, true));
        p.add(left(message));
        p.add(Box.createVerticalStrut(12));

        var signIn = Theme.primary("Sign in");
        signIn.setFont(Theme.font(14, true));
        signIn.setPreferredSize(new Dimension(320, 44));
        signIn.addActionListener(e -> signIn());
        p.add(left(signIn));
        getRootPane().setDefaultButton(signIn);
        p.add(Box.createVerticalStrut(14));
        p.add(left(forgotLink()));

        // GridBagLayout with no constraints keeps the form in the middle of the white half
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setBackground(Color.WHITE);
        centre.add(p);
        return centre;
    }

    /** A blue text that looks like a web link and opens the "forgot password" form. */
    private JButton forgotLink() {
        JButton link = new JButton("Forgot your password?");
        link.setFont(Theme.font(13, true));
        link.setForeground(Theme.ACCENT);
        link.setBorder(BorderFactory.createEmptyBorder());
        link.setContentAreaFilled(false);
        link.setFocusPainted(false);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addActionListener(e -> forgotPassword());
        return link;
    }

    /**
     * The user types the username and the request is stored; the administrator sees it on the dashboard and
     * in Users, and sets a new password. The message is the same whether the username exists or not, so
     * nobody can use this form to find out which usernames exist.
     */
    private void forgotPassword() {
        JTextField name = Theme.styleField(new JTextField(username.getText().trim()));
        JPanel form = new JPanel(new BorderLayout(0, 14));
        form.setOpaque(false);
        form.add(Theme.muted("<html><body style='width:300px'>Type your username. The administrator will "
                + "see your request and give you a new password.</body></html>"), BorderLayout.NORTH);
        form.add(Theme.form(new String[]{"Username"}, new JComponent[]{name}), BorderLayout.CENTER);
        boolean ok = Theme.askForm(this, "Forgot your password?", "Send request", form,
                () -> name.getText().trim().isEmpty() ? "Please type your username." : null);
        if (ok) {
            store.requestPasswordReset(name.getText().trim());
            Theme.info(this, "Your request was sent to the administrator. "
                    + "You will receive a new password from them.");
        }
    }

    private <T extends JComponent> T left(T c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        if (!(c instanceof JLabel)) {
            c.setMaximumSize(c.getPreferredSize());   // labels may grow, so a longer text is never cut
        }
        return c;
    }

    private void signIn() {
        User user = store.authenticate(username.getText(), new String(password.getPassword()));
        if (user == null) {
            message.setText("Wrong username or password.");
            password.setText("");
            return;
        }
        dispose();
        new MainFrame(store, user).setVisible(true);
    }
}
