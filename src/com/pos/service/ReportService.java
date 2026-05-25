package com.pos.service;

import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Service for generating reports - daily/monthly sales,
 * top products, per-cashier performance.
 */
public class ReportService {

    /**
     * Get daily sales data for the given date range (for bar chart).
     * Returns a map of date -> total revenue.
     */
    public Map<String, Double> getDailySales(LocalDate from, LocalDate to) {
        Map<String, Double> data = new LinkedHashMap<>();
        
        String sql = "SELECT DATE(sale_date) AS day, SUM(final_amount) AS revenue " +
                     "FROM sales WHERE status = 'completed' " +
                     "AND DATE(sale_date) >= ? AND DATE(sale_date) <= ? " +
                     "GROUP BY DATE(sale_date) ORDER BY day";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                data.put(rs.getString("day"), rs.getDouble("revenue"));
            }
        } catch (SQLException e) {
            System.err.println("Error getting daily sales: " + e.getMessage());
        }
        return data;
    }

    /**
     * Get top selling products (by quantity sold) in a given date range.
     * Returns list of maps with product info.
     */
    public List<Map<String, Object>> getTopProducts(LocalDate from, LocalDate to, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();
        String sql = "SELECT p.name, p.barcode, SUM(si.quantity) AS total_sold, " +
                     "SUM(si.subtotal) AS total_revenue " +
                     "FROM sale_items si JOIN products p ON si.product_id = p.id " +
                     "JOIN sales s ON si.sale_id = s.id WHERE s.status = 'completed' " +
                     "AND DATE(s.sale_date) >= ? AND DATE(s.sale_date) <= ? " +
                     "GROUP BY p.id ORDER BY total_sold DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ps.setInt(3, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("name", rs.getString("name"));
                row.put("barcode", rs.getString("barcode"));
                row.put("totalSold", rs.getInt("total_sold"));
                row.put("totalRevenue", rs.getDouble("total_revenue"));
                results.add(row);
            }
        } catch (SQLException e) {
            System.err.println("Error getting top products: " + e.getMessage());
        }
        return results;
    }

    /**
     * Get per-cashier performance data.
     */
    public List<Map<String, Object>> getCashierPerformance() {
        List<Map<String, Object>> results = new ArrayList<>();
        String sql = "SELECT u.full_name, COUNT(s.id) AS total_sales, " +
                     "SUM(s.final_amount) AS total_revenue " +
                     "FROM sales s JOIN users u ON s.cashier_id = u.id " +
                     "WHERE s.status = 'completed' " +
                     "GROUP BY u.id ORDER BY total_revenue DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("cashierName", rs.getString("full_name"));
                row.put("totalSales", rs.getInt("total_sales"));
                row.put("totalRevenue", rs.getDouble("total_revenue"));
                results.add(row);
            }
        } catch (SQLException e) {
            System.err.println("Error getting cashier performance: " + e.getMessage());
        }
        return results;
    }

    /**
     * Get total revenue for a date range.
     */
    public double getRevenueForRange(LocalDate from, LocalDate to) {
        String sql = "SELECT COALESCE(SUM(final_amount), 0) FROM sales " +
                     "WHERE DATE(sale_date) BETWEEN ? AND ? AND status = 'completed'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("Error getting revenue for range: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Get total expenses for a date range.
     */
    public double getExpensesForRange(LocalDate from, LocalDate to) {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM expenses " +
                     "WHERE DATE(expense_date) BETWEEN ? AND ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            System.err.println("Error getting expenses for range: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Get total sale count for a date range.
     */
    public int getSalesCountForRange(LocalDate from, LocalDate to) {
        String sql = "SELECT COUNT(*) FROM sales WHERE DATE(sale_date) BETWEEN ? AND ? AND status = 'completed'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, java.sql.Date.valueOf(from));
            ps.setDate(2, java.sql.Date.valueOf(to));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("Error getting sales count: " + e.getMessage());
        }
        return 0;
    }
}
