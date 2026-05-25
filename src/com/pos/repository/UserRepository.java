package com.pos.repository;

import com.pos.model.Admin;
import com.pos.model.Cashier;
import com.pos.model.User;
import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository for User operations (Admin and Cashier).
 * Handles login, user CRUD, and activity tracking.
 */
public class UserRepository extends Repository<User> {

    @Override
    protected String getTableName() { return "users"; }

    @Override
    protected User mapRow(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        User user;

        // Create the correct subclass based on role
        if ("admin".equals(role)) {
            user = new Admin();
        } else {
            user = new Cashier();
        }

        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setFullName(rs.getString("full_name"));
        user.setRole(role);
        user.setActive(rs.getBoolean("is_active"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) user.setCreatedAt(createdAt.toLocalDateTime());

        Timestamp lastLogin = rs.getTimestamp("last_login");
        if (lastLogin != null) user.setLastLogin(lastLogin.toLocalDateTime());

        Timestamp lastActive = rs.getTimestamp("last_active");
        if (lastActive != null) user.setLastActive(lastActive.toLocalDateTime());

        return user;
    }

    @Override
    protected String getInsertColumns() {
        return "username, password, full_name, role, is_active";
    }

    @Override
    protected String getInsertPlaceholders() {
        return "?, ?, ?, ?, ?";
    }

    @Override
    protected void setInsertParameters(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.getUsername());
        ps.setString(2, user.getPassword());
        ps.setString(3, user.getFullName());
        ps.setString(4, user.getRole());
        ps.setBoolean(5, user.isActive());
    }

    @Override
    protected String getUpdateSetClause() {
        return "username=?, password=?, full_name=?, role=?, is_active=?";
    }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.getUsername());
        ps.setString(2, user.getPassword());
        ps.setString(3, user.getFullName());
        ps.setString(4, user.getRole());
        ps.setBoolean(5, user.isActive());
        ps.setInt(6, user.getId()); // WHERE id = ?
    }

    @Override
    protected int getEntityId(User user) { return user.getId(); }

    @Override
    protected void setGeneratedId(User user, int id) { user.setId(id); }

    // --- Custom queries ---

    /**
     * Find a user by username and password for login.
     */
    public User findByUsernameAndPassword(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            System.err.println("Login query error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Update the last_login timestamp for a user.
     */
    public void updateLastLogin(int userId) {
        String sql = "UPDATE users SET last_login = NOW(), last_active = NOW() WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error updating last login: " + e.getMessage());
        }
    }

    /**
     * Get all cashier users.
     */
    public List<User> findAllCashiers() {
        List<User> cashiers = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = 'cashier'";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                cashiers.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error finding cashiers: " + e.getMessage());
        }
        return cashiers;
    }

    /**
     * Get the total sales count for a specific cashier.
     */
    public int getSalesCountForCashier(int cashierId) {
        String sql = "SELECT COUNT(*) FROM sales WHERE cashier_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cashierId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error counting sales for cashier: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Deactivate a user account (soft delete).
     */
    public boolean deactivateUser(int userId) {
        String sql = "UPDATE users SET is_active = FALSE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deactivating user: " + e.getMessage());
            return false;
        }
    }

    /**
     * Activate a user account.
     */
    public boolean activateUser(int userId) {
        String sql = "UPDATE users SET is_active = TRUE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error activating user: " + e.getMessage());
            return false;
        }
    }
}
