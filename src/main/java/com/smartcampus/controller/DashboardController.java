package com.smartcampus.controller;

import com.smartcampus.app.MainApp;
import com.smartcampus.service.AlertService;
import com.smartcampus.service.StudentService;
import com.smartcampus.utils.AppLogger;
import com.smartcampus.utils.SessionManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

/**
 * DashboardController - manages the main layout shell.
 * Dynamically loads content panes into the center StackPane.
 *
 * @author Smart Campus Team
 */
public class DashboardController implements Initializable {

    @FXML private Label     userNameLabel;
    @FXML private Label     userRoleLabel;
    @FXML private Label     alertCountLabel;
    @FXML private Label     dbStatusLabel;
    @FXML private Label     systemTimeLabel;
    @FXML private Label     statusLabel;
    @FXML private StackPane contentArea;

    // Nav buttons for active-state management
    @FXML private Button btnDashboard;
    @FXML private Button btnStudents;
    @FXML private Button btnAttendance;
    @FXML private Button btnAnalytics;
    @FXML private Button btnNetwork;
    @FXML private Button btnPredictions;
    @FXML private Button btnReports;

    private final AlertService   alertService   = new AlertService();
    private final StudentService studentService = new StudentService();
    private static final AppLogger logger = AppLogger.getInstance();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Button currentActiveBtn;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Set user info in topbar
        SessionManager session = SessionManager.getInstance();
        if (session.isLoggedIn()) {
            userNameLabel.setText(session.getCurrentUser().getFullName());
            userRoleLabel.setText(session.getRoleDisplayName());
        }

        // Clock
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(1), e ->
                systemTimeLabel.setText(LocalDateTime.now().format(TIME_FMT))));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();

        // Alert count refresh every 30s
        refreshAlertCount();
        Timeline alertRefresh = new Timeline(new KeyFrame(Duration.seconds(30), e -> refreshAlertCount()));
        alertRefresh.setCycleCount(Animation.INDEFINITE);
        alertRefresh.play();

        // Restrict nav based on role
        applyRoleRestrictions();

        // Load home dashboard by default
        currentActiveBtn = btnDashboard;
        setActiveNav(btnDashboard);
        loadContent("/fxml/HomeView.fxml", "Dashboard");
    }

    // ----------------------------------------------------------------
    // NAV HANDLERS
    // ----------------------------------------------------------------

    @FXML public void showDashboardHome()  { setActiveNav(btnDashboard);   loadContent("/fxml/HomeView.fxml",        "Dashboard"); }
    @FXML public void showStudents()       { setActiveNav(btnStudents);     loadContent("/fxml/StudentView.fxml",     "Student Management"); }
    @FXML public void showAttendance()     { setActiveNav(btnAttendance);   loadContent("/fxml/AttendanceView.fxml",  "Attendance Management"); }
    @FXML public void showAnalytics()      { setActiveNav(btnAnalytics);    loadContent("/fxml/AnalyticsView.fxml",   "Analytics Dashboard"); }
    @FXML public void showNetwork()        { setActiveNav(btnNetwork);      loadContent("/fxml/NetworkView.fxml",     "Network Monitor"); }
    @FXML public void showPredictions()    { setActiveNav(btnPredictions);  loadContent("/fxml/PredictionView.fxml",  "Predictions & Alerts"); }
    @FXML public void showReports()        { setActiveNav(btnReports);      loadContent("/fxml/ReportView.fxml",      "Reports"); }

    @FXML
    public void handleLogout() {
        new com.smartcampus.service.AuthService().logout();
        logger.info("DASHBOARD", "User logged out.");
        MainApp.showLoginScreen();
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    /**
     * Loads an FXML file into the center content area.
     */
    public void loadContent(String fxmlPath, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node content = loader.load();
            contentArea.getChildren().setAll(content);
            statusLabel.setText(title);
            logger.info("DASHBOARD", "Loaded view: " + fxmlPath);
        } catch (IOException e) {
            logger.error("DASHBOARD", "Failed to load view [" + fxmlPath + "]: " + e.getMessage(), e);
            statusLabel.setText("Error loading " + title);
        }
    }

    private void refreshAlertCount() {
        int count = alertService.getUnresolvedAlertCount();
        alertCountLabel.setText(String.valueOf(count));
        alertCountLabel.setStyle(count > 0
                ? "-fx-background-color:#e53935; -fx-text-fill:white; -fx-background-radius:10; -fx-padding:1 6;"
                : "-fx-background-color:#43a047; -fx-text-fill:white; -fx-background-radius:10; -fx-padding:1 6;");
    }

    private void setActiveNav(Button btn) {
        if (currentActiveBtn != null) {
            currentActiveBtn.getStyleClass().remove("nav-btn-active");
        }
        btn.getStyleClass().add("nav-btn-active");
        currentActiveBtn = btn;
    }

    private void applyRoleRestrictions() {
        SessionManager s = SessionManager.getInstance();
        if (s.isStudent()) {
            // Students can only see their own attendance and analytics
            btnStudents.setDisable(true);
            btnNetwork.setDisable(true);
            btnReports.setDisable(true);
        } else if (s.isFaculty()) {
            // Faculty cannot access network module
            btnNetwork.setDisable(false);
            btnReports.setDisable(false);
        }
    }
}
