package com.reclaim.service;

import com.reclaim.dao.ItemDAO;
import com.reclaim.exception.ValidationException;
import com.reclaim.model.CampusLocation;
import com.reclaim.model.Category;
import com.reclaim.model.Colour;
import com.reclaim.model.CustodyStatus;
import com.reclaim.model.FinderHandover;
import com.reclaim.model.Item;
import com.reclaim.model.ItemFilter;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.ItemType;
import com.reclaim.model.ReportForm;
import com.reclaim.util.ValidationUtil;
import jakarta.servlet.http.Part;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Business logic for Module 2: creating and managing lost / found reports,
 * plus the queries used by the Browse page (Module 3).
 *
 * Found reports may be published while incomplete (e.g. found near closing
 * time). The minimum for publishing is: item name, category, colour, campus
 * location and the date found - the fields every report card shows. A missing
 * description keeps the report out of matching until it is completed.
 */
public class ItemService {

    /** Reports older than this are rejected - the matching would not be useful anyway. */
    public static final int MAX_AGE_DAYS = 365;

    private final ItemDAO itemDAO;
    private final ImageStorageService imageStorage;

    public ItemService() {
        this(new ItemDAO(), new ImageStorageService());
    }

    public ItemService(ItemDAO itemDAO, ImageStorageService imageStorage) {
        this.itemDAO = itemDAO;
        this.imageStorage = imageStorage;
    }

