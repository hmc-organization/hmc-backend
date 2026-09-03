-- ==============================================================================
-- DEPARTMENTS
-- ==============================================================================
CREATE TABLE departments (
                              id BIGSERIAL PRIMARY KEY,
                              name VARCHAR(100) UNIQUE NOT NULL,
                              description TEXT,
                              status VARCHAR(50) DEFAULT 'ACTIVE'
);

INSERT INTO departments (name, description, status)
VALUES
    ('Cardiology', 'Heart and cardiovascular diseases', 'ACTIVE'),
    ('Dermatology', 'Skin and dermatological diseases', 'ACTIVE'),
    ('Pediatrics', 'Medical care for children', 'ACTIVE'),
    ('General Medicine', 'General medical consultations', 'ACTIVE'),
    ('Emergency', 'Emergency medical services', 'ACTIVE');
