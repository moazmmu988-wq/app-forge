package com.moaz.appforge;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Everything that turns a model reply into a real, safe, single-file app. */
public final class HtmlTools {

    public static final int MAX_HTML_CHARS = 1_600_000;

    /**
     * Generated apps are sandboxed twice: the WebView refuses network traffic, and the
     * page itself carries a policy that allows only inline code and local data.
     */
    public static final String CSP =
            "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; "
                    + "script-src 'unsafe-inline' 'unsafe-eval'; style-src 'unsafe-inline'; "
                    + "img-src data: blob:; media-src data: blob:; font-src data:; "
                    + "connect-src 'none'; frame-src 'none'; form-action 'none'; base-uri 'none'\">";

    private static final Pattern TITLE =
            Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern EMOJI_META = Pattern.compile(
            "<meta[^>]+name\\s*=\\s*[\"']app-emoji[\"'][^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTENT_ATTR = Pattern.compile(
            "content\\s*=\\s*[\"']([^\"']*)[\"']", Pattern.CASE_INSENSITIVE);

    private HtmlTools() {
    }

    /** Removes markdown fences and any chatter the model put around the document. */
    public static String stripFences(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("```")) {
            int nl = s.indexOf('\n');
            s = nl > 0 ? s.substring(nl + 1) : s.substring(3);
        }
        int fence = s.lastIndexOf("```");
        if (fence > 0) s = s.substring(0, fence);
        s = s.trim();

        int doctype = indexOfIgnoreCase(s, "<!doctype");
        int htmlTag = indexOfIgnoreCase(s, "<html");
        int start = -1;
        if (doctype >= 0 && htmlTag >= 0) start = Math.min(doctype, htmlTag);
        else start = Math.max(doctype, htmlTag);
        if (start > 0) s = s.substring(start);

