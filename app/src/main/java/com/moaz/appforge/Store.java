package com.moaz.appforge;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The library of generated apps: one HTML file per app in files/apps/ plus an
 * index in files/library.json. Everything stays on the device.
 */
public final class Store {

    private static final String TAG = "Store";
    private static Store instance;

    public static final class Item {
        public String id;
        public String name;
        public String emoji;
        public String prompt;
        public long created;
    }

    private final File dir;
    private final File index;
    private final List<Item> items = new ArrayList<>();

    public static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c.getApplicationContext());
        return instance;
    }

    private Store(Context c) {
        dir = new File(c.getFilesDir(), "apps");
        if (!dir.exists()) dir.mkdirs();
        index = new File(c.getFilesDir(), "library.json");
        load();
    }

    public synchronized List<Item> all() {
        List<Item> copy = new ArrayList<>(items);
        Collections.sort(copy, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                return Long.compare(b.created, a.created);
            }
        });
        return copy;
    }

    public synchronized Item find(String id) {
        if (id == null) return null;
        for (Item it : items) {
            if (id.equals(it.id)) return it;
        }
        return null;
    }

    public synchronized Item save(String name, String emoji, String prompt, String html) {
        Item it = new Item();
        it.id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        it.name = name;
        it.emoji = emoji;
        it.prompt = prompt;
        it.created = System.currentTimeMillis();
        write(new File(dir, it.id + ".html"), html);
        items.add(it);
        persist();
        return it;
    }

    public synchronized String html(String id) {
        File f = new File(dir, id + ".html");
        if (!f.exists()) return null;
        try {
            return read(f);
        } catch (Exception e) {
            Log.w(TAG, "read failed " + id, e);
            return null;
        }
    }

    public synchronized void rename(String id, String name) {
        Item it = find(id);
        if (it == null) return;
        it.name = name;
        persist();
    }

    public synchronized void remove(String id) {
        Item it = find(id);
        if (it == null) return;
        items.remove(it);
        File f = new File(dir, id + ".html");
        if (f.exists()) f.delete();
        persist();
    }

    private void load() {
        if (!index.exists()) return;
        try {
            JSONArray arr = new JSONArray(read(index));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.id = o.optString("id");
                it.name = o.optString("name");
                it.emoji = o.optString("emoji", "\uD83D\uDCF1");
                it.prompt = o.optString("prompt");
                it.created = o.optLong("created");
                if (it.id != null && !it.id.isEmpty() && new File(dir, it.id + ".html").exists()) {
                    items.add(it);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "library index unreadable", e);
        }
    }

    private void persist() {
        try {
            JSONArray arr = new JSONArray();
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("id", it.id);
                o.put("name", it.name);
                o.put("emoji", it.emoji);
                o.put("prompt", it.prompt);
                o.put("created", it.created);
                arr.put(o);
            }
            AtomicFile af = new AtomicFile(index);
            FileOutputStream out = af.startWrite();
            try {
                out.write(arr.toString().getBytes(StandardCharsets.UTF_8));
                out.flush();
                af.finishWrite(out);
            } catch (Exception e) {
                af.failWrite(out);
                throw e;
            }
        } catch (Exception e) {
            Log.w(TAG, "library index write failed", e);
        }
    }

    private static void write(File f, String text) {
        try {
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(text.getBytes(StandardCharsets.UTF_8));
                out.flush();
            } finally {
                out.close();
            }
        } catch (Exception e) {
            Log.w(TAG, "write failed " + f.getName(), e);
        }
    }

    private static String read(File f) throws Exception {
        InputStream in = new FileInputStream(f);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }
}
