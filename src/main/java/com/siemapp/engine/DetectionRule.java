package com.siemapp.engine;

import com.siemapp.model.LogEntry;
import java.util.Optional;

/**
 * Interface for detection rules. Each rule evaluates a log entry
 * and returns an optional alert result if a threat is detected.
 */
public interface DetectionRule {
    
    /**
     * Get the unique identifier for this rule
     */
    String getRuleId();
    
    /**
     * Get the human-readable name of this rule
     */
    String getRuleName();
    
    /**
     * Get the description of what this rule detects
     */
    String getDescription();
    
    /**
     * Evaluate a log entry against this rule
     * @param log The log entry to evaluate
     * @param context The detection context with shared state
     * @return Optional alert result if threat detected
     */
    Optional<AlertResult> evaluate(LogEntry log, DetectionContext context);
    
    /**
     * Check if this rule is enabled
     */
    default boolean isEnabled() {
        return true;
    }
    
    /**
     * Get the priority of this rule (higher = evaluated first)
     */
    default int getPriority() {
        return 0;
    }
}
