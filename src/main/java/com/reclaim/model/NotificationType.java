package com.reclaim.model;

/**
 * The events that create an in-app notification (Phase III report scope).
 * Each constant carries the icon shown next to it in the bell and on the
 * notifications page.
 */
public enum NotificationType {
    /** A new potential lost/found match for one of the user's reports. */
    MATCH_FOUND("zap"),
    /** A claim was submitted on a found item (sent to administrators). */
    CLAIM_SUBMITTED("help"),
    /** A claimant withdrew a pending claim (sent to administrators). */
    CLAIM_WITHDRAWN("help"),
    /** The office approved the claimant's claim. */
    CLAIM_APPROVED("check"),
    /** The office rejected the claimant's claim. */
    CLAIM_REJECTED("x-circle"),
    /** A status change on the user's own report (custody, resolved, closed, re-opened). */
    REPORT_STATUS("refresh");

    private final String icon;

    NotificationType(String icon) {
        this.icon = icon;
    }

    public String getIcon() {
        return icon;
    }

    public String getName() {
        return name();
    }

    /** Lenient parsing; unknown values fall back to REPORT_STATUS so old rows still display. */
    public static NotificationType fromString(String value) {
        if (value != null) {
            for (NotificationType t : values()) {
                if (t.name().equalsIgnoreCase(value.trim())) return t;
            }
        }
        return REPORT_STATUS;
    }
}
