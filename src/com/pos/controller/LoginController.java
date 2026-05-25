package com.pos.controller;

import com.pos.model.User;
import com.pos.service.AuthService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * Controller for the Login screen.
 */
public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;
    @FXML private ToggleGroup roleToggleGroup;
    @FXML private ToggleButton toggleCashier;
    @FXML private ToggleButton toggleAdmin;

    private final AuthService authService = new AuthService();

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter credentials.");
            return;
        }

        // Determine expected role based on toggle selection
        String expectedRole = toggleAdmin.isSelected() ? "admin" : "cashier";

        loginButton.setDisable(true);
        loginButton.setText("Signing in...");
        errorLabel.setVisible(false);

        Task<User> loginTask = new Task<>() {
            @Override
            protected User call() { return authService.login(username, password); }
        };

        loginTask.setOnSucceeded(e -> {
            User user = loginTask.getValue();
            if (user != null) {
                if (!user.getRole().equalsIgnoreCase(expectedRole)) {
                    showError("Access Denied. Invalid Role.");
                    loginButton.setDisable(false);
                    loginButton.setText("Sign In");
                } else {
                    navigateToDashboard(user);
                }
            } else {
                showError("Invalid username or password.");
                loginButton.setDisable(false);
                loginButton.setText("Sign In");
            }
        });

        loginTask.setOnFailed(e -> {
            showError("Connection error. Please try again.");
            loginButton.setDisable(false);
            loginButton.setText("Sign In");
        });

        Thread loginThread = new Thread(loginTask);
        loginThread.setDaemon(true);
        loginThread.start();
    }

    private void navigateToDashboard(User user) {
        try {
            String fxmlFile = "/fxml/" + user.getDashboard() + ".fxml";
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("ASKAR - " + user.getFullName());
            stage.setMaximized(true);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            loginButton.setDisable(false);
            loginButton.setText("Sign In");
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }
}
