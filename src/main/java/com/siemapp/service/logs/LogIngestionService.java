package com.siemapp.service.logs;

import com.siemapp.dto.LogRequest;
import com.siemapp.model.LogEntry;
import com.siemapp.model.Device;
import com.siemapp.repository.LogRepository;
import com.siemapp.engine.DetectionEngine;
import com.siemapp.service.PerformanceMetricsService;

import org.springframework.stereotype.Service;

@Service
public class LogIngestionService {

    private final LogRepository logRepository;
    private final DetectionEngine detectionEngine;
    private final PerformanceMetricsService performanceMetricsService;

    // Explicit constructor instead of Lombok-generated one
    public LogIngestionService(LogRepository logRepository, DetectionEngine detectionEngine,
                               PerformanceMetricsService performanceMetricsService) {
        this.logRepository = logRepository;
        this.detectionEngine = detectionEngine;
        this.performanceMetricsService = performanceMetricsService;
    }

    public LogEntry ingest(LogRequest req) {
        long startTime = System.nanoTime();
        
        try {
            LogEntry log = new LogEntry();

            // Map incoming DTO fields to the LogEntry model fields
            log.setSrcIP(req.getSrcIP());
            log.setDstIP(req.getDstIP());
            log.setPort(req.getPort());
            log.setAction(req.getAction());
            log.setSeverity(req.getSeverity());

            // If a deviceId is provided, attach a Device stub with that id
            if (req.getDeviceId() != null) {
                Device device = new Device();
                device.setId(req.getDeviceId());
                log.setDevice(device);
            }

            // Sauvegarde en BDD
            logRepository.save(log);

            // Analyse pour générer des alertes
            detectionEngine.process(log);

            // Enregistrer les métriques de performance
            long processingTime = System.nanoTime() - startTime;
            performanceMetricsService.recordLogProcessed(processingTime);

            return log;
        } catch (Exception e) {
            // Enregistrer l'erreur
            performanceMetricsService.recordError();
            throw e;
        }
    }
}