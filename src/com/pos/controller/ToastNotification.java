package com.pos.controller;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/**
 * Toast Notification - Built entirely in pure Java (no FXML).
 * Shows a small popup at the bottom-right corner that fades after 3 seconds.
 * Types: "success", "warning", "error"
 */
public class ToastNotification {

    /**
     * Show a toast notification with the given message and type.
     * @param message the message to display
     * @param type "success", "warning", or "error"
     */
    public static void show(String message, String type) {
        Stage toast = new Stage();
        toast.initStyle(StageStyle.TRANSPARENT);
        toast.setAlwaysOnTop(true);

        // Icon based on type
        String icon;
        String borderColor;
        switch (type) {
            case "success":
                icon = "✓";
                borderColor = "#00d4aa";
                break;
            case "warning":
                icon = "⚠";
                borderColor = "#f5a623";
                break;
            case "error":
                icon = "✗";
                borderColor = "#e94560";
                break;
            default:
                icon = "ℹ";
                borderColor = "#0f3460";
        }

        // Icon label
        Label iconLabel = new Label(icon);
        iconLabel.setFont(Font.font("Segoe UI", 18));
        iconLabel.setTextFill(Color.web(borderColor));

        // Message label
        Label msgLabel = new Label(message);
        msgLabel.setFont(Font.font("Segoe UI", 14));
        msgLabel.setTextFill(Color.WHITE);

        // Container
        HBox container = new HBox(12, iconLabel, msgLabel);
        container.setAlignment(Pos.CENTER_LEFT);
        container.setStyle(
            "-fx-background-color: #0f3460;" +
            "-fx-background-radius: 10;" +
            "-fx-padding: 15 25;" +
            "-fx-border-color: " + borderColor + ";" +
            "-fx-border-width: 0 0 0 4;" +
            "-fx-border-radius: 10;" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 15, 0, 0, 3);"
        );

        Scene scene = new Scene(container);
        scene.setFill(Color.TRANSPARENT);
        toast.setScene(scene);

        // Position at bottom-right of screen
        var screenBounds = Screen.getPrimary().getVisualBounds();
        toast.setX(screenBounds.getMaxX() - 420);
        toast.setY(screenBounds.getMaxY() - 100);

        toast.show();

        // Fade in
        FadeTransition fadeIn = new FadeTransition(Duration.millis(300), container);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        // Wait 3 seconds, then fade out and close
        PauseTransition pause = new PauseTransition(Duration.seconds(3));
        pause.setOnFinished(e -> {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(500), container);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(ev -> toast.close());
            fadeOut.play();
        });
        pause.play();
    }
}
