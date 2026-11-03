package com.reclaim.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Campus places a report can be tied to, grouped as on the GEU campus map.
 * A fixed list (instead of free text) lets the matching algorithm compare
 * locations exactly. Places marked "specify" need a short name as well
 * (e.g. which hostel), stored in Item.locationSpecified.
 *
 * The constants are stored in the database by name, so existing names must
 * never be renamed. Older zones that are no longer offered on the form are
 * kept as "legacy" so that existing reports still display correctly.
 */
public enum CampusLocation {

    // A. Main Gates
    GEU_MAIN_GATE_1("GEU Main Gate – 1", Group.MAIN_GATES, false),
    GEU_MAIN_GATE_2("GEU Main Gate – 2", Group.MAIN_GATES, false),
    CS_IT_GATE("CS/IT Gate", Group.MAIN_GATES, false),

    // B. Academic and Department Blocks
    CS_IT_BLOCK("CS/IT Block", Group.ACADEMIC, false),
    ADMIN_BTECH_BLOCK("Admin Block / B.Tech Block", Group.ACADEMIC, false),
    KP_NAUTIYAL_BLOCK("K.P. Nautiyal Block", Group.ACADEMIC, false),
    MECHANICAL_BLOCK("Mechanical Block", Group.ACADEMIC, false),
    CIVIL_BLOCK("Civil Block", Group.ACADEMIC, false),
    OLD_MCA_BLOCK("Old MCA Block", Group.ACADEMIC, false),

    // C. Computer Labs
    PARAM_LAB("Param Lab", Group.LABS, false),
    ARYABHATTA_LAB("Aryabhatta Lab", Group.LABS, false),
    OTHER_COMPUTER_LAB("Other Computer Lab", Group.LABS, true),

    // D. Cafeteria and Food Outlets
    RAVI_CANTEEN("Ravi Canteen", Group.FOOD, false),
    HAPPINESS_HUT("Happiness Hut", Group.FOOD, false),
    QUICK_BITES("Quick Bites", Group.FOOD, false),

    // E. Libraries
    DIGITAL_LIBRARY("Digital Library", Group.LIBRARIES, false),
    OTHER_LIBRARY("Other Library", Group.LIBRARIES, true),

    // F. Sports Area
    BASKETBALL_COURT("Basketball Court", Group.SPORTS, false),
    BADMINTON_COURT("Badminton Court", Group.SPORTS, false),
    GEU_MAIN_GROUND("GEU Main Ground", Group.SPORTS, false),

    // G. Accommodation (existing constant, kept)
    HOSTEL("Hostel", Group.ACCOMMODATION, true),

    // H. Other Campus Facilities (AUDITORIUM and PARKING are existing constants)
    SILVER_JUBILEE_CENTRE("Silver Jubilee Convention Centre", Group.FACILITIES, false),
    AUDITORIUM("Auditorium", Group.FACILITIES, true),
    PARKING("Parking Area", Group.FACILITIES, true),

    // I. Other (existing constant, kept)
    OTHER("Other Campus Location", Group.OTHER, true),

    // Earlier zones: no longer offered on the form, still readable on old reports.
    MAIN_GATE("Main Gate / Security", Group.LEGACY, false),
    ACADEMIC_BLOCK("Academic Block / Classrooms", Group.LEGACY, false),
    COMPUTER_LAB("Computer Labs", Group.LEGACY, false),
    LIBRARY("Library", Group.LEGACY, false),
    CAFETERIA("Cafeteria / Food Court", Group.LEGACY, false),
    ADMIN_BLOCK("Administrative Block", Group.LEGACY, false),
    SPORTS_COMPLEX("Sports Ground / Gym", Group.LEGACY, false),
    TRANSPORT("Bus Stop / University Transport", Group.LEGACY, false);

    /** Headings of the grouped drop-down list, in display order. */
    public enum Group {
        MAIN_GATES("A. Main Gates"),
        ACADEMIC("B. Academic and Department Blocks"),
        LABS("C. Computer Labs"),
        FOOD("D. Cafeteria and Food Outlets"),
        LIBRARIES("E. Libraries"),
        SPORTS("F. Sports Area"),
        ACCOMMODATION("G. Accommodation"),
        FACILITIES("H. Other Campus Facilities"),
        OTHER("I. Other"),
        LEGACY("Earlier locations");

        private final String label;

        Group(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final String label;
    private final Group group;
    private final boolean needsDetail;

    CampusLocation(String label, Group group, boolean needsDetail) {
        this.label = label;
        this.group = group;
        this.needsDetail = needsDetail;
    }

    public String getLabel() {
        return label;
    }

    public String getName() {
        return name();
    }

    public Group getGroup() {
        return group;
    }

    /** True when the reporter must also name the place, e.g. which hostel. */
    public boolean isNeedsDetail() {
        return needsDetail;
    }

    /** Legacy zones are only shown on old reports, never offered for new ones. */
    public boolean isLegacy() {
        return group == Group.LEGACY;
    }

    /** Hint shown in the "specify" box for this place. */
    public String getDetailHint() {
        return switch (this) {
            case OTHER_COMPUTER_LAB -> "Name of the computer lab";
            case OTHER_LIBRARY -> "Name of the library";
            case HOSTEL -> "Name of the hostel";
            case AUDITORIUM -> "Which auditorium";
            case PARKING -> "Exact parking area";
            case OTHER -> "Describe the location";
            default -> "";
        };
    }

    /** Selectable places grouped under their headings, for the report form and filters. */
    public static Map<Group, List<CampusLocation>> grouped() {
        Map<Group, List<CampusLocation>> groups = new LinkedHashMap<>();
        for (CampusLocation location : values()) {
            if (!location.isLegacy()) {
                groups.computeIfAbsent(location.group, g -> new ArrayList<>()).add(location);
            }
        }
        groups.replaceAll((g, list) -> Collections.unmodifiableList(list));
        return Collections.unmodifiableMap(groups);
    }

    public static CampusLocation fromString(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
