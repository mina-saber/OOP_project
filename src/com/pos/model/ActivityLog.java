package com.pos.model;

import java.time.LocalDateTime;

/**
 * ActivityLog model - tracks all actions performed in the system.
 * Every significant action (login, sale, product change, etc.) is logged.
 */
public class ActivityLog {

    private int id;
    private int userId;
    private String userName;     // For display purposes
    private String action;
    private String description;
    private String entityType;   // "product", "sale", "user", etc.
    private int entityId;
    private LocalDateTime loggedAt;

    // --- Constructors ---

    public ActivityLog() {}

    public ActivityLog(int userId, String action, String description,
                       String entityType, int entityId) {
        this.userId = userId;
        this.action = action;
        this.description = description;
        this.entityType = entityType;
        this.entityId = entityId;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public int getEntityId() { return entityId; }
    public void setEntityId(int entityId) { this.entityId = entityId; }

    public LocalDateTime getLoggedAt() { return loggedAt; }
    public void setLoggedAt(LocalDateTime loggedAt) { this.loggedAt = loggedAt; }
}
