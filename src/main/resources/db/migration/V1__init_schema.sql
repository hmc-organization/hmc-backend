-- ==============================================================================
-- PROJECT: HMC System (Health Medical Connect - VisionX)
-- DATABASE: hmc_db (PostgreSQL) - SPRINT 2 (SECURITY LOCKOUT + NO BLOCKS + FULL PATIENT FLOW)
-- ==============================================================================

-- ==============================================================================
-- 0. CLEAN UP
-- ==============================================================================
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS notification_preferences CASCADE;
DROP TABLE IF EXISTS security_audit_logs CASCADE;
DROP TABLE IF EXISTS system_parameters CASCADE;
DROP TABLE IF EXISTS invoices CASCADE;
DROP TABLE IF EXISTS prescriptions CASCADE;
DROP TABLE IF EXISTS patient_allergies CASCADE;
DROP TABLE IF EXISTS allergies CASCADE;
DROP TABLE IF EXISTS medical_records CASCADE;
DROP TABLE IF EXISTS ai_triage CASCADE;
DROP TABLE IF EXISTS appointment_documents CASCADE;
DROP TABLE IF EXISTS appointments CASCADE;
DROP TABLE IF EXISTS beds CASCADE;
DROP TABLE IF EXISTS consultation_rooms CASCADE;
DROP TABLE IF EXISTS blocks CASCADE;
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
    email VARCHAR(255) UNIQUE,
    phone VARCHAR(20),
    password VARCHAR(255),
    auth_provider VARCHAR(50) DEFAULT 'LOCAL',
    profile_image_url VARCHAR(255),
    is_2fa_enabled BOOLEAN DEFAULT FALSE,
    two_factor_secret VARCHAR(255),
    role VARCHAR(50) NOT NULL,
    status VARCHAR(50) DEFAULT 'ACTIVE',
    reset_password_token VARCHAR(255),
    token_expiration_date TIMESTAMP,
    failed_login_attempts INT DEFAULT 0,
    account_locked_until TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT chk_users_auth_provider CHECK (auth_provider IN ('LOCAL', 'GOOGLE')),
    CONSTRAINT chk_users_role CHECK (role IN ('IT_MANAGER', 'RECEPTIONIST', 'DIRECTOR', 'IT_DEV', 'DOCTOR', 'PATIENT')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED', 'SUSPENDED'))
);

-- ==============================================================================
-- 2. DEPARTMENTS
-- ==============================================================================
CREATE TABLE departments (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL,
    description TEXT,
    status VARCHAR(50) DEFAULT 'INACTIVE',
    
    CONSTRAINT chk_departments_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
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
    CONSTRAINT fk_patient_user FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE,
    
    CONSTRAINT chk_patients_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER'))
);

