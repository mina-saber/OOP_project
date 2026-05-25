package com.pos.controller;

import com.pos.model.Sale;
import com.pos.repository.SaleRepository;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Controller for Sales history viewing.
 */
public class SalesController {

    private static final SaleRepository saleRepo = new SaleRepository();

    /**
     * Show a dialog with the sales history for a specific cashier.
     */
    public static void showSalesHistoryDialog(int cashierId) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Sales History");

        VBox root = new VBox(15);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #1a1a2e;");

        Label title = new Label("Your Sales History");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        title.setTextFill(Color.WHITE);

        TableView<Sale> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Sale, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        TableColumn<Sale, Double> totalCol = new TableColumn<>("Total");
        totalCol.setCellValueFactory(new PropertyValueFactory<>("finalAmount"));
        TableColumn<Sale, String> payCol = new TableColumn<>("Payment");
        payCol.setCellValueFactory(new PropertyValueFactory<>("paymentMethod"));
        TableColumn<Sale, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        TableColumn<Sale, LocalDateTime> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("saleDate"));

        TableColumn<Sale, Void> printCol = new TableColumn<>("Action");
        printCol.setCellFactory(col -> new TableCell<>() {
            private final Button printBtn = new Button("Print Invoice");
            {
                printBtn.getStyleClass().add("button-primary");
                printBtn.setStyle("-fx-font-size: 11; -fx-padding: 3 8;");
                printBtn.setOnAction(e -> {
                    Sale sale = getTableView().getItems().get(getIndex());
                    com.pos.service.InvoiceService invService = new com.pos.service.InvoiceService();
                    com.pos.model.Invoice inv = invService.findBySaleId(sale.getId());
                    if (inv != null) {
                        InvoicePreviewWindow.show(inv, new com.pos.service.SaleService(), invService);
                    } else {
                        ToastNotification.show("No invoice found for this sale.", "error");
                    }
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : printBtn);
            }
        });

        table.getColumns().addAll(idCol, totalCol, payCol, statusCol, dateCol, printCol);

        // Load in background
        Task<List<Sale>> task = new Task<>() {
            @Override
            protected List<Sale> call() { return saleRepo.findByCashierId(cashierId); }
        };
        task.setOnSucceeded(e -> table.setItems(FXCollections.observableArrayList(task.getValue())));
        new Thread(task, "LoadSalesHistory").start();

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("button");
        closeBtn.setOnAction(e -> dialog.close());

        root.getChildren().addAll(title, table, closeBtn);
        javafx.scene.layout.VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

        Scene scene = new Scene(root, 700, 500);
        scene.getStylesheets().add(SalesController.class.getResource("/css/dark_theme.css").toExternalForm());
        dialog.setScene(scene);
        dialog.show();
    }
}
