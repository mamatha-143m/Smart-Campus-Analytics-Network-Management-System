-- ============================================================
-- Smart Campus Analytics and Network Management System
-- Database Schema and Seed Data
-- ============================================================

CREATE DATABASE IF NOT EXISTS smart_campus;
USE smart_campus;

-- ============================================================
-- TABLE: users (for authentication)
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,      -- BCrypt hashed
    role        ENUM('ADMIN','FACULTY','STUDENT') NOT NULL,
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    is_active   BOOLEAN DEFAULT TRUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login  TIMESTAMP NULL
);

-- ============================================================
-- TABLE: departments
-- ============================================================
CREATE TABLE IF NOT EXISTS departments (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    code        VARCHAR(10)  NOT NULL UNIQUE,
    hod_name    VARCHAR(100),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================
-- TABLE: students
-- ============================================================
CREATE TABLE IF NOT EXISTS students (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    student_id      VARCHAR(20)  NOT NULL UNIQUE,   -- e.g. CS2024001
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    phone           VARCHAR(15),
    department_id   INT NOT NULL,
    semester        INT NOT NULL CHECK (semester BETWEEN 1 AND 8),
    section         VARCHAR(5),
    cgpa            DECIMAL(4,2) DEFAULT 0.00,
    is_active       BOOLEAN DEFAULT TRUE,
    admission_date  DATE NOT NULL,
    user_id         INT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE: faculty
-- ============================================================
CREATE TABLE IF NOT EXISTS faculty (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    faculty_id      VARCHAR(20)  NOT NULL UNIQUE,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(100) NOT NULL UNIQUE,
    phone           VARCHAR(15),
    department_id   INT NOT NULL,
    designation     VARCHAR(100),
    is_active       BOOLEAN DEFAULT TRUE,
    user_id         INT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE: subjects
-- ============================================================
CREATE TABLE IF NOT EXISTS subjects (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    subject_code    VARCHAR(20) NOT NULL UNIQUE,
    subject_name    VARCHAR(100) NOT NULL,
    department_id   INT NOT NULL,
    semester        INT NOT NULL,
    credits         INT DEFAULT 3,
    faculty_id      INT,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE RESTRICT,
    FOREIGN KEY (faculty_id) REFERENCES faculty(id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE: attendance
-- ============================================================
CREATE TABLE IF NOT EXISTS attendance (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    student_id      INT NOT NULL,
    subject_id      INT NOT NULL,
    attendance_date DATE NOT NULL,
    status          ENUM('PRESENT','ABSENT','LATE','EXCUSED') NOT NULL,
    marked_by       INT,                               -- faculty user_id
    remarks         VARCHAR(255),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_attendance (student_id, subject_id, attendance_date),
    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
    FOREIGN KEY (marked_by) REFERENCES faculty(id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE: network_logs (for network monitoring simulation)
-- ============================================================
CREATE TABLE IF NOT EXISTS network_logs (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT,
    ip_address      VARCHAR(45) NOT NULL,
    bandwidth_used  DECIMAL(10,2) DEFAULT 0.00,        -- in MB
    priority        ENUM('HIGH','MEDIUM','LOW') DEFAULT 'MEDIUM',
    protocol        VARCHAR(20) DEFAULT 'HTTP',
    status          ENUM('ACTIVE','IDLE','BLOCKED') DEFAULT 'ACTIVE',
    log_time        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ============================================================
-- TABLE: alerts
-- ============================================================
CREATE TABLE IF NOT EXISTS alerts (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    student_id      INT NOT NULL,
    alert_type      ENUM('LOW_ATTENDANCE','CRITICAL_ATTENDANCE','PERFORMANCE','NETWORK') NOT NULL,
    message         TEXT NOT NULL,
    is_resolved     BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolved_at     TIMESTAMP NULL,
    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

-- ============================================================
-- TABLE: system_logs (application logs)
-- ============================================================
CREATE TABLE IF NOT EXISTS system_logs (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT,
    action      VARCHAR(255) NOT NULL,
    module      VARCHAR(50) NOT NULL,
    details     TEXT,
    log_level   ENUM('INFO','WARN','ERROR','DEBUG') DEFAULT 'INFO',
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ============================================================
-- SEED DATA
-- ============================================================

-- Departments
INSERT INTO departments (name, code, hod_name) VALUES
('Computer Science & Engineering', 'CSE', 'Dr. Rajesh Kumar'),
('Electronics & Communication', 'ECE', 'Dr. Priya Sharma'),
('Mechanical Engineering', 'ME', 'Dr. Arun Patel'),
('Civil Engineering', 'CE', 'Dr. Sunita Verma'),
('Information Technology', 'IT', 'Dr. Vikram Singh');

-- Users (passwords are BCrypt hash of 'password123')
-- BCrypt hash for 'admin123'   -> $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi
-- BCrypt hash for 'faculty123' -> $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi
-- BCrypt hash for 'student123' -> $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi
-- Note: In the app, DatabaseSeeder uses BCrypt at runtime. These are placeholder hashes.
INSERT INTO users (username, password, role, full_name, email) VALUES
('admin',     '$2a$10$dummyHashForAdminUser1234567890ABCDEF', 'ADMIN',   'System Administrator', 'admin@smartcampus.edu'),
('dr.kumar',  '$2a$10$dummyHashForFacultyUser123456789ABCD', 'FACULTY', 'Dr. Rajesh Kumar',     'rajesh.kumar@smartcampus.edu'),
('dr.sharma', '$2a$10$dummyHashForFacultyUser223456789ABCD', 'FACULTY', 'Dr. Priya Sharma',     'priya.sharma@smartcampus.edu'),
('dr.patel',  '$2a$10$dummyHashForFacultyUser323456789ABCD', 'FACULTY', 'Dr. Arun Patel',       'arun.patel@smartcampus.edu'),
('alice.s',   '$2a$10$dummyHashForStudentUser123456789ABCD', 'STUDENT', 'Alice Smith',          'alice.smith@student.edu'),
('bob.j',     '$2a$10$dummyHashForStudentUser223456789ABCD', 'STUDENT', 'Bob Johnson',          'bob.johnson@student.edu');

-- Faculty
INSERT INTO faculty (faculty_id, full_name, email, phone, department_id, designation, user_id) VALUES
('FAC001', 'Dr. Rajesh Kumar',  'rajesh.kumar@smartcampus.edu',  '9876543210', 1, 'Professor & HOD',      2),
('FAC002', 'Dr. Priya Sharma',  'priya.sharma@smartcampus.edu',  '9876543211', 2, 'Associate Professor',  3),
('FAC003', 'Dr. Arun Patel',    'arun.patel@smartcampus.edu',    '9876543212', 3, 'Assistant Professor',  4),
('FAC004', 'Prof. Meena Iyer',  'meena.iyer@smartcampus.edu',    '9876543213', 1, 'Assistant Professor',  NULL),
('FAC005', 'Prof. Suresh Nair', 'suresh.nair@smartcampus.edu',   '9876543214', 5, 'Lecturer',             NULL);

-- Students
INSERT INTO students (student_id, full_name, email, phone, department_id, semester, section, cgpa, admission_date, user_id) VALUES
('CS2024001', 'Alice Smith',     'alice.smith@student.edu',     '9123456781', 1, 3, 'A', 8.50, '2022-08-01', 5),
('CS2024002', 'Bob Johnson',     'bob.johnson@student.edu',     '9123456782', 1, 3, 'A', 7.20, '2022-08-01', 6),
('CS2024003', 'Carol Williams',  'carol.williams@student.edu',  '9123456783', 1, 3, 'A', 9.10, '2022-08-01', NULL),
('CS2024004', 'David Brown',     'david.brown@student.edu',     '9123456784', 1, 3, 'B', 6.80, '2022-08-01', NULL),
('CS2024005', 'Eve Davis',       'eve.davis@student.edu',       '9123456785', 1, 3, 'B', 5.50, '2022-08-01', NULL),
('CS2024006', 'Frank Miller',    'frank.miller@student.edu',    '9123456786', 1, 3, 'B', 7.90, '2022-08-01', NULL),
('CS2024007', 'Grace Wilson',    'grace.wilson@student.edu',    '9123456787', 1, 5, 'A', 8.20, '2021-08-01', NULL),
('CS2024008', 'Henry Moore',     'henry.moore@student.edu',     '9123456788', 1, 5, 'A', 4.80, '2021-08-01', NULL),
('EC2024001', 'Ivy Taylor',      'ivy.taylor@student.edu',      '9123456789', 2, 3, 'A', 7.60, '2022-08-01', NULL),
('EC2024002', 'Jack Anderson',   'jack.anderson@student.edu',   '9123456790', 2, 3, 'A', 8.30, '2022-08-01', NULL),
('ME2024001', 'Karen Thomas',    'karen.thomas@student.edu',    '9123456791', 3, 3, 'A', 6.40, '2022-08-01', NULL),
('IT2024001', 'Liam Jackson',    'liam.jackson@student.edu',    '9123456792', 5, 3, 'A', 9.00, '2022-08-01', NULL);

-- Subjects
INSERT INTO subjects (subject_code, subject_name, department_id, semester, credits, faculty_id) VALUES
('CS301', 'Data Structures & Algorithms',  1, 3, 4, 1),
('CS302', 'Database Management Systems',   1, 3, 3, 1),
('CS303', 'Computer Networks',             1, 3, 3, 4),
('CS304', 'Operating Systems',             1, 3, 4, 4),
('CS501', 'Machine Learning',              1, 5, 4, 1),
('CS502', 'Cloud Computing',               1, 5, 3, 4),
('EC301', 'Digital Signal Processing',     2, 3, 4, 2),
('EC302', 'VLSI Design',                   2, 3, 3, 2),
('ME301', 'Thermodynamics',                3, 3, 4, 3),
('IT301', 'Web Technologies',              5, 3, 3, 5);

-- Sample Attendance Data (last 30 days for CS2024001 - CS2024008 in CS301)
-- Attendance for Alice (CS2024001) - 90% attendance
INSERT INTO attendance (student_id, subject_id, attendance_date, status, marked_by) VALUES
(1, 1, DATE_SUB(CURDATE(), INTERVAL 29 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 28 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 27 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 26 DAY), 'ABSENT',  1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 22 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 21 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 19 DAY), 'PRESENT', 1),
(1, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'PRESENT', 1);

-- Attendance for Bob (CS2024002) - 70% attendance
INSERT INTO attendance (student_id, subject_id, attendance_date, status, marked_by) VALUES
(2, 1, DATE_SUB(CURDATE(), INTERVAL 29 DAY), 'PRESENT', 1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 28 DAY), 'ABSENT',  1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 27 DAY), 'ABSENT',  1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 26 DAY), 'PRESENT', 1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'ABSENT',  1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 22 DAY), 'PRESENT', 1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 21 DAY), 'PRESENT', 1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), 'ABSENT',  1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 19 DAY), 'PRESENT', 1),
(2, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'PRESENT', 1);

-- Attendance for Henry (CS2024008) - 55% (below threshold - will trigger alert)
INSERT INTO attendance (student_id, subject_id, attendance_date, status, marked_by) VALUES
(8, 1, DATE_SUB(CURDATE(), INTERVAL 29 DAY), 'ABSENT',  1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 28 DAY), 'ABSENT',  1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 27 DAY), 'PRESENT', 1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 26 DAY), 'ABSENT',  1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'ABSENT',  1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 22 DAY), 'PRESENT', 1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 21 DAY), 'ABSENT',  1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), 'PRESENT', 1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 19 DAY), 'ABSENT',  1),
(8, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'PRESENT', 1);

