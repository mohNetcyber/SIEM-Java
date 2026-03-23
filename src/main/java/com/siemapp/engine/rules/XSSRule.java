package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects XSS (Cross-Site Scripting) attack attempts
 */
public class XSSRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_005";
    }
    
    @Override
    public String getRuleName() {
        return "XSS Attack Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects Cross-Site Scripting (XSS) attack attempts";
    }
    
    @Override
    public int getPriority() {
        return 85;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        if (action.contains("XSS") || action.contains("CROSS_SITE") || 
            action.contains("SCRIPT_INJECTION") || action.contains("XSS_ATTACK")) {
            
            if (context.canCreateAlert("XSS_ATTACK", srcIp)) {
                return Optional.of(AlertResult.builder()
                    .type("XSS_ATTACK")
                    .sourceIp(srcIp)
                    .severity("High")
                    .description(String.format(
                        "Cross-Site Scripting (XSS) attempt detected from IP %s", srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(0.9)
                    .addMetadata("targetPort", log.getPort())
                    .build());
            }
        }
        
        return Optional.empty();
    }
}
