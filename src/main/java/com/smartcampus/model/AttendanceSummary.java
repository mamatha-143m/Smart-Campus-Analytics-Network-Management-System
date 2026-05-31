package com.smartcampus.model;

/**
 * DTO for attendance summary per student per subject.
 * Used in analytics and prediction modules.
 */
public class AttendanceSummary {

    private int    studentId;
    private String studentCode;
    private String studentName;
    private int    subjectId;
    private String subjectName;
    private int    totalClasses;
    private int    presentCount;
    private int    absentCount;
    private double attendancePercent;
    private String riskLevel;   // "SAFE", "WARNING", "CRITICAL"

    public AttendanceSummary() {}

    public AttendanceSummary(int studentId, String studentCode, String studentName,
                             int subjectId, String subjectName,
                             int totalClasses, int presentCount) {
        this.studentId      = studentId;
        this.studentCode    = studentCode;
        this.studentName    = studentName;
        this.subjectId      = subjectId;
        this.subjectName    = subjectName;
        this.totalClasses   = totalClasses;
        this.presentCount   = presentCount;
        this.absentCount    = totalClasses - presentCount;
        this.attendancePercent = totalClasses > 0
                ? (presentCount * 100.0 / totalClasses) : 0.0;
        this.riskLevel = computeRisk(this.attendancePercent);
    }

    private String computeRisk(double pct) {
        if (pct >= 75) return "SAFE";
        if (pct >= 60) return "WARNING";
        return "CRITICAL";
    }

    // Getters & Setters
    public int getStudentId()                      { return studentId; }
    public void setStudentId(int v)                { this.studentId = v; }
    public String getStudentCode()                 { return studentCode; }
    public void setStudentCode(String v)           { this.studentCode = v; }
    public String getStudentName()                 { return studentName; }
    public void setStudentName(String v)           { this.studentName = v; }
    public int getSubjectId()                      { return subjectId; }
    public void setSubjectId(int v)                { this.subjectId = v; }
    public String getSubjectName()                 { return subjectName; }
    public void setSubjectName(String v)           { this.subjectName = v; }
    public int getTotalClasses()                   { return totalClasses; }
    public void setTotalClasses(int v)             { this.totalClasses = v; }
    public int getPresentCount()                   { return presentCount; }
    public void setPresentCount(int v)             { this.presentCount = v; }
    public int getAbsentCount()                    { return absentCount; }
    public void setAbsentCount(int v)              { this.absentCount = v; }
    public double getAttendancePercent()           { return attendancePercent; }
    public void setAttendancePercent(double v)     {
        this.attendancePercent = v;
        this.riskLevel = computeRisk(v);
    }
    public String getRiskLevel()                   { return riskLevel; }
    public void setRiskLevel(String v)             { this.riskLevel = v; }

    public String getFormattedPercent()            {
        return String.format("%.1f%%", attendancePercent);
    }
}
