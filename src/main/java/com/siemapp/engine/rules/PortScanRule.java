package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects port scanning activity based on multiple port probes from the same IP
 */
public class PortScanRule implements DetectionRule {
    
    private final int threshold;
    private final int uniquePortsThreshold;
    
    public PortScanRule(int threshold, int uniquePortsThreshold) {
        this.threshold = threshold;
        this.uniquePortsThreshold = uniquePortsThreshold;
    }
    
    public PortScanRule() {
        this(10, 5);
    }
    
    @Override
    public String getRuleId() {
        return "RULE_002";
    }
    
    @Override
    public String getRuleName() {
        return "Port Scan Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects port scanning activity from suspicious IPs";
    }
    
    @Override
    public int getPriority() {
        return 90;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        Integer port = log.getPort();
        
        // Track port access
        context.trackPortAccess(srcIp, port);
        
        boolean isScanAction = action.contains("PORT_PROBE") || action.contains("PORT_SCAN") || 
                               action.contains("SCAN") || action.contains("PROBE");
        
        // Also detect implicit port scanning (many unique ports accessed with DENY/DROP)
        boolean implicitScan = (action.equals("DENY") || action.equals("DROP")) && 
                               context.getUniquePortsAccessed(srcIp) >= uniquePortsThreshold;
        
        if (isScanAction || implicitScan) {
            int scans = context.incrementPortScans(srcIp);
            int uniquePorts = context.getUniquePortsAccessed(srcIp);
            
            if ((scans >= threshold || uniquePorts >= uniquePortsThreshold * 2) && 
                context.canCreateAlert("PORT_SCAN", srcIp)) {
                
                double confidence = Math.min(1.0, 0.6 + uniquePorts * 0.02);
                
                return Optional.of(AlertResult.builder()
                    .type("PORT_SCAN")
                    .sourceIp(srcIp)
                    .severity(uniquePorts >= 20 ? "High" : "Medium")
                    .description(String.format(
                        "Port scanning detected: %d probes across %d unique ports from IP %s",
                        scans, uniquePorts, srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(confidence)
                    .addMetadata("probeCount", scans)
                    .addMetadata("uniquePorts", uniquePorts)
                    .build());
            }
        }
        
        return Optional.empty();
    }
}
