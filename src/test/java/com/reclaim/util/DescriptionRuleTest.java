package com.reclaim.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** "Description (minimum 10 characters)": counted after trimming spaces at both ends. */
class DescriptionRuleTest {

    @Test
    void emptyIsRejected() {
        assertNotNull(ValidationUtil.checkDescription(null, false));
        assertNotNull(ValidationUtil.checkDescription("", false));
    }

    @Test
    void whitespaceOnlyIsRejected() {
        assertNotNull(ValidationUtil.checkDescription("            ", false));
        assertNotNull(ValidationUtil.checkDescription(" \t \n ", false));
    }

    @Test
    void nineCharactersAreRejected() {
        assertNotNull(ValidationUtil.checkDescription("123456789", false));
    }

    @Test
    void exactlyTenCharactersAreAccepted() {
        assertNull(ValidationUtil.checkDescription("1234567890", false));
    }

    @Test
    void longerDescriptionsAreAccepted() {
        assertNull(ValidationUtil.checkDescription("Black leather wallet with two cards", false));
    }

    @Test
    void surroundingSpacesDoNotCount() {
        assertNotNull(ValidationUtil.checkDescription("   123456789   ", false)); // 9 after trimming
        assertNull(ValidationUtil.checkDescription("   1234567890   ", false)); // 10 after trimming
    }

    @Test
    void moreThan1000CharactersAreRejected() {
        assertNotNull(ValidationUtil.checkDescription("x".repeat(1001), false));
        assertNull(ValidationUtil.checkDescription("x".repeat(1000), false));
    }

    @Test
    void incompleteFoundReportMayLeaveItOutButNotGiveTooLittle() {
        assertNull(ValidationUtil.checkDescription(null, true));
        assertNull(ValidationUtil.checkDescription("   ", true));
        assertNotNull(ValidationUtil.checkDescription("short", true));
    }
}
