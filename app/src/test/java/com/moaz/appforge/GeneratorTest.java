package com.moaz.appforge;

import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class GeneratorTest {

    private static final String DOC = "<!DOCTYPE html><html lang=\"ar\" dir=\"rtl\"><head>"
            + "<meta name=\"app-emoji\" content=\"\uD83D\uDFCD\"><title>\u062D\u0627\u0633\u0628\u0629</title></head>"
            + "<body><div><button>1</button></div><script>1</script>"
            + "<p>aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa</p>"
            + "<p>bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb</p>"
            + "</body></html>";

    private static String reply(String text) {
        return "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\""
                + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                + "\"}],\"role\":\"model\"},\"finishReason\":\"STOP\"}]}";
    }

    private static final class Fake implements GeminiClient.Transport {
        final List<String> bodies = new ArrayList<>();
        final List<String> replies = new ArrayList<>();

        @Override
        public String post(String model, String apiKey, String body) throws GeminiClient.ApiException, IOException {
            bodies.add(body);
            if (replies.isEmpty()) throw new IOException("no reply queued");
            return replies.remove(0);
        }
    }

    @Test
    public void returnsACleanAppOnTheFirstTry() throws Exception {
        Fake fake = new Fake();
        fake.replies.add(reply("```html\n" + DOC + "\n```"));
        Generator.Out out = Generator.generate("m", "k", "\u062D\u0627\u0633\u0628\u0629", fake);
        assertEquals(1, out.attempts);
        assertTrue(out.html.startsWith("<!DOCTYPE html>"));
        assertTrue(out.html.contains("Content-Security-Policy"));
        assertEquals("\u062D\u0627\u0633\u0628\u0629", out.name);
        assertEquals(1, fake.bodies.size());
    }

    @Test
    public void retriesOnceWhenTheReplyIsNotHtml() throws Exception {
        Fake fake = new Fake();
        fake.replies.add(reply("\u0645\u0639\u0644\u0634 \u0645\u0634 \u0642\u0627\u062F\u0631"));
        fake.replies.add(reply(DOC));
        Generator.Out out = Generator.generate("m", "k", "\u062D\u0627\u0633\u0628\u0629", fake);
        assertEquals(2, out.attempts);
        assertEquals(2, fake.bodies.size());
        assertTrue(out.html.contains("<html"));
    }

    @Test
    public void givesUpAfterTwoBadReplies() {
        Fake fake = new Fake();
        fake.replies.add(reply("\u0645\u0634 \u0647\u062A\u0639\u0645\u0644"));
        fake.replies.add(reply("\u0645\u0634 \u0647\u062A\u0639\u0645\u0644"));
        try {
            Generator.generate("m", "k", "\u062D\u0627\u0633\u0628\u0629", fake);
            fail("expected a failure");
        } catch (Generator.Fail f) {
            assertTrue(f.getMessage().contains("\u0645\u0634 \u062A\u0637\u0628\u064A\u0642"));
        }
    }

    @Test
    public void explainsABadKeyInArabic() {
        Fake fake = new Fake() {
            @Override
            public String post(String model, String apiKey, String body) throws GeminiClient.ApiException {
                throw new GeminiClient.ApiException(400, "API_KEY_INVALID", "API key not valid.");
            }
        };
        try {
            Generator.generate("m", "k", "\u062D\u0627\u0633\u0628\u0629", fake);
            fail("expected a failure");
        } catch (Generator.Fail f) {
            assertTrue(f.getMessage().contains("\u0627\u0644\u0645\u0641\u062A\u0627\u062D"));
        }
    }

    @Test
    public void explainsANetworkFailureInArabic() {
        Fake fake = new Fake() {
            @Override
            public String post(String model, String apiKey, String body) throws IOException {
                throw new IOException("offline");
            }
        };
        try {
            Generator.generate("m", "k", "\u062D\u0627\u0633\u0628\u0629", fake);
            fail("expected a failure");
        } catch (Generator.Fail f) {
            assertTrue(f.getMessage().contains("\u0645\u0641\u064A\u0634 \u0646\u062A"));
        }
    }

    @Test
    public void refusesToRunWithoutAKey() {
        try {
            Generator.generate("m", "", "\u062D\u0627\u0633\u0628\u0629", new Fake());
            fail("expected a failure");
        } catch (Generator.Fail f) {
            assertTrue(f.getMessage().contains("\u0645\u0641\u062A\u0627\u062D"));
        }
    }
}
