package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * Alert model for student attendance/performance alerts.
 */
public class Alert {

    public enum AlertType { LOW_ATTENDANCE, CRITICAL_ATTENDANCE, PERFORMANCE, NETWORK }

    private int       id;
    private int       studentId;
    private String    studentName;
    private String    studentCode;
    private AlertType alertType;
    private String    message;
    private boolean   isResolved;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    public Alert() {}
    public Alert(int studentId, AlertType type, String message) {
        this.studentId = studentId; this.alertType = type; this.message = message;
    }

    public int getId()                         { return id; }
    public void setId(int id)                  { this.id = id; }
    public int getStudentId()                  { return studentId; }
    public void setStudentId(int v)            { this.studentId = v; }
    public String getStudentName()             { return studentName; }
    public void setStudentName(String v)       { this.studentName = v; }
    public String getStudentCode()             { return studentCode; }
    public void setStudentCode(String v)       { this.studentCode = v; }
    public AlertType getAlertType()            { return alertType; }
    public void setAlertType(AlertType v)      { this.alertType = v; }
    public String getMessage()                 { return message; }
    public void setMessage(String v)           { this.message = v; }
    public boolean isResolved()                { return isResolved; }
    public void setResolved(boolean v)         { this.isResolved = v; }
    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime v)  { this.createdAt = v; }
    public LocalDateTime getResolvedAt()       { return resolvedAt; }
    public void setResolvedAt(LocalDateTime v) { this.resolvedAt = v; }
}
