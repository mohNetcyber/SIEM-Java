package com.siemapp.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.siemapp.model.LogEntry;
import com.siemapp.service.logs.LogService;

@RestController
@RequestMapping("/api/logs")
public class LogRestController {

    private final LogService logService;

    public LogRestController(LogService logService) {
        this.logService = logService;
    }

    // GET ALL LOGS
    @GetMapping
    public List<LogEntry> getAllLogs() {
        return logService.getAllLogs();
    }

    // GET LATEST LOGS with optional limit parameter
    @GetMapping("/latest")
    public List<LogEntry> getLatestLogs(@RequestParam(defaultValue = "50") int limit) {
        return logService.getLatestLogs(limit);
    }

    // GET LOG BY ID
    @GetMapping("/{id}")
    public LogEntry getLogById(@PathVariable Long id) {
        return logService.getLogById(id);
    }

    // SEARCH LOGS with filters and pagination
    @GetMapping("/search")
    public Page<LogEntry> searchLogs(
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "severity", required = false) String severity,
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "srcIp", required = false) String srcIp,
            @RequestParam(value = "dstIp", required = false) String dstIp,
            @RequestParam(value = "port", required = false) String port,
            @RequestParam(value = "device", required = false) String device,
            @RequestParam(value = "from", required = false) String from,
            @RequestParam(value = "to", required = false) String to,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "50") int size) {
        return logService.searchLogsAdvanced(q, severity, action, srcIp, dstIp, port, device, from, to, page, size);
    }

    // GET LOG STATISTICS
    @GetMapping("/stats")
    public Map<String, Object> getLogStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalLogs = logService.count();
        long blockedLogs = logService.countBlockedLogs();
        long uniqueIps = logService.countUniqueIps();
        double alertRate = logService.calculateAlertRate();

        stats.put("totalLogs", totalLogs);
        stats.put("blockedLogs", blockedLogs);
        stats.put("uniqueIps", uniqueIps);
        stats.put("alertRate", alertRate);
        stats.put("logsToday", logService.countLast24h());

        return stats;
    }

    // GET UNIQUE VALUES FOR FILTERS
    @GetMapping("/filters")
    public Map<String, Object> getFilterOptions() {
        Map<String, Object> filters = new HashMap<>();

        filters.put("actions", logService.getDistinctActions());
        filters.put("severities", logService.getDistinctSeverities());
        filters.put("devices", logService.getDistinctDevices());

        return filters;
    }
}