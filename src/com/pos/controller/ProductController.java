package com.pos.controller;

import com.pos.model.Product;
import com.pos.service.AuthService;
import com.pos.service.InventoryService;
import com.pos.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import java.sql.*;
import java.util.*;

/**
 * Controller for the Products management screen.
 * Handles CRUD operations and search.
 */
public class ProductController {

    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> colBarcode, colName, colCategory, colBrand, colColor, colSize;
    @FXML private TableColumn<Product, Double> colPrice;
    @FXML private TableColumn<Product, Integer> colQty;
    @FXML private TableColumn<Product, Void> colActions;
    @FXML private TextField searchField;

    private final InventoryService inventoryService = new InventoryService();

    @FXML
    public void initialize() {
        // Set up table columns
        colBarcode.setCellValueFactory(new PropertyValueFactory<>("barcode"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colBrand.setCellValueFactory(new PropertyValueFactory<>("brandName"));
        colColor.setCellValueFactory(new PropertyValueFactory<>("color"));
        colSize.setCellValueFactory(new PropertyValueFactory<>("size"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));

        // Actions column with Edit and Delete buttons
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button printBtn = new Button("Print");
            private final Button editBtn = new Button("Edit");
            private final Button delBtn = new Button("Delete");
            {
                printBtn.getStyleClass().add("button");
                printBtn.setStyle("-fx-font-size: 11; -fx-background-color: #3b82f6;");
                editBtn.getStyleClass().add("button");
                editBtn.setStyle("-fx-font-size: 11;");
                delBtn.getStyleClass().add("button-danger");
                delBtn.setStyle("-fx-font-size: 11;");
                
                printBtn.setOnAction(e -> {
                    Product p = getTableView().getItems().get(getIndex());
                    String path = com.pos.util.BarcodeGeneratorUtil.saveBarcodeToFile(p);
                    if (path != null) {
                        try {
                            java.awt.Desktop.getDesktop().open(new java.io.File(path));
                        } catch (Exception ex) {
                            ToastNotification.show("Failed to open PDF", "error");
                        }
                    }
                });
                editBtn.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));
                delBtn.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }
                javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(8, printBtn, editBtn, delBtn);
                box.setAlignment(javafx.geometry.Pos.CENTER);
                setGraphic(box);
            }
        });

        loadProducts();
    }

    private void loadProducts() {
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() { return inventoryService.getAllProducts(); }
        };
        task.setOnSucceeded(e -> productTable.setItems(FXCollections.observableArrayList(task.getValue())));
        new Thread(task, "LoadProducts").start();
    }

    @FXML
    private void handleSearch() {
        String keyword = searchField.getText().trim();
        if (keyword.isEmpty()) { loadProducts(); return; }
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() { return inventoryService.searchProducts(keyword); }
        };
        task.setOnSucceeded(e -> productTable.setItems(FXCollections.observableArrayList(task.getValue())));
        new Thread(task, "SearchProducts").start();
    }

    @FXML
    private void handleAdd() {
        showProductDialog(null);
    }

    private void handleEdit(Product product) {
        showProductDialog(product);
    }

    private void handleDelete(Product product) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + product.getName() + "?");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.OK) {
                inventoryService.deleteProduct(product.getId(), AuthService.getCurrentUser().getId());
                loadProducts();
                ToastNotification.show("Product deleted!", "success");
                
                // Notify cashiers to refresh their inventory
                if (AdminDashboardController.getServer() != null) {
                    AdminDashboardController.getServer().broadcast("REFRESH_PRODUCTS");
                }
            }
        });
    }

    // --- Show Add/Edit product dialog ---
    private void showProductDialog(Product existing) {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add Product" : "Edit Product");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new Insets(20));
        grid.setStyle("-fx-background-color: #1a1a2e;");

        TextField nameField = new TextField();
        nameField.setPromptText("Product Name");
        TextField colorField = new TextField();
        colorField.setPromptText("Color");
        TextField sizeField = new TextField();
        sizeField.setPromptText("Size");
        TextField priceField = new TextField();
        priceField.setPromptText("Price");
        TextField qtyField = new TextField();
        qtyField.setPromptText("Quantity");
        TextField minQtyField = new TextField();
        minQtyField.setPromptText("Min Quantity");
        TextField barcodeField = new TextField();
        barcodeField.setPromptText("Barcode (auto-generated)");

        // Load categories and brands for ComboBoxes
        ComboBox<String> categoryBox = new ComboBox<>();
        ComboBox<String> brandBox = new ComboBox<>();
        Map<String, Integer> categoryMap = new HashMap<>();
        Map<String, Integer> brandMap = new HashMap<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            ResultSet rs = conn.createStatement().executeQuery("SELECT id, name FROM categories");
            while (rs.next()) { categoryMap.put(rs.getString("name"), rs.getInt("id")); categoryBox.getItems().add(rs.getString("name")); }
            rs = conn.createStatement().executeQuery("SELECT id, name FROM brands");
            while (rs.next()) { brandMap.put(rs.getString("name"), rs.getInt("id")); brandBox.getItems().add(rs.getString("name")); }
        } catch (SQLException e) { e.printStackTrace(); }

        // Pre-fill if editing
        if (existing != null) {
            nameField.setText(existing.getName());
            colorField.setText(existing.getColor());
            sizeField.setText(existing.getSize());
            priceField.setText(String.valueOf(existing.getPrice()));
            qtyField.setText(String.valueOf(existing.getQuantity()));
            minQtyField.setText(String.valueOf(existing.getMinQuantity()));
            barcodeField.setText(existing.getBarcode());
            barcodeField.setDisable(true);
            if (existing.getCategoryName() != null) categoryBox.setValue(existing.getCategoryName());
            if (existing.getBrandName() != null) brandBox.setValue(existing.getBrandName());
        } else {
            barcodeField.setText(inventoryService.generateBarcode());
        }

        grid.add(new Label("Name:"), 0, 0); grid.add(nameField, 1, 0);
        grid.add(new Label("Category:"), 0, 1); grid.add(categoryBox, 1, 1);
        grid.add(new Label("Brand:"), 0, 2); grid.add(brandBox, 1, 2);
        grid.add(new Label("Color:"), 0, 3); grid.add(colorField, 1, 3);
        grid.add(new Label("Size:"), 0, 4); grid.add(sizeField, 1, 4);
        grid.add(new Label("Price:"), 0, 5); grid.add(priceField, 1, 5);
        grid.add(new Label("Quantity:"), 0, 6); grid.add(qtyField, 1, 6);
        grid.add(new Label("Min Qty:"), 0, 7); grid.add(minQtyField, 1, 7);
        grid.add(new Label("Barcode:"), 0, 8); grid.add(barcodeField, 1, 8);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                Product p = existing != null ? existing : new Product();
                p.setName(nameField.getText());
                p.setColor(colorField.getText());
                p.setSize(sizeField.getText());
                p.setPrice(Double.parseDouble(priceField.getText()));
                p.setQuantity(Integer.parseInt(qtyField.getText()));
                p.setMinQuantity(Integer.parseInt(minQtyField.getText()));
                p.setBarcode(barcodeField.getText());
                String cat = categoryBox.getValue();
                if (cat != null && categoryMap.containsKey(cat)) p.setCategoryId(categoryMap.get(cat));
                String brand = brandBox.getValue();
                if (brand != null && brandMap.containsKey(brand)) p.setBrandId(brandMap.get(brand));
                return p;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(product -> {
            int adminId = AuthService.getCurrentUser().getId();
            if (existing == null) {
                inventoryService.addProduct(product, adminId);
                // GENERATE BARCODE PDF (TXT FILE)
                String path = com.pos.util.BarcodeGeneratorUtil.saveBarcodeToFile(product);
                ToastNotification.show("Product added! Barcode saved to " + path, "success");
            } else {
                inventoryService.updateProduct(product, adminId);
                ToastNotification.show("Product updated!", "success");
            }
            loadProducts();
            
            // Notify cashiers to refresh their inventory
            if (AdminDashboardController.getServer() != null) {
                AdminDashboardController.getServer().broadcast("REFRESH_PRODUCTS");
            }
        });
    }
}
