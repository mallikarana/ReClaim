package com.reclaim.service;

import com.reclaim.model.CampusLocation;
import com.reclaim.model.CustodyStatus;
import com.reclaim.model.FinderHandover;
import com.reclaim.model.Item;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.ItemType;
import com.reclaim.model.ReportForm;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Report form rules: time range, location detail, partial Found reports and the handover declaration. */
class ReportValidationTest {

    private final ItemService service = new ItemService(null, null);
    private static final String TODAY = LocalDate.now().toString();

    private static ReportForm full(String type) {
        ReportForm f = new ReportForm();
        f.setType(type);
        f.setTitle("Black wallet");
        f.setCategory("WALLET");
        f.setColour("BLACK");
        f.setLocation("RAVI_CANTEEN");
        f.setIncidentDate(TODAY);
        f.setDescription("Leather wallet with a college ID card");
        f.setTimeUnknown(true);
        if ("FOUND".equals(type)) f.setFinderHandover("NOT_YET");
        return f;
    }

    private Map<String, String> validate(Item item, ReportForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        service.validate(item, form, null, errors);
        return errors;
    }

    private static Item item(ItemType type) {
        Item item = new Item();
        item.setType(type);
        item.setStatus(ItemStatus.OPEN);
        return item;
    }

    // ---- time range -------------------------------------------------

    @Test
    void notSureStoresNoTime() {
        Item item = item(ItemType.LOST);
        assertNull(ItemService.parseTimeRange(item, "10:00", "11:00", true));
        assertNull(item.getIncidentStartTime());
        assertNull(item.getIncidentEndTime());
    }

    @Test
    void bothTimesEmptyIsAllowed() {
        Item item = item(ItemType.LOST);
        assertNull(ItemService.parseTimeRange(item, "", " ", false));
        assertFalse(item.isHasTimeRange());
    }

    @Test
    void oneEndOnlyIsRejected() {
        assertNotNull(ItemService.parseTimeRange(item(ItemType.LOST), "10:00", "", false));
        assertNotNull(ItemService.parseTimeRange(item(ItemType.LOST), "", "11:00", false));
    }

    @Test
    void endBeforeStartIsRejected() {
        assertNotNull(ItemService.parseTimeRange(item(ItemType.LOST), "14:00", "13:59", false));
    }

    @Test
    void validRangeIsStored() {
        Item item = item(ItemType.FOUND);
        assertNull(ItemService.parseTimeRange(item, "14:00", "16:30", false));
        assertEquals(LocalTime.of(14, 0), item.getIncidentStartTime());
        assertEquals(LocalTime.of(16, 30), item.getIncidentEndTime());
        assertNull(ItemService.parseTimeRange(item(ItemType.FOUND), "09:00", "09:00", false), "a single moment is fine");
    }

    // ---- location ---------------------------------------------------

    @Test
    void placesThatNeedANameRequireIt() {
        ReportForm f = full("LOST");
        f.setLocation("HOSTEL");
        assertTrue(validate(item(ItemType.LOST), f).containsKey("locationSpecified"));
        f.setLocationSpecified("Ganga Hostel");
        Item item = item(ItemType.LOST);
        assertTrue(validate(item, f).isEmpty());
        assertEquals("Hostel – Ganga Hostel", item.getLocationDisplay());
    }

    @Test
    void specifiedNameIsDroppedForPlacesWithoutOne() {
        ReportForm f = full("LOST");
        f.setLocationSpecified("ignored");
        Item item = item(ItemType.LOST);
        assertTrue(validate(item, f).isEmpty());
        assertNull(item.getLocationSpecified());
    }

    @Test
    void olderZonesCannotBeChosenForNewReportsButMayBeKept() {
        ReportForm f = full("LOST");
        f.setLocation("LIBRARY");
        assertTrue(validate(item(ItemType.LOST), f).containsKey("location"));
        Map<String, String> errors = new LinkedHashMap<>();
        service.validate(item(ItemType.FOUND), full("FOUND"), CampusLocation.LIBRARY, errors);
        ReportForm keep = full("FOUND");
        keep.setLocation("LIBRARY");
        errors.clear();
        service.validate(item(ItemType.FOUND), keep, CampusLocation.LIBRARY, errors);
        assertFalse(errors.containsKey("location"));
    }

    @Test
    void groupedListHasNoLegacyZones() {
        CampusLocation.grouped().values().forEach(list -> list.forEach(l -> assertFalse(l.isLegacy())));
        assertEquals(9, CampusLocation.grouped().size());
    }

