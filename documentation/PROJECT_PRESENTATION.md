# SPENDSENSE STUDENT — UNIVERSITY SEMESTER PROJECT PRESENTATION

**Project Title:** SpendSense Student: Personal Expense Management and Spending Pattern Analysis System  
**Target Audience:** Tertiary Students & University Project Evaluation Committee  
**Course / Discipline:** Software Engineering / Web Application Development / Database Architecture  
**Academic Session:** 2026 Semester Project  

---

## 1. Problem Statement

Tertiary students face persistent challenges in managing personal finances. Upon receiving lump-sum allowances, scholarships, or part-time earnings, students frequently experience rapid budget depletion before the semester ends ("campus financial drought"). Contributing factors include:
- Lack of centralized, student-centric financial record keeping.
- Fragmented expenditure across hostels, cafeteria meals, books, transport, and data bundles.
- Absence of proactive early-warning mechanisms when approaching critical budget thresholds.
- Relying on generic commercial accounting apps that are overly complex, bloated with commercial features, or require paid subscriptions.

---

## 2. Project Motivation

Students need a dedicated, lightweight, and privacy-conscious web system designed around the realities of campus life. SpendSense Student was created to empower students to build sustainable financial habits, understand where every cedi/dollar goes, and receive tailored warnings before they overspend.

---

## 3. Aim and Objectives

### Primary Aim
To design, implement, and verify a robust, secure Java Spring Boot web application that enables tertiary students to record income and expenses, plan category-based budgets, visualize financial trends, and receive rule-based recommendations.

### Specific Objectives
1. **Relational Database Design:** Model a normalized 7-table schema with composite foreign keys, CHECK constraints, and triggers enforcing student ownership and data integrity.
2. **Robust Backend Architecture:** Implement a multi-tiered Spring Boot architecture (Entities, Repositories, Services, DTOs, Controllers) adhering to clean OOP principles without third-party boilerplate generators (e.g. Lombok).
3. **Enterprise Security:** Secure student access using Spring Security, session-based authentication, BCrypt password hashing, and server-side principal resolution (never trusting client-side user IDs).
4. **Intelligent Recommendation Engine:** Develop a rule-based analytical engine detecting budget overruns, approaching limits (>= 80%), and significant period-over-period spending anomalies (> 15% increase or > 10% decrease).
5. **Modern Responsive UI:** Build a self-contained, responsive fintech interface using Thymeleaf, clean CSS, and zero external CDN dependencies.

---

## 4. Proposed Solution

SpendSense Student addresses student financial stress through an end-to-end web portal providing:
- Simple registration with preferred currency selection (GHS, USD, EUR, GBP, NGN).
- Categorized income and expense logging with strict positive amount validation.
- Semester/monthly budget definition with individual category allocation caps.
- Real-time financial analytics (Total Income, Total Expenses, Net Balance, Budget Utilization %).
- Rule-based alerts explaining *why* an alert was generated and providing actionable remedies.
- Weekly, monthly, and yearly dashboard views, profile and password updates, and savings-goal progress tracking.

---

## 5. Main System Features

| Feature | Description |
|---|---|
| **Account Management** | Secure registration, BCrypt password encryption, session login/logout, profile inspection. |
| **Currency Protection** | Natural key currencies; permanent locking of user currency after first transaction to preserve accounting integrity. |
| **Transaction Tracker** | Log income and expenses with date, category, and notes; filter by category and date range. |
| **Category Customization** | Create custom income or expense categories; prevent category type alterations once used in transactions. |
| **Budget Planning** | Create time-bounded budgets (start date to end date) with total limits and individual category allocations. |
| **Financial Analytics** | Live dashboard featuring monthly KPI cards, 6-month spending trends, and category distribution breakdowns. |
| **Pattern Recommendation** | Rule-based engine flagging approaching limits, budget overruns, and multi-period expenditure shifts. |
| **Demo Initializer** | Optional isolated demo data seeder under `--spring.profiles.active=demo` for viva/presentation demonstrations. |

---

## 6. Technology Stack

- **Backend Framework:** Spring Boot 4.1.2 (Java 27)
- **Security:** Spring Security 7.1.2 (BCrypt Password Hashing, CSRF protection, Session management)
- **Persistence / ORM:** Spring Data JPA / Hibernate 7.4.x
- **Database Engine:** MySQL Server 8.0 (InnoDB engine, strict UTF-8)
- **Frontend / Templating:** Thymeleaf 3.x, HTML5, Vanilla JavaScript, Responsive FinTech CSS (Zero CDN dependencies)
- **Build & Dependency Tool:** Apache Maven Wrapper (`mvnw.cmd`)
- **Testing Frameworks:** JUnit 5 (Jupiter), Mockito 5.x, Spring MockMvc

---

## 7. System Architecture

SpendSense Student follows a standard **Layered Clean Architecture**:

