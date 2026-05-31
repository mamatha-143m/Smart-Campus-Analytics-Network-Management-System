package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * Subject/Course model.
 */
public class Subject {
    private int    id;
    private String subjectCode;
    private String subjectName;
    private int    departmentId;
    private String departmentName;
    private int    semester;
    private int    credits;
    private Integer facultyId;
    private String facultyName;
    private LocalDateTime createdAt;

    public Subject() {}
    public Subject(String code, String name, int deptId, int semester, int credits) {
        this.subjectCode = code; this.subjectName = name;
        this.departmentId = deptId; this.semester = semester; this.credits = credits;
    }

    public int getId()                           { return id; }
    public void setId(int id)                    { this.id = id; }
    public String getSubjectCode()               { return subjectCode; }
    public void setSubjectCode(String v)         { this.subjectCode = v; }
    public String getSubjectName()               { return subjectName; }
    public void setSubjectName(String v)         { this.subjectName = v; }
    public int getDepartmentId()                 { return departmentId; }
    public void setDepartmentId(int v)           { this.departmentId = v; }
    public String getDepartmentName()            { return departmentName; }
    public void setDepartmentName(String v)      { this.departmentName = v; }
    public int getSemester()                     { return semester; }
    public void setSemester(int v)               { this.semester = v; }
    public int getCredits()                      { return credits; }
    public void setCredits(int v)                { this.credits = v; }
    public Integer getFacultyId()                { return facultyId; }
    public void setFacultyId(Integer v)          { this.facultyId = v; }
    public String getFacultyName()               { return facultyName; }
    public void setFacultyName(String v)         { this.facultyName = v; }
    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime v)    { this.createdAt = v; }

    @Override public String toString()           { return subjectCode + " - " + subjectName; }
}
