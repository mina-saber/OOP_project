package com.pos.controller;

import com.pos.model.Invoice;
import com.pos.service.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import java.util.List;

/**
 * Controller for Invoice management screen.
 */
public class InvoiceController {

    @FXML private TextField searchField;
    @FXML private TableView<Invoice> invoiceTable;
    @FXML private TableColumn<Invoice, String> colInvNum, colCashier, colAmount, colPayment, colDate;
    @FXML private TableColumn<Invoice, Void> colActions;

    private final InvoiceService invoiceService = new InvoiceService();
    private final SaleService saleService = new SaleService();

    @FXML
    public void initialize() {
        colInvNum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getInvoiceNumber()));
        colCashier.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCashierName()));
        colAmount.setCellValueFactory(d -> new SimpleStringProperty(String.format("$%.2f", d.getValue().getTotalAmount())));
        colPayment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPaymentMethod()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(
            d.getValue().getCreatedAt() != null ? d.getValue().getCreatedAt().toString() : ""));

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = new Button("View");
            private final Button pdfBtn = new Button("PDF");
            private final Button refundBtn = new Button("Refund");
            {
                viewBtn.getStyleClass().add("button");
                viewBtn.setStyle("-fx-font-size: 11;");
                pdfBtn.getStyleClass().add("button-success");
                pdfBtn.setStyle("-fx-font-size: 11;");
                refundBtn.getStyleClass().add("button-danger");
                refundBtn.setStyle("-fx-font-size: 11;");

                viewBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    InvoicePreviewWindow.show(inv, saleService, invoiceService);
                });
                pdfBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    handlePdfExport(inv);
                });
                refundBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    handleRefund(inv);
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) { setGraphic(null); return; }
                HBox box = new HBox(8, viewBtn, pdfBtn, refundBtn);
                box.setAlignment(javafx.geometry.Pos.CENTER);
                setGraphic(box);
            }
        });

        loadInvoices();
    }

    private void loadInvoices() {
        Task<List<Invoice>> task = new Task<>() {
            @Override
            protected List<Invoice> call() { return invoiceService.getAllInvoices(); }
        };
        task.setOnSucceeded(e -> invoiceTable.setItems(FXCollections.observableArrayList(task.getValue())));
        new Thread(task, "LoadInvoices").start();
    }

    @FXML
    private void handleSearch() {
        String keyword = searchField.getText().trim();
        if (keyword.isEmpty()) { loadInvoices(); return; }
        Invoice inv = invoiceService.findByInvoiceNumber(keyword);
        if (inv != null) {
            invoiceTable.setItems(FXCollections.observableArrayList(inv));
        } else {
            ToastNotification.show("Invoice not found!", "warning");
        }
    }

    private void handlePdfExport(Invoice invoice) {
        Task<String> task = new Task<>() {
            @Override
            protected String call() {
                var items = invoiceService.getInvoiceItems(invoice.getSaleId());
                return com.pos.util.PDFGenerator.generateInvoicePDF(invoice, items);
            }
        };
        task.setOnSucceeded(e -> {
            String path = task.getValue();
            if (path != null) {
                invoiceService.updatePdfPath(invoice.getId(), path);
                ToastNotification.show("PDF saved: " + path, "success");
            } else {
                ToastNotification.show("PDF generation failed!", "error");
            }
        });
        new Thread(task, "GeneratePDF").start();
    }

    private void handleRefund(Invoice invoice) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Process Refund");
        dialog.setHeaderText("Refund for " + invoice.getInvoiceNumber());
        dialog.setContentText("Reason:");
        dialog.showAndWait().ifPresent(reason -> {
            int cashierId = AuthService.getCurrentUser().getId();
            boolean refunded = saleService.processRefund(invoice.getSaleId(), cashierId, reason);
            if (refunded) {
                ToastNotification.show("Refund processed!", "success");
                loadInvoices();
            } else {
                ToastNotification.show("Refund failed!", "error");
            }
        });
    }
}
