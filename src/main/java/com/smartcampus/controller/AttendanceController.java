package com.smartcampus.controller;

import com.smartcampus.model.Attendance;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.model.Student;
import com.smartcampus.model.Subject;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.StudentService;
import com.smartcampus.service.SubjectService;
import com.smartcampus.utils.AppLogger;
import com.smartcampus.utils.SessionManager;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.net.URL;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AttendanceController - handles marking and viewing attendance.
 * Supports both "by date" (mark mode) and "summary" view modes.
 *
 * @author Smart Campus Team
 */
public class AttendanceController implements Initializable {

    @FXML private ComboBox<Subject>  subjectCombo;
    @FXML private DatePicker         datePicker;
    @FXML private ComboBox<String>   viewModeCombo;

    @FXML private Label totalLabel;
    @FXML private Label presentLabel;
    @FXML private Label absentLabel;
    @FXML private Label lateLabel;
    @FXML private Label avgPctLabel;

    @FXML private TableView<Object>              attendanceTable;
    @FXML private TableColumn<Object, String>    colStudId;
    @FXML private TableColumn<Object, String>    colName;
    @FXML private TableColumn<Object, String>    colDate;
    @FXML private TableColumn<Object, String>    colSubject;
    @FXML private TableColumn<Object, Void>      colStatus;
    @FXML private TableColumn<Object, String>    colPct;

    private final SubjectService    subjectService    = new SubjectService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final StudentService    studentService    = new StudentService();
    private static final AppLogger  logger            = AppLogger.getInstance();

    // For mark mode: studentId -> ToggleGroup (Present/Absent/Late)
    private final Map<Integer, String> markMap = new LinkedHashMap<>();
    private List<Student> currentStudents = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        List<Subject> subjects = subjectService.getAllSubjects();
        subjectCombo.setItems(FXCollections.observableArrayList(subjects));
        subjectCombo.setConverter(new StringConverter<>() {
            public String toString(Subject s)   { return s == null ? "" : s.getSubjectCode() + " – " + s.getSubjectName(); }
            public Subject fromString(String s) { return null; }
        });
        if (!subjects.isEmpty()) subjectCombo.setValue(subjects.get(0));

        datePicker.setValue(LocalDate.now());

        viewModeCombo.setItems(FXCollections.observableArrayList("Mark Attendance (by date)", "View Summary (all)"));
        viewModeCombo.setValue("Mark Attendance (by date)");

