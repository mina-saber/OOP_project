package com.pos.controller;

import com.pos.service.ReportService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Reports screen.
 * Shows sales charts, summary cards, and top products.
 */
public class ReportController {

    @FXML private DatePicker fromDate, toDate;
    @FXML private HBox summaryCards;
    @FXML private BarChart<String, Number> salesChart;
    @FXML private TableView<Map<String, Object>> topProductsTable;
    @FXML private TableColumn<Map<String, Object>, String> tpName, tpSold, tpRevenue;

    private final ReportService reportService = new ReportService();

    @FXML
    public void initialize() {
        // Set default date range (last 30 days)
        toDate.setValue(LocalDate.now());
        fromDate.setValue(LocalDate.now().minusDays(30));

        // Set up top products table columns
        tpName.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("name")));
        tpSold.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("totalSold"))));
        tpRevenue.setCellValueFactory(d -> new SimpleStringProperty(String.format("%.2f EGP", d.getValue().get("totalRevenue"))));

        // Load chart and data
        loadChart(fromDate.getValue(), toDate.getValue());
        loadTopProducts();
        generateReport();
    }

    @FXML
    private void generateReport() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        if (from == null || to == null) return;

        Task<double[]> task = new Task<>() {
            @Override
            protected double[] call() {
                double revenue = reportService.getRevenueForRange(from, to);
                double expenses = reportService.getExpensesForRange(from, to);
                int salesCount = reportService.getSalesCountForRange(from, to);
                return new double[]{revenue, expenses, revenue - expenses, salesCount};
            }
        };

        task.setOnSucceeded(e -> {
            double[] data = task.getValue();
            summaryCards.getChildren().clear();
            summaryCards.getChildren().addAll(
                createCard("Total Sales", String.valueOf((int) data[3]), "#00d4aa"),
                createCard("Revenue", String.format("%.2f EGP", data[0]), "#10b981"),
                createCard("Expenses", String.format("%.2f EGP", data[1]), "#f5a623"),
                createCard("Net Profit", String.format("%.2f EGP", data[2]), data[2] >= 0 ? "#00d4aa" : "#ef4444")
            );
        });

        new Thread(task, "GenerateReport").start();
        loadChart(from, to);
        loadTopProducts();
    }

    private void loadChart(LocalDate from, LocalDate to) {
        if (from == null || to == null) return;

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Revenue EGP");
        salesChart.getData().clear();
        salesChart.getData().add(series);

        Task<Map<String, Double>> task = new Task<>() {
            @Override
            protected Map<String, Double> call() { return reportService.getDailySales(from, to); }
        };

        task.setOnSucceeded(e -> {
            task.getValue().forEach((date, revenue) -> series.getData().add(new XYChart.Data<>(date, revenue)));
        });

        new Thread(task, "LoadChart").start();
    }

    private void loadTopProducts() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        if (from == null || to == null) return;

        Task<List<Map<String, Object>>> task = new Task<>() {
            @Override
            protected List<Map<String, Object>> call() { return reportService.getTopProducts(from, to, 10); }
        };
        task.setOnSucceeded(e -> topProductsTable.setItems(FXCollections.observableArrayList(task.getValue())));
        new Thread(task, "LoadTopProducts").start();
    }

    private VBox createCard(String label, String value, String color) {
        VBox card = new VBox(5);
        card.getStyleClass().add("stat-card");
        card.setPrefWidth(200);
        Label valLabel = new Label(value);
        valLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        valLabel.setTextFill(Color.web(color));
        Label nameLabel = new Label(label);
        nameLabel.setFont(Font.font("Segoe UI", 12));
        nameLabel.setTextFill(Color.web("#a0a0b0"));
        card.getChildren().addAll(valLabel, nameLabel);
        return card;
    }
}
