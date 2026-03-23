package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects unauthorized access and access control violations
 */
public class UnauthorizedAccessRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_012";
    }
    
    @Override
    public String getRuleName() {
        return "Unauthorized Access Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects unauthorized access attempts and access control violations";
    }
    
    @Override
    public int getPriority() {
        return 75;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        boolean isUnauthorized = action.contains("UNAUTHORIZED") || 
                                 action.contains("ACCESS_DENIED") || 
                                 action.contains("FORBIDDEN") ||
                                 action.contains("PERMISSION_DENIED") ||
                                 action.contains("403") ||
                                 action.contains("401");
        
        if (isUnauthorized && context.canCreateAlert("UNAUTHORIZED_ACCESS", srcIp)) {
            return Optional.of(AlertResult.builder()
                .type("UNAUTHORIZED_ACCESS")
                .sourceIp(srcIp)
                .severity("Medium")
                .description(String.format(
                    "Unauthorized access attempt from IP %s to port %d",
                    srcIp, log.getPort()))
                .ruleId(getRuleId())
                .confidenceScore(0.8)
                .addMetadata("action", action)
                .addMetadata("port", log.getPort())
                .build());
        }
        
        return Optional.empty();
    }
}
