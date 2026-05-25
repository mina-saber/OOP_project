package com.pos.socket;

import javafx.application.Platform;
import java.io.*;
import java.net.*;
import java.util.function.Consumer;

/**
 * Socket client that runs on the Cashier side.
 * Connects to the Admin server on localhost:9090.
 * Sends sale data and receives product updates.
 */
public class CashierClient {

    private static final String HOST = "localhost";
    private static final int PORT = 9090;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private boolean connected = false;

    // Callback for when a message is received from admin
    private Consumer<String> onMessageReceived;

    /**
     * Connect to the admin server and start listening.
     */
    public void connect(Consumer<String> messageHandler) {
        this.onMessageReceived = messageHandler;

        Thread connectThread = new Thread(() -> {
            try {
                socket = new Socket(HOST, PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                connected = true;
                System.out.println("Connected to admin server.");

                // Listen for messages from admin
                String message;
                while ((message = in.readLine()) != null) {
                    final String msg = message;
                    if (onMessageReceived != null) {
                        Platform.runLater(() -> onMessageReceived.accept(msg));
                    }
                }
            } catch (IOException e) {
                System.err.println("Cannot connect to admin server: " + e.getMessage());
                connected = false;
            }
        }, "CashierClient-Thread");

        connectThread.setDaemon(true);
        connectThread.start();
    }

    /**
     * Send a sale notification to the admin server.
     * Format: {"type":"NEW_SALE","cashierName":"...","totalAmount":...,"saleId":...}
     */
    public void sendSaleNotification(String cashierName, double totalAmount, int saleId) {
        if (connected && out != null) {
            String json = String.format(
                "{\"type\":\"NEW_SALE\",\"cashierName\":\"%s\",\"totalAmount\":%.2f,\"saleId\":%d}",
                cashierName, totalAmount, saleId
            );
            out.println(json);
            System.out.println("Sale notification sent: " + json);
        } else {
            System.err.println("Not connected to admin server. Sale notification not sent.");
        }
    }

    /**
     * Send a generic message to the admin server.
     */
    public void sendMessage(String message) {
        if (connected && out != null) {
            out.println(message);
        }
    }

    /**
     * Check if connected to the admin server.
     */
    public boolean isConnected() {
        return connected;
    }

    /**
     * Disconnect from the admin server.
     */
    public void disconnect() {
        connected = false;
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Error disconnecting: " + e.getMessage());
        }
        System.out.println("Disconnected from admin server.");
    }
}
