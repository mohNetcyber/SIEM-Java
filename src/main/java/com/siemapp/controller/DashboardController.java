package com.siemapp.controller;

import com.siemapp.service.*;
import com.siemapp.dto.TopIpDTO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Authentication authentication) {

        // KPIs
        model.addAttribute("totalLogs", dashboardService.getTotalLogs());
        model.addAttribute("totalLogs24h", dashboardService.getLogsIncrease24h());
        model.addAttribute("activeAlerts", dashboardService.getActiveAlerts());
        model.addAttribute("criticalIncidents", dashboardService.getCriticalIncidents());
        model.addAttribute("suspectIpCount", dashboardService.getSuspectIpCount());
        model.addAttribute("blockedIps", dashboardService.getBlockedIpsCount());

        // Graphiques
        model.addAttribute("hourLabels", dashboardService.getHourLabels());
        model.addAttribute("hourData", dashboardService.getHourData());

        model.addAttribute("typeLabels", dashboardService.getTypeLabels());
        model.addAttribute("typeCounts", dashboardService.getTypeCounts());

        // Top IPs
        model.addAttribute("topIps", dashboardService.getTopIps());

        // Alerts / Devices / Logs
        model.addAttribute("recentAlerts", dashboardService.getRecentAlerts());
        model.addAttribute("devices", dashboardService.getDevices());
        model.addAttribute("logs", dashboardService.getLatestLogs(100));

        // User infos from authentication
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
            model.addAttribute("email", "");

            Collection<? extends GrantedAuthority> auths = authentication.getAuthorities();
            List<String> authList = auths.stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(String::toUpperCase)
                    .collect(Collectors.toList());
            model.addAttribute("authorities", authList);

            String role = "USER";
            if (authList.contains("ADMIN")) {
                role = "ADMIN";
            } else if (authList.contains("ANALYST")) {
                role = "ANALYST";
            } else if (authList.contains("USER")) {
                role = "USER";
            }

            model.addAttribute("userRole", role);
            model.addAttribute("isAdmin", role.equals("ADMIN"));
            model.addAttribute("isAnalyst", role.equals("ANALYST"));
        } else {
            model.addAttribute("username", "Guest");
            model.addAttribute("email", "");
            model.addAttribute("userRole", "USER");
            model.addAttribute("isAdmin", false);
            model.addAttribute("isAnalyst", false);
            model.addAttribute("authorities", List.of());
        }

        // Severity %
        model.addAttribute("pctCrit", dashboardService.getSeverityPct("CRITICAL"));
        model.addAttribute("pctHigh", dashboardService.getSeverityPct("HIGH"));
        model.addAttribute("pctMed", dashboardService.getSeverityPct("MEDIUM"));
        model.addAttribute("pctLow", dashboardService.getSeverityPct("LOW"));

        return "dashboard";
    }
}