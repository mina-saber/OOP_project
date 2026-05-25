package com.pos.socket;

import javafx.application.Platform;
import java.io.*;
import java.net.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Socket server that runs on the Admin side.
 * Listens on port 9090 for cashier connections.
 * Receives sale notifications as JSON strings.
 */
public class AdminServer {

    private static final int PORT = 9090;
    private ServerSocket serverSocket;
    private boolean running = false;
    private final CopyOnWriteArrayList<PrintWriter> clientWriters = new CopyOnWriteArrayList<>();

    // Callback for when a message is received from a cashier
    private Consumer<String> onMessageReceived;

    /**
     * Start the server in a background thread.
     */
    public void start(Consumer<String> messageHandler) {
        this.onMessageReceived = messageHandler;
        running = true;

        Thread serverThread = new Thread(() -> {
            try {
                serverSocket = new ServerSocket(PORT);
                System.out.println("Admin server started on port " + PORT);

                while (running) {
                    try {
                        // Wait for a cashier to connect
                        Socket clientSocket = serverSocket.accept();
                        System.out.println("Cashier connected: " + clientSocket.getInetAddress());

                        // Handle each client in a separate thread
                        handleClient(clientSocket);
                    } catch (SocketException e) {
                        // Server socket was closed (shutdown)
                        if (!running) break;
                    }
                }
            } catch (IOException e) {
                System.err.println("Admin server error: " + e.getMessage());
            }
        }, "AdminServer-Thread");

        serverThread.setDaemon(true);
        serverThread.start();
    }

    /**
     * Handle a single cashier client connection.
     */
    private void handleClient(Socket clientSocket) {
        Thread clientThread = new Thread(() -> {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true);
                clientWriters.add(out);

                String message;
                while ((message = in.readLine()) != null) {
                    System.out.println("Received from cashier: " + message);
                    // Notify the admin UI on the JavaFX thread
                    final String msg = message;
                    if (onMessageReceived != null) {
                        Platform.runLater(() -> onMessageReceived.accept(msg));
                    }
                }
            } catch (IOException e) {
                System.err.println("Client disconnected: " + e.getMessage());
            } finally {
                try { clientSocket.close(); } catch (IOException ignored) {}
            }
        }, "ClientHandler-Thread");

        clientThread.setDaemon(true);
        clientThread.start();
    }

    /**
     * Broadcast a message to all connected cashier clients.
     * Used for sending product updates to cashiers.
     */
    public void broadcast(String message) {
        for (PrintWriter writer : clientWriters) {
            writer.println(message);
        }
    }

    /**
     * Stop the server.
     */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error stopping server: " + e.getMessage());
        }
        clientWriters.clear();
        System.out.println("Admin server stopped.");
    }
}
