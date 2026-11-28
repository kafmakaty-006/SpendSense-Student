# SpendSense Student — Lecturer Demonstration Guide

This guide provides a step-by-step walkthrough for demonstrating **SpendSense Student** during project evaluation, viva, or grading sessions.

---

## 1. Prerequisites Checklist

Before starting the presentation, verify that:
- [x] Java Development Kit (JDK 27 or compatible) is installed.
- [x] MySQL Server 8.0 is running (`MySQL80` service).
- [x] The `spendsense_db` database is present in MySQL.

---

## 2. Environment Setup & Starting the Application

### Step 2.1: Verify MySQL Service
Open PowerShell as Administrator:
```powershell
Get-Service MySQL80
```
If it is not running, start it:
```powershell
Start-Service MySQL80
```

### Step 2.2: Supply Database Password Securely
In your PowerShell terminal, set the `DB_PASSWORD` environment variable (never hardcoded in source code):
```powershell
$env:DB_PASSWORD="your_actual_mysql_root_password"
```

### Step 2.3: Start the Application with Demo Profile
To showcase a fully populated student account with realistic campus transactions, run with the `demo` profile enabled:

```powershell
cd C:\Users\WINDOWS11\Desktop\SpendSenseStudent\application\spendsense
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Once you see:
```
Started SpendsenseApplication in X.XXX seconds
```
The server is live at: **http://localhost:8080**

---

## 3. Demonstration Walkthrough Script

### Scene 1: Welcome & Landing Page
1. Open your browser and navigate to: `http://localhost:8080/`
2. **Talking Points:**
   - Mention the clear academic focus: tailored exclusively for tertiary students.
   - Point out that all CSS and styling are locally bundled with zero external CDN dependencies (works fully offline or on university intranets).

---

### Scene 2: Authentication & Security Demonstration
1. Click **"Sign In"** or navigate to `http://localhost:8080/login`.
2. Notice the demo helper box at the bottom:
   - **Demo Email:** `student.demo@spendsense.edu`
   - Set `DEMO_USER_PASSWORD` in the environment before starting demo mode; the application does not use or log a default password.
3. Enter these credentials and click **"Sign In to Dashboard"**.
4. **Talking Points:**
   - Passwords are encrypted using **BCrypt** with adaptive salt generation.
   - Session authentication is managed by **Spring Security 7.x**.
   - Show that entering invalid credentials triggers a friendly, sanitized error message.

---

### Scene 3: The Financial Dashboard
1. Upon login, the student is redirected to `/dashboard`.
2. **Showcase the Key Metric Cards:**
   - **Total Income:** Calculated strictly from `INCOME` transactions for the current month.
   - **Total Expenses:** Calculated strictly from `EXPENSE` transactions.
   - **Net Balance:** `Income - Expenses` calculated with exact `BigDecimal` precision.
   - **Budget Used (%):** Percentage utilization of the student's active monthly budget.
3. **Showcase the Visual Analytics:**
   - **Monthly Spending Trend:** Visual bar distribution comparing the last 6 months.
   - **Spending by Category:** Progress indicators showing where money was spent (Food, Hostel, Books, Transport, Internet).
4. **Showcase Recent Transactions:**
   - Clearly formatted amounts with green (`+`) for income and red (`-`) for expenses.

---

### Scene 4: Income & Expense Recording (Transactions)
1. Navigate to **"Transactions"** (`/transactions`) from the sidebar.
2. Demonstrate recording a new campus expense:
   - **Category:** `Food & Groceries`
   - **Amount:** `35.00`
   - **Date:** Today's date
   - **Description:** `Evening campus dinner with coursemates`
   - Click **"Save Transaction"**.
3. Point out that the transaction immediately appears in the list and updates the totals.
4. Demonstrate filtering:
   - Filter by category `Campus Food & Groceries` -> Show filtered results.
   - Click **"Reset"** to return to the full view.
5. **Technical Note to Highlight:**
   - The database constraint `chk_transactions_amount` and service layer forbid zero or negative amounts.

---

### Scene 5: Category Management & Immutability Rule
1. Navigate to **"Categories"** (`/categories`).
2. Show that default categories were automatically seeded when the account was registered.
3. Add a new custom category:
   - **Name:** `Research Project Printing`
   - **Type:** `Expense Category`
   - Click **"Add Category"**.
4. **Key Technical Highlight:**
   - Mention database trigger `trg_prevent_category_type_change`: once a category has been used in transactions or budgets, its type cannot be changed from Expense to Income or vice-versa.

---

### Scene 6: Budget Planning & Category Allocation
1. Navigate to **"Budgets"** (`/budgets`).
2. Show the active **"Current Month Semester Budget"**:
   - Total limit: `GH₵ 1,500.00`
   - Dynamic progress bar showing current utilization percentage.
   - Individual category allocations for Food, Hostel, Books, Transport, and Data bundles.
3. Demonstrate assigning an allocation:
   - Select category: `Social & Entertainment`
   - Limit: `100.00`
   - Click **"Assign Limit"**.

---

### Scene 7: Rule-Based Recommendation Engine
1. Navigate to **"Recommendations"** (`/recommendations`).
2. Point out the active recommendations:
   - **Approaching Limit / Exceeded Warning:** Generated automatically based on mathematical thresholds.
   - **Why this was generated:** Point to the exact calculation explanation provided under each alert.
3. Click the **"Run Spending Analysis"** button to execute the rule scanner.
4. Click **"✕ Dismiss"** on an alert to show how a student can acknowledge an advice item. It is archived in the **Dismissed History** section below with an audit timestamp.

---

### Scene 8: Profile & Currency Lock Protection
1. Navigate to **"My Profile"** (`/profile`).
2. Point out the student details and total recorded transaction count.
3. Show the **"Currency Permanently Locked"** warning banner.
4. **Explanation for Lecturer:**
   - Explain that according to trigger `trg_lock_currency_after_transaction` and fundamental accounting principles, modifying operating currencies post-transaction would invalidate historical records.

---

### Scene 9: New Student Registration (Live Test)
1. Log out via the sidebar **"Log Out"** button.
2. Click **"Create Student Account"**.
3. Register a new student:
   - **Name:** `Ama Kusi`
   - **Email:** `ama.kusi@spendsense.edu`
   - **Password:** Create a unique password for this temporary demonstration account. No sample password is built into the project.
   - **Currency:** `United States Dollar ($ - USD)`
4. Sign in as `Ama Kusi`.
5. Show that:
   - Her account starts fresh with 0 transactions.
   - Her default currency is `$`.
   - In her Profile, her currency CAN still be changed because she has zero transactions.
   - Complete data isolation: she CANNOT see Kwame's transactions or budgets!

---

## 4. Summary of Key Architectural Defenses for Questions

| Potential Lecturer Question | Architectural Answer |
|---|---|
| *"Why didn't you use Lombok?"* | To demonstrate clean, professional mastery of object-oriented Java concepts, explicit encapsulation, constructors, and canonical getter/setter patterns without third-party bytecode manipulation. |
| *"How do you prevent a student from seeing someone else's data?"* | Every repository query is scoped by `user_id`. Furthermore, the user ID is resolved server-side from `SecurityContextHolder` (never trusted from URL parameters or form inputs). |
| *"How are monetary values calculated?"* | Using Java `BigDecimal` with explicit scale (2 decimal places) and `RoundingMode.HALF_UP` to prevent floating-point rounding errors common with `double`/`float`. |
| *"What happens if Hibernate tries to alter the database?"* | `ddl-auto=validate` is set in production to ensure the existing MySQL schema, foreign keys, and triggers remain pristine and authoritative. |

