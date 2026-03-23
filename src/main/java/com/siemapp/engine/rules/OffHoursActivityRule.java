package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Detects suspicious activity during off-hours (outside business hours)
 */
public class OffHoursActivityRule implements DetectionRule {
    
    private final LocalTime businessStart;
    private final LocalTime businessEnd;
    
    public OffHoursActivityRule(LocalTime businessStart, LocalTime businessEnd) {
        this.businessStart = businessStart;
        this.businessEnd = businessEnd;
    }
    
    public OffHoursActivityRule() {
        this(LocalTime.of(8, 0), LocalTime.of(18, 0)); // 8 AM to 6 PM
    }
    
    @Override
    public String getRuleId() {
        return "RULE_008";
    }
    
    @Override
    public String getRuleName() {
        return "Off-Hours Activity Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects suspicious activity occurring outside of normal business hours";
    }
    
    @Override
    public int getPriority() {
        return 50;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        LocalDateTime logTime = log.getTime();
        if (logTime == null) return Optional.empty();
        
        LocalTime time = logTime.toLocalTime();
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        String severity = log.getSeverity() != null ? log.getSeverity().toUpperCase() : "LOW";
        
        // Check if it's outside business hours
        boolean isOffHours = time.isBefore(businessStart) || time.isAfter(businessEnd);
        
        // Also check for weekends (assuming log has proper timestamp)
        int dayOfWeek = logTime.getDayOfWeek().getValue();
        boolean isWeekend = dayOfWeek == 6 || dayOfWeek == 7;
        
        // Only alert for sensitive actions during off-hours
        boolean isSensitiveAction = action.contains("LOGIN") || 
                                    action.contains("ACCESS") ||
                                    action.contains("ADMIN") ||
                                    action.contains("PRIVILEGE") ||
                                    action.contains("SUDO") ||
                                    action.contains("ROOT") ||
                                    "HIGH".equals(severity) ||
                                    "CRITICAL".equals(severity);
        
        if ((isOffHours || isWeekend) && isSensitiveAction && 
            context.canCreateAlert("OFF_HOURS_ACTIVITY", srcIp)) {
            
            String timeContext = isWeekend ? "weekend" : "off-hours";
            
            return Optional.of(AlertResult.builder()
                .type("OFF_HOURS_ACTIVITY")
                .sourceIp(srcIp)
                .severity("Medium")
                .description(String.format(
                    "Suspicious %s activity: %s from IP %s at %s",
                    timeContext, action, srcIp, time))
                .ruleId(getRuleId())
                .confidenceScore(0.6)
                .addMetadata("time", time.toString())
                .addMetadata("isWeekend", isWeekend)
                .addMetadata("action", action)
                .build());
        }
        
        return Optional.empty();
    }
}
