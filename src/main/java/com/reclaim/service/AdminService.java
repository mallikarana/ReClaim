package com.reclaim.service;

import com.reclaim.dao.AuditDAO;
import com.reclaim.dao.ClaimDAO;
import com.reclaim.dao.DBConnection;
import com.reclaim.dao.ItemDAO;
import com.reclaim.dao.UserDAO;
import com.reclaim.exception.DataAccessException;
import com.reclaim.exception.ValidationException;
import com.reclaim.model.Claim;
import com.reclaim.model.ClaimStatus;
import com.reclaim.model.CustodyStatus;
import com.reclaim.model.Item;
import com.reclaim.model.ItemStatus;
import com.reclaim.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Business logic of the admin module: official custody of found items,
 * ownership decisions on claims, report moderation and account management.
 *
 * Every change runs in one database transaction together with its audit-log
 * row, so either both are saved or neither is. Callers must already have
 * checked that the user is an administrator (AuthFilter and the admin
 * servlets both do).
 */
public class AdminService {

    private static final Logger LOG = Logger.getLogger(AdminService.class.getName());

    private final ItemDAO itemDAO = new ItemDAO();
    private final ClaimDAO claimDAO = new ClaimDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();
    private final NotificationService notificationService = new NotificationService();

    /** One unit of work inside a transaction. */
    private interface Work {
        void run(Connection con) throws SQLException, ValidationException;
    }

