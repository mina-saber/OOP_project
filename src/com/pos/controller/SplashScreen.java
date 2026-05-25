package com.pos.controller;

import com.pos.util.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * Splash Screen - Built entirely in pure Java (no FXML).
 * Shows app name, loading progress, and transitions to Login.
 */
public class SplashScreen {

    private Stage stage;
    private ProgressBar progressBar;
    private Label statusLabel;
    private Runnable onFinished; // Called when loading completes

    /**
     * Create and show the splash screen.
     * @param primaryStage the primary stage
     * @param onFinished callback when loading is done
     */
    public void show(Stage primaryStage, Runnable onFinished) {
        this.stage = primaryStage;
        this.onFinished = onFinished;

        // --- Build the UI in pure Java ---

        // App title
        Label titleLabel = new Label("ASKAR");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 48));
        titleLabel.setTextFill(Color.WHITE);
        titleLabel.setEffect(new DropShadow(20, Color.web("#10b981", 0.3)));

        // Subtitle
        Label subtitleLabel = new Label("Clothing Chain Management");
        subtitleLabel.setFont(Font.font("Segoe UI", FontWeight.NORMAL, 16));
        subtitleLabel.setTextFill(Color.web("#a0a0b0"));

        // Progress bar
        progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(350);
        progressBar.setPrefHeight(8);
        progressBar.setStyle(
            "-fx-accent: #10b981; " +
            "-fx-control-inner-background: #1f2937;"
        );

        // Status label
        statusLabel = new Label("Initializing...");
        statusLabel.setFont(Font.font("Segoe UI", 13));
        statusLabel.setTextFill(Color.web("#a0a0b0"));

        // Version label
        Label versionLabel = new Label("v1.0 | Advanced Programming 2026");
        versionLabel.setFont(Font.font("Segoe UI", 11));
        versionLabel.setTextFill(Color.web("#555570"));

        // Layout container
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #111827; -fx-padding: 60;");
        root.getChildren().addAll(titleLabel, subtitleLabel, progressBar, statusLabel, versionLabel);

        // Scene
        Scene scene = new Scene(root, 550, 380);
        stage.setScene(scene);
        stage.setTitle("ASKAR System");
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setResizable(false);
        stage.centerOnScreen();
        stage.show();

        // Start loading in background
        startLoading();
    }

    /**
     * Background loading task - connects to DB and loads initial data.
     */
    private void startLoading() {
        Task<Void> loadTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                // Step 1: Connect to database
                updateMessage("Connecting to database...");
                updateProgress(1, 5);
                Thread.sleep(500);

                try {
                    DatabaseConnection.getConnection();
                } catch (Exception e) {
                    updateMessage("Database connection failed!");
                    Thread.sleep(1500);
                    throw e;
                }

                // Step 2: Loading configuration
                updateMessage("Loading configuration...");
                updateProgress(2, 5);
                Thread.sleep(400);

                // Step 3: Loading products
                updateMessage("Loading products...");
                updateProgress(3, 5);
                Thread.sleep(400);

                // Step 4: Loading user data
                updateMessage("Loading user data...");
                updateProgress(4, 5);
                Thread.sleep(400);

                // Step 5: Ready
                updateMessage("Ready!");
                updateProgress(5, 5);
                Thread.sleep(300);

                return null;
            }
        };

        // Bind progress bar and status label to the task
        progressBar.progressProperty().bind(loadTask.progressProperty());
        statusLabel.textProperty().bind(loadTask.messageProperty());

        // When loading finishes, fade out and transition to login
        loadTask.setOnSucceeded(e -> transitionToLogin());

        // If loading fails, show error
        loadTask.setOnFailed(e -> {
            statusLabel.textProperty().unbind();
            statusLabel.setText("Error: Could not connect to database.");
            statusLabel.setTextFill(Color.web("#e94560"));
        });

        // Run in background thread
        Thread loadThread = new Thread(loadTask, "SplashLoader-Thread");
        loadThread.setDaemon(true);
        loadThread.start();
    }

    /**
     * Fade out splash and call the onFinished callback.
     */
    private void transitionToLogin() {
        FadeTransition fade = new FadeTransition(Duration.millis(600), stage.getScene().getRoot());
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setOnFinished(e -> {
            stage.close();
            if (onFinished != null) {
                Platform.runLater(onFinished);
            }
        });
        fade.play();
    }
}
