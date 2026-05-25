package com.pos.model;

import java.time.LocalDateTime;

/**
 * Invoice model - represents a generated invoice for a sale.
 * Each sale can have one invoice with a unique invoice number.
 */
public class Invoice {

    private int id;
    private int saleId;
    private String invoiceNumber;
    private String pdfPath;
    private LocalDateTime createdAt;

    // Extra fields for display
    private double totalAmount;
    private String cashierName;
    private String paymentMethod;

    // --- Constructors ---

    public Invoice() {}

    public Invoice(int id, int saleId, String invoiceNumber, String pdfPath) {
        this.id = id;
        this.saleId = saleId;
        this.invoiceNumber = invoiceNumber;
        this.pdfPath = pdfPath;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getPdfPath() { return pdfPath; }
    public void setPdfPath(String pdfPath) { this.pdfPath = pdfPath; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getCashierName() { return cashierName; }
    public void setCashierName(String cashierName) { this.cashierName = cashierName; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
