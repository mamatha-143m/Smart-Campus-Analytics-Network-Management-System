package com.smartcampus.controller;

import com.smartcampus.analytics.ChartGenerator;
import com.smartcampus.model.NetworkLog;
import com.smartcampus.service.NetworkService;
import com.smartcampus.utils.AppLogger;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.jfree.chart.ChartPanel;

import javax.swing.SwingUtilities;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * NetworkController - drives the live network simulation display.
 * A background Timeline generates new events every 2 seconds.
 *
 * @author Smart Campus Team
 */
public class NetworkController implements Initializable {

    @FXML private Button    startBtn;
    @FXML private Button    stopBtn;
    @FXML private Label     totalBwLabel;
    @FXML private Label     activeUsersLabel;
    @FXML private Label     blockedLabel;
    @FXML private Label     totalLogsLabel;
    @FXML private StackPane bwChartPane;
    @FXML private Label     simStatusLabel;
    @FXML private Label     simTickLabel;

    @FXML private TableView<NetworkLog>              logTable;
    @FXML private TableColumn<NetworkLog, String>    colIp;
    @FXML private TableColumn<NetworkLog, String>    colProtocol;
    @FXML private TableColumn<NetworkLog, String>    colBw;
    @FXML private TableColumn<NetworkLog, String>    colPriority;
    @FXML private TableColumn<NetworkLog, String>    colStatus;
    @FXML private TableColumn<NetworkLog, String>    colLogTime;

    private final NetworkService networkService = new NetworkService();
    private final ChartGenerator chartGen       = new ChartGenerator();
    private static final AppLogger logger       = AppLogger.getInstance();
    private static final DateTimeFormatter DT   = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Timeline simTimeline;
    private int tickCount = 0;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTableColumns();
        refreshLogs();
        refreshChart();
    }

    private void setupTableColumns() {
        colIp      .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getIpAddress()));
        colProtocol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProtocol()));
        colBw      .setCellValueFactory(d -> new SimpleStringProperty(String.format("%.1f MB", d.getValue().getBandwidthUsed())));
        colPriority.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPriority().name()));
        colStatus  .setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().name()));
        colLogTime .setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getLogTime() != null ? d.getValue().getLogTime().format(DT) : "-"));

        // Color rows by status
        logTable.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(NetworkLog log, boolean empty) {
                super.updateItem(log, empty);
                if (empty || log == null) { setStyle(""); return; }
                switch (log.getStatus()) {
                    case BLOCKED -> setStyle("-fx-background-color:#ffebee;");
                    case IDLE    -> setStyle("-fx-background-color:#f3f3f3;");
                    default      -> setStyle("");
                }
            }
        });
    }

    @FXML
    public void startSimulation() {
        if (simTimeline != null && simTimeline.getStatus() == Animation.Status.RUNNING) return;

        simTimeline = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
            // Generate one event per tick
            new Thread(() -> {
                NetworkLog log = networkService.simulateNetworkEvent();
                tickCount++;
                List<NetworkLog> logs = networkService.getRecentLogs(50);
                Platform.runLater(() -> {
                    logTable.setItems(FXCollections.observableArrayList(logs));
                    logTable.scrollTo(0);
                    updateKpis();
                    refreshChart();
                    simTickLabel.setText("Events: " + tickCount);
                    simStatusLabel.setText("🟢 Running – Last event: " + log.getIpAddress()
                            + " [" + log.getProtocol() + "] " + String.format("%.1f MB", log.getBandwidthUsed()));
                    simStatusLabel.setStyle("-fx-text-fill:#2e7d32;");
                });
            }).start();
        }));
        simTimeline.setCycleCount(Animation.INDEFINITE);
        simTimeline.play();

        startBtn.setDisable(true);
        stopBtn .setDisable(false);
        simStatusLabel.setText("🟢 Simulation Running...");
        simStatusLabel.setStyle("-fx-text-fill:#2e7d32;");
        logger.info("NETWORK", "Simulation started.");
    }

    @FXML
    public void stopSimulation() {
        if (simTimeline != null) simTimeline.stop();
        startBtn.setDisable(false);
        stopBtn .setDisable(true);
        simStatusLabel.setText("⏹ Simulation Stopped");
        simStatusLabel.setStyle("-fx-text-fill:#c62828;");
        logger.info("NETWORK", "Simulation stopped after " + tickCount + " ticks.");
    }

    @FXML
    public void refreshLogs() {
        new Thread(() -> {
            List<NetworkLog> logs = networkService.getRecentLogs(50);
            Platform.runLater(() -> {
                logTable.setItems(FXCollections.observableArrayList(logs));
                updateKpis();
                refreshChart();
            });
        }).start();
    }

    @FXML
    public void showQoS() {
        List<Object[]> allocations = networkService.simulateQosAllocation();
        StringBuilder sb = new StringBuilder("QoS Bandwidth Allocation:\n\n");
        sb.append(String.format("%-18s %-10s %s%n", "IP Address", "Protocol", "Allocated (MB)"));
        sb.append("─".repeat(45) + "\n");
        for (Object[] row : allocations) {
            sb.append(String.format("%-18s %-10s %.1f MB%n", row[0], row[1], row[2]));
        }
        if (allocations.isEmpty()) sb.append("No active sessions found.");

        TextArea ta = new TextArea(sb.toString());
        ta.setEditable(false);
        ta.setStyle("-fx-font-family:monospace; -fx-font-size:12px;");
        ta.setPrefSize(500, 320);

        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("QoS Simulation");
        dialog.setHeaderText("Priority-Based Bandwidth Allocation");
        dialog.getDialogPane().setContent(ta);
        dialog.getDialogPane().setPrefSize(560, 420);
        dialog.showAndWait();
    }

    private void updateKpis() {
        totalBwLabel    .setText(String.format("%.0f MB", networkService.getTotalBandwidthMB()));
        activeUsersLabel.setText(String.valueOf(networkService.getActiveUsers()));
        blockedLabel    .setText(String.valueOf(networkService.getBlockedUsers()));
        totalLogsLabel  .setText(String.valueOf(networkService.getTotalLogCount()));
    }

    private void refreshChart() {
        SwingNode node = new SwingNode();
        SwingUtilities.invokeLater(() -> {
            ChartPanel cp = new ChartPanel(chartGen.createNetworkProtocolPieChart());
            cp.setMouseWheelEnabled(true);
            node.setContent(cp);
        });
        bwChartPane.getChildren().setAll(node);
    }
}
