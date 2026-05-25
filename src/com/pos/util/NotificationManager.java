package com.pos.util;

import com.pos.model.Notification;
import com.pos.repository.NotificationRepository;

/**
 * Utility for creating and sending notifications.
 */
public class NotificationManager {

    private static final NotificationRepository notifRepo = new NotificationRepository();

    /**
     * Send a notification to a specific user.
     */
    public static void sendNotification(int userId, String message, String type) {
        Notification notif = new Notification(userId, message, type);
        notifRepo.save(notif);
    }

    /**
     * Send a low stock alert notification.
     */
    public static void sendLowStockAlert(int userId, String productName, int currentQty) {
        String message = "Low stock alert: " + productName + " has only " + currentQty + " units left!";
        sendNotification(userId, message, "low_stock");
    }

    /**
     * Send a sale notification.
     */
    public static void sendSaleNotification(int userId, int saleId, double amount) {
        String message = "Sale #" + saleId + " completed for $" + String.format("%.2f", amount);
        sendNotification(userId, message, "sale");
    }

    /**
     * Send a refund notification.
     */
    public static void sendRefundNotification(int userId, int saleId, double amount) {
        String message = "Refund processed for Sale #" + saleId + " - $" + String.format("%.2f", amount);
        sendNotification(userId, message, "refund");
    }
}
