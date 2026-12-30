package com.moaz.appforge;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class GeminiParserTest {

    @Test
    public void readsTheTextOfTheFirstCandidate() {
        String raw = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"hello\"},{\"text\":\" world\"}],"
                + "\"role\":\"model\"},\"finishReason\":\"STOP\"}]}";
        GeminiParser.Parsed p = GeminiParser.parse(raw);
        assertNull(p.error);
        assertTrue("hello world".equals(p.text));
    }

    @Test
    public void reportsABlockedPrompt() {
        String raw = "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"},\"candidates\":[]}";
        GeminiParser.Parsed p = GeminiParser.parse(raw);
        assertNotNull(p.error);
    }

    @Test
    public void reportsAnEmptyReply() {
        assertNotNull(GeminiParser.parse("{\"candidates\":[]}").error);
        assertNotNull(GeminiParser.parse("").error);
        assertNotNull(GeminiParser.parse("not json at all").error);
    }

    @Test
    public void explainsATruncatedReply() {
        String raw = "{\"candidates\":[{\"content\":{\"parts\":[]},\"finishReason\":\"MAX_TOKENS\"}]}";
        GeminiParser.Parsed p = GeminiParser.parse(raw);
        assertNotNull(p.error);
        assertTrue(p.error.contains("\u0627\u062A\u0642\u0637\u0639"));
    }

    @Test
    public void reportsASafetyStopWithNoText() {
        String raw = "{\"candidates\":[{\"content\":{\"parts\":[]},\"finishReason\":\"SAFETY\"}]}";
        assertNotNull(GeminiParser.parse(raw).error);
    }
}
