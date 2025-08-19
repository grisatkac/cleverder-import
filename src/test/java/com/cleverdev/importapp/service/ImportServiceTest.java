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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImportServiceTest {
    
    @Mock
    private OldSystemApiClient oldSystemApiClient;
    
    @Mock
    private PatientProfileRepository patientProfileRepository;
    
    @Mock
    private CompanyUserRepository companyUserRepository;
    
    @Mock
    private PatientNoteRepository patientNoteRepository;
    
    @Mock
    private ImportMapper importMapper;
    
    private ImportService importService;
    
    @BeforeEach
    void setUp() {
        importService = new ImportService(
                oldSystemApiClient,
                patientProfileRepository,
                companyUserRepository,
                patientNoteRepository,
                importMapper,
                "test-agency"
        );
    }
    
    @Test
    void testPerformImport_WithValidData_ShouldImportSuccessfully() {
        // Arrange
        OldSystemClient client = new OldSystemClient("test-agency", "client-guid-001", "John", "Doe");
        List<OldSystemClient> clients = Arrays.asList(client);
        
        PatientProfile patient = new PatientProfile();
        patient.setId(1L);
        patient.setFirstName("John");
        patient.setLastName("Doe");
        patient.setOldClientGuid("client-guid-001");
        patient.setStatusId((short) 200);
        List<PatientProfile> activePatients = Arrays.asList(patient);
        
        OldSystemNote note = new OldSystemNote("Test note", "note-guid-001", LocalDateTime.now(), "john.doe");
        List<OldSystemNote> notes = Arrays.asList(note);
        
        CompanyUser user = new CompanyUser("john.doe");
        user.setId(1L);
        
        when(oldSystemApiClient.getAllClients()).thenReturn(clients);
        when(patientProfileRepository.findAllActivePatients()).thenReturn(activePatients);
        when(oldSystemApiClient.getClientNotes(anyString(), anyString(), anyString(), anyString())).thenReturn(notes);
        when(patientNoteRepository.findByOldNoteGuid("note-guid-001")).thenReturn(Optional.empty());
        when(companyUserRepository.findByLogin("john.doe")).thenReturn(Optional.of(user));
        when(patientNoteRepository.save(any(PatientNote.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(importMapper.hasNoteChanged(any(), any())).thenReturn(false);
        when(importMapper.oldSystemNoteToPatientNote(any())).thenAnswer(invocation -> {
            OldSystemNote oldNote = invocation.getArgument(0);
            PatientNote patientNote = new PatientNote();
            patientNote.setNote(oldNote.getComments());
            patientNote.setOldNoteGuid(oldNote.getGuid());
            patientNote.setCreatedDateTime(oldNote.getModifiedDateTime());
            patientNote.setLastModifiedDateTime(oldNote.getModifiedDateTime());
            return patientNote;
        });
        when(importMapper.loginToCompanyUser(any())).thenAnswer(invocation -> {
            String login = invocation.getArgument(0);
            CompanyUser newUser = new CompanyUser();
            newUser.setLogin(login);
            return newUser;
        });
        
        // Act
        ImportService.ImportStatistics statistics = importService.performImport();
        
        // Assert
        assertNotNull(statistics);
        assertEquals(1, statistics.getProcessedClients());
        assertEquals(1, statistics.getTotalClients());
        assertEquals(1, statistics.getTotalActivePatients());
        assertEquals(1, statistics.getNewNotes());
        assertEquals(0, statistics.getUpdatedNotes());
        assertEquals(0, statistics.getErrors());
        
        verify(oldSystemApiClient).getAllClients();
        verify(patientProfileRepository).findAllActivePatients();
        verify(oldSystemApiClient).getClientNotes(eq("test-agency"), anyString(), anyString(), eq("client-guid-001"));
        verify(patientNoteRepository).findByOldNoteGuid("note-guid-001");
        verify(companyUserRepository).findByLogin("john.doe");
        verify(patientNoteRepository).save(any(PatientNote.class));
    }
    
    @Test
    void testPerformImport_WithNoMatchingPatients_ShouldSkipClient() {
        // Arrange
        OldSystemClient client = new OldSystemClient("test-agency", "client-guid-001", "John", "Doe");
        List<OldSystemClient> clients = Arrays.asList(client);
        
        List<PatientProfile> activePatients = Collections.emptyList();
        
        when(oldSystemApiClient.getAllClients()).thenReturn(clients);
        when(patientProfileRepository.findAllActivePatients()).thenReturn(activePatients);
        
        // Act
        ImportService.ImportStatistics statistics = importService.performImport();
        
        // Assert
        assertNotNull(statistics);
        assertEquals(0, statistics.getProcessedClients());
        assertEquals(1, statistics.getTotalClients());
        assertEquals(0, statistics.getTotalActivePatients());
        assertEquals(0, statistics.getNewNotes());
        assertEquals(0, statistics.getUpdatedNotes());
        assertEquals(0, statistics.getErrors());
        
        verify(oldSystemApiClient).getAllClients();
        verify(patientProfileRepository).findAllActivePatients();
        verify(oldSystemApiClient, never()).getClientNotes(anyString(), anyString(), anyString(), anyString());
    }
    
    @Test
    void testPerformImport_WithExistingNote_ShouldUpdateNote() {
        // Arrange
        OldSystemClient client = new OldSystemClient("test-agency", "client-guid-001", "John", "Doe");
        List<OldSystemClient> clients = Arrays.asList(client);
        
        PatientProfile patient = new PatientProfile();
        patient.setId(1L);
        patient.setFirstName("John");
        patient.setLastName("Doe");
        patient.setOldClientGuid("client-guid-001");
        patient.setStatusId((short) 200);
        List<PatientProfile> activePatients = Arrays.asList(patient);
        
        OldSystemNote oldNote = new OldSystemNote("Updated note", "note-guid-001", LocalDateTime.now(), "john.doe");
        List<OldSystemNote> notes = Arrays.asList(oldNote);
        
        CompanyUser user = new CompanyUser("john.doe");
        user.setId(1L);
        
        PatientNote existingNote = new PatientNote("Old note", patient, user, LocalDateTime.now().minusDays(1));
        existingNote.setId(1L);
        existingNote.setOldNoteGuid("note-guid-001");
        
        when(oldSystemApiClient.getAllClients()).thenReturn(clients);
        when(patientProfileRepository.findAllActivePatients()).thenReturn(activePatients);
        when(oldSystemApiClient.getClientNotes(anyString(), anyString(), anyString(), anyString())).thenReturn(notes);
        when(patientNoteRepository.findByOldNoteGuid("note-guid-001")).thenReturn(Optional.of(existingNote));
        when(companyUserRepository.findByLogin("john.doe")).thenReturn(Optional.of(user));
        when(patientNoteRepository.save(any(PatientNote.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        // Act
        ImportService.ImportStatistics statistics = importService.performImport();
        
        // Assert
        assertNotNull(statistics);
        assertEquals(1, statistics.getProcessedClients());
        assertEquals(0, statistics.getNewNotes());
        assertEquals(1, statistics.getUpdatedNotes());
        assertEquals(0, statistics.getErrors());
        
        verify(patientNoteRepository).save(any(PatientNote.class));
    }
    
    @Test
    void testPerformImport_WithApiError_ShouldHandleGracefully() {
        // Arrange
        when(oldSystemApiClient.getAllClients()).thenThrow(new RuntimeException("API Error"));
        
        // Act
        ImportService.ImportStatistics statistics = importService.performImport();
        
        // Assert
        assertNotNull(statistics);
        assertEquals(0, statistics.getProcessedClients());
        assertEquals(0, statistics.getTotalClients());
        assertEquals(0, statistics.getTotalActivePatients());
        assertEquals(0, statistics.getNewNotes());
        assertEquals(0, statistics.getUpdatedNotes());
        assertEquals(1, statistics.getErrors());
    }
    
    @Test
    void testPerformImport_WithUserCreation_ShouldCreateNewUser() {
        // Arrange
        OldSystemClient client = new OldSystemClient("test-agency", "client-guid-001", "John", "Doe");
        List<OldSystemClient> clients = Arrays.asList(client);
        
        PatientProfile patient = new PatientProfile();
        patient.setId(1L);
        patient.setFirstName("John");
        patient.setLastName("Doe");
        patient.setOldClientGuid("client-guid-001");
        patient.setStatusId((short) 200);
        List<PatientProfile> activePatients = Arrays.asList(patient);
        
        OldSystemNote note = new OldSystemNote("Test note", "note-guid-001", LocalDateTime.now(), "new.user");
        List<OldSystemNote> notes = Arrays.asList(note);
        
        CompanyUser newUser = new CompanyUser("new.user");
        newUser.setId(2L);
        
        when(oldSystemApiClient.getAllClients()).thenReturn(clients);
        when(patientProfileRepository.findAllActivePatients()).thenReturn(activePatients);
        when(oldSystemApiClient.getClientNotes(anyString(), anyString(), anyString(), anyString())).thenReturn(notes);
        when(patientNoteRepository.findByOldNoteGuid("note-guid-001")).thenReturn(Optional.empty());
        when(companyUserRepository.findByLogin("new.user")).thenReturn(Optional.empty());
        when(companyUserRepository.save(any(CompanyUser.class))).thenReturn(newUser);
        when(patientNoteRepository.save(any(PatientNote.class))).thenAnswer(invocation -> invocation.getArgument(0));
        
        // Act
        ImportService.ImportStatistics statistics = importService.performImport();
        
        // Assert
        assertNotNull(statistics);
        assertEquals(1, statistics.getProcessedClients());
        assertEquals(1, statistics.getNewNotes());
        assertEquals(0, statistics.getErrors());
        
        verify(companyUserRepository).findByLogin("new.user");
        verify(companyUserRepository).save(any(CompanyUser.class));
    }
}
