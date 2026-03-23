package com.siemapp.engine;

import java.util.HashMap;
import java.util.Map;

/**
 * Result of a detection rule evaluation containing alert details
 */
public class AlertResult {
    
    private final String type;
    private final String sourceIp;
    private final String severity;
    private final String description;
    private final String ruleId;
    private final double confidenceScore;
    private final Map<String, Object> metadata;
    
    private AlertResult(Builder builder) {
        this.type = builder.type;
        this.sourceIp = builder.sourceIp;
        this.severity = builder.severity;
        this.description = builder.description;
        this.ruleId = builder.ruleId;
        this.confidenceScore = builder.confidenceScore;
        this.metadata = builder.metadata;
    }
    
    public String getType() { return type; }
    public String getSourceIp() { return sourceIp; }
    public String getSeverity() { return severity; }
    public String getDescription() { return description; }
    public String getRuleId() { return ruleId; }
    public double getConfidenceScore() { return confidenceScore; }
    public Map<String, Object> getMetadata() { return metadata; }
    
    public static Builder builder() {
        return new Builder();
    }
    
    public static class Builder {
        private String type;
        private String sourceIp;
        private String severity = "Medium";
        private String description;
        private String ruleId;
        private double confidenceScore = 1.0;
        private Map<String, Object> metadata = new HashMap<>();
        
        public Builder type(String type) { this.type = type; return this; }
        public Builder sourceIp(String sourceIp) { this.sourceIp = sourceIp; return this; }
        public Builder severity(String severity) { this.severity = severity; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder ruleId(String ruleId) { this.ruleId = ruleId; return this; }
        public Builder confidenceScore(double score) { this.confidenceScore = score; return this; }
        public Builder addMetadata(String key, Object value) { this.metadata.put(key, value); return this; }
        
        public AlertResult build() {
            return new AlertResult(this);
        }
    }
}
