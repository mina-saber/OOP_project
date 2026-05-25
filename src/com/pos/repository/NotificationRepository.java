package com.pos.repository;

import com.pos.model.Notification;
import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository for Notification and ActivityLog operations.
 */
public class NotificationRepository extends Repository<Notification> {

    @Override
    protected String getTableName() { return "notifications"; }

    @Override
    protected Notification mapRow(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getInt("id"));
        n.setUserId(rs.getInt("user_id"));
        n.setMessage(rs.getString("message"));
        n.setType(rs.getString("type"));
        n.setRead(rs.getBoolean("is_read"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) n.setCreatedAt(createdAt.toLocalDateTime());
        return n;
    }

    @Override
    protected String getInsertColumns() { return "user_id, message, type, is_read"; }

    @Override
    protected String getInsertPlaceholders() { return "?, ?, ?, ?"; }

    @Override
    protected void setInsertParameters(PreparedStatement ps, Notification n) throws SQLException {
        ps.setInt(1, n.getUserId());
        ps.setString(2, n.getMessage());
        ps.setString(3, n.getType());
        ps.setBoolean(4, n.isRead());
    }

    @Override
    protected String getUpdateSetClause() { return "is_read=?"; }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, Notification n) throws SQLException {
        ps.setBoolean(1, n.isRead());
        ps.setInt(2, n.getId());
    }

    @Override
    protected int getEntityId(Notification n) { return n.getId(); }

    @Override
    protected void setGeneratedId(Notification n, int id) { n.setId(id); }

    // --- Get unread notifications for a user ---
    public List<Notification> findUnreadByUserId(int userId) {
        List<Notification> results = new ArrayList<>();
        String sql = "SELECT * FROM notifications WHERE user_id = ? AND is_read = FALSE ORDER BY created_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) { results.add(mapRow(rs)); }
        } catch (SQLException e) {
            System.err.println("Error finding unread notifications: " + e.getMessage());
        }
        return results;
    }

    // --- Mark notification as read ---
    public boolean markAsRead(int notificationId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error marking notification as read: " + e.getMessage());
            return false;
        }
    }

    // --- Mark all notifications as read for a user ---
    public boolean markAllAsRead(int userId) {
        String sql = "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error marking all as read: " + e.getMessage());
            return false;
        }
    }

    // --- Log an activity to the activity_log table ---
    public boolean logActivity(int userId, String action, String description,
                               String entityType, int entityId) {
        String sql = "INSERT INTO activity_log (user_id, action, description, entity_type, entity_id) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, action);
            ps.setString(3, description);
            ps.setString(4, entityType);
            ps.setInt(5, entityId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error logging activity: " + e.getMessage());
            return false;
        }
    }
}
