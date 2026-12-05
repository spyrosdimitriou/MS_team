package model.enums;

/** The three kinds of users of the system. */
public enum Role {
    ADMIN("Administrator"),
    TEACHER("Teacher"),
    STUDENT("Student");

    private final String display;

    Role(String display) {
        this.display = display;
    }

    @Override
    public String toString() {
        return display;
    }
}
