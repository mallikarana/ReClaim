package com.reclaim.model;

/**
 * What the finder declares about handing a FOUND item to the college office.
 * This is only the finder's claim: official custody is recorded separately
 * by an administrator (see {@link CustodyStatus}).
 */
public enum FinderHandover {
    NOT_YET("Not handed over yet"),
    HANDED_OVER("Handed over to the office");

    private final String label;

    FinderHandover(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static FinderHandover fromString(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
