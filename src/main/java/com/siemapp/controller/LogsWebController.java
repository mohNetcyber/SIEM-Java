package com.siemapp.controller;

import com.siemapp.model.LogEntry;
import com.siemapp.service.logs.LogService;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class LogsWebController {

    private final LogService logService;

    public LogsWebController(LogService logService) {
        this.logService = logService;
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'ANALYST')")
    public String logsPage(Model model,
                           Authentication authentication,
                           @RequestParam(value="q", required=false) String q,
                           @RequestParam(value="severity", required=false) String severity,
                           @RequestParam(value="from", required=false) String from,
                           @RequestParam(value="to", required=false) String to,
                           @RequestParam(value="page", defaultValue="0") int page,
                           @RequestParam(value="size", defaultValue="25") int size) {

        Page<LogEntry> result = logService.searchLogs(q, severity, from, to, page, size);

        model.addAttribute("page", result);
        model.addAttribute("q", q);
        model.addAttribute("severity", severity);
        model.addAttribute("from", from);
        model.addAttribute("to", to);

        // Get username and role from authentication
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
        
        // User info
        model.addAttribute("username", username);
        model.addAttribute("email", "");
        model.addAttribute("userRole", role);
        model.addAttribute("isAdmin", role.equals("ADMIN"));
        model.addAttribute("isAnalyst", role.equals("ANALYST"));

        return "logs";
    }
}