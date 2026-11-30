# ReClaim: Phase III optional improvements

These are suggestions only. Apart from item 1, which was approved and built during the final
review, none of them is implemented, and none should be built without the product owner's approval.
The required Phase III features are already complete.

---

## 1. Lock the found report while a claim decision is saved (done)

| | |
|---|---|
| **Problem addressed** | `AdminService.decideClaim` read the found report outside the transaction. If two administrators approved two different claims on the same item at the same moment, both could pass the checks before either committed. |
| **Benefit** | At most one approved claim per item, even under simultaneous use. |
| **What was built** | Every admin decision on an item first locks its row (`ItemDAO.lockAndFind`, `SELECT ... FOR UPDATE`), then the claim row, and re-checks against what is committed. A new claim is inserted only while the item is still open, in one statement that waits for a decision in progress (`ClaimDAO.create`). |
| **Files / modules affected** | `ItemDAO`, `ClaimDAO`, `AdminService` (`decideClaim`, `confirmCustody`, `rejectDeclaration`, `moderateReport`), `ClaimService.submit`. |
| **Security implications** | Improves data integrity; no new exposure. |
| **Status** | **Implemented.** Tested with two administrator sessions approving different claims on the same item at once (one held-lock test and 15 simultaneous rounds). |

## 2. Location matching for "specify" places

| | |
|---|---|
| **Problem addressed** | Two reports at "Hostel – Ganga Hostel" and "Hostel – Yamuna Hostel" get the full 25 location points, because matching compares only the place, not the specified name. |
| **Benefit** | Slightly more accurate scores for hostels, auditoriums, parking areas and "other" places. |
| **Complexity** | Medium: needs an agreed rule (e.g. full points only when the specified names share a word) and new tests. |
| **Files / modules affected** | `MatchScorer.locationScore`, `MatchScorerTest`, the matching table in `DEVELOPER_GUIDE.md` and the report. |
| **Security implications** | None. |
| **Recommendation** | **Deferred.** The approved instruction was not to change the location rule in Phase III. |

## 3. "Office visit arranged" step for claims

| | |
|---|---|
| **Problem addressed** | A pending claim cannot show whether the claimant has been contacted or has visited the office. |
| **Benefit** | Clearer progress for claimants and administrators. |
| **Complexity** | Low to medium: one extra status (or a date column) plus admin buttons and labels. |
| **Files / modules affected** | `ClaimStatus`, `claims` table (migration), `AdminService`, `admin/claim.jsp`, `claims.jsp`. |
| **Security implications** | None if set by administrators only. |
| **Recommendation** | **Deferred.** The approved status model is Pending / Approved / Rejected / Withdrawn. Adding a state needs approval first. |

## 4. Email notifications

| | |
|---|---|
| **Problem addressed** | Finders, claimants and owners must open ReClaim to see a match, a custody confirmation or a claim decision. |
| **Benefit** | Faster returns; fewer forgotten handovers. |
| **Complexity** | Medium: Jakarta Mail plus a college SMTP account, configuration and failure handling. |
| **Files / modules affected** | New `NotificationService`, `AdminService`, `ItemService`, configuration file. |
| **Security implications** | SMTP credentials must stay out of Git; emails must never include private identifying details. |
| **Recommendation** | **Deferred** (needs an external mail service). |

## 5. Evidence uploads by administrators

| | |
|---|---|
| **Problem addressed** | The administrator records the evidence checked as text only. |
| **Benefit** | A scanned bill or receipt can be kept with the decision. |
| **Complexity** | Medium: upload storage outside the web root, admin-only download servlet, size and type checks. |
| **Files / modules affected** | New `EvidenceStorageService` and servlet, `claims` table or a new table, `admin/claim.jsp`. |
| **Security implications** | High: personal documents. Must be stored outside `webapps`, served only to administrators, never through `/uploads/*`. |
| **Recommendation** | **Deferred.** Text notes are sufficient and avoid storing personal documents. |

## 6. Admin role management in the website

| | |
|---|---|
| **Problem addressed** | Administrators are created only with `scripts\make-admin.cmd` on the server. |
| **Benefit** | The office can appoint or remove administrators without the command line. |
| **Complexity** | Low: a button on the Users page and an audit entry. |
| **Files / modules affected** | `UserDAO`, `AdminService`, `admin/users.jsp`. |
| **Security implications** | Raises the impact of a stolen admin session; would need a confirmation step and protection of the last administrator. |
| **Recommendation** | **Deferred.** The script is safer for a demonstration system. |

## 7. Pagination for Browse and admin lists

| | |
|---|---|
| **Problem addressed** | Browse and the admin report list show the newest 100 reports; claims and audit lists show 200. |
| **Benefit** | Usable with real campus volumes. |
| **Complexity** | Low to medium: `LIMIT ? OFFSET ?` and page links. |
| **Files / modules affected** | `ItemDAO.search`, `ClaimDAO`, `AuditDAO`, list JSPs. |
| **Security implications** | None. |
| **Recommendation** | **Deferred** (demo data is small). |

## 8. Automated workflow tests in the Maven build

| | |
|---|---|
| **Problem addressed** | The end-to-end workflow checks (81 checks) were run with a separate script against a disposable copy, not inside `mvn test`. |
| **Benefit** | Regressions in servlets and JSPs would be caught by every build. |
| **Complexity** | Medium to high: needs a test database and an embedded or started Tomcat. |
| **Files / modules affected** | `pom.xml`, new `src/test` integration tests, test database scripts. |
| **Security implications** | Test credentials must stay out of Git. |
| **Recommendation** | **Deferred.** The unit tests (66) cover the business rules. |

## 9. Password reset by email

| | |
|---|---|
| **Problem addressed** | A user who forgets their password needs an administrator's help. |
| **Benefit** | Self-service recovery. |
| **Complexity** | Medium: depends on item 4 (email), plus single-use expiring tokens. |
| **Files / modules affected** | New reset servlet and table, `UserService`, login page. |
| **Security implications** | Tokens must be random, hashed, single-use and short-lived. |
| **Recommendation** | **Deferred.** |