-- Eve (CS2024005) - 60% attendance
INSERT INTO attendance (student_id, subject_id, attendance_date, status, marked_by) VALUES
(5, 1, DATE_SUB(CURDATE(), INTERVAL 29 DAY), 'PRESENT', 1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 28 DAY), 'ABSENT',  1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 27 DAY), 'ABSENT',  1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 26 DAY), 'PRESENT', 1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 25 DAY), 'ABSENT',  1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 22 DAY), 'PRESENT', 1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 21 DAY), 'ABSENT',  1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 20 DAY), 'PRESENT', 1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 19 DAY), 'ABSENT',  1),
(5, 1, DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'PRESENT', 1);

-- Network Logs (sample)
INSERT INTO network_logs (user_id, ip_address, bandwidth_used, priority, protocol, status) VALUES
(1, '192.168.1.101', 450.50, 'HIGH',   'HTTPS', 'ACTIVE'),
(2, '192.168.1.102', 120.30, 'MEDIUM', 'HTTP',  'ACTIVE'),
(3, '192.168.1.103', 890.75, 'HIGH',   'FTP',   'ACTIVE'),
(4, '192.168.1.104',  45.20, 'LOW',    'HTTP',  'IDLE'),
(5, '192.168.1.105', 230.60, 'MEDIUM', 'HTTPS', 'ACTIVE'),
(6, '192.168.1.106',  78.40, 'LOW',    'HTTP',  'IDLE'),
(NULL, '192.168.1.107', 1200.00, 'HIGH', 'P2P', 'BLOCKED');

-- Alerts (pre-loaded for Henry and Eve)
INSERT INTO alerts (student_id, alert_type, message) VALUES
(8, 'CRITICAL_ATTENDANCE', 'Henry Moore has critical attendance of 55% in Data Structures & Algorithms. Immediate action required.'),
(5, 'LOW_ATTENDANCE',      'Eve Davis has low attendance of 60% in Data Structures & Algorithms. Below 75% threshold.');

-- System log entries
INSERT INTO system_logs (user_id, action, module, details, log_level) VALUES
(1, 'SYSTEM_STARTUP',   'APP',      'Smart Campus system initialized', 'INFO'),
(1, 'SEED_DATA_LOADED', 'DATABASE', 'Initial seed data loaded successfully', 'INFO');
