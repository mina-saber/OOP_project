package com.pos.controller;

import com.pos.model.*;
import com.pos.service.*;
import com.pos.socket.CashierClient;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import java.util.List;

/**
 * Controller for Cashier POS screen.
 * Handles product search, cart, barcode scanning, and checkout.
 */
public class CashierController {

    @FXML private TextField barcodeInput, productSearchField, discountField, filterMaxPrice;
    @FXML private ComboBox<String> filterCategory, filterBrand, filterSize, filterColor;
    @FXML private Label cashierNameLabel, subtotalLabel, totalLabel;
    @FXML private TableView<Product> productListTable;
    @FXML private TableColumn<Product, String> plName;
    @FXML private TableColumn<Product, Double> plPrice;
    @FXML private TableColumn<Product, Integer> plStock;
    @FXML private TableColumn<Product, Void> plAdd;
    @FXML private TableView<SaleItem> cartTable;
    @FXML private TableColumn<SaleItem, String> cartName;
    @FXML private TableColumn<SaleItem, Double> cartPrice, cartSubtotal;
    @FXML private TableColumn<SaleItem, Integer> cartQty;
    @FXML private TableColumn<SaleItem, Void> cartRemove;
    @FXML private ComboBox<String> paymentMethodBox;

    private final InventoryService inventoryService = new InventoryService();
    private final SaleService saleService = new SaleService();
    private final InvoiceService invoiceService = new InvoiceService();
    private final ObservableList<SaleItem> cartItems = FXCollections.observableArrayList();
    private final CashierClient socketClient = new CashierClient();
    private Process visionProcess;

