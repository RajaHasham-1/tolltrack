# TollTrack — Phases 1–5

TollTrack is a JavaFX desktop application for single-plaza toll collection and traffic records. Phase 1 provides the Maven/MySQL foundation. Phase 2 adds async login, salted password verification, operator/admin role routing, in-memory sessions, operator active-shift reuse/creation, and a reusable single-Stage app shell. Phase 3 implements operator passage recording and transaction search. The system does not connect to RFID, ANPR, payment gateways, barriers, or live lane hardware.

## Requirements

- JDK 17 (set `JAVA_HOME` to a JDK 17 installation)
- Maven 3.9 or later
- MySQL 8
- Eclipse IDE with Maven integration (m2e)

The POM uses Java 17, JavaFX 21.0.6 Controls/FXML, JavaFX Maven Plugin 0.0.8, MySQL Connector/J 9.2.0, JUnit Jupiter 5.11.4, and Apache PDFBox 3.0.8 for PDF output. It is non-modular; there is no `module-info.java`.

## MySQL setup

1. Start MySQL 8.
2. Apply the schema using MySQL Workbench or PowerShell:

   ```powershell
   cmd /c "mysql -u root -p < db\schema.sql"
   ```

3. Optionally insert sample toll categories and rates:

   ```powershell
   cmd /c "mysql -u root -p tolltrack < db\seed.sql"
   ```

The schema uses `CHAR(36)` application-generated UUID strings as transaction IDs. Each category has at most one current rate. Transactions retain a `DECIMAL(12,2)` toll fee snapshot. A unique generated column limits each operator to one active shift; a shift can have at most one summary. For a database created before the Phase 4 constraints, apply `db/migrations/phase4_shift_summary_constraints.sql` once. For a database created before Phase 6, apply `db/migrations/phase6_audit_log_indexes.sql` once; it only adds indexes and preserves rows.

No users or password values are seeded. To securely bootstrap a local admin, run `mvn -q -Dexec.mainClass=com.tolltrack.app.PasswordHashCli exec:java` in an interactive terminal and enter a password of at least 12 characters at the hidden prompt. Insert the generated hash (never the password) into MySQL:

```sql
INSERT INTO users (username, password_hash, full_name, role, active)
VALUES ('admin', '<paste-generated-pbkdf2-hash>', 'TollTrack Administrator', 'ADMIN', TRUE);
```

The generated hash uses a random salt and PBKDF2WithHmacSHA256. Authentication accepts this encoded format: `pbkdf2-sha256$210000$<Base64 salt>$<Base64 derived key>` (16-byte salt, 256-bit derived key). The implementation compares derived keys in constant time. New account passwords and changed passwords must be at least 12 characters.

## Local database configuration

The app opens to login and checks MySQL in a JavaFX background task, showing a discreet connection status. It stays open if MySQL is unavailable, reports DB errors during sign-in, and never creates an authenticated session when DB work fails. Invalid username/password uses one generic message; inactive and role mismatch messages require a correctly verified password.

Connection URL and username can be set in environment variables, or overridden with a local `config/tolltrack.properties` file (copy `config/tolltrack.properties.example`). The password is read only from `TOLLTRACK_DB_PASSWORD` and is never stored in the example properties file.

```powershell
$env:TOLLTRACK_DB_URL = 'jdbc:mysql://localhost:3306/tolltrack?serverTimezone=UTC'
$env:TOLLTRACK_DB_USER = 'root'
$env:TOLLTRACK_DB_PASSWORD = 'your-local-password'
```

The URL/user defaults are suitable for a local MySQL install; set the password in your shell/session. Do not commit secrets. To clear values in the current PowerShell session, use `Remove-Item Env:TOLLTRACK_DB_PASSWORD` (and likewise for other variables).

## Eclipse setup

1. Install/configure JDK 17 under **Window → Preferences → Java → Installed JREs**.
2. Choose **File → Import → Maven → Existing Maven Projects**, select this directory, and finish.
3. Wait for Maven dependencies to resolve. Set the project JRE to Java 17 if Eclipse chose another version.
4. Add the database variables above under **Run Configurations → Environment** if you want the startup screen to connect.
5. Run the Maven goal `javafx:run`, or run `com.tolltrack.app.TollTrackApp` as a Java application.

## Commands

From the project directory:

```powershell
mvn clean test
mvn javafx:run
```

`mvn clean test` compiles the project and executes JUnit tests for authentication, passage input, reconciliation, report date ranges, hourly traffic buckets/peaks, revenue summaries, rate/account/password validation, role authorization, SQL construction, CSV escaping, and password hashing. `mvn javafx:run` launches the desktop login screen.

An opt-in, read-only schema smoke test runs in the same JUnit command when `TOLLTRACK_TEST_DB_URL` is set. It refuses to connect unless the database name ends in `_test`; set `TOLLTRACK_TEST_DB_USER` and `TOLLTRACK_TEST_DB_PASSWORD` as needed. Create and initialize a separate test database with `db/schema.sql` first. The test performs no inserts, updates, deletes, or cleanup.

## Phase 2–6 scope

Navigation items are role-filtered and protected by the navigation service. No demo users are seeded. Manual login integration has not been confirmed unless tested against a configured MySQL instance with an admin row created using the hash procedure above.

