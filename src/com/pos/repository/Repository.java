package com.pos.repository;

import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic Repository base class.
 * Provides common CRUD pattern for all entity types.
 * Subclasses must implement the abstract methods for their specific entity.
 */
public abstract class Repository<T> {

    // --- Abstract methods that subclasses must implement ---

    /** SQL table name for this entity */
    protected abstract String getTableName();

    /** Map a ResultSet row to an entity object */
    protected abstract T mapRow(ResultSet rs) throws SQLException;

    /** Get all column values for INSERT (excluding id) */
    protected abstract String getInsertColumns();

    /** Get the ? placeholders matching insert columns */
    protected abstract String getInsertPlaceholders();

    /** Set PreparedStatement parameters for INSERT */
    protected abstract void setInsertParameters(PreparedStatement ps, T entity) throws SQLException;

    /** Set PreparedStatement parameters for UPDATE */
    protected abstract void setUpdateParameters(PreparedStatement ps, T entity) throws SQLException;

    /** Get the UPDATE SET clause (e.g., "name=?, price=?") */
    protected abstract String getUpdateSetClause();

    /** Get the ID of an entity */
    protected abstract int getEntityId(T entity);

    // --- Common CRUD operations ---

    /**
     * Find all records in the table.
     */
    public List<T> findAll() {
        List<T> results = new ArrayList<>();
        String sql = "SELECT * FROM " + getTableName();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error finding all " + getTableName() + ": " + e.getMessage());
        }
        return results;
    }

    /**
     * Find a single record by ID.
     */
    public T findById(int id) {
        String sql = "SELECT * FROM " + getTableName() + " WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error finding " + getTableName() + " by id: " + e.getMessage());
        }
        return null;
    }

    /**
     * Insert a new record. Returns true if successful.
     */
    public boolean save(T entity) {
        String sql = "INSERT INTO " + getTableName() + " (" + getInsertColumns() + ") VALUES (" + getInsertPlaceholders() + ")";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setInsertParameters(ps, entity);
            int rows = ps.executeUpdate();
            // Set the generated ID back on the entity
            if (rows > 0) {
                ResultSet keys = ps.getGeneratedKeys();
                if (keys.next()) {
                    setGeneratedId(entity, keys.getInt(1));
                }
            }
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("Error saving to " + getTableName() + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Update an existing record. Returns true if successful.
     */
    public boolean update(T entity) {
        String sql = "UPDATE " + getTableName() + " SET " + getUpdateSetClause() + " WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            setUpdateParameters(ps, entity);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("Error updating " + getTableName() + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete a record by ID. Returns true if successful.
     */
    public boolean delete(int id) {
        String sql = "DELETE FROM " + getTableName() + " WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            System.err.println("Error deleting from " + getTableName() + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Count all records in the table.
     */
    public int count() {
        String sql = "SELECT COUNT(*) FROM " + getTableName();
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("Error counting " + getTableName() + ": " + e.getMessage());
        }
        return 0;
    }

    /** Override this to set the auto-generated ID on the entity after INSERT */
    protected void setGeneratedId(T entity, int id) {
        // Default: do nothing. Subclasses should override.
    }
}
