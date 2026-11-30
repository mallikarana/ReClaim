# ReClaim: Campus Lost & Found

A Java web application that helps students and staff of **Graphic Era University** recover lost
belongings. Users report lost or found items, browse all reports and get **automatically scored
matches** between lost and found reports. Found items are handed in to the college Lost & Found /
Administration office, which confirms custody and returns each item to its verified owner.

MCA Major Project · Team Vision: Kartik Maithani (lead), Mallika Rana, Dev Parashar

**Stack:** Java · JSP · Jakarta Servlets · JSTL · JDBC · MySQL · Apache Tomcat 10.1 · MVC · JavaBeans · Maven

## Features
| Module | What works |
|---|---|
| 1. Authentication | Registration with validation, login/logout, session-based access control, profile editing, password change, "remember my email" cookie, deactivated accounts blocked |
| 2. Reporting | LOST and FOUND reports: grouped GEU campus locations (with "specify" detail), incident date and optional time range, description of at least 10 characters, optional photo, My Reports, status tracking |
| 3. Browse + Matching | Keyword search and filters; rule-based matching with a score out of 100, a per-attribute breakdown and a separate time bonus |
| 4. Official custody | Found reports can be published incomplete and completed later; the finder declares the handover; only an administrator confirms physical receipt. A public notice stays until then |
| 5. Claims | Claimants explain and give private identifying details; ownership is verified at the office and decided by an administrator only |
| 6. Admin module | Administrator navigation in the shared top bar (same design as users): dashboard, custody verification, claim decisions with evidence, report moderation, account activation, audit log |
| 7. Notifications | Bell with unread count, dropdown and history page; stored in MariaDB; mark as read / mark all as read; AJAX polling every 30 s with live pop-ups; background match checks on an ExecutorService |

Ownership is checked at three levels: public matching (level 1), private identifying details that only
administrators can see (level 2), and physical verification of evidence at the office (level 3).

Security: salted PBKDF2 password hashing, prepared statements only, CSRF tokens on every form,
session-fixation protection, output escaping, photo type checked from file content, least-privilege DB user,
server-side role checks on every admin request, transactions with an audit row for every admin action.

## Architecture
```
Browser ──► Filters (security headers → login check → CSRF)
        ──► Servlet controllers ──► Services (business rules, MatchScorer)
        ──► DAOs (JDBC, PreparedStatement) ──► MySQL
JSP views + JSTL + tag files render JavaBeans passed by the controllers.
```
See [DEVELOPER_GUIDE.md](DEVELOPER_GUIDE.md) for the package layout, conventions and the matching rules.

## Prerequisites
- JDK 17 or newer
- MariaDB 10.4 programs (from XAMPP), used with an independent database instance on port 3400
- Apache Tomcat 10.1 (the scripts expect a portable copy in `.tools/apache-tomcat-10.1.60`)
- Maven 3.9 (standalone or IntelliJ's bundled copy)

## Setup (first time)
Follow **Part 13 of [docs/ReClaim_Team_Guide.md](docs/ReClaim_Team_Guide.md)**. It creates the database instance in
`.tools/mariadb-3400`, the schema, the restricted application account and your local `db.properties`.

`scripts\setup-database.cmd` creates the schema and then applies every migration in `database/migrations`
(safe to re-run; take a backup first on a database with real data).

**Upgrading an existing database for the final changes:** run `scripts\setup-database.cmd` again (it applies the
new `database/migrations/003_notifications.sql`, which only adds the `notifications` table). Existing data and
accounts are untouched. See [docs/FINAL_CHANGES.md](docs/FINAL_CHANGES.md).

**Administrator:** there is no built-in admin account or default password. Register normally on the
website with a strong password, then run `scripts\make-admin.cmd your.email@example.com` once.

Do not start XAMPP's MySQL or Tomcat for ReClaim. Never share the `.tools` folder or `db.properties`;
to share the project, use `git archive --format=zip -o ..\ReClaim-share.zip HEAD`.

## Run
```bash
scripts\run.cmd
```
Then open **http://localhost:8080/reclaim/**. Stop Tomcat and the database with `scripts\stop.cmd`.

Run the unit tests only:
```bash
scripts\build.cmd
```

## Demo accounts (sample data)
Password for all: `Demo@2026`
- `dev.demo@example.com`: has a 97% match (lost wallet ↔ wallet found by Security)
- `mallika.demo@example.com`
- `security.demo@example.com`

## Demonstration
The step-by-step final demonstration is in [docs/Final_Demo_Script.md](docs/Final_Demo_Script.md).

Existing sample reports keep their original campus zones (for example "Library"); new reports use the
grouped GEU locations, so build demo matches from new reports as the script describes.

## Project structure
```
database/            schema.sql, create_app_user.sql, sample_data.sql
scripts/             build / run / stop / setup-database helpers (Windows)
src/main/java/com/reclaim/
  controller/  service/  dao/  model/  filter/  listener/  util/  exception/
src/main/webapp/
  WEB-INF/web.xml  WEB-INF/views/*.jsp  WEB-INF/tags/*.tag
  assets/css  assets/js  assets/img
src/test/java/       JUnit 5 tests (matching, text similarity, passwords, validation, image detection)
```
