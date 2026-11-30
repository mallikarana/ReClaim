package com.reclaim.model;

/**
 * Official custody of a FOUND item, set only by an administrator.
 * AWAITING             - the office has not confirmed receiving the item.
 * RECEIVED             - an administrator confirmed the item is at the office.
 * DECLARATION_REJECTED - the finder said it was handed over, but the office
 *                        could not confirm it; the finder must hand it in.
 */
public enum CustodyStatus {
    AWAITING("Awaiting handover"),
    RECEIVED("Received by the office"),
    DECLARATION_REJECTED("Handover not confirmed");

    private final String label;

    CustodyStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CustodyStatus fromString(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
