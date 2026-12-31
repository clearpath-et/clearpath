# ClearPath API

Java 17 Maven WAR for Tomcat **10.1** (Jakarta Servlet — `jakarta.servlet`, not `javax.servlet`).

## Package layout

```
et.clearpath
├── config
├── filter      ← CorsFilter, ApiErrorFilter, AuthFilter, RoleFilter
├── servlet     ← HealthServlet, RegisterServlet, LoginServlet, LogoutServlet, MeServlet, DepartmentsServlet, RequestsServlet, RequestLookupServlet
├── service     ← HealthService, RegisterService, AuthService, ClearanceRequestService
├── dao
├── model       ← ApiResponse, HealthStatus, CurrentUser
└── util        ← JsonUtil, PasswordUtil, JwtUtil, EthiopianDate
```

## Libraries (PRD)

Versions live in `pom.xml` `<properties>` — bump there, not in each dependency.

| Library | Why it’s here |
| --- | --- |
| **Gson** | JSON for request/response bodies |
| **HikariCP** | Fast JDBC connection pool |
| **PostgreSQL JDBC** | Talks to Neon Postgres |
| **jBCrypt** | Password hashing through `PasswordUtil` |
| **java-jwt** (Auth0) | Create and verify JWTs |
| **OpenPDF** | PDF generation (tickets / receipts) |
| **ZXing** (`core` + `javase`) | QR / barcode encoding |
| **Jakarta Mail** + **Angus Mail** | Send email |
| **JUnit 5** | Tests (`test` scope) |

## Prerequisites

- JDK **17+**
- Apache Maven **3.9+** *(or use the included Maven Wrapper — no global Maven needed)*
- Neon Postgres with the tables from `db/schema.sql`
- (Optional) a local Tomcat 10.1 if you prefer deploying the WAR yourself

## Build the WAR

```bash
cd clearpath-api
./mvnw package
# or: mvn package
```

Artifact: `target/clearpath-api.war`

## Database pool

The API reads the Neon connection from the environment. Copy the names from `.env.example`. A Neon `postgresql://` URL is enough when it already contains the user and password. Do not commit a real password.

```bash
export CLEARPATH_DB_URL='postgresql://USER:PASSWORD@HOST-pooler.REGION.aws.neon.tech/neondb?sslmode=require'
export CLEARPATH_JWT_SECRET=replace-with-a-long-secret
```

If Neon is down, or a variable is missing, startup fails with a clear message. `CLEARPATH_JWT_SECRET` must be at least 16 characters. Use the pooled Neon host for the running API. The pool turns off server-side prepared statements for that host.

## Run locally (Tomcat 10.x via Cargo)

```bash
cd clearpath-api
./mvnw package cargo:run
# or: mvn package cargo:run
```

Then open:

