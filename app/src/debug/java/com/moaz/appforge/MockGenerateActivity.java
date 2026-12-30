package com.moaz.appforge;

import android.os.Bundle;
import android.util.Base64;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/** Debug-only: runs the real generate path against the mock endpoint. */
public class MockGenerateActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        GeminiClient.setTransport(new MockTransport(this));
        String prompt = getIntent().getStringExtra("prompt");
        String promptB64 = getIntent().getStringExtra("prompt_b64");
        if (promptB64 != null && !promptB64.isEmpty()) {
            try {
                prompt = new String(Base64.decode(promptB64, Base64.DEFAULT), "UTF-8");
            } catch (Exception ignored) {
            }
        }
        if (prompt == null || prompt.isEmpty()) prompt = "\u0639\u0627\u064A\u0632 \u062A\u0637\u0628\u064A\u0642 \u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627";
        final String userPrompt = prompt;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Generator.Out out = Generator.generate("mock-model", "MOCK-KEY", userPrompt,
                            GeminiClient.transport());
                    final Store.Item item = Store.get(MockGenerateActivity.this)
                            .save(out.name, out.emoji, userPrompt, out.html);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            startActivity(ViewerActivity.intent(MockGenerateActivity.this, item.id));
                            finish();
                        }
                    });
                } catch (final Throwable t) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MockGenerateActivity.this,
                                    "MOCK FAILED: " + t.getClass().getSimpleName() + " " + t.getMessage(),
                                    Toast.LENGTH_LONG).show();
                            finish();
                        }
                    });
                }
            }
        }).start();
    }
}
