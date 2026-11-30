package com.reclaim.model;

import com.reclaim.util.DateUtil;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * JavaBean for a row of the {@code items} table: one LOST or FOUND report.
 * The getters are used by the JSP pages through Expression Language.
 *
 * Private ownership details are deliberately NOT part of this bean: they are
 * stored in a separate table and loaded only by the admin module.
 */
public class Item implements Serializable {

    private static final long serialVersionUID = 2L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private int id;
    private int userId;
    private ItemType type;
    private String title;
    private Category category;
    private String description;
    private Colour colour;
    private CampusLocation location;
    private String locationSpecified;
    private String locationDetails;
    private LocalDate incidentDate;
    private LocalTime incidentStartTime;
    private LocalTime incidentEndTime;
    private String imagePath;
    private ItemStatus status;
    private boolean complete = true;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String reporterName;

    // Finder's declaration (FOUND reports)
    private FinderHandover finderHandover;
    private String handoverRecipient;
    private LocalDate handoverDate;
    private LocalTime handoverTime;
    private LocalDateTime handoverDeclaredAt;

    // Administrator's verification (FOUND reports)
    private CustodyStatus custodyStatus;
    private Integer custodyVerifiedBy;
    private String custodyVerifiedByName;
    private LocalDateTime custodyVerifiedAt;
    private String custodyNote;

    public Item() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public ItemType getType() {
        return type;
    }

    public void setType(ItemType type) {
        this.type = type;
    }

    public boolean isLost() {
        return type == ItemType.LOST;
    }

    public boolean isFound() {
        return type == ItemType.FOUND;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    /** May be null only for an incomplete Found report. */
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Colour getColour() {
        return colour;
    }

    public void setColour(Colour colour) {
        this.colour = colour;
    }

    public CampusLocation getLocation() {
        return location;
    }

    public void setLocation(CampusLocation location) {
        this.location = location;
    }

    public String getLocationSpecified() {
        return locationSpecified;
    }

    public void setLocationSpecified(String locationSpecified) {
        this.locationSpecified = locationSpecified;
    }

    /** Full place name, e.g. "Hostel – Ganga Hostel". */
    public String getLocationDisplay() {
        if (location == null) return "";
        if (locationSpecified == null || locationSpecified.isBlank()) return location.getLabel();
        return location.getLabel() + " – " + locationSpecified;
    }

    public String getLocationDetails() {
        return locationDetails;
    }

    public void setLocationDetails(String locationDetails) {
        this.locationDetails = locationDetails;
    }

    public LocalDate getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(LocalDate incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getIncidentDateFormatted() {
        return DateUtil.formatDate(incidentDate);
    }

    public LocalTime getIncidentStartTime() {
        return incidentStartTime;
    }

    public void setIncidentStartTime(LocalTime incidentStartTime) {
        this.incidentStartTime = incidentStartTime;
    }

    public LocalTime getIncidentEndTime() {
        return incidentEndTime;
    }

    public void setIncidentEndTime(LocalTime incidentEndTime) {
        this.incidentEndTime = incidentEndTime;
    }

    /** True when the reporter gave an approximate time range (both ends). */
    public boolean isHasTimeRange() {
        return incidentStartTime != null && incidentEndTime != null;
    }

    /** "2:00 PM – 4:30 PM", or "" when no time range was given. */
    public String getIncidentTimeRange() {
        if (!isHasTimeRange()) return "";
        return incidentStartTime.format(TIME) + " – " + incidentEndTime.format(TIME);
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public boolean isHasImage() {
        return imagePath != null && !imagePath.isBlank();
    }

    public ItemStatus getStatus() {
        return status;
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
    }

    public boolean isOpen() {
        return status == ItemStatus.OPEN;
    }

    /** False for a Found report that was published before all details were given. */
    public boolean isComplete() {
        return complete;
    }

    public void setComplete(boolean complete) {
        this.complete = complete;
    }

    /**
     * Matching compares category, colour, location, date and description.
     * An incomplete Found report without a description is left out until completed.
     */
    public boolean isMatchable() {
        return description != null && !description.isBlank();
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedAtFormatted() {
        return DateUtil.formatDateTime(createdAt);
    }

    public String getCreatedAgo() {
        return DateUtil.timeAgo(createdAt);
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public FinderHandover getFinderHandover() {
        return finderHandover;
    }

    public void setFinderHandover(FinderHandover finderHandover) {
        this.finderHandover = finderHandover;
    }

    public boolean isFinderDeclaredHandover() {
        return finderHandover == FinderHandover.HANDED_OVER;
    }

    public String getHandoverRecipient() {
        return handoverRecipient;
    }

    public void setHandoverRecipient(String handoverRecipient) {
        this.handoverRecipient = handoverRecipient;
    }

    public LocalDate getHandoverDate() {
        return handoverDate;
    }

    public void setHandoverDate(LocalDate handoverDate) {
        this.handoverDate = handoverDate;
    }

    public String getHandoverDateFormatted() {
        return DateUtil.formatDate(handoverDate);
    }

    public LocalTime getHandoverTime() {
        return handoverTime;
    }

    public void setHandoverTime(LocalTime handoverTime) {
        this.handoverTime = handoverTime;
    }

    public String getHandoverTimeFormatted() {
        return handoverTime == null ? "" : handoverTime.format(TIME);
    }

    public LocalDateTime getHandoverDeclaredAt() {
        return handoverDeclaredAt;
    }

    public void setHandoverDeclaredAt(LocalDateTime handoverDeclaredAt) {
        this.handoverDeclaredAt = handoverDeclaredAt;
    }

    public String getHandoverDeclaredAtFormatted() {
        return DateUtil.formatDateTime(handoverDeclaredAt);
    }

    public CustodyStatus getCustodyStatus() {
        return custodyStatus;
    }

    public void setCustodyStatus(CustodyStatus custodyStatus) {
        this.custodyStatus = custodyStatus;
    }

    /** True only after an administrator confirmed the office has the item. */
    public boolean isCustodyVerified() {
        return custodyStatus == CustodyStatus.RECEIVED;
    }

    /**
     * The public "not yet officially handed over" notice: shown on every
     * active Found report the office has not confirmed receiving.
     */
    public boolean isHandoverPending() {
        return isFound() && status != ItemStatus.CLOSED && !isCustodyVerified();
    }

    public Integer getCustodyVerifiedBy() {
        return custodyVerifiedBy;
    }

    public void setCustodyVerifiedBy(Integer custodyVerifiedBy) {
        this.custodyVerifiedBy = custodyVerifiedBy;
    }

    public String getCustodyVerifiedByName() {
        return custodyVerifiedByName;
    }

    public void setCustodyVerifiedByName(String custodyVerifiedByName) {
        this.custodyVerifiedByName = custodyVerifiedByName;
    }

    public LocalDateTime getCustodyVerifiedAt() {
        return custodyVerifiedAt;
    }

    public void setCustodyVerifiedAt(LocalDateTime custodyVerifiedAt) {
        this.custodyVerifiedAt = custodyVerifiedAt;
    }

    public String getCustodyVerifiedAtFormatted() {
        return DateUtil.formatDateTime(custodyVerifiedAt);
    }

    public String getCustodyNote() {
        return custodyNote;
    }

    public void setCustodyNote(String custodyNote) {
        this.custodyNote = custodyNote;
    }
}
