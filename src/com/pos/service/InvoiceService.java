package com.pos.service;

import com.pos.model.Invoice;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import com.pos.repository.NotificationRepository;
import com.pos.repository.SaleRepository;
import com.pos.util.DatabaseConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for invoice creation, retrieval, and management.
 */
public class InvoiceService {

    private final SaleRepository saleRepo = new SaleRepository();
    private final NotificationRepository notifRepo = new NotificationRepository();

    /**
     * Create an invoice for a completed sale.
     * Auto-generates a unique invoice number.
     */
    public Invoice createInvoice(int saleId) {
        String invoiceNumber = generateInvoiceNumber();

        String sql = "INSERT INTO invoices (sale_id, invoice_number) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, saleId);
            ps.setString(2, invoiceNumber);
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                Invoice inv = new Invoice();
                inv.setId(keys.getInt(1));
                inv.setSaleId(saleId);
                inv.setInvoiceNumber(invoiceNumber);
                return inv;
            }
        } catch (SQLException e) {
            System.err.println("Error creating invoice: " + e.getMessage());
        }
        return null;
    }

    /**
     * Generate a unique invoice number: INV-YYYYMMDD-XXXX
     */
    private String generateInvoiceNumber() {
        String datePart = java.time.LocalDate.now().toString().replace("-", "");
        String sql = "SELECT COUNT(*) FROM invoices WHERE DATE(created_at) = CURDATE()";
        int todayCount = 0;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) todayCount = rs.getInt(1);
        } catch (SQLException e) {
            System.err.println("Error generating invoice number: " + e.getMessage());
        }
        return String.format("INV-%s-%04d", datePart, todayCount + 1);
    }

    /**
     * Find an invoice by its invoice number.
     */
    public Invoice findByInvoiceNumber(String invoiceNumber) {
        String sql = "SELECT i.*, s.final_amount, s.payment_method, u.full_name AS cashier_name " +
                     "FROM invoices i JOIN sales s ON i.sale_id = s.id " +
                     "JOIN users u ON s.cashier_id = u.id WHERE i.invoice_number = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, invoiceNumber);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Invoice inv = new Invoice();
                inv.setId(rs.getInt("id"));
                inv.setSaleId(rs.getInt("sale_id"));
                inv.setInvoiceNumber(rs.getString("invoice_number"));
                inv.setPdfPath(rs.getString("pdf_path"));
                inv.setTotalAmount(rs.getDouble("final_amount"));
                inv.setCashierName(rs.getString("cashier_name"));
                inv.setPaymentMethod(rs.getString("payment_method"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) inv.setCreatedAt(ts.toLocalDateTime());
                return inv;
            }
        } catch (SQLException e) {
            System.err.println("Error finding invoice: " + e.getMessage());
        }
        return null;
    }

    /**
     * Find an invoice by its sale ID.
     */
    public Invoice findBySaleId(int saleId) {
        String sql = "SELECT i.*, s.final_amount, s.payment_method, u.full_name AS cashier_name " +
                     "FROM invoices i JOIN sales s ON i.sale_id = s.id " +
                     "JOIN users u ON s.cashier_id = u.id WHERE i.sale_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Invoice inv = new Invoice();
                inv.setId(rs.getInt("id"));
                inv.setSaleId(rs.getInt("sale_id"));
                inv.setInvoiceNumber(rs.getString("invoice_number"));
                inv.setPdfPath(rs.getString("pdf_path"));
                inv.setTotalAmount(rs.getDouble("final_amount"));
                inv.setCashierName(rs.getString("cashier_name"));
                inv.setPaymentMethod(rs.getString("payment_method"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) inv.setCreatedAt(ts.toLocalDateTime());
                return inv;
            }
        } catch (SQLException e) {
            System.err.println("Error finding invoice by sale ID: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get all invoices ordered by most recent.
     */
    public List<Invoice> getAllInvoices() {
        List<Invoice> invoices = new ArrayList<>();
        String sql = "SELECT i.*, s.final_amount, s.payment_method, u.full_name AS cashier_name " +
                     "FROM invoices i JOIN sales s ON i.sale_id = s.id " +
                     "JOIN users u ON s.cashier_id = u.id ORDER BY i.created_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Invoice inv = new Invoice();
                inv.setId(rs.getInt("id"));
                inv.setSaleId(rs.getInt("sale_id"));
                inv.setInvoiceNumber(rs.getString("invoice_number"));
                inv.setPdfPath(rs.getString("pdf_path"));
                inv.setTotalAmount(rs.getDouble("final_amount"));
                inv.setCashierName(rs.getString("cashier_name"));
                inv.setPaymentMethod(rs.getString("payment_method"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) inv.setCreatedAt(ts.toLocalDateTime());
                invoices.add(inv);
            }
        } catch (SQLException e) {
            System.err.println("Error getting all invoices: " + e.getMessage());
        }
        return invoices;
    }

    /**
     * Update the PDF path for an invoice.
     */
    public boolean updatePdfPath(int invoiceId, String pdfPath) {
        String sql = "UPDATE invoices SET pdf_path = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pdfPath);
            ps.setInt(2, invoiceId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Error updating PDF path: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get sale items for an invoice (via sale_id).
     */
    public List<SaleItem> getInvoiceItems(int saleId) {
        return saleRepo.getSaleItems(saleId);
    }
}
