package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects DDoS attacks based on high volume traffic from single or multiple IPs
 */
public class DDoSRule implements DetectionRule {
    
    private final int threshold;
    private final int criticalThreshold;
    
    public DDoSRule(int threshold, int criticalThreshold) {
        this.threshold = threshold;
        this.criticalThreshold = criticalThreshold;
    }
    
    public DDoSRule() {
        this(100, 500);
    }
    
    @Override
    public String getRuleId() {
        return "RULE_004";
    }
    
    @Override
    public String getRuleName() {
        return "DDoS Attack Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects Distributed Denial of Service attacks based on traffic patterns";
    }
    
    @Override
    public int getPriority() {
        return 95;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        String severity = log.getSeverity() != null ? log.getSeverity().toUpperCase() : "LOW";
        
        // Count all traffic, but weight DROP/DENY more heavily
        if (action.equals("DROP") || action.equals("DENY") || action.equals("BLOCK")) {
            int count = context.incrementTrafficCount(srcIp);
            
            // Also use sliding window for more accurate rate detection
            context.recordEvent(srcIp);
            int recentEvents = context.getEventCount(srcIp);
            
            boolean isDDoS = count >= threshold || recentEvents >= threshold / 2 || "CRITICAL".equals(severity);
            
            if (isDDoS && context.canCreateAlert("DDOS", srcIp)) {
                String alertSeverity = count >= criticalThreshold ? "Critical" : "High";
                double confidence = Math.min(1.0, 0.5 + count * 0.005);
                
                return Optional.of(AlertResult.builder()
                    .type("DDOS")
                    .sourceIp(srcIp)
                    .severity(alertSeverity)
                    .description(String.format(
                        "Possible DDoS attack: %d dropped/denied packets from IP %s (rate: %d/window)",
                        count, srcIp, recentEvents))
                    .ruleId(getRuleId())
                    .confidenceScore(confidence)
                    .addMetadata("totalCount", count)
                    .addMetadata("recentRate", recentEvents)
                    .addMetadata("threshold", threshold)
                    .build());
            }
        }
        
        return Optional.empty();
    }
}
