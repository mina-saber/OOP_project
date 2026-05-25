package com.pos.controller;

import com.pos.model.*;
import com.pos.service.*;
import com.pos.socket.AdminServer;
import com.pos.repository.*;
import com.pos.util.DatabaseConnection;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDashboardController {

    @FXML private StackPane contentArea;
    @FXML private Label welcomeLabel;
    @FXML private Label dateLabel;
    @FXML private Button btnDashboard, btnProducts, btnSales, btnInventory;
    @FXML private Button btnReports, btnEmployees, btnActivityLog, btnAIAssistant;
    @FXML private Button btnVision;

    private final SaleService saleService = new SaleService();
    private final InventoryService inventoryService = new InventoryService();
    private final ReportService reportService = new ReportService();
    private final UserRepository userRepo = new UserRepository();
    
    private static AdminServer adminServerInstance;
    private final AdminServer adminServer = new AdminServer();
    private Button activeButton;

    // --- Vision / Python state ---
    private Label liveVisitorLabel;
    private Label liveSizeLabel;
    private Process pythonProcess;
    private volatile int lastVisitorCount = 0;
    private volatile String lastSuggestedSize = "N/A";

    public static AdminServer getServer() {
        return adminServerInstance;
    }

    @FXML
    public void initialize() {
        adminServerInstance = adminServer;
        User user = AuthService.getCurrentUser();
        if (user != null) {
            welcomeLabel.setText("Branch: Main - Admin: " + user.getFullName());
        }
        dateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy")));

        adminServer.start(msg -> {
            // Check if this is a Python AI_REPORT message
            if (msg.trim().startsWith("{") && msg.contains("AI_REPORT")) {
                try {
                    // Simple JSON parsing without library
                    int visitors = extractInt(msg, "visitors");
                    String size = extractString(msg, "size");
                    lastVisitorCount = visitors;
                    lastSuggestedSize = size;
                    Platform.runLater(() -> {
                        if (liveVisitorLabel != null)
                            liveVisitorLabel.setText("👥 Visitors: " + visitors);
                        if (liveSizeLabel != null)
                            liveSizeLabel.setText("📐 Suggested Size: " + size);
                    });
                } catch (Exception ignored) {}
                return; // Don't show toast for every Python message
            }
            // Normal cashier sale notification
            Platform.runLater(() -> {
                ToastNotification.show("Live Update: " + msg, "success");
                if (activeButton == btnDashboard) {
                    loadDashboardHome();
                }
            });
        });

        showDashboard();
    }

    // --- Sidebar navigation ---

    @FXML private void showDashboard() { setActiveButton(btnDashboard); loadDashboardHome(); }
    @FXML private void showProducts() { setActiveButton(btnProducts); loadFXML("/fxml/products.fxml", "Products"); }
    @FXML private void showSales() { setActiveButton(btnSales); loadFXML("/fxml/invoice.fxml", "Sales"); } // Reusing invoice view as Sales for now
    @FXML private void showInventory() { setActiveButton(btnInventory); loadInventoryView(); }
    @FXML private void showReports() { setActiveButton(btnReports); loadFXML("/fxml/reports.fxml", "Reports"); }
    @FXML private void showEmployees() { setActiveButton(btnEmployees); loadEmployeesView(); }
    @FXML private void showActivityLog() { 
        setActiveButton(btnActivityLog); 
        
        // Build the activity log view programmatically
        javafx.scene.layout.VBox root = new javafx.scene.layout.VBox(15);
        root.setStyle("-fx-padding: 20; -fx-background-color: #111827;");
        
        javafx.scene.control.Label title = new javafx.scene.control.Label("Activity Logs");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");
        
        javafx.scene.control.TableView<com.pos.model.ActivityLog> table = new javafx.scene.control.TableView<>();
        javafx.scene.layout.VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        
        ActivityLogController.loadIntoTable(table);
        
        root.getChildren().addAll(title, table);
        contentArea.getChildren().setAll(root);
    }
    @FXML private void showAIAssistant() { setActiveButton(btnAIAssistant); loadAIAssistantFull(); }

    @FXML
    private void showVisionPanel() {
        setActiveButton(btnVision);

        VBox root = new VBox(20);
        root.setStyle("-fx-padding: 25; -fx-background-color: #111827;");
        root.setAlignment(Pos.TOP_LEFT);

        // Title
        Label title = new Label("📷 Vision Analytics — Live Camera Feed");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label subtitle = new Label("Real-time visitor detection & size recommendation powered by OpenCV + MediaPipe");
        subtitle.setStyle("-fx-text-fill: #9ca3af; -fx-font-size: 13px;");

        // Live Stats Cards
        HBox statsRow = new HBox(20);

        liveVisitorLabel = new Label("👥 Visitors: " + lastVisitorCount);
        liveVisitorLabel.setStyle("-fx-background-color: #1e3a5f; -fx-text-fill: #60a5fa; " +
                "-fx-font-size: 20px; -fx-font-weight: bold; -fx-padding: 20 30; " +
                "-fx-background-radius: 12; -fx-min-width: 220;");

        liveSizeLabel = new Label("📐 Suggested Size: " + lastSuggestedSize);
        liveSizeLabel.setStyle("-fx-background-color: #1a3a2a; -fx-text-fill: #34d399; " +
                "-fx-font-size: 20px; -fx-font-weight: bold; -fx-padding: 20 30; " +
                "-fx-background-radius: 12; -fx-min-width: 280;");

        Label statusLabel = new Label("🔴 Camera Offline");
        statusLabel.setStyle("-fx-background-color: #3a1a1a; -fx-text-fill: #f87171; " +
                "-fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 20 30; " +
                "-fx-background-radius: 12; -fx-min-width: 200;");

        statsRow.getChildren().addAll(liveVisitorLabel, liveSizeLabel, statusLabel);

        // Info box
        VBox infoBox = new VBox(10);
        infoBox.setStyle("-fx-background-color: #1f2937; -fx-padding: 20; -fx-background-radius: 12;");
        Label infoTitle = new Label("ℹ️ How It Works");
        infoTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: white; -fx-font-size: 15px;");
        Label info1 = new Label("• Click 'Launch Camera' to start the Python vision system.");
        Label info2 = new Label("• The camera detects faces and counts visitors in real time.");
        Label info3 = new Label("• Shoulder width analysis suggests the customer's clothing size (S / M / L / XL).");
        Label info4 = new Label("• A heatmap shows which areas customers spend the most time in.");
        Label info5 = new Label("• Data updates every second automatically. Press Q in the camera window to stop.");
        for (Label l : new Label[]{info1, info2, info3, info4, info5}) {
            l.setStyle("-fx-text-fill: #9ca3af; -fx-font-size: 13px;");
        }
        infoBox.getChildren().addAll(infoTitle, info1, info2, info3, info4, info5);

        // Buttons
        Button launchBtn = new Button("▶  Launch Camera");
        launchBtn.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; " +
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-padding: 12 30; -fx-background-radius: 8;");

        Button stopBtn = new Button("⏹  Stop Camera");
        stopBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; " +
                "-fx-font-size: 15px; -fx-font-weight: bold; -fx-padding: 12 30; -fx-background-radius: 8;");
        stopBtn.setDisable(true);

        launchBtn.setOnAction(e -> {
            launchPythonVision();
            launchBtn.setDisable(true);
            stopBtn.setDisable(false);
            statusLabel.setText("🟢 Camera Online");
            statusLabel.setStyle("-fx-background-color: #1a3a2a; -fx-text-fill: #34d399; " +
                    "-fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 20 30; " +
                    "-fx-background-radius: 12; -fx-min-width: 200;");
        });

        stopBtn.setOnAction(e -> {
            stopPythonVision();
            launchBtn.setDisable(false);
            stopBtn.setDisable(true);
            statusLabel.setText("🔴 Camera Offline");
            statusLabel.setStyle("-fx-background-color: #3a1a1a; -fx-text-fill: #f87171; " +
                    "-fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 20 30; " +
                    "-fx-background-radius: 12; -fx-min-width: 200;");
            liveVisitorLabel.setText("👥 Visitors: 0");
            liveSizeLabel.setText("📐 Suggested Size: N/A");
        });

        HBox btnRow = new HBox(15, launchBtn, stopBtn);

        root.getChildren().addAll(title, subtitle, statsRow, btnRow, infoBox);
        contentArea.getChildren().setAll(root);
    }

    /** Launch the Python vision tracker script in ADMIN mode */
    private void launchPythonVision() {
        try {
            // Build absolute path to the python script
            java.io.File projectDir = new java.io.File(
                getClass().getProtectionDomain().getCodeSource().getLocation().toURI()
            ).getParentFile();
            // Navigate from build/classes up to project root
            java.io.File root = projectDir;
            while (root != null && !new java.io.File(root, "python").exists()) {
                root = root.getParentFile();
            }
            if (root == null) {
                root = new java.io.File(System.getProperty("user.dir"));
            }
            String scriptPath = new java.io.File(root, "python" + java.io.File.separator + "vision_tracker.py").getAbsolutePath();
            System.out.println("Launching Python (admin): " + scriptPath);

            ProcessBuilder pb = new ProcessBuilder("python", scriptPath, "--mode", "admin");
            pb.redirectErrorStream(true);
            pythonProcess = pb.start();

            // Log Python output in background
            final Process proc = pythonProcess;
            new Thread(() -> {
                try (java.io.BufferedReader br = new java.io.BufferedReader(
                        new java.io.InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        System.out.println("[Python-Admin] " + line);
                    }
                } catch (Exception ignored) {}
            }, "PythonAdmin-Reader").start();

            ToastNotification.show("📷 Camera started — tracking visitors!", "success");
        } catch (Exception e) {
            ToastNotification.show("Failed to launch Python: " + e.getMessage(), "error");
            System.err.println("Python launch error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /** Stop the Python vision process */
    private void stopPythonVision() {
        if (pythonProcess != null && pythonProcess.isAlive()) {
            pythonProcess.destroy();
            pythonProcess = null;
            ToastNotification.show("Camera stopped.", "warning");
        }
    }

    /** Extract int value from a simple JSON string */
    private int extractInt(String json, String key) {
        try {
            int idx = json.indexOf("\"" + key + "\"");
            if (idx == -1) return 0;
            int colon = json.indexOf(":", idx);
            int comma = json.indexOf(",", colon);
            int brace = json.indexOf("}", colon);
            int end = (comma != -1 && comma < brace) ? comma : brace;
            return Integer.parseInt(json.substring(colon + 1, end).trim());
        } catch (Exception e) { return 0; }
    }

    /** Extract string value from a simple JSON string */
    private String extractString(String json, String key) {
        try {
            int idx = json.indexOf("\"" + key + "\"");
            if (idx == -1) return "N/A";
            int colon = json.indexOf(":", idx);
            int q1 = json.indexOf("\"", colon + 1);
            int q2 = json.indexOf("\"", q1 + 1);
            return json.substring(q1 + 1, q2);
        } catch (Exception e) { return "N/A"; }
    }

    private void loadFXML(String path, String errorName) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Node node = loader.load();
            // Apply dark theme CSS to the loaded node
            if (node instanceof Parent) {
                String cssUrl = getClass().getResource("/css/dark_theme.css").toExternalForm();
                ((Parent) node).getStylesheets().add(cssUrl);
            }
            contentArea.getChildren().setAll(node);
        } catch (Exception e) {
            e.printStackTrace(); // print full error to console
            Label errorLabel = new Label("Error loading " + errorName + ":\n" + e.getMessage());
            errorLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 14; -fx-wrap-text: true;");
            contentArea.getChildren().setAll(errorLabel);
        }
    }

    @FXML
    private void handleLogout() {
        adminServer.stop();
        new AuthService().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.setScene(scene);
            stage.setMaximized(false);
            stage.setWidth(1000);
            stage.setHeight(650);
            stage.centerOnScreen();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void setActiveButton(Button button) {
        if (activeButton != null) activeButton.getStyleClass().remove("sidebar-button-active");
        button.getStyleClass().add("sidebar-button-active");
        activeButton = button;
    }

    // --- Dashboard Home (Redesigned to match ASKAR UI) ---
    private void loadDashboardHome() {
        VBox dashboard = new VBox(20);
        dashboard.setPadding(new Insets(0));

        // ROW 1: STATS CARDS
        HBox statsRow = new HBox(20);
        
        Task<double[]> statsTask = new Task<>() {
            @Override protected double[] call() {
                return new double[]{
                    saleService.getTodayRevenue(),
                    userRepo.findAllCashiers().stream().filter(User::isActive).count(),
                    inventoryService.getProductCount(),
                    inventoryService.getLowStockProducts().size()
                };
            }
        };

        statsTask.setOnSucceeded(e -> {
            double[] stats = statsTask.getValue();
            statsRow.getChildren().addAll(
                createStatCard("Total Sales Today", String.format("%.0f EGP", stats[0]), "stat-card-green"),
                createStatCard("Active Users", String.valueOf((int) stats[1]), "stat-card"),
                createStatCard("Total Products", String.valueOf((int) stats[2]), "stat-card"),
                createStatCardAlert("Low Stock Alert", String.valueOf((int) stats[3]) + " Items")
            );
        });
        new Thread(statsTask).start();

        // ROW 2: CHART & AI ASSISTANT
        HBox row2 = new HBox(20);
        row2.setPrefHeight(300);
        
        VBox chartBox = new VBox(10);
        chartBox.getStyleClass().add("stat-card");
        HBox.setHgrow(chartBox, Priority.ALWAYS);
        Label chartTitle = new Label("Sales Last 7 Days");
        chartTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: white;");
        
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        LineChart<String, Number> lineChart = new LineChart<>(xAxis, yAxis);
        lineChart.setLegendVisible(false);
        
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        lineChart.getData().add(series);
        
        Task<Map<String, Double>> chartTask = new Task<>() {
            @Override protected Map<String, Double> call() { return reportService.getDailySales(java.time.LocalDate.now().minusDays(6), java.time.LocalDate.now()); }
        };
        chartTask.setOnSucceeded(e -> {
            chartTask.getValue().forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
        });
        new Thread(chartTask).start();

        VBox.setVgrow(lineChart, Priority.ALWAYS);
        chartBox.getChildren().addAll(chartTitle, lineChart);

        VBox aiBox = createAIAssistantWidget();
        aiBox.setPrefWidth(350);

        row2.getChildren().addAll(chartBox, aiBox);

        // ROW 3: LIVE SALES & INVENTORY
        HBox row3 = new HBox(20);
        row3.setPrefHeight(300);

        VBox salesBox = new VBox(10);
        salesBox.getStyleClass().add("stat-card");
        HBox.setHgrow(salesBox, Priority.ALWAYS);
        Label salesTitle = new Label("Live Sales Activity");
        salesTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: white;");
        TableView<Map<String, Object>> liveTable = createLiveSalesTable();
        VBox.setVgrow(liveTable, Priority.ALWAYS);
        salesBox.getChildren().addAll(salesTitle, liveTable);

        VBox invBox = new VBox(10);
        invBox.getStyleClass().add("stat-card");
        invBox.setPrefWidth(350);
        Label invTitle = new Label("Inventory Hotspots");
        invTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: white;");
        
        CategoryAxis bxAxis = new CategoryAxis();
        NumberAxis byAxis = new NumberAxis();
        BarChart<String, Number> barChart = new BarChart<>(bxAxis, byAxis);
        barChart.setLegendVisible(false);
        
        XYChart.Series<String, Number> bseries = new XYChart.Series<>();
        barChart.getData().add(bseries);
        
        Task<Map<String, Integer>> invTask = new Task<>() {
            @Override protected Map<String, Integer> call() {
                // A quick aggregation of stock by category
                Map<String, Integer> catStock = new java.util.HashMap<>();
                for (Product p : inventoryService.getAllProducts()) {
                    String cat = p.getCategoryName() != null ? p.getCategoryName() : "Unknown";
                    catStock.put(cat, catStock.getOrDefault(cat, 0) + p.getQuantity());
                }
                return catStock;
            }
        };
        invTask.setOnSucceeded(e -> {
            invTask.getValue().forEach((k, v) -> bseries.getData().add(new XYChart.Data<>(k, v)));
        });
        new Thread(invTask).start();

        VBox.setVgrow(barChart, Priority.ALWAYS);
        invBox.getChildren().addAll(invTitle, barChart);

        row3.getChildren().addAll(salesBox, invBox);

        dashboard.getChildren().addAll(statsRow, row2, row3);
        contentArea.getChildren().setAll(dashboard);
    }

    private VBox createStatCard(String label, String value, String styleClass) {
        VBox card = new VBox(8);
        card.getStyleClass().add(styleClass);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefHeight(100);

        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-text-fill: #e5e7eb; -fx-font-size: 14;");

        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 28; -fx-text-fill: white;");

        card.getChildren().addAll(nameLabel, valueLabel);
        return card;
    }

    private VBox createStatCardAlert(String label, String value) {
        VBox card = new VBox(8);
        card.getStyleClass().add("stat-card");
        card.setStyle("-fx-background-color: #fef2f2; -fx-border-color: #fecaca;"); // Light red for alert
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefHeight(100);

        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-text-fill: #991b1b; -fx-font-size: 14; -fx-font-weight: bold;");

        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 28; -fx-text-fill: #7f1d1d;");

        card.getChildren().addAll(nameLabel, valueLabel);
        return card;
    }

    private TableView<Map<String, Object>> createLiveSalesTable() {
        TableView<Map<String, Object>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Map<String, Object>, String> timeCol = new TableColumn<>("Time");
        timeCol.setMaxWidth(120);
        timeCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty((String) data.getValue().get("time")));

        TableColumn<Map<String, Object>, String> cashierCol = new TableColumn<>("Cashier");
        cashierCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty((String) data.getValue().get("cashier")));

        TableColumn<Map<String, Object>, String> totalCol = new TableColumn<>("Total (EGP)");
        totalCol.setMaxWidth(130);
        totalCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(String.format("%.2f", data.getValue().get("total"))));
        totalCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item);
                setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
                setStyle("-fx-padding: 0 15 0 0;");
            }
        });

        TableColumn<Map<String, Object>, String> statusCol = new TableColumn<>("Status");
        statusCol.setMaxWidth(130);
        statusCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty((String) data.getValue().get("status")));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); setText(null); return; }
                Label badge = new Label(item);
                badge.setMaxWidth(Double.MAX_VALUE);
                badge.setWrapText(false);
                badge.getStyleClass().add("completed".equals(item) ? "badge-active" : "badge-closed");
                setGraphic(badge);
                setText(null);
            }
        });

        table.getColumns().addAll(timeCol, cashierCol, totalCol, statusCol);

        // Load recent sales
        Task<ObservableList<Map<String, Object>>> task = new Task<>() {
            @Override protected ObservableList<Map<String, Object>> call() throws Exception {
                ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
                String sql = "SELECT s.*, u.full_name FROM sales s JOIN users u ON s.cashier_id = u.id ORDER BY s.sale_date DESC LIMIT 5";
                try (Connection conn = DatabaseConnection.getConnection();
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {
                    while (rs.next()) {
                        Map<String, Object> row = new java.util.HashMap<>();
                        Timestamp ts = rs.getTimestamp("sale_date");
                        row.put("time", ts != null ? ts.toLocalDateTime().format(DateTimeFormatter.ofPattern("HH:mm:ss")) : "");
                        row.put("cashier", rs.getString("full_name"));
                        row.put("total", rs.getDouble("final_amount"));
                        row.put("status", rs.getString("status"));
                        list.add(row);
                    }
                }
                return list;
            }
        };
        task.setOnSucceeded(e -> table.setItems(task.getValue()));
        new Thread(task).start();

        return table;
    }

    private VBox createAIAssistantWidget() {
        VBox box = new VBox(10);
        box.getStyleClass().add("stat-card");
        
        Label title = new Label("AI Insights: Askar Assistant");
        title.setStyle("-fx-font-weight: bold; -fx-text-fill: white;");

        VBox chatArea = new VBox(10);
        chatArea.setPadding(new Insets(10));
        chatArea.setStyle("-fx-background-color: #111827; -fx-border-color: #374151; -fx-border-radius: 8;");
        VBox.setVgrow(chatArea, Priority.ALWAYS);
        
        // Initial welcome message
        Label aLabel = new Label("Assistant: 'Hello! Try asking for \"top products\", \"low stock\", or \"today sales\".'");
        aLabel.getStyleClass().add("chat-bubble-ai");
        aLabel.setWrapText(true);
        HBox aBox = new HBox(aLabel); aBox.setAlignment(Pos.CENTER_LEFT);
        chatArea.getChildren().add(aBox);

        HBox inputBox = new HBox(5);
        TextField input = new TextField();
        input.setPromptText("Type a message...");
        input.getStyleClass().add("text-field");
        HBox.setHgrow(input, Priority.ALWAYS);
        Button sendBtn = new Button("Send");
        sendBtn.getStyleClass().add("button-primary");
        
        sendBtn.setOnAction(e -> handleAIAssistantMessage(input, chatArea));
        input.setOnAction(e -> handleAIAssistantMessage(input, chatArea));

        inputBox.getChildren().addAll(input, sendBtn);
        box.getChildren().addAll(title, chatArea, inputBox);
        return box;
    }

    private void handleAIAssistantMessage(TextField input, VBox chatArea) {
        String query = input.getText().trim().toLowerCase();
        if (query.isEmpty()) return;

        // User message bubble
        Label qLabel = new Label("ASKAR: '" + input.getText() + "'");
        qLabel.getStyleClass().add("chat-bubble-user");
        qLabel.setWrapText(true);
        HBox qBox = new HBox(qLabel); qBox.setAlignment(Pos.CENTER_RIGHT);
        chatArea.getChildren().add(qBox);
        input.clear();

        // Process AI Response in background
        Task<String> aiTask = new Task<>() {
            @Override
            protected String call() {
                if (query.contains("top products") || query.contains("top")) {
                    List<Map<String, Object>> top = reportService.getTopProducts(java.time.LocalDate.now().minusDays(30), java.time.LocalDate.now(), 3);
                    if (top.isEmpty()) return "No sales data yet.";
                    StringBuilder sb = new StringBuilder("Top sellers:\n");
                    for (Map<String, Object> p : top) {
                        sb.append("- ").append(p.get("name")).append(" (").append(p.get("totalSold")).append(" sold)\n");
                    }
                    return sb.toString().trim();
                } 
                else if (query.contains("low stock") || query.contains("stock")) {
                    List<Product> low = inventoryService.getLowStockProducts();
                    if (low.isEmpty()) return "All products are sufficiently stocked.";
                    StringBuilder sb = new StringBuilder("Low stock items:\n");
                    for (Product p : low) {
                        sb.append("- ").append(p.getName()).append(" (Qty: ").append(p.getQuantity()).append(")\n");
                    }
                    return sb.toString().trim();
                }
                else if (query.contains("today sales") || query.contains("sales")) {
                    double total = saleService.getTodayRevenue();
                    return String.format("Today's total revenue is: %.2f EGP", total);
                }
                else {
                    return "I'm sorry, I only understand 'top products', 'low stock', or 'today sales'.";
                }
            }
        };

        aiTask.setOnSucceeded(ev -> {
            Label ansLabel = new Label("Assistant: '" + aiTask.getValue() + "'");
            ansLabel.getStyleClass().add("chat-bubble-ai");
            ansLabel.setWrapText(true);
            HBox aBox = new HBox(ansLabel); aBox.setAlignment(Pos.CENTER_LEFT);
            chatArea.getChildren().add(aBox);
            
            // Auto scroll to bottom (if inside a scrollpane, here it's just a VBox, but keep it simple)
            if (chatArea.getChildren().size() > 6) {
                chatArea.getChildren().remove(0); // Keep chat history short
            }
        });

        new Thread(aiTask).start();
    }

    private void loadAIAssistantFull() {
        loadFXML("/fxml/ai_assistant.fxml", "AI Assistant");
    }

    // --- Original Employees & Inventory Views (Simplified for brevity) ---
    private void loadEmployeesView() {
        VBox view = new VBox(15);
        Label title = new Label("Employee Management");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        title.setTextFill(Color.WHITE);

        HBox toolbar = new HBox(10);
        Button addBtn = new Button("+ Add Cashier");
        addBtn.getStyleClass().add("button-primary");
        addBtn.setOnAction(e -> showAddCashierDialog());
        toolbar.getChildren().add(addBtn);

        TableView<User> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TableColumn<User, String> nameCol = new TableColumn<>("Name"); nameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        TableColumn<User, String> userCol = new TableColumn<>("Username"); userCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        
        TableColumn<User, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().isActive() ? "Active" : "Inactive"));
        
        TableColumn<User, Void> actionCol = new TableColumn<>("Actions");
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button toggleBtn = new Button();
            private final Button editBtn = new Button("Edit");
            private final HBox box = new HBox(10, editBtn, toggleBtn);
            {
                editBtn.getStyleClass().add("button-warning");
                editBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    showEditCashierDialog(u);
                });
                toggleBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    if (u.isActive()) {
                        if (userRepo.deactivateUser(u.getId())) u.setActive(false);
                    } else {
                        if (userRepo.activateUser(u.getId())) u.setActive(true);
                    }
                    getTableView().refresh();
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    User u = getTableView().getItems().get(getIndex());
                    toggleBtn.setText(u.isActive() ? "Deactivate" : "Activate");
                    toggleBtn.getStyleClass().setAll(u.isActive() ? "button-danger" : "button-success");
                    setGraphic(box);
                }
            }
        });

        table.getColumns().addAll(nameCol, userCol, statusCol, actionCol);

        Runnable loadData = () -> {
            Task<List<User>> task = new Task<>() { @Override protected List<User> call() { return userRepo.findAllCashiers(); } };
            task.setOnSucceeded(e -> table.setItems(FXCollections.observableArrayList(task.getValue())));
            new Thread(task).start();
        };
        loadData.run();
        
        // Store the loader so dialogs can trigger a refresh if needed
        view.setUserData(loadData);

        view.getChildren().addAll(title, toolbar, table);
        contentArea.getChildren().setAll(view);
    }

    private void showEditCashierDialog(User cashier) {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Edit Cashier");
        dialog.setHeaderText("Update Cashier Details");

        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialogPane.setStyle("-fx-background-color: #1f2937;");
        dialogPane.lookup(".header-panel").setStyle("-fx-background-color: #111827;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField(cashier.getFullName());
        nameField.getStyleClass().add("text-field");
        TextField userField = new TextField(cashier.getUsername());
        userField.getStyleClass().add("text-field");
        PasswordField passField = new PasswordField();
        passField.setPromptText("Leave blank to keep unchanged");
        passField.getStyleClass().add("password-field");

        Label l1 = new Label("Full Name:"); l1.setTextFill(Color.WHITE);
        Label l2 = new Label("Username:"); l2.setTextFill(Color.WHITE);
        Label l3 = new Label("New Password:"); l3.setTextFill(Color.WHITE);

        grid.add(l1, 0, 0); grid.add(nameField, 1, 0);
        grid.add(l2, 0, 1); grid.add(userField, 1, 1);
        grid.add(l3, 0, 2); grid.add(passField, 1, 2);

        dialogPane.setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                cashier.setFullName(nameField.getText());
                cashier.setUsername(userField.getText());
                if (!passField.getText().isEmpty()) {
                    cashier.setPassword(passField.getText());
                }
                return cashier;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedUser -> {
            userRepo.update(updatedUser); // Calls inherited update method
            ToastNotification.show("Cashier updated successfully", "success");
            loadEmployeesView(); // Refresh view
        });
    }

    private void showAddCashierDialog() {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Add Cashier");
        dialog.setHeaderText("Enter Cashier Details");

        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialogPane.setStyle("-fx-background-color: #1f2937;");
        dialogPane.lookup(".header-panel").setStyle("-fx-background-color: #111827;");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField();
        nameField.getStyleClass().add("text-field");
        TextField userField = new TextField();
        userField.getStyleClass().add("text-field");
        PasswordField passField = new PasswordField();
        passField.getStyleClass().add("password-field");

        Label l1 = new Label("Full Name:"); l1.setTextFill(Color.WHITE);
        Label l2 = new Label("Username:"); l2.setTextFill(Color.WHITE);
        Label l3 = new Label("Password:"); l3.setTextFill(Color.WHITE);

        grid.add(l1, 0, 0); grid.add(nameField, 1, 0);
        grid.add(l2, 0, 1); grid.add(userField, 1, 1);
        grid.add(l3, 0, 2); grid.add(passField, 1, 2);

        dialogPane.setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                User u = new com.pos.model.Cashier();
                u.setFullName(nameField.getText());
                u.setUsername(userField.getText());
                u.setPassword(passField.getText());
                u.setRole("cashier");
                u.setActive(true);
                return u;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(newUser -> {
            if (newUser.getUsername().isEmpty() || newUser.getPassword().isEmpty()) {
                ToastNotification.show("Username and password required", "error");
                return;
            }
            userRepo.save(newUser);
            ToastNotification.show("Cashier added successfully", "success");
            loadEmployeesView(); // Refresh view
        });
    }

    private void loadInventoryView() {
        VBox view = new VBox(15);
        Label title = new Label("Inventory Management");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        title.setTextFill(Color.WHITE);

        TableView<Product> table = new TableView<>();
        TableColumn<Product, String> nameCol = new TableColumn<>("Product"); nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        TableColumn<Product, Integer> qtyCol = new TableColumn<>("Stock"); qtyCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        table.getColumns().addAll(nameCol, qtyCol);

        Task<List<Product>> task = new Task<>() { @Override protected List<Product> call() { return inventoryService.getAllProducts(); } };
        task.setOnSucceeded(e -> table.setItems(FXCollections.observableArrayList(task.getValue())));
        new Thread(task).start();

        view.getChildren().addAll(title, table);
        contentArea.getChildren().setAll(view);
    }

    private void showError(String msg) {
        Label errorLabel = new Label(msg);
        errorLabel.setTextFill(Color.web("#e94560"));
        contentArea.getChildren().setAll(errorLabel);
    }
}
