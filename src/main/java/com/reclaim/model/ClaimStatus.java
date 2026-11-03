package com.reclaim.model;

/**
 * Lifecycle of a claim on a FOUND item.
 * PENDING   - waiting for an administrator to verify ownership at the office.
 * APPROVED  - an administrator verified ownership; the item was returned.
 * REJECTED  - an administrator rejected it (or another claim was approved).
 * WITHDRAWN - the claimant withdrew it.
 */
public enum ClaimStatus {
    PENDING("Pending verification"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn");

    private final String label;

    ClaimStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ClaimStatus fromString(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
