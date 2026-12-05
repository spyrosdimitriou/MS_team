package model;

import model.enums.Role;

public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin(String id, String fullName, String username, String rawPassword) {
        super(id, fullName, username, rawPassword);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }
}
