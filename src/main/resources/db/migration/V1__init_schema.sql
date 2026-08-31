-- ==============================================================================
-- PROJECT: HMC System (Health Medical Connect - VisionX)
-- DATABASE: hmc_db (PostgreSQL) - Fixed for JPA @Enumerated(EnumType.STRING)
-- ==============================================================================

-- 0. Clean up existing tables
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
DROP TABLE IF EXISTS users CASCADE;

-- ==============================================================================
-- 1. CORE USERS TABLE (JPA Inheritance: JOINED Strategy parent)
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
-- 2. PATIENTS TABLE (Joined child of users)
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
-- 3. DOCTORS TABLE (Joined child of users)
-- ==============================================================================
CREATE TABLE doctors (
    id BIGINT PRIMARY KEY,
    specialty VARCHAR(100) NOT NULL,
    license_number VARCHAR(50) UNIQUE NOT NULL,
    CONSTRAINT fk_doctor_user FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 4. CONSULTATION ROOMS / SERVICES (Managed by Director)
-- ==============================================================================
CREATE TABLE consultation_rooms (
    id BIGSERIAL PRIMARY KEY,
    room_name VARCHAR(50) NOT NULL,
    room_code VARCHAR(20) UNIQUE NOT NULL,
    head_doctor_id BIGINT UNIQUE,
    bed_capacity INT DEFAULT 0,
    floor VARCHAR(50),
    is_available BOOLEAN DEFAULT TRUE,
    CONSTRAINT fk_room_doctor FOREIGN KEY (head_doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 5. APPOINTMENTS TABLE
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
    CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_appointment_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 6. AI TRIAGE TABLE
-- ==============================================================================
CREATE TABLE ai_triage (
    id BIGSERIAL PRIMARY KEY,
    appointment_id BIGINT UNIQUE NOT NULL,
    urgency_score INT NOT NULL,
    priority_level VARCHAR(50) NOT NULL,
    evaluation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_triage_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 7. MEDICAL RECORDS TABLE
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
    CONSTRAINT fk_medical_record_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 8. ALLERGIES TABLES (Many-to-Many)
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
    CONSTRAINT fk_pat_allergy_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_pat_allergy_allergy FOREIGN KEY (allergy_id) REFERENCES allergies(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 9. PRESCRIPTIONS TABLE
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
    CONSTRAINT fk_prescription_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_prescription_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 10. INVOICES TABLE
-- ==============================================================================
CREATE TABLE invoices (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    appointment_id BIGINT UNIQUE,
    service_act VARCHAR(255),
    amount DECIMAL(10, 2) NOT NULL,
    method VARCHAR(50),              
    status VARCHAR(50) DEFAULT 'UNPAID', 
    billing_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    pdf_link VARCHAR(255),
    CONSTRAINT fk_invoice_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_invoice_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 11. SYSTEM PARAMETERS
-- ==============================================================================
CREATE TABLE system_parameters (
    id BIGSERIAL PRIMARY KEY,
    param_key VARCHAR(100) UNIQUE NOT NULL,
    param_value VARCHAR(255) NOT NULL
);

-- ==============================================================================
-- 12. SECURITY AUDIT LOGS
-- ==============================================================================
CREATE TABLE security_audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    action_performed VARCHAR(255) NOT NULL,
    ip_address VARCHAR(50),
    action_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ==============================================================================
-- 13. DEFAULT SEED DATA (Test Users with Hashed Passwords)
-- Password for all is 'newpassword123'
-- ==============================================================================
INSERT INTO users (id, first_name, last_name, email, phone, password, role, status) VALUES 
(1, 'Aymane', 'Mrabet', 'it.manager@hmc.ma', '+212600000001', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'IT_MANAGER', 'ACTIVE'),
(2, 'Amina', 'Bennani', 'receptionist@hmc.ma', '+212600000002', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'RECEPTIONIST', 'ACTIVE'),
(3, 'Karim', 'Tazi', 'director@hmc.ma', '+212600000003', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'DIRECTOR', 'ACTIVE'),
(4, 'Mehdi', 'Idrissi', 'it.dev@hmc.ma', '+212600000004', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'IT_DEV', 'ACTIVE'),
(5, 'Sarah', 'Jenkins', 'doctor@hmc.ma', '+212600000005', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'DOCTOR', 'ACTIVE'),
(6, 'Youssef', 'Alaoui', 'patient@hmc.ma', '+212600000006', '$2a$10$mLJhQpROkHMF5N6DQU5W3uJC8.5rcTVqKR5rJs5OpRhtxls3WGFeu', 'PATIENT', 'ACTIVE');

INSERT INTO doctors (id, specialty, license_number) VALUES 
(5, 'Cardiology', 'DOC-998877');

INSERT INTO patients (id, cin, date_of_birth, gender, address) VALUES 
(6, 'AB123456', '2000-08-13', 'MALE', 'Tangier, Morocco');

SELECT setval('users_id_seq', (SELECT MAX(id) FROM users));