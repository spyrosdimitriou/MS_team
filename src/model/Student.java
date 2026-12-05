package model;

import model.enums.Role;

public class Student extends User {
    private static final long serialVersionUID = 1L;

    public Student(String id, String fullName, String username, String rawPassword) {
        super(id, fullName, username, rawPassword);
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }
}
