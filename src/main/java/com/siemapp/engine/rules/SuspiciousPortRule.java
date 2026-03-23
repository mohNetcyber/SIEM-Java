package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Detects suspicious access to commonly attacked ports
 */
public class SuspiciousPortRule implements DetectionRule {
    
    private final Set<Integer> suspiciousPorts;
    private final Set<Integer> criticalPorts;
    
    public SuspiciousPortRule() {
        // Common attack target ports
        this.suspiciousPorts = new HashSet<>(Arrays.asList(
            21,    // FTP
            22,    // SSH
            23,    // Telnet
            25,    // SMTP
            53,    // DNS
            110,   // POP3
            135,   // MSRPC
            139,   // NetBIOS
            445,   // SMB
            1433,  // MSSQL
            1434,  // MSSQL Browser
            3306,  // MySQL
            3389,  // RDP
            5432,  // PostgreSQL
            5900,  // VNC
            6379,  // Redis
            27017, // MongoDB
            8080,  // HTTP Proxy
            8443   // HTTPS Alt
        ));
        
        // Critical ports that warrant higher severity
        this.criticalPorts = new HashSet<>(Arrays.asList(
            22,    // SSH
            3389,  // RDP
            445,   // SMB
            1433,  // MSSQL
            3306,  // MySQL
            5432   // PostgreSQL
        ));
    }
    
    @Override
    public String getRuleId() {
        return "RULE_009";
    }
    
    @Override
    public String getRuleName() {
        return "Suspicious Port Access Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects access attempts to commonly targeted attack ports";
    }
    
    @Override
    public int getPriority() {
        return 60;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        Integer port = log.getPort();
        if (port == null) return Optional.empty();
        
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        // Only alert on denied/dropped access or if IP is already known malicious
        boolean isDenied = action.equals("DENY") || action.equals("DROP") || action.equals("BLOCK");
        boolean isKnownMalicious = context.isKnownMalicious(srcIp);
        
        if (suspiciousPorts.contains(port) && (isDenied || isKnownMalicious) && 
            context.canCreateAlert("SUSPICIOUS_PORT", srcIp)) {
            
            String severity = criticalPorts.contains(port) ? "High" : "Medium";
            String portName = getPortName(port);
            
            return Optional.of(AlertResult.builder()
                .type("SUSPICIOUS_PORT")
                .sourceIp(srcIp)
                .severity(severity)
                .description(String.format(
                    "Suspicious access attempt to %s (port %d) from IP %s",
                    portName, port, srcIp))
                .ruleId(getRuleId())
                .confidenceScore(isKnownMalicious ? 0.9 : 0.7)
                .addMetadata("port", port)
                .addMetadata("portName", portName)
                .addMetadata("isCritical", criticalPorts.contains(port))
                .build());
        }
        
        return Optional.empty();
    }
    
    private String getPortName(int port) {
        return switch (port) {
            case 21 -> "FTP";
            case 22 -> "SSH";
            case 23 -> "Telnet";
            case 25 -> "SMTP";
            case 53 -> "DNS";
            case 110 -> "POP3";
            case 135 -> "MSRPC";
            case 139 -> "NetBIOS";
            case 445 -> "SMB";
            case 1433 -> "MSSQL";
            case 1434 -> "MSSQL Browser";
            case 3306 -> "MySQL";
            case 3389 -> "RDP";
            case 5432 -> "PostgreSQL";
            case 5900 -> "VNC";
            case 6379 -> "Redis";
            case 27017 -> "MongoDB";
            case 8080 -> "HTTP Proxy";
            case 8443 -> "HTTPS Alt";
            default -> "Unknown Service";
        };
    }
}
