package com.moaz.appforge;

import android.content.Context;
import android.content.SharedPreferences;

/** Small settings store: the Gemini key (encrypted) and the chosen model. */
public final class Prefs {

    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";

    public static final String[] MODELS = new String[]{
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-3.6-flash",
            "gemini-3.8-flash",
            "gemini-helium",
            "gemini-flash-latest"
    };

    private static final String FILE = "forge";
    private static String cache;

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String key(Context c) {
        if (cache != null) return cache;
        cache = SecureKey.get(c);
        return cache;
    }

    public static void setKey(Context c, String key) {
        cache = key;
        if (key == null || key.isEmpty()) {
            SecureKey.erase(c);
        } else {
            SecureKey.put(c, key);
        }
    }

    public static String model(Context c) {
        String m = sp(c).getString("model", DEFAULT_MODEL);
        return (m == null || m.isEmpty()) ? DEFAULT_MODEL : m;
    }

    public static void setModel(Context c, String m) {
        sp(c).edit().putString("model", m).apply();
    }
}
