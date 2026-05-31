package com.smartcampus.utils;

import com.smartcampus.model.User;

/**
 * SessionManager - Singleton that holds the currently authenticated user.
 * Provides role-based access helpers.
 *
 * @author Smart Campus Team
 */
public class SessionManager {

    private static SessionManager instance;
    private User currentUser;

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    public void login(User user)          { this.currentUser = user; }
    public void logout()                  { this.currentUser = null; }
    public User getCurrentUser()          { return currentUser; }
    public boolean isLoggedIn()           { return currentUser != null; }

    public boolean isAdmin() {
        return isLoggedIn() && currentUser.getRole() == User.Role.ADMIN;
    }
    public boolean isFaculty() {
        return isLoggedIn() && currentUser.getRole() == User.Role.FACULTY;
    }
    public boolean isStudent() {
        return isLoggedIn() && currentUser.getRole() == User.Role.STUDENT;
    }
    public boolean isAdminOrFaculty() {
        return isAdmin() || isFaculty();
    }

    public String getRoleDisplayName() {
        if (!isLoggedIn()) return "Guest";
        return switch (currentUser.getRole()) {
            case ADMIN   -> "Administrator";
            case FACULTY -> "Faculty";
            case STUDENT -> "Student";
        };
    }
}
