package com.siemapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class LogRequest {

    @JsonProperty("deviceId")
    private Long deviceId;

    @JsonProperty("deviceName")
    private String deviceName;

    @JsonProperty("srcIP")
    private String srcIP;

    @JsonProperty("dstIP")
    private String dstIP;

    @JsonProperty("port")
    private Integer port;

    @JsonProperty("action")
    private String action;

    @JsonProperty("severity")
    private String severity;

    // Getters / Setters
    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public String getSrcIP() { return srcIP; }
    public void setSrcIP(String srcIP) { this.srcIP = srcIP; }

    public String getDstIP() { return dstIP; }
    public void setDstIP(String dstIP) { this.dstIP = dstIP; }

    public Integer getPort() { return port; }
    public void setPort(Integer port) { this.port = port; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
}