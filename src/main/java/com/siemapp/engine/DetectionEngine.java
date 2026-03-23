package com.siemapp.engine;

import com.siemapp.engine.rules.*;
import com.siemapp.model.Alert;
import com.siemapp.model.LogEntry;
import com.siemapp.repository.AlertRepository;
import com.siemapp.repository.LogRepository;
import com.siemapp.service.AlertService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Enhanced Detection Engine with modular rule-based architecture.
 * 
 * Features:
 * - Modular detection rules that can be added/removed dynamically
 * - Sliding window analysis for rate-based detection
 * - Attack correlation for multi-stage threat detection
 * - Threat intelligence integration
 * - Configurable thresholds via application properties
 * - Comprehensive logging and metrics
 * - Off-hours activity detection
 * - Lateral movement detection
 */
@Service
public class DetectionEngine {

    private static final Logger logger = LoggerFactory.getLogger(DetectionEngine.class);

    private final AlertService alertService;
    private final LogRepository logRepository;
    private final AlertRepository alertRepository;
    
    // Shared detection context for all rules
    private final DetectionContext context = new DetectionContext();
    
    // List of detection rules (thread-safe for dynamic rule management)
    private final List<DetectionRule> rules = new CopyOnWriteArrayList<>();
    
    // Configuration values (can be overridden via application.properties)
    @Value("${siem.detection.brute-force.threshold:5}")
    private int bruteForceThreshold;
    
    @Value("${siem.detection.port-scan.threshold:10}")
    private int portScanThreshold;
    
    @Value("${siem.detection.ddos.threshold:100}")
    private int ddosThreshold;
    
    @Value("${siem.detection.alert-cooldown-minutes:5}")
    private int alertCooldownMinutes;
    
    @Value("${siem.detection.enabled:true}")
    private boolean detectionEnabled;

    @Autowired
    public DetectionEngine(AlertService alertService, LogRepository logRepository, AlertRepository alertRepository) {
        this.alertService = alertService;
        this.logRepository = logRepository;
        this.alertRepository = alertRepository;
    }

    /**
     * Initialize detection rules after dependency injection
     */
    @PostConstruct
    public void initialize() {
        logger.info("Initializing Detection Engine...");
        
        // Configure context
        context.setAlertCooldownMinutes(alertCooldownMinutes);
        
        // Register all detection rules (ordered by priority)
        registerDefaultRules();
        
        // Sort rules by priority (highest first)
        sortRulesByPriority();
        
        logger.info("Detection Engine initialized with {} rules", rules.size());
        rules.forEach(rule -> logger.debug("  - {} (Priority: {})", rule.getRuleName(), rule.getPriority()));
    }

    /**
     * Register all default detection rules
     */
    private void registerDefaultRules() {
        // High priority rules - Threat Intelligence and Attack Correlation
        rules.add(new ThreatIntelligenceRule());
        rules.add(new AttackCorrelationRule());
        
        // Critical attack detection rules
        rules.add(new BruteForceRule(bruteForceThreshold));
        rules.add(new SQLInjectionRule());
        rules.add(new MalwareRule());
        rules.add(new DataExfiltrationRule());
        rules.add(new DDoSRule(ddosThreshold, ddosThreshold * 5));
        rules.add(new CommandAndControlRule());
        
        // Web attack rules
        rules.add(new XSSRule());
        rules.add(new PortScanRule(portScanThreshold, 5));
        
        // Network-based attack rules
        rules.add(new DNSTunnelingRule());
        rules.add(new CryptominingRule());
        
        // Behavioral analysis rules
        rules.add(new LateralMovementRule());
        rules.add(new UnauthorizedAccessRule());
        rules.add(new SuspiciousPortRule());
        rules.add(new OffHoursActivityRule());
        
        // Catch-all for high severity events
        rules.add(new HighSeverityEventRule());
    }

    /**
     * Sort rules by priority (highest first)
     */
    private void sortRulesByPriority() {
        List<DetectionRule> sorted = rules.stream()
            .sorted((r1, r2) -> Integer.compare(r2.getPriority(), r1.getPriority()))
            .collect(Collectors.toList());
        rules.clear();
        rules.addAll(sorted);
    }

