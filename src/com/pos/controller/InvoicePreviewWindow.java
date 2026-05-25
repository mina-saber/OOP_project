package com.pos.controller;

import com.pos.model.Invoice;
import com.pos.model.SaleItem;
import com.pos.service.InvoiceService;
import com.pos.service.SaleService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.util.List;

/**
 * Invoice Preview Window - Built entirely in pure Java (no FXML).
 * Shows a formatted invoice preview with items and totals.
 * 4th pure-Java window as required.
 */
public class InvoicePreviewWindow {

    /**
     * Show the invoice preview dialog.
     */
    public static void show(Invoice invoice, SaleService saleService, InvoiceService invoiceService) {
        Stage window = new Stage();
        window.initModality(Modality.APPLICATION_MODAL);
        window.setTitle("Invoice Preview - " + invoice.getInvoiceNumber());

        VBox root = new VBox(12);
        root.setPadding(new Insets(30));
        root.setStyle("-fx-background-color: #1a1a2e;");
        root.setAlignment(Pos.TOP_CENTER);

        // Header
        Label storeName = new Label("ASKAR");
        storeName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 28));
        storeName.setTextFill(Color.web("#10b981"));

        Label invoiceNum = new Label("Invoice: " + invoice.getInvoiceNumber());
        invoiceNum.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        invoiceNum.setTextFill(Color.WHITE);

        Label dateLabel = new Label("Date: " + (invoice.getCreatedAt() != null ? invoice.getCreatedAt().toString() : "N/A"));
        dateLabel.setFont(Font.font("Segoe UI", 13));
        dateLabel.setTextFill(Color.web("#a0a0b0"));

        Label cashierLabel = new Label("Cashier: " + (invoice.getCashierName() != null ? invoice.getCashierName() : "N/A"));
        cashierLabel.setFont(Font.font("Segoe UI", 13));
        cashierLabel.setTextFill(Color.web("#a0a0b0"));

        Label paymentLabel = new Label("Payment: " + (invoice.getPaymentMethod() != null ? invoice.getPaymentMethod().toUpperCase() : "N/A"));
        paymentLabel.setFont(Font.font("Segoe UI", 13));
        paymentLabel.setTextFill(Color.web("#a0a0b0"));

        root.getChildren().addAll(storeName, invoiceNum, dateLabel, cashierLabel, paymentLabel, new Separator());

        // Items header
        HBox itemHeader = createRow("Product", "Qty", "Price", "Subtotal", true);
        root.getChildren().add(itemHeader);

        // Load items
        List<SaleItem> items = invoiceService.getInvoiceItems(invoice.getSaleId());
        double total = 0;
        for (SaleItem item : items) {
            HBox row = createRow(
                item.getProductName(),
                String.valueOf(item.getQuantity()),
                String.format("%.2f EGP", item.getUnitPrice()),
                String.format("%.2f EGP", item.getSubtotal()),
                false
            );
            root.getChildren().add(row);
            total += item.getSubtotal();
        }

        root.getChildren().add(new Separator());

        // Total
        Label totalLabel = new Label(String.format("TOTAL: %.2f EGP", invoice.getTotalAmount()));
        totalLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        totalLabel.setTextFill(Color.web("#00d4aa"));

        // Buttons
        Button printBtn = new Button("Export PDF");
        printBtn.getStyleClass().add("button-primary");
        printBtn.setOnAction(e -> {
            String path = com.pos.util.PDFGenerator.generateInvoicePDF(invoice, items);
            if (path != null) {
                invoiceService.updatePdfPath(invoice.getId(), path);
                ToastNotification.show("PDF saved: " + path, "success");
            }
        });

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("button");
        closeBtn.setOnAction(e -> window.close());

        HBox buttons = new HBox(15, printBtn, closeBtn);
        buttons.setAlignment(Pos.CENTER);

        // Thank you message
        Label thankYou = new Label("Thank you for your purchase!");
        thankYou.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 14));
        thankYou.setTextFill(Color.web("#a0a0b0"));

        root.getChildren().addAll(totalLabel, new Separator(), thankYou, buttons);

        Scene scene = new Scene(root, 500, 600);
        scene.getStylesheets().add(InvoicePreviewWindow.class.getResource("/css/dark_theme.css").toExternalForm());
        window.setScene(scene);
        window.setResizable(false);
        window.show();
    }

    // Helper to create a row in the invoice items display
    private static HBox createRow(String col1, String col2, String col3, String col4, boolean isHeader) {
        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(4, 0, 4, 0));

        Label l1 = new Label(col1); l1.setPrefWidth(200);
        Label l2 = new Label(col2); l2.setPrefWidth(60);
        Label l3 = new Label(col3); l3.setPrefWidth(80);
        Label l4 = new Label(col4); l4.setPrefWidth(100);

        Font font = isHeader ? Font.font("Segoe UI", FontWeight.BOLD, 13) : Font.font("Segoe UI", 13);
        Color color = isHeader ? Color.web("#a0a0b0") : Color.WHITE;

        for (Label l : new Label[]{l1, l2, l3, l4}) {
            l.setFont(font);
            l.setTextFill(color);
        }

        row.getChildren().addAll(l1, l2, l3, l4);
        return row;
    }
}
