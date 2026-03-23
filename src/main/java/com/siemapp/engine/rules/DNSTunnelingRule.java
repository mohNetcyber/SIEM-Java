package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects DNS tunneling and DNS-based exfiltration attempts
 */
public class DNSTunnelingRule implements DetectionRule {
    
    @Override
    public String getRuleId() {
        return "RULE_017";
    }
    
    @Override
    public String getRuleName() {
        return "DNS Tunneling Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects DNS tunneling and DNS-based data exfiltration";
    }
    
    @Override
    public int getPriority() {
        return 90;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        Integer port = log.getPort();
        
        boolean isDNSPort = port != null && port == 53;
        boolean isDNSTunneling = action.contains("DNS_TUNNEL") || 
                                 action.contains("DNS_EXFIL") ||
                                 action.contains("IODINE") ||
                                 action.contains("DNSCAT") ||
                                 action.contains("DNS_ABUSE");
        
        // Also check for unusual DNS patterns (high volume on port 53)
        boolean highDNSVolume = isDNSPort && context.getTrafficCount(srcIp) > 50;
        
        if ((isDNSTunneling || (highDNSVolume && context.isKnownMalicious(srcIp))) && 
            context.canCreateAlert("DNS_TUNNELING", srcIp)) {
            
            return Optional.of(AlertResult.builder()
                .type("DNS_TUNNELING")
                .sourceIp(srcIp)
                .severity("High")
                .description(String.format(
                    "DNS tunneling/exfiltration detected from IP %s",
                    srcIp))
                .ruleId(getRuleId())
                .confidenceScore(isDNSTunneling ? 0.9 : 0.7)
                .addMetadata("action", action)
                .addMetadata("port", port)
                .build());
        }
        
        return Optional.empty();
    }
}
