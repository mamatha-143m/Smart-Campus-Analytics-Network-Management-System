package com.smartcampus.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Attendance record for a student in a subject on a given date.
 */
public class Attendance {

    public enum Status { PRESENT, ABSENT, LATE, EXCUSED }

    private int       id;
    private int       studentId;
    private String    studentName;
    private String    studentCode;
    private int       subjectId;
    private String    subjectName;
    private LocalDate attendanceDate;
    private Status    status;
    private Integer   markedBy;
    private String    markedByName;
    private String    remarks;
    private LocalDateTime createdAt;

    public Attendance() {}

    public Attendance(int studentId, int subjectId, LocalDate date, Status status) {
        this.studentId = studentId; this.subjectId = subjectId;
        this.attendanceDate = date; this.status = status;
    }

    public int getId()                           { return id; }
    public void setId(int id)                    { this.id = id; }
    public int getStudentId()                    { return studentId; }
    public void setStudentId(int v)              { this.studentId = v; }
    public String getStudentName()               { return studentName; }
    public void setStudentName(String v)         { this.studentName = v; }
    public String getStudentCode()               { return studentCode; }
    public void setStudentCode(String v)         { this.studentCode = v; }
    public int getSubjectId()                    { return subjectId; }
    public void setSubjectId(int v)              { this.subjectId = v; }
    public String getSubjectName()               { return subjectName; }
    public void setSubjectName(String v)         { this.subjectName = v; }
    public LocalDate getAttendanceDate()         { return attendanceDate; }
    public void setAttendanceDate(LocalDate v)   { this.attendanceDate = v; }
    public Status getStatus()                    { return status; }
    public void setStatus(Status v)              { this.status = v; }
    public Integer getMarkedBy()                 { return markedBy; }
    public void setMarkedBy(Integer v)           { this.markedBy = v; }
    public String getMarkedByName()              { return markedByName; }
    public void setMarkedByName(String v)        { this.markedByName = v; }
    public String getRemarks()                   { return remarks; }
    public void setRemarks(String v)             { this.remarks = v; }
    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime v)    { this.createdAt = v; }
}
