package com.cleverdev.importapp.mapper;

import com.cleverdev.importapp.dto.OldSystemClient;
import com.cleverdev.importapp.dto.OldSystemNote;
import com.cleverdev.importapp.entity.CompanyUser;
import com.cleverdev.importapp.entity.PatientNote;
import com.cleverdev.importapp.entity.PatientProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import java.time.LocalDateTime;

@Mapper(componentModel = "spring")
public interface ImportMapper {

    /**
     * Map OldSystemClient to PatientProfile
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "notes", ignore = true)
    @Mapping(source = "guid", target = "oldClientGuid")
    @Mapping(target = "statusId", constant = "200") // Default to active status
    PatientProfile oldSystemClientToPatientProfile(OldSystemClient client);

    /**
     * Map OldSystemNote to PatientNote
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(source = "comments", target = "note")
    @Mapping(source = "modifiedDateTime", target = "createdDateTime")
    @Mapping(source = "modifiedDateTime", target = "lastModifiedDateTime")
    @Mapping(source = "guid", target = "oldNoteGuid")
    @Mapping(target = "createdByUser", ignore = true) // Will be set separately
    @Mapping(target = "lastModifiedByUser", ignore = true) // Will be set separately
    @Mapping(target = "patient", ignore = true) // Will be set separately
    PatientNote oldSystemNoteToPatientNote(OldSystemNote note);

    /**
     * Update existing PatientNote with data from OldSystemNote
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdDateTime", ignore = true)
    @Mapping(target = "createdByUser", ignore = true)
    @Mapping(target = "patient", ignore = true)
    @Mapping(target = "oldNoteGuid", ignore = true)
    @Mapping(source = "comments", target = "note")
    @Mapping(source = "modifiedDateTime", target = "lastModifiedDateTime")
    void updatePatientNoteFromOldSystemNote(OldSystemNote note, @MappingTarget PatientNote patientNote);

    /**
     * Map login string to CompanyUser
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdNotes", ignore = true)
    @Mapping(target = "modifiedNotes", ignore = true)
    CompanyUser loginToCompanyUser(String login);

    /**
     * Check if note has changed by comparing content and modification date
     */
    @Named("hasNoteChanged")
    default boolean hasNoteChanged(PatientNote existingNote, OldSystemNote oldNote) {
        if (existingNote == null || oldNote == null) {
            return false;
        }
        
        return !existingNote.getNote().equals(oldNote.getComments()) ||
               !existingNote.getLastModifiedDateTime().equals(oldNote.getModifiedDateTime());
    }
}