        setupTableColumns();
    }

    private void setupTableColumns() {
        colStudId .setCellValueFactory(d -> {
            Object item = d.getValue();
            if (item instanceof Student s)          return new SimpleStringProperty(s.getStudentId());
            if (item instanceof AttendanceSummary a) return new SimpleStringProperty(a.getStudentCode());
            if (item instanceof Attendance a)        return new SimpleStringProperty(a.getStudentCode());
            return new SimpleStringProperty("");
        });
        colName.setCellValueFactory(d -> {
            Object item = d.getValue();
            if (item instanceof Student s)           return new SimpleStringProperty(s.getFullName());
            if (item instanceof AttendanceSummary a) return new SimpleStringProperty(a.getStudentName());
            if (item instanceof Attendance a)        return new SimpleStringProperty(a.getStudentName());
            return new SimpleStringProperty("");
        });
        colDate.setCellValueFactory(d -> {
            Object item = d.getValue();
            if (item instanceof Attendance a) return new SimpleStringProperty(a.getAttendanceDate().toString());
            return new SimpleStringProperty(datePicker.getValue() != null ? datePicker.getValue().toString() : "");
        });
        colSubject.setCellValueFactory(d -> {
            Object item = d.getValue();
            if (item instanceof Attendance a)        return new SimpleStringProperty(a.getSubjectName());
            if (item instanceof AttendanceSummary a) return new SimpleStringProperty(a.getSubjectName());
            Subject sub = subjectCombo.getValue();
            return new SimpleStringProperty(sub != null ? sub.getSubjectName() : "");
        });
        colPct.setCellValueFactory(d -> {
            Object item = d.getValue();
            if (item instanceof AttendanceSummary a) return new SimpleStringProperty(a.getFormattedPercent());
            if (item instanceof Student s) {
                // Get from markMap summary
                String status = markMap.getOrDefault(s.getId(), "PRESENT");
                return new SimpleStringProperty(status.equals("PRESENT") ? "✔" : "✘");
            }
            return new SimpleStringProperty("-");
        });

        // Status column – toggle buttons for Mark mode, plain label for Summary mode
        colStatus.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                Object item = getTableView().getItems().get(getIndex());

                if (item instanceof Student s) {
                    // Mark mode: Present / Absent / Late toggle
                    ToggleGroup tg = new ToggleGroup();
                    ToggleButton btnP = new ToggleButton("P");
                    ToggleButton btnA = new ToggleButton("A");
                    ToggleButton btnL = new ToggleButton("L");
                    btnP.setToggleGroup(tg); btnA.setToggleGroup(tg); btnL.setToggleGroup(tg);
                    styleToggle(btnP, "#2e7d32"); styleToggle(btnA, "#c62828"); styleToggle(btnL, "#e65100");

                    String cur = markMap.getOrDefault(s.getId(), "PRESENT");
                    if (cur.equals("PRESENT")) btnP.setSelected(true);
                    else if (cur.equals("ABSENT")) btnA.setSelected(true);
                    else btnL.setSelected(true);

                    tg.selectedToggleProperty().addListener((obs, ov, nv) -> {
                        if (nv == btnP) markMap.put(s.getId(), "PRESENT");
                        else if (nv == btnA) markMap.put(s.getId(), "ABSENT");
                        else if (nv == btnL) markMap.put(s.getId(), "LATE");
                        updateSummaryLabels();
                    });
                    HBox hb = new HBox(4, btnP, btnA, btnL);
                    setGraphic(hb);

                } else if (item instanceof AttendanceSummary a) {
                    Label lbl = new Label(a.getFormattedPercent());
                    lbl.setStyle("-fx-font-weight:bold; -fx-text-fill:" + riskColor(a.getRiskLevel()) + ";");
                    setGraphic(lbl);

                } else if (item instanceof Attendance a) {
                    Label lbl = new Label(a.getStatus().name());
                    lbl.setStyle("-fx-font-weight:bold; -fx-text-fill:" +
                            (a.getStatus() == Attendance.Status.PRESENT ? "#2e7d32"
                            : a.getStatus() == Attendance.Status.LATE ? "#e65100" : "#c62828") + ";");
                    setGraphic(lbl);
                } else {
                    setGraphic(null);
                }
            }
        });
    }

    @FXML
    public void loadAttendance() {
        Subject subject = subjectCombo.getValue();
        LocalDate date  = datePicker.getValue();
        if (subject == null) { showError("Select a subject first."); return; }

        String mode = viewModeCombo.getValue();
        attendanceTable.getItems().clear();
        markMap.clear();

        new Thread(() -> {
            if (mode.startsWith("Mark")) {
                // Load students for this subject's dept+sem
                currentStudents = studentService.getStudentsByDeptAndSem(
                        subject.getDepartmentId(), subject.getSemester());
                // Pre-load existing attendance for this date if any
                List<Attendance> existing = attendanceService.getAttendanceBySubjectAndDate(subject.getId(), date);
                Map<Integer, String> existingMap = new HashMap<>();
                for (Attendance a : existing) existingMap.put(a.getStudentId(), a.getStatus().name());

                for (Student s : currentStudents) {
                    markMap.put(s.getId(), existingMap.getOrDefault(s.getId(), "PRESENT"));
                }
                Platform.runLater(() -> {
                    attendanceTable.setItems(FXCollections.observableList(new ArrayList<>(currentStudents)));
                    updateSummaryLabels();
                });

            } else {
                // Summary view
                List<AttendanceSummary> summaries = attendanceService.getAttendanceSummaryBySubject(subject.getId());
                Platform.runLater(() -> {
                    attendanceTable.setItems(FXCollections.observableList(new ArrayList<>(summaries)));
                    if (!summaries.isEmpty()) {
                        double avg = summaries.stream().mapToDouble(AttendanceSummary::getAttendancePercent).average().orElse(0);
                        totalLabel  .setText(String.valueOf(summaries.size()));
                        presentLabel.setText(String.valueOf(summaries.stream().mapToInt(AttendanceSummary::getPresentCount).sum()));
                        absentLabel .setText(String.valueOf(summaries.stream().mapToInt(AttendanceSummary::getAbsentCount).sum()));
                        lateLabel   .setText("-");
                        avgPctLabel .setText(String.format("%.1f%%", avg));
                    }
                });
            }
        }).start();
    }

    @FXML
    public void markAllPresent() {
        for (Student s : currentStudents) markMap.put(s.getId(), "PRESENT");
        attendanceTable.refresh();
        updateSummaryLabels();
    }

    @FXML
    public void saveAttendance() {
        Subject subject = subjectCombo.getValue();
        LocalDate date  = datePicker.getValue();
        if (subject == null || date == null) { showError("Select subject and date before saving."); return; }
        if (markMap.isEmpty())               { showError("Load students first before saving attendance."); return; }

        new Thread(() -> {
            int count = 0;
            for (Map.Entry<Integer, String> entry : markMap.entrySet()) {
                boolean ok = attendanceService.markAttendance(
                        entry.getKey(), subject.getId(), date,
                        Attendance.Status.valueOf(entry.getValue()), null);
                if (ok) count++;
            }
            final int saved = count;
            Platform.runLater(() -> showInfo("Saved", "Attendance saved for " + saved + " student(s)."));
            logger.info("ATTENDANCE", "Saved attendance: " + saved + " records, subject=" + subject.getSubjectCode() + ", date=" + date);
        }).start();
    }

    private void updateSummaryLabels() {
        long present = markMap.values().stream().filter("PRESENT"::equals).count();
        long absent  = markMap.values().stream().filter("ABSENT"::equals).count();
        long late    = markMap.values().stream().filter("LATE"::equals).count();
        int  total   = markMap.size();
        totalLabel  .setText(String.valueOf(total));
        presentLabel.setText(String.valueOf(present));
        absentLabel .setText(String.valueOf(absent));
        lateLabel   .setText(String.valueOf(late));
        avgPctLabel .setText(total > 0 ? String.format("%.1f%%", present * 100.0 / total) : "0%");
    }

    private void styleToggle(ToggleButton btn, String color) {
        btn.setStyle("-fx-font-size:10px; -fx-font-weight:bold; -fx-padding:3 10; " +
                "-fx-background-radius:4; -fx-cursor:hand;");
        btn.selectedProperty().addListener((obs, ov, nv) -> btn.setStyle(
                "-fx-font-size:10px; -fx-font-weight:bold; -fx-padding:3 10; -fx-background-radius:4; -fx-cursor:hand;" +
                (nv ? "-fx-background-color:" + color + "; -fx-text-fill:white;" : "")));
    }

    private String riskColor(String risk) {
        return switch (risk) { case "CRITICAL" -> "#c62828"; case "WARNING" -> "#e65100"; default -> "#2e7d32"; };
    }

    private void showError(String msg) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.WARNING, msg);
            a.setHeaderText(null);
            a.showAndWait();
        });
    }

    private void showInfo(String t, String msg) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION, msg);
            a.setTitle(t); a.setHeaderText(null);
            a.showAndWait();
        });
    }
}
