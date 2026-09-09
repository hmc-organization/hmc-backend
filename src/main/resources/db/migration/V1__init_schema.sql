-- ==============================================================================
-- PROJECT: HMC System (Health Medical Connect - VisionX)
-- DATABASE: hmc_db (PostgreSQL) - SPRINT 2 (INFRA, GRADES, AUTH, PATIENT FLOW)
-- ==============================================================================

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
DROP TABLE IF EXISTS beds CASCADE;
DROP TABLE IF EXISTS consultation_rooms CASCADE;
DROP TABLE IF EXISTS blocks CASCADE;
DROP TABLE IF EXISTS doctors CASCADE;
DROP TABLE IF EXISTS patients CASCADE;
DROP TABLE IF EXISTS departments CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- ==============================================================================
-- 1. USERS (UPDATED: Google Auth, Profile Image, 2FA)
-- ==============================================================================
CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       first_name VARCHAR(255) NOT NULL,
                       last_name VARCHAR(255) NOT NULL,
                       email VARCHAR(255) UNIQUE NOT NULL,
                       phone VARCHAR(20),
                       password VARCHAR(255), -- NULLABLE FOR GOOGLE USERS
                       auth_provider VARCHAR(50) DEFAULT 'LOCAL', -- 'LOCAL' OR 'GOOGLE'
                       profile_image_url VARCHAR(255),
                       is_2fa_enabled BOOLEAN DEFAULT FALSE,
                       two_factor_secret VARCHAR(255),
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
                             status VARCHAR(50) DEFAULT 'INACTIVE' -- STRICT BUSINESS RULE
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
                          CONSTRAINT fk_patient_user FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 4. DOCTORS (Strict Grades Logic)
-- ==============================================================================
CREATE TABLE doctors (
                         id BIGINT PRIMARY KEY,
                         department_id BIGINT,
                         specialty VARCHAR(100) NOT NULL,
                         license_number VARCHAR(50) UNIQUE NOT NULL,
                         doctor_grade VARCHAR(50) NOT NULL, -- 'INTERNE', 'RESIDENT', 'PROF_ASSISTANT', 'PROF_AGREGE', 'CHEF_DE_SERVICE'
                         CONSTRAINT fk_doctor_user FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE,
                         CONSTRAINT fk_doctor_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL,
                         CONSTRAINT unique_dept_grade UNIQUE (department_id, doctor_grade) -- 1 Grade TYPE per Department
);

