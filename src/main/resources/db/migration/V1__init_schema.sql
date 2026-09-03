-- ==============================================================================
-- PROJECT: HMC System (Health Medical Connect - VisionX)
-- DATABASE: hmc_db (PostgreSQL)
-- Complete database creation + seed data
-- ==============================================================================

-- IMPORTANT:
-- departments must exist before doctors and consultation_rooms because they reference it.

-- ==============================================================================
-- 0. CLEAN UP
-- ==============================================================================
DROP TABLE IF EXISTS security_audit_logs CASCADE;
DROP TABLE IF EXISTS system_parameters CASCADE;
DROP TABLE IF EXISTS invoices CASCADE;
DROP TABLE IF EXISTS prescriptions CASCADE;
DROP TABLE IF EXISTS patient_allergies CASCADE;
DROP TABLE IF EXISTS allergies CASCADE;
DROP TABLE IF EXISTS medical_records CASCADE;
DROP TABLE IF EXISTS ai_triage CASCADE;
DROP TABLE IF EXISTS appointments CASCADE;
DROP TABLE IF EXISTS consultation_rooms CASCADE;
DROP TABLE IF EXISTS doctors CASCADE;
DROP TABLE IF EXISTS patients CASCADE;
DROP TABLE IF EXISTS departments CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- ==============================================================================
-- 1. USERS
-- ==============================================================================
CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       first_name VARCHAR(255) NOT NULL,
                       last_name VARCHAR(255) NOT NULL,
                       email VARCHAR(255) UNIQUE NOT NULL,
                       phone VARCHAR(20),
                       password VARCHAR(255) NOT NULL,
                       role VARCHAR(50) NOT NULL,
                       status VARCHAR(50) DEFAULT 'ACTIVE',
                       reset_password_token VARCHAR(255),
                       token_expiration_date TIMESTAMP,
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==============================================================================
-- 2. DEPARTMENTS
-- ==============================================================================
CREATE TABLE departments (
                              id BIGSERIAL PRIMARY KEY,
                              name VARCHAR(100) UNIQUE NOT NULL,
                              description TEXT,
                              status VARCHAR(50) DEFAULT 'ACTIVE'
);

