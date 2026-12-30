package com.moaz.appforge;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Talks to the Gemini REST API. One seam so the whole path can be exercised in tests. */
public final class GeminiClient {

    public static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final int MAX_BYTES = 4 * 1024 * 1024;

    public interface Transport {
        String post(String model, String apiKey, String body) throws ApiException, IOException;
    }

    public static final class ApiException extends Exception {
        public final int http;
        public final String reason;

        public ApiException(int http, String reason, String message) {
            super(message);
            this.http = http;
            this.reason = reason == null ? "" : reason;
        }
    }

    private static volatile Transport custom;

    private GeminiClient() {
    }

    public static Transport transport() {
        Transport t = custom;
        return t != null ? t : new HttpTransport();
    }

    public static void setTransport(Transport t) {
        custom = t;
    }

    /** One tiny request; no exception means the key works. */
    public static void ping(String model, String apiKey) throws ApiException, IOException {
        String body = "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":\"hi\"}]}],"
                + "\"generationConfig\":{\"maxOutputTokens\":1}}";
        transport().post(model, apiKey, body);
    }

    public static String arabicError(ApiException e) {
        if ("TOO_BIG".equals(e.reason)) {
            return "\u0627\u0644\u0631\u062F \u0637\u0644\u0639 \u0623\u0643\u0628\u0631 \u0645\u0646 \u0627\u0644\u0644\u0627\u0632\u0645. \u062C\u0631\u0651\u0628 \u062A\u0637\u0644\u0628 \u062A\u0637\u0628\u064A\u0642 \u0623\u0628\u0633\u0637.";
        }
        if ("API_KEY_INVALID".equals(e.reason) || "API_KEY_EXPIRED".equals(e.reason)) {
            return "\u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0645\u0634 \u0645\u0642\u0628\u0648\u0644. \u0627\u062A\u0623\u0643\u062F \u0645\u0646\u0647 \u0641\u064A \u0627\u0644\u0625\u0639\u062F\u0627\u062F\u0627\u062A.";
        }
        if ("API_KEY_MISSING".equals(e.reason)) {
            return "\u0645\u062D\u062A\u0627\u062C \u0645\u0641\u062A\u0627\u062D \u062C\u064A\u0645\u0646\u0627\u064A \u0627\u0644\u0623\u0648\u0644. \u0627\u0641\u062A\u062D \u0627\u0644\u0625\u0639\u062F\u0627\u062F\u0627\u062A.";
        }
        if (e.http == 401 || e.http == 403) {
            return "\u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0645\u0634 \u0645\u0633\u0645\u0648\u062D \u0644\u0647 \u0628\u0627\u0644\u062E\u062F\u0645\u0629 \u062F\u064A. \u0627\u062A\u0623\u0643\u062F \u0645\u0646 \u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0641\u064A \u0627\u0644\u0625\u0639\u062F\u0627\u062F\u0627\u062A.";
        }
        if (e.http == 404) {
            return "\u0627\u0644\u0645\u0648\u062F\u064A\u0644 \u062F\u0647 \u0645\u0634 \u0645\u062A\u0627\u062D \u0644\u0645\u0641\u062A\u0627\u062D\u0643. \u063A\u064A\u0651\u0631\u0647 \u0645\u0646 \u0627\u0644\u0625\u0639\u062F\u0627\u062F\u0627\u062A.";
        }
        if (e.http == 429) {
            return "\u0648\u0635\u0644\u062A \u0644\u062D\u062F \u0627\u0644\u0627\u0633\u062A\u062E\u062F\u0627\u0645 \u0627\u0644\u0645\u0633\u0645\u0648\u062D. \u0627\u0633\u062A\u0646\u0649 \u062F\u0642\u064A\u0642\u0629 \u0648\u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
        }
        if (e.http >= 500) {
            return "\u0633\u064A\u0631\u0641\u0631 \u062C\u064A\u0645\u0646\u0627\u064A \u0645\u0634\u063A\u0648\u0644 \u062F\u0644\u0648\u0642\u062A\u064A. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A \u0628\u0639\u062F \u0634\u0648\u064A\u0629.";
        }
        if (e.http == 400) {
            return "\u062C\u064A\u0645\u0646\u0627\u064A \u0631\u0641\u0636 \u0627\u0644\u0637\u0644\u0628. \u062C\u0631\u0651\u0628 \u062A\u0635\u064A\u063A\u0629 \u062A\u0627\u0646\u064A\u0629 \u0644\u0644\u0641\u0643\u0631\u0629.";
        }
        return "\u062D\u0635\u0644 \u062E\u0637\u0623 \u0645\u0646 \u062C\u064A\u0645\u0646\u0627\u064A (" + e.http + "). \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";
    }

    public static final String NETWORK_ERROR =
            "\u0645\u0641\u064A\u0634 \u0646\u062A \u0623\u0648 \u0627\u0644\u0627\u062A\u0635\u0627\u0644 \u0627\u062A\u0642\u0637\u0639. \u0627\u062A\u0623\u0643\u062F \u0645\u0646 \u0627\u0644\u0646\u062A \u0648\u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.";

    static ApiException parseError(int code, String body) {
        String reason = "";
        String message = "";
        try {
            JSONObject root = new JSONObject(body);
            JSONObject err = root.optJSONObject("error");
            if (err != null) {
                message = err.optString("message", "");
                JSONArray details = err.optJSONArray("details");
                if (details != null) {
                    for (int i = 0; i < details.length(); i++) {
                        JSONObject d = details.optJSONObject(i);
                        if (d != null) {
                            String r = d.optString("reason", "");
                            if (r != null && !r.isEmpty()) {
                                reason = r;
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return new ApiException(code, reason, message);
    }

    static final class HttpTransport implements Transport {

        @Override
        public String post(String model, String apiKey, String body) throws ApiException, IOException {
            String name = model == null ? "" : model.trim();
            if (name.startsWith("models/")) name = name.substring(7);
            URL url = new URL(ENDPOINT + name + ":generateContent");
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            try {
                c.setRequestMethod("POST");
                c.setConnectTimeout(20000);
                c.setReadTimeout(180000);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                c.setRequestProperty("x-goog-api-key", apiKey);
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                c.setFixedLengthStreamingMode(bytes.length);
                OutputStream os = c.getOutputStream();
                try {
                    os.write(bytes);
                    os.flush();
                } finally {
                    os.close();
                }
                int code = c.getResponseCode();
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String text = readCapped(in);
                if (code >= 400) throw parseError(code, text);
                return text;
            } finally {
                c.disconnect();
            }
        }

        private static String readCapped(InputStream in) throws IOException, ApiException {
            if (in == null) return "";
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bos.write(buf, 0, n);
                    if (bos.size() > MAX_BYTES) {
                        throw new ApiException(0, "TOO_BIG", "response too large");
                    }
                }
                return new String(bos.toByteArray(), StandardCharsets.UTF_8);
            } finally {
                in.close();
            }
        }
    }
}
