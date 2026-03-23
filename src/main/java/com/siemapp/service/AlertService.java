package com.siemapp.service;

import com.siemapp.model.Alert;
import com.siemapp.repository.AlertRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class AlertService {

    private final AlertRepository alertRepository;

    public AlertService(AlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    public List<Alert> getAllAlerts() {
        return alertRepository.findAll();
    }

    /**
     * Récupère les alertes assignées à un utilisateur spécifique
     */
    public List<Alert> getAlertsByAssignedTo(String username) {
        return alertRepository.findByAssignedTo(username);
    }

    public Alert getAlertById(Long id) {
        return alertRepository.findById(id).orElse(null);
    }

    public long countActiveAlerts() {
        return alertRepository.countActiveAlerts();
    }

    public long countCriticalAlerts() {
        return alertRepository.countCriticalAlerts();
    }

    public long countBySeverity(String severity) {
        return alertRepository.countBySeverity(severity);
    }

    public long countByStatus(String status) {
        return alertRepository.countByStatus(status);
    }

    public long countByAssignedTo(String assignedTo) {
        return alertRepository.countByAssignedTo(assignedTo);
    }

    public List<Alert> getRecentAlerts() {
        return alertRepository.findTop6ByOrderByTimeDesc();
    }

    public List<String> getDistinctTypes() {
        return alertRepository.findDistinctTypes();
    }

    public List<String> getDistinctStatuses() {
        return alertRepository.findDistinctStatuses();
    }

    public List<String> getDistinctSeverities() {
        return alertRepository.findDistinctSeverities();
    }

    public Alert save(Alert a) {
        return alertRepository.save(a);
    }

    public Alert create(String description, String srcIp, String severity, String type) {
        Alert alert = new Alert();
        alert.setAcknowledged(false);
        alert.setDescription(description);
        alert.setSeverity(severity);
        alert.setSourceIp(srcIp);
        alert.setType(type);
        alert.setTime(LocalDateTime.now());
        alert.setStatus("Active");
        return alertRepository.save(alert);
    }

    public Alert updateStatus(Long id, String status) {
        Alert alert = alertRepository.findById(id).orElse(null);
        if (alert != null) {
            alert.setStatus(status);
            if ("Resolved".equals(status) || "False Positive".equals(status)) {
                alert.setAcknowledged(true);
            }
            return alertRepository.save(alert);
        }
        return null;
    }

    public Alert assignAlert(Long id, String assignedTo) {
        Alert alert = alertRepository.findById(id).orElse(null);
        if (alert != null) {
            alert.setAssignedTo(assignedTo);
            return alertRepository.save(alert);
        }
        return null;
    }

    public void deleteAlert(Long id) {
        alertRepository.deleteById(id);
    }

    // Advanced search with filters
    public Page<Alert> searchAlerts(String severity, String status, String type,
                                    String sourceIp, String assignedTo, int page, int size) {

        List<Alert> all = alertRepository.findAll();
        Stream<Alert> stream = all.stream();

        // Severity filter
        if (severity != null && !severity.isBlank()) {
            stream = stream.filter(a -> severity.equalsIgnoreCase(a.getSeverity()));
        }

        // Status filter
        if (status != null && !status.isBlank()) {
            stream = stream.filter(a -> status.equalsIgnoreCase(a.getStatus()));
        }

        // Type filter
        if (type != null && !type.isBlank()) {
            stream = stream.filter(a -> type.equalsIgnoreCase(a.getType()));
        }

        // Source IP filter
        if (sourceIp != null && !sourceIp.isBlank()) {
            if (sourceIp.contains("*")) {
                String pattern = sourceIp.replace(".", "\\.").replace("*", ".*");
                stream = stream.filter(a -> a.getSourceIp() != null && a.getSourceIp().matches(pattern));
            } else {
                stream = stream.filter(a -> sourceIp.equals(a.getSourceIp()));
            }
        }

        // Assigned to filter
        if (assignedTo != null && !assignedTo.isBlank()) {
            stream = stream.filter(a -> assignedTo.equalsIgnoreCase(a.getAssignedTo()));
        }

        List<Alert> filtered = stream
                .sorted(Comparator.comparing(Alert::getTime).reversed())
                .collect(Collectors.toList());

        int startIdx = page * size;
        int endIdx = Math.min(startIdx + size, filtered.size());
        List<Alert> pageContent = startIdx <= endIdx ? filtered.subList(startIdx, endIdx) : Collections.emptyList();

        return new PageImpl<>(pageContent, PageRequest.of(page, size), filtered.size());
    }

    // Get statistics
    public Map<String, Object> getAlertStats(String currentUser) {
        Map<String, Object> stats = new HashMap<>();

        stats.put("activeAlerts", countActiveAlerts());
        stats.put("criticalAlerts", countCriticalAlerts());
        stats.put("myAlerts", currentUser != null ? countByAssignedTo(currentUser) : 0);
        stats.put("totalAlerts", alertRepository.count());

        // Calculate average resolution time (simplified - would need resolved_at field for real calculation)
        stats.put("avgResolutionTime", "2h 15m");

        return stats;
    }
}