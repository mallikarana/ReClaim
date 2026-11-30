package com.reclaim.service;

import com.reclaim.model.Colour;
import com.reclaim.model.Item;
import com.reclaim.model.ItemType;
import com.reclaim.model.Match;
import com.reclaim.util.TextSimilarity;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Set;

/**
 * Deterministic, rule-based scoring of one LOST report against one FOUND report.
 *
 * The score is out of 100 and made of five independent parts, exactly the
 * attributes named in the project proposal:
 *
 *   Attribute     Weight  Rule
 *   -----------   ------  -----------------------------------------------------
 *   Category        25    same category = 25, otherwise 0
 *   Colour          20    same colour = 20, similar shade (grey/silver,
 *                         gold/yellow, red/pink, brown/beige) = 10, otherwise
 *                         if either is "multicolour"/"not sure" = 5, else 0
 *   Location        25    same campus zone = 25; different zones but the
 *                         free-text location details share a word = 10
 *   Date            15    found within 0-1 day of loss = 15, <= 3 days = 12,
 *                         <= 7 = 9, <= 14 = 6, <= 30 = 3; found more than a
 *                         day BEFORE it was lost = 0 (impossible)
 *   Description     15    15 x overlap of keywords from title + description
 *
 * Pairs whose base score is at least {@link #MIN_SCORE} are shown as potential
 * matches. Only for those pairs a time bonus is added when both reports were
 * made for the same date and both give a time range:
 *
 *   ranges overlap, or the gap between them is at most 2 hours   +6
 *   gap of more than 2 hours on the same date                    +3
 *   different dates, or either report has no time range           0
 *
 * The bonus never makes a pair eligible, and the displayed score is capped
 * at 100 (see {@link Match#getScore()}).
 * The class has no database or web code, so it is fully unit-tested.
 */
public class MatchScorer {

    public static final int WEIGHT_CATEGORY = 25;
    public static final int WEIGHT_COLOUR = 20;
    public static final int WEIGHT_LOCATION = 25;
    public static final int WEIGHT_DATE = 15;
    public static final int WEIGHT_DESCRIPTION = 15;

    /** Minimum base score for a pair to be reported as a potential match. */
    public static final int MIN_SCORE = 40;

    public static final int TIME_BONUS_CLOSE = 6;
    public static final int TIME_BONUS_SAME_DAY = 3;
    /** Largest gap, in minutes, between two time ranges that still earns the full bonus. */
    public static final long CLOSE_GAP_MINUTES = 120;

    /**
     * Scores a pair of reports. The two arguments may be given in either order;
     * the result always has the LOST report as lostItem and the FOUND report as foundItem.
     */
    public Match score(Item a, Item b) {
        Item lost = a.getType() == ItemType.LOST ? a : b;
        Item found = lost == a ? b : a;

        Match match = new Match(lost, found);
        match.setCategoryScore(categoryScore(lost, found));
        match.setColourScore(colourScore(lost.getColour(), found.getColour()));
        match.setLocationScore(locationScore(lost, found));
        match.setDateScore(dateScore(lost, found));
        match.setDescriptionScore(descriptionScore(lost, found));
        if (match.getBaseScore() >= MIN_SCORE) {
            match.setTimeBonus(timeBonus(lost, found));
        }
        return match;
    }

    /** Eligibility uses the base score only, so the time bonus can never make a pair eligible. */
    public boolean isPotentialMatch(Match match) {
        return match.getBaseScore() >= MIN_SCORE;
    }

    int categoryScore(Item lost, Item found) {
        return lost.getCategory() != null && lost.getCategory() == found.getCategory() ? WEIGHT_CATEGORY : 0;
    }

    int colourScore(Colour lost, Colour found) {
        if (lost == null || found == null) return 0;
        if (lost == found && lost != Colour.OTHER) return WEIGHT_COLOUR;        // exact colour
        if (lost.isUncertain() || found.isUncertain()) return 5;                // can't be sure
        if (lost.getFamily().equals(found.getFamily())) return WEIGHT_COLOUR / 2; // similar shade
        return 0;
    }

    int locationScore(Item lost, Item found) {
        if (lost.getLocation() != null && lost.getLocation() == found.getLocation()) {
            return WEIGHT_LOCATION;
        }
        Set<String> lostWords = TextSimilarity.keywords(lost.getLocationDetails());
        Set<String> foundWords = TextSimilarity.keywords(found.getLocationDetails());
        return TextSimilarity.common(lostWords, foundWords).isEmpty() ? 0 : 10;
    }

    int dateScore(Item lost, Item found) {
        if (lost.getIncidentDate() == null || found.getIncidentDate() == null) return 0;
        long days = ChronoUnit.DAYS.between(lost.getIncidentDate(), found.getIncidentDate());
        if (days < -1) return 0;   // found well before it was lost: cannot be the same item
        if (days <= 1) return WEIGHT_DATE;
        if (days <= 3) return 12;
        if (days <= 7) return 9;
        if (days <= 14) return 6;
        if (days <= 30) return 3;
        return 0;
    }

    int timeBonus(Item lost, Item found) {
        if (!lost.isHasTimeRange() || !found.isHasTimeRange()) return 0;
        if (lost.getIncidentDate() == null || !lost.getIncidentDate().equals(found.getIncidentDate())) return 0;
        // Gap between the two ranges; 0 when they overlap or touch.
        LocalTime laterStart = max(lost.getIncidentStartTime(), found.getIncidentStartTime());
        LocalTime earlierEnd = min(lost.getIncidentEndTime(), found.getIncidentEndTime());
        long gap = Math.max(0, ChronoUnit.MINUTES.between(earlierEnd, laterStart));
        return gap <= CLOSE_GAP_MINUTES ? TIME_BONUS_CLOSE : TIME_BONUS_SAME_DAY;
    }

    private static LocalTime max(LocalTime a, LocalTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalTime min(LocalTime a, LocalTime b) {
        return a.isBefore(b) ? a : b;
    }

    int descriptionScore(Item lost, Item found) {
        Set<String> lostWords = TextSimilarity.keywords(lost.getTitle(), lost.getDescription());
        Set<String> foundWords = TextSimilarity.keywords(found.getTitle(), found.getDescription());
        return (int) Math.round(WEIGHT_DESCRIPTION * TextSimilarity.overlap(lostWords, foundWords));
    }
}
