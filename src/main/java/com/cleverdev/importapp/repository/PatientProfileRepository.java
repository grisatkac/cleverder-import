package com.cleverdev.importapp.repository;

import com.cleverdev.importapp.entity.PatientProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, Long> {
    
    /**
     * Find a patient by their old client GUID
     * @param oldClientGuid the old system client GUID
     * @return Optional containing the patient if found
     */
    Optional<PatientProfile> findByOldClientGuid(String oldClientGuid);
    
    /**
     * Find all active patients (status_id in {200, 210, 230})
     * @return List of active patients
     */
    @Query("SELECT p FROM PatientProfile p WHERE p.statusId IN (200, 210, 230)")
    List<PatientProfile> findAllActivePatients();
    
    /**
     * Find patients by old client GUIDs
     * @param oldClientGuids list of old client GUIDs
     * @return List of matching patients
     */
    List<PatientProfile> findByOldClientGuidIn(List<String> oldClientGuids);
    
    /**
     * Check if a patient exists by old client GUID
     * @param oldClientGuid the old system client GUID
     * @return true if patient exists, false otherwise
     */
    boolean existsByOldClientGuid(String oldClientGuid);
}

