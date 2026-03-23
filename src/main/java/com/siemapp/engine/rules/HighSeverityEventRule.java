package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects high severity events that require immediate attention
 */
public class HighSeverityEventRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_014";
    }
    
    @Override
    public String getRuleName() {
        return "High Severity Event Detection";
    }
    
    @Override
    public String getDescription() {
        return "Catches high and critical severity events for review";
    }
    
    @Override
    public int getPriority() {
        return 40; // Lower priority to let specific rules handle first
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String severity = log.getSeverity() != null ? log.getSeverity().toUpperCase() : "LOW";
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        // Skip if already handled by other rules
        if (action.contains("FAILED_LOGIN") || action.equals("DROP") || action.equals("DENY") ||
            action.contains("SQL") || action.contains("XSS") || action.contains("MALWARE")) {
            return Optional.empty();
        }
        
        if (("HIGH".equals(severity) || "CRITICAL".equals(severity)) && 
            context.canCreateAlert("HIGH_SEVERITY_EVENT", srcIp)) {
            
            String alertSeverity = "CRITICAL".equals(severity) ? "Critical" : "High";
            
            return Optional.of(AlertResult.builder()
                .type("HIGH_SEVERITY_EVENT")
                .sourceIp(srcIp)
                .severity(alertSeverity)
                .description(String.format(
                    "High severity event: %s from IP %s", action, srcIp))
                .ruleId(getRuleId())
                .confidenceScore(0.7)
                .addMetadata("originalSeverity", severity)
                .addMetadata("action", action)
                .build());
        }
        
        return Optional.empty();
    }
}
