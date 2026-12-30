package com.moaz.appforge;

import java.io.IOException;

/** The whole generate path: ask, clean, validate, retry once, and name the result. */
public final class Generator {

    public static final class Fail extends Exception {
        public Fail(String message) {
            super(message);
        }
    }

    public static final class Out {
        public final String html;
        public final String name;
        public final String emoji;
        public int attempts;

        Out(String html, String name, String emoji, int attempts) {
            this.html = html;
            this.name = name;
            this.emoji = emoji;
            this.attempts = attempts;
        }
    }

    private Generator() {
    }

    public static Out generate(String model, String apiKey, String userPrompt,
                               GeminiClient.Transport transport) throws Fail {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new Fail("\u0645\u062D\u062A\u0627\u062C \u0645\u0641\u062A\u0627\u062D \u062C\u064A\u0645\u0646\u0627\u064A \u0627\u0644\u0623\u0648\u0644. \u0627\u0641\u062A\u062D \u0627\u0644\u0625\u0639\u062F\u0627\u062F\u0627\u062A.");
        }
        if (userPrompt == null || userPrompt.trim().isEmpty()) {
            throw new Fail("\u0627\u0643\u062A\u0628 \u0627\u0644\u0644\u064A \u0627\u0646\u062A \u0639\u0627\u064A\u0632\u0647 \u0627\u0644\u0623\u0648\u0644.");
        }
        String html = ask(model, apiKey, PromptBuilder.firstPrompt(userPrompt), transport);
        int attempts = 1;
        if (!HtmlTools.isUsableHtml(html)) {
            html = ask(model, apiKey, PromptBuilder.retryPrompt(userPrompt), transport);
            attempts = 2;
            if (!HtmlTools.isUsableHtml(html)) {
                throw new Fail("\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u062C\u0651\u0639 \u062D\u0627\u062C\u0629 \u0645\u0634 \u062A\u0637\u0628\u064A\u0642. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A \u0623\u0648 \u063A\u064A\u0651\u0631 \u0648\u0635\u0641 \u0627\u0644\u0637\u0644\u0628.");
            }
        }
        if (html.length() > HtmlTools.MAX_HTML_CHARS) {
            throw new Fail("\u0627\u0644\u0631\u062F \u0637\u0644\u0639 \u0623\u0643\u0628\u0631 \u0645\u0646 \u0627\u0644\u0644\u0627\u0632\u0645. \u062C\u0631\u0651\u0628 \u062A\u0637\u0644\u0628 \u062A\u0637\u0628\u064A\u0642 \u0623\u0628\u0633\u0637.");
        }
        String clean = HtmlTools.injectCsp(html);
        String name = HtmlTools.title(clean);
        if (name.isEmpty()) name = HtmlTools.nameFromPrompt(userPrompt);
        String emoji = HtmlTools.emoji(clean, userPrompt);
        return new Out(clean, name, emoji, attempts);
    }

    private static String ask(String model, String apiKey, String prompt,
                              GeminiClient.Transport transport) throws Fail {
        String body = PromptBuilder.requestBody(prompt);
        String raw;
        try {
            raw = transport.post(model, apiKey, body);
        } catch (GeminiClient.ApiException e) {
            throw new Fail(GeminiClient.arabicError(e));
        } catch (IOException e) {
            throw new Fail(GeminiClient.NETWORK_ERROR);
        } catch (RuntimeException e) {
            throw new Fail(GeminiClient.NETWORK_ERROR);
        }
        GeminiParser.Parsed parsed = GeminiParser.parse(raw);
        if (parsed.error != null) throw new Fail(parsed.error);
        return HtmlTools.stripFences(parsed.text);
    }
}