-- ==============================================================================
-- 4. DOCTORS
-- ==============================================================================
CREATE TABLE doctors (
    id BIGINT PRIMARY KEY,
    department_id BIGINT,
    specialty VARCHAR(100) NOT NULL,
    license_number VARCHAR(50) UNIQUE NOT NULL,
    doctor_grade VARCHAR(50) NOT NULL,
    CONSTRAINT fk_doctor_user FOREIGN KEY (id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_doctor_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL,
    CONSTRAINT unique_dept_grade UNIQUE (department_id, doctor_grade),
    
    CONSTRAINT chk_doctors_grade CHECK (doctor_grade IN ('INTERNE', 'RESIDENT', 'PROF_ASSISTANT', 'PROF_AGREGE', 'CHEF_DE_SERVICE'))
);

-- ==============================================================================
-- 5. CONSULTATION ROOMS
-- ==============================================================================
CREATE TABLE consultation_rooms (
    id BIGSERIAL PRIMARY KEY,
    department_id BIGINT NOT NULL,
    room_code VARCHAR(20) UNIQUE NOT NULL,
    room_type VARCHAR(50) NOT NULL,
    name VARCHAR(100),
    capacite INT DEFAULT 0,
    head_doctor_id BIGINT,
    status VARCHAR(50) DEFAULT 'ACTIVE',
    notes TEXT,
    CONSTRAINT fk_room_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE,
    CONSTRAINT fk_room_doctor FOREIGN KEY (head_doctor_id) REFERENCES doctors(id) ON DELETE SET NULL,
    
    CONSTRAINT chk_rooms_type CHECK (room_type IN ('CONSULTATION', 'URGENCY')),
    CONSTRAINT chk_rooms_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

-- ==============================================================================
-- 6. BEDS 
-- ==============================================================================
CREATE TABLE beds (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL,
    bed_code VARCHAR(20) NOT NULL,
    status VARCHAR(50) DEFAULT 'AVAILABLE',
    CONSTRAINT fk_bed_room FOREIGN KEY (room_id) REFERENCES consultation_rooms(id) ON DELETE CASCADE,
    
    CONSTRAINT chk_beds_status CHECK (status IN ('AVAILABLE', 'OCCUPIED', 'RESERVED'))
);

-- ==============================================================================
-- 7. APPOINTMENTS
-- ==============================================================================
CREATE TABLE appointments (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    doctor_id BIGINT,

    current_stage VARCHAR(50) DEFAULT 'WAITING',
    bed_id BIGINT, 

    appointment_date DATE NOT NULL,
    appointment_time TIME,
    is_reserve_slot BOOLEAN DEFAULT FALSE,
    type VARCHAR(50) DEFAULT 'CONSULTATION',
    visit_reason VARCHAR(255),
    entered_symptoms TEXT NOT NULL,
    status VARCHAR(50) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Consultation chrono (Workspace médecin) : "Start" / "End consultation"
    started_at TIMESTAMP, -- rempli au clic sur "Start"
    ended_at   TIMESTAMP, -- rempli au clic sur "End consultation", sert au calcul de la durée moyenne

    
    emergency_en_route BOOLEAN NOT NULL DEFAULT FALSE,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_at TIMESTAMP,
    completed_at TIMESTAMP,
    
    CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_appointment_dept FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE CASCADE,
    CONSTRAINT fk_appointment_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE SET NULL,
    CONSTRAINT fk_appointment_bed FOREIGN KEY (bed_id) REFERENCES beds(id) ON DELETE SET NULL,
    CONSTRAINT chk_appointment_times CHECK (ended_at IS NULL OR started_at IS NULL OR ended_at >= started_at),
    CONSTRAINT chk_appointment_status CHECK (status IN ('PENDING', 'TRIAGE_PENDING', 'WAITING_RECEPTION', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_SHOW', 'REJECTED', 'TRANSFER_REQUIRED', 'WAITLIST')),
    CONSTRAINT chk_appointment_type CHECK (type IN ('CONSULTATION', 'FOLLOW_UP', 'EMERGENCY')),
    CONSTRAINT chk_appointment_stage CHECK (current_stage IN
        ('WAITING', 'IN_URGENCY_ROOM', 'IN_SURGERY', 'IN_ICU', 'IN_SURVEILLANCE', 'DISCHARGED', 'DECEASED'))
);

-- Prevent double-booking the same doctor on the same planned slot
-- (CONSULTATION/FOLLOW_UP are planned slots to protect; EMERGENCY is a walk-in, excluded)
CREATE UNIQUE INDEX uq_appointment_doctor_slot
    ON appointments (doctor_id, appointment_date, appointment_time)
    WHERE type IN ('CONSULTATION', 'FOLLOW_UP') AND status <> 'CANCELLED';

-- ==============================================================================
-- 7.5 APPOINTMENT DOCUMENTS
-- ==============================================================================
CREATE TABLE appointment_documents (
    id BIGSERIAL PRIMARY KEY,
    appointment_id BIGINT NOT NULL,
    cloudinary_url VARCHAR(255),
    cloudinary_public_id VARCHAR(255),
    original_filename VARCHAR(255),
    content_type VARCHAR(100),
    file_size_bytes BIGINT,
    extraction_status VARCHAR(50),
    extracted_text TEXT,
    extraction_error TEXT,
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_document_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE
);

-- ==============================================================================
-- 8. AI TRIAGE
-- ==============================================================================
CREATE TABLE ai_triage (
    id BIGSERIAL PRIMARY KEY,
    appointment_id BIGINT UNIQUE NOT NULL,
    urgency_score INT NOT NULL,
    priority_level VARCHAR(50) NOT NULL,
    evaluation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    triage_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    model_name VARCHAR(120),
    prompt_version VARCHAR(50),
    extracted_context TEXT,
    raw_response JSONB,
    evaluated_by VARCHAR(30) NOT NULL DEFAULT 'OLLAMA',
    
    CONSTRAINT fk_triage_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE,
    
    CONSTRAINT chk_ai_triage_score CHECK (urgency_score BETWEEN 0 AND 100),
    CONSTRAINT chk_ai_triage_priority CHECK (priority_level IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'Urgent', 'URGENT', 'Critical', 'Standard', 'STANDARD')),
    CONSTRAINT chk_ai_triage_status CHECK (triage_status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'REVIEW_REQUIRED'))
);

-- ==============================================================================
-- 9. NOTIFICATIONS & PREFERENCES
-- ==============================================================================
CREATE TABLE notification_preferences (
    user_id BIGINT PRIMARY KEY,
    in_app_enabled BOOLEAN DEFAULT TRUE,
    sms_enabled BOOLEAN DEFAULT TRUE,
    email_enabled BOOLEAN DEFAULT FALSE,
    CONSTRAINT fk_prefs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) DEFAULT 'INFO',
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    appointment_id BIGINT,
    channel VARCHAR(20),
    
    CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE,
    
    CONSTRAINT chk_notification_type CHECK (type IN ('CRITICAL', 'INFO', 'SUCCESS', 'WARNING')),
    CONSTRAINT chk_notification_channel CHECK (channel IS NULL OR channel IN ('IN_APP', 'SMS', 'EMAIL'))
);

-- ==============================================================================
-- 10-15. OTHER TABLES 
-- ==============================================================================
CREATE TABLE medical_records (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT UNIQUE NOT NULL,
    blood_pressure VARCHAR(20),
    heart_rate INT,
    temperature DECIMAL(4,2),
    weight DECIMAL(5,2),
    height DECIMAL(5,2),
    spo2 INT,
    bmi DECIMAL(4,2),
    clinical_notes TEXT,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_medical_record_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE
);

CREATE TABLE patient_documents (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    uploaded_by_doctor_id BIGINT,
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    file_type VARCHAR(20), -- 'PDF', 'IMG', 'OTHER'
    cloudinary_public_id VARCHAR(255),
    cloudinary_resource_type VARCHAR(20),
    uploaded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_doc_patient FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_doctor FOREIGN KEY (uploaded_by_doctor_id) REFERENCES doctors(id) ON DELETE SET NULL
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
    CONSTRAINT fk_pat_allergy_allergy FOREIGN KEY (allergy_id) REFERENCES allergies(id) ON DELETE CASCADE,
    
    CONSTRAINT chk_allergy_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL', 'MILD', 'MODERATE', 'SEVERE'))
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
    CONSTRAINT fk_prescription_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id) ON DELETE RESTRICT,
    
    CONSTRAINT chk_prescription_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'CANCELLED', 'COMPLETED'))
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
    CONSTRAINT fk_invoice_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL,
    
    CONSTRAINT chk_invoice_status CHECK (status IN ('UNPAID', 'PAID', 'CANCELLED', 'REFUNDED')),
    CONSTRAINT chk_invoice_method CHECK (method IS NULL OR method IN ('CASH', 'CARD', 'INSURANCE', 'TRANSFER'))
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
-- SEED DATA
-- ==============================================================================

