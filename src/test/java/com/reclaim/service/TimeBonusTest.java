package com.reclaim.service;

import com.reclaim.model.CampusLocation;
import com.reclaim.model.Category;
import com.reclaim.model.Colour;
import com.reclaim.model.Item;
import com.reclaim.model.ItemStatus;
import com.reclaim.model.ItemType;
import com.reclaim.model.Match;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The approved time bonus and how matches are ranked. The base score itself is unchanged. */
class TimeBonusTest {

    private final MatchScorer scorer = new MatchScorer();
    private static final LocalDate DAY = LocalDate.of(2026, 10, 1);
    private static int nextId = 1;

    /** A pair that scores 25 + 20 + 25 + 15 = 85 before the description. */
    private static Item item(ItemType type, LocalDate date, String from, String to) {
        Item item = new Item();
        item.setId(nextId++);
        item.setUserId(type == ItemType.LOST ? 1 : 2);
        item.setType(type);
        item.setCategory(Category.KEYS);
        item.setColour(Colour.SILVER);
        item.setLocation(CampusLocation.RAVI_CANTEEN);
        item.setIncidentDate(date);
        item.setTitle("Keys");
        item.setDescription("Bunch of keys on a ring");
        item.setStatus(ItemStatus.OPEN);
        if (from != null) item.setIncidentStartTime(LocalTime.parse(from));
        if (to != null) item.setIncidentEndTime(LocalTime.parse(to));
        return item;
    }

    private int bonus(String lostFrom, String lostTo, String foundFrom, String foundTo) {
        return scorer.score(item(ItemType.LOST, DAY, lostFrom, lostTo), item(ItemType.FOUND, DAY, foundFrom, foundTo)).getTimeBonus();
    }

    @Test
    void overlappingRangesGetSix() {
        assertEquals(6, bonus("10:00", "12:00", "11:00", "13:00"));
        assertEquals(6, bonus("10:00", "16:00", "11:00", "12:00"), "one range inside the other");
    }

    @Test
    void gapOfExactlyTwoHoursGetsSix() {
        assertEquals(6, bonus("08:00", "09:00", "11:00", "12:00"));
        assertEquals(6, bonus("11:00", "12:00", "08:00", "09:00"), "order does not matter");
    }

    @Test
    void gapOfTwoHoursAndOneMinuteGetsThree() {
        assertEquals(3, bonus("08:00", "09:00", "11:01", "12:00"));
    }

    @Test
    void missingOrUncertainTimeGetsNothing() {
        assertEquals(0, bonus(null, null, "11:00", "12:00"));
        assertEquals(0, bonus("10:00", "11:00", null, null));
        assertEquals(0, bonus(null, null, null, null));
    }

    @Test
    void differentDatesGetNothing() {
        Match m = scorer.score(item(ItemType.LOST, DAY, "10:00", "11:00"), item(ItemType.FOUND, DAY.plusDays(1), "10:00", "11:00"));
        assertEquals(15, m.getDateScore(), "the next day still scores full date points");
        assertEquals(0, m.getTimeBonus());
    }

    @Test
    void bonusIsNotAddedBelowTheThreshold() {
        // Same category (25) and found two days later (12), nothing else: base 37.
        Item lost = item(ItemType.LOST, DAY, "10:00", "11:00");
        Item found = item(ItemType.FOUND, DAY.plusDays(2), "10:00", "11:00");
        found.setColour(Colour.RED);
        found.setLocation(CampusLocation.PARAM_LAB);
        found.setTitle("Unrelated");
        found.setDescription("Something else entirely");
        Match m = scorer.score(lost, found);
        assertEquals(37, m.getBaseScore());
        assertEquals(0, m.getTimeBonus());
        assertFalse(scorer.isPotentialMatch(m));
    }

    @Test
    void baseScoreOf39IsNotEligibleEvenWithMatchingTimes() {
        Match m = new Match(item(ItemType.LOST, DAY, "10:00", "11:00"), item(ItemType.FOUND, DAY, "10:00", "11:00"));
        m.setCategoryScore(25);
        m.setDateScore(12);
        m.setDescriptionScore(2);
        m.setTimeBonus(6);
        assertEquals(39, m.getBaseScore());
        assertFalse(scorer.isPotentialMatch(m), "eligibility uses the base score only");
    }

    @Test
    void scoreAbove100IsCappedButUncappedIsKept() {
        Match m = scorer.score(item(ItemType.LOST, DAY, "10:00", "11:00"), item(ItemType.FOUND, DAY, "10:30", "11:30"));
        assertEquals(100, m.getBaseScore());
        assertEquals(6, m.getTimeBonus());
        assertEquals(106, m.getUncappedScore());
        assertEquals(100, m.getScore());
        assertEquals("High", m.getConfidence());
    }

    @Test
    void confidenceUsesTheDisplayedScore() {
        Match m = new Match();
        m.setCategoryScore(25);
        m.setColourScore(20);
        m.setDateScore(6);
        m.setTimeBonus(6); // 51 + 6 = 57 -> Medium
        assertEquals("Medium", m.getConfidence());
        m.setTimeBonus(0);
        assertEquals("Low", m.getConfidence());
    }

    @Test
    void rankingUsesTheUncappedScoreThenTheNewestReport() {
        MatchingService service = new MatchingService(null, scorer);
        Item lost = item(ItemType.LOST, DAY, "10:00", "11:00");
        Item withBonus = item(ItemType.FOUND, DAY, "10:00", "11:00");   // 100 + 6
        Item noBonus = item(ItemType.FOUND, DAY, null, null);           // 100
        Item olderTwin = item(ItemType.FOUND, DAY, null, null);          // 100, higher id = newer
        List<Item> pool = new ArrayList<>(List.of(noBonus, olderTwin, withBonus));
        List<Match> ranked = service.scoreAgainst(lost, pool);
        assertEquals(3, ranked.size());
        assertSame(withBonus, ranked.get(0).getFoundItem(), "both show 100, but 106 ranks first");
        assertSame(olderTwin, ranked.get(1).getFoundItem(), "tie: the newest report first");
        assertSame(noBonus, ranked.get(2).getFoundItem());
    }

    @Test
    void incompleteFoundReportsWithoutDescriptionAreNotMatched() {
        MatchingService service = new MatchingService(null, scorer);
        Item lost = item(ItemType.LOST, DAY, null, null);
        Item incomplete = item(ItemType.FOUND, DAY, null, null);
        incomplete.setDescription(null);
        incomplete.setComplete(false);
        assertTrue(service.scoreAgainst(lost, List.of(incomplete)).isEmpty());
        assertTrue(service.findMatchesFor(incomplete).isEmpty());
    }
}
