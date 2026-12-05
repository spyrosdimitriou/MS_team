package model;

import model.enums.Role;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Base class of everybody who can log in. Admin, Teacher and Student inherit from it
 * (this is the inheritance part of the design).
 */
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String fullName;
    private String username;
    private String passwordHash;
    private boolean passwordResetRequested;      // true = asked for a new password from the login window

    protected User(String id, String fullName, String username, String rawPassword) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = hash(rawPassword);
    }

    /** Every subclass says which role it represents. */
    public abstract Role getRole();

    public String getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    /** Sets a new password. This also answers an open "forgot password" request. */
    public void setPassword(String rawPassword) {
        this.passwordHash = hash(rawPassword);
        this.passwordResetRequested = false;
    }

    /** True when the user asked the administrator for a new password and has not received one yet. */
    public boolean isPasswordResetRequested() {
        return passwordResetRequested;
    }

    public void requestPasswordReset() {
        this.passwordResetRequested = true;
    }

    public boolean checkPassword(String rawPassword) {
        return passwordHash.equals(hash(rawPassword));
    }

    /**
     * A copy of the user with another role (Admin, Teacher or Student are different classes, so changing the
     * role means a new object). Id, name, username, password and an open password request stay the same.
     */
    public static User copyWithRole(User u, Role role) {
        User copy;
        switch (role) {
            case ADMIN:
                copy = new Admin(u.id, u.fullName, u.username, "");
                break;
            case TEACHER:
                copy = new Teacher(u.id, u.fullName, u.username, "");
                break;
            default:
                copy = new Student(u.id, u.fullName, u.username, "");
        }
        copy.passwordHash = u.passwordHash;          // keep the old password (only its hash is stored)
        copy.passwordResetRequested = u.passwordResetRequested;
        return copy;
    }

    /** Passwords are never stored in plain text, only their SHA-256 hash. */
    private static String hash(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public String toString() {
        return fullName;
    }
}
