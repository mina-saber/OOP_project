package com.pos.model;

import java.time.LocalDateTime;

/**
 * Abstract base class for all users (Admin and Cashier).
 * Contains shared fields and an abstract method for dashboard routing.
 */
public abstract class User {

    private int id;
    private String username;
    private String password;
    private String fullName;
    private String role;          // "admin" or "cashier"
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime lastLogin;
    private LocalDateTime lastActive;

    // --- Constructors ---

    public User() {}

    public User(int id, String username, String password, String fullName,
                String role, boolean isActive) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
        this.isActive = isActive;
    }

    // --- Abstract method: each user type returns its own dashboard name ---
    public abstract String getDashboard();

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }

    public LocalDateTime getLastActive() { return lastActive; }
    public void setLastActive(LocalDateTime lastActive) { this.lastActive = lastActive; }

    @Override
    public String toString() {
        return fullName + " (" + role + ")";
    }
}
