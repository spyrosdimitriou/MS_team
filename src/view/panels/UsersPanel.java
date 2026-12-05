package view.panels;

import mockdb.IDataStore;
import model.Admin;
import model.Student;
import model.Teacher;
import model.User;
import model.enums.Role;
import view.Theme;
import view.components.DataTable;
import view.components.HintField;
import view.components.ObjectTableModel;

import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.util.List;
import java.util.stream.Collectors;

/** Admin screen: create and delete users, reset passwords. */
public class UsersPanel extends BasePanel {
    private final IDataStore store;
    private final User currentUser;
    private final ObjectTableModel<User> model = new ObjectTableModel<User>()
            .column("Name", User::getFullName)
            .column("Username", User::getUsername)
            .column("Role", u -> u.getRole().toString())
            .column("Courses", this::courseInfo)
            .column("Password", u -> u.isPasswordResetRequested() ? "Reset requested" : "");
    private final DataTable table = new DataTable(model);
    private final JComboBox<Object> filter = new JComboBox<>(new Object[]{"All roles", Role.TEACHER, Role.STUDENT, Role.ADMIN});
    private final HintField search = new HintField("Search by name or username");

    public UsersPanel(IDataStore store, User currentUser) {
        super("Users", "");
        this.store = store;
        this.currentUser = currentUser;

        Theme.styleCombo(filter);
        filter.setPreferredSize(new java.awt.Dimension(150, 36));
        filter.addActionListener(e -> refresh());
        Theme.styleField(search);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { refresh(); }
        });
        belowTitle.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 0, 0, 0));
        belowTitle.add(search);
        belowTitle.add(filter);
        var add = Theme.primary("Add user");
        add.addActionListener(e -> addUser());
        var edit = Theme.secondary("Edit");
        edit.addActionListener(e -> editUser());
        var reset = Theme.secondary("Reset password");
        reset.addActionListener(e -> resetPassword());
        var delete = Theme.danger("Delete");
        delete.addActionListener(e -> deleteUser());
        toolbar.add(add);
        toolbar.add(edit);
        toolbar.add(reset);
        toolbar.add(delete);
        Theme.enableOnSelection(table, edit, reset, delete);
        table.setEmptyText("No users match.\nChange the search or the role filter.");

        setContent(Theme.styleTable(table));
    }

    /** Sets the role filter (null = all roles); used when the admin clicks Teachers or Students on the dashboard. */
    public void showRole(Role role) {
        search.setText("");
        filter.setSelectedItem(role == null ? "All roles" : role);    // the filter's listener refreshes the table
    }

    private String courseInfo(User u) {
        if (u instanceof Teacher) {
            return store.getCoursesByTeacher(u.getId()).size() + " teaching";
        }
        if (u instanceof Student) {
            return store.getCoursesByStudent(u.getId()).size() + " enrolled";
        }
        return "-";
    }

    @Override
    public void refresh() {
        List<User> users = store.getAllUsers();
        Object f = filter.getSelectedItem();
        if (f instanceof Role) {
            users = users.stream().filter(u -> u.getRole() == f).collect(Collectors.toList());
        }
        String q = search.getText().trim().toLowerCase();
        if (!q.isEmpty()) {
            users = users.stream().filter(u -> u.getFullName().toLowerCase().contains(q)
                    || u.getUsername().toLowerCase().contains(q)).collect(Collectors.toList());
        }
        model.setItems(users);
    }

    private void addUser() {
        JComboBox<Role> role = new JComboBox<>(new Role[]{Role.STUDENT, Role.TEACHER, Role.ADMIN});
        JTextField name = Theme.styleField(new JTextField());
        JTextField username = Theme.styleField(new JTextField());
        JPasswordField password = Theme.styleField(new JPasswordField());
        var form = Theme.form(new String[]{"Role", "Full name", "Username", "Password"},
                new javax.swing.JComponent[]{role, name, username, password});

        boolean ok = Theme.askForm(this, "Add user", form, () -> {
            if (name.getText().trim().isEmpty() || username.getText().trim().isEmpty()) {
                return "Name and username are required.";
            }
            if (password.getPassword().length < 4) {
                return "The password needs at least 4 characters.";
            }
            if (store.findUserByUsername(username.getText().trim()) != null) {
                return "This username is already taken.";
            }
            return null;
        });
        if (!ok) {
            return;
        }
        String id = store.nextId("u");
        String n = name.getText().trim();
        String u = username.getText().trim();
        String p = new String(password.getPassword());
        User created;
        switch ((Role) role.getSelectedItem()) {
            case ADMIN:
                created = new Admin(id, n, u, p);
                break;
            case TEACHER:
                created = new Teacher(id, n, u, p);
                break;
            default:
                created = new Student(id, n, u, p);
        }
        store.addUser(created);
        refresh();
    }

    /**
     * Corrects the full name, the username or the role of the selected user. A new role is confirmed first,
     * because the user then loses what belonged to the old role (a teacher's courses, a student's work).
     * The administrator cannot change their own role, so there is always an administrator.
     */
    private void editUser() {
        User u = model.getSelected(table);
        if (u == null) {
            Theme.error(this, "Select a user first.");
            return;
        }
        JTextField name = Theme.styleField(new JTextField(u.getFullName()));
        JTextField username = Theme.styleField(new JTextField(u.getUsername()));
        JComboBox<Role> role = new JComboBox<>(new Role[]{Role.STUDENT, Role.TEACHER, Role.ADMIN});
        Theme.styleCombo(role);
        role.setSelectedItem(u.getRole());
        boolean self = u.getId().equals(currentUser.getId());
        role.setEnabled(!self);
        if (self) {
            role.setToolTipText("You cannot change the role of the account you are logged in with.");
        }
        var form = Theme.form(new String[]{"Full name", "Username", "Role"},
                new javax.swing.JComponent[]{name, username, role});
        boolean ok = Theme.askForm(this, "Edit " + u.getFullName(), form, () -> {
            if (name.getText().trim().isEmpty() || username.getText().trim().isEmpty()) {
                return "Name and username are required.";
            }
            User other = store.findUserByUsername(username.getText().trim());
            if (other != null && other != u) {
                return "This username is already taken.";
            }
            return null;
        });
        if (!ok) {
            return;
        }
        Role newRole = (Role) role.getSelectedItem();
        if (newRole != u.getRole() && !Theme.confirm(this, "Change " + u.getFullName() + " from "
                + u.getRole() + " to " + newRole + "?\n" + roleChangeEffect(u.getRole()))) {
            return;                                  // nothing is saved when the role change is cancelled
        }
        store.updateUser(u.getId(), name.getText().trim(), username.getText().trim());
        store.changeRole(u.getId(), newRole);
        refresh();
    }

    /** What the user loses with the old role, shown before the role is changed. */
    private static String roleChangeEffect(Role oldRole) {
        switch (oldRole) {
            case TEACHER:
                return "Their courses will have no teacher until you assign a new one.";
            case STUDENT:
                return "They will leave all their courses and the work they handed in will be deleted.";
            default:
                return "They will no longer be able to manage users and courses.";
        }
    }

    private void resetPassword() {
        User u = model.getSelected(table);
        if (u == null) {
            Theme.error(this, "Select a user first.");
            return;
        }
        JPasswordField password = Theme.styleField(new JPasswordField());
        var form = Theme.form(new String[]{"New password for " + u.getFullName()}, new javax.swing.JComponent[]{password});
        if (Theme.askForm(this, "Reset password", form,
                () -> password.getPassword().length < 4 ? "The password needs at least 4 characters." : null)) {
            store.changePassword(u.getId(), new String(password.getPassword()));
            Theme.info(this, "Password changed for " + u.getFullName() + ".");
        }
    }

    private void deleteUser() {
        User u = model.getSelected(table);
        if (u == null) {
            Theme.error(this, "Select a user first.");
            return;
        }
        if (u.getId().equals(currentUser.getId())) {
            Theme.error(this, "You cannot delete the account you are logged in with.");
            return;
        }
        if (Theme.confirmDelete(this, "Delete " + u.getFullName() + "?",
                "Their enrollments and submissions are removed too. This cannot be undone.")) {
            store.removeUser(u.getId());
            refresh();
        }
    }
}