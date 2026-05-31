package com.smartcampus.database;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.logging.Logger;

/**
 * DatabaseSeeder - Creates tables and inserts seed data on first run.
 * Uses BCrypt to securely hash all passwords before insertion.
 *
 * @author Smart Campus Team
 * @version 1.0
 */
public class DatabaseSeeder {

    private static final Logger logger = Logger.getLogger(DatabaseSeeder.class.getName());
    private final Connection conn;

    public DatabaseSeeder() {
        this.conn = DatabaseConnection.getInstance().getConnection();
    }

    /**
     * Entry point: creates all tables and seeds data if tables are empty.
     */
    public void seedAll() {
        try {
            createTables();
            if (isDatabaseEmpty()) {
                seedDepartments();
                seedUsers();
                seedFaculty();
                seedStudents();
                seedSubjects();
                seedAttendance();
                seedNetworkLogs();
                seedAlerts();
                logger.info("Database seeded successfully.");
            } else {
                logger.info("Database already has data. Skipping seed.");
            }
        } catch (SQLException e) {
            logger.severe("Error during database seeding: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private boolean isDatabaseEmpty() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    // ----------------------------------------------------------------
    // TABLE CREATION
    // ----------------------------------------------------------------

    private void createTables() throws SQLException {
        String[] tables = {
            // departments
            """
            CREATE TABLE IF NOT EXISTS departments (
                id         INT AUTO_INCREMENT PRIMARY KEY,
                name       VARCHAR(100) NOT NULL UNIQUE,
                code       VARCHAR(10)  NOT NULL UNIQUE,
                hod_name   VARCHAR(100),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """,
            // users
            """
            CREATE TABLE IF NOT EXISTS users (
                id         INT AUTO_INCREMENT PRIMARY KEY,
                username   VARCHAR(50)  NOT NULL UNIQUE,
                password   VARCHAR(255) NOT NULL,
                role       ENUM('ADMIN','FACULTY','STUDENT') NOT NULL,
                full_name  VARCHAR(100) NOT NULL,
                email      VARCHAR(100) NOT NULL UNIQUE,
                is_active  BOOLEAN DEFAULT TRUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                last_login TIMESTAMP NULL
            )
            """,
            // faculty
            """
            CREATE TABLE IF NOT EXISTS faculty (
                id            INT AUTO_INCREMENT PRIMARY KEY,
                faculty_id    VARCHAR(20)  NOT NULL UNIQUE,
                full_name     VARCHAR(100) NOT NULL,
                email         VARCHAR(100) NOT NULL UNIQUE,
                phone         VARCHAR(15),
                department_id INT NOT NULL,
                designation   VARCHAR(100),
                is_active     BOOLEAN DEFAULT TRUE,
                user_id       INT,
                created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (department_id) REFERENCES departments(id),
                FOREIGN KEY (user_id)       REFERENCES users(id) ON DELETE SET NULL
            )
            """,
            // students
            """
            CREATE TABLE IF NOT EXISTS students (
                id             INT AUTO_INCREMENT PRIMARY KEY,
                student_id     VARCHAR(20)  NOT NULL UNIQUE,
                full_name      VARCHAR(100) NOT NULL,
                email          VARCHAR(100) NOT NULL UNIQUE,
                phone          VARCHAR(15),
                department_id  INT NOT NULL,
                semester       INT NOT NULL,
                section        VARCHAR(5),
                cgpa           DECIMAL(4,2) DEFAULT 0.00,
                is_active      BOOLEAN DEFAULT TRUE,
                admission_date DATE NOT NULL,
                user_id        INT,
                created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (department_id) REFERENCES departments(id),
                FOREIGN KEY (user_id)       REFERENCES users(id) ON DELETE SET NULL
            )
            """,
            // subjects
            """
            CREATE TABLE IF NOT EXISTS subjects (
                id           INT AUTO_INCREMENT PRIMARY KEY,
                subject_code VARCHAR(20)  NOT NULL UNIQUE,
                subject_name VARCHAR(100) NOT NULL,
                department_id INT NOT NULL,
                semester      INT NOT NULL,
                credits       INT DEFAULT 3,
                faculty_id    INT,
                created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (department_id) REFERENCES departments(id),
                FOREIGN KEY (faculty_id)    REFERENCES faculty(id) ON DELETE SET NULL
            )
            """,
            // attendance
            """
            CREATE TABLE IF NOT EXISTS attendance (
                id              INT AUTO_INCREMENT PRIMARY KEY,
                student_id      INT NOT NULL,
                subject_id      INT NOT NULL,
                attendance_date DATE NOT NULL,
                status          ENUM('PRESENT','ABSENT','LATE','EXCUSED') NOT NULL,
                marked_by       INT,
                remarks         VARCHAR(255),
                created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE KEY uq_attendance (student_id, subject_id, attendance_date),
                FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
                FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
                FOREIGN KEY (marked_by)  REFERENCES faculty(id) ON DELETE SET NULL
            )
            """,
            // network_logs
            """
            CREATE TABLE IF NOT EXISTS network_logs (
                id             INT AUTO_INCREMENT PRIMARY KEY,
                user_id        INT,
                ip_address     VARCHAR(45) NOT NULL,
                bandwidth_used DECIMAL(10,2) DEFAULT 0.00,
                priority       ENUM('HIGH','MEDIUM','LOW') DEFAULT 'MEDIUM',
                protocol       VARCHAR(20) DEFAULT 'HTTP',
                status         ENUM('ACTIVE','IDLE','BLOCKED') DEFAULT 'ACTIVE',
                log_time       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
            )
            """,
            // alerts
            """
            CREATE TABLE IF NOT EXISTS alerts (
                id          INT AUTO_INCREMENT PRIMARY KEY,
                student_id  INT NOT NULL,
                alert_type  ENUM('LOW_ATTENDANCE','CRITICAL_ATTENDANCE','PERFORMANCE','NETWORK') NOT NULL,
                message     TEXT NOT NULL,
                is_resolved BOOLEAN DEFAULT FALSE,
                created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                resolved_at TIMESTAMP NULL,
                FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
            )
            """,
            // system_logs
            """
            CREATE TABLE IF NOT EXISTS system_logs (
                id         INT AUTO_INCREMENT PRIMARY KEY,
                user_id    INT,
                action     VARCHAR(255) NOT NULL,
                module     VARCHAR(50)  NOT NULL,
                details    TEXT,
                log_level  ENUM('INFO','WARN','ERROR','DEBUG') DEFAULT 'INFO',
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
            )
            """
        };

        try (Statement st = conn.createStatement()) {
            for (String ddl : tables) {
                st.execute(ddl);
            }
        }
        logger.info("All tables created/verified.");
    }

    // ----------------------------------------------------------------
    // SEED METHODS
    // ----------------------------------------------------------------

    private void seedDepartments() throws SQLException {
        String sql = "INSERT IGNORE INTO departments (name, code, hod_name) VALUES (?,?,?)";
        Object[][] data = {
            {"Computer Science & Engineering", "CSE", "Dr. Rajesh Kumar"},
            {"Electronics & Communication",    "ECE", "Dr. Priya Sharma"},
            {"Mechanical Engineering",          "ME",  "Dr. Arun Patel"},
            {"Civil Engineering",               "CE",  "Dr. Sunita Verma"},
            {"Information Technology",          "IT",  "Dr. Vikram Singh"}
        };
        batchInsert(sql, data);
        logger.info("Departments seeded.");
    }

    private void seedUsers() throws SQLException {
        String sql = "INSERT IGNORE INTO users (username, password, role, full_name, email) VALUES (?,?,?,?,?)";
        String adminHash   = BCrypt.hashpw("admin123",   BCrypt.gensalt(10));
        String facultyHash = BCrypt.hashpw("faculty123", BCrypt.gensalt(10));
        String studentHash = BCrypt.hashpw("student123", BCrypt.gensalt(10));

        Object[][] data = {
            {"admin",      adminHash,   "ADMIN",   "System Administrator", "admin@smartcampus.edu"},
            {"dr.kumar",   facultyHash, "FACULTY", "Dr. Rajesh Kumar",     "rajesh.kumar@smartcampus.edu"},
            {"dr.sharma",  facultyHash, "FACULTY", "Dr. Priya Sharma",     "priya.sharma@smartcampus.edu"},
            {"dr.patel",   facultyHash, "FACULTY", "Dr. Arun Patel",       "arun.patel@smartcampus.edu"},
            {"prof.iyer",  facultyHash, "FACULTY", "Prof. Meena Iyer",     "meena.iyer@smartcampus.edu"},
            {"alice.s",    studentHash, "STUDENT", "Alice Smith",          "alice.smith@student.edu"},
            {"bob.j",      studentHash, "STUDENT", "Bob Johnson",          "bob.johnson@student.edu"},
            {"carol.w",    studentHash, "STUDENT", "Carol Williams",       "carol.williams@student.edu"},
            {"david.b",    studentHash, "STUDENT", "David Brown",          "david.brown@student.edu"},
            {"eve.d",      studentHash, "STUDENT", "Eve Davis",            "eve.davis@student.edu"},
            {"frank.m",    studentHash, "STUDENT", "Frank Miller",         "frank.miller@student.edu"},
            {"grace.w",    studentHash, "STUDENT", "Grace Wilson",         "grace.wilson@student.edu"},
            {"henry.m",    studentHash, "STUDENT", "Henry Moore",          "henry.moore@student.edu"}
        };
        batchInsert(sql, data);
        logger.info("Users seeded.");
    }

    private void seedFaculty() throws SQLException {
        String sql = "INSERT IGNORE INTO faculty (faculty_id, full_name, email, phone, department_id, designation, user_id) VALUES (?,?,?,?,?,?,?)";
        Object[][] data = {
            {"FAC001", "Dr. Rajesh Kumar",  "rajesh.kumar@smartcampus.edu",  "9876543210", 1, "Professor & HOD",      2},
            {"FAC002", "Dr. Priya Sharma",  "priya.sharma@smartcampus.edu",  "9876543211", 2, "Associate Professor",  3},
            {"FAC003", "Dr. Arun Patel",    "arun.patel@smartcampus.edu",    "9876543212", 3, "Assistant Professor",  4},
            {"FAC004", "Prof. Meena Iyer",  "meena.iyer@smartcampus.edu",    "9876543213", 1, "Assistant Professor",  5},
            {"FAC005", "Prof. Suresh Nair", "suresh.nair@smartcampus.edu",   "9876543214", 5, "Lecturer",             null}
        };
        batchInsert(sql, data);
        logger.info("Faculty seeded.");
    }

    private void seedStudents() throws SQLException {
        String sql = "INSERT IGNORE INTO students (student_id, full_name, email, phone, department_id, semester, section, cgpa, admission_date, user_id) VALUES (?,?,?,?,?,?,?,?,?,?)";
        Object[][] data = {
            {"CS2024001", "Alice Smith",    "alice.smith@student.edu",    "9123456781", 1, 3, "A", 8.50, "2022-08-01", 6},
            {"CS2024002", "Bob Johnson",    "bob.johnson@student.edu",    "9123456782", 1, 3, "A", 7.20, "2022-08-01", 7},
            {"CS2024003", "Carol Williams", "carol.williams@student.edu", "9123456783", 1, 3, "A", 9.10, "2022-08-01", 8},
            {"CS2024004", "David Brown",    "david.brown@student.edu",    "9123456784", 1, 3, "B", 6.80, "2022-08-01", 9},
            {"CS2024005", "Eve Davis",      "eve.davis@student.edu",      "9123456785", 1, 3, "B", 5.50, "2022-08-01", 10},
            {"CS2024006", "Frank Miller",   "frank.miller@student.edu",   "9123456786", 1, 3, "B", 7.90, "2022-08-01", 11},
            {"CS2024007", "Grace Wilson",   "grace.wilson@student.edu",   "9123456787", 1, 5, "A", 8.20, "2021-08-01", 12},
            {"CS2024008", "Henry Moore",    "henry.moore@student.edu",    "9123456788", 1, 5, "A", 4.80, "2021-08-01", 13},
            {"EC2024001", "Ivy Taylor",     "ivy.taylor@student.edu",     "9123456789", 2, 3, "A", 7.60, "2022-08-01", null},
            {"EC2024002", "Jack Anderson",  "jack.anderson@student.edu",  "9123456790", 2, 3, "A", 8.30, "2022-08-01", null},
            {"ME2024001", "Karen Thomas",   "karen.thomas@student.edu",   "9123456791", 3, 3, "A", 6.40, "2022-08-01", null},
            {"IT2024001", "Liam Jackson",   "liam.jackson@student.edu",   "9123456792", 5, 3, "A", 9.00, "2022-08-01", null}
        };
        batchInsert(sql, data);
        logger.info("Students seeded.");
    }

    private void seedSubjects() throws SQLException {
        String sql = "INSERT IGNORE INTO subjects (subject_code, subject_name, department_id, semester, credits, faculty_id) VALUES (?,?,?,?,?,?)";
        Object[][] data = {
            {"CS301", "Data Structures & Algorithms", 1, 3, 4, 1},
            {"CS302", "Database Management Systems",  1, 3, 3, 1},
            {"CS303", "Computer Networks",            1, 3, 3, 4},
            {"CS304", "Operating Systems",            1, 3, 4, 4},
            {"CS501", "Machine Learning",             1, 5, 4, 1},
            {"CS502", "Cloud Computing",              1, 5, 3, 4},
            {"EC301", "Digital Signal Processing",    2, 3, 4, 2},
            {"EC302", "VLSI Design",                  2, 3, 3, 2},
            {"ME301", "Thermodynamics",               3, 3, 4, 3},
            {"IT301", "Web Technologies",             5, 3, 3, 5}
        };
        batchInsert(sql, data);
        logger.info("Subjects seeded.");
    }

    private void seedAttendance() throws SQLException {
        // Attendance for students 1-8 in subject CS301 (id=1) over last 20 days
        // student_id, subject_id, date_offset_days, status
        int[][] records = {
            // Alice - 90%
            {1,1,29,'P'},{1,1,28,'P'},{1,1,27,'P'},{1,1,26,'A'},{1,1,25,'P'},
            {1,1,22,'P'},{1,1,21,'P'},{1,1,20,'P'},{1,1,19,'P'},{1,1,18,'P'},
            {1,1,15,'P'},{1,1,14,'P'},{1,1,13,'P'},{1,1,12,'A'},{1,1,11,'P'},
            {1,1,8,'P'}, {1,1,7,'P'}, {1,1,6,'P'}, {1,1,5,'P'}, {1,1,4,'P'},
            // Bob - 70%
            {2,1,29,'P'},{2,1,28,'A'},{2,1,27,'A'},{2,1,26,'P'},{2,1,25,'A'},
            {2,1,22,'P'},{2,1,21,'P'},{2,1,20,'A'},{2,1,19,'P'},{2,1,18,'P'},
            {2,1,15,'A'},{2,1,14,'P'},{2,1,13,'A'},{2,1,12,'P'},{2,1,11,'P'},
            {2,1,8,'P'}, {2,1,7,'A'}, {2,1,6,'P'}, {2,1,5,'A'}, {2,1,4,'P'},
            // Carol - 95%
            {3,1,29,'P'},{3,1,28,'P'},{3,1,27,'P'},{3,1,26,'P'},{3,1,25,'P'},
            {3,1,22,'P'},{3,1,21,'P'},{3,1,20,'P'},{3,1,19,'A'},{3,1,18,'P'},
            {3,1,15,'P'},{3,1,14,'P'},{3,1,13,'P'},{3,1,12,'P'},{3,1,11,'P'},
            {3,1,8,'P'}, {3,1,7,'P'}, {3,1,6,'P'}, {3,1,5,'P'}, {3,1,4,'P'},
            // David - 80%
            {4,1,29,'P'},{4,1,28,'P'},{4,1,27,'A'},{4,1,26,'P'},{4,1,25,'P'},
            {4,1,22,'P'},{4,1,21,'A'},{4,1,20,'P'},{4,1,19,'P'},{4,1,18,'A'},
            {4,1,15,'P'},{4,1,14,'P'},{4,1,13,'P'},{4,1,12,'A'},{4,1,11,'P'},
            {4,1,8,'P'}, {4,1,7,'P'}, {4,1,6,'P'}, {4,1,5,'A'}, {4,1,4,'P'},
            // Eve - 60% (low)
            {5,1,29,'P'},{5,1,28,'A'},{5,1,27,'A'},{5,1,26,'P'},{5,1,25,'A'},
            {5,1,22,'P'},{5,1,21,'A'},{5,1,20,'P'},{5,1,19,'A'},{5,1,18,'P'},
            {5,1,15,'A'},{5,1,14,'P'},{5,1,13,'A'},{5,1,12,'A'},{5,1,11,'P'},
            {5,1,8,'P'}, {5,1,7,'A'}, {5,1,6,'A'}, {5,1,5,'P'}, {5,1,4,'A'},
            // Frank - 85%
            {6,1,29,'P'},{6,1,28,'P'},{6,1,27,'P'},{6,1,26,'A'},{6,1,25,'P'},
            {6,1,22,'P'},{6,1,21,'P'},{6,1,20,'A'},{6,1,19,'P'},{6,1,18,'P'},
            {6,1,15,'P'},{6,1,14,'P'},{6,1,13,'A'},{6,1,12,'P'},{6,1,11,'P'},
            {6,1,8,'P'}, {6,1,7,'P'}, {6,1,6,'A'}, {6,1,5,'P'}, {6,1,4,'P'},
            // Grace - 75%
            {7,1,29,'P'},{7,1,28,'A'},{7,1,27,'P'},{7,1,26,'P'},{7,1,25,'A'},
            {7,1,22,'P'},{7,1,21,'P'},{7,1,20,'A'},{7,1,19,'P'},{7,1,18,'P'},
            {7,1,15,'A'},{7,1,14,'P'},{7,1,13,'P'},{7,1,12,'A'},{7,1,11,'P'},
            {7,1,8,'P'}, {7,1,7,'A'}, {7,1,6,'P'}, {7,1,5,'P'}, {7,1,4,'P'},
            // Henry - 50% (critical)
            {8,1,29,'A'},{8,1,28,'A'},{8,1,27,'P'},{8,1,26,'A'},{8,1,25,'A'},
            {8,1,22,'P'},{8,1,21,'A'},{8,1,20,'P'},{8,1,19,'A'},{8,1,18,'P'},
            {8,1,15,'A'},{8,1,14,'A'},{8,1,13,'P'},{8,1,12,'A'},{8,1,11,'A'},
            {8,1,8,'P'}, {8,1,7,'A'}, {8,1,6,'P'}, {8,1,5,'A'}, {8,1,4,'A'},
        };

        String sql = "INSERT IGNORE INTO attendance (student_id, subject_id, attendance_date, status, marked_by) VALUES (?,?,DATE_SUB(CURDATE(), INTERVAL ? DAY),?,1)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int[] r : records) {
                ps.setInt(1, r[0]);
                ps.setInt(2, r[1]);
                ps.setInt(3, r[2]);
                ps.setString(4, r[3] == 'P' ? "PRESENT" : "ABSENT");
                ps.addBatch();
            }
            ps.executeBatch();
        }
        logger.info("Attendance seeded.");
    }

    private void seedNetworkLogs() throws SQLException {
        String sql = "INSERT INTO network_logs (user_id, ip_address, bandwidth_used, priority, protocol, status) VALUES (?,?,?,?,?,?)";
        Object[][] data = {
            {1, "192.168.1.101", 450.50, "HIGH",   "HTTPS", "ACTIVE"},
            {2, "192.168.1.102", 120.30, "MEDIUM", "HTTP",  "ACTIVE"},
            {3, "192.168.1.103", 890.75, "HIGH",   "FTP",   "ACTIVE"},
            {4, "192.168.1.104",  45.20, "LOW",    "HTTP",  "IDLE"},
            {5, "192.168.1.105", 230.60, "MEDIUM", "HTTPS", "ACTIVE"},
            {6, "192.168.1.106",  78.40, "LOW",    "HTTP",  "IDLE"},
            {null, "192.168.1.107", 1200.00, "HIGH", "P2P", "BLOCKED"}
        };
        batchInsert(sql, data);
        logger.info("Network logs seeded.");
    }

    private void seedAlerts() throws SQLException {
        String sql = "INSERT INTO alerts (student_id, alert_type, message) VALUES (?,?,?)";
        Object[][] data = {
            {8, "CRITICAL_ATTENDANCE", "Henry Moore has critical attendance of 50% in Data Structures & Algorithms. Immediate action required."},
            {5, "LOW_ATTENDANCE",      "Eve Davis has low attendance of 60% in Data Structures & Algorithms. Below 75% threshold."}
        };
        batchInsert(sql, data);
        logger.info("Alerts seeded.");
    }

    // ----------------------------------------------------------------
    // HELPER
    // ----------------------------------------------------------------

    private void batchInsert(String sql, Object[][] data) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] row : data) {
                for (int i = 0; i < row.length; i++) {
                    if (row[i] == null) ps.setNull(i + 1, Types.NULL);
                    else if (row[i] instanceof Integer) ps.setInt(i + 1, (Integer) row[i]);
                    else if (row[i] instanceof Double)  ps.setDouble(i + 1, (Double) row[i]);
                    else if (row[i] instanceof Float)   ps.setFloat(i + 1, (Float) row[i]);
                    else ps.setString(i + 1, row[i].toString());
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
