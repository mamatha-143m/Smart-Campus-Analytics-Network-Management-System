package com.smartcampus.controller;

import com.smartcampus.app.MainApp;
import com.smartcampus.model.User;
import com.smartcampus.service.AuthService;
import com.smartcampus.utils.AppLogger;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * LoginController - handles the login form interaction.
 * Validates credentials via AuthService and navigates to Dashboard on success.
 *
 * @author Smart Campus Team
 * @version 1.0
 */
public class LoginController implements Initializable {

    @FXML private ComboBox<String> roleCombo;
    @FXML private TextField        usernameField;
    @FXML private PasswordField    passwordField;
    @FXML private Label            errorLabel;
    @FXML private Button           loginBtn;

    private final AuthService authService = new AuthService();
    private static final AppLogger logger = AppLogger.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Populate role selector
        roleCombo.getItems().addAll("Admin", "Faculty", "Student");
        roleCombo.setValue("Admin");

        // Pre-fill demo credentials based on role selection
        roleCombo.setOnAction(e -> prefillDemo(roleCombo.getValue()));
        prefillDemo("Admin");

        // Allow Enter key on password field to trigger login
        passwordField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) handleLogin();
        });
        usernameField.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) passwordField.requestFocus();
        });

        // Clear error on any typing
        usernameField.textProperty().addListener((obs, o, n) -> clearError());
        passwordField.textProperty().addListener((obs, o, n) -> clearError());

        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    /** Prefills demo credentials when role is switched. */
    private void prefillDemo(String role) {
        switch (role) {
            case "Admin"   -> { usernameField.setText("admin");    passwordField.setText("admin123"); }
            case "Faculty" -> { usernameField.setText("dr.kumar"); passwordField.setText("faculty123"); }
            case "Student" -> { usernameField.setText("alice.s");  passwordField.setText("student123"); }
        }
        clearError();
    }

    /** Called when the Sign In button is pressed. */
    @FXML
    public void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        // Basic client-side validation
        if (username.isEmpty()) {
            showError("Please enter your username.");
            usernameField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            showError("Please enter your password.");
            passwordField.requestFocus();
            return;
        }

        // Disable button during auth
        loginBtn.setDisable(true);
        loginBtn.setText("Signing in...");

        // Authenticate on a background thread to avoid freezing UI
        new Thread(() -> {
            User user = authService.authenticate(username, password);
            javafx.application.Platform.runLater(() -> {
                loginBtn.setDisable(false);
                loginBtn.setText("Sign In");

                if (user != null) {
                    logger.info("LOGIN", "Successful login: " + username);
                    MainApp.showDashboard();
                } else {
                    showError("Invalid username or password.\nPlease check your credentials.");
                    passwordField.clear();
                    passwordField.requestFocus();
                    logger.warn("LOGIN", "Failed login attempt: " + username);
                }
            });
        }).start();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void clearError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
