package com.reclaim.service;

import com.reclaim.dao.ClaimDAO;
import com.reclaim.dao.ItemDAO;
import com.reclaim.exception.ValidationException;
import com.reclaim.model.Claim;
import com.reclaim.model.Item;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.ItemType;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Claim submission rules, with small in-memory stand-ins for the DAOs (no database needed). */
class ClaimRulesTest {

    private static final String WHY = "I lost it in the canteen on Monday";
    private static final String SECRET = "Has my initials K.M. scratched inside";

    private final Map<Integer, Item> items = new HashMap<>();
    private Claim saved;
    private boolean pending;

    private final ItemDAO itemDAO = new ItemDAO() {
        @Override
        public Item findById(int id) {
            return items.get(id);
        }
    };
    private final ClaimDAO claimDAO = new ClaimDAO() {
        @Override
        public boolean hasPendingClaim(int itemId, int claimantId) {
            return pending;
        }

        @Override
        public int create(Claim claim) {
            saved = claim;
            claim.setId(1);
            return 1;
        }
    };
    private final ClaimService service = new ClaimService(claimDAO, itemDAO);

    private void add(int id, int owner, ItemType type, ItemStatus status) {
        Item item = new Item();
        item.setId(id);
        item.setUserId(owner);
        item.setType(type);
        item.setStatus(status);
        items.put(id, item);
    }

    @Test
    void finderCannotClaimTheirOwnReport() {
        add(10, 5, ItemType.FOUND, ItemStatus.OPEN);
        assertThrows(ValidationException.class, () -> service.submit(5, 10, WHY, SECRET, -1));
    }

    @Test
    void onlyOpenFoundReportsCanBeClaimed() {
        add(11, 5, ItemType.LOST, ItemStatus.OPEN);
        add(12, 5, ItemType.FOUND, ItemStatus.RESOLVED);
        assertThrows(ValidationException.class, () -> service.submit(7, 11, WHY, SECRET, -1));
        assertThrows(ValidationException.class, () -> service.submit(7, 12, WHY, SECRET, -1));
        assertThrows(ValidationException.class, () -> service.submit(7, 99, WHY, SECRET, -1));
    }

    @Test
    void oneClaimerCannotHaveTwoPendingClaimsOnAnItem() {
        add(13, 5, ItemType.FOUND, ItemStatus.OPEN);
        pending = true;
        assertThrows(ValidationException.class, () -> service.submit(7, 13, WHY, SECRET, -1));
    }

    @Test
    void explanationAndPrivateDetailsAreRequired() {
        add(14, 5, ItemType.FOUND, ItemStatus.OPEN);
        ValidationException e = assertThrows(ValidationException.class, () -> service.submit(7, 14, "  ", "short", -1));
        assertTrue(e.getFieldErrors().containsKey("explanation"));
        assertTrue(e.getFieldErrors().containsKey("privateDetails"));
    }

    @Test
    void linkedLostReportMustBeTheClaimantsOwn() {
        add(15, 5, ItemType.FOUND, ItemStatus.OPEN);
        add(16, 8, ItemType.LOST, ItemStatus.OPEN);
        ValidationException e = assertThrows(ValidationException.class, () -> service.submit(7, 15, WHY, SECRET, 16));
        assertTrue(e.getFieldErrors().containsKey("lostItemId"));
    }

    @Test
    void validClaimIsSavedPendingAndPrivateDetailsDoNotLeaveTheService() throws ValidationException {
        add(17, 5, ItemType.FOUND, ItemStatus.OPEN);
        add(18, 7, ItemType.LOST, ItemStatus.OPEN);
        Claim returned = service.submit(7, 17, "  " + WHY + "  ", SECRET, 18);
        assertEquals(WHY, returned.getExplanation());
        assertEquals(Integer.valueOf(18), returned.getLostItemId());
        assertNull(returned.getPrivateDetails(), "the returned bean carries no private details");
        assertNull(saved.getStatus(), "the database default PENDING applies");
    }
}