-- ==============================================================================
-- 3. PATIENTS
-- ==============================================================================
CREATE TABLE patients (
                          id BIGINT PRIMARY KEY,
                          cin VARCHAR(20) UNIQUE NOT NULL,
                          date_of_birth DATE NOT NULL,
                          gender VARCHAR(50),
                          address TEXT,
                          CONSTRAINT fk_patient_user
                              FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 4. DOCTORS
-- ==============================================================================
CREATE TABLE doctors (
                         id BIGINT PRIMARY KEY,
                         department_id BIGINT,
                         specialty VARCHAR(100) NOT NULL,
                         license_number VARCHAR(50) UNIQUE NOT NULL,
                         CONSTRAINT fk_doctor_user
                             FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE,
                         CONSTRAINT fk_doctor_department
                             FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 5. CONSULTATION ROOMS
-- ==============================================================================
CREATE TABLE consultation_rooms (
                                    id BIGSERIAL PRIMARY KEY,
                                    department_id BIGINT NOT NULL,
                                    room_code VARCHAR(20) UNIQUE NOT NULL,
                                    head_doctor_id BIGINT,
                                    bed_capacity INT DEFAULT 0,
                                    floor VARCHAR(50),
                                    status VARCHAR(50) DEFAULT 'ACTIVE',
                                    notes TEXT,
                                    CONSTRAINT fk_room_department
                                        FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE,
                                    CONSTRAINT fk_room_doctor
                                        FOREIGN KEY (head_doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 6. APPOINTMENTS
-- ==============================================================================
CREATE TABLE appointments (
                              id BIGSERIAL PRIMARY KEY,
                              patient_id BIGINT NOT NULL,
                              doctor_id BIGINT,
                              appointment_date DATE NOT NULL,
                              appointment_time TIME NOT NULL,
                              type VARCHAR(50) DEFAULT 'IN_PERSON',
                              visit_reason VARCHAR(255),
                              entered_symptoms TEXT NOT NULL,
                              status VARCHAR(50) DEFAULT 'PENDING',
                              CONSTRAINT fk_appointment_patient
                                  FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                              CONSTRAINT fk_appointment_doctor
                                  FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 7. AI TRIAGE
-- ==============================================================================
CREATE TABLE ai_triage (
                           id BIGSERIAL PRIMARY KEY,
                           appointment_id BIGINT UNIQUE NOT NULL,
                           urgency_score INT NOT NULL,
                           priority_level VARCHAR(50) NOT NULL,
                           evaluation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                           CONSTRAINT fk_triage_appointment
                               FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 8. MEDICAL RECORDS
-- ==============================================================================
CREATE TABLE medical_records (
                                 id BIGSERIAL PRIMARY KEY,
                                 patient_id BIGINT UNIQUE NOT NULL,
                                 blood_pressure VARCHAR(20),
                                 heart_rate INT,
                                 temperature DECIMAL(4,2),
                                 weight DECIMAL(5,2),
                                 spo2 INT,
                                 bmi DECIMAL(4,2),
                                 clinical_notes TEXT,
                                 last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                 CONSTRAINT fk_medical_record_patient
                                     FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 9. ALLERGIES
-- ==============================================================================
CREATE TABLE allergies (
                           id BIGSERIAL PRIMARY KEY,
                           name VARCHAR(100) UNIQUE NOT NULL
);

CREATE TABLE patient_allergies (
                                   patient_id BIGINT,
                                   allergy_id BIGINT,
                                   severity VARCHAR(50) NOT NULL,
                                   PRIMARY KEY (patient_id, allergy_id),
                                   CONSTRAINT fk_pat_allergy_patient
                                       FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                                   CONSTRAINT fk_pat_allergy_allergy
                                       FOREIGN KEY (allergy_id) REFERENCES allergies(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 10. PRESCRIPTIONS
-- ==============================================================================
CREATE TABLE prescriptions (
                               id BIGSERIAL PRIMARY KEY,
                               patient_id BIGINT NOT NULL,
                               doctor_id BIGINT NOT NULL,
                               medication VARCHAR(255) NOT NULL,
                               dosage VARCHAR(100) NOT NULL,
                               duration VARCHAR(100),
                               instructions TEXT,
                               status VARCHAR(50) DEFAULT 'ACTIVE',
                               created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                               CONSTRAINT fk_prescription_patient
                                   FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                               CONSTRAINT fk_prescription_doctor
                                   FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE RESTRICT
);

-- ==============================================================================
-- 11. INVOICES
-- ==============================================================================
CREATE TABLE invoices (
                          id BIGSERIAL PRIMARY KEY,
                          patient_id BIGINT NOT NULL,
                          appointment_id BIGINT UNIQUE,
                          service_act VARCHAR(255),
                          amount DECIMAL(10,2) NOT NULL,
                          method VARCHAR(50),
                          status VARCHAR(50) DEFAULT 'UNPAID',
                          billing_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          pdf_link VARCHAR(255),
                          CONSTRAINT fk_invoice_patient
                              FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                          CONSTRAINT fk_invoice_appointment
                              FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 12. SYSTEM PARAMETERS
-- ==============================================================================
CREATE TABLE system_parameters (
                                   id BIGSERIAL PRIMARY KEY,
                                   param_key VARCHAR(100) UNIQUE NOT NULL,
                                   param_value VARCHAR(255) NOT NULL
);

-- ==============================================================================
-- 13. SECURITY AUDIT LOGS
-- ==============================================================================
CREATE TABLE security_audit_logs (
                                     id BIGSERIAL PRIMARY KEY,
                                     user_id BIGINT,
                                     action_performed VARCHAR(255) NOT NULL,
                                     ip_address VARCHAR(50),
                                     action_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                     CONSTRAINT fk_audit_user
                                         FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 14. DEFAULT USERS
-- Password for all: newpassword123
-- ==============================================================================
INSERT INTO users
(id, first_name, last_name, email, phone, password, role, status)
VALUES
    (1, 'Marouan', 'Khabali', 'it.manager@hmc.ma', '+212600000001',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'IT_MANAGER', 'ACTIVE'),

    (2, 'Amina', 'Bennani', 'receptionist@hmc.ma', '+212600000002',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'RECEPTIONIST', 'ACTIVE'),

    (3, 'Karim', 'Tazi', 'director@hmc.ma', '+212600000003',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'DIRECTOR', 'ACTIVE'),

    (4, 'Mehdi', 'Idrissi', 'it.dev@hmc.ma', '+212600000004',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'IT_DEV', 'ACTIVE'),

    (5, 'Sarah', 'Jenkins', 'doctor@hmc.ma', '+212600000005',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'DOCTOR', 'ACTIVE'),

    (6, 'Youssef', 'Alaoui', 'patient@hmc.ma', '+212600000006',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'PATIENT', 'ACTIVE'),

    (7, 'Omar', 'Amrani', 'omar.amrani@hmc.ma', '+212600000007',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'PATIENT', 'ACTIVE'),

    (8, 'Nadia', 'El Mansouri', 'nadia.mansouri@hmc.ma', '+212600000008',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'PATIENT', 'ACTIVE'),

    (9, 'Hamza', 'Berrada', 'hamza.berrada@hmc.ma', '+212600000009',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'PATIENT', 'ACTIVE'),

    (10, 'Yassine', 'El Idrissi', 'yassine.idrissi@hmc.ma', '+212600000010',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'DOCTOR', 'ACTIVE'),

    (11, 'Salma', 'Bennani', 'salma.bennani@hmc.ma', '+212600000011',
     '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu',
     'DOCTOR', 'ACTIVE');

-- ==============================================================================
-- 15. DEPARTMENTS DATA
-- ==============================================================================
INSERT INTO departments (id, name, description, status)
VALUES
    (1, 'Cardiology', 'Heart and cardiovascular diseases', 'ACTIVE'),
    (2, 'Dermatology', 'Skin and dermatological diseases', 'ACTIVE'),
    (3, 'Pediatrics', 'Medical care for children', 'ACTIVE'),
    (4, 'General Medicine', 'General medical consultations', 'ACTIVE'),
    (5, 'Emergency', 'Emergency medical services', 'ACTIVE');

-- ==============================================================================
-- 16. DOCTORS
-- ==============================================================================
INSERT INTO doctors
(id, department_id, specialty, license_number)
VALUES
    (5, 1, 'Cardiology', 'DOC-998877'),
    (10, 1, 'Cardiology', 'DOC-112233'),
    (11, 2, 'Dermatology', 'DOC-445566');

-- ==============================================================================
-- 17. PATIENTS
-- ==============================================================================
INSERT INTO patients
(id, cin, date_of_birth, gender, address)
VALUES
    (6, 'AB123456', '2000-06-07', 'MALE', 'Tangier, Morocco'),
    (7, 'AB234567', '1998-03-15', 'MALE', 'Tangier, Morocco'),
    (8, 'CD345678', '1995-09-22', 'FEMALE', 'Tetouan, Morocco'),
    (9, 'EF456789', '2002-12-10', 'MALE', 'Tangier, Morocco');

-- ==============================================================================
-- 18. CONSULTATION ROOMS
-- ==============================================================================
INSERT INTO consultation_rooms
(department_id, room_code, head_doctor_id, bed_capacity, floor, status, notes)
VALUES
    (1, 'CARD-101', 10, 4, '1st Floor', 'ACTIVE',
     'Cardiology consultation room'),

    (2, 'DERM-201', 11, 2, '2nd Floor', 'ACTIVE',
     'Dermatology consultation room'),

    (3, 'PED-301', NULL, 3, '3rd Floor', 'ACTIVE',
     'Pediatrics room'),

    (4, 'GEN-102', NULL, 2, '1st Floor', 'ACTIVE',
     'General medicine room'),

    (5, 'ER-001', NULL, 8, 'Ground Floor', 'ACTIVE',
     'Emergency consultation room');

-- ==============================================================================
-- 19. APPOINTMENTS
-- ==============================================================================
INSERT INTO appointments
(patient_id, doctor_id, appointment_date, appointment_time,
 type, visit_reason, entered_symptoms, status)
VALUES
    (7, 10, '2026-09-01', '09:00:00',
     'IN_PERSON', 'Chest pain',
     'Chest pain and shortness of breath', 'PENDING'),

    (8, 11, '2026-09-01', '10:30:00',
     'IN_PERSON', 'Skin irritation',
     'Redness and itching on the arms', 'CONFIRMED'),

    (9, 10, '2026-09-02', '11:00:00',
     'IN_PERSON', 'Heart check-up',
     'Occasional palpitations', 'PENDING'),

    (7, 11, '2026-09-03', '14:00:00',
     'IN_PERSON', 'Skin consultation',
     'Skin rash', 'PENDING'),

    (8, NULL, '2026-09-04', '15:30:00',
     'IN_PERSON', 'General consultation',
     'Headache and fatigue', 'PENDING');

-- ==============================================================================
-- 20. AI TRIAGE
-- ==============================================================================
INSERT INTO ai_triage
(appointment_id, urgency_score, priority_level)
VALUES
    (1, 85, 'HIGH'),
    (2, 35, 'LOW'),
    (3, 65, 'MEDIUM'),
    (4, 45, 'MEDIUM'),
    (5, 25, 'LOW');

-- ==============================================================================
-- 21. MEDICAL RECORDS
-- ==============================================================================
INSERT INTO medical_records
(patient_id, blood_pressure, heart_rate, temperature,
 weight, spo2, bmi, clinical_notes)
VALUES
    (6, '118/76', 70, 36.60, 68.50, 99, 23.10,
     'Patient in good general condition.'),

    (7, '120/80', 72, 36.70, 75.50, 98, 24.80,
     'Patient in stable condition.'),

    (8, '115/75', 78, 36.60, 62.00, 99, 22.40,
     'No major abnormalities.'),

    (9, '125/82', 85, 37.00, 81.20, 97, 26.10,
     'Follow-up recommended.');

-- ==============================================================================
-- 22. ALLERGIES
-- ==============================================================================
INSERT INTO allergies (id, name)
VALUES
    (1, 'Penicillin'),
    (2, 'Peanuts'),
    (3, 'Dust'),
    (4, 'Latex'),
    (5, 'Seafood');

-- ==============================================================================
-- 23. PATIENT ALLERGIES
-- ==============================================================================
INSERT INTO patient_allergies
(patient_id, allergy_id, severity)
VALUES
    (6, 3, 'LOW'),
    (7, 1, 'HIGH'),
    (7, 3, 'MEDIUM'),
    (8, 2, 'HIGH'),
    (8, 5, 'MEDIUM'),
    (9, 4, 'LOW');

-- ==============================================================================
-- 24. PRESCRIPTIONS
-- ==============================================================================
INSERT INTO prescriptions
(patient_id, doctor_id, medication, dosage, duration, instructions, status)
VALUES
    (6, 5, 'Paracetamol', '500 mg', '5 days',
     'Take when necessary for pain.', 'ACTIVE'),

    (7, 10, 'Aspirin', '100 mg', '30 days',
     'Take once daily after breakfast.', 'ACTIVE'),

    (8, 11, 'Cetirizine', '10 mg', '10 days',
     'Take once daily in the evening.', 'ACTIVE'),

    (9, 10, 'Magnesium', '300 mg', '20 days',
     'Take once daily after dinner.', 'ACTIVE'),

    (7, 10, 'Paracetamol', '500 mg', '5 days',
     'Take when necessary for pain.', 'ACTIVE');

-- ==============================================================================
-- 25. INVOICES
-- ==============================================================================
INSERT INTO invoices
(patient_id, appointment_id, service_act, amount, method, status, pdf_link)
VALUES
    (7, 1, 'Cardiology Consultation', 350.00, 'CASH', 'PAID',
     '/invoices/invoice-001.pdf'),

    (8, 2, 'Dermatology Consultation', 300.00, 'CARD', 'PAID',
     '/invoices/invoice-002.pdf'),

    (9, 3, 'Cardiology Check-up', 400.00, 'CASH', 'UNPAID',
     NULL),

    (7, 4, 'Dermatology Consultation', 300.00, 'CARD', 'UNPAID',
     NULL),

    (8, 5, 'General Medicine Consultation', 200.00, 'CASH', 'PAID',
     '/invoices/invoice-005.pdf');

-- ==============================================================================
-- 26. SYSTEM PARAMETERS
-- ==============================================================================
INSERT INTO system_parameters (param_key, param_value)
VALUES
    ('HOSPITAL_NAME', 'Health Medical Connect'),
    ('MAX_APPOINTMENTS_PER_DAY', '50'),
    ('APPOINTMENT_DURATION_MINUTES', '30'),
    ('AI_TRIAGE_ENABLED', 'true'),
    ('SYSTEM_VERSION', '1.0.0');

-- ==============================================================================
-- 27. SECURITY AUDIT LOGS
-- ==============================================================================
INSERT INTO security_audit_logs
(user_id, action_performed, ip_address)
VALUES
    (1, 'LOGIN_SUCCESS', '192.168.1.10'),
    (2, 'PATIENT_CREATED', '192.168.1.11'),
    (3, 'DEPARTMENT_UPDATED', '192.168.1.12'),
    (4, 'SYSTEM_PARAMETER_UPDATED', '192.168.1.13'),
    (5, 'PRESCRIPTION_CREATED', '192.168.1.14');

-- ==============================================================================
-- 28. RESET SEQUENCES
-- ==============================================================================

SELECT setval('users_id_seq', COALESCE((SELECT MAX(id) FROM users), 1));
SELECT setval('departments_id_seq', COALESCE((SELECT MAX(id) FROM departments), 1));
SELECT setval('allergies_id_seq', COALESCE((SELECT MAX(id) FROM allergies), 1));

SELECT setval(
               'consultation_rooms_id_seq',
               COALESCE((SELECT MAX(id) FROM consultation_rooms), 1)
       );

SELECT setval(
               'appointments_id_seq',
               COALESCE((SELECT MAX(id) FROM appointments), 1)
       );

SELECT setval(
               'ai_triage_id_seq',
               COALESCE((SELECT MAX(id) FROM ai_triage), 1)
       );

SELECT setval(
               'medical_records_id_seq',
               COALESCE((SELECT MAX(id) FROM medical_records), 1)
       );

SELECT setval(
               'prescriptions_id_seq',
               COALESCE((SELECT MAX(id) FROM prescriptions), 1)
       );

SELECT setval(
               'invoices_id_seq',
               COALESCE((SELECT MAX(id) FROM invoices), 1)
       );

SELECT setval(
               'system_parameters_id_seq',
               COALESCE((SELECT MAX(id) FROM system_parameters), 1)
       );

SELECT setval(
               'security_audit_logs_id_seq',
               COALESCE((SELECT MAX(id) FROM security_audit_logs), 1)
       );

-- ==============================================================================
-- 29. QUICK VERIFICATION
-- ==============================================================================

SELECT 'users' AS table_name, COUNT(*) AS total FROM users
UNION ALL
SELECT 'departments', COUNT(*) FROM departments
UNION ALL
SELECT 'patients', COUNT(*) FROM patients
UNION ALL
SELECT 'doctors', COUNT(*) FROM doctors
UNION ALL
SELECT 'consultation_rooms', COUNT(*) FROM consultation_rooms
UNION ALL
SELECT 'appointments', COUNT(*) FROM appointments
UNION ALL
SELECT 'ai_triage', COUNT(*) FROM ai_triage
UNION ALL
SELECT 'medical_records', COUNT(*) FROM medical_records
UNION ALL
SELECT 'allergies', COUNT(*) FROM allergies
UNION ALL
SELECT 'patient_allergies', COUNT(*) FROM patient_allergies
UNION ALL
SELECT 'prescriptions', COUNT(*) FROM prescriptions
UNION ALL
SELECT 'invoices', COUNT(*) FROM invoices
UNION ALL
SELECT 'system_parameters', COUNT(*) FROM system_parameters
UNION ALL
SELECT 'security_audit_logs', COUNT(*) FROM security_audit_logs
ORDER BY table_name;