```
+-----------------------------------------------------------+
|                      Browser / Client                     |
|           (Thymeleaf Templates + Responsive CSS)          |
+-----------------------------------------------------------+
                              | HTTP (GET / POST)
                              v
+-----------------------------------------------------------+
|                    Spring Security Layer                  |
|    (BCrypt, Session Filter, CSRF, Principal Resolution)   |
+-----------------------------------------------------------+
                              |
                              v
+-----------------------------------------------------------+
|                      Controller Layer                     |
|  - AuthController          - DashboardController          |
|  - TransactionController   - BudgetController             |
|  - CategoryController      - RecommendationController     |
+-----------------------------------------------------------+
                              | DTOs
                              v
+-----------------------------------------------------------+
|                       Service Layer                       |
|  - UserService             - TransactionService           |
|  - BudgetService           - CategoryService              |
|  - RecommendationService   (Enforces student ownership)   |
+-----------------------------------------------------------+
                              | Entities
                              v
+-----------------------------------------------------------+
|                     Repository Layer                      |
|               (Spring Data JPA Repositories)              |
+-----------------------------------------------------------+
                              | SQL / JDBC
                              v
+-----------------------------------------------------------+
|                    MySQL 8.0 Database                     |
|      (7 Tables, Composite FKs, CHECK Constraints, Triggers)|
+-----------------------------------------------------------+
```

---

## 8. Database Design and Relationships

The database schema consists of **8 normalized tables**:

1. `currencies`: Natural PK (`currency_code` CHAR(3)), currency name, symbol, active flag.
2. `users`: Student profile, unique email, `password_hash`, FK to `currencies.currency_code`.
3. `categories`: User categories, `category_type` (INCOME / EXPENSE), composite unique keys `(id, user_id)` and `(id, user_id, category_type)`.
4. `transactions`: Monetary records with positive amount check, composite FK `(category_id, user_id)` referencing `categories(id, user_id)`.
5. `budgets`: Spending limits with date ranges `(end_date >= start_date)`, composite unique `(id, user_id)`.
6. `budget_categories`: Category limit allocations; composite FK `(budget_id, user_id)` to `budgets` and composite FK `(category_id, user_id, category_type)` ensuring only EXPENSE categories can be budgeted.
7. `recommendations`: Rule-generated advice, severity level (`INFO`, `WARNING`, `ALERT`), dismissible with audit timestamp.
8. `savings_goals`: Student-owned goals with target/saved amounts and optional target dates.

### Database Triggers:
- `trg_prevent_category_type_change`: Prohibits altering a category's type from EXPENSE to INCOME (or vice versa) if transactions or budget allocations already exist.
- `trg_lock_currency_after_transaction`: Enforces that once a student records their first transaction, their preferred operating currency cannot be modified.

---

## 9. Security and Data Protection

1. **Server-Side Identity Derivation:** No endpoint relies on a `userId` supplied by the browser. The user identity is extracted securely via `SecurityUtils.getCurrentUserId()` from the authenticated `SecurityContextHolder` session principal.
2. **Password Protection:** Plain-text passwords are never stored or logged. Passwords undergo salt generation and cryptographic one-way hashing with **BCrypt**.
3. **Data Isolation:** Every service query mandates `user_id` filtering. Attempting to view or modify another student's record triggers an immediate `UnauthorizedOperationException` (HTTP 403).
4. **CSRF Protection:** Enabled by default on all form submissions via Spring Security CSRF tokens embedded in Thymeleaf templates.
5. **Sanitized Error Exposure:** `GlobalExceptionHandler` ensures stack traces, database metadata, and SQL syntax errors are hidden from API responses.

---

## 10. Testing and Verification

- **Total Automated Unit, Controller, and Integration Tests:** **76 Tests**
- **Test Results:** 76 Tests Run, 0 Failures, 0 Errors, 0 Skipped, using H2 (not MySQL).
- **Coverage Areas:**
  - Entity lifecycle & business logic (`EntityUnitTests`)
  - User registration & currency locking rules (`UserServiceTest`)
  - Category creation, duplicate name check, type immutability (`CategoryServiceTest`)
  - Financial calculations, scale precision, positive amounts (`TransactionServiceTest`)
  - Budget calculations, category limit utilization (`BudgetServiceTest`)
  - Rule threshold trigger detection (`RecommendationServiceTest`)
  - REST & Web Controller workflows (`AuthControllerTest`, `CategoryControllerTest`, `DashboardControllerTest`, `TransactionWebControllerTest`)
  - Insights, savings-goal ownership/workflows, and transaction update integration paths

---

## 11. Current Limitations

1. **Email Verification:** Account activation currently assumes immediate verification without an outgoing SMTP email confirmation token.
2. **Recurring Subscriptions:** Transactions are recorded on-demand rather than through automated scheduled recurring cron tasks.
3. **Receipt Image Attachments:** File uploads for physical paper receipts are outside the initial MVP scope.

---

## 12. Future Improvements

1. Integration with Ghana Interbank Payment and Settlement Systems (GhIPSS) or campus smart card readers.
2. Exporting financial summaries to formatted PDF statements for bursary/scholarship compliance.
3. Machine learning forecasting using ARIMA or linear regression for future month spending projections.

---

## 13. Conclusion

SpendSense Student successfully fulfills all functional, architectural, and educational requirements established for this semester project. By combining clean Java OOP design, database-level constraint enforcement, enterprise security, and an accessible student UI, the application delivers a dependable financial management companion for tertiary students.

