package com.reclaim.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Campus locations: forms and filters offer only the grouped GEU places,
 * while the older zones stay valid so existing reports keep their location.
 */
class CampusLocationTest {

    private static final String[] LEGACY = {"MAIN_GATE", "ACADEMIC_BLOCK", "COMPUTER_LAB", "LIBRARY",
            "CAFETERIA", "ADMIN_BLOCK", "SPORTS_COMPLEX", "TRANSPORT"};

    @Test
    void groupedListOffersNoOlderZones() {
        Map<CampusLocation.Group, List<CampusLocation>> grouped = CampusLocation.grouped();
        assertFalse(grouped.containsKey(CampusLocation.Group.LEGACY));
        grouped.values().forEach(list -> list.forEach(loc -> assertFalse(loc.isLegacy(), loc.name())));
    }

    @Test
    void olderZonesStillReadFromStoredReports() {
        for (String name : LEGACY) {
            CampusLocation loc = CampusLocation.fromString(name);
            assertEquals(name, loc.name());
            assertTrue(loc.isLegacy(), name);
        }
        assertEquals("Library", CampusLocation.fromString("LIBRARY").getLabel());
    }

    @Test
    void olderZoneIsDisplayedOnItsReport() {
        Item item = new Item();
        item.setLocation(CampusLocation.LIBRARY);
        assertEquals("Library", item.getLocationDisplay());
    }

    @Test
    void placesThatNeedANameHaveAHint() {
        CampusLocation.grouped().values().forEach(list -> list.forEach(loc ->
                assertEquals(loc.isNeedsDetail(), !loc.getDetailHint().isEmpty(), loc.name())));
    }
}
