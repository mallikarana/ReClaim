# ReClaim: final startup and demonstration guide

This guide assumes you have just switched on (or restarted) the laptop and nothing is running.
Follow the parts in order. Every command below is typed exactly as shown.

---

## A. Before starting

### What ReClaim needs, and what it must NOT use

ReClaim needs exactly two things running, and the start script starts both for you:

| Program | What it is | Port | Who starts it |
|---|---|---|---|
| **ReClaim database** | Our own, independent MariaDB instance, stored in `D:\ReClaim\.tools\mariadb-3400` | **3400** | `scripts\run.cmd` |
| **Tomcat** | The web server that runs the ReClaim website, stored in `D:\ReClaim\.tools\apache-tomcat-10.1.60` | **8080** (website), 8005 (Tomcat's own stop signal) | `scripts\run.cmd` |

**Do not start anything in XAMPP.**

- **XAMPP MySQL must stay stopped.** XAMPP's own MySQL (port 3306, data in `C:\xampp\mysql\data`) is the
  old, damaged database. ReClaim does not use it at all. Starting it can damage those files further.
- **XAMPP Apache is not needed.** ReClaim runs on Tomcat, not Apache.
- **XAMPP Tomcat is not needed** and would block port 8080.
- **Do not open the XAMPP Control Panel at all** before or during the demonstration.
- **Do not uninstall XAMPP.** ReClaim borrows the MariaDB *program files* from `C:\xampp\mysql\bin`;
  only the *data* is separate. That is why our database is called "independent": same program,
  different data folder, different port (3400 instead of 3306).

### What you need open

- **VS Code** (or a Command Prompt window): to type the start and stop commands.
- **Chrome**: to use the website.
- Nothing else. You do not need File Explorer, XAMPP, IntelliJ or MySQL Workbench.

---

## B. Exact startup procedure

1. Open **VS Code**.
2. Choose **File → Open Folder…**, select **`D:\ReClaim`**, and click **Select Folder**.
   (If VS Code asks whether you trust the authors, choose **Yes**.)
3. Open the terminal: menu **Terminal → New Terminal** (or press **Ctrl + `**).
4. Select the **Command Prompt** terminal type: in the terminal panel, click the small **˅** arrow next to
   the **+** button and choose **Command Prompt**.
   - The prompt should read `D:\ReClaim>`. If it does not, type `cd /d D:\ReClaim` and press Enter.
5. Type this command and press **Enter**:
   ```
   scripts\run.cmd
   ```
   (If you stayed in a **PowerShell** terminal instead, type `.\scripts\run.cmd`.)
6. **Wait.** Do not type anything or close any window while it works. It usually takes under a minute.
   You will see, in order:
   ```
   [1/3] Checking the database on port 3400...
         Starting the ReClaim database...
         The database is running and healthy.
   [2/3] Building ReClaim...
   [3/3] Deploying to Tomcat...
   ```
   Two extra windows appear while it runs:
   - a minimised window called **"ReClaim Database"** in the taskbar (this is the database);
   - a **Tomcat** window with scrolling log text (this is the web server).

   **Leave both windows open.** Do not close them by hand; the stop script closes them properly.
7. **Startup is successful only when you see these two lines:**
   ```
   ReClaim is running at: http://localhost:8080/reclaim/
   Stop it with scripts\stop.cmd
   ```
   Now you can proceed to part C.
8. If you instead see **`ReClaim was NOT started.`**, read the `ERROR:` line above it and look it up in
   part E. Do not start anything from XAMPP to "fix" it.

### Double-clicking `scripts\run.cmd` in File Explorer

This also works (it starts the same way and was tested). But on success its window **closes by itself**
straight away, so you will not see the success message. You then just open the URL in Chrome.
On an error, the window stays open and waits for a key press. **The VS Code terminal is preferable**
because you can read every message.

### If the laptop was switched off without running `stop.cmd`

`run.cmd` then shows: `WARNING: The last database shutdown was not clean. MariaDB will check its files while starting.`
This is expected after a forced power-off. Wait; it continues on its own and still checks every table
before it reports "healthy".

---

## C. Opening and using the application

### The address

Open **Chrome** and go to:

```
http://localhost:8080/reclaim/
```

### Logging in as a student

The sample student accounts are listed in **`README.md`, section "Demo accounts (sample data)"**,
together with their shared demo password:

| Account | Use in the demo |
|---|---|
| `dev.demo@example.com` | Owner / claimant (reports the lost item, claims it) |
| `security.demo@example.com` | Finder (reports the found item) |
| `mallika.demo@example.com` | A second claimant; also used to show account deactivation |

Click **Log in**, enter the email and the demo password, and click **Log in**.

### Creating the administrator account (one time only)

There is **no built-in administrator and no default password**. At the moment the database has no
administrator, so do this once, **before the evaluation day**:

1. Make sure ReClaim is running (part B finished with "ReClaim is running at…").
2. In Chrome, open `http://localhost:8080/reclaim/`, click **Register**, and create a new account
   with an email address of your choice and **your own strong password**
   (at least 8 characters, with at least one letter and one digit). Remember both.
3. In the VS Code terminal (prompt `D:\ReClaim>`), type, using **that same email address**:
   ```
   scripts\make-admin.cmd your.email@example.com
   ```
4. Success looks like:
   ```
   your.email@example.com is now an administrator. The change applies on that user's next page load.
   ```
   If you see `ERROR: No active, non-admin account with the email ... was found, or the database is not running.`,
   check the spelling of the email, check that ReClaim is running, and check that you registered first.
5. You never need to run it again; the role is stored in the database. Log in with this account from
   now on to use the admin functions.

### Checking that the Admin Dashboard works

1. Log in with the administrator account.
2. An **Admin** link (shield icon) appears in the top menu. Click it, or open
   `http://localhost:8080/reclaim/admin`.
3. You should see the **Admin Dashboard** with counts, and tabs **Dashboard, Custody, Claims, Reports,
   Users, Audit log**. Click each tab once; each should open without an error.
4. As a student (for example `dev.demo`), open `http://localhost:8080/reclaim/admin`: you must get the
   page **"You don't have access to this page"** (HTTP 403). That is correct and is part of the demonstration.

### Demonstrating the Phase III features (in this order)

The full click-by-click script, with the exact item names and texts to type, is
**`docs\Final_Demo_Script.md`**. Follow it in this order; each step uses the data created by the step before:

1. **Lost report** (dev.demo): grouped campus locations with "specify" boxes, incident date and time range
   with "I'm not sure", the **minimum 10 characters** description rule, and private identifying details.
2. **Found report with handover** (security.demo): the handover declaration and the amber
   **"Not yet officially handed over"** notice.
3. **Incomplete found report** (security.demo): **Publish as incomplete**, then complete it from My Reports.
4. **Matching and the time bonus** (dev.demo): the score breakdown with the separate **Time bonus** row.
5. **Students cannot open admin pages** (dev.demo): `/admin` shows "You don't have access to this page" (403).
6. **Custody verification** (admin): **Admin → Custody → Inspect → Confirm physical receipt**; the public
   notice changes to **"Officially handed over to the Lost & Found office."**
7. **Claims** (dev.demo, then mallika.demo): submit claims with private details; the finder sees only a count.
8. **Ownership decision** (admin): **Claims** → open dev.demo's claim → approve with the evidence checked;
   mallika's claim is rejected automatically, the reports become Resolved, and the **Audit log** shows it all.
9. **Moderation and accounts** (admin): close a report with a reason; deactivate and then **re-activate**
   `mallika.demo`.
10. **Privacy** (any student): **View page source** and search for the private details; they are not there.

Prerequisites:
- Use **two browser windows** side by side: one normal Chrome window and one **Incognito** window
  (Ctrl + Shift + N), so the administrator and a student can stay logged in at the same time.
- Create the administrator account beforehand (see above).
- Everything you create in the demo is saved permanently in the database. If you rehearse, use
  different item names from the real run, or close the rehearsal reports afterwards
  (**Admin → Reports → open the report → Close report** with a reason such as "Rehearsal").
- After the demo, make sure `mallika.demo` has been **re-activated**.
- Existing sample reports show their old campus zones (for example "Library"); that is expected.

### If a page shows an error

| You see | Meaning | What to do |
|---|---|---|
| **"We couldn't find that page"** (404) | The address is wrong, or the report does not exist / is not yours to edit | Check the address starts with `http://localhost:8080/reclaim/`. Go back to the home page and use the menu. |
| **"You don't have access to this page"** (403) | You are logged in as a student and opened an admin page | Correct behaviour. Log in with the administrator account instead. If the administrator gets 403, see part E. |
| **"This site can't be reached"** | ReClaim is not running | Run `scripts\run.cmd` (part B). |
| **"We can't reach the database right now"**, **"Something went wrong"** (500), or login suddenly fails for every account | The database stopped or cannot be reached | In the terminal: `scripts\stop.cmd`, then `scripts\run.cmd`. |

---

## D. Shutdown procedure

Do it in this order:

1. In Chrome, **log out** (optional) and close the ReClaim tabs. Closing Chrome first is fine; it does
   not affect the server.
2. **Do not close** the "ReClaim Database" window or the Tomcat window by hand.
3. In the VS Code terminal (prompt `D:\ReClaim>`), type:
   ```
   scripts\stop.cmd
   ```
   (In PowerShell: `.\scripts\stop.cmd`.)
4. Wait. Shutdown is **successful only when you see both lines**:
   ```
         Tomcat stopped.
   [2/2] Stopping the database on port 3400...
         The database stopped cleanly.
   ```
   The Tomcat window and the "ReClaim Database" window close by themselves.
5. To double-check, open `http://localhost:8080/reclaim/` in Chrome: it should now say
   **"This site can't be reached"**. You can also type `tasklist | findstr /I mysqld` in the terminal:
   it should print nothing.
6. Only now close VS Code and shut down the laptop.

If `stop.cmd` prints an `ERROR:` or `WARNING:` line, **do not switch the laptop off**. Wait a minute and run
`scripts\stop.cmd` again. It never forces anything to stop, so running it twice is safe.

### What you must NEVER do

- Never start MySQL from the **XAMPP Control Panel**, and never start `mysqld.exe` by double-clicking it.
  Starting the database any other way than `scripts\run.cmd` can write log text into the table files and damage them.
- Never stop, restart, edit, move or delete anything in **`C:\xampp\mysql\data`**. It is kept untouched on purpose.
- Never delete, move, rename or edit anything inside **`D:\ReClaim\.tools`**. It holds our database, Tomcat,
  and preserved copies that must be kept exactly as they are.
- Never edit or share `src\main\resources\db.properties` or any file in `.tools`; they contain private logins.
- Never run `scripts\setup-database.cmd` on the demonstration laptop "just in case". The database is already
  set up and up to date.
- Never end `mysqld.exe` or `java.exe` from Task Manager while ReClaim is running; use `scripts\stop.cmd`.

---

## E. Troubleshooting

| Problem | Likely cause | Exact solution |
|---|---|---|
| **Database not starting**: `ERROR: Could not log in to the ReClaim database on port 3400.` | The database failed to start, or something else is on port 3400 | Run `scripts\stop.cmd`, then `scripts\run.cmd` again. If it fails again, do not try other ways of starting it; keep the screen as it is and ask the team member who set up the database. The message names the log file to show them. |
| `ERROR: Database login file not found` or `Database settings not found` | The `.tools\mariadb-3400` folder is missing or was moved | You are probably in the wrong folder or on another computer. Use `D:\ReClaim` on the prepared laptop. |
| **Port 3400 already occupied**: `ERROR: Another database is using port 3400: ...` | A different database copy is running on port 3400 | Stop that other copy (with its own `stop.cmd`), then run `scripts\run.cmd` again. ReClaim's scripts never stop a database that is not ours. |
| `ERROR: The database failed its table check.` | A table is damaged | **Do not use the application.** Run `scripts\stop.cmd` and ask the team member who set up the database. Do not try to repair it yourself. |
| `ERROR: The application account could not read reclaim_db.` | `db.properties` is missing or was changed | Do not edit it by guesswork; ask the team member who set up the database. |
| **Port 8080 occupied**: `ERROR: Port 8080 is used by another program, such as XAMPP's Tomcat.` | XAMPP's Tomcat, or another web server, is running | If XAMPP Tomcat or Apache is running, stop it (only Tomcat/Apache, never MySQL). Otherwise restart the laptop and run `scripts\run.cmd` first. |
| **Port 8005 occupied** (Tomcat window shows an error about port 8005 and closes, or `stop.cmd` stops a different Tomcat) | Another Tomcat (for example a second copy of the project) is running | Stop the other Tomcat, then run `scripts\stop.cmd` and `scripts\run.cmd`. Run only one copy of ReClaim at a time. |
| `ERROR: ReClaim did not answer on http://localhost:8080/reclaim/` | Tomcat did not start, or another program answered | Run `scripts\stop.cmd`, wait for it to finish, then `scripts\run.cmd`. |
| `ERROR: The build or a unit test failed.` | The code does not build, or Maven/Java is missing | Do not change code before the demo. Check that you are in `D:\ReClaim` on the prepared laptop, then ask the developer. |
| **Login failure**: "Invalid email or password" | Wrong email or password | Check the email; for sample accounts, use the demo password from `README.md`. |
| Login failure: "This account has been deactivated" | An administrator deactivated it (for example in the demo) | Log in as administrator → **Admin → Users** → **Activate** that account. |
| **Admin access denied (403) for the administrator** | `make-admin.cmd` was not run for this exact email, or failed | Run `scripts\make-admin.cmd your.email@example.com` with the exact registered email; read its message; reload the page. |
| **Blank page / HTTP 500** | The database stopped while the website was running | `scripts\stop.cmd`, then `scripts\run.cmd`. |
| **Application not loading** ("This site can't be reached") | ReClaim is not running, or the address is wrong | Run `scripts\run.cmd` and wait for "ReClaim is running at…". Use exactly `http://localhost:8080/reclaim/`. |
| **Migration/schema errors** (for example "Unknown column" in an error page, or `Migration ... failed` from `setup-database.cmd`) | The database is older than the code | On the prepared laptop this should not happen: the database is already up to date. Do not run anything; ask the developer. Migrations are only run after taking a backup. |
| **Tomcat shutdown issues**: `WARNING: Tomcat is still running after 20 seconds.` | Tomcat is slow to stop | Wait a minute and run `scripts\stop.cmd` again. Do not shut down the laptop until it prints "The database stopped cleanly." |
| `ERROR: The database has not finished stopping after 45 seconds.` | The database is still writing its files | Wait, then run `scripts\stop.cmd` again. Never end `mysqld.exe` in Task Manager. |
| `WARNING: The last database shutdown was not clean.` (during `run.cmd`) | The laptop was switched off without `stop.cmd` | Nothing to do; wait. It recovers and checks the tables automatically. |

---

## F. Final demonstration checklist

**The day before**
- [ ] `scripts\run.cmd` works and shows "ReClaim is running at: http://localhost:8080/reclaim/".
- [ ] The administrator account exists (`scripts\make-admin.cmd` done) and **Admin** opens the dashboard.
- [ ] You can log in as `dev.demo`, `security.demo` and `mallika.demo` (password in `README.md`).
- [ ] `docs\Final_Demo_Script.md` is open or printed.
- [ ] Rehearsal reports are closed, and `mallika.demo` is active.
- [ ] `scripts\stop.cmd` shows "The database stopped cleanly."

**Immediately before the evaluation**
- [ ] Laptop charged or plugged in; Windows updates not pending a restart.
- [ ] XAMPP Control Panel is **not** open; nothing from XAMPP is running.
- [ ] VS Code open on `D:\ReClaim`, Command Prompt terminal at `D:\ReClaim>`.
- [ ] Run `scripts\run.cmd`; wait for "ReClaim is running at…".
- [ ] Chrome window logged in as the administrator; Incognito window ready for the students.
- [ ] Open `http://localhost:8080/reclaim/admin` as admin: dashboard loads.
- [ ] Follow `docs\Final_Demo_Script.md` from Workflow 1.

**After the evaluation**
- [ ] Re-activate `mallika.demo` if it was deactivated.
- [ ] Run `scripts\stop.cmd` and wait for "The database stopped cleanly." before closing the laptop.

---

## What has been verified, and what has not

Verified on this laptop:
- `scripts\run.cmd` and `scripts\stop.cmd` from a command prompt, many start/stop cycles, with clean
  database shutdowns and healthy tables every time.
- Starting `scripts\run.cmd` through Windows Explorer's "open" (the same way a double-click opens it).
- All ten demonstration workflows, the administrator role script and the privacy checks, on a separate
  test copy of the project and database.
- A read-only check of the real application: student login, browsing, matches, and 403 on admin pages.

Not yet verified:
- Typing the commands in the **VS Code** terminal specifically. It runs the same scripts as a Command Prompt,
  so it is expected to behave the same; try it once the day before.
- A physical double-click on `run.cmd` (the Explorer test above opened it the same way, but without a mouse).
- The administrator account on the real database, because it does not exist yet. You create it as described in part C.
