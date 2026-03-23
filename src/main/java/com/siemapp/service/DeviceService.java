package com.siemapp.service;

import com.siemapp.model.Device;
import com.siemapp.repository.DeviceRepository;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DeviceService {

    private static final Logger logger = LoggerFactory.getLogger(DeviceService.class);
    
    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    public List<Device> findAll() {
        List<Device> devices = deviceRepository.findAll();
        logger.info("DeviceService.findAll() returning {} devices", devices.size());
        return devices;
    }

    public List<Device> find5device() {
        return deviceRepository.findTop5By();
    }

    public Device save(Device d) {
        return deviceRepository.save(d);
    }
    
    public Device findById(Long id) {
        return deviceRepository.findById(id)
               .orElseThrow(() -> new RuntimeException("Device not found: " + id));
    }

    /**
     * Find a device by name. Throws exception if not found.
     */
    public Device findByNameStrict(String name) {
        return deviceRepository.findByName(name)
               .orElseThrow(() -> new RuntimeException("Device not found: " + name));
    }

    /**
     * Find a device by name, or create it if it doesn't exist.
     * New devices are created with status "Online" by default.
     */
    public Device findOrCreateByName(String name) {
        Optional<Device> existing = deviceRepository.findByName(name);
        if (existing.isPresent()) {
            return existing.get();
        }
        
        // Auto-create the device if it doesn't exist
        Device newDevice = new Device(name, generateIpForDevice(name), "Online", LocalDateTime.now());
        return deviceRepository.save(newDevice);
    }

    /**
     * Find a device by name (legacy method - calls findOrCreateByName for backwards compatibility)
     */
    public Device findByName(String name) {
        return findOrCreateByName(name);
    }

    /**
     * Generate a realistic IP address based on device type.
     */
    private String generateIpForDevice(String deviceName) {
        switch (deviceName.toUpperCase()) {
            case "FIREWALL":
                return "10.0.0.1";
            case "ROUTER":
                return "10.0.0.2";
            case "SWITCH":
                return "10.0.0.3";
            case "WEB_SERVER":
                return "10.0.1.10";
            case "MAIL_SERVER":
                return "10.0.1.20";
            case "DATABASE_SERVER":
                return "10.0.1.30";
            case "IDS":
                return "10.0.0.5";
            default:
                return "10.0.2." + (Math.abs(deviceName.hashCode() % 254) + 1);
        }
    }

    public void deleteById(Long id) {
        deviceRepository.deleteById(id);
    }

    public long countAll() {
        return deviceRepository.count();
    }

    public long countByStatus(String status) {
        return deviceRepository.findAll().stream()
                .filter(d -> d.getStatus() != null && d.getStatus().equalsIgnoreCase(status))
                .count();
    }
}