package com.moaz.appforge;

import org.json.JSONArray;
import org.json.JSONObject;

/** Reads a generateContent reply. Never throws: a bad reply becomes an Arabic message. */
public final class GeminiParser {

    public static final class Parsed {
        public String text;
        public String error;
        public String finish;
    }

    private GeminiParser() {
    }

    public static Parsed parse(String raw) {
        Parsed p = new Parsed();
        if (raw == null || raw.trim().isEmpty()) {
            p.error = "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u062C\u0651\u0639 \u0631\u062F \u0641\u0627\u0636\u064A. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
            return p;
        }
        JSONObject root;
        try {
            root = new JSONObject(raw);
        } catch (Exception e) {
            p.error = "\u0627\u0644\u0631\u062F \u0645\u0646 \u062C\u064A\u0645\u0646\u0627\u064A \u0645\u0634 \u0645\u0641\u0647\u0648\u0645. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
            return p;
        }
        JSONObject feedback = root.optJSONObject("promptFeedback");
        if (feedback != null) {
            String block = feedback.optString("blockReason", "");
            if (block != null && !block.isEmpty() && !"BLOCK_REASON_UNSPECIFIED".equals(block)) {
                p.error = "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u0641\u0636 \u0627\u0644\u0637\u0644\u0628 \u062F\u0647. \u062C\u0631\u0651\u0628 \u062A\u0635\u064A\u063A\u0629 \u062A\u0627\u0646\u064A\u0629.";
                return p;
            }
        }
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            p.error = "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u062C\u0651\u0639 \u0631\u062F \u0641\u0627\u0636\u064A. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
            return p;
        }
        JSONObject cand = candidates.optJSONObject(0);
        if (cand == null) {
            p.error = "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u062C\u0651\u0639 \u0631\u062F \u0641\u0627\u0636\u064A. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
            return p;
        }
        String finish = cand.optString("finishReason", "");
        p.finish = finish;
        StringBuilder sb = new StringBuilder();
        JSONObject content = cand.optJSONObject("content");
        if (content != null) {
            JSONArray parts = content.optJSONArray("parts");
            if (parts != null) {
                for (int i = 0; i < parts.length(); i++) {
                    JSONObject part = parts.optJSONObject(i);
                    if (part == null) continue;
                    String t = part.optString("text", null);
                    if (t != null) sb.append(t);
                }
            }
        }
        String text = sb.toString().trim();
        if (text.isEmpty()) {
            if ("MAX_TOKENS".equals(finish)) {
                p.error = "\u0627\u0644\u0631\u062F \u0627\u062A\u0642\u0637\u0639 \u0642\u0628\u0644 \u0645\u0627 \u064A\u062E\u0644\u0635. \u062C\u0631\u0651\u0628 \u062A\u0637\u0644\u0628 \u062A\u0637\u0628\u064A\u0642 \u0623\u0628\u0633\u0637.";
            } else if ("SAFETY".equals(finish) || "PROHIBITED_CONTENT".equals(finish)
                    || "BLOCKLIST".equals(finish) || "RECITATION".equals(finish)) {
                p.error = "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u0641\u0636 \u064A\u0643\u062A\u0628 \u0627\u0644\u062A\u0637\u0628\u064A\u0642 \u062F\u0647. \u062C\u0631\u0651\u0628 \u0648\u0635\u0641 \u062A\u0627\u0646\u064A.";
            } else {
                p.error = "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u062C\u0651\u0639 \u0631\u062F \u0641\u0627\u0636\u064A. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
            }
            return p;
        }
        p.text = text;
        return p;
    }
}
