package com.pos.controller;

import com.pos.model.Product;
import com.pos.model.Sale;
import com.pos.service.GeminiService;
import com.pos.service.InventoryService;
import com.pos.service.ReportService;
import com.pos.service.SaleService;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Controller for the Smart Business Assistant (Gemini AI).
 */
public class AIAssistantController {

    @FXML private ScrollPane chatScroll;
    @FXML private VBox chatArea;
    @FXML private TextField messageInput;
    @FXML private HBox loadingBox;

    private final GeminiService geminiService = new GeminiService();
    private final SaleService saleService = new SaleService();
    private final InventoryService inventoryService = new InventoryService();
    private final ReportService reportService = new ReportService();

    @FXML
    public void initialize() {
        // Auto-scroll down when new messages are added
        chatArea.heightProperty().addListener((observable, oldValue, newValue) -> chatScroll.setVvalue(1.0));
        
        // Add initial greeting
        addMessage("مرحباً بك في المساعد الذكي لمتجر الملابس! كيف يمكنني مساعدتك اليوم؟ يمكنك سؤالي عن المبيعات، المخزون، أو إنشاء التقارير.", false);
    }

    @FXML
    private void handleCommandSalesToday() {
        processUserMessage("حلل مبيعات اليوم");
    }

    @FXML
    private void handleCommandLowStock() {
        processUserMessage("ما هي المنتجات التي قاربت على النفاد؟");
    }

    @FXML
    private void handleCommandRevenue() {
        processUserMessage("كم الإيراد اليوم؟");
    }

    @FXML
    private void handleCommandTopCashier() {
        processUserMessage("من هو أفضل كاشير؟");
    }

    @FXML
    private void handleCommandMonthlyReport() {
        processUserMessage("اعمل تقرير مبيعات الشهر");
    }

    @FXML
    private void handleSendMessage() {
        String msg = messageInput.getText().trim();
        if (msg.isEmpty()) return;
        messageInput.clear();
        processUserMessage(msg);
    }

