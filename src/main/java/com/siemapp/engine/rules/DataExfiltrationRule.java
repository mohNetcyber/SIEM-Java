package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects data exfiltration attempts
 */
public class DataExfiltrationRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_013";
    }
    
    @Override
    public String getRuleName() {
        return "Data Exfiltration Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects potential data exfiltration and data leak attempts";
    }
    
    @Override
    public int getPriority() {
        return 95;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        
        boolean isExfiltration = action.contains("EXFILTRATION") || 
                                 action.contains("DATA_LEAK") ||
                                 action.contains("DATA_THEFT") ||
                                 action.contains("LARGE_UPLOAD") ||
                                 action.contains("BULK_DOWNLOAD") ||
                                 action.contains("MASS_TRANSFER");
        
        if (isExfiltration && context.canCreateAlert("DATA_EXFILTRATION", srcIp)) {
            // Mark IP as malicious
            context.addMaliciousIp(srcIp);
            
            return Optional.of(AlertResult.builder()
                .type("DATA_EXFILTRATION")
                .sourceIp(srcIp)
                .severity("Critical")
                .description(String.format(
                    "Data exfiltration attempt detected from IP %s", srcIp))
                .ruleId(getRuleId())
                .confidenceScore(0.9)
                .addMetadata("action", action)
                .addMetadata("destination", log.getDstIP())
                .build());
        }
        
        return Optional.empty();
    }
}
