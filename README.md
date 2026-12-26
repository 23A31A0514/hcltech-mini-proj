# QueueLess – Smart Campus Queue & Appointment Management System

> **"Skip the Waiting. Manage Your Time."**

QueueLess is a complete, full-stack Java web application built with **Spring Boot 3**, **Spring Security**, **Spring Data JPA**, **MySQL 8**, **HTML5/CSS3/JavaScript**, **Bootstrap 5**, and **Chart.js**. It digitizes campus office queues—such as the Examination Cell, Administrative Office, Library, Computer Laboratory, and Placement Cell—by allowing students to book digital tokens online and track queue progress in real time while administrators manage service counters and monitor live analytics.

---

## Abstract & Problem Statement

Students frequently spend valuable academic hours standing in long physical queues at college offices. Without a centralized appointment platform, there is no way to know how many people are ahead or when a counter will be free. **QueueLess** solves this with unique daily digital tokens, real-time queue tracking (auto-refreshing every 10 seconds), role-based dashboards, and database-backed analytics.

## Objectives

- Reduce physical waiting time on campus.
- Digitize college service appointments with unique sequential tokens.
- Provide transparent, dynamic queue tracking and estimated waiting times.
- Improve administrative efficiency with live counter controls and analytics.
- Maintain secure digital appointment records in MySQL 8.

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | HTML5, CSS3, JavaScript (ES6+), Bootstrap 5, Bootstrap Icons, Chart.js |
| Backend | Java 17+, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Spring Security, Spring Validation, Maven |
| Database | MySQL 8.x (`queueless_db`) |
| Testing | JUnit 5, Mockito, Spring Boot Test, MockMvc, H2 (test scope only), Postman |

## System Architecture

```text
Browser (HTML / CSS / JS / Bootstrap 5 / Chart.js)
        │  fetch() REST calls (JSON + Session Cookie)
        ▼
Spring Security Filter Chain (BCrypt + Role-Based Authorization)
        │
        ▼
Controllers (REST API Layer: /api/**)
        │
        ▼
Services (Business Logic & @Transactional Token Locking)
        │
        ▼
Repositories (Spring Data JPA / Hibernate)
        │
        ▼
MySQL 8 Database (queueless_db)
```

## Project Folder Structure

```text
queless/
├── pom.xml
├── database.sql
├── README.md
├── docs/
│   ├── PROJECT_EXPLANATION.md
│   ├── API_DOCUMENTATION.md
│   ├── DATABASE_DESIGN.md
│   ├── VIVA_QUESTIONS.md
│   └── DEMO_SCRIPT.md
└── src/
    ├── main/
    │   ├── java/com/queueless/
    │   │   ├── QueueLessApplication.java
    │   │   ├── config/          (SecurityConfig, CustomUserDetailsService, DataInitializer)
    │   │   ├── controller/      (Auth, Student, Service, Appointment, Queue, Admin, Analytics)
    │   │   ├── dto/             (Request & Response DTOs)
    │   │   ├── entity/          (User, Role, CollegeService, TokenCounter, Appointment)
    │   │   ├── exception/       (GlobalExceptionHandler + custom exceptions)
    │   │   ├── repository/      (Spring Data JPA repositories)
    │   │   └── service/         (Auth, Student, ServiceManagement, Appointment, Queue, Analytics, DtoMapper)
    │   └── resources/
    │       ├── application.properties
    │       └── static/
    │           ├── index.html, login.html, register.html, admin-login.html
    │           ├── student/     (dashboard, services, booking, my-token, queue, history, profile)
    │           ├── admin/       (dashboard, services, appointments, queue-management, students, analytics)
    │           ├── css/         (style.css, auth.css, dashboard.css, responsive.css)
    │           └── js/          (api.js, auth.js, student-dashboard.js, services.js, booking.js, queue.js, admin-dashboard.js, admin-management.js, analytics.js)
    └── test/
        ├── resources/application.properties
        └── java/com/queueless/
            ├── QueueLessUnitTests.java
            └── QueueLessIntegrationTests.java
```

## Database Setup (MySQL 8.x)

1. Install and start **MySQL 8.x Server**.
2. Open **MySQL Workbench** or the `mysql` CLI and run [database.sql](file:///c:/Users/koppu/OneDrive/Desktop/queless/database.sql).
   ```sql
   SOURCE /path/to/queless/database.sql;
   ```
3. Configure database credentials in `src/main/resources/application.properties` or via environment variables:
   - `DB_URL` (default: `jdbc:mysql://localhost:3306/queueless_db?...`)
   - `DB_USERNAME` (default: `root`)
   - `DB_PASSWORD` (default: `root`)

## Running the Application

1. Open the project folder in **IntelliJ IDEA** or **VS Code** (with Java 17+ and Maven installed).
2. Build and run using Maven:
   ```bash
   mvn spring-boot:run
   ```
   Or run `QueueLessApplication.java` directly from your IDE.
3. Open your browser at: **http://localhost:8080**

## Demo Credentials (Development Only)

The `DataInitializer` seeds these accounts idempotently with BCrypt password hashing on first startup:

- **Admin Login** (`/admin-login.html`):
  - Email: `admin@queueless.com`
  - Password: `Admin@123`
- **Sample Student Login** (`/login.html`):
  - Email: `ananya.sharma@college.edu`
  - Password: `Student@123`
- New students can register anytime at `/register.html`.

> **Security Note:** Change the default admin password using environment variables (`ADMIN_EMAIL`, `ADMIN_PASSWORD`) or disable demo seeding (`queueless.init.demo-admin.enabled=false`, `queueless.init.demo-students.enabled=false`) before deploying anywhere public.

## Running Automated Tests

```bash
mvn test
```

- `QueueLessUnitTests.java`: JUnit 5 + Mockito unit tests for token formatting, duplicate email prevention, password mismatch, duplicate booking prevention, safe service deletion, single-serving queue enforcement, completion validation, and student cancellation.
- `QueueLessIntegrationTests.java`: Full end-to-end MockMvc workflow covering registration, BCrypt verification, duplicate registration (409), student login, 403 blocking of admin endpoints, booking (`EXM-001`), duplicate booking (409), queue position calculation, admin login, dashboard stats, calling next token (`SERVING`), and completing token (`COMPLETED`).

> **Environment Verification Note:** In the workspace where this project was generated, `mvn` and `mysql` were not installed on PATH, so `mvn test` and live MySQL execution could not be executed here. Run `mvn test` and `mvn spring-boot:run` locally after installing Maven and MySQL 8 to verify.

## Documentation Links

- [PROJECT_EXPLANATION.md](file:///c:/Users/koppu/OneDrive/Desktop/queless/docs/PROJECT_EXPLANATION.md)
- [API_DOCUMENTATION.md](file:///c:/Users/koppu/OneDrive/Desktop/queless/docs/API_DOCUMENTATION.md)
- [DATABASE_DESIGN.md](file:///c:/Users/koppu/OneDrive/Desktop/queless/docs/DATABASE_DESIGN.md)
- [VIVA_QUESTIONS.md](file:///c:/Users/koppu/OneDrive/Desktop/queless/docs/VIVA_QUESTIONS.md)
- [DEMO_SCRIPT.md](file:///c:/Users/koppu/OneDrive/Desktop/queless/docs/DEMO_SCRIPT.md)

## Future Enhancements

- Email / SMS / WhatsApp notifications when a student's token is 2 positions away.
- Printable QR codes on digital token cards for quick desk check-in.
- Multi-counter support per service (e.g., Counter 1 & Counter 2 for Examination Cell).
- Holiday / working-hours calendar scheduling for campus offices.
