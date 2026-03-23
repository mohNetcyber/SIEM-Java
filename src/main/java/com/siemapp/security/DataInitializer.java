package com.siemapp.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.siemapp.model.Device;
import com.siemapp.model.UserEntity;
import com.siemapp.repository.DeviceRepository;
import com.siemapp.repository.UserRepository;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, DeviceRepository deviceRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        initializeDevices();
        initializeUsers();
    }

    private void initializeDevices() {
        // Device definitions matching Python scripts (data/device_types.py)
        // The order matters - devices will get IDs 1-7 in this order
        String[][] devices = {
            {"FIREWALL", "192.168.1.1"},
            {"ROUTER", "192.168.1.2"},
            {"SWITCH", "192.168.1.3"},
            {"WEB_SERVER", "192.168.1.10"},
            {"MAIL_SERVER", "192.168.1.11"},
            {"DATABASE_SERVER", "192.168.1.12"},
            {"IDS", "192.168.1.20"},
        };

        for (String[] deviceData : devices) {
            String name = deviceData[0];
            String ip = deviceData[1];

            if (deviceRepository.findByName(name).isEmpty()) {
                Device device = new Device();
                device.setName(name);
                device.setIp(ip);
                device.setStatus("ONLINE");
                device.setLastSeen(LocalDateTime.now());
                Device saved = deviceRepository.save(device);
                logger.info("Created device: {} (id={})", saved.getName(), saved.getId());
            }
        }

        logger.info("Total devices in DB: {}", deviceRepository.count());
    }

    private void initializeUsers() {
        // Create default admin
        if (userRepository.findByUsername("admin").isEmpty()) {
            UserEntity u = new UserEntity();
            u.setUsername("admin");
            u.setPassword(passwordEncoder.encode("admin123"));
            u.setRoles("ADMIN");
            UserEntity saved = userRepository.save(u);
            logger.info("Created default user: {} (id={})", saved.getUsername(), saved.getId());
        }

        // Create default analyst
        if (userRepository.findByUsername("analyst").isEmpty()) {
            UserEntity u = new UserEntity();
            u.setUsername("analyst");
            u.setPassword(passwordEncoder.encode("analyst123"));
            u.setRoles("ANALYST");
            UserEntity saved = userRepository.save(u);
            logger.info("Created default user: {} (id={})", saved.getUsername(), saved.getId());
        }

        // Create default regular user
        if (userRepository.findByUsername("user").isEmpty()) {
            UserEntity u = new UserEntity();
            u.setUsername("user");
            u.setPassword(passwordEncoder.encode("user123"));
            u.setRoles("USER");
            UserEntity saved = userRepository.save(u);
            logger.info("Created default user: {} (id={})", saved.getUsername(), saved.getId());
        }

        // Log existing users count
        long count = userRepository.count();
        logger.info("Total users in DB: {}", count);
        userRepository.findAll().forEach(u -> 
            logger.info("User in DB: id={}, username={}, roles={}", u.getId(), u.getUsername(), u.getRoles())
        );
    }
}