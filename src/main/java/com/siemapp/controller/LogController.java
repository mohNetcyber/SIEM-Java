package com.siemapp.controller;

import com.siemapp.dto.LogRequest;
import com.siemapp.engine.DetectionEngine;
import com.siemapp.model.Device;
import com.siemapp.model.LogEntry;
import com.siemapp.service.DeviceService;
import com.siemapp.service.PerformanceMetricsService;
import com.siemapp.service.logs.LogService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/logs")
@CrossOrigin("*")
public class LogController {

    private final LogService logService;
    private final DeviceService deviceService;
    private final LogWSController ws;
    private final DetectionEngine detectionEngine;
    private final PerformanceMetricsService performanceMetricsService;

    @Autowired
    public LogController(DeviceService deviceService, LogService logService, LogWSController ws,
                         DetectionEngine detectionEngine, PerformanceMetricsService performanceMetricsService) {
        this.deviceService = deviceService;
        this.logService = logService;
        this.ws = ws;
        this.detectionEngine = detectionEngine;
        this.performanceMetricsService = performanceMetricsService;
    }

    @PostMapping
    public ResponseEntity<?> receiveLog(@RequestBody LogRequest req) {
        long startTime = System.nanoTime();

        try {
            // Support both deviceName (preferred) and deviceId (legacy)
            Device device;
            if (req.getDeviceName() != null && !req.getDeviceName().isEmpty()) {
                device = deviceService.findOrCreateByName(req.getDeviceName());
            } else if (req.getDeviceId() != null) {
                device = deviceService.findById(req.getDeviceId());
            } else {
                return ResponseEntity.badRequest().body("Either deviceName or deviceId is required");
            }

            // Check if device is set to Offline - reject logs from offline devices
            if ("Offline".equalsIgnoreCase(device.getStatus())) {
                return ResponseEntity.status(403).body("Device '" + device.getName() + "' is offline. Logs rejected.");
            }

            // Update device lastSeen timestamp
            device.setLastSeen(LocalDateTime.now());
            deviceService.save(device);

            LogEntry entry = new LogEntry();
            entry.setDevice(device);
            entry.setSrcIP(req.getSrcIP());
            entry.setDstIP(req.getDstIP());
            entry.setPort(req.getPort());
            entry.setAction(req.getAction());
            entry.setSeverity(req.getSeverity());
            entry.setTime(LocalDateTime.now());

            LogEntry saved = logService.save(entry);
            ws.sendLog(saved);

            // Process log through detection engine to generate alerts automatically
            detectionEngine.process(saved);

            // Enregistrer les métriques de performance
            long processingTime = System.nanoTime() - startTime;
            performanceMetricsService.recordLogProcessed(processingTime);

            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            // Enregistrer l'erreur de traitement
            performanceMetricsService.recordError();
            throw e;
        }
    }
}