Operator Record Passage loads categories and current rates from MySQL, requires payment-collected confirmation, and stores a UUID transaction ID with a toll-fee snapshot in the same database transaction. Payment mode is metadata only; CASH is the default. Transaction Search supports registration, date range, and category filters. An empty search shows the latest 50 rows; a filtered search is capped at 500 rows. Dates and money are rendered in a consistent local format. The transaction, category, and payment values come from the database/schema rather than UI constants.

Shift reconciliation calculates total revenue across every payment mode, while expected physical cash is the sum of CASH transactions only. Discrepancy is `physical cash - expected cash`, rounded to two decimals; an exact zero is `MATCHED`, otherwise it is `DISCREPANCY`. Physical counts are rounded half-up to two decimals. Shift summary insertion, shift closure, and the closure audit event commit together. Admin shift audit is read-only for historical collections; opening a detail view writes an audit event but never updates transaction or cash records.

The Operator Shift Summary page shows the active shift's database totals and closes it only after confirmation and a valid physical cash count. After closure, the operator is returned to login and can sign in again to start a new shift. Admin Shift Audit is read-only for collection records, supports date/operator/status filters, and records an audit-log entry when a summary detail is inspected. The schema also checks that stored discrepancy/status agree with the stored cash figures and limits each shift to one summary.

UC05 dashboard figures use today's local date and current active operator shifts, with a refresh action and real recent transactions. UC06 groups SQL `DATETIME` timestamps using MySQL `HOUR(occurred_at)`; values are interpreted as the same local wall-clock time written by the app. Every traffic report fills all 24 hourly buckets and lists all tied peak hours. UC07 Daily is local today `[00:00, tomorrow 00:00)`. Weekly is Monday `[00:00, next Monday 00:00)` using the local system date. Custom dates are inclusive in the form and converted to `[start 00:00, day-after-end 00:00)` in SQL. Average toll per vehicle is rounded half-up to two decimals. UC08 exports the exact immutable report object currently displayed through a native save dialog to escaped UTF-8 CSV or PDF.

PDF files are created with Apache PDFBox; exports use a native save chooser and report-generation snapshot, not a fixed destination or a new database query.

Phase 6 adds admin toll-rate and user management, password change for both roles, and read-only filtered audit-log browsing. Admins cannot deactivate themselves, and the last active Admin cannot be deactivated or demoted. User accounts are never hard-deleted. Passwords have a 12-character minimum, are salted PBKDF2 hashes, and never appear in audit details. Successful/failed login, logout, admin changes, password changes, shift closure, report exports, and shift-summary inspection are logged when the database is available.

## UC01–UC12 requirements checklist

| UC | View / entry point | Service / persistence | Tests / notes |
|---|---|---|---|
| UC01 Authenticate | `login.fxml`, `LoginController` | `AuthenticationService`, `UserDao`, `ShiftDao` | `AuthenticationServiceTest`; role match, active status, salted hash, Operator shift reuse/create |
| UC02 Record passage | `record-passage.fxml` | `RecordPassageService`, `TransactionDao` | `PassageInputValidatorTest`, `TransactionSnapshotTest`; active shift and fee snapshot rechecked at save |
| UC03 Search transactions | `transaction-search.fxml` | `TransactionSearchService`, `TransactionDao` | `TransactionQueryBuilderTest`; latest 50 unfiltered, filtered cap 500 |
| UC04 Shift summary | `shift-summary.fxml` | `ShiftSummaryService`, `ShiftSummaryDao` | `ReconciliationCalculatorTest`; closure, summary and audit event commit together |
| UC05 Executive dashboard | `executive-dashboard.fxml` | `ExecutiveDashboardService`, `ReportDao` | DB-derived today totals and active shifts; no fixed KPI values |
| UC06 Traffic analytics | `traffic-analytics.fxml` | `TrafficAnalyticsService`, `ReportDao` | `ReportPeriodTest`, `TrafficReportMathTest`; all 24 hours and tied peaks |
| UC07 Revenue reports | `revenue-reports.fxml` | `RevenueReportService`, `ReportDao` | `RevenueReportMathTest`; local daily/weekly/custom boundaries in README |
| UC08 Export report | Traffic/revenue export buttons | `ReportExportService`, `ReportExportActions` | `ReportExportServiceTest`; CSV escaping and PDF output from displayed report snapshot |
| UC09 Manage toll rates | `toll-rates.fxml` | `RateManagementService`, `AdminRateDao` | `RateValidatorTest`; admin-only, transaction-safe audit, historical fee snapshots preserved |
| UC10 Manage users | `user-management.fxml` | `UserManagementService`, `UserAdminDao` | `AccountValidatorTest`; no hard delete, protect self and last active Admin |
| UC11 Audit shift collections | `shift-audit.fxml` | `ShiftAuditService`, `ShiftSummaryDao` | Admin-only, read-only collection data; detail inspection audited |
| UC12 Change password | `change-password.fxml` | `PasswordChangeService`, `UserAdminDao` | `PasswordChangeValidatorTest`, `PasswordHasherTest`; hash only, no secret audit values |

Admin audit log is provided at `audit-log.fxml` and is protected by `AuditLogService`.
