package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Detects SQL Injection attempts in log entries
 */
public class SQLInjectionRule implements DetectionRule {
    
    // Common SQL injection patterns
    private static final Pattern[] SQL_PATTERNS = {
        Pattern.compile("(?i)(union\\s+select|select\\s+.*\\s+from)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)('\\s*or\\s+'?\\d*'?\\s*=\\s*'?\\d*)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)(;\\s*drop\\s+table|;\\s*delete\\s+from)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)(--\\s*$|/\\*.*\\*/)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?i)(\\bexec\\b|\\bexecute\\b|\\bxp_)", Pattern.CASE_INSENSITIVE)
    };
    
    @Override
    public String getRuleId() {
        return "RULE_003";
    }
    
    @Override
    public String getRuleName() {
        return "SQL Injection Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects SQL injection attempts in network traffic";
    }
    
    @Override
    public int getPriority() {
        return 100;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        if (action.contains("SQL_INJECTION") || action.contains("SQLI") || 
            action.contains("SQL_ATTACK") || action.contains("DATABASE_ATTACK")) {
            
            if (context.canCreateAlert("SQL_INJECTION", srcIp)) {
                return Optional.of(AlertResult.builder()
                    .type("SQL_INJECTION")
                    .sourceIp(srcIp)
                    .severity("Critical")
                    .description(String.format(
                        "SQL Injection attempt detected from IP %s targeting port %d",
                        srcIp, log.getPort()))
                    .ruleId(getRuleId())
                    .confidenceScore(0.95)
                    .addMetadata("targetPort", log.getPort())
                    .addMetadata("action", action)
                    .build());
            }
        }
        
        return Optional.empty();
    }
}
