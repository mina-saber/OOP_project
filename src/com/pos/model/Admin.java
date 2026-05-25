package com.pos.model;

/**
 * Admin user - has full access to product management,
 * reports, employee management, and settings.
 */
public class Admin extends User {

    public Admin() {
        setRole("admin");
    }

    public Admin(int id, String username, String password, String fullName, boolean isActive) {
        super(id, username, password, fullName, "admin", isActive);
    }

    @Override
    public String getDashboard() {
        return "admin_dashboard";
    }
}
