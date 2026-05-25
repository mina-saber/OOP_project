package com.pos;

import com.pos.controller.SplashScreen;
import com.pos.util.DatabaseConnection;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Main application entry point.
 * Launches the Splash Screen, then transitions to the Login screen.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        // Show splash screen first
        SplashScreen splash = new SplashScreen();
        splash.show(primaryStage, () -> showLogin());
    }

    /**
     * Show the login screen after splash completes.
     */
    private void showLogin() {
        try {
            Stage loginStage = new Stage();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Scene scene = new Scene(loader.load());

            // Apply dark theme CSS
            scene.getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

            loginStage.setScene(scene);
            loginStage.setTitle("POS System - Login");
            loginStage.setResizable(true);
            loginStage.setWidth(1000);
            loginStage.setHeight(750);
            loginStage.centerOnScreen();

            // Close DB connection when app exits
            loginStage.setOnCloseRequest(e -> {
                DatabaseConnection.closeConnection();
                System.exit(0);
            });

            loginStage.show();
        } catch (Exception e) {
            System.err.println("Error loading login screen: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Main method - entry point of the application.
     */
    public static void main(String[] args) {
        launch(args);
    }
}
