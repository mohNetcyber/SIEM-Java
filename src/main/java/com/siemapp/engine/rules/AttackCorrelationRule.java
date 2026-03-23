package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.List;
import java.util.Optional;

/**
 * Detects multi-stage attack patterns through action correlation
 */
public class AttackCorrelationRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_010";
    }
    
    @Override
    public String getRuleName() {
        return "Attack Pattern Correlation";
    }
    
    @Override
    public String getDescription() {
        return "Correlates multiple events to detect sophisticated multi-stage attacks";
    }
    
    @Override
    public int getPriority() {
        return 110;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        // Track action for correlation
        context.trackAction(srcIp, action);
        
        List<String> recentActions = context.getRecentActions(srcIp);
        
        // Pattern 1: Reconnaissance -> Exploitation -> Lateral Movement
        if (context.hasActionPattern(srcIp, "SCAN", "LOGIN", "ACCESS") ||
            context.hasActionPattern(srcIp, "PROBE", "EXPLOIT", "PRIVILEGE")) {
            
            if (context.canCreateAlert("ATTACK_CHAIN", srcIp)) {
                return Optional.of(AlertResult.builder()
                    .type("ATTACK_CHAIN")
                    .sourceIp(srcIp)
                    .severity("Critical")
                    .description(String.format(
                        "Multi-stage attack detected from IP %s: Reconnaissance followed by exploitation",
                        srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(0.85)
                    .addMetadata("pattern", "Recon -> Exploit")
                    .addMetadata("actionCount", recentActions.size())
                    .build());
            }
        }
        
        // Pattern 2: Failed logins followed by successful login (credential stuffing success)
        if (context.hasActionPattern(srcIp, "FAILED_LOGIN", "FAILED_LOGIN", "LOGIN_SUCCESS") ||
            context.hasActionPattern(srcIp, "AUTH_FAILURE", "AUTH_FAILURE", "AUTH_SUCCESS")) {
            
            if (context.canCreateAlert("CREDENTIAL_COMPROMISE", srcIp)) {
                return Optional.of(AlertResult.builder()
                    .type("CREDENTIAL_COMPROMISE")
                    .sourceIp(srcIp)
                    .severity("Critical")
                    .description(String.format(
                        "Possible credential compromise: Multiple failed logins followed by success from IP %s",
                        srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(0.9)
                    .addMetadata("pattern", "Brute Force Success")
                    .build());
            }
        }
        
        // Pattern 3: Privilege escalation pattern
        if (context.hasActionPattern(srcIp, "LOGIN", "PRIVILEGE", "ADMIN") ||
            context.hasActionPattern(srcIp, "ACCESS", "ESCALAT", "ROOT")) {
            
            if (context.canCreateAlert("PRIVILEGE_ESCALATION", srcIp)) {
                return Optional.of(AlertResult.builder()
                    .type("PRIVILEGE_ESCALATION")
                    .sourceIp(srcIp)
                    .severity("Critical")
                    .description(String.format(
                        "Privilege escalation pattern detected from IP %s",
                        srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(0.88)
                    .addMetadata("pattern", "Privilege Escalation")
                    .build());
            }
        }
        
        // Pattern 4: Data exfiltration pattern (access followed by large transfer)
        if (context.hasActionPattern(srcIp, "ACCESS", "DOWNLOAD") ||
            context.hasActionPattern(srcIp, "DATABASE", "EXPORT") ||
            context.hasActionPattern(srcIp, "QUERY", "TRANSFER")) {
            
            if (context.canCreateAlert("DATA_EXFILTRATION", srcIp)) {
                return Optional.of(AlertResult.builder()
                    .type("DATA_EXFILTRATION")
                    .sourceIp(srcIp)
                    .severity("High")
                    .description(String.format(
                        "Possible data exfiltration pattern detected from IP %s",
                        srcIp))
                    .ruleId(getRuleId())
                    .confidenceScore(0.75)
                    .addMetadata("pattern", "Access -> Transfer")
                    .build());
            }
        }
        
        return Optional.empty();
    }
}
