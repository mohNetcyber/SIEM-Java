package com.siemapp.engine.rules;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionRule;
import com.siemapp.model.LogEntry;

import java.util.Optional;

/**
 * Detects cryptomining and cryptojacking activity
 */
public class CryptominingRule implements DetectionRule {
    
    // Common cryptomining ports
    private static final int[] MINING_PORTS = {3333, 4444, 5555, 7777, 8888, 9999, 14444, 45700};
    
    @Override
    public String getRuleId() {
        return "RULE_016";
    }
    
    @Override
    public String getRuleName() {
        return "Cryptomining Detection";
    }
    
    @Override
    public String getDescription() {
        return "Detects cryptomining and cryptojacking activity";
    }
    
    @Override
    public int getPriority() {
        return 80;
    }
    
    @Override
    public Optional<AlertResult> evaluate(LogEntry log, DetectionContext context) {
        String action = log.getAction().toUpperCase();
        String srcIp = log.getSrcIP();
        Integer port = log.getPort();
        
        boolean isMiningAction = action.contains("CRYPTO") || 
                                 action.contains("MINING") ||
                                 action.contains("MINER") ||
                                 action.contains("STRATUM") ||
                                 action.contains("XMRIG") ||
                                 action.contains("MONERO") ||
                                 action.contains("BITCOIN");
        
        if (isMiningAction && context.canCreateAlert("CRYPTOMINING", srcIp)) {
            return Optional.of(AlertResult.builder()
                .type("CRYPTOMINING")
                .sourceIp(srcIp)
                .severity("High")
                .description(String.format(
                    "Cryptomining activity detected from IP %s: %s",
                    srcIp, action))
                .ruleId(getRuleId())
                .confidenceScore(0.85)
                .addMetadata("action", action)
                .addMetadata("port", port)
                .build());
        }
        
        return Optional.empty();
    }
}
