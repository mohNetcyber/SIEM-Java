package com.siemapp.controller;

import com.siemapp.engine.DetectionEngine;
import com.siemapp.model.Alert;
import com.siemapp.model.UserEntity;
import com.siemapp.service.AlertService;
import com.siemapp.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alerts")
public class AlertRestController {

    private final AlertService alertService;
    private final DetectionEngine detectionEngine;
    private final UserService userService;

    public AlertRestController(AlertService alertService, DetectionEngine detectionEngine, UserService userService) {
        this.alertService = alertService;
        this.detectionEngine = detectionEngine;
        this.userService = userService;
    }

    // Helper method to check if user is admin
    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(String::toUpperCase)
                .anyMatch(role -> role.equals("ADMIN") || role.equals("ROLE_ADMIN"));
    }

    // GET ALL ALERTS - Filtered for analysts (only their assigned alerts)
    @GetMapping
    public List<Alert> getAllAlerts(Authentication authentication) {
        if (authentication == null) {
            return List.of();
        }
        
        // If admin, return all alerts
        if (isAdmin(authentication)) {
            return alertService.getAllAlerts();
        }
        
        // If analyst, return only alerts assigned to them
        String username = authentication.getName();
        return alertService.getAlertsByAssignedTo(username);
    }

    // GET ALERT BY ID
    @GetMapping("/{id}")
    public ResponseEntity<Alert> getAlertById(@PathVariable Long id) {
        Alert alert = alertService.getAlertById(id);
        if (alert != null) {
            return ResponseEntity.ok(alert);
        }
        return ResponseEntity.notFound().build();
    }

    // SEARCH ALERTS with filters and pagination - Filtered for analysts
    @GetMapping("/search")
    public Page<Alert> searchAlerts(
            @RequestParam(value = "severity", required = false) String severity,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "sourceIp", required = false) String sourceIp,
            @RequestParam(value = "assignedTo", required = false) String assignedTo,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "25") int size,
            Authentication authentication) {
        
        // If not admin, force filter to only show alerts assigned to this user
        if (!isAdmin(authentication) && authentication != null) {
            assignedTo = authentication.getName();
        }
        
        return alertService.searchAlerts(severity, status, type, sourceIp, assignedTo, page, size);
    }

    // GET ALERT STATISTICS
    @GetMapping("/stats")
    public Map<String, Object> getAlertStats(
            @RequestParam(value = "currentUser", defaultValue = "Hajar") String currentUser) {
        return alertService.getAlertStats(currentUser);
    }

    // GET FILTER OPTIONS
    @GetMapping("/filters")
    public Map<String, Object> getFilterOptions() {
        Map<String, Object> filters = new HashMap<>();
        filters.put("types", alertService.getDistinctTypes());
        filters.put("statuses", alertService.getDistinctStatuses());
        filters.put("severities", alertService.getDistinctSeverities());
        return filters;
    }

    // CREATE NEW ALERT
    @PostMapping
    public Alert createAlert(@RequestBody Map<String, String> payload) {
        String description = payload.get("description");
        String sourceIp = payload.get("sourceIp");
        String severity = payload.get("severity");
        String type = payload.get("type");
        return alertService.create(description, sourceIp, severity, type);
    }

    // UPDATE ALERT STATUS - For analysts: Resolved/False Positive becomes "Désactivé"
    @PutMapping("/{id}/status")
    public ResponseEntity<Alert> updateAlertStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload,
            Authentication authentication) {
        String status = payload.get("status");
        
        // For non-admin users (analysts), Resolved or False Positive becomes "Désactivé"
        if (!isAdmin(authentication)) {
            if ("Resolved".equalsIgnoreCase(status) || "False Positive".equalsIgnoreCase(status)) {
                status = "Désactivé";
            }
        }
        
        Alert alert = alertService.updateStatus(id, status);
        if (alert != null) {
            return ResponseEntity.ok(alert);
        }
        return ResponseEntity.notFound().build();
    }

    // ASSIGN ALERT
    @PutMapping("/{id}/assign")
    public ResponseEntity<Alert> assignAlert(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {
        String assignedTo = payload.get("assignedTo");
        Alert alert = alertService.assignAlert(id, assignedTo);
        if (alert != null) {
            return ResponseEntity.ok(alert);
        }
        return ResponseEntity.notFound().build();
    }

    // DELETE ALERT - Only Admin can delete
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAlert(@PathVariable Long id, Authentication authentication) {
        // Check if user is admin
        if (!isAdmin(authentication)) {
            Map<String, String> error = new HashMap<>();
            error.put("error", "Seul un administrateur peut supprimer une alerte");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
        }
        
        Alert alert = alertService.getAlertById(id);
        if (alert != null) {
            alertService.deleteAlert(id);
            Map<String, String> success = new HashMap<>();
            success.put("message", "Alerte supprimée avec succès");
            return ResponseEntity.ok(success);
        }
        return ResponseEntity.notFound().build();
    }

    // ACKNOWLEDGE ALERT
    @PutMapping("/{id}/acknowledge")
    public ResponseEntity<Alert> acknowledgeAlert(@PathVariable Long id) {
        Alert alert = alertService.getAlertById(id);
        if (alert != null) {
            alert.setAcknowledged(true);
            alertService.save(alert);
            return ResponseEntity.ok(alert);
        }
        return ResponseEntity.notFound().build();
    }

    // GENERATE ALERTS FROM LOGS (manual trigger)
    @PostMapping("/generate")
    public ResponseEntity<Map<String, Object>> generateAlertsFromLogs() {
        int processed = detectionEngine.processAllLogs();
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Alert generation completed");
        response.put("logsProcessed", processed);
        response.put("statistics", detectionEngine.getStatistics());
        return ResponseEntity.ok(response);
    }

    // GET DETECTION ENGINE STATISTICS
    @GetMapping("/detection/stats")
    public ResponseEntity<Map<String, Object>> getDetectionStats() {
        return ResponseEntity.ok(detectionEngine.getStatistics());
    }

    // TRIGGER ANOMALY DETECTION MANUALLY
    @PostMapping("/detect-anomalies")
    public ResponseEntity<Map<String, String>> detectAnomalies() {
        detectionEngine.detectAnomalies();
        Map<String, String> response = new HashMap<>();
        response.put("message", "Anomaly detection completed");
        return ResponseEntity.ok(response);
    }

    // GET ANALYSTS FOR ASSIGNMENT
    @GetMapping("/analysts")
    public List<Map<String, Object>> getAnalysts() {
        List<UserEntity> analysts = userService.getAnalysts();
        return analysts.stream().map(user -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", user.getId());
            map.put("username", user.getUsername());
            map.put("roles", user.getRoles());
            return map;
        }).toList();
    }
}