package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects lateral movement attempts within the network
 */
public class LateralMovementRule implements DetectionRule {
    
    private final int destinationThreshold;
    
    public LateralMovementRule(int destinationThreshold) {
        this.destinationThreshold = destinationThreshold;
    }
    
    public LateralMovementRule() {
        this(10);
    }
    
    @Override
    public String getRuleId() {
        return "RULE_007";
    }
    
    @Override
    public String getRuleName() {
        return "Lateral Movement Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects suspicious lateral movement patterns within the network";
    }
    
    @Override
    public int getPriority() {
        return 80;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String srcIp = log.getSrcIP();
        String dstIp = log.getDstIP();
        String action = log.getAction().toUpperCase();
        
        // Track destination access
        context.trackDestination(srcIp, dstIp);
        
        int uniqueDestinations = context.getUniqueDestinations(srcIp);
        
        // Check for explicit lateral movement indicators
        boolean explicitLateralMovement = action.contains("LATERAL") || 
                                          action.contains("PIVOT") ||
                                          action.contains("PASS_THE_HASH") ||
                                          action.contains("MIMIKATZ");
        
        // Check for implicit lateral movement (many destinations from internal IP)
        boolean implicitLateralMovement = uniqueDestinations >= destinationThreshold && 
                                          isInternalIp(srcIp);
        
        if ((explicitLateralMovement || implicitLateralMovement) && 
            context.canCreateAlert("LATERAL_MOVEMENT", srcIp)) {
            
            String severity = explicitLateralMovement ? "Critical" : "High";
            double confidence = explicitLateralMovement ? 0.95 : 0.7;
            
            return Optional.of(AlertResult.builder()
                .type("LATERAL_MOVEMENT")
                .sourceIp(srcIp)
                .severity(severity)
                .description(String.format(
                    "Lateral movement detected: IP %s accessed %d unique destinations",
                    srcIp, uniqueDestinations))
                .ruleId(getRuleId())
                .confidenceScore(confidence)
                .addMetadata("uniqueDestinations", uniqueDestinations)
                .addMetadata("explicitIndicator", explicitLateralMovement)
                .build());
        }
        
        return Optional.empty();
    }
    
    private boolean isInternalIp(String ip) {
        if (ip == null) return false;
        return ip.startsWith("10.") || 
               ip.startsWith("192.168.") || 
               ip.startsWith("172.16.") || 
               ip.startsWith("172.17.") ||
               ip.startsWith("172.18.") ||
               ip.startsWith("172.19.") ||
               ip.startsWith("172.2") ||
               ip.startsWith("172.30.") ||
               ip.startsWith("172.31.");
    }
}
