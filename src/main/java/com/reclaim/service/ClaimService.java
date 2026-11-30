package com.reclaim.service;

import com.reclaim.dao.ClaimDAO;
import com.reclaim.dao.ItemDAO;
import com.reclaim.exception.ValidationException;
import com.reclaim.model.Claim;
import com.reclaim.model.Item;
import com.reclaim.util.ValidationUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Claims, from the claimant's side. A claim only starts the process: the
 * finder never decides ownership. The claimant visits the Lost & Found office
 * with proof, and an administrator approves or rejects the claim
 * (see {@link AdminService#decideClaim}).
 */
public class ClaimService {

    private final ClaimDAO claimDAO;
    private final ItemDAO itemDAO;
    private final NotificationService notificationService;

    public ClaimService() {
        this(new ClaimDAO(), new ItemDAO(), new NotificationService());
    }

    /** For unit tests: no notifications are sent. */
    public ClaimService(ClaimDAO claimDAO, ItemDAO itemDAO) {
        this(claimDAO, itemDAO, NotificationService.none());
    }

    public ClaimService(ClaimDAO claimDAO, ItemDAO itemDAO, NotificationService notificationService) {
        this.claimDAO = claimDAO;
        this.itemDAO = itemDAO;
        this.notificationService = notificationService;
    }

    /**
     * Submits a claim on an open FOUND report.
     * @param lostItemId the claimant's own Lost report for this item, or -1
     */
    public Claim submit(int claimantId, int itemId, String explanation, String privateDetails, int lostItemId)
            throws ValidationException {
        Item item = itemDAO.findById(itemId);
        Map<String, String> errors = new LinkedHashMap<>();
        if (item == null || !item.isFound() || !item.isOpen()) {
            throw new ValidationException("claim", "Only open Found reports can be claimed.");
        }
        if (item.getUserId() == claimantId) {
            throw new ValidationException("claim", "You reported this item yourself, so you cannot claim it.");
        }
        if (claimDAO.hasPendingClaim(itemId, claimantId)) {
            throw new ValidationException("claim", "You already have a pending claim on this item.");
        }
        String why = ValidationUtil.clean(explanation);
        String secret = ValidationUtil.clean(privateDetails);
        if (!ValidationUtil.lengthBetween(why, 10, 1000)) {
            errors.put("explanation", "Explain why you believe this is yours (10-1000 characters).");
        }
        if (!ValidationUtil.lengthBetween(secret, 10, 1000)) {
            errors.put("privateDetails", "Give identifying details only the owner would know (10-1000 characters).");
        }
        Integer linkedLost = null;
        if (lostItemId > 0) {
            Item lost = itemDAO.findById(lostItemId);
            if (lost == null || lost.getUserId() != claimantId || !lost.isLost()) {
                errors.put("lostItemId", "Choose one of your own Lost reports.");
            } else {
                linkedLost = lostItemId;
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Claim claim = new Claim();
        claim.setItemId(itemId);
        claim.setClaimantId(claimantId);
        claim.setLostItemId(linkedLost);
        claim.setExplanation(why);
        claim.setPrivateDetails(secret);
        if (claimDAO.create(claim) == 0) {
            throw new ValidationException("claim", "Only open Found reports can be claimed.");
        }
        claim.setPrivateDetails(null); // never kept outside the admin module
        notificationService.claimSubmitted(claim, item);
        return claim;
    }

    public List<Claim> myClaims(int claimantId) {
        return claimDAO.findByClaimant(claimantId);
    }

    /** Claims on an item without private details: what the finder or the claimant may see. */
    public List<Claim> claimsOnItem(int itemId) {
        return claimDAO.findByItem(itemId);
    }

    public void withdraw(int claimId, int claimantId) throws ValidationException {
        if (!claimDAO.withdraw(claimId, claimantId)) {
            throw new ValidationException("claim", "Only your own pending claims can be withdrawn.");
        }
        notificationService.claimWithdrawn(claimId, claimantId);
    }
}
