# ReClaim: Campus Lost & Found

A Java web application that helps students and staff of **Graphic Era University** recover lost
belongings. Users report lost or found items, browse all reports and get **automatically scored
matches** between lost and found reports.

MCA Major Project · Team Vision: Kartik Maithani (lead), Mallika Rana, Dev Parashar

**Stack:** Java · JSP · Jakarta Servlets · JSTL · JDBC · MySQL · Apache Tomcat 10.1 · MVC · JavaBeans · Maven

## Features (current milestone)
| Module | What works |
|---|---|
| 1. Authentication | Registration with validation, login/logout, session-based access control, profile editing, password change, "remember my email" cookie |
| 2. Reporting | Report LOST or FOUND items (category, colour, location, date, description, optional photo), My Reports, status tracking |
| 3. Browse + Matching | Keyword search and filters, rule-based matching with a score out of 100 and a per-attribute breakdown |

Security: salted PBKDF2 password hashing, prepared statements only, CSRF tokens on every form,
session-fixation protection, output escaping, photo type checked from file content, least-privilege DB user.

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

## Suggested demo flow (about 5 minutes)
1. **Register** a new student account (show a validation error first, e.g. mismatched passwords).
2. **Log in** and land on the dashboard.
3. **Report Lost**: "Samsung phone", Mobile Phone, Black, Library, yesterday,
   "Black Samsung Galaxy phone with a transparent cover".
4. You're taken to the report page: it shows a **~100% match** with the phone Dev found, with the
   score breakdown for category, colour, location, date and description.
5. **Report Found**: "HP laptop charger", category *Laptop / Tablet*, Grey, Academic Block, today.
   It matches the charger Mallika lost.
6. Show **My Reports** (match counts, status buttons), **Browse** (filters and search) and **Matches**.
7. Show the rows in the database from the command prompt (Team Guide, Part 15): passwords are stored only as hashes.
8. **Log out**, try opening `/dashboard` (you're redirected to login), then **log in** again.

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
