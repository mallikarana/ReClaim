# ReClaim – Final Changes (implementation notes)

Implements the "Final Changes & UI Improvement Specification". Same stack and architecture:
Java Servlets, JSP/JSTL, JDBC, MariaDB, plain JavaScript and CSS. No working feature was removed.

## 1. What was already there (inspected first)

| Feature in the spec | Before | Now |
|---|---|---|
| Admin role check (`/admin` → 403 for users) | AuthFilter + AdminServlet (there is no separate `AdminFilter` class; AuthFilter does this job) | Unchanged, still enforced on the server |
| Notifications table / bell / polling | Not implemented (listed as "Planned" in the Team Guide) | Implemented (section 4) |
| Background ExecutorService for matching | Not implemented (matching runs on demand when a page opens) | Added for match notifications; on-demand matching unchanged |

## 2. Separate Admin and User interfaces (Change 1)

* `common/header.jspf` chooses the layout **on the server** from the logged-in user's role:
  * **User:** Dashboard · Report Lost · Report Found · Browse · My Reports · Matches · Claims · 🔔 · Profile · Logout. No Admin link.
  * **Admin:** the same white top navigation bar and design as users (see section 9), with only the administrator
    sections: Admin Dashboard, Custody Management, Claims Management, Reports Management, User Management, Audit Log,
    then the bell, admin profile and Logout.
* After login, admins go to `/admin`; `/dashboard` and `/` also send admins to `/admin`.
* The old admin tab bar (`admin/nav.jspf`) was replaced by the administrator links in the top navigation.
* Security unchanged: AuthFilter returns **403** for any `/admin…` URL opened by a non-admin, and AdminServlet checks again.

## 3. Report forms and sticky bar (Changes 2 and 3)

* The "I lost something / I found something" cards were removed. The type now comes from the page
  (hidden field), and the server still validates it. All fields and validation are unchanged.
* Report Lost: red accent, button "Submit lost report". Report Found: green accent, "Submit found report".
* Pages restored by the browser's Back button are reset, so half-filled data is not carried over.
* Sticky action bar: solid card with border and shadow, `scroll-padding-bottom` so focused fields are never
  hidden under it, the "Publish as incomplete" hint moved above it, and on phones / short screens it is no
  longer sticky (stacked at the end of the form).

## 4. Notifications (Change 4)

**Database** – `database/migrations/003_notifications.sql` adds one table, `notifications`
(user_id, type, title, message, link, ref_entity, ref_id, dedup_key, is_read, created_at, read_at).

**Events**

| Event | Recipient | Created in |
|---|---|---|
| New potential match | Both reporters of the pair | `NotificationService.checkMatchesInBackground` (ExecutorService, after a report is submitted, completed or re-opened) |
| Claim submitted | All active administrators | `ClaimService.submit` |
| Claim withdrawn | All active administrators | `ClaimService.withdraw` |
| Claim approved / rejected (incl. auto-rejected, overrides) | Claimant | `AdminService.decideClaim` (same transaction) |
| Report status update (office received the item, handover not confirmed, resolved, closed, re-opened) | Report owner | `AdminService` (same transaction) |

No email notifications (optional in the spec).

**Duplicates** – a UNIQUE key on `(user_id, dedup_key)` with `INSERT IGNORE`; e.g. one match pair is notified
once however often matching runs. Polling only reads – it never creates notifications.

