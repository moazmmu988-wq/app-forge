package com.moaz.appforge;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayInputStream;
import java.util.HashMap;

/**
 * Runs one generated app full screen. The page is walled off from the network:
 * anything that is not the app's own in-memory document is refused.
 */
public class ViewerActivity extends AppCompatActivity {

    private static final String TAG = "AppForgeViewer";
    private static final String BASE = "https://app.local/";

    private WebView web;
    private String html;
    private Store.Item item;
    private int blocked;

    public static Intent intent(Context c, String id) {
        Intent i = new Intent(c, ViewerActivity.class);
        i.putExtra("id", id);
        return i;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_viewer);

        String id = getIntent().getStringExtra("id");
        item = Store.get(this).find(id);
        html = Store.get(this).html(id);
        if (item == null || html == null) {
            Toast.makeText(this, "\u0627\u0644\u062A\u0637\u0628\u064A\u0642 \u0645\u0634 \u0645\u0648\u062C\u0648\u062F", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        web = findViewById(R.id.web);
        harden(web);
        web.loadDataWithBaseURL(BASE, html, "text/html", "utf-8", null);
        Log.i(TAG, "opened " + item.id + " " + html.length() + " chars");

        findViewById(R.id.back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.share).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Exporter.share(ViewerActivity.this, item, html);
            }
        });
        findViewById(R.id.save).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Exporter.startSave(ViewerActivity.this, item);
            }
        });
    }

    private void harden(WebView v) {
        WebSettings s = v.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setBlockNetworkLoads(true);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);
        v.setBackgroundColor(Color.parseColor("#0B0B0F"));
        v.setOverScrollMode(View.OVER_SCROLL_NEVER);

        v.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return guard(request == null || request.getUrl() == null ? null : request.getUrl().toString());
            }

            @Override
            @SuppressWarnings("deprecation")
            public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                return guard(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Log.i(TAG, "BLOCKED navigation " + (request == null ? "?" : request.getUrl()));
                return true;
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                Log.i(TAG, "BLOCKED navigation " + url);
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                Log.i(TAG, "page finished, blocked=" + blocked);
            }
        });

        v.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsAlert(WebView view, String url, String message, final JsResult result) {
                new AlertDialog.Builder(ViewerActivity.this)
                        .setMessage(message)
                        .setPositiveButton("\u062A\u0645\u0627\u0645", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                result.confirm();
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface d) {
                                result.cancel();
                            }
                        })
                        .show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, final JsResult result) {
                new AlertDialog.Builder(ViewerActivity.this)
                        .setMessage(message)
                        .setPositiveButton("\u0623\u064A\u0648\u0629", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                result.confirm();
                            }
                        })
                        .setNegativeButton("\u0644\u0623", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                result.cancel();
                            }
                        })
                        .setOnCancelListener(new DialogInterface.OnCancelListener() {
                            @Override
                            public void onCancel(DialogInterface d) {
                                result.cancel();
                            }
                        })
                        .show();
                return true;
            }
        });
    }

    private WebResourceResponse guard(String url) {
        if (url == null) return null;
        if (url.startsWith("data:") || url.startsWith("about:") || url.startsWith("blob:")
                || url.startsWith(BASE)) {
            return null;
        }
        blocked++;
        Log.i(TAG, "BLOCKED " + url);
        return new WebResourceResponse("text/plain", "utf-8", 403, "Blocked",
                new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Exporter.REQ_SAVE && resultCode == Activity.RESULT_OK) {
            Exporter.finishSave(this, data, html);
        }
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.loadUrl("about:blank");
            web.destroy();
        }
        super.onDestroy();
    }
}
