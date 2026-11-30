# ReClaim: final demonstration script

About 15 minutes. Run it in this order; each step uses data created by the step before.

## Before the evaluation (once)

1. Start everything: `scripts\run.cmd`. Wait for "ReClaim is running at: http://localhost:8080/reclaim/".
   Do not start MySQL or Tomcat from the XAMPP Control Panel.
2. Accounts you need:
   - **Admin**: register an account on the website with your own strong password, then run
     `scripts\make-admin.cmd that.email@example.com` (once).
   - **Finder**: `security.demo@example.com` (sample data, password `Demo@2026`).
   - **Owner / claimant**: `dev.demo@example.com` (same password).
   - **Another student**: `mallika.demo@example.com`.
3. Use two browsers (or one normal and one private window) so the admin and a student can stay logged in side by side.

## Workflow 1: a student reports a lost item

Log in as **dev.demo** → **Report Lost**:
- Item name "Black Samsung phone", category *Mobile Phone*, colour *Black*.
- Location: open the drop-down to show the grouped GEU list (A. Main Gates … I. Other). Pick **Hostel** to
  show the "Name of the hostel" box appear, then choose **D. Cafeteria → Ravi Canteen**.
- Date: today. Time: 2:00 PM to 3:00 PM. (Tick "I'm not sure of the approximate time" once to show it disables the fields, then untick.)
- Description: type `phone` and submit to show the **minimum 10 characters** rule, then
  "Black Samsung Galaxy with a cracked screen guard".
- **Private identifying details**: "Lock screen shows a photo of a beach; scratch near the camera".
  Point out: *only administrators can see this*.

## Workflow 2: a student reports a found item and declares the handover

Log in as **security.demo** → **Report Found**: same item (Mobile Phone, Black, Ravi Canteen, today,
3:30 PM to 4:00 PM), description "Black Samsung phone with a cracked screen guard".
- Handover: **Yes, I handed it over**, to "Admin front desk", today, time now, tick the **declaration**
  (point out the false-declaration warning).
- On the report page: the amber notice **"Not yet officially handed over… confirmed by the administrator"**,
  and "Official custody: Awaiting handover". The finder's declaration alone does not change it.

## Workflow 3: an incomplete found report, completed later

Still as **security.demo** → **Report Found**: "Blue umbrella", *Other*, *Blue*, **Hostel → "Ganga Hostel"**,
today, "not sure" of the time. Click **Publish as incomplete** (no description, no handover answer).
- Show the **Incomplete** label in **Browse**, and on the report: "not used for matching until a description is added".
- **My Reports → Complete**: add the description, choose "Not yet", **Save complete report**. The label disappears.
- (Optional) As another user, open `…/report/edit?id=<that id>`: the page is not found. Only the finder can edit.

## Workflow 4 and 9: browse, matching and the time bonus

As **dev.demo**, open the lost phone report (or **Matches**):
- The found phone appears as a match. Open the score breakdown: category, colour, location, date,
  description, and the separate **Time bonus +6** (2:00–3:00 PM and 3:30–4:00 PM are only 30 minutes apart).
- Explain: the bonus is added only when the base score is already 40 or more, on the same date with both
  time ranges; the displayed score never exceeds 100.

## Workflow 10 (part 1): ordinary users cannot use admin functions

As **dev.demo**, type `http://localhost:8080/reclaim/admin` → **403 Access denied**. The Admin link is
not in the menu, and the server checks the role on every request, not just the menu.

## Workflow 5: the finder delivers the item; the administrator verifies custody

As **admin** → **Admin → Custody**: the phone is listed first (finder declared a handover).
**Inspect** → compare the item → note "Received at the front desk" → **Confirm physical receipt**.
- Back on the public report: the notice is replaced by **"Officially handed over to the Lost & Found office."**
- The finder's original declaration and the administrator's record (who, when, note) are both kept.

## Workflow 6: a claimant submits a claim with private information

As **dev.demo**, open the found phone: the highlighted box **"Think this item belongs to you? Visit the
Lost & Found / Administration office with appropriate proof of ownership…"**. Submit a claim: explanation,
private identifying details ("Beach photo on the lock screen; IMEI ends 4471"), link the lost report.
- **My claims**: *Pending verification* with the instruction to visit the office.
- As **security.demo** (the finder): the report says only "1 person has claimed this item"; no names, no private details.
- As **mallika.demo**, submit a second claim on the same phone (to show automatic rejection later).

## Workflow 7: the administrator verifies ownership and resolves the item

As **admin** → **Claims** → the dev.demo claim. The page shows the three levels:
1. the found item (public information),
2. the private details from the claim **and** from the claimant's lost report (admin only),
3. the decision form for the physical check.
Try **Approve** without "Evidence checked" (refused), then enter "Purchase bill with matching IMEI shown",
a reason, and **Approve and return item**.
- The claim is *Approved*, mallika's claim is *Rejected* automatically, the found report and dev.demo's
  lost report are **Resolved**. **Audit log** shows every step with the administrator's name and time.

## Workflow 8: moderation and account management

As **admin**:
- **Reports** → open a report → **Close report** with a reason (e.g. "Duplicate").
- **Users** → deactivate **mallika.demo** with a reason. In mallika's browser, any click logs her out;
  logging in again shows "This account has been deactivated". **Activate** her again.

## Workflow 10 (part 2): private information stays private

As any student, open **View page source** on a report or claim page and search for the private details
typed earlier: they are not there. They are stored in separate tables and are read only by the admin module.

## After the demonstration

Run `scripts\stop.cmd` and wait for "The database stopped cleanly." before closing the laptop.
