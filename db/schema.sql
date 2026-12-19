-- ClearPath schema. Run once on a fresh MySQL 8 database:
--   mysql -u root -p < db/schema.sql
--
-- Matches docs/er-diagram.md.
-- One active request per student per academic year is enforced by
-- uq_requests_active_student_year. active_year is NULL after the request
-- is COMPLETED or CANCELLED, and MySQL allows more than one NULL.

CREATE DATABASE IF NOT EXISTS clearpath
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE clearpath;

CREATE TABLE departments (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(120) NOT NULL,
  code VARCHAR(32) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_departments_name (name),
  UNIQUE KEY uq_departments_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE offices (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL,
  type VARCHAR(32) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_offices_name (name),
  CONSTRAINT chk_offices_type CHECK (
    type IN ('LIBRARY', 'DORMITORY', 'CAFETERIA', 'DEPARTMENT', 'REGISTRAR')
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE users (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  university_id VARCHAR(32) NOT NULL,
  email VARCHAR(255) NOT NULL,
  full_name VARCHAR(160) NOT NULL,
  phone VARCHAR(32) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(32) NOT NULL,
  department_id BIGINT UNSIGNED NULL,
  office_id BIGINT UNSIGNED NULL,
  active TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_university_id (university_id),
  UNIQUE KEY uq_users_email (email),
  KEY idx_users_department_id (department_id),
  KEY idx_users_office_id (office_id),
  CONSTRAINT fk_users_department
    FOREIGN KEY (department_id) REFERENCES departments (id),
  CONSTRAINT fk_users_office
    FOREIGN KEY (office_id) REFERENCES offices (id),
  CONSTRAINT chk_users_role CHECK (
    role IN ('STUDENT', 'OFFICE_STAFF', 'DEPARTMENT_HEAD', 'REGISTRAR', 'ADMIN')
  ),
  CONSTRAINT chk_users_active CHECK (active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE clearance_requests (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id BIGINT UNSIGNED NOT NULL,
  type VARCHAR(32) NOT NULL,
  academic_year VARCHAR(16) NOT NULL,
  status VARCHAR(32) NOT NULL,
  submitted_at DATETIME NULL,
  completed_at DATETIME NULL,
  active_year VARCHAR(16)
    GENERATED ALWAYS AS (
      CASE
        WHEN status IN ('COMPLETED', 'CANCELLED') THEN NULL
        ELSE academic_year
      END
    ) STORED,
  PRIMARY KEY (id),
  UNIQUE KEY uq_requests_active_student_year (student_id, active_year),
  KEY idx_requests_student_id (student_id),
  KEY idx_requests_status (status),
  CONSTRAINT fk_requests_student
    FOREIGN KEY (student_id) REFERENCES users (id),
  CONSTRAINT chk_requests_type CHECK (
    type IN ('semester-end', 'graduation', 'withdrawal')
  ),
  CONSTRAINT chk_requests_status CHECK (
    status IN (
      'DRAFT',
      'SUBMITTED',
      'IN_PROGRESS',
      'READY_FOR_REGISTRAR',
      'COMPLETED',
      'CANCELLED'
    )
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE clearance_steps (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  request_id BIGINT UNSIGNED NOT NULL,
  office_id BIGINT UNSIGNED NOT NULL,
  status VARCHAR(32) NOT NULL,
  reviewer_id BIGINT UNSIGNED NULL,
  comment VARCHAR(500) NULL,
  decided_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_steps_request_office (request_id, office_id),
  KEY idx_steps_request_id (request_id),
  KEY idx_steps_office_id (office_id),
  KEY idx_steps_reviewer_id (reviewer_id),
  KEY idx_steps_status (status),
  CONSTRAINT fk_steps_request
    FOREIGN KEY (request_id) REFERENCES clearance_requests (id),
  CONSTRAINT fk_steps_office
    FOREIGN KEY (office_id) REFERENCES offices (id),
  CONSTRAINT fk_steps_reviewer
    FOREIGN KEY (reviewer_id) REFERENCES users (id),
  CONSTRAINT chk_steps_status CHECK (
    status IN ('PENDING', 'APPROVED', 'REJECTED')
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notifications (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id BIGINT UNSIGNED NOT NULL,
  request_id BIGINT UNSIGNED NOT NULL,
  message VARCHAR(500) NOT NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_notifications_user_id (user_id),
  KEY idx_notifications_request_id (request_id),
  CONSTRAINT fk_notifications_user
    FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_notifications_request
    FOREIGN KEY (request_id) REFERENCES clearance_requests (id),
  CONSTRAINT chk_notifications_read CHECK (is_read IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE certificates (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  request_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  verification_code VARCHAR(32) NOT NULL,
  file_path VARCHAR(255) NOT NULL,
  issued_by BIGINT UNSIGNED NOT NULL,
  issued_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_certificates_request_id (request_id),
  UNIQUE KEY uq_certificates_verification_code (verification_code),
  KEY idx_certificates_student_id (student_id),
  KEY idx_certificates_issued_by (issued_by),
  CONSTRAINT fk_certificates_request
    FOREIGN KEY (request_id) REFERENCES clearance_requests (id),
  CONSTRAINT fk_certificates_student
    FOREIGN KEY (student_id) REFERENCES users (id),
  CONSTRAINT fk_certificates_issuer
    FOREIGN KEY (issued_by) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_log (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  actor_id BIGINT UNSIGNED NULL,
  action VARCHAR(64) NOT NULL,
  entity_type VARCHAR(64) NOT NULL,
  entity_id BIGINT UNSIGNED NOT NULL,
  detail VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_audit_actor_id (actor_id),
  KEY idx_audit_entity (entity_type, entity_id),
  CONSTRAINT fk_audit_actor
    FOREIGN KEY (actor_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO offices (name, type) VALUES
  ('Library', 'LIBRARY'),
  ('Dormitory', 'DORMITORY'),
  ('Cafeteria', 'CAFETERIA'),
  ('Department', 'DEPARTMENT'),
  ('Registrar', 'REGISTRAR');
