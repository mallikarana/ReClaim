package com.reclaim.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The bell's JSON must stay valid and safe whatever text a report title contains. */
class NotificationJsonTest {

    @Test
    void quotesAndEscapesText() {
        assertEquals("null", NotificationServlet.quote(null));
        assertEquals("\"plain\"", NotificationServlet.quote("plain"));
        assertEquals("\"say \\\"hi\\\"\"", NotificationServlet.quote("say \"hi\""));
        assertEquals("\"a\\\\b\"", NotificationServlet.quote("a\\b"));
        assertEquals("\"line1\\nline2\"", NotificationServlet.quote("line1\nline2"));
        assertEquals("\"\\u003cscript>\"", NotificationServlet.quote("<script>"));
        assertEquals("\"\\u0001\"", NotificationServlet.quote("\u0001"));
    }
}
