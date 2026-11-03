package com.reclaim.model;

import java.time.format.DateTimeFormatter;

/**
 * The raw values of the report form, exactly as typed. The servlet fills it
 * from the request, ItemService validates it, and the JSP uses it to re-fill
 * the form after a validation error (or when editing a Found report).
 */
public class ReportForm {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private String type;
    private String title;
    private String category;
    private String description;
    private String colour;
    private String location;
    private String locationSpecified;
    private String locationDetails;
    private String incidentDate;
    private String startTime;
    private String endTime;
    private boolean timeUnknown;
    private String finderHandover;
    private String handoverRecipient;
    private String handoverDate;
    private String handoverTime;
    private boolean declaration;
    private String privateDetails;
    /** True when the finder chose "Publish as incomplete" (Found reports only). */
    private boolean partial;

    /** Pre-fills the form from an existing Found report, for editing. */
    public static ReportForm fromItem(Item item) {
        ReportForm f = new ReportForm();
        f.type = item.getType().name();
        f.title = item.getTitle();
        f.category = item.getCategory().name();
        f.description = item.getDescription();
        f.colour = item.getColour().name();
        f.location = item.getLocation().name();
        f.locationSpecified = item.getLocationSpecified();
        f.locationDetails = item.getLocationDetails();
        f.incidentDate = item.getIncidentDate() == null ? null : item.getIncidentDate().toString();
        f.startTime = item.getIncidentStartTime() == null ? null : item.getIncidentStartTime().format(HH_MM);
        f.endTime = item.getIncidentEndTime() == null ? null : item.getIncidentEndTime().format(HH_MM);
        f.timeUnknown = !item.isHasTimeRange();
        f.finderHandover = item.getFinderHandover() == null ? null : item.getFinderHandover().name();
        f.handoverRecipient = item.getHandoverRecipient();
        f.handoverDate = item.getHandoverDate() == null ? null : item.getHandoverDate().toString();
        f.handoverTime = item.getHandoverTime() == null ? null : item.getHandoverTime().format(HH_MM);
        f.declaration = item.isFinderDeclaredHandover();
        return f;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getColour() {
        return colour;
    }

    public void setColour(String colour) {
        this.colour = colour;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getLocationSpecified() {
        return locationSpecified;
    }

    public void setLocationSpecified(String locationSpecified) {
        this.locationSpecified = locationSpecified;
    }

    public String getLocationDetails() {
        return locationDetails;
    }

    public void setLocationDetails(String locationDetails) {
        this.locationDetails = locationDetails;
    }

    public String getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(String incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public boolean isTimeUnknown() {
        return timeUnknown;
    }

    public void setTimeUnknown(boolean timeUnknown) {
        this.timeUnknown = timeUnknown;
    }

    public String getFinderHandover() {
        return finderHandover;
    }

    public void setFinderHandover(String finderHandover) {
        this.finderHandover = finderHandover;
    }

    public String getHandoverRecipient() {
        return handoverRecipient;
    }

    public void setHandoverRecipient(String handoverRecipient) {
        this.handoverRecipient = handoverRecipient;
    }

    public String getHandoverDate() {
        return handoverDate;
    }

    public void setHandoverDate(String handoverDate) {
        this.handoverDate = handoverDate;
    }

    public String getHandoverTime() {
        return handoverTime;
    }

    public void setHandoverTime(String handoverTime) {
        this.handoverTime = handoverTime;
    }

    public boolean isDeclaration() {
        return declaration;
    }

    public void setDeclaration(boolean declaration) {
        this.declaration = declaration;
    }

    public String getPrivateDetails() {
        return privateDetails;
    }

    public void setPrivateDetails(String privateDetails) {
        this.privateDetails = privateDetails;
    }

    public boolean isPartial() {
        return partial;
    }

    public void setPartial(boolean partial) {
        this.partial = partial;
    }
}
