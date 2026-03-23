package com.siemapp.controller;

import com.siemapp.model.Device;
import com.siemapp.repository.DeviceRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
@CrossOrigin("*")
public class DeviceRestController {

    private final DeviceRepository deviceRepository;

    public DeviceRestController(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    /**
     * Debug endpoint to get all devices directly from the repository
     */
    @GetMapping
    public List<Device> getAllDevices() {
        return deviceRepository.findAll();
    }

    @GetMapping("/count")
    public long getDeviceCount() {
        return deviceRepository.count();
    }
}
