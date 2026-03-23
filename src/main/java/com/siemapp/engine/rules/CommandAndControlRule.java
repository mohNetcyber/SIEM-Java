package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects Command and Control (C2) communication patterns
 */
public class CommandAndControlRule implements DetectionRule {
    
    // Common C2 ports
    private static final int[] C2_PORTS = {4444, 5555, 6666, 7777, 8888, 9999, 1337, 31337};
    
    @Override
    public String getRuleId() {
        return "RULE_015";
    }
    
    @Override
    public String getRuleName() {
        return "Command & Control Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects potential Command and Control communication patterns";
    }
    
    @Override
    public int getPriority() {
        return 100;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        Integer port = log.getPort();
        
        boolean isC2Action = action.contains("C2") || 
                             action.contains("COMMAND_CONTROL") ||
                             action.contains("BEACON") ||
                             action.contains("CALLBACK") ||
                             action.contains("REVERSE_SHELL");
        
        boolean isC2Port = false;
        if (port != null) {
            for (int c2Port : C2_PORTS) {
                if (port == c2Port) {
                    isC2Port = true;
                    break;
                }
            }
        }
        
        // Higher confidence if both action and port match
        if ((isC2Action || (isC2Port && context.isKnownMalicious(srcIp))) && 
            context.canCreateAlert("C2_COMMUNICATION", srcIp)) {
            
            double confidence = isC2Action ? 0.9 : 0.7;
            
            return Optional.of(AlertResult.builder()
                .type("C2_COMMUNICATION")
                .sourceIp(srcIp)
                .severity("Critical")
                .description(String.format(
                    "Potential Command & Control communication detected from IP %s on port %d",
                    srcIp, port))
                .ruleId(getRuleId())
                .confidenceScore(confidence)
                .addMetadata("port", port)
                .addMetadata("action", action)
                .addMetadata("isKnownMalicious", context.isKnownMalicious(srcIp))
                .build());
        }
        
        return Optional.empty();
    }
}
