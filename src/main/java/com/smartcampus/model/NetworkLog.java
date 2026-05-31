package com.smartcampus.model;

import java.time.LocalDateTime;

/**
 * NetworkLog model for simulated network monitoring data.
 */
public class NetworkLog {

    public enum Priority { HIGH, MEDIUM, LOW }
    public enum Status   { ACTIVE, IDLE, BLOCKED }

    private int          id;
    private Integer      userId;
    private String       username;
    private String       ipAddress;
    private double       bandwidthUsed;  // MB
    private Priority     priority;
    private String       protocol;
    private Status       status;
    private LocalDateTime logTime;

    public NetworkLog() {}
    public NetworkLog(String ip, double bandwidth, Priority priority, String protocol, Status status) {
        this.ipAddress     = ip;
        this.bandwidthUsed = bandwidth;
        this.priority      = priority;
        this.protocol      = protocol;
        this.status        = status;
    }

    public int getId()                          { return id; }
    public void setId(int id)                   { this.id = id; }
    public Integer getUserId()                  { return userId; }
    public void setUserId(Integer v)            { this.userId = v; }
    public String getUsername()                 { return username; }
    public void setUsername(String v)           { this.username = v; }
    public String getIpAddress()                { return ipAddress; }
    public void setIpAddress(String v)          { this.ipAddress = v; }
    public double getBandwidthUsed()            { return bandwidthUsed; }
    public void setBandwidthUsed(double v)      { this.bandwidthUsed = v; }
    public Priority getPriority()               { return priority; }
    public void setPriority(Priority v)         { this.priority = v; }
    public String getProtocol()                 { return protocol; }
    public void setProtocol(String v)           { this.protocol = v; }
    public Status getStatus()                   { return status; }
    public void setStatus(Status v)             { this.status = v; }
    public LocalDateTime getLogTime()           { return logTime; }
    public void setLogTime(LocalDateTime v)     { this.logTime = v; }
}
