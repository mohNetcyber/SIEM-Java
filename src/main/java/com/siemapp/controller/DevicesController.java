package com.siemapp.controller;

import com.siemapp.model.Device;
import com.siemapp.service.DeviceService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class DevicesController {

    private static final Logger logger = LoggerFactory.getLogger(DevicesController.class);
    
    private final DeviceService deviceService;

    public DevicesController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    // Helper method to check if user is admin
    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(String::toUpperCase)
                .anyMatch(role -> role.equals("ADMIN") || role.equals("ROLE_ADMIN"));
    }

    @GetMapping("/devices")
    public String devices(Model model, Authentication authentication,
                          @RequestParam(required = false) String status,
                          @RequestParam(required = false) String search) {

        // Get devices with optional filtering
        List<Device> devices = deviceService.findAll();
        
        // Debug logging
        logger.info("=== DEVICES DEBUG ===");
        logger.info("Total devices from findAll(): {}", devices.size());

        // Apply filters - with null safety checks
        if (status != null && !status.isEmpty()) {
            devices = devices.stream()
                    .filter(d -> d.getStatus() != null && d.getStatus().equalsIgnoreCase(status))
                    .collect(Collectors.toList());
        }

        if (search != null && !search.isEmpty()) {
            String searchLower = search.toLowerCase();
            devices = devices.stream()
                    .filter(d -> (d.getName() != null && d.getName().toLowerCase().contains(searchLower)) ||
                                 (d.getIp() != null && d.getIp().toLowerCase().contains(searchLower)))
                    .collect(Collectors.toList());
        }
        
        logger.info("Devices after filtering: {}", devices.size());

        model.addAttribute("devices", devices);
        model.addAttribute("totalDevices", deviceService.countAll());
        model.addAttribute("onlineDevices", deviceService.countByStatus("Online"));
        model.addAttribute("offlineDevices", deviceService.countByStatus("Offline"));

        // User info from authentication
        addUserAttributes(model, authentication);

        return "devices";
    }

    @PostMapping("/devices/add")
    public String addDevice(@RequestParam String name,
                            @RequestParam String ip,
                            @RequestParam(defaultValue = "Offline") String status,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        // Check if user is admin
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Seul un administrateur peut ajouter un device.");
            return "redirect:/devices";
        }
        
        Device device = new Device(name, ip, status, LocalDateTime.now());
        deviceService.save(device);
        redirectAttributes.addFlashAttribute("success", "Device ajouté avec succès.");
        return "redirect:/devices";
    }

    @PostMapping("/devices/delete/{id}")
    public String deleteDevice(@PathVariable Long id,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        // Check if user is admin
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Seul un administrateur peut supprimer un device.");
            return "redirect:/devices";
        }
        
        deviceService.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "Device supprimé avec succès.");
        return "redirect:/devices";
    }

    @PostMapping("/devices/toggle-status/{id}")
    public String toggleDeviceStatus(@PathVariable Long id,
                                     Authentication authentication,
                                     RedirectAttributes redirectAttributes) {
        // Check if user is admin
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Seul un administrateur peut modifier le statut d'un device.");
            return "redirect:/devices";
        }
        
        Device device = deviceService.findById(id);
        // Toggle between Online and Offline
        if ("Online".equalsIgnoreCase(device.getStatus())) {
            device.setStatus("Offline");
        } else {
            device.setStatus("Online");
        }
        device.setLastSeen(LocalDateTime.now());
        deviceService.save(device);
        redirectAttributes.addFlashAttribute("success", "Statut du device modifié avec succès.");
        return "redirect:/devices";
    }

    @PostMapping("/devices/update/{id}")
    public String updateDevice(@PathVariable Long id,
                               @RequestParam String name,
                               @RequestParam String ip,
                               @RequestParam String status,
                               Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        // Check if user is admin
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Seul un administrateur peut modifier un device.");
            return "redirect:/devices";
        }
        
        Device device = deviceService.findById(id);
        device.setName(name);
        device.setIp(ip);
        device.setStatus(status);
        device.setLastSeen(LocalDateTime.now());
        deviceService.save(device);
        redirectAttributes.addFlashAttribute("success", "Device modifié avec succès.");
        return "redirect:/devices";
    }

    private void addUserAttributes(Model model, Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());

            Collection<? extends GrantedAuthority> auths = authentication.getAuthorities();
            List<String> authList = auths.stream()
                    .map(GrantedAuthority::getAuthority)
                    .map(String::toUpperCase)
                    .collect(Collectors.toList());

            String role = "USER";
            if (authList.contains("ADMIN") || authList.contains("ROLE_ADMIN")) {
                role = "ADMIN";
            } else if (authList.contains("ANALYST") || authList.contains("ROLE_ANALYST")) {
                role = "ANALYST";
            }

            model.addAttribute("userRole", role);
            model.addAttribute("isAdmin", role.equals("ADMIN"));
        } else {
            model.addAttribute("username", "Guest");
            model.addAttribute("userRole", "USER");
            model.addAttribute("isAdmin", false);
        }
    }
}
