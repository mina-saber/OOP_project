package com.pos.service;

import com.pos.model.Product;
import com.pos.repository.NotificationRepository;
import com.pos.repository.ProductRepository;
import java.util.List;

/**
 * Business logic for inventory management and stock alerts.
 */
public class InventoryService {

    private final ProductRepository productRepo = new ProductRepository();
    private final NotificationRepository notifRepo = new NotificationRepository();

    /**
     * Get all products with full details (category + brand names).
     */
    public List<Product> getAllProducts() {
        return productRepo.findAllWithDetails();
    }

    /**
     * Search products by name or barcode.
     */
    public List<Product> searchProducts(String keyword) {
        return productRepo.searchByNameOrBarcode(keyword);
    }

    /**
     * Find a product by barcode.
     */
    public Product findByBarcode(String barcode) {
        return productRepo.findByBarcode(barcode);
    }

    /**
     * Add a new product with auto-generated barcode.
     */
    public boolean addProduct(Product product, int adminId) {
        // Auto-generate barcode if empty
        if (product.getBarcode() == null || product.getBarcode().isEmpty()) {
            product.setBarcode(productRepo.generateNextBarcode());
        }
        product.setActive(true);

        boolean saved = productRepo.save(product);
        if (saved) {
            notifRepo.logActivity(adminId, "ADD_PRODUCT",
                    "Added product: " + product.getName() + " (" + product.getBarcode() + ")",
                    "product", product.getId());
        }
        return saved;
    }

    /**
     * Update an existing product.
     */
    public boolean updateProduct(Product product, int adminId) {
        boolean updated = productRepo.update(product);
        if (updated) {
            notifRepo.logActivity(adminId, "UPDATE_PRODUCT",
                    "Updated product: " + product.getName(),
                    "product", product.getId());
        }
        return updated;
    }

    /**
     * Soft-delete a product (deactivate).
     */
    public boolean deleteProduct(int productId, int adminId) {
        Product p = productRepo.findById(productId);
        if (p != null) {
            p.setActive(false);
            boolean deleted = productRepo.update(p);
            if (deleted) {
                notifRepo.logActivity(adminId, "DELETE_PRODUCT",
                        "Deactivated product: " + p.getName(),
                        "product", productId);
            }
            return deleted;
        }
        return false;
    }

    /**
     * Restock a product (set new quantity).
     */
    public boolean restockProduct(int productId, int newQuantity, int adminId) {
        boolean restocked = productRepo.updateStock(productId, newQuantity);
        if (restocked) {
            notifRepo.logActivity(adminId, "RESTOCK",
                    "Restocked product #" + productId + " to " + newQuantity + " units",
                    "product", productId);
        }
        return restocked;
    }

    /**
     * Get all products with low stock.
     */
    public List<Product> getLowStockProducts() {
        return productRepo.findLowStock();
    }

    /**
     * Generate the next auto-barcode.
     */
    public String generateBarcode() {
        return productRepo.generateNextBarcode();
    }

    /**
     * Get total product count.
     */
    public int getProductCount() {
        return productRepo.count();
    }
}
