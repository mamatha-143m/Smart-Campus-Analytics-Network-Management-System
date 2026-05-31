package com.smartcampus.controller;

import com.smartcampus.analytics.ChartGenerator;
import com.smartcampus.model.Subject;
import com.smartcampus.service.SubjectService;
import com.smartcampus.utils.AppLogger;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.embed.swing.SwingNode;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.StackPane;
import javafx.util.StringConverter;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;

import javax.swing.*;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * AnalyticsController - loads and displays all analytics charts.
 *
 * @author Smart Campus Team
 */
public class AnalyticsController implements Initializable {

    @FXML private ComboBox<Subject> subjectCombo;
    @FXML private StackPane attPiePane;
    @FXML private StackPane deptPiePane;
    @FXML private StackPane attBarPane;
    @FXML private StackPane trendBarPane;
    @FXML private StackPane cgpaBarPane;
    @FXML private StackPane networkPiePane;

    private final ChartGenerator chartGen      = new ChartGenerator();
    private final SubjectService subjectService = new SubjectService();
    private static final AppLogger logger      = AppLogger.getInstance();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        List<Subject> subjects = subjectService.getAllSubjects();
        subjectCombo.setItems(FXCollections.observableArrayList(subjects));
        subjectCombo.setConverter(new StringConverter<>() {
            public String toString(Subject s)    { return s == null ? "" : s.getSubjectCode() + " – " + s.getSubjectName(); }
            public Subject fromString(String s)  { return null; }
        });
        if (!subjects.isEmpty()) subjectCombo.setValue(subjects.get(0));

        refreshCharts();
    }

    @FXML
    public void refreshCharts() {
        Subject selected = subjectCombo.getValue();
        int subjectId   = selected != null ? selected.getId() : 1;
        String subName  = selected != null ? selected.getSubjectName() : "All";

        new Thread(() -> {
            try {
                JFreeChart attPie     = chartGen.createAttendancePieChart();
                JFreeChart deptPie    = chartGen.createStudentsByDeptPieChart();
                JFreeChart attBar     = chartGen.createAttendanceBarChart(subjectId, subName);
                JFreeChart trendBar   = chartGen.createAttendanceTrendBarChart(subjectId, subName);
                JFreeChart cgpaBar    = chartGen.createCgpaBarChart();
                JFreeChart networkPie = chartGen.createNetworkProtocolPieChart();

                Platform.runLater(() -> {
                    embed(attPiePane,    attPie);
                    embed(deptPiePane,   deptPie);
                    embed(attBarPane,    attBar);
                    embed(trendBarPane,  trendBar);
                    embed(cgpaBarPane,   cgpaBar);
                    embed(networkPiePane, networkPie);
                });
            } catch (Exception e) {
                logger.error("ANALYTICS", "Chart load error: " + e.getMessage(), e);
            }
        }).start();
    }

    private void embed(StackPane pane, JFreeChart chart) {
        SwingNode node = new SwingNode();
        SwingUtilities.invokeLater(() -> {
            ChartPanel cp = new ChartPanel(chart);
            cp.setMouseWheelEnabled(true);
            cp.setPopupMenu(null);
            node.setContent(cp);
        });
        pane.getChildren().setAll(node);
    }
}