    private void inTransaction(String action, Work work) throws ValidationException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                work.run(con);
                con.commit();
            } catch (SQLException | ValidationException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Database error while trying to " + action, e);
            throw new DataAccessException("Database error while trying to " + action, e);
        }
    }

    // ------------------------------------------------------------------
    //  Dashboard
    // ------------------------------------------------------------------

    public Map<String, Integer> dashboardCounts() {
        Map<String, Integer> counts = new HashMap<>(itemDAO.adminCounts());
        claimDAO.countByStatus().forEach((k, v) -> counts.put("CLAIMS_" + k, v));
        userDAO.countAccounts().forEach((k, v) -> counts.put("USERS_" + k, v));
        return counts;
    }

    public List<Map<String, String>> recentAudit(int limit) {
        return auditDAO.recent(limit);
    }

    // ------------------------------------------------------------------
    //  Official custody of found items
    // ------------------------------------------------------------------

    public List<Item> awaitingCustody() {
        return itemDAO.findAwaitingCustody();
    }

    /** The administrator confirms the office physically received the item. */
    public void confirmCustody(int adminId, int itemId, String note) throws ValidationException {
        String cleanNote = ValidationUtil.clean(note);
        if (cleanNote != null && cleanNote.length() > 255) {
            throw new ValidationException("note", "The note must be at most 255 characters.");
        }
        inTransaction("confirm custody", con -> {
            Item item = itemDAO.lockAndFind(con, itemId);
            if (item == null || !item.isFound() || !item.isOpen()) {
                throw new ValidationException("custody", "Only open Found reports can be received.");
            }
            if (item.isCustodyVerified()) {
                throw new ValidationException("custody", "The office has already received this item.");
            }
            itemDAO.setCustody(con, itemId, CustodyStatus.RECEIVED, adminId, cleanNote);
            notificationService.custodyReceived(con, item);
            auditDAO.log(con, adminId, "CUSTODY_RECEIVED", "ITEM", itemId,
                    "Finder declared: " + (item.getFinderHandover() == null ? "nothing yet" : item.getFinderHandover().getLabel())
                            + (cleanNote == null ? "" : ". Note: " + cleanNote));
        });
    }

    /** The finder said it was handed over, but the office cannot confirm it. A reason is required. */
    public void rejectDeclaration(int adminId, int itemId, String reason) throws ValidationException {
        String cleanReason = ValidationUtil.clean(reason);
        if (!ValidationUtil.lengthBetween(cleanReason, 5, 255)) {
            throw new ValidationException("note", "Give a reason (5-255 characters), e.g. \"No item received at the office\".");
        }
        inTransaction("reject handover declaration", con -> {
            Item item = itemDAO.lockAndFind(con, itemId);
            if (item == null || !item.isFound() || !item.isOpen() || item.isCustodyVerified()) {
                throw new ValidationException("custody", "This report has no unconfirmed handover to reject.");
            }
            if (!item.isFinderDeclaredHandover()) {
                throw new ValidationException("custody", "The finder has not declared a handover for this report.");
            }
            itemDAO.setCustody(con, itemId, CustodyStatus.DECLARATION_REJECTED, adminId, cleanReason);
            notificationService.declarationRejected(con, item, cleanReason);
            auditDAO.log(con, adminId, "CUSTODY_DECLARATION_REJECTED", "ITEM", itemId, cleanReason);
        });
    }

    // ------------------------------------------------------------------
    //  Reports
    // ------------------------------------------------------------------

    /** The Lost report owner's private identifying details (admin only). */
    public String privateDetailsOf(int itemId) {
        return itemDAO.findPrivateDetails(itemId);
    }

    /** Close an unsuitable report, or re-open it. A reason is required and logged. */
    public void moderateReport(int adminId, int itemId, String status, String reason) throws ValidationException {
        ItemStatus newStatus = ItemStatus.fromString(status);
        String cleanReason = ValidationUtil.clean(reason);
        if (newStatus != ItemStatus.CLOSED && newStatus != ItemStatus.OPEN) {
            throw new ValidationException("status", "Reports can only be closed or re-opened here.");
        }
        if (!ValidationUtil.lengthBetween(cleanReason, 5, 255)) {
            throw new ValidationException("reason", "Give a reason (5-255 characters).");
        }
        inTransaction("moderate report", con -> {
            Item item = itemDAO.lockAndFind(con, itemId);
            if (item == null) {
                throw new ValidationException("status", "Report not found.");
            }
            if (item.getStatus() == ItemStatus.RESOLVED) {
                throw new ValidationException("status", "Resolved reports are changed through their claim decision.");
            }
            itemDAO.adminSetStatus(con, itemId, newStatus);
            auditDAO.log(con, adminId, newStatus == ItemStatus.CLOSED ? "REPORT_CLOSED" : "REPORT_REOPENED",
                    "ITEM", itemId, cleanReason);
            if (item.getStatus() != newStatus) {
                notificationService.reportStatusChanged(con, item, newStatus, cleanReason);
            }
        });
        if (newStatus == ItemStatus.OPEN) {
            notificationService.checkMatchesInBackground(itemId); // a re-opened report can match again
        }
    }

    // ------------------------------------------------------------------
    //  Claims and the final ownership decision
    // ------------------------------------------------------------------

    public List<Claim> claims(ClaimStatus status) {
        return claimDAO.findAllForAdmin(status);
    }

    public Claim claimWithPrivateDetails(int claimId) {
        return claimDAO.findByIdForAdmin(claimId);
    }

    public Map<Integer, Integer> pendingClaimCounts() {
        return claimDAO.pendingCountsByItem();
    }

    /**
     * Records the administrator's ownership decision after checking evidence
     * at the office.
     *
     * Approving requires that the office holds the item. It resolves the
     * found report (and the claimant's linked lost report) and rejects every
     * other pending claim on the item. Changing an earlier decision is an
     * override and is logged as such; overturning an approval re-opens the
     * item.
     */
    public void decideClaim(int adminId, int claimId, String decision, String note, String evidence)
            throws ValidationException {
        ClaimStatus newStatus = ClaimStatus.fromString(decision);
        String cleanNote = ValidationUtil.clean(note);
        String cleanEvidence = ValidationUtil.clean(evidence);
        if (newStatus != ClaimStatus.APPROVED && newStatus != ClaimStatus.REJECTED) {
            throw new ValidationException("decision", "Choose Approve or Reject.");
        }
        if (!ValidationUtil.lengthBetween(cleanNote, 5, 500)) {
            throw new ValidationException("note", "Record the reason for the decision (5-500 characters).");
        }
        if (newStatus == ClaimStatus.APPROVED && !ValidationUtil.lengthBetween(cleanEvidence, 5, 500)) {
            throw new ValidationException("evidence", "Record the ownership evidence you checked at the office (5-500 characters).");
        }
        if (cleanEvidence != null && cleanEvidence.length() > 500) {
            throw new ValidationException("evidence", "Evidence notes must be at most 500 characters.");
        }

        // A claim's item never changes, so it can be looked up before the transaction.
        Claim target = claimDAO.findByIdForAdmin(claimId);
        if (target == null) {
            throw new ValidationException("decision", "This claim cannot be decided.");
        }

        inTransaction("decide claim", con -> {
            // Lock the found report first, then the claim. Decisions on claims
            // for the same item are serialised here, and the second one
            // re-checks everything against what the first one saved.
            Item item = itemDAO.lockAndFind(con, target.getItemId());
            Claim claim = claimDAO.lockAndFindForAdmin(con, claimId);
            if (item == null || claim == null || claim.getStatus() == ClaimStatus.WITHDRAWN) {
                throw new ValidationException("decision", "This claim cannot be decided.");
            }
            if (claim.getStatus() == newStatus) {
                throw new ValidationException("decision", "The claim is already " + newStatus.getLabel().toLowerCase() + ".");
            }
            boolean override = claim.getStatus() != ClaimStatus.PENDING;

            if (newStatus == ClaimStatus.APPROVED) {
                if (!item.isCustodyVerified()) {
                    throw new ValidationException("decision", "Confirm that the office has received the item before approving a claim.");
                }
                if (item.getStatus() != ItemStatus.OPEN) {
                    throw new ValidationException("decision", "The found report is " + item.getStatus().getLabel().toLowerCase() + "; re-open it first.");
                }
                if (claimDAO.hasOtherApproved(con, item.getId(), claimId)) {
                    throw new ValidationException("decision", "Another claim on this item is already approved.");
                }
                claimDAO.decide(con, claimId, ClaimStatus.APPROVED, adminId, cleanNote, cleanEvidence);
                auditDAO.log(con, adminId, override ? "CLAIM_OVERRIDE_APPROVED" : "CLAIM_APPROVED", "CLAIM", claimId,
                        cleanNote + " | Evidence: " + cleanEvidence);
                notificationService.claimDecided(con, claim, item.getTitle(), ClaimStatus.APPROVED, cleanNote, false);
                for (int otherId : claimDAO.otherPendingIds(con, item.getId(), claimId)) {
                    claimDAO.decide(con, otherId, ClaimStatus.REJECTED, adminId,
                            "Another claim on this item was verified and approved (claim #" + claimId + ").", null);
                    auditDAO.log(con, adminId, "CLAIM_AUTO_REJECTED", "CLAIM", otherId, "Claim #" + claimId + " approved");
                    Claim other = claimDAO.lockAndFindForAdmin(con, otherId);
                    if (other != null) {
                        notificationService.claimDecided(con, other, item.getTitle(), ClaimStatus.REJECTED, null, true);
                    }
                }
                itemDAO.adminSetStatus(con, item.getId(), ItemStatus.RESOLVED);
                if (item.getUserId() != claim.getClaimantId()) {
                    notificationService.reportStatusChanged(con, item, ItemStatus.RESOLVED, null); // tell the finder
                }
                auditDAO.log(con, adminId, "ITEM_RESOLVED", "ITEM", item.getId(), "Returned to the claimant of claim #" + claimId);
                if (claim.getLostItemId() != null) {
                    Item lost = itemDAO.lockAndFind(con, claim.getLostItemId());
                    if (lost != null && lost.getUserId() == claim.getClaimantId() && lost.isOpen()) {
                        itemDAO.adminSetStatus(con, lost.getId(), ItemStatus.RESOLVED);
                        auditDAO.log(con, adminId, "ITEM_RESOLVED", "ITEM", lost.getId(), "Owner's lost report, claim #" + claimId);
                    }
                }
            } else {
                claimDAO.decide(con, claimId, ClaimStatus.REJECTED, adminId, cleanNote, cleanEvidence);
                auditDAO.log(con, adminId, override ? "CLAIM_OVERRIDE_REJECTED" : "CLAIM_REJECTED", "CLAIM", claimId, cleanNote);
                notificationService.claimDecided(con, claim, item.getTitle(), ClaimStatus.REJECTED, cleanNote, false);
                if (claim.getStatus() == ClaimStatus.APPROVED && item.getStatus() == ItemStatus.RESOLVED) {
                    // A disputed return: the item is open again for the right owner.
                    itemDAO.adminSetStatus(con, item.getId(), ItemStatus.OPEN);
                    auditDAO.log(con, adminId, "ITEM_REOPENED", "ITEM", item.getId(), "Approval of claim #" + claimId + " overturned");
                    notificationService.reportStatusChanged(con, item, ItemStatus.OPEN, "the earlier claim approval was overturned");
                }
            }
        });
    }

    // ------------------------------------------------------------------
    //  Accounts
    // ------------------------------------------------------------------

    /** Activates or deactivates an ordinary account. Administrators cannot be deactivated here. */
    public void setUserActive(int adminId, int userId, boolean active, String reason) throws ValidationException {
        String cleanReason = ValidationUtil.clean(reason);
        if (userId == adminId) {
            throw new ValidationException("user", "You cannot change your own account.");
        }
        if (!active && !ValidationUtil.lengthBetween(cleanReason, 5, 255)) {
            throw new ValidationException("reason", "Give a reason for deactivating (5-255 characters).");
        }
        inTransaction("change account status", con -> {
            if (!userDAO.setActive(con, userId, active)) {
                throw new ValidationException("user", "Only ordinary user accounts can be changed here.");
            }
            auditDAO.log(con, adminId, active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "USER", userId, cleanReason);
        });
    }
}
