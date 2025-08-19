package com.cleverdev.importapp.controller;

import com.cleverdev.importapp.service.ImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/import")
public class ImportController {
    
    private static final Logger logger = LoggerFactory.getLogger(ImportController.class);
    
    private final ImportService importService;
    
    public ImportController(ImportService importService) {
        this.importService = importService;
    }
    
    /**
     * Trigger a manual import
     * @return Import statistics
     */
    @PostMapping("/trigger")
    public ResponseEntity<Map<String, Object>> triggerImport() {
        logger.info("Manual import triggered via REST API");
        
        try {
            ImportService.ImportStatistics statistics = importService.performImport();
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Import completed successfully");
            response.put("statistics", createStatisticsMap(statistics));
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.error("Manual import failed: {}", e.getMessage(), e);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Import failed: " + e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    /**
     * Get import status and configuration
     * @return Import status information
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getImportStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("application", "CleverDev Import Service");
        status.put("version", "1.0.0");
        status.put("status", "running");
        status.put("scheduler", "enabled");
        status.put("cron", "0 15 */2 * * *"); // Every 2 hours at 15 minutes past the hour
        
        return ResponseEntity.ok(status);
    }
    
    /**
     * Health check endpoint
     * @return Health status
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "cleverdev-import");
        health.put("timestamp", System.currentTimeMillis());
        
        return ResponseEntity.ok(health);
    }
    
    /**
     * Convert ImportStatistics to a Map for JSON response
     * @param statistics the import statistics
     * @return Map representation of statistics
     */
    private Map<String, Object> createStatisticsMap(ImportService.ImportStatistics statistics) {
        Map<String, Object> statsMap = new HashMap<>();
        statsMap.put("processedClients", statistics.getProcessedClients());
        statsMap.put("totalClients", statistics.getTotalClients());
        statsMap.put("totalActivePatients", statistics.getTotalActivePatients());
        statsMap.put("newNotes", statistics.getNewNotes());
        statsMap.put("updatedNotes", statistics.getUpdatedNotes());
        statsMap.put("errors", statistics.getErrors());
        return statsMap;
    }
}

