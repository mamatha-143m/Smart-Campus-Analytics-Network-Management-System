package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.User;
import com.smartcampus.utils.AppLogger;
import com.smartcampus.utils.SessionManager;
import com.smartcampus.utils.ValidationUtils;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * AuthService - handles user authentication, password hashing, and session management.
 *
 * @author Smart Campus Team
 */
public class AuthService {

    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;

    public AuthService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Authenticates a user with username and plain-text password.
     *
     * @param username plain username
     * @param password plain password
     * @return authenticated User, or null if invalid
     */
    public User authenticate(String username, String password) {
        if (ValidationUtils.isNullOrBlank(username) || ValidationUtils.isNullOrBlank(password)) {
            logger.warn("AUTH", "Login attempt with blank credentials");
            return null;
        }

        String sql = "SELECT id, username, password, role, full_name, email, is_active FROM users WHERE username = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    logger.warn("AUTH", "Login failed - user not found: " + username);
                    return null;
                }

                String storedHash = rs.getString("password");
                boolean isActive  = rs.getBoolean("is_active");

                if (!isActive) {
                    logger.warn("AUTH", "Login failed - account inactive: " + username);
                    return null;
                }

                if (!BCrypt.checkpw(password, storedHash)) {
                    logger.warn("AUTH", "Login failed - wrong password for: " + username);
                    return null;
                }

                // Build user object
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setUsername(rs.getString("username"));
                user.setRole(User.Role.valueOf(rs.getString("role")));
                user.setFullName(rs.getString("full_name"));
                user.setEmail(rs.getString("email"));
                user.setActive(true);

                // Update last_login
                updateLastLogin(user.getId());

                // Create session
                SessionManager.getInstance().login(user);
                logger.info("AUTH", "Login successful: " + username + " [" + user.getRole() + "]");

                return user;
            }
        } catch (SQLException e) {
            logger.error("AUTH", "Authentication error: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Registers a new user with a hashed password.
     *
     * @param username  desired username
     * @param plainPass plain-text password
     * @param role      user role
     * @param fullName  display name
     * @param email     email address
     * @return true if registration succeeded
     */
    public boolean register(String username, String plainPass, String role,
                            String fullName, String email) {
        if (!ValidationUtils.isValidUsername(username)
                || !ValidationUtils.isValidPassword(plainPass)
                || ValidationUtils.isNullOrBlank(fullName)
                || !ValidationUtils.isValidEmail(email)) {
            logger.warn("AUTH", "Registration failed - invalid input for: " + username);
            return false;
        }

        String hashed = BCrypt.hashpw(plainPass, BCrypt.gensalt(10));
        String sql = "INSERT INTO users (username, password, role, full_name, email) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hashed);
            ps.setString(3, role);
            ps.setString(4, fullName.trim());
            ps.setString(5, email.trim());
            ps.executeUpdate();
            logger.info("AUTH", "New user registered: " + username + " [" + role + "]");
            return true;
        } catch (SQLException e) {
            logger.error("AUTH", "Registration error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Changes a user's password after verifying the old password.
     */
    public boolean changePassword(int userId, String oldPass, String newPass) {
        String selectSql = "SELECT password FROM users WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return false;
                if (!BCrypt.checkpw(oldPass, rs.getString("password"))) return false;
            }
        } catch (SQLException e) {
            logger.error("AUTH", "Password change error: " + e.getMessage());
            return false;
        }

        String updateSql = "UPDATE users SET password = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, BCrypt.hashpw(newPass, BCrypt.gensalt(10)));
            ps.setInt(2, userId);
            ps.executeUpdate();
            logger.info("AUTH", "Password changed for userId=" + userId);
            return true;
        } catch (SQLException e) {
            logger.error("AUTH", "Password update error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Logs out the current session.
     */
    public void logout() {
        User user = SessionManager.getInstance().getCurrentUser();
        if (user != null) logger.info("AUTH", "Logout: " + user.getUsername());
        SessionManager.getInstance().logout();
    }

    // ----------------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------------

    private void updateLastLogin(int userId) {
        String sql = "UPDATE users SET last_login = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.warn("AUTH", "Could not update last_login: " + e.getMessage());
        }
    }
}