    private void processUserMessage(String message) {
        addMessage(message, true);
        showLoading(true);

        Task<String> aiTask = new Task<>() {
            @Override
            protected String call() {
                try {
                    String lowerMsg = message.toLowerCase();

                    // 1. Sales Today Analysis
                    if (lowerMsg.contains("مبيعات") || lowerMsg.contains("sales today") || lowerMsg.contains("sales")) {
                        double revenue = saleService.getTodayRevenue();
                        int count = saleService.getTodaySalesCount();
                        List<Map<String, Object>> top = reportService.getTopProducts(java.time.LocalDate.now().minusDays(30), java.time.LocalDate.now(), 5);
                        
                        // Try Gemini first
                        String context = "Today's Revenue: " + revenue + " EGP, Sales Count: " + count + ", Top Products: " + top;
                        String aiResponse = geminiService.generateContent(
                            "أنت مساعد مدير متجر ملابس. حلل مبيعات اليوم بناءً على البيانات:\n" + context + "\nاكتب تحليلاً قصيراً بالعربية.");
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        // Fallback: Smart local response
                        StringBuilder sb = new StringBuilder();
                        sb.append("📊 تقرير مبيعات اليوم\n");
                        sb.append("━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("💰 إجمالي الإيرادات: ").append(String.format("%.2f", revenue)).append(" EGP\n");
                        sb.append("🛒 عدد عمليات البيع: ").append(count).append("\n\n");
                        if (!top.isEmpty()) {
                            sb.append("🏆 أعلى المنتجات مبيعاً:\n");
                            for (int i = 0; i < top.size(); i++) {
                                Map<String, Object> p = top.get(i);
                                sb.append("  ").append(i + 1).append(". ").append(p.get("name"))
                                  .append(" - ").append(p.get("totalSold")).append(" sold\n");
                            }
                        }
                        return sb.toString();
                    }
                    // 2. Low Stock
                    else if (lowerMsg.contains("ناقصة") || lowerMsg.contains("نفاد") || lowerMsg.contains("low stock") || lowerMsg.contains("مخزون")) {
                        List<Product> lowStock = inventoryService.getLowStockProducts();
                        
                        String context = "Low Stock: " + lowStock;
                        String aiResponse = geminiService.generateContent(
                            "اكتب تنبيهاً إدارياً بالعربية عن المنتجات الناقصة:\n" + context);
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        StringBuilder sb = new StringBuilder();
                        sb.append("⚠️ تنبيه المخزون\n");
                        sb.append("━━━━━━━━━━━━━━━━━━━━\n");
                        if (lowStock.isEmpty()) {
                            sb.append("✅ جميع المنتجات متوفرة بكميات كافية!");
                        } else {
                            sb.append("المنتجات التالية تحتاج إعادة طلب:\n\n");
                            for (Product p : lowStock) {
                                sb.append("🔴 ").append(p.getName()).append("\n")
                                  .append("     Stock: ").append(p.getQuantity())
                                  .append(" | Min: ").append(p.getMinQuantity()).append("\n");
                            }
                            sb.append("\n📋 يُنصح بطلب كميات جديدة فوراً.");
                        }
                        return sb.toString();
                    }
                    // 3. Daily Revenue
                    else if (lowerMsg.contains("الإيراد") || lowerMsg.contains("revenue") || lowerMsg.contains("ايراد")) {
                        double revenue = saleService.getTodayRevenue();
                        
                        String aiResponse = geminiService.generateContent(
                            "أخبر المدير أن إيراد اليوم هو " + revenue + " EGP بطريقة مختصرة بالعربية.");
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        return "💰 إيرادات اليوم\n━━━━━━━━━━━━━━━━━━━━\n" +
                               "إجمالي الإيرادات: " + String.format("%.2f", revenue) + " EGP\n" +
                               "عدد المبيعات: " + saleService.getTodaySalesCount();
                    }
                    // 4. Smart Product Search
                    else if (lowerMsg.contains("هاتلي") || lowerMsg.contains("search") || lowerMsg.contains("ابحث") || lowerMsg.contains("عاوز")) {
                        List<Product> allProducts = inventoryService.getAllProducts();
                        
                        String aiResponse = geminiService.generateContent(
                            "ابحث في المنتجات التالية عن طلب المستخدم: \"" + message + "\"\nالمنتجات: " + allProducts);
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        // Fallback: local keyword search
                        String[] words = lowerMsg.split("\\s+");
                        StringBuilder sb = new StringBuilder("🔍 نتائج البحث:\n━━━━━━━━━━━━━━━━━━━━\n");
                        int found = 0;
                        for (Product p : allProducts) {
                            String pInfo = (p.getName() + " " + p.getColor() + " " + p.getSize() + " " + p.getCategoryName() + " " + p.getBrandName()).toLowerCase();
                            for (String w : words) {
                                if (w.length() > 2 && pInfo.contains(w)) {
                                    sb.append("• ").append(p.getName())
                                      .append(" | اللون: ").append(p.getColor() != null ? p.getColor() : "-")
                                      .append(" | المقاس: ").append(p.getSize() != null ? p.getSize() : "-")
                                      .append(" | السعر: ").append(String.format("%.2f", p.getPrice())).append(" EGP")
                                      .append(" | المتاح: ").append(p.getQuantity()).append("\n");
                                    found++;
                                    break;
                                }
                            }
                        }
                        if (found == 0) sb.append("لم يتم العثور على منتجات مطابقة.");
                        return sb.toString();
                    }
                    // 5. Monthly Report
                    else if (lowerMsg.contains("تقرير") || lowerMsg.contains("report")) {
                        Map<String, Double> monthlySales = reportService.getDailySales(java.time.LocalDate.now().minusDays(30), java.time.LocalDate.now());
                        double totalMonthRev = 0;
                        for (Double rev : monthlySales.values()) totalMonthRev += rev;
                        
                        String aiResponse = geminiService.generateContent(
                            "اكتب ملخص تقرير مبيعات شهري. البيانات: " + monthlySales + " الإجمالي: " + totalMonthRev + " EGP");
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        StringBuilder sb = new StringBuilder();
                        sb.append("📋 تقرير المبيعات الشهري\n");
                        sb.append("━━━━━━━━━━━━━━━━━━━━\n");
                        sb.append("💰 إجمالي الإيرادات: ").append(String.format("%.2f", totalMonthRev)).append(" EGP\n");
                        sb.append("📅 عدد أيام البيع: ").append(monthlySales.size()).append("\n\n");
                        if (!monthlySales.isEmpty()) {
                            sb.append("📊 تفاصيل يومية:\n");
                            for (Map.Entry<String, Double> entry : monthlySales.entrySet()) {
                                sb.append("  ").append(entry.getKey()).append(": ")
                                  .append(String.format("%.2f", entry.getValue())).append(" EGP\n");
                            }
                        }
                        return sb.toString();
                    }
                    // 6. Employees Monitoring
                    else if (lowerMsg.contains("كاشير") || lowerMsg.contains("موظف") || lowerMsg.contains("cashier")) {
                        List<Map<String, Object>> performance = reportService.getCashierPerformance();
                        
                        String aiResponse = geminiService.generateContent(
                            "حلل أداء الكاشيرية بالعربية:\n" + performance);
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        StringBuilder sb = new StringBuilder();
                        sb.append("👥 أداء الموظفين\n");
                        sb.append("━━━━━━━━━━━━━━━━━━━━\n");
                        if (performance.isEmpty()) {
                            sb.append("لا توجد بيانات مبيعات حالياً.");
                        } else {
                            for (int i = 0; i < performance.size(); i++) {
                                Map<String, Object> c = performance.get(i);
                                String medal = i == 0 ? "🥇" : i == 1 ? "🥈" : i == 2 ? "🥉" : "  " + (i+1) + ".";
                                sb.append(medal).append(" ").append(c.get("cashierName")).append("\n")
                                  .append("     ").append(c.get("totalSales")).append(" sale(s)")  
                                  .append(" | ").append(String.format("%.2f", c.get("totalRevenue"))).append(" EGP\n\n");
                            }
                        }
                        return sb.toString();
                    }
                    // 7. Product Description (Marketing)
                    else if (lowerMsg.contains("وصف") || lowerMsg.contains("تسويق") || lowerMsg.contains("marketing") || lowerMsg.contains("description")) {
                        String aiResponse = geminiService.generateContent(
                            "أنت خبير تسويق لمتجر ملابس. اكتب وصفاً تسويقياً جذاباً بالعربية والإنجليزية للمنتج: " + message);
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        return "✍️ لتوليد وصف تسويقي احترافي، يحتاج النظام للاتصال بخدمة الذكاء الاصطناعي.\n" +
                               "حالياً الخدمة غير متاحة. يرجى المحاولة لاحقاً.";
                    }
                    // 8. General Question
                    else {
                        String aiResponse = geminiService.generateContent(
                            "أنت مساعد ذكي لمدير متجر ملابس. أجب باحترافية بالعربية على: " + message);
                        if (!isGeminiError(aiResponse)) return aiResponse;
                        
                        return "👋 مرحباً! يمكنني مساعدتك في:\n\n" +
                               "📊 تحليل المبيعات — اكتب: \"مبيعات اليوم\"\n" +
                               "⚠️ متابعة المخزون — اكتب: \"المنتجات الناقصة\"\n" +
                               "💰 الإيرادات — اكتب: \"كم الإيراد اليوم\"\n" +
                               "🔍 بحث المنتجات — اكتب: \"هاتلي هوديز سوداء\"\n" +
                               "📋 التقارير — اكتب: \"تقرير الشهر\"\n" +
                               "👥 أداء الموظفين — اكتب: \"أفضل كاشير\"";
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                    return "حدث خطأ أثناء معالجة طلبك.";
                }
            }
        };

        aiTask.setOnSucceeded(e -> {
            showLoading(false);
            addMessage(aiTask.getValue(), false);
        });

        aiTask.setOnFailed(e -> {
            showLoading(false);
            addMessage("فشل الاتصال بالمساعد الذكي.", false);
        });

        new Thread(aiTask).start();
    }

    private void addMessage(String text, boolean isUser) {
        Platform.runLater(() -> {
            if (isUser) {
                Label label = new Label(text);
                label.setWrapText(true);
                label.setMaxWidth(500);
                label.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-padding: 10 15; -fx-background-radius: 15 15 0 15; -fx-font-size: 13px;");
                HBox box = new HBox(label);
                box.setAlignment(Pos.CENTER_RIGHT);
                chatArea.getChildren().add(box);
            } else {
                // Use TextArea for AI responses to handle multiline text properly
                javafx.scene.control.TextArea ta = new javafx.scene.control.TextArea(text);
                ta.setWrapText(true);
                ta.setEditable(false);
                ta.setNodeOrientation(javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
                ta.setMaxWidth(650);
                ta.setPrefWidth(650);
                // Calculate height based on text lines
                int lineCount = text.split("\n").length;
                ta.setPrefRowCount(Math.max(3, Math.min(lineCount + 1, 20)));
                ta.setStyle("-fx-control-inner-background: #374151; -fx-text-fill: #e5e7eb; " +
                           "-fx-font-size: 13px; -fx-font-family: 'Segoe UI'; " +
                           "-fx-border-color: #4b5563; -fx-border-radius: 10; -fx-background-radius: 10; " +
                           "-fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
                HBox box = new HBox(ta);
                box.setAlignment(Pos.CENTER_LEFT);
                chatArea.getChildren().add(box);
            }
        });
    }

    private void showLoading(boolean show) {
        Platform.runLater(() -> {
            loadingBox.setVisible(show);
            loadingBox.setManaged(show);
        });
    }

    /** Returns true if the Gemini response indicates an error (quota, network, etc.) */
    private boolean isGeminiError(String response) {
        if (response == null) return true;
        return response.contains("تم تجاوز الحد المجاني") ||
               response.contains("لا يوجد اتصال") ||
               response.contains("لا يمكن الوصول") ||
               response.contains("حدث خطأ من سيرفر") ||
               response.contains("خطأ (كود");
    }
}
