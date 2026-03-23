package com.siemapp.engine;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Shared context for detection rules containing counters, sliding windows,
 * and correlation data for sophisticated threat detection.
 */
public class DetectionContext {
    
    // Sliding window for tracking events per IP
    private final Map<String, SlidingWindow> ipEventWindows = new ConcurrentHashMap<>();
    
    // Track failed login attempts per IP
    private final Map<String, AtomicInteger> failedLoginAttempts = new ConcurrentHashMap<>();
    
    // Track port scan attempts per IP
    private final Map<String, AtomicInteger> portScanAttempts = new ConcurrentHashMap<>();
    
    // Track traffic count per IP (for DDoS detection)
    private final Map<String, AtomicInteger> trafficCount = new ConcurrentHashMap<>();
    
    // Track unique ports accessed per IP (for port scan detection)
    private final Map<String, Set<Integer>> portsAccessedPerIp = new ConcurrentHashMap<>();
    
    // Track unique destinations per IP (for lateral movement detection)
    private final Map<String, Set<String>> destinationsPerIp = new ConcurrentHashMap<>();
    
    // Track action sequences per IP (for correlation)
    private final Map<String, List<String>> actionSequences = new ConcurrentHashMap<>();
    
    // Track last alert time per IP+type to avoid duplicates
    private final Map<String, LocalDateTime> lastAlertTime = new ConcurrentHashMap<>();
    
    // Track suspicious IPs identified by threat intelligence
    private final Set<String> knownMaliciousIps = ConcurrentHashMap.newKeySet();
    
    // Track whitelisted IPs
    private final Set<String> whitelistedIps = ConcurrentHashMap.newKeySet();
    
    // Statistics counters
    private final AtomicLong totalLogsProcessed = new AtomicLong(0);
    private final AtomicLong totalAlertsGenerated = new AtomicLong(0);
    private final Map<String, AtomicLong> alertsByType = new ConcurrentHashMap<>();
    
    // Configuration
    private int alertCooldownMinutes = 5;
    private int slidingWindowMinutes = 10;
    
    public DetectionContext() {
        // Initialize with some common internal/safe IP ranges indicators
        whitelistedIps.add("127.0.0.1");
        whitelistedIps.add("localhost");
    }
    
    // ========== Counter Operations ==========
    
    public int incrementFailedLogins(String ip) {
        return failedLoginAttempts.computeIfAbsent(ip, k -> new AtomicInteger(0)).incrementAndGet();
    }
    
    public int getFailedLogins(String ip) {
        AtomicInteger count = failedLoginAttempts.get(ip);
        return count != null ? count.get() : 0;
    }
    
    public int incrementPortScans(String ip) {
        return portScanAttempts.computeIfAbsent(ip, k -> new AtomicInteger(0)).incrementAndGet();
    }
    
    public int getPortScans(String ip) {
        AtomicInteger count = portScanAttempts.get(ip);
        return count != null ? count.get() : 0;
    }
    
    public int incrementTrafficCount(String ip) {
        return trafficCount.computeIfAbsent(ip, k -> new AtomicInteger(0)).incrementAndGet();
    }
    
    public int getTrafficCount(String ip) {
        AtomicInteger count = trafficCount.get(ip);
        return count != null ? count.get() : 0;
    }
    
    // ========== Port Tracking ==========
    
    public void trackPortAccess(String ip, Integer port) {
        if (port != null) {
            portsAccessedPerIp.computeIfAbsent(ip, k -> ConcurrentHashMap.newKeySet()).add(port);
        }
    }
    
    public int getUniquePortsAccessed(String ip) {
        Set<Integer> ports = portsAccessedPerIp.get(ip);
        return ports != null ? ports.size() : 0;
    }
    
    public Set<Integer> getPortsAccessed(String ip) {
        return portsAccessedPerIp.getOrDefault(ip, Collections.emptySet());
    }
    
    // ========== Destination Tracking (Lateral Movement) ==========
    
    public void trackDestination(String srcIp, String dstIp) {
        if (dstIp != null) {
            destinationsPerIp.computeIfAbsent(srcIp, k -> ConcurrentHashMap.newKeySet()).add(dstIp);
        }
    }
    
    public int getUniqueDestinations(String ip) {
        Set<String> dsts = destinationsPerIp.get(ip);
        return dsts != null ? dsts.size() : 0;
    }
    
    // ========== Action Sequence Tracking (Correlation) ==========
    
    public void trackAction(String ip, String action) {
        actionSequences.computeIfAbsent(ip, k -> Collections.synchronizedList(new ArrayList<>())).add(action);
        // Keep only last 20 actions
        List<String> actions = actionSequences.get(ip);
        if (actions.size() > 20) {
            actions.remove(0);
        }
    }
    
