package com.siemapp.controller;

import com.siemapp.model.Alert;
import com.siemapp.service.AlertService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class AlertsWebController {

    private final AlertService alertService;

    public AlertsWebController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ANALYST')")
    public String alertsPage(Model model, Authentication authentication) {
        // Get all alerts
        List<Alert> alerts = alertService.getAllAlerts();
        
        // Get username from authentication
        String username = "Guest";
        String role = "USER";
        
        if (authentication != null && authentication.isAuthenticated()) {
            username = authentication.getName();
            
            Collection<? extends GrantedAuthority> auths = authentication.getAuthorities();
            List<String> authList = auths.stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(String::toUpperCase)
                    .collect(Collectors.toList());
            
            if (authList.contains("ADMIN")) {
                role = "ADMIN";
            } else if (authList.contains("ANALYST")) {
                role = "ANALYST";
            }
        }
        
        // Stats
        model.addAttribute("activeAlerts", alertService.countActiveAlerts());
        model.addAttribute("criticalAlerts", alertService.countCriticalAlerts());
        model.addAttribute("myAlerts", alertService.countByAssignedTo(username));
        model.addAttribute("totalAlerts", alerts.size());
        model.addAttribute("avgResolutionTime", "2h 15m");
        
        // Alerts list
        model.addAttribute("alerts", alerts);
        
        // Filter options
        model.addAttribute("severities", alertService.getDistinctSeverities());
        model.addAttribute("statuses", alertService.getDistinctStatuses());
        model.addAttribute("types", alertService.getDistinctTypes());
        
        // User info from authentication
        model.addAttribute("username", username);
        model.addAttribute("email", "");
        model.addAttribute("userRole", role);
        model.addAttribute("isAdmin", role.equals("ADMIN"));
        model.addAttribute("isAnalyst", role.equals("ANALYST"));
        model.addAttribute("notificationCount", alertService.countActiveAlerts());
        
        return "alerts";
    }
}