package com.siemapp.repository;

import com.siemapp.model.LogEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface LogRepository extends JpaRepository<LogEntry, Long> {

    List<LogEntry> findByTimeAfter(LocalDateTime from);
    
    // Compter les logs entre deux dates
    @Query("SELECT COUNT(l) FROM LogEntry l WHERE l.time >= :start AND l.time < :end")
    long countByTimeBetween(LocalDateTime start, LocalDateTime end);

    long countBySeverity(String severity);
    
    @Query("""
    	    SELECT DISTINCT l.src
    	    FROM LogEntry l
    	    WHERE l.severity IN ('HIGH', 'CRITICAL')
    	""")
    List<String> findSuspiciousIPsHighSeverity();
    
    @Query("""
    	    SELECT DISTINCT l.src
    	    FROM LogEntry l
    	    WHERE l.action IN (
    	        'FAILED_LOGIN',
    	        'PORT_PROBE',
    	        'SQL_INJECTION_ATTEMPT',
    	        'MALWARE_DETECTED',
    	        'DROP'
    	    )
    	""")
    List<String> findSuspiciousIPsActions();

    
    @Query("""
    	       SELECT l.src 
    	       FROM LogEntry l
    	       WHERE l.time >= :from
    	       GROUP BY l.src
    	       HAVING COUNT(l) >= :threshold
    	       """)
    List<String> findSuspiciousIPsByTraffic(LocalDateTime from, long threshold);


    // top IPs using grouping + pageable
    @Query("SELECT l.src as ip, COUNT(l) as cnt FROM LogEntry l GROUP BY l.src ORDER BY cnt DESC")
    Page<Object[]> findTopSrcCounts(Pageable pageable);

    // page of logs by time desc
    Page<LogEntry> findTop100ByOrderByTimeDesc(Pageable pageable);

    long countByTimeAfter(LocalDateTime from);
    
    List<LogEntry> findTop50ByOrderByTimeDesc();

    // Count blocked logs (DENY or DROP actions)
    @Query("SELECT COUNT(l) FROM LogEntry l WHERE l.action IN ('DENY', 'DROP', 'BLOCK', 'BLOCKED')")
    long countBlockedLogs();

    // Count unique source IPs
    @Query("SELECT COUNT(DISTINCT l.src) FROM LogEntry l")
    long countUniqueSourceIps();

    // Count high severity logs for alert rate
    @Query("SELECT COUNT(l) FROM LogEntry l WHERE l.severity IN ('HIGH', 'CRITICAL', 'MEDIUM')")
    long countHighSeverityLogs();

    // Get distinct actions
    @Query("SELECT DISTINCT l.action FROM LogEntry l WHERE l.action IS NOT NULL")
    List<String> findDistinctActions();

    // Get distinct severities
    @Query("SELECT DISTINCT l.severity FROM LogEntry l WHERE l.severity IS NOT NULL")
    List<String> findDistinctSeverities();

    // Get distinct device names
    @Query("SELECT DISTINCT l.device.name FROM LogEntry l WHERE l.device IS NOT NULL")
    List<String> findDistinctDeviceNames();
}