# 🎓 Smart Campus Analytics & Network Management System

A **production-level Java 17 + JavaFX** desktop application for managing campus operations including student records, attendance tracking, analytics dashboards, network monitoring simulation, and AI-powered attendance prediction alerts.

---

## 📸 Features

| Module | Description |
|---|---|
| 🔐 Authentication | Secure BCrypt login for Admin, Faculty, Student roles |
| 👥 Student Management | Full CRUD – add, edit, delete, search, filter students |
| 📋 Attendance | Mark/view attendance with toggle buttons; batch save |
| 📊 Analytics | JFreeChart pie/bar/line charts for attendance & CGPA |
| 🌐 Network Monitor | Live traffic simulation, QoS bandwidth allocation |
| 🔮 Prediction System | Auto-detects students below 75% attendance threshold |
| 📄 Reports | Export PDF & CSV reports for students and attendance |
| 💾 Backup | One-click full data backup to /reports directory |

---

## 🛠️ Technology Stack

- **Java 17** – Language
- **JavaFX 21** – UI framework
- **MySQL 8** – Database
- **JDBC** – Database connectivity
- **JFreeChart 1.5.4** – Analytics charts
- **iText 5** – PDF report generation
- **Apache Commons CSV** – CSV export
- **BCrypt (jBCrypt)** – Password hashing
- **Logback** – Application logging
- **Maven** – Build tool

---

## ⚙️ Prerequisites

| Tool | Version | Download |
|---|---|---|
| JDK | 17+ | https://adoptium.net |
| JavaFX SDK | 21 | https://gluonhq.com/products/javafx |
| MySQL | 8.0+ | https://dev.mysql.com/downloads |
| Maven | 3.8+ | https://maven.apache.org |
| VS Code | Latest | https://code.visualstudio.com |

### VS Code Extensions Required
- Extension Pack for Java (`vscjava.vscode-java-pack`)
- Maven for Java (`vscjava.vscode-maven`)

---

## 🚀 Setup & Run

### Step 1 – Clone / Extract the project
```bash
cd SmartCampus
```

### Step 2 – Set up MySQL
```sql
-- Open MySQL Workbench or terminal
mysql -u root -p
CREATE DATABASE IF NOT EXISTS smart_campus;
EXIT;
```
> The application **auto-creates all tables and seeds data** on first run via `DatabaseSeeder`.

### Step 3 – Configure database credentials
Edit `src/main/resources/db.properties`:
```properties
db.url=jdbc:mysql://localhost:3306/smart_campus?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
db.user=root
db.password=YOUR_PASSWORD
```

### Step 4 – Download JavaFX SDK
1. Download from https://gluonhq.com/products/javafx (choose SDK, Java 17+, your OS)
2. Extract to a folder, e.g. `C:\javafx-sdk-21` or `/opt/javafx-sdk-21`

### Step 5 – Set environment variable
**Windows (PowerShell):**
```powershell
$env:PATH_TO_FX = "C:\javafx-sdk-21\lib"
```
**Mac/Linux:**
```bash
export PATH_TO_FX=/opt/javafx-sdk-21/lib
```

### Step 6 – Build and Run with Maven
```bash
# Clean and compile
mvn clean compile

# Run via JavaFX Maven plugin
mvn javafx:run
```

### Step 7 – Run from VS Code
1. Open the `SmartCampus` folder in VS Code
2. Wait for Java extension to index the project
3. Press **F5** or click **Run and Debug → SmartCampus - Launch**

---

## 🔑 Demo Login Credentials

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Faculty | `dr.kumar` | `faculty123` |
| Student | `alice.s` | `student123` |

---

## 📁 Project Structure

