package com.pos.controller;

import com.pos.model.Product;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import java.util.List;

/**
 * Low Stock Alert Dialog - Built entirely in pure Java (no FXML).
 * Shows a popup table of all products where quantity <= min_quantity.
 */
public class LowStockDialog {

    /**
     * Show the low stock alert dialog with the given product list.
     */
    public static void show(List<Product> lowStockProducts) {
        if (lowStockProducts == null || lowStockProducts.isEmpty()) {
            ToastNotification.show("No low stock products!", "success");
            return;
        }

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Low Stock Alert");

        // --- Build UI in pure Java ---

        // Warning icon and title
        Label warningIcon = new Label("⚠");
        warningIcon.setFont(Font.font("Segoe UI", 40));
        warningIcon.setTextFill(Color.web("#f5a623"));

        Label titleLabel = new Label("Low Stock Alert!");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        titleLabel.setTextFill(Color.web("#f5a623"));

        Label subtitleLabel = new Label(lowStockProducts.size() + " product(s) are running low on stock.");
        subtitleLabel.setFont(Font.font("Segoe UI", 14));
        subtitleLabel.setTextFill(Color.web("#a0a0b0"));

        // Table showing low stock products
        TableView<Product> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setItems(FXCollections.observableArrayList(lowStockProducts));

        TableColumn<Product, String> nameCol = new TableColumn<>("Product Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Product, String> barcodeCol = new TableColumn<>("Barcode");
        barcodeCol.setCellValueFactory(new PropertyValueFactory<>("barcode"));

        TableColumn<Product, Integer> qtyCol = new TableColumn<>("Current Qty");
        qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));

        TableColumn<Product, Integer> minCol = new TableColumn<>("Min Qty");
        minCol.setCellValueFactory(new PropertyValueFactory<>("minQuantity"));

        table.getColumns().addAll(nameCol, barcodeCol, qtyCol, minCol);

        // Color the quantity cells red when critically low
        qtyCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.valueOf(item));
                    if (item <= 3) {
                        setTextFill(Color.web("#e94560"));
                        setStyle("-fx-font-weight: bold;");
                    } else {
                        setTextFill(Color.web("#f5a623"));
                        setStyle("");
                    }
                }
            }
        });

        // Close button
        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("button-primary");
        closeBtn.setPrefWidth(120);
        closeBtn.setOnAction(e -> dialog.close());

        // Layout
        VBox root = new VBox(15);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));
        root.setStyle("-fx-background-color: #1a1a2e;");
        root.getChildren().addAll(warningIcon, titleLabel, subtitleLabel, table, closeBtn);
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

        // Scene and stage
        Scene scene = new Scene(root, 600, 450);
        scene.getStylesheets().add(LowStockDialog.class.getResource("/css/dark_theme.css").toExternalForm());
        dialog.setScene(scene);
        dialog.setResizable(false);
        dialog.show();
    }
}