    /**
     * Process a single log entry through all detection rules
     */
    public List<AlertResult> process(LogEntry log) {
        if (!detectionEnabled || log == null || log.getAction() == null) {
            return Collections.emptyList();
        }
        
        context.incrementLogsProcessed();
        List<AlertResult> alertResults = new ArrayList<>();
        
        // Skip whitelisted IPs
        if (context.isWhitelisted(log.getSrcIP())) {
            logger.trace("Skipping whitelisted IP: {}", log.getSrcIP());
            return alertResults;
        }
        
        // Evaluate each rule
        for (DetectionRule rule : rules) {
            if (!rule.isEnabled()) continue;
            
            try {
                Optional<AlertResult> result = rule.evaluate(log, context);
                
                if (result.isPresent()) {
                    AlertResult alertResult = result.get();
                    
                    // Create the alert
                    createAlert(alertResult);
                    alertResults.add(alertResult);
                    
                    // Record that we created an alert
                    context.recordAlertCreated(alertResult.getType(), alertResult.getSourceIp());
                    
                    // Use SLF4J placeholders correctly; format confidence to two decimals
                    logger.info("Alert generated by {}: {} from IP {} (confidence: {})",
                        rule.getRuleName(), alertResult.getType(), 
                        alertResult.getSourceIp(), String.format("%.2f", alertResult.getConfidenceScore()));
                }
            } catch (Exception e) {
                logger.error("Error evaluating rule {}: {}", rule.getRuleId(), e.getMessage(), e);
            }
        }
        
        return alertResults;
    }

    /**
     * Create an alert from the alert result
     */
    private void createAlert(AlertResult result) {
        alertService.create(
            result.getDescription(),
            result.getSourceIp(),
            result.getSeverity(),
            result.getType()
        );
    }

    /**
     * Add a custom detection rule dynamically
     */
    public void addRule(DetectionRule rule) {
        rules.add(rule);
        sortRulesByPriority();
        logger.info("Added detection rule: {} (ID: {})", rule.getRuleName(), rule.getRuleId());
    }

    /**
     * Remove a detection rule by ID
     */
    public boolean removeRule(String ruleId) {
        boolean removed = rules.removeIf(r -> r.getRuleId().equals(ruleId));
        if (removed) {
            logger.info("Removed detection rule: {}", ruleId);
        }
        return removed;
    }

    /**
     * Get all registered rules
     */
    public List<DetectionRule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    /**
     * Add an IP to the threat intelligence blacklist
     */
    public void addMaliciousIp(String ip) {
        context.addMaliciousIp(ip);
        logger.info("Added IP to threat intelligence blacklist: {}", ip);
    }

    /**
     * Remove an IP from the threat intelligence blacklist
     */
    public void removeMaliciousIp(String ip) {
        context.removeMaliciousIp(ip);
        logger.info("Removed IP from threat intelligence blacklist: {}", ip);
    }

    /**
     * Add an IP to the whitelist (will not be analyzed)
     */
    public void addWhitelistedIp(String ip) {
        context.addWhitelistedIp(ip);
        logger.info("Added IP to whitelist: {}", ip);
    }

    /**
     * Scheduled task to analyze logs and generate alerts (runs every minute)
     */
    @Scheduled(fixedRate = 60000)
    public void analyzeRecentLogs() {
        if (!detectionEnabled) return;
        
        LocalDateTime since = LocalDateTime.now().minusMinutes(2);
        List<LogEntry> recentLogs = logRepository.findByTimeAfter(since);
        
        int alertCount = 0;
        for (LogEntry log : recentLogs) {
            List<AlertResult> alerts = process(log);
            alertCount += alerts.size();
        }
        
        if (alertCount > 0) {
            logger.info("Scheduled analysis complete: processed {} logs, generated {} alerts", 
                recentLogs.size(), alertCount);
        }
    }

