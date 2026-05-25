package com.pos.repository;

import com.pos.model.Product;
import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository for Product CRUD and search operations.
 * NOTE: No image_path handling anywhere.
 */
public class ProductRepository extends Repository<Product> {

    @Override
    protected String getTableName() { return "products"; }

    @Override
    protected Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setCategoryId(rs.getInt("category_id"));
        p.setBrandId(rs.getInt("brand_id"));
        p.setColor(rs.getString("color"));
        p.setSize(rs.getString("size"));
        p.setPrice(rs.getDouble("price"));
        p.setQuantity(rs.getInt("quantity"));
        p.setMinQuantity(rs.getInt("min_quantity"));
        p.setBarcode(rs.getString("barcode"));
        p.setActive(rs.getBoolean("is_active"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) p.setCreatedAt(createdAt.toLocalDateTime());

        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) p.setUpdatedAt(updatedAt.toLocalDateTime());

        return p;
    }

    @Override
    protected String getInsertColumns() {
        return "name, category_id, brand_id, color, size, price, quantity, min_quantity, barcode, is_active";
    }

    @Override
    protected String getInsertPlaceholders() {
        return "?, ?, ?, ?, ?, ?, ?, ?, ?, ?";
    }

    @Override
    protected void setInsertParameters(PreparedStatement ps, Product p) throws SQLException {
        ps.setString(1, p.getName());
        ps.setInt(2, p.getCategoryId());
        ps.setInt(3, p.getBrandId());
        ps.setString(4, p.getColor());
        ps.setString(5, p.getSize());
        ps.setDouble(6, p.getPrice());
        ps.setInt(7, p.getQuantity());
        ps.setInt(8, p.getMinQuantity());
        ps.setString(9, p.getBarcode());
        ps.setBoolean(10, p.isActive());
    }

    @Override
    protected String getUpdateSetClause() {
        return "name=?, category_id=?, brand_id=?, color=?, size=?, price=?, quantity=?, min_quantity=?, barcode=?, is_active=?";
    }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, Product p) throws SQLException {
        ps.setString(1, p.getName());
        ps.setInt(2, p.getCategoryId());
        ps.setInt(3, p.getBrandId());
        ps.setString(4, p.getColor());
        ps.setString(5, p.getSize());
        ps.setDouble(6, p.getPrice());
        ps.setInt(7, p.getQuantity());
        ps.setInt(8, p.getMinQuantity());
        ps.setString(9, p.getBarcode());
        ps.setBoolean(10, p.isActive());
        ps.setInt(11, p.getId()); // WHERE id = ?
    }

    @Override
    protected int getEntityId(Product p) { return p.getId(); }

    @Override
    protected void setGeneratedId(Product p, int id) { p.setId(id); }

    // --- Custom queries ---

    /**
     * Search products by name or barcode.
     */
    public List<Product> searchByNameOrBarcode(String keyword) {
        List<Product> results = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE (name LIKE ? OR barcode LIKE ?) AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            String pattern = "%" + keyword + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error searching products: " + e.getMessage());
        }
        return results;
    }

    /**
     * Find a product by its barcode.
     */
    public Product findByBarcode(String barcode) {
        String sql = "SELECT * FROM products WHERE barcode = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barcode);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            System.err.println("Error finding product by barcode: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get all products with low stock (quantity <= min_quantity).
     */
    public List<Product> findLowStock() {
        List<Product> results = new ArrayList<>();
        String sql = "SELECT * FROM products WHERE quantity <= min_quantity AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Error finding low stock: " + e.getMessage());
        }
        return results;
    }

    /**
     * Update product stock quantity.
     */
    public boolean updateStock(int productId, int newQuantity) {
        String sql = "UPDATE products SET quantity = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newQuantity);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating stock: " + e.getMessage());
            return false;
        }
    }

    /**
     * Reduce stock after a sale.
     */
    public boolean reduceStock(int productId, int quantitySold) {
        String sql = "UPDATE products SET quantity = quantity - ? WHERE id = ? AND quantity >= ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantitySold);
            ps.setInt(2, productId);
            ps.setInt(3, quantitySold);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error reducing stock: " + e.getMessage());
            return false;
        }
    }

    /**
     * Increase stock (for restocking or refunds).
     */
    public boolean increaseStock(int productId, int quantityAdded) {
        String sql = "UPDATE products SET quantity = quantity + ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantityAdded);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error increasing stock: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get all active products with category and brand names joined.
     */
    public List<Product> findAllWithDetails() {
        List<Product> results = new ArrayList<>();
        String sql = "SELECT p.*, c.name AS category_name, b.name AS brand_name " +
                     "FROM products p " +
                     "LEFT JOIN categories c ON p.category_id = c.id " +
                     "LEFT JOIN brands b ON p.brand_id = b.id " +
                     "WHERE p.is_active = TRUE " +
                     "ORDER BY p.name";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Product p = mapRow(rs);
                p.setCategoryName(rs.getString("category_name"));
                p.setBrandName(rs.getString("brand_name"));
                results.add(p);
            }
        } catch (SQLException e) {
            System.err.println("Error finding products with details: " + e.getMessage());
        }
        return results;
    }

    /**
     * Get the next barcode number (PRD-XXXXXX format).
     */
    public String generateNextBarcode() {
        String sql = "SELECT barcode FROM products ORDER BY id DESC LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                String lastBarcode = rs.getString("barcode");
                String numPart = lastBarcode.replace("PRD-", "");
                int nextNum = Integer.parseInt(numPart) + 1;
                return String.format("PRD-%06d", nextNum);
            }
        } catch (SQLException | NumberFormatException e) {
            System.err.println("Error generating barcode: " + e.getMessage());
        }
        return "PRD-000001";
    }
}
