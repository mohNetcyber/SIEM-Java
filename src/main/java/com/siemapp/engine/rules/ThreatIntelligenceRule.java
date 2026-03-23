package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects known malicious IPs from threat intelligence feeds
 */
public class ThreatIntelligenceRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_011";
    }
    
    @Override
    public String getRuleName() {
        return "Threat Intelligence Match";
    }
    
    @Override
    public String getDescription() {
        return "Detects traffic from known malicious IP addresses";
    }
    
    @Override
    public int getPriority() {
        return 120; // Highest priority - check first
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String srcIp = log.getSrcIP();
        
        // Skip whitelisted IPs
        if (context.isWhitelisted(srcIp)) {
            return Optional.empty();
        }
        
        if (context.isKnownMalicious(srcIp) && context.canCreateAlert("THREAT_INTEL", srcIp)) {
            return Optional.of(AlertResult.builder()
                .type("THREAT_INTEL")
                .sourceIp(srcIp)
                .severity("Critical")
                .description(String.format(
                    "Traffic from known malicious IP %s detected: %s",
                    srcIp, log.getAction()))
                .ruleId(getRuleId())
                .confidenceScore(0.98)
                .addMetadata("action", log.getAction())
                .addMetadata("destination", log.getDstIP())
                .addMetadata("port", log.getPort())
                .build());
        }
        
        return Optional.empty();
    }
}
