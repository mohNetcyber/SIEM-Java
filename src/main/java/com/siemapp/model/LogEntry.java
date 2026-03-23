package com.siemapp.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "log_entries", indexes = {
    @Index(name = "idx_log_time", columnList = "time"),
    @Index(name = "idx_log_src", columnList = "src")
})
public class LogEntry {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime time;

    private String src;

    private String dst;

    private Integer port;

    private String action;

    private String severity;

    @ManyToOne
    @JoinColumn(name = "device_id")
    private Device device;
    
    
    public LogEntry() {}

    public LogEntry(LocalDateTime time, String src, String dst, Integer port, String action, String severity, Device device) {
        this.time = time;
        this.src = src;
        this.dst = dst;
        this.port = port;
        this.action = action;
        this.severity = severity;
        this.device = device;
    }

    // getters & setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getTime() { return time; }
    public void setTime(LocalDateTime time) { this.time = time; }

    public String getSrcIP() { return src; }
    public void setSrcIP(String src) { this.src = src; }

    public String getDstIP() { return dst; }
    public void setDstIP(String dst) { this.dst = dst; }

    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public Device getDevice() { return device; }
    public void setDevice(Device device) { this.device = device; }
}