    /**
     * Validates the report form, stores the optional photo and saves the report.
     * New reports always start with status OPEN; Found reports start AWAITING
     * official custody.
     */
    public Item createReport(int userId, ReportForm form, Part image) throws ValidationException {
        Item item = new Item();
        item.setUserId(userId);
        item.setType(ItemType.fromString(form.getType()));
        item.setStatus(ItemStatus.OPEN);
        Map<String, String> errors = new LinkedHashMap<>();
        if (item.getType() == null) {
            errors.put("type", "Choose whether you lost or found this item.");
        }
        validate(item, form, null, errors);

        String privateDetails = null;
        if (item.isLost()) {
            privateDetails = ValidationUtil.clean(form.getPrivateDetails());
            if (privateDetails != null && privateDetails.length() > 1000) {
                errors.put("privateDetails", "Private details must be at most 1000 characters.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        if (item.isFound()) {
            item.setCustodyStatus(CustodyStatus.AWAITING);
        }

        // Save the photo only after the form is valid, so invalid forms leave no orphan files.
        String storedImage = imageStorage.store(image);
        item.setImagePath(storedImage);
        try {
            itemDAO.create(item, privateDetails);
        } catch (RuntimeException e) {
            imageStorage.delete(storedImage);
            throw e;
        }
        return item;
    }

    /**
     * The finder completes or corrects their own Found report. Allowed only
     * while it is open and the office has not officially received the item.
     */
    public Item updateFoundReport(int userId, int itemId, ReportForm form, Part image) throws ValidationException {
        Item existing = itemDAO.findById(itemId);
        if (!canEdit(existing, userId)) {
            throw new ValidationException("edit", "You can only edit your own open Found reports that the office has not received yet.");
        }
        Item item = new Item();
        item.setId(itemId);
        item.setUserId(userId);
        item.setType(ItemType.FOUND);
        item.setStatus(ItemStatus.OPEN);
        Map<String, String> errors = new LinkedHashMap<>();
        validate(item, form, existing.getLocation(), errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        boolean declarationChanged = existing.getFinderHandover() != item.getFinderHandover()
                || !Objects.equals(existing.getHandoverRecipient(), item.getHandoverRecipient())
                || !Objects.equals(existing.getHandoverDate(), item.getHandoverDate())
                || !Objects.equals(existing.getHandoverTime(), item.getHandoverTime());

        String newImage = imageStorage.store(image);
        item.setImagePath(newImage != null ? newImage : existing.getImagePath());
        boolean updated;
        try {
            updated = itemDAO.updateFoundReport(item, declarationChanged);
        } catch (RuntimeException e) {
            imageStorage.delete(newImage);
            throw e;
        }
        if (!updated) {
            imageStorage.delete(newImage);
            throw new ValidationException("edit", "This report can no longer be edited.");
        }
        if (newImage != null && existing.isHasImage()) {
            imageStorage.delete(existing.getImagePath());
        }
        return item;
    }

    /** Only the finder may edit, and only an open Found report not yet received by the office. */
    public boolean canEdit(Item item, int userId) {
        return item != null && item.getUserId() == userId && item.isFound() && item.isOpen()
                && !item.isCustodyVerified();
    }

    /**
     * Checks every field and copies the cleaned values into the item.
     * @param keepLocation an older location the report already has, which may
     *                     be kept when editing even if it is no longer offered
     */
    void validate(Item item, ReportForm form, CampusLocation keepLocation, Map<String, String> errors) {
        // Partial publishing is a Found-report exception only.
        boolean partial = form.isPartial() && item.isFound();

        item.setTitle(ValidationUtil.clean(form.getTitle()));
        item.setCategory(Category.fromString(form.getCategory()));
        item.setColour(Colour.fromString(form.getColour()));
        item.setLocation(CampusLocation.fromString(form.getLocation()));
        item.setLocationDetails(ValidationUtil.clean(form.getLocationDetails()));

        if (!ValidationUtil.lengthBetween(item.getTitle(), 3, 100)) {
            errors.put("title", "Give the item a short name (3-100 characters), e.g. \"Black Samsung phone\".");
        }
        if (item.getCategory() == null) {
            errors.put("category", "Select a category.");
        }
        if (item.getColour() == null) {
            errors.put("colour", "Select the main colour.");
        }
        validateLocation(item, form, keepLocation, errors);
        if (item.getLocationDetails() != null && item.getLocationDetails().length() > 150) {
            errors.put("locationDetails", "Location details must be at most 150 characters.");
        }
        String dateError = parseIncidentDate(item, form.getIncidentDate());
        if (dateError != null) {
            errors.put("incidentDate", dateError);
        }
        String timeError = parseTimeRange(item, form.getStartTime(), form.getEndTime(), form.isTimeUnknown());
        if (timeError != null) {
            errors.put("incidentTime", timeError);
        }

        String description = ValidationUtil.clean(form.getDescription());
        String descriptionError = ValidationUtil.checkDescription(description, partial);
        if (descriptionError != null) {
            errors.put("description", descriptionError);
        }
        item.setDescription(description);

        if (item.isFound()) {
            validateHandover(item, form, partial, errors);
            // Complete = everything a full report needs has been given.
            item.setComplete(item.getDescription() != null && item.getFinderHandover() != null);
        } else {
            item.setComplete(true);
        }
    }

    private void validateLocation(Item item, ReportForm form, CampusLocation keepLocation, Map<String, String> errors) {
        CampusLocation location = item.getLocation();
        if (location == null || (location.isLegacy() && location != keepLocation)) {
            errors.put("location", "Select where on campus it happened.");
            item.setLocationSpecified(null);
            return;
        }
        String specified = ValidationUtil.clean(form.getLocationSpecified());
        if (location.isNeedsDetail()) {
            if (!ValidationUtil.lengthBetween(specified, 2, 100)) {
                errors.put("locationSpecified", location.getDetailHint() + " is required (2-100 characters).");
            }
            item.setLocationSpecified(specified);
        } else {
            item.setLocationSpecified(null);
        }
    }

    /**
     * The finder's declaration. "Handed over" needs the receiving person,
     * date, time and the signed declaration; "not yet" clears those fields.
     * Official custody is never set here - only an administrator can.
     */
    private void validateHandover(Item item, ReportForm form, boolean partial, Map<String, String> errors) {
        FinderHandover handover = FinderHandover.fromString(form.getFinderHandover());
        item.setFinderHandover(handover);
        if (handover == null) {
            if (!partial) {
                errors.put("finderHandover", "Tell us whether you have handed the item over to the office.");
            }
            return;
        }
        if (handover == FinderHandover.NOT_YET) {
            item.setHandoverRecipient(null);
            item.setHandoverDate(null);
            item.setHandoverTime(null);
            return;
        }
        String recipient = ValidationUtil.clean(form.getHandoverRecipient());
        if (!ValidationUtil.lengthBetween(recipient, 2, 100)) {
            errors.put("handoverRecipient", "Enter the name of the person or office you handed it to (2-100 characters).");
        }
        item.setHandoverRecipient(recipient);
        LocalDate date = null;
        try {
            String raw = ValidationUtil.clean(form.getHandoverDate());
            date = raw == null ? null : LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            // reported below
        }
        if (date == null) {
            errors.put("handoverDate", "Enter the handover date.");
        } else if (date.isAfter(LocalDate.now())) {
            errors.put("handoverDate", "The handover date cannot be in the future.");
        } else if (item.getIncidentDate() != null && date.isBefore(item.getIncidentDate())) {
            errors.put("handoverDate", "The handover date cannot be before the date you found it.");
        }
        item.setHandoverDate(date);
        LocalTime time = parseTime(form.getHandoverTime());
        if (time == null) {
            errors.put("handoverTime", "Enter the approximate handover time.");
        }
        item.setHandoverTime(time);
        if (!form.isDeclaration()) {
            errors.put("declaration", "Confirm the declaration to state that you handed the item over.");
        }
    }

    private String parseIncidentDate(Item item, String value) {
        String cleaned = ValidationUtil.clean(value);
        if (cleaned == null) {
            return "Enter the date.";
        }
        LocalDate date;
        try {
            date = LocalDate.parse(cleaned);
        } catch (DateTimeParseException e) {
            return "Enter a valid date.";
        }
        LocalDate today = LocalDate.now();
        if (date.isAfter(today)) {
            return "The date cannot be in the future.";
        }
        if (date.isBefore(today.minusDays(MAX_AGE_DAYS))) {
            return "The date must be within the last 12 months.";
        }
        item.setIncidentDate(date);
        return null;
    }

    /**
     * Optional approximate time range. "Not sure" stores no time at all.
     * Otherwise both ends are needed and the end cannot be before the start.
     * @return an error message, or null when acceptable
     */
    static String parseTimeRange(Item item, String start, String end, boolean notSure) {
        item.setIncidentStartTime(null);
        item.setIncidentEndTime(null);
        if (notSure) {
            return null;
        }
        String s = ValidationUtil.clean(start);
        String e = ValidationUtil.clean(end);
        if (s == null && e == null) {
            return null; // the time range is optional
        }
        LocalTime from = parseTime(s);
        LocalTime to = parseTime(e);
        if (from == null || to == null) {
            return "Enter both a start and an end time, or tick \"I'm not sure of the approximate time\".";
        }
        if (to.isBefore(from)) {
            return "The end time cannot be earlier than the start time.";
        }
        item.setIncidentStartTime(from);
        item.setIncidentEndTime(to);
        return null;
    }

    private static LocalTime parseTime(String value) {
        String cleaned = ValidationUtil.clean(value);
        if (cleaned == null) return null;
        try {
            return LocalTime.parse(cleaned).withSecond(0).withNano(0);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public Item findById(int id) {
        return itemDAO.findById(id);
    }

    public List<Item> findByUser(int userId) {
        return itemDAO.findByUser(userId);
    }

    public List<Item> browse(ItemFilter filter) {
        return itemDAO.search(filter);
    }

    public List<Item> recentOpen(int limit) {
        return itemDAO.findRecentOpen(limit);
    }

    public Map<String, Integer> countByUser(int userId) {
        return itemDAO.countByUser(userId);
    }

    public Map<String, Integer> campusCounts() {
        return itemDAO.campusCounts();
    }

    /**
     * Lets the owner mark a report as Resolved / Closed (or re-open it).
     * A Found report is resolved only by an administrator after verifying the
     * owner, and once the office holds the item only the office changes it.
     */
    public void updateStatus(int itemId, int userId, String status) throws ValidationException {
        ItemStatus newStatus = ItemStatus.fromString(status);
        if (newStatus == null) {
            throw new ValidationException("status", "Unknown status.");
        }
        Item item = itemDAO.findById(itemId);
        if (item == null || item.getUserId() != userId) {
            throw new ValidationException("status", "You can only update your own reports.");
        }
        if (item.isFound()) {
            if (item.isCustodyVerified()) {
                throw new ValidationException("status", "The Lost & Found office now holds this item, so only the office can change this report.");
            }
            if (newStatus == ItemStatus.RESOLVED) {
                throw new ValidationException("status", "A found item is returned to its owner by the Lost & Found office, which then resolves the report.");
            }
        }
        if (!itemDAO.updateStatus(itemId, userId, newStatus)) {
            throw new ValidationException("status", "You can only update your own reports.");
        }
    }
}
