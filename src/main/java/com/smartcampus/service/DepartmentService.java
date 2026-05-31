package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.Department;
import com.smartcampus.model.Subject;
import com.smartcampus.utils.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DepartmentService - CRUD for departments.
 */
public class DepartmentService {

    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;

    public DepartmentService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    public List<Department> getAllDepartments() {
        String sql = "SELECT * FROM departments ORDER BY name";
        List<Department> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Department d = new Department();
                d.setId(rs.getInt("id"));
                d.setName(rs.getString("name"));
                d.setCode(rs.getString("code"));
                d.setHodName(rs.getString("hod_name"));
                list.add(d);
            }
        } catch (SQLException e) {
            logger.error("DEPT", "getAllDepartments error: " + e.getMessage());
        }
        return list;
    }

    public Department getDepartmentById(int id) {
        String sql = "SELECT * FROM departments WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Department d = new Department();
                    d.setId(rs.getInt("id"));
                    d.setName(rs.getString("name"));
                    d.setCode(rs.getString("code"));
                    d.setHodName(rs.getString("hod_name"));
                    return d;
                }
            }
        } catch (SQLException e) {
            logger.error("DEPT", "getDepartmentById error: " + e.getMessage());
        }
        return null;
    }
}
