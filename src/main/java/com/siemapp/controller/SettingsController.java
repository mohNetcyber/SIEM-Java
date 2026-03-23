package com.siemapp.controller;

import com.siemapp.model.UserEntity;
import com.siemapp.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    private final UserService userService;

    public SettingsController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String settings(Model model, Authentication authentication) {
        addUserInfoToModel(model, authentication);
        
        // Get current user info for profile section
        if (authentication != null) {
            userService.getUserByUsername(authentication.getName())
                    .ifPresent(user -> model.addAttribute("currentUser", user));
        }
        
        // Get all users for admin section - check role directly from authentication
        if (isAdmin(authentication)) {
            List<UserEntity> users = userService.getAllUsers();
            System.out.println("DEBUG: Found " + users.size() + " users in database");
            for (UserEntity u : users) {
                System.out.println("DEBUG: User - ID: " + u.getId() + ", Username: " + u.getUsername() + ", Roles: " + u.getRoles());
            }
            model.addAttribute("users", users);
        }
        
        return "settings";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@RequestParam(required = false) String newPassword,
                                @RequestParam(required = false) String confirmPassword,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        if (authentication == null) {
            redirectAttributes.addFlashAttribute("error", "You must be logged in to update your profile.");
            return "redirect:/settings";
        }

        if (newPassword != null && !newPassword.isEmpty()) {
            if (!newPassword.equals(confirmPassword)) {
                redirectAttributes.addFlashAttribute("error", "Passwords do not match.");
                return "redirect:/settings";
            }
            
            boolean updated = userService.updateUserProfile(authentication.getName(), newPassword);
            if (updated) {
                redirectAttributes.addFlashAttribute("success", "Password updated successfully.");
            } else {
                redirectAttributes.addFlashAttribute("error", "Failed to update password.");
            }
        } else {
            redirectAttributes.addFlashAttribute("info", "No changes made.");
        }

        return "redirect:/settings";
    }

    @PostMapping("/users/create")
    public String createUser(@RequestParam String username,
                            @RequestParam String password,
                            @RequestParam String roles,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Unauthorized action.");
            return "redirect:/settings";
        }

        if (userService.existsByUsername(username)) {
            redirectAttributes.addFlashAttribute("error", "Username already exists.");
            return "redirect:/settings";
        }

        userService.createUser(username, password, roles);
        redirectAttributes.addFlashAttribute("success", "User created successfully.");
        return "redirect:/settings";
    }

    @PostMapping("/users/update/{id}")
    public String updateUser(@PathVariable Long id,
                            @RequestParam String username,
                            @RequestParam(required = false) String password,
                            @RequestParam String roles,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Unauthorized action.");
            return "redirect:/settings";
        }

        boolean updated = userService.updateUser(id, username, password, roles);
        if (updated) {
            redirectAttributes.addFlashAttribute("success", "User updated successfully.");
        } else {
            redirectAttributes.addFlashAttribute("error", "Failed to update user.");
        }
        return "redirect:/settings";
    }

    @PostMapping("/users/delete/{id}")
    public String deleteUser(@PathVariable Long id,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        if (!isAdmin(authentication)) {
            redirectAttributes.addFlashAttribute("error", "Unauthorized action.");
            return "redirect:/settings";
        }

        // Prevent admin from deleting themselves
        if (authentication != null) {
            Optional<UserEntity> userOpt = userService.getUserById(id);
            if (userOpt.isPresent() && userOpt.get().getUsername().equals(authentication.getName())) {
                redirectAttributes.addFlashAttribute("error", "You cannot delete your own account.");
                return "redirect:/settings";
            }
        }

        boolean deleted = userService.deleteUser(id);
        if (deleted) {
            redirectAttributes.addFlashAttribute("success", "User deleted successfully.");
        } else {
            redirectAttributes.addFlashAttribute("error", "Failed to delete user.");
        }
        return "redirect:/settings";
    }

    private boolean isAdmin(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(String::toUpperCase)
                .anyMatch(role -> role.equals("ADMIN") || role.equals("ROLE_ADMIN"));
    }

    private void addUserInfoToModel(Model model, Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());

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
            }

            model.addAttribute("userRole", role);
            model.addAttribute("isAdmin", role.equals("ADMIN"));
        } else {
            model.addAttribute("username", "Guest");
            model.addAttribute("userRole", "USER");
            model.addAttribute("isAdmin", false);
            model.addAttribute("authorities", List.of());
        }
    }
}
