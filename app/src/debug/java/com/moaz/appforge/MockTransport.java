package com.moaz.appforge;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Debug-only stand-in for the Gemini endpoint. It returns a real Gemini-shaped
 * response (with markdown fences, on purpose) built from a bundled sample app, so
 * the whole save/open/persist path can be exercised without a live API key.
 */
public class MockTransport implements GeminiClient.Transport {

    private final Context ctx;

    public MockTransport(Context c) {
        this.ctx = c.getApplicationContext();
    }

    @Override
    public String post(String model, String apiKey, String body) throws GeminiClient.ApiException, IOException {
        // Kept as evidence that the request body really is the Gemini shape.
        write(new File(ctx.getFilesDir(), "last_request.json"), body);
        Log.i("MockTransport", "model=" + model + " key=" + (apiKey == null ? "null" : "set") + " body=" + body);
        String html = asset("mock_app.html");
        try {
            JSONObject root = new JSONObject();
            JSONObject cand = new JSONObject();
            JSONObject content = new JSONObject();
            content.put("role", "model");
            JSONArray parts = new JSONArray();
            JSONObject part = new JSONObject();
            part.put("text", "```html\n" + html + "\n```");
            parts.put(part);
            content.put("parts", parts);
            cand.put("content", content);
            cand.put("finishReason", "STOP");
            JSONArray cands = new JSONArray();
            cands.put(cand);
            root.put("candidates", cands);
            root.put("modelVersion", model);
            return root.toString();
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    private String asset(String name) throws IOException {
        InputStream in = ctx.getAssets().open(name);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), "UTF-8");
        } finally {
            in.close();
        }
    }

    private static void write(File f, String text) {
        try {
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(text.getBytes("UTF-8"));
                out.flush();
            } finally {
                out.close();
            }
        } catch (Exception ignored) {
        }
    }
}
