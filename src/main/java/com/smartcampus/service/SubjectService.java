package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.Subject;
import com.smartcampus.utils.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * SubjectService - retrieves subjects from the database.
 */
public class SubjectService {

    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;

    public SubjectService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    public List<Subject> getAllSubjects() {
        String sql = """
                SELECT sub.*, d.name AS dept_name, f.full_name AS faculty_name
                FROM subjects sub
                JOIN departments d ON sub.department_id = d.id
                LEFT JOIN faculty f ON sub.faculty_id = f.id
                ORDER BY sub.subject_code
                """;
        return querySubjects(sql);
    }

    public List<Subject> getSubjectsByDeptAndSem(int deptId, int semester) {
        String sql = """
                SELECT sub.*, d.name AS dept_name, f.full_name AS faculty_name
                FROM subjects sub
                JOIN departments d ON sub.department_id = d.id
                LEFT JOIN faculty f ON sub.faculty_id = f.id
                WHERE sub.department_id = ? AND sub.semester = ?
                ORDER BY sub.subject_code
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, deptId);
            ps.setInt(2, semester);
            return querySubjects(ps);
        } catch (SQLException e) {
            logger.error("SUBJECT", "getByDeptAndSem error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    public Subject getSubjectById(int id) {
        String sql = """
                SELECT sub.*, d.name AS dept_name, f.full_name AS faculty_name
                FROM subjects sub
                JOIN departments d ON sub.department_id = d.id
                LEFT JOIN faculty f ON sub.faculty_id = f.id
                WHERE sub.id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            List<Subject> list = querySubjects(ps);
            return list.isEmpty() ? null : list.get(0);
        } catch (SQLException e) {
            logger.error("SUBJECT", "getById error: " + e.getMessage());
        }
        return null;
    }

    private List<Subject> querySubjects(String sql) {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return mapSubjects(rs);
        } catch (SQLException e) {
            logger.error("SUBJECT", "Query error: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private List<Subject> querySubjects(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return mapSubjects(rs);
        }
    }

    private List<Subject> mapSubjects(ResultSet rs) throws SQLException {
        List<Subject> list = new ArrayList<>();
        while (rs.next()) {
            Subject s = new Subject();
            s.setId(rs.getInt("id"));
            s.setSubjectCode(rs.getString("subject_code"));
            s.setSubjectName(rs.getString("subject_name"));
            s.setDepartmentId(rs.getInt("department_id"));
            s.setDepartmentName(rs.getString("dept_name"));
            s.setSemester(rs.getInt("semester"));
            s.setCredits(rs.getInt("credits"));
            s.setFacultyId(rs.getObject("faculty_id") != null ? rs.getInt("faculty_id") : null);
            s.setFacultyName(rs.getString("faculty_name"));
            list.add(s);
        }
        return list;
    }
}