**Endpoints** (`NotificationServlet`, all for the session's user only; every SQL statement filters on `user_id`):

| Method | URL | Purpose |
|---|---|---|
| GET | `/notifications` | History page (`?filter=unread`) |
| GET | `/notifications/poll` | JSON: unread count + 6 latest (used by the bell every 30 s). Returns 401, not a redirect, when logged out |
| GET | `/notifications/open?id=N` | Marks N read and opens its report / claim (404 if N is not yours) |
| POST | `/notifications/read` | Mark one as read (CSRF token required) |
| POST | `/notifications/read-all` | Mark all as read (CSRF token required) |

**Front end** (`app.js`) – bell badge from the server on first paint, then AJAX polling every 30 seconds
(paused while the tab is hidden). New notifications that arrive while you are on a page appear as a pop-up
with a "View" link (live report-status updates without refreshing). Only the id of the last notification
already shown is kept in `sessionStorage`; the notifications themselves always come from MariaDB.

Notifications are best-effort: if saving one fails (for example the migration was not run yet) the error is
logged and the action itself (claim decision, report, ...) still completes.

## 5. UI consistency (Change 5)

Same colours everywhere: LOST red, FOUND green, PENDING amber, APPROVED green, REJECTED red. Table headers,
row hover, aligned cells, consistent empty states, the navbar no longer overlaps the logo on laptop widths.

## 6. New / changed files

New: `database/migrations/003_notifications.sql`, `model/Notification.java`, `model/NotificationType.java`,
`dao/NotificationDAO.java`, `service/NotificationService.java`, `controller/NotificationServlet.java`,
`views/notifications.jsp`, `views/common/bell.jspf`, tests `NotificationRulesTest`, `NotificationJsonTest`,
`docs/screenshots/*`.

Changed: `header.jspf`, `footer.jspf`, `items/report.jsp`, all `admin/*.jsp` (tab bar removed), `icon.tag`,
`style.css`, `app.js`, `AuthFilter`, `LoginServlet`, `HomeServlet`, `DashboardServlet`, `ReportItemServlet`,
`ItemStatusServlet`, `AdminService`, `ClaimService`, `UserDAO`, `AppContextListener`, `README.md`.
Removed: `admin/nav.jspf`.

## 7. Setup after updating

1. `scripts\stop.cmd` (if running), take a database backup.
2. `scripts\setup-database.cmd` – applies `003_notifications.sql` (safe to re-run, nothing is dropped).
3. `scripts\build.cmd` then `scripts\run.cmd`, open http://localhost:8080/reclaim/

## 8. Test results

Verified while preparing this version (without a MariaDB server, which was not available in that environment):

* All Java sources compile (javac 21, Jakarta Servlet 6 / Tomcat 10.1 jars).
* All 24 JSPs and the tag files compile with Tomcat's Jasper (0 errors).
* 76 unit tests pass (70 existing + 6 new for notification links, texts, duplicate keys and JSON escaping).
* The real JSPs, CSS and JavaScript were rendered in Tomcat + Chrome with sample data (no database) to
  produce `docs/screenshots` – desktop and phone, user and admin, bell dropdown, notifications page, live pop-up.

**Still to run on your machine with the database** (spec section 8) – suggested quick script:

1. Log in as a user → user navbar with bell, no Admin link. Open `/reclaim/admin` → 403 page.
2. Log in as admin → lands on the Admin Dashboard; every admin link in the top bar opens and is highlighted.
3. Report Lost and Report Found → no Lost/Found cards; submit each; the item page shows the right type.
4. As user B, report a Found item matching user A's Lost item → within 30 s A's bell count increases and a pop-up appears; B gets one too. Submit/edit again → no duplicate.
5. As A, claim the found item → admin bell shows "New claim to verify".
6. Admin confirms custody (finder notified) and approves the claim → A gets "Claim approved", finder gets "Your report is resolved". Try a reject on another claim → "Claim rejected".
7. Mark one as read, then Mark all as read; log out and in → history still there.
8. As user B, open `/reclaim/notifications/open?id=<A's id>` → 404.
9. Regression: register, login, browse/search, matches page, custody, moderation, user management, audit log.

## 9. Second round – one visual identity for users and administrators

(From "ReClaim – Admin Interface & UI Improvements". UI only: no Java, database or route changes.)

* **Sidebar removed.** Administrators use the same white top navigation bar as users (`common/header.jspf`),
  with an "Admin" tag beside the logo and only the six administrator sections, the bell (unread count, dropdown,
  polling unchanged), the admin profile and Logout. No Report Lost / Report Found / Browse for admins.
  On laptop widths the bar shows short names (Dashboard, Custody, Claims, Reports, Users, Audit Log; full names
  as tooltips); below 1080 px the links collapse into the same menu as for users, with full names.
* **Same design everywhere.** The admin-only console styles and sidebar script were deleted; admin pages now use
  the shared background, cards, tables, buttons, forms and footer. `footer.jspf` has a single layout again.
* **Claim details** (`admin/claim.jsp`): three full-width cards, one per row – Level 1 found item (with status and
  linked lost report), Level 2 private identifying information, Level 3 physical verification (evidence, reason,
  approve / reject). Form fields, validation and the decision workflow are unchanged.
* **Report Lost / Report Found** (`items/report.jsp`): the form now uses the full content width like Browse;
  the sticky action bar is inside the form, so it matches the new width. Fields, validation and red/green accents unchanged.
* Access control unchanged: AuthFilter and AdminServlet still return 403 for regular users on `/admin…`.

**Checked:** Java compiles, all 24 JSPs compile (Jasper, 0 errors), 76/76 unit tests pass; pages rendered at
1920, 1440, 1280, 1100, 1024, 768 and 390 px with no horizontal overflow (screenshots `docs/screenshots/v2_*`).
No migration needed for this round.
