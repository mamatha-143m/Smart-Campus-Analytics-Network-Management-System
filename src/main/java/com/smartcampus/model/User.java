package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * User model representing an authenticated system user.
 * Roles: ADMIN, FACULTY, STUDENT
 */
public class User {

    public enum Role { ADMIN, FACULTY, STUDENT }

    private int           id;
    private String        username;
    private String        password;   // BCrypt hash (never stored plain)
    private Role          role;
    private String        fullName;
    private String        email;
    private boolean       isActive;
    private LocalDateTime createdAt;
    private LocalDateTime lastLogin;

    public User() {}

    public User(int id, String username, Role role, String fullName, String email) {
        this.id       = id;
        this.username = username;
        this.role     = role;
        this.fullName = fullName;
        this.email    = email;
        this.isActive = true;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public int getId()                           { return id; }
    public void setId(int id)                    { this.id = id; }

    public String getUsername()                  { return username; }
    public void setUsername(String username)     { this.username = username; }

    public String getPassword()                  { return password; }
    public void setPassword(String password)     { this.password = password; }

    public Role getRole()                        { return role; }
    public void setRole(Role role)               { this.role = role; }

    public String getFullName()                  { return fullName; }
    public void setFullName(String fullName)     { this.fullName = fullName; }

    public String getEmail()                     { return email; }
    public void setEmail(String email)           { this.email = email; }

    public boolean isActive()                    { return isActive; }
    public void setActive(boolean active)        { this.isActive = active; }

    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime t)    { this.createdAt = t; }

    public LocalDateTime getLastLogin()          { return lastLogin; }
    public void setLastLogin(LocalDateTime t)    { this.lastLogin = t; }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "', role=" + role + "}";
    }
}
