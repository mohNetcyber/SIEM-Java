package com.siemapp.controller;

import com.siemapp.service.PerformanceMetricsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Contrôleur REST pour les métriques de performance du traitement des logs.
 */
@RestController
@RequestMapping("/api/performance")
public class PerformanceController {

    private final PerformanceMetricsService performanceMetricsService;

    public PerformanceController(PerformanceMetricsService performanceMetricsService) {
        this.performanceMetricsService = performanceMetricsService;
    }

    /**
     * Récupère les métriques de performance actuelles.
     * 
     * @return métriques incluant:
     *         - totalLogsProcessed: nombre total de logs traités
     *         - logsPerMinute: logs traités dans la dernière minute
     *         - avgProcessingTimeMs: temps moyen de traitement en ms
     *         - throughputPerSecond: débit en logs/seconde
     *         - errorRatePercent: taux d'erreur en %
     *         - p50/p95/p99ProcessingTimeMs: percentiles de temps de traitement
     */
    @GetMapping("/current")
    public ResponseEntity<Map<String, Object>> getCurrentMetrics() {
        return ResponseEntity.ok(performanceMetricsService.getCurrentMetrics());
    }

    /**
     * Récupère l'historique des performances pour les graphiques.
     * 
     * @param minutes nombre de minutes d'historique (1-60, défaut: 30)
     * @return historique incluant:
     *         - labels: timestamps des snapshots
     *         - logsProcessed: nombre de logs par minute
     *         - avgProcessingTimeMs: temps moyen par minute
     *         - throughputPerSecond: débit par minute
     */
    @GetMapping("/history")
    public ResponseEntity<Map<String, Object>> getPerformanceHistory(
            @RequestParam(defaultValue = "30") int minutes) {
        int validMinutes = Math.max(1, Math.min(60, minutes));
        return ResponseEntity.ok(performanceMetricsService.getPerformanceHistory(validMinutes));
    }

    /**
     * Réinitialise les métriques de performance.
     * Nécessite les droits administrateur.
     */
    @PostMapping("/reset")
    public ResponseEntity<String> resetMetrics() {
        performanceMetricsService.resetMetrics();
        return ResponseEntity.ok("Métriques réinitialisées avec succès");
    }
}
