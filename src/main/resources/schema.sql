-- Company User table
CREATE TABLE IF NOT EXISTS company_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    login VARCHAR(255) NOT NULL UNIQUE
);

-- Patient Profile table
CREATE TABLE IF NOT EXISTS patient_profile (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    old_client_guid VARCHAR(255),
    status_id SMALLINT NOT NULL
);

-- Patient Note table
CREATE TABLE IF NOT EXISTS patient_note (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_date_time TIMESTAMP NOT NULL,
    last_modified_date_time TIMESTAMP NOT NULL,
    created_by_user_id BIGINT,
    last_modified_by_user_id BIGINT,
    note VARCHAR(4000),
    patient_id BIGINT NOT NULL,
    old_note_guid VARCHAR(255) UNIQUE,
    FOREIGN KEY (created_by_user_id) REFERENCES company_user(id),
    FOREIGN KEY (last_modified_by_user_id) REFERENCES company_user(id),
    FOREIGN KEY (patient_id) REFERENCES patient_profile(id)
);

-- Indexes for better performance
CREATE INDEX IF NOT EXISTS idx_patient_profile_old_client_guid ON patient_profile(old_client_guid);
CREATE INDEX IF NOT EXISTS idx_patient_profile_status_id ON patient_profile(status_id);
CREATE INDEX IF NOT EXISTS idx_patient_note_patient_id ON patient_note(patient_id);
CREATE INDEX IF NOT EXISTS idx_patient_note_old_note_guid ON patient_note(old_note_guid);
CREATE INDEX IF NOT EXISTS idx_company_user_login ON company_user(login);

