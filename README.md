# SpendSense Student

> **Personal Expense Management and Spending Pattern Analysis System for Tertiary Students**

SpendSense Student is a full-stack Java web application designed to help tertiary students track their income and expenses, establish semester budgets, understand spending habits, and receive proactive financial advice before running into financial difficulties.

It is a Java Spring Boot student expense analysis and financial management web application.

---

## 🌟 Key Features

- **🔐 Student Authentication & Security:** Session-based authentication via Spring Security, cryptographic BCrypt password hashing, and CSRF protection.
- **🛡️ Strict Student Data Isolation:** Server-side principal resolution ensures students can only access their own financial records.
- **📊 Real-Time Financial Dashboard:** Instant calculations of Total Income, Total Expenses, Net Balance, and Budget Utilization percentage.
- **💳 Income & Expense Tracking:** Log transactions with custom descriptions, dates, and category tags; filter records by category or date range.
- **🏷️ Customizable Categories:** Pre-seeded with standard student categories; supports custom income and expense categories.
- **🎯 Budget Planning & Control:** Define semester or monthly spending limits with category-specific caps and progress tracking.
- **💡 Financial Insights & Budget Alerts:** Period comparisons, category spending changes, and configurable budget-threshold alerts based on recorded data.
- **🎯 Savings Goals:** Create goals and track contributions, remaining amounts, and progress.
- **👤 Profile Management:** Update profile details and securely change a password after verifying the current password.
- **📅 Dashboard Periods:** Switch dashboard calculations between weekly, monthly, and yearly views.
- **💱 Currency Lock Protection:** Natural-key currency support (GHS, USD, GBP, EUR, NGN) with permanent locking after the first transaction to protect accounting integrity.
- **👨‍🏫 Lecturer Demonstration Initializer:** Pre-seeded demo student account and realistic campus transactions under `--spring.profiles.active=demo`.

---

## 🛠️ Technology Stack

| Component | Technology |
|---|---|
| **Language & Platform** | Java 27 (OpenJDK) |
| **Backend Framework** | Spring Boot 4.1.2 (Spring Web MVC, Spring Data JPA) |
| **Security Framework** | Spring Security 7.1.2 (BCrypt, Session Auth, CSRF) |
| **Database** | MySQL Server 8.0 (InnoDB, Triggers, Composite Foreign Keys) |
| **Frontend Templating** | Thymeleaf 3.x, HTML5, CSS3, Vanilla JavaScript (Zero CDNs) |
| **Build Tool** | Apache Maven Wrapper (`mvnw.cmd`) |
| **Testing** | JUnit 5, Mockito, Spring MockMvc (76 automated tests; H2 test profile) |

---

## 📁 Project Structure

```
SpendSenseStudent/
├── application/
│   └── spendsense/
│       ├── src/
│       │   ├── main/
│       │   │   ├── java/com/spendsense/
│       │   │   │   ├── controller/      # MVC Web Controllers & REST APIs
│       │   │   │   ├── demo/            # Demo Data Initializer (demo profile)
│       │   │   │   ├── dto/             # Data Transfer Objects
│       │   │   │   ├── entity/          # JPA Entities (User, Transaction, etc.)
│       │   │   │   ├── exception/       # Exceptions & GlobalExceptionHandler
│       │   │   │   ├── repository/      # Spring Data JPA Repositories
│       │   │   │   ├── security/        # SecurityConfig, CustomUserDetails
│       │   │   │   └── service/         # Business Logic & Ownership Enforcement
│       │   │   └── resources/
│       │   │       ├── static/          # Bundled CSS and JavaScript (Offline-ready)
│       │   │       ├── templates/       # Thymeleaf HTML Templates
│       │   │       └── application.properties
│       │   └── test/java/com/spendsense/ # Unit, service, controller, and integration tests
│       ├── pom.xml
│       └── mvnw.cmd
├── documentation/
│   ├── PROJECT_PRESENTATION.md          # Complete academic presentation document
│   └── LECTURER_DEMO_GUIDE.md           # Step-by-step viva / demo guide
├── testing/
│   └── database-constraint-tests.sql    # Database constraint verification tests
└── README.md
```

---

## 🚀 Setup & Execution Guide

### 1. Prerequisites
- **Java Development Kit:** Java 27 (or compatible modern JDK).
- **MySQL Server:** Version 8.0 running locally on port `3306`.
- **Database:** `spendsense_db` created in MySQL.

### 2. Configure Database Password Securely
In Windows PowerShell, set the environment variable:
```powershell
$env:DB_PASSWORD="your_mysql_root_password"
```

### 3. Run the Application

#### Option A: Normal Application Mode (Fresh Start)
```powershell
cd C:\Users\WINDOWS11\Desktop\SpendSenseStudent\application\spendsense
.\mvnw.cmd spring-boot:run
```

#### Option B: Lecturer Demonstration Mode (With Sample Student Data)
```powershell
cd C:\Users\WINDOWS11\Desktop\SpendSenseStudent\application\spendsense
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```
**Demo Account Credentials:**
- **Email:** `student.demo@spendsense.edu`
- **Password:** Set `DEMO_USER_PASSWORD` in the environment before launching demo mode. No default password is created or logged.

### 4. Access the Web Application
Open your browser and visit: **[http://localhost:8080](http://localhost:8080)**

---

## 🧪 Running Automated Tests

Run the test suite via the Maven Wrapper:
```powershell
cd C:\Users\WINDOWS11\Desktop\SpendSenseStudent\application\spendsense
.\mvnw.cmd test
```
**Verification:** 76 tests passed, 0 failed, 0 errors, 0 skipped using the H2 test database. This does not verify a MySQL connection or migration.

---

## 📚 Lecturer & Viva Resources

- Comprehensive project presentation document: [`documentation/PROJECT_PRESENTATION.md`](documentation/PROJECT_PRESENTATION.md)
- Step-by-step demonstration walkthrough: [`documentation/LECTURER_DEMO_GUIDE.md`](documentation/LECTURER_DEMO_GUIDE.md)