[http://localhost:8080/api/health](http://localhost:8080/api/health)

Expected JSON:

```json
{"success":true,"data":{"status":"ok"}}
```

Stop with `Ctrl+C`.

## Deploy to an installed Tomcat 10.1

1. Build: `mvn package`
2. Copy `target/clearpath-api.war` into Tomcat’s `webapps/`
3. For `/api/health` at port 8080 **without** a context path prefix, either:
   - rename the WAR to `ROOT.war`, or
   - set the app context path to `/` in Tomcat
4. Start Tomcat and hit `http://localhost:8080/api/health`

## Quick check with curl

```bash
curl -s http://localhost:8080/api/health
curl -s -D - -H "Origin: http://localhost:3000" http://localhost:8080/api/health
curl -s -D - -X OPTIONS -H "Origin: http://localhost:3000" -H "Access-Control-Request-Method: POST" http://localhost:8080/api/auth/login
curl -s -D - -H "Origin: http://evil.example" http://localhost:8080/api/health
curl -s -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d "{}"
curl -s -c cookies.txt -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"universityId\":\"UGR/1001/16\",\"password\":\"Selam123!\"}"
curl -s -b cookies.txt http://localhost:8080/api/auth/me
curl -s -b cookies.txt http://localhost:8080/api/offices
curl -s -c staff.txt -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"universityId\":\"LIB/0001\",\"password\":\"Library123!\"}"
curl -s -b staff.txt http://localhost:8080/api/offices
curl -s -b cookies.txt http://localhost:8080/api/departments
curl -s -c admin.txt -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"universityId\":\"ADM/0001\",\"password\":\"Admin123!\"}"
curl -s -b admin.txt http://localhost:8080/api/admin/reports/summary
curl -s -b cookies.txt http://localhost:8080/api/admin/reports/summary
curl -s -b cookies.txt -c cookies.txt -X POST http://localhost:8080/api/auth/logout
curl -s -c cookies.txt -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"universityId\":\"UGR/1001/16\",\"password\":\"Selam123!\"}"
curl -s -b cookies.txt -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d "{\"type\":\"graduation\",\"academicYear\":\"2026\"}"
curl -s -b cookies.txt http://localhost:8080/api/requests/mine
curl -s -b cookies.txt http://localhost:8080/api/requests/1
```

`CorsFilter` runs first. It allows `http://localhost:3000` and `http://127.0.0.1:3000`, plus any origin listed in `CLEARPATH_WEB_ORIGIN`. It sends credentials so the cookie can go with the request, and answers a browser preflight with 200. A different origin returns 403. Filter order is CORS, then auth, then role.

`AuthFilter` blocks `/api/*` unless the login cookie is valid. Register, login, forgot-password, reset-password, health, `GET /api/verify/{code}`, and `GET /verify/*` stay public. A missing, bad, or expired token returns 401.

`RoleFilter` then checks the signed-in role. A student cannot call office, registrar, or admin APIs. The wrong role returns 403. Each role still reaches its own APIs. The service must still check office ownership later.

`POST /api/auth/register` creates a STUDENT and returns the public profile. It never returns the password hash.

`POST /api/auth/login` accepts a university ID or email plus password. On success it sets an HttpOnly cookie with a signed JWT. `GET /api/auth/me` returns id, name, role, department, and office. `POST /api/auth/logout` clears the cookie. A wrong password returns a generic error.

`POST /api/auth/change-password` is for any signed-in user. The body needs `currentPassword` and `newPassword`. The current password is checked with BCrypt, then a new hash is stored. A new password shorter than 8 characters is rejected. A wrong current password returns 400 and leaves the stored hash unchanged. After a successful change, the old password fails and the new one works.

`POST /api/auth/forgot-password` accepts a university ID or email and always answers `If that account exists, we sent a reset link.` The raw token is never stored. The database keeps only a SHA-256 hash, and the link expires after one hour. SMTP settings come from `CLEARPATH_SMTP_*` in `.env.example`. `POST /api/auth/reset-password` accepts that token and a new password of at least 8 characters, stores a BCrypt hash, and then the link stops working. An expired link returns `That reset link has expired. Request a new one.` A reused or unknown link returns `That reset link is not valid. Request a new one.`

The same auth, role, CORS, and request checks live in [`postman/ClearPath.postman_collection.json`](../postman/ClearPath.postman_collection.json). Import that collection and run the **Auth**, **Security**, **Roles**, **CORS**, **Requests**, **Notifications**, and **Reports** folders.

Success answers are `{ "success": true, "data": ... }`. Failures are `{ "success": false, "error": "plain message" }` with a real HTTP status.

`PasswordUtil` hashes with BCrypt before a password is stored, and checks the hash on login. It refuses a password shorter than 8 characters. The API never returns the password or the hash.

`GET /api/offices` lists the offices through the connection pool. It is for office staff and the department head. A student login returns 403.

`GET /api/admin/offices` lists offices for `ADMIN`. `POST /api/admin/offices` lets `ADMIN` add an office with a `name` and `type`, for example Finance and `FINANCE`. Registrar cannot be added as a parallel office. A new office is included on the next student request. Older requests keep the steps they already have.

`GET /api/office/queue` returns one page of clearance steps for the signed-in staff member's office. It defaults to `status=PENDING`, `page=1`, and `pageSize=20`. `status` can be `PENDING`, `APPROVED`, `REJECTED`, or `ALL`. `pageSize` can be 1 to 100. The optional `search` parameter matches a student's name or university ID. The reply is `items`, `total`, `page`, and `pageSize`. Department heads see only the Department steps for students in their own department. The seed data includes a pending request for `UGR/1001/16` to exercise this queue.

`GET /api/office/history?requestId=` starts from a queue row and returns that student's earlier `APPROVED` and `REJECTED` steps for the staff member's own office, including comments. Library staff do not see dormitory comments. A department head sees only students in their own department.

`GET /api/departments` lists the seed departments. It needs a login cookie.

`GET /api/admin/reports/summary` returns the admin report counts for `ADMIN` and `REGISTRAR`. Students, office staff, and department heads get `403`, and a missing session gets `401`. Every number comes from one SQL query, and the response is sent with `Cache-Control: no-store`.

- `total`: every submitted request. Drafts are left out, and cancelled requests appear only here.
- `pending`: active requests with no rejected office step.
- `rejected`: active requests with at least one rejected office step.
- `completed`: finished requests.
- `offices`: each office with its `id`, `name`, and `pending` count. Registrar counts the requests in `READY_FOR_REGISTRAR`.

Compare the numbers with [`db/report-check.sql`](../db/report-check.sql). `ReportDaoPostgresTest` runs that comparison on a real Postgres when `CLEARPATH_TEST_DB_URL` is set to a JDBC URL, along with `CLEARPATH_TEST_DB_USER` and `CLEARPATH_TEST_DB_PASSWORD`. CI runs it on every pull request.

`GET /api/admin/reports/summary.csv` downloads the same counts as a CSV file. `ADMIN` and `REGISTRAR` can download it. The file starts with a UTF-8 BOM and uses Windows line endings so Excel opens the columns. Students, office staff, and department heads get `403`.

`POST /api/requests` is for a signed-in student. The body is `type` (`semester-end`, `graduation`, or `withdrawal`) and `academicYear` (four digits, like `2026`). One call creates the request and one `PENDING` step for every office except Registrar. The default offices are Library, Dormitory, Cafeteria, and Department. The request is marked `SUBMITTED`, then `IN_PROGRESS`. Registrar is not a step yet. A second active request for the same student and academic year returns 409. If any insert fails, the whole transaction rolls back.

`EthiopianDate` converts a Gregorian date to the Ethiopian calendar. A certificate PDF should print the issue date with `EthiopianDate.formatCertificateDate`, for example `24 Tahsas 2019 E.C. (2 Jan 2027)`.

`GET /api/requests/mine` returns the signed-in student's requests, newest first, each with its office steps. `GET /api/requests/{id}` returns one request to the owner. A different student gets 404. Office staff can open a request that has a step for their office. The department head can open a request from their own department. The registrar can open any request. Each step includes office name, status, comment, reviewer name, and decided_at. Reviewer email, phone, and password hash are never returned.

`POST /api/requests/{id}/cancel` lets the owning student cancel while every office step is still `PENDING`. The request row stays and its status becomes `CANCELLED`. After one office approval the call returns 409 with `You can cancel only while every office step is still pending.` Another student gets 404.

`GET /api/office/steps?status=PENDING` lists up to 100 steps for the signed-in `OFFICE_STAFF` office, or for the `DEPARTMENT` steps belonging to a `DEPARTMENT_HEAD`'s own department. `status` defaults to `PENDING` and accepts `PENDING`, `APPROVED`, `REJECTED`, or `ALL`.

`POST /api/steps/{id}/approve` accepts an optional JSON `comment` (body may be omitted), sets the step to `APPROVED`, and records `reviewer_id`, `comment`, and `decided_at`. `ClearanceService` then reads every office step on that request in the same transaction. If any step is still pending, the request stays `IN_PROGRESS`. When the last office step is approved, the request becomes `READY_FOR_REGISTRAR`, which is the only status the registrar queue opens. If any step is still pending or rejected, the request stays `IN_PROGRESS`. `POST /api/steps/{id}/reject` requires a non-empty `reason` (or `comment`, max 500 chars) and returns `400` without modifying the step when missing or blank. Cross-office and cross-department calls return `403`, and already-decided steps or inactive requests return `409`. Each approve or reject also writes a `STEP_APPROVED` or `STEP_REJECTED` row to `audit_log` via `AuditLogDao` inside the same transaction so rollbacks never leave orphan audit rows.

`POST /api/steps/{id}/recheck` lets the owning `STUDENT` return a single `REJECTED` step on an active request back to `PENDING` (clearing `reviewer_id`, `comment`, and `decided_at` and writing `RECHECK_REQUESTED` to `audit_log` via `AuditLogDao` in the same transaction) without resetting other offices. If the request had been `READY_FOR_REGISTRAR`, `ClearanceService` moves it back to `IN_PROGRESS` in that same transaction. Another student or non-student role gets `403`, non-`REJECTED` steps or inactive requests return `409`, and missing sessions return `401`.

Every approve, reject, re-check, and final approval (`POST /api/requests/{id}/finalize`) runs through `DecisionTransaction`. The status change and its `audit_log` row commit together or roll back together. Final approval writes `REQUEST_FINALIZED`. See the [audit log notes](../db/README.md#audit-log) for each action.

Final approval also writes one `certificates` row and one PDF. The verification code looks like `CP-2026-AB12CD` and is unique. The PDF names the student, university ID, request type, and the issue date in both calendars, for example `24 Tahsas 2019 E.C. (2 Jan 2027)`. A ZXing QR code on the page points at `{CLEARPATH_WEB_ORIGIN}/verify/{code}`. The row stores `file_path` as `certificates/{code}.pdf`, plus `issued_by` and `issued_at`. The file itself is written under `CLEARPATH_CERT_DIR`, or under the system temp directory when that variable is unset. If the PDF cannot be written, the certificate row rolls back with the rest of the transaction.

`GET /api/requests/{id}` includes `verificationCode` after the request is completed. `GET /api/certificates/{id}/pdf` sends that PDF. `{id}` is the clearance request id. The owning student and the registrar can download it. Another student gets 404. Office staff, the department head, and the admin get 403. A request that is not completed has no PDF. If the certificate row is present and the PDF file is missing, the download writes the PDF again from the stored certificate details.

`GET /api/verify/{code}` is public. A real code returns `valid: true`, the student name, and the issue date. A missing, malformed, or near-miss code returns `valid: false` with no name and no date. The check looks up the exact code only.

When a step is approved, rejected, or sent back for a re-check, and when the registrar finalizes the request, the API inserts one unread notification for that student in the same transaction as the decision. A reject message includes the reason. `GET /api/notifications` returns the signed-in user's newest messages and `unreadCount`. `POST /api/notifications/{id}/read` marks one of that user's notifications as read. Another user gets 404 for someone else's notification.

After a reject or a final approval, the API also emails the student with Jakarta Mail when SMTP is configured. The reject mail includes the reason. SMTP settings come from `CLEARPATH_SMTP_*` in `.env.example`. If email fails or SMTP is down, the decision stays saved and the API logs a warning. The approval or rejection is not rolled back.

`GET /api/admin/users`, `POST /api/admin/users`, `PUT /api/admin/users/{id}`, `POST /api/admin/users/{id}/disable`, and `POST /api/admin/users/{id}/enable` are for `ADMIN`. Create and edit can set role, department, and office. Library staff must be tied to the Library office. Disable sets `active` to false, and that user cannot log in. Enable sets `active` to true again. The last active admin cannot be disabled or moved off the admin role. Responses never include the password hash. A non-admin gets `403`.
