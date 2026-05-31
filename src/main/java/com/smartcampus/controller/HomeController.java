package com.smartcampus.controller;

import com.smartcampus.analytics.ChartGenerator;
import com.smartcampus.model.Alert;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.service.AlertService;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.NetworkService;
import com.smartcampus.service.StudentService;
import com.smartcampus.utils.AppLogger;
import com.smartcampus.utils.SessionManager;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.StackPane;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

import javax.swing.SwingUtilities;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * HomeController - populates KPI cards, mini-charts, and recent alerts table.
 *
 * @author Smart Campus Team
 */
public class HomeController implements Initializable {

    @FXML private Label      welcomeLabel;
    @FXML private Label      totalStudentsLabel;
    @FXML private Label      avgAttendanceLabel;
    @FXML private Label      alertCountLabel;
    @FXML private Label      networkUsersLabel;
    @FXML private StackPane  attendancePiePane;
    @FXML private StackPane  deptPiePane;
    @FXML private StackPane  cgpaBarPane;

    @FXML private TableView<Alert>              alertsTable;
    @FXML private TableColumn<Alert, String>    alertStudentCol;
    @FXML private TableColumn<Alert, String>    alertTypeCol;
    @FXML private TableColumn<Alert, String>    alertMessageCol;
    @FXML private TableColumn<Alert, String>    alertStatusCol;
    @FXML private TableColumn<Alert, String>    alertDateCol;

    private final StudentService    studentService    = new StudentService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final AlertService      alertService      = new AlertService();
    private final NetworkService    networkService    = new NetworkService();
    private final ChartGenerator    chartGen          = new ChartGenerator();
    private static final AppLogger  logger            = AppLogger.getInstance();
    private static final DateTimeFormatter DT_FMT     = DateTimeFormatter.ofPattern("dd-MMM HH:mm");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        String name = SessionManager.getInstance().isLoggedIn()
                ? SessionManager.getInstance().getCurrentUser().getFullName() : "User";
        welcomeLabel.setText("Welcome back, " + name + "! Here's your campus overview.");

        alertStudentCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        alertTypeCol   .setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().getAlertType().name().replace('_', ' ')));
        alertMessageCol.setCellValueFactory(new PropertyValueFactory<>("message"));
        alertStatusCol .setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().isResolved() ? "✔ Resolved" : "⚠ Active"));
        alertDateCol   .setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(
                d.getValue().getCreatedAt() != null ? d.getValue().getCreatedAt().format(DT_FMT) : "-"));

        alertsTable.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(Alert a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) { setStyle(""); return; }
                if (a.isResolved())
                    setStyle("-fx-background-color:#e8f5e9;");
                else if (a.getAlertType() == Alert.AlertType.CRITICAL_ATTENDANCE)
                    setStyle("-fx-background-color:#ffebee;");
                else
                    setStyle("-fx-background-color:#fff8e1;");
            }
        });

        new Thread(this::loadAllData).start();
    }

    private void loadAllData() {
        try {
            int totalStudents = studentService.getTotalStudentCount();
            List<AttendanceSummary> summaries = attendanceService.getAllAttendanceSummaries();
            double avgAtt = summaries.isEmpty() ? 0.0
                    : summaries.stream().mapToDouble(AttendanceSummary::getAttendancePercent).average().orElse(0.0);
            int alertCount = alertService.getUnresolvedAlertCount();
            int netUsers   = networkService.getActiveUsers();
            List<Alert> alerts = alertService.getAllAlerts();

            JFreeChart attPie  = chartGen.createAttendancePieChart();
            JFreeChart deptPie = chartGen.createStudentsByDeptPieChart();
            JFreeChart cgpaBar = chartGen.createCgpaBarChart();

            Platform.runLater(() -> {
                totalStudentsLabel.setText(String.valueOf(totalStudents));
                avgAttendanceLabel.setText(String.format("%.1f%%", avgAtt));
                alertCountLabel   .setText(String.valueOf(alertCount));
                networkUsersLabel .setText(String.valueOf(netUsers));

                embedChart(attendancePiePane, attPie);
                embedChart(deptPiePane,       deptPie);
                embedChart(cgpaBarPane,       cgpaBar);

                alertsTable.setItems(FXCollections.observableArrayList(alerts));
            });
        } catch (Exception e) {
            logger.error("HOME", "loadAllData error: " + e.getMessage(), e);
        }
    }

    private void embedChart(StackPane pane, JFreeChart chart) {
        SwingNode swingNode = new SwingNode();
        SwingUtilities.invokeLater(() -> {
            ChartPanel cp = new ChartPanel(chart);
            cp.setMouseWheelEnabled(true);
            swingNode.setContent(cp);
        });
        pane.getChildren().setAll(swingNode);
    }

    @FXML
    public void runPrediction() {
        new Thread(() -> {
            int newAlerts = alertService.runPredictionEngine();
            List<Alert> alerts = alertService.getAllAlerts();
            Platform.runLater(() -> {
                alertsTable.setItems(FXCollections.observableArrayList(alerts));
                alertCountLabel.setText(String.valueOf(alertService.getUnresolvedAlertCount()));
                javafx.scene.control.Alert dlg = new javafx.scene.control.Alert(
                        javafx.scene.control.Alert.AlertType.INFORMATION);
                dlg.setTitle("Prediction Engine");
                dlg.setHeaderText(null);
                dlg.setContentText("Generated " + newAlerts + " new alert(s).");
                dlg.showAndWait();
            });
        }).start();
    }

    @FXML
    public void resolveAllAlerts() {
        alertService.resolveAllAlerts();
        List<Alert> alerts = alertService.getAllAlerts();
        alertsTable.setItems(FXCollections.observableArrayList(alerts));
        alertCountLabel.setText("0");
    }
}
