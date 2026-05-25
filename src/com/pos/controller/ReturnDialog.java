package com.pos.controller;

import com.pos.model.Invoice;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import com.pos.repository.SaleRepository;
import com.pos.service.InvoiceService;
import com.pos.service.SaleService;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;

import java.util.ArrayList;
import java.util.List;

public class ReturnDialog {

    private final InvoiceService invoiceService = new InvoiceService();
    private final SaleService saleService = new SaleService();
    private final SaleRepository saleRepo = new SaleRepository();
    private final int cashierId;

    private Invoice currentInvoice;
    private List<SaleItem> invoiceItems = new ArrayList<>();
    
    // Store original quantities to prevent returning more than purchased
    private final java.util.Map<Integer, Integer> originalQuantities = new java.util.HashMap<>();

    public ReturnDialog(int cashierId) {
        this.cashierId = cashierId;
    }

    public void show() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Return Items (استرجاع المنتجات)");
        stage.setWidth(700);
        stage.setHeight(500);

        VBox root = new VBox(15);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #1a1a2e;");

        // Top Search Bar
        HBox searchBox = new HBox(10);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        TextField invoiceInput = new TextField();
        invoiceInput.setPromptText("Scan or type Invoice Barcode (e.g., INV-...)");
        invoiceInput.setPrefWidth(300);
        Button searchBtn = new Button("Find Invoice");
        searchBtn.setStyle("-fx-background-color: #0f3460; -fx-text-fill: white;");

        searchBox.getChildren().addAll(new Label("Invoice No:"), invoiceInput, searchBtn);

        // Details Label
        Label detailsLabel = new Label("Scan an invoice to begin.");
        detailsLabel.setStyle("-fx-text-fill: #e94560; -fx-font-weight: bold;");

        // Table
        TableView<SaleItem> table = new TableView<>();
        table.setEditable(true);
        VBox.setVgrow(table, Priority.ALWAYS);

        TableColumn<SaleItem, String> colProduct = new TableColumn<>("Product");
        colProduct.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getProductName()));
        colProduct.setPrefWidth(200);

        TableColumn<SaleItem, Integer> colPurchasedQty = new TableColumn<>("Purchased Qty");
        colPurchasedQty.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getQuantity()).asObject());
        colPurchasedQty.setPrefWidth(120);

        TableColumn<SaleItem, String> colPrice = new TableColumn<>("Unit Price");
        colPrice.setCellValueFactory(data -> new SimpleStringProperty(String.format("%.2f EGP", data.getValue().getUnitPrice())));
        colPrice.setPrefWidth(120);

        TableColumn<SaleItem, Integer> colReturnQty = new TableColumn<>("Qty to Return");
        // We will repurpose the quantity field in the displayed SaleItem objects to mean "Return Quantity" temporarily, or use a map.
        // Actually, let's create a wrapper or just use the existing quantity for return amount and keep original in map.
        colReturnQty.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getQuantity()).asObject());
        colReturnQty.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));
        colReturnQty.setOnEditCommit(event -> {
            SaleItem item = event.getRowValue();
            int origQty = originalQuantities.get(item.getId());
            int newReturnQty = event.getNewValue();
            
            if (newReturnQty < 0) newReturnQty = 0;
            if (newReturnQty > origQty) {
                newReturnQty = origQty;
                Alert a = new Alert(Alert.AlertType.WARNING, "Cannot return more than purchased (" + origQty + ").");
                a.show();
            }
            item.setQuantity(newReturnQty); // Here quantity means "Return Quantity"
            table.refresh();
        });
        colReturnQty.setPrefWidth(120);
        colReturnQty.setStyle("-fx-background-color: #2a2a4e;");

        table.getColumns().addAll(colProduct, colPurchasedQty, colPrice, colReturnQty);

        // Action
        searchBtn.setOnAction(e -> {
            String invNum = invoiceInput.getText().trim();
            if (invNum.isEmpty()) return;
            
            currentInvoice = invoiceService.findByInvoiceNumber(invNum);
            if (currentInvoice == null) {
                detailsLabel.setText("Invoice not found!");
                table.getItems().clear();
                return;
            }

            detailsLabel.setText("Found Invoice: " + currentInvoice.getInvoiceNumber() + " | Total: " + currentInvoice.getTotalAmount() + " EGP");
            
            List<SaleItem> items = invoiceService.getInvoiceItems(currentInvoice.getSaleId());
            originalQuantities.clear();
            for (SaleItem item : items) {
                originalQuantities.put(item.getId(), item.getQuantity());
                item.setQuantity(0); // Default return quantity is 0
            }
            invoiceItems = items;
            
            table.getItems().setAll(invoiceItems);
        });

        invoiceInput.setOnAction(e -> searchBtn.fire());

        // Confirm Button
        Button confirmBtn = new Button("Confirm Return");
        confirmBtn.setStyle("-fx-background-color: #e94560; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20;");
        confirmBtn.setOnAction(e -> {
            if (currentInvoice == null) return;
            
            Sale sale = saleRepo.findById(currentInvoice.getSaleId());
            if (sale == null) return;

            // Gather items with return quantity > 0
            List<SaleItem> toReturn = new ArrayList<>();
            for (SaleItem item : invoiceItems) {
                if (item.getQuantity() > 0) {
                    toReturn.add(item);
                }
            }

            if (toReturn.isEmpty()) {
                Alert a = new Alert(Alert.AlertType.INFORMATION, "Please enter quantity to return (double click the cell).");
                a.show();
                return;
            }

            double refundAmount = saleService.processPartialReturn(sale, toReturn, cashierId);
            if (refundAmount >= 0) {
                // Update the original invoice by re-fetching the updated sale and items
                Sale updatedSale = saleRepo.findById(currentInvoice.getSaleId());
                if (updatedSale != null) {
                    currentInvoice.setTotalAmount(updatedSale.getFinalAmount());
                }
                
                List<SaleItem> updatedItems = new ArrayList<>();
                for (SaleItem item : invoiceService.getInvoiceItems(currentInvoice.getSaleId())) {
                    if (item.getQuantity() > 0) {
                        updatedItems.add(item);
                    }
                }
                
                // Regenerate the original Invoice PDF (overwriting the old one)
                String pdfPath = com.pos.util.PDFGenerator.generateInvoicePDF(currentInvoice, updatedItems);
                
                if (pdfPath != null) {
                    invoiceService.updatePdfPath(currentInvoice.getId(), pdfPath);
                }
                
                Alert a = new Alert(Alert.AlertType.INFORMATION, "Return processed successfully! Refunded: " + refundAmount + " EGP\nInvoice has been updated.");
                a.showAndWait();
                
                // Try to open the updated PDF
                if (pdfPath != null) {
                    try {
                        java.awt.Desktop.getDesktop().open(new java.io.File(pdfPath));
                    } catch (Exception ex) {
                        System.err.println("Could not open updated invoice PDF: " + ex.getMessage());
                    }
                }
                
                stage.close();
            } else {
                new Alert(Alert.AlertType.ERROR, "Failed to process return.").show();
            }
        });

        HBox bottomBox = new HBox(confirmBtn);
        bottomBox.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(searchBox, detailsLabel, new Label("Double click 'Qty to Return' to set amount:"), table, bottomBox);

        Scene scene = new Scene(root);
        try {
            scene.getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        } catch (Exception e) {
            System.err.println("Could not load CSS: " + e.getMessage());
        }
        stage.setScene(scene);
        stage.showAndWait();
    }
}