    @FXML
    public void initialize() {
        User user = AuthService.getCurrentUser();
        if (user != null) cashierNameLabel.setText(user.getFullName());

        // Payment method options
        paymentMethodBox.setItems(FXCollections.observableArrayList("cash", "card"));
        paymentMethodBox.setValue("cash");

        // Product list columns
        plName.setCellValueFactory(new PropertyValueFactory<>("name"));
        plPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        plStock.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        plAdd.setCellFactory(col -> new TableCell<>() {
            private final Button addBtn = new Button("+");
            {
                addBtn.getStyleClass().add("button-success");
                addBtn.setOnAction(e -> addToCart(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : addBtn);
            }
        });

        // Cart columns
        cartName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        cartPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        cartQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        cartSubtotal.setCellValueFactory(new PropertyValueFactory<>("subtotal"));
        cartRemove.setCellFactory(col -> new TableCell<>() {
            private final Button removeBtn = new Button("X");
            {
                removeBtn.getStyleClass().add("button-danger");
                removeBtn.setStyle("-fx-font-size: 11;");
                removeBtn.setOnAction(e -> {
                    cartItems.remove(getIndex());
                    updateTotals();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });
        cartTable.setItems(cartItems);

        // Load products and connect to admin socket
        loadAllProducts();
        socketClient.connect(msg -> {
            System.out.println("From admin: " + msg);
            if (msg.contains("REFRESH_PRODUCTS")) {
                javafx.application.Platform.runLater(() -> loadAllProducts());
            }
        });

        // Add keyboard shortcut for F1 to focus barcode input
        javafx.application.Platform.runLater(() -> {
            if (barcodeInput.getScene() != null) {
                barcodeInput.getScene().addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
                    if (e.getCode() == javafx.scene.input.KeyCode.F1) {
                        barcodeInput.requestFocus();
                        e.consume();
                    }
                });
            }
        });
    }

    private javafx.collections.transformation.FilteredList<Product> filteredData;
    private final ObservableList<Product> masterData = FXCollections.observableArrayList();

    private void loadAllProducts() {
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() { return inventoryService.getAllProducts(); }
        };
        task.setOnSucceeded(e -> {
            masterData.setAll(task.getValue());
            filteredData = new javafx.collections.transformation.FilteredList<>(masterData, p -> true);
            productListTable.setItems(filteredData);
            
            // Populate ComboBoxes with unique values
            java.util.Set<String> categories = new java.util.HashSet<>();
            java.util.Set<String> brands = new java.util.HashSet<>();
            java.util.Set<String> sizes = new java.util.HashSet<>();
            java.util.Set<String> colors = new java.util.HashSet<>();
            
            for (Product p : masterData) {
                if(p.getCategoryName() != null && !p.getCategoryName().isEmpty()) categories.add(p.getCategoryName());
                if(p.getBrandName() != null && !p.getBrandName().isEmpty()) brands.add(p.getBrandName());
                if(p.getSize() != null && !p.getSize().isEmpty()) sizes.add(p.getSize());
                if(p.getColor() != null && !p.getColor().isEmpty()) colors.add(p.getColor());
            }
            
            filterCategory.setItems(FXCollections.observableArrayList(categories));
            filterBrand.setItems(FXCollections.observableArrayList(brands));
            filterSize.setItems(FXCollections.observableArrayList(sizes));
            filterColor.setItems(FXCollections.observableArrayList(colors));
        });
        new Thread(task, "LoadCashierProducts").start();
    }

    @FXML
    private void applyFilters() {
        if (filteredData == null) return;
        
        String keyword = productSearchField.getText() == null ? "" : productSearchField.getText().trim().toLowerCase();
        String cat = filterCategory.getValue();
        String brand = filterBrand.getValue();
        String size = filterSize.getValue();
        String color = filterColor.getValue();
        
        double maxPrice = Double.MAX_VALUE;
        if (filterMaxPrice.getText() != null && !filterMaxPrice.getText().trim().isEmpty()) {
            try {
                maxPrice = Double.parseDouble(filterMaxPrice.getText().trim());
            } catch (NumberFormatException ignored) {}
        }
        
        final double finalMaxPrice = maxPrice;
        
        filteredData.setPredicate(p -> {
            // Search text (Name or Barcode)
            boolean matchKey = true;
            if (!keyword.isEmpty()) {
                String name = p.getName() == null ? "" : p.getName().toLowerCase();
                String code = p.getBarcode() == null ? "" : p.getBarcode().toLowerCase();
                matchKey = name.contains(keyword) || code.contains(keyword);
            }
            if (!matchKey) return false;
            
            // Category
            if (cat != null && !cat.isEmpty() && (p.getCategoryName() == null || !p.getCategoryName().equals(cat))) return false;
            // Brand
            if (brand != null && !brand.isEmpty() && (p.getBrandName() == null || !p.getBrandName().equals(brand))) return false;
            // Size
            if (size != null && !size.isEmpty() && (p.getSize() == null || !p.getSize().equals(size))) return false;
            // Color
            if (color != null && !color.isEmpty() && (p.getColor() == null || !p.getColor().equals(color))) return false;
            
            // Max Price
            if (p.getPrice() > finalMaxPrice) return false;
            
            return true;
        });
    }

    @FXML
    private void clearFilters() {
        productSearchField.clear();
        filterCategory.setValue(null);
        filterBrand.setValue(null);
        filterSize.setValue(null);
        filterColor.setValue(null);
        filterMaxPrice.clear();
        applyFilters();
    }
    
    // We can safely remove handleProductSearch since we use applyFilters for the textfield now.

    @FXML
    private void handleBarcodeScan() {
        String barcode = barcodeInput.getText().trim();
        if (barcode.isEmpty()) return;

        Product product = inventoryService.findByBarcode(barcode);
        if (product != null) {
            addToCart(product);
            barcodeInput.clear();
        } else {
            ToastNotification.show("Product not found: " + barcode, "error");
        }
        barcodeInput.requestFocus();
    }

    private void addToCart(Product product) {
        // Check if already in cart - increase quantity
        for (SaleItem item : cartItems) {
            if (item.getProductId() == product.getId()) {
                if (item.getQuantity() < product.getQuantity()) {
                    item.setQuantity(item.getQuantity() + 1);
                    cartTable.refresh();
                    updateTotals();
                } else {
                    ToastNotification.show("Not enough stock!", "warning");
                }
                return;
            }
        }
        // Add new item
        if (product.getQuantity() > 0) {
            SaleItem item = new SaleItem(product.getId(), product.getName(), 1, product.getPrice());
            cartItems.add(item);
            updateTotals();
        } else {
            ToastNotification.show("Out of stock!", "warning");
        }
    }

    @FXML
    private void updateTotal() {
        updateTotals();
    }

    private void updateTotals() {
        double subtotal = 0;
        for (SaleItem item : cartItems) subtotal += item.getSubtotal();

        double discount = 0;
        try {
            discount = Double.parseDouble(discountField.getText().trim());
        } catch (Exception ignored) {}

        double total = subtotal - discount;
        if (total < 0) total = 0;

        subtotalLabel.setText(String.format("%.2f EGP", subtotal));
        totalLabel.setText(String.format("%.2f EGP", total));
    }

    @FXML
    private void handleCheckout() {
        if (cartItems.isEmpty()) {
            ToastNotification.show("Cart is empty!", "warning");
            return;
        }

        User cashier = AuthService.getCurrentUser();
        double subtotal = 0;
        for (SaleItem item : cartItems) subtotal += item.getSubtotal();

        double discount = 0;
        try { discount = Double.parseDouble(discountField.getText().trim()); } catch (Exception ignored) {}

        // Build sale object
        Sale sale = new Sale();
        sale.setCashierId(cashier.getId());
        sale.setTotalAmount(subtotal);
        sale.setDiscountAmount(discount);
        sale.setFinalAmount(subtotal - discount);
        sale.setPaymentMethod(paymentMethodBox.getValue());
        sale.setItems(new java.util.ArrayList<>(cartItems));

        // Process sale in background
        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() { return saleService.processSale(sale); }
        };

        task.setOnSucceeded(e -> {
            if (task.getValue()) {
                // Create invoice
                Invoice invoice = invoiceService.createInvoice(sale.getId());

                // Send socket notification to admin
                socketClient.sendSaleNotification(cashier.getFullName(), sale.getFinalAmount(), sale.getId());

                // Show success and invoice preview
                ToastNotification.show("Sale completed! Invoice: " + (invoice != null ? invoice.getInvoiceNumber() : ""), "success");

                if (invoice != null) {
                    // Fetch the fully populated invoice (with cashier name, date, payment method, etc.)
                    Invoice fullInvoice = invoiceService.findBySaleId(sale.getId());
                    if(fullInvoice != null) {
                        InvoicePreviewWindow.show(fullInvoice, saleService, invoiceService);
                    } else {
                        InvoicePreviewWindow.show(invoice, saleService, invoiceService);
                    }
                }

                // Clear cart
                cartItems.clear();
                discountField.clear();
                updateTotals();
                loadAllProducts(); // Refresh stock
            } else {
                ToastNotification.show("Sale failed!", "error");
            }
        });

        new Thread(task, "Checkout-Thread").start();
    }

