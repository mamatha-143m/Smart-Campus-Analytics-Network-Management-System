package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.Alert;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.utils.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * AlertService - detects at-risk students and manages alerts.
 * Threshold: < 75% = LOW, < 60% = CRITICAL
 *
 * @author Smart Campus Team
 */
public class AlertService {

    private static final double LOW_THRESHOLD      = 75.0;
    private static final double CRITICAL_THRESHOLD = 60.0;
    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;
    private final AttendanceService attendanceService;

    public AlertService() {
        this.conn              = DatabaseConnection.getInstance().getConnection();
        this.attendanceService = new AttendanceService();
    }

    // ----------------------------------------------------------------
    // GENERATE ALERTS
    // ----------------------------------------------------------------

    /**
     * Scans all student attendance summaries and inserts/updates alerts.
     *
     * @return number of new alerts generated
     */
    public int runPredictionEngine() {
        List<AttendanceSummary> summaries = attendanceService.getAllAttendanceSummaries();
        int alertsGenerated = 0;

        for (AttendanceSummary s : summaries) {
            double pct = s.getAttendancePercent();
            if (pct < LOW_THRESHOLD) {
                Alert.AlertType type = pct < CRITICAL_THRESHOLD
                        ? Alert.AlertType.CRITICAL_ATTENDANCE
                        : Alert.AlertType.LOW_ATTENDANCE;

                String msg = buildAlertMessage(s, pct, type);
                if (!alertExists(s.getStudentId(), s.getSubjectId())) {
                    insertAlert(s.getStudentId(), type, msg);
                    alertsGenerated++;
                }
            }
        }

        logger.info("ALERT", "Prediction engine run: " + alertsGenerated + " new alerts");
        return alertsGenerated;
    }

    private String buildAlertMessage(AttendanceSummary s, double pct, Alert.AlertType type) {
        String level = type == Alert.AlertType.CRITICAL_ATTENDANCE ? "CRITICAL" : "LOW";
        return String.format(
                "[%s] %s (%s) has %.1f%% attendance in %s. " +
                "Present: %d/%d classes. Immediate attention required.",
                level, s.getStudentName(), s.getStudentCode(),
                pct, s.getSubjectName(),
                s.getPresentCount(), s.getTotalClasses()
        );
    }

    // ----------------------------------------------------------------
    // CRUD
    // ----------------------------------------------------------------

    public List<Alert> getAllAlerts() {
        String sql = """
                SELECT a.*, s.full_name AS student_name, s.student_id AS student_code
                FROM alerts a
                JOIN students s ON a.student_id = s.id
                ORDER BY a.created_at DESC
                """;
        return queryAlerts(sql);
    }

    public List<Alert> getUnresolvedAlerts() {
        String sql = """
                SELECT a.*, s.full_name AS student_name, s.student_id AS student_code
                FROM alerts a
                JOIN students s ON a.student_id = s.id
                WHERE a.is_resolved = FALSE
                ORDER BY a.created_at DESC
                """;
        return queryAlerts(sql);
    }

    public int getUnresolvedAlertCount() {
        String sql = "SELECT COUNT(*) FROM alerts WHERE is_resolved = FALSE";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("ALERT", "Count error: " + e.getMessage());
        }
        return 0;
    }

    public boolean resolveAlert(int alertId) {
        String sql = "UPDATE alerts SET is_resolved = TRUE, resolved_at = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.error("ALERT", "Resolve error: " + e.getMessage());
        }
        return false;
    }

    public boolean resolveAllAlerts() {
        String sql = "UPDATE alerts SET is_resolved = TRUE, resolved_at = NOW() WHERE is_resolved = FALSE";
        try (Statement st = conn.createStatement()) {
            int rows = st.executeUpdate(sql);
            logger.info("ALERT", "Resolved all alerts: " + rows + " records");
            return rows >= 0;
        } catch (SQLException e) {
            logger.error("ALERT", "Resolve all error: " + e.getMessage());
        }
        return false;
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private boolean alertExists(int studentId, int subjectId) {
        // We check if there's already an unresolved alert for this student
        String sql = "SELECT COUNT(*) FROM alerts WHERE student_id = ? AND is_resolved = FALSE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private void insertAlert(int studentId, Alert.AlertType type, String message) {
        String sql = "INSERT INTO alerts (student_id, alert_type, message) VALUES (?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setString(2, type.name());
            ps.setString(3, message);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("ALERT", "Insert alert error: " + e.getMessage());
        }
    }

    private List<Alert> queryAlerts(String sql) {
        List<Alert> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Alert a = new Alert();
                a.setId(rs.getInt("id"));
                a.setStudentId(rs.getInt("student_id"));
                a.setStudentName(rs.getString("student_name"));
                a.setStudentCode(rs.getString("student_code"));
                a.setAlertType(Alert.AlertType.valueOf(rs.getString("alert_type")));
                a.setMessage(rs.getString("message"));
                a.setResolved(rs.getBoolean("is_resolved"));
                Timestamp ts = rs.getTimestamp("created_at");
                if (ts != null) a.setCreatedAt(ts.toLocalDateTime());
                list.add(a);
            }
        } catch (SQLException e) {
            logger.error("ALERT", "Query error: " + e.getMessage());
        }
        return list;
    }
}