    public List<String> getRecentActions(String ip) {
        return actionSequences.getOrDefault(ip, Collections.emptyList());
    }
    
    public boolean hasActionPattern(String ip, String... pattern) {
        List<String> actions = getRecentActions(ip);
        if (actions.size() < pattern.length) return false;
        
        // Check if pattern exists in recent actions
        for (int i = 0; i <= actions.size() - pattern.length; i++) {
            boolean match = true;
            for (int j = 0; j < pattern.length; j++) {
                if (!actions.get(i + j).contains(pattern[j])) {
                    match = false;
                    break;
                }
            }
            if (match) return true;
        }
        return false;
    }
    
    // ========== Alert Cooldown ==========
    
    public boolean canCreateAlert(String type, String ip) {
        String key = type + "_" + ip;
        LocalDateTime lastAlert = lastAlertTime.get(key);
        LocalDateTime now = LocalDateTime.now();
        
        return lastAlert == null || lastAlert.plusMinutes(alertCooldownMinutes).isBefore(now);
    }
    
    public void recordAlertCreated(String type, String ip) {
        String key = type + "_" + ip;
        lastAlertTime.put(key, LocalDateTime.now());
        totalAlertsGenerated.incrementAndGet();
        alertsByType.computeIfAbsent(type, k -> new AtomicLong(0)).incrementAndGet();
    }
    
    // ========== Threat Intelligence ==========
    
    public boolean isKnownMalicious(String ip) {
        return knownMaliciousIps.contains(ip);
    }
    
    public void addMaliciousIp(String ip) {
        knownMaliciousIps.add(ip);
    }
    
    public void removeMaliciousIp(String ip) {
        knownMaliciousIps.remove(ip);
    }
    
    public boolean isWhitelisted(String ip) {
        return whitelistedIps.contains(ip);
    }
    
    public void addWhitelistedIp(String ip) {
        whitelistedIps.add(ip);
    }
    
    // ========== Sliding Window ==========
    
    public void recordEvent(String ip) {
        ipEventWindows.computeIfAbsent(ip, k -> new SlidingWindow(slidingWindowMinutes)).recordEvent();
    }
    
    public int getEventCount(String ip) {
        SlidingWindow window = ipEventWindows.get(ip);
        return window != null ? window.getCount() : 0;
    }
    
    // ========== Statistics ==========
    
    public void incrementLogsProcessed() {
        totalLogsProcessed.incrementAndGet();
    }
    
    public long getTotalLogsProcessed() {
        return totalLogsProcessed.get();
    }
    
    public long getTotalAlertsGenerated() {
        return totalAlertsGenerated.get();
    }
    
    public Map<String, Long> getAlertsByType() {
        Map<String, Long> result = new HashMap<>();
        alertsByType.forEach((k, v) -> result.put(k, v.get()));
        return result;
    }
    
    // ========== Maintenance ==========
    
    public void resetCounters() {
        failedLoginAttempts.clear();
        portScanAttempts.clear();
        trafficCount.clear();
        portsAccessedPerIp.clear();
        destinationsPerIp.clear();
        actionSequences.clear();
        ipEventWindows.clear();
    }
    
    public void cleanupOldAlertTimestamps() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
        lastAlertTime.entrySet().removeIf(entry -> entry.getValue().isBefore(cutoff));
    }
    
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalLogsProcessed", totalLogsProcessed.get());
        stats.put("totalAlertsGenerated", totalAlertsGenerated.get());
        stats.put("failedLoginTracked", failedLoginAttempts.size());
        stats.put("portScanTracked", portScanAttempts.size());
        stats.put("trafficTracked", trafficCount.size());
        stats.put("alertCooldowns", lastAlertTime.size());
        stats.put("knownMaliciousIps", knownMaliciousIps.size());
        stats.put("alertsByType", getAlertsByType());
        return stats;
    }
    
    // ========== Configuration ==========
    
    public void setAlertCooldownMinutes(int minutes) {
        this.alertCooldownMinutes = minutes;
    }
    
    public void setSlidingWindowMinutes(int minutes) {
        this.slidingWindowMinutes = minutes;
    }
    
    /**
     * Simple sliding window implementation for rate limiting
     */
    public static class SlidingWindow {
        private final List<Long> timestamps = Collections.synchronizedList(new ArrayList<>());
        private final int windowMinutes;
        
        public SlidingWindow(int windowMinutes) {
            this.windowMinutes = windowMinutes;
        }
        
        public void recordEvent() {
            long now = System.currentTimeMillis();
            timestamps.add(now);
            cleanup();
        }
        
        public int getCount() {
            cleanup();
            return timestamps.size();
        }
        
        private void cleanup() {
            long cutoff = System.currentTimeMillis() - (windowMinutes * 60 * 1000L);
            timestamps.removeIf(t -> t < cutoff);
        }
    }
}
