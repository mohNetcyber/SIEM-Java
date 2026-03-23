package com.siemapp.controller;

import com.siemapp.service.DashboardService;
import com.siemapp.service.logs.LogService;
import com.siemapp.model.LogEntry;
import com.siemapp.dto.TopIpDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardApiController {

    private final DashboardService dashboardService;
    private final LogService logService;

    public DashboardApiController(DashboardService dashboardService, LogService logService) {
        this.dashboardService = dashboardService;
        this.logService = logService;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        Map<String,Object> map = new HashMap<>();
        map.put("totalLogs", dashboardService.getTotalLogs());
        map.put("totalLogs24h", dashboardService.getLogsIncrease24h());
        map.put("activeAlerts", dashboardService.getActiveAlerts());
        map.put("criticalIncidents", dashboardService.getCriticalIncidents());
        map.put("suspectIpCount", dashboardService.getSuspectIpCount());

        map.put("hourLabels", dashboardService.getHourLabels());
        map.put("hourData", dashboardService.getHourData());

        map.put("typeLabels", dashboardService.getTypeLabels());
        map.put("typeCounts", dashboardService.getTypeCounts());

        List<TopIpDTO> top = dashboardService.getTopIps();
        map.put("topIps", top);

        // recent alerts + devices + latest logs (limit 10)
        map.put("recentAlerts", dashboardService.getRecentAlerts());
        map.put("devices", dashboardService.getDevices());
        List<LogEntry> latest = dashboardService.getLatestLogs(10);
        map.put("logs", latest);

        // severity pct
        map.put("pctCrit", dashboardService.getSeverityPct("CRITICAL"));
        map.put("pctHigh", dashboardService.getSeverityPct("HIGH"));
        map.put("pctMed", dashboardService.getSeverityPct("MEDIUM"));
        map.put("pctLow", dashboardService.getSeverityPct("LOW"));

        return map;
    }

    /**
     * Endpoint pour récupérer les logs par heure selon une plage horaire
     * @param hours nombre d'heures (24, 48, 168 pour 7 jours)
     */
    @GetMapping("/logs-by-hour")
    public Map<String, Object> logsByHour(@RequestParam(defaultValue = "24") int hours) {
        Map<String, Object> result = new HashMap<>();
        
        // Générer les labels d'heures
        List<String> labels = new ArrayList<>();
        for (int i = hours - 1; i >= 0; i--) {
            LocalDateTime time = LocalDateTime.now().minusHours(i);
            if (hours <= 48) {
                labels.add(time.getHour() + "h");
            } else {
                // Pour 7 jours, afficher jour + heure
                labels.add(time.getDayOfMonth() + "/" + time.getMonthValue() + " " + time.getHour() + "h");
            }
        }
        
        // Récupérer les données
        List<Long> values = logService.countLogsPerHour(hours);
        
        result.put("labels", labels);
        result.put("values", values);
        
        return result;
    }

    /**
     * Endpoint pour filtrer les logs
     */
    @GetMapping("/logs/filter")
    public List<LogEntry> filterLogs(
            @RequestParam(required = false) String ip,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "100") int limit) {
        
        return logService.filterLogs(ip, device, severity, fromDate, toDate, limit);
    }
}