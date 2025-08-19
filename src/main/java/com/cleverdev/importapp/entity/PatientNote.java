package com.cleverdev.importapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.Hibernate;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "patient_note")
@Getter
@Setter
@ToString
@RequiredArgsConstructor
@NoArgsConstructor
@AllArgsConstructor
public class PatientNote {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "created_date_time", nullable = false)
    private LocalDateTime createdDateTime;
    
    @Column(name = "last_modified_date_time", nullable = false)
    private LocalDateTime lastModifiedDateTime;
    
    @ManyToOne
    @JoinColumn(name = "created_by_user_id")
    private CompanyUser createdByUser;
    
    @ManyToOne
    @JoinColumn(name = "last_modified_by_user_id")
    private CompanyUser lastModifiedByUser;
    
    @Column(name = "note", length = 4000)
    private String note;
    
    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private PatientProfile patient;
    
    @Column(name = "old_note_guid", unique = true)
    private String oldNoteGuid;
    
    // Additional constructor for convenience
    public PatientNote(String note, PatientProfile patient, CompanyUser createdByUser, LocalDateTime createdDateTime) {
        this.note = note;
        this.patient = patient;
        this.createdByUser = createdByUser;
        this.lastModifiedByUser = createdByUser;
        this.createdDateTime = createdDateTime;
        this.lastModifiedDateTime = createdDateTime;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        PatientNote that = (PatientNote) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
