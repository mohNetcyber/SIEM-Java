package com.siemapp.service;

import com.siemapp.dto.TopIpDTO;
import com.siemapp.model.LogEntry;
import com.siemapp.model.Alert;
import com.siemapp.model.Device;
import org.springframework.stereotype.Service;
import com.siemapp.service.logs.LogService;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final LogService logService;
    private final AlertService alertService;
    private final DeviceService deviceService;

    public DashboardService(LogService logService, AlertService alertService, DeviceService deviceService) {
        this.logService = logService;
        this.alertService = alertService;
        this.deviceService = deviceService;
    }

    /* ----------------------- KPIs ----------------------- */

    public long getTotalLogs() {
        return logService.count();
    }

    public String getLogsIncrease24h() {
        long today = logService.countLast24h();
        long yesterday = logService.countPrevious24h();

        if (yesterday == 0) return today + " (new)";
        double pct = (today - yesterday) * 100.0 / yesterday;

        return "24h ▲ " + String.format("%.1f", pct) + "%";
    }

    public long getActiveAlerts() {
        return alertService.countActiveAlerts();
    }

    public long getCriticalIncidents() {
        return alertService.countBySeverity("High");
    }

    public long getSuspectIpCount() {
        Map<String, Object> result = logService.getSuspiciousIPSummary();
        return ((Number) result.get("count")).longValue();
    }

    public long getBlockedIpsCount() {
        return logService.countBlockedLogs();
    }

    public List<String> getSuspiciousIps() {
        Map<String, Object> result = logService.getSuspiciousIPSummary();
        return (List<String>) result.get("ips");
    }


    /* ----------------------- Charts ----------------------- */

    public List<String> getHourLabels() {
        List<String> hours = new ArrayList<>();
        for (int i = 23; i >= 0; i--) {
            hours.add((LocalDateTime.now().minusHours(i).getHour()) + "h");
        }
        return hours;
    }

    public List<Long> getHourData() {
        return logService.countLogsPerHour(24);
    }

    public List<String> getTypeLabels() {
        return Arrays.asList("Firewall", "System", "Auth", "Network", "Other");
    }

    public List<Long> getTypeCounts() {
        return logService.countByType();
    }

    /* ----------------------- Top IPs ----------------------- */

    public List<TopIpDTO> getTopIps() {
        return logService.getTopIps(5);
    }

    /* ----------------------- Alerts / Devices / Logs ----------------------- */

    public List<Alert> getRecentAlerts() {
        return alertService.getRecentAlerts();
    }

    public List<Device> getDevices() {
        return deviceService.find5device();
    }

    public List<LogEntry> getLatestLogs(int limit) {
        return logService.getLatestLogs(limit);
    }

    /* ----------------------- Severity percentages ----------------------- */

    public int getSeverityPct(String severity) {
        long total = logService.count();
        if (total == 0) return 0;
        long count = logService.countBySeverity(severity);
        return (int) ((count * 100) / total);
    }
}