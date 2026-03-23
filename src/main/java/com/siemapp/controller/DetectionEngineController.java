package com.siemapp.controller;

import com.siemapp.engine.AlertResult;
import com.siemapp.engine.DetectionContext;
import com.siemapp.engine.DetectionEngine;
import com.siemapp.engine.DetectionRule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for managing the Detection Engine
 */
@RestController
@RequestMapping("/api/detection")
public class DetectionEngineController {

    private final DetectionEngine detectionEngine;

    @Autowired
    public DetectionEngineController(DetectionEngine detectionEngine) {
        this.detectionEngine = detectionEngine;
    }

    /**
     * Get detection engine status and statistics
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("enabled", detectionEngine.isDetectionEnabled());
        status.put("statistics", detectionEngine.getStatistics());
        status.put("ruleCount", detectionEngine.getRules().size());
        return ResponseEntity.ok(status);
    }

    /**
     * Enable or disable the detection engine
     */
    @PostMapping("/enabled")
    public ResponseEntity<Map<String, Object>> setEnabled(@RequestParam boolean enabled) {
        detectionEngine.setDetectionEnabled(enabled);
        Map<String, Object> response = new HashMap<>();
        response.put("enabled", detectionEngine.isDetectionEnabled());
        response.put("message", "Detection engine " + (enabled ? "enabled" : "disabled"));
        return ResponseEntity.ok(response);
    }

    /**
     * Get all detection rules
     */
    @GetMapping("/rules")
    public ResponseEntity<List<Map<String, Object>>> getRules() {
        return ResponseEntity.ok(detectionEngine.getRuleInfo());
    }

    /**
     * Get detection statistics
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics() {
        return ResponseEntity.ok(detectionEngine.getStatistics());
    }

    /**
     * Trigger manual log processing for recent logs
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyzeRecentLogs(
            @RequestParam(defaultValue = "60") int minutes) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(minutes);
        int processed = detectionEngine.processLogsSince(since);
        
        Map<String, Object> response = new HashMap<>();
        response.put("processed", processed);
        response.put("since", since.toString());
        response.put("message", "Analysis complete");
        return ResponseEntity.ok(response);
    }

    /**
     * Process all logs in the system
     */
    @PostMapping("/analyze/all")
    public ResponseEntity<Map<String, Object>> analyzeAllLogs() {
        int processed = detectionEngine.processAllLogs();
        
        Map<String, Object> response = new HashMap<>();
        response.put("processed", processed);
        response.put("message", "Full analysis complete");
        return ResponseEntity.ok(response);
    }

    /**
     * Add an IP to the threat intelligence blacklist
     */
    @PostMapping("/threat-intel/blacklist")
    public ResponseEntity<Map<String, Object>> addMaliciousIp(@RequestParam String ip) {
        detectionEngine.addMaliciousIp(ip);
        
        Map<String, Object> response = new HashMap<>();
        response.put("ip", ip);
        response.put("action", "blacklisted");
        response.put("message", "IP added to threat intelligence blacklist");
        return ResponseEntity.ok(response);
    }

    /**
     * Remove an IP from the threat intelligence blacklist
     */
    @DeleteMapping("/threat-intel/blacklist")
    public ResponseEntity<Map<String, Object>> removeMaliciousIp(@RequestParam String ip) {
        detectionEngine.removeMaliciousIp(ip);
        
        Map<String, Object> response = new HashMap<>();
        response.put("ip", ip);
        response.put("action", "removed");
        response.put("message", "IP removed from threat intelligence blacklist");
        return ResponseEntity.ok(response);
    }

    /**
     * Add an IP to the whitelist
     */
    @PostMapping("/whitelist")
    public ResponseEntity<Map<String, Object>> addWhitelistedIp(@RequestParam String ip) {
        detectionEngine.addWhitelistedIp(ip);
        
        Map<String, Object> response = new HashMap<>();
        response.put("ip", ip);
        response.put("action", "whitelisted");
        response.put("message", "IP added to whitelist");
        return ResponseEntity.ok(response);
    }

    /**
     * Remove a detection rule by ID
     */
    @DeleteMapping("/rules/{ruleId}")
    public ResponseEntity<Map<String, Object>> removeRule(@PathVariable String ruleId) {
        boolean removed = detectionEngine.removeRule(ruleId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("ruleId", ruleId);
        response.put("removed", removed);
        response.put("message", removed ? "Rule removed successfully" : "Rule not found");
        return ResponseEntity.ok(response);
    }

    /**
     * Get the detection context statistics
     */
    @GetMapping("/context")
    public ResponseEntity<Map<String, Object>> getContext() {
        DetectionContext context = detectionEngine.getContext();
        return ResponseEntity.ok(context.getStatistics());
    }

    /**
     * Reset all detection counters
     */
    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> resetCounters() {
        detectionEngine.getContext().resetCounters();
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Detection counters reset successfully");
        return ResponseEntity.ok(response);
    }
}
