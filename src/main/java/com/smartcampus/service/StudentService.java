package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.Student;
import com.smartcampus.utils.AppLogger;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * StudentService - business logic and JDBC operations for student management.
 *
 * @author Smart Campus Team
 */
public class StudentService {

    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;

    public StudentService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    // ----------------------------------------------------------------
    // CREATE
    // ----------------------------------------------------------------

    /**
     * Adds a new student to the database.
     *
     * @param student populated Student object (id ignored)
     * @return generated id, or -1 on failure
     */
    public int addStudent(Student student) {
        String sql = """
                INSERT INTO students
                    (student_id, full_name, email, phone, department_id,
                     semester, section, cgpa, admission_date)
                VALUES (?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setStudentParams(ps, student);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    student.setId(id);
                    logger.info("STUDENT", "Added student: " + student.getStudentId());
                    return id;
                }
            }
        } catch (SQLException e) {
            logger.error("STUDENT", "Add student failed: " + e.getMessage());
        }
        return -1;
    }

    // ----------------------------------------------------------------
    // READ
    // ----------------------------------------------------------------

    /** Returns all active students with department name joined. */
    public List<Student> getAllStudents() {
        String sql = """
                SELECT s.*, d.name AS dept_name
                FROM students s
                JOIN departments d ON s.department_id = d.id
                WHERE s.is_active = TRUE
                ORDER BY s.student_id
                """;
        return queryStudents(sql);
    }

    /** Returns all students (including inactive). */
    public List<Student> getAllStudentsIncludingInactive() {
        String sql = """
                SELECT s.*, d.name AS dept_name
                FROM students s
                JOIN departments d ON s.department_id = d.id
                ORDER BY s.student_id
                """;
        return queryStudents(sql);
    }

    /** Finds a student by primary key. */
    public Student getStudentById(int id) {
        String sql = """
                SELECT s.*, d.name AS dept_name
                FROM students s
                JOIN departments d ON s.department_id = d.id
                WHERE s.id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapStudent(rs);
            }
        } catch (SQLException e) {
            logger.error("STUDENT", "getStudentById error: " + e.getMessage());
        }
        return null;
    }

    /** Finds a student by their student_id string (e.g. CS2024001). */
    public Student getStudentByCode(String studentId) {
        String sql = """
                SELECT s.*, d.name AS dept_name
                FROM students s
                JOIN departments d ON s.department_id = d.id
                WHERE s.student_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapStudent(rs);
            }
        } catch (SQLException e) {
            logger.error("STUDENT", "getStudentByCode error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Searches students by name, email, student_id, or department.
     *
     * @param keyword search keyword
     * @return matching students list
     */
    public List<Student> searchStudents(String keyword) {
        String sql = """
                SELECT s.*, d.name AS dept_name
                FROM students s
                JOIN departments d ON s.department_id = d.id
                WHERE s.is_active = TRUE AND (
                    s.full_name   LIKE ? OR
                    s.student_id  LIKE ? OR
                    s.email       LIKE ? OR
                    d.name        LIKE ?
                )
                ORDER BY s.student_id
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String like = "%" + keyword + "%";
            for (int i = 1; i <= 4; i++) ps.setString(i, like);
            return queryStudents(ps);
        } catch (SQLException e) {
            logger.error("STUDENT", "searchStudents error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    /** Students filtered by department and semester. */
    public List<Student> getStudentsByDeptAndSem(int deptId, int semester) {
        String sql = """
                SELECT s.*, d.name AS dept_name
                FROM students s
                JOIN departments d ON s.department_id = d.id
                WHERE s.is_active = TRUE AND s.department_id = ? AND s.semester = ?
                ORDER BY s.section, s.full_name
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, deptId);
            ps.setInt(2, semester);
            return queryStudents(ps);
        } catch (SQLException e) {
            logger.error("STUDENT", "getStudentsByDeptAndSem error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    /** Total count of active students. */
    public int getTotalStudentCount() {
        String sql = "SELECT COUNT(*) FROM students WHERE is_active = TRUE";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            logger.error("STUDENT", "Count error: " + e.getMessage());
        }
        return 0;
    }

    /** Count per department - returns [deptName, count] rows. */
    public List<Object[]> getStudentCountByDepartment() {
        String sql = """
                SELECT d.name, COUNT(s.id) AS cnt
                FROM departments d
                LEFT JOIN students s ON d.id = s.department_id AND s.is_active = TRUE
                GROUP BY d.id, d.name
                ORDER BY cnt DESC
                """;
        List<Object[]> result = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) result.add(new Object[]{rs.getString(1), rs.getInt(2)});
        } catch (SQLException e) {
            logger.error("STUDENT", "getCountByDept error: " + e.getMessage());
        }
        return result;
    }

    // ----------------------------------------------------------------
    // UPDATE
    // ----------------------------------------------------------------

    /**
     * Updates an existing student record.
     *
     * @param student student with updated fields (id must be set)
     * @return true if successful
     */
    public boolean updateStudent(Student student) {
        String sql = """
                UPDATE students SET
                    full_name = ?, email = ?, phone = ?,
                    department_id = ?, semester = ?, section = ?,
                    cgpa = ?, admission_date = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setStudentParams(ps, student);
            ps.setInt(9, student.getId());
            boolean ok = ps.executeUpdate() > 0;
            if (ok) logger.info("STUDENT", "Updated student id=" + student.getId());
            return ok;
        } catch (SQLException e) {
            logger.error("STUDENT", "Update student failed: " + e.getMessage());
        }
        return false;
    }

    // ----------------------------------------------------------------
    // DELETE (soft delete)
    // ----------------------------------------------------------------

    /**
     * Soft-deletes a student (sets is_active = false).
     *
     * @param studentId primary key
     * @return true if successful
     */
    public boolean deleteStudent(int studentId) {
        String sql = "UPDATE students SET is_active = FALSE WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, studentId);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) logger.info("STUDENT", "Soft-deleted student id=" + studentId);
            return ok;
        } catch (SQLException e) {
            logger.error("STUDENT", "Delete student failed: " + e.getMessage());
        }
        return false;
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private void setStudentParams(PreparedStatement ps, Student s) throws SQLException {
        ps.setString(1, s.getStudentId());
        ps.setString(2, s.getFullName());
        ps.setString(3, s.getEmail());
        ps.setString(4, s.getPhone());
        ps.setInt(5, s.getDepartmentId());
        ps.setInt(6, s.getSemester());
        ps.setString(7, s.getSection());
        ps.setDouble(8, s.getCgpa());
        ps.setDate(9, Date.valueOf(s.getAdmissionDate() != null
                ? s.getAdmissionDate() : LocalDate.now()));
    }

    private List<Student> queryStudents(String sql) {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return mapStudents(rs);
        } catch (SQLException e) {
            logger.error("STUDENT", "Query error: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private List<Student> queryStudents(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return mapStudents(rs);
        }
    }

    private List<Student> mapStudents(ResultSet rs) throws SQLException {
        List<Student> list = new ArrayList<>();
        while (rs.next()) list.add(mapStudent(rs));
        return list;
    }

    private Student mapStudent(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getInt("id"));
        s.setStudentId(rs.getString("student_id"));
        s.setFullName(rs.getString("full_name"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setDepartmentId(rs.getInt("department_id"));
        s.setDepartmentName(rs.getString("dept_name"));
        s.setSemester(rs.getInt("semester"));
        s.setSection(rs.getString("section"));
        s.setCgpa(rs.getDouble("cgpa"));
        s.setActive(rs.getBoolean("is_active"));
        Date admDate = rs.getDate("admission_date");
        if (admDate != null) s.setAdmissionDate(admDate.toLocalDate());
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) s.setCreatedAt(ts.toLocalDateTime());
        return s;
    }
}
