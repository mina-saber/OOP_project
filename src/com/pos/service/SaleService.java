package com.pos.service;

import com.pos.model.Sale;
import com.pos.model.SaleItem;
import com.pos.repository.NotificationRepository;
import com.pos.repository.ProductRepository;
import com.pos.repository.SaleRepository;
import com.pos.util.DatabaseConnection;
import java.sql.*;

/**
 * Business logic for sales processing, discounts, and refunds.
 */
public class SaleService {

    private final SaleRepository saleRepo = new SaleRepository();
    private final ProductRepository productRepo = new ProductRepository();
    private final NotificationRepository notifRepo = new NotificationRepository();

    /**
     * Process a new sale: save to DB, reduce stock, log activity.
     * Returns true if successful.
     */
    public boolean processSale(Sale sale) {
        // Validate sale has items
        if (sale.getItems() == null || sale.getItems().isEmpty()) {
            System.err.println("Cannot process an empty sale.");
            return false;
        }

        // Recalculate totals
        sale.recalculateTotal();
        sale.setStatus("completed");

        // Save sale and items in a transaction
        boolean saved = saleRepo.saveSaleWithItems(sale);

        if (saved) {
            // Reduce stock for each item
            for (SaleItem item : sale.getItems()) {
                productRepo.reduceStock(item.getProductId(), item.getQuantity());
            }

            // Log the sale activity
            notifRepo.logActivity(sale.getCashierId(), "SALE",
                    "Sale #" + sale.getId() + " completed for $" + sale.getFinalAmount(),
                    "sale", sale.getId());
        }

        return saved;
    }

    /**
     * Apply a discount to a sale.
     */
    public void applyDiscount(Sale sale, double discountAmount) {
        if (discountAmount < 0) discountAmount = 0;
        if (discountAmount > sale.getTotalAmount()) discountAmount = sale.getTotalAmount();

        sale.setDiscountAmount(discountAmount);
        sale.setFinalAmount(sale.getTotalAmount() - discountAmount);
    }

    /**
     * Process a full refund for a sale.
     * Returns true if successful.
     */
    public boolean processRefund(int saleId, int cashierId, String reason) {
        Sale sale = saleRepo.findById(saleId);
        if (sale == null) return false;

        // Update sale status
        saleRepo.updateStatus(saleId, "refunded");

        // Restore stock for each item
        var items = saleRepo.getSaleItems(saleId);
        for (SaleItem item : items) {
            productRepo.increaseStock(item.getProductId(), item.getQuantity());
        }

        // Insert refund record
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO refunds (sale_id, cashier_id, refund_amount, reason) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, saleId);
            ps.setInt(2, cashierId);
            ps.setDouble(3, sale.getFinalAmount());
            ps.setString(4, reason);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error saving refund: " + e.getMessage());
        }

        // Log refund activity
        notifRepo.logActivity(cashierId, "REFUND",
                "Refund for Sale #" + saleId + " - $" + sale.getFinalAmount(),
                "sale", saleId);

        return true;
    }

    /**
     * Process a partial return for an invoice.
     * @param sale The sale being returned.
     * @param returnedItems A list of SaleItem where getQuantity() holds the returned quantity.
     * @param cashierId The ID of the cashier processing the return.
     * @return Refund amount if successful, or -1.0 if failed.
     */
    public double processPartialReturn(Sale sale, java.util.List<SaleItem> returnedItems, int cashierId) {
        if (sale == null || returnedItems == null || returnedItems.isEmpty()) return -1.0;

        double totalRefundAmount = 0;

        for (SaleItem returnData : returnedItems) {
            if (returnData.getQuantity() <= 0) continue;

            // Find the original item to calculate subtotal correctly
            SaleItem originalItem = null;
            for (SaleItem item : saleRepo.getSaleItems(sale.getId())) {
                if (item.getProductId() == returnData.getProductId()) {
                    originalItem = item;
                    break;
                }
            }

            if (originalItem != null) {
                int newQty = originalItem.getQuantity() - returnData.getQuantity();
                if (newQty < 0) newQty = 0; // Failsafe
                
                double refundSubtotal = returnData.getQuantity() * originalItem.getUnitPrice();
                double newSubtotal = newQty * originalItem.getUnitPrice();
                
                // 1. Update sale_items row
                saleRepo.updateSaleItemQuantity(originalItem.getId(), newQty, newSubtotal);
                
                // 2. Add stock back to inventory
                productRepo.increaseStock(originalItem.getProductId(), returnData.getQuantity());
                
                totalRefundAmount += refundSubtotal;
            }
        }

        if (totalRefundAmount > 0) {
            // 3. Deduct total amount from the sale row
            saleRepo.deductSaleAmount(sale.getId(), totalRefundAmount);

            // 4. Log the refund
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                         "INSERT INTO refunds (sale_id, cashier_id, refund_amount, reason) VALUES (?, ?, ?, ?)")) {
                ps.setInt(1, sale.getId());
                ps.setInt(2, cashierId);
                ps.setDouble(3, totalRefundAmount);
                ps.setString(4, "Partial Return via Barcode Scanner");
                ps.executeUpdate();
            } catch (SQLException e) {
                System.err.println("Error saving partial refund: " + e.getMessage());
            }

            notifRepo.logActivity(cashierId, "REFUND",
                    "Partial return on Sale #" + sale.getId() + " - Refunded: " + totalRefundAmount + " EGP",
                    "sale", sale.getId());
        }

        return totalRefundAmount > 0 ? totalRefundAmount : -1.0;
    }

    /**
     * Get today's total revenue.
     */
    public double getTodayRevenue() {
        return saleRepo.getTodayRevenue();
    }

    /**
     * Get today's sales count.
     */
    public int getTodaySalesCount() {
        return saleRepo.getTodaySalesCount();
    }
}
