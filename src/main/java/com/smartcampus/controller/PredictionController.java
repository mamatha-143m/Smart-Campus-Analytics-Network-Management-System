package com.smartcampus.controller;

import com.smartcampus.model.Alert;
import com.smartcampus.service.AlertService;
import com.smartcampus.service.ReportService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * PredictionController - prediction engine UI and alert management.
 *
 * @author Smart Campus Team
 */
public class PredictionController implements Initializable {

    @FXML private Label    totalAlertLabel;
    @FXML private Label    criticalAlertLabel;
    @FXML private Label    lowAlertLabel;
    @FXML private Label    resolvedAlertLabel;
    @FXML private Label    countLabel;

    @FXML private ComboBox<String>   filterCombo;
    @FXML private CheckBox           showResolvedCheck;

    @FXML private TableView<Alert>           alertTable;
    @FXML private TableColumn<Alert,String>  colStudent;
    @FXML private TableColumn<Alert,String>  colName;
    @FXML private TableColumn<Alert,String>  colType;
    @FXML private TableColumn<Alert,String>  colMessage;
    @FXML private TableColumn<Alert,String>  colStatus;
    @FXML private TableColumn<Alert,String>  colDate;
    @FXML private TableColumn<Alert,Void>    colAction;

    private final AlertService  alertService  = new AlertService();
    private final ReportService reportService = new ReportService();
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd-MMM-yy HH:mm");

    private ObservableList<Alert> masterList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        filterCombo.setItems(FXCollections.observableArrayList(
                "All Types", "LOW_ATTENDANCE", "CRITICAL_ATTENDANCE", "PERFORMANCE", "NETWORK"));
        filterCombo.setValue("All Types");
        showResolvedCheck.setSelected(false);

        setupColumns();
        loadAlerts();
    }

    private void setupColumns() {
        colStudent.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStudentCode() != null ? d.getValue().getStudentCode() : "-"));
        colName   .setCellValueFactory(new PropertyValueFactory<>("studentName"));
        colType   .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAlertType().name().replace('_', ' ')));
        colMessage.setCellValueFactory(new PropertyValueFactory<>("message"));
        colStatus .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().isResolved() ? "✔ Resolved" : "⚠ Active"));
        colDate   .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCreatedAt() != null ? d.getValue().getCreatedAt().format(DT) : "-"));

        // Action column: Resolve button
        colAction.setCellFactory(tc -> new TableCell<>() {
            private final Button btn = new Button("Resolve");
            {
                btn.setStyle("-fx-font-size:10px; -fx-padding:3 10; -fx-background-color:#1565c0; " +
                        "-fx-text-fill:white; -fx-background-radius:4;");
                btn.setOnAction(e -> {
                    Alert a = getTableView().getItems().get(getIndex());
                    if (!a.isResolved()) {
                        alertService.resolveAlert(a.getId());
                        loadAlerts();
                    }
                });
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                Alert a = getTableView().getItems().get(getIndex());
                btn.setDisable(a.isResolved());
                setGraphic(btn);
            }
        });

        // Row colors
        alertTable.setRowFactory(tv -> new TableRow<>() {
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
    }

    private void loadAlerts() {
        new Thread(() -> {
            List<Alert> all = alertService.getAllAlerts();
            Platform.runLater(() -> {
                masterList.setAll(all);
                applyFilter();
                updateStats(all);
            });
        }).start();
    }

    @FXML
    public void applyFilter() {
        String type = filterCombo.getValue();
        boolean showResolved = showResolvedCheck.isSelected();

        List<Alert> filtered = masterList.stream().filter(a -> {
            boolean typeMatch = "All Types".equals(type) || a.getAlertType().name().equals(type);
            boolean resolvedMatch = showResolved || !a.isResolved();
            return typeMatch && resolvedMatch;
        }).collect(Collectors.toList());

        alertTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText(filtered.size() + " alert(s)");
    }

    @FXML
    public void runPrediction() {
        new Thread(() -> {
            Platform.runLater(() -> totalAlertLabel.setText("⌛"));
            int newAlerts = alertService.runPredictionEngine();
            List<Alert> all = alertService.getAllAlerts();
            Platform.runLater(() -> {
                masterList.setAll(all);
                applyFilter();
                updateStats(all);
                showInfo("Prediction Complete", "Generated " + newAlerts + " new alert(s).\n" +
                        "Total alerts: " + all.size());
            });
        }).start();
    }

    @FXML
    public void resolveAll() {
        javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Resolve All");
        confirm.setHeaderText("Resolve all active alerts?");
        confirm.setContentText("This will mark all unresolved alerts as resolved.");
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.OK) {
                alertService.resolveAllAlerts();
                loadAlerts();
                showInfo("Done", "All alerts resolved.");
            }
        });
    }

    @FXML
    public void exportPDF() {
        new Thread(() -> {
            String path = reportService.generateAlertsReportPDF(masterList);
            Platform.runLater(() -> {
                if (path != null) showInfo("PDF Exported", "Saved to:\n" + path);
                else showError("Export Failed", "Could not generate PDF.");
            });
        }).start();
    }

    private void updateStats(List<Alert> all) {
        long critical  = all.stream().filter(a -> a.getAlertType() == Alert.AlertType.CRITICAL_ATTENDANCE).count();
        long low       = all.stream().filter(a -> a.getAlertType() == Alert.AlertType.LOW_ATTENDANCE).count();
        long resolved  = all.stream().filter(Alert::isResolved).count();
        totalAlertLabel   .setText(String.valueOf(all.size()));
        criticalAlertLabel.setText(String.valueOf(critical));
        lowAlertLabel     .setText(String.valueOf(low));
        resolvedAlertLabel.setText(String.valueOf(resolved));
    }

    private void showInfo(String t, String m)  { javafx.scene.control.Alert a = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION, m); a.setTitle(t); a.setHeaderText(null); a.showAndWait(); }
    private void showError(String t, String m) { javafx.scene.control.Alert a = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR, m); a.setTitle(t); a.setHeaderText(null); a.showAndWait(); }
}