        int end = lastIndexOfIgnoreCase(s, "</html>");
        if (end >= 0) s = s.substring(0, end + 7);
        return s.trim();
    }

    /** True when the reply is a real document rather than prose or a fragment of nothing. */
    public static boolean isUsableHtml(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.length() < 200) return false;
        if (t.length() > MAX_HTML_CHARS) return false;
        String l = t.toLowerCase(Locale.ROOT);
        boolean doc = l.contains("<html") || l.contains("<!doctype html");
        boolean body = l.contains("<body") || l.contains("<div") || l.contains("<main")
                || l.contains("<canvas") || l.contains("<svg") || l.contains("<script");
        return doc && body;
    }

    public static String title(String html) {
        if (html == null) return "";
        Matcher m = TITLE.matcher(html);
        if (!m.find()) return "";
        String t = m.group(1).replaceAll("<[^>]*>", " ").trim();
        t = t.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">");
        t = t.replaceAll("\\s+", " ").trim();
        if (t.length() > 34) t = t.substring(0, 34).trim();
        return t;
    }

    public static String emoji(String html, String prompt) {
        String fromMeta = emojiMeta(html);
        if (fromMeta != null) return fromMeta;
        String p = prompt == null ? "" : prompt;
        String[][] map = {
                {"\u0628\u064A\u062A\u0632\u0627", "\uD83C\uDF55"},
                {"\u0645\u0637\u0639\u0645", "\uD83C\uDF7D"},
                {"\u0623\u0643\u0644", "\uD83C\uDF7D"},
                {"\u0627\u0643\u0644", "\uD83C\uDF7D"},
                {"\u0642\u0647\u0648\u0629", "\u2615"},
                {"\u0643\u0627\u0641\u064A\u0647", "\u2615"},
                {"\u0631\u0633\u0645", "\uD83C\uDFA8"},
                {"\u0644\u0648\u062D\u0629", "\uD83C\uDFA8"},
                {"\u0648\u0631\u0642", "\uD83D\uDCD0"},
                {"\u0645\u0642\u0627\u0633\u0627\u062A", "\uD83D\uDCD0"},
                {"\u062D\u0627\u0633\u0628\u0629", "\uD83E\uDDEE"},
                {"\u062D\u0633\u0627\u0628", "\uD83E\uDDEE"},
                {"\u0645\u0647\u0627\u0645", "\u2705"},
                {"\u0645\u0648\u0627\u0639\u064A\u062F", "\uD83D\uDCC5"},
                {"\u0645\u0624\u0642\u062A", "\u23F1"},
                {"\u0645\u0644\u0627\u062D\u0638\u0627\u062A", "\uD83D\uDCDD"},
                {"\u0645\u064A\u0632\u0627\u0646\u064A\u0629", "\uD83D\uDCB0"},
                {"\u0645\u0635\u0627\u0631\u064A\u0641", "\uD83D\uDCB0"},
                {"\u0631\u064A\u0627\u0636\u0629", "\uD83C\uDFCB"},
                {"\u062A\u0645\u0631\u064A\u0646", "\uD83C\uDFCB"},
                {"\u0633\u0641\u0631", "\u2708"},
                {"\u0645\u0648\u0633\u064A\u0642\u0649", "\uD83C\uDFB5"},
                {"\u0644\u0639\u0628\u0629", "\uD83C\uDFAE"},
                {"\u0623\u0644\u0639\u0627\u0628", "\uD83C\uDFAE"},
                {"\u0642\u0631\u0622\u0646", "\uD83D\uDCD6"},
                {"\u0623\u0630\u0643\u0627\u0631", "\uD83D\uDCD6"},
                {"\u062A\u0633\u0628\u064A\u062D", "\uD83D\uDCFF"},
                {"\u0635\u0644\u0627\u0629", "\uD83D\uDD4C"},
                {"\u0648\u0632\u0646", "\u2696"},
                {"\u0645\u0627\u0621", "\uD83D\uDCA7"},
                {"\u0646\u0648\u0645", "\uD83C\uDF19"},
                {"\u0645\u0630\u0627\u0643\u0631\u0629", "\uD83D\uDCDA"},
                {"\u062F\u0631\u0627\u0633\u0629", "\uD83D\uDCDA"},
                {"\u0639\u0645\u0644\u0627\u062A", "\uD83D\uDCB1"},
                {"\u0643\u0644\u0645\u0627\u062A \u0633\u0631", "\uD83D\uDD10"},
                {"\u0635\u0648\u0631", "\uD83D\uDDBC"},
                {"\u0641\u064A\u062F\u064A\u0648", "\uD83C\uDFAC"},
                {"\u0637\u0642\u0633", "\uD83C\uDF24"},
                {"\u062F\u0643\u062A\u0648\u0631", "\uD83E\uDE7A"},
                {"\u0635\u064A\u062F\u0644\u064A\u0629", "\uD83D\uDC8A"},
                {"\u0645\u0644\u0627\u0628\u0633", "\uD83D\uDC55"},
                {"\u0633\u064A\u0627\u0631\u0627\u062A", "\uD83D\uDE97"},
                {"\u0623\u0637\u0641\u0627\u0644", "\uD83E\uDDF8"},
                {"\u062D\u0631\u0648\u0641", "\uD83D\uDD24"},
                {"\u0623\u0631\u0642\u0627\u0645", "\uD83D\uDD22"}
        };
        for (String[] row : map) {
            if (p.contains(row[0])) return row[1];
        }
        return "\uD83D\uDCF1";
    }

    private static String emojiMeta(String html) {
        if (html == null) return null;
        Matcher m = EMOJI_META.matcher(html);
        if (!m.find()) return null;
        Matcher c = CONTENT_ATTR.matcher(m.group());
        if (!c.find()) return null;
        String v = c.group(1).trim();
        if (v.isEmpty() || v.length() > 8) return null;
        return v;
    }

    /** A readable name from his own words, used when the page has no usable title. */
    public static String nameFromPrompt(String prompt) {
        String p = prompt == null ? "" : prompt.trim();
        String[] drop = {"\u0639\u0627\u064A\u0632 \u0623\u0639\u0645\u0644", "\u0639\u0627\u064A\u0632 \u0627\u0639\u0645\u0644",
                "\u0639\u0627\u064A\u0632", "\u0627\u0639\u0645\u0644\u0644\u064A", "\u0627\u0639\u0645\u0644 \u0644\u064A\u0627",
                "\u0627\u0639\u0645\u0644", "\u0623\u0639\u0645\u0644", "\u062A\u0637\u0628\u064A\u0642", "\u0623\u0628\u063A\u0649", "\u0627\u0628\u063A\u0649"};
        for (String d : drop) {
            if (p.startsWith(d)) {
                p = p.substring(d.length()).trim();
            }
        }
        p = p.replaceAll("^[\u060C,.:;\\-\\s]+", "").trim();
        if (p.isEmpty()) return "\u062A\u0637\u0628\u064A\u0642\u064A";
        if (p.length() > 28) p = p.substring(0, 28).trim();
        return p;
    }

    /** Puts the page policy inside the document so it cannot be removed by accident later. */
    public static String injectCsp(String html) {
        if (html == null) return null;
        if (html.toLowerCase(Locale.ROOT).contains("content-security-policy")) return html;
        int head = indexOfIgnoreCase(html, "<head");
        if (head >= 0) {
            int close = html.indexOf('>', head);
            if (close > 0) return html.substring(0, close + 1) + CSP + html.substring(close + 1);
        }
        int htmlTag = indexOfIgnoreCase(html, "<html");
        if (htmlTag >= 0) {
            int close = html.indexOf('>', htmlTag);
            if (close > 0) {
                return html.substring(0, close + 1) + "<head>" + CSP + "</head>" + html.substring(close + 1);
            }
        }
        return CSP + html;
    }

    static int indexOfIgnoreCase(String hay, String needle) {
        return hay.toLowerCase(Locale.ROOT).indexOf(needle.toLowerCase(Locale.ROOT));
    }

    static int lastIndexOfIgnoreCase(String hay, String needle) {
        return hay.toLowerCase(Locale.ROOT).lastIndexOf(needle.toLowerCase(Locale.ROOT));
    }
}
