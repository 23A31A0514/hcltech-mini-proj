-- ============================================================================
-- QueueLess – Smart Campus Queue & Appointment Management System
-- MySQL 8.x Database Schema & Seed Data
-- Database Name: queueless_db
-- ============================================================================

CREATE DATABASE IF NOT EXISTS queueless_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE queueless_db;

-- ----------------------------------------------------------------------------
-- 1. Roles Table
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(30) NOT NULL,
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. Users Table (Students & Administrators)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    student_id VARCHAR(40) NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    department VARCHAR(80) NOT NULL,
    year_of_study VARCHAR(30) NOT NULL,
    password VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_student_id UNIQUE (student_id),
    INDEX idx_users_department (department),
    INDEX idx_users_enabled (enabled)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. User-Roles Join Table (Many-to-Many)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. Services Table (Campus Offices / Counters)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(10) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NOT NULL,
    icon VARCHAR(60) NOT NULL DEFAULT 'bi-building',
    average_processing_minutes INT NOT NULL,
    daily_capacity INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_services_name UNIQUE (name),
    CONSTRAINT uk_services_code UNIQUE (code),
    INDEX idx_services_active (active)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. Token Counters Table (Transactional Locking for Race-Free Tokens)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS token_counters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_id BIGINT NOT NULL,
    counter_date DATE NOT NULL,
    last_sequence INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_token_counter_service_date UNIQUE (service_id, counter_date),
    CONSTRAINT fk_token_counters_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 6. Appointments Table
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_number VARCHAR(30) NOT NULL,
    token_sequence INT NOT NULL,
    booking_date DATE NOT NULL,
    booking_time TIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',
    user_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    serving_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    cancelled_at DATETIME(6) NULL,
    notes VARCHAR(255) NULL,
    CONSTRAINT uk_appointments_service_date_token UNIQUE (service_id, booking_date, token_number),
    CONSTRAINT uk_appointments_service_date_seq UNIQUE (service_id, booking_date, token_sequence),
    CONSTRAINT fk_appointments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_appointments_service FOREIGN KEY (service_id) REFERENCES services (id) ON DELETE RESTRICT,
    CONSTRAINT chk_appointments_status CHECK (status IN ('WAITING', 'SERVING', 'COMPLETED', 'CANCELLED')),
    INDEX idx_appointments_service_date_status (service_id, booking_date, status),
    INDEX idx_appointments_user_date (user_id, booking_date),
    INDEX idx_appointments_booking_date (booking_date),
    INDEX idx_appointments_token (token_number)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- Seed Data: Roles
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO roles (name) VALUES ('ROLE_STUDENT'), ('ROLE_ADMIN');

-- ----------------------------------------------------------------------------
-- Seed Data: Campus Services
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO services (code, name, description, icon, average_processing_minutes, daily_capacity, active) VALUES
('EXM', 'Examination Cell', 'Examination forms, hall tickets and results-related assistance.', 'bi-file-earmark-text', 10, 60, TRUE),
('ADM', 'Administrative Office', 'Certificates, student records and official documentation.', 'bi-building-check', 12, 50, TRUE),
('LIB', 'Library', 'Library membership, book-related assistance and clearance.', 'bi-book', 6, 80, TRUE),
('LAB', 'Computer Laboratory', 'Laboratory access and technical support requests.', 'bi-pc-display', 8, 45, TRUE),
('PLC', 'Placement Cell', 'Placement registration and career-related assistance.', 'bi-briefcase', 15, 40, TRUE);

-- Note:
-- Default Admin account (admin@queueless.com / Admin@123) and optional demo
-- students are created idempotently with BCrypt password hashing by
-- com.queueless.config.DataInitializer on Spring Boot startup.
-- Never insert plain-text passwords directly in SQL!