    /**
     * Scheduled task to detect anomalies based on traffic patterns (runs every 5 minutes)
     */
    @Scheduled(fixedRate = 300000)
    public void detectAnomalies() {
        if (!detectionEnabled) return;
        
        LocalDateTime since = LocalDateTime.now().minusMinutes(5);
        
        // Detect IPs with suspicious high traffic
        List<String> highTrafficIPs = logRepository.findSuspiciousIPsByTraffic(since, 50);
        for (String ip : highTrafficIPs) {
            if (context.canCreateAlert("ANOMALY_HIGH_TRAFFIC", ip)) {
                alertService.create(
                    String.format("Anomaly detected: Unusually high traffic volume from IP %s", ip),
                    ip, "Medium", "ANOMALY_HIGH_TRAFFIC"
                );
                context.recordAlertCreated("ANOMALY_HIGH_TRAFFIC", ip);
                logger.info("Anomaly alert: High traffic from IP {}", ip);
            }
        }
        
        // Detect IPs with suspicious actions
        List<String> suspiciousIPs = logRepository.findSuspiciousIPsActions();
        for (String ip : suspiciousIPs) {
            if (context.canCreateAlert("SUSPICIOUS_ACTIVITY", ip)) {
                alertService.create(
                    String.format("Suspicious activity pattern detected from IP %s", ip),
                    ip, "Medium", "SUSPICIOUS_ACTIVITY"
                );
                context.recordAlertCreated("SUSPICIOUS_ACTIVITY", ip);
                logger.info("Suspicious activity alert for IP {}", ip);
            }
        }
    }

    /**
     * Scheduled task to detect velocity anomalies (runs every 2 minutes)
     */
    @Scheduled(fixedRate = 120000)
    public void detectVelocityAnomalies() {
        if (!detectionEnabled) return;
        
        // Check for sudden spikes in failed logins across all IPs
        long recentHighSeverity = logRepository.countHighSeverityLogs();
        if (recentHighSeverity > 100) {
            logger.warn("High volume of security events detected: {} high severity logs", recentHighSeverity);
        }
    }

    /**
     * Reset counters periodically (runs every hour)
     */
    @Scheduled(fixedRate = 3600000)
    public void resetCounters() {
        logger.info("Resetting detection counters...");
        context.resetCounters();
        context.cleanupOldAlertTimestamps();
        logger.info("Detection counters reset complete");
    }

    /**
     * Process all unprocessed logs (can be called manually or at startup)
     */
    public int processAllLogs() {
        List<LogEntry> allLogs = logRepository.findAll();
        int processed = 0;
        int alertsGenerated = 0;
        
        for (LogEntry log : allLogs) {
            List<AlertResult> alerts = process(log);
            alertsGenerated += alerts.size();
            processed++;
        }
        
        logger.info("Processed {} logs, generated {} alerts", processed, alertsGenerated);
        return processed;
    }

    /**
     * Process logs from a specific time period
     */
    public int processLogsSince(LocalDateTime since) {
        List<LogEntry> logs = logRepository.findByTimeAfter(since);
        int processed = 0;
        int alertsGenerated = 0;
        
        for (LogEntry log : logs) {
            List<AlertResult> alerts = process(log);
            alertsGenerated += alerts.size();
            processed++;
        }
        
        logger.info("Processed {} logs since {}, generated {} alerts", processed, since, alertsGenerated);
        return processed;
    }

    /**
     * Get current detection statistics
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = context.getStatistics();
        stats.put("rulesEnabled", rules.stream().filter(DetectionRule::isEnabled).count());
        stats.put("totalRules", rules.size());
        stats.put("detectionEnabled", detectionEnabled);
        return stats;
    }

    /**
     * Get detection context for advanced operations
     */
    public DetectionContext getContext() {
        return context;
    }

    /**
     * Enable or disable the detection engine
     */
    public void setDetectionEnabled(boolean enabled) {
        this.detectionEnabled = enabled;
        logger.info("Detection engine {}", enabled ? "enabled" : "disabled");
    }

    /**
     * Check if detection is enabled
     */
    public boolean isDetectionEnabled() {
        return detectionEnabled;
    }

    /**
     * Get rule information for management interface
     */
    public List<Map<String, Object>> getRuleInfo() {
        return rules.stream().map(rule -> {
            Map<String, Object> info = new HashMap<>();
            info.put("id", rule.getRuleId());
            info.put("name", rule.getRuleName());
            info.put("description", rule.getDescription());
            info.put("priority", rule.getPriority());
            info.put("enabled", rule.isEnabled());
            return info;
        }).collect(Collectors.toList());
    }
}