package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects brute force attacks based on multiple failed login attempts from the same IP
 */
public class BruteForceRule implements DetectionRule {
    
    private final int threshold;
    
    public BruteForceRule(int threshold) {
        this.threshold = threshold;
    }
    
    public BruteForceRule() {
        this(5); // Default threshold
    }
    
    @Override
    public String getRuleId() {
        return "RULE_001";
    }
    
    @Override
    public String getRuleName() {
        return "Brute Force Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects multiple failed login attempts from the same IP address";
    }
    
    @Override
    public int getPriority() {
        return 100;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        if (action.contains("FAILED_LOGIN") || action.contains("AUTH_FAILURE") || 
            action.contains("LOGIN_FAILED") || action.contains("INVALID_CREDENTIALS")) {
            
            int attempts = context.incrementFailedLogins(srcIp);
            
            if (attempts >= threshold && context.canCreateAlert("BRUTE_FORCE", srcIp)) {
                // Calculate confidence based on attempt count
                double confidence = Math.min(1.0, 0.5 + (attempts - threshold) * 0.1);
                
                return Optional.of(AlertResult.builder()
                    .type("BRUTE_FORCE")
                    .sourceIp(srcIp)
                    .severity(attempts >= threshold * 2 ? "Critical" : "High")
                    .description(String.format(
                        "Brute force attack detected: %d failed login attempts from IP %s", 
                        attempts, srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(confidence)
                    .addMetadata("attempts", attempts)
                    .addMetadata("threshold", threshold)
                    .build());
            }
        }
        
        return Optional.empty();
    }
}
