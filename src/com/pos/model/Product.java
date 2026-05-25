package com.pos.model;

import java.time.LocalDateTime;

/**
 * Product model - represents an item for sale.
 * NOTE: No image_path field anywhere.
 */
public class Product {

    private int id;
    private String name;
    private int categoryId;
    private int brandId;
    private String categoryName;  
    private String brandName;     
    private String color;
    private String size;
    private double price;
    private int quantity;
    private int minQuantity;
    private String barcode;
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // --- Constructors ---

    public Product() {}

    public Product(int id, String name, int categoryId, int brandId,
                   String color, String size, double price, int quantity,
                   int minQuantity, String barcode, boolean isActive) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.brandId = brandId;
        this.color = color;
        this.size = size;
        this.price = price;
        this.quantity = quantity;
        this.minQuantity = minQuantity;
        this.barcode = barcode;
        this.isActive = isActive;
    }

    // --- Check if stock is low ---
    public boolean isLowStock() {
        return quantity <= minQuantity;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public int getBrandId() { return brandId; }
    public void setBrandId(int brandId) { this.brandId = brandId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getMinQuantity() { return minQuantity; }
    public void setMinQuantity(int minQuantity) { this.minQuantity = minQuantity; }

    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return name + " (" + barcode + ") - $" + price;
    }
}
