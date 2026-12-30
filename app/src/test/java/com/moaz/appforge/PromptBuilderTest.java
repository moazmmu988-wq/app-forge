package com.moaz.appforge;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PromptBuilderTest {

    @Test
    public void buildsTheGeminiRequestBody() throws Exception {
        String body = PromptBuilder.requestBody("\u0627\u0628\u0646\u064A \u062A\u0637\u0628\u064A\u0642");
        JSONObject root = new JSONObject(body);
        String text = root.getJSONArray("contents").getJSONObject(0)
                .getJSONArray("parts").getJSONObject(0).getString("text");
        assertEquals("\u0627\u0628\u0646\u064A \u062A\u0637\u0628\u064A\u0642", text);
        assertEquals("user", root.getJSONArray("contents").getJSONObject(0).getString("role"));
        assertTrue(root.getJSONObject("generationConfig").getDouble("temperature") > 0);
    }

    @Test
    public void theFirstPromptCarriesTheRules() {
        String p = PromptBuilder.firstPrompt("\u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627");
        assertTrue(p.contains("\u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627"));
        assertTrue(p.contains("<!DOCTYPE html>"));
        assertTrue(p.contains("localStorage"));
        assertTrue(p.toLowerCase().contains("app-emoji"));
    }

    @Test
    public void theRetryPromptIsStricterAndDifferent() {
        String first = PromptBuilder.firstPrompt("\u0645\u0637\u0639\u0645");
        String retry = PromptBuilder.retryPrompt("\u0645\u0637\u0639\u0645");
        assertFalse(first.equals(retry));
        assertTrue(retry.contains("</html>"));
    }
}