```
SmartCampus/
├── src/main/java/com/smartcampus/
│   ├── app/              ← MainApp.java (JavaFX entry point)
│   ├── controller/       ← LoginController, DashboardController, etc.
│   ├── model/            ← Student, Attendance, Alert, User, etc.
│   ├── database/         ← DatabaseConnection, DatabaseSeeder
│   ├── analytics/        ← ChartGenerator (JFreeChart)
│   ├── network/          ← NetworkSimulator
│   ├── service/          ← AuthService, StudentService, etc.
│   └── utils/            ← SessionManager, AppLogger, ValidationUtils
├── src/main/resources/
│   ├── fxml/             ← All JavaFX layout files
│   ├── css/styles.css    ← Global stylesheet
│   ├── db.properties     ← Database config
│   └── logback.xml       ← Logging config
├── database/schema.sql   ← Manual SQL setup script
├── reports/              ← Generated PDF/CSV reports
├── logs/                 ← Application logs
├── pom.xml               ← Maven dependencies
└── .vscode/              ← VS Code launch config
```

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────┐
│                   JavaFX UI Layer                   │
│  LoginView  DashboardView  StudentView  Analytics  │
└───────────────────┬─────────────────────────────────┘
                    │ FXML + Controllers (MVC)
┌───────────────────▼─────────────────────────────────┐
│               Service Layer                         │
│  AuthService  StudentService  AttendanceService     │
│  NetworkService  AlertService  ReportService        │
└───────────────────┬─────────────────────────────────┘
                    │ JDBC
┌───────────────────▼─────────────────────────────────┐
│           Database Layer (MySQL)                    │
│  DatabaseConnection (Singleton)  DatabaseSeeder     │
└─────────────────────────────────────────────────────┘
```

---

## 📊 Database Tables

| Table | Description |
|---|---|
| `users` | Authentication – all roles |
| `departments` | Campus departments |
| `students` | Student master records |
| `faculty` | Faculty records |
| `subjects` | Courses/subjects |
| `attendance` | Daily attendance records |
| `alerts` | Prediction alerts |
| `network_logs` | Simulated network events |
| `system_logs` | App audit trail |

---

## 🔮 Prediction Engine Logic

- Scans all student–subject attendance summaries
- **< 75%** → generates `LOW_ATTENDANCE` alert
- **< 60%** → generates `CRITICAL_ATTENDANCE` alert
- Duplicate alerts suppressed per student
- Run manually via "Run Prediction Engine" button or on dashboard load

---

## 📄 Report Outputs

All reports saved to the `/reports` directory:
- `StudentReport_YYYYMMDD_HHmmss.pdf`
- `AttendanceReport_YYYYMMDD_HHmmss.pdf`
- `AlertsReport_YYYYMMDD_HHmmss.pdf`
- `Students_YYYYMMDD_HHmmss.csv`
- `Attendance_YYYYMMDD_HHmmss.csv`

---

## 🔧 Troubleshooting

| Issue | Fix |
|---|---|
| `ClassNotFoundException: com.mysql.cj.jdbc.Driver` | Add mysql-connector-j to pom.xml (already included) |
| `Cannot connect to MySQL` | Check db.properties credentials and MySQL service status |
| `JavaFX runtime components missing` | Set `PATH_TO_FX` env variable correctly |
| Charts not rendering | Ensure `javafx.swing` module is in `--add-modules` |
| `module-info` compile errors | Use `mvn clean compile`, not direct javac |

---

## 🚀 Future Improvements

1. **Email Notifications** – SMTP alerts to students/parents
2. **Biometric Integration** – Connect to fingerprint/face scanner
3. **Mobile App** – Android companion app via REST API
4. **Machine Learning** – Predict dropout risk using historical CGPA + attendance
5. **Spring Boot Backend** – Migrate service layer to REST API
6. **PostgreSQL Support** – Database abstraction layer
7. **Dark Mode** – Toggle in settings
8. **Multi-campus** – Support multiple branch campuses

---

## 📝 Resume Description

> **Smart Campus Analytics & Network Management System** | Java 17, JavaFX 21, MySQL, JDBC, JFreeChart, iText PDF
>
> Developed a production-grade desktop application for campus management featuring secure BCrypt authentication (Admin/Faculty/Student roles), full CRUD student management, real-time attendance tracking with batch processing, JFreeChart analytics dashboards (pie/bar/line charts), live network traffic simulation with QoS bandwidth allocation, an AI-powered prediction engine detecting at-risk students (< 75% attendance), and automated PDF/CSV report generation. Built on MVC architecture with Maven, JDBC connection pooling, and a modular service layer serving 12+ database tables.

---

## 👨‍💻 Author

Smart Campus Team — Built with ❤️ using Java 17 + JavaFX
