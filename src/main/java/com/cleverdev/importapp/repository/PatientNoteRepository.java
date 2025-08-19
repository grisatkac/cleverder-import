package com.cleverdev.importapp.repository;

import com.cleverdev.importapp.entity.PatientNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientNoteRepository extends JpaRepository<PatientNote, Long> {
    
    /**
     * Find a note by its old note GUID
     * @param oldNoteGuid the old system note GUID
     * @return Optional containing the note if found
     */
    Optional<PatientNote> findByOldNoteGuid(String oldNoteGuid);
    
    /**
     * Find all notes for a specific patient
     * @param patientId the patient ID
     * @return List of notes for the patient
     */
    List<PatientNote> findByPatientIdOrderByCreatedDateTimeDesc(Long patientId);
    
    /**
     * Check if a note exists by old note GUID
     * @param oldNoteGuid the old system note GUID
     * @return true if note exists, false otherwise
     */
    boolean existsByOldNoteGuid(String oldNoteGuid);
    
    /**
     * Find notes by old note GUIDs
     * @param oldNoteGuids list of old note GUIDs
     * @return List of matching notes
     */
    List<PatientNote> findByOldNoteGuidIn(List<String> oldNoteGuids);
}

