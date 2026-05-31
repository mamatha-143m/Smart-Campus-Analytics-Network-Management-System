package com.smartcampus.app;

import com.smartcampus.database.DatabaseSeeder;
import com.smartcampus.utils.AppLogger;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

/**
 * MainApp - JavaFX Application entry point.
 * Manages primary stage and scene transitions.
 *
 * @author Smart Campus Team
 * @version 1.0
 */
public class MainApp extends Application {

    private static Stage primaryStage;
    private static final AppLogger logger = AppLogger.getInstance();

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        primaryStage.setTitle("Smart Campus Analytics & Network Management System");
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(620);

        // Seed database with initial data
        try {
            logger.info("APP", "Initializing database...");
            DatabaseSeeder seeder = new DatabaseSeeder();
            seeder.seedAll();
            logger.info("APP", "Database ready.");
        } catch (Exception e) {
            logger.error("APP", "Database init failed: " + e.getMessage(), e);
            showErrorAlert("Database Error",
                    "Could not connect to MySQL.\n\n" +
                    "Please ensure:\n" +
                    "1. MySQL is running\n" +
                    "2. Database 'smart_campus' exists\n" +
                    "3. Credentials in src/main/resources/db.properties are correct\n\n" +
                    "Error: " + e.getMessage());
            // Still try to show login screen
        }

        showLoginScreen();
    }

    /** Loads and displays the Login screen. */
    public static void showLoginScreen() {
        try {
            loadScene("/fxml/LoginView.fxml", 700, 480, false);
            primaryStage.setResizable(false);
            primaryStage.show();
        } catch (Exception e) {
            logger.error("APP", "Cannot load login screen: " + e.getMessage(), e);
        }
    }

    /** Loads and displays the main Dashboard. */
    public static void showDashboard() {
        try {
            loadScene("/fxml/DashboardView.fxml", 1200, 750, true);
            primaryStage.setResizable(true);
            primaryStage.centerOnScreen();
        } catch (Exception e) {
            logger.error("APP", "Cannot load dashboard: " + e.getMessage(), e);
        }
    }

    /**
     * Generic scene loader.
     *
     * @param fxmlPath   classpath path to FXML file
     * @param width      preferred width
     * @param height     preferred height
     * @param maximized  whether to maximize window
     */
    public static void loadScene(String fxmlPath, double width, double height, boolean maximized) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource(fxmlPath));
            Parent root = loader.load();
            Scene scene = new Scene(root, width, height);

            // Load global stylesheet
            String css = Objects.requireNonNull(
                    MainApp.class.getResource("/css/styles.css")).toExternalForm();
            scene.getStylesheets().add(css);

            primaryStage.setScene(scene);
            if (maximized) primaryStage.setMaximized(true);
        } catch (IOException e) {
            logger.error("APP", "loadScene error [" + fxmlPath + "]: " + e.getMessage(), e);
            throw new RuntimeException("Failed to load: " + fxmlPath, e);
        }
    }

    public static Stage getPrimaryStage() { return primaryStage; }

    private static void showErrorAlert(String title, String message) {
        javafx.application.Platform.runLater(() -> {
            javafx.scene.control.Alert alert =
                    new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    @Override
public void stop() {
    logger.info("APP", "Application shutting down.");
    try {
        com.smartcampus.database.DatabaseConnection.getInstance().closeConnection();
    } catch (Exception e) {
        // ignore on shutdown
    }
    AppLogger.getInstance().close();
}
    public static void main(String[] args) {
        launch(args);
    }
}
