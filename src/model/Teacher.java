package model;

import model.enums.Role;

public class Teacher extends User {
    private static final long serialVersionUID = 1L;

    public Teacher(String id, String fullName, String username, String rawPassword) {
        super(id, fullName, username, rawPassword);
    }

    @Override
    public Role getRole() {
        return Role.TEACHER;
    }
}
