package com.cleverdev.importapp.service;

import com.cleverdev.importapp.client.OldSystemApiClient;
import com.cleverdev.importapp.dto.OldSystemClient;
import com.cleverdev.importapp.dto.OldSystemNote;
import com.cleverdev.importapp.entity.CompanyUser;
import com.cleverdev.importapp.entity.PatientNote;
import com.cleverdev.importapp.entity.PatientProfile;
import com.cleverdev.importapp.mapper.ImportMapper;
import com.cleverdev.importapp.repository.CompanyUserRepository;
import com.cleverdev.importapp.repository.PatientNoteRepository;
import com.cleverdev.importapp.repository.PatientProfileRepository;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class ImportService {
    
    private static final Logger logger = LoggerFactory.getLogger(ImportService.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final OldSystemApiClient oldSystemApiClient;
    private final PatientProfileRepository patientProfileRepository;
    private final CompanyUserRepository companyUserRepository;
    private final PatientNoteRepository patientNoteRepository;
    private final ImportMapper importMapper;
    @Value("${old-system.api.default-agency:default}")
    private final String defaultAgency;

    
    /**
     * Scheduled import job that runs every 2 hours at 15 minutes past the hour
     */
    @Scheduled(cron = "${scheduler.import.cron}")
    @Transactional
    public void scheduledImport() {
        if (!isImportEnabled()) {
            logger.info("Import is disabled, skipping scheduled import");
            return;
        }
        
        logger.info("Starting scheduled import process");
        long startTime = System.currentTimeMillis();
        
        try {
            ImportStatistics statistics = performImport();
            long duration = System.currentTimeMillis() - startTime;
            
            logger.info("Import completed successfully in {} ms. Statistics: {}", duration, statistics);
            
        } catch (Exception e) {
            logger.error("Import failed: {}", e.getMessage(), e);
        }
    }
    
    /**
     * Perform the import process
     * @return Import statistics
     */
    @Transactional
    public ImportStatistics performImport() {
        ImportStatistics statistics = new ImportStatistics();
        
        try {
            // Step 1: Get all clients from Old System
            logger.info("Step 1: Fetching clients from Old System");
            List<OldSystemClient> oldSystemClients = oldSystemApiClient.getAllClients();
            statistics.setTotalClients(oldSystemClients.size());
            logger.info("Fetched {} clients from Old System", oldSystemClients.size());
            
            // Step 2: Get all active patients from New System
            logger.info("Step 2: Fetching active patients from New System");
            List<PatientProfile> activePatients = patientProfileRepository.findAllActivePatients();
            statistics.setTotalActivePatients(activePatients.size());
            logger.info("Found {} active patients in New System", activePatients.size());
            
            // Step 3: Process each client and import notes
            logger.info("Step 3: Processing clients and importing notes");
            for (OldSystemClient client : oldSystemClients) {
                try {
                    processClient(client, activePatients, statistics);
                } catch (Exception e) {
                    logger.error("Failed to process client {}: {}", client.getGuid(), e.getMessage(), e);
                    statistics.incrementErrors();
                }
            }
            
            logger.info("Import process completed. Processed {} clients, {} notes imported, {} notes updated, {} errors",
                    statistics.getProcessedClients(), statistics.getNewNotes(), statistics.getUpdatedNotes(), statistics.getErrors());
            
        } catch (Exception e) {
            logger.error("Import process failed: {}", e.getMessage(), e);
            statistics.incrementErrors();
        }
        
        return statistics;
    }
    
    /**
     * Process a single client and import their notes
     * @param client the client from Old System
     * @param activePatients list of active patients in New System
     * @param statistics import statistics to update
     */
    private void processClient(OldSystemClient client, List<PatientProfile> activePatients, ImportStatistics statistics) {
        // Find matching patient in New System
        Optional<PatientProfile> matchingPatient = activePatients.stream()
                .filter(patient -> client.getGuid().equals(patient.getOldClientGuid()))
                .findFirst();
        
        if (matchingPatient.isEmpty()) {
            logger.debug("No matching active patient found for client {}", client.getGuid());
            return;
        }
        
        PatientProfile patient = matchingPatient.get();
        statistics.incrementProcessedClients();
        
        // Get notes for this client from Old System
        String dateFrom = LocalDateTime.now().minusDays(30).format(DATE_FORMATTER);
        String dateTo = LocalDateTime.now().format(DATE_FORMATTER);
        
        List<OldSystemNote> clientNotes = oldSystemApiClient.getClientNotes(
                defaultAgency, dateFrom, dateTo, client.getGuid());
        
        // Process each note
        for (OldSystemNote oldNote : clientNotes) {
            try {
                processNote(oldNote, patient, statistics);
            } catch (Exception e) {
                logger.error("Failed to process note {} for client {}: {}", 
                        oldNote.getGuid(), client.getGuid(), e.getMessage(), e);
                statistics.incrementErrors();
            }
        }
    }
    
    /**
     * Process a single note and save/update it in the New System
     * @param oldNote the note from Old System
     * @param patient the patient in New System
     * @param statistics import statistics to update
     */
    private void processNote(OldSystemNote oldNote, PatientProfile patient, ImportStatistics statistics) {
        // Check if note already exists
        Optional<PatientNote> existingNote = patientNoteRepository.findByOldNoteGuid(oldNote.getGuid());
        
        if (existingNote.isPresent()) {
            // Update existing note if it has changed
            PatientNote note = existingNote.get();
            if (hasNoteChanged(note, oldNote)) {
                updateNote(note, oldNote);
                statistics.incrementUpdatedNotes();
                logger.debug("Updated note {} for patient {}", oldNote.getGuid(), patient.getId());
            }
        } else {
            // Create new note
            createNote(oldNote, patient);
            statistics.incrementNewNotes();
            logger.debug("Created new note {} for patient {}", oldNote.getGuid(), patient.getId());
        }
    }
    
    /**
     * Check if a note has changed compared to the Old System version
     * @param existingNote the existing note in New System
     * @param oldNote the note from Old System
     * @return true if the note has changed
     */
    private boolean hasNoteChanged(PatientNote existingNote, OldSystemNote oldNote) {
        return importMapper.hasNoteChanged(existingNote, oldNote);
    }
    
    /**
     * Update an existing note with data from Old System
     * @param existingNote the existing note to update
     * @param oldNote the note data from Old System
     */
    private void updateNote(PatientNote existingNote, OldSystemNote oldNote) {
        CompanyUser user = getOrCreateUser(oldNote.getLoggedUser());
        
        importMapper.updatePatientNoteFromOldSystemNote(oldNote, existingNote);
        existingNote.setLastModifiedByUser(user);
        
        patientNoteRepository.save(existingNote);
    }
    
    /**
     * Create a new note from Old System data
     * @param oldNote the note data from Old System
     * @param patient the patient to associate the note with
     */
    private void createNote(OldSystemNote oldNote, PatientProfile patient) {
        CompanyUser user = getOrCreateUser(oldNote.getLoggedUser());
        
        PatientNote newNote = importMapper.oldSystemNoteToPatientNote(oldNote);
        newNote.setPatient(patient);
        newNote.setCreatedByUser(user);
        newNote.setLastModifiedByUser(user);
        
        patientNoteRepository.save(newNote);
    }
    
    /**
     * Get or create a user by login
     * @param login the user login
     * @return the user entity
     */
    private CompanyUser getOrCreateUser(String login) {
        Optional<CompanyUser> existingUser = companyUserRepository.findByLogin(login);
        if (existingUser.isPresent()) {
            return existingUser.get();
        }
        
        CompanyUser newUser = importMapper.loginToCompanyUser(login);
        return companyUserRepository.save(newUser);
    }
    
    /**
     * Check if import is enabled
     * @return true if import is enabled
     */
    private boolean isImportEnabled() {
        // This could be made configurable via properties
        return true;
    }
    
    /**
     * Import statistics class
     */
    @Getter
    public static class ImportStatistics {
        private final AtomicInteger processedClients = new AtomicInteger(0);

        private final AtomicInteger totalClients = new AtomicInteger(0);
        private final AtomicInteger totalActivePatients = new AtomicInteger(0);
        private final AtomicInteger newNotes = new AtomicInteger(0);
        private final AtomicInteger updatedNotes = new AtomicInteger(0);
        private final AtomicInteger errors = new AtomicInteger(0);
        
        public void incrementProcessedClients() {
            processedClients.incrementAndGet();
        }
        
        public void incrementNewNotes() {
            newNotes.incrementAndGet();
        }
        
        public void incrementUpdatedNotes() {
            updatedNotes.incrementAndGet();
        }
        
        public void incrementErrors() {
            errors.incrementAndGet();
        }

        public void setTotalClients(int totalClients) { this.totalClients.set(totalClients); }
        public void setTotalActivePatients(int totalActivePatients) { this.totalActivePatients.set(totalActivePatients); }
        
        @Override
        public String toString() {
            return String.format("ImportStatistics{processedClients=%d, totalClients=%d, totalActivePatients=%d, newNotes=%d, updatedNotes=%d, errors=%d}",
                    processedClients.get(), totalClients.get(), totalActivePatients.get(), newNotes.get(), updatedNotes.get(), errors.get());
        }
    }
}
