package com.pos.model;

/**
 * SaleItem model - represents one product line in a sale.
 * Links a product to a sale with quantity and price info.
 */
public class SaleItem {

    private int id;
    private int saleId;
    private int productId;
    private String productName;   // For display purposes
    private int quantity;
    private double unitPrice;
    private double subtotal;

    // --- Constructors ---

    public SaleItem() {}

    public SaleItem(int productId, String productName, int quantity, double unitPrice) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = quantity * unitPrice;
    }

    // Recalculate subtotal when quantity changes
    public void recalculateSubtotal() {
        this.subtotal = this.quantity * this.unitPrice;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) {
        this.quantity = quantity;
        recalculateSubtotal();
    }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
}
