package com.reclaim.service;

import com.reclaim.model.CampusLocation;
import com.reclaim.model.Item;
import com.reclaim.model.ItemType;
import com.reclaim.model.Notification;
import com.reclaim.model.NotificationType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Notification rules that need no database: links, match texts and duplicate keys. */
class NotificationRulesTest {

    @Test
    void onlyPathsInsideTheAppAreFollowed() {
        assertTrue(NotificationService.isSafeLink("/item?id=5"));
        assertTrue(NotificationService.isSafeLink("/admin/claim?id=3"));
        assertFalse(NotificationService.isSafeLink(null));
        assertFalse(NotificationService.isSafeLink("https://evil.example"));
        assertFalse(NotificationService.isSafeLink("//evil.example/x"));
        assertFalse(NotificationService.isSafeLink("/\\evil.example"));
        assertFalse(NotificationService.isSafeLink("/item\r\nSet-Cookie: x=1"));
    }

    @Test
    void matchNotificationGoesToTheOwnerOfTheReport() {
        Item lost = item(10, 1, ItemType.LOST, "Black wallet");
        Item found = item(20, 2, ItemType.FOUND, "Leather wallet");

        Notification toLoser = NotificationService.matchNotification(lost, found, 82, "MATCH:10:20");
        assertEquals(1, toLoser.getUserId());
        assertEquals(NotificationType.MATCH_FOUND, toLoser.getType());
        assertEquals("/item?id=10", toLoser.getLink());
        assertEquals("ITEM", toLoser.getRefEntity());
        assertEquals(10, toLoser.getRefId().intValue());
        assertEquals("Report #10", toLoser.getReference());
        assertTrue(toLoser.getTitle().contains("lost report"));
        assertTrue(toLoser.getMessage().contains("Leather wallet"));
        assertTrue(toLoser.getMessage().contains("82%"));

        Notification toFinder = NotificationService.matchNotification(found, lost, 82, "MATCH:10:20");
        assertEquals(2, toFinder.getUserId());
        assertEquals("/item?id=20", toFinder.getLink());
        assertTrue(toFinder.getTitle().contains("found report"));
    }

    @Test
    void bothSidesOfOnePairShareOneDuplicateKey() {
        // The UNIQUE (user_id, dedup_key) index then stops a second notification
        // for the same pair, however often the background matcher sees it.
        Item lost = item(10, 1, ItemType.LOST, "Black wallet");
        Item found = item(20, 2, ItemType.FOUND, "Leather wallet");
        String key = "MATCH:" + lost.getId() + ":" + found.getId();
        assertEquals(NotificationService.matchNotification(lost, found, 70, key).getDedupKey(),
                NotificationService.matchNotification(found, lost, 70, key).getDedupKey());
    }

    @Test
    void unknownTypesStillDisplay() {
        assertEquals(NotificationType.CLAIM_APPROVED, NotificationType.fromString("claim_approved"));
        assertEquals(NotificationType.REPORT_STATUS, NotificationType.fromString("SOMETHING_OLD"));
        assertEquals(NotificationType.REPORT_STATUS, NotificationType.fromString(null));
    }

    @Test
    void referenceNamesClaimsAndReports() {
        Notification n = new Notification(1, NotificationType.CLAIM_APPROVED, "t", "m", "/claims", "CLAIM", 4, null);
        assertEquals("Claim #4", n.getReference());
        assertEquals("", new Notification(1, NotificationType.REPORT_STATUS, "t", "m", null, null, null, null).getReference());
    }

    private static Item item(int id, int userId, ItemType type, String title) {
        Item i = new Item();
        i.setId(id);
        i.setUserId(userId);
        i.setType(type);
        i.setTitle(title);
        i.setLocation(CampusLocation.values()[0]);
        i.setIncidentDate(LocalDate.now());
        return i;
    }
}
