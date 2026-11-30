package com.reclaim.service;

import com.reclaim.dao.ItemDAO;
import com.reclaim.dao.NotificationDAO;
import com.reclaim.dao.UserDAO;
import com.reclaim.model.Claim;
import com.reclaim.model.ClaimStatus;
import com.reclaim.model.Item;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.Match;
import com.reclaim.model.Notification;
import com.reclaim.model.NotificationType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-app notifications (Phase III).
 *
 * <ul>
 *   <li>Notifications are rows in the {@code notifications} table, so the
 *       history survives logout / login. Browsers only ever hold a copy.</li>
 *   <li>Match checks after a report is saved run on a small background
 *       {@link ExecutorService}, so submitting a report never waits for the
 *       matching algorithm (multithreading, as planned in the proposal).</li>
 *   <li>Duplicates are prevented in the database: the same event for the same
 *       user carries the same {@code dedup_key}, and a UNIQUE key turns a
 *       second insert into a no-op. Polling only reads, it never creates.</li>
 *   <li>Notifications are best-effort: a failure is logged and never undoes
 *       or blocks the action that triggered it.</li>
 * </ul>
 */
public class NotificationService {

    private static final Logger LOG = Logger.getLogger(NotificationService.class.getName());

    /** Notifications shown in the bell's dropdown. */
    public static final int DROPDOWN_SIZE = 6;
    /** History kept on the notifications page. */
    public static final int PAGE_SIZE = 200;

    private static volatile ExecutorService executor;

    private final NotificationDAO notificationDAO;
    private final ItemDAO itemDAO;
    private final UserDAO userDAO;

    public NotificationService() {
        this(new NotificationDAO(), new ItemDAO(), new UserDAO());
    }

    public NotificationService(NotificationDAO notificationDAO, ItemDAO itemDAO, UserDAO userDAO) {
        this.notificationDAO = notificationDAO;
        this.itemDAO = itemDAO;
        this.userDAO = userDAO;
    }

    /** A service that sends nothing: used by unit tests that run without a database. */
    public static NotificationService none() {
        return new NotificationService(null, null, null) {
            @Override public void checkMatchesInBackground(int itemId) { }
            @Override public void claimSubmitted(Claim claim, Item item) { }
            @Override public void claimWithdrawn(int claimId, int claimantId) { }
        };
    }

    // ------------------------------------------------------------------
    //  Background executor (started / stopped by AppContextListener)
    // ------------------------------------------------------------------

    public static synchronized void startBackgroundWorkers() {
        if (executor == null || executor.isShutdown()) {
            AtomicInteger n = new AtomicInteger();
            ThreadFactory factory = r -> {
                Thread t = new Thread(r, "reclaim-matcher-" + n.incrementAndGet());
                t.setDaemon(true);
                return t;
            };
            executor = Executors.newFixedThreadPool(2, factory);
            LOG.info("Background matching workers started");
        }
    }

