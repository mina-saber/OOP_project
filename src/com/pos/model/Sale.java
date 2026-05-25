package com.pos.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sale model - represents a completed transaction.
 * Contains a list of SaleItems for all products in this sale.
 */
public class Sale {

    private int id;
    private int cashierId;
    private String cashierName;     // For display purposes
    private double totalAmount;
    private double discountAmount;
    private double finalAmount;
    private String paymentMethod;   // "cash" or "card"
    private String status;          // "completed", "refunded", "partial_refund"
    private LocalDateTime saleDate;
    private List<SaleItem> items;

    // --- Constructors ---

    public Sale() {
        this.items = new ArrayList<>();
    }

    public Sale(int id, int cashierId, double totalAmount, double discountAmount,
                double finalAmount, String paymentMethod, String status) {
        this.id = id;
        this.cashierId = cashierId;
        this.totalAmount = totalAmount;
        this.discountAmount = discountAmount;
        this.finalAmount = finalAmount;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.items = new ArrayList<>();
    }

    // --- Helper methods ---

    public void addItem(SaleItem item) {
        items.add(item);
    }

    public void removeItem(SaleItem item) {
        items.remove(item);
    }

    // Recalculate total from items
    public void recalculateTotal() {
        totalAmount = 0;
        for (SaleItem item : items) {
            totalAmount += item.getSubtotal();
        }
        finalAmount = totalAmount - discountAmount;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCashierId() { return cashierId; }
    public void setCashierId(int cashierId) { this.cashierId = cashierId; }

    public String getCashierName() { return cashierName; }
    public void setCashierName(String cashierName) { this.cashierName = cashierName; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public double getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(double discountAmount) { this.discountAmount = discountAmount; }

    public double getFinalAmount() { return finalAmount; }
    public void setFinalAmount(double finalAmount) { this.finalAmount = finalAmount; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDateTime saleDate) { this.saleDate = saleDate; }

    public List<SaleItem> getItems() { return items; }
    public void setItems(List<SaleItem> items) { this.items = items; }
}
