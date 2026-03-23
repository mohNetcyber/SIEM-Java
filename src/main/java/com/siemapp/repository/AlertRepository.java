package com.siemapp.repository;

import com.siemapp.model.Alert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    long countBySeverity(String severity);
    long countByAcknowledgedFalse();
    List<Alert> findTop6ByOrderByTimeDesc();
    
    // Count active alerts (not resolved)
    @Query("SELECT COUNT(a) FROM Alert a WHERE a.status != 'Resolved' AND a.status != 'False Positive'")
    long countActiveAlerts();
    
    // Count critical alerts
    @Query("SELECT COUNT(a) FROM Alert a WHERE a.severity = 'HIGH' OR a.severity = 'CRITICAL'")
    long countCriticalAlerts();
    
    // Count alerts assigned to a specific user
    long countByAssignedTo(String assignedTo);
    
    // Count alerts by status
    long countByStatus(String status);
    
    // Find alerts by status
    List<Alert> findByStatus(String status);
    
    // Find alerts by severity
    List<Alert> findBySeverity(String severity);
    
    // Find alerts by type
    List<Alert> findByType(String type);
    
    // Find alerts assigned to a specific user
    List<Alert> findByAssignedTo(String assignedTo);
    
    // Find alerts after a specific time
    List<Alert> findByTimeAfter(LocalDateTime time);
    
    // Get distinct types
    @Query("SELECT DISTINCT a.type FROM Alert a WHERE a.type IS NOT NULL")
    List<String> findDistinctTypes();
    
    // Get distinct statuses
    @Query("SELECT DISTINCT a.status FROM Alert a WHERE a.status IS NOT NULL")
    List<String> findDistinctStatuses();
    
    // Get distinct severities
    @Query("SELECT DISTINCT a.severity FROM Alert a WHERE a.severity IS NOT NULL")
    List<String> findDistinctSeverities();
    
    // Paginated find all ordered by time desc
    Page<Alert> findAllByOrderByTimeDesc(Pageable pageable);
}