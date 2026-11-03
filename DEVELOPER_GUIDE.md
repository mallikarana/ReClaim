# ReClaim — project guide

## Purpose
ReClaim is the campus Lost & Found web application for **Graphic Era University**, built as an
MCA major project (Team Vision: Kartik Maithani, Mallika Rana, Dev Parashar).
The source of truth for the scope is the proposal in `docs/ReClaim_New.pdf`.
Students and staff register, report lost or found items, browse reports and get
automatically scored matches between LOST and FOUND reports.

The project is also an academic deliverable: the team must be able to explain every layer to
faculty. Prefer simple, explicit, well-commented code over clever abstractions.

## Stack (fixed by the proposal: do not replace)
- Java 17+ (compiled with `--release 17`; developed on JDK 21)
- Jakarta Servlet 6.0 + JSP 3.1 + JSTL 3.0 (**`jakarta.*` only, never `javax.servlet`**)
- Apache Tomcat **10.1** (portable copy in `.tools/`, git-ignored)
- JDBC with MySQL Connector/J 8.4 against MariaDB 10.4: programs from XAMPP, independent instance on port 3400 in `.tools/mariadb-3400`
- Maven (WAR packaging), JUnit 5
- Plain HTML/CSS/JS, no CSS framework or CDN, so the app works offline

No Spring, React, Node, Hibernate or other frameworks.

## Architecture (MVC, from the proposal)
```
JSP views (WEB-INF/views) + tag files (WEB-INF/tags) + assets (CSS/JS)
        ↓  forward / redirect
Servlet controllers  (com.reclaim.controller)       ← filters: SecurityHeaders → Auth → CSRF
        ↓
Services / business logic (com.reclaim.service)    ← MatchScorer = matching algorithm
        ↓
DAOs, JDBC + PreparedStatement (com.reclaim.dao)
        ↓
MySQL  (database/schema.sql)
JavaBeans / enums: com.reclaim.model
```

| Package | Contents |
|---|---|
| `model` | JavaBeans `User`, `Item`, `Match`, `ItemFilter`; enums `ItemType`, `ItemStatus`, `Category`, `Colour`, `CampusLocation`, `UserType` |
| `dao` | `DBConnection` (reads `db.properties` / env vars), `UserDAO`, `ItemDAO` |
| `service` | `UserService`, `ItemService`, `ImageStorageService`, `MatchingService`, `MatchScorer` |
| `controller` | One servlet per use case (`@WebServlet`) |
| `filter` | `SecurityHeadersFilter`, `AuthFilter`, `CsrfFilter` (order is set in `web.xml`) |
| `listener` | `AppContextListener`: DB check at startup, dropdown lists, JDBC driver cleanup |
| `util` | `PasswordUtil` (PBKDF2), `ValidationUtil`, `TextSimilarity`, `DateUtil`, `WebUtil` |
| `exception` | `ValidationException` (field → message map), `DataAccessException` (wraps SQLException) |

### URL map (context path `/reclaim`)
`/` landing · `/register` · `/login` · `/logout` (POST) · `/dashboard` · `/profile` ·
`/report?type=lost|found` · `/items` (browse/search) · `/item?id=` · `/item/status` (POST) ·
`/my-reports` · `/matches` · `/uploads/{file}` (photos)

### Matching algorithm (`MatchScorer`)
Deterministic, rule-based, out of 100. The weights are public constants and covered by unit tests.

| Attribute | Max | Rule |
|---|---|---|
| Category | 25 | same category |
| Location | 25 | same campus zone = 25; otherwise location details share a keyword = 10 |
| Colour | 20 | same = 20; same shade family (grey/silver, gold/yellow, red/pink, brown/beige) = 10; multicolour/unsure = 5 |
| Date | 15 | found − lost: ≤1 day 15, ≤3 12, ≤7 9, ≤14 6, ≤30 3; found >1 day before lost = 0 |
| Description | 15 | 15 × overlap coefficient of keywords (title + description, stop words removed) |

Pairs scoring ≥ 40 are potential matches (High ≥ 75, Medium ≥ 55, Low ≥ 40). Matches are computed
**on demand** from OPEN reports (no `matches` table), so they are never stale. Same-user pairs are skipped.

## Conventions
- All SQL lives in DAOs and always uses `PreparedStatement`. No SQL or business logic in JSPs.
- DAOs wrap `SQLException` in `DataAccessException`; web.xml maps it to a friendly error page.
- Services validate input and throw `ValidationException`. Controllers catch it, set
  `errors` + `form` request attributes and re-render the form.
- Post/Redirect/Get after every successful POST; one-time messages via `WebUtil.flash(...)`.
- JSPs live under `WEB-INF/views` and are reached only through controllers (`WebUtil.render`).
- **Escape all user data in JSPs**: `<c:out>` in body text, `${fn:escapeXml(..)}` in attributes.
- Every POST form includes `<ui:csrf/>`. Logout is POST only.
- Enum values are stored in the DB as their constant name (`MOBILE_PHONE`); labels come from the enum.
- The session holds the `User` bean (`authUser`) with `passwordHash` nulled.
- Passwords: PBKDF2-HMAC-SHA256, 120k iterations, per-user salt (`PasswordUtil`).
- Photos: max 5 MB, type detected from magic bytes, stored as UUID names outside the webapp
  (default `<tomcat>/reclaim-uploads`, configurable with the `reclaim.uploadDir` context-param).
- Don't add `trim-directive-whitespaces` to web.xml: it strips the spaces between EL expressions.
- The `*.jspf` pattern must stay in the JSP property group, or the fragments are read as ISO-8859-1.

