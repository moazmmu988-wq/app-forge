package com.moaz.appforge;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** Getting a generated app out of the library: share it, or save the HTML file. */
public final class Exporter {

    public static final int REQ_SAVE = 4711;

    private Exporter() {
    }

    private static File write(Context c, Store.Item it, String html) throws Exception {
        File dir = new File(c.getCacheDir(), "exports");
        if (!dir.exists()) dir.mkdirs();
        String base = it.name == null ? "app" : it.name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (base.isEmpty()) base = "app";
        File f = new File(dir, base + ".html");
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(html.getBytes("UTF-8"));
            out.flush();
        } finally {
            out.close();
        }
        return f;
    }

    public static void share(Context c, Store.Item it, String html) {
        if (html == null) {
            Toast.makeText(c, "\u0627\u0644\u062A\u0637\u0628\u064A\u0642 \u0645\u0634 \u0645\u0648\u062C\u0648\u062F", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File f = write(c, it, html);
            Uri uri = FileProvider.getUriForFile(c, BuildConfig.APPLICATION_ID + ".files", f);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/html");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.putExtra(Intent.EXTRA_SUBJECT, it.name);
            send.putExtra(Intent.EXTRA_TEXT, it.name + " \u2014 \u062A\u0637\u0628\u064A\u0642 \u0645\u0646 \u0648\u0631\u0634\u0629");
            send.setClipData(ClipData.newRawUri(it.name, uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.startActivity(Intent.createChooser(send, "\u0634\u0627\u0631\u0643 \u0627\u0644\u062A\u0637\u0628\u064A\u0642"));
        } catch (Exception e) {
            Toast.makeText(c, "\u0645\u0634 \u0642\u0627\u062F\u0631 \u064A\u0634\u0627\u0631\u0643 \u0627\u0644\u0645\u0644\u0641", Toast.LENGTH_SHORT).show();
        }
    }

    public static void startSave(Activity a, Store.Item it) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/html");
        String name = it.name == null ? "app" : it.name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (name.isEmpty()) name = "app";
        i.putExtra(Intent.EXTRA_TITLE, name + ".html");
        try {
            a.startActivityForResult(i, REQ_SAVE);
        } catch (Exception e) {
            Toast.makeText(a, "\u0645\u0641\u064A\u0634 \u062A\u0637\u0628\u064A\u0642 \u0644\u062D\u0641\u0638 \u0627\u0644\u0645\u0644\u0641", Toast.LENGTH_SHORT).show();
        }
    }

    public static void finishSave(Activity a, Intent data, String html) {
        if (data == null || data.getData() == null || html == null) return;
        try {
            OutputStream out = a.getContentResolver().openOutputStream(data.getData());
            if (out == null) throw new Exception("no stream");
            try {
                out.write(html.getBytes("UTF-8"));
                out.flush();
            } finally {
                out.close();
            }
            Toast.makeText(a, "\u0627\u062A\u062D\u0641\u0638 \u0627\u0644\u0645\u0644\u0641", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(a, "\u0645\u0634 \u0642\u0627\u062F\u0631 \u064A\u062D\u0641\u0638 \u0627\u0644\u0645\u0644\u0641", Toast.LENGTH_SHORT).show();
        }
    }
}
