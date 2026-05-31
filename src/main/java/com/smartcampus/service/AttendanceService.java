package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.Attendance;
import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.utils.AppLogger;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * AttendanceService - marks attendance and generates summaries.
 *
 * @author Smart Campus Team
 */
public class AttendanceService {

    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;

    public AttendanceService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    // ----------------------------------------------------------------
    // MARK ATTENDANCE
    // ----------------------------------------------------------------

    /**
     * Marks or updates a single attendance record (upsert).
     */
    public boolean markAttendance(int studentId, int subjectId, LocalDate date,
                                   Attendance.Status status, Integer markedBy) {
        String sql = """
                INSERT INTO attendance (student_id, subject_id, attendance_date, status, marked_by)
                VALUES (?,?,?,?,?)
                ON DUPLICATE KEY UPDATE status = VALUES(status), marked_by = VALUES(marked_by)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, subjectId);
            ps.setDate(3, Date.valueOf(date));
            ps.setString(4, status.name());
            if (markedBy != null) ps.setInt(5, markedBy); else ps.setNull(5, Types.INTEGER);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Mark attendance error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Batch-marks attendance for a list of (studentId → status) entries.
     *
     * @param subjectId  subject being recorded
     * @param date       class date
     * @param records    list of [studentId, statusString]
     * @param markedBy   faculty id
     * @return number of records successfully processed
     */
    public int markBatchAttendance(int subjectId, LocalDate date,
                                    List<int[]> studentIds,
                                    List<String> statuses, int markedBy) {
        String sql = """
                INSERT INTO attendance (student_id, subject_id, attendance_date, status, marked_by)
                VALUES (?,?,?,?,?)
                ON DUPLICATE KEY UPDATE status = VALUES(status)
                """;
        int count = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < studentIds.size(); i++) {
                ps.setInt(1, studentIds.get(i)[0]);
                ps.setInt(2, subjectId);
                ps.setDate(3, Date.valueOf(date));
                ps.setString(4, statuses.get(i));
                ps.setInt(5, markedBy);
                ps.addBatch();
                count++;
            }
            ps.executeBatch();
            logger.info("ATTENDANCE", "Batch marked " + count + " records for subject " + subjectId);
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Batch attendance error: " + e.getMessage());
        }
        return count;
    }

    // ----------------------------------------------------------------
    // READ
    // ----------------------------------------------------------------

    /** Attendance records for a student in a subject. */
    public List<Attendance> getAttendanceByStudentAndSubject(int studentId, int subjectId) {
        String sql = """
                SELECT a.*, s.full_name AS student_name, s.student_id AS student_code,
                       sub.subject_name
                FROM attendance a
                JOIN students s   ON a.student_id = s.id
                JOIN subjects sub ON a.subject_id = sub.id
                WHERE a.student_id = ? AND a.subject_id = ?
                ORDER BY a.attendance_date DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, subjectId);
            return mapAttendance(ps);
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Fetch by student+subject error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    /** All attendance for a subject on a specific date. */
    public List<Attendance> getAttendanceBySubjectAndDate(int subjectId, LocalDate date) {
        String sql = """
                SELECT a.*, s.full_name AS student_name, s.student_id AS student_code,
                       sub.subject_name
                FROM attendance a
                JOIN students s   ON a.student_id = s.id
                JOIN subjects sub ON a.subject_id = sub.id
                WHERE a.subject_id = ? AND a.attendance_date = ?
                ORDER BY s.full_name
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            ps.setDate(2, Date.valueOf(date));
            return mapAttendance(ps);
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Fetch by subject+date error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    /** All attendance for a student across all subjects (last 60 days). */
    public List<Attendance> getRecentAttendanceByStudent(int studentId, int days) {
        String sql = """
                SELECT a.*, s.full_name AS student_name, s.student_id AS student_code,
                       sub.subject_name
                FROM attendance a
                JOIN students s   ON a.student_id = s.id
                JOIN subjects sub ON a.subject_id = sub.id
                WHERE a.student_id = ?
                  AND a.attendance_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                ORDER BY a.attendance_date DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            ps.setInt(2, days);
            return mapAttendance(ps);
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Fetch recent error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    // ----------------------------------------------------------------
    // SUMMARIES & ANALYTICS
    // ----------------------------------------------------------------

    /**
     * Returns attendance percentage summary per student for a given subject.
     */
    public List<AttendanceSummary> getAttendanceSummaryBySubject(int subjectId) {
        String sql = """
                SELECT s.id, s.student_id, s.full_name,
                       sub.id AS sub_id, sub.subject_name,
                       COUNT(a.id)                               AS total,
                       SUM(CASE WHEN a.status = 'PRESENT' THEN 1 ELSE 0 END) AS present_cnt
                FROM students s
                JOIN attendance a   ON s.id = a.student_id
                JOIN subjects sub   ON a.subject_id = sub.id
                WHERE a.subject_id = ? AND s.is_active = TRUE
                GROUP BY s.id, s.student_id, s.full_name, sub.id, sub.subject_name
                ORDER BY (present_cnt * 100.0 / total) ASC
                """;
        List<AttendanceSummary> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AttendanceSummary(
                            rs.getInt("id"),
                            rs.getString("student_id"),
                            rs.getString("full_name"),
                            rs.getInt("sub_id"),
                            rs.getString("subject_name"),
                            rs.getInt("total"),
                            rs.getInt("present_cnt")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Summary by subject error: " + e.getMessage());
        }
        return list;
    }

    /** Summary for ALL subjects for a given student. */
    public List<AttendanceSummary> getAttendanceSummaryByStudent(int studentId) {
        String sql = """
                SELECT s.id, s.student_id, s.full_name,
                       sub.id AS sub_id, sub.subject_name,
                       COUNT(a.id)                               AS total,
                       SUM(CASE WHEN a.status = 'PRESENT' THEN 1 ELSE 0 END) AS present_cnt
                FROM students s
                JOIN attendance a   ON s.id = a.student_id
                JOIN subjects sub   ON a.subject_id = sub.id
                WHERE s.id = ?
                GROUP BY s.id, s.student_id, s.full_name, sub.id, sub.subject_name
                """;
        List<AttendanceSummary> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AttendanceSummary(
                            rs.getInt("id"), rs.getString("student_id"), rs.getString("full_name"),
                            rs.getInt("sub_id"), rs.getString("subject_name"),
                            rs.getInt("total"), rs.getInt("present_cnt")
                    ));
                }
            }
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Summary by student error: " + e.getMessage());
        }
        return list;
    }

    /**
     * Returns overall attendance % for all students across all subjects.
     * Used for dashboard analytics.
     */
    public List<AttendanceSummary> getAllAttendanceSummaries() {
        String sql = """
                SELECT s.id, s.student_id, s.full_name,
                       sub.id AS sub_id, sub.subject_name,
                       COUNT(a.id)                               AS total,
                       SUM(CASE WHEN a.status = 'PRESENT' THEN 1 ELSE 0 END) AS present_cnt
                FROM students s
                JOIN attendance a   ON s.id = a.student_id
                JOIN subjects sub   ON a.subject_id = sub.id
                WHERE s.is_active = TRUE
                GROUP BY s.id, s.student_id, s.full_name, sub.id, sub.subject_name
                ORDER BY (present_cnt * 100.0 / total) ASC
                """;
        List<AttendanceSummary> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new AttendanceSummary(
                        rs.getInt("id"), rs.getString("student_id"), rs.getString("full_name"),
                        rs.getInt("sub_id"), rs.getString("subject_name"),
                        rs.getInt("total"), rs.getInt("present_cnt")
                ));
            }
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "All summaries error: " + e.getMessage());
        }
        return list;
    }

    /**
     * Daily attendance trend for a subject (last N days).
     * Returns [date, present_count, absent_count].
     */
    public List<Object[]> getDailyAttendanceTrend(int subjectId, int days) {
        String sql = """
                SELECT attendance_date,
                       SUM(CASE WHEN status = 'PRESENT' THEN 1 ELSE 0 END) AS present_cnt,
                       SUM(CASE WHEN status = 'ABSENT'  THEN 1 ELSE 0 END) AS absent_cnt
                FROM attendance
                WHERE subject_id = ?
                  AND attendance_date >= DATE_SUB(CURDATE(), INTERVAL ? DAY)
                GROUP BY attendance_date
                ORDER BY attendance_date
                """;
        List<Object[]> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, subjectId);
            ps.setInt(2, days);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Object[]{
                            rs.getDate("attendance_date").toLocalDate(),
                            rs.getInt("present_cnt"),
                            rs.getInt("absent_cnt")
                    });
                }
            }
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Daily trend error: " + e.getMessage());
        }
        return list;
    }

    /** Returns overall present/absent counts (for pie chart). */
    public int[] getOverallPresentAbsentCounts() {
        String sql = """
                SELECT
                    SUM(CASE WHEN status = 'PRESENT' THEN 1 ELSE 0 END) AS present_cnt,
                    SUM(CASE WHEN status = 'ABSENT'  THEN 1 ELSE 0 END) AS absent_cnt,
                    SUM(CASE WHEN status = 'LATE'    THEN 1 ELSE 0 END) AS late_cnt
                FROM attendance
                """;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return new int[]{rs.getInt(1), rs.getInt(2), rs.getInt(3)};
        } catch (SQLException e) {
            logger.error("ATTENDANCE", "Overall counts error: " + e.getMessage());
        }
        return new int[]{0, 0, 0};
    }

    // ----------------------------------------------------------------
    // HELPERS
    // ----------------------------------------------------------------

    private List<Attendance> mapAttendance(PreparedStatement ps) throws SQLException {
        List<Attendance> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Attendance a = new Attendance();
                a.setId(rs.getInt("id"));
                a.setStudentId(rs.getInt("student_id"));
                a.setStudentName(rs.getString("student_name"));
                a.setStudentCode(rs.getString("student_code"));
                a.setSubjectId(rs.getInt("subject_id"));
                a.setSubjectName(rs.getString("subject_name"));
                a.setAttendanceDate(rs.getDate("attendance_date").toLocalDate());
                a.setStatus(Attendance.Status.valueOf(rs.getString("status")));
                a.setRemarks(rs.getString("remarks"));
                list.add(a);
            }
        }
        return list;
    }
}