## Build / run
Helper scripts are in `scripts/` (Windows `.cmd`); paths are set in `scripts/config.cmd`.
- `scripts\setup-database.cmd [sample]`: create schema, apply `database/migrations/*.sql` in name order (+ demo data)
- `scripts\make-admin.cmd email`: give an existing account the ADMIN role (no default admin password exists)
- `scripts\build.cmd`: `mvn clean package` (runs the unit tests) → `target/reclaim.war`
- `scripts\run.cmd`: start the port 3400 database if needed, prove it is this project's instance (login + exact data directory), check its tables and the app account, build, deploy, start Tomcat, wait for the app → http://localhost:8080/reclaim/
- `scripts\stop.cmd`: stop Tomcat, then shut the database down gracefully; success is reported only after the process has exited and the log records a clean shutdown
- The scripts decide from processes and logins, not from `netstat`: Windows can show a port as LISTENING after the server exits, or not at all while it runs.
- Never start `mysqld.exe` directly with `start`, hidden, or from XAMPP Control Panel: without valid standard handles, MariaDB writes its log lines into table files (reproduced on test copies). Only the launch line in `run.cmd` is tested.
- Never start MySQL on `C:\xampp\mysql\data`; it is damaged and kept untouched. Setup and restore steps: `docs/ReClaim_Team_Guide.md`, Part 13.
- Maven is not on PATH on the dev machine; IntelliJ's bundled Maven is used
  (`C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2023.3.2\plugins\maven\lib\maven3\bin\mvn.cmd`).
- DB credentials: `src/main/resources/db.properties` (git-ignored; copy `db.properties.example`).
  The app connects as the least-privilege `reclaim_app` user (`database/create_app_user.sql`), never as root.
- Admin login: `.tools/mariadb-3400/admin.cnf` (git-ignored, private), read by the scripts with `--defaults-file`. Passwords never go in scripts.
- In sandboxed shells, Tomcat needs `CATALINA_OPTS=-Djdk.net.unixdomain.tmpdir=<tomcat>\temp`
  (already set in `scripts/config.cmd`). Otherwise the NIO connector fails with "Unable to establish loopback connection".

## Current milestone (Phase III, November 2026)
Done and tested end to end (unit tests + workflow tests on a disposable copy):
1. **Module 1 Authentication**: register, login, logout, sessions, profile, password change; deactivated accounts are logged out and blocked
2. **Module 2 Reporting**: grouped campus locations (`CampusLocation.Group`, "specify" detail in `items.location_specified`;
   old zones kept as legacy constants), incident time range (`incident_start_time/end_time`, both or neither),
   description ≥ 10 characters after trimming (`ValidationUtil.checkDescription`)
3. **Module 3 Browse + Matching**: base score unchanged; time bonus (+6 overlap or gap ≤ 2 h, +3 same day) only when base ≥ 40;
   displayed score capped at 100, ranking by uncapped score then newest report (`MatchScorer.timeBonus`, `Match`)
4. **Custody**: Found reports may be published incomplete (minimum: name, category, colour, location, date; `is_complete = 0`;
   no description = no matching); finder declaration (`finder_handover`, recipient, date, time) is separate from the
   administrator's record (`custody_status`, `custody_verified_by/at`, `custody_note`). Only `AdminService` sets RECEIVED
5. **Claims** (`claims` table, statuses PENDING/APPROVED/REJECTED/WITHDRAWN): the administrator decides after checking evidence at
   the office; approving needs custody RECEIVED, resolves the found report (and the claimant's linked lost report) and rejects
   the other pending claims in one transaction
6. **Admin module** (`/admin/*`, `AdminServlet`, `AdminService`): role checked in `AuthFilter` on every request and again in the servlet;
   every change writes `audit_log` in the same transaction

Private data rules: `item_private_details` and `claims.private_details` are read only by `ItemDAO.findPrivateDetails`
and `ClaimDAO.findByIdForAdmin`, which only the admin module calls. Public queries never select them.
After a failed claim submit, the typed text is kept in the claimant's own session (`claimDraft`) and shown once, to them only.

Concurrency: every admin decision on an item locks that item's row first (`ItemDAO.lockAndFind`, `SELECT ... FOR UPDATE`),
then the claim row, and re-checks inside the transaction, so two administrators can never approve two claims on one item.

Filters decide by `WebUtil.appPath(request)` (servlet path + path info), never by the raw request URI: Tomcat serves
`/assets/../items` and `/assets/..;/items` as `/items`, so a raw-URI check could skip login and CSRF checks.

Static files: `app.js` and `style.css` are linked with `?v=` + a fingerprint of their contents (`assetVersion`,
set in `AppContextListener`) and served with `Cache-Control: no-cache`, so browsers never run an old script
against new pages. Forms must be valid as the server sends them: fields that are hidden for the current
report type are rendered `disabled` in the JSP, not only by `app.js`. Browse and admin filters show only the
grouped GEU locations (`<ui:locationOptions filter="${true}"/>`); older zones remain valid for stored reports.

Database changes are in `database/migrations/002_phase3.sql` (add-only, repeatable, MariaDB syntax).
Optional ideas not built are listed in `docs/Phase_III_Improvement_Recommendations.md`; don't build them without approval.

## Constraints
- Never commit secrets (`db.properties` is git-ignored). Demo password `Demo@2026` is only for sample data.
- Don't change the architecture or stack without discussing it with the product owner first.
- Work only inside `D:\ReClaim`.