-- ==============================================================================
-- 5. BLOCKS (Transit Zone / Salle de Réveil for overflow)
-- ==============================================================================
CREATE TABLE blocks (
                        id BIGSERIAL PRIMARY KEY,
                        department_id BIGINT NOT NULL,
                        name VARCHAR(100) NOT NULL,
                        transit_capacity INT DEFAULT 2, -- Maximum capacity of stretchers in corridors/recovery room
                        current_transit_count INT DEFAULT 0, -- Live count of patients waiting in block
                        status VARCHAR(50) DEFAULT 'ACTIVE',
                        CONSTRAINT fk_block_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 6. CONSULTATION ROOMS (Separated by Room Type)
-- ==============================================================================
CREATE TABLE consultation_rooms (
                                    id BIGSERIAL PRIMARY KEY,
                                    department_id BIGINT NOT NULL,
                                    block_id BIGINT, -- Linked to block if it's an URGENCY operation room
                                    room_code VARCHAR(20) UNIQUE NOT NULL,
                                    room_type VARCHAR(50) NOT NULL, -- 'CONSULTATION' (No Beds) or 'URGENCY' (With Beds)
                                    head_doctor_id BIGINT,
                                    floor VARCHAR(50),
                                    status VARCHAR(50) DEFAULT 'ACTIVE',
                                    notes TEXT,
                                    CONSTRAINT fk_room_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE,
                                    CONSTRAINT fk_room_block FOREIGN KEY (block_id) REFERENCES blocks(id) ON DELETE SET NULL,
                                    CONSTRAINT fk_room_doctor FOREIGN KEY (head_doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 7. BEDS (Strictly inside Urgency Rooms)
-- ==============================================================================
CREATE TABLE beds (
                      id BIGSERIAL PRIMARY KEY,
                      room_id BIGINT NOT NULL,
                      bed_code VARCHAR(20) NOT NULL,
                      status VARCHAR(50) DEFAULT 'AVAILABLE', -- 'AVAILABLE', 'OCCUPIED', 'RESERVED'
                      CONSTRAINT fk_bed_room FOREIGN KEY (room_id) REFERENCES consultation_rooms(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 8. APPOINTMENTS (Patient Flow Tracking added)
-- ==============================================================================
CREATE TABLE appointments (
                              id BIGSERIAL PRIMARY KEY,
                              patient_id BIGINT NOT NULL,
                              department_id BIGINT NOT NULL,
                              doctor_id BIGINT,

    -- Location Tracking
                              current_stage VARCHAR(50) DEFAULT 'WAITING', -- 'WAITING', 'IN_BED', 'IN_SURGERY', 'IN_RECOVERY', 'DISCHARGED'
                              bed_id BIGINT,
                              active_block_id BIGINT, -- Where the patient is if in surgery/recovery

                              appointment_date DATE NOT NULL,
                              appointment_time TIME,
                              is_reserve_slot BOOLEAN DEFAULT FALSE,
                              type VARCHAR(50) DEFAULT 'SCHEDULED_VISIT',
                              visit_reason VARCHAR(255),
                              entered_symptoms TEXT NOT NULL,
                              status VARCHAR(50) DEFAULT 'PENDING',
                              created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                              CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                              CONSTRAINT fk_appointment_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE,
                              CONSTRAINT fk_appointment_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL,
                              CONSTRAINT fk_appointment_bed FOREIGN KEY (bed_id) REFERENCES beds(id) ON DELETE SET NULL,
                              CONSTRAINT fk_appointment_block FOREIGN KEY (active_block_id) REFERENCES blocks(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 9-15. OTHER TABLES (Unchanged from your structure)
-- ==============================================================================
CREATE TABLE ai_triage (
                           id BIGSERIAL PRIMARY KEY,
                           appointment_id BIGINT UNIQUE NOT NULL,
                           urgency_score INT NOT NULL,
                           priority_level VARCHAR(50) NOT NULL,
                           evaluation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                           CONSTRAINT fk_triage_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE
);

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
                                 CONSTRAINT fk_medical_record_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE
);

CREATE TABLE allergies (
                           id BIGSERIAL PRIMARY KEY,
                           name VARCHAR(100) UNIQUE NOT NULL
);

CREATE TABLE patient_allergies (
                                   patient_id BIGINT,
                                   allergy_id BIGINT,
                                   severity VARCHAR(50) NOT NULL,
                                   PRIMARY KEY (patient_id, allergy_id),
                                   CONSTRAINT fk_pat_allergy_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                                   CONSTRAINT fk_pat_allergy_allergy FOREIGN KEY (allergy_id) REFERENCES allergies(id) ON DELETE CASCADE
);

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
                               CONSTRAINT fk_prescription_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                               CONSTRAINT fk_prescription_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE RESTRICT
);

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
                          CONSTRAINT fk_invoice_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                          CONSTRAINT fk_invoice_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL
);

CREATE TABLE system_parameters (
                                   id BIGSERIAL PRIMARY KEY,
                                   param_key VARCHAR(100) UNIQUE NOT NULL,
                                   param_value VARCHAR(255) NOT NULL
);

CREATE TABLE security_audit_logs (
                                     id BIGSERIAL PRIMARY KEY,
                                     user_id BIGINT,
                                     action_performed VARCHAR(255) NOT NULL,
                                     ip_address VARCHAR(50),
                                     action_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                     CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);


-- ==============================================================================
-- SEED DATA (MOCK DATA FOR SPRINT 2 - WITH ACTIVE/INACTIVE LOGIC)
-- ==============================================================================

-- 1. USERS
INSERT INTO users (id, first_name, last_name, email, password, auth_provider, profile_image_url, is_2fa_enabled, role, status) VALUES
                                                                                                                                   (1, 'IT', 'Admin', 'admin@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, FALSE, 'IT_MANAGER', 'ACTIVE'),
                                                                                                                                   (2, 'Google', 'Patient', 'google@hmc.ma', NULL, 'GOOGLE', 'https://res.cloudinary.com/demo/image/upload/v1/patient.jpg', FALSE, 'PATIENT', 'ACTIVE'),
                                                                                                                                   (3, 'Omar', 'Amrani', 'omar@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, TRUE, 'PATIENT', 'ACTIVE'),
                                                                                                                                   (11, 'Dr', 'Interne', 'interne@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
                                                                                                                                   (12, 'Dr', 'Resident', 'resident@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
                                                                                                                                   (13, 'Dr', 'Assistant', 'assistant@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
                                                                                                                                   (14, 'Dr', 'Agrege', 'agrege@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
                                                                                                                                   (15, 'Dr', 'Chef', 'chef@hmc.ma', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE');

-- 2. PATIENTS
INSERT INTO patients (id, cin, date_of_birth, gender) VALUES
                                                          (2, 'AB123456', '1990-01-01', 'MALE'),
                                                          (3, 'AB654321', '1995-05-05', 'MALE');

-- 3. DEPARTMENTS (Cardiology ACTIVE because it will have 5 doctors, Dermatology INACTIVE)
INSERT INTO departments (id, name, status) VALUES
                                               (1, 'Cardiology', 'ACTIVE'),
                                               (2, 'Dermatology', 'INACTIVE');

-- 4. DOCTORS (Fulfilling the 5-Grade requirement for Cardiology to be ACTIVE)
INSERT INTO doctors (id, department_id, specialty, license_number, doctor_grade) VALUES
                                                                                     (11, 1, 'Cardiology', 'DOC-INT-01', 'INTERNE'),
                                                                                     (12, 1, 'Cardiology', 'DOC-RES-01', 'RESIDENT'),
                                                                                     (13, 1, 'Cardiology', 'DOC-ASS-01', 'PROF_ASSISTANT'),
                                                                                     (14, 1, 'Cardiology', 'DOC-AGR-01', 'PROF_AGREGE'),
                                                                                     (15, 1, 'Cardiology', 'DOC-CHE-01', 'CHEF_DE_SERVICE');

-- 5. BLOCKS (Transit Zone / Salle de Réveil)
INSERT INTO blocks (id, department_id, name, transit_capacity) VALUES
    (1, 1, 'Bloc Opératoire Cardio', 4);

-- 6. CONSULTATION ROOMS (2 Consultation, 4 Urgency)
INSERT INTO consultation_rooms (id, department_id, block_id, room_code, room_type, head_doctor_id) VALUES
                                                                                                       (1, 1, NULL, 'CONS-C-01', 'CONSULTATION', 11),
                                                                                                       (2, 1, NULL, 'CONS-C-02', 'CONSULTATION', 12),
                                                                                                       (3, 1, 1, 'URG-C-01', 'URGENCY', 13),
                                                                                                       (4, 1, 1, 'URG-C-02', 'URGENCY', 14),
                                                                                                       (5, 1, 1, 'URG-C-03', 'URGENCY', 15),
                                                                                                       (6, 1, 1, 'URG-C-04', 'URGENCY', NULL);

-- 7. BEDS (Assigned only to Urgency Rooms)
INSERT INTO beds (room_id, bed_code, status) VALUES
                                                 (3, 'BED-U1-01', 'AVAILABLE'),
                                                 (4, 'BED-U2-01', 'OCCUPIED'),
                                                 (5, 'BED-U3-01', 'AVAILABLE'),
                                                 (6, 'BED-U4-01', 'AVAILABLE');

-- 8. APPOINTMENTS (Tracking active states)
INSERT INTO appointments (patient_id, department_id, doctor_id, bed_id, active_block_id, current_stage, appointment_date, appointment_time, is_reserve_slot, status, entered_symptoms) VALUES
                                                                                                                                                                                           (3, 1, 13, NULL, NULL, 'WAITING', '2026-09-10', '10:00:00', FALSE, 'CONFIRMED', 'Routine check'),
                                                                                                                                                                                           (2, 1, 15, NULL, 1, 'IN_RECOVERY', CURRENT_DATE, NULL, TRUE, 'CONFIRMED', 'Urgency - After Surgery');

-- RESET SEQUENCES
SELECT setval('users_id_seq', COALESCE((SELECT MAX(id) FROM users), 1));
SELECT setval('departments_id_seq', COALESCE((SELECT MAX(id) FROM departments), 1));
SELECT setval('blocks_id_seq', COALESCE((SELECT MAX(id) FROM blocks), 1));
SELECT setval('consultation_rooms_id_seq', COALESCE((SELECT MAX(id) FROM consultation_rooms), 1));
SELECT setval('beds_id_seq', COALESCE((SELECT MAX(id) FROM beds), 1));
SELECT setval('appointments_id_seq', COALESCE((SELECT MAX(id) FROM appointments), 1));
