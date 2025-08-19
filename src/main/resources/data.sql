-- Sample company users
INSERT INTO company_user (login) VALUES 
('john.doe'),
('jane.smith'),
('admin.user');

-- Sample patient profiles (active patients with status_id 200, 210, 230)
INSERT INTO patient_profile (first_name, last_name, old_client_guid, status_id) VALUES 
('John', 'Smith', 'client-guid-001', 200),
('Jane', 'Doe', 'client-guid-002', 210),
('Bob', 'Johnson', 'client-guid-003', 230),
('Alice', 'Brown', 'client-guid-004', 200),
('Charlie', 'Wilson', 'client-guid-005', 210);

-- Sample patient notes
INSERT INTO patient_note (created_date_time, last_modified_date_time, created_by_user_id, last_modified_by_user_id, note, patient_id, old_note_guid) VALUES 
('2024-01-01 10:00:00', '2024-01-01 10:00:00', 1, 1, 'Initial consultation completed', 1, 'note-guid-001'),
('2024-01-02 14:30:00', '2024-01-02 14:30:00', 2, 2, 'Follow-up appointment scheduled', 1, 'note-guid-002'),
('2024-01-03 09:15:00', '2024-01-03 09:15:00', 1, 1, 'Patient reported improvement', 2, 'note-guid-003');

