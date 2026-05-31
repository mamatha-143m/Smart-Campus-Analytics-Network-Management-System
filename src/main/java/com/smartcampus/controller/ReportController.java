package com.smartcampus.controller;

import com.smartcampus.model.Alert;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.Student;
import com.smartcampus.service.AlertService;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.ReportService;
import com.smartcampus.service.StudentService;
import com.smartcampus.utils.AppLogger;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * ReportController - handles all report export operations.
 *
 * @author Smart Campus Team
 */
public class ReportController implements Initializable {

    @FXML private ListView<String> reportsList;
    @FXML private Label            statusLabel;

    private final StudentService    studentService    = new StudentService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final AlertService      alertService      = new AlertService();
    private final ReportService     reportService     = new ReportService();
    private static final AppLogger  logger            = AppLogger.getInstance();
    private static final DateTimeFormatter DT         = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        refreshReportsList();
    }

    @FXML
    public void exportStudentPDF() {
        setStatus("⌛ Generating Student PDF...");
        new Thread(() -> {
            List<Student> students = studentService.getAllStudents();
            String path = reportService.generateStudentReportPDF(students);
            Platform.runLater(() -> {
                if (path != null) { setStatus("✅ Student PDF saved: " + path); refreshReportsList(); }
                else               setStatus("❌ Failed to generate Student PDF.");
            });
        }).start();
    }

    @FXML
    public void exportStudentCSV() {
        setStatus("⌛ Exporting Student CSV...");
        new Thread(() -> {
            List<Student> students = studentService.getAllStudents();
            String path = reportService.exportStudentsCSV(students);
            Platform.runLater(() -> {
                if (path != null) { setStatus("✅ Student CSV saved: " + path); refreshReportsList(); }
                else               setStatus("❌ Failed to export Student CSV.");
            });
        }).start();
    }

    @FXML
    public void exportAttendancePDF() {
        setStatus("⌛ Generating Attendance PDF...");
        new Thread(() -> {
            List<AttendanceSummary> summaries = attendanceService.getAllAttendanceSummaries();
            String path = reportService.generateAttendanceReportPDF(summaries);
            Platform.runLater(() -> {
                if (path != null) { setStatus("✅ Attendance PDF saved: " + path); refreshReportsList(); }
                else               setStatus("❌ Failed to generate Attendance PDF.");
            });
        }).start();
    }

    @FXML
    public void exportAttendanceCSV() {
        setStatus("⌛ Exporting Attendance CSV...");
        new Thread(() -> {
            List<AttendanceSummary> summaries = attendanceService.getAllAttendanceSummaries();
            String path = reportService.exportAttendanceCSV(summaries);
            Platform.runLater(() -> {
                if (path != null) { setStatus("✅ Attendance CSV saved: " + path); refreshReportsList(); }
                else               setStatus("❌ Failed to export Attendance CSV.");
            });
        }).start();
    }

    @FXML
    public void exportAlertsPDF() {
        setStatus("⌛ Generating Alerts PDF...");
        new Thread(() -> {
            List<Alert> alerts = alertService.getAllAlerts();
            String path = reportService.generateAlertsReportPDF(alerts);
            Platform.runLater(() -> {
                if (path != null) { setStatus("✅ Alerts PDF saved: " + path); refreshReportsList(); }
                else               setStatus("❌ Failed to generate Alerts PDF.");
            });
        }).start();
    }

    @FXML
    public void runFullBackup() {
        setStatus("⌛ Running full backup...");
        new Thread(() -> {
            List<Student>          students  = studentService.getAllStudents();
            List<AttendanceSummary> att      = attendanceService.getAllAttendanceSummaries();
            List<Alert>            alerts    = alertService.getAllAlerts();

            String p1 = reportService.exportStudentsCSV(students);
            String p2 = reportService.exportAttendanceCSV(att);
            String p3 = reportService.generateAlertsReportPDF(alerts);

            Platform.runLater(() -> {
                setStatus("✅ Backup complete! Files saved in /reports folder. [" + LocalDateTime.now().format(DT) + "]");
                refreshReportsList();
            });
            logger.info("REPORT", "Full backup completed.");
        }).start();
    }

    @FXML
    public void openReportsFolder() {
        try {
            File folder = new File("reports");
            if (!folder.exists()) folder.mkdirs();
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder);
            } else {
                setStatus("Cannot open folder: Desktop not supported on this OS.");
            }
        } catch (IOException e) {
            setStatus("Error opening reports folder: " + e.getMessage());
        }
    }

    private void refreshReportsList() {
        reportsList.getItems().clear();
        try {
            Path reportsDir = Paths.get("reports");
            if (!Files.exists(reportsDir)) return;

            Files.list(reportsDir)
                 .filter(p -> p.toString().endsWith(".pdf") || p.toString().endsWith(".csv"))
                 .sorted((a, b) -> b.getFileName().toString().compareTo(a.getFileName().toString()))
                 .forEach(p -> {
                     try {
                         long sizeKb = Files.size(p) / 1024;
                         reportsList.getItems().add(
                                 "📄 " + p.getFileName() + "  (" + sizeKb + " KB)");
                     } catch (IOException e) {
                         reportsList.getItems().add("📄 " + p.getFileName());
                     }
                 });

            if (reportsList.getItems().isEmpty()) {
                reportsList.getItems().add("No reports generated yet. Click a button above to create one.");
            }
        } catch (IOException e) {
            logger.error("REPORT", "Error listing reports: " + e.getMessage());
        }
    }

    private void setStatus(String msg) {
        Platform.runLater(() -> statusLabel.setText(msg));
    }
}