    @FXML
    private void showSalesHistory() {
        SalesController.showSalesHistoryDialog(AuthService.getCurrentUser().getId());
    }

    @FXML
    private void handleScanCustomer() {
        if (visionProcess != null && visionProcess.isAlive()) {
            // Camera is already running — stop it
            visionProcess.destroy();
            visionProcess = null;
            ToastNotification.show("Camera stopped.", "warning");
        } else {
            // Launch Python vision script in CASHIER mode (size scanner)
            try {
                // Build absolute path to the python script
                java.io.File projectDir = new java.io.File(
                    getClass().getProtectionDomain().getCodeSource().getLocation().toURI()
                ).getParentFile();
                // Navigate from build/classes to project root
                java.io.File root = projectDir;
                while (root != null && !new java.io.File(root, "python").exists()) {
                    root = root.getParentFile();
                }
                if (root == null) {
                    // Fallback: try user.dir
                    root = new java.io.File(System.getProperty("user.dir"));
                }
                String scriptPath = new java.io.File(root, "python" + java.io.File.separator + "vision_tracker.py").getAbsolutePath();
                System.out.println("Launching Python: " + scriptPath);

                ProcessBuilder pb = new ProcessBuilder("python", scriptPath, "--mode", "cashier");
                pb.redirectErrorStream(true);
                visionProcess = pb.start();

                // Log Python output in background
                final Process proc = visionProcess;
                new Thread(() -> {
                    try (java.io.BufferedReader br = new java.io.BufferedReader(
                            new java.io.InputStreamReader(proc.getInputStream()))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            System.out.println("[Python] " + line);
                        }
                    } catch (Exception ignored) {}
                }, "PythonOutput-Reader").start();

                ToastNotification.show("📷 Camera started — scanning customer size!", "success");
            } catch (Exception e) {
                ToastNotification.show("Failed to launch camera: " + e.getMessage(), "error");
                System.err.println("Python launch error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void showReturnDialog() {
        User cashier = AuthService.getCurrentUser();
        if (cashier != null) {
            new ReturnDialog(cashier.getId()).show();
            // Refresh inventory after return
            loadAllProducts();
        }
    }

    @FXML
    private void handleLogout() {
        socketClient.disconnect();
        new AuthService().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
            Stage stage = (Stage) cartTable.getScene().getWindow();
            stage.setScene(scene);
            stage.setMaximized(false);
            stage.setWidth(900); stage.setHeight(600);
            stage.centerOnScreen();
        } catch (Exception e) { e.printStackTrace(); }
    }
}