    public static synchronized void stopBackgroundWorkers() {
        if (executor != null) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) executor.shutdownNow();
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
            executor = null;
            LOG.info("Background matching workers stopped");
        }
    }

    /**
     * Looks for potential matches of a newly saved (or re-opened / completed)
     * report in the background and notifies both reporters of each new pair.
     */
    public void checkMatchesInBackground(int itemId) {
        Runnable task = () -> {
            try {
                notifyNewMatches(itemId);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Background match check failed for report #" + itemId, e);
            }
        };
        ExecutorService ex = executor;
        try {
            if (ex != null) {
                ex.submit(task);
                return;
            }
        } catch (RejectedExecutionException e) {
            LOG.fine("Executor is shutting down; running the match check inline");
        }
        task.run(); // no executor (e.g. during shutdown or tests): run in the caller's thread
    }

    /** Runs the existing matching algorithm for one report and notifies about every new pair. */
    void notifyNewMatches(int itemId) {
        Item item = itemDAO.findById(itemId);
        if (item == null) return;
        List<Match> matches = new MatchingService().findMatchesFor(item);
        for (Match match : matches) {
            Item lost = match.getLostItem();
            Item found = match.getFoundItem();
            String key = "MATCH:" + lost.getId() + ":" + found.getId();
            safeCreate(matchNotification(lost, found, match.getScore(), key));
            safeCreate(matchNotification(found, lost, match.getScore(), key));
        }
    }

    static Notification matchNotification(Item mine, Item other, int score, String dedupKey) {
        String kind = mine.isLost() ? "lost" : "found";
        String otherKind = other.isLost() ? "lost" : "found";
        String message = "\"" + other.getTitle() + "\" was reported " + otherKind + " at " + other.getLocationDisplay()
                + " on " + other.getIncidentDateFormatted() + " (" + score + "% match with \"" + mine.getTitle() + "\").";
        return new Notification(mine.getUserId(), NotificationType.MATCH_FOUND,
                "New potential match for your " + kind + " report", message,
                "/item?id=" + mine.getId(), "ITEM", mine.getId(), dedupKey);
    }

    // ------------------------------------------------------------------
    //  Claim events
    // ------------------------------------------------------------------

    /** A claim was submitted: every active administrator is told once. */
    public void claimSubmitted(Claim claim, Item item) {
        try {
            String claimantName = nameOf(claim.getClaimantId());
            for (int adminId : userDAO.findActiveAdminIds()) {
                safeCreate(new Notification(adminId, NotificationType.CLAIM_SUBMITTED,
                        "New claim to verify",
                        (claimantName == null ? "A user" : claimantName) + " claimed found report #" + item.getId()
                                + " \"" + item.getTitle() + "\". Check their evidence at the office.",
                        "/admin/claim?id=" + claim.getId(), "CLAIM", claim.getId(), "CLAIM_SUBMITTED:" + claim.getId()));
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not notify administrators about claim #" + claim.getId(), e);
        }
    }

    /** A claimant withdrew a pending claim: administrators no longer need to review it. */
    public void claimWithdrawn(int claimId, int claimantId) {
        try {
            String claimantName = nameOf(claimantId);
            for (int adminId : userDAO.findActiveAdminIds()) {
                safeCreate(new Notification(adminId, NotificationType.CLAIM_WITHDRAWN,
                        "Claim withdrawn",
                        (claimantName == null ? "The claimant" : claimantName) + " withdrew claim #" + claimId + ". No review is needed.",
                        "/admin/claim?id=" + claimId, "CLAIM", claimId, "CLAIM_WITHDRAWN:" + claimId));
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not notify administrators about withdrawn claim #" + claimId, e);
        }
    }

    /**
     * The office decided a claim (inside the decision's transaction).
     * @param automatic true when it was rejected because another claim was approved
     */
    public void claimDecided(Connection con, Claim claim, String itemTitle, ClaimStatus status, String note, boolean automatic) {
        boolean approved = status == ClaimStatus.APPROVED;
        String message = approved
                ? "Your claim on \"" + itemTitle + "\" was approved after verification. Collect the item from the Lost & Found / Administration office."
                : "Your claim on \"" + itemTitle + "\" was rejected" + (automatic ? " because another claim was verified." : ".")
                        + (note == null || automatic ? "" : " Reason: " + note);
        // No dedup key: an administrator may override a decision, and each change must reach the claimant.
        inTx(con, new Notification(claim.getClaimantId(),
                approved ? NotificationType.CLAIM_APPROVED : NotificationType.CLAIM_REJECTED,
                approved ? "Claim approved" : "Claim rejected", message, "/claims", "CLAIM", claim.getId(), null));
    }

    // ------------------------------------------------------------------
    //  Report status events (inside the admin action's transaction)
    // ------------------------------------------------------------------

    public void custodyReceived(Connection con, Item item) {
        inTx(con, new Notification(item.getUserId(), NotificationType.REPORT_STATUS,
                "The office received your found item",
                "The Lost & Found office confirmed it has received \"" + item.getTitle() + "\". Thank you for handing it in!",
                "/item?id=" + item.getId(), "ITEM", item.getId(), "CUSTODY_RECEIVED:" + item.getId()));
    }

    public void declarationRejected(Connection con, Item item, String reason) {
        inTx(con, new Notification(item.getUserId(), NotificationType.REPORT_STATUS,
                "Handover not confirmed",
                "The office could not confirm your handover of \"" + item.getTitle() + "\". Reason: " + reason
                        + " Please contact the Lost & Found / Administration office.",
                "/item?id=" + item.getId(), "ITEM", item.getId(), null));
    }

    public void reportStatusChanged(Connection con, Item item, ItemStatus newStatus, String reason) {
        String title;
        String message;
        switch (newStatus) {
            case RESOLVED -> {
                title = "Your report is resolved";
                message = item.isFound()
                        ? "\"" + item.getTitle() + "\" was returned to its owner by the Lost & Found office. Thank you for helping!"
                        : "\"" + item.getTitle() + "\" is marked as resolved.";
            }
            case CLOSED -> {
                title = "Your report was closed";
                message = "An administrator closed \"" + item.getTitle() + "\"." + (reason == null ? "" : " Reason: " + reason);
            }
            default -> {
                title = "Your report is open again";
                message = "\"" + item.getTitle() + "\" was re-opened and is included in matching again."
                        + (reason == null ? "" : " Reason: " + reason);
            }
        }
        inTx(con, new Notification(item.getUserId(), NotificationType.REPORT_STATUS, title, message,
                "/item?id=" + item.getId(), "ITEM", item.getId(), null));
    }

    // ------------------------------------------------------------------
    //  Reading (always for the logged-in user only)
    // ------------------------------------------------------------------

    public int unreadCount(int userId) {
        return notificationDAO.countUnread(userId);
    }

    public List<Notification> recent(int userId, boolean unreadOnly, int limit) {
        return notificationDAO.findByUser(userId, unreadOnly, limit);
    }

    public Notification findForUser(int id, int userId) {
        return notificationDAO.findForUser(id, userId);
    }

    public boolean markRead(int id, int userId) {
        return notificationDAO.markRead(id, userId);
    }

    public int markAllRead(int userId) {
        return notificationDAO.markAllRead(userId);
    }

    /** Only paths inside this application may be followed (no open redirect). */
    public static boolean isSafeLink(String link) {
        return link != null && link.startsWith("/") && !link.startsWith("//") && !link.contains("\\")
                && !link.contains("\r") && !link.contains("\n");
    }

    // ------------------------------------------------------------------

    private String nameOf(int userId) {
        com.reclaim.model.User u = userDAO.findById(userId);
        return u == null ? null : u.getFullName();
    }

    private void safeCreate(Notification n) {
        try {
            notificationDAO.create(n);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not save a " + n.getType() + " notification for user #" + n.getUserId(), e);
        }
    }

    /**
     * Saves a notification in the caller's transaction. A failure (for example
     * the notifications migration not applied yet) is logged; MariaDB keeps the
     * transaction usable after a failed statement, so the action still commits.
     */
    private void inTx(Connection con, Notification n) {
        try {
            notificationDAO.create(con, n);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not save a " + n.getType() + " notification for user #" + n.getUserId(), e);
        }
    }
}
