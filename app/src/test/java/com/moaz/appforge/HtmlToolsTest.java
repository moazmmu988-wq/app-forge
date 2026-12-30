package com.moaz.appforge;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HtmlToolsTest {

    private static final String DOC = "<!DOCTYPE html><html lang=\"ar\" dir=\"rtl\"><head>"
            + "<meta name=\"app-emoji\" content=\"\uD83C\uDF55\"><title>\u0628\u064A\u062A\u0632\u0627 \u0627\u0644\u0646\u0648\u0631</title>"
            + "</head><body><div>hi</div></body></html>";

    @Test
    public void stripsMarkdownFences() {
        String raw = "```html\n" + DOC + "\n```";
        assertEquals(DOC, HtmlTools.stripFences(raw));
    }

    @Test
    public void stripsChatterAroundTheDocument() {
        String raw = "\u0623\u0647\u0644\u0627\u064B\u060C \u062F\u0647 \u0627\u0644\u062A\u0637\u0628\u064A\u0642:\n" + DOC + "\n\u0623\u062A\u0645\u0646\u0649 \u064A\u0639\u062C\u0628\u0643";
        assertEquals(DOC, HtmlTools.stripFences(raw));
    }

    @Test
    public void rejectsProseAndTinyReplies() {
        assertFalse(HtmlTools.isUsableHtml("\u0645\u0639\u0644\u0634 \u0645\u0634 \u0642\u0627\u062F\u0631 \u0623\u0639\u0645\u0644 \u062F\u0647"));
        assertFalse(HtmlTools.isUsableHtml("<div>hi</div>"));
        assertFalse(HtmlTools.isUsableHtml(null));
    }

    @Test
    public void acceptsARealDocument() {
        assertTrue(HtmlTools.isUsableHtml(DOC + filler()));
    }

    @Test
    public void rejectsOversizedDocuments() {
        StringBuilder sb = new StringBuilder(DOC);
        while (sb.length() < HtmlTools.MAX_HTML_CHARS + 10) sb.append("x");
        assertFalse(HtmlTools.isUsableHtml(sb.toString()));
    }

    @Test
    public void readsTheTitle() {
        assertEquals("\u0628\u064A\u062A\u0632\u0627 \u0627\u0644\u0646\u0648\u0631", HtmlTools.title(DOC));
        assertEquals("", HtmlTools.title("<html><body>no title</body></html>"));
    }

    @Test
    public void readsTheEmojiFromThePage() {
        assertEquals("\uD83C\uDF55", HtmlTools.emoji(DOC, "\u0623\u064A \u062D\u0627\u062C\u0629"));
    }

    @Test
    public void fallsBackToThePromptForTheEmoji() {
        String noMeta = "<html><head><title>x</title></head><body><div>y</div></body></html>";
        assertEquals("\uD83C\uDF55", HtmlTools.emoji(noMeta, "\u0639\u0627\u064A\u0632 \u062A\u0637\u0628\u064A\u0642 \u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627"));
        assertEquals("\uD83C\uDFA8", HtmlTools.emoji(noMeta, "\u0639\u0627\u064A\u0632 \u0644\u0648\u062D\u0629 \u0631\u0633\u0645"));
        assertEquals("\uD83D\uDCF1", HtmlTools.emoji(noMeta, "\u062D\u0627\u062C\u0629 \u063A\u0631\u064A\u0628\u0629"));
    }

    @Test
    public void namesTheAppFromThePromptWhenThereIsNoTitle() {
        assertEquals("\u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627",
                HtmlTools.nameFromPrompt("\u0639\u0627\u064A\u0632 \u062A\u0637\u0628\u064A\u0642 \u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627"));
    }

    @Test
    public void putsThePolicyInsideTheHead() {
        String out = HtmlTools.injectCsp(DOC);
        int head = out.indexOf("<head>");
        int meta = out.indexOf("Content-Security-Policy");
        int title = out.indexOf("<title>");
        assertTrue(head >= 0 && meta > head && meta < title);
        assertTrue(out.contains("connect-src 'none'"));
    }

    @Test
    public void addsAHeadWhenTheDocumentHasNone() {
        String noHead = "<!DOCTYPE html><html><body><div>x</div></body></html>";
        String out = HtmlTools.injectCsp(noHead);
        assertTrue(out.contains("<head><meta http-equiv=\"Content-Security-Policy\""));
        assertTrue(out.contains("</head>"));
    }

    @Test
    public void doesNotDoubleInject() {
        String once = HtmlTools.injectCsp(DOC);
        assertEquals(once, HtmlTools.injectCsp(once));
    }

    private static String filler() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 40; i++) sb.append("<p>content</p>");
        return sb.toString();
    }
}
