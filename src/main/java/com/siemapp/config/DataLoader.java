package com.siemapp.config;

import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.siemapp.model.Device;
import com.siemapp.model.UserEntity;
import com.siemapp.repository.DeviceRepository;
import com.siemapp.repository.UserRepository;

@Component
public class DataLoader implements CommandLineRunner {

    private final DeviceRepository deviceRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(DeviceRepository deviceRepo, UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.deviceRepo = deviceRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        // Create default devices
        if (deviceRepo.count() == 0) {
            deviceRepo.save(new Device("Firewall principal", "192.168.1.1", "active", LocalDateTime.now()));
            deviceRepo.save(new Device("Router Backbone", "10.0.0.1", "active", LocalDateTime.now()));
            deviceRepo.save(new Device("Switch Datacenter", "10.0.1.1", "active", LocalDateTime.now()));
            deviceRepo.save(new Device("Web Server", "192.168.1.50", "active", LocalDateTime.now()));
            deviceRepo.save(new Device("Mail Server", "192.168.1.60", "active", LocalDateTime.now()));
            deviceRepo.save(new Device("Database Server", "192.168.1.70", "active", LocalDateTime.now()));
            deviceRepo.save(new Device("IDS", "192.168.1.200", "active", LocalDateTime.now()));
        }

        // Create default users with BCrypt-encoded passwords
        if (userRepo.count() == 0) {
            UserEntity admin = new UserEntity();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRoles("ADMIN");
            userRepo.save(admin);

            UserEntity analyst = new UserEntity();
            analyst.setUsername("analyst");
            analyst.setPassword(passwordEncoder.encode("analyst123"));
            analyst.setRoles("ANALYST");
            userRepo.save(analyst);

            UserEntity user = new UserEntity();
            user.setUsername("user");
            user.setPassword(passwordEncoder.encode("user123"));
            user.setRoles("USER");
            userRepo.save(user);
        }
    }
}