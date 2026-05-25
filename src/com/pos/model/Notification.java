package com.pos.model;

import java.time.LocalDateTime;

/**
 * Notification model - system messages sent to users.
 * Types: low_stock, sale, refund, system
 */
public class Notification {

    private int id;
    private int userId;
    private String message;
    private String type;       // "low_stock", "sale", "refund", "system"
    private boolean isRead;
    private LocalDateTime createdAt;

    // --- Constructors ---

    public Notification() {}

    public Notification(int userId, String message, String type) {
        this.userId = userId;
        this.message = message;
        this.type = type;
        this.isRead = false;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
