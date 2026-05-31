package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * Department model.
 */
public class Department {
    private int    id;
    private String name;
    private String code;
    private String hodName;
    private LocalDateTime createdAt;

    public Department() {}
    public Department(int id, String name, String code) {
        this.id = id; this.name = name; this.code = code;
    }

    public int getId()                        { return id; }
    public void setId(int id)                 { this.id = id; }
    public String getName()                   { return name; }
    public void setName(String name)          { this.name = name; }
    public String getCode()                   { return code; }
    public void setCode(String code)          { this.code = code; }
    public String getHodName()                { return hodName; }
    public void setHodName(String hodName)    { this.hodName = hodName; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }

    @Override public String toString()        { return name; }
}
