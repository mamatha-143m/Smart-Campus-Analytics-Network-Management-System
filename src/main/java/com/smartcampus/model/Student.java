package com.smartcampus.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Student model representing a campus student record.
 */
public class Student {

    private int        id;
    private String     studentId;      // e.g. CS2024001
    private String     fullName;
    private String     email;
    private String     phone;
    private int        departmentId;
    private String     departmentName; // joined field
    private int        semester;
    private String     section;
    private double     cgpa;
    private boolean    isActive;
    private LocalDate  admissionDate;
    private Integer    userId;
    private LocalDateTime createdAt;

    public Student() {}

    public Student(String studentId, String fullName, String email, String phone,
                   int departmentId, int semester, String section,
                   double cgpa, LocalDate admissionDate) {
        this.studentId     = studentId;
        this.fullName      = fullName;
        this.email         = email;
        this.phone         = phone;
        this.departmentId  = departmentId;
        this.semester      = semester;
        this.section       = section;
        this.cgpa          = cgpa;
        this.admissionDate = admissionDate;
        this.isActive      = true;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public int getId()                              { return id; }
    public void setId(int id)                       { this.id = id; }

    public String getStudentId()                    { return studentId; }
    public void setStudentId(String studentId)      { this.studentId = studentId; }

    public String getFullName()                     { return fullName; }
    public void setFullName(String fullName)        { this.fullName = fullName; }

    public String getEmail()                        { return email; }
    public void setEmail(String email)              { this.email = email; }

    public String getPhone()                        { return phone; }
    public void setPhone(String phone)              { this.phone = phone; }

    public int getDepartmentId()                    { return departmentId; }
    public void setDepartmentId(int departmentId)   { this.departmentId = departmentId; }

    public String getDepartmentName()               { return departmentName; }
    public void setDepartmentName(String name)      { this.departmentName = name; }

    public int getSemester()                        { return semester; }
    public void setSemester(int semester)           { this.semester = semester; }

    public String getSection()                      { return section; }
    public void setSection(String section)          { this.section = section; }

    public double getCgpa()                         { return cgpa; }
    public void setCgpa(double cgpa)                { this.cgpa = cgpa; }

    public boolean isActive()                       { return isActive; }
    public void setActive(boolean active)           { this.isActive = active; }

    public LocalDate getAdmissionDate()             { return admissionDate; }
    public void setAdmissionDate(LocalDate date)    { this.admissionDate = date; }

    public Integer getUserId()                      { return userId; }
    public void setUserId(Integer userId)           { this.userId = userId; }

    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void setCreatedAt(LocalDateTime t)       { this.createdAt = t; }

    @Override
    public String toString() {
        return "Student{id=" + studentId + ", name='" + fullName + "', dept=" + departmentName + ", sem=" + semester + "}";
    }
}