    // ---- lost reports keep all their rules ---------------------------

    @Test
    void lostReportCannotBePartial() {
        ReportForm f = full("LOST");
        f.setDescription(null);
        f.setPartial(true);
        assertTrue(validate(item(ItemType.LOST), f).containsKey("description"));
    }

    // ---- partial found reports --------------------------------------

    @Test
    void partialFoundReportNeedsOnlyTheMinimum() {
        ReportForm f = full("FOUND");
        f.setDescription(null);
        f.setFinderHandover(null);
        f.setPartial(true);
        Item item = item(ItemType.FOUND);
        assertTrue(validate(item, f).isEmpty());
        assertFalse(item.isComplete());
        assertFalse(item.isMatchable(), "no description: kept out of matching");
    }

    @Test
    void partialFoundReportStillNeedsTheMinimumFields() {
        ReportForm f = new ReportForm();
        f.setType("FOUND");
        f.setPartial(true);
        Map<String, String> errors = validate(item(ItemType.FOUND), f);
        assertTrue(errors.keySet().containsAll(java.util.List.of("title", "category", "colour", "location", "incidentDate")));
    }

    @Test
    void fullFoundReportIsComplete() {
        Item item = item(ItemType.FOUND);
        assertTrue(validate(item, full("FOUND")).isEmpty());
        assertTrue(item.isComplete());
        assertTrue(item.isMatchable());
    }

    @Test
    void fullFoundReportMustAnswerTheHandoverQuestion() {
        ReportForm f = full("FOUND");
        f.setFinderHandover(null);
        assertTrue(validate(item(ItemType.FOUND), f).containsKey("finderHandover"));
    }

    // ---- handover declaration ---------------------------------------

    @Test
    void handedOverNeedsRecipientDateTimeAndDeclaration() {
        ReportForm f = full("FOUND");
        f.setFinderHandover("HANDED_OVER");
        Map<String, String> errors = validate(item(ItemType.FOUND), f);
        assertTrue(errors.keySet().containsAll(java.util.List.of("handoverRecipient", "handoverDate", "handoverTime", "declaration")));

        f.setHandoverRecipient("Admin front desk");
        f.setHandoverDate(TODAY);
        f.setHandoverTime("17:30");
        f.setDeclaration(true);
        Item item = item(ItemType.FOUND);
        assertTrue(validate(item, f).isEmpty());
        assertEquals(FinderHandover.HANDED_OVER, item.getFinderHandover());
        assertNull(item.getCustodyStatus(), "the finder can never set official custody");
    }

    @Test
    void handoverCannotBeBeforeTheItemWasFoundOrInTheFuture() {
        ReportForm f = full("FOUND");
        f.setFinderHandover("HANDED_OVER");
        f.setHandoverRecipient("Admin front desk");
        f.setHandoverTime("10:00");
        f.setDeclaration(true);
        f.setIncidentDate(LocalDate.now().minusDays(1).toString());
        f.setHandoverDate(LocalDate.now().minusDays(2).toString());
        assertTrue(validate(item(ItemType.FOUND), f).containsKey("handoverDate"));
        f.setHandoverDate(LocalDate.now().plusDays(1).toString());
        assertTrue(validate(item(ItemType.FOUND), f).containsKey("handoverDate"));
    }

    @Test
    void notYetClearsHandoverDetails() {
        ReportForm f = full("FOUND");
        f.setHandoverRecipient("someone");
        f.setHandoverDate(TODAY);
        Item item = item(ItemType.FOUND);
        assertTrue(validate(item, f).isEmpty());
        assertNull(item.getHandoverRecipient());
        assertNull(item.getHandoverDate());
    }

    // ---- public notice -----------------------------------------------

    @Test
    void handoverNoticeDependsOnlyOnTheOfficialStatus() {
        Item item = item(ItemType.FOUND);
        item.setFinderHandover(FinderHandover.HANDED_OVER);
        item.setCustodyStatus(CustodyStatus.AWAITING);
        assertTrue(item.isHandoverPending(), "a declaration alone does not remove the notice");
        item.setCustodyStatus(CustodyStatus.DECLARATION_REJECTED);
        assertTrue(item.isHandoverPending());
        item.setCustodyStatus(CustodyStatus.RECEIVED);
        assertFalse(item.isHandoverPending());
        assertTrue(item.isCustodyVerified());
        assertFalse(item(ItemType.LOST).isHandoverPending());
    }
}
