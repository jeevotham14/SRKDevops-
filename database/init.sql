CREATE DATABASE IF NOT EXISTS srk_placement_tracker
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE srk_placement_tracker;

-- 1. Separate Admins table
CREATE TABLE IF NOT EXISTS admins (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(160) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  admin_code VARCHAR(24) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_admins_email (email),
  UNIQUE KEY uq_admins_phone (phone),
  UNIQUE KEY uq_admins_code (admin_code)
) ENGINE=InnoDB;

-- 2. Separate Coordinators table connected to Admins via Foreign Key
CREATE TABLE IF NOT EXISTS coordinators (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  admin_id BIGINT UNSIGNED NOT NULL,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(160) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_coordinators_email (email),
  UNIQUE KEY uq_coordinators_phone (phone),
  KEY idx_coordinators_admin_id (admin_id),
  CONSTRAINT fk_coordinators_admin
    FOREIGN KEY (admin_id) REFERENCES admins (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 3. Students table (isolated by admin_id and managed by coordinator_id or admin)
CREATE TABLE IF NOT EXISTS students (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  admin_id BIGINT UNSIGNED NOT NULL,
  coordinator_id BIGINT UNSIGNED NULL,
  managed_by_name VARCHAR(100) NOT NULL,
  name VARCHAR(100) NOT NULL,
  track VARCHAR(100) NOT NULL DEFAULT 'DevOps Trainee',
  email VARCHAR(160) NULL,
  phone VARCHAR(20) NULL,
  placement_status ENUM('ACTIVE', 'PLACED', 'ON_HOLD') NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_students_admin (admin_id),
  KEY idx_students_coordinator (coordinator_id),
  CONSTRAINT fk_students_admin
    FOREIGN KEY (admin_id) REFERENCES admins (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_students_coordinator
    FOREIGN KEY (coordinator_id) REFERENCES coordinators (id)
    ON DELETE SET NULL
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 4. Company Calls table
CREATE TABLE IF NOT EXISTS company_calls (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  admin_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  coordinator_id BIGINT UNSIGNED NULL,
  logged_by_name VARCHAR(100) NOT NULL,
  company_name VARCHAR(120) NOT NULL,
  hr_name VARCHAR(100) NOT NULL,
  hr_phone VARCHAR(20) NOT NULL,
  hr_email VARCHAR(160) NULL,
  call_datetime VARCHAR(64) NOT NULL,
  remarks TEXT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_calls_admin (admin_id),
  KEY idx_calls_student (student_id),
  CONSTRAINT fk_calls_admin
    FOREIGN KEY (admin_id) REFERENCES admins (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_calls_student
    FOREIGN KEY (student_id) REFERENCES students (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_calls_coordinator
    FOREIGN KEY (coordinator_id) REFERENCES coordinators (id)
    ON DELETE SET NULL
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 5. Interviews table
CREATE TABLE IF NOT EXISTS interviews (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  admin_id BIGINT UNSIGNED NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  coordinator_id BIGINT UNSIGNED NULL,
  company_name VARCHAR(120) NOT NULL,
  role_title VARCHAR(120) NOT NULL,
  interview_datetime VARCHAR(64) NOT NULL,
  status ENUM('SCHEDULED', 'COMPLETED', 'FEEDBACK_PENDING', 'SELECTED') NOT NULL DEFAULT 'SCHEDULED',
  feedback TEXT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_interviews_admin (admin_id),
  KEY idx_interviews_student (student_id),
  CONSTRAINT fk_interviews_admin
    FOREIGN KEY (admin_id) REFERENCES admins (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_interviews_student
    FOREIGN KEY (student_id) REFERENCES students (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_interviews_coordinator
    FOREIGN KEY (coordinator_id) REFERENCES coordinators (id)
    ON DELETE SET NULL
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 6. HR Contacts table
CREATE TABLE IF NOT EXISTS hr_contacts (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  admin_id BIGINT UNSIGNED NOT NULL,
  shared_by_coordinator_id BIGINT UNSIGNED NULL,
  shared_by_admin_id BIGINT UNSIGNED NULL,
  shared_by_name VARCHAR(100) NOT NULL,
  company_name VARCHAR(120) NOT NULL,
  hr_name VARCHAR(100) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  email VARCHAR(160) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_hr_admin (admin_id),
  CONSTRAINT fk_hr_admin
    FOREIGN KEY (admin_id) REFERENCES admins (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_hr_shared_coordinator
    FOREIGN KEY (shared_by_coordinator_id) REFERENCES coordinators (id)
    ON DELETE SET NULL
    ON UPDATE CASCADE,
  CONSTRAINT fk_hr_shared_admin
    FOREIGN KEY (shared_by_admin_id) REFERENCES admins (id)
    ON DELETE SET NULL
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 7. Team Group Chat messages (isolated per admin team)
CREATE TABLE IF NOT EXISTS chat_messages (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  admin_id BIGINT UNSIGNED NOT NULL,
  sender_role ENUM('ADMIN', 'COORDINATOR') NOT NULL,
  sender_id BIGINT UNSIGNED NOT NULL,
  sender_name VARCHAR(100) NOT NULL,
  message_text TEXT NOT NULL,
  attachment_name VARCHAR(160) NULL,
  attachment_size VARCHAR(32) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_chat_admin (admin_id),
  CONSTRAINT fk_chat_admin
    FOREIGN KEY (admin_id) REFERENCES admins (id)
    ON DELETE CASCADE
    ON UPDATE CASCADE
) ENGINE=InnoDB;
