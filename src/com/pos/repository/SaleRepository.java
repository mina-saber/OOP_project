package com.pos.repository;

import com.pos.model.Sale;
import com.pos.model.SaleItem;
import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Repository for Sale and SaleItem operations.
 */
public class SaleRepository extends Repository<Sale> {

    @Override
    protected String getTableName() { return "sales"; }

    @Override
    protected Sale mapRow(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setId(rs.getInt("id"));
        s.setCashierId(rs.getInt("cashier_id"));
        s.setTotalAmount(rs.getDouble("total_amount"));
        s.setDiscountAmount(rs.getDouble("discount_amount"));
        s.setFinalAmount(rs.getDouble("final_amount"));
        s.setPaymentMethod(rs.getString("payment_method"));
        s.setStatus(rs.getString("status"));
        Timestamp saleDate = rs.getTimestamp("sale_date");
        if (saleDate != null) s.setSaleDate(saleDate.toLocalDateTime());
        return s;
    }

    @Override
    protected String getInsertColumns() {
        return "cashier_id, total_amount, discount_amount, final_amount, payment_method, status";
    }

    @Override
    protected String getInsertPlaceholders() { return "?, ?, ?, ?, ?, ?"; }

    @Override
    protected void setInsertParameters(PreparedStatement ps, Sale s) throws SQLException {
        ps.setInt(1, s.getCashierId());
        ps.setDouble(2, s.getTotalAmount());
        ps.setDouble(3, s.getDiscountAmount());
        ps.setDouble(4, s.getFinalAmount());
        ps.setString(5, s.getPaymentMethod());
        ps.setString(6, s.getStatus());
    }

    @Override
    protected String getUpdateSetClause() {
        return "total_amount=?, discount_amount=?, final_amount=?, payment_method=?, status=?";
    }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, Sale s) throws SQLException {
        ps.setDouble(1, s.getTotalAmount());
        ps.setDouble(2, s.getDiscountAmount());
        ps.setDouble(3, s.getFinalAmount());
        ps.setString(4, s.getPaymentMethod());
        ps.setString(5, s.getStatus());
        ps.setInt(6, s.getId());
    }

    @Override
    protected int getEntityId(Sale s) { return s.getId(); }

    @Override
    protected void setGeneratedId(Sale s, int id) { s.setId(id); }

    // --- Save a complete sale with its items ---
    public boolean saveSaleWithItems(Sale sale) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Insert sale
                String saleSql = "INSERT INTO sales (cashier_id, total_amount, discount_amount, final_amount, payment_method, status) VALUES (?, ?, ?, ?, ?, ?)";
                PreparedStatement salePs = conn.prepareStatement(saleSql, Statement.RETURN_GENERATED_KEYS);
                salePs.setInt(1, sale.getCashierId());
                salePs.setDouble(2, sale.getTotalAmount());
                salePs.setDouble(3, sale.getDiscountAmount());
                salePs.setDouble(4, sale.getFinalAmount());
                salePs.setString(5, sale.getPaymentMethod());
                salePs.setString(6, sale.getStatus());
                salePs.executeUpdate();

                ResultSet keys = salePs.getGeneratedKeys();
                if (keys.next()) {
                    sale.setId(keys.getInt(1));
                }

                // Insert sale items
                String itemSql = "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, subtotal) VALUES (?, ?, ?, ?, ?)";
                PreparedStatement itemPs = conn.prepareStatement(itemSql);
                for (SaleItem item : sale.getItems()) {
                    item.setSaleId(sale.getId());
                    itemPs.setInt(1, sale.getId());
                    itemPs.setInt(2, item.getProductId());
                    itemPs.setInt(3, item.getQuantity());
                    itemPs.setDouble(4, item.getUnitPrice());
                    itemPs.setDouble(5, item.getSubtotal());
                    itemPs.addBatch();
                }
                itemPs.executeBatch();

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("Error saving sale: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.err.println("Connection error: " + e.getMessage());
            return false;
        }
    }

    // --- Get sale items for a sale ---
    public List<SaleItem> getSaleItems(int saleId) {
        List<SaleItem> items = new ArrayList<>();
        String sql = "SELECT si.*, p.name AS product_name FROM sale_items si " +
                     "JOIN products p ON si.product_id = p.id WHERE si.sale_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                SaleItem item = new SaleItem();
                item.setId(rs.getInt("id"));
                item.setSaleId(rs.getInt("sale_id"));
                item.setProductId(rs.getInt("product_id"));
                item.setProductName(rs.getString("product_name"));
                item.setQuantity(rs.getInt("quantity"));
                item.setUnitPrice(rs.getDouble("unit_price"));
                item.setSubtotal(rs.getDouble("subtotal"));
                items.add(item);
            }
        } catch (SQLException e) {
            System.err.println("Error getting sale items: " + e.getMessage());
        }
        return items;
    }

    // --- Get sales for a specific cashier ---
    public List<Sale> findByCashierId(int cashierId) {
        List<Sale> results = new ArrayList<>();
        String sql = "SELECT * FROM sales WHERE cashier_id = ? ORDER BY sale_date DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cashierId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) { results.add(mapRow(rs)); }
        } catch (SQLException e) {
            System.err.println("Error finding sales by cashier: " + e.getMessage());
        }
        return results;
    }

    // --- Get sales by date range ---
    public List<Sale> findByDateRange(LocalDate from, LocalDate to) {
        List<Sale> results = new ArrayList<>();
        String sql = "SELECT s.*, u.full_name AS cashier_name FROM sales s " +
                     "JOIN users u ON s.cashier_id = u.id " +
                     "WHERE DATE(s.sale_date) BETWEEN ? AND ? ORDER BY s.sale_date DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Sale s = mapRow(rs);
                s.setCashierName(rs.getString("cashier_name"));
                results.add(s);
            }
        } catch (SQLException e) {
            System.err.println("Error finding sales by date: " + e.getMessage());
        }
        return results;
    }

    // --- Get today's total revenue ---
    public double getTodayRevenue() {
        String sql = "SELECT COALESCE(SUM(final_amount), 0) FROM sales WHERE DATE(sale_date) = CURDATE() AND status = 'completed'";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("Error getting today revenue: " + e.getMessage());
        }
        return 0;
    }

    // --- Get today's sale count ---
    public int getTodaySalesCount() {
        String sql = "SELECT COUNT(*) FROM sales WHERE DATE(sale_date) = CURDATE() AND status = 'completed'";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("Error getting today sales count: " + e.getMessage());
        }
        return 0;
    }

    // --- Update sale status (for refunds) ---
    public boolean updateStatus(int saleId, String status) {
        String sql = "UPDATE sales SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, saleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating sale status: " + e.getMessage());
            return false;
        }
    }

    // --- Update Sale Item for Partial Return ---
    public boolean updateSaleItemQuantity(int saleItemId, int newQty, double newSubtotal) {
        String sql = "UPDATE sale_items SET quantity = ?, subtotal = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newQty);
            ps.setDouble(2, newSubtotal);
            ps.setInt(3, saleItemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating sale item quantity: " + e.getMessage());
            return false;
        }
    }

    // --- Deduct amount from Sale ---
    public boolean deductSaleAmount(int saleId, double amountToDeduct) {
        String sql = "UPDATE sales SET total_amount = total_amount - ?, final_amount = final_amount - ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, amountToDeduct);
            ps.setDouble(2, amountToDeduct);
            ps.setInt(3, saleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error deducting sale amount: " + e.getMessage());
            return false;
        }
    }
}