-- 1. USERS
INSERT INTO users (id, first_name, last_name, email, phone, password, auth_provider, profile_image_url, is_2fa_enabled, role, status) VALUES
(1, 'Marouan', 'Khabali', 'it.manager@hmc.ma', '0600000001', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'IT_MANAGER', 'ACTIVE'),
(2, 'Amina', 'Bennani', 'receptionist@hmc.ma', '0600000002', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'RECEPTIONIST', 'ACTIVE'),
(3, 'Karim', 'Tazi', 'director@hmc.ma', '0600000003', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DIRECTOR', 'ACTIVE'),
(4, 'Mehdi', 'Idrissi', 'it.dev@hmc.ma', '0600000004', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'IT_DEV', 'ACTIVE'),
(5, 'Sarah', 'Jenkins', 'doctor@hmc.ma', '0600000005', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(6, 'Youssef', 'Alaoui', 'abdelmoiz.benmbarek@gmail.com', '0688832311', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'PATIENT', 'ACTIVE'),
(7, 'Omar', 'Amrani', 'omar.amrani@hmc.ma', '0600000007', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, TRUE, 'PATIENT', 'ACTIVE'),
(8, 'Nadia', 'El Mansouri', 'nadia.mansouri@hmc.ma', '0600000008', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'PATIENT', 'ACTIVE'),
(9, 'Hamza', 'Berrada', 'hamza.berrada@hmc.ma', '0600000009', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'PATIENT', 'INACTIVE'),
(10, 'Yassine', 'El Idrissi', 'yassine.idrissi@hmc.ma', '0600000010', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(11, 'Salma', 'Bennani', 'salma.bennani@hmc.ma', '0600000011', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(12, 'Google', 'Patient', 'google@hmc.ma', '0600000012', NULL, 'GOOGLE', NULL, FALSE, 'PATIENT', 'ACTIVE'),
(13, 'Karim', 'Ziani', 'karim.ziani@hmc.ma', '0600000013', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(14, 'Yasmine', 'Idrissi', 'yasmine.idrissi@hmc.ma', '0600000014', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(15, 'Nabil', 'Haddaoui', 'nabil.haddaoui@hmc.ma', '0600000015', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(16, 'Fatima Zahra', 'Benkirane', 'fatimazahra.benkirane@hmc.ma', '0600000016', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(17, 'Mohammed', 'Alami', 'mohammed.alami@hmc.ma', '0600000017', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(18, 'Leila', 'Fassi', 'leila.fassi@hmc.ma', '0600000018', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(19, 'Rachid', 'Belhaj', 'rachid.belhaj@hmc.ma', '0600000019', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
-- Neurology doctors (Dept 3)
(20, 'Sara', 'Amrani', 'sara.amrani@hmc.ma', '0600000020', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(21, 'Yassine', 'Bouzid', 'yassine.bouzid@hmc.ma', '0600000021', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(22, 'Amina', 'Fassi', 'amina.fassi@hmc.ma', '0600000022', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(23, 'Hicham', 'Tazi', 'hicham.tazi@hmc.ma', '0600000023', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(24, 'Nadia', 'Squalli', 'nadia.squalli@hmc.ma', '0600000024', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
-- Pediatrics doctors (Dept 4)
(25, 'Omar', 'Ziani', 'omar.ziani@hmc.ma', '0600000025', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(26, 'Salma', 'Idrissi', 'salma.idrissi.2@hmc.ma', '0600000026', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(27, 'Khalid', 'Bennis', 'khalid.bennis@hmc.ma', '0600000027', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(28, 'Leila', 'Amrani', 'leila.amrani@hmc.ma', '0600000028', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE'),
(29, 'Rachid', 'Alaoui', 'rachid.alaoui@hmc.ma', '0600000029', '$2a$10$aeeeWeHxwTVvoyeZYjpoKeIF2XaJmvKqDA2jCIWxJUOf32YzNyQDq', 'LOCAL', NULL, FALSE, 'DOCTOR', 'ACTIVE');

-- 2. PATIENTS
INSERT INTO patients (id, cin, date_of_birth, gender, address) VALUES
(6, 'AB123456', '1992-04-12', 'MALE', 'Tangier, Morocco'),
(7, 'AB654321', '1988-11-23', 'MALE', 'Tetouan, Morocco'),
(8, 'AB111222', '1995-07-08', 'FEMALE', 'Rabat, Morocco'),
(9, 'AB333444', '2001-02-15', 'MALE', 'Casablanca, Morocco'),
(12, 'AB999888', '1990-01-01', 'MALE', 'Google Address');

-- 3. DEPARTMENTS
INSERT INTO departments (id, name, status) VALUES
(1, 'Cardiology', 'ACTIVE'),
(2, 'Dermatology', 'ACTIVE'),
(3, 'Neurology', 'ACTIVE'),
(4, 'Pediatrics', 'ACTIVE');

-- 4. DOCTORS
INSERT INTO doctors (id, department_id, specialty, license_number, doctor_grade) VALUES
(13, 1, 'Cardiology', 'DOC-INT-01', 'INTERNE'),
(14, 1, 'Cardiology', 'DOC-RES-01', 'RESIDENT'),
(15, 1, 'Cardiology', 'DOC-ASS-01', 'PROF_ASSISTANT'),
(16, 1, 'Cardiology', 'DOC-AGR-01', 'PROF_AGREGE'),
(17, 1, 'Cardiology', 'DOC-CHE-01', 'CHEF_DE_SERVICE'),
(5, 2, 'Dermatology', 'DOC-DERM-01', 'INTERNE'),
(10, 2, 'Dermatology', 'DOC-DERM-02', 'RESIDENT'),
(11, 2, 'Dermatology', 'DOC-DERM-03', 'PROF_ASSISTANT'),
(18, 2, 'Dermatology', 'DOC-DERM-04', 'PROF_AGREGE'),
(19, 2, 'Dermatology', 'DOC-DERM-05', 'CHEF_DE_SERVICE'),
(20, 3, 'Neurology', 'DOC-NEU-01', 'INTERNE'),
(21, 3, 'Neurology', 'DOC-NEU-02', 'RESIDENT'),
(22, 3, 'Neurology', 'DOC-NEU-03', 'PROF_ASSISTANT'),
(23, 3, 'Neurology', 'DOC-NEU-04', 'PROF_AGREGE'),
(24, 3, 'Neurology', 'DOC-NEU-05', 'CHEF_DE_SERVICE'),
(25, 4, 'Pediatrics', 'DOC-PED-01', 'INTERNE'),
(26, 4, 'Pediatrics', 'DOC-PED-02', 'RESIDENT'),
(27, 4, 'Pediatrics', 'DOC-PED-03', 'PROF_ASSISTANT'),
(28, 4, 'Pediatrics', 'DOC-PED-04', 'PROF_AGREGE'),
(29, 4, 'Pediatrics', 'DOC-PED-05', 'CHEF_DE_SERVICE');

-- 5. CONSULTATION ROOMS
INSERT INTO consultation_rooms (id, department_id, room_code, room_type, name, capacite, head_doctor_id) VALUES
(1, 1, 'CONS-1-01', 'CONSULTATION', 'Salle de Consultation 1', 0, 13),
(2, 1, 'CONS-1-02', 'CONSULTATION', 'Salle de Consultation 2', 0, 14),
(3, 1, 'URG-1-01', 'URGENCY', 'Salle d''urgence',      2, NULL),
(4, 1, 'URG-1-02', 'URGENCY', 'Bloc Operatoire',       0, NULL),
(5, 1, 'URG-1-03', 'URGENCY', 'Reanimation',           1, NULL),
(6, 1, 'URG-1-04', 'URGENCY', 'Salle de Surveillance', 1, NULL);

-- 6. BEDS
INSERT INTO beds (id, room_id, bed_code, status) VALUES
(1, 3, 'BED-URG-01', 'AVAILABLE'),
(2, 3, 'BED-URG-02', 'OCCUPIED'),
(3, 4, 'BED-BLOC-01', 'AVAILABLE'),
(4, 5, 'BED-REA-01', 'OCCUPIED'),
(5, 6, 'BED-SURV-01', 'AVAILABLE');

-- 7. APPOINTMENTS
--    patient 6: routine visit, waiting for AI batch slot
--    patient 7: post-surgery, currently in Reanimation (bed 4), current_stage=IN_ICU
INSERT INTO appointments (patient_id, department_id, doctor_id, bed_id, current_stage, appointment_date, appointment_time, is_reserve_slot, type, status, entered_symptoms) VALUES
(6, 1, 13, NULL, 'WAITING', '2026-09-10', '10:00:00', FALSE, 'CONSULTATION', 'CONFIRMED', 'Routine check'),
(7, 1, 17, 4, 'IN_ICU', CURRENT_DATE, NULL, TRUE, 'EMERGENCY', 'CONFIRMED', 'Urgency - After Surgery'),
(12, 1, 13, NULL, 'WAITING', CURRENT_DATE, NULL, TRUE, 'EMERGENCY', 'CONFIRMED', 'Chest pain, shortness of breath'),
(8, 1, 14, 2, 'IN_URGENCY_ROOM', CURRENT_DATE, NULL, TRUE, 'EMERGENCY', 'CONFIRMED', 'Severe allergic reaction');

-- 7a-bis. AI TRIAGE for the newer emergency-flow appointments above (Patient Flow Board)
-- (appointment_id=2 / 'Urgency - After Surgery' is already covered by section 8 below)
INSERT INTO ai_triage (appointment_id, urgency_score, priority_level)
SELECT id, 61, 'Urgent' FROM appointments WHERE entered_symptoms = 'Chest pain, shortness of breath'
UNION ALL
SELECT id, 55, 'Urgent' FROM appointments WHERE entered_symptoms = 'Severe allergic reaction';

-- (M-7ydin duplication dyal doc 13 f date gheda 09:00 bash ma y-tla3ch unique constraint conflict)
INSERT INTO appointments (patient_id, department_id, doctor_id, appointment_date, appointment_time, type, visit_reason, entered_symptoms, status) VALUES
(6, 1, 13, CURRENT_DATE + 1, '09:00:00', 'CONSULTATION', 'Follow-up consultation', 'Follow-up consultation', 'CONFIRMED'),
(7, 1, 13, CURRENT_DATE + 1, '10:30:00', 'CONSULTATION', 'Chest pain follow-up', 'Chest pain follow-up', 'CONFIRMED'),
(8, 1, 14, CURRENT_DATE + 2, '09:30:00', 'CONSULTATION', 'Routine cardiology checkup', 'Routine cardiology checkup', 'CONFIRMED'),
(6, 1, 14, CURRENT_DATE + 3, '14:00:00', 'CONSULTATION', 'Blood pressure monitoring', 'Blood pressure monitoring', 'CONFIRMED'),
(12, 1, 13, CURRENT_DATE + 4, '11:00:00', 'CONSULTATION', 'Second opinion', 'Second opinion', 'CONFIRMED'),
(7, 2, 5, CURRENT_DATE + 2, '09:00:00', 'CONSULTATION', 'Skin rash consultation', 'Skin rash consultation', 'CONFIRMED'),
(8, 2, 10, CURRENT_DATE + 3, '15:00:00', 'CONSULTATION', 'Acne treatment follow-up', 'Acne treatment follow-up', 'CONFIRMED'),
(6, 2, 10, CURRENT_DATE + 6, '14:30:00', 'CONSULTATION', 'Dermatology checkup', 'Dermatology checkup', 'CONFIRMED'),
(12, 2, 5, CURRENT_DATE + 7, '16:00:00', 'CONSULTATION', 'Allergy consultation', 'Allergy consultation', 'CONFIRMED'),
(7, 1, 13, CURRENT_DATE + 9, '10:00:00', 'CONSULTATION', 'Cardiac stress test review', 'Cardiac stress test review', 'CONFIRMED'),
(8, 1, 14, CURRENT_DATE + 11, '15:30:00', 'CONSULTATION', 'Post-treatment follow-up', 'Post-treatment follow-up', 'CONFIRMED'),
(6, 1, 13, CURRENT_DATE + 13, '11:30:00', 'CONSULTATION', 'Annual checkup', 'Annual checkup', 'CONFIRMED');

INSERT INTO appointments (patient_id, department_id, doctor_id, appointment_date, appointment_time, type, visit_reason, entered_symptoms, status) VALUES
(6, 1, 13, CURRENT_DATE - INTERVAL '30 days', '09:00:00', 'CONSULTATION', 'Routine cardiology visit', 'Routine cardiology visit', 'COMPLETED'),
(6, 1, 14, CURRENT_DATE - INTERVAL '60 days', '10:30:00', 'CONSULTATION', 'Blood pressure follow-up', 'Blood pressure follow-up', 'COMPLETED'),
(6, 2, 10, CURRENT_DATE - INTERVAL '90 days', '14:00:00', 'CONSULTATION', 'Skin check', 'Skin check', 'COMPLETED'),
(6, 1, 13, CURRENT_DATE - INTERVAL '120 days', '11:00:00', 'CONSULTATION', 'Cardiology follow-up', 'Cardiology follow-up', 'COMPLETED'),
(6, 2, 5, CURRENT_DATE - INTERVAL '150 days', '15:30:00', 'CONSULTATION', 'Allergy check', 'Allergy check', 'COMPLETED'),
(6, 1, 14, CURRENT_DATE - INTERVAL '180 days', '09:30:00', 'CONSULTATION', 'Annual cardiology checkup', 'Annual cardiology checkup', 'COMPLETED'),
(6, 1, 13, CURRENT_DATE - INTERVAL '210 days', '14:30:00', 'CONSULTATION', 'Routine checkup', 'Routine checkup', 'COMPLETED'),
(6, 2, 10, CURRENT_DATE - INTERVAL '240 days', '10:00:00', 'CONSULTATION', 'Dermatology follow-up', 'Dermatology follow-up', 'COMPLETED'),
(6, 1, 14, CURRENT_DATE - INTERVAL '270 days', '16:00:00', 'CONSULTATION', 'Cardiology consultation', 'Cardiology consultation', 'COMPLETED'),
(6, 1, 13, CURRENT_DATE - INTERVAL '300 days', '11:30:00', 'CONSULTATION', 'Routine cardiology visit', 'Routine cardiology visit', 'COMPLETED'),
(6, 2, 5, CURRENT_DATE - INTERVAL '330 days', '09:00:00', 'CONSULTATION', 'Skin consultation', 'Skin consultation', 'COMPLETED');

-- ==============================================================================
-- 7.6 TEST SEED: 3amar l-calendrier d lyoma w gheda (Cardiology - Dept ID 1) bash n-testiw l-allocation intelligente
-- ==============================================================================
INSERT INTO appointments (patient_id, department_id, doctor_id, appointment_date, appointment_time, type, visit_reason, entered_symptoms, status) VALUES
(6, 1, 13, CURRENT_DATE, '09:00:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(7, 1, 13, CURRENT_DATE, '09:30:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(8, 1, 13, CURRENT_DATE, '10:00:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(6, 1, 13, CURRENT_DATE, '10:30:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(7, 1, 13, CURRENT_DATE, '11:00:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(8, 1, 13, CURRENT_DATE, '11:30:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(6, 1, 13, CURRENT_DATE, '14:00:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(7, 1, 13, CURRENT_DATE, '14:30:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(8, 1, 13, CURRENT_DATE, '15:00:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(6, 1, 13, CURRENT_DATE, '15:30:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(7, 1, 13, CURRENT_DATE, '16:00:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED'),
(8, 1, 13, CURRENT_DATE, '16:30:00', 'CONSULTATION', 'Test Busy Slot', 'Busy slot today', 'CONFIRMED');

-- N-3mro n-nss d l-créneaux d gheda (CURRENT_DATE + 1) b-la t-krar
INSERT INTO appointments (patient_id, department_id, doctor_id, appointment_date, appointment_time, type, visit_reason, entered_symptoms, status) VALUES
(6, 1, 14, CURRENT_DATE + 1, '09:00:00', 'CONSULTATION', 'Busy morning', 'Busy slot tomorrow', 'CONFIRMED'),
(7, 1, 14, CURRENT_DATE + 1, '09:30:00', 'CONSULTATION', 'Busy morning', 'Busy slot tomorrow', 'CONFIRMED'),
(8, 1, 14, CURRENT_DATE + 1, '10:00:00', 'CONSULTATION', 'Busy morning', 'Busy slot tomorrow', 'CONFIRMED'),
(6, 1, 14, CURRENT_DATE + 1, '10:30:00', 'CONSULTATION', 'Busy morning', 'Busy slot tomorrow', 'CONFIRMED');

-- ==============================================================================
-- 8. AI TRIAGE
-- ==============================================================================
INSERT INTO ai_triage (appointment_id, urgency_score, priority_level) VALUES
(2, 91, 'Critical');

-- ==============================================================================
-- 9. PRESCRIPTIONS
-- ==============================================================================
INSERT INTO prescriptions (patient_id, doctor_id, medication, dosage, duration, instructions, status) VALUES
(6, 13, 'Atorvastatin 20mg', '1 tablet / day', '30 days', 'Take in the evening with food', 'ACTIVE'),
(6, 13, 'Amlodipine 5mg', '1 tablet / morning', '30 days', 'Monitor blood pressure weekly', 'ACTIVE'),
(6, 13, 'Amoxicillin 500mg', '1 tablet / 8 hours', '7 days', 'Complete the full course', 'EXPIRED');

-- ==============================================================================
-- 10. NOTIFICATIONS PREFERENCES
-- ==============================================================================
INSERT INTO notification_preferences (user_id, in_app_enabled, sms_enabled, email_enabled)
SELECT id, TRUE, TRUE, (id = 6)
FROM users
WHERE id NOT IN (SELECT user_id FROM notification_preferences);

-- ==============================================================================
-- 11. NOTIFICATIONS
-- ==============================================================================
INSERT INTO notifications (user_id, title, message, type, is_read, created_at) VALUES
(6, 'Critical triage alert', 'Claire Martin (RDV-901) — low O₂ saturation detected.', 'CRITICAL', FALSE, CURRENT_TIMESTAMP - INTERVAL '3 minutes'),
(6, 'Appointment confirmed', 'Your appointment tomorrow at 10:00 AM with Dr. Jenkins has been confirmed.', 'INFO', FALSE, CURRENT_TIMESTAMP - INTERVAL '1 hour'),
(6, 'Prescription ready', 'Atorvastatin 20mg is ready for pickup at the hospital pharmacy.', 'SUCCESS', TRUE, CURRENT_TIMESTAMP - INTERVAL '3 hours'),
(5, 'Critical triage alert', 'Claire Martin (RDV-901) — low O₂ saturation detected.', 'CRITICAL', FALSE, CURRENT_TIMESTAMP - INTERVAL '3 minutes'),
(5, 'AI Triage Queue', '4 patients are waiting for triage review.', 'WARNING', FALSE, CURRENT_TIMESTAMP - INTERVAL '20 minutes');

-- 11b. TODAY'S APPOINTMENTS FOR DOCTOR 5 (Dr. Sarah Jenkins / Dermatology) so "My Agenda" has real data out of the box
INSERT INTO appointments (patient_id, department_id, doctor_id, appointment_date, appointment_time, type, visit_reason, entered_symptoms, status, started_at, ended_at) VALUES
(6, 2, 5, CURRENT_DATE, '09:15:00', 'FOLLOW_UP', 'Follow-up', 'Follow-up', 'COMPLETED', CURRENT_TIMESTAMP - INTERVAL '4 hours', CURRENT_TIMESTAMP - INTERVAL '3 hours 42 minutes'),
(7, 2, 5, CURRENT_DATE, '10:30:00', 'CONSULTATION', 'Skin rash follow-up', 'Skin rash follow-up', 'CONFIRMED', NULL, NULL),
(8, 2, 5, CURRENT_DATE, '11:00:00', 'CONSULTATION', 'Acne treatment', 'Acne treatment', 'CONFIRMED', NULL, NULL),
(12, 2, 5, CURRENT_DATE, '11:45:00', 'CONSULTATION', 'Cancelled - patient rescheduled', 'Cancelled - patient rescheduled', 'CANCELLED', NULL, NULL);

-- RESET SEQUENCES
SELECT setval('users_id_seq', COALESCE((SELECT MAX(id) FROM users), 1));
SELECT setval('departments_id_seq', COALESCE((SELECT MAX(id) FROM departments), 1));
SELECT setval('consultation_rooms_id_seq', COALESCE((SELECT MAX(id) FROM consultation_rooms), 1));
SELECT setval('beds_id_seq', COALESCE((SELECT MAX(id) FROM beds), 1));
SELECT setval('appointments_id_seq', COALESCE((SELECT MAX(id) FROM appointments), 1));
SELECT setval('ai_triage_id_seq', COALESCE((SELECT MAX(id) FROM ai_triage), 1));
SELECT setval('prescriptions_id_seq', COALESCE((SELECT MAX(id) FROM prescriptions), 1));
SELECT setval('notifications_id_seq', COALESCE((SELECT MAX(id) FROM notifications), 1